package org.sergiomc.chess.presentation.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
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
    disableDrag: Boolean = false,
    onSquareClick: (Int, Int) -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .aspectRatio(1f)
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
    ) {
        val squareSize = this.maxWidth / 8
        val density = LocalDensity.current
        val squarePx = with(density) { squareSize.toPx() }
        Canvas(modifier = Modifier.fillMaxSize()) {
            // local drawing continues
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
        // Instead of trying to manage mutable state from inside the Canvas block above,
        // set up a pointerInput that calculates start/end squares using the known squarePx.
        // We create a separate pointerInput modifier applied to an invisible Box that sits
        // on top of the board area (covers the same space). This avoids interfering with
        // the clickable modifiers on individual squares for taps.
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
                                        Box(
                                            modifier = Modifier
                                                .matchParentSize()
                                                .then(
                                                    if (!disableDrag) Modifier.pointerInput(squarePx, isFlipped) {
                                                        val threshold = 10f
                                                        detectDragGestures(
                                                            onDragStart = { offset ->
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
        // Drag overlay: detect drags and show a floating piece while dragging
        val isDragging = remember { mutableStateOf(false) }
        val dragOffset = remember { mutableStateOf(Offset.Zero) }
        val dragFrom = remember { mutableStateOf<Pair<Int, Int>?>(null) }
        val draggedPiece = remember { mutableStateOf<Piece?>(null) }

        Box(
            modifier = Modifier
                .matchParentSize()
                .pointerInput(squarePx, isFlipped) {
                    val threshold = 10f
                    detectDragGestures(
                        onDragStart = { offset ->
                            // compute starting square (display coords)
                            val startC = (offset.x / squarePx).toInt().coerceIn(0, 7)
                            val startR = (offset.y / squarePx).toInt().coerceIn(0, 7)
                            val displayR = startR
                            val displayC = startC
                            val logicalR = if (isFlipped) 7 - displayR else displayR
                            val logicalC = if (isFlipped) 7 - displayC else displayC
                            dragFrom.value = logicalR to logicalC
                            draggedPiece.value = board[logicalR][logicalC]
                            // center piece under finger
                            dragOffset.value = offset - Offset(squarePx / 2f, squarePx / 2f)
                            isDragging.value = true
                        },
                        onDrag = { change, _ ->
                                                        )
                                                    } else Modifier
                                                )
                            val s = dragFrom.value
                            val e = dragOffset.value + Offset(squarePx / 2f, squarePx / 2f)
                            isDragging.value = false
                            dragOffset.value = Offset.Zero
                            val dx = e.x - (s?.second ?: 0) * squarePx
                            val dy = e.y - (s?.first ?: 0) * squarePx
                            val moved = kotlin.math.hypot(dx, dy) > threshold
                            // compute end square
                            val endC = (e.x / squarePx).toInt().coerceIn(0, 7)
                            val endR = (e.y / squarePx).toInt().coerceIn(0, 7)
                            val displayStartR = s?.first ?: 0
                            val displayStartC = s?.second ?: 0
                            val startLogicalR = displayStartR
                            val startLogicalC = displayStartC
                            val endDisplayR = endR
                            val endDisplayC = endC
                            val endLogicalR = if (isFlipped) 7 - endDisplayR else endDisplayR
                            val endLogicalC = if (isFlipped) 7 - endDisplayC else endDisplayC
                            if (moved && s != null && (startLogicalR != endLogicalR || startLogicalC != endLogicalC)) {
                                onSquareClick(startLogicalR, startLogicalC)
                                onSquareClick(endLogicalR, endLogicalC)
                            }
                            dragFrom.value = null
                            draggedPiece.value = null
                        },
                        onDragCancel = {
                            isDragging.value = false
                            dragOffset.value = Offset.Zero
                            dragFrom.value = null
                            draggedPiece.value = null
                        }
                    )
                }
        ) {
            // Floating piece visual while dragging
            if (isDragging.value && draggedPiece.value != null) {
                val piece = draggedPiece.value!!
                Box(
                    modifier = Modifier
                        .offset { IntOffset(dragOffset.value.x.roundToInt(), dragOffset.value.y.roundToInt()) }
                        .size(squareSize),
                    contentAlignment = Alignment.Center
                ) {
                    val isWhite = piece.color == PieceColor.White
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
