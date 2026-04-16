package org.sergiomc.chess.domain.model

import androidx.compose.ui.graphics.Color

enum class PieceColor { White, Black }
enum class PieceType { King, Queen, Rook, Bishop, Knight, Pawn }
data class Piece(val color: PieceColor, val type: PieceType)

data class RoundVoteHistoryItem(
    val round: Int,
    val team: String,
    val selectedMove: String,
    val votesByUid: Map<String, String>
)

data class GuessResult(
    val index: Int,
    val expectedSan: String,
    val actualSan: String,
    val isCorrect: Boolean
)

data class ColorOption(val key: String, val color: Color)

data class BoardUiSettings(
    val pieceSize: Float,
    val whitePieceKey: String,
    val blackPieceKey: String,
    val lightSquareKey: String,
    val darkSquareKey: String
)

data class UserProfile(
    val uid: String,
    val email: String,
    val name: String,
    val lastName: String,
    val isPremium: Boolean = false
) {
    fun getDisplayName(): String {
        val fullName = listOf(name.trim(), lastName.trim())
            .filter { it.isNotBlank() }
            .joinToString(" ")
        return fullName.ifBlank { email }
    }
}

data class ParticipatedGameItem(
    val gameId: String,
    val gameCode: String,
    val gameName: String,
    val timestampMs: Long,
    val result: String,
    val isActive: Boolean,
    val createdBy: String? = null
)

data class OpenGameItem(
    val gameId: String,
    val gameCode: String,
    val gameName: String,
    val botTeam: String?
)

enum class AuthFlow {
    Login, Register, Anonymous
}

data class PgnGame(val title: String, val moves: List<String>)
