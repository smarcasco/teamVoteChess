package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText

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
