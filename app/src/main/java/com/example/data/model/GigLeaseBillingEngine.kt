package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

enum class BillingPaymentChannel(val key: String, val label: String) {
    EXTERNAL_ACH("EXTERNAL_ACH", "External Bank / ACH Ref"),
    CASH("CASH", "Cash at Hub"),
    CASHIER_CHECK("CASHIER_CHECK", "Cashier's Check"),
    DEBIT_CARD("DEBIT_CARD", "External Debit / Card");

    companion object {
        fun fromKey(raw: String?): BillingPaymentChannel =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: EXTERNAL_ACH
    }
}

enum class AchExceptionDecision(val key: String, val label: String) {
    RETURN("RETURN", "Return (Roll to Next Bill)"),
    PAY("PAY", "Pay (Approve Before Cutoff)");

    companion object {
        fun fromKey(raw: String?): AchExceptionDecision =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: RETURN
    }
}

enum class AchExceptionStatus(val key: String, val label: String) {
    FLAGGED("FLAGGED", "Action Needed Before Cutoff"),
    DECISION_SAVED("DECISION_SAVED", "Pay Decision Saved"),
    ROLLED_TO_NEXT_BILL("ROLLED_TO_NEXT_BILL", "Returned · Rolled to Next Bill");

    companion object {
        fun fromKey(raw: String?): AchExceptionStatus =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: FLAGGED
    }
}

enum class PaperMailScope(val key: String, val label: String) {
    BILLS("BILLS", "Paper Bills"),
    LEGAL("LEGAL", "Legal Notices"),
    BOTH("BOTH", "Bills & Legal Docs");

    companion object {
        fun fromKey(raw: String?): PaperMailScope =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: BOTH
    }
}

enum class PaperMailStatus(val key: String, val label: String) {
    NOT_REQUESTED("NOT_REQUESTED", "Not Requested"),
    QUEUED("QUEUED", "Queued for Print & Mail"),
    MAILED("MAILED", "Mailed via USPS"),
    DELIVERED("DELIVERED", "Delivered");

    fun nextSimulatedStatus(): PaperMailStatus = when (this) {
        NOT_REQUESTED -> QUEUED
        QUEUED -> MAILED
        MAILED -> DELIVERED
        DELIVERED -> QUEUED
    }

    fun stepIndex(): Int = when (this) {
        NOT_REQUESTED -> 0
        QUEUED -> 1
        MAILED -> 2
        DELIVERED -> 3
    }

    companion object {
        fun fromKey(raw: String?): PaperMailStatus =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: NOT_REQUESTED
    }
}

data class BillingReminderConfig(
    val dailyAchCutoffEnabled: Boolean = true,
    val dueDateReminderEnabled: Boolean = true,
    val cutoffReminderHour: Int = 12,
    val cutoffReminderMinute: Int = 0
)

enum class BillItemVisualStatus(val label: String) {
    PAID_IN_FULL("Paid in Full"),
    SHORTFALL_ROLLED_OVER("Shortfall Rolled Over"),
    PENDING_ACH_CUTOFF("Pending ACH Cutoff")
}

data class StatementPeriodOption(
    val key: String,
    val label: String,
    val subtitle: String
)

data class MailingTrackingRecord(
    val trackingRef: String,
    val scopeLabel: String,
    val statusLabel: String,
    val recipientAddress: String,
    val updatedIso: String,
    val channelNote: String
)

data class UspsTrackingMilestoneEvent(
    val status: PaperMailStatus,
    val title: String,
    val detail: String,
    val facilityLabel: String,
    val dayOffsetLabel: String,
    val postmarkTimestamp: String,
    val sortingFacilityNote: String,
    val processingCode: String,
    val isCompleted: Boolean,
    val isCurrent: Boolean
)

/**
 * Masked bank exception entry used to track external bank Return-vs-Pay decisions
 * prior to the daily ACH return cutoff time. Stores ONLY an institution label and
 * optional 4-digit suffix — never raw routing or full bank account numbers.
 */
@Keep
@IgnoreExtraProperties
data class AchExceptionItem(
    val itemId: String = "",
    val institutionLabel: String = "",
    val accountLast4: String = "",
    val amountUsd: Long = 0L,
    val cutoffWindowLabel: String = GigLeaseBillingEngine.DEFAULT_ACH_CUTOFF_LABEL,
    val decision: String = AchExceptionDecision.RETURN.key,
    val overdraftFeeAccepted: Boolean = false,
    val rolledToNextBillUsd: Long = 0L,
    val status: String = AchExceptionStatus.FLAGGED.key,
    val reasonLabel: String = "Insufficient funds flagged by bank",
    val updatedAtMillis: Long = 0L
)

data class BillLedgerSummary(
    val basePeriodDueUsd: Long,
    val carriedShortfallUsd: Long,
    val currentBillDueUsd: Long,
    val nextDueBillUsd: Long,
    val nextDueDateLabel: String
)

data class FlexiblePaymentSubmission(
    val amountUsd: Long,
    val daysCovered: Int,
    val channel: BillingPaymentChannel,
    val declareInsufficientFunds: Boolean,
    val institutionLabel: String,
    val bankLast4: String,
    val referenceNote: String
)

data class FlexiblePaymentOutcome(
    val newLog: GigLeasePaymentLog,
    val updatedLogs: List<GigLeasePaymentLog>,
    val updatedCarriedShortfallUsd: Long,
    val shortfallAddedUsd: Long,
    val lastShortfallNote: String,
    val insufficientFundsDeclaredAtIso: String,
    val bankInstitutionLabel: String,
    val bankAccountLast4: String,
    val updatedAchExceptionItems: List<AchExceptionItem>
)

data class DueAtPickupDeferralRequest(
    val payTodayUsd: Long,
    val firstDueOffsetDays: Int,
    val reasonNote: String = "",
    val channel: BillingPaymentChannel = BillingPaymentChannel.EXTERNAL_ACH
)

data class DueAtPickupDeferralPreview(
    val paidTodayUsd: Long,
    val deferredAmountUsd: Long,
    val firstDueOffsetDays: Int,
    val newFirstDueDateIso: String,
    val projectedCarriedShortfallUsd: Long,
    val projectedNextCycleTotalUsd: Long
)

data class DueAtPickupDeferralOutcome(
    val newLog: GigLeasePaymentLog,
    val updatedLogs: List<GigLeasePaymentLog>,
    val updatedCarriedShortfallUsd: Long,
    val deferredAmountUsd: Long,
    val paidTodayUsd: Long,
    val pickupSettlementConfirmed: Boolean,
    val firstDueDateOffsetDays: Int,
    val firstDueDateIso: String,
    val pickupScheduleNote: String,
    val lastShortfallNote: String,
    val insufficientFundsDeclaredAtIso: String
)

data class PaperMailPreferences(
    val paperMailEnabled: Boolean,
    val scope: PaperMailScope,
    val recipient: String,
    val street: String,
    val unit: String,
    val city: String,
    val stateCode: String,
    val zipCode: String,
    val status: PaperMailStatus,
    val trackingRef: String,
    val updatedIso: String
)

object GigLeaseBillingEngine {
    const val DEFAULT_ACH_CUTOFF_LABEL = "Today 2:00 PM local bank cutoff"
    const val MAX_ACH_ITEMS = 20
    const val MAX_INSTITUTION_CHARS = 48
    const val MAX_SHORTFALL_NOTE_CHARS = 180
    const val PICKUP_DEFERRAL_NOTE_PREFIX = "Due-at-pickup deferred"

    private val rawBankDigitPattern = Regex("\\b\\d{8,17}\\b")

    fun newAchItemId(): String =
        "ach_${UUID.randomUUID().toString().replace("-", "").take(12)}"

    fun newTrackingRef(): String =
        "USPS-${UUID.randomUUID().toString().replace("-", "").uppercase(Locale.US).take(8)}"

    /**
     * Rejects / collapses raw multi-digit account or 9-digit routing numbers into
     * at most a 4-digit suffix so no sensitive bank numbers are ever stored.
     */
    fun sanitizeLast4(raw: String): String {
        val digits = raw.filter(Char::isDigit)
        return if (digits.length <= 4) digits else digits.takeLast(4)
    }

    fun containsRawBankNumber(raw: String): Boolean =
        rawBankDigitPattern.containsMatchIn(raw.trim())

    fun redactRawBankDigits(raw: String): String =
        raw.trim().replace(rawBankDigitPattern) { match ->
            "****${match.value.takeLast(4)}"
        }

    fun sanitizeInstitutionLabel(raw: String): String =
        redactRawBankDigits(raw).take(MAX_INSTITUTION_CHARS)

    fun sanitizeAchItem(
        raw: AchExceptionItem,
        nowMillis: Long = System.currentTimeMillis()
    ): AchExceptionItem {
        val cleanDecision = AchExceptionDecision.fromKey(raw.decision)
        val cleanStatus = AchExceptionStatus.fromKey(raw.status)
        val safeLast4 = sanitizeLast4(raw.accountLast4)
        val safeInstitution = sanitizeInstitutionLabel(raw.institutionLabel)
            .ifBlank { "External Checking" }
        val safeAmount = raw.amountUsd.coerceIn(1L, 25_000L)
        val safeRolled = if (cleanDecision == AchExceptionDecision.PAY && raw.overdraftFeeAccepted) {
            0L
        } else {
            raw.rolledToNextBillUsd.coerceIn(0L, 25_000L)
        }
        return AchExceptionItem(
            itemId = raw.itemId.trim().ifBlank { newAchItemId() }.take(40),
            institutionLabel = safeInstitution,
            accountLast4 = safeLast4,
            amountUsd = safeAmount,
            cutoffWindowLabel = raw.cutoffWindowLabel.trim()
                .ifBlank { DEFAULT_ACH_CUTOFF_LABEL }
                .take(64),
            decision = cleanDecision.key,
            overdraftFeeAccepted = raw.overdraftFeeAccepted && cleanDecision == AchExceptionDecision.PAY,
            rolledToNextBillUsd = safeRolled,
            status = cleanStatus.key,
            reasonLabel = redactRawBankDigits(raw.reasonLabel)
                .ifBlank { "Insufficient funds flagged by bank" }
                .take(100),
            updatedAtMillis = if (raw.updatedAtMillis > 0L) raw.updatedAtMillis else nowMillis
        )
    }

    fun calculateBillSummary(application: GigLeaseApplication): BillLedgerSummary {
        val plan = application.effectivePlan()
        val baseDue = plan.firstPeriodUsd.coerceAtLeast(1L)
        val carried = application.carriedForwardShortfallUsd.coerceIn(0L, 50_000L)
        val currentDue = baseDue + carried
        val nextDueLabel = when {
            application.firstDueDateIso.isNotBlank() && application.leasePaymentLogs.isEmpty() ->
                "First due ${application.firstDueDateIso}"
            plan == GigLeasePlanType.OWNERSHIP_PAY_AS_YOU_EARN ->
                "Next cycle · Pay anytime"
            plan == GigLeasePlanType.OWNERSHIP_WEEKLY ->
                "Next due Monday"
            else ->
                "Next due weekly"
        }
        return BillLedgerSummary(
            basePeriodDueUsd = baseDue,
            carriedShortfallUsd = carried,
            currentBillDueUsd = currentDue,
            nextDueBillUsd = baseDue + carried,
            nextDueDateLabel = nextDueLabel
        )
    }

    /**
     * Applies an anytime, any-amount payment and optionally declares insufficient funds
     * to roll the remaining unpaid balance onto the next due bill.
     *
     * When the channel is EXTERNAL_ACH and insufficient funds are declared, an interactive
     * flagged ACH exception item is also recorded so the buyer can manage Return vs. Pay
     * before the bank's daily return cutoff time.
     */
    fun applyFlexiblePayment(
        application: GigLeaseApplication,
        submission: FlexiblePaymentSubmission,
        todayIso: String = GigLeasePickupPaymentEngine.todayIsoDate(),
        nowMillis: Long = System.currentTimeMillis()
    ): Result<FlexiblePaymentOutcome> {
        val cleanAmount = submission.amountUsd.coerceIn(0L, 25_000L)
        if (!submission.declareInsufficientFunds && cleanAmount <= 0L) {
            return Result.failure(IllegalArgumentException("Enter an amount greater than \$0 or declare insufficient funds."))
        }

        val summary = calculateBillSummary(application)
        val safeLast4 = sanitizeLast4(submission.bankLast4)
        val safeInstitution = sanitizeInstitutionLabel(submission.institutionLabel)
            .ifBlank { application.bankInstitutionLabel.ifBlank { "External Checking" } }

        val updatedShortfall: Long
        val shortfallAdded: Long
        val noteSuffix: String
        val effectiveDays: Int

        if (submission.declareInsufficientFunds) {
            val remaining = (summary.currentBillDueUsd - cleanAmount).coerceAtLeast(0L)
            updatedShortfall = remaining.coerceIn(0L, 50_000L)
            shortfallAdded = remaining
            effectiveDays = if (cleanAmount <= 0L) 0 else submission.daysCovered.coerceIn(0, 365)
            noteSuffix = if (remaining > 0L) {
                "Insufficient funds declared · \$$remaining rolled to next bill"
            } else {
                "Current balance covered in full"
            }
        } else {
            // Paying anytime reduces any previously carried shortfall first
            val newCarry = (summary.carriedShortfallUsd - cleanAmount).coerceAtLeast(0L)
            updatedShortfall = newCarry
            shortfallAdded = 0L
            effectiveDays = submission.daysCovered.coerceIn(1, 365)
            noteSuffix = ""
        }

        val userNote = redactRawBankDigits(submission.referenceNote)
        val combinedNote = listOfNotNull(
            userNote.takeIf { it.isNotBlank() },
            noteSuffix.takeIf { it.isNotBlank() }
        ).joinToString(" · ").take(GigLeasePickupPaymentEngine.MAX_PAYMENT_NOTE_CHARS)

        val log = GigLeasePickupPaymentEngine.sanitizePaymentLog(
            GigLeasePaymentLog(
                paymentId = GigLeasePickupPaymentEngine.newPaymentId(),
                amountUsd = cleanAmount,
                daysCovered = effectiveDays,
                paidDateIso = todayIso,
                referenceNote = combinedNote,
                createdAtMillis = nowMillis,
                paymentChannel = submission.channel.key,
                shortfallRolledUsd = shortfallAdded,
                insufficientFundsDeclared = submission.declareInsufficientFunds,
                bankRefLast4 = safeLast4
            ),
            fallbackDateIso = todayIso
        )

        val updatedAchItems = if (
            submission.declareInsufficientFunds &&
            submission.channel == BillingPaymentChannel.EXTERNAL_ACH &&
            shortfallAdded > 0L
        ) {
            val newFlag = sanitizeAchItem(
                AchExceptionItem(
                    itemId = newAchItemId(),
                    institutionLabel = safeInstitution,
                    accountLast4 = safeLast4,
                    amountUsd = shortfallAdded,
                    cutoffWindowLabel = DEFAULT_ACH_CUTOFF_LABEL,
                    decision = AchExceptionDecision.RETURN.key,
                    overdraftFeeAccepted = false,
                    rolledToNextBillUsd = shortfallAdded,
                    status = AchExceptionStatus.FLAGGED.key,
                    reasonLabel = if (cleanAmount == 0L) {
                        "Insufficient funds declared · Switch to Pay before cutoff or keep Return to roll to next bill"
                    } else {
                        "Partial \$$cleanAmount paid · \$$shortfallAdded shortfall pending cutoff decision"
                    },
                    updatedAtMillis = nowMillis
                ),
                nowMillis = nowMillis
            )
            (listOf(newFlag) + application.achExceptionItems).take(MAX_ACH_ITEMS)
        } else {
            application.achExceptionItems
        }

        val shortfallSummaryNote = if (submission.declareInsufficientFunds) {
            if (shortfallAdded > 0L) {
                "Paid \$$cleanAmount on $todayIso via ${submission.channel.label}; \$$shortfallAdded added to next due bill."
            } else {
                "Paid \$$cleanAmount on $todayIso; balance cleared."
            }
        } else {
            application.lastShortfallNote
        }.take(MAX_SHORTFALL_NOTE_CHARS)

        val declaredIso = if (submission.declareInsufficientFunds) todayIso else application.insufficientFundsDeclaredAtIso

        return Result.success(
            FlexiblePaymentOutcome(
                newLog = log,
                updatedLogs = (listOf(log) + application.leasePaymentLogs).take(GigLeasePickupPaymentEngine.MAX_PAYMENT_LOGS),
                updatedCarriedShortfallUsd = updatedShortfall,
                shortfallAddedUsd = shortfallAdded,
                lastShortfallNote = shortfallSummaryNote,
                insufficientFundsDeclaredAtIso = declaredIso,
                bankInstitutionLabel = safeInstitution,
                bankAccountLast4 = safeLast4.ifBlank { application.bankAccountLast4 },
                updatedAchExceptionItems = updatedAchItems
            )
        )
    }

    fun isDueAtPickupDeferred(application: GigLeaseApplication): Boolean {
        val inLogs = application.leasePaymentLogs.any { log ->
            log.referenceNote.contains(PICKUP_DEFERRAL_NOTE_PREFIX, ignoreCase = true)
        }
        val inNote = application.pickupScheduleNote.trim().startsWith(PICKUP_DEFERRAL_NOTE_PREFIX, ignoreCase = true)
        return inLogs || inNote
    }

    fun computeDueAtPickupDeferralPreview(
        application: GigLeaseApplication,
        payTodayUsd: Long,
        firstDueOffsetDays: Int,
        todayIso: String = GigLeasePickupPaymentEngine.todayIsoDate()
    ): DueAtPickupDeferralPreview {
        val totalDue = application.totalDueAtPickupUsd.coerceAtLeast(0L)
        val paidTodayClamped = payTodayUsd.coerceIn(0L, totalDue)
        val deferredAmount = (totalDue - paidTodayClamped).coerceAtLeast(0L)
        val cleanOffsetDays = firstDueOffsetDays.coerceIn(3, 14)

        val newFirstDueDateIso = try {
            java.time.LocalDate.parse(todayIso.trim())
                .plusDays(cleanOffsetDays.toLong())
                .toString()
        } catch (_: Exception) {
            todayIso.trim()
        }.take(16)

        val projectedCarriedShortfallUsd = (application.carriedForwardShortfallUsd.coerceAtLeast(0L) + deferredAmount)
            .coerceIn(0L, 50_000L)
        val projectedNextCycleTotalUsd = calculateBillSummary(application).basePeriodDueUsd + projectedCarriedShortfallUsd

        return DueAtPickupDeferralPreview(
            paidTodayUsd = paidTodayClamped,
            deferredAmountUsd = deferredAmount,
            firstDueOffsetDays = cleanOffsetDays,
            newFirstDueDateIso = newFirstDueDateIso,
            projectedCarriedShortfallUsd = projectedCarriedShortfallUsd,
            projectedNextCycleTotalUsd = projectedNextCycleTotalUsd
        )
    }

    fun applyDueAtPickupDeferral(
        application: GigLeaseApplication,
        request: DueAtPickupDeferralRequest,
        todayIso: String = GigLeasePickupPaymentEngine.todayIsoDate(),
        nowMillis: Long = System.currentTimeMillis()
    ): Result<DueAtPickupDeferralOutcome> {
        if (application.pickupSettlementConfirmed) {
            return Result.failure(IllegalStateException("Due-at-pickup is already marked paid."))
        }
        if (isDueAtPickupDeferred(application)) {
            return Result.failure(IllegalStateException("Due-at-pickup balance has already been deferred."))
        }

        val preview = computeDueAtPickupDeferralPreview(
            application = application,
            payTodayUsd = request.payTodayUsd,
            firstDueOffsetDays = request.firstDueOffsetDays,
            todayIso = todayIso
        )

        val sanitizedReason = redactRawBankDigits(request.reasonNote).trim()
        val referenceNote = if (preview.deferredAmountUsd > 0L) {
            buildString {
                append(PICKUP_DEFERRAL_NOTE_PREFIX)
                append(" · Paid \$${preview.paidTodayUsd}, Deferred \$${preview.deferredAmountUsd}")
                if (sanitizedReason.isNotBlank()) {
                    append(" ($sanitizedReason)")
                }
            }.take(GigLeasePickupPaymentEngine.MAX_PAYMENT_NOTE_CHARS)
        } else {
            "Due-at-pickup paid in full"
        }

        val log = GigLeasePickupPaymentEngine.sanitizePaymentLog(
            GigLeasePaymentLog(
                paymentId = GigLeasePickupPaymentEngine.newPaymentId(),
                amountUsd = preview.paidTodayUsd,
                shortfallRolledUsd = preview.deferredAmountUsd,
                insufficientFundsDeclared = preview.deferredAmountUsd > 0L,
                daysCovered = if (preview.deferredAmountUsd == 0L) 7 else 0,
                paidDateIso = todayIso,
                referenceNote = referenceNote,
                createdAtMillis = nowMillis,
                paymentChannel = request.channel.key,
                bankRefLast4 = ""
            ),
            fallbackDateIso = todayIso
        )

        val pickupSettlementConfirmed: Boolean
        val updatedCarriedShortfallUsd: Long
        val insufficientFundsDeclaredAtIso: String
        val lastShortfallNote: String
        val pickupScheduleNote: String

        if (preview.deferredAmountUsd == 0L) {
            pickupSettlementConfirmed = true
            updatedCarriedShortfallUsd = application.carriedForwardShortfallUsd.coerceIn(0L, 50_000L)
            insufficientFundsDeclaredAtIso = application.insufficientFundsDeclaredAtIso.take(16)
            lastShortfallNote = application.lastShortfallNote.take(180)
            pickupScheduleNote = "Paid in full (\$${preview.paidTodayUsd}) on $todayIso".take(160)
        } else {
            pickupSettlementConfirmed = false
            updatedCarriedShortfallUsd = preview.projectedCarriedShortfallUsd
            insufficientFundsDeclaredAtIso = todayIso.take(16)
            lastShortfallNote = "Due-at-pickup deferred: \$${preview.deferredAmountUsd} rolled to next bill (paid \$${preview.paidTodayUsd} on $todayIso); first due ${preview.newFirstDueDateIso}.".take(180)
            pickupScheduleNote = "$PICKUP_DEFERRAL_NOTE_PREFIX: \$${preview.deferredAmountUsd} rolled · due ${preview.newFirstDueDateIso}".take(160)
        }

        val updatedLogs = (listOf(log) + application.leasePaymentLogs)
            .take(GigLeasePickupPaymentEngine.MAX_PAYMENT_LOGS)

        return Result.success(
            DueAtPickupDeferralOutcome(
                newLog = log,
                updatedLogs = updatedLogs,
                updatedCarriedShortfallUsd = updatedCarriedShortfallUsd,
                deferredAmountUsd = preview.deferredAmountUsd,
                paidTodayUsd = preview.paidTodayUsd,
                pickupSettlementConfirmed = pickupSettlementConfirmed,
                firstDueDateOffsetDays = preview.firstDueOffsetDays,
                firstDueDateIso = preview.newFirstDueDateIso,
                pickupScheduleNote = pickupScheduleNote,
                lastShortfallNote = lastShortfallNote,
                insufficientFundsDeclaredAtIso = insufficientFundsDeclaredAtIso
            )
        )
    }

    /**
     * Switches a flagged ACH item's bank exception decision between RETURN (roll to next bill)
     * and PAY (approve same-day before bank cutoff, requiring overdraft-fee acknowledgment).
     */
    fun applyAchExceptionDecision(
        application: GigLeaseApplication,
        itemId: String,
        newDecision: AchExceptionDecision,
        acceptOverdraftFee: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<Pair<List<AchExceptionItem>, Long>> {
        val target = application.achExceptionItems.firstOrNull { it.itemId == itemId }
            ?: return Result.failure(IllegalArgumentException("Select a flagged ACH item first."))

        if (newDecision == AchExceptionDecision.PAY && !acceptOverdraftFee) {
            return Result.failure(
                IllegalArgumentException("Accept associated bank overdraft fees to switch decision from Return to Pay before cutoff.")
            )
        }

        val previousRolled = target.rolledToNextBillUsd.coerceAtLeast(0L)
        val newRolled = if (newDecision == AchExceptionDecision.PAY) 0L else target.amountUsd
        val newStatus = if (newDecision == AchExceptionDecision.PAY) {
            AchExceptionStatus.DECISION_SAVED
        } else {
            AchExceptionStatus.ROLLED_TO_NEXT_BILL
        }

        val updatedTarget = sanitizeAchItem(
            target.copy(
                decision = newDecision.key,
                overdraftFeeAccepted = newDecision == AchExceptionDecision.PAY && acceptOverdraftFee,
                rolledToNextBillUsd = newRolled,
                status = newStatus.key,
                updatedAtMillis = nowMillis
            ),
            nowMillis = nowMillis
        )

        val updatedList = application.achExceptionItems.map {
            if (it.itemId == itemId) updatedTarget else it
        }
        val deltaCarry = newRolled - previousRolled
        val updatedCarry = (application.carriedForwardShortfallUsd + deltaCarry).coerceIn(0L, 50_000L)
        return Result.success(updatedList to updatedCarry)
    }

    fun addManualFlaggedAchItem(
        application: GigLeaseApplication,
        institutionLabel: String,
        accountLast4: String,
        amountUsd: Long,
        cutoffLabel: String = DEFAULT_ACH_CUTOFF_LABEL,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<Pair<List<AchExceptionItem>, Long>> {
        if (amountUsd <= 0L) {
            return Result.failure(IllegalArgumentException("Enter the flagged ACH item amount (> \$0)."))
        }
        val item = sanitizeAchItem(
            AchExceptionItem(
                itemId = newAchItemId(),
                institutionLabel = institutionLabel,
                accountLast4 = accountLast4,
                amountUsd = amountUsd,
                cutoffWindowLabel = cutoffLabel,
                decision = AchExceptionDecision.RETURN.key,
                overdraftFeeAccepted = false,
                rolledToNextBillUsd = amountUsd,
                status = AchExceptionStatus.FLAGGED.key,
                reasonLabel = "Flagged insufficient-funds ACH item · Choose Return or Pay before cutoff",
                updatedAtMillis = nowMillis
            ),
            nowMillis = nowMillis
        )
        val updatedList = (listOf(item) + application.achExceptionItems).take(MAX_ACH_ITEMS)
        val updatedCarry = (application.carriedForwardShortfallUsd + item.amountUsd).coerceIn(0L, 50_000L)
        return Result.success(updatedList to updatedCarry)
    }

    fun defaultPaperMailPreferences(application: GigLeaseApplication): PaperMailPreferences {
        return PaperMailPreferences(
            paperMailEnabled = application.paperMailEnabled,
            scope = PaperMailScope.fromKey(application.paperMailScope),
            recipient = application.paperMailRecipient.ifBlank { "Authorized Driver" },
            street = application.paperMailStreet.ifBlank { application.streetAddress },
            unit = application.paperMailUnit,
            city = application.paperMailCity.ifBlank { application.city },
            stateCode = GigLeaseEngine.normalizeStateCode(
                application.paperMailState.ifBlank { application.stateCode }
            ),
            zipCode = application.paperMailZip.ifBlank { application.zipCode }.filter(Char::isDigit).take(10),
            status = PaperMailStatus.fromKey(application.paperMailStatus),
            trackingRef = application.paperMailTrackingRef,
            updatedIso = application.paperMailUpdatedIso
        )
    }

    fun sanitizePaperMailPreferences(
        prefs: PaperMailPreferences,
        todayIso: String = GigLeasePickupPaymentEngine.todayIsoDate()
    ): PaperMailPreferences {
        val normalizedStatus = if (!prefs.paperMailEnabled && prefs.status == PaperMailStatus.NOT_REQUESTED) {
            PaperMailStatus.NOT_REQUESTED
        } else {
            prefs.status
        }
        val tracking = if (normalizedStatus != PaperMailStatus.NOT_REQUESTED) {
            prefs.trackingRef.trim().ifBlank { newTrackingRef() }.take(32)
        } else {
            prefs.trackingRef.trim().take(32)
        }
        return PaperMailPreferences(
            paperMailEnabled = prefs.paperMailEnabled,
            scope = prefs.scope,
            recipient = redactRawBankDigits(prefs.recipient).take(80),
            street = redactRawBankDigits(prefs.street).take(120),
            unit = redactRawBankDigits(prefs.unit).take(40),
            city = redactRawBankDigits(prefs.city).take(80),
            stateCode = GigLeaseEngine.normalizeStateCode(prefs.stateCode),
            zipCode = prefs.zipCode.filter(Char::isDigit).take(10),
            status = normalizedStatus,
            trackingRef = tracking,
            updatedIso = prefs.updatedIso.trim().ifBlank { todayIso }.take(20)
        )
    }

    fun validatePaperMailForDispatch(prefs: PaperMailPreferences): String? = when {
        prefs.recipient.trim().length < 2 -> "Enter recipient name for mailed bills and legal notices."
        prefs.street.trim().length < 4 -> "Enter a valid street address."
        prefs.city.trim().length < 2 -> "Enter city."
        prefs.stateCode.trim().length != 2 -> "Enter a 2-letter state code."
        prefs.zipCode.filter(Char::isDigit).length != 5 -> "Enter a 5-digit ZIP code."
        else -> null
    }

    fun resolveAchItemVisualStatus(item: AchExceptionItem): BillItemVisualStatus {
        return when (AchExceptionStatus.fromKey(item.status)) {
            AchExceptionStatus.FLAGGED -> BillItemVisualStatus.PENDING_ACH_CUTOFF
            AchExceptionStatus.DECISION_SAVED ->
                if (AchExceptionDecision.fromKey(item.decision) == AchExceptionDecision.PAY) {
                    BillItemVisualStatus.PAID_IN_FULL
                } else {
                    BillItemVisualStatus.SHORTFALL_ROLLED_OVER
                }
            AchExceptionStatus.ROLLED_TO_NEXT_BILL -> BillItemVisualStatus.SHORTFALL_ROLLED_OVER
        }
    }

    fun resolveBillItemStatus(
        entry: GigLeasePaymentLog,
        achExceptionItems: List<AchExceptionItem>
    ): BillItemVisualStatus {
        val isExternalAch = BillingPaymentChannel.fromKey(entry.paymentChannel) == BillingPaymentChannel.EXTERNAL_ACH
        val hasShortfall = entry.insufficientFundsDeclared || entry.shortfallRolledUsd > 0L

        if (isExternalAch && hasShortfall) {
            val matchedAch = achExceptionItems.firstOrNull { ach ->
                val sameLast4 = entry.bankRefLast4.isBlank() ||
                    ach.accountLast4.isBlank() ||
                    ach.accountLast4 == entry.bankRefLast4
                val sameAmount = entry.shortfallRolledUsd > 0L && ach.amountUsd == entry.shortfallRolledUsd
                sameLast4 && sameAmount
            } ?: achExceptionItems.firstOrNull { ach ->
                entry.bankRefLast4.isNotBlank() && ach.accountLast4 == entry.bankRefLast4
            }
            if (matchedAch != null) {
                return resolveAchItemVisualStatus(matchedAch)
            }
            return BillItemVisualStatus.SHORTFALL_ROLLED_OVER
        }

        return if (hasShortfall) {
            BillItemVisualStatus.SHORTFALL_ROLLED_OVER
        } else {
            BillItemVisualStatus.PAID_IN_FULL
        }
    }

    fun formatStatementMonthLabel(monthKey: String): String {
        val clean = monthKey.trim()
        if (clean.equals("ALL", ignoreCase = true) || clean.isBlank()) {
            return "Full Statement History"
        }
        val match = Regex("^(\\d{4})-(\\d{2})$").matchEntire(clean) ?: return clean
        val year = match.groupValues[1]
        val monthIdx = match.groupValues[2].toIntOrNull() ?: return clean
        val monthName = when (monthIdx) {
            1 -> "January"
            2 -> "February"
            3 -> "March"
            4 -> "April"
            5 -> "May"
            6 -> "June"
            7 -> "July"
            8 -> "August"
            9 -> "September"
            10 -> "October"
            11 -> "November"
            12 -> "December"
            else -> return clean
        }
        return "$monthName $year"
    }

    fun availableStatementPeriods(
        application: GigLeaseApplication,
        todayIso: String = GigLeasePickupPaymentEngine.todayIsoDate()
    ): List<StatementPeriodOption> {
        val currentMonthKey = todayIso.take(7).takeIf { Regex("^\\d{4}-\\d{2}$").matches(it) } ?: "2026-12"
        val monthKeys = linkedSetOf<String>()
        application.leasePaymentLogs.forEach { log ->
            val key = log.paidDateIso.trim().take(7)
            if (Regex("^\\d{4}-\\d{2}$").matches(key)) {
                monthKeys.add(key)
            }
        }
        val shortfallMonth = application.insufficientFundsDeclaredAtIso.trim().take(7)
        if (Regex("^\\d{4}-\\d{2}$").matches(shortfallMonth)) {
            monthKeys.add(shortfallMonth)
        }
        val mailMonth = application.paperMailUpdatedIso.trim().take(7)
        if (Regex("^\\d{4}-\\d{2}$").matches(mailMonth)) {
            monthKeys.add(mailMonth)
        }
        monthKeys.add(currentMonthKey)

        val sortedMonths = monthKeys.sortedDescending()
        val monthOptions = sortedMonths.map { key ->
            val count = application.leasePaymentLogs.count { it.paidDateIso.trim().startsWith(key) }
            StatementPeriodOption(
                key = key,
                label = formatStatementMonthLabel(key),
                subtitle = "$count ${if (count == 1) "entry" else "entries"}"
            )
        }
        return monthOptions + StatementPeriodOption(
            key = "ALL",
            label = "All Months",
            subtitle = "${application.leasePaymentLogs.size} total"
        )
    }

    fun filterLogsForStatementPeriod(
        logs: List<GigLeasePaymentLog>,
        periodKey: String
    ): List<GigLeasePaymentLog> {
        val clean = periodKey.trim()
        if (clean.isBlank() || clean.equals("ALL", ignoreCase = true)) {
            return logs
        }
        return logs.filter { it.paidDateIso.trim().startsWith(clean) }
    }

    fun buildMailingTrackingRecords(
        application: GigLeaseApplication,
        mailPrefs: PaperMailPreferences = defaultPaperMailPreferences(application)
    ): List<MailingTrackingRecord> {
        val addressLine1 = listOf(mailPrefs.street.trim(), mailPrefs.unit.trim())
            .filter { it.isNotBlank() }
            .joinToString(", ")
        val addressLine2 = listOfNotNull(
            mailPrefs.city.trim().takeIf { it.isNotBlank() },
            listOf(mailPrefs.stateCode.trim(), mailPrefs.zipCode.trim())
                .filter { it.isNotBlank() }
                .joinToString(" ")
                .takeIf { it.isNotBlank() }
        ).joinToString(", ")
        val fullAddress = listOf(mailPrefs.recipient.trim(), addressLine1, addressLine2)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
            .ifBlank { "Mailing address not entered" }

        val records = mutableListOf<MailingTrackingRecord>()
        val hasTrackedMail = mailPrefs.paperMailEnabled ||
            mailPrefs.trackingRef.isNotBlank() ||
            mailPrefs.status != PaperMailStatus.NOT_REQUESTED

        if (hasTrackedMail) {
            val activeRef = mailPrefs.trackingRef.ifBlank { "PENDING-ASSIGNMENT" }
            val updatedDate = mailPrefs.updatedIso.ifBlank { "Current Cycle" }
            val activeNote = when (mailPrefs.status) {
                PaperMailStatus.QUEUED -> "USPS First-Class print & mail queued"
                PaperMailStatus.MAILED -> "Dispatched via USPS First-Class Mail"
                PaperMailStatus.DELIVERED -> "Confirmed delivered to recipient address"
                PaperMailStatus.NOT_REQUESTED -> "Paper mail preference saved locally"
            }
            records += MailingTrackingRecord(
                trackingRef = activeRef,
                scopeLabel = mailPrefs.scope.label,
                statusLabel = mailPrefs.status.label,
                recipientAddress = fullAddress,
                updatedIso = updatedDate,
                channelNote = activeNote
            )
            if (mailPrefs.status == PaperMailStatus.MAILED || mailPrefs.status == PaperMailStatus.DELIVERED) {
                records += MailingTrackingRecord(
                    trackingRef = activeRef,
                    scopeLabel = mailPrefs.scope.label,
                    statusLabel = PaperMailStatus.QUEUED.label,
                    recipientAddress = fullAddress,
                    updatedIso = updatedDate,
                    channelNote = "Print packet generated and staged for USPS handoff"
                )
            }
        } else {
            records += MailingTrackingRecord(
                trackingRef = "LOCAL-PDF-ONLY",
                scopeLabel = mailPrefs.scope.label,
                statusLabel = PaperMailStatus.NOT_REQUESTED.label,
                recipientAddress = fullAddress,
                updatedIso = mailPrefs.updatedIso.ifBlank { "Current Cycle" },
                channelNote = "Digital PDF statements enabled; USPS paper dispatch not requested"
            )
        }

        if (application.insufficientFundsDeclaredAtIso.isNotBlank() && application.lastShortfallNote.isNotBlank()) {
            records += MailingTrackingRecord(
                trackingRef = mailPrefs.trackingRef.ifBlank { "NOTICE-${application.insufficientFundsDeclaredAtIso.replace("-", "")}" },
                scopeLabel = "Shortfall & Rollover Legal Notice",
                statusLabel = if (mailPrefs.paperMailEnabled) mailPrefs.status.label else "Digital Notice Logged",
                recipientAddress = fullAddress,
                updatedIso = application.insufficientFundsDeclaredAtIso,
                channelNote = application.lastShortfallNote
            )
        }
        return records
    }

    /**
     * Computes the next local bank-cutoff reminder timestamp (default 12:00 PM local time,
     * 2 hours ahead of the 2:00 PM daily ACH return cutoff window).
     */
    fun nextAchCutoffReminderMillis(
        nowMillis: Long = System.currentTimeMillis(),
        hourOfDay: Int = 12,
        minute: Int = 0
    ): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hourOfDay.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    /**
     * Computes the reminder timestamp 24 hours before the next due date (either chosen
     * firstDueDateIso or the next scheduled cycle 7 days out if no future first due date is set).
     */
    fun nextDueDateReminderMillis(
        application: GigLeaseApplication,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val targetDueCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val parsedFirstDue = runCatching {
            if (application.firstDueDateIso.isNotBlank()) {
                val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
                fmt.parse(application.firstDueDateIso.trim())
            } else {
                null
            }
        }.getOrNull()

        if (parsedFirstDue != null && application.leasePaymentLogs.isEmpty()) {
            targetDueCal.time = parsedFirstDue
            targetDueCal.set(Calendar.HOUR_OF_DAY, 9)
            targetDueCal.set(Calendar.MINUTE, 0)
            targetDueCal.set(Calendar.SECOND, 0)
            targetDueCal.set(Calendar.MILLISECOND, 0)
        } else {
            val cycleDays = if (application.effectivePlan() == GigLeasePlanType.OWNERSHIP_PAY_AS_YOU_EARN) 1 else 7
            targetDueCal.add(Calendar.DAY_OF_YEAR, cycleDays)
            targetDueCal.set(Calendar.HOUR_OF_DAY, 9)
            targetDueCal.set(Calendar.MINUTE, 0)
            targetDueCal.set(Calendar.SECOND, 0)
            targetDueCal.set(Calendar.MILLISECOND, 0)
        }
        val remindAt = targetDueCal.timeInMillis - 24L * 60L * 60L * 1000L
        return if (remindAt > nowMillis) remindAt else nowMillis + 60L * 60L * 1000L
    }

    fun buildAchCutoffReminderPayload(application: GigLeaseApplication): Pair<String, String> {
        val nf = NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 }
        val vehicle = application.vehicleTitle.ifBlank { "Rent-to-Own Vehicle" }
        val flagged = application.achExceptionItems.filter {
            AchExceptionStatus.fromKey(it.status) == AchExceptionStatus.FLAGGED
        }
        return if (flagged.isNotEmpty()) {
            val first = flagged.first()
            val suffix = if (first.accountLast4.isNotBlank()) " ..${first.accountLast4}" else ""
            val title = "ACH Cutoff Action Needed (${flagged.size}) · $vehicle"
            val body = "${first.institutionLabel}$suffix (${nf.format(first.amountUsd)}) expires at ${first.cutoffWindowLabel}. Switch Return to Pay or roll to next bill."
            title to body
        } else {
            val summary = calculateBillSummary(application)
            val title = "Daily ACH Cutoff Check · $vehicle"
            val body = "No flagged ACH items today. Next due bill is ${nf.format(summary.nextDueBillUsd)} (${summary.nextDueDateLabel})."
            title to body
        }
    }

    fun estimatedUspsDeliveryLabel(prefs: PaperMailPreferences): String {
        val destination = listOf(prefs.city.trim(), prefs.stateCode.trim())
            .filter { it.isNotBlank() }
            .joinToString(", ")
            .ifBlank { "your mailing address" }
        return when (prefs.status) {
            PaperMailStatus.NOT_REQUESTED ->
                "Ready to simulate ${prefs.scope.label.lowercase(Locale.US)} mailings"
            PaperMailStatus.QUEUED ->
                "Preparing ${prefs.scope.label} · Est. USPS delivery in 3–5 business days"
            PaperMailStatus.MAILED ->
                "In transit to $destination · Est. delivery in 1–2 business days"
            PaperMailStatus.DELIVERED ->
                "Delivered to mailbox at $destination"
        }
    }

    fun buildUspsTimelineEvents(prefs: PaperMailPreferences): List<UspsTrackingMilestoneEvent> {
        val activeIndex = prefs.status.stepIndex()
        val cityState = listOf(prefs.city.trim(), prefs.stateCode.trim())
            .filter { it.isNotBlank() }
            .joinToString(", ")
        val destination = cityState.ifBlank { "recipient address" }
        val zipDisplay = prefs.zipCode.filter(Char::isDigit).take(5).ifBlank { "00000" }
        val scopeLabel = prefs.scope.label
        val refLabel = prefs.trackingRef.ifBlank { "USPS-SIM" }
        val baseDate = prefs.updatedIso.ifBlank { GigLeasePickupPaymentEngine.todayIsoDate() }

        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val displayFormat = SimpleDateFormat("MMM d, yyyy", Locale.US)
        val baseParsed = runCatching { dateFormat.parse(baseDate) }.getOrNull()
        fun formattedDatePlusDays(days: Int): String {
            if (baseParsed == null) return baseDate
            val cal = Calendar.getInstance().apply {
                time = baseParsed
                add(Calendar.DAY_OF_YEAR, days)
            }
            return displayFormat.format(cal.time)
        }

        val stateCode = prefs.stateCode.trim().uppercase(Locale.US).ifBlank { "US" }
        val d0 = formattedDatePlusDays(0)
        val d1 = formattedDatePlusDays(1)
        val d4 = formattedDatePlusDays(4)

        return listOf(
            UspsTrackingMilestoneEvent(
                status = PaperMailStatus.NOT_REQUESTED,
                title = "Mailing Draft Ready",
                detail = "Select Paper Bills, Legal Notices, or Both and tap Simulate Next or any step above.",
                facilityLabel = "Local Preferences",
                dayOffsetLabel = baseDate,
                postmarkTimestamp = "$d0 · Draft saved locally (no postmark yet)",
                sortingFacilityNote = "Pending dispatch confirmation for $scopeLabel to $destination $zipDisplay. No physical envelope has been tendered to USPS.",
                processingCode = "PREP-LOCAL",
                isCompleted = 0 < activeIndex,
                isCurrent = 0 == activeIndex
            ),
            UspsTrackingMilestoneEvent(
                status = PaperMailStatus.QUEUED,
                title = "Print & Envelope Queued",
                detail = "$scopeLabel packet ($refLabel) staged for USPS First-Class Mail batch printing.",
                facilityLabel = "Regional Print Hub",
                dayOffsetLabel = "$baseDate · Day 0",
                postmarkTimestamp = "$d0 · 4:15 PM EST · Digital meter pre-postmark",
                sortingFacilityNote = "Intelligent Mail Barcode (IMb) applied for $scopeLabel batch. Verified recipient ZIP $zipDisplay and placed in outgoing First-Class tray for morning courier handoff.",
                processingCode = "IMB-STAGED",
                isCompleted = 1 < activeIndex,
                isCurrent = 1 == activeIndex
            ),
            UspsTrackingMilestoneEvent(
                status = PaperMailStatus.MAILED,
                title = "Accepted & In Transit",
                detail = "Scanned at USPS origin sorting center and en route to $destination.",
                facilityLabel = "USPS $stateCode Origin P&DC",
                dayOffsetLabel = "Est. +1–2 days",
                postmarkTimestamp = "$d1 · 10:42 AM EST · Postmarked",
                sortingFacilityNote = "Passed high-speed optical sorting at $stateCode Processing & Distribution Center. Routed into sealed SCF container destined for ZIP $zipDisplay ($destination).",
                processingCode = "USPS-ORG-$stateCode",
                isCompleted = 2 < activeIndex,
                isCurrent = 2 == activeIndex
            ),
            UspsTrackingMilestoneEvent(
                status = PaperMailStatus.DELIVERED,
                title = "Delivered to Mailbox",
                detail = "Simulated delivery confirmed for $scopeLabel at $destination.",
                facilityLabel = "Local Post Office · $zipDisplay",
                dayOffsetLabel = "Est. +3–5 days",
                postmarkTimestamp = "$d4 · 2:18 PM EST · Final delivery scan",
                sortingFacilityNote = "Carrier sequence verified at local delivery unit ($zipDisplay). Simulated final scan logged at mailbox for $scopeLabel packet ($refLabel).",
                processingCode = "DLV-MBX-$zipDisplay",
                isCompleted = 3 < activeIndex,
                isCurrent = 3 == activeIndex
            )
        )
    }

    fun buildDueDateReminderPayload(application: GigLeaseApplication): Pair<String, String> {
        val nf = NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 }
        val vehicle = application.vehicleTitle.ifBlank { "Rent-to-Own Vehicle" }
        val summary = calculateBillSummary(application)
        val shortfallPart = if (summary.carriedShortfallUsd > 0L) {
            " (includes ${nf.format(summary.carriedShortfallUsd)} carried shortfall)"
        } else {
            ""
        }
        val title = "Payment Due Reminder · ${nf.format(summary.nextDueBillUsd)}"
        val body = "$vehicle: ${summary.nextDueDateLabel} · Next due ${nf.format(summary.nextDueBillUsd)}$shortfallPart. Pay any amount anytime or declare shortfall."
        return title to body
    }
}
