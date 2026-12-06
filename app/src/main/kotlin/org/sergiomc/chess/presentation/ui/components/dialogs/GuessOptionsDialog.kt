package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText

@Composable
fun GuessOptionsDialog(
    whiteName: String?,
    blackName: String?,
    uiLanguage: AppLanguage,
    userCoins: Int = 0,
    onWatchAd: () -> Unit = {},
    onConfirmAction: (Int, String, () -> Unit) -> Unit = { _, _, action -> action() },
    onGuessWhite: () -> Unit,
    onGuessBlack: () -> Unit,
    onGuessBoth: () -> Unit,
    onGuessWinning: () -> Unit,
    onDismiss: () -> Unit
) {
    var showConfirmation by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    
    val guessCost = 10
    val hasEnoughCoins = userCoins >= guessCost

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { 
            Text(
                if (showConfirmation) {
                    if (hasEnoughCoins) UiText.confirm(uiLanguage) else UiText.attention(uiLanguage)
                } else {
                    UiText.guessMoves(uiLanguage)
                }
            )
        },
        text = {
            if (showConfirmation) {
                if (hasEnoughCoins) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(UiText.confirmActionCost(uiLanguage, guessCost))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "${if (uiLanguage == AppLanguage.Spanish) "Saldo actual" else "Current balance"}: $userCoins",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "${if (uiLanguage == AppLanguage.Spanish) "Saldo tras la acción" else "Balance after action"}: ${userCoins - guessCost}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    BuyCoinsContent(
                        uiLanguage = uiLanguage,
                        onWatchAd = onWatchAd,
                        onBuyCoins = { /* Handle purchase */ }
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    val hasRealWhite = whiteName != null && whiteName != "White"
                    val hasRealBlack = blackName != null && blackName != "Black"
                    if (hasRealWhite && hasRealBlack) {
                        Text(
                            text = "$whiteName vs $blackName",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Text(
                            text = UiText.white(uiLanguage) + ": " + (whiteName ?: UiText.unknown(uiLanguage)),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = UiText.black(uiLanguage) + ": " + (blackName ?: UiText.unknown(uiLanguage)),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Button(
                        onClick = { 
                            pendingAction = onGuessWhite
                            showConfirmation = true 
                        },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Text(UiText.guessModeGuessWhite(uiLanguage))
                    }
                    Button(
                        onClick = { 
                            pendingAction = onGuessBlack
                            showConfirmation = true 
                        },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Text(UiText.guessModeGuessBlack(uiLanguage))
                    }
                    Button(
                        onClick = { 
                            pendingAction = onGuessBoth
                            showConfirmation = true 
                        },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Text(UiText.guessModeGuessBoth(uiLanguage))
                    }
                    Button(
                        onClick = { 
                            pendingAction = onGuessWinning
                            showConfirmation = true 
                        },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Text(UiText.guessModeGuessWinning(uiLanguage))
                    }
                }
            }
        },
        confirmButton = {
            if (showConfirmation && hasEnoughCoins) {
                Button(onClick = { 
                    onConfirmAction(guessCost, UiText.costGuessMode(uiLanguage)) {
                        pendingAction?.invoke()
                    }
                }) {
                    Text(UiText.confirm(uiLanguage))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                if (showConfirmation) showConfirmation = false
                else onDismiss()
            }) {
                Text(UiText.cancel(uiLanguage))
            }
        }
    )
}
