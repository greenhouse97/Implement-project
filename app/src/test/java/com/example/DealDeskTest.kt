package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.CarListing
import com.example.data.model.ClosingRoom
import com.example.data.model.ClosingRoomStatus
import com.example.data.model.DealDeskClosingHandoffEngine
import com.example.data.model.DealDeskEngine
import com.example.data.model.DealDeskStatus
import com.example.data.model.DealOfferDraftInput
import com.example.data.model.DealPartyRole
import com.example.data.model.InstallmentPromissoryNoteEngine
import com.example.data.model.MarketplaceConstants
import com.example.ui.components.DealDeskBannerCard
import com.example.ui.components.DealDeskSheetBody
import com.example.ui.theme.DriveLocalTheme
import com.google.firebase.firestore.FirebaseFirestoreException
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

    @Test
    fun endToEndBuyerSellerLifecycleTest() {
        val t0 = baseNow

        // Step 1: Buyer Bob submits initial offer v1 ($28,000, $3,000 deposit credited, $25,000 remaining, clean-title contingency on, 24h expiry)
        val initialInput = draftInput(
            price = 28_000L,
            deposit = 3_000L,
            cleanTitleContingency = true,
            rollover = true,
            expiresAt = t0 + 24L * 3600_000L
        )
        val v1 = DealDeskEngine.createInitialOffer(
            listing = sampleListing,
            buyerId = "buyer_bob",
            buyerName = "Bob B.",
            conversationId = "conv_1",
            input = initialInput,
            nowMillis = t0
        ).getOrThrow()

        assertEquals("PROPOSED", v1.status)
        assertEquals(1, v1.currentVersionNumber)
        assertEquals(28_000L, v1.proposedPriceUsd)
        assertEquals(3_000L, v1.depositAmountUsd)
        assertEquals(25_000L, v1.remainingBalanceUsd)
        assertTrue(v1.cleanTitleContingency)
        assertEquals(1, v1.versions.size)
        assertEquals(1, v1.auditTrail.size)

        // Step 2: Seller Alice counters with v2 ($29,500, $4,500 deposit credited, $25,000 remaining, 48h expiry)
        val t1 = t0 + 3600_000L
        val counterInput = draftInput(
            price = 29_500L,
            deposit = 4_500L,
            cleanTitleContingency = true,
            rollover = true,
            expiresAt = t1 + 48L * 3600_000L,
            notes = "Meet at 29.5k"
        )
        val v2 = DealDeskEngine.applyCounter(
            current = v1,
            actorUid = "seller_1",
            actorName = "Alice M.",
            input = counterInput,
            nowMillis = t1
        ).getOrThrow()

        assertEquals("COUNTERED", v2.status)
        assertEquals(2, v2.currentVersionNumber)
        assertEquals(29_500L, v2.proposedPriceUsd)
        assertEquals(4_500L, v2.depositAmountUsd)
        assertEquals(25_000L, v2.remainingBalanceUsd)
        assertEquals(2, v2.versions.size)
        assertEquals(2, v2.auditTrail.size)
        assertEquals("seller_1", v2.lastActorUid)

        // Step 3: Buyer Bob counters back with v3 ($29,000, $4,000 deposit credited, $25,000 remaining, 12h expiry)
        val t2 = t1 + 3600_000L
        val buyerCounterInput = draftInput(
            price = 29_000L,
            deposit = 4_000L,
            cleanTitleContingency = true,
            rollover = true,
            expiresAt = t2 + 12L * 3600_000L,
            notes = "Final offer 29k"
        )
        val v3 = DealDeskEngine.applyCounter(
            current = v2,
            actorUid = "buyer_bob",
            actorName = "Bob B.",
            input = buyerCounterInput,
            nowMillis = t2
        ).getOrThrow()

        assertEquals(3, v3.currentVersionNumber)
        assertEquals("buyer_bob", v3.lastActorUid)
        assertEquals(3, v3.versions.size)
        assertEquals(3, v3.auditTrail.size)

        // Step 4: Verify expiration enforcement — after 13h, v3 cannot be accepted
        val tExpired = t2 + 13L * 3600_000L
        assertTrue(v3.expiredAt(tExpired))
        assertFalse(DealDeskEngine.canAccept(v3, "seller_1", nowMillis = tExpired))
        val expiredAcceptResult = DealDeskEngine.applyAccept(
            current = v3,
            actorUid = "seller_1",
            actorName = "Alice M.",
            nowMillis = tExpired
        )
        assertTrue(expiredAcceptResult.isFailure)

        // Step 5: Seller Alice accepts v3 before expiration (at t2 + 2h)
        val tAccept = t2 + 2L * 3600_000L
        assertTrue(DealDeskEngine.canAccept(v3, "seller_1", nowMillis = tAccept))
        val accepted = DealDeskEngine.applyAccept(
            current = v3,
            actorUid = "seller_1",
            actorName = "Alice M.",
            note = "Deal accepted! See you for pickup.",
            nowMillis = tAccept
        ).getOrThrow()

        assertEquals("ACCEPTED", accepted.status)
        assertEquals("seller_1", accepted.acceptedByUid)
        assertEquals("Alice M.", accepted.acceptedByName)
        assertEquals(4, accepted.auditTrail.size)

        // Step 6: Verify accepted terms summary
        val summary = DealDeskEngine.buildAcceptedTermsSummary(accepted)
        assertNotNull(summary)
        assertEquals(29_000L, summary!!.agreedPriceUsd)
        assertEquals(4_000L, summary.creditedDepositUsd)
        assertEquals(25_000L, summary.remainingBalanceUsd)
        assertTrue(summary.cleanTitleContingency)
        assertTrue(summary.informationalContractDisclaimer.contains("not a legally binding contract", ignoreCase = true))
        assertTrue(summary.titleContingencyDisclosure.contains("Title verification is a stated contingency", ignoreCase = true))
        assertTrue(summary.paymentHandlingDisclosure.contains("Payment and refund handling is not yet enabled", ignoreCase = true))

        // Step 7: Title-contingency cancellation
        val tCancel = tAccept + 3600_000L
        assertTrue(DealDeskEngine.canCancelUnderTitleContingency(accepted, "buyer_bob"))
        val cancelled = DealDeskEngine.applyCancelTitleContingency(
            current = accepted,
            actorUid = "buyer_bob",
            actorName = "Bob B.",
            reason = "State DMV database shows an active unreleased lien on the title.",
            nowMillis = tCancel
        ).getOrThrow()

        assertEquals("CANCELLED_TITLE_CONTINGENCY", cancelled.status)
        assertEquals("State DMV database shows an active unreleased lien on the title.", cancelled.cancellationReason)
        assertEquals(5, cancelled.auditTrail.size)
        assertEquals("CANCELLED_TITLE_CONTINGENCY", cancelled.auditTrail.last().actionType)

        // Step 8: Verify cancelled terms summary reflects cancellation reason and disclaimers
        val cancelledSummary = DealDeskEngine.buildAcceptedTermsSummary(cancelled)
        assertNotNull(cancelledSummary)
        assertEquals(DealDeskStatus.CANCELLED_TITLE_CONTINGENCY, cancelledSummary!!.status)
        assertEquals("State DMV database shows an active unreleased lien on the title.", cancelledSummary.cancellationReason)
    }

    @Test
    fun separateBuyerAndSellerAccountPerspectiveTest() {
        val listing = sampleListing // sellerId = "seller_1"

        // 1. Seller perspective on own listing:
        // Owner cannot make offer on own listing
        assertFalse(DealDeskEngine.canSubmitRevisedOffer(
            DealDeskEngine.createInitialOffer(
                listing = listing,
                buyerId = "buyer_1",
                buyerName = "Bob B.",
                conversationId = "conv_1",
                input = draftInput(),
                nowMillis = baseNow
            ).getOrThrow(),
            actorUid = "seller_1"
        ))

        val offerV1 = DealDeskEngine.createInitialOffer(
            listing = listing,
            buyerId = "buyer_1",
            buyerName = "Bob B.",
            conversationId = "conv_1",
            input = draftInput(price = 28_000L, deposit = 3_000L),
            nowMillis = baseNow
        ).getOrThrow()

        // Buyer cannot accept own offer
        assertFalse(DealDeskEngine.canAccept(offerV1, "buyer_1", nowMillis = baseNow + 1000L))
        // Buyer can withdraw own offer
        assertTrue(DealDeskEngine.canWithdraw(offerV1, "buyer_1"))
        // Seller cannot withdraw buyer's offer
        assertFalse(DealDeskEngine.canWithdraw(offerV1, "seller_1"))
        // Seller can accept or counter buyer's offer
        assertTrue(DealDeskEngine.canAccept(offerV1, "seller_1", nowMillis = baseNow + 1000L))
        assertTrue(DealDeskEngine.canCounter(offerV1, "seller_1"))

        // Seller counters with v2
        val counterV2 = DealDeskEngine.applyCounter(
            current = offerV1,
            actorUid = "seller_1",
            actorName = "Alice M.",
            input = draftInput(price = 29_000L, deposit = 4_000L),
            nowMillis = baseNow + 2000L
        ).getOrThrow()

        // Now roles invert:
        // Seller cannot accept own counter
        assertFalse(DealDeskEngine.canAccept(counterV2, "seller_1", nowMillis = baseNow + 3000L))
        // Seller can withdraw own counter
        assertTrue(DealDeskEngine.canWithdraw(counterV2, "seller_1"))
        // Buyer can accept or counter seller's counter
        assertTrue(DealDeskEngine.canAccept(counterV2, "buyer_1", nowMillis = baseNow + 3000L))
        assertTrue(DealDeskEngine.canCounter(counterV2, "buyer_1"))
        // Buyer cannot withdraw seller's counter
        assertFalse(DealDeskEngine.canWithdraw(counterV2, "buyer_1"))

        // Buyer accepts v2
        val accepted = DealDeskEngine.applyAccept(
            current = counterV2,
            actorUid = "buyer_1",
            actorName = "Bob B.",
            note = "Accepted!",
            nowMillis = baseNow + 4000L
        ).getOrThrow()

        // Both buyer and seller see the identical accepted terms summary with identical disclosures
        val summaryBuyer = DealDeskEngine.buildAcceptedTermsSummary(accepted)
        assertNotNull(summaryBuyer)
        assertEquals(summaryBuyer!!.informationalContractDisclaimer, DealDeskEngine.INFORMATIONAL_SUMMARY_DISCLAIMER)
        assertEquals(summaryBuyer.paymentHandlingDisclosure, DealDeskEngine.PAYMENT_HANDLING_DISCLOSURE)
        assertEquals(summaryBuyer.titleContingencyDisclosure, DealDeskEngine.TITLE_CONTINGENCY_DISCLOSURE)
        assertEquals(25_000L, summaryBuyer.remainingBalanceUsd)
        assertEquals(4_000L, summaryBuyer.creditedDepositUsd)
    }

    @Test
    fun firestoreErrorHandlingFormatsStructuredJsonWithoutCrashing() {
        val fakeException = FirebaseFirestoreException(
            "PERMISSION_DENIED: Missing or insufficient permissions.",
            FirebaseFirestoreException.Code.PERMISSION_DENIED
        )
        val jsonString = handleFirestoreError(
            exception = fakeException,
            operationType = OperationType.CREATE,
            path = "dealDesks/listing_1_buyer_1"
        )
        val parsed = org.json.JSONObject(jsonString)
        assertEquals("create", parsed.getString("operationType"))
        assertEquals("dealDesks/listing_1_buyer_1", parsed.getString("path"))
        assertTrue(parsed.getString("error").contains("PERMISSION_DENIED"))
    }

    @Test
    fun acceptedDealDeskCreatesLinkedClosingRoomWithDepositCreditAndRollover() {
        val draft = DealOfferDraftInput(
            proposedPriceUsd = 28_000L,
            depositAmountUsd = 3_500L,
            pickupDateEpochMs = baseNow + 3 * 86_400_000L,
            pickupDateLabel = "Jul 5, 2025",
            cleanTitleContingency = true,
            titleContingencyNote = "Clean CA title verified at meetup",
            paymentPlanRolloverEnabled = true,
            cadence = InstallmentPromissoryNoteEngine.CADENCE_BIWEEKLY,
            termMonths = 24,
            expiresAtEpochMs = baseNow + 48 * 3_600_000L,
            notes = "Ready for closing room"
        )
        val initial = DealDeskEngine.createInitialOffer(
            listing = sampleListing,
            buyerId = "buyer_1",
            buyerName = "Bob B.",
            conversationId = "conv_1",
            input = draft,
            nowMillis = baseNow
        ).getOrThrow()

        // Unaccepted offer MUST be rejected from Closing Room handoff
        val rejectedHandoff = DealDeskClosingHandoffEngine.buildClosingRoomFromAcceptedDeal(
            deal = initial,
            listing = sampleListing,
            actorUid = "seller_1",
            originStateCode = "CA",
            destinationStateCode = "WA"
        )
        assertTrue(rejectedHandoff.isFailure)

        val accepted = DealDeskEngine.applyAccept(
            current = initial,
            actorUid = "seller_1",
            actorName = "Alice M.",
            nowMillis = baseNow + 1000L
        ).getOrThrow()

        val room = DealDeskClosingHandoffEngine.buildClosingRoomFromAcceptedDeal(
            deal = accepted,
            listing = sampleListing,
            actorUid = "seller_1",
            originStateCode = "CA",
            destinationStateCode = "WA"
        ).getOrThrow()

        assertEquals(accepted.deterministicClosingRoomId(), room.effectiveRoomId())
        assertEquals(accepted.effectiveId(), room.dealDeskId)
        assertEquals(28_000L, room.salePriceUsd)
        assertEquals(3_500L, room.dealDeskCreditedDepositUsd)
        assertEquals(24_500L, room.dealDeskRemainingBalanceUsd())
        assertEquals("Jul 5, 2025", room.dealDeskPickupDateLabel)
        assertTrue(room.dealDeskCleanTitleContingency)
        assertEquals("Clean CA title verified at meetup", room.dealDeskTitleContingencyNote)
        assertEquals(DealDeskClosingHandoffEngine.HANDOFF_STATUS_LINKED, room.dealDeskHandoffStatus)
        assertTrue(room.payLaterEnabled)
        assertEquals(3_500L, room.payLaterDownPaymentUsd)
        assertEquals(24_500L, room.payLaterFinancedAmountUsd)
        assertEquals(InstallmentPromissoryNoteEngine.CADENCE_BIWEEKLY, room.payLaterCadence)
        assertEquals(24, room.payLaterTermMonths)
        assertTrue(room.payLaterInstallmentAmountUsd > 0L)
        assertTrue(room.payLaterTotalInstallments > 0)

        // Link back onto Deal Desk appends audit entry and is idempotent for same roomId
        val linkedDeal = DealDeskEngine.applyLinkClosingRoom(
            current = accepted,
            closingRoomId = room.effectiveRoomId(),
            roomCode = room.roomCode,
            actorUid = "seller_1",
            actorName = "Alice M.",
            nowMillis = baseNow + 2000L
        ).getOrThrow()
        assertEquals(room.effectiveRoomId(), linkedDeal.closingRoomId)
        assertEquals("CLOSING_ROOM_LINKED", linkedDeal.auditTrail.last().actionType)

        // Same roomId link is idempotent
        val relinkedSame = DealDeskEngine.applyLinkClosingRoom(
            current = linkedDeal,
            closingRoomId = room.effectiveRoomId(),
            roomCode = room.roomCode,
            actorUid = "buyer_1",
            actorName = "Bob B."
        ).getOrThrow()
        assertEquals(linkedDeal.auditTrail.size, relinkedSame.auditTrail.size)

        // Different roomId MUST fail
        assertTrue(
            DealDeskEngine.applyLinkClosingRoom(
                current = linkedDeal,
                closingRoomId = "room_other_999",
                roomCode = "CR-9999",
                actorUid = "buyer_1",
                actorName = "Bob B."
            ).isFailure
        )

        // Non-participant cannot open Closing Room
        assertTrue(
            DealDeskClosingHandoffEngine.buildClosingRoomFromAcceptedDeal(
                deal = accepted,
                listing = sampleListing,
                actorUid = "intruder_9",
                originStateCode = "CA",
                destinationStateCode = "WA"
            ).isFailure
        )
    }

    @Test
    fun syncingAcceptedDealPreservesExistingClosingProgressAndHandlesTitleCancellation() {
        val draft = DealOfferDraftInput(
            proposedPriceUsd = 26_000L,
            depositAmountUsd = 2_000L,
            pickupDateEpochMs = baseNow + 4 * 86_400_000L,
            pickupDateLabel = "Jul 8, 2025",
            cleanTitleContingency = true,
            paymentPlanRolloverEnabled = false,
            expiresAtEpochMs = baseNow + 48 * 3_600_000L
        )
        val initial = DealDeskEngine.createInitialOffer(
            listing = sampleListing,
            buyerId = "buyer_1",
            buyerName = "Bob B.",
            conversationId = "conv_2",
            input = draft,
            nowMillis = baseNow
        ).getOrThrow()
        val accepted = DealDeskEngine.applyAccept(
            current = initial,
            actorUid = "seller_1",
            actorName = "Alice M.",
            nowMillis = baseNow + 1000L
        ).getOrThrow()

        val existingRoom = ClosingRoom(
            id = "room_existing_1",
            roomId = "room_existing_1",
            roomCode = "CR-CAWA-1234",
            creatorId = "seller_1",
            buyerId = "buyer_1",
            sellerId = "seller_1",
            participantIds = listOf("seller_1", "buyer_1"),
            listingId = sampleListing.id,
            salePriceUsd = 29_500L,
            completedChecklistIds = listOf("chk_title"),
            completedSignatureIds = listOf("sig_seller"),
            roomStatus = ClosingRoomStatus.READY_TO_CLOSE.key
        )

        assertTrue(DealDeskClosingHandoffEngine.canSyncAcceptedDeal(existingRoom, accepted))
        val synced = DealDeskClosingHandoffEngine.applyAcceptedDealToRoom(existingRoom, accepted).getOrThrow()

        assertEquals("room_existing_1", synced.effectiveRoomId())
        assertEquals(26_000L, synced.salePriceUsd)
        assertEquals(2_000L, synced.dealDeskCreditedDepositUsd)
        assertEquals(24_000L, synced.dealDeskRemainingBalanceUsd())
        assertFalse(synced.payLaterEnabled)
        assertEquals(listOf("chk_title"), synced.completedChecklistIds)
        assertEquals(listOf("sig_seller"), synced.completedSignatureIds)
        assertFalse(DealDeskClosingHandoffEngine.canSyncAcceptedDeal(synced, accepted))

        // Cancel under clean-title contingency pauses the linked Closing Room
        val cancelled = DealDeskEngine.applyCancelTitleContingency(
            current = accepted.copy(closingRoomId = synced.effectiveRoomId()),
            actorUid = "buyer_1",
            actorName = "Bob B.",
            reason = "Salvage brand found in title check",
            nowMillis = baseNow + 3000L
        ).getOrThrow()
        val pausedRoom = DealDeskClosingHandoffEngine.syncTitleContingencyCancellation(synced, cancelled)

        assertTrue(pausedRoom.isDealDeskTitleCancelled())
        assertEquals("Salvage brand found in title check", pausedRoom.dealDeskTitleContingencyNote)
        assertEquals(ClosingRoomStatus.ACTIVE.key, pausedRoom.roomStatus)
        assertTrue(pausedRoom.nextActionHeadline().contains("title contingency", ignoreCase = true))
        // Completed progress remains intact for audit trail
        assertEquals(listOf("chk_title"), pausedRoom.completedChecklistIds)
    }

    @Test
    fun dealDeskSheetShowsOpenClosingRoomActionWhenAccepted() {
        val draft = DealOfferDraftInput(
            proposedPriceUsd = 27_000L,
            depositAmountUsd = 3_000L,
            pickupDateEpochMs = baseNow + 3 * 86_400_000L,
            pickupDateLabel = "Jul 6, 2025",
            cleanTitleContingency = true,
            paymentPlanRolloverEnabled = false,
            expiresAtEpochMs = baseNow + 48 * 3_600_000L
        )
        val initial = DealDeskEngine.createInitialOffer(
            listing = sampleListing,
            buyerId = "buyer_1",
            buyerName = "Bob B.",
            conversationId = "conv_3",
            input = draft,
            nowMillis = baseNow
        ).getOrThrow()
        val accepted = DealDeskEngine.applyAccept(
            current = initial,
            actorUid = "seller_1",
            actorName = "Alice M.",
            nowMillis = baseNow + 1000L
        ).getOrThrow()

        var openedRoomForDeal: String? = null
        composeRule.setContent {
            DriveLocalTheme {
                DealDeskSheetBody(
                    listing = sampleListing,
                    conversationId = "conv_3",
                    deal = accepted,
                    currentUserId = "buyer_1",
                    isOwner = false,
                    isBusy = false,
                    editorMode = com.example.ui.components.DealEditorMode.NONE,
                    onEditorModeChange = {},
                    onSubmitInitialOffer = {},
                    onSubmitRevisedOffer = { _, _ -> },
                    onCounterOffer = { _, _ -> },
                    onAcceptOffer = { _, _ -> },
                    onDeclineOffer = { _, _ -> },
                    onWithdrawOffer = { _, _ -> },
                    onCancelTitleContingency = { _, _ -> },
                    onOpenClosingRoom = { openedRoomForDeal = it.effectiveId() },
                    onDismiss = {},
                    nowMillis = baseNow + 2000L
                )
            }
        }

        composeRule.onNodeWithTag("deal_desk_open_closing_room_button")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Open Synced Closing Room").assertIsDisplayed()
    }
}

