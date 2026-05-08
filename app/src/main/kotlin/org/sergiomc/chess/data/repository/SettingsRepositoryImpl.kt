package org.sergiomc.chess.data.repository

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.tasks.await
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.domain.model.BoardUiSettings
import org.sergiomc.chess.domain.repository.SettingsRepository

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
        prefs.edit().putString("user_lang_$email", language.code).apply()
    }

    override fun getBoardSettings(): BoardUiSettings {
        val prefs = context.getSharedPreferences(CHESS_PREFS, Context.MODE_PRIVATE)
        return BoardUiSettings(
            pieceSize = prefs.getFloat(KEY_PIECE_SIZE, 0.7f).let { if (it > 1.0f) 0.7f else it },
            whitePieceKey = prefs.getString(KEY_WHITE_PIECE, "blue") ?: "blue",
            blackPieceKey = prefs.getString(KEY_BLACK_PIECE, "red") ?: "red",
            lightSquareKey = prefs.getString(KEY_LIGHT_SQUARE, "light_gray") ?: "light_gray",
            darkSquareKey = prefs.getString(KEY_DARK_SQUARE, "dark_gray") ?: "dark_gray",
            showCoordinates = prefs.getBoolean(KEY_SHOW_COORDINATES, false)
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
                "showCoordinates" to settings.showCoordinates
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
                showCoordinates = map["showCoordinates"] as? Boolean ?: false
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

    private val KEY_SAVED_GUESS_ID = "saved_guess_id"
    private val KEY_SAVED_GUESS_INDEX = "saved_guess_index"
    private val KEY_SAVED_GUESS_CORRECT = "saved_guess_correct"
    private val KEY_SAVED_GUESS_WRONG = "saved_guess_wrong"
    private val KEY_SAVED_GUESS_MODE_OPTION = "saved_guess_mode_option"

    override fun saveSavedGuessGame(gameId: String, moveIndex: Int, correctCount: Int, wrongCount: Int, guessModeOption: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_SAVED_GUESS_ID, gameId)
            .putInt(KEY_SAVED_GUESS_INDEX, moveIndex)
            .putInt(KEY_SAVED_GUESS_CORRECT, correctCount)
            .putInt(KEY_SAVED_GUESS_WRONG, wrongCount)
            .putString(KEY_SAVED_GUESS_MODE_OPTION, guessModeOption)
            .apply()
    }

    override fun getSavedGuessGame(): org.sergiomc.chess.domain.repository.SavedGuessGame? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val id = prefs.getString(KEY_SAVED_GUESS_ID, null) ?: return null
        return org.sergiomc.chess.domain.repository.SavedGuessGame(
            gameId = id,
            moveIndex = prefs.getInt(KEY_SAVED_GUESS_INDEX, 0),
            correctCount = prefs.getInt(KEY_SAVED_GUESS_CORRECT, 0),
            wrongCount = prefs.getInt(KEY_SAVED_GUESS_WRONG, 0),
            guessModeOption = prefs.getString(KEY_SAVED_GUESS_MODE_OPTION, "both") ?: "both"
        )
    }

    override fun clearSavedGuessGame() {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .remove(KEY_SAVED_GUESS_ID)
            .remove(KEY_SAVED_GUESS_INDEX)
            .remove(KEY_SAVED_GUESS_CORRECT)
            .remove(KEY_SAVED_GUESS_WRONG)
            .remove(KEY_SAVED_GUESS_MODE_OPTION)
            .apply()
    }
}
