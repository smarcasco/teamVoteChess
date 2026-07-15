package org.sergiomc.chess.data.repository

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.domain.model.BoardUiSettings
import org.sergiomc.chess.domain.repository.SettingsRepository
import org.json.JSONArray
import org.sergiomc.chess.domain.repository.GuessFailedMoveEntry
import org.sergiomc.chess.domain.repository.SavedGuessGame
import androidx.core.content.edit

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) : SettingsRepository {
    private val PREFS_NAME = "votechess_prefs"
    private val CHESS_PREFS = "chess_board_prefs"
    
    private val KEY_LAST_LANGUAGE = "last_language_code"
    private val KEY_PIECE_SIZE = "piece_size"
    private val KEY_WHITE_PIECE = "white_piece_color"
    private val KEY_BLACK_PIECE = "black_piece_color"
    private val KEY_LIGHT_SQUARE = "light_square_color"
    private val KEY_DARK_SQUARE = "dark_square_color"
    private val KEY_SHOW_COORDINATES = "show_coordinates"
    private val KEY_DISABLE_DRAG = "disable_drag"
    private val KEY_TEMP_PREMIUM_EXPIRY = "temp_premium_expiry_ms"

    override fun getLanguage(): AppLanguage {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val code = prefs.getString(KEY_LAST_LANGUAGE, null) ?: AppLanguage.English.code
        return AppLanguage.fromCode(code)
    }

    override fun saveLanguage(language: AppLanguage) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LAST_LANGUAGE, language.code).apply()
    }

    override fun getLanguageForUser(email: String): AppLanguage? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val code = prefs.getString("user_lang_$email", null)
        return code?.let { AppLanguage.fromCode(it) }
    }

    override fun saveLanguageForUser(email: String, language: AppLanguage) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putString("user_lang_$email", language.code) }
    }

    override fun getBoardSettings(): BoardUiSettings {
        val prefs = context.getSharedPreferences(CHESS_PREFS, Context.MODE_PRIVATE)
        return BoardUiSettings(
            pieceSize = prefs.getFloat(KEY_PIECE_SIZE, 0.7f).let { if (it > 1.0f) 0.7f else it },
            whitePieceKey = prefs.getString(KEY_WHITE_PIECE, "blue") ?: "blue",
            blackPieceKey = prefs.getString(KEY_BLACK_PIECE, "red") ?: "red",
            lightSquareKey = prefs.getString(KEY_LIGHT_SQUARE, "light_gray") ?: "light_gray",
            darkSquareKey = prefs.getString(KEY_DARK_SQUARE, "dark_gray") ?: "dark_gray",
            showCoordinates = prefs.getBoolean(KEY_SHOW_COORDINATES, false),
            disableDrag = prefs.getBoolean(KEY_DISABLE_DRAG, false)
        )
    }

    override fun saveBoardSettings(settings: BoardUiSettings) {
        val prefs = context.getSharedPreferences(CHESS_PREFS, Context.MODE_PRIVATE)
        prefs.edit().apply {
            putFloat(KEY_PIECE_SIZE, settings.pieceSize)
            putString(KEY_WHITE_PIECE, settings.whitePieceKey)
            putString(KEY_BLACK_PIECE, settings.blackPieceKey)
            putString(KEY_LIGHT_SQUARE, settings.lightSquareKey)
            putString(KEY_DARK_SQUARE, settings.darkSquareKey)
            putBoolean(KEY_DISABLE_DRAG, settings.disableDrag)
            putBoolean(KEY_SHOW_COORDINATES, settings.showCoordinates)
            apply()
        }
    }

    override suspend fun saveBoardSettingsRemote(uid: String, settings: BoardUiSettings) {
        val data = mapOf(
            "boardSettings" to mapOf(
                "pieceSize" to settings.pieceSize,
                "whitePieceKey" to settings.whitePieceKey,
                "blackPieceKey" to settings.blackPieceKey,
                "lightSquareKey" to settings.lightSquareKey,
                "darkSquareKey" to settings.darkSquareKey,
                "showCoordinates" to settings.showCoordinates,
                "disableDrag" to settings.disableDrag
            )
        )
        firestore.collection("users").document(uid).update(data).await()
    }

    override suspend fun loadBoardSettingsRemote(uid: String): BoardUiSettings? {
        return try {
            val snap = firestore.collection("users").document(uid).get().await()
            val map = snap.get("boardSettings") as? Map<*, *> ?: return null
            val settings = BoardUiSettings(
                pieceSize = (map["pieceSize"] as? Number)?.toFloat() ?: return null,
                whitePieceKey = map["whitePieceKey"] as? String ?: return null,
                blackPieceKey = map["blackPieceKey"] as? String ?: return null,
                lightSquareKey = map["lightSquareKey"] as? String ?: return null,
                darkSquareKey = map["darkSquareKey"] as? String ?: return null,
                showCoordinates = map["showCoordinates"] as? Boolean ?: false,
                disableDrag = (map["disableDrag"] as? Boolean) ?: false
            )
            // Update local cache
            saveBoardSettings(settings)
            settings
        } catch (e: Exception) {
            null
        }
    }

    override fun saveTempPremiumUnlock(expiryMs: Long) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong(KEY_TEMP_PREMIUM_EXPIRY, expiryMs).apply()
    }

    override fun getTempPremiumExpiry(): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_TEMP_PREMIUM_EXPIRY, 0L)
    }

    // Legacy single-game keys (kept for migration)
    private val KEY_SAVED_GUESS_ID = "saved_guess_id"
    private val KEY_SAVED_GUESS_INDEX = "saved_guess_index"
    private val KEY_SAVED_GUESS_CORRECT = "saved_guess_correct"
    private val KEY_SAVED_GUESS_WRONG = "saved_guess_wrong"
    private val KEY_SAVED_GUESS_MODE_OPTION = "saved_guess_mode_option"

    // Multi-game map (JSON) and current active game ID
    private val KEY_SAVED_GUESS_MAP = "saved_guess_map_v2"
    private val KEY_CURRENT_GUESS_GAME_ID = "current_guess_game_id"
    // Played games (JSON array of gameIds)
    private val KEY_PLAYED_GAME_IDS = "played_game_ids"
    private val KEY_SAVED_ACCOUNTS = "saved_accounts"

    /** Migrate legacy single-game entry into the multi-game map if needed. */
    private fun migrateIfNeeded(prefs: android.content.SharedPreferences): JSONObject {
        val mapJson = prefs.getString(KEY_SAVED_GUESS_MAP, null)
        val map = if (mapJson != null) JSONObject(mapJson) else JSONObject()

        val legacyId = prefs.getString(KEY_SAVED_GUESS_ID, null)
        if (legacyId != null && !map.has(legacyId)) {
            val entry = JSONObject().apply {
                put("moveIndex", prefs.getInt(KEY_SAVED_GUESS_INDEX, 0))
                put("correctCount", prefs.getInt(KEY_SAVED_GUESS_CORRECT, 0))
                put("wrongCount", prefs.getInt(KEY_SAVED_GUESS_WRONG, 0))
                put("guessModeOption", prefs.getString(KEY_SAVED_GUESS_MODE_OPTION, "both") ?: "both")
            }
            map.put(legacyId, entry)
            prefs.edit()
                .putString(KEY_SAVED_GUESS_MAP, map.toString())
                .putString(KEY_CURRENT_GUESS_GAME_ID, legacyId)
                // Remove legacy keys
                .remove(KEY_SAVED_GUESS_ID)
                .remove(KEY_SAVED_GUESS_INDEX)
                .remove(KEY_SAVED_GUESS_CORRECT)
                .remove(KEY_SAVED_GUESS_WRONG)
                .remove(KEY_SAVED_GUESS_MODE_OPTION)
                .apply()
        }
        return map
    }

    override fun saveSavedGuessGame(gameId: String, moveIndex: Int, correctCount: Int, wrongCount: Int, guessModeOption: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val map = migrateIfNeeded(prefs)
        val entry = JSONObject().apply {
            put("moveIndex", moveIndex)
            put("correctCount", correctCount)
            put("wrongCount", wrongCount)
            put("guessModeOption", guessModeOption)
        }
        map.put(gameId, entry)
        prefs.edit()
            .putString(KEY_SAVED_GUESS_MAP, map.toString())
            .putString(KEY_CURRENT_GUESS_GAME_ID, gameId)
            .apply()
    }

    override fun getSavedGuessGame(): SavedGuessGame? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val map = migrateIfNeeded(prefs)
        val currentId = prefs.getString(KEY_CURRENT_GUESS_GAME_ID, null) ?: return null
        if (!map.has(currentId)) return null
        val entry = map.getJSONObject(currentId)
        return SavedGuessGame(
            gameId = currentId,
            moveIndex = entry.optInt("moveIndex", 0),
            correctCount = entry.optInt("correctCount", 0),
            wrongCount = entry.optInt("wrongCount", 0),
            guessModeOption = entry.optString("guessModeOption", "both")
        )
    }

    override fun clearSavedGuessGame() {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val map = migrateIfNeeded(prefs)
        val currentId = prefs.getString(KEY_CURRENT_GUESS_GAME_ID, null)
        if (currentId != null) {
            map.remove(currentId)
        }
        prefs.edit()
            .putString(KEY_SAVED_GUESS_MAP, map.toString())
            .remove(KEY_CURRENT_GUESS_GAME_ID)
            .apply()
    }

    override fun getAllSavedGuessGames(): List<SavedGuessGame> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val map = migrateIfNeeded(prefs)
        val result = mutableListOf<SavedGuessGame>()
        val keys = map.keys()
        while (keys.hasNext()) {
            val gameId = keys.next()
            val entry = map.optJSONObject(gameId) ?: continue
            result.add(SavedGuessGame(
                gameId = gameId,
                moveIndex = entry.optInt("moveIndex", 0),
                correctCount = entry.optInt("correctCount", 0),
                wrongCount = entry.optInt("wrongCount", 0),
                guessModeOption = entry.optString("guessModeOption", "both")
            ))
        }
        return result
    }

    override fun addPlayedGame(gameId: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getStringSet(KEY_PLAYED_GAME_IDS, emptySet()) ?: emptySet()
        val updated = existing.toMutableSet().apply { add(gameId) }
        prefs.edit().putStringSet(KEY_PLAYED_GAME_IDS, updated).apply()
    }

    override fun getAllPlayedGameIds(): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_PLAYED_GAME_IDS, emptySet()) ?: emptySet()
    }

    override fun addSavedAccount(email: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getStringSet(KEY_SAVED_ACCOUNTS, emptySet()) ?: emptySet()
        val updated = existing.toMutableSet().apply { add(email) }
        prefs.edit().putStringSet(KEY_SAVED_ACCOUNTS, updated).apply()
    }

    override fun getSavedAccounts(): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_SAVED_ACCOUNTS, emptySet()) ?: emptySet()
    }

    override fun saveGuessFailedMove(gameId: String, entry: GuessFailedMoveEntry) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "failed_moves_$gameId"
        val existing = prefs.getString(key, null)
        val arr = if (existing != null) JSONArray(existing) else JSONArray()
        // Try to find an existing entry for the same moveIndex + actualSan.
        // If it exists, do not overwrite or add a duplicate — keep the first
        // recorded evaluation so callers can reuse the previously computed values.
        var exists = false
        for (i in 0 until arr.length()) {
            try {
                val obj = arr.getJSONObject(i)
                val mIndex = obj.optInt("moveIndex", -1)
                val aSan = obj.optString("actualSan", "")
                if (mIndex == entry.moveIndex && aSan == entry.actualSan) {
                    exists = true
                    break
                }
            } catch (e: Exception) {
                // Ignore malformed entries and continue
            }
        }

        if (!exists) {
            arr.put(JSONObject().apply {
                put("moveIndex", entry.moveIndex)
                put("actualSan", entry.actualSan)
                put("expectedSan", entry.expectedSan)
                put("evalText", entry.evalText)
                put("correctEvalText", entry.correctEvalText)
            })
        }

        // Debug: log what we will write so unit tests can show why nothing was persisted
        try {
            System.err.println("DEBUG: saveGuessFailedMove key=$key arr=${arr.toString().take(200)} exists=$exists")
        } catch (_: Exception) {}

        // Use the explicit editor call to ensure compatibility with test fakes
        prefs.edit().putString(key, arr.toString()).apply()
    }

    override fun getGuessFailedMoves(gameId: String): List<GuessFailedMoveEntry> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "failed_moves_$gameId"
        val json = prefs.getString(key, null) ?: return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                GuessFailedMoveEntry(
                    moveIndex = obj.optInt("moveIndex", 0),
                    actualSan = obj.optString("actualSan", "?"),
                    expectedSan = obj.optString("expectedSan", "?"),
                    evalText = obj.optString("evalText", ""),
                    correctEvalText = obj.optString("correctEvalText", "")
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    override fun clearGuessFailedMoves(gameId: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove("failed_moves_$gameId").apply()
    }
}
