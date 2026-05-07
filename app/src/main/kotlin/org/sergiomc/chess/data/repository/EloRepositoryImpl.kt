package org.sergiomc.chess.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.tasks.await
import org.sergiomc.chess.domain.model.EloEntry
import org.sergiomc.chess.domain.model.EloGroup
import org.sergiomc.chess.domain.repository.EloRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EloRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) : EloRepository {

    // paths: users/{uid}/players/{id}  and  users/{uid}/groups/{id}
    private fun playersRef() = auth.currentUser?.uid?.let {
        firestore.collection("users").document(it).collection("players")
    }

    private fun groupsRef() = auth.currentUser?.uid?.let {
        firestore.collection("users").document(it).collection("groups")
    }

    override fun getPlayersFlow(): Flow<List<EloEntry>> {
        val ref = playersRef() ?: return emptyFlow()
        return callbackFlow {
            val listener = ref.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    if (error.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        trySend(emptyList())
                    } else {
                        close(error)
                    }
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    EloEntry(
                        id      = doc.id,
                        name    = doc.getString("name")  ?: return@mapNotNull null,
                        elo     = (doc.getLong("elo") ?: 0L).toInt(),
                        groupId = doc.getString("group") ?: "",
                        comment = doc.getString("comment") ?: ""
                    )
                } ?: emptyList()
                trySend(list)
            }
            awaitClose { listener.remove() }
        }
    }

    override fun getGroupsFlow(): Flow<List<EloGroup>> {
        val ref = groupsRef() ?: return emptyFlow()
        return callbackFlow {
            val listener = ref.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    if (error.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        trySend(emptyList())
                    } else {
                        close(error)
                    }
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    EloGroup(
                        id        = doc.id,
                        groupName = doc.getString("groupName") ?: return@mapNotNull null,
                        parentId  = doc.getString("parentId") ?: ""
                    )
                } ?: emptyList()
                trySend(list)
            }
            awaitClose { listener.remove() }
        }
    }

    override suspend fun addPlayer(name: String, elo: Int, groupId: String, comment: String): Result<Unit> = runCatching {
        playersRef()!!.add(mapOf("name" to name, "elo" to elo, "group" to groupId, "comment" to comment)).await()
        Unit
    }

    override suspend fun updatePlayer(entry: EloEntry): Result<Unit> = runCatching {
        playersRef()!!.document(entry.id)
            .set(mapOf(
                "name" to entry.name,
                "elo" to entry.elo,
                "group" to entry.groupId,
                "comment" to entry.comment
            ))
            .await()
        Unit
    }

    override suspend fun deletePlayer(id: String): Result<Unit> = runCatching {
        playersRef()!!.document(id).delete().await()
        Unit
    }

    override suspend fun addGroup(groupName: String, parentId: String): Result<EloGroup> = runCatching {
        val ref = groupsRef()!!.add(mapOf("groupName" to groupName, "parentId" to parentId)).await()
        EloGroup(id = ref.id, groupName = groupName, parentId = parentId)
    }

    override suspend fun updateGroup(group: EloGroup): Result<Unit> = runCatching {
        groupsRef()!!.document(group.id)
            .set(mapOf("groupName" to group.groupName, "parentId" to group.parentId))
            .await()
        Unit
    }

    override suspend fun deleteGroup(id: String): Result<Unit> = runCatching {
        groupsRef()!!.document(id).delete().await()
        Unit
    }
}
