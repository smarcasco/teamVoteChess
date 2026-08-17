package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText
import org.sergiomc.chess.domain.model.CoinMovement
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun CoinHistoryDialog(
    uiLanguage: AppLanguage,
    movements: List<CoinMovement>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.coinHistoryTitle(uiLanguage)) },
        text = {
            Box(modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp)) {
                if (movements.isEmpty()) {
                    Text(
                        text = UiText.coinHistoryEmpty(uiLanguage),
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else {
                    val sortedMovements = remember(movements) {
                        movements.sortedByDescending { it.timestamp }
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(sortedMovements) { movement ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = movement.concept,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        val color = if (movement.amount >= 0) Color(0xFF4CAF50) else Color(0xFFF44336)
                                        Text(
                                            text = (if (movement.amount > 0) "+" else "") + movement.amount,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = color
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        val date = Date(movement.timestamp)
                                        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                                        Text(
                                            text = sdf.format(date),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = if (uiLanguage == AppLanguage.Spanish) {
                                                "Saldo previo: ${movement.balanceBefore}"
                                            } else {
                                                "Previous balance: ${movement.balanceBefore}"
                                            },
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Text(
                                            text = if (uiLanguage == AppLanguage.Spanish) {
                                                "Saldo final: ${movement.balanceAfter}"
                                            } else {
                                                "Final balance: ${movement.balanceAfter}"
                                            },
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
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
