package org.sergiomc.chess.data

import org.sergiomc.chess.domain.model.PgnGame
import org.sergiomc.chess.domain.model.PgnMove
import java.io.BufferedReader

class PgnParser {

    // maxMovesToParse: if >0, stop parsing moves after this many SAN moves (useful for opening detection)
    fun parse(reader: BufferedReader, skipMoves: Boolean = false, maxMovesToParse: Int = -1): List<PgnGame> {
        val games = mutableListOf<PgnGame>()
        var line: String? = reader.readLine()
        var currentMetadata = mutableMapOf<String, String>()
        val currentMovesText = StringBuilder()
        var inMetadata = false

        while (line != null) {
            val trimmedLine = line.trim()
            if (trimmedLine.startsWith("[")) {
                if (!inMetadata && currentMetadata.isNotEmpty()) {
                    processGame(currentMetadata, currentMovesText.toString(), skipMoves, maxMovesToParse)?.let { games.add(it) }
                    currentMetadata = mutableMapOf()
                    currentMovesText.setLength(0)
                }
                inMetadata = true
                val match = tagRegex.find(trimmedLine)
                if (match != null) {
                    currentMetadata[match.groupValues[1]] = match.groupValues[2]
                }
            } else if (trimmedLine.isNotEmpty()) {
                inMetadata = false
                currentMovesText.append(trimmedLine).append(" ")
            }
            line = reader.readLine()
        }

        if (currentMetadata.isNotEmpty() || currentMovesText.isNotEmpty()) {
            processGame(currentMetadata, currentMovesText.toString(), skipMoves, maxMovesToParse)?.let { games.add(it) }
        }

        return games
    }

    private fun processGame(metadata: Map<String, String>, movesText: String, skipMoves: Boolean, maxMovesToParse: Int): PgnGame? {
        val white = metadata["White"] ?: "White"
        val black = metadata["Black"] ?: "Black"
        val result = metadata["Result"] ?: ""
        val date = metadata["Date"] ?: ""
        val event = metadata["Event"] ?: ""
        
        val datePart = if (date.isNotBlank()) " ($date)" else ""
        val title = if (event.isNotBlank()) {
            "$event: $white vs $black$datePart".trim()
        } else {
            "$white vs $black$datePart".trim()
        }

        if (skipMoves) {
            return PgnGame(title, white, black, emptyList(), if (result.isNotBlank()) result else null)
        }

        val tokens = tokenize(movesText)
        val moves = parseMoves(tokens, maxMovesToParse)

        return if (moves.isNotEmpty()) {
            PgnGame(title, white, black, moves, if (result.isNotBlank()) result else null)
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

    private fun parseMoves(tokens: List<String>, maxMoves: Int = -1): List<PgnMove> {
        val moves = mutableListOf<PgnMove>()
        var i = 0
        while (i < tokens.size) {
            val token = tokens[i]
            if (token.isEmpty()) { i++; continue }
            
            when {
                token[0] == '{' -> {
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
                    var san = token
                    // Skip move number prefixes (e.g., "1.", "1...")
                    if (san[0].isDigit()) {
                        val lastDot = san.lastIndexOf('.')
                        if (lastDot != -1) {
                            san = san.substring(lastDot + 1)
                        } else if (san.all { it.isDigit() }) {
                            san = "" // Just a number
                        }
                    }
                    
                            if (san.isNotEmpty() && san !in results) {
                        // Remove annotations
                        if (san.contains('!') || san.contains('?')) {
                            san = san.filter { it != '!' && it != '?' }
                        }
                        
                        // Basic SAN validation
                            if (san.isNotEmpty() && san.all { it.isLetterOrDigit() || it == '+' || it == '#' || it == '-' || it == '=' }) {
                                moves.add(PgnMove(san = san))
                                if (maxMoves > 0 && moves.size >= maxMoves) return moves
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
        private val moveNumberPrefixRegex = Regex("^\\d+\\.+")
        private val moveNumberOnlyRegex = Regex("\\d+")
        private val annotationsRegex = Regex("[!\\?]+")
        private val sanCharsRegex = Regex("[a-zA-Z0-9+#\\-=]+")
    }
}
