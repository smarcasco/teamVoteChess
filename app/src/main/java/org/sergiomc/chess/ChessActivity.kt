package org.sergiomc.chess

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.ui.theme.TeamVoteChessTheme

class ChessActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TeamVoteChessTheme {
                ChessScreen()
            }
        }
    }
}

private enum class PieceColor { White, Black }

private enum class PieceType { King, Queen, Rook, Bishop, Knight, Pawn }

private data class Piece(val color: PieceColor, val type: PieceType)

@Composable
private fun ChessScreen() {
    var board by remember { mutableStateOf(initialBoard()) }
    var currentTurn by remember { mutableStateOf(PieceColor.White) }
    var selectedSquare by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var validMoves by remember { mutableStateOf(emptySet<Pair<Int, Int>>()) }
    var moveHistory by remember { mutableStateOf(emptyList<Pair<Pair<Int, Int>, Pair<Int, Int>>>()) }
    var gameStatus by remember { mutableStateOf("") }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = gameStatus.ifBlank {
                    if (currentTurn == PieceColor.White) "Turno: Blancas" else "Turno: Negras"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            ChessBoard(
                board = board,
                selectedSquare = selectedSquare,
                validMoves = validMoves,
                onSquareClick = { row, col ->
                    val tappedPiece = board[row][col]
                    val selected = selectedSquare

                    if (selected == null) {
                        if (tappedPiece != null && tappedPiece.color == currentTurn) {
                            selectedSquare = row to col
                            validMoves = legalMovesForPiece(board, row, col).toSet()
                        }
                        return@ChessBoard
                    }

                    if ((row to col) in validMoves) {
                        val newBoard = movePiece(board, selected, row to col)
                        board = newBoard
                        moveHistory = moveHistory + listOf(selected to (row to col))
                        selectedSquare = null
                        validMoves = emptySet()
                        val nextTurn = if (currentTurn == PieceColor.White) PieceColor.Black else PieceColor.White
                        currentTurn = nextTurn

                        gameStatus = when {
                            isCheckmate(newBoard, nextTurn) -> "¡Jaque mate! ${if (nextTurn == PieceColor.White) "Negras ganan" else "Blancas ganan"}"
                            isInCheck(newBoard, nextTurn) -> "¡Jaque!"
                            else -> ""
                        }
                    } else if (tappedPiece != null && tappedPiece.color == currentTurn) {
                        selectedSquare = row to col
                        validMoves = legalMovesForPiece(board, row, col).toSet()
                    } else {
                        selectedSquare = null
                        validMoves = emptySet()
                    }
                }
            )

            Row(
                modifier = Modifier.padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (moveHistory.isNotEmpty()) {
                            val lastMove = moveHistory.last()
                            moveHistory = moveHistory.dropLast(1)
                            board = undoMove(board, lastMove.first, lastMove.second)
                            currentTurn = if (currentTurn == PieceColor.White) PieceColor.Black else PieceColor.White
                            selectedSquare = null
                            validMoves = emptySet()
                            gameStatus = ""
                        }
                    },
                    enabled = moveHistory.isNotEmpty()
                ) {
                    Text("Deshacer")
                }

                Button(
                    onClick = {
                        board = initialBoard()
                        currentTurn = PieceColor.White
                        selectedSquare = null
                        validMoves = emptySet()
                        moveHistory = emptyList()
                        gameStatus = ""
                    }
                ) {
                    Text("Reiniciar")
                }
            }
        }
    }
}

@Composable
private fun ChessBoard(
    board: Array<Array<Piece?>>,
    selectedSquare: Pair<Int, Int>?,
    validMoves: Set<Pair<Int, Int>>,
    onSquareClick: (Int, Int) -> Unit
) {
    val lightSquare = Color(0xFFEEEED2)
    val darkSquare = Color(0xFF769656)
    val selectedColor = Color(0xFFF4D35E)
    val validMoveColor = Color(0xFF4D96FF)

    Column(modifier = Modifier.border(1.dp, Color.Black)) {
        for (row in 0..7) {
            Row {
                for (col in 0..7) {
                    val baseColor = if ((row + col) % 2 == 0) lightSquare else darkSquare
                    val isSelected = selectedSquare == (row to col)
                    val isValidMove = (row to col) in validMoves

                    val squareColor = when {
                        isSelected -> selectedColor
                        isValidMove -> validMoveColor.copy(alpha = 0.55f)
                        else -> baseColor
                    }

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(squareColor)
                            .clickable { onSquareClick(row, col) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = pieceSymbol(board[row][col]),
                            fontWeight = FontWeight.Bold,
                            color = if (board[row][col]?.color == PieceColor.White) Color.White else Color.Black
                        )
                    }
                }
            }
        }
    }
}

private fun pieceSymbol(piece: Piece?): String {
    if (piece == null) return ""
    val pieceCode = when (piece.type) {
        PieceType.King -> if (piece.color == PieceColor.White) "♔" else "♚"
        PieceType.Queen -> if (piece.color == PieceColor.White) "♕" else "♛"
        PieceType.Rook -> if (piece.color == PieceColor.White) "♖" else "♜"
        PieceType.Bishop -> if (piece.color == PieceColor.White) "♗" else "♝"
        PieceType.Knight -> if (piece.color == PieceColor.White) "♘" else "♞"
        PieceType.Pawn -> if (piece.color == PieceColor.White) "♙" else "♟"
    }
    return pieceCode
}

private fun initialBoard(): Array<Array<Piece?>> {
    val board = Array(8) { arrayOfNulls<Piece>(8) }

    // Black pieces.
    board[0][0] = Piece(PieceColor.Black, PieceType.Rook)
    board[0][1] = Piece(PieceColor.Black, PieceType.Knight)
    board[0][2] = Piece(PieceColor.Black, PieceType.Bishop)
    board[0][3] = Piece(PieceColor.Black, PieceType.Queen)
    board[0][4] = Piece(PieceColor.Black, PieceType.King)
    board[0][5] = Piece(PieceColor.Black, PieceType.Bishop)
    board[0][6] = Piece(PieceColor.Black, PieceType.Knight)
    board[0][7] = Piece(PieceColor.Black, PieceType.Rook)
    for (col in 0..7) {
        board[1][col] = Piece(PieceColor.Black, PieceType.Pawn)
    }

    // White pieces.
    board[7][0] = Piece(PieceColor.White, PieceType.Rook)
    board[7][1] = Piece(PieceColor.White, PieceType.Knight)
    board[7][2] = Piece(PieceColor.White, PieceType.Bishop)
    board[7][3] = Piece(PieceColor.White, PieceType.Queen)
    board[7][4] = Piece(PieceColor.White, PieceType.King)
    board[7][5] = Piece(PieceColor.White, PieceType.Bishop)
    board[7][6] = Piece(PieceColor.White, PieceType.Knight)
    board[7][7] = Piece(PieceColor.White, PieceType.Rook)
    for (col in 0..7) {
        board[6][col] = Piece(PieceColor.White, PieceType.Pawn)
    }

    return board
}

private fun legalMovesForPiece(board: Array<Array<Piece?>>, row: Int, col: Int): List<Pair<Int, Int>> {
    val piece = board[row][col] ?: return emptyList()

    return when (piece.type) {
        PieceType.Pawn -> pawnMoves(board, row, col, piece.color)
        PieceType.Rook -> slidingMoves(board, row, col, piece.color, listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1))
        PieceType.Bishop -> slidingMoves(board, row, col, piece.color, listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1))
        PieceType.Queen -> slidingMoves(
            board,
            row,
            col,
            piece.color,
            listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1, 1 to 1, 1 to -1, -1 to 1, -1 to -1)
        )
        PieceType.Knight -> knightMoves(board, row, col, piece.color)
        PieceType.King -> kingMoves(board, row, col, piece.color)
    }
}

private fun pawnMoves(board: Array<Array<Piece?>>, row: Int, col: Int, color: PieceColor): List<Pair<Int, Int>> {
    val moves = mutableListOf<Pair<Int, Int>>()
    val direction = if (color == PieceColor.White) -1 else 1
    val startRow = if (color == PieceColor.White) 6 else 1

    val oneStep = row + direction
    if (isInside(oneStep, col) && board[oneStep][col] == null) {
        moves.add(oneStep to col)

        val twoSteps = row + (2 * direction)
        if (row == startRow && isInside(twoSteps, col) && board[twoSteps][col] == null) {
            moves.add(twoSteps to col)
        }
    }

    for (deltaCol in listOf(-1, 1)) {
        val captureCol = col + deltaCol
        if (!isInside(oneStep, captureCol)) continue
        val target = board[oneStep][captureCol]
        if (target != null && target.color != color) {
            moves.add(oneStep to captureCol)
        }
    }

    return moves
}

private fun knightMoves(board: Array<Array<Piece?>>, row: Int, col: Int, color: PieceColor): List<Pair<Int, Int>> {
    val offsets = listOf(
        2 to 1, 2 to -1, -2 to 1, -2 to -1,
        1 to 2, 1 to -2, -1 to 2, -1 to -2
    )
    val moves = mutableListOf<Pair<Int, Int>>()

    for ((dr, dc) in offsets) {
        val nr = row + dr
        val nc = col + dc
        if (!isInside(nr, nc)) continue

        val target = board[nr][nc]
        if (target == null || target.color != color) {
            moves.add(nr to nc)
        }
    }

    return moves
}

private fun kingMoves(board: Array<Array<Piece?>>, row: Int, col: Int, color: PieceColor): List<Pair<Int, Int>> {
    val moves = mutableListOf<Pair<Int, Int>>()

    for (dr in -1..1) {
        for (dc in -1..1) {
            if (dr == 0 && dc == 0) continue
            val nr = row + dr
            val nc = col + dc
            if (!isInside(nr, nc)) continue

            val target = board[nr][nc]
            if (target == null || target.color != color) {
                moves.add(nr to nc)
            }
        }
    }

    return moves
}

private fun slidingMoves(
    board: Array<Array<Piece?>>,
    row: Int,
    col: Int,
    color: PieceColor,
    directions: List<Pair<Int, Int>>
): List<Pair<Int, Int>> {
    val moves = mutableListOf<Pair<Int, Int>>()

    for ((dr, dc) in directions) {
        var nr = row + dr
        var nc = col + dc

        while (isInside(nr, nc)) {
            val target = board[nr][nc]
            if (target == null) {
                moves.add(nr to nc)
            } else {
                if (target.color != color) {
                    moves.add(nr to nc)
                }
                break
            }
            nr += dr
            nc += dc
        }
    }

    return moves
}

private fun movePiece(
    board: Array<Array<Piece?>>,
    from: Pair<Int, Int>,
    to: Pair<Int, Int>
): Array<Array<Piece?>> {
    val copy = Array(8) { row -> Array(8) { col -> board[row][col] } }
    val moving = copy[from.first][from.second] ?: return copy

    copy[to.first][to.second] = maybePromotePawn(moving, to.first)
    copy[from.first][from.second] = null

    return copy
}

private fun maybePromotePawn(piece: Piece, targetRow: Int): Piece {
    val shouldPromote = piece.type == PieceType.Pawn &&
        ((piece.color == PieceColor.White && targetRow == 0) ||
            (piece.color == PieceColor.Black && targetRow == 7))

    return if (shouldPromote) Piece(piece.color, PieceType.Queen) else piece
}

private fun isInside(row: Int, col: Int): Boolean = row in 0..7 && col in 0..7

private fun findKing(board: Array<Array<Piece?>>, color: PieceColor): Pair<Int, Int>? {
    for (row in 0..7) {
        for (col in 0..7) {
            val piece = board[row][col]
            if (piece?.type == PieceType.King && piece.color == color) {
                return row to col
            }
        }
    }
    return null
}

private fun isInCheck(board: Array<Array<Piece?>>, color: PieceColor): Boolean {
    val kingPos = findKing(board, color) ?: return false
    val enemyColor = if (color == PieceColor.White) PieceColor.Black else PieceColor.White

    for (row in 0..7) {
        for (col in 0..7) {
            val piece = board[row][col]
            if (piece != null && piece.color == enemyColor) {
                val moves = legalMovesForPiece(board, row, col)
                if (kingPos in moves) return true
            }
        }
    }
    return false
}

private fun isCheckmate(board: Array<Array<Piece?>>, color: PieceColor): Boolean {
    if (!isInCheck(board, color)) return false

    for (row in 0..7) {
        for (col in 0..7) {
            val piece = board[row][col]
            if (piece != null && piece.color == color) {
                val moves = legalMovesForPiece(board, row, col)
                for ((nr, nc) in moves) {
                    val testBoard = movePiece(board, row to col, nr to nc)
                    if (!isInCheck(testBoard, color)) return false
                }
            }
        }
    }
    return true
}

private fun undoMove(
    board: Array<Array<Piece?>>,
    from: Pair<Int, Int>,
    to: Pair<Int, Int>
): Array<Array<Piece?>> {
    val copy = Array(8) { row -> Array(8) { col -> board[row][col] } }
    val piece = copy[to.first][to.second] ?: return copy

    copy[from.first][from.second] = piece
    copy[to.first][to.second] = null

    return copy
}

