package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.example.data.model.AffordabilityBand
import com.example.data.model.GigLeasePlanType
import com.example.data.model.GigLeaseResponsibilityEngine
import com.example.data.model.IncomeCadenceOption
import com.example.ui.components.AffordabilitySafeguardCard
import com.example.ui.components.ClearOfferDisclosuresCard
import com.example.ui.components.FlexibleFirstDueDateSection
import com.example.ui.theme.DriveLocalTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class GigLeaseResponsibilityTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val nf: NumberFormat = NumberFormat.getCurrencyInstance(Locale.US).apply {
        maximumFractionDigits = 0
    }

    private fun fixedCalendar(): Calendar = Calendar.getInstance(Locale.US).apply {
        set(2026, Calendar.MAY, 1, 10, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }

    @Test
    fun `clampFirstDueDelayDays enforces 3 to 14 day responsible limits`() {
        assertEquals(3, GigLeaseResponsibilityEngine.clampFirstDueDelayDays(0))
        assertEquals(3, GigLeaseResponsibilityEngine.clampFirstDueDelayDays(-5))
        assertEquals(3, GigLeaseResponsibilityEngine.clampFirstDueDelayDays(3))
        assertEquals(10, GigLeaseResponsibilityEngine.clampFirstDueDelayDays(10))
        assertEquals(14, GigLeaseResponsibilityEngine.clampFirstDueDelayDays(14))
        assertEquals(14, GigLeaseResponsibilityEngine.clampFirstDueDelayDays(30))
    }

    @Test
    fun `buildPreAgreementSchedule computes exact dates and totals for all plans`() {
        val anchor = fixedCalendar()

        val weeklyWaived = GigLeaseResponsibilityEngine.buildPreAgreementSchedule(
            plan = GigLeasePlanType.OWNERSHIP_WEEKLY,
            backgroundCheckWaived = true,
            requestedDelayDays = 10,
            anchorToday = anchor
        )
        assertEquals(10, weeklyWaived.firstDueDateOffsetDays)
        assertEquals("2026-05-11", weeklyWaived.firstDueDateIso)
        assertEquals("Mon, May 11, 2026", weeklyWaived.firstDueDateFormatted)
        assertEquals(645L, weeklyWaived.dueAtPickupUsd)
        assertEquals(78, weeklyWaived.totalInstallmentWeeks)
        // 395 * 78 = 30810
        assertEquals(30810L, weeklyWaived.totalScheduledPaymentsUsd)
        // 30810 + 250 refundable deposit = 31060
        assertEquals(31060L, weeklyWaived.totalProgramCommitmentUsd)
        assertEquals(5, weeklyWaived.previewLines.size)
        assertEquals(0L, weeklyWaived.previewLines.first().amountUsd)
        assertEquals("Fri, May 1, 2026", weeklyWaived.previewLines.first().dateFormatted)
        assertEquals("Mon, May 18, 2026", weeklyWaived.previewLines[3].dateFormatted)
        assertEquals("Mon, May 25, 2026", weeklyWaived.previewLines[4].dateFormatted)

        val payAsYouEarnFee = GigLeaseResponsibilityEngine.buildPreAgreementSchedule(
            plan = GigLeasePlanType.OWNERSHIP_PAY_AS_YOU_EARN,
            backgroundCheckWaived = false,
            requestedDelayDays = 21, // clamped to 14
            anchorToday = anchor
        )
        assertEquals(14, payAsYouEarnFee.firstDueDateOffsetDays)
        assertEquals("2026-05-15", payAsYouEarnFee.firstDueDateIso)
        assertEquals(685L, payAsYouEarnFee.dueAtPickupUsd) // 395 first week + 250 deposit + 40 BG check
        // 395 + 77 * 420 = 32735
        assertEquals(32735L, payAsYouEarnFee.totalScheduledPaymentsUsd)
        // 685 + 77 * 420 = 33025
        assertEquals(33025L, payAsYouEarnFee.totalProgramCommitmentUsd)

        val sixMonth = GigLeaseResponsibilityEngine.buildPreAgreementSchedule(
            plan = GigLeasePlanType.LEASE_SIX_MONTH,
            backgroundCheckWaived = true,
            requestedDelayDays = 1, // clamped to 3
            anchorToday = anchor
        )
        assertEquals(3, sixMonth.firstDueDateOffsetDays)
        assertEquals("2026-05-04", sixMonth.firstDueDateIso)
        assertEquals(26, sixMonth.totalInstallmentWeeks)
        // 415 * 26 = 10790
        assertEquals(10790L, sixMonth.totalScheduledPaymentsUsd)
        assertEquals(11040L, sixMonth.totalProgramCommitmentUsd)
    }

    @Test
    fun `evaluateAffordability identifies manageable stretched and high-risk bands without encouraging overborrowing`() {
        val empty = GigLeaseResponsibilityEngine.evaluateAffordability(
            plan = GigLeasePlanType.OWNERSHIP_WEEKLY,
            weeklyNetIncomeUsd = null,
            weeklyEssentialBillsUsd = null
        )
        assertEquals(AffordabilityBand.NOT_ENTERED, empty.band)
        assertFalse(empty.discouragesOverborrowing)

        val comfortable = GigLeaseResponsibilityEngine.evaluateAffordability(
            plan = GigLeasePlanType.OWNERSHIP_WEEKLY,
            weeklyNetIncomeUsd = 1400L,
            weeklyEssentialBillsUsd = 400L
        )
        assertEquals(AffordabilityBand.COMFORTABLE, comfortable.band)
        assertEquals(28, comfortable.paymentSharePercent)
        assertEquals(1000L, comfortable.weeklyDisposableMarginUsd)
        assertFalse(comfortable.discouragesOverborrowing)

        val stretched = GigLeaseResponsibilityEngine.evaluateAffordability(
            plan = GigLeasePlanType.OWNERSHIP_WEEKLY,
            weeklyNetIncomeUsd = 950L,
            weeklyEssentialBillsUsd = 400L
        )
        assertEquals(AffordabilityBand.STRETCHED, stretched.band)
        assertTrue(stretched.discouragesOverborrowing)

        val highRisk = GigLeaseResponsibilityEngine.evaluateAffordability(
            plan = GigLeasePlanType.OWNERSHIP_WEEKLY,
            weeklyNetIncomeUsd = 700L,
            weeklyEssentialBillsUsd = 450L
        )
        assertEquals(AffordabilityBand.HIGH_RISK, highRisk.band)
        assertTrue(highRisk.discouragesOverborrowing)
        assertTrue(highRisk.guidance.contains("unaffordable", ignoreCase = true))
        assertTrue(highRisk.guidance.contains("never encourage", ignoreCase = true))
    }

    @Test
    fun `flexible timing card updates first due date on cadence selection`() {
        var selectedCadence by mutableStateOf(IncomeCadenceOption.WEEKLY)
        var delayDays by mutableStateOf(7)

        composeRule.setContent {
            DriveLocalTheme {
                val schedule = GigLeaseResponsibilityEngine.buildPreAgreementSchedule(
                    plan = GigLeasePlanType.OWNERSHIP_WEEKLY,
                    backgroundCheckWaived = true,
                    requestedDelayDays = delayDays,
                    anchorToday = fixedCalendar()
                )
                FlexibleFirstDueDateSection(
                    schedule = schedule,
                    selectedCadence = selectedCadence,
                    nf = nf,
                    onSelectCadenceAndDelay = { cadence, delay ->
                        selectedCadence = cadence
                        delayDays = delay
                    },
                    onChangeDelayDays = { delayDays = it }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("schedule_timing_selected_date_label")
            .assertTextContains("7 days after pickup", substring = true)
            .assertTextContains("Fri, May 8, 2026", substring = true)

        composeRule.onNodeWithTag("schedule_timing_cadence_biweekly").performClick()
        composeRule.waitForIdle()

        assertEquals(IncomeCadenceOption.BIWEEKLY, selectedCadence)
        assertEquals(14, delayDays)
        composeRule.onNodeWithTag("schedule_timing_selected_date_label")
            .assertTextContains("14 days after pickup", substring = true)
            .assertTextContains("Fri, May 15, 2026", substring = true)
        composeRule.onNodeWithTag("schedule_timing_full_term_total")
            .assertTextContains("$30,810", substring = true)
    }

    @Test
    fun `affordability safeguard card evaluates budget and toggles hardship options`() {
        var income by mutableStateOf("")
        var bills by mutableStateOf("")

        composeRule.setContent {
            DriveLocalTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    AffordabilitySafeguardCard(
                        plan = GigLeasePlanType.OWNERSHIP_WEEKLY,
                        weeklyIncomeText = income,
                        weeklyBillsText = bills,
                        onWeeklyIncomeChange = { income = it },
                        onWeeklyBillsChange = { bills = it }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("affordability_band_label")
            .assertTextContains("Optional Manageability Check", substring = true)

        composeRule.onNodeWithTag("affordability_income_input").performTextReplacement("700")
        composeRule.onNodeWithTag("affordability_bills_input").performTextReplacement("450")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("affordability_band_label")
            .assertTextContains("Not Recommended", substring = true)

        composeRule.onNodeWithTag("affordability_income_input").performTextReplacement("1500")
        composeRule.onNodeWithTag("affordability_bills_input").performTextReplacement("350")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("affordability_band_label")
            .assertTextContains("Manageable", substring = true)

        composeRule.onNodeWithTag("affordability_hardship_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("48-hour courtesy grace window", substring = true).assertIsDisplayed()
    }

    @Test
    fun `clear offer disclosures card explains zero due today and missed payment consequences`() {
        val schedule = GigLeaseResponsibilityEngine.buildPreAgreementSchedule(
            plan = GigLeasePlanType.OWNERSHIP_WEEKLY,
            backgroundCheckWaived = true,
            requestedDelayDays = 7,
            anchorToday = fixedCalendar()
        )

        composeRule.setContent {
            DriveLocalTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ClearOfferDisclosuresCard(
                        isGeneralFinancingOverview = false,
                        schedule = schedule,
                        nf = nf
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("offer_disclosures_zero_due_today_box").assertIsDisplayed()
        composeRule.onNodeWithText("What it DOES mean:").assertIsDisplayed()
        composeRule.onNodeWithText("What it DOES NOT mean:").assertIsDisplayed()
        composeRule.onNodeWithText("does NOT waive due-at-pickup charges", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("0% APR — Lease-to-Own program (not a loan)").assertIsDisplayed()
        composeRule.onNodeWithText("Missed or unpaid installments pause progress", substring = true).assertIsDisplayed()
    }
}
