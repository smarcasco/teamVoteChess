package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText
import org.sergiomc.chess.domain.model.ColorOption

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
