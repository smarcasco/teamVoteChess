package org.sergiomc.chess.data

import com.google.firebase.firestore.FirebaseFirestore
// no extra Firestore types needed here
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

data class Story(
    val id: String,
    val name: Map<String, String> = emptyMap(),
    // category/subcategory to organize stories
    val category: String = "",
    val subcategory: String = "",
    // localized descriptions map: e.g. {"es":"...","en":"..."}
    val description: Map<String, String> = emptyMap(),
    val createdBy: String = "",
    val fen: String? = null
)

data class StoryMove(
    val moveIndex: Int,
    val correctMove: String? = null,
    // initial localized description for the move (shown before the user plays)
    val description: Map<String, String> = emptyMap(),
    // map SAN -> localized description map (or key "default" -> localized default)
    val moves: Map<String, Map<String, String>> = emptyMap()
)

class StoriesRepository @Inject constructor(private val firestore: FirebaseFirestore) {

    suspend fun fetchStories(): List<Story> {
        val snap = firestore.collection("stories").get().await()
        return snap.documents.map { doc ->
            val rawName = doc.get("name")
            val nameMap: Map<String, String> = when (rawName) {
                is Map<*, *> -> rawName.entries.associate { it.key.toString() to (it.value?.toString() ?: "") }
                is String -> mapOf("es" to rawName)
                else -> emptyMap()
            }
            val rawDesc = doc.get("description")
            val descMap: Map<String, String> = when (rawDesc) {
                is Map<*, *> -> rawDesc.entries.associate { it.key.toString() to (it.value?.toString() ?: "") }
                is String -> mapOf("es" to rawDesc)
                else -> emptyMap()
            }
            Story(
                id = doc.id,
                name = nameMap,
                category = doc.getString("category") ?: "",
                subcategory = doc.getString("subcategory") ?: "",
                description = descMap,
                createdBy = doc.getString("createdBy") ?: "",
                fen = doc.getString("fen")
            )
        }
    }

    suspend fun fetchStoryMoves(storyId: String): List<StoryMove> {
        val coll = firestore.collection("stories").document(storyId).collection("moves").get().await()
        return coll.documents.mapNotNull { doc ->
            val idx = doc.id.toIntOrNull() ?: return@mapNotNull null
            val correct = doc.getString("correctMove")
            // parse description field (localized) for this move
            val rawDesc = doc.get("description")
            val descMap: Map<String, String> = when (rawDesc) {
                is Map<*, *> -> rawDesc.entries.associate { it.key.toString() to (it.value?.toString() ?: "") }
                is String -> mapOf("es" to rawDesc)
                else -> emptyMap()
            }

            // other keys (like SAN moves and a possible "default") can be either string or map
            val movesMap: Map<String, Map<String, String>> = (doc.data?.filterKeys { it != "correctMove" && it != "description" } ?: emptyMap())
                .mapValues { entry ->
                    when (val v = entry.value) {
                        is Map<*, *> -> v.entries.associate { it.key.toString() to (it.value?.toString() ?: "") }
                        is String -> mapOf("es" to v)
                        else -> emptyMap()
                    }
                }

            StoryMove(moveIndex = idx, correctMove = correct, description = descMap, moves = movesMap)
        }.sortedBy { it.moveIndex }
    }

    // ── Editor methods ──────────────────────────────────────────────────────────

    /** Update a single language key inside the description map of a story move. */
    suspend fun updateMoveDescription(storyId: String, moveIndex: Int, lang: String, text: String) {
        firestore.collection("stories").document(storyId)
            .collection("moves").document(moveIndex.toString())
            .update("description.$lang", text)
            .await()
    }

    /** Set the correctMove field of a story move. */
    suspend fun updateMoveCorrectMove(storyId: String, moveIndex: Int, san: String) {
        firestore.collection("stories").document(storyId)
            .collection("moves").document(moveIndex.toString())
            .update("correctMove", san)
            .await()
    }

    /** Update the localized description for a wrong-move response (moves[san][lang]). */
    suspend fun updateMoveWrongResponseDescription(
        storyId: String, moveIndex: Int, san: String, lang: String, text: String
    ) {
        firestore.collection("stories").document(storyId)
            .collection("moves").document(moveIndex.toString())
            .update("$san.$lang", text)
            .await()
    }

    suspend fun updateStoryFen(storyId: String, fen: String) {
        firestore.collection("stories").document(storyId)
            .update("fen", fen)
            .await()
    }

    suspend fun addMove(storyId: String, moveIndex: Int) {
        val data = mapOf(
            "correctMove" to "",
            "description" to emptyMap<String, String>()
        )
        firestore.collection("stories").document(storyId)
            .collection("moves").document(moveIndex.toString())
            .set(data)
            .await()
    }

    suspend fun deleteMove(storyId: String, moveIndex: Int) {
        firestore.collection("stories").document(storyId)
            .collection("moves").document(moveIndex.toString())
            .delete()
            .await()
    }
}

