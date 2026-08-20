package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.sergiomc.chess.AppLanguage

@Composable
fun StoryEditPanel(
    uiLanguage: AppLanguage,
    correctMoveMode: Boolean,
    pendingWrongSan: String?,
    saving: Boolean,
    saveMessage: String?,
    onCorrectMoveModeChange: (Boolean) -> Unit,
    onSaveDescription: (String, String) -> Unit,
    onDismissMessage: () -> Unit,
    onSaveFen: () -> Unit,
    onAddMove: () -> Unit,
    onDeleteMove: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (uiLanguage == AppLanguage.Spanish) "Panel de Creador" else "Creator Panel",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                if (saving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onSaveFen, enabled = !saving) {
                    Text(if (uiLanguage == AppLanguage.Spanish) "Guardar FEN" else "Save FEN", fontSize = 11.sp)
                }
                TextButton(onClick = onAddMove, enabled = !saving) {
                    Text(if (uiLanguage == AppLanguage.Spanish) "Añadir Mov" else "Add Move", fontSize = 11.sp)
                }
                TextButton(
                    onClick = onDeleteMove,
                    enabled = !saving,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (uiLanguage == AppLanguage.Spanish) "Borrar Mov" else "Delete Move", fontSize = 11.sp)
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), thickness = 0.5.dp)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = correctMoveMode,
                    onCheckedChange = onCorrectMoveModeChange,
                    modifier = Modifier.scale(0.8f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (correctMoveMode) {
                        if (uiLanguage == AppLanguage.Spanish) "Editando Movimiento Correcto" else "Editing Correct Move"
                    } else {
                        if (uiLanguage == AppLanguage.Spanish) "Editando Respuestas a Fallos" else "Editing Wrong Move Responses"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (!correctMoveMode) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (pendingWrongSan != null) {
                            (if (uiLanguage == AppLanguage.Spanish) "Editando respuesta para: " else "Editing response for: ") + pendingWrongSan
                        } else {
                            if (uiLanguage == AppLanguage.Spanish) "Mueve o pulsa 'Por Defecto'" else "Move or tap 'Default'"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (pendingWrongSan != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.weight(1f).padding(top = 4.dp)
                    )
                    TextButton(
                        onClick = { onSaveDescription("es", "##DEFAULT##") },
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(if (uiLanguage == AppLanguage.Spanish) "Por Defecto" else "Default", fontSize = 10.sp)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            var textEs by remember(pendingWrongSan) { mutableStateOf("") }
            var textEn by remember(pendingWrongSan) { mutableStateOf("") }

            OutlinedTextField(
                value = textEs,
                onValueChange = { textEs = it },
                label = { Text("Descripción (ES)") },
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodySmall
            )
            Button(
                onClick = { onSaveDescription("es", textEs) },
                modifier = Modifier.align(Alignment.End),
                enabled = !saving && textEs.isNotBlank()
            ) {
                Text("Guardar ES", fontSize = 12.sp)
            }

            Spacer(Modifier.height(4.dp))

            OutlinedTextField(
                value = textEn,
                onValueChange = { textEn = it },
                label = { Text("Description (EN)") },
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodySmall
            )
            Button(
                onClick = { onSaveDescription("en", textEn) },
                modifier = Modifier.align(Alignment.End),
                enabled = !saving && textEn.isNotBlank()
            ) {
                Text("Save EN", fontSize = 12.sp)
            }

            if (saveMessage != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(4.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(saveMessage, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismissMessage, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
