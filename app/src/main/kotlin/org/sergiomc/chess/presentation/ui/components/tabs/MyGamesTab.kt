package org.sergiomc.chess.presentation.ui.components.tabs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText
import org.sergiomc.chess.domain.model.ParticipatedGameItem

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
                val myUid = FirebaseAuth.getInstance().currentUser?.uid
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

private fun sortKeyForName(name: String): String {
    val trimmed = name.trim()
    return if (trimmed.isNotEmpty() && trimmed.all { it.isDigit() }) {
        trimmed.padStart(8, '0')
    } else {
        trimmed.lowercase()
    }
}
