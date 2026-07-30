package org.sergiomc.chess.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import org.sergiomc.chess.domain.usecase.ChessLogic
import org.sergiomc.chess.domain.model.*
import org.sergiomc.chess.domain.repository.*
import javax.inject.Inject
import android.util.Log
import javax.inject.Singleton

@Singleton
class ChessRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val functions: FirebaseFunctions,
    private val auth: FirebaseAuth
) : ChessRepository {

    override fun getParticipatedGames(userId: String): Flow<List<ParticipatedGameItem>> = callbackFlow {
        val subscription = firestore.collection("users").document(userId).collection("games")
            .addSnapshotListener { querySnapshot, error ->
                if (error != null) {
                    if (error.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        trySend(emptyList())
                    } else {
                        close(error)
                    }
                    return@addSnapshotListener
                }

                val userGameDocs = querySnapshot?.documents ?: emptyList()
                val gameIds = userGameDocs.map { it.id }
                // Build a map of gameId -> user's team from the index subcollection
                val teamByGame = userGameDocs.associate { doc ->
                    doc.id to (doc.getString("team") ?: "")
                }
                if (gameIds.isEmpty()) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }

                firestore.collection("games")
                    .whereIn("__name__", gameIds.take(10))
                    .get()
                    .addOnSuccessListener { gamesSnap ->
                        val items = gamesSnap.documents.map { doc ->
                            val gameId = doc.id
                            val gameCode = doc.getString("gameCode") ?: ""
                            val gameName = doc.getString("gameName") ?: ""
                            val status = doc.getString("status")?.trim()
                            val winnerTeam = doc.getString("winnerTeam")?.trim()
                            Log.d("ChessRepository", "DEBUG Game ${doc.id}: status='$status', winnerTeam='$winnerTeam'")

                            val result = if (status.equals("finished", ignoreCase = true)) {
                                when (winnerTeam?.lowercase()) {
                                    "white" -> "1-0"
                                    "black" -> "0-1"
                                    "draw" -> "1/2-1/2"
                                    else -> "0-0"
                                }
                            } else {
                                "..."
                            }

                            val timestampMs = try {
                                doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L
                            } catch (e: Exception) {
                                0L
                            }

                            val whiteTeamId = doc.getString("whiteTeamId")
                            val blackTeamId = doc.getString("blackTeamId")
                            val noTimeLimit = doc.getBoolean("noTimeLimit") ?: false

                            ParticipatedGameItem(
                                gameId = gameId,
                                gameCode = gameCode,
                                gameName = gameName,
                                timestampMs = timestampMs,
                                result = result,
                                isActive = status.equals("active", ignoreCase = true),
                                createdBy = doc.getString("createdBy"),
                                whiteTeamId = whiteTeamId,
                                blackTeamId = blackTeamId,
                                myTeam = teamByGame[gameId]?.takeIf { it.isNotEmpty() },
                                noTimeLimit = noTimeLimit
                            )
                        }.sortedByDescending { it.timestampMs }
                        trySend(items)
                    }
                    .addOnFailureListener {
                        close(it)
                    }
            }
        awaitClose { subscription.remove() }
    }

    override fun getOpenGames(userTeamIds: List<String>): Flow<List<OpenGameItem>> = callbackFlow {
        val query = firestore.collection("games")
            .whereEqualTo("status", "pending")
            .whereEqualTo("voteRound", 0)
            .limit(20) // Increased limit to allow filtering

        val subscription = query.addSnapshotListener { snap, error ->
            if (error != null) {
                if (error.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    trySend(emptyList())
                } else {
                    close(error)
                }
                return@addSnapshotListener
            }
            val items = snap?.documents?.mapNotNull { doc ->
                val restrictedTeamId = doc.getString("restrictedTeamId")
                
                // Filter: show if public (no restrictedTeamId) or if user is in that team
                if (restrictedTeamId != null && restrictedTeamId !in userTeamIds) {
                    return@mapNotNull null
                }

                val createdAtMs = try {
                    doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L
                } catch (e: Exception) { 0L }

                // Filter: only show games created in the last 24 hours
                val oneDayAgo = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
                if (createdAtMs in 1..<oneDayAgo) {
                    return@mapNotNull null
                }

                OpenGameItem(
                    gameId = doc.id,
                    gameCode = doc.getString("gameCode") ?: "",
                    gameName = doc.getString("gameName") ?: "Unnamed",
                    botTeam = doc.getString("botTeam"),
                    createdAtMs = createdAtMs
                )
            } ?: emptyList()
            trySend(items)
        }
        awaitClose { subscription.remove() }
    }

    override suspend fun createGame(
        name: String,
        team: String,
        voteDurationSec: Int,
        botTeam: String?,
        botLevel: Int?,
        restrictedTeamId: String?,
        moveSelectionMode: MoveSelectionMode,
        maxMovesPerPlayer: Int,
        noTimeLimit: Boolean,
        blindMode: Boolean
    ): Result<CreateGameResponse> = runCatching {
        val params = mutableMapOf<String, Any>(
            "team" to team,
            "voteDurationSec" to voteDurationSec,
            "moveSelectionMode" to moveSelectionMode.name.lowercase(),
            "maxMovesPerPlayer" to maxMovesPerPlayer,
            "noTimeLimit" to noTimeLimit
        )
        params["blindMode"] = blindMode
        Log.d("ChessRepositoryImpl", "createGame(): user=${auth.currentUser?.uid ?: "NULL_USER"}, params=$params")
        if (botTeam != null) params["botTeam"] = botTeam
        if (botLevel != null) params["botLevel"] = botLevel
        if (name.isNotBlank()) params["gameName"] = name
        if (restrictedTeamId != null) params["restrictedTeamId"] = restrictedTeamId

        val result = functions.getHttpsCallable("creategame").call(params).await()
        val data = result.getData() as? Map<*, *>
        val gameId = data?.get("gameId") as? String
        val gameCode = data?.get("gameCode") as? String

        if (gameId.isNullOrBlank()) {
            throw Exception("Invalid gameId received")
        }
        CreateGameResponse(gameId, gameCode)
    }

    override suspend fun joinGame(gameCode: String, team: String): Result<JoinGameResponse> = runCatching {
        Log.d("ChessRepositoryImpl", "joinGame(): user=${auth.currentUser?.uid ?: "NULL_USER"}, gameCode=$gameCode")
        val callable = functions.getHttpsCallable("joingamebycode")
        Log.d("DEBUG_JOIN", "Llamando a joingamebycode...")
        
        val result = try {
            callable.call(mapOf(
                "gameCode" to gameCode.uppercase(),
                "team" to team.lowercase()
            )).await()
        } catch (e: Exception) {
            Log.e("ChessRepositoryImpl", "Error en joinGame (posible 400 u otro fallo): ${e.message}", e)
            if (e is com.google.firebase.functions.FirebaseFunctionsException) {
                Log.e("ChessRepositoryImpl", "Detalle de Functions - Code: ${e.code}, Details: ${e.details}")
            }
            throw e
        }

        val data = result.getData() as? Map<*, *>
        
        val gameId = data?.get("gameId") as? String
        val playerTeam = (data?.get("playerTeam") as? String)?.lowercase() ?: team

        if (gameId.isNullOrBlank()) {
            throw Exception("Invalid gameId received")
        }
        JoinGameResponse(gameId, playerTeam)
    }

    override fun getGameById(gameId: String): Flow<Result<GameSnapshot>> = callbackFlow {
        if (gameId.isBlank()) {
            trySend(Result.failure(Exception("Game ID is blank")))
            close()
            return@callbackFlow
        }

        val gameRef = firestore.collection("games").document(gameId)
        val membersRef = gameRef.collection("members")
        val votesRef = gameRef.collection("votes")

        var lastGameSnap: com.google.firebase.firestore.DocumentSnapshot? = null
        var lastMembersSnap: com.google.firebase.firestore.QuerySnapshot? = null
        var lastVotesSnap: com.google.firebase.firestore.QuerySnapshot? = null

        fun emitCombined() {
            val snapshot = lastGameSnap ?: return
            val membersSnap = lastMembersSnap ?: return
            val votesSnap = lastVotesSnap ?: return
            
            if (!snapshot.exists()) {
                trySend(Result.failure(Exception("Game not found")))
                return
            }

            try {
                val gameCode = snapshot.getString("gameCode") ?: ""
                val fen = snapshot.getString("fen") ?: ""
                val status = snapshot.getString("status") ?: "active"
                val turn = snapshot.getString("turn") ?: "white"
                val winner = snapshot.getString("winnerTeam") ?: snapshot.getString("winner")
                val pgnMoves = (snapshot.get("pgnMoves") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                
                val voteRound = (snapshot.getLong("voteRound") ?: 0L).toInt()
                val createdBy = snapshot.getString("createdBy") ?: ""

                // Votos de la ronda actual desde la subcolección 'votes'
                val boardForVotes = ChessLogic.replayBoardAtMove(pgnMoves, pgnMoves.size)
                val historyForVotes = ChessLogic.replayBoardWithHistory(pgnMoves)

                val currentVotesRaw = mutableMapOf<String, String>()
                val userVoteCount = mutableMapOf<String, Int>()

                votesSnap.documents.forEach { doc ->
                    val vRound = doc.getLong("round")?.toInt() ?: -1
                    if (vRound == voteRound) {
                        val uid = doc.getString("uid") ?: ""
                        val lan = doc.getString("move") ?: ""
                        if (uid.isNotEmpty() && lan.isNotEmpty()) {
                            val count = userVoteCount[uid] ?: 0
                            val key = if (count == 0) uid else "${uid}_$count"
                            currentVotesRaw[key] = lan
                            userVoteCount[uid] = count + 1
                        }
                    }
                }

                val currentVotes = currentVotesRaw.mapValues { (_, lan) ->
                    ChessLogic.lanToSan(boardForVotes, lan, historyForVotes)
                }

                // Resumen de votos (conteo por movimiento)
                val votesRaw = snapshot.get("votes") as? Map<*, *> ?: emptyMap<Any, Any>()
                val votes = votesRaw.entries.associate { (k, v) ->
                    k.toString() to ((v as? Number)?.toInt() ?: 0)
                }
                
                val voteDeadline = snapshot.getTimestamp("voteDeadline")
                val voteDeadlineMs = voteDeadline?.toDate()?.time
                val now = System.currentTimeMillis()
                val timeLeftSec = if (voteDeadlineMs != null) {
                    ((voteDeadlineMs - now) / 1000).toInt().coerceAtLeast(0)
                } else 0

                // Equipos y Nombres desde la subcolección members (usando el campo userName persistido)
                val playerTeams = mutableMapOf<String, String>()
                val players = mutableMapOf<String, String>()
                val playerEmails = mutableMapOf<String, String>()
                val playerJoinedAt = mutableMapOf<String, Long>()

                membersSnap.documents.forEach { doc ->
                    val uid = doc.id
                    val team = doc.getString("team") ?: ""
                    val userName = doc.getString("userName") ?: uid
                    val email = doc.getString("email") ?: ""
                    val joinedAtMs = (doc.getTimestamp("joinedAt")?.seconds ?: 0L) * 1000
                    
                    playerTeams[uid] = team
                    players[uid] = userName
                    playerEmails[uid] = email
                    playerJoinedAt[uid] = joinedAtMs
                }

                // En partidas con bot: añadir entrada sintética para Stockfish y reasignar su voto
                val botTeamValue = snapshot.getString("botTeam")
                var finalCurrentVotes = currentVotes
                if (botTeamValue != null) {
                    // Siempre añadir la entrada sintética del bot
                    players["bot"] = "Stockfish"
                    playerTeams["bot"] = botTeamValue
                    
                    // Si el creador controla al bot, reasignar sus votos al bot
                    if (turn == botTeamValue) {
                        val botVotes = currentVotes.filterKeys { it == createdBy || it.startsWith("${createdBy}_") }
                        if (botVotes.isNotEmpty()) {
                            val withoutCreator = currentVotes.filterKeys { it != createdBy && !it.startsWith("${createdBy}_") }
                            val remapped = botVotes.mapKeys { (k, _) ->
                                if (k == createdBy) "bot" else "bot_" + k.substringAfterLast("_")
                            }
                            finalCurrentVotes = withoutCreator + remapped
                        }
                    }
                }

                val myUid = auth.currentUser?.uid
                val myVote = if (myUid != null) currentVotes[myUid] else null

                // Historial de votos
                val roundVotesRaw = snapshot.get("roundVotesHistory") as? List<*> ?: emptyList<Any>()
                val roundVotesHistory = roundVotesRaw.mapNotNull { item ->
                    val map = item as? Map<*, *> ?: return@mapNotNull null
                    val team = map["team"] as? String ?: ""
                    val isBotTeamRound = botTeamValue != null && team == botTeamValue
                    
                    RoundVoteHistoryItem(
                        round = (map["round"] as? Number)?.toInt() ?: 0,
                        team = team,
                        selectedMove = map["selectedMove"] as? String ?: "",
                        votesByUid = (map["votesByUid"] as? Map<*, *>)?.entries?.associate { (k, v) ->
                            val key = k.toString()
                            val actualUid = key.split("_")[0]
                            // Si era el turno del bot en esa ronda histórica, el voto del creador cuenta como del bot
                            val finalUid = if (isBotTeamRound && actualUid == createdBy) "bot" else actualUid
                            val suffix = if (key.contains("_")) "_" + key.substringAfterLast("_") else ""
                            val finalKey = if (suffix.isNotEmpty()) "${finalUid}$suffix" else finalUid
                            finalKey to v.toString()
                        } ?: emptyMap()
                    )
                }

                val moveSelectionMode = when (snapshot.getString("moveSelectionMode")) {
                    "opponent_select" -> MoveSelectionMode.OPPONENT_SELECT
                    else -> MoveSelectionMode.RANDOM
                }

                val candidatesRaw = snapshot.get("selectionCandidates") as? List<*>
                val candidatesLan = candidatesRaw?.mapNotNull { it as? String } ?: emptyList()
                val selectionCandidates = candidatesLan.map { lan ->
                    ChessLogic.lanToSan(boardForVotes, lan, historyForVotes)
                }

                val resignVotesWhite = (snapshot.get("resignVotesWhite") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                val resignVotesBlack = (snapshot.get("resignVotesBlack") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                val noTimeLimit = snapshot.getBoolean("noTimeLimit") ?: false

                trySend(Result.success(GameSnapshot(
                    gameId = gameId,
                    gameCode = gameCode,
                    fen = fen,
                    status = status,
                    turn = turn,
                    winner = winner,
                    pgnMoves = pgnMoves,
                    votes = votes,
                    myVote = myVote,
                    timeLeftSec = timeLeftSec,
                    players = players,
                    playerEmails = playerEmails,
                    playerTeams = playerTeams,
                    playerJoinedAt = playerJoinedAt,
                    currentRoundVotes = finalCurrentVotes,
                    roundVotesHistory = roundVotesHistory,
                    voteRound = voteRound,
                    createdBy = createdBy,
                    voteDeadlineMs = voteDeadlineMs,
                    whiteTeamId = snapshot.getString("whiteTeamId"),
                    blackTeamId = snapshot.getString("blackTeamId"),
                    whitePlayerId = snapshot.getString("whitePlayerId"),
                    blackPlayerId = snapshot.getString("blackPlayerId"),
                    botTeam = botTeamValue,
                    botLevel = snapshot.getLong("botLevel")?.toInt(),
                    moveSelectionMode = moveSelectionMode,
                    selectionCandidates = selectionCandidates,
                    maxMovesPerPlayer = (snapshot.getLong("maxMovesPerPlayer") ?: 1L).toInt(),
                    resignVotesWhite = resignVotesWhite,
                    resignVotesBlack = resignVotesBlack,
                    noTimeLimit = noTimeLimit,
                    blindMode = (snapshot.getBoolean("blindMode") ?: false)
                )))
            } catch (e: Exception) {
                trySend(Result.failure(e))
            }
        }

        val gameSub = gameRef.addSnapshotListener { snap, err ->
            if (err != null) {
                if (err.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    // Swallow PERMISSION_DENIED on disconnect
                    return@addSnapshotListener
                }
                trySend(Result.failure(err))
                return@addSnapshotListener
            }
            lastGameSnap = snap
            emitCombined()
        }

        val membersSub = membersRef.addSnapshotListener { snap, err ->
            if (err != null) {
                if (err.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    return@addSnapshotListener
                }
                return@addSnapshotListener
            }
            lastMembersSnap = snap
            emitCombined()
        }

        val votesSub = votesRef.addSnapshotListener { snap, err ->
            if (err != null) {
                if (err.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    return@addSnapshotListener
                }
                return@addSnapshotListener
            }
            lastVotesSnap = snap
            emitCombined()
        }

        awaitClose {
            gameSub.remove()
            membersSub.remove()
            votesSub.remove()
        }
    }

    override suspend fun submitVote(gameId: String, move: String, voterUid: String?): Result<SubmitVoteResponse> = runCatching {
        Log.d("ChessRepositoryImpl", "submitVote(): user=${auth.currentUser?.uid ?: "NULL_USER"}, gameId=$gameId")
        val params = mutableMapOf("gameId" to gameId, "move" to move)
        if (voterUid != null) {
            params["voterUid"] = voterUid
        }
        val result = functions.getHttpsCallable("submitvote")
            .call(params)
            .await()
        val data = result.getData() as? Map<*, *>
        SubmitVoteResponse(
            ok = (data?.get("ok") as? Boolean) ?: false,
            voteIndex = (data?.get("voteIndex") as? Number)?.toInt(),
            maxVotes = (data?.get("maxVotes") as? Number)?.toInt()
        )
    }

    override suspend fun closeVoteRound(gameId: String, force: Boolean): Result<Unit> = runCatching {
        Log.d("ChessRepositoryImpl", "closeVoteRound(): user=${auth.currentUser?.uid ?: "NULL_USER"}, gameId=$gameId")
        functions.getHttpsCallable("closevoteround")
            .call(mapOf("gameId" to gameId, "force" to force))
            .await()
    }

    override suspend fun voteResign(gameId: String): Result<VoteResignResponse> = runCatching {
        Log.d("ChessRepositoryImpl", "voteResign(): user=${auth.currentUser?.uid ?: "NULL_USER"}, gameId=$gameId")
        val result = functions.getHttpsCallable("voteresign")
            .call(mapOf("gameId" to gameId))
            .await()
        val data = result.getData() as? Map<*, *>
        VoteResignResponse(
            ok = (data?.get("ok") as? Boolean) ?: false,
            gameFinished = (data?.get("gameFinished") as? Boolean) ?: false,
            winnerTeam = data?.get("winnerTeam") as? String,
            myVote = (data?.get("myVote") as? Boolean) ?: false,
            resignCount = (data?.get("resignCount") as? Number)?.toInt() ?: 0,
            teamSize = (data?.get("teamSize") as? Number)?.toInt() ?: 0
        )
    }

    override suspend fun jumpPlayer(gameId: String, userId: String): Result<Unit> = runCatching {
        Log.d("ChessRepository", "Intentando llamar a jumpPlayer con gameId: $gameId, userId: $userId")
        functions.getHttpsCallable("jumpplayer")
            .call(mapOf("gameId" to gameId, "userId" to userId))
            .await()
        Log.d("ChessRepository", "Llamada a jumpPlayer finalizada correctamente")
        Unit
    }.onFailure { e ->
        Log.e("ChessRepository", "ERROR en Firebase: ${e.message}", e)
    }


    override suspend fun deleteGame(gameId: String): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: throw Exception("Not authenticated")
        
        // Remove from user's local index
        firestore.collection("users")
            .document(uid)
            .collection("games")
            .document(gameId)
            .delete()
            .await()
        
        // Call the deleteOrExitGame cloud function instead of direct delete
        functions.getHttpsCallable("deleteorexitgame")
            .call(mapOf("gameId" to gameId))
            .await()

        Unit
    }

    override suspend fun getGameMembers(gameId: String): Result<List<GameMemberItem>> = runCatching {
        val snap = firestore.collection("games").document(gameId).collection("members").get().await()
        snap.documents.map { doc ->
            GameMemberItem(
                uid = doc.id,
                name = "${doc.getString("name") ?: ""} ${doc.getString("lastName") ?: ""}".trim(),
                team = doc.getString("team") ?: "spectator"
            )
        }
    }

    override fun getGameMoveDescriptions(fen: String): Flow<String?> = callbackFlow {
        val safeFen = fen.replace("/", ":")
        val subscription = firestore.collection("descriptions").document(safeFen)
            .addSnapshotListener { snap, _ ->
                if (snap != null && snap.exists()) {
                    trySend(snap.getString("description"))
                } else {
                    trySend(null)
                }
            }
        awaitClose { subscription.remove() }
    }

    override suspend fun saveGameMoveDescription(fen: String, description: String): Result<Unit> = runCatching {
        val safeFen = fen.replace("/", ":")
        firestore.collection("descriptions").document(safeFen)
            .set(mapOf("description" to description))
            .await()
    }
}
