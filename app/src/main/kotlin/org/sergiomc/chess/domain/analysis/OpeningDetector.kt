package org.sergiomc.chess.domain.analysis

import org.sergiomc.chess.AppLanguage
import java.io.InputStream
import java.util.concurrent.atomic.AtomicBoolean

/**
 * OpeningDetector: load a bundled openings database (JSON) and match sequences by prefix.
 * The DB can be expanded without touching UI code. If the JSON is missing or fails to parse,
 * a small set of heuristics is used as fallback.
 */
object OpeningDetector {
    private data class Entry(val nameEn: String?, val nameEs: String?, val eco: String?, val moves: List<String>)

    private val entries = mutableListOf<Entry>()
    private val loaded = AtomicBoolean(false)

    fun detectOpening(moves: List<String>, language: AppLanguage): String? {
        if (moves.isEmpty()) return null

        ensureLoaded()

        fun norm(s: String?): String? = s?.lowercase()?.replace("+", "")?.replace("#", "")?.trim()
        val normMoves = moves.map { norm(it) ?: "" }

        // Try DB matches (prefer longest match)
        var best: Entry? = null
        for (e in entries) {
            val eNorm = e.moves.map { norm(it) ?: "" }
            if (eNorm.size <= normMoves.size) {
                if (normMoves.take(eNorm.size) == eNorm) {
                    if (best == null || eNorm.size > best.moves.size) best = e
                }
            }
        }

        if (best != null) {
            val nm = if (language == AppLanguage.Spanish) best.nameEs ?: best.nameEn else best.nameEn ?: best.nameEs
            return if (best.eco != null) "$nm (${best.eco})" else nm
        }

        // Fallback heuristics
        val first = normMoves.getOrNull(0)
        val second = normMoves.getOrNull(1)
        val third = normMoves.getOrNull(2)
        val fourth = normMoves.getOrNull(3)

        if (first == "e4" && second == "e5" && third == "nf3" && fourth == "nc6")
            return if (language == AppLanguage.Spanish) "Apertura: Apertura Española / Ruy López" else "Opening: Ruy Lopez (Spanish Opening)"
        if (first == "e4" && second == "c5")
            return if (language == AppLanguage.Spanish) "Apertura: Defensa Siciliana" else "Opening: Sicilian Defense"
        if (first == "e4" && second == "e6")
            return if (language == AppLanguage.Spanish) "Apertura: Defensa Francesa" else "Opening: French Defense"
        if (first == "e4" && second == "c6")
            return if (language == AppLanguage.Spanish) "Apertura: Defensa Caro-Kann" else "Opening: Caro-Kann Defense"
        if (first == "d4" && second == "d5" && third == "c4")
            return if (language == AppLanguage.Spanish) "Apertura: Gambito de Dama" else "Opening: Queen's Gambit"
        if (first == "d4" && second == "nf6" && third == "c4" && fourth == "e6")
            return if (language == AppLanguage.Spanish) "Apertura: Defensa India de Dama (familia India)" else "Opening: Indian Defense family"
        if (first == "c4")
            return if (language == AppLanguage.Spanish) "Apertura: Inglesa" else "Opening: English Opening"

        return moves.take(4).joinToString(" ") { it }
    }

    private fun ensureLoaded() {
        if (loaded.get()) return
        synchronized(loaded) {
            if (loaded.get()) return
            // Try multiple bundled resources: the curated `openings.json` and any
            // generated `openings_wikipedia.json` produced by the scraper.
            val candidatePaths = listOf(
                "/org/sergiomc/chess/domain/analysis/openings.json",
                "/org/sergiomc/chess/domain/analysis/openings_wikipedia.json"
            )
            for (path in candidatePaths) {
                val stream: InputStream? = OpeningDetector::class.java.getResourceAsStream(path)
                if (stream != null) {
                    try {
                        val text = stream.bufferedReader().use { it.readText() }
                        parseJson(text)
                    } catch (_: Exception) {
                        // ignore parse errors for this resource and continue
                    }
                }
            }
            loaded.set(true)
        }
    }

    // Minimal ad-hoc JSON parser for the expected format. It's intentionally small to
    // avoid adding a JSON dependency; the format is an array of objects with
    // name_en, name_es, eco (optional) and moves (array of strings).
    private fun parseJson(text: String) {
        try {
            val entryRe = Regex("\\{(.*?)\\}", RegexOption.DOT_MATCHES_ALL)
            val nameEnRe = Regex("\\\"name_en\\\"\\s*:\\s*\\\"([^\\\"]*)\\\"")
            val nameEsRe = Regex("\\\"name_es\\\"\\s*:\\s*\\\"([^\\\"]*)\\\"")
            val ecoRe = Regex("\\\"eco\\\"\\s*:\\s*\\\"([^\\\"]*)\\\"")
            val movesRe = Regex("\\\"moves\\\"\\s*:\\s*\\[(.*?)\\]", RegexOption.DOT_MATCHES_ALL)
            val strRe = Regex("\\\"([^\\\"]*)\\\"")

            for (m in entryRe.findAll(text)) {
                val block = m.groupValues[1]
                val nameEn = nameEnRe.find(block)?.groupValues?.get(1)
                val nameEs = nameEsRe.find(block)?.groupValues?.get(1)
                val eco = ecoRe.find(block)?.groupValues?.get(1)
                val movesBlock = movesRe.find(block)?.groupValues?.get(1)
                val moves = if (movesBlock != null) {
                    strRe.findAll(movesBlock).map { it.groupValues[1] }.toList()
                } else emptyList()

                if ((nameEn != null || nameEs != null) && moves.isNotEmpty()) {
                    entries.add(Entry(nameEn, nameEs, eco, moves))
                }
            }

            entries.sortByDescending { it.moves.size }
        } catch (_: Exception) {
            // ignore
        }
    }
}

