package org.sergiomc.chess.presentation.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.sergiomc.chess.*
import org.sergiomc.chess.domain.model.Piece
import org.sergiomc.chess.domain.model.PieceColor
import org.sergiomc.chess.domain.usecase.ChessLogic
import org.sergiomc.chess.domain.repository.ChessRepository
import org.sergiomc.chess.domain.repository.GameSnapshot
import org.sergiomc.chess.domain.repository.SettingsRepository

@HiltViewModel
class ChessViewModel @Inject constructor(
    private val chessRepository: ChessRepository,
    private val settingsRepository: SettingsRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val gameId: String? = savedStateHandle["gameId"]
    private val isGuessMode: Boolean = savedStateHandle["extra_is_guess_mode"] ?: false
    private val pgnMoves: List<String>? = savedStateHandle["extra_pgn_moves"]
    private val guessModeOption: String? = savedStateHandle["extra_guess_mode_option"]

    private val language: AppLanguage = settingsRepository.getLanguage()

    private val _uiState = MutableStateFlow(ChessUiState(isGuessMode = isGuessMode))
    val uiState: StateFlow<ChessUiState> = _uiState.asStateFlow()

    // Internal UI-only state (selections, etc.)
    var selectedSquare by mutableStateOf<Pair<Int, Int>?>(null)
        private set
    var validMoves by mutableStateOf(emptySet<Pair<Int, Int>>())
        private set

    init {
        if (isGuessMode && pgnMoves != null) {
            setupGuessMode()
        } else if (gameId != null) {
            observeGame()
        }
    }

    private fun setupGuessMode() {
        val moves = pgnMoves ?: return
        val currentMoveIndex = 0
        val board = ChessLogic.replayBoardAtMove(moves, currentMoveIndex)
        val turn = if (currentMoveIndex % 2 == 0) "white" else "black"
        
        _uiState.update { it.copy(
            board = board,
            turn = turn,
            currentMoveIndex = currentMoveIndex,
            isLoading = false
        ) }
    }

    private fun observeGame() {
        val id = gameId ?: return
        viewModelScope.launch {
            chessRepository.getGameById(id).collect { result ->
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
        val turn = if (isGuessMode) _uiState.value.turn else _uiState.value.gameSnapshot?.turn
        
        if (selectedSquare == (row to col)) {
            selectedSquare = null
            validMoves = emptySet()
            return
        }

        val piece = currentBoard[row][col]
        if (piece != null && piece.color.name.lowercase() == turn) {
            selectedSquare = row to col
            val pgnMovesList = if (isGuessMode) {
                pgnMoves?.take(_uiState.value.currentMoveIndex) ?: emptyList()
            } else {
                _uiState.value.gameSnapshot?.pgnMoves ?: emptyList()
            }
            val moveHistory = ChessLogic.replayBoardWithHistory(pgnMovesList)
            validMoves = ChessLogic.legalMovesForPiece(currentBoard, row, col, moveHistory).toSet()
        } else if (selectedSquare != null && (row to col) in validMoves) {
            val moveStr = encodeVoteMove(selectedSquare!!, row to col)
            if (isGuessMode) {
                handleGuessMove(moveStr)
            } else {
                submitVote(moveStr)
            }
            selectedSquare = null
            validMoves = emptySet()
        } else {
            selectedSquare = null
            validMoves = emptySet()
        }
    }

    private fun handleGuessMove(move: String) {
        val moves = pgnMoves ?: return
        val currentIdx = _uiState.value.currentMoveIndex
        val expectedMoveSan = moves.getOrNull(currentIdx) ?: return
        
        val currentBoard = _uiState.value.board
        val pgnMovesList = moves.take(currentIdx)
        val moveHistory = ChessLogic.replayBoardWithHistory(pgnMovesList)
        val turnColor = if (currentIdx % 2 == 0) PieceColor.White else PieceColor.Black
        
        val expectedMove = ChessLogic.findMoveFromSan(currentBoard, expectedMoveSan, turnColor, moveHistory)
        
        val expectedMoveStr = if (expectedMove != null) {
            ChessLogic.boardSquare(expectedMove.first.first, expectedMove.first.second) +
            ChessLogic.boardSquare(expectedMove.second.first, expectedMove.second.second)
        } else ""

        if (move == expectedMoveStr) {
            // Correct guess!
            val nextIndex = currentIdx + 1
            val nextBoard = ChessLogic.replayBoardAtMove(moves, nextIndex)
            val nextTurn = if (nextIndex % 2 == 0) "white" else "black"
            
            _uiState.update { it.copy(
                board = nextBoard,
                currentMoveIndex = nextIndex,
                turn = nextTurn,
                lastMoveResult = UiText.guessCorrect(language, expectedMoveSan),
                error = null
            ) }
            
            // If the next move is the opponent's and we are only guessing one side, play it automatically
            checkAutoPlayNextMove(nextIndex)
        } else {
            // Convert coordinate move to something more readable if possible, or just use the input
            _uiState.update { it.copy(
                error = UiText.guessWrong(language, move),
                lastMoveResult = null
            ) }
        }
    }

    private fun checkAutoPlayNextMove(index: Int) {
        val moves = pgnMoves ?: return
        if (index >= moves.size) return

        val turn = if (index % 2 == 0) "white" else "black"
        val shouldAutoPlay = when (guessModeOption) {
            "white" -> turn == "black"
            "black" -> turn == "white"
            else -> false
        }

        if (shouldAutoPlay) {
            viewModelScope.launch {
                kotlinx.coroutines.delay(500)
                val nextIndex = index + 1
                val nextBoard = ChessLogic.replayBoardAtMove(moves, nextIndex)
                val nextTurn = if (nextIndex % 2 == 0) "white" else "black"
                _uiState.update { it.copy(
                    board = nextBoard,
                    currentMoveIndex = nextIndex,
                    turn = nextTurn
                ) }
                checkAutoPlayNextMove(nextIndex)
            }
        }
    }

    private fun encodeVoteMove(from: Pair<Int, Int>, to: Pair<Int, Int>): String {
        return boardSquare(from.first, from.second) + boardSquare(to.first, to.second)
    }

    private fun boardSquare(r: Int, c: Int): String {
        return "${'a' + c}${8 - r}"
    }

    fun submitVote(move: String) {
        val id = gameId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingVote = true) }
            chessRepository.submitVote(id, move)
                .onSuccess {
                    _uiState.update { it.copy(isSubmittingVote = false) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isSubmittingVote = false, error = error.message) }
                }
        }
    }

    fun closeVoteRound(force: Boolean = false) {
        val id = gameId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isClosingRound = true) }
            chessRepository.closeVoteRound(id, force)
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
    val gameTitle: String? = null,
    val board: Array<Array<Piece?>> = initialBoard(),
    val turn: String = "white",
    val currentMoveIndex: Int = 0,
    val isGuessMode: Boolean = false,
    val isLoading: Boolean = true,
    val isSubmittingVote: Boolean = false,
    val isClosingRound: Boolean = false,
    val error: String? = null,
    val lastMoveResult: String? = null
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
