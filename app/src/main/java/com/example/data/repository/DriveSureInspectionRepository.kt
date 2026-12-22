package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.DriveSureInspection
import com.example.data.model.DriveSureInspectionEngine
import com.example.data.model.InspectionChecklistItem
import com.example.data.model.InspectionPhoto
import com.example.data.model.InspectionStatus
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

class DriveSureInspectionRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val collectionPath = "inspections"

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in to request or manage vehicle inspections.")

    fun observeMyInspections(userId: String): Flow<List<DriveSureInspection>> = flow {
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
                        DriveSureInspection::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { item ->
                        val resolvedId = item.effectiveId()
                        if (item.inspectionId.isBlank() && resolvedId.isNotBlank()) {
                            item.copy(inspectionId = resolvedId)
                        } else {
                            item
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

    suspend fun createRequest(inspection: DriveSureInspection): Result<DriveSureInspection> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (inspection.buyerId != uid) {
            return Result.failure(IllegalStateException("Only the authenticated buyer can submit an inspection request."))
        }
        val docId = inspection.effectiveId().ifBlank { DriveSureInspectionEngine.newInspectionId() }
        val path = "$collectionPath/$docId"
        return try {
            val payload = hashMapOf<String, Any?>(
                "inspectionId" to docId,
                "listingId" to inspection.listingId,
                "vehicleTitle" to inspection.vehicleTitle.take(120),
                "closingRoomId" to inspection.closingRoomId,
                "buyerId" to uid,
                "buyerName" to inspection.buyerName.ifBlank { "Buyer" }.take(50),
                "sellerId" to inspection.sellerId,
                "sellerName" to inspection.sellerName.ifBlank { "Seller" }.take(50),
                "participantIds" to listOf(uid, inspection.sellerId),
                "status" to InspectionStatus.REQUESTED.key,
                "proposedDateTimeLabel" to inspection.proposedDateTimeLabel.take(80),
                "proposedLocation" to inspection.proposedLocation.take(160),
                "buyerMessage" to inspection.buyerMessage.take(400),
                "responseNote" to "",
                "lastProposalByUid" to uid,
                "lastProposalByRole" to "BUYER",
                "activityLog" to inspection.activityLog.takeLast(DriveSureInspectionEngine.MAX_ACTIVITY_ENTRIES).map { it.toMap() },
                "inspectorName" to "",
                "inspectorCredentials" to "",
                "checklistItems" to DriveSureInspectionEngine.normalizedChecklist(inspection.checklistItems).map { it.toMap() },
                "photos" to emptyList<Map<String, Any>>(),
                "lastEditedByUid" to uid,
                "lastEditedByName" to inspection.buyerName.ifBlank { "Buyer" }.take(50),
                "lastEditedByRole" to "BUYER",
                "disclaimerAcknowledged" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            db.collection(collectionPath).document(docId).set(payload).await()
            Result.success(inspection.copy(id = docId, inspectionId = docId))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptProposal(
        updated: DriveSureInspection
    ): Result<DriveSureInspection> {
        return try {
            val uid = requireUserId()
            val docId = updated.effectiveId()
            val path = "$collectionPath/$docId"
            val updates = mapOf(
                "status" to InspectionStatus.ACCEPTED.key,
                "responseNote" to updated.responseNote.take(300),
                "lastEditedByUid" to uid,
                "lastEditedByName" to updated.lastEditedByName.take(50),
                "lastEditedByRole" to updated.lastEditedByRole,
                "activityLog" to updated.activityLog.takeLast(DriveSureInspectionEngine.MAX_ACTIVITY_ENTRIES).map { it.toMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(collectionPath).document(docId).update(updates).await()
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$collectionPath/${updated.effectiveId()}")
            Result.failure(e)
        }
    }

    suspend fun counterProposal(
        updated: DriveSureInspection
    ): Result<DriveSureInspection> {
        return try {
            val uid = requireUserId()
            val docId = updated.effectiveId()
            val path = "$collectionPath/$docId"
            val updates = mapOf(
                "status" to InspectionStatus.COUNTER_PROPOSED.key,
                "proposedDateTimeLabel" to updated.proposedDateTimeLabel.take(80),
                "proposedLocation" to updated.proposedLocation.take(160),
                "responseNote" to updated.responseNote.take(300),
                "lastProposalByUid" to uid,
                "lastProposalByRole" to updated.lastProposalByRole,
                "lastEditedByUid" to uid,
                "lastEditedByName" to updated.lastEditedByName.take(50),
                "lastEditedByRole" to updated.lastEditedByRole,
                "activityLog" to updated.activityLog.takeLast(DriveSureInspectionEngine.MAX_ACTIVITY_ENTRIES).map { it.toMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(collectionPath).document(docId).update(updates).await()
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$collectionPath/${updated.effectiveId()}")
            Result.failure(e)
        }
    }

    suspend fun declineOrCancel(
        updated: DriveSureInspection
    ): Result<DriveSureInspection> {
        return try {
            val uid = requireUserId()
            val docId = updated.effectiveId()
            val path = "$collectionPath/$docId"
            val updates = mapOf(
                "status" to updated.status,
                "responseNote" to updated.responseNote.take(300),
                "lastEditedByUid" to uid,
                "lastEditedByName" to updated.lastEditedByName.take(50),
                "lastEditedByRole" to updated.lastEditedByRole,
                "activityLog" to updated.activityLog.takeLast(DriveSureInspectionEngine.MAX_ACTIVITY_ENTRIES).map { it.toMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(collectionPath).document(docId).update(updates).await()
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$collectionPath/${updated.effectiveId()}")
            Result.failure(e)
        }
    }

    suspend fun saveChecklistDraft(
        updated: DriveSureInspection
    ): Result<DriveSureInspection> {
        return try {
            val uid = requireUserId()
            val docId = updated.effectiveId()
            val updates = mapOf(
                "status" to InspectionStatus.REPORT_IN_PROGRESS.key,
                "inspectorName" to updated.inspectorName.take(80),
                "inspectorCredentials" to updated.inspectorCredentials.take(120),
                "checklistItems" to DriveSureInspectionEngine.normalizedChecklist(updated.checklistItems).map { it.toMap() },
                "photos" to updated.photos.take(DriveSureInspectionEngine.MAX_PHOTOS).map { it.toMap() },
                "lastEditedByUid" to uid,
                "lastEditedByName" to updated.lastEditedByName.take(50),
                "lastEditedByRole" to updated.lastEditedByRole,
                "activityLog" to updated.activityLog.takeLast(DriveSureInspectionEngine.MAX_ACTIVITY_ENTRIES).map { it.toMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(collectionPath).document(docId).update(updates).await()
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$collectionPath/${updated.effectiveId()}")
            Result.failure(e)
        }
    }

    suspend fun finalizeReport(
        updated: DriveSureInspection
    ): Result<DriveSureInspection> {
        return try {
            val uid = requireUserId()
            val docId = updated.effectiveId()
            val updates = mapOf(
                "status" to InspectionStatus.COMPLETED.key,
                "inspectorName" to updated.inspectorName.take(80),
                "inspectorCredentials" to updated.inspectorCredentials.take(120),
                "checklistItems" to DriveSureInspectionEngine.normalizedChecklist(updated.checklistItems).map { it.toMap() },
                "photos" to updated.photos.take(DriveSureInspectionEngine.MAX_PHOTOS).map { it.toMap() },
                "lastEditedByUid" to uid,
                "lastEditedByName" to updated.lastEditedByName.take(50),
                "lastEditedByRole" to updated.lastEditedByRole,
                "finalizedByUid" to uid,
                "finalizedByName" to (updated.finalizedByName ?: updated.lastEditedByName).take(50),
                "finalizedByRole" to (updated.finalizedByRole ?: updated.lastEditedByRole),
                "finalizedAt" to FieldValue.serverTimestamp(),
                "disclaimerAcknowledged" to true,
                "activityLog" to updated.activityLog.takeLast(DriveSureInspectionEngine.MAX_ACTIVITY_ENTRIES).map { it.toMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(collectionPath).document(docId).update(updates).await()
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$collectionPath/${updated.effectiveId()}")
            Result.failure(e)
        }
    }

    suspend fun linkClosingRoom(
        inspectionId: String,
        closingRoomId: String
    ): Result<Unit> {
        return try {
            requireUserId()
            val updates = mapOf(
                "closingRoomId" to closingRoomId,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(collectionPath).document(inspectionId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$collectionPath/$inspectionId")
            Result.failure(e)
        }
    }
}
