package org.sergiomc.chess.presentation.ui.screens

import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.ChessActivity
import org.sergiomc.chess.MessagesActivity
import org.sergiomc.chess.UiText
import org.sergiomc.chess.data.PgnParser
import org.sergiomc.chess.domain.model.OpenGameItem
import org.sergiomc.chess.domain.model.ParticipatedGameItem
import org.sergiomc.chess.domain.model.PgnGame
import org.sergiomc.chess.formatGameDate
import java.text.SimpleDateFormat
import java.util.*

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
    openGames: List<OpenGameItem>,
    isLoadingOpenGames: Boolean,
    onLoadGames: () -> Unit,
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

    var parsedGames by remember { mutableStateOf<List<PgnGame>>(emptyList()) }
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

    LaunchedEffect(Unit) {
        onLoadGames()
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
                        IconButton(onClick = { onLoadGames() }) {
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
                
    var showGuessModeDialog by remember { mutableStateOf(false) }

    // Guess Mode Entry
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .clickable {
                showGuessModeDialog = true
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

    if (showGuessModeDialog) {
        AlertDialog(
            onDismissRequest = { showGuessModeDialog = false },
            title = { Text(UiText.guessModeTitle(uiLanguage)) },
            text = {
                Column {
                    Text(UiText.guessModeSubtitle(uiLanguage))
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            showGuessModeDialog = false
                            pgnLauncher.launch("*/*")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cargar PGN")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showGuessModeDialog = false }) { Text(UiText.cancel(uiLanguage)) }
            }
        )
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

    // Note: ModifyUserDialog and ChangePasswordDialog should also be moved to screens or components.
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
            onConfirm = { name, last, lang ->
                onUpdateUserClick(name, last, lang)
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
            onConfirm = { old, new, confirm ->
                onChangePasswordClick(old, new, confirm)
                showChangePasswordDialog = false
            }
        )
    }
}
