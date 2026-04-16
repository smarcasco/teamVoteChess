package org.sergiomc.chess

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import org.sergiomc.chess.data.repository.ChessRepositoryImpl
import org.sergiomc.chess.presentation.ui.screens.ChessScreen
import org.sergiomc.chess.presentation.viewmodel.ChessViewModel

class ChessActivity : ComponentActivity() {
    companion object {
        const val EXTRA_LANGUAGE_CODE = "extra_language_code"
        const val EXTRA_GAME_ID = "extra_game_id"
        const val EXTRA_GAME_CODE = "extra_game_code"
        const val EXTRA_PLAYER_TEAM = "extra_player_team"
        const val EXTRA_IS_GUESS_MODE = "extra_is_guess_mode"
        const val EXTRA_PGN_MOVES = "extra_pgn_moves"
        const val EXTRA_IS_PREMIUM = "extra_is_premium"
        const val EXTRA_GUESS_MODE_OPTION = "extra_guess_mode_option"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val langCode = intent.getStringExtra(EXTRA_LANGUAGE_CODE) ?: "en"
        val gameId = intent.getStringExtra(EXTRA_GAME_ID) ?: ""
        val isPremium = intent.getBooleanExtra(EXTRA_IS_PREMIUM, false)
        val uiLanguage = AppLanguage.fromCode(langCode)

        // Manual DI for now
        val firestore = FirebaseFirestore.getInstance()
        val functions = FirebaseFunctions.getInstance("europe-west1")
        val chessRepository = ChessRepositoryImpl(firestore, functions)
        
        val viewModel = ChessViewModel(chessRepository, gameId, uiLanguage)

        setContent {
            MaterialTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ChessScreen(
                        viewModel = viewModel,
                        uiLanguage = uiLanguage,
                        isPremium = isPremium,
                        onExit = { finish() }
                    )
                }
            }
        }
    }
}
