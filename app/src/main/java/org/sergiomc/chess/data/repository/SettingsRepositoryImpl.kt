package org.sergiomc.chess.data.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.domain.model.BoardUiSettings
import org.sergiomc.chess.domain.repository.SettingsRepository

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : SettingsRepository {
    private val PREFS_NAME = "votechess_prefs"
    private val CHESS_PREFS = "chess_board_prefs"
    
    private val KEY_LAST_LANGUAGE = "last_language_code"
    private val KEY_PIECE_SIZE = "piece_size"
    private val KEY_WHITE_PIECE = "white_piece_color"
    private val KEY_BLACK_PIECE = "black_piece_color"
    private val KEY_LIGHT_SQUARE = "light_square_color"
    private val KEY_DARK_SQUARE = "dark_square_color"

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
            pieceSize = prefs.getFloat(KEY_PIECE_SIZE, 40f),
            whitePieceKey = prefs.getString(KEY_WHITE_PIECE, "blue") ?: "blue",
            blackPieceKey = prefs.getString(KEY_BLACK_PIECE, "red") ?: "red",
            lightSquareKey = prefs.getString(KEY_LIGHT_SQUARE, "light_gray") ?: "light_gray",
            darkSquareKey = prefs.getString(KEY_DARK_SQUARE, "dark_gray") ?: "dark_gray"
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
            apply()
        }
    }
}
