package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText

// ─── Data model ──────────────────────────────────────────────────────────────

data class HelpSection(val title: String, val body: String)

// ─── Dialog ──────────────────────────────────────────────────────────────────

@Composable
fun HelpDialog(
    title: String,
    sections: List<HelpSection>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                sections.forEach { section ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = section.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = section.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(thickness = 0.5.dp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("OK")
            }
        }
    )
}

// ─── Help icon button (reusable) ─────────────────────────────────────────────

@Composable
fun HelpIconButton(onClick: () -> Unit, uiLanguage: AppLanguage) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
            contentDescription = UiText.t(uiLanguage, "help"),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ─── Help content per screen ─────────────────────────────────────────────────

object HelpContent {

    fun loginTitle(lang: AppLanguage) = UiText.t(lang, "help_title_login")

    fun loginSections(lang: AppLanguage): List<HelpSection> = listOf(
        HelpSection(UiText.t(lang, "help_login_sec1_title"), UiText.t(lang, "help_login_sec1_body")),
        HelpSection(UiText.t(lang, "help_login_sec2_title"), UiText.t(lang, "help_login_sec2_body")),
        HelpSection(UiText.t(lang, "help_login_sec3_title"), UiText.t(lang, "help_login_sec3_body")),
        HelpSection(UiText.t(lang, "help_login_sec4_title"), UiText.t(lang, "help_login_sec4_body"))
    )

    // ── HomeScreen ────────────────────────────────────────────────────────────

    fun homeTitle(lang: AppLanguage) = UiText.t(lang, "help_title_home")

    fun homeSections(lang: AppLanguage): List<HelpSection> = listOf(
        HelpSection(UiText.t(lang, "help_home_sec1_title"), UiText.t(lang, "help_home_sec1_body")),
        HelpSection(UiText.t(lang, "help_home_sec2_title"), UiText.t(lang, "help_home_sec2_body")),
        HelpSection(UiText.t(lang, "help_home_sec3_title"), UiText.t(lang, "help_home_sec3_body")),
        HelpSection(UiText.t(lang, "help_home_sec4_title"), UiText.t(lang, "help_home_sec4_body")),
        HelpSection(UiText.t(lang, "help_home_sec5_title"), UiText.t(lang, "help_home_sec5_body")),
        HelpSection(UiText.t(lang, "help_home_sec6_title"), UiText.t(lang, "help_home_sec6_body")),
        HelpSection(UiText.t(lang, "help_home_sec7_title"), UiText.t(lang, "help_home_sec7_body"))
    )

    // ── ChessScreen — Online mode ─────────────────────────────────────────────

    fun chessOnlineTitle(lang: AppLanguage) = UiText.t(lang, "help_title_online")

    fun chessOnlineSections(lang: AppLanguage): List<HelpSection> = listOf(
        HelpSection(UiText.t(lang, "help_online_sec1_title"), UiText.t(lang, "help_online_sec1_body")),
        HelpSection(UiText.t(lang, "help_online_sec2_title"), UiText.t(lang, "help_online_sec2_body")),
        HelpSection(UiText.t(lang, "help_online_sec3_title"), UiText.t(lang, "help_online_sec3_body")),
        HelpSection(UiText.t(lang, "help_online_sec4_title"), UiText.t(lang, "help_online_sec4_body")),
        HelpSection(UiText.t(lang, "help_online_sec5_title"), UiText.t(lang, "help_online_sec5_body")),
        HelpSection(UiText.t(lang, "help_online_sec6_title"), UiText.t(lang, "help_online_sec6_body")),
        HelpSection(UiText.t(lang, "help_online_sec7_title"), UiText.t(lang, "help_online_sec7_body")),
        HelpSection(UiText.t(lang, "help_online_sec8_title"), UiText.t(lang, "help_online_sec8_body")),
        HelpSection(UiText.t(lang, "help_online_sec9_title"), UiText.t(lang, "help_online_sec9_body"))
    )

    // ── ChessScreen — Guess mode ──────────────────────────────────────────────

    fun chessGuessTitle(lang: AppLanguage) = UiText.t(lang, "help_title_guess")

    fun chessGuessSections(lang: AppLanguage): List<HelpSection> = listOf(
        HelpSection(UiText.t(lang, "help_guess_sec1_title"), UiText.t(lang, "help_guess_sec1_body")),
        HelpSection(UiText.t(lang, "help_guess_sec2_title"), UiText.t(lang, "help_guess_sec2_body")),
        HelpSection(UiText.t(lang, "help_guess_sec3_title"), UiText.t(lang, "help_guess_sec3_body")),
        HelpSection(UiText.t(lang, "help_guess_sec4_title"), UiText.t(lang, "help_guess_sec4_body")),
        HelpSection(UiText.t(lang, "help_guess_sec5_title"), UiText.t(lang, "help_guess_sec5_body")),
        HelpSection(UiText.t(lang, "help_guess_sec6_title"), UiText.t(lang, "help_guess_sec6_body")),
        HelpSection(UiText.t(lang, "help_guess_sec7_title"), UiText.t(lang, "help_guess_sec7_body")),
        HelpSection(UiText.t(lang, "help_guess_sec8_title"), UiText.t(lang, "help_guess_sec8_body")),
        HelpSection(UiText.t(lang, "help_guess_sec9_title"), UiText.t(lang, "help_guess_sec9_body")),
        HelpSection(UiText.t(lang, "help_guess_sec10_title"), UiText.t(lang, "help_guess_sec10_body"))
    )

    // ── ChessScreen — Bot / Position mode ────────────────────────────────────

    fun chessBotTitle(lang: AppLanguage) = UiText.t(lang, "help_title_bot")

    fun chessBotSections(lang: AppLanguage): List<HelpSection> = listOf(
        HelpSection(UiText.t(lang, "help_bot_sec1_title"), UiText.t(lang, "help_bot_sec1_body")),
        HelpSection(UiText.t(lang, "help_bot_sec2_title"), UiText.t(lang, "help_bot_sec2_body")),
        HelpSection(UiText.t(lang, "help_bot_sec3_title"), UiText.t(lang, "help_bot_sec3_body")),
        HelpSection(UiText.t(lang, "help_bot_sec4_title"), UiText.t(lang, "help_bot_sec4_body"))
    )

    // ── ChessScreen — Free play (local sandbox) ─────────────────────────────────

    fun chessFreeTitle(lang: AppLanguage) = UiText.t(lang, "help_title_free")

    fun chessFreeSections(lang: AppLanguage): List<HelpSection> = listOf(
        HelpSection(UiText.t(lang, "help_free_sec1_title"), UiText.t(lang, "help_free_sec1_body")),
        HelpSection(UiText.t(lang, "help_free_sec2_title"), UiText.t(lang, "help_free_sec2_body")),
        HelpSection(UiText.t(lang, "help_free_sec3_title"), UiText.t(lang, "help_free_sec3_body")),
        HelpSection(UiText.t(lang, "help_free_sec4_title"), UiText.t(lang, "help_free_sec4_body")),
        HelpSection(UiText.t(lang, "help_free_sec5_title"), UiText.t(lang, "help_free_sec5_body"))
    )

    // ── ChessScreen — Story mode ───────────────────────────────────────────────

    fun chessStoryTitle(lang: AppLanguage) = UiText.t(lang, "help_title_story")

    fun chessStorySections(lang: AppLanguage): List<HelpSection> = listOf(
        HelpSection(UiText.t(lang, "help_story_sec1_title"), UiText.t(lang, "help_story_sec1_body")),
        HelpSection(UiText.t(lang, "help_story_sec2_title"), UiText.t(lang, "help_story_sec2_body")),
        HelpSection(UiText.t(lang, "help_story_sec3_title"), UiText.t(lang, "help_story_sec3_body")),
        HelpSection(UiText.t(lang, "help_story_sec4_title"), UiText.t(lang, "help_story_sec4_body")),
        HelpSection(UiText.t(lang, "help_story_sec5_title"), UiText.t(lang, "help_story_sec5_body"))
    )

    // ── EloScreen ─────────────────────────────────────────────────────────────

    fun eloTitle(lang: AppLanguage) = UiText.t(lang, "help_title_elo")

    fun eloSections(lang: AppLanguage): List<HelpSection> = listOf(
        HelpSection(UiText.t(lang, "help_elo_sec1_title"), UiText.t(lang, "help_elo_sec1_body")),
        HelpSection(UiText.t(lang, "help_elo_sec2_title"), UiText.t(lang, "help_elo_sec2_body")),
        HelpSection(UiText.t(lang, "help_elo_sec3_title"), UiText.t(lang, "help_elo_sec3_body")),
        HelpSection(UiText.t(lang, "help_elo_sec4_title"), UiText.t(lang, "help_elo_sec4_body")),
        HelpSection(UiText.t(lang, "help_elo_sec5_title"), UiText.t(lang, "help_elo_sec5_body")),
        HelpSection(UiText.t(lang, "help_elo_sec6_title"), UiText.t(lang, "help_elo_sec6_body"))
    )
}

