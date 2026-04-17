package org.sergiomc.chess.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import org.sergiomc.chess.domain.model.*
import org.sergiomc.chess.domain.repository.*
import javax.inject.Inject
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
                    close(error)
                    return@addSnapshotListener
                }

                val gameIds = querySnapshot?.documents?.map { it.id } ?: emptyList()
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
                            val status = doc.getString("status") ?: "active"
                            val winner = doc.getString("winner") ?: ""
                            val createdBy = doc.getString("createdBy")

                            val result = if (status == "completed") {
                                when (winner) {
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

                            ParticipatedGameItem(
                                gameId = gameId,
                                gameCode = gameCode,
                                gameName = gameName,
                                timestampMs = timestampMs,
                                result = result,
                                isActive = status == "active",
                                createdBy = createdBy,
                                whiteTeamId = whiteTeamId,
                                blackTeamId = blackTeamId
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

    override fun getOpenGames(): Flow<List<OpenGameItem>> = callbackFlow {
        val subscription = firestore.collection("games")
            .whereEqualTo("status", "active")
            .whereEqualTo("voteRound", 0)
            .limit(10)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val items = snap?.documents?.map { doc ->
                    OpenGameItem(
                        gameId = doc.id,
                        gameCode = doc.getString("gameCode") ?: "",
                        gameName = doc.getString("gameName") ?: "Unnamed",
                        botTeam = doc.getString("botTeam")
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
        botTeam: String?
    ): Result<CreateGameResponse> = runCatching {
        val params = mutableMapOf<String, Any>(
            "team" to team,
            "voteDurationSec" to voteDurationSec
        )
        if (botTeam != null) params["botTeam"] = botTeam
        if (name.isNotBlank()) params["gameName"] = name

        val result = functions.getHttpsCallable("createGame").call(params).await()
        val data = result.getData() as? Map<*, *>
        val gameId = data?.get("gameId") as? String
        val gameCode = data?.get("gameCode") as? String

        if (gameId.isNullOrBlank()) {
            throw Exception("Invalid gameId received")
        }
        CreateGameResponse(gameId, gameCode)
    }

    override suspend fun joinGame(gameCode: String, team: String): Result<JoinGameResponse> = runCatching {
        val result = functions.getHttpsCallable("joinGameByCode")
            .call(mapOf("gameCode" to gameCode, "team" to team))
            .await()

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
        val subscription = firestore.collection("games").document(gameId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                if (snapshot == null || !snapshot.exists()) {
                    trySend(Result.failure(Exception("Game not found")))
                    return@addSnapshotListener
                }

                try {
                    val gameCode = snapshot.getString("gameCode") ?: ""
                    val fen = snapshot.getString("fen") ?: ""
                    val status = snapshot.getString("status") ?: "active"
                    val turn = snapshot.getString("turn") ?: "white"
                    val winner = snapshot.getString("winner")
                    val pgnMoves = (snapshot.get("pgnMoves") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                    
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

                    val voteRound = (snapshot.getLong("voteRound") ?: 0L).toInt()
                    val createdBy = snapshot.getString("createdBy") ?: ""
                    val whiteTeamId = snapshot.getString("whiteTeamId")
                    val blackTeamId = snapshot.getString("blackTeamId")
                    val whitePlayerId = snapshot.getString("whitePlayerId")
                    val blackPlayerId = snapshot.getString("blackPlayerId")

                    val playersMap = snapshot.get("players") as? Map<*, *> ?: emptyMap<Any, Any>()
                    val players = playersMap.entries.associate { (k, v) ->
                        k.toString() to v.toString()
                    }

                    val currentVotesMap = snapshot.get("currentRoundVotes") as? Map<*, *> ?: emptyMap<Any, Any>()
                    val currentVotes = currentVotesMap.entries.associate { (k, v) ->
                        k.toString() to v.toString()
                    }

                    val roundVotesRaw = snapshot.get("roundVotesHistory") as? List<*> ?: emptyList<Any>()
                    val roundVotesHistory = roundVotesRaw.mapNotNull { item ->
                        val map = item as? Map<*, *> ?: return@mapNotNull null
                        RoundVoteHistoryItem(
                            round = (map["round"] as? Number)?.toInt() ?: 0,
                            team = map["team"] as? String ?: "",
                            selectedMove = map["selectedMove"] as? String ?: "",
                            votesByUid = (map["votesByUid"] as? Map<*, *>)?.entries?.associate { (k, v) ->
                                k.toString() to v.toString()
                            } ?: emptyMap()
                        )
                    }

                    val playerTeamsMap = snapshot.get("playerTeams") as? Map<*, *> ?: emptyMap<Any, Any>()
                    val playerTeams = playerTeamsMap.entries.associate { (k, v) ->
                        k.toString() to v.toString()
                    }

                    val myUid = auth.currentUser?.uid
                    val myVote = if (myUid != null) currentVotes[myUid] else null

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
                        playerTeams = playerTeams,
                        currentRoundVotes = currentVotes,
                        roundVotesHistory = roundVotesHistory,
                        voteRound = voteRound,
                        createdBy = createdBy,
                        voteDeadlineMs = voteDeadlineMs,
                        whiteTeamId = whiteTeamId,
                        blackTeamId = blackTeamId,
                        whitePlayerId = whitePlayerId,
                        blackPlayerId = blackPlayerId
                    )))
                } catch (e: Exception) {
                    trySend(Result.failure(e))
                }
            }
        awaitClose { subscription.remove() }
    }

    override suspend fun submitVote(gameId: String, move: String): Result<Unit> = runCatching {
        functions.getHttpsCallable("submitVote")
            .call(mapOf("gameId" to gameId, "move" to move))
            .await()
    }

    override suspend fun closeVoteRound(gameId: String, force: Boolean): Result<Unit> = runCatching {
        functions.getHttpsCallable("closeVoteRound")
            .call(mapOf("gameId" to gameId, "force" to force))
            .await()
    }

    override suspend fun leaveGame(gameId: String): Result<Unit> = runCatching {
        functions.getHttpsCallable("leaveGame")
            .call(mapOf("gameId" to gameId))
            .await()
        Unit
    }
}
