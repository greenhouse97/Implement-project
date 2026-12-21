package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.CarListing
import com.example.data.model.FirestorePage
import com.example.data.model.MarketplaceConstants
import com.example.data.model.SellerReview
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

class ReviewRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing seller reviews.")

    fun observeSellerReviewsPage(
        sellerId: String,
        currentUserId: String,
        pageSize: Int = DEFAULT_PAGE_SIZE
    ): Flow<FirestorePage<SellerReview>> = flow {
        val path = "sellerReviews"
        emitAll(
            db.collection("sellerReviews")
                .whereEqualTo("sellerId", sellerId)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(pageSize.toLong())
                .snapshots()
                .map { snapshot ->
                    val items = snapshot.toObjects(
                        SellerReview::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                    FirestorePage(
                        items = items,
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
                    if (exceptionToLog != null && auth.currentUser?.uid == currentUserId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun loadMoreSellerReviews(
        sellerId: String,
        cursor: DocumentSnapshot,
        pageSize: Int = DEFAULT_PAGE_SIZE
    ): Result<FirestorePage<SellerReview>> {
        val path = "sellerReviews"
        return try {
            requireUserId()
            val snapshot = db.collection("sellerReviews")
                .whereEqualTo("sellerId", sellerId)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .startAfter(cursor)
                .limit(pageSize.toLong())
                .get()
                .await()
            val items = snapshot.toObjects(
                SellerReview::class.java,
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

    suspend fun submitReview(
        listing: CarListing,
        reviewerName: String,
        rating: Int,
        comment: String,
        transactionOutcome: String
    ): Result<Unit> {
        var docPath = "sellerReviews"
        return try {
            val uid = requireUserId()
            require(listing.id.isNotBlank()) { "Listing ID cannot be blank." }
            require(listing.sellerId != uid) { "You cannot review your own listing." }
            val cleanComment = comment.trim().take(500)
            require(cleanComment.length >= 3) { "Please write a short review (at least 3 characters)." }
            val cleanOutcome = transactionOutcome.takeIf { it in MarketplaceConstants.REVIEW_OUTCOMES }
                ?: MarketplaceConstants.REVIEW_OUTCOMES.first()
            val cleanReviewer = reviewerName.trim().take(50).ifBlank { "Local Lemon Car Buyer" }
            val safeRating = rating.coerceIn(1, 5).toLong()

            val reviewId = "${listing.id}_$uid"
            val docRef = db.collection("sellerReviews").document(reviewId)
            val listingRef = db.collection("listings").document(listing.id)
            docPath = docRef.path

            val existingReviewSnap = docRef.get().await()
            val sellerReviewsSnap = db.collection("sellerReviews")
                .whereEqualTo("sellerId", listing.sellerId)
                .limit(100L)
                .get()
                .await()

            val ratingById = sellerReviewsSnap.documents.associate { doc ->
                doc.id to ((doc.getLong("rating") ?: 5L).coerceIn(1L, 5L))
            }.toMutableMap()
            ratingById[reviewId] = safeRating
            val newCount = ratingById.size
            val newAvg = if (newCount > 0) ratingById.values.map { it.toDouble() }.average() else 5.0

            val batch = db.batch()
            if (existingReviewSnap.exists()) {
                batch.update(
                    docRef,
                    mapOf(
                        "reviewerName" to cleanReviewer,
                        "rating" to safeRating,
                        "comment" to cleanComment,
                        "transactionOutcome" to cleanOutcome,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    docRef,
                    mapOf(
                        "sellerId" to listing.sellerId,
                        "listingId" to listing.id,
                        "listingTitle" to listing.title.trim().take(120).ifBlank { "Vehicle Listing" },
                        "reviewerId" to uid,
                        "reviewerName" to cleanReviewer,
                        "rating" to safeRating,
                        "comment" to cleanComment,
                        "transactionOutcome" to cleanOutcome,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                listingRef,
                mapOf(
                    "sellerRatingAvg" to newAvg,
                    "sellerRatingCount" to newCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteReview(reviewId: String): Result<Unit> {
        val path = "sellerReviews/$reviewId"
        return try {
            requireUserId()
            require(reviewId.isNotBlank()) { "Review ID cannot be blank." }
            val docRef = db.collection("sellerReviews").document(reviewId)
            val existing = docRef.get().await()
            if (!existing.exists()) return Result.success(Unit)

            val sellerId = existing.getString("sellerId")
            val listingId = existing.getString("listingId")
            val listingRef = listingId?.takeIf { it.isNotBlank() }?.let { db.collection("listings").document(it) }
            val listingExists = listingRef?.get()?.await()?.exists() == true

            if (sellerId != null && listingRef != null && listingExists) {
                val sellerReviewsSnap = db.collection("sellerReviews")
                    .whereEqualTo("sellerId", sellerId)
                    .limit(100L)
                    .get()
                    .await()
                val remainingRatings = sellerReviewsSnap.documents
                    .filter { it.id != reviewId }
                    .mapNotNull { doc -> doc.getLong("rating")?.coerceIn(1L, 5L)?.toDouble() }
                val newCount = remainingRatings.size
                val newAvg: Double? = if (newCount > 0) remainingRatings.average() else null

                val batch = db.batch()
                batch.delete(docRef)
                batch.update(
                    listingRef,
                    mapOf<String, Any?>(
                        "sellerRatingAvg" to newAvg,
                        "sellerRatingCount" to newCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            } else {
                docRef.delete().await()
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
        const val DEFAULT_PAGE_SIZE = 10
    }
}
