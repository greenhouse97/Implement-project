package com.example.data.model

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The 5 calm, guided stages of the streamlined Title Closing Room.
 * Replaces the previous flat 9-step strip so first-time private-party buyers
 * and sellers focus on the core path while optional checks stay collapsed.
 */
enum class ClosingStage(
    val index: Int,
    val label: String,
    val plainHint: String
) {
    DEAL_RULES(
        index = 0,
        label = "Deal & Rules",
        plainHint = "Confirm the car details, odometer reading, and what your state asks for."
    ),
    PAYMENT(
        index = 1,
        label = "Payment",
        plainHint = "Buyer marks each payment sent; seller confirms once funds arrive."
    ),
    SIGN_CONFIRM(
        index = 2,
        label = "Sign",
        plainHint = "Both sides sign the required paperwork and review the agreement."
    ),
    EXTRAS(
        index = 3,
        label = "Extras",
        plainHint = "Optional tools — only open sections your deal or state requires."
    ),
    PACKET(
        index = 4,
        label = "Packet",
        plainHint = "Preview, sign, print, or save your complete closing packet."
    );

    companion object {
        val all: List<ClosingStage> = entries

        /**
         * Maps legacy 9-step indices (0..8) from older deep links and progress
         * trackers cleanly into the 5-stage journey.
         */
        fun fromLegacyStep(legacyStep: Int): ClosingStage = when (legacyStep) {
            0, 1 -> DEAL_RULES
            2 -> PAYMENT
            3 -> SIGN_CONFIRM
            4, 5, 6, 7 -> EXTRAS
            else -> PACKET
        }

        fun fromIndex(index: Int): ClosingStage =
            entries.firstOrNull { it.index == index } ?: DEAL_RULES
    }
}

enum class MilestoneConfirmationState(
    val label: String,
    val shortBadge: String
) {
    DUE("Payment due", "Due"),
    BUYER_SENT("Sent · Waiting on Seller", "Waiting on Seller"),
    VERIFIED_PAID("Both parties confirmed", "Verified Paid")
}

enum class ClosingPartyRole(val label: String) {
    BUYER("Buyer"),
    SELLER("Seller"),
    SOLO_ORGANIZER("Organizer")
}

enum class ClosingPacketTab(val label: String) {
    BILL_OF_SALE("Bill of Sale"),
    PROMISSORY_NOTE("Promissory Note"),
    AUDIT_LOG("Audit Log")
}

data class ClosingCoachPrompt(
    val headline: String,
    val detail: String,
    val ctaLabel: String,
    val targetStage: ClosingStage,
    val isYourTurn: Boolean
)

data class NoteSignatureSnapshot(
    val buyerTypedSig: String = "",
    val buyerSignedAt: String? = null,
    val buyerIntentAttested: Boolean = false,
    val sellerTypedSig: String = "",
    val sellerSignedAt: String? = null,
    val sellerIntentAttested: Boolean = false
) {
    val buyerSigned: Boolean get() = buyerTypedSig.isNotBlank() && buyerIntentAttested
    val sellerSigned: Boolean get() = sellerTypedSig.isNotBlank() && sellerIntentAttested
    val bothSigned: Boolean get() = buyerSigned && sellerSigned
    val signedCount: Int get() = (if (buyerSigned) 1 else 0) + (if (sellerSigned) 1 else 0)
}

object ClosingConfirmationEngine {

    const val MAX_PAYMENT_IDS = 100
    const val MAX_REF_NOTE_CHARS = 60

    fun nowTimestamp(nowMillis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.US).format(Date(nowMillis))

    fun resolvePartyRole(
        creatorId: String,
        buyerId: String,
        sellerId: String,
        currentUserId: String
    ): ClosingPartyRole = when {
        currentUserId.isNotBlank() && currentUserId == buyerId -> ClosingPartyRole.BUYER
        currentUserId.isNotBlank() && currentUserId == sellerId -> ClosingPartyRole.SELLER
        currentUserId.isNotBlank() && buyerId.isBlank() && sellerId.isNotBlank() -> ClosingPartyRole.BUYER
        currentUserId.isNotBlank() && sellerId.isBlank() && buyerId.isNotBlank() -> ClosingPartyRole.SELLER
        else -> ClosingPartyRole.SOLO_ORGANIZER
    }

    /**
     * Resolves a payment milestone's two-sided confirmation status.
     * Supports legacy single-toggle rooms where an ID only exists in `legacyCompletedIds`.
     */
    fun resolveMilestoneState(
        milestoneId: String,
        buyerSentIds: Set<String>,
        sellerConfirmedIds: Set<String>,
        legacyCompletedIds: Set<String>
    ): MilestoneConfirmationState = when {
        sellerConfirmedIds.contains(milestoneId) -> MilestoneConfirmationState.VERIFIED_PAID
        buyerSentIds.contains(milestoneId) -> MilestoneConfirmationState.BUYER_SENT
        legacyCompletedIds.contains(milestoneId) -> MilestoneConfirmationState.VERIFIED_PAID
        else -> MilestoneConfirmationState.DUE
    }

    data class MilestoneUpdateResult(
        val buyerSentIds: Set<String>,
        val sellerConfirmedIds: Set<String>,
        val completedIds: Set<String>,
        val timestamps: Map<String, String>,
        val referenceNotes: Map<String, String>
    )

    fun markBuyerSent(
        milestoneId: String,
        referenceNote: String,
        buyerSentIds: Set<String>,
        sellerConfirmedIds: Set<String>,
        completedIds: Set<String>,
        timestamps: Map<String, String>,
        referenceNotes: Map<String, String>,
        stamp: String = nowTimestamp()
    ): MilestoneUpdateResult {
        val cleanNote = referenceNote.trim().take(MAX_REF_NOTE_CHARS)
        val newBuyerSent = (buyerSentIds + milestoneId).take(MAX_PAYMENT_IDS).toSet()
        val newTimestamps = timestamps + (milestoneId to "Sent $stamp".take(40))
        val newNotes = if (cleanNote.isNotEmpty()) {
            referenceNotes + (milestoneId to cleanNote)
        } else {
            referenceNotes
        }
        // Only treat as fully paid/completed once seller confirms receipt.
        val newCompleted = if (sellerConfirmedIds.contains(milestoneId)) {
            completedIds + milestoneId
        } else {
            completedIds
        }
        return MilestoneUpdateResult(
            buyerSentIds = newBuyerSent,
            sellerConfirmedIds = sellerConfirmedIds,
            completedIds = newCompleted,
            timestamps = newTimestamps,
            referenceNotes = newNotes
        )
    }

    fun markSellerConfirmed(
        milestoneId: String,
        buyerSentIds: Set<String>,
        sellerConfirmedIds: Set<String>,
        completedIds: Set<String>,
        timestamps: Map<String, String>,
        referenceNotes: Map<String, String>,
        stamp: String = nowTimestamp()
    ): MilestoneUpdateResult {
        val newBuyerSent = (buyerSentIds + milestoneId).take(MAX_PAYMENT_IDS).toSet()
        val newSellerConfirmed = (sellerConfirmedIds + milestoneId).take(MAX_PAYMENT_IDS).toSet()
        val newCompleted = (completedIds + milestoneId).take(MAX_PAYMENT_IDS).toSet()
        val newTimestamps = timestamps + (milestoneId to "Paid $stamp".take(40))
        return MilestoneUpdateResult(
            buyerSentIds = newBuyerSent,
            sellerConfirmedIds = newSellerConfirmed,
            completedIds = newCompleted,
            timestamps = newTimestamps,
            referenceNotes = referenceNotes
        )
    }

    fun undoMilestone(
        milestoneId: String,
        buyerSentIds: Set<String>,
        sellerConfirmedIds: Set<String>,
        completedIds: Set<String>,
        timestamps: Map<String, String>,
        referenceNotes: Map<String, String>
    ): MilestoneUpdateResult {
        return MilestoneUpdateResult(
            buyerSentIds = buyerSentIds - milestoneId,
            sellerConfirmedIds = sellerConfirmedIds - milestoneId,
            completedIds = completedIds - milestoneId,
            timestamps = timestamps - milestoneId,
            referenceNotes = referenceNotes - milestoneId
        )
    }

    /**
     * Only exposes the Promissory Note tab for Get Now Pay Later deals so cash
     * buyers are never cluttered with financing paperwork.
     */
    fun packetTabs(payLaterEnabled: Boolean): List<ClosingPacketTab> = buildList {
        add(ClosingPacketTab.BILL_OF_SALE)
        if (payLaterEnabled) {
            add(ClosingPacketTab.PROMISSORY_NOTE)
        }
        add(ClosingPacketTab.AUDIT_LOG)
    }

    /**
     * Produces a single calm, plain-English next-step banner tailored to the
     * signed-in party's role inside the closing room.
     */
    fun buildCoachPrompt(
        role: ClosingPartyRole,
        payLaterEnabled: Boolean,
        paymentMilestones: List<PaymentMilestoneItem>,
        buyerSentIds: Set<String>,
        sellerConfirmedIds: Set<String>,
        legacyCompletedIds: Set<String>,
        remainingBillSignatures: Int,
        noteSignatures: NoteSignatureSnapshot,
        coSignerPending: Boolean,
        notaryPending: Boolean,
        billOfSaleGeneratedAt: String?
    ): ClosingCoachPrompt {
        val nf = NumberFormat.getNumberInstance(Locale.US)

        // 1. Check if buyer sent a payment awaiting seller receipt confirmation
        val awaitingSeller = paymentMilestones.firstOrNull { pm ->
            resolveMilestoneState(pm.id, buyerSentIds, sellerConfirmedIds, legacyCompletedIds) ==
                MilestoneConfirmationState.BUYER_SENT
        }
        if (awaitingSeller != null) {
            val amountLabel = if (awaitingSeller.amountUsd > 0L) " (\$${nf.format(awaitingSeller.amountUsd)})" else ""
            return if (role == ClosingPartyRole.SELLER || role == ClosingPartyRole.SOLO_ORGANIZER) {
                ClosingCoachPrompt(
                    headline = "Your turn: confirm ${awaitingSeller.title}$amountLabel",
                    detail = "The buyer marked this payment as sent. Check your account before confirming.",
                    ctaLabel = "Review",
                    targetStage = ClosingStage.PAYMENT,
                    isYourTurn = true
                )
            } else {
                ClosingCoachPrompt(
                    headline = "Waiting on seller to confirm ${awaitingSeller.title}",
                    detail = "You marked$amountLabel sent. Once the seller confirms receipt it locks as Verified Paid.",
                    ctaLabel = "View",
                    targetStage = ClosingStage.PAYMENT,
                    isYourTurn = false
                )
            }
        }

        // 2. Check next unpaid payment milestone
        val nextDue = paymentMilestones.firstOrNull { pm ->
            resolveMilestoneState(pm.id, buyerSentIds, sellerConfirmedIds, legacyCompletedIds) ==
                MilestoneConfirmationState.DUE
        }
        if (nextDue != null && (role == ClosingPartyRole.BUYER || role == ClosingPartyRole.SOLO_ORGANIZER)) {
            val amountLabel = if (nextDue.amountUsd > 0L) "\$${nf.format(nextDue.amountUsd)}" else "next step"
            return ClosingCoachPrompt(
                headline = if (payLaterEnabled) "Next payment: ${nextDue.title} ($amountLabel)" else "Record payment: ${nextDue.title}",
                detail = if (payLaterEnabled) {
                    "Send funds using your agreed method, then tap Mark Sent so the seller can confirm."
                } else {
                    "When you pay ($amountLabel), tap Mark Sent to start the two-sided receipt."
                },
                ctaLabel = "Pay",
                targetStage = ClosingStage.PAYMENT,
                isYourTurn = true
            )
        }

        // 3. Promissory Note dual-party e-signatures (if GNPL)
        if (payLaterEnabled && !noteSignatures.bothSigned) {
            return when {
                role == ClosingPartyRole.BUYER && !noteSignatures.buyerSigned -> ClosingCoachPrompt(
                    headline = "Your turn: sign the Promissory Note",
                    detail = "Review the payment schedule and add your typed e-signature.",
                    ctaLabel = "Sign",
                    targetStage = ClosingStage.SIGN_CONFIRM,
                    isYourTurn = true
                )
                role == ClosingPartyRole.SELLER && !noteSignatures.sellerSigned -> ClosingCoachPrompt(
                    headline = "Your turn: countersign the Promissory Note",
                    detail = "Confirm the installment terms and add your seller e-signature.",
                    ctaLabel = "Sign",
                    targetStage = ClosingStage.SIGN_CONFIRM,
                    isYourTurn = true
                )
                !noteSignatures.buyerSigned -> ClosingCoachPrompt(
                    headline = "Waiting on buyer to sign the Promissory Note",
                    detail = "${noteSignatures.signedCount}/2 note signatures recorded so far.",
                    ctaLabel = "View",
                    targetStage = ClosingStage.SIGN_CONFIRM,
                    isYourTurn = role == ClosingPartyRole.SOLO_ORGANIZER
                )
                else -> ClosingCoachPrompt(
                    headline = "Waiting on seller to countersign the Promissory Note",
                    detail = "${noteSignatures.signedCount}/2 note signatures recorded so far.",
                    ctaLabel = "View",
                    targetStage = ClosingStage.SIGN_CONFIRM,
                    isYourTurn = role == ClosingPartyRole.SOLO_ORGANIZER
                )
            }
        }

        // 4. Required Bill of Sale / title signatures
        if (remainingBillSignatures > 0) {
            return ClosingCoachPrompt(
                headline = "$remainingBillSignatures signature${if (remainingBillSignatures == 1) "" else "s"} left to complete",
                detail = "Check off wet-ink lines or add typed e-signatures for both parties.",
                ctaLabel = "Sign",
                targetStage = ClosingStage.SIGN_CONFIRM,
                isYourTurn = true
            )
        }

        // 5. Required co-signer or notary checks
        if (coSignerPending || notaryPending) {
            val what = when {
                coSignerPending && notaryPending -> "co-signer and notary details"
                coSignerPending -> "co-signer approval"
                else -> "notary or witness info"
            }
            return ClosingCoachPrompt(
                headline = "Finish required $what",
                detail = "Your state or deal setup requires this extra check before handoff.",
                ctaLabel = "Open",
                targetStage = ClosingStage.EXTRAS,
                isYourTurn = true
            )
        }

        // 6. Ready to export or completed
        if (billOfSaleGeneratedAt.isNullOrBlank()) {
            return ClosingCoachPrompt(
                headline = "All set — export your Closing Packet",
                detail = "Preview your Bill of Sale${if (payLaterEnabled) ", Promissory Note," else ""} and Audit Log in one place.",
                ctaLabel = "Preview",
                targetStage = ClosingStage.PACKET,
                isYourTurn = true
            )
        }

        return ClosingCoachPrompt(
            headline = "Closing complete & packet ready",
            detail = "Save or share a copy for both buyer and seller records.",
            ctaLabel = "Open",
            targetStage = ClosingStage.PACKET,
            isYourTurn = false
        )
    }

    fun formatDualSignedNoteChatMessage(
        roomCode: String,
        vehicleTitle: String,
        agreementCode: String,
        principalFinancedUsd: Long,
        periodicAmountUsd: Long,
        cadence: String,
        totalInstallments: Int,
        noteSignatures: NoteSignatureSnapshot
    ): String {
        val nf = NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 }
        val status = when {
            noteSignatures.bothSigned -> "Signed by Buyer & Seller (2/2)"
            noteSignatures.signedCount == 1 -> "Partially Signed (1/2) — awaiting counterparty"
            else -> "Draft — Pending Signatures (0/2)"
        }
        return buildString {
            appendLine("Get Now Pay Later Agreement · $roomCode")
            appendLine("Vehicle: ${vehicleTitle.ifBlank { "Private-Party Vehicle" }}")
            appendLine("Note Code: $agreementCode")
            appendLine("Financed: ${nf.format(principalFinancedUsd)} · ${nf.format(periodicAmountUsd)} / $cadence ($totalInstallments payments)")
            appendLine("Title Security: Seller holds physical title until full payoff.")
            append("Status: $status")
        }
    }
}

/**
 * Pure state-transition engine connecting accepted Deal Desk negotiations directly into
 * live buyer/seller Closing Rooms while preserving deposit credits, rollover plans,
 * existing closing progress, and clean-title contingency cancellations.
 */
object DealDeskClosingHandoffEngine {
    const val HANDOFF_STATUS_LINKED = "LINKED"
    const val HANDOFF_STATUS_CANCELLED_TITLE_CONTINGENCY = "CANCELLED_TITLE_CONTINGENCY"

    fun canOpenOrLinkClosingRoom(
        deal: DealDeskNegotiation?,
        actorUid: String
    ): Boolean = deal != null && deal.canUserOpenClosingRoom(actorUid)

    fun canSyncAcceptedDeal(
        room: ClosingRoom,
        deal: DealDeskNegotiation?
    ): Boolean {
        if (deal == null || deal.statusEnum() != DealDeskStatus.ACCEPTED) return false
        return room.dealDeskId != deal.effectiveId() ||
            room.dealDeskVersionNumber != deal.currentVersionNumber ||
            room.dealDeskAgreedPriceUsd != deal.proposedPriceUsd ||
            room.dealDeskCreditedDepositUsd != deal.depositAmountUsd ||
            room.dealDeskPickupDateLabel != deal.pickupDateLabel.ifBlank { null } ||
            room.dealDeskCleanTitleContingency != deal.cleanTitleContingency ||
            room.dealDeskHandoffStatus != HANDOFF_STATUS_LINKED
    }

    fun buildClosingRoomFromAcceptedDeal(
        deal: DealDeskNegotiation,
        listing: CarListing?,
        actorUid: String,
        originStateCode: String,
        destinationStateCode: String,
        existingRoom: ClosingRoom? = null
    ): Result<ClosingRoom> {
        if (deal.statusEnum() != DealDeskStatus.ACCEPTED) {
            return Result.failure(
                IllegalStateException("Only accepted Deal Desk offers can be handed off to a Closing Room.")
            )
        }
        if (!deal.participates(actorUid)) {
            return Result.failure(
                IllegalStateException("Only the buyer or seller on this Deal Desk offer can open its Closing Room.")
            )
        }

        val dealId = deal.effectiveId()
        val safePrice = deal.proposedPriceUsd.coerceAtLeast(DealDeskEngine.MIN_PRICE_USD)
        val safeDeposit = deal.depositAmountUsd.coerceIn(0L, safePrice)
        val remainingBalance = (safePrice - safeDeposit).coerceAtLeast(0L)
        val cleanCadence = deal.cadence.takeIf { it in InstallmentPromissoryNoteEngine.VALID_CADENCES }
            ?: InstallmentPromissoryNoteEngine.CADENCE_MONTHLY
        val cleanTermMonths = deal.termMonths.coerceIn(1, 84)

        val rolloverSchedule = if (deal.paymentPlanRolloverEnabled && remainingBalance > 0L) {
            InstallmentPromissoryNoteEngine.calculateSchedule(
                vehiclePriceUsd = safePrice,
                downPaymentUsd = safeDeposit,
                termMonths = cleanTermMonths,
                cadence = cleanCadence,
                cureGraceDays = existingRoom?.payLaterCureGraceDays?.takeIf {
                    it in InstallmentPromissoryNoteEngine.VALID_CURE_GRACE_DAYS
                } ?: 7,
                startEpochMillis = deal.pickupDateEpochMs.takeIf { it > 0L }
                    ?: deal.acceptedAtEpochMs
                    ?: System.currentTimeMillis()
            )
        } else {
            null
        }

        if (existingRoom != null) {
            return Result.success(
                applyTermsToRoom(
                    room = existingRoom,
                    deal = deal,
                    safePrice = safePrice,
                    safeDeposit = safeDeposit,
                    rolloverSchedule = rolloverSchedule,
                    cleanTermMonths = cleanTermMonths,
                    cleanCadence = cleanCadence
                )
            )
        }

        val targetRoomId = deal.closingRoomId?.takeIf { it.isNotBlank() }
            ?: deal.deterministicClosingRoomId()
        val safeOrigin = JurisdictionRegistrationEngine.stateRule(originStateCode).stateCode
        val safeDest = JurisdictionRegistrationEngine.stateRule(destinationStateCode).stateCode
        val resolvedTitle = deal.vehicleTitle.trim().ifBlank {
            listing?.let {
                if (it.year > 0L && !it.title.startsWith(it.year.toString())) "${it.year} ${it.title}" else it.title
            } ?: "Vehicle Sale"
        }
        val resolvedVin = deal.vehicleVin?.trim()?.takeIf { it.isNotEmpty() }
            ?: listing?.vin?.trim().orEmpty()
        val resolvedMiles = listing?.mileage ?: 42_500L

        val baseRoom = ClosingRoom(
            id = targetRoomId,
            roomId = targetRoomId,
            roomCode = ClosingRoom.buildRoomCode(safeOrigin, safeDest, targetRoomId),
            creatorId = actorUid,
            buyerId = deal.buyerId,
            sellerId = deal.sellerId,
            participantIds = ClosingRoom.resolveParticipants(actorUid, deal.buyerId, deal.sellerId),
            listingId = deal.listingId.takeIf { it.isNotBlank() },
            originStateCode = safeOrigin,
            destinationStateCode = safeDest,
            vehicleTitle = resolvedTitle.take(140),
            vin = resolvedVin.take(32),
            odometerMiles = resolvedMiles.coerceIn(0L, 2_000_000L),
            salePriceUsd = safePrice,
            buyerName = deal.buyerName.ifBlank { "Buyer" }.take(80),
            sellerName = deal.sellerName.ifBlank { "Seller" }.take(80),
            completionPercent = 15,
            remainingSignatures = 2,
            estimatedMinutesRemaining = 12,
            roomStatus = ClosingRoomStatus.ACTIVE.key
        )

        return Result.success(
            applyTermsToRoom(
                room = baseRoom,
                deal = deal,
                safePrice = safePrice,
                safeDeposit = safeDeposit,
                rolloverSchedule = rolloverSchedule,
                cleanTermMonths = cleanTermMonths,
                cleanCadence = cleanCadence
            ).copy(dealDeskId = dealId)
        )
    }

    fun applyAcceptedDealToRoom(
        currentRoom: ClosingRoom,
        deal: DealDeskNegotiation
    ): Result<ClosingRoom> {
        if (deal.statusEnum() != DealDeskStatus.ACCEPTED) {
            return Result.failure(
                IllegalStateException("Only accepted Deal Desk terms can be synced into a Closing Room.")
            )
        }
        val safePrice = deal.proposedPriceUsd.coerceAtLeast(DealDeskEngine.MIN_PRICE_USD)
        val safeDeposit = deal.depositAmountUsd.coerceIn(0L, safePrice)
        val remainingBalance = (safePrice - safeDeposit).coerceAtLeast(0L)
        val cleanCadence = deal.cadence.takeIf { it in InstallmentPromissoryNoteEngine.VALID_CADENCES }
            ?: InstallmentPromissoryNoteEngine.CADENCE_MONTHLY
        val cleanTermMonths = deal.termMonths.coerceIn(1, 84)
        val rolloverSchedule = if (deal.paymentPlanRolloverEnabled && remainingBalance > 0L) {
            InstallmentPromissoryNoteEngine.calculateSchedule(
                vehiclePriceUsd = safePrice,
                downPaymentUsd = safeDeposit,
                termMonths = cleanTermMonths,
                cadence = cleanCadence,
                cureGraceDays = currentRoom.payLaterCureGraceDays.takeIf {
                    it in InstallmentPromissoryNoteEngine.VALID_CURE_GRACE_DAYS
                } ?: 7,
                startEpochMillis = deal.pickupDateEpochMs.takeIf { it > 0L }
                    ?: deal.acceptedAtEpochMs
                    ?: System.currentTimeMillis()
            )
        } else {
            null
        }
        return Result.success(
            applyTermsToRoom(
                room = currentRoom,
                deal = deal,
                safePrice = safePrice,
                safeDeposit = safeDeposit,
                rolloverSchedule = rolloverSchedule,
                cleanTermMonths = cleanTermMonths,
                cleanCadence = cleanCadence
            )
        )
    }

    fun syncTitleContingencyCancellation(
        currentRoom: ClosingRoom,
        deal: DealDeskNegotiation
    ): ClosingRoom {
        if (deal.statusEnum() != DealDeskStatus.CANCELLED_TITLE_CONTINGENCY) return currentRoom
        if (currentRoom.dealDeskId != deal.effectiveId() && currentRoom.effectiveRoomId() != deal.closingRoomId) {
            return currentRoom
        }
        return currentRoom.copy(
            dealDeskId = deal.effectiveId(),
            dealDeskVersionNumber = deal.currentVersionNumber,
            dealDeskHandoffStatus = HANDOFF_STATUS_CANCELLED_TITLE_CONTINGENCY,
            dealDeskTitleContingencyNote = deal.cancellationReason?.trim()?.take(240)
                ?: currentRoom.dealDeskTitleContingencyNote,
            roomStatus = if (currentRoom.effectiveStatus() == ClosingRoomStatus.COMPLETED) {
                currentRoom.roomStatus
            } else {
                ClosingRoomStatus.ACTIVE.key
            }
        )
    }

    private fun applyTermsToRoom(
        room: ClosingRoom,
        deal: DealDeskNegotiation,
        safePrice: Long,
        safeDeposit: Long,
        rolloverSchedule: PromissorySchedule?,
        cleanTermMonths: Int,
        cleanCadence: String
    ): ClosingRoom {
        val paymentMethod = when {
            rolloverSchedule != null -> "PROMISSORY_NOTE_INSTALLMENTS"
            room.paymentMethodName == "PROMISSORY_NOTE_INSTALLMENTS" -> ClosingPaymentMethod.CASHIERS_CHECK.name
            else -> room.paymentMethodName
        }
        val effectiveNoteCode = if (rolloverSchedule != null) {
            room.payLaterNoteAgreementCode?.takeIf { it.isNotBlank() } ?: rolloverSchedule.agreementCode
        } else {
            room.payLaterNoteAgreementCode
        }
        return room.copy(
            listingId = room.listingId?.takeIf { it.isNotBlank() } ?: deal.listingId.takeIf { it.isNotBlank() },
            vehicleTitle = room.vehicleTitle.ifBlank { deal.vehicleTitle.trim() }.take(140),
            vin = room.vin.ifBlank { deal.vehicleVin?.trim().orEmpty() }.take(32),
            salePriceUsd = safePrice,
            buyerName = room.buyerName.ifBlank { deal.buyerName.ifBlank { "Buyer" } }.take(80),
            sellerName = room.sellerName.ifBlank { deal.sellerName.ifBlank { "Seller" } }.take(80),
            paymentMethodName = paymentMethod,
            payLaterEnabled = rolloverSchedule != null,
            payLaterDownPaymentUsd = if (rolloverSchedule != null) rolloverSchedule.downPaymentUsd else safeDeposit,
            payLaterFinancedAmountUsd = rolloverSchedule?.financedAmountUsd ?: 0L,
            payLaterTermMonths = rolloverSchedule?.termMonths ?: cleanTermMonths,
            payLaterCadence = rolloverSchedule?.cadence ?: cleanCadence,
            payLaterInstallmentAmountUsd = rolloverSchedule?.regularInstallmentUsd ?: 0L,
            payLaterTotalInstallments = rolloverSchedule?.totalInstallments ?: 36,
            payLaterCureGraceDays = rolloverSchedule?.cureGraceDays ?: room.payLaterCureGraceDays.coerceIn(1, 30),
            payLaterNoteAgreementCode = effectiveNoteCode,
            dealDeskId = deal.effectiveId(),
            dealDeskVersionNumber = deal.currentVersionNumber,
            dealDeskAgreedPriceUsd = safePrice,
            dealDeskCreditedDepositUsd = safeDeposit,
            dealDeskPickupDateLabel = deal.pickupDateLabel.trim().take(60).takeIf { it.isNotEmpty() },
            dealDeskCleanTitleContingency = deal.cleanTitleContingency,
            dealDeskTitleContingencyNote = deal.titleContingencyNote.trim().take(240).takeIf { it.isNotEmpty() },
            dealDeskHandoffStatus = HANDOFF_STATUS_LINKED
        )
    }
}

data class PhysicalHandoverCheckItem(
    val id: String,
    val stepNumber: Int,
    val title: String,
    val subtitle: String,
    val guidance: String
)

object PhysicalHandoverChecklistEngine {
    const val MAX_HANDOVER_ITEMS = 20

    val STEPS: List<PhysicalHandoverCheckItem> = listOf(
        PhysicalHandoverCheckItem(
            id = "VIN_ODOMETER_CHECK",
            stepNumber = 1,
            title = "Match VIN & Odometer",
            subtitle = "Confirm dashboard & door-jamb VIN matches title",
            guidance = "Compare every character on the windshield plate, driver door jamb, and paper title. Read the live odometer together."
        ),
        PhysicalHandoverCheckItem(
            id = "SELLER_ID_VERIFIED",
            stepNumber = 2,
            title = "Verify Seller Photo ID",
            subtitle = "Name on ID matches printed owner on title",
            guidance = "Check a government photo ID in person to verify the seller matches the registered owner name (or notarized power of attorney)."
        ),
        PhysicalHandoverCheckItem(
            id = "TITLE_LIEN_RELEASE",
            stepNumber = 3,
            title = "Verify Clean Title or Lien Release",
            subtitle = "No active undisclosed lienholder on title",
            guidance = "Inspect the lienholder section. If a bank is listed, confirm an original signed lien release letter is attached."
        ),
        PhysicalHandoverCheckItem(
            id = "TITLE_ASSIGNMENT_SIGNED",
            stepNumber = 4,
            title = "Complete Assignment of Title",
            subtitle = "Date, mileage, buyer name, and seller signature filled in",
            guidance = "Complete ink fields carefully without crossing out entries. Complete notarization first if required by your state."
        ),
        PhysicalHandoverCheckItem(
            id = "BILL_OF_SALE_EXCHANGED",
            stepNumber = 5,
            title = "Exchange Signed Bill of Sale",
            subtitle = "Both buyer and seller keep signed copies",
            guidance = "Confirm both parties hold a signed copy showing final price, date, VIN, and odometer disclosure before leaving."
        ),
        PhysicalHandoverCheckItem(
            id = "KEYS_HANDED_OVER",
            stepNumber = 6,
            title = "Transfer Keys, Fobs & Manuals",
            subtitle = "All keys, spares, lock codes, and service records handed off",
            guidance = "Test primary and spare key fobs on the vehicle, confirm wheel-lock key/charging cable if applicable, and remove personal plates if required."
        )
    )

    private val validIds: Set<String> = STEPS.map { it.id }.toSet()

    fun toggleItem(
        completedIds: Set<String>,
        timestamps: Map<String, String>,
        itemId: String,
        actorLabel: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<Set<String>, Map<String, String>> {
        if (itemId !in validIds) return completedIds to timestamps
        return if (itemId in completedIds) {
            (completedIds - itemId) to (timestamps - itemId)
        } else {
            val formattedTime = java.text.SimpleDateFormat("MMM d, h:mm a", java.util.Locale.US)
                .format(java.util.Date(nowMillis))
            val tag = actorLabel.trim().take(12).ifBlank { "Party" }
            val stamp = "$tag · $formattedTime".take(40)
            (completedIds + itemId) to (timestamps + (itemId to stamp))
        }
    }

    fun completedCount(completedIds: Collection<String>): Int =
        completedIds.asSequence().filter { it in validIds }.distinct().count()

    fun progressPercent(completedIds: Collection<String>): Int {
        if (STEPS.isEmpty()) return 0
        return ((completedCount(completedIds) * 100) / STEPS.size).coerceIn(0, 100)
    }

    fun isComplete(completedIds: Collection<String>): Boolean =
        completedCount(completedIds) == STEPS.size
}


