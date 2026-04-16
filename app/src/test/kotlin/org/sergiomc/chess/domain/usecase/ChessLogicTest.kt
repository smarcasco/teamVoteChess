package org.sergiomc.chess.domain.usecase

import org.junit.Assert.*
import org.junit.Test
import org.sergiomc.chess.domain.model.Piece
import org.sergiomc.chess.domain.model.PieceColor
import org.sergiomc.chess.domain.model.PieceType

class ChessLogicTest {

    @Test
    fun testBoardSquare() {
        assertEquals("a8", ChessLogic.boardSquare(0, 0))
        assertEquals("h1", ChessLogic.boardSquare(7, 7))
        assertEquals("e4", ChessLogic.boardSquare(4, 4))
    }

    @Test
    fun testEncodeVoteMove() {
        assertEquals("e2e4", ChessLogic.encodeVoteMove(6 to 4, 4 to 4))
        assertEquals("g1f3", ChessLogic.encodeVoteMove(7 to 6, 5 to 5))
    }

    @Test
    fun testPieceFromFenChar() {
        val wk = ChessLogic.pieceFromFenChar('K')
        assertNotNull(wk)
        assertEquals(PieceColor.White, wk!!.color)
        assertEquals(PieceType.King, wk.type)

        val bp = ChessLogic.pieceFromFenChar('p')
        assertNotNull(bp)
        assertEquals(PieceColor.Black, bp!!.color)
        assertEquals(PieceType.Pawn, bp.type)

        assertNull(ChessLogic.pieceFromFenChar('x'))
    }

    @Test
    fun testBoardFromFen() {
        val fen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
        val board = ChessLogic.boardFromFen(fen)
        assertNotNull(board)
        assertEquals(8, board!!.size)
        assertEquals(Piece(PieceColor.Black, PieceType.Rook), board[0][0])
        assertEquals(Piece(PieceColor.White, PieceType.King), board[7][4])
        assertNull(board[3][3])
    }

    @Test
    fun testSquareToRowCol() {
        assertEquals(0 to 0, ChessLogic.squareToRowCol("a8"))
        assertEquals(7 to 7, ChessLogic.squareToRowCol("h1"))
        assertEquals(4 to 4, ChessLogic.squareToRowCol("e4"))
        assertNull(ChessLogic.squareToRowCol("i9"))
    }

    @Test
    fun testIsMoveMatch() {
        val board = ChessLogic.boardFromFen("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1")!!
        // White plays e4.
        assertTrue(ChessLogic.isMoveMatch("e4", 6 to 4, 4 to 4, board))
        assertFalse(ChessLogic.isMoveMatch("e4", 6 to 3, 4 to 3, board))
    }

    @Test
    fun testMovePiece() {
        var board = ChessLogic.initialBoard()
        // Move e2 to e4
        board = ChessLogic.movePiece(board, 6 to 4, 4 to 4)
        assertNull(board[6][4])
        assertEquals(Piece(PieceColor.White, PieceType.Pawn), board[4][4])
    }

    @Test
    fun testIsInCheck() {
        val fen = "rnbqkbnr/ppppp1pp/8/5p1Q/4P3/8/PPPP1PPP/RNB1KBNR b KQkq - 0 1"
        val board = ChessLogic.boardFromFen(fen)!!
        assertTrue(ChessLogic.isInCheck(board, PieceColor.Black))
        assertFalse(ChessLogic.isInCheck(board, PieceColor.White))
    }

    @Test
    fun testIsCheckmate() {
        // Fool's mate
        val fen = "rnb1kbnr/pppp1ppp/8/4p3/6Pq/5P2/PPPPP2P/RNBQKBNR w KQkq - 0 1"
        val board = ChessLogic.boardFromFen(fen)!!
        assertTrue(ChessLogic.isCheckmate(board, PieceColor.White))
    }

    @Test
    fun testIsStalemate() {
        // Simple stalemate position
        val fen = "k7/8/1Q6/8/8/8/8/7K b - - 0 1"
        val board = ChessLogic.boardFromFen(fen)!!
        assertTrue(ChessLogic.isStalemate(board, PieceColor.Black))
    }

    @Test
    fun testIsInsufficientMaterial() {
        assertTrue(ChessLogic.isInsufficientMaterial(ChessLogic.boardFromFen("k7/8/8/8/8/8/8/K7 w - - 0 1")!!)) // K vs K
        assertTrue(ChessLogic.isInsufficientMaterial(ChessLogic.boardFromFen("k7/8/8/8/8/8/8/KN6 w - - 0 1")!!)) // K vs KN
        assertFalse(ChessLogic.isInsufficientMaterial(ChessLogic.initialBoard()))
    }

    @Test
    fun testBoardToRepetitionState() {
        val board = ChessLogic.initialBoard()
        val state = ChessLogic.boardToRepetitionState(board, PieceColor.White, emptyList())
        assertTrue(state.startsWith("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq"))
    }
}
