package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText
import org.sergiomc.chess.domain.model.CoinMovement
import org.sergiomc.chess.domain.model.UserProfile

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
                                    onFindTeacher(tempTeacherUid) { success: Boolean, msg: String?, profile: UserProfile? ->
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
