package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import org.sergiomc.chess.domain.model.Piece
import org.sergiomc.chess.domain.model.PieceColor
import org.sergiomc.chess.domain.model.PieceType
import org.sergiomc.chess.presentation.ui.components.contents.pieceSymbol

@Composable
fun PromotionDialog(
    color: PieceColor,
    displayColor: Color,
    onPieceSelected: (PieceType) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Promocionar peón") },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                val pieces =
                    listOf(PieceType.Queen, PieceType.Rook, PieceType.Bishop, PieceType.Knight)
                pieces.forEach { type ->
                    IconButton(onClick = { onPieceSelected(type) }) {
                        Text(
                            text = pieceSymbol(Piece(color, type)),
                            color = displayColor,
                            fontSize = 40.sp
                        )
                    }
                }
            }
        },
        confirmButton = {}
    )
}
