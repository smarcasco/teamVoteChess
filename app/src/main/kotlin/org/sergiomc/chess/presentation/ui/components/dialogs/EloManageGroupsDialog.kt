package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText
import org.sergiomc.chess.domain.model.EloGroup

@Composable
fun EloManageGroupsDialog(
    uiLanguage: AppLanguage,
    groups: List<EloGroup>,
    onAddGroup: (groupName: String, parentId: String) -> Unit,
    onUpdateGroup: (id: String, groupName: String, parentId: String) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newGroupName by remember { mutableStateOf("") }
    var selectedParentId by remember { mutableStateOf("") }
    var parentDropdownExpanded by remember { mutableStateOf(false) }
    var deleteGroupTarget by remember { mutableStateOf<EloGroup?>(null) }
    var editingGroup by remember { mutableStateOf<EloGroup?>(null) }

    val topLevelGroups = groups.filter { !it.isSubGroup }
    val selectedParentName = topLevelGroups.find { it.id == selectedParentId }?.groupName ?: ""

    val filteredGroups = remember(newGroupName, groups) {
        if (newGroupName.isBlank()) groups
        else groups.filter { it.groupName.contains(newGroupName.trim(), ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.eloManageGroups(uiLanguage)) },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newGroupName,
                        onValueChange = { newGroupName = it },
                        label = { Text(UiText.eloGroupNameLabel(uiLanguage)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (newGroupName.isNotBlank()) {
                                onAddGroup(newGroupName.trim(), selectedParentId)
                                newGroupName = ""
                                selectedParentId = ""
                            }
                        },
                        enabled = newGroupName.isNotBlank()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = UiText.eloAddGroup(uiLanguage))
                    }
                }

                if (topLevelGroups.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedCard(modifier = Modifier.fillMaxWidth().clickable { parentDropdownExpanded = true }) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(4.dp))

                if (groups.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        Text(if (uiLanguage == AppLanguage.Spanish) "No hay grupos" else "No groups yet",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else if (filteredGroups.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        Text(if (uiLanguage == AppLanguage.Spanish) "Sin resultados" else "No results",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp).verticalScroll(rememberScrollState())
                    ) {
                        filteredGroups.forEach { group ->
                            val parentName = if (group.isSubGroup) groups.find { it.id == group.parentId }?.groupName else null
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (group.isSubGroup) "  ↳ ${group.groupName}" else group.groupName,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    if (parentName != null) {
                                        Text(
                                            text = parentName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(start = 16.dp)
                                        )
                                    }
                                }
                                IconButton(onClick = { editingGroup = group }) {
                                    Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { deleteGroupTarget = group }) {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(UiText.close(uiLanguage)) } }
    )

    editingGroup?.let { group ->
        EloEditGroupDialog(
            uiLanguage = uiLanguage,
            group = group,
            topLevelGroups = topLevelGroups.filter { it.id != group.id },
            onDismiss = { editingGroup = null },
            onConfirm = { newName, newParentId ->
                onUpdateGroup(group.id, newName, newParentId)
                editingGroup = null
            }
        )
    }

    deleteGroupTarget?.let { group ->
        AlertDialog(
            onDismissRequest = { deleteGroupTarget = null },
            title = { Text(UiText.eloDeleteGroup(uiLanguage)) },
            text = { Text(UiText.eloDeleteGroupConfirm(uiLanguage, group.groupName)) },
            confirmButton = {
                Button(
                    onClick = { onDeleteGroup(group.id); deleteGroupTarget = null },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(UiText.eloDelete(uiLanguage)) }
            },
            dismissButton = { TextButton(onClick = { deleteGroupTarget = null }) { Text(UiText.cancel(uiLanguage)) } }
        )
    }
}
