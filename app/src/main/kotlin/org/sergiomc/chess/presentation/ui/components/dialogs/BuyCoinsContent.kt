package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.compose.runtime.Composable
import org.sergiomc.chess.AppLanguage

@Composable
fun BuyCoinsContent(uiLanguage: AppLanguage, onWatchAd: () -> Unit, onBuyCoins: (String) -> Unit) {
    org.sergiomc.chess.presentation.ui.components.BuyCoinsContent(
        uiLanguage = uiLanguage,
        onWatchAd = onWatchAd,
        onBuyCoins = onBuyCoins
    )
}
