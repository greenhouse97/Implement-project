package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.CarListing
import com.example.data.model.MarketplaceConstants
import com.example.data.model.SaleConfirmationHelpers
import com.example.data.model.VehicleSaleConfirmation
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

class SaleConfirmationRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before confirming a sale.")

    fun observeMySaleConfirmations(userId: String): Flow<List<VehicleSaleConfirmation>> = flow {
        val path = "saleConfirmations"
        emitAll(
            db.collection("saleConfirmations")
                .whereArrayContains("participantIds", userId)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(50L)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VehicleSaleConfirmation::class.java,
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

    suspend fun confirmVehicleSale(
        listing: CarListing?,
        existingConfirmation: VehicleSaleConfirmation?,
        buyerId: String,
        buyerName: String,
        sellerId: String,
        sellerName: String,
        agreedPriceUsd: Long,
        paymentMethod: String
    ): Result<VehicleSaleConfirmation> {
        val targetListingId = listing?.id?.takeIf { it.isNotBlank() }
            ?: existingConfirmation?.listingId?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalArgumentException("Listing ID is required."))
        val saleId = SaleConfirmationHelpers.resolveSaleId(targetListingId, buyerId)
        val path = "saleConfirmations/$saleId"

        return try {
            val callerId = requireUserId()
            require(buyerId.isNotBlank() && sellerId.isNotBlank()) { "Buyer and seller IDs are required." }
            require(buyerId != sellerId) { "Buyer and seller cannot be the same account." }
            require(callerId == buyerId || callerId == sellerId) {
                "Only the buyer or seller in this thread can confirm the vehicle sale."
            }
            require(agreedPriceUsd in 100L..10_000_000L) {
                "Agreed sale price must be between $100 and $10,000,000."
            }
            require(paymentMethod in MarketplaceConstants.PAYMENT_METHODS) {
                "Select a supported payment method."
            }

            val isBuyerCaller = callerId == buyerId
            val docRef = db.collection("saleConfirmations").document(saleId)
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
                require(existingStatus != "completed") {
                    "This sale has already been confirmed by both parties."
                }
                val existingPrice = (existingDoc.get("agreedPriceUsd") as? Number)?.toLong() ?: agreedPriceUsd
                val existingMethod = existingDoc.getString("paymentMethod") ?: paymentMethod
                val termsUnchanged = agreedPriceUsd == existingPrice && paymentMethod == existingMethod

                val isCounterpartyFinalizing = termsUnchanged && (
                    (existingStatus == "pending_seller" &&
                        existingDoc.getBoolean("buyerConfirmed") == true &&
                        existingDoc.getBoolean("sellerConfirmed") == false &&
                        callerId == sellerId) ||
                        (existingStatus == "pending_buyer" &&
                            existingDoc.getBoolean("sellerConfirmed") == true &&
                            existingDoc.getBoolean("buyerConfirmed") == false &&
                            callerId == buyerId)
                    )

                if (isCounterpartyFinalizing) {
                    val certCode = SaleConfirmationHelpers.generateCertificateCode(targetListingId, buyerId)
                    val listingRef = db.collection("listings").document(targetListingId)
                    val batch = db.batch()
                    val saleUpdate = mutableMapOf<String, Any>(
                        "status" to "completed",
                        "buyerConfirmed" to true,
                        "sellerConfirmed" to true,
                        "certificateCode" to certCode,
                        "finalizedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (isBuyerCaller) {
                        saleUpdate["buyerConfirmedAt"] = FieldValue.serverTimestamp()
                    } else {
                        saleUpdate["sellerConfirmedAt"] = FieldValue.serverTimestamp()
                    }
                    batch.update(docRef, saleUpdate)
                    batch.update(
                        listingRef,
                        mapOf(
                            "status" to "sold",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.commit().await()
                } else {
                    val nextStatus = if (isBuyerCaller) "pending_seller" else "pending_buyer"
                    val updatePayload = mutableMapOf<String, Any>(
                        "agreedPriceUsd" to agreedPriceUsd,
                        "paymentMethod" to paymentMethod,
                        "status" to nextStatus,
                        "buyerConfirmed" to isBuyerCaller,
                        "sellerConfirmed" to !isBuyerCaller,
                        "certificateCode" to FieldValue.delete(),
                        "finalizedAt" to FieldValue.delete(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (isBuyerCaller) {
                        updatePayload["buyerConfirmedAt"] = FieldValue.serverTimestamp()
                        updatePayload["sellerConfirmedAt"] = FieldValue.delete()
                    } else {
                        updatePayload["sellerConfirmedAt"] = FieldValue.serverTimestamp()
                        updatePayload["buyerConfirmedAt"] = FieldValue.delete()
                    }
                    docRef.update(updatePayload).await()
                }
            } else {
                val targetCar = requireNotNull(listing) {
                    "Vehicle details are still loading. Please try again."
                }
                require(targetCar.status == "active") {
                    "Sale confirmation can only be initiated for an active listing."
                }
                val cleanBuyer = buyerName.trim().take(50).ifBlank { "Verified Buyer" }
                val cleanSeller = sellerName.trim().take(50).ifBlank { "Local Lemon Car Seller" }
                val nextStatus = if (isBuyerCaller) "pending_seller" else "pending_buyer"

                val createMap = mutableMapOf<String, Any>(
                    "listingId" to targetCar.id,
                    "listingTitle" to targetCar.title.trim().take(120).ifBlank { "Vehicle" },
                    "listingMake" to targetCar.make.trim().take(40).ifBlank { "Unknown" },
                    "listingModel" to targetCar.model.trim().take(40).ifBlank { "Vehicle" },
                    "listingYear" to targetCar.year.coerceIn(1950L, 2030L),
                    "listingMileage" to targetCar.mileage.coerceIn(0L, 2_000_000L),
                    "agreedPriceUsd" to agreedPriceUsd,
                    "paymentMethod" to paymentMethod,
                    "buyerId" to buyerId,
                    "buyerName" to cleanBuyer,
                    "sellerId" to sellerId,
                    "sellerName" to cleanSeller,
                    "participantIds" to listOf(buyerId, sellerId),
                    "status" to nextStatus,
                    "buyerConfirmed" to isBuyerCaller,
                    "sellerConfirmed" to !isBuyerCaller,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                targetCar.vin?.trim()?.take(32)?.takeIf { it.isNotEmpty() }?.let { vin ->
                    createMap["listingVin"] = vin
                }
                if (isBuyerCaller) {
                    createMap["buyerConfirmedAt"] = FieldValue.serverTimestamp()
                } else {
                    createMap["sellerConfirmedAt"] = FieldValue.serverTimestamp()
                }
                docRef.set(createMap).await()
            }

            val refreshed = docRef.get().await().toObject(
                VehicleSaleConfirmation::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: VehicleSaleConfirmation(
                id = saleId,
                listingId = targetListingId,
                listingTitle = listing?.title ?: existingConfirmation?.listingTitle.orEmpty(),
                listingMake = listing?.make ?: existingConfirmation?.listingMake.orEmpty(),
                listingModel = listing?.model ?: existingConfirmation?.listingModel.orEmpty(),
                listingYear = listing?.year ?: existingConfirmation?.listingYear ?: 2022L,
                listingMileage = listing?.mileage ?: existingConfirmation?.listingMileage ?: 0L,
                listingVin = listing?.vin ?: existingConfirmation?.listingVin,
                agreedPriceUsd = agreedPriceUsd,
                paymentMethod = paymentMethod,
                buyerId = buyerId,
                buyerName = buyerName,
                sellerId = sellerId,
                sellerName = sellerName,
                participantIds = listOf(buyerId, sellerId),
                status = if (isBuyerCaller) "pending_seller" else "pending_buyer",
                buyerConfirmed = isBuyerCaller,
                sellerConfirmed = !isBuyerCaller
            )
            Result.success(refreshed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun withdrawSaleConfirmation(saleId: String): Result<Unit> {
        val path = "saleConfirmations/$saleId"
        return try {
            requireUserId()
            db.collection("saleConfirmations").document(saleId).update(
                mapOf(
                    "status" to "cancelled",
                    "buyerConfirmed" to false,
                    "sellerConfirmed" to false,
                    "certificateCode" to FieldValue.delete(),
                    "buyerConfirmedAt" to FieldValue.delete(),
                    "sellerConfirmedAt" to FieldValue.delete(),
                    "finalizedAt" to FieldValue.delete(),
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
}
