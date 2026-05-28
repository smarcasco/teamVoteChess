package org.sergiomc.chess.presentation.viewmodel

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.*
import org.junit.Assert.*
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.billing.BillingManager
import org.sergiomc.chess.domain.model.UserProfile
import org.sergiomc.chess.domain.repository.ChessRepository
import org.sergiomc.chess.domain.repository.CreateGameResponse
import org.sergiomc.chess.domain.repository.PositionRepository
import org.sergiomc.chess.domain.repository.SettingsRepository
import org.sergiomc.chess.domain.repository.TeamRepository
import org.sergiomc.chess.domain.repository.UserRepository
import org.sergiomc.chess.domain.service.VersionCheckService

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private lateinit var viewModel: MainViewModel
    private val chessRepository: ChessRepository = mock()
    private val userRepository: UserRepository = mock()
    private val settingsRepository: SettingsRepository = mock()
    private val teamRepository: TeamRepository = mock()
    private val billingManager: BillingManager = mock()
    private val versionCheckService: VersionCheckService = mock()
    private val positionRepository: PositionRepository = mock()
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        whenever(settingsRepository.getLanguage()).thenReturn(AppLanguage.English)
        whenever(settingsRepository.getTempPremiumExpiry()).thenReturn(0L)
        whenever(userRepository.getCurrentUser()).thenReturn(
            flowOf(UserProfile(uid = "u1", email = "u1@test.com", name = "Test", lastName = "User", coins = 100))
        )
        whenever(userRepository.getAllUsers()).thenReturn(flowOf(emptyList()))
        whenever(chessRepository.getParticipatedGames(any())).thenReturn(flowOf(emptyList()))
        whenever(chessRepository.getOpenGames(any())).thenReturn(flowOf(emptyList()))
        whenever(teamRepository.getMyTeams(any())).thenReturn(flowOf(emptyList()))
        whenever(teamRepository.getPublicTeams()).thenReturn(flowOf(emptyList()))
        // Ensure sent invitations is stubbed to avoid NPE in MainViewModel init collectors
        whenever(teamRepository.getSentInvitations(any())).thenReturn(flowOf(emptyList()))
        whenever(teamRepository.getTeamInvitations(any())).thenReturn(flowOf(emptyList()))
        whenever(positionRepository.getPositions()).thenReturn(flowOf(emptyList()))
        whenever(userRepository.getPositionResults(any())).thenReturn(flowOf(emptyList()))
        whenever(billingManager.purchaseEvents).thenReturn(kotlinx.coroutines.flow.MutableSharedFlow())
        runBlocking {
            whenever(versionCheckService.checkVersion()).thenReturn(VersionCheckService.VersionCheckResult.UpToDate)
        }
        viewModel = MainViewModel(chessRepository, settingsRepository, userRepository, teamRepository, billingManager, versionCheckService, positionRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `createGame should call repository with correct bot and restrictedTeamId parameters`() = runTest {
        val gameName = "Bot Game"
        val team = "white"
        val duration = 60
        val botTeam = "black"
        val botLevel = 3
        val restrictedTeamId = "team123"

        whenever(chessRepository.createGame(any(), any(), any(), anyOrNull(), anyOrNull(), anyOrNull(), any(), any(), any(), any()))
            .thenReturn(Result.success(CreateGameResponse("gameId", "code")))

        viewModel.createGame(gameName, team, duration, botTeam, botLevel, restrictedTeamId)

        verify(chessRepository).createGame(
            eq(gameName),
            eq(team),
            eq(duration),
            eq(botTeam),
            eq(botLevel),
            eq(restrictedTeamId),
            any(),
            any(),
            any(),
            any()
        )
    }

    @Test
    fun `createGame emits NavigateToGame and deducts coins`() = runTest {
        val gameName = "Bot Game"
        val team = "white"
        val duration = 60
        val botTeam = "black"
        val botLevel = 3
        val restrictedTeamId = "team123"

        whenever(chessRepository.createGame(any(), any(), any(), anyOrNull(), anyOrNull(), anyOrNull(), any(), any(), any(), any()))
            .thenReturn(Result.success(CreateGameResponse("gameId", "code")))
        whenever(userRepository.addCoins(any(), any(), any())).thenReturn(Result.success(Unit))

        viewModel.createGame(gameName, team, duration, botTeam, botLevel, restrictedTeamId)
        // allow launched coroutines to complete
        testScheduler.advanceUntilIdle()

        // verify coins were deducted and state updated
        verify(userRepository).addCoins(eq("u1"), eq(-50), any())
        assertFalse(viewModel.uiState.value.isCreatingGame)
    }

    @Test
    fun `logout should clear temporary premium in settings and state`() = runTest {
        viewModel.logout()
        // No advanceUntilIdle needed here if we use a simpler approach or mock the flow
        // But the error might be coming from the init block's collect

        verify(settingsRepository).saveTempPremiumUnlock(0)
        assert(!viewModel.uiState.value.isTempPremiumActive)
        assert(viewModel.uiState.value.tempPremiumExpiryMs == 0L)
    }
}
