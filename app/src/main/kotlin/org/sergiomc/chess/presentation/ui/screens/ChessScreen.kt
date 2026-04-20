package org.sergiomc.chess.presentation.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText
import org.sergiomc.chess.domain.model.ColorOptions
import org.sergiomc.chess.domain.model.PgnMove
import org.sergiomc.chess.presentation.ui.components.ChessBoard
import org.sergiomc.chess.presentation.ui.components.GameFinishedDialog
import org.sergiomc.chess.presentation.ui.components.MembersDialog
import org.sergiomc.chess.presentation.ui.components.SettingsDialog
import org.sergiomc.chess.presentation.viewmodel.ChessViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChessScreen(
    viewModel: ChessViewModel,
    uiLanguage: AppLanguage,
    isPremium: Boolean,
    onExit: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    
    // UI Local state (Dialogs)
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showMembersDialog by remember { mutableStateOf(false) }
    var showLeaveGameDialog by remember { mutableStateOf(false) }
    
    // Board settings state
    val boardSettings = remember { viewModel.getBoardSettings() }
    var pieceSize by remember { mutableFloatStateOf(boardSettings.pieceSize) }
    var whitePieceColor by remember { 
        mutableStateOf(ColorOptions.getColor(boardSettings.whitePieceKey, ColorOptions.WhitePiece, Color.White)) 
    }
    var blackPieceColor by remember { 
        mutableStateOf(ColorOptions.getColor(boardSettings.blackPieceKey, ColorOptions.BlackPiece, Color.Black)) 
    }
    var lightSquareColor by remember { 
        mutableStateOf(ColorOptions.getColor(boardSettings.lightSquareKey, ColorOptions.LightSquare, Color(0xFFF0D9B5))) 
    }
    var darkSquareColor by remember { 
        mutableStateOf(ColorOptions.getColor(boardSettings.darkSquareKey, ColorOptions.DarkSquare, Color(0xFFB58863))) 
    }

    // Save settings when changed
    LaunchedEffect(pieceSize, whitePieceColor, blackPieceColor, lightSquareColor, darkSquareColor) {
        val whiteKey = ColorOptions.WhitePiece.find { it.color == whitePieceColor }?.key ?: "white"
        val blackKey = ColorOptions.BlackPiece.find { it.color == blackPieceColor }?.key ?: "black"
        val lightKey = ColorOptions.LightSquare.find { it.color == lightSquareColor }?.key ?: "classic_light"
        val darkKey = ColorOptions.DarkSquare.find { it.color == darkSquareColor }?.key ?: "classic_dark"
        
        viewModel.saveBoardSettings(pieceSize, whiteKey, blackKey, lightKey, darkKey)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(uiState.gameTitle ?: uiState.gameSnapshot?.gameId ?: UiText.chessGame(uiLanguage)) },
                navigationIcon = {
                    IconButton(onClick = onExit) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = UiText.back(uiLanguage))
                    }
                },
                actions = {
                    if (!uiState.isGuessMode) {
                        val context = androidx.compose.ui.platform.LocalContext.current
                        IconButton(onClick = { 
                            val intent = android.content.Intent(context, org.sergiomc.chess.ChatActivity::class.java).apply {
                                putExtra(org.sergiomc.chess.ChatActivity.EXTRA_GAME_ID, uiState.gameSnapshot?.gameId)
                                putExtra(org.sergiomc.chess.ChatActivity.EXTRA_TEAM, uiState.gameSnapshot?.players?.get(viewModel.currentUserUid) ?: "white")
                                putExtra(org.sergiomc.chess.ChatActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                                putExtra(org.sergiomc.chess.ChatActivity.EXTRA_CURRENT_USER_NAME, uiState.gameSnapshot?.players?.get(viewModel.currentUserUid) ?: "")
                            }
                            context.startActivity(intent)
                        }) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = UiText.teamChat(uiLanguage))
                        }
                        IconButton(onClick = { showMembersDialog = true }) {
                            Icon(Icons.Default.Group, contentDescription = UiText.members(uiLanguage))
                        }
                        IconButton(onClick = { showLeaveGameDialog = true }) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = UiText.leaveGame(uiLanguage))
                        }
                    }
                    IconButton(onClick = { showSettingsDialog = true }) {
                        Icon(Icons.Filled.Settings, contentDescription = UiText.settings(uiLanguage))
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
                    if (!uiState.isGuessMode && snapshot != null) {
                        Text(
                            text = UiText.gameCode(uiLanguage, snapshot.gameCode),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (turn == "white") UiText.turnWhite(uiLanguage) else UiText.turnBlack(uiLanguage),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (!uiState.isGuessMode) {
                            Text(
                                text = UiText.timeRemaining(uiLanguage, uiState.timeLeftSec.toLong()),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        } else {
                            Text(
                                text = UiText.guessModeProgress(uiLanguage, uiState.viewingMoveIndex + 1, uiState.totalMoves),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (!uiState.isGuessMode && snapshot != null && snapshot.votes.isNotEmpty()) {
                        val votesText = snapshot.votes.entries.sortedByDescending { it.value }
                            .joinToString(", ") { "${it.key} (${it.value})" }
                        val myVoteText = snapshot.myVote?.let { " [${UiText.voteSubmitted(uiLanguage, it)}]" } ?: ""
                        Text(
                            text = UiText.teamVotes(uiLanguage) + ": " + votesText + myVoteText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    
                    if (uiState.isGuessMode) {
                        uiState.hint?.let { hint ->
                            Text(
                                text = hint,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        
                        // New: Comment and Variation icons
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
                                var showCommentDialog by remember { mutableStateOf(false) }
                                IconButton(onClick = { showCommentDialog = true }) {
                                    Icon(Icons.AutoMirrored.Filled.Comment, contentDescription = "Comment", tint = MaterialTheme.colorScheme.primary)
                                }
                                if (showCommentDialog) {
                                    AlertDialog(
                                        onDismissRequest = { showCommentDialog = false },
                                        title = { Text("Comment") },
                                        text = { Text(currentComment) },
                                        confirmButton = {
                                            TextButton(onClick = { showCommentDialog = false }) {
                                                Text("OK")
                                            }
                                        }
                                    )
                                }
                            }
                            
                            if (uiState.currentVariations.isNotEmpty()) {
                                var showVariationsDialog by remember { mutableStateOf(false) }
                                IconButton(onClick = { showVariationsDialog = true }) {
                                    Icon(Icons.AutoMirrored.Filled.AltRoute, contentDescription = "Variations", tint = MaterialTheme.colorScheme.secondary)
                                }
                                if (showVariationsDialog) {
                                    AlertDialog(
                                        onDismissRequest = { showVariationsDialog = false },
                                        title = { Text("Variations") },
                                        text = {
                                            Column {
                                                uiState.currentVariations.forEach { variation ->
                                                    val movesText = variation.take(5).joinToString(" ") { it.san } + if (variation.size > 5) "..." else ""
                                                    TextButton(onClick = { 
                                                        // This would normally navigate into the variation, 
                                                        // for now just show a simple preview
                                                    }) {
                                                        Text(movesText)
                                                    }
                                                }
                                            }
                                        },
                                        confirmButton = {
                                            TextButton(onClick = { showVariationsDialog = false }) {
                                                Text("Close")
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (!uiState.isGuessMode && uiState.isCreator && (snapshot?.voteRound ?: 0) == 0) {
                        Button(
                            onClick = { viewModel.closeVoteRound(force = true) },
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            enabled = !uiState.isClosingRound
                        ) {
                            if (uiState.isClosingRound) {
                                CircularProgressIndicator(
                                    modifier = Modifier.width(16.dp).height(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(UiText.startGame(uiLanguage))
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    val myUid = viewModel.currentUserUid
                    val myTeam = snapshot?.playerTeams?.get(myUid) ?: "white"
                    val isFlipped = myTeam.lowercase() == "black"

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
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            if (uiState.isGuessMode && uiState.error != null && uiState.canShowSolution) {
                                TextButton(onClick = { viewModel.revealSolution() }) {
                                    Text(UiText.guessModeRetryNo(uiLanguage), color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                if (uiState.isGuessMode || uiState.gameSnapshot != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalIconButton(
                            onClick = { viewModel.navigateBack() },
                            enabled = uiState.canGoBack
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                        }
                        
                        if (!uiState.isGuessMode && uiState.gameSnapshot != null) {
                            val moves = uiState.gameSnapshot?.pgnMoves ?: emptyList()
                            val currentViewIdx = uiState.viewingMoveIndex
                            val history = uiState.gameSnapshot?.roundVotesHistory ?: emptyList()
                            
                            // Si estamos viendo un movimiento pasado, mostrar info de la ronda
                            if (currentViewIdx > 0 && currentViewIdx <= moves.size) {
                                val roundNum = currentViewIdx
                                val roundHistory = history.find { it.round == roundNum }
                                if (roundHistory != null) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    ) {
                                        Text(
                                            text = "R$roundNum: ${roundHistory.selectedMove}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Votes: ${roundHistory.votesByUid.size}",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "Move $currentViewIdx: ${moves[currentViewIdx-1]}",
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else {
                                if (uiState.viewingMoveIndex < uiState.currentMoveIndex) {
                                    Button(
                                        onClick = { viewModel.updateBoardForViewingIndex() },
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    ) {
                                        Text(UiText.goToLive(uiLanguage))
                                    }
                                } else {
                                    Spacer(modifier = Modifier.width(16.dp))
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.width(16.dp))
                        }

                        FilledTonalIconButton(
                            onClick = { viewModel.navigateForward() },
                            enabled = uiState.canGoForward
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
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
            whitePieceOptions = ColorOptions.WhitePiece,
            blackPieceOptions = ColorOptions.BlackPiece,
            lightSquareOptions = ColorOptions.LightSquare,
            darkSquareOptions = ColorOptions.DarkSquare,
            onUpgrade = { /* TODO */ },
            onDismiss = { showSettingsDialog = false }
        )
    }

    if (showMembersDialog) {
        val snapshot = uiState.gameSnapshot
        MembersDialog(
            uiLanguage = uiLanguage,
            players = snapshot?.players ?: emptyMap(),
            playerTeams = snapshot?.playerTeams ?: emptyMap(),
            currentVotes = snapshot?.currentRoundVotes ?: emptyMap(),
            turn = if (uiState.isGuessMode) uiState.turn else snapshot?.turn ?: "white",
            onDismiss = { showMembersDialog = false }
        )
    }

    if (showLeaveGameDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveGameDialog = false },
            title = { Text(UiText.leaveGame(uiLanguage)) },
            text = { 
                Column {
                    Text(UiText.leaveGameConfirm(uiLanguage))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = UiText.leaveGameWarning(uiLanguage),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLeaveGameDialog = false
                        viewModel.leaveGame(onSuccess = onExit)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(UiText.confirm(uiLanguage))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveGameDialog = false }) {
                    Text(UiText.cancel(uiLanguage))
                }
            }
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

    uiState.variationToShow?.let { variation ->
        AlertDialog(
            onDismissRequest = { viewModel.closeVariationPopup() },
            title = { Text("Variation") },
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
                        Text(text = "Comment: $comment", style = MaterialTheme.typography.bodyMedium)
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
}
