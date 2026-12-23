package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.ClosingPaymentMethod
import com.example.data.model.ClosingRoom
import com.example.data.model.ClosingRoomStatus
import com.example.data.model.CoSignerRole
import com.example.data.model.ElectronicApprovalStatus
import com.example.data.model.JurisdictionRegistrationEngine
import com.example.data.model.InstallmentPromissoryNoteEngine
import com.example.data.model.NotaryExecutionMode
import com.example.data.model.OdometerBrandStatus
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
import java.util.Locale
import java.util.UUID

class ClosingRoomRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before syncing a closing room.")

    fun observeMyClosingRooms(userId: String): Flow<List<ClosingRoom>> = flow {
        val path = "closingRooms"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantIds", userId)
                .limit(30L)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ClosingRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { room ->
                        val docId = room.effectiveRoomId()
                        if (room.roomId.isBlank() && docId.isNotBlank()) room.copy(roomId = docId) else room
                    }.sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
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

    fun observeClosingRoom(roomId: String): Flow<ClosingRoom?> = flow {
        val path = "closingRooms/$roomId"
        emitAll(
            db.collection("closingRooms")
                .document(roomId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(
                        ClosingRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.let { r -> if (r.roomId.isBlank()) r.copy(roomId = snap.id) else r }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveClosingRoom(room: ClosingRoom): Result<ClosingRoom> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        val targetRoomId = room.effectiveRoomId().trim()
            .takeIf { it.isNotEmpty() }
            ?: "room_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "closingRooms/$targetRoomId"

        return try {
            val docRef = db.collection("closingRooms").document(targetRoomId)
            val existingSnap = try {
                docRef.get().await().takeIf { it.exists() }
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) null else throw e
            }

            val resolvedCreatorId = existingSnap?.getString("creatorId")?.takeIf { it.isNotBlank() }
                ?: room.creatorId.trim().ifBlank { uid }
            val resolvedRoomCode = existingSnap?.getString("roomCode")?.takeIf { it.isNotBlank() }
                ?: room.roomCode.trim().ifBlank {
                    ClosingRoom.buildRoomCode(
                        origin = room.originStateCode,
                        dest = room.destinationStateCode,
                        seed = targetRoomId
                    )
                }

            val cleanBuyerId = if (existingSnap != null && existingSnap.getString("creatorId") != uid) {
                existingSnap.getString("buyerId").orEmpty()
            } else {
                room.buyerId.trim().take(128)
            }
            val cleanSellerId = if (existingSnap != null && existingSnap.getString("creatorId") != uid) {
                existingSnap.getString("sellerId").orEmpty()
            } else {
                room.sellerId.trim().take(128)
            }
            val participants = if (existingSnap != null && existingSnap.getString("creatorId") != uid) {
                (existingSnap.get("participantIds") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.takeIf { it.isNotEmpty() }
                    ?: ClosingRoom.resolveParticipants(resolvedCreatorId, cleanBuyerId, cleanSellerId)
            } else {
                ClosingRoom.resolveParticipants(resolvedCreatorId, cleanBuyerId, cleanSellerId)
            }

            val safeOrigin = JurisdictionRegistrationEngine.stateRule(room.originStateCode).stateCode
            val safeDest = JurisdictionRegistrationEngine.stateRule(room.destinationStateCode).stateCode
            val safeOdoBrand = OdometerBrandStatus.fromKey(room.odometerBrand).key
            val safePayMethod = ClosingPaymentMethod.entries
                .firstOrNull { it.name == room.paymentMethodName }?.name
                ?: ClosingPaymentMethod.CASHIERS_CHECK.name
            val safeCoRole = CoSignerRole.entries
                .firstOrNull { it.name == room.coSignerRoleName }?.name
                ?: CoSignerRole.CO_BUYER.name
            val safeCoStatus = ElectronicApprovalStatus.entries
                .firstOrNull { it.name == room.coSignerStatusName }?.name
                ?: ElectronicApprovalStatus.NOT_REQUIRED.name
            val safeNotaryMode = NotaryExecutionMode.entries
                .firstOrNull { it.name == room.notaryModeName }?.name
                ?: NotaryExecutionMode.NOT_REQUIRED.name
            val safeStatus = ClosingRoomStatus.fromKey(room.roomStatus).key

            val sanitized = room.copy(
                id = targetRoomId,
                roomId = targetRoomId,
                roomCode = resolvedRoomCode.take(40),
                creatorId = resolvedCreatorId,
                buyerId = cleanBuyerId,
                sellerId = cleanSellerId,
                participantIds = participants,
                listingId = room.listingId?.trim()?.take(128)?.takeIf { it.isNotEmpty() },
                originStateCode = safeOrigin,
                destinationStateCode = safeDest,
                vehicleTitle = room.vehicleTitle.trim().take(140),
                vin = room.vin.trim().uppercase(Locale.US).take(32),
                odometerMiles = room.odometerMiles.coerceIn(0L, 2_000_000L),
                odometerBrand = safeOdoBrand,
                salePriceUsd = room.salePriceUsd.coerceIn(0L, 10_000_000L),
                buyerName = room.buyerName.trim().take(80),
                sellerName = room.sellerName.trim().take(80),
                lienPayoffUsd = room.lienPayoffUsd.coerceIn(0L, 10_000_000L),
                paymentMethodName = safePayMethod,
                completedPaymentIds = room.completedPaymentIds.distinct().take(100),
                paymentTimestamps = room.paymentTimestamps.entries.take(100).associate { it.key.take(48) to it.value.take(40) },
                buyerSentPaymentIds = room.buyerSentPaymentIds.distinct().take(100),
                sellerConfirmedPaymentIds = room.sellerConfirmedPaymentIds.distinct().take(100),
                paymentReferenceNotes = room.paymentReferenceNotes.entries.take(100).associate { it.key.take(48) to it.value.take(60) },
                completedSignatureIds = room.completedSignatureIds.distinct().take(20),
                signatureTimestamps = room.signatureTimestamps.entries.take(20).associate { it.key.take(48) to it.value.take(40) },
                coSignerRoleName = safeCoRole,
                coSignerName = room.coSignerName.trim().take(80),
                coSignerContact = room.coSignerContact.trim().take(80),
                coSignerStatusName = safeCoStatus,
                coSignerTypedSig = room.coSignerTypedSig.trim().take(80),
                coSignerApprovalCode = room.coSignerApprovalCode?.trim()?.take(40)?.takeIf { it.isNotEmpty() },
                coSignerApprovedAt = room.coSignerApprovedAt?.trim()?.take(40)?.takeIf { it.isNotEmpty() },
                notaryModeName = safeNotaryMode,
                notaryName = room.notaryName.trim().take(80),
                commissionExpiry = room.commissionExpiry.trim().take(40),
                witness1Name = room.witness1Name.trim().take(80),
                witness2Name = room.witness2Name.trim().take(80),
                completedChecklistIds = room.completedChecklistIds.distinct().take(30),
                handoverChecklistIds = room.handoverChecklistIds.distinct().take(20),
                handoverTimestamps = room.handoverTimestamps.entries.take(20).associate { it.key.take(48) to it.value.take(40) },
                quizAnswers = room.quizAnswers.entries.take(15).associate { it.key.take(48) to it.value },
                attachedDocSummaries = room.attachedDocSummaries.map { it.take(80) }.take(16),
                payLaterEnabled = room.payLaterEnabled,
                payLaterDownPaymentUsd = room.payLaterDownPaymentUsd.coerceIn(0L, room.salePriceUsd),
                payLaterFinancedAmountUsd = room.payLaterFinancedAmountUsd.coerceIn(0L, room.salePriceUsd),
                payLaterTermMonths = room.payLaterTermMonths.coerceIn(1, 84),
                payLaterCadence = if (room.payLaterCadence in InstallmentPromissoryNoteEngine.VALID_CADENCES) room.payLaterCadence else "Monthly",
                payLaterInstallmentAmountUsd = room.payLaterInstallmentAmountUsd.coerceIn(0L, 10_000_000L),
                payLaterTotalInstallments = room.payLaterTotalInstallments.coerceIn(1, 300),
                payLaterCureGraceDays = room.payLaterCureGraceDays.coerceIn(1, 30),
                payLaterNoteAgreementCode = room.payLaterNoteAgreementCode?.trim()?.take(60)?.takeIf { it.isNotEmpty() },
                buyerNoteTypedSig = room.buyerNoteTypedSig.trim().take(80),
                buyerNoteSignedAt = room.buyerNoteSignedAt?.trim()?.take(40)?.takeIf { it.isNotEmpty() },
                buyerNoteIntentAttested = room.buyerNoteIntentAttested,
                sellerNoteTypedSig = room.sellerNoteTypedSig.trim().take(80),
                sellerNoteSignedAt = room.sellerNoteSignedAt?.trim()?.take(40)?.takeIf { it.isNotEmpty() },
                sellerNoteIntentAttested = room.sellerNoteIntentAttested,
                completionPercent = room.completionPercent.coerceIn(0, 100),
                remainingSignatures = room.remainingSignatures.coerceIn(0, 20),
                estimatedMinutesRemaining = room.estimatedMinutesRemaining.coerceIn(0, 300),
                billOfSaleGeneratedAt = room.billOfSaleGeneratedAt?.trim()?.take(60)?.takeIf { it.isNotEmpty() },
                roomStatus = safeStatus,
                dealDeskId = room.dealDeskId?.trim()?.take(128)?.takeIf { it.isNotEmpty() },
                dealDeskVersionNumber = room.dealDeskVersionNumber?.coerceIn(1, 100),
                dealDeskAgreedPriceUsd = room.dealDeskAgreedPriceUsd?.coerceIn(0L, 10_000_000L),
                dealDeskCreditedDepositUsd = room.dealDeskCreditedDepositUsd?.let { dep ->
                    val cap = room.dealDeskAgreedPriceUsd ?: room.salePriceUsd
                    dep.coerceIn(0L, cap.coerceAtLeast(0L))
                },
                dealDeskPickupDateLabel = room.dealDeskPickupDateLabel?.trim()?.take(60)?.takeIf { it.isNotEmpty() },
                dealDeskCleanTitleContingency = room.dealDeskCleanTitleContingency,
                dealDeskTitleContingencyNote = room.dealDeskTitleContingencyNote?.trim()?.take(240)?.takeIf { it.isNotEmpty() },
                dealDeskHandoffStatus = room.dealDeskHandoffStatus?.trim()?.take(40)?.takeIf {
                    it == "LINKED" || it == "CANCELLED_TITLE_CONTINGENCY"
                }
            )

            val mutableFields = mutableMapOf<String, Any?>(
                "buyerId" to sanitized.buyerId,
                "sellerId" to sanitized.sellerId,
                "participantIds" to sanitized.participantIds,
                "listingId" to sanitized.listingId,
                "originStateCode" to sanitized.originStateCode,
                "destinationStateCode" to sanitized.destinationStateCode,
                "vehicleTitle" to sanitized.vehicleTitle,
                "vin" to sanitized.vin,
                "odometerMiles" to sanitized.odometerMiles,
                "odometerBrand" to sanitized.odometerBrand,
                "salePriceUsd" to sanitized.salePriceUsd,
                "buyerName" to sanitized.buyerName,
                "sellerName" to sanitized.sellerName,
                "hasLienholder" to sanitized.hasLienholder,
                "lienPayoffUsd" to sanitized.lienPayoffUsd,
                "paymentMethodName" to sanitized.paymentMethodName,
                "completedPaymentIds" to sanitized.completedPaymentIds,
                "paymentTimestamps" to sanitized.paymentTimestamps,
                "buyerSentPaymentIds" to sanitized.buyerSentPaymentIds,
                "sellerConfirmedPaymentIds" to sanitized.sellerConfirmedPaymentIds,
                "paymentReferenceNotes" to sanitized.paymentReferenceNotes,
                "completedSignatureIds" to sanitized.completedSignatureIds,
                "signatureTimestamps" to sanitized.signatureTimestamps,
                "coSignerRequired" to sanitized.coSignerRequired,
                "coSignerRoleName" to sanitized.coSignerRoleName,
                "coSignerName" to sanitized.coSignerName,
                "coSignerContact" to sanitized.coSignerContact,
                "coSignerStatusName" to sanitized.coSignerStatusName,
                "coSignerTypedSig" to sanitized.coSignerTypedSig,
                "coSignerApprovalCode" to sanitized.coSignerApprovalCode,
                "coSignerApprovedAt" to sanitized.coSignerApprovedAt,
                "notaryModeName" to sanitized.notaryModeName,
                "notaryName" to sanitized.notaryName,
                "commissionExpiry" to sanitized.commissionExpiry,
                "witness1Name" to sanitized.witness1Name,
                "witness2Name" to sanitized.witness2Name,
                "confirmedNotPreSigned" to sanitized.confirmedNotPreSigned,
                "completedChecklistIds" to sanitized.completedChecklistIds,
                "handoverChecklistIds" to sanitized.handoverChecklistIds,
                "handoverTimestamps" to sanitized.handoverTimestamps,
                "quizAnswers" to sanitized.quizAnswers,
                "attachedDocSummaries" to sanitized.attachedDocSummaries,
                "payLaterEnabled" to sanitized.payLaterEnabled,
                "payLaterDownPaymentUsd" to sanitized.payLaterDownPaymentUsd,
                "payLaterFinancedAmountUsd" to sanitized.payLaterFinancedAmountUsd,
                "payLaterTermMonths" to sanitized.payLaterTermMonths,
                "payLaterCadence" to sanitized.payLaterCadence,
                "payLaterInstallmentAmountUsd" to sanitized.payLaterInstallmentAmountUsd,
                "payLaterTotalInstallments" to sanitized.payLaterTotalInstallments,
                "payLaterCureGraceDays" to sanitized.payLaterCureGraceDays,
                "payLaterNoteAgreementCode" to sanitized.payLaterNoteAgreementCode,
                "buyerNoteTypedSig" to sanitized.buyerNoteTypedSig,
                "buyerNoteSignedAt" to sanitized.buyerNoteSignedAt,
                "buyerNoteIntentAttested" to sanitized.buyerNoteIntentAttested,
                "sellerNoteTypedSig" to sanitized.sellerNoteTypedSig,
                "sellerNoteSignedAt" to sanitized.sellerNoteSignedAt,
                "sellerNoteIntentAttested" to sanitized.sellerNoteIntentAttested,
                "completionPercent" to sanitized.completionPercent,
                "remainingSignatures" to sanitized.remainingSignatures,
                "estimatedMinutesRemaining" to sanitized.estimatedMinutesRemaining,
                "billOfSaleGeneratedAt" to sanitized.billOfSaleGeneratedAt,
                "roomStatus" to sanitized.roomStatus,
                "dealDeskId" to sanitized.dealDeskId,
                "dealDeskVersionNumber" to sanitized.dealDeskVersionNumber,
                "dealDeskAgreedPriceUsd" to sanitized.dealDeskAgreedPriceUsd,
                "dealDeskCreditedDepositUsd" to sanitized.dealDeskCreditedDepositUsd,
                "dealDeskPickupDateLabel" to sanitized.dealDeskPickupDateLabel,
                "dealDeskCleanTitleContingency" to sanitized.dealDeskCleanTitleContingency,
                "dealDeskTitleContingencyNote" to sanitized.dealDeskTitleContingencyNote,
                "dealDeskHandoffStatus" to sanitized.dealDeskHandoffStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (existingSnap == null) {
                val createPayload = mutableMapOf<String, Any?>(
                    "roomId" to sanitized.roomId,
                    "roomCode" to sanitized.roomCode,
                    "creatorId" to sanitized.creatorId,
                    "createdAt" to FieldValue.serverTimestamp()
                ).apply {
                    putAll(mutableFields)
                }.filterValues { it != null }
                @Suppress("UNCHECKED_CAST")
                docRef.set(createPayload as Map<String, Any>).await()
            } else {
                // Non-creator updates omit participant identity keys so immutable participant locks hold
                if (existingSnap.getString("creatorId") != uid) {
                    mutableFields.remove("buyerId")
                    mutableFields.remove("sellerId")
                    mutableFields.remove("participantIds")
                }
                docRef.update(mutableFields).await()
            }

            Result.success(sanitized)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val op = if (room.effectiveRoomId().isBlank()) OperationType.CREATE else OperationType.UPDATE
            handleFirestoreError(e, op, path)
            Result.failure(e)
        }
    }

    suspend fun deleteClosingRoom(roomId: String): Result<Unit> {
        val path = "closingRooms/$roomId"
        return try {
            requireUserId()
            db.collection("closingRooms").document(roomId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
