package org.sergiomc.chess.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import org.mockito.kotlin.any
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.domain.model.BoardUiSettings
import org.sergiomc.chess.domain.model.Piece
import org.sergiomc.chess.domain.model.PieceColor
import org.sergiomc.chess.domain.model.PieceType
import org.sergiomc.chess.domain.model.PgnMove
import org.sergiomc.chess.domain.repository.ChessRepository
import org.sergiomc.chess.domain.repository.PositionRepository
import org.sergiomc.chess.domain.repository.SettingsRepository
import org.sergiomc.chess.domain.repository.TeamRepository
import org.sergiomc.chess.domain.repository.UserRepository
import org.sergiomc.chess.domain.usecase.StockfishEngine
import org.sergiomc.chess.data.StoriesRepository

@OptIn(ExperimentalCoroutinesApi::class)
class ChessViewModelTest {

    @get:Rule
    val globalTimeout: Timeout = Timeout.seconds(30)

    private lateinit var viewModel: ChessViewModel
    private val chessRepository: ChessRepository = mock()
    private val userRepository: UserRepository = mock()
    private val settingsRepository: SettingsRepository = mock()
    private val teamRepository: TeamRepository = mock()
    private val stockfishEngine: StockfishEngine = mock()
    private val positionRepository: PositionRepository = mock()
    private val storiesRepository: StoriesRepository = mock()
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        whenever(settingsRepository.getLanguage()).thenReturn(AppLanguage.English)
        whenever(settingsRepository.getBoardSettings()).thenReturn(
            BoardUiSettings(
                pieceSize = 1.0f,
                whitePieceKey = "classic_white",
                blackPieceKey = "classic_black",
                lightSquareKey = "classic_light",
                darkSquareKey = "classic_dark",
                showCoordinates = false
            )
        )
        whenever(userRepository.getCurrentUser()).thenReturn(kotlinx.coroutines.flow.flowOf(null))
    }

    @After
    fun tearDown() {
        if (::viewModel.isInitialized) {
            viewModel.clearViewModel()
        }
        Dispatchers.resetMain()
    }

    @Test
    fun `test guess mode initialization`() = runTest {
        val pgnMoves = listOf(PgnMove("e4"), PgnMove("e5"), PgnMove("Nf3"))
        val savedStateHandle = SavedStateHandle(mapOf(
            "extra_is_guess_mode" to true,
            "extra_pgn_moves" to pgnMoves
        ))

        viewModel = ChessViewModel(chessRepository, userRepository, teamRepository, settingsRepository, stockfishEngine, positionRepository, storiesRepository, savedStateHandle)

        val state = viewModel.uiState.value
        assertTrue(state.isGuessMode)
        assertEquals(0, state.viewingMoveIndex)
        assertEquals(pgnMoves.size, state.totalMoves)
        // Initial board in guess mode (at move 0) should be the starting board
        assertNotNull(state.board[7][4])
        assertEquals(PieceType.King, state.board[7][4]?.type)
        assertEquals(PieceColor.White, state.board[7][4]?.color)
    }

    @Test
    fun `test navigation in guess mode`() = runTest {
        val pgnMoves = listOf(PgnMove("e4"), PgnMove("e5"), PgnMove("Nf3"))
        val savedStateHandle = SavedStateHandle(mapOf(
            "extra_is_guess_mode" to true,
            "extra_pgn_moves" to pgnMoves
        ))

        viewModel = ChessViewModel(chessRepository, userRepository, teamRepository, settingsRepository, stockfishEngine, positionRepository, storiesRepository, savedStateHandle)

        // For navigation to work in the test, we need currentMoveIndex to be > 0.
        // In this implementation, currentMoveIndex starts at 0 and increases when a correct guess is made.
        // Let's simulate a correct guess to allow forward navigation.
        
        // Piece at e4 (4,4) should be moved from e2 (6,4)
        viewModel.onSquareClick(6, 4)
        viewModel.onSquareClick(4, 4)

        // After a correct guess, currentMoveIndex should be 1
        assertEquals(1, viewModel.uiState.value.currentMoveIndex)
        assertEquals(1, viewModel.uiState.value.viewingMoveIndex)

        // Now we can test navigation
        viewModel.navigateBack()
        assertEquals(0, viewModel.uiState.value.viewingMoveIndex)
        assertNull(viewModel.uiState.value.board[4][4])

        viewModel.navigateForward()
        assertEquals(1, viewModel.uiState.value.viewingMoveIndex)
        assertEquals(Piece(PieceColor.White, PieceType.Pawn), viewModel.uiState.value.board[4][4])
    }

    @Test
    fun `startFreeMode should initialize free board state`() = runTest {
        val savedStateHandle = SavedStateHandle()
        viewModel = ChessViewModel(chessRepository, userRepository, teamRepository, settingsRepository, stockfishEngine, positionRepository, storiesRepository, savedStateHandle)

        viewModel.startFreeMode()

        val state = viewModel.uiState.value
        assertTrue(state.isFreeMode)
        assertEquals("Free Play", state.gameTitle)
        assertEquals(0, state.currentMoveIndex)
        assertEquals(0, state.viewingMoveIndex)
        // starting position: white king at row 7 col 4
        assertEquals(PieceType.King, state.board[7][4]?.type)
        assertEquals(PieceColor.White, state.board[7][4]?.color)
    }

    @Test
    fun `enterPositionEditMode place clear and applyEditedPositionAsFreeGame`() = runTest {
        // Make positionRepository return a known position
        whenever(positionRepository.getPositions()).thenReturn(kotlinx.coroutines.flow.flowOf(listOf(org.sergiomc.chess.domain.model.ChessPosition(id = "p1", name = "pos1", description = "d", fen = "8/8/8/8/8/8/8/8", player = "white", category = "c", subcategory = "s"))))

        val savedStateHandle = SavedStateHandle()
        viewModel = ChessViewModel(chessRepository, userRepository, teamRepository, settingsRepository, stockfishEngine, positionRepository, storiesRepository, savedStateHandle)

        viewModel.enterPositionEditMode()
        // small yield for collectors
        kotlinx.coroutines.yield()

        assertTrue(viewModel.uiState.value.isPositionEditMode)
        assertEquals(1, viewModel.uiState.value.positionEditAllPositions.size)

        val piece = Piece(PieceColor.White, PieceType.King)
        viewModel.placeEditPiece(0, 0, piece)
        assertEquals(piece, viewModel.uiState.value.board[0][0])

        viewModel.clearEditBoard()
        assertNull(viewModel.uiState.value.board[0][0])

        viewModel.placeEditPiece(1, 1, piece)
        viewModel.applyEditedPositionAsFreeGame(player = "white")
        // yield to let state update
        kotlinx.coroutines.yield()

        val s = viewModel.uiState.value
        assertTrue(s.isFreeMode)
        assertFalse(s.isPositionEditMode)
        assertEquals("white", s.turn)
        assertEquals(piece, s.board[1][1])
    }

    @Test
    fun `guess wrong move should not corrupt moveEvaluations for current index`() = runTest {
        val pgnMoves = listOf(PgnMove("e4"), PgnMove("e5"))
        whenever(settingsRepository.getSavedGuessGame()).thenReturn(null)
        whenever(settingsRepository.getGuessFailedMoves(any())).thenReturn(emptyList())

        // Initial evaluation for position 0
        val eval0 = StockfishEngine.StockfishEval(centipawns = 30, mateIn = null)
        // Evaluation for the wrong move (e3)
        val evalWrong = StockfishEngine.StockfishEval(centipawns = -50, mateIn = null)
        
        // Mock getEvaluation to return eval0 first, then evalWrong
        whenever(stockfishEngine.getEvaluation(any(), any()))
            .thenReturn(eval0)
            .thenReturn(evalWrong)

        val savedStateHandle = SavedStateHandle(mapOf(
            "extra_is_guess_mode" to true,
            "extra_pgn_moves" to pgnMoves
        ))

        println("DEBUG: Creating ViewModel")
        viewModel = ChessViewModel(chessRepository, userRepository, teamRepository, settingsRepository, stockfishEngine, positionRepository, storiesRepository, savedStateHandle)
        
        // Use yield to let the setupGuessMode launch its evaluation request
        kotlinx.coroutines.yield()
        
        // Let initialization finish and first evaluation settle
        println("DEBUG: Advancing until idle after init")
        advanceUntilIdle()
        
        // Check if eval0 was applied (it should be saved in moveEvaluations[0])
        val initialEval = viewModel.uiState.value.stockfishEval
        println("DEBUG: Initial eval in state: $initialEval")
        assertNotNull("Initial evaluation should not be null. State: ${viewModel.uiState.value}", initialEval)
        assertEquals(eval0.centipawns, initialEval?.centipawns)

        // Attempt a wrong move: e2 to e3 (6,4 -> 5,4)
        // This triggers handleGuessMove which calls requestEvaluation(wrongMoveFen)
        // AND launches a coroutine with a delay(800) to restore the eval.
        viewModel.onSquareClick(6, 4)
        viewModel.onSquareClick(5, 4)

        // Advance until the evaluation of the wrong move is processed
        // but BEFORE the restoration delay finishes if possible, OR just advance all.
        // In handleGuessMove, requestEvaluation is called immediately.
        // Since we are using UnconfinedTestDispatcher, it might have already started.
        
        runCurrent()
        advanceUntilIdle()
        
        // At this point, the wrong evaluation should have been shown AND then restored
        // because advanceUntilIdle() skips the delay(800).
        
        // Verify evaluation for index 0 is restored
        assertEquals("Evaluation for index 0 should be restored after wrong move and delay", eval0.centipawns, viewModel.uiState.value.stockfishEval?.centipawns)

        // Now we make a correct move to verify it doesn't use the wrong eval either
        // Correct move e4 (6,4 -> 4,4)
        // Reset mock for the correct move evaluation (next position)
        val eval1 = StockfishEngine.StockfishEval(centipawns = 40, mateIn = null)
        whenever(stockfishEngine.getEvaluation(any(), any())).thenReturn(eval1)
        
        viewModel.onSquareClick(6, 4)
        viewModel.onSquareClick(4, 4)
        advanceUntilIdle()
        
        // Now we are at index 1
        assertEquals(1, viewModel.uiState.value.viewingMoveIndex)
        // `requestEvaluation` normalizes Stockfish scores to White's perspective by negating
        // the raw value when it's Black to move. Compute expected accordingly.
        val expectedEval1 = if (viewModel.uiState.value.viewingMoveIndex % 2 != 0) -(eval1.centipawns ?: 0) else (eval1.centipawns ?: 0)
        assertEquals(expectedEval1, viewModel.uiState.value.stockfishEval?.centipawns ?: 0)

        // Navigate back to 0
        viewModel.navigateBack()
        advanceUntilIdle()
        
        // It should restore eval0, NOT evalWrong
        assertEquals("Evaluation for index 0 should be restored when navigating back", eval0.centipawns, viewModel.uiState.value.stockfishEval?.centipawns)
    }

    @Test
    fun `startLocalBotPlay in guess mode allows making moves freely`() = runTest {
        val pgnMoves = listOf(PgnMove("e4"), PgnMove("e5"))
        val savedStateHandle = SavedStateHandle(mapOf(
            "extra_is_guess_mode" to true,
            "extra_pgn_moves" to pgnMoves
        ))

        viewModel = ChessViewModel(chessRepository, userRepository, teamRepository, settingsRepository, stockfishEngine, positionRepository, storiesRepository, savedStateHandle)

        // Start local bot play as White
        viewModel.startLocalBotPlay(level = 1, playerColor = "white")

        // Try to play e2 -> e4 (6,4 -> 4,4)
        viewModel.onSquareClick(6, 4)
        viewModel.onSquareClick(4, 4)

        // Let any coroutines settle
        advanceUntilIdle()

        // The pawn should have moved to e4
        assertEquals(Piece(PieceColor.White, PieceType.Pawn), viewModel.uiState.value.board[4][4])
    }
}
