package org.sergiomc.chess.data

import org.sergiomc.chess.domain.model.PgnGame
import org.sergiomc.chess.domain.model.PgnMove
import java.io.BufferedReader

class PgnParser {

    fun parse(reader: BufferedReader): List<PgnGame> {
        val games = mutableListOf<PgnGame>()
        var line: String? = reader.readLine()
        var currentMetadata = mutableMapOf<String, String>()
        val currentMovesText = StringBuilder()
        var inGame = false

        while (line != null) {
            val trimmedLine = line.trim()
            if (trimmedLine.startsWith("[")) {
                if (!inGame && currentMovesText.isNotEmpty()) {
                    processGame(currentMetadata, currentMovesText.toString())?.let { games.add(it) }
                    currentMetadata = mutableMapOf()
                    currentMovesText.setLength(0)
                }
                inGame = true
                val match = tagRegex.find(trimmedLine)
                if (match != null) {
                    currentMetadata[match.groupValues[1]] = match.groupValues[2]
                }
            } else if (trimmedLine.isNotEmpty()) {
                inGame = false
                currentMovesText.append(trimmedLine).append(" ")
            } else if (!inGame && currentMovesText.isNotEmpty()) {
                processGame(currentMetadata, currentMovesText.toString())?.let { games.add(it) }
                currentMetadata = mutableMapOf()
                currentMovesText.setLength(0)
            }
            line = reader.readLine()
        }

        if (currentMovesText.isNotEmpty()) {
            processGame(currentMetadata, currentMovesText.toString())?.let { games.add(it) }
        }

        return games
    }

    private fun processGame(metadata: Map<String, String>, movesText: String): PgnGame? {
        val white = metadata["White"] ?: "White"
        val black = metadata["Black"] ?: "Black"
        val date = metadata["Date"] ?: ""
        val event = metadata["Event"] ?: ""
        
        val title = if (event.isNotBlank()) {
            "$event: $white vs $black ($date)".trim()
        } else {
            "$white vs $black ($date)".trim()
        }

        val tokens = tokenize(movesText)
        val moves = parseMoves(tokens)
        
        return if (moves.isNotEmpty()) {
            PgnGame(title, moves)
        } else {
            null
        }
    }

    private fun tokenize(text: String): List<String> {
        val tokens = mutableListOf<String>()
        val sb = StringBuilder()
        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                c.isWhitespace() -> {
                    if (sb.isNotEmpty()) {
                        tokens.add(sb.toString())
                        sb.setLength(0)
                    }
                }
                c == '{' -> {
                    if (sb.isNotEmpty()) {
                        tokens.add(sb.toString())
                        sb.setLength(0)
                    }
                    val comment = StringBuilder()
                    i++
                    var depth = 1
                    while (i < text.length && depth > 0) {
                        if (text[i] == '{') depth++
                        else if (text[i] == '}') depth--
                        
                        if (depth > 0) comment.append(text[i])
                        i++
                    }
                    tokens.add("{$comment}")
                    continue
                }
                c == '(' || c == ')' -> {
                    if (sb.isNotEmpty()) {
                        tokens.add(sb.toString())
                        sb.setLength(0)
                    }
                    tokens.add(c.toString())
                }
                else -> sb.append(c)
            }
            i++
        }
        if (sb.isNotEmpty()) tokens.add(sb.toString())
        return tokens
    }

    private fun parseMoves(tokens: List<String>): List<PgnMove> {
        val moves = mutableListOf<PgnMove>()
        var i = 0
        while (i < tokens.size) {
            val token = tokens[i]
            when {
                token.startsWith("{") -> {
                    if (moves.isNotEmpty()) {
                        val lastMove = moves.last()
                        moves[moves.size - 1] = lastMove.copy(comment = token.substring(1, token.length - 1).trim())
                    }
                }
                token == "(" -> {
                    val variationTokens = mutableListOf<String>()
                    i++
                    var depth = 1
                    while (i < tokens.size && depth > 0) {
                        if (tokens[i] == "(") depth++
                        else if (tokens[i] == ")") depth--
                        
                        if (depth > 0) variationTokens.add(tokens[i])
                        i++
                    }
                    if (moves.isNotEmpty()) {
                        val lastMove = moves.last()
                        val variation = parseMoves(variationTokens)
                        if (variation.isNotEmpty()) {
                            moves[moves.size - 1] = lastMove.copy(variations = lastMove.variations + listOf(variation))
                        }
                    }
                    continue
                }
                token == ")" -> { /* Should not happen if balanced */ }
                else -> {
                    // Try to extract SAN move from token
                    // Handle move number prefix like "1.e4" or "1...e5"
                    var san = token.replace(Regex("^\\d+\\.+"), "")
                    
                    // Skip if it's a result, a standalone move number, or empty
                    if (san.isNotEmpty() && san !in results && !san.matches(Regex("\\d+"))) {
                        // Remove annotations like !, ?, !!, etc.
                        san = san.replace(Regex("[!\\?]+"), "")
                        
                        // Valid SAN characters (Piece, disambiguation, capture, square, promotion, check/mate)
                        if (san.isNotEmpty() && san.matches(Regex("[a-zA-Z0-9+#\\-=]+"))) {
                            moves.add(PgnMove(san = san))
                        }
                    }
                }
            }
            i++
        }
        return moves
    }

    companion object {
        private val tagRegex = Regex("\\[(\\w+)\\s+\"(.*)\"\\]")
        private val results = setOf("1-0", "0-1", "1/2-1/2", "*")
    }
}
