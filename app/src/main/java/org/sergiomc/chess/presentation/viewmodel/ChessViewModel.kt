package org.sergiomc.chess.presentation.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.sergiomc.chess.*
import org.sergiomc.chess.domain.model.Piece
import org.sergiomc.chess.domain.repository.ChessRepository
import org.sergiomc.chess.domain.repository.GameSnapshot

class ChessViewModel(
    private val chessRepository: ChessRepository,
    private val gameId: String,
    private val language: AppLanguage
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChessUiState())
    val uiState: StateFlow<ChessUiState> = _uiState.asStateFlow()

    // Internal UI-only state (selections, etc.)
    var selectedSquare by mutableStateOf<Pair<Int, Int>?>(null)
        private set
    var validMoves by mutableStateOf(emptySet<Pair<Int, Int>>())
        private set

    init {
        observeGame()
    }

    private fun observeGame() {
        viewModelScope.launch {
            chessRepository.getGameById(gameId).collect { result ->
                result.onSuccess { snapshot ->
                    _uiState.update { it.copy(
                        gameSnapshot = snapshot,
                        board = boardFromFen(snapshot.fen) ?: initialBoard(),
                        isLoading = false,
                        error = null
                    ) }
                }.onFailure { error ->
                    _uiState.update { it.copy(error = error.message, isLoading = false) }
                }
            }
        }
    }

    fun onSquareClick(row: Int, col: Int) {
        val currentBoard = _uiState.value.board
        val snapshot = _uiState.value.gameSnapshot ?: return
        
        if (selectedSquare == (row to col)) {
            selectedSquare = null
            validMoves = emptySet()
            return
        }

        val piece = currentBoard[row][col]
        if (piece != null && piece.color.name.lowercase() == snapshot.turn) {
            selectedSquare = row to col
            // Simplified move calculation - would need all logic from ChessActivity
            // validMoves = legalMovesForPiece(currentBoard, row, col, moveHistory)
        } else if (selectedSquare != null && (row to col) in validMoves) {
            val move = encodeVoteMove(selectedSquare!!, row to col)
            submitVote(move)
            selectedSquare = null
            validMoves = emptySet()
        } else {
            selectedSquare = null
            validMoves = emptySet()
        }
    }

    private fun encodeVoteMove(from: Pair<Int, Int>, to: Pair<Int, Int>): String {
        return boardSquare(from.first, from.second) + boardSquare(to.first, to.second)
    }

    private fun boardSquare(r: Int, c: Int): String {
        return "${'a' + c}${8 - r}"
    }

    fun submitVote(move: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingVote = true) }
            chessRepository.submitVote(gameId, move)
                .onSuccess {
                    _uiState.update { it.copy(isSubmittingVote = false) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isSubmittingVote = false, error = error.message) }
                }
        }
    }

    fun closeVoteRound(force: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isClosingRound = true) }
            chessRepository.closeVoteRound(gameId, force)
                .onSuccess {
                    _uiState.update { it.copy(isClosingRound = false) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isClosingRound = false, error = error.message) }
                }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}

data class ChessUiState(
    val gameSnapshot: GameSnapshot? = null,
    val board: Array<Array<Piece?>> = initialBoard(),
    val isLoading: Boolean = true,
    val isSubmittingVote: Boolean = false,
    val isClosingRound: Boolean = false,
    val error: String? = null
)

// Helper functions moved from ChessActivity or implemented here
fun initialBoard(): Array<Array<Piece?>> {
    return boardFromFen("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR")!!
}

fun boardFromFen(fen: String): Array<Array<Piece?>>? {
    val board = Array(8) { arrayOfNulls<Piece>(8) }
    val parts = fen.split(" ")
    if (parts.isEmpty()) return null
    val rows = parts[0].split("/")
    if (rows.size != 8) return null
    for (r in 0 until 8) {
        var c = 0
        for (char in rows[r]) {
            if (char.isDigit()) {
                c += char.toString().toInt()
            } else {
                board[r][c] = pieceFromFenChar(char)
                c++
            }
        }
    }
    return board
}

fun pieceFromFenChar(char: Char): Piece? {
    val color = if (char.isUpperCase()) org.sergiomc.chess.domain.model.PieceColor.White else org.sergiomc.chess.domain.model.PieceColor.Black
    val type = when (char.lowercaseChar()) {
        'k' -> org.sergiomc.chess.domain.model.PieceType.King
        'q' -> org.sergiomc.chess.domain.model.PieceType.Queen
        'r' -> org.sergiomc.chess.domain.model.PieceType.Rook
        'b' -> org.sergiomc.chess.domain.model.PieceType.Bishop
        'n' -> org.sergiomc.chess.domain.model.PieceType.Knight
        'p' -> org.sergiomc.chess.domain.model.PieceType.Pawn
        else -> return null
    }
    return Piece(color, type)
}
