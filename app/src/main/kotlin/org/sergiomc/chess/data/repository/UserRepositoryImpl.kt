package org.sergiomc.chess.data.repository

import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import org.sergiomc.chess.domain.model.CoinMovement
import org.sergiomc.chess.domain.model.GuessResult
import org.sergiomc.chess.domain.model.PositionResult
import org.sergiomc.chess.domain.model.UserProfile
import org.sergiomc.chess.domain.repository.UserRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : UserRepository {

    private fun parseCoinMovements(raw: Any?): List<CoinMovement> {
        val items = raw as? List<*> ?: return emptyList()
        return items.mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            val balanceAfter = (m["balanceAfter"] as? Long)?.toInt() ?: 0
            val amount = (m["amount"] as? Long)?.toInt() ?: 0
            val balanceBefore = (m["balanceBefore"] as? Long)?.toInt() ?: (balanceAfter - amount)
            CoinMovement(
                id = m["id"] as? String ?: "",
                amount = amount,
                balanceBefore = balanceBefore,
                balanceAfter = balanceAfter,
                concept = m["concept"] as? String ?: "",
                timestamp = m["timestamp"] as? Long ?: 0L
            )
        }
    }

    override fun getCurrentUser(): Flow<UserProfile?> = callbackFlow {
        var snapshotListener: com.google.firebase.firestore.ListenerRegistration? = null
        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            snapshotListener?.remove()
            val isGoogleUser = user?.providerData?.any { it.providerId == "google.com" } == true
            if (user == null || (!user.isAnonymous && !user.isEmailVerified && !isGoogleUser)) {
                trySend(null)
            } else {
                snapshotListener = firestore.collection("users").document(user.uid)
                    .addSnapshotListener { snap, error ->
                        if (error != null) {
                            trySend(UserProfile(user.uid, user.email ?: "", "", "", 0))
                            return@addSnapshotListener
                        }
                        if (snap != null && snap.exists()) {
                            trySend(
                                UserProfile(
                                    uid = user.uid,
                                    email = user.email ?: snap.getString("email").orEmpty(),
                                    name = snap.getString("name").orEmpty(),
                                    lastName = snap.getString("lastName").orEmpty(),
                                    coins = snap.getLong("coins")?.toInt() ?: 0,
                                    isCreator = snap.getBoolean("isCreator") ?: false,
                                    isEloVisible = snap.getBoolean("isEloVisible") ?: false,
                                    knowQuestions = snap.getBoolean("knowQuestions") ?: false,
                                    answerQuestions = snap.getBoolean("answerQuestions") ?: false,
                                    lastLogin = snap.getDate("lastLogin"),
                                    creationDate = snap.getDate("creationDate"),
                                    appVersion = snap.getString("appVersion"),
                                    coinMovements = parseCoinMovements(snap.get("coinMovements")),
                                    verified = snap.getBoolean("verified") ?: false,
                                    teacherUid = snap.getString("teacherUid")
                                )
                            )
                        } else {
                            trySend(UserProfile(user.uid, user.email ?: "", "", "", 0))
                        }
                    }
            }
        }
        auth.addAuthStateListener(authListener)
        awaitClose {
            auth.removeAuthStateListener(authListener)
            snapshotListener?.remove()
        }
    }

    override suspend fun login(email: String, password: String): Result<UserProfile> = runCatching {
        try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            val user = result.user ?: throw Exception("Login failed")
            user.reload().await()
            if (!user.isAnonymous && !user.isEmailVerified) {
                runCatching { user.sendEmailVerification().await() }
                auth.signOut()
                throw Exception("EMAIL_NOT_VERIFIED")
            }
            ensureUserProfileExists(user)
        } catch (_: FirebaseAuthInvalidCredentialsException) {
            throw Exception("INVALID_CREDENTIALS")
        }
    }

    override suspend fun register(email: String, password: String, name: String, lastName: String): Result<UserProfile> = runCatching {
        val result = auth.createUserWithEmailAndPassword(email, password).await()
        val user = result.user ?: throw Exception("Registration failed")

        val trimmedName = name.trim()
        val trimmedLastName = lastName.trim()
        val displayName = listOf(trimmedName, trimmedLastName)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { email.substringBefore("@") }

        user.updateProfile(
            UserProfileChangeRequest.Builder()
                .setDisplayName(displayName)
                .build()
        ).await()

        // Crear documento en Firestore durante el registro para que el perfil
        // exista aunque el primer login falle o nunca se complete.
        // verified=false hasta que el usuario verifique su email y haga login.
        val now = java.util.Date()
        runCatching {
            firestore.collection("users").document(user.uid).set(
                mapOf(
                    "email" to email,
                    "name" to trimmedName,
                    "lastName" to trimmedLastName,
                    "coins" to 100,
                    "creationDate" to now,
                    "lastLogin" to now,
                    "verified" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        user.sendEmailVerification().await()
        auth.signOut()

        UserProfile(
            uid = user.uid,
            email = email,
            name = trimmedName,
            lastName = trimmedLastName
        )
    }

    private suspend fun ensureUserProfileExists(user: FirebaseUser): UserProfile {
        val ref = firestore.collection("users").document(user.uid)
        val snap = ref.get().await()
        val now = java.util.Date()
        if (snap.exists()) {
            // El doc ya existe (creado en el registro). Solo marcamos verificado y actualizamos lastLogin.
            ref.update(
                mapOf(
                    "verified" to true,
                    "lastLogin" to now
                )
            ).await()
        } else {
            // Fallback: usuarios antiguos que no tienen doc todavía (creado antes de este cambio).
            val displayName = user.displayName.orEmpty().trim()
            val name = displayName.substringBefore(" ").ifBlank { user.email?.substringBefore("@").orEmpty() }
            val lastName = displayName.substringAfter(" ", "").trim()

            ref.set(
                mapOf(
                    "email" to (user.email ?: ""),
                    "name" to name,
                    "lastName" to lastName,
                    "coins" to 0,
                    "lastLogin" to now,
                    "creationDate" to now,
                    "verified" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        return loadProfile(user.uid).getOrThrow()
    }

    override suspend fun loginAnonymously(): Result<UserProfile> = runCatching {
        val result = auth.signInAnonymously().await()
        val user = result.user ?: throw Exception("Anonymous login failed")
        UserProfile(user.uid, "anonymous@votechess.com", "Anonymous", "", 0)
    }

    override suspend fun loginWithGoogle(idToken: String): Result<UserProfile> = runCatching {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        val result = auth.signInWithCredential(credential).await()
        val user = result.user ?: throw Exception("Google login failed")
        ensureGoogleUserProfileExists(user)
    }

    private suspend fun ensureGoogleUserProfileExists(user: FirebaseUser): UserProfile {
        val ref = firestore.collection("users").document(user.uid)
        val snap = ref.get().await()
        val now = java.util.Date()
        val displayName = user.displayName.orEmpty().trim()
        // Google display name is usually "Nombre Apellido"
        val nameParts = displayName.split(" ", limit = 2)
        val name = nameParts.getOrNull(0)?.ifBlank { user.email?.substringBefore("@").orEmpty() } ?: ""
        val lastName = nameParts.getOrNull(1).orEmpty().trim()

        if (snap.exists()) {
            // User already exists: refresh lastLogin and mark verified; preserve existing name/lastName
            ref.update(
                mapOf(
                    "verified" to true,
                    "lastLogin" to now,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            // First Google login: create profile with data from Google account
            ref.set(
                mapOf(
                    "email" to (user.email ?: ""),
                    "name" to name,
                    "lastName" to lastName,
                    "coins" to 100,
                    "lastLogin" to now,
                    "creationDate" to now,
                    "verified" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        return loadProfile(user.uid).getOrThrow()
    }

    override suspend fun logout() {
        auth.signOut()
    }

    override suspend fun updateProfile(name: String, lastName: String, language: String): Result<Unit> = runCatching {
        val user = auth.currentUser ?: throw Exception("No user logged in")
        
        firestore.collection("users").document(user.uid)
            .update(mapOf(
                "name" to name.trim(),
                "lastName" to lastName.trim(),
                "language" to language,
                "email" to (user.email ?: ""),
                "updatedAt" to FieldValue.serverTimestamp()
            )).await()
            
        val displayName = listOf(name.trim(), lastName.trim())
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { user.email ?: "" }
            
        user.updateProfile(UserProfileChangeRequest.Builder()
            .setDisplayName(displayName)
            .build()).await()
    }

    override suspend fun changePassword(oldPassword: String, newPassword: String): Result<Unit> = runCatching {
        val user = auth.currentUser ?: throw Exception("No user logged in")
        val email = user.email ?: throw Exception("User email not found")
        
        val credential = EmailAuthProvider.getCredential(email, oldPassword)
        user.reauthenticate(credential).await()
        user.updatePassword(newPassword).await()
    }

    override suspend fun loadProfile(uid: String): Result<UserProfile> = runCatching {
        val snap = firestore.collection("users").document(uid).get().await()
        val user = auth.currentUser
        UserProfile(
            uid = uid,
            email = user?.email ?: snap.getString("email").orEmpty(),
            name = snap.getString("name").orEmpty(),
            lastName = snap.getString("lastName").orEmpty(),
            coins = snap.getLong("coins")?.toInt() ?: 0,
            isCreator = snap.getBoolean("isCreator") ?: false,
            knowQuestions = snap.getBoolean("knowQuestions") ?: false,
            answerQuestions = snap.getBoolean("answerQuestions") ?: false,
            lastLogin = snap.getDate("lastLogin"),
            creationDate = snap.getDate("creationDate"),
            appVersion = snap.getString("appVersion"),
            coinMovements = parseCoinMovements(snap.get("coinMovements")),
            verified = snap.getBoolean("verified") ?: false,
            teacherUid = snap.getString("teacherUid")
        )
    }

    override suspend fun getUserByEmail(email: String): Result<UserProfile?> = runCatching {
        val snapshot = firestore.collection("users")
            .whereEqualTo("email", email)
            .limit(1)
            .get()
            .await()
        
        if (snapshot.isEmpty) return@runCatching null
        
        val doc = snapshot.documents[0]
        UserProfile(
            uid = doc.id,
            email = doc.getString("email").orEmpty(),
            name = doc.getString("name").orEmpty(),
            lastName = doc.getString("lastName").orEmpty(),
            coins = doc.getLong("coins")?.toInt() ?: 0,
            isCreator = doc.getBoolean("isCreator") ?: false,
            knowQuestions = doc.getBoolean("knowQuestions") ?: false,
            answerQuestions = doc.getBoolean("answerQuestions") ?: false,
            lastLogin = doc.getDate("lastLogin"),
            creationDate = doc.getDate("creationDate"),
            appVersion = doc.getString("appVersion"),
            coinMovements = parseCoinMovements(doc.get("coinMovements")),
            verified = doc.getBoolean("verified") ?: false,
            teacherUid = doc.getString("teacherUid")
        )
    }

    override suspend fun updateCoins(uid: String, coins: Int, concept: String): Result<Unit> = runCatching {
        firestore.runTransaction { transaction ->
            val ref = firestore.collection("users").document(uid)
            val snap = transaction.get(ref)
            val oldCoins = snap.getLong("coins")?.toInt() ?: 0
            val diff = coins - oldCoins
            val movement = mapOf(
                "id" to java.util.UUID.randomUUID().toString(),
                "amount" to diff,
                "balanceBefore" to oldCoins,
                "balanceAfter" to coins,
                "concept" to concept,
                "timestamp" to System.currentTimeMillis()
            )
            transaction.update(ref, "coins", coins)
            transaction.update(ref, "coinMovements", FieldValue.arrayUnion(movement))
        }.await()
    }

    override suspend fun addCoins(uid: String, amount: Int, concept: String): Result<Unit> = runCatching {
        firestore.runTransaction { transaction ->
            val ref = firestore.collection("users").document(uid)
            val snap = transaction.get(ref)
            val oldCoins = snap.getLong("coins")?.toInt() ?: 0
            val newCoins = oldCoins + amount
            val movement = mapOf(
                "id" to java.util.UUID.randomUUID().toString(),
                "amount" to amount,
                "balanceBefore" to oldCoins,
                "balanceAfter" to newCoins,
                "concept" to concept,
                "timestamp" to System.currentTimeMillis()
            )
            transaction.update(ref, "coins", newCoins)
            transaction.update(ref, "coinMovements", FieldValue.arrayUnion(movement))
        }.await()
    }

    override suspend fun updateKnowQuestions(uid: String, knowQuestions: Boolean): Result<Unit> = runCatching {
        firestore.collection("users").document(uid).update("knowQuestions", knowQuestions).await()
    }

    override suspend fun updateAnswerQuestions(uid: String, answerQuestions: Boolean): Result<Unit> = runCatching {
        firestore.collection("users").document(uid).update("answerQuestions", answerQuestions).await()
    }

    override suspend fun updateLastLogin(uid: String, lastLogin: java.util.Date): Result<Unit> = runCatching {
        firestore.collection("users").document(uid).update("lastLogin", lastLogin).await()
    }

    override suspend fun updateAppVersion(uid: String, version: String): Result<Unit> = runCatching {
        firestore.collection("users").document(uid).update("appVersion", version).await()
    }

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> = runCatching {
        auth.sendPasswordResetEmail(email).await()
    }

    override suspend fun resendVerificationEmail(email: String, password: String): Result<Unit> = runCatching {
        // Necesitamos iniciar sesión temporalmente para poder enviar el correo de verificación.
        val result = auth.signInWithEmailAndPassword(email, password).await()
        val user = result.user ?: throw Exception("Login failed")
        user.sendEmailVerification().await()
        auth.signOut()
    }

    override fun getAllUsers(): Flow<List<UserProfile>> = callbackFlow {
        val subscription = firestore.collection("users")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("UserRepository", "Error fetching users: ${error.code}", error)
                    if (error.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        trySend(emptyList())
                    } else {
                        close(error)
                    }
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val users = snapshot.documents.map { doc ->
                        UserProfile(
                            uid = doc.id,
                            email = doc.getString("email").orEmpty(),
                            name = doc.getString("name").orEmpty(),
                            lastName = doc.getString("lastName").orEmpty(),
                            coins = doc.getLong("coins")?.toInt() ?: 0,
                            isCreator = doc.getBoolean("isCreator") ?: false,
                            isEloVisible = doc.getBoolean("isEloVisible") ?: false,
                            knowQuestions = doc.getBoolean("knowQuestions") ?: false,
                            answerQuestions = doc.getBoolean("answerQuestions") ?: false,
                            lastLogin = doc.getDate("lastLogin"),
                            creationDate = doc.getDate("creationDate"),
                            appVersion = doc.getString("appVersion"),
                            coinMovements = parseCoinMovements(doc.get("coinMovements")),
                            verified = doc.getBoolean("verified") ?: false
                        )
                    }
                    trySend(users)
                }
            }
        awaitClose { subscription.remove() }
    }

    override suspend fun saveGuessResult(uid: String, gameId: String, guessModeOption: String, correctCount: Int, totalMoves: Int): Result<Unit> = runCatching {
        val docId = gameId.replace("/", "_").take(500)
        val modeCapitalized = when (guessModeOption) {
            "white" -> "White"
            "black" -> "Black"
            else -> "Both"
        }
        val data = mapOf(
            "gameId" to gameId,
            "correct$modeCapitalized" to correctCount,
            "totalMoves$modeCapitalized" to totalMoves,
            "lastPlayedAt" to System.currentTimeMillis()
        )
        firestore.collection("users").document(uid)
            .collection("guessResults").document(docId)
            .set(data, SetOptions.merge())
            .await()
    }

    override suspend fun getAllGuessResultIds(uid: String): Result<Set<String>> = runCatching {
        val snaps = firestore.collection("users").document(uid)
            .collection("guessResults").get().await()
        snaps.documents.mapNotNull { it.getString("gameId") }.toSet()
    }

    override suspend fun getGuessResult(uid: String, gameId: String): Result<GuessResult?> = runCatching {
        val docId = gameId.replace("/", "_").take(500)
        val snap = firestore.collection("users").document(uid)
            .collection("guessResults").document(docId)
            .get().await()
        if (!snap.exists()) return@runCatching null
        GuessResult(
            gameId = snap.getString("gameId") ?: gameId,
            correctWhite = snap.getLong("correctWhite")?.toInt() ?: 0,
            correctBlack = snap.getLong("correctBlack")?.toInt() ?: 0,
            correctBoth = snap.getLong("correctBoth")?.toInt() ?: 0,
            totalMovesWhite = snap.getLong("totalMovesWhite")?.toInt() ?: 0,
            totalMovesBlack = snap.getLong("totalMovesBlack")?.toInt() ?: 0,
            totalMovesBoth = snap.getLong("totalMovesBoth")?.toInt() ?: 0,
            lastPlayedAt = snap.getLong("lastPlayedAt") ?: 0L
        )
    }

    override suspend fun savePositionResult(uid: String, result: PositionResult): Result<Unit> = runCatching {
        val ref = firestore.collection("users").document(uid)
            .collection("positionResults").document(result.positionId)
        val snap = ref.get().await()

        val shouldSave = if (!snap.exists()) {
            true // first time played
        } else {
            val prevResult = snap.getString("result") ?: ""
            val prevLevel = snap.getLong("botLevel")?.toInt() ?: 0
            val prevMoves = snap.getLong("moves")?.toInt() ?: Int.MAX_VALUE
            when {
                result.result == "win" && prevResult != "win" -> true            // first win (beats any loss/draw)
                result.result == "win" && prevResult == "win"
                        && result.botLevel > prevLevel -> true                   // win at higher level
                result.result == "win" && prevResult == "win"
                        && result.botLevel == prevLevel
                        && result.moves < prevMoves -> true                      // win in fewer moves (same level)
                else -> false
            }
        }

        if (shouldSave) {
            ref.set(mapOf(
                "positionId" to result.positionId,
                "result"     to result.result,
                "moves"      to result.moves,
                "botLevel"   to result.botLevel,
                "updatedAt"  to FieldValue.serverTimestamp()
            )).await()
        }
    }

    override fun getPositionResults(uid: String): Flow<List<PositionResult>> = callbackFlow {
        val subscription = firestore.collection("users").document(uid)
            .collection("positionResults")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val results = snapshot?.documents?.mapNotNull { doc ->
                    val posId = doc.getString("positionId") ?: return@mapNotNull null
                    PositionResult(
                        positionId = posId,
                        result     = doc.getString("result") ?: "",
                        moves      = doc.getLong("moves")?.toInt() ?: 0,
                        botLevel   = doc.getLong("botLevel")?.toInt() ?: 0
                    )
                } ?: emptyList()
                trySend(results)
            }
        awaitClose { subscription.remove() }
    }

    override suspend fun setTeacher(uid: String, teacherUid: String): Result<Unit> = runCatching {
        firestore.collection("users").document(uid).update("teacherUid", teacherUid).await()
    }
}
