package org.sergiomc.chess.domain.model

data class UserProfile(
    val uid: String,
    val email: String,
    val name: String,
    val lastName: String,
    val isPremium: Boolean = false,
    val isCreator: Boolean = false,
    val isEloVisible: Boolean = false,
    val knowQuestions: Boolean = false,
    val lastLogin: Long? = null
) {

    val displayName: String
        get() = listOf(name.trim(), lastName.trim())
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { email }
}