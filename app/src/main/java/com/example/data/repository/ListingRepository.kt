package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.BulkInventoryEngine
import com.example.data.model.BulkPriceAdjustmentMode
import com.example.data.model.BulkVehicleDraftRow
import com.example.data.model.CarListing
import com.example.data.model.DealershipProfile
import com.example.data.model.EditableGallerySlot
import com.example.data.model.FirestorePage
import com.example.data.model.FirstTimeTitleComplianceEngine
import com.example.data.model.GuidedPhotoSlotEngine
import com.example.data.model.GuidedPhotoSlotType
import com.example.data.model.ListingPhotoSlot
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

    fun observeListingGallery(listingId: String, currentUserId: String): Flow<List<ListingPhotoSlot>> = flow {
        val path = "listings/$listingId/gallery"
        emitAll(
            db.collection("listings").document(listingId).collection("gallery")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ListingPhotoSlot::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.sortOrder }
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

    suspend fun getListingGallery(listingId: String): Result<List<ListingPhotoSlot>> {
        val path = "listings/$listingId/gallery"
        return try {
            requireUserId()
            val snapshot = db.collection("listings").document(listingId)
                .collection("gallery")
                .get()
                .await()
            val slots = snapshot.toObjects(
                ListingPhotoSlot::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedBy { it.sortOrder }
            Result.success(slots)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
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
        gallerySlots: List<EditableGallerySlot> = emptyList(),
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
        pendingTitlePrep: SellerTitlePrep? = null,
        sellerType: String? = null,
        dealerId: String? = null,
        dealerName: String? = null,
        dealerWarrantyLabel: String? = null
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

            val cleanSellerType = sellerType?.trim()?.takeIf { it.isNotEmpty() }?.also {
                require(it == "PRIVATE" || it == "DEALER") { "Unsupported seller type." }
            }
            val cleanDealerId = dealerId?.trim()?.takeIf { it.isNotEmpty() }?.also {
                require(it == uid) { "Dealer ID must match the signed-in seller." }
            }
            val cleanDealerName = dealerName?.trim()?.take(80)?.takeIf { it.isNotEmpty() }
            val cleanDealerWarranty = dealerWarrantyLabel?.trim()?.take(120)?.takeIf { it.isNotEmpty() }

            val populatedSlots = GuidedPhotoSlotEngine.populatedSlots(gallerySlots)
            val resolvedCoverBase64 = GuidedPhotoSlotEngine.effectiveCoverPhotoBase64(
                slots = populatedSlots,
                fallbackCoverBase64 = photoBase64
            )?.take(200000)
            val resolvedSlotKeys = if (populatedSlots.isNotEmpty()) {
                populatedSlots.map { it.slotType.slotKey }
            } else if (!resolvedCoverBase64.isNullOrBlank()) {
                listOf(GuidedPhotoSlotType.COVER_FRONT.slotKey)
            } else {
                emptyList()
            }
            val resolvedPhotoCount = if (populatedSlots.isNotEmpty()) {
                populatedSlots.size.coerceIn(0, GuidedPhotoSlotEngine.MAX_SLOTS)
            } else if (!resolvedCoverBase64.isNullOrBlank()) {
                1
            } else {
                0
            }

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
                "photoBase64" to resolvedCoverBase64,
                "photoCount" to resolvedPhotoCount,
                "gallerySlotKeys" to resolvedSlotKeys,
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
                "sellerType" to cleanSellerType,
                "dealerId" to cleanDealerId,
                "dealerName" to cleanDealerName,
                "dealerWarrantyLabel" to cleanDealerWarranty,
                "status" to "active",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val batch = db.batch()
            batch.set(docRef, payload)

            populatedSlots.forEach { slot ->
                val photoData = slot.photoBase64?.take(180000).orEmpty()
                if (photoData.isNotEmpty()) {
                    val slotRef = docRef.collection("gallery").document(slot.slotType.slotKey)
                    batch.set(
                        slotRef,
                        mapOf(
                            "slotId" to slot.slotType.slotKey,
                            "listingId" to docRef.id,
                            "sellerId" to uid,
                            "slotKey" to slot.slotType.slotKey,
                            "slotLabel" to slot.slotType.label.take(40),
                            "sortOrder" to slot.slotType.sortOrder,
                            "photoBase64" to photoData,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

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
                batch.set(prepRef, prepPayload)
            }

            batch.commit().await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun bulkCreateDealerListings(
        sellerName: String,
        dealerProfile: DealershipProfile?,
        rows: List<BulkVehicleDraftRow>,
        latitude: Double,
        longitude: Double,
        sellerVerified: Boolean
    ): Result<List<String>> {
        val path = "listings"
        return try {
            val uid = requireUserId()
            val validRows = rows.filter { it.isValid }.take(BulkInventoryEngine.MAX_BATCH_IMPORT_ROWS)
            require(validRows.isNotEmpty()) { "No valid inventory rows ready to publish." }

            val activeDealer = dealerProfile?.takeIf { it.active }
            val cleanSeller = activeDealer?.name?.takeIf { it.isNotBlank() }
                ?: sellerName.trim().take(50).ifBlank { "Dealership Seller" }
            val sellerType = if (activeDealer != null) "DEALER" else "PRIVATE"
            val dealerId = if (activeDealer != null) uid else null
            val dealerName = activeDealer?.name?.take(80)?.takeIf { it.isNotBlank() }
            val warrantyText = activeDealer?.warrantySummary?.trim()?.take(120)?.takeIf { it.isNotBlank() }

            val batch = db.batch()
            val createdIds = mutableListOf<String>()
            validRows.forEach { row ->
                val cleanTitle = row.builtTitle()
                val cleanMake = row.make.trim().take(40)
                val cleanModel = row.model.trim().take(40)
                val cleanCity = row.city.trim().take(80).ifBlank { "San Francisco, CA" }
                val cleanDesc = row.description.trim().take(1000).ifBlank {
                    "$cleanTitle available for local showroom test drive."
                }
                val cleanVin = row.vin?.trim()?.takeIf { it.isNotEmpty() }?.let { raw ->
                    VinValidator.sanitizeInput(raw).takeIf { VinValidator.isValid(it) }
                }
                require(cleanTitle.length >= 3) { "Row ${row.rowNumber}: Title too short." }
                require(row.year in 1950L..2030L) { "Row ${row.rowNumber}: Invalid year." }
                require(row.price in 100L..10000000L) { "Row ${row.rowNumber}: Invalid price." }
                require(row.mileage in 0L..2000000L) { "Row ${row.rowNumber}: Invalid mileage." }
                require(row.condition in MarketplaceConstants.CONDITIONS) { "Row ${row.rowNumber}: Invalid condition." }

                val docRef = db.collection("listings").document()
                createdIds.add(docRef.id)
                val payload = mapOf(
                    "sellerId" to uid,
                    "sellerName" to cleanSeller,
                    "sellerVerified" to sellerVerified,
                    "title" to cleanTitle,
                    "make" to cleanMake,
                    "model" to cleanModel,
                    "year" to row.year,
                    "price" to row.price,
                    "mileage" to row.mileage,
                    "bodyType" to row.bodyType,
                    "fuelType" to row.fuelType,
                    "transmission" to row.transmission,
                    "drivetrain" to row.drivetrain.takeIf { it in MarketplaceConstants.DRIVETRAINS },
                    "mpgCombined" to row.mpgCombined?.takeIf { it in 1L..300L },
                    "condition" to row.condition,
                    "city" to cleanCity,
                    "latitude" to latitude.coerceIn(-90.0, 90.0),
                    "longitude" to longitude.coerceIn(-180.0, 180.0),
                    "description" to cleanDesc,
                    "imageKey" to row.defaultImageKey().take(40),
                    "photoCount" to 0,
                    "gallerySlotKeys" to emptyList<String>(),
                    "vin" to cleanVin,
                    "acceptedPaymentMethods" to MarketplaceConstants.DEFAULT_PAYMENT_METHODS,
                    "allowZeroDepositPlan" to false,
                    "gigWorkEligible" to false,
                    "allowRentToOwnZeroDown" to false,
                    "firstTimeMsoTitle" to false,
                    "sellerType" to sellerType,
                    "dealerId" to dealerId,
                    "dealerName" to dealerName,
                    "dealerWarrantyLabel" to if (row.applyDealerWarranty) warrantyText else null,
                    "status" to "active",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                batch.set(docRef, payload)
            }
            batch.commit().await()
            Result.success(createdIds)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun batchUpdateDealerListings(
        listings: List<CarListing>,
        priceMode: BulkPriceAdjustmentMode? = null,
        priceValue: Long? = null,
        dealerProfile: DealershipProfile? = null,
        linkToDealership: Boolean = false,
        applyWarrantyLabel: String? = null,
        clearWarrantyLabel: Boolean = false,
        markSold: Boolean = false
    ): Result<Int> {
        val path = "listings"
        return try {
            val uid = requireUserId()
            val activeTargets = listings.filter { it.status == "active" && it.sellerId == uid && it.id.isNotBlank() }
            require(activeTargets.isNotEmpty()) { "Select at least one active listing." }

            val activeDealer = dealerProfile?.takeIf { it.active }
            var totalUpdated = 0

            activeTargets.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { car ->
                    val ref = db.collection("listings").document(car.id)
                    if (markSold) {
                        batch.update(
                            ref,
                            mapOf(
                                "status" to "sold",
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        val updates = mutableMapOf<String, Any?>(
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        if (priceMode != null && priceValue != null && priceValue > 0L) {
                            updates["price"] = BulkInventoryEngine.computeAdjustedPrice(
                                currentPrice = car.price,
                                mode = priceMode,
                                rawValue = priceValue
                            )
                        }
                        if (linkToDealership && activeDealer != null) {
                            updates["sellerType"] = "DEALER"
                            updates["dealerId"] = uid
                            updates["dealerName"] = activeDealer.name.trim().take(80)
                        }
                        if (clearWarrantyLabel) {
                            updates["dealerWarrantyLabel"] = null
                        } else if (!applyWarrantyLabel.isNullOrBlank()) {
                            updates["dealerWarrantyLabel"] = applyWarrantyLabel.trim().take(120)
                        }
                        batch.update(ref, updates)
                    }
                    totalUpdated++
                }
                batch.commit().await()
            }
            Result.success(totalUpdated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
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
        description: String,
        updatedGallerySlots: List<EditableGallerySlot>? = null
    ): Result<Unit> {
        val path = "listings/$listingId"
        return try {
            val uid = requireUserId()
            val cleanDesc = description.trim().take(1000)
            require(price in 100L..10000000L) { "Price must be between $100 and $10,000,000." }
            require(mileage in 0L..2000000L) { "Mileage must be between 0 and 2,000,000." }
            require(condition in MarketplaceConstants.CONDITIONS) { "Unsupported vehicle condition." }
            require(cleanDesc.isNotBlank()) { "Description is required." }

            val listingRef = db.collection("listings").document(listingId)

            if (updatedGallerySlots == null) {
                listingRef.update(
                    mapOf(
                        "price" to price,
                        "mileage" to mileage,
                        "condition" to condition,
                        "description" to cleanDesc,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val existingGallerySnap = listingRef.collection("gallery").get().await()
                val existingSlotIds = existingGallerySnap.documents.map { it.id }.toSet()
                val populatedSlots = GuidedPhotoSlotEngine.populatedSlots(updatedGallerySlots)
                val coverBase64 = GuidedPhotoSlotEngine.effectiveCoverPhotoBase64(populatedSlots)?.take(200000)
                val slotKeys = populatedSlots.map { it.slotType.slotKey }

                val batch = db.batch()
                batch.update(
                    listingRef,
                    mapOf(
                        "price" to price,
                        "mileage" to mileage,
                        "condition" to condition,
                        "description" to cleanDesc,
                        "photoBase64" to coverBase64,
                        "photoCount" to populatedSlots.size.coerceIn(0, GuidedPhotoSlotEngine.MAX_SLOTS),
                        "gallerySlotKeys" to slotKeys,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                GuidedPhotoSlotType.ALL_ORDERED.forEach { slotType ->
                    val slotRef = listingRef.collection("gallery").document(slotType.slotKey)
                    val populated = populatedSlots.firstOrNull { it.slotType == slotType }
                    val cleanPhoto = populated?.photoBase64?.take(180000)
                    when {
                        !cleanPhoto.isNullOrBlank() && slotType.slotKey in existingSlotIds -> {
                            batch.update(
                                slotRef,
                                mapOf(
                                    "slotLabel" to slotType.label.take(40),
                                    "sortOrder" to slotType.sortOrder,
                                    "photoBase64" to cleanPhoto,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                        !cleanPhoto.isNullOrBlank() -> {
                            batch.set(
                                slotRef,
                                mapOf(
                                    "slotId" to slotType.slotKey,
                                    "listingId" to listingId,
                                    "sellerId" to uid,
                                    "slotKey" to slotType.slotKey,
                                    "slotLabel" to slotType.label.take(40),
                                    "sortOrder" to slotType.sortOrder,
                                    "photoBase64" to cleanPhoto,
                                    "createdAt" to FieldValue.serverTimestamp(),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                        slotType.slotKey in existingSlotIds -> {
                            batch.delete(slotRef)
                        }
                    }
                }
                batch.commit().await()
            }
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
