package org.sergiomc.chess

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.ui.theme.TeamVoteChessTheme

class ChessActivity : ComponentActivity() {
    companion object {
        const val EXTRA_LANGUAGE_CODE = "extra_language_code"
        const val EXTRA_GAME_ID = "extra_game_id"
        const val EXTRA_GAME_CODE = "extra_game_code"
        const val EXTRA_PLAYER_TEAM = "extra_player_team"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UiText.init(applicationContext)
        enableEdgeToEdge()
        val appLanguage = AppLanguage.fromCode(intent.getStringExtra(EXTRA_LANGUAGE_CODE))
        val gameId = intent.getStringExtra(EXTRA_GAME_ID)
        val gameCode = intent.getStringExtra(EXTRA_GAME_CODE)
        val playerTeam = intent.getStringExtra(EXTRA_PLAYER_TEAM)
        setContent {
            TeamVoteChessTheme {
                ChessScreen(
                    uiLanguage = appLanguage,
                    gameId = gameId,
                    gameCode = gameCode,
                    playerTeamExtra = playerTeam,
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
    ColorOption("ivory", Color(0xFFFFF8E1)),
    ColorOption("gold", Color(0xFFFFD54F)),
    ColorOption("gray", Color(0xFFE0E0E0))
)

private val blackPieceOptions = listOf(
    ColorOption("black", Color.Black),
    ColorOption("dark_gray", Color(0xFF424242)),
    ColorOption("blue", Color(0xFF1E3A5F)),
    ColorOption("brown", Color(0xFF5D4037))
)

private val lightSquareOptions = listOf(
    ColorOption("classic_light", Color(0xFFEEEED2)),
    ColorOption("sand", Color(0xFFF5DEB3)),
    ColorOption("light_blue", Color(0xFFDCEBFF)),
    ColorOption("light_gray", Color(0xFFE0E0E0))
)

private val darkSquareOptions = listOf(
    ColorOption("classic_dark", Color(0xFF769656)),
    ColorOption("brown", Color(0xFFA1887F)),
    ColorOption("blue", Color(0xFF5C6F8F)),
    ColorOption("dark_gray", Color(0xFF757575))
)

private const val CHESS_PREFS = "chess_board_prefs"
private const val KEY_PIECE_SIZE = "piece_size"
private const val KEY_WHITE_PIECE = "white_piece_color"
private const val KEY_BLACK_PIECE = "black_piece_color"
private const val KEY_LIGHT_SQUARE = "light_square_color"
private const val KEY_DARK_SQUARE = "dark_square_color"

private const val DEFAULT_WHITE_PIECE_KEY = "white"
private const val DEFAULT_BLACK_PIECE_KEY = "black"
private const val DEFAULT_LIGHT_SQUARE_KEY = "classic_light"
private const val DEFAULT_DARK_SQUARE_KEY = "classic_dark"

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
        pieceSize = prefs.getFloat(KEY_PIECE_SIZE, 21f),
        whitePieceKey = prefs.getString(KEY_WHITE_PIECE, DEFAULT_WHITE_PIECE_KEY) ?: DEFAULT_WHITE_PIECE_KEY,
        blackPieceKey = prefs.getString(KEY_BLACK_PIECE, DEFAULT_BLACK_PIECE_KEY) ?: DEFAULT_BLACK_PIECE_KEY,
        lightSquareKey = prefs.getString(KEY_LIGHT_SQUARE, DEFAULT_LIGHT_SQUARE_KEY) ?: DEFAULT_LIGHT_SQUARE_KEY,
        darkSquareKey = prefs.getString(KEY_DARK_SQUARE, DEFAULT_DARK_SQUARE_KEY) ?: DEFAULT_DARK_SQUARE_KEY
    )
}

private fun saveBoardUiSettings(context: Context, settings: BoardUiSettings) {
    context.getSharedPreferences(CHESS_PREFS, Context.MODE_PRIVATE)
        .edit()
        .putFloat(KEY_PIECE_SIZE, settings.pieceSize)
        .putString(KEY_WHITE_PIECE, settings.whitePieceKey)
        .putString(KEY_BLACK_PIECE, settings.blackPieceKey)
        .putString(KEY_LIGHT_SQUARE, settings.lightSquareKey)
        .putString(KEY_DARK_SQUARE, settings.darkSquareKey)
        .apply()
}

private fun colorForKey(options: List<ColorOption>, key: String, defaultKey: String): Color {
    val matched = options.firstOrNull { it.key == key }
    if (matched != null) return matched.color
    return options.firstOrNull { it.key == defaultKey }?.color ?: options.first().color
}

private fun keyForColor(options: List<ColorOption>, color: Color, defaultKey: String): String {
    return options.firstOrNull { it.color == color }?.key ?: defaultKey
}

private fun pieceColorFromTeam(team: String): PieceColor? {
    return when (team.lowercase()) {
        "white" -> PieceColor.White
        "black" -> PieceColor.Black
        else -> null
    }
}

private fun boardSquare(row: Int, col: Int): String {
    val file = ('a'.code + col).toChar()
    val rank = 8 - row
    return "$file$rank"
}

private fun encodeVoteMove(from: Pair<Int, Int>, to: Pair<Int, Int>): String {
    return boardSquare(from.first, from.second) + boardSquare(to.first, to.second)
}

private fun pieceFromFenChar(value: Char): Piece? {
    val color = if (value.isUpperCase()) PieceColor.White else PieceColor.Black
    val type = when (value.lowercaseChar()) {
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
    val rows = fen.trim().split(" ").firstOrNull()?.split("/") ?: return null
    if (rows.size != 8) return null

    val board = Array(8) { arrayOfNulls<Piece>(8) }

    for ((rowIndex, rowValue) in rows.withIndex()) {
        var colIndex = 0

        for (char in rowValue) {
            if (char.isDigit()) {
                val emptySquares = char.digitToInt()
                if (emptySquares !in 1..8) return null
                colIndex += emptySquares
                if (colIndex > 8) return null
                continue
            }

            val piece = pieceFromFenChar(char) ?: return null
            if (colIndex !in 0..7) return null
            board[rowIndex][colIndex] = piece
            colIndex += 1
        }

        if (colIndex != 8) return null
    }

    return board
}

private fun mapSubmitVoteErrorMessage(exception: Exception?, uiLanguage: AppLanguage): String {
    val code = (exception as? FirebaseFunctionsException)?.code
    val message = exception?.message?.lowercase().orEmpty()
    return when (code) {
        FirebaseFunctionsException.Code.FAILED_PRECONDITION -> when {
            message.contains("not started") -> UiText.gameNotStarted(uiLanguage)
            message.contains("already voted") -> UiText.voteAlreadySubmitted(uiLanguage)
            message.contains("spectator") -> UiText.voteSpectatorBlocked(uiLanguage)
            message.contains("not your team turn") -> UiText.voteWaitTurn(uiLanguage)
            message.contains("opposite team") -> UiText.voteWaitOpponent(uiLanguage)
            else -> UiText.voteError(uiLanguage)
        }
        FirebaseFunctionsException.Code.NOT_FOUND -> UiText.joinGameNotFound(uiLanguage)
        FirebaseFunctionsException.Code.PERMISSION_DENIED,
        FirebaseFunctionsException.Code.UNAUTHENTICATED -> UiText.joinGameAuthRequired(uiLanguage)
        else -> UiText.voteError(uiLanguage)
    }
}

private fun displayMemberName(uid: String, namesByUid: Map<String, String>): String {
    return namesByUid[uid] ?: uid.take(8)
}

private data class ChatMessage(val uid: String, val name: String, val message: String)

private fun buildMemberName(name: String?, lastName: String?, email: String?, uid: String): String {
    val fullName = listOf(name.orEmpty().trim(), lastName.orEmpty().trim())
        .filter { it.isNotBlank() }
        .joinToString(" ")
    if (fullName.isNotBlank()) return fullName
    if (!email.isNullOrBlank()) return email
    return uid.take(8)
}

private fun submitVoteDebugInfo(exception: Exception?): String {
    val fe = exception as? FirebaseFunctionsException
    val code = fe?.code?.name ?: "UNKNOWN"
    val message = fe?.message ?: exception?.message ?: "no-message"
    val details = fe?.details?.toString() ?: "no-details"
    return "code=$code | msg=$message | details=$details"
}

private fun isDebuggableApp(context: Context): Boolean {
    return (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
}

private fun mapCloseRoundErrorMessage(exception: Exception?, uiLanguage: AppLanguage): String {
    val code = (exception as? FirebaseFunctionsException)?.code
    val message = exception?.message?.lowercase().orEmpty()
    return when (code) {
        FirebaseFunctionsException.Code.FAILED_PRECONDITION -> when {
            message.contains("both teams") -> UiText.startGameNeedTeams(uiLanguage)
            message.contains("still open") -> UiText.closeRoundNotReady(uiLanguage)
            else -> UiText.closeRoundError(uiLanguage)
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
    var showChatDialog by remember { mutableStateOf(false) }
    var isSubmittingVote by remember { mutableStateOf(false) }
    var isClosingRound by remember { mutableStateOf(false) }
    var isRefreshingGame by remember { mutableStateOf(false) }
    var onlineTurn by remember { mutableStateOf("white") }
    var onlineVoteRound by remember { mutableStateOf(0) }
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

    DisposableEffect(isOnlineGame, gameId, currentUid) {
        if (!isOnlineGame || gameId.isNullOrBlank()) {
            onDispose { }
        } else {
            val gameRef = firestore.collection("games").document(gameId)
            val gameListener = gameRef.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    transientMessage = UiText.onlineSyncError(uiLanguage)
                    return@addSnapshotListener
                }

                val gameSnapshot = snapshot ?: return@addSnapshotListener
                if (!gameSnapshot.exists()) {
                    transientMessage = UiText.joinGameNotFound(uiLanguage)
                    return@addSnapshotListener
                }
                applyGameSnapshot(gameSnapshot)
            }

            val memberListener = if (!currentUid.isNullOrBlank()) {
                gameRef.collection("members").document(currentUid)
                    .addSnapshotListener { snapshot, _ ->
                        val teamValue = snapshot?.getString("team")
                        if (!teamValue.isNullOrBlank()) {
                            playerTeam = teamValue
                        }
                    }
            } else {
                null
            }

            val membersListListener = gameRef.collection("members")
                .addSnapshotListener { snapshot, _ ->
                    val docs = snapshot?.documents.orEmpty()
                    whiteMemberUids = docs
                        .filter { it.getString("team") == "white" }
                        .map { it.id }
                    blackMemberUids = docs
                        .filter { it.getString("team") == "black" }
                        .map { it.id }

                    docs.forEach { memberDoc ->
                        val uid = memberDoc.id
                        if (memberNamesByUid.containsKey(uid)) return@forEach
                        firestore.collection("users").document(uid).get()
                            .addOnSuccessListener { userDoc ->
                                val value = buildMemberName(
                                    name = userDoc.getString("name"),
                                    lastName = userDoc.getString("lastName"),
                                    email = userDoc.getString("email"),
                                    uid = uid
                                )
                                memberNamesByUid = memberNamesByUid + (uid to value)
                            }
                            .addOnFailureListener {
                                memberNamesByUid = memberNamesByUid + (uid to uid.take(8))
                            }
                    }
                }

            onDispose {
                gameListener.remove()
                memberListener?.remove()
                membersListListener.remove()
            }
        }
    }

    DisposableEffect(isOnlineGame, gameId, currentUid, playerTeam, onlineVoteRound) {
        if (!isOnlineGame || gameId.isNullOrBlank() || currentUid.isNullOrBlank()) {
            hasVotedThisRound = false
            teamVotesByUid = emptyMap()
            onDispose { }
        } else if (playerTeam != "white" && playerTeam != "black") {
            hasVotedThisRound = false
            teamVotesByUid = emptyMap()
            onDispose { }
        } else if (onlineVoteRound <= 0) {
            hasVotedThisRound = false
            teamVotesByUid = emptyMap()
            onDispose { }
        } else {
            val votesListener = firestore.collection("games").document(gameId)
                .collection("votes")
                .whereEqualTo("round", onlineVoteRound.toLong())
                .whereEqualTo("team", playerTeam)
                .addSnapshotListener { snapshot, _ ->
                    val docs = snapshot?.documents.orEmpty()
                    val updatedVotes = mutableMapOf<String, String>()
                    var voted = false
                    docs.forEach { voteDoc ->
                        val uid = voteDoc.id
                        val move = voteDoc.getString("move").orEmpty()
                        if (move.isNotBlank()) {
                            updatedVotes[uid] = move
                        }
                        if (uid == currentUid) {
                            voted = true
                        }
                    }
                    teamVotesByUid = updatedVotes
                    hasVotedThisRound = voted
                    if (!voted) {
                        showTeamVotesDialog = false
                    }
                }

            onDispose {
                votesListener.remove()
            }
        }
    }

    DisposableEffect(isOnlineGame, gameId) {
        if (!isOnlineGame || gameId.isNullOrBlank()) {
            roundVotesHistory = emptyList()
            onDispose { }
        } else {
            val movesListener = firestore.collection("games").document(gameId)
                .collection("moves")
                .orderBy("round")
                .addSnapshotListener { snapshot, _ ->
                    val rows = snapshot?.documents.orEmpty()
                        .mapNotNull { moveDoc ->
                            val round = (moveDoc.getLong("round") ?: return@mapNotNull null).toInt()
                            val selectedMove = moveDoc.getString("move").orEmpty()
                            if (selectedMove.isBlank()) return@mapNotNull null

                            val votesByUid = (moveDoc.get("votesByUid") as? Map<*, *>)
                                ?.mapNotNull { (k, v) ->
                                    val uid = k as? String ?: return@mapNotNull null
                                    val move = (v as? String)?.trim().orEmpty()
                                    if (move.isBlank()) null else uid to move
                                }
                                ?.toMap()
                                ?: emptyMap()

                            RoundVoteHistoryItem(
                                round = round,
                                team = moveDoc.getString("team").orEmpty(),
                                selectedMove = selectedMove,
                                votesByUid = votesByUid
                            )
                        }

                    roundVotesHistory = rows
                }

            onDispose {
                movesListener.remove()
            }
        }
    }

    LaunchedEffect(isOnlineGame, onlineDeadlineMs, onlineStatus) {
        if (!isOnlineGame || onlineStatus != "active") {
            secondsRemaining = null
            return@LaunchedEffect
        }

        val deadline = onlineDeadlineMs ?: run {
            secondsRemaining = null
            return@LaunchedEffect
        }

        while (true) {
            val now = System.currentTimeMillis()
            val remaining = max(0L, ((deadline - now) + 999L) / 1000L)
            secondsRemaining = remaining
            if (remaining <= 0L) {
                break
            }
            delay(1000)
        }
    }

    fun persistBoardSettings(
        updatedPieceSize: Float = pieceSize,
        updatedWhitePieceColor: Color = whitePieceColor,
        updatedBlackPieceColor: Color = blackPieceColor,
        updatedLightSquareColor: Color = lightSquareColor,
        updatedDarkSquareColor: Color = darkSquareColor
    ) {
        saveBoardUiSettings(
            context,
            BoardUiSettings(
                pieceSize = updatedPieceSize,
                whitePieceKey = keyForColor(whitePieceOptions, updatedWhitePieceColor, DEFAULT_WHITE_PIECE_KEY),
                blackPieceKey = keyForColor(blackPieceOptions, updatedBlackPieceColor, DEFAULT_BLACK_PIECE_KEY),
                lightSquareKey = keyForColor(lightSquareOptions, updatedLightSquareColor, DEFAULT_LIGHT_SQUARE_KEY),
                darkSquareKey = keyForColor(darkSquareOptions, updatedDarkSquareColor, DEFAULT_DARK_SQUARE_KEY)
            )
        )
    }

    fun submitVote(move: String) {
        if (gameId.isNullOrBlank() || isSubmittingVote) return
        val alreadyVoted = if (isCreatorControllingBot) hasVotedAsBotThisRound else hasVotedThisRound
        if (alreadyVoted) {
            transientMessage = UiText.voteAlreadySubmitted(uiLanguage)
            return
        }

        isSubmittingVote = true
        functions
            .getHttpsCallable("submitVote")
            .call(
                mapOf(
                    "gameId" to gameId,
                    "move" to move
                )
            )
            .addOnSuccessListener {
                isSubmittingVote = false
                if (isCreatorControllingBot) {
                    hasVotedAsBotThisRound = true
                }
                transientMessage = UiText.voteSubmitted(uiLanguage, move)
            }
            .addOnFailureListener { exception ->
                isSubmittingVote = false
                Log.e("VoteChess", "submitVote failed: ${submitVoteDebugInfo(exception)}", exception)
                transientMessage = if (isDebuggableApp(context)) {
                    "${mapSubmitVoteErrorMessage(exception, uiLanguage)} (${submitVoteDebugInfo(exception)})"
                } else {
                    mapSubmitVoteErrorMessage(exception, uiLanguage)
                }
            }
    }

    fun closeVoteRound() {
        if (gameId.isNullOrBlank() || isClosingRound) return

        isClosingRound = true
        functions
            .getHttpsCallable("closeVoteRound")
            .call(
                mapOf(
                    "gameId" to gameId
                )
            )
            .addOnSuccessListener { result ->
                isClosingRound = false
                val data = result.data as? Map<*, *>
                val started = data?.get("started") as? Boolean ?: false
                val selectedMove = data?.get("selectedMove") as? String
                val gameFinished = data?.get("gameFinished") as? Boolean ?: false
                val gameDraw = data?.get("gameDraw") as? Boolean ?: false
                val winnerTeam = data?.get("winnerTeam") as? String
                val loserTeam = data?.get("loserTeam") as? String
                val finishReason = data?.get("finishReason") as? String
                transientMessage = if (started) {
                    UiText.gameStarted(uiLanguage)
                } else if (
                    selectedMove.isNullOrBlank() &&
                    gameFinished &&
                    !gameDraw &&
                    finishReason == "no_move_forfeit"
                ) {
                    val teamLabel = UiText.teamName(uiLanguage, loserTeam ?: onlineTurn)
                    UiText.roundClosedNoMoveTeamForfeit(uiLanguage, teamLabel)
                } else if (selectedMove.isNullOrBlank() && gameFinished && !gameDraw && !winnerTeam.isNullOrBlank()) {
                    UiText.roundClosedNoVotesForfeit(uiLanguage)
                } else if (selectedMove.isNullOrBlank()) {
                    UiText.roundClosedWithoutMove(uiLanguage)
                } else {
                    UiText.roundClosedWithMove(uiLanguage, selectedMove)
                }
            }
            .addOnFailureListener { exception ->
                isClosingRound = false
                transientMessage = mapCloseRoundErrorMessage(exception, uiLanguage)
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

    LaunchedEffect(isOnlineGame, isCreator, onlineStatus, onlineVoteRound, secondsRemaining, isClosingRound) {
        if (!isOnlineGame || !isCreator || onlineStatus != "active") return@LaunchedEffect
        if (onlineVoteRound <= 0) return@LaunchedEffect
        if (secondsRemaining != 0L || isClosingRound) return@LaunchedEffect
        closeVoteRound()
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
                    text = if (isOnlineGame) {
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
                            IconButton(onClick = { showChatDialog = true }) {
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
                            val newBoard = movePiece(board, selected, row to col)
                            board = newBoard
                            moveHistory = moveHistory + listOf(selected to (row to col))
                            selectedSquare = null
                            validMoves = emptySet()
                            val nextTurn = if (currentTurn == PieceColor.White) PieceColor.Black else PieceColor.White
                            currentTurn = nextTurn

                            gameStatus = when {
                                isCheckmate(newBoard, nextTurn) -> UiText.checkmateWinner(uiLanguage, whiteWins = nextTurn != PieceColor.White)
                                isInCheck(newBoard, nextTurn) -> UiText.check(uiLanguage)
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
                                val cur = historyViewRound
                                historyViewRound = if (cur == null) {
                                    maxRound
                                } else {
                                    sortedHistoryRounds.lastOrNull { it < cur }
                                }
                            },
                            enabled = historyViewRound != minRound
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ArrowBack,
                                contentDescription = "Previous move",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        // Round indicator
                        Text(
                            text = historyViewRound
                                ?.let { UiText.historyRoundLabel(uiLanguage, it) }
                                ?: UiText.historyLive(uiLanguage),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        // ▶ Next
                        IconButton(
                            onClick = {
                                val cur = historyViewRound ?: return@IconButton
                                // firstOrNull returning null means "beyond last round" → live
                                historyViewRound = sortedHistoryRounds.firstOrNull { it > cur }
                            },
                            enabled = historyViewRound != null
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ArrowForward,
                                contentDescription = "Next move",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        // "Live" shortcut when browsing history
                        if (isInHistoryMode) {
                            TextButton(onClick = { historyViewRound = null }) {
                                Text(
                                    text = UiText.historyLive(uiLanguage),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.padding(top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (moveHistory.isNotEmpty()) {
                                val lastMove = moveHistory.last()
                                moveHistory = moveHistory.dropLast(1)
                                board = undoMove(board, lastMove.first, lastMove.second)
                                currentTurn = if (currentTurn == PieceColor.White) PieceColor.Black else PieceColor.White
                                selectedSquare = null
                                validMoves = emptySet()
                                gameStatus = ""
                            }
                        },
                        enabled = moveHistory.isNotEmpty() && !isOnlineGame
                    ) {
                        Text(UiText.undo(uiLanguage))
                    }

                    Button(
                        onClick = {
                            onExit()
                        }
                    ) {
                        Text(UiText.exit(uiLanguage))
                    }
                }

                if (isOnlineGame && isCreator && onlineVoteRound == 0) {
                    val canStartGame = if (isBotGame) {
                        // Bot game: start is always allowed.
                        true
                    } else {
                        whiteMemberUids.isNotEmpty() && blackMemberUids.isNotEmpty()
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                    ) {
                        Text(
                            text = UiText.roundControls(uiLanguage),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        Button(
                            onClick = { closeVoteRound() },
                            enabled = !isClosingRound && onlineStatus == "active" && canStartGame,
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            Text(
                                if (isClosingRound) UiText.startingGame(uiLanguage)
                                else UiText.startGame(uiLanguage)
                            )
                        }

                        if (!canStartGame) {
                            Text(
                                text = if (isBotGame)
                                    UiText.startGameNeedHumanTeam(uiLanguage)
                                else
                                    UiText.startGameNeedTeams(uiLanguage),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }

                if (isOnlineGame && !isCreator && onlineVoteRound == 0 && onlineStatus == "active") {
                    Button(
                        onClick = { refreshGameState() },
                        enabled = !isRefreshingGame,
                        modifier = Modifier.padding(top = 16.dp)
                    ) {
                        Text(
                            if (isRefreshingGame) UiText.refreshing(uiLanguage)
                            else UiText.refresh(uiLanguage)
                        )
                    }
                }
            }

            if (showSettingsDialog) {
                SettingsDialog(
                    pieceSize = pieceSize,
                    onPieceSizeChange = {
                        pieceSize = it
                        persistBoardSettings(updatedPieceSize = it)
                    },
                    whitePieceColor = whitePieceColor,
                    onWhitePieceColorChange = {
                        whitePieceColor = it
                        persistBoardSettings(updatedWhitePieceColor = it)
                    },
                    blackPieceColor = blackPieceColor,
                    onBlackPieceColorChange = {
                        blackPieceColor = it
                        persistBoardSettings(updatedBlackPieceColor = it)
                    },
                    lightSquareColor = lightSquareColor,
                    onLightSquareColorChange = {
                        lightSquareColor = it
                        persistBoardSettings(updatedLightSquareColor = it)
                    },
                    darkSquareColor = darkSquareColor,
                    onDarkSquareColorChange = {
                        darkSquareColor = it
                        persistBoardSettings(updatedDarkSquareColor = it)
                    },
                    uiLanguage = uiLanguage,
                    onDismiss = { showSettingsDialog = false }
                )
            }

            if (showMembersDialog) {
                AlertDialog(
                    onDismissRequest = { showMembersDialog = false },
                    title = { Text(UiText.membersTitle(uiLanguage)) },
                    text = {
                        Column {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = UiText.membersWhite(uiLanguage),
                                    modifier = Modifier.weight(1f),
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = UiText.membersBlack(uiLanguage),
                                    modifier = Modifier.weight(1f),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            val rows = max(whiteMemberUids.size, blackMemberUids.size)
                            val effectiveWhiteUids = if (isBotGame && botTeam == "white" && whiteMemberUids.isEmpty())
                                listOf("__bot__") else whiteMemberUids
                            val effectiveBlackUids = if (isBotGame && botTeam == "black" && blackMemberUids.isEmpty())
                                listOf("__bot__") else blackMemberUids
                            val effectiveRows = max(effectiveWhiteUids.size, effectiveBlackUids.size)
                            if (rows == 0 && !isBotGame) {
                                Text(
                                    text = UiText.membersNone(uiLanguage),
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            } else {
                                for (index in 0 until effectiveRows) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp)
                                    ) {
                                        Text(
                                            text = effectiveWhiteUids.getOrNull(index)
                                                ?.let { uid ->
                                                    if (uid == "__bot__") UiText.botMember(uiLanguage)
                                                    else displayMemberName(uid, memberNamesByUid)
                                                }
                                                .orEmpty(),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = effectiveBlackUids.getOrNull(index)
                                                ?.let { uid ->
                                                    if (uid == "__bot__") UiText.botMember(uiLanguage)
                                                    else displayMemberName(uid, memberNamesByUid)
                                                }
                                                .orEmpty(),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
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

            if (showGameFinishedDialog && onlineStatus == "finished") {
                AlertDialog(
                    onDismissRequest = { showGameFinishedDialog = false },
                    title = { Text(UiText.gameFinishedTitle(uiLanguage)) },
                    text = {
                        Column {
                            if (onlineWinnerTeam.isNullOrBlank()) {
                                Text(
                                    text = UiText.gameFinishedDraw(uiLanguage, onlineDrawReason),
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                Text(
                                    text = UiText.gameFinishedWinner(
                                        uiLanguage,
                                        UiText.teamName(uiLanguage, onlineWinnerTeam.orEmpty())
                                    ),
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = UiText.gameFinishedMembers(uiLanguage),
                                    modifier = Modifier.padding(top = 10.dp)
                                )

                                if (winningMemberUids.isEmpty()) {
                                    Text(
                                        text = UiText.membersNone(uiLanguage),
                                        modifier = Modifier.padding(top = 6.dp)
                                    )
                                } else {
                                    winningMemberUids.forEach { uid ->
                                        Text(
                                            text = "- ${displayMemberName(uid, memberNamesByUid)}",
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showGameFinishedDialog = false }) {
                            Text(UiText.close(uiLanguage))
                        }
                    }
                )
            }

            if (showTeamVotesDialog) {
                val teammateVotes = teamVotesByUid
                    .toList()
                    .sortedBy { displayMemberName(it.first, memberNamesByUid) }

                AlertDialog(
                    onDismissRequest = { showTeamVotesDialog = false },
                    title = { Text(UiText.teamVotes(uiLanguage)) },
                    text = {
                        Column {
                            if (teammateVotes.isEmpty()) {
                                Text(UiText.teamVotesNoOthers(uiLanguage))
                            } else {
                                teammateVotes.forEach { (uid, move) ->
                                    val playerName = displayMemberName(uid, memberNamesByUid)
                                    Text(
                                        text = buildAnnotatedString {
                                            withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                                                append(playerName)
                                            }
                                            append(": $move")
                                        },
                                        modifier = Modifier.padding(top = 6.dp)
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
                        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                            if (roundVotesHistory.isEmpty()) {
                                Text(UiText.roundVotesHistoryEmpty(uiLanguage))
                            } else {
                                roundVotesHistory.forEach { row ->
                                    Text(
                                        text = UiText.roundVotesHistoryRound(
                                            uiLanguage,
                                            row.round,
                                            UiText.teamName(uiLanguage, row.team),
                                            row.selectedMove
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(top = 8.dp)
                                    )

                                    if (row.votesByUid.isEmpty()) {
                                        Text(
                                            text = UiText.roundVotesHistoryNoVotes(uiLanguage),
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    } else {
                                        row.votesByUid
                                            .toList()
                                            .sortedBy { displayMemberName(it.first, memberNamesByUid) }
                                            .forEach { (uid, move) ->
                                                val playerName = displayMemberName(uid, memberNamesByUid)
                                                Text(
                                                    text = buildAnnotatedString {
                                                        withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                                                            append(playerName)
                                                        }
                                                        append(": $move")
                                                    },
                                                    modifier = Modifier.padding(top = 4.dp)
                                                )
                                            }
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

            // Dialog: votes for the specific history round being viewed
            if (showHistoryRoundVotesDialog && isInHistoryMode) {
                val viewedRound = historyViewRound
                val historyItem = roundVotesHistory.firstOrNull { it.round == viewedRound }
                AlertDialog(
                    onDismissRequest = { showHistoryRoundVotesDialog = false },
                    title = {
                        Text(UiText.historyRoundVotesTitle(uiLanguage, viewedRound ?: 0))
                    },
                    text = {
                        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                            if (historyItem == null) {
                                Text(UiText.roundVotesHistoryEmpty(uiLanguage))
                            } else {
                                Text(
                                    text = UiText.roundVotesHistoryRound(
                                        uiLanguage,
                                        historyItem.round,
                                        UiText.teamName(uiLanguage, historyItem.team),
                                        historyItem.selectedMove
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                                if (historyItem.votesByUid.isEmpty()) {
                                    Text(UiText.roundVotesHistoryNoVotes(uiLanguage))
                                } else {
                                    historyItem.votesByUid.toList()
                                        .sortedBy { displayMemberName(it.first, memberNamesByUid) }
                                        .forEach { (uid, move) ->
                                            val playerName = displayMemberName(uid, memberNamesByUid)
                                            Text(
                                                text = buildAnnotatedString {
                                                    withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                                                        append(playerName)
                                                    }
                                                    append(": $move")
                                                },
                                                modifier = Modifier.padding(top = 4.dp)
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

            if (showChatDialog && isOnlineGame && !gameId.isNullOrBlank() && !currentUid.isNullOrBlank()
                && (playerTeam == "white" || playerTeam == "black")
            ) {
                TeamChatDialog(
                    gameId = gameId,
                    team = playerTeam,
                    currentUid = currentUid,
                    currentUserName = memberNamesByUid[currentUid] ?: currentUid.take(8),
                    firestore = firestore,
                    uiLanguage = uiLanguage,
                    onDismiss = { showChatDialog = false }
                )
            }
        }
    }
}

@Composable
private fun TeamChatDialog(
    gameId: String,
    team: String,
    currentUid: String,
    currentUserName: String,
    firestore: FirebaseFirestore,
    uiLanguage: AppLanguage,
    onDismiss: () -> Unit
) {
    val chatCollection = "chat_$team"
    var messages by remember { mutableStateOf(emptyList<ChatMessage>()) }
    var inputText by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var sendError by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    DisposableEffect(gameId, team) {
        val reg = firestore.collection("games").document(gameId)
            .collection(chatCollection)
            .orderBy("sentAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, _ ->
                val msgs = snap?.documents.orEmpty().mapNotNull { doc ->
                    val msg = doc.getString("message") ?: return@mapNotNull null
                    ChatMessage(
                        uid = doc.getString("uid") ?: "",
                        name = doc.getString("name") ?: "",
                        message = msg
                    )
                }
                messages = msgs
                scope.launch {
                    if (msgs.isNotEmpty()) listState.animateScrollToItem(msgs.lastIndex)
                }
            }
        onDispose { reg.remove() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.teamChatTitle(uiLanguage, team)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (messages.isEmpty()) {
                    Text(
                        text = UiText.teamChatEmpty(uiLanguage),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .padding(bottom = 8.dp)
                    ) {
                        items(messages) { msg ->
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Text(
                                    text = if (msg.uid == currentUid)
                                        UiText.teamChatMe(uiLanguage)
                                    else
                                        msg.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = msg.message,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text(UiText.teamChatPlaceholder(uiLanguage)) },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                    enabled = !isSending
                )
                if (sendError != null) {
                    Text(
                        text = sendError!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val text = inputText.trim()
                    if (text.isBlank()) return@Button
                    isSending = true
                    sendError = null
                    val data = hashMapOf(
                        "uid" to currentUid,
                        "name" to currentUserName,
                        "message" to text,
                        "sentAt" to FieldValue.serverTimestamp()
                    )
                    firestore.collection("games").document(gameId)
                        .collection(chatCollection)
                        .add(data)
                        .addOnSuccessListener {
                            isSending = false
                            inputText = ""
                        }
                        .addOnFailureListener {
                            isSending = false
                            sendError = UiText.teamChatError(uiLanguage)
                        }
                },
                enabled = !isSending && inputText.isNotBlank()
            ) {
                Text(if (isSending) UiText.teamChatSending(uiLanguage) else UiText.teamChatSend(uiLanguage))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(UiText.close(uiLanguage)) }
        }
    )
}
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
    val selectedColor = Color(0xFFF4D35E)
    val validMoveColor = Color(0xFF4D96FF)

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val cellSize = maxWidth / 8
        // Scale piece font proportionally to cell size (44.dp was the original fixed size)
        val adaptedFontSize = (pieceSize * (cellSize.value / 44f)).sp

        Column(modifier = Modifier.border(1.dp, Color.Black)) {
            for (row in 0..7) {
                Row {
                    for (col in 0..7) {
                        val baseColor = if ((row + col) % 2 == 0) lightSquareColor else darkSquareColor
                        val isSelected = selectedSquare == (row to col)
                        val isValidMove = (row to col) in validMoves

                        val squareColor = when {
                            isSelected -> selectedColor
                            isValidMove -> validMoveColor.copy(alpha = 0.55f)
                            else -> baseColor
                        }

                        Box(
                            modifier = Modifier
                                .size(cellSize)
                                .background(squareColor)
                                .clickable { onSquareClick(row, col) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = pieceSymbol(board[row][col]),
                                fontWeight = FontWeight.Bold,
                                fontSize = adaptedFontSize,
                                color = if (board[row][col]?.color == PieceColor.White) whitePieceColor else blackPieceColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsDialog(
    pieceSize: Float,
    onPieceSizeChange: (Float) -> Unit,
    whitePieceColor: Color,
    onWhitePieceColorChange: (Color) -> Unit,
    blackPieceColor: Color,
    onBlackPieceColorChange: (Color) -> Unit,
    lightSquareColor: Color,
    onLightSquareColorChange: (Color) -> Unit,
    darkSquareColor: Color,
    onDarkSquareColorChange: (Color) -> Unit,
    uiLanguage: AppLanguage,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.boardSettings(uiLanguage)) },
        text = {
            Column {
                Text(UiText.pieceSize(uiLanguage, pieceSize.toInt()))
                Slider(
                    value = pieceSize,
                    onValueChange = onPieceSizeChange,
                    valueRange = 16f..32f
                )

                ColorSelector(
                    title = UiText.whitePiecesColor(uiLanguage),
                    options = whitePieceOptions,
                    selectedColor = whitePieceColor,
                    onColorSelected = onWhitePieceColorChange,
                    uiLanguage = uiLanguage
                )

                ColorSelector(
                    title = UiText.blackPiecesColor(uiLanguage),
                    options = blackPieceOptions,
                    selectedColor = blackPieceColor,
                    onColorSelected = onBlackPieceColorChange,
                    uiLanguage = uiLanguage
                )

                ColorSelector(
                    title = UiText.lightSquares(uiLanguage),
                    options = lightSquareOptions,
                    selectedColor = lightSquareColor,
                    onColorSelected = onLightSquareColorChange,
                    uiLanguage = uiLanguage
                )

                ColorSelector(
                    title = UiText.darkSquares(uiLanguage),
                    options = darkSquareOptions,
                    selectedColor = darkSquareColor,
                    onColorSelected = onDarkSquareColorChange,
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
    title: String,
    options: List<ColorOption>,
    selectedColor: Color,
    onColorSelected: (Color) -> Unit,
    uiLanguage: AppLanguage
) {
    Column(modifier = Modifier.padding(top = 8.dp)) {
        Text(title, style = MaterialTheme.typography.bodyMedium)
        Row(
            modifier = Modifier.padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(option.color)
                        .border(
                            width = if (option.color == selectedColor) 3.dp else 1.dp,
                            color = if (option.color == selectedColor) Color.Black else Color.Gray
                        )
                        .clickable { onColorSelected(option.color) }
                )
            }
        }
        Text(
            text = UiText.colorName(options.firstOrNull { it.color == selectedColor }?.key.orEmpty(), uiLanguage),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

private fun pieceSymbol(piece: Piece?): String {
    if (piece == null) return ""
    val pieceCode = when (piece.type) {
        PieceType.King -> if (piece.color == PieceColor.White) "♔" else "♚"
        PieceType.Queen -> if (piece.color == PieceColor.White) "♕" else "♛"
        PieceType.Rook -> if (piece.color == PieceColor.White) "♖" else "♜"
        PieceType.Bishop -> if (piece.color == PieceColor.White) "♗" else "♝"
        PieceType.Knight -> if (piece.color == PieceColor.White) "♘" else "♞"
        PieceType.Pawn -> if (piece.color == PieceColor.White) "♙" else "♟"
    }
    return pieceCode
}

private fun squareToRowCol(square: String): Pair<Int, Int>? {
    if (square.length != 2) return null
    val col = square[0] - 'a'
    val row = 8 - (square[1].digitToIntOrNull() ?: return null)
    if (row !in 0..7 || col !in 0..7) return null
    return row to col
}

private fun replayBoardAtRound(history: List<RoundVoteHistoryItem>, targetRound: Int): Array<Array<Piece?>> {
    var replayBoard = initialBoard()
    history.sortedBy { it.round }
        .filter { it.round <= targetRound }
        .forEach { item ->
            val move = item.selectedMove
            if (move.length >= 4) {
                val from = squareToRowCol(move.substring(0, 2)) ?: return@forEach
                val to = squareToRowCol(move.substring(2, 4)) ?: return@forEach
                replayBoard = movePiece(replayBoard, from, to)
            }
        }
    return replayBoard
}

private fun initialBoard(): Array<Array<Piece?>> {
    val board = Array(8) { arrayOfNulls<Piece>(8) }

    // Black pieces.
    board[0][0] = Piece(PieceColor.Black, PieceType.Rook)
    board[0][1] = Piece(PieceColor.Black, PieceType.Knight)
    board[0][2] = Piece(PieceColor.Black, PieceType.Bishop)
    board[0][3] = Piece(PieceColor.Black, PieceType.Queen)
    board[0][4] = Piece(PieceColor.Black, PieceType.King)
    board[0][5] = Piece(PieceColor.Black, PieceType.Bishop)
    board[0][6] = Piece(PieceColor.Black, PieceType.Knight)
    board[0][7] = Piece(PieceColor.Black, PieceType.Rook)
    for (col in 0..7) {
        board[1][col] = Piece(PieceColor.Black, PieceType.Pawn)
    }

    // White pieces.
    board[7][0] = Piece(PieceColor.White, PieceType.Rook)
    board[7][1] = Piece(PieceColor.White, PieceType.Knight)
    board[7][2] = Piece(PieceColor.White, PieceType.Bishop)
    board[7][3] = Piece(PieceColor.White, PieceType.Queen)
    board[7][4] = Piece(PieceColor.White, PieceType.King)
    board[7][5] = Piece(PieceColor.White, PieceType.Bishop)
    board[7][6] = Piece(PieceColor.White, PieceType.Knight)
    board[7][7] = Piece(PieceColor.White, PieceType.Rook)
    for (col in 0..7) {
        board[6][col] = Piece(PieceColor.White, PieceType.Pawn)
    }

    return board
}

private fun legalMovesForPiece(board: Array<Array<Piece?>>, row: Int, col: Int): List<Pair<Int, Int>> {
    val piece = board[row][col] ?: return emptyList()

    return when (piece.type) {
        PieceType.Pawn -> pawnMoves(board, row, col, piece.color)
        PieceType.Rook -> slidingMoves(board, row, col, piece.color, listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1))
        PieceType.Bishop -> slidingMoves(board, row, col, piece.color, listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1))
        PieceType.Queen -> slidingMoves(
            board,
            row,
            col,
            piece.color,
            listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1, 1 to 1, 1 to -1, -1 to 1, -1 to -1)
        )
        PieceType.Knight -> knightMoves(board, row, col, piece.color)
        PieceType.King -> kingMoves(board, row, col, piece.color)
    }
}

private fun pawnMoves(board: Array<Array<Piece?>>, row: Int, col: Int, color: PieceColor): List<Pair<Int, Int>> {
    val moves = mutableListOf<Pair<Int, Int>>()
    val direction = if (color == PieceColor.White) -1 else 1
    val startRow = if (color == PieceColor.White) 6 else 1

    val oneStep = row + direction
    if (isInside(oneStep, col) && board[oneStep][col] == null) {
        moves.add(oneStep to col)

        val twoSteps = row + (2 * direction)
        if (row == startRow && isInside(twoSteps, col) && board[twoSteps][col] == null) {
            moves.add(twoSteps to col)
        }
    }

    for (deltaCol in listOf(-1, 1)) {
        val captureCol = col + deltaCol
        if (!isInside(oneStep, captureCol)) continue
        val target = board[oneStep][captureCol]
        if (target != null && target.color != color) {
            moves.add(oneStep to captureCol)
        }
    }

    return moves
}

private fun knightMoves(board: Array<Array<Piece?>>, row: Int, col: Int, color: PieceColor): List<Pair<Int, Int>> {
    val offsets = listOf(
        2 to 1, 2 to -1, -2 to 1, -2 to -1,
        1 to 2, 1 to -2, -1 to 2, -1 to -2
    )
    val moves = mutableListOf<Pair<Int, Int>>()

    for ((dr, dc) in offsets) {
        val nr = row + dr
        val nc = col + dc
        if (!isInside(nr, nc)) continue

        val target = board[nr][nc]
        if (target == null || target.color != color) {
            moves.add(nr to nc)
        }
    }

    return moves
}

private fun kingMoves(board: Array<Array<Piece?>>, row: Int, col: Int, color: PieceColor): List<Pair<Int, Int>> {
    val moves = mutableListOf<Pair<Int, Int>>()

    for (dr in -1..1) {
        for (dc in -1..1) {
            if (dr == 0 && dc == 0) continue
            val nr = row + dr
            val nc = col + dc
            if (!isInside(nr, nc)) continue

            val target = board[nr][nc]
            if (target == null || target.color != color) {
                moves.add(nr to nc)
            }
        }
    }

    return moves
}

private fun slidingMoves(
    board: Array<Array<Piece?>>,
    row: Int,
    col: Int,
    color: PieceColor,
    directions: List<Pair<Int, Int>>
): List<Pair<Int, Int>> {
    val moves = mutableListOf<Pair<Int, Int>>()

    for ((dr, dc) in directions) {
        var nr = row + dr
        var nc = col + dc

        while (isInside(nr, nc)) {
            val target = board[nr][nc]
            if (target == null) {
                moves.add(nr to nc)
            } else {
                if (target.color != color) {
                    moves.add(nr to nc)
                }
                break
            }
            nr += dr
            nc += dc
        }
    }

    return moves
}

private fun movePiece(
    board: Array<Array<Piece?>>,
    from: Pair<Int, Int>,
    to: Pair<Int, Int>
): Array<Array<Piece?>> {
    val copy = Array(8) { row -> Array(8) { col -> board[row][col] } }
    val moving = copy[from.first][from.second] ?: return copy

    copy[to.first][to.second] = maybePromotePawn(moving, to.first)
    copy[from.first][from.second] = null

    return copy
}

private fun maybePromotePawn(piece: Piece, targetRow: Int): Piece {
    val shouldPromote = piece.type == PieceType.Pawn &&
        ((piece.color == PieceColor.White && targetRow == 0) ||
            (piece.color == PieceColor.Black && targetRow == 7))

    return if (shouldPromote) Piece(piece.color, PieceType.Queen) else piece
}

private fun isInside(row: Int, col: Int): Boolean = row in 0..7 && col in 0..7

private fun findKing(board: Array<Array<Piece?>>, color: PieceColor): Pair<Int, Int>? {
    for (row in 0..7) {
        for (col in 0..7) {
            val piece = board[row][col]
            if (piece?.type == PieceType.King && piece.color == color) {
                return row to col
            }
        }
    }
    return null
}

private fun isInCheck(board: Array<Array<Piece?>>, color: PieceColor): Boolean {
    val kingPos = findKing(board, color) ?: return false
    val enemyColor = if (color == PieceColor.White) PieceColor.Black else PieceColor.White

    for (row in 0..7) {
        for (col in 0..7) {
            val piece = board[row][col]
            if (piece != null && piece.color == enemyColor) {
                val moves = legalMovesForPiece(board, row, col)
                if (kingPos in moves) return true
            }
        }
    }
    return false
}

private fun isCheckmate(board: Array<Array<Piece?>>, color: PieceColor): Boolean {
    if (!isInCheck(board, color)) return false

    for (row in 0..7) {
        for (col in 0..7) {
            val piece = board[row][col]
            if (piece != null && piece.color == color) {
                val moves = legalMovesForPiece(board, row, col)
                for ((nr, nc) in moves) {
                    val testBoard = movePiece(board, row to col, nr to nc)
                    if (!isInCheck(testBoard, color)) return false
                }
            }
        }
    }
    return true
}

private fun undoMove(
    board: Array<Array<Piece?>>,
    from: Pair<Int, Int>,
    to: Pair<Int, Int>
): Array<Array<Piece?>> {
    val copy = Array(8) { row -> Array(8) { col -> board[row][col] } }
    val piece = copy[to.first][to.second] ?: return copy

    copy[from.first][from.second] = piece
    copy[to.first][to.second] = null

    return copy
}

