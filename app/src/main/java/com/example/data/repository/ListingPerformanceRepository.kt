package com.example.data.repository

import android.util.Log
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.CarListing
import com.example.data.model.ListingDailyViewEvent
import com.example.data.model.ListingPerformanceEngine
import com.example.data.model.ListingSaveEvent
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ListingPerformanceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing listing performance.")

    fun observeSellerViews(sellerId: String): Flow<List<ListingDailyViewEvent>> = flow {
        val path = "listingViews"
        emitAll(
            db.collection("listingViews")
                .whereEqualTo("sellerId", sellerId)
                .limit(MAX_EVENTS_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ListingDailyViewEvent::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == sellerId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSellerSaves(sellerId: String): Flow<List<ListingSaveEvent>> = flow {
        val path = "listingSaves"
        emitAll(
            db.collection("listingSaves")
                .whereEqualTo("sellerId", sellerId)
                .limit(MAX_EVENTS_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ListingSaveEvent::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == sellerId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Records at most one view per signed-in viewer per listing per UTC day.
     * Excludes the listing owner and stores zero personal data or precise location.
     */
    suspend fun recordUniqueDailyView(
        listing: CarListing,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<Boolean> {
        var path = "listingViews"
        return try {
            val viewerUid = requireUserId()
            if (!ListingPerformanceEngine.shouldTrackView(listing, viewerUid)) {
                return Result.success(false)
            }
            val dayKey = ListingPerformanceEngine.dayKeyFromEpochMs(nowMillis)
            val epochDay = ListingPerformanceEngine.epochDayFromEpochMs(nowMillis)
            val docId = ListingPerformanceEngine.uniqueViewDocumentId(listing.id, dayKey, viewerUid)
            path = "listingViews/$docId"

            val docRef = db.collection("listingViews").document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                return Result.success(false)
            }

            val payload = mapOf(
                "listingId" to listing.id,
                "sellerId" to listing.sellerId,
                "dayKey" to dayKey,
                "epochDay" to epochDay,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Skipping non-fatal view tracking failure for $path", e)
            Result.failure(e)
        }
    }

    companion object {
        private const val TAG = "ListingPerfRepo"
        const val MAX_EVENTS_LIMIT = 500L
    }
}
