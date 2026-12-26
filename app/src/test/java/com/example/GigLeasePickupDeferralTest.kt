package com.example

import com.example.data.model.BillingPaymentChannel
import com.example.data.model.DueAtPickupDeferralRequest
import com.example.data.model.GigLeaseApplication
import com.example.data.model.GigLeaseBillingEngine
import com.example.data.model.GigLeasePaymentLog
import com.example.data.model.GigLeasePlanType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GigLeasePickupDeferralTest {

    private val baseApp = GigLeaseApplication(
        applicationId = "app_defer_test",
        userId = "user_1",
        vehicleTitle = "2020 Toyota Prius",
        planType = GigLeasePlanType.OWNERSHIP_WEEKLY.key,
        firstPeriodUsd = 395L,
        refundableDepositUsd = 250L,
        backgroundCheckFeeUsd = 40L,
        totalDueAtPickupUsd = 685L,
        firstDueDateOffsetDays = 7,
        firstDueDateIso = "2026-12-31",
        carriedForwardShortfallUsd = 0L,
        pickupSettlementConfirmed = false
    )

    @Test
    fun fullDeferralRollsEntirePickupBalanceAndSetsExactFirstDueDate() {
        val result = GigLeaseBillingEngine.applyDueAtPickupDeferral(
            application = baseApp,
            request = DueAtPickupDeferralRequest(
                payTodayUsd = 0L,
                firstDueOffsetDays = 10,
                reasonNote = "Waiting on weekly payout",
                channel = BillingPaymentChannel.EXTERNAL_ACH
            ),
            todayIso = "2026-12-24",
            nowMillis = 1_700_000_000_000L
        )

        assertTrue(result.isSuccess)
        val outcome = result.getOrThrow()
        assertEquals(0L, outcome.paidTodayUsd)
        assertEquals(685L, outcome.deferredAmountUsd)
        assertEquals(685L, outcome.updatedCarriedShortfallUsd)
        assertFalse(outcome.pickupSettlementConfirmed)
        assertEquals(10, outcome.firstDueDateOffsetDays)
        assertEquals("2027-01-03", outcome.firstDueDateIso)
        assertEquals("2026-12-24", outcome.insufficientFundsDeclaredAtIso)
        assertTrue(outcome.newLog.referenceNote.startsWith(GigLeaseBillingEngine.PICKUP_DEFERRAL_NOTE_PREFIX))
        assertEquals(0, outcome.newLog.daysCovered)
        assertTrue(outcome.newLog.insufficientFundsDeclared)
        assertEquals(685L, outcome.newLog.shortfallRolledUsd)
        assertEquals(BillingPaymentChannel.EXTERNAL_ACH.key, outcome.newLog.paymentChannel)
        assertTrue(outcome.pickupScheduleNote.startsWith(GigLeaseBillingEngine.PICKUP_DEFERRAL_NOTE_PREFIX))
    }

    @Test
    fun partialPaymentRollsOnlyRemainingUnpaidPickupBalance() {
        val appWithExistingShortfall = baseApp.copy(carriedForwardShortfallUsd = 100L)
        val preview = GigLeaseBillingEngine.computeDueAtPickupDeferralPreview(
            application = appWithExistingShortfall,
            payTodayUsd = 200L,
            firstDueOffsetDays = 7,
            todayIso = "2026-12-24"
        )
        assertEquals(200L, preview.paidTodayUsd)
        assertEquals(485L, preview.deferredAmountUsd)
        assertEquals(585L, preview.projectedCarriedShortfallUsd)
        assertEquals(
            GigLeaseBillingEngine.calculateBillSummary(appWithExistingShortfall).basePeriodDueUsd + 585L,
            preview.projectedNextCycleTotalUsd
        )

        val result = GigLeaseBillingEngine.applyDueAtPickupDeferral(
            application = appWithExistingShortfall,
            request = DueAtPickupDeferralRequest(
                payTodayUsd = 200L,
                firstDueOffsetDays = 7,
                channel = BillingPaymentChannel.DEBIT_CARD
            ),
            todayIso = "2026-12-24",
            nowMillis = 1_700_000_000_000L
        )
        assertTrue(result.isSuccess)
        val outcome = result.getOrThrow()
        assertEquals(200L, outcome.paidTodayUsd)
        assertEquals(485L, outcome.deferredAmountUsd)
        assertEquals(585L, outcome.updatedCarriedShortfallUsd)
        assertFalse(outcome.pickupSettlementConfirmed)
        assertEquals(BillingPaymentChannel.DEBIT_CARD.key, outcome.newLog.paymentChannel)
    }

    @Test
    fun fullPaymentConfirmsSettlementAndAddsZeroShortfall() {
        val appWithExisting = baseApp.copy(
            carriedForwardShortfallUsd = 75L,
            lastShortfallNote = "Existing note",
            insufficientFundsDeclaredAtIso = "2026-12-20"
        )
        val result = GigLeaseBillingEngine.applyDueAtPickupDeferral(
            application = appWithExisting,
            request = DueAtPickupDeferralRequest(
                payTodayUsd = 685L,
                firstDueOffsetDays = 7,
                channel = BillingPaymentChannel.CASH
            ),
            todayIso = "2026-12-24",
            nowMillis = 1_700_000_000_000L
        )
        assertTrue(result.isSuccess)
        val outcome = result.getOrThrow()
        assertTrue(outcome.pickupSettlementConfirmed)
        assertEquals(685L, outcome.paidTodayUsd)
        assertEquals(0L, outcome.deferredAmountUsd)
        assertEquals(75L, outcome.updatedCarriedShortfallUsd)
        assertEquals("Existing note", outcome.lastShortfallNote)
        assertEquals("2026-12-20", outcome.insufficientFundsDeclaredAtIso)
        assertEquals("Due-at-pickup paid in full", outcome.newLog.referenceNote)
        assertEquals(7, outcome.newLog.daysCovered)
        assertFalse(outcome.newLog.insufficientFundsDeclared)
        assertEquals("Paid in full (\$685) on 2026-12-24", outcome.pickupScheduleNote)
    }

    @Test
    fun doubleDeferralAndAlreadyConfirmedAreRejected() {
        val confirmedApp = baseApp.copy(pickupSettlementConfirmed = true)
        val confirmedResult = GigLeaseBillingEngine.applyDueAtPickupDeferral(
            application = confirmedApp,
            request = DueAtPickupDeferralRequest(payTodayUsd = 0L, firstDueOffsetDays = 7),
            todayIso = "2026-12-24"
        )
        assertTrue(confirmedResult.isFailure)
        assertEquals("Due-at-pickup is already marked paid.", confirmedResult.exceptionOrNull()?.message)

        val deferredByNote = baseApp.copy(
            pickupScheduleNote = "${GigLeaseBillingEngine.PICKUP_DEFERRAL_NOTE_PREFIX}: \$685 rolled · due 2027-01-03"
        )
        assertTrue(GigLeaseBillingEngine.isDueAtPickupDeferred(deferredByNote))
        val noteResult = GigLeaseBillingEngine.applyDueAtPickupDeferral(
            application = deferredByNote,
            request = DueAtPickupDeferralRequest(payTodayUsd = 0L, firstDueOffsetDays = 7),
            todayIso = "2026-12-24"
        )
        assertTrue(noteResult.isFailure)
        assertEquals("Due-at-pickup balance has already been deferred.", noteResult.exceptionOrNull()?.message)

        val deferredByLog = baseApp.copy(
            leasePaymentLogs = listOf(
                GigLeasePaymentLog(
                    paymentId = "pmt_prev",
                    amountUsd = 0L,
                    referenceNote = "due-at-pickup deferred · Paid \$0, Deferred \$685"
                )
            )
        )
        assertTrue(GigLeaseBillingEngine.isDueAtPickupDeferred(deferredByLog))
        val logResult = GigLeaseBillingEngine.applyDueAtPickupDeferral(
            application = deferredByLog,
            request = DueAtPickupDeferralRequest(payTodayUsd = 0L, firstDueOffsetDays = 7),
            todayIso = "2026-12-24"
        )
        assertTrue(logResult.isFailure)
    }

    @Test
    fun clampingCapsBankDigitRedactionAndFirestoreLengthsAreEnforced() {
        val lowPreview = GigLeaseBillingEngine.computeDueAtPickupDeferralPreview(
            application = baseApp,
            payTodayUsd = -50L,
            firstDueOffsetDays = 1,
            todayIso = "2026-12-24"
        )
        assertEquals(0L, lowPreview.paidTodayUsd)
        assertEquals(3, lowPreview.firstDueOffsetDays)
        assertEquals("2026-12-27", lowPreview.newFirstDueDateIso)

        val highPreview = GigLeaseBillingEngine.computeDueAtPickupDeferralPreview(
            application = baseApp.copy(carriedForwardShortfallUsd = 49_800L),
            payTodayUsd = 9999L,
            firstDueOffsetDays = 30,
            todayIso = "2026-12-24"
        )
        assertEquals(685L, highPreview.paidTodayUsd)
        assertEquals(0L, highPreview.deferredAmountUsd)
        assertEquals(14, highPreview.firstDueOffsetDays)
        assertEquals("2027-01-07", highPreview.newFirstDueDateIso)

        val cappedOutcome = GigLeaseBillingEngine.applyDueAtPickupDeferral(
            application = baseApp.copy(carriedForwardShortfallUsd = 49_800L),
            request = DueAtPickupDeferralRequest(
                payTodayUsd = 0L,
                firstDueOffsetDays = 30,
                reasonNote = "Routing 123456789 acct 987654321098 " + "x".repeat(200)
            ),
            todayIso = "2026-12-24"
        ).getOrThrow()

        assertEquals(50_000L, cappedOutcome.updatedCarriedShortfallUsd)
        assertEquals(14, cappedOutcome.firstDueDateOffsetDays)
        assertEquals("2027-01-07", cappedOutcome.firstDueDateIso)
        assertFalse(cappedOutcome.newLog.referenceNote.contains("123456789"))
        assertFalse(cappedOutcome.newLog.referenceNote.contains("987654321098"))
        assertTrue(cappedOutcome.newLog.referenceNote.contains("****6789"))
        assertTrue(cappedOutcome.pickupScheduleNote.length <= 160)
        assertTrue(cappedOutcome.lastShortfallNote.length <= 180)
        assertTrue(cappedOutcome.firstDueDateIso.length <= 16)
        assertTrue(cappedOutcome.insufficientFundsDeclaredAtIso.length <= 16)
    }
}
