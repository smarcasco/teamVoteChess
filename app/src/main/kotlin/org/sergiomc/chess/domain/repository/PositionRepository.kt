package org.sergiomc.chess.domain.repository

import kotlinx.coroutines.flow.Flow
import org.sergiomc.chess.domain.model.ChessPosition

interface PositionRepository {
    fun getPositions(): Flow<List<ChessPosition>>
    suspend fun savePosition(
        name: String,
        category: String,
        subcategory: String,
        description: String,
        fen: String,
        player: String,
        existingId: String? = null
    ): Result<String>
}

