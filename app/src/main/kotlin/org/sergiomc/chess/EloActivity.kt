package org.sergiomc.chess

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
                    uiState = uiState,
                    onBack = { finish() },
                    onAddPlayer = { name, elo, groupId, comment -> viewModel.addPlayer(name, elo, groupId, comment) },
                    onUpdatePlayer = { id, name, elo, groupId, comment -> viewModel.updatePlayer(id, name, elo, groupId, comment) },
                    onDeletePlayer = { id -> viewModel.deletePlayer(id) },
                    onAddGroup   = { groupName, parentId -> viewModel.addGroup(groupName, parentId) },
                    onUpdateGroup = { id, name, parentId -> viewModel.updateGroup(id, name, parentId) },
                    onDeleteGroup = { id -> viewModel.deleteGroup(id) }
                )

                uiState.error?.let { msg ->
                    AlertDialog(
                        onDismissRequest = { viewModel.clearError() },
                        text = { Text(msg) },
                        confirmButton = {
                            TextButton(onClick = { viewModel.clearError() }) { Text("OK") }
                        }
                    )
                }
            }
        }
    }
}
