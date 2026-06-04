package org.sergiomc.chess.presentation.viewmodel

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.atLeastOnce
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.domain.model.BoardUiSettings
import org.sergiomc.chess.domain.model.PgnMove
import org.sergiomc.chess.domain.repository.GuessFailedMoveEntry
import org.sergiomc.chess.data.repository.SettingsRepositoryImpl
import org.sergiomc.chess.data.StoriesRepository

@OptIn(ExperimentalCoroutinesApi::class)
class GuessFailedMoveBehaviorTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // A tiny in-test SharedPreferences fake sufficient for SettingsRepositoryImpl use here.
    class FakeSharedPreferences : SharedPreferences {
        private val map = mutableMapOf<String, String>()

        inner class E : SharedPreferences.Editor {
            private val edits = mutableMapOf<String, String?>()
            override fun putString(key: String?, value: String?): SharedPreferences.Editor {
                if (key != null) edits[key] = value
                return this
            }

            override fun apply() {
                System.err.println("DEBUG: Editor.apply() commits edits=$edits")
                for ((k, v) in edits) {
                    if (v == null) map.remove(k) else map[k] = v
                }
                edits.clear()
            }

            override fun commit(): Boolean {
                apply()
                return true
            }

            override fun clear(): SharedPreferences.Editor { edits.clear(); return this }
            override fun remove(key: String?): SharedPreferences.Editor { if (key != null) edits[key] = null; return this }
            // Unused methods for this test
            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = this
            override fun putInt(key: String?, value: Int): SharedPreferences.Editor = this
            override fun putLong(key: String?, value: Long): SharedPreferences.Editor = this
            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = this
            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = this
        }

        override fun edit(): SharedPreferences.Editor = E()
        override fun getAll(): MutableMap<String, *> = map
        override fun getString(key: String?, defValue: String?): String? = map[key] ?: defValue
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? = defValues
        override fun getInt(key: String?, defValue: Int): Int = defValue
        override fun getLong(key: String?, defValue: Long): Long = defValue
        override fun getFloat(key: String?, defValue: Float): Float = defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = defValue
        override fun contains(key: String?): Boolean = map.containsKey(key)
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    }

    @Test
    fun `saveGuessFailedMove does not duplicate entries`() {
        val prefs = FakeSharedPreferences()
        val ctx: Context = mock()
        whenever(ctx.getSharedPreferences(any(), any())).thenReturn(prefs)

        val firestore: FirebaseFirestore = mock()
        val auth: FirebaseAuth = mock()
        val repo = SettingsRepositoryImpl(ctx, firestore, auth)

        val entry = GuessFailedMoveEntry(
            moveIndex = 0,
            actualSan = "e3",
            expectedSan = "e4",
            evalText = "wrongEval",
            correctEvalText = "correctEval"
        )

        // no-op

        repo.clearGuessFailedMoves("game1")
        repo.saveGuessFailedMove("game1", entry)
        repo.saveGuessFailedMove("game1", entry) // duplicate attempt

        val saved = repo.getGuessFailedMoves("game1")
        // debug info removed
        assertEquals("Saved entries: $saved", 1, saved.size)
        assertEquals("Actual SAN mismatch", "e3", saved[0].actualSan)
    }

    @Test
    fun `ChessViewModel does not request correct-move evaluation when entry exists`() = runTest {
        val chessRepository: org.sergiomc.chess.domain.repository.ChessRepository = mock()
        val userRepository: org.sergiomc.chess.domain.repository.UserRepository = mock()
        val teamRepository: org.sergiomc.chess.domain.repository.TeamRepository = mock()
        val settingsRepository: org.sergiomc.chess.domain.repository.SettingsRepository = mock()
        val stockfishEngine: org.sergiomc.chess.domain.usecase.StockfishEngine = mock()
        val positionRepository: org.sergiomc.chess.domain.repository.PositionRepository = mock()
        val storiesRepository: StoriesRepository = mock()

        whenever(settingsRepository.getLanguage()).thenReturn(AppLanguage.English)
        whenever(settingsRepository.getBoardSettings()).thenReturn(BoardUiSettings(1.0f, "classic_white", "classic_black", "light", "dark", false))
        whenever(userRepository.getCurrentUser()).thenReturn(flowOf(null))

        // Provide an existing failed entry for moveIndex 0 and actualSan "e3"
        val existing = GuessFailedMoveEntry(0, "e3", "e4", "wrongEval", "correctEval")
        whenever(settingsRepository.getGuessFailedMoves("game1")).thenReturn(listOf(existing))
        whenever(settingsRepository.getSavedGuessGame()).thenReturn(null)

        val savedStateHandle = SavedStateHandle(mapOf(
            "extra_is_guess_mode" to true,
            "extra_pgn_moves" to listOf(PgnMove("e4"), PgnMove("e5")),
            "extra_game_id" to "game1"
        ))

        val viewModel = org.sergiomc.chess.presentation.viewmodel.ChessViewModel(
            chessRepository,
            userRepository,
            teamRepository,
            settingsRepository,
            stockfishEngine,
            positionRepository,
            storiesRepository,
            savedStateHandle
        )

        // Let initial evaluation settle
        runCurrent()
        advanceUntilIdle()

        // Simulate a wrong move: e2 (6,4) -> e3 (5,4)
        viewModel.onSquareClick(6, 4)
        viewModel.onSquareClick(5, 4)

        // Allow coroutines to run (requestEvaluation for wrong-move uses timeout 1000)
        runCurrent()
        advanceUntilIdle()

        // The ViewModel should NOT call stockfishEngine.getEvaluation for the correct-move (which uses timeout 600)
        verify(stockfishEngine, never()).getEvaluation(any(), eq(600))

        // And it should not attempt to save a duplicate entry when the entry already exists
        verify(settingsRepository, never()).saveGuessFailedMove(any(), any())

        // Ensure the ViewModel read the stored failed moves at least once
        verify(settingsRepository, atLeastOnce()).getGuessFailedMoves("game1")
    }
}

