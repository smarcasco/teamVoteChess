package org.sergiomc.chess.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import org.sergiomc.chess.domain.model.EloEntry
import org.sergiomc.chess.domain.model.EloGroup
import org.sergiomc.chess.domain.repository.EloRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EloRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : EloRepository {

    // Paths: elo/player/players/{id}  and  elo/group/groups/{id}
    private val playersRef = firestore.collection("elo").document("player").collection("players")
    private val groupsRef  = firestore.collection("elo").document("group").collection("groups")

    override fun getPlayersFlow(): Flow<List<EloEntry>> = callbackFlow {
        val listener = playersRef.addSnapshotListener { snapshot, error ->
            if (error != null) { close(error); return@addSnapshotListener }
            val list = snapshot?.documents?.mapNotNull { doc ->
                EloEntry(
                    id      = doc.id,
                    name    = doc.getString("name")  ?: return@mapNotNull null,
                    elo     = (doc.getLong("elo") ?: 0L).toInt(),
                    groupId = doc.getString("group") ?: ""
                )
            } ?: emptyList()
            trySend(list)
        }
        awaitClose { listener.remove() }
    }

    override fun getGroupsFlow(): Flow<List<EloGroup>> = callbackFlow {
        val listener = groupsRef.addSnapshotListener { snapshot, error ->
            if (error != null) { close(error); return@addSnapshotListener }
            val list = snapshot?.documents?.mapNotNull { doc ->
                EloGroup(
                    id        = doc.id,
                    groupName = doc.getString("groupName") ?: return@mapNotNull null
                )
            } ?: emptyList()
            trySend(list)
        }
        awaitClose { listener.remove() }
    }

    override suspend fun addPlayer(name: String, elo: Int, groupId: String): Result<Unit> = runCatching {
        playersRef.add(mapOf("name" to name, "elo" to elo, "group" to groupId)).await()
        Unit
    }

    override suspend fun updatePlayer(entry: EloEntry): Result<Unit> = runCatching {
        playersRef.document(entry.id)
            .set(mapOf("name" to entry.name, "elo" to entry.elo, "group" to entry.groupId))
            .await()
        Unit
    }

    override suspend fun deletePlayer(id: String): Result<Unit> = runCatching {
        playersRef.document(id).delete().await()
        Unit
    }

    override suspend fun addGroup(groupName: String): Result<EloGroup> = runCatching {
        val ref = groupsRef.add(mapOf("groupName" to groupName)).await()
        EloGroup(id = ref.id, groupName = groupName)
    }

    override suspend fun deleteGroup(id: String): Result<Unit> = runCatching {
        groupsRef.document(id).delete().await()
        Unit
    }
}
