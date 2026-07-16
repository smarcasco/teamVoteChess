package org.sergiomc.chess.domain.model

import java.util.Date

data class UserProfile(
    val uid: String,
    val email: String,
    val name: String,
    val lastName: String,
    val coins: Int = 0,
    val isCreator: Boolean = false,
    val isEloVisible: Boolean = false,
    val knowQuestions: Boolean = false,
    val answerQuestions: Boolean = false,
    val lastLogin: Date? = null,
    val creationDate: Date? = null,
    val appVersion: String? = null,
    val coinMovements: List<CoinMovement> = emptyList(),
    val verified: Boolean = false,
    val teacherUid: String? = null
) {

    val displayName: String
        get() = listOf(name.trim(), lastName.trim())
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { email }
}

data class CoinMovement(
    val id: String = "",
    val amount: Int,
    val balanceBefore: Int,
    val balanceAfter: Int,
    val concept: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class GuessResult(
    val gameId: String = "",
    val correctWhite: Int = 0,
    val correctBlack: Int = 0,
    val correctBoth: Int = 0,
    val totalMovesWhite: Int = 0,
    val totalMovesBlack: Int = 0,
    val totalMovesBoth: Int = 0,
    val lastPlayedAt: Long = 0L
)

