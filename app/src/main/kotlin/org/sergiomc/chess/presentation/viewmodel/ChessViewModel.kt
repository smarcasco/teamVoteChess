package org.sergiomc.chess.presentation.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.sergiomc.chess.*
import org.sergiomc.chess.domain.model.Piece
import org.sergiomc.chess.domain.model.PieceColor
import org.sergiomc.chess.domain.usecase.ChessLogic
import org.sergiomc.chess.domain.repository.ChessRepository
import org.sergiomc.chess.domain.repository.TeamRepository
import org.sergiomc.chess.domain.repository.UserRepository
import org.sergiomc.chess.domain.repository.GameSnapshot
import org.sergiomc.chess.domain.repository.SettingsRepository

@HiltViewModel
class ChessViewModel @Inject constructor(
    private val chessRepository: ChessRepository,
    private val userRepository: UserRepository,
    private val teamRepository: TeamRepository,
    private val settingsRepository: SettingsRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val gameId: String? = savedStateHandle["extra_game_id"] ?: savedStateHandle["gameId"]
    private val gameTitle: String? = savedStateHandle["extra_game_title"]
    private val isGuessMode: Boolean = savedStateHandle["extra_is_guess_mode"] ?: false
    private val pgnMoves: List<String>? = savedStateHandle["extra_pgn_moves"]
    private val guessModeOption: String? = savedStateHandle["extra_guess_mode_option"]

    private val language: AppLanguage = settingsRepository.getLanguage()
    val currentUserUid: String?
        get() = _currentUserUid
    private var _currentUserUid: String? = null

    private val _uiState = MutableStateFlow(ChessUiState(isGuessMode = isGuessMode, gameTitle = gameTitle))
    val uiState: StateFlow<ChessUiState> = _uiState.asStateFlow()

    // Current viewing index for navigation in Guess Mode
    private var viewingMoveIndex = 0

    // Internal UI-only state (selections, etc.)
    var selectedSquare by mutableStateOf<Pair<Int, Int>?>(null)
        private set
    var validMoves by mutableStateOf(emptySet<Pair<Int, Int>>())
        private set

    init {
        viewModelScope.launch {
            userRepository.getCurrentUser().collect { user ->
                _currentUserUid = user?.uid
                updateCreatorStatus()
            }
        }
        if (isGuessMode && pgnMoves != null) {
            setupGuessMode()
        } else if (gameId != null) {
            observeGame()
        } else {
            // Not Guess Mode and no gameId? Stop loading to show error or empty state
            _uiState.update { it.copy(isLoading = false, error = "Game ID not found") }
        }
    }

    private fun setupGuessMode() {
        val moves = pgnMoves ?: return
        viewingMoveIndex = 0
        val board = ChessLogic.replayBoardAtMove(moves, viewingMoveIndex)
        val turn = if (viewingMoveIndex % 2 == 0) "white" else "black"
        
        _uiState.update { it.copy(
            board = board,
            turn = turn,
            currentMoveIndex = 0,
            viewingMoveIndex = 0,
            isLoading = false,
            canGoBack = false,
            canGoForward = false,
            previousMoveSan = null,
            totalMoves = moves.size
        ) }
        updateHint(0, board)
    }

    fun navigateBack() {
        if (isGuessMode) {
            if (viewingMoveIndex <= 0) return
            viewingMoveIndex--
        } else {
            if (viewingMoveIndex <= 0) return
            viewingMoveIndex--
        }
        updateBoardForViewingIndexInternal()
    }

    fun navigateForward() {
        if (isGuessMode) {
            if (viewingMoveIndex >= _uiState.value.currentMoveIndex) return
            viewingMoveIndex++
        } else {
            val moves = _uiState.value.gameSnapshot?.pgnMoves ?: return
            if (viewingMoveIndex >= moves.size) return
            viewingMoveIndex++
        }
        updateBoardForViewingIndexInternal()
    }

    fun updateBoardForViewingIndex() {
        viewingMoveIndex = _uiState.value.currentMoveIndex
        updateBoardForViewingIndexInternal()
    }

    private fun updateBoardForViewingIndexInternal() {
        val moves = if (isGuessMode) pgnMoves else _uiState.value.gameSnapshot?.pgnMoves
        if (moves == null) return
        
        val board = ChessLogic.replayBoardAtMove(moves, viewingMoveIndex)
        val turn = if (viewingMoveIndex % 2 == 0) "white" else "black"
        
        // Calculate last move for the viewing index
        val lastMoveCoords = if (viewingMoveIndex > 0) {
            val prevIdx = viewingMoveIndex - 1
            val prevBoard = ChessLogic.replayBoardAtMove(moves, prevIdx)
            val san = moves[prevIdx]
            val turnColor = if (prevIdx % 2 == 0) PieceColor.White else PieceColor.Black
            val history = ChessLogic.replayBoardWithHistory(moves.take(prevIdx))
            ChessLogic.findMoveFromSan(prevBoard, san, turnColor, history)
        } else null

        val currentIdxLimit = if (isGuessMode) _uiState.value.currentMoveIndex else moves.size

        _uiState.update { it.copy(
            board = board,
            turn = turn,
            viewingMoveIndex = viewingMoveIndex,
            lastMove = lastMoveCoords,
            canGoBack = viewingMoveIndex > 0,
            canGoForward = viewingMoveIndex < currentIdxLimit,
            previousMoveSan = if (viewingMoveIndex > 0) moves[viewingMoveIndex - 1] else null
        ) }
    }

    private fun updateHint(index: Int, board: Array<Array<Piece?>>) {
        val moves = pgnMoves ?: return
        val expectedMoveSan = moves.getOrNull(index) ?: return
        
        // Only show hint if it's the player's turn to guess
        val turn = if (index % 2 == 0) "white" else "black"
        val isPlayerTurn = when (guessModeOption) {
            "white" -> turn == "white"
            "black" -> turn == "black"
            else -> true
        }
        
        if (!isPlayerTurn) {
            _uiState.update { it.copy(hint = null) }
            return
        }

        val pgnMovesList = moves.take(index)
        val moveHistory = ChessLogic.replayBoardWithHistory(pgnMovesList)
        val turnColor = if (index % 2 == 0) PieceColor.White else PieceColor.Black
        
        val move = ChessLogic.findMoveFromSan(board, expectedMoveSan, turnColor, moveHistory)
        if (move != null) {
            val source = move.first
            val piece = board[source.first][source.second]
            if (piece != null) {
                val squareStr = ChessLogic.boardSquare(source.first, source.second)
                _uiState.update { it.copy(hint = UiText.guessHint(language, piece.type, squareStr)) }
            }
        } else {
            _uiState.update { it.copy(hint = null) }
        }
    }

    private fun observeGame() {
        val id = gameId ?: return
        viewModelScope.launch {
            chessRepository.getGameById(id).collect { result ->
                result.onSuccess { snapshot ->
                    val now = System.currentTimeMillis()
                    val timeLeft = if (snapshot.voteDeadlineMs != null) {
                        ((snapshot.voteDeadlineMs - now) / 1000).toInt().coerceAtLeast(0)
                    } else 0

                    // Auto-close round if time is up and we are not already closing it
                    if (timeLeft == 0 && snapshot.status == "active" && snapshot.voteRound > 0 && !_uiState.value.isClosingRound) {
                        closeVoteRound()
                    }

                    val oldSnapshot = _uiState.value.gameSnapshot
                    val roundChanged = oldSnapshot != null && oldSnapshot.voteRound != snapshot.voteRound

                    val isAtEndBeforeUpdate = oldSnapshot == null || viewingMoveIndex == oldSnapshot.pgnMoves.size

                    val newViewingIndex = if (isAtEndBeforeUpdate) snapshot.pgnMoves.size else viewingMoveIndex
                    val moves = snapshot.pgnMoves
                    
                    if ((snapshot.status == "completed" || snapshot.status == "finished") && oldSnapshot?.status == "active") {
                        updateTeamElos(snapshot)
                    }

                    _uiState.update { it.copy(
                        gameSnapshot = snapshot,
                        board = if (newViewingIndex == snapshot.pgnMoves.size) {
                            boardFromFen(snapshot.fen) ?: initialBoard()
                        } else {
                            ChessLogic.replayBoardAtMove(moves, newViewingIndex)
                        },
                        turn = if (newViewingIndex == snapshot.pgnMoves.size) {
                            snapshot.turn
                        } else {
                            if (newViewingIndex % 2 == 0) "white" else "black"
                        },
                        viewingMoveIndex = newViewingIndex,
                        currentMoveIndex = snapshot.pgnMoves.size,
                        isLoading = false,
                        error = null,
                        isCreator = snapshot.createdBy.isNotEmpty() && snapshot.createdBy == currentUserUid,
                        timeLeftSec = timeLeft,
                        lastMoveResult = if (roundChanged) null else it.lastMoveResult,
                        canGoBack = newViewingIndex > 0,
                        canGoForward = newViewingIndex < snapshot.pgnMoves.size
                    ) }
                    
                    viewingMoveIndex = newViewingIndex
                }.onFailure { error ->
                    _uiState.update { it.copy(error = error.message, isLoading = false) }
                }
            }
        }

        // Timer for real-time countdown
        viewModelScope.launch {
            try {
                while (currentCoroutineContext().isActive) {
                    kotlinx.coroutines.delay(1000)
                    val snapshot = _uiState.value.gameSnapshot
                    val now = System.currentTimeMillis()
                    val timeLeft = if (snapshot?.voteDeadlineMs != null) {
                        ((snapshot.voteDeadlineMs - now) / 1000).toInt().coerceAtLeast(0)
                    } else {
                        0
                    }
                    if (timeLeft != _uiState.value.timeLeftSec) {
                        _uiState.update { it.copy(timeLeftSec = timeLeft) }

                        // Auto-close round if time is up and we are not already closing it
                        if (timeLeft == 0 && snapshot?.status == "active" && snapshot.voteRound > 0 && !_uiState.value.isClosingRound) {
                            closeVoteRound()
                        }
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                // Normal cancellation
            }
        }
    }

    private fun updateCreatorStatus() {
        val snapshot = _uiState.value.gameSnapshot ?: return
        val isCreator = snapshot.createdBy.isNotEmpty() && snapshot.createdBy == currentUserUid
        if (isCreator != _uiState.value.isCreator) {
            _uiState.update { it.copy(isCreator = isCreator) }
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
            viewingMoveIndex = nextIndex
            val nextBoard = ChessLogic.replayBoardAtMove(moves, nextIndex)
            val nextTurn = if (nextIndex % 2 == 0) "white" else "black"
            
            _uiState.update { it.copy(
                board = nextBoard,
                currentMoveIndex = nextIndex,
                viewingMoveIndex = nextIndex,
                turn = nextTurn,
                lastMove = expectedMove,
                lastMoveResult = UiText.guessCorrect(language, expectedMoveSan),
                error = null,
                canGoBack = nextIndex > 0,
                canGoForward = false,
                previousMoveSan = expectedMoveSan,
                canShowSolution = false
            ) }
            
            updateHint(nextIndex, nextBoard)
            
            // If the next move is the opponent's and we are only guessing one side, play it automatically
            checkAutoPlayNextMove(nextIndex)
        } else {
            // Convert coordinate move to something more readable if possible, or just use the input
            _uiState.update { it.copy(
                error = UiText.guessWrong(language, move),
                lastMoveResult = null,
                canShowSolution = true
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
                viewingMoveIndex = nextIndex
                
                val currentBoard = _uiState.value.board
                val expectedMoveSan = moves.getOrNull(index) ?: return@launch
                val turnColor = if (index % 2 == 0) PieceColor.White else PieceColor.Black
                val moveHistory = ChessLogic.replayBoardWithHistory(moves.take(index))
                val lastMoveCoords = ChessLogic.findMoveFromSan(currentBoard, expectedMoveSan, turnColor, moveHistory)

                val nextBoard = ChessLogic.replayBoardAtMove(moves, nextIndex)
                val nextTurn = if (nextIndex % 2 == 0) "white" else "black"
                _uiState.update { it.copy(
                    board = nextBoard,
                    currentMoveIndex = nextIndex,
                    viewingMoveIndex = nextIndex,
                    turn = nextTurn,
                    lastMove = lastMoveCoords,
                    canGoBack = nextIndex > 0,
                    canGoForward = false,
                    previousMoveSan = expectedMoveSan,
                    canShowSolution = false
                ) }
                updateHint(nextIndex, nextBoard)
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
                    _uiState.update { it.copy(
                        isSubmittingVote = false,
                        lastMoveResult = UiText.voteSubmitted(language, move)
                    ) }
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

    fun revealSolution() {
        val moves = pgnMoves ?: return
        val currentIdx = _uiState.value.currentMoveIndex
        val expectedMoveSan = moves.getOrNull(currentIdx) ?: return
        
        _uiState.update { it.copy(
            error = UiText.guessModeFailedInfo(language, expectedMoveSan),
            canShowSolution = false
        ) }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun clearViewModel() {
        viewModelScope.coroutineContext[Job]?.cancelChildren()
    }

    private fun updateTeamElos(snapshot: org.sergiomc.chess.domain.repository.GameSnapshot) {
        val winner = snapshot.winner
        val whiteTeamId = snapshot.whiteTeamId
        val blackTeamId = snapshot.blackTeamId
        val whitePlayerId = snapshot.whitePlayerId
        val blackPlayerId = snapshot.blackPlayerId

        viewModelScope.launch {
            // Team ELO updates
            if (whiteTeamId != null && blackTeamId != null) {
                val whiteTeam = teamRepository.getTeamById(whiteTeamId).getOrNull()
                val blackTeam = teamRepository.getTeamById(blackTeamId).getOrNull()

                if (whiteTeam != null && blackTeam != null) {
                    val k = 40 // K-factor
                    val expectedWhite = 1.0 / (1.0 + Math.pow(10.0, (blackTeam.elo - whiteTeam.elo) / 400.0))
                    val expectedBlack = 1.0 / (1.0 + Math.pow(10.0, (whiteTeam.elo - blackTeam.elo) / 400.0))

                    val (scoreWhite, scoreBlack) = when (winner) {
                        "white" -> 1.0 to 0.0
                        "black" -> 0.0 to 1.0
                        else -> 0.5 to 0.5
                    }

                    val newWhiteElo = whiteTeam.elo + (k * (scoreWhite - expectedWhite)).toInt()
                    val newBlackElo = blackTeam.elo + (k * (scoreBlack - expectedBlack)).toInt()

                    teamRepository.updateTeamElo(whiteTeamId, newWhiteElo)
                    teamRepository.updateTeamElo(blackTeamId, newBlackElo)
                }
            }

            // Individual Player ELO updates
            if (whitePlayerId != null && blackPlayerId != null) {
                val whiteProfile = userRepository.loadProfile(whitePlayerId).getOrNull()
                val blackProfile = userRepository.loadProfile(blackPlayerId).getOrNull()

                if (whiteProfile != null && blackProfile != null) {
                    val k = 40
                    val expectedWhite = 1.0 / (1.0 + Math.pow(10.0, (blackProfile.elo - whiteProfile.elo) / 400.0))
                    val expectedBlack = 1.0 / (1.0 + Math.pow(10.0, (whiteProfile.elo - blackProfile.elo) / 400.0))

                    val (scoreWhite, scoreBlack) = when (winner) {
                        "white" -> 1.0 to 0.0
                        "black" -> 0.0 to 1.0
                        else -> 0.5 to 0.5
                    }

                    val newWhiteElo = whiteProfile.elo + (k * (scoreWhite - expectedWhite)).toInt()
                    val newBlackElo = blackProfile.elo + (k * (scoreBlack - expectedBlack)).toInt()

                    userRepository.updateUserElo(whitePlayerId, newWhiteElo)
                    userRepository.updateUserElo(blackPlayerId, newBlackElo)
                }
            }
        }
    }

    private suspend fun updateIndividualElo(uid: String, delta: Int) {
        userRepository.loadProfile(uid).onSuccess { profile ->
            userRepository.updateUserElo(uid, profile.elo + delta)
        }
    }

    fun getBoardSettings() = settingsRepository.getBoardSettings()
    
    fun saveBoardSettings(pieceSize: Float, white: String, black: String, light: String, dark: String) {
        settingsRepository.saveBoardSettings(org.sergiomc.chess.domain.model.BoardUiSettings(
            pieceSize = pieceSize,
            whitePieceKey = white,
            blackPieceKey = black,
            lightSquareKey = light,
            darkSquareKey = dark
        ))
    }
}

data class ChessUiState(
    val gameSnapshot: GameSnapshot? = null,
    val gameTitle: String? = null,
    val board: Array<Array<Piece?>> = initialBoard(),
    val turn: String = "white",
    val currentMoveIndex: Int = 0,
    val viewingMoveIndex: Int = 0,
    val isGuessMode: Boolean = false,
    val isLoading: Boolean = true,
    val isSubmittingVote: Boolean = false,
    val isClosingRound: Boolean = false,
    val error: String? = null,
    val lastMoveResult: String? = null,
    val lastMove: Pair<Pair<Int, Int>, Pair<Int, Int>>? = null,
    val hint: String? = null,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val previousMoveSan: String? = null,
    val totalMoves: Int = 0,
    val canShowSolution: Boolean = false,
    val isCreator: Boolean = false,
    val timeLeftSec: Int = 0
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
