package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.CarListing
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.FirestorePage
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

class MessagingRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before messaging.")

    fun observeConversationsPage(
        userId: String,
        pageSize: Int = DEFAULT_CONVERSATIONS_PAGE_SIZE
    ): Flow<FirestorePage<Conversation>> = flow {
        val path = "conversations"
        emitAll(
            db.collection("conversations")
                .whereArrayContains("participantIds", userId)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(pageSize.toLong())
                .snapshots()
                .map { snapshot ->
                    val items = snapshot.toObjects(
                        Conversation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                    FirestorePage(
                        items = items,
                        lastVisible = snapshot.documents.lastOrNull(),
                        hasMore = snapshot.documents.size >= pageSize
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                }
        )
    }

    suspend fun loadMoreConversations(
        userId: String,
        cursor: DocumentSnapshot,
        pageSize: Int = DEFAULT_CONVERSATIONS_PAGE_SIZE
    ): Result<FirestorePage<Conversation>> {
        val path = "conversations"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user conversation query." }
            val snapshot = db.collection("conversations")
                .whereArrayContains("participantIds", userId)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .startAfter(cursor)
                .limit(pageSize.toLong())
                .get()
                .await()
            val items = snapshot.toObjects(
                Conversation::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(
                FirestorePage(
                    items = items,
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

    fun observeConversation(conversationId: String, userId: String): Flow<Conversation?> = flow {
        val path = "conversations/$conversationId"
        emitAll(
            db.collection("conversations").document(conversationId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            Conversation::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, userId)
                }
        )
    }

    fun observeMessagesPage(
        conversationId: String,
        userId: String,
        pageSize: Int = DEFAULT_MESSAGES_PAGE_SIZE
    ): Flow<FirestorePage<ChatMessage>> = flow {
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId)
                .collection("messages")
                .whereArrayContains("participantIds", userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(pageSize.toLong())
                .snapshots()
                .map { snapshot ->
                    val chronological = snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(Long.MAX_VALUE / 2, 0) }
                    FirestorePage(
                        items = chronological,
                        lastVisible = snapshot.documents.lastOrNull(),
                        hasMore = snapshot.documents.size >= pageSize
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                }
        )
    }

    suspend fun loadMoreMessages(
        conversationId: String,
        userId: String,
        cursor: DocumentSnapshot,
        pageSize: Int = DEFAULT_MESSAGES_PAGE_SIZE
    ): Result<FirestorePage<ChatMessage>> {
        val path = "conversations/$conversationId/messages"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user message query." }
            val snapshot = db.collection("conversations").document(conversationId)
                .collection("messages")
                .whereArrayContains("participantIds", userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(cursor)
                .limit(pageSize.toLong())
                .get()
                .await()
            val chronological = snapshot.toObjects(
                ChatMessage::class.java,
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

    suspend fun startOrSendInquiry(
        listing: CarListing,
        buyerName: String,
        initialMessage: String
    ): Result<String> {
        var path = "conversations"
        return try {
            val buyerId = requireUserId()
            require(listing.id.isNotBlank()) { "Listing ID cannot be blank." }
            require(buyerId != listing.sellerId) { "You cannot message yourself on your own listing." }

            val conversationId = "${listing.id}_${buyerId}".take(128)
            path = "conversations/$conversationId"
            val convRef = db.collection("conversations").document(conversationId)
            val existingDoc = convRef.get().await()
            val alreadyExists = existingDoc.exists()
            val cleanBuyerName = buyerName.trim().take(50).ifBlank { "Interested Buyer" }
            val cleanMessage = initialMessage.trim().take(1000)
            val participants = listOf(buyerId, listing.sellerId)

            if (!alreadyExists) {
                val preview = cleanMessage.ifBlank { "Started an inquiry about ${listing.title}" }.take(500)
                val convPayload = mapOf(
                    "listingId" to listing.id,
                    "listingTitle" to listing.title.take(120),
                    "listingPrice" to listing.price,
                    "listingImageKey" to listing.imageKey.take(40),
                    "buyerId" to buyerId,
                    "buyerName" to cleanBuyerName,
                    "sellerId" to listing.sellerId,
                    "sellerName" to listing.sellerName.take(50),
                    "participantIds" to participants,
                    "lastMessage" to preview,
                    "lastSenderId" to buyerId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanMessage.isNotBlank()) {
                    val msgRef = convRef.collection("messages").document()
                    val batch = db.batch()
                    batch.set(convRef, convPayload)
                    batch.set(
                        msgRef,
                        mapOf(
                            "senderId" to buyerId,
                            "senderName" to cleanBuyerName,
                            "text" to cleanMessage,
                            "participantIds" to participants,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.commit().await()
                } else {
                    convRef.set(convPayload).await()
                }
            } else if (cleanMessage.isNotBlank()) {
                val msgRef = convRef.collection("messages").document()
                val batch = db.batch()
                batch.set(
                    msgRef,
                    mapOf(
                        "senderId" to buyerId,
                        "senderName" to cleanBuyerName,
                        "text" to cleanMessage,
                        "participantIds" to participants,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    convRef,
                    mapOf(
                        "lastMessage" to cleanMessage.take(500),
                        "lastSenderId" to buyerId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            }

            Result.success(conversationId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        conversationId: String,
        senderName: String,
        participantIds: List<String>,
        text: String
    ): Result<Unit> {
        val path = "conversations/$conversationId/messages"
        return try {
            val senderId = requireUserId()
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotBlank()) { "Message cannot be empty." }
            require(participantIds.size == 2 && senderId in participantIds) {
                "Sender is not a participant in this conversation."
            }

            val convRef = db.collection("conversations").document(conversationId)
            val msgRef = convRef.collection("messages").document()
            val cleanSender = senderName.trim().take(50).ifBlank { "Member" }

            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "senderId" to senderId,
                    "senderName" to cleanSender,
                    "text" to cleanText,
                    "participantIds" to participantIds,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                convRef,
                mapOf(
                    "lastMessage" to cleanText.take(500),
                    "lastSenderId" to senderId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private fun handleFlowError(error: Throwable, op: OperationType, path: String, expectedUid: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    companion object {
        const val DEFAULT_CONVERSATIONS_PAGE_SIZE = 25
        const val DEFAULT_MESSAGES_PAGE_SIZE = 30
    }
}
