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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.KingBed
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText
import org.sergiomc.chess.domain.model.ColorOptions
import org.sergiomc.chess.domain.model.Piece
import org.sergiomc.chess.domain.model.PieceColor
import org.sergiomc.chess.domain.model.PieceType
import org.sergiomc.chess.domain.usecase.ChessLogic
import org.sergiomc.chess.presentation.ui.components.contents.ChessBoard
import org.sergiomc.chess.presentation.ui.components.contents.pieceSymbol
import org.sergiomc.chess.presentation.ui.components.dialogs.*
import org.sergiomc.chess.presentation.viewmodel.ChessViewModel
import org.sergiomc.chess.presentation.viewmodel.WinningOption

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
    
    LaunchedEffect(uiState.currentMoveIndex) {
        if (uiState.showGuessFinishedDialog) {
            // Logic to handle dialog if needed
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(uiState.gameTitle ?: "Chess") },
                navigationIcon = {
                    IconButton(onClick = onExit) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    // New Winning Guess Mode Button
                    if (!uiState.isFreeMode && !uiState.isPositionMode) {
                        IconButton(onClick = { viewModel.setWinningGuessMode(!uiState.isWinningGuessMode) }) {
                            Icon(
                                imageVector = Icons.Default.BarChart,
                                contentDescription = "Guess Who is Winning",
                                tint = if (uiState.isWinningGuessMode) MaterialTheme.colorScheme.primary else LocalContentColor.current
                            )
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
                        val isGamePending = "pending".equals(uiState.gameSnapshot?.status, ignoreCase = true)
                        if (isGamePending){
                            Text(
                                text = UiText.notStarted(uiLanguage),
                                style = MaterialTheme.typography.bodyLarge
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
                    // Game Status Info
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        // Winning Guess Selection UI
                        if (uiState.isWinningGuessMode) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                IconButton(onClick = { viewModel.checkWinningGuess(WinningOption.WHITE) }) {
                                    Icon(Icons.Default.KingBed, contentDescription = "Blancas")
                                }
                                IconButton(onClick = { viewModel.checkWinningGuess(WinningOption.EQUAL) }) {
                                    Icon(Icons.Default.DragHandle, contentDescription = "Igualdad")
                                }
                                IconButton(onClick = { viewModel.checkWinningGuess(WinningOption.BLACK) }) {
                                    Icon(Icons.Default.KingBed, contentDescription = "Negras")
                                }
                            }
                            if (uiState.winningGuessResult != null) {
                                Text(
                                    text = uiState.winningGuessResult!!,
                                    modifier = Modifier.fillMaxWidth().padding(4.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        if (!uiState.isGuessMode && !uiState.isFreeMode && snapshot != null) {
                            // Rest of the game info...
                        }
                        
                        // Board Display
                        ChessBoard(
                            board = uiState.board,
                            onSquareClick = { r, c -> viewModel.onSquareClick(r, c) },
                            selectedSquare = viewModel.selectedSquare,
                            validMoves = viewModel.validMoves,
                            whitePieceColor = whitePieceColor,
                            blackPieceColor = blackPieceColor,
                            lightSquareColor = lightSquareColor,
                            darkSquareColor = darkSquareColor,
                            pieceSize = pieceSize,
                            showCoordinates = showCoordinates,
                            disableDrag = disableDrag
                        )
                    }
                }
            }
        }
    }
}
