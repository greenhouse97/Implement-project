package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AchExceptionDecision
import com.example.data.model.AchExceptionItem
import com.example.data.model.AchExceptionStatus
import com.example.data.model.BillItemVisualStatus
import com.example.data.model.BillingPaymentChannel
import com.example.data.model.BillingReminderConfig
import com.example.data.model.FlexiblePaymentSubmission
import com.example.data.model.GigLeaseApplication
import com.example.data.model.GigLeaseApplicationStatus
import com.example.data.model.GigLeaseBillingEngine
import com.example.data.model.GigLeasePaymentLog
import com.example.data.model.GigLeasePickupPaymentEngine
import com.example.data.model.GigLeasePlanType
import com.example.data.model.PaperMailPreferences
import com.example.data.model.PaperMailScope
import com.example.data.model.PaperMailStatus
import com.example.data.notification.GigLeaseBillingReminderScheduler
import com.example.ui.components.BillItemStatusChip
import com.example.ui.components.BillingRemindersCard
import com.example.ui.components.GigLeasePickupPaymentScreen
import com.example.ui.components.GigLeaseStatementPdfExporter
import com.example.ui.components.HomeGigLeaseShortcutCard
import com.example.ui.components.PickupPaymentTab
import com.example.ui.theme.DriveLocalTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class GigLeaseFlexibleBillingTest {

    @get:Rule
    val composeRule = createComposeRule()

    // region Pure Billing, Shortfall Rollover & ACH Exception Tests

    @Test
    fun `partial payment with insufficient funds rolls unpaid balance to next bill and flags ACH item`() {
        val app = GigLeaseApplication(
            applicationId = "flex_1",
            planType = GigLeasePlanType.OWNERSHIP_WEEKLY.key,
            pickupSettlementConfirmed = true
        )

        val result = GigLeaseBillingEngine.applyFlexiblePayment(
            application = app,
            submission = FlexiblePaymentSubmission(
                amountUsd = 120L,
                daysCovered = 2,
                channel = BillingPaymentChannel.EXTERNAL_ACH,
                declareInsufficientFunds = true,
                institutionLabel = "Chase Checking",
                bankLast4 = "4821",
                referenceNote = "Partial rent payment"
            ),
            todayIso = "2026-12-21",
            nowMillis = 1_700_000_000_000L
        )

        assertTrue(result.isSuccess)
        val outcome = result.getOrThrow()
        assertEquals(120L, outcome.newLog.amountUsd)
        assertEquals(275L, outcome.shortfallAddedUsd)
        assertEquals(275L, outcome.updatedCarriedShortfallUsd)
        assertEquals("4821", outcome.bankAccountLast4)
        assertEquals(1, outcome.updatedAchExceptionItems.size)
        val flagged = outcome.updatedAchExceptionItems.first()
        assertEquals(AchExceptionDecision.RETURN.key, flagged.decision)
        assertEquals(275L, flagged.rolledToNextBillUsd)

        val updatedApp = app.copy(carriedForwardShortfallUsd = outcome.updatedCarriedShortfallUsd)
        val summary = GigLeaseBillingEngine.calculateBillSummary(updatedApp)
        assertEquals(670L, summary.currentBillDueUsd)
        assertEquals(670L, summary.nextDueBillUsd)
    }

    @Test
    fun `zero dollar insufficient funds declaration rolls full period balance forward and anytime payment pays it down`() {
        val app = GigLeaseApplication(
            applicationId = "flex_2",
            planType = GigLeasePlanType.OWNERSHIP_WEEKLY.key,
            pickupSettlementConfirmed = true
        )

        val zeroRes = GigLeaseBillingEngine.applyFlexiblePayment(
            application = app,
            submission = FlexiblePaymentSubmission(
                amountUsd = 0L,
                daysCovered = 0,
                channel = BillingPaymentChannel.CASH,
                declareInsufficientFunds = true,
                institutionLabel = "",
                bankLast4 = "",
                referenceNote = "Waiting on rideshare payout"
            ),
            todayIso = "2026-12-21"
        )
        assertTrue(zeroRes.isSuccess)
        val afterZero = zeroRes.getOrThrow()
        assertEquals(0L, afterZero.newLog.amountUsd)
        assertEquals(0, afterZero.newLog.daysCovered)
        assertEquals(395L, afterZero.updatedCarriedShortfallUsd)
        assertEquals(0, afterZero.updatedAchExceptionItems.size)

        // Later extra payment without declaring insufficient funds reduces carried shortfall
        val catchUpApp = app.copy(carriedForwardShortfallUsd = afterZero.updatedCarriedShortfallUsd)
        val payDown = GigLeaseBillingEngine.applyFlexiblePayment(
            application = catchUpApp,
            submission = FlexiblePaymentSubmission(
                amountUsd = 200L,
                daysCovered = 3,
                channel = BillingPaymentChannel.DEBIT_CARD,
                declareInsufficientFunds = false,
                institutionLabel = "",
                bankLast4 = "",
                referenceNote = "Mid-week catchup"
            ),
            todayIso = "2026-12-22"
        ).getOrThrow()
        assertEquals(195L, payDown.updatedCarriedShortfallUsd)
    }

    @Test
    fun `raw multi-digit routing or account numbers are masked to last 4 digits and redacted in notes`() {
        assertEquals("6789", GigLeaseBillingEngine.sanitizeLast4("123456789"))
        assertEquals("Ref ****6789", GigLeaseBillingEngine.redactRawBankDigits("Ref 123456789"))
        assertTrue(GigLeaseBillingEngine.containsRawBankNumber("Routing 021000021"))
        val sanitizedLog = GigLeasePickupPaymentEngine.sanitizePaymentLog(
            GigLeasePaymentLog(
                amountUsd = 100L,
                daysCovered = 2,
                referenceNote = "Acct 987654321098",
                bankRefLast4 = "987654321098"
            )
        )
        assertEquals("1098", sanitizedLog.bankRefLast4)
        assertFalse(sanitizedLog.referenceNote.contains("987654321098"))
        assertTrue(sanitizedLog.referenceNote.contains("****1098"))
    }

    @Test
    fun `ach return to pay switch requires overdraft fee acceptance and clears rolled balance`() {
        val item = AchExceptionItem(
            itemId = "ach_item_1",
            institutionLabel = "Chase Checking",
            accountLast4 = "4821",
            amountUsd = 275L,
            decision = AchExceptionDecision.RETURN.key,
            overdraftFeeAccepted = false,
            rolledToNextBillUsd = 275L,
            status = AchExceptionStatus.FLAGGED.key
        )
        val app = GigLeaseApplication(
            applicationId = "flex_ach_1",
            carriedForwardShortfallUsd = 275L,
            achExceptionItems = listOf(item)
        )

        val missingOverdraft = GigLeaseBillingEngine.applyAchExceptionDecision(
            application = app,
            itemId = "ach_item_1",
            newDecision = AchExceptionDecision.PAY,
            acceptOverdraftFee = false
        )
        assertTrue(missingOverdraft.isFailure)

        val accepted = GigLeaseBillingEngine.applyAchExceptionDecision(
            application = app,
            itemId = "ach_item_1",
            newDecision = AchExceptionDecision.PAY,
            acceptOverdraftFee = true
        )
        assertTrue(accepted.isSuccess)
        val (updatedList, updatedCarry) = accepted.getOrThrow()
        assertEquals(0L, updatedCarry)
        assertEquals(AchExceptionDecision.PAY.key, updatedList.single().decision)
        assertEquals(AchExceptionStatus.DECISION_SAVED.key, updatedList.single().status)
        assertTrue(updatedList.single().overdraftFeeAccepted)
        assertEquals(0L, updatedList.single().rolledToNextBillUsd)
    }

    @Test
    fun `statement and legal pdf exporter writes valid pdf payload with billing and mail summary`() {
        val app = GigLeaseApplication(
            applicationId = "flex_pdf_1",
            vehicleTitle = "2023 Toyota Camry Hybrid",
            planType = GigLeasePlanType.OWNERSHIP_WEEKLY.key,
            carriedForwardShortfallUsd = 150L,
            paperMailEnabled = true,
            paperMailScope = PaperMailScope.BOTH.key,
            paperMailRecipient = "Jordan Driver",
            paperMailStreet = "456 Market St",
            paperMailCity = "Louisville",
            paperMailState = "KY",
            paperMailZip = "40202",
            paperMailStatus = PaperMailStatus.QUEUED.key,
            paperMailTrackingRef = "USPS-1234ABCD"
        )
        val packet = GigLeaseStatementPdfExporter.buildPacket(app, issuedIso = "2026-12-21")
        assertEquals(545L, packet.nextDueBillUsd)
        assertEquals("Queued for Print & Mail", packet.mailStatusLabel)

        val bytesOut = ByteArrayOutputStream()
        GigLeaseStatementPdfExporter.writeFallbackPdf14(packet, bytesOut)
        val pdfText = bytesOut.toByteArray().toString(Charsets.US_ASCII)
        assertTrue(pdfText.startsWith("%PDF-1.4"))
        assertTrue(pdfText.contains("2023 Toyota Camry Hybrid"))
        assertTrue(pdfText.contains("USPS-1234ABCD"))
    }

    // endregion

    // region Compose UI Tests

    @Test
    fun `flexible payment form allows insufficient funds partial rollover with masked bank suffix`() {
        val submissions = mutableListOf<FlexiblePaymentSubmission>()
        val app = GigLeaseApplication(
            applicationId = "ui_flex_1",
            vehicleTitle = "2023 Toyota Camry Hybrid",
            planType = GigLeasePlanType.OWNERSHIP_WEEKLY.key,
            pickupSettlementConfirmed = true
        )

        composeRule.setContent {
            DriveLocalTheme {
                GigLeasePickupPaymentScreen(
                    application = app,
                    onSavePickupProgress = { _, _, _ -> },
                    onLogPayment = { _, _, _ -> },
                    onRemovePayment = {},
                    onDismiss = {},
                    onLogFlexiblePayment = { submissions += it }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("gig_pickup_payments_list")
            .performScrollToNode(hasTestTag("gig_bill_summary_card"))
        composeRule.onNodeWithTag("gig_bill_current_due_value").assertIsDisplayed()

        composeRule.onNodeWithTag("gig_pickup_payments_list")
            .performScrollToNode(hasTestTag("gig_payment_toggle_log_form_button"))
        composeRule.onNodeWithTag("gig_payment_toggle_log_form_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("gig_pickup_payments_list")
            .performScrollToNode(hasTestTag("gig_payment_amount_input"))
        composeRule.onNodeWithTag("gig_payment_amount_input").performTextClearance()
        composeRule.onNodeWithTag("gig_payment_amount_input").performTextInput("120")

        composeRule.onNodeWithTag("gig_pickup_payments_list")
            .performScrollToNode(hasTestTag("gig_payment_bank_label_input"))
        composeRule.onNodeWithTag("gig_payment_bank_label_input").performTextInput("Chase Checking")
        composeRule.onNodeWithTag("gig_payment_bank_last4_input").performTextInput("482199")

        composeRule.onNodeWithTag("gig_pickup_payments_list")
            .performScrollToNode(hasTestTag("gig_payment_insufficient_funds_switch"))
        composeRule.onNodeWithTag("gig_payment_insufficient_funds_switch").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("gig_pickup_payments_list")
            .performScrollToNode(hasTestTag("gig_payment_rollover_preview_text"))
        composeRule.onNodeWithTag("gig_payment_rollover_preview_text").assertIsDisplayed()

        composeRule.onNodeWithTag("gig_pickup_payments_list")
            .performScrollToNode(hasTestTag("gig_payment_submit_log_button"))
        composeRule.onNodeWithTag("gig_payment_submit_log_button").performClick()
        composeRule.waitForIdle()

        val submitted = submissions.single()
        assertEquals(120L, submitted.amountUsd)
        assertTrue(submitted.declareInsufficientFunds)
        assertEquals(BillingPaymentChannel.EXTERNAL_ACH, submitted.channel)
        assertEquals("Chase Checking", submitted.institutionLabel)
        // Input caps at 4 digits
        assertEquals("4821", submitted.bankLast4)
    }

    @Test
    fun `ach return to pay decision workflow validates overdraft checkbox and clears rolled balance`() {
        val savedDecisions = mutableListOf<Pair<List<AchExceptionItem>, Long>>()
        val flagged = AchExceptionItem(
            itemId = "ach_1",
            institutionLabel = "Wells Fargo",
            accountLast4 = "9012",
            amountUsd = 275L,
            decision = AchExceptionDecision.RETURN.key,
            overdraftFeeAccepted = false,
            rolledToNextBillUsd = 275L,
            status = AchExceptionStatus.FLAGGED.key
        )
        val app = GigLeaseApplication(
            applicationId = "ui_ach_1",
            vehicleTitle = "2022 Honda Accord",
            carriedForwardShortfallUsd = 275L,
            achExceptionItems = listOf(flagged)
        )

        composeRule.setContent {
            DriveLocalTheme {
                GigLeasePickupPaymentScreen(
                    application = app,
                    onSavePickupProgress = { _, _, _ -> },
                    onLogPayment = { _, _, _ -> },
                    onRemovePayment = {},
                    onDismiss = {},
                    onSaveAchDecisions = { items, carry, _ ->
                        savedDecisions += items to carry
                    }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("gig_pickup_payments_list")
            .performScrollToNode(hasTestTag("gig_ach_item_ach_1"))
        composeRule.onNodeWithTag("gig_ach_item_ach_1").performClick()

        composeRule.onNodeWithTag("gig_pickup_payments_list")
            .performScrollToNode(hasTestTag("gig_ach_decision_pay_chip"))
        composeRule.onNodeWithTag("gig_ach_decision_pay_chip").performClick()
        composeRule.waitForIdle()

        // Try saving without accepting overdraft fees -> shows error
        composeRule.onNodeWithTag("gig_pickup_payments_list")
            .performScrollToNode(hasTestTag("gig_ach_save_decision_button"))
        composeRule.onNodeWithTag("gig_ach_save_decision_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gig_ach_error_text").assertIsDisplayed()
        assertTrue(savedDecisions.isEmpty())

        // Accept overdraft fees and save -> clears rolled shortfall
        composeRule.onNodeWithTag("gig_pickup_payments_list")
            .performScrollToNode(hasTestTag("gig_ach_overdraft_row"))
        composeRule.onNodeWithTag("gig_ach_overdraft_row").performClick()
        composeRule.onNodeWithTag("gig_pickup_payments_list")
            .performScrollToNode(hasTestTag("gig_ach_save_decision_button"))
        composeRule.onNodeWithTag("gig_ach_save_decision_button").performClick()
        composeRule.waitForIdle()

        val (items, carry) = savedDecisions.single()
        assertEquals(0L, carry)
        assertEquals(AchExceptionDecision.PAY.key, items.single().decision)
        assertTrue(items.single().overdraftFeeAccepted)
    }

    @Test
    fun `paper mail preferences request queues delivery and opens printable legal pdf dialog`() {
        val mailSaves = mutableListOf<PaperMailPreferences>()
        val app = GigLeaseApplication(
            applicationId = "ui_mail_1",
            vehicleTitle = "2023 Hyundai Elantra",
            streetAddress = "742 Evergreen Ter",
            city = "Louisville",
            stateCode = "KY",
            zipCode = "40202"
        )

        composeRule.setContent {
            DriveLocalTheme {
                GigLeasePickupPaymentScreen(
                    application = app,
                    onSavePickupProgress = { _, _, _ -> },
                    onLogPayment = { _, _, _ -> },
                    onRemovePayment = {},
                    onDismiss = {},
                    onSavePaperMail = { prefs, _ -> mailSaves += prefs }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gig_pickup_tab_STATEMENTS_MAIL").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("gig_pickup_statements_list")
            .performScrollToNode(hasTestTag("gig_paper_mail_switch"))
        composeRule.onNodeWithTag("gig_paper_mail_switch").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("gig_pickup_statements_list")
            .performScrollToNode(hasTestTag("gig_paper_recipient_input"))
        composeRule.onNodeWithTag("gig_paper_recipient_input").performTextReplacement("Jordan Driver")

        composeRule.onNodeWithTag("gig_pickup_statements_list")
            .performScrollToNode(hasTestTag("gig_paper_request_button"))
        composeRule.onNodeWithTag("gig_paper_request_button").performClick()
        composeRule.waitForIdle()

        val saved = mailSaves.single()
        assertTrue(saved.paperMailEnabled)
        assertEquals(PaperMailStatus.QUEUED, saved.status)
        assertTrue(saved.trackingRef.startsWith("USPS-"))
        assertEquals("742 Evergreen Ter", saved.street)

        // Open PDF preview dialog
        composeRule.onNodeWithTag("gig_pickup_statements_list")
            .performScrollToNode(hasTestTag("gig_paper_preview_pdf_button"))
        composeRule.onNodeWithTag("gig_paper_preview_pdf_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("gig_statement_pdf_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Printable Bill & Legal PDF").assertIsDisplayed()
        composeRule.onNodeWithTag("gig_statement_pdf_close_button").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `resolveBillItemStatus maps paid, rolled shortfall, and pending ach cutoff statuses`() {
        val paidLog = GigLeasePaymentLog(
            paymentId = "p_paid",
            amountUsd = 260L,
            daysCovered = 7,
            paidDateIso = "2025-05-01",
            paymentChannel = BillingPaymentChannel.DEBIT_CARD.key,
            shortfallRolledUsd = 0L,
            insufficientFundsDeclared = false
        )
        val cashShortfallLog = GigLeasePaymentLog(
            paymentId = "p_cash_roll",
            amountUsd = 100L,
            daysCovered = 3,
            paidDateIso = "2025-05-02",
            paymentChannel = BillingPaymentChannel.CASH.key,
            shortfallRolledUsd = 160L,
            insufficientFundsDeclared = true
        )
        val achShortfallLog = GigLeasePaymentLog(
            paymentId = "p_ach_pending",
            amountUsd = 80L,
            daysCovered = 2,
            paidDateIso = "2025-05-03",
            paymentChannel = BillingPaymentChannel.EXTERNAL_ACH.key,
            shortfallRolledUsd = 180L,
            insufficientFundsDeclared = true,
            bankRefLast4 = "4821"
        )
        val flaggedAch = AchExceptionItem(
            itemId = "ach_flag",
            institutionLabel = "Chase Checking",
            accountLast4 = "4821",
            amountUsd = 180L,
            decision = AchExceptionDecision.RETURN.key,
            status = AchExceptionStatus.FLAGGED.key
        )
        val paidAch = flaggedAch.copy(
            decision = AchExceptionDecision.PAY.key,
            overdraftFeeAccepted = true,
            rolledToNextBillUsd = 0L,
            status = AchExceptionStatus.DECISION_SAVED.key
        )
        val rolledAch = flaggedAch.copy(
            decision = AchExceptionDecision.RETURN.key,
            rolledToNextBillUsd = 180L,
            status = AchExceptionStatus.ROLLED_TO_NEXT_BILL.key
        )

        assertEquals(
            BillItemVisualStatus.PAID_IN_FULL,
            GigLeaseBillingEngine.resolveBillItemStatus(paidLog, listOf(flaggedAch))
        )
        assertEquals(
            BillItemVisualStatus.SHORTFALL_ROLLED_OVER,
            GigLeaseBillingEngine.resolveBillItemStatus(cashShortfallLog, listOf(flaggedAch))
        )
        assertEquals(
            BillItemVisualStatus.PENDING_ACH_CUTOFF,
            GigLeaseBillingEngine.resolveBillItemStatus(achShortfallLog, listOf(flaggedAch))
        )
        assertEquals(
            BillItemVisualStatus.PAID_IN_FULL,
            GigLeaseBillingEngine.resolveBillItemStatus(achShortfallLog, listOf(paidAch))
        )
        assertEquals(
            BillItemVisualStatus.SHORTFALL_ROLLED_OVER,
            GigLeaseBillingEngine.resolveBillItemStatus(achShortfallLog, listOf(rolledAch))
        )
        assertEquals(
            BillItemVisualStatus.SHORTFALL_ROLLED_OVER,
            GigLeaseBillingEngine.resolveAchItemVisualStatus(
                flaggedAch.copy(
                    decision = AchExceptionDecision.RETURN.key,
                    status = AchExceptionStatus.DECISION_SAVED.key
                )
            )
        )
    }

    @Test
    fun `bill items list renders visual status chips, filters by status, and crossfades on ACH approval`() {
        val paidLog = GigLeasePaymentLog(
            paymentId = "log_paid",
            amountUsd = 260L,
            daysCovered = 7,
            paidDateIso = "2025-05-01",
            paymentChannel = BillingPaymentChannel.DEBIT_CARD.key
        )
        val rolledLog = GigLeasePaymentLog(
            paymentId = "log_rolled",
            amountUsd = 100L,
            daysCovered = 3,
            paidDateIso = "2025-05-02",
            paymentChannel = BillingPaymentChannel.CASH.key,
            shortfallRolledUsd = 160L,
            insufficientFundsDeclared = true
        )
        val achPendingLog = GigLeasePaymentLog(
            paymentId = "log_ach",
            amountUsd = 80L,
            daysCovered = 2,
            paidDateIso = "2025-05-03",
            paymentChannel = BillingPaymentChannel.EXTERNAL_ACH.key,
            shortfallRolledUsd = 180L,
            insufficientFundsDeclared = true,
            bankRefLast4 = "4821"
        )
        val flaggedAch = AchExceptionItem(
            itemId = "ach_pending_1",
            institutionLabel = "Chase Checking",
            accountLast4 = "4821",
            amountUsd = 180L,
            decision = AchExceptionDecision.RETURN.key,
            rolledToNextBillUsd = 180L,
            status = AchExceptionStatus.FLAGGED.key
        )

        var currentApp by mutableStateOf(
            GigLeaseApplication(
                applicationId = "ui_chips_1",
                vehicleTitle = "2023 Toyota Camry",
                carriedForwardShortfallUsd = 340L,
                leasePaymentLogs = listOf(paidLog, rolledLog, achPendingLog),
                achExceptionItems = listOf(flaggedAch)
            )
        )

        composeRule.setContent {
            DriveLocalTheme {
                GigLeasePickupPaymentScreen(
                    application = currentApp,
                    onSavePickupProgress = { _, _, _ -> },
                    onLogPayment = { _, _, _ -> },
                    onRemovePayment = {},
                    onDismiss = {},
                    onSaveAchDecisions = { items, carry, _ ->
                        currentApp = currentApp.copy(
                            achExceptionItems = items,
                            carriedForwardShortfallUsd = carry
                        )
                    }
                )
            }
        }
        composeRule.waitForIdle()

        // Verify all 3 status chips appear on their respective bill items
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("gig_payment_row_log_paid"))
        composeRule.onNodeWithTag("gig_bill_item_status_chip_log_paid").assertIsDisplayed()
        composeRule.onNodeWithTag("gig_bill_item_status_text_log_paid", useUnmergedTree = true)
            .assertTextEquals("Paid in Full")

        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("gig_payment_row_log_rolled"))
        composeRule.onNodeWithTag("gig_bill_item_status_chip_log_rolled").assertIsDisplayed()
        composeRule.onNodeWithTag("gig_bill_item_status_text_log_rolled", useUnmergedTree = true)
            .assertTextEquals("Shortfall Rolled Over")

        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("gig_payment_row_log_ach"))
        composeRule.onNodeWithTag("gig_bill_item_status_chip_log_ach").assertIsDisplayed()
        composeRule.onNodeWithTag("gig_bill_item_status_text_log_ach", useUnmergedTree = true)
            .assertTextEquals("Pending ACH Cutoff")

        // Filter to Pending ACH Cutoff only
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("gig_bill_filter_PENDING_ACH_CUTOFF"))
        composeRule.onNodeWithTag("gig_bill_filter_PENDING_ACH_CUTOFF").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("gig_payment_row_log_ach").assertIsDisplayed()
        composeRule.onNodeWithTag("gig_payment_row_log_paid").assertDoesNotExist()
        composeRule.onNodeWithTag("gig_payment_row_log_rolled").assertDoesNotExist()

        // Reset filter to All
        composeRule.onNodeWithTag("gig_bill_filter_ALL").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("gig_payment_row_log_paid"))
        composeRule.onNodeWithTag("gig_payment_row_log_paid").assertIsDisplayed()

        // Approve ACH item as PAY -> status chip crossfades to Paid in Full
        currentApp = currentApp.copy(
            achExceptionItems = listOf(
                flaggedAch.copy(
                    decision = AchExceptionDecision.PAY.key,
                    overdraftFeeAccepted = true,
                    rolledToNextBillUsd = 0L,
                    status = AchExceptionStatus.DECISION_SAVED.key
                )
            ),
            carriedForwardShortfallUsd = 160L
        )
        composeRule.waitForIdle()

        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("gig_payment_row_log_ach"))
        composeRule.onNodeWithTag("gig_bill_item_status_text_log_ach", useUnmergedTree = true)
            .assertTextEquals("Paid in Full")
    }

    @Test
    fun `status chip completes spring and color crossfade cleanly between Pending ACH Cutoff and Paid in Full`() {
        var chipStatus by mutableStateOf(BillItemVisualStatus.PENDING_ACH_CUTOFF)

        composeRule.setContent {
            DriveLocalTheme {
                BillItemStatusChip(
                    status = chipStatus,
                    chipTag = "spring_chip",
                    textTag = "spring_chip_text"
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("spring_chip_text", useUnmergedTree = true)
            .assertTextEquals("Pending ACH Cutoff")

        // Step mid-transition Pending ACH Cutoff -> Paid in Full
        composeRule.mainClock.autoAdvance = false
        try {
            chipStatus = BillItemVisualStatus.PAID_IN_FULL
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.mainClock.advanceTimeBy(180)
            composeRule.onNodeWithTag("spring_chip").assertIsDisplayed()
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("spring_chip_text", useUnmergedTree = true)
            .assertTextEquals("Paid in Full")

        // Step mid-transition Paid in Full -> Pending ACH Cutoff
        composeRule.mainClock.autoAdvance = false
        try {
            chipStatus = BillItemVisualStatus.PENDING_ACH_CUTOFF
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.mainClock.advanceTimeBy(180)
            composeRule.onNodeWithTag("spring_chip").assertIsDisplayed()
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("spring_chip_text", useUnmergedTree = true)
            .assertTextEquals("Pending ACH Cutoff")
    }

    @Test
    fun `comprehensive monthly statement packet includes all rollovers, unclipped history, and multi-page pdf`() {
        val decLogs = (1..10).map { idx ->
            GigLeasePaymentLog(
                paymentId = "dec_$idx",
                amountUsd = if (idx % 3 == 0) 150L else 395L,
                daysCovered = if (idx % 3 == 0) 3 else 7,
                paidDateIso = String.format("2026-12-%02d", idx),
                paymentChannel = if (idx % 2 == 0) BillingPaymentChannel.EXTERNAL_ACH.key else BillingPaymentChannel.DEBIT_CARD.key,
                shortfallRolledUsd = if (idx % 3 == 0) 245L else 0L,
                insufficientFundsDeclared = idx % 3 == 0,
                bankRefLast4 = if (idx % 2 == 0) "4821" else ""
            )
        }
        val novLogs = (1..4).map { idx ->
            GigLeasePaymentLog(
                paymentId = "nov_$idx",
                amountUsd = 395L,
                daysCovered = 7,
                paidDateIso = String.format("2026-11-%02d", idx),
                paymentChannel = BillingPaymentChannel.CASH.key
            )
        }
        val achItem = AchExceptionItem(
            itemId = "ach_stmt_1",
            institutionLabel = "Chase Checking",
            accountLast4 = "4821",
            amountUsd = 245L,
            decision = AchExceptionDecision.RETURN.key,
            rolledToNextBillUsd = 245L,
            status = AchExceptionStatus.FLAGGED.key
        )
        val app = GigLeaseApplication(
            applicationId = "stmt_full_1",
            vehicleTitle = "2024 Honda Civic",
            planType = GigLeasePlanType.OWNERSHIP_WEEKLY.key,
            carriedForwardShortfallUsd = 245L,
            lastShortfallNote = "Paid \$150 on 2026-12-09; \$245 rolled to next bill.",
            insufficientFundsDeclaredAtIso = "2026-12-09",
            leasePaymentLogs = decLogs + novLogs,
            achExceptionItems = listOf(achItem),
            paperMailEnabled = true,
            paperMailScope = PaperMailScope.BOTH.key,
            paperMailRecipient = "Jordan Driver",
            paperMailStreet = "456 Market St",
            paperMailCity = "Louisville",
            paperMailState = "KY",
            paperMailZip = "40202",
            paperMailStatus = PaperMailStatus.MAILED.key,
            paperMailTrackingRef = "USPS-9988AABB",
            paperMailUpdatedIso = "2026-12-20"
        )

        val periods = GigLeaseBillingEngine.availableStatementPeriods(app, todayIso = "2026-12-21")
        assertTrue(periods.any { it.key == "2026-12" && it.label == "December 2026" })
        assertTrue(periods.any { it.key == "2026-11" && it.label == "November 2026" })
        assertTrue(periods.any { it.key == "ALL" })

        val decPacket = GigLeaseStatementPdfExporter.buildPacket(
            application = app,
            issuedIso = "2026-12-21",
            statementPeriodKey = "2026-12"
        )
        assertEquals(10, decPacket.periodPaymentCount)
        assertEquals(10, decPacket.recentPaymentLines.size) // Unclipped (no 6-item cap)
        assertEquals(735L, decPacket.periodShortfallRolledUsd) // 3 shortfall entries * 245
        assertTrue(decPacket.shortfallRolloverLines.size >= 3)
        assertTrue(decPacket.mailingTrackingLines.any { it.contains("USPS-9988AABB") })
        assertTrue(decPacket.mailingTrackingLines.any { it.contains("Mailed via USPS") })

        val allPacket = GigLeaseStatementPdfExporter.buildPacket(
            application = app,
            issuedIso = "2026-12-21",
            statementPeriodKey = "ALL"
        )
        assertEquals(14, allPacket.periodPaymentCount)
        assertEquals(14, allPacket.recentPaymentLines.size)

        val bytesOut = ByteArrayOutputStream()
        GigLeaseStatementPdfExporter.writeFallbackPdf14(allPacket, bytesOut)
        val pdfText = bytesOut.toByteArray().toString(Charsets.US_ASCII)
        assertTrue(pdfText.startsWith("%PDF-1.4"))
        assertTrue(pdfText.contains("2026-11-04"))
        assertTrue(pdfText.contains("2026-12-10"))
        assertTrue(pdfText.contains("USPS-9988AABB"))
        assertTrue(pdfText.contains("Page 2 of"))
    }

    @Test
    fun `monthly statement card allows period switching and opens comprehensive pdf preview`() {
        val app = GigLeaseApplication(
            applicationId = "ui_stmt_1",
            vehicleTitle = "2024 Toyota Corolla",
            planType = GigLeasePlanType.OWNERSHIP_WEEKLY.key,
            carriedForwardShortfallUsd = 180L,
            lastShortfallNote = "Paid \$215 on 2026-12-10; \$180 added to next bill.",
            insufficientFundsDeclaredAtIso = "2026-12-10",
            leasePaymentLogs = listOf(
                GigLeasePaymentLog(
                    paymentId = "dec_p1",
                    amountUsd = 215L,
                    daysCovered = 4,
                    paidDateIso = "2026-12-10",
                    paymentChannel = BillingPaymentChannel.EXTERNAL_ACH.key,
                    shortfallRolledUsd = 180L,
                    insufficientFundsDeclared = true,
                    bankRefLast4 = "4821"
                ),
                GigLeasePaymentLog(
                    paymentId = "nov_p1",
                    amountUsd = 395L,
                    daysCovered = 7,
                    paidDateIso = "2026-11-15",
                    paymentChannel = BillingPaymentChannel.DEBIT_CARD.key
                )
            ),
            paperMailEnabled = true,
            paperMailScope = PaperMailScope.BOTH.key,
            paperMailRecipient = "Jordan Driver",
            paperMailStreet = "456 Market St",
            paperMailCity = "Louisville",
            paperMailState = "KY",
            paperMailZip = "40202",
            paperMailStatus = PaperMailStatus.QUEUED.key,
            paperMailTrackingRef = "USPS-5566CCDD",
            paperMailUpdatedIso = "2026-12-20"
        )

        composeRule.setContent {
            DriveLocalTheme {
                GigLeasePickupPaymentScreen(
                    application = app,
                    onSavePickupProgress = { _, _, _ -> },
                    onLogPayment = { _, _, _ -> },
                    onRemovePayment = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gig_pickup_tab_STATEMENTS_MAIL").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("gig_pickup_statements_list")
            .performScrollToNode(hasTestTag("gig_monthly_statement_card"))
        composeRule.onNodeWithTag("gig_monthly_statement_card").assertIsDisplayed()

        // Switch to All Months period chip
        composeRule.onNodeWithTag("gig_pickup_statements_list")
            .performScrollToNode(hasTestTag("gig_monthly_period_chip_ALL"))
        composeRule.onNodeWithTag("gig_monthly_period_chip_ALL").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gig_monthly_statement_period_badge", useUnmergedTree = true)
            .assertTextEquals("Full Statement History")

        // Open Preview PDF dialog
        composeRule.onNodeWithTag("gig_pickup_statements_list")
            .performScrollToNode(hasTestTag("gig_monthly_statement_preview_button"))
        composeRule.onNodeWithTag("gig_monthly_statement_preview_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("gig_statement_pdf_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("gig_statement_pdf_rollovers_section").assertIsDisplayed()
        composeRule.onNodeWithTag("gig_statement_pdf_payments_section").assertIsDisplayed()
        composeRule.onNodeWithTag("gig_statement_pdf_mailing_section").assertIsDisplayed()
        composeRule.onNodeWithTag("gig_statement_pdf_download_button").assertIsDisplayed()
        composeRule.onNodeWithTag("gig_statement_pdf_save_button").assertIsDisplayed()
        composeRule.onNodeWithTag("gig_statement_pdf_close_button").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `reminder engine computes ACH cutoff and due date payloads and scheduler persists config`() {
        val app = GigLeaseApplication(
            applicationId = "rem_unit_1",
            vehicleTitle = "2024 Kia Niro",
            planType = GigLeasePlanType.OWNERSHIP_WEEKLY.key,
            carriedForwardShortfallUsd = 140L,
            achExceptionItems = listOf(
                AchExceptionItem(
                    itemId = "ach_r1",
                    institutionLabel = "Chase Checking",
                    accountLast4 = "4821",
                    amountUsd = 140L,
                    status = AchExceptionStatus.FLAGGED.key
                )
            )
        )

        val now = 1_766_000_000_000L
        val nextCutoff = GigLeaseBillingEngine.nextAchCutoffReminderMillis(nowMillis = now, hourOfDay = 12, minute = 0)
        val nextDue = GigLeaseBillingEngine.nextDueDateReminderMillis(app, nowMillis = now)
        assertTrue(nextCutoff > now)
        assertTrue(nextDue > now)

        val (achTitle, achBody) = GigLeaseBillingEngine.buildAchCutoffReminderPayload(app)
        assertTrue(achTitle.contains("ACH Cutoff Action Needed (1)"))
        assertTrue(achBody.contains("Chase Checking ..4821"))

        val (dueTitle, dueBody) = GigLeaseBillingEngine.buildDueDateReminderPayload(app)
        assertTrue(dueTitle.contains("Payment Due Reminder"))
        assertTrue(dueBody.contains("\$140 carried shortfall"))

        assertEquals(PaperMailStatus.QUEUED, PaperMailStatus.NOT_REQUESTED.nextSimulatedStatus())
        assertEquals(PaperMailStatus.MAILED, PaperMailStatus.QUEUED.nextSimulatedStatus())
        assertEquals(PaperMailStatus.DELIVERED, PaperMailStatus.MAILED.nextSimulatedStatus())

        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val updatedCfg = BillingReminderConfig(
            dailyAchCutoffEnabled = false,
            dueDateReminderEnabled = true,
            cutoffReminderHour = 11,
            cutoffReminderMinute = 30
        )
        GigLeaseBillingReminderScheduler.saveConfig(context, app, updatedCfg)
        val loaded = GigLeaseBillingReminderScheduler.loadConfig(context, app.effectiveId())
        assertEquals(false, loaded.dailyAchCutoffEnabled)
        assertEquals(true, loaded.dueDateReminderEnabled)
        assertEquals(11, loaded.cutoffReminderHour)
        assertEquals(30, loaded.cutoffReminderMinute)
    }

    @Test
    fun `billing reminders card toggles alerts and triggers test reminder preview`() {
        val app = GigLeaseApplication(
            applicationId = "rem_ui_1",
            vehicleTitle = "2023 Toyota Corolla",
            carriedForwardShortfallUsd = 95L
        )
        composeRule.setContent {
            DriveLocalTheme {
                BillingRemindersCard(application = app)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("gig_billing_reminders_card").assertIsDisplayed()
        composeRule.onNodeWithTag("gig_reminder_ach_switch").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gig_reminder_feedback_text").assertIsDisplayed()

        composeRule.onNodeWithTag("gig_reminder_send_test_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gig_reminder_feedback_text").assertIsDisplayed()
    }

    @Test
    fun `usps timeline simulation advances delivery milestones through queued, mailed, delivered, and reset`() {
        var currentApp by mutableStateOf(
            GigLeaseApplication(
                applicationId = "ui_usps_sim_1",
                vehicleTitle = "2024 Toyota Prius",
                paperMailRecipient = "Jordan Driver",
                streetAddress = "742 Evergreen Ter",
                city = "Louisville",
                stateCode = "KY",
                zipCode = "40202",
                paperMailStatus = PaperMailStatus.NOT_REQUESTED.key
            )
        )

        composeRule.setContent {
            DriveLocalTheme {
                GigLeasePickupPaymentScreen(
                    application = currentApp,
                    onSavePickupProgress = { _, _, _ -> },
                    onLogPayment = { _, _, _ -> },
                    onRemovePayment = {},
                    onDismiss = {},
                    initialTab = PickupPaymentTab.STATEMENTS_MAIL,
                    onSavePaperMail = { prefs, _ ->
                        currentApp = currentApp.copy(
                            paperMailEnabled = prefs.paperMailEnabled,
                            paperMailStatus = prefs.status.key,
                            paperMailTrackingRef = prefs.trackingRef,
                            paperMailUpdatedIso = prefs.updatedIso
                        )
                    }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("gig_pickup_statements_list")
            .performScrollToNode(hasTestTag("gig_paper_simulate_next_button"))
        composeRule.onNodeWithTag("gig_paper_timeline").assertIsDisplayed()
        composeRule.onNodeWithTag("gig_paper_status_text", useUnmergedTree = true)
            .assertTextEquals("Not Requested")

        // Step 1: Not Requested -> Queued for Print & Mail
        composeRule.onNodeWithTag("gig_paper_simulate_next_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gig_paper_status_text", useUnmergedTree = true)
            .assertTextEquals("Queued for Print & Mail")

        // Step 2: Queued -> Mailed via USPS
        composeRule.onNodeWithTag("gig_paper_simulate_next_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gig_paper_status_text", useUnmergedTree = true)
            .assertTextEquals("Mailed via USPS")

        // Step 3: Mailed -> Delivered
        composeRule.onNodeWithTag("gig_paper_simulate_next_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gig_paper_status_text", useUnmergedTree = true)
            .assertTextEquals("Delivered")

        // Reset back to Not Requested
        composeRule.onNodeWithTag("gig_paper_simulate_reset_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gig_paper_status_text", useUnmergedTree = true)
            .assertTextEquals("Not Requested")

        // Verify simulated badge is clearly shown
        composeRule.onNodeWithTag("gig_paper_simulation_badge").assertIsDisplayed()

        // Switch document scope to Legal Notices
        composeRule.onNodeWithTag("gig_pickup_statements_list")
            .performScrollToNode(hasTestTag("gig_paper_scope_chip_LEGAL"))
        composeRule.onNodeWithTag("gig_paper_scope_chip_LEGAL").performClick()
        composeRule.waitForIdle()

        // Tap milestone step directly to jump to Mailed via USPS and auto-expand its details
        composeRule.onNodeWithTag("gig_pickup_statements_list")
            .performScrollToNode(hasTestTag("gig_paper_step_MAILED"))
        composeRule.onNodeWithTag("gig_paper_step_MAILED").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gig_paper_status_text", useUnmergedTree = true)
            .assertTextEquals("Mailed via USPS")
        composeRule.onNodeWithTag("gig_pickup_statements_list")
            .performScrollToNode(hasTestTag("gig_paper_event_MAILED"))
        composeRule.onNodeWithTag("gig_paper_event_MAILED").assertIsDisplayed()
        composeRule.onNodeWithTag("gig_paper_event_postmark_MAILED", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("gig_paper_event_facility_note_MAILED", useUnmergedTree = true).assertIsDisplayed()

        // Tap another step card directly (QUEUED) to expand it and collapse MAILED
        composeRule.onNodeWithTag("gig_pickup_statements_list")
            .performTouchInput { swipeUp(startY = bottom * 0.75f, endY = bottom * 0.35f) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gig_paper_event_QUEUED").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gig_paper_event_details_QUEUED", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("gig_paper_event_postmark_QUEUED", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("gig_paper_event_facility_note_QUEUED", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("gig_paper_event_details_MAILED", useUnmergedTree = true).assertDoesNotExist()

        // Tap QUEUED again to collapse
        composeRule.onNodeWithTag("gig_paper_event_QUEUED").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gig_paper_event_details_QUEUED", useUnmergedTree = true).assertDoesNotExist()

        // Toggle scan history feed off and back on
        composeRule.onNodeWithTag("gig_pickup_statements_list")
            .performScrollToNode(hasTestTag("gig_paper_scan_history_toggle"))
        composeRule.onNodeWithTag("gig_paper_scan_history_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gig_paper_scan_history").assertDoesNotExist()
        composeRule.onNodeWithTag("gig_paper_scan_history_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gig_pickup_statements_list")
            .performScrollToNode(hasTestTag("gig_paper_scan_history"))
        composeRule.onNodeWithTag("gig_paper_scan_history").assertIsDisplayed()
    }

    @Test
    fun `usps timeline event builder adapts ETA and descriptions to scope and city`() {
        val legalPrefs = PaperMailPreferences(
            paperMailEnabled = true,
            scope = PaperMailScope.LEGAL,
            recipient = "Jordan Driver",
            street = "100 Main St",
            unit = "",
            city = "Austin",
            stateCode = "TX",
            zipCode = "78701",
            status = PaperMailStatus.MAILED,
            trackingRef = "USPS-TX99",
            updatedIso = "2026-12-22"
        )
        val events = GigLeaseBillingEngine.buildUspsTimelineEvents(legalPrefs)
        assertEquals(4, events.size)
        assertTrue(events[1].detail.contains("Legal Notices"))
        assertTrue(events[2].isCurrent)
        assertTrue(events[2].detail.contains("Austin, TX"))
        assertTrue(events[2].postmarkTimestamp.contains("Postmarked"))
        assertTrue(events[2].sortingFacilityNote.contains("78701"))
        assertTrue(events[2].processingCode.contains("TX"))
        assertTrue(events[1].sortingFacilityNote.contains("IMb") || events[1].sortingFacilityNote.contains("Intelligent Mail Barcode"))
        assertTrue(GigLeaseBillingEngine.estimatedUspsDeliveryLabel(legalPrefs).contains("Austin, TX"))
    }

    @Test
    fun `home shortcut card opens directly into Payments & ACH and Statements & Mail tabs`() {
        val openedTabs = mutableListOf<PickupPaymentTab>()
        val approvedApp = GigLeaseApplication(
            applicationId = "home_shortcut_1",
            status = GigLeaseApplicationStatus.APPROVED.key,
            vehicleTitle = "2024 Honda Accord Hybrid",
            carriedForwardShortfallUsd = 120L,
            paperMailStatus = PaperMailStatus.MAILED.key,
            paperMailTrackingRef = "USPS-1234ABCD"
        )

        composeRule.setContent {
            DriveLocalTheme {
                HomeGigLeaseShortcutCard(
                    applications = listOf(approvedApp),
                    onOpenPickupPayments = { _, tab -> openedTabs += tab },
                    onOpenTracker = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_gig_lease_shortcut_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_gig_lease_open_pdf_button").assertTextContains("Mail · Mailed")
        composeRule.onNodeWithTag("home_gig_lease_open_pickup_button").assertTextContains("Pickup 0/5")
        composeRule.onNodeWithTag("home_gig_lease_header_shortcut").performClick()
        composeRule.onNodeWithTag("home_gig_lease_open_payments_button").performClick()
        composeRule.onNodeWithTag("home_gig_lease_open_pdf_button").performClick()
        composeRule.onNodeWithTag("home_gig_lease_open_pickup_button").performClick()

        assertEquals(
            listOf(
                PickupPaymentTab.PAYMENTS,
                PickupPaymentTab.PAYMENTS,
                PickupPaymentTab.STATEMENTS_MAIL,
                PickupPaymentTab.PICKUP_PLAN
            ),
            openedTabs
        )
    }

    // endregion
}
