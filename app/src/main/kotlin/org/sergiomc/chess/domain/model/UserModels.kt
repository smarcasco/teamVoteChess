package org.sergiomc.chess.domain.model

import java.util.Date

data class UserProfile(
    val uid: String,
    val email: String,
    val name: String,
    val lastName: String,
    val isPremium: Boolean = false,
    val isCreator: Boolean = false,
    val isEloVisible: Boolean = false,
    val knowQuestions: Boolean = false,
    val answerQuestions: Boolean = false,
    val lastLogin: Date? = null,
    val creationDate: Date? = null,
    val appVersion: String? = null
) {

    val displayName: String
        get() = listOf(name.trim(), lastName.trim())
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { email }
}