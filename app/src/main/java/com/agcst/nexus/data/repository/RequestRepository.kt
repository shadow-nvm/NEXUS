package com.agcst.nexus.data.repository

import com.agcst.nexus.core.DataResult
import com.agcst.nexus.data.model.RequestStatus
import com.agcst.nexus.data.model.SupportRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.tasks.await

class RequestRepository(
    private val firestoreProvider: () -> FirebaseFirestore = { FirebaseFirestore.getInstance() },
) {

    private fun collection() = firestoreProvider().collection(COLLECTION_REQUESTS)

    fun requestsFlow(limit: Long = 150): Flow<DataResult<List<SupportRequest>>> = callbackFlow {
        val query = collection()
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit)
        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(DataResult.Failure(error.message ?: "Alerts could not be loaded", error))
                return@addSnapshotListener
            }
            val items = snapshot?.documents
                ?.mapNotNull { document ->
                    document.data?.let { SupportRequest.fromMap(document.id, it) }
                }
                .orEmpty()
            trySend(DataResult.Success(items))
        }
        awaitClose { registration.remove() }
    }.conflate()

    suspend fun create(request: SupportRequest): DataResult<String> = try {
        val document = collection().document()
        val withId = request.copy(id = document.id)
        document.set(withId.toMap()).await()
        DataResult.Success(withId.id)
    } catch (throwable: Throwable) {
        DataResult.Failure(throwable.message ?: "Alert could not be posted", throwable)
    }

    fun newRequestId(): String = collection().document().id

    /**
     * Adds a report once per user. Returns true when the report was added, false when the
     * user had already reported it.
     */
    suspend fun report(id: String, uid: String): DataResult<Boolean> = try {
        val firestore = firestoreProvider()
        val reference = collection().document(id)
        val added = firestore.runTransaction { transaction ->
            val snapshot = transaction.get(reference)
            val reportedBy = (snapshot.get("reportedBy") as? List<*>)
                ?.mapNotNull { it as? String }
                .orEmpty()
            if (reportedBy.contains(uid)) {
                false
            } else {
                val count = (snapshot.getLong("reportCount") ?: 0L) + 1L
                transaction.update(
                    reference,
                    mapOf(
                        "reportCount" to count,
                        "reportedBy" to (reportedBy + uid),
                    ),
                )
                true
            }
        }.await()
        DataResult.Success(added)
    } catch (throwable: Throwable) {
        DataResult.Failure(throwable.message ?: "Alert could not be reported", throwable)
    }

    suspend fun delete(id: String): DataResult<Unit> = try {
        collection().document(id).delete().await()
        DataResult.Success(Unit)
    } catch (throwable: Throwable) {
        DataResult.Failure(throwable.message ?: "Alert could not be deleted", throwable)
    }

    suspend fun updateStatus(id: String, status: RequestStatus): DataResult<Unit> = try {
        collection().document(id).update("status", status.name).await()
        DataResult.Success(Unit)
    } catch (throwable: Throwable) {
        DataResult.Failure(throwable.message ?: "Status could not be updated", throwable)
    }

    companion object {
        const val COLLECTION_REQUESTS = "support_requests"
    }
}
