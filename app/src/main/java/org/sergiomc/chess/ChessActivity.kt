package org.sergiomc.chess

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException

class ChessActivity : ComponentActivity() {
    companion object {
        const val EXTRA_LANGUAGE_CODE = "extra_language_code"
        const val EXTRA_GAME_ID = "extra_game_id"
        const val EXTRA_GAME_CODE = "extra_game_code"
        const val EXTRA_PLAYER_TEAM = "extra_player_team"
        const val EXTRA_IS_GUESS_MODE = "extra_is_guess_mode"
        const val EXTRA_PGN_MOVES = "extra_pgn_moves"
        const val EXTRA_IS_PREMIUM = "extra_is_premium"
        const val EXTRA_GUESS_MODE_OPTION = "extra_guess_mode_option"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val langCode = intent.getStringExtra(EXTRA_LANGUAGE_CODE) ?: "en"
        val gameId = intent.getStringExtra(EXTRA_GAME_ID)
        val gameCode = intent.getStringExtra(EXTRA_GAME_CODE)
        val playerTeam = intent.getStringExtra(EXTRA_PLAYER_TEAM)
        val isGuessMode = intent.getBooleanExtra(EXTRA_IS_GUESS_MODE, false)
        val pgnMoves = intent.getStringArrayListExtra(EXTRA_PGN_MOVES)
        val isPremium = intent.getBooleanExtra(EXTRA_IS_PREMIUM, false)
        val guessModeOption = intent.getStringExtra(EXTRA_GUESS_MODE_OPTION) ?: "both"

        setContent {
            MaterialTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ChessScreen(
                        uiLanguage = AppLanguage.fromCode(langCode),
                        gameId = gameId,
                        gameCode = gameCode,
                        playerTeamExtra = playerTeam,
                        isGuessMode = isGuessMode,
                        pgnMoves = pgnMoves,
                        isPremium = isPremium,
                        guessModeOption = guessModeOption,
                        onExit = { finish() }
                    )
                }
            }
        }
    }
}

enum class PieceColor { White, Black }
enum class PieceType { King, Queen, Rook, Bishop, Knight, Pawn }
data class Piece(val color: PieceColor, val type: PieceType)

data class RoundVoteHistoryItem(
    val round: Int,
    val team: String,
    val selectedMove: String,
    val votesByUid: Map<String, String>
)

data class GuessResult(
    val index: Int,
    val expectedSan: String,
    val actualSan: String,
    val isCorrect: Boolean
)

data class ColorOption(val key: String, val color: Color)

val whitePieceOptions = listOf(
    ColorOption("white", Color.White),
    ColorOption("light_gray", Color.LightGray),
    ColorOption("yellow", Color.Yellow),
    ColorOption("cyan", Color.Cyan),
    ColorOption("green", Color.Green)
)

val blackPieceOptions = listOf(
    ColorOption("black", Color.Black),
    ColorOption("dark_gray", Color.DarkGray),
    ColorOption("blue", Color.Blue),
    ColorOption("magenta", Color.Magenta),
    ColorOption("red", Color.Red)
)

val lightSquareOptions = listOf(
    ColorOption("classic_light", Color(0xFFEEEED2)),
    ColorOption("wood_light", Color(0xFFF0D9B5)),
    ColorOption("blue_light", Color(0xFFEBECD0)),
    ColorOption("gray_light", Color(0xFFE0E0E0)),
    ColorOption("green_light", Color(0xFFEBECD0))
)

val darkSquareOptions = listOf(
    ColorOption("classic_dark", Color(0xFF769656)),
    ColorOption("wood_dark", Color(0xFFB58863)),
    ColorOption("blue_dark", Color(0xFF779556)),
    ColorOption("gray_dark", Color(0xFF808080)),
    ColorOption("green_dark", Color(0xFF779556))
)

const val CHESS_PREFS = "chess_prefs"
const val KEY_PIECE_SIZE = "piece_size"
const val KEY_WHITE_PIECE = "white_piece"
const val KEY_BLACK_PIECE = "black_piece"
const val KEY_LIGHT_SQUARE = "light_square"
const val KEY_DARK_SQUARE = "dark_square"

const val DEFAULT_WHITE_PIECE_KEY = "white"
const val DEFAULT_BLACK_PIECE_KEY = "black"
const val DEFAULT_LIGHT_SQUARE_KEY = "classic_light"
const val DEFAULT_DARK_SQUARE_KEY = "classic_dark"

data class BoardUiSettings(
    val pieceSize: Float,
    val whitePieceKey: String,
    val blackPieceKey: String,
    val lightSquareKey: String,
    val darkSquareKey: String
)

fun loadBoardUiSettings(context: Context): BoardUiSettings {
    val prefs = context.getSharedPreferences(CHESS_PREFS, Context.MODE_PRIVATE)
    return BoardUiSettings(
        pieceSize = prefs.getFloat(KEY_PIECE_SIZE, 0.8f),
        whitePieceKey = prefs.getString(KEY_WHITE_PIECE, DEFAULT_WHITE_PIECE_KEY) ?: DEFAULT_WHITE_PIECE_KEY,
        blackPieceKey = prefs.getString(KEY_BLACK_PIECE, DEFAULT_BLACK_PIECE_KEY) ?: DEFAULT_BLACK_PIECE_KEY,
        lightSquareKey = prefs.getString(KEY_LIGHT_SQUARE, DEFAULT_LIGHT_SQUARE_KEY) ?: DEFAULT_LIGHT_SQUARE_KEY,
        darkSquareKey = prefs.getString(KEY_DARK_SQUARE, DEFAULT_DARK_SQUARE_KEY) ?: DEFAULT_DARK_SQUARE_KEY
    )
}

fun saveBoardUiSettings(context: Context, settings: BoardUiSettings) {
    val prefs = context.getSharedPreferences(CHESS_PREFS, Context.MODE_PRIVATE)
    prefs.edit().apply {
        putFloat(KEY_PIECE_SIZE, settings.pieceSize)
        putString(KEY_WHITE_PIECE, settings.whitePieceKey)
        putString(KEY_BLACK_PIECE, settings.blackPieceKey)
        putString(KEY_LIGHT_SQUARE, settings.lightSquareKey)
        putString(KEY_DARK_SQUARE, settings.darkSquareKey)
        apply()
    }
}

fun colorForKey(options: List<ColorOption>, key: String, defaultKey: String): Color {
    return options.find { it.key == key }?.color ?: options.find { it.key == defaultKey }?.color ?: Color.Transparent
}

fun keyForColor(options: List<ColorOption>, color: Color, defaultKey: String): String {
    return options.find { it.color == color }?.key ?: defaultKey
}

fun pieceColorFromTeam(team: String): PieceColor? = when (team) {
    "white" -> PieceColor.White
    "black" -> PieceColor.Black
    else -> null
}

fun boardSquare(r: Int, c: Int): String {
    val file = ('a' + c).toString()
    val rank = (8 - r).toString()
    return file + rank
}

fun encodeVoteMove(from: Pair<Int, Int>, to: Pair<Int, Int>): String {
    return boardSquare(from.first, from.second) + boardSquare(to.first, to.second)
}

internal fun pieceFromFenChar(char: Char): Piece? {
    val color = if (char.isUpperCase()) PieceColor.White else PieceColor.Black
    val type = when (char.lowercaseChar()) {
        'k' -> PieceType.King; 'q' -> PieceType.Queen; 'r' -> PieceType.Rook
        'b' -> PieceType.Bishop; 'n' -> PieceType.Knight; 'p' -> PieceType.Pawn
        else -> return null
    }
    return Piece(color, type)
}

internal fun boardFromFen(fen: String): Array<Array<Piece?>>? {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChessScreen(
    uiLanguage: AppLanguage,
    gameId: String?,
    gameCode: String?,
    playerTeamExtra: String?,
    isGuessMode: Boolean = false,
    pgnMoves: List<String>? = null,
    isPremium: Boolean = false,
    guessModeOption: String = "both",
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
    var showPremiumRequiredDialog by remember { mutableStateOf(false) }
    var isSubmittingVote by remember { mutableStateOf(false) }
    var isClosingRound by remember { mutableStateOf(false) }
    var isRefreshingGame by remember { mutableStateOf(false) }
    var onlineTurn by remember { mutableStateOf("white") }
    var onlineVoteRound by remember { mutableIntStateOf(0) }
    var onlineGameName by remember { mutableStateOf("") }
    var onlineRoundDurationSec by remember { mutableIntStateOf(30) }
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
    var currentGuessIndex by remember { mutableIntStateOf(0) }
    var guessHistoryIndex by remember { mutableIntStateOf(0) }
    var guessResults by remember { mutableStateOf(mapOf<Int, GuessResult>()) }
    var correctGuesses by remember { mutableIntStateOf(0) }
    var wrongGuesses by remember { mutableIntStateOf(0) }
    var showRetryDialog by remember { mutableStateOf(false) }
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
    var pieceSize by remember { mutableFloatStateOf(initialSettings.pieceSize) }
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
                // For Online games, we at least try to recover the last move for En Passant
                moveHistory = onlineLastMove?.let { moveStr ->
                    if (moveStr.length == 4) {
                        val from = squareToRowCol(moveStr.substring(0, 2))
                        val to = squareToRowCol(moveStr.substring(2, 4))
                        if (from != null && to != null) listOf(from to to) else emptyList()
                    } else emptyList()
                } ?: emptyList()
                gameStatus = ""
            }
        }
    }

    val isCreator = !currentUid.isNullOrBlank() && currentUid == gameCreatorUid
    val isBotGame = !botTeam.isNullOrBlank()
    val isCreatorControllingBot = isBotGame && isCreator && botTeam == onlineTurn
    val winningMemberUids = if (onlineWinnerTeam == "black") blackMemberUids else whiteMemberUids

    val sortedHistoryRounds = remember(roundVotesHistory) {
        roundVotesHistory.map { it.round }.sorted()
    }
    val historyData = remember(historyViewRound, roundVotesHistory) {
        val round = historyViewRound ?: return@remember null
        val boardAtRound = replayBoardAtRound(roundVotesHistory, round)
        val lastMove = roundVotesHistory.find { it.round == round - 1 }?.let { item ->
            if (item.selectedMove.length == 4) {
                val from = squareToRowCol(item.selectedMove.substring(0, 2))
                val to = squareToRowCol(item.selectedMove.substring(2, 4))
                if (from != null && to != null) from to to else null
            } else null
        }
        boardAtRound to lastMove
    }
    val displayBoard = if (isGuessMode && !pgnMoves.isNullOrEmpty()) {
        if (guessHistoryIndex < currentGuessIndex) {
            remember(guessHistoryIndex, pgnMoves) {
                replayBoardAtMove(pgnMoves, guessHistoryIndex)
            }
        } else {
            board
        }
    } else {
        historyData?.first ?: board
    }
    val displayLastMove = if (isGuessMode && !pgnMoves.isNullOrEmpty()) {
        if (guessHistoryIndex < currentGuessIndex) {
            remember(guessHistoryIndex, pgnMoves) {
                if (guessHistoryIndex > 0) {
                    val prevMoveSan = pgnMoves[guessHistoryIndex - 1]
                    val prevBoard = replayBoardAtMove(pgnMoves, guessHistoryIndex - 1)
                    val turn = if ((guessHistoryIndex - 1) % 2 == 0) PieceColor.White else PieceColor.Black
                    findMoveFromSan(prevBoard, prevMoveSan, turn, emptyList())
                } else null
            }
        } else {
            moveHistory.lastOrNull()
        }
    } else {
        historyData?.second ?: moveHistory.lastOrNull()
    }
    val isInHistoryMode = historyViewRound != null || (isGuessMode && guessHistoryIndex < currentGuessIndex)

    var halfMoveClock by remember { mutableIntStateOf(0) }
    var boardHistory by remember { mutableStateOf(listOf<String>()) }

    LaunchedEffect(board, currentTurn) {
        if (!isOnlineGame && !isGuessMode) {
            val state = boardToRepetitionState(board, currentTurn, moveHistory)
            boardHistory = boardHistory + state
        }
    }

    LaunchedEffect(transientMessage) {
        val message = transientMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            transientMessage = null
        }
    }

    LaunchedEffect(onlineStatus, onlineWinnerTeam, onlineDrawReason) {
        if (onlineStatus != "finished") return@LaunchedEffect
        val finishState = onlineWinnerTeam?.let { "winner:$it" } ?: "draw:${onlineDrawReason.orEmpty()}"
        if (shownFinishedState != finishState) {
            showGameFinishedDialog = true
            shownFinishedState = finishState
        }
    }

    DisposableEffect(isOnlineGame, gameId) {
        if (!isOnlineGame || gameId.isNullOrBlank()) return@DisposableEffect onDispose {}
        val registration = firestore.collection("games").document(gameId!!)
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

    DisposableEffect(isOnlineGame, gameId) {
        if (!isOnlineGame || gameId.isNullOrBlank()) return@DisposableEffect onDispose {}
        val registration = firestore.collection("games").document(gameId!!).collection("members")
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

    DisposableEffect(isOnlineGame, gameId, onlineVoteRound) {
        if (!isOnlineGame || gameId.isNullOrBlank() || onlineVoteRound <= 0) return@DisposableEffect onDispose {}
        val registration = firestore.collection("games").document(gameId!!)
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

    DisposableEffect(isOnlineGame, gameId) {
        if (!isOnlineGame || gameId.isNullOrBlank()) return@DisposableEffect onDispose {}
        val registration = firestore.collection("games").document(gameId!!)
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
        val data = hashMapOf("gameId" to gameId, "move" to move)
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
        firestore.collection("games").document(gameId!!).get()
            .addOnSuccessListener { gameSnapshot ->
                isRefreshingGame = false
                if (!gameSnapshot.exists()) {
                    transientMessage = UiText.joinGameNotFound(uiLanguage)
                    return@addOnSuccessListener
                }
                applyGameSnapshot(gameSnapshot)
                transientMessage = if (onlineVoteRound > 0) UiText.refreshUpdated(uiLanguage) else UiText.refreshWaitingStart(uiLanguage)
            }
            .addOnFailureListener {
                isRefreshingGame = false
                transientMessage = UiText.onlineSyncError(uiLanguage)
            }
    }

    LaunchedEffect(isOnlineGame, onlineStatus, onlineVoteRound, secondsRemaining, isClosingRound) {
        if (!isOnlineGame || onlineStatus != "active") return@LaunchedEffect
        if (onlineVoteRound <= 0) return@LaunchedEffect
        if (secondsRemaining != 0L || isClosingRound) return@LaunchedEffect
        closeVoteRound(silent = true)
    }

    LaunchedEffect(onlineVoteRound) { hasVotedAsBotThisRound = false }

    Scaffold(snackbarHost = { SnackbarHost(hostState = snackbarHostState) }) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            if (isGuessMode && !pgnMoves.isNullOrEmpty()) {
                Text(text = UiText.guessModeTitle(uiLanguage), style = MaterialTheme.typography.labelSmall, modifier = Modifier.fillMaxWidth())
                Text(text = UiText.guessModeScore(uiLanguage, correctGuesses, wrongGuesses), style = MaterialTheme.typography.labelSmall, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                Text(text = UiText.guessModeProgress(uiLanguage, guessHistoryIndex + 1, pgnMoves.size), style = MaterialTheme.typography.labelSmall, modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp))
                
                val result = guessResults[guessHistoryIndex]
                if (result != null) {
                    Text(
                        text = if (result.isCorrect) UiText.guessCorrect(uiLanguage, result.expectedSan) 
                               else UiText.guessWrong(uiLanguage, result.actualSan) + " (" + UiText.guessModeFailedInfo(uiLanguage, result.expectedSan) + ")",
                        color = if (result.isCorrect) Color(0xFF4CAF50) else Color(0xFFF44336),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                    )
                } else if (guessHistoryIndex > 0) {
                    val playedMoveSan = pgnMoves[guessHistoryIndex - 1]
                    Text(
                        text = UiText.guessModePlayed(uiLanguage, playedMoveSan),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                    )
                }
            }

            if (isOnlineGame) {
                Text(text = UiText.onlineGame(uiLanguage), style = MaterialTheme.typography.labelSmall, modifier = Modifier.fillMaxWidth())
                if (!gameCode.isNullOrBlank()) {
                    Text(text = UiText.gameCode(uiLanguage, gameCode), style = MaterialTheme.typography.labelSmall, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                }
                Text(text = UiText.gameName(uiLanguage, onlineGameName.ifBlank { UiText.gameNameNoName(uiLanguage) }), style = MaterialTheme.typography.labelSmall, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                Text(text = UiText.yourTeam(uiLanguage, UiText.teamName(uiLanguage, playerTeam)), style = MaterialTheme.typography.labelSmall, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                if (isBotGame && !botTeam.isNullOrBlank()) {
                    Text(text = UiText.botGameLabel(uiLanguage, UiText.teamName(uiLanguage, botTeam!!)), style = MaterialTheme.typography.labelSmall, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                }
                Text(text = UiText.onlineRound(uiLanguage, onlineVoteRound), style = MaterialTheme.typography.labelSmall, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                Text(text = UiText.roundDuration(uiLanguage, onlineRoundDurationSec), style = MaterialTheme.typography.labelSmall, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                secondsRemaining?.let { remaining ->
                    Text(text = UiText.timeRemaining(uiLanguage, remaining), style = MaterialTheme.typography.labelSmall, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                }
                if (!onlineLastMove.isNullOrBlank()) {
                    Text(text = UiText.lastMove(uiLanguage, onlineLastMove!!), style = MaterialTheme.typography.labelSmall, modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp))
                } else {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGuessMode && !pgnMoves.isNullOrEmpty()) {
                            val baseProgress = UiText.guessModeProgress(uiLanguage, currentGuessIndex, pgnMoves.size)
                            if (currentGuessIndex < pgnMoves.size) {
                                val expectedSan = pgnMoves[currentGuessIndex]
                                val moveParts = findMoveFromSan(displayBoard, expectedSan, currentTurn, moveHistory)
                                if (moveParts != null) {
                                    val (from, _) = moveParts
                                    val piece = displayBoard[from.first][from.second]
                                    if (piece != null) {
                                        val fromSquare = "${('a' + from.second)}${8 - from.first}"
                                        val hint = UiText.guessHint(uiLanguage, piece.type, fromSquare)
                                        "$baseProgress\n$hint"
                                    } else baseProgress
                                } else baseProgress
                            } else baseProgress
                        } else if (isGuessMode && !pgnMoves.isNullOrEmpty()) {
                            val baseProgress = UiText.guessModeProgress(uiLanguage, guessHistoryIndex, pgnMoves.size)
                            if (guessHistoryIndex > 0) {
                                val lastMoveStr = pgnMoves[guessHistoryIndex - 1]
                                "$baseProgress\n${UiText.lastMove(uiLanguage, lastMoveStr)}"
                            } else baseProgress
                        } else if (isOnlineGame) {
                            when {
                                onlineStatus == "finished" && !onlineWinnerTeam.isNullOrBlank() -> UiText.gameFinishedWinner(uiLanguage, UiText.teamName(uiLanguage, onlineWinnerTeam!!))
                                onlineStatus == "finished" -> UiText.gameFinishedDraw(uiLanguage, onlineDrawReason)
                                onlineStatus != "active" -> UiText.joinGameClosed(uiLanguage)
                                onlineVoteRound == 0 -> UiText.gameNotStarted(uiLanguage)
                                isCreatorControllingBot -> UiText.botTurnCreatorLabel(uiLanguage)
                                onlineTurn == "black" -> UiText.turnBlack(uiLanguage)
                                else -> UiText.turnWhite(uiLanguage)
                            }
                        } else {
                            gameStatus.ifBlank { if (currentTurn == PieceColor.White) UiText.turnWhite(uiLanguage) else UiText.turnBlack(uiLanguage) }
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row {
                    IconButton(onClick = { showSettingsDialog = true }) { Icon(imageVector = Icons.Filled.Settings, contentDescription = UiText.settings(uiLanguage)) }
                    if (isOnlineGame) {
                        IconButton(onClick = { showMembersDialog = true }) { Icon(imageVector = Icons.Filled.People, contentDescription = UiText.members(uiLanguage)) }
                        if (playerTeam == "white" || playerTeam == "black") {
                            IconButton(onClick = {
                                if (!gameId.isNullOrBlank() && !currentUid.isNullOrBlank()) {
                                    val intent = Intent(context, ChatActivity::class.java).apply {
                                        putExtra(ChatActivity.EXTRA_GAME_ID, gameId)
                                        putExtra(ChatActivity.EXTRA_TEAM, playerTeam)
                                        putExtra(ChatActivity.EXTRA_CURRENT_USER_NAME, memberNamesByUid[currentUid] ?: currentUid.take(8))
                                        putExtra(ChatActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                                    }
                                    context.startActivity(intent)
                                }
                            }) { Icon(imageVector = Icons.Filled.Chat, contentDescription = UiText.teamChat(uiLanguage)) }
                        }
                        if (isInHistoryMode) {
                            IconButton(onClick = { showHistoryRoundVotesDialog = true }) { Icon(imageVector = Icons.Filled.HowToVote, contentDescription = UiText.roundVotesHistory(uiLanguage)) }
                        } else if (onlineStatus == "finished") {
                            IconButton(onClick = { showRoundVotesHistoryDialog = true }) { Icon(imageVector = Icons.Filled.HowToVote, contentDescription = UiText.roundVotesHistory(uiLanguage)) }
                        } else if (playerTeam == "white" || playerTeam == "black") {
                            IconButton(onClick = { if (hasVotedThisRound) showTeamVotesDialog = true else transientMessage = UiText.voteViewAfterVote(uiLanguage) }) {
                                Icon(imageVector = Icons.Filled.HowToVote, contentDescription = UiText.teamVotes(uiLanguage))
                            }
                        }
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                ChessBoard(
                    board = displayBoard,
                    selectedSquare = if (isInHistoryMode) null else selectedSquare,
                    validMoves = if (isInHistoryMode) emptySet() else validMoves,
                    lastMove = displayLastMove,
                    pieceSize = pieceSize,
                    whitePieceColor = whitePieceColor,
                    blackPieceColor = blackPieceColor,
                    lightSquareColor = lightSquareColor,
                    darkSquareColor = darkSquareColor,
                    onSquareClick = { row, col ->
                        if (isGuessMode && !pgnMoves.isNullOrEmpty() && guessHistoryIndex < currentGuessIndex) return@ChessBoard
                        if (isOnlineGame) {
                            if (isInHistoryMode) return@ChessBoard
                            if (onlineStatus != "active") { transientMessage = UiText.joinGameClosed(uiLanguage); selectedSquare = null; validMoves = emptySet(); return@ChessBoard }
                            if (onlineVoteRound == 0) { transientMessage = UiText.gameNotStarted(uiLanguage); selectedSquare = null; validMoves = emptySet(); return@ChessBoard }
                            if (hasVotedThisRound || (isCreatorControllingBot && hasVotedAsBotThisRound)) { transientMessage = UiText.voteAlreadySubmitted(uiLanguage); selectedSquare = null; validMoves = emptySet(); return@ChessBoard }

                            val selected = selectedSquare
                            val tappedPiece = board[row][col]
                            val effectiveTeam = if (isCreatorControllingBot) onlineTurn else playerTeam
                            val selectableColor = pieceColorFromTeam(effectiveTeam)

                            if (selected == null) {
                                if (!isCreatorControllingBot && playerTeam == "spectator") { transientMessage = UiText.voteSpectatorBlocked(uiLanguage); return@ChessBoard }
                                if (!isCreatorControllingBot && playerTeam != onlineTurn) { transientMessage = UiText.voteWaitTurn(uiLanguage); return@ChessBoard }
                                if (selectableColor != null && tappedPiece != null && tappedPiece.color == selectableColor) {
                                    selectedSquare = row to col
                                    validMoves = legalMovesForPiece(board, row, col, moveHistory).toSet()
                                }
                                return@ChessBoard
                            }

                            if ((row to col) in validMoves) {
                                submitVote(encodeVoteMove(selected, row to col))
                                selectedSquare = null
                                validMoves = emptySet()
                            } else if (selectableColor != null && tappedPiece != null && tappedPiece.color == selectableColor) {
                                selectedSquare = row to col
                                validMoves = legalMovesForPiece(board, row, col, moveHistory).toSet()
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
                                validMoves = legalMovesForPiece(board, row, col, moveHistory).toSet()
                            }
                            return@ChessBoard
                        }

                        if ((row to col) in validMoves) {
                            val targetSquare = row to col
                            val movingPiece = board[selected.first][selected.second]
                            val isCapture = board[targetSquare.first][targetSquare.second] != null || (movingPiece?.type == PieceType.Pawn && selected.second != targetSquare.second)

                            if (isGuessMode && !pgnMoves.isNullOrEmpty() && currentGuessIndex < pgnMoves.size) {
                                if (!isPremium && currentGuessIndex >= 10) {
                                    showPremiumRequiredDialog = true
                                    selectedSquare = null
                                    validMoves = emptySet()
                                    return@ChessBoard
                                }
                                val isWhiteTurn = currentGuessIndex % 2 == 0
                                val shouldGuess = when (guessModeOption) {
                                    "white" -> isWhiteTurn
                                    "black" -> !isWhiteTurn
                                    else -> true
                                }
                                if (shouldGuess) {
                                    val expectedMoveSan = pgnMoves[currentGuessIndex]
                                    val actualMoveSan = findSanFromMove(board, selected, targetSquare) ?: ""
                                    if (isMoveMatch(expectedMoveSan, selected, targetSquare, board)) {
                                        correctGuesses++
                                        guessResults = guessResults + (currentGuessIndex to GuessResult(currentGuessIndex, expectedMoveSan, actualMoveSan, true))
                                        hasAlreadyFailedCurrentMove = false
                                    } else {
                                        if (!hasAlreadyFailedCurrentMove) {
                                            wrongGuesses++
                                            hasAlreadyFailedCurrentMove = true
                                            guessResults = guessResults + (currentGuessIndex to GuessResult(currentGuessIndex, expectedMoveSan, actualMoveSan, false))
                                        }
                                        showRetryDialog = true
                                        selectedSquare = null
                                        validMoves = emptySet()
                                        return@ChessBoard
                                    }
                                }
                            }

                            board = movePiece(board, selected, targetSquare)
                            moveHistory = moveHistory + listOf(selected to targetSquare)
                            
                            if (movingPiece?.type == PieceType.Pawn || isCapture) {
                                halfMoveClock = 0
                            } else {
                                halfMoveClock++
                            }

                            selectedSquare = null
                            validMoves = emptySet()
                            currentTurn = if (currentTurn == PieceColor.White) PieceColor.Black else PieceColor.White

                            if (isGuessMode) {
                                if (currentGuessIndex < (pgnMoves?.size ?: 0)) {
                                    currentGuessIndex++
                                    guessHistoryIndex = currentGuessIndex
                                    var tempTurn = currentTurn
                                    while (!pgnMoves.isNullOrEmpty() && currentGuessIndex < pgnMoves.size) {
                                        val isNextWhiteTurn = currentGuessIndex % 2 == 0
                                        val shouldGuessNext = when (guessModeOption) {
                                            "white" -> isNextWhiteTurn
                                            "black" -> !isNextWhiteTurn
                                            "both" -> true
                                            else -> false
                                        }
                                        if (!shouldGuessNext) {
                                            val moveSan = pgnMoves[currentGuessIndex]
                                            val move = findMoveFromSan(board, moveSan, tempTurn, moveHistory)
                                            if (move != null) {
                                                board = movePiece(board, move.first, move.second)
                                                moveHistory = moveHistory + listOf(move.first to move.second)
                                                currentGuessIndex++
                                                guessHistoryIndex = currentGuessIndex
                                                tempTurn = if (tempTurn == PieceColor.White) PieceColor.Black else PieceColor.White
                                                currentTurn = tempTurn
                                            } else break
                                        } else break
                                    }
                                } else {
                                    guessHistoryIndex = currentGuessIndex
                                }
                            }
                            gameStatus = when {
                                isCheckmate(board, currentTurn, moveHistory) -> UiText.checkmateWinner(uiLanguage, whiteWins = currentTurn != PieceColor.White)
                                isStalemate(board, currentTurn, moveHistory) -> UiText.gameFinishedDraw(uiLanguage, "stalemate")
                                halfMoveClock >= 100 -> UiText.gameFinishedDraw(uiLanguage, "fifty_move")
                                boardHistory.count { it == boardToRepetitionState(board, currentTurn, moveHistory) } >= 3 -> UiText.gameFinishedDraw(uiLanguage, "threefold_repetition")
                                isInsufficientMaterial(board) -> UiText.gameFinishedDraw(uiLanguage, "insufficient_material")
                                isInCheck(board, currentTurn) -> UiText.check(uiLanguage)
                                else -> ""
                            }
                        } else if (tappedPiece != null && tappedPiece.color == currentTurn) {
                            selectedSquare = row to col
                            validMoves = legalMovesForPiece(board, row, col, moveHistory).toSet()
                        } else {
                            selectedSquare = null
                            validMoves = emptySet()
                        }
                    }
                )

                if (isOnlineGame && sortedHistoryRounds.isNotEmpty()) {
                    val minRound = sortedHistoryRounds.first()
                    val maxRound = sortedHistoryRounds.last()
                    Row(modifier = Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { historyViewRound = (historyViewRound ?: (maxRound + 1)).minus(1).coerceAtLeast(minRound) }, enabled = (historyViewRound ?: (maxRound + 1)) > minRound) {
                            Icon(Icons.Filled.ChevronLeft, contentDescription = "Prev")
                        }
                        Text(text = if (historyViewRound == null) UiText.historyLive(uiLanguage) else UiText.historyRound(uiLanguage, historyViewRound!!), style = MaterialTheme.typography.labelMedium)
                        IconButton(onClick = { val next = (historyViewRound ?: return@IconButton) + 1; historyViewRound = if (next > maxRound) null else next }, enabled = historyViewRound != null) {
                            Icon(Icons.Filled.ChevronRight, contentDescription = "Next")
                        }
                        if (isInHistoryMode) { TextButton(onClick = { historyViewRound = null }) { Text(UiText.historyClose(uiLanguage)) } }
                    }
                }

                if (isGuessMode && !pgnMoves.isNullOrEmpty() && currentGuessIndex > 0) {
                    val isFreePlay = currentGuessIndex == pgnMoves.size && moveHistory.size > currentGuessIndex
                    Row(modifier = Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (isFreePlay) {
                            Text(text = UiText.freePlay(uiLanguage), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(8.dp))
                            TextButton(onClick = {
                                val size = pgnMoves.size
                                board = replayBoardAtMove(pgnMoves, size)
                                moveHistory = moveHistory.take(size)
                                currentTurn = if (size % 2 == 0) PieceColor.White else PieceColor.Black
                                gameStatus = when {
                                    isCheckmate(board, currentTurn, moveHistory) -> UiText.checkmateWinner(uiLanguage, whiteWins = currentTurn != PieceColor.White)
                                    isStalemate(board, currentTurn, moveHistory) -> UiText.gameFinishedDraw(uiLanguage, "stalemate")
                                    isInsufficientMaterial(board) -> UiText.gameFinishedDraw(uiLanguage, "insufficient_material")
                                    isInCheck(board, currentTurn) -> UiText.check(uiLanguage)
                                    else -> ""
                                }
                                guessHistoryIndex = currentGuessIndex
                            }) {
                                Text(UiText.close(uiLanguage))
                            }
                        } else {
                            IconButton(onClick = { guessHistoryIndex = (guessHistoryIndex - 1).coerceAtLeast(0) }, enabled = guessHistoryIndex > 0) {
                                Icon(Icons.Filled.ChevronLeft, contentDescription = "Prev")
                            }
                            Text(text = if (guessHistoryIndex == currentGuessIndex) UiText.historyLive(uiLanguage) else UiText.guessModeProgress(uiLanguage, guessHistoryIndex + 1, pgnMoves.size), style = MaterialTheme.typography.labelMedium)
                            IconButton(onClick = {
                                val next = guessHistoryIndex + 1
                                if (next > currentGuessIndex) {
                                    guessHistoryIndex = currentGuessIndex
                                } else {
                                    guessHistoryIndex = next
                                }
                            }, enabled = guessHistoryIndex < currentGuessIndex) {
                                Icon(Icons.Filled.ChevronRight, contentDescription = "Next")
                            }
                            if (guessHistoryIndex < currentGuessIndex) {
                                TextButton(onClick = { guessHistoryIndex = currentGuessIndex }) {
                                    Text(UiText.historyClose(uiLanguage))
                                }
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                if (isOnlineGame) {
                    if (isCreator && onlineStatus == "active") {
                        Button(onClick = { closeVoteRound() }, enabled = !isClosingRound, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)) {
                            if (isClosingRound) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White) else Text(UiText.closeRound(uiLanguage))
                        }
                    }
                }
                TextButton(onClick = onExit) { Text(UiText.exitGame(uiLanguage)) }
            }
        }
    }

    if (showSettingsDialog) {
        SettingsDialog(
            currentSize = pieceSize, onSizeChange = { pieceSize = it },
            currentWhiteColor = whitePieceColor, onWhiteColorChange = { whitePieceColor = it },
            currentBlackColor = blackPieceColor, onBlackColorChange = { blackPieceColor = it },
            currentLightSquareColor = lightSquareColor, onLightSquareChange = { lightSquareColor = it },
            currentDarkSquareColor = darkSquareColor, onDarkSquareChange = { darkSquareColor = it },
            uiLanguage = uiLanguage,
            isPremium = isPremium,
            onPremiumRequired = { showPremiumRequiredDialog = true },
            onDismiss = { persistBoardSettings(pieceSize, whitePieceColor, blackPieceColor, lightSquareColor, darkSquareColor); showSettingsDialog = false }
        )
    }

    if (showPremiumRequiredDialog) {
        AlertDialog(
            onDismissRequest = { showPremiumRequiredDialog = false },
            title = { Text(UiText.premiumTitle(uiLanguage)) },
            text = { Text(UiText.premiumFeatures(uiLanguage)) },
            confirmButton = {
                Button(onClick = { showPremiumRequiredDialog = false }) {
                    Text(UiText.premiumBuyButton(uiLanguage))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPremiumRequiredDialog = false }) {
                    Text(UiText.historyClose(uiLanguage))
                }
            }
        )
    }

    if (showRetryDialog && isGuessMode && !pgnMoves.isNullOrEmpty()) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(UiText.guessModeRetryTitle(uiLanguage)) },
            text = { Text(UiText.guessModeRetryMessage(uiLanguage)) },
            confirmButton = { TextButton(onClick = { showRetryDialog = false }) { Text(UiText.guessModeRetryYes(uiLanguage)) } },
            dismissButton = {
                TextButton(onClick = {
                    if (!isPremium && currentGuessIndex >= 10) {
                        showRetryDialog = false
                        showPremiumRequiredDialog = true
                        return@TextButton
                    }
                    showRetryDialog = false
                    val moveSan = pgnMoves[currentGuessIndex]
                    val actualMove = findMoveFromSan(board, moveSan, currentTurn, moveHistory)
                    if (actualMove != null) {
                        board = movePiece(board, actualMove.first, actualMove.second)
                        moveHistory = moveHistory + listOf(actualMove.first to actualMove.second)
                        currentGuessIndex++
                        guessHistoryIndex = currentGuessIndex
                        hasAlreadyFailedCurrentMove = false
                        currentTurn = if (currentTurn == PieceColor.White) PieceColor.Black else PieceColor.White
                        var tempTurn = currentTurn
                        while (currentGuessIndex < pgnMoves.size) {
                            val isNextWhite = currentGuessIndex % 2 == 0
                            val shouldGuessNext = when (guessModeOption) { "white" -> isNextWhite; "black" -> !isNextWhite; else -> false }
                            if (!shouldGuessNext) {
                                val oppMoveSan = pgnMoves[currentGuessIndex]
                                val oppMove = findMoveFromSan(board, oppMoveSan, tempTurn, moveHistory)
                                if (oppMove != null) {
                                    board = movePiece(board, oppMove.first, oppMove.second)
                                    moveHistory = moveHistory + listOf(oppMove.first to oppMove.second)
                                    currentGuessIndex++
                                    guessHistoryIndex = currentGuessIndex
                                    tempTurn = if (tempTurn == PieceColor.White) PieceColor.Black else PieceColor.White
                                    currentTurn = tempTurn
                                } else break
                            } else break
                        }
                        gameStatus = ""
                    }
                }) { Text(UiText.guessModeRetryNo(uiLanguage)) }
            }
        )
    }

    if (showMembersDialog) {
        AlertDialog(
            onDismissRequest = { showMembersDialog = false },
            title = { Text(UiText.members(uiLanguage)) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(text = UiText.teamWhite(uiLanguage), fontWeight = FontWeight.Bold)
                    if (whiteMemberUids.isEmpty()) Text(UiText.noMembers(uiLanguage)) else {
                        whiteMemberUids.forEach { uid ->
                            Text(text = (if (uid == currentUid) "● " else "○ ") + displayMemberName(uid, memberNamesByUid), color = if (uid == currentUid) MaterialTheme.colorScheme.primary else Color.Unspecified)
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Text(text = UiText.teamBlack(uiLanguage), fontWeight = FontWeight.Bold)
                    if (blackMemberUids.isEmpty()) Text(UiText.noMembers(uiLanguage)) else {
                        blackMemberUids.forEach { uid ->
                            Text(text = (if (uid == currentUid) "● " else "○ ") + displayMemberName(uid, memberNamesByUid), color = if (uid == currentUid) MaterialTheme.colorScheme.primary else Color.Unspecified)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showMembersDialog = false }) { Text(UiText.close(uiLanguage)) } }
        )
    }

    if (showTeamVotesDialog) {
        val myTeamUids = if (playerTeam == "white") whiteMemberUids else blackMemberUids
        val teamVotes = teamVotesByUid.filterKeys { it in myTeamUids }
        AlertDialog(
            onDismissRequest = { showTeamVotesDialog = false },
            title = { Text(UiText.teamVotes(uiLanguage)) },
            text = { if (teamVotes.isEmpty()) Text(UiText.noVotes(uiLanguage)) else {
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(teamVotes.toList()) { (uid, move) -> Text(text = "${displayMemberName(uid, memberNamesByUid)}: $move", modifier = Modifier.padding(vertical = 4.dp)) }
                }
            }},
            confirmButton = { TextButton(onClick = { showTeamVotesDialog = false }) { Text(UiText.close(uiLanguage)) } }
        )
    }

    if (showRoundVotesHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showRoundVotesHistoryDialog = false },
            title = { Text(UiText.roundVotesHistory(uiLanguage)) },
            text = { if (roundVotesHistory.isEmpty()) Text(UiText.noVotesHistory(uiLanguage)) else {
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(roundVotesHistory.sortedByDescending { it.round }) { item ->
                        Column(modifier = Modifier.padding(vertical = 8.dp)) {
                            Text(text = UiText.historyRoundMove(uiLanguage, item.round, item.selectedMove), fontWeight = FontWeight.Bold)
                            Text(text = UiText.historyRoundTeam(uiLanguage, UiText.teamName(uiLanguage, item.team)), style = MaterialTheme.typography.bodySmall)
                            Text(text = UiText.historyRoundTotalVotes(uiLanguage, item.votesByUid.size), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }},
            confirmButton = { TextButton(onClick = { showRoundVotesHistoryDialog = false }) { Text(UiText.close(uiLanguage)) } }
        )
    }

    if (showHistoryRoundVotesDialog) {
        val round = historyViewRound ?: 0
        val historyItem = roundVotesHistory.find { it.round == round }
        AlertDialog(
            onDismissRequest = { showHistoryRoundVotesDialog = false },
            title = { Text(UiText.historyRound(uiLanguage, round)) },
            text = { if (historyItem == null) Text(UiText.noVotes(uiLanguage)) else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(text = UiText.historyRoundMove(uiLanguage, round, historyItem.selectedMove), fontWeight = FontWeight.Bold)
                    Text(text = UiText.historyRoundTeam(uiLanguage, UiText.teamName(uiLanguage, historyItem.team)), style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    LazyColumn(modifier = Modifier.fillMaxWidth()) {
                        items(historyItem.votesByUid.toList()) { (uid, move) ->
                            Text(text = "${displayMemberName(uid, memberNamesByUid)}: $move", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }},
            confirmButton = { TextButton(onClick = { showHistoryRoundVotesDialog = false }) { Text(UiText.close(uiLanguage)) } }
        )
    }

    if (showPremiumRequiredDialog) {
        AlertDialog(
            onDismissRequest = { showPremiumRequiredDialog = false },
            title = { Text(UiText.premiumTitle(uiLanguage)) },
            text = { Text(UiText.premiumMessage(uiLanguage)) },
            confirmButton = {
                TextButton(onClick = { showPremiumRequiredDialog = false }) {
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
                    val message = if (!onlineWinnerTeam.isNullOrBlank()) {
                        val winMsg = UiText.gameFinishedWinner(uiLanguage, UiText.teamName(uiLanguage, onlineWinnerTeam!!))
                        if (onlineWinnerTeam == playerTeam) "$winMsg\n\n${UiText.gameFinishedYouWin(uiLanguage)}" else "$winMsg\n\n${UiText.gameFinishedYouLose(uiLanguage)}"
                    } else UiText.gameFinishedDraw(uiLanguage, onlineDrawReason)
                    Text(message)
                    if (!onlineWinnerTeam.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(text = UiText.gameFinishedWinningTeam(uiLanguage), fontWeight = FontWeight.Bold)
                        if (winningMemberUids.isEmpty()) Text(UiText.noMembers(uiLanguage)) else {
                            winningMemberUids.forEach { uid -> Text(text = "🏆 " + displayMemberName(uid, memberNamesByUid)) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showGameFinishedDialog = false; showRoundVotesHistoryDialog = true }) { Text(UiText.roundVotesHistory(uiLanguage)) } },
            dismissButton = { TextButton(onClick = { showGameFinishedDialog = false }) { Text(UiText.close(uiLanguage)) } }
        )
    }
}

@Composable
private fun ChessBoard(
    board: Array<Array<Piece?>>,
    selectedSquare: Pair<Int, Int>?,
    validMoves: Set<Pair<Int, Int>>,
    lastMove: Pair<Pair<Int, Int>, Pair<Int, Int>>? = null,
    pieceSize: Float,
    whitePieceColor: Color,
    blackPieceColor: Color,
    lightSquareColor: Color,
    darkSquareColor: Color,
    onSquareClick: (Int, Int) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.aspectRatio(1f).fillMaxWidth()) {
        val squareSize = maxWidth / 8
        Canvas(modifier = Modifier.fillMaxSize()) {
            for (r in 0 until 8) {
                for (c in 0 until 8) {
                    drawRect(
                        color = if ((r + c) % 2 == 0) lightSquareColor else darkSquareColor,
                        topLeft = Offset(c * squareSize.toPx(), r * squareSize.toPx()),
                        size = Size(squareSize.toPx(), squareSize.toPx())
                    )
                    if (lastMove?.first == (r to c) || lastMove?.second == (r to c)) {
                        drawRect(
                            color = Color.Blue.copy(alpha = 0.2f),
                            topLeft = Offset(c * squareSize.toPx(), r * squareSize.toPx()),
                            size = Size(squareSize.toPx(), squareSize.toPx())
                        )
                    }
                    if (selectedSquare == (r to c)) {
                        drawRect(color = Color.Yellow.copy(alpha = 0.4f), topLeft = Offset(c * squareSize.toPx(), r * squareSize.toPx()), size = Size(squareSize.toPx(), squareSize.toPx()))
                    }
                    if ((r to c) in validMoves) {
                        drawCircle(color = Color.Black.copy(alpha = 0.2f), radius = squareSize.toPx() / 6, center = Offset((c + 0.5f) * squareSize.toPx(), (r + 0.5f) * squareSize.toPx()))
                    }
                }
            }
        }
        Column {
            for (r in 0 until 8) {
                Row {
                    for (c in 0 until 8) {
                        Box(modifier = Modifier.size(squareSize).clickable { onSquareClick(r, c) }, contentAlignment = Alignment.Center) {
                            val piece = board[r][c]
                            if (piece != null) {
                                Text(text = pieceSymbol(piece), color = if (piece.color == PieceColor.White) whitePieceColor else blackPieceColor, fontSize = (squareSize.value * pieceSize).sp)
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
    currentSize: Float, onSizeChange: (Float) -> Unit,
    currentWhiteColor: Color, onWhiteColorChange: (Color) -> Unit,
    currentBlackColor: Color, onBlackColorChange: (Color) -> Unit,
    currentLightSquareColor: Color, onLightSquareChange: (Color) -> Unit,
    currentDarkSquareColor: Color, onDarkSquareChange: (Color) -> Unit,
    uiLanguage: AppLanguage,
    isPremium: Boolean,
    onPremiumRequired: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.settings(uiLanguage)) },
        text = {
            Column {
                Text(UiText.pieceSize(uiLanguage, (currentSize * 100).toInt()))
                Slider(value = currentSize, onValueChange = onSizeChange, valueRange = 0.5f..1.0f)
                Spacer(modifier = Modifier.height(8.dp))
                ColorSelector(UiText.whitePieceColor(uiLanguage), whitePieceOptions, currentWhiteColor) {
                    if (isPremium || it == whitePieceOptions[0].color) onWhiteColorChange(it) else onPremiumRequired()
                }
                Spacer(modifier = Modifier.height(8.dp))
                ColorSelector(UiText.blackPieceColor(uiLanguage), blackPieceOptions, currentBlackColor) {
                    if (isPremium || it == blackPieceOptions[0].color) onBlackColorChange(it) else onPremiumRequired()
                }
                Spacer(modifier = Modifier.height(8.dp))
                ColorSelector(UiText.lightSquareColor(uiLanguage), lightSquareOptions, currentLightSquareColor) {
                    if (isPremium || it == lightSquareOptions[0].color) onLightSquareChange(it) else onPremiumRequired()
                }
                Spacer(modifier = Modifier.height(8.dp))
                ColorSelector(UiText.darkSquareColor(uiLanguage), darkSquareOptions, currentDarkSquareColor) {
                    if (isPremium || it == darkSquareOptions[0].color) onDarkSquareChange(it) else onPremiumRequired()
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(UiText.close(uiLanguage)) } }
    )
}

@Composable
private fun ColorSelector(label: String, options: List<ColorOption>, selectedColor: Color, onColorSelect: (Color) -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                Box(modifier = Modifier.size(32.dp).background(option.color, CircleShape).clickable { onColorSelect(option.color) }
                    .then(if (option.color == selectedColor) Modifier.padding(2.dp).background(Color.Black.copy(alpha = 0.2f), CircleShape) else Modifier))
            }
        }
    }
}

private fun pieceSymbol(piece: Piece): String = when (piece.type) {
    PieceType.King -> "♚"; PieceType.Queen -> "♛"; PieceType.Rook -> "♜"; PieceType.Bishop -> "♝"; PieceType.Knight -> "♞"; PieceType.Pawn -> "♟"
}

internal fun squareToRowCol(square: String): Pair<Int, Int>? {
    if (square.length != 2) return null
    val file = square[0] - 'a'; val rank = 8 - (square[1].digitToInt())
    return if (file in 0..7 && rank in 0..7) rank to file else null
}

internal fun isMoveMatch(san: String, from: Pair<Int, Int>, to: Pair<Int, Int>, board: Array<Array<Piece?>>): Boolean {
    val piece = board[from.first][from.second] ?: return false
    val cleanSan = san.replace("+", "").replace("#", "").replace("!", "").replace("?", "")
    if (cleanSan == "O-O") return piece.type == PieceType.King && (if (piece.color == PieceColor.White) from == (7 to 4) && to == (7 to 6) else from == (0 to 4) && to == (0 to 6))
    if (cleanSan == "O-O-O") return piece.type == PieceType.King && (if (piece.color == PieceColor.White) from == (7 to 4) && to == (7 to 2) else from == (0 to 4) && to == (0 to 2))
    
    val destStr = cleanSan.filter { it.isLowerCase() || it.isDigit() }.takeLast(2)
    val target = squareToRowCol(destStr) ?: return false
    if (target != to) return false
    
    if (cleanSan[0].isLowerCase()) return piece.type == PieceType.Pawn
    val type = when (cleanSan[0]) { 'N' -> PieceType.Knight; 'B' -> PieceType.Bishop; 'R' -> PieceType.Rook; 'Q' -> PieceType.Queen; 'K' -> PieceType.King; else -> PieceType.Pawn }
    return piece.type == type
}

internal fun findMoveFromSan(board: Array<Array<Piece?>>, san: String, color: PieceColor, moveHistory: List<Pair<Pair<Int, Int>, Pair<Int, Int>>> = emptyList()): Pair<Pair<Int, Int>, Pair<Int, Int>>? {
    val cleanSan = san.replace("+", "").replace("#", "").replace("!", "").replace("?", "")
    if (cleanSan == "O-O") return if (color == PieceColor.White) (7 to 4) to (7 to 6) else (0 to 4) to (0 to 6)
    if (cleanSan == "O-O-O") return if (color == PieceColor.White) (7 to 4) to (7 to 2) else (0 to 4) to (0 to 2)
    if (cleanSan[0].isLowerCase()) {
        val destStr = cleanSan.filter { it.isLowerCase() || it.isDigit() }.takeLast(2)
        val target = squareToRowCol(destStr) ?: return null
        for (r in 0..7) for (c in 0..7) {
            val p = board[r][c]
            if (p?.type == PieceType.Pawn && p.color == color && target in legalMovesForPiece(board, r, c, moveHistory)) {
                if (cleanSan.contains("x")) { if (cleanSan[0] == ('a' + c)) return (r to c) to target }
                else if (target.second == c) return (r to c) to target
            }
        }
        return null
    }
    val pieceType = when (cleanSan[0]) { 'N' -> PieceType.Knight; 'B' -> PieceType.Bishop; 'R' -> PieceType.Rook; 'Q' -> PieceType.Queen; 'K' -> PieceType.King; else -> return null }
    val destStr = cleanSan.filter { it.isLowerCase() || it.isDigit() }.takeLast(2)
    val target = squareToRowCol(destStr) ?: return null
    val candidates = mutableListOf<Pair<Int, Int>>()
    for (r in 0..7) for (c in 0..7) {
        val p = board[r][c]
        if (p?.type == pieceType && p.color == color && target in legalMovesForPiece(board, r, c, moveHistory)) candidates.add(r to c)
    }
    if (candidates.isEmpty()) return null
    if (candidates.size == 1) return candidates[0] to target
    val amb = cleanSan.substring(1).removeSuffix(destStr).replace("x", "")
    for (cand in candidates) {
        val f = ('a' + cand.second).toString(); val r = (8 - cand.first).toString()
        if (amb.length == 1 && (amb == f || amb == r)) return cand to target
        if (amb.length == 2 && amb == f + r) return cand to target
    }
    return candidates[0] to target
}

private fun replayBoardAtRound(history: List<RoundVoteHistoryItem>, round: Int): Array<Array<Piece?>> {
    var board = initialBoard()
    val sorted = history.filter { it.round < round }.sortedBy { it.round }
    for (item in sorted) {
        if (item.selectedMove.length == 4) {
            val from = squareToRowCol(item.selectedMove.substring(0, 2))
            val to = squareToRowCol(item.selectedMove.substring(2, 4))
            if (from != null && to != null) board = movePiece(board, from, to)
        }
    }
    return board
}

internal fun initialBoard(): Array<Array<Piece?>> {
    val board = Array(8) { arrayOfNulls<Piece>(8) }
    val back = arrayOf(PieceType.Rook, PieceType.Knight, PieceType.Bishop, PieceType.Queen, PieceType.King, PieceType.Bishop, PieceType.Knight, PieceType.Rook)
    for (i in 0 until 8) {
        board[0][i] = Piece(PieceColor.Black, back[i]); board[7][i] = Piece(PieceColor.White, back[i])
        board[1][i] = Piece(PieceColor.Black, PieceType.Pawn); board[6][i] = Piece(PieceColor.White, PieceType.Pawn)
    }
    return board
}

internal fun legalMovesForPiece(board: Array<Array<Piece?>>, row: Int, col: Int, moveHistory: List<Pair<Pair<Int, Int>, Pair<Int, Int>>> = emptyList()): List<Pair<Int, Int>> {
    val piece = board[row][col] ?: return emptyList()
    val moves = when (piece.type) {
        PieceType.Pawn -> pawnMoves(board, row, col, piece.color, moveHistory)
        PieceType.Knight -> knightMoves(board, row, col, piece.color)
        PieceType.King -> kingMoves(board, row, col, piece.color, moveHistory)
        PieceType.Bishop -> slidingMoves(board, row, col, piece.color, listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1))
        PieceType.Rook -> slidingMoves(board, row, col, piece.color, listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1))
        PieceType.Queen -> slidingMoves(board, row, col, piece.color, listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1, -1 to 0, 1 to 0, 0 to -1, 0 to 1))
    }
    return moves.filter { (tr, tc) -> !isInCheck(movePiece(board, row to col, tr to tc), piece.color) }
}

private fun pawnMoves(board: Array<Array<Piece?>>, row: Int, col: Int, color: PieceColor, moveHistory: List<Pair<Pair<Int, Int>, Pair<Int, Int>>> = emptyList()): List<Pair<Int, Int>> {
    val moves = mutableListOf<Pair<Int, Int>>(); val d = if (color == PieceColor.White) -1 else 1; val start = if (color == PieceColor.White) 6 else 1
    if (isInside(row + d, col) && board[row + d][col] == null) {
        moves.add(row + d to col)
        if (row == start && isInside(row + 2 * d, col) && board[row + 2 * d][col] == null) moves.add(row + 2 * d to col)
    }
    for (dc in listOf(-1, 1)) if (isInside(row + d, col + dc)) {
        val t = board[row + d][col + dc]
        if (t != null && t.color != color) moves.add(row + d to col + dc)
        else if (t == null && moveHistory.isNotEmpty()) {
            val lastMove = moveHistory.last()
            val (lastFrom, lastTo) = lastMove
            val lastPiece = board[lastTo.first][lastTo.second]
            if (lastPiece?.type == PieceType.Pawn && lastPiece.color != color &&
                Math.abs(lastFrom.first - lastTo.first) == 2 &&
                lastTo.first == row && lastTo.second == col + dc) {
                moves.add(row + d to col + dc)
            }
        }
    }
    return moves
}

private fun knightMoves(board: Array<Array<Piece?>>, row: Int, col: Int, color: PieceColor): List<Pair<Int, Int>> {
    val moves = mutableListOf<Pair<Int, Int>>()
    for ((dr, dc) in listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1)) {
        if (isInside(row + dr, col + dc)) { val t = board[row + dr][col + dc]; if (t == null || t.color != color) moves.add(row + dr to col + dc) }
    }
    return moves
}

private fun kingMoves(board: Array<Array<Piece?>>, row: Int, col: Int, color: PieceColor, moveHistory: List<Pair<Pair<Int, Int>, Pair<Int, Int>>> = emptyList(), includeCastling: Boolean = true): List<Pair<Int, Int>> {
    val moves = mutableListOf<Pair<Int, Int>>()
    for (dr in -1..1) for (dc in -1..1) if (dr != 0 || dc != 0) {
        if (isInside(row + dr, col + dc)) { val t = board[row + dr][col + dc]; if (t == null || t.color != color) moves.add(row + dr to col + dc) }
    }

    // Castling logic
    if (includeCastling && !isInCheck(board, color)) {
        val hasKingMoved = moveHistory.any { it.first == (row to col) }
        if (!hasKingMoved) {
            // Kingside
            val rookPosK = row to 7
            val hasRookMovedK = moveHistory.any { it.first == rookPosK }
            if (!hasRookMovedK && board[row][7]?.type == PieceType.Rook && board[row][7]?.color == color) {
                if (board[row][5] == null && board[row][6] == null) {
                    if (!isInCheck(movePiece(board, (row to col), (row to 5)), color)) {
                        moves.add(row to 6)
                    }
                }
            }
            // Queenside
            val rookPosQ = row to 0
            val hasRookMovedQ = moveHistory.any { it.first == rookPosQ }
            if (!hasRookMovedQ && board[row][0]?.type == PieceType.Rook && board[row][0]?.color == color) {
                if (board[row][1] == null && board[row][2] == null && board[row][3] == null) {
                    if (!isInCheck(movePiece(board, (row to col), (row to 3)), color)) {
                        moves.add(row to 2)
                    }
                }
            }
        }
    }
    return moves
}

private fun slidingMoves(board: Array<Array<Piece?>>, row: Int, col: Int, color: PieceColor, dirs: List<Pair<Int, Int>>): List<Pair<Int, Int>> {
    val moves = mutableListOf<Pair<Int, Int>>()
    for ((dr, dc) in dirs) {
        var r = row + dr; var c = col + dc
        while (isInside(r, c)) {
            val t = board[r][c]
            if (t == null) moves.add(r to c) else { if (t.color != color) moves.add(r to c); break }
            r += dr; c += dc
        }
    }
    return moves
}

internal fun movePiece(board: Array<Array<Piece?>>, from: Pair<Int, Int>, to: Pair<Int, Int>): Array<Array<Piece?>> {
    val new = Array(8) { r -> board[r].copyOf() }
    val p = new[from.first][from.second] ?: return new
    
    // Check for castling
    if (p.type == PieceType.King && Math.abs(from.second - to.second) == 2) {
        val row = from.first
        if (to.second == 6) { // Kingside
            val rook = new[row][7]
            new[row][5] = rook
            new[row][7] = null
        } else if (to.second == 2) { // Queenside
            val rook = new[row][0]
            new[row][3] = rook
            new[row][0] = null
        }
    }
    
    // Check for En Passant
    if (p.type == PieceType.Pawn && from.second != to.second && board[to.first][to.second] == null) {
        new[from.first][to.second] = null
    }

    new[to.first][to.second] = if (p.type == PieceType.Pawn && (to.first == 0 || to.first == 7)) p.copy(type = PieceType.Queen) else p
    new[from.first][from.second] = null
    return new
}

private fun isInside(r: Int, c: Int) = r in 0..7 && c in 0..7

internal fun replayBoardAtMove(pgnMoves: List<String>, index: Int): Array<Array<Piece?>> {
    var board = initialBoard()
    val history = mutableListOf<Pair<Pair<Int, Int>, Pair<Int, Int>>>()
    for (i in 0 until index) {
        val moveSan = pgnMoves[i]
        val turn = if (i % 2 == 0) PieceColor.White else PieceColor.Black
        val move = findMoveFromSan(board, moveSan, turn, history)
        if (move != null) {
            board = movePiece(board, move.first, move.second)
            history.add(move.first to move.second)
        }
    }
    return board
}

private fun findSanFromMove(board: Array<Array<Piece?>>, from: Pair<Int, Int>, to: Pair<Int, Int>): String? {
    val piece = board[from.first][from.second] ?: return null
    if (piece.type == PieceType.King && Math.abs(from.second - to.second) == 2) {
        return if (to.second == 6) "O-O" else "O-O-O"
    }
    val dest = boardSquare(to.first, to.second)
    return when (piece.type) {
        PieceType.Pawn -> dest
        PieceType.Knight -> "N$dest"
        PieceType.Bishop -> "B$dest"
        PieceType.Rook -> "R$dest"
        PieceType.Queen -> "Q$dest"
        PieceType.King -> "K$dest"
    }
}

internal fun isInCheck(board: Array<Array<Piece?>>, color: PieceColor): Boolean {
    var kr = -1; var kc = -1
    for (r in 0..7) for (c in 0..7) { val p = board[r][c]; if (p?.type == PieceType.King && p.color == color) { kr = r; kc = c; break } }
    if (kr == -1) return false
    val other = if (color == PieceColor.White) PieceColor.Black else PieceColor.White
    for (r in 0..7) for (c in 0..7) {
        val p = board[r][c]
        if (p != null && p.color == other) {
            val moves = when (p.type) {
                PieceType.Pawn -> pawnMoves(board, r, c, p.color); PieceType.Knight -> knightMoves(board, r, c, p.color)
                PieceType.King -> kingMoves(board, r, c, p.color, includeCastling = false); PieceType.Bishop -> slidingMoves(board, r, c, p.color, listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1))
                PieceType.Rook -> slidingMoves(board, r, c, p.color, listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1))
                PieceType.Queen -> slidingMoves(board, r, c, p.color, listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1, -1 to 0, 1 to 0, 0 to -1, 0 to 1))
            }
            if (kr to kc in moves) return true
        }
    }
    return false
}

internal fun isCheckmate(board: Array<Array<Piece?>>, color: PieceColor, moveHistory: List<Pair<Pair<Int, Int>, Pair<Int, Int>>> = emptyList()): Boolean {
    if (!isInCheck(board, color)) return false
    for (r in 0..7) for (c in 0..7) {
        val p = board[r][c]
        if (p != null && p.color == color && legalMovesForPiece(board, r, c, moveHistory).isNotEmpty()) return false
    }
    return true
}

internal fun isStalemate(board: Array<Array<Piece?>>, color: PieceColor, moveHistory: List<Pair<Pair<Int, Int>, Pair<Int, Int>>> = emptyList()): Boolean {
    if (isInCheck(board, color)) return false
    for (r in 0..7) for (c in 0..7) {
        val p = board[r][c]
        if (p != null && p.color == color && legalMovesForPiece(board, r, c, moveHistory).isNotEmpty()) return false
    }
    return true
}

internal fun isInsufficientMaterial(board: Array<Array<Piece?>>): Boolean {
    val whitePieces = mutableListOf<Triple<Piece, Int, Int>>()
    val blackPieces = mutableListOf<Triple<Piece, Int, Int>>()
    for (r in 0..7) for (c in 0..7) {
        board[r][c]?.let {
            if (it.color == PieceColor.White) whitePieces.add(Triple(it, r, c))
            else blackPieces.add(Triple(it, r, c))
        }
    }
    val total = whitePieces.size + blackPieces.size
    if (total == 2) return true // K vs K
    if (total == 3) {
        val minor = (whitePieces + blackPieces).find { it.first.type == PieceType.Bishop || it.first.type == PieceType.Knight }
        if (minor != null) return true // K+B vs K or K+N vs K
    }
    if (total == 4) {
        val wMinor = whitePieces.find { it.first.type != PieceType.King }
        val bMinor = blackPieces.find { it.first.type != PieceType.King }
        if (wMinor?.first?.type == PieceType.Bishop && bMinor?.first?.type == PieceType.Bishop) {
            // Check if bishops are on same color squares
            if ((wMinor.second + wMinor.third) % 2 == (bMinor.second + bMinor.third) % 2) return true
        }
    }
    return false
}

internal fun boardToRepetitionState(board: Array<Array<Piece?>>, turn: PieceColor, moveHistory: List<Pair<Pair<Int, Int>, Pair<Int, Int>>>): String {
    val sb = StringBuilder()
    // Board position
    for (r in 0..7) {
        var empty = 0
        for (c in 0..7) {
            val p = board[r][c]
            if (p == null) empty++
            else {
                if (empty > 0) { sb.append(empty); empty = 0 }
                val char = when (p.type) {
                    PieceType.Pawn -> 'p'; PieceType.Knight -> 'n'; PieceType.Bishop -> 'b'
                    PieceType.Rook -> 'r'; PieceType.Queen -> 'q'; PieceType.King -> 'k'
                }
                sb.append(if (p.color == PieceColor.White) char.uppercaseChar() else char)
            }
        }
        if (empty > 0) sb.append(empty)
        if (r < 7) sb.append('/')
    }
    sb.append(" ").append(if (turn == PieceColor.White) "w" else "b")
    
    // Castling rights (simplified check)
    var castling = ""
    // White
    val wKing = board[7][4]; val wRookK = board[7][7]; val wRookQ = board[7][0]
    if (wKing?.type == PieceType.King && wKing.color == PieceColor.White && !moveHistory.any { it.first == (7 to 4) }) {
        if (wRookK?.type == PieceType.Rook && wRookK.color == PieceColor.White && !moveHistory.any { it.first == (7 to 7) }) castling += "K"
        if (wRookQ?.type == PieceType.Rook && wRookQ.color == PieceColor.White && !moveHistory.any { it.first == (7 to 0) }) castling += "Q"
    }
    // Black
    val bKing = board[0][4]; val bRookK = board[0][7]; val bRookQ = board[0][0]
    if (bKing?.type == PieceType.King && bKing.color == PieceColor.Black && !moveHistory.any { it.first == (0 to 4) }) {
        if (bRookK?.type == PieceType.Rook && bRookK.color == PieceColor.Black && !moveHistory.any { it.first == (0 to 7) }) castling += "k"
        if (bRookQ?.type == PieceType.Rook && bRookQ.color == PieceColor.Black && !moveHistory.any { it.first == (0 to 0) }) castling += "q"
    }
    sb.append(" ").append(if (castling.isEmpty()) "-" else castling)
    
    // En Passant square
    if (moveHistory.isNotEmpty()) {
        val last = moveHistory.last()
        val p = board[last.second.first][last.second.second]
        if (p?.type == PieceType.Pawn && Math.abs(last.first.first - last.second.first) == 2) {
            val epRow = (last.first.first + last.second.first) / 2
            sb.append(" ").append(boardSquare(epRow, last.first.second))
        } else sb.append(" -")
    } else sb.append(" -")
    
    return sb.toString()
}
