package com.example.data.repository

import com.example.data.model.IceCandidateSignal
import com.example.data.model.VideoCallHelpers
import com.example.data.model.VideoCallSession
import com.example.data.model.VideoCallStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class VideoCallRepository(
    private val db: FirebaseFirestore
) {
    private val callsCollection = db.collection("videoCalls")

    fun observeIncomingCalls(userId: String): Flow<List<VideoCallSession>> = callbackFlow {
        val listener = callsCollection
            .whereEqualTo("calleeId", userId)
            .whereEqualTo("status", VideoCallStatus.RINGING)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(5L)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val ringing = snapshot?.documents
                    ?.mapNotNull { it.toVideoCallSession() }
                    ?.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    .orEmpty()
                trySend(ringing)
            }
        awaitClose { listener.remove() }
    }

    fun observeCall(callId: String): Flow<VideoCallSession?> = callbackFlow {
        val listener = callsCollection.document(callId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.takeIf { it.exists() }?.toVideoCallSession())
            }
        awaitClose { listener.remove() }
    }

    fun observeIceCandidates(
        callId: String,
        currentUserId: String,
        observeCallerCandidates: Boolean
    ): Flow<List<IceCandidateSignal>> =
        callbackFlow {
            val subcollection = if (observeCallerCandidates) "callerCandidates" else "calleeCandidates"
            val listener = callsCollection.document(callId)
                .collection(subcollection)
                .whereArrayContains("participantIds", currentUserId)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(100L)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }
                    val list = snapshot?.documents
                        ?.mapNotNull { doc ->
                            IceCandidateSignal(
                                id = doc.id,
                                senderId = doc.getString("senderId").orEmpty(),
                                sdpMid = doc.getString("sdpMid").orEmpty(),
                                sdpMLineIndex = (doc.getLong("sdpMLineIndex") ?: 0L).toInt(),
                                candidate = doc.getString("candidate").orEmpty(),
                                participantIds = (doc.get("participantIds") as? List<*>)
                                    ?.filterIsInstance<String>()
                                    .orEmpty(),
                                createdAt = doc.getTimestamp("createdAt")
                            )
                        }
                        ?.sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                        .orEmpty()
                    trySend(list)
                }
            awaitClose { listener.remove() }
        }

    suspend fun createOutgoingCall(
        listingId: String,
        listingTitle: String,
        listingPrice: Long,
        callerName: String,
        calleeId: String,
        calleeName: String
    ): Result<String> {
        return runCatching {
            val callerId = Firebase.auth.currentUser?.uid
                ?: error("Sign in required to place a video call")
            require(callerId != calleeId) { "Cannot start a video call with yourself" }

            val callId = VideoCallHelpers.buildCallId(
                listingId = listingId,
                callerId = callerId,
                timestampMs = System.currentTimeMillis()
            )
            val payload = hashMapOf<String, Any?>(
                "listingId" to listingId,
                "listingTitle" to listingTitle.trim().take(120).ifBlank { "Vehicle Listing" },
                "listingPrice" to listingPrice.coerceIn(0L, 10_000_000L),
                "callerId" to callerId,
                "callerName" to callerName.trim().take(50).ifBlank { "Buyer" },
                "calleeId" to calleeId,
                "calleeName" to calleeName.trim().take(50).ifBlank { "Seller" },
                "participantIds" to listOf(callerId, calleeId),
                "status" to VideoCallStatus.RINGING,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            callsCollection.document(callId).set(payload).await()
            callId
        }
    }

    suspend fun publishOffer(callId: String, sdp: String): Result<Unit> {
        return runCatching {
            callsCollection.document(callId)
                .update(
                    mapOf(
                        "offerSdp" to sdp.take(30_000),
                        "offerType" to "offer",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
        }
    }

    suspend fun publishAnswer(callId: String, sdp: String): Result<Unit> {
        return runCatching {
            callsCollection.document(callId)
                .update(
                    mapOf(
                        "answerSdp" to sdp.take(30_000),
                        "answerType" to "answer",
                        "status" to VideoCallStatus.CONNECTED,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
        }
    }

    suspend fun updateCallStatus(callId: String, status: String): Result<Unit> {
        return runCatching {
            callsCollection.document(callId)
                .update(
                    mapOf(
                        "status" to status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
        }
    }

    suspend fun addIceCandidate(
        callId: String,
        isCaller: Boolean,
        participantIds: List<String>,
        sdpMid: String,
        sdpMLineIndex: Int,
        candidate: String
    ): Result<Unit> {
        return runCatching {
            val uid = Firebase.auth.currentUser?.uid ?: return@runCatching
            val cleanCandidate = candidate.take(2000)
            if (cleanCandidate.isBlank()) return@runCatching
            val subcollection = if (isCaller) "callerCandidates" else "calleeCandidates"
            val payload = hashMapOf<String, Any>(
                "senderId" to uid,
                "sdpMid" to sdpMid.take(64),
                "sdpMLineIndex" to sdpMLineIndex.coerceIn(0, 32),
                "candidate" to cleanCandidate,
                "participantIds" to participantIds,
                "createdAt" to FieldValue.serverTimestamp()
            )
            callsCollection.document(callId)
                .collection(subcollection)
                .add(payload)
                .await()
        }
    }

    private fun DocumentSnapshot.toVideoCallSession(): VideoCallSession? {
        val listingId = getString("listingId") ?: return null
        return VideoCallSession(
            id = id,
            listingId = listingId,
            listingTitle = getString("listingTitle").orEmpty(),
            listingPrice = getLong("listingPrice") ?: 0L,
            callerId = getString("callerId").orEmpty(),
            callerName = getString("callerName").orEmpty(),
            calleeId = getString("calleeId").orEmpty(),
            calleeName = getString("calleeName").orEmpty(),
            participantIds = (get("participantIds") as? List<*>).orEmpty().filterIsInstance<String>(),
            status = getString("status") ?: VideoCallStatus.RINGING,
            offerSdp = getString("offerSdp"),
            offerType = getString("offerType"),
            answerSdp = getString("answerSdp"),
            answerType = getString("answerType"),
            createdAt = getTimestamp("createdAt"),
            updatedAt = getTimestamp("updatedAt")
        )
    }
}
