package org.sergiomc.chess

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.util.Log
import android.util.Patterns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.edit
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.sergiomc.chess.ui.theme.TeamVoteChessTheme
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AppScreen {
    Login,
    Home
}

private enum class AuthFlow {
    Login,
    Register,
    Anonymous
}

private const val PREFS_NAME = "votechess_prefs"
private const val KEY_LAST_LANGUAGE = "last_language"
private const val KEY_USER_LANGUAGE_PREFIX = "user_language_"

private fun saveLastLanguage(context: Context, language: AppLanguage) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
        putString(KEY_LAST_LANGUAGE, language.code)
    }
}

private fun getLastLanguage(context: Context): AppLanguage {
    val code = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_LAST_LANGUAGE, AppLanguage.Spanish.code)
    return AppLanguage.fromCode(code)
}

private fun saveLanguageForUser(context: Context, userKey: String, language: AppLanguage) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
        putString("$KEY_USER_LANGUAGE_PREFIX$userKey", language.code)
    }
}

private fun getLanguageForUser(context: Context, userKey: String): AppLanguage? {
    val code = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getString("$KEY_USER_LANGUAGE_PREFIX$userKey", null)
    return if (code == null) null else AppLanguage.fromCode(code)
}

private fun mapAuthErrorMessage(
    exception: Exception?,
    flow: AuthFlow,
    language: AppLanguage
): String {
    val errorCode = (exception as? FirebaseAuthException)?.errorCode

    return when (errorCode) {
        "ERROR_INVALID_EMAIL" -> UiText.authInvalidEmail(language)
        "ERROR_USER_NOT_FOUND" -> UiText.authUserNotFound(language)
        "ERROR_WRONG_PASSWORD", "ERROR_INVALID_LOGIN_CREDENTIALS", "ERROR_INVALID_CREDENTIAL" -> UiText.authWrongPassword(
            language
        )

        "ERROR_USER_DISABLED" -> UiText.authUserDisabled(language)
        "ERROR_EMAIL_ALREADY_IN_USE" -> UiText.authEmailInUse(language)
        "ERROR_WEAK_PASSWORD" -> UiText.authWeakPassword(language)
        "ERROR_TOO_MANY_REQUESTS" -> UiText.authTooManyRequests(language)
        "ERROR_NETWORK_REQUEST_FAILED" -> UiText.authNetwork(language)
        "ERROR_OPERATION_NOT_ALLOWED" -> when (flow) {
            AuthFlow.Login, AuthFlow.Register -> UiText.authOperationNotAllowed(
                language,
                isAnonymous = false
            )

            AuthFlow.Anonymous -> UiText.authOperationNotAllowed(language, isAnonymous = true)
        }

        else -> when (flow) {
            AuthFlow.Login -> UiText.authLoginDefault(language)
            AuthFlow.Register -> UiText.authRegisterDefault(language)
            AuthFlow.Anonymous -> UiText.authAnonymousDefault(language)
        }
    }
}

private fun isWrongPasswordError(exception: Exception?): Boolean {
    val code = (exception as? FirebaseAuthException)?.errorCode
    return code == "ERROR_WRONG_PASSWORD" ||
            code == "ERROR_INVALID_LOGIN_CREDENTIALS" ||
            code == "ERROR_INVALID_CREDENTIAL"
}

private fun mapJoinGameErrorMessage(exception: Exception?, language: AppLanguage): String {
    val errorCode = (exception as? FirebaseFunctionsException)?.code
    val errorMessage = (exception as? FirebaseFunctionsException)?.message?.lowercase().orEmpty()
    return when (errorCode) {
        FirebaseFunctionsException.Code.INVALID_ARGUMENT -> UiText.joinGameInvalidCode(language)
        FirebaseFunctionsException.Code.NOT_FOUND -> UiText.joinGameNotFound(language)
        FirebaseFunctionsException.Code.FAILED_PRECONDITION -> when {
            errorMessage.contains("bot team") -> UiText.joinGameBotTeam(language)
            else -> UiText.joinGameClosed(language)
        }

        FirebaseFunctionsException.Code.PERMISSION_DENIED,
        FirebaseFunctionsException.Code.UNAUTHENTICATED -> UiText.joinGameAuthRequired(language)

        else -> UiText.joinGameError(language)
    }
}

private fun createGameDebugInfo(exception: Exception?): String {
    val fe = exception as? FirebaseFunctionsException
    val code = fe?.code?.name ?: "UNKNOWN"
    val message = fe?.message ?: exception?.message ?: "no-message"
    val details = fe?.details?.toString() ?: "no-details"
    return "code=$code | msg=$message | details=$details"
}

private fun isDebuggableApp(context: Context): Boolean {
    return (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
}

private data class UserProfile(
    val name: String,
    val lastName: String,
    val language: AppLanguage,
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
                "language" to profile.language.code,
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
                    language = AppLanguage.fromCode(
                        snap.getString("language") ?: fallbackLanguage.code
                    ),
                    isPremium = snap.getBoolean("isPremium") ?: false
                )
            )
        }
        .addOnFailureListener {
            onLoaded(UserProfile("", "", fallbackLanguage))
        }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UiText.init(applicationContext)
        enableEdgeToEdge()
        setContent {
            TeamVoteChessTheme {
                val auth = remember { FirebaseAuth.getInstance() }
                val firestore = remember { FirebaseFirestore.getInstance() }
                val functions = remember { FirebaseFunctions.getInstance("europe-west1") }
                var appLanguage by remember { mutableStateOf(getLastLanguage(this@MainActivity)) }
                var currentScreen by remember {
                    mutableStateOf(
                        if (auth.currentUser != null) AppScreen.Home else AppScreen.Login
                    )
                }
                var loggedUsername by remember {
                    mutableStateOf(auth.currentUser?.email.orEmpty())
                }
                var loggedUserEmail by remember { mutableStateOf(auth.currentUser?.email.orEmpty()) }
                var profileName by remember { mutableStateOf("") }
                var profileLastName by remember { mutableStateOf("") }
                var isPremiumUser by remember { mutableStateOf(false) }
                var authErrorMessage by remember { mutableStateOf<String?>(null) }
                var showRecoverPasswordDialog by remember { mutableStateOf(false) }
                var recoverPasswordEmail by remember { mutableStateOf("") }
                var isCreatingGame by remember { mutableStateOf(false) }
                var isJoiningGame by remember { mutableStateOf(false) }
                var isUpdatingUser by remember { mutableStateOf(false) }
                var isChangingPassword by remember { mutableStateOf(false) }
                var isLoadingMyGames by remember { mutableStateOf(false) }
                var myGamesError by remember { mutableStateOf<String?>(null) }
                var myParticipatedGames by remember { mutableStateOf(emptyList<ParticipatedGameItem>()) }

                fun loadMyParticipatedGames() {
                    val uid = auth.currentUser?.uid
                    if (uid.isNullOrBlank()) {
                        myGamesError = UiText.joinGameAuthRequired(appLanguage)
                        myParticipatedGames = emptyList()
                        return
                    }

                    isLoadingMyGames = true
                    myGamesError = null

                    firestore.collection("users").document(uid).collection("games")
                        .orderBy("joinedAt", Query.Direction.DESCENDING)
                        .get()
                        .addOnSuccessListener { indexSnap ->
                            val indexDocs = indexSnap.documents
                            if (indexDocs.isEmpty()) {
                                isLoadingMyGames = false
                                myParticipatedGames = emptyList()
                                return@addOnSuccessListener
                            }

                            val gameTasks = indexDocs.map { indexDoc ->
                                firestore.collection("games").document(indexDoc.id).get()
                            }

                            Tasks.whenAllComplete(gameTasks)
                                .addOnSuccessListener {
                                    val rows = indexDocs.mapIndexedNotNull { index, indexDoc ->
                                        val gameId = indexDoc.id
                                        val gameDoc = gameTasks[index].result
                                        if (gameDoc == null || !gameDoc.exists()) return@mapIndexedNotNull null
                                        val gameCode = indexDoc.getString("gameCode").orEmpty()
                                            .ifBlank { gameId }
                                        val gameName = gameDoc.getString("gameName").orEmpty()
                                        val status = gameDoc.getString("status").orEmpty()
                                        val winnerTeam = gameDoc.getString("winnerTeam")
                                        val playerTeam = indexDoc.getString("team").orEmpty()
                                        val createdBy = gameDoc.getString("createdBy")
                                        val updatedAt =
                                            gameDoc.getTimestamp("updatedAt")?.toDate()?.time
                                        val createdAt =
                                            gameDoc.getTimestamp("createdAt")?.toDate()?.time
                                        val joinedAt =
                                            indexDoc.getTimestamp("joinedAt")?.toDate()?.time
                                        val timestampMs = updatedAt ?: createdAt ?: joinedAt ?: 0L

                                        val resultLabel = when {
                                            status != "finished" -> UiText.myGamesResultActive(
                                                appLanguage
                                            )

                                            winnerTeam.isNullOrBlank() -> UiText.myGamesResultDraw(
                                                appLanguage
                                            )

                                            playerTeam == "white" || playerTeam == "black" -> {
                                                if (playerTeam == winnerTeam) UiText.myGamesResultWin(
                                                    appLanguage
                                                )
                                                else UiText.myGamesResultLose(appLanguage)
                                            }

                                            else -> UiText.myGamesResultWinnerTeam(
                                                appLanguage,
                                                UiText.teamName(appLanguage, winnerTeam)
                                            )
                                        }

                                        ParticipatedGameItem(
                                            gameId = gameId,
                                            gameCode = gameCode,
                                            gameName = gameName,
                                            timestampMs = timestampMs,
                                            result = resultLabel,
                                            isActive = status != "finished",
                                            createdBy = createdBy
                                        )
                                    }.sortedWith(
                                        compareByDescending<ParticipatedGameItem> { it.timestampMs }
                                            .thenByDescending { it.gameCode }
                                    )

                                    isLoadingMyGames = false
                                    myParticipatedGames = rows
                                }
                                .addOnFailureListener {
                                    isLoadingMyGames = false
                                    myParticipatedGames = emptyList()
                                    myGamesError = UiText.myGamesError(appLanguage)
                                }
                        }
                        .addOnFailureListener {
                            isLoadingMyGames = false
                            myParticipatedGames = emptyList()
                            myGamesError = UiText.myGamesError(appLanguage)
                        }
                }

                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(authErrorMessage) {
                    val message = authErrorMessage
                    if (!message.isNullOrBlank()) {
                        snackbarHostState.showSnackbar(message)
                        authErrorMessage = null
                    }
                }

                LaunchedEffect(Unit) {
                    val currentUser = auth.currentUser
                    val currentUid = currentUser?.uid
                    val currentEmail = currentUser?.email
                    if (!currentEmail.isNullOrBlank()) {
                        loggedUserEmail = currentEmail
                        val userLanguage = getLanguageForUser(this@MainActivity, currentEmail)
                        if (userLanguage != null) {
                            appLanguage = userLanguage
                        }
                    }

                    if (!currentUid.isNullOrBlank()) {
                        loadUserProfile(
                            firestore = firestore,
                            uid = currentUid,
                            fallbackLanguage = appLanguage
                        ) { profile ->
                            profileName = profile.name
                            profileLastName = profile.lastName
                            isPremiumUser = profile.isPremium
                            appLanguage = profile.language
                            loggedUsername = displayNameFor(profile, currentEmail.orEmpty())
                        }
                        loadMyParticipatedGames()
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { innerPadding ->
                    when (currentScreen) {
                        AppScreen.Login -> LoginScreen(
                            modifier = Modifier.padding(innerPadding),
                            uiLanguage = appLanguage,
                            selectedLanguage = appLanguage,
                            onLanguageChange = {
                                appLanguage = it
                                saveLastLanguage(this@MainActivity, it)
                            },
                            onLoginClick = { email, password ->
                                val normalizedEmail = email.trim()
                                if (normalizedEmail.isBlank() || password.isBlank()) {
                                    authErrorMessage = UiText.loginNeedFields(appLanguage)
                                } else {
                                    auth.signInWithEmailAndPassword(normalizedEmail, password)
                                        .addOnCompleteListener(this@MainActivity) { task ->
                                            if (task.isSuccessful) {
                                                authErrorMessage = null
                                                saveLanguageForUser(
                                                    this@MainActivity,
                                                    normalizedEmail,
                                                    appLanguage
                                                )
                                                saveLastLanguage(this@MainActivity, appLanguage)
                                                loggedUserEmail =
                                                    auth.currentUser?.email ?: normalizedEmail
                                                val uid = auth.currentUser?.uid
                                                if (!uid.isNullOrBlank()) {
                                                    loadUserProfile(
                                                        firestore = firestore,
                                                        uid = uid,
                                                        fallbackLanguage = appLanguage
                                                    ) { profile ->
                                                        profileName = profile.name
                                                        profileLastName = profile.lastName
                                                        isPremiumUser = profile.isPremium
                                                        Log.d("VoteChess", "Login success, isPremium: ${profile.isPremium}")
                                                        appLanguage = profile.language
                                                        loggedUsername =
                                                            displayNameFor(profile, loggedUserEmail)
                                                    }
                                                } else {
                                                    loggedUsername = loggedUserEmail
                                                }
                                                currentScreen = AppScreen.Home
                                            } else {
                                                val loginException = task.exception
                                                authErrorMessage = mapAuthErrorMessage(
                                                    loginException,
                                                    AuthFlow.Login,
                                                    appLanguage
                                                )

                                                if (
                                                    isWrongPasswordError(loginException) &&
                                                    Patterns.EMAIL_ADDRESS.matcher(normalizedEmail)
                                                        .matches()
                                                ) {
                                                    recoverPasswordEmail = normalizedEmail
                                                    showRecoverPasswordDialog = true
                                                }
                                            }
                                        }
                                }
                            },
                            onAnonymousClick = {
                                auth.signInAnonymously()
                                    .addOnCompleteListener(this@MainActivity) { task ->
                                        if (task.isSuccessful) {
                                            authErrorMessage = null
                                            loggedUsername = UiText.anonymousAccess(appLanguage)
                                            currentScreen = AppScreen.Home
                                        } else {
                                            authErrorMessage = mapAuthErrorMessage(
                                                task.exception,
                                                AuthFlow.Anonymous,
                                                appLanguage
                                            )
                                        }
                                    }
                            },
                            onCreateUserClick = { email, registerPassword, name, lastName, registerLanguage ->
                                val normalizedEmail = email.trim()
                                auth.createUserWithEmailAndPassword(
                                    normalizedEmail,
                                    registerPassword
                                )
                                    .addOnCompleteListener(this@MainActivity) { task ->
                                        if (task.isSuccessful) {
                                            authErrorMessage = null
                                            appLanguage = registerLanguage
                                            saveLanguageForUser(
                                                this@MainActivity,
                                                normalizedEmail,
                                                registerLanguage
                                            )
                                            saveLastLanguage(this@MainActivity, registerLanguage)
                                            loggedUserEmail =
                                                auth.currentUser?.email ?: normalizedEmail
                                            val uid = auth.currentUser?.uid
                                            val newProfile =
                                                UserProfile(name, lastName, registerLanguage)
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
                                val updatedProfile = UserProfile(name, lastName, language)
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
                                            saveLanguageForUser(this@MainActivity, email, language)
                                            saveLastLanguage(this@MainActivity, language)
                                            isUpdatingUser = false
                                            authErrorMessage = UiText.userUpdateSuccess(language)
                                        }
                                        finish()
                                    }
                                }
                            },
                            onChangePasswordClick = { currentPassword, newPassword, confirmPassword ->
                                val currentUser = auth.currentUser
                                val email = currentUser?.email.orEmpty()
                                if (currentUser == null || email.isBlank()) {
                                    authErrorMessage =
                                        UiText.passwordChangeNotAvailable(appLanguage)
                                    return@HomeScreen
                                }

                                if (currentPassword.isBlank() || newPassword.isBlank() || confirmPassword.isBlank()) {
                                    authErrorMessage = UiText.passwordChangeNeedFields(appLanguage)
                                    return@HomeScreen
                                }

                                if (newPassword != confirmPassword) {
                                    authErrorMessage = UiText.passwordChangeMismatch(appLanguage)
                                    return@HomeScreen
                                }

                                if (newPassword.length < 6) {
                                    authErrorMessage = UiText.passwordLength(appLanguage)
                                    return@HomeScreen
                                }

                                isChangingPassword = true
                                val credential =
                                    EmailAuthProvider.getCredential(email, currentPassword)
                                currentUser.reauthenticate(credential)
                                    .addOnCompleteListener(this@MainActivity) { authTask ->
                                        if (!authTask.isSuccessful) {
                                            isChangingPassword = false
                                            authErrorMessage =
                                                if (isWrongPasswordError(authTask.exception)) {
                                                    UiText.passwordChangeWrongCurrent(appLanguage)
                                                } else {
                                                    UiText.passwordChangeError(appLanguage)
                                                }
                                            return@addOnCompleteListener
                                        }

                                        currentUser.updatePassword(newPassword)
                                            .addOnCompleteListener(this@MainActivity) { updateTask ->
                                                isChangingPassword = false
                                                authErrorMessage = if (updateTask.isSuccessful) {
                                                    UiText.passwordChangeSuccess(appLanguage)
                                                } else {
                                                    UiText.passwordChangeError(appLanguage)
                                                }
                                            }
                                    }
                            },
                            onLogoutClick = {
                                auth.signOut()
                                loggedUsername = ""
                                loggedUserEmail = ""
                                profileName = ""
                                profileLastName = ""
                                isChangingPassword = false
                                currentScreen = AppScreen.Login
                            },
                            onMessagesClick = {
                                val intent = Intent(this@MainActivity, MessagesActivity::class.java)
                                intent.putExtra(
                                    MessagesActivity.EXTRA_LANGUAGE_CODE,
                                    appLanguage.code
                                )
                                startActivity(intent)
                            }
                        )
                    }

                    if (showRecoverPasswordDialog) {
                        AlertDialog(
                            onDismissRequest = { showRecoverPasswordDialog = false },
                            title = { Text(UiText.recoverPasswordTitle(appLanguage)) },
                            text = { Text(UiText.recoverPasswordQuestion(appLanguage)) },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        showRecoverPasswordDialog = false
                                        auth.sendPasswordResetEmail(recoverPasswordEmail)
                                            .addOnCompleteListener(this@MainActivity) { resetTask ->
                                                authErrorMessage = if (resetTask.isSuccessful) {
                                                    UiText.recoverPasswordSent(appLanguage)
                                                } else {
                                                    mapAuthErrorMessage(
                                                        resetTask.exception,
                                                        AuthFlow.Login,
                                                        appLanguage
                                                    )
                                                }
                                            }
                                    }
                                ) {
                                    Text(UiText.recoverPasswordYes(appLanguage))
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showRecoverPasswordDialog = false }) {
                                    Text(UiText.cancel(appLanguage))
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
    uiLanguage: AppLanguage = AppLanguage.Spanish,
    selectedLanguage: AppLanguage = AppLanguage.Spanish,
    onLanguageChange: (AppLanguage) -> Unit = {},
    onLoginClick: (String, String) -> Unit = { _, _ -> },
    onAnonymousClick: () -> Unit = {},
    onCreateUserClick: (String, String, String, String, AppLanguage) -> Unit = { _, _, _, _, _ -> },
    onClearError: () -> Unit = {}
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showCreateUserDialog by remember { mutableStateOf(false) }
    var registerEmail by remember { mutableStateOf("") }
    var registerPassword by remember { mutableStateOf("") }
    var registerName by remember { mutableStateOf("") }
    var registerLastName by remember { mutableStateOf("") }
    val languages = listOf(AppLanguage.Spanish, AppLanguage.English)
    var registerLanguage by remember { mutableStateOf(selectedLanguage) }
    var loginLanguageExpanded by remember { mutableStateOf(false) }
    var languageExpanded by remember { mutableStateOf(false) }
    var showValidationErrors by remember { mutableStateOf(false) }
    val isEmailValid = Patterns.EMAIL_ADDRESS.matcher(registerEmail.trim()).matches()
    val isRegisterPasswordValid = registerPassword.length >= 6
    val canCreateUser = isEmailValid && isRegisterPasswordValid

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        ExposedDropdownMenuBox(
            expanded = loginLanguageExpanded,
            onExpandedChange = { loginLanguageExpanded = !loginLanguageExpanded }
        ) {
            OutlinedTextField(
                value = UiText.languageName(selectedLanguage, uiLanguage),
                onValueChange = {},
                readOnly = true,
                label = { Text(UiText.language(uiLanguage)) },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = loginLanguageExpanded)
                },
                modifier = Modifier
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
            )

            ExposedDropdownMenu(
                expanded = loginLanguageExpanded,
                onDismissRequest = { loginLanguageExpanded = false }
            ) {
                languages.forEach { language ->
                    DropdownMenuItem(
                        text = { Text(UiText.languageName(language, uiLanguage)) },
                        onClick = {
                            onLanguageChange(language)
                            registerLanguage = language
                            loginLanguageExpanded = false
                        }
                    )
                }
            }
        }

        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
                onClearError()
            },
            label = { Text(UiText.email(uiLanguage)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        )

        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                onClearError()
            },
            label = { Text(UiText.password(uiLanguage)) },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        )

        Button(
            onClick = {
                onLoginClick(email, password)
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp)
        ) {
            Text(UiText.login(uiLanguage))
        }

        Button(
            onClick = {
                onAnonymousClick()
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        ) {
            Text(UiText.anonymousAccess(uiLanguage))
        }

        Button(
            onClick = {
                showCreateUserDialog = true
                showValidationErrors = false
                onClearError()
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        ) {
            Text(UiText.createUser(uiLanguage))
        }


        if (showCreateUserDialog) {
            CreateUserDialog(
                email = registerEmail,
                onEmailChange = { registerEmail = it },
                password = registerPassword,
                onPasswordChange = { registerPassword = it },
                name = registerName,
                onNameChange = { registerName = it },
                lastName = registerLastName,
                onLastNameChange = { registerLastName = it },
                selectedLanguage = registerLanguage,
                onSelectedLanguageChange = {
                    registerLanguage = it
                    onLanguageChange(it)
                },
                isLanguageExpanded = languageExpanded,
                onLanguageExpandedChange = { languageExpanded = it },
                languages = languages,
                uiLanguage = uiLanguage,
                onDismiss = { showCreateUserDialog = false },
                onClear = {
                    registerEmail = ""
                    registerPassword = ""
                    registerName = ""
                    registerLastName = ""
                    registerLanguage = selectedLanguage
                    languageExpanded = false
                    showValidationErrors = false
                },
                onConfirm = {
                    if (canCreateUser) {
                        onCreateUserClick(
                            registerEmail,
                            registerPassword,
                            registerName,
                            registerLastName,
                            registerLanguage
                        )
                        showCreateUserDialog = false
                    } else {
                        showValidationErrors = true
                    }
                },
                isEmailValid = isEmailValid,
                isPasswordValid = isRegisterPasswordValid,
                showValidationErrors = showValidationErrors,
                canCreateUser = canCreateUser
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateUserDialog(
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    name: String,
    onNameChange: (String) -> Unit,
    lastName: String,
    onLastNameChange: (String) -> Unit,
    selectedLanguage: AppLanguage,
    onSelectedLanguageChange: (AppLanguage) -> Unit,
    isLanguageExpanded: Boolean,
    onLanguageExpandedChange: (Boolean) -> Unit,
    languages: List<AppLanguage>,
    uiLanguage: AppLanguage,
    onDismiss: () -> Unit,
    onClear: () -> Unit,
    onConfirm: () -> Unit,
    isEmailValid: Boolean,
    isPasswordValid: Boolean,
    showValidationErrors: Boolean,
    canCreateUser: Boolean
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        ),
        title = { Text(UiText.registerTitle(uiLanguage)) },
        text = {
            Column {
                OutlinedTextField(
                    value = email,
                    onValueChange = onEmailChange,
                    label = { Text(UiText.email(uiLanguage)) },
                    isError = showValidationErrors && !isEmailValid,
                    supportingText = {
                        if (showValidationErrors && !isEmailValid) {
                            Text(UiText.validEmail(uiLanguage))
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    label = { Text(UiText.password(uiLanguage)) },
                    visualTransformation = PasswordVisualTransformation(),
                    isError = showValidationErrors && !isPasswordValid,
                    supportingText = {
                        if (showValidationErrors && !isPasswordValid) {
                            Text(UiText.passwordLength(uiLanguage))
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    label = { Text(UiText.name(uiLanguage)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                )

                OutlinedTextField(
                    value = lastName,
                    onValueChange = onLastNameChange,
                    label = { Text(UiText.lastName(uiLanguage)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                )

                ExposedDropdownMenuBox(
                    expanded = isLanguageExpanded,
                    onExpandedChange = { onLanguageExpandedChange(!isLanguageExpanded) },
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    OutlinedTextField(
                        value = UiText.languageName(selectedLanguage, uiLanguage),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(UiText.language(uiLanguage)) },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = isLanguageExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )

                    ExposedDropdownMenu(
                        expanded = isLanguageExpanded,
                        onDismissRequest = { onLanguageExpandedChange(false) }
                    ) {
                        languages.forEach { language ->
                            DropdownMenuItem(
                                text = { Text(UiText.languageName(language, uiLanguage)) },
                                onClick = {
                                    onSelectedLanguageChange(language)
                                    onLanguageExpandedChange(false)
                                }
                            )
                        }
                    }
                }

                TextButton(
                    onClick = onClear,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(top = 8.dp)
                ) {
                    Text(UiText.clear(uiLanguage))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = canCreateUser) {
                Text(UiText.createUser(uiLanguage))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(UiText.cancel(uiLanguage))
            }
        }
    )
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
    uiLanguage: AppLanguage = AppLanguage.Spanish,
    isCreatingGame: Boolean = false,
    isJoiningGame: Boolean = false,
    isUpdatingUser: Boolean = false,
    isChangingPassword: Boolean = false,
    isPremiumUser: Boolean = false,
    isLoadingMyGames: Boolean = false,
    myGamesError: String? = null,
    myParticipatedGames: List<ParticipatedGameItem> = emptyList(),
    onLoadMyGames: () -> Unit = {},
    onCreateGameClick: (String, Int, String?, String) -> Unit = { _, _, _, _ -> },
    onFindGameClick: (String, String) -> Unit = { _, _ -> },
    onUpdateUserClick: (String, String, AppLanguage) -> Unit = { _, _, _ -> },
    onChangePasswordClick: (String, String, String) -> Unit = { _, _, _ -> },
    onMessagesClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val auth = remember { FirebaseAuth.getInstance() }
    remember { FirebaseFirestore.getInstance() }
    val functions = remember { FirebaseFunctions.getInstance("europe-west1") }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showFindGameDialog by remember { mutableStateOf(false) }
    var showGuessMovesDialog by remember { mutableStateOf(false) }
    var showSelectGameDialog by remember { mutableStateOf(false) }
    var availablePgnGames by remember { mutableStateOf(emptyList<List<String>>()) }
    var pgnGameTitles by remember { mutableStateOf(emptyList<String>()) }
    var selectedPgnGameIndex by remember { mutableStateOf(-1) }
    var pgnMoves by remember { mutableStateOf(emptyList<String>()) }
    var pgnError by remember { mutableStateOf<String?>(null) }
    var isParsingPgn by remember { mutableStateOf(false) }
    var showGuessLimitDialog by remember { mutableStateOf(false) }
    var guessModeOption by remember { mutableStateOf("both") }
    var isGuessModeOptionExpanded by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val pgnLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        if (uri != null) {
            isParsingPgn = true
            pgnError = null
            availablePgnGames = emptyList()
            pgnGameTitles = emptyList()
            selectedPgnGameIndex = -1
            
            // Use a coroutine to not block the UI thread during parsing
            scope.launch(Dispatchers.IO) {
                try {
                    val context = auth.app.applicationContext
                    context.contentResolver.openInputStream(uri)?.use { inputStream ->
                        val reader = BufferedReader(InputStreamReader(inputStream))
                        val fullText = reader.readText()

                        // Split PGN content into individual games
                        val gamesRaw =
                            fullText.split(Regex("""(?=\[Event ")""")).filter { it.isNotBlank() }
                        val parsedGames = mutableListOf<List<String>>()
                        val titles = mutableListOf<String>()

                        gamesRaw.forEach { gameContent ->
                            val white =
                                Regex("""\[White "(.*?)"\]""").find(gameContent)?.groupValues?.get(
                                    1
                                ) ?: "White"
                            val black =
                                Regex("""\[Black "(.*?)"\]""").find(gameContent)?.groupValues?.get(
                                    1
                                ) ?: "Black"
                            val date =
                                Regex("""\[Date "(.*?)"\]""").find(gameContent)?.groupValues?.get(1)
                                    ?: ""
                            val title = "$white vs $black ($date)".trim()

                            var text = gameContent.replace(Regex("""\[.*?\]"""), "")
                            text = text.replace(Regex(";.*"), "")

                            while (text.contains("{")) {
                                val start = text.indexOf("{")
                                val end = text.indexOf("}", start)
                                if (end == -1) break
                                text = text.substring(0, start) + " " + text.substring(end + 1)
                            }

                            while (text.contains("(")) {
                                var depth = 0
                                var firstOpen = -1
                                var lastClose = -1
                                for (idx in text.indices) {
                                    if (text[idx] == '(') {
                                        if (depth == 0) firstOpen = idx
                                        depth++
                                    } else if (text[idx] == ')') {
                                        depth--
                                        if (depth == 0) {
                                            lastClose = idx
                                            break
                                        }
                                    }
                                }
                                if (firstOpen != -1 && lastClose != -1) {
                                    text = text.substring(
                                        0,
                                        firstOpen
                                    ) + " " + text.substring(lastClose + 1)
                                } else break
                            }

                            text = text.replace(Regex("""\d+\.+"""), " ")
                            text = text.replace(Regex("""\$\d+"""), " ")
                            text = text.replace(Regex("""!|\?"""), "")

                            val moves = text.split(Regex("""\s+"""))
                                .filter { it.isNotBlank() }
                                .filter { token ->
                                    token != "1-0" && token != "0-1" && token != "1/2-1/2" && token != "*"
                                }

                            if (moves.isNotEmpty()) {
                                parsedGames.add(moves)
                                titles.add(title)
                            }
                        }

                        withContext(Dispatchers.Main) {
                            isParsingPgn = false
                            if (parsedGames.isEmpty()) {
                                pgnError = UiText.noMovesFound(uiLanguage)
                            } else {
                                availablePgnGames = parsedGames
                                pgnGameTitles = titles
                                if (parsedGames.size == 1) {
                                    selectedPgnGameIndex = 0
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        isParsingPgn = false
                        pgnError = UiText.pgnError(uiLanguage)
                    }
                    Log.e("VoteChess", "Error reading PGN", e)
                }
            }
        }
    }

    var showMyGamesDialog by remember { mutableStateOf(false) }
    var showActiveGamesDialog by remember { mutableStateOf(false) }
    var showModifyUserDialog by remember { mutableStateOf(false) }
    var showCreateGameDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var gameCodeInput by remember { mutableStateOf("") }
    val joinTeamOptions = listOf("spectator", "white", "black")
    val createTeamOptions = listOf("white", "black")
    var selectedCreateTeam by remember { mutableStateOf(createTeamOptions.first()) }
    var createVoteDurationSec by remember { mutableStateOf(30f) }
    var createGameName by remember { mutableStateOf("") }
    var createTeamExpanded by remember { mutableStateOf(false) }
    var selectedJoinTeam by remember { mutableStateOf(joinTeamOptions.first()) }
    var joinTeamExpanded by remember { mutableStateOf(false) }
    var showFindGameValidation by remember { mutableStateOf(false) }
    var botOpponent by remember { mutableStateOf(false) }
    var isLoadingOpenGames by remember { mutableStateOf(false) }
    var openGamesError by remember { mutableStateOf<String?>(null) }
    var openGames by remember { mutableStateOf(emptyList<OpenGameItem>()) }
    var showOpenGamesDialog by remember { mutableStateOf(false) }
    val isBusy = isCreatingGame || isJoiningGame

    fun loadOpenGames() {
        if (isLoadingOpenGames) return
        isLoadingOpenGames = true
        openGamesError = null
        functions
            .getHttpsCallable("searchOpenGames")
            .call()
            .addOnSuccessListener { result ->
                isLoadingOpenGames = false
                val data = result.data as? Map<*, *>
                val gamesList = data?.get("games") as? List<Map<String, Any>>
                if (gamesList != null) {
                    openGames = gamesList.map {
                        OpenGameItem(
                            gameId = it["gameId"] as? String ?: "",
                            gameCode = it["gameCode"] as? String ?: "",
                            gameName = it["gameName"] as? String ?: "",
                            botTeam = it["botTeam"] as? String
                        )
                    }
                }
            }
            .addOnFailureListener {
                isLoadingOpenGames = false
                openGamesError = it.message ?: "Error loading open games"
            }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = UiText.loggedUser(uiLanguage, username),
                style = MaterialTheme.typography.labelSmall
            )
            if (isPremiumUser) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = CircleShape,
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Text(
                        text = "PREMIUM",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(
                onClick = {
                    showCreateGameDialog = true
                    createTeamExpanded = false
                    createVoteDurationSec = 30f
                    createGameName = ""
                    botOpponent = false
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth(0.85f)
            ) {
                Text(
                    if (isCreatingGame) UiText.creatingGame(uiLanguage)
                    else UiText.createGame(uiLanguage)
                )
            }

            Button(
                onClick = {
                    showFindGameDialog = true
                    showFindGameValidation = false
                    joinTeamExpanded = false
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .padding(top = 12.dp)
            ) {
                Text(
                    if (isJoiningGame) UiText.joiningGame(uiLanguage) else UiText.findGame(
                        uiLanguage
                    )
                )
            }

            Button(
                onClick = {
                    if (!isPremiumUser) {
                        val prefs =
                            context.getSharedPreferences("guess_mode_prefs", Context.MODE_PRIVATE)
                        val today = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
                        val lastDate = prefs.getString("last_guess_date", "")
                        var count = prefs.getInt("guess_count", 0)

                        if (lastDate == today) {
                            if (count >= 3) {
                                showGuessLimitDialog = true
                                return@Button
                            }
                        } else {
                            count = 0
                        }
                    }
                    availablePgnGames = emptyList()
                    pgnGameTitles = emptyList()
                    selectedPgnGameIndex = -1
                    showSelectGameDialog = true
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .padding(top = 12.dp)
            ) {
                Text(UiText.guessMoves(uiLanguage))
            }

            Button(
                onClick = {
                    onMessagesClick()
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .padding(top = 12.dp)
            ) {
                Text(UiText.messages(uiLanguage))
            }

            Button(
                onClick = {
                    showModifyUserDialog = true
                },
                enabled = !isBusy && !isUpdatingUser,
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .padding(top = 12.dp)
            ) {
                Text(UiText.modifyUser(uiLanguage))
            }

            Button(
                onClick = {
                    showLogoutDialog = true
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .padding(top = 12.dp)
            ) {
                Text(UiText.logout(uiLanguage))
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text(UiText.logout(uiLanguage)) },
            text = { Text(UiText.logoutQuestion(uiLanguage)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onLogoutClick()
                    }
                ) {
                    Text(UiText.logout(uiLanguage))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(UiText.cancel(uiLanguage))
                }
            }
        )
    }

    if (showFindGameDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isJoiningGame) {
                    showFindGameDialog = false
                }
            },
            title = { Text(UiText.findGame(uiLanguage)) },
            text = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = gameCodeInput,
                            onValueChange = {
                                gameCodeInput = it.uppercase()
                                showFindGameValidation = false
                            },
                            label = { Text(UiText.gameCodeLabel(uiLanguage)) },
                            isError = showFindGameValidation && gameCodeInput.trim().isBlank(),
                            supportingText = {
                                if (showFindGameValidation && gameCodeInput.trim().isBlank()) {
                                    Text(UiText.joinGameNeedCode(uiLanguage))
                                }
                            },
                            singleLine = true,
                            enabled = !isJoiningGame,
                            modifier = Modifier.weight(1f)
                        )

                        IconButton(
                            onClick = {
                                loadOpenGames()
                                showOpenGamesDialog = true
                            },
                            enabled = !isJoiningGame,
                            modifier = Modifier.padding(start = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = UiText.openGamesTitle(uiLanguage)
                            )
                        }

                        IconButton(
                            onClick = {
                                onLoadMyGames()
                                showMyGamesDialog = true
                            },
                            enabled = !isJoiningGame,
                            modifier = Modifier.padding(start = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = UiText.myGamesTitle(uiLanguage)
                            )
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = joinTeamExpanded,
                        onExpandedChange = {
                            if (!isJoiningGame) {
                                joinTeamExpanded = !joinTeamExpanded
                            }
                        },
                        modifier = Modifier.padding(top = 12.dp)
                    ) {
                        OutlinedTextField(
                            value = UiText.teamName(uiLanguage, selectedJoinTeam),
                            onValueChange = {},
                            readOnly = true,
                            enabled = !isJoiningGame,
                            label = { Text(UiText.joinTeamLabel(uiLanguage)) },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = joinTeamExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )

                        ExposedDropdownMenu(
                            expanded = joinTeamExpanded,
                            onDismissRequest = { joinTeamExpanded = false }
                        ) {
                            joinTeamOptions.forEach { team ->
                                DropdownMenuItem(
                                    text = { Text(UiText.teamName(uiLanguage, team)) },
                                    onClick = {
                                        selectedJoinTeam = team
                                        joinTeamExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (gameCodeInput.trim().isBlank()) {
                            showFindGameValidation = true
                            return@TextButton
                        }

                        showFindGameDialog = false
                        onFindGameClick(gameCodeInput, selectedJoinTeam)
                    },
                    enabled = !isJoiningGame
                ) {
                    Text(UiText.findGame(uiLanguage))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showFindGameDialog = false },
                    enabled = !isJoiningGame
                ) {
                    Text(UiText.cancel(uiLanguage))
                }
            }
        )
    }

    if (showMyGamesDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isLoadingMyGames) {
                    showMyGamesDialog = false
                }
            },
            title = { Text(UiText.myGamesTitle(uiLanguage)) },
            text = {
                val finishedGames = myParticipatedGames.filter { !it.isActive }
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (isLoadingMyGames) {
                        Text(UiText.myGamesLoading(uiLanguage))
                    } else if (!myGamesError.isNullOrBlank()) {
                        Text(myGamesError.orEmpty())
                    } else if (finishedGames.isEmpty()) {
                        Text(UiText.myGamesEmpty(uiLanguage))
                    } else {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = UiText.myGamesColCode(uiLanguage),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = UiText.myGamesColName(uiLanguage),
                                modifier = Modifier.weight(2f),
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = UiText.myGamesColDate(uiLanguage),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = UiText.myGamesColResult(uiLanguage),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }

                        finishedGames.forEach { game ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                                    .clickable {
                                        gameCodeInput = game.gameCode.uppercase()
                                        showFindGameValidation = false
                                        showMyGamesDialog = false
                                    }
                            ) {
                                Text(
                                    text = game.gameCode,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = game.gameName.ifBlank { UiText.gameNameNoName(uiLanguage) },
                                    modifier = Modifier.weight(2f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = formatGameDate(uiLanguage, game.timestampMs),
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = game.result,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMyGamesDialog = false }, enabled = !isLoadingMyGames) {
                    Text(UiText.close(uiLanguage))
                }
            }
        )
    }

    if (showOpenGamesDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isLoadingOpenGames) {
                    showOpenGamesDialog = false
                }
            },
            title = { Text(UiText.openGamesTitle(uiLanguage)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (isLoadingOpenGames) {
                        Text(UiText.openGamesLoading(uiLanguage))
                    } else if (!openGamesError.isNullOrBlank()) {
                        Text(openGamesError.orEmpty())
                    } else if (openGames.isEmpty()) {
                        Text(UiText.openGamesEmpty(uiLanguage))
                    } else {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = UiText.openGamesColName(uiLanguage),
                                modifier = Modifier.weight(2f),
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = UiText.openGamesColCode(uiLanguage),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        openGames.forEach { game ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                                    .clickable {
                                        gameCodeInput = game.gameCode.uppercase()
                                        showFindGameValidation = false
                                        showOpenGamesDialog = false
                                    }
                            ) {
                                val displayName = game.gameName.ifBlank {
                                    UiText.gameNameNoName(uiLanguage)
                                } + if (game.botTeam != null) " 🤖" else ""
                                Text(
                                    text = displayName,
                                    modifier = Modifier.weight(2f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = game.gameCode,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showOpenGamesDialog = false },
                    enabled = !isLoadingOpenGames
                ) {
                    Text(UiText.close(uiLanguage))
                }
            }
        )
    }

    if (showActiveGamesDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isLoadingMyGames) {
                    showActiveGamesDialog = false
                }
            },
            title = { Text(UiText.myActiveGamesTitle(uiLanguage)) },
            text = {
                val activeGames = myParticipatedGames.filter { it.isActive }
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (isLoadingMyGames) {
                        Text(UiText.myGamesLoading(uiLanguage))
                    } else if (!myGamesError.isNullOrBlank()) {
                        Text(myGamesError.orEmpty())
                    } else if (activeGames.isEmpty()) {
                        Text(UiText.myActiveGamesEmpty(uiLanguage))
                    } else {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = UiText.myGamesColCode(uiLanguage),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = UiText.myGamesColName(uiLanguage),
                                modifier = Modifier.weight(2f),
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = UiText.myGamesColDate(uiLanguage),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }

                        activeGames.forEach { game ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                                    .clickable {
                                        gameCodeInput = game.gameCode.uppercase()
                                        showFindGameValidation = false
                                        showActiveGamesDialog = false
                                    }
                            ) {
                                Text(
                                    text = game.gameCode,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = game.gameName.ifBlank { UiText.gameNameNoName(uiLanguage) },
                                    modifier = Modifier.weight(2f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = formatGameDate(uiLanguage, game.timestampMs),
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showActiveGamesDialog = false },
                    enabled = !isLoadingMyGames
                ) {
                    Text(UiText.close(uiLanguage))
                }
            }
        )
    }

    if (showCreateGameDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isCreatingGame) {
                    showCreateGameDialog = false
                }
            },
            title = { Text(UiText.createGame(uiLanguage)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = createGameName,
                        onValueChange = { if (it.length <= 50) createGameName = it },
                        label = { Text(UiText.gameNameLabel(uiLanguage)) },
                        placeholder = { Text(UiText.gameNamePlaceholder(uiLanguage)) },
                        singleLine = true,
                        enabled = !isCreatingGame,
                        modifier = Modifier.fillMaxWidth()
                    )

                    ExposedDropdownMenuBox(
                        expanded = createTeamExpanded,
                        onExpandedChange = {
                            if (!isCreatingGame) {
                                createTeamExpanded = !createTeamExpanded
                            }
                        }
                    ) {
                        OutlinedTextField(
                            value = UiText.teamName(uiLanguage, selectedCreateTeam),
                            onValueChange = {},
                            readOnly = true,
                            enabled = !isCreatingGame,
                            label = { Text(UiText.joinTeamLabel(uiLanguage)) },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = createTeamExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )

                        ExposedDropdownMenu(
                            expanded = createTeamExpanded,
                            onDismissRequest = { createTeamExpanded = false }
                        ) {
                            createTeamOptions.forEach { team ->
                                DropdownMenuItem(
                                    text = { Text(UiText.teamName(uiLanguage, team)) },
                                    onClick = {
                                        selectedCreateTeam = team
                                        createTeamExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Text(
                        text = UiText.roundDuration(uiLanguage, createVoteDurationSec.toInt()),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 12.dp)
                    )

                    Slider(
                        value = createVoteDurationSec,
                        onValueChange = { createVoteDurationSec = it },
                        valueRange = 10f..120f,
                        enabled = !isCreatingGame
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = UiText.botOpponent(uiLanguage),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Switch(
                            checked = botOpponent,
                            onCheckedChange = { botOpponent = it },
                            enabled = !isCreatingGame
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCreateGameDialog = false
                        val computedBotTeam = if (botOpponent) {
                            if (selectedCreateTeam == "white") "black" else "white"
                        } else null
                        onCreateGameClick(
                            selectedCreateTeam,
                            createVoteDurationSec.toInt().coerceIn(10, 120),
                            computedBotTeam,
                            createGameName.trim()
                        )
                    },
                    enabled = !isCreatingGame
                ) {
                    Text(UiText.createGame(uiLanguage))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCreateGameDialog = false },
                    enabled = !isCreatingGame
                ) {
                    Text(UiText.cancel(uiLanguage))
                }
            }
        )
    }

    if (showModifyUserDialog) {
        ModifyUserDialog(
            email = userEmail,
            initialName = initialName,
            initialLastName = initialLastName,
            initialLanguage = initialLanguage,
            uiLanguage = uiLanguage,
            isSaving = isUpdatingUser,
            isPasswordBusy = isChangingPassword,
            onDismiss = {
                if (!isUpdatingUser) {
                    showModifyUserDialog = false
                }
            },
            onConfirm = { name, lastName, language ->
                onUpdateUserClick(name, lastName, language)
                if (!isUpdatingUser) {
                    showModifyUserDialog = false
                }
            },
            onChangePasswordRequest = {
                if (!isChangingPassword) {
                    showChangePasswordDialog = true
                }
            }
        )
    }

    if (showChangePasswordDialog) {
        ChangePasswordDialog(
            uiLanguage = uiLanguage,
            isSaving = isChangingPassword,
            onDismiss = {
                if (!isChangingPassword) {
                    showChangePasswordDialog = false
                }
            },
            onConfirm = { currentPassword, newPassword, confirmPassword ->
                onChangePasswordClick(currentPassword, newPassword, confirmPassword)
            }
        )
    }

    if (showGuessMovesDialog) {
        AlertDialog(
            onDismissRequest = { showGuessMovesDialog = false },
            title = { Text(UiText.guessMoves(uiLanguage)) },
            text = {
                Column(modifier = Modifier.height(400.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Text(
                            text = UiText.teamName(uiLanguage, "white"),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        VerticalDivider(modifier = Modifier.height(24.dp))
                        Text(
                            text = UiText.teamName(uiLanguage, "black"),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                    HorizontalDivider()
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(pgnMoves.chunked(2)) { pair ->
                            val white = pair.getOrNull(0) ?: ""
                            val black = pair.getOrNull(1) ?: ""
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                            ) {
                                Text(
                                    text = white,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(8.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                VerticalDivider(modifier = Modifier.fillMaxHeight())
                                Text(
                                    text = black,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(8.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                            HorizontalDivider()
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedCard(
                            onClick = { isGuessModeOptionExpanded = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = when (guessModeOption) {
                                    "white" -> UiText.guessModeGuessWhite(uiLanguage)
                                    "black" -> UiText.guessModeGuessBlack(uiLanguage)
                                    else -> UiText.guessModeGuessBoth(uiLanguage)
                                },
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = isGuessModeOptionExpanded,
                            onDismissRequest = { isGuessModeOptionExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(UiText.guessModeGuessWhite(uiLanguage)) },
                                onClick = {
                                    guessModeOption = "white"; isGuessModeOptionExpanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(UiText.guessModeGuessBlack(uiLanguage)) },
                                onClick = {
                                    guessModeOption = "black"; isGuessModeOptionExpanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(UiText.guessModeGuessBoth(uiLanguage)) },
                                onClick = {
                                    guessModeOption = "both"; isGuessModeOptionExpanded = false
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Row {
                    TextButton(
                        onClick = {
                            if (!isPremiumUser) {
                                val prefs = context.getSharedPreferences(
                                    "guess_mode_prefs",
                                    Context.MODE_PRIVATE
                                )
                                val today = SimpleDateFormat(
                                    "yyyyMMdd",
                                    Locale.getDefault()
                                ).format(Date())
                                val lastDate = prefs.getString("last_guess_date", "")
                                val count =
                                    if (lastDate == today) prefs.getInt("guess_count", 0) else 0
                                if (count >= 3 && !isPremiumUser) {
                                    showGuessLimitDialog = true
                                    showGuessMovesDialog = false
                                    return@TextButton
                                }
                                if (!isPremiumUser) {
                                    prefs.edit().putString("last_guess_date", today)
                                        .putInt("guess_count", count + 1).apply()
                                }
                            }
                            showGuessMovesDialog = false
                            val intent = Intent(context, ChessActivity::class.java).apply {
                                putExtra(ChessActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                                putExtra(ChessActivity.EXTRA_IS_GUESS_MODE, true)
                                putExtra(ChessActivity.EXTRA_IS_PREMIUM, isPremiumUser)
                                putStringArrayListExtra(
                                    ChessActivity.EXTRA_PGN_MOVES,
                                    ArrayList(pgnMoves)
                                )
                                putExtra(ChessActivity.EXTRA_GUESS_MODE_OPTION, guessModeOption)
                            }
                            context.startActivity(intent)
                        }
                    ) {
                        Text(UiText.startGame(uiLanguage))
                    }
                    TextButton(onClick = { showGuessMovesDialog = false }) {
                        Text(UiText.close(uiLanguage))
                    }
                }
            }
        )
    }

    if (pgnError != null) {
        AlertDialog(
            onDismissRequest = { pgnError = null },
            title = { Text(UiText.pgnError(uiLanguage)) },
            text = { Text(pgnError ?: "") },
            confirmButton = {
                TextButton(onClick = { pgnError = null }) {
                    Text(UiText.close(uiLanguage))
                }
            }
        )
    }

    if (showGuessLimitDialog) {
        AlertDialog(
            onDismissRequest = { showGuessLimitDialog = false },
            title = { Text(UiText.premiumTitle(uiLanguage)) },
            text = { Text(UiText.guessLimitReached(uiLanguage)) },
            confirmButton = {
                TextButton(onClick = { showGuessLimitDialog = false }) {
                    Text(UiText.close(uiLanguage))
                }
            }
        )
    }

    if (showSelectGameDialog) {
        var isGameListExpanded by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = {
                if (!isParsingPgn) {
                    showSelectGameDialog = false
                }
            },
            title = { Text(UiText.guessMoves(uiLanguage)) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (isParsingPgn) {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                        Text(
                            text = UiText.loadingPgn(uiLanguage),
                            modifier = Modifier.padding(top = 8.dp).align(Alignment.CenterHorizontally)
                        )
                    } else {
                        Button(
                            onClick = { pgnLauncher.launch("*/*") },
                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                        ) {
                            Text(UiText.uploadPgn(uiLanguage))
                        }

                        ExposedDropdownMenuBox(
                            expanded = isGameListExpanded,
                            onExpandedChange = { isGameListExpanded = !isGameListExpanded },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = if (selectedPgnGameIndex >= 0) pgnGameTitles[selectedPgnGameIndex] else "",
                                onValueChange = {},
                                readOnly = true,
                                enabled = pgnGameTitles.isNotEmpty(),
                                label = { Text(UiText.selectPgn(uiLanguage)) },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = isGameListExpanded)
                                },
                                modifier = Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )

                            ExposedDropdownMenu(
                                expanded = isGameListExpanded,
                                onDismissRequest = { isGameListExpanded = false }
                            ) {
                                pgnGameTitles.forEachIndexed { index, title ->
                                    DropdownMenuItem(
                                        text = { Text(title) },
                                        onClick = {
                                            selectedPgnGameIndex = index
                                            isGameListExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pgnMoves = availablePgnGames[selectedPgnGameIndex]
                        showSelectGameDialog = false
                        showGuessMovesDialog = true
                    },
                    enabled = selectedPgnGameIndex >= 0 && !isParsingPgn
                ) {
                    Text(UiText.startGame(uiLanguage))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSelectGameDialog = false },
                    enabled = !isParsingPgn
                ) {
                    Text(UiText.cancel(uiLanguage))
                }
            }
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModifyUserDialog(
    email: String,
    initialName: String,
    initialLastName: String,
    initialLanguage: AppLanguage,
    uiLanguage: AppLanguage,
    isSaving: Boolean,
    isPasswordBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String, AppLanguage) -> Unit,
    onChangePasswordRequest: () -> Unit
) {
    val languages = listOf(AppLanguage.Spanish, AppLanguage.English)
    var name by remember { mutableStateOf(initialName) }
    var lastName by remember { mutableStateOf(initialLastName) }
    var language by remember { mutableStateOf(initialLanguage) }
    var languageExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.modifyUserTitle(uiLanguage)) },
        text = {
            Column {
                OutlinedTextField(
                    value = email,
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    label = { Text(UiText.email(uiLanguage)) },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    enabled = !isSaving,
                    label = { Text(UiText.name(uiLanguage)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                )

                OutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it },
                    enabled = !isSaving,
                    label = { Text(UiText.lastName(uiLanguage)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                )

                ExposedDropdownMenuBox(
                    expanded = languageExpanded,
                    onExpandedChange = {
                        if (!isSaving) {
                            languageExpanded = !languageExpanded
                        }
                    },
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    OutlinedTextField(
                        value = UiText.languageName(language, uiLanguage),
                        onValueChange = {},
                        readOnly = true,
                        enabled = !isSaving,
                        label = { Text(UiText.language(uiLanguage)) },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = languageExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )

                    ExposedDropdownMenu(
                        expanded = languageExpanded,
                        onDismissRequest = { languageExpanded = false }
                    ) {
                        languages.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(UiText.languageName(item, uiLanguage)) },
                                onClick = {
                                    language = item
                                    languageExpanded = false
                                }
                            )
                        }
                    }
                }

                TextButton(
                    onClick = onChangePasswordRequest,
                    enabled = !isSaving && !isPasswordBusy,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(top = 8.dp)
                ) {
                    Text(UiText.changePassword(uiLanguage))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(name, lastName, language)
                },
                enabled = !isSaving
            ) {
                Text(UiText.saveChanges(uiLanguage))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text(UiText.cancel(uiLanguage))
            }
        }
    )
}

@Composable
private fun ChangePasswordDialog(
    uiLanguage: AppLanguage,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.changePasswordTitle(uiLanguage)) },
        text = {
            Column {
                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = { currentPassword = it },
                    label = { Text(UiText.currentPassword(uiLanguage)) },
                    visualTransformation = PasswordVisualTransformation(),
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text(UiText.newPassword(uiLanguage)) },
                    visualTransformation = PasswordVisualTransformation(),
                    enabled = !isSaving,
                    supportingText = { Text(UiText.newPasswordHint(uiLanguage)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                )

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text(UiText.confirmPassword(uiLanguage)) },
                    visualTransformation = PasswordVisualTransformation(),
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(currentPassword, newPassword, confirmPassword) },
                enabled = !isSaving
            ) {
                Text(UiText.changePassword(uiLanguage))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text(UiText.cancel(uiLanguage))
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
fun LoginScreenPreview() {
    TeamVoteChessTheme {
        LoginScreen()
    }
}

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    TeamVoteChessTheme {
        HomeScreen(
            username = "Sergio",
            userEmail = "sergio@example.com",
            initialName = "Sergio",
            initialLastName = "MC",
            initialLanguage = AppLanguage.Spanish,
            onCreateGameClick = { _, _, _, _ -> }
        )
    }
}
