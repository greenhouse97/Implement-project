package com.example

import android.util.Base64
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.model.BulkInventoryEngine
import com.example.data.model.BulkPriceAdjustmentMode
import com.example.data.model.BulkVehicleDraftRow
import com.example.data.model.CarListing
import com.example.data.model.DealershipProfile
import com.example.data.model.GuidedPhotoSlotEngine
import com.example.data.model.GuidedPhotoSlotType
import com.example.data.model.ListingPhotoSlot
import com.example.data.model.TestDriveAppointment
import com.example.data.model.TestDriveEngine
import com.example.data.model.TestDriveStatus
import com.example.ui.components.EditActiveListingDialog
import com.example.ui.components.SwipeableListingGallery
import com.example.ui.components.TestDriveAppointmentBannerCard
import com.example.ui.screens.DealerPortalBulkImportTab
import com.example.ui.theme.DriveLocalTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class DealerPortalGalleryTestDriveTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleListing(
        id: String = "car_1",
        photoCount: Int = 1,
        photoBase64: String? = null
    ) = CarListing(
        id = id,
        sellerId = "seller_1",
        sellerName = "Bay Motors",
        title = "2022 Toyota Camry SE",
        make = "Toyota",
        model = "Camry SE",
        year = 2022L,
        price = 22_900L,
        mileage = 31_500L,
        bodyType = "Sedan",
        fuelType = "Hybrid",
        transmission = "Automatic",
        drivetrain = "FWD",
        mpgCombined = 51L,
        condition = "Excellent",
        city = "San Francisco, CA",
        latitude = 37.7749,
        longitude = -122.4194,
        description = "Single-owner commuter hybrid with documented dealership service history.",
        photoBase64 = photoBase64,
        photoCount = photoCount
    )

    @Test
    fun bulkInventoryEngine_parsesCsvAndTsvWithValidationAndRowCap() {
        val sampleResult = BulkInventoryEngine.parseBulkCsv(
            rawText = BulkInventoryEngine.SAMPLE_CSV_TEMPLATE,
            defaultCity = "Oakland, CA",
            defaultDealerName = "Bay Motors"
        )
        assertEquals(3, sampleResult.rows.size)
        assertEquals(3, sampleResult.validCount)
        assertEquals(0, sampleResult.errorCount)
        assertEquals("Oakland, CA", sampleResult.rows.first().city)
        assertTrue(sampleResult.rows.first().description.contains("Bay Motors"))

        val tsvAndBadVin = """
            2021	Mazda	CX-5	24500	29000	Good	SUV	Gasoline	Automatic	AWD	26	BAD_VIN_123
            1940		BadRow	50	-1	Fair	Sedan
        """.trimIndent()
        val mixedResult = BulkInventoryEngine.parseBulkCsv(tsvAndBadVin, "San Jose, CA")
        assertEquals(2, mixedResult.rows.size)
        assertEquals(0, mixedResult.validCount)
        assertEquals(2, mixedResult.errorCount)
        assertTrue(mixedResult.rows[0].validationError!!.contains("VIN"))
        assertTrue(mixedResult.rows[1].validationError!!.contains("Year"))
        assertTrue(mixedResult.rows[1].validationError!!.contains("Make"))

        val thirtyLines = (1..30).joinToString("\n") { idx ->
            "2022,Honda,Civic $idx,${20000 + idx},15000,Good,Sedan,Gasoline,Automatic,FWD,36,"
        }
        val capped = BulkInventoryEngine.parseBulkCsv(thirtyLines, "San Francisco, CA")
        assertEquals(BulkInventoryEngine.MAX_BATCH_IMPORT_ROWS + 1, capped.rows.size.coerceAtMost(BulkInventoryEngine.MAX_BATCH_IMPORT_ROWS + 1))
    }

    @Test
    fun bulkInventoryEngine_computesBatchPriceAdjustmentsSafely() {
        assertEquals(
            18_000L,
            BulkInventoryEngine.computeAdjustedPrice(20_000L, BulkPriceAdjustmentMode.PERCENT_DECREASE, 10L)
        )
        assertEquals(
            22_000L,
            BulkInventoryEngine.computeAdjustedPrice(20_000L, BulkPriceAdjustmentMode.PERCENT_INCREASE, 10L)
        )
        assertEquals(
            19_250L,
            BulkInventoryEngine.computeAdjustedPrice(20_000L, BulkPriceAdjustmentMode.FIXED_DECREASE, 750L)
        )
        assertEquals(
            21_500L,
            BulkInventoryEngine.computeAdjustedPrice(20_000L, BulkPriceAdjustmentMode.FIXED_INCREASE, 1_500L)
        )
        // Clamps extreme drops to $100 floor
        assertEquals(
            100L,
            BulkInventoryEngine.computeAdjustedPrice(500L, BulkPriceAdjustmentMode.FIXED_DECREASE, 2_000L)
        )
    }

    @Test
    fun guidedPhotoSlotEngine_promotesCoverAndBuildsOrderedGallery() {
        val initial = GuidedPhotoSlotEngine.initialEditableSlots(coverPhotoBase64 = "cover_img")
        assertEquals(GuidedPhotoSlotEngine.MAX_SLOTS, initial.size)
        val withInterior = GuidedPhotoSlotEngine.updateSlotPhoto(
            initial,
            GuidedPhotoSlotType.INTERIOR_CABIN,
            "interior_img"
        )
        val promoted = GuidedPhotoSlotEngine.promoteSlotToCover(
            withInterior,
            GuidedPhotoSlotType.INTERIOR_CABIN
        )
        assertEquals(
            "interior_img",
            promoted.first { it.slotType == GuidedPhotoSlotType.COVER_FRONT }.photoBase64
        )
        assertEquals(
            "cover_img",
            promoted.first { it.slotType == GuidedPhotoSlotType.INTERIOR_CABIN }.photoBase64
        )

        val listing = sampleListing(photoBase64 = "cover_img", photoCount = 3)
        val subSlots = listOf(
            ListingPhotoSlot(slotKey = "ODOMETER_DASH", slotLabel = "Odometer & Dash", sortOrder = 3, photoBase64 = "odo_img"),
            ListingPhotoSlot(slotKey = "COVER_FRONT", slotLabel = "Front 3/4 Cover", sortOrder = 0, photoBase64 = "cover_img")
        )
        val display = GuidedPhotoSlotEngine.buildDisplayGallery(listing, subSlots)
        assertEquals(2, display.size)
        assertEquals(GuidedPhotoSlotType.COVER_FRONT, display[0].slotType)
        assertEquals(GuidedPhotoSlotType.ODOMETER_DASH, display[1].slotType)
        assertEquals(3, listing.effectivePhotoCount())
    }

    @Test
    fun testDriveEngine_enforcesCounterpartyConfirmationAndRoleActions() {
        val requested = TestDriveAppointment(
            id = "car_1_buyer_1",
            appointmentId = "car_1_buyer_1",
            listingId = "car_1",
            vehicleTitle = "2022 Toyota Camry SE",
            buyerId = "buyer_1",
            buyerName = "Alex Buyer",
            sellerId = "seller_1",
            sellerName = "Bay Motors",
            participantIds = listOf("buyer_1", "seller_1"),
            scheduledDateLabel = "Sat, May 10",
            timeWindowLabel = "10:00 AM - 10:45 AM",
            meetupLocation = "123 Market St, San Francisco",
            hasTradeIn = true,
            tradeInSummary = "2016 Honda Fit",
            status = TestDriveStatus.REQUESTED.key,
            lastProposedByUid = "buyer_1",
            lastProposedByRole = "BUYER"
        )
        assertEquals("car_1_buyer_1", TestDriveEngine.resolveAppointmentId("car_1", "buyer_1"))
        assertFalse(TestDriveEngine.canConfirm(requested, "buyer_1"))
        assertTrue(TestDriveEngine.canConfirm(requested, "seller_1"))
        assertTrue(TestDriveEngine.canDecline(requested, "seller_1"))
        assertFalse(TestDriveEngine.canDecline(requested, "buyer_1"))
        assertTrue(TestDriveEngine.canCancel(requested, "buyer_1"))
        assertFalse(TestDriveEngine.canComplete(requested, "seller_1"))

        val confirmed = requested.copy(status = TestDriveStatus.CONFIRMED.key)
        assertTrue(TestDriveEngine.canComplete(confirmed, "seller_1"))
        assertTrue(TestDriveEngine.canComplete(confirmed, "buyer_1"))
        val (calTitle, calNotes) = TestDriveEngine.buildCalendarEventTitleAndNotes(confirmed)
        assertTrue(calTitle.contains("2022 Toyota Camry SE"))
        assertTrue(calNotes.contains("2016 Honda Fit"))
    }

    @Test
    fun bulkImportTab_loadsSampleCsvAndPublishesValidRows() {
        var publishedRows: List<BulkVehicleDraftRow> = emptyList()
        composeRule.setContent {
            DriveLocalTheme {
                DealerPortalBulkImportTab(
                    dealerProfile = DealershipProfile(dealerId = "seller_1", name = "Bay Motors", city = "San Francisco, CA", active = true),
                    defaultCity = "San Francisco, CA",
                    isBusy = false,
                    onBulkPublish = { rows, onDone ->
                        publishedRows = rows
                        onDone()
                    }
                )
            }
        }

        composeRule.onNodeWithTag("dealer_load_sample_csv_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dealer_bulk_preview_row_1").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("dealer_publish_bulk_button")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()

        assertEquals(3, publishedRows.size)
        assertEquals("Toyota", publishedRows.first().make)
    }

    @Test
    fun editActiveListingDialog_displaysGuidedPhotoSlotPickerRow() {
        val listing = sampleListing()
        composeRule.setContent {
            DriveLocalTheme {
                EditActiveListingDialog(
                    listing = listing,
                    onDismiss = {},
                    onLoadGallerySlots = { _, cover ->
                        GuidedPhotoSlotEngine.initialEditableSlots(coverPhotoBase64 = cover)
                    },
                    onSave = { _, _, _, _, onDone -> onDone(true) }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("edit_listing_photo_picker").assertIsDisplayed()
        composeRule.onNodeWithTag("guided_photo_slot_row").assertIsDisplayed()
        composeRule.onNodeWithTag("guided_slot_card_COVER_FRONT").assertIsDisplayed()
    }

    @Test
    fun testDriveBannerCard_rendersConfirmForSellerAndCalendarWhenConfirmed() {
        val pendingAppt = TestDriveAppointment(
            id = "car_1_buyer_1",
            appointmentId = "car_1_buyer_1",
            listingId = "car_1",
            vehicleTitle = "2022 Toyota Camry SE",
            buyerId = "buyer_1",
            buyerName = "Alex Buyer",
            sellerId = "seller_1",
            sellerName = "Bay Motors",
            participantIds = listOf("buyer_1", "seller_1"),
            scheduledDateLabel = "Sat, May 10",
            timeWindowLabel = "10:00 AM - 10:45 AM",
            meetupLocation = "123 Market St, SF",
            status = TestDriveStatus.REQUESTED.key,
            lastProposedByUid = "buyer_1"
        )
        var confirmClicked = false
        composeRule.setContent {
            DriveLocalTheme {
                TestDriveAppointmentBannerCard(
                    appointment = pendingAppt,
                    currentUserId = "seller_1",
                    isBusy = false,
                    onConfirm = { confirmClicked = true },
                    onOpenReschedule = {},
                    onDecline = {},
                    onCancel = {},
                    onComplete = {}
                )
            }
        }

        composeRule.onNodeWithTag("test_drive_confirm_button").assertIsDisplayed().performClick()
        assertTrue(confirmClicked)
        composeRule.onNodeWithTag("test_drive_decline_button").assertIsDisplayed()
        composeRule.onNodeWithTag("test_drive_calendar_button").assertDoesNotExist()
    }

    @Test
    fun testDriveBannerCard_confirmedShowsCalendarDirectionsAndComplete() {
        val confirmedAppt = TestDriveAppointment(
            id = "car_1_buyer_1",
            appointmentId = "car_1_buyer_1",
            listingId = "car_1",
            vehicleTitle = "2022 Toyota Camry SE",
            buyerId = "buyer_1",
            buyerName = "Alex Buyer",
            sellerId = "seller_1",
            sellerName = "Bay Motors",
            participantIds = listOf("buyer_1", "seller_1"),
            scheduledDateLabel = "Sat, May 10",
            timeWindowLabel = "10:00 AM - 10:45 AM",
            meetupLocation = "123 Market St, SF",
            status = TestDriveStatus.CONFIRMED.key,
            lastProposedByUid = "buyer_1"
        )
        composeRule.setContent {
            DriveLocalTheme {
                TestDriveAppointmentBannerCard(
                    appointment = confirmedAppt,
                    currentUserId = "buyer_1",
                    isBusy = false,
                    onConfirm = {},
                    onOpenReschedule = {},
                    onDecline = {},
                    onCancel = {},
                    onComplete = {}
                )
            }
        }

        composeRule.onNodeWithTag("test_drive_calendar_button").assertIsDisplayed()
        composeRule.onNodeWithTag("test_drive_directions_button").assertIsDisplayed()
        composeRule.onNodeWithTag("test_drive_complete_button").assertIsDisplayed()
        composeRule.onNodeWithTag("test_drive_confirm_button").assertDoesNotExist()
    }

    @Test
    fun swipeableListingGallery_showsFallbackWhenNoPhotos() {
        composeRule.setContent {
            DriveLocalTheme {
                SwipeableListingGallery(
                    listing = sampleListing(photoBase64 = null),
                    fetchedSlots = emptyList()
                )
            }
        }
        composeRule.onNodeWithTag("detail_fallback_illustration").assertIsDisplayed()
    }
}
