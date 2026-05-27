package org.sergiomc.chess.domain.model

import android.os.Parcelable
import androidx.compose.ui.graphics.Color
import kotlinx.parcelize.Parcelize

enum class PieceColor { White, Black }
enum class PieceType { King, Queen, Rook, Bishop, Knight, Pawn }
data class Piece(val color: PieceColor, val type: PieceType)

enum class MoveSelectionMode { RANDOM, OPPONENT_SELECT }

data class RoundVoteHistoryItem(
    val round: Int,
    val team: String,
    val selectedMove: String,
    val votesByUid: Map<String, String>
)

data class MoveGuessResult(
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
    val darkSquareKey: String,
    val showCoordinates: Boolean = false,
    val disableDrag: Boolean = false
)

data class ParticipatedGameItem(
    val gameId: String,
    val gameCode: String,
    val gameName: String,
    val timestampMs: Long,
    val result: String,
    val isActive: Boolean,
    val createdBy: String? = null,
    val whiteTeamId: String? = null,
    val blackTeamId: String? = null,
    val myTeam: String? = null,       // User's team in this game (from users/{uid}/games index)
    val noTimeLimit: Boolean = false  // Game was created without time limit
)

data class OpenGameItem(
    val gameId: String,
    val gameCode: String,
    val gameName: String,
    val botTeam: String?,
    val createdAtMs: Long = 0L
)

data class GameMemberItem(
    val uid: String,
    val name: String,
    val team: String   // "white", "black", "spectator"
)

enum class AuthFlow {
    Login, Register, Anonymous
}

data class PositionResult(
    val positionId: String = "",
    val result: String = "",   // "win", "loss", "draw"
    val moves: Int = 0,        // total half-moves (plies) until game over
    val botLevel: Int = 0
)

data class ChessPosition(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val fen: String = "",
    val player: String = "white", // "white" or "black" – which color the user plays
    val category: String = "",
    val subcategory: String = ""
)

@Parcelize
data class PgnMove(
    val san: String,
    val comment: String? = null,
    val variations: List<List<PgnMove>> = emptyList()
) : Parcelable

// Added `result` (PGN Result tag) so callers can show who won/draw when selecting games
data class PgnGame(
    val title: String,
    val whitePlayer: String,
    val blackPlayer: String,
    val moves: List<PgnMove>,
    val result: String? = null
)
