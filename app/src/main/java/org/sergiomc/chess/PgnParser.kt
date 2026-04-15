package org.sergiomc.chess

import java.io.BufferedReader

class PgnParser {
    data class PgnGame(val title: String, val moves: List<String>)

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
                    // This shouldn't really happen in standard PGN, but just in case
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
                // Empty line after moves signifies end of game
                processGame(currentMetadata, currentMovesText.toString())?.let { games.add(it) }
                currentMetadata = mutableMapOf()
                currentMovesText.setLength(0)
            }
            line = reader.readLine()
        }

        // Handle last game if file doesn't end with empty line
        if (currentMovesText.isNotEmpty()) {
            processGame(currentMetadata, currentMovesText.toString())?.let { games.add(it) }
        }

        return games
    }

    private fun processGame(metadata: Map<String, String>, movesText: String): PgnGame? {
        val white = metadata["White"] ?: "White"
        val black = metadata["Black"] ?: "Black"
        val date = metadata["Date"] ?: ""
        val title = "$white vs $black ($date)".trim()

        val moves = cleanMoves(movesText)
        return if (moves.isNotEmpty()) {
            PgnGame(title, moves)
        } else {
            null
        }
    }

    private fun cleanMoves(text: String): List<String> {
        var cleaned = text
        // Remove comments { ... }
        cleaned = removeComments(cleaned, '{', '}')
        // Remove RAV ( ... )
        cleaned = removeComments(cleaned, '(', ')')
        
        // Remove line comments ; ...
        cleaned = cleaned.lines().joinToString(" ") { it.replace(Regex(";.*"), "") }

        // Remove move numbers (e.g., 1. 1... 10. )
        cleaned = cleaned.replace(Regex("""\d+\.+\s*"""), " ")
        // Remove NAGs (e.g., \$\d+)
        cleaned = cleaned.replace(Regex("""\$\d+"""), " ")
        // Remove annotations
        cleaned = cleaned.replace(Regex("""[!\?]"""), "")
        
        // Split by whitespace and filter out results
        return cleaned.split(Regex("""\s+"""))
            .filter { it.isNotBlank() && it !in results && it.matches(Regex("""[a-zA-Z0-9+#\-=]+""")) }
    }

    private fun removeComments(text: String, startChar: Char, endChar: Char): String {
        val sb = StringBuilder()
        var depth = 0
        for (char in text) {
            if (char == startChar) {
                depth++
            } else if (char == endChar) {
                if (depth > 0) depth--
            } else if (depth == 0) {
                sb.append(char)
            }
        }
        return sb.toString()
    }

    companion object {
        private val tagRegex = Regex("""\[(\w+)\s+"(.*)"\]""")
        private val results = setOf("1-0", "0-1", "1/2-1/2", "*")
    }
}
