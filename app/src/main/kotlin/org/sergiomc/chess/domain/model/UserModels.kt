package org.sergiomc.chess.domain.model

data class UserProfile(
    val uid: String,
    val email: String,
    val name: String,
    val lastName: String,
    val isPremium: Boolean = false,
    val elo: Int = 1200
) {

    val displayName: String
        get() = listOf(name.trim(), lastName.trim())
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { email }
}