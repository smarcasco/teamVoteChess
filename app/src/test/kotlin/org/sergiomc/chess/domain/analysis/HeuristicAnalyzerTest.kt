package org.sergiomc.chess.domain.analysis

import org.junit.Assert.assertTrue
import org.junit.Test
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.domain.model.Piece
import org.sergiomc.chess.domain.model.PieceColor
import org.sergiomc.chess.domain.model.PieceType
import org.sergiomc.chess.domain.usecase.ChessLogic

class HeuristicAnalyzerTest {

    @Test
    fun testStartingPositionMaterialZero() {
        val board = ChessLogic.initialBoard()
        val out = HeuristicAnalyzer.analyze(board, null)
        assertTrue("Expected material balance 0, got: ${out.materialBalance}", out.materialBalance == 0)
    }

    @Test
    fun testMaterialAdvantageExtraQueen() {
        val board = ChessLogic.initialBoard()
        // place an extra white queen in the center
        board[4][4] = Piece(PieceColor.White, PieceType.Queen)
        val out = HeuristicAnalyzer.analyze(board, null)
        assertTrue("Expected +9 material, got: ${out.materialBalance}", out.materialBalance == 9)
    }

    @Test
    fun testPassedPawnDetected() {
        val fen = "8/8/8/3P4/8/8/8/8 w - - 0 1"
        val board = ChessLogic.boardFromFen(fen)!!
        val out = HeuristicAnalyzer.analyze(board, null)
        assertTrue("Expected passed pawn detected for white, got: ${out.passedWhite}", out.passedWhite > 0)
    }

    @Test
    fun testRookOnOpenFile() {
        val fen = "8/8/8/8/8/8/8/R7 w - - 0 1"
        val board = ChessLogic.boardFromFen(fen)!!
        val out = HeuristicAnalyzer.analyze(board, null)
        assertTrue("Expected rooks on open files, got: ${out.rooksOnOpenFiles}", out.rooksOnOpenFiles.isNotEmpty())
    }

    @Test
    fun testTacticalThreatUndefended() {
        // Empty board, place white queen at d4 and black knight at c6 attacking it
        val board = Array(8) { arrayOfNulls<Piece>(8) }
        // queen at d4 -> row = 8-4 = 4, col = 'd' - 'a' = 3
        board[4][3] = Piece(PieceColor.White, PieceType.Queen)
        // knight at c6 -> rank6 -> row=8-6=2, col=2
        board[2][2] = Piece(PieceColor.Black, PieceType.Knight)
        val out = HeuristicAnalyzer.analyze(board, null)
        assertTrue("Expected a tactical threat or mention, got: ${out.tacticalThreats}", out.tacticalThreats.isNotEmpty())
    }
}

