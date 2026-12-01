package com.agcst.nexus.data.repository

import com.agcst.nexus.core.DataResult
import com.agcst.nexus.data.model.RegistrationForm
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.tasks.await

class AuthRepository(
    private val authProvider: () -> FirebaseAuth = { FirebaseAuth.getInstance() },
    private val firestoreProvider: () -> FirebaseFirestore = { FirebaseFirestore.getInstance() },
) {

    private val auth: FirebaseAuth? by lazy {
        runCatching { authProvider() }.getOrNull()
    }

    val isAvailable: Boolean
        get() = auth != null

    val currentUser: FirebaseUser?
        get() = auth?.currentUser

    fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
        val firebaseAuth = auth
        if (firebaseAuth == null) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        firebaseAuth.addAuthStateListener(listener)
        awaitClose { firebaseAuth.removeAuthStateListener(listener) }
    }.conflate()

    suspend fun signIn(email: String, password: String): DataResult<FirebaseUser> {
        val firebaseAuth = auth
            ?: return DataResult.Failure("Firebase is not configured for this build.")
        return try {
            val user = firebaseAuth.signInWithEmailAndPassword(email.trim(), password).await().user
                ?: return DataResult.Failure("Sign in did not return an account.")
            DataResult.Success(user)
        } catch (throwable: Throwable) {
            DataResult.Failure(throwable.message ?: "Sign in failed", throwable)
        }
    }

    suspend fun register(form: RegistrationForm): DataResult<FirebaseUser> {
        val firebaseAuth = auth
            ?: return DataResult.Failure("Firebase is not configured for this build.")
        return try {
            val created = firebaseAuth
                .createUserWithEmailAndPassword(form.email.trim(), form.password)
                .await()
            val user = created.user
                ?: return DataResult.Failure("Registration did not return an account.")

            runCatching {
                user.updateProfile(
                    UserProfileChangeRequest.Builder()
                        .setDisplayName(form.name.trim())
                        .build(),
                ).await()
            }

            val profile = form.toProfile(user.uid)
            // A profile write failure should not invalidate a successfully created account.
            // ensureProfile() repairs it on the next launch.
            runCatching {
                firestoreProvider().collection(COLLECTION_USERS)
                    .document(user.uid)
                    .set(profile.toMap())
                    .await()
            }

            runCatching { user.sendEmailVerification().await() }
            DataResult.Success(user)
        } catch (throwable: Throwable) {
            DataResult.Failure(throwable.message ?: "Registration failed", throwable)
        }
    }

    suspend fun resetPassword(email: String): DataResult<Unit> {
        val firebaseAuth = auth
            ?: return DataResult.Failure("Firebase is not configured for this build.")
        return try {
            firebaseAuth.sendPasswordResetEmail(email.trim()).await()
            DataResult.Success(Unit)
        } catch (throwable: Throwable) {
            DataResult.Failure(throwable.message ?: "Reset failed", throwable)
        }
    }

    suspend fun sendVerificationEmail(): DataResult<Unit> {
        val user = auth?.currentUser
            ?: return DataResult.Failure("No signed-in account.")
        return try {
            user.sendEmailVerification().await()
            DataResult.Success(Unit)
        } catch (throwable: Throwable) {
            DataResult.Failure(throwable.message ?: "Could not send email", throwable)
        }
    }

    suspend fun refreshVerification(): Boolean {
        val user = auth?.currentUser ?: return false
        return try {
            user.reload().await()
            auth?.currentUser?.isEmailVerified == true
        } catch (_: Throwable) {
            false
        }
    }

    fun signOut() {
        runCatching { auth?.signOut() }
    }

    companion object {
        const val COLLECTION_USERS = "users"
    }
}
