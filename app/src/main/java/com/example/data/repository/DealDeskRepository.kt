package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.DealDeskEngine
import com.example.data.model.DealDeskNegotiation
import com.example.data.model.DealDeskStatus
import com.example.data.model.DealPartyRole
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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

class DealDeskRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val collectionPath = "dealDesks"

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in to submit or manage Deal Desk offers.")

    fun observeMyDealDesks(userId: String): Flow<List<DealDeskNegotiation>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection(collectionPath)
                .whereArrayContains("participantIds", userId)
                .limit(50L)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DealDeskNegotiation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { deal ->
                        val resolvedId = deal.effectiveId()
                        if (deal.dealId.isBlank() && resolvedId.isNotBlank()) {
                            deal.copy(dealId = resolvedId)
                        } else {
                            deal
                        }
                    }.sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, collectionPath)
                    }
                    throw error
                }
        )
    }

    suspend fun createOffer(deal: DealDeskNegotiation): Result<DealDeskNegotiation> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (deal.buyerId != uid) {
            return Result.failure(IllegalStateException("Only the authenticated buyer can submit a Deal Desk offer."))
        }
        if (deal.listingId.isBlank() || deal.sellerId.isBlank()) {
            return Result.failure(IllegalArgumentException("Listing or seller information is missing."))
        }
        if (deal.proposedPriceUsd !in DealDeskEngine.MIN_PRICE_USD..DealDeskEngine.MAX_PRICE_USD) {
            return Result.failure(IllegalArgumentException("Proposed price must be between ${DealDeskEngine.MIN_PRICE_USD} and ${DealDeskEngine.MAX_PRICE_USD}."))
        }
        if (deal.depositAmountUsd < 0L || deal.depositAmountUsd > deal.proposedPriceUsd) {
            return Result.failure(IllegalArgumentException("Deposit must be between $0 and the proposed price."))
        }
        val docId = DealDeskEngine.resolveDealId(deal.listingId, uid)
        val path = "$collectionPath/$docId"
        return try {
            val payload = hashMapOf<String, Any?>(
                "dealId" to docId,
                "listingId" to deal.listingId,
                "conversationId" to deal.conversationId,
                "vehicleTitle" to deal.vehicleTitle.take(120),
                "vehicleVin" to deal.vehicleVin?.takeIf { it.isNotBlank() }?.take(32),
                "askingPriceUsd" to deal.askingPriceUsd,
                "buyerId" to uid,
                "buyerName" to deal.buyerName.ifBlank { "Buyer" }.take(50),
                "sellerId" to deal.sellerId,
                "sellerName" to deal.sellerName.ifBlank { "Seller" }.take(50),
                "participantIds" to listOf(uid, deal.sellerId),
                "status" to DealDeskStatus.PROPOSED.key,
                "currentVersionNumber" to 1,
                "proposedPriceUsd" to deal.proposedPriceUsd,
                "depositAmountUsd" to deal.depositAmountUsd,
                "remainingBalanceUsd" to deal.remainingBalanceUsd,
                "pickupDateEpochMs" to deal.pickupDateEpochMs,
                "pickupDateLabel" to deal.pickupDateLabel.take(60),
                "cleanTitleContingency" to deal.cleanTitleContingency,
                "titleContingencyNote" to deal.titleContingencyNote.take(240),
                "paymentPlanRolloverEnabled" to deal.paymentPlanRolloverEnabled,
                "cadence" to deal.cadence.take(24),
                "termMonths" to deal.termMonths,
                "installmentCount" to deal.installmentCount,
                "periodicInstallmentUsd" to deal.periodicInstallmentUsd,
                "expiresAtEpochMs" to deal.expiresAtEpochMs,
                "expiresAtLabel" to deal.expiresAtLabel.take(60),
                "lastActorUid" to uid,
                "lastActorName" to deal.lastActorName.ifBlank { deal.buyerName }.ifBlank { "Buyer" }.take(50),
                "lastActorRole" to DealPartyRole.BUYER.key,
                "responseNote" to deal.responseNote.take(300),
                "versions" to deal.versions.takeLast(DealDeskEngine.MAX_VERSIONS).map { it.toMap() },
                "auditTrail" to deal.auditTrail.takeLast(DealDeskEngine.MAX_AUDIT_ENTRIES).map { it.toMap() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            db.collection(collectionPath).document(docId).set(payload).await()
            Result.success(deal.copy(id = docId, dealId = docId))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitRevisedOffer(updated: DealDeskNegotiation): Result<DealDeskNegotiation> {
        val docId = updated.effectiveId()
        val path = "$collectionPath/$docId"
        return try {
            val uid = requireUserId()
            if (updated.buyerId != uid) {
                return Result.failure(IllegalStateException("Only the authenticated buyer can submit a revised offer."))
            }
            if (updated.proposedPriceUsd !in DealDeskEngine.MIN_PRICE_USD..DealDeskEngine.MAX_PRICE_USD) {
                return Result.failure(IllegalArgumentException("Proposed price must be between ${DealDeskEngine.MIN_PRICE_USD} and ${DealDeskEngine.MAX_PRICE_USD}."))
            }
            if (updated.depositAmountUsd < 0L || updated.depositAmountUsd > updated.proposedPriceUsd) {
                return Result.failure(IllegalArgumentException("Deposit must be between $0 and the proposed price."))
            }
            val updates = mapOf<String, Any?>(
                "status" to DealDeskStatus.PROPOSED.key,
                "currentVersionNumber" to updated.currentVersionNumber,
                "proposedPriceUsd" to updated.proposedPriceUsd,
                "depositAmountUsd" to updated.depositAmountUsd,
                "remainingBalanceUsd" to updated.remainingBalanceUsd,
                "pickupDateEpochMs" to updated.pickupDateEpochMs,
                "pickupDateLabel" to updated.pickupDateLabel.take(60),
                "cleanTitleContingency" to updated.cleanTitleContingency,
                "titleContingencyNote" to updated.titleContingencyNote.take(240),
                "paymentPlanRolloverEnabled" to updated.paymentPlanRolloverEnabled,
                "cadence" to updated.cadence.take(24),
                "termMonths" to updated.termMonths,
                "installmentCount" to updated.installmentCount,
                "periodicInstallmentUsd" to updated.periodicInstallmentUsd,
                "expiresAtEpochMs" to updated.expiresAtEpochMs,
                "expiresAtLabel" to updated.expiresAtLabel.take(60),
                "lastActorUid" to uid,
                "lastActorName" to updated.lastActorName.ifBlank { "Buyer" }.take(50),
                "lastActorRole" to DealPartyRole.BUYER.key,
                "responseNote" to updated.responseNote.take(300),
                "cancellationReason" to null,
                "acceptedByUid" to null,
                "acceptedByName" to null,
                "acceptedByRole" to null,
                "acceptedAt" to null,
                "acceptedAtEpochMs" to null,
                "versions" to updated.versions.takeLast(DealDeskEngine.MAX_VERSIONS).map { it.toMap() },
                "auditTrail" to updated.auditTrail.takeLast(DealDeskEngine.MAX_AUDIT_ENTRIES).map { it.toMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(collectionPath).document(docId).update(updates).await()
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun counterOffer(updated: DealDeskNegotiation): Result<DealDeskNegotiation> {
        val docId = updated.effectiveId()
        val path = "$collectionPath/$docId"
        return try {
            val uid = requireUserId()
            val expectedRole = updated.roleFor(uid)?.key
                ?: return Result.failure(IllegalStateException("Only the buyer or seller can counter this offer."))
            val updates = mapOf<String, Any?>(
                "status" to DealDeskStatus.COUNTERED.key,
                "currentVersionNumber" to updated.currentVersionNumber,
                "proposedPriceUsd" to updated.proposedPriceUsd,
                "depositAmountUsd" to updated.depositAmountUsd,
                "remainingBalanceUsd" to updated.remainingBalanceUsd,
                "pickupDateEpochMs" to updated.pickupDateEpochMs,
                "pickupDateLabel" to updated.pickupDateLabel.take(60),
                "cleanTitleContingency" to updated.cleanTitleContingency,
                "titleContingencyNote" to updated.titleContingencyNote.take(240),
                "paymentPlanRolloverEnabled" to updated.paymentPlanRolloverEnabled,
                "cadence" to updated.cadence.take(24),
                "termMonths" to updated.termMonths,
                "installmentCount" to updated.installmentCount,
                "periodicInstallmentUsd" to updated.periodicInstallmentUsd,
                "expiresAtEpochMs" to updated.expiresAtEpochMs,
                "expiresAtLabel" to updated.expiresAtLabel.take(60),
                "lastActorUid" to uid,
                "lastActorName" to updated.lastActorName.take(50),
                "lastActorRole" to expectedRole,
                "responseNote" to updated.responseNote.take(300),
                "cancellationReason" to null,
                "acceptedByUid" to null,
                "acceptedByName" to null,
                "acceptedByRole" to null,
                "acceptedAt" to null,
                "acceptedAtEpochMs" to null,
                "versions" to updated.versions.takeLast(DealDeskEngine.MAX_VERSIONS).map { it.toMap() },
                "auditTrail" to updated.auditTrail.takeLast(DealDeskEngine.MAX_AUDIT_ENTRIES).map { it.toMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(collectionPath).document(docId).update(updates).await()
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptOffer(updated: DealDeskNegotiation): Result<DealDeskNegotiation> {
        val docId = updated.effectiveId()
        val path = "$collectionPath/$docId"
        return try {
            val uid = requireUserId()
            val expectedRole = updated.roleFor(uid)?.key
                ?: return Result.failure(IllegalStateException("Only the buyer or seller can accept this offer."))
            val acceptedMs = (updated.acceptedAtEpochMs ?: System.currentTimeMillis()).coerceAtLeast(1L)
            val updates = mapOf<String, Any?>(
                "status" to DealDeskStatus.ACCEPTED.key,
                "remainingBalanceUsd" to updated.remainingBalanceUsd,
                "lastActorUid" to uid,
                "lastActorName" to updated.lastActorName.take(50),
                "lastActorRole" to expectedRole,
                "responseNote" to updated.responseNote.take(300),
                "acceptedByUid" to uid,
                "acceptedByName" to (updated.acceptedByName ?: updated.lastActorName).take(50),
                "acceptedByRole" to expectedRole,
                "acceptedAt" to FieldValue.serverTimestamp(),
                "acceptedAtEpochMs" to acceptedMs,
                "auditTrail" to updated.auditTrail.takeLast(DealDeskEngine.MAX_AUDIT_ENTRIES).map { it.toMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(collectionPath).document(docId).update(updates).await()
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun declineOrWithdraw(updated: DealDeskNegotiation): Result<DealDeskNegotiation> {
        val docId = updated.effectiveId()
        val path = "$collectionPath/$docId"
        return try {
            val uid = requireUserId()
            val expectedRole = updated.roleFor(uid)?.key
                ?: return Result.failure(IllegalStateException("Only the buyer or seller can update this offer."))
            val updates = mapOf<String, Any?>(
                "status" to updated.status,
                "lastActorUid" to uid,
                "lastActorName" to updated.lastActorName.take(50),
                "lastActorRole" to expectedRole,
                "responseNote" to updated.responseNote.take(300),
                "auditTrail" to updated.auditTrail.takeLast(DealDeskEngine.MAX_AUDIT_ENTRIES).map { it.toMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(collectionPath).document(docId).update(updates).await()
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelUnderTitleContingency(updated: DealDeskNegotiation): Result<DealDeskNegotiation> {
        val docId = updated.effectiveId()
        val path = "$collectionPath/$docId"
        return try {
            val uid = requireUserId()
            val expectedRole = updated.roleFor(uid)?.key
                ?: return Result.failure(IllegalStateException("Only the buyer or seller can cancel under the clean-title contingency."))
            val cleanReason = updated.cancellationReason?.trim().orEmpty().take(300)
            val updates = mapOf<String, Any?>(
                "status" to DealDeskStatus.CANCELLED_TITLE_CONTINGENCY.key,
                "lastActorUid" to uid,
                "lastActorName" to updated.lastActorName.take(50),
                "lastActorRole" to expectedRole,
                "cancellationReason" to cleanReason,
                "responseNote" to cleanReason,
                "auditTrail" to updated.auditTrail.takeLast(DealDeskEngine.MAX_AUDIT_ENTRIES).map { it.toMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(collectionPath).document(docId).update(updates).await()
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun linkClosingRoom(updated: DealDeskNegotiation): Result<DealDeskNegotiation> {
        val docId = updated.effectiveId()
        val path = "$collectionPath/$docId"
        return try {
            val uid = requireUserId()
            val expectedRole = updated.roleFor(uid)?.key
                ?: return Result.failure(IllegalStateException("Only the buyer or seller can link a Closing Room."))
            val cleanRoomId = updated.closingRoomId?.trim().orEmpty().take(128)
            if (cleanRoomId.isEmpty()) {
                return Result.failure(IllegalArgumentException("A valid Closing Room ID is required."))
            }
            val updates = mapOf<String, Any?>(
                "closingRoomId" to cleanRoomId,
                "lastActorUid" to uid,
                "lastActorName" to updated.lastActorName.take(50),
                "lastActorRole" to expectedRole,
                "auditTrail" to updated.auditTrail.takeLast(DealDeskEngine.MAX_AUDIT_ENTRIES).map { it.toMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(collectionPath).document(docId).update(updates).await()
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}

