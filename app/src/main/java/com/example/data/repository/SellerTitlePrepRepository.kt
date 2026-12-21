package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.FirstTimeTitleComplianceEngine
import com.example.data.model.SellerTitlePrep
import com.example.data.remote.VinValidator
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

class SellerTitlePrepRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before managing title readiness.")

    private fun sanitizeMsoHint(raw: String?): String? =
        raw?.trim()?.takeIf { it.isNotEmpty() }?.let { trimmed ->
            if (trimmed.length > 20) trimmed.takeLast(6) else trimmed
        }

    private fun sanitizeItemNotes(notes: Map<String, String>): Map<String, String> =
        notes.entries
            .filter { (key, value) -> key.trim().isNotEmpty() && value.trim().isNotEmpty() }
            .take(20)
            .associate { (key, value) -> key.trim().take(64) to value.trim().take(250) }

    fun observeSellerTitlePreps(sellerId: String): Flow<List<SellerTitlePrep>> = flow {
        val path = "users/$sellerId/sellerTitlePreps"
        emitAll(
            db.collection("users")
                .document(sellerId)
                .collection("sellerTitlePreps")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(50L)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SellerTitlePrep::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { prep ->
                        val resolvedId = prep.effectivePrepId()
                        if (prep.prepId.isBlank() && resolvedId.isNotBlank()) {
                            prep.copy(prepId = resolvedId)
                        } else {
                            prep
                        }
                    }.sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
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

    suspend fun saveTitlePrep(prep: SellerTitlePrep): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val normalized = FirstTimeTitleComplianceEngine.normalizePrep(prep.copy(sellerId = uid))
        val cleanTitle = normalized.vehicleTitle.trim().take(120).ifBlank { "First-Time MSO Vehicle" }
        val cleanVin = normalized.vin?.trim()?.takeIf { it.isNotEmpty() }?.let { raw ->
            val sanitized = VinValidator.sanitizeInput(raw)
            if (!VinValidator.isValid(sanitized)) {
                return Result.failure(IllegalArgumentException("VIN must be 17 alphanumeric characters (excluding I, O, Q)."))
            }
            sanitized
        }
        val cleanMsoHint = sanitizeMsoHint(normalized.msoNumberHint)
        val cleanItemNotes = sanitizeItemNotes(normalized.itemNotes)
        val cleanListingId = normalized.listingId?.trim()?.takeIf { it.isNotEmpty() }

        val collectionRef = db.collection("users")
            .document(uid)
            .collection("sellerTitlePreps")

        val requestedId = normalized.effectivePrepId()
        val docRef = if (requestedId.isNotBlank()) {
            collectionRef.document(requestedId)
        } else if (!cleanListingId.isNullOrBlank()) {
            collectionRef.document("prep_$cleanListingId")
        } else {
            collectionRef.document()
        }
        val resolvedPrepId = docRef.id
        val path = docRef.path

        return try {
            val existingSnap = docRef.get().await()
            val listingRef = cleanListingId?.let { db.collection("listings").document(it) }
            val listingSnap = listingRef?.get()?.await()
            val canSyncListing = listingSnap != null &&
                listingSnap.exists() &&
                listingSnap.getString("sellerId") == uid &&
                listingSnap.getString("status") == "active"

            val batch = db.batch()
            if (existingSnap.exists()) {
                val updatePayload = mapOf(
                    "listingId" to cleanListingId,
                    "vehicleTitle" to cleanTitle,
                    "vin" to cleanVin,
                    "msoNumberHint" to cleanMsoHint,
                    "stateCode" to normalized.stateCode,
                    "countyName" to normalized.countyName.take(80),
                    "cityName" to normalized.cityName.take(80),
                    "completedItemIds" to normalized.completedItemIds.take(20),
                    "itemNotes" to cleanItemNotes,
                    "readinessStatus" to normalized.readinessStatus,
                    "verifiedCount" to normalized.verifiedCount,
                    "totalCount" to normalized.totalCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                batch.update(docRef, updatePayload)
            } else {
                val createPayload = mapOf(
                    "prepId" to resolvedPrepId,
                    "sellerId" to uid,
                    "listingId" to cleanListingId,
                    "vehicleTitle" to cleanTitle,
                    "vin" to cleanVin,
                    "msoNumberHint" to cleanMsoHint,
                    "stateCode" to normalized.stateCode,
                    "countyName" to normalized.countyName.take(80),
                    "cityName" to normalized.cityName.take(80),
                    "completedItemIds" to normalized.completedItemIds.take(20),
                    "itemNotes" to cleanItemNotes,
                    "readinessStatus" to normalized.readinessStatus,
                    "verifiedCount" to normalized.verifiedCount,
                    "totalCount" to normalized.totalCount,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                batch.set(docRef, createPayload)
            }

            if (canSyncListing && listingRef != null) {
                batch.update(
                    listingRef,
                    mapOf(
                        "firstTimeMsoTitle" to true,
                        "titlePrepStatus" to normalized.readinessStatus,
                        "titlePrepVerifiedCount" to normalized.verifiedCount,
                        "titlePrepTotalCount" to normalized.totalCount,
                        "titlePrepJurisdiction" to normalized.jurisdictionLabel().take(120),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(resolvedPrepId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleChecklistItem(
        prep: SellerTitlePrep,
        itemId: String,
        completed: Boolean? = null,
        itemNote: String? = null
    ): Result<SellerTitlePrep> {
        val nextIds = when (completed) {
            true -> (prep.completedItemIds + itemId).distinct()
            false -> prep.completedItemIds - itemId
            null -> if (itemId in prep.completedItemIds) {
                prep.completedItemIds - itemId
            } else {
                prep.completedItemIds + itemId
            }
        }
        val nextNotes = if (itemNote != null) {
            val trimmed = itemNote.trim().take(250)
            if (trimmed.isEmpty()) prep.itemNotes - itemId else prep.itemNotes + (itemId to trimmed)
        } else {
            prep.itemNotes
        }
        val updated = FirstTimeTitleComplianceEngine.normalizePrep(
            prep.copy(
                completedItemIds = nextIds,
                itemNotes = nextNotes
            )
        )
        val saveRes = saveTitlePrep(updated)
        return saveRes.map { savedId ->
            updated.copy(
                id = savedId,
                prepId = savedId
            )
        }
    }

    suspend fun syncBadgeToListing(
        prep: SellerTitlePrep,
        listingId: String? = prep.listingId
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val targetListingId = listingId?.trim()?.takeIf { it.isNotEmpty() }
            ?: return Result.failure(IllegalArgumentException("Listing ID is required to sync readiness badge."))
        val normalized = FirstTimeTitleComplianceEngine.normalizePrep(
            prep.copy(sellerId = uid, listingId = targetListingId)
        )
        val listingRef = db.collection("listings").document(targetListingId)
        return try {
            val listingSnap = listingRef.get().await()
            if (!listingSnap.exists()) {
                return Result.failure(IllegalStateException("Listing could not be found."))
            }
            if (listingSnap.getString("sellerId") != uid) {
                return Result.failure(IllegalStateException("Only the listing seller can sync compliance status."))
            }
            if (listingSnap.getString("status") != "active") {
                return Result.failure(IllegalStateException("Only active listings can display live compliance updates."))
            }

            val batch = db.batch()
            batch.update(
                listingRef,
                mapOf(
                    "firstTimeMsoTitle" to true,
                    "titlePrepStatus" to normalized.readinessStatus,
                    "titlePrepVerifiedCount" to normalized.verifiedCount,
                    "titlePrepTotalCount" to normalized.totalCount,
                    "titlePrepJurisdiction" to normalized.jurisdictionLabel().take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val existingPrepId = normalized.effectivePrepId()
            if (existingPrepId.isNotBlank()) {
                val prepRef = db.collection("users")
                    .document(uid)
                    .collection("sellerTitlePreps")
                    .document(existingPrepId)
                val prepSnap = prepRef.get().await()
                if (prepSnap.exists()) {
                    batch.update(
                        prepRef,
                        mapOf(
                            "listingId" to targetListingId,
                            "readinessStatus" to normalized.readinessStatus,
                            "verifiedCount" to normalized.verifiedCount,
                            "totalCount" to normalized.totalCount,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, listingRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteTitlePrep(prepId: String, linkedListingId: String? = null): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docRef = db.collection("users")
            .document(uid)
            .collection("sellerTitlePreps")
            .document(prepId)
        return try {
            val listingRef = linkedListingId?.takeIf { it.isNotBlank() }?.let {
                db.collection("listings").document(it)
            }
            val listingSnap = listingRef?.get()?.await()
            val canUpdateListing = listingSnap != null &&
                listingSnap.exists() &&
                listingSnap.getString("sellerId") == uid &&
                listingSnap.getString("status") == "active"

            val batch = db.batch()
            batch.delete(docRef)
            if (canUpdateListing && listingRef != null) {
                batch.update(
                    listingRef,
                    mapOf(
                        "firstTimeMsoTitle" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }
}
