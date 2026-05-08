package org.sergiomc.chess.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import android.util.Log
import java.util.*
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.billing.BillingManager
import org.sergiomc.chess.billing.PurchaseEvent
import org.sergiomc.chess.domain.model.*
import org.sergiomc.chess.domain.repository.ChessRepository
import org.sergiomc.chess.domain.repository.SettingsRepository
import org.sergiomc.chess.domain.repository.TeamRepository
import org.sergiomc.chess.domain.repository.UserRepository

@HiltViewModel
class MainViewModel @Inject constructor(
    private val chessRepository: ChessRepository,
    private val settingsRepository: SettingsRepository,
    private val userRepository: UserRepository,
    private val teamRepository: TeamRepository,
    private val billingManager: BillingManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<MainEvent>()
    val events: SharedFlow<MainEvent> = _events.asSharedFlow()

    private var lastLoginUpdated = false
    private val currentAppVersion = org.sergiomc.chess.BuildConfig.VERSION_NAME

    private var allUsersJob: Job? = null

    private fun loadAllUsers() {
        allUsersJob?.cancel()
        allUsersJob = viewModelScope.launch {
            userRepository.getAllUsers().collect { users ->
                Log.d("MainViewModel", "Loaded ${users.size} users for creator")
                _uiState.update { it.copy(allUsers = users) }
            }
        }
    }

    init {
        val currentLanguage = settingsRepository.getLanguage()
        val tempExpiry = settingsRepository.getTempPremiumExpiry()
        val isTempActive = System.currentTimeMillis() < tempExpiry
        _uiState.update { it.copy(language = currentLanguage, isTempPremiumActive = isTempActive, tempPremiumExpiryMs = tempExpiry) }

        viewModelScope.launch {
            userRepository.getCurrentUser().collect { user ->
                _uiState.update { it.copy(currentUser = user, isLoading = false) }
                if (user != null) {
                    loadGames(user.uid)
                    loadTeams(user.uid)
                    
                    // Cargar usuarios solo si es creador
                    if (user.isCreator) {
                        loadAllUsers()
                    }

                    if (!lastLoginUpdated) {
                        lastLoginUpdated = true
                        val now = Date()
                        if (shouldUpdateLastLogin(user.lastLogin, now)) {
                            userRepository.updateLastLogin(user.uid, now)
                        }
                        if (user.appVersion != currentAppVersion) {
                            userRepository.updateAppVersion(user.uid, currentAppVersion)
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            billingManager.purchaseEvents.collect { event ->
                val uiLanguage = _uiState.value.language
                when (event) {
                    is PurchaseEvent.Success -> {
                        // In a real app, verify on server. Here we update Firestore.
                        val user = _uiState.value.currentUser
                        if (user != null) {
                            userRepository.updatePremiumStatus(user.uid, true)
                                .onSuccess {
                                    _uiState.update { it.copy(error = org.sergiomc.chess.UiText.userUpdateSuccess(uiLanguage)) }
                                }
                        }
                    }
                    is PurchaseEvent.Error -> {
                        val translatedError = when (event.key) {
                            "billing_error_canceled" -> org.sergiomc.chess.UiText.billingErrorCanceled(uiLanguage)
                            "billing_error_generic" -> org.sergiomc.chess.UiText.billingErrorGeneric(uiLanguage, event.debugMessage ?: "")
                            else -> event.key
                        }
                        _uiState.update { it.copy(error = translatedError) }
                    }
                }
            }
        }
    }

    private fun loadTeams(userId: String) {
        viewModelScope.launch {
            teamRepository.getMyTeams(userId).collect { teams ->
                _uiState.update { it.copy(myTeams = teams) }
            }
        }
        viewModelScope.launch {
            teamRepository.getPublicTeams().collect { teams ->
                _uiState.update { it.copy(publicTeams = teams) }
            }
        }
        viewModelScope.launch {
            teamRepository.getTeamInvitations(userId).collect { invitations ->
                _uiState.update { it.copy(teamInvitations = invitations) }
            }
        }
    }

    fun createTeam(name: String, isPublic: Boolean) {
        val user = _uiState.value.currentUser ?: return
        val isPremium = user.isPremium || _uiState.value.isTempPremiumActive
        
        // Premium check: only one team if not premium
        if (!isPremium && _uiState.value.myTeams.isNotEmpty()) {
            _uiState.update { it.copy(error = "Only premium users can create more than one team") }
            return
        }

        viewModelScope.launch {
            teamRepository.createTeam(name, isPublic, user.uid, user.name, user.lastName, user.email)
                .onFailure { error ->
                    _uiState.update { it.copy(error = error.message) }
                }
        }
    }

    fun joinTeam(team: Team) {
        val user = _uiState.value.currentUser ?: return
        val isPremium = user.isPremium || _uiState.value.isTempPremiumActive
        
        // Premium check: only one team if not premium
        if (!isPremium && _uiState.value.myTeams.isNotEmpty()) {
            _uiState.update { it.copy(error = "Only premium users can join more than one team") }
            return
        }

        viewModelScope.launch {
            teamRepository.joinTeam(team.id, user.uid, user.name, user.lastName, user.email)
                .onFailure { error ->
                    _uiState.update { it.copy(error = error.message) }
                }
        }
    }

    fun leaveTeam(teamId: String) {
        val user = _uiState.value.currentUser ?: return
        viewModelScope.launch {
            teamRepository.leaveTeam(teamId, user.uid)
                .onFailure { error ->
                    _uiState.update { it.copy(error = error.message) }
                }
        }
    }

    fun deleteTeam(teamId: String) {
        viewModelScope.launch {
            teamRepository.deleteTeam(teamId)
                .onFailure { error ->
                    _uiState.update { it.copy(error = error.message) }
                }
        }
    }

    fun inviteUserToTeam(teamId: String, emailOrId: String) {
        viewModelScope.launch {
            // Check if emailOrId is actually an email or a UID
            if (emailOrId.contains("@")) {
                userRepository.getUserByEmail(emailOrId)
                    .onSuccess { userProfile ->
                        if (userProfile != null) {
                            teamRepository.inviteUserToTeam(teamId, userProfile.uid, userProfile.name, userProfile.lastName, userProfile.email)
                                .onSuccess {
                                    _uiState.update { it.copy(error = "User invited successfully") }
                                }
                                .onFailure { error ->
                                    _uiState.update { it.copy(error = error.message) }
                                }
                        } else {
                            _uiState.update { it.copy(error = "User not found") }
                        }
                    }
                    .onFailure { error ->
                        _uiState.update { it.copy(error = error.message) }
                    }
            } else {
                // It's a UID (request to join from private team)
                val currentUser = _uiState.value.currentUser ?: return@launch
                teamRepository.inviteUserToTeam(teamId, currentUser.uid, currentUser.name, currentUser.lastName, currentUser.email)
                    .onSuccess {
                        _uiState.update { it.copy(error = "Request sent successfully") }
                    }
                    .onFailure { error ->
                        _uiState.update { it.copy(error = error.message) }
                    }
            }
        }
    }

    fun acceptTeamInvitation(team: Team) {
        val user = _uiState.value.currentUser ?: return
        viewModelScope.launch {
            teamRepository.acceptInvitation(team.id, user.uid, user.name, user.lastName, user.email)
                .onFailure { error ->
                    _uiState.update { it.copy(error = error.message) }
                }
        }
    }

    fun rejectTeamInvitation(team: Team) {
        val user = _uiState.value.currentUser ?: return
        viewModelScope.launch {
            teamRepository.rejectInvitation(team.id, user.uid)
                .onFailure { error ->
                    _uiState.update { it.copy(error = error.message) }
                }
        }
    }

    fun getTeamMembers(teamId: String): Flow<List<TeamMember>> {
        return teamRepository.getTeamMembers(teamId)
    }

    fun getTeamRequests(teamId: String): Flow<List<TeamRequest>> {
        return teamRepository.getTeamRequests(teamId)
    }

    fun approveTeamRequest(teamId: String, request: TeamRequest) {
        viewModelScope.launch {
            teamRepository.approveRequest(teamId, request)
                .onFailure { error ->
                    _uiState.update { it.copy(error = error.message) }
                }
        }
    }

    fun rejectTeamRequest(teamId: String, userId: String) {
        viewModelScope.launch {
            teamRepository.rejectRequest(teamId, userId)
                .onFailure { error ->
                    _uiState.update { it.copy(error = error.message) }
                }
        }
    }

    fun updateKnowQuestions(uid: String, knowQuestions: Boolean) {
        viewModelScope.launch {
            userRepository.updateKnowQuestions(uid, knowQuestions)
                .onFailure { error ->
                    _uiState.update { it.copy(error = error.message) }
                }
        }
    }

    fun updateAnswerQuestions(uid: String, answerQuestions: Boolean) {
        viewModelScope.launch {
            userRepository.updateAnswerQuestions(uid, answerQuestions)
                .onFailure { error ->
                    _uiState.update { it.copy(error = error.message) }
                }
        }
    }

    fun updatePremiumStatus(uid: String, isPremium: Boolean) {
        viewModelScope.launch {
            userRepository.updatePremiumStatus(uid, isPremium)
                .onFailure { error ->
                    _uiState.update { it.copy(error = error.message) }
                }
        }
    }

    fun updateLastLogin(uid: String) {
        viewModelScope.launch {
            val now = java.util.Date()
            userRepository.updateLastLogin(uid, now)
        }
    }

    fun shouldUpdateLastLogin(lastLogin: Date?, now: Date): Boolean {
        if (lastLogin == null) return true
        val cal1 = Calendar.getInstance().apply { time = lastLogin }
        val cal2 = Calendar.getInstance().apply { time = now }
        return cal1.get(Calendar.YEAR) != cal2.get(Calendar.YEAR) ||
                cal1.get(Calendar.DAY_OF_YEAR) != cal2.get(Calendar.DAY_OF_YEAR)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun loadGames(userId: String) {
        viewModelScope.launch {
            chessRepository.getParticipatedGames(userId).collect { games ->
                _uiState.update { it.copy(participatedGames = games) }
            }
        }
        viewModelScope.launch {
            _uiState.map { it.myTeams.map { team -> team.id } }
                .distinctUntilChanged()
                .flatMapLatest { teamIds ->
                    chessRepository.getOpenGames(teamIds)
                }
                .collect { games ->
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
                    if (error.message == "INVALID_CREDENTIALS") {
                        _uiState.update { it.copy(isLoading = false, passwordResetEmail = email) }
                    } else {
                        _uiState.update { it.copy(isLoading = false, error = error.message) }
                    }
                }
        }
    }

    fun dismissPasswordResetDialog() {
        _uiState.update { it.copy(passwordResetEmail = null) }
    }

    fun sendPasswordResetEmail(email: String) {
        val lang = _uiState.value.language
        viewModelScope.launch {
            userRepository.sendPasswordResetEmail(email)
                .onSuccess {
                    _uiState.update { it.copy(passwordResetEmail = null, error = org.sergiomc.chess.UiText.recoverPasswordSent(lang)) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(passwordResetEmail = null, error = error.message) }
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
            // Clear temporary premium on logout as requested by the requirement
            settingsRepository.saveTempPremiumUnlock(0)
            _uiState.update { it.copy(isTempPremiumActive = false, tempPremiumExpiryMs = 0) }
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

    fun createGame(name: String, team: String, voteDurationSec: Int, botTeam: String?, botLevel: Int? = null, restrictedTeamId: String? = null, selectionMode: MoveSelectionMode = MoveSelectionMode.RANDOM, maxMovesPerPlayer: Int = 1) {
        _uiState.update { it.copy(isCreatingGame = true, error = null) }
        viewModelScope.launch {
            chessRepository.createGame(name, team, voteDurationSec, botTeam, botLevel, restrictedTeamId, selectionMode, maxMovesPerPlayer)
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

    fun deleteGame(gameId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isDeletingGame = true) }
            chessRepository.deleteGame(gameId)
                .onFailure { error ->
                    _uiState.update { it.copy(isDeletingGame = false, error = error.message) }
                }
                .onSuccess {
                    _uiState.update { it.copy(isDeletingGame = false) }
                }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun activateTempPremium() {
        val expiryMs = System.currentTimeMillis() + 60 * 60 * 1000L // 1 hour
        settingsRepository.saveTempPremiumUnlock(expiryMs)
        _uiState.update { it.copy(isTempPremiumActive = true, tempPremiumExpiryMs = expiryMs) }
    }

    fun getSavedGuessGame() = settingsRepository.getSavedGuessGame()

    fun clearSavedGuessGame() = settingsRepository.clearSavedGuessGame()

    fun purchasePremium(activity: android.app.Activity) {
        billingManager.launchPurchaseFlow(activity, "premium_unlock")
    }
}

data class MainUiState(
    val currentUser: UserProfile? = null,
    val language: AppLanguage = AppLanguage.English,
    val participatedGames: List<ParticipatedGameItem> = emptyList(),
    val openGames: List<OpenGameItem> = emptyList(),
    val myTeams: List<Team> = emptyList(),
    val publicTeams: List<Team> = emptyList(),
    val teamInvitations: List<Team> = emptyList(),
    val isLoading: Boolean = false,
    val isCreatingGame: Boolean = false,
    val isJoiningGame: Boolean = false,
    val isUpdatingUser: Boolean = false,
    val isChangingPassword: Boolean = false,
    val isDeletingGame: Boolean = false,
    val isTempPremiumActive: Boolean = false,
    val tempPremiumExpiryMs: Long = 0L,
    val error: String? = null,
    val passwordResetEmail: String? = null,
    val allUsers: List<UserProfile> = emptyList()
)

sealed class MainEvent {
    data class NavigateToGame(val gameId: String, val gameCode: String?, val team: String) : MainEvent()
}
