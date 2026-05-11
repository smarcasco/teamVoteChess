package org.sergiomc.chess.presentation.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText

@Composable
fun BuyCoinsContent(
    uiLanguage: AppLanguage,
    onWatchAd: () -> Unit,
    onBuyCoins: (String) -> Unit,
    onShowHistory: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        // Historial de monedas
        if (onShowHistory != null) {
            Text(
                text = if (uiLanguage == AppLanguage.Spanish) "Historial de monedas" else "Coin History",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            OutlinedButton(
                onClick = onShowHistory,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.History, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(UiText.coinHistoryTitle(uiLanguage))
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Paquetes de monedas
        Text(
            text = if (uiLanguage == AppLanguage.Spanish) "Paquetes de monedas" else "Coin Packs",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        OutlinedButton(
            onClick = { onBuyCoins("coins_pack_small") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(UiText.coinPack1(uiLanguage))
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = { onBuyCoins("coins_pack_medium") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(UiText.coinPack2(uiLanguage))
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = { onBuyCoins("coins_pack_large") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(UiText.coinPack3(uiLanguage))
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Anuncios
        Text(
            text = if (uiLanguage == AppLanguage.Spanish) "Anuncios" else "Ads",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Button(
            onClick = onWatchAd,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
        ) {
            Icon(Icons.Default.MonetizationOn, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(UiText.watchAdCoins(uiLanguage))
        }
    }
}

@Composable
fun BuyCoinsDialog(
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
