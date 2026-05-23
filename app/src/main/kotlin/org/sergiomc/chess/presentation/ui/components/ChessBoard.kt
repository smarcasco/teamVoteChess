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

        // Draw the board squares, highlights and coordinates
        Canvas(modifier = Modifier.fillMaxSize()) {
            for (displayR in 0 until 8) {
                for (displayC in 0 until 8) {
                    val r = if (isFlipped) 7 - displayR else displayR
                    val c = if (isFlipped) 7 - displayC else displayC

                    val topLeft = Offset(displayC * squareSize.toPx(), displayR * squareSize.toPx())
                    val size = Size(squareSize.toPx(), squareSize.toPx())

                    drawRect(
                        color = if ((r + c) % 2 == 0) lightSquareColor else darkSquareColor,
                        topLeft = topLeft,
                        size = size
                    )

                    if (lastMove?.first == (r to c) || lastMove?.second == (r to c)) {
                        drawRect(
                            color = Color.Blue.copy(alpha = 0.2f),
                            topLeft = topLeft,
                            size = size
                        )
                    }

                    if (selectedSquare == (r to c)) {
                        drawRect(
                            color = Color.Yellow.copy(alpha = 0.4f),
                            topLeft = topLeft,
                            size = size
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
                            val squareIsLight = (r + c) % 2 == 0
                            coordPaint.color = if (squareIsLight) darkSquareColor.copy(alpha = 0.85f).toArgb()
                            else lightSquareColor.copy(alpha = 0.85f).toArgb()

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

        // Piece overlay: clickable boxes showing pieces
        Column(modifier = Modifier.matchParentSize()) {
            for (displayR in 0 until 8) {
                Row(modifier = Modifier.weight(1f)) {
                    for (displayC in 0 until 8) {
                        val r = if (isFlipped) 7 - displayR else displayR
                        val c = if (isFlipped) 7 - displayC else displayC
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clipToBounds()
                                .clickable { onSquareClick(r, c) },
                            contentAlignment = Alignment.Center
                        ) {
                            val piece = board[r][c]
                            if (piece != null) {
                                val isWhite = piece.color == PieceColor.White
                                // compute font in Sp using the Dp squareSize and current density to avoid glyph overflow
                                val requestedDp = squareSize * pieceSize
                                val maxDp = squareSize * 0.85f
                                val requestedSp = with(density) { requestedDp.toSp() }
                                val maxSp = with(density) { maxDp.toSp() }
                                val effectiveFontSize = if (requestedSp.value <= maxSp.value) requestedSp else maxSp
                                Text(
                                    text = pieceSymbol(piece),
                                    color = if (isWhite) whitePieceColor else blackPieceColor,
                                    fontSize = effectiveFontSize,
                                    style = TextStyle(
                                        shadow = Shadow(
                                            color = if (isWhite) Color.Black.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.3f),
                                            offset = Offset(1f, 1f),
                                            blurRadius = 2f
                                        ),
                                        lineHeight = effectiveFontSize,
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
                            val startC = (offset.x / squarePx).toInt().coerceIn(0, 7)
                            val startR = (offset.y / squarePx).toInt().coerceIn(0, 7)
                            val displayR = startR
                            val displayC = startC
                            val logicalR = if (isFlipped) 7 - displayR else displayR
                            val logicalC = if (isFlipped) 7 - displayC else displayC
                            dragFrom.value = logicalR to logicalC
                            draggedPiece.value = board[logicalR][logicalC]
                            dragOffset.value = offset - Offset(squarePx / 2f, squarePx / 2f)
                            isDragging.value = true
                        },
                        onDrag = { change, dragAmount ->
                            // update floating piece position
                            dragOffset.value = dragOffset.value + dragAmount
                            // no-op: not consuming pointer change here
                        },
                        onDragEnd = {
                            val s = dragFrom.value
                            val e = dragOffset.value + Offset(squarePx / 2f, squarePx / 2f)
                            isDragging.value = false
                            dragOffset.value = Offset.Zero
                            val dx = e.x - (s?.second ?: 0) * squarePx
                            val dy = e.y - (s?.first ?: 0) * squarePx
                            val moved = kotlin.math.hypot(dx, dy) > threshold
                            val endC = (e.x / squarePx).toInt().coerceIn(0, 7)
                            val endR = (e.y / squarePx).toInt().coerceIn(0, 7)
                            val endLogicalR = if (isFlipped) 7 - endR else endR
                            val endLogicalC = if (isFlipped) 7 - endC else endC
                            if (moved && s != null && (s.first != endLogicalR || s.second != endLogicalC)) {
                                onSquareClick(s.first, s.second)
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
            if (isDragging.value && draggedPiece.value != null) {
                val piece = draggedPiece.value!!
                Box(
                    modifier = Modifier
                        .offset { IntOffset(dragOffset.value.x.roundToInt(), dragOffset.value.y.roundToInt()) }
                        .size(squareSize),
                    contentAlignment = Alignment.Center
                ) {
                    val isWhite = piece.color == PieceColor.White
                    val requestedDp = squareSize * pieceSize
                    val maxDp = squareSize * 0.85f
                    val requestedSp = with(density) { requestedDp.toSp() }
                    val maxSp = with(density) { maxDp.toSp() }
                    val effectiveFontSize = if (requestedSp.value <= maxSp.value) requestedSp else maxSp
                    Text(
                        text = pieceSymbol(piece),
                        color = if (isWhite) whitePieceColor else blackPieceColor,
                        fontSize = effectiveFontSize,
                        style = TextStyle(
                            shadow = Shadow(
                                color = if (isWhite) Color.Black.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.3f),
                                offset = Offset(1f, 1f),
                                blurRadius = 2f
                            ),
                            lineHeight = effectiveFontSize,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                }
            }
        }
    }
}

fun pieceSymbol(piece: Piece): String {
    // Use white-piece glyphs for white, black-piece glyphs for black
    val white = when (piece.type) {
        PieceType.King -> "\u2654"
        PieceType.Queen -> "\u2655"
        PieceType.Rook -> "\u2656"
        PieceType.Bishop -> "\u2657"
        PieceType.Knight -> "\u2658"
        PieceType.Pawn -> "\u2659"
    }
    val black = when (piece.type) {
        PieceType.King -> "\u265A"
        PieceType.Queen -> "\u265B"
        PieceType.Rook -> "\u265C"
        PieceType.Bishop -> "\u265D"
        PieceType.Knight -> "\u265E"
        PieceType.Pawn -> "\u265F"
    }
    return if (piece.color == PieceColor.White) white else black
}
