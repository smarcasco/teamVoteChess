package org.sergiomc.chess.domain.model

data class UserProfile(
    val uid: String,
    val email: String,
    val name: String,
    val lastName: String,
    val isPremium: Boolean = false
) {
    fun getDisplayName(): String {
        return displayName
    }

    val displayName: String
        get() = listOf(name.trim(), lastName.trim())
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { email }
}