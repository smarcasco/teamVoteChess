package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText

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
