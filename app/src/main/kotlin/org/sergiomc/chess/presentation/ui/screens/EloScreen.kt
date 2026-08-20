package org.sergiomc.chess.presentation.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText
import org.sergiomc.chess.domain.model.EloEntry
import org.sergiomc.chess.presentation.ui.components.dialogs.EloManageGroupsDialog
import org.sergiomc.chess.presentation.ui.components.dialogs.EloPlayerDialog
import org.sergiomc.chess.presentation.ui.components.dialogs.HelpContent
import org.sergiomc.chess.presentation.ui.components.dialogs.HelpDialog
import org.sergiomc.chess.presentation.ui.components.dialogs.HelpIconButton
import org.sergiomc.chess.presentation.viewmodel.EloUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EloScreen(
    uiLanguage: AppLanguage,
    uiState: EloUiState,
    onBack: () -> Unit,
    onAddPlayer: (name: String, elo: Int, groupId: String, comment: String) -> Unit,
    onUpdatePlayer: (id: String, name: String, elo: Int, groupId: String, comment: String) -> Unit,
    onDeletePlayer: (id: String) -> Unit,
    onAddGroup: (groupName: String, parentId: String) -> Unit,
    onUpdateGroup: (id: String, groupName: String, parentId: String) -> Unit,
    onDeleteGroup: (id: String) -> Unit
) {
    var showAddPlayerDialog by remember { mutableStateOf(false) }
    var editingPlayer by remember { mutableStateOf<EloEntry?>(null) }
    var deletePlayerTarget by remember { mutableStateOf<EloEntry?>(null) }
    var showManageGroupsDialog by remember { mutableStateOf(false) }
    var selectedGroupId by remember { mutableStateOf<String?>(null) }
    var selectedSubGroupId by remember { mutableStateOf<String?>(null) }
    var filterDropdownExpanded by remember { mutableStateOf(false) }
    var subFilterDropdownExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isFilterPanelExpanded by remember { mutableStateOf(true) }

    val topLevelGroups = uiState.groups.filter { !it.isSubGroup }
    val subGroupsOfSelected = if (selectedGroupId != null)
        uiState.groups.filter { it.parentId == selectedGroupId }
    else emptyList()

    val filteredPlayers = uiState.players.filter { player ->
        val matchesGroup = when {
            selectedSubGroupId != null -> player.groupId == selectedSubGroupId
            selectedGroupId != null -> {
                val childIds = uiState.groups.filter { it.parentId == selectedGroupId }.map { it.id }.toSet()
                player.groupId == selectedGroupId || player.groupId in childIds
            }
            else -> true
        }
        val matchesSearch = searchQuery.isBlank() || player.name.contains(searchQuery, ignoreCase = true)
        matchesGroup && matchesSearch
    }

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
                    IconButton(onClick = { isFilterPanelExpanded = !isFilterPanelExpanded }) {
                        Icon(
                            imageVector = if (isFilterPanelExpanded) Icons.Default.ExpandLess else Icons.Default.MoreVert,
                            contentDescription = if (uiLanguage == AppLanguage.Spanish) "Mostrar/ocultar filtros" else "Show/hide filters"
                        )
                    }
                    IconButton(onClick = { showManageGroupsDialog = true }) {
                        Icon(Icons.Default.Category, contentDescription = UiText.eloManageGroups(uiLanguage))
                    }
                    var showHelpDialog by remember { mutableStateOf(false) }
                    HelpIconButton(onClick = { showHelpDialog = true }, uiLanguage = uiLanguage)
                    if (showHelpDialog) {
                        HelpDialog(
                            title = HelpContent.eloTitle(uiLanguage),
                            sections = HelpContent.eloSections(uiLanguage),
                            onDismiss = { showHelpDialog = false }
                        )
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

            AnimatedVisibility(visible = isFilterPanelExpanded) {
                Column {
                    // ── Group filter combo (top-level groups only) ──
                    val groupFilterLabel = topLevelGroups.find { it.id == selectedGroupId }?.groupName
                        ?: UiText.eloAll(uiLanguage)
                    Box(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp)) {
                        OutlinedCard(modifier = Modifier.fillMaxWidth().clickable { filterDropdownExpanded = true }) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(groupFilterLabel, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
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
                                onClick = { selectedGroupId = null; selectedSubGroupId = null; filterDropdownExpanded = false }
                            )
                            topLevelGroups.forEach { group ->
                                DropdownMenuItem(
                                    text = { Text(group.groupName) },
                                    onClick = { selectedGroupId = group.id; selectedSubGroupId = null; filterDropdownExpanded = false }
                                )
                            }
                        }
                    }

                    // ── Subgroup filter combo (only when selected group has subgroups) ──
                    if (subGroupsOfSelected.isNotEmpty()) {
                        val subFilterLabel = subGroupsOfSelected.find { it.id == selectedSubGroupId }?.groupName
                            ?: UiText.eloAll(uiLanguage)
                        Box(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) {
                            OutlinedCard(modifier = Modifier.fillMaxWidth().clickable { subFilterDropdownExpanded = true }) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${UiText.eloSubGroup(uiLanguage)}: $subFilterLabel",
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                }
                            }
                            DropdownMenu(
                                expanded = subFilterDropdownExpanded,
                                onDismissRequest = { subFilterDropdownExpanded = false },
                                modifier = Modifier.fillMaxWidth(0.9f)
                            ) {
                                DropdownMenuItem(
                                    text = { Text(UiText.eloAll(uiLanguage)) },
                                    onClick = { selectedSubGroupId = null; subFilterDropdownExpanded = false }
                                )
                                subGroupsOfSelected.forEach { subGroup ->
                                    DropdownMenuItem(
                                        text = { Text(subGroup.groupName) },
                                        onClick = { selectedSubGroupId = subGroup.id; subFilterDropdownExpanded = false }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it.uppercase() },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        placeholder = { Text(UiText.eloSearchLabel(uiLanguage)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = UiText.clear(uiLanguage))
                                }
                            }
                        }
                    )
                }
            }

            HorizontalDivider()

            // Table header
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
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
                        val playerGroup = uiState.groups.find { it.id == player.groupId }
                        val groupName = if (playerGroup?.isSubGroup == true) {
                            val parent = uiState.groups.find { it.id == playerGroup.parentId }?.groupName ?: ""
                            "$parent/${playerGroup.groupName}"
                        } else {
                            playerGroup?.groupName ?: ""
                        }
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
                            Text(text = player.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = groupName,
                                modifier = Modifier.width(88.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            IconButton(onClick = { deletePlayerTarget = player }) {
                                Icon(Icons.Default.Delete, contentDescription = UiText.eloDelete(uiLanguage), tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }

    if (showAddPlayerDialog) {
        EloPlayerDialog(
            uiLanguage = uiLanguage,
            title = UiText.eloAdd(uiLanguage),
            groups = uiState.groups,
            initialGroupId = selectedSubGroupId ?: selectedGroupId ?: "",
            onDismiss = { showAddPlayerDialog = false },
            onConfirm = { name, elo, groupId, comment ->
                onAddPlayer(name, elo, groupId, comment)
                showAddPlayerDialog = false
            }
        )
    }

    editingPlayer?.let { player ->
        EloPlayerDialog(
            uiLanguage = uiLanguage,
            title = UiText.eloEdit(uiLanguage),
            initialName = player.name,
            initialElo = player.elo.toString(),
            initialGroupId = player.groupId,
            initialComment = player.comment,
            groups = uiState.groups,
            onDismiss = { editingPlayer = null },
            onConfirm = { name, elo, groupId, comment ->
                onUpdatePlayer(player.id, name, elo, groupId, comment)
                editingPlayer = null
            }
        )
    }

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

    if (showManageGroupsDialog) {
        EloManageGroupsDialog(
            uiLanguage = uiLanguage,
            groups = uiState.groups,
            onAddGroup = onAddGroup,
            onUpdateGroup = onUpdateGroup,
            onDeleteGroup = onDeleteGroup,
            onDismiss = { showManageGroupsDialog = false }
        )
    }
}
