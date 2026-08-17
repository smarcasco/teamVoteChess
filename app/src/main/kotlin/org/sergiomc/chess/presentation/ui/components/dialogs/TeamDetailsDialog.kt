package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText
import org.sergiomc.chess.domain.model.Team
import org.sergiomc.chess.domain.model.TeamMember
import org.sergiomc.chess.domain.model.TeamRequest

@Composable
fun TeamDetailsDialog(
    uiLanguage: AppLanguage,
    team: Team,
    currentUserId: String,
    membersFlow: Flow<List<TeamMember>>,
    requestsFlow: Flow<List<TeamRequest>>,
    allUsers: List<org.sergiomc.chess.domain.model.UserProfile>,
    sentInvitations: List<org.sergiomc.chess.domain.model.TeamInvitationSent>,
    onInviteUser: (org.sergiomc.chess.domain.model.UserProfile) -> Unit,
    onCancelInvitation: (String) -> Unit,
    onDeleteTeam: () -> Unit,
    onLeaveTeam: () -> Unit,
    onApproveRequest: (String, TeamRequest) -> Unit,
    onRejectRequest: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val members by membersFlow.collectAsState(initial = emptyList())
    val requests by requestsFlow.collectAsState(initial = emptyList())
    val isCreator = team.creatorId == currentUserId
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var showLeaveConfirmation by remember { mutableStateOf(false) }
    var inviteFilter by remember { mutableStateOf("") }

    // Users that can be invited: not already members, sorted by name
    val memberIds = remember(members) { members.map { it.userId }.toSet() }
    val invitedUserIds = remember(sentInvitations, team.id) {
        sentInvitations.filter { it.teamId == team.id }.map { it.userId }.toSet()
    }
    val invitableUsers = remember(allUsers, memberIds) {
        allUsers.filter { it.uid != currentUserId && it.uid !in memberIds }
            .sortedBy { "${it.name} ${it.lastName}".lowercase() }
    }
    val filteredInvitableUsers = remember(invitableUsers, inviteFilter) {
        val q = inviteFilter.trim().lowercase()
        if (q.isEmpty()) invitableUsers.take(5)
        else invitableUsers.filter {
            it.email.contains(q, ignoreCase = true) ||
                    it.name.contains(q, ignoreCase = true) ||
                    it.lastName.contains(q, ignoreCase = true)
        }.take(5)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(team.name) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                // --- Members section ---
                Text(text = UiText.members(uiLanguage), style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                members.forEach { member ->
                    val displayName = "${member.name} ${member.lastName}".trim()
                    ListItem(
                        headlineContent = {
                            Text(displayName.ifBlank { UiText.anonymousAccess(uiLanguage) })
                        },
                        supportingContent = {
                            if (member.email.isNotBlank()) Text(member.email)
                        },
                        leadingContent = { Icon(Icons.Default.Person, contentDescription = null) }
                    )
                }

                // --- Pending join requests (creator only sees reject, not approve) ---
                if (isCreator && requests.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(text = UiText.teamRequests(uiLanguage), style = MaterialTheme.typography.titleMedium)
                    requests.forEach { request ->
                        val displayName = "${request.name} ${request.lastName}".trim()
                        ListItem(
                            headlineContent = {
                                Text(displayName.ifBlank { UiText.anonymousAccess(uiLanguage) })
                            },
                            supportingContent = {
                                if (request.email.isNotBlank()) Text(request.email)
                            },
                            trailingContent = {
                                Row {
                                    IconButton(onClick = { onApproveRequest(team.id, request) }) {
                                        Icon(Icons.Default.Check, contentDescription = "Approve", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { onRejectRequest(request.userId) }) {
                                        Icon(Icons.Default.Close, contentDescription = UiText.cancel(uiLanguage), tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        )
                    }
                }

                // --- Invite members section (creator only) ---
                if (isCreator) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = if (uiLanguage == AppLanguage.Spanish) "Invitar miembros" else "Invite members",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = inviteFilter,
                        onValueChange = { inviteFilter = it },
                        label = { Text(if (uiLanguage == AppLanguage.Spanish) "Filtrar por nombre o correo" else "Filter by name or email") },
                        leadingIcon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    filteredInvitableUsers.forEach { user ->
                        val isInvited = user.uid in invitedUserIds
                        val displayName = "${user.name} ${user.lastName}".trim()
                        ListItem(
                            headlineContent = { Text(displayName.ifBlank { user.email }) },
                            supportingContent = { if (user.email.isNotBlank()) Text(user.email) },
                            trailingContent = {
                                if (isInvited) {
                                    IconButton(onClick = { onCancelInvitation(user.uid) }) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = if (uiLanguage == AppLanguage.Spanish) "Eliminar invitación" else "Cancel invitation",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                } else {
                                    IconButton(onClick = { onInviteUser(user) }) {
                                        Icon(
                                            Icons.Default.PersonAdd,
                                            contentDescription = if (uiLanguage == AppLanguage.Spanish) "Invitar" else "Invite",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        )
                    }
                    if (filteredInvitableUsers.isEmpty()) {
                        Text(
                            text = if (uiLanguage == AppLanguage.Spanish) "Sin resultados" else "No results",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }

                // --- Delete / Leave ---
                Spacer(modifier = Modifier.height(16.dp))
                if (isCreator) {
                    Button(
                        onClick = { showDeleteConfirmation = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(UiText.deleteTeam(uiLanguage))
                    }
                } else {
                    Button(
                        onClick = { showLeaveConfirmation = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text(UiText.teamLeave(uiLanguage))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(UiText.close(uiLanguage)) }
        }
    )

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text(UiText.deleteTeam(uiLanguage)) },
            text = { Text(UiText.deleteTeamConfirm(uiLanguage)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTeam()
                        showDeleteConfirmation = false
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(UiText.confirm(uiLanguage))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text(UiText.cancel(uiLanguage))
                }
            }
        )
    }

    if (showLeaveConfirmation) {
        AlertDialog(
            onDismissRequest = { showLeaveConfirmation = false },
            title = { Text(UiText.teamLeave(uiLanguage)) },
            text = { Text(UiText.teamLeaveConfirm(uiLanguage)) },
            confirmButton = {
                Button(
                    onClick = {
                        onLeaveTeam()
                        showLeaveConfirmation = false
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(UiText.confirm(uiLanguage))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveConfirmation = false }) {
                    Text(UiText.cancel(uiLanguage))
                }
            }
        )
    }
}