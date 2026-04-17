package org.sergiomc.chess.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.job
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
import org.sergiomc.chess.domain.model.Piece
import org.sergiomc.chess.domain.model.PieceColor
import org.sergiomc.chess.domain.model.PieceType
import org.sergiomc.chess.domain.repository.ChessRepository
import org.sergiomc.chess.domain.repository.SettingsRepository
import org.sergiomc.chess.domain.repository.TeamRepository

@OptIn(ExperimentalCoroutinesApi::class)
class ChessViewModelTest {

    @get:Rule
    val globalTimeout: Timeout = Timeout.seconds(30)

    private lateinit var viewModel: ChessViewModel
    private val chessRepository: ChessRepository = mock()
    private val userRepository: org.sergiomc.chess.domain.repository.UserRepository = mock()
    private val settingsRepository: SettingsRepository = mock()
    private val teamRepository: TeamRepository = mock()
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        whenever(settingsRepository.getLanguage()).thenReturn(AppLanguage.English)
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
        val pgnMoves = listOf("e4", "e5", "Nf3")
        val savedStateHandle = SavedStateHandle(mapOf(
            "extra_is_guess_mode" to true,
            "extra_pgn_moves" to pgnMoves
        ))

        viewModel = ChessViewModel(chessRepository, userRepository, teamRepository, settingsRepository, savedStateHandle)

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
        val pgnMoves = listOf("e4", "e5", "Nf3")
        val savedStateHandle = SavedStateHandle(mapOf(
            "extra_is_guess_mode" to true,
            "extra_pgn_moves" to pgnMoves
        ))

        viewModel = ChessViewModel(chessRepository, userRepository, teamRepository, settingsRepository, savedStateHandle)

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
    fun `test elo calculation logic`() = runTest {
        val gameId = "game1"
        val snapshot = org.sergiomc.chess.domain.repository.GameSnapshot(
            gameId = gameId,
            gameCode = "CODE1",
            fen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR",
            status = "finished",
            turn = "white",
            winner = "white",
            pgnMoves = listOf("e4"),
            votes = emptyMap(),
            myVote = null,
            timeLeftSec = 0,
            players = mapOf("u1" to "WhitePlayer", "u2" to "BlackPlayer"),
            whitePlayerId = "u1",
            blackPlayerId = "u2",
            whiteTeamId = "t1",
            blackTeamId = "t2"
        )

        val whiteTeam = org.sergiomc.chess.domain.model.Team("t1", "Team White", 1200)
        val blackTeam = org.sergiomc.chess.domain.model.Team("t2", "Team Black", 1200)
        val whiteProfile = org.sergiomc.chess.domain.model.UserProfile("u1", "w@w.com", "White", "Player", elo = 1200)
        val blackProfile = org.sergiomc.chess.domain.model.UserProfile("u2", "b@b.com", "Black", "Player", elo = 1200)

        // We use a SharedFlow to simulate the game updates
        val gameFlow = kotlinx.coroutines.flow.MutableSharedFlow<Result<org.sergiomc.chess.domain.repository.GameSnapshot>>()
        whenever(chessRepository.getGameById(gameId)).thenReturn(gameFlow)
        
        whenever(teamRepository.getTeamById("t1")).thenReturn(Result.success(whiteTeam))
        whenever(teamRepository.getTeamById("t2")).thenReturn(Result.success(blackTeam))
        whenever(userRepository.loadProfile("u1")).thenReturn(Result.success(whiteProfile))
        whenever(userRepository.loadProfile("u2")).thenReturn(Result.success(blackProfile))

        viewModel = ChessViewModel(chessRepository, userRepository, teamRepository, settingsRepository, SavedStateHandle(mapOf("gameId" to gameId)))

        // Emit active game first
        gameFlow.emit(Result.success(snapshot.copy(status = "active")))
        // Then emit finished game to trigger ELO update
        gameFlow.emit(Result.success(snapshot))

        // Yield to allow the updateTeamElos launch to run
        kotlinx.coroutines.yield()

        // Expected ELO change:
        // k=40, expected = 0.5 (equal ratings)
        // newElo = 1200 + 40 * (1.0 - 0.5) = 1220 for white
        // newElo = 1200 + 40 * (0.0 - 0.5) = 1180 for black
        
        org.mockito.kotlin.verify(teamRepository).updateTeamElo("t1", 1220)
        org.mockito.kotlin.verify(teamRepository).updateTeamElo("t2", 1180)
        org.mockito.kotlin.verify(userRepository).updateUserElo("u1", 1220)
        org.mockito.kotlin.verify(userRepository).updateUserElo("u2", 1180)
        
        viewModel.clearViewModel() // Stop the timer loop
    }

    // Helper to use flow in tests
    private fun <T> flowOf(vararg values: T) = kotlinx.coroutines.flow.flow {
        for (v in values) emit(v)
    }
}
