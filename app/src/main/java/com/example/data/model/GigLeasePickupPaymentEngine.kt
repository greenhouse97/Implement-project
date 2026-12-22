package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Keep
@IgnoreExtraProperties
data class GigLeasePaymentLog(
    val paymentId: String = "",
    val amountUsd: Long = 0L,
    val daysCovered: Int = 7,
    val paidDateIso: String = "",
    val referenceNote: String = "",
    val createdAtMillis: Long = 0L,
    val paymentChannel: String = BillingPaymentChannel.EXTERNAL_ACH.key,
    val shortfallRolledUsd: Long = 0L,
    val insufficientFundsDeclared: Boolean = false,
    val bankRefLast4: String = ""
)

data class GigLeasePickupItem(
    val id: String,
    val title: String,
    val detail: String
)

data class GigLeaseChecklistProgress(
    val completedCount: Int,
    val totalCount: Int,
    val progressFraction: Float,
    val readyForPickup: Boolean
)

data class GigLeaseScheduleProgress(
    val plan: GigLeasePlanType,
    val totalLoggedPaymentsUsd: Long,
    val totalDaysCovered: Int,
    val completedFullWeeks: Int,
    val targetWeeks: Int,
    val targetDays: Int,
    val remainingWeeks: Int,
    val progressFraction: Float,
    val milestoneLabel: String,
    val nextDueLabel: String,
    val defaultLogAmountUsd: Long,
    val defaultDaysCovered: Int
)

data class GigLeaseStatusAlert(
    val applicationId: String,
    val vehicleTitle: String,
    val newStatus: GigLeaseApplicationStatus,
    val title: String,
    val body: String
)

object GigLeasePickupPaymentEngine {
    const val OWNERSHIP_TERM_WEEKS = 78 // 18 consecutive months
    const val OWNERSHIP_TERM_DAYS = OWNERSHIP_TERM_WEEKS * 7
    const val LEASE_SIX_MONTH_WEEKS = 26 // 6-month minimum term
    const val LEASE_SIX_MONTH_DAYS = LEASE_SIX_MONTH_WEEKS * 7
    const val PAY_AS_YOU_EARN_DAILY_USD = 60L
    const val MAX_PAYMENT_LOGS = 100
    const val MAX_PICKUP_NOTE_CHARS = 160
    const val MAX_PAYMENT_NOTE_CHARS = 120

    val PICKUP_CHECKLIST_ITEMS: List<GigLeasePickupItem> = listOf(
        GigLeasePickupItem(
            id = "pk_dl",
            title = "Bring physical Driver's License",
            detail = "Must match the valid, non-suspended license submitted in your application."
        ),
        GigLeasePickupItem(
            id = "pk_ins",
            title = "Confirm rideshare or commercial insurance card",
            detail = "Personal-only auto policies exclude rideshare/delivery driving."
        ),
        GigLeasePickupItem(
            id = "pk_funds",
            title = "Verify due-at-pickup funds ready",
            detail = "First period payment + \$250 refundable deposit + conditional \$40 BG check if not waived."
        ),
        GigLeasePickupItem(
            id = "pk_walkaround",
            title = "Complete walkaround & GPS / dash cam check",
            detail = "Inspect tires, fluids, battery, lights, and confirm protection hardware is active."
        ),
        GigLeasePickupItem(
            id = "pk_handoff",
            title = "Sign final lease-to-own handoff sheet",
            detail = "Confirm weekly Monday due dates or Pay-As-You-Earn daily tracking terms."
        )
    )

    val validPickupItemIds: Set<String> = PICKUP_CHECKLIST_ITEMS.map { it.id }.toSet()

    fun newPaymentId(): String =
        "pmt_${UUID.randomUUID().toString().replace("-", "").take(12)}"

    fun todayIsoDate(nowMillis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))

    fun checklistProgress(completedIds: Collection<String>): GigLeaseChecklistProgress {
        val validDone = completedIds.filter { it in validPickupItemIds }.toSet().size
        val total = PICKUP_CHECKLIST_ITEMS.size
        return GigLeaseChecklistProgress(
            completedCount = validDone,
            totalCount = total,
            progressFraction = if (total == 0) 0f else validDone.toFloat() / total.toFloat(),
            readyForPickup = validDone == total && total > 0
        )
    }

    fun calculateScheduleProgress(application: GigLeaseApplication): GigLeaseScheduleProgress {
        val plan = application.effectivePlan()
        val logs = application.leasePaymentLogs
        val totalLoggedUsd = logs.sumOf { it.amountUsd.coerceAtLeast(0L) }
        val totalDays = logs.sumOf { it.daysCovered.coerceAtLeast(0) }
        val completedFullWeeks = totalDays / 7

        val (targetWeeks, targetDays, milestoneLabel) = when (plan) {
            GigLeasePlanType.OWNERSHIP_WEEKLY,
            GigLeasePlanType.OWNERSHIP_PAY_AS_YOU_EARN -> Triple(
                OWNERSHIP_TERM_WEEKS,
                OWNERSHIP_TERM_DAYS,
                if (completedFullWeeks >= OWNERSHIP_TERM_WEEKS) {
                    "Eligible for \$0 buyout title transfer"
                } else {
                    "18-month ownership milestone (\$0 buyout)"
                }
            )
            GigLeasePlanType.LEASE_SIX_MONTH -> Triple(
                LEASE_SIX_MONTH_WEEKS,
                LEASE_SIX_MONTH_DAYS,
                if (completedFullWeeks >= LEASE_SIX_MONTH_WEEKS) {
                    "6-month minimum term completed · lease return"
                } else {
                    "6-month minimum lease term · no ownership transfer"
                }
            )
        }

        val remainingWeeks = (targetWeeks - completedFullWeeks).coerceAtLeast(0)
        val fraction = if (targetDays <= 0) 0f else (totalDays.toFloat() / targetDays.toFloat()).coerceIn(0f, 1f)

        val (defaultAmount, defaultDays, nextDueLabel) = when (plan) {
            GigLeasePlanType.OWNERSHIP_WEEKLY -> Triple(
                395L,
                7,
                if (!application.pickupSettlementConfirmed) "Due at pickup, then Mondays (\$395/wk)"
                else if (remainingWeeks == 0) "Ownership term reached"
                else "Next due Monday · \$395/week"
            )
            GigLeasePlanType.OWNERSHIP_PAY_AS_YOU_EARN -> Triple(
                PAY_AS_YOU_EARN_DAILY_USD,
                1,
                if (!application.pickupSettlementConfirmed) "First week at pickup, then \$60/day prepay"
                else if (remainingWeeks == 0) "Ownership term reached"
                else "\$60/day · ${totalDays % 7}/7 days toward next full week"
            )
            GigLeasePlanType.LEASE_SIX_MONTH -> Triple(
                415L,
                7,
                if (!application.pickupSettlementConfirmed) "Due at pickup, then \$415/week"
                else if (remainingWeeks == 0) "Minimum term complete"
                else "Next due weekly · \$415/week"
            )
        }

        return GigLeaseScheduleProgress(
            plan = plan,
            totalLoggedPaymentsUsd = totalLoggedUsd,
            totalDaysCovered = totalDays,
            completedFullWeeks = completedFullWeeks,
            targetWeeks = targetWeeks,
            targetDays = targetDays,
            remainingWeeks = remainingWeeks,
            progressFraction = fraction,
            milestoneLabel = milestoneLabel,
            nextDueLabel = nextDueLabel,
            defaultLogAmountUsd = defaultAmount,
            defaultDaysCovered = defaultDays
        )
    }

    fun sanitizePaymentLog(
        raw: GigLeasePaymentLog,
        fallbackDateIso: String = todayIsoDate()
    ): GigLeasePaymentLog {
        val minAmount = if (raw.insufficientFundsDeclared) 0L else 1L
        val minDays = if (raw.insufficientFundsDeclared) 0 else 1
        return GigLeasePaymentLog(
            paymentId = raw.paymentId.trim().ifBlank { newPaymentId() }.take(40),
            amountUsd = raw.amountUsd.coerceIn(minAmount, 25_000L),
            daysCovered = raw.daysCovered.coerceIn(minDays, 365),
            paidDateIso = raw.paidDateIso.trim().ifBlank { fallbackDateIso }.take(16),
            referenceNote = GigLeaseBillingEngine.redactRawBankDigits(raw.referenceNote)
                .trim()
                .take(MAX_PAYMENT_NOTE_CHARS),
            createdAtMillis = if (raw.createdAtMillis > 0L) raw.createdAtMillis else System.currentTimeMillis(),
            paymentChannel = BillingPaymentChannel.fromKey(raw.paymentChannel).key,
            shortfallRolledUsd = raw.shortfallRolledUsd.coerceIn(0L, 50_000L),
            insufficientFundsDeclared = raw.insufficientFundsDeclared,
            bankRefLast4 = GigLeaseBillingEngine.sanitizeLast4(raw.bankRefLast4)
        )
    }

    /**
     * Detects genuine live status transitions into ACTION_NEEDED or APPROVED.
     * Pass previousStatuses = null on the initial snapshot load so returning drivers
     * are never spammed with alerts for pre-existing application statuses.
     */
    fun detectStatusTransitions(
        previousStatuses: Map<String, GigLeaseApplicationStatus>?,
        currentApplications: List<GigLeaseApplication>
    ): List<GigLeaseStatusAlert> {
        if (previousStatuses == null) return emptyList()
        val alerts = mutableListOf<GigLeaseStatusAlert>()
        for (app in currentApplications) {
            val id = app.effectiveId()
            if (id.isBlank()) continue
            val newStatus = app.effectiveStatus()
            val oldStatus = previousStatuses[id]
            if (oldStatus == newStatus) continue
            if (newStatus != GigLeaseApplicationStatus.APPROVED &&
                newStatus != GigLeaseApplicationStatus.ACTION_NEEDED
            ) {
                continue
            }
            val vehicle = app.vehicleTitle.trim().ifBlank { "Rent-to-Own Application" }
            val (title, body) = when (newStatus) {
                GigLeaseApplicationStatus.APPROVED ->
                    "Application Approved · $vehicle" to
                        (app.reviewerNote?.takeIf { it.isNotBlank() }
                            ?: "Open your Pickup Checklist & Payment Schedule Tracker to prepare for handoff.")
                GigLeaseApplicationStatus.ACTION_NEEDED ->
                    "Action Needed · $vehicle" to
                        (app.reviewerNote?.takeIf { it.isNotBlank() }
                            ?: "Open your Application Tracker to review flagged details and resubmit.")
                else -> continue
            }
            alerts += GigLeaseStatusAlert(
                applicationId = id,
                vehicleTitle = vehicle,
                newStatus = newStatus,
                title = title,
                body = body
            )
        }
        return alerts
    }
}
