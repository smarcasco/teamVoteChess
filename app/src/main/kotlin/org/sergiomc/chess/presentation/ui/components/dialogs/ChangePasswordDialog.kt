package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText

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
