package org.sergiomc.chess.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.domain.model.*
import org.sergiomc.chess.domain.repository.ChessRepository
import org.sergiomc.chess.domain.repository.SettingsRepository

import org.sergiomc.chess.domain.repository.UserRepository

@HiltViewModel
class MainViewModel @Inject constructor(
    private val chessRepository: ChessRepository,
    private val settingsRepository: SettingsRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<MainEvent>()
    val events: SharedFlow<MainEvent> = _events.asSharedFlow()

    init {
        val currentLanguage = settingsRepository.getLanguage()
        _uiState.update { it.copy(language = currentLanguage) }
        
        viewModelScope.launch {
            userRepository.getCurrentUser().collect { user ->
                _uiState.update { it.copy(currentUser = user, isLoading = false) }
                if (user != null) {
                    loadGames(user.uid)
                }
            }
        }
    }

    private fun loadGames(userId: String) {
        viewModelScope.launch {
            chessRepository.getParticipatedGames(userId).collect { games ->
                _uiState.update { it.copy(participatedGames = games) }
            }
        }
        viewModelScope.launch {
            chessRepository.getOpenGames().collect { games ->
                _uiState.update { it.copy(openGames = games) }
            }
        }
    }

    fun selectLanguage(language: AppLanguage) {
        settingsRepository.saveLanguage(language)
        _uiState.update { it.copy(language = language) }
    }

    fun login(email: String, password: String) {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            userRepository.login(email, password)
                .onFailure { error ->
                    _uiState.update { it.copy(isLoading = false, error = error.message) }
                }
        }
    }

    fun register(email: String, password: String, name: String, lastName: String, language: AppLanguage) {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            userRepository.register(email, password, name, lastName)
                .onSuccess {
                    settingsRepository.saveLanguageForUser(email, language)
                    settingsRepository.saveLanguage(language)
                    _uiState.update { it.copy(language = language) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isLoading = false, error = error.message) }
                }
        }
    }

    fun loginAnonymously() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            userRepository.loginAnonymously()
                .onFailure { error ->
                    _uiState.update { it.copy(isLoading = false, error = error.message) }
                }
        }
    }

    fun logout() {
        viewModelScope.launch {
            userRepository.logout()
        }
    }

    fun updateProfile(name: String, lastName: String, language: AppLanguage) {
        _uiState.update { it.copy(isUpdatingUser = true, error = null) }
        viewModelScope.launch {
            userRepository.updateProfile(name, lastName, language.code)
                .onSuccess {
                    settingsRepository.saveLanguage(language)
                    _uiState.update { it.copy(language = language, isUpdatingUser = false, error = "Profile updated successfully") }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isUpdatingUser = false, error = error.message) }
                }
        }
    }

    fun changePassword(oldPass: String, newPass: String) {
        _uiState.update { it.copy(isChangingPassword = true, error = null) }
        viewModelScope.launch {
            userRepository.changePassword(oldPass, newPass)
                .onSuccess {
                    _uiState.update { it.copy(isChangingPassword = false, error = "Password changed successfully") }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isChangingPassword = false, error = error.message) }
                }
        }
    }

    fun createGame(name: String, team: String, voteDurationSec: Int, botTeam: String?) {
        _uiState.update { it.copy(isCreatingGame = true, error = null) }
        viewModelScope.launch {
            chessRepository.createGame(name, team, voteDurationSec, botTeam)
                .onSuccess { response ->
                    _uiState.update { it.copy(isCreatingGame = false) }
                    _events.emit(MainEvent.NavigateToGame(response.gameId, response.gameCode, team))
                }
                .onFailure { error -> 
                    _uiState.update { it.copy(isCreatingGame = false, error = error.message) } 
                }
        }
    }

    fun joinGame(gameCode: String, team: String) {
        _uiState.update { it.copy(isJoiningGame = true, error = null) }
        viewModelScope.launch {
            chessRepository.joinGame(gameCode, team)
                .onSuccess { response ->
                    _uiState.update { it.copy(isJoiningGame = false) }
                    _events.emit(MainEvent.NavigateToGame(response.gameId, gameCode, response.playerTeam))
                }
                .onFailure { error -> 
                    _uiState.update { it.copy(isJoiningGame = false, error = error.message) } 
                }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}

data class MainUiState(
    val currentUser: UserProfile? = null,
    val language: AppLanguage = AppLanguage.English,
    val participatedGames: List<ParticipatedGameItem> = emptyList(),
    val openGames: List<OpenGameItem> = emptyList(),
    val isLoading: Boolean = false,
    val isCreatingGame: Boolean = false,
    val isJoiningGame: Boolean = false,
    val isUpdatingUser: Boolean = false,
    val isChangingPassword: Boolean = false,
    val error: String? = null
)

sealed class MainEvent {
    data class NavigateToGame(val gameId: String, val gameCode: String?, val team: String) : MainEvent()
}
