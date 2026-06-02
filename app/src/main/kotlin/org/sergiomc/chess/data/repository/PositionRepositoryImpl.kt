package org.sergiomc.chess.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import org.sergiomc.chess.domain.model.ChessPosition
import org.sergiomc.chess.domain.repository.PositionRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PositionRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : PositionRepository {

    override fun getPositions(): Flow<List<ChessPosition>> = callbackFlow {
        val subscription = firestore.collection("positions")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("PositionRepository", "Error fetching positions: ${error.code} - ${error.message}", error)
                    if (error.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        // Permission denied: send empty list but keep the listener alive so it
                        // re-fires when auth state changes or rules are updated.
                        trySend(emptyList())
                    } else {
                        trySend(emptyList())
                        close(error)
                    }
                    return@addSnapshotListener
                }
                val positions = snapshot?.documents?.mapNotNull { doc ->
                    val fen = doc.getString("fen") ?: return@mapNotNull null
                    ChessPosition(
                        id = doc.id,
                        name = doc.getString("name") ?: doc.id,
                        description = doc.getString("position") ?: "",
                        fen = fen,
                        player = doc.getString("player") ?: "white",
                        category = doc.getString("category") ?: "",
                        subcategory = doc.getString("subcategory") ?: ""
                    )
                } ?: emptyList()
                trySend(positions)
            }
        awaitClose { subscription.remove() }
    }

    override suspend fun savePosition(
        name: String,
        category: String,
        subcategory: String,
        description: String,
        fen: String,
        player: String,
        existingId: String?
    ): Result<String> = runCatching {
        val id = existingId ?: java.util.UUID.randomUUID().toString()
        val data = mapOf(
            "name" to name,
            "category" to category,
            "subcategory" to subcategory,
            "position" to description,
            "fen" to fen,
            "player" to player
        )
        firestore.collection("positions").document(id).set(data).await()
        id
    }
}

