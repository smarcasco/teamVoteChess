package org.sergiomc.chess.domain.analysis

import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.domain.model.*
import org.sergiomc.chess.domain.usecase.ChessLogic
import org.sergiomc.chess.domain.usecase.StockfishEngine

/**
 * Lightweight deterministic heuristic analyzer that produces a concise, verifiable
 * explanation string describing who is better and which concrete facts support it.
 * Designed to run on-device and be easy to test.
 */
object HeuristicAnalyzer {
    // Piece values in pawns
    private val values = mapOf(
        PieceType.Pawn to 1,
        PieceType.Knight to 3,
        PieceType.Bishop to 3,
        PieceType.Rook to 5,
        PieceType.Queen to 9,
        PieceType.King to 0
    )

    // Typed representation of pawn-structure issues to avoid string parsing when rendering
    sealed class PawnIssue {
        data class Doubled(val color: PieceColor, val count: Int) : PawnIssue()
        data class Isolated(val color: PieceColor, val count: Int) : PawnIssue()
    }

    data class HeuristicResult(
        val evalSummary: String?,
        val materialBalance: Int,
        val whiteMobility: Int,
        val blackMobility: Int,
        val centerControlDiff: Int,
        val pawnStructureIssues: List<PawnIssue>,
        val passedWhite: Int,
        val passedBlack: Int,
        val maxWhitePassedRank: Int,
        val maxBlackPassedRank: Int,
        val bishopPairPresent: Boolean,
        val rooksOnOpenFiles: List<String>,
        val tacticalThreats: List<String>,
        val kingSafetySummary: String?
    )

    fun getMoveClassification(
        userEval: StockfishEngine.StockfishEval,
        bestEval: StockfishEngine.StockfishEval,
        isWhiteTurn: Boolean
    ): String {
        val userCp = evalToCp(userEval)
        val bestCp = evalToCp(bestEval)

        // Normalize evaluation loss: positive is bad for the player whose turn it is
        val loss = if (isWhiteTurn) bestCp - userCp else userCp - bestCp
        
        return when {
            // Un blunder es una pérdida masiva (ej. una pieza entera o peor)
            loss >= 300 -> "blunder"
            loss >= 150 -> "mistake"
            loss >= 70 -> "inaccuracy"
            loss >= 30 -> "good"
            loss >= 15 -> "excellent"
            loss >= 0 -> "best"
            else -> "brilliant" // Si loss es negativa, la posición mejoró sustancialmente
        }
    }

    private fun evalToCp(eval: StockfishEngine.StockfishEval): Int {
        if (eval.centipawns != null) return eval.centipawns
        val m = eval.mateIn ?: return 0
        // White perspective: positive is good for white
        return if (m > 0) 20000 - m else -20000 - m
    }

    fun getClassificationText(classification: String, language: AppLanguage): String {
        return when (classification) {
            "brilliant" -> org.sergiomc.chess.UiText.moveBrilliant(language)
            "great" -> org.sergiomc.chess.UiText.moveGreat(language)
            "best" -> org.sergiomc.chess.UiText.moveBest(language)
            "excellent" -> org.sergiomc.chess.UiText.moveExcellent(language)
            "good" -> org.sergiomc.chess.UiText.moveGood(language)
            "inaccuracy" -> org.sergiomc.chess.UiText.moveInaccuracy(language)
            "mistake" -> org.sergiomc.chess.UiText.moveMistake(language)
            "blunder" -> org.sergiomc.chess.UiText.moveBlunder(language)
            else -> ""
        }
    }

    // Public renderer: convert a structured HeuristicResult into a human-readable string
    fun toHumanReadable(result: HeuristicResult, language: AppLanguage, classification: String? = null): String {
        val sb = StringBuilder()
        
        // Add move classification if available
        if (classification != null) {
            val text = getClassificationText(classification, language)
            if (text.isNotEmpty()) {
                sb.append(if (language == AppLanguage.Spanish) "Calificación: $text" else "Classification: $text")
                sb.append("\n\n")
            }
        }

        if (!result.evalSummary.isNullOrBlank()) sb.append(
            if (language == AppLanguage.Spanish) {
                // Attempt a Spanish short translation when evalSummary is of the form produced below
                when {
                    result.evalSummary.startsWith("mate in") -> {
                        val parts = result.evalSummary.split(" ")
                        val m = parts.getOrNull(2) ?: "?"
                        val who = if (result.evalSummary.contains("white")) "blancas" else "negras"
                        "Evaluación: mate en $m a favor de $who."
                    }
                    result.evalSummary.contains("centipawns") -> "Evaluación: ${result.evalSummary}"
                    else -> result.evalSummary
                }
            } else result.evalSummary
        )
        sb.append("\n")
        sb.append(if (language == AppLanguage.Spanish) "Balance material: ${result.materialBalance} (positivo favorece a blancas)." else "Material balance: ${result.materialBalance} (positive favors white).")
        sb.append("\n")
        val mobDiff = result.whiteMobility - result.blackMobility
        if (kotlin.math.abs(mobDiff) > 5) {
            val who = if (mobDiff > 0) (if (language == AppLanguage.Spanish) "blancas" else "white") else (if (language == AppLanguage.Spanish) "negras" else "black")
            sb.append(if (language == AppLanguage.Spanish) "Movilidad: $who tiene una mayor movilidad (${result.whiteMobility} vs ${result.blackMobility})." else "Mobility: $who has greater mobility (${result.whiteMobility} vs ${result.blackMobility}).")
            sb.append("\n")
        }
        if (result.centerControlDiff != 0) {
            val who = if (result.centerControlDiff > 0) (if (language == AppLanguage.Spanish) "blancas" else "white") else (if (language == AppLanguage.Spanish) "negras" else "black")
            sb.append(if (language == AppLanguage.Spanish) "Control del centro: $who controla más casillas centrales." else "Center control: $who controls more central squares.")
            sb.append("\n")
        }
        if (result.pawnStructureIssues.isNotEmpty()) {
            sb.append(if (language == AppLanguage.Spanish) "Estructura de peones: " else "Pawn structure: ")
            val localizedIssues = result.pawnStructureIssues.map { localizePawnIssue(it, language) }
            sb.append(localizedIssues.joinToString("; "))
            sb.append("\n")
        }
        if (result.passedWhite + result.passedBlack > 0) {
            sb.append(if (language == AppLanguage.Spanish) "Peones pasados: blancas=${result.passedWhite} (maxRank=${result.maxWhitePassedRank}), negras=${result.passedBlack} (maxRank=${result.maxBlackPassedRank})." else "Passed pawns: white=${result.passedWhite} (maxRank=${result.maxWhitePassedRank}), black=${result.passedBlack} (maxRank=${result.maxBlackPassedRank}).")
            sb.append("\n")
        }
        if (result.bishopPairPresent) {
            sb.append(if (language == AppLanguage.Spanish) "Ventaja: pareja de alfiles presente para alguna de las fuerzas." else "Advantage: bishop pair present for one side.")
            sb.append("\n")
        }
        if (result.rooksOnOpenFiles.isNotEmpty()) {
            sb.append(if (language == AppLanguage.Spanish) "Torres en columnas abiertas: " else "Rooks on open files: ")
            sb.append(result.rooksOnOpenFiles.joinToString(", "))
            sb.append("\n")
        }
        if (result.tacticalThreats.isNotEmpty()) {
            val localized = result.tacticalThreats.map { localizeThreat(it, language) }
            sb.append(if (language == AppLanguage.Spanish) "Amenazas tácticas: " else "Tactical threats: ")
            sb.append(localized.joinToString("; "))
            sb.append("\n")
        }
        if (!result.kingSafetySummary.isNullOrBlank()) sb.append(result.kingSafetySummary)
        return sb.toString().trim()
    }

    fun analyze(
        board: Array<Array<Piece?>>,
        stockfishEval: StockfishEngine.StockfishEval?
    ): HeuristicResult {
        // Build structured result; language-specific rendering is delegated to toHumanReadable
        // Eval summary (string in English; translation handled when rendering)
        val evalSummary = if (stockfishEval == null) null else if (stockfishEval.mateIn != null) {
            val m = stockfishEval.mateIn
            if (m >= 0) "mate in ${kotlin.math.abs(m)} for white" else "mate in ${kotlin.math.abs(m)} for black"
        } else if (stockfishEval.centipawns != null) {
            val cp = stockfishEval.centipawns
            val pawns = "%.2f".format(kotlin.math.abs(cp / 100.0))
            "${if (cp>0) "+" else ""}$cp centipawns (~$pawns pawns)"
        } else null

        val material = materialBalance(board)
        val (whiteMob, blackMob) = mobility(board)
        val center = centerControl(board)
        val pawnIssues = pawnStructureIssues(board)
        val passed = passedPawns(board)
        val bp = bishopPair(board)
        val rooks = rooksOnOpenFiles(board)
        val threats = findTacticalThreats(board)
        val ks = kingSafety(board, AppLanguage.English)

        return HeuristicResult(
            evalSummary = evalSummary,
            materialBalance = material,
            whiteMobility = whiteMob,
            blackMobility = blackMob,
            centerControlDiff = center,
            pawnStructureIssues = pawnIssues,
            passedWhite = passed.white,
            passedBlack = passed.black,
            maxWhitePassedRank = passed.maxWhiteRank,
            maxBlackPassedRank = passed.maxBlackRank,
            bishopPairPresent = bp,
            rooksOnOpenFiles = rooks,
            tacticalThreats = threats,
            kingSafetySummary = ks
        )
    }

    private fun materialBalance(board: Array<Array<Piece?>>): Int {
        var score = 0
        for (r in 0..7) for (c in 0..7) {
            val p = board[r][c] ?: continue
            val v = values[p.type] ?: 0
            score += if (p.color == PieceColor.White) v else -v
        }
        return score
    }

    private fun mobility(board: Array<Array<Piece?>>): Pair<Int, Int> {
        var white = 0; var black = 0
        for (r in 0..7) for (c in 0..7) {
            val p = board[r][c] ?: continue
            val moves = ChessLogic.legalMovesForPiece(board, r, c, emptyList())
            if (p.color == PieceColor.White) white += moves.size else black += moves.size
        }
        return white to black
    }

    private fun centerControl(board: Array<Array<Piece?>>): Int {
        val centerSquares = listOf(Pair(3,3), Pair(3,4), Pair(4,3), Pair(4,4))
        var white = 0; var black = 0
        for (sq in centerSquares) {
            val p = board[sq.first][sq.second]
            if (p != null) {
                if (p.color == PieceColor.White) white++ else black++
            } else {
                // count attacks to empty center squares
                if (ChessLogic.isSquareAttacked(board, sq.first, sq.second, PieceColor.White)) white++
                if (ChessLogic.isSquareAttacked(board, sq.first, sq.second, PieceColor.Black)) black++
            }
        }
        return white - black
    }

    private fun pawnStructureIssues(board: Array<Array<Piece?>>): List<PawnIssue> {
        val issues = mutableListOf<PawnIssue>()
        // per-file counts
        val whiteFiles = IntArray(8)
        val blackFiles = IntArray(8)
        for (r in 0..7) for (c in 0..7) {
            val p = board[r][c] ?: continue
            if (p.type != PieceType.Pawn) continue
            if (p.color == PieceColor.White) whiteFiles[c]++ else blackFiles[c]++
        }
        // doubled pawns
        val whiteDoubled = whiteFiles.count { it > 1 }
        val blackDoubled = blackFiles.count { it > 1 }
        if (whiteDoubled > 0) issues.add(PawnIssue.Doubled(PieceColor.White, whiteDoubled))
        if (blackDoubled > 0) issues.add(PawnIssue.Doubled(PieceColor.Black, blackDoubled))
        // isolated pawns
        fun isolated(files: IntArray): Int {
            var cnt = 0
            for (f in 0..7) {
                if (files[f] == 0) continue
                val hasNeighbor = (f-1 >=0 && files[f-1] > 0) || (f+1<=7 && files[f+1] > 0)
                if (!hasNeighbor) cnt += files[f]
            }
            return cnt
        }
        val wIso = isolated(whiteFiles)
        val bIso = isolated(blackFiles)
        if (wIso > 0) issues.add(PawnIssue.Isolated(PieceColor.White, wIso))
        if (bIso > 0) issues.add(PawnIssue.Isolated(PieceColor.Black, bIso))
        return issues
    }

    private data class PassedInfo(val white: Int, val black: Int, val maxWhiteRank: Int, val maxBlackRank: Int)

    private fun passedPawns(board: Array<Array<Piece?>>): PassedInfo {
        var white = 0; var black = 0; var maxWhiteRank = 0; var maxBlackRank = 7
        for (r in 0..7) for (c in 0..7) {
            val p = board[r][c] ?: continue
            if (p.type != PieceType.Pawn) continue
            val file = c
            if (p.color == PieceColor.White) {
                var isPassed = true
                // any black pawn ahead on same or adjacent file
                for (rr in 0..r-1) {
                    for (fc in (file-1)..(file+1)) {
                        if (fc in 0..7) {
                            val q = board[rr][fc]
                            if (q != null && q.type == PieceType.Pawn && q.color == PieceColor.Black) { isPassed = false; break }
                        }
                    }
                    if (!isPassed) break
                }
                if (isPassed) {
                    white++; maxWhiteRank = maxWhiteRank.coerceAtLeast(8 - r)
                }
            } else {
                var isPassed = true
                for (rr in r+1..7) {
                    for (fc in (file-1)..(file+1)) {
                        if (fc in 0..7) {
                            val q = board[rr][fc]
                            if (q != null && q.type == PieceType.Pawn && q.color == PieceColor.White) { isPassed = false; break }
                        }
                    }
                    if (!isPassed) break
                }
                if (isPassed) {
                    black++; maxBlackRank = maxBlackRank.coerceAtMost(8 - r)
                }
            }
        }
        return PassedInfo(white, black, if (white==0) 0 else maxWhiteRank, if (black==0) 0 else maxBlackRank)
    }

    private fun bishopPair(board: Array<Array<Piece?>>): Boolean {
        var w = 0; var b = 0
        for (r in 0..7) for (c in 0..7) {
            val p = board[r][c] ?: continue
            if (p.type == PieceType.Bishop) {
                if (p.color == PieceColor.White) w++ else b++
            }
        }
        return w >= 2 || b >= 2
    }

    private fun rooksOnOpenFiles(board: Array<Array<Piece?>>): List<String> {
        val res = mutableListOf<String>()
        for (r in 0..7) for (c in 0..7) {
            val p = board[r][c] ?: continue
            if (p.type != PieceType.Rook) continue
            var pawnOnFile = false
            for (rr in 0..7) {
                val q = board[rr][c]
                if (q != null && q.type == PieceType.Pawn) { pawnOnFile = true; break }
            }
            if (!pawnOnFile) {
                res.add("${if (p.color==PieceColor.White) "W" else "B"} R at ${'a'+c}${8-r}")
            }
        }
        return res
    }

    private fun findTacticalThreats(board: Array<Array<Piece?>>): List<String> {
        val out = mutableListOf<String>()
        for (r in 0..7) for (c in 0..7) {
            val p = board[r][c] ?: continue
            val defenders = mutableListOf<Pair<Int,Int>>()
            val attackers = mutableListOf<Pair<Int,Int>>()
            for (ar in 0..7) for (ac in 0..7) {
                val q = board[ar][ac] ?: continue
                if (q.color != p.color) {
                    val moves = ChessLogic.legalMovesForPiece(board, ar, ac, emptyList())
                    if (moves.contains(Pair(r,c))) attackers.add(ar to ac)
                } else if (!(ar==r && ac==c)) {
                    val moves = ChessLogic.legalMovesForPiece(board, ar, ac, emptyList())
                    if (moves.contains(Pair(r,c))) defenders.add(ar to ac)
                }
            }
            if (attackers.isNotEmpty() && defenders.isEmpty()) {
                // attacked and undefended
                out.add("${pieceName(p)}@${'a'+c}${8-r} attacked by ${attackers.size} (undefended)")
            } else if (attackers.isNotEmpty()) {
                // Check for unfavorable trades: attacker value > piece value
                val pval = values[p.type] ?: 0
                val strongAttacker = attackers.any { arac ->
                    val q = board[arac.first][arac.second]!!
                    val qv = values[q.type] ?: 0
                    qv > pval
                }
                if (strongAttacker) {
                    out.add("${pieceName(p)}@${'a'+c}${8-r} can be captured by higher-value piece")
                }
            }
        }
        return out
    }

    private fun kingSafety(board: Array<Array<Piece?>>, language: AppLanguage): String {
        var wKing: Pair<Int,Int>? = null
        var bKing: Pair<Int,Int>? = null
        for (r in 0..7) for (c in 0..7) {
            val p = board[r][c] ?: continue
            if (p.type == PieceType.King) {
                if (p.color == PieceColor.White) wKing = r to c else bKing = r to c
            }
        }
        fun danger(k: Pair<Int,Int>? , enemy: PieceColor): Int {
            if (k == null) return 0
            var cnt = 0
            for (dr in -2..2) for (dc in -2..2) {
                val rr = k.first + dr; val cc = k.second + dc
                if (rr in 0..7 && cc in 0..7) {
                    val q = board[rr][cc]
                    if (q != null && q.color == enemy) cnt++
                }
            }
            return cnt
        }
        val wDanger = danger(wKing, PieceColor.Black)
        val bDanger = danger(bKing, PieceColor.White)
        return when {
            wDanger > bDanger + 2 -> if (language == AppLanguage.Spanish) "Seguridad de rey: rey blanco en peligro relativo (ataques cerca=$wDanger)." else "King safety: white king relatively unsafe (near attackers=$wDanger)."
            bDanger > wDanger + 2 -> if (language == AppLanguage.Spanish) "Seguridad de rey: rey negro en peligro relativo (ataques cerca=$bDanger)." else "King safety: black king relatively unsafe (near attackers=$bDanger)."
            else -> if (language == AppLanguage.Spanish) "Seguridad de rey: similar para ambos (white=$wDanger, black=$bDanger)." else "King safety: similar for both (white=$wDanger, black=$bDanger)."
        }
    }

    private fun pieceName(p: Piece): String = when (p.type) {
        PieceType.King -> "K"
        PieceType.Queen -> "Q"
        PieceType.Rook -> "R"
        PieceType.Bishop -> "B"
        PieceType.Knight -> "N"
        PieceType.Pawn -> "P"
    }

    // Localize a single tactical threat string produced by findTacticalThreats
    fun localizeThreat(threat: String, language: AppLanguage): String {
        // Expected english patterns like: "P@f7 attacked by 2 (undefended)" or
        // "Q@e4 can be captured by higher-value piece"
        val re = Regex("^([A-Z])@([a-h][1-8]) (.*)")
        val m = re.find(threat)
        if (m != null) {
            val code = m.groupValues[1]
            val square = m.groupValues[2]
            val rest = m.groupValues[3]
            val name = when (code) {
                "P" -> if (language == AppLanguage.Spanish) "Peon" else "Pawn"
                "N" -> if (language == AppLanguage.Spanish) "Caballo" else "Knight"
                "B" -> if (language == AppLanguage.Spanish) "Alfil" else "Bishop"
                "R" -> if (language == AppLanguage.Spanish) "Torre" else "Rook"
                "Q" -> if (language == AppLanguage.Spanish) "Dama" else "Queen"
                "K" -> if (language == AppLanguage.Spanish) "Rey" else "King"
                else -> code
            }
            // Translate common fragments
            var details = rest
            if (language == AppLanguage.Spanish) {
                details = details.replace("attacked by", "atacado por")
                details = details.replace("undefended", "sin defender")
                details = details.replace("can be captured by higher-value piece", "puede ser capturado por pieza de mayor valor")
                // Build Spanish: "Peon en f7 atacado por 2 (sin defender)"
                return "$name en $square $details"
            } else {
                // English: "Pawn on f7 attacked by 2 (undefended)"
                details = details.replace("attacked by", "attacked by") // no-op, keep
                return "$name on $square $details"
            }
        }
        // Fallback: do a minimal replacement
        return if (language == AppLanguage.Spanish) threat.replace("undefended", "sin defender") else threat
    }

    // Localize a typed PawnIssue into a user-friendly string
    fun localizePawnIssue(issue: PawnIssue, language: AppLanguage): String {
        if (language != AppLanguage.Spanish) {
            return when (issue) {
                is PawnIssue.Doubled -> "${if (issue.color==PieceColor.White) "White" else "Black"} doubled pawns=${issue.count}"
                is PawnIssue.Isolated -> "${if (issue.color==PieceColor.White) "White" else "Black"} isolated pawns=${issue.count}"
            }
        }
        val colorPart = when (issue) {
            is PawnIssue.Doubled -> if (issue.color == PieceColor.White) "del blanco" else "del negro"
            is PawnIssue.Isolated -> if (issue.color == PieceColor.White) "del blanco" else "del negro"
        }
        val kind = when (issue) {
            is PawnIssue.Doubled -> "peones doblados"
            is PawnIssue.Isolated -> "peones aislados"
        }
        val count = when (issue) {
            is PawnIssue.Doubled -> issue.count
            is PawnIssue.Isolated -> issue.count
        }
        return "$kind $colorPart=$count"
    }
}

