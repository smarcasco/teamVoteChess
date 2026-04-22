package org.sergiomc.chess.presentation.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.sergiomc.chess.domain.model.Piece
import org.sergiomc.chess.domain.model.PieceColor
import org.sergiomc.chess.domain.model.PieceType

@Composable
fun ChessBoard(
    board: Array<Array<Piece?>>,
    selectedSquare: Pair<Int, Int>?,
    validMoves: Set<Pair<Int, Int>>,
    lastMove: Pair<Pair<Int, Int>, Pair<Int, Int>>? = null,
    pieceSize: Float,
    whitePieceColor: Color,
    blackPieceColor: Color,
    lightSquareColor: Color,
    darkSquareColor: Color,
    isFlipped: Boolean = false,
    onSquareClick: (Int, Int) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.aspectRatio(1f).fillMaxWidth().padding(horizontal = 8.dp)) {
        val squareSize = this.maxWidth / 8
        Canvas(modifier = Modifier.fillMaxSize()) {
            for (displayR in 0 until 8) {
                for (displayC in 0 until 8) {
                    val r = if (isFlipped) 7 - displayR else displayR
                    val c = if (isFlipped) 7 - displayC else displayC

                    drawRect(
                        color = if ((r + c) % 2 == 0) lightSquareColor else darkSquareColor,
                        topLeft = Offset(displayC * squareSize.toPx(), displayR * squareSize.toPx()),
                        size = Size(squareSize.toPx(), squareSize.toPx())
                    )
                    if (lastMove?.first == (r to c) || lastMove?.second == (r to c)) {
                        drawRect(
                            color = Color.Blue.copy(alpha = 0.2f),
                            topLeft = Offset(displayC * squareSize.toPx(), displayR * squareSize.toPx()),
                            size = Size(squareSize.toPx(), squareSize.toPx())
                        )
                    }
                    if (selectedSquare == (r to c)) {
                        drawRect(
                            color = Color.Yellow.copy(alpha = 0.4f),
                            topLeft = Offset(displayC * squareSize.toPx(), displayR * squareSize.toPx()),
                            size = Size(squareSize.toPx(), squareSize.toPx())
                        )
                    }
                    if ((r to c) in validMoves) {
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.2f),
                            radius = squareSize.toPx() / 6,
                            center = Offset((displayC + 0.5f) * squareSize.toPx(), (displayR + 0.5f) * squareSize.toPx())
                        )
                    }
                }
            }
        }
        Column {
            for (displayR in 0 until 8) {
                Row {
                    for (displayC in 0 until 8) {
                        val r = if (isFlipped) 7 - displayR else displayR
                        val c = if (isFlipped) 7 - displayC else displayC
                        Box(
                            modifier = Modifier
                                .size(squareSize)
                                .clickable { onSquareClick(r, c) },
                            contentAlignment = Alignment.Center
                        ) {
                            val piece = board[r][c]
                            if (piece != null) {
                                val isWhite = piece.color == PieceColor.White
                                Text(
                                    text = pieceSymbol(piece),
                                    color = if (isWhite) whitePieceColor else blackPieceColor,
                                    fontSize = (squareSize.value * pieceSize).sp,
                                    style = TextStyle(
                                        shadow = Shadow(
                                            color = if (isWhite) Color.Black.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.3f),
                                            offset = Offset(1f, 1f),
                                            blurRadius = 2f
                                        )
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

fun pieceSymbol(piece: Piece): String {
    return when (piece.type) {
        PieceType.King -> "\u265A"
        PieceType.Queen -> "\u265B"
        PieceType.Rook -> "\u265C"
        PieceType.Bishop -> "\u265D"
        PieceType.Knight -> "\u265E"
        PieceType.Pawn -> "\u265F"
    }
}
