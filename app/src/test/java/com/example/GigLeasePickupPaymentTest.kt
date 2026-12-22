package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.example.data.model.GigLeaseApplication
import com.example.data.model.GigLeaseApplicationStatus
import com.example.data.model.GigLeasePaymentLog
import com.example.data.model.GigLeasePickupPaymentEngine
import com.example.data.model.GigLeasePlanType
import com.example.ui.components.GigLeasePickupPaymentScreen
import com.example.ui.theme.DriveLocalTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class GigLeasePickupPaymentTest {

    @get:Rule
    val composeRule = createComposeRule()

    // region Checklist Engine Tests

    @Test
    fun `pickup checklist definitions contain five unique valid items`() {
        val items = GigLeasePickupPaymentEngine.PICKUP_CHECKLIST_ITEMS
        assertEquals(5, items.size)
        assertEquals(items.size, items.map { it.id }.toSet().size)
        assertEquals(items.map { it.id }.toSet(), GigLeasePickupPaymentEngine.validPickupItemIds)
        items.forEach { item ->
            assertTrue("id must not be blank", item.id.isNotBlank())
            assertTrue("title must not be blank", item.title.isNotBlank())
            assertTrue("detail must not be blank", item.detail.isNotBlank())
        }
    }

    @Test
    fun `checklistProgress deduplicates valid ids and ignores unknown or blank entries`() {
        val progress = GigLeasePickupPaymentEngine.checklistProgress(
            listOf("pk_dl", "pk_dl", "pk_ins", "", "PK_FUNDS", "invalid_item")
        )
        assertEquals(2, progress.completedCount)
        assertEquals(5, progress.totalCount)
        assertEquals(0.4f, progress.progressFraction, 0.0001f)
        assertFalse(progress.readyForPickup)
    }

    @Test
    fun `checklistProgress marks readyForPickup when all valid ids present alongside unknown ids`() {
        val ids = GigLeasePickupPaymentEngine.validPickupItemIds + setOf("extra_id", "pk_dl")
        val progress = GigLeasePickupPaymentEngine.checklistProgress(ids)
        assertEquals(5, progress.completedCount)
        assertEquals(5, progress.totalCount)
        assertEquals(1f, progress.progressFraction, 0.0001f)
        assertTrue(progress.readyForPickup)
    }

    @Test
    fun `checklistProgress returns zero progress for only invalid ids`() {
        val progress = GigLeasePickupPaymentEngine.checklistProgress(listOf("bad_1", "bad_2", " "))
        assertEquals(0, progress.completedCount)
        assertEquals(0f, progress.progressFraction, 0.0001f)
        assertFalse(progress.readyForPickup)
    }

    // endregion

    // region Payment Schedule Engine Tests

    @Test
    fun `weekly ownership schedule reflects pre-settlement, active, and completed states`() {
        val emptyPrePickup = GigLeaseApplication(
            applicationId = "wk_0",
            planType = GigLeasePlanType.OWNERSHIP_WEEKLY.key,
            pickupSettlementConfirmed = false,
            leasePaymentLogs = emptyList()
        )
        val pre = GigLeasePickupPaymentEngine.calculateScheduleProgress(emptyPrePickup)
        assertEquals(GigLeasePlanType.OWNERSHIP_WEEKLY, pre.plan)
        assertEquals(0L, pre.totalLoggedPaymentsUsd)
        assertEquals(0, pre.totalDaysCovered)
        assertEquals(0, pre.completedFullWeeks)
        assertEquals(78, pre.targetWeeks)
        assertEquals(546, pre.targetDays)
        assertEquals(78, pre.remainingWeeks)
        assertEquals(0f, pre.progressFraction, 0.0001f)
        assertEquals(395L, pre.defaultLogAmountUsd)
        assertEquals(7, pre.defaultDaysCovered)
        assertTrue(pre.nextDueLabel.contains("Due at pickup"))
        assertTrue(pre.milestoneLabel.contains("18-month ownership"))

        val activeLogs = List(10) { i ->
            GigLeasePaymentLog(paymentId = "w$i", amountUsd = 395L, daysCovered = 7)
        }
        val active = GigLeasePickupPaymentEngine.calculateScheduleProgress(
            emptyPrePickup.copy(pickupSettlementConfirmed = true, leasePaymentLogs = activeLogs)
        )
        assertEquals(3950L, active.totalLoggedPaymentsUsd)
        assertEquals(70, active.totalDaysCovered)
        assertEquals(10, active.completedFullWeeks)
        assertEquals(68, active.remainingWeeks)
        assertEquals(70f / 546f, active.progressFraction, 0.0001f)
        assertEquals("Next due Monday · \$395/week", active.nextDueLabel)

        val overpaidLogs = List(80) { i ->
            GigLeasePaymentLog(paymentId = "w$i", amountUsd = 395L, daysCovered = 7)
        }
        val done = GigLeasePickupPaymentEngine.calculateScheduleProgress(
            emptyPrePickup.copy(pickupSettlementConfirmed = true, leasePaymentLogs = overpaidLogs)
        )
        assertEquals(80, done.completedFullWeeks)
        assertEquals(0, done.remainingWeeks)
        assertEquals(1f, done.progressFraction, 0.0001f)
        assertEquals("Eligible for \$0 buyout title transfer", done.milestoneLabel)
        assertEquals("Ownership term reached", done.nextDueLabel)
    }

    @Test
    fun `pay as you earn schedule handles pre-settlement, partial week rollover, exact week boundary, and completion`() {
        val base = GigLeaseApplication(
            applicationId = "paye_1",
            planType = GigLeasePlanType.OWNERSHIP_PAY_AS_YOU_EARN.key,
            pickupSettlementConfirmed = false
        )
        val pre = GigLeasePickupPaymentEngine.calculateScheduleProgress(base)
        assertEquals(60L, pre.defaultLogAmountUsd)
        assertEquals(1, pre.defaultDaysCovered)
        assertTrue(pre.nextDueLabel.contains("First week at pickup"))

        val partial = GigLeasePickupPaymentEngine.calculateScheduleProgress(
            base.copy(
                pickupSettlementConfirmed = true,
                leasePaymentLogs = listOf(
                    GigLeasePaymentLog(paymentId = "p1", amountUsd = 420L, daysCovered = 7),
                    GigLeasePaymentLog(paymentId = "p2", amountUsd = 180L, daysCovered = 3)
                )
            )
        )
        assertEquals(600L, partial.totalLoggedPaymentsUsd)
        assertEquals(10, partial.totalDaysCovered)
        assertEquals(1, partial.completedFullWeeks)
        assertEquals(77, partial.remainingWeeks)
        assertEquals("\$60/day · 3/7 days toward next full week", partial.nextDueLabel)

        val boundary = GigLeasePickupPaymentEngine.calculateScheduleProgress(
            base.copy(
                pickupSettlementConfirmed = true,
                leasePaymentLogs = listOf(
                    GigLeasePaymentLog(paymentId = "p1", amountUsd = 420L, daysCovered = 7),
                    GigLeasePaymentLog(paymentId = "p2", amountUsd = 180L, daysCovered = 3),
                    GigLeasePaymentLog(paymentId = "p3", amountUsd = 240L, daysCovered = 4)
                )
            )
        )
        assertEquals(14, boundary.totalDaysCovered)
        assertEquals(2, boundary.completedFullWeeks)
        assertEquals("\$60/day · 0/7 days toward next full week", boundary.nextDueLabel)

        val completed = GigLeasePickupPaymentEngine.calculateScheduleProgress(
            base.copy(
                pickupSettlementConfirmed = true,
                leasePaymentLogs = listOf(
                    GigLeasePaymentLog(paymentId = "full", amountUsd = 32_760L, daysCovered = 546)
                )
            )
        )
        assertEquals(78, completed.completedFullWeeks)
        assertEquals(0, completed.remainingWeeks)
        assertEquals(1f, completed.progressFraction, 0.0001f)
        assertEquals("Ownership term reached", completed.nextDueLabel)
    }

    @Test
    fun `six month lease schedule covers pre-settlement, active, and completion without ownership transfer`() {
        val base = GigLeaseApplication(
            applicationId = "lease_6m",
            planType = GigLeasePlanType.LEASE_SIX_MONTH.key,
            pickupSettlementConfirmed = false
        )
        val pre = GigLeasePickupPaymentEngine.calculateScheduleProgress(base)
        assertEquals(26, pre.targetWeeks)
        assertEquals(182, pre.targetDays)
        assertEquals(415L, pre.defaultLogAmountUsd)
        assertEquals(7, pre.defaultDaysCovered)
        assertTrue(pre.nextDueLabel.contains("Due at pickup"))
        assertTrue(pre.milestoneLabel.contains("no ownership transfer"))

        val active = GigLeasePickupPaymentEngine.calculateScheduleProgress(
            base.copy(
                pickupSettlementConfirmed = true,
                leasePaymentLogs = List(5) { i ->
                    GigLeasePaymentLog(paymentId = "m$i", amountUsd = 415L, daysCovered = 7)
                }
            )
        )
        assertEquals(2075L, active.totalLoggedPaymentsUsd)
        assertEquals(5, active.completedFullWeeks)
        assertEquals(21, active.remainingWeeks)
        assertEquals("Next due weekly · \$415/week", active.nextDueLabel)

        val complete = GigLeasePickupPaymentEngine.calculateScheduleProgress(
            base.copy(
                pickupSettlementConfirmed = true,
                leasePaymentLogs = List(26) { i ->
                    GigLeasePaymentLog(paymentId = "m$i", amountUsd = 415L, daysCovered = 7)
                }
            )
        )
        assertEquals(26, complete.completedFullWeeks)
        assertEquals(0, complete.remainingWeeks)
        assertEquals(1f, complete.progressFraction, 0.0001f)
        assertEquals("Minimum term complete", complete.nextDueLabel)
        assertEquals("6-month minimum term completed · lease return", complete.milestoneLabel)
    }

    @Test
    fun `schedule clamps negative log entries and falls back to weekly for unknown plan type`() {
        val app = GigLeaseApplication(
            applicationId = "corrupt_1",
            planType = "UNKNOWN_PLAN",
            pickupSettlementConfirmed = true,
            leasePaymentLogs = listOf(
                GigLeasePaymentLog(paymentId = "neg", amountUsd = -100L, daysCovered = -7),
                GigLeasePaymentLog(paymentId = "pos", amountUsd = 395L, daysCovered = 7)
            )
        )
        val result = GigLeasePickupPaymentEngine.calculateScheduleProgress(app)
        assertEquals(GigLeasePlanType.OWNERSHIP_WEEKLY, result.plan)
        assertEquals(395L, result.totalLoggedPaymentsUsd)
        assertEquals(7, result.totalDaysCovered)
        assertEquals(1, result.completedFullWeeks)
    }

    // endregion

    // region Sanitization & Helper Tests

    @Test
    fun `sanitizePaymentLog enforces lower and upper bounds, trimming, truncation, and defaults`() {
        val low = GigLeasePickupPaymentEngine.sanitizePaymentLog(
            GigLeasePaymentLog(
                paymentId = "   ",
                amountUsd = -10L,
                daysCovered = 0,
                paidDateIso = "  ",
                referenceNote = "  Receipt #12  ",
                createdAtMillis = 0L
            ),
            fallbackDateIso = "2026-05-01"
        )
        assertTrue(low.paymentId.startsWith("pmt_"))
        assertEquals(1L, low.amountUsd)
        assertEquals(1, low.daysCovered)
        assertEquals("2026-05-01", low.paidDateIso)
        assertEquals("Receipt #12", low.referenceNote)
        assertTrue(low.createdAtMillis > 0L)

        val high = GigLeasePickupPaymentEngine.sanitizePaymentLog(
            GigLeasePaymentLog(
                paymentId = "p".repeat(60),
                amountUsd = 999_999L,
                daysCovered = 500,
                paidDateIso = "2026-05-01-EXTRA-LONG",
                referenceNote = "x".repeat(200),
                createdAtMillis = 123_456_789L
            )
        )
        assertEquals(40, high.paymentId.length)
        assertEquals(25_000L, high.amountUsd)
        assertEquals(365, high.daysCovered)
        assertEquals(16, high.paidDateIso.length)
        assertEquals(GigLeasePickupPaymentEngine.MAX_PAYMENT_NOTE_CHARS, high.referenceNote.length)
        assertEquals(123_456_789L, high.createdAtMillis)
    }

    @Test
    fun `newPaymentId generates unique prefixed ids and todayIsoDate formats deterministically`() {
        val id1 = GigLeasePickupPaymentEngine.newPaymentId()
        val id2 = GigLeasePickupPaymentEngine.newPaymentId()
        assertTrue(id1.startsWith("pmt_"))
        assertTrue(id2.startsWith("pmt_"))
        assertNotEquals(id1, id2)

        val originalTz = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            // 2026-01-15T12:00:00Z
            val fixedMillis = 1_768_478_400_000L
            assertEquals("2026-01-15", GigLeasePickupPaymentEngine.todayIsoDate(fixedMillis))
        } finally {
            TimeZone.setDefault(originalTz)
        }
    }

    // endregion

    // region Status Transition Alert Tests

    @Test
    fun `detectStatusTransitions handles reviewer notes, fallback titles, new entries, and blank ids`() {
        val prev = mapOf(
            "app_1" to GigLeaseApplicationStatus.SUBMITTED,
            "app_2" to GigLeaseApplicationStatus.SUBMITTED,
            "app_same" to GigLeaseApplicationStatus.APPROVED
        )
        val current = listOf(
            GigLeaseApplication(
                applicationId = "",
                status = GigLeaseApplicationStatus.APPROVED.key
            ),
            GigLeaseApplication(
                applicationId = "app_1",
                vehicleTitle = "",
                status = GigLeaseApplicationStatus.APPROVED.key,
                reviewerNote = "Pickup hub ready Friday."
            ),
            GigLeaseApplication(
                applicationId = "app_2",
                vehicleTitle = "2022 Camry Hybrid",
                status = GigLeaseApplicationStatus.ACTION_NEEDED.key,
                reviewerNote = "   "
            ),
            GigLeaseApplication(
                applicationId = "app_new_approved",
                vehicleTitle = "2023 Civic",
                status = GigLeaseApplicationStatus.APPROVED.key
            ),
            GigLeaseApplication(
                applicationId = "app_same",
                vehicleTitle = "2021 Corolla",
                status = GigLeaseApplicationStatus.APPROVED.key
            ),
            GigLeaseApplication(
                applicationId = "app_draft",
                status = GigLeaseApplicationStatus.DRAFT.key
            )
        )

        val alerts = GigLeasePickupPaymentEngine.detectStatusTransitions(prev, current)
        assertEquals(3, alerts.size)

        val first = alerts[0]
        assertEquals("app_1", first.applicationId)
        assertEquals("Rent-to-Own Application", first.vehicleTitle)
        assertEquals(GigLeaseApplicationStatus.APPROVED, first.newStatus)
        assertEquals("Pickup hub ready Friday.", first.body)

        val second = alerts[1]
        assertEquals("app_2", second.applicationId)
        assertEquals("2022 Camry Hybrid", second.vehicleTitle)
        assertEquals(GigLeaseApplicationStatus.ACTION_NEEDED, second.newStatus)
        assertTrue(second.body.contains("Application Tracker"))

        val third = alerts[2]
        assertEquals("app_new_approved", third.applicationId)
        assertEquals(GigLeaseApplicationStatus.APPROVED, third.newStatus)
        assertTrue(third.body.contains("Pickup Checklist"))
    }

    // endregion

    // region Compose UI Tests: GigLeasePickupPaymentScreen

    @Test
    fun `settlement card displays waived and non-waived fees and toggles confirmation callback`() {
        var savedSettlement: Boolean? = null
        val app = GigLeaseApplication(
            applicationId = "ui_1",
            vehicleTitle = "2023 Toyota Prius LE",
            planType = GigLeasePlanType.OWNERSHIP_WEEKLY.key,
            firstPeriodUsd = 395L,
            refundableDepositUsd = 250L,
            backgroundCheckFeeUsd = 0L,
            backgroundCheckFeeWaived = true,
            totalDueAtPickupUsd = 645L,
            pickupSettlementConfirmed = false
        )

        composeRule.setContent {
            DriveLocalTheme {
                GigLeasePickupPaymentScreen(
                    application = app,
                    onSavePickupProgress = { _, _, confirmed -> savedSettlement = confirmed },
                    onLogPayment = { _, _, _ -> },
                    onRemovePayment = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gig_pickup_tab_PICKUP_PLAN").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Due-at-Pickup Settlement").assertIsDisplayed()
        composeRule.onNodeWithText("Pending").assertIsDisplayed()
        composeRule.onNodeWithText("\$0 (Waived)").assertIsDisplayed()
        composeRule.onNodeWithText("\$645").assertIsDisplayed()

        composeRule.onNodeWithTag("gig_pickup_settlement_switch").performClick()
        composeRule.waitForIdle()

        assertEquals(true, savedSettlement)
        composeRule.onNodeWithText("Confirmed").assertIsDisplayed()
    }

    @Test
    fun `checklist toggles update progress count and pickup note respects max length`() {
        val savedCalls = mutableListOf<Triple<List<String>, String, Boolean>>()
        val app = GigLeaseApplication(
            applicationId = "ui_2",
            vehicleTitle = "2022 Honda Accord",
            planType = GigLeasePlanType.OWNERSHIP_WEEKLY.key,
            backgroundCheckFeeUsd = 40L,
            backgroundCheckFeeWaived = false,
            totalDueAtPickupUsd = 685L
        )

        composeRule.setContent {
            DriveLocalTheme {
                GigLeasePickupPaymentScreen(
                    application = app,
                    onSavePickupProgress = { ids, note, confirmed ->
                        savedCalls += Triple(ids, note, confirmed)
                    },
                    onLogPayment = { _, _, _ -> },
                    onRemovePayment = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Check non-waived fee renders on pickup plan tab
        composeRule.onNodeWithTag("gig_pickup_tab_PICKUP_PLAN").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("\$40").assertIsDisplayed()
        composeRule.onNodeWithText("\$685").assertIsDisplayed()

        // Check initial 0/5 progress before scrolling down
        composeRule.onNodeWithTag("gig_pickup_plan_list")
            .performScrollToNode(hasTestTag("gig_pickup_checklist_count"))
        composeRule.onNodeWithTag("gig_pickup_checklist_count").assertTextEquals("0/5")

        // Scroll to and toggle first two checklist items
        composeRule.onNodeWithTag("gig_pickup_plan_list")
            .performScrollToNode(hasTestTag("gig_pickup_item_pk_dl"))
        composeRule.onNodeWithTag("gig_pickup_item_pk_dl").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gig_pickup_checklist_count").assertTextEquals("1/5")

        composeRule.onNodeWithTag("gig_pickup_plan_list")
            .performScrollToNode(hasTestTag("gig_pickup_item_pk_ins"))
        composeRule.onNodeWithTag("gig_pickup_item_pk_ins").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gig_pickup_checklist_count").assertTextEquals("2/5")

        // Enter pickup note longer than max chars and save
        val overLimitNote = "A".repeat(GigLeasePickupPaymentEngine.MAX_PICKUP_NOTE_CHARS + 20)
        composeRule.onNodeWithTag("gig_pickup_plan_list")
            .performScrollToNode(hasTestTag("gig_pickup_note_input"))
        composeRule.onNodeWithTag("gig_pickup_note_input").performTextInput(overLimitNote)
        composeRule.onNodeWithTag("gig_pickup_plan_list")
            .performScrollToNode(hasTestTag("gig_pickup_save_note_button"))
        composeRule.onNodeWithTag("gig_pickup_save_note_button").performClick()
        composeRule.waitForIdle()

        val lastSave = savedCalls.last()
        assertEquals(setOf("pk_dl", "pk_ins"), lastSave.first.toSet())
        // Input ignores updates beyond MAX_PICKUP_NOTE_CHARS
        assertEquals("", lastSave.second)
        assertFalse(lastSave.third)

        // Now replace with a valid note within limit and save
        composeRule.onNodeWithTag("gig_pickup_plan_list")
            .performScrollToNode(hasTestTag("gig_pickup_note_input"))
        composeRule.onNodeWithTag("gig_pickup_note_input").performTextReplacement("Sat 10:30 AM · Hub")
        composeRule.onNodeWithTag("gig_pickup_plan_list")
            .performScrollToNode(hasTestTag("gig_pickup_save_note_button"))
        composeRule.onNodeWithTag("gig_pickup_save_note_button").performClick()
        composeRule.waitForIdle()
        assertEquals("Sat 10:30 AM · Hub", savedCalls.last().second)
    }

    @Test
    fun `weekly payment form validates positive amount and submits valid log entry`() {
        val logged = mutableListOf<Triple<Long, Int, String>>()
        val app = GigLeaseApplication(
            applicationId = "ui_3",
            vehicleTitle = "2023 Hyundai Elantra",
            planType = GigLeasePlanType.OWNERSHIP_WEEKLY.key,
            pickupSettlementConfirmed = true,
            leasePaymentLogs = emptyList()
        )

        composeRule.setContent {
            DriveLocalTheme {
                GigLeasePickupPaymentScreen(
                    application = app,
                    onSavePickupProgress = { _, _, _ -> },
                    onLogPayment = { amount, days, note -> logged += Triple(amount, days, note) },
                    onRemovePayment = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("gig_payment_toggle_log_form_button"))
        composeRule.onNodeWithText("0/78 wks").assertIsDisplayed()
        composeRule.onNodeWithTag("gig_payment_toggle_log_form_button").performClick()
        composeRule.waitForIdle()

        // Empty / 0 amount shows validation error and does not emit callback
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("gig_payment_amount_input"))
        composeRule.onNodeWithTag("gig_payment_amount_input").performTextClearance()
        composeRule.onNodeWithTag("gig_payment_amount_input").performTextInput("0")
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("gig_payment_submit_log_button"))
        composeRule.onNodeWithTag("gig_payment_submit_log_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasText("Enter an amount greater than \$0."))
        composeRule.onNodeWithText("Enter an amount greater than \$0.").assertIsDisplayed()
        assertTrue(logged.isEmpty())

        // Valid weekly entry submits 7 days and collapses the form
        composeRule.onNodeWithTag("gig_payment_amount_input").performTextClearance()
        composeRule.onNodeWithTag("gig_payment_amount_input").performTextInput("395")
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("gig_payment_note_input"))
        composeRule.onNodeWithTag("gig_payment_note_input").performTextInput("Receipt #101")
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("gig_payment_submit_log_button"))
        composeRule.onNodeWithTag("gig_payment_submit_log_button").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(Triple(395L, 7, "Receipt #101")), logged)
        composeRule.onNodeWithText("Log Payment").assertIsDisplayed()
    }

    @Test
    fun `pay as you earn prepay chips update default amount and covered days on submit`() {
        val logged = mutableListOf<Triple<Long, Int, String>>()
        val app = GigLeaseApplication(
            applicationId = "ui_4",
            vehicleTitle = "2024 Nissan Sentra",
            planType = GigLeasePlanType.OWNERSHIP_PAY_AS_YOU_EARN.key,
            pickupSettlementConfirmed = true
        )

        composeRule.setContent {
            DriveLocalTheme {
                GigLeasePickupPaymentScreen(
                    application = app,
                    onSavePickupProgress = { _, _, _ -> },
                    onLogPayment = { amount, days, note -> logged += Triple(amount, days, note) },
                    onRemovePayment = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("gig_payment_toggle_log_form_button"))
        composeRule.onNodeWithTag("gig_payment_toggle_log_form_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("gig_paye_days_chip_3"))
        composeRule.onNodeWithTag("gig_paye_days_chip_3").performClick()
        composeRule.waitForIdle()

        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("gig_payment_submit_log_button"))
        composeRule.onNodeWithTag("gig_payment_submit_log_button").performClick()
        composeRule.waitForIdle()

        assertEquals(Triple(180L, 3, ""), logged.single())

        // Re-open and choose 7 days ($420)
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("gig_payment_toggle_log_form_button"))
        composeRule.onNodeWithTag("gig_payment_toggle_log_form_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("gig_paye_days_chip_7"))
        composeRule.onNodeWithTag("gig_paye_days_chip_7").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("gig_payment_submit_log_button"))
        composeRule.onNodeWithTag("gig_payment_submit_log_button").performClick()
        composeRule.waitForIdle()

        assertEquals(Triple(420L, 7, ""), logged.last())
    }

    @Test
    fun `payment history delete confirmation supports cancel and confirm removal`() {
        val removedIds = mutableListOf<String>()
        var dismissed = false
        val app = GigLeaseApplication(
            applicationId = "ui_5",
            vehicleTitle = "2023 Kia Forte",
            planType = GigLeasePlanType.LEASE_SIX_MONTH.key,
            pickupSettlementConfirmed = true,
            leasePaymentLogs = listOf(
                GigLeasePaymentLog(
                    paymentId = "pmt_alpha",
                    amountUsd = 415L,
                    daysCovered = 7,
                    paidDateIso = "2026-12-14",
                    referenceNote = "Week 1"
                ),
                GigLeasePaymentLog(
                    paymentId = "pmt_beta",
                    amountUsd = 415L,
                    daysCovered = 7,
                    paidDateIso = "2026-12-21",
                    referenceNote = "Week 2"
                )
            )
        )

        composeRule.setContent {
            DriveLocalTheme {
                GigLeasePickupPaymentScreen(
                    application = app,
                    onSavePickupProgress = { _, _, _ -> },
                    onLogPayment = { _, _, _ -> },
                    onRemovePayment = { removedIds += it },
                    onDismiss = { dismissed = true }
                )
            }
        }
        composeRule.waitForIdle()

        // Verify 6-month target weeks badge and history count
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasText("2/26 wks"))
        composeRule.onNodeWithText("2/26 wks").assertIsDisplayed()

        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("gig_payment_row_pmt_alpha"))
        composeRule.onNodeWithText("Recorded Payment History (2)").assertIsDisplayed()

        // Open delete dialog and cancel -> no callback
        composeRule.onNodeWithTag("gig_payment_delete_pmt_alpha").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Remove payment entry?").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()
        assertTrue(removedIds.isEmpty())

        // Open delete dialog and confirm -> callback invoked with exact id
        composeRule.onNodeWithTag("gig_payment_delete_pmt_alpha").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gig_payment_confirm_remove_button").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf("pmt_alpha"), removedIds)

        // Back button invokes onDismiss
        composeRule.onNodeWithTag("gig_pickup_back_button").performClick()
        composeRule.waitForIdle()
        assertTrue(dismissed)
    }

    // endregion
}
