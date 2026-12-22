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
