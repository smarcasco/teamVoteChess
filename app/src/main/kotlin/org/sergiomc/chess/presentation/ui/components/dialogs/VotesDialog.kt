package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText

@Composable
fun VotesDialog(
    uiLanguage: AppLanguage,
    players: Map<String, String>,
    playerTeams: Map<String, String>,
    playerEmails: Map<String, String> = emptyMap(),
    currentVotes: Map<String, String>,
    usersWhoHaventVoted: List<String>,
    skippedPlayers: List<String>,
    myUid: String,
    turn: String,
    maxMoves: Int = 1,
    isGameFinished: Boolean = false,
    onSkipPlayerTurn: (String) -> Unit = {},
    onActAsStudent: (String) -> Unit = {},
    studentUids: List<String> = emptyList(),
    playerJoinedAt: Map<String, Long> = emptyMap(),
    onDismiss: () -> Unit
) {
    val myTeam = playerTeams[myUid]?.lowercase()
    
    val myVotesCount = currentVotes.keys.count { it == myUid || it.startsWith("${myUid}_") }
    val hasVotedAll = myVotesCount >= maxMoves
    val isMyTeamTurn = myTeam == turn.lowercase()

    var showSkipConfirmDialog by remember { mutableStateOf<String?>(null) }
    var studentToVoteFor by remember { mutableStateOf<String?>(null) }

    if (showSkipConfirmDialog != null) {
        AlertDialog(
            onDismissRequest = { showSkipConfirmDialog = null },
            title = { Text(if (uiLanguage == AppLanguage.Spanish) "Confirmar" else "Confirm") },
            text = { Text(if (uiLanguage == AppLanguage.Spanish) "¿Seguro que quieres saltar a este jugador?" else "Are you sure you want to skip this player?") },
            confirmButton = {
                Button(onClick = {
                    onSkipPlayerTurn(showSkipConfirmDialog!!)
                    showSkipConfirmDialog = null
                }) { Text("Sí") }
            },
            dismissButton = {
                TextButton(onClick = { showSkipConfirmDialog = null }) { Text("No") }
            }
        )
    }

    if (studentToVoteFor != null) {
        AlertDialog(
            onDismissRequest = { studentToVoteFor = null },
            title = { Text(if (uiLanguage == AppLanguage.Spanish) "Votar en nombre de" else "Vote on behalf of") },
            text = { 
                Text(
                    if (uiLanguage == AppLanguage.Spanish) 
                        "¿Quieres votar en nombre de ${players[studentToVoteFor]}?" 
                    else 
                        "Do you want to vote on behalf of ${players[studentToVoteFor]}?"
                ) 
            },
            confirmButton = {
                Button(onClick = {
                    onActAsStudent(studentToVoteFor!!)
                    studentToVoteFor = null
                }) { Text("Sí") }
            },
            dismissButton = {
                TextButton(onClick = { studentToVoteFor = null }) { Text("No") }
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.teamVotes(uiLanguage)) },
        text = {
            Column(modifier = Modifier.widthIn(max = 300.dp)) {
                if (isGameFinished) {
                    var selectedTab by remember { mutableIntStateOf(if (turn.lowercase() == "white") 0 else 1) }
                    TabRow(selectedTabIndex = selectedTab) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text(UiText.teamWhite(uiLanguage)) }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text(UiText.teamBlack(uiLanguage)) }
                        )
                    }
                    val teamToShow = if (selectedTab == 0) "white" else "black"
                    VoteList(
                        teamToDisplay = teamToShow,
                        currentVotes = currentVotes,
                        usersWhoHaventVoted = emptyList(),
                        skippedPlayers = emptyList(),
                        players = players,
                        playerTeams = playerTeams,
                        playerEmails = playerEmails,
                        playerJoinedAt = playerJoinedAt,
                        uiLanguage = uiLanguage,
                        isRestricted = false,
                        myVotesCount = myVotesCount,
                        maxMoves = maxMoves,
                        onSkipPlayerTurn = {},
                        onActAsStudent = {},
                        studentUids = emptyList(),
                        myUid = myUid
                    )
                } else {
                    if (isMyTeamTurn) {
                        VoteList(
                            teamToDisplay = turn.lowercase(),
                            currentVotes = currentVotes,
                            usersWhoHaventVoted = usersWhoHaventVoted,
                            skippedPlayers = skippedPlayers,
                            players = players,
                            playerTeams  = playerTeams,
                            playerEmails = playerEmails,
                            playerJoinedAt = playerJoinedAt,
                            uiLanguage = uiLanguage,
                            isRestricted = !hasVotedAll,
                            myVotesCount = myVotesCount,
                            maxMoves = maxMoves,
                            onSkipPlayerTurn = { showSkipConfirmDialog = it },
                            onActAsStudent = { studentToVoteFor = it },
                            studentUids = studentUids,
                            myUid = myUid
                        )
                    } else {
                        Text(
                            text = if (uiLanguage == AppLanguage.Spanish)
                                "No puedes ver los votos del equipo rival hasta que termine la partida."
                            else
                                "You cannot see the opponent team's votes until the game is finished.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(UiText.close(uiLanguage))
            }
        }
    )
}

@Composable
private fun VoteList(
    teamToDisplay: String,
    currentVotes: Map<String, String>,
    usersWhoHaventVoted: List<String>,
    skippedPlayers: List<String>,
    players: Map<String, String>,
    playerTeams: Map<String, String>,
    playerEmails: Map<String, String> = emptyMap(),
    playerJoinedAt: Map<String, Long> = emptyMap(),
    uiLanguage: AppLanguage,
    isRestricted: Boolean,
    myVotesCount: Int,
    maxMoves: Int,
    onSkipPlayerTurn: (String) -> Unit,
    onActAsStudent: (String) -> Unit,
    studentUids: List<String> = emptyList(),
    myUid: String
) {
    val isUserLeader = playerJoinedAt.entries
        .filter { entry -> playerTeams[entry.key]?.lowercase() == teamToDisplay }
        .minByOrNull { it.value }?.key == myUid
        
    var showSkippedExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 400.dp)
    ) {
        item {
            val label = if (teamToDisplay == "white") UiText.membersWhite(uiLanguage) else UiText.membersBlack(uiLanguage)
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (teamToDisplay == "white") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }

        if (maxMoves > 1) {
            item {
                Text(
                    text = UiText.yourVotesProgress(uiLanguage, myVotesCount, maxMoves),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        if (isRestricted) {
            item {
                val message = if (maxMoves > 1) UiText.mustCastAllVotes(uiLanguage) else UiText.voteMustVoteToSee(uiLanguage)
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(8.dp)
                )
            }
        } else {
            val teamUids = players.filter { playerTeams[it.key]?.lowercase() == teamToDisplay }.keys
            val votesForTeam = currentVotes.filterKeys { key ->
                val uid = key.split("_")[0]
                uid in teamUids
            }

            if (votesForTeam.isEmpty()) {
                item {
                    Text(UiText.noVotesYet(uiLanguage), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(8.dp))
                }
            } else {
                val groupedByMove = votesForTeam.entries
                    .groupBy({ it.value }, { it.key.split("_")[0] })
                items(groupedByMove.toList()) { (move, uids) ->
                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(text = move, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                                Badge(containerColor = MaterialTheme.colorScheme.primary) { Text(uids.size.toString()) }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "${if (uiLanguage == AppLanguage.Spanish) "Sin votar" else "Not voted"} (${usersWhoHaventVoted.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                )
            }
            items(usersWhoHaventVoted) { uid ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        val name = players[uid]?.ifBlank { null } ?: playerEmails[uid] ?: "Unknown"
                        val isTeamLeader = playerJoinedAt.entries.filter { it.key in players.keys && playerTeams[it.key] == playerTeams[uid] }.minByOrNull { it.value }?.key == uid
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(name)
                            if (isTeamLeader) {
                                Text(
                                    text = " (Líder)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    if (isUserLeader && uid != "bot") {
                        Button(onClick = { onSkipPlayerTurn(uid) }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary), modifier = Modifier.padding(end = 4.dp)) {
                            Text(if (uiLanguage == AppLanguage.Spanish) "Saltar" else "Skip", fontSize = 10.sp)
                        }
                    }
                    if (uid in studentUids && uid != myUid) {
                        Button(onClick = { onActAsStudent(uid) }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)) {
                            Text(if (uiLanguage == AppLanguage.Spanish) "Actuar" else "Act as", fontSize = 10.sp)
                        }
                    }
                }
            }

            if (skippedPlayers.isNotEmpty()) {
                item {
                    CollapsibleSection(
                        title = "${if (uiLanguage == AppLanguage.Spanish) "Saltados" else "Skipped"} (${skippedPlayers.size})",
                        isExpanded = showSkippedExpanded,
                        onToggle = { showSkippedExpanded = !showSkippedExpanded }
                    ) {
                        skippedPlayers.forEach { uid ->
                            Text(players[uid] ?: "Unknown", modifier = Modifier.padding(16.dp))
                        }
                    }
                }
            }
        }
    }
}
