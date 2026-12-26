package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AchExceptionItem
import com.example.data.model.DueAtPickupDeferralOutcome
import com.example.data.model.FlexiblePaymentOutcome
import com.example.data.model.GigIntendedUse
import com.example.data.model.GigLeaseApplication
import com.example.data.model.GigLeaseApplicationStatus
import com.example.data.model.GigLeaseBillingEngine
import com.example.data.model.GigLeaseEngine
import com.example.data.model.GigLeasePaymentLog
import com.example.data.model.GigLeasePickupPaymentEngine
import com.example.data.model.GigLeasePlanType
import com.example.data.model.GigLeaseResponsibilityEngine
import com.example.data.model.GigPlatformOption
import com.example.data.model.IncomeCadenceOption
import com.example.data.model.PaperMailPreferences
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

/**
 * Owner-scoped repository storing Rent-to-Own & Gig-Approval applications under
 * `/users/{uid}/gigLeaseApplications/{applicationId}` using the app's named
 * Firestore database instance from `firebase_applet_config.xml`.
 */
class GigLeaseApplicationRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in to save your Rent-to-Own application.")

    fun observeMyApplications(userId: String): Flow<List<GigLeaseApplication>> = flow {
        val path = "users/$userId/gigLeaseApplications"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("gigLeaseApplications")
                .limit(25L)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GigLeaseApplication::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { app ->
                        val docId = app.effectiveId()
                        if (app.applicationId.isBlank() && docId.isNotBlank()) {
                            app.copy(applicationId = docId)
                        } else {
                            app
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
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveApplication(application: GigLeaseApplication): Result<GigLeaseApplication> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        val targetId = application.effectiveId().trim()
            .takeIf { it.isNotEmpty() }
            ?: GigLeaseEngine.newApplicationId()
        val path = "users/$uid/gigLeaseApplications/$targetId"

        return try {
            val safePlan = GigLeasePlanType.fromKey(application.planType)
            val safeStatus = GigLeaseApplicationStatus.fromKey(application.status)
            val validUseKeys = GigIntendedUse.entries.map { it.key }.toSet()
            val validPlatformKeys = GigPlatformOption.entries.map { it.key }.toSet()
            val cleanUses = application.intendedUses.distinct().filter { it in validUseKeys }.take(5)
            val cleanPlatforms = application.activeGigPlatforms.distinct().filter { it in validPlatformKeys }.take(12)
            val safeLicensePhoto = application.licensePhotoBase64?.takeIf { it.isNotBlank() && it.length <= GigLeaseEngine.MAX_THUMBNAIL_BASE64_CHARS }
            val safeGigScreenshot = application.gigApprovalScreenshotBase64?.takeIf { it.isNotBlank() && it.length <= GigLeaseEngine.MAX_THUMBNAIL_BASE64_CHARS }

            val feeWaived = GigLeaseEngine.qualifiesForBackgroundFeeWaiver(
                selectedPlatformKeys = cleanPlatforms,
                hasApprovalScreenshot = !safeGigScreenshot.isNullOrBlank()
            )
            val ledger = GigLeaseEngine.calculateLedger(safePlan, feeWaived)
            val safeDelayDays = GigLeaseResponsibilityEngine.clampFirstDueDelayDays(application.firstDueDateOffsetDays)
            val safeCadence = IncomeCadenceOption.fromKey(application.incomeCadence)
            val computedSchedule = GigLeaseResponsibilityEngine.buildPreAgreementSchedule(
                plan = safePlan,
                backgroundCheckWaived = feeWaived,
                requestedDelayDays = safeDelayDays
            )
            val safeFirstDueIso = application.firstDueDateIso.trim().take(16)
                .ifBlank { computedSchedule.firstDueDateIso }

            val sanitized = application.copy(
                id = targetId,
                applicationId = targetId,
                userId = uid,
                listingId = application.listingId?.trim()?.take(128)?.takeIf { it.isNotEmpty() },
                vehicleTitle = application.vehicleTitle.trim().take(120),
                status = safeStatus.key,
                planType = safePlan.key,
                dateOfBirth = application.dateOfBirth.trim().take(20),
                streetAddress = application.streetAddress.trim().take(120),
                city = application.city.trim().take(80),
                stateCode = GigLeaseEngine.normalizeStateCode(application.stateCode),
                zipCode = application.zipCode.filter(Char::isDigit).take(10),
                driverLicenseNumber = application.driverLicenseNumber.trim().take(40),
                licenseExpiration = application.licenseExpiration.trim().take(20),
                licensePhotoBase64 = safeLicensePhoto,
                movedRecentlyNote = application.movedRecentlyNote.trim().take(200),
                intendedUses = cleanUses,
                activeGigPlatforms = cleanPlatforms,
                gigApprovalScreenshotBase64 = safeGigScreenshot,
                backgroundCheckFeeWaived = feeWaived,
                firstPeriodUsd = ledger.firstPeriodUsd,
                refundableDepositUsd = ledger.refundableDepositUsd,
                backgroundCheckFeeUsd = ledger.backgroundCheckFeeUsd,
                totalDueAtPickupUsd = ledger.totalDueAtPickupUsd,
                firstDueDateOffsetDays = safeDelayDays,
                firstDueDateIso = safeFirstDueIso,
                incomeCadence = safeCadence.key
            )

            val docRef = db.collection("users")
                .document(uid)
                .collection("gigLeaseApplications")
                .document(targetId)

            val existingSnap = try {
                docRef.get().await().takeIf { it.exists() }
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) null else throw e
            }

            val mutableFields = mutableMapOf<String, Any?>(
                "listingId" to sanitized.listingId,
                "vehicleTitle" to sanitized.vehicleTitle,
                "status" to sanitized.status,
                "planType" to sanitized.planType,
                "dateOfBirth" to sanitized.dateOfBirth,
                "streetAddress" to sanitized.streetAddress,
                "city" to sanitized.city,
                "stateCode" to sanitized.stateCode,
                "zipCode" to sanitized.zipCode,
                "driverLicenseNumber" to sanitized.driverLicenseNumber,
                "licenseExpiration" to sanitized.licenseExpiration,
                "licensePhotoBase64" to sanitized.licensePhotoBase64,
                "licenseValidNonSuspended" to sanitized.licenseValidNonSuspended,
                "noDuiPast5Years" to sanitized.noDuiPast5Years,
                "noMajorAccidentsPast3Years" to sanitized.noMajorAccidentsPast3Years,
                "mvrConsentAccepted" to sanitized.mvrConsentAccepted,
                "movedRecentlyNote" to sanitized.movedRecentlyNote,
                "intendedUses" to sanitized.intendedUses,
                "activeGigPlatforms" to sanitized.activeGigPlatforms,
                "gigApprovalScreenshotBase64" to sanitized.gigApprovalScreenshotBase64,
                "backgroundCheckFeeWaived" to sanitized.backgroundCheckFeeWaived,
                "firstPeriodUsd" to sanitized.firstPeriodUsd,
                "refundableDepositUsd" to sanitized.refundableDepositUsd,
                "backgroundCheckFeeUsd" to sanitized.backgroundCheckFeeUsd,
                "totalDueAtPickupUsd" to sanitized.totalDueAtPickupUsd,
                "firstDueDateOffsetDays" to sanitized.firstDueDateOffsetDays,
                "firstDueDateIso" to sanitized.firstDueDateIso,
                "incomeCadence" to sanitized.incomeCadence,
                "rideshareEndorsementAcknowledged" to sanitized.rideshareEndorsementAcknowledged,
                "sixMonthMinimumAcknowledged" to sanitized.sixMonthMinimumAcknowledged,
                "conditionalBgCheckAuthorized" to sanitized.conditionalBgCheckAuthorized,
                "termsPrivacyCertified" to sanitized.termsPrivacyCertified,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (safeStatus == GigLeaseApplicationStatus.SUBMITTED) {
                mutableFields["reviewStage"] = sanitized.reviewStage
                    ?.takeIf { it in setOf("SUBMITTED", "MVR_SCREENING", "FLEET_REVIEW") }
                    ?: "SUBMITTED"
            } else if (safeStatus == GigLeaseApplicationStatus.DRAFT) {
                mutableFields["reviewStage"] = "DRAFT"
            }

            if (existingSnap == null) {
                val createPayload = mutableMapOf<String, Any?>(
                    "applicationId" to sanitized.applicationId,
                    "userId" to sanitized.userId,
                    "createdAt" to FieldValue.serverTimestamp()
                ).apply {
                    putAll(mutableFields)
                }.filterValues { it != null }
                @Suppress("UNCHECKED_CAST")
                docRef.set(createPayload as Map<String, Any>).await()
            } else {
                docRef.update(mutableFields).await()
            }

            Result.success(sanitized)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val op = if (application.effectiveId().isBlank()) OperationType.CREATE else OperationType.UPDATE
            handleFirestoreError(e, op, path)
            Result.failure(e)
        }
    }

    suspend fun withdrawApplication(applicationId: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanId = applicationId.trim()
        if (cleanId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Invalid application ID."))
        }
        val path = "users/$uid/gigLeaseApplications/$cleanId"
        return try {
            db.collection("users")
                .document(uid)
                .collection("gigLeaseApplications")
                .document(cleanId)
                .update(
                    mapOf(
                        "status" to GigLeaseApplicationStatus.WITHDRAWN.key,
                        "reviewStage" to GigLeaseApplicationStatus.WITHDRAWN.key,
                        "withdrawnAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveDueAtPickupDeferral(
        applicationId: String,
        outcome: DueAtPickupDeferralOutcome
    ): Result<DueAtPickupDeferralOutcome> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanId = applicationId.trim()
        if (cleanId.isEmpty()) return Result.failure(IllegalArgumentException("Invalid application ID."))
        val path = "users/$uid/gigLeaseApplications/$cleanId"

        val cleanLogs = outcome.updatedLogs
            .map { GigLeasePickupPaymentEngine.sanitizePaymentLog(it) }
            .sortedByDescending { it.createdAtMillis }
            .take(GigLeasePickupPaymentEngine.MAX_PAYMENT_LOGS)

        val cleanCarriedShortfall = outcome.updatedCarriedShortfallUsd.coerceIn(0L, 50_000L)
        val cleanOffsetDays = outcome.firstDueDateOffsetDays.coerceIn(3, 14)
        val cleanFirstDueDateIso = outcome.firstDueDateIso.trim().take(16)
        val cleanPickupScheduleNote = outcome.pickupScheduleNote.trim().take(160)
        val cleanLastShortfallNote = outcome.lastShortfallNote.trim().take(180)
        val cleanInsufficientFundsDeclaredAtIso = outcome.insufficientFundsDeclaredAtIso.trim().take(16)

        val sanitizedOutcome = outcome.copy(
            updatedLogs = cleanLogs,
            updatedCarriedShortfallUsd = cleanCarriedShortfall,
            firstDueDateOffsetDays = cleanOffsetDays,
            firstDueDateIso = cleanFirstDueDateIso,
            pickupScheduleNote = cleanPickupScheduleNote,
            lastShortfallNote = cleanLastShortfallNote,
            insufficientFundsDeclaredAtIso = cleanInsufficientFundsDeclaredAtIso
        )

        return try {
            db.collection("users")
                .document(uid)
                .collection("gigLeaseApplications")
                .document(cleanId)
                .update(
                    mapOf(
                        "pickupSettlementConfirmed" to sanitizedOutcome.pickupSettlementConfirmed,
                        "pickupScheduleNote" to sanitizedOutcome.pickupScheduleNote,
                        "leasePaymentLogs" to paymentLogsToFirestoreList(cleanLogs),
                        "firstDueDateOffsetDays" to sanitizedOutcome.firstDueDateOffsetDays,
                        "firstDueDateIso" to sanitizedOutcome.firstDueDateIso,
                        "carriedForwardShortfallUsd" to sanitizedOutcome.updatedCarriedShortfallUsd,
                        "lastShortfallNote" to sanitizedOutcome.lastShortfallNote,
                        "insufficientFundsDeclaredAtIso" to sanitizedOutcome.insufficientFundsDeclaredAtIso,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(sanitizedOutcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun savePickupProgress(
        applicationId: String,
        completedChecklistIds: List<String>,
        pickupScheduleNote: String,
        pickupSettlementConfirmed: Boolean
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanId = applicationId.trim()
        if (cleanId.isEmpty()) return Result.failure(IllegalArgumentException("Invalid application ID."))
        val path = "users/$uid/gigLeaseApplications/$cleanId"
        val cleanIds = completedChecklistIds.distinct()
            .filter { it in GigLeasePickupPaymentEngine.validPickupItemIds }
            .take(10)
        val cleanNote = pickupScheduleNote.trim().take(GigLeasePickupPaymentEngine.MAX_PICKUP_NOTE_CHARS)
        return try {
            db.collection("users")
                .document(uid)
                .collection("gigLeaseApplications")
                .document(cleanId)
                .update(
                    mapOf(
                        "pickupChecklistIds" to cleanIds,
                        "pickupScheduleNote" to cleanNote,
                        "pickupSettlementConfirmed" to pickupSettlementConfirmed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun savePaymentLogs(
        applicationId: String,
        logs: List<GigLeasePaymentLog>
    ): Result<List<GigLeasePaymentLog>> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanId = applicationId.trim()
        if (cleanId.isEmpty()) return Result.failure(IllegalArgumentException("Invalid application ID."))
        val path = "users/$uid/gigLeaseApplications/$cleanId"
        val cleanLogs = logs
            .map { GigLeasePickupPaymentEngine.sanitizePaymentLog(it) }
            .sortedByDescending { it.createdAtMillis }
            .take(GigLeasePickupPaymentEngine.MAX_PAYMENT_LOGS)
        val firestoreList = paymentLogsToFirestoreList(cleanLogs)
        return try {
            db.collection("users")
                .document(uid)
                .collection("gigLeaseApplications")
                .document(cleanId)
                .update(
                    mapOf(
                        "leasePaymentLogs" to firestoreList,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(cleanLogs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveFlexibleBillingPayment(
        applicationId: String,
        outcome: FlexiblePaymentOutcome
    ): Result<FlexiblePaymentOutcome> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanId = applicationId.trim()
        if (cleanId.isEmpty()) return Result.failure(IllegalArgumentException("Invalid application ID."))
        val path = "users/$uid/gigLeaseApplications/$cleanId"
        val cleanLogs = outcome.updatedLogs
            .map { GigLeasePickupPaymentEngine.sanitizePaymentLog(it) }
            .sortedByDescending { it.createdAtMillis }
            .take(GigLeasePickupPaymentEngine.MAX_PAYMENT_LOGS)
        val cleanAchItems = outcome.updatedAchExceptionItems
            .map { GigLeaseBillingEngine.sanitizeAchItem(it) }
            .take(GigLeaseBillingEngine.MAX_ACH_ITEMS)
        val sanitizedOutcome = outcome.copy(
            updatedLogs = cleanLogs,
            updatedCarriedShortfallUsd = outcome.updatedCarriedShortfallUsd.coerceIn(0L, 50_000L),
            lastShortfallNote = outcome.lastShortfallNote.trim().take(GigLeaseBillingEngine.MAX_SHORTFALL_NOTE_CHARS),
            insufficientFundsDeclaredAtIso = outcome.insufficientFundsDeclaredAtIso.trim().take(16),
            bankInstitutionLabel = GigLeaseBillingEngine.sanitizeInstitutionLabel(outcome.bankInstitutionLabel),
            bankAccountLast4 = GigLeaseBillingEngine.sanitizeLast4(outcome.bankAccountLast4),
            updatedAchExceptionItems = cleanAchItems
        )
        return try {
            db.collection("users")
                .document(uid)
                .collection("gigLeaseApplications")
                .document(cleanId)
                .update(
                    mapOf(
                        "leasePaymentLogs" to paymentLogsToFirestoreList(cleanLogs),
                        "carriedForwardShortfallUsd" to sanitizedOutcome.updatedCarriedShortfallUsd,
                        "lastShortfallNote" to sanitizedOutcome.lastShortfallNote,
                        "insufficientFundsDeclaredAtIso" to sanitizedOutcome.insufficientFundsDeclaredAtIso,
                        "bankInstitutionLabel" to sanitizedOutcome.bankInstitutionLabel,
                        "bankAccountLast4" to sanitizedOutcome.bankAccountLast4,
                        "achExceptionItems" to achItemsToFirestoreList(cleanAchItems),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(sanitizedOutcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAchExceptionDecisions(
        applicationId: String,
        items: List<AchExceptionItem>,
        carriedForwardShortfallUsd: Long
    ): Result<Pair<List<AchExceptionItem>, Long>> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanId = applicationId.trim()
        if (cleanId.isEmpty()) return Result.failure(IllegalArgumentException("Invalid application ID."))
        val path = "users/$uid/gigLeaseApplications/$cleanId"
        val cleanItems = items
            .map { GigLeaseBillingEngine.sanitizeAchItem(it) }
            .take(GigLeaseBillingEngine.MAX_ACH_ITEMS)
        val safeCarry = carriedForwardShortfallUsd.coerceIn(0L, 50_000L)
        return try {
            db.collection("users")
                .document(uid)
                .collection("gigLeaseApplications")
                .document(cleanId)
                .update(
                    mapOf(
                        "achExceptionItems" to achItemsToFirestoreList(cleanItems),
                        "carriedForwardShortfallUsd" to safeCarry,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(cleanItems to safeCarry)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun savePaperMailPreferences(
        applicationId: String,
        preferences: PaperMailPreferences
    ): Result<PaperMailPreferences> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanId = applicationId.trim()
        if (cleanId.isEmpty()) return Result.failure(IllegalArgumentException("Invalid application ID."))
        val path = "users/$uid/gigLeaseApplications/$cleanId"
        val clean = GigLeaseBillingEngine.sanitizePaperMailPreferences(preferences)
        return try {
            db.collection("users")
                .document(uid)
                .collection("gigLeaseApplications")
                .document(cleanId)
                .update(
                    mapOf(
                        "paperMailEnabled" to clean.paperMailEnabled,
                        "paperMailScope" to clean.scope.key,
                        "paperMailRecipient" to clean.recipient,
                        "paperMailStreet" to clean.street,
                        "paperMailUnit" to clean.unit,
                        "paperMailCity" to clean.city,
                        "paperMailState" to clean.stateCode,
                        "paperMailZip" to clean.zipCode,
                        "paperMailStatus" to clean.status.key,
                        "paperMailTrackingRef" to clean.trackingRef,
                        "paperMailUpdatedIso" to clean.updatedIso,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(clean)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun paymentLogsToFirestoreList(logs: List<GigLeasePaymentLog>): List<Map<String, Any>> =
        logs.map { entry ->
            mapOf(
                "paymentId" to entry.paymentId,
                "amountUsd" to entry.amountUsd,
                "daysCovered" to entry.daysCovered,
                "paidDateIso" to entry.paidDateIso,
                "referenceNote" to entry.referenceNote,
                "createdAtMillis" to entry.createdAtMillis,
                "paymentChannel" to entry.paymentChannel,
                "shortfallRolledUsd" to entry.shortfallRolledUsd,
                "insufficientFundsDeclared" to entry.insufficientFundsDeclared,
                "bankRefLast4" to entry.bankRefLast4
            )
        }

    private fun achItemsToFirestoreList(items: List<AchExceptionItem>): List<Map<String, Any>> =
        items.map { item ->
            mapOf(
                "itemId" to item.itemId,
                "institutionLabel" to item.institutionLabel,
                "accountLast4" to item.accountLast4,
                "amountUsd" to item.amountUsd,
                "cutoffWindowLabel" to item.cutoffWindowLabel,
                "decision" to item.decision,
                "overdraftFeeAccepted" to item.overdraftFeeAccepted,
                "rolledToNextBillUsd" to item.rolledToNextBillUsd,
                "status" to item.status,
                "reasonLabel" to item.reasonLabel,
                "updatedAtMillis" to item.updatedAtMillis
            )
        }

    suspend fun deleteApplication(applicationId: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/gigLeaseApplications/$applicationId"
        return try {
            db.collection("users")
                .document(uid)
                .collection("gigLeaseApplications")
                .document(applicationId)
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
}
