package org.sergiomc.chess.presentation.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.AppLanguage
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
