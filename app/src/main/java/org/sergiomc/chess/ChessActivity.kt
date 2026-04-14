package org.sergiomc.chess

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import org.sergiomc.chess.ui.theme.TeamVoteChessTheme
import java.util.*

class ChessActivity : ComponentActivity() {
    companion object {
        const val EXTRA_LANGUAGE_CODE = "extra_language_code"
        const val EXTRA_GAME_ID = "extra_game_id"
        const val EXTRA_GAME_CODE = "extra_game_code"
        const val EXTRA_PLAYER_TEAM = "extra_player_team"
        const val EXTRA_IS_GUESS_MODE = "extra_is_guess_mode"
        const val EXTRA_PGN_MOVES = "extra_pgn_moves"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UiText.init(applicationContext)
        enableEdgeToEdge()
        val appLanguage = AppLanguage.fromCode(intent.getStringExtra(EXTRA_LANGUAGE_CODE))
        val gameId = intent.getStringExtra(EXTRA_GAME_ID)
        val gameCode = intent.getStringExtra(EXTRA_GAME_CODE)
        val playerTeam = intent.getStringExtra(EXTRA_PLAYER_TEAM)
        val isGuessMode = intent.getBooleanExtra(EXTRA_IS_GUESS_MODE, false)
        val pgnMoves = intent.getStringArrayListExtra(EXTRA_PGN_MOVES)
        setContent {
            TeamVoteChessTheme {
                ChessScreen(
                    uiLanguage = appLanguage,
                    gameId = gameId,
                    gameCode = gameCode,
                    playerTeamExtra = playerTeam,
                    isGuessMode = isGuessMode,
                    pgnMoves = pgnMoves,
                    onExit = { finish() }
                )
            }
        }
    }
}

private enum class PieceColor { White, Black }

private enum class PieceType { King, Queen, Rook, Bishop, Knight, Pawn }

private data class Piece(val color: PieceColor, val type: PieceType)

private data class RoundVoteHistoryItem(
    val round: Int,
    val team: String,
    val selectedMove: String,
    val votesByUid: Map<String, String>
)

private data class ColorOption(val key: String, val color: Color)

private val whitePieceOptions = listOf(
    ColorOption("white", Color.White),
    ColorOption("off_white", Color(0xFFF0F0F0)),
    ColorOption("light_gray", Color(0xFFD3D3D3)),
    ColorOption("yellow", Color(0xFFFFF176)),
    ColorOption("blue", Color(0xFF81D4FA))
)

private val blackPieceOptions = listOf(
    ColorOption("black", Color.Black),
    ColorOption("dark_gray", Color(0xFF424242)),
    ColorOption("brown", Color(0xFF5D4037)),
    ColorOption("red", Color(0xFFC62828)),
    ColorOption("indigo", Color(0xFF303F9F))
)

private val lightSquareOptions = listOf(
    ColorOption("cream", Color(0xFFF0D9B5)),
    ColorOption("white", Color.White),
    ColorOption("light_blue", Color(0xFFB3E5FC)),
    ColorOption("light_green", Color(0xFFDCEDC8)),
    ColorOption("sand", Color(0xFFF4A460))
)

private val darkSquareOptions = listOf(
    ColorOption("brown", Color(0xFFB58863)),
    ColorOption("dark_gray", Color(0xFF757575)),
    ColorOption("dark_blue", Color(0xFF0288D1)),
    ColorOption("dark_green", Color(0xFF689F38)),
    ColorOption("slate", Color(0xFF708090))
)

private const val CHESS_PREFS = "chess_prefs"
private const val KEY_PIECE_SIZE = "piece_size"
private const val KEY_WHITE_PIECE = "white_piece"
private const val KEY_BLACK_PIECE = "black_piece"
private const val KEY_LIGHT_SQUARE = "light_square"
private const val KEY_DARK_SQUARE = "dark_square"

private const val DEFAULT_WHITE_PIECE_KEY = "white"
private const val DEFAULT_BLACK_PIECE_KEY = "black"
private const val DEFAULT_LIGHT_SQUARE_KEY = "cream"
private const val DEFAULT_DARK_SQUARE_KEY = "brown"

private data class BoardUiSettings(
    val pieceSize: Float,
    val whitePieceKey: String,
    val blackPieceKey: String,
    val lightSquareKey: String,
    val darkSquareKey: String
)

private fun loadBoardUiSettings(context: Context): BoardUiSettings {
    val prefs = context.getSharedPreferences(CHESS_PREFS, Context.MODE_PRIVATE)
    return BoardUiSettings(
        pieceSize = prefs.getFloat(KEY_PIECE_SIZE, 0.9f),
        whitePieceKey = prefs.getString(KEY_WHITE_PIECE, DEFAULT_WHITE_PIECE_KEY) ?: DEFAULT_WHITE_PIECE_KEY,
        blackPieceKey = prefs.getString(KEY_BLACK_PIECE, DEFAULT_BLACK_PIECE_KEY) ?: DEFAULT_BLACK_PIECE_KEY,
        lightSquareKey = prefs.getString(KEY_LIGHT_SQUARE, DEFAULT_LIGHT_SQUARE_KEY) ?: DEFAULT_LIGHT_SQUARE_KEY,
        darkSquareKey = prefs.getString(KEY_DARK_SQUARE, DEFAULT_DARK_SQUARE_KEY) ?: DEFAULT_DARK_SQUARE_KEY
    )
}

private fun saveBoardUiSettings(context: Context, settings: BoardUiSettings) {
    val prefs = context.getSharedPreferences(CHESS_PREFS, Context.MODE_PRIVATE)
    prefs.edit()
        .putFloat(KEY_PIECE_SIZE, settings.pieceSize)
        .putString(KEY_WHITE_PIECE, settings.whitePieceKey)
        .putString(KEY_BLACK_PIECE, settings.blackPieceKey)
        .putString(KEY_LIGHT_SQUARE, settings.lightSquareKey)
        .putString(KEY_DARK_SQUARE, settings.darkSquareKey)
        .apply()
}

private fun colorForKey(options: List<ColorOption>, key: String, defaultKey: String): Color {
    return options.find { it.key == key }?.color
        ?: options.find { it.key == defaultKey }?.color
        ?: options.first().color
}

private fun keyForColor(options: List<ColorOption>, color: Color, defaultKey: String): String {
    return options.find { it.color == color }?.key ?: defaultKey
}

private fun pieceColorFromTeam(team: String): PieceColor? {
    return when (team) {
        "white" -> PieceColor.White
        "black" -> PieceColor.Black
        else -> null
    }
}

private fun boardSquare(row: Int, col: Int): String {
    val file = ('a' + col).toString()
    val rank = (8 - row).toString()
    return file + rank
}

private fun encodeVoteMove(from: Pair<Int, Int>, to: Pair<Int, Int>): String {
    return boardSquare(from.first, from.second) + boardSquare(to.first, to.second)
}

private fun pieceFromFenChar(c: Char): Piece? {
    val color = if (c.isUpperCase()) PieceColor.White else PieceColor.Black
    val type = when (c.lowercaseChar()) {
        'k' -> PieceType.King
        'q' -> PieceType.Queen
        'r' -> PieceType.Rook
        'b' -> PieceType.Bishop
        'n' -> PieceType.Knight
        'p' -> PieceType.Pawn
        else -> return null
    }
    return Piece(color, type)
}

private fun boardFromFen(fen: String): Array<Array<Piece?>>? {
    try {
        val board = Array(8) { arrayOfNulls<Piece>(8) }
        val parts = fen.split(" ")
        if (parts.isEmpty()) return null
        val rows = parts[0].split("/")
        if (rows.size != 8) return null

        for (r in 0 until 8) {
            var c = 0
            for (char in rows[r]) {
                if (char.isDigit()) {
                    c += char.digitToInt()
                } else {
                    board[r][c] = pieceFromFenChar(char)
                    c++
                }
            }
        }
        return board
    } catch (e: Exception) {
        return null
    }
}

private fun mapSubmitVoteErrorMessage(e: Exception?, uiLanguage: AppLanguage): String {
    if (e !is FirebaseFunctionsException) return UiText.voteSubmitError(uiLanguage)
    return when (e.code) {
        FirebaseFunctionsException.Code.FAILED_PRECONDITION -> {
            val msg = e.message ?: ""
            when {
                msg.contains("not active", ignoreCase = true) -> UiText.joinGameClosed(uiLanguage)
                msg.contains("waiting for players", ignoreCase = true) -> UiText.gameNotStarted(uiLanguage)
                msg.contains("not your turn", ignoreCase = true) -> UiText.voteWaitTurn(uiLanguage)
                msg.contains("already voted", ignoreCase = true) -> UiText.voteAlreadySubmitted(uiLanguage)
                msg.contains("spectators cannot vote", ignoreCase = true) -> UiText.voteSpectatorBlocked(uiLanguage)
                else -> UiText.voteSubmitError(uiLanguage)
            }
        }
        else -> UiText.voteSubmitError(uiLanguage)
    }
}

private fun displayMemberName(uid: String, namesByUid: Map<String, String>): String {
    return namesByUid[uid] ?: uid.take(8)
}

private fun buildMemberName(firstName: String?, lastName: String?, displayName: String?, uid: String): String {
    val full = listOfNotNull(firstName, lastName).joinToString(" ").trim()
    return when {
        full.isNotBlank() -> full
        !displayName.isNullOrBlank() -> displayName
        else -> uid.take(8)
    }
}

private fun submitVoteDebugInfo(e: Exception?): String {
    if (e == null) return "No error"
    if (e is FirebaseFunctionsException) {
        return "Functions Error: Code=${e.code}, Msg=${e.message}, Details=${e.details}"
    }
    return "Error: ${e.message}"
}

private fun isDebuggableApp(context: Context): Boolean {
    return (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
}

private fun mapCloseRoundErrorMessage(e: Exception?, uiLanguage: AppLanguage): String {
    if (e !is FirebaseFunctionsException) return UiText.closeRoundError(uiLanguage)
    return when (e.code) {
        FirebaseFunctionsException.Code.FAILED_PRECONDITION -> {
            val msg = e.message ?: ""
            if (msg.contains("Voting is still open", ignoreCase = true)) {
                UiText.closeRoundWaitTimer(uiLanguage)
            } else {
                UiText.closeRoundError(uiLanguage)
            }
        }
        FirebaseFunctionsException.Code.PERMISSION_DENIED,
        FirebaseFunctionsException.Code.UNAUTHENTICATED -> UiText.closeRoundCreatorOnly(uiLanguage)
        else -> UiText.closeRoundError(uiLanguage)
    }
}

@Composable
private fun ChessScreen(
    uiLanguage: AppLanguage,
    gameId: String?,
    gameCode: String?,
    playerTeamExtra: String?,
    isGuessMode: Boolean = false,
    pgnMoves: List<String>? = null,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val initialSettings = remember { loadBoardUiSettings(context) }
    val isOnlineGame = !gameId.isNullOrBlank()
    val auth = remember { FirebaseAuth.getInstance() }
    val firestore = remember { FirebaseFirestore.getInstance() }
    val functions = remember { FirebaseFunctions.getInstance("europe-west1") }
    val currentUid = auth.currentUser?.uid

    var board by remember { mutableStateOf(initialBoard()) }
    var currentTurn by remember { mutableStateOf(PieceColor.White) }
    var selectedSquare by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var validMoves by remember { mutableStateOf(emptySet<Pair<Int, Int>>()) }
    var moveHistory by remember { mutableStateOf(emptyList<Pair<Pair<Int, Int>, Pair<Int, Int>>>()) }
    var gameStatus by remember { mutableStateOf("") }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showMembersDialog by remember { mutableStateOf(false) }
    var showTeamVotesDialog by remember { mutableStateOf(false) }
    var showRoundVotesHistoryDialog by remember { mutableStateOf(false) }
    var isSubmittingVote by remember { mutableStateOf(false) }
    var isClosingRound by remember { mutableStateOf(false) }
    var isRefreshingGame by remember { mutableStateOf(false) }
    var onlineTurn by remember { mutableStateOf("white") }
    var onlineVoteRound by remember { mutableStateOf(0) }
    var onlineGameName by remember { mutableStateOf("") }
    var onlineRoundDurationSec by remember { mutableStateOf(30) }
    var onlineStatus by remember { mutableStateOf("active") }
    var onlineLastMove by remember { mutableStateOf<String?>(null) }
    var onlineDeadlineMs by remember { mutableStateOf<Long?>(null) }
    var secondsRemaining by remember { mutableStateOf<Long?>(null) }
    var gameCreatorUid by remember { mutableStateOf<String?>(null) }
    var onlineWinnerTeam by remember { mutableStateOf<String?>(null) }
    var onlineDrawReason by remember { mutableStateOf<String?>(null) }
    var showGameFinishedDialog by remember { mutableStateOf(false) }
    var shownFinishedState by remember { mutableStateOf<String?>(null) }
    var playerTeam by remember { mutableStateOf(playerTeamExtra ?: "spectator") }

    // Guess Mode State
    var currentGuessIndex by remember { mutableStateOf(0) }
    var correctGuesses by remember { mutableStateOf(0) }
    var wrongGuesses by remember { mutableStateOf(0) }
    var lastGuessFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) } // (isCorrect, move)
    var showRetryDialog by remember { mutableStateOf(false) }
    var pendingGuessMove by remember { mutableStateOf<Pair<Pair<Int, Int>, Pair<Int, Int>>?>(null) }
    var hasAlreadyFailedCurrentMove by remember { mutableStateOf(false) }

    var botTeam by remember { mutableStateOf<String?>(null) }
    var hasVotedAsBotThisRound by remember { mutableStateOf(false) }
    var whiteMemberUids by remember { mutableStateOf(emptyList<String>()) }
    var blackMemberUids by remember { mutableStateOf(emptyList<String>()) }
    var memberNamesByUid by remember { mutableStateOf(mapOf<String, String>()) }
    var teamVotesByUid by remember { mutableStateOf(mapOf<String, String>()) }
    var roundVotesHistory by remember { mutableStateOf(emptyList<RoundVoteHistoryItem>()) }
    var hasVotedThisRound by remember { mutableStateOf(false) }
    var transientMessage by remember { mutableStateOf<String?>(null) }
    var historyViewRound by remember { mutableStateOf<Int?>(null) }
    var showHistoryRoundVotesDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    var pieceSize by remember { mutableStateOf(initialSettings.pieceSize) }
    var whitePieceColor by remember {
        mutableStateOf(colorForKey(whitePieceOptions, initialSettings.whitePieceKey, DEFAULT_WHITE_PIECE_KEY))
    }
    var blackPieceColor by remember {
        mutableStateOf(colorForKey(blackPieceOptions, initialSettings.blackPieceKey, DEFAULT_BLACK_PIECE_KEY))
    }
    var lightSquareColor by remember {
        mutableStateOf(colorForKey(lightSquareOptions, initialSettings.lightSquareKey, DEFAULT_LIGHT_SQUARE_KEY))
    }
    var darkSquareColor by remember {
        mutableStateOf(colorForKey(darkSquareOptions, initialSettings.darkSquareKey, DEFAULT_DARK_SQUARE_KEY))
    }

    fun applyGameSnapshot(gameSnapshot: com.google.firebase.firestore.DocumentSnapshot) {
        onlineTurn = gameSnapshot.getString("turn") ?: "white"
        onlineVoteRound = (gameSnapshot.getLong("voteRound") ?: 0L).toInt()
        onlineGameName = gameSnapshot.getString("gameName").orEmpty()
        onlineRoundDurationSec = (gameSnapshot.getLong("voteDurationSec") ?: 30L)
            .toInt()
            .coerceIn(10, 120)
        onlineStatus = gameSnapshot.getString("status") ?: "active"
        gameCreatorUid = gameSnapshot.getString("createdBy")
        onlineWinnerTeam = gameSnapshot.getString("winnerTeam")
        onlineDrawReason = gameSnapshot.getString("drawReason")
        onlineLastMove = gameSnapshot.getString("lastMove")
        onlineDeadlineMs = gameSnapshot.getTimestamp("voteDeadline")?.toDate()?.time
        botTeam = gameSnapshot.getString("botTeam")
        val fenValue = gameSnapshot.getString("fen")
        if (!fenValue.isNullOrBlank()) {
            val syncedBoard = boardFromFen(fenValue)
            if (syncedBoard != null) {
                board = syncedBoard
                selectedSquare = null
                validMoves = emptySet()
                moveHistory = emptyList()
                gameStatus = ""
            }
        }
    }

    val isCreator = !currentUid.isNullOrBlank() && currentUid == gameCreatorUid
    val isBotGame = !botTeam.isNullOrBlank()
    val isCreatorControllingBot = isBotGame && isCreator && botTeam == onlineTurn
    val winningMemberUids = if (onlineWinnerTeam == "black") blackMemberUids else whiteMemberUids

    // History navigation derived state
    val sortedHistoryRounds = remember(roundVotesHistory) {
        roundVotesHistory.map { it.round }.sorted()
    }
    val historyBoard = remember(historyViewRound, roundVotesHistory) {
        val round = historyViewRound ?: return@remember null
        replayBoardAtRound(roundVotesHistory, round)
    }
    val displayBoard = historyBoard ?: board
    val isInHistoryMode = historyViewRound != null

    LaunchedEffect(transientMessage) {
        val message = transientMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            transientMessage = null
        }
    }

    LaunchedEffect(onlineStatus, onlineWinnerTeam, onlineDrawReason) {
        if (onlineStatus != "finished") {
            return@LaunchedEffect
        }
        val finishState = onlineWinnerTeam?.let { "winner:$it" } ?: "draw:${onlineDrawReason.orEmpty()}"
        if (shownFinishedState != finishState) {
            showGameFinishedDialog = true
            shownFinishedState = finishState
        }
    }

    // Subscribe to game updates
    DisposableEffect(isOnlineGame, gameId) {
        if (!isOnlineGame || gameId.isNullOrBlank()) return@DisposableEffect onDispose {}

        val registration = firestore.collection("games").document(gameId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    transientMessage = UiText.onlineSyncError(uiLanguage)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    applyGameSnapshot(snapshot)
                }
            }
        onDispose { registration.remove() }
    }

    // Subscribe to members list
    DisposableEffect(isOnlineGame, gameId) {
        if (!isOnlineGame || gameId.isNullOrBlank()) return@DisposableEffect onDispose {}

        val registration = firestore.collection("games").document(gameId).collection("members")
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                if (snapshot != null) {
                    val wList = mutableListOf<String>()
                    val bList = mutableListOf<String>()
                    val names = mutableMapOf<String, String>()
                    for (doc in snapshot.documents) {
                        val uid = doc.id
                        val team = doc.getString("team")
                        if (team == "white") wList.add(uid) else if (team == "black") bList.add(uid)
                        val firstName = doc.getString("firstName")
                        val lastName = doc.getString("lastName")
                        val displayName = doc.getString("displayName")
                        names[uid] = buildMemberName(firstName, lastName, displayName, uid)
                    }
                    whiteMemberUids = wList
                    blackMemberUids = bList
                    memberNamesByUid = names
                }
            }
        onDispose { registration.remove() }
    }

    // Subscribe to current round votes
    DisposableEffect(isOnlineGame, gameId, onlineVoteRound) {
        if (!isOnlineGame || gameId.isNullOrBlank() || onlineVoteRound <= 0) return@DisposableEffect onDispose {}

        val registration = firestore.collection("games").document(gameId)
            .collection("votes").document(onlineVoteRound.toString())
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                if (snapshot != null) {
                    val votes = mutableMapOf<String, String>()
                    val data = snapshot.data ?: emptyMap()
                    for ((uid, move) in data) {
                        votes[uid] = move.toString()
                    }
                    teamVotesByUid = votes
                    hasVotedThisRound = currentUid != null && votes.containsKey(currentUid)
                    if (isBotGame && !botTeam.isNullOrBlank()) {
                        hasVotedAsBotThisRound = votes.containsKey("bot")
                    }
                }
            }
        onDispose { registration.remove() }
    }

    // Subscribe to round votes history
    DisposableEffect(isOnlineGame, gameId) {
        if (!isOnlineGame || gameId.isNullOrBlank()) return@DisposableEffect onDispose {}

        val registration = firestore.collection("games").document(gameId)
            .collection("votes")
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                if (snapshot != null) {
                    val history = mutableListOf<RoundVoteHistoryItem>()
                    for (doc in snapshot.documents) {
                        val roundNum = doc.id.toIntOrNull() ?: continue
                        val team = doc.getString("team") ?: ""
                        val selectedMove = doc.getString("selectedMove") ?: ""
                        val votesMap = mutableMapOf<String, String>()
                        val data = doc.data ?: emptyMap()
                        for ((uid, move) in data) {
                            if (uid != "team" && uid != "selectedMove") {
                                votesMap[uid] = move.toString()
                            }
                        }
                        history.add(RoundVoteHistoryItem(roundNum, team, selectedMove, votesMap))
                    }
                    roundVotesHistory = history
                }
            }
        onDispose { registration.remove() }
    }

    // Local Countdown for Vote Round
    LaunchedEffect(onlineDeadlineMs, onlineStatus) {
        if (onlineDeadlineMs == null || onlineStatus != "active") {
            secondsRemaining = null
            return@LaunchedEffect
        }

        while (true) {
            val now = System.currentTimeMillis()
            val remaining = (onlineDeadlineMs!! - now) / 1000L
            secondsRemaining = if (remaining > 0) remaining else 0L
            if (remaining <= 0) break
            kotlinx.coroutines.delay(500)
        }
    }

    fun persistBoardSettings(pSize: Float, wColor: Color, bColor: Color, lColor: Color, dColor: Color) {
        val settings = BoardUiSettings(
            pieceSize = pSize,
            whitePieceKey = keyForColor(whitePieceOptions, wColor, DEFAULT_WHITE_PIECE_KEY),
            blackPieceKey = keyForColor(blackPieceOptions, bColor, DEFAULT_BLACK_PIECE_KEY),
            lightSquareKey = keyForColor(lightSquareOptions, lColor, DEFAULT_LIGHT_SQUARE_KEY),
            darkSquareKey = keyForColor(darkSquareOptions, dColor, DEFAULT_DARK_SQUARE_KEY)
        )
        saveBoardUiSettings(context, settings)
    }

    fun submitVote(move: String) {
        if (gameId.isNullOrBlank() || isSubmittingVote) return
        isSubmittingVote = true
        val data = hashMapOf(
            "gameId" to gameId,
            "move" to move
        )
        functions.getHttpsCallable("submitVote").call(data)
            .addOnSuccessListener {
                isSubmittingVote = false
                transientMessage = UiText.voteSubmitted(uiLanguage, move)
            }
            .addOnFailureListener { e ->
                isSubmittingVote = false
                transientMessage = mapSubmitVoteErrorMessage(e, uiLanguage)
            }
    }

    fun closeVoteRound(silent: Boolean = false) {
        if (gameId.isNullOrBlank() || isClosingRound) return
        isClosingRound = true
        val data = hashMapOf("gameId" to gameId)
        functions.getHttpsCallable("closeVoteRound").call(data)
            .addOnSuccessListener {
                isClosingRound = false
                if (!silent) transientMessage = UiText.closeRoundSuccess(uiLanguage)
            }
            .addOnFailureListener { e ->
                isClosingRound = false
                if (!silent) transientMessage = mapCloseRoundErrorMessage(e, uiLanguage)
            }
    }

    fun refreshGameState() {
        if (gameId.isNullOrBlank() || isRefreshingGame) return
        isRefreshingGame = true
        firestore.collection("games").document(gameId).get()
            .addOnSuccessListener { gameSnapshot ->
                isRefreshingGame = false
                if (!gameSnapshot.exists()) {
                    transientMessage = UiText.joinGameNotFound(uiLanguage)
                    return@addOnSuccessListener
                }
                applyGameSnapshot(gameSnapshot)
                transientMessage = if (onlineVoteRound > 0) {
                    UiText.refreshUpdated(uiLanguage)
                } else {
                    UiText.refreshWaitingStart(uiLanguage)
                }
            }
            .addOnFailureListener {
                isRefreshingGame = false
                transientMessage = UiText.onlineSyncError(uiLanguage)
            }
    }

    // Any online player auto-triggers close when their local countdown reaches 0.
    // silent=true suppresses "Voting still open" / permission errors caused by another
    // player having already closed the round in a race.
    LaunchedEffect(isOnlineGame, onlineStatus, onlineVoteRound, secondsRemaining, isClosingRound) {
        if (!isOnlineGame || onlineStatus != "active") return@LaunchedEffect
        if (onlineVoteRound <= 0) return@LaunchedEffect
        if (secondsRemaining != 0L || isClosingRound) return@LaunchedEffect
        closeVoteRound(silent = true)
    }

    LaunchedEffect(onlineVoteRound) {
        hasVotedAsBotThisRound = false
    }

    Scaffold(snackbarHost = { SnackbarHost(hostState = snackbarHostState) }) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            if (isGuessMode && !pgnMoves.isNullOrEmpty()) {
                Text(
                    text = UiText.guessModeTitle(uiLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = UiText.guessModeScore(uiLanguage, correctGuesses, wrongGuesses),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )
                Text(
                    text = UiText.guessModeProgress(uiLanguage, currentGuessIndex + 1, pgnMoves.size),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 12.dp)
                )
                lastGuessFeedback?.let { (isCorrect, move) ->
                    Text(
                        text = if (isCorrect) UiText.guessCorrect(uiLanguage, move) else UiText.guessWrong(uiLanguage, move),
                        color = if (isCorrect) Color(0xFF4CAF50) else Color(0xFFF44336),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    )
                }
            }

            if (isOnlineGame) {
                Text(
                    text = UiText.onlineGame(uiLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!gameCode.isNullOrBlank()) {
                    Text(
                        text = UiText.gameCode(uiLanguage, gameCode),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    )
                }

                Text(
                    text = UiText.gameName(uiLanguage,
                        onlineGameName.ifBlank { UiText.gameNameNoName(uiLanguage) }),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )

                Text(
                    text = UiText.yourTeam(uiLanguage, UiText.teamName(uiLanguage, playerTeam)),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )

                if (isBotGame && !botTeam.isNullOrBlank()) {
                    Text(
                        text = UiText.botGameLabel(uiLanguage, UiText.teamName(uiLanguage, botTeam!!)),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    )
                }

                Text(
                    text = UiText.onlineRound(uiLanguage, onlineVoteRound),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )

                Text(
                    text = UiText.roundDuration(uiLanguage, onlineRoundDurationSec),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )

                secondsRemaining?.let { remaining ->
                    Text(
                        text = UiText.timeRemaining(uiLanguage, remaining),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    )
                }

                if (!onlineLastMove.isNullOrBlank()) {
                    Text(
                        text = UiText.lastMove(uiLanguage, onlineLastMove.orEmpty()),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 12.dp)
                    )
                } else {
                    Column(modifier = Modifier.padding(bottom = 12.dp)) {}
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isGuessMode && !pgnMoves.isNullOrEmpty()) {
                        UiText.guessModeProgress(uiLanguage, currentGuessIndex, pgnMoves.size)
                    } else if (isOnlineGame) {
                        when {
                            onlineStatus == "finished" && !onlineWinnerTeam.isNullOrBlank() -> {
                                UiText.gameFinishedWinner(
                                    uiLanguage,
                                    UiText.teamName(uiLanguage, onlineWinnerTeam.orEmpty())
                                )
                            }
                            onlineStatus == "finished" -> UiText.gameFinishedDraw(uiLanguage, onlineDrawReason)
                            onlineStatus != "active" -> UiText.joinGameClosed(uiLanguage)
                            onlineVoteRound == 0 -> UiText.gameNotStarted(uiLanguage)
                            isCreatorControllingBot -> UiText.botTurnCreatorLabel(uiLanguage)
                            onlineTurn == "black" -> UiText.turnBlack(uiLanguage)
                            else -> UiText.turnWhite(uiLanguage)
                        }
                    } else {
                        gameStatus.ifBlank {
                            if (currentTurn == PieceColor.White) UiText.turnWhite(uiLanguage) else UiText.turnBlack(uiLanguage)
                        }
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )

                IconButton(onClick = { showSettingsDialog = true }) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = UiText.settings(uiLanguage),
                        modifier = Modifier.size(24.dp)
                    )
                }

                if (isOnlineGame) {
                        IconButton(onClick = { showMembersDialog = true }) {
                            Icon(
                                imageVector = Icons.Filled.People,
                                contentDescription = UiText.members(uiLanguage),
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        if (playerTeam == "white" || playerTeam == "black") {
                            IconButton(onClick = {
                                if (!gameId.isNullOrBlank() && !currentUid.isNullOrBlank()) {
                                    val intent = Intent(context, ChatActivity::class.java).apply {
                                        putExtra(ChatActivity.EXTRA_GAME_ID, gameId)
                                        putExtra(ChatActivity.EXTRA_TEAM, playerTeam)
                                        putExtra(ChatActivity.EXTRA_CURRENT_USER_NAME,
                                            memberNamesByUid[currentUid] ?: currentUid.take(8))
                                        putExtra(ChatActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                                    }
                                    context.startActivity(intent)
                                }
                            }) {
                                Icon(
                                    imageVector = Icons.Filled.Chat,
                                    contentDescription = UiText.teamChat(uiLanguage),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        if (isInHistoryMode) {
                            // In history mode: show votes for the round being viewed
                            IconButton(onClick = { showHistoryRoundVotesDialog = true }) {
                                Icon(
                                    imageVector = Icons.Filled.HowToVote,
                                    contentDescription = UiText.roundVotesHistory(uiLanguage),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        } else if (onlineStatus == "finished") {
                            IconButton(onClick = { showRoundVotesHistoryDialog = true }) {
                                Icon(
                                    imageVector = Icons.Filled.HowToVote,
                                    contentDescription = UiText.roundVotesHistory(uiLanguage),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        } else if (playerTeam == "white" || playerTeam == "black") {
                            IconButton(
                                onClick = {
                                    if (hasVotedThisRound) {
                                        showTeamVotesDialog = true
                                    } else {
                                        transientMessage = UiText.voteViewAfterVote(uiLanguage)
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.HowToVote,
                                    contentDescription = UiText.teamVotes(uiLanguage),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
            }

            if (isGuessMode && !pgnMoves.isNullOrEmpty()) {
                Text(
                    text = UiText.guessModeScore(uiLanguage, correctGuesses, wrongGuesses),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                lastGuessFeedback?.let { (isCorrect, move) ->
                    Text(
                        text = if (isCorrect) UiText.guessCorrect(uiLanguage, move)
                               else UiText.guessWrong(uiLanguage, move),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isCorrect) Color(0xFF2E7D32) else Color.Red,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {

                ChessBoard(
                    board = displayBoard,
                    selectedSquare = if (isInHistoryMode) null else selectedSquare,
                    validMoves = if (isInHistoryMode) emptySet() else validMoves,
                    pieceSize = pieceSize,
                    whitePieceColor = whitePieceColor,
                    blackPieceColor = blackPieceColor,
                    lightSquareColor = lightSquareColor,
                    darkSquareColor = darkSquareColor,
                    onSquareClick = { row, col ->
                        if (isGuessMode && !pgnMoves.isNullOrEmpty()) {
                            if (currentGuessIndex >= pgnMoves.size) {
                                // Game finished
                                return@ChessBoard
                            }
                        }

                        if (isOnlineGame) {
                            if (isInHistoryMode) return@ChessBoard  // read-only in history view
                            if (onlineStatus != "active") {
                                transientMessage = UiText.joinGameClosed(uiLanguage)
                                selectedSquare = null
                                validMoves = emptySet()
                                return@ChessBoard
                            }

                            if (onlineVoteRound == 0) {
                                transientMessage = UiText.gameNotStarted(uiLanguage)
                                selectedSquare = null
                                validMoves = emptySet()
                                return@ChessBoard
                            }

                            if (hasVotedThisRound || (isCreatorControllingBot && hasVotedAsBotThisRound)) {
                                transientMessage = UiText.voteAlreadySubmitted(uiLanguage)
                                selectedSquare = null
                                validMoves = emptySet()
                                return@ChessBoard
                            }

                            val selected = selectedSquare
                            val tappedPiece = board[row][col]
                            val effectiveTeam = if (isCreatorControllingBot) onlineTurn else playerTeam
                            val selectableColor = pieceColorFromTeam(effectiveTeam)

                            if (selected == null) {
                                if (!isCreatorControllingBot && playerTeam == "spectator") {
                                    transientMessage = UiText.voteSpectatorBlocked(uiLanguage)
                                    return@ChessBoard
                                }

                                if (!isCreatorControllingBot && playerTeam != onlineTurn) {
                                    transientMessage = UiText.voteWaitTurn(uiLanguage)
                                    return@ChessBoard
                                }

                                if (selectableColor != null && tappedPiece != null && tappedPiece.color == selectableColor) {
                                    selectedSquare = row to col
                                    validMoves = legalMovesForPiece(board, row, col).toSet()
                                }
                                return@ChessBoard
                            }

                            if ((row to col) in validMoves) {
                                val move = encodeVoteMove(selected, row to col)
                                selectedSquare = null
                                validMoves = emptySet()
                                submitVote(move)
                            } else if (selectableColor != null && tappedPiece != null && tappedPiece.color == selectableColor) {
                                selectedSquare = row to col
                                validMoves = legalMovesForPiece(board, row, col).toSet()
                            } else {
                                selectedSquare = null
                                validMoves = emptySet()
                            }
                            return@ChessBoard
                        }

                        val tappedPiece = board[row][col]
                        val selected = selectedSquare

                        if (selected == null) {
                            if (tappedPiece != null && tappedPiece.color == currentTurn) {
                                selectedSquare = row to col
                                validMoves = legalMovesForPiece(board, row, col).toSet()
                            }
                            return@ChessBoard
                        }

                        if ((row to col) in validMoves) {
                            if (isGuessMode && !pgnMoves.isNullOrEmpty()) {
                                if (currentGuessIndex < pgnMoves.size) {
                                    val expectedMove = pgnMoves[currentGuessIndex]
                                    if (isMoveMatch(expectedMove, selected, row to col, board)) {
                                        correctGuesses++
                                        lastGuessFeedback = true to expectedMove
                                        hasAlreadyFailedCurrentMove = false
                                    } else {
                                        if (!hasAlreadyFailedCurrentMove) {
                                            wrongGuesses++
                                            hasAlreadyFailedCurrentMove = true
                                        }
                                        pendingGuessMove = selected to (row to col)
                                        showRetryDialog = true
                                        selectedSquare = null
                                        validMoves = emptySet()
                                        return@ChessBoard
                                    }
                                }
                            }

                            val newBoard = movePiece(board, selected, row to col)
                            board = newBoard
                            moveHistory = moveHistory + listOf(selected to (row to col))
                            selectedSquare = null
                            validMoves = emptySet()
                            var nextTurn = if (currentTurn == PieceColor.White) PieceColor.Black else PieceColor.White
                            currentTurn = nextTurn

                            if (isGuessMode) {
                                currentGuessIndex++
                                // Auto-play the next move if it's the other color's turn in the PGN
                                if (!pgnMoves.isNullOrEmpty() && currentGuessIndex < pgnMoves.size) {
                                    val opponentMoveSan = pgnMoves[currentGuessIndex]
                                    val opponentMove = findMoveFromSan(board, opponentMoveSan, nextTurn)
                                    if (opponentMove != null) {
                                        val boardAfterOpponent = movePiece(board, opponentMove.first, opponentMove.second)
                                        board = boardAfterOpponent
                                        moveHistory = moveHistory + listOf(opponentMove.first to opponentMove.second)
                                        currentGuessIndex++
                                        nextTurn = if (nextTurn == PieceColor.White) PieceColor.Black else PieceColor.White
                                        currentTurn = nextTurn
                                    }
                                }
                            }

                            gameStatus = when {
                                isCheckmate(board, nextTurn) -> UiText.checkmateWinner(uiLanguage, whiteWins = nextTurn != PieceColor.White)
                                isInCheck(board, nextTurn) -> UiText.check(uiLanguage)
                                else -> ""
                            }
                        } else if (tappedPiece != null && tappedPiece.color == currentTurn) {
                            selectedSquare = row to col
                            validMoves = legalMovesForPiece(board, row, col).toSet()
                        } else {
                            selectedSquare = null
                            validMoves = emptySet()
                        }
                    }
                )

                // History navigation controls (online games that have move history)
                if (isOnlineGame && sortedHistoryRounds.isNotEmpty()) {
                    val minRound = sortedHistoryRounds.first()
                    val maxRound = sortedHistoryRounds.last()
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // ◀ Previous
                        IconButton(
                            onClick = {
                                val current = historyViewRound ?: (maxRound + 1)
                                val prev = (current - 1).coerceAtLeast(minRound)
                                historyViewRound = prev
                            },
                            enabled = (historyViewRound ?: (maxRound + 1)) > minRound
                        ) {
                            Icon(Icons.Filled.ChevronLeft, contentDescription = "Prev Round")
                        }

                        // Label
                        Text(
                            text = if (historyViewRound == null) {
                                UiText.historyLive(uiLanguage)
                            } else {
                                UiText.historyRound(uiLanguage, historyViewRound!!)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )

                        // Next ▶
                        IconButton(
                            onClick = {
                                val current = historyViewRound ?: return@IconButton
                                val next = if (current >= maxRound) null else current + 1
                                historyViewRound = next
                            },
                            enabled = historyViewRound != null
                        ) {
                            Icon(Icons.Filled.ChevronRight, contentDescription = "Next Round")
                        }

                        // Close History
                        if (isInHistoryMode) {
                            TextButton(onClick = { historyViewRound = null }) {
                                Text(UiText.historyClose(uiLanguage))
                            }
                        }
                    }
                }
            }

            // Bottom bar actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isOnlineGame) {
                    if (isCreator && onlineStatus == "active") {
                        Button(
                            onClick = { closeVoteRound() },
                            enabled = !isClosingRound,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            if (isClosingRound) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                            } else {
                                Text(UiText.closeRound(uiLanguage))
                            }
                        }
                    }

                    Button(
                        onClick = { refreshGameState() },
                        enabled = !isRefreshingGame,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                    ) {
                        if (isRefreshingGame) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Text(UiText.refreshGame(uiLanguage))
                        }
                    }
                }

                TextButton(onClick = { onExit() }) {
                    Text(UiText.exitGame(uiLanguage))
                }
            }
        }
    }

    if (showSettingsDialog) {
        SettingsDialog(
            currentSize = pieceSize,
            onSizeChange = { pieceSize = it },
            currentWhiteColor = whitePieceColor,
            onWhiteColorChange = { whitePieceColor = it },
            currentBlackColor = blackPieceColor,
            onBlackColorChange = { blackPieceColor = it },
            currentLightSquareColor = lightSquareColor,
            onLightSquareChange = { lightSquareColor = it },
            currentDarkSquareColor = darkSquareColor,
            onDarkSquareChange = { darkSquareColor = it },
            uiLanguage = uiLanguage,
            onDismiss = {
                persistBoardSettings(pieceSize, whitePieceColor, blackPieceColor, lightSquareColor, darkSquareColor)
                showSettingsDialog = false
            }
        )
    }

    if (showRetryDialog && isGuessMode && !pgnMoves.isNullOrEmpty()) {
        AlertDialog(
            onDismissRequest = { /* No dismiss */ },
            title = { Text(UiText.guessModeRetryTitle(uiLanguage)) },
            text = { Text(UiText.guessModeRetryMessage(uiLanguage)) },
            confirmButton = {
                TextButton(onClick = {
                    showRetryDialog = false
                    pendingGuessMove = null
                }) {
                    Text(UiText.guessModeRetryYes(uiLanguage))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showRetryDialog = false
                    val move = pgnMoves[currentGuessIndex]
                    val actualMove = findMoveFromSan(board, move, currentTurn)
                    if (actualMove != null) {
                        val nextBoard = movePiece(board, actualMove.first, actualMove.second)
                        board = nextBoard
                        moveHistory = moveHistory + listOf(actualMove.first to actualMove.second)
                        lastGuessFeedback = false to move
                        currentGuessIndex++
                        hasAlreadyFailedCurrentMove = false

                        var nextTurn = if (currentTurn == PieceColor.White) PieceColor.Black else PieceColor.White
                        // Auto-play opponent move
                        if (currentGuessIndex < pgnMoves.size) {
                            val oppMoveSan = pgnMoves[currentGuessIndex]
                            val oppMove = findMoveFromSan(board, oppMoveSan, nextTurn)
                            if (oppMove != null) {
                                board = movePiece(board, oppMove.first, oppMove.second)
                                moveHistory = moveHistory + listOf(oppMove.first to oppMove.second)
                                currentGuessIndex++
                                nextTurn = if (nextTurn == PieceColor.White) PieceColor.Black else PieceColor.White
                            }
                        }
                        currentTurn = nextTurn
                        gameStatus = ""
                    }
                }) {
                    Text(UiText.guessModeRetryNo(uiLanguage))
                }
            }
        )
    }

    if (showMembersDialog) {
        AlertDialog(
            onDismissRequest = { showMembersDialog = false },
            title = { Text(UiText.members(uiLanguage)) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = UiText.teamWhite(uiLanguage),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    if (whiteMemberUids.isEmpty()) {
                        Text(UiText.noMembers(uiLanguage), style = MaterialTheme.typography.bodySmall)
                    } else {
                        whiteMemberUids.forEach { uid ->
                            val isMe = uid == currentUid
                            Text(
                                text = (if (isMe) "● " else "○ ") + displayMemberName(uid, memberNamesByUid),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isMe) MaterialTheme.colorScheme.primary else Color.Unspecified
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    Text(
                        text = UiText.teamBlack(uiLanguage),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    if (blackMemberUids.isEmpty()) {
                        Text(UiText.noMembers(uiLanguage), style = MaterialTheme.typography.bodySmall)
                    } else {
                        blackMemberUids.forEach { uid ->
                            val isMe = uid == currentUid
                            Text(
                                text = (if (isMe) "● " else "○ ") + displayMemberName(uid, memberNamesByUid),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isMe) MaterialTheme.colorScheme.primary else Color.Unspecified
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMembersDialog = false }) {
                    Text(UiText.close(uiLanguage))
                }
            }
        )
    }

    if (showTeamVotesDialog) {
        val myTeamUids = if (playerTeam == "white") whiteMemberUids else blackMemberUids
        val teamVotes = teamVotesByUid.filterKeys { it in myTeamUids }

        AlertDialog(
            onDismissRequest = { showTeamVotesDialog = false },
            title = { Text(UiText.teamVotes(uiLanguage)) },
            text = {
                if (teamVotes.isEmpty()) {
                    Text(UiText.noVotes(uiLanguage))
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth()) {
                        items(teamVotes.toList()) { (uid, move) ->
                            Text(
                                text = "${displayMemberName(uid, memberNamesByUid)}: $move",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTeamVotesDialog = false }) {
                    Text(UiText.close(uiLanguage))
                }
            }
        )
    }

    if (showRoundVotesHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showRoundVotesHistoryDialog = false },
            title = { Text(UiText.roundVotesHistory(uiLanguage)) },
            text = {
                if (roundVotesHistory.isEmpty()) {
                    Text(UiText.noVotesHistory(uiLanguage))
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth()) {
                        items(roundVotesHistory.sortedByDescending { it.round }) { item ->
                            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                Text(
                                    text = UiText.historyRoundMove(uiLanguage, item.round, item.selectedMove),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = UiText.historyRoundTeam(uiLanguage, UiText.teamName(uiLanguage, item.team)),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = UiText.historyRoundTotalVotes(uiLanguage, item.votesByUid.size),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRoundVotesHistoryDialog = false }) {
                    Text(UiText.close(uiLanguage))
                }
            }
        )
    }

    if (showHistoryRoundVotesDialog) {
        val round = historyViewRound ?: 0
        val historyItem = roundVotesHistory.find { it.round == round }
        AlertDialog(
            onDismissRequest = { showHistoryRoundVotesDialog = false },
            title = { Text(UiText.historyRound(uiLanguage, round)) },
            text = {
                if (historyItem == null) {
                    Text(UiText.noVotes(uiLanguage))
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = UiText.historyRoundMove(uiLanguage, round, historyItem.selectedMove),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = UiText.historyRoundTeam(uiLanguage, UiText.teamName(uiLanguage, historyItem.team)),
                            style = MaterialTheme.typography.bodySmall
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        LazyColumn(modifier = Modifier.fillMaxWidth()) {
                            items(historyItem.votesByUid.toList()) { (uid, move) ->
                                Text(
                                    text = "${displayMemberName(uid, memberNamesByUid)}: $move",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistoryRoundVotesDialog = false }) {
                    Text(UiText.close(uiLanguage))
                }
            }
        )
    }

    if (showGameFinishedDialog) {
        AlertDialog(
            onDismissRequest = { showGameFinishedDialog = false },
            title = { Text(UiText.gameFinishedTitle(uiLanguage)) },
            text = {
                Column {
                    val message = when {
                        !onlineWinnerTeam.isNullOrBlank() -> {
                            val winMsg = UiText.gameFinishedWinner(uiLanguage, UiText.teamName(uiLanguage, onlineWinnerTeam!!))
                            if (onlineWinnerTeam == playerTeam) {
                                "$winMsg\n\n${UiText.gameFinishedYouWin(uiLanguage)}"
                            } else {
                                "$winMsg\n\n${UiText.gameFinishedYouLose(uiLanguage)}"
                            }
                        }
                        else -> UiText.gameFinishedDraw(uiLanguage, onlineDrawReason)
                    }
                    Text(message)

                    if (!onlineWinnerTeam.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = UiText.gameFinishedWinningTeam(uiLanguage),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (winningMemberUids.isEmpty()) {
                            Text(UiText.noMembers(uiLanguage), style = MaterialTheme.typography.bodySmall)
                        } else {
                            winningMemberUids.forEach { uid ->
                                Text(
                                    text = "🏆 " + displayMemberName(uid, memberNamesByUid),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showGameFinishedDialog = false
                    showRoundVotesHistoryDialog = true
                }) {
                    Text(UiText.roundVotesHistory(uiLanguage))
                }
            },
            dismissButton = {
                TextButton(onClick = { showGameFinishedDialog = false }) {
                    Text(UiText.close(uiLanguage))
                }
            }
        )
    }
}

@Composable
private fun ChessBoard(
    board: Array<Array<Piece?>>,
    selectedSquare: Pair<Int, Int>?,
    validMoves: Set<Pair<Int, Int>>,
    pieceSize: Float,
    whitePieceColor: Color,
    blackPieceColor: Color,
    lightSquareColor: Color,
    darkSquareColor: Color,
    onSquareClick: (Int, Int) -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .aspectRatio(1f)
            .fillMaxWidth()
    ) {
        val squareSize = maxWidth / 8
        Canvas(modifier = Modifier
            .fillMaxSize()
            .clickable { /* handled by individual squares if we want, but better to detect offset here */ }
        ) {
            for (r in 0 until 8) {
                for (c in 0 until 8) {
                    val color = if ((r + c) % 2 == 0) lightSquareColor else darkSquareColor
                    drawRect(
                        color = color,
                        topLeft = Offset(c * squareSize.toPx(), r * squareSize.toPx()),
                        size = Size(squareSize.toPx(), squareSize.toPx())
                    )

                    if (selectedSquare == (r to c)) {
                        drawRect(
                            color = Color.Yellow.copy(alpha = 0.4f),
                            topLeft = Offset(c * squareSize.toPx(), r * squareSize.toPx()),
                            size = Size(squareSize.toPx(), squareSize.toPx())
                        )
                    }

                    if ((r to c) in validMoves) {
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.2f),
                            radius = squareSize.toPx() / 6,
                            center = Offset((c + 0.5f) * squareSize.toPx(), (r + 0.5f) * squareSize.toPx())
                        )
                    }
                }
            }
        }

        // Overlay transparent clickable boxes for interaction
        Column {
            for (r in 0 until 8) {
                Row {
                    for (c in 0 until 8) {
                        Box(
                            modifier = Modifier
                                .size(squareSize)
                                .clickable { onSquareClick(r, c) },
                            contentAlignment = Alignment.Center
                        ) {
                            val piece = board[r][c]
                            if (piece != null) {
                                val symbol = pieceSymbol(piece)
                                val color = if (piece.color == PieceColor.White) whitePieceColor else blackPieceColor
                                Text(
                                    text = symbol,
                                    color = color,
                                    fontSize = (squareSize.value * pieceSize).sp,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsDialog(
    currentSize: Float,
    onSizeChange: (Float) -> Unit,
    currentWhiteColor: Color,
    onWhiteColorChange: (Color) -> Unit,
    currentBlackColor: Color,
    onBlackColorChange: (Color) -> Unit,
    currentLightSquareColor: Color,
    onLightSquareChange: (Color) -> Unit,
    currentDarkSquareColor: Color,
    onDarkSquareChange: (Color) -> Unit,
    uiLanguage: AppLanguage,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.settings(uiLanguage)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(UiText.pieceSize(uiLanguage, (currentSize * 100).toInt()))
                Slider(
                    value = currentSize,
                    onValueChange = onSizeChange,
                    valueRange = 0.5f..1.2f
                )

                Spacer(modifier = Modifier.height(16.dp))

                ColorSelector(
                    label = UiText.whitePieceColor(uiLanguage),
                    options = whitePieceOptions,
                    selectedColor = currentWhiteColor,
                    onColorSelect = onWhiteColorChange,
                    uiLanguage = uiLanguage
                )

                Spacer(modifier = Modifier.height(8.dp))

                ColorSelector(
                    label = UiText.blackPieceColor(uiLanguage),
                    options = blackPieceOptions,
                    selectedColor = currentBlackColor,
                    onColorSelect = onBlackColorChange,
                    uiLanguage = uiLanguage
                )

                Spacer(modifier = Modifier.height(16.dp))

                ColorSelector(
                    label = UiText.lightSquareColor(uiLanguage),
                    options = lightSquareOptions,
                    selectedColor = currentLightSquareColor,
                    onColorSelect = onLightSquareChange,
                    uiLanguage = uiLanguage
                )

                Spacer(modifier = Modifier.height(8.dp))

                ColorSelector(
                    label = UiText.darkSquareColor(uiLanguage),
                    options = darkSquareOptions,
                    selectedColor = currentDarkSquareColor,
                    onColorSelect = onDarkSquareChange,
                    uiLanguage = uiLanguage
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(UiText.close(uiLanguage))
            }
        }
    )
}

@Composable
private fun ColorSelector(
    label: String,
    options: List<ColorOption>,
    selectedColor: Color,
    onColorSelect: (Color) -> Unit,
    uiLanguage: AppLanguage
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(option.color, CircleShape)
                        .clickable { onColorSelect(option.color) }
                        .then(
                            if (option.color == selectedColor) {
                                Modifier.background(Color.Transparent, CircleShape)
                                    .padding(2.dp)
                                    .background(Color.Black.copy(alpha = 0.2f), CircleShape)
                            } else Modifier
                        )
                )
            }
        }
    }
}

private fun pieceSymbol(piece: Piece?): String {
    if (piece == null) return ""
    return when (piece.type) {
        PieceType.King -> "♚"
        PieceType.Queen -> "♛"
        PieceType.Rook -> "♜"
        PieceType.Bishop -> "♝"
        PieceType.Knight -> "♞"
        PieceType.Pawn -> "♟"
    }
}

private fun squareToRowCol(square: String): Pair<Int, Int>? {
    if (square.length != 2) return null
    val file = square[0] - 'a'
    val rank = 8 - (square[1].digitToInt())
    return rank to file
}

private fun isMoveMatch(san: String, from: Pair<Int, Int>, to: Pair<Int, Int>, board: Array<Array<Piece?>>): Boolean {
    val piece = board[from.first][from.second] ?: return false
    val cleanSan = san.replace("+", "").replace("#", "").replace("!", "").replace("?", "")

    // Castling
    if (cleanSan == "O-O") {
        if (piece.type != PieceType.King) return false
        return if (piece.color == PieceColor.White) {
            from == (7 to 4) && to == (7 to 6)
        } else {
            from == (0 to 4) && to == (0 to 6)
        }
    }
    if (cleanSan == "O-O-O") {
        if (piece.type != PieceType.King) return false
        return if (piece.color == PieceColor.White) {
            from == (7 to 4) && to == (7 to 2)
        } else {
            from == (0 to 4) && to == (0 to 2)
        }
    }

    val destSquare = boardSquare(to.first, to.second)

    // Pawn moves
    if (piece.type == PieceType.Pawn) {
        if (cleanSan.contains("x")) {
            // Capture: e.g., exd5
            val parts = cleanSan.split("x")
            val fromFile = parts[0].last() // e.g., 'e' in exd5
            return fromFile == ('a' + from.second) && cleanSan.contains(destSquare)
        } else {
            // Push: e.g., e4 or e8=Q
            return cleanSan.startsWith(destSquare) || cleanSan.contains(destSquare)
        }
    }

    // Piece moves: Nf3, Raxd1, etc.
    val pieceChar = when (piece.type) {
        PieceType.Knight -> 'N'
        PieceType.Bishop -> 'B'
        PieceType.Rook -> 'R'
        PieceType.Queen -> 'Q'
        PieceType.King -> 'K'
        else -> ' '
    }

    if (cleanSan[0] != pieceChar) return false

    // Check if it's the right destination
    if (!cleanSan.contains(destSquare)) return false

    // Handle ambiguity: e.g. Nbd2
    val movePart = cleanSan.substring(1).replace("x", "").replace(destSquare, "")
    if (movePart.isNotEmpty()) {
        val fromFile = ('a' + from.second).toString()
        val fromRank = (8 - from.first).toString()
        if (movePart.length == 1) {
            val part = movePart[0].toString()
            if (part[0].isDigit()) {
                if (part != fromRank) return false
            } else {
                if (part != fromFile) return false
            }
        } else if (movePart.length == 2) {
            if (movePart != fromFile + fromRank) return false
        }
    }

    return true
}

private fun findMoveFromSan(board: Array<Array<Piece?>>, san: String, color: PieceColor): Pair<Pair<Int, Int>, Pair<Int, Int>>? {
    val cleanSan = san.replace("+", "").replace("#", "").replace("!", "").replace("?", "")

    // Castling
    if (cleanSan == "O-O") {
        val row = if (color == PieceColor.White) 7 else 0
        return (row to 4) to (row to 6)
    }
    if (cleanSan == "O-O-O") {
        val row = if (color == PieceColor.White) 7 else 0
        return (row to 4) to (row to 2)
    }

    // Pawn moves
    if (cleanSan[0].isLowerCase()) {
        val destSquareOnly = if (cleanSan.contains("=")) cleanSan.substringBefore("=") else cleanSan
        val targetStr = destSquareOnly.takeLast(2)
        val target = squareToRowCol(targetStr) ?: return null

        for (r in 0..7) {
            for (c in 0..7) {
                val p = board[r][c]
                if (p?.type == PieceType.Pawn && p.color == color) {
                    if (target in legalMovesForPiece(board, r, c)) {
                        if (cleanSan.contains("x")) {
                            val fromFile = cleanSan[0]
                            if (fromFile == ('a' + c)) return (r to c) to target
                        } else {
                            if (target.second == c) return (r to c) to target
                        }
                    }
                }
            }
        }
        return null
    }

    // Piece moves
    val pieceType = when (cleanSan[0]) {
        'N' -> PieceType.Knight
        'B' -> PieceType.Bishop
        'R' -> PieceType.Rook
        'Q' -> PieceType.Queen
        'K' -> PieceType.King
        else -> return null
    }

    val destStr = cleanSan.filter { it.isLowerCase() || it.isDigit() }.takeLast(2)
    val target = squareToRowCol(destStr) ?: return null

    val candidates = mutableListOf<Pair<Int, Int>>()
    for (r in 0..7) {
        for (c in 0..7) {
            val p = board[r][c]
            if (p?.type == pieceType && p.color == color) {
                if (target in legalMovesForPiece(board, r, c)) {
                    candidates.add(r to c)
                }
            }
        }
    }

    if (candidates.isEmpty()) return null
    if (candidates.size == 1) return candidates[0] to target

    // Handle ambiguity
    val ambiguityPart = cleanSan.substring(1).removeSuffix(destStr).replace("x", "")
    if (ambiguityPart.isEmpty()) return candidates[0] to target

    for (cand in candidates) {
        val f = ('a' + cand.second).toString()
        val r = (8 - cand.first).toString()
        if (ambiguityPart.length == 1) {
            if (ambiguityPart == f || ambiguityPart == r) return cand to target
        } else if (ambiguityPart.length == 2) {
            if (ambiguityPart == f + r) return cand to target
        }
    }

    return candidates[0] to target
}

private fun replayBoardAtRound(history: List<RoundVoteHistoryItem>, round: Int): Array<Array<Piece?>> {
    var board = initialBoard()
    val sorted = history.filter { it.round < round }.sortedBy { it.round }
    for (item in sorted) {
        val move = item.selectedMove
        if (move.length == 4) {
            val from = squareToRowCol(move.substring(0, 2))
            val to = squareToRowCol(move.substring(2, 4))
            if (from != null && to != null) {
                board = movePiece(board, from, to)
            }
        }
    }
    return board
}

private fun initialBoard(): Array<Array<Piece?>> {
    val board = Array(8) { arrayOfNulls<Piece>(8) }
    // Back ranks
    val backRank = arrayOf(
        PieceType.Rook, PieceType.Knight, PieceType.Bishop, PieceType.Queen,
        PieceType.King, PieceType.Bishop, PieceType.Knight, PieceType.Rook
    )
    for (i in 0 until 8) {
        board[0][i] = Piece(PieceColor.Black, backRank[i])
        board[7][i] = Piece(PieceColor.White, backRank[i])
        board[1][i] = Piece(PieceColor.Black, PieceType.Pawn)
        board[6][i] = Piece(PieceColor.White, PieceType.Pawn)
    }
    return board
}

private fun legalMovesForPiece(board: Array<Array<Piece?>>, row: Int, col: Int): List<Pair<Int, Int>> {
    val piece = board[row][col] ?: return emptyList()
    val moves = when (piece.type) {
        PieceType.Pawn -> pawnMoves(board, row, col, piece.color)
        PieceType.Knight -> knightMoves(board, row, col, piece.color)
        PieceType.King -> kingMoves(board, row, col, piece.color)
        PieceType.Bishop -> slidingMoves(board, row, col, piece.color, listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1))
        PieceType.Rook -> slidingMoves(board, row, col, piece.color, listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1))
        PieceType.Queen -> slidingMoves(board, row, col, piece.color, listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1, -1 to 0, 1 to 0, 0 to -1, 0 to 1))
    }
    // Filter out moves that leave king in check
    return moves.filter { (tr, tc) ->
        val nextBoard = movePiece(board, row to col, tr to tc)
        !isInCheck(nextBoard, piece.color)
    }
}

private fun pawnMoves(board: Array<Array<Piece?>>, row: Int, col: Int, color: PieceColor): List<Pair<Int, Int>> {
    val moves = mutableListOf<Pair<Int, Int>>()
    val direction = if (color == PieceColor.White) -1 else 1
    val startRank = if (color == PieceColor.White) 6 else 1

    // Forward 1
    if (isInside(row + direction, col) && board[row + direction][col] == null) {
        moves.add(row + direction to col)
        // Forward 2
        if (row == startRank && board[row + 2 * direction][col] == null) {
            moves.add(row + 2 * direction to col)
        }
    }
    // Captures
    for (dc in listOf(-1, 1)) {
        if (isInside(row + direction, col + dc)) {
            val target = board[row + direction][col + dc]
            if (target != null && target.color != color) {
                moves.add(row + direction to col + dc)
            }
        }
    }
    return moves
}

private fun knightMoves(board: Array<Array<Piece?>>, row: Int, col: Int, color: PieceColor): List<Pair<Int, Int>> {
    val moves = mutableListOf<Pair<Int, Int>>()
    val diffs = listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1)
    for ((dr, dc) in diffs) {
        if (isInside(row + dr, col + dc)) {
            val target = board[row + dr][col + dc]
            if (target == null || target.color != color) {
                moves.add(row + dr to col + dc)
            }
        }
    }
    return moves
}

private fun kingMoves(board: Array<Array<Piece?>>, row: Int, col: Int, color: PieceColor): List<Pair<Int, Int>> {
    val moves = mutableListOf<Pair<Int, Int>>()
    for (dr in -1..1) {
        for (dc in -1..1) {
            if (dr == 0 && dc == 0) continue
            if (isInside(row + dr, col + dc)) {
                val target = board[row + dr][col + dc]
                if (target == null || target.color != color) {
                    moves.add(row + dr to col + dc)
                }
            }
        }
    }
    return moves
}

private fun slidingMoves(board: Array<Array<Piece?>>, row: Int, col: Int, color: PieceColor, directions: List<Pair<Int, Int>>): List<Pair<Int, Int>> {
    val moves = mutableListOf<Pair<Int, Int>>()
    for ((dr, dc) in directions) {
        var currR = row + dr
        var currC = col + dc
        while (isInside(currR, currC)) {
            val target = board[currR][currC]
            if (target == null) {
                moves.add(currR to currC)
            } else {
                if (target.color != color) moves.add(currR to currC)
                break
            }
            currR += dr
            currC += dc
        }
    }
    return moves
}

private fun movePiece(board: Array<Array<Piece?>>, from: Pair<Int, Int>, to: Pair<Int, Int>): Array<Array<Piece?>> {
    val newBoard = Array(8) { r -> board[r].copyOf() }
    val piece = newBoard[from.first][from.second]
    if (piece != null) {
        newBoard[to.first][to.second] = maybePromotePawn(piece, to.first)
        newBoard[from.first][from.second] = null
    }
    return newBoard
}

private fun maybePromotePawn(piece: Piece, row: Int): Piece {
    if (piece.type == PieceType.Pawn && (row == 0 || row == 7)) {
        return piece.copy(type = PieceType.Queen)
    }
    return piece
}

private fun isInside(r: Int, c: Int) = r in 0..7 && c in 0..7

private fun findKing(board: Array<Array<Piece?>>, color: PieceColor): Pair<Int, Int>? {
    for (r in 0 until 8) {
        for (c in 0 until 8) {
            val p = board[r][c]
            if (p != null && p.type == PieceType.King && p.color == color) return r to c
        }
    }
    return null
}

private fun isInCheck(board: Array<Array<Piece?>>, color: PieceColor): Boolean {
    val kingPos = findKing(board, color) ?: return false
    val otherColor = if (color == PieceColor.White) PieceColor.Black else PieceColor.White
    for (r in 0 until 8) {
        for (c in 0 until 8) {
            val p = board[r][c]
            if (p != null && p.color == otherColor) {
                // Simplified: basic move check without recursive check check
                val moves = when (p.type) {
                    PieceType.Pawn -> pawnMoves(board, r, c, p.color)
                    PieceType.Knight -> knightMoves(board, r, c, p.color)
                    PieceType.King -> kingMoves(board, r, c, p.color)
                    PieceType.Bishop -> slidingMoves(board, r, c, p.color, listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1))
                    PieceType.Rook -> slidingMoves(board, r, c, p.color, listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1))
                    PieceType.Queen -> slidingMoves(board, r, c, p.color, listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1, -1 to 0, 1 to 0, 0 to -1, 0 to 1))
                }
                if (kingPos in moves) return true
            }
        }
    }
    return false
}

private fun isCheckmate(board: Array<Array<Piece?>>, color: PieceColor): Boolean {
    if (!isInCheck(board, color)) return false
    for (r in 0 until 8) {
        for (c in 0 until 8) {
            val p = board[r][c]
            if (p != null && p.color == color) {
                val moves = legalMovesForPiece(board, r, c)
                if (moves.isNotEmpty()) return false
            }
        }
    }
    return true
}

private fun undoMove(board: Array<Array<Piece?>>, from: Pair<Int, Int>, to: Pair<Int, Int>): Array<Array<Piece?>> {
    // Basic undo doesn't handle captures or promotions properly without more state
    // but we can just re-simulate if needed.
    return board
}
