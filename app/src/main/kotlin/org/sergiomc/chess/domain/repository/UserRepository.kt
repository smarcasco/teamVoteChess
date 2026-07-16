package org.sergiomc.chess.domain.repository

import kotlinx.coroutines.flow.Flow
import org.sergiomc.chess.domain.model.GuessResult
import org.sergiomc.chess.domain.model.PositionResult
import org.sergiomc.chess.domain.model.UserProfile

import java.util.Date

interface UserRepository {
    fun getCurrentUser(): Flow<UserProfile?>
    suspend fun login(email: String, password: String): Result<UserProfile>
    suspend fun loginWithGoogle(idToken: String): Result<UserProfile>
    suspend fun register(email: String, password: String, name: String, lastName: String): Result<UserProfile>
    suspend fun loginAnonymously(): Result<UserProfile>
    suspend fun logout()
    suspend fun updateProfile(name: String, lastName: String, language: String): Result<Unit>
    suspend fun changePassword(oldPassword: String, newPassword: String): Result<Unit>
    suspend fun loadProfile(uid: String): Result<UserProfile>
    suspend fun getUserByEmail(email: String): Result<UserProfile?>
    suspend fun updateCoins(uid: String, coins: Int, concept: String): Result<Unit>
    suspend fun addCoins(uid: String, amount: Int, concept: String): Result<Unit>
    suspend fun updateKnowQuestions(uid: String, knowQuestions: Boolean): Result<Unit>
    suspend fun updateAnswerQuestions(uid: String, answerQuestions: Boolean): Result<Unit>
    suspend fun updateLastLogin(uid: String, lastLogin: Date): Result<Unit>
    suspend fun updateAppVersion(uid: String, version: String): Result<Unit>
    suspend fun sendPasswordResetEmail(email: String): Result<Unit>
    suspend fun resendVerificationEmail(email: String, password: String): Result<Unit>
    fun getAllUsers(): Flow<List<UserProfile>>
    suspend fun saveGuessResult(uid: String, gameId: String, guessModeOption: String, correctCount: Int, totalMoves: Int): Result<Unit>
    suspend fun getGuessResult(uid: String, gameId: String): Result<GuessResult?>
    suspend fun getAllGuessResultIds(uid: String): Result<Set<String>>
    suspend fun savePositionResult(uid: String, result: PositionResult): Result<Unit>
    fun getPositionResults(uid: String): Flow<List<PositionResult>>
    suspend fun setTeacher(uid: String, teacherEmail: String): Result<Unit>
}
