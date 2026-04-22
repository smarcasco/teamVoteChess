package org.sergiomc.chess

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import org.sergiomc.chess.presentation.ui.theme.TeamVoteChessTheme

data class ChatMessage(val uid: String, val name: String, val message: String)

@AndroidEntryPoint
class ChatActivity : ComponentActivity() {

    companion object {
        const val EXTRA_LANGUAGE_CODE = "extra_language_code"
        const val EXTRA_GAME_ID = "extra_game_id"
        const val EXTRA_TEAM = "extra_team"
        const val EXTRA_CURRENT_USER_NAME = "extra_current_user_name"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UiText.init(applicationContext)
        enableEdgeToEdge()
        val appLanguage = AppLanguage.fromCode(intent.getStringExtra(EXTRA_LANGUAGE_CODE))
        val gameId = intent.getStringExtra(EXTRA_GAME_ID) ?: ""
        val team = intent.getStringExtra(EXTRA_TEAM) ?: "white"
        val currentUserName = intent.getStringExtra(EXTRA_CURRENT_USER_NAME) ?: ""

        setContent {
            TeamVoteChessTheme {
                ChatScreen(
                    gameId = gameId,
                    team = team,
                    currentUserName = currentUserName,
                    uiLanguage = appLanguage,
                    onBack = { finish() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatScreen(
    gameId: String,
    team: String,
    currentUserName: String,
    uiLanguage: AppLanguage,
    onBack: () -> Unit
) {
    val auth = remember { FirebaseAuth.getInstance() }
    val firestore = remember { FirebaseFirestore.getInstance() }
    val currentUid = auth.currentUser?.uid ?: ""
    val isTeamChat = team == "team"
    val chatCollection = if (isTeamChat) "messages" else "chat_$team"
    val parentCollection = if (isTeamChat) "teams" else "games"

    var messages by remember { mutableStateOf(emptyList<ChatMessage>()) }
    var inputText by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var sendError by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    DisposableEffect(gameId, team) {
        if (gameId.isBlank()) return@DisposableEffect onDispose {}
        val reg = firestore.collection(parentCollection).document(gameId)
            .collection(chatCollection)
            .orderBy("sentAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    sendError = error.message
                    return@addSnapshotListener
                }
                val msgs = snap?.documents.orEmpty().mapNotNull { doc ->
                    val msg = doc.getString("message") ?: return@mapNotNull null
                    val msgUid = doc.getString("uid") ?: doc.getString("userId") ?: ""
                    val msgName = doc.getString("name") ?: doc.getString("userName") ?: ""
                    ChatMessage(
                        uid = msgUid,
                        name = msgName,
                        message = msg
                    )
                }
                messages = msgs
                scope.launch {
                    if (msgs.isNotEmpty()) listState.animateScrollToItem(msgs.lastIndex)
                }
            }
        onDispose { reg.remove() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val title = if (isTeamChat) {
                        // For team chat, we might want to pass the team name as well
                        // But for now, we use a generic "Team Chat" or the ID
                        UiText.teamChat(uiLanguage)
                    } else {
                        UiText.teamChatTitle(uiLanguage, team)
                    }
                    Text(
                        text = title,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = UiText.close(uiLanguage)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 12.dp)
        ) {
            // Messages list
            if (messages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = UiText.teamChatEmpty(uiLanguage),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(messages) { msg ->
                        val isMe = msg.uid == currentUid
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (isMe) Alignment.End else Alignment.Start
                        ) {
                            Text(
                                text = if (isMe) UiText.teamChatMe(uiLanguage) else msg.name,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isMe)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            Surface(
                                color = if (isMe)
                                    MaterialTheme.colorScheme.primaryContainer
                                else
                                    MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                Text(
                                    text = msg.message,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }

            // Error message
            if (sendError != null) {
                Text(
                    text = sendError!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // Input row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text(UiText.teamChatPlaceholder(uiLanguage)) },
                    modifier = Modifier.weight(1f),
                    maxLines = 3,
                    enabled = !isSending
                )
                Button(
                    onClick = {
                        val text = inputText.trim()
                        if (text.isBlank()) return@Button
                        isSending = true
                        sendError = null
                        
                        val data = if (isTeamChat) {
                            hashMapOf(
                                "userId" to currentUid,
                                "userName" to currentUserName,
                                "message" to text,
                                "sentAt" to FieldValue.serverTimestamp()
                            )
                        } else {
                            hashMapOf(
                                "uid" to currentUid,
                                "name" to currentUserName,
                                "message" to text,
                                "sentAt" to FieldValue.serverTimestamp()
                            )
                        }
                        
                        firestore.collection(parentCollection).document(gameId)
                            .collection(chatCollection)
                            .add(data)
                            .addOnSuccessListener {
                                isSending = false
                                inputText = ""
                            }
                            .addOnFailureListener {
                                isSending = false
                                sendError = it.message ?: UiText.teamChatError(uiLanguage)
                            }
                    },
                    enabled = !isSending && inputText.isNotBlank()
                ) {
                    Text(
                        if (isSending) UiText.teamChatSending(uiLanguage)
                        else UiText.teamChatSend(uiLanguage)
                    )
                }
            }
        }
    }
}

