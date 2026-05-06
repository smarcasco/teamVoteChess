package org.sergiomc.chess.presentation.viewmodel

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.sergiomc.chess.domain.model.EloEntry
import org.sergiomc.chess.domain.repository.EloRepository
import java.util.UUID
import javax.inject.Inject

data class EloUiState(
    val entries: List<EloEntry> = emptyList()
)

@HiltViewModel
class EloViewModel @Inject constructor(
    private val eloRepository: EloRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EloUiState())
    val uiState: StateFlow<EloUiState> = _uiState.asStateFlow()

    init {
        loadEntries()
    }

    private fun loadEntries() {
        val sorted = eloRepository.getEntries().sortedByDescending { it.elo }
        _uiState.update { it.copy(entries = sorted) }
    }

    fun addEntry(name: String, elo: Int) {
        val entry = EloEntry(id = UUID.randomUUID().toString(), name = name.trim().uppercase(), elo = elo)
        eloRepository.addEntry(entry)
        loadEntries()
    }

    fun updateEntry(id: String, name: String, elo: Int) {
        val entry = EloEntry(id = id, name = name.trim().uppercase(), elo = elo)
        eloRepository.updateEntry(entry)
        loadEntries()
    }

    fun deleteEntry(id: String) {
        eloRepository.deleteEntry(id)
        loadEntries()
    }
}

