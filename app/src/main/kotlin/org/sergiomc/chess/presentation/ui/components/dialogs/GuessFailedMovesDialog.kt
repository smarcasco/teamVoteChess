package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.domain.repository.GuessFailedMoveEntry

@Composable
fun GuessFailedMovesDialog(
    uiLanguage: AppLanguage,
    failedMoves: List<GuessFailedMoveEntry>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (uiLanguage == AppLanguage.Spanish) "Movimientos fallados" else "Failed moves",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                items(failedMoves) { entry ->
                    val moveNumber = entry.moveIndex / 2 + 1
                    val isWhite = entry.moveIndex % 2 == 0
                    val turnLabel = if (isWhite)
                        if (uiLanguage == AppLanguage.Spanish) "Blancas" else "White"
                    else
                        if (uiLanguage == AppLanguage.Spanish) "Negras" else "Black"

                    val playedLabel = if (uiLanguage == AppLanguage.Spanish) "Jugaste" else "Played"
                    val correctLabel = if (uiLanguage == AppLanguage.Spanish) "Correcto" else "Correct"

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        Text(
                            text = "$moveNumber. $turnLabel",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$playedLabel: ${entry.actualSan}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                            if (entry.evalText.isNotEmpty()) {
                                Text(
                                    text = entry.evalText,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        entry.evalText.startsWith("♔") -> MaterialTheme.colorScheme.primary
                                        entry.evalText.startsWith("♚") -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.outline
                                    }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$correctLabel: ${entry.expectedSan}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                            if (entry.correctEvalText.isNotEmpty()) {
                                Text(
                                    text = entry.correctEvalText,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        entry.correctEvalText.startsWith("♔") -> MaterialTheme.colorScheme.primary
                                        entry.correctEvalText.startsWith("♚") -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.outline
                                    }
                                )
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(top = 2.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (uiLanguage == AppLanguage.Spanish) "Cerrar" else "Close")
            }
        }
    )
}
