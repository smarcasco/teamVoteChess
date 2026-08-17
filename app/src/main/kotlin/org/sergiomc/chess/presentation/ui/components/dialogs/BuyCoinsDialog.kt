package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import org.sergiomc.chess.AppLanguage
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

    org.sergiomc.chess.presentation.ui.components.BuyCoinsDialog(
        uiLanguage = uiLanguage,
        onWatchAd = onWatchAdClick,
        onBuyCoins = onBuyCoinsClick,
        onShowHistory = { showHistory = true },
        onDismiss = onDismiss
    )
}