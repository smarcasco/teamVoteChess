package org.sergiomc.chess.presentation.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.*
// Text is replaced by Canvas drawing for precise glyph centering
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.dp
import kotlin.math.min
import org.sergiomc.chess.domain.model.Piece
import org.sergiomc.chess.domain.model.PieceColor
import org.sergiomc.chess.domain.model.PieceType
import org.sergiomc.chess.domain.usecase.ChessLogic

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
    showPieces: Boolean = true,
    // When false, do not draw the small valid-move hints (used by blind mode)
    showValidMoves: Boolean = true,
    // Visual indicator for the expected square when a hint is shown (optional)
    expectedSquare: Pair<Int, Int>? = null,
    // Squares that should be visually disabled (e.g. after wrong attempts)
    disabledSquares: Set<Pair<Int, Int>> = emptySet(),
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

        // Draw board and coordinates
        Canvas(modifier = Modifier.fillMaxSize()) {
            for (displayR in 0 until 8) {
                for (displayC in 0 until 8) {
                    val r = if (isFlipped) 7 - displayR else displayR
                    val c = if (isFlipped) 7 - displayC else displayC
                    val topLeft = Offset(displayC * squareSize.toPx(), displayR * squareSize.toPx())
                    val size = Size(squareSize.toPx(), squareSize.toPx())
                    drawRect(color = if ((r + c) % 2 == 0) lightSquareColor else darkSquareColor, topLeft = topLeft, size = size)
                    // Only show last-move highlight when pieces are visible (avoid leaking info in blind mode)
                    if (showPieces && (lastMove?.first == (r to c) || lastMove?.second == (r to c))) {
                        drawRect(color = Color.Blue.copy(alpha = 0.2f), topLeft = topLeft, size = size)
                    }
                    // Do not reveal selection highlight when pieces are hidden (blind mode)
                    if (showPieces && selectedSquare == (r to c)) {
                        drawRect(color = Color.Yellow.copy(alpha = 0.4f), topLeft = topLeft, size = size)
                    }
                    // Expected-square highlight when hint is visible
                    if (showPieces && expectedSquare == (r to c)) {
                        drawRect(color = Color(0xFF4CAF50).copy(alpha = 0.22f), topLeft = topLeft, size = size)
                    }

                    // Disabled squares overlay (after wrong attempts)
                    if (showPieces && (r to c) in disabledSquares) {
                        drawRect(color = Color.Black.copy(alpha = 0.28f), topLeft = topLeft, size = size)
                    }

                    // Only draw small valid-move hints when pieces are visible and showValidMoves allowed
                    if (showPieces && showValidMoves && (r to c) in validMoves) {
                        drawCircle(color = Color.Black.copy(alpha = 0.2f), radius = squareSize.toPx() / 6, center = Offset((displayC + 0.5f) * squareSize.toPx(), (displayR + 0.5f) * squareSize.toPx()))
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
                            coordPaint.color = if (squareIsLight) darkSquareColor.copy(alpha = 0.85f).toArgb() else lightSquareColor.copy(alpha = 0.85f).toArgb()
                            if (displayR == 7) {
                                val fileChar = ('a' + c).toString()
                                val textWidth = coordPaint.measureText(fileChar)
                                canvas.nativeCanvas.drawText(fileChar, (displayC + 1) * squareSize.toPx() - textWidth - squareSize.toPx() * 0.04f, (displayR + 1) * squareSize.toPx() - coordPaint.descent() - squareSize.toPx() * 0.03f, coordPaint)
                            }
                            if (displayC == 0) {
                                val rankChar = (8 - r).toString()
                                canvas.nativeCanvas.drawText(rankChar, displayC * squareSize.toPx() + squareSize.toPx() * 0.04f, displayR * squareSize.toPx() + coordPaint.textSize + squareSize.toPx() * 0.02f, coordPaint)
                            }
                        }
                    }
                }
            }
        }

        // Drag state
        val isDragging = remember { mutableStateOf(false) }
        val dragOffset = remember { mutableStateOf(Offset.Zero) }
        val dragFrom = remember { mutableStateOf<Pair<Int, Int>?>(null) }
        val draggedPiece = remember { mutableStateOf<Piece?>(null) }

        // Pieces overlay: place Boxes with exact squareSize so positions match Canvas
        Column(modifier = Modifier.matchParentSize()) {
            for (displayR in 0 until 8) {
                Row {
                    for (displayC in 0 until 8) {
                        val r = if (isFlipped) 7 - displayR else displayR
                        val c = if (isFlipped) 7 - displayC else displayC

                        var modifier = Modifier
                            .size(squareSize)
                            .clipToBounds()

                        // attach pointerInput first so clickable is still reachable when no drag occurs
                        if (!disableDrag) {
                            modifier = modifier.then(Modifier.pointerInput(squarePx, isFlipped) {
                                val threshold = 10f
                                detectDragGestures(
                                    onDragStart = { localOffset ->
                                        val abs = Offset(displayC * squarePx + localOffset.x, displayR * squarePx + localOffset.y)
                                        dragFrom.value = r to c
                                        draggedPiece.value = board[r][c]
                                        dragOffset.value = abs - Offset(squarePx / 2f, squarePx / 2f)
                                        isDragging.value = true
                                    },
                                    onDrag = { _, dragAmount ->
                                        dragOffset.value = dragOffset.value + dragAmount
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
                            )
                        }

                        // clickable last so taps work when drag isn't initiated
                        modifier = modifier.clickable { onSquareClick(r, c) }
                        // Add test tags for instrumentation / UI tests so we can query square and piece bounds
                        modifier = modifier.testTag("square_${'\$'}{ChessLogic.boardSquare(r, c)}")

                        Box(modifier = modifier, contentAlignment = Alignment.Center) {
                            val piece = board[r][c]
                            if (piece != null) {
                                val isWhite = piece.color == PieceColor.White
                                 if (showPieces) {
                                            // Draw the piece glyph using Canvas + Paint and font metrics to ensure
                                            // pixel-accurate vertical centering across rows/devices.
                                            val requestedDp = squareSize * pieceSize
                                            val maxDp = squareSize * 0.85f
                                            val requestedPx = with(density) { requestedDp.toPx() }
                                            val maxPx = with(density) { maxDp.toPx() }
                                            val effectivePx = min(requestedPx, maxPx)
                                            // expose the piece drawing Canvas with a test tag so tests can obtain its bounds
                                            Canvas(modifier = Modifier.fillMaxSize().testTag("piece_${'\$'}{ChessLogic.boardSquare(r, c)}")) {
                                                val paint = android.graphics.Paint().apply {
                                                    isAntiAlias = true
                                                    textSize = effectivePx
                                                    textAlign = android.graphics.Paint.Align.CENTER
                                                    color = (if (isWhite) whitePieceColor else blackPieceColor).toArgb()
                                                    // Shadow similar to previous Text shadow
                                                    setShadowLayer(2f, 1f, 1f, if (isWhite) Color.Black.copy(alpha = 0.6f).toArgb() else Color.White.copy(alpha = 0.3f).toArgb())
                                                }
                                                val text = pieceSymbol(piece)
                                                val fm = paint.fontMetrics
                                                val x = size.width / 2f
                                                // baseline y so text is vertically centered
                                                val y = size.height / 2f - (fm.ascent + fm.descent) / 2f
                                                drawIntoCanvas { canvas ->
                                                    canvas.nativeCanvas.drawText(text, x, y, paint)
                                                }
                                            }
                                 } else {
                                     // Draw simple dot for blind mode: white dot for white pieces, black dot for black pieces
                                     Spacer(modifier = Modifier.size(squareSize * 0.4f))
                                     Canvas(modifier = Modifier.size(squareSize * 0.4f).testTag("piece_${'\$'}{ChessLogic.boardSquare(r, c)}")) {
                                        drawCircle(color = if (isWhite) Color.White else Color.Black, radius = size.minDimension / 2f)
                                     }
                                 }
                            }
                        }
                    }
                }
            }
        }

        // Floating piece while dragging
        if (isDragging.value && draggedPiece.value != null) {
            val piece = draggedPiece.value!!
            Box(
                modifier = Modifier
                    .offset { IntOffset(dragOffset.value.x.roundToInt(), dragOffset.value.y.roundToInt()) }
                    .size(squareSize),
                contentAlignment = Alignment.Center
            ) {
                val isWhite = piece.color == PieceColor.White
                if (showPieces) {
                    val requestedDp = squareSize * pieceSize
                    val maxDp = squareSize * 0.85f
                    val requestedPx = with(density) { requestedDp.toPx() }
                    val maxPx = with(density) { maxDp.toPx() }
                    val effectivePx = min(requestedPx, maxPx)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val paint = android.graphics.Paint().apply {
                            isAntiAlias = true
                            textSize = effectivePx
                            textAlign = android.graphics.Paint.Align.CENTER
                            color = (if (isWhite) whitePieceColor else blackPieceColor).toArgb()
                            setShadowLayer(2f, 1f, 1f, if (isWhite) Color.Black.copy(alpha = 0.6f).toArgb() else Color.White.copy(alpha = 0.3f).toArgb())
                        }
                        val text = pieceSymbol(piece)
                        val fm = paint.fontMetrics
                        val x = size.width / 2f
                        val y = size.height / 2f - (fm.ascent + fm.descent) / 2f
                        drawIntoCanvas { canvas ->
                            canvas.nativeCanvas.drawText(text, x, y, paint)
                        }
                    }
                } else {
                    Canvas(modifier = Modifier.size(squareSize * 0.6f)) {
                        drawCircle(color = if (isWhite) Color.White else Color.Black, radius = size.minDimension / 2f)
                    }
                }
            }
        }
    }
}

fun pieceSymbol(piece: Piece): String {
    // Use the filled glyphs (black-piece glyphs) for all pieces and rely on Text color
    // to show white pieces as filled white glyphs. This avoids the hollow/outline
    // appearance of the Unicode white-piece glyphs.
    return when (piece.type) {
        PieceType.King -> "\u265A"
        PieceType.Queen -> "\u265B"
        PieceType.Rook -> "\u265C"
        PieceType.Bishop -> "\u265D"
        PieceType.Knight -> "\u265E"
        PieceType.Pawn -> "\u265F"
    }
}

