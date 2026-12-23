package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class DealDeskStatus(
    val key: String,
    val label: String,
    val shortLabel: String
) {
    PROPOSED("PROPOSED", "Offer Submitted", "Offer Sent"),
    COUNTERED("COUNTERED", "Counter Offer", "Countered"),
    ACCEPTED("ACCEPTED", "Terms Accepted", "Accepted"),
    DECLINED("DECLINED", "Offer Declined", "Declined"),
    WITHDRAWN("WITHDRAWN", "Offer Withdrawn", "Withdrawn"),
    CANCELLED_TITLE_CONTINGENCY(
        "CANCELLED_TITLE_CONTINGENCY",
        "Cancelled (Clean-Title Contingency)",
        "Title Cancelled"
    );

    val openForResponse: Boolean
        get() = this == PROPOSED || this == COUNTERED

    val closed: Boolean
        get() = this == DECLINED || this == WITHDRAWN || this == CANCELLED_TITLE_CONTINGENCY

    companion object {
        fun fromKey(raw: String?): DealDeskStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: PROPOSED
    }
}

enum class DealPartyRole(
    val key: String,
    val label: String
) {
    BUYER("BUYER", "Buyer"),
    SELLER("SELLER", "Seller");

    companion object {
        fun fromKey(raw: String?): DealPartyRole =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: BUYER
    }
}

@Keep
@IgnoreExtraProperties
data class DealOfferVersion(
    val versionNumber: Int = 1,
    val submittedByUid: String = "",
    val submittedByName: String = "",
    val submittedByRole: String = DealPartyRole.BUYER.key,
    val proposedPriceUsd: Long = 0L,
    val depositAmountUsd: Long = 0L,
    val remainingBalanceUsd: Long = 0L,
    val pickupDateEpochMs: Long = 0L,
    val pickupDateLabel: String = "",
    val cleanTitleContingency: Boolean = true,
    val titleContingencyNote: String = "",
    val paymentPlanRolloverEnabled: Boolean = false,
    val cadence: String = InstallmentPromissoryNoteEngine.CADENCE_MONTHLY,
    val termMonths: Int = 12,
    val installmentCount: Int = 0,
    val periodicInstallmentUsd: Long = 0L,
    val expiresAtEpochMs: Long = 0L,
    val expiresAtLabel: String = "",
    val submittedAtEpochMs: Long = 0L,
    val submittedAtLabel: String = "",
    val notes: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "versionNumber" to versionNumber,
        "submittedByUid" to submittedByUid.take(128),
        "submittedByName" to submittedByName.take(50),
        "submittedByRole" to DealPartyRole.fromKey(submittedByRole).key,
        "proposedPriceUsd" to proposedPriceUsd,
        "depositAmountUsd" to depositAmountUsd,
        "remainingBalanceUsd" to remainingBalanceUsd,
        "pickupDateEpochMs" to pickupDateEpochMs,
        "pickupDateLabel" to pickupDateLabel.take(60),
        "cleanTitleContingency" to cleanTitleContingency,
        "titleContingencyNote" to titleContingencyNote.take(240),
        "paymentPlanRolloverEnabled" to paymentPlanRolloverEnabled,
        "cadence" to cadence.take(24),
        "termMonths" to termMonths,
        "installmentCount" to installmentCount,
        "periodicInstallmentUsd" to periodicInstallmentUsd,
        "expiresAtEpochMs" to expiresAtEpochMs,
        "expiresAtLabel" to expiresAtLabel.take(60),
        "submittedAtEpochMs" to submittedAtEpochMs,
        "submittedAtLabel" to submittedAtLabel.take(60),
        "notes" to notes.take(300)
    )
}

@Keep
@IgnoreExtraProperties
data class DealAuditEntry(
    val entryId: String = "",
    val versionNumber: Int = 1,
    val actionType: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val actorRole: String = DealPartyRole.BUYER.key,
    val summary: String = "",
    val timestampEpochMs: Long = 0L,
    val timestampLabel: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "entryId" to entryId.take(64),
        "versionNumber" to versionNumber,
        "actionType" to actionType.take(40),
        "actorUid" to actorUid.take(128),
        "actorName" to actorName.take(50),
        "actorRole" to DealPartyRole.fromKey(actorRole).key,
        "summary" to summary.take(280),
        "timestampEpochMs" to timestampEpochMs,
        "timestampLabel" to timestampLabel.take(60)
    )
}

/**
 * Participant-scoped negotiated vehicle offer & Deal Desk record stored in Firestore
 * (`/dealDesks/{dealId}`) where `dealId = "${listingId}_${buyerId}"`.
 * Boolean properties intentionally avoid the `is` prefix for exact Firestore CustomClassMapper parity.
 */
@Keep
@IgnoreExtraProperties
data class DealDeskNegotiation(
    @DocumentId val id: String = "",
    val dealId: String = "",
    val listingId: String = "",
    val conversationId: String = "",
    val vehicleTitle: String = "",
    val vehicleVin: String? = null,
    val askingPriceUsd: Long = 0L,
    val buyerId: String = "",
    val buyerName: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val participantIds: List<String> = emptyList(),
    val status: String = DealDeskStatus.PROPOSED.key,
    val currentVersionNumber: Int = 1,
    val proposedPriceUsd: Long = 0L,
    val depositAmountUsd: Long = 0L,
    val remainingBalanceUsd: Long = 0L,
    val pickupDateEpochMs: Long = 0L,
    val pickupDateLabel: String = "",
    val cleanTitleContingency: Boolean = true,
    val titleContingencyNote: String = "",
    val paymentPlanRolloverEnabled: Boolean = false,
    val cadence: String = InstallmentPromissoryNoteEngine.CADENCE_MONTHLY,
    val termMonths: Int = 12,
    val installmentCount: Int = 0,
    val periodicInstallmentUsd: Long = 0L,
    val expiresAtEpochMs: Long = 0L,
    val expiresAtLabel: String = "",
    val lastActorUid: String = "",
    val lastActorName: String = "",
    val lastActorRole: String = DealPartyRole.BUYER.key,
    val responseNote: String = "",
    val cancellationReason: String? = null,
    val acceptedByUid: String? = null,
    val acceptedByName: String? = null,
    val acceptedByRole: String? = null,
    val acceptedAt: Timestamp? = null,
    val acceptedAtEpochMs: Long? = null,
    val closingRoomId: String? = null,
    val versions: List<DealOfferVersion> = emptyList(),
    val auditTrail: List<DealAuditEntry> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectiveId(): String = dealId.ifBlank { id }

    fun statusEnum(): DealDeskStatus = DealDeskStatus.fromKey(status)

    fun roleFor(userId: String): DealPartyRole? = when (userId) {
        buyerId -> DealPartyRole.BUYER
        sellerId -> DealPartyRole.SELLER
        else -> null
    }

    fun participates(userId: String): Boolean =
        userId.isNotBlank() && (userId == buyerId || userId == sellerId || participantIds.contains(userId))

    fun expiredAt(nowMillis: Long = System.currentTimeMillis()): Boolean =
        statusEnum().openForResponse && expiresAtEpochMs <= nowMillis

    fun hasClosingHandoff(): Boolean = !closingRoomId.isNullOrBlank()

    fun canUserOpenClosingRoom(userId: String): Boolean =
        statusEnum() == DealDeskStatus.ACCEPTED && participates(userId)

    fun deterministicClosingRoomId(): String {
        val clean = effectiveId().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(56)
        return "room_dd_$clean"
    }
}

data class DealOfferDraftInput(
    val proposedPriceUsd: Long,
    val depositAmountUsd: Long,
    val pickupDateEpochMs: Long,
    val pickupDateLabel: String,
    val cleanTitleContingency: Boolean,
    val titleContingencyNote: String = "",
    val paymentPlanRolloverEnabled: Boolean,
    val cadence: String = InstallmentPromissoryNoteEngine.CADENCE_MONTHLY,
    val termMonths: Int = 12,
    val expiresAtEpochMs: Long,
    val notes: String = ""
)

data class DealPaymentScheduleSummary(
    val agreedPriceUsd: Long,
    val creditedDepositUsd: Long,
    val remainingBalanceUsd: Long,
    val rolloverEnabled: Boolean,
    val cadence: String,
    val termMonths: Int,
    val installmentCount: Int,
    val periodicInstallmentUsd: Long,
    val illustrativeSchedule: PromissorySchedule?,
    val depositCreditedTowardPrice: Boolean = true
)

data class DealAcceptedTermsSummary(
    val dealCode: String,
    val status: DealDeskStatus,
    val vehicleTitle: String,
    val vin: String?,
    val buyerName: String,
    val sellerName: String,
    val versionNumber: Int,
    val acceptedByLabel: String,
    val acceptedAtLabel: String,
    val agreedPriceUsd: Long,
    val creditedDepositUsd: Long,
    val remainingBalanceUsd: Long,
    val pickupDateLabel: String,
    val cleanTitleContingency: Boolean,
    val titleContingencyNote: String,
    val titleContingencyStatement: String,
    val scheduleSummary: DealPaymentScheduleSummary,
    val cancellationReason: String?,
    val informationalContractDisclaimer: String,
    val titleContingencyDisclosure: String,
    val paymentHandlingDisclosure: String
)

object DealDeskEngine {
    const val MIN_PRICE_USD = 100L
    const val MAX_PRICE_USD = 10_000_000L
    const val MAX_VERSIONS = 40
    const val MAX_AUDIT_ENTRIES = 60

    val EXPIRY_PRESET_HOURS = listOf(12, 24, 48, 72)
    val PICKUP_OFFSET_DAYS = listOf(2, 3, 5, 7, 14)

    const val INFORMATIONAL_SUMMARY_DISCLAIMER =
        "Informational summary only — not a legally binding contract until state-specific legal review."
    const val TITLE_CONTINGENCY_DISCLOSURE =
        "Title verification is a stated contingency: closing and transfer remain contingent on verified clean-title status."
    const val PAYMENT_HANDLING_DISCLOSURE =
        "Payment and refund handling is not yet enabled. This app does not collect deposits, process payments, mark payouts complete, or guarantee refunds."

    fun resolveDealId(listingId: String, buyerId: String): String =
        "${listingId.trim()}_${buyerId.trim()}".take(128)

    fun formatTimestamp(epochMs: Long): String =
        SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.US).format(Date(epochMs))

    fun formatDateLabel(epochMs: Long): String =
        SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(epochMs))

    fun formatUsd(amountUsd: Long): String =
        NumberFormat.getCurrencyInstance(Locale.US).apply {
            maximumFractionDigits = 0
        }.format(amountUsd)

    fun newAuditEntryId(): String =
        "aud_${UUID.randomUUID().toString().replace("-", "").take(12)}"

    fun calculatePaymentScheduleSummary(
        proposedPriceUsd: Long,
        depositAmountUsd: Long,
        rolloverEnabled: Boolean,
        cadence: String,
        termMonths: Int,
        startEpochMs: Long = System.currentTimeMillis()
    ): DealPaymentScheduleSummary {
        val safePrice = proposedPriceUsd.coerceAtLeast(0L)
        val safeDeposit = depositAmountUsd.coerceIn(0L, safePrice)
        val remainingBalance = (safePrice - safeDeposit).coerceAtLeast(0L)
        val cleanCadence = cadence.takeIf { it in MarketplaceConstants.INSTALLMENT_CADENCES }
            ?: InstallmentPromissoryNoteEngine.CADENCE_MONTHLY
        val cleanTerm = termMonths.coerceIn(1, 84)

        if (!rolloverEnabled || remainingBalance == 0L || safePrice < MIN_PRICE_USD) {
            return DealPaymentScheduleSummary(
                agreedPriceUsd = safePrice,
                creditedDepositUsd = safeDeposit,
                remainingBalanceUsd = remainingBalance,
                rolloverEnabled = rolloverEnabled,
                cadence = cleanCadence,
                termMonths = cleanTerm,
                installmentCount = 0,
                periodicInstallmentUsd = 0L,
                illustrativeSchedule = null,
                depositCreditedTowardPrice = true
            )
        }

        val schedule = InstallmentPromissoryNoteEngine.calculateSchedule(
            vehiclePriceUsd = safePrice,
            downPaymentUsd = safeDeposit,
            termMonths = cleanTerm,
            cadence = cleanCadence,
            startEpochMillis = startEpochMs
        )
        return DealPaymentScheduleSummary(
            agreedPriceUsd = safePrice,
            creditedDepositUsd = safeDeposit,
            remainingBalanceUsd = schedule.principalFinancedUsd,
            rolloverEnabled = true,
            cadence = schedule.cadence,
            termMonths = schedule.termMonths,
            installmentCount = schedule.totalInstallments,
            periodicInstallmentUsd = schedule.periodicInstallmentAmountUsd,
            illustrativeSchedule = schedule,
            depositCreditedTowardPrice = true
        )
    }

    fun validateOfferInput(
        input: DealOfferDraftInput,
        nowMillis: Long = System.currentTimeMillis()
    ): String? {
        if (input.proposedPriceUsd !in MIN_PRICE_USD..MAX_PRICE_USD) {
            return "Enter a proposed purchase price between ${formatUsd(MIN_PRICE_USD)} and ${formatUsd(MAX_PRICE_USD)}."
        }
        if (input.depositAmountUsd < 0L || input.depositAmountUsd > input.proposedPriceUsd) {
            return "Deposit amount must be between $0 and the proposed purchase price."
        }
        if (input.pickupDateEpochMs <= 0L || input.pickupDateLabel.trim().length < 3) {
            return "Choose a proposed pickup date."
        }
        if (input.expiresAtEpochMs <= nowMillis) {
            return "Offer expiration time must be in the future."
        }
        if (input.paymentPlanRolloverEnabled) {
            if (input.cadence !in MarketplaceConstants.INSTALLMENT_CADENCES) {
                return "Choose a supported payment cadence."
            }
            if (input.termMonths !in 1..84) {
                return "Choose a payment-plan term between 1 and 84 months."
            }
        }
        return null
    }

    fun canAccept(
        deal: DealDeskNegotiation,
        actorUid: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (!deal.participates(actorUid)) return false
        val status = deal.statusEnum()
        if (!status.openForResponse) return false
        if (actorUid == deal.lastActorUid) return false
        if (deal.expiredAt(nowMillis)) return false
        return true
    }

    fun canCounter(
        deal: DealDeskNegotiation,
        actorUid: String
    ): Boolean {
        if (!deal.participates(actorUid)) return false
        val status = deal.statusEnum()
        if (!status.openForResponse) return false
        return actorUid != deal.lastActorUid
    }

    fun canDecline(
        deal: DealDeskNegotiation,
        actorUid: String
    ): Boolean {
        if (!deal.participates(actorUid)) return false
        val status = deal.statusEnum()
        if (!status.openForResponse) return false
        return actorUid != deal.lastActorUid
    }

    fun canWithdraw(
        deal: DealDeskNegotiation,
        actorUid: String
    ): Boolean {
        if (!deal.participates(actorUid)) return false
        val status = deal.statusEnum()
        if (!status.openForResponse) return false
        return actorUid == deal.lastActorUid
    }

    fun canCancelUnderTitleContingency(
        deal: DealDeskNegotiation,
        actorUid: String
    ): Boolean {
        if (!deal.participates(actorUid)) return false
        return deal.statusEnum() == DealDeskStatus.ACCEPTED && deal.cleanTitleContingency
    }

    fun canSubmitRevisedOffer(
        deal: DealDeskNegotiation,
        actorUid: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (actorUid != deal.buyerId || !deal.participates(actorUid)) return false
        val status = deal.statusEnum()
        return status == DealDeskStatus.DECLINED ||
            status == DealDeskStatus.WITHDRAWN ||
            deal.expiredAt(nowMillis)
    }

    fun canTransition(
        from: DealDeskStatus,
        to: DealDeskStatus,
        actorRole: DealPartyRole,
        lastActorRole: DealPartyRole,
        isExpired: Boolean,
        cleanTitleContingency: Boolean
    ): Boolean = when {
        from == DealDeskStatus.ACCEPTED ->
            to == DealDeskStatus.CANCELLED_TITLE_CONTINGENCY && cleanTitleContingency
        from.closed -> false
        to == DealDeskStatus.ACCEPTED ->
            from.openForResponse && actorRole != lastActorRole && !isExpired
        to == DealDeskStatus.COUNTERED ->
            from.openForResponse && actorRole != lastActorRole
        to == DealDeskStatus.DECLINED ->
            from.openForResponse && actorRole != lastActorRole
        to == DealDeskStatus.WITHDRAWN ->
            from.openForResponse && actorRole == lastActorRole
        else -> false
    }

    fun createInitialOffer(
        listing: CarListing,
        buyerId: String,
        buyerName: String,
        conversationId: String,
        input: DealOfferDraftInput,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<DealDeskNegotiation> {
        if (listing.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Listing details are required to submit an offer."))
        }
        if (listing.status != "active") {
            return Result.failure(IllegalStateException("Offers can only be submitted on active listings."))
        }
        if (buyerId.isBlank() || buyerId == listing.sellerId) {
            return Result.failure(IllegalStateException("Buyers cannot submit Deal Desk offers on their own listings."))
        }
        val validationError = validateOfferInput(input, nowMillis)
        if (validationError != null) {
            return Result.failure(IllegalArgumentException(validationError))
        }

        val dealId = resolveDealId(listing.id, buyerId)
        val cleanBuyer = buyerName.trim().ifBlank { "Buyer" }.take(50)
        val cleanSeller = listing.sellerName.trim().ifBlank { "Seller" }.take(50)
        val schedule = calculatePaymentScheduleSummary(
            proposedPriceUsd = input.proposedPriceUsd,
            depositAmountUsd = input.depositAmountUsd,
            rolloverEnabled = input.paymentPlanRolloverEnabled,
            cadence = input.cadence,
            termMonths = input.termMonths,
            startEpochMs = input.pickupDateEpochMs.coerceAtLeast(nowMillis)
        )
        val expiresLabel = formatTimestamp(input.expiresAtEpochMs)
        val submittedLabel = formatTimestamp(nowMillis)
        val cleanNotes = input.notes.trim().take(300)
        val cleanContingencyNote = input.titleContingencyNote.trim().take(240)
        val cleanPickupLabel = input.pickupDateLabel.trim().take(60)

        val version = DealOfferVersion(
            versionNumber = 1,
            submittedByUid = buyerId,
            submittedByName = cleanBuyer,
            submittedByRole = DealPartyRole.BUYER.key,
            proposedPriceUsd = input.proposedPriceUsd,
            depositAmountUsd = input.depositAmountUsd,
            remainingBalanceUsd = schedule.remainingBalanceUsd,
            pickupDateEpochMs = input.pickupDateEpochMs,
            pickupDateLabel = cleanPickupLabel,
            cleanTitleContingency = input.cleanTitleContingency,
            titleContingencyNote = cleanContingencyNote,
            paymentPlanRolloverEnabled = schedule.rolloverEnabled,
            cadence = schedule.cadence,
            termMonths = schedule.termMonths,
            installmentCount = schedule.installmentCount,
            periodicInstallmentUsd = schedule.periodicInstallmentUsd,
            expiresAtEpochMs = input.expiresAtEpochMs,
            expiresAtLabel = expiresLabel,
            submittedAtEpochMs = nowMillis,
            submittedAtLabel = submittedLabel,
            notes = cleanNotes
        )

        val audit = DealAuditEntry(
            entryId = newAuditEntryId(),
            versionNumber = 1,
            actionType = "SUBMITTED",
            actorUid = buyerId,
            actorName = cleanBuyer,
            actorRole = DealPartyRole.BUYER.key,
            summary = buildVersionSummary("Submitted offer v1", version),
            timestampEpochMs = nowMillis,
            timestampLabel = submittedLabel
        )

        return Result.success(
            DealDeskNegotiation(
                id = dealId,
                dealId = dealId,
                listingId = listing.id,
                conversationId = conversationId.ifBlank { dealId }.take(128),
                vehicleTitle = listing.title.trim().take(120),
                vehicleVin = listing.vin?.trim()?.takeIf { it.isNotEmpty() }?.take(32),
                askingPriceUsd = listing.price,
                buyerId = buyerId,
                buyerName = cleanBuyer,
                sellerId = listing.sellerId,
                sellerName = cleanSeller,
                participantIds = listOf(buyerId, listing.sellerId),
                status = DealDeskStatus.PROPOSED.key,
                currentVersionNumber = 1,
                proposedPriceUsd = input.proposedPriceUsd,
                depositAmountUsd = input.depositAmountUsd,
                remainingBalanceUsd = schedule.remainingBalanceUsd,
                pickupDateEpochMs = input.pickupDateEpochMs,
                pickupDateLabel = cleanPickupLabel,
                cleanTitleContingency = input.cleanTitleContingency,
                titleContingencyNote = cleanContingencyNote,
                paymentPlanRolloverEnabled = schedule.rolloverEnabled,
                cadence = schedule.cadence,
                termMonths = schedule.termMonths,
                installmentCount = schedule.installmentCount,
                periodicInstallmentUsd = schedule.periodicInstallmentUsd,
                expiresAtEpochMs = input.expiresAtEpochMs,
                expiresAtLabel = expiresLabel,
                lastActorUid = buyerId,
                lastActorName = cleanBuyer,
                lastActorRole = DealPartyRole.BUYER.key,
                responseNote = cleanNotes,
                versions = listOf(version),
                auditTrail = listOf(audit)
            )
        )
    }

    fun applyRevisedOffer(
        current: DealDeskNegotiation,
        actorUid: String,
        actorName: String,
        input: DealOfferDraftInput,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<DealDeskNegotiation> {
        if (!canSubmitRevisedOffer(current, actorUid, nowMillis)) {
            return Result.failure(IllegalStateException("A revised offer can only be submitted by the buyer after decline, withdrawal, or expiration."))
        }
        val validationError = validateOfferInput(input, nowMillis)
        if (validationError != null) {
            return Result.failure(IllegalArgumentException(validationError))
        }
        val nextVersion = current.currentVersionNumber + 1
        val cleanName = actorName.trim().ifBlank { current.buyerName.ifBlank { "Buyer" } }.take(50)
        val schedule = calculatePaymentScheduleSummary(
            proposedPriceUsd = input.proposedPriceUsd,
            depositAmountUsd = input.depositAmountUsd,
            rolloverEnabled = input.paymentPlanRolloverEnabled,
            cadence = input.cadence,
            termMonths = input.termMonths,
            startEpochMs = input.pickupDateEpochMs.coerceAtLeast(nowMillis)
        )
        val expiresLabel = formatTimestamp(input.expiresAtEpochMs)
        val submittedLabel = formatTimestamp(nowMillis)
        val cleanNotes = input.notes.trim().take(300)
        val cleanContingencyNote = input.titleContingencyNote.trim().take(240)
        val cleanPickupLabel = input.pickupDateLabel.trim().take(60)

        val version = DealOfferVersion(
            versionNumber = nextVersion,
            submittedByUid = actorUid,
            submittedByName = cleanName,
            submittedByRole = DealPartyRole.BUYER.key,
            proposedPriceUsd = input.proposedPriceUsd,
            depositAmountUsd = input.depositAmountUsd,
            remainingBalanceUsd = schedule.remainingBalanceUsd,
            pickupDateEpochMs = input.pickupDateEpochMs,
            pickupDateLabel = cleanPickupLabel,
            cleanTitleContingency = input.cleanTitleContingency,
            titleContingencyNote = cleanContingencyNote,
            paymentPlanRolloverEnabled = schedule.rolloverEnabled,
            cadence = schedule.cadence,
            termMonths = schedule.termMonths,
            installmentCount = schedule.installmentCount,
            periodicInstallmentUsd = schedule.periodicInstallmentUsd,
            expiresAtEpochMs = input.expiresAtEpochMs,
            expiresAtLabel = expiresLabel,
            submittedAtEpochMs = nowMillis,
            submittedAtLabel = submittedLabel,
            notes = cleanNotes
        )

        val audit = DealAuditEntry(
            entryId = newAuditEntryId(),
            versionNumber = nextVersion,
            actionType = "REVISED_SUBMITTED",
            actorUid = actorUid,
            actorName = cleanName,
            actorRole = DealPartyRole.BUYER.key,
            summary = buildVersionSummary("Submitted revised offer v$nextVersion", version),
            timestampEpochMs = nowMillis,
            timestampLabel = submittedLabel
        )

        return Result.success(
            current.copy(
                status = DealDeskStatus.PROPOSED.key,
                currentVersionNumber = nextVersion,
                proposedPriceUsd = input.proposedPriceUsd,
                depositAmountUsd = input.depositAmountUsd,
                remainingBalanceUsd = schedule.remainingBalanceUsd,
                pickupDateEpochMs = input.pickupDateEpochMs,
                pickupDateLabel = cleanPickupLabel,
                cleanTitleContingency = input.cleanTitleContingency,
                titleContingencyNote = cleanContingencyNote,
                paymentPlanRolloverEnabled = schedule.rolloverEnabled,
                cadence = schedule.cadence,
                termMonths = schedule.termMonths,
                installmentCount = schedule.installmentCount,
                periodicInstallmentUsd = schedule.periodicInstallmentUsd,
                expiresAtEpochMs = input.expiresAtEpochMs,
                expiresAtLabel = expiresLabel,
                lastActorUid = actorUid,
                lastActorName = cleanName,
                lastActorRole = DealPartyRole.BUYER.key,
                responseNote = cleanNotes,
                cancellationReason = null,
                versions = (current.versions + version).takeLast(MAX_VERSIONS),
                auditTrail = (current.auditTrail + audit).takeLast(MAX_AUDIT_ENTRIES)
            )
        )
    }

    fun applyCounter(
        current: DealDeskNegotiation,
        actorUid: String,
        actorName: String,
        input: DealOfferDraftInput,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<DealDeskNegotiation> {
        val role = current.roleFor(actorUid)
            ?: return Result.failure(IllegalStateException("Only the buyer or seller can counter this offer."))
        if (!canCounter(current, actorUid)) {
            return Result.failure(
                IllegalStateException(
                    if (current.statusEnum() == DealDeskStatus.ACCEPTED) {
                        "Accepted terms cannot be countered."
                    } else if (actorUid == current.lastActorUid) {
                        "Wait for the other party to respond before countering again."
                    } else {
                        "This negotiation is closed and cannot be countered."
                    }
                )
            )
        }
        val validationError = validateOfferInput(input, nowMillis)
        if (validationError != null) {
            return Result.failure(IllegalArgumentException(validationError))
        }

        val nextVersion = current.currentVersionNumber + 1
        val cleanName = actorName.trim().ifBlank { role.label }.take(50)
        val schedule = calculatePaymentScheduleSummary(
            proposedPriceUsd = input.proposedPriceUsd,
            depositAmountUsd = input.depositAmountUsd,
            rolloverEnabled = input.paymentPlanRolloverEnabled,
            cadence = input.cadence,
            termMonths = input.termMonths,
            startEpochMs = input.pickupDateEpochMs.coerceAtLeast(nowMillis)
        )
        val expiresLabel = formatTimestamp(input.expiresAtEpochMs)
        val submittedLabel = formatTimestamp(nowMillis)
        val cleanNotes = input.notes.trim().take(300)
        val cleanContingencyNote = input.titleContingencyNote.trim().take(240)
        val cleanPickupLabel = input.pickupDateLabel.trim().take(60)

        val version = DealOfferVersion(
            versionNumber = nextVersion,
            submittedByUid = actorUid,
            submittedByName = cleanName,
            submittedByRole = role.key,
            proposedPriceUsd = input.proposedPriceUsd,
            depositAmountUsd = input.depositAmountUsd,
            remainingBalanceUsd = schedule.remainingBalanceUsd,
            pickupDateEpochMs = input.pickupDateEpochMs,
            pickupDateLabel = cleanPickupLabel,
            cleanTitleContingency = input.cleanTitleContingency,
            titleContingencyNote = cleanContingencyNote,
            paymentPlanRolloverEnabled = schedule.rolloverEnabled,
            cadence = schedule.cadence,
            termMonths = schedule.termMonths,
            installmentCount = schedule.installmentCount,
            periodicInstallmentUsd = schedule.periodicInstallmentUsd,
            expiresAtEpochMs = input.expiresAtEpochMs,
            expiresAtLabel = expiresLabel,
            submittedAtEpochMs = nowMillis,
            submittedAtLabel = submittedLabel,
            notes = cleanNotes
        )

        val audit = DealAuditEntry(
            entryId = newAuditEntryId(),
            versionNumber = nextVersion,
            actionType = "COUNTERED",
            actorUid = actorUid,
            actorName = cleanName,
            actorRole = role.key,
            summary = buildVersionSummary("Countered with v$nextVersion", version),
            timestampEpochMs = nowMillis,
            timestampLabel = submittedLabel
        )

        return Result.success(
            current.copy(
                status = DealDeskStatus.COUNTERED.key,
                currentVersionNumber = nextVersion,
                proposedPriceUsd = input.proposedPriceUsd,
                depositAmountUsd = input.depositAmountUsd,
                remainingBalanceUsd = schedule.remainingBalanceUsd,
                pickupDateEpochMs = input.pickupDateEpochMs,
                pickupDateLabel = cleanPickupLabel,
                cleanTitleContingency = input.cleanTitleContingency,
                titleContingencyNote = cleanContingencyNote,
                paymentPlanRolloverEnabled = schedule.rolloverEnabled,
                cadence = schedule.cadence,
                termMonths = schedule.termMonths,
                installmentCount = schedule.installmentCount,
                periodicInstallmentUsd = schedule.periodicInstallmentUsd,
                expiresAtEpochMs = input.expiresAtEpochMs,
                expiresAtLabel = expiresLabel,
                lastActorUid = actorUid,
                lastActorName = cleanName,
                lastActorRole = role.key,
                responseNote = cleanNotes,
                versions = (current.versions + version).takeLast(MAX_VERSIONS),
                auditTrail = (current.auditTrail + audit).takeLast(MAX_AUDIT_ENTRIES)
            )
        )
    }

    fun applyAccept(
        current: DealDeskNegotiation,
        actorUid: String,
        actorName: String,
        note: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): Result<DealDeskNegotiation> {
        val role = current.roleFor(actorUid)
            ?: return Result.failure(IllegalStateException("Only the buyer or seller can accept this offer."))
        if (!current.statusEnum().openForResponse) {
            return Result.failure(IllegalStateException("Only an open offer or counter-offer can be accepted."))
        }
        if (actorUid == current.lastActorUid) {
            return Result.failure(IllegalStateException("You cannot accept your own offer. Wait for the counterparty to respond."))
        }
        if (current.expiredAt(nowMillis)) {
            return Result.failure(IllegalStateException("This offer expired (${current.expiresAtLabel}) and can no longer be accepted."))
        }
        val cleanName = actorName.trim().ifBlank { role.label }.take(50)
        val cleanNote = note.trim().take(300)
        val remaining = (current.proposedPriceUsd - current.depositAmountUsd).coerceAtLeast(0L)
        val acceptedLabel = formatTimestamp(nowMillis)
        val audit = DealAuditEntry(
            entryId = newAuditEntryId(),
            versionNumber = current.currentVersionNumber,
            actionType = "ACCEPTED",
            actorUid = actorUid,
            actorName = cleanName,
            actorRole = role.key,
            summary = buildString {
                append("Accepted v${current.currentVersionNumber} at ${formatUsd(current.proposedPriceUsd)}")
                append(" (Deposit credited: ${formatUsd(current.depositAmountUsd)} · Remaining: ${formatUsd(remaining)})")
                if (cleanNote.isNotEmpty()) append(" · $cleanNote")
            },
            timestampEpochMs = nowMillis,
            timestampLabel = acceptedLabel
        )
        return Result.success(
            current.copy(
                status = DealDeskStatus.ACCEPTED.key,
                remainingBalanceUsd = remaining,
                lastActorUid = actorUid,
                lastActorName = cleanName,
                lastActorRole = role.key,
                responseNote = cleanNote,
                acceptedByUid = actorUid,
                acceptedByName = cleanName,
                acceptedByRole = role.key,
                acceptedAtEpochMs = nowMillis,
                auditTrail = (current.auditTrail + audit).takeLast(MAX_AUDIT_ENTRIES)
            )
        )
    }

    fun applyDecline(
        current: DealDeskNegotiation,
        actorUid: String,
        actorName: String,
        reason: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): Result<DealDeskNegotiation> {
        val role = current.roleFor(actorUid)
            ?: return Result.failure(IllegalStateException("Only the buyer or seller can decline this offer."))
        if (!canDecline(current, actorUid)) {
            return Result.failure(IllegalStateException("Only the receiving party can decline an open offer."))
        }
        val cleanName = actorName.trim().ifBlank { role.label }.take(50)
        val cleanReason = reason.trim().take(300)
        val stampLabel = formatTimestamp(nowMillis)
        val audit = DealAuditEntry(
            entryId = newAuditEntryId(),
            versionNumber = current.currentVersionNumber,
            actionType = "DECLINED",
            actorUid = actorUid,
            actorName = cleanName,
            actorRole = role.key,
            summary = if (cleanReason.isNotEmpty()) {
                "Declined offer v${current.currentVersionNumber}: $cleanReason"
            } else {
                "Declined offer v${current.currentVersionNumber}"
            },
            timestampEpochMs = nowMillis,
            timestampLabel = stampLabel
        )
        return Result.success(
            current.copy(
                status = DealDeskStatus.DECLINED.key,
                lastActorUid = actorUid,
                lastActorName = cleanName,
                lastActorRole = role.key,
                responseNote = cleanReason,
                auditTrail = (current.auditTrail + audit).takeLast(MAX_AUDIT_ENTRIES)
            )
        )
    }

    fun applyWithdraw(
        current: DealDeskNegotiation,
        actorUid: String,
        actorName: String,
        reason: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): Result<DealDeskNegotiation> {
        val role = current.roleFor(actorUid)
            ?: return Result.failure(IllegalStateException("Only the buyer or seller can withdraw."))
        if (!canWithdraw(current, actorUid)) {
            return Result.failure(IllegalStateException("Only the party who sent the current open offer can withdraw it."))
        }
        val cleanName = actorName.trim().ifBlank { role.label }.take(50)
        val cleanReason = reason.trim().take(300)
        val stampLabel = formatTimestamp(nowMillis)
        val audit = DealAuditEntry(
            entryId = newAuditEntryId(),
            versionNumber = current.currentVersionNumber,
            actionType = "WITHDRAWN",
            actorUid = actorUid,
            actorName = cleanName,
            actorRole = role.key,
            summary = if (cleanReason.isNotEmpty()) {
                "Withdrew offer v${current.currentVersionNumber}: $cleanReason"
            } else {
                "Withdrew offer v${current.currentVersionNumber}"
            },
            timestampEpochMs = nowMillis,
            timestampLabel = stampLabel
        )
        return Result.success(
            current.copy(
                status = DealDeskStatus.WITHDRAWN.key,
                lastActorUid = actorUid,
                lastActorName = cleanName,
                lastActorRole = role.key,
                responseNote = cleanReason,
                auditTrail = (current.auditTrail + audit).takeLast(MAX_AUDIT_ENTRIES)
            )
        )
    }

    fun applyCancelTitleContingency(
        current: DealDeskNegotiation,
        actorUid: String,
        actorName: String,
        reason: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<DealDeskNegotiation> {
        val role = current.roleFor(actorUid)
            ?: return Result.failure(IllegalStateException("Only the buyer or seller can invoke the clean-title contingency."))
        if (current.statusEnum() != DealDeskStatus.ACCEPTED) {
            return Result.failure(IllegalStateException("Clean-title contingency cancellation applies only to accepted deal terms."))
        }
        if (!current.cleanTitleContingency) {
            return Result.failure(IllegalStateException("Clean-title contingency was not enabled on these deal terms."))
        }
        val cleanReason = reason.trim().take(300)
        if (cleanReason.length < 4) {
            return Result.failure(IllegalArgumentException("Provide a brief explanation of the title-verification issue."))
        }
        val cleanName = actorName.trim().ifBlank { role.label }.take(50)
        val stampLabel = formatTimestamp(nowMillis)
        val audit = DealAuditEntry(
            entryId = newAuditEntryId(),
            versionNumber = current.currentVersionNumber,
            actionType = "CANCELLED_TITLE_CONTINGENCY",
            actorUid = actorUid,
            actorName = cleanName,
            actorRole = role.key,
            summary = "Cancelled under clean-title contingency: $cleanReason",
            timestampEpochMs = nowMillis,
            timestampLabel = stampLabel
        )
        return Result.success(
            current.copy(
                status = DealDeskStatus.CANCELLED_TITLE_CONTINGENCY.key,
                lastActorUid = actorUid,
                lastActorName = cleanName,
                lastActorRole = role.key,
                cancellationReason = cleanReason,
                responseNote = cleanReason,
                auditTrail = (current.auditTrail + audit).takeLast(MAX_AUDIT_ENTRIES)
            )
        )
    }

    fun applyLinkClosingRoom(
        current: DealDeskNegotiation,
        closingRoomId: String,
        roomCode: String,
        actorUid: String,
        actorName: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<DealDeskNegotiation> {
        val role = current.roleFor(actorUid)
            ?: return Result.failure(IllegalStateException("Only the buyer or seller can open a Closing Room for this deal."))
        if (current.statusEnum() != DealDeskStatus.ACCEPTED) {
            return Result.failure(IllegalStateException("Only accepted Deal Desk terms can transition into a Closing Room."))
        }
        val cleanRoomId = closingRoomId.trim().take(128)
        if (cleanRoomId.isEmpty()) {
            return Result.failure(IllegalArgumentException("A valid Closing Room ID is required."))
        }
        if (!current.closingRoomId.isNullOrBlank() && current.closingRoomId != cleanRoomId) {
            return Result.failure(IllegalStateException("This accepted deal is already linked to another Closing Room."))
        }
        if (current.closingRoomId == cleanRoomId) {
            return Result.success(current)
        }
        val cleanName = actorName.trim().ifBlank { role.label }.take(50)
        val cleanCode = roomCode.trim().take(40).ifBlank { cleanRoomId }
        val stampLabel = formatTimestamp(nowMillis)
        val audit = DealAuditEntry(
            entryId = newAuditEntryId(),
            versionNumber = current.currentVersionNumber,
            actionType = "CLOSING_ROOM_LINKED",
            actorUid = actorUid,
            actorName = cleanName,
            actorRole = role.key,
            summary = "Handed off accepted v${current.currentVersionNumber} (${formatUsd(current.proposedPriceUsd)}, deposit credit ${formatUsd(current.depositAmountUsd)}) to Closing Room $cleanCode",
            timestampEpochMs = nowMillis,
            timestampLabel = stampLabel
        )
        return Result.success(
            current.copy(
                closingRoomId = cleanRoomId,
                lastActorUid = actorUid,
                lastActorName = cleanName,
                lastActorRole = role.key,
                auditTrail = (current.auditTrail + audit).takeLast(MAX_AUDIT_ENTRIES)
            )
        )
    }

    fun buildAcceptedTermsSummary(
        deal: DealDeskNegotiation
    ): DealAcceptedTermsSummary? {
        val status = deal.statusEnum()
        if (status != DealDeskStatus.ACCEPTED && status != DealDeskStatus.CANCELLED_TITLE_CONTINGENCY) {
            return null
        }
        val scheduleSummary = calculatePaymentScheduleSummary(
            proposedPriceUsd = deal.proposedPriceUsd,
            depositAmountUsd = deal.depositAmountUsd,
            rolloverEnabled = deal.paymentPlanRolloverEnabled,
            cadence = deal.cadence,
            termMonths = deal.termMonths,
            startEpochMs = deal.pickupDateEpochMs.takeIf { it > 0L }
                ?: deal.acceptedAtEpochMs
                ?: System.currentTimeMillis()
        )
        val dealTag = deal.listingId.filter { it.isLetterOrDigit() }.uppercase(Locale.US).take(6).ifBlank { "DEAL" }
        val acceptedAtMs = deal.acceptedAt?.toDate()?.time ?: deal.acceptedAtEpochMs
        val acceptedAtLabel = acceptedAtMs?.let { formatTimestamp(it) }
            ?: deal.auditTrail.lastOrNull { it.actionType == "ACCEPTED" }?.timestampLabel
            ?: "Recorded"
        val acceptedByRole = DealPartyRole.fromKey(deal.acceptedByRole)
        val acceptedByLabel = "${deal.acceptedByName?.ifBlank { acceptedByRole.label } ?: acceptedByRole.label} (${acceptedByRole.label})"
        val titleStatement = if (deal.cleanTitleContingency) {
            buildString {
                append("Active Clean-Title Contingency: Title verification is a stated contingency.")
                if (deal.titleContingencyNote.isNotBlank()) {
                    append(" Note: ${deal.titleContingencyNote}")
                }
            }
        } else {
            "Clean-title contingency toggle was off in this offer; title verification is still recommended before transfer."
        }
        return DealAcceptedTermsSummary(
            dealCode = "DD-$dealTag-V${deal.currentVersionNumber}",
            status = status,
            vehicleTitle = deal.vehicleTitle.ifBlank { "Vehicle" },
            vin = deal.vehicleVin?.takeIf { it.isNotBlank() },
            buyerName = deal.buyerName.ifBlank { "Buyer" },
            sellerName = deal.sellerName.ifBlank { "Seller" },
            versionNumber = deal.currentVersionNumber,
            acceptedByLabel = acceptedByLabel,
            acceptedAtLabel = acceptedAtLabel,
            agreedPriceUsd = deal.proposedPriceUsd,
            creditedDepositUsd = deal.depositAmountUsd,
            remainingBalanceUsd = scheduleSummary.remainingBalanceUsd,
            pickupDateLabel = deal.pickupDateLabel,
            cleanTitleContingency = deal.cleanTitleContingency,
            titleContingencyNote = deal.titleContingencyNote,
            titleContingencyStatement = titleStatement,
            scheduleSummary = scheduleSummary,
            cancellationReason = deal.cancellationReason,
            informationalContractDisclaimer = INFORMATIONAL_SUMMARY_DISCLAIMER,
            titleContingencyDisclosure = TITLE_CONTINGENCY_DISCLOSURE,
            paymentHandlingDisclosure = PAYMENT_HANDLING_DISCLOSURE
        )
    }

    private fun buildVersionSummary(prefix: String, version: DealOfferVersion): String = buildString {
        append("$prefix: ${formatUsd(version.proposedPriceUsd)}")
        append(" · Deposit ${formatUsd(version.depositAmountUsd)}")
        append(" · Balance ${formatUsd(version.remainingBalanceUsd)}")
        append(" · Pickup ${version.pickupDateLabel}")
        if (version.cleanTitleContingency) append(" · Clean-title contingency")
        if (version.paymentPlanRolloverEnabled && version.installmentCount > 0) {
            append(" · ${formatUsd(version.periodicInstallmentUsd)}/${version.cadence} × ${version.installmentCount}")
        }
        append(" · Exp ${version.expiresAtLabel}")
    }.take(280)
}
