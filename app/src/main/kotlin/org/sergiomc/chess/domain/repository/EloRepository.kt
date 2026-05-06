package org.sergiomc.chess.domain.repository

import kotlinx.coroutines.flow.Flow
import org.sergiomc.chess.domain.model.EloEntry
import org.sergiomc.chess.domain.model.EloGroup

interface EloRepository {
    fun getPlayersFlow(): Flow<List<EloEntry>>
    fun getGroupsFlow(): Flow<List<EloGroup>>
    suspend fun addPlayer(name: String, elo: Int, groupId: String, comment: String = ""): Result<Unit>
    suspend fun updatePlayer(entry: EloEntry): Result<Unit>
    suspend fun deletePlayer(id: String): Result<Unit>
    suspend fun addGroup(groupName: String, parentId: String = ""): Result<EloGroup>
    suspend fun updateGroup(group: EloGroup): Result<Unit>
    suspend fun deleteGroup(id: String): Result<Unit>
}
