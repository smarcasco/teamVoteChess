package org.sergiomc.chess.domain.repository

import kotlinx.coroutines.flow.Flow
import org.sergiomc.chess.domain.model.ChessPosition

interface PositionRepository {
    fun getPositions(): Flow<List<ChessPosition>>
}

