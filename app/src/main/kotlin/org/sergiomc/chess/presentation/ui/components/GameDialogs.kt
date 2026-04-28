package org.sergiomc.chess.presentation.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText
import org.sergiomc.chess.domain.model.ColorOption
import org.sergiomc.chess.domain.model.Team

@Composable
fun SettingsDialog(
    pieceSize: Float,
    onPieceSizeChange: (Float) -> Unit,
    whitePieceColor: Color,
    onWhitePieceColorChange: (Color) -> Unit,
    blackPieceColor: Color,
    onBlackPieceColorChange: (Color) -> Unit,
    lightSquareColor: Color,
    onLightSquareColorChange: (Color) -> Unit,
    darkSquareColor: Color,
    onDarkSquareColorChange: (Color) -> Unit,
    uiLanguage: AppLanguage,
    isPremium: Boolean,
    isTempPremiumActive: Boolean = false,
    tempPremiumExpiryMs: Long = 0L,
    whitePieceOptions: List<ColorOption>,
    blackPieceOptions: List<ColorOption>,
    lightSquareOptions: List<ColorOption>,
    darkSquareOptions: List<ColorOption>,
    onUpgrade: () -> Unit,
    onActivateTempPremium: () -> Unit = {},
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.settings(uiLanguage)) },
        text = {
            Column {
                Text(UiText.pieceSize(uiLanguage, (pieceSize * 100).toInt()))
                Slider(
                    value = pieceSize,
                    onValueChange = onPieceSizeChange,
                    valueRange = 0.5f..1.5f
                )
                
                ColorSelector(UiText.whitePiecesColor(uiLanguage), whitePieceOptions, whitePieceColor, onWhitePieceColorChange)
                ColorSelector(UiText.blackPiecesColor(uiLanguage), blackPieceOptions, blackPieceColor, onBlackPieceColorChange)
                ColorSelector(UiText.lightSquares(uiLanguage), lightSquareOptions, lightSquareColor, onLightSquareColorChange)
                ColorSelector(UiText.darkSquares(uiLanguage), darkSquareOptions, darkSquareColor, onDarkSquareColorChange)
                
                if (!isPremium) {
                    Spacer(modifier = Modifier.height(16.dp))
                    if (isTempPremiumActive) {
                        val remainingMs = tempPremiumExpiryMs - System.currentTimeMillis()
                        val remainingMin = (remainingMs / 60000).coerceAtLeast(0)
                        val remainingSec = ((remainingMs % 60000) / 1000).coerceAtLeast(0)
                        val remaining = if (remainingMin > 0) "${remainingMin}m ${remainingSec}s" else "${remainingSec}s"
                        Text(
                            text = UiText.tempPremiumActive(uiLanguage, remaining),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        OutlinedButton(onClick = onActivateTempPremium, modifier = Modifier.fillMaxWidth()) {
                            Text(UiText.tempPremiumUnlock(uiLanguage))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = onUpgrade, modifier = Modifier.fillMaxWidth()) {
                        Text(UiText.premiumBuyButton(uiLanguage))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(UiText.close(uiLanguage))
            }
        }
    )
}

@Composable
fun ColorSelector(
    label: String,
    options: List<ColorOption>,
    selectedColor: Color,
    onColorSelected: (Color) -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        LazyRow {
            items(options) { option ->
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .padding(4.dp)
                        .background(option.color, CircleShape)
                        .clickable { onColorSelected(option.color) }
                        .then(
                            if (option.color == selectedColor) 
                                Modifier.background(Color.Gray.copy(alpha = 0.5f), CircleShape) 
                            else Modifier
                        )
                )
            }
        }
    }
}

@Composable
fun GuessOptionsDialog(
    uiLanguage: AppLanguage,
    onGuessWhite: () -> Unit,
    onGuessBlack: () -> Unit,
    onGuessBoth: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.guessMoves(uiLanguage)) },
        text = {
            Column {
                Button(
                    onClick = onGuessWhite,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Text(UiText.guessModeGuessWhite(uiLanguage))
                }
                Button(
                    onClick = onGuessBlack,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Text(UiText.guessModeGuessBlack(uiLanguage))
                }
                Button(
                    onClick = onGuessBoth,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Text(UiText.guessModeGuessBoth(uiLanguage))
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(UiText.cancel(uiLanguage)) }
        }
    )
}

@Composable
fun CreateGameDialog(
    uiLanguage: AppLanguage,
    isPremium: Boolean = false,
    myTeams: List<Team> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (String, Int, String?, String, Int?, String?) -> Unit
) {
    var gameName by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf("60") }
    var selectedSide by remember { mutableStateOf("white") }
    var isBotGame by remember { mutableStateOf(false) }
    var botLevel by remember { mutableIntStateOf(1) }
    var restrictedTeamId by remember { mutableStateOf<String?>(null) }
    var isTeamsMenuExpanded by remember { mutableStateOf(false) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.createGame(uiLanguage)) },
        text = {
            Column {
                OutlinedTextField(
                    value = gameName,
                    onValueChange = { gameName = it },
                    label = { Text(UiText.gameNameLabel(uiLanguage)) },
                    placeholder = { Text(UiText.gameNamePlaceholder(uiLanguage)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { isBotGame = false }
                ) {
                    RadioButton(
                        selected = !isBotGame,
                        onClick = { isBotGame = false }
                    )
                    Text(UiText.playVsHumans(uiLanguage))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { if (isPremium) isBotGame = true }
                ) {
                    RadioButton(
                        selected = isBotGame,
                        onClick = { if (isPremium) isBotGame = true },
                        enabled = isPremium
                    )
                    Text(
                        text = UiText.playVsBot(uiLanguage),
                        color = if (isPremium) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    )
                    if (!isPremium) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "🔒",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                if (!isPremium) {
                    Text(
                        text = UiText.premiumMessage(uiLanguage),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(start = 48.dp, bottom = 4.dp)
                    )
                }

                if (isBotGame) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("${UiText.botLevelLabel(uiLanguage)}: ${UiText.botLevelName(uiLanguage, botLevel)}")
                    Slider(
                        value = botLevel.toFloat(),
                        onValueChange = { botLevel = it.toInt() },
                        valueRange = 1f..5f,
                        steps = 3
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(UiText.voteDuration(uiLanguage) + ": $duration s")
                
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf(10, 30, 60, 200).forEach { time ->
                        val isSelected = duration == time.toString()
                        FilterChip(
                            selected = isSelected,
                            onClick = { duration = time.toString() },
                            label = { Text("${time}s") }
                        )
                    }
                }

                Slider(
                    value = duration.toFloat(),
                    onValueChange = { duration = it.toInt().toString() },
                    valueRange = 10f..300f,
                    steps = 29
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
                }

                if (myTeams.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    val visibilityLabel = if (uiLanguage == AppLanguage.Spanish) "Visibilidad" else "Visibility"
                    Text(visibilityLabel, style = MaterialTheme.typography.labelMedium)
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        val selectedTeamName = myTeams.find { it.id == restrictedTeamId }?.name
                            ?: (if (uiLanguage == AppLanguage.Spanish) "Público (cualquiera puede entrar)" else "Public (anyone can join)")

                        OutlinedCard(
                            modifier = Modifier.fillMaxWidth().clickable { isTeamsMenuExpanded = true }
                        ) {
                            Text(text = selectedTeamName, modifier = Modifier.padding(16.dp))
                        }

                        DropdownMenu(
                            expanded = isTeamsMenuExpanded,
                            onDismissRequest = { isTeamsMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (uiLanguage == AppLanguage.Spanish) "Público" else "Public") },
                                onClick = {
                                    restrictedTeamId = null
                                    isTeamsMenuExpanded = false
                                }
                            )
                            myTeams.forEach { team ->
                                DropdownMenuItem(
                                    text = { Text(team.name) },
                                    onClick = {
                                        restrictedTeamId = team.id
                                        isTeamsMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { 
                val botTeam = if (isBotGame) {
                    if (selectedSide == "white") "black" else "white"
                } else null
                onConfirm(gameName, duration.toInt(), botTeam, selectedSide, if (isBotGame) botLevel else null, restrictedTeamId)
            }) {
                Text(UiText.confirm(uiLanguage))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(UiText.cancel(uiLanguage))
            }
        }
    )
}

@Composable
fun GameFinishedDialog(
    uiLanguage: AppLanguage,
    winner: String?,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.gameFinishedTitle(uiLanguage)) },
        text = {
            Text(
                when (winner) {
                    "white" -> UiText.gameFinishedWinner(uiLanguage, UiText.teamWhite(uiLanguage))
                    "black" -> UiText.gameFinishedWinner(uiLanguage, UiText.teamBlack(uiLanguage))
                    "draw" -> UiText.gameFinishedDraw(uiLanguage)
                    else -> UiText.gameFinishedTitle(uiLanguage)
                }
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(UiText.confirm(uiLanguage))
            }
        }
    )
}

@Composable
fun MembersDialog(
    uiLanguage: AppLanguage,
    players: Map<String, String>,
    playerTeams: Map<String, String>,
    playerEmails: Map<String, String> = emptyMap(),
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.membersTitle(uiLanguage)) },
        text = {
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                // White Team Section
                item {
                    Text(
                        text = UiText.membersWhite(uiLanguage),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                
                val whitePlayers = players.filter { playerTeams[it.key]?.lowercase() == "white" }
                if (whitePlayers.isEmpty()) {
                    item { Text(UiText.noMembers(uiLanguage), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 8.dp)) }
                } else {
                    items(whitePlayers.toList()) { (uid, name) ->
                        val email = playerEmails[uid]
                        Column(modifier = Modifier.padding(start = 16.dp, top = 2.dp, bottom = 2.dp)) {
                            Text(
                                text = name.ifBlank { UiText.anonymousAccess(uiLanguage) },
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (!email.isNullOrBlank()) {
                                Text(
                                    text = email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }

                // Black Team Section
                item {
                    Text(
                        text = UiText.membersBlack(uiLanguage),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }

                val blackPlayers = players.filter { playerTeams[it.key]?.lowercase() == "black" }
                if (blackPlayers.isEmpty()) {
                    item { Text(UiText.noMembers(uiLanguage), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 8.dp)) }
                } else {
                    items(blackPlayers.toList()) { (uid, name) ->
                        val email = playerEmails[uid]
                        Column(modifier = Modifier.padding(start = 16.dp, top = 2.dp, bottom = 2.dp)) {
                            Text(
                                text = name.ifBlank { UiText.anonymousAccess(uiLanguage) },
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (!email.isNullOrBlank()) {
                                Text(
                                    text = email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(UiText.close(uiLanguage))
            }
        }
    )
}

@Composable
fun VotesDialog(
    uiLanguage: AppLanguage,
    players: Map<String, String>,
    playerTeams: Map<String, String>,
    currentVotes: Map<String, String>,
    myUid: String,
    turn: String,
    onDismiss: () -> Unit
) {
    val myTeam = playerTeams[myUid]?.lowercase()
    val hasVoted = currentVotes.containsKey(myUid)
    val isMyTeamTurn = myTeam == turn.lowercase()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.teamVotes(uiLanguage)) },
        text = {
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                val teamToDisplay = turn.lowercase()
                val teamPlayers = players.filter { playerTeams[it.key]?.lowercase() == teamToDisplay }

                item {
                    val label = if (teamToDisplay == "white") UiText.membersWhite(uiLanguage) else UiText.membersBlack(uiLanguage)
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (teamToDisplay == "white") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }

                if (isMyTeamTurn && !hasVoted) {
                    item {
                        Text(
                            text = UiText.voteMustVoteToSee(uiLanguage),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                } else {
                    val votesMap = currentVotes.entries.associate { it.key to it.value }
                    if (teamPlayers.none { votesMap.containsKey(it.key) }) {
                        item { Text(UiText.noVotesYet(uiLanguage), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 8.dp)) }
                    } else {
                        items(teamPlayers.toList()) { (uid, name) ->
                            val vote = votesMap[uid]
                            if (vote != null) {
                                Text(
                                    text = "$name: $vote",
                                    modifier = Modifier.padding(start = 16.dp, top = 2.dp, bottom = 2.dp),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(UiText.close(uiLanguage))
            }
        }
    )
}
