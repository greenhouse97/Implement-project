package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AuctionAttendee
import com.example.data.model.AuctionProxyBid
import com.example.data.model.AuctionProxyEngine
import com.example.data.model.AuctionStatus
import com.example.data.model.AuctionType
import com.example.data.model.VehicleAuction
import com.example.data.model.VehicleBid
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AuctionRepository(
    private val db: FirebaseFirestore? = null,
    private val auth: FirebaseAuth? = null
) {
    private val resolvedAuth: FirebaseAuth? by lazy {
        auth ?: if (db != null) Firebase.auth else null
    }
    private val _localAuctions = MutableStateFlow(
        if (db == null) createInitialSeedAuctions() else emptyList()
    )
    private val _localProxyBids = MutableStateFlow<Map<String, List<AuctionProxyBid>>>(emptyMap())
    private val _cachedFirestoreAuctions = MutableStateFlow<List<VehicleAuction>>(emptyList())

    private fun requireUserId(): String =
        resolvedAuth?.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in to interact with live auctions.")

    val auctions: Flow<List<VehicleAuction>> = if (db == null) {
        _localAuctions
    } else {
        flow {
            val path = "auctions"
            emitAll(
                db.collection(path)
                    .orderBy("updatedAt", Query.Direction.DESCENDING)
                    .limit(30L)
                    .snapshots()
                    .map { snapshot ->
                        val parsed = snapshot.documents.mapNotNull { it.toVehicleAuction() }
                        _cachedFirestoreAuctions.value = parsed
                        parsed
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && resolvedAuth?.currentUser != null) {
                            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                        }
                        throw error
                    }
            )
        }
    }

    fun observeAuction(auctionId: String): Flow<VehicleAuction?> =
        auctions.map { list -> list.firstOrNull { it.id == auctionId } }

    fun getAuction(auctionId: String): VehicleAuction? =
        if (db == null) {
            _localAuctions.value.firstOrNull { it.id == auctionId }
        } else {
            _cachedFirestoreAuctions.value.firstOrNull { it.id == auctionId }
        }

    fun observeMyProxyBids(userId: String): Flow<Map<String, AuctionProxyBid>> {
        if (userId.isBlank()) return MutableStateFlow(emptyMap())
        if (db == null) {
            return _localProxyBids.map { allByAuction ->
                allByAuction.mapNotNull { (auctionId, entries) ->
                    entries.firstOrNull { it.userId == userId }?.let { auctionId to it }
                }.toMap()
            }
        }
        return flow {
            val path = "users/$userId/auctionProxyBids"
            emitAll(
                db.collection("users")
                    .document(userId)
                    .collection("auctionProxyBids")
                    .limit(30L)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.documents.mapNotNull { doc ->
                            val auctionId = doc.getString("auctionId")?.takeIf { it.isNotBlank() } ?: doc.id
                            val uid = doc.getString("userId")?.takeIf { it.isNotBlank() } ?: userId
                            val maxBid = doc.getLong("maxBidUsd") ?: return@mapNotNull null
                            val enabled = doc.getBoolean("enabled") ?: true
                            val bidderName = doc.getString("bidderName").orEmpty()
                            val updatedAtMs = (doc.get("updatedAt") as? Timestamp)?.toDate()?.time
                                ?: System.currentTimeMillis()
                            auctionId to AuctionProxyBid(
                                userId = uid,
                                auctionId = auctionId,
                                bidderName = bidderName,
                                maxBidUsd = maxBid,
                                enabled = enabled,
                                updatedAtMillis = updatedAtMs
                            )
                        }.toMap()
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && resolvedAuth?.currentUser?.uid == userId) {
                            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                        }
                        throw error
                    }
            )
        }
    }

    suspend fun setProxyBid(
        auctionId: String,
        bidderId: String,
        bidderName: String,
        maxBidUsd: Long,
        enabled: Boolean = true
    ): Result<AuctionProxyBid> {
        val cleanAuctionId = auctionId.trim()
        if (cleanAuctionId.isBlank()) {
            return Result.failure(IllegalArgumentException("Auction ID is required."))
        }
        if (enabled && (maxBidUsd < 100L || maxBidUsd > 10_000_000L)) {
            return Result.failure(IllegalArgumentException("Proxy max bid must be between $100 and $10,000,000."))
        }
        val cleanName = bidderName.trim().ifBlank { "Auto-Bidder" }.take(50)
        val record = AuctionProxyBid(
            userId = bidderId,
            auctionId = cleanAuctionId,
            bidderName = cleanName,
            maxBidUsd = maxBidUsd.coerceIn(100L, 10_000_000L),
            enabled = enabled,
            updatedAtMillis = System.currentTimeMillis()
        )

        if (db == null) {
            _localProxyBids.update { map ->
                val list = map[cleanAuctionId].orEmpty().filterNot { it.userId == bidderId }
                map + (cleanAuctionId to (list + record))
            }
            if (enabled) {
                val target = getAuction(cleanAuctionId)
                val autoAmount = target?.let { AuctionProxyEngine.computeAutoCounterBidUsd(it, record) }
                if (autoAmount != null) {
                    placeBid(
                        auctionId = cleanAuctionId,
                        bidderId = bidderId,
                        bidderName = cleanName,
                        amountUsd = autoAmount,
                        isOnline = true,
                        isAutoProxy = true
                    )
                }
            }
            return Result.success(record)
        }

        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (uid != bidderId) {
            return Result.failure(IllegalStateException("Authenticated user mismatch."))
        }

        val path = "users/$uid/auctionProxyBids/$cleanAuctionId"
        return try {
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "auctionId" to cleanAuctionId,
                "bidderName" to cleanName,
                "maxBidUsd" to record.maxBidUsd,
                "enabled" to enabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users")
                .document(uid)
                .collection("auctionProxyBids")
                .document(cleanAuctionId)
                .set(payload)
                .await()
            Result.success(record)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun placeBid(
        auctionId: String,
        bidderId: String,
        bidderName: String,
        amountUsd: Long,
        isOnline: Boolean = true,
        isAutoProxy: Boolean = false
    ): Result<Pair<VehicleAuction, Boolean>> {
        if (db == null) {
            return placeLocalBid(
                auctionId = auctionId,
                bidderId = bidderId,
                bidderName = bidderName,
                amountUsd = amountUsd,
                isOnline = isOnline,
                isAutoProxy = isAutoProxy
            )
        }

        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (uid != bidderId) {
            return Result.failure(IllegalStateException("Authenticated user mismatch."))
        }
        if (amountUsd < 100L || amountUsd > 10_000_000L) {
            return Result.failure(IllegalArgumentException("Bid must be between $100 and $10,000,000."))
        }

        val path = "auctions/$auctionId"
        val cleanName = bidderName.trim().ifBlank { "Buyer" }.take(50)
        return try {
            val docRef = db.collection("auctions").document(auctionId)
            val resultPair = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val auction = snap.toVehicleAuction()
                    ?: throw NoSuchElementException("Auction not found.")
                val now = System.currentTimeMillis()
                if (auction.sellerId == uid) {
                    throw IllegalStateException("Sellers cannot bid on their own auction.")
                }
                if (auction.effectiveStatus(now) != AuctionStatus.LIVE) {
                    throw IllegalStateException("This auction is no longer accepting live bids.")
                }
                val requiredMin = auction.minNextBidUsd
                if (amountUsd < requiredMin) {
                    throw IllegalArgumentException("Bid of $$amountUsd is below minimum required bid of $$requiredMin.")
                }

                var newEndTime = auction.endTimeMillis
                var antiSnipingTriggered = false
                val remainingSeconds = (auction.endTimeMillis - now) / 1000L
                if (remainingSeconds in 1..auction.antiSnipingWindowSeconds) {
                    newEndTime = now + (auction.antiSnipingWindowSeconds * 1000L)
                    antiSnipingTriggered = true
                }

                val paddle = auction.attendees.firstOrNull { it.userId == uid }?.paddleNumber
                val newBid = VehicleBid(
                    bidId = UUID.randomUUID().toString(),
                    auctionId = auctionId,
                    bidderId = uid,
                    bidderName = cleanName,
                    amountUsd = amountUsd,
                    timestampMillis = now,
                    paddleNumber = paddle,
                    isOnline = isOnline,
                    isAutoProxy = isAutoProxy
                )
                val updatedBids = (listOf(newBid) + auction.bids).take(40)
                val updates = hashMapOf<String, Any>(
                    "currentHighBidUsd" to amountUsd,
                    "highBidderId" to uid,
                    "highBidderName" to cleanName,
                    "totalBidsCount" to (auction.totalBidsCount + 1),
                    "endTimeMillis" to newEndTime,
                    "bids" to updatedBids.map { it.toMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.update(docRef, updates)

                val updatedAuction = auction.copy(
                    currentHighBidUsd = amountUsd,
                    highBidderId = uid,
                    highBidderName = cleanName,
                    totalBidsCount = auction.totalBidsCount + 1,
                    endTimeMillis = newEndTime,
                    bids = updatedBids
                )
                updatedAuction to antiSnipingTriggered
            }.await()
            Result.success(resultPair)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e is FirebaseFirestoreException) {
                handleFirestoreError(e, OperationType.UPDATE, path)
            }
            Result.failure(e)
        }
    }

    private fun placeLocalBid(
        auctionId: String,
        bidderId: String,
        bidderName: String,
        amountUsd: Long,
        isOnline: Boolean,
        isAutoProxy: Boolean
    ): Result<Pair<VehicleAuction, Boolean>> {
        var antiSnipingTriggered = false
        var updatedAuction: VehicleAuction? = null

        val target = _localAuctions.value.firstOrNull { it.id == auctionId }
            ?: return Result.failure(NoSuchElementException("Auction not found"))
        val now = System.currentTimeMillis()
        if (target.sellerId == bidderId) {
            return Result.failure(IllegalStateException("Sellers cannot bid on their own auction."))
        }
        if (amountUsd < target.minNextBidUsd) {
            return Result.failure(
                IllegalArgumentException("Bid of $$amountUsd is below the minimum required bid of $${target.minNextBidUsd}")
            )
        }
        if (target.effectiveStatus(now) != AuctionStatus.LIVE) {
            return Result.failure(IllegalStateException("This auction has already ended."))
        }

        val leaderProxy = _localProxyBids.value[auctionId]
            ?.firstOrNull { it.userId == target.highBidderId && it.enabled }
        val resolution = if (!isAutoProxy) {
            AuctionProxyEngine.resolveManualBidAgainstProxy(
                auction = target,
                incomingBidderId = bidderId,
                incomingBidderName = bidderName,
                incomingBidUsd = amountUsd,
                existingLeaderProxy = leaderProxy
            )
        } else {
            null
        }

        _localAuctions.update { list ->
            list.map { auction ->
                if (auction.id != auctionId) {
                    auction
                } else {
                    var newEndTime = auction.endTimeMillis
                    val remainingSeconds = (auction.endTimeMillis - now) / 1000L
                    if (remainingSeconds in 1..auction.antiSnipingWindowSeconds) {
                        newEndTime = now + (auction.antiSnipingWindowSeconds * 1000L)
                        antiSnipingTriggered = true
                    }

                    val paddle = auction.attendees.firstOrNull { it.userId == bidderId }?.paddleNumber
                    val incomingBid = VehicleBid(
                        bidId = UUID.randomUUID().toString(),
                        auctionId = auctionId,
                        bidderId = bidderId,
                        bidderName = bidderName,
                        amountUsd = amountUsd,
                        timestampMillis = now,
                        paddleNumber = paddle,
                        isOnline = isOnline,
                        isAutoProxy = isAutoProxy
                    )

                    val resultingBids = if (resolution != null && resolution.autoCounterBidPlaced) {
                        val counterPaddle = auction.attendees.firstOrNull { it.userId == resolution.winningBidderId }?.paddleNumber
                        val counterBid = VehicleBid(
                            bidId = UUID.randomUUID().toString(),
                            auctionId = auctionId,
                            bidderId = resolution.winningBidderId,
                            bidderName = resolution.winningBidderName,
                            amountUsd = resolution.winningAmountUsd,
                            timestampMillis = now + 1L,
                            paddleNumber = counterPaddle,
                            isOnline = true,
                            isAutoProxy = true
                        )
                        listOf(counterBid, incomingBid) + auction.bids
                    } else {
                        listOf(incomingBid) + auction.bids
                    }.take(40)

                    val finalWinnerId = resolution?.winningBidderId ?: bidderId
                    val finalWinnerName = resolution?.winningBidderName ?: bidderName
                    val finalHighBid = resolution?.winningAmountUsd ?: amountUsd
                    val bidDelta = if (resolution != null && resolution.autoCounterBidPlaced) 2 else 1

                    val updated = auction.copy(
                        currentHighBidUsd = finalHighBid,
                        highBidderId = finalWinnerId,
                        highBidderName = finalWinnerName,
                        totalBidsCount = auction.totalBidsCount + bidDelta,
                        endTimeMillis = newEndTime,
                        bids = resultingBids
                    )
                    updatedAuction = updated
                    updated
                }
            }
        }

        return if (updatedAuction != null) {
            Result.success(Pair(updatedAuction!!, antiSnipingTriggered))
        } else {
            Result.failure(NoSuchElementException("Auction not found"))
        }
    }

    suspend fun rsvpAttendee(
        auctionId: String,
        userId: String,
        displayName: String
    ): Result<AuctionAttendee> {
        if (db == null) {
            var resolvedAttendee: AuctionAttendee? = null
            _localAuctions.update { list ->
                list.map { auction ->
                    if (auction.id == auctionId) {
                        val existing = auction.attendees.firstOrNull { it.userId == userId }
                        if (existing != null) {
                            resolvedAttendee = existing
                            auction
                        } else {
                            val nextPaddle = 100 + auction.attendees.size + 1
                            val newAttendee = AuctionAttendee(
                                userId = userId,
                                displayName = displayName.ifBlank { "Buyer Paddle #$nextPaddle" },
                                paddleNumber = nextPaddle,
                                rsvpTimestampMillis = System.currentTimeMillis(),
                                isCheckedIn = true
                            )
                            resolvedAttendee = newAttendee
                            auction.copy(attendees = auction.attendees + newAttendee)
                        }
                    } else {
                        auction
                    }
                }
            }
            return resolvedAttendee?.let { Result.success(it) }
                ?: Result.failure(NoSuchElementException("Auction not found"))
        }

        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "auctions/$auctionId"
        return try {
            val docRef = db.collection("auctions").document(auctionId)
            val attendee = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val auction = snap.toVehicleAuction()
                    ?: throw NoSuchElementException("Auction not found.")
                val existing = auction.attendees.firstOrNull { it.userId == uid }
                if (existing != null) {
                    existing
                } else {
                    val nextPaddle = 100 + auction.attendees.size + 1
                    val newAttendee = AuctionAttendee(
                        userId = uid,
                        displayName = displayName.trim().ifBlank { "Buyer Paddle #$nextPaddle" }.take(50),
                        paddleNumber = nextPaddle,
                        rsvpTimestampMillis = System.currentTimeMillis(),
                        isCheckedIn = true
                    )
                    val updatedAttendees = (auction.attendees + newAttendee).take(60)
                    tx.update(
                        docRef,
                        mapOf(
                            "attendees" to updatedAttendees.map { it.toMap() },
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    newAttendee
                }
            }.await()
            Result.success(attendee)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e is FirebaseFirestoreException) {
                handleFirestoreError(e, OperationType.UPDATE, path)
            }
            Result.failure(e)
        }
    }

    suspend fun hostAuction(auction: VehicleAuction): Result<VehicleAuction> {
        if (auction.vehicleTitle.isBlank()) {
            return Result.failure(IllegalArgumentException("Vehicle title is required"))
        }
        if (auction.startingBidUsd < 100L) {
            return Result.failure(IllegalArgumentException("Starting bid must be at least $100"))
        }

        val cleanId = auction.id.trim().takeIf { it.isNotEmpty() }
            ?: "auction_${UUID.randomUUID().toString().replace("-", "").take(16)}"

        if (db == null) {
            val finalizedAuction = auction.copy(
                id = cleanId,
                currentHighBidUsd = auction.startingBidUsd
            )
            _localAuctions.update { current ->
                listOf(finalizedAuction) + current.filter { it.id != finalizedAuction.id }
            }
            return Result.success(finalizedAuction)
        }

        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        val finalized = auction.copy(
            id = cleanId,
            sellerId = uid,
            sellerName = auction.sellerName.trim().ifBlank { "Seller" }.take(50),
            vehicleTitle = auction.vehicleTitle.trim().take(120),
            vehicleCity = auction.vehicleCity.trim().ifBlank { "Local" }.take(80),
            startingBidUsd = auction.startingBidUsd.coerceIn(100L, 10_000_000L),
            currentHighBidUsd = auction.startingBidUsd.coerceIn(100L, 10_000_000L),
            totalBidsCount = 0,
            status = AuctionStatus.LIVE,
            bidIncrementUsd = auction.bidIncrementUsd.coerceIn(50L, 50_000L),
            note = auction.note.trim().take(500)
        )

        val path = "auctions/$cleanId"
        return try {
            val payload = hashMapOf<String, Any?>(
                "auctionId" to cleanId,
                "listingId" to finalized.listingId.take(128),
                "sellerId" to uid,
                "sellerName" to finalized.sellerName,
                "sellerVerified" to finalized.sellerVerified,
                "vehicleTitle" to finalized.vehicleTitle,
                "vehicleYear" to finalized.vehicleYear.coerceIn(1950L, 2030L),
                "vehicleImageKey" to finalized.vehicleImageKey.ifBlank { "sedan" }.take(40),
                "vehiclePrice" to finalized.vehiclePrice.coerceIn(0L, 10_000_000L),
                "vehicleMileage" to finalized.vehicleMileage.coerceIn(0L, 2_000_000L),
                "vehicleCity" to finalized.vehicleCity,
                "startingBidUsd" to finalized.startingBidUsd,
                "reservePriceUsd" to finalized.reservePriceUsd?.coerceIn(100L, 10_000_000L),
                "currentHighBidUsd" to finalized.currentHighBidUsd,
                "highBidderId" to null,
                "highBidderName" to null,
                "totalBidsCount" to 0,
                "auctionType" to finalized.auctionType.key,
                "status" to AuctionStatus.LIVE.key,
                "startTimeMillis" to finalized.startTimeMillis,
                "endTimeMillis" to finalized.endTimeMillis,
                "antiSnipingWindowSeconds" to finalized.antiSnipingWindowSeconds.coerceIn(30, 600),
                "bidIncrementUsd" to finalized.bidIncrementUsd,
                "venueName" to finalized.venueName?.trim()?.take(120),
                "venueAddress" to finalized.venueAddress?.trim()?.take(160),
                "eventDateLabel" to finalized.eventDateLabel?.trim()?.take(120),
                "attendees" to emptyList<Map<String, Any?>>(),
                "bids" to emptyList<Map<String, Any?>>(),
                "note" to finalized.note,
                "closingRoomId" to null,
                "acceptedBidUsd" to null,
                "acceptedAtMillis" to null,
                "winningBuyerId" to null,
                "winningBuyerName" to null,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            db.collection("auctions").document(cleanId).set(payload).await()
            Result.success(finalized)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptBidForClosingRoom(
        auctionId: String,
        closingRoomId: String,
        acceptedBidUsd: Long,
        winningBuyerId: String,
        winningBuyerName: String
    ): Result<VehicleAuction> {
        val now = System.currentTimeMillis()
        val cleanRoomId = closingRoomId.trim().take(128)
        val cleanBuyerName = winningBuyerName.trim().ifBlank { "Winning Buyer" }.take(50)

        if (db == null) {
            var updated: VehicleAuction? = null
            _localAuctions.update { list ->
                list.map { auction ->
                    if (auction.id == auctionId) {
                        val next = auction.copy(
                            status = AuctionStatus.ACCEPTED_TO_CLOSING,
                            closingRoomId = cleanRoomId,
                            acceptedBidUsd = acceptedBidUsd,
                            acceptedAtMillis = now,
                            winningBuyerId = winningBuyerId,
                            winningBuyerName = cleanBuyerName
                        )
                        updated = next
                        next
                    } else {
                        auction
                    }
                }
            }
            return updated?.let { Result.success(it) }
                ?: Result.failure(NoSuchElementException("Auction not found"))
        }

        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "auctions/$auctionId"
        return try {
            val docRef = db.collection("auctions").document(auctionId)
            val updated = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val auction = snap.toVehicleAuction()
                    ?: throw NoSuchElementException("Auction not found.")
                val winnerId = auction.highBidderId ?: winningBuyerId
                if (winnerId.isBlank()) {
                    throw IllegalStateException("Wait for at least one valid bid before opening a closing room.")
                }
                val isSeller = auction.sellerId == uid
                val isWinner = winnerId == uid
                if (!isSeller && !isWinner) {
                    throw IllegalStateException("Only the seller or winning bidder can accept this auction into a closing room.")
                }
                if (!auction.closingRoomId.isNullOrBlank()) {
                    return@runTransaction auction
                }
                val updates = hashMapOf<String, Any>(
                    "status" to AuctionStatus.ACCEPTED_TO_CLOSING.key,
                    "closingRoomId" to cleanRoomId,
                    "acceptedBidUsd" to auction.currentHighBidUsd,
                    "acceptedAtMillis" to now,
                    "winningBuyerId" to winnerId,
                    "winningBuyerName" to (auction.highBidderName ?: cleanBuyerName).take(50),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.update(docRef, updates)
                auction.copy(
                    status = AuctionStatus.ACCEPTED_TO_CLOSING,
                    closingRoomId = cleanRoomId,
                    acceptedBidUsd = auction.currentHighBidUsd,
                    acceptedAtMillis = now,
                    winningBuyerId = winnerId,
                    winningBuyerName = auction.highBidderName ?: cleanBuyerName
                )
            }.await()
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e is FirebaseFirestoreException) {
                handleFirestoreError(e, OperationType.UPDATE, path)
            }
            Result.failure(e)
        }
    }

    private fun VehicleBid.toMap(): Map<String, Any?> = mapOf(
        "bidId" to bidId,
        "auctionId" to auctionId,
        "bidderId" to bidderId,
        "bidderName" to bidderName.take(50),
        "amountUsd" to amountUsd,
        "timestampMillis" to timestampMillis,
        "paddleNumber" to paddleNumber,
        "isOnline" to isOnline,
        "isAutoProxy" to isAutoProxy
    )

    private fun AuctionAttendee.toMap(): Map<String, Any?> = mapOf(
        "userId" to userId,
        "displayName" to displayName.take(50),
        "paddleNumber" to paddleNumber,
        "rsvpTimestampMillis" to rsvpTimestampMillis,
        "isCheckedIn" to isCheckedIn
    )

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.toVehicleAuction(): VehicleAuction? {
        if (!exists()) return null
        val auctionId = getString("auctionId")?.takeIf { it.isNotBlank() } ?: id
        val sellerId = getString("sellerId").orEmpty()
        val vehicleTitle = getString("vehicleTitle").orEmpty()
        if (sellerId.isBlank() || vehicleTitle.isBlank()) return null

        val rawBids = (get("bids") as? List<Map<String, Any?>>).orEmpty()
        val parsedBids = rawBids.mapNotNull { m ->
            val bidId = (m["bidId"] as? String) ?: return@mapNotNull null
            val bidderId = (m["bidderId"] as? String) ?: return@mapNotNull null
            val amount = (m["amountUsd"] as? Number)?.toLong() ?: return@mapNotNull null
            VehicleBid(
                bidId = bidId,
                auctionId = (m["auctionId"] as? String) ?: auctionId,
                bidderId = bidderId,
                bidderName = (m["bidderName"] as? String).orEmpty(),
                amountUsd = amount,
                timestampMillis = (m["timestampMillis"] as? Number)?.toLong() ?: 0L,
                paddleNumber = (m["paddleNumber"] as? Number)?.toInt(),
                isOnline = (m["isOnline"] as? Boolean) ?: true,
                isAutoProxy = (m["isAutoProxy"] as? Boolean) ?: false
            )
        }

        val rawAttendees = (get("attendees") as? List<Map<String, Any?>>).orEmpty()
        val parsedAttendees = rawAttendees.mapNotNull { m ->
            val uid = (m["userId"] as? String) ?: return@mapNotNull null
            AuctionAttendee(
                userId = uid,
                displayName = (m["displayName"] as? String).orEmpty(),
                paddleNumber = (m["paddleNumber"] as? Number)?.toInt() ?: 1,
                rsvpTimestampMillis = (m["rsvpTimestampMillis"] as? Number)?.toLong() ?: 0L,
                isCheckedIn = (m["isCheckedIn"] as? Boolean) ?: true
            )
        }

        return VehicleAuction(
            id = auctionId,
            listingId = getString("listingId").orEmpty(),
            sellerId = sellerId,
            sellerName = getString("sellerName").orEmpty(),
            sellerVerified = getBoolean("sellerVerified") ?: false,
            vehicleTitle = vehicleTitle,
            vehicleYear = getLong("vehicleYear") ?: 2022L,
            vehicleImageKey = getString("vehicleImageKey") ?: "sedan",
            vehiclePrice = getLong("vehiclePrice") ?: 0L,
            vehicleMileage = getLong("vehicleMileage") ?: 0L,
            vehicleCity = getString("vehicleCity").orEmpty(),
            startingBidUsd = getLong("startingBidUsd") ?: 1000L,
            reservePriceUsd = getLong("reservePriceUsd"),
            currentHighBidUsd = getLong("currentHighBidUsd") ?: 1000L,
            highBidderId = getString("highBidderId"),
            highBidderName = getString("highBidderName"),
            totalBidsCount = (getLong("totalBidsCount") ?: 0L).toInt(),
            auctionType = AuctionType.fromKey(getString("auctionType")),
            status = AuctionStatus.fromKey(getString("status")),
            startTimeMillis = getLong("startTimeMillis") ?: 0L,
            endTimeMillis = getLong("endTimeMillis") ?: 0L,
            antiSnipingWindowSeconds = (getLong("antiSnipingWindowSeconds") ?: 120L).toInt(),
            bidIncrementUsd = getLong("bidIncrementUsd") ?: 250L,
            venueName = getString("venueName"),
            venueAddress = getString("venueAddress"),
            eventDateLabel = getString("eventDateLabel"),
            attendees = parsedAttendees,
            bids = parsedBids,
            note = getString("note").orEmpty(),
            closingRoomId = getString("closingRoomId"),
            acceptedBidUsd = getLong("acceptedBidUsd"),
            acceptedAtMillis = getLong("acceptedAtMillis"),
            winningBuyerId = getString("winningBuyerId"),
            winningBuyerName = getString("winningBuyerName")
        )
    }

    companion object {
        fun createInitialSeedAuctions(now: Long = System.currentTimeMillis()): List<VehicleAuction> {
            val hourMs = 3_600_000L

            val teslaBids = listOf(
                VehicleBid(
                    bidId = "bid_tsla_4",
                    auctionId = "auction_tesla_m3",
                    bidderId = "bidder_sammy",
                    bidderName = "Sammy K.",
                    amountUsd = 32250L,
                    timestampMillis = now - 180_000L,
                    isOnline = true
                ),
                VehicleBid(
                    bidId = "bid_tsla_3",
                    auctionId = "auction_tesla_m3",
                    bidderId = "bidder_david",
                    bidderName = "David Kim",
                    amountUsd = 31000L,
                    timestampMillis = now - 900_000L,
                    isOnline = true
                ),
                VehicleBid(
                    bidId = "bid_tsla_2",
                    auctionId = "auction_tesla_m3",
                    bidderId = "bidder_elena",
                    bidderName = "Elena R.",
                    amountUsd = 29500L,
                    timestampMillis = now - 1_800_000L,
                    isOnline = true
                ),
                VehicleBid(
                    bidId = "bid_tsla_1",
                    auctionId = "auction_tesla_m3",
                    bidderId = "bidder_marcus",
                    bidderName = "Marcus C.",
                    amountUsd = 28000L,
                    timestampMillis = now - 3_000_000L,
                    isOnline = true
                )
            )

            val lightningAttendees = listOf(
                AuctionAttendee("user_claire", "Claire Dubois", 14, now - hourMs * 4, true),
                AuctionAttendee("user_jordan", "Jordan Miller", 18, now - hourMs * 3, true),
                AuctionAttendee("user_pat", "Pat Tanaka", 22, now - hourMs * 2, true)
            )

            val lightningBids = listOf(
                VehicleBid(
                    bidId = "bid_ford_2",
                    auctionId = "auction_f150_meetup",
                    bidderId = "user_claire",
                    bidderName = "Claire Dubois",
                    amountUsd = 41500L,
                    timestampMillis = now - 400_000L,
                    paddleNumber = 14,
                    isOnline = false
                ),
                VehicleBid(
                    bidId = "bid_ford_1",
                    auctionId = "auction_f150_meetup",
                    bidderId = "user_jordan",
                    bidderName = "Jordan Miller",
                    amountUsd = 39000L,
                    timestampMillis = now - 1_200_000L,
                    paddleNumber = 18,
                    isOnline = false
                )
            )

            val porscheBids = listOf(
                VehicleBid(
                    bidId = "bid_pors_2",
                    auctionId = "auction_porsche_rapid",
                    bidderId = "bidder_ryan",
                    bidderName = "Ryan G.",
                    amountUsd = 53500L,
                    timestampMillis = now - 60_000L,
                    isOnline = true
                ),
                VehicleBid(
                    bidId = "bid_pors_1",
                    auctionId = "auction_porsche_rapid",
                    bidderId = "bidder_sofia",
                    bidderName = "Sofia Martinez",
                    amountUsd = 52000L,
                    timestampMillis = now - 240_000L,
                    isOnline = true
                )
            )

            return listOf(
                VehicleAuction(
                    id = "auction_tesla_m3",
                    listingId = "listing_tesla_m3",
                    sellerId = "seller_alex_bay",
                    sellerName = "Alex Vance",
                    sellerVerified = true,
                    vehicleTitle = "2023 Tesla Model 3 Long Range AWD",
                    vehicleYear = 2023L,
                    vehicleImageKey = "sedan",
                    vehiclePrice = 34500L,
                    vehicleMileage = 18200L,
                    vehicleCity = "San Francisco, CA",
                    startingBidUsd = 24000L,
                    reservePriceUsd = 31000L,
                    currentHighBidUsd = 32250L,
                    highBidderId = "bidder_sammy",
                    highBidderName = "Sammy K.",
                    totalBidsCount = 16,
                    auctionType = AuctionType.ONLINE_LIVE,
                    status = AuctionStatus.LIVE,
                    startTimeMillis = now - hourMs,
                    endTimeMillis = now + (hourMs * 2),
                    antiSnipingWindowSeconds = 120,
                    bidIncrementUsd = 250L,
                    bids = teslaBids,
                    note = "Dual Motor AWD, Acceleration Boost unlocked, pristine interior, Clean CA Title."
                ),
                VehicleAuction(
                    id = "auction_f150_meetup",
                    listingId = "listing_f150",
                    sellerId = "seller_marina_motors",
                    sellerName = "Marina Auto Collective",
                    sellerVerified = true,
                    vehicleTitle = "2022 Ford F-150 Lightning Lariat",
                    vehicleYear = 2022L,
                    vehicleImageKey = "truck",
                    vehiclePrice = 48900L,
                    vehicleMileage = 14500L,
                    vehicleCity = "San Francisco, CA",
                    startingBidUsd = 36000L,
                    reservePriceUsd = 44000L,
                    currentHighBidUsd = 41500L,
                    highBidderId = "user_claire",
                    highBidderName = "Claire Dubois",
                    totalBidsCount = 8,
                    auctionType = AuctionType.IN_PERSON_MEETUP,
                    status = AuctionStatus.LIVE,
                    startTimeMillis = now - (hourMs / 2),
                    endTimeMillis = now + (hourMs * 4),
                    antiSnipingWindowSeconds = 120,
                    bidIncrementUsd = 500L,
                    venueName = "Presidio Car Paddock & Meetup Grounds",
                    venueAddress = "103 Montgomery St, San Francisco, CA 94129",
                    eventDateLabel = "Live Meetup Floor Bidding · Today 2:00 PM - 6:00 PM",
                    attendees = lightningAttendees,
                    bids = lightningBids,
                    note = "In-person inspection open on paddock floor. Extended Range battery, Ford Pro Power onboard."
                ),
                VehicleAuction(
                    id = "auction_porsche_rapid",
                    listingId = "listing_macan",
                    sellerId = "seller_german_imports",
                    sellerName = "Silicon Valley Exotics",
                    sellerVerified = true,
                    vehicleTitle = "2021 Porsche Macan GTS",
                    vehicleYear = 2021L,
                    vehicleImageKey = "suv",
                    vehiclePrice = 59000L,
                    vehicleMileage = 22000L,
                    vehicleCity = "San Jose, CA",
                    startingBidUsd = 42000L,
                    reservePriceUsd = 52000L,
                    currentHighBidUsd = 53500L,
                    highBidderId = "bidder_ryan",
                    highBidderName = "Ryan G.",
                    totalBidsCount = 22,
                    auctionType = AuctionType.ONLINE_LIVE,
                    status = AuctionStatus.LIVE,
                    startTimeMillis = now - (hourMs * 3),
                    endTimeMillis = now + 160_000L,
                    antiSnipingWindowSeconds = 120,
                    bidIncrementUsd = 500L,
                    bids = porscheBids,
                    note = "Sport Chrono Package, Porsche Torque Vectoring Plus, full dealer service records."
                )
            )
        }
    }
}
