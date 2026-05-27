package org.sergiomc.chess

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.FirebaseApp
import dagger.hilt.android.AndroidEntryPoint
import org.sergiomc.chess.presentation.ui.screens.HomeScreen
import org.sergiomc.chess.presentation.ui.screens.LoginScreen
import org.sergiomc.chess.presentation.ui.theme.TeamVoteChessTheme
import org.sergiomc.chess.presentation.viewmodel.MainEvent
import org.sergiomc.chess.presentation.viewmodel.MainViewModel
import org.sergiomc.chess.domain.model.MoveSelectionMode
import java.util.Date

enum class AppScreen {
    Login, Home
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onResume() {
        super.onResume()
        viewModel.checkDailySession()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(this)
        
        enableEdgeToEdge()
        setContent {
            TeamVoteChessTheme {
                MainContent(
                    viewModel = viewModel,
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
    onNavigateToGame: (String, String, String, Boolean, String) -> Unit
) {
    val tag = "MainActivity"
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    // ── Google Sign-In ──────────────────────────────────────────────────────
    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            val idToken = account?.idToken
            if (idToken != null) {
                viewModel.loginWithGoogle(idToken)
            } else {
                Log.e(tag, "Google Sign-In: idToken is null")
            }
        } catch (e: ApiException) {
            Log.e(tag, "Google Sign-In failed: ${e.statusCode}", e)
        }
    }

    fun launchGoogleSignIn() {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(context.getString(R.string.default_web_client_id))
            .requestEmail()
            .requestProfile()
            .build()
        val client = GoogleSignIn.getClient(context, gso)
        // Force account chooser on each sign-in
        client.signOut().addOnCompleteListener {
            googleSignInLauncher.launch(client.signInIntent)
        }
    }
    // ───────────────────────────────────────────────────────────────────────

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

    LaunchedEffect(uiState.isUpdateRequired) {
        if (uiState.isUpdateRequired) {
            Log.w(
                tag,
                "Forced update dialog visible: user=${uiState.currentUser?.uid ?: "unknown"}, installedVersion=${BuildConfig.VERSION_NAME}, minimumVersion=${uiState.minimumRequiredVersion ?: "unknown"}"
            )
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
                onGoogleSignInClick = { launchGoogleSignIn() },
                onClearError = { viewModel.clearError() }
            )

            AppScreen.Home -> {
                // Explicit handler typed to match HomeScreen's expected onCreateGameClick signature
                val createGameHandler: (String, Int, String?, String, Int?, String?, MoveSelectionMode, Int, Boolean, Boolean) -> Unit = { name, duration, bot, team, botLevel, restrictedTeamId, mode, maxMoves, noTimeLimit, blindMode ->
                    viewModel.createGame(name = name, team = team, voteDurationSec = duration, botTeam = bot, botLevel = botLevel, restrictedTeamId = restrictedTeamId, selectionMode = mode, maxMovesPerPlayer = maxMoves, noTimeLimit = noTimeLimit, blindMode = blindMode)
                }

                HomeScreen(
                uiLanguage = appLanguage,
                username = uiState.currentUser?.displayName ?: "",
                userEmail = uiState.currentUser?.email ?: "",
                userId = uiState.currentUser?.uid ?: "",
                initialName = uiState.currentUser?.name ?: "",
                initialLastName = uiState.currentUser?.lastName ?: "",
                initialLanguage = appLanguage,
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
                onCreateGameClick = createGameHandler,
                onFindGameClick = { code, team -> viewModel.joinGame(code, team) },
                onUpdateUserClick = { name, last, lang -> viewModel.updateProfile(name, last, lang) },
                onChangePasswordClick = { old, new, _ -> viewModel.changePassword(old, new) },
                onLogoutClick = { viewModel.logout() },
                onUpdateLastLogin = {
                    uiState.currentUser?.let { user ->
                        val now = Date()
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
                onInviteUser = { teamId, userProfile -> viewModel.inviteUserToTeam(teamId, userProfile) },
                onDeleteGame = { gameId -> viewModel.deleteGame(gameId) },
                onGetGameMembers = { gameId -> viewModel.getGameMembers(gameId) },
                teamInvitations = uiState.teamInvitations,
                sentInvitations = uiState.sentInvitations,
                onCancelInvitation = { teamId, userId -> viewModel.cancelSentInvitation(teamId, userId) },
                getTeamMembers = { teamId -> viewModel.getTeamMembers(teamId) },
                getTeamRequests = { teamId -> viewModel.getTeamRequests(teamId) },
                onRejectRequest = { teamId, userId -> viewModel.rejectTeamRequest(teamId, userId) },
                getSavedGuessGame = { viewModel.getSavedGuessGame() },
                onClearSavedGuessGame = { viewModel.clearSavedGuessGame() },
                getAllSavedGuessGames = { viewModel.getAllSavedGuessGames() },
                getAllPlayedGameIds = { viewModel.getAllPlayedGameIds() },
                selectedGuessResult = uiState.selectedGuessResult,
                onGameTitleSelected = { title -> viewModel.loadGuessResult(title) },
                allPlayedGuessGameIds = uiState.allPlayedGuessGameIds,
                onLoadAllGuessResultIds = { viewModel.loadAllGuessResultIds() },
                allUsers = uiState.allUsers,
                onUpdateKnowQuestions = { uid, checked -> viewModel.updateKnowQuestions(uid, checked) },
                onUpdateAnswerQuestions = { uid, checked -> viewModel.updateAnswerQuestions(uid, checked) },
                onAddCoinsToUser = { uid -> viewModel.addCoinsToUser(uid) },
                onSubtractCoins = { amount, concept, onAccounted -> viewModel.subtractCoins(amount, concept, onAccounted) },
                positions = uiState.positions,
                isLoadingPositions = uiState.isLoadingPositions,
                positionResults = uiState.positionResults,
                selectedPositionCategory = uiState.selectedPositionCategory,
                selectedPositionSubcategory = uiState.selectedPositionSubcategory,
                selectedPositionId = uiState.selectedPositionId,
                onSetSelectedPositionCategory = { viewModel.setSelectedPositionCategory(it) },
                onSetSelectedPositionSubcategory = { viewModel.setSelectedPositionSubcategory(it) },
                onSetSelectedPositionId = { viewModel.setSelectedPositionId(it) }
            )
            // Close the `when (currentScreen)` branches
        }

        // Dialog bloqueador para actualización obligatoria
        if (uiState.isUpdateRequired) {
            AlertDialog(
                onDismissRequest = { /* No permitir cerrar */ },
                title = { Text("Actualización Requerida") },
                text = { Text("Debes actualizar la aplicación a la versión más reciente para continuar usando VoteChess. Haz clic en 'Actualizar' para ir a la tienda.") },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.openPlayStore()
                        // Finalizar la app después de abrir la tienda
                        (context as? android.app.Activity)?.finish()
                    }) {
                        Text("Actualizar")
                    }
                },
                dismissButton = null // No permitir cancelar
            )
        }

        uiStatebl.error?.let { msg ->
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

        uiState.registerSuccess?.let { msg ->
            AlertDialog(
                onDismissRequest = { viewModel.clearRegisterSuccess() },
                title = { Text(UiText.registerSuccessTitle(appLanguage)) },
                text = { Text(msg) },
                confirmButton = {
                    TextButton(onClick = { viewModel.clearRegisterSuccess() }) {
                        Text("OK")
                    }
                }
            )
        }

        uiState.emailNotVerified?.let {
            AlertDialog(
                onDismissRequest = { viewModel.dismissEmailNotVerifiedDialog() },
                title = { Text(UiText.emailNotVerifiedTitle(appLanguage)) },
                text = { Text(UiText.emailNotVerified(appLanguage)) },
                confirmButton = {
                    TextButton(onClick = { viewModel.resendVerificationEmail() }) {
                        Text(UiText.resendVerification(appLanguage))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissEmailNotVerifiedDialog() }) {
                        Text(UiText.cancel(appLanguage))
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
