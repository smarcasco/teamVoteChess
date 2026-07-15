package org.sergiomc.chess.domain.repository

import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.domain.model.BoardUiSettings

interface SettingsRepository {
    fun getLanguage(): AppLanguage
    fun saveLanguage(language: AppLanguage)
    fun getLanguageForUser(email: String): AppLanguage?
    fun saveLanguageForUser(email: String, language: AppLanguage)
    fun getBoardSettings(): BoardUiSettings
    fun saveBoardSettings(settings: BoardUiSettings)
    suspend fun saveBoardSettingsRemote(uid: String, settings: BoardUiSettings)
    suspend fun loadBoardSettingsRemote(uid: String): BoardUiSettings?
    fun saveTempPremiumUnlock(expiryMs: Long)
    fun getTempPremiumExpiry(): Long

    fun saveSavedGuessGame(gameId: String, moveIndex: Int, correctCount: Int, wrongCount: Int, guessModeOption: String)
    fun getSavedGuessGame(): SavedGuessGame?
    fun clearSavedGuessGame()
    fun getAllSavedGuessGames(): List<SavedGuessGame>
    fun addPlayedGame(gameId: String)
    fun getAllPlayedGameIds(): Set<String>

    fun saveGuessFailedMove(gameId: String, entry: GuessFailedMoveEntry)
    fun getGuessFailedMoves(gameId: String): List<GuessFailedMoveEntry>
    fun clearGuessFailedMoves(gameId: String)
    
    fun addSavedAccount(email: String)
    fun getSavedAccounts(): Set<String>
}

data class SavedGuessGame(
    val gameId: String,
    val moveIndex: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val guessModeOption: String
)

data class GuessFailedMoveEntry(
    val moveIndex: Int,
    val actualSan: String,       // move the user played
    val expectedSan: String,     // correct move
    val evalText: String,        // eval after the wrong move (formatted: "♔ 1.50", "♚ M3")
    val correctEvalText: String  // eval after the correct game move
)

