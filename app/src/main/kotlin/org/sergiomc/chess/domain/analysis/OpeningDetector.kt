package org.sergiomc.chess.domain.analysis

import org.sergiomc.chess.AppLanguage

/**
 * Lightweight opening detector. Kept simple for now; will be extended with a larger
 * opening database (ECO codes, patterns, learned models, etc.) later.
 */
object OpeningDetector {
    /**
     * Detect a short human-readable opening name (localized) from a list of SAN moves.
     * Returns null when no moves are provided.
     */
    fun detectOpening(moves: List<String>, language: AppLanguage): String? {
        if (moves.isEmpty()) return null

        fun norm(s: String?): String? = s?.lowercase()?.replace("+", "")?.replace("#", "")?.trim()

        val first = norm(moves.getOrNull(0))
        val second = norm(moves.getOrNull(1))
        val third = norm(moves.getOrNull(2))
        val fourth = norm(moves.getOrNull(3))

        // Simple patterns (expand later)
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

        // fallback: show the first up to 4 SAN moves as a short preview
        return moves.take(4).joinToString(" ") { it }
    }
}

