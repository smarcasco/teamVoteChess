package org.sergiomc.chess.presentation.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
                title = { Text(uiState.gameSnapshot?.gameId ?: "Chess Game") },
                navigationIcon = {
                    IconButton(onClick = onExit) {
                        // Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showSettingsDialog = true }) {
                        // Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize()) {
                    CircularProgressIndicator()
                }
            } else if (uiState.error != null) {
                Text(text = "Error: ${uiState.error}")
                Button(onClick = { viewModel.clearError() }) {
                    Text("Dismiss")
                }
            } else {
                val snapshot = uiState.gameSnapshot
                val turn = if (uiState.isGuessMode) uiState.turn else snapshot?.turn ?: "white"

                // Game Status Info
                Row(modifier = Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Turn: $turn")
                    if (!uiState.isGuessMode) {
                        Text("Time: ${snapshot?.timeLeftSec}s")
                    } else {
                        Text("Move: ${uiState.currentMoveIndex + 1}")
                    }
                }

                ChessBoard(
                    board = uiState.board,
                    selectedSquare = viewModel.selectedSquare,
                    validMoves = viewModel.validMoves,
                    lastMove = null, // TODO: derive from pgnMoves
                    pieceSize = pieceSize,
                    whitePieceColor = whitePieceColor,
                    blackPieceColor = blackPieceColor,
                    lightSquareColor = lightSquareColor,
                    darkSquareColor = darkSquareColor,
                    onSquareClick = { r: Int, c: Int -> viewModel.onSquareClick(r, c) }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Voting Info
                snapshot?.votes?.let { votes ->
                    Text("Current Votes:")
                    votes.forEach { (move, count) ->
                        Text("$move: $count")
                    }
                }

                if (snapshot?.status == "active") {
                    Button(
                        onClick = { viewModel.closeVoteRound() },
                        enabled = !uiState.isClosingRound,
                        modifier = Modifier.fillMaxWidth().padding(8.dp)
                    ) {
                        Text("Force Close Round")
                    }
                }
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
