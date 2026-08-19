package org.sergiomc.chess.presentation.ui.screens

import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText
import org.sergiomc.chess.domain.model.ColorOptions
import org.sergiomc.chess.domain.model.Piece
import org.sergiomc.chess.domain.model.PieceColor
import org.sergiomc.chess.domain.model.PieceType
import org.sergiomc.chess.domain.repository.GuessFailedMoveEntry
import org.sergiomc.chess.domain.usecase.ChessLogic
import org.sergiomc.chess.presentation.ui.components.ChessBoard
import org.sergiomc.chess.presentation.ui.components.dialogs.GameFinishedDialog
import org.sergiomc.chess.presentation.ui.components.dialogs.GuessFinishedDialog
import org.sergiomc.chess.presentation.ui.components.dialogs.HelpContent
import org.sergiomc.chess.presentation.ui.components.dialogs.HelpDialog
import org.sergiomc.chess.presentation.ui.components.dialogs.HelpIconButton
import org.sergiomc.chess.presentation.ui.components.dialogs.MembersDialog
import org.sergiomc.chess.presentation.ui.components.dialogs.PlayAgainstBotDialog
import org.sergiomc.chess.presentation.ui.components.dialogs.SettingsDialog
import org.sergiomc.chess.presentation.ui.components.dialogs.VotesDialog
import org.sergiomc.chess.presentation.ui.components.pieceSymbol
import org.sergiomc.chess.presentation.viewmodel.ChessViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChessScreen(
    viewModel: ChessViewModel,
    onExit: () -> Unit,
    onExitPositions: () -> Unit,
    uiLanguage: AppLanguage,
    isPremium: Boolean
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showEditDescriptionDialog by remember { mutableStateOf(false) }
    var descriptionText by remember { mutableStateOf("") }

    LaunchedEffect(uiState.gameDescriptions, uiState.viewingMoveIndex) {
        descriptionText = uiState.gameDescriptions[uiState.viewingMoveIndex] ?: ""
    }

    if (showEditDescriptionDialog) {
        val moveSanForEdit = uiState.pgnMoves?.getOrNull(uiState.viewingMoveIndex - 1)?.san
        val editTitle = if (moveSanForEdit != null) {
            UiText.moveDescriptionTitle(uiLanguage)
        } else {
            UiText.gameDescription(uiLanguage)
        }
        AlertDialog(
            onDismissRequest = { showEditDescriptionDialog = false },
            title = { Text(editTitle) },
            text = {
                OutlinedTextField(
                    value = descriptionText,
                    onValueChange = { descriptionText = it },
                    label = { Text(UiText.modify(uiLanguage)) },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 5
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateGameDescription(descriptionText)
                    showEditDescriptionDialog = false
                }) {
                    Text(UiText.modify(uiLanguage))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDescriptionDialog = false }) {
                    Text(UiText.cancel(uiLanguage))
                }
            }
        )
    }

    // Preferences state
    var pieceSize by remember { mutableFloatStateOf(uiState.boardSettings.pieceSize) }
    var whitePieceColor by remember {
        mutableStateOf(
            ColorOptions.WhitePiece.find { it.key == uiState.boardSettings.whitePieceKey }?.color
                ?: Color.White
        )
    }
    var blackPieceColor by remember {
        mutableStateOf(
            ColorOptions.BlackPiece.find { it.key == uiState.boardSettings.blackPieceKey }?.color
                ?: Color(0xFF444444)
        )
    }
    var lightSquareColor by remember {
        mutableStateOf(
            ColorOptions.LightSquare.find { it.key == uiState.boardSettings.lightSquareKey }?.color
                ?: Color(0xFFEBECD0)
        )
    }
    var darkSquareColor by remember {
        mutableStateOf(
            ColorOptions.DarkSquare.find { it.key == uiState.boardSettings.darkSquareKey }?.color
                ?: Color(0xFF779556)
        )
    }
    var showCoordinates by remember { mutableStateOf(uiState.boardSettings.showCoordinates) }

    var showMembersDialog by remember { mutableStateOf(false) }
    var showVotesDialog by remember { mutableStateOf(false) }
    var showPlayAgainstBotDialog by remember { mutableStateOf(false) }
    var isActionPanelExpanded by remember { mutableStateOf(true) }
    var showFailedMovesDialog by remember { mutableStateOf(false) }

    // Position Edit Mode local state
    var editName by remember { mutableStateOf("") }
    var editCategory by remember { mutableStateOf("") }
    var editSubcategory by remember { mutableStateOf("") }
    var editDescription by remember { mutableStateOf("") }
    var editPlayer by remember { mutableStateOf("white") }
    var editSelectedPalettePiece by remember { mutableStateOf<Piece?>(null) }
    var editIsEraser by remember { mutableStateOf(false) }
    var editCategoryExpanded by remember { mutableStateOf(false) }
    var editSubcategoryExpanded by remember { mutableStateOf(false) }
    var isAddingNewCategory by remember { mutableStateOf(false) }
    var isAddingNewSubcategory by remember { mutableStateOf(false) }
    var editPlayerExpanded by remember { mutableStateOf(false) }
    var showSavePositionSheet by remember { mutableStateOf(false) }
    var disableDrag by remember { mutableStateOf(uiState.boardSettings.disableDrag) }

    LaunchedEffect(uiState.boardSettings) {
        pieceSize = uiState.boardSettings.pieceSize
        whitePieceColor =
            ColorOptions.WhitePiece.find { it.key == uiState.boardSettings.whitePieceKey }?.color
                ?: Color.White
        blackPieceColor =
            ColorOptions.BlackPiece.find { it.key == uiState.boardSettings.blackPieceKey }?.color
                ?: Color(0xFF444444)
        lightSquareColor =
            ColorOptions.LightSquare.find { it.key == uiState.boardSettings.lightSquareKey }?.color
                ?: Color(0xFFEBECD0)
        darkSquareColor =
            ColorOptions.DarkSquare.find { it.key == uiState.boardSettings.darkSquareKey }?.color
                ?: Color(0xFF779556)
        showCoordinates = uiState.boardSettings.showCoordinates
        disableDrag = uiState.boardSettings.disableDrag
    }

    fun saveCurrentBoardSettings(
        pSize: Float = pieceSize,
        wColor: Color = whitePieceColor,
        bColor: Color = blackPieceColor,
        lColor: Color = lightSquareColor,
        dColor: Color = darkSquareColor,
        coordsVisible: Boolean = showCoordinates,
        disableDragValue: Boolean = disableDrag
    ) {
        val whiteKey = ColorOptions.WhitePiece.find { it.color == wColor }?.key ?: "classic_white"
        val blackKey = ColorOptions.BlackPiece.find { it.color == bColor }?.key ?: "classic_black"
        val lightKey = ColorOptions.LightSquare.find { it.color == lColor }?.key ?: "classic_light"
        val darkKey = ColorOptions.DarkSquare.find { it.color == dColor }?.key ?: "classic_dark"
        viewModel.saveBoardSettings(pSize, whiteKey, blackKey, lightKey, darkKey, coordsVisible, disableDragValue)
    }

    LaunchedEffect(uiState.lastMoveResult) {
        uiState.lastMoveResult?.let { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Sonido al ejecutar un movimiento (se dispara cada vez que currentMoveIndex cambia)
    LaunchedEffect(uiState.currentMoveIndex) {
        if (uiState.currentMoveIndex > 0) {
            try {
                val toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 60)
                toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 60)
                delay(120)
                toneGen.release()
            } catch (_: Exception) {
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (uiState.isFreeMode) {
                        Text(if (uiLanguage == AppLanguage.Spanish) "Juego - Modo libre" else "Game - Free play")
                    } else {
                        Text(uiState.gameTitle ?: "")
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onExit) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = UiText.back(uiLanguage)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { isActionPanelExpanded = !isActionPanelExpanded }) {
                        Icon(
                            imageVector = if (isActionPanelExpanded) Icons.Default.ExpandLess else Icons.Default.MoreVert,
                            contentDescription = if (uiLanguage == AppLanguage.Spanish) "Mostrar/ocultar info" else "Show/hide info"
                        )
                    }
                    if (!uiState.isGuessMode && !uiState.isPositionMode && !uiState.isFreeMode && !uiState.isStoryMode) {
                        val context = androidx.compose.ui.platform.LocalContext.current
                        IconButton(onClick = {
                            val intent = android.content.Intent(
                                context,
                                org.sergiomc.chess.ChatActivity::class.java
                            ).apply {
                                putExtra(
                                    org.sergiomc.chess.ChatActivity.EXTRA_GAME_ID,
                                    uiState.gameSnapshot?.gameId
                                )
                                putExtra(
                                    org.sergiomc.chess.ChatActivity.EXTRA_TEAM,
                                    uiState.gameSnapshot?.playerTeams?.get(viewModel.currentUserUid)
                                        ?: "white"
                                )
                                putExtra(
                                    org.sergiomc.chess.ChatActivity.EXTRA_LANGUAGE_CODE,
                                    uiLanguage.code
                                )
                                putExtra(
                                    org.sergiomc.chess.ChatActivity.EXTRA_CURRENT_USER_NAME,
                                    uiState.gameSnapshot?.players?.get(viewModel.currentUserUid)
                                        ?: ""
                                )
                            }
                            context.startActivity(intent)
                        }) {
                            Icon(
                                Icons.AutoMirrored.Filled.Chat,
                                contentDescription = UiText.teamChat(uiLanguage)
                            )
                        }
                        IconButton(onClick = { showMembersDialog = true }) {
                            Icon(
                                Icons.Default.Group,
                                contentDescription = UiText.members(uiLanguage)
                            )
                        }
                        IconButton(onClick = { showVotesDialog = true }) {
                            Icon(
                                Icons.Default.HowToVote,
                                contentDescription = UiText.teamVotes(uiLanguage)
                            )
                        }
                        // "Play from here against bot" button — only when game is finished and not already in bot play
                        if (uiState.gameSnapshot?.status == "finished" && !uiState.isLocalBotPlay) {
                            IconButton(onClick = { showPlayAgainstBotDialog = true }) {
                                Icon(
                                    Icons.Default.LiveTv,
                                    contentDescription = if (uiLanguage == AppLanguage.Spanish) "Jugar contra máquina" else "Play against bot"
                                )
                            }
                        }
                    } else if (uiState.isGuessMode) {
                        // Guess mode icons only
                        IconButton(onClick = { viewModel.saveGuessGameProgress() }) {
                            Icon(
                                Icons.Default.Save,
                                contentDescription = if (uiLanguage == AppLanguage.Spanish) "Guardar progreso" else "Save progress"
                            )
                        }
                        
                        // Botón de descripción (Story mode or Guess mode)
                        if (uiState.isStoryMode || uiState.isGuessMode) {
                            val description = if (uiState.isStoryMode) uiState.storyDescription else uiState.gameDescriptions[uiState.viewingMoveIndex]
                            val hasComment = !description.isNullOrBlank()
                            IconButton(onClick = { viewModel.showLastStoryDescription() }) {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = if (uiLanguage == AppLanguage.Spanish) "Ver descripción" else "Show description",
                                    tint = if (hasComment) MaterialTheme.colorScheme.error else Color.Gray
                                )
                            }
                        }

                        // Failed moves button — only when not in story mode and there are saved failures
                        if (!uiState.isStoryMode && uiState.guessFailedMoves.isNotEmpty()) {
                            IconButton(onClick = { showFailedMovesDialog = true }) {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = if (uiLanguage == AppLanguage.Spanish) "Ver errores" else "View mistakes",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        
                        // Summary button — only in Guess mode and not story mode
                        if (!uiState.isStoryMode && uiState.viewingMoveIndex == uiState.totalMoves - 1 && uiState.totalMoves > 0) {
                            IconButton(onClick = { viewModel.showGuessFinishedDialog() }) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = if (uiLanguage == AppLanguage.Spanish) "Ver resumen" else "Show summary"
                                )
                            }
                        }

                        IconButton(onClick = { showPlayAgainstBotDialog = true }) {
                            Icon(
                                Icons.Default.LiveTv,
                                contentDescription = if (uiLanguage == AppLanguage.Spanish) "Jugar contra máquina" else "Play against bot"
                            )
                        }
                    }
                    // Story mode: button to re-show the last move description
                    if (uiState.isStoryMode) {
                        IconButton(onClick = { viewModel.showLastStoryDescription() }) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = if (uiLanguage == AppLanguage.Spanish) "Ver descripción" else "Show description"
                            )
                        }
                    }
                    // Story mode creator: edit toggle
                    if (uiState.isStoryMode && uiState.isCreator) {
                        IconButton(onClick = { viewModel.toggleStoryEditMode() }) {
                            Icon(
                                if (uiState.isStoryEditMode) Icons.Default.Close else Icons.Default.Edit,
                                contentDescription = if (uiLanguage == AppLanguage.Spanish) "Editar historia" else "Edit story",
                                tint = if (uiState.isStoryEditMode) MaterialTheme.colorScheme.error else LocalContentColor.current
                            )
                        }
                    }
                    // Edit position button for creators in position mode or for free-play (local sandbox)
                    if ((uiState.isPositionMode && uiState.isCreator) || uiState.isFreeMode) {
                        IconButton(onClick = {
                            if (uiState.isPositionEditMode) viewModel.exitPositionEditMode()
                            else viewModel.enterPositionEditMode()
                        }) {
                            Icon(
                                if (uiState.isPositionEditMode) Icons.Default.Close else Icons.Default.Edit,
                                contentDescription = if (uiLanguage == AppLanguage.Spanish) "Editar posición" else "Edit position"
                            )
                        }
                    }
                    IconButton(onClick = { showSettingsDialog = true }) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = UiText.settings(uiLanguage)
                        )
                    }
                    // Help icon — contextual per mode
                    var showHelpDialog by remember { mutableStateOf(false) }
                    HelpIconButton(onClick = { showHelpDialog = true }, uiLanguage = uiLanguage)
                    if (showHelpDialog) {
                        val helpTitle = when {
                            uiState.isStoryMode -> HelpContent.chessStoryTitle(uiLanguage)
                            uiState.isFreeMode -> HelpContent.chessFreeTitle(uiLanguage)
                            uiState.isGuessMode  -> HelpContent.chessGuessTitle(uiLanguage)
                            uiState.isLocalBotPlay || uiState.isPositionMode -> HelpContent.chessBotTitle(uiLanguage)
                            else -> HelpContent.chessOnlineTitle(uiLanguage)
                        }
                        val helpSections = when {
                            uiState.isStoryMode -> HelpContent.chessStorySections(uiLanguage)
                            uiState.isFreeMode -> HelpContent.chessFreeSections(uiLanguage)
                            uiState.isGuessMode  -> HelpContent.chessGuessSections(uiLanguage)
                            uiState.isLocalBotPlay || uiState.isPositionMode -> HelpContent.chessBotSections(uiLanguage)
                            else -> HelpContent.chessOnlineSections(uiLanguage)
                        }
                        HelpDialog(
                            title = helpTitle,
                            sections = helpSections,
                            onDismiss = { showHelpDialog = false }
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (uiState.isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    val snapshot = uiState.gameSnapshot
                    val turn = if (uiState.isGuessMode) uiState.turn else snapshot?.turn ?: "white"
                        val isViewingHistory =
                        !uiState.isGuessMode && !uiState.isFreeMode && uiState.viewingMoveIndex < uiState.currentMoveIndex
                    val isGameFinished = "finished".equals(snapshot?.status, ignoreCase = true)
                    val isGamePending = "pending".equals(snapshot?.status, ignoreCase = true)
                    val isAtEnd = uiState.viewingMoveIndex == uiState.currentMoveIndex

                    // Game Status Info
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        if (!uiState.isGuessMode && !uiState.isFreeMode && snapshot != null) {
                            AnimatedVisibility(visible = isActionPanelExpanded) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = UiText.gameCode(uiLanguage, snapshot.gameCode),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            val context = androidx.compose.ui.platform.LocalContext.current
                                            IconButton(
                                                onClick = {
                                                    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                                    val clip = android.content.ClipData.newPlainText("Game Code", snapshot.gameCode)
                                                    clipboard.setPrimaryClip(clip)
                                                },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ContentCopy,
                                                    contentDescription = "Copy code",
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        if (snapshot.blindMode) {
                                            Text(
                                                text = UiText.blindGame(uiLanguage),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                    // History / Live indicator
                                    if (uiState.currentMoveIndex > 0) {
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = if (isViewingHistory)
                                                MaterialTheme.colorScheme.secondaryContainer
                                            else if (isGameFinished)
                                                MaterialTheme.colorScheme.tertiaryContainer
                                            else
                                                MaterialTheme.colorScheme.primaryContainer,
                                            tonalElevation = 2.dp
                                        ) {
                                            Column {
                                                Icon(
                                                    imageVector = if (isViewingHistory) Icons.Default.History else if (isGameFinished) Icons.Default.EmojiEvents else Icons.Default.LiveTv,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp),
                                                    tint = if (isViewingHistory)
                                                        MaterialTheme.colorScheme.onSecondaryContainer
                                                    else if (isGameFinished)
                                                        MaterialTheme.colorScheme.onTertiaryContainer
                                                    else
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = if (isViewingHistory)
                                                        "${uiState.viewingMoveIndex}/${uiState.currentMoveIndex}"
                                                    else if (isGameFinished)
                                                        (if (uiLanguage == AppLanguage.Spanish) "Finalizada" else "Finished")
                                                    else
                                                        (if (uiLanguage == AppLanguage.Spanish) "En vivo" else "Live"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isViewingHistory)
                                                        MaterialTheme.colorScheme.onSecondaryContainer
                                                    else if (isGameFinished)
                                                        MaterialTheme.colorScheme.onTertiaryContainer
                                                    else
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                if (isGameFinished && isAtEnd) {
                                    val winner = snapshot?.winner
                                    val winnerText = when (winner) {
                                        "white" -> UiText.gameFinishedWinner(
                                            uiLanguage,
                                            UiText.teamWhite(uiLanguage)
                                        )

                                        "black" -> UiText.gameFinishedWinner(
                                            uiLanguage,
                                            UiText.teamBlack(uiLanguage)
                                        )

                                        "draw" -> UiText.gameFinishedDraw(uiLanguage)
                                        else -> UiText.gameFinishedTitle(uiLanguage)
                                    }
                                    Text(
                                        text = winnerText,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Text(
                                        text = if (turn == "white") UiText.turnWhite(uiLanguage) else UiText.turnBlack(
                                            uiLanguage
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                }
                                AnimatedVisibility(visible = isActionPanelExpanded) {
                                    if (uiState.isLocalBotPlay) {
                                        val botTeam =
                                            if (uiState.localPlayerColor == "white") "black" else "white"
                                        val botColorName =
                                            if (botTeam == "white") UiText.teamWhite(uiLanguage)
                                                .lowercase() else UiText.teamBlack(uiLanguage)
                                                .lowercase()
                                        Text(
                                            text = UiText.botGameLabel(uiLanguage, botColorName),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                    if (!uiState.isGuessMode && !uiState.isFreeMode && descriptionText.isNotBlank()) {
                                        val moveSan = uiState.pgnMoves?.getOrNull(uiState.viewingMoveIndex - 1)?.san
                                        val descriptionHeader = if (moveSan != null) {
                                            UiText.moveDescription(uiLanguage, moveSan)
                                        } else {
                                            UiText.gameDescription(uiLanguage)
                                        }
                                        Column(modifier = Modifier.padding(top = 4.dp)) {
                                            Text(
                                                text = descriptionHeader,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = descriptionText,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(top = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (!uiState.isGuessMode && !uiState.isFreeMode && uiState.isCreator) {
                                IconButton(onClick = { showEditDescriptionDialog = true }) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = UiText.edit(uiLanguage),
                                        modifier = Modifier.size(20.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            if (uiState.isLocalBotPlay) {
                                Button(
                                    onClick = {
                                        if (uiState.isPositionMode) onExitPositions()
                                        else viewModel.stopLocalBotPlay()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary
                                    ),
                                    contentPadding = PaddingValues(
                                        horizontal = 12.dp,
                                        vertical = 4.dp
                                    ),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Icon(
                                        Icons.Default.History,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        if (uiState.isPositionMode) UiText.exitPosition(uiLanguage)
                                        else if (uiState.isOnlineHistoryBotPlay) UiText.backToHistory(uiLanguage)
                                        else UiText.backToGuess(uiLanguage),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            } else if (!uiState.isGuessMode) {
                                if (isGamePending){
                                    Text(
                                        text = UiText.notStarted(uiLanguage),
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }else if (!isGameFinished) {
                                    val noTimeLimit = snapshot?.noTimeLimit == true
                                    if (!noTimeLimit) {
                                        Text(
                                            text = UiText.timeRemaining(
                                                uiLanguage,
                                                uiState.timeLeftSec.toLong()
                                            ),
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = UiText.guessModeProgress(
                                        uiLanguage,
                                        uiState.viewingMoveIndex + 1,
                                        uiState.totalMoves
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        AnimatedVisibility(visible = isActionPanelExpanded) {
                            Column {
                                if (uiState.isLocalBotPlay) {
                                    uiState.previousMoveSan?.let { prevMove ->
                                        Text(
                                            text = UiText.lastMove(uiLanguage, prevMove),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.outline,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }
                                }

                                // Stockfish evaluation (guess mode, local bot play & free play; hidden in story mode)
                                if ((uiState.isGuessMode || uiState.isLocalBotPlay || uiState.isFreeMode) && !uiState.isStoryMode) {
                                    // If an evaluation request is in-flight, show immediate spinner + text
                                    if (uiState.isWaitingEval) {
                                        Row(modifier = Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (uiLanguage == AppLanguage.Spanish) "Analizando…" else "Analyzing…",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.outline
                                            )
                                        }
                                    } else {
                                        val eval = uiState.stockfishEval
                                        // eval siempre en perspectiva de blancas:
                                        // centipawns > 0 → blancas mejor; < 0 → negras mejor
                                        val evalText = when {
                                            eval == null -> if (uiState.isWaitingBot) "" else "…"
                                            eval.mateIn != null -> {
                                                val m = eval.mateIn
                                                if (m >= 0) "♔ M$m" else "♚ M${-m}"
                                            }
                                            eval.centipawns != null -> {
                                                val cp = eval.centipawns
                                                val abs = "%.2f".format(kotlin.math.abs(cp / 100.0))
                                                when {
                                                    cp > 30  -> "♔ $abs"
                                                    cp < -30 -> "♚ $abs"
                                                    else     -> "= $abs"
                                                }
                                            }
                                            else -> ""
                                        }
                                        if (evalText.isNotEmpty()) {
                                            val evalColor = when {
                                                eval?.mateIn != null -> if ((eval.mateIn ?: 0) >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                                (eval?.centipawns ?: 0) > 30  -> MaterialTheme.colorScheme.primary
                                                (eval?.centipawns ?: 0) < -30 -> MaterialTheme.colorScheme.error
                                                else -> MaterialTheme.colorScheme.outline
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(top = 4.dp)
                                            ) {
                                                Text(
                                                    text = evalText,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = evalColor
                                                )

                                                // Move classification adjective
                                                val classification = uiState.moveClassifications[uiState.viewingMoveIndex - 1]
                                                if (classification != null) {
                                                    val (label, color, icon) = when (classification) {
                                                        "brilliant" -> Triple(UiText.moveBrilliant(uiLanguage), Color(0xFF15abcd), Icons.Default.AutoAwesome)
                                                        "great" -> Triple(UiText.moveGreat(uiLanguage), Color(0xFF5b8bb1), Icons.Default.Star)
                                                        "best" -> Triple(UiText.moveBest(uiLanguage), Color(0xFF96bc4b), Icons.Default.CheckCircle)
                                                        "excellent" -> Triple(UiText.moveExcellent(uiLanguage), Color(0xFF96bc4b), Icons.Default.CheckCircle)
                                                        "good" -> Triple(UiText.moveGood(uiLanguage), Color(0xFF96bc4b), Icons.Default.CheckCircle)
                                                        "inaccuracy" -> Triple(UiText.moveInaccuracy(uiLanguage), Color(0xFFf0d141), Icons.Default.Info)
                                                        "mistake" -> Triple(UiText.moveMistake(uiLanguage), Color(0xFFe6912c), Icons.Default.Warning)
                                                        "blunder" -> Triple(UiText.moveBlunder(uiLanguage), Color(0xFFb33430), Icons.Default.Error)
                                                        "book" -> Triple("Book", Color(0xFF8e44ad), Icons.AutoMirrored.Filled.LibraryBooks)
                                                        else -> Triple("", MaterialTheme.colorScheme.outline, Icons.Default.RadioButtonChecked)
                                                    }
                                                    if (label.isNotEmpty()) {
                                                        Spacer(modifier = Modifier.width(12.dp))
                                                        Icon(
                                                            imageVector = icon,
                                                            contentDescription = null,
                                                            tint = color,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = label,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = color
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Current round votes (only when at live position and game not finished)
                                if (!uiState.isGuessMode && !uiState.isFreeMode && snapshot != null && !isViewingHistory && !isGameFinished && snapshot.votes.isNotEmpty()) {
                                    val votesText =
                                        snapshot.votes.entries.sortedByDescending { it.value }
                                            .joinToString(", ") { "${it.key} (${it.value})" }
                                    val myVoteText = snapshot.myVote?.let {
                                        " [${
                                            UiText.voteSubmitted(
                                                uiLanguage,
                                                it
                                            )
                                        }]"
                                    } ?: ""
                                    Text(
                                        text = UiText.teamVotes(uiLanguage) + ": " + votesText + myVoteText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }

                        if (!uiState.isGuessMode && !uiState.isFreeMode && snapshot?.status == "selection" && !isViewingHistory) {
                            val myTeam = snapshot.playerTeams[viewModel.currentUserUid]?.lowercase()
                            val isMyTurnToSelect = myTeam == snapshot.turn

                            Spacer(modifier = Modifier.height(8.dp))
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    val title =
                                        if (uiLanguage == AppLanguage.Spanish) "¡EMPATE! El rival elige" else "TIE! Opponent selects"
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    val instruction = if (isMyTurnToSelect) {
                                        if (uiLanguage == AppLanguage.Spanish) "Vota por la jugada que hará el rival:" else "Vote for the move the opponent will make:"
                                    } else {
                                        if (uiLanguage == AppLanguage.Spanish) "Esperando a que el rival elija vuestra jugada..." else "Waiting for opponent to select your move..."
                                    }
                                    Text(
                                        text = instruction,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )

                                    if (isMyTurnToSelect) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        snapshot.selectionCandidates.forEach { moveSan ->
                                            val hasVotedThis = snapshot.myVote == moveSan
                                            Button(
                                                onClick = { viewModel.submitVote(moveSan) },
                                                modifier = Modifier.fillMaxWidth()
                                                    .padding(vertical = 2.dp),
                                                enabled = !uiState.isSubmittingVote,
                                                colors = if (hasVotedThis) ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.primary
                                                )
                                                else ButtonDefaults.filledTonalButtonColors()
                                            ) {
                                                Text(moveSan)
                                                if (hasVotedThis) {
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Icon(
                                                        Icons.Default.CheckCircle,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Historical votes panel (when browsing past moves)
                        AnimatedVisibility(visible = isActionPanelExpanded) {
                            Column {
                                if (isViewingHistory && uiState.viewingMoveIndex > 0) {
                                    val historyItem =
                                        snapshot?.roundVotesHistory?.find { it.round == uiState.viewingMoveIndex }
                                    if (historyItem != null) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Card(
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(
                                                    alpha = 0.5f
                                                )
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(8.dp)) {
                                                Text(
                                                    text = if (uiLanguage == AppLanguage.Spanish)
                                                        "Votos ronda ${historyItem.round} (${historyItem.team}): ganó ${historyItem.selectedMove}"
                                                    else
                                                        "Round ${historyItem.round} votes (${historyItem.team}): won ${historyItem.selectedMove}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                                // Agrupar votos por jugada
                                                val votesByMove = historyItem.votesByUid.entries
                                                    .groupBy({ it.value }, { it.key })
                                                    .toList()
                                                    .sortedByDescending { it.second.size }

                                                votesByMove.forEach { (move, uids) ->
                                                    val playerNames = uids.map { key ->
                                                        val actualUid = key.split("_")[0]
                                                        snapshot.players[actualUid]
                                                            ?: key.take(8)
                                                    }.distinct().joinToString(", ")
                                                    Text(
                                                        text = "  $move: ${uids.size} ${if (uids.size == 1) (if (uiLanguage == AppLanguage.Spanish) "voto" else "vote") else (if (uiLanguage == AppLanguage.Spanish) "votos" else "votes")} ($playerNames)",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (!uiState.isGuessMode && !uiState.isFreeMode && snapshot != null && !isViewingHistory && snapshot.voteRound > 0) {
                                    snapshot.pgnMoves.lastOrNull()?.let { lastMove ->
                                        Text(
                                            text = UiText.lastMove(uiLanguage, lastMove),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.outline,
                                            modifier = Modifier.padding(top = 8.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (!uiState.isGuessMode && !uiState.isFreeMode && snapshot != null && snapshot.voteRound == 0 && uiState.isCreator) {
                            Button(
                                onClick = { viewModel.closeVoteRound() },
                                modifier = Modifier.padding(top = 16.dp).fillMaxWidth(),
                                enabled = !uiState.isClosingRound
                            ) {
                                if (uiState.isClosingRound) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(UiText.startGame(uiLanguage))
                                }
                            }
                        }

                        if (uiState.canTriggerBotManually) {
                            Button(
                                onClick = { viewModel.triggerBotManually() },
                                modifier = Modifier.padding(vertical = 8.dp).fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (uiLanguage == AppLanguage.Spanish) "Mover Bot" else "Move Bot")
                            }
                        }

                        // Creator "Close round" button for no-time-limit games (round >= 1, at least 1 vote)
                        if (!uiState.isGuessMode && !uiState.isFreeMode && snapshot != null
                            && snapshot.noTimeLimit
                            && snapshot.status == "active"
                            && snapshot.voteRound >= 1
                            && uiState.isCreator
                            && snapshot.votes.isNotEmpty()
                        ) {
                            Button(
                                onClick = { viewModel.closeVoteRound(force = false) },
                                modifier = Modifier.padding(top = 8.dp).fillMaxWidth(),
                                enabled = !uiState.isClosingRound
                            ) {
                                if (uiState.isClosingRound) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(UiText.closeRound(uiLanguage))
                                }
                            }
                        }

                        // Resign vote button (only in active online games, round >= 1)
                        if (!uiState.isGuessMode && !uiState.isFreeMode && !uiState.isLocalBotPlay && snapshot != null
                            && snapshot.status == "active" && snapshot.voteRound >= 1
                        ) {
                            val myUid = viewModel.currentUserUid
                            val myTeam = snapshot.playerTeams[myUid]?.lowercase()
                            if (myTeam == "white" || myTeam == "black") {
                                val resignVotesMyTeam =
                                    if (myTeam == "white") snapshot.resignVotesWhite else snapshot.resignVotesBlack
                                val teamSize =
                                    snapshot.playerTeams.values.count { it.lowercase() == myTeam }
                                val myResignVote =
                                    myUid != null && resignVotesMyTeam.contains(myUid)

                                var showResignConfirmDialog by remember { mutableStateOf(false) }

                                AnimatedVisibility(visible = isActionPanelExpanded) {
                                    Column {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        OutlinedButton(
                                            onClick = {
                                                if (myResignVote) {
                                                    viewModel.voteResign() // toggle off
                                                } else {
                                                    showResignConfirmDialog = true
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            enabled = !uiState.isSubmittingResignVote,
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = if (myResignVote) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                                            ),
                                            border = androidx.compose.foundation.BorderStroke(
                                                1.dp,
                                                if (myResignVote) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
                                            )
                                        ) {
                                            if (uiState.isSubmittingResignVote) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(
                                                        16.dp
                                                    ), strokeWidth = 2.dp
                                                )
                                            } else {
                                                val label = if (myResignVote) {
                                                    UiText.voteResignVoted(uiLanguage) + "  ✗"
                                                } else {
                                                    UiText.voteResign(uiLanguage)
                                                }
                                                Text(
                                                    text = if (resignVotesMyTeam.isEmpty()) label
                                                    else "$label  (${
                                                        UiText.voteResignCount(
                                                            uiLanguage,
                                                            resignVotesMyTeam.size,
                                                            teamSize
                                                        )
                                                    })",
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                            }
                                        }
                                    }
                                }

                                if (showResignConfirmDialog) {
                                    AlertDialog(
                                        onDismissRequest = { showResignConfirmDialog = false },
                                        title = { Text(UiText.voteResignConfirmTitle(uiLanguage)) },
                                        text = { Text(UiText.voteResignConfirmMessage(uiLanguage)) },
                                        confirmButton = {
                                            Button(
                                                onClick = {
                                                    viewModel.voteResign()
                                                    showResignConfirmDialog = false
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.error
                                                )
                                            ) {
                                                Text(UiText.voteResign(uiLanguage))
                                            }
                                        },
                                        dismissButton = {
                                            TextButton(onClick = {
                                                showResignConfirmDialog = false
                                            }) {
                                                Text(UiText.cancel(uiLanguage))
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        if (uiState.isGuessMode && !uiState.isLocalBotPlay) {
                            AnimatedVisibility(visible = isActionPanelExpanded) {
                                Column {
                                    // Story description (shown before the user plays the expected move)
                                    if (uiState.isStoryMode) {
                                        uiState.storyDescription?.let { desc ->
                                            Text(
                                                text = desc,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(top = 4.dp)
                                            )
                                        }
                                        // Button to re-show the description after it was dismissed
                                        if (uiState.storyDescription == null && uiState.lastStoryDescription != null) {
                                            TextButton(
                                                onClick = { viewModel.showLastStoryDescription() },
                                                modifier = Modifier.padding(top = 4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Info,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = if (uiLanguage == AppLanguage.Spanish) "Ver descripción" else "See description"
                                                )
                                            }
                                        }
                                    } else {
                                        uiState.hint?.let { hint ->
                                            Text(
                                                text = hint,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(top = 4.dp)
                                            )
                                        }
                                    }

                                    // ── Story creator edit panel ──────────────────────────
                                    if (uiState.isStoryMode && uiState.isCreator && uiState.isStoryEditMode) {
                                        StoryEditPanel(
                                            uiLanguage = uiLanguage,
                                            correctMoveMode = uiState.storyEditCorrectMoveMode,
                                            pendingWrongSan = uiState.storyEditPendingWrongSan,
                                            saving = uiState.storyEditSaving,
                                            saveMessage = uiState.storyEditSaveMessage,
                                            onCorrectMoveModeChange = { viewModel.setStoryEditCorrectMoveMode(it) },
                                            onSaveDescription = { lang, text -> viewModel.saveStoryMoveDescription(lang, text, uiState.storyEditPendingWrongSan) },
                                            onDismissMessage = { viewModel.clearStoryEditSaveMessage() },
                                            onSaveFen = { viewModel.saveStoryFen() },
                                            onAddMove = { viewModel.addStoryMove() },
                                            onDeleteMove = { viewModel.deleteStoryMove() }
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        uiState.previousMoveSan?.let { prevMove ->
                                            Text(
                                                text = UiText.lastMove(uiLanguage, prevMove),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.outline,
                                            )
                                        }

                                        Spacer(modifier = Modifier.weight(1f))

                                        val currentComment = uiState.currentPgnComment
                                        if (currentComment != null) {
                                            var showCommentDialog by remember {
                                                mutableStateOf(
                                                    false
                                                )
                                            }
                                            IconButton(onClick = { showCommentDialog = true }) {
                                                Icon(
                                                    Icons.AutoMirrored.Filled.Comment,
                                                    contentDescription = "Comment",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            if (showCommentDialog) {
                                                AlertDialog(
                                                    onDismissRequest = {
                                                        showCommentDialog = false
                                                    },
                                                    title = { Text("Comment") },
                                                    text = { Text(currentComment) },
                                                    confirmButton = {
                                                        TextButton(onClick = {
                                                            showCommentDialog = false
                                                        }) {
                                                            Text("OK")
                                                        }
                                                    }
                                                )
                                            }
                                        }

                                        if (uiState.currentVariations.isNotEmpty()) {
                                            var showVariationsDialog by remember {
                                                mutableStateOf(
                                                    false
                                                )
                                            }
                                            IconButton(onClick = {
                                                showVariationsDialog = true
                                            }) {
                                                Icon(
                                                    Icons.AutoMirrored.Filled.AltRoute,
                                                    contentDescription = "Variations",
                                                    tint = MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                            if (showVariationsDialog) {
                                                AlertDialog(
                                                    onDismissRequest = {
                                                        showVariationsDialog = false
                                                    },
                                                    title = { Text("Variations") },
                                                    text = {
                                                        Column {
                                                            uiState.currentVariations.forEach { variation ->
                                                                TextButton(onClick = {
                                                                    viewModel.playVariation(
                                                                        variation
                                                                    )
                                                                    showVariationsDialog = false
                                                                }) {
                                                                    Text(
                                                                        variation.firstOrNull()?.san
                                                                            ?: "???"
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    },
                                                    confirmButton = {
                                                        TextButton(onClick = {
                                                            showVariationsDialog = false
                                                        }) {
                                                            Text("Close")
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    // Score Display (Aciertos: X, Fallos: Y)
                                    Text(
                                        text = UiText.guessModeScore(
                                            uiLanguage,
                                            uiState.guessCorrectCount,
                                            uiState.guessWrongCount
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )

                                    // Warning message for parsing errors
                                    uiState.warningMessage?.let { warning ->
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Default.Warning,
                                                    contentDescription = null
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = warning,
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }


                        // Board
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            val myTeam =
                                snapshot?.playerTeams?.get(viewModel.currentUserUid) ?: "white"
                            // Board orientation logic:
                            // - In Position Mode or when playing locally against the bot, respect localPlayerColor
                            //   so the player sits at the bottom (black -> flipped true).
                            // - Otherwise, for Guess Mode keep the previous behaviour (option-driven).
                            // - Fallback: use myTeam for online games.
                            val isFlipped = when {
                                uiState.isPositionMode -> uiState.localPlayerColor == "black"
                                uiState.isLocalBotPlay -> uiState.localPlayerColor == "black"
                                uiState.isGuessMode -> when (uiState.guessModeOption) {
                                    "black" -> true                          // always flipped when guessing black
                                    "both" -> uiState.turn == "black"      // flipped when it's black's turn
                                    else -> false                         // guessing white: never flipped
                                }

                                else -> myTeam == "black"
                            }

                            // Temporary debug log: show whether the current snapshot is in blind mode
                            Log.d("ChessScreen", "Game=${snapshot?.gameId ?: "-"} blindMode=${snapshot?.blindMode ?: false}")

                            ChessBoard(
                                board = uiState.board,
                                selectedSquare = viewModel.selectedSquare,
                                validMoves = viewModel.validMoves,
                                lastMove = uiState.lastMove,
                                pieceSize = pieceSize,
                                whitePieceColor = whitePieceColor,
                                blackPieceColor = blackPieceColor,
                                lightSquareColor = lightSquareColor,
                                darkSquareColor = darkSquareColor,
                                isFlipped = isFlipped,
                                showCoordinates = showCoordinates,
                                disableDrag = uiState.boardSettings.disableDrag,
                                // If the game snapshot has blindMode=true, hide piece glyphs and show dots instead.
                                // If the game is finished, we show the pieces anyway.
                                showPieces = if (isGameFinished) true else !(uiState.gameSnapshot?.blindMode ?: false),
                                // Hide valid-move hints in blind mode unless finished
                                showValidMoves = if (isGameFinished) true else !(uiState.gameSnapshot?.blindMode ?: false),
                                // Show expected source highlight only when hint was shown
                                expectedSquare = if (uiState.guessHintShown) uiState.expectedSource else null,
                                disabledSquares = uiState.disabledGuessSquares,
                                onSquareClick = { r, c ->
                                    if (uiState.isPositionEditMode) {
                                        when {
                                            editIsEraser -> viewModel.placeEditPiece(r, c, null)
                                            editSelectedPalettePiece != null -> viewModel.placeEditPiece(r, c, editSelectedPalettePiece)
                                        }
                                    } else {
                                        viewModel.onSquareClick(r, c)
                                    }
                                }
                            )

                            if (uiState.isWaitingBot) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator()
                                }
                            }
                        }

                        // ── Piece Palette + Save (below board, edit mode only) ──────────
                        if (uiState.isPositionEditMode) {
                            val allEditPieces = listOf(
                                Piece(PieceColor.White, PieceType.King),
                                Piece(PieceColor.White, PieceType.Queen),
                                Piece(PieceColor.White, PieceType.Rook),
                                Piece(PieceColor.White, PieceType.Bishop),
                                Piece(PieceColor.White, PieceType.Knight),
                                Piece(PieceColor.White, PieceType.Pawn),
                                Piece(PieceColor.Black, PieceType.King),
                                Piece(PieceColor.Black, PieceType.Queen),
                                Piece(PieceColor.Black, PieceType.Rook),
                                Piece(PieceColor.Black, PieceType.Bishop),
                                Piece(PieceColor.Black, PieceType.Knight),
                                Piece(PieceColor.Black, PieceType.Pawn),
                            )
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text(
                                        text = if (uiLanguage == AppLanguage.Spanish) "Selecciona pieza → toca casilla" else "Select piece → tap square",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    )
                                    // White pieces row
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                        allEditPieces.take(6).forEach { piece ->
                                            val isSelected = editSelectedPalettePiece == piece && !editIsEraser
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent, RoundedCornerShape(4.dp))
                                                    .border(if (isSelected) 2.dp else 0.dp, if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(4.dp))
                                                    .clickable { editSelectedPalettePiece = piece; editIsEraser = false },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(pieceSymbol(piece), color = whitePieceColor, fontSize = 26.sp)
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    // Black pieces row
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                        allEditPieces.drop(6).forEach { piece ->
                                            val isSelected = editSelectedPalettePiece == piece && !editIsEraser
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent, RoundedCornerShape(4.dp))
                                                    .border(if (isSelected) 2.dp else 0.dp, if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(4.dp))
                                                    .clickable { editSelectedPalettePiece = piece; editIsEraser = false },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(pieceSymbol(piece), color = blackPieceColor, fontSize = 26.sp)
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        // Eraser
                                        OutlinedButton(
                                            onClick = { editIsEraser = true; editSelectedPalettePiece = null },
                                            modifier = Modifier.weight(1f),
                                            colors = if (editIsEraser) ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.errorContainer) else ButtonDefaults.outlinedButtonColors()
                                        ) {
                                            Icon(Icons.Default.Close, null, Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (uiLanguage == AppLanguage.Spanish) "Borrar" else "Erase", style = MaterialTheme.typography.labelSmall)
                                        }
                                        // Clear board
                                        OutlinedButton(onClick = { viewModel.clearEditBoard(); editSelectedPalettePiece = null; editIsEraser = false }, modifier = Modifier.weight(1f)) {
                                            Text(if (uiLanguage == AppLanguage.Spanish) "Vaciar" else "Clear", style = MaterialTheme.typography.labelSmall)
                                        }
                                        // Save / Play → in Free mode we apply locally (Jugar), otherwise open BottomSheet to save
                                        if (uiState.isFreeMode) {
                                            Button(
                                                onClick = {
                                                    viewModel.applyEditedPositionAsFreeGame(editPlayer)
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(if (uiLanguage == AppLanguage.Spanish) "Jugar" else "Play", style = MaterialTheme.typography.labelSmall)
                                            }
                                        } else {
                                            // Save → opens BottomSheet
                                            Button(
                                                onClick = { showSavePositionSheet = true },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(if (uiLanguage == AppLanguage.Spanish) "Guardar" else "Save", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Controls
                        if (uiState.isLocalBotPlay) {
                            // Local Bot Play: show navigation controls using localPositionMoveHistory
                            Column(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FilledTonalIconButton(
                                        onClick = { viewModel.previousMove() },
                                        enabled = uiState.viewingMoveIndex > 0
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                            contentDescription = "Previous move"
                                        )
                                    }

                                    TextButton(onClick = { viewModel.updateBoardForViewingIndex() }) {
                                        Icon(
                                            imageVector = Icons.Default.History,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        val total = uiState.localPositionMoveHistory.size
                                        Text(if (uiLanguage == AppLanguage.Spanish) "Historial ${uiState.viewingMoveIndex}/$total" else "History ${uiState.viewingMoveIndex}/$total")
                                    }

                                    FilledTonalIconButton(
                                        onClick = { viewModel.nextMove() },
                                        enabled = uiState.viewingMoveIndex < uiState.localPositionMoveHistory.size
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = "Next move"
                                        )
                                    }
                                }
                            }
                        } else if (uiState.isGuessMode) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledTonalIconButton(
                                    onClick = { viewModel.previousMove() },
                                    enabled = uiState.viewingMoveIndex > 0
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "Previous"
                                    )
                                }


                                FilledTonalIconButton(
                                    onClick = { viewModel.nextMove() },
                                    enabled = uiState.viewingMoveIndex < uiState.currentMoveIndex
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Next"
                                    )
                                }
                            }
                            // Heuristic analysis button (Guess mode)
                            Button(
                                onClick = { viewModel.requestHeuristicAnalysis() },
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(if (uiLanguage == AppLanguage.Spanish) "Analizar" else "Analyze")
                            }
                        } else if (!uiState.isGuessMode && !uiState.isFreeMode && uiState.currentMoveIndex > 0 && !uiState.isLocalBotPlay) {
                            // Online game history navigation
                            Column(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FilledTonalIconButton(
                                        onClick = { viewModel.navigateBack() },
                                        enabled = uiState.canGoBack
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                            contentDescription = "Previous move"
                                        )
                                    }

                                    if (isViewingHistory || (isGameFinished && isAtEnd)) {
                                        TextButton(onClick = { viewModel.updateBoardForViewingIndex() }) {
                                            Icon(
                                                imageVector = if (isGameFinished) Icons.Default.EmojiEvents else Icons.Default.LiveTv,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            val label = if (isGameFinished) {
                                                if (uiLanguage == AppLanguage.Spanish) "Resultado" else "Result"
                                            } else {
                                                if (uiLanguage == AppLanguage.Spanish) "Ir al final" else "Go to live"
                                            }
                                            Text(label)
                                        }
                                    }

                                    FilledTonalIconButton(
                                        onClick = { viewModel.navigateForward() },
                                        enabled = uiState.canGoForward
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = "Next move"
                                        )
                                    }
                                }
                            }
                        }
                        else if (uiState.isFreeMode && !uiState.isLocalBotPlay) {
                            // Free Play: show local history navigation + analyze button
                            Column(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FilledTonalIconButton(
                                        onClick = { viewModel.previousMove() },
                                        enabled = uiState.viewingMoveIndex > 0
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                            contentDescription = "Previous move"
                                        )
                                    }

                                    TextButton(onClick = { viewModel.updateBoardForViewingIndex() }) {
                                        Icon(
                                            imageVector = Icons.Default.History,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (uiLanguage == AppLanguage.Spanish) "Historial ${uiState.viewingMoveIndex}/${uiState.localPositionMoveHistory.size}" else "History ${uiState.viewingMoveIndex}/${uiState.localPositionMoveHistory.size}")
                                    }

                                    FilledTonalIconButton(
                                        onClick = { viewModel.nextMove() },
                                        enabled = uiState.viewingMoveIndex < uiState.localPositionMoveHistory.size
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = "Next move"
                                        )
                                    }
                                }

                                // Analyze button: request Stockfish eval for current board and then heuristic analysis
                                Button(
                                    onClick = {
                                        // Use only the moves that have been applied for the current viewing index
                                        val history = uiState.localPositionMoveHistory.take(uiState.viewingMoveIndex)
                                        val turnColor = if (uiState.turn == "white") PieceColor.White else PieceColor.Black
                                        val fen = ChessLogic.boardToRepetitionState(
                                            uiState.board,
                                            turnColor,
                                            history.map { it.from to it.to }
                                        )
                                        // Request eval and then run heuristic analysis when eval completes
                                        viewModel.requestEvaluation(fen, runHeuristic = true)
                                    },
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text(if (uiLanguage == AppLanguage.Spanish) "Analizar" else "Analyze")
                                }
                            }
                        }
                    }
                }
            } // end outer Column

            // ── Overlays (Success, Error, Warning) ──────────────────────────────────
            // These are now direct children of the Box, so align works correctly.

            // ── Position save success/error dialog ─────────────────────────────────
            if (uiState.positionSaveSuccess) {
                AlertDialog(
                    onDismissRequest = { viewModel.dismissPositionSave() },
                    title = { Text(if (uiLanguage == AppLanguage.Spanish) "Posición guardada" else "Position saved") },
                    text = { Text(if (uiLanguage == AppLanguage.Spanish) "La posición se ha guardado correctamente." else "The position has been saved successfully.") },
                    confirmButton = { Button(onClick = { viewModel.dismissPositionSave() }) { Text("OK") } }
                )
            }
            if (uiState.positionSaveError != null) {
                AlertDialog(
                    onDismissRequest = { viewModel.dismissPositionSave() },
                    title = { Text(if (uiLanguage == AppLanguage.Spanish) "Error al guardar" else "Save error") },
                    text = { Text(uiState.positionSaveError ?: "") },
                    confirmButton = { Button(onClick = { viewModel.dismissPositionSave() }) { Text("OK") } }
                )
            }

            // ── Vote success green overlay ──────────────────────────────────────────
            var showVoteSuccess by remember { mutableStateOf(false) }
            LaunchedEffect(uiState.voteSuccessMessage) {
                if (uiState.voteSuccessMessage != null) {
                    showVoteSuccess = true
                    delay(2500)
                    showVoteSuccess = false
                }
            }

            var showVoteError by remember { mutableStateOf(false) }
            LaunchedEffect(uiState.voteErrorMessage) {
                if (uiState.voteErrorMessage != null) {
                    showVoteError = true
                    if (!uiState.isStoryMode) {
                        delay(2500)
                        showVoteError = false
                    }
                }
            }
            AnimatedVisibility(
                visible = showVoteSuccess,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2E7D32)),
                    shape = MaterialTheme.shapes.medium,
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = uiState.voteSuccessMessage ?: "",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = showVoteError,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = MaterialTheme.shapes.medium,
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = uiState.voteErrorMessage ?: "",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        if (uiState.isStoryMode) {
                            IconButton(
                                onClick = {
                                    showVoteError = false
                                    viewModel.dismissVoteError()
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = if (uiLanguage == AppLanguage.Spanish) "Cerrar" else "Close",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
            // ── Warning orange overlay (not your turn) ─────────────────────────────
            var showWarning by remember { mutableStateOf(false) }
            LaunchedEffect(uiState.warningMessage) {
                if (uiState.warningMessage != null) {
                    showWarning = true
                    delay(2000)
                    showWarning = false
                }
            }
            AnimatedVisibility(
                visible = showWarning,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE65100)),
                    shape = MaterialTheme.shapes.medium,
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = uiState.warningMessage ?: "",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // ── Story description modal (full-screen overlay covering the board) ──
            if ((uiState.isStoryMode || uiState.isGuessMode) && uiState.storyDescription != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x88000000))
                        .clickable(onClick = { /* consume clicks behind modal */ }),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier
                            .widthIn(min = 280.dp, max = 720.dp)
                            .padding(16.dp),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                    ) {
                        Column(modifier = Modifier
                            .padding(16.dp)
                            .verticalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = uiState.storyDescription ?: "",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                if (uiState.isCreator) {
                                    TextButton(onClick = { 
                                        descriptionText = uiState.gameDescriptions[uiState.viewingMoveIndex] ?: ""
                                        showEditDescriptionDialog = true 
                                    }) {
                                        Text(UiText.edit(uiLanguage))
                                    }
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                Button(onClick = { viewModel.dismissStoryDescription() }) {
                                    Text(if (uiLanguage == AppLanguage.Spanish) "Aceptar" else "Accept")
                                }
                            }
                        }
                    }
                }
            }
        } // end outer Box

        // Dialogs
        if (showSettingsDialog) {
            SettingsDialog(
                pieceSize = pieceSize,
                whitePieceColor = whitePieceColor,
                blackPieceColor = blackPieceColor,
                lightSquareColor = lightSquareColor,
                darkSquareColor = darkSquareColor,
                showCoordinates = showCoordinates,
                uiLanguage = uiLanguage,
                isPremium = isPremium,
                whitePieceOptions = ColorOptions.WhitePiece,
                blackPieceOptions = ColorOptions.BlackPiece,
                lightSquareOptions = ColorOptions.LightSquare,
                darkSquareOptions = ColorOptions.DarkSquare,
                onUpgrade = { /* TODO */ },
                onSave = { newPieceSize, newWhite, newBlack, newLight, newDark, newCoords, newDisableDrag ->
                    pieceSize = newPieceSize
                    whitePieceColor = newWhite
                    blackPieceColor = newBlack
                    lightSquareColor = newLight
                    darkSquareColor = newDark
                    showCoordinates = newCoords
                    disableDrag = newDisableDrag
                    saveCurrentBoardSettings(
                        newPieceSize,
                        newWhite,
                        newBlack,
                        newLight,
                        newDark,
                        newCoords,
                        newDisableDrag
                    )
                },
                disableDrag = disableDrag,
                onDismiss = { showSettingsDialog = false }
            )
        }

        if (showMembersDialog) {
            val snapshot = uiState.gameSnapshot
            MembersDialog(
                uiLanguage = uiLanguage,
                players = snapshot?.players ?: emptyMap(),
                playerTeams = snapshot?.playerTeams ?: emptyMap(),
                playerEmails = snapshot?.playerEmails ?: emptyMap(),
                onDismiss = { showMembersDialog = false }
            )
        }

        if (showVotesDialog) {
            val snapshot = uiState.gameSnapshot
            VotesDialog(
                uiLanguage = uiLanguage,
                players = snapshot?.players ?: emptyMap(),
                playerTeams = snapshot?.playerTeams ?: emptyMap(),
                playerEmails = snapshot?.playerEmails ?: emptyMap(),
                playerJoinedAt = snapshot?.playerJoinedAt ?: emptyMap(),
                currentVotes = snapshot?.currentRoundVotes ?: emptyMap(),
                usersWhoHaventVoted = uiState.usersWhoHaventVoted,
                skippedPlayers = uiState.skippedPlayers,
                myUid = viewModel.currentUserUid ?: "",
                turn = snapshot?.turn ?: "white",
                maxMoves = snapshot?.maxMovesPerPlayer ?: 1,
                isGameFinished = snapshot?.status == "finished",
                onSkipPlayerTurn = { uid -> viewModel.jumpPlayer(uid) },
                onActAsStudent = { uid -> viewModel.setActingAsStudent(uid) },
                studentUids = viewModel.allUsers.collectAsState().value
                    .filter { it.teacherUid == viewModel.currentUserUid }
                    .map { it.uid },
                onDismiss = { showVotesDialog = false }
            )
        }


        if (uiState.showPositionGameOverDialog) {
            AlertDialog(
                onDismissRequest = { viewModel.dismissPositionGameOverDialog() },
                title = {
                    Text(
                        when (uiState.positionGameResult) {
                            "win" -> if (uiLanguage == AppLanguage.Spanish) "¡Ganaste! 🏆" else "You Win! 🏆"
                            "loss" -> if (uiLanguage == AppLanguage.Spanish) "Perdiste" else "You Lose"
                            else -> if (uiLanguage == AppLanguage.Spanish) "Tablas" else "Draw"
                        }
                    )
                },
                text = {
                    Text(
                        when (uiState.positionGameResult) {
                            "win" -> if (uiLanguage == AppLanguage.Spanish) "¡Jaque mate! Has ganado la partida." else "Checkmate! You won the game."
                            "loss" -> if (uiLanguage == AppLanguage.Spanish) "Jaque mate. El bot ha ganado." else "Checkmate. The bot won."
                            else -> if (uiLanguage == AppLanguage.Spanish) "La partida ha terminado en tablas." else "The game ended in a draw."
                        }
                    )
                },
                confirmButton = {
                    Button(onClick = { viewModel.dismissPositionGameOverDialog() }) {
                        Text("OK")
                    }
                }
            )
        }

        if (uiState.showGuessFinishedDialog) {
            GuessFinishedDialog(
                uiLanguage = uiLanguage,
                correctCount = uiState.guessCorrectCount,
                wrongCount = uiState.guessWrongCount,
                gameResult = uiState.guessGameResult,
                onDismiss = { viewModel.dismissGuessFinishedDialog() }
            )
        }

        var showFinishedDialog by remember { mutableStateOf(true) }
        uiState.gameSnapshot?.let { snapshot ->
            if (snapshot.status == "finished" && showFinishedDialog) {
                GameFinishedDialog(
                    uiLanguage = uiLanguage,
                    winner = snapshot.winner,
                    onDismiss = { showFinishedDialog = false }
                )
            }
        }

        if (showPlayAgainstBotDialog) {
            PlayAgainstBotDialog(
                uiLanguage = uiLanguage,
                onConfirm = { level, color ->
                    viewModel.startLocalBotPlay(level, color)
                    showPlayAgainstBotDialog = false
                },
                onDismiss = { showPlayAgainstBotDialog = false }
            )
        }

        // ── Failed Moves Dialog (Guess Mode) ────────────────────────────────────
        if (showFailedMovesDialog && uiState.guessFailedMoves.isNotEmpty()) {
            GuessFailedMovesDialog(
                uiLanguage = uiLanguage,
                failedMoves = uiState.guessFailedMoves,
                onDismiss = { showFailedMovesDialog = false }
            )
        }

        // Heuristic analysis dialog / progress (triggered by Guess mode Analyze button)
        if (uiState.isAnalyzingHeuristic) {
            AlertDialog(
                onDismissRequest = { /* non-dismissable while analyzing */ },
                title = { Text(if (uiLanguage == AppLanguage.Spanish) "Analizando…" else "Analyzing…") },
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(if (uiLanguage == AppLanguage.Spanish) "Calculando análisis heurístico..." else "Computing heuristic analysis...")
                    }
                },
                confirmButton = {}
            )
        } else if (uiState.heuristicResult != null) {
            // Tabbed dialog showing structured sections
            val result = uiState.heuristicResult!!
            var selectedTab by remember(result) { mutableStateOf(0) }
            val tabs = listOf(
                if (uiLanguage == AppLanguage.Spanish) "General" else "General",
                if (uiLanguage == AppLanguage.Spanish) "Material" else "Material",
                if (uiLanguage == AppLanguage.Spanish) "Movilidad" else "Mobility",
                if (uiLanguage == AppLanguage.Spanish) "Estructura" else "Pawn structure",
                if (uiLanguage == AppLanguage.Spanish) "Peones pasados" else "Passed pawns",
                if (uiLanguage == AppLanguage.Spanish) "Torres" else "Rooks",
                if (uiLanguage == AppLanguage.Spanish) "Amenazas" else "Threats",
                if (uiLanguage == AppLanguage.Spanish) "Seguridad rey" else "King safety"
            )

            AlertDialog(
                onDismissRequest = { viewModel.dismissHeuristicAnalysis() },
                title = { Text(if (uiLanguage == AppLanguage.Spanish) "Análisis heurístico" else "Heuristic analysis") },
                text = {
                    Column(modifier = Modifier.widthIn(min=80.dp, max = 520.dp)) {
                        // Dropdown combo to quickly jump to a tab (helpful when tab labels are hard to read)
                        var dropdownExpanded by remember { mutableStateOf(false) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(modifier = Modifier.weight(1f))
                            Button(onClick = { dropdownExpanded = true }, modifier = Modifier.padding(end = 8.dp)) {
                                Text(tabs.getOrNull(selectedTab) ?: tabs.first())
                            }
                            androidx.compose.material3.DropdownMenu(expanded = dropdownExpanded, onDismissRequest = { dropdownExpanded = false }) {
                                tabs.forEachIndexed { index, title ->
                                    DropdownMenuItem(text = { Text(title) }, onClick = { selectedTab = index; dropdownExpanded = false })
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        TabRow(selectedTabIndex = selectedTab) {
                            tabs.forEachIndexed { index, title ->
                                Tab(selected = selectedTab == index, onClick = { selectedTab = index }) {
                                    // Small representative icons instead of textual titles
                                    val icon = when (index) {
                                        0 -> Icons.Default.MoreVert          // General
                                        1 -> Icons.Default.CheckCircle       // Material
                                        2 -> Icons.AutoMirrored.Filled.AltRoute // Mobility
                                        3 -> Icons.Filled.Settings           // Pawn structure
                                        4 -> Icons.Filled.EmojiEvents       // Passed pawns
                                        5 -> Icons.Filled.History           // Rooks / files
                                        6 -> Icons.Filled.Warning           // Threats
                                        7 -> Icons.Filled.Group             // King safety
                                        else -> Icons.Default.MoreVert
                                    }
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = title,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        when (selectedTab) {
                            0 -> {
                                // General: who is winning and short summary
                                Column {
                                    // Opening detection delegated to a dedicated class so it can grow independently
                                    val openingInfo = uiState.gameSnapshot?.pgnMoves?.let {
                                        org.sergiomc.chess.domain.analysis.OpeningDetector.detectOpening(it, uiLanguage)
                                    }

                                    val evalSummary = result.evalSummary ?: run {
                                        // fallback to material balance
                                        when {
                                            result.materialBalance > 0 -> if (uiLanguage == AppLanguage.Spanish) "Blancas mejor por ${result.materialBalance} puntos" else "White better by ${result.materialBalance}"
                                            result.materialBalance < 0 -> if (uiLanguage == AppLanguage.Spanish) "Negras mejor por ${-result.materialBalance} puntos" else "Black better by ${-result.materialBalance}"
                                            else -> if (uiLanguage == AppLanguage.Spanish) "Posición igualada" else "Balanced position"
                                        }
                                    }

                                    // Show opening info if available
                                    openingInfo?.let { info ->
                                        Text(text = info, fontWeight = FontWeight.Medium)
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }

                                    Text(text = if (uiLanguage == AppLanguage.Spanish) "Resumen: " + (result.evalSummary ?: evalSummary) else "Summary: " + (result.evalSummary ?: evalSummary), fontWeight = FontWeight.SemiBold)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(text = if (uiLanguage == AppLanguage.Spanish) "Material: ${result.materialBalance}" else "Material: ${result.materialBalance}")
                                    Text(text = if (uiLanguage == AppLanguage.Spanish) "Movilidad: Blancas ${result.whiteMobility}, Negras ${result.blackMobility}" else "Mobility: White ${result.whiteMobility}, Black ${result.blackMobility}")
                                }
                            }
                            1 -> {
                                Column {
                                    Text(if (uiLanguage == AppLanguage.Spanish) "Balance material: ${result.materialBalance}" else "Material balance: ${result.materialBalance}")
                                    if (result.bishopPairPresent) Text(if (uiLanguage == AppLanguage.Spanish) "Pareja de alfiles presente" else "Bishop pair present")
                                }
                            }
                            2 -> {
                                Column {
                                    Text(if (uiLanguage == AppLanguage.Spanish) "Movilidad" else "Mobility", fontWeight = FontWeight.SemiBold)
                                    Text(if (uiLanguage == AppLanguage.Spanish) "Blancas: ${result.whiteMobility}" else "White: ${result.whiteMobility}")
                                    Text(if (uiLanguage == AppLanguage.Spanish) "Negras: ${result.blackMobility}" else "Black: ${result.blackMobility}")
                                }
                            }
                            3 -> {
                                Column {
                                    Text(if (uiLanguage == AppLanguage.Spanish) "Estructura de peones" else "Pawn structure", fontWeight = FontWeight.SemiBold)
                                    if (result.pawnStructureIssues.isEmpty()) {
                                        Text(if (uiLanguage == AppLanguage.Spanish) "Sin problemas detectados" else "No issues detected")
                                    } else {
                                        result.pawnStructureIssues.forEach { Text(org.sergiomc.chess.domain.analysis.HeuristicAnalyzer.localizePawnIssue(it, uiLanguage)) }
                                    }
                                }
                            }
                            4 -> {
                                Column {
                                    Text(if (uiLanguage == AppLanguage.Spanish) "Peones pasados" else "Passed pawns", fontWeight = FontWeight.SemiBold)
                                    Text(if (uiLanguage == AppLanguage.Spanish) "Blancas: ${result.passedWhite} (maxRank=${result.maxWhitePassedRank})" else "White: ${result.passedWhite} (maxRank=${result.maxWhitePassedRank})")
                                    Text(if (uiLanguage == AppLanguage.Spanish) "Negras: ${result.passedBlack} (maxRank=${result.maxBlackPassedRank})" else "Black: ${result.passedBlack} (maxRank=${result.maxBlackPassedRank})")
                                }
                            }
                            5 -> {
                                Column {
                                    Text(if (uiLanguage == AppLanguage.Spanish) "Torres en columnas abiertas" else "Rooks on open files", fontWeight = FontWeight.SemiBold)
                                    if (result.rooksOnOpenFiles.isEmpty()) Text(if (uiLanguage == AppLanguage.Spanish) "Ninguna" else "None") else result.rooksOnOpenFiles.forEach { Text(it) }
                                }
                            }
                            6 -> {
                                Column {
                                    Text(if (uiLanguage == AppLanguage.Spanish) "Amenazas tácticas" else "Tactical threats", fontWeight = FontWeight.SemiBold)
                                    val localized = result.tacticalThreats.map { org.sergiomc.chess.domain.analysis.HeuristicAnalyzer.localizeThreat(it, uiLanguage) }
                                    if (localized.isEmpty()) Text(if (uiLanguage == AppLanguage.Spanish) "Ninguna" else "None") else localized.forEach { Text(it) }
                                }
                            }
                            7 -> {
                                Column {
                                    Text(if (uiLanguage == AppLanguage.Spanish) "Seguridad de los reyes" else "King safety", fontWeight = FontWeight.SemiBold)
                                    Text(result.kingSafetySummary ?: if (uiLanguage == AppLanguage.Spanish) "Seguridad similar para ambos" else "Similar king safety for both")
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = { viewModel.dismissHeuristicAnalysis() }) {
                        Text(if (uiLanguage == AppLanguage.Spanish) "Cerrar" else "Close")
                    }
                }
            )
        } else if (uiState.heuristicAnalysis != null) {
            AlertDialog(
                onDismissRequest = { viewModel.dismissHeuristicAnalysis() },
                title = { Text(if (uiLanguage == AppLanguage.Spanish) "Análisis heurístico" else "Heuristic analysis") },
                text = { Text(uiState.heuristicAnalysis ?: "") },
                confirmButton = {
                    Button(onClick = { viewModel.dismissHeuristicAnalysis() }) {
                        Text(if (uiLanguage == AppLanguage.Spanish) "Cerrar" else "Close")
                    }
                }
            )
        }

        uiState.variationToShow?.let { variation ->
            AlertDialog(
                onDismissRequest = { viewModel.closeVariationPopup() },                title = { Text("Variation") },
                text = {
                    Column {
                        Text("You played a move that is part of a variation:")
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = variation.joinToString(" ") { it.san },
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        variation.firstOrNull()?.comment?.let { comment ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Comment: $comment",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.closeVariationPopup() }) {
                        Text("Continue")
                    }
                }
            )
        }

        if (uiState.showPromotionDialog) {
            val isWhite = uiState.turn == "white"
            val promotionColor = if (isWhite) PieceColor.White else PieceColor.Black

            // Use the colors from our local state that are already calculated/updated
            val displayColor = if (isWhite) whitePieceColor else blackPieceColor

            PromotionDialog(
                color = promotionColor,
                displayColor = displayColor,
                onPieceSelected = { pieceType -> viewModel.onPromotionPieceSelected(pieceType) },
                onDismiss = { viewModel.onPromotionDismissed() }
            )
        }

        // ── Save Position BottomSheet ────────────────────────────────────────────
        if (showSavePositionSheet) {
            val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
            val saveSheetCategories = remember(uiState.positionEditAllPositions) {
                uiState.positionEditAllPositions.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
            }
            val saveSheetSubcategories = remember(uiState.positionEditAllPositions, editCategory) {
                uiState.positionEditAllPositions.filter { it.category == editCategory }
                    .map { it.subcategory }.filter { it.isNotBlank() }.distinct().sorted()
            }
            ModalBottomSheet(
                onDismissRequest = { showSavePositionSheet = false },
                sheetState = sheetState
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 24.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = if (uiLanguage == AppLanguage.Spanish) "Guardar posición" else "Save position",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    // Category
                    Text(if (uiLanguage == AppLanguage.Spanish) "Categoría" else "Category",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(bottom = 4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
                        if (isAddingNewCategory) {
                            OutlinedTextField(
                                value = editCategory,
                                onValueChange = { editCategory = it },
                                modifier = Modifier.weight(1f),
                                label = { Text(if (uiLanguage == AppLanguage.Spanish) "Nueva categoría" else "New category") },
                                singleLine = true
                            )
                            IconButton(onClick = { isAddingNewCategory = false; editCategory = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Cancel")
                            }
                        } else {
                            Box(modifier = Modifier.weight(1f)) {
                                OutlinedCard(modifier = Modifier.fillMaxWidth().clickable { editCategoryExpanded = true }) {
                                    Text(
                                        text = editCategory.ifBlank { if (uiLanguage == AppLanguage.Spanish) "Seleccionar..." else "Select..." },
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                DropdownMenu(expanded = editCategoryExpanded, onDismissRequest = { editCategoryExpanded = false }) {
                                    saveSheetCategories.forEach { cat ->
                                        DropdownMenuItem(text = { Text(cat) }, onClick = { editCategory = cat; editSubcategory = ""; editCategoryExpanded = false })
                                    }
                                }
                            }
                            IconButton(onClick = { isAddingNewCategory = true; editCategory = "" }) {
                                Icon(Icons.Default.Add, contentDescription = "Add New")
                            }
                        }
                    }

                    // Subcategory
                    Text(if (uiLanguage == AppLanguage.Spanish) "Subcategoría" else "Subcategory",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(bottom = 4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
                        if (isAddingNewSubcategory) {
                            OutlinedTextField(
                                value = editSubcategory,
                                onValueChange = { editSubcategory = it },
                                modifier = Modifier.weight(1f),
                                label = { Text(if (uiLanguage == AppLanguage.Spanish) "Nueva subcategoría" else "New subcategory") },
                                singleLine = true
                            )
                            IconButton(onClick = { isAddingNewSubcategory = false; editSubcategory = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Cancel")
                            }
                        } else {
                            Box(modifier = Modifier.weight(1f)) {
                                OutlinedCard(modifier = Modifier.fillMaxWidth().clickable { editSubcategoryExpanded = true }) {
                                    Text(
                                        text = editSubcategory.ifBlank { if (uiLanguage == AppLanguage.Spanish) "Seleccionar..." else "Select..." },
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                DropdownMenu(expanded = editSubcategoryExpanded, onDismissRequest = { editSubcategoryExpanded = false }) {
                                    saveSheetSubcategories.forEach { sub ->
                                        DropdownMenuItem(text = { Text(sub) }, onClick = { editSubcategory = sub; editSubcategoryExpanded = false })
                                    }
                                }
                            }
                            IconButton(onClick = { isAddingNewSubcategory = true; editSubcategory = "" }) {
                                Icon(Icons.Default.Add, contentDescription = "Add New")
                            }
                        }
                    }

                    // Name
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text(if (uiLanguage == AppLanguage.Spanish) "Nombre" else "Name") },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        singleLine = true
                    )

                    // Description
                    OutlinedTextField(
                        value = editDescription,
                        onValueChange = { editDescription = it },
                        label = { Text(if (uiLanguage == AppLanguage.Spanish) "Descripción" else "Description") },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        maxLines = 3
                    )

                    // Player (plays as)
                    Text(if (uiLanguage == AppLanguage.Spanish) "Juega con" else "Plays as",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(bottom = 4.dp))
                    Box(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                        OutlinedCard(modifier = Modifier.fillMaxWidth().clickable { editPlayerExpanded = true }) {
                            Text(
                                text = if (editPlayer == "white") (if (uiLanguage == AppLanguage.Spanish) "Blancas" else "White") else (if (uiLanguage == AppLanguage.Spanish) "Negras" else "Black"),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        DropdownMenu(expanded = editPlayerExpanded, onDismissRequest = { editPlayerExpanded = false }) {
                            DropdownMenuItem(text = { Text(if (uiLanguage == AppLanguage.Spanish) "Blancas" else "White") }, onClick = { editPlayer = "white"; editPlayerExpanded = false })
                            DropdownMenuItem(text = { Text(if (uiLanguage == AppLanguage.Spanish) "Negras" else "Black") }, onClick = { editPlayer = "black"; editPlayerExpanded = false })
                        }
                    }

                    // Save / Apply button
                    if (uiState.isFreeMode) {
                        // In Free Play, applying the edited position should NOT save to the server.
                        // Show an OK button that accepts the position locally and lets the user play.
                        Button(
                            onClick = {
                                viewModel.applyEditedPositionAsFreeGame(editPlayer)
                                showSavePositionSheet = false
                            },
                            enabled = !uiState.isSavingPosition,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (uiLanguage == AppLanguage.Spanish) "OK" else "OK")
                        }
                    } else {
                        Button(
                            onClick = {
                                viewModel.savePositionEdit(editName, editCategory, editSubcategory, editDescription, editPlayer)
                                showSavePositionSheet = false
                            },
                            enabled = editName.isNotBlank() && !uiState.isSavingPosition,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (uiState.isSavingPosition) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (uiLanguage == AppLanguage.Spanish) "Guardar posición" else "Save position")
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun GuessFailedMovesDialog(
    uiLanguage: AppLanguage,
    failedMoves: List<GuessFailedMoveEntry>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (uiLanguage == AppLanguage.Spanish) "Movimientos fallados" else "Failed moves",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                items(failedMoves) { entry ->
                    val moveNumber = entry.moveIndex / 2 + 1
                    val isWhite = entry.moveIndex % 2 == 0
                    val turnLabel = if (isWhite)
                        if (uiLanguage == AppLanguage.Spanish) "Blancas" else "White"
                    else
                        if (uiLanguage == AppLanguage.Spanish) "Negras" else "Black"

                    val playedLabel   = if (uiLanguage == AppLanguage.Spanish) "Jugaste" else "Played"
                    val correctLabel  = if (uiLanguage == AppLanguage.Spanish) "Correcto" else "Correct"

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        Text(
                            text = "$moveNumber. $turnLabel",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))

                        // Wrong move row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$playedLabel: ${entry.actualSan}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                            if (entry.evalText.isNotEmpty()) {
                                Text(
                                    text = entry.evalText,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        entry.evalText.startsWith("♔") -> MaterialTheme.colorScheme.primary
                                        entry.evalText.startsWith("♚") -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.outline
                                    }
                                )
                            }
                        }

                        // Correct game move row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$correctLabel: ${entry.expectedSan}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                            if (entry.correctEvalText.isNotEmpty()) {
                                Text(
                                    text = entry.correctEvalText,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        entry.correctEvalText.startsWith("♔") -> MaterialTheme.colorScheme.primary
                                        entry.correctEvalText.startsWith("♚") -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.outline
                                    }
                                )
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(top = 2.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (uiLanguage == AppLanguage.Spanish) "Cerrar" else "Close")
            }
        }
    )
}

@Composable
private fun StoryEditPanel(
    uiLanguage: AppLanguage,
    correctMoveMode: Boolean,
    pendingWrongSan: String?,
    saving: Boolean,
    saveMessage: String?,
    onCorrectMoveModeChange: (Boolean) -> Unit,
    onSaveDescription: (String, String) -> Unit,
    onDismissMessage: () -> Unit,
    onSaveFen: () -> Unit,
    onAddMove: () -> Unit,
    onDeleteMove: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (uiLanguage == AppLanguage.Spanish) "Panel de Creador" else "Creator Panel",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                if (saving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                }
            }

            Spacer(Modifier.height(8.dp))

            // Global story buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onSaveFen, enabled = !saving) {
                    Text(if (uiLanguage == AppLanguage.Spanish) "Guardar FEN" else "Save FEN", fontSize = 11.sp)
                }
                TextButton(onClick = onAddMove, enabled = !saving) {
                    Text(if (uiLanguage == AppLanguage.Spanish) "Añadir Mov" else "Add Move", fontSize = 11.sp)
                }
                TextButton(
                    onClick = onDeleteMove,
                    enabled = !saving,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (uiLanguage == AppLanguage.Spanish) "Borrar Mov" else "Delete Move", fontSize = 11.sp)
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), thickness = 0.5.dp)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = correctMoveMode,
                    onCheckedChange = onCorrectMoveModeChange,
                    modifier = Modifier.scale(0.8f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (correctMoveMode) {
                        if (uiLanguage == AppLanguage.Spanish) "Editando Movimiento Correcto" else "Editing Correct Move"
                    } else {
                        if (uiLanguage == AppLanguage.Spanish) "Editando Respuestas a Fallos" else "Editing Wrong Move Responses"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (!correctMoveMode) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (pendingWrongSan != null) {
                            (if (uiLanguage == AppLanguage.Spanish) "Editando respuesta para: " else "Editing response for: ") + pendingWrongSan
                        } else {
                            if (uiLanguage == AppLanguage.Spanish) "Mueve o pulsa 'Por Defecto'" else "Move or tap 'Default'"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (pendingWrongSan != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.weight(1f).padding(top = 4.dp)
                    )
                    TextButton(
                        onClick = { onSaveDescription("es", "##DEFAULT##") },
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(if (uiLanguage == AppLanguage.Spanish) "Por Defecto" else "Default", fontSize = 10.sp)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            var textEs by remember(pendingWrongSan) { mutableStateOf("") }
            var textEn by remember(pendingWrongSan) { mutableStateOf("") }

            OutlinedTextField(
                value = textEs,
                onValueChange = { textEs = it },
                label = { Text("Descripción (ES)") },
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodySmall
            )
            Button(
                onClick = { onSaveDescription("es", textEs) },
                modifier = Modifier.align(Alignment.End),
                enabled = !saving && textEs.isNotBlank()
            ) {
                Text("Guardar ES", fontSize = 12.sp)
            }

            Spacer(Modifier.height(4.dp))

            OutlinedTextField(
                value = textEn,
                onValueChange = { textEn = it },
                label = { Text("Description (EN)") },
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodySmall
            )
            Button(
                onClick = { onSaveDescription("en", textEn) },
                modifier = Modifier.align(Alignment.End),
                enabled = !saving && textEn.isNotBlank()
            ) {
                Text("Save EN", fontSize = 12.sp)
            }

            if (saveMessage != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(4.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(saveMessage, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismissMessage, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PromotionDialog(
    color: PieceColor,
    displayColor: Color,
    onPieceSelected: (PieceType) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Promocionar peón") },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                val pieces =
                    listOf(PieceType.Queen, PieceType.Rook, PieceType.Bishop, PieceType.Knight)
                pieces.forEach { type ->
                    IconButton(onClick = { onPieceSelected(type) }) {
                        Text(
                            text = org.sergiomc.chess.presentation.ui.components.pieceSymbol(
                                Piece(color, type)
                            ),
                            color = displayColor,
                            fontSize = 40.sp
                        )
                    }
                }
            }
        },
        confirmButton = {}
    )
}
