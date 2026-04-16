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
import androidx.compose.runtime.saveable.rememberSaveable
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
    
    // UI States
    var showCreateGameDialog by rememberSaveable { mutableStateOf(false) }
    var showJoinGameDialog by rememberSaveable { mutableStateOf(false) }
    var showModifyUserDialog by rememberSaveable { mutableStateOf(false) }
    var showChangePasswordDialog by rememberSaveable { mutableStateOf(false) }
    var showGuessModeDialog by rememberSaveable { mutableStateOf(false) }

    // PGN / Guess Mode state
    var parsedGames by rememberSaveable { mutableStateOf(ArrayList<PgnGame>()) }
    var showGuessOptionsDialog by rememberSaveable { mutableStateOf(false) }
    var selectedGameTitle by rememberSaveable { mutableStateOf("") }
    var selectedGameMoves by rememberSaveable { mutableStateOf(ArrayList<String>()) }
    var pgnErrorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var guessModeOption by rememberSaveable { mutableStateOf("white") }
    var expandedGameSelection by remember { mutableStateOf(false) }
    var expandedGuessModeSelection by remember { mutableStateOf(false) }

    val pgnLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            try {
                context.contentResolver.openInputStream(it)?.use { inputStream ->
                    val reader = inputStream.bufferedReader()
                    val games = PgnParser().parse(reader)
                    if (games.isNotEmpty()) {
                        parsedGames = ArrayList(games)
                        selectedGameTitle = games[0].title
                        selectedGameMoves = ArrayList(games[0].moves)
                        showGuessOptionsDialog = true
                        showGuessModeDialog = false
                        showCreateGameDialog = false // Asegurarnos de que el otro no se abra
                    } else {
                        pgnErrorMessage = UiText.noMovesFound(uiLanguage)
                    }
                }
            } catch (e: Exception) {
                Log.e("VoteChess", "Error parsing PGN", e)
                pgnErrorMessage = UiText.pgnError(uiLanguage)
            }
        }
    }

    // Create Game state
    var selectedTeam by rememberSaveable { mutableStateOf("white") }
    var voteDurationSec by rememberSaveable { mutableStateOf(30) }
    var botTeam by rememberSaveable { mutableStateOf<String?>(null) }
    var gameName by rememberSaveable { mutableStateOf("") }

    // Join Game state
    var joinGameCode by rememberSaveable { mutableStateOf("") }
    var joinTeam by rememberSaveable { mutableStateOf("white") }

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
                            Text(text = username, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(text = userEmail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (isPremiumUser) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFFFFD700))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(text = "Premium", style = MaterialTheme.typography.labelSmall, color = Color(0xFFB8860B))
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
                // Participated Games
                Text(UiText.myGames(uiLanguage), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(16.dp), fontWeight = FontWeight.Bold)
                if (isLoadingMyGames && myParticipatedGames.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                } else if (myParticipatedGames.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) { Text(UiText.noGamesYet(uiLanguage), color = Color.Gray) }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        items(myParticipatedGames) { game ->
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).clickable {
                                    val intent = Intent(context, ChessActivity::class.java).apply {
                                        putExtra(ChessActivity.EXTRA_GAME_ID, game.gameId)
                                        putExtra(ChessActivity.EXTRA_GAME_CODE, game.gameCode)
                                        putExtra(ChessActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                                        putExtra(ChessActivity.EXTRA_IS_PREMIUM, isPremiumUser)
                                    }
                                    context.startActivity(intent)
                                },
                                colors = CardDefaults.cardColors(containerColor = if (game.isActive) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)
                            ) {
                                Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = game.gameName.ifBlank { "Game ${game.gameCode}" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(text = formatGameDate(uiLanguage, game.timestampMs), style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text(text = game.result, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (game.isActive) MaterialTheme.colorScheme.primary else Color.Gray)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Join Game
                Text(UiText.findGame(uiLanguage), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(16.dp), fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = joinGameCode, onValueChange = { joinGameCode = it }, label = { Text(UiText.gameCodeLabel(uiLanguage)) }, modifier = Modifier.weight(1f), singleLine = true)
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = { showJoinGameDialog = true }, modifier = Modifier.height(56.dp)) {
                        Icon(Icons.Default.Search, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(UiText.join(uiLanguage))
                    }
                }

                if (isLoadingOpenGames && openGames.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        items(openGames) { game ->
                            Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).clickable {
                                joinGameCode = game.gameCode
                                showJoinGameDialog = true
                            }) {
                                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(game.gameName, fontWeight = FontWeight.Bold)
                                        Text("Code: ${game.gameCode}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (game.botTeam != null) Icon(Icons.Default.Star, contentDescription = "Bot", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }

                // Guess Mode Entry
                Card(
                    modifier = Modifier.fillMaxWidth().padding(16.dp).clickable { showGuessModeDialog = true },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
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

    // Dialogs
    if (showCreateGameDialog) {
        AlertDialog(
            onDismissRequest = { showCreateGameDialog = false },
            title = { Text(UiText.createGameTitle(uiLanguage)) },
            text = {
                Column {
                    OutlinedTextField(value = gameName, onValueChange = { gameName = it }, label = { Text(UiText.gameNameLabel(uiLanguage)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(UiText.selectTeam(uiLanguage), style = MaterialTheme.typography.bodySmall)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        OutlinedButton(onClick = { selectedTeam = "white" }, modifier = Modifier.weight(1f).padding(4.dp), border = if (selectedTeam == "white") androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null) { Text(UiText.white(uiLanguage)) }
                        OutlinedButton(onClick = { selectedTeam = "black" }, modifier = Modifier.weight(1f).padding(4.dp), border = if (selectedTeam == "black") androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null) { Text(UiText.black(uiLanguage)) }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("${UiText.voteDuration(uiLanguage)}: $voteDurationSec s", style = MaterialTheme.typography.bodySmall)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        listOf(10, 30, 60, 300).forEach { sec ->
                            OutlinedButton(onClick = { voteDurationSec = sec }, modifier = Modifier.weight(1f).padding(2.dp), border = if (voteDurationSec == sec) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null) { Text("${if (sec >= 60) sec / 60 else sec}${if (sec >= 60) "m" else "s"}") }
                        }
                    }
                    if (isPremiumUser) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Bot Opponent (Premium)", style = MaterialTheme.typography.bodySmall)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            OutlinedButton(onClick = { botTeam = null }, modifier = Modifier.weight(1f).padding(2.dp), border = if (botTeam == null) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null) { Text("None") }
                            val opponentTeam = if (selectedTeam == "white") "black" else "white"
                            OutlinedButton(onClick = { botTeam = opponentTeam }, modifier = Modifier.weight(1f).padding(2.dp), border = if (botTeam == opponentTeam) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null) { Text("Bot") }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onCreateGameClick(selectedTeam, voteDurationSec, botTeam, gameName); showCreateGameDialog = false }, enabled = !isCreatingGame) {
                    if (isCreatingGame) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White) else Text(UiText.confirm(uiLanguage))
                }
            },
            dismissButton = { TextButton(onClick = { showCreateGameDialog = false }) { Text(UiText.cancel(uiLanguage)) } }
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
                        OutlinedButton(onClick = { joinTeam = "white" }, modifier = Modifier.weight(1f).padding(4.dp), border = if (joinTeam == "white") androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null) { Text(UiText.white(uiLanguage)) }
                        OutlinedButton(onClick = { joinTeam = "black" }, modifier = Modifier.weight(1f).padding(4.dp), border = if (joinTeam == "black") androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null) { Text(UiText.black(uiLanguage)) }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onFindGameClick(joinGameCode, joinTeam); showJoinGameDialog = false }, enabled = !isJoiningGame) {
                    if (isJoiningGame) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White) else Text(UiText.confirm(uiLanguage))
                }
            },
            dismissButton = { TextButton(onClick = { showJoinGameDialog = false }) { Text(UiText.cancel(uiLanguage)) } }
        )
    }

    if (showGuessModeDialog) {
        AlertDialog(
            onDismissRequest = { showGuessModeDialog = false },
            title = { Text(UiText.guessModeTitle(uiLanguage)) },
            text = {
                Column {
                    Text(UiText.guessModeSubtitle(uiLanguage))
                    if (pgnErrorMessage != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(pgnErrorMessage!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { pgnLauncher.launch("*/*"); pgnErrorMessage = null }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Edit, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cargar PGN")
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showGuessModeDialog = false; pgnErrorMessage = null }) { Text(UiText.cancel(uiLanguage)) } }
        )
    }

    if (showGuessOptionsDialog) {
        AlertDialog(
            onDismissRequest = { showGuessOptionsDialog = false },
            title = { Text(UiText.guessModeTitle(uiLanguage), fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Combo Selección de Partida
                    Text(UiText.selectPgn(uiLanguage), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(4.dp))
                    ExposedDropdownMenuBox(
                        expanded = expandedGameSelection,
                        onExpandedChange = { expandedGameSelection = !expandedGameSelection }
                    ) {
                        OutlinedTextField(
                            value = selectedGameTitle,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedGameSelection) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                            textStyle = MaterialTheme.typography.bodyMedium
                        )
                        ExposedDropdownMenu(
                            expanded = expandedGameSelection,
                            onDismissRequest = { expandedGameSelection = false }
                        ) {
                            parsedGames.forEach { game ->
                                DropdownMenuItem(
                                    text = { Text(game.title, maxLines = 1) },
                                    onClick = {
                                        selectedGameTitle = game.title
                                        selectedGameMoves = ArrayList(game.moves)
                                        expandedGameSelection = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Combo Modo de Adivinar
                    Text(UiText.selectTeam(uiLanguage), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(4.dp))
                    ExposedDropdownMenuBox(
                        expanded = expandedGuessModeSelection,
                        onExpandedChange = { expandedGuessModeSelection = !expandedGuessModeSelection }
                    ) {
                        val currentOptionText = when(guessModeOption) {
                            "white" -> UiText.guessModeGuessWhite(uiLanguage)
                            "black" -> UiText.guessModeGuessBlack(uiLanguage)
                            else -> UiText.guessModeGuessBoth(uiLanguage)
                        }
                        OutlinedTextField(
                            value = currentOptionText,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedGuessModeSelection) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                            textStyle = MaterialTheme.typography.bodyMedium
                        )
                        ExposedDropdownMenu(
                            expanded = expandedGuessModeSelection,
                            onDismissRequest = { expandedGuessModeSelection = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(UiText.guessModeGuessWhite(uiLanguage)) },
                                onClick = { guessModeOption = "white"; expandedGuessModeSelection = false }
                            )
                            DropdownMenuItem(
                                text = { Text(UiText.guessModeGuessBlack(uiLanguage)) },
                                onClick = { guessModeOption = "black"; expandedGuessModeSelection = false }
                            )
                            DropdownMenuItem(
                                text = { Text(UiText.guessModeGuessBoth(uiLanguage)) },
                                onClick = { guessModeOption = "both"; expandedGuessModeSelection = false }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showGuessOptionsDialog = false
                        val intent = Intent(context, ChessActivity::class.java).apply {
                            putExtra(ChessActivity.EXTRA_IS_GUESS_MODE, true)
                            putExtra(ChessActivity.EXTRA_PGN_MOVES, ArrayList(selectedGameMoves))
                            putExtra(ChessActivity.EXTRA_GUESS_MODE_OPTION, guessModeOption)
                            putExtra(ChessActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                        }
                        context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(UiText.startGame(uiLanguage))
                }
            },
            dismissButton = {
                TextButton(onClick = { showGuessOptionsDialog = false }) {
                    Text(UiText.cancel(uiLanguage))
                }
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
