@file:Suppress("ASSIGNED_BUT_NEVER_ACCESSED_VARIABLE", "UNUSED_CHANGED_VALUE", "UNUSED_VALUE", "UNUSED_ASSIGNMENT")

package org.sergiomc.chess.presentation.ui.screens

import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.StarRate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import org.sergiomc.chess.presentation.viewmodel.MainViewModel
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.navigationevent.NavigationEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.ChessActivity
import org.sergiomc.chess.UiText
import org.sergiomc.chess.data.PgnParser
import org.sergiomc.chess.domain.model.*
import org.sergiomc.chess.domain.usecase.ChessLogic
import org.sergiomc.chess.navigation.NavigationBus
import org.sergiomc.chess.navigation.NavigationBusEvent
import org.sergiomc.chess.presentation.ui.components.ChessBoard
import org.sergiomc.chess.presentation.ui.components.dialogs.BuyCoinsDialog
import org.sergiomc.chess.presentation.ui.components.dialogs.ChangePasswordDialog
import org.sergiomc.chess.presentation.ui.components.dialogs.CreateGameDialog
import org.sergiomc.chess.presentation.ui.components.dialogs.GuessOptionsDialog
import org.sergiomc.chess.presentation.ui.components.dialogs.HelpContent
import org.sergiomc.chess.presentation.ui.components.dialogs.HelpDialog
import org.sergiomc.chess.presentation.ui.components.dialogs.HelpIconButton
import org.sergiomc.chess.presentation.ui.components.dialogs.ManageUsersDialog
import org.sergiomc.chess.presentation.ui.components.dialogs.ModifyUserDialog
import org.sergiomc.chess.presentation.ui.components.dialogs.SettingsDialog
import org.sergiomc.chess.presentation.ui.components.dialogs.TeamsDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    username: String,
    userEmail: String,
    userId: String = "",
    initialName: String,
    initialLastName: String,
    initialLanguage: AppLanguage,
    uiLanguage: AppLanguage,
    isJoiningGame: Boolean,
    isUpdatingUser: Boolean,
    isChangingPassword: Boolean,
    userCoins: Int,
    modifier: Modifier = Modifier,
    teacherEmail: String?,
    coinMovements: List<CoinMovement> = emptyList(),
    isTempPremiumActive: Boolean = false,
    tempPremiumExpiryMs: Long = 0L,
    isCreatorUser: Boolean = false,
    isEloVisible: Boolean = false,
    isLoadingMyGames: Boolean,
    myGamesError: String?,
    myParticipatedGames: List<ParticipatedGameItem>,
    openGames: List<OpenGameItem>,
    isLoadingOpenGames: Boolean,
    onLoadGames: () -> Unit,
    onCreateGameClick: (String, Int, String?, String, Int?, String?, MoveSelectionMode, Int, Boolean, Boolean) -> Unit,
    onFindGameClick: (String, String) -> Unit,
    onUpdateUserClick: (String, String, AppLanguage, String?) -> Unit,
    onChangePasswordClick: (String, String, String) -> Unit,
    onFindTeacher: (String, (Boolean, String?, UserProfile?) -> Unit) -> Unit = { _, _ -> },
    onRemoveTeacher: () -> Unit = {},
    onLogoutClick: () -> Unit,
    onSwitchAccount: (String) -> Unit = {},
    savedAccounts: Set<String> = emptySet(),
    onUpdateLastLogin: () -> Unit = {},
    onDeleteGame: (String) -> Unit = {},
    onGetGameMembers: suspend (String) -> List<GameMemberItem> = { emptyList() },
    onWatchAdClick: () -> Unit = {},
    onBuyCoinsClick: (String) -> Unit = {},
    onUpgradeClick: () -> Unit = {},
    onActivateTempPremium: () -> Unit = {},
    // Team management
    myTeams: List<Team> = emptyList(),
    publicTeams: List<Team> = emptyList(),
    onCreateTeam: (String, Boolean) -> Unit = { _, _ -> },
    onJoinTeam: (Team) -> Unit = {},
    onLeaveTeam: (String) -> Unit = {},
    onDeleteTeam: (String) -> Unit = {},
    onInviteUser: (String, org.sergiomc.chess.domain.model.UserProfile) -> Unit = { _, _ -> },
    teamInvitations: List<Team> = emptyList(),
    sentInvitations: List<org.sergiomc.chess.domain.model.TeamInvitationSent> = emptyList(),
    onCancelInvitation: (String, String) -> Unit = { _, _ -> },
    getTeamMembers: (String) -> Flow<List<TeamMember>> = { emptyFlow() },
    getTeamRequests: (String) -> Flow<List<TeamRequest>> = { emptyFlow() },
    onRejectRequest: (String, String) -> Unit = { _, _ -> },
    getSavedGuessGame: () -> org.sergiomc.chess.domain.repository.SavedGuessGame? = { null },
    onClearSavedGuessGame: () -> Unit = {},
    getAllSavedGuessGames: () -> List<org.sergiomc.chess.domain.repository.SavedGuessGame> = { emptyList() },
    selectedGuessResult: GuessResult? = null,
    onGameTitleSelected: (String) -> Unit = {},
    allPlayedGuessGameIds: Set<String> = emptySet(),
    onLoadAllGuessResultIds: () -> Unit = {},
    allUsers: List<UserProfile> = emptyList(),
    onUpdateKnowQuestions: (String, Boolean) -> Unit = { _, _ -> },
    onUpdateAnswerQuestions: (String, Boolean) -> Unit = { _, _ -> },
    onAddCoinsToUser: (String) -> Unit = {},
    onSubtractCoins: (Int, String, () -> Unit) -> Unit = { _, _, _ -> },
    positions: List<ChessPosition> = emptyList(),
    isLoadingPositions: Boolean = false,
    positionResults: Map<String, PositionResult> = emptyMap(),
    selectedPositionCategory: String = "",
    selectedPositionSubcategory: String = "",
    selectedPositionId: String? = null,
    onSetSelectedPositionCategory: (String) -> Unit = {},
    onSetSelectedPositionSubcategory: (String) -> Unit = {},
    onSetSelectedPositionId: (String?) -> Unit = {}
) {
    val context = LocalContext.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    
    // UI States
    var showCreateGameDialog by remember { mutableStateOf(false) }
    var showJoinGameDialog by remember { mutableStateOf(false) }
    var showModifyUserDialog by remember { mutableStateOf(false) }
    var showBuyCoinsDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showTeamsDialog by remember { mutableStateOf(false) }
    var showManageUsersDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var selectedTabIndex by remember { mutableIntStateOf(0) }

    // PGN / Guess Mode state
    var parsedGames by remember { mutableStateOf<List<PgnGame>>(emptyList()) }
    var selectedGameMoves by remember { mutableStateOf<List<PgnMove>>(emptyList()) }
    var selectedGameTitle by remember { mutableStateOf("") }
    var guessModeOption by remember { mutableStateOf("both") }
    var showGuessOptionsDialog by remember { mutableStateOf(false) }
    var showContinueSavedGuessDialog by remember { mutableStateOf(false) }
    var savedGuessGameData by remember { mutableStateOf<org.sergiomc.chess.domain.repository.SavedGuessGame?>(null) }

    // Offline Games state
    var showOfflineGamesDialog by remember { mutableStateOf(false) }
    var offlineGames by remember { mutableStateOf<List<PgnGame>>(emptyList()) }
    var selectedWhitePlayer by remember { mutableStateOf<String?>(null) }
    var selectedBlackPlayer by remember { mutableStateOf<String?>(null) }

    // Positions mode state
    var showPositionsDialog by remember { mutableStateOf(false) }
    // Stories (modo historia) placeholder state
    var showStoriesDialog by remember { mutableStateOf(false) }

    // Escuchamos el bus
    LaunchedEffect(Unit) {
        NavigationBus.events.collect { event ->
            if (event == NavigationBusEvent.OPEN_POSITIONS) {
                showPositionsDialog = true
            }
        }
    }

    val pgnLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            try {
                context.contentResolver.openInputStream(it)?.use { inputStream ->
                    val reader = inputStream.bufferedReader()
                    val games = PgnParser().parse(reader)
                    if (games.size == 1) {
                        selectedGameMoves = games[0].moves
                        selectedGameTitle = games[0].title
                        selectedWhitePlayer = games[0].whitePlayer
                        selectedBlackPlayer = games[0].blackPlayer
                        showGuessOptionsDialog = true
                    } else if (games.isNotEmpty()) {
                        parsedGames = games
                        selectedTabIndex = 1
                        showOfflineGamesDialog = true
                    }
                }
            } catch (e: Exception) {
                Log.e("VoteChess", "Error parsing PGN", e)
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Box(modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)) {
                    Column {
                        Text(
                            text = "VoteChess",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = UiText.loggedUser(uiLanguage, username),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.MonetizationOn,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = UiText.coinsLabel(uiLanguage, userCoins),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "version: v.${org.sergiomc.chess.BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                }
                HorizontalDivider()
                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.Person, contentDescription = null) },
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
                    icon = { Icon(Icons.Default.MonetizationOn, contentDescription = null) },
                    label = { Text(UiText.buyCoins(uiLanguage)) },
                    selected = false,
                    onClick = {
                        scope.launch {
                            drawerState.close()
                            showBuyCoinsDialog = true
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
                if (isCreatorUser) {
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Default.SupervisorAccount, contentDescription = null) },
                        label = { Text(UiText.manageUsers(uiLanguage)) },
                        selected = false,
                        onClick = {
                            scope.launch {
                                drawerState.close()
                                showManageUsersDialog = true
                            }
                        }
                    )
                }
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
                if (isEloVisible) {
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Default.StarRate, contentDescription = null) },
                        label = { Text(UiText.eloTitle(uiLanguage)) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            val intent = Intent(context, org.sergiomc.chess.EloActivity::class.java).apply {
                                putExtra(org.sergiomc.chess.EloActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                            }
                            context.startActivity(intent)
                        }
                    )
                }
                NavigationDrawerItem(
                    icon = { Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null) },
                    label = { Text(UiText.messagesTitle(uiLanguage)) },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        val intent = Intent(context, org.sergiomc.chess.ChatActivity::class.java).apply {
                            putExtra(org.sergiomc.chess.ChatActivity.EXTRA_TEAM, "global")
                            putExtra(org.sergiomc.chess.ChatActivity.EXTRA_GAME_ID, "global")
                            putExtra(org.sergiomc.chess.ChatActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                            putExtra(org.sergiomc.chess.ChatActivity.EXTRA_CURRENT_USER_NAME, username)
                        }
                        context.startActivity(intent)
                    }
                )
                Spacer(modifier = Modifier.weight(1f))
                HorizontalDivider()
                NavigationDrawerItem(
                    icon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null) },
                    label = { Text(UiText.logout(uiLanguage)) },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        onLogoutClick()
                    }
                )
                
                // Account Switcher in Drawer
                if (savedAccounts.isNotEmpty()) {
                    Text(
                        text = if (uiLanguage == AppLanguage.Spanish) "Otras cuentas" else "Other accounts",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                    savedAccounts.forEach { accountEmail ->
                        if (accountEmail != userEmail) {
                            NavigationDrawerItem(
                                icon = { Icon(Icons.Default.Person, contentDescription = null) },
                                label = { Text(accountEmail) },
                                selected = false,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    onSwitchAccount(accountEmail)
                                }
                            )
                        }
                    }
                }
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
                        var showHelpDialog by remember { mutableStateOf(false) }
                        HelpIconButton(onClick = { showHelpDialog = true }, uiLanguage = uiLanguage)
                        if (showHelpDialog) {
                            HelpDialog(
                                title = HelpContent.homeTitle(uiLanguage),
                                sections = HelpContent.homeSections(uiLanguage),
                                onDismiss = { showHelpDialog = false }
                            )
                        }
                    }
                )
            },
            floatingActionButton = {
                Column(horizontalAlignment = Alignment.End) {
                    SmallFloatingActionButton(
                        onClick = { showPositionsDialog = true },
                        modifier = Modifier.padding(bottom = 8.dp),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Icon(Icons.Default.Extension, contentDescription = if (uiLanguage == AppLanguage.Spanish) "Posiciones" else "Positions")
                    }
                    SmallFloatingActionButton(
                        onClick = { 
                            showOfflineGamesDialog = true 
                        },
                        modifier = Modifier.padding(bottom = 8.dp),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Icon(Icons.Default.SportsEsports, contentDescription = UiText.guessMoves(uiLanguage))
                    }
                    // Stories mode button -> open StoriesActivity
                    SmallFloatingActionButton(
                        onClick = {
                            // Open a dedicated StoriesActivity that reads from Firestore
                            onUpdateLastLogin()
                            val intent = Intent(context, org.sergiomc.chess.StoriesActivity::class.java).apply {
                                putExtra(org.sergiomc.chess.StoriesActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                            }
                            context.startActivity(intent)
                        },
                        modifier = Modifier.padding(bottom = 8.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Icon(Icons.Default.FileOpen, contentDescription = if (uiLanguage == AppLanguage.Spanish) "Historias" else "Stories")
                    }
                    FloatingActionButton(onClick = { showCreateGameDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = UiText.createGame(uiLanguage))
                    }
                }
            }
        ) { padding ->
            Column(modifier = modifier
                .padding(padding)
                .fillMaxSize()) {
                // Main Content
                TabbedContent(
                    uiLanguage = uiLanguage,
                    myParticipatedGames = myParticipatedGames,
                    openGames = openGames,
                    isLoadingMyGames = isLoadingMyGames,
                    isLoadingOpenGames = isLoadingOpenGames,
                    myGamesError = myGamesError,
                    onGameClick = { gameId, title, team ->
                        onUpdateLastLogin()
                        val intent = Intent(context, ChessActivity::class.java).apply {
                            putExtra(ChessActivity.EXTRA_GAME_ID, gameId)
                            putExtra(ChessActivity.EXTRA_GAME_TITLE, title)
                            putExtra(ChessActivity.EXTRA_PLAYER_TEAM, team)
                            putExtra(ChessActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                        }
                        context.startActivity(intent)
                    },
                    onDeleteGame = onDeleteGame,
                    onGetGameMembers = onGetGameMembers,
                    onJoinGameClick = { gameCode, _, side ->
                        onUpdateLastLogin()
                        onFindGameClick(gameCode, side)
                    },
                    onFindGameByCodeClick = {
                        showJoinGameDialog = true
                    },
                    onUpdateLastLogin = onUpdateLastLogin,
                    onOpenMyGame = { gameId, team ->
                        onUpdateLastLogin()
                        val intent = Intent(context, ChessActivity::class.java).apply {
                            putExtra(ChessActivity.EXTRA_GAME_ID, gameId)
                            putExtra(ChessActivity.EXTRA_PLAYER_TEAM, team)
                            putExtra(ChessActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                        }
                        context.startActivity(intent)
                    }
                )
            }
        }
    }

    if (showOfflineGamesDialog) {
        AlertDialog(
            onDismissRequest = { showOfflineGamesDialog = false },
            title = { Text(UiText.guessMoves(uiLanguage)) },
            text = {
                Column {
                    TabRow(selectedTabIndex = selectedTabIndex) {
                        Tab(selected = selectedTabIndex == 0, onClick = {
                            selectedTabIndex = 0
                        }) {
                            Text(text = if (uiLanguage == AppLanguage.Spanish) "Predefinidas" else "Preloaded", modifier = Modifier.padding(16.dp))
                        }
                        Tab(selected = selectedTabIndex == 1, onClick = {
                            selectedTabIndex = 1
                        }) {
                            Text(text = if (uiLanguage == AppLanguage.Spanish) "Cargar PGN" else "Load PGN", modifier = Modifier.padding(16.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    if (selectedTabIndex == 0) {
                        // Preloaded games logic (Fischer / Nakamura)
                        var isPlayerExpanded by remember { mutableStateOf(false) }
                        var selectedPlayer by remember { mutableStateOf("") }
                        var gameNumberText by remember { mutableStateOf("1") }
                        var isLoadingOfflineGames by remember { mutableStateOf(false) }
                        var filterInProgress by remember { mutableStateOf(false) }
                        var isInProgressExpanded by remember { mutableStateOf(false) }
                        var selectedInProgressGame by remember { mutableStateOf<org.sergiomc.chess.domain.repository.SavedGuessGame?>(null) }

                        val allInProgressGames = remember(filterInProgress) {
                            if (filterInProgress) getAllSavedGuessGames() else emptyList()
                        }

                        val playerList = remember(isCreatorUser) {
                            buildList {
                                add("")
                                addAll(listOf("Alekhine", "Anand", "Capablanca", "Carlsen", "Caruana",
                                    "Firouza", "Fischer", "Morphy", "Nakamura", "Nimzowithsc", "PolgarJ"))
                                if (isCreatorUser) { add("sergioChess"); add("sergioLichess") }
                            }
                        }

                        // Infer player from a game title (for in-progress auto-load)
                        fun inferPlayer(title: String): String =
                            playerList.drop(1).firstOrNull { title.contains(it, ignoreCase = true) } ?: ""

                        LaunchedEffect(selectedPlayer) {
                            if (selectedPlayer.isNotEmpty()) {
                                isLoadingOfflineGames = true
                                offlineGames = emptyList()
                                onLoadAllGuessResultIds()
                                try {
                                    val games = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                        val fileName = "offline_games/$selectedPlayer.pgn"
                                        context.assets.open(fileName).use { inputStream ->
                                            val reader = inputStream.bufferedReader()
                                            // Parse only a few moves (e.g., 8) to detect openings and show result quickly
                                            PgnParser().parse(reader, skipMoves = false, maxMovesToParse = 8)
                                        }
                                    }
                                    offlineGames = games
                                } catch (e: Exception) {
                                    Log.e("VoteChess", "Error loading asset PGN", e)
                                    offlineGames = emptyList()
                                } finally {
                                    isLoadingOfflineGames = false
                                }
                            } else {
                                offlineGames = emptyList()
                            }
                        }

                        val selectedIdx = (gameNumberText.toIntOrNull() ?: 1).minus(1).coerceIn(0, (offlineGames.size - 1).coerceAtLeast(0))
                        val selectedAssetGame = if (offlineGames.isNotEmpty() && selectedIdx in offlineGames.indices) offlineGames[selectedIdx] else null

                        LaunchedEffect(selectedAssetGame?.title) {
                            onGameTitleSelected(selectedAssetGame?.title ?: "")
                        }

                        val savedGameForAsset = remember(selectedAssetGame?.title) {
                            selectedAssetGame?.title?.let { title ->
                                getSavedGuessGame()?.takeIf { it.gameId == title }
                            }
                        }

                        Column {
                            // "Filtrar en progreso" / "Ver todas" toggle button
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                OutlinedButton(
                                    onClick = {
                                        filterInProgress = !filterInProgress
                                        if (filterInProgress) {
                                            selectedInProgressGame = null
                                        }
                                    }
                                ) {
                                    Text(
                                        if (filterInProgress)
                                            (if (uiLanguage == AppLanguage.Spanish) "Ver todas" else "Show all")
                                        else
                                            (if (uiLanguage == AppLanguage.Spanish) "Filtrar en progreso" else "Filter in progress")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            if (filterInProgress) {
                                // Show in-progress games combo or message
                                if (allInProgressGames.isEmpty()) {
                                    Text(
                                        text = if (uiLanguage == AppLanguage.Spanish) "No hay partidas en progreso" else "No games in progress",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Text(
                                        if (uiLanguage == AppLanguage.Spanish) "Partidas en progreso" else "Games in progress",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Box(modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp)) {
                                        OutlinedCard(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { isInProgressExpanded = true }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(16.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = selectedInProgressGame?.gameId
                                                        ?: (if (uiLanguage == AppLanguage.Spanish) "Seleccione partida" else "Select game"),
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = isInProgressExpanded,
                                            onDismissRequest = { isInProgressExpanded = false },
                                            modifier = Modifier.fillMaxWidth(0.85f)
                                        ) {
                                            allInProgressGames.forEach { savedGame ->
                                                DropdownMenuItem(
                                                    text = { Text(savedGame.gameId, maxLines = 2) },
                                                    onClick = {
                                                        selectedInProgressGame = savedGame
                                                        isInProgressExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    // Load directly button for in-progress game
                                    val selInProgress = selectedInProgressGame
                                    if (selInProgress != null) {
                                        val modeText = when (selInProgress.guessModeOption) {
                                            "white" -> if (uiLanguage == AppLanguage.Spanish) "Blancas" else "White"
                                            "black" -> if (uiLanguage == AppLanguage.Spanish) "Negras" else "Black"
                                            else -> if (uiLanguage == AppLanguage.Spanish) "Ambas" else "Both"
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            "▶ ${modeText} · ${if (uiLanguage == AppLanguage.Spanish) "movimiento" else "move"} ${selInProgress.moveIndex}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Button(
                                            onClick = {
                                                scope.launch {
                                                    isLoadingOfflineGames = true
                                                    val inferredPlayer = inferPlayer(selInProgress.gameId)
                                                    val fullGame = if (inferredPlayer.isNotEmpty()) {
                                                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                            try {
                                                                val fileName = "offline_games/$inferredPlayer.pgn"
                                                                context.assets.open(fileName).use { inputStream ->
                                                                    PgnParser().parse(inputStream.bufferedReader()).find { it.title == selInProgress.gameId }
                                                                }
                                                            } catch (e: Exception) { null }
                                                        }
                                                    } else null
                                                    isLoadingOfflineGames = false
                                                    if (fullGame != null) {
                                                        selectedGameMoves = fullGame.moves
                                                        selectedGameTitle = fullGame.title
                                                        selectedWhitePlayer = fullGame.whitePlayer
                                                        selectedBlackPlayer = fullGame.blackPlayer
                                                        showOfflineGamesDialog = false
                                                        // The game is in progress - go directly to continue dialog
                                                        savedGuessGameData = selInProgress
                                                        showContinueSavedGuessDialog = true
                                                    }
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            enabled = !isLoadingOfflineGames
                                        ) {
                                            if (isLoadingOfflineGames) {
                                                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                                            } else {
                                                Text(if (uiLanguage == AppLanguage.Spanish) "Continuar" else "Continue")
                                            }
                                        }
                                    }
                                }
                            } else {
                            // Normal: show player dropdown
                            Text(if (uiLanguage == AppLanguage.Spanish) "Selecciona Jugador" else "Select Player", style = MaterialTheme.typography.labelMedium)
                            Box(modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)) {
                                OutlinedCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { isPlayerExpanded = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = if (selectedPlayer.isEmpty()) (if (uiLanguage == AppLanguage.Spanish) "Seleccione jugador" else "Select player") else selectedPlayer)
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                    }
                                }
                                DropdownMenu(
                                    expanded = isPlayerExpanded,
                                    onDismissRequest = { isPlayerExpanded = false },
                                    modifier = Modifier.fillMaxWidth(0.8f)
                                ) {
                                    playerList.forEach { player ->
                                        DropdownMenuItem(
                                            text = { Text(if (player.isEmpty()) (if (uiLanguage == AppLanguage.Spanish) "Seleccione jugador" else "Select player") else player) },
                                            onClick = {
                                                selectedPlayer = player
                                                isPlayerExpanded = false
                                                gameNumberText = "1"
                                            }
                                        )
                                    }
                                }
                            }

                            if (isLoadingOfflineGames) {
                                Box(modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            } else if (selectedPlayer.isNotEmpty() && offlineGames.isNotEmpty()) {
                                Text(
                                    text = if (uiLanguage == AppLanguage.Spanish)
                                        "Partidas encontradas: ${offlineGames.size}"
                                    else
                                        "Games found: ${offlineGames.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                val playedCount = offlineGames.count { it.title in allPlayedGuessGameIds }
                                Text(
                                    text = if (uiLanguage == AppLanguage.Spanish)
                                        "Partidas jugadas: $playedCount"
                                    else
                                        "Games played: $playedCount",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )

                                Spacer(modifier = Modifier.height(16.dp))
                                
                                OutlinedTextField(
                                    value = gameNumberText,
                                    onValueChange = { 
                                        if (it.isEmpty() || it.all { char -> char.isDigit() }) {
                                            gameNumberText = it
                                        }
                                    },
                                    label = { Text(if (uiLanguage == AppLanguage.Spanish) "Número de partida" else "Game number") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                
                                Spacer(modifier = Modifier.height(8.dp))
                                
                                Text(
                                    text = selectedAssetGame?.title ?: (if (uiLanguage == AppLanguage.Spanish) "Partida no encontrada" else "Game not found"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedAssetGame != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                    minLines = 2
                                 )

                                // Show game result and opening (if available) under the title
                                selectedAssetGame?.let { game ->
                                    val openingInfo = remember(game.moves) {
                                        if (game.moves.isNotEmpty()) org.sergiomc.chess.domain.analysis.OpeningDetector.detectOpening(game.moves.map { it.san }, uiLanguage)
                                        else null
                                    }
                                    val resultLabel = game.result?.let { res ->
                                        UiText.guessModeResult(uiLanguage, res)
                                    }

                                    // Show result on the first line (if any) and opening on the second.
                                    // If opening detection fails, show a localized "unknown opening" message on the second line.
                                    if (!resultLabel.isNullOrBlank() || game.moves.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            // First line: result (if any)
                                            resultLabel?.let { rl ->
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = rl,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }

                                            // Second line: opening or fallback text
                                            Spacer(modifier = Modifier.height(2.dp))
                                            val openingText = openingInfo ?: if (uiLanguage == AppLanguage.Spanish) "Apertura desconocida" else "Unknown opening"
                                            Text(
                                                text = openingText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(start = if (resultLabel != null) 20.dp else 0.dp)
                                            )
                                        }
                                    }
                                }
                             }

                             if (selectedAssetGame != null && (savedGameForAsset != null || selectedGuessResult != null)) {
                                 Spacer(modifier = Modifier.height(8.dp))
                                 androidx.compose.material3.Card(
                                     modifier = Modifier.fillMaxWidth(),
                                     colors = CardDefaults.cardColors(
                                         containerColor = MaterialTheme.colorScheme.surfaceVariant
                                     )
                                 ) {
                                     Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                         if (savedGameForAsset != null) {
                                             val modeText = when (savedGameForAsset.guessModeOption) {
                                                 "white" -> if (uiLanguage == AppLanguage.Spanish) "Blancas" else "White"
                                                 "black" -> if (uiLanguage == AppLanguage.Spanish) "Negras" else "Black"
                                                 else -> if (uiLanguage == AppLanguage.Spanish) "Ambas" else "Both"
                                             }
                                             Text(
                                                 text = if (uiLanguage == AppLanguage.Spanish)
                                                     "▶ En progreso · ${modeText} · movimiento ${savedGameForAsset.moveIndex}"
                                                 else
                                                     "▶ In progress · ${modeText} · move ${savedGameForAsset.moveIndex}",
                                                 style = MaterialTheme.typography.bodySmall,
                                                 color = MaterialTheme.colorScheme.primary
                                             )
                                         }
                                         if (selectedGuessResult != null && (selectedGuessResult.totalMovesWhite > 0 || selectedGuessResult.totalMovesBlack > 0 || selectedGuessResult.totalMovesBoth > 0)) {
                                             if (savedGameForAsset != null) Spacer(modifier = Modifier.height(4.dp))
                                             Text(
                                                 text = if (uiLanguage == AppLanguage.Spanish) "Resultados anteriores:" else "Previous results:",
                                                 style = MaterialTheme.typography.labelSmall,
                                                 color = MaterialTheme.colorScheme.onSurfaceVariant
                                             )
                                             val parts = buildList<String> {
                                                 if (selectedGuessResult.totalMovesWhite > 0)
                                                     add("${if (uiLanguage == AppLanguage.Spanish) "Blancas" else "White"}: ${selectedGuessResult.correctWhite}/${selectedGuessResult.totalMovesWhite}")
                                                 if (selectedGuessResult.totalMovesBlack > 0)
                                                     add("${if (uiLanguage == AppLanguage.Spanish) "Negras" else "Black"}: ${selectedGuessResult.correctBlack}/${selectedGuessResult.totalMovesBlack}")
                                                 if (selectedGuessResult.totalMovesBoth > 0)
                                                     add("${if (uiLanguage == AppLanguage.Spanish) "Ambas" else "Both"}: ${selectedGuessResult.correctBoth}/${selectedGuessResult.totalMovesBoth}")
                                             }
                                             Text(
                                                 text = parts.joinToString("  ·  "),
                                                 style = MaterialTheme.typography.bodySmall,
                                                 color = MaterialTheme.colorScheme.onSurfaceVariant
                                             )
                                         }
                                     }
                                 }
                             }

                             Spacer(modifier = Modifier.height(16.dp))
                             Button(
                                onClick = {
                                    selectedAssetGame?.let { gamePreview ->
                                        scope.launch {
                                            isLoadingOfflineGames = true
                                            val fullGame = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                try {
                                                    val fileName = "offline_games/$selectedPlayer.pgn"
                                                    context.assets.open(fileName).use { inputStream ->
                                                        val reader = inputStream.bufferedReader()
                                                        // Buscamos la partida específica por índice para cargar sus movimientos
                                                        val games = PgnParser().parse(reader)
                                                        if (selectedIdx in games.indices) games[selectedIdx] else null
                                                    }
                                                } catch (e: Exception) {
                                                    null
                                                }
                                            }
                                            
                                            isLoadingOfflineGames = false
                                            if (fullGame != null) {
                                                selectedGameMoves = fullGame.moves
                                                selectedGameTitle = fullGame.title
                                                selectedWhitePlayer = fullGame.whitePlayer
                                                selectedBlackPlayer = fullGame.blackPlayer
                                                showOfflineGamesDialog = false
                                                
                                                val saved = getSavedGuessGame()
                                                if (saved != null && saved.gameId == selectedGameTitle) {
                                                    savedGuessGameData = saved
                                                    showContinueSavedGuessDialog = true
                                                } else {
                                                    showGuessOptionsDialog = true
                                                }
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = selectedAssetGame != null && !isLoadingOfflineGames
                            ) {
                                if (isLoadingOfflineGames) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                                } else {
                                    Text(UiText.play(uiLanguage))
                                }
                            }
                            } // end else (normal mode)
                        }
                    } else {
                        // PGN File logic
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)) {
                            if (parsedGames.isNotEmpty()) {
                                var isListExpanded by remember { mutableStateOf(false) }
                                var selectedPgnGame by remember { mutableStateOf<PgnGame?>(null) }

                                LaunchedEffect(selectedPgnGame?.title) {
                                    onGameTitleSelected(selectedPgnGame?.title ?: "")
                                }

                                val savedGameForPgn = remember(selectedPgnGame?.title) {
                                    selectedPgnGame?.title?.let { title ->
                                        getSavedGuessGame()?.takeIf { it.gameId == title }
                                    }
                                }

                                Text(UiText.selectGame(uiLanguage), style = MaterialTheme.typography.labelMedium)
                                Box(modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)) {
                                    OutlinedCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { isListExpanded = true }
                                    ) {
                                        Text(
                                            text = selectedPgnGame?.title ?: UiText.selectGame(uiLanguage),
                                            modifier = Modifier.padding(16.dp)
                                        )
                                        // Show result and opening for the selected PGN file entry
                                        selectedPgnGame?.let { game ->
                                            val openingInfo = remember(game.moves) {
                                                if (game.moves.isNotEmpty()) org.sergiomc.chess.domain.analysis.OpeningDetector.detectOpening(game.moves.map { it.san }, uiLanguage)
                                                else null
                                            }
                                            val resultLabel = game.result?.let { res -> UiText.guessModeResult(uiLanguage, res) }
                                            // Show result on the first line (if any) and opening on the second.
                                            // If opening detection fails, show a localized "unknown opening" message on the second line.
                                            if (!resultLabel.isNullOrBlank() || game.moves.isNotEmpty()) {
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Column(modifier = Modifier.fillMaxWidth()) {
                                                    // First line: result (if any)
                                                    resultLabel?.let { rl ->
                                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp)) {
                                                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Text(
                                                                text = rl,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }

                                                    // Second line: opening or fallback text
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    val openingText = openingInfo ?: if (uiLanguage == AppLanguage.Spanish) "Apertura desconocida" else "Unknown opening"
                                                    Text(
                                                        text = openingText,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(start = if (resultLabel != null) 36.dp else 16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = isListExpanded,
                                        onDismissRequest = { isListExpanded = false },
                                        modifier = Modifier.fillMaxWidth(0.8f)
                                    ) {
                                        parsedGames.forEach { game ->
                                            DropdownMenuItem(
                                                text = { Text(game.title) },
                                                onClick = {
                                                    selectedPgnGame = game
                                                    isListExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                if (selectedPgnGame != null && (savedGameForPgn != null || selectedGuessResult != null)) {
                                    androidx.compose.material3.Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                                        )
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                            if (savedGameForPgn != null) {
                                                val modeText = when (savedGameForPgn.guessModeOption) {
                                                    "white" -> if (uiLanguage == AppLanguage.Spanish) "Blancas" else "White"
                                                    "black" -> if (uiLanguage == AppLanguage.Spanish) "Negras" else "Black"
                                                    else -> if (uiLanguage == AppLanguage.Spanish) "Ambas" else "Both"
                                                }
                                                Text(
                                                    text = if (uiLanguage == AppLanguage.Spanish)
                                                        "▶ En progreso · ${modeText} · movimiento ${savedGameForPgn.moveIndex}"
                                                    else
                                                        "▶ In progress · ${modeText} · move ${savedGameForPgn.moveIndex}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            if (selectedGuessResult != null && (selectedGuessResult.totalMovesWhite > 0 || selectedGuessResult.totalMovesBlack > 0 || selectedGuessResult.totalMovesBoth > 0)) {
                                                if (savedGameForPgn != null) Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = if (uiLanguage == AppLanguage.Spanish) "Resultados anteriores:" else "Previous results:",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                val parts = buildList<String> {
                                                    if (selectedGuessResult.totalMovesWhite > 0)
                                                        add("${if (uiLanguage == AppLanguage.Spanish) "Blancas" else "White"}: ${selectedGuessResult.correctWhite}/${selectedGuessResult.totalMovesWhite}")
                                                    if (selectedGuessResult.totalMovesBlack > 0)
                                                        add("${if (uiLanguage == AppLanguage.Spanish) "Negras" else "Black"}: ${selectedGuessResult.correctBlack}/${selectedGuessResult.totalMovesBlack}")
                                                    if (selectedGuessResult.totalMovesBoth > 0)
                                                        add("${if (uiLanguage == AppLanguage.Spanish) "Ambas" else "Both"}: ${selectedGuessResult.correctBoth}/${selectedGuessResult.totalMovesBoth}")
                                                }
                                                Text(
                                                    text = parts.joinToString("  ·  "),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            selectedPgnGame?.let { game ->
                                                selectedGameMoves = game.moves
                                                selectedGameTitle = game.title
                                                selectedWhitePlayer = game.whitePlayer
                                                selectedBlackPlayer = game.blackPlayer
                                                showOfflineGamesDialog = false
                                                
                                                val saved = getSavedGuessGame()
                                                if (saved != null && saved.gameId == selectedGameTitle) {
                                                    savedGuessGameData = saved
                                                    showContinueSavedGuessDialog = true
                                                } else {
                                                    showGuessOptionsDialog = true
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        enabled = selectedPgnGame != null
                                    ) {
                                        Text(UiText.play(uiLanguage))
                                    }
                                    TextButton(onClick = { 
                                        parsedGames = emptyList()
                                        selectedPgnGame = null
                                    }) {
                                        Text(if (uiLanguage == AppLanguage.Spanish) "Limpiar" else "Clear")
                                    }
                                }
                            } else {
                                Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(UiText.guessMovesDesc(uiLanguage))
                                Spacer(modifier = Modifier.height(24.dp))
                                Button(onClick = {
                                    pgnLauncher.launch("*/*")
                                }) {
                                    Text(UiText.uploadPgn(uiLanguage))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { 
                TextButton(onClick = { 
                    showOfflineGamesDialog = false
                }) { 
                    Text(UiText.cancel(uiLanguage)) 
                } 
            }
        )
    }

    if (showGuessOptionsDialog) {
        GuessOptionsDialog(
            whiteName = selectedWhitePlayer,
            blackName = selectedBlackPlayer,
            uiLanguage = uiLanguage,
            userCoins = userCoins,
            onWatchAd = onWatchAdClick,
            onConfirmAction = onSubtractCoins,
            onGuessWhite = {
                guessModeOption = "white"
                showGuessOptionsDialog = false
                val intent = Intent(context, ChessActivity::class.java).apply {
                    putExtra(ChessActivity.EXTRA_IS_GUESS_MODE, true)
                    putExtra(ChessActivity.EXTRA_PGN_MOVES, ArrayList(selectedGameMoves))
                    putExtra(ChessActivity.EXTRA_GUESS_MODE_OPTION, guessModeOption)
                    putExtra(ChessActivity.EXTRA_GAME_TITLE, selectedGameTitle)
                    putExtra(ChessActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                    putExtra(ChessActivity.EXTRA_IS_PREMIUM, isTempPremiumActive || isCreatorUser)
                }
                context.startActivity(intent)
            },
            onGuessBlack = {
                guessModeOption = "black"
                showGuessOptionsDialog = false
                val intent = Intent(context, ChessActivity::class.java).apply {
                    putExtra(ChessActivity.EXTRA_IS_GUESS_MODE, true)
                    putExtra(ChessActivity.EXTRA_PGN_MOVES, ArrayList(selectedGameMoves))
                    putExtra(ChessActivity.EXTRA_GUESS_MODE_OPTION, guessModeOption)
                    putExtra(ChessActivity.EXTRA_GAME_TITLE, selectedGameTitle)
                    putExtra(ChessActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                    putExtra(ChessActivity.EXTRA_IS_PREMIUM, isTempPremiumActive || isCreatorUser)
                }
                context.startActivity(intent)
            },
            onGuessBoth = {
                guessModeOption = "both"
                showGuessOptionsDialog = false
                val intent = Intent(context, ChessActivity::class.java).apply {
                    putExtra(ChessActivity.EXTRA_IS_GUESS_MODE, true)
                    putExtra(ChessActivity.EXTRA_PGN_MOVES, ArrayList(selectedGameMoves))
                    putExtra(ChessActivity.EXTRA_GUESS_MODE_OPTION, guessModeOption)
                    putExtra(ChessActivity.EXTRA_GAME_TITLE, selectedGameTitle)
                    putExtra(ChessActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                    putExtra(ChessActivity.EXTRA_IS_PREMIUM, isTempPremiumActive || isCreatorUser)
                }
                context.startActivity(intent)
            },
            onDismiss = { showGuessOptionsDialog = false }
        )
    }

    if (showContinueSavedGuessDialog) {
        AlertDialog(
            onDismissRequest = { showContinueSavedGuessDialog = false },
            title = { Text(if (uiLanguage == AppLanguage.Spanish) "¿Continuar partida?" else "Continue game?") },
            text = { 
                Text(
                    if (uiLanguage == AppLanguage.Spanish) 
                        "Tienes una partida guardada de \"${savedGuessGameData?.gameId}\". ¿Quieres continuar desde el movimiento ${savedGuessGameData?.moveIndex}?" 
                    else 
                        "You have a saved game for \"${savedGuessGameData?.gameId}\". Do you want to continue from move ${savedGuessGameData?.moveIndex}?"
                ) 
            },
            confirmButton = {
                Button(onClick = {
                    showContinueSavedGuessDialog = false
                    // Start game with saved data (ViewModel will handle it if it finds it in settings)
                    val intent = Intent(context, ChessActivity::class.java).apply {
                        putExtra(ChessActivity.EXTRA_IS_GUESS_MODE, true)
                        putExtra(ChessActivity.EXTRA_PGN_MOVES, ArrayList(selectedGameMoves))
                        putExtra(ChessActivity.EXTRA_GUESS_MODE_OPTION, savedGuessGameData?.guessModeOption ?: "both")
                        putExtra(ChessActivity.EXTRA_GAME_TITLE, selectedGameTitle)
                        putExtra(ChessActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                        putExtra(ChessActivity.EXTRA_IS_PREMIUM, isTempPremiumActive || isCreatorUser)
                    }
                    context.startActivity(intent)
                }) {
                    Text(if (uiLanguage == AppLanguage.Spanish) "Sí, continuar" else "Yes, continue")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showContinueSavedGuessDialog = false
                    onClearSavedGuessGame()
                    showGuessOptionsDialog = true
                }) {
                    Text(if (uiLanguage == AppLanguage.Spanish) "No, empezar nueva" else "No, start new")
                }
            }
        )
    }


    if (showCreateGameDialog) {
        CreateGameDialog(
            uiLanguage = uiLanguage,
            userCoins = userCoins,
            onWatchAd = onWatchAdClick,
            onBuyCoins = { onBuyCoinsClick("coins_pack_small") }, // Example pack ID
            myTeams = myTeams,
            onDismiss = { showCreateGameDialog = false },
            onConfirm = { name, dur, botTeam, side, level, teamId, mode, maxMoves, ntl, blindMode ->
                // Log the chosen blindMode immediately to help debugging
                android.util.Log.d("HomeScreen", "CreateGame dialog confirmed: name=$name blindMode=$blindMode")
                // Forward blindMode to the HomeScreen callback so it reaches the ViewModel/repository
                onCreateGameClick(name, dur, botTeam, side, level, teamId, mode, maxMoves, ntl, blindMode)
                showCreateGameDialog = false
            },
            onFreePlay = {
                // Open ChessActivity in Free Play mode (local sandbox)
                showCreateGameDialog = false
                onUpdateLastLogin()
                val intent = Intent(context, ChessActivity::class.java).apply {
                    putExtra(ChessActivity.EXTRA_IS_FREE_MODE, true)
                    putExtra(ChessActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                    putExtra(ChessActivity.EXTRA_IS_PREMIUM, isTempPremiumActive || isCreatorUser)
                }
                context.startActivity(intent)
            }
        )
    }

    // Stories placeholder dialog
    if (showStoriesDialog) {
        AlertDialog(
            onDismissRequest = { showStoriesDialog = false },
            title = { Text(if (uiLanguage == AppLanguage.Spanish) "Historias" else "Stories") },
            text = { Text("Pantalla historias en desarrollo") },
            confirmButton = {
                Button(onClick = { showStoriesDialog = false }) {
                    Text(if (uiLanguage == AppLanguage.Spanish) "OK" else "OK")
                }
            },
            dismissButton = {}
        )
    }

    if (showPositionsDialog) {
        val selectedCategory = selectedPositionCategory
        val selectedSubcategory = selectedPositionSubcategory
        val selectedPosition = remember(positions, selectedPositionId) {
            positions.find { it.id == selectedPositionId }
        }
        var showLevelDialog by remember { mutableStateOf(false) }

        var categoryExpanded by remember { mutableStateOf(false) }
        var subcategoryExpanded by remember { mutableStateOf(false) }
        var positionExpanded by remember { mutableStateOf(false) }
        var showOnlyNew by remember { mutableStateOf(false) }
        var selectedGameType by remember { mutableStateOf("normal") }  // "normal" | "chess960"
        var categoryFilter by remember { mutableStateOf("") }
        var subcategoryFilter by remember { mutableStateOf("") }
        var positionFilter by remember { mutableStateOf("") }
        // "both" player flow
        var showChooseColorDialog by remember { mutableStateOf(false) }
        var capturedBotLevel by remember { mutableIntStateOf(3) }
        LaunchedEffect(categoryExpanded) { if (categoryExpanded) categoryFilter = "" }
        LaunchedEffect(subcategoryExpanded) { if (subcategoryExpanded) subcategoryFilter = "" }
        LaunchedEffect(positionExpanded) { if (positionExpanded) positionFilter = "" }

        val basePositions = remember(positions, positionResults, showOnlyNew) {
            if (showOnlyNew) positions.filter { !positionResults.containsKey(it.id) }
            else positions
        }
        fun nameSortKey(name: String): String {
            val t = name.trim()
            return if (t.isNotEmpty() && t.all { it.isDigit() }) t.padStart(8, '0') else t.lowercase()
        }
        val categories = remember(basePositions) {
            basePositions.map { it.category }.filter { it.isNotBlank() }.distinct()
                .sortedBy { nameSortKey(it) }
        }
        val subcategories = remember(basePositions, selectedCategory) {
            basePositions.filter { it.category == selectedCategory }
                .map { it.subcategory }.filter { it.isNotBlank() }.distinct()
                .sortedBy { nameSortKey(it) }
        }
        val filteredPositions = remember(basePositions, selectedCategory, selectedSubcategory) {
            basePositions
                .filter { it.category == selectedCategory && it.subcategory == selectedSubcategory }
                .sortedBy { nameSortKey(it.name) }
        }
        val previewBoard = remember(selectedPosition) {
            selectedPosition?.fen?.let { ChessLogic.boardFromFen(it) }
        }

        Dialog(onDismissRequest = { showPositionsDialog = false }) {
            Surface(
                shape = MaterialTheme.shapes.large,
                tonalElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    // Title
                    Text(
                        text = if (uiLanguage == AppLanguage.Spanish) "Posiciones Predeterminadas" else "Predefined Positions",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    if (isLoadingPositions) {
                        Box(modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else if (positions.isEmpty()) {
                        Text(
                            text = if (uiLanguage == AppLanguage.Spanish) "No hay posiciones disponibles." else "No positions available.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        // ── Show only new / Show all toggle ────────────────────────
                        OutlinedButton(
                            onClick = { showOnlyNew = !showOnlyNew },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (!showOnlyNew)
                                    if (uiLanguage == AppLanguage.Spanish) "Ver solo nuevas" else "Show only new"
                                else
                                    if (uiLanguage == AppLanguage.Spanish) "Ver todas las posiciones" else "Show all positions"
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        if (showOnlyNew && basePositions.isEmpty()) {
                            Text(
                                text = if (uiLanguage == AppLanguage.Spanish) "Ninguna posición por resolver" else "No positions left to solve",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {

                        // ── Category combo ─────────────────────────────────────
                        Text(
                            text = if (uiLanguage == AppLanguage.Spanish) "Categoría" else "Category",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Box(modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)) {
                            OutlinedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { categoryExpanded = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                     Text(
                                        text = selectedCategory.ifBlank {
                                            if (uiLanguage == AppLanguage.Spanish) "Selecciona categoría" else "Select category"
                                        }.uppercase(),
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                }
                            }
                            DropdownMenu(
                                expanded = categoryExpanded,
                                onDismissRequest = { categoryExpanded = false; categoryFilter = "" },
                                modifier = Modifier.fillMaxWidth(0.85f)
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                    OutlinedTextField(
                                        value = categoryFilter,
                                        onValueChange = { categoryFilter = it },
                                        placeholder = { Text(if (uiLanguage == AppLanguage.Spanish) "Filtrar..." else "Filter...") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                val visibleCats = if (categoryFilter.isBlank()) categories
                                    else categories.filter { it.contains(categoryFilter.trim(), ignoreCase = true) }
                                visibleCats.forEach { cat ->
                                    DropdownMenuItem(
                                        text = { Text(cat.uppercase()) },
                                        onClick = {
                                            onSetSelectedPositionCategory(cat)
                                            onSetSelectedPositionSubcategory("")
                                            onSetSelectedPositionId(null)
                                            categoryExpanded = false
                                            categoryFilter = ""
                                        }
                                    )
                                }
                            }
                        }

                        // ── Subcategory combo ───────────────────────────────────
                        if (selectedCategory.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (uiLanguage == AppLanguage.Spanish) "Subcategoría" else "Subcategory",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Box(modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)) {
                                OutlinedCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { subcategoryExpanded = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = selectedSubcategory.ifBlank {
                                                if (uiLanguage == AppLanguage.Spanish) "Selecciona subcategoría" else "Select subcategory"
                                            }.uppercase(),
                                            modifier = Modifier.weight(1f),
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                    }
                                }
                                DropdownMenu(
                                    expanded = subcategoryExpanded,
                                    onDismissRequest = { subcategoryExpanded = false; subcategoryFilter = "" },
                                    modifier = Modifier.fillMaxWidth(0.85f)
                                ) {
                                    Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                        OutlinedTextField(
                                            value = subcategoryFilter,
                                            onValueChange = { subcategoryFilter = it },
                                            placeholder = { Text(if (uiLanguage == AppLanguage.Spanish) "Filtrar..." else "Filter...") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    val visibleSubs = if (subcategoryFilter.isBlank()) subcategories
                                        else subcategories.filter { it.contains(subcategoryFilter.trim(), ignoreCase = true) }
                                    visibleSubs.forEach { sub ->
                                        DropdownMenuItem(
                                            text = { Text(sub.uppercase()) },
                                            onClick = {
                                                onSetSelectedPositionSubcategory(sub)
                                                onSetSelectedPositionId(null)
                                                subcategoryExpanded = false
                                                subcategoryFilter = ""
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // ── Position name combo ─────────────────────────────────
                        if (selectedSubcategory.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (uiLanguage == AppLanguage.Spanish) "Posición" else "Position",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Box(modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)) {
                                OutlinedCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { positionExpanded = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = (selectedPosition?.name ?: run {
                                                if (uiLanguage == AppLanguage.Spanish) "Selecciona posición" else "Select position"
                                            }).uppercase(),
                                            modifier = Modifier.weight(1f),
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        if (selectedPosition != null && positionResults.containsKey(selectedPosition!!.id)) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = if (uiLanguage == AppLanguage.Spanish) "Resuelta" else "Solved",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(end = 4.dp)
                                            )
                                        }
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                    }
                                }
                                DropdownMenu(
                                    expanded = positionExpanded,
                                    onDismissRequest = { positionExpanded = false; positionFilter = "" },
                                    modifier = Modifier.fillMaxWidth(0.85f)
                                ) {
                                    Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                        OutlinedTextField(
                                            value = positionFilter,
                                            onValueChange = { positionFilter = it },
                                            placeholder = { Text(if (uiLanguage == AppLanguage.Spanish) "Filtrar..." else "Filter...") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    val visiblePositions = if (positionFilter.isBlank()) filteredPositions.take(10)
                                        else filteredPositions.filter { it.name.contains(positionFilter.trim(), ignoreCase = true) }.take(10)
                                    visiblePositions.forEach { pos ->
                                        val isSolved = positionResults.containsKey(pos.id)
                                        DropdownMenuItem(
                                            text = {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                     Text(pos.name.uppercase(), modifier = Modifier.weight(1f))
                                                    if (isSolved) {
                                                        Icon(
                                                            imageVector = Icons.Default.CheckCircle,
                                                            contentDescription = if (uiLanguage == AppLanguage.Spanish) "Resuelta" else "Solved",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.padding(start = 4.dp)
                                                        )
                                                    }
                                                }
                                            },
                                            onClick = {
                                                onSetSelectedPositionId(pos.id)
                                                positionExpanded = false
                                                positionFilter = ""
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // ── Game type combo ────────────────────────────────────
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (uiLanguage == AppLanguage.Spanish) "Tipo de partida" else "Game type",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "normal" to if (uiLanguage == AppLanguage.Spanish) "Ajedrez Normal" else "Normal Chess",
                                "chess960" to "Chess960"
                            ).forEach { (key, label) ->
                                val selected = selectedGameType == key
                                OutlinedButton(
                                    onClick = { selectedGameType = key },
                                    modifier = Modifier.weight(1f),
                                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                                         else androidx.compose.ui.graphics.Color.Transparent
                                    ),
                                    border = androidx.compose.foundation.BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outline
                                    )
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        // ── Position preview ────────────────────────────────────
                        if (selectedPosition != null && previewBoard != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider()
                            Spacer(modifier = Modifier.height(10.dp))

                            // Description
                            if (selectedPosition!!.description.isNotBlank()) {
                                Text(
                                    text = selectedPosition!!.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                             // Color badge
                            val colorLabel = when (selectedPosition!!.player) {
                                "white" -> if (uiLanguage == AppLanguage.Spanish) "Juegas con Blancas ♔" else "You play White ♔"
                                "black" -> if (uiLanguage == AppLanguage.Spanish) "Juegas con Negras ♚" else "You play Black ♚"
                                else    -> if (uiLanguage == AppLanguage.Spanish) "Juegas con lo que quieras ♔♚" else "Play as you wish ♔♚"
                            }
                            Text(
                                text = colorLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = when (selectedPosition!!.player) {
                                    "white" -> MaterialTheme.colorScheme.primary
                                    "black" -> MaterialTheme.colorScheme.secondary
                                    else    -> MaterialTheme.colorScheme.tertiary
                                }
                            )
                            Spacer(modifier = Modifier.height(4.dp))

                            // Best result badge
                            val bestResult = positionResults[selectedPosition!!.id]
                            if (bestResult != null) {
                                val resultColor = when (bestResult.result) {
                                    "win"  -> MaterialTheme.colorScheme.primary
                                    "loss" -> MaterialTheme.colorScheme.error
                                    else   -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                val resultHeader = if (uiLanguage == AppLanguage.Spanish)
                                    when (bestResult.result) {
                                        "win"  -> "🏆 Mejor resultado:"
                                        "loss" -> "❌ Mejor resultado:"
                                        else   -> "🤝 Mejor resultado:"
                                    }
                                else when (bestResult.result) {
                                    "win"  -> "🏆 Best result:"
                                    "loss" -> "❌ Best result:"
                                    else   -> "🤝 Best result:"
                                }
                                val resultDetail = when (bestResult.result) {
                                    "win"  -> if (uiLanguage == AppLanguage.Spanish) {
                                        val jugada = if (bestResult.moves == 1) "jugada" else "jugadas"
                                        "Victoria en ${bestResult.moves} $jugada"
                                    } else {
                                        val move = if (bestResult.moves == 1) "move" else "moves"
                                        "Win in ${bestResult.moves} $move"
                                    }
                                    "loss" -> if (uiLanguage == AppLanguage.Spanish) "Derrota" else "Loss"
                                    else   -> if (uiLanguage == AppLanguage.Spanish) "Tablas" else "Draw"
                                }
                                val levelLine = if (uiLanguage == AppLanguage.Spanish)
                                    "Stockfish Nivel ${bestResult.botLevel}"
                                else "Stockfish Level ${bestResult.botLevel}"

                                Text(
                                    text = resultHeader,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = resultColor
                                )
                                Text(
                                    text = resultDetail,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = resultColor
                                )
                                Text(
                                    text = levelLine,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = resultColor
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            Spacer(modifier = Modifier.height(4.dp))

                            // Mini chess board
                            ChessBoard(
                                board = previewBoard,
                                selectedSquare = null,
                                validMoves = emptySet(),
                                lastMove = null,
                                pieceSize = 0.7f,
                                whitePieceColor = Color.White,
                                blackPieceColor = Color(0xFF444444),
                                lightSquareColor = Color(0xFFEBECD0),
                                darkSquareColor = Color(0xFF779556),
                                isFlipped = selectedPosition!!.player == "black",
                                showCoordinates = false,
                                disableDrag = false,
                                onSquareClick = { _, _ -> }
                            )
                        }
                        } // end showOnlyNew else
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // ── Buttons row ─────────────────────────────────────────────
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { showPositionsDialog = false }) {
                            Text(UiText.cancel(uiLanguage))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { showLevelDialog = true },
                            enabled = selectedPosition != null
                        ) {
                            Text(UiText.play(uiLanguage))
                        }
                    }
                }
            }
        }

        // ── Bot level selection dialog ──────────────────────────────────────────
        if (showLevelDialog) {
            var selectedBotLevel by remember { mutableIntStateOf(3) }
            var showCostConfirm by remember { mutableStateOf(false) }
            val positionCost = 5
            val hasEnoughCoins = userCoins >= positionCost

            AlertDialog(
                onDismissRequest = { showLevelDialog = false },
                title = {
                    Text(if (uiLanguage == AppLanguage.Spanish) "Nivel del adversario" else "Opponent level")
                },
                text = {
                    Column {
                        val levelLabel = when (selectedBotLevel) {
                            1 -> if (uiLanguage == AppLanguage.Spanish) "Principiante" else "Beginner"
                            2 -> if (uiLanguage == AppLanguage.Spanish) "Fácil" else "Easy"
                            3 -> if (uiLanguage == AppLanguage.Spanish) "Intermedio" else "Intermediate"
                            4 -> if (uiLanguage == AppLanguage.Spanish) "Avanzado" else "Advanced"
                            else -> if (uiLanguage == AppLanguage.Spanish) "Experto" else "Expert"
                        }
                        Text(
                            text = "${if (uiLanguage == AppLanguage.Spanish) "Nivel" else "Level"} $selectedBotLevel — $levelLabel",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Slider(
                            value = selectedBotLevel.toFloat(),
                            onValueChange = { selectedBotLevel = it.toInt() },
                            valueRange = 1f..5f,
                            steps = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.MonetizationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (uiLanguage == AppLanguage.Spanish)
                                    "Coste: $positionCost monedas (saldo: $userCoins)"
                                else
                                    "Cost: $positionCost coins (balance: $userCoins)",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (hasEnoughCoins)
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                else
                                    MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { if (hasEnoughCoins) showCostConfirm = true },
                        enabled = hasEnoughCoins
                    ) {
                        Text(UiText.play(uiLanguage))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLevelDialog = false }) {
                        Text(UiText.cancel(uiLanguage))
                    }
                }
            )

            // ── Cost confirmation dialog ────────────────────────────────────────
            if (showCostConfirm) {
                AlertDialog(
                    onDismissRequest = { showCostConfirm = false },
                    title = {
                        Text(if (uiLanguage == AppLanguage.Spanish) "Confirmar" else "Confirm")
                    },
                    text = {
                        Column {
                            Text(
                                text = if (uiLanguage == AppLanguage.Spanish)
                                    "Esta acción costará $positionCost monedas. ¿Quieres continuar?"
                                else
                                    "This action will cost $positionCost coins. Do you want to continue?",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${if (uiLanguage == AppLanguage.Spanish) "Saldo actual" else "Current balance"}: $userCoins",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "${if (uiLanguage == AppLanguage.Spanish) "Saldo tras la acción" else "Balance after action"}: ${userCoins - positionCost}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    confirmButton = {
                        Button(onClick = {
                            selectedPosition?.let { pos ->
                                val concept = if (uiLanguage == AppLanguage.Spanish)
                                    "Jugar posición: ${pos.name}"
                                else
                                    "Play position: ${pos.name}"
                                onSubtractCoins(positionCost, concept) {}
                                showCostConfirm = false
                                showLevelDialog = false
                                if (pos.player == "both") {
                                    capturedBotLevel = selectedBotLevel
                                    showChooseColorDialog = true
                                    // Keep showPositionsDialog open until color is chosen
                                } else {
                                    showPositionsDialog = false
                                    val intent = Intent(context, ChessActivity::class.java).apply {
                                        putExtra(ChessActivity.EXTRA_IS_POSITION_MODE, true)
                                        putExtra(ChessActivity.EXTRA_POSITION_ID, pos.id)
                                        putExtra(ChessActivity.EXTRA_POSITION_FEN, pos.fen)
                                        putExtra(ChessActivity.EXTRA_POSITION_PLAYER, pos.player)
                                        putExtra(ChessActivity.EXTRA_POSITION_NAME, pos.name)
                                        putExtra(ChessActivity.EXTRA_POSITION_BOT_LEVEL, selectedBotLevel)
                                        putExtra(ChessActivity.EXTRA_POSITION_IS_CHESS960, selectedGameType == "chess960")
                                        putExtra(ChessActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                                        putExtra(ChessActivity.EXTRA_IS_PREMIUM, isTempPremiumActive || isCreatorUser)
                                    }
                                    context.startActivity(intent)
                                }
                            }
                        }) {
                            Text(if (uiLanguage == AppLanguage.Spanish) "Confirmar" else "Confirm")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showCostConfirm = false }) {
                            Text(UiText.cancel(uiLanguage))
                        }
                    }
                )
            }
        }

        if (showChooseColorDialog) {
            val pos = selectedPosition
            if (pos != null) {
            AlertDialog(
                onDismissRequest = {
                    showChooseColorDialog = false
                    showPositionsDialog = false
                },
                title = {
                    val turn = if (pos.fen.split(" ").getOrNull(1) == "b") {
                        if (uiLanguage == AppLanguage.Spanish) "Negras" else "Black"
                    } else {
                        if (uiLanguage == AppLanguage.Spanish) "Blancas" else "White"
                    }
                    val startText = if (uiLanguage == AppLanguage.Spanish) "empiezan moviendo" else "starts moving"
                    Column {
                        Text(if (uiLanguage == AppLanguage.Spanish) "¿Con qué color juegas?" else "Which color do you play?")
                        Text(
                            text = "($turn $startText)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                },
                text = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            listOf(
                                "white" to (if (uiLanguage == AppLanguage.Spanish) "Blancas ♔" else "White ♔"),
                                "black" to (if (uiLanguage == AppLanguage.Spanish) "Negras ♚" else "Black ♚")
                            ).forEach { (color, label) ->
                                Button(
                                    onClick = {
                                        showChooseColorDialog = false
                                        showPositionsDialog = false
                                        val intent = Intent(context, ChessActivity::class.java).apply {
                                            putExtra(ChessActivity.EXTRA_IS_POSITION_MODE, true)
                                            putExtra(ChessActivity.EXTRA_POSITION_ID, pos.id)
                                            putExtra(ChessActivity.EXTRA_POSITION_FEN, pos.fen)
                                            putExtra(ChessActivity.EXTRA_POSITION_PLAYER, color)
                                            putExtra(ChessActivity.EXTRA_POSITION_NAME, pos.name)
                                            putExtra(ChessActivity.EXTRA_POSITION_BOT_LEVEL, capturedBotLevel)
                                            putExtra(ChessActivity.EXTRA_POSITION_IS_CHESS960, selectedGameType == "chess960")
                                            putExtra(ChessActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                                            putExtra(ChessActivity.EXTRA_IS_PREMIUM, isTempPremiumActive || isCreatorUser)
                                        }
                                        context.startActivity(intent)
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                        containerColor = if (color == "white") MaterialTheme.colorScheme.primary
                                                         else MaterialTheme.colorScheme.secondary
                                    )
                                ) {
                                    Text(label, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = {
                        showChooseColorDialog = false
                        showPositionsDialog = false
                    }) {
                        Text(UiText.cancel(uiLanguage))
                    }
                }
            )
            }
        }
    }

    if (showJoinGameDialog) {
        var joinCode by remember { mutableStateOf("") }
        var selectedSide by remember { mutableStateOf("white") }
        AlertDialog(
            onDismissRequest = { showJoinGameDialog = false },
            title = { Text(UiText.findGame(uiLanguage)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = joinCode,
                        onValueChange = { joinCode = it },
                        label = { Text(UiText.gameCodeLabel(uiLanguage)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(UiText.selectTeam(uiLanguage), style = MaterialTheme.typography.labelMedium)
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = selectedSide == "white",
                                onClick = { selectedSide = "white" }
                            )
                            Text(UiText.teamWhite(uiLanguage), modifier = Modifier.clickable { selectedSide = "white" })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = selectedSide == "black",
                                onClick = { selectedSide = "black" }
                            )
                            Text(UiText.teamBlack(uiLanguage), modifier = Modifier.clickable { selectedSide = "black" })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = selectedSide == "spectator",
                                onClick = { selectedSide = "spectator" }
                            )
                            Text(UiText.viewer(uiLanguage), modifier = Modifier.clickable { selectedSide = "spectator" })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (joinCode.isNotBlank()) {
                            onFindGameClick(joinCode, selectedSide)
                            showJoinGameDialog = false
                        }
                    },
                    enabled = !isJoiningGame
                ) {
                    if (isJoiningGame) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Text(UiText.join(uiLanguage))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showJoinGameDialog = false }) {
                    Text(UiText.cancel(uiLanguage))
                }
            }
        )
    }

    if (showModifyUserDialog) {
        ModifyUserDialog(
            userEmail = userEmail,
            initialName = initialName,
            initialLastName = initialLastName,
            initialLanguage = initialLanguage,
            teacherEmail = teacherEmail,
            isUpdatingUser = isUpdatingUser,
            userCoins = userCoins,
            coinMovements = coinMovements,
            onDismiss = { showModifyUserDialog = false },
            onUpdateUserClick = { name, last, lang, teacher ->
                onUpdateUserClick(name, last, lang, teacher)
                showModifyUserDialog = false
            },
            onFindTeacher = { teacherEmail, callback ->
                onFindTeacher(teacherEmail) { success, message, profile ->
                    callback(success, message, profile)
                }
            },
            onRemoveTeacher = onRemoveTeacher,
            onChangePasswordClick = {
                showModifyUserDialog = false
                showChangePasswordDialog = true
            }
        )
    }

    if (showBuyCoinsDialog) {
        BuyCoinsDialog(
            uiLanguage = uiLanguage,
            coinMovements = coinMovements,
            onWatchAdClick = onWatchAdClick,
            onBuyCoinsClick = onBuyCoinsClick,
            onDismiss = { showBuyCoinsDialog = false }
        )
    }

    if (showChangePasswordDialog) {
        ChangePasswordDialog(
            uiLanguage = uiLanguage,
            isChangingPassword = isChangingPassword,
            onDismiss = { showChangePasswordDialog = false },
            onChangePasswordClick = { old, new, confirm ->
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
            allUsers = allUsers,
            onDismiss = { showTeamsDialog = false },
            onCreateTeam = onCreateTeam,
            onJoinTeam = onJoinTeam,
            onRejectTeamInvitation = { viewModel.rejectTeamInvitation(it) },
            onLeaveTeam = onLeaveTeam,
            onDeleteTeam = onDeleteTeam,
            onInviteUser = onInviteUser,
            teamInvitations = teamInvitations,
            sentInvitations = sentInvitations,
            onCancelInvitation = onCancelInvitation,
            currentUserId = userId,
            getTeamMembers = getTeamMembers,
            getTeamRequests = getTeamRequests,
            onRejectRequest = onRejectRequest,
            onApproveRequest = { teamId, request -> viewModel.approveTeamRequest(teamId, request) },
            onOpenChat = { team ->
                val intent = Intent(context, org.sergiomc.chess.ChatActivity::class.java).apply {
                    putExtra(org.sergiomc.chess.ChatActivity.EXTRA_GAME_ID, team.id)
                    putExtra(org.sergiomc.chess.ChatActivity.EXTRA_TEAM, "team")
                    putExtra(org.sergiomc.chess.ChatActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                    putExtra(org.sergiomc.chess.ChatActivity.EXTRA_CURRENT_USER_NAME, username)
                }
                context.startActivity(intent)
            }
        )
    }

    if (showManageUsersDialog) {
        ManageUsersDialog(
            uiLanguage = uiLanguage,
            users = allUsers,
            onUpdateKnowQuestions = onUpdateKnowQuestions,
            onUpdateAnswerQuestions = onUpdateAnswerQuestions,
            onAddCoinsToUser = onAddCoinsToUser,
            onDismiss = { showManageUsersDialog = false }
        )
    }

    if (showSettingsDialog) {
        SettingsDialog(
            pieceSize = 0.7f,
            whitePieceColor = Color.White,
            blackPieceColor = Color.Black,
            lightSquareColor = Color.LightGray,
            darkSquareColor = Color.DarkGray,
                disableDrag = false,
            uiLanguage = uiLanguage,
            isPremium = isTempPremiumActive || isCreatorUser,
            isTempPremiumActive = isTempPremiumActive,
            tempPremiumExpiryMs = tempPremiumExpiryMs,
            whitePieceOptions = emptyList(),
            blackPieceOptions = emptyList(),
            lightSquareOptions = emptyList(),
            darkSquareOptions = emptyList(),
            onUpgrade = onUpgradeClick,
            onActivateTempPremium = onActivateTempPremium,
            onDismiss = { showSettingsDialog = false }
        )
    }
}

@Composable
fun TabbedContent(
    uiLanguage: AppLanguage,
    myParticipatedGames: List<ParticipatedGameItem>,
    openGames: List<OpenGameItem>,
    isLoadingMyGames: Boolean,
    isLoadingOpenGames: Boolean,
    myGamesError: String?,
    onGameClick: (String, String, String) -> Unit,
    onDeleteGame: (String) -> Unit,
    onGetGameMembers: suspend (String) -> List<GameMemberItem> = { emptyList() },
    onJoinGameClick: (String, String, String) -> Unit,
    onFindGameByCodeClick: () -> Unit,
    onOpenMyGame: (gameId: String, team: String) -> Unit = { _, _ -> },
    onUpdateLastLogin: () -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(UiText.openGamesTitle(uiLanguage), UiText.myGames(uiLanguage))

    // Active no-time-limit games the user is already a member of
    val myActiveNoTimeLimitGames = myParticipatedGames.filter { it.isActive && it.noTimeLimit }

    Column {
        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title) }
                )
            }
        }

        when (selectedTab) {
            0 -> OpenGamesTab(
                uiLanguage = uiLanguage,
                games = openGames,
                isLoading = isLoadingOpenGames,
                myActiveGames = myActiveNoTimeLimitGames,
                onJoinGameClick = { id, code, team ->
                    onUpdateLastLogin()
                    onJoinGameClick(id, code, team)
                },
                onOpenMyGame = { gameId, team ->
                    onUpdateLastLogin()
                    onOpenMyGame(gameId, team)
                },
                onFindGameByCodeClick = onFindGameByCodeClick,
                getGameMembers = onGetGameMembers
            )
            1 -> MyGamesTab(uiLanguage, myParticipatedGames, isLoadingMyGames, myGamesError, { id, team, title ->
                onUpdateLastLogin()
                onGameClick(id, team, title)
            }, onDeleteGame)
        }
    }
}

/** Clave de ordenación: si el texto es numérico se rellena hasta 8 dígitos para orden natural. */
private fun sortKeyForName(name: String): String {
    val trimmed = name.trim()
    return if (trimmed.isNotEmpty() && trimmed.all { it.isDigit() }) {
        trimmed.padStart(8, '0')
    } else {
        trimmed.lowercase()
    }
}

@Composable
fun MyGamesTab(
    uiLanguage: AppLanguage,
    games: List<ParticipatedGameItem>,
    isLoading: Boolean,
    error: String?,
    onGameClick: (String, String, String) -> Unit,
    onDeleteGame: (String) -> Unit
) {
    val sortedGames = remember(games) {
        games.sortedBy { sortKeyForName(it.gameName.ifBlank { it.gameCode.ifBlank { it.gameId } }) }
    }
    var gameToDelete by remember { mutableStateOf<ParticipatedGameItem?>(null) }

    if (gameToDelete != null) {
        AlertDialog(
            onDismissRequest = { gameToDelete = null },
            title = { Text(if (uiLanguage == AppLanguage.Spanish) "Eliminar partida" else "Delete game") },
            text = {
                Text(
                    if (uiLanguage == AppLanguage.Spanish)
                        "¿Seguro que quieres eliminar la partida \"${gameToDelete?.gameName?.ifBlank { gameToDelete?.gameId } ?: ""}\"? Esta acción no se puede deshacer."
                    else
                        "Are you sure you want to delete game \"${gameToDelete?.gameName?.ifBlank { gameToDelete?.gameId } ?: ""}\"? This action cannot be undone."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        gameToDelete?.let { onDeleteGame(it.gameId) }
                        gameToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (uiLanguage == AppLanguage.Spanish) "Eliminar" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { gameToDelete = null }) {
                    Text(UiText.cancel(uiLanguage))
                }
            }
        )
    }

    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else if (error != null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(error, color = MaterialTheme.colorScheme.error)
        }
    } else if (games.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(UiText.noGamesYet(uiLanguage))
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(sortedGames) { game ->
                val myUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                val team = if (myUid != null && game.whiteTeamId == myUid) "white"
                           else if (myUid != null && game.blackTeamId == myUid) "black"
                           else "white"

                ListItem(
                    headlineContent = { 
                        Text(game.gameName.ifBlank { game.gameCode.ifBlank { game.gameId } }) 
                    },
                    supportingContent = {
                        Column {
                            Text(
                                text = "${UiText.myGamesColResult(uiLanguage)}: ${
                                    when (game.result.lowercase()) {
                                        "win", "victoria" -> UiText.myGamesResultWin(uiLanguage)
                                        "lose", "loss", "derrota" -> UiText.myGamesResultLose(uiLanguage)
                                        "draw", "tablas", "empate" -> UiText.myGamesResultDraw(uiLanguage)
                                        "active", "in progress", "en curso" -> UiText.myGamesResultActive(uiLanguage)
                                        else -> game.result
                                    }
                                }",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    },
                    trailingContent = {
                        Row {
                            IconButton(onClick = { gameToDelete = game }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = if (uiLanguage == AppLanguage.Spanish) "Eliminar" else "Delete",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                            IconButton(onClick = { onGameClick(game.gameId, game.gameName, team) }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                            }
                        }
                    },
                    modifier = Modifier.clickable { onGameClick(game.gameId, game.gameName, team) }
                )
                HorizontalDivider()
            }
        }
    }
}

@Composable
fun OpenGamesTab(
    uiLanguage: AppLanguage,
    games: List<OpenGameItem>,
    isLoading: Boolean,
    myActiveGames: List<ParticipatedGameItem> = emptyList(),
    onJoinGameClick: (String, String, String) -> Unit,
    onFindGameByCodeClick: () -> Unit,
    onOpenMyGame: (String, String) -> Unit = { _, _ -> },
    getGameMembers: suspend (String) -> List<GameMemberItem> = { emptyList() }
) {
    val sortedMyActiveGames = remember(myActiveGames) {
        myActiveGames.sortedBy { sortKeyForName(it.gameName.ifBlank { it.gameCode.ifBlank { it.gameId } }) }
    }
    val sortedGames = remember(games) {
        games.sortedBy { sortKeyForName(it.gameName) }
    }
    var showJoinOptionsDialog by remember { mutableStateOf<OpenGameItem?>(null) }
    var selectedSide by remember { mutableStateOf("white") }
    var showPlayersForGame by remember { mutableStateOf<Pair<String, List<GameMemberItem>>?>(null) }
    val coroutineScope = rememberCoroutineScope()

    if (showJoinOptionsDialog != null) {
        AlertDialog(
            onDismissRequest = { showJoinOptionsDialog = null },
            title = { Text(UiText.join(uiLanguage)) },
            text = {
                Column {
                    Text(showJoinOptionsDialog?.gameName ?: UiText.gameNameNoName(uiLanguage))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(UiText.selectTeam(uiLanguage), style = MaterialTheme.typography.labelMedium)
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = selectedSide == "white",
                                onClick = { selectedSide = "white" }
                            )
                            Text(UiText.teamWhite(uiLanguage), modifier = Modifier.clickable { selectedSide = "white" })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = selectedSide == "black",
                                onClick = { selectedSide = "black" }
                            )
                            Text(UiText.teamBlack(uiLanguage), modifier = Modifier.clickable { selectedSide = "black" })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = selectedSide == "spectator",
                                onClick = { selectedSide = "spectator" }
                            )
                            Text(UiText.viewer(uiLanguage), modifier = Modifier.clickable { selectedSide = "spectator" })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onJoinGameClick(showJoinOptionsDialog!!.gameCode, showJoinOptionsDialog!!.gameName, selectedSide)
                    showJoinOptionsDialog = null
                }) {
                    Text(UiText.join(uiLanguage))
                }
            },
            dismissButton = {
                TextButton(onClick = { showJoinOptionsDialog = null }) {
                    Text(UiText.cancel(uiLanguage))
                }
            }
        )
    }

    // ── Players dialog ────────────────────────────────────────────────────
    if (showPlayersForGame != null) {
        val (gameName, members) = showPlayersForGame!!
        val white = members.filter { it.team == "white" }
        val black = members.filter { it.team == "black" }
        val spectators = members.filter { it.team == "spectator" }
        AlertDialog(
            onDismissRequest = { showPlayersForGame = null },
            title = { Text(if (uiLanguage == AppLanguage.Spanish) "Jugadores - $gameName" else "Players - $gameName") },
            text = {
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    item {
                        Text(
                            text = if (uiLanguage == AppLanguage.Spanish) "♔ Blancas" else "♔ White",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                    if (white.isEmpty()) {
                        item { Text(if (uiLanguage == AppLanguage.Spanish) "Sin jugadores" else "No players", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 12.dp)) }
                    } else {
                        items(white) { m: GameMemberItem ->
                            Text(m.name.ifBlank { "—" }, modifier = Modifier.padding(start = 12.dp, top = 2.dp))
                        }
                    }

                    item { Spacer(modifier = Modifier.height(8.dp)) }
                    item {
                        Text(
                            text = if (uiLanguage == AppLanguage.Spanish) "♚ Negras" else "♚ Black",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                    if (black.isEmpty()) {
                        item { Text(if (uiLanguage == AppLanguage.Spanish) "Sin jugadores" else "No players", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 12.dp)) }
                    } else {
                        items(black) { m: GameMemberItem ->
                            Text(m.name.ifBlank { "—" }, modifier = Modifier.padding(start = 12.dp, top = 2.dp))
                        }
                    }

                    if (spectators.isNotEmpty()) {
                        item { Spacer(modifier = Modifier.height(8.dp)) }
                        item {
                            Text(
                                text = if (uiLanguage == AppLanguage.Spanish) "👁 Espectadores" else "👁 Spectators",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                        items(spectators) { m: GameMemberItem ->
                            Text(m.name.ifBlank { "—" }, modifier = Modifier.padding(start = 12.dp, top = 2.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPlayersForGame = null }) { Text(UiText.close(uiLanguage)) }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .clickable { onFindGameByCodeClick() },
            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Search, contentDescription = null)
                Spacer(modifier = Modifier.width(16.dp))
                Text(UiText.findGame(uiLanguage), style = MaterialTheme.typography.bodyLarge)
                Spacer(modifier = Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
        }

        if (isLoading) {
            Box(modifier = Modifier
                .weight(1f)
                .fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (myActiveGames.isEmpty() && games.isEmpty()) {
            Box(modifier = Modifier
                .weight(1f)
                .fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(UiText.openGamesEmpty(uiLanguage))
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                // ── Section: My active no-time-limit games ───────────────────────
                if (sortedMyActiveGames.isNotEmpty()) {
                    item {
                        Text(
                            text = if (uiLanguage == AppLanguage.Spanish) "Mis partidas en curso" else "My active games",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                    items(sortedMyActiveGames) { game ->
                        val team = game.myTeam ?: "white"
                        val teamLabel = when (team) {
                            "white" -> if (uiLanguage == AppLanguage.Spanish) "Blancas" else "White"
                            "black" -> if (uiLanguage == AppLanguage.Spanish) "Negras" else "Black"
                            else    -> if (uiLanguage == AppLanguage.Spanish) "Espectador" else "Spectator"
                        }
                        ListItem(
                            headlineContent = { Text(game.gameName.ifBlank { game.gameCode.ifBlank { game.gameId } }) },
                            supportingContent = {
                                Text(
                                    text = "${if (uiLanguage == AppLanguage.Spanish) "Equipo" else "Team"}: $teamLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            trailingContent = {
                                Button(onClick = { onOpenMyGame(game.gameId, team) }) {
                                    Text(if (uiLanguage == AppLanguage.Spanish) "Abrir" else "Open")
                                }
                            },
                            modifier = Modifier.clickable { onOpenMyGame(game.gameId, team) }
                        )
                        HorizontalDivider()
                    }
                    if (games.isNotEmpty()) {
                        item { HorizontalDivider(thickness = 2.dp) }
                        item {
                            Text(
                                text = if (uiLanguage == AppLanguage.Spanish) "Partidas disponibles" else "Available games",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
                // ── Section: Joinable open games ─────────────────────────────────
                items(sortedGames) { game ->
                    val createdAgo = if (game.createdAtMs > 0L) {
                        val diffMin = ((System.currentTimeMillis() - game.createdAtMs) / 60_000L).coerceAtLeast(0L)
                        if (diffMin < 1L) {
                            if (uiLanguage == AppLanguage.Spanish) "Ahora mismo" else "Just now"
                        } else {
                            if (uiLanguage == AppLanguage.Spanish) "Hace $diffMin min" else "${diffMin}m ago"
                        }
                    } else ""
                    ListItem(
                        headlineContent = { Text(game.gameName) },
                        supportingContent = {
                            Column {
                                Text(UiText.gameCodeShort(uiLanguage, game.gameCode))
                                if (createdAgo.isNotEmpty()) {
                                    Text(createdAgo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        },
                        trailingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = {
                                    coroutineScope.launch {
                                        val members = getGameMembers(game.gameId)
                                        showPlayersForGame = game.gameName to members
                                    }
                                }) {
                                    Icon(
                                        Icons.Default.People,
                                        contentDescription = if (uiLanguage == AppLanguage.Spanish) "Ver jugadores" else "View players",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Button(onClick = { showJoinOptionsDialog = game }) {
                                    Text(UiText.join(uiLanguage))
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Suppress("UNUSED")
@Composable
fun OfflineModeTab(
    uiLanguage: AppLanguage,
    onOfflineModeClick: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.SportsEsports, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(16.dp))
            Text(UiText.guessMoves(uiLanguage), style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(8.dp))
            Text(UiText.guessMovesDesc(uiLanguage), modifier = Modifier.padding(horizontal = 32.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onOfflineModeClick) {
                Text(UiText.play(uiLanguage))
            }
        }
    }
}
