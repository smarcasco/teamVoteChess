package org.sergiomc.chess.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import org.sergiomc.chess.domain.model.OpenGameItem
import org.sergiomc.chess.domain.model.ParticipatedGameItem
import org.sergiomc.chess.domain.repository.ChessRepository
import org.sergiomc.chess.domain.repository.CreateGameResponse
import org.sergiomc.chess.domain.repository.JoinGameResponse
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChessRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val functions: FirebaseFunctions
) : ChessRepository {

    override fun getParticipatedGames(userId: String): Flow<List<ParticipatedGameItem>> = callbackFlow {
        val subscription = firestore.collection("gamePlayers")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { querySnapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val gameIds = querySnapshot?.documents?.mapNotNull { it.getString("gameId") } ?: emptyList()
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

                            ParticipatedGameItem(
                                gameId = gameId,
                                gameCode = gameCode,
                                gameName = gameName,
                                timestampMs = timestampMs,
                                result = result,
                                isActive = status == "active",
                                createdBy = createdBy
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
            .whereEqualTo("isPublic", true)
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

    override fun getGameById(gameId: String): Flow<Result<org.sergiomc.chess.domain.repository.GameSnapshot>> = callbackFlow {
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

                val gameCode = snapshot.getString("gameCode") ?: ""
                val fen = snapshot.getString("fen") ?: ""
                val status = snapshot.getString("status") ?: "active"
                val turn = snapshot.getString("turn") ?: "white"
                val winner = snapshot.getString("winner")
                val pgnMoves = snapshot.get("pgnMoves") as? List<String> ?: emptyList()
                val votes = snapshot.get("votes") as? Map<String, Int> ?: emptyMap()
                val timeLeftSec = (snapshot.getLong("timeLeftSec") ?: 0L).toInt()

                // Fetch roundVotesHistory if needed, or map it if it's already in the snapshot
                // For now, let's try to map it from the snapshot if it exists
                val roundVotesRaw = snapshot.get("roundVotesHistory") as? List<Map<String, Any>> ?: emptyList()
                val roundVotesHistory = roundVotesRaw.map {
                    org.sergiomc.chess.domain.model.RoundVoteHistoryItem(
                        round = (it["round"] as? Long ?: 0L).toInt(),
                        team = it["team"] as? String ?: "",
                        selectedMove = it["selectedMove"] as? String ?: "",
                        votesByUid = it["votesByUid"] as? Map<String, String> ?: emptyMap()
                    )
                }

                // Simplified for now, in a real app we'd fetch player names too
                trySend(Result.success(org.sergiomc.chess.domain.repository.GameSnapshot(
                    gameId = gameId,
                    gameCode = gameCode,
                    fen = fen,
                    status = status,
                    turn = turn,
                    winner = winner,
                    pgnMoves = pgnMoves,
                    votes = votes,
                    myVote = null, // Needs separate collection or subcollection check
                    timeLeftSec = timeLeftSec,
                    players = emptyMap(),
                    roundVotesHistory = roundVotesHistory
                )))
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
}
