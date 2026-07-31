@file:Suppress("ASSIGNED_BUT_NEVER_ACCESSED_VARIABLE", "UNUSED_CHANGED_VALUE", "UNUSED_VALUE", "UNUSED_ASSIGNMENT")

package org.sergiomc.chess.presentation.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText
import java.text.SimpleDateFormat
import java.util.*
import org.sergiomc.chess.domain.model.CoinMovement
import org.sergiomc.chess.domain.model.UserProfile
import org.sergiomc.chess.domain.model.Team
import org.sergiomc.chess.domain.model.TeamInvitationSent
import org.sergiomc.chess.domain.model.TeamMember
import org.sergiomc.chess.domain.model.TeamRequest

@Composable
fun ModifyUserDialog(
    userEmail: String,
    initialName: String,
    initialLastName: String,
    initialLanguage: AppLanguage,
    teacherEmail: String?,
    isUpdatingUser: Boolean,
    userCoins: Int,
    coinMovements: List<CoinMovement>,
    onUpdateUserClick: (String, String, AppLanguage, String?) -> Unit,
    onFindTeacher: (String, (Boolean, String?, UserProfile?) -> Unit) -> Unit,
    onRemoveTeacher: () -> Unit,
    onChangePasswordClick: () -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var lastName by remember { mutableStateOf(initialLastName) }
    var selectedLanguage by remember { mutableStateOf(initialLanguage) }
    var showHistory by remember { mutableStateOf(false) }
    var tempTeacherUid by remember { mutableStateOf("") }
    var foundTeacherUid by remember { mutableStateOf<String?>(null) }
    var isTeacherValid by remember { mutableStateOf(false) }
    var teacherStatus by remember { mutableStateOf<String?>(null) }
    var showDeleteTeacherConfirmation by remember { mutableStateOf(false) }

    if (showHistory) {
        CoinHistoryDialog(
            uiLanguage = initialLanguage,
            movements = coinMovements,
            onDismiss = { showHistory = false }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(UiText.modifyUserTitle(initialLanguage))
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(text = "Email: $userEmail", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(UiText.name(initialLanguage)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it },
                    label = { Text(UiText.lastName(initialLanguage)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = UiText.language(initialLanguage),
                    style = MaterialTheme.typography.titleSmall
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = selectedLanguage == AppLanguage.Spanish,
                        onClick = { selectedLanguage = AppLanguage.Spanish }
                    )
                    Text(
                        text = UiText.languageName(AppLanguage.Spanish, initialLanguage),
                        modifier = Modifier.clickable { selectedLanguage = AppLanguage.Spanish }
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    RadioButton(
                        selected = selectedLanguage == AppLanguage.English,
                        onClick = { selectedLanguage = AppLanguage.English }
                    )
                    Text(
                        text = UiText.languageName(AppLanguage.English, initialLanguage),
                        modifier = Modifier.clickable { selectedLanguage = AppLanguage.English }
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onChangePasswordClick,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Text(UiText.changePassword(initialLanguage))
                }
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = UiText.coinsLabel(initialLanguage, userCoins),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = { showHistory = true }) {
                        Icon(Icons.Default.History, contentDescription = UiText.coinHistoryTitle(initialLanguage))
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = "Profesor", style = MaterialTheme.typography.titleSmall)

                if (!teacherEmail.isNullOrBlank()) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.Green)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = teacherEmail, modifier = Modifier.weight(1f))
                        IconButton(onClick = { showDeleteTeacherConfirmation = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar profesor", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = tempTeacherUid,
                        onValueChange = { 
                            tempTeacherUid = it
                            isTeacherValid = false
                            teacherStatus = null
                        },
                        label = { Text(UiText.teacherEmailLabel(initialLanguage)) },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            Row {
                                IconButton(onClick = { 
                                    onFindTeacher(tempTeacherUid) { success: Boolean, msg: String?, profile: org.sergiomc.chess.domain.model.UserProfile? ->
                                    if (success && tempTeacherUid.trim().equals(userEmail, ignoreCase = true)) {
                                        isTeacherValid = false
                                        teacherStatus = "No puedes ser tu propio profesor."
                                        tempTeacherUid = ""
                                        foundTeacherUid = null
                                    } else {
                                        isTeacherValid = success
                                        teacherStatus = msg
                                        foundTeacherUid = if (success && profile != null) profile.uid else null
                                    }
                                }
                                }) {
                                    Icon(Icons.Default.Search, contentDescription = null)
                                }
                                IconButton(onClick = { tempTeacherUid = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = UiText.clearSearch(initialLanguage))
                                }
                            }
                        }
                    )
                    if (teacherStatus != null) {
                        Text(teacherStatus!!, color = if (isTeacherValid) Color.Green else Color.Red, style = MaterialTheme.typography.bodySmall)
                    }
                }

                if (showDeleteTeacherConfirmation) {
                    AlertDialog(
                        onDismissRequest = { showDeleteTeacherConfirmation = false },
                        title = { Text(UiText.deleteTeacher(initialLanguage)) },
                        text = { Text(if (initialLanguage == AppLanguage.Spanish) "¿Estás seguro de que quieres eliminar al profesor?" else "Are you sure you want to delete the teacher?") },
                        confirmButton = {
                            Button(onClick = { onRemoveTeacher(); showDeleteTeacherConfirmation = false }) { Text(UiText.yes(initialLanguage)) }
                        },
                        dismissButton = {
                            TextButton(onClick = { showDeleteTeacherConfirmation = false }) { Text(UiText.no(initialLanguage)) }
                        }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { 
                    onUpdateUserClick(name, lastName, selectedLanguage, if (isTeacherValid) foundTeacherUid else null)
                },
                enabled = !isUpdatingUser && name.isNotBlank() && lastName.isNotBlank() && 
                    (tempTeacherUid.isBlank() || isTeacherValid)
            ) {
                Text(UiText.saveChanges(initialLanguage))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text(UiText.cancel(initialLanguage))
            }
        }
    )
}

@Composable
fun CoinHistoryDialog(
    uiLanguage: AppLanguage,
    movements: List<CoinMovement>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.coinHistoryTitle(uiLanguage)) },
        text = {
            Box(modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp)) {
                if (movements.isEmpty()) {
                    Text(
                        text = UiText.coinHistoryEmpty(uiLanguage),
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else {
                    val sortedMovements = remember(movements) {
                        movements.sortedByDescending { it.timestamp }
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(sortedMovements) { movement ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = movement.concept,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        val color = if (movement.amount >= 0) Color(0xFF4CAF50) else Color(0xFFF44336)
                                        Text(
                                            text = (if (movement.amount > 0) "+" else "") + movement.amount,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = color
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        val date = Date(movement.timestamp)
                                        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                                        Text(
                                            text = sdf.format(date),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = if (uiLanguage == AppLanguage.Spanish) {
                                                "Saldo previo: ${movement.balanceBefore}"
                                            } else {
                                                "Previous balance: ${movement.balanceBefore}"
                                            },
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Text(
                                            text = if (uiLanguage == AppLanguage.Spanish) {
                                                "Saldo final: ${movement.balanceAfter}"
                                            } else {
                                                "Final balance: ${movement.balanceAfter}"
                                            },
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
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

@Composable
fun ChangePasswordDialog(
    uiLanguage: AppLanguage,
    isChangingPassword: Boolean,
    onDismiss: () -> Unit,
    onChangePasswordClick: (String, String, String) -> Unit
) {
    var oldPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.changePasswordTitle(uiLanguage)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = oldPassword,
                    onValueChange = { oldPassword = it },
                    label = { Text(UiText.currentPassword(uiLanguage)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text(UiText.newPassword(uiLanguage)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text(UiText.confirmPassword(uiLanguage)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onChangePasswordClick(oldPassword, newPassword, confirmPassword) },
                enabled = !isChangingPassword && oldPassword.isNotBlank() && newPassword.isNotBlank() && confirmPassword.isNotBlank()
            ) {
                Text(UiText.confirm(uiLanguage))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(UiText.cancel(uiLanguage))
            }
        }
    )
}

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
    onApproveRequest: (TeamRequest) -> Unit,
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
                                    IconButton(onClick = { onApproveRequest(request) }) {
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
