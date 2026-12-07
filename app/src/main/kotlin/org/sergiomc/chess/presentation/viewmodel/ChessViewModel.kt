package org.sergiomc.chess.presentation.viewmodel

import android.util.Log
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
import java.util.*
import org.sergiomc.chess.*
import org.sergiomc.chess.domain.model.*
import org.sergiomc.chess.domain.usecase.ChessLogic
import org.sergiomc.chess.domain.usecase.StockfishEngine
import org.sergiomc.chess.domain.analysis.HeuristicAnalyzer
import org.sergiomc.chess.domain.analysis.OpeningDetector
import org.sergiomc.chess.domain.repository.ChessRepository
import org.sergiomc.chess.domain.repository.TeamRepository
import org.sergiomc.chess.domain.repository.UserRepository
import org.sergiomc.chess.domain.repository.GameSnapshot
import org.sergiomc.chess.domain.repository.GuessFailedMoveEntry
import org.sergiomc.chess.domain.repository.SettingsRepository
import org.sergiomc.chess.domain.repository.PositionRepository
import org.sergiomc.chess.data.StoriesRepository

enum class WinningOption { WHITE, EQUAL, BLACK }

@HiltViewModel
class ChessViewModel @Inject constructor(
    private val chessRepository: ChessRepository,
    private val userRepository: UserRepository,
    private val teamRepository: TeamRepository,
    private val settingsRepository: SettingsRepository,
    private val stockfishEngine: StockfishEngine,
    private val positionRepository: PositionRepository,
    private val storiesRepository: StoriesRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val gameId: String? = (savedStateHandle.get<String>("extra_game_id") ?: savedStateHandle.get<String>("gameId") ?: savedStateHandle.get<String>("extra_game_title"))
    private val gameTitle: String? = savedStateHandle["extra_game_title"]
    private var isGuessMode: Boolean = savedStateHandle["extra_is_guess_mode"] ?: false
    private val pgnMoves: List<PgnMove>? = savedStateHandle["extra_pgn_moves"]
    // If a caller (e.g. ChessActivity) wants to provide a dynamic set of moves
    // (stories), we store them here and use activePgnMoves() to access the current source.
    private var overridePgnMoves: List<PgnMove>? = null
    private fun activePgnMoves(): List<PgnMove>? = overridePgnMoves ?: pgnMoves

    // Story playback state
    private var storyMoves: List<org.sergiomc.chess.data.StoryMove>? = null
    private var storyLang: org.sergiomc.chess.AppLanguage? = null
    private var storyIndex: Int = 0
    private var isStoryMode: Boolean = false
    private var storyWhiteName: String = ""
    private var storyBlackName: String = ""
    private var storyId: String? = null
    private var currentPgnMove: PgnMove? = null
    private var guessModeOption: String? = savedStateHandle["extra_guess_mode_option"]

    // Position Mode fields
    private val isPositionMode: Boolean = savedStateHandle["extra_is_position_mode"] ?: false
    private val positionId: String? = savedStateHandle["extra_position_id"]
    private val positionFen: String? = savedStateHandle["extra_position_fen"]
    private val positionPlayer: String? = savedStateHandle["extra_position_player"]
    private val positionName: String? = savedStateHandle["extra_position_name"]
    private val positionBotLevel: Int = savedStateHandle["extra_position_bot_level"] ?: 3
    val positionIsChess960: Boolean = savedStateHandle["extra_position_is_chess960"] ?: false
    // Free play mode (local sandbox)
    private val isFreeMode: Boolean = savedStateHandle["extra_is_free_mode"] ?: false

    private val language: AppLanguage = settingsRepository.getLanguage()
    val currentUserUid: String?
        get() = _currentUserUid
    private var _currentUserUid: String? = null
    
    private val _allUsers = MutableStateFlow<List<org.sergiomc.chess.domain.model.UserProfile>>(emptyList())
    val allUsers: StateFlow<List<org.sergiomc.chess.domain.model.UserProfile>> = _allUsers.asStateFlow()

    private var botMoveJob: Job? = null
    private var lastBotTriggeredRound: Int = -1
    private var lastAutoCloseTriggeredRound: Int = -1
    private var evalJob: Job? = null
    private var lastLoginUpdated = false
    private val moveEvaluations = mutableMapOf<Int, StockfishEngine.StockfishEval?>()
    private val moveClassifications = mutableMapOf<Int, String>()
    /** Cache of correctEvalText per moveIndex – computed only the first time a wrong move is made. */
    private val correctEvalCache = mutableMapOf<Int, String>()

    /** Castling rights parsed from the initial position FEN (Chess960 or standard). */
    private var positionCastlingRights: ChessLogic.CastlingRights? = null

    private val _uiState = MutableStateFlow(
        ChessUiState(
            isGuessMode = isGuessMode,
            isFreeMode = isFreeMode,
            gameTitle = gameTitle,
            boardSettings = settingsRepository.getBoardSettings()
        )
    )
    val uiState: StateFlow<ChessUiState> = _uiState.asStateFlow()

    // Current viewing index for navigation in Guess Mode
    private var viewingMoveIndex = 0
    private var savedGuessProgressIndex = 0
    /** Saved currentMoveIndex before entering online-history bot play mode (to restore the real total). */
    private var savedOnlineCurrentMoveIndex = 0
    /** If we start a local bot play from Guess Mode, remember it so we can restore state on stop */
    private var startedBotFromGuessMode = false

    // Internal UI-only state (selections, etc.)
    var selectedSquare by mutableStateOf<Pair<Int, Int>?>(null)
        private set
    var validMoves by mutableStateOf(emptySet<Pair<Int, Int>>())
        private set
    var showVoteDialog by mutableStateOf(false)

    init {
        viewModelScope.launch {
            userRepository.getAllUsers().collect { users ->
                _allUsers.value = users
            }
        }

        viewModelScope.launch {
            userRepository.getAllUsers().collect { users ->
                _allUsers.value = users
            }
        }

        var boardSettingsLoaded = false
        viewModelScope.launch {
            userRepository.getCurrentUser().collect { user ->
                _currentUserUid = user?.uid
                updateCreatorStatus()
                // In position mode, free mode or guess mode, isCreator comes from the user profile (no game snapshot available)
                if ((isPositionMode || isGuessMode || isFreeMode) && user != null) {
                    _uiState.update { it.copy(isCreator = user.isCreator) }
                }

                if (user?.uid != null && !lastLoginUpdated) {
                    lastLoginUpdated = true
                    val lastLogin = user.lastLogin
                    val now = System.currentTimeMillis()
                    if (shouldUpdateLastLogin(lastLogin?.time, now)) {
                        userRepository.updateLastLogin(user.uid, Date(now))
                    }
                }

                // Cargar ajustes del tablero desde Firestore SOLO la primera vez que el usuario esté disponible
                if (user?.uid != null && !boardSettingsLoaded) {
                    boardSettingsLoaded = true
                    val remote = settingsRepository.loadBoardSettingsRemote(user.uid)
                    if (remote != null) {
                        _uiState.update { it.copy(boardSettings = remote) }
                    }
                }
            }
        }

        if (gameId != null) {
            viewModelScope.launch {
                // Keep track of the last job to cancel it when FEN changes
                var descriptionJob: Job? = null
                _uiState.map { it.board to it.turn }.distinctUntilChanged().collect { (board, turn) ->
                    descriptionJob?.cancel()
                    val fen = ChessLogic.boardToRepetitionState(
                        board,
                        if (turn == "white") PieceColor.White else PieceColor.Black,
                        emptyList()
                    )
                    descriptionJob = launch {
                        chessRepository.getGameMoveDescriptions(fen).collect { description ->
                            _uiState.update { it.copy(gameDescriptions = mapOf(_uiState.value.viewingMoveIndex to (description ?: ""))) }
                        }
                    }
                }
            }
        }

        if (isPositionMode && positionFen != null) {
            setupPositionMode()
        } else if (isGuessMode && activePgnMoves() != null) {
            setupGuessMode()
        } else if (isFreeMode) {
            startFreeMode()
            requestEvaluation(ChessLogic.INITIAL_FEN, index = 0)
        } else if (gameId != null) {
            observeGame()
        } else {
            // Not Guess Mode and no gameId? Stop loading to show error or empty state
            _uiState.update { it.copy(isLoading = false, error = "Game ID not found") }
        }
    }

    // Public entry so callers (e.g. ChessActivity) can enable Free Play when
    // the SavedStateHandle extras are not populated by the Activity factory.
    fun startFreeMode() {
        // Initialize a local sandbox board for free play
        val board = initialBoard()
        _uiState.update { it.copy(
            board = board,
            turn = "white",
            isLoading = false,
            isFreeMode = true,
            isLocalBotPlay = false,
            localPositionMoveHistory = emptyList(),
            currentMoveIndex = 0,
            viewingMoveIndex = 0,
            gameTitle = "Free Play"
        ) }
    }

    private fun setupGuessMode() {
        val moves = activePgnMoves() ?: return

        // Check if we should continue a saved game
        val saved = settingsRepository.getSavedGuessGame()
        val shouldContinue = saved != null && saved.gameId == gameId && saved.moveIndex < moves.size

        var board: Array<Array<Piece?>> = Array(8) { arrayOfNulls<Piece>(8) }
        val turn: String
        val moveIndex: Int

        if (shouldContinue) {
            moveIndex = saved!!.moveIndex
            viewingMoveIndex = moveIndex
            val sanMoves = moves.map { it.san }
            board = ChessLogic.replayBoardAtMove(sanMoves, moveIndex)
            turn = if (moveIndex % 2 == 0) "white" else "black"
            // Load saved failed moves for this game
            val failedMoves = settingsRepository.getGuessFailedMoves(gameId)

            _uiState.update { it.copy(
                board = board,
                turn = turn,
                currentMoveIndex = moveIndex,
                viewingMoveIndex = moveIndex,
                isLoading = false,
                canGoBack = moveIndex > 0,
                canGoForward = false,
                previousMoveSan = if (moveIndex > 0) moves[moveIndex - 1].san else null,
                totalMoves = moves.size,
                pgnMoves = moves,
                guessCorrectCount = saved.correctCount,
                guessWrongCount = saved.wrongCount,
                hasAttemptedCurrentMove = false,
                guessModeOption = guessModeOption,
                isWinningGuessMode = guessModeOption == "winning",
                guessFailedMoves = failedMoves
            ) }
        } else {
            moveIndex = 0
            viewingMoveIndex = 0
            val sanMoves = moves.map { it.san }
            board = ChessLogic.replayBoardAtMove(sanMoves, 0)
            turn = if (0 % 2 == 0) "white" else "black"
            // Starting fresh: clear any previous failed moves for this game
            if (gameId != null) settingsRepository.clearGuessFailedMoves(gameId)

            _uiState.update { it.copy(
                board = board,
                turn = turn,
                currentMoveIndex = 0,
                viewingMoveIndex = 0,
                isLoading = false,
                canGoBack = false,
                canGoForward = false,
                previousMoveSan = null,
                totalMoves = moves.size,
                pgnMoves = moves,
                guessCorrectCount = 0,
                guessWrongCount = 0,
                hasAttemptedCurrentMove = false,
                guessModeOption = guessModeOption,
                isWinningGuessMode = guessModeOption == "winning",
                guessFailedMoves = emptyList()
            ) }
        }

        updateHint(moveIndex, board)
        checkAutoPlayNextMove(moveIndex)

        // Request evaluation for the initial Guess Mode position
        val turnColor = if (moveIndex % 2 == 0) PieceColor.White else PieceColor.Black
        val history = ChessLogic.replayBoardWithHistory(moves.take(moveIndex).map { it.san })
        val fen = ChessLogic.boardToRepetitionState(board, turnColor, history)
        Log.d("ChessViewModel", "setupGuessMode: requesting eval for index $moveIndex, fen=$fen")
        println("DEBUG: setupGuessMode requesting eval for index $moveIndex")
        requestEvaluation(fen, index = moveIndex)
    }

    private fun setupPositionMode() {
        val fen = positionFen ?: return
        val board = ChessLogic.boardFromFen(fen) ?: run {
            _uiState.update { it.copy(isLoading = false, error = "Invalid FEN position") }
            return
        }
        val playerColor = positionPlayer ?: "white"

        // Rule: Chess960 always starts White. Standard positions always start the player.
        val initialTurn = if (positionIsChess960) "white" else playerColor

        // Parse castling rights from FEN for Chess960 positions
        positionCastlingRights = ChessLogic.parseCastlingRightsFromFen(fen)

        _uiState.update { it.copy(
            board = board,
            turn = initialTurn,
            isLoading = false,
            isPositionMode = true,
            positionIsChess960 = positionIsChess960,
            isLocalBotPlay = true,
            localBotLevel = positionBotLevel,
            localPlayerColor = playerColor,
            gameTitle = positionName
        ) }
        requestEvaluation(fen, index = 0)
        checkLocalBotMove()
    }

    fun saveGuessGameProgress() {
        val id = gameId ?: return
        if (!isGuessMode) return
        val state = _uiState.value

        settingsRepository.saveSavedGuessGame(
            gameId = id,
            moveIndex = state.currentMoveIndex,
            correctCount = state.guessCorrectCount,
            wrongCount = state.guessWrongCount,
            guessModeOption = guessModeOption ?: "both"
        )

        // Show a visual confirmation
        val message = if (language == AppLanguage.Spanish) "Progreso guardado correctamente" else "Progress saved successfully"
        _uiState.update { it.copy(lastMoveResult = message) }
        
        // Clear message after a while if not handled by snackbar naturally
        viewModelScope.launch {
            kotlinx.coroutines.delay(3000)
            if (_uiState.value.lastMoveResult == message) {
                _uiState.update { it.copy(lastMoveResult = null) }
            }
        }
    }

    /**
     * Marks the uiState as story mode immediately (synchronously) so the toolbar
     * hides chat/votes/members buttons before the async move fetch completes.
     */
    fun markStoryMode() {
        _uiState.update { it.copy(isStoryMode = true) }
    }

    /** Start story playback using preloaded StoryMove list from StoriesRepository. */
    fun startStoryWithMoves(
        moves: List<org.sergiomc.chess.data.StoryMove>,
        uiLang: org.sergiomc.chess.AppLanguage,
        whiteName: String = "",
        blackName: String = "",
        storyId: String? = null,
        isCreator: Boolean = false,
        guessModeOption: String? = null
    ) {
        // Convert StoryMove -> PgnMove using the provided correctMove (fallback to empty SAN)
        val pgn = moves.map { mv -> PgnMove(mv.correctMove ?: "") }
        this.storyMoves = moves
        this.storyLang = uiLang
        this.storyIndex = 0
        this.isStoryMode = true
        this.overridePgnMoves = pgn
        this.storyWhiteName = whiteName
        this.storyBlackName = blackName
        this.storyId = storyId
        if (guessModeOption != null) {
            this.guessModeOption = guessModeOption
        }

        // Reuse existing guess-mode setup to initialize board/progress UI
        isGuessMode = true
        setupGuessMode()

        // Show first move description (localized)
        val desc = localizedDescriptionForMove(0)
        _uiState.update { 
            it.copy(
                storyDescription = desc, 
                isStoryMode = true,
                isCreator = isCreator
            )
        }

        // Trigger auto-play for first move if necessary
        checkAutoPlayNextMove(0)
    }

    private fun localizedDescriptionForMove(index: Int): String? {
        val list = storyMoves ?: return null
        if (index < 0 || index >= list.size) return null
        val move = list[index]
        val map = move.description
        val lang = storyLang ?: language
        val raw = if (map.isEmpty()) null
            else map[lang.code] ?: map[AppLanguage.Spanish.code] ?: map[AppLanguage.English.code] ?: map.values.firstOrNull()
        val text = raw?.let { applyStoryProtagonists(it) }

        // A move with no correctMove signals the end of the story
        val isEnd = move.correctMove.isNullOrBlank()
        val endSuffix = if (isEnd) {
            "\n\n${if (lang == org.sergiomc.chess.AppLanguage.Spanish) "FIN" else "THE END"}"
        } else null

        return when {
            text != null && endSuffix != null -> text + endSuffix
            text != null -> text
            endSuffix != null -> endSuffix.trimStart()
            else -> null
        }
    }

    private fun applyStoryProtagonists(text: String): String {
        var result = text
        if (storyWhiteName.isNotBlank()) {
            result = result.replace(Regex("\\bblancas\\b", RegexOption.IGNORE_CASE), storyWhiteName)
            result = result.replace(Regex("\\bblanco\\b", RegexOption.IGNORE_CASE), storyWhiteName)
            result = result.replace(Regex("\\bwhite\\b", RegexOption.IGNORE_CASE), storyWhiteName)
        }
        if (storyBlackName.isNotBlank()) {
            result = result.replace(Regex("\\bnegras\\b", RegexOption.IGNORE_CASE), storyBlackName)
            result = result.replace(Regex("\\bnegro\\b", RegexOption.IGNORE_CASE), storyBlackName)
            result = result.replace(Regex("\\bblack\\b", RegexOption.IGNORE_CASE), storyBlackName)
        }
        return result
    }

    fun hasSavedGuessGame(): Boolean {
        val saved = settingsRepository.getSavedGuessGame()
        return saved != null && saved.gameId == gameId
    }

    fun clearSavedGuessGame() {
        settingsRepository.clearSavedGuessGame()
    }

    private fun calculateGuessTotalMoves(allMoves: List<PgnMove>): Int = when (guessModeOption) {
        "white" -> (allMoves.size + 1) / 2
        "black" -> allMoves.size / 2
        else -> allMoves.size
    }

    private fun saveGuessResultToFirestore(correctCount: Int, totalMoves: Int) {
        val uid = _currentUserUid ?: return
        val id = gameId ?: return
        val mode = guessModeOption ?: "both"
        // Use a standalone scope so the save is NOT cancelled when the ViewModel/Activity
        // is destroyed (e.g. user presses Back right after finishing the game).
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            userRepository.saveGuessResult(uid, id, mode, correctCount, totalMoves)
        }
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
        if (isGuessMode) {
            updateHint(viewingMoveIndex, _uiState.value.board)
        }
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
        if (isGuessMode) {
            updateHint(viewingMoveIndex, _uiState.value.board)
        }
    }

    fun updateBoardForViewingIndex() {
        viewingMoveIndex = _uiState.value.currentMoveIndex
        updateBoardForViewingIndexInternal()
    }

    fun onPromotionPieceSelected(pieceType: PieceType) {
        val pendingMove = _uiState.value.pendingPromotionMove ?: return
        val moveStr = ChessLogic.encodeVoteMove(pendingMove.first, pendingMove.second, pieceType)
        
        if (_uiState.value.isLocalBotPlay) {
            handleLocalMove(moveStr)
        } else if (isGuessMode) {
            handleGuessMove(moveStr)
        } else {
            submitVote(moveStr)
        }
        
        _uiState.update { it.copy(showPromotionDialog = false, pendingPromotionMove = null) }
    }

    fun onPromotionDismissed() {
        _uiState.update { it.copy(showPromotionDialog = false, pendingPromotionMove = null) }
    }

    private fun updateBoardForViewingIndexInternal() {
        // Free mode / Local Bot Play: rebuild board from localPositionMoveHistory
        val state = _uiState.value
        if (state.isFreeMode || state.isLocalBotPlay || state.isPositionMode) {
            val localHistory = state.localPositionMoveHistory
            val limit = viewingMoveIndex.coerceIn(0, localHistory.size)
            
            val (board, turn, lastMoveCoords) = if (limit > 0 && limit <= localHistory.size) {
                val entry = localHistory[limit - 1]
                val boardAtLimit = ChessLogic.boardFromFen(entry.fen) ?: initialBoard()
                val nextTurn = if (limit % 2 == 0) "white" else "black"
                Triple(boardAtLimit, nextTurn, entry.from to entry.to)
            } else {
                Triple(initialBoard(), "white", null)
            }

            val savedEval = moveEvaluations[viewingMoveIndex]
            _uiState.update { it.copy(
                board = board,
                turn = turn,
                viewingMoveIndex = viewingMoveIndex,
                lastMove = lastMoveCoords,
                canGoBack = viewingMoveIndex > 0,
                canGoForward = viewingMoveIndex < localHistory.size,
                previousMoveSan = if (limit > 0) localHistory[limit-1].san else null,
                stockfishEval = savedEval,
                warningMessage = null
            ) }

            if (savedEval == null) {
                val turnColor = if (limit % 2 == 0) PieceColor.White else PieceColor.Black
                val fen = ChessLogic.boardToRepetitionState(board, turnColor, localHistory.map { it.from to it.to }.take(limit))
                requestEvaluation(fen, index = viewingMoveIndex)
            }
            return
        }

        val moves = if (isGuessMode) activePgnMoves() else _uiState.value.gameSnapshot?.pgnMoves?.map { PgnMove(it) }
        if (moves == null) return
        val sanMoves = moves.map { it.san }
        
        val board = ChessLogic.replayBoardAtMove(sanMoves, viewingMoveIndex)
        val turn = if (viewingMoveIndex % 2 == 0) "white" else "black"
        
        // Calculate last move for the viewing index
        val lastMoveCoords = if (viewingMoveIndex > 0) {
            val prevIdx = viewingMoveIndex - 1
            val prevBoard = ChessLogic.replayBoardAtMove(sanMoves, prevIdx)
            val san = sanMoves[prevIdx]
            val turnColor = if (prevIdx % 2 == 0) PieceColor.White else PieceColor.Black
            val history = ChessLogic.replayBoardWithHistory(sanMoves.take(prevIdx))
            ChessLogic.findMoveFromSan(prevBoard, san, turnColor, history)
        } else null

        val currentIdxLimit = if (isGuessMode) _uiState.value.currentMoveIndex else moves.size
        currentPgnMove = if (viewingMoveIndex > 0) moves[viewingMoveIndex - 1] else null

        // Restaurar evaluación guardada o resetearla si no existe
        val savedEval = moveEvaluations[viewingMoveIndex]

        _uiState.update { it.copy(
            board = board,
            turn = turn,
            viewingMoveIndex = viewingMoveIndex,
            lastMove = lastMoveCoords,
            canGoBack = viewingMoveIndex > 0,
            canGoForward = viewingMoveIndex < currentIdxLimit,
            previousMoveSan = if (viewingMoveIndex > 0) moves[viewingMoveIndex - 1].san else null,
            currentPgnComment = currentPgnMove?.comment,
            currentVariations = currentPgnMove?.variations ?: emptyList(),
            warningMessage = null,
            stockfishEval = savedEval
        ) }
        
        // Si no tenemos evaluación y estamos en Guess Mode, pedirla
        if (isGuessMode && savedEval == null) {
            val turnColor = if (viewingMoveIndex % 2 == 0) PieceColor.White else PieceColor.Black
            val history = ChessLogic.replayBoardWithHistory(sanMoves.take(viewingMoveIndex))
            val fen = ChessLogic.boardToRepetitionState(board, turnColor, history)
            requestEvaluation(fen, index = viewingMoveIndex)
        }
    }

    private fun updateHint(index: Int, board: Array<Array<Piece?>>) {
        val moves = activePgnMoves() ?: return
        val expectedMove = moves.getOrNull(index) ?: return
        val expectedMoveSan = expectedMove.san

        if (guessModeOption == "winning" || _uiState.value.isWinningGuessMode) {
            _uiState.update { it.copy(hint = null, expectedSource = null, expectedSourceHint = null) }
            return
        }
        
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

        val sanMoves = moves.take(index).map { it.san }
        val moveHistory = ChessLogic.replayBoardWithHistory(sanMoves)
        val turnColor = if (index % 2 == 0) PieceColor.White else PieceColor.Black
        
        val move = ChessLogic.findMoveFromSan(board, expectedMoveSan, turnColor, moveHistory)

        // Store the expected source square in state but DO NOT show the hint automatically.
        // The new UX requires the user to choose a piece first; only when they click a wrong
        // piece the hint is revealed. We put the expected source so the UI can enforce
        // selection rules.
        if (move != null) {
            val source = move.first
            val piece = board[source.first][source.second]
            if (piece != null) {
                val squareStr = ChessLogic.boardSquare(source.first, source.second)
                // Save expected source and the (computed) hint text but keep hint hidden until user asks
                val hintText = UiText.guessHint(language, piece.type, squareStr)
                _uiState.update { it.copy(hint = null, expectedSource = source, expectedSourceHint = hintText, guessHintShown = false, disabledGuessSquares = emptySet()) }
            }
        } else {
            // Fallback: if we can't find the move coordinates, keep expectedSource null but store SAN as fallback hint
            _uiState.update { it.copy(hint = null, expectedSource = null, expectedSourceHint = expectedMoveSan, guessHintShown = false, disabledGuessSquares = emptySet()) }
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
                    // (Only for time-based games; noTimeLimit games are closed manually by creator)
                    if (timeLeft == 0 && snapshot.status == "active" && snapshot.voteRound > 0
                        && !snapshot.noTimeLimit && !_uiState.value.isClosingRound && lastAutoCloseTriggeredRound != snapshot.voteRound) {
                        lastAutoCloseTriggeredRound = snapshot.voteRound
                        closeVoteRound(isAutoClose = true)
                    }

                    val oldSnapshot = _uiState.value.gameSnapshot
                    val roundChanged = oldSnapshot != null && oldSnapshot.voteRound != snapshot.voteRound

                    val isAtEndBeforeUpdate = oldSnapshot == null || viewingMoveIndex == oldSnapshot.pgnMoves.size
                    val newViewingIndex = if (isAtEndBeforeUpdate) snapshot.pgnMoves.size else viewingMoveIndex.coerceAtMost(snapshot.pgnMoves.size)
                    val moves = snapshot.pgnMoves

                    // Cálculo del último movimiento para el resaltado
                    val lastMoveCoords = if (newViewingIndex > 0) {
                        val prevIdx = newViewingIndex - 1
                        val prevBoard = ChessLogic.replayBoardAtMove(moves, prevIdx)
                        val san = moves[prevIdx]
                        val turnColor = if (prevIdx % 2 == 0) PieceColor.White else PieceColor.Black
                        val history = ChessLogic.replayBoardWithHistory(moves.take(prevIdx))
                        ChessLogic.findMoveFromSan(prevBoard, san, turnColor, history)
                    } else null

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
                        canGoForward = newViewingIndex < snapshot.pgnMoves.size,
                        lastMove = lastMoveCoords,
                        canTriggerBotManually = snapshot.status == "active" &&
                                snapshot.botTeam == snapshot.turn &&
                                snapshot.voteRound > 0 &&
                                !snapshot.currentRoundVotes.containsKey("bot"),
                        usersWhoHaventVoted = snapshot.players.filter { (uid, _) ->
                            val hasVoted = snapshot.currentRoundVotes.keys.any { it == uid || it.startsWith("${uid}_") }
                            !hasVoted && !snapshot.skippedPlayers.contains(uid)
                        }.keys.toList(),
                        skippedPlayers = snapshot.players.filter { (uid, _) ->
                            snapshot.skippedPlayers.contains(uid)
                        }.keys.toList()
                    ) }
                    
                    viewingMoveIndex = newViewingIndex

                    if (isAtEndBeforeUpdate) {
                        requestEvaluation(snapshot.fen)
                    }

                    // Bot Move logic
                    if (snapshot.status == "active" && 
                        snapshot.botTeam == snapshot.turn && 
                        snapshot.voteRound > 0) {
                        
                        val alreadyVoted = snapshot.currentRoundVotes.containsKey("bot")
                        if (!alreadyVoted) {
                            triggerBotMove(snapshot.fen, snapshot.voteRound, snapshot.botLevel ?: 1, timeLeft)
                        }
                    }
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
                    // Auto-close check runs EVERY second regardless of whether timeLeft changed.
                    // This ensures retries after transient failures (e.g. clock skew).
                    // Skip for noTimeLimit games — those are closed manually by the creator.
                    if (timeLeft == 0 && snapshot?.status == "active" && snapshot.voteRound > 0
                        && snapshot.noTimeLimit != true && !_uiState.value.isClosingRound) {
                        closeVoteRound(isAutoClose = true)
                    }

                    if (timeLeft != _uiState.value.timeLeftSec) {
                        _uiState.update { it.copy(timeLeftSec = timeLeft) }


                        // REINTENTO DE BOT: Si faltan menos de 45 segundos y el bot no ha votado aún, reintentamos
                        if (snapshot?.status == "active" && 
                            snapshot.botTeam == snapshot.turn && 
                            snapshot.createdBy == currentUserUid &&
                            timeLeft in 10..45 && 
                            timeLeft % 10 == 0) { // Intentar cada 10 segundos
                            
                            val alreadyVoted = snapshot.currentRoundVotes.containsKey("bot")
                            if (!alreadyVoted && !_uiState.value.isSubmittingVote) {
                                Log.d("ChessViewModel", ">>> BOT RETRY: Tiempo restante $timeLeft. Re-disparando...")
                                triggerBotMove(snapshot.fen, snapshot.voteRound, snapshot.botLevel ?: 1, timeLeft)
                            }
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
        if (isGuessMode && (_uiState.value.guessModeOption == "winning" || _uiState.value.isWinningGuessMode)) {
            return
        }

        val currentBoard = _uiState.value.board
        val turn = when {
            isGuessMode || isPositionMode || _uiState.value.isFreeMode -> _uiState.value.turn
            else -> _uiState.value.gameSnapshot?.turn
        }

        // Block interaction in position mode when it is the bot's turn or game is over
        if (isPositionMode) {
            if (_uiState.value.showPositionGameOverDialog) return
            if (_uiState.value.isWaitingBot) return
            if (_uiState.value.turn != _uiState.value.localPlayerColor) return
        }

        // In online mode: block interaction when viewing history (not at current position)
        if (!isGuessMode && !isPositionMode && !_uiState.value.isFreeMode && viewingMoveIndex < _uiState.value.currentMoveIndex) {
            return
        }

        if (selectedSquare == (row to col)) {
            selectedSquare = null
            validMoves = emptySet()
            return
        }

        val piece = currentBoard[row][col]

        // 1. Try to execute a move if a square is already selected
        if (selectedSquare != null) {
            val from = selectedSquare!!
            val to = row to col
            val movingPiece = currentBoard[from.first][from.second]
            val targetPiece = currentBoard[to.first][to.second]

            // Chess960 special handling: Clicking own rook as target for castling
            val isChess960CastlingClick = isPositionMode && positionIsChess960 &&
                    movingPiece?.type == PieceType.King &&
                    targetPiece?.type == PieceType.Rook &&
                    targetPiece.color == movingPiece.color

            if ((row to col) in validMoves || isChess960CastlingClick) {
                val isPromotion = movingPiece?.type == PieceType.Pawn && (to.first == 0 || to.first == 7)

                if (isPromotion) {
                    _uiState.update { it.copy(showPromotionDialog = true, pendingPromotionMove = from to to) }
                } else {
                    val moveStr = ChessLogic.encodeVoteMove(from, to)
                    // In Free Play and Position modes moves are local (handled by handleLocalMove).
                    // Also treat local bot-play as local. Only in online (non-free, non-position) games
                    // we submit votes to the backend.
                    if (_uiState.value.isLocalBotPlay || _uiState.value.isFreeMode || isPositionMode) {
                        handleLocalMove(moveStr)
                    } else if (isGuessMode) {
                        handleGuessMove(moveStr)
                    } else {
                        submitVote(moveStr)
                    }
                }
                selectedSquare = null
                validMoves = emptySet()
                return
            } else {
                // Attempted move is not in validMoves — provide a helpful error.
                val from = selectedSquare!!
                val moveHistoryRaw = when {
                    isPositionMode || _uiState.value.isFreeMode -> _uiState.value.localPositionMoveHistory.map { it.from to it.to }
                    isGuessMode -> ChessLogic.replayBoardWithHistory(
                        activePgnMoves()?.take(_uiState.value.currentMoveIndex)?.map { it.san } ?: emptyList()
                    )
                    else -> ChessLogic.replayBoardWithHistory(
                        _uiState.value.gameSnapshot?.pgnMoves ?: emptyList()
                    )
                }
                val pseudo = ChessLogic.pseudoLegalMovesForPiece(currentBoard, from.first, from.second, moveHistoryRaw, if (isPositionMode) positionCastlingRights else null)
                val reason = if ((row to col) in pseudo) UiText.moveIllegalWouldCheck(language) else UiText.moveIllegalUnreachable(language)
                _uiState.update { it.copy(voteErrorMessage = reason) }
                selectedSquare = null
                validMoves = emptySet()
                return
            }
        }

        // 2. Otherwise, if clicking a piece of the current turn's color, select it
        if (piece != null && piece.color.name.lowercase() == turn) {
            // Online mode: check if it's the user's team
            if (!isGuessMode && !isPositionMode) {
                val snapshot = _uiState.value.gameSnapshot
                val myTeam = snapshot?.playerTeams?.get(_currentUserUid)?.lowercase()
                if (myTeam != null && myTeam != turn) {
                    _uiState.update { it.copy(warningMessage = UiText.voteWaitTurn(language)) }
                    return
                }
            }

            // Guess Mode custom flow: user must first pick the piece that was actually moved
            if (isGuessMode) {
                val state = _uiState.value
                val clicked = row to col
                // If this square is explicitly disabled after previous wrong attempts, ignore clicks
                if (state.disabledGuessSquares.contains(clicked)) {
                    return
                }

                val expected = state.expectedSource
                // If we don't have the expected source computed, compute it now (updateHint will store it)
                if (expected == null) {
                    updateHint(state.viewingMoveIndex, currentBoard)
                }

                val expectedNow = _uiState.value.expectedSource
                if (expectedNow != null && clicked != expectedNow) {
                    // Wrong piece selected
                    if (!state.guessHintShown) {
                        // First wrong pick -> reveal hint
                        showHint()
                    } else {
                        // Already shown hint -> disable this wrong square and remind the user
                        val hintText = _uiState.value.expectedSourceHint ?: UiText.guessHint(language, piece.type, ChessLogic.boardSquare(clicked.first, clicked.second))
                        _uiState.update { it.copy(disabledGuessSquares = it.disabledGuessSquares + clicked, voteErrorMessage = hintText) }
                    }
                    // Do not select the wrong piece
                    selectedSquare = null
                    validMoves = emptySet()
                    return
                }
                // If clicked is the expected source, proceed to select it normally
            }

            selectedSquare = row to col
            val moveHistoryRaw = when {
                isPositionMode || _uiState.value.isFreeMode -> _uiState.value.localPositionMoveHistory.map { it.from to it.to }
                isGuessMode -> ChessLogic.replayBoardWithHistory(
                    activePgnMoves()?.take(_uiState.value.currentMoveIndex)?.map { it.san } ?: emptyList()
                )
                else -> ChessLogic.replayBoardWithHistory(
                    _uiState.value.gameSnapshot?.pgnMoves ?: emptyList()
                )
            }
            validMoves = ChessLogic.legalMovesForPiece(
                currentBoard, row, col, moveHistoryRaw,
                if (isPositionMode) positionCastlingRights else null
            ).toSet()
        } else {
            // 3. Clicked an empty square or enemy piece that wasn't a valid move: deselect
            selectedSquare = null
            validMoves = emptySet()
        }
    }

    private    fun handleGuessMove(move: String) {
        val moves = activePgnMoves() ?: return
        val currentIdx = _uiState.value.currentMoveIndex
        val nextPgnMove = moves.getOrNull(currentIdx) ?: return
        val expectedMoveSan = nextPgnMove.san
        
        val currentBoard = _uiState.value.board
        val sanMoves = moves.take(currentIdx).map { it.san }
        val moveHistory = ChessLogic.replayBoardWithHistory(sanMoves)
        val turnColor = if (currentIdx % 2 == 0) PieceColor.White else PieceColor.Black

        // ── Story edit mode: intercept move before normal guess logic ──────────
        if (isStoryMode && _uiState.value.isStoryEditMode) {
            val moveSan = ChessLogic.lanToSan(currentBoard, move, moveHistory)
            handleStoryEditMove(moveSan)
            // Clear selection but do NOT advance the story
            selectedSquare = null
            validMoves = emptySet()
            return
        }

        // Check variations first
        val variations = nextPgnMove.variations
        for (variation in variations) {
            val varFirstMove = variation.firstOrNull() ?: continue
            val varMoveCoords = ChessLogic.findMoveFromSan(currentBoard, varFirstMove.san, turnColor, moveHistory)
            val varMoveStr = if (varMoveCoords != null) {
                ChessLogic.boardSquare(varMoveCoords.first.first, varMoveCoords.first.second) +
                ChessLogic.boardSquare(varMoveCoords.second.first, varMoveCoords.second.second)
            } else ""
            
            if (move == varMoveStr) {
                _uiState.update { it.copy(variationToShow = variation) }
                return
            }
        }

        val expectedMove = ChessLogic.findMoveFromSan(currentBoard, expectedMoveSan, turnColor, moveHistory)
        
        val cr = if (isPositionMode) positionCastlingRights else null

        // Before handling the move, check for evaluation loss if we have a previous evaluation
        // Check if opening book move
        val historySan = moveHistory.map { ChessLogic.lanToSan(currentBoard, "${ChessLogic.boardSquare(it.first.first, it.first.second)}${ChessLogic.boardSquare(it.second.first, it.second.second)}", moveHistory, cr) }
        val openingName = OpeningDetector.detectOpening(historySan, language)
        val isOpening = openingName != null && historySan.size < 15
        
        val currentEval = _uiState.value.stockfishEval
        if (isOpening) {
            moveClassifications[currentIdx] = "book"
            _uiState.update { it.copy(moveClassifications = moveClassifications.toMap()) }
        } else if (currentEval != null) {
            viewModelScope.launch {
                val afterMoveBoard = ChessLogic.movePiece(currentBoard, expectedMove?.first ?: (0 to 0), expectedMove?.second ?: (0 to 0))
                val afterTurnColor = if (turnColor == PieceColor.White) PieceColor.Black else PieceColor.White
                val afterHistory = moveHistory + (expectedMove!!.first to expectedMove.second)
                val afterFen = ChessLogic.boardToRepetitionState(afterMoveBoard, afterTurnColor, afterHistory, cr)
                
                val afterEval = try {
                    stockfishEngine.getEvaluation(afterFen, 600)
                } catch (_: Exception) { null }

                if (afterEval != null) {
                    val classification = HeuristicAnalyzer.getMoveClassification(
                        userEval = afterEval,
                        bestEval = afterEval, // In guess mode, the game move IS the best move by definition
                        isWhiteTurn = turnColor == PieceColor.White
                    )
                    moveClassifications[currentIdx] = classification
                    _uiState.update { it.copy(moveClassifications = moveClassifications.toMap()) }
                }
            }
        }

        val expectedMoveStr = if (expectedMove != null) {
            ChessLogic.boardSquare(expectedMove.first.first, expectedMove.first.second) +
            ChessLogic.boardSquare(expectedMove.second.first, expectedMove.second.second)
        } else ""

        if (move == expectedMoveStr) {
            // Correct guess!
            val isFirstAttempt = !_uiState.value.hasAttemptedCurrentMove
            val nextIndex = currentIdx + 1
            viewingMoveIndex = nextIndex
            val nextBoard = ChessLogic.replayBoardAtMove(moves.map { it.san }, nextIndex)
            val nextTurn = if (nextIndex % 2 == 0) "white" else "black"
            
            val isFinished = nextIndex >= moves.size
            
            val newCorrectCount = _uiState.value.guessCorrectCount.let { if (isFirstAttempt) it + 1 else it }
            _uiState.update { state ->
                state.copy(
                    board = nextBoard,
                    currentMoveIndex = nextIndex,
                    viewingMoveIndex = nextIndex,
                    turn = nextTurn,
                    lastMove = expectedMove,
                    voteSuccessMessage = if (isFinished) null else UiText.guessCorrect(language, expectedMoveSan),
                    error = null,
                    canGoBack = nextIndex > 0,
                    canGoForward = false,
                    previousMoveSan = expectedMoveSan,
                    canShowSolution = false,
                    currentPgnComment = nextPgnMove.comment,
                    currentVariations = nextPgnMove.variations,
                    guessCorrectCount = if (isFirstAttempt) state.guessCorrectCount + 1 else state.guessCorrectCount,
                    hasAttemptedCurrentMove = false, // Reset for next move
                    showGuessFinishedDialog = isFinished,
                    guessGameResult = if (isFinished) {
                        if (nextIndex % 2 != 0) "1-0" else "0-1"
                    } else null,
                    guessFailedMoves = emptyList(), // Clear errors on correct move
                    // Reset guess-selection helpers for the next move
                    guessHintShown = false,
                    disabledGuessSquares = emptySet(),
                    expectedSource = null,
                    expectedSourceHint = null
                )
            }

            // Clear persisted errors for this position when the user guesses correctly
            gameId?.let { settingsRepository.clearGuessFailedMoves(it) }

            // Side effects OUTSIDE the update lambda (so they run exactly once)
            if (isFinished) {
                gameId?.let { settingsRepository.addPlayedGame(it) }
                clearSavedGuessGame()
                saveGuessResultToFirestore(newCorrectCount, calculateGuessTotalMoves(moves))
            } else {
                settingsRepository.saveSavedGuessGame(
                    gameId = gameId ?: "",
                    moveIndex = nextIndex,
                    correctCount = newCorrectCount,
                    wrongCount = _uiState.value.guessWrongCount,
                    guessModeOption = guessModeOption ?: "both"
                )
            }

            updateHint(nextIndex, nextBoard)
            checkAutoPlayNextMove(nextIndex)

            // If we are in story mode, advance the story description to the next move
            if (isStoryMode) {
                val nextDesc = localizedDescriptionForMove(nextIndex)
                _uiState.update { it.copy(storyDescription = nextDesc, lastStoryDescription = null) }
                // Also check if we should auto-play the next move if it's not the user's turn
                checkAutoPlayNextMove(nextIndex)
            }

        // Request eval for the new position in guess mode
        if (!isFinished) {
            val nextTurnColor = if (nextIndex % 2 == 0) PieceColor.White else PieceColor.Black
            val evalMoveHistory = ChessLogic.replayBoardWithHistory(moves.take(nextIndex).map { it.san })
            val evalFen = ChessLogic.boardToRepetitionState(nextBoard, nextTurnColor, evalMoveHistory)
            // _uiState.update { it.copy(stockfishEval = null) } // Eliminado para no limpiar inmediatamente
            
            // SI ya tenemos evaluación en moveEvaluations, no hace falta pedirla (o la usamos mientras llega)
            val existingEval = moveEvaluations[nextIndex]
            if (existingEval != null) {
                _uiState.update { it.copy(stockfishEval = existingEval) }
            } else {
                requestEvaluation(evalFen, index = nextIndex)
            }
        }
        } else {
            val isFirstAttempt = !_uiState.value.hasAttemptedCurrentMove
            val moveSan = ChessLogic.lanToSan(currentBoard, move, moveHistory)

            val turnColor = if (currentIdx % 2 == 0) PieceColor.White else PieceColor.Black
            val historyForEval = ChessLogic.replayBoardWithHistory(sanMoves)
            val afterWrongTurn = if (turnColor == PieceColor.White) PieceColor.Black else PieceColor.White

            // FEN after the wrong move (for the top-panel eval display)
            val fromSq = move.substring(0, 2)
            val toSq = move.substring(2, 4)
            val from = ChessLogic.squareToRowCol(fromSq)
            val to = ChessLogic.squareToRowCol(toSq)
            val wrongMoveFen = if (from != null && to != null) {
                val boardAfterWrongMove = ChessLogic.movePiece(currentBoard, from, to)
                ChessLogic.boardToRepetitionState(boardAfterWrongMove, afterWrongTurn, historyForEval)
            } else {
                ChessLogic.boardToRepetitionState(currentBoard, turnColor, historyForEval)
            }

            // FEN after the correct game move (to compare)
            val correctBoard = ChessLogic.replayBoardAtMove(moves.map { it.san }, currentIdx + 1)
            val correctMoveHistory = ChessLogic.replayBoardWithHistory(moves.take(currentIdx + 1).map { it.san })
            val correctMoveFen = ChessLogic.boardToRepetitionState(correctBoard, afterWrongTurn, correctMoveHistory)

            // Show wrong-move eval in the top panel
            requestEvaluation(wrongMoveFen)

            // Build fallback message for story mode if available
            val baseWrong = UiText.guessWrong(language, moveSan)
            if (isStoryMode) {
                val sm = storyMoves?.getOrNull(currentIdx)
                val specific = sm?.moves?.get(moveSan)
                val defaultMap = sm?.moves?.get("default")
                val fallback = when {
                    specific != null -> localizeMap(specific)
                    defaultMap != null -> localizeMap(defaultMap)
                    else -> if (language == AppLanguage.Spanish) "No es correcto, inténtalo de nuevo." else "That's not correct, try again."
                }
                _uiState.update { state ->
                    state.copy(
                        voteErrorMessage = if (fallback != null) (baseWrong + " (" + fallback + ")") else baseWrong,
                        error = null,
                        guessWrongCount = if (isFirstAttempt) state.guessWrongCount + 1 else state.guessWrongCount,
                        hasAttemptedCurrentMove = true
                    )
                }
            } else {
                _uiState.update { state ->
                    state.copy(
                        voteErrorMessage = baseWrong,
                        error = null,
                        guessWrongCount = if (isFirstAttempt) state.guessWrongCount + 1 else state.guessWrongCount,
                        hasAttemptedCurrentMove = true
                    )
                }
            }

            // Reset guess-selection helpers so the next move starts fresh (hint will be computed on updateHint)
            _uiState.update { it.copy(guessHintShown = false, disabledGuessSquares = emptySet(), expectedSource = null, expectedSourceHint = null) }

            // After the wrong-move eval finishes, also compute the correct-move eval and save the entry
            viewModelScope.launch {
                // Wait for requestEvaluation (600 ms search + overhead) to finish
                delay(800)

                // If the user has moved on (guessed correctly or navigated away), DON'T restore
                if (_uiState.value.currentMoveIndex != currentIdx || viewingMoveIndex != currentIdx) {
                    println("DEBUG: handleGuessMove restoration skipped - currentIdx=$currentIdx, state.current=${_uiState.value.currentMoveIndex}, viewing=$viewingMoveIndex")
                    return@launch
                }

                val wrongEval = _uiState.value.stockfishEval
                val evalText = formatEvalWhitePerspective(wrongEval)

                if (!isStoryMode && evalText.isNotEmpty() && _uiState.value.currentMoveIndex == currentIdx && viewingMoveIndex == currentIdx) {
                    _uiState.update { it.copy(voteErrorMessage = UiText.guessWrong(language, moveSan) + " ($evalText)") }
                }

                // If this failed attempt was already recorded previously, reuse the stored
                // evaluations instead of recomputing or overwriting them. This avoids
                // changing the current move, avoids duplicate entries and prevents
                // unnecessary Stockfish calls.
                val id = gameId
                val correctEvalText: String
                if (id != null) {
                    val existing = settingsRepository.getGuessFailedMoves(id)
                        .firstOrNull { it.moveIndex == currentIdx && it.actualSan == moveSan }

                    if (existing != null) {
                        // Reuse previously calculated values; do not save or overwrite.
                        correctEvalText = existing.correctEvalText
                        // Prefer the saved evalText for the wrong move if available
                        // (should normally match the local `evalText` but safer to reuse).
                        val savedWrongEval = existing.evalText
                        if (!isStoryMode && savedWrongEval.isNotEmpty()) {
                            // Restore the message to reflect the stored wrong-move eval
                            _uiState.update { it.copy(voteErrorMessage = UiText.guessWrong(language, moveSan) + " ($savedWrongEval)") }
                        }

                        // Update UI list from storage (no modifications performed)
                        if (_uiState.value.currentMoveIndex == currentIdx) {
                            val updatedFailed = settingsRepository.getGuessFailedMoves(id)
                            _uiState.update { it.copy(guessFailedMoves = updatedFailed) }
                        }
                    } else {
                        // Compute eval for the correct game move only the first time for this position
                        correctEvalText = if (correctEvalCache.containsKey(currentIdx)) {
                            correctEvalCache[currentIdx]!!
                        } else {
                            val rawCorrectEval = try {
                                stockfishEngine.getEvaluation(correctMoveFen, 600)
                            } catch (_: Exception) { null }

                            val isBlackToMove = correctMoveFen.split(" ").getOrNull(1) == "b"
                            val correctEvalNorm = if (isBlackToMove && rawCorrectEval != null) {
                                StockfishEngine.StockfishEval(
                                    centipawns = rawCorrectEval.centipawns?.let { -it },
                                    mateIn = rawCorrectEval.mateIn?.let { -it }
                                )
                            } else rawCorrectEval
                            val text = formatEvalWhitePerspective(correctEvalNorm)
                            correctEvalCache[currentIdx] = text
                            text
                        }

                        // Save every failed move for the current position (only if not present)
                        val entry = GuessFailedMoveEntry(
                            moveIndex = currentIdx,
                            actualSan = moveSan,
                            expectedSan = expectedMoveSan,
                            evalText = evalText,
                            correctEvalText = correctEvalText
                        )
                        settingsRepository.saveGuessFailedMove(id, entry)
                        val updatedFailed = settingsRepository.getGuessFailedMoves(id)
                        if (_uiState.value.currentMoveIndex == currentIdx) {
                            _uiState.update { it.copy(guessFailedMoves = updatedFailed) }
                        }
                    }
                } else {
                    // No game id: compute correct eval locally but do not persist
                    correctEvalText = if (correctEvalCache.containsKey(currentIdx)) {
                        correctEvalCache[currentIdx]!!
                    } else {
                        val rawCorrectEval = try {
                            stockfishEngine.getEvaluation(correctMoveFen, 600)
                        } catch (_: Exception) { null }

                        val isBlackToMove = correctMoveFen.split(" ").getOrNull(1) == "b"
                        val correctEvalNorm = if (isBlackToMove && rawCorrectEval != null) {
                            StockfishEngine.StockfishEval(
                                centipawns = rawCorrectEval.centipawns?.let { -it },
                                mateIn = rawCorrectEval.mateIn?.let { -it }
                            )
                        } else rawCorrectEval
                        val text = formatEvalWhitePerspective(correctEvalNorm)
                        correctEvalCache[currentIdx] = text
                        text
                    }
                }

                // RESTORE the original position evaluation for this index,
                // since the wrong-move eval was just for the temporary error message
                if (_uiState.value.currentMoveIndex == currentIdx && viewingMoveIndex == currentIdx) {
                    val originalEval = moveEvaluations[currentIdx]
                    _uiState.update { it.copy(stockfishEval = originalEval) }
                }
            }
        }
    }

    private fun localizeMap(map: Map<String, String>?, fallback: String? = null): String? {
        if (map == null || map.isEmpty()) return fallback
        val lang = storyLang ?: language
        val raw = map[lang.code] ?: map[AppLanguage.Spanish.code] ?: map[AppLanguage.English.code] ?: map.values.firstOrNull() ?: fallback
        return raw?.let { applyStoryProtagonists(it) }
    }

    /** Format a Stockfish eval (already normalised to white's perspective) as ♔/♚/= string. */
    private fun formatEvalWhitePerspective(eval: StockfishEngine.StockfishEval?): String = when {
        eval == null -> ""
        eval.mateIn != null -> if (eval.mateIn >= 0) "♔ M${eval.mateIn}" else "♚ M${-eval.mateIn}"
        eval.centipawns != null -> {
            val cp = eval.centipawns
            val abs = "%.2f".format(kotlin.math.abs(cp / 100.0))
            when {
                cp > 30  -> "♔ $abs"
                cp < -30 -> "♚ $abs"
                else     -> "= $abs"
            }
        }
        else -> ""
    }

    fun closeVariationPopup() {
        _uiState.update { it.copy(variationToShow = null) }
    }

    fun dismissGuessFinishedDialog() {
        _uiState.update { it.copy(showGuessFinishedDialog = false) }
    }

    fun showGuessFinishedDialog() {
        _uiState.update { it.copy(showGuessFinishedDialog = true) }
    }

    private fun checkAutoPlayNextMove(index: Int) {
        val moves = activePgnMoves() ?: return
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
                val nextPgnMove = moves.getOrNull(index) ?: return@launch
                val expectedMoveSan = nextPgnMove.san
                val turnColor = if (index % 2 == 0) PieceColor.White else PieceColor.Black
                val sanMoves = moves.take(index).map { it.san }
                val moveHistory = ChessLogic.replayBoardWithHistory(sanMoves)
                val lastMoveCoords = ChessLogic.findMoveFromSan(currentBoard, expectedMoveSan, turnColor, moveHistory)

                val nextBoard = ChessLogic.replayBoardAtMove(sanMoves + expectedMoveSan, nextIndex)
                val nextTurn = if (nextIndex % 2 == 0) "white" else "black"

                val isFinished = nextIndex >= moves.size

                _uiState.update { state ->
                    state.copy(
                        board = nextBoard,
                        currentMoveIndex = nextIndex,
                        viewingMoveIndex = nextIndex,
                        turn = nextTurn,
                        lastMove = lastMoveCoords,
                        canGoBack = nextIndex > 0,
                        canGoForward = false,
                        previousMoveSan = expectedMoveSan,
                        canShowSolution = false,
                        currentPgnComment = nextPgnMove.comment,
                        currentVariations = nextPgnMove.variations,
                        showGuessFinishedDialog = isFinished,
                        guessGameResult = if (isFinished) {
                            if (nextIndex % 2 != 0) "1-0" else "0-1"
                        } else null,
                        storyDescription = if (isStoryMode) localizedDescriptionForMove(nextIndex) else state.storyDescription
                    )
                }

                // Side effects OUTSIDE the update lambda (so they run exactly once)
                val correctCount = _uiState.value.guessCorrectCount
                if (isFinished) {
                    gameId?.let { settingsRepository.addPlayedGame(it) }
                    clearSavedGuessGame()
                    saveGuessResultToFirestore(correctCount, calculateGuessTotalMoves(moves))
                } else {
                    settingsRepository.saveSavedGuessGame(
                        gameId = gameId ?: "",
                        moveIndex = nextIndex,
                        correctCount = correctCount,
                        wrongCount = _uiState.value.guessWrongCount,
                        guessModeOption = guessModeOption ?: "both"
                    )
                }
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

    fun setActingAsStudent(uid: String?) {
        _uiState.update { it.copy(actingAsStudentUid = uid) }
    }

    fun cancelActingAsStudent() {
        _uiState.update { it.copy(actingAsStudentUid = null) }
    }

    fun submitVote(move: String) {
        val id = gameId ?: return
        val uid = currentUserUid ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingVote = true) }
            // Capture board state and history before submitting
            val boardSnapshot = _uiState.value.board
            val snapshot = _uiState.value.gameSnapshot
            val pgnHistory = snapshot?.pgnMoves ?: emptyList()
            val moveHistory = ChessLogic.replayBoardWithHistory(pgnHistory)
            
            // Check if we are in selection mode (the move might already be SAN)
            val isSelectionState = snapshot?.status == "selection"
            val moveSan = if (isSelectionState) move else ChessLogic.lanToSan(boardSnapshot, move, moveHistory)

            // Block duplicate votes in the same round
            val alreadyVotedThisMove = snapshot?.currentRoundVotes?.filterKeys { it == uid || it.startsWith("${uid}_") }
                ?.values?.contains(moveSan) ?: false
            
            if (alreadyVotedThisMove) {
                _uiState.update { it.copy(
                    isSubmittingVote = false,
                    warningMessage = UiText.voteAlreadyVotedMove(language)
                ) }
                return@launch
            }

            // Check if the current user is a teacher of any of the players in this game
            // For simplicity, allow teacher to vote for the team they belong to or their student's team
            // Here we assume the backend handles the permission if we pass the voterUid
            
            val voterUid = _uiState.value.actingAsStudentUid ?: uid
            chessRepository.submitVote(id, move, voterUid)
                .onSuccess { response ->
                    _uiState.update { state ->
                        val snapshot = state.gameSnapshot
                        // Si es el turno del bot, el voto se mapea a "bot" en el diálogo
                        val isBotVote = snapshot?.botTeam != null && snapshot.botTeam == snapshot.turn
                        val voteKey = if (isBotVote) "bot" else uid
                        val updatedSnapshot = snapshot?.copy(
                            myVote = move,
                            currentRoundVotes = snapshot.currentRoundVotes + (voteKey to moveSan)
                        )

                        val successMessage = if (response.voteIndex != null && response.maxVotes != null && response.maxVotes > 1) {
                            UiText.voteSubmittedMulti(language, response.voteIndex, response.maxVotes, moveSan)
                        } else {
                            UiText.voteSubmitted(language, moveSan)
                        }

                        state.copy(
                            isSubmittingVote = false,
                            gameSnapshot = updatedSnapshot ?: state.gameSnapshot,
                            voteSuccessMessage = successMessage
                        )
                    }
                }
                .onFailure { error ->
                    val errorMessage = org.sergiomc.chess.ui.ChessErrorMapper.getErrorMessage(error.message, language)
                    _uiState.update { it.copy(isSubmittingVote = false, voteErrorMessage = errorMessage) }
                }
        }
    }

    fun showHint() {
        // Reveal the precomputed hint for the expected source square in Guess Mode.
        val state = _uiState.value
        val hintText = state.expectedSourceHint
        if (hintText != null) {
            _uiState.update { it.copy(hint = hintText, guessHintShown = true) }
        } else {
            // Fallback: compute hint from current position
            val index = state.viewingMoveIndex
            val board = state.board
            updateHint(index, board)
            // updateHint sets expectedSourceHint; reveal it now
            val revealed = _uiState.value.expectedSourceHint
            if (revealed != null) {
                _uiState.update { it.copy(hint = revealed, guessHintShown = true) }
            }
        }
    }

    fun undoMove() {
        // Implementation for local/offline games
    }

    fun resetGame() {
        // Implementation for local/offline games
    }

    fun playVariation(variation: List<PgnMove>) {
        // Logic to switch to a variation
    }

    fun previousMove() {
        if (viewingMoveIndex > 0) {
            viewingMoveIndex--
            updateBoardForViewingIndexInternal()
            if (isGuessMode) {
                updateHint(viewingMoveIndex, _uiState.value.board)
            }
        }
    }

    fun nextMove() {
        val limit = when {
            isGuessMode -> _uiState.value.currentMoveIndex
            _uiState.value.isFreeMode -> _uiState.value.localPositionMoveHistory.size
                else -> (_uiState.value.pgnMoves?.size ?: 0)
        }
        if (viewingMoveIndex < limit) {
            viewingMoveIndex++
            updateBoardForViewingIndexInternal()
            if (isGuessMode) {
                updateHint(viewingMoveIndex, _uiState.value.board)
            }
        }
    }

    fun onMove(from: Pair<Int, Int>, to: Pair<Int, Int>) {
        onSquareClick(from.first, from.second)
        onSquareClick(to.first, to.second)
    }

    fun closeVoteRound(force: Boolean = false, isAutoClose: Boolean = false) {
        val id = gameId ?: return

        // Client-side validation: when starting the game (voteRound == 0),
        // check that both teams have at least one player before calling the backend.
        if (!isAutoClose) {
            val snapshot = _uiState.value.gameSnapshot
            if (snapshot?.voteRound == 0) {
                val teams = snapshot.playerTeams
                val hasWhite = teams.values.any { it.equals("white", ignoreCase = true) }
                val hasBlack = teams.values.any { it.equals("black", ignoreCase = true) }
                if (!hasWhite || !hasBlack) {
                    _uiState.update { it.copy(warningMessage = UiText.startGameNeedTeams(language)) }
                    return
                }
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isClosingRound = true) }
            chessRepository.closeVoteRound(id, force)
                .onSuccess {
                    _uiState.update { it.copy(isClosingRound = false) }
                }
                .onFailure { error ->
                    val errorMessage = org.sergiomc.chess.ui.ChessErrorMapper.getErrorMessage(error.message, language)
                    val isNoTeamsError = error.message?.contains("ERR_NEED_PLAYERS_IN_BOTH_TEAMS") == true
                    _uiState.update { it.copy(
                        isClosingRound = false,
                        warningMessage = if (!isAutoClose && isNoTeamsError) UiText.startGameNeedTeams(language) else null,
                        voteErrorMessage = if (isAutoClose || isNoTeamsError) null else errorMessage
                    ) }
                }
        }
    }

    fun revealSolution() {
        val moves = activePgnMoves() ?: return
        val currentIdx = _uiState.value.currentMoveIndex
        val expectedMove = moves.getOrNull(currentIdx) ?: return
        val expectedMoveSan = expectedMove.san
        
        _uiState.update { it.copy(
            error = UiText.guessModeFailedInfo(language, expectedMoveSan),
            canShowSolution = false
        ) }
    }

    fun startLocalBotPlay(level: Int, playerColor: String) {
        val currentState = _uiState.value

        if (!isGuessMode && !isPositionMode && currentState.gameSnapshot != null) {
            // Online finished game: start playing from the current viewing position in history
            val startIndex = currentState.viewingMoveIndex
            savedGuessProgressIndex = startIndex
            savedOnlineCurrentMoveIndex = currentState.currentMoveIndex
            viewingMoveIndex = startIndex

            val sanMoves = currentState.gameSnapshot.pgnMoves
            val historyCoords = ChessLogic.replayBoardWithHistory(sanMoves.take(startIndex))
            
            // Reconstruct full history with FENs
            var tempBoard = initialBoard()
            val history = historyCoords.mapIndexed { idx, (from, to) ->
                val moveSan = sanMoves[idx]
                val turnStr = if (idx % 2 == 0) "white" else "black"
                tempBoard = ChessLogic.movePiece(tempBoard, from, to)
                val fen = ChessLogic.boardToFen(tempBoard, if (turnStr == "white") "black" else "white")
                LocalMoveHistoryEntry(from, to, fen, moveSan)
            }

            val board = if (history.isNotEmpty()) ChessLogic.boardFromFen(history.last().fen) ?: initialBoard() else initialBoard()
            val turn = if (startIndex % 2 == 0) "white" else "black"

            Log.d("ChessViewModel", "startLocalBotPlay (online history): startIndex=$startIndex, level=$level, playerColor=$playerColor")
            _uiState.update { it.copy(
                isLocalBotPlay = true,
                isOnlineHistoryBotPlay = true,
                localBotLevel = level,
                localPlayerColor = playerColor,
                board = board,
                turn = turn,
                currentMoveIndex = startIndex,
                viewingMoveIndex = startIndex,
                localPositionMoveHistory = history,
                lastMove = null,
                previousMoveSan = null
            ) }
        } else {
            // Guess mode / other: start local bot play from the current position.
            // If we start from Guess Mode, convert to a temporary Free Play (sandbox)
            // so the user plays against Stockfish from the current board without being
            // constrained by Guess Mode navigation rules.
            savedGuessProgressIndex = currentState.currentMoveIndex
            viewingMoveIndex = currentState.currentMoveIndex

            // Remember origin so we can restore on stop
            startedBotFromGuessMode = isGuessMode
            // At runtime, we are switching out of Guess Mode into a Free Play sandbox
            isGuessMode = false

            Log.d("ChessViewModel", "startLocalBotPlay: level=$level, playerColor=$playerColor, currentTurn=${currentState.turn}, startedFromGuess=$startedBotFromGuessMode")
            _uiState.update { it.copy(
                isLocalBotPlay = true,
                localBotLevel = level,
                localPlayerColor = playerColor,
                viewingMoveIndex = viewingMoveIndex,
                // Switch UI to Free Mode so input and local history behave as sandbox
                isFreeMode = true,
                // Keep board as-is but clear local history for sandbox play
                localPositionMoveHistory = emptyList(),
                // Also set isGuessMode flag off in UI so Guess Mode specific UI is hidden
                isGuessMode = false
            ) }
        }

        checkLocalBotMove()
    }

    fun stopLocalBotPlay() {
        val wasOnlineHistory = _uiState.value.isOnlineHistoryBotPlay
        val restoreCurrentMoveIndex = if (wasOnlineHistory) savedOnlineCurrentMoveIndex else savedGuessProgressIndex
        viewingMoveIndex = savedGuessProgressIndex
        if (startedBotFromGuessMode) {
            // We started the bot from Guess Mode and switched to Free Mode for sandbox play.
            // Restore Guess Mode UI flags and progress.
            startedBotFromGuessMode = false
            // Restore internal runtime guess-mode flag
            isGuessMode = true
            _uiState.update { it.copy(
                isLocalBotPlay = false,
                isOnlineHistoryBotPlay = false,
                currentMoveIndex = restoreCurrentMoveIndex,
                viewingMoveIndex = viewingMoveIndex,
                localPositionMoveHistory = if (wasOnlineHistory) emptyList() else it.localPositionMoveHistory,
                isFreeMode = false,
                isGuessMode = true
            ) }
        } else {
            _uiState.update { it.copy(
                isLocalBotPlay = false,
                isOnlineHistoryBotPlay = false,
                currentMoveIndex = restoreCurrentMoveIndex,
                viewingMoveIndex = viewingMoveIndex,
                localPositionMoveHistory = if (wasOnlineHistory) emptyList() else it.localPositionMoveHistory
            ) }
        }
        updateBoardForViewingIndexInternal()
    }

    private fun checkLocalBotMove() {
        val state = _uiState.value
        Log.d("ChessViewModel", "checkLocalBotMove: isLocalBotPlay=${state.isLocalBotPlay}, turn=${state.turn}, playerColor=${state.localPlayerColor}")
        if (!state.isLocalBotPlay) return
        if ((isPositionMode || state.isOnlineHistoryBotPlay || state.isFreeMode) && state.showPositionGameOverDialog) return

        if (state.turn != state.localPlayerColor) {
            triggerLocalBotMove()
        }
    }

    private fun triggerLocalBotMove() {
        evalJob?.cancel()  // cancel any pending evaluation before bot thinks
        evalJob = null
        val state = _uiState.value
        val historyCoords = when {
            isPositionMode || state.isFreeMode -> state.localPositionMoveHistory.map { it.from to it.to }
            isGuessMode -> ChessLogic.replayBoardWithHistory(
                activePgnMoves()?.take(state.currentMoveIndex)?.map { it.san } ?: emptyList()
            )
            state.isOnlineHistoryBotPlay -> state.localPositionMoveHistory.map { it.from to it.to }
            else -> emptyList()
        }
        val fen = ChessLogic.boardToRepetitionState(
            state.board,
            if (state.turn == "white") PieceColor.White else PieceColor.Black,
            historyCoords,
            if (isPositionMode) positionCastlingRights else null
        )

        Log.d("ChessViewModel", "triggerLocalBotMove: FEN=$fen")
        viewModelScope.launch {
            _uiState.update { it.copy(isWaitingBot = true) }
            val bestMove = try {
                stockfishEngine.getBestMove(fen, state.localBotLevel, 2000, isChess960 = isPositionMode && (positionCastlingRights?.isChess960 ?: false))
            } catch (e: Exception) {
                Log.e("ChessViewModel", "Error triggering local bot move", e)
                null
            }
            
            // Validate that the move looks like a legal UCI move (e.g. "e2e4", "g1f3", "e7e8q")
            val isValidMove = bestMove != null
                    && bestMove != "(none)"
                    && bestMove != "0000"
                    && bestMove.length >= 4
            if (isValidMove) {
                handleLocalMove(bestMove!!)
            } else if (bestMove != null) {
                Log.w("ChessViewModel", "Bot returned invalid/no move: $bestMove")
            }
            _uiState.update { it.copy(isWaitingBot = false) }
        }
    }

    private fun handleLocalMove(moveLan: String) {
        val cr = if (isPositionMode) positionCastlingRights else null

        // Chess960: Stockfish returns "king to rook's square" notation (e.g. "e1h1").
        // Convert to our internal "king to destination col" convention (e.g. "e1g1").
        val normalizedLan = if (cr != null && moveLan.length >= 4) {
            val fromSqRaw = moveLan.substring(0, 2)
            val toSqRaw = moveLan.substring(2, 4)
            val fromRaw = ChessLogic.squareToRowCol(fromSqRaw)
            val toRaw = ChessLogic.squareToRowCol(toSqRaw)
            val board = _uiState.value.board
            if (fromRaw != null && toRaw != null) {
                val p = board[fromRaw.first][fromRaw.second]
                val tgt = board[toRaw.first][toRaw.second]
                // Detect "king captures own rook" = Chess960 castling in UCI notation
                if (p?.type == PieceType.King && tgt?.type == PieceType.Rook && tgt.color == p.color) {
                    val kingInitCol = cr.kingCol(p.color)
                    val isKingside = toRaw.second > kingInitCol
                    val destCol = if (isKingside) 6 else 2
                    val destSquare = ChessLogic.boardSquare(fromRaw.first, destCol)
                    fromSqRaw + destSquare + moveLan.drop(4)
                } else moveLan
            } else moveLan
        } else moveLan

        val fromSq = normalizedLan.substring(0, 2)
        val toSq = normalizedLan.substring(2, 4)
        val from = ChessLogic.squareToRowCol(fromSq) ?: return
        val to = ChessLogic.squareToRowCol(toSq) ?: return
        val promotionChar = if (normalizedLan.length >= 5) normalizedLan[4] else null
        val promotionType = when(promotionChar) {
            'q' -> PieceType.Queen
            'r' -> PieceType.Rook
            'b' -> PieceType.Bishop
            'n' -> PieceType.Knight
            else -> PieceType.Queen
        }

        val currentBoard = _uiState.value.board
        val isOnlineHistoryPlay = _uiState.value.isOnlineHistoryBotPlay
        val moveHistoryRaw = when {
            isPositionMode -> _uiState.value.localPositionMoveHistory.map { it.from to it.to }
                isGuessMode -> ChessLogic.replayBoardWithHistory(
                    activePgnMoves()?.take(_uiState.value.currentMoveIndex)?.map { it.san } ?: emptyList()
                )
            isOnlineHistoryPlay -> _uiState.value.localPositionMoveHistory.map { it.from to it.to }
            else -> ChessLogic.replayBoardWithHistory(
                _uiState.value.gameSnapshot?.pgnMoves ?: emptyList()
            )
        }
        val moveSan = ChessLogic.lanToSan(currentBoard, normalizedLan, moveHistoryRaw, cr)
        val nextBoard = ChessLogic.movePiece(currentBoard, from, to, promotionType, cr)
        val nextTurn = if (_uiState.value.turn == "white") "black" else "white"
        val nextIndex = _uiState.value.currentMoveIndex + 1

        // Detect game-over for position mode and online history bot play
        val nextTurnColor = if (nextTurn == "white") PieceColor.White else PieceColor.Black
        val canDetectGameOver = isPositionMode || isOnlineHistoryPlay || _uiState.value.isFreeMode
        // Pass full history including this move so en-passant moves are generated correctly
        val updatedMoveHistoryRaw = if (canDetectGameOver) moveHistoryRaw + (from to to) else moveHistoryRaw

        // EVALUATION LOSS CLASSIFICATION
        val historySan = updatedMoveHistoryRaw.let { history ->
            var tempBoard = initialBoard()
            history.mapIndexed { idx, mv ->
                val turnCol = if (idx % 2 == 0) PieceColor.White else PieceColor.Black
                val san = ChessLogic.lanToSan(tempBoard, "${ChessLogic.boardSquare(mv.first.first, mv.first.second)}${ChessLogic.boardSquare(mv.second.first, mv.second.second)}", history.take(idx), cr)
                tempBoard = ChessLogic.movePiece(tempBoard, mv.first, mv.second, PieceType.Queen, cr)
                san
            }
        }
        val openingName = OpeningDetector.detectOpening(historySan, language)
        val isOpening = openingName != null && historySan.size < 15

        if (isOpening) {
            moveClassifications[nextIndex - 1] = "book"
            _uiState.update { it.copy(moveClassifications = moveClassifications.toMap()) }
        } else {
            val currentEval = _uiState.value.stockfishEval ?: moveEvaluations[_uiState.value.viewingMoveIndex]
            if (currentEval != null) {
                viewModelScope.launch {
                    val bestMoveEval = currentEval
                    val afterTurnColor = if (_uiState.value.turn == "white") PieceColor.Black else PieceColor.White
                    val afterFen = ChessLogic.boardToRepetitionState(nextBoard, afterTurnColor, updatedMoveHistoryRaw, cr)
                    
                    // Use a longer search for classification to increase accuracy (2 seconds)
                    val userMoveEvalRaw = try {
                        stockfishEngine.getEvaluation(afterFen, 2000)
                    } catch (_: Exception) { null }

                    val userMoveEval = if (afterTurnColor == PieceColor.Black && userMoveEvalRaw != null) {
                        StockfishEngine.StockfishEval(
                            centipawns = userMoveEvalRaw.centipawns?.let { -it },
                            mateIn = userMoveEvalRaw.mateIn?.let { -it }
                        )
                    } else userMoveEvalRaw

                    if (userMoveEval != null) {
                        val classification = HeuristicAnalyzer.getMoveClassification(
                            userEval = userMoveEval,
                            bestEval = bestMoveEval,
                            isWhiteTurn = _uiState.value.turn == "white"
                        )
                        Log.d("ChessViewModel", "Classification: $classification (Best: $bestMoveEval, User: $userMoveEval)")
                        moveClassifications[nextIndex - 1] = classification
                        _uiState.update { it.copy(moveClassifications = moveClassifications.toMap()) }
                    }
                }
            }
        }

        viewingMoveIndex = nextIndex
        val isCheckmate = canDetectGameOver && ChessLogic.isCheckmate(nextBoard, nextTurnColor, updatedMoveHistoryRaw, cr)
        val isStalemate = canDetectGameOver && ChessLogic.isStalemate(nextBoard, nextTurnColor, updatedMoveHistoryRaw, cr)
        val isInsufficient = canDetectGameOver && ChessLogic.isInsufficientMaterial(nextBoard)
        val isPositionGameOver = isCheckmate || isStalemate || isInsufficient
        val positionResult = when {
            isCheckmate -> if (nextTurn == _uiState.value.localPlayerColor) "loss" else "win"
            isStalemate || isInsufficient -> "draw"
            else -> null
        }
        val movesCount = _uiState.value.localPositionMoveHistory.size + 1 // include current move

        // Handle local history for position mode and free mode. If user is viewing a past position
        // and makes a different move, trim the future and append the new move (branching history).
        val newLocalHistory = if (canDetectGameOver) {
            val base = if (_uiState.value.viewingMoveIndex < _uiState.value.currentMoveIndex) {
                _uiState.value.localPositionMoveHistory.take(_uiState.value.viewingMoveIndex)
            } else _uiState.value.localPositionMoveHistory
            
            val nextTurnStr = if (nextTurn == "white") "white" else "black"
            val fen = ChessLogic.boardToFen(nextBoard, nextTurnStr)
            base + LocalMoveHistoryEntry(from, to, fen, moveSan)
        } else _uiState.value.localPositionMoveHistory

        val newCurrentIndex = if (canDetectGameOver) newLocalHistory.size else nextIndex

        _uiState.update { it.copy(
            board = nextBoard,
            turn = nextTurn,
            currentMoveIndex = newCurrentIndex,
            viewingMoveIndex = viewingMoveIndex,
            lastMove = from to to,
            previousMoveSan = moveSan,
            canGoBack = true,
            canGoForward = false,
            showPositionGameOverDialog = isPositionGameOver,
            positionGameResult = positionResult
        ) }

        if (isPositionGameOver) {
            val uid = _currentUserUid
            val pid = positionId
            // Only save Firestore result for named position mode
            if (uid != null && !pid.isNullOrBlank() && positionResult != null) {
                viewModelScope.launch {
                    userRepository.savePositionResult(
                        uid,
                        PositionResult(
                            positionId = pid,
                            result     = positionResult,
                            moves      = movesCount,
                            botLevel   = positionBotLevel
                        )
                    )
                }
            }
            return   // stop bot/eval on game over
        }

        val isBotTurnNext = (isPositionMode || _uiState.value.isOnlineHistoryBotPlay) && nextTurn != _uiState.value.localPlayerColor
        if (!isBotTurnNext) {
            val evalHistory = when {
                isPositionMode || _uiState.value.isFreeMode -> _uiState.value.localPositionMoveHistory.map { it.from to it.to }
                    isGuessMode -> ChessLogic.replayBoardWithHistory(activePgnMoves()?.take(nextIndex)?.map { it.san } ?: emptyList())
                _uiState.value.isOnlineHistoryBotPlay -> _uiState.value.localPositionMoveHistory.map { it.from to it.to }
                else -> ChessLogic.replayBoardWithHistory(_uiState.value.gameSnapshot?.pgnMoves ?: emptyList())
            }
            val evalFen = ChessLogic.boardToRepetitionState(
                nextBoard, nextTurnColor, evalHistory,
                if (isPositionMode) positionCastlingRights else null
            )
            requestEvaluation(evalFen)
        }

        checkLocalBotMove()
    }

    fun requestEvaluation(fen: String, index: Int? = null, runHeuristic: Boolean = false) {
        println("DEBUG: requestEvaluation called for index $index, fen=$fen")
        evalJob?.cancel()
        evalJob = viewModelScope.launch {
            // Indicate we're waiting for an evaluation so the UI can show an immediate spinner/text
            _uiState.update { it.copy(isWaitingEval = true) }
            val rawEval = try {
                println("DEBUG: calling stockfishEngine.getEvaluation for fen=$fen")
                val result = stockfishEngine.getEvaluation(fen, 1000)
                println("DEBUG: stockfishEngine.getEvaluation returned $result")
                result
            } catch (e: kotlinx.coroutines.CancellationException) {
                println("DEBUG: requestEvaluation cancelled")
                // Cancelled – clear waiting flag and exit
                _uiState.update { it.copy(isWaitingEval = false) }
                return@launch
            } catch (e: Exception) { 
                println("DEBUG: requestEvaluation failed: ${e.message}")
                null 
            }

            // Stockfish devuelve score desde la perspectiva del lado que mueve.
            // Normalizamos siempre a perspectiva de blancas: si mueven negras, negamos.
            val isBlackToMove = fen.split(" ").getOrNull(1) == "b"
            val eval = if (isBlackToMove && rawEval != null) {
                StockfishEngine.StockfishEval(
                    centipawns = rawEval.centipawns?.let { -it },
                    mateIn = rawEval.mateIn?.let { -it }
                )
            } else rawEval

            // Guardar en caché si se proporcionó un índice
            if (index != null) {
                moveEvaluations[index] = eval
            }

            // Update state with result and clear waiting flag
            _uiState.update { it.copy(stockfishEval = eval, isWaitingEval = false) }

            // Optionally trigger a lightweight heuristic analysis after evaluation
            if (runHeuristic) {
                requestHeuristicAnalysis()
            }
        }
    }

    /**
     * Heuristic analysis: produce a short, verifiable textual explanation of who is better and why.
     * This is intentionally lightweight and deterministic (no LLM) so it can run on-device.
     */
    fun requestHeuristicAnalysis() {
        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzingHeuristic = true, heuristicAnalysis = null) }

            // Capture snapshot of board and eval
            val state = _uiState.value
            val board = state.board
            val eval = state.stockfishEval

            // Compute analysis using the centralized HeuristicAnalyzer on background
            val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                HeuristicAnalyzer.analyze(board, eval)
            }
            val text = HeuristicAnalyzer.toHumanReadable(result, language)

            _uiState.update { it.copy(isAnalyzingHeuristic = false, heuristicAnalysis = text, heuristicResult = result) }
        }
    }

    fun dismissHeuristicAnalysis() {
        _uiState.update { it.copy(heuristicAnalysis = null, heuristicResult = null, isAnalyzingHeuristic = false) }
    }

    /** Clear the vote/story error message (so re-triggering works when same message appears again). */
    fun dismissVoteError() {
        _uiState.update { it.copy(voteErrorMessage = null) }
    }

    /** Dismiss the currently shown story description modal (keeps story mode active). */
    fun dismissStoryDescription() {
        _uiState.update { it.copy(lastStoryDescription = it.storyDescription, storyDescription = null) }
    }

    /** Re-show the last dismissed story description. */
    fun showLastStoryDescription() {
        if (isStoryMode) {
            val last = _uiState.value.lastStoryDescription ?: _uiState.value.storyDescription ?: return
            _uiState.update { it.copy(storyDescription = last) }
        } else if (isGuessMode) {
            // En modo adivinar, la descripción viene del mapa gameDescriptions
            val desc = _uiState.value.gameDescriptions[_uiState.value.viewingMoveIndex] ?: (if (language == AppLanguage.Spanish) "Sin comentarios" else "No comments")
            _uiState.update { it.copy(storyDescription = desc) }
        }
    }

    /** Muestra el diálogo para editar la descripción de la partida (solo creador) */
    fun showEditDescriptionDialog() {
        // En la pantalla se maneja con un booleano local, aquí podrías abrirlo
    }


    // ── Story edit mode ──────────────────────────────────────────────────────

    /** Toggle the creator edit panel for story mode. */
    fun toggleStoryEditMode() {
        _uiState.update { it.copy(isStoryEditMode = !it.isStoryEditMode, storyEditPendingWrongSan = null) }
    }

    /** Change the "correct move" checkbox. When turning ON, clear any pending wrong-SAN selection. */
    fun setStoryEditCorrectMoveMode(checked: Boolean) {
        _uiState.update { it.copy(storyEditCorrectMoveMode = checked, storyEditPendingWrongSan = if (checked) null else it.storyEditPendingWrongSan) }
    }

    /**
     * Save the description text for the current story move position.
     * When [wrongSan] is null, edits the main description.
     * When [wrongSan] is set, edits the localized response for that wrong move.
     */
    fun saveStoryMoveDescription(lang: String, text: String, wrongSan: String? = null) {
        val id = storyId ?: return
        val currentIdx = _uiState.value.currentMoveIndex
        
        // Check for special "default" trigger from UI
        val actualWrongSan = if (text == "##DEFAULT##") "default" else wrongSan
        val actualText = if (text == "##DEFAULT##") "" else text

        if (text == "##DEFAULT##") {
            _uiState.update { it.copy(storyEditPendingWrongSan = "default") }
            return
        }

        viewModelScope.launch {
            try {
                _uiState.update { it.copy(storyEditSaving = true) }
                if (wrongSan != null) {
                    if (wrongSan == "default") {
                        storiesRepository.updateMoveWrongResponseDescription(id, currentIdx, "default", lang, text)
                    } else {
                        storiesRepository.updateMoveWrongResponseDescription(id, currentIdx, wrongSan, lang, text)
                    }
                    // Update local storyMoves in-memory
                    storyMoves = storyMoves?.map { sm ->
                        if (sm.moveIndex == currentIdx) {
                            val updatedMovesMap = sm.moves.toMutableMap()
                            val key = wrongSan
                            val existing = updatedMovesMap[key]?.toMutableMap() ?: mutableMapOf()
                            existing[lang] = text
                            updatedMovesMap[key] = existing
                            sm.copy(moves = updatedMovesMap)
                        } else sm
                    }
                } else {
                    storiesRepository.updateMoveDescription(id, currentIdx, lang, text)
                    // Update local storyMoves in-memory
                    storyMoves = storyMoves?.map { sm ->
                        if (sm.moveIndex == currentIdx) {
                            val updated = sm.description.toMutableMap()
                            updated[lang] = text
                            sm.copy(description = updated)
                        } else sm
                    }
                }
                _uiState.update { it.copy(storyEditSaving = false, storyEditSaveMessage = if (lang == "es") "Descripción ES guardada" else "EN description saved") }
            } catch (e: Exception) {
                _uiState.update { it.copy(storyEditSaving = false, storyEditSaveMessage = "Error: ${e.message}") }
            }
        }
    }

    fun saveStoryFen() {
        val id = storyId ?: return
        val currentState = _uiState.value
        val currentFen = org.sergiomc.chess.domain.usecase.ChessLogic.boardToFen(currentState.board, currentState.turn)
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(storyEditSaving = true) }
                storiesRepository.updateStoryFen(id, currentFen)
                _uiState.update { it.copy(storyEditSaving = false, storyEditSaveMessage = "FEN inicial guardada") }
            } catch (e: Exception) {
                _uiState.update { it.copy(storyEditSaving = false, storyEditSaveMessage = "Error FEN: ${e.message}") }
            }
        }
    }

    fun addStoryMove() {
        val id = storyId ?: return
        val nextIdx = (storyMoves?.maxOfOrNull { it.moveIndex } ?: 0) + 1
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(storyEditSaving = true) }
                storiesRepository.addMove(id, nextIdx)
                // We'd ideally reload the story or update the list locally
                _uiState.update { it.copy(storyEditSaving = false, storyEditSaveMessage = "Movimiento $nextIdx añadido") }
            } catch (e: Exception) {
                _uiState.update { it.copy(storyEditSaving = false, storyEditSaveMessage = "Error añadir: ${e.message}") }
            }
        }
    }

    fun deleteStoryMove() {
        val id = storyId ?: return
        val currentIdx = _uiState.value.currentMoveIndex
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(storyEditSaving = true) }
                storiesRepository.deleteMove(id, currentIdx)
                _uiState.update { it.copy(storyEditSaving = false, storyEditSaveMessage = "Movimiento $currentIdx borrado") }
            } catch (e: Exception) {
                _uiState.update { it.copy(storyEditSaving = false, storyEditSaveMessage = "Error borrar: ${e.message}") }
            }
        }
    }

    /** Called when the user makes a move while story edit mode is active. */
    fun handleStoryEditMove(moveSan: String) {
        val id = storyId ?: return
        val currentIdx = _uiState.value.currentMoveIndex
        if (_uiState.value.storyEditCorrectMoveMode) {
            // Save as correctMove
            viewModelScope.launch {
                try {
                    _uiState.update { it.copy(storyEditSaving = true) }
                    storiesRepository.updateMoveCorrectMove(id, currentIdx, moveSan)
                    // Update local overridePgnMoves so the board knows the new correct move
                    overridePgnMoves = overridePgnMoves?.mapIndexed { idx, pgn ->
                        if (idx == currentIdx) org.sergiomc.chess.domain.model.PgnMove(moveSan) else pgn
                    }
                    // Update local storyMoves
                    storyMoves = storyMoves?.map { sm ->
                        if (sm.moveIndex == currentIdx) sm.copy(correctMove = moveSan) else sm
                    }
                    _uiState.update { it.copy(storyEditSaving = false, storyEditSaveMessage = "Movimiento correcto: $moveSan") }
                } catch (e: Exception) {
                    _uiState.update { it.copy(storyEditSaving = false, storyEditSaveMessage = "Error: ${e.message}") }
                }
            }
        } else {
            // Record as a wrong move response key
            _uiState.update { it.copy(storyEditPendingWrongSan = moveSan, storyEditSaveMessage = null) }
        }
    }

    /** Clear the story edit save feedback message. */
    fun clearStoryEditSaveMessage() {
        _uiState.update { it.copy(storyEditSaveMessage = null) }
    }

    // Helper: compute a simple material balance (positive = white advantage)
    private fun computeMaterialBalance(board: Array<Array<org.sergiomc.chess.domain.model.Piece?>>): Int {
        val vals = mapOf(
            org.sergiomc.chess.domain.model.PieceType.Pawn to 1,
            org.sergiomc.chess.domain.model.PieceType.Knight to 3,
            org.sergiomc.chess.domain.model.PieceType.Bishop to 3,
            org.sergiomc.chess.domain.model.PieceType.Rook to 5,
            org.sergiomc.chess.domain.model.PieceType.Queen to 9
        )
        var score = 0
        for (r in 0..7) for (c in 0..7) {
            val p = board[r][c] ?: continue
            val v = vals[p.type] ?: 0
            score += if (p.color == org.sergiomc.chess.domain.model.PieceColor.White) v else -v
        }
        return score
    }

    // Helper: find pieces attacked but not defended (very simple)
    private fun findVulnerablePieces(board: Array<Array<org.sergiomc.chess.domain.model.Piece?>>): List<Triple<Pair<Int,Int>, String, List<Pair<Int,Int>>>> {
        val results = mutableListOf<Triple<Pair<Int,Int>, String, List<Pair<Int,Int>>>>()
        for (r in 0..7) for (c in 0..7) {
            val p = board[r][c] ?: continue
            val attackers = mutableListOf<Pair<Int,Int>>()
            val defenders = mutableListOf<Pair<Int,Int>>()
            for (ar in 0..7) for (ac in 0..7) {
                val q = board[ar][ac] ?: continue
                if (q.color != p.color) {
                    val moves = ChessLogic.legalMovesForPiece(board, ar, ac, emptyList())
                    if (moves.contains(Pair(r, c))) attackers.add(ar to ac)
                } else if (q.color == p.color && !(ar == r && ac == c)) {
                    val moves = ChessLogic.legalMovesForPiece(board, ar, ac, emptyList())
                    if (moves.contains(Pair(r, c))) defenders.add(ar to ac)
                }
            }
            if (attackers.isNotEmpty() && defenders.isEmpty()) {
                results.add(Triple(r to c, pieceSymbol(p), attackers))
            }
        }
        return results
    }

    // Helper: count passed pawns for both sides (very simple)
    private fun countPassedPawns(board: Array<Array<org.sergiomc.chess.domain.model.Piece?>>): Pair<Int,Int> {
        var white = 0; var black = 0
        for (r in 0..7) for (c in 0..7) {
            val p = board[r][c] ?: continue
            if (p.type != org.sergiomc.chess.domain.model.PieceType.Pawn) continue
            val file = c
            if (p.color == org.sergiomc.chess.domain.model.PieceColor.White) {
                var isPassed = true
                for (rr in r-1 downTo 0) {
                    val q = board[rr][file]
                    if (q != null && q.type == org.sergiomc.chess.domain.model.PieceType.Pawn && q.color == org.sergiomc.chess.domain.model.PieceColor.Black) { isPassed = false; break }
                }
                if (isPassed) white++
            } else {
                var isPassed = true
                for (rr in r+1..7) {
                    val q = board[rr][file]
                    if (q != null && q.type == org.sergiomc.chess.domain.model.PieceType.Pawn && q.color == org.sergiomc.chess.domain.model.PieceColor.White) { isPassed = false; break }
                }
                if (isPassed) black++
            }
        }
        return white to black
    }

    // Simple king safety heuristic
    private fun evaluateKingSafety(board: Array<Array<org.sergiomc.chess.domain.model.Piece?>>): String {
        // Find kings
        var wking: Pair<Int,Int>? = null
        var bking: Pair<Int,Int>? = null
        for (r in 0..7) for (c in 0..7) {
            val p = board[r][c] ?: continue
            if (p.type == org.sergiomc.chess.domain.model.PieceType.King) {
                if (p.color == org.sergiomc.chess.domain.model.PieceColor.White) wking = r to c else bking = r to c
            }
        }
        fun attacksNear(k: Pair<Int,Int>?): Int {
            if (k == null) return 0
            val (kr,kc) = k
            var cnt = 0
            for (dr in -2..2) for (dc in -2..2) {
                val rr = kr + dr; val cc = kc + dc
                if (rr in 0..7 && cc in 0..7) {
                    val q = board[rr][cc]
                    if (q != null && q.color == org.sergiomc.chess.domain.model.PieceColor.Black) cnt++
                }
            }
            return cnt
        }
        val wAtt = attacksNear(wking)
        val bAtt = attacksNear(bking)
        return when {
            wAtt > bAtt + 2 -> if (language == AppLanguage.Spanish) "rey blanco en peligro relativo" else "white king relatively unsafe"
            bAtt > wAtt + 2 -> if (language == AppLanguage.Spanish) "rey negro en peligro relativo" else "black king relatively unsafe"
            else -> if (language == AppLanguage.Spanish) "seguridad similar para ambos reyes" else "similar king safety for both"
        }
    }

    private fun pieceSymbol(p: org.sergiomc.chess.domain.model.Piece): String = when (p.type) {
        org.sergiomc.chess.domain.model.PieceType.King -> "K"
        org.sergiomc.chess.domain.model.PieceType.Queen -> "Q"
        org.sergiomc.chess.domain.model.PieceType.Rook -> "R"
        org.sergiomc.chess.domain.model.PieceType.Bishop -> "B"
        org.sergiomc.chess.domain.model.PieceType.Knight -> "N"
        org.sergiomc.chess.domain.model.PieceType.Pawn -> "P"
    }

    private fun boardSquareName(sq: Pair<Int,Int>): String = "${'a' + sq.second}${8 - sq.first}"

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }


    fun clearViewModel() {
        viewModelScope.coroutineContext[Job]?.cancelChildren()
    }

    private fun triggerBotMove(fen: String, round: Int, level: Int, timeLeftSec: Int) {
        // Si ya hay un job activo para esta misma ronda, no duplicamos
        if (lastBotTriggeredRound == round && botMoveJob?.isActive == true) {
            return
        }

        Log.d("ChessViewModel", ">>> BOT DISPARADO (Ronda $round, FEN: $fen)")
        botMoveJob?.cancel()
        botMoveJob = viewModelScope.launch {
            lastBotTriggeredRound = round
            
            val searchTimeMs = when {
                timeLeftSec > 30 -> 4000
                timeLeftSec > 10 -> 2000
                else -> 800
            }
            
            val bestMove = try {
                stockfishEngine.getBestMove(fen, level, searchTimeMs)
            } catch (e: Exception) {
                Log.e("ChessViewModel", ">>> BOT ERROR MOTOR: ${e.message}")
                null
            }
            
            // Verificamos si la ronda sigue siendo la misma tras el cálculo
            val currentSnapshot = _uiState.value.gameSnapshot
            val currentRound = currentSnapshot?.voteRound
            
            if (isActive && bestMove != null && currentRound == round) {
                Log.d("ChessViewModel", ">>> BOT ENVIANDO VOTO: $bestMove para ronda $round")
                submitVote(bestMove)
            } else {
                if (bestMove == null) {
                    Log.w("ChessViewModel", ">>> BOT FALLÓ (move null). Reseteando para reintento.")
                    lastBotTriggeredRound = -1 
                } else if (currentRound != round) {
                    Log.w("ChessViewModel", ">>> BOT DESCARTÓ: Ronda cambió ($round -> $currentRound) mientras calculaba.")
                    // No reseteamos lastBotTriggeredRound aquí para no entrar en bucle con la ronda vieja
                }
            }
        }
    }



    fun getBoardSettings() = settingsRepository.getBoardSettings()
    
    fun saveBoardSettings(
        pieceSize: Float,
        white: String,
        black: String,
        light: String,
        dark: String,
        showCoordinates: Boolean = false,
        disableDrag: Boolean = false
    ) {
        val settings = org.sergiomc.chess.domain.model.BoardUiSettings(
            pieceSize = pieceSize,
            whitePieceKey = white,
            blackPieceKey = black,
            lightSquareKey = light,
            darkSquareKey = dark,
            showCoordinates = showCoordinates,
            disableDrag = disableDrag
        )
        settingsRepository.saveBoardSettings(settings)
        _uiState.update { it.copy(boardSettings = settings) }
        val uid = _currentUserUid
        if (uid != null) {
            viewModelScope.launch {
                runCatching { settingsRepository.saveBoardSettingsRemote(uid, settings) }
            }
        }
    }

    fun showFeatureInDevelopment(snackbarHostState: androidx.compose.material3.SnackbarHostState, uiLanguage: AppLanguage) {
        viewModelScope.launch {
            snackbarHostState.showSnackbar(UiText.featureInDevelopment(uiLanguage))
        }
    }

    fun dismissPositionGameOverDialog() {
        _uiState.update { it.copy(showPositionGameOverDialog = false) }
    }

    fun triggerBotManually() {
        val snapshot = _uiState.value.gameSnapshot ?: return
        triggerBotMove(snapshot.fen, snapshot.voteRound, snapshot.botLevel ?: 1, 0)
    }

    fun jumpPlayer(uid: String) {
        val id = gameId ?: return
        
        // Cierra el diálogo de votos al saltar jugador
        showVoteDialog = false
        
        // Optimistic update
        _uiState.update { state ->
            val snapshot = state.gameSnapshot?.let { 
                it.copy(skippedPlayers = it.skippedPlayers + uid) 
            }
            state.copy(gameSnapshot = snapshot)
        }

        viewModelScope.launch {
            chessRepository.jumpPlayer(id, uid).onFailure {
                // In case of error, reload snapshot or handle revert
            }
        }
    }

    fun voteResign() {
        val id = gameId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingResignVote = true) }
            chessRepository.voteResign(id)
                .onSuccess { response ->
                    _uiState.update { it.copy(isSubmittingResignVote = false) }
                }
                .onFailure { error ->
                    val errorMessage = org.sergiomc.chess.ui.ChessErrorMapper.getErrorMessage(error.message, language)
                    _uiState.update { it.copy(isSubmittingResignVote = false, voteErrorMessage = errorMessage) }
                }
        }
    }

    private fun shouldUpdateLastLogin(lastLogin: Long?, now: Long): Boolean {
        if (lastLogin == null) return true
        val cal1 = Calendar.getInstance().apply { timeInMillis = lastLogin }
        val cal2 = Calendar.getInstance().apply { timeInMillis = now }
        return cal1.get(Calendar.YEAR) != cal2.get(Calendar.YEAR) ||
                cal1.get(Calendar.DAY_OF_YEAR) != cal2.get(Calendar.DAY_OF_YEAR)
    }

    // ── Position Edit Mode ─────────────────────────────────────────────────────

    fun enterPositionEditMode() {
        viewModelScope.launch {
            try {
                val allPositions = positionRepository.getPositions().first()
                _uiState.update { it.copy(isPositionEditMode = true, positionEditAllPositions = allPositions) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isPositionEditMode = true) }
            }
        }
    }

    fun exitPositionEditMode() {
        _uiState.update { it.copy(isPositionEditMode = false) }
    }

    fun placeEditPiece(row: Int, col: Int, piece: Piece?) {
        if (!_uiState.value.isPositionEditMode) return
        val board = _uiState.value.board.map { it.clone() }.toTypedArray()
        board[row][col] = piece
        _uiState.update { it.copy(board = board) }
    }

    fun clearEditBoard() {
        if (!_uiState.value.isPositionEditMode) return
        val emptyBoard = Array(8) { arrayOfNulls<Piece>(8) }
        _uiState.update { it.copy(board = emptyBoard) }
    }

    /**
     * Apply the currently edited board as the active Free Play game position.
     * This is used when the user edits a position while in Free Play: instead of
     * saving the position to the server, we accept it locally, clear any
     * existing local history and allow the user to play from that position.
     */
    fun applyEditedPositionAsFreeGame(player: String) {
        if (!_uiState.value.isPositionEditMode) return
        val board = _uiState.value.board.map { it.clone() }.toTypedArray()
        // Compute FEN and castling rights for the edited board if possible
        val fen = try {
            ChessLogic.boardToFen(board, player)
        } catch (_: Exception) { null }
        positionCastlingRights = fen?.let { ChessLogic.parseCastlingRightsFromFen(it) }

        val initialTurn = if (_uiState.value.positionIsChess960) "white" else player

        _uiState.update { state ->
            state.copy(
                board = board,
                turn = initialTurn,
                isFreeMode = true,
                isPositionMode = false,
                isPositionEditMode = false,
                isLocalBotPlay = false,
                localPositionMoveHistory = emptyList(),
                currentMoveIndex = 0,
                viewingMoveIndex = 0,
                lastMove = null,
                previousMoveSan = null,
                canGoBack = false,
                canGoForward = false,
                showPositionGameOverDialog = false,
                positionGameResult = null,
                gameTitle = state.gameTitle ?: "Free Play"
            )
        }
    }

    fun savePositionEdit(name: String, category: String, subcategory: String, description: String, player: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingPosition = true, positionSaveSuccess = false, positionSaveError = null) }
            val fen = ChessLogic.boardToFen(_uiState.value.board, player)

            // Check if a position with same name, category and subcategory already exists
            val existingId = _uiState.value.positionEditAllPositions.find {
                it.name.equals(name, ignoreCase = true) &&
                it.category.equals(category, ignoreCase = true) &&
                it.subcategory.equals(subcategory, ignoreCase = true)
            }?.id

            positionRepository.savePosition(name, category, subcategory, description, fen, player, existingId)
                .onSuccess {
                    _uiState.update { it.copy(isSavingPosition = false, positionSaveSuccess = true) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isSavingPosition = false, positionSaveError = error.message) }
                }
        }
    }

    fun dismissPositionSave() {
        _uiState.update { it.copy(positionSaveSuccess = false, positionSaveError = null) }
    }

    fun setWinningGuessMode(enabled: Boolean) {
        _uiState.update { it.copy(isWinningGuessMode = enabled) }
    }

    fun checkWinningGuess(option: WinningOption) {
        val eval = _uiState.value.stockfishEval ?: moveEvaluations[_uiState.value.currentMoveIndex]
        val validOptions = mutableSetOf<WinningOption>()

        if (eval == null) {
            validOptions.add(WinningOption.EQUAL)
        } else if (eval.mateIn != null) {
            if (eval.mateIn > 0) validOptions.add(WinningOption.WHITE)
            else validOptions.add(WinningOption.BLACK)
        } else if (eval.centipawns != null) {
            val cp = eval.centipawns
            // Con solapamiento permisivo:
            // Si es más de +0.5 (+50 cp), vale blancas
            if (cp >= 50) {
                validOptions.add(WinningOption.WHITE)
            }
            // Si es menor de -0.5 (-50 cp), vale negras
            if (cp <= -50) {
                validOptions.add(WinningOption.BLACK)
            }
            // En rango entre -1.0 y +1.0 (-100 cp a +100 cp), vale tablas
            if (cp in -100..100) {
                validOptions.add(WinningOption.EQUAL)
            }
            if (validOptions.isEmpty()) {
                if (cp > 0) validOptions.add(WinningOption.WHITE)
                else validOptions.add(WinningOption.BLACK)
            }
        } else {
            validOptions.add(WinningOption.EQUAL)
        }

        val moves = activePgnMoves() ?: return
        val currentIdx = _uiState.value.currentMoveIndex
        val isFirstAttempt = !_uiState.value.hasAttemptedCurrentMove

        if (option in validOptions) {
            val nextIndex = currentIdx + 1
            viewingMoveIndex = nextIndex
            val nextBoard = ChessLogic.replayBoardAtMove(moves.map { it.san }, nextIndex)
            val nextTurn = if (nextIndex % 2 == 0) "white" else "black"
            val isFinished = nextIndex >= moves.size
            val newCorrectCount = if (isFirstAttempt) _uiState.value.guessCorrectCount + 1 else _uiState.value.guessCorrectCount

            val expectedMove = moves.getOrNull(currentIdx)
            val expectedMoveSan = expectedMove?.san
            val lastMoveCoords = if (currentIdx < moves.size) {
                val prevBoard = _uiState.value.board
                val turnColor = if (currentIdx % 2 == 0) PieceColor.White else PieceColor.Black
                val history = ChessLogic.replayBoardWithHistory(moves.take(currentIdx).map { it.san })
                expectedMoveSan?.let { ChessLogic.findMoveFromSan(prevBoard, it, turnColor, history) }
            } else null

            val evalStr = formatEvalWhitePerspective(eval)
            val feedback = when (option) {
                WinningOption.WHITE -> if (language == AppLanguage.Spanish) "¡Correcto! Blancas con ventaja" else "Correct! White advantage"
                WinningOption.BLACK -> if (language == AppLanguage.Spanish) "¡Correcto! Negras con ventaja" else "Correct! Black advantage"
                WinningOption.EQUAL -> if (language == AppLanguage.Spanish) "¡Correcto! Posición igualada" else "Correct! Equal position"
            }
            val successMessage = if (evalStr.isNotEmpty()) "$feedback ($evalStr)" else feedback

            _uiState.update { state ->
                state.copy(
                    board = nextBoard,
                    currentMoveIndex = nextIndex,
                    viewingMoveIndex = nextIndex,
                    turn = nextTurn,
                    lastMove = lastMoveCoords,
                    voteSuccessMessage = successMessage,
                    voteErrorMessage = null,
                    canGoBack = nextIndex > 0,
                    canGoForward = false,
                    previousMoveSan = expectedMoveSan,
                    guessCorrectCount = newCorrectCount,
                    hasAttemptedCurrentMove = false,
                    showGuessFinishedDialog = isFinished,
                    guessGameResult = if (isFinished) {
                        if (nextIndex % 2 != 0) "1-0" else "0-1"
                    } else null
                )
            }

            if (isFinished) {
                gameId?.let { settingsRepository.addPlayedGame(it) }
                clearSavedGuessGame()
                saveGuessResultToFirestore(newCorrectCount, moves.size)
            } else {
                settingsRepository.saveSavedGuessGame(
                    gameId = gameId ?: "",
                    moveIndex = nextIndex,
                    correctCount = newCorrectCount,
                    wrongCount = _uiState.value.guessWrongCount,
                    guessModeOption = guessModeOption ?: "winning"
                )

                // Request evaluation for the next position
                val nextTurnColor = if (nextIndex % 2 == 0) PieceColor.White else PieceColor.Black
                val evalMoveHistory = ChessLogic.replayBoardWithHistory(moves.take(nextIndex).map { it.san })
                val evalFen = ChessLogic.boardToRepetitionState(nextBoard, nextTurnColor, evalMoveHistory)
                val existingEval = moveEvaluations[nextIndex]
                if (existingEval != null) {
                    _uiState.update { it.copy(stockfishEval = existingEval) }
                } else {
                    requestEvaluation(evalFen, index = nextIndex)
                }
            }
        } else {
            val newWrongCount = if (isFirstAttempt) _uiState.value.guessWrongCount + 1 else _uiState.value.guessWrongCount
            val errorMsg = if (language == AppLanguage.Spanish) "Incorrecto, inténtalo de nuevo" else "Incorrect, try again"
            _uiState.update { state ->
                state.copy(
                    voteErrorMessage = errorMsg,
                    voteSuccessMessage = null,
                    guessWrongCount = newWrongCount,
                    hasAttemptedCurrentMove = true
                )
            }
        }
    }

    fun updateGameDescription(newDescription: String) {
        val currentState = _uiState.value
        if (!currentState.isCreator) return
        
        val fen = ChessLogic.boardToRepetitionState(
            currentState.board,
            if (currentState.turn == "white") PieceColor.White else PieceColor.Black,
            emptyList()
        )
        
        viewModelScope.launch {
            chessRepository.saveGameMoveDescription(fen, newDescription)
        }
    }
}

data class LocalMoveHistoryEntry(
    val from: Pair<Int, Int>,
    val to: Pair<Int, Int>,
    val fen: String,
    val san: String? = null
)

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
    // In Guess Mode: expected source square for the current move (user must pick this piece to guess)
    val expectedSource: Pair<Int,Int>? = null,
    // Precomputed hint text for the expected source (kept hidden until user requests it)
    val expectedSourceHint: String? = null,
    // Whether the hint for the current expected piece has been shown to the user
    val guessHintShown: Boolean = false,
    // Squares that the user has attempted after the hint and are disabled for further attempts
    val disabledGuessSquares: Set<Pair<Int,Int>> = emptySet(),
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val previousMoveSan: String? = null,
    val totalMoves: Int = 0,
    val canShowSolution: Boolean = false,
    val pgnMoves: List<PgnMove>? = null,
    val currentPgnComment: String? = null,
    val currentVariations: List<List<PgnMove>> = emptyList(),
    val variationToShow: List<PgnMove>? = null,
    val isCreator: Boolean = false,
    val timeLeftSec: Int = 0,
    val boardSettings: BoardUiSettings = BoardUiSettings(
        pieceSize = 0.7f,
        whitePieceKey = "classic_white",
        blackPieceKey = "classic_black",
        lightSquareKey = "classic_light",
        darkSquareKey = "classic_dark",
        showCoordinates = false,
        disableDrag = false
    ),
    val isWaitingBot: Boolean = false,
    val isWaitingEval: Boolean = false,
    val isLocalBotPlay: Boolean = false,
    val isOnlineHistoryBotPlay: Boolean = false,
    val localBotLevel: Int = 1,
    val localPlayerColor: String = "white",
    val voteSuccessMessage: String? = null,
    val voteErrorMessage: String? = null,
    val warningMessage: String? = null,
    val guessCorrectCount: Int = 0,
    val guessWrongCount: Int = 0,
    val hasAttemptedCurrentMove: Boolean = false,
    val showPromotionDialog: Boolean = false,
    val pendingPromotionMove: Pair<Pair<Int, Int>, Pair<Int, Int>>? = null,
    val showGuessFinishedDialog: Boolean = false,
    val guessGameResult: String? = null,
    val stockfishEval: StockfishEngine.StockfishEval? = null,
    val guessModeOption: String? = null,
    val guessFailedMoves: List<GuessFailedMoveEntry> = emptyList(),
    val moveClassifications: Map<Int, String> = emptyMap(),
    val heuristicAnalysis: String? = null,
    val isAnalyzingHeuristic: Boolean = false,
    val heuristicResult: org.sergiomc.chess.domain.analysis.HeuristicAnalyzer.HeuristicResult? = null,
    val isSubmittingResignVote: Boolean = false,
    val canTriggerBotManually: Boolean = false,
    val usersWhoHaventVoted: List<String> = emptyList(),
    val skippedPlayers: List<String> = emptyList(),
    val actingAsStudentUid: String? = null,
    val isPositionMode: Boolean = false,
    val isFreeMode: Boolean = false,
    val positionIsChess960: Boolean = false,
    val localPositionMoveHistory: List<LocalMoveHistoryEntry> = emptyList(),
    val showPositionGameOverDialog: Boolean = false,
    val positionGameResult: String? = null, // "win", "loss", "draw"
    // Position Edit Mode
    val isPositionEditMode: Boolean = false,
    val positionEditAllPositions: List<ChessPosition> = emptyList(),
    val isSavingPosition: Boolean = false,
    val positionSaveSuccess: Boolean = false,
    val positionSaveError: String? = null,
    val isWinningGuessMode: Boolean = false,
    val winningGuessResult: String? = null,
    val gameDescriptions: Map<Int, String> = emptyMap(),
    // Story playback UI
    val isStoryMode: Boolean = false,
    val storyDescription: String? = null,
    val lastStoryDescription: String? = null,
    // Story creator edit mode
    val isStoryEditMode: Boolean = false,
    val storyEditCorrectMoveMode: Boolean = true,
    val storyEditPendingWrongSan: String? = null,
    val storyEditSaving: Boolean = false,
    val storyEditSaveMessage: String? = null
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
