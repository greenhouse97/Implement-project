package com.example.util

import com.google.firebase.firestore.FirebaseFirestoreException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

object ErrorMessageMapper {

    fun toUserMessage(
        error: Throwable?,
        fallback: String = "Something went wrong. Please try again."
    ): String {
        if (error == null) return fallback

        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

        if (firestoreError != null) {
            return when (firestoreError.code) {
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                    "You appear to be offline or the connection timed out. Check your signal and tap Retry."
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "You don't have permission for this action. Sign in with the right account and try again."
                FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                    "Your session expired. Please sign in again to continue."
                FirebaseFirestoreException.Code.NOT_FOUND ->
                    "This record is no longer available. Refresh to see the latest status."
                FirebaseFirestoreException.Code.ABORTED,
                FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
                    "This item was updated elsewhere. Refresh to load the latest version and try again."
                FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
                    "Too many requests right now. Wait a moment and tap Retry."
                else -> firestoreError.localizedMessage
                    ?.takeIf { it.isNotBlank() && !it.startsWith("PERMISSION_DENIED") }
                    ?: fallback
            }
        }

        val networkError = generateSequence(error) { it.cause }.firstOrNull {
            it is SocketTimeoutException || it is UnknownHostException || it is IOException
        }
        if (networkError != null) {
            return when (networkError) {
                is SocketTimeoutException ->
                    "The request timed out. Check your connection and tap Retry."
                is UnknownHostException ->
                    "No internet connection detected. Reconnect and tap Retry."
                else ->
                    "Network error while syncing. Check your connection and tap Retry."
            }
        }

        val message = error.localizedMessage?.trim().orEmpty()
        if (message.isBlank()) return fallback
        // Avoid exposing raw internal prefixes or JSON blobs to users.
        if (message.contains("{\"error\"") || message.startsWith("java.") || message.startsWith("kotlin.")) {
            return fallback
        }
        return message
    }
}

/**
 * Simple timestamp-based debounce guard to prevent duplicate rapid taps inside UI callbacks
 * before Compose recomposition updates enabled state.
 */
class RapidTapGuard(private val minIntervalMs: Long = 600L) {
    private var lastTriggerMs: Long = 0L

    fun allow(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (nowMs - lastTriggerMs < minIntervalMs) return false
        lastTriggerMs = nowMs
        return true
    }
}
