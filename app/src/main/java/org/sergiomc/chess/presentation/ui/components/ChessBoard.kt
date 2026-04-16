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
    onSquareClick: (Int, Int) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.aspectRatio(1f).fillMaxWidth()) {
        val squareSize = maxWidth / 8
        Canvas(modifier = Modifier.fillMaxSize()) {
            for (r in 0 until 8) {
                for (c in 0 until 8) {
                    drawRect(
                        color = if ((r + c) % 2 == 0) lightSquareColor else darkSquareColor,
                        topLeft = Offset(c * squareSize.toPx(), r * squareSize.toPx()),
                        size = Size(squareSize.toPx(), squareSize.toPx())
                    )
                    if (lastMove?.first == (r to c) || lastMove?.second == (r to c)) {
                        drawRect(
                            color = Color.Blue.copy(alpha = 0.2f),
                            topLeft = Offset(c * squareSize.toPx(), r * squareSize.toPx()),
                            size = Size(squareSize.toPx(), squareSize.toPx())
                        )
                    }
                    if (selectedSquare == (r to c)) {
                        drawRect(
                            color = Color.Yellow.copy(alpha = 0.4f),
                            topLeft = Offset(c * squareSize.toPx(), r * squareSize.toPx()),
                            size = Size(squareSize.toPx(), squareSize.toPx())
                        )
                    }
                    if ((r to c) in validMoves) {
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.2f),
                            radius = squareSize.toPx() / 6,
                            center = Offset((c + 0.5f) * squareSize.toPx(), (r + 0.5f) * squareSize.toPx())
                        )
                    }
                }
            }
        }
        Column {
            for (r in 0 until 8) {
                Row {
                    for (c in 0 until 8) {
                        Box(
                            modifier = Modifier
                                .size(squareSize)
                                .clickable { onSquareClick(r, c) },
                            contentAlignment = Alignment.Center
                        ) {
                            val piece = board[r][c]
                            if (piece != null) {
                                Text(
                                    text = pieceSymbol(piece),
                                    color = if (piece.color == PieceColor.White) whitePieceColor else blackPieceColor,
                                    fontSize = (squareSize.value * pieceSize).sp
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
        PieceType.King -> if (piece.color == PieceColor.White) "\u2654" else "\u265A"
        PieceType.Queen -> if (piece.color == PieceColor.White) "\u2655" else "\u265B"
        PieceType.Rook -> if (piece.color == PieceColor.White) "\u2656" else "\u265C"
        PieceType.Bishop -> if (piece.color == PieceColor.White) "\u2657" else "\u265D"
        PieceType.Knight -> if (piece.color == PieceColor.White) "\u2658" else "\u265E"
        PieceType.Pawn -> if (piece.color == PieceColor.White) "\u2659" else "\u265F"
    }
}
