package org.sergiomc.chess.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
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
import org.sergiomc.chess.domain.usecase.StockfishEngine

@OptIn(ExperimentalCoroutinesApi::class)
class ChessViewModelTest {

    @get:Rule
    val globalTimeout: Timeout = Timeout.seconds(30)

    private lateinit var viewModel: ChessViewModel
    private val chessRepository: ChessRepository = mock()
    private val userRepository: org.sergiomc.chess.domain.repository.UserRepository = mock()
    private val settingsRepository: SettingsRepository = mock()
    private val teamRepository: TeamRepository = mock()
    private val stockfishEngine: StockfishEngine = mock()
    private val positionRepository: PositionRepository = mock()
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

        viewModel = ChessViewModel(chessRepository, userRepository, teamRepository, settingsRepository, stockfishEngine, positionRepository, savedStateHandle)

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

        viewModel = ChessViewModel(chessRepository, userRepository, teamRepository, settingsRepository, stockfishEngine, positionRepository, savedStateHandle)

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
}
