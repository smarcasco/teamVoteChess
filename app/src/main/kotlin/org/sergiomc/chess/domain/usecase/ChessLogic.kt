package org.sergiomc.chess.domain.usecase

import org.sergiomc.chess.domain.model.*

object ChessLogic {
    const val INITIAL_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

    fun initialBoard(): Array<Array<Piece?>> {
        return boardFromFen(INITIAL_FEN)!!
    }

    fun boardFromFen(fen: String): Array<Array<Piece?>>? {
        val board = Array(8) { arrayOfNulls<Piece>(8) }
        val parts = fen.split(" ")
        if (parts.isEmpty()) return null
        val rows = parts[0].split("/")
        if (rows.size != 8) return null
        for (r in 0 until 8) {
            var c = 0
            for (char in rows[r]) {
                if (char.isDigit()) {
                    c += char.toString().toInt()
                } else {
                    board[r][c] = pieceFromFenChar(char)
                    c++
                }
            }
        }
        return board
    }

    fun turnFromFen(fen: String): String {
        val parts = fen.split(" ")
        return if (parts.size > 1 && parts[1] == "b") "black" else "white"
    }

    fun pieceFromFenChar(char: Char): Piece? {
        val color = if (char.isUpperCase()) PieceColor.White else PieceColor.Black
        val type = when (char.lowercaseChar()) {
            'k' -> PieceType.King
            'q' -> PieceType.Queen
            'r' -> PieceType.Rook
            'b' -> PieceType.Bishop
            'n' -> PieceType.Knight
            'p' -> PieceType.Pawn
            else -> return null
        }
        return Piece(color, type)
    }

    fun isCheckmate(board: Array<Array<Piece?>>, color: PieceColor, moveHistory: List<Pair<Pair<Int, Int>, Pair<Int, Int>>> = emptyList(), castlingRights: CastlingRights? = null): Boolean {
        if (!isInCheck(board, color)) return false
        for (r in 0..7) {
            for (c in 0..7) {
                val p = board[r][c]
                if (p?.color == color) {
                    val moves = legalMovesForPiece(board, r, c, moveHistory, castlingRights)
                    if (moves.isNotEmpty()) return false
                }
            }
        }
        return true
    }

    fun isStalemate(board: Array<Array<Piece?>>, color: PieceColor, moveHistory: List<Pair<Pair<Int, Int>, Pair<Int, Int>>> = emptyList(), castlingRights: CastlingRights? = null): Boolean {
        if (isInCheck(board, color)) return false
        for (r in 0..7) {
            for (c in 0..7) {
                val p = board[r][c]
                if (p?.color == color) {
                    val moves = legalMovesForPiece(board, r, c, moveHistory, castlingRights)
                    if (moves.isNotEmpty()) return false
                }
            }
        }
        return true
    }

    fun isInsufficientMaterial(board: Array<Array<Piece?>>): Boolean {
        val pieces = mutableListOf<Piece>()
        for (r in 0..7) {
            for (c in 0..7) {
                board[r][c]?.let { pieces.add(it) }
            }
        }
        if (pieces.size <= 2) return true // King vs King
        if (pieces.size == 3) {
            val nonKing = pieces.find { it.type != PieceType.King }
            if (nonKing?.type == PieceType.Knight || nonKing?.type == PieceType.Bishop) return true
        }
        return false
    }

    fun isMoveMatch(san: String, from: Pair<Int, Int>, to: Pair<Int, Int>, board: Array<Array<Piece?>>, moveHistory: List<Pair<Pair<Int, Int>, Pair<Int, Int>>> = emptyList()): Boolean {
        val color = board[from.first][from.second]?.color ?: return false
        val move = findMoveFromSan(board, san, color, moveHistory)
        return move?.first == from && move?.second == to
    }

    fun boardSquare(row: Int, col: Int): String {
        val file = ('a' + col)
        val rank = 8 - row
        return "$file$rank"
    }

    fun squareToRowCol(square: String): Pair<Int, Int>? {
        if (square.length < 2) return null
        val col = square[0] - 'a'
        val row = 8 - (square[1] - '0')
        if (row !in 0..7 || col !in 0..7) return null
        return Pair(row, col)
    }

    fun isInside(row: Int, col: Int): Boolean = row in 0..7 && col in 0..7

    // ── Chess960 castling rights ──────────────────────────────────────────────
    data class CastlingRights(
        val whiteKingCol: Int = 4,
        val blackKingCol: Int = 4,
        val whiteKingsideRookCol: Int? = 7,
        val whiteQueensideRookCol: Int? = 0,
        val blackKingsideRookCol: Int? = 7,
        val blackQueensideRookCol: Int? = 0
    ) {
        companion object { val STANDARD = CastlingRights() }
        fun kingCol(color: PieceColor) = if (color == PieceColor.White) whiteKingCol else blackKingCol
        fun kingsideRookCol(color: PieceColor) = if (color == PieceColor.White) whiteKingsideRookCol else blackKingsideRookCol
        fun queensideRookCol(color: PieceColor) = if (color == PieceColor.White) whiteQueensideRookCol else blackQueensideRookCol
        val isChess960: Boolean get() = whiteKingCol != 4 || blackKingCol != 4 ||
            (whiteKingsideRookCol != null && whiteKingsideRookCol != 7) ||
            (whiteQueensideRookCol != null && whiteQueensideRookCol != 0) ||
            (blackKingsideRookCol != null && blackKingsideRookCol != 7) ||
            (blackQueensideRookCol != null && blackQueensideRookCol != 0)
    }

    /** Parses initial castling rights from a FEN string (board + castling field). */
    fun parseCastlingRightsFromFen(fen: String): CastlingRights {
        val board = boardFromFen(fen) ?: return CastlingRights.STANDARD
        val parts = fen.split(" ")
        val castlingPart = if (parts.size >= 3) parts[2] else "KQkq"

        var whiteKingCol = 4; var blackKingCol = 4
        for (c in 0..7) {
            if (board[7][c]?.type == PieceType.King && board[7][c]?.color == PieceColor.White) whiteKingCol = c
            if (board[0][c]?.type == PieceType.King && board[0][c]?.color == PieceColor.Black) blackKingCol = c
        }

        if (castlingPart == "-") return CastlingRights(
            whiteKingCol, blackKingCol, null, null, null, null)

        var wKS: Int? = null; var wQS: Int? = null; var bKS: Int? = null; var bQS: Int? = null
        for (ch in castlingPart) {
            when {
                ch == 'K' -> wKS = 7
                ch == 'Q' -> wQS = 0
                ch == 'k' -> bKS = 7
                ch == 'q' -> bQS = 0
                ch in 'A'..'H' -> { val col = ch - 'A'; if (col > whiteKingCol) wKS = col else wQS = col }
                ch in 'a'..'h' -> { val col = ch - 'a'; if (col > blackKingCol) bKS = col else bQS = col }
            }
        }
        return CastlingRights(whiteKingCol, blackKingCol, wKS, wQS, bKS, bQS)
    }

    fun movePiece(
        board: Array<Array<Piece?>>,
        from: Pair<Int, Int>,
        to: Pair<Int, Int>,
        promotionType: PieceType = PieceType.Queen,
        castlingRights: CastlingRights? = null
    ): Array<Array<Piece?>> {
        val newBoard = Array(8) { r -> Array(8) { c -> board[r][c] } }
        val piece = newBoard[from.first][from.second]

        // Handle Castling (standard and Chess960)
        if (piece?.type == PieceType.King) {
            val homeRow = if (piece.color == PieceColor.White) 7 else 0
            if (from.first == homeRow && to.first == homeRow) {
                val kingInitCol = castlingRights?.kingCol(piece.color) ?: 4
                val kingsideRookCol = castlingRights?.kingsideRookCol(piece.color)
                val queensideRookCol = castlingRights?.queensideRookCol(piece.color)
                
                // Castling is detected by: king moves from its initial column to 
                // col 6 (kingside), col 2 (queenside), or the rook's initial column.
                val isCastling = if (castlingRights != null)
                    from.second == kingInitCol && (to.second == 6 || to.second == 2 || to.second == kingsideRookCol || to.second == queensideRookCol)
                else
                    kotlin.math.abs(to.second - from.second) == 2

                if (isCastling) {
                    val isKingside = if (castlingRights != null) {
                        if (to.second == kingsideRookCol) true
                        else if (to.second == queensideRookCol) false
                        else if (to.second == 6) true
                        else if (to.second == 2) false
                        else to.second > kingInitCol
                    } else to.second == 6

                    val rookInitCol = if (castlingRights != null)
                        if (isKingside) kingsideRookCol else queensideRookCol
                    else
                        if (isKingside) 7 else 0
                    val newRookCol = if (isKingside) 5 else 3
                    if (rookInitCol != null) {
                        val rookPiece = newBoard[homeRow][rookInitCol]
                        val newKingCol = if (isKingside) 6 else 2
                        val newRookCol = if (isKingside) 5 else 3

                        // Clear both origin squares first (avoids overlap issues in Chess960)
                        newBoard[homeRow][from.second] = null
                        newBoard[homeRow][rookInitCol] = null
                        
                        // Place at destinations
                        newBoard[homeRow][newKingCol] = piece
                        newBoard[homeRow][newRookCol] = rookPiece
                        return newBoard
                    }
                }
            }
        }

        // Handle En Passant (simplified: just detect pawn diagonal to empty square)
        if (piece?.type == PieceType.Pawn && from.second != to.second && newBoard[to.first][to.second] == null) {
            newBoard[from.first][to.second] = null
        }

        // Handle Promotion
        val isPromotion = piece?.type == PieceType.Pawn && (to.first == 0 || to.first == 7)
        newBoard[to.first][to.second] = if (isPromotion) piece.copy(type = promotionType) else piece
        newBoard[from.first][from.second] = null
        return newBoard
    }

    fun legalMovesForPiece(
        board: Array<Array<Piece?>>,
        row: Int,
        col: Int,
        moveHistory: List<Pair<Pair<Int, Int>, Pair<Int, Int>>> = emptyList(),
        castlingRights: CastlingRights? = null
    ): List<Pair<Int, Int>> {
        val piece = board[row][col] ?: return emptyList()
        val color = piece.color
        val candidates = when (piece.type) {
            PieceType.Pawn -> pawnMoves(board, row, col, color, moveHistory)
            PieceType.Knight -> knightMoves(board, row, col, color)
            PieceType.Bishop -> slidingMoves(board, row, col, color, listOf(Pair(1, 1), Pair(1, -1), Pair(-1, 1), Pair(-1, -1)))
            PieceType.Rook -> slidingMoves(board, row, col, color, listOf(Pair(1, 0), Pair(-1, 0), Pair(0, 1), Pair(0, -1)))
            PieceType.Queen -> slidingMoves(board, row, col, color, listOf(Pair(1, 1), Pair(1, -1), Pair(-1, 1), Pair(-1, -1), Pair(1, 0), Pair(-1, 0), Pair(0, 1), Pair(0, -1)))
            PieceType.King -> kingMoves(board, row, col, color, moveHistory, true, castlingRights ?: CastlingRights.STANDARD)
        }
        // Filter moves that leave the king in check
        return candidates.filter { (r, c) ->
            !isInCheck(movePiece(board, Pair(row, col), Pair(r, c), PieceType.Queen, castlingRights), color)
        }
    }

    /**
     * Return pseudo-legal moves for a piece (movement/capture rules only), without
     * filtering out moves that would leave the king in check. Useful to distinguish
     * "casilla inalcanzable" from "movimiento ilegal porque deja en jaque".
     */
    fun pseudoLegalMovesForPiece(
        board: Array<Array<Piece?>>,
        row: Int,
        col: Int,
        moveHistory: List<Pair<Pair<Int, Int>, Pair<Int, Int>>> = emptyList(),
        castlingRights: CastlingRights? = null
    ): List<Pair<Int, Int>> {
        val piece = board[row][col] ?: return emptyList()
        val color = piece.color
        val candidates = when (piece.type) {
            PieceType.Pawn -> pawnMoves(board, row, col, color, moveHistory)
            PieceType.Knight -> knightMoves(board, row, col, color)
            PieceType.Bishop -> slidingMoves(board, row, col, color, listOf(Pair(1, 1), Pair(1, -1), Pair(-1, 1), Pair(-1, -1)))
            PieceType.Rook -> slidingMoves(board, row, col, color, listOf(Pair(1, 0), Pair(-1, 0), Pair(0, 1), Pair(0, -1)))
            PieceType.Queen -> slidingMoves(board, row, col, color, listOf(Pair(1, 1), Pair(1, -1), Pair(-1, 1), Pair(-1, -1), Pair(1, 0), Pair(-1, 0), Pair(0, 1), Pair(0, -1)))
            PieceType.King -> kingMoves(board, row, col, color, moveHistory, true, castlingRights ?: CastlingRights.STANDARD)
        }
        return candidates.filter { it != Pair(row, col) }
    }

    private fun pawnMoves(
        board: Array<Array<Piece?>>,
        row: Int,
        col: Int,
        color: PieceColor,
        moveHistory: List<Pair<Pair<Int, Int>, Pair<Int, Int>>>
    ): List<Pair<Int, Int>> {
        val moves = mutableListOf<Pair<Int, Int>>()
        val dir = if (color == PieceColor.White) -1 else 1
        val startRow = if (color == PieceColor.White) 6 else 1

        // Forward 1
        if (isInside(row + dir, col) && board[row + dir][col] == null) {
            moves.add(Pair(row + dir, col))
            // Forward 2
            if (row == startRow && board[row + 2 * dir][col] == null) {
                moves.add(Pair(row + 2 * dir, col))
            }
        }

        // Captures
        for (dCol in listOf(-1, 1)) {
            val newR = row + dir
            val newC = col + dCol
            if (isInside(newR, newC)) {
                val target = board[newR][newC]
                if (target != null && target.color != color) {
                    moves.add(Pair(newR, newC))
                } else if (target == null) {
                    // En Passant check
                    val lastMove = moveHistory.lastOrNull()
                    if (lastMove != null) {
                        val (lFrom, lTo) = lastMove
                        val lastPiece = board[lTo.first][lTo.second]
                        // If the last move was a double pawn push to the square next to us
                        if (lastPiece?.type == PieceType.Pawn && 
                            kotlin.math.abs(lFrom.first - lTo.first) == 2 &&
                            lTo.first == row && lTo.second == newC) {
                            moves.add(Pair(newR, newC))
                        }
                    }
                }
            }
        }
        return moves
    }

    private fun knightMoves(board: Array<Array<Piece?>>, row: Int, col: Int, color: PieceColor): List<Pair<Int, Int>> {
        val moves = mutableListOf<Pair<Int, Int>>()
        val offsets = listOf(
            Pair(-2, -1), Pair(-2, 1), Pair(-1, -2), Pair(-1, 2),
            Pair(1, -2), Pair(1, 2), Pair(2, -1), Pair(2, 1)
        )
        for (off in offsets) {
            val r = row + off.first
            val c = col + off.second
            if (isInside(r, c) && (board[r][c] == null || board[r][c]?.color != color)) {
                moves.add(Pair(r, c))
            }
        }
        return moves
    }

    private fun slidingMoves(board: Array<Array<Piece?>>, row: Int, col: Int, color: PieceColor, dirs: List<Pair<Int, Int>>): List<Pair<Int, Int>> {
        val moves = mutableListOf<Pair<Int, Int>>()
        for (dir in dirs) {
            var r = row + dir.first
            var c = col + dir.second
            while (isInside(r, c)) {
                val target = board[r][c]
                if (target == null) {
                    moves.add(Pair(r, c))
                } else {
                    if (target.color != color) moves.add(Pair(r, c))
                    break
                }
                r += dir.first
                c += dir.second
            }
        }
        return moves
    }

    private fun kingMoves(
        board: Array<Array<Piece?>>,
        row: Int,
        col: Int,
        color: PieceColor,
        moveHistory: List<Pair<Pair<Int, Int>, Pair<Int, Int>>>,
        checkCastling: Boolean,
        castlingRights: CastlingRights = CastlingRights.STANDARD
    ): List<Pair<Int, Int>> {
        val moves = mutableListOf<Pair<Int, Int>>()
        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val r = row + dr
                val c = col + dc
                if (isInside(r, c) && (board[r][c] == null || board[r][c]?.color != color)) {
                    moves.add(Pair(r, c))
                }
            }
        }

        if (checkCastling && !isInCheck(board, color)) {
            val baseRow = if (color == PieceColor.White) 7 else 0
            val kingInitCol = castlingRights.kingCol(color)
            if (row == baseRow && col == kingInitCol) {
                // Kingside: king destination = col 6 or rook square
                if (canCastle(board, color, moveHistory, true, castlingRights)) {
                    moves.add(Pair(baseRow, 6))
                    castlingRights.kingsideRookCol(color)?.let { moves.add(Pair(baseRow, it)) }
                }
                // Queenside: king destination = col 2 or rook square
                if (canCastle(board, color, moveHistory, false, castlingRights)) {
                    moves.add(Pair(baseRow, 2))
                    castlingRights.queensideRookCol(color)?.let { moves.add(Pair(baseRow, it)) }
                }
            }
        }
        return moves.filter { it != Pair(row, col) }
    }

    private fun canCastle(
        board: Array<Array<Piece?>>,
        color: PieceColor,
        moveHistory: List<Pair<Pair<Int, Int>, Pair<Int, Int>>>,
        kingside: Boolean,
        castlingRights: CastlingRights = CastlingRights.STANDARD
    ): Boolean {
        val row = if (color == PieceColor.White) 7 else 0
        val kingInitCol = castlingRights.kingCol(color)
        val rookInitCol = (if (kingside) castlingRights.kingsideRookCol(color) else castlingRights.queensideRookCol(color))
            ?: return false   // no right for this side

        // 1. King and rook must be on their initial squares
        val king = board[row][kingInitCol]
        if (king?.type != PieceType.King || king.color != color) return false
        val rook = board[row][rookInitCol]
        if (rook?.type != PieceType.Rook || rook.color != color) return false

        // 2. Neither must have moved before
        if (moveHistory.any { it.first == Pair(row, kingInitCol) || it.first == Pair(row, rookInitCol) }) return false

        // 3. All squares between king, rook, and their destinations must be clear
        //    (except the squares occupied by the king and rook themselves)
        val kingDest = if (kingside) 6 else 2
        val rookDest = if (kingside) 5 else 3
        
        // Squares the king passes through or lands on
        val kingPath = if (kingDest >= kingInitCol) kingInitCol..kingDest else kingDest..kingInitCol
        // Squares the rook passes through or lands on
        val rookPath = if (rookDest >= rookInitCol) rookInitCol..rookDest else rookDest..rookInitCol
        
        // All squares involved in the move
        val allInvolved = (kingPath.toSet() + rookPath.toSet()).toMutableSet()
        
        // Remove the starting squares of the participating pieces
        allInvolved.remove(kingInitCol)
        allInvolved.remove(rookInitCol)
        
        for (c in allInvolved) {
            if (board[row][c] != null) return false
        }

        // 4. King must not pass through or land on an attacked square
        for (c in kingPath) {
            if (isSquareAttacked(board, row, c, color)) return false
        }

        return true
    }

    fun isSquareAttacked(board: Array<Array<Piece?>>, row: Int, col: Int, color: PieceColor): Boolean {
        val opponentColor = if (color == PieceColor.White) PieceColor.Black else PieceColor.White
        for (r in 0..7) {
            for (c in 0..7) {
                val p = board[r][c]
                if (p?.color == opponentColor) {
                    val moves = when (p.type) {
                        PieceType.Pawn -> {
                            val dir = if (opponentColor == PieceColor.White) -1 else 1
                            listOf(Pair(r + dir, c - 1), Pair(r + dir, c + 1)).filter { isInside(it.first, it.second) }
                        }
                        PieceType.Knight -> knightMoves(board, r, c, opponentColor)
                        PieceType.Bishop -> slidingMoves(board, r, c, opponentColor, listOf(Pair(1, 1), Pair(1, -1), Pair(-1, 1), Pair(-1, -1)))
                        PieceType.Rook -> slidingMoves(board, r, c, opponentColor, listOf(Pair(1, 0), Pair(-1, 0), Pair(0, 1), Pair(0, -1)))
                        PieceType.Queen -> slidingMoves(board, r, c, opponentColor, listOf(Pair(1, 1), Pair(1, -1), Pair(-1, 1), Pair(-1, -1), Pair(1, 0), Pair(-1, 0), Pair(0, 1), Pair(0, -1)))
                        PieceType.King -> kingMoves(board, r, c, opponentColor, emptyList(), false)
                    }
                    if (moves.contains(Pair(row, col))) return true
                }
            }
        }
        return false
    }

    fun isInCheck(board: Array<Array<Piece?>>, color: PieceColor): Boolean {
        var kingPos: Pair<Int, Int>? = null
        for (r in 0..7) {
            for (c in 0..7) {
                val p = board[r][c]
                if (p?.color == color && p.type == PieceType.King) {
                    kingPos = Pair(r, c)
                    break
                }
            }
        }
        if (kingPos == null) return false
        return isSquareAttacked(board, kingPos.first, kingPos.second, color)
    }

    fun replayBoardWithHistory(moves: List<String>): List<Pair<Pair<Int, Int>, Pair<Int, Int>>> {
        var currentBoard = initialBoard()
        val history = mutableListOf<Pair<Pair<Int, Int>, Pair<Int, Int>>>()
        for (i in moves.indices) {
            val color = if (i % 2 == 0) PieceColor.White else PieceColor.Black
            val san = moves[i]
            val move = findMoveFromSan(currentBoard, san, color, history)
            if (move != null) {
                val promotionType = extractPromotion(san)
                currentBoard = movePiece(currentBoard, move.first, move.second, promotionType ?: PieceType.Queen)
                history.add(move)
            }
        }
        return history
    }

    fun replayBoardAtMove(moves: List<String>, moveCount: Int): Array<Array<Piece?>> {
        var currentBoard = initialBoard()
        val history = mutableListOf<Pair<Pair<Int, Int>, Pair<Int, Int>>>()
        for (i in 0 until kotlin.math.min(moveCount, moves.size)) {
            val color = if (i % 2 == 0) PieceColor.White else PieceColor.Black
            val san = moves[i]
            val move = findMoveFromSan(currentBoard, san, color, history)
            if (move != null) {
                val promotionType = extractPromotion(san)
                currentBoard = movePiece(currentBoard, move.first, move.second, promotionType ?: PieceType.Queen)
                history.add(move)
            }
        }
        return currentBoard
    }

    private fun extractPromotion(san: String): PieceType? {
        val clean = san.replace(Regex("[+#]"), "")
        if (!clean.contains("=")) return null
        return when (clean.substringAfter("=").take(1).uppercase()) {
            "Q" -> PieceType.Queen
            "R" -> PieceType.Rook
            "B" -> PieceType.Bishop
            "N" -> PieceType.Knight
            else -> null
        }
    }

    fun findMoveFromSan(
        board: Array<Array<Piece?>>,
        san: String,
        color: PieceColor,
        moveHistory: List<Pair<Pair<Int, Int>, Pair<Int, Int>>> = emptyList(),
        castlingRights: CastlingRights? = null
    ): Pair<Pair<Int, Int>, Pair<Int, Int>>? {
        val cleanSan = san.replace(Regex("[+#]"), "")
        val r = if (color == PieceColor.White) 7 else 0
        val kingInitCol = castlingRights?.kingCol(color) ?: 4

        // Castling
        if (cleanSan == "O-O" || cleanSan == "0-0") {
            return Pair(Pair(r, kingInitCol), Pair(r, 6))
        }
        if (cleanSan == "O-O-O" || cleanSan == "0-0-0") {
            return Pair(Pair(r, kingInitCol), Pair(r, 2))
        }

        val type = when {
            cleanSan.startsWith("N") -> PieceType.Knight
            cleanSan.startsWith("B") -> PieceType.Bishop
            cleanSan.startsWith("R") -> PieceType.Rook
            cleanSan.startsWith("Q") -> PieceType.Queen
            cleanSan.startsWith("K") -> PieceType.King
            else -> PieceType.Pawn
        }

        val movePart = if (type == PieceType.Pawn) cleanSan else cleanSan.substring(1)
        
        // Handle promotion suffix in SAN (e.g., e8=Q, e8Q, exd8=Q, exd8Q)
        // cleanSan for exd8=Q would be 'exd8=Q' (if pawn) or 'Nxd8=Q' (not possible for N)
        // If type is Pawn, movePart is cleanSan (e.g. 'e8=Q' or 'exd8=Q')
        // If type is Piece, movePart is cleanSan.substring(1) (e.g. 'xd8')
        
        val sanWithoutPromotion = if (movePart.contains("=")) {
            movePart.substringBefore("=")
        } else if (type == PieceType.Pawn && movePart.length >= 3 && movePart.last().uppercaseChar() in listOf('Q', 'R', 'B', 'N')) {
            // Check if it's actually a promotion (target square on 1st or 8th rank)
            // For 'e8Q', last 2 of 'e8' is 'e8'. For 'exd8Q', last 2 of 'exd8' is 'd8'.
            val temp = movePart.dropLast(1)
            val last2 = temp.takeLast(2)
            if (last2.length == 2 && (last2[1] == '1' || last2[1] == '8')) {
                temp
            } else {
                movePart
            }
        } else {
            movePart
        }

        val targetSquare = sanWithoutPromotion.takeLast(2)
        val target = squareToRowCol(targetSquare) ?: return null
        
        // Disambiguation
        var disambiguation = sanWithoutPromotion.dropLast(2).replace("x", "")
        if (disambiguation.length > 2) return null // SAN usually doesn't have more than 2 chars for disambiguation

        for (r in 0..7) {
            for (c in 0..7) {
                val p = board[r][c]
                if (p?.color == color && p.type == type) {
                    val moves = legalMovesForPiece(board, r, c, moveHistory, castlingRights)
                    if (moves.contains(target)) {
                        val square = boardSquare(r, c)
                        val match = when (disambiguation.length) {
                            0 -> true
                            1 -> {
                                if (disambiguation[0] in 'a'..'h') {
                                    square[0] == disambiguation[0]
                                } else if (disambiguation[0] in '1'..'8') {
                                    square[1] == disambiguation[0]
                                } else false
                            }
                            2 -> square == disambiguation
                            else -> false
                        }

                        if (match) {
                            return Pair(Pair(r, c), target)
                        }
                    }
                }
            }
        }
        return null
    }


    fun encodeVoteMove(from: Pair<Int, Int>, to: Pair<Int, Int>, promotion: PieceType? = null): String {
        val base = boardSquare(from.first, from.second) + boardSquare(to.first, to.second)
        return when (promotion) {
            PieceType.Queen -> base + "q"
            PieceType.Rook -> base + "r"
            PieceType.Bishop -> base + "b"
            PieceType.Knight -> base + "n"
            else -> base
        }
    }

    fun boardToRepetitionState(
        board: Array<Array<Piece?>>,
        turn: PieceColor,
        moveHistory: List<Pair<Pair<Int, Int>, Pair<Int, Int>>>,
        castlingRights: CastlingRights? = null
    ): String {
        val cr = castlingRights ?: CastlingRights.STANDARD
        val fen = StringBuilder()
        for (r in 0..7) {
            var empty = 0
            for (c in 0..7) {
                val p = board[r][c]
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        fen.append(empty)
                        empty = 0
                    }
                    fen.append(pieceToFenChar(p))
                }
            }
            if (empty > 0) fen.append(empty)
            if (r < 7) fen.append("/")
        }

        fen.append(if (turn == PieceColor.White) " w " else " b ")

        // History-based move checks
        val whiteMoved   = moveHistory.any { it.first == Pair(7, cr.whiteKingCol) }
        val blackMoved   = moveHistory.any { it.first == Pair(0, cr.blackKingCol) }
        val wRookKSMoved = cr.whiteKingsideRookCol?.let  { rc -> moveHistory.any { it.first == Pair(7, rc) } } ?: true
        val wRookQSMoved = cr.whiteQueensideRookCol?.let { rc -> moveHistory.any { it.first == Pair(7, rc) } } ?: true
        val bRookKSMoved = cr.blackKingsideRookCol?.let  { rc -> moveHistory.any { it.first == Pair(0, rc) } } ?: true
        val bRookQSMoved = cr.blackQueensideRookCol?.let { rc -> moveHistory.any { it.first == Pair(0, rc) } } ?: true

        // Board-presence checks
        val wKingOK    = board[7][cr.whiteKingCol]?.let { it.type == PieceType.King  && it.color == PieceColor.White } ?: false
        val bKingOK    = board[0][cr.blackKingCol]?.let { it.type == PieceType.King  && it.color == PieceColor.Black } ?: false
        val wRookKSOK  = cr.whiteKingsideRookCol?.let  { c -> board[7][c]?.let { it.type == PieceType.Rook && it.color == PieceColor.White } ?: false } ?: false
        val wRookQSOK  = cr.whiteQueensideRookCol?.let { c -> board[7][c]?.let { it.type == PieceType.Rook && it.color == PieceColor.White } ?: false } ?: false
        val bRookKSOK  = cr.blackKingsideRookCol?.let  { c -> board[0][c]?.let { it.type == PieceType.Rook && it.color == PieceColor.Black } ?: false } ?: false
        val bRookQSOK  = cr.blackQueensideRookCol?.let { c -> board[0][c]?.let { it.type == PieceType.Rook && it.color == PieceColor.Black } ?: false } ?: false

        val chess960 = castlingRights?.isChess960 ?: false
        var castling = ""
        if (!whiteMoved && wKingOK) {
            if (!wRookKSMoved && wRookKSOK) castling += if (chess960) ('A' + (cr.whiteKingsideRookCol ?: 7)).toChar() else 'K'
            if (!wRookQSMoved && wRookQSOK) castling += if (chess960) ('A' + (cr.whiteQueensideRookCol ?: 0)).toChar() else 'Q'
        }
        if (!blackMoved && bKingOK) {
            if (!bRookKSMoved && bRookKSOK) castling += if (chess960) ('a' + (cr.blackKingsideRookCol ?: 7)).toChar() else 'k'
            if (!bRookQSMoved && bRookQSOK) castling += if (chess960) ('a' + (cr.blackQueensideRookCol ?: 0)).toChar() else 'q'
        }
        if (castling.isEmpty()) castling = "-"
        fen.append(castling)

        // En passant target square
        val lastMove = moveHistory.lastOrNull()
        var epSquare = "-"
        if (lastMove != null) {
            val (f, t) = lastMove
            val p = board[t.first][t.second]
            if (p?.type == PieceType.Pawn && kotlin.math.abs(f.first - t.first) == 2) {
                val epRow = (f.first + t.first) / 2
                epSquare = boardSquare(epRow, t.second)
            }
        }
        fen.append(" ").append(epSquare)
        fen.append(" 0 1")
        return fen.toString()
    }

    /**
     * Converts a LAN move string (e.g. "e2e4", "g1f3", "e7e8q") to SAN notation (e.g. "e4", "Nf3", "e8=Q").
     * Returns the LAN string as fallback if conversion fails.
     */
    fun lanToSan(
        board: Array<Array<Piece?>>,
        lan: String,
        moveHistory: List<Pair<Pair<Int, Int>, Pair<Int, Int>>> = emptyList(),
        castlingRights: CastlingRights? = null
    ): String {
        if (lan.length < 4) return lan
        val fromSq = lan.substring(0, 2)
        val toSq = lan.substring(2, 4)
        val promotionChar = if (lan.length >= 5) lan[4].lowercaseChar() else null

        val from = squareToRowCol(fromSq) ?: return lan
        val to = squareToRowCol(toSq) ?: return lan
        val piece = board[from.first][from.second] ?: return lan
        val color = piece.color

        // Castling detection (standard and Chess960)
        if (piece.type == PieceType.King) {
            val homeRow = if (color == PieceColor.White) 7 else 0
            if (from.first == homeRow && to.first == homeRow) {
                val kingInitCol = castlingRights?.kingCol(color) ?: 4
                val krc = castlingRights?.kingsideRookCol(color)
                val qrc = castlingRights?.queensideRookCol(color)
                
                val isCastling = if (castlingRights != null)
                    from.second == kingInitCol && (to.second == 6 || to.second == 2 || to.second == krc || to.second == qrc)
                else
                    kotlin.math.abs(to.second - from.second) == 2
                
                if (isCastling) {
                    val isKingside = if (castlingRights != null) {
                        if (to.second == krc) true
                        else if (to.second == qrc) false
                        else if (to.second == 6) true
                        else if (to.second == 2) false
                        else to.second > kingInitCol
                    } else to.second == 6
                    return if (isKingside) "O-O" else "O-O-O"
                }
            }
        }

        val isCapture = board[to.first][to.second] != null ||
            // En passant
            (piece.type == PieceType.Pawn && from.second != to.second && board[to.first][to.second] == null)

        val piecePrefix = when (piece.type) {
            PieceType.Knight -> "N"
            PieceType.Bishop -> "B"
            PieceType.Rook -> "R"
            PieceType.Queen -> "Q"
            PieceType.King -> "K"
            PieceType.Pawn -> ""
        }

        // Disambiguation: find other pieces of same type that can also reach the destination
        val disambiguation = if (piece.type != PieceType.Pawn && piece.type != PieceType.King) {
            val ambiguous = mutableListOf<Pair<Int, Int>>()
            for (r in 0..7) {
                for (c in 0..7) {
                    if (r == from.first && c == from.second) continue
                    val p = board[r][c]
                    if (p?.type == piece.type && p.color == color) {
                        val legal = legalMovesForPiece(board, r, c, moveHistory, castlingRights)
                        if (legal.contains(to)) ambiguous.add(Pair(r, c))
                    }
                }
            }
            when {
                ambiguous.isEmpty() -> ""
                ambiguous.none { it.second == from.second } -> "${'a' + from.second}"
                ambiguous.none { it.first == from.first } -> "${8 - from.first}"
                else -> "${'a' + from.second}${8 - from.first}"
            }
        } else if (piece.type == PieceType.Pawn && isCapture) {
            "${'a' + from.second}"
        } else ""

        val captureStr = if (isCapture) "x" else ""
        val promotionStr = if (promotionChar != null) {
            val pt = when (promotionChar) {
                'q' -> "Q"; 'r' -> "R"; 'b' -> "B"; 'n' -> "N"; else -> "Q"
            }
            "=$pt"
        } else ""

        val baseSan = "$piecePrefix$disambiguation$captureStr$toSq$promotionStr"

        // Check / Checkmate
        val promoType = if (promotionChar != null) {
            when (promotionChar) {
                'q' -> PieceType.Queen; 'r' -> PieceType.Rook; 'b' -> PieceType.Bishop; 'n' -> PieceType.Knight; else -> PieceType.Queen
            }
        } else PieceType.Queen

        val newBoard = movePiece(board, from, to, promoType, castlingRights)
        val opponentColor = if (color == PieceColor.White) PieceColor.Black else PieceColor.White
        val newHistory = moveHistory + listOf(from to to)
        return when {
            isCheckmate(newBoard, opponentColor, newHistory, castlingRights) -> "$baseSan#"
            isInCheck(newBoard, opponentColor) -> "$baseSan+"
            else -> baseSan
        }
    }


    fun boardToFen(board: Array<Array<Piece?>>, player: String): String {
        val fen = StringBuilder()
        for (r in 0..7) {
            var empty = 0
            for (c in 0..7) {
                val p = board[r][c]
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) { fen.append(empty); empty = 0 }
                    fen.append(pieceToFenChar(p))
                }
            }
            if (empty > 0) fen.append(empty)
            if (r < 7) fen.append("/")
        }
        val turn = if (player == "white") "w" else "b"
        fen.append(" $turn - - 0 1")
        return fen.toString()
    }

    fun pieceToFenChar(piece: Piece): Char {
        val char = when (piece.type) {
            PieceType.King -> 'k'
            PieceType.Queen -> 'q'
            PieceType.Rook -> 'r'
            PieceType.Bishop -> 'b'
            PieceType.Knight -> 'n'
            PieceType.Pawn -> 'p'
        }
        return if (piece.color == PieceColor.White) char.uppercaseChar() else char
    }
}
