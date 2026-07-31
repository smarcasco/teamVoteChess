@file:Suppress("ASSIGNED_BUT_NEVER_ACCESSED_VARIABLE", "UNUSED_CHANGED_VALUE", "UNUSED_VALUE", "UNUSED_ASSIGNMENT")

package org.sergiomc.chess.presentation.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText
import org.sergiomc.chess.domain.model.ColorOption
import org.sergiomc.chess.domain.model.MoveSelectionMode
import org.sergiomc.chess.domain.model.Team

@Composable
fun SettingsDialog(
    pieceSize: Float,
    whitePieceColor: Color,
    blackPieceColor: Color,
    lightSquareColor: Color,
    darkSquareColor: Color,
    showCoordinates: Boolean = false,
    disableDrag: Boolean = false,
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
    onSave: (pieceSize: Float, whitePieceColor: Color, blackPieceColor: Color, lightSquareColor: Color, darkSquareColor: Color, showCoordinates: Boolean, disableDrag: Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    onDismiss: () -> Unit
) {
    var localPieceSize by remember { mutableFloatStateOf(pieceSize) }
    var localWhitePieceColor by remember { mutableStateOf(whitePieceColor) }
    var localBlackPieceColor by remember { mutableStateOf(blackPieceColor) }
    var localLightSquareColor by remember { mutableStateOf(lightSquareColor) }
    var localDarkSquareColor by remember { mutableStateOf(darkSquareColor) }
    var localShowCoordinates by remember { mutableStateOf(showCoordinates) }
    var localDisableDrag by remember { mutableStateOf(disableDrag) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.settings(uiLanguage)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(UiText.pieceSize(uiLanguage, (localPieceSize * 100).toInt()))
                Slider(
                    value = localPieceSize,
                    onValueChange = { localPieceSize = it },
                    valueRange = 0.25f..1.0f
                )

                ColorSelector(UiText.whitePiecesColor(uiLanguage), whitePieceOptions, localWhitePieceColor) { localWhitePieceColor = it }
                ColorSelector(UiText.blackPiecesColor(uiLanguage), blackPieceOptions, localBlackPieceColor) { localBlackPieceColor = it }
                ColorSelector(UiText.lightSquares(uiLanguage), lightSquareOptions, localLightSquareColor) { localLightSquareColor = it }
                ColorSelector(UiText.darkSquares(uiLanguage), darkSquareOptions, localDarkSquareColor) { localDarkSquareColor = it }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(UiText.showCoordinates(uiLanguage), style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = localShowCoordinates,
                        onCheckedChange = { localShowCoordinates = it }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(if (uiLanguage == AppLanguage.Spanish) "Desactivar arrastrar" else "Disable drag", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = localDisableDrag,
                        onCheckedChange = { localDisableDrag = it }
                    )
                }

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
            Button(onClick = {
                onSave(localPieceSize, localWhitePieceColor, localBlackPieceColor, localLightSquareColor, localDarkSquareColor, localShowCoordinates, localDisableDrag)
                onDismiss()
            }) {
                Text(UiText.saveChanges(uiLanguage))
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
fun PlayAgainstBotDialog(
    uiLanguage: AppLanguage,
    onConfirm: (Int, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedLevel by remember { mutableIntStateOf(1) }
    var selectedColor by remember { mutableStateOf("white") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.botOpponent(uiLanguage)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "${UiText.botLevelLabel(uiLanguage)}: ${UiText.botLevelName(uiLanguage, selectedLevel)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = selectedLevel.toFloat(),
                    onValueChange = { selectedLevel = it.toInt() },
                    valueRange = 1f..5f,
                    steps = 3
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "${UiText.selectTeam(uiLanguage)}:",
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = selectedColor == "white", onClick = { selectedColor = "white" })
                        Text(UiText.teamWhite(uiLanguage))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = selectedColor == "black", onClick = { selectedColor = "black" })
                        Text(UiText.teamBlack(uiLanguage))
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selectedLevel, selectedColor) }) {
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
fun GuessOptionsDialog(
    whiteName: String?,
    blackName: String?,
    uiLanguage: AppLanguage,
    userCoins: Int = 0,
    onWatchAd: () -> Unit = {},
    onConfirmAction: (Int, String, () -> Unit) -> Unit = { _, _, action -> action() },
    onGuessWhite: () -> Unit,
    onGuessBlack: () -> Unit,
    onGuessBoth: () -> Unit,
    onDismiss: () -> Unit
) {
    var showConfirmation by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    
    val guessCost = 10
    val hasEnoughCoins = userCoins >= guessCost

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { 
            Text(
                if (showConfirmation) {
                    if (hasEnoughCoins) UiText.confirm(uiLanguage) else UiText.attention(uiLanguage)
                } else {
                    UiText.guessMoves(uiLanguage)
                }
            )
        },
        text = {
            if (showConfirmation) {
                if (hasEnoughCoins) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(UiText.confirmActionCost(uiLanguage, guessCost))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "${if (uiLanguage == AppLanguage.Spanish) "Saldo actual" else "Current balance"}: $userCoins",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "${if (uiLanguage == AppLanguage.Spanish) "Saldo tras la acción" else "Balance after action"}: ${userCoins - guessCost}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    BuyCoinsContent(
                        uiLanguage = uiLanguage,
                        onWatchAd = onWatchAd,
                        onBuyCoins = { packId -> /* Handle purchase */ }
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    val hasRealWhite = whiteName != null && whiteName != "White"
                    val hasRealBlack = blackName != null && blackName != "Black"
                    if (hasRealWhite && hasRealBlack) {
                        Text(
                            text = "$whiteName vs $blackName",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Text(
                            text = UiText.white(uiLanguage) + ": " + (whiteName ?: UiText.unknown(uiLanguage)),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = UiText.black(uiLanguage) + ": " + (blackName ?: UiText.unknown(uiLanguage)),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Button(
                        onClick = { 
                            pendingAction = onGuessWhite
                            showConfirmation = true 
                        },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Text(UiText.guessModeGuessWhite(uiLanguage))
                    }
                    Button(
                        onClick = { 
                            pendingAction = onGuessBlack
                            showConfirmation = true 
                        },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Text(UiText.guessModeGuessBlack(uiLanguage))
                    }
                    Button(
                        onClick = { 
                            pendingAction = onGuessBoth
                            showConfirmation = true 
                        },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Text(UiText.guessModeGuessBoth(uiLanguage))
                    }
                }
            }
        },
        confirmButton = {
            if (showConfirmation && hasEnoughCoins) {
                Button(onClick = { 
                    onConfirmAction(guessCost, UiText.costGuessMode(uiLanguage)) {
                        pendingAction?.invoke()
                    }
                }) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollapsibleSection(
    title: String,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Surface(
            onClick = onToggle,
            color = Color.Transparent,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
        if (isExpanded) {
            content()
            Spacer(modifier = Modifier.height(8.dp))
        }
        HorizontalDivider(modifier = Modifier.alpha(0.3f))
    }
}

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
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = visibilityMenuExpanded) },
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

                                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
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
                                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, true)
                                                )
                                                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                                    listOf("seconds", "minutes", "hours", "days").forEach { unit ->
                                                        DropdownMenuItem(
                                                            text = { Text(unit) },
                                                            onClick = {
                                                                timeUnit = unit
                                                                expanded = false
                                                                durationValue = when (unit) {
                                                                    "seconds" -> durationValue.coerceIn(0, 60)
                                                                    "minutes" -> durationValue.coerceIn(0, 60)
                                                                    "hours" -> durationValue.coerceIn(0, 23)
                                                                    "days" -> durationValue.coerceIn(0, 7)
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
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                    Text(if (uiLanguage == AppLanguage.Spanish) "Jugar a ciegas" else "Blind play", modifier = Modifier.weight(1f))
                                    Switch(checked = blindMode, onCheckedChange = { blindMode = it })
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
fun GuessFinishedDialog(
    uiLanguage: AppLanguage,
    correctCount: Int,
    wrongCount: Int,
    gameResult: String?,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.guessModeTitle(uiLanguage)) },
        text = {
            Column {
                Text(
                    text = UiText.guessModeFinished(uiLanguage, correctCount, wrongCount),
                    style = MaterialTheme.typography.bodyLarge
                )
                gameResult?.let { result ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = UiText.guessModeResult(uiLanguage, result),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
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
    playerEmails: Map<String, String> = emptyMap(),
    currentVotes: Map<String, String>,
    usersWhoHaventVoted: List<String>,
    skippedPlayers: List<String>,
    myUid: String,
    turn: String,
    maxMoves: Int = 1,
    isGameFinished: Boolean = false,
    onSkipPlayerTurn: (String) -> Unit = {},
    onActAsStudent: (String) -> Unit = {},
    studentUids: List<String> = emptyList(),
    playerJoinedAt: Map<String, Long> = emptyMap(),
    onDismiss: () -> Unit
) {
    val myTeam = playerTeams[myUid]?.lowercase()
    
    // Cálculo centralizado del líder: el que tiene el timestamp más antiguo en el equipo
    val leaderUid = playerJoinedAt.entries
        .filter { entry -> 
            val team = playerTeams[entry.key]?.lowercase()
            team == myTeam
        }
        .minByOrNull { it.value }?.key
        
    val isUserLeader = myUid == leaderUid

    val myVotesCount = currentVotes.keys.count { it == myUid || it.startsWith("${myUid}_") }
    val hasVotedAll = myVotesCount >= maxMoves
    val isMyTeamTurn = myTeam == turn.lowercase()

    var showSkipConfirmDialog by remember { mutableStateOf<String?>(null) }
    var studentToVoteFor by remember { mutableStateOf<String?>(null) }

    if (showSkipConfirmDialog != null) {
        AlertDialog(
            onDismissRequest = { showSkipConfirmDialog = null },
            title = { Text(if (uiLanguage == AppLanguage.Spanish) "Confirmar" else "Confirm") },
            text = { Text(if (uiLanguage == AppLanguage.Spanish) "¿Seguro que quieres saltar a este jugador?" else "Are you sure you want to skip this player?") },
            confirmButton = {
                Button(onClick = {
                    onSkipPlayerTurn(showSkipConfirmDialog!!)
                    showSkipConfirmDialog = null
                }) { Text("Sí") }
            },
            dismissButton = {
                TextButton(onClick = { showSkipConfirmDialog = null }) { Text("No") }
            }
        )
    }

    if (studentToVoteFor != null) {
        AlertDialog(
            onDismissRequest = { studentToVoteFor = null },
            title = { Text(if (uiLanguage == AppLanguage.Spanish) "Votar en nombre de" else "Vote on behalf of") },
            text = { 
                Text(
                    if (uiLanguage == AppLanguage.Spanish) 
                        "¿Quieres votar en nombre de ${players[studentToVoteFor]}?" 
                    else 
                        "Do you want to vote on behalf of ${players[studentToVoteFor]}?"
                ) 
            },
            confirmButton = {
                Button(onClick = {
                    onActAsStudent(studentToVoteFor!!)
                    studentToVoteFor = null
                }) { Text("Sí") }
            },
            dismissButton = {
                TextButton(onClick = { studentToVoteFor = null }) { Text("No") }
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.teamVotes(uiLanguage)) },
        text = {
            Column(modifier = Modifier.widthIn(max = 300.dp)) {
                if (isGameFinished) {
                    var selectedTab by remember { mutableIntStateOf(if (turn.lowercase() == "white") 0 else 1) }
                    TabRow(selectedTabIndex = selectedTab) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text(UiText.teamWhite(uiLanguage)) }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text(UiText.teamBlack(uiLanguage)) }
                        )
                    }
                    val teamToShow = if (selectedTab == 0) "white" else "black"
                    VoteList(
                        teamToDisplay = teamToShow,
                        currentVotes = currentVotes,
                        usersWhoHaventVoted = emptyList(),
                        skippedPlayers = emptyList(),
                        players = players,
                        playerTeams = playerTeams,
                        playerEmails = playerEmails,
                        playerJoinedAt = playerJoinedAt,
                        uiLanguage = uiLanguage,
                        isRestricted = false,
                        myVotesCount = myVotesCount,
                        maxMoves = maxMoves,
                        onSkipPlayerTurn = {},
                        onActAsStudent = {},
                        studentUids = emptyList(),
                        myUid = myUid
                    )
                } else {
                    if (isMyTeamTurn) {
                        VoteList(
                            teamToDisplay = turn.lowercase(),
                            currentVotes = currentVotes,
                            usersWhoHaventVoted = usersWhoHaventVoted,
                            skippedPlayers = skippedPlayers,
                            players = players,
                            playerTeams  = playerTeams,
                            playerEmails = playerEmails,
                            playerJoinedAt = playerJoinedAt,
                            uiLanguage = uiLanguage,
                            isRestricted = !hasVotedAll,
                            myVotesCount = myVotesCount,
                            maxMoves = maxMoves,
                            onSkipPlayerTurn = { showSkipConfirmDialog = it },
                            onActAsStudent = { studentToVoteFor = it },
                            studentUids = studentUids,
                            myUid = myUid
                        )
                    } else {
                        Text(
                            text = if (uiLanguage == AppLanguage.Spanish)
                                "No puedes ver los votos del equipo rival hasta que termine la partida."
                            else
                                "You cannot see the opponent team's votes until the game is finished.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.outline
                        )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VoteList(
    teamToDisplay: String,
    currentVotes: Map<String, String>,
    usersWhoHaventVoted: List<String>,
    skippedPlayers: List<String>,
    players: Map<String, String>,
    playerTeams: Map<String, String>,
    playerEmails: Map<String, String> = emptyMap(),
    playerJoinedAt: Map<String, Long> = emptyMap(),
    uiLanguage: AppLanguage,
    isRestricted: Boolean,
    myVotesCount: Int,
    maxMoves: Int,
    onSkipPlayerTurn: (String) -> Unit,
    onActAsStudent: (String) -> Unit,
    studentUids: List<String> = emptyList(),
    myUid: String
) {
    val isUserLeader = playerJoinedAt.entries
        .filter { entry -> playerTeams[entry.key]?.lowercase() == teamToDisplay }
        .minByOrNull { it.value }?.key == myUid
        
    val isTeamLeader = isUserLeader // Alias para asegurar consistencia

    var showSkippedExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 400.dp)
    ) {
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

        if (maxMoves > 1) {
            item {
                Text(
                    text = UiText.yourVotesProgress(uiLanguage, myVotesCount, maxMoves),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        if (isRestricted) {
            item {
                val message = if (maxMoves > 1) UiText.mustCastAllVotes(uiLanguage) else UiText.voteMustVoteToSee(uiLanguage)
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(8.dp)
                )
            }
        } else {
            val teamUids = players.filter { playerTeams[it.key]?.lowercase() == teamToDisplay }.keys
            val votesForTeam = currentVotes.filterKeys { key ->
                val uid = key.split("_")[0]
                uid in teamUids
            }

            // 1. Votados
            if (votesForTeam.isEmpty()) {
                item {
                    Text(UiText.noVotesYet(uiLanguage), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(8.dp))
                }
            } else {
                val groupedByMove = votesForTeam.entries
                    .groupBy({ it.value }, { it.key.split("_")[0] })
                items(groupedByMove.toList()) { (move, uids) ->
                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(text = move, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                                Badge(containerColor = MaterialTheme.colorScheme.primary) { Text(uids.size.toString()) }
                            }
                        }
                    }
                }
            }

            // 2. Sin votar
            item {
                Text(
                    text = "${if (uiLanguage == AppLanguage.Spanish) "Sin votar" else "Not voted"} (${usersWhoHaventVoted.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                )
            }
            items(usersWhoHaventVoted) { uid ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        val name = players[uid]?.ifBlank { null } ?: playerEmails[uid] ?: "Unknown"
                        val isTeamLeader = playerJoinedAt.entries.filter { it.key in players.keys && playerTeams[it.key] == playerTeams[uid] }.minByOrNull { it.value }?.key == uid
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(name)
                            if (isTeamLeader) {
                                Text(
                                    text = " (Líder)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    if (isUserLeader && uid != "bot") {
                        Button(onClick = { onSkipPlayerTurn(uid) }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary), modifier = Modifier.padding(end = 4.dp)) {
                            Text(if (uiLanguage == AppLanguage.Spanish) "Saltar" else "Skip", fontSize = 10.sp)
                        }
                    }
                    if (uid in studentUids && uid != myUid) {
                        Button(onClick = { onActAsStudent(uid) }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)) {
                            Text(if (uiLanguage == AppLanguage.Spanish) "Actuar" else "Act as", fontSize = 10.sp)
                        }
                    }
                }
            }

            // 3. Saltados
            if (skippedPlayers.isNotEmpty()) {
                item {
                    CollapsibleSection(
                        title = "${if (uiLanguage == AppLanguage.Spanish) "Saltados" else "Skipped"} (${skippedPlayers.size})",
                        isExpanded = showSkippedExpanded,
                        onToggle = { showSkippedExpanded = !showSkippedExpanded }
                    ) {
                        skippedPlayers.forEach { uid ->
                            Text(players[uid] ?: "Unknown", modifier = Modifier.padding(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BuyCoinsContent(uiLanguage: AppLanguage, onWatchAd: () -> Unit, onBuyCoins: (String) -> Unit) {
    org.sergiomc.chess.presentation.ui.components.BuyCoinsContent(
        uiLanguage = uiLanguage,
        onWatchAd = onWatchAd,
        onBuyCoins = onBuyCoins
    )
}
