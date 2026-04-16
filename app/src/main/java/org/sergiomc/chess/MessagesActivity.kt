package org.sergiomc.chess

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.functions.FirebaseFunctions
import org.sergiomc.chess.presentation.ui.theme.TeamVoteChessTheme

import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MessagesActivity : ComponentActivity() {
    companion object {
        const val EXTRA_LANGUAGE_CODE = "extra_language_code"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UiText.init(applicationContext)
        enableEdgeToEdge()
        val appLanguage = AppLanguage.fromCode(intent.getStringExtra(EXTRA_LANGUAGE_CODE))
        setContent {
            TeamVoteChessTheme {
                MessagesScreen(
                    uiLanguage = appLanguage,
                    onExit = { finish() }
                )
            }
        }
    }
}

private data class MessageItem(
    val id: String,
    val fromDisplay: String,
    val subject: String,
    val content: String,
    val createdAtMs: Long
)

@Composable
private fun MessagesScreen(
    uiLanguage: AppLanguage,
    onExit: () -> Unit
) {
    val auth = remember { FirebaseAuth.getInstance() }
    val firestore = remember { FirebaseFirestore.getInstance() }
    val functions = remember { FirebaseFunctions.getInstance("europe-west1") }

    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var messages by remember { mutableStateOf(emptyList<MessageItem>()) }
    var selectedIds by remember { mutableStateOf(emptySet<String>()) }
    var selectedMessage by remember { mutableStateOf<MessageItem?>(null) }

    // Compose / Reply dialog
    var showComposeDialog by remember { mutableStateOf(false) }
    var composePrefilledSubject by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var sendError by remember { mutableStateOf<String?>(null) }

    // Delete confirm dialog
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    var deleteError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            isLoading = false
            loadError = UiText.joinGameAuthRequired(uiLanguage)
            return@DisposableEffect onDispose {}
        }

        val registration = firestore.collection("inbox")
            .document(uid)
            .collection("messages")
            .orderBy("receivedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    isLoading = false
                    loadError = UiText.messagesLoadError(uiLanguage)
                    messages = emptyList()
                    return@addSnapshotListener
                }
                val rows = snap?.documents.orEmpty().mapNotNull { doc ->
                    if (!doc.exists()) return@mapNotNull null
                    val sender = doc.getString("emisor")
                        ?: doc.getString("fromName")
                        ?: doc.getString("fromUid")
                        ?: ""
                    val subject = doc.getString("asunto")
                        ?: doc.getString("subject")
                        ?: ""
                    val content = doc.getString("mensaje")
                        ?: doc.getString("content")
                        ?: doc.getString("body")
                        ?: ""
                    val createdAt = doc.getTimestamp("receivedAt")?.toDate()?.time
                        ?: doc.getTimestamp("createdAt")?.toDate()?.time
                        ?: 0L
                    MessageItem(
                        id = doc.id,
                        fromDisplay = sender.ifBlank { "-" },
                        subject = subject.ifBlank { "-" },
                        content = content,
                        createdAtMs = createdAt
                    )
                }.sortedByDescending { it.createdAtMs }

                isLoading = false
                loadError = null
                messages = rows
            }

        onDispose {
            registration.remove()
        }
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.Top
        ) {
            // ── Title bar ────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = UiText.messagesTitle(uiLanguage),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(onClick = onExit) {
                    Text(UiText.exit(uiLanguage))
                }
            }

            // ── Action toolbar: +  Delete  Reply ─────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    composePrefilledSubject = ""
                    showComposeDialog = true
                }) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = UiText.messagesNew(uiLanguage)
                    )
                }
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    enabled = selectedIds.isNotEmpty()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = UiText.messagesDelete(uiLanguage)
                    )
                }
                IconButton(
                    onClick = {
                        val msg = messages.find { it.id == selectedIds.first() }
                        composePrefilledSubject = "Re: ${msg?.subject.orEmpty()}"
                        showComposeDialog = true
                    },
                    enabled = selectedIds.size == 1
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Reply,
                        contentDescription = UiText.messagesReply(uiLanguage)
                    )
                }
            }

            // ── Table ─────────────────────────────────────────────────────
            when {
                isLoading -> Text(
                    UiText.myGamesLoading(uiLanguage),
                    modifier = Modifier.padding(top = 8.dp)
                )
                !loadError.isNullOrBlank() -> Text(
                    loadError.orEmpty(),
                    modifier = Modifier.padding(top = 8.dp)
                )
                messages.isEmpty() -> Text(
                    UiText.messagesEmpty(uiLanguage),
                    modifier = Modifier.padding(top = 8.dp)
                )
                else -> {
                    val allSelected = selectedIds.containsAll(messages.map { it.id })

                    // Fixed header — always visible, outside LazyColumn
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = allSelected,
                            onCheckedChange = { checked ->
                                selectedIds = if (checked)
                                    messages.map { it.id }.toSet()
                                else
                                    emptySet()
                            },
                            modifier = Modifier.width(40.dp)
                        )
                        Text(
                            text = UiText.messagesFrom(uiLanguage),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = UiText.messagesSubject(uiLanguage),
                            modifier = Modifier.weight(2f),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    HorizontalDivider()

                    // Scrollable rows
                    LazyColumn(modifier = Modifier.fillMaxWidth()) {
                        items(messages, key = { it.id }) { item ->
                            val isChecked = item.id in selectedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedMessage = item }
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        selectedIds = if (checked)
                                            selectedIds + item.id
                                        else
                                            selectedIds - item.id
                                    },
                                    modifier = Modifier.width(40.dp)
                                )
                                Text(
                                    text = item.fromDisplay,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.subject,
                                    modifier = Modifier.weight(2f),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }

    // ── Message detail dialog ─────────────────────────────────────────────
    selectedMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { selectedMessage = null },
            title = { Text(msg.subject) },
            text = {
                Column {
                    Text("${UiText.messagesFrom(uiLanguage)}: ${msg.fromDisplay}")
                    Text(
                        text = msg.content.ifBlank { "-" },
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedMessage = null }) {
                    Text(UiText.close(uiLanguage))
                }
            }
        )
    }

    // ── Delete confirm dialog ─────────────────────────────────────────────
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { if (!isDeleting) showDeleteConfirm = false },
            title = { Text(UiText.messagesDelete(uiLanguage)) },
            text = {
                Column {
                    Text(UiText.messagesDeleteConfirm(uiLanguage))
                    if (!deleteError.isNullOrBlank()) {
                        Text(
                            text = deleteError.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isDeleting,
                    onClick = {
                        val uid = auth.currentUser?.uid ?: return@TextButton
                        isDeleting = true
                        deleteError = null
                        val batch = firestore.batch()
                        selectedIds.forEach { msgId ->
                            batch.delete(
                                firestore.collection("inbox")
                                    .document(uid)
                                    .collection("messages")
                                    .document(msgId)
                            )
                        }
                        batch.commit()
                            .addOnSuccessListener {
                                isDeleting = false
                                messages = messages.filter { it.id !in selectedIds }
                                selectedIds = emptySet()
                                showDeleteConfirm = false
                            }
                            .addOnFailureListener {
                                isDeleting = false
                                deleteError = UiText.messagesDeleteError(uiLanguage)
                            }
                    }
                ) {
                    Text(UiText.messagesDelete(uiLanguage))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false },
                    enabled = !isDeleting
                ) {
                    Text(UiText.cancel(uiLanguage))
                }
            }
        )
    }

    // ── Compose / Reply dialog ────────────────────────────────────────────
    if (showComposeDialog) {
        ComposeMessageDialog(
            uiLanguage = uiLanguage,
            prefilledSubject = composePrefilledSubject,
            isSending = isSending,
            error = sendError,
            onDismiss = {
                showComposeDialog = false
                sendError = null
            },
            onSend = { toEmail, subject, body ->
                isSending = true
                sendError = null
                // Primero buscamos el uid del destinatario por su email
                firestore.collection("users")
                    .whereEqualTo("email", toEmail)
                    .limit(1)
                    .get()
                    .addOnSuccessListener { snap ->
                        val recipientDoc = snap.documents.firstOrNull()
                        if (recipientDoc == null) {
                            isSending = false
                            sendError = UiText.messagesComposeUserNotFound(uiLanguage)
                            return@addOnSuccessListener
                        }
                        val recipientUid = recipientDoc.id
                        functions.getHttpsCallable("sendInboxMessage")
                            .call(mapOf("toUid" to recipientUid, "asunto" to subject, "mensaje" to body))
                            .addOnSuccessListener {
                                isSending = false
                                showComposeDialog = false
                            }
                            .addOnFailureListener {
                                isSending = false
                                sendError = UiText.messagesSendError(uiLanguage)
                            }
                    }
                    .addOnFailureListener {
                        isSending = false
                        sendError = UiText.messagesSendError(uiLanguage)
                    }
            }
        )
    }
}

@Composable
private fun ComposeMessageDialog(
    uiLanguage: AppLanguage,
    prefilledSubject: String,
    isSending: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSend: (toEmail: String, subject: String, body: String) -> Unit
) {
    var toEmail by remember(prefilledSubject) { mutableStateOf("") }
    var subject by remember(prefilledSubject) { mutableStateOf(prefilledSubject) }
    var body by remember(prefilledSubject) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.messagesNew(uiLanguage)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = toEmail,
                    onValueChange = { toEmail = it.trim() },
                    label = { Text(UiText.messagesComposeTo(uiLanguage)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    enabled = !isSending,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text(UiText.messagesSubject(uiLanguage)) },
                    singleLine = true,
                    enabled = !isSending,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text(UiText.messagesComposeBody(uiLanguage)) },
                    enabled = !isSending,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    maxLines = 5
                )
                if (!error.isNullOrBlank()) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSend(toEmail, subject, body) },
                enabled = !isSending && toEmail.isNotBlank() && subject.isNotBlank() && body.isNotBlank()
            ) {
                Text(
                    if (isSending) UiText.messagesComposeSending(uiLanguage)
                    else UiText.messagesComposeSend(uiLanguage)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSending) {
                Text(UiText.cancel(uiLanguage))
            }
        }
    )
}
