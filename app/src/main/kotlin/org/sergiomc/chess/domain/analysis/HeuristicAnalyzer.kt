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

    fun analyze(
        board: Array<Array<Piece?>>,
        stockfishEval: StockfishEngine.StockfishEval?,
        language: AppLanguage
    ): String {
        val sb = StringBuilder()

        // 1) Eval summary (if available)
        if (stockfishEval == null) {
            sb.append(if (language == AppLanguage.Spanish) "Evaluación: no disponible." else "Evaluation: not available.")
        } else if (stockfishEval.mateIn != null) {
            val m = stockfishEval.mateIn
            val winner = if (m >= 0) (if (language == AppLanguage.Spanish) "blancas" else "white") else (if (language == AppLanguage.Spanish) "negras" else "black")
            sb.append(if (language == AppLanguage.Spanish) "Evaluación: mate en ${kotlin.math.abs(m)} a favor de $winner." else "Evaluation: mate in ${kotlin.math.abs(m)} for $winner.")
        } else if (stockfishEval.centipawns != null) {
            val cp = stockfishEval.centipawns
            val pawns = "%.2f".format(kotlin.math.abs(cp / 100.0))
            val side = if (cp > 0) (if (language == AppLanguage.Spanish) "blancas" else "white") else if (cp < 0) (if (language == AppLanguage.Spanish) "negras" else "black") else (if (language == AppLanguage.Spanish) "igualadas" else "even")
            sb.append(if (language == AppLanguage.Spanish) "Evaluación: ${if (cp>0) "+" else ""}$cp centipawns (~$pawns peones) — ventaja para $side." else "Eval: ${if (cp>0) "+" else ""}$cp centipawns (~$pawns pawns) — advantage for $side.")
        } else {
            sb.append(if (language == AppLanguage.Spanish) "Evaluación: inconclusa." else "Evaluation: inconclusive.")
        }

        sb.append("\n")

        // Material
        val material = materialBalance(board)
        sb.append(if (language == AppLanguage.Spanish) "Balance material: $material (positivo favorece a blancas)." else "Material balance: $material (positive favors white).")
        sb.append("\n")

        // Mobility
        val (whiteMob, blackMob) = mobility(board)
        val mobDiff = whiteMob - blackMob
        if (kotlin.math.abs(mobDiff) > 5) {
            val who = if (mobDiff > 0) (if (language == AppLanguage.Spanish) "blancas" else "white") else (if (language == AppLanguage.Spanish) "negras" else "black")
            sb.append(if (language == AppLanguage.Spanish) "Movilidad: $who tiene una mayor movilidad ($whiteMob vs $blackMob)." else "Mobility: $who has greater mobility ($whiteMob vs $blackMob).")
            sb.append("\n")
        }

        // Center control (4 central squares + extended)
        val center = centerControl(board)
        if (center != 0) {
            val who = if (center > 0) (if (language == AppLanguage.Spanish) "blancas" else "white") else (if (language == AppLanguage.Spanish) "negras" else "black")
            sb.append(if (language == AppLanguage.Spanish) "Control del centro: $who controla más casillas centrales." else "Center control: $who controls more central squares.")
            sb.append("\n")
        }

        // Pawn structure: doubled/isolated
        val pawnIssues = pawnStructureIssues(board)
        if (pawnIssues.isNotEmpty()) {
            sb.append(if (language == AppLanguage.Spanish) "Estructura de peones: " else "Pawn structure: ")
            sb.append(pawnIssues.joinToString("; ") { it })
            sb.append("\n")
        }

        // Passed pawns (and their ranks)
        val passed = passedPawns(board)
        if (passed.white + passed.black > 0) {
            sb.append(if (language == AppLanguage.Spanish) "Peones pasados: blancas=${passed.white} (maxRank=${passed.maxWhiteRank}), negras=${passed.black} (maxRank=${passed.maxBlackRank})." else "Passed pawns: white=${passed.white} (maxRank=${passed.maxWhiteRank}), black=${passed.black} (maxRank=${passed.maxBlackRank}).")
            sb.append("\n")
        }

        // Bishop pair
        val bp = bishopPair(board)
        if (bp) {
            sb.append(if (language == AppLanguage.Spanish) "Ventaja: pareja de alfiles presente para alguna de las fuerzas." else "Advantage: bishop pair present for one side.")
            sb.append("\n")
        }

        // Rooks on open files
        val rooks = rooksOnOpenFiles(board)
        if (rooks.isNotEmpty()) {
            sb.append(if (language == AppLanguage.Spanish) "Torres en columnas abiertas: " else "Rooks on open files: ")
            sb.append(rooks.joinToString(", ") { it })
            sb.append("\n")
        }

        // Threats: high-value attacked pieces
        val threats = findTacticalThreats(board)
        if (threats.isNotEmpty()) {
            sb.append(if (language == AppLanguage.Spanish) "Amenazas tácticas: " else "Tactical threats: ")
            sb.append(threats.joinToString("; ") { it })
            sb.append("\n")
        }

        // King safety summary
        val ks = kingSafety(board, language)
        if (ks.isNotBlank()) {
            sb.append(ks)
        }

        return sb.toString().trim()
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

    private fun pawnStructureIssues(board: Array<Array<Piece?>>): List<String> {
        val issues = mutableListOf<String>()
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
        if (whiteDoubled > 0) issues.add("white doubled pawns=$whiteDoubled")
        if (blackDoubled > 0) issues.add("black doubled pawns=$blackDoubled")
        // isolated pawns
        fun isolated(files: IntArray, colorName: String): Int {
            var cnt = 0
            for (f in 0..7) {
                if (files[f] == 0) continue
                val hasNeighbor = (f-1 >=0 && files[f-1] > 0) || (f+1<=7 && files[f+1] > 0)
                if (!hasNeighbor) cnt += files[f]
            }
            return cnt
        }
        val wIso = isolated(whiteFiles, "white")
        val bIso = isolated(blackFiles, "black")
        if (wIso > 0) issues.add("white isolated pawns=$wIso")
        if (bIso > 0) issues.add("black isolated pawns=$bIso")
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
}

