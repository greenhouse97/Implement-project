package com.example

import android.content.Context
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
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CarListing
import com.example.data.model.ListingCoachEngine
import com.example.data.model.ListingCoachFieldTarget
import com.example.data.model.ListingCoachInput
import com.example.data.model.ListingReadinessLevel
import com.example.data.model.LocalPriceComparisonResult
import com.example.data.repository.ListingDraftData
import com.example.data.repository.ListingDraftStore
import com.example.ui.components.EditActiveListingDialog
import com.example.ui.components.ListingBuyerPreviewDialog
import com.example.ui.components.ListingCoachCard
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
class ListingCoachTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sfLat = 37.7749
    private val sfLng = -122.4194

    private fun makeCivic(
        id: String,
        price: Long,
        year: Long = 2021L,
        status: String = "active",
        lat: Double = sfLat,
        lng: Double = sfLng,
        make: String = "Honda",
        model: String = "Civic"
    ) = CarListing(
        id = id,
        sellerId = "seller_$id",
        sellerName = "Seller $id",
        title = "$year $make $model",
        make = make,
        model = model,
        year = year,
        price = price,
        mileage = 32_000L,
        bodyType = "Sedan",
        fuelType = "Gasoline",
        transmission = "Automatic",
        drivetrain = "FWD",
        mpgCombined = 35L,
        condition = "Good",
        color = "Blue",
        city = "San Francisco, CA",
        latitude = lat,
        longitude = lng,
        description = "Clean commuter sedan with synthetic oil changes documented every 5k miles.",
        status = status
    )

    @Test
    fun `readiness calculation reflects only field presence and disclaims quality safety or trust`() {
        val emptyAssessment = ListingCoachEngine.evaluate(ListingCoachInput())
        assertEquals(0, emptyAssessment.completedCount)
        assertEquals(8, emptyAssessment.totalCount)
        assertEquals(0, emptyAssessment.readinessPercent)
        assertEquals(ListingReadinessLevel.EARLY_DRAFT, emptyAssessment.readinessLevel)
        assertTrue(emptyAssessment.calculationExplanation.contains("0 of 8 = 0%"))
        assertTrue(
            emptyAssessment.calculationExplanation.contains(
                "never vehicle quality, safety, or seller trust",
                ignoreCase = true
            )
        )

        // Incomplete listing missing photo, valid VIN, MPG, and with 39-char description
        val shortDesc = "A".repeat(ListingCoachEngine.MIN_DESCRIPTION_CHARS - 1)
        val partialInput = ListingCoachInput(
            hasPhoto = false,
            make = "Honda",
            model = "Civic",
            year = 2022L,
            price = 18_500L,
            mileage = 28_000L,
            vin = "KM8KRDAF5PU12345", // 16 chars -> invalid/incomplete
            drivetrain = "FWD",
            color = "Silver",
            mpgCombined = null,
            condition = "Excellent",
            city = "San Francisco, CA",
            acceptedPaymentMethods = listOf("Cash"),
            description = shortDesc
        )
        val partial = ListingCoachEngine.evaluate(partialInput)
        assertEquals(4, partial.completedCount) // basics, price, mileage, location_payment
        assertEquals(50, partial.readinessPercent)
        assertEquals(ListingReadinessLevel.GOOD_START, partial.readinessLevel)
        assertFalse(partial.items.first { it.id == "photo" }.isCompleted)
        assertFalse(partial.items.first { it.id == "vin" }.isCompleted)
        assertFalse(partial.items.first { it.id == "details" }.isCompleted)
        assertFalse(partial.items.first { it.id == "description" }.isCompleted)

        // Complete description at exact threshold, valid VIN, MPG, and photo
        val fullInput = partialInput.copy(
            hasPhoto = true,
            vin = "KM8KRDAF5PU123456",
            mpgCombined = 36L,
            description = "A".repeat(ListingCoachEngine.MIN_DESCRIPTION_CHARS)
        )
        val full = ListingCoachEngine.evaluate(fullInput)
        assertEquals(8, full.completedCount)
        assertEquals(100, full.readinessPercent)
        assertEquals(ListingReadinessLevel.ALL_FIELDS_FILLED, full.readinessLevel)
        assertTrue(full.items.all { it.isCompleted })
    }

    @Test
    fun `local price comparison hides range when fewer than 3 active comparable listings exist`() {
        val needsBasics = ListingCoachEngine.computeLocalPriceComparison(
            activeListings = listOf(makeCivic("1", 18_000L)),
            make = "",
            model = "Civic",
            year = 2021L,
            cityLabel = "San Francisco, CA",
            latitude = sfLat,
            longitude = sfLng
        )
        assertTrue(needsBasics is LocalPriceComparisonResult.NeedsMakeModelYear)

        // Include ineligible listings that must NOT count toward the 3 comparables:
        // - sold listing
        // - listing > 50 miles away (Sacramento ~75 mi away)
        // - listing > 2 years older (2018 vs 2021)
        // - different model (Accord)
        // - self listing matching excludeListingId
        val mixedPool = listOf(
            makeCivic("c1", 18_000L),
            makeCivic("c2", 20_000L),
            makeCivic("c_self", 19_500L),
            makeCivic("c_sold", 17_500L, status = "sold"),
            makeCivic("c_far", 19_000L, lat = 38.5816, lng = -121.4944), // Sacramento
            makeCivic("c_old", 14_500L, year = 2018L),
            makeCivic("c_accord", 22_000L, model = "Accord")
        )

        val insufficient = ListingCoachEngine.computeLocalPriceComparison(
            activeListings = mixedPool,
            make = "Honda",
            model = "Civic",
            year = 2021L,
            cityLabel = "San Francisco, CA",
            latitude = sfLat,
            longitude = sfLng,
            sellerPriceUsd = 19_500L,
            excludeListingId = "c_self"
        )
        assertTrue(insufficient is LocalPriceComparisonResult.InsufficientComparables)
        val insufficientTyped = insufficient as LocalPriceComparisonResult.InsufficientComparables
        assertEquals(2, insufficientTyped.foundCount)
        assertEquals(3, insufficientTyped.requiredCount)
    }

    @Test
    fun `local price comparison computes exact min median max and never alters seller price`() {
        val threeComps = listOf(
            makeCivic("c1", 18_000L, year = 2020L),
            makeCivic("c2", 21_000L, year = 2021L),
            makeCivic("c3", 25_000L, year = 2022L)
        )
        val oddResult = ListingCoachEngine.computeLocalPriceComparison(
            activeListings = threeComps,
            make = "honda",
            model = "civic",
            year = 2021L,
            cityLabel = "San Francisco, CA",
            latitude = sfLat,
            longitude = sfLng,
            sellerPriceUsd = 26_500L
        )
        assertTrue(oddResult is LocalPriceComparisonResult.Available)
        val odd = oddResult as LocalPriceComparisonResult.Available
        assertEquals(3, odd.comparableCount)
        assertEquals(18_000L, odd.minPriceUsd)
        assertEquals(21_000L, odd.medianPriceUsd)
        assertEquals(25_000L, odd.maxPriceUsd)
        assertEquals(26_500L, odd.sellerPriceUsd)
        assertTrue(odd.sellerPriceComparisonText.orEmpty().contains("above the local comparable range"))
        assertTrue(odd.sourceLabel.contains("3 active 2020–2022 Honda Civic listings"))

        // Even count median check (4 items: 18k, 20k, 22k, 26k -> median 21k)
        val fourComps = listOf(
            makeCivic("e1", 18_000L),
            makeCivic("e2", 20_000L),
            makeCivic("e3", 22_000L),
            makeCivic("e4", 26_000L)
        )
        val even = ListingCoachEngine.computeLocalPriceComparison(
            activeListings = fourComps,
            make = "Honda",
            model = "Civic",
            year = 2021L,
            cityLabel = "San Francisco, CA",
            latitude = sfLat,
            longitude = sfLng,
            sellerPriceUsd = 20_500L
        ) as LocalPriceComparisonResult.Available
        assertEquals(21_000L, even.medianPriceUsd)
        assertEquals(20_500L, even.sellerPriceUsd)
        assertTrue(even.sellerPriceComparisonText.orEmpty().contains("within the local comparable range"))
    }

    @Test
    fun `draft store persists and clears incomplete drafts per user`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val draft = ListingDraftData(
            vinText = "KM8KRDAF5PU123456",
            make = "Hyundai",
            model = "Tucson",
            yearText = "2023",
            priceText = "27400",
            selectedCity = "Oakland, CA",
            selectedPaymentMethods = listOf("Cash", "Escrow Transfer"),
            description = "Draft note in progress",
            savedAtEpochMs = 1_700_000_000L
        )

        val roundTrip = ListingDraftData.fromJsonString(draft.toJsonString())
        assertEquals(draft, roundTrip)
        assertNull(ListingDraftData.fromJsonString("{invalid-json"))

        ListingDraftStore.saveDraft(context, "user_a", draft)
        assertEquals(draft, ListingDraftStore.loadDraft(context, "user_a"))
        assertNull(ListingDraftStore.loadDraft(context, "user_b"))

        ListingDraftStore.clearDraft(context, "user_a")
        assertNull(ListingDraftStore.loadDraft(context, "user_a"))
    }

    @Test
    fun `ListingCoachCard shows readiness jump actions draft save non-blocking and Buyer Preview`() {
        var jumpedTarget: ListingCoachFieldTarget? = null
        var draftSaved = false
        var showPreview by mutableStateOf(false)

        val input = ListingCoachInput(
            hasPhoto = false,
            make = "Honda",
            model = "Civic",
            year = 2022L,
            price = 19_500L,
            mileage = null,
            vin = null,
            drivetrain = "FWD",
            color = "Silver",
            mpgCombined = null,
            condition = "Good",
            city = "San Francisco, CA",
            acceptedPaymentMethods = listOf("Cash"),
            description = "Short note"
        )
        val assessment = ListingCoachEngine.evaluate(input)
        val insufficientComp = ListingCoachEngine.computeLocalPriceComparison(
            activeListings = listOf(makeCivic("only_one", 18_500L)),
            make = input.make,
            model = input.model,
            year = input.year,
            cityLabel = input.city,
            latitude = input.latitude,
            longitude = input.longitude,
            sellerPriceUsd = input.price
        )

        composeRule.setContent {
            DriveLocalTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ListingCoachCard(
                        assessment = assessment,
                        priceComparison = insufficientComp,
                        onJumpToField = { jumpedTarget = it },
                        onOpenBuyerPreview = { showPreview = true },
                        onSaveDraft = { draftSaved = true },
                        draftSavedMessage = null
                    )
                }
                if (showPreview) {
                    ListingBuyerPreviewDialog(
                        input = input,
                        onDismiss = { showPreview = false }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("listing_coach_card").assertIsDisplayed()
        composeRule.onNodeWithTag("listing_coach_readiness_badge")
            .assertTextContains("${assessment.completedCount}/${assessment.totalCount} · ${assessment.readinessPercent}%", substring = true)
        composeRule.onNodeWithTag("listing_coach_calculation_note")
            .assertTextContains("Readiness counts completed listing fields only", substring = true)

        // Expand detailed explanation ("How it works")
        composeRule.onNodeWithTag("listing_coach_how_calculated_toggle").performClick()
        composeRule.onNodeWithTag("listing_coach_calculation_note")
            .assertTextContains("never vehicle quality, safety, or seller trust", substring = true)

        // Too few local comparisons: explains transparently instead of showing price range
        composeRule.onNodeWithTag("listing_coach_price_comparison")
            .performScrollTo()
            .assertTextContains("Too few local comparisons yet (1 of 3 required", substring = true)

        // Jump action works directly from checklist row
        composeRule.onNodeWithTag("coach_jump_photo").performScrollTo().performClick()
        assertEquals(ListingCoachFieldTarget.PHOTO, jumpedTarget)

        // Non-blocking Save Draft works on incomplete listing
        composeRule.onNodeWithTag("coach_save_draft_button").performScrollTo().performClick()
        assertTrue(draftSaved)

        // Open and close Buyer Preview
        composeRule.onNodeWithTag("coach_buyer_preview_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("listing_buyer_preview_dialog").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithText("2022 Honda Civic", substring = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        )
        composeRule.onNodeWithTag("buyer_preview_close_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("listing_buyer_preview_dialog").assertDoesNotExist()
    }

    @Test
    fun `EditActiveListingDialog integrates coach local comparisons without changing price and preserves validation`() {
        val editingCar = makeCivic("target", 21_500L).copy(
            vin = null,
            mpgCombined = 35L,
            description = "Well maintained" // < 40 chars initially
        )
        val comps = listOf(
            makeCivic("c1", 19_000L),
            makeCivic("c2", 21_000L),
            makeCivic("c3", 23_000L)
        )
        var savedPrice: Long? = null
        var savedDescription: String? = null

        composeRule.setContent {
            DriveLocalTheme {
                EditActiveListingDialog(
                    listing = editingCar,
                    onDismiss = {},
                    onSave = { price, _, _, desc, onComplete ->
                        savedPrice = price
                        savedDescription = desc
                        onComplete(true)
                    },
                    allActiveListings = comps + editingCar,
                    searchRadiusMiles = 50
                )
            }
        }

        // Coach card shows available local comparison range & source, and original price remains 21500
        composeRule.onNodeWithTag("listing_coach_card").assertIsDisplayed()
        composeRule.onNodeWithTag("listing_coach_price_comparison")
            .performScrollTo()
            .assertTextContains("$19,000 – $23,000 (Median $21,000)", substring = true)
            .assertTextContains("Source: 3 active", substring = true)
        composeRule.onNodeWithTag("edit_listing_price_input").performScrollTo().assertTextContains("21500", substring = true)

        // Existing validation blocks saving empty description
        composeRule.onNodeWithTag("edit_listing_description_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("edit_listing_save_button").performClick()
        composeRule.onNodeWithText("Seller description cannot be empty.")
            .performScrollTo()
            .assertIsDisplayed()
        assertNull(savedPrice)

        // Updating description (even if concise) is non-blocking and saves with seller's exact price untouched
        composeRule.onNodeWithTag("edit_listing_description_input")
            .performScrollTo()
            .performTextInput("Clean title, fresh brake pads and recent synthetic oil change.")
        composeRule.onNodeWithTag("edit_listing_save_button").performClick()
        composeRule.waitForIdle()
        assertEquals(21_500L, savedPrice)
        assertNotNull(savedDescription)
        assertTrue(savedDescription!!.contains("Clean title"))
    }
}
