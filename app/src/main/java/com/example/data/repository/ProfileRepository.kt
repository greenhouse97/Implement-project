package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.CarListing
import com.example.data.model.FavoriteListing
import com.example.data.model.FirestorePage
import com.example.data.model.HistoryEntry
import com.example.data.model.JurisdictionRegistrationEngine
import com.example.data.model.RecentSearch
import com.example.data.model.SavedSearch
import com.example.data.model.TrueCostAssumptions
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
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

class ProfileRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, userId)
                }
        )
    }

    suspend fun ensureProfile(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid) { "Authenticated user mismatch." }
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val safeName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Local Lemon Car Member")
                    .take(50)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to user.email?.take(120),
                    "city" to "San Francisco, CA",
                    "bio" to "Local car shopper & seller on Local Lemon Car",
                    "preferredRadiusMiles" to 25L,
                    "notifyMessages" to true,
                    "notifySavedSearches" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        userId: String,
        displayName: String,
        city: String,
        bio: String,
        preferredRadiusMiles: Int,
        notifyMessages: Boolean,
        notifySavedSearches: Boolean
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user profile update." }
            val cleanName = displayName.trim().take(50)
            require(cleanName.isNotBlank()) { "Display name cannot be empty." }
            val cleanCity = city.trim().take(80)
            val cleanBio = bio.trim().take(250)
            val clampedRadius = preferredRadiusMiles.coerceIn(5, 250).toLong()

            db.collection("users").document(userId).update(
                mapOf(
                    "displayName" to cleanName,
                    "city" to cleanCity,
                    "bio" to cleanBio,
                    "preferredRadiusMiles" to clampedRadius,
                    "notifyMessages" to notifyMessages,
                    "notifySavedSearches" to notifySavedSearches,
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

    suspend fun updateNotificationPrefs(
        userId: String,
        notifyMessages: Boolean,
        notifySavedSearches: Boolean
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user notification update." }
            db.collection("users").document(userId).update(
                mapOf(
                    "notifyMessages" to notifyMessages,
                    "notifySavedSearches" to notifySavedSearches,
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

    fun observeTrueCostAssumptions(userId: String): Flow<TrueCostAssumptions?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        val profile = snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        profile?.trueCostAssumptions?.toAssumptions()
                    }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, userId)
                }
        )
    }

    suspend fun saveTrueCostAssumptions(
        userId: String,
        assumptions: TrueCostAssumptions
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user True-Cost preferences update." }
            val stateCode = assumptions.registrationLocation.stateCode.trim().uppercase()
            if (stateCode.isNotEmpty()) {
                val supported = JurisdictionRegistrationEngine.SUPPORTED_STATES.any {
                    it.stateCode.equals(stateCode, ignoreCase = true)
                }
                require(supported) { "Unsupported registration state: $stateCode" }
            }
            val countyName = assumptions.registrationLocation.countyName.trim()
            val cityName = assumptions.registrationLocation.cityName.trim()
            require(countyName.length <= 80) { "County name must be 80 characters or fewer." }
            require(cityName.length <= 80) { "City name must be 80 characters or fewer." }

            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                return Result.failure(
                    IllegalStateException("Your profile is not ready yet. Please retry in a moment.")
                )
            }
            docRef.update(
                mapOf(
                    "trueCostAssumptions" to assumptions.toFirestoreMap(),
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

    suspend fun resetTrueCostAssumptions(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user True-Cost preferences reset." }
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                return Result.success(Unit)
            }
            docRef.update(
                mapOf(
                    "trueCostAssumptions" to FieldValue.delete(),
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

    suspend fun markSellerVerified(userId: String): Result<Unit> {
        val profilePath = "users/$userId"
        val badgePath = "verifiedSellers/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user verification update." }

            val profileRef = db.collection("users").document(uid)
            val badgeRef = db.collection("verifiedSellers").document(uid)

            val profileSnap = profileRef.get().await()
            val existingBadge = badgeRef.get().await()
            val activeListingsSnap = db.collection("listings")
                .whereEqualTo("sellerId", uid)
                .whereEqualTo("status", "active")
                .get()
                .await()

            val writeOps = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()

            if (profileSnap.exists()) {
                writeOps += { batch ->
                    batch.update(
                        profileRef,
                        mapOf(
                            "verifiedSeller" to true,
                            "verifiedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            } else {
                val safeName = (auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
                    ?: "Local Lemon Car Member").take(50)
                val createPayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to auth.currentUser?.email?.take(120),
                    "city" to "San Francisco, CA",
                    "bio" to "Local car shopper & seller on Local Lemon Car",
                    "preferredRadiusMiles" to 25L,
                    "notifyMessages" to true,
                    "notifySavedSearches" to true,
                    "verifiedSeller" to true,
                    "verifiedAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                writeOps += { batch -> batch.set(profileRef, createPayload) }
            }

            if (existingBadge.exists()) {
                writeOps += { batch ->
                    batch.update(
                        badgeRef,
                        mapOf(
                            "verified" to true,
                            "verifiedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            } else {
                writeOps += { batch ->
                    batch.set(
                        badgeRef,
                        mapOf(
                            "sellerId" to uid,
                            "verified" to true,
                            "verifiedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            activeListingsSnap.documents.forEach { doc ->
                writeOps += { batch ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "sellerVerified" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            writeOps.chunked(BATCH_CHUNK_SIZE).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { op -> op(batch) }
                batch.commit().await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$profilePath / $badgePath")
            Result.failure(e)
        }
    }

    fun observeFavoritesPage(
        userId: String,
        pageSize: Int = DEFAULT_PAGE_SIZE
    ): Flow<FirestorePage<FavoriteListing>> = flow {
        val path = "users/$userId/favorites"
        emitAll(
            db.collection("users").document(userId).collection("favorites")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(pageSize.toLong())
                .snapshots()
                .map { snapshot ->
                    val items = snapshot.toObjects(
                        FavoriteListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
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

    suspend fun loadMoreFavorites(
        userId: String,
        cursor: DocumentSnapshot,
        pageSize: Int = DEFAULT_PAGE_SIZE
    ): Result<FirestorePage<FavoriteListing>> {
        val path = "users/$userId/favorites"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user favorite query." }
            val snapshot = db.collection("users").document(userId).collection("favorites")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(cursor)
                .limit(pageSize.toLong())
                .get()
                .await()
            val items = snapshot.toObjects(
                FavoriteListing::class.java,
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

    suspend fun toggleFavorite(
        userId: String,
        listing: CarListing,
        isCurrentlyFavorite: Boolean
    ): Result<Unit> {
        val path = "users/$userId/favorites/${listing.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user favorite toggle." }
            require(listing.id.isNotBlank()) { "Listing ID cannot be blank." }
            val docRef = db.collection("users").document(userId)
                .collection("favorites").document(listing.id)
            val saveDocId = com.example.data.model.ListingPerformanceEngine.saveDocumentId(listing.id, userId)
            val saveRef = db.collection("listingSaves").document(saveDocId)

            val batch = db.batch()
            if (isCurrentlyFavorite) {
                batch.delete(docRef)
                batch.delete(saveRef)
            } else {
                // Omit photoBase64 to avoid duplicating up to 200KB base64 blobs across favorite docs
                val payload = mapOf(
                    "listingId" to listing.id,
                    "title" to listing.title.take(120),
                    "price" to listing.price,
                    "year" to listing.year,
                    "mileage" to listing.mileage,
                    "city" to listing.city.take(80),
                    "latitude" to listing.latitude,
                    "longitude" to listing.longitude,
                    "imageKey" to listing.imageKey.take(40),
                    "sellerId" to listing.sellerId,
                    "sellerName" to listing.sellerName.take(50),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(docRef, payload)
                if (com.example.data.model.ListingPerformanceEngine.shouldTrackSave(listing, userId)) {
                    val nowMs = System.currentTimeMillis()
                    val savePayload = mapOf(
                        "listingId" to listing.id,
                        "sellerId" to listing.sellerId,
                        "dayKey" to com.example.data.model.ListingPerformanceEngine.dayKeyFromEpochMs(nowMs),
                        "epochDay" to com.example.data.model.ListingPerformanceEngine.epochDayFromEpochMs(nowMs),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    batch.set(saveRef, savePayload)
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFavorite(userId: String, listingId: String): Result<Unit> {
        val path = "users/$userId/favorites/$listingId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user favorite delete." }
            val favRef = db.collection("users").document(userId)
                .collection("favorites").document(listingId)
            val saveRef = db.collection("listingSaves").document(
                com.example.data.model.ListingPerformanceEngine.saveDocumentId(listingId, userId)
            )
            val batch = db.batch()
            batch.delete(favRef)
            batch.delete(saveRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeHistoryPage(
        userId: String,
        pageSize: Int = DEFAULT_PAGE_SIZE
    ): Flow<FirestorePage<HistoryEntry>> = flow {
        val path = "users/$userId/history"
        emitAll(
            db.collection("users").document(userId).collection("history")
                .orderBy("viewedAt", Query.Direction.DESCENDING)
                .limit(pageSize.toLong())
                .snapshots()
                .map { snapshot ->
                    val items = snapshot.toObjects(
                        HistoryEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.viewedAt ?: it.createdAt ?: Timestamp(0, 0) }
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

    suspend fun loadMoreHistory(
        userId: String,
        cursor: DocumentSnapshot,
        pageSize: Int = DEFAULT_PAGE_SIZE
    ): Result<FirestorePage<HistoryEntry>> {
        val path = "users/$userId/history"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user history query." }
            val snapshot = db.collection("users").document(userId).collection("history")
                .orderBy("viewedAt", Query.Direction.DESCENDING)
                .startAfter(cursor)
                .limit(pageSize.toLong())
                .get()
                .await()
            val items = snapshot.toObjects(
                HistoryEntry::class.java,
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

    suspend fun recordHistoryView(userId: String, listing: CarListing): Result<Unit> {
        val path = "users/$userId/history/${listing.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user history write." }
            require(listing.id.isNotBlank()) { "Listing ID cannot be blank." }
            val docRef = db.collection("users").document(userId)
                .collection("history").document(listing.id)
            val existing = docRef.get().await()
            if (existing.exists()) {
                // Omit photoBase64 to avoid duplicating base64 image payloads in history docs
                val updateMap = mapOf(
                    "title" to listing.title.take(120),
                    "price" to listing.price,
                    "year" to listing.year,
                    "mileage" to listing.mileage,
                    "city" to listing.city.take(80),
                    "imageKey" to listing.imageKey.take(40),
                    "sellerName" to listing.sellerName.take(50),
                    "viewedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updateMap).await()
            } else {
                val createMap = mapOf(
                    "listingId" to listing.id,
                    "title" to listing.title.take(120),
                    "price" to listing.price,
                    "year" to listing.year,
                    "mileage" to listing.mileage,
                    "city" to listing.city.take(80),
                    "imageKey" to listing.imageKey.take(40),
                    "sellerId" to listing.sellerId,
                    "sellerName" to listing.sellerName.take(50),
                    "viewedAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun clearHistory(userId: String): Result<Unit> {
        val path = "users/$userId/history"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user history clear." }
            val docs = db.collection("users").document(userId)
                .collection("history").get().await()
            deleteReferencesInChunks(docs.documents.map { it.reference })
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeSavedSearches(userId: String): Flow<List<SavedSearch>> = flow {
        val path = "users/$userId/savedSearches"
        emitAll(
            db.collection("users").document(userId).collection("savedSearches")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25L)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedSearch::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                }
        )
    }

    suspend fun createSavedSearch(
        userId: String,
        label: String,
        locationLabel: String? = null,
        make: String? = null,
        model: String? = null,
        keyword: String,
        bodyType: String,
        minPrice: Long? = null,
        maxPrice: Long,
        maxMileage: Long? = null,
        transmission: String? = null,
        fuelType: String? = null,
        drivetrain: String? = null,
        minMpg: Int? = null,
        radiusMiles: Int,
        centerLat: Double,
        centerLng: Double
    ): Result<Unit> {
        val path = "users/$userId/savedSearches"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user saved search write." }
            val docRef = db.collection("users").document(userId)
                .collection("savedSearches").document()
            val cleanMinPrice = minPrice?.takeIf { it > 0L }?.coerceIn(0L, 10000000L)
            val cleanMaxPrice = maxPrice.coerceIn(1000L, 10000000L)
            val cleanLocationLabel = locationLabel?.trim()?.takeIf { it.isNotBlank() }?.take(80)
            val cleanMake = make?.trim()?.takeIf { it.isNotBlank() }?.take(40)
            val cleanModel = model?.trim()?.takeIf { it.isNotBlank() }?.take(40)
            val cleanMaxMileage = maxMileage?.takeIf { it in 1L..199999L }
            val cleanTransmission = transmission?.takeIf { it != "All" }
            val cleanFuelType = fuelType?.takeIf { it != "All" }
            val cleanDrivetrain = drivetrain?.takeIf { it != "All" }
            val cleanMinMpg = minMpg?.takeIf { it > 0 }?.toLong()

            val payload = mapOf(
                "userId" to uid,
                "label" to label.trim().take(80).ifBlank { "Local Car Alert" },
                "locationLabel" to cleanLocationLabel,
                "make" to cleanMake,
                "model" to cleanModel,
                "keyword" to keyword.trim().take(60),
                "bodyType" to bodyType,
                "minPrice" to cleanMinPrice,
                "maxPrice" to cleanMaxPrice,
                "maxMileage" to cleanMaxMileage,
                "transmission" to cleanTransmission,
                "fuelType" to cleanFuelType,
                "drivetrain" to cleanDrivetrain,
                "minMpg" to cleanMinMpg,
                "radiusMiles" to radiusMiles.coerceIn(5, 250).toLong(),
                "centerLat" to centerLat,
                "centerLng" to centerLng,
                "alertsEnabled" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSavedSearchAlert(userId: String, searchId: String, enabled: Boolean): Result<Unit> {
        val path = "users/$userId/savedSearches/$searchId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user saved search update." }
            db.collection("users").document(userId)
                .collection("savedSearches").document(searchId)
                .update(
                    mapOf(
                        "alertsEnabled" to enabled,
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

    suspend fun deleteSavedSearch(userId: String, searchId: String): Result<Unit> {
        val path = "users/$userId/savedSearches/$searchId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user saved search delete." }
            db.collection("users").document(userId)
                .collection("savedSearches").document(searchId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeRecentSearches(userId: String): Flow<List<RecentSearch>> = flow {
        val path = "users/$userId/recentSearches"
        emitAll(
            db.collection("users").document(userId).collection("recentSearches")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(10L)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RecentSearch::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                }
        )
    }

    suspend fun recordRecentSearch(userId: String, rawQuery: String): Result<Unit> {
        val cleanQuery = rawQuery.trim().take(60)
        if (cleanQuery.length < 2) return Result.success(Unit)
        val slug = cleanQuery.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(64)
            .ifBlank { "q_${cleanQuery.hashCode().toUInt()}" }
        val path = "users/$userId/recentSearches/$slug"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user recent search write." }
            val docRef = db.collection("users").document(userId)
                .collection("recentSearches").document(slug)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "query" to cleanQuery,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "query" to cleanQuery,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRecentSearch(userId: String, searchId: String): Result<Unit> {
        val path = "users/$userId/recentSearches/$searchId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user recent search delete." }
            db.collection("users").document(userId)
                .collection("recentSearches").document(searchId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearRecentSearches(userId: String): Result<Unit> {
        val path = "users/$userId/recentSearches"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user recent searches clear." }
            val docs = db.collection("users").document(userId)
                .collection("recentSearches").get().await()
            deleteReferencesInChunks(docs.documents.map { it.reference })
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun deleteReferencesInChunks(refs: List<DocumentReference>) {
        if (refs.isEmpty()) return
        refs.chunked(BATCH_CHUNK_SIZE).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { batch.delete(it) }
            batch.commit().await()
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
        const val DEFAULT_PAGE_SIZE = 20
        private const val BATCH_CHUNK_SIZE = 450
    }
}
