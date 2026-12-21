package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.CarListing
import com.example.data.model.FirestorePage
import com.example.data.model.FirstTimeTitleComplianceEngine
import com.example.data.model.MarketplaceConstants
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

class ListingRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing listings.")

    fun observeActiveListingsPage(
        currentUserId: String,
        pageSize: Int = DEFAULT_PAGE_SIZE
    ): Flow<FirestorePage<CarListing>> = flow {
        val path = "listings"
        emitAll(
            db.collection("listings")
                .whereEqualTo("status", "active")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(pageSize.toLong())
                .snapshots()
                .map { snapshot ->
                    val items = snapshot.toObjects(
                        CarListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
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

    suspend fun loadMoreActiveListings(
        cursor: DocumentSnapshot,
        pageSize: Int = DEFAULT_PAGE_SIZE
    ): Result<FirestorePage<CarListing>> {
        val path = "listings"
        return try {
            requireUserId()
            val snapshot = db.collection("listings")
                .whereEqualTo("status", "active")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(cursor)
                .limit(pageSize.toLong())
                .get()
                .await()
            val items = snapshot.toObjects(
                CarListing::class.java,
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

    fun observeMyListingsPage(
        sellerId: String,
        pageSize: Int = DEFAULT_PAGE_SIZE
    ): Flow<FirestorePage<CarListing>> = flow {
        val path = "listings"
        emitAll(
            db.collection("listings")
                .whereEqualTo("sellerId", sellerId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(pageSize.toLong())
                .snapshots()
                .map { snapshot ->
                    val items = snapshot.toObjects(
                        CarListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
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
                    if (exceptionToLog != null && auth.currentUser?.uid == sellerId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun loadMoreMyListings(
        sellerId: String,
        cursor: DocumentSnapshot,
        pageSize: Int = DEFAULT_PAGE_SIZE
    ): Result<FirestorePage<CarListing>> {
        val path = "listings"
        return try {
            requireUserId()
            val snapshot = db.collection("listings")
                .whereEqualTo("sellerId", sellerId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(cursor)
                .limit(pageSize.toLong())
                .get()
                .await()
            val items = snapshot.toObjects(
                CarListing::class.java,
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

    suspend fun getListing(listingId: String): Result<CarListing?> {
        val path = "listings/$listingId"
        return try {
            requireUserId()
            val snapshot = db.collection("listings").document(listingId).get().await()
            val listing = if (snapshot.exists()) {
                snapshot.toObject(
                    CarListing::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else null
            Result.success(listing)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun createListing(
        sellerName: String,
        title: String,
        make: String,
        model: String,
        year: Long,
        price: Long,
        mileage: Long,
        bodyType: String,
        fuelType: String,
        transmission: String,
        drivetrain: String? = null,
        mpgCombined: Long? = null,
        condition: String,
        color: String? = null,
        city: String,
        latitude: Double,
        longitude: Double,
        description: String,
        imageKey: String,
        photoBase64: String?,
        vin: String? = null,
        acceptedPaymentMethods: List<String> = MarketplaceConstants.DEFAULT_PAYMENT_METHODS,
        installmentCadences: List<String> = emptyList(),
        allowZeroDepositPlan: Boolean = false,
        gigWorkEligible: Boolean = false,
        gigPlatforms: List<String> = emptyList(),
        allowRentToOwnZeroDown: Boolean = false,
        firstTimeMsoTitle: Boolean = false,
        titlePrepStatus: String? = null,
        titlePrepVerifiedCount: Int? = null,
        titlePrepTotalCount: Int? = null,
        titlePrepJurisdiction: String? = null,
        sellerVerified: Boolean = false,
        pendingTitlePrep: SellerTitlePrep? = null
    ): Result<String> {
        var docPath = "listings"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            val cleanMake = make.trim().take(40)
            val cleanModel = model.trim().take(40)
            val cleanCity = city.trim().take(80)
            val cleanDesc = description.trim().take(1000)
            val cleanSeller = sellerName.trim().take(50).ifBlank { "Local Lemon Car Seller" }
            val cleanColor = color?.trim()?.takeIf { it.isNotEmpty() }?.also {
                require(it in MarketplaceConstants.EXTERIOR_COLORS) {
                    "Unsupported exterior color."
                }
            }
            val cleanDrivetrain = drivetrain?.trim()?.takeIf { it.isNotEmpty() }?.also {
                require(it in MarketplaceConstants.DRIVETRAINS) {
                    "Unsupported drivetrain."
                }
            }
            val cleanMpg = mpgCombined?.also {
                require(it in 1L..300L) {
                    "Fuel efficiency (MPG/MPGe) must be between 1 and 300."
                }
            }
            val cleanVin = vin?.trim()?.takeIf { it.isNotEmpty() }?.let { raw ->
                val sanitized = VinValidator.sanitizeInput(raw)
                require(VinValidator.isValid(sanitized)) {
                    "VIN must be 17 alphanumeric characters (excluding I, O, Q)."
                }
                sanitized
            }
            val cleanPaymentMethods = acceptedPaymentMethods
                .filter { it in MarketplaceConstants.PAYMENT_METHODS }
                .distinct()
                .ifEmpty { MarketplaceConstants.DEFAULT_PAYMENT_METHODS }
            val cleanInstallmentCadences = installmentCadences
                .filter { it in MarketplaceConstants.INSTALLMENT_CADENCES }
                .distinct()
            val cleanGigPlatforms = gigPlatforms
                .filter { it in MarketplaceConstants.GIG_PLATFORMS }
                .distinct()

            require(cleanTitle.length >= 3) { "Title must be at least 3 characters." }
            require(cleanMake.isNotBlank() && cleanModel.isNotBlank()) { "Make and model are required." }
            require(year in 1950L..2030L) { "Year must be between 1950 and 2030." }
            require(price in 100L..10000000L) { "Price must be between $100 and $10,000,000." }
            require(mileage in 0L..2000000L) { "Mileage must be between 0 and 2,000,000." }
            require(cleanCity.isNotBlank()) { "City is required." }
            require(cleanDesc.isNotBlank()) { "Description is required." }

            val docRef = db.collection("listings").document()
            docPath = docRef.path

            val normalizedPrep = pendingTitlePrep?.let {
                FirstTimeTitleComplianceEngine.normalizePrep(
                    it.copy(
                        prepId = "prep_${docRef.id}",
                        sellerId = uid,
                        listingId = docRef.id,
                        vehicleTitle = cleanTitle,
                        vin = cleanVin ?: it.vin
                    )
                )
            }
            val hasMsoPrep = firstTimeMsoTitle || normalizedPrep != null
            val effectivePrepStatus = titlePrepStatus ?: normalizedPrep?.readinessStatus
            val effectivePrepDone = titlePrepVerifiedCount ?: normalizedPrep?.verifiedCount
            val effectivePrepTotal = titlePrepTotalCount ?: normalizedPrep?.totalCount
            val effectivePrepJurisdiction = titlePrepJurisdiction ?: normalizedPrep?.jurisdictionLabel()

            val payload = mapOf(
                "sellerId" to uid,
                "sellerName" to cleanSeller,
                "sellerVerified" to sellerVerified,
                "title" to cleanTitle,
                "make" to cleanMake,
                "model" to cleanModel,
                "year" to year,
                "price" to price,
                "mileage" to mileage,
                "bodyType" to bodyType,
                "fuelType" to fuelType,
                "transmission" to transmission,
                "drivetrain" to cleanDrivetrain,
                "mpgCombined" to cleanMpg,
                "condition" to condition,
                "color" to cleanColor,
                "city" to cleanCity,
                "latitude" to latitude.coerceIn(-90.0, 90.0),
                "longitude" to longitude.coerceIn(-180.0, 180.0),
                "description" to cleanDesc,
                "imageKey" to imageKey.take(40),
                "photoBase64" to photoBase64?.take(200000),
                "vin" to cleanVin,
                "acceptedPaymentMethods" to cleanPaymentMethods,
                "installmentCadences" to cleanInstallmentCadences.takeIf { it.isNotEmpty() },
                "allowZeroDepositPlan" to allowZeroDepositPlan,
                "gigWorkEligible" to gigWorkEligible,
                "gigPlatforms" to cleanGigPlatforms.takeIf { it.isNotEmpty() },
                "allowRentToOwnZeroDown" to allowRentToOwnZeroDown,
                "firstTimeMsoTitle" to hasMsoPrep,
                "titlePrepStatus" to effectivePrepStatus?.takeIf { hasMsoPrep },
                "titlePrepVerifiedCount" to effectivePrepDone?.takeIf { hasMsoPrep }?.coerceIn(0, 20),
                "titlePrepTotalCount" to effectivePrepTotal?.takeIf { hasMsoPrep }?.coerceIn(1, 20),
                "titlePrepJurisdiction" to effectivePrepJurisdiction?.takeIf { hasMsoPrep }?.trim()?.take(120)?.takeIf { it.isNotEmpty() },
                "status" to "active",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            if (normalizedPrep != null) {
                val prepId = "prep_${docRef.id}"
                val prepRef = db.collection("users").document(uid)
                    .collection("sellerTitlePreps").document(prepId)
                val prepVin = normalizedPrep.vin?.trim()?.takeIf { it.isNotEmpty() }?.let { raw ->
                    VinValidator.sanitizeInput(raw).takeIf { VinValidator.isValid(it) }
                }
                val cleanMsoHint = normalizedPrep.msoNumberHint?.trim()?.takeIf { it.isNotEmpty() }?.let {
                    if (it.length > 20) it.takeLast(6) else it
                }
                val cleanItemNotes = normalizedPrep.itemNotes.entries
                    .filter { (k, v) -> k.trim().isNotEmpty() && v.trim().isNotEmpty() }
                    .take(20)
                    .associate { (k, v) -> k.trim().take(64) to v.trim().take(250) }
                val prepPayload = mapOf(
                    "prepId" to prepId,
                    "sellerId" to uid,
                    "listingId" to docRef.id,
                    "vehicleTitle" to normalizedPrep.vehicleTitle.trim().take(120).ifBlank { cleanTitle },
                    "vin" to prepVin,
                    "msoNumberHint" to cleanMsoHint,
                    "stateCode" to normalizedPrep.stateCode,
                    "countyName" to normalizedPrep.countyName.take(80),
                    "cityName" to normalizedPrep.cityName.take(80),
                    "completedItemIds" to normalizedPrep.completedItemIds.take(20),
                    "itemNotes" to cleanItemNotes,
                    "readinessStatus" to normalizedPrep.readinessStatus,
                    "verifiedCount" to normalizedPrep.verifiedCount,
                    "totalCount" to normalizedPrep.totalCount,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>

                val batch = db.batch()
                batch.set(docRef, payload)
                batch.set(prepRef, prepPayload)
                batch.commit().await()
            } else {
                docRef.set(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markListingSold(listingId: String): Result<Unit> {
        val path = "listings/$listingId"
        return try {
            requireUserId()
            db.collection("listings").document(listingId).update(
                mapOf(
                    "status" to "sold",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateActiveListing(
        listingId: String,
        price: Long,
        mileage: Long,
        condition: String,
        description: String
    ): Result<Unit> {
        val path = "listings/$listingId"
        return try {
            requireUserId()
            val cleanDesc = description.trim().take(1000)
            require(price in 100L..10000000L) { "Price must be between $100 and $10,000,000." }
            require(mileage in 0L..2000000L) { "Mileage must be between 0 and 2,000,000." }
            require(condition in MarketplaceConstants.CONDITIONS) { "Unsupported vehicle condition." }
            require(cleanDesc.isNotBlank()) { "Description is required." }

            db.collection("listings").document(listingId).update(
                mapOf(
                    "price" to price,
                    "mileage" to mileage,
                    "condition" to condition,
                    "description" to cleanDesc,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteListing(listingId: String): Result<Unit> {
        val path = "listings/$listingId"
        return try {
            requireUserId()
            db.collection("listings").document(listingId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        const val DEFAULT_PAGE_SIZE = 20
    }
}
