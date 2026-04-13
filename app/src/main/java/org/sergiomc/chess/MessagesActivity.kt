package org.sergiomc.chess

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import org.sergiomc.chess.ui.theme.TeamVoteChessTheme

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
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var messages by remember { mutableStateOf(emptyList<MessageItem>()) }
    var selectedMessage by remember { mutableStateOf<MessageItem?>(null) }

    LaunchedEffect(Unit) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            isLoading = false
            loadError = UiText.joinGameAuthRequired(uiLanguage)
            return@LaunchedEffect
        }

        firestore.collection("inbox")
            .document(uid)
            .collection("messages")
            .orderBy("receivedAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { snap ->
                val rows = snap.documents.mapNotNull { doc ->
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
            .addOnFailureListener {
                isLoading = false
                loadError = UiText.messagesLoadError(uiLanguage)
                messages = emptyList()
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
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

            when {
                isLoading -> Text(UiText.myGamesLoading(uiLanguage), modifier = Modifier.padding(top = 8.dp))
                !loadError.isNullOrBlank() -> Text(loadError.orEmpty(), modifier = Modifier.padding(top = 8.dp))
                messages.isEmpty() -> Text(UiText.messagesEmpty(uiLanguage), modifier = Modifier.padding(top = 8.dp))
                else -> {
                    LazyColumn(modifier = Modifier.padding(top = 12.dp)) {
                        items(messages, key = { it.id }) { item ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedMessage = item }
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(
                                    text = "${UiText.messagesFrom(uiLanguage)}: ${item.fromDisplay}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${UiText.messagesSubject(uiLanguage)}: ${item.subject}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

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
}

