package org.sergiomc.chess.domain.repository

import org.sergiomc.chess.domain.model.EloEntry

interface EloRepository {
    fun getEntries(): List<EloEntry>
    fun saveEntries(entries: List<EloEntry>)
    fun addEntry(entry: EloEntry)
    fun updateEntry(entry: EloEntry)
    fun deleteEntry(id: String)
}

