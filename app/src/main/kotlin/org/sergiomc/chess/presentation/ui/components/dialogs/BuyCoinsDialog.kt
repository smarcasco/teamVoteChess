package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText
import org.sergiomc.chess.domain.model.CoinMovement

@Composable
fun BuyCoinsDialog(
    uiLanguage: AppLanguage,
    coinMovements: List<CoinMovement>,
    onWatchAdClick: () -> Unit,
    onBuyCoinsClick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var showHistory by remember { mutableStateOf(false) }

    if (showHistory) {
        CoinHistoryDialog(
            uiLanguage = uiLanguage,
            movements = coinMovements,
            onDismiss = { showHistory = false }
        )
    }

    BuyCoinsAlert(
        uiLanguage = uiLanguage,
        onWatchAd = onWatchAdClick,
        onBuyCoins = onBuyCoinsClick,
        onShowHistory = { showHistory = true },
        onDismiss = onDismiss
    )
}

@Composable
fun BuyCoinsAlert(
    uiLanguage: AppLanguage,
    onDismiss: () -> Unit,
    onWatchAd: () -> Unit,
    onBuyCoins: (String) -> Unit,
    onShowHistory: (() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.buyCoins(uiLanguage)) },
        text = {
            BuyCoinsContent(
                uiLanguage = uiLanguage,
                onWatchAd = onWatchAd,
                onBuyCoins = onBuyCoins,
                onShowHistory = onShowHistory
            )
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(UiText.cancel(uiLanguage))
            }
        }
    )
}