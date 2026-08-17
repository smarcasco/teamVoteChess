package org.sergiomc.chess.presentation.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText
import org.sergiomc.chess.domain.model.EloEntry
import org.sergiomc.chess.domain.model.EloGroup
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

// ── Player dialog ──────────────────────────────────────────────────────────────

@Composable
private fun EloPlayerDialog(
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


// ── Manage groups dialog ───────────────────────────────────────────────────────

@Composable
private fun EloManageGroupsDialog(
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
                // Add field (doubles as search filter)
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

                // Parent selector for new group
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

                // Scrollable filtered list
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

// ── Edit group dialog ──────────────────────────────────────────────────────────

@Composable
private fun EloEditGroupDialog(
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
