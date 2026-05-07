package org.sergiomc.chess.domain.model

data class Team(
    val id: String = "",
    val name: String = "",
    val isPublic: Boolean = true,
    val creatorId: String = ""
)

data class TeamMember(
    val userId: String = "",
    val name: String = "",
    val lastName: String = "",
    val email: String = "",
    val joinedAtMs: Long = System.currentTimeMillis()
)

data class TeamRequest(
    val userId: String = "",
    val name: String = "",
    val lastName: String = "",
    val email: String = "",
    val timestampMs: Long = System.currentTimeMillis()
)

data class TeamChatMessage(
    val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val message: String = "",
    val sentAtMs: Long = System.currentTimeMillis()
)
