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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EloScreen(
    uiLanguage: AppLanguage,
    entries: List<EloEntry>,
    onBack: () -> Unit,
    onAdd: (name: String, elo: Int) -> Unit,
    onUpdate: (id: String, name: String, elo: Int) -> Unit,
    onDelete: (id: String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<EloEntry?>(null) }
    var deleteTarget by remember { mutableStateOf<EloEntry?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(UiText.eloTitle(uiLanguage)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = UiText.back(uiLanguage))
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = UiText.eloAdd(uiLanguage))
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            // Header row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = UiText.eloColElo(uiLanguage),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(80.dp)
                )
                Text(
                    text = UiText.eloColName(uiLanguage),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }
            HorizontalDivider()

            if (entries.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(UiText.eloEmpty(uiLanguage), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(entries) { index, entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingEntry = entry }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = entry.elo.toString(),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(80.dp)
                            )
                            Text(
                                text = entry.name,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { deleteTarget = entry }) {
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

    // Add dialog
    if (showAddDialog) {
        EloEntryDialog(
            uiLanguage = uiLanguage,
            title = UiText.eloAdd(uiLanguage),
            initialName = "",
            initialElo = "",
            onDismiss = { showAddDialog = false },
            onConfirm = { name, elo ->
                onAdd(name, elo)
                showAddDialog = false
            }
        )
    }

    // Edit dialog
    editingEntry?.let { entry ->
        EloEntryDialog(
            uiLanguage = uiLanguage,
            title = UiText.eloEdit(uiLanguage),
            initialName = entry.name,
            initialElo = entry.elo.toString(),
            onDismiss = { editingEntry = null },
            onConfirm = { name, elo ->
                onUpdate(entry.id, name, elo)
                editingEntry = null
            }
        )
    }

    // Delete confirm dialog
    deleteTarget?.let { entry ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(UiText.eloDelete(uiLanguage)) },
            text = { Text(UiText.eloDeleteConfirm(uiLanguage, entry.name)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(entry.id)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(UiText.eloDelete(uiLanguage))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(UiText.cancel(uiLanguage))
                }
            }
        )
    }
}

@Composable
private fun EloEntryDialog(
    uiLanguage: AppLanguage,
    title: String,
    initialName: String,
    initialElo: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, elo: Int) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var eloText by remember { mutableStateOf(initialElo) }
    val eloValid = eloText.toIntOrNull() != null
    val nameValid = name.isNotBlank()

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
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, eloText.toInt()) },
                enabled = nameValid && eloValid
            ) {
                Text(UiText.saveChanges(uiLanguage))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(UiText.cancel(uiLanguage))
            }
        }
    )
}

