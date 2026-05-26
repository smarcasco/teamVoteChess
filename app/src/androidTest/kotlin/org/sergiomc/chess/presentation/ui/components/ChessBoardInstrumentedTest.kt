package org.sergiomc.chess.presentation.ui.components

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.assertEquals
import org.junit.runner.Runner
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.sergiomc.chess.MainActivity
import org.sergiomc.chess.domain.model.Piece
import org.sergiomc.chess.domain.model.PieceColor
import org.sergiomc.chess.domain.model.PieceType
import androidx.compose.ui.graphics.Color

@RunWith(AndroidJUnit4::class)
class ChessBoardInstrumentedTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun piece_is_displayed_and_click_triggers_callback() {
        // prepare a board with a single white king at logical (0,0)
        val emptyRow = arrayOfNulls<Piece?>(8)
        val board = Array(8) { emptyRow.copyOf() }
        board[0][0] = Piece(PieceColor.White, PieceType.King)

        var clickedFrom: Pair<Int, Int>? = null
        composeTestRule.activityRule.scenario.onActivity { activity ->
            activity.setContent {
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
        }

        // The piece glyph should be present
        composeTestRule.onNodeWithText(pieceSymbol(board[0][0]!!)).assertExists()

        // Click the piece; the onSquareClick should be invoked with the logical coordinates
        composeTestRule.onNodeWithText(pieceSymbol(board[0][0]!!)).performClick()
        // Click handled synchronously in this test environment
        assertEquals(0 to 0, clickedFrom)
    }
}

