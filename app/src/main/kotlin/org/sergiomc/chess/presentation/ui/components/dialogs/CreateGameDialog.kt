package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText
import org.sergiomc.chess.domain.model.MoveSelectionMode
import org.sergiomc.chess.domain.model.Team

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateGameDialog(
    uiLanguage: AppLanguage,
    userCoins: Int = 0,
    onWatchAd: () -> Unit = {},
    onBuyCoins: () -> Unit = {},
    myTeams: List<Team> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (String, Int, String?, String, Int?, String?, MoveSelectionMode, Int, Boolean, Boolean) -> Unit,
    onFreePlay: () -> Unit = {}
) {
    var gameName by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf("60") } // Mantener para el FilterChip
    // HOISTED time states
    var timeUnit by remember { mutableStateOf("seconds") }
    var durationValue by remember { mutableIntStateOf(60) }
    var noTimeLimit by remember { mutableStateOf(false) }
    var selectedSide by remember { mutableStateOf("white") }
    var restrictedTeamId by remember { mutableStateOf<String?>(null) }
    var maxMovesPerPlayer by remember { mutableIntStateOf(1) }

    var nameExpanded by remember { mutableStateOf(true) }
    var modeExpanded by remember { mutableStateOf(true) }
    var visibilityExpanded by remember { mutableStateOf(false) }
    var durationExpanded by remember { mutableStateOf(false) }
    var teamExpanded by remember { mutableStateOf(false) }
    var movesExpanded by remember { mutableStateOf(false) }
    var advancedExpanded by remember { mutableStateOf(false) }
    var blindMode by remember { mutableStateOf(false) }

    var gameMode by remember { mutableStateOf("humans_random") }
    var botLevel by remember { mutableIntStateOf(1) }

    var showConfirmation by remember { mutableStateOf(false) }

    val isBotGame = gameMode == "bot"
    val selectionMode = when (gameMode) {
        "humans_opponent" -> MoveSelectionMode.OPPONENT_SELECT
        else -> MoveSelectionMode.RANDOM
    }

    val gameCost = if (isBotGame) 50 else 20
    val hasEnoughCoins = userCoins >= gameCost

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (showConfirmation) {
                    if (hasEnoughCoins) UiText.confirm(uiLanguage) else UiText.attention(uiLanguage)
                } else {
                    UiText.createGame(uiLanguage)
                }
            )
        },
        text = {
            if (showConfirmation) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (hasEnoughCoins) {
                        Text(UiText.confirmActionCost(uiLanguage, gameCost))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "${if (uiLanguage == AppLanguage.Spanish) "Saldo actual" else "Current balance"}: $userCoins",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "${if (uiLanguage == AppLanguage.Spanish) "Saldo tras la acción" else "Balance after action"}: ${userCoins - gameCost}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Text(
                            text = UiText.insufficientCoins(uiLanguage, gameCost),
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = onWatchAd,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Icon(Icons.Default.MonetizationOn, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(UiText.watchAdCoins(uiLanguage))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onBuyCoins,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(UiText.buyCoins(uiLanguage))
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (gameMode != "free") {
                        item {
                            CollapsibleSection(
                                title = UiText.gameNameLabel(uiLanguage),
                                isExpanded = nameExpanded,
                                onToggle = { nameExpanded = !nameExpanded }
                            ) {
                                OutlinedTextField(
                                    value = gameName,
                                    onValueChange = { gameName = it },
                                    placeholder = { Text(UiText.gameNamePlaceholder(uiLanguage)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }
                        }
                    }

                    item {
                        CollapsibleSection(
                            title = if (uiLanguage == AppLanguage.Spanish) "Modo de juego" else "Game Mode",
                            isExpanded = modeExpanded,
                            onToggle = { modeExpanded = !modeExpanded }
                        ) {
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { gameMode = "humans_random" }
                                ) {
                                    RadioButton(
                                        selected = gameMode == "humans_random",
                                        onClick = { gameMode = "humans_random" })
                                    Text(UiText.modeVsHumansRandom(uiLanguage))
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { gameMode = "humans_opponent" }
                                ) {
                                    RadioButton(
                                        selected = gameMode == "humans_opponent",
                                        onClick = { gameMode = "humans_opponent" })
                                    Text(UiText.modeVsHumansOpponent(uiLanguage))
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { gameMode = "bot" }
                                ) {
                                    RadioButton(
                                        selected = gameMode == "bot",
                                        onClick = { gameMode = "bot" }
                                    )
                                    Text(
                                        text = UiText.modeVsBot(uiLanguage),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { gameMode = "free" }
                                ) {
                                    RadioButton(
                                        selected = gameMode == "free",
                                        onClick = { gameMode = "free" }
                                    )
                                    Text(
                                        text = if (uiLanguage == AppLanguage.Spanish) "Juego libre" else "Free play",
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                if (isBotGame) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        "${UiText.botLevelLabel(uiLanguage)}: ${
                                            UiText.botLevelName(
                                                uiLanguage,
                                                botLevel
                                            )
                                        }",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Slider(
                                        value = botLevel.toFloat(),
                                        onValueChange = { botLevel = it.toInt() },
                                        valueRange = 1f..5f,
                                        steps = 3
                                    )
                                }
                            }
                        }
                    }

                    if (gameMode != "free") {
                        item {
                            var visibilityMenuExpanded by remember { mutableStateOf(false) }
                            val visibilityLabel = if (uiLanguage == AppLanguage.Spanish) "Visibilidad" else "Visibility"
                            val publicLabel = if (uiLanguage == AppLanguage.Spanish) "Pública (cualquiera puede unirse)" else "Public (anyone can join)"
                            val selectedVisibilityName = if (restrictedTeamId == null) publicLabel else (myTeams.find { it.id == restrictedTeamId }?.name ?: "")

                            CollapsibleSection(
                                title = visibilityLabel,
                                isExpanded = visibilityExpanded,
                                onToggle = { visibilityExpanded = !visibilityExpanded }
                            ) {
                                ExposedDropdownMenuBox(
                                    expanded = visibilityMenuExpanded,
                                    onExpandedChange = { visibilityMenuExpanded = it },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = selectedVisibilityName,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text(visibilityLabel) },
                                        trailingIcon = {
                                            ExposedDropdownMenuDefaults.TrailingIcon(
                                                expanded = visibilityMenuExpanded
                                            )
                                        },
                                        modifier = Modifier
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, true)
                                            .fillMaxWidth()
                                    )
                                    ExposedDropdownMenu(
                                        expanded = visibilityMenuExpanded,
                                        onDismissRequest = { visibilityMenuExpanded = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(publicLabel) },
                                            onClick = {
                                                restrictedTeamId = null
                                                visibilityMenuExpanded = false
                                            }
                                        )
                                        myTeams.forEach { team ->
                                            DropdownMenuItem(
                                                text = { Text(team.name) },
                                                onClick = {
                                                    restrictedTeamId = team.id
                                                    visibilityMenuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (gameMode != "free") {
                        item {
                            CollapsibleSection(
                                title = UiText.voteDuration(uiLanguage),
                                isExpanded = durationExpanded,
                                onToggle = { durationExpanded = !durationExpanded }
                            ) {
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { noTimeLimit = !noTimeLimit }
                                    ) {
                                        Checkbox(
                                            checked = noTimeLimit,
                                            onCheckedChange = { noTimeLimit = it }
                                        )
                                        Text(UiText.noTimeLimit(uiLanguage))
                                    }
                                    if (!noTimeLimit) {
                                        // Hoisted state used here


                                        val displayDuration = remember(durationValue, timeUnit) {
                                            val totalSeconds = when (timeUnit) {
                                                "seconds" -> durationValue
                                                "minutes" -> durationValue * 60
                                                "hours" -> durationValue * 3600
                                                "days" -> durationValue * 86400
                                                else -> durationValue
                                            }

                                            val days = totalSeconds / 86400
                                            val hours = (totalSeconds % 86400) / 3600
                                            val minutes = (totalSeconds % 3600) / 60
                                            val seconds = totalSeconds % 60

                                            buildList {
                                                if (days > 0) add("$days d")
                                                if (hours > 0) add("$hours h")
                                                if (minutes > 0) add("$minutes m")
                                                if (seconds > 0) add("$seconds s")
                                            }.joinToString(" ")
                                        }

                                        Text(
                                            text = displayDuration,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(bottom = 4.dp)
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            listOf(
                                                "1m" to 60,
                                                "10m" to 600,
                                                "1h" to 3600,
                                                "1d" to 86400
                                            ).forEach { (label, time) ->
                                                FilterChip(
                                                    selected = duration == time.toString(),
                                                    onClick = {
                                                        duration = time.toString()

                                                        // Update unit and convert value to fit unit scale
                                                        timeUnit = when {
                                                            time >= 86400 -> "days"
                                                            time >= 3600 -> "hours"
                                                            time >= 60 -> "minutes"
                                                            else -> "seconds"
                                                        }

                                                        durationValue = when (timeUnit) {
                                                            "days" -> time / 86400
                                                            "hours" -> time / 3600
                                                            "minutes" -> time / 60
                                                            else -> time
                                                        }
                                                    },
                                                    label = { Text(label) }
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            var expanded by remember { mutableStateOf(false) }
                                            ExposedDropdownMenuBox(
                                                expanded = expanded,
                                                onExpandedChange = { expanded = !expanded },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                OutlinedTextField(
                                                    value = timeUnit,
                                                    onValueChange = {},
                                                    readOnly = true,
                                                    trailingIcon = {
                                                        ExposedDropdownMenuDefaults.TrailingIcon(
                                                            expanded = expanded
                                                        )
                                                    },
                                                    modifier = Modifier.menuAnchor(
                                                        MenuAnchorType.PrimaryNotEditable,
                                                        true
                                                    )
                                                )
                                                ExposedDropdownMenu(
                                                    expanded = expanded,
                                                    onDismissRequest = { expanded = false }) {
                                                    listOf(
                                                        "seconds",
                                                        "minutes",
                                                        "hours",
                                                        "days"
                                                    ).forEach { unit ->
                                                        DropdownMenuItem(
                                                            text = { Text(unit) },
                                                            onClick = {
                                                                timeUnit = unit
                                                                expanded = false
                                                                durationValue = when (unit) {
                                                                    "seconds" -> durationValue.coerceIn(
                                                                        0,
                                                                        60
                                                                    )

                                                                    "minutes" -> durationValue.coerceIn(
                                                                        0,
                                                                        60
                                                                    )

                                                                    "hours" -> durationValue.coerceIn(
                                                                        0,
                                                                        23
                                                                    )

                                                                    "days" -> durationValue.coerceIn(
                                                                        0,
                                                                        7
                                                                    )

                                                                    else -> 0
                                                                }
                                                                duration = when (unit) {
                                                                    "seconds" -> durationValue.toString()
                                                                    "minutes" -> (durationValue * 60).toString()
                                                                    "hours" -> (durationValue * 3600).toString()
                                                                    "days" -> (durationValue * 86400).toString()
                                                                    else -> "0"
                                                                }
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        val maxVal = when (timeUnit) {
                                            "seconds" -> 60f
                                            "minutes" -> 60f
                                            "hours" -> 23f
                                            "days" -> 7f
                                            else -> 60f
                                        }

                                        Slider(
                                            value = durationValue.toFloat().coerceIn(0f, maxVal),
                                            onValueChange = {
                                                durationValue = it.toInt()
                                                duration = when (timeUnit) {
                                                    "seconds" -> durationValue.toString()
                                                    "minutes" -> (durationValue * 60).toString()
                                                    "hours" -> (durationValue * 3600).toString()
                                                    "days" -> (durationValue * 86400).toString()
                                                    else -> "0"
                                                }
                                            },
                                            valueRange = 0f..maxVal
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (gameMode != "free") {
                        item {
                            CollapsibleSection(
                                title = UiText.selectTeam(uiLanguage),
                                isExpanded = teamExpanded,
                                onToggle = { teamExpanded = !teamExpanded }
                            ) {
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedSide = "white" }
                                    ) {
                                        RadioButton(
                                            selected = selectedSide == "white",
                                            onClick = { selectedSide = "white" }
                                        )
                                        Text(UiText.teamWhite(uiLanguage))
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedSide = "black" }
                                    ) {
                                        RadioButton(
                                            selected = selectedSide == "black",
                                            onClick = { selectedSide = "black" }
                                        )
                                        Text(UiText.teamBlack(uiLanguage))
                                    }
                                }
                            }
                        }
                    }

                    if (gameMode != "free") {
                        item {
                            CollapsibleSection(
                                title = UiText.maxMovesPerPlayer(uiLanguage),
                                isExpanded = movesExpanded,
                                onToggle = { movesExpanded = !movesExpanded }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(1, 2, 3).forEach { count ->
                                        val isSelected = maxMovesPerPlayer == count
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { maxMovesPerPlayer = count },
                                            label = { Text(count.toString()) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Advanced options section (contains 'Jugar a ciegas')
                    if (gameMode != "free") {
                        item {
                            CollapsibleSection(
                                title = if (uiLanguage == AppLanguage.Spanish) "Opciones avanzadas" else "Advanced options",
                                isExpanded = advancedExpanded,
                                onToggle = { advancedExpanded = !advancedExpanded }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        if (uiLanguage == AppLanguage.Spanish) "Jugar a ciegas" else "Blind play",
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = blindMode,
                                        onCheckedChange = { blindMode = it })
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!showConfirmation && gameMode == "free") {
                Button(onClick = {
                    onFreePlay()
                }) { Text(if (uiLanguage == AppLanguage.Spanish) "Jugar" else "Play") }
            } else if (showConfirmation) {
                if (hasEnoughCoins) {
                    Button(onClick = {
                        val botTeam = if (isBotGame) {
                            if (selectedSide == "white") "black" else "white"
                        } else null

                        val totalSeconds = if (noTimeLimit) {
                            0
                        } else {
                            // Enviar como está, o si el backend necesita limitación,
                            // esto debería ser manejado por la lógica de negocio en el backend.
                            // Si el backend sigue esperando un rango pequeño, tendrás que ajustarlo allí.
                            when (timeUnit) {
                                "seconds" -> durationValue
                                "minutes" -> durationValue * 60
                                "hours" -> durationValue * 3600
                                "days" -> durationValue * 86400
                                else -> durationValue
                            }
                        }

                        onConfirm(gameName, totalSeconds, botTeam, selectedSide, if (isBotGame) botLevel else null, restrictedTeamId, selectionMode, maxMovesPerPlayer, noTimeLimit, blindMode)
                    }) {
                        Text(UiText.confirm(uiLanguage))
                    }
                }
            } else {
                Button(onClick = { showConfirmation = true }) {
                    Text(UiText.confirm(uiLanguage))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                if (showConfirmation) showConfirmation = false
                else onDismiss()
            }) {
                Text(UiText.cancel(uiLanguage))
            }
        }
    )
}