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
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.text.PlatformTextStyle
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
    showCoordinates: Boolean = false,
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

            // Draw board coordinates
            if (showCoordinates) {
                val coordPaint = android.graphics.Paint().apply {
                    textSize = squareSize.toPx() * 0.26f
                    isAntiAlias = true
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                }
                drawIntoCanvas { canvas ->
                    for (displayR in 0 until 8) {
                        for (displayC in 0 until 8) {
                            val r = if (isFlipped) 7 - displayR else displayR
                            val c = if (isFlipped) 7 - displayC else displayC
                            // Contrast color: opposite square color
                            val squareIsLight = (r + c) % 2 == 0
                            coordPaint.color = if (squareIsLight) darkSquareColor.copy(alpha = 0.85f).toArgb()
                                               else lightSquareColor.copy(alpha = 0.85f).toArgb()

                            // File letter (a-h) at bottom-right of bottom row
                            if (displayR == 7) {
                                val fileChar = ('a' + c).toString()
                                val textWidth = coordPaint.measureText(fileChar)
                                canvas.nativeCanvas.drawText(
                                    fileChar,
                                    (displayC + 1) * squareSize.toPx() - textWidth - squareSize.toPx() * 0.04f,
                                    (displayR + 1) * squareSize.toPx() - coordPaint.descent() - squareSize.toPx() * 0.03f,
                                    coordPaint
                                )
                            }

                            // Rank number (1-8) at top-left of leftmost column
                            if (displayC == 0) {
                                val rankChar = (8 - r).toString()
                                canvas.nativeCanvas.drawText(
                                    rankChar,
                                    displayC * squareSize.toPx() + squareSize.toPx() * 0.04f,
                                    displayR * squareSize.toPx() + coordPaint.textSize + squareSize.toPx() * 0.02f,
                                    coordPaint
                                )
                            }
                        }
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
                                .clipToBounds()
                                .clickable { onSquareClick(r, c) },
                            contentAlignment = Alignment.Center
                        ) {
                            val piece = board[r][c]
                            if (piece != null) {
                                val isWhite = piece.color == PieceColor.White
                                // Clamp font size so the piece fits inside its square with a small bottom margin
                                val maxFontSize = squareSize.value * 0.85f
                                val requestedFontSize = squareSize.value * pieceSize
                                val effectiveFontSize = requestedFontSize.coerceAtMost(maxFontSize)
                                Text(
                                    text = pieceSymbol(piece),
                                    color = if (isWhite) whitePieceColor else blackPieceColor,
                                    fontSize = effectiveFontSize.sp,
                                    style = TextStyle(
                                        shadow = Shadow(
                                            color = if (isWhite) Color.Black.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.3f),
                                            offset = Offset(1f, 1f),
                                            blurRadius = 2f
                                        ),
                                        lineHeight = effectiveFontSize.sp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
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
