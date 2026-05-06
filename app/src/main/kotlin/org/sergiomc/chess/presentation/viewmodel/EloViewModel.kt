package org.sergiomc.chess.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.sergiomc.chess.domain.model.EloEntry
import org.sergiomc.chess.domain.model.EloGroup
import org.sergiomc.chess.domain.repository.EloRepository
import javax.inject.Inject

data class EloUiState(
    val players: List<EloEntry> = emptyList(),
    val groups: List<EloGroup> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null
)

@HiltViewModel
class EloViewModel @Inject constructor(
    private val eloRepository: EloRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EloUiState())
    val uiState: StateFlow<EloUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            eloRepository.getPlayersFlow().collect { players ->
                _uiState.update { it.copy(players = players.sortedByDescending { p -> p.elo }, isLoading = false) }
            }
        }
        viewModelScope.launch {
            eloRepository.getGroupsFlow().collect { groups ->
                val sorted = buildList {
                    val topLevel = groups.filter { !it.isSubGroup }.sortedBy { it.groupName }
                    for (parent in topLevel) {
                        add(parent)
                        val subGroups = groups.filter { it.parentId == parent.id }.sortedBy { it.groupName }
                        addAll(subGroups)
                    }
                }
                _uiState.update { it.copy(groups = sorted) }
            }
        }
    }

    fun addPlayer(name: String, elo: Int, groupId: String, comment: String = "") {
        viewModelScope.launch {
            eloRepository.addPlayer(name.trim().uppercase(), elo, groupId, comment)
                .onFailure { e -> _uiState.update { it.copy(error = e.message) } }
        }
    }

    fun updatePlayer(id: String, name: String, elo: Int, groupId: String, comment: String) {
        viewModelScope.launch {
            val entry = EloEntry(id = id, name = name.trim().uppercase(), elo = elo, groupId = groupId, comment = comment)
            eloRepository.updatePlayer(entry)
                .onFailure { e -> _uiState.update { it.copy(error = e.message) } }
        }
    }

    fun deletePlayer(id: String) {
        viewModelScope.launch {
            eloRepository.deletePlayer(id)
                .onFailure { e -> _uiState.update { it.copy(error = e.message) } }
        }
    }

    fun addGroup(groupName: String, parentId: String = "") {
        viewModelScope.launch {
            eloRepository.addGroup(groupName.trim().uppercase(), parentId)
                .onFailure { e -> _uiState.update { it.copy(error = e.message) } }
        }
    }

    fun updateGroup(id: String, groupName: String, parentId: String) {
        viewModelScope.launch {
            val group = EloGroup(id = id, groupName = groupName.trim().uppercase(), parentId = parentId)
            eloRepository.updateGroup(group)
                .onFailure { e -> _uiState.update { it.copy(error = e.message) } }
        }
    }

    fun deleteGroup(id: String) {
        viewModelScope.launch {
            eloRepository.deleteGroup(id)
                .onFailure { e -> _uiState.update { it.copy(error = e.message) } }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}
