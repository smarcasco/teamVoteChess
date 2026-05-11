package org.sergiomc.chess

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.google.firebase.FirebaseApp
import org.sergiomc.chess.ads.AdManager
import org.sergiomc.chess.domain.service.VersionCheckService
import dagger.hilt.android.AndroidEntryPoint
import org.sergiomc.chess.presentation.ui.screens.HomeScreen
import org.sergiomc.chess.presentation.ui.screens.LoginScreen
import org.sergiomc.chess.presentation.ui.theme.TeamVoteChessTheme
import org.sergiomc.chess.presentation.viewmodel.MainEvent
import org.sergiomc.chess.presentation.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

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
    @Inject
    lateinit var versionCheckService: VersionCheckService

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(this)
        
        enableEdgeToEdge()
        setContent {
            TeamVoteChessTheme {
                MainContent(
                    viewModel = viewModel,
                    versionCheckService = versionCheckService,
                    onNavigateToGame = { gameId, gameCode, team, isPremium, langCode ->
                        val intent = Intent(this@MainActivity, ChessActivity::class.java).apply {
                            putExtra(ChessActivity.EXTRA_GAME_ID, gameId)
                            putExtra(ChessActivity.EXTRA_GAME_CODE, gameCode)
                            putExtra(ChessActivity.EXTRA_PLAYER_TEAM, team)
                            putExtra(ChessActivity.EXTRA_LANGUAGE_CODE, langCode)
                            putExtra(ChessActivity.EXTRA_IS_PREMIUM, isPremium)
                        }
                        startActivity(intent)
                    }
                )
            }
        }
    }
}

@Composable
fun MainContent(
    viewModel: MainViewModel,
    versionCheckService: VersionCheckService,
    onNavigateToGame: (String, String, String, Boolean, String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val (showUpdateDialog, setShowUpdateDialog) = remember { mutableStateOf(false) }
    val (showError, setShowError) = remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        // Check version on app launch
        val result = versionCheckService.checkVersion()
        when (result) {
            is VersionCheckService.VersionCheckResult.UpdateRequired -> {
                setShowUpdateDialog(true)
            }
            is VersionCheckService.VersionCheckResult.Error -> {
                // Log error but don't block app if version check fails
                android.util.Log.e("VersionCheck", "Error checking version: ${result.message}")
            }
            is VersionCheckService.VersionCheckResult.UpToDate -> {
                // App is up to date, continue normally
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is MainEvent.NavigateToGame -> {
                    onNavigateToGame(
                        event.gameId,
                        event.gameCode ?: "",
                        event.team,
                        uiState.isTempPremiumActive,
                        uiState.language.code
                    )
                }
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        val currentScreen = if (uiState.currentUser == null) AppScreen.Login else AppScreen.Home
        val appLanguage = uiState.language

        when (currentScreen) {
            AppScreen.Login -> LoginScreen(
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
                userCoins = uiState.currentUser?.coins ?: 0,
                coinMovements = uiState.currentUser?.coinMovements ?: emptyList(),
                isTempPremiumActive = uiState.isTempPremiumActive,
                tempPremiumExpiryMs = uiState.tempPremiumExpiryMs,
                isCreatorUser = uiState.currentUser?.isCreator ?: false,
                isEloVisible = uiState.currentUser?.isEloVisible ?: false,
                isLoadingMyGames = uiState.isLoading,
                myGamesError = null,
                myParticipatedGames = uiState.participatedGames,
                openGames = uiState.openGames,
                isLoadingOpenGames = uiState.isLoading,
                onWatchAdClick = {
                    val activity = context as? android.app.Activity
                    if (activity != null) {
                        viewModel.watchAdForCoins(activity)
                    }
                },
                onBuyCoinsClick = { packId ->
                    val activity = context as? android.app.Activity
                    if (activity != null) {
                        viewModel.purchaseCoins(activity, packId)
                    }
                },
                onLoadGames = { /* ViewModel loads automatically */ },
                onCreateGameClick = { name, duration, bot, team, botLevel, restrictedTeamId, mode, maxMoves ->
                    viewModel.createGame(name, team, duration, bot, botLevel, restrictedTeamId, mode, maxMoves)
                },
                onFindGameClick = { code, team -> viewModel.joinGame(code, team) },
                onUpdateUserClick = { name, last, lang -> viewModel.updateProfile(name, last, lang) },
                onChangePasswordClick = { old, new, _ -> viewModel.changePassword(old, new) },
                onLogoutClick = { viewModel.logout() },
                onUpdateLastLogin = {
                    uiState.currentUser?.let { user ->
                        val now = java.util.Date()
                        if (viewModel.shouldUpdateLastLogin(user.lastLogin, now)) {
                            viewModel.updateLastLogin(user.uid)
                        }
                    }
                },
                onActivateTempPremium = { viewModel.activateTempPremium() },
                onUpgradeClick = { /* Handled via buy coins */ },
                myTeams = uiState.myTeams,
                publicTeams = uiState.publicTeams,
                onCreateTeam = { name, isPublic -> viewModel.createTeam(name, isPublic) },
                onJoinTeam = { team -> viewModel.joinTeam(team) },
                onLeaveTeam = { teamId -> viewModel.leaveTeam(teamId) },
                onDeleteTeam = { teamId -> viewModel.deleteTeam(teamId) },
                onInviteUser = { teamId, email -> viewModel.inviteUserToTeam(teamId, email) },
                onDeleteGame = { gameId -> viewModel.deleteGame(gameId) },
                teamInvitations = uiState.teamInvitations,
                onAcceptInvitation = { team -> viewModel.acceptTeamInvitation(team) },
                onRejectInvitation = { team -> viewModel.rejectTeamInvitation(team) },
                getTeamMembers = { teamId -> viewModel.getTeamMembers(teamId) },
                getTeamRequests = { teamId -> viewModel.getTeamRequests(teamId) },
                onApproveRequest = { teamId, request -> viewModel.approveTeamRequest(teamId, request) },
                onRejectRequest = { teamId, userId -> viewModel.rejectTeamRequest(teamId, userId) },
                getSavedGuessGame = { viewModel.getSavedGuessGame() },
                onClearSavedGuessGame = { viewModel.clearSavedGuessGame() },
                allUsers = uiState.allUsers,
                onUpdateKnowQuestions = { uid, checked -> viewModel.updateKnowQuestions(uid, checked) },
                onUpdateAnswerQuestions = { uid, checked -> viewModel.updateAnswerQuestions(uid, checked) },
                onUpdatePremiumStatus = { uid, isPremium -> viewModel.updatePremiumStatus(uid, isPremium) },
                onSubtractCoins = { amount, concept, onAccounted -> viewModel.subtractCoins(amount, concept, onAccounted) }
            )
        }

        // Dialog bloqueador para actualización obligatoria
        if (showUpdateDialog) {
            AlertDialog(
                onDismissRequest = { /* No permitir cerrar */ },
                title = { Text("Actualización Requerida") },
                text = { Text("Debes actualizar la aplicación a la versión más reciente para continuar usando VoteChess. Haz clic en 'Actualizar' para ir a la tienda.") },
                confirmButton = {
                    TextButton(onClick = {
                        versionCheckService.openPlayStore()
                        // Finalizar la app después de abrir la tienda
                        (context as? android.app.Activity)?.finish()
                    }) {
                        Text("Actualizar")
                    }
                },
                dismissButton = null // No permitir cancelar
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

        uiState.passwordResetEmail?.let { email ->
            AlertDialog(
                onDismissRequest = { viewModel.dismissPasswordResetDialog() },
                title = { Text(UiText.authBadCredentials(appLanguage)) },
                text = { Text(email) },
                confirmButton = {
                    TextButton(onClick = { viewModel.sendPasswordResetEmail(email) }) {
                        Text(UiText.resetPassword(appLanguage))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissPasswordResetDialog() }) {
                        Text(UiText.cancel(appLanguage))
                    }
                }
            )
        }
    }
}
