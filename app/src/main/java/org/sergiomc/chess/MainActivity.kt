package org.sergiomc.chess

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.launch
import org.sergiomc.chess.ui.theme.TeamVoteChessTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppScreen {
    Login, Home
}

enum class AuthFlow {
    Login, Register, Anonymous
}

private const val PREFS_NAME = "votechess_prefs"

private fun mapAuthErrorMessage(exception: Exception?, flow: AuthFlow, language: AppLanguage): String {
    val message = exception?.message ?: "Unknown error"
    return when {
        message.contains("INVALID_LOGIN_CREDENTIALS") -> UiText.authInvalidCredentials(language)
        message.contains("email address is already in use") -> UiText.authEmailInUse(language)
        message.contains("badly formatted") -> UiText.authInvalidEmail(language)
        message.contains("network error") -> UiText.authNetworkError(language)
        else -> {
            if (flow == AuthFlow.Login) UiText.authLoginError(language)
            else UiText.authRegisterError(language)
        }
    }
}

private fun isWrongPasswordError(exception: Exception?): Boolean {
    val message = exception?.message ?: ""
    return message.contains("INVALID_LOGIN_CREDENTIALS") ||
            message.contains("wrong-password") ||
            message.contains("WRONG_PASSWORD")
}

private fun mapJoinGameErrorMessage(exception: Exception?, language: AppLanguage): String {
    val message = exception?.message ?: ""
    return when {
        message.contains("Game not found") -> UiText.joinGameNotFound(language)
        message.contains("Game is not active") -> UiText.joinGameNotActive(language)
        message.contains("Player already in game") -> UiText.joinGameAlreadyIn(language)
        message.contains("unauthenticated") -> UiText.joinGameAuthRequired(language)
        message.contains("Team full") -> UiText.joinGameTeamFull(language)
        message.contains("User is banned") -> "Usuario baneado"
        message.contains("Game code is required") -> UiText.joinGameNeedCode(language)
        message.contains("Invalid team") -> "Equipo inválido"
        else -> UiText.joinGameError(language)
    }
}

private fun createGameDebugInfo(exception: Exception?): String {
    val message = exception?.message ?: "Unknown"
    return if (message.length > 50) {
        message.take(50) + "..."
    } else {
        message
    }
}

private fun isDebuggableApp(context: Context): Boolean {
    return (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
}

private data class UserProfile(
    val name: String,
    val lastName: String,
    val isPremium: Boolean = false
)

data class ParticipatedGameItem(
    val gameId: String,
    val gameCode: String,
    val gameName: String,
    val timestampMs: Long,
    val result: String,
    val isActive: Boolean,
    val createdBy: String? = null
)

private data class OpenGameItem(
    val gameId: String,
    val gameCode: String,
    val gameName: String,
    val botTeam: String?
)

private fun formatGameDate(uiLanguage: AppLanguage, timestampMs: Long): String {
    if (timestampMs <= 0L) return "-"
    val pattern = if (uiLanguage == AppLanguage.Spanish) "dd/MM/yyyy HH:mm" else "yyyy-MM-dd HH:mm"
    val locale =
        if (uiLanguage == AppLanguage.Spanish) Locale.forLanguageTag("es-ES") else Locale.US
    return SimpleDateFormat(pattern, locale).format(Date(timestampMs))
}

private fun displayNameFor(profile: UserProfile, email: String): String {
    val fullName = listOf(profile.name.trim(), profile.lastName.trim())
        .filter { it.isNotBlank() }
        .joinToString(" ")
    return fullName.ifBlank { email }
}

private fun saveUserProfile(
    firestore: FirebaseFirestore,
    uid: String,
    email: String,
    profile: UserProfile,
    onDone: (Boolean) -> Unit
) {
    firestore.collection("users").document(uid)
        .set(
            mapOf(
                "email" to email,
                "name" to profile.name.trim(),
                "lastName" to profile.lastName.trim(),
                "isPremium" to profile.isPremium,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        .addOnSuccessListener { onDone(true) }
        .addOnFailureListener { onDone(false) }
}

private fun loadUserProfile(
    firestore: FirebaseFirestore,
    uid: String,
    fallbackLanguage: AppLanguage,
    onLoaded: (UserProfile) -> Unit
) {
    firestore.collection("users").document(uid).get()
        .addOnSuccessListener { snap ->
            onLoaded(
                UserProfile(
                    name = snap.getString("name").orEmpty(),
                    lastName = snap.getString("lastName").orEmpty(),
                    isPremium = snap.getBoolean("isPremium") ?: false
                )
            )
        }
        .addOnFailureListener {
            onLoaded(UserProfile("", ""))
        }
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(this)
        val auth = FirebaseAuth.getInstance()
        val firestore = FirebaseFirestore.getInstance()
        val functions = FirebaseFunctions.getInstance()

        enableEdgeToEdge()
        setContent {
            TeamVoteChessTheme {
                var currentScreen by remember { mutableStateOf(AppScreen.Login) }
                var appLanguage by remember { mutableStateOf(AppLanguage.getLastLanguage(this)) }
                var authErrorMessage by remember { mutableStateOf<String?>(null) }
                var loggedUsername by remember { mutableStateOf("") }
                var loggedUserEmail by remember { mutableStateOf("") }
                var profileName by remember { mutableStateOf("") }
                var profileLastName by remember { mutableStateOf("") }
                var isPremiumUser by remember { mutableStateOf(false) }

                var isCreatingGame by remember { mutableStateOf(false) }
                var isJoiningGame by remember { mutableStateOf(false) }
                var isUpdatingUser by remember { mutableStateOf(false) }
                var isChangingPassword by remember { mutableStateOf(false) }

                val myParticipatedGames = remember { mutableStateListOf<ParticipatedGameItem>() }
                var isLoadingMyGames by remember { mutableStateOf(false) }
                var myGamesError by remember { mutableStateOf<String?>(null) }

                fun loadMyParticipatedGames() {
                    val uid = auth.currentUser?.uid ?: return
                    isLoadingMyGames = true
                    myGamesError = null
                    firestore.collection("gamePlayers")
                        .whereEqualTo("userId", uid)
                        .get()
                        .addOnSuccessListener { querySnapshot ->
                            val gameIds = querySnapshot.documents.mapNotNull { it.getString("gameId") }
                            if (gameIds.isEmpty()) {
                                myParticipatedGames.clear()
                                isLoadingMyGames = false
                                return@addOnSuccessListener
                            }

                            firestore.collection("games")
                                .whereIn("__name__", gameIds.take(10))
                                .get()
                                .addOnSuccessListener { gamesSnap ->
                                    val items = gamesSnap.documents.map { doc ->
                                        val gameId = doc.id
                                        val gameCode = doc.getString("gameCode") ?: ""
                                        val gameName = doc.getString("gameName") ?: ""
                                        val status = doc.getString("status") ?: "active"
                                        val winner = doc.getString("winner") ?: ""
                                        val createdBy = doc.getString("createdBy")

                                        val result = if (status == "completed") {
                                            when (winner) {
                                                "white" -> "1-0"
                                                "black" -> "0-1"
                                                "draw" -> "1/2-1/2"
                                                else -> "0-0"
                                            }
                                        } else {
                                            "..."
                                        }

                                        val timestampMs = try {
                                            doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L
                                        } catch (e: Exception) {
                                            0L
                                        }

                                        ParticipatedGameItem(
                                            gameId = gameId,
                                            gameCode = gameCode,
                                            gameName = gameName,
                                            timestampMs = timestampMs,
                                            result = result,
                                            isActive = status == "active",
                                            createdBy = createdBy
                                        )
                                    }.sortedByDescending { it.timestampMs }

                                    myParticipatedGames.clear()
                                    myParticipatedGames.addAll(items)
                                    isLoadingMyGames = false
                                }
                                .addOnFailureListener {
                                    isLoadingMyGames = false
                                    myGamesError = "Error loading games"
                                }
                        }
                        .addOnFailureListener {
                            isLoadingMyGames = false
                            myGamesError = "Error loading participations"
                        }
                }

                LaunchedEffect(Unit) {
                    val currentUser = auth.currentUser
                    if (currentUser != null) {
                        loggedUserEmail = currentUser.email ?: ""
                        appLanguage = AppLanguage.getLanguageForUser(this@MainActivity, loggedUserEmail) ?: AppLanguage.getLastLanguage(this@MainActivity)
                        loadUserProfile(firestore, currentUser.uid, appLanguage) { profile ->
                            profileName = profile.name
                            profileLastName = profile.lastName
                            isPremiumUser = profile.isPremium
                            loggedUsername = displayNameFor(profile, loggedUserEmail)
                            currentScreen = AppScreen.Home
                        }
                    }
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    when (currentScreen) {
                        AppScreen.Login -> LoginScreen(
                            modifier = Modifier.padding(innerPadding),
                            currentLanguage = appLanguage,
                            onLanguageChange = {
                                appLanguage = it
                                AppLanguage.saveLastLanguage(this@MainActivity, it)
                            },
                            onLoginClick = { email, password ->
                                authErrorMessage = null
                                auth.signInWithEmailAndPassword(email, password)
                                    .addOnCompleteListener(this@MainActivity) { task ->
                                        if (task.isSuccessful) {
                                            loggedUserEmail = auth.currentUser?.email ?: email
                                            appLanguage = AppLanguage.getLanguageForUser(
                                                this@MainActivity,
                                                loggedUserEmail
                                            ) ?: appLanguage
                                            AppLanguage.saveLastLanguage(this@MainActivity, appLanguage)
                                            val uid = auth.currentUser?.uid
                                            if (uid != null) {
                                                loadUserProfile(
                                                    firestore,
                                                    uid,
                                                    appLanguage
                                                ) { profile ->
                                                    profileName = profile.name
                                                    profileLastName = profile.lastName
                                                    isPremiumUser = profile.isPremium
                                                    loggedUsername =
                                                        displayNameFor(profile, loggedUserEmail)
                                                    currentScreen = AppScreen.Home
                                                }
                                            }
                                        } else {
                                            authErrorMessage = mapAuthErrorMessage(
                                                task.exception,
                                                AuthFlow.Login,
                                                appLanguage
                                            )
                                        }
                                    }
                            },
                            onAnonymousLoginClick = {
                                authErrorMessage = null
                                auth.signInAnonymously()
                                    .addOnCompleteListener(this@MainActivity) { task ->
                                        if (task.isSuccessful) {
                                            loggedUsername = "Anonymous"
                                            loggedUserEmail = "anonymous@votechess.com"
                                            profileName = "Anonymous"
                                            profileLastName = ""
                                            currentScreen = AppScreen.Home
                                        } else {
                                            authErrorMessage = "Anonymous login failed"
                                        }
                                    }
                            },
                            onRegisterClick = { email, registerPassword, name, lastName, registerLanguage ->
                                val normalizedEmail = email.trim()
                                auth.createUserWithEmailAndPassword(
                                    normalizedEmail,
                                    registerPassword
                                )
                                    .addOnCompleteListener(this@MainActivity) { task ->
                                        if (task.isSuccessful) {
                                            authErrorMessage = null
                                            appLanguage = registerLanguage
                                            AppLanguage.saveLanguageForUser(
                                                this@MainActivity,
                                                normalizedEmail,
                                                registerLanguage
                                            )
                                            AppLanguage.saveLastLanguage(this@MainActivity, registerLanguage)
                                            loggedUserEmail =
                                                auth.currentUser?.email ?: normalizedEmail
                                            val uid = auth.currentUser?.uid
                                            val newProfile =
                                                UserProfile(name, lastName)
                                            profileName = name
                                            profileLastName = lastName
                                            loggedUsername =
                                                displayNameFor(newProfile, loggedUserEmail)

                                            if (!uid.isNullOrBlank()) {
                                                auth.currentUser?.updateProfile(
                                                    UserProfileChangeRequest.Builder()
                                                        .setDisplayName(loggedUsername)
                                                        .build()
                                                )
                                                saveUserProfile(
                                                    firestore = firestore,
                                                    uid = uid,
                                                    email = loggedUserEmail,
                                                    profile = newProfile,
                                                    onDone = { ok ->
                                                        if (!ok) {
                                                            Log.w(
                                                                "VoteChess",
                                                                "Could not save profile during registration"
                                                            )
                                                        }
                                                    }
                                                )
                                            }
                                            currentScreen = AppScreen.Home
                                        } else {
                                            authErrorMessage = mapAuthErrorMessage(
                                                task.exception,
                                                AuthFlow.Register,
                                                appLanguage
                                            )
                                        }
                                    }
                            },
                            onClearError = { authErrorMessage = null }
                        )

                        AppScreen.Home -> HomeScreen(
                            modifier = Modifier.padding(innerPadding),
                            uiLanguage = appLanguage,
                            username = loggedUsername,
                            userEmail = loggedUserEmail,
                            initialName = profileName,
                            initialLastName = profileLastName,
                            initialLanguage = appLanguage,
                            isCreatingGame = isCreatingGame,
                            isJoiningGame = isJoiningGame,
                            isUpdatingUser = isUpdatingUser,
                            isChangingPassword = isChangingPassword,
                            isPremiumUser = isPremiumUser,
                            isLoadingMyGames = isLoadingMyGames,
                            myGamesError = myGamesError,
                            myParticipatedGames = myParticipatedGames,
                            onLoadMyGames = { loadMyParticipatedGames() },
                            onCreateGameClick = { requestedTeam, voteDurationSec, botTeam, gameName ->
                                if (isCreatingGame || isJoiningGame) return@HomeScreen
                                if (!isPremiumUser) {
                                    val activeCreatedCount =
                                        myParticipatedGames.count { it.isActive && it.createdBy == auth.currentUser?.uid }
                                    if (activeCreatedCount >= 3) {
                                        authErrorMessage =
                                            UiText.premiumLimitOnlineGames(appLanguage)
                                        return@HomeScreen
                                    }
                                }
                                isCreatingGame = true
                                val params = mutableMapOf<String, Any>(
                                    "team" to requestedTeam,
                                    "voteDurationSec" to voteDurationSec
                                )
                                if (botTeam != null) params["botTeam"] = botTeam
                                if (gameName.isNotBlank()) params["gameName"] = gameName
                                functions
                                    .getHttpsCallable("createGame")
                                    .call(params)
                                    .addOnSuccessListener(this@MainActivity) { result ->
                                        isCreatingGame = false
                                        val data = result.data as? Map<*, *>
                                        val gameId = data?.get("gameId") as? String
                                        val gameCode = data?.get("gameCode") as? String

                                        if (gameId.isNullOrBlank()) {
                                            authErrorMessage = UiText.createGameError(appLanguage)
                                            return@addOnSuccessListener
                                        }

                                        val intent =
                                            Intent(this@MainActivity, ChessActivity::class.java)
                                        intent.putExtra(
                                            ChessActivity.EXTRA_LANGUAGE_CODE,
                                            appLanguage.code
                                        )
                                        intent.putExtra(ChessActivity.EXTRA_GAME_ID, gameId)
                                        intent.putExtra(
                                            ChessActivity.EXTRA_PLAYER_TEAM,
                                            requestedTeam
                                        )
                                        intent.putExtra(
                                            ChessActivity.EXTRA_IS_PREMIUM,
                                            isPremiumUser
                                        )
                                        if (!gameCode.isNullOrBlank()) {
                                            intent.putExtra(ChessActivity.EXTRA_GAME_CODE, gameCode)
                                        }
                                        startActivity(intent)
                                    }
                                    .addOnFailureListener(this@MainActivity) {
                                        Log.e(
                                            "VoteChess",
                                            "createGame failed: ${createGameDebugInfo(it)}",
                                            it
                                        )
                                        isCreatingGame = false
                                        authErrorMessage = if (isDebuggableApp(this@MainActivity)) {
                                            "${UiText.createGameError(appLanguage)} (${
                                                createGameDebugInfo(
                                                    it
                                                )
                                            })"
                                        } else {
                                            UiText.createGameError(appLanguage)
                                        }
                                    }
                            },
                            onFindGameClick = { rawCode, requestedTeam ->
                                if (isCreatingGame || isJoiningGame) return@HomeScreen
                                val gameCode = rawCode.trim().uppercase()
                                val team = requestedTeam.lowercase()
                                if (gameCode.isBlank()) {
                                    authErrorMessage = UiText.joinGameNeedCode(appLanguage)
                                    return@HomeScreen
                                }

                                isJoiningGame = true
                                functions
                                    .getHttpsCallable("joinGameByCode")
                                    .call(
                                        mapOf(
                                            "gameCode" to gameCode,
                                            "team" to team
                                        )
                                    )
                                    .addOnSuccessListener(this@MainActivity) { result ->
                                        isJoiningGame = false
                                        val data = result.data as? Map<*, *>
                                        val gameId = data?.get("gameId") as? String
                                        val joinedTeam =
                                            (data?.get("playerTeam") as? String)?.lowercase()

                                        if (gameId.isNullOrBlank()) {
                                            authErrorMessage = UiText.joinGameError(appLanguage)
                                            return@addOnSuccessListener
                                        }

                                        val intent =
                                            Intent(this@MainActivity, ChessActivity::class.java)
                                        intent.putExtra(
                                            ChessActivity.EXTRA_LANGUAGE_CODE,
                                            appLanguage.code
                                        )
                                        intent.putExtra(ChessActivity.EXTRA_GAME_ID, gameId)
                                        intent.putExtra(ChessActivity.EXTRA_GAME_CODE, gameCode)
                                        intent.putExtra(
                                            ChessActivity.EXTRA_PLAYER_TEAM,
                                            joinedTeam ?: team
                                        )
                                        intent.putExtra(
                                            ChessActivity.EXTRA_IS_PREMIUM,
                                            isPremiumUser
                                        )
                                        startActivity(intent)
                                    }
                                    .addOnFailureListener(this@MainActivity) { exception ->
                                        isJoiningGame = false
                                        authErrorMessage =
                                            mapJoinGameErrorMessage(exception, appLanguage)
                                    }
                            },
                            onUpdateUserClick = { name, lastName, language ->
                                val currentUser = auth.currentUser
                                val uid = currentUser?.uid
                                val email = currentUser?.email.orEmpty()

                                if (uid.isNullOrBlank() || email.isBlank()) {
                                    authErrorMessage = UiText.joinGameAuthRequired(appLanguage)
                                    return@HomeScreen
                                }

                                isUpdatingUser = true
                                val updatedProfile = UserProfile(name, lastName)
                                val displayName = displayNameFor(updatedProfile, email)

                                saveUserProfile(
                                    firestore = firestore,
                                    uid = uid,
                                    email = email,
                                    profile = updatedProfile
                                ) { saveOk ->
                                    if (!saveOk) {
                                        isUpdatingUser = false
                                        authErrorMessage = UiText.userUpdateError(appLanguage)
                                        return@saveUserProfile
                                    }

                                    currentUser.updateProfile(
                                        UserProfileChangeRequest.Builder()
                                            .setDisplayName(displayName)
                                            .build()
                                    ).addOnCompleteListener(this@MainActivity) { profileTask ->
                                        if (!profileTask.isSuccessful) {
                                            isUpdatingUser = false
                                            authErrorMessage = UiText.userUpdateError(appLanguage)
                                            return@addOnCompleteListener
                                        }

                                        val finish = {
                                            profileName = name
                                            profileLastName = lastName
                                            appLanguage = language
                                            loggedUserEmail = email
                                            loggedUsername = displayName
                                            AppLanguage.saveLanguageForUser(this@MainActivity, email, language)
                                            AppLanguage.saveLastLanguage(this@MainActivity, language)
                                            isUpdatingUser = false
                                            authErrorMessage = UiText.userUpdateSuccess(language)
                                        }
                                        finish()
                                    }
                                }
                            },
                            onChangePasswordClick = { oldPass, newPass, confirmPass ->
                                if (newPass != confirmPass) {
                                    authErrorMessage = UiText.authPasswordsNoMatch(appLanguage)
                                    return@HomeScreen
                                }
                                if (newPass.length < 6) {
                                    authErrorMessage = UiText.authPasswordTooShort(appLanguage)
                                    return@HomeScreen
                                }
                                isChangingPassword = true
                                val user = auth.currentUser
                                if (user == null || user.email == null) {
                                    isChangingPassword = false
                                    return@HomeScreen
                                }
                                val credential = com.google.firebase.auth.EmailAuthProvider.getCredential(
                                    user.email!!,
                                    oldPass
                                )
                                user.reauthenticate(credential).addOnCompleteListener { reauth ->
                                    if (reauth.isSuccessful) {
                                        user.updatePassword(newPass).addOnCompleteListener { update ->
                                            isChangingPassword = false
                                            if (update.isSuccessful) {
                                                authErrorMessage = UiText.authPasswordChanged(appLanguage)
                                            } else {
                                                authErrorMessage = UiText.authPasswordChangeError(appLanguage)
                                            }
                                        }
                                    } else {
                                        isChangingPassword = false
                                        authErrorMessage = if (isWrongPasswordError(reauth.exception))
                                            UiText.authWrongOldPassword(appLanguage)
                                        else UiText.authPasswordChangeError(appLanguage)
                                    }
                                }
                            },
                            onLogoutClick = {
                                auth.signOut()
                                currentScreen = AppScreen.Login
                            }
                        )
                    }

                    authErrorMessage?.let { msg ->
                        AlertDialog(
                            onDismissRequest = { authErrorMessage = null },
                            title = { Text(UiText.attention(appLanguage)) },
                            text = { Text(msg) },
                            confirmButton = {
                                TextButton(onClick = { authErrorMessage = null }) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    modifier: Modifier = Modifier,
    currentLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onLoginClick: (String, String) -> Unit,
    onAnonymousLoginClick: () -> Unit,
    onRegisterClick: (String, String, String, String, AppLanguage) -> Unit,
    onClearError: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showRegisterDialog by remember { mutableStateOf(false) }

    var regEmail by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regName by remember { mutableStateOf("") }
    var regLastName by remember { mutableStateOf("") }
    var regLanguage by remember { mutableStateOf(currentLanguage) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "VoteChess",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Simple Chess with Voting",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary
        )

        Spacer(modifier = Modifier.height(32.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text(UiText.email(currentLanguage)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text(UiText.password(currentLanguage)) },
            modifier = Modifier.fillMaxWidth(),
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { onLoginClick(email, password) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(UiText.login(currentLanguage))
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = { showRegisterDialog = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(UiText.createUser(currentLanguage))
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable {
                val next = if (currentLanguage == AppLanguage.Spanish) AppLanguage.English else AppLanguage.Spanish
                onLanguageChange(next)
            }
        ) {
            Icon(
                Icons.Default.Language,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (currentLanguage == AppLanguage.Spanish) "Español" else "English",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }

    if (showRegisterDialog) {
        CreateUserDialog(
            email = regEmail,
            onEmailChange = { regEmail = it },
            password = regPassword,
            onPasswordChange = { regPassword = it },
            name = regName,
            onNameChange = { regName = it },
            lastName = regLastName,
            onLastNameChange = { regLastName = it },
            language = regLanguage,
            onLanguageChange = { regLanguage = it },
            isPremium = false,
            onIsPremiumChange = {},
            languages = listOf(AppLanguage.Spanish, AppLanguage.English),
            uiLanguage = currentLanguage,
            onConfirm = {
                onRegisterClick(regEmail, regPassword, regName, regLastName, regLanguage)
                showRegisterDialog = false
            },
            onDismiss = { showRegisterDialog = false },
            onClearError = onClearError,
            showPremiumOption = false,
            isUpdating = false,
            isLoading = false,
            isPremiumUser = false
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateUserDialog(
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    name: String,
    onNameChange: (String) -> Unit,
    lastName: String,
    onLastNameChange: (String) -> Unit,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    isPremium: Boolean,
    onIsPremiumChange: (Boolean) -> Unit,
    languages: List<AppLanguage>,
    uiLanguage: AppLanguage,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    onClearError: () -> Unit,
    showPremiumOption: Boolean,
    isUpdating: Boolean,
    isLoading: Boolean,
    isPremiumUser: Boolean
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = UiText.register(uiLanguage),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = onEmailChange,
                    label = { Text(UiText.email(uiLanguage)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    label = { Text(UiText.password(uiLanguage)) },
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    label = { Text(UiText.name(uiLanguage)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = lastName,
                    onValueChange = onLastNameChange,
                    label = { Text(UiText.lastName(uiLanguage)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = UiText.selectLanguage(uiLanguage),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.align(Alignment.Start)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    languages.forEach { lang ->
                        val selected = lang == language
                        OutlinedButton(
                            onClick = { onLanguageChange(lang) },
                            border = if (selected) androidx.compose.foundation.BorderStroke(
                                2.dp,
                                MaterialTheme.colorScheme.primary
                            ) else null,
                            modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                        ) {
                            Text(if (lang == AppLanguage.Spanish) "ESP" else "ENG")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(UiText.cancel(uiLanguage))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = onConfirm) {
                        Text(UiText.confirm(uiLanguage))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    username: String,
    userEmail: String,
    initialName: String,
    initialLastName: String,
    initialLanguage: AppLanguage,
    modifier: Modifier = Modifier,
    uiLanguage: AppLanguage,
    isCreatingGame: Boolean,
    isJoiningGame: Boolean,
    isUpdatingUser: Boolean,
    isChangingPassword: Boolean,
    isPremiumUser: Boolean,
    isLoadingMyGames: Boolean,
    myGamesError: String?,
    myParticipatedGames: List<ParticipatedGameItem>,
    onLoadMyGames: () -> Unit,
    onCreateGameClick: (String, Int, String?, String) -> Unit,
    onFindGameClick: (String, String) -> Unit,
    onUpdateUserClick: (String, String, AppLanguage) -> Unit,
    onChangePasswordClick: (String, String, String) -> Unit,
    onLogoutClick: () -> Unit,
    onLanguageChange: () -> Unit = {}
) {
    val context = LocalContext.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showCreateGameDialog by remember { mutableStateOf(false) }
    var showJoinGameDialog by remember { mutableStateOf(false) }
    var showModifyUserDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }

    var parsedGames by remember { mutableStateOf<List<PgnParser.PgnGame>>(emptyList()) }
    var showGameSelectionDialog by remember { mutableStateOf(false) }
    var showGuessOptionsDialog by remember { mutableStateOf(false) }
    var selectedGameMoves by remember { mutableStateOf<List<String>>(emptyList()) }

    val pgnLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            try {
                context.contentResolver.openInputStream(it)?.use { inputStream ->
                    val reader = inputStream.bufferedReader()
                    val games = PgnParser().parse(reader)
                    if (games.isEmpty()) {
                        // TODO: show error "No games found in PGN"
                    } else if (games.size == 1) {
                        selectedGameMoves = games[0].moves
                        showGuessOptionsDialog = true
                    } else {
                        parsedGames = games
                        showGameSelectionDialog = true
                    }
                }
            } catch (e: Exception) {
                Log.e("VoteChess", "Error parsing PGN", e)
            }
        }
    }

    // Create Game state
    var selectedTeam by remember { mutableStateOf("white") }
    var voteDurationSec by remember { mutableStateOf(30) }
    var botTeam by remember { mutableStateOf<String?>(null) }
    var gameName by remember { mutableStateOf("") }

    // Join Game state
    var joinGameCode by remember { mutableStateOf("") }
    var joinTeam by remember { mutableStateOf("white") }

    val openGames = remember { mutableStateListOf<OpenGameItem>() }
    var isLoadingOpenGames by remember { mutableStateOf(false) }

    val firestore = FirebaseFirestore.getInstance()

    fun loadOpenGames() {
        isLoadingOpenGames = true
        firestore.collection("games")
            .whereEqualTo("status", "active")
            .whereEqualTo("isPublic", true)
            .limit(10)
            .get()
            .addOnSuccessListener { snap ->
                val items = snap.documents.map { doc ->
                    OpenGameItem(
                        gameId = doc.id,
                        gameCode = doc.getString("gameCode") ?: "",
                        gameName = doc.getString("gameName") ?: "Unnamed",
                        botTeam = doc.getString("botTeam")
                    )
                }
                openGames.clear()
                openGames.addAll(items)
                isLoadingOpenGames = false
            }
            .addOnFailureListener {
                isLoadingOpenGames = false
            }
    }

    LaunchedEffect(Unit) {
        onLoadMyGames()
        loadOpenGames()
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Spacer(modifier = Modifier.height(16.dp))
                Column(
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                        .fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = username,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isPremiumUser) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Star,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = Color(0xFFFFD700)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Premium",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFB8860B)
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                    label = { Text("Home") },
                    selected = false,
                    onClick = { scope.launch { drawerState.close() } }
                )
                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.Edit, contentDescription = null) },
                    label = { Text(UiText.modifyUser(uiLanguage)) },
                    selected = false,
                    onClick = {
                        scope.launch {
                            drawerState.close()
                            showModifyUserDialog = true
                        }
                    }
                )
                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    label = { Text(UiText.changePassword(uiLanguage)) },
                    selected = false,
                    onClick = {
                        scope.launch {
                            drawerState.close()
                            showChangePasswordDialog = true
                        }
                    }
                )
                
                val context = LocalContext.current
                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text(UiText.messagesTitle(uiLanguage)) },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        val intent = Intent(context, MessagesActivity::class.java)
                        intent.putExtra(MessagesActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                        context.startActivity(intent)
                    }
                )

                Spacer(modifier = Modifier.weight(1f))
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.ExitToApp, contentDescription = null) },
                    label = { Text(UiText.logout(uiLanguage)) },
                    selected = false,
                    onClick = {
                        scope.launch {
                            drawerState.close()
                            onLogoutClick()
                        }
                    }
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("VoteChess") },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menu")
                        }
                    },
                    actions = {
                        IconButton(onClick = { onLoadMyGames(); loadOpenGames() }) {
                            Icon(Icons.Default.Search, contentDescription = "Refresh")
                        }
                    }
                )
            },
            floatingActionButton = {
                FloatingActionButton(onClick = { showCreateGameDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Create Game")
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
            ) {
                // Participated Games Section
                Text(
                    text = UiText.myGames(uiLanguage),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(16.dp),
                    fontWeight = FontWeight.Bold
                )

                if (isLoadingMyGames && myParticipatedGames.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (myParticipatedGames.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                        Text(UiText.noGamesYet(uiLanguage), color = Color.Gray)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        items(myParticipatedGames) { game ->
                            val ctx = LocalContext.current
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .clickable {
                                        val intent = Intent(ctx, ChessActivity::class.java)
                                        intent.putExtra(ChessActivity.EXTRA_GAME_ID, game.gameId)
                                        intent.putExtra(ChessActivity.EXTRA_GAME_CODE, game.gameCode)
                                        intent.putExtra(ChessActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                                        intent.putExtra(ChessActivity.EXTRA_IS_PREMIUM, isPremiumUser)
                                        ctx.startActivity(intent)
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (game.isActive) MaterialTheme.colorScheme.surfaceVariant
                                    else MaterialTheme.colorScheme.surface
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(16.dp)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = game.gameName.ifBlank { "Game ${game.gameCode}" },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = formatGameDate(uiLanguage, game.timestampMs),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Text(
                                        text = game.result,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (game.isActive) MaterialTheme.colorScheme.primary else Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Open Games Section
                Text(
                    text = UiText.findGame(uiLanguage),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(16.dp),
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = joinGameCode,
                        onValueChange = { joinGameCode = it },
                        label = { Text(UiText.gameCodeLabel(uiLanguage)) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { showJoinGameDialog = true },
                        modifier = Modifier.height(56.dp)
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(UiText.join(uiLanguage))
                    }
                }

                if (isLoadingOpenGames && openGames.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        items(openGames) { game ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .clickable {
                                        joinGameCode = game.gameCode
                                        showJoinGameDialog = true
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(game.gameName, fontWeight = FontWeight.Bold)
                                        Text("Code: ${game.gameCode}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (game.botTeam != null) {
                                        Icon(
                                            Icons.Default.Star,
                                            contentDescription = "Bot",
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                
                // Guess Mode Entry
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .clickable {
                            pgnLauncher.launch("*/*")
                        },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null)
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(UiText.guessModeTitle(uiLanguage), fontWeight = FontWeight.Bold)
                            Text(UiText.guessModeSubtitle(uiLanguage), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    if (showCreateGameDialog) {
        AlertDialog(
            onDismissRequest = { showCreateGameDialog = false },
            title = { Text(UiText.createGameTitle(uiLanguage)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = gameName,
                        onValueChange = { gameName = it },
                        label = { Text(UiText.gameNameLabel(uiLanguage)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(UiText.selectTeam(uiLanguage), style = MaterialTheme.typography.bodySmall)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        OutlinedButton(
                            onClick = { selectedTeam = "white" },
                            modifier = Modifier.weight(1f).padding(4.dp),
                            border = if (selectedTeam == "white") androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                        ) { Text(UiText.white(uiLanguage)) }
                        OutlinedButton(
                            onClick = { selectedTeam = "black" },
                            modifier = Modifier.weight(1f).padding(4.dp),
                            border = if (selectedTeam == "black") androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                        ) { Text(UiText.black(uiLanguage)) }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("${UiText.voteDuration(uiLanguage)}: $voteDurationSec s", style = MaterialTheme.typography.bodySmall)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        listOf(10, 30, 60, 300).forEach { sec ->
                            OutlinedButton(
                                onClick = { voteDurationSec = sec },
                                modifier = Modifier.weight(1f).padding(2.dp),
                                border = if (voteDurationSec == sec) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                            ) { Text("${if (sec >= 60) sec / 60 else sec}${if (sec >= 60) "m" else "s"}") }
                        }
                    }
                    
                    if (isPremiumUser) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Bot Opponent (Premium)", style = MaterialTheme.typography.bodySmall)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            OutlinedButton(
                                onClick = { botTeam = null },
                                modifier = Modifier.weight(1f).padding(2.dp),
                                border = if (botTeam == null) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                            ) { Text("None") }
                            val opponentTeam = if (selectedTeam == "white") "black" else "white"
                            OutlinedButton(
                                onClick = { botTeam = opponentTeam },
                                modifier = Modifier.weight(1f).padding(2.dp),
                                border = if (botTeam == opponentTeam) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                            ) { Text("Bot") }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateGameClick(selectedTeam, voteDurationSec, botTeam, gameName)
                        showCreateGameDialog = false
                    },
                    enabled = !isCreatingGame
                ) {
                    if (isCreatingGame) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                    else Text(UiText.confirm(uiLanguage))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateGameDialog = false }) { Text(UiText.cancel(uiLanguage)) }
            }
        )
    }

    if (showJoinGameDialog) {
        AlertDialog(
            onDismissRequest = { showJoinGameDialog = false },
            title = { Text("${UiText.join(uiLanguage)} $joinGameCode") },
            text = {
                Column {
                    Text(UiText.selectTeam(uiLanguage), style = MaterialTheme.typography.bodySmall)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        OutlinedButton(
                            onClick = { joinTeam = "white" },
                            modifier = Modifier.weight(1f).padding(4.dp),
                            border = if (joinTeam == "white") androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                        ) { Text(UiText.white(uiLanguage)) }
                        OutlinedButton(
                            onClick = { joinTeam = "black" },
                            modifier = Modifier.weight(1f).padding(4.dp),
                            border = if (joinTeam == "black") androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                        ) { Text(UiText.black(uiLanguage)) }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onFindGameClick(joinGameCode, joinTeam)
                        showJoinGameDialog = false
                    },
                    enabled = !isJoiningGame
                ) {
                    if (isJoiningGame) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                    else Text(UiText.confirm(uiLanguage))
                }
            },
            dismissButton = {
                TextButton(onClick = { showJoinGameDialog = false }) { Text(UiText.cancel(uiLanguage)) }
            }
        )
    }

    if (showModifyUserDialog) {
        ModifyUserDialog(
            initialName = initialName,
            initialLastName = initialLastName,
            initialLanguage = initialLanguage,
            uiLanguage = uiLanguage,
            currentLanguage = initialLanguage,
            isUpdating = isUpdatingUser,
            isPremiumUser = isPremiumUser,
            onDismiss = { showModifyUserDialog = false },
            onConfirm = { n, ln, l ->
                onUpdateUserClick(n, ln, l)
                showModifyUserDialog = false
            },
            onLanguageChange = onLanguageChange
        )
    }

    if (showChangePasswordDialog) {
        ChangePasswordDialog(
            uiLanguage = uiLanguage,
            isLoading = isChangingPassword,
            onDismiss = { showChangePasswordDialog = false },
            onConfirm = { old, new, conf ->
                onChangePasswordClick(old, new, conf)
                showChangePasswordDialog = false
            }
        )
    }

    if (showGameSelectionDialog) {
        AlertDialog(
            onDismissRequest = { showGameSelectionDialog = false },
            title = { Text(UiText.selectPgn(uiLanguage)) },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    items(parsedGames) { game ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    selectedGameMoves = game.moves
                                    showGameSelectionDialog = false
                                    showGuessOptionsDialog = true
                                },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Text(
                                text = game.title,
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showGameSelectionDialog = false }) { Text(UiText.cancel(uiLanguage)) }
            }
        )
    }

    if (showGuessOptionsDialog) {
        AlertDialog(
            onDismissRequest = { showGuessOptionsDialog = false },
            title = { Text(UiText.guessMoves(uiLanguage)) },
            text = {
                Column {
                    Button(
                        onClick = {
                            val intent = Intent(context, ChessActivity::class.java)
                            intent.putExtra(ChessActivity.EXTRA_IS_GUESS_MODE, true)
                            intent.putExtra(ChessActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                            intent.putExtra(ChessActivity.EXTRA_PGN_MOVES, ArrayList(selectedGameMoves))
                            intent.putExtra(ChessActivity.EXTRA_GUESS_MODE_OPTION, "white")
                            intent.putExtra(ChessActivity.EXTRA_IS_PREMIUM, isPremiumUser)
                            context.startActivity(intent)
                            showGuessOptionsDialog = false
                        },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Text(UiText.guessModeGuessWhite(uiLanguage))
                    }
                    Button(
                        onClick = {
                            val intent = Intent(context, ChessActivity::class.java)
                            intent.putExtra(ChessActivity.EXTRA_IS_GUESS_MODE, true)
                            intent.putExtra(ChessActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                            intent.putExtra(ChessActivity.EXTRA_PGN_MOVES, ArrayList(selectedGameMoves))
                            intent.putExtra(ChessActivity.EXTRA_GUESS_MODE_OPTION, "black")
                            intent.putExtra(ChessActivity.EXTRA_IS_PREMIUM, isPremiumUser)
                            context.startActivity(intent)
                            showGuessOptionsDialog = false
                        },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Text(UiText.guessModeGuessBlack(uiLanguage))
                    }
                    Button(
                        onClick = {
                            val intent = Intent(context, ChessActivity::class.java)
                            intent.putExtra(ChessActivity.EXTRA_IS_GUESS_MODE, true)
                            intent.putExtra(ChessActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                            intent.putExtra(ChessActivity.EXTRA_PGN_MOVES, ArrayList(selectedGameMoves))
                            intent.putExtra(ChessActivity.EXTRA_GUESS_MODE_OPTION, "both")
                            intent.putExtra(ChessActivity.EXTRA_IS_PREMIUM, isPremiumUser)
                            context.startActivity(intent)
                            showGuessOptionsDialog = false
                        },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Text(UiText.guessModeGuessBoth(uiLanguage))
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showGuessOptionsDialog = false }) { Text(UiText.cancel(uiLanguage)) }
            }
        )
    }
}

@Composable
fun ModifyUserDialog(
    initialName: String,
    initialLastName: String,
    initialLanguage: AppLanguage,
    uiLanguage: AppLanguage,
    currentLanguage: AppLanguage,
    isUpdating: Boolean,
    isPremiumUser: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String, AppLanguage) -> Unit,
    onLanguageChange: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var lastName by remember { mutableStateOf(initialLastName) }
    var selectedLang by remember { mutableStateOf(initialLanguage) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.modifyUser(uiLanguage)) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(UiText.name(uiLanguage)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it },
                    label = { Text(UiText.lastName(uiLanguage)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(UiText.selectLanguage(uiLanguage), style = MaterialTheme.typography.bodySmall)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    AppLanguage.entries.forEach { lang ->
                        OutlinedButton(
                            onClick = { selectedLang = lang },
                            modifier = Modifier.weight(1f).padding(4.dp),
                            border = if (selectedLang == lang) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                        ) {
                            Text(if (lang == AppLanguage.Spanish) "ESP" else "ENG")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, lastName, selectedLang) },
                enabled = !isUpdating
            ) {
                if (isUpdating) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                else Text(UiText.confirm(uiLanguage))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(UiText.cancel(uiLanguage)) }
        }
    )
}

@Composable
fun ChangePasswordDialog(
    uiLanguage: AppLanguage,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.changePassword(uiLanguage)) },
        text = {
            Column {
                OutlinedTextField(
                    value = oldPass,
                    onValueChange = { oldPass = it },
                    label = { Text(UiText.currentPassword(uiLanguage)) },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it },
                    label = { Text(UiText.newPassword(uiLanguage)) },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = confirmPass,
                    onValueChange = { confirmPass = it },
                    label = { Text(UiText.confirmPassword(uiLanguage)) },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(oldPass, newPass, confirmPass) },
                enabled = !isLoading
            ) {
                if (isLoading) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                else Text(UiText.saveChanges(uiLanguage))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(UiText.cancel(uiLanguage)) }
        }
    )
}

@Preview(showBackground = true)
@Composable
fun LoginScreenPreview() {
    TeamVoteChessTheme {
        LoginScreen(
            currentLanguage = AppLanguage.Spanish,
            onLanguageChange = {},
            onLoginClick = { _, _ -> },
            onAnonymousLoginClick = {},
            onRegisterClick = { _, _, _, _, _ -> },
            onClearError = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    TeamVoteChessTheme {
        HomeScreen(
            username = "Sergio MC",
            userEmail = "sergio@example.com",
            initialName = "Sergio",
            initialLastName = "MC",
            initialLanguage = AppLanguage.Spanish,
            uiLanguage = AppLanguage.Spanish,
            isCreatingGame = false,
            isJoiningGame = false,
            isUpdatingUser = false,
            isChangingPassword = false,
            isPremiumUser = true,
            isLoadingMyGames = false,
            myGamesError = null,
            myParticipatedGames = listOf(
                ParticipatedGameItem("1", "ABCDE", "Quick Game", System.currentTimeMillis(), "...", true),
                ParticipatedGameItem("2", "FGHIJ", "Classic", System.currentTimeMillis() - 86400000, "1-0", false)
            ),
            onLoadMyGames = {},
            onCreateGameClick = { _, _, _, _ -> },
            onFindGameClick = { _, _ -> },
            onUpdateUserClick = { _, _, _ -> },
            onChangePasswordClick = { _, _, _ -> },
            onLogoutClick = {}
        )
    }
}
