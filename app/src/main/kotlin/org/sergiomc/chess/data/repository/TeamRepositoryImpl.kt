package org.sergiomc.chess.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.sergiomc.chess.domain.model.Team
import org.sergiomc.chess.domain.model.TeamChatMessage
import org.sergiomc.chess.domain.model.TeamInvitationSent
import org.sergiomc.chess.domain.model.TeamMember
import org.sergiomc.chess.domain.model.TeamRequest
import org.sergiomc.chess.domain.repository.TeamRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TeamRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : TeamRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun getMyTeams(userId: String): Flow<List<Team>> = callbackFlow {
        val registration = firestore.collectionGroup("members")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    // Log the error for debugging. If it mentions a missing index, follow the link in the message.
                    android.util.Log.e("TeamRepository", "Error fetching my teams: [${error.code}] ${error.message}", error)
                    if (error.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        trySend(emptyList())
                    }
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                
                val teamIds = snapshot.documents.map { it.reference.parent.parent?.id }.filterNotNull().distinct()
                if (teamIds.isEmpty()) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }

                // Fetch full team data for these IDs in chunks of 10 to avoid whereIn limit
                repositoryScope.launch {
                    try {
                        val allTeams = mutableListOf<Team>()
                        val chunks = teamIds.chunked(10)
                        
                        for (chunk in chunks) {
                            val teamSnaps = firestore.collection("teams")
                                .whereIn("__name__", chunk)
                                .get()
                                .await()
                            
                            val chunkTeams = teamSnaps.documents.map { doc ->
                                Team(
                                    id = doc.id,
                                    name = doc.getString("name") ?: "",
                                    isPublic = doc.getBoolean("public") ?: true,
                                    creatorId = doc.getString("creatorId") ?: ""
                                )
                            }
                            allTeams.addAll(chunkTeams)
                        }
                        trySend(allTeams)
                    } catch (e: Exception) {
                        android.util.Log.e("TeamRepository", "Error in background fetch: ${e.message}", e)
                    }
                }
            }
        awaitClose { registration.remove() }
    }

    override fun getPublicTeams(): Flow<List<Team>> = callbackFlow {
        val registration = firestore.collection("teams")
            .whereEqualTo("public", true)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    if (error.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        trySend(emptyList())
                    }
                    return@addSnapshotListener
                }
                val teams = snapshot?.documents?.map { doc ->
                    Team(
                        id = doc.id,
                        name = doc.getString("name") ?: "",
                        isPublic = doc.getBoolean("public") ?: true,
                        creatorId = doc.getString("creatorId") ?: ""
                    )
                } ?: emptyList()
                trySend(teams)
            }
        awaitClose { registration.remove() }
    }

    override suspend fun createTeam(name: String, isPublic: Boolean, creatorId: String, creatorName: String, creatorLastName: String, creatorEmail: String): Result<String> = runCatching {
        if (name.isBlank()) {
            throw IllegalArgumentException("Team name cannot be empty")
        }

        val existing = firestore.collection("teams")
            .whereEqualTo("name", name)
            .limit(1)
            .get()
            .await()

        if (!existing.isEmpty) {
            throw Exception("A team with this name already exists")
        }

        val teamData = mapOf(
            "name" to name,
            "public" to isPublic,
            "creatorId" to creatorId,
            "createdAt" to FieldValue.serverTimestamp()
        )
        val teamRef = firestore.collection("teams").add(teamData).await()
        
        // Add creator as the first member
        val memberData = mapOf(
            "userId" to creatorId,
            "name" to creatorName,
            "lastName" to creatorLastName,
            "email" to creatorEmail,
            "joinedAt" to FieldValue.serverTimestamp()
        )
        teamRef.collection("members").document(creatorId).set(memberData).await()
        
        teamRef.id
    }

    override suspend fun joinTeam(teamId: String, userId: String, name: String, lastName: String, email: String): Result<Unit> = runCatching {
        val memberData = mapOf(
            "userId" to userId,
            "name" to name,
            "lastName" to lastName,
            "email" to email,
            "joinedAt" to FieldValue.serverTimestamp()
        )
        firestore.collection("teams").document(teamId)
            .collection("members").document(userId).set(memberData).await()
    }

    override suspend fun leaveTeam(teamId: String, userId: String): Result<Unit> = runCatching {
        firestore.collection("teams").document(teamId)
            .collection("members").document(userId).delete().await()
    }

    override suspend fun deleteTeam(teamId: String): Result<Unit> = runCatching {
        // First delete members
        val members = firestore.collection("teams").document(teamId).collection("members").get().await()
        for (member in members.documents) {
            member.reference.delete().await()
        }
        // Then delete requests
        val requests = firestore.collection("teams").document(teamId).collection("requests").get().await()
        for (request in requests.documents) {
            request.reference.delete().await()
        }
        // Then delete messages
        val messages = firestore.collection("teams").document(teamId).collection("messages").get().await()
        for (message in messages.documents) {
            message.reference.delete().await()
        }
        // Finally delete the team
        firestore.collection("teams").document(teamId).delete().await()
    }

    override fun getTeamMembers(teamId: String): Flow<List<TeamMember>> = callbackFlow {
        val registration = firestore.collection("teams").document(teamId)
            .collection("members")
            .orderBy("joinedAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    if (error.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        trySend(emptyList())
                    }
                    return@addSnapshotListener
                }
                val members = snapshot?.documents?.map { doc ->
                    TeamMember(
                        userId = doc.getString("userId") ?: "",
                        name = doc.getString("name") ?: "",
                        lastName = doc.getString("lastName") ?: "",
                        email = doc.getString("email") ?: "",
                        joinedAtMs = (doc.getTimestamp("joinedAt")?.seconds ?: 0L) * 1000
                    )
                } ?: emptyList()
                trySend(members)
            }
        awaitClose { registration.remove() }
    }

    override fun getTeamRequests(teamId: String): Flow<List<TeamRequest>> = callbackFlow {
        val registration = firestore.collection("teams").document(teamId)
            .collection("requests")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    if (error.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        trySend(emptyList())
                    }
                    return@addSnapshotListener
                }
                val requests = snapshot?.documents?.map { doc ->
                    TeamRequest(
                        userId = doc.getString("userId") ?: doc.id,
                        name = doc.getString("name") ?: "",
                        lastName = doc.getString("lastName") ?: "",
                        email = doc.getString("email") ?: "",
                        timestampMs = (doc.getTimestamp("invitedAt")?.seconds ?: doc.getTimestamp("timestamp")?.seconds ?: 0L) * 1000
                    )
                } ?: emptyList()
                trySend(requests)
            }
        awaitClose { registration.remove() }
    }

    override suspend fun approveRequest(teamId: String, request: TeamRequest): Result<Unit> = runCatching {
        firestore.runTransaction { transaction ->
            val teamRef = firestore.collection("teams").document(teamId)
            val memberRef = teamRef.collection("members").document(request.userId)
            val requestRef = teamRef.collection("requests").document(request.userId)

            val memberData = mapOf(
                "userId" to request.userId,
                "name" to request.name,
                "lastName" to request.lastName,
                "email" to request.email,
                "joinedAt" to FieldValue.serverTimestamp()
            )

            transaction.set(memberRef, memberData)
            transaction.delete(requestRef)
        }.await()
    }

    override suspend fun rejectRequest(teamId: String, userId: String): Result<Unit> = runCatching {
        firestore.collection("teams").document(teamId)
            .collection("requests").document(userId).delete().await()
    }

    override suspend fun addMemberToPrivateTeam(teamId: String, userId: String, name: String, lastName: String, email: String): Result<Unit> = joinTeam(teamId, userId, name, lastName, email)

    override suspend fun inviteUserToTeam(teamId: String, userId: String, name: String, lastName: String, email: String, creatorId: String): Result<Unit> = runCatching {
        val requestData = mapOf(
            "userId" to userId,
            "name" to name,
            "lastName" to lastName,
            "email" to email,
            "invitedBy" to creatorId,
            "invitedAt" to FieldValue.serverTimestamp()
        )
        firestore.collection("teams").document(teamId)
            .collection("requests").document(userId).set(requestData).await()
    }

    override fun getSentInvitations(creatorId: String): Flow<List<TeamInvitationSent>> = callbackFlow {
        val registration = firestore.collectionGroup("requests")
            .whereEqualTo("invitedBy", creatorId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot == null || snapshot.isEmpty) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                repositoryScope.launch {
                    try {
                        val result = mutableListOf<TeamInvitationSent>()
                        for (doc in snapshot.documents) {
                            val teamId = doc.reference.parent.parent?.id ?: continue
                            val teamDoc = firestore.collection("teams").document(teamId).get().await()
                            result.add(TeamInvitationSent(
                                teamId = teamId,
                                teamName = teamDoc.getString("name") ?: "",
                                userId = doc.getString("userId") ?: doc.id,
                                name = doc.getString("name") ?: "",
                                lastName = doc.getString("lastName") ?: "",
                                email = doc.getString("email") ?: ""
                            ))
                        }
                        trySend(result)
                    } catch (e: Exception) {
                        trySend(emptyList())
                    }
                }
            }
        awaitClose { registration.remove() }
    }

    override suspend fun cancelInvitation(teamId: String, userId: String): Result<Unit> =
        rejectRequest(teamId, userId)

    override fun getTeamInvitations(userId: String): Flow<List<Team>> = callbackFlow {
        // Find all teams where this user has a pending request
        val registration = firestore.collectionGroup("requests")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot == null || snapshot.isEmpty) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }

                val teamIds = snapshot.documents.mapNotNull { it.reference.parent.parent?.id }.distinct()
                
                repositoryScope.launch {
                    try {
                        val invitedTeams = mutableListOf<Team>()
                        for (id in teamIds) {
                            val doc = firestore.collection("teams").document(id).get().await()
                            if (doc.exists()) {
                                invitedTeams.add(Team(
                                    id = doc.id,
                                    name = doc.getString("name") ?: "",
                                    isPublic = doc.getBoolean("public") ?: true,
                                    creatorId = doc.getString("creatorId") ?: ""
                                ))
                            }
                        }
                        trySend(invitedTeams)
                    } catch (e: Exception) {
                        trySend(emptyList())
                    }
                }
            }
        awaitClose { registration.remove() }
    }

    override suspend fun acceptInvitation(teamId: String, userId: String, name: String, lastName: String, email: String): Result<Unit> = runCatching {
        // First join the team
        joinTeam(teamId, userId, name, lastName, email).getOrThrow()
        // Then remove the request
        firestore.collection("teams").document(teamId)
            .collection("requests").document(userId).delete().await()
    }

    override suspend fun rejectInvitation(teamId: String, userId: String): Result<Unit> = runCatching {
        firestore.collection("teams").document(teamId)
            .collection("requests").document(userId).delete().await()
    }

    override suspend fun getTeamById(teamId: String): Result<Team> = runCatching {
        val doc = firestore.collection("teams").document(teamId).get().await()
        Team(
            id = doc.id,
            name = doc.getString("name") ?: "",
            isPublic = doc.getBoolean("public") ?: true,
            creatorId = doc.getString("creatorId") ?: ""
        )
    }

    override fun getTeamMessages(teamId: String): Flow<List<TeamChatMessage>> = callbackFlow {
        val registration = firestore.collection("teams").document(teamId)
            .collection("messages")
            .orderBy("sentAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    if (error.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        trySend(emptyList())
                    }
                    return@addSnapshotListener
                }
                val messages = snapshot?.documents?.map { doc ->
                    TeamChatMessage(
                        id = doc.id,
                        userId = doc.getString("userId") ?: "",
                        userName = doc.getString("userName") ?: "",
                        message = doc.getString("message") ?: "",
                        sentAtMs = (doc.getTimestamp("sentAt")?.seconds ?: 0) * 1000
                    )
                } ?: emptyList()
                trySend(messages)
            }
        awaitClose { registration.remove() }
    }

    override suspend fun sendTeamMessage(teamId: String, userId: String, userName: String, message: String): Result<Unit> = runCatching {
        val messageData = mapOf(
            "userId" to userId,
            "userName" to userName,
            "message" to message,
            "sentAt" to FieldValue.serverTimestamp()
        )
        firestore.collection("teams").document(teamId)
            .collection("messages")
            .add(messageData)
            .await()
        Unit
    }
}
