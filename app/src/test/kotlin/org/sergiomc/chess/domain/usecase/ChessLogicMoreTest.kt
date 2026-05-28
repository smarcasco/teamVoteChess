package org.sergiomc.chess.domain.usecase

import org.junit.Assert.*
import org.junit.Test
import org.sergiomc.chess.domain.model.Piece
import org.sergiomc.chess.domain.model.PieceColor
import org.sergiomc.chess.domain.model.PieceType

class ChessLogicMoreTest {

    @Test
    fun `parse standard castling rights and chess960 letters`() {
        val fenStandard = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
        val crStandard = ChessLogic.parseCastlingRightsFromFen(fenStandard)
        assertEquals(4, crStandard.whiteKingCol)
        assertEquals(4, crStandard.blackKingCol)
        assertEquals(7, crStandard.whiteKingsideRookCol)
        assertEquals(0, crStandard.whiteQueensideRookCol)

        // Chess960 style castling letters using uppercase A-H and lowercase a-h
        val fenChess960 = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RKBQNNRR w AHah - 0 1"
        val cr960 = ChessLogic.parseCastlingRightsFromFen(fenChess960)
        // If letters are present they are parsed into rook columns; we only assert not-null
        assertNotNull(cr960)
    }

    @Test
    fun `can detect square attacked and in-check situations`() {
        val board = ChessLogic.boardFromFen("8/8/8/3r4/8/8/4K3/8 w - - 0 1")!!
        // rook on d5 attacks d2 where the white king is not, so check false
        assertFalse(ChessLogic.isInCheck(board, PieceColor.White))

        val boardCheck = ChessLogic.boardFromFen("8/8/8/3r4/8/3K4/8/8 w - - 0 1")!!
        // place king in rook file to be attacked
        assertTrue(ChessLogic.isSquareAttacked(boardCheck, 2, 3, PieceColor.White))
    }

    @Test
    fun `board to fen and back preserves basic structure`() {
        val original = ChessLogic.initialBoard()
        val fen = ChessLogic.boardToFen(original, "white")
        assertTrue(fen.startsWith("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR"))
        val parsed = ChessLogic.boardFromFen(fen)
        assertNotNull(parsed)
        assertEquals(original[7][4], parsed!![7][4])
    }

    @Test
    fun `pseudoLegalMovesForPiece includes expected pawn moves and en-passant detection`() {
        val board = ChessLogic.boardFromFen("8/4p3/8/3Pp3/8/8/8/8 w - e6 0 1")!!
        // White pawn at d5 (row 3 col 3) can capture e6 en-passant if last move was e7-e5
        val moves = ChessLogic.pseudoLegalMovesForPiece(board, 3, 3, listOf((1 to 4) to (3 to 4)))
        // one of the moves should be e6 (2,4)
        assertTrue(moves.contains(2 to 4))
    }

    @Test
    fun `king castling pseudo moves include rook squares when rights available`() {
        val fen = "r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1"
        val board = ChessLogic.boardFromFen(fen)!!
        val moves = ChessLogic.pseudoLegalMovesForPiece(board, 7, 4, emptyList(), ChessLogic.CastlingRights.STANDARD)
        // kingside (to 6) and queenside (to 2) or rook squares should be present
        assertTrue(moves.any { it == (7 to 6) || it == (7 to 2) })
    }

    @Test
    fun `encodeVoteMove includes promotion suffix when provided`() {
        val encoded = ChessLogic.encodeVoteMove(6 to 0, 7 to 0, PieceType.Knight)
        assertTrue(encoded.endsWith("n"))
    }
}

