package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

enum class IncomeCadenceOption(
    val key: String,
    val label: String,
    val recommendedDelayDays: Int
) {
    DAILY_GIG("DAILY_GIG", "Daily cashout", 3),
    WEEKLY("WEEKLY", "Weekly payout", 7),
    MID_CYCLE("MID_CYCLE", "Mid-cycle cushion", 10),
    BIWEEKLY("BIWEEKLY", "Bi-weekly paycheck", 14);

    companion object {
        fun fromKey(raw: String?): IncomeCadenceOption =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: WEEKLY
    }
}

data class PreAgreementScheduleLine(
    val label: String,
    val dateFormatted: String,
    val amountUsd: Long,
    val note: String
)

data class PreAgreementScheduleSummary(
    val plan: GigLeasePlanType,
    val firstDueDateOffsetDays: Int,
    val firstDueDateIso: String,
    val firstDueDateFormatted: String,
    val recurringAmountUsd: Long,
    val recurringCadenceLabel: String,
    val totalInstallmentWeeks: Int,
    val totalScheduledPaymentsUsd: Long,
    val dueAtPickupUsd: Long,
    val totalProgramCommitmentUsd: Long,
    val previewLines: List<PreAgreementScheduleLine>
)

enum class AffordabilityBand(val key: String, val label: String) {
    NOT_ENTERED("NOT_ENTERED", "Optional Check"),
    COMFORTABLE("COMFORTABLE", "Manageable"),
    STRETCHED("STRETCHED", "Tight Budget"),
    HIGH_RISK("HIGH_RISK", "Not Recommended")
}

data class AffordabilityAssessment(
    val band: AffordabilityBand,
    val weeklyPaymentEquivalentUsd: Long,
    val weeklyNetIncomeUsd: Long?,
    val weeklyEssentialBillsUsd: Long?,
    val weeklyDisposableMarginUsd: Long?,
    val paymentSharePercent: Int?,
    val headline: String,
    val guidance: String,
    val discouragesOverborrowing: Boolean
)

/**
 * Pure domain logic for responsible first-payment timing, pre-agreement schedules,
 * manageable payment affordability safeguards, and transparent offer disclosures.
 */
object GigLeaseResponsibilityEngine {
    const val MIN_FIRST_DUE_DELAY_DAYS = 3
    const val DEFAULT_FIRST_DUE_DELAY_DAYS = 7
    const val MAX_FIRST_DUE_DELAY_DAYS = 14
    const val RESPONSIBLE_OFFSET_STEP_MIN = 3
    const val RESPONSIBLE_OFFSET_STEP_MAX = 14

    val RESPONSIBLE_DELAY_PRESETS: List<Int> = listOf(3, 7, 10, 14)

    val ZERO_DUE_TODAY_DOES_MEAN: List<String> = listOf(
        "$0 charged today to submit an application or run a simulated pre-check.",
        "$0 traditional credit-score inquiry fee.",
        "$0 traditional financed down payment ($0 buyout on 18-month Ownership Tracks)."
    )

    val ZERO_DUE_TODAY_DOES_NOT_MEAN: List<String> = listOf(
        "It does NOT waive due-at-pickup charges when picking up a vehicle (first period + $250 refundable deposit + conditional $40 background check if not waived).",
        "It does NOT waive recurring weekly or daily payments after your selected first due date.",
        "It does NOT exempt an account from late follow-up, missed-week pauses, or vehicle return if payments go unpaid."
    )

    val MISSED_PAYMENT_CONSEQUENCES: List<String> = listOf(
        "Missed or unpaid installments pause progress toward the 18-month ownership title transfer milestone.",
        "Accounts past the courtesy grace window may incur applicable fees (if any) and enter formal payment follow-up.",
        "Continued non-payment without a hardship arrangement may result in lease termination, vehicle recovery/return, and deduction of unpaid balances from the $250 refundable security deposit."
    )

    val HARDSHIP_AND_LATE_OPTIONS: List<String> = listOf(
        "48-hour courtesy grace window: Contact support before your due date if a gig payout is delayed.",
        "Due-date alignment shift: Request a one-time due date adjustment within 3–14 days when income schedules change.",
        "Temporary flexibility: Switch from $395/week to Pay As You Earn ($60/day prepay) during slower earning weeks.",
        "Voluntary early return: Return the vehicle in good condition with clear final accounting and zero balloon penalty."
    )

    fun clampFirstDueDelayDays(days: Int): Int =
        days.coerceIn(MIN_FIRST_DUE_DELAY_DAYS, MAX_FIRST_DUE_DELAY_DAYS)

    fun buildPreAgreementSchedule(
        plan: GigLeasePlanType,
        backgroundCheckWaived: Boolean,
        requestedDelayDays: Int = DEFAULT_FIRST_DUE_DELAY_DAYS,
        anchorToday: Calendar = Calendar.getInstance()
    ): PreAgreementScheduleSummary {
        val safeDelayDays = clampFirstDueDelayDays(requestedDelayDays)
        val ledger = GigLeaseEngine.calculateLedger(plan, backgroundCheckWaived)

        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val displayFmt = SimpleDateFormat("EEE, MMM d, yyyy", Locale.US)

        val todayDisplay = displayFmt.format(anchorToday.time)
        val firstDueCal = (anchorToday.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, safeDelayDays)
        }
        val firstDueIso = isoFmt.format(firstDueCal.time)
        val firstDueDisplay = displayFmt.format(firstDueCal.time)

        val secondDueCal = (firstDueCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, 7)
        }
        val thirdDueCal = (firstDueCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, 14)
        }

        val (recurringUsd, cadenceLabel, totalWeeks) = when (plan) {
            GigLeasePlanType.OWNERSHIP_WEEKLY -> Triple(
                395L,
                "$395 / week",
                GigLeasePickupPaymentEngine.OWNERSHIP_TERM_WEEKS
            )
            GigLeasePlanType.OWNERSHIP_PAY_AS_YOU_EARN -> Triple(
                420L,
                "$60 / day ($420 per 7-day week)",
                GigLeasePickupPaymentEngine.OWNERSHIP_TERM_WEEKS
            )
            GigLeasePlanType.LEASE_SIX_MONTH -> Triple(
                415L,
                "$415 / week",
                GigLeasePickupPaymentEngine.LEASE_SIX_MONTH_WEEKS
            )
        }

        // First period is collected at pickup; remaining (totalWeeks - 1) weeks are paid on the recurring schedule.
        val remainingInstallmentWeeks = (totalWeeks - 1).coerceAtLeast(0)
        val totalScheduledPaymentsUsd = ledger.firstPeriodUsd + (remainingInstallmentWeeks.toLong() * recurringUsd)
        val totalProgramCommitmentUsd = ledger.totalDueAtPickupUsd + (remainingInstallmentWeeks.toLong() * recurringUsd)

        val previewLines = listOf(
            PreAgreementScheduleLine(
                label = "Today (Application)",
                dateFormatted = todayDisplay,
                amountUsd = 0L,
                note = "$0 due today · review & application only"
            ),
            PreAgreementScheduleLine(
                label = "At Vehicle Pickup (Day 0)",
                dateFormatted = "At scheduled handoff",
                amountUsd = ledger.totalDueAtPickupUsd,
                note = "First week (${ledger.firstPeriodUsd}) + $${ledger.refundableDepositUsd} refundable deposit" +
                    if (ledger.backgroundCheckWaived) " + $0 BG check (waived)" else " + $${ledger.backgroundCheckFeeUsd} BG check"
            ),
            PreAgreementScheduleLine(
                label = "Installment #1 (Chosen First Due Date)",
                dateFormatted = firstDueDisplay,
                amountUsd = recurringUsd,
                note = "$safeDelayDays days after pickup · aligned with expected income"
            ),
            PreAgreementScheduleLine(
                label = "Installment #2",
                dateFormatted = displayFmt.format(secondDueCal.time),
                amountUsd = recurringUsd,
                note = cadenceLabel
            ),
            PreAgreementScheduleLine(
                label = "Installment #3",
                dateFormatted = displayFmt.format(thirdDueCal.time),
                amountUsd = recurringUsd,
                note = cadenceLabel
            )
        )

        return PreAgreementScheduleSummary(
            plan = plan,
            firstDueDateOffsetDays = safeDelayDays,
            firstDueDateIso = firstDueIso,
            firstDueDateFormatted = firstDueDisplay,
            recurringAmountUsd = recurringUsd,
            recurringCadenceLabel = cadenceLabel,
            totalInstallmentWeeks = totalWeeks,
            totalScheduledPaymentsUsd = totalScheduledPaymentsUsd,
            dueAtPickupUsd = ledger.totalDueAtPickupUsd,
            totalProgramCommitmentUsd = totalProgramCommitmentUsd,
            previewLines = previewLines
        )
    }

    fun weeklyEquivalentUsd(plan: GigLeasePlanType): Long = when (plan) {
        GigLeasePlanType.OWNERSHIP_WEEKLY -> 395L
        GigLeasePlanType.OWNERSHIP_PAY_AS_YOU_EARN -> 420L
        GigLeasePlanType.LEASE_SIX_MONTH -> 415L
    }

    fun evaluateAffordability(
        plan: GigLeasePlanType,
        weeklyNetIncomeUsd: Long?,
        weeklyEssentialBillsUsd: Long?
    ): AffordabilityAssessment {
        val weeklyPayment = weeklyEquivalentUsd(plan)
        if (weeklyNetIncomeUsd == null || weeklyNetIncomeUsd <= 0L) {
            return AffordabilityAssessment(
                band = AffordabilityBand.NOT_ENTERED,
                weeklyPaymentEquivalentUsd = weeklyPayment,
                weeklyNetIncomeUsd = null,
                weeklyEssentialBillsUsd = weeklyEssentialBillsUsd?.coerceAtLeast(0L),
                weeklyDisposableMarginUsd = null,
                paymentSharePercent = null,
                headline = "Optional Manageability Check",
                guidance = "Enter your estimated weekly take-home pay and essential bills to check whether $$weeklyPayment/week fits safely. We never encourage taking on payments beyond what you can repay.",
                discouragesOverborrowing = false
            )
        }

        val safeIncome = weeklyNetIncomeUsd.coerceAtLeast(1L)
        val safeBills = (weeklyEssentialBillsUsd ?: 0L).coerceAtLeast(0L)
        val disposable = (safeIncome - safeBills).coerceAtLeast(0L)
        val sharePercent = ((weeklyPayment.toDouble() / safeIncome.toDouble()) * 100.0).roundToInt()

        return when {
            disposable < weeklyPayment || sharePercent > 50 -> AffordabilityAssessment(
                band = AffordabilityBand.HIGH_RISK,
                weeklyPaymentEquivalentUsd = weeklyPayment,
                weeklyNetIncomeUsd = safeIncome,
                weeklyEssentialBillsUsd = safeBills,
                weeklyDisposableMarginUsd = disposable,
                paymentSharePercent = sharePercent,
                headline = "Not Recommended — Payment Exceeds Safe Margin",
                guidance = "At $$weeklyPayment/week ($sharePercent% of reported net income, leaving $$disposable disposable before payment), this track looks unaffordable right now. Please pause rather than stretching your budget—we never encourage committing to more than you can comfortably repay.",
                discouragesOverborrowing = true
            )
            sharePercent > 35 || (disposable - weeklyPayment) < 200L -> AffordabilityAssessment(
                band = AffordabilityBand.STRETCHED,
                weeklyPaymentEquivalentUsd = weeklyPayment,
                weeklyNetIncomeUsd = safeIncome,
                weeklyEssentialBillsUsd = safeBills,
                weeklyDisposableMarginUsd = disposable,
                paymentSharePercent = sharePercent,
                headline = "Tight Budget — Review Cushion Carefully",
                guidance = "At $sharePercent% of reported weekly income (leaving $${(disposable - weeklyPayment).coerceAtLeast(0L)} buffer), slow earning weeks could feel tight. Consider Pay As You Earn ($60/day flexibility), setting your first due date up to 14 days out, or waiting until weekly margin improves.",
                discouragesOverborrowing = true
            )
            else -> AffordabilityAssessment(
                band = AffordabilityBand.COMFORTABLE,
                weeklyPaymentEquivalentUsd = weeklyPayment,
                weeklyNetIncomeUsd = safeIncome,
                weeklyEssentialBillsUsd = safeBills,
                weeklyDisposableMarginUsd = disposable,
                paymentSharePercent = sharePercent,
                headline = "Manageable — Fits Within Budget Buffer",
                guidance = "At $sharePercent% of reported weekly income, this leaves an estimated $${disposable - weeklyPayment}/week buffer after essential bills and vehicle payment.",
                discouragesOverborrowing = false
            )
        }
    }
}
