package org.sergiomc.chess.presentation.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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
    whitePieceOptions: List<ColorOption>,
    blackPieceOptions: List<ColorOption>,
    lightSquareOptions: List<ColorOption>,
    darkSquareOptions: List<ColorOption>,
    onUpgrade: () -> Unit,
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
    members: Map<String, String>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.membersTitle(uiLanguage)) },
        text = {
            LazyColumn {
                val list = members.values.toList()
                items(list) { name ->
                    Text(name, modifier = Modifier.padding(vertical = 4.dp))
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
