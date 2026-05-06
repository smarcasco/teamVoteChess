package org.sergiomc.chess.domain.model

data class EloEntry(
    val id: String,
    val name: String,
    val elo: Int,
    val groupId: String = "",
    val comment: String = ""
)
