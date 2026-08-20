package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText
import org.sergiomc.chess.domain.model.EloGroup

@Composable
fun EloEditGroupDialog(
    uiLanguage: AppLanguage,
    group: EloGroup,
    topLevelGroups: List<EloGroup>,
    onDismiss: () -> Unit,
    onConfirm: (name: String, parentId: String) -> Unit
) {
    var name by remember { mutableStateOf(group.groupName) }
    var selectedParentId by remember { mutableStateOf(group.parentId) }
    var parentDropdownExpanded by remember { mutableStateOf(false) }

    val selectedParentName = topLevelGroups.find { it.id == selectedParentId }?.groupName ?: ""

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.eloEdit(uiLanguage)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(UiText.eloGroupNameLabel(uiLanguage)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (topLevelGroups.isNotEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedCard(modifier = Modifier.fillMaxWidth().clickable { parentDropdownExpanded = true }) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (selectedParentId.isEmpty()) UiText.eloNoParent(uiLanguage)
                                           else "${UiText.eloSubGroupOf(uiLanguage)}: $selectedParentName",
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selectedParentId.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant
                                            else MaterialTheme.colorScheme.primary
                                )
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                        }
                        DropdownMenu(expanded = parentDropdownExpanded, onDismissRequest = { parentDropdownExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text(UiText.eloNoParent(uiLanguage)) },
                                onClick = { selectedParentId = ""; parentDropdownExpanded = false }
                            )
                            topLevelGroups.forEach { g ->
                                DropdownMenuItem(
                                    text = { Text(g.groupName) },
                                    onClick = { selectedParentId = g.id; parentDropdownExpanded = false }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(name, selectedParentId) }, enabled = name.isNotBlank()) {
                Text(UiText.saveChanges(uiLanguage))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(UiText.cancel(uiLanguage)) } }
    )
}
