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

    @Test
    fun testPromotionHandling() {
        // Position where white pawn is on 7th rank
        val fen = "8/5P2/8/8/8/8/8/k6K w - - 0 1"
        val board = ChessLogic.boardFromFen(fen)!!
        
        // Test LAN to SAN for all promotion types
        assertEquals("f8=Q", ChessLogic.lanToSan(board, "f7f8q"))
        assertEquals("f8=R", ChessLogic.lanToSan(board, "f7f8r"))
        assertEquals("f8=B", ChessLogic.lanToSan(board, "f7f8b"))
        assertEquals("f8=N", ChessLogic.lanToSan(board, "f7f8n"))

        // Test with check
        val fenCheck = "8/5P1k/8/8/8/8/8/7K w - - 0 1"
        val boardCheck = ChessLogic.boardFromFen(fenCheck)!!
        assertEquals("f8=N+", ChessLogic.lanToSan(boardCheck, "f7f8n"))
        
        // Test with mate
        val fenMate = "6rk/5P1p/8/8/8/8/8/7K w - - 0 1"
        val boardMate = ChessLogic.boardFromFen(fenMate)!!
        // f7f8q would be f8=Q+ but not mate if king can move or rook can take.
        // Let's just verify that if it IS mate, it adds #
        // Actually f8=Q is not mate here because Rxg8... wait.
        // Let's use a simpler mate.
        val fenSimpleMate = "6rk/5P1p/6R1/8/8/8/8/7K w - - 0 1"
        val boardSimpleMate = ChessLogic.boardFromFen(fenSimpleMate)!!
        // f7xg8=Q#
        assertEquals("fxg8=Q#", ChessLogic.lanToSan(boardSimpleMate, "f7g8q"))
    }

    @Test
    fun testFindMoveFromSanWithPromotions() {
        val fen = "8/5P2/8/8/8/8/8/k6K w - - 0 1"
        val board = ChessLogic.boardFromFen(fen)!!
        
        // f7 is (1, 5) in row/col. f8 is (0, 5)
        val moveQ = ChessLogic.findMoveFromSan(board, "f8=Q", PieceColor.White, emptyList())
        assertEquals(1 to 5, moveQ?.first)
        assertEquals(0 to 5, moveQ?.second)

        val moveN = ChessLogic.findMoveFromSan(board, "f8=N+", PieceColor.White, emptyList())
        assertEquals(1 to 5, moveN?.first)
        assertEquals(0 to 5, moveN?.second)
    }

    @Test
    fun testReplayWithPromotions() {
        val moves = listOf("f4", "e5", "fxe5", "d5", "exd6", "c5", "d7+", "Kxd7", "Nf3", "Kc7", "e4", "Kb6", "d4", "Ka5", "dxc5", "Ka4", "c6", "bxc6", "Nc3+", "Ka5", "Bd2", "Kb6", "Na4+", "Kc7", "Ba5+", "Kd7", "Ne5+", "Ke8", "Bxd8", "Kxd8", "Nxf7+", "Ke8", "Nxh8", "Nf6", "e5", "Nd5", "Bc4", "Ne3", "Qh5+", "g6", "Nxg6", "hxg6", "Qxg6+", "Kd8", "Qf6+", "Be7", "Qh8+", "Kc7", "Bb3", "Nxg2+", "Kf2", "Nf4", "e6", "Nxe6", "Bxe6", "Bxe6", "Qxa8", "Bc5+", "Nxc5", "Kb6", "Nxe6", "c5", "Qb8+", "Kc6", "Qc7+", "Kd5", "Qxc5+", "Kxe6", "Rhe1+", "Kf6", "Qe7+", "Kf5", "Re5+", "Kg4", "Qg5+", "Kh3", "Qg3#")
        // This is a random game, let's test a specific promotion sequence
        val promoMoves = listOf("e4", "d5", "exd5", "c6", "dxc6", "e5", "cxb7", "Bc5", "bxa8=N")
        val history = ChessLogic.replayBoardWithHistory(promoMoves)
        assertEquals(9, history.size)
        val lastMove = history.last()
        assertEquals(1 to 1, lastMove.first) // b7
        assertEquals(0 to 0, lastMove.second) // a8
        
        val board = ChessLogic.replayBoardAtMove(promoMoves, 9)
        assertEquals(PieceType.Knight, board[0][0]?.type)
        assertEquals(PieceColor.White, board[0][0]?.color)
    }
}

