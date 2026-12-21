package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.FirestorePage
import com.example.data.model.SupportMessage
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SupportRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before using Live Support.")

    fun observeSupportMessagesPage(
        userId: String,
        pageSize: Int = DEFAULT_PAGE_SIZE
    ): Flow<FirestorePage<SupportMessage>> = flow {
        val path = "users/$userId/supportMessages"
        emitAll(
            db.collection("users").document(userId).collection("supportMessages")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(pageSize.toLong())
                .snapshots()
                .map { snapshot ->
                    val chronological = snapshot.toObjects(
                        SupportMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(Long.MAX_VALUE / 2, 0) }
                    FirestorePage(
                        items = chronological,
                        lastVisible = snapshot.documents.lastOrNull(),
                        hasMore = snapshot.documents.size >= pageSize
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun loadMoreSupportMessages(
        userId: String,
        cursor: DocumentSnapshot,
        pageSize: Int = DEFAULT_PAGE_SIZE
    ): Result<FirestorePage<SupportMessage>> {
        val path = "users/$userId/supportMessages"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user support history query." }
            val snapshot = db.collection("users").document(userId).collection("supportMessages")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(cursor)
                .limit(pageSize.toLong())
                .get()
                .await()
            val chronological = snapshot.toObjects(
                SupportMessage::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedBy { it.createdAt ?: Timestamp(Long.MAX_VALUE / 2, 0) }
            Result.success(
                FirestorePage(
                    items = chronological,
                    lastVisible = snapshot.documents.lastOrNull(),
                    hasMore = snapshot.documents.size >= pageSize
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun addSupportMessage(
        role: String,
        text: String,
        topic: String? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/supportMessages"
        return try {
            val uid = requireUserId()
            require(role == "user" || role == "support") { "Invalid support message role: $role" }
            val cleanText = text.trim().take(4000)
            require(cleanText.isNotEmpty()) { "Support message cannot be blank." }
            val cleanTopic = topic?.trim()?.take(60)?.takeIf { it.isNotEmpty() }

            val docRef = db.collection("users").document(uid)
                .collection("supportMessages").document()
            docPath = docRef.path

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "role" to role,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (cleanTopic != null) {
                payload["topic"] = cleanTopic
            }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearSupportHistory(): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/supportMessages"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("supportMessages")
            path = colRef.path
            val snapshot = colRef.get().await()
            if (!snapshot.isEmpty) {
                snapshot.documents.chunked(BATCH_CHUNK_SIZE).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        const val DEFAULT_PAGE_SIZE = 40
        private const val BATCH_CHUNK_SIZE = 450
    }
}
