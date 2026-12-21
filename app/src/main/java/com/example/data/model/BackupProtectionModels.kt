package com.example.data.model

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class TitleSecurityMode(
    val key: String,
    val label: String,
    val shortLabel: String,
    val clauseSummary: String
) {
    HOLD_TITLE_UNTIL_PAYOFF(
        key = "HOLD_TITLE_UNTIL_PAYOFF",
        label = "Seller Holds Title Until Payoff",
        shortLabel = "Title Held Until Payoff",
        clauseSummary = "Seller retains physical title as a purchase-money security interest until final installment payoff; Buyer receives possession and signed promissory schedule."
    ),
    TRANSFER_WITH_GUARANTOR_RESERVE(
        key = "TRANSFER_WITH_GUARANTOR_RESERVE",
        label = "Transfer Title + Backup Guarantor / Reserve",
        shortLabel = "Title + Guarantor / Reserve",
        clauseSummary = "Title transfers at closing backed by a named co-signer/guarantor attestation and/or mutually agreed refundable security buffer at a neutral branch."
    )
}

enum class ProtectionGrade(
    val label: String
) {
    NEEDS_SAFEGUARDS("Needs Safeguards"),
    STANDARD("Standard Shield"),
    FULL_SHIELD("Full Anti-Scam Shield")
}

data class BackupProtectionDraft(
    val listingId: String = "",
    val downPaymentUsd: Long = 0L,
    val monthlyPaymentUsd: Long = 0L,
    val termMonths: Int = 36,
    val paymentCadence: String = "Monthly",
    val titleSecurityMode: TitleSecurityMode = TitleSecurityMode.HOLD_TITLE_UNTIL_PAYOFF,
    val guarantorName: String = "",
    val guarantorRelationship: String = "",
    val reserveBufferUsd: Long = 0L,
    val cureGraceDays: Int = 7,
    val voluntaryReturnWindowDays: Int = 14,
    val requireSellerTitleAndVinCheck: Boolean = true,
    val requireBuyerIdAndInsuranceCheck: Boolean = true,
    val requireSafeBankOrPoliceMeetup: Boolean = true,
    val buyerEscrowDepositReady: Boolean = false,
    val customNote: String = ""
) {
    val isZeroDownOrPayLater: Boolean
        get() = downPaymentUsd == 0L || monthlyPaymentUsd > 0L
}

data class EscrowDepositStep(
    val label: String,
    val isCompleted: Boolean,
    val isCurrent: Boolean
)

data class EscrowDepositTrackerState(
    val stageLabel: String,
    val statusDetail: String,
    val progressFraction: Float,
    val completedStages: Int,
    val totalStages: Int,
    val isActivePulsing: Boolean,
    val isCompleted: Boolean,
    val depositAmountUsd: Long,
    val reserveAmountUsd: Long,
    val buyerDepositReady: Boolean,
    val steps: List<EscrowDepositStep>
)

data class ScamRiskAssessment(
    val protectionScore: Int,
    val grade: ProtectionGrade,
    val redFlags: List<String>,
    val activeShields: List<String>
) {
    val hasCriticalRedFlags: Boolean
        get() = redFlags.isNotEmpty() && protectionScore < 65
}

data class BackupProtectionDocument(
    val agreementCode: String,
    val vehicleTitle: String,
    val vin: String?,
    val vehiclePriceUsd: Long,
    val downPaymentUsd: Long,
    val monthlyPaymentUsd: Long,
    val termMonths: Int,
    val paymentCadence: String,
    val buyerName: String,
    val sellerName: String,
    val sellerVerified: Boolean,
    val titleSecurityMode: TitleSecurityMode,
    val guarantorSummary: String,
    val reserveBufferUsd: Long,
    val cureGraceDays: Int,
    val voluntaryReturnWindowDays: Int,
    val protectionScore: Int,
    val gradeLabel: String,
    val activeShields: List<String>,
    val remainingWarnings: List<String>,
    val clauses: List<String>,
    val issuedLabel: String
)

object BackupProtectionEngine {

    val CURE_GRACE_DAY_OPTIONS = listOf(3, 5, 7, 14)
    val RETURN_WINDOW_DAY_OPTIONS = listOf(7, 14, 30)
    val RESERVE_BUFFER_OPTIONS = listOf(0L, 500L, 1000L, 1500L)
    val PAYMENT_CADENCE_OPTIONS = listOf("Weekly", "Every 2 Weeks", "Monthly")

    fun defaultDraftForListing(
        listing: CarListing?,
        downPaymentUsd: Long = if (listing?.allowZeroDepositPlan == true) 0L else ((listing?.price ?: 0L) * 0.10).toLong(),
        monthlyPaymentUsd: Long = if (listing != null && listing.price > 0L) {
            LoanLeaseCalculator.calculate(
                vehiclePrice = listing.price,
                mode = FinancingMode.LOAN,
                downPaymentPercent = if (listing.allowZeroDepositPlan) 0 else 10,
                interestRatePercent = if (listing.allowZeroDepositPlan) 0.0 else 6.5,
                termMonths = 36
            ).monthlyPayment
        } else 0L,
        termMonths: Int = 36,
        paymentCadence: String = listing?.installmentCadences?.firstOrNull() ?: "Monthly"
    ): BackupProtectionDraft {
        return BackupProtectionDraft(
            listingId = listing?.id.orEmpty(),
            downPaymentUsd = downPaymentUsd.coerceAtLeast(0L),
            monthlyPaymentUsd = monthlyPaymentUsd.coerceAtLeast(0L),
            termMonths = termMonths.coerceIn(1, 84),
            paymentCadence = paymentCadence.takeIf { it in PAYMENT_CADENCE_OPTIONS } ?: "Monthly",
            titleSecurityMode = TitleSecurityMode.HOLD_TITLE_UNTIL_PAYOFF,
            reserveBufferUsd = if (downPaymentUsd == 0L) 500L else 0L,
            cureGraceDays = 7,
            voluntaryReturnWindowDays = 14,
            requireSellerTitleAndVinCheck = true,
            requireBuyerIdAndInsuranceCheck = true,
            requireSafeBankOrPoliceMeetup = true
        )
    }

    fun assessProtection(
        listing: CarListing?,
        isSellerVerified: Boolean,
        draft: BackupProtectionDraft
    ): ScamRiskAssessment {
        val redFlags = mutableListOf<String>()
        val shields = mutableListOf<String>()
        var score = 0

        // 1. Seller Identity & VIN Transparency (max 25 pts)
        val hasValidVin = !listing?.vin.isNullOrBlank()
        if (isSellerVerified || listing?.sellerVerified == true) {
            score += 15
            shields.add("Verified Seller Identity Badge confirmed on account.")
        } else {
            redFlags.add("Seller ID badge is not verified yet — confirm driver's license at bank meetup.")
        }
        if (hasValidVin) {
            score += 10
            shields.add("17-character VIN (${listing?.vin}) matched for title & recall audit.")
        } else {
            redFlags.add("Missing 17-character VIN — inspect windshield VIN against physical title before signing.")
        }

        // 2. Mutual Physical Verification Gates (max 30 pts)
        if (draft.requireSellerTitleAndVinCheck) {
            score += 12
            shields.add("Seller must present clean physical title matching ID & dashboard VIN.")
        } else {
            redFlags.add("Seller title-in-hand & VIN inspection gate is turned off.")
        }
        if (draft.requireBuyerIdAndInsuranceCheck) {
            score += 10
            shields.add("Buyer presents valid driver's license & active auto liability policy card.")
        } else {
            redFlags.add("Buyer ID & insurance verification gate is turned off.")
        }
        if (draft.requireSafeBankOrPoliceMeetup) {
            score += 8
            shields.add("Meetup locked to a public bank branch or police safe-exchange zone (no advance wire/gift cards).")
        } else {
            redFlags.add("Public bank/police meetup lock disabled — never send advance deposits remotely.")
        }

        // 3. Title Security & Zero-Down / Pay-Later Collateral Backup (max 25 pts)
        when (draft.titleSecurityMode) {
            TitleSecurityMode.HOLD_TITLE_UNTIL_PAYOFF -> {
                score += 25
                shields.add("Title Held Until Payoff: Seller retains physical title until final scheduled installment settles.")
            }
            TitleSecurityMode.TRANSFER_WITH_GUARANTOR_RESERVE -> {
                val hasGuarantor = draft.guarantorName.trim().length >= 2
                val hasReserve = draft.reserveBufferUsd >= 500L
                if (hasGuarantor && hasReserve) {
                    score += 25
                    shields.add("Named backup guarantor (${draft.guarantorName.trim()}) + ${usd(draft.reserveBufferUsd)} neutral reserve buffer.")
                } else if (hasGuarantor) {
                    score += 20
                    shields.add("Named backup guarantor (${draft.guarantorName.trim()}) backs pay-later installments.")
                } else if (hasReserve) {
                    score += 18
                    shields.add("${usd(draft.reserveBufferUsd)} refundable security buffer backs title-transfer closing.")
                } else {
                    score += 5
                    redFlags.add("Title transfers at closing with $0 down and no backup guarantor or security reserve.")
                }
            }
        }

        // 4. Missed-Payment Cure Grace & Voluntary Return Clause (max 20 pts)
        if (draft.cureGraceDays in 3..14) {
            score += 10
            shields.add("${draft.cureGraceDays}-day written missed-payment cure grace window before default action.")
        } else {
            redFlags.add("No missed-payment cure grace window configured.")
        }
        if (draft.voluntaryReturnWindowDays >= 7) {
            score += 10
            shields.add("${draft.voluntaryReturnWindowDays}-day mutual voluntary return / unwind clause prevents hostile disputes.")
        } else {
            redFlags.add("No voluntary return / unwind window selected for early hardship.")
        }

        val clampedScore = score.coerceIn(0, 100)
        val grade = when {
            clampedScore >= 85 && redFlags.isEmpty() -> ProtectionGrade.FULL_SHIELD
            clampedScore >= 65 -> ProtectionGrade.STANDARD
            else -> ProtectionGrade.NEEDS_SAFEGUARDS
        }

        return ScamRiskAssessment(
            protectionScore = clampedScore,
            grade = grade,
            redFlags = redFlags,
            activeShields = shields
        )
    }

    fun buildDocument(
        listing: CarListing?,
        isSellerVerified: Boolean,
        buyerName: String,
        sellerName: String,
        draft: BackupProtectionDraft,
        assessment: ScamRiskAssessment,
        nowMillis: Long = System.currentTimeMillis()
    ): BackupProtectionDocument {
        val rawTitle = listing?.title ?: "Vehicle Listing"
        val year = listing?.year ?: 0L
        val vehicleTitle = if (year > 0L && !rawTitle.startsWith(year.toString())) {
            "$year $rawTitle".trim()
        } else {
            rawTitle
        }
        val idTag = (listing?.id.orEmpty())
            .filter { it.isLetterOrDigit() }
            .uppercase(Locale.US)
            .take(5)
            .ifEmpty { "CAR" }
        val suffix = (nowMillis.coerceAtLeast(0L) % 100_000L).toString().padStart(5, '0')
        val code = "LLC-BPP-$idTag-$suffix"
        val fmt = SimpleDateFormat("MMM d, yyyy h:mm a", Locale.US)

        val guarantorText = if (draft.titleSecurityMode == TitleSecurityMode.TRANSFER_WITH_GUARANTOR_RESERVE) {
            val name = draft.guarantorName.trim().ifEmpty { "Not Named" }
            val rel = draft.guarantorRelationship.trim().takeIf { it.isNotEmpty() }?.let { " ($it)" } ?: ""
            "$name$rel"
        } else {
            "N/A — Seller Holds Title Until Payoff"
        }

        val clauses = buildList {
            add("1. Anti-Scam No-Advance-Wire Rule: Zero funds are wired or sent via gift cards/P2P before face-to-face VIN & title verification.")
            add("2. Title Security (${draft.titleSecurityMode.shortLabel}): ${draft.titleSecurityMode.clauseSummary}")
            add("3. Missed-Payment Cure Grace (${draft.cureGraceDays} Days): If Buyer misses a ${draft.paymentCadence.lowercase(Locale.US)} installment, Seller provides written notice and a ${draft.cureGraceDays}-day cure period prior to default.")
            add("4. Voluntary Return & Unwind (${draft.voluntaryReturnWindowDays} Days): Within the first ${draft.voluntaryReturnWindowDays} days (or upon written mutual hardship notice), Buyer may voluntarily surrender the vehicle in good condition to settle remaining principal cleanly.")
            if (draft.customNote.isNotBlank()) {
                add("5. Mutual Custom Rider: ${draft.customNote.trim()}")
            }
        }

        return BackupProtectionDocument(
            agreementCode = code,
            vehicleTitle = vehicleTitle,
            vin = listing?.vin?.takeIf { it.isNotBlank() },
            vehiclePriceUsd = listing?.price ?: 0L,
            downPaymentUsd = draft.downPaymentUsd,
            monthlyPaymentUsd = draft.monthlyPaymentUsd,
            termMonths = draft.termMonths,
            paymentCadence = draft.paymentCadence,
            buyerName = buyerName.ifBlank { "Buyer" },
            sellerName = sellerName.ifBlank { listing?.sellerName ?: "Seller" },
            sellerVerified = isSellerVerified || (listing?.sellerVerified == true),
            titleSecurityMode = draft.titleSecurityMode,
            guarantorSummary = guarantorText,
            reserveBufferUsd = draft.reserveBufferUsd,
            cureGraceDays = draft.cureGraceDays,
            voluntaryReturnWindowDays = draft.voluntaryReturnWindowDays,
            protectionScore = assessment.protectionScore,
            gradeLabel = assessment.grade.label,
            activeShields = assessment.activeShields,
            remainingWarnings = assessment.redFlags,
            clauses = clauses,
            issuedLabel = fmt.format(Date(nowMillis))
        )
    }

    fun formatChatSummary(
        vehicleTitle: String,
        draft: BackupProtectionDraft,
        assessment: ScamRiskAssessment
    ): String {
        val depositStr = if (draft.downPaymentUsd == 0L) "$0 down" else "${usd(draft.downPaymentUsd)} down"
        val monthlyStr = if (draft.monthlyPaymentUsd > 0L) " · ~${usd(draft.monthlyPaymentUsd)}/mo x ${draft.termMonths}m (${draft.paymentCadence})" else ""
        val backupDetail = when (draft.titleSecurityMode) {
            TitleSecurityMode.HOLD_TITLE_UNTIL_PAYOFF -> "Seller holds title until payoff"
            TitleSecurityMode.TRANSFER_WITH_GUARANTOR_RESERVE -> buildString {
                append("Title transfer w/ backup")
                if (draft.guarantorName.isNotBlank()) append(" (${draft.guarantorName.trim()})")
                if (draft.reserveBufferUsd > 0L) append(" + ${usd(draft.reserveBufferUsd)} reserve")
            }
        }
        return "Backup Protection Plan for $vehicleTitle (${assessment.grade.label} ${assessment.protectionScore}/100): $depositStr$monthlyStr · $backupDetail · ${draft.cureGraceDays}d cure grace · ${draft.voluntaryReturnWindowDays}d voluntary return · Public bank/police meetup & ID/VIN check."
            .take(500)
    }

    fun computeEscrowDepositProgress(
        listing: CarListing?,
        draft: BackupProtectionDraft,
        saleConfirmation: VehicleSaleConfirmation?
    ): EscrowDepositTrackerState {
        val isCancelled = saleConfirmation?.status == "cancelled"
        val isDualConfirmed = SaleConfirmationHelpers.isCompleted(saleConfirmation)

        val termsConfigured = isDualConfirmed ||
            draft.titleSecurityMode == TitleSecurityMode.HOLD_TITLE_UNTIL_PAYOFF ||
            draft.guarantorName.trim().length >= 2 ||
            draft.reserveBufferUsd > 0L ||
            draft.downPaymentUsd > 0L

        val checksEnabled = isDualConfirmed || (
            draft.requireSellerTitleAndVinCheck &&
                draft.requireBuyerIdAndInsuranceCheck &&
                draft.requireSafeBankOrPoliceMeetup
            )

        val buyerConfirmedActive = !isCancelled && saleConfirmation?.buyerConfirmed == true
        val depositReady = isDualConfirmed || draft.buyerEscrowDepositReady || buyerConfirmedActive

        val completedFlags = listOf(termsConfigured, checksEnabled, depositReady, isDualConfirmed)
        val completedCount = completedFlags.count { it }
        val totalStages = 4
        val progressFraction = (completedCount.toFloat() / totalStages.toFloat()).coerceIn(0f, 1f)
        val firstIncompleteIndex = completedFlags.indexOfFirst { !it }

        val stepLabels = listOf(
            "Terms Set",
            "ID & VIN",
            "Deposit Ready",
            "Dual Confirm"
        )
        val steps = stepLabels.mapIndexed { index, label ->
            EscrowDepositStep(
                label = label,
                isCompleted = completedFlags[index],
                isCurrent = !isDualConfirmed && index == firstIncompleteIndex
            )
        }

        val depositAmountUsd = draft.downPaymentUsd.coerceAtLeast(0L)
        val reserveAmountUsd = draft.reserveBufferUsd.coerceAtLeast(0L)
        val agreedAmount = saleConfirmation?.agreedPriceUsd ?: listing?.price ?: 0L
        val depositSummary = buildString {
            append(if (depositAmountUsd == 0L) "Down: $0" else "Down: ${usd(depositAmountUsd)}")
            if (reserveAmountUsd > 0L) append(" · Reserve: ${usd(reserveAmountUsd)}")
            if (agreedAmount > 0L && depositAmountUsd == 0L && reserveAmountUsd == 0L) {
                append(" · Agreed: ${usd(agreedAmount)}")
            }
        }

        val (stageLabel, statusDetail) = when {
            isDualConfirmed -> {
                "Pre-Signing Confirmed" to "$depositSummary · Both parties confirmed for bank/branch closing."
            }
            !termsConfigured -> {
                "Configure Reserve & Backup" to "Select title hold, guarantor, or refundable reserve buffer before closing."
            }
            !checksEnabled -> {
                "Verify ID, VIN & Meetup" to "$depositSummary · Enable title/VIN, ID, and safe bank meetup gates."
            }
            !depositReady -> {
                "Awaiting Deposit Readiness" to "$depositSummary · Confirm funds/reserve ready for in-person inspection."
            }
            saleConfirmation != null && !isCancelled && saleConfirmation.status == "pending_seller" -> {
                "Waiting Seller Sign-Off" to "$depositSummary · Buyer ready; waiting for seller final confirmation."
            }
            saleConfirmation != null && !isCancelled && saleConfirmation.status == "pending_buyer" -> {
                "Waiting Buyer Sign-Off" to "$depositSummary · Seller ready; confirm agreed price & terms to seal."
            }
            else -> {
                "Ready for Dual Confirm" to "$depositSummary · Tap Confirm Sale below once VIN & title match."
            }
        }

        return EscrowDepositTrackerState(
            stageLabel = stageLabel,
            statusDetail = statusDetail,
            progressFraction = progressFraction,
            completedStages = completedCount,
            totalStages = totalStages,
            isActivePulsing = !isDualConfirmed,
            isCompleted = isDualConfirmed,
            depositAmountUsd = depositAmountUsd,
            reserveAmountUsd = reserveAmountUsd,
            buyerDepositReady = depositReady,
            steps = steps
        )
    }

    private fun usd(amount: Long): String =
        NumberFormat.getCurrencyInstance(Locale.US).apply {
            maximumFractionDigits = 0
        }.format(amount)
}
