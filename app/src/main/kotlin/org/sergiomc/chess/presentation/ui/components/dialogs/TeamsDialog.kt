package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText
import org.sergiomc.chess.domain.model.Team
import org.sergiomc.chess.domain.model.TeamInvitationSent
import org.sergiomc.chess.domain.model.TeamMember
import org.sergiomc.chess.domain.model.TeamRequest
import org.sergiomc.chess.domain.model.UserProfile

@Composable
fun TeamsDialog(
    uiLanguage: AppLanguage,
    myTeams: List<Team>,
    publicTeams: List<Team>,
    allUsers: List<UserProfile>,
    onDismiss: () -> Unit,
    onCreateTeam: (String, Boolean) -> Unit,
    onJoinTeam: (Team) -> Unit,
    onRejectTeamInvitation: (Team) -> Unit,
    onLeaveTeam: (String) -> Unit,
    onDeleteTeam: (String) -> Unit,
    onInviteUser: (String, UserProfile) -> Unit,
    teamInvitations: List<Team>,
    sentInvitations: List<TeamInvitationSent>,
    onCancelInvitation: (teamId: String, userId: String) -> Unit,
    currentUserId: String,
    onOpenChat: (Team) -> Unit,
    getTeamMembers: (String) -> Flow<List<TeamMember>>,
    getTeamRequests: (String) -> Flow<List<TeamRequest>>,
    onRejectRequest: (String, String) -> Unit,
    onApproveRequest: (String, TeamRequest) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showTeamDetails by remember { mutableStateOf<Team?>(null) }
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
                                trailingContent = {
                                    Row {
                                        IconButton(onClick = { onOpenChat(team) }) {
                                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = UiText.teamChat(uiLanguage))
                                        }
                                        IconButton(onClick = { showTeamDetails = team }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit")
                                        }
                                    }
                                }
                            )
                        }
                    }
                } else {
                    // Tab 1: public teams + invited private teams not yet joined
                    LazyColumn {
                        val invitedTeamIds = teamInvitations.map { it.id }.toSet()
                        val availablePublic = publicTeams.filter { pt -> myTeams.none { it.id == pt.id } }
                        val invitedPrivate = teamInvitations.filter { inv -> myTeams.none { it.id == inv.id } && availablePublic.none { it.id == inv.id } }
                        val availableTeams = (availablePublic + invitedPrivate).distinctBy { it.id }
                        items(availableTeams) { team ->
                            val isInvited = team.id in invitedTeamIds
                            ListItem(
                                headlineContent = { Text(team.name) },
                                supportingContent = if (isInvited) ({
                                    Text(
                                        text = if (uiLanguage == AppLanguage.Spanish) "Invitado" else "Invited",
                                        color = MaterialTheme.colorScheme.primary,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }) else null,
                                trailingContent = {
                                    Row {
                                        Button(onClick = { onJoinTeam(team) }, modifier = Modifier.padding(end = 4.dp)) {
                                            Text(UiText.teamJoin(uiLanguage))
                                        }
                                        if (isInvited) {
                                            IconButton(onClick = { onRejectTeamInvitation(team) }) {
                                                Icon(Icons.Default.Close, contentDescription = "Reject", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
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

    if (showTeamDetails != null) {
        val team = showTeamDetails!!
        TeamDetailsDialog(
            uiLanguage = uiLanguage,
            team = team,
            currentUserId = currentUserId,
            membersFlow = getTeamMembers(team.id),
            requestsFlow = getTeamRequests(team.id),
            allUsers = allUsers,
            sentInvitations = sentInvitations,
            onInviteUser = { userProfile -> onInviteUser(team.id, userProfile) },
            onCancelInvitation = { userId -> onCancelInvitation(team.id, userId) },
            onDeleteTeam = { onDeleteTeam(team.id) },
            onLeaveTeam = { onLeaveTeam(team.id) },
            onApproveRequest = { teamId, request -> onApproveRequest(teamId, request) },
            onRejectRequest = { userId -> onRejectRequest(team.id, userId) },
            onDismiss = { showTeamDetails = null }
        )
    }

    if (showCreateDialog) {
        var teamName by remember { mutableStateOf("") }
        var isPublic by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(UiText.createTeam(uiLanguage)) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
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
}