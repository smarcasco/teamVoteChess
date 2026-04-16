package org.sergiomc.chess.domain.model

import androidx.compose.ui.graphics.Color

object ColorOptions {
    val WhitePiece = listOf(
        ColorOption("white", Color.White),
        ColorOption("ivory", Color(0xFFFFFFF0)),
        ColorOption("gold", Color(0xFFFFD700)),
        ColorOption("gray", Color.LightGray)
    )

    val BlackPiece = listOf(
        ColorOption("black", Color.Black),
        ColorOption("blue", Color.Blue),
        ColorOption("brown", Color(0xFF4E342E)),
        ColorOption("dark_gray", Color.DarkGray)
    )

    val LightSquare = listOf(
        ColorOption("classic_light", Color(0xFFF0D9B5)),
        ColorOption("white", Color.White),
        ColorOption("sand", Color(0xFFE5E5CA)),
        ColorOption("light_blue", Color(0xFFDEE3E6)),
        ColorOption("light_gray", Color(0xFFEEEEEE))
    )

    val DarkSquare = listOf(
        ColorOption("classic_dark", Color(0xFFB58863)),
        ColorOption("black", Color.Black),
        ColorOption("brown", Color(0xFF8B4513)),
        ColorOption("blue", Color(0xFF8CA2AD)),
        ColorOption("dark_gray", Color(0xFF777777))
    )

    fun getColor(key: String, options: List<ColorOption>, default: Color): Color {
        return options.find { it.key == key }?.color ?: default
    }
}
