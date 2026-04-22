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
}
