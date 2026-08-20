package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText
import org.sergiomc.chess.domain.model.EloGroup

@Composable
fun EloPlayerDialog(
    uiLanguage: AppLanguage,
    title: String,
    groups: List<EloGroup>,
    initialName: String = "",
    initialElo: String = "",
    initialGroupId: String = "",
    initialComment: String = "",
    onDismiss: () -> Unit,
    onConfirm: (name: String, elo: Int, groupId: String, comment: String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var eloText by remember { mutableStateOf(initialElo) }
    var selectedGroupId by remember { mutableStateOf(initialGroupId) }
    var commentList by remember(initialComment) {
        mutableStateOf(if (initialComment.isBlank()) emptyList<String>() else initialComment.split("#").filter { it.isNotBlank() })
    }
    var newComment by remember { mutableStateOf("") }
    var groupDropdownExpanded by remember { mutableStateOf(false) }

    val eloValid = eloText.toIntOrNull() != null
    val nameValid = name.isNotBlank()

    fun groupDisplayName(g: EloGroup): String = if (g.isSubGroup) {
        "${groups.find { it.id == g.parentId }?.groupName ?: ""}/${g.groupName}"
    } else g.groupName

    val selectedDisplayName = groups.find { it.id == selectedGroupId }
        ?.let { groupDisplayName(it) } ?: UiText.eloNoGroup(uiLanguage)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(UiText.eloNameLabel(uiLanguage)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = eloText,
                    onValueChange = { if (it.isEmpty() || it.all { c -> c.isDigit() }) eloText = it },
                    label = { Text(UiText.eloEloLabel(uiLanguage)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    isError = eloText.isNotEmpty() && !eloValid
                )
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedCard(modifier = Modifier.fillMaxWidth().clickable { groupDropdownExpanded = true }) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = selectedDisplayName, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                    }
                    DropdownMenu(expanded = groupDropdownExpanded, onDismissRequest = { groupDropdownExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text(UiText.eloNoGroup(uiLanguage)) },
                            onClick = { selectedGroupId = ""; groupDropdownExpanded = false }
                        )
                        groups.filter { !it.isSubGroup }.forEach { group ->
                            DropdownMenuItem(
                                text = { Text(group.groupName, fontWeight = FontWeight.Medium) },
                                onClick = { selectedGroupId = group.id; groupDropdownExpanded = false }
                            )
                            groups.filter { it.parentId == group.id }.forEach { sub ->
                                DropdownMenuItem(
                                    text = { Text("  ↳ ${sub.groupName}") },
                                    onClick = { selectedGroupId = sub.id; groupDropdownExpanded = false }
                                )
                            }
                        }
                    }
                }
                
                // Comments Section
                if (title == UiText.eloEdit(uiLanguage)) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = if (uiLanguage == AppLanguage.Spanish) "Comentarios" else "Comments",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    commentList.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "• $item",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall
                            )
                            IconButton(onClick = {
                                commentList = commentList.toMutableList().apply { removeAt(index) }
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OutlinedTextField(
                            value = newComment,
                            onValueChange = { newComment = it },
                            label = { Text(if (uiLanguage == AppLanguage.Spanish) "Añadir comentario" else "Add comment") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        IconButton(onClick = {
                            if (newComment.isNotBlank()) {
                                commentList = commentList + newComment.trim()
                                newComment = ""
                            }
                        }) {
                            Icon(Icons.Default.Add, contentDescription = null)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalComment = commentList.joinToString("#")
                    onConfirm(name, eloText.toInt(), selectedGroupId, finalComment)
                },
                enabled = nameValid && eloValid
            ) {
                Text(UiText.saveChanges(uiLanguage))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(UiText.cancel(uiLanguage)) } }
    )
}
