package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.CarListing
import com.example.data.model.DeliveryMethod
import com.example.data.model.TransitCoverageTier
import com.example.data.model.TransitDuration
import com.example.data.model.TransitInsurancePass
import com.example.data.model.TransitInsuranceQuoteCalculator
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
import java.util.Date

class TransitInsuranceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before managing transit passes.")

    fun observeMyTransitPasses(userId: String): Flow<List<TransitInsurancePass>> = flow {
        val path = "transitPasses"
        emitAll(
            db.collection("transitPasses")
                .whereArrayContains("participantIds", userId)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(50L)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TransitInsurancePass::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun proposeOrUpdatePass(
        listing: CarListing,
        buyerId: String,
        buyerName: String,
        duration: TransitDuration,
        tier: TransitCoverageTier,
        deliveryMethod: DeliveryMethod,
        handoffCity: String,
        handoffNotes: String?
    ): Result<TransitInsurancePass> {
        val passId = "${listing.id}_${buyerId}".take(128)
        val path = "transitPasses/$passId"
        return try {
            val callerId = requireUserId()
            require(listing.id.isNotBlank()) { "Listing ID is required." }
            require(buyerId.isNotBlank() && listing.sellerId.isNotBlank()) { "Buyer and seller IDs are required." }
            require(buyerId != listing.sellerId) { "Buyer and seller cannot be the same account." }
            require(callerId == buyerId || callerId == listing.sellerId) {
                "Only the buyer or seller can configure a transit insurance pass."
            }

            val cleanCity = handoffCity.trim().take(80)
            require(cleanCity.isNotBlank()) { "Handoff city or meetup location is required." }
            val cleanNotes = handoffNotes?.trim()?.take(300)?.takeIf { it.isNotEmpty() }

            val quote = TransitInsuranceQuoteCalculator.calculate(
                vehiclePrice = listing.price,
                vehicleYear = listing.year,
                duration = duration,
                tier = tier
            )

            val isBuyerCaller = callerId == buyerId
            val nextStatus = if (isBuyerCaller) "pending_seller" else "pending_buyer"
            val buyerConfirmed = isBuyerCaller
            val sellerConfirmed = !isBuyerCaller

            val docRef = db.collection("transitPasses").document(passId)
            val existingDoc = try {
                docRef.get().await().takeIf { it.exists() }
            } catch (e: FirebaseFirestoreException) {
                if (!isBuyerCaller && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    null
                } else {
                    throw e
                }
            }

            if (existingDoc != null) {
                val existingStatus = existingDoc.getString("status")
                require(existingStatus != "issued") {
                    "This digital transit certificate has already been issued."
                }
                val updatePayload = mutableMapOf<String, Any>(
                    "durationKey" to duration.key,
                    "coverageTier" to tier.key,
                    "estimatedPremiumUsd" to quote.totalPremiumUsd,
                    "deductibleUsd" to quote.deductibleUsd,
                    "liabilityLimitLabel" to quote.liabilityLimitLabel.take(100),
                    "deliveryMethod" to deliveryMethod.key,
                    "handoffCity" to cleanCity,
                    "status" to nextStatus,
                    "buyerConfirmed" to buyerConfirmed,
                    "sellerConfirmed" to sellerConfirmed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanNotes != null) {
                    updatePayload["handoffNotes"] = cleanNotes
                } else {
                    updatePayload["handoffNotes"] = FieldValue.delete()
                }
                updatePayload["certificateCode"] = FieldValue.delete()
                updatePayload["issuedAt"] = FieldValue.delete()
                updatePayload["expiresAt"] = FieldValue.delete()
                docRef.update(updatePayload).await()
            } else {
                require(listing.status == "active") {
                    "Temporary transit coverage can only be started on active listings."
                }
                val cleanBuyer = buyerName.trim().take(50).ifBlank { "Verified Buyer" }
                val cleanSeller = listing.sellerName.trim().take(50).ifBlank { "Local Lemon Car Seller" }
                val createPayload = mapOf(
                    "listingId" to listing.id,
                    "listingTitle" to listing.title.trim().take(120),
                    "listingPrice" to listing.price,
                    "listingYear" to listing.year,
                    "listingVin" to listing.vin?.trim()?.take(32)?.takeIf { it.isNotEmpty() },
                    "buyerId" to buyerId,
                    "buyerName" to cleanBuyer,
                    "sellerId" to listing.sellerId,
                    "sellerName" to cleanSeller,
                    "participantIds" to listOf(buyerId, listing.sellerId),
                    "durationKey" to duration.key,
                    "coverageTier" to tier.key,
                    "estimatedPremiumUsd" to quote.totalPremiumUsd,
                    "deductibleUsd" to quote.deductibleUsd,
                    "liabilityLimitLabel" to quote.liabilityLimitLabel.take(100),
                    "deliveryMethod" to deliveryMethod.key,
                    "handoffCity" to cleanCity,
                    "handoffNotes" to cleanNotes,
                    "status" to nextStatus,
                    "buyerConfirmed" to buyerConfirmed,
                    "sellerConfirmed" to sellerConfirmed,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(createPayload).await()
            }

            val refreshed = docRef.get().await()
                .toObject(TransitInsurancePass::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: TransitInsurancePass(
                    id = passId,
                    listingId = listing.id,
                    listingTitle = listing.title,
                    listingPrice = listing.price,
                    listingYear = listing.year,
                    listingVin = listing.vin,
                    buyerId = buyerId,
                    buyerName = buyerName,
                    sellerId = listing.sellerId,
                    sellerName = listing.sellerName,
                    participantIds = listOf(buyerId, listing.sellerId),
                    durationKey = duration.key,
                    coverageTier = tier.key,
                    estimatedPremiumUsd = quote.totalPremiumUsd,
                    deductibleUsd = quote.deductibleUsd,
                    liabilityLimitLabel = quote.liabilityLimitLabel,
                    deliveryMethod = deliveryMethod.key,
                    handoffCity = cleanCity,
                    handoffNotes = cleanNotes,
                    status = nextStatus,
                    buyerConfirmed = buyerConfirmed,
                    sellerConfirmed = sellerConfirmed
                )
            Result.success(refreshed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun confirmAndFinalizePass(pass: TransitInsurancePass): Result<TransitInsurancePass> {
        val path = "transitPasses/${pass.id}"
        return try {
            val callerId = requireUserId()
            require(pass.id.isNotBlank() && pass.listingId.isNotBlank()) { "Transit pass is missing listing reference." }
            val canSellerFinalize = callerId == pass.sellerId && pass.status == "pending_seller" && pass.buyerConfirmed
            val canBuyerFinalize = callerId == pass.buyerId && pass.status == "pending_buyer" && pass.sellerConfirmed
            require(canSellerFinalize || canBuyerFinalize) {
                "Waiting for counterparty confirmation before issuing certificate."
            }

            val certCode = generateCertificateCode(pass.listingId, pass.buyerId)
            val expiresAt = Timestamp(Date(System.currentTimeMillis() + pass.durationEnum().hours * 3_600_000L))

            val passRef = db.collection("transitPasses").document(pass.id)
            val listingRef = db.collection("listings").document(pass.listingId)

            val batch = db.batch()
            batch.update(
                passRef,
                mapOf(
                    "status" to "issued",
                    "buyerConfirmed" to true,
                    "sellerConfirmed" to true,
                    "certificateCode" to certCode,
                    "issuedAt" to FieldValue.serverTimestamp(),
                    "expiresAt" to expiresAt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                listingRef,
                mapOf(
                    "status" to "sold",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            val updated = pass.copy(
                status = "issued",
                buyerConfirmed = true,
                sellerConfirmed = true,
                certificateCode = certCode,
                issuedAt = Timestamp.now(),
                expiresAt = expiresAt
            )
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelPendingPass(passId: String): Result<Unit> {
        val path = "transitPasses/$passId"
        return try {
            requireUserId()
            db.collection("transitPasses").document(passId).update(
                mapOf(
                    "status" to "cancelled",
                    "buyerConfirmed" to false,
                    "sellerConfirmed" to false,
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

    companion object {
        fun resolvePassId(listingId: String, buyerId: String): String =
            "${listingId}_${buyerId}".take(128)

        fun generateCertificateCode(listingId: String, buyerId: String): String {
            val left = listingId.filter { it.isLetterOrDigit() }.uppercase().take(4).ifEmpty { "CAR1" }
            val right = buyerId.filter { it.isLetterOrDigit() }.uppercase().take(3).ifEmpty { "USR" }
            val suffix = (System.currentTimeMillis() % 100_000L).toString().padStart(5, '0')
            return "LLC-$left-$right-$suffix"
        }
    }
}
