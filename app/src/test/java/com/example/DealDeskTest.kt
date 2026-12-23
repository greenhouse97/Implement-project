package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.data.model.CarListing
import com.example.data.model.DealDeskEngine
import com.example.data.model.DealDeskStatus
import com.example.data.model.DealOfferDraftInput
import com.example.data.model.DealPartyRole
import com.example.data.model.InstallmentPromissoryNoteEngine
import com.example.data.model.MarketplaceConstants
import com.example.ui.components.DealDeskBannerCard
import com.example.ui.components.DealDeskSheetBody
import com.example.ui.theme.DriveLocalTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class DealDeskTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val baseNow = 1_750_000_000_000L
    private val sampleListing = CarListing(
        id = "listing_ioniq",
        sellerId = "seller_1",
        sellerName = "Alice M.",
        title = "2023 Hyundai Ioniq 5 SEL",
        make = "Hyundai",
        model = "Ioniq 5",
        year = 2023L,
        price = 30_000L,
        vin = "KM8KRDAF5PU123456",
        status = "active"
    )

    private fun draftInput(
        price: Long = 28_500L,
        deposit: Long = 3_500L,
        pickupOffsetDays: Int = 5,
        cleanTitleContingency: Boolean = true,
        rollover: Boolean = true,
        cadence: String = InstallmentPromissoryNoteEngine.CADENCE_MONTHLY,
        termMonths: Int = 24,
        expiresAt: Long = baseNow + 24L * 3600_000L,
        notes: String = "Includes pre-purchase title verification"
    ): DealOfferDraftInput {
        val pickupMs = baseNow + pickupOffsetDays * 24L * 3600_000L
        return DealOfferDraftInput(
            proposedPriceUsd = price,
            depositAmountUsd = deposit,
            pickupDateEpochMs = pickupMs,
            pickupDateLabel = DealDeskEngine.formatDateLabel(pickupMs),
            cleanTitleContingency = cleanTitleContingency,
            titleContingencyNote = if (cleanTitleContingency) "State DMV lien release verified before pickup" else "",
            paymentPlanRolloverEnabled = rollover,
            cadence = cadence,
            termMonths = termMonths,
            expiresAtEpochMs = expiresAt,
            notes = notes
        )
    }

    @Test
    fun depositCreditReducesRemainingBalanceAndDrivesRolloverSchedule() {
        val summary = DealDeskEngine.calculatePaymentScheduleSummary(
            proposedPriceUsd = 28_500L,
            depositAmountUsd = 3_500L,
            rolloverEnabled = true,
            cadence = InstallmentPromissoryNoteEngine.CADENCE_MONTHLY,
            termMonths = 24,
            startEpochMs = baseNow
        )

        assertEquals(28_500L, summary.agreedPriceUsd)
        assertEquals(3_500L, summary.creditedDepositUsd)
        assertEquals(25_000L, summary.remainingBalanceUsd)
        assertTrue(summary.depositCreditedTowardPrice)
        assertEquals(24, summary.installmentCount)
        assertNotNull(summary.illustrativeSchedule)

        val directSchedule = InstallmentPromissoryNoteEngine.calculateSchedule(
            vehiclePriceUsd = 28_500L,
            downPaymentUsd = 3_500L,
            termMonths = 24,
            cadence = InstallmentPromissoryNoteEngine.CADENCE_MONTHLY,
            startEpochMillis = baseNow
        )
        assertEquals(directSchedule.periodicInstallmentAmountUsd, summary.periodicInstallmentUsd)
        assertEquals(directSchedule.principalFinancedUsd, summary.remainingBalanceUsd)

        // Biweekly cadence reuses shared marketplace cadence list
        assertTrue(InstallmentPromissoryNoteEngine.CADENCE_BIWEEKLY in MarketplaceConstants.INSTALLMENT_CADENCES)
        val biweeklySummary = DealDeskEngine.calculatePaymentScheduleSummary(
            proposedPriceUsd = 20_000L,
            depositAmountUsd = 2_000L,
            rolloverEnabled = true,
            cadence = InstallmentPromissoryNoteEngine.CADENCE_BIWEEKLY,
            termMonths = 12,
            startEpochMs = baseNow
        )
        assertEquals(18_000L, biweeklySummary.remainingBalanceUsd)
        assertEquals(26, biweeklySummary.installmentCount)

        // Full deposit equals price -> $0 remaining balance and 0 installments
        val paidInFullSummary = DealDeskEngine.calculatePaymentScheduleSummary(
            proposedPriceUsd = 15_000L,
            depositAmountUsd = 15_000L,
            rolloverEnabled = true,
            cadence = InstallmentPromissoryNoteEngine.CADENCE_MONTHLY,
            termMonths = 12,
            startEpochMs = baseNow
        )
        assertEquals(0L, paidInFullSummary.remainingBalanceUsd)
        assertEquals(0, paidInFullSummary.installmentCount)
        assertNull(paidInFullSummary.illustrativeSchedule)
    }

    @Test
    fun counterOffersPreserveVersionsAndEnforceAlternatingTurns() {
        val v1 = DealDeskEngine.createInitialOffer(
            listing = sampleListing,
            buyerId = "buyer_1",
            buyerName = "Bob B.",
            conversationId = "listing_ioniq_buyer_1",
            input = draftInput(price = 27_500L, deposit = 2_500L),
            nowMillis = baseNow
        ).getOrThrow()

        assertEquals(1, v1.currentVersionNumber)
        assertEquals(25_000L, v1.remainingBalanceUsd)
        assertEquals(1, v1.versions.size)
        assertEquals(1, v1.auditTrail.size)

        // Buyer cannot counter own open offer before seller responds
        val doubleCounter = DealDeskEngine.applyCounter(
            current = v1,
            actorUid = "buyer_1",
            actorName = "Bob B.",
            input = draftInput(price = 28_000L, deposit = 3_000L),
            nowMillis = baseNow + 10_000L
        )
        assertTrue(doubleCounter.isFailure)

        // Seller submits counter v2
        val v2 = DealDeskEngine.applyCounter(
            current = v1,
            actorUid = "seller_1",
            actorName = "Alice M.",
            input = draftInput(price = 29_200L, deposit = 4_200L, expiresAt = baseNow + 48L * 3600_000L),
            nowMillis = baseNow + 60_000L
        ).getOrThrow()

        assertEquals(DealDeskStatus.COUNTERED.key, v2.status)
        assertEquals(2, v2.currentVersionNumber)
        assertEquals(29_200L, v2.proposedPriceUsd)
        assertEquals(4_200L, v2.depositAmountUsd)
        assertEquals(25_000L, v2.remainingBalanceUsd)
        assertEquals(2, v2.versions.size)
        assertEquals(2, v2.auditTrail.size)
        assertEquals(DealPartyRole.SELLER.key, v2.lastActorRole)

        // Buyer counters back v3
        val v3 = DealDeskEngine.applyCounter(
            current = v2,
            actorUid = "buyer_1",
            actorName = "Bob B.",
            input = draftInput(price = 28_800L, deposit = 3_800L, expiresAt = baseNow + 36L * 3600_000L),
            nowMillis = baseNow + 120_000L
        ).getOrThrow()

        assertEquals(3, v3.currentVersionNumber)
        assertEquals(listOf(1, 2, 3), v3.versions.map { it.versionNumber })
        assertEquals(listOf("SUBMITTED", "COUNTERED", "COUNTERED"), v3.auditTrail.map { it.actionType })
    }

    @Test
    fun expirationIsRequiredAndBlocksAcceptingStaleOffers() {
        // Past or zero expiration rejected on creation
        val missingExpiryResult = DealDeskEngine.createInitialOffer(
            listing = sampleListing,
            buyerId = "buyer_1",
            buyerName = "Bob B.",
            conversationId = "listing_ioniq_buyer_1",
            input = draftInput(expiresAt = baseNow),
            nowMillis = baseNow
        )
        assertTrue(missingExpiryResult.isFailure)

        val validOffer = DealDeskEngine.createInitialOffer(
            listing = sampleListing,
            buyerId = "buyer_1",
            buyerName = "Bob B.",
            conversationId = "listing_ioniq_buyer_1",
            input = draftInput(expiresAt = baseNow + 12L * 3600_000L),
            nowMillis = baseNow
        ).getOrThrow()

        // Before expiration -> seller can accept
        assertTrue(DealDeskEngine.canAccept(validOffer, "seller_1", nowMillis = baseNow + 3600_000L))

        // At/after expiration -> stale offer cannot be accepted
        val afterExpiry = baseNow + 12L * 3600_000L
        assertTrue(validOffer.expiredAt(afterExpiry))
        assertFalse(DealDeskEngine.canAccept(validOffer, "seller_1", nowMillis = afterExpiry))
        val acceptExpired = DealDeskEngine.applyAccept(
            current = validOffer,
            actorUid = "seller_1",
            actorName = "Alice M.",
            nowMillis = afterExpiry
        )
        assertTrue(acceptExpired.isFailure)

        // Buyer can submit revised offer after expiration with a new future expiry
        assertTrue(DealDeskEngine.canSubmitRevisedOffer(validOffer, "buyer_1", nowMillis = afterExpiry))
        val revised = DealDeskEngine.applyRevisedOffer(
            current = validOffer,
            actorUid = "buyer_1",
            actorName = "Bob B.",
            input = draftInput(price = 29_000L, deposit = 4_000L, expiresAt = afterExpiry + 24L * 3600_000L),
            nowMillis = afterExpiry
        ).getOrThrow()

        assertEquals(2, revised.currentVersionNumber)
        assertEquals(DealDeskStatus.PROPOSED.key, revised.status)
        assertFalse(revised.expiredAt(afterExpiry))
        assertTrue(DealDeskEngine.canAccept(revised, "seller_1", nowMillis = afterExpiry))
    }

    @Test
    fun invalidTransitionsAndUnauthorizedActorsAreRejected() {
        val offer = DealDeskEngine.createInitialOffer(
            listing = sampleListing,
            buyerId = "buyer_1",
            buyerName = "Bob B.",
            conversationId = "listing_ioniq_buyer_1",
            input = draftInput(),
            nowMillis = baseNow
        ).getOrThrow()

        // Non-active listing or seller-self-offer fails
        val inactiveOffer = DealDeskEngine.createInitialOffer(
            listing = sampleListing.copy(status = "sold"),
            buyerId = "buyer_1",
            buyerName = "Bob B.",
            conversationId = "conv_1",
            input = draftInput(),
            nowMillis = baseNow
        )
        assertTrue(inactiveOffer.isFailure)

        // Buyer cannot self-accept
        assertFalse(DealDeskEngine.canAccept(offer, "buyer_1", baseNow + 1000L))
        assertTrue(DealDeskEngine.applyAccept(offer, "buyer_1", "Bob B.", nowMillis = baseNow + 1000L).isFailure)

        // Seller cannot withdraw buyer's offer; buyer CAN withdraw own offer
        assertTrue(DealDeskEngine.applyWithdraw(offer, "seller_1", "Alice M.", nowMillis = baseNow + 1000L).isFailure)
        val withdrawn = DealDeskEngine.applyWithdraw(offer, "buyer_1", "Bob B.", reason = "Scheduling change", nowMillis = baseNow + 2000L).getOrThrow()
        assertEquals(DealDeskStatus.WITHDRAWN.key, withdrawn.status)

        // Withdrawn deal cannot be accepted, countered, or declined
        assertTrue(DealDeskEngine.applyAccept(withdrawn, "seller_1", "Alice M.", nowMillis = baseNow + 3000L).isFailure)
        assertTrue(DealDeskEngine.applyCounter(withdrawn, "seller_1", "Alice M.", draftInput(expiresAt = baseNow + 100_000L), nowMillis = baseNow + 3000L).isFailure)
        assertTrue(DealDeskEngine.applyDecline(withdrawn, "seller_1", "Alice M.", nowMillis = baseNow + 3000L).isFailure)

        // Outsider blocked across every action
        assertTrue(DealDeskEngine.applyAccept(offer, "outsider_9", "Eve", nowMillis = baseNow + 1000L).isFailure)
        assertTrue(DealDeskEngine.applyDecline(offer, "outsider_9", "Eve", nowMillis = baseNow + 1000L).isFailure)
    }

    @Test
    fun acceptedTermsSummaryHasDisclosuresAndSupportsCleanTitleCancellation() {
        val offer = DealDeskEngine.createInitialOffer(
            listing = sampleListing,
            buyerId = "buyer_1",
            buyerName = "Bob B.",
            conversationId = "listing_ioniq_buyer_1",
            input = draftInput(price = 29_000L, deposit = 4_000L, cleanTitleContingency = true, rollover = true),
            nowMillis = baseNow
        ).getOrThrow()

        // Summary is null before acceptance
        assertNull(DealDeskEngine.buildAcceptedTermsSummary(offer))

        // Clean-title cancel rejected before acceptance
        assertTrue(
            DealDeskEngine.applyCancelTitleContingency(
                current = offer,
                actorUid = "buyer_1",
                actorName = "Bob B.",
                reason = "Lien found",
                nowMillis = baseNow + 5000L
            ).isFailure
        )

        val accepted = DealDeskEngine.applyAccept(
            current = offer,
            actorUid = "seller_1",
            actorName = "Alice M.",
            note = "See you Saturday",
            nowMillis = baseNow + 10_000L
        ).getOrThrow()

        assertEquals(DealDeskStatus.ACCEPTED.key, accepted.status)
        // Accepted terms cannot be countered or withdrawn
        assertTrue(DealDeskEngine.applyCounter(accepted, "buyer_1", "Bob B.", draftInput(expiresAt = baseNow + 90_000L), baseNow + 15_000L).isFailure)
        assertTrue(DealDeskEngine.applyWithdraw(accepted, "seller_1", "Alice M.", nowMillis = baseNow + 15_000L).isFailure)

        val summary = DealDeskEngine.buildAcceptedTermsSummary(accepted)
        assertNotNull(summary)
        assertEquals(29_000L, summary!!.agreedPriceUsd)
        assertEquals(4_000L, summary.creditedDepositUsd)
        assertEquals(25_000L, summary.remainingBalanceUsd)
        assertTrue(summary.informationalContractDisclaimer.contains("not a legally binding contract", ignoreCase = true))
        assertTrue(summary.titleContingencyDisclosure.contains("Title verification is a stated contingency", ignoreCase = true))
        assertTrue(summary.paymentHandlingDisclosure.contains("Payment and refund handling is not yet enabled", ignoreCase = true))
        assertFalse(summary.paymentHandlingDisclosure.contains("payouts are complete", ignoreCase = true))

        // Short reason rejected; valid reason triggers clean-title contingency cancellation
        assertTrue(DealDeskEngine.applyCancelTitleContingency(accepted, "buyer_1", "Bob B.", "No", baseNow + 20_000L).isFailure)
        val cancelled = DealDeskEngine.applyCancelTitleContingency(
            current = accepted,
            actorUid = "buyer_1",
            actorName = "Bob B.",
            reason = "NMVTIS check showed an active salvage brand.",
            nowMillis = baseNow + 20_000L
        ).getOrThrow()
        assertEquals(DealDeskStatus.CANCELLED_TITLE_CONTINGENCY.key, cancelled.status)
        assertEquals("NMVTIS check showed an active salvage brand.", cancelled.cancellationReason)

        // When cleanTitleContingency == false, cancellation under title contingency is blocked
        val nonContingent = DealDeskEngine.createInitialOffer(
            listing = sampleListing,
            buyerId = "buyer_2",
            buyerName = "Carl C.",
            conversationId = "listing_ioniq_buyer_2",
            input = draftInput(cleanTitleContingency = false),
            nowMillis = baseNow
        ).getOrThrow()
        val nonContingentAccepted = DealDeskEngine.applyAccept(
            current = nonContingent,
            actorUid = "seller_1",
            actorName = "Alice M.",
            nowMillis = baseNow + 5000L
        ).getOrThrow()
        assertFalse(DealDeskEngine.canCancelUnderTitleContingency(nonContingentAccepted, "buyer_2"))
        assertTrue(
            DealDeskEngine.applyCancelTitleContingency(
                current = nonContingentAccepted,
                actorUid = "buyer_2",
                actorName = "Carl C.",
                reason = "Attempted cancel",
                nowMillis = baseNow + 10_000L
            ).isFailure
        )
    }

    @Test
    fun composeUiUpdatesRemainingBalanceBlocksExpiredAcceptAndShowsSummary() {
        val offer = DealDeskEngine.createInitialOffer(
            listing = sampleListing,
            buyerId = "buyer_1",
            buyerName = "Bob B.",
            conversationId = "listing_ioniq_buyer_1",
            input = draftInput(price = 28_500L, deposit = 3_500L, expiresAt = baseNow + 3600_000L),
            nowMillis = baseNow
        ).getOrThrow()

        // 1. Editor recalculates remaining balance live from credited deposit
        composeRule.setContent {
            DriveLocalTheme {
                DealDeskSheetBody(
                    listing = sampleListing,
                    conversationId = "listing_ioniq_buyer_1",
                    deal = null,
                    currentUserId = "buyer_1",
                    isOwner = false,
                    isBusy = false,
                    onSubmitInitialOffer = {},
                    onSubmitRevisedOffer = { _, _ -> },
                    onCounterOffer = { _, _ -> },
                    onAcceptOffer = { _, _ -> },
                    onDeclineOffer = { _, _ -> },
                    onWithdrawOffer = { _, _ -> },
                    onCancelTitleContingency = { _, _ -> },
                    onDismiss = {},
                    nowMillis = baseNow
                )
            }
        }
        composeRule.onNodeWithTag("deal_desk_price_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("deal_desk_price_input").performTextInput("28000")
        composeRule.onNodeWithTag("deal_desk_deposit_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("deal_desk_deposit_input").performTextInput("3000")
        composeRule.onNodeWithText("Remaining Balance After Credited Deposit: $25,000").assertIsDisplayed()

        // 2. Expired offer disables Accept and displays expiration notice for seller
        composeRule.runOnUiThread {
            // Recompose via new scenario below using second compose check
        }
    }

    @Test
    fun composeExpiredOfferBlocksAcceptAndAcceptedSummaryShowsDisclosures() {
        val expiredOffer = DealDeskEngine.createInitialOffer(
            listing = sampleListing,
            buyerId = "buyer_1",
            buyerName = "Bob B.",
            conversationId = "listing_ioniq_buyer_1",
            input = draftInput(price = 28_500L, deposit = 3_500L, expiresAt = baseNow + 3600_000L),
            nowMillis = baseNow
        ).getOrThrow()

        composeRule.setContent {
            DriveLocalTheme {
                DealDeskBannerCard(
                    deal = expiredOffer,
                    currentUserId = "seller_1",
                    isOwner = true,
                    isListingActive = true,
                    onOpen = {},
                    nowMillis = baseNow + 7200_000L
                )
                DealDeskSheetBody(
                    listing = sampleListing,
                    conversationId = "listing_ioniq_buyer_1",
                    deal = expiredOffer,
                    currentUserId = "seller_1",
                    isOwner = true,
                    isBusy = false,
                    onSubmitInitialOffer = {},
                    onSubmitRevisedOffer = { _, _ -> },
                    onCounterOffer = { _, _ -> },
                    onAcceptOffer = { _, _ -> },
                    onDeclineOffer = { _, _ -> },
                    onWithdrawOffer = { _, _ -> },
                    onCancelTitleContingency = { _, _ -> },
                    onDismiss = {},
                    nowMillis = baseNow + 7200_000L
                )
            }
        }

        composeRule.onNodeWithTag("deal_desk_expired_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("deal_desk_accept_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("deal_desk_audit_trail").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun composeAcceptedTermsSummaryDisplaysRequiredDisclosures() {
        val offer = DealDeskEngine.createInitialOffer(
            listing = sampleListing,
            buyerId = "buyer_1",
            buyerName = "Bob B.",
            conversationId = "listing_ioniq_buyer_1",
            input = draftInput(price = 29_000L, deposit = 4_000L, rollover = true),
            nowMillis = baseNow
        ).getOrThrow()
        val accepted = DealDeskEngine.applyAccept(
            current = offer,
            actorUid = "seller_1",
            actorName = "Alice M.",
            nowMillis = baseNow + 10_000L
        ).getOrThrow()

        composeRule.setContent {
            DriveLocalTheme {
                DealDeskSheetBody(
                    listing = sampleListing,
                    conversationId = "listing_ioniq_buyer_1",
                    deal = accepted,
                    currentUserId = "buyer_1",
                    isOwner = false,
                    isBusy = false,
                    onSubmitInitialOffer = {},
                    onSubmitRevisedOffer = { _, _ -> },
                    onCounterOffer = { _, _ -> },
                    onAcceptOffer = { _, _ -> },
                    onDeclineOffer = { _, _ -> },
                    onWithdrawOffer = { _, _ -> },
                    onCancelTitleContingency = { _, _ -> },
                    onDismiss = {},
                    nowMillis = baseNow + 12_000L
                )
            }
        }

        composeRule.onNodeWithTag("deal_desk_summary_card").assertIsDisplayed()
        composeRule.onNodeWithText("Accepted Terms Summary (Read-Only)").assertIsDisplayed()
        composeRule.onNodeWithText(DealDeskEngine.INFORMATIONAL_SUMMARY_DISCLAIMER).assertIsDisplayed()
        composeRule.onNodeWithText(DealDeskEngine.TITLE_CONTINGENCY_DISCLOSURE).assertIsDisplayed()
        composeRule.onNodeWithTag("deal_desk_title_cancel_button").performScrollTo().assertIsDisplayed()
    }
}
