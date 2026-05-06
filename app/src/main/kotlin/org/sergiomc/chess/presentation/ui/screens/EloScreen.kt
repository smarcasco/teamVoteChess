package org.sergiomc.chess.presentation.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText
import org.sergiomc.chess.domain.model.EloEntry
import org.sergiomc.chess.domain.model.EloGroup
import org.sergiomc.chess.presentation.viewmodel.EloUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EloScreen(
    uiLanguage: AppLanguage,
    uiState: EloUiState,
    onBack: () -> Unit,
    onAddPlayer: (name: String, elo: Int, groupId: String) -> Unit,
    onUpdatePlayer: (id: String, name: String, elo: Int, groupId: String) -> Unit,
    onDeletePlayer: (id: String) -> Unit,
    onAddGroup: (groupName: String) -> Unit,
    onDeleteGroup: (id: String) -> Unit
) {
    var showAddPlayerDialog by remember { mutableStateOf(false) }
    var editingPlayer by remember { mutableStateOf<EloEntry?>(null) }
    var deletePlayerTarget by remember { mutableStateOf<EloEntry?>(null) }
    var showManageGroupsDialog by remember { mutableStateOf(false) }
    var selectedGroupId by remember { mutableStateOf<String?>(null) }
    var filterDropdownExpanded by remember { mutableStateOf(false) }

    val filteredPlayers = if (selectedGroupId == null) uiState.players
                         else uiState.players.filter { it.groupId == selectedGroupId }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(UiText.eloTitle(uiLanguage)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = UiText.back(uiLanguage))
                    }
                },
                actions = {
                    IconButton(onClick = { showManageGroupsDialog = true }) {
                        Icon(Icons.Default.Category, contentDescription = UiText.eloManageGroups(uiLanguage))
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddPlayerDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = UiText.eloAdd(uiLanguage))
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {

            // Group filter combo
            val filterLabel = uiState.groups.find { it.id == selectedGroupId }?.groupName
                ?: UiText.eloAll(uiLanguage)
            Box(modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth().clickable { filterDropdownExpanded = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = filterLabel,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                }
                DropdownMenu(
                    expanded = filterDropdownExpanded,
                    onDismissRequest = { filterDropdownExpanded = false },
                    modifier = Modifier.fillMaxWidth(0.9f)
                ) {
                    DropdownMenuItem(
                        text = { Text(UiText.eloAll(uiLanguage)) },
                        onClick = { selectedGroupId = null; filterDropdownExpanded = false }
                    )
                    uiState.groups.forEach { group ->
                        DropdownMenuItem(
                            text = { Text(group.groupName) },
                            onClick = { selectedGroupId = group.id; filterDropdownExpanded = false }
                        )
                    }
                }
            }
            HorizontalDivider()

            // Table header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(UiText.eloColElo(uiLanguage),   fontWeight = FontWeight.Bold, modifier = Modifier.width(72.dp))
                Text(UiText.eloColName(uiLanguage),  fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(UiText.eloColGroup(uiLanguage), fontWeight = FontWeight.Bold, modifier = Modifier.width(88.dp))
                Spacer(modifier = Modifier.width(48.dp))
            }
            HorizontalDivider()

            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (filteredPlayers.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(UiText.eloEmpty(uiLanguage), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(filteredPlayers) { player ->
                        val groupName = uiState.groups.find { it.id == player.groupId }?.groupName ?: ""
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingPlayer = player }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = player.elo.toString(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(72.dp)
                            )
                            Text(
                                text = player.name,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = groupName,
                                modifier = Modifier.width(88.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            IconButton(onClick = { deletePlayerTarget = player }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = UiText.eloDelete(uiLanguage),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }

    // Add player dialog
    if (showAddPlayerDialog) {
        EloPlayerDialog(
            uiLanguage = uiLanguage,
            title = UiText.eloAdd(uiLanguage),
            groups = uiState.groups,
            onDismiss = { showAddPlayerDialog = false },
            onConfirm = { name, elo, groupId ->
                onAddPlayer(name, elo, groupId)
                showAddPlayerDialog = false
            }
        )
    }

    // Edit player dialog
    editingPlayer?.let { player ->
        EloPlayerDialog(
            uiLanguage = uiLanguage,
            title = UiText.eloEdit(uiLanguage),
            initialName = player.name,
            initialElo = player.elo.toString(),
            initialGroupId = player.groupId,
            groups = uiState.groups,
            onDismiss = { editingPlayer = null },
            onConfirm = { name, elo, groupId ->
                onUpdatePlayer(player.id, name, elo, groupId)
                editingPlayer = null
            }
        )
    }

    // Delete player confirm
    deletePlayerTarget?.let { player ->
        AlertDialog(
            onDismissRequest = { deletePlayerTarget = null },
            title = { Text(UiText.eloDelete(uiLanguage)) },
            text = { Text(UiText.eloDeleteConfirm(uiLanguage, player.name)) },
            confirmButton = {
                Button(
                    onClick = { onDeletePlayer(player.id); deletePlayerTarget = null },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(UiText.eloDelete(uiLanguage)) }
            },
            dismissButton = {
                TextButton(onClick = { deletePlayerTarget = null }) { Text(UiText.cancel(uiLanguage)) }
            }
        )
    }

    // Manage groups dialog
    if (showManageGroupsDialog) {
        EloManageGroupsDialog(
            uiLanguage = uiLanguage,
            groups = uiState.groups,
            onAddGroup = onAddGroup,
            onDeleteGroup = onDeleteGroup,
            onDismiss = { showManageGroupsDialog = false }
        )
    }
}

@Composable
private fun EloPlayerDialog(
    uiLanguage: AppLanguage,
    title: String,
    groups: List<EloGroup>,
    initialName: String = "",
    initialElo: String = "",
    initialGroupId: String = "",
    onDismiss: () -> Unit,
    onConfirm: (name: String, elo: Int, groupId: String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var eloText by remember { mutableStateOf(initialElo) }
    var selectedGroupId by remember { mutableStateOf(initialGroupId) }
    var groupDropdownExpanded by remember { mutableStateOf(false) }

    val eloValid = eloText.toIntOrNull() != null
    val nameValid = name.isNotBlank()
    val selectedGroupName = groups.find { it.id == selectedGroupId }?.groupName
        ?: UiText.eloNoGroup(uiLanguage)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                // Group picker
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { groupDropdownExpanded = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = selectedGroupName,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                    }
                    androidx.compose.material3.DropdownMenu(
                        expanded = groupDropdownExpanded,
                        onDismissRequest = { groupDropdownExpanded = false }
                    ) {
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(UiText.eloNoGroup(uiLanguage)) },
                            onClick = { selectedGroupId = ""; groupDropdownExpanded = false }
                        )
                        groups.forEach { group ->
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(group.groupName) },
                                onClick = { selectedGroupId = group.id; groupDropdownExpanded = false }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, eloText.toInt(), selectedGroupId) },
                enabled = nameValid && eloValid
            ) { Text(UiText.saveChanges(uiLanguage)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(UiText.cancel(uiLanguage)) }
        }
    )
}

@Composable
private fun EloManageGroupsDialog(
    uiLanguage: AppLanguage,
    groups: List<EloGroup>,
    onAddGroup: (String) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newGroupName by remember { mutableStateOf("") }
    var deleteGroupTarget by remember { mutableStateOf<EloGroup?>(null) }

    val filteredGroups = remember(newGroupName, groups) {
        if (newGroupName.isBlank()) groups
        else groups.filter { it.groupName.contains(newGroupName.trim(), ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.eloManageGroups(uiLanguage)) },
        text = {
            Column {
                // Add / filter row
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
                                onAddGroup(newGroupName.trim())
                                newGroupName = ""
                            }
                        },
                        enabled = newGroupName.isNotBlank()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = UiText.eloAddGroup(uiLanguage))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(4.dp))

                // Scrollable filtered list
                if (groups.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (uiLanguage == AppLanguage.Spanish) "No hay grupos" else "No groups yet",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (filteredGroups.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (uiLanguage == AppLanguage.Spanish) "Sin resultados" else "No results",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        filteredGroups.forEach { group ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = group.groupName,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                IconButton(onClick = { deleteGroupTarget = group }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(UiText.close(uiLanguage)) }
        }
    )

    // Delete group confirm (nested dialog)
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
            dismissButton = {
                TextButton(onClick = { deleteGroupTarget = null }) { Text(UiText.cancel(uiLanguage)) }
            }
        )
    }
}
