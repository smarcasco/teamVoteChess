package org.sergiomc.chess

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.firebase.ui.auth.AuthUI
import com.firebase.ui.auth.IdpResponse
import com.google.firebase.FirebaseApp
import dagger.hilt.android.AndroidEntryPoint
import org.sergiomc.chess.domain.model.MoveSelectionMode
import org.sergiomc.chess.notifications.DeviceTokenRegistrar
import org.sergiomc.chess.presentation.ui.screens.HomeScreen
import org.sergiomc.chess.presentation.ui.screens.LoginScreen
import org.sergiomc.chess.presentation.ui.theme.TeamVoteChessTheme
import org.sergiomc.chess.presentation.viewmodel.MainEvent
import org.sergiomc.chess.presentation.viewmodel.MainViewModel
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
        // If the activity was opened from a notification with a gameId, open the ChessActivity directly
        intent?.getStringExtra("gameId")?.let { incomingGameId ->
            if (incomingGameId.isNotBlank()) {
                Log.d("MainActivity", "Launched from notification, opening game=$incomingGameId")
                val launchIntent = Intent(this@MainActivity, ChessActivity::class.java).apply {
                    putExtra(ChessActivity.EXTRA_GAME_ID, incomingGameId)
                }
                startActivity(launchIntent)
            }
        }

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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Update stored intent
        setIntent(intent)
        intent.getStringExtra("gameId")?.let { incomingGameId ->
            if (incomingGameId.isNotBlank()) {
                Log.d("MainActivity", "onNewIntent: opening game=$incomingGameId")
                val launchIntent = Intent(this@MainActivity, ChessActivity::class.java).apply {
                    putExtra(ChessActivity.EXTRA_GAME_ID, incomingGameId)
                }
                startActivity(launchIntent)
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
    // State to show dialog when sign-in fails and offer retry
    val showSignInError = remember { mutableStateOf(false) }

    // ── Google Sign-In (FirebaseUI Auth) ─────────────────────────────────────
    val firebaseUiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        try {
            val response = IdpResponse.fromResultIntent(result.data)
            if (result.resultCode == Activity.RESULT_OK) {
                // FirebaseUI has already signed in the user with FirebaseAuth
                val auth = FirebaseAuth.getInstance()
                // Try to obtain the ID token from the provider response first
                val idToken = response?.idpToken
                if (idToken != null) {
                    viewModel.loginWithGoogle(idToken)
                } else {
                    // Fallback: request a fresh Firebase ID token from the signed-in user
                    auth.currentUser?.getIdToken(false)?.addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            val token = task.result?.token
                            if (token != null) viewModel.loginWithGoogle(token)
                        } else {
                            Log.e(tag, "Failed to get Firebase ID token", task.exception)
                        }
                    }
                }

                // Register device token for FCM if needed
                DeviceTokenRegistrar.register(context)
            } else {
                Log.e(tag, "FirebaseUI sign-in failed: ${response?.error}")
                showSignInError.value = true
            }
        } catch (e: Exception) {
            Log.e(tag, "Error handling FirebaseUI result", e)
            // Ensure UI doesn't crash; show sign-in error dialog so user can retry
            showSignInError.value = true
        }
    }

    // No legacy GoogleSignIn fallback: using One Tap + FirebaseAuth


    // Runtime permission request for Android 13+ (POST_NOTIFICATIONS)
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            // Register device token now that notifications are allowed
            DeviceTokenRegistrar.register(context)
        }
    }

    fun launchGoogleSignIn() {
        val providers = listOf(
            AuthUI.IdpConfig.GoogleBuilder().build()
        )

        val signInIntent = AuthUI.getInstance()
            .createSignInIntentBuilder()
            .setAvailableProviders(providers)
            .build()

        firebaseUiLauncher.launch(signInIntent)
    }


    // legacy fallback removed: we rely on One Tap + FirebaseAuth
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

    // Request notification permission and/or register token when user signs in
    LaunchedEffect(uiState.currentUser) {
        val userPresent = uiState.currentUser != null
        if (!userPresent) return@LaunchedEffect

        // On Android 13+ request POST_NOTIFICATIONS runtime permission
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val already = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (already) {
                DeviceTokenRegistrar.register(context)
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            // Older Android versions don't require runtime permission for notifications
            DeviceTokenRegistrar.register(context)
        }
    }

    // Dialogo de actualización forzada
    if (uiState.isUpdateRequired) {
        AlertDialog(
            onDismissRequest = { /* No cerrar si es forzosa */ },
            title = { Text(if (uiState.language == AppLanguage.Spanish) "Actualización obligatoria" else "Forced update") },
            text = { Text(if (uiState.language == AppLanguage.Spanish) "Hay una nueva versión disponible. Por favor, actualiza la app para continuar." else "A new version is available. Please update to continue.") },
            confirmButton = {
                TextButton(onClick = { viewModel.openPlayStore() }) {
                    Text(if (uiState.language == AppLanguage.Spanish) "Actualizar" else "Update")
                }
            }
        )
    }

    // Show an AlertDialog offering retry or legacy sign-in if One Tap failed
    if (showSignInError.value) {
        AlertDialog(
            onDismissRequest = { showSignInError.value = false },
            title = { Text(text = "Inicio de sesión con Google" ) },
            text = { Text(text = "No se pudo iniciar sesión con Google. ¿Quieres reintentar?" ) },
            confirmButton = {
                TextButton(onClick = {
                    showSignInError.value = false
                    launchGoogleSignIn()
                }) { Text(text = "Reintentar") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showSignInError.value = false
                }) { Text(text = "Cerrar") }
            }
        )
    }

    // Dialog for Email not verified
    if (uiState.emailNotVerified != null) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissEmailNotVerifiedDialog() },
            title = { Text(text = if (uiState.language == AppLanguage.Spanish) "Email no verificado" else "Email not verified") },
            text = { Text(text = if (uiState.language == AppLanguage.Spanish) "Por favor, verifica tu correo electrónico para continuar." else "Please verify your email to continue.") },
            confirmButton = {
                TextButton(onClick = { viewModel.resendVerificationEmail() }) {
                    Text(text = if (uiState.language == AppLanguage.Spanish) "Reenviar correo" else "Resend email")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissEmailNotVerifiedDialog() }) {
                    Text(text = "Cerrar")
                }
            }
        )
    }

    // Dialog for Password Reset
    if (uiState.passwordResetEmail != null) {
        // En este caso el backend ya envió el correo, solo notificamos
        AlertDialog(
            onDismissRequest = { viewModel.dismissPasswordResetDialog() },
            title = { Text(if (uiState.language == AppLanguage.Spanish) "Recuperación enviada" else "Recovery sent") },
            text = { Text(if (uiState.language == AppLanguage.Spanish) "Se ha enviado un correo para restablecer tu contraseña." else "An email has been sent to reset your password.") },
            confirmButton = {
                TextButton(onClick = { viewModel.dismissPasswordResetDialog() }) {
                    Text("OK")
                }
            }
        )
    }

    // Dialog for Register Success
    if (uiState.registerSuccess != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearRegisterSuccess() },
            title = { Text(if (uiState.language == AppLanguage.Spanish) "Registro completado" else "Registration successful") },
            text = { Text(text = uiState.registerSuccess!!) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearRegisterSuccess() }) {
                    Text("OK")
                }
            }
        )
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
                error = uiState.error,
                onLanguageChange = { viewModel.selectLanguage(it) },
                onLoginClick = { email, password -> viewModel.login(email, password) },
                onSendPasswordReset = { email -> viewModel.sendPasswordResetEmail(email) },
                onRegisterClick = { email, pass, name, last, lang ->
                    viewModel.register(email, pass, name, last, lang)
                },
                onGoogleSignInClick = { launchGoogleSignIn() },
                savedAccounts = viewModel.getSavedAccounts(),
                prefillEmail = uiState.pendingLoginEmail,
                onClearError = { 
                    viewModel.clearError() 
                    viewModel.clearPendingLoginEmail()
                }
            )

            AppScreen.Home -> {
                // Explicit handler typed to match HomeScreen's expected onCreateGameClick signature
                val createGameHandler: (String, Int, String?, String, Int?, String?, MoveSelectionMode, Int, Boolean, Boolean) -> Unit = { name, duration, bot, team, botLevel, restrictedTeamId, mode, maxMoves, noTimeLimit, blindMode ->
                    viewModel.createGame(name = name, team = team, voteDurationSec = duration, botTeam = bot, botLevel = botLevel, restrictedTeamId = restrictedTeamId, selectionMode = mode, maxMovesPerPlayer = maxMoves, noTimeLimit = noTimeLimit, blindMode = blindMode)
                }

                HomeScreen(
                viewModel = viewModel,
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
                // teacherEmail no existe en UserProfile, se usa teacherUid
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
                    val activity = context as? Activity
                    if (activity != null) {
                        viewModel.watchAdForCoins(activity)
                    }
                },
                onBuyCoinsClick = { packId ->
                    val activity = context as? Activity
                    if (activity != null) {
                        viewModel.purchaseCoins(activity, packId)
                    }
                },
                onLoadGames = { /* ViewModel loads automatically */ },
                onCreateGameClick = createGameHandler,
                onFindGameClick = { code, team -> viewModel.joinGame(code, team) },
                onUpdateUserClick = { name, last, lang, teacher -> 
                    viewModel.updateProfileAndTeacher(name, last, lang, teacher)
                },
                onFindTeacher = { email, callback -> viewModel.findTeacher(email) { success, msg, profile -> callback(success, msg, profile) } },
                onRemoveTeacher = { viewModel.setTeacher("") },
                onChangePasswordClick = { old, new, confirm -> viewModel.changePassword(old, new) },
                onSetTeacher = { teacherUid, callback -> viewModel.setTeacher(teacherUid, callback) },

                onLogoutClick = { viewModel.logout() },
                onSwitchAccount = { email -> viewModel.switchAccount(email) },
                savedAccounts = viewModel.getSavedAccounts(),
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
                onSetSelectedPositionId = { viewModel.setSelectedPositionId(it) },
                teacherEmail = uiState.allUsers.find { it.uid == uiState.currentUser?.teacherUid }?.email ?: uiState.currentUser?.teacherUid
                )
            }
        }
    }
}
