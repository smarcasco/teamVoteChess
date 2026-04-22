package org.sergiomc.chess.presentation.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText
import org.sergiomc.chess.domain.model.Team

@Composable
fun ModifyUserDialog(
    initialName: String,
    initialLastName: String,
    initialLanguage: AppLanguage,
    uiLanguage: AppLanguage,
    currentLanguage: AppLanguage,
    isUpdating: Boolean,
    isPremiumUser: Boolean,
    isTempPremiumActive: Boolean,
    tempPremiumExpiryMs: Long,
    onDismiss: () -> Unit,
    onConfirm: (String, String, AppLanguage) -> Unit,
    onActivateTempPremium: () -> Unit,
    onUpgrade: () -> Unit,
    onLanguageChange: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var lastName by remember { mutableStateOf(initialLastName) }
    var selectedLang by remember { mutableStateOf(initialLanguage) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.modifyUser(uiLanguage)) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(UiText.name(uiLanguage)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it },
                    label = { Text(UiText.lastName(uiLanguage)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(UiText.selectLanguage(uiLanguage), style = MaterialTheme.typography.bodySmall)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf(AppLanguage.Spanish, AppLanguage.English).forEach { lang ->
                        OutlinedButton(
                            onClick = { selectedLang = lang },
                            modifier = Modifier.weight(1f).padding(4.dp),
                            border = if (selectedLang == lang) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                        ) {
                            Text(UiText.languageName(lang, uiLanguage))
                        }
                    }
                }

                if (!isPremiumUser) {
                    Spacer(modifier = Modifier.height(16.dp))
                    if (isTempPremiumActive) {
                        val remainingMs = tempPremiumExpiryMs - System.currentTimeMillis()
                        val remainingMin = (remainingMs / 60000).coerceAtLeast(0)
                        val remainingSec = ((remainingMs % 60000) / 1000).coerceAtLeast(0)
                        val remaining = if (remainingMin > 0) "${remainingMin}m ${remainingSec}s" else "${remainingSec}s"
                        Text(
                            text = UiText.tempPremiumActive(uiLanguage, remaining),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        OutlinedButton(onClick = onActivateTempPremium, modifier = Modifier.fillMaxWidth()) {
                            Text(UiText.tempPremiumUnlock(uiLanguage))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = onUpgrade, modifier = Modifier.fillMaxWidth()) {
                        Text(UiText.premiumBuyButton(uiLanguage))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, lastName, selectedLang) },
                enabled = !isUpdating
            ) {
                if (isUpdating) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                else Text(UiText.confirm(uiLanguage))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(UiText.cancel(uiLanguage)) }
        }
    )
}

@Composable
fun ChangePasswordDialog(
    uiLanguage: AppLanguage,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.changePassword(uiLanguage)) },
        text = {
            Column {
                OutlinedTextField(
                    value = oldPass,
                    onValueChange = { oldPass = it },
                    label = { Text(UiText.currentPassword(uiLanguage)) },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it },
                    label = { Text(UiText.newPassword(uiLanguage)) },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = confirmPass,
                    onValueChange = { confirmPass = it },
                    label = { Text(UiText.confirmPassword(uiLanguage)) },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(oldPass, newPass, confirmPass) },
                enabled = !isLoading
            ) {
                if (isLoading) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                else Text(UiText.saveChanges(uiLanguage))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(UiText.cancel(uiLanguage)) }
        }
    )
}

@Composable
fun TeamsDialog(
    uiLanguage: AppLanguage,
    myTeams: List<Team>,
    publicTeams: List<Team>,
    isPremium: Boolean,
    onDismiss: () -> Unit,
    onCreateTeam: (String, Boolean) -> Unit,
    onJoinTeam: (Team) -> Unit,
    onLeaveTeam: (String) -> Unit,
    onInviteUser: (String, String) -> Unit,
    onOpenChat: (Team) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showInviteDialog by remember { mutableStateOf<String?>(null) }
    var selectedTab by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(UiText.teamsTitle(uiLanguage))
                IconButton(onClick = { showCreateDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = UiText.createTeam(uiLanguage))
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth().height(400.dp)) {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(UiText.myTeams(uiLanguage)) })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(UiText.publicTeams(uiLanguage)) })
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (selectedTab == 0) {
                    LazyColumn {
                        items(myTeams) { team ->
                            ListItem(
                                headlineContent = { Text(team.name) },
                                supportingContent = { Text(UiText.teamElo(uiLanguage, team.elo)) },
                                trailingContent = {
                                    Row {
                                        IconButton(onClick = { onOpenChat(team) }) {
                                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = UiText.teamChat(uiLanguage))
                                        }
                                        if (isPremium) {
                                            IconButton(onClick = { showInviteDialog = team.id }) {
                                                Icon(Icons.Default.Add, contentDescription = "Invite")
                                            }
                                        }
                                        IconButton(onClick = { onLeaveTeam(team.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = UiText.teamLeave(uiLanguage), tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            )
                        }
                    }
                } else {
                    LazyColumn {
                        val availableTeams = publicTeams.filter { pt -> myTeams.none { it.id == pt.id } }
                        items(availableTeams) { team ->
                            ListItem(
                                headlineContent = { Text(team.name) },
                                supportingContent = { Text(UiText.teamElo(uiLanguage, team.elo)) },
                                trailingContent = {
                                    Button(onClick = { onJoinTeam(team) }) {
                                        Text(UiText.teamJoin(uiLanguage))
                                    }
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(UiText.close(uiLanguage)) }
        }
    )

    if (showCreateDialog) {
        var teamName by remember { mutableStateOf("") }
        var isPublic by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(UiText.createTeam(uiLanguage)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = teamName,
                        onValueChange = { teamName = it },
                        label = { Text(UiText.teamNameLabel(uiLanguage)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = isPublic, onClick = { isPublic = true })
                        Text(UiText.teamPublic(uiLanguage), modifier = Modifier.clickable { isPublic = true })
                        Spacer(modifier = Modifier.width(16.dp))
                        RadioButton(selected = !isPublic, onClick = { isPublic = false })
                        Text(UiText.teamPrivate(uiLanguage), modifier = Modifier.clickable { isPublic = false })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateTeam(teamName, isPublic)
                        showCreateDialog = false
                    },
                    enabled = teamName.isNotBlank()
                ) {
                    Text(UiText.confirm(uiLanguage))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text(UiText.cancel(uiLanguage)) }
            }
        )
    }

    if (showInviteDialog != null) {
        var email by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showInviteDialog = null },
            title = { Text("Invite Member") },
            text = {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("User Email") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onInviteUser(showInviteDialog!!, email)
                    showInviteDialog = null
                }) {
                    Text(UiText.confirm(uiLanguage))
                }
            },
            dismissButton = {
                TextButton(onClick = { showInviteDialog = null }) {
                    Text(UiText.cancel(uiLanguage))
                }
            }
        )
    }
}
