package org.sergiomc.chess.presentation.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.*
import org.sergiomc.chess.presentation.viewmodel.ChessViewModel
import org.sergiomc.chess.presentation.ui.components.ChessBoard
import org.sergiomc.chess.presentation.ui.components.SettingsDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChessScreen(
    viewModel: ChessViewModel,
    uiLanguage: AppLanguage,
    isPremium: Boolean,
    onExit: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    
    // UI Local state (Board settings)
    var showSettingsDialog by remember { mutableStateOf(false) }
    var pieceSize by remember { mutableFloatStateOf(1.0f) }
    var whitePieceColor by remember { mutableStateOf(Color.White) }
    var blackPieceColor by remember { mutableStateOf(Color.Black) }
    var lightSquareColor by remember { mutableStateOf(Color(0xFFF0D9B5)) }
    var darkSquareColor by remember { mutableStateOf(Color(0xFFB58863)) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(uiState.gameTitle ?: uiState.gameSnapshot?.gameId ?: "Chess Game") },
                navigationIcon = {
                    IconButton(onClick = onExit) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showSettingsDialog = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                val snapshot = uiState.gameSnapshot
                val turn = if (uiState.isGuessMode) uiState.turn else snapshot?.turn ?: "white"

                // Game Status Info
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (turn == "white") UiText.turnWhite(uiLanguage) else UiText.turnBlack(uiLanguage), fontWeight = FontWeight.Bold)
                        if (!uiState.isGuessMode) {
                            Text("${UiText.timeRemaining(uiLanguage, snapshot?.timeLeftSec?.toLong() ?: 0)}s")
                        } else {
                            Text(UiText.guessModeProgress(uiLanguage, uiState.viewingMoveIndex + 1, 0))
                        }
                    }
                    
                    if (uiState.isGuessMode) {
                        uiState.hint?.let { hint ->
                            Text(
                                text = hint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        uiState.previousMoveSan?.let { prevMove ->
                            Text(
                                text = "${UiText.lastMove(uiLanguage, prevMove)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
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
                        onSquareClick = { r: Int, c: Int -> viewModel.onSquareClick(r, c) }
                    )
                }

                // Feedback Area (Correct/Wrong messages)
                if (uiState.lastMoveResult != null || uiState.error != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (uiState.lastMoveResult != null) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (uiState.lastMoveResult != null) Icons.Default.CheckCircle else Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (uiState.lastMoveResult != null) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = uiState.lastMoveResult ?: uiState.error ?: "",
                                color = if (uiState.lastMoveResult != null) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                if (uiState.isGuessMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = { viewModel.navigateBack() },
                            enabled = uiState.canGoBack
                        ) {
                            Text("<")
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        FilledTonalButton(
                            onClick = { viewModel.navigateForward() },
                            enabled = uiState.canGoForward
                        ) {
                            Text(">")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    if (showSettingsDialog) {
        SettingsDialog(
            pieceSize = pieceSize,
            onPieceSizeChange = { pieceSize = it },
            whitePieceColor = whitePieceColor,
            onWhitePieceColorChange = { whitePieceColor = it },
            blackPieceColor = blackPieceColor,
            onBlackPieceColorChange = { blackPieceColor = it },
            lightSquareColor = lightSquareColor,
            onLightSquareColorChange = { lightSquareColor = it },
            darkSquareColor = darkSquareColor,
            onDarkSquareColorChange = { darkSquareColor = it },
            uiLanguage = uiLanguage,
            isPremium = isPremium,
            whitePieceOptions = emptyList(), // TODO
            blackPieceOptions = emptyList(), // TODO
            lightSquareOptions = emptyList(), // TODO
            darkSquareOptions = emptyList(), // TODO
            onUpgrade = { /* TODO */ },
            onDismiss = { showSettingsDialog = false }
        )
    }

    uiState.gameSnapshot?.let { snapshot ->
        if (snapshot.status == "finished") {
            org.sergiomc.chess.presentation.ui.components.GameFinishedDialog(
                uiLanguage = uiLanguage,
                winner = snapshot.winner,
                onDismiss = { onExit() }
            )
        }
    }
}
