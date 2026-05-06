package org.sergiomc.chess.domain.model

data class EloGroup(
    val id: String,
    val groupName: String,
    val parentId: String = ""
) {
    val isSubGroup: Boolean get() = parentId.isNotEmpty()
}
