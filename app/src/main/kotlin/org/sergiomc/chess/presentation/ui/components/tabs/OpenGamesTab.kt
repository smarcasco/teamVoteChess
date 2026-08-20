package org.sergiomc.chess.presentation.ui.components.tabs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText
import org.sergiomc.chess.domain.model.GameMemberItem
import org.sergiomc.chess.domain.model.ParticipatedGameItem
import org.sergiomc.chess.domain.model.OpenGameItem
import kotlinx.coroutines.launch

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

private fun sortKeyForName(name: String): String {
    val trimmed = name.trim()
    return if (trimmed.isNotEmpty() && trimmed.all { it.isDigit() }) {
        trimmed.padStart(8, '0')
    } else {
        trimmed.lowercase()
    }
}
