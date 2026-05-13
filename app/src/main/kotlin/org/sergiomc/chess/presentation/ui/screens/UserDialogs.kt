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
    isUpdatingUser: Boolean,
    userCoins: Int,
    coinMovements: List<CoinMovement>,
    onUpdateUserClick: (String, String, AppLanguage) -> Unit,
    onChangePasswordClick: () -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var lastName by remember { mutableStateOf(initialLastName) }
    var selectedLanguage by remember { mutableStateOf(initialLanguage) }
    var showHistory by remember { mutableStateOf(false) }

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
            }
        },
        confirmButton = {
            Button(
                onClick = { onUpdateUserClick(name, lastName, selectedLanguage) },
                enabled = !isUpdatingUser && name.isNotBlank() && lastName.isNotBlank()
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
    onInviteMember: () -> Unit,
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
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    if (isCreator) {
                        Button(onClick = onInviteMember) {
                            Icon(Icons.Default.Person, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(UiText.inviteMember(uiLanguage))
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = UiText.members(uiLanguage), style = MaterialTheme.typography.titleMedium)
                LazyColumn(modifier = Modifier.heightIn(max = 200.dp)) {
                    items(members) { member ->
                        val displayName = "${member.name} ${member.lastName}".trim()
                        ListItem(
                            headlineContent = { 
                                Text(displayName.ifBlank { UiText.anonymousAccess(uiLanguage) }) 
                            },
                            supportingContent = { 
                                if (member.email.isNotBlank()) {
                                    Text(member.email)
                                }
                            },
                            leadingContent = { Icon(Icons.Default.Person, contentDescription = null) }
                        )
                    }
                }

                if (isCreator && requests.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(text = UiText.teamRequests(uiLanguage), style = MaterialTheme.typography.titleMedium)
                    LazyColumn(modifier = Modifier.heightIn(max = 200.dp)) {
                        items(requests) { request ->
                            val displayName = "${request.name} ${request.lastName}".trim()
                            ListItem(
                                headlineContent = {
                                    Text(displayName.ifBlank { UiText.anonymousAccess(uiLanguage) })
                                },
                                supportingContent = {
                                    if (request.email.isNotBlank()) {
                                        Text(request.email)
                                    }
                                },
                                trailingContent = {
                                    Row {
                                        IconButton(onClick = { onApproveRequest(request) }) {
                                            Icon(Icons.Default.Check, contentDescription = UiText.confirm(uiLanguage), tint = Color.Green)
                                        }
                                        IconButton(onClick = { onRejectRequest(request.userId) }) {
                                            Icon(Icons.Default.Close, contentDescription = UiText.cancel(uiLanguage), tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
                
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

private enum class UserSortMode {
    NAME_ASC, EMAIL_ASC, LAST_LOGIN_DESC
}

@Composable
fun ManageUsersDialog(
    uiLanguage: AppLanguage,
    users: List<UserProfile>,
    onUpdateKnowQuestions: (String, Boolean) -> Unit,
    onUpdateAnswerQuestions: (String, Boolean) -> Unit,
    onAddCoinsToUser: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedUser by remember { mutableStateOf<UserProfile?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(UserSortMode.NAME_ASC) }

    val filteredUsers = remember(users, searchQuery, sortMode) {
        users.filter { user ->
            user.displayName.contains(searchQuery, ignoreCase = true) ||
                    user.email.contains(searchQuery, ignoreCase = true)
        }.let { list: List<UserProfile> ->
            when (sortMode) {
                UserSortMode.NAME_ASC -> list.sortedBy { it.displayName.lowercase() }
                UserSortMode.EMAIL_ASC -> list.sortedBy { it.email.lowercase() }
                UserSortMode.LAST_LOGIN_DESC -> list.sortedByDescending { it.lastLogin?.time ?: 0L }
            }
        }
    }

    if (selectedUser != null) {
        val user = selectedUser!!
        AlertDialog(
            onDismissRequest = { selectedUser = null },
            title = { Text(UiText.userDetailsTitle(uiLanguage)) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text("${UiText.userDetailsEmail(uiLanguage)}: ${user.email}")
                    Text("${UiText.userDetailsName(uiLanguage)}: ${user.name}")
                    Text("${UiText.userDetailsLastName(uiLanguage)}: ${user.lastName}")
                    
                    val lastLoginText = user.lastLogin?.let { date ->
                        val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                        formatter.format(date)
                    } ?: UiText.never(uiLanguage)
                    Text("${UiText.userDetailsLastLogin(uiLanguage)}: $lastLoginText")

                    val creationDateText = user.creationDate?.let { date ->
                        val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                        formatter.format(date)
                    } ?: UiText.never(uiLanguage)
                    Text("${UiText.userDetailsCreationDate(uiLanguage)}: $creationDateText")

                    user.appVersion?.let { version ->
                        Text("version: v.$version")
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable {
                            onUpdateKnowQuestions(user.uid, !user.knowQuestions)
                            selectedUser = user.copy(knowQuestions = !user.knowQuestions)
                        }
                    ) {
                        Checkbox(
                            checked = user.knowQuestions,
                            onCheckedChange = { checked ->
                                onUpdateKnowQuestions(user.uid, checked)
                                selectedUser = user.copy(knowQuestions = checked)
                            }
                        )
                        Text(
                            text = UiText.userDetailsKnowQuestions(uiLanguage),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable {
                            onUpdateAnswerQuestions(user.uid, !user.answerQuestions)
                            selectedUser = user.copy(answerQuestions = !user.answerQuestions)
                        }
                    ) {
                        Checkbox(
                            checked = user.answerQuestions,
                            onCheckedChange = { checked ->
                                onUpdateAnswerQuestions(user.uid, checked)
                                selectedUser = user.copy(answerQuestions = checked)
                            }
                        )
                        Text(
                            text = UiText.userDetailsAnswerQuestions(uiLanguage),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable {
                            onAddCoinsToUser(user.uid)
                        }
                    ) {
                        Button(onClick = { onAddCoinsToUser(user.uid) }) {
                            Text(if (uiLanguage == AppLanguage.Spanish) "Agregar monedas" else "Add coins")
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${UiText.userDetailsKnowQuestions(uiLanguage)}: ",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (user.knowQuestions) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = "OK",
                                tint = Color.Green,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "No",
                                tint = Color.Red,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${UiText.userDetailsAnswerQuestions(uiLanguage)}: ",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (user.answerQuestions) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = "OK",
                                tint = Color.Green,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "No",
                                tint = Color.Red,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedUser = null }) {
                    Text(UiText.close(uiLanguage))
                }
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.manageUsers(uiLanguage)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text(UiText.eloSearchLabel(uiLanguage)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    singleLine = true
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { sortMode = UserSortMode.EMAIL_ASC }) {
                        Icon(
                            Icons.Default.Email,
                            contentDescription = "Sort by Email",
                            tint = if (sortMode == UserSortMode.EMAIL_ASC) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { sortMode = UserSortMode.LAST_LOGIN_DESC }) {
                        Icon(
                            Icons.Default.History,
                            contentDescription = "Sort by Last Login",
                            tint = if (sortMode == UserSortMode.LAST_LOGIN_DESC) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    items(filteredUsers) { user ->
                        ListItem(
                            headlineContent = { Text(user.displayName) },
                            trailingContent = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.MonetizationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = user.coins.toString(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            },
                            supportingContent = {
                                Column {
                                    Text(user.email)
                                    val lastLoginTextList = user.lastLogin?.let { date ->
                                        val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                                        formatter.format(date)
                                    } ?: UiText.never(uiLanguage)
                                    Text(
                                        "${UiText.userDetailsLastLogin(uiLanguage)}: $lastLoginTextList",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val creationDateTextList = user.creationDate?.let { date ->
                                        val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                                        formatter.format(date)
                                    } ?: UiText.never(uiLanguage)
                                    Text(
                                        "${UiText.userDetailsCreationDate(uiLanguage)}: $creationDateTextList",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    user.appVersion?.let { version ->
                                        Text(
                                            "version: v.$version",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "${UiText.userDetailsKnowQuestions(uiLanguage)}: ",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (user.knowQuestions) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = "OK",
                                                tint = Color.Green,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        } else {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = "No",
                                                tint = Color.Red,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "${UiText.userDetailsAnswerQuestions(uiLanguage)}: ",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (user.answerQuestions) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = "OK",
                                                tint = Color.Green,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        } else {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = "No",
                                                tint = Color.Red,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.clickable { selectedUser = user }
                        )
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
fun TeamsDialog(
    uiLanguage: AppLanguage,
    myTeams: List<Team>,
    publicTeams: List<Team>,
    onDismiss: () -> Unit,
    onCreateTeam: (String, Boolean) -> Unit,
    onJoinTeam: (Team) -> Unit,
    onLeaveTeam: (String) -> Unit,
    onDeleteTeam: (String) -> Unit,
    onInviteUser: (String, String) -> Unit,
    teamInvitations: List<Team>,
    sentInvitations: List<TeamInvitationSent>,
    onAcceptInvitation: (Team) -> Unit,
    onRejectInvitation: (Team) -> Unit,
    onCancelInvitation: (teamId: String, userId: String) -> Unit,
    currentUserId: String,
    onOpenChat: (Team) -> Unit,
    getTeamMembers: (String) -> Flow<List<TeamMember>>,
    getTeamRequests: (String) -> Flow<List<TeamRequest>>,
    onApproveRequest: (String, TeamRequest) -> Unit,
    onRejectRequest: (String, String) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showInviteDialog by remember { mutableStateOf<String?>(null) }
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
                    Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = {
                        BadgedBox(badge = {
                            val totalPending = teamInvitations.size + sentInvitations.size
                            if (totalPending > 0) {
                                Badge { Text(totalPending.toString()) }
                            }
                        }) {
                            Text(UiText.teamRequests(uiLanguage))
                        }
                    })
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
                } else if (selectedTab == 1) {
                    LazyColumn {
                        val availableTeams = publicTeams.filter { pt -> myTeams.none { it.id == pt.id } }
                        items(availableTeams) { team ->
                            ListItem(
                                headlineContent = { Text(team.name) },
                                trailingContent = {
                                    Button(onClick = { onJoinTeam(team) }) {
                                        Text(UiText.teamJoin(uiLanguage))
                                    }
                                }
                            )
                        }
                    }
                } else {
                    // Tab 3: Invitations received + Invitations sent by creator
                    LazyColumn {
                        if (teamInvitations.isNotEmpty()) {
                            item {
                                Text(
                                    text = if (uiLanguage == AppLanguage.Spanish) "Invitaciones recibidas" else "Received invitations",
                                    style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                                    modifier = androidx.compose.ui.Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                    color = androidx.compose.material3.MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        items(teamInvitations) { team ->
                            ListItem(
                                headlineContent = { Text(team.name) },
                                trailingContent = {
                                    Row {
                                        IconButton(onClick = { onAcceptInvitation(team) }) {
                                            Icon(Icons.Default.Check, contentDescription = UiText.acceptInvitation(uiLanguage), tint = Color.Green)
                                        }
                                        IconButton(onClick = { onRejectInvitation(team) }) {
                                            Icon(Icons.Default.Close, contentDescription = UiText.rejectInvitation(uiLanguage), tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            )
                        }
                        if (sentInvitations.isNotEmpty()) {
                            item {
                                if (teamInvitations.isNotEmpty()) {
                                    androidx.compose.material3.HorizontalDivider(modifier = androidx.compose.ui.Modifier.padding(vertical = 4.dp))
                                }
                                Text(
                                    text = if (uiLanguage == AppLanguage.Spanish) "Invitaciones enviadas" else "Sent invitations",
                                    style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                                    modifier = androidx.compose.ui.Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                    color = androidx.compose.material3.MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        items(sentInvitations) { inv ->
                            ListItem(
                                headlineContent = { Text(inv.teamName) },
                                supportingContent = { Text(inv.email.ifBlank { "${inv.name} ${inv.lastName}".trim() }) },
                                trailingContent = {
                                    IconButton(onClick = { onCancelInvitation(inv.teamId, inv.userId) }) {
                                        Icon(Icons.Default.Close, contentDescription = if (uiLanguage == AppLanguage.Spanish) "Cancelar invitación" else "Cancel invitation", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            )
                        }
                        if (teamInvitations.isEmpty() && sentInvitations.isEmpty()) {
                            item {
                                androidx.compose.foundation.layout.Box(
                                    modifier = androidx.compose.ui.Modifier.fillMaxWidth().padding(24.dp),
                                    contentAlignment = androidx.compose.ui.Alignment.Center
                                ) {
                                    Text(
                                        text = if (uiLanguage == AppLanguage.Spanish) "Sin invitaciones pendientes" else "No pending invitations",
                                        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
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
            onInviteMember = { showInviteDialog = team.id },
            onDeleteTeam = { onDeleteTeam(team.id) },
            onLeaveTeam = { onLeaveTeam(team.id) },
            onApproveRequest = { onApproveRequest(team.id, it) },
            onRejectRequest = { onRejectRequest(team.id, it) },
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

    if (showInviteDialog != null) {
        var email by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showInviteDialog = null },
            title = { Text(UiText.inviteMember(uiLanguage)) },
            text = {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(UiText.userEmailLabel(uiLanguage)) },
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
