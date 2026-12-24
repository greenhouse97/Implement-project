package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.data.model.CarListing
import com.example.data.model.DealershipDirectoryEngine
import com.example.data.model.DealershipProfile
import com.example.data.model.DealershipWithStats
import com.example.data.model.LocationFilterState
import com.example.data.model.SellerRatingSummary
import com.example.data.model.TradeInCondition
import com.example.data.model.TradeInEstimatorEngine
import com.example.data.model.TradeInInput
import com.example.data.model.TradeInSegment
import com.example.data.repository.GooglePlacesRepository
import com.example.data.repository.PlacesDealerSearchResult
import com.example.ui.components.DealerProfileSetupContent
import com.example.ui.components.TradeInEstimatorContent
import com.example.ui.screens.RegisteredDealershipCard
import com.example.ui.theme.DriveLocalTheme
import com.example.ui.viewmodel.ExploreFilterState
import com.example.ui.viewmodel.matchesExploreFilters
import kotlinx.coroutines.runBlocking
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
class DealershipsAndTradeInTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val placesRepo = GooglePlacesRepository()

    @Test
    fun `TradeInEstimatorEngine rewards clean title lower mileage and computes net price`() {
        val cleanLowMiles = TradeInEstimatorEngine.estimate(
            input = TradeInInput(
                year = 2022,
                segment = TradeInSegment.COMPACT_SUV,
                mileage = 28_000L,
                condition = TradeInCondition.EXCELLENT,
                hasCleanTitle = true,
                vehicleLabel = "2022 Honda CR-V"
            ),
            targetDealerCarPriceUsd = 26_500L
        )
        val brandedHighMiles = TradeInEstimatorEngine.estimate(
            input = TradeInInput(
                year = 2022,
                segment = TradeInSegment.COMPACT_SUV,
                mileage = 115_000L,
                condition = TradeInCondition.FAIR,
                hasCleanTitle = false,
                vehicleLabel = "2022 Honda CR-V"
            ),
            targetDealerCarPriceUsd = 26_500L
        )

        assertTrue(cleanLowMiles.lowUsd < cleanLowMiles.midUsd)
        assertTrue(cleanLowMiles.midUsd < cleanLowMiles.highUsd)
        assertTrue(cleanLowMiles.midUsd > brandedHighMiles.midUsd * 2)
        assertEquals(26_500L - cleanLowMiles.midUsd, cleanLowMiles.netEstimatedPriceUsd)
        assertTrue(cleanLowMiles.disclaimer.contains("Estimated trade-in range only", ignoreCase = true))

        val inquiry = TradeInEstimatorEngine.formatChatInquiryMessage(
            dealerName = "Bayou Motors",
            targetListingTitle = "2023 Toyota RAV4",
            input = TradeInInput(year = 2022, vehicleLabel = "2022 Honda CR-V", mileage = 28_000L),
            estimate = cleanLowMiles
        )
        assertTrue(inquiry.contains("Bayou Motors"))
        assertTrue(inquiry.contains("2023 Toyota RAV4"))
        assertTrue(inquiry.contains("2022 Honda CR-V"))
        assertTrue(inquiry.contains("28,000 mi"))
    }

    @Test
    fun `DealershipDirectoryEngine filters by warranty verified specialty and ranks verified nearest first`() {
        val dealerA = DealershipProfile(
            id = "dealer_a",
            dealerId = "dealer_a",
            ownerUid = "dealer_a",
            name = "Bayou Auto Group",
            city = "Marksville, LA",
            latitude = 31.1280,
            longitude = -92.0662,
            warrantySummary = "90-Day / 3,000-mi Powertrain Warranty",
            warrantyMonths = 3,
            specialtyMakes = listOf("Toyota", "Honda"),
            verifiedDealer = false,
            active = true
        )
        val dealerB = DealershipProfile(
            id = "dealer_b",
            dealerId = "dealer_b",
            ownerUid = "dealer_b",
            name = "Pelican Certified Motors",
            city = "Alexandria, LA",
            latitude = 31.3113,
            longitude = -92.4451,
            warrantySummary = "Dealer Inspected · As-Is",
            warrantyMonths = 0,
            specialtyMakes = listOf("Ford"),
            verifiedDealer = true,
            active = true
        )
        val pausedDealer = dealerA.copy(id = "dealer_paused", dealerId = "dealer_paused", active = false)

        val listing1 = CarListing(
            id = "car_1",
            sellerId = "dealer_a",
            sellerName = "Bayou Auto Group",
            sellerType = "DEALER",
            dealerId = "dealer_a",
            dealerName = "Bayou Auto Group",
            dealerWarrantyLabel = "90-Day / 3,000-mi Powertrain Warranty",
            status = "active"
        )
        val listing2 = CarListing(
            id = "car_2",
            sellerId = "dealer_b",
            sellerName = "Pelican Certified Motors",
            sellerType = "DEALER",
            dealerId = "dealer_b",
            status = "active"
        )

        val ranked = DealershipDirectoryEngine.filterAndRankDealerships(
            dealerships = listOf(dealerA, dealerB, pausedDealer),
            activeListings = listOf(listing1, listing2),
            sellerRatingsMap = mapOf("dealer_a" to SellerRatingSummary(4.9, 14)),
            verifiedSellerIds = emptySet(),
            searchQuery = "",
            userLat = 31.1280,
            userLng = -92.0662,
            onlyVerified = false,
            onlyWithWarranty = false
        )

        assertEquals(2, ranked.size)
        // Verified dealer ranks first
        assertEquals("dealer_b", ranked.first().profile.dealerId)
        assertEquals(1, ranked.first().activeInventoryCount)
        assertEquals(4.9, ranked[1].averageRating ?: 0.0, 0.01)

        val warrantyOnly = DealershipDirectoryEngine.filterAndRankDealerships(
            dealerships = listOf(dealerA, dealerB),
            activeListings = listOf(listing1, listing2),
            sellerRatingsMap = emptyMap(),
            verifiedSellerIds = emptySet(),
            searchQuery = "Honda",
            userLat = 31.1280,
            userLng = -92.0662,
            onlyVerified = false,
            onlyWithWarranty = true
        )
        assertEquals(1, warrantyOnly.size)
        assertEquals("dealer_a", warrantyOnly.first().profile.dealerId)

        val inv = DealershipDirectoryEngine.inventoryForDealership("dealer_a", listOf(listing1, listing2))
        assertEquals(listOf("car_1"), inv.map { it.id })
    }

    @Test
    fun `Explore onlyDealers filter excludes private sellers and keeps dealer listings`() {
        val loc = LocationFilterState(limitByRadius = false)
        val dealerCar = CarListing(
            id = "d1",
            title = "2022 Toyota Camry",
            make = "Toyota",
            model = "Camry",
            price = 21_500L,
            sellerType = "DEALER",
            dealerId = "dealer_1",
            status = "active"
        )
        val privateCar = CarListing(
            id = "p1",
            title = "2018 Honda Civic",
            make = "Honda",
            model = "Civic",
            price = 14_500L,
            sellerType = "PRIVATE",
            status = "active"
        )
        val filter = ExploreFilterState(onlyDealers = true)

        assertTrue(matchesExploreFilters(dealerCar, 5.0, loc, filter))
        assertFalse(matchesExploreFilters(privateCar, 5.0, loc, filter))
    }

    @Test
    fun `GooglePlacesRepository searchNearbyDealerships validates input and parses Places JSON`() = runBlocking {
        val shortErr = placesRepo.searchNearbyDealerships(
            query = "x",
            nearLat = 31.1280,
            nearLng = -92.0662,
            cityLabel = "Marksville, LA",
            apiKey = "AIzaSyPlaceholderKey"
        )
        assertTrue(shortErr is PlacesDealerSearchResult.Error)

        val missingKey = placesRepo.searchNearbyDealerships(
            query = "Toyota",
            nearLat = 31.1280,
            nearLng = -92.0662,
            cityLabel = "Marksville, LA",
            apiKey = "DEFAULT_VALUE"
        )
        assertTrue(missingKey is PlacesDealerSearchResult.KeyNotConfigured)

        val rawJson = """
            {
              "places": [
                {
                  "id": "far_dealer",
                  "displayName": {"text": "Alexandria Toyota"},
                  "formattedAddress": "6060 Coliseum Blvd, Alexandria, LA",
                  "location": {"latitude": 31.2981, "longitude": -92.4871}
                },
                {
                  "id": "near_dealer",
                  "displayName": {"text": "Avoyelles Auto Mart"},
                  "formattedAddress": "302 Tunica Dr W, Marksville, LA",
                  "location": {"latitude": 31.1292, "longitude": -92.0705}
                }
              ]
            }
        """.trimIndent()
        val parsed = placesRepo.parseDealerPlacesResponse(
            rawJson = rawJson,
            cityLabel = "Marksville, LA",
            nearLat = 31.1280,
            nearLng = -92.0662
        )
        assertEquals(2, parsed.size)
        // Nearest dealership sorted first
        assertEquals("Avoyelles Auto Mart", parsed.first().name)
        assertTrue(parsed[0].distanceMiles < parsed[1].distanceMiles)
    }

    @Test
    fun `TradeInEstimatorContent calculates range and submits prefilled dealer inquiry`() {
        var submittedMessage: String? = null
        val targetCar = CarListing(
            id = "car_dealer_1",
            title = "2023 Mazda CX-5",
            price = 25_000L,
            sellerId = "dealer_1",
            sellerType = "DEALER",
            dealerId = "dealer_1",
            dealerName = "Bayou Auto Group"
        )

        composeRule.setContent {
            DriveLocalTheme {
                TradeInEstimatorContent(
                    dealerName = "Bayou Auto Group",
                    targetListing = targetCar,
                    onSendTradeInMessage = { submittedMessage = it },
                    onCancel = {}
                )
            }
        }

        composeRule.onNodeWithTag("trade_in_estimate_card").assertIsDisplayed()
        composeRule.onNodeWithTag("trade_in_net_difference").assertIsDisplayed()
        composeRule.onNodeWithTag("trade_in_vehicle_input").performTextInput("2020 Subaru Outback")
        composeRule.onNodeWithTag("trade_in_send_message_button").performScrollTo().performClick()

        val msg = submittedMessage
        assertNotNull(msg)
        assertTrue(msg!!.contains("Bayou Auto Group"))
        assertTrue(msg.contains("2023 Mazda CX-5"))
        assertTrue(msg.contains("2020 Subaru Outback"))
    }

    @Test
    fun `DealerProfileSetupContent validates name and saves dealership with warranty preset`() {
        var savedName: String? = null
        var savedWarranty: String? = null
        var savedMonths = -1

        composeRule.setContent {
            DriveLocalTheme {
                DealerProfileSetupContent(
                    existingProfile = null,
                    defaultCity = "Marksville, LA",
                    isSaving = false,
                    onSave = { name, _, _, _, _, warranty, months, _, _, _ ->
                        savedName = name
                        savedWarranty = warranty
                        savedMonths = months
                    },
                    onCancel = {}
                )
            }
        }

        composeRule.onNodeWithTag("dealer_setup_save_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("dealer_setup_error_text").assertIsDisplayed()

        composeRule.onNodeWithTag("dealer_setup_name_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("dealer_setup_name_input").performTextInput("Bayou Auto Group")
        composeRule.onNodeWithTag("dealer_warranty_preset_6").performScrollTo().performClick()
        composeRule.onNodeWithTag("dealer_setup_save_button").performScrollTo().performClick()

        assertEquals("Bayou Auto Group", savedName)
        assertEquals("6-Month / 6,000-mi Limited Warranty", savedWarranty)
        assertEquals(6, savedMonths)
    }

    @Test
    fun `RegisteredDealershipCard displays warranty badge verified badge and inventory count`() {
        var clicked = false
        val stats = DealershipWithStats(
            profile = DealershipProfile(
                id = "d_ui_1",
                dealerId = "d_ui_1",
                ownerUid = "d_ui_1",
                name = "Crescent City Motors",
                city = "New Orleans, LA",
                streetAddress = "900 Canal St",
                hoursLabel = "Mon–Sat 9 AM – 6 PM",
                warrantySummary = "12-Month / 12,000-mi Certified Warranty",
                warrantyMonths = 12,
                verifiedDealer = true,
                active = true
            ),
            distanceMiles = 4.2,
            activeInventoryCount = 5,
            averageRating = 4.8,
            reviewCount = 19
        )

        composeRule.setContent {
            DriveLocalTheme {
                RegisteredDealershipCard(
                    entry = stats,
                    onClick = { clicked = true }
                )
            }
        }

        composeRule.onNodeWithText("Crescent City Motors").assertIsDisplayed()
        composeRule.onNodeWithTag("dealer_warranty_badge_d_ui_1", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("5 active car(s)").assertIsDisplayed()
        composeRule.onNodeWithTag("dealer_visit_button_d_ui_1").performClick()
        assertTrue(clicked)
    }
}
