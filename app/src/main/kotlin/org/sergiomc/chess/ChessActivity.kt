package org.sergiomc.chess

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.lifecycle.lifecycleScope
import androidx.navigationevent.NavigationEvent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.sergiomc.chess.data.StoriesRepository
import org.sergiomc.chess.navigation.NavigationBus
import org.sergiomc.chess.navigation.NavigationBusEvent
import org.sergiomc.chess.presentation.ui.screens.ChessScreen
import org.sergiomc.chess.presentation.viewmodel.ChessViewModel
import javax.inject.Inject

@AndroidEntryPoint
class ChessActivity : ComponentActivity() {

    private val viewModel: ChessViewModel by viewModels()

    @Inject lateinit var storiesRepository: StoriesRepository
    companion object {
        const val EXTRA_LANGUAGE_CODE = "extra_language_code"
        const val EXTRA_GAME_ID = "extra_game_id"
        const val EXTRA_GAME_CODE = "extra_game_code"
        const val EXTRA_PLAYER_TEAM = "extra_player_team"
        const val EXTRA_IS_GUESS_MODE = "extra_is_guess_mode"
        const val EXTRA_PGN_MOVES = "extra_pgn_moves"

        const val EXTRA_GAME_TITLE = "extra_game_title"
        const val EXTRA_IS_PREMIUM = "extra_is_premium"
        const val EXTRA_IS_CREATOR = "extra_is_creator"
        const val EXTRA_GUESS_MODE_OPTION = "extra_guess_mode_option"

        // Position mode
        const val EXTRA_IS_POSITION_MODE = "extra_is_position_mode"
        const val EXTRA_POSITION_ID = "extra_position_id"
        const val EXTRA_POSITION_FEN = "extra_position_fen"
        const val EXTRA_POSITION_PLAYER = "extra_position_player"
        const val EXTRA_POSITION_NAME = "extra_position_name"
        const val EXTRA_POSITION_BOT_LEVEL = "extra_position_bot_level"
        const val EXTRA_POSITION_IS_CHESS960 = "extra_position_is_chess960"
        // Free play (local sandbox)
        const val EXTRA_IS_FREE_MODE = "extra_is_free_mode"
        const val EXTRA_STORY_ID = "extra_story_id"
        const val EXTRA_STORY_WHITE_NAME = "extra_story_white_name"
        const val EXTRA_STORY_BLACK_NAME = "extra_story_black_name"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val langCode = intent.getStringExtra(EXTRA_LANGUAGE_CODE) ?: "en"
        val isPremium = intent.getBooleanExtra(EXTRA_IS_PREMIUM, false)
        val uiLanguage = AppLanguage.fromCode(langCode)

        // If the Activity was started with Free Play extra, ensure the ViewModel
        // initializes Free Play mode even if SavedStateHandle didn't contain the extra.
        if (intent.getBooleanExtra(EXTRA_IS_FREE_MODE, false)) {
            viewModel.startFreeMode()
        }

        setContent {
            MaterialTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ChessScreen(
                        viewModel = viewModel,
                        uiLanguage = uiLanguage,
                        isPremium = isPremium,
                        onExit = { finish() },
                        onExitPositions = {
                            CoroutineScope(Dispatchers.Main).launch {
                                NavigationBus.sendEvent(NavigationBusEvent.OPEN_POSITIONS)
                            }
                            finish()
                        }
                    )
                }
            }
        }

                // If launched with a Story ID, fetch moves and start story playback
                val storyId = intent.getStringExtra(EXTRA_STORY_ID)
                if (!storyId.isNullOrBlank()) {
                    val storyWhiteName = intent.getStringExtra(EXTRA_STORY_WHITE_NAME) ?: ""
                    val storyBlackName = intent.getStringExtra(EXTRA_STORY_BLACK_NAME) ?: ""
                    val guessModeOption = intent.getStringExtra(EXTRA_GUESS_MODE_OPTION)
                    val isStoryCreator = intent.getBooleanExtra(EXTRA_IS_CREATOR, false)
                    // Mark story mode immediately so the UI hides chat/votes/members
                    // buttons before the async fetch completes.
                    viewModel.markStoryMode()
                    lifecycleScope.launch {
                        try {
                            val moves = storiesRepository.fetchStoryMoves(storyId)
                            if (moves.isNotEmpty()) {
                                viewModel.startStoryWithMoves(moves, uiLanguage, storyWhiteName, storyBlackName, storyId, isStoryCreator, guessModeOption)
                            }
                        } catch (_: Exception) {
                            // Ignore fetch errors; story playback is optional
                        }
                    }
                }
    }
}
