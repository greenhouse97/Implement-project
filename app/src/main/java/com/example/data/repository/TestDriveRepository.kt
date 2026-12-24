package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.TestDriveAppointment
import com.example.data.model.TestDriveEngine
import com.example.data.model.TestDriveStatus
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

class TestDriveRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before managing test drives.")

    fun observeMyAppointments(currentUserId: String): Flow<List<TestDriveAppointment>> = flow {
        val path = COLLECTION_PATH
        emitAll(
            db.collection(COLLECTION_PATH)
                .whereArrayContains("participantIds", currentUserId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TestDriveAppointment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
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

    suspend fun proposeOrReRequestAppointment(
        listingId: String,
        vehicleTitle: String,
        listingPrice: Long,
        dealerId: String?,
        dealerName: String?,
        buyerName: String,
        sellerId: String,
        sellerName: String,
        scheduledDateLabel: String,
        timeWindowLabel: String,
        meetupLocation: String,
        buyerNote: String,
        hasTradeIn: Boolean,
        tradeInSummary: String?,
        existingAppointment: TestDriveAppointment? = null
    ): Result<String> {
        var docPath = COLLECTION_PATH
        return try {
            val uid = requireUserId()
            val cleanDate = scheduledDateLabel.trim().take(60)
            val cleanTime = timeWindowLabel.trim().take(60)
            val cleanLoc = meetupLocation.trim().take(160)
            val cleanBuyerNote = buyerNote.trim().take(400)
            val cleanTradeSummary = tradeInSummary?.trim()?.take(240)?.takeIf { it.isNotEmpty() && hasTradeIn }
            require(cleanDate.length >= 3) { "Please select or enter a preferred date." }
            require(cleanTime.length >= 3) { "Please choose a time window." }
            require(cleanLoc.length >= 3) { "Please enter a showroom or meetup location." }

            val buyerId = existingAppointment?.buyerId ?: uid
            val appointmentId = TestDriveEngine.resolveAppointmentId(listingId, buyerId)
            val docRef = db.collection(COLLECTION_PATH).document(appointmentId)
            docPath = docRef.path

            val existing = existingAppointment ?: run {
                val snap = docRef.get().await()
                if (snap.exists()) {
                    snap.toObject(
                        TestDriveAppointment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else null
            }

            if (existing == null) {
                require(uid != sellerId) { "Sellers cannot book a buyer test drive on their own listing." }
                val payload = mapOf(
                    "appointmentId" to appointmentId,
                    "listingId" to listingId,
                    "vehicleTitle" to vehicleTitle.trim().take(120).ifBlank { "Vehicle" },
                    "listingPrice" to listingPrice.coerceIn(0L, 10_000_000L),
                    "dealerId" to dealerId?.trim()?.takeIf { it.isNotEmpty() },
                    "dealerName" to dealerName?.trim()?.take(80)?.takeIf { it.isNotEmpty() },
                    "buyerId" to uid,
                    "buyerName" to buyerName.trim().take(50).ifBlank { "Local Buyer" },
                    "sellerId" to sellerId,
                    "sellerName" to sellerName.trim().take(50).ifBlank { "Seller" },
                    "participantIds" to listOf(uid, sellerId),
                    "scheduledDateLabel" to cleanDate,
                    "timeWindowLabel" to cleanTime,
                    "meetupLocation" to cleanLoc,
                    "buyerNote" to cleanBuyerNote,
                    "responseNote" to "",
                    "hasTradeIn" to hasTradeIn,
                    "tradeInSummary" to cleanTradeSummary,
                    "status" to TestDriveStatus.REQUESTED.key,
                    "lastProposedByUid" to uid,
                    "lastProposedByRole" to "BUYER",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            } else {
                val actorRole = if (uid == existing.buyerId) "BUYER" else "SELLER"
                val updates = mutableMapOf<String, Any?>(
                    "scheduledDateLabel" to cleanDate,
                    "timeWindowLabel" to cleanTime,
                    "meetupLocation" to cleanLoc,
                    "buyerNote" to cleanBuyerNote,
                    "responseNote" to if (actorRole == "SELLER") "Proposed new date/time" else "Updated request",
                    "hasTradeIn" to hasTradeIn,
                    "tradeInSummary" to cleanTradeSummary,
                    "status" to TestDriveStatus.RESCHEDULED.key,
                    "lastProposedByUid" to uid,
                    "lastProposedByRole" to actorRole,
                    "confirmedAt" to null,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(appointmentId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun rescheduleAppointment(
        appointment: TestDriveAppointment,
        scheduledDateLabel: String,
        timeWindowLabel: String,
        meetupLocation: String,
        responseNote: String
    ): Result<Unit> {
        val docPath = "$COLLECTION_PATH/${appointment.effectiveId()}"
        return try {
            val uid = requireUserId()
            require(TestDriveEngine.canReschedule(appointment, uid)) {
                "Only participants can reschedule an open appointment."
            }
            val cleanDate = scheduledDateLabel.trim().take(60)
            val cleanTime = timeWindowLabel.trim().take(60)
            val cleanLoc = meetupLocation.trim().take(160)
            val cleanResp = responseNote.trim().take(300)
            require(cleanDate.length >= 3 && cleanTime.length >= 3 && cleanLoc.length >= 3) {
                "Date, time window, and location are required."
            }
            val actorRole = if (uid == appointment.buyerId) "BUYER" else "SELLER"

            db.collection(COLLECTION_PATH).document(appointment.effectiveId()).update(
                mapOf(
                    "scheduledDateLabel" to cleanDate,
                    "timeWindowLabel" to cleanTime,
                    "meetupLocation" to cleanLoc,
                    "buyerNote" to appointment.buyerNote,
                    "responseNote" to cleanResp,
                    "hasTradeIn" to appointment.hasTradeIn,
                    "tradeInSummary" to appointment.tradeInSummary,
                    "status" to TestDriveStatus.RESCHEDULED.key,
                    "lastProposedByUid" to uid,
                    "lastProposedByRole" to actorRole,
                    "confirmedAt" to null,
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

    suspend fun confirmAppointment(
        appointment: TestDriveAppointment,
        responseNote: String = "Confirmed!"
    ): Result<Unit> {
        val docPath = "$COLLECTION_PATH/${appointment.effectiveId()}"
        return try {
            val uid = requireUserId()
            require(TestDriveEngine.canConfirm(appointment, uid)) {
                "Waiting for the counterparty to confirm this proposed time."
            }
            db.collection(COLLECTION_PATH).document(appointment.effectiveId()).update(
                mapOf(
                    "status" to TestDriveStatus.CONFIRMED.key,
                    "responseNote" to responseNote.trim().take(300),
                    "confirmedAt" to FieldValue.serverTimestamp(),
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

    suspend fun declineAppointment(
        appointment: TestDriveAppointment,
        responseNote: String = "Unable to accommodate this time."
    ): Result<Unit> {
        val docPath = "$COLLECTION_PATH/${appointment.effectiveId()}"
        return try {
            val uid = requireUserId()
            require(TestDriveEngine.canDecline(appointment, uid)) {
                "Only the seller can decline this appointment request."
            }
            db.collection(COLLECTION_PATH).document(appointment.effectiveId()).update(
                mapOf(
                    "status" to TestDriveStatus.DECLINED.key,
                    "responseNote" to responseNote.trim().take(300),
                    "confirmedAt" to null,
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

    suspend fun cancelAppointment(
        appointment: TestDriveAppointment,
        responseNote: String = "Cancelled by buyer."
    ): Result<Unit> {
        val docPath = "$COLLECTION_PATH/${appointment.effectiveId()}"
        return try {
            val uid = requireUserId()
            require(TestDriveEngine.canCancel(appointment, uid)) {
                "Only the buyer can cancel this appointment."
            }
            db.collection(COLLECTION_PATH).document(appointment.effectiveId()).update(
                mapOf(
                    "status" to TestDriveStatus.CANCELLED.key,
                    "responseNote" to responseNote.trim().take(300),
                    "confirmedAt" to null,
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

    suspend fun completeAppointment(
        appointment: TestDriveAppointment,
        responseNote: String = "Test drive completed."
    ): Result<Unit> {
        val docPath = "$COLLECTION_PATH/${appointment.effectiveId()}"
        return try {
            val uid = requireUserId()
            require(TestDriveEngine.canComplete(appointment, uid)) {
                "Only confirmed appointments can be marked completed."
            }
            db.collection(COLLECTION_PATH).document(appointment.effectiveId()).update(
                mapOf(
                    "status" to TestDriveStatus.COMPLETED.key,
                    "responseNote" to responseNote.trim().take(300),
                    "completedAt" to FieldValue.serverTimestamp(),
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

    companion object {
        const val COLLECTION_PATH = "testDriveAppointments"
    }
}
