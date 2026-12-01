package com.agcst.nexus.data.repository

import com.agcst.nexus.core.DataResult
import com.agcst.nexus.data.model.UserProfile
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.tasks.await

class UserRepository(
    private val firestoreProvider: () -> FirebaseFirestore = { FirebaseFirestore.getInstance() },
) {

    private fun users() = firestoreProvider().collection(AuthRepository.COLLECTION_USERS)

    fun profileFlow(uid: String): Flow<DataResult<UserProfile?>> = callbackFlow {
        val registration = users().document(uid).addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(DataResult.Failure(error.message ?: "Profile load failed", error))
                return@addSnapshotListener
            }
            val profile = snapshot
                ?.takeIf { it.exists() }
                ?.let { UserProfile.fromMap(uid, it.data.orEmpty()) }
            trySend(DataResult.Success(profile))
        }
        awaitClose { registration.remove() }
    }.conflate()

    suspend fun getProfile(uid: String): DataResult<UserProfile?> = try {
        val snapshot = users().document(uid).get().await()
        val profile = if (snapshot.exists()) {
            UserProfile.fromMap(uid, snapshot.data.orEmpty())
        } else {
            null
        }
        DataResult.Success(profile)
    } catch (throwable: Throwable) {
        DataResult.Failure(throwable.message ?: "Profile load failed", throwable)
    }

    suspend fun saveProfile(profile: UserProfile): DataResult<Unit> = try {
        users().document(profile.uid)
            .set(profile.copy(updatedAt = System.currentTimeMillis()).toMap(), SetOptions.merge())
            .await()
        DataResult.Success(Unit)
    } catch (throwable: Throwable) {
        DataResult.Failure(throwable.message ?: "Profile save failed", throwable)
    }

    /** Repairs accounts created before the profile document existed. */
    suspend fun ensureProfile(user: FirebaseUser): DataResult<UserProfile> {
        val existing = getProfile(user.uid)
        // A failed read is not proof that the profile is missing. Creating defaults here
        // would write empty strings over real data once the offline write syncs.
        if (existing is DataResult.Failure) return existing
        val profile = (existing as DataResult.Success).data
        if (profile != null) return DataResult.Success(profile)

        val now = System.currentTimeMillis()
        val fallbackName = user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@").orEmpty()
        val created = UserProfile(
            uid = user.uid,
            name = fallbackName,
            email = user.email.orEmpty(),
            updatedAt = now,
            createdAt = now,
        )
        return when (val result = saveProfile(created)) {
            is DataResult.Success -> DataResult.Success(created)
            is DataResult.Failure -> result
        }
    }
}
