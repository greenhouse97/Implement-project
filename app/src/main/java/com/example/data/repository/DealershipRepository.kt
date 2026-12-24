package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.DealershipProfile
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

class DealershipRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before managing dealership profiles.")

    fun observeActiveDealerships(currentUserId: String): Flow<List<DealershipProfile>> = flow {
        val path = "dealerships"
        emitAll(
            db.collection("dealerships")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DealershipProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase() }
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

    fun observeMyDealership(userId: String): Flow<DealershipProfile?> = flow {
        val path = "dealerships/$userId"
        emitAll(
            db.collection("dealerships")
                .document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            DealershipProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveDealershipProfile(
        profile: DealershipProfile,
        verifiedDealer: Boolean
    ): Result<Unit> {
        var opType = OperationType.WRITE
        var docPath = "dealerships"
        return try {
            val uid = requireUserId()
            val cleanName = profile.name.trim().take(80)
            val cleanCity = profile.city.trim().take(80)
            val cleanAddress = profile.streetAddress.trim().take(140)
            val cleanPhone = profile.phone?.trim()?.take(30)?.takeIf { it.isNotEmpty() }
            val cleanHours = profile.hoursLabel.trim().take(80).ifBlank { "Mon–Sat 9:00 AM – 7:00 PM" }
            val cleanWarranty = profile.warrantySummary.trim().take(120)
            val cleanWarrantyMonths = profile.warrantyMonths.coerceIn(0, 120)
            val cleanMakes = profile.specialtyMakes
                .map { it.trim().take(40) }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(10)
            val cleanDescription = profile.description.trim().take(500)

            require(cleanName.length >= 3) { "Dealership name must be at least 3 characters." }
            require(cleanCity.isNotEmpty()) { "Dealership city is required." }
            require(cleanWarranty.length >= 3) { "Warranty coverage summary must be at least 3 characters." }

            val docRef = db.collection("dealerships").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()

            val warrantyLabelForListings = if (cleanWarrantyMonths > 0) {
                cleanWarranty
            } else {
                cleanWarranty.ifBlank { "Dealer Inspected" }
            }

            if (!existing.exists()) {
                opType = OperationType.CREATE
                val createPayload = mapOf(
                    "dealerId" to uid,
                    "ownerUid" to uid,
                    "name" to cleanName,
                    "city" to cleanCity,
                    "streetAddress" to cleanAddress,
                    "latitude" to profile.latitude.coerceIn(-90.0, 90.0),
                    "longitude" to profile.longitude.coerceIn(-180.0, 180.0),
                    "phone" to cleanPhone,
                    "hoursLabel" to cleanHours,
                    "warrantySummary" to cleanWarranty,
                    "warrantyMonths" to cleanWarrantyMonths,
                    "specialtyMakes" to cleanMakes,
                    "description" to cleanDescription,
                    "verifiedDealer" to verifiedDealer,
                    "active" to profile.active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(createPayload).await()
            } else {
                opType = OperationType.UPDATE
                val updatePayload = hashMapOf<String, Any?>(
                    "name" to cleanName,
                    "city" to cleanCity,
                    "streetAddress" to cleanAddress,
                    "latitude" to profile.latitude.coerceIn(-90.0, 90.0),
                    "longitude" to profile.longitude.coerceIn(-180.0, 180.0),
                    "phone" to cleanPhone,
                    "hoursLabel" to cleanHours,
                    "warrantySummary" to cleanWarranty,
                    "warrantyMonths" to cleanWarrantyMonths,
                    "specialtyMakes" to cleanMakes,
                    "description" to cleanDescription,
                    "verifiedDealer" to verifiedDealer,
                    "active" to profile.active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()

                // Keep active dealer-tagged listings synchronized with updated dealer name & warranty badge
                val ownerListings = db.collection("listings")
                    .whereEqualTo("sellerId", uid)
                    .whereEqualTo("status", "active")
                    .get()
                    .await()
                val taggedDocs = ownerListings.documents.filter { doc ->
                    doc.getString("dealerId") == uid
                }
                if (taggedDocs.isNotEmpty()) {
                    taggedDocs.chunked(400).forEach { chunk ->
                        val batch = db.batch()
                        chunk.forEach { listingDoc ->
                            batch.update(
                                listingDoc.reference,
                                mapOf(
                                    "dealerName" to cleanName,
                                    "dealerWarrantyLabel" to warrantyLabelForListings,
                                    "sellerVerified" to verifiedDealer,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                        batch.commit().await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, opType, docPath)
            Result.failure(e)
        }
    }

    suspend fun deactivateDealership(userId: String): Result<Unit> {
        val docPath = "dealerships/$userId"
        return try {
            val uid = requireUserId()
            require(uid == userId) { "Only the storefront owner can pause this dealership." }
            db.collection("dealerships").document(userId).update(
                mapOf(
                    "active" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
