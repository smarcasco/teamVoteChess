package org.sergiomc.chess.presentation.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import org.sergiomc.chess.domain.usecase.ChessLogic
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.assertEquals
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.sergiomc.chess.domain.model.Piece
import org.sergiomc.chess.domain.model.PieceColor
import org.sergiomc.chess.domain.model.PieceType
import androidx.compose.ui.graphics.Color
import org.sergiomc.chess.presentation.ui.components.contents.ChessBoard
import org.sergiomc.chess.presentation.ui.components.contents.pieceSymbol

@RunWith(AndroidJUnit4::class)
class ChessBoardInstrumentedTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun piece_is_displayed_and_click_triggers_callback() {
        // prepare a board with a single white king at logical (0,0)
        val emptyRow = arrayOfNulls<Piece?>(8)
        val board = Array(8) { emptyRow.copyOf() }
        board[0][0] = Piece(PieceColor.White, PieceType.King)

        var clickedFrom: Pair<Int, Int>? = null
        composeTestRule.setContent {
            ChessBoard(
                board = board,
                selectedSquare = null,
                validMoves = emptySet(),
                lastMove = null,
                pieceSize = 0.9f,
                whitePieceColor = Color.White,
                blackPieceColor = Color.Black,
                lightSquareColor = Color(0xFFEEEEEE.toInt()),
                darkSquareColor = Color(0xFF888888.toInt()),
                isFlipped = false,
                showCoordinates = false,
                disableDrag = true,
                onSquareClick = { r, c -> clickedFrom = r to c }
            )
        }

        // The piece glyph should be present
        composeTestRule.onNodeWithText(pieceSymbol(board[0][0]!!)).assertExists()

        // Click the piece; the onSquareClick should be invoked with the logical coordinates
        composeTestRule.onNodeWithText(pieceSymbol(board[0][0]!!)).performClick()
        // Click handled synchronously in this test environment
        assertEquals(0 to 0, clickedFrom)
    }

    @Test
    fun piece_vertical_distance_A1_equals_F8() {
        // Use the real initial board and render the ChessBoard; then compare vertical distances
        composeTestRule.setContent {
            ChessBoard(
                board = ChessLogic.initialBoard(),
                selectedSquare = null,
                validMoves = emptySet(),
                lastMove = null,
                pieceSize = 1.0f,
                whitePieceColor = Color.White,
                blackPieceColor = Color(0xFF444444.toInt()),
                lightSquareColor = Color(0xFFEBECD0.toInt()),
                darkSquareColor = Color(0xFF779556.toInt()),
                isFlipped = false,
                showCoordinates = false,
                disableDrag = true,
                showPieces = true,
                showValidMoves = true,
                expectedSquare = null,
                disabledSquares = emptySet(),
                onSquareClick = { _, _ -> }
            )
        }

        composeTestRule.waitForIdle()

        val a1PieceBounds = composeTestRule.onNodeWithTag("piece_a1").getUnclippedBoundsInRoot()
        val f8PieceBounds = composeTestRule.onNodeWithTag("piece_f8").getUnclippedBoundsInRoot()
        val a1SquareBounds = composeTestRule.onNodeWithTag("square_a1").getUnclippedBoundsInRoot()
        val f8SquareBounds = composeTestRule.onNodeWithTag("square_f8").getUnclippedBoundsInRoot()

        val a1Dist = a1SquareBounds.bottom - a1PieceBounds.bottom
        val f8Dist = f8SquareBounds.bottom - f8PieceBounds.bottom

        // allow small rounding tolerance (1 dp)
        assertEquals(a1Dist.value, f8Dist.value, 1.0f)
    }
}

