package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText

@Composable
fun GuessFinishedDialog(
    uiLanguage: AppLanguage,
    correctCount: Int,
    wrongCount: Int,
    gameResult: String?,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.guessModeTitle(uiLanguage)) },
        text = {
            Column {
                Text(
                    text = UiText.guessModeFinished(uiLanguage, correctCount, wrongCount),
                    style = MaterialTheme.typography.bodyLarge
                )
                gameResult?.let { result ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = UiText.guessModeResult(uiLanguage, result),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(UiText.confirm(uiLanguage))
            }
        }
    )
}