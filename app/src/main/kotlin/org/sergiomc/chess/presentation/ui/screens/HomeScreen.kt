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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import kotlinx.coroutines.launch
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.ChessActivity
import org.sergiomc.chess.MessagesActivity
import org.sergiomc.chess.UiText
import org.sergiomc.chess.data.PgnParser
import org.sergiomc.chess.domain.model.OpenGameItem
import org.sergiomc.chess.domain.model.ParticipatedGameItem
import org.sergiomc.chess.domain.model.PgnGame
import org.sergiomc.chess.domain.model.Team
import org.sergiomc.chess.formatGameDate
import org.sergiomc.chess.presentation.ui.components.GuessOptionsDialog
import org.sergiomc.chess.presentation.ui.components.MembersDialog
import org.sergiomc.chess.presentation.ui.components.SettingsDialog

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
    userElo: Int = 1200,
    onLoadGames: () -> Unit,
    onCreateGameClick: (String, Int, String?, String) -> Unit,
    onFindGameClick: (String, String) -> Unit,
    onUpdateUserClick: (String, String, AppLanguage) -> Unit,
    onChangePasswordClick: (String, String, String) -> Unit,
    onLogoutClick: () -> Unit,
    onLanguageChange: () -> Unit = {},
    // Team management
    myTeams: List<Team> = emptyList(),
    publicTeams: List<Team> = emptyList(),
    onCreateTeam: (String, Boolean) -> Unit = { _, _ -> },
    onJoinTeam: (Team) -> Unit = {},
    onLeaveTeam: (String) -> Unit = {},
    onInviteUser: (String, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    
    // UI States
    var showCreateGameDialog by remember { mutableStateOf(false) }
    var showJoinGameDialog by remember { mutableStateOf(false) }
    var showModifyUserDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showTeamsDialog by remember { mutableStateOf(false) }
    var showGuessModeDialog by remember { mutableStateOf(false) }

    // PGN / Guess Mode state
    var parsedGames by remember { mutableStateOf<List<PgnGame>>(emptyList()) }
    var showGameSelectionDialog by remember { mutableStateOf(false) }
    var showGuessOptionsDialog by remember { mutableStateOf(false) }
    var selectedGameMoves by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedGameTitle by remember { mutableStateOf("") }
    var guessModeOption by remember { mutableStateOf("both") }

    // Offline Games state
    var showOfflineGamesDialog by remember { mutableStateOf(false) }
    var offlineGames by remember { mutableStateOf<List<PgnGame>>(emptyList()) }
    var selectedWhitePlayer by remember { mutableStateOf<String?>(null) }
    var selectedBlackPlayer by remember { mutableStateOf<String?>(null) }
    var filteredGamesForSelection by remember { mutableStateOf<List<PgnGame>>(emptyList()) }

    val pgnLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            try {
                context.contentResolver.openInputStream(it)?.use { inputStream ->
                    val reader = inputStream.bufferedReader()
                    val games = PgnParser().parse(reader)
                    if (games.size == 1) {
                        selectedGameMoves = games[0].moves
                        selectedGameTitle = games[0].title
                        showGuessOptionsDialog = true
                    } else if (games.isNotEmpty()) {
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
                            Text(text = username, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(text = "ELO: $userElo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                            Text(text = userEmail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (isPremiumUser) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFFFFD700))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = UiText.premium(uiLanguage), style = MaterialTheme.typography.labelSmall, color = Color(0xFFB8860B))
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                    label = { Text(UiText.home(uiLanguage)) },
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
                    icon = { Icon(Icons.Default.People, contentDescription = null) },
                    label = { Text(UiText.manageTeams(uiLanguage)) },
                    selected = false,
                    onClick = {
                        scope.launch {
                            drawerState.close()
                            showTeamsDialog = true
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
                            Icon(Icons.Default.Refresh, contentDescription = UiText.refresh(uiLanguage))
                        }
                    }
                )
            },
            floatingActionButton = {
                var showFabMenu by remember { mutableStateOf(false) }
                Box {
                    FloatingActionButton(onClick = { showFabMenu = !showFabMenu }) {
                        Icon(Icons.Default.Add, contentDescription = "Add")
                    }
                    DropdownMenu(
                        expanded = showFabMenu,
                        onDismissRequest = { showFabMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(UiText.createGame(uiLanguage)) },
                            onClick = {
                                showFabMenu = false
                                showCreateGameDialog = true
                            },
                            leadingIcon = { Icon(Icons.Default.AddBox, contentDescription = null) }
                        )
                        DropdownMenuItem(
                            text = { Text(UiText.guessMoves(uiLanguage)) },
                            onClick = {
                                showFabMenu = false
                                showGuessModeDialog = true
                            },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) }
                        )
                        DropdownMenuItem(
                            text = { Text(UiText.loadOfflineGames(uiLanguage)) },
                            onClick = {
                                showFabMenu = false
                                try {
                                    context.assets.open("offline_games/famous_games.pgn").use { inputStream ->
                                        val reader = inputStream.bufferedReader()
                                        offlineGames = PgnParser().parse(reader)
                                        showOfflineGamesDialog = true
                                    }
                                } catch (e: Exception) {
                                    Log.e("VoteChess", "Error loading offline games", e)
                                }
                            },
                            leadingIcon = { Icon(Icons.Default.Menu, contentDescription = null) }
                        )
                    }
                }
            }
        ) { padding ->
            var selectedTab by rememberSaveable { mutableIntStateOf(0) }
            
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
            ) {
                // Join Game
                Card(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(UiText.findGame(uiLanguage), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = joinGameCode,
                                onValueChange = { joinGameCode = it },
                                label = { Text(UiText.gameCodeLabel(uiLanguage)) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = MaterialTheme.shapes.medium
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { showJoinGameDialog = true },
                                modifier = Modifier.height(56.dp),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(Icons.Default.Search, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(UiText.join(uiLanguage))
                            }
                        }
                    }
                }

                // Tabs for Games
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(UiText.openGamesTitle(uiLanguage)) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(UiText.myGames(uiLanguage)) }
                    )
                }

                if (selectedTab == 0) {
                    // Open Games (Active Games to Join)
                    if (isLoadingOpenGames && openGames.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    } else if (openGames.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(UiText.openGamesEmpty(uiLanguage), color = Color.Gray)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(openGames) { game ->
                                Card(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).clickable {
                                        joinGameCode = game.gameCode
                                        showJoinGameDialog = true
                                    }
                                ) {
                                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(game.gameName, fontWeight = FontWeight.Bold)
                                            Text(UiText.gameCodeShort(uiLanguage, game.gameCode), style = MaterialTheme.typography.bodySmall)
                                        }
                                        if (game.botTeam != null) {
                                            Icon(Icons.Default.Star, contentDescription = "Bot", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                        }
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Participated Games (My Games)
                    if (isLoadingMyGames && myParticipatedGames.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    } else if (myParticipatedGames.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(UiText.noGamesYet(uiLanguage), color = Color.Gray)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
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
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (game.isActive) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            val displayName = if (game.gameName.isNotBlank()) game.gameName else "${UiText.createGame(uiLanguage)} ${game.gameCode}"
                                            Text(text = displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(text = formatGameDate(uiLanguage, game.timestampMs), style = MaterialTheme.typography.bodySmall)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = game.result,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (game.isActive) MaterialTheme.colorScheme.primary else Color.Gray
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.LightGray)
                                        }
                                    }
                                }
                            }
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
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(10, 30, 60, 300).forEach { sec ->
                            val label = if (sec >= 60) "${sec / 60}m" else "${sec}s"
                            OutlinedButton(
                                onClick = { voteDurationSec = sec },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                border = if (voteDurationSec == sec) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                            ) {
                                Text(text = label, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                    if (isPremiumUser) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("${UiText.botOpponent(uiLanguage)} (${UiText.premium(uiLanguage)})", style = MaterialTheme.typography.bodySmall)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            OutlinedButton(onClick = { botTeam = null }, modifier = Modifier.weight(1f).padding(2.dp), border = if (botTeam == null) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null) { Text(UiText.none(uiLanguage)) }
                            val opponentTeam = if (selectedTeam == "white") "black" else "white"
                            OutlinedButton(onClick = { botTeam = opponentTeam }, modifier = Modifier.weight(1f).padding(2.dp), border = if (botTeam == opponentTeam) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null) { Text(UiText.bot(uiLanguage)) }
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
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { 
                        showGuessModeDialog = false
                        pgnLauncher.launch("*/*") 
                    }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Edit, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(UiText.guessModeLoadPgn(uiLanguage))
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showGuessModeDialog = false }) { Text(UiText.cancel(uiLanguage)) } }
        )
    }

    if (showGameSelectionDialog) {
        AlertDialog(
            onDismissRequest = { showGameSelectionDialog = false },
            title = { Text(UiText.selectPgn(uiLanguage)) },
            text = {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp)) {
                    items(parsedGames) { game ->
                        val title = game.title
                        ListItem(
                            headlineContent = { Text(title) },
                            supportingContent = { Text(UiText.movesCount(uiLanguage, game.moves.size)) },
                            modifier = Modifier.clickable {
                                selectedGameMoves = game.moves
                                selectedGameTitle = title
                                showGameSelectionDialog = false
                                showGuessOptionsDialog = true
                            }
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showGameSelectionDialog = false }) { Text(UiText.cancel(uiLanguage)) } }
        )
    }

    if (showGuessOptionsDialog) {
        AlertDialog(
            onDismissRequest = { showGuessOptionsDialog = false },
            title = { Text(UiText.guessModeOptions(uiLanguage)) },
            text = {
                Column {
                    Text(selectedGameTitle, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(UiText.selectGuessSide(uiLanguage))
                    
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = guessModeOption == "white", onClick = { guessModeOption = "white" })
                        Text(UiText.white(uiLanguage), modifier = Modifier.clickable { guessModeOption = "white" })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = guessModeOption == "black", onClick = { guessModeOption = "black" })
                        Text(UiText.black(uiLanguage), modifier = Modifier.clickable { guessModeOption = "black" })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = guessModeOption == "both", onClick = { guessModeOption = "both" })
                        Text(UiText.both(uiLanguage), modifier = Modifier.clickable { guessModeOption = "both" })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    showGuessOptionsDialog = false
                    val intent = Intent(context, ChessActivity::class.java).apply {
                        putExtra(ChessActivity.EXTRA_IS_GUESS_MODE, true)
                        putExtra(ChessActivity.EXTRA_PGN_MOVES, ArrayList(selectedGameMoves))
                        putExtra(ChessActivity.EXTRA_GUESS_MODE_OPTION, guessModeOption)
                        putExtra(ChessActivity.EXTRA_GAME_TITLE, selectedGameTitle)
                        putExtra(ChessActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                    }
                    context.startActivity(intent)
                }) {
                    Text(UiText.startGame(uiLanguage))
                }
            },
            dismissButton = { TextButton(onClick = { showGuessOptionsDialog = false }) { Text(UiText.cancel(uiLanguage)) } }
        )
    }

    if (showOfflineGamesDialog) {
        AlertDialog(
            onDismissRequest = { 
                showOfflineGamesDialog = false
                selectedWhitePlayer = null
                selectedBlackPlayer = null
            },
            title = { Text(UiText.loadOfflineGames(uiLanguage)) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val whitePlayers = offlineGames.map { it.title.split(" vs ").firstOrNull() ?: "Unknown" }.distinct().sorted()
                    val blackPlayers = offlineGames.map { 
                        it.title.split(" vs ").getOrNull(1)?.split(" (")?.firstOrNull() ?: "Unknown" 
                    }.distinct().sorted()

                    // White Player Combo
                    var whiteExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = whiteExpanded,
                        onExpandedChange = { whiteExpanded = !whiteExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedWhitePlayer ?: "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(UiText.selectWhitePlayer(uiLanguage)) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = whiteExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = whiteExpanded,
                            onDismissRequest = { whiteExpanded = false }
                        ) {
                            whitePlayers.forEach { player ->
                                DropdownMenuItem(
                                    text = { Text(player) },
                                    onClick = {
                                        selectedWhitePlayer = player
                                        whiteExpanded = false
                                        selectedBlackPlayer = null // Reset black if white changes
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Black Player Combo
                    var blackExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = blackExpanded,
                        onExpandedChange = { blackExpanded = !blackExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedBlackPlayer ?: "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(UiText.selectBlackPlayer(uiLanguage)) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = blackExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = blackExpanded,
                            onDismissRequest = { blackExpanded = false }
                        ) {
                            blackPlayers.forEach { player ->
                                DropdownMenuItem(
                                    text = { Text(player) },
                                    onClick = {
                                        selectedBlackPlayer = player
                                        blackExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    if (selectedWhitePlayer != null && selectedBlackPlayer != null) {
                        val filteredGames = offlineGames.filter { 
                            it.title.startsWith(selectedWhitePlayer!!) && it.title.contains(" vs $selectedBlackPlayer")
                        }
                        
                        if (filteredGames.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(UiText.selectGame(uiLanguage), style = MaterialTheme.typography.labelMedium)
                            LazyColumn(modifier = Modifier.heightIn(max = 200.dp)) {
                                items(filteredGames) { game ->
                                    ListItem(
                                        headlineContent = { Text(game.title) },
                                        supportingContent = { Text(UiText.movesCount(uiLanguage, game.moves.size)) },
                                        modifier = Modifier.clickable {
                                            selectedGameMoves = game.moves
                                            selectedGameTitle = game.title
                                            showOfflineGamesDialog = false
                                            showGuessOptionsDialog = true
                                        }
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(UiText.noGamesYet(uiLanguage), color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { 
                TextButton(onClick = { 
                    showOfflineGamesDialog = false
                    selectedWhitePlayer = null
                    selectedBlackPlayer = null
                }) { 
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

    if (showTeamsDialog) {
        TeamsDialog(
            uiLanguage = uiLanguage,
            myTeams = myTeams,
            publicTeams = publicTeams,
            isPremium = isPremiumUser,
            onDismiss = { showTeamsDialog = false },
            onCreateTeam = onCreateTeam,
            onJoinTeam = onJoinTeam,
            onLeaveTeam = onLeaveTeam,
            onInviteUser = onInviteUser,
            onOpenChat = { team ->
                val intent = Intent(context, org.sergiomc.chess.ChatActivity::class.java).apply {
                    putExtra(org.sergiomc.chess.ChatActivity.EXTRA_GAME_ID, team.id) // Team ID used as "gameId" for ChatActivity
                    putExtra(org.sergiomc.chess.ChatActivity.EXTRA_TEAM, "team") // Special flag for team chat
                    putExtra(org.sergiomc.chess.ChatActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                    putExtra(org.sergiomc.chess.ChatActivity.EXTRA_CURRENT_USER_NAME, username)
                }
                context.startActivity(intent)
            }
        )
    }
}

