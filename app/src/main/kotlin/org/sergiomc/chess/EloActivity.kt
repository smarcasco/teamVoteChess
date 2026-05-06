package org.sergiomc.chess

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dagger.hilt.android.AndroidEntryPoint
import org.sergiomc.chess.presentation.ui.screens.EloScreen
import org.sergiomc.chess.presentation.ui.theme.TeamVoteChessTheme
import org.sergiomc.chess.presentation.viewmodel.EloViewModel

@AndroidEntryPoint
class EloActivity : ComponentActivity() {

    companion object {
        const val EXTRA_LANGUAGE_CODE = "language_code"
    }

    private val viewModel: EloViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val langCode = intent.getStringExtra(EXTRA_LANGUAGE_CODE) ?: AppLanguage.Spanish.code
        val uiLanguage = AppLanguage.fromCode(langCode)

        enableEdgeToEdge()
        setContent {
            TeamVoteChessTheme {
                val uiState by viewModel.uiState.collectAsState()
                EloScreen(
                    uiLanguage = uiLanguage,
                    entries = uiState.entries,
                    onBack = { finish() },
                    onAdd = { name, elo -> viewModel.addEntry(name, elo) },
                    onUpdate = { id, name, elo -> viewModel.updateEntry(id, name, elo) },
                    onDelete = { id -> viewModel.deleteEntry(id) }
                )
            }
        }
    }
}

