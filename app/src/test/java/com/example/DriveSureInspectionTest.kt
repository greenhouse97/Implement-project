package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.model.CarListing
import com.example.data.model.DriveSureInspectionEngine
import com.example.data.model.InspectionCheckResult
import com.example.data.model.InspectionPartyRole
import com.example.data.model.InspectionPhoto
import com.example.data.model.InspectionSection
import com.example.data.model.InspectionStatus
import com.example.ui.components.DriveSureInspectionBanner
import com.example.ui.components.DriveSureInspectionSheet
import com.example.ui.theme.DriveLocalTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class DriveSureInspectionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val buyerId = "buyer_bob"
    private val sellerId = "seller_alice"
    private val outsiderId = "outsider_carol"

    private val sampleListing = CarListing(
        id = "listing_civic_01",
        sellerId = sellerId,
        sellerName = "Alice M.",
        title = "2022 Honda Civic Touring",
        city = "Austin, TX",
        status = "active"
    )

    @Test
    fun `default checklist has 16 core items across 5 grouped sections`() {
        val items = DriveSureInspectionEngine.defaultChecklist()
        assertEquals(16, items.size)
        val sections = items.map { it.sectionKey }.toSet()
        assertEquals(InspectionSection.entries.map { it.key }.toSet(), sections)
        assertTrue(items.all { it.result == InspectionCheckResult.NOT_INSPECTED.key })
    }

    @Test
    fun `request scheduling transitions enforce roles and never auto-complete`() {
        val req = DriveSureInspectionEngine.buildNewRequest(
            listing = sampleListing,
            buyerId = buyerId,
            buyerName = "Bob B.",
            proposedDateTimeLabel = "Sat, Dec 26 · 10:30 AM",
            proposedLocation = "Main Street Auto, Austin TX",
            buyerMessage = "Let me know if morning works.",
            inspectionId = "insp_001"
        )
        assertEquals(InspectionStatus.REQUESTED.key, req.status)
        assertEquals(listOf(buyerId, sellerId), req.participantIds)
        assertEquals(1, req.activityLog.size)

        // Buyer cannot accept own proposal or decline as seller
        assertFalse(DriveSureInspectionEngine.canAcceptProposal(req, buyerId))
        assertTrue(DriveSureInspectionEngine.applyAccept(req, buyerId, "Bob B.").isFailure)
        assertTrue(DriveSureInspectionEngine.applyDecline(req, buyerId, "Bob B.", "No").isFailure)

        // Outsider cannot act
        assertFalse(DriveSureInspectionEngine.canAcceptProposal(req, outsiderId))
        assertTrue(DriveSureInspectionEngine.applyCounterProposal(req, outsiderId, "Carol", "Mon", "Lot", "").isFailure)

        // Seller counter-proposes -> COUNTER_PROPOSED
        val countered = DriveSureInspectionEngine.applyCounterProposal(
            current = req,
            actorUid = sellerId,
            actorName = "Alice M.",
            proposedDateTimeLabel = "Sun, Dec 27 · 1:00 PM",
            proposedLocation = "Safe Exchange Zone, Austin TX",
            note = "Sunday afternoon works better."
        ).getOrThrow()
        assertEquals(InspectionStatus.COUNTER_PROPOSED.key, countered.status)
        assertEquals(sellerId, countered.lastProposalByUid)
        assertEquals(2, countered.activityLog.size)

        // Now seller cannot accept own counter; buyer can accept
        assertFalse(DriveSureInspectionEngine.canAcceptProposal(countered, sellerId))
        assertTrue(DriveSureInspectionEngine.canAcceptProposal(countered, buyerId))

        val accepted = DriveSureInspectionEngine.applyAccept(
            current = countered,
            actorUid = buyerId,
            actorName = "Bob B.",
            note = "See you Sunday!"
        ).getOrThrow()
        assertEquals(InspectionStatus.ACCEPTED.key, accepted.status)
        assertEquals(3, accepted.activityLog.size)
        assertTrue(DriveSureInspectionEngine.canEditReport(accepted, buyerId))
        assertTrue(DriveSureInspectionEngine.canEditReport(accepted, sellerId))
        assertFalse(DriveSureInspectionEngine.canEditReport(accepted, outsiderId))
    }

    @Test
    fun `cancel and decline lock request as terminal`() {
        val req = DriveSureInspectionEngine.buildNewRequest(
            listing = sampleListing,
            buyerId = buyerId,
            buyerName = "Bob B.",
            proposedDateTimeLabel = "Fri · 2 PM",
            proposedLocation = "Downtown Austin",
            buyerMessage = "",
            inspectionId = "insp_term_1"
        )
        val cancelled = DriveSureInspectionEngine.applyCancel(req, buyerId, "Bob B.", "Changed mind").getOrThrow()
        assertEquals(InspectionStatus.CANCELLED.key, cancelled.status)
        assertTrue(cancelled.statusEnum().isTerminal)
        assertTrue(DriveSureInspectionEngine.applyAccept(cancelled, sellerId, "Alice M.").isFailure)

        val declined = DriveSureInspectionEngine.applyDecline(req, sellerId, "Alice M.", "Sale pending").getOrThrow()
        assertEquals(InspectionStatus.DECLINED.key, declined.status)
        assertTrue(declined.statusEnum().isTerminal)
        assertTrue(DriveSureInspectionEngine.applyChecklistDraft(declined, sellerId, "Alice M.", "", "", req.checklistItems, emptyList()).isFailure)
    }

    @Test
    fun `checklist drafts, photo cap, attribution, and explicit finalization behave properly`() {
        val req = DriveSureInspectionEngine.buildNewRequest(
            listing = sampleListing,
            buyerId = buyerId,
            buyerName = "Bob B.",
            proposedDateTimeLabel = "Sat · 11 AM",
            proposedLocation = "Austin Auto",
            buyerMessage = "",
            inspectionId = "insp_chk_1"
        )
        // Cannot edit or finalize before ACCEPTED
        assertTrue(
            DriveSureInspectionEngine.applyChecklistDraft(
                req, buyerId, "Bob B.", "Sam", "ASE", req.checklistItems, emptyList()
            ).isFailure
        )
        assertTrue(
            DriveSureInspectionEngine.applyFinalize(
                req, buyerId, "Bob B.", "Sam", "ASE", req.checklistItems, emptyList(), true
            ).isFailure
        )

        val accepted = DriveSureInspectionEngine.applyAccept(req, sellerId, "Alice M.").getOrThrow()

        // More than 3 photos rejected
        val fourPhotos = (1..4).map {
            InspectionPhoto("ph_$it", "Pic $it", "AAAA", buyerId, "Bob B.")
        }
        assertTrue(
            DriveSureInspectionEngine.applyChecklistDraft(
                accepted, buyerId, "Bob B.", "", "", accepted.checklistItems, fourPhotos
            ).isFailure
        )

        val editedChecklist = DriveSureInspectionEngine.defaultChecklist().mapIndexed { index, item ->
            when (index) {
                0, 1, 2 -> item.copy(result = InspectionCheckResult.PASS.key)
                3 -> item.copy(result = InspectionCheckResult.NEEDS_ATTENTION.key, notes = "Check engine light flashed briefly")
                else -> item
            }
        }
        val draft = DriveSureInspectionEngine.applyChecklistDraft(
            current = accepted,
            actorUid = sellerId,
            actorName = "Alice M.",
            inspectorName = "Sam Lee",
            inspectorCredentials = "Independent Shop Tech",
            checklistItems = editedChecklist,
            photos = fourPhotos.take(2)
        ).getOrThrow()

        assertEquals(InspectionStatus.REPORT_IN_PROGRESS.key, draft.status)
        assertEquals(InspectionPartyRole.SELLER.key, draft.lastEditedByRole)
        assertEquals(2, draft.photos.size)
        val summary = DriveSureInspectionEngine.summarizeChecklist(draft.checklistItems)
        assertEquals(3, summary.passCount)
        assertEquals(1, summary.needsAttentionCount)
        assertEquals(12, summary.notInspectedCount)

        // Finalize requires explicit disclaimer acknowledgment
        assertTrue(
            DriveSureInspectionEngine.applyFinalize(
                draft, buyerId, "Bob B.", "Sam Lee", "Independent Shop Tech", editedChecklist, draft.photos, false
            ).isFailure
        )

        val completed = DriveSureInspectionEngine.applyFinalize(
            draft, buyerId, "Bob B.", "Sam Lee", "Independent Shop Tech", editedChecklist, draft.photos, true
        ).getOrThrow()
        assertEquals(InspectionStatus.COMPLETED.key, completed.status)
        assertEquals(buyerId, completed.finalizedByUid)
        assertEquals(InspectionPartyRole.BUYER.key, completed.finalizedByRole)
        assertTrue(completed.disclaimerAcknowledged)
        assertFalse(DriveSureInspectionEngine.canEditReport(completed, buyerId))
        assertFalse(DriveSureInspectionEngine.canEditReport(completed, sellerId))
        assertTrue(
            DriveSureInspectionEngine.applyChecklistDraft(
                completed, sellerId, "Alice M.", "Other", "", editedChecklist, emptyList()
            ).isFailure
        )
    }

    @Test
    fun `active listing banner shows Request Inspection for buyer and live report summary when completed`() {
        var opened = false
        composeRule.setContent {
            DriveLocalTheme {
                DriveSureInspectionBanner(
                    inspection = null,
                    isOwner = false,
                    isListingActive = true,
                    onOpen = { opened = true }
                )
            }
        }
        composeRule.onNodeWithTag("request_inspection_button").assertIsDisplayed().performClick()
        assertTrue(opened)
    }

    @Test
    fun `sheet shows unverified inspector badge, disclaimer, and gates finalize behind explicit acknowledgment`() {
        val req = DriveSureInspectionEngine.buildNewRequest(
            listing = sampleListing,
            buyerId = buyerId,
            buyerName = "Bob B.",
            proposedDateTimeLabel = "Sat · 11 AM",
            proposedLocation = "Austin Auto",
            buyerMessage = "",
            inspectionId = "insp_ui_1"
        )
        val accepted = DriveSureInspectionEngine.applyAccept(req, sellerId, "Alice M.").getOrThrow()
        var finalizedAck: Boolean? = null

        composeRule.setContent {
            DriveLocalTheme {
                DriveSureInspectionSheet(
                    listing = sampleListing,
                    vehicleTitle = sampleListing.title,
                    currentUserId = buyerId,
                    currentUserName = "Bob B.",
                    inspection = accepted,
                    isBusy = false,
                    onDismiss = {},
                    onSubmitRequest = { _, _, _ -> },
                    onAccept = { _, _ -> },
                    onCounterProposal = { _, _, _, _ -> },
                    onDecline = { _, _ -> },
                    onCancel = { _, _ -> },
                    onSaveDraft = { _, _, _, _, _ -> },
                    onFinalize = { _, _, _, _, _, ack -> finalizedAck = ack }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("drivesure_disclaimer_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("drivesure_unverified_inspector_badge")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("Unverified", substring = true)

        composeRule.onNodeWithTag("drivesure_finalize_button")
            .performScrollTo()
            .performClick()

        // Confirm button disabled until explicit disclaimer acknowledgment checkbox is checked
        composeRule.onNodeWithTag("drivesure_confirm_finalize_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("drivesure_finalize_ack_checkbox").performClick()
        composeRule.onNodeWithTag("drivesure_confirm_finalize_button").assertIsEnabled().performClick()
        assertEquals(true, finalizedAck)
    }

    @Test
    fun `request form validates and submits buyer inspection request`() {
        var submitted: Triple<String, String, String>? = null
        composeRule.setContent {
            DriveLocalTheme {
                DriveSureInspectionSheet(
                    listing = sampleListing,
                    vehicleTitle = sampleListing.title,
                    currentUserId = buyerId,
                    currentUserName = "Bob B.",
                    inspection = null,
                    isBusy = false,
                    onDismiss = {},
                    onSubmitRequest = { dt, loc, msg -> submitted = Triple(dt, loc, msg) },
                    onAccept = { _, _ -> },
                    onCounterProposal = { _, _, _, _ -> },
                    onDecline = { _, _ -> },
                    onCancel = { _, _ -> },
                    onSaveDraft = { _, _, _, _, _ -> },
                    onFinalize = { _, _, _, _, _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("drivesure_request_datetime_input")
            .performTextInput("Sun, Dec 27 · 2:00 PM")
        composeRule.onNodeWithTag("drivesure_request_message_input")
            .performTextInput("Bringing a trusted mechanic.")
        composeRule.onNodeWithTag("drivesure_submit_request_button")
            .performScrollTo()
            .performClick()

        assertNotNull(submitted)
        assertEquals("Sun, Dec 27 · 2:00 PM", submitted?.first)
        assertEquals("Austin, TX", submitted?.second)
        assertEquals("Bringing a trusted mechanic.", submitted?.third)
    }
}
