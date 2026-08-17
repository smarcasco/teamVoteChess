package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText
import org.sergiomc.chess.domain.model.UserProfile
import java.text.SimpleDateFormat
import java.util.Locale

private enum class UserSortField {
    NAME, EMAIL, COINS, LAST_LOGIN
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
    // Sort field + direction (ascending if true)
    var sortField by remember { mutableStateOf(UserSortField.NAME) }
    var sortAscending by remember { mutableStateOf(true) }

    val filteredUsers = remember(users, searchQuery, sortField, sortAscending) {
        users.filter { user ->
            user.displayName.contains(searchQuery, ignoreCase = true) ||
                    user.email.contains(searchQuery, ignoreCase = true)
        }.let { list: List<UserProfile> ->
            when (sortField) {
                UserSortField.NAME -> if (sortAscending) list.sortedBy { ("${it.name} ${it.lastName}".trim()).lowercase() } else list.sortedByDescending { ("${it.name} ${it.lastName}".trim()).lowercase() }
                UserSortField.EMAIL -> if (sortAscending) list.sortedBy { it.email.lowercase() } else list.sortedByDescending { it.email.lowercase() }
                UserSortField.COINS -> if (sortAscending) list.sortedBy { it.coins } else list.sortedByDescending { it.coins }
                UserSortField.LAST_LOGIN -> if (sortAscending) list.sortedBy { it.lastLogin?.time ?: 0L } else list.sortedByDescending { it.lastLogin?.time ?: 0L }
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
                    // Sort by Email (toggle asc/desc)
                    IconButton(onClick = {
                        if (sortField == UserSortField.EMAIL) sortAscending = !sortAscending else { sortField = UserSortField.EMAIL; sortAscending = true }
                    }) {
                        Icon(
                            Icons.Default.Email,
                            contentDescription = if (sortField == UserSortField.EMAIL) "Sort by Email (${if (sortAscending) "asc" else "desc"})" else "Sort by Email",
                            tint = if (sortField == UserSortField.EMAIL) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    // Sort by Coins (toggle asc/desc)
                    IconButton(onClick = {
                        if (sortField == UserSortField.COINS) sortAscending = !sortAscending else { sortField = UserSortField.COINS; sortAscending = true }
                    }) {
                        Icon(
                            Icons.Default.MonetizationOn,
                            contentDescription = if (sortField == UserSortField.COINS) "Sort by Coins (${if (sortAscending) "asc" else "desc"})" else "Sort by Coins",
                            tint = if (sortField == UserSortField.COINS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    // Sort by Last Login (toggle asc/desc)
                    IconButton(onClick = {
                        if (sortField == UserSortField.LAST_LOGIN) sortAscending = !sortAscending else { sortField = UserSortField.LAST_LOGIN; sortAscending = false }
                    }) {
                        Icon(
                            Icons.Default.History,
                            contentDescription = if (sortField == UserSortField.LAST_LOGIN) "Sort by Last Login (${if (sortAscending) "asc" else "desc"})" else "Sort by Last Login",
                            tint = if (sortField == UserSortField.LAST_LOGIN) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    // Sort by Full Name (toggle asc/desc)
                    IconButton(onClick = {
                        if (sortField == UserSortField.NAME) sortAscending = !sortAscending else { sortField = UserSortField.NAME; sortAscending = true }
                    }) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = if (sortField == UserSortField.NAME) "Sort by Name (${if (sortAscending) "asc" else "desc"})" else "Sort by Name",
                            tint = if (sortField == UserSortField.NAME) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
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