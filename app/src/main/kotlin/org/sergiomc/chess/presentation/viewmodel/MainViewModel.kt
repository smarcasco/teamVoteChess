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
import java.text.SimpleDateFormat
import java.util.*
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText
import org.sergiomc.chess.billing.BillingManager
import org.sergiomc.chess.billing.PurchaseEvent
import org.sergiomc.chess.domain.model.*
import org.sergiomc.chess.domain.repository.ChessRepository
import org.sergiomc.chess.domain.repository.PositionRepository
import org.sergiomc.chess.domain.repository.SettingsRepository
import org.sergiomc.chess.domain.repository.TeamRepository
import org.sergiomc.chess.domain.repository.UserRepository
import org.sergiomc.chess.domain.service.VersionCheckService

@HiltViewModel
class MainViewModel @Inject constructor(
    private val chessRepository: ChessRepository,
    private val settingsRepository: SettingsRepository,
    private val userRepository: UserRepository,
    private val teamRepository: TeamRepository,
    private val billingManager: BillingManager,
    private val versionCheckService: VersionCheckService,
    private val positionRepository: PositionRepository
) : ViewModel() {

    private companion object {
        const val TAG = "MainViewModel"
    }

    /** Contraseña temporal para reenviar el correo de verificación. No se expone en el estado. */
    private var pendingVerificationPassword: String? = null

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<MainEvent>()
    val events: SharedFlow<MainEvent> = _events.asSharedFlow()

    /** Day string (yyyy-MM-dd) of the last session-init check; empty = never run.
     *  Using a day string (instead of a boolean) ensures the checks re-run when the
     *  calendar day changes even if the ViewModel is kept alive across midnight. */
    private var lastCheckedDay: String = ""
    private val currentAppVersion = org.sergiomc.chess.BuildConfig.VERSION_NAME

    private var allUsersJob: Job? = null
    private var myTeamsJob: Job? = null
    private var publicTeamsJob: Job? = null
    private var teamInvitationsJob: Job? = null
    private var sentInvitationsJob: Job? = null

    private fun loadAllUsers() {
        allUsersJob?.cancel()
        allUsersJob = viewModelScope.launch {
            userRepository.getAllUsers().collect { users ->
                Log.d("MainViewModel", "Loaded ${users.size} users for creator")
                _uiState.update { it.copy(allUsers = users) }
            }
        }
    }

    private var positionsJob: Job? = null
    private fun loadPositions() {
        if (positionsJob?.isActive == true) return  // listener already running
        positionsJob = viewModelScope.launch {
            positionRepository.getPositions().collect { positions ->
                _uiState.update { it.copy(positions = positions, isLoadingPositions = false) }
            }
            // Flow ended (e.g. after a non-PERMISSION_DENIED error): mark as inactive
            // so it can be restarted on next auth state change.
            positionsJob = null
        }
    }

    private var positionResultsJob: Job? = null
    private fun loadPositionResults(uid: String) {
        positionResultsJob?.cancel()
        positionResultsJob = viewModelScope.launch {
            userRepository.getPositionResults(uid).collect { results ->
                _uiState.update { it.copy(positionResults = results.associateBy { r -> r.positionId }) }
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
                Log.d(TAG, "getCurrentUser(): user=${user?.uid ?: "null"}")
                _uiState.update { it.copy(currentUser = user, isLoading = false) }
                if (user != null) {
                    loadPositions()  // reinicia el listener si estaba muerto (PERMISSION_DENIED previo)
                    loadGames(user.uid)
                    loadTeams(user.uid)
                    loadPositionResults(user.uid)
                    loadAllUsers() // needed for team invitations and admin panel

                    val now = Date()
                    val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now)
                    if (lastCheckedDay != todayStr) {
                        lastCheckedDay = todayStr
                        Log.d(TAG, "Daily session check for ${user.uid}; day=$todayStr, appVersion=${user.appVersion}, installedVersion=$currentAppVersion")
                        if (shouldUpdateLastLogin(user.lastLogin, now)) {
                            Log.d(TAG, "Updating lastLogin for ${user.uid}: stored=${user.lastLogin}, now=$now")
                            userRepository.updateLastLogin(user.uid, now)
                                .onFailure { e -> Log.e(TAG, "updateLastLogin failed: ${e.message}") }
                        }
                        if (user.appVersion != currentAppVersion) {
                            Log.d(TAG, "Updating appVersion for ${user.uid}: stored=${user.appVersion} -> $currentAppVersion")
                            userRepository.updateAppVersion(user.uid, currentAppVersion)
                                .onFailure { e -> Log.e(TAG, "updateAppVersion failed: ${e.message}") }
                        }
                        checkAppVersion(trigger = "daily_session_check")
                    } else {
                        Log.d(TAG, "Session already checked today ($todayStr); skipping for ${user.uid}")
                    }
                } else {
                    if (lastCheckedDay.isNotEmpty()) {
                        Log.d(TAG, "No active user; resetting session flags")
                    }
                    lastCheckedDay = ""
                    positionsJob?.cancel()
                    positionsJob = null
                    positionResultsJob?.cancel()
                    positionResultsJob = null
                    myTeamsJob?.cancel()
                    myTeamsJob = null
                    publicTeamsJob?.cancel()
                    publicTeamsJob = null
                    teamInvitationsJob?.cancel()
                    teamInvitationsJob = null
                    sentInvitationsJob?.cancel()
                    sentInvitationsJob = null
                    allUsersJob?.cancel()
                    allUsersJob = null
                }
            }
        }

        viewModelScope.launch {
            billingManager.purchaseEvents.collect { event ->
                val uiLanguage = _uiState.value.language
                when (event) {
                    is PurchaseEvent.Success -> {
                        val user = _uiState.value.currentUser
                        if (user != null) {
                            val coinsToAdd = when (event.purchase.products.firstOrNull()) {
                                "coins_1000" -> 1000
                                "coins_15000" -> 15000
                                "coins_100000" -> 100000
                                else -> 0
                            }
                            if (coinsToAdd > 0) {
                                userRepository.addCoins(user.uid, coinsToAdd, "Purchase: ${event.purchase.products.firstOrNull()}")
                                    .onSuccess {
                                        _uiState.update { it.copy(error = "Added $coinsToAdd coins!") }
                                    }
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
        myTeamsJob?.cancel()
        myTeamsJob = viewModelScope.launch {
            teamRepository.getMyTeams(userId).collect { teams ->
                _uiState.update { it.copy(myTeams = teams) }
            }
        }
        publicTeamsJob?.cancel()
        publicTeamsJob = viewModelScope.launch {
            teamRepository.getPublicTeams().collect { teams ->
                _uiState.update { it.copy(publicTeams = teams) }
            }
        }
        teamInvitationsJob?.cancel()
        teamInvitationsJob = viewModelScope.launch {
            teamRepository.getTeamInvitations(userId).collect { invitations ->
                _uiState.update { it.copy(teamInvitations = invitations) }
            }
        }
        sentInvitationsJob?.cancel()
        sentInvitationsJob = viewModelScope.launch {
            teamRepository.getSentInvitations(userId).collect { sent ->
                _uiState.update { it.copy(sentInvitations = sent) }
            }
        }
    }

    fun createTeam(name: String, isPublic: Boolean) {
        val user = _uiState.value.currentUser ?: return
        
        // Temporarily allowing one team for everyone or we could add a cost here too.
        // For now, removing the isPremium check as requested implicitly by the pivot to coins.
        if (_uiState.value.myTeams.isNotEmpty() && user.coins < 50) {
            _uiState.update { it.copy(error = "Creating more than one team costs 50 coins") }
            return
        }

        viewModelScope.launch {
            teamRepository.createTeam(name, isPublic, user.uid, user.name, user.lastName, user.email)
                .onSuccess {
                    if (_uiState.value.myTeams.size > 1) {
                        userRepository.addCoins(user.uid, -50, "Create extra team")
                    }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(error = error.message) }
                }
        }
    }

    fun joinTeam(team: Team) {
        val user = _uiState.value.currentUser ?: return

        // If the user has a pending invitation for this team, accept it (joins + cleans request doc)
        val hasInvitation = _uiState.value.teamInvitations.any { it.id == team.id }
        if (hasInvitation) {
            acceptTeamInvitation(team)
            return
        }

        if (_uiState.value.myTeams.isNotEmpty() && user.coins < 10) {
            _uiState.update { it.copy(error = "Joining more than one team costs 10 coins") }
            return
        }

        viewModelScope.launch {
            teamRepository.joinTeam(team.id, user.uid, user.name, user.lastName, user.email)
                .onSuccess {
                    if (_uiState.value.myTeams.size > 1) {
                        userRepository.addCoins(user.uid, -10, "Join extra team")
                    }
                }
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

    fun inviteUserToTeam(teamId: String, userProfile: org.sergiomc.chess.domain.model.UserProfile) {
        val creator = _uiState.value.currentUser ?: return
        viewModelScope.launch {
            teamRepository.inviteUserToTeam(teamId, userProfile.uid, userProfile.name, userProfile.lastName, userProfile.email, creator.uid)
                .onSuccess {
                    _uiState.update { it.copy(error = if (it.language == AppLanguage.Spanish) "Invitación enviada" else "Invitation sent") }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(error = error.message) }
                }
        }
    }

    fun cancelSentInvitation(teamId: String, userId: String) {
        viewModelScope.launch {
            teamRepository.cancelInvitation(teamId, userId)
                .onFailure { error ->
                    _uiState.update { it.copy(error = error.message) }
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

    fun setTeacher(teacherEmail: String, onResult: (Boolean, String?) -> Unit) {
        val uid = _uiState.value.currentUser?.uid ?: return
        viewModelScope.launch {
            if (teacherEmail.isBlank()) {
                onResult(false, "Debes buscar al profesor primero.")
                return@launch
            }
            userRepository.getUserByEmail(teacherEmail)
                .onSuccess { user ->
                    if (user == null) {
                        onResult(false, "El profesor no existe.")
                    } else {
                        userRepository.setTeacher(uid, teacherEmail)
                            .onSuccess {
                                onResult(true, "Profesor actualizado correctamente")
                            }
                            .onFailure { error ->
                                onResult(false, error.message)
                            }
                    }
                }
                .onFailure { error ->
                    onResult(false, error.message)
                }
        }
    }

    fun findTeacher(email: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            userRepository.getUserByEmail(email)
                .onSuccess { user ->
                    if (user != null) {
                        onResult(true, "Profesor encontrado: ${user.displayName}")
                    } else {
                        onResult(false, "No se encontró ningún usuario con ese email.")
                    }
                }
                .onFailure { error ->
                    onResult(false, error.message)
                }
        }
    }

    fun updateCoins(uid: String, coins: Int) {
        viewModelScope.launch {
            userRepository.updateCoins(uid, coins, "Admin Adjustment")
                .onFailure { error ->
                    _uiState.update { it.copy(error = error.message) }
                }
        }
    }

    fun addCoins(amount: Int) {
        val user = _uiState.value.currentUser ?: return
        viewModelScope.launch {
            userRepository.addCoins(user.uid, amount, "Purchase/Ad Reward")
                .onFailure { error ->
                    _uiState.update { it.copy(error = error.message) }
                }
        }
    }

    fun addCoinsToUser(uid: String, amount: Int = 100) {
        viewModelScope.launch {
            userRepository.addCoins(uid, amount, "Admin Add Coins")
                .onFailure { error ->
                    _uiState.update { it.copy(error = error.message) }
                }
        }
    }

    fun updateLastLogin(uid: String) {
        viewModelScope.launch {
            val now = Date()
            userRepository.updateLastLogin(uid, now)
            checkAppVersion(trigger = "manual_last_login_update")
        }
    }

    private fun checkAppVersion(trigger: String) {
        viewModelScope.launch {
            val currentVersion = versionCheckService.getCurrentVersion()
            Log.d(TAG, "checkAppVersion(trigger=$trigger): checking currentVersion=$currentVersion")
            val result = versionCheckService.checkVersion()
            when (result) {
                is VersionCheckService.VersionCheckResult.UpdateRequired -> {
                    Log.w(
                        TAG,
                        "Forced update required: trigger=$trigger, user=${_uiState.value.currentUser?.uid ?: "unknown"}, installedVersion=$currentVersion, minimumVersion=${result.minimumVersion}"
                    )
                    _uiState.update {
                        it.copy(
                            isUpdateRequired = true,
                            minimumRequiredVersion = result.minimumVersion
                        )
                    }
                }
                is VersionCheckService.VersionCheckResult.UpToDate -> {
                    Log.d(TAG, "checkAppVersion(trigger=$trigger): up to date for currentVersion=$currentVersion")
                    _uiState.update {
                        it.copy(
                            isUpdateRequired = false,
                            minimumRequiredVersion = null
                        )
                    }
                }
                is VersionCheckService.VersionCheckResult.Error -> {
                    Log.e(TAG, "checkAppVersion(trigger=$trigger): error=${result.message}")
                }
            }
        }
    }

    fun openPlayStore() {
        versionCheckService.openPlayStore()
    }

    /** Called from MainActivity.onResume to force the daily check even if the Firestore
     *  listener hasn't emitted a new event (e.g. app comes back from background). */
    fun checkDailySession() {
        val user = _uiState.value.currentUser ?: return
        val now = Date()
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now)
        if (lastCheckedDay == todayStr) return          // already checked today in this process
        lastCheckedDay = todayStr
        Log.d(TAG, "checkDailySession: day=$todayStr, user=${user.uid}")
        viewModelScope.launch {
            if (shouldUpdateLastLogin(user.lastLogin, now)) {
                Log.d(TAG, "checkDailySession: updating lastLogin for ${user.uid}")
                userRepository.updateLastLogin(user.uid, now)
                    .onFailure { e -> Log.e(TAG, "checkDailySession updateLastLogin failed: ${e.message}") }
            }
            if (user.appVersion != currentAppVersion) {
                Log.d(TAG, "checkDailySession: updating appVersion for ${user.uid}: ${user.appVersion} -> $currentAppVersion")
                userRepository.updateAppVersion(user.uid, currentAppVersion)
                    .onFailure { e -> Log.e(TAG, "checkDailySession updateAppVersion failed: ${e.message}") }
            }
            checkAppVersion(trigger = "resume_session_check")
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

    fun loginWithGoogle(idToken: String) {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            userRepository.loginWithGoogle(idToken)
                .onSuccess {
                    Log.d(TAG, "loginWithGoogle(): success")
                    checkAppVersion(trigger = "google_login_success")
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isLoading = false, error = error.message) }
                }
        }
    }

    fun login(email: String, password: String) {
        val trimmedEmail = email.trim()
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            userRepository.login(trimmedEmail, password)
                .onSuccess {
                    Log.d(TAG, "login(): success for email=$trimmedEmail; forcing version check")
                    pendingVerificationPassword = null
                    checkAppVersion(trigger = "login_success")
                }
                .onFailure { error ->
                    when (error.message) {
                        "INVALID_CREDENTIALS" ->
                            _uiState.update { it.copy(isLoading = false, passwordResetEmail = email) }
                        "EMAIL_NOT_VERIFIED" -> {
                            pendingVerificationPassword = password
                            _uiState.update { it.copy(isLoading = false, emailNotVerified = email) }
                        }
                        else ->
                            _uiState.update { it.copy(isLoading = false, error = error.message) }
                    }
                }
        }
    }

    fun dismissEmailNotVerifiedDialog() {
        pendingVerificationPassword = null
        _uiState.update { it.copy(emailNotVerified = null) }
    }

    fun resendVerificationEmail() {
        val email = _uiState.value.emailNotVerified ?: return
        val password = pendingVerificationPassword ?: return
        val lang = _uiState.value.language
        viewModelScope.launch {
            userRepository.resendVerificationEmail(email, password)
                .onSuccess {
                    pendingVerificationPassword = null
                    _uiState.update { it.copy(
                        emailNotVerified = null,
                        error = UiText.verificationEmailSent(lang)
                    ) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(emailNotVerified = null, error = err.message) }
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
        val trimmedEmail = email.trim()
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            userRepository.register(trimmedEmail, password, name, lastName)
                .onSuccess {
                    settingsRepository.saveLanguageForUser(trimmedEmail, language)
                    settingsRepository.saveLanguage(language)
                    _uiState.update { it.copy(
                        isLoading = false,
                        language = language,
                        registerSuccess = UiText.registerSuccess(language)
                    ) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isLoading = false, error = error.message) }
                }
        }
    }

    fun clearRegisterSuccess() {
        _uiState.update { it.copy(registerSuccess = null) }
    }

    fun logout() {
        viewModelScope.launch {
            val user = _uiState.value.currentUser
            if (user != null) {
                settingsRepository.addSavedAccount(user.email)
            }
            userRepository.logout()
            // Clear temporary premium on logout as requested by the requirement
            settingsRepository.saveTempPremiumUnlock(0)
            _uiState.update { it.copy(isTempPremiumActive = false, tempPremiumExpiryMs = 0) }
        }
    }

    fun switchAccount(email: String) {
        viewModelScope.launch {
            val currentUser = _uiState.value.currentUser
            if (currentUser != null) {
                settingsRepository.addSavedAccount(currentUser.email)
            }
            userRepository.logout()
            _uiState.update { it.copy(currentUser = null, pendingLoginEmail = email) }
        }
    }

    fun clearPendingLoginEmail() {
        _uiState.update { it.copy(pendingLoginEmail = null) }
    }

    fun updateProfileAndTeacher(name: String, lastName: String, language: AppLanguage, teacherEmail: String?) {
        _uiState.update { it.copy(isUpdatingUser = true, error = null) }
        viewModelScope.launch {
            val uid = _uiState.value.currentUser?.uid ?: return@launch
            
            // 1. Update Profile
            val profileResult = userRepository.updateProfile(name, lastName, language.code)
            
            // 2. Update Teacher if provided
            val teacherResult = if (!teacherEmail.isNullOrBlank()) {
                userRepository.setTeacher(uid, teacherEmail)
            } else {
                Result.success(Unit)
            }

            if (profileResult.isSuccess && teacherResult.isSuccess) {
                settingsRepository.saveLanguage(language)
                _uiState.update { it.copy(language = language, isUpdatingUser = false, error = "Profile updated successfully") }
            } else {
                val errorMsg = profileResult.exceptionOrNull()?.message ?: teacherResult.exceptionOrNull()?.message ?: "Unknown error"
                _uiState.update { it.copy(isUpdatingUser = false, error = errorMsg) }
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

    fun subtractCoins(amount: Int, concept: String = "Action Cost", onAccounted: () -> Unit = {}) {
        val user = _uiState.value.currentUser ?: return
        if (user.coins >= amount) {
            viewModelScope.launch {
                userRepository.addCoins(user.uid, -amount, concept)
                onAccounted()
            }
        }
    }

    fun createGame(name: String, team: String, voteDurationSec: Int, botTeam: String?, botLevel: Int? = null, restrictedTeamId: String? = null, selectionMode: MoveSelectionMode = MoveSelectionMode.RANDOM, maxMovesPerPlayer: Int = 1, noTimeLimit: Boolean = false, blindMode: Boolean = false) {
        val user = _uiState.value.currentUser ?: return
        Log.d(TAG, "createGame(): name=$name team=$team voteDurationSec=$voteDurationSec botTeam=$botTeam botLevel=$botLevel restrictedTeamId=$restrictedTeamId selectionMode=$selectionMode maxMovesPerPlayer=$maxMovesPerPlayer noTimeLimit=$noTimeLimit blindMode=$blindMode")
        val isBotGame = botTeam != null
        val cost = if (isBotGame) 50 else 20

        if (user.coins < cost) {
            Log.w(TAG, "createGame failed: Insufficient coins. Required: $cost, Actual: ${user.coins}")
            _uiState.update { it.copy(error = "Insufficient coins (Need $cost)") }
            return
        }

        _uiState.update { it.copy(isCreatingGame = true, error = null) }
        viewModelScope.launch {
            chessRepository.createGame(name, team, voteDurationSec, botTeam, botLevel, restrictedTeamId, selectionMode, maxMovesPerPlayer, noTimeLimit, blindMode)
                .onSuccess { response ->
                    Log.d(TAG, "createGame(): success, gameId=${response.gameId}")
                    userRepository.addCoins(user.uid, -cost, "Create Game: $name")
                    _uiState.update { it.copy(isCreatingGame = false) }
                    _events.emit(MainEvent.NavigateToGame(response.gameId, response.gameCode, team))
                }
                .onFailure { error -> 
                    Log.e(TAG, "createGame(): failed", error)
                    _uiState.update { it.copy(isCreatingGame = false, error = error.message) } 
                }
        }
    }

    fun joinGame(gameCode: String, team: String) {
        val user = _uiState.value.currentUser ?: return
        if (user.coins < 5) {
            _uiState.update { it.copy(error = "Not enough coins to join a game (5 needed)") }
            return
        }

        _uiState.update { it.copy(isJoiningGame = true, error = null) }
        viewModelScope.launch {
            chessRepository.joinGame(gameCode, team)
                .onSuccess { response ->
                    userRepository.addCoins(user.uid, -5, "Join Game: $gameCode")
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

    suspend fun getGameMembers(gameId: String): List<org.sergiomc.chess.domain.model.GameMemberItem> =
        chessRepository.getGameMembers(gameId).getOrElse { emptyList() }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun activateTempPremium() {
        val expiryMs = System.currentTimeMillis() + 60 * 60 * 1000L // 1 hour
        settingsRepository.saveTempPremiumUnlock(expiryMs)
        _uiState.update { it.copy(isTempPremiumActive = true, tempPremiumExpiryMs = expiryMs) }
    }

    fun getSavedGuessGame() = settingsRepository.getSavedGuessGame()

    fun getSavedAccounts() = settingsRepository.getSavedAccounts()

    fun clearSavedGuessGame() = settingsRepository.clearSavedGuessGame()

    fun getAllSavedGuessGames() = settingsRepository.getAllSavedGuessGames()

    fun getAllPlayedGameIds() = settingsRepository.getAllPlayedGameIds()

    fun loadGuessResult(gameTitle: String) {
        if (gameTitle.isBlank()) {
            _uiState.update { it.copy(selectedGuessResult = null) }
            return
        }
        val uid = _uiState.value.currentUser?.uid ?: return
        viewModelScope.launch {
            userRepository.getGuessResult(uid, gameTitle)
                .onSuccess { result -> _uiState.update { it.copy(selectedGuessResult = result) } }
                .onFailure { _uiState.update { it.copy(selectedGuessResult = null) } }
        }
    }

    fun loadAllGuessResultIds() {
        val uid = _uiState.value.currentUser?.uid ?: return
        viewModelScope.launch {
            userRepository.getAllGuessResultIds(uid)
                .onSuccess { ids -> _uiState.update { it.copy(allPlayedGuessGameIds = ids) } }
        }
    }

    fun purchaseCoins(activity: android.app.Activity, pack: String) {
        val productId = when(pack) {
            "1000" -> "coins_1000"
            "15000" -> "coins_15000"
            "100000" -> "coins_100000"
            else -> return
        }
        billingManager.launchPurchaseFlow(activity, productId)
    }

    fun watchAdForCoins(activity: android.app.Activity) {
        org.sergiomc.chess.ads.AdManager.showRewardedAd(
            activity,
            onRewarded = {
                addCoins(50)
            },
            onNotAvailable = {
                _uiState.update { it.copy(error = "Ad not ready yet, try again later") }
            }
        )
    }

    fun setSelectedPositionCategory(category: String) {
        _uiState.update { it.copy(selectedPositionCategory = category) }
    }

    fun setSelectedPositionSubcategory(subcategory: String) {
        _uiState.update { it.copy(selectedPositionSubcategory = subcategory) }
    }

    fun setSelectedPositionId(positionId: String?) {
        _uiState.update { it.copy(selectedPositionId = positionId) }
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
    val sentInvitations: List<org.sergiomc.chess.domain.model.TeamInvitationSent> = emptyList(),
    val isLoading: Boolean = false,
    val isUpdateRequired: Boolean = false,
    val minimumRequiredVersion: String? = null,
    val isCreatingGame: Boolean = false,
    val isJoiningGame: Boolean = false,
    val isUpdatingUser: Boolean = false,
    val isChangingPassword: Boolean = false,
    val isDeletingGame: Boolean = false,
    val isTempPremiumActive: Boolean = false,
    val tempPremiumExpiryMs: Long = 0L,
    val error: String? = null,
    val registerSuccess: String? = null,
    val emailNotVerified: String? = null,
    val passwordResetEmail: String? = null,
    val pendingLoginEmail: String? = null, // Added this
    val allUsers: List<UserProfile> = emptyList(),
    val selectedGuessResult: GuessResult? = null,
    val allPlayedGuessGameIds: Set<String> = emptySet(),
    val positions: List<ChessPosition> = emptyList(),
    val isLoadingPositions: Boolean = true,
    val positionResults: Map<String, PositionResult> = emptyMap(),
    val selectedPositionCategory: String = "",
    val selectedPositionSubcategory: String = "",
    val selectedPositionId: String? = null
)

sealed class MainEvent {
    data class NavigateToGame(val gameId: String, val gameCode: String?, val team: String) : MainEvent()
}
