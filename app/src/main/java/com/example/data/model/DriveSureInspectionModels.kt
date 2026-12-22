package com.example.data.model

import android.content.Context
import android.net.Uri
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class InspectionStatus(
    val key: String,
    val label: String,
    val shortLabel: String
) {
    REQUESTED("REQUESTED", "Requested", "Requested"),
    COUNTER_PROPOSED("COUNTER_PROPOSED", "New Time Proposed", "Countered"),
    ACCEPTED("ACCEPTED", "Accepted", "Accepted"),
    DECLINED("DECLINED", "Declined", "Declined"),
    CANCELLED("CANCELLED", "Cancelled", "Cancelled"),
    REPORT_IN_PROGRESS("REPORT_IN_PROGRESS", "Checklist In Progress", "In Progress"),
    COMPLETED("COMPLETED", "Report Completed", "Completed");

    val isOpenRequest: Boolean
        get() = this == REQUESTED || this == COUNTER_PROPOSED

    val isTerminal: Boolean
        get() = this == DECLINED || this == CANCELLED || this == COMPLETED

    val canEditChecklist: Boolean
        get() = this == ACCEPTED || this == REPORT_IN_PROGRESS

    companion object {
        fun fromKey(raw: String?): InspectionStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: REQUESTED
    }
}

enum class InspectionPartyRole(
    val key: String,
    val label: String
) {
    BUYER("BUYER", "Buyer"),
    SELLER("SELLER", "Seller");

    companion object {
        fun fromKey(raw: String?): InspectionPartyRole =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: BUYER
    }
}

enum class InspectionCheckResult(
    val key: String,
    val label: String
) {
    PASS("PASS", "Pass"),
    NEEDS_ATTENTION("NEEDS_ATTENTION", "Needs attention"),
    NOT_INSPECTED("NOT_INSPECTED", "Not inspected");

    companion object {
        fun fromKey(raw: String?): InspectionCheckResult =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: NOT_INSPECTED
    }
}

enum class InspectionSection(
    val key: String,
    val title: String,
    val subtitle: String
) {
    EXTERIOR_BODY("EXTERIOR_BODY", "Exterior & Body", "Panels, glass, lighting, and visible underbody"),
    INTERIOR_ELECTRONICS("INTERIOR_ELECTRONICS", "Interior & Electronics", "Warning lights, cabin tech, HVAC, and restraints"),
    ENGINE_MECHANICAL("ENGINE_MECHANICAL", "Engine & Mechanical", "Cold start, fluids, belts, battery, and exhaust"),
    TIRES_BRAKES_SUSPENSION("TIRES_BRAKES_SUSPENSION", "Tires, Brakes & Suspension", "Tread, brake wear, shocks, and steering feel"),
    TEST_DRIVE_VIN("TEST_DRIVE_VIN", "Test Drive & VIN Check", "Road behavior and VIN/odometer match");

    companion object {
        fun fromKey(raw: String?): InspectionSection =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: EXTERIOR_BODY
    }
}

@Keep
@IgnoreExtraProperties
data class InspectionChecklistItem(
    val itemId: String = "",
    val sectionKey: String = InspectionSection.EXTERIOR_BODY.key,
    val label: String = "",
    val result: String = InspectionCheckResult.NOT_INSPECTED.key,
    val notes: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "itemId" to itemId.take(64),
        "sectionKey" to InspectionSection.fromKey(sectionKey).key,
        "label" to label.take(80),
        "result" to InspectionCheckResult.fromKey(result).key,
        "notes" to notes.take(300)
    )
}

@Keep
@IgnoreExtraProperties
data class InspectionPhoto(
    val photoId: String = "",
    val caption: String = "",
    val imageBase64: String = "",
    val addedByUid: String = "",
    val addedByName: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "photoId" to photoId.take(64),
        "caption" to caption.take(120),
        "imageBase64" to imageBase64.take(DriveSureInspectionEngine.MAX_PHOTO_BASE64_CHARS),
        "addedByUid" to addedByUid.take(128),
        "addedByName" to addedByName.take(50)
    )
}

@Keep
@IgnoreExtraProperties
data class InspectionActivityEntry(
    val actorUid: String = "",
    val actorName: String = "",
    val actorRole: String = InspectionPartyRole.BUYER.key,
    val actionType: String = "",
    val summary: String = "",
    val timestampLabel: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "actorUid" to actorUid.take(128),
        "actorName" to actorName.take(50),
        "actorRole" to InspectionPartyRole.fromKey(actorRole).key,
        "actionType" to actionType.take(40),
        "summary" to summary.take(240),
        "timestampLabel" to timestampLabel.take(60)
    )
}

/**
 * Independent pre-purchase vehicle inspection record synced in Firestore
 * (`/inspections/{inspectionId}`) exclusively between the buyer and seller.
 * Boolean properties avoid the `is` prefix for exact Firestore serialization parity.
 */
@Keep
@IgnoreExtraProperties
data class DriveSureInspection(
    @DocumentId
    val id: String = "",
    val inspectionId: String = "",
    val listingId: String = "",
    val vehicleTitle: String = "",
    val closingRoomId: String? = null,
    val buyerId: String = "",
    val buyerName: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val participantIds: List<String> = emptyList(),
    val status: String = InspectionStatus.REQUESTED.key,
    val proposedDateTimeLabel: String = "",
    val proposedLocation: String = "",
    val buyerMessage: String = "",
    val responseNote: String = "",
    val lastProposalByUid: String = "",
    val lastProposalByRole: String = InspectionPartyRole.BUYER.key,
    val activityLog: List<InspectionActivityEntry> = emptyList(),
    val inspectorName: String = "",
    val inspectorCredentials: String = "",
    val checklistItems: List<InspectionChecklistItem> = emptyList(),
    val photos: List<InspectionPhoto> = emptyList(),
    val lastEditedByUid: String = "",
    val lastEditedByName: String = "",
    val lastEditedByRole: String = InspectionPartyRole.BUYER.key,
    val finalizedByUid: String? = null,
    val finalizedByName: String? = null,
    val finalizedByRole: String? = null,
    val finalizedAt: Timestamp? = null,
    val disclaimerAcknowledged: Boolean = false,
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    @ServerTimestamp
    val updatedAt: Timestamp? = null
) {
    fun effectiveId(): String = inspectionId.ifBlank { id }
    fun statusEnum(): InspectionStatus = InspectionStatus.fromKey(status)
    fun roleFor(userId: String): InspectionPartyRole? = when (userId) {
        buyerId -> InspectionPartyRole.BUYER
        sellerId -> InspectionPartyRole.SELLER
        else -> null
    }
    fun isParticipant(userId: String): Boolean =
        userId.isNotBlank() && (userId == buyerId || userId == sellerId || participantIds.contains(userId))
}

data class InspectionSummaryCounts(
    val totalCount: Int,
    val passCount: Int,
    val needsAttentionCount: Int,
    val notInspectedCount: Int
)

object DriveSureInspectionEngine {
    const val MAX_PHOTOS = 3
    const val MAX_PHOTO_BASE64_CHARS = 160_000
    const val MAX_ACTIVITY_ENTRIES = 30
    const val EXPECTED_CHECKLIST_COUNT = 16

    const val UNVERIFIED_INSPECTOR_BADGE = "User-provided · Unverified"
    const val UNVERIFIED_INSPECTOR_NOTE =
        "Inspector name and credentials are entered by the buyer or seller and are not verified by this app."
    const val NO_GUARANTEE_DISCLAIMER =
        "This checklist records user-entered observations only and does not guarantee the vehicle's condition, safety, or future reliability."

    fun defaultChecklist(): List<InspectionChecklistItem> = listOf(
        // Exterior & Body (3)
        InspectionChecklistItem("ext_panels", InspectionSection.EXTERIOR_BODY.key, "Body panels, gaps & paint consistency"),
        InspectionChecklistItem("ext_glass_lights", InspectionSection.EXTERIOR_BODY.key, "Windshield, glass & exterior lights"),
        InspectionChecklistItem("ext_underbody", InspectionSection.EXTERIOR_BODY.key, "Frame, rocker panels & underbody rust"),
        // Interior & Electronics (3)
        InspectionChecklistItem("int_warnings", InspectionSection.INTERIOR_ELECTRONICS.key, "Dashboard warning lights at startup"),
        InspectionChecklistItem("int_hvac_tech", InspectionSection.INTERIOR_ELECTRONICS.key, "Infotainment, gauges, A/C & heater"),
        InspectionChecklistItem("int_safety", InspectionSection.INTERIOR_ELECTRONICS.key, "Seats, seatbelts, windows & locks"),
        // Engine & Mechanical (4)
        InspectionChecklistItem("eng_cold_start", InspectionSection.ENGINE_MECHANICAL.key, "Cold start, idle stability & engine noise"),
        InspectionChecklistItem("eng_fluids", InspectionSection.ENGINE_MECHANICAL.key, "Oil, coolant, brake fluid & visible leaks"),
        InspectionChecklistItem("eng_belts_battery", InspectionSection.ENGINE_MECHANICAL.key, "Belts, hoses, wiring & battery terminals"),
        InspectionChecklistItem("eng_exhaust", InspectionSection.ENGINE_MECHANICAL.key, "Exhaust smoke, odors & catalytic area"),
        // Tires, Brakes & Suspension (3)
        InspectionChecklistItem("tbs_tires", InspectionSection.TIRES_BRAKES_SUSPENSION.key, "Tire tread depth, even wear & sidewalls"),
        InspectionChecklistItem("tbs_brakes", InspectionSection.TIRES_BRAKES_SUSPENSION.key, "Brake pad thickness, rotors & pedal feel"),
        InspectionChecklistItem("tbs_suspension", InspectionSection.TIRES_BRAKES_SUSPENSION.key, "Shocks, struts, bushings & steering play"),
        // Test Drive & VIN Check (3)
        InspectionChecklistItem("drv_accel_shift", InspectionSection.TEST_DRIVE_VIN.key, "Acceleration, transmission shifts & clutch"),
        InspectionChecklistItem("drv_brake_align", InspectionSection.TEST_DRIVE_VIN.key, "Straight braking, alignment & vibrations"),
        InspectionChecklistItem("drv_vin_odo", InspectionSection.TEST_DRIVE_VIN.key, "Dashboard/door VIN & odometer match")
    )

    fun normalizedChecklist(items: List<InspectionChecklistItem>): List<InspectionChecklistItem> {
        val byId = items.associateBy { it.itemId }
        return defaultChecklist().map { template ->
            val saved = byId[template.itemId]
            if (saved != null) {
                template.copy(
                    result = InspectionCheckResult.fromKey(saved.result).key,
                    notes = saved.notes.trim().take(300)
                )
            } else {
                template
            }
        }
    }

    fun summarizeChecklist(items: List<InspectionChecklistItem>): InspectionSummaryCounts {
        val normalized = normalizedChecklist(items)
        val pass = normalized.count { InspectionCheckResult.fromKey(it.result) == InspectionCheckResult.PASS }
        val attention = normalized.count { InspectionCheckResult.fromKey(it.result) == InspectionCheckResult.NEEDS_ATTENTION }
        val notInspected = normalized.count { InspectionCheckResult.fromKey(it.result) == InspectionCheckResult.NOT_INSPECTED }
        return InspectionSummaryCounts(
            totalCount = normalized.size,
            passCount = pass,
            needsAttentionCount = attention,
            notInspectedCount = notInspected
        )
    }

    fun nowLabel(nowMs: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.US).format(Date(nowMs))

    fun newInspectionId(): String =
        "insp_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    fun newPhotoId(): String =
        "ph_${UUID.randomUUID().toString().replace("-", "").take(10)}"

    fun appendActivity(
        existing: List<InspectionActivityEntry>,
        actorUid: String,
        actorName: String,
        actorRole: InspectionPartyRole,
        actionType: String,
        summary: String,
        timestampLabel: String = nowLabel()
    ): List<InspectionActivityEntry> {
        val entry = InspectionActivityEntry(
            actorUid = actorUid.take(128),
            actorName = actorName.ifBlank { actorRole.label }.take(50),
            actorRole = actorRole.key,
            actionType = actionType.take(40),
            summary = summary.trim().take(240),
            timestampLabel = timestampLabel.take(60)
        )
        return (existing + entry).takeLast(MAX_ACTIVITY_ENTRIES)
    }

    fun validateRequestInput(
        proposedDateTimeLabel: String,
        proposedLocation: String
    ): String? {
        if (proposedDateTimeLabel.trim().length < 3) {
            return "Enter a proposed inspection date and time."
        }
        if (proposedLocation.trim().length < 3) {
            return "Enter a proposed inspection location."
        }
        return null
    }

    fun canAcceptProposal(inspection: DriveSureInspection, actorUid: String): Boolean {
        val status = inspection.statusEnum()
        if (!status.isOpenRequest) return false
        return inspection.isParticipant(actorUid) && inspection.lastProposalByUid != actorUid
    }

    fun canCounterProposal(inspection: DriveSureInspection, actorUid: String): Boolean {
        val status = inspection.statusEnum()
        if (!status.isOpenRequest) return false
        return inspection.isParticipant(actorUid)
    }

    fun canDecline(inspection: DriveSureInspection, actorUid: String): Boolean {
        val status = inspection.statusEnum()
        if (!status.isOpenRequest) return false
        return actorUid == inspection.sellerId
    }

    fun canCancel(inspection: DriveSureInspection, actorUid: String): Boolean {
        val status = inspection.statusEnum()
        if (!status.isOpenRequest) return false
        return actorUid == inspection.buyerId
    }

    fun canEditReport(inspection: DriveSureInspection, actorUid: String): Boolean =
        inspection.isParticipant(actorUid) && inspection.statusEnum().canEditChecklist

    fun canFinalizeReport(inspection: DriveSureInspection, actorUid: String): Boolean =
        inspection.isParticipant(actorUid) && inspection.statusEnum().canEditChecklist

    fun canTransition(
        from: InspectionStatus,
        to: InspectionStatus,
        actorRole: InspectionPartyRole,
        lastProposalByRole: InspectionPartyRole
    ): Boolean = when {
        from == InspectionStatus.COMPLETED -> false
        from == InspectionStatus.DECLINED || from == InspectionStatus.CANCELLED -> false
        to == InspectionStatus.ACCEPTED ->
            from.isOpenRequest && actorRole != lastProposalByRole
        to == InspectionStatus.COUNTER_PROPOSED ->
            from.isOpenRequest
        to == InspectionStatus.DECLINED ->
            from.isOpenRequest && actorRole == InspectionPartyRole.SELLER
        to == InspectionStatus.CANCELLED ->
            from.isOpenRequest && actorRole == InspectionPartyRole.BUYER
        to == InspectionStatus.REPORT_IN_PROGRESS ->
            from == InspectionStatus.ACCEPTED || from == InspectionStatus.REPORT_IN_PROGRESS
        to == InspectionStatus.COMPLETED ->
            from == InspectionStatus.ACCEPTED || from == InspectionStatus.REPORT_IN_PROGRESS
        else -> false
    }

    fun buildNewRequest(
        listing: CarListing,
        buyerId: String,
        buyerName: String,
        proposedDateTimeLabel: String,
        proposedLocation: String,
        buyerMessage: String,
        closingRoomId: String? = null,
        inspectionId: String = newInspectionId(),
        timestampLabel: String = nowLabel()
    ): DriveSureInspection {
        val cleanBuyerName = buyerName.trim().ifBlank { "Buyer" }.take(50)
        val cleanSellerName = listing.sellerName.trim().ifBlank { "Seller" }.take(50)
        val cleanTime = proposedDateTimeLabel.trim().take(80)
        val cleanLocation = proposedLocation.trim().take(160)
        val cleanMessage = buyerMessage.trim().take(400)
        return DriveSureInspection(
            inspectionId = inspectionId,
            listingId = listing.id,
            vehicleTitle = listing.title.trim().take(120),
            closingRoomId = closingRoomId?.trim()?.takeIf { it.isNotEmpty() },
            buyerId = buyerId,
            buyerName = cleanBuyerName,
            sellerId = listing.sellerId,
            sellerName = cleanSellerName,
            participantIds = listOf(buyerId, listing.sellerId),
            status = InspectionStatus.REQUESTED.key,
            proposedDateTimeLabel = cleanTime,
            proposedLocation = cleanLocation,
            buyerMessage = cleanMessage,
            responseNote = "",
            lastProposalByUid = buyerId,
            lastProposalByRole = InspectionPartyRole.BUYER.key,
            activityLog = appendActivity(
                existing = emptyList(),
                actorUid = buyerId,
                actorName = cleanBuyerName,
                actorRole = InspectionPartyRole.BUYER,
                actionType = "REQUESTED",
                summary = "Requested inspection for $cleanTime at $cleanLocation",
                timestampLabel = timestampLabel
            ),
            inspectorName = "",
            inspectorCredentials = "",
            checklistItems = defaultChecklist(),
            photos = emptyList(),
            lastEditedByUid = buyerId,
            lastEditedByName = cleanBuyerName,
            lastEditedByRole = InspectionPartyRole.BUYER.key,
            finalizedByUid = null,
            finalizedByName = null,
            finalizedByRole = null,
            finalizedAt = null,
            disclaimerAcknowledged = false
        )
    }

    fun applyAccept(
        current: DriveSureInspection,
        actorUid: String,
        actorName: String,
        note: String = "",
        timestampLabel: String = nowLabel()
    ): Result<DriveSureInspection> {
        val role = current.roleFor(actorUid)
            ?: return Result.failure(IllegalStateException("Only the buyer or seller can accept."))
        if (!canAcceptProposal(current, actorUid)) {
            return Result.failure(IllegalStateException("Waiting for the other party to respond to this time."))
        }
        val cleanNote = note.trim().take(300)
        return Result.success(
            current.copy(
                status = InspectionStatus.ACCEPTED.key,
                responseNote = cleanNote,
                lastEditedByUid = actorUid,
                lastEditedByName = actorName.ifBlank { role.label }.take(50),
                lastEditedByRole = role.key,
                activityLog = appendActivity(
                    existing = current.activityLog,
                    actorUid = actorUid,
                    actorName = actorName,
                    actorRole = role,
                    actionType = "ACCEPTED",
                    summary = buildString {
                        append("Accepted inspection time: ${current.proposedDateTimeLabel}")
                        if (cleanNote.isNotEmpty()) append(" · $cleanNote")
                    },
                    timestampLabel = timestampLabel
                )
            )
        )
    }

    fun applyCounterProposal(
        current: DriveSureInspection,
        actorUid: String,
        actorName: String,
        proposedDateTimeLabel: String,
        proposedLocation: String,
        note: String,
        timestampLabel: String = nowLabel()
    ): Result<DriveSureInspection> {
        val role = current.roleFor(actorUid)
            ?: return Result.failure(IllegalStateException("Only the buyer or seller can propose a time."))
        if (!canCounterProposal(current, actorUid)) {
            return Result.failure(IllegalStateException("This inspection request can no longer be rescheduled."))
        }
        val validationError = validateRequestInput(proposedDateTimeLabel, proposedLocation)
        if (validationError != null) {
            return Result.failure(IllegalArgumentException(validationError))
        }
        val cleanTime = proposedDateTimeLabel.trim().take(80)
        val cleanLoc = proposedLocation.trim().take(160)
        val cleanNote = note.trim().take(300)
        return Result.success(
            current.copy(
                status = InspectionStatus.COUNTER_PROPOSED.key,
                proposedDateTimeLabel = cleanTime,
                proposedLocation = cleanLoc,
                responseNote = cleanNote,
                lastProposalByUid = actorUid,
                lastProposalByRole = role.key,
                lastEditedByUid = actorUid,
                lastEditedByName = actorName.ifBlank { role.label }.take(50),
                lastEditedByRole = role.key,
                activityLog = appendActivity(
                    existing = current.activityLog,
                    actorUid = actorUid,
                    actorName = actorName,
                    actorRole = role,
                    actionType = "COUNTER_PROPOSED",
                    summary = buildString {
                        append("Proposed $cleanTime at $cleanLoc")
                        if (cleanNote.isNotEmpty()) append(" · $cleanNote")
                    },
                    timestampLabel = timestampLabel
                )
            )
        )
    }

    fun applyDecline(
        current: DriveSureInspection,
        actorUid: String,
        actorName: String,
        reason: String,
        timestampLabel: String = nowLabel()
    ): Result<DriveSureInspection> {
        val role = current.roleFor(actorUid)
            ?: return Result.failure(IllegalStateException("Only the seller can decline this request."))
        if (!canDecline(current, actorUid)) {
            return Result.failure(IllegalStateException("Only the seller can decline an open request."))
        }
        val cleanReason = reason.trim().take(300)
        return Result.success(
            current.copy(
                status = InspectionStatus.DECLINED.key,
                responseNote = cleanReason,
                lastEditedByUid = actorUid,
                lastEditedByName = actorName.ifBlank { role.label }.take(50),
                lastEditedByRole = role.key,
                activityLog = appendActivity(
                    existing = current.activityLog,
                    actorUid = actorUid,
                    actorName = actorName,
                    actorRole = role,
                    actionType = "DECLINED",
                    summary = if (cleanReason.isNotEmpty()) "Declined: $cleanReason" else "Declined inspection request",
                    timestampLabel = timestampLabel
                )
            )
        )
    }

    fun applyCancel(
        current: DriveSureInspection,
        actorUid: String,
        actorName: String,
        reason: String = "",
        timestampLabel: String = nowLabel()
    ): Result<DriveSureInspection> {
        val role = current.roleFor(actorUid)
            ?: return Result.failure(IllegalStateException("Only the buyer can cancel this request."))
        if (!canCancel(current, actorUid)) {
            return Result.failure(IllegalStateException("Only the buyer can cancel an open request."))
        }
        val cleanReason = reason.trim().take(300)
        return Result.success(
            current.copy(
                status = InspectionStatus.CANCELLED.key,
                responseNote = cleanReason,
                lastEditedByUid = actorUid,
                lastEditedByName = actorName.ifBlank { role.label }.take(50),
                lastEditedByRole = role.key,
                activityLog = appendActivity(
                    existing = current.activityLog,
                    actorUid = actorUid,
                    actorName = actorName,
                    actorRole = role,
                    actionType = "CANCELLED",
                    summary = if (cleanReason.isNotEmpty()) "Cancelled: $cleanReason" else "Buyer cancelled request",
                    timestampLabel = timestampLabel
                )
            )
        )
    }

    fun applyChecklistDraft(
        current: DriveSureInspection,
        actorUid: String,
        actorName: String,
        inspectorName: String,
        inspectorCredentials: String,
        checklistItems: List<InspectionChecklistItem>,
        photos: List<InspectionPhoto>,
        timestampLabel: String = nowLabel()
    ): Result<DriveSureInspection> {
        val role = current.roleFor(actorUid)
            ?: return Result.failure(IllegalStateException("Only the buyer or seller can edit this checklist."))
        if (!canEditReport(current, actorUid)) {
            return Result.failure(IllegalStateException("Checklist can only be edited after the request is accepted and before finalizing."))
        }
        if (photos.size > MAX_PHOTOS) {
            return Result.failure(IllegalArgumentException("You can attach up to $MAX_PHOTOS photos."))
        }
        val cleanPhotos = photos.take(MAX_PHOTOS).map { p ->
            p.copy(
                photoId = p.photoId.ifBlank { newPhotoId() }.take(64),
                caption = p.caption.trim().take(120),
                imageBase64 = p.imageBase64.take(MAX_PHOTO_BASE64_CHARS),
                addedByUid = p.addedByUid.ifBlank { actorUid }.take(128),
                addedByName = p.addedByName.ifBlank { actorName.ifBlank { role.label } }.take(50)
            )
        }
        val normalized = normalizedChecklist(checklistItems)
        val counts = summarizeChecklist(normalized)
        return Result.success(
            current.copy(
                status = InspectionStatus.REPORT_IN_PROGRESS.key,
                inspectorName = inspectorName.trim().take(80),
                inspectorCredentials = inspectorCredentials.trim().take(120),
                checklistItems = normalized,
                photos = cleanPhotos,
                lastEditedByUid = actorUid,
                lastEditedByName = actorName.ifBlank { role.label }.take(50),
                lastEditedByRole = role.key,
                activityLog = appendActivity(
                    existing = current.activityLog,
                    actorUid = actorUid,
                    actorName = actorName,
                    actorRole = role,
                    actionType = "DRAFT_SAVED",
                    summary = "Saved draft (${counts.passCount} Pass · ${counts.needsAttentionCount} Attention · ${counts.notInspectedCount} Not inspected)",
                    timestampLabel = timestampLabel
                )
            )
        )
    }

    fun applyFinalize(
        current: DriveSureInspection,
        actorUid: String,
        actorName: String,
        inspectorName: String,
        inspectorCredentials: String,
        checklistItems: List<InspectionChecklistItem>,
        photos: List<InspectionPhoto>,
        disclaimerAcknowledged: Boolean,
        timestampLabel: String = nowLabel()
    ): Result<DriveSureInspection> {
        if (!disclaimerAcknowledged) {
            return Result.failure(IllegalArgumentException("Please acknowledge the inspection disclaimer before finalizing."))
        }
        val role = current.roleFor(actorUid)
            ?: return Result.failure(IllegalStateException("Only the buyer or seller can finalize this report."))
        if (!canFinalizeReport(current, actorUid)) {
            return Result.failure(IllegalStateException("Only an accepted or in-progress inspection can be finalized."))
        }
        if (photos.size > MAX_PHOTOS) {
            return Result.failure(IllegalArgumentException("You can attach up to $MAX_PHOTOS photos."))
        }
        val cleanName = actorName.ifBlank { role.label }.take(50)
        val normalized = normalizedChecklist(checklistItems)
        val counts = summarizeChecklist(normalized)
        val cleanPhotos = photos.take(MAX_PHOTOS).map { p ->
            p.copy(
                photoId = p.photoId.ifBlank { newPhotoId() }.take(64),
                caption = p.caption.trim().take(120),
                imageBase64 = p.imageBase64.take(MAX_PHOTO_BASE64_CHARS),
                addedByUid = p.addedByUid.ifBlank { actorUid }.take(128),
                addedByName = p.addedByName.ifBlank { cleanName }.take(50)
            )
        }
        return Result.success(
            current.copy(
                status = InspectionStatus.COMPLETED.key,
                inspectorName = inspectorName.trim().take(80),
                inspectorCredentials = inspectorCredentials.trim().take(120),
                checklistItems = normalized,
                photos = cleanPhotos,
                lastEditedByUid = actorUid,
                lastEditedByName = cleanName,
                lastEditedByRole = role.key,
                finalizedByUid = actorUid,
                finalizedByName = cleanName,
                finalizedByRole = role.key,
                disclaimerAcknowledged = true,
                activityLog = appendActivity(
                    existing = current.activityLog,
                    actorUid = actorUid,
                    actorName = cleanName,
                    actorRole = role,
                    actionType = "COMPLETED",
                    summary = "Finalized report (${counts.passCount} Pass · ${counts.needsAttentionCount} Attention · ${counts.notInspectedCount} Not inspected)",
                    timestampLabel = timestampLabel
                )
            )
        )
    }

    /**
     * Reuses the app's existing thumbnail compressor so inspection photos stay under
     * the 160 KB Firestore rule cap with zero broad storage permissions required.
     */
    fun compressInspectionPhoto(
        context: Context,
        uri: Uri
    ): Result<String> = GigLeaseEngine.compressUriToBase64Thumbnail(
        context = context,
        uri = uri,
        maxDimensionPx = 520,
        jpegQuality = 55
    ).mapCatching { encoded ->
        if (encoded.length > MAX_PHOTO_BASE64_CHARS) {
            error("Compressed photo exceeds the inline limit. Please select a simpler image.")
        }
        encoded
    }
}
