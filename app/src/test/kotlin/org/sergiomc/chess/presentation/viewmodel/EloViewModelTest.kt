package org.sergiomc.chess.presentation.viewmodel

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.sergiomc.chess.domain.model.EloEntry
import org.sergiomc.chess.domain.model.EloGroup
import org.sergiomc.chess.domain.repository.EloRepository

@OptIn(ExperimentalCoroutinesApi::class)
class EloViewModelTest {

    private val playersFlow = MutableSharedFlow<List<EloEntry>>(replay = 1)
    private val groupsFlow = MutableSharedFlow<List<EloGroup>>(replay = 1)

    private lateinit var repo: TestEloRepository

    @Before
    fun setUp() {
        // nothing here; individual tests configure dispatcher via runTest
    }

    @After
    fun tearDown() {
        // no-op
    }

    @Test
    fun `initialization collects players and groups and sorts them`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)

        repo = TestEloRepository(playersFlow, groupsFlow)

        // emit initial data before creating ViewModel
        playersFlow.tryEmit(
            listOf(
                EloEntry(id = "1", name = "A", elo = 1000, groupId = "g1", comment = ""),
                EloEntry(id = "2", name = "B", elo = 1200, groupId = "g1", comment = "")
            )
        )

        groupsFlow.tryEmit(
            listOf(
                EloGroup(id = "g1", groupName = "Group1", parentId = ""),
                EloGroup(id = "g2", groupName = "Sub", parentId = "g1"),
                EloGroup(id = "g3", groupName = "Other", parentId = "")
            )
        )

        val vm = EloViewModel(repo)

        // allow collectors and state updates to run
        advanceUntilIdle()

        val state = vm.uiState.value
        // players should be sorted by elo desc (1200 then 1000)
        assertEquals(2, state.players.size)
        assertEquals("B", state.players[0].name)
        assertEquals(false, state.isLoading)

        // groups should be ordered top-level then its subgroups
        assertEquals(3, state.groups.size)
        assertEquals("Group1", state.groups[0].groupName)
        assertEquals("Sub", state.groups[1].groupName)
        assertEquals("Other", state.groups[2].groupName)

        Dispatchers.resetMain()
    }

    @Test
    fun `addPlayer failure sets error in uiState`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)

        repo = TestEloRepository(playersFlow, groupsFlow)
        // make addPlayer return failure
        repo.addPlayerResult = Result.failure(Exception("add-failed"))

        val vm = EloViewModel(repo)

        vm.addPlayer(" john ", 900, "g1")

        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals("add-failed", state.error)

        // clear error
        vm.clearError()
        advanceUntilIdle()
        assertNull(vm.uiState.value.error)

        Dispatchers.resetMain()
    }

    @Test
    fun `updateGroup and deletePlayer call repository and handle failure`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)

        repo = TestEloRepository(playersFlow, groupsFlow)
        repo.updateGroupResult = Result.failure(Exception("update-group-failed"))
        repo.deletePlayerResult = Result.failure(Exception("delete-player-failed"))

        val vm = EloViewModel(repo)

        vm.updateGroup("g1", " grp ", "")
        vm.deletePlayer("p1")

        advanceUntilIdle()

        // after failures, uiState.error should reflect the last failure (deletePlayer)
        assertEquals("delete-player-failed", vm.uiState.value.error)

        Dispatchers.resetMain()
    }

    // Simple test implementation of EloRepository used by tests
    class TestEloRepository(
        private val playersFlow: MutableSharedFlow<List<EloEntry>>,
        private val groupsFlow: MutableSharedFlow<List<EloGroup>>
    ) : EloRepository {

        var addPlayerResult: Result<Unit> = Result.success(Unit)
        var updatePlayerResult: Result<Unit> = Result.success(Unit)
        var deletePlayerResult: Result<Unit> = Result.success(Unit)
        var addGroupResult: Result<EloGroup> = Result.success(EloGroup(id = "new", groupName = "NEW", parentId = ""))
        var updateGroupResult: Result<Unit> = Result.success(Unit)
        var deleteGroupResult: Result<Unit> = Result.success(Unit)

        var lastAddedName: String? = null

        override fun getPlayersFlow() = playersFlow
        override fun getGroupsFlow() = groupsFlow

        override suspend fun addPlayer(name: String, elo: Int, groupId: String, comment: String): Result<Unit> {
            lastAddedName = name
            return addPlayerResult
        }

        override suspend fun updatePlayer(entry: EloEntry): Result<Unit> {
            updatePlayerResult
            return updatePlayerResult
        }

        override suspend fun deletePlayer(id: String): Result<Unit> {
            return deletePlayerResult
        }

        override suspend fun addGroup(groupName: String, parentId: String): Result<EloGroup> {
            return addGroupResult
        }

        override suspend fun updateGroup(group: EloGroup): Result<Unit> {
            return updateGroupResult
        }

        override suspend fun deleteGroup(id: String): Result<Unit> {
            return deleteGroupResult
        }
    }
}

