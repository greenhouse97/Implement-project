package com.example.data.model

import com.google.firebase.Timestamp

object VideoCallStatus {
    const val RINGING = "ringing"
    const val CONNECTED = "connected"
    const val ENDED = "ended"
    const val DECLINED = "declined"
}

data class VideoCallSession(
    val id: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val listingPrice: Long = 0L,
    val callerId: String = "",
    val callerName: String = "",
    val calleeId: String = "",
    val calleeName: String = "",
    val participantIds: List<String> = emptyList(),
    val status: String = VideoCallStatus.RINGING,
    val offerSdp: String? = null,
    val offerType: String? = null,
    val answerSdp: String? = null,
    val answerType: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class IceCandidateSignal(
    val id: String = "",
    val senderId: String = "",
    val sdpMid: String = "",
    val sdpMLineIndex: Int = 0,
    val candidate: String = "",
    val participantIds: List<String> = emptyList(),
    val createdAt: Timestamp? = null
)

object VideoCallHelpers {

    fun buildCallId(listingId: String, callerId: String, timestampMs: Long): String {
        val safeListing = listingId.replace(Regex("[^a-zA-Z0-9_-]"), "").take(32).ifBlank { "car" }
        val safeCaller = callerId.replace(Regex("[^a-zA-Z0-9_-]"), "").take(24).ifBlank { "user" }
        return "call_${safeListing}_${safeCaller}_${timestampMs}".take(120)
    }

    fun isTerminalStatus(status: String): Boolean {
        return status == VideoCallStatus.ENDED || status == VideoCallStatus.DECLINED
    }

    fun isActiveOrRingingStatus(status: String): Boolean {
        return status == VideoCallStatus.RINGING || status == VideoCallStatus.CONNECTED
    }

    fun formatCallDuration(totalSeconds: Long): String {
        val clamped = totalSeconds.coerceAtLeast(0L)
        val mins = clamped / 60L
        val secs = clamped % 60L
        return String.format("%02d:%02d", mins, secs)
    }

    fun resolveRemoteParty(session: VideoCallSession, currentUserId: String): Pair<String, String> {
        return if (session.callerId == currentUserId) {
            session.calleeId to session.calleeName.ifBlank { "Seller" }
        } else {
            session.callerId to session.callerName.ifBlank { "Buyer" }
        }
    }
}
