package org.sergiomc.chess

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.google.firebase.FirebaseApp
import dagger.hilt.android.AndroidEntryPoint
import org.sergiomc.chess.presentation.ui.screens.ChangePasswordDialog
import org.sergiomc.chess.presentation.ui.screens.HomeScreen
import org.sergiomc.chess.presentation.ui.screens.LoginScreen
import org.sergiomc.chess.presentation.ui.screens.ModifyUserDialog
import org.sergiomc.chess.presentation.ui.theme.TeamVoteChessTheme
import org.sergiomc.chess.presentation.viewmodel.MainEvent
import org.sergiomc.chess.presentation.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppScreen {
    Login, Home
}

fun formatGameDate(uiLanguage: AppLanguage, timestampMs: Long): String {
    if (timestampMs <= 0L) return "-"
    val pattern = if (uiLanguage == AppLanguage.Spanish) "dd/MM/yyyy HH:mm" else "yyyy-MM-dd HH:mm"
    val locale =
        if (uiLanguage == AppLanguage.Spanish) Locale.forLanguageTag("es-ES") else Locale.US
    return SimpleDateFormat(pattern, locale).format(Date(timestampMs))
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(this)
        
        enableEdgeToEdge()
        setContent {
            TeamVoteChessTheme {
                val uiState by viewModel.uiState.collectAsState()
                val currentScreen = if (uiState.currentUser == null) AppScreen.Login else AppScreen.Home
                val appLanguage = uiState.language

                LaunchedEffect(Unit) {
                    viewModel.events.collect { event ->
                        when (event) {
                            is MainEvent.NavigateToGame -> {
                                val intent = Intent(this@MainActivity, ChessActivity::class.java).apply {
                                    putExtra(ChessActivity.EXTRA_GAME_ID, event.gameId)
                                    putExtra(ChessActivity.EXTRA_GAME_CODE, event.gameCode)
                                    putExtra(ChessActivity.EXTRA_PLAYER_TEAM, event.team)
                                    putExtra(ChessActivity.EXTRA_LANGUAGE_CODE, uiState.language.code)
                                    putExtra(ChessActivity.EXTRA_IS_PREMIUM, uiState.currentUser?.isPremium ?: false)
                                }
                                startActivity(intent)
                            }
                        }
                    }
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    when (currentScreen) {
                        AppScreen.Login -> LoginScreen(
                            modifier = Modifier.padding(innerPadding),
                            currentLanguage = appLanguage,
                            isLoading = uiState.isLoading,
                            onLanguageChange = { viewModel.selectLanguage(it) },
                            onLoginClick = { email, password -> viewModel.login(email, password) },
                            onRegisterClick = { email, pass, name, last, lang -> 
                                viewModel.register(email, pass, name, last, lang) 
                            },
                            onClearError = { viewModel.clearError() }
                        )

                        AppScreen.Home -> HomeScreen(
                            modifier = Modifier.padding(innerPadding),
                            uiLanguage = appLanguage,
                            username = uiState.currentUser?.displayName ?: "",
                            userEmail = uiState.currentUser?.email ?: "",
                            initialName = uiState.currentUser?.name ?: "",
                            initialLastName = uiState.currentUser?.lastName ?: "",
                            initialLanguage = appLanguage,
                            isCreatingGame = uiState.isCreatingGame,
                            isJoiningGame = uiState.isJoiningGame,
                            isUpdatingUser = uiState.isUpdatingUser,
                            isChangingPassword = uiState.isChangingPassword,
                            isPremiumUser = uiState.currentUser?.isPremium ?: false,
                            isLoadingMyGames = uiState.isLoading,
                            myGamesError = null,
                            myParticipatedGames = uiState.participatedGames,
                            openGames = uiState.openGames,
                            isLoadingOpenGames = uiState.isLoading,
                            onLoadGames = { /* ViewModel loads automatically */ },
                            onCreateGameClick = { team, duration, bot, name -> 
                                viewModel.createGame(name, team, duration, bot)
                            },
                            onFindGameClick = { code, team -> viewModel.joinGame(code, team) },
                            onUpdateUserClick = { name, last, lang -> viewModel.updateProfile(name, last, lang) },
                            onChangePasswordClick = { old, new, _ -> viewModel.changePassword(old, new) },
                            onLogoutClick = { viewModel.logout() }
                        )
                    }

                    uiState.error?.let { msg ->
                        AlertDialog(
                            onDismissRequest = { viewModel.clearError() },
                            title = { Text(UiText.attention(appLanguage)) },
                            text = { Text(msg) },
                            confirmButton = {
                                TextButton(onClick = { viewModel.clearError() }) {
                                    Text("OK")
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
