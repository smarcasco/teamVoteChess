package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText

@Composable
fun MembersDialog(
    uiLanguage: AppLanguage,
    players: Map<String, String>,
    playerTeams: Map<String, String>,
    playerEmails: Map<String, String> = emptyMap(),
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.membersTitle(uiLanguage)) },
        text = {
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                item {
                    Text(
                        text = UiText.membersWhite(uiLanguage),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                
                val whitePlayers = players.filter { playerTeams[it.key]?.lowercase() == "white" }
                if (whitePlayers.isEmpty()) {
                    item { Text(UiText.noMembers(uiLanguage), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 8.dp)) }
                } else {
                    items(whitePlayers.toList()) { (uid, name) ->
                        val email = playerEmails[uid]
                        Column(modifier = Modifier.padding(start = 16.dp, top = 2.dp, bottom = 2.dp)) {
                            Text(
                                text = name.ifBlank { UiText.anonymousAccess(uiLanguage) },
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (!email.isNullOrBlank()) {
                                Text(
                                    text = email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }

                item {
                    Text(
                        text = UiText.membersBlack(uiLanguage),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }

                val blackPlayers = players.filter { playerTeams[it.key]?.lowercase() == "black" }
                if (blackPlayers.isEmpty()) {
                    item { Text(UiText.noMembers(uiLanguage), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 8.dp)) }
                } else {
                    items(blackPlayers.toList()) { (uid, name) ->
                        val email = playerEmails[uid]
                        Column(modifier = Modifier.padding(start = 16.dp, top = 2.dp, bottom = 2.dp)) {
                            Text(
                                text = name.ifBlank { UiText.anonymousAccess(uiLanguage) },
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (!email.isNullOrBlank()) {
                                Text(
                                    text = email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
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
