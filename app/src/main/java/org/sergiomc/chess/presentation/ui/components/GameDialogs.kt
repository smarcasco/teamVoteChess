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
        title = { Text("Settings") },
        text = {
            Column {
                Text("Piece Size: ${pieceSize}")
                Slider(
                    value = pieceSize,
                    onValueChange = onPieceSizeChange,
                    valueRange = 0.5f..1.5f
                )
                
                ColorSelector("White Piece", whitePieceOptions, whitePieceColor, onWhitePieceColorChange)
                ColorSelector("Black Piece", blackPieceOptions, blackPieceColor, onBlackPieceColorChange)
                ColorSelector("Light Square", lightSquareOptions, lightSquareColor, onLightSquareColorChange)
                ColorSelector("Dark Square", darkSquareOptions, darkSquareColor, onDarkSquareColorChange)
                
                if (!isPremium) {
                    Button(onClick = onUpgrade) {
                        Text("Upgrade to Premium")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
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
    Column {
        Text(label)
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
        title = { Text(UiText.gameOver(uiLanguage)) },
        text = {
            Text(
                when (winner) {
                    "white" -> UiText.whiteWins(uiLanguage)
                    "black" -> UiText.blackWins(uiLanguage)
                    "draw" -> UiText.draw(uiLanguage)
                    else -> UiText.gameOver(uiLanguage)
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

fun UiText.gameOver(lang: AppLanguage): String = if (lang == AppLanguage.Spanish) "Juego Terminado" else "Game Over"
fun UiText.whiteWins(lang: AppLanguage): String = if (lang == AppLanguage.Spanish) "Ganan las blancas" else "White wins"
fun UiText.blackWins(lang: AppLanguage): String = if (lang == AppLanguage.Spanish) "Ganan las negras" else "Black wins"
fun UiText.draw(lang: AppLanguage): String = if (lang == AppLanguage.Spanish) "Tablas" else "Draw"
fun UiText.membersTitle(lang: AppLanguage): String = if (lang == AppLanguage.Spanish) "Miembros" else "Members"
