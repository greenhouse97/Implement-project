package com.example

import android.net.Uri
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.model.CarListing
import com.example.data.model.PhysicalHandoverChecklistEngine
import com.example.data.model.SafeExchangeZoneType
import com.example.data.model.SavedSearch
import com.example.data.model.SavedSearchMatchEngine
import com.example.data.repository.GooglePlacesRepository
import com.example.data.repository.PlacesSearchResult
import com.example.ui.components.CustomMeetupSpotDialog
import com.example.ui.components.MeetupSpotSearchBar
import com.example.ui.components.PhysicalHandoverChecklistCard
import com.example.ui.theme.DriveLocalTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class MeetupPlacesAndAlertsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val placesRepo = GooglePlacesRepository()

    @Test
    fun `parsePlacesResponse parses police bank and dmv spots and skips malformed rows`() {
        val json = """
            {
              "places": [
                {
                  "id": "p1",
                  "displayName": {"text": "SFPD Northern Station"},
                  "formattedAddress": "1125 Fillmore St, San Francisco, CA",
                  "location": {"latitude": 37.7801, "longitude": -122.4324},
                  "types": ["police", "point_of_interest"]
                },
                {
                  "id": "p2",
                  "displayName": {"text": "Bay Credit Union Branch"},
                  "formattedAddress": "500 Market St, San Francisco, CA",
                  "location": {"latitude": 37.7902, "longitude": -122.3991},
                  "types": ["bank"]
                },
                {
                  "id": "p3",
                  "displayName": {"text": "California DMV Office"},
                  "formattedAddress": "1377 Fell St, San Francisco, CA",
                  "location": {"latitude": 37.7731, "longitude": -122.4419},
                  "types": ["local_government_office"]
                },
                {
                  "id": "bad_no_loc",
                  "displayName": {"text": "Missing Location"}
                },
                {
                  "id": "bad_no_name",
                  "location": {"latitude": 37.7, "longitude": -122.4}
                }
              ]
            }
        """.trimIndent()

        val parsed = placesRepo.parsePlacesResponse(
            rawJson = json,
            cityLabel = "San Francisco, CA",
            fallbackType = SafeExchangeZoneType.VEHICLE_AREA
        )

        assertEquals(3, parsed.size)
        assertEquals(SafeExchangeZoneType.POLICE_SAFE_ZONE, parsed[0].type)
        assertEquals("1125 Fillmore St, San Francisco, CA", parsed[0].address)
        assertTrue(parsed[0].isLivePlace)
        assertEquals(SafeExchangeZoneType.BANK_BRANCH, parsed[1].type)
        assertEquals(SafeExchangeZoneType.DMV_OFFICE, parsed[2].type)
    }

    @Test
    fun `searchSafeMeetupSpots validates short queries and unconfigured key`() = runBlocking {
        val shortResult = placesRepo.searchSafeMeetupSpots(
            query = "a",
            nearLat = 37.7749,
            nearLng = -122.4194,
            cityLabel = "San Francisco, CA",
            apiKey = "AIzaSyValidKeyPlaceholderForTestCheck"
        )
        assertTrue(shortResult is PlacesSearchResult.Error)

        val unconfiguredResult = placesRepo.searchSafeMeetupSpots(
            query = "police station",
            nearLat = 37.7749,
            nearLng = -122.4194,
            cityLabel = "San Francisco, CA",
            apiKey = "DEFAULT_VALUE"
        )
        assertTrue(unconfiguredResult is PlacesSearchResult.KeyNotConfigured)
    }

    @Test
    fun `SavedSearchMatchEngine matches active listings with EV alias mileage radius and dedupes`() {
        val evCar = CarListing(
            id = "ev_1",
            title = "2023 Hyundai Ioniq 5",
            make = "Hyundai",
            model = "Ioniq 5",
            year = 2023L,
            bodyType = "SUV",
            fuelType = "Electric",
            price = 28500L,
            mileage = 18000L,
            city = "San Francisco, CA",
            latitude = 37.775,
            longitude = -122.419,
            status = "active"
        )
        val soldEv = evCar.copy(id = "ev_sold", status = "sold")
        val farEv = evCar.copy(id = "ev_far", latitude = 34.0522, longitude = -118.2437)
        val gasSedan = CarListing(
            id = "sedan_1",
            title = "2021 Honda Civic",
            make = "Honda",
            model = "Civic",
            year = 2021L,
            bodyType = "Sedan",
            fuelType = "Gas",
            price = 19000L,
            mileage = 35000L,
            city = "Oakland, CA",
            latitude = 37.8044,
            longitude = -122.2712,
            status = "active"
        )

        val evAlert = SavedSearch(
            id = "alert_ev",
            label = "Local EVs",
            bodyType = "EV",
            maxPrice = 35000L,
            maxMileage = 30000L,
            radiusMiles = 25L,
            centerLat = 37.7749,
            centerLng = -122.4194,
            alertsEnabled = true
        )
        val hyundaiAlert = SavedSearch(
            id = "alert_hyundai",
            label = "Hyundai Ioniq",
            keyword = "ioniq",
            bodyType = "All",
            maxPrice = 40000L,
            radiusMiles = 50L,
            centerLat = 37.7749,
            centerLng = -122.4194,
            alertsEnabled = true
        )
        val disabledAlert = SavedSearch(
            id = "alert_off",
            label = "Disabled Civic",
            keyword = "civic",
            bodyType = "All",
            maxPrice = 50000L,
            alertsEnabled = false
        )

        val matches = SavedSearchMatchEngine.findMatches(
            savedSearches = listOf(evAlert, hyundaiAlert, disabledAlert),
            listings = listOf(evCar, soldEv, farEv, gasSedan)
        )

        assertEquals(2, matches.size)
        assertTrue(matches.all { it.matchingListingIds == listOf("ev_1") })
        assertEquals(1, SavedSearchMatchEngine.uniqueMatchCount(matches))
    }

    @Test
    fun `PhysicalHandoverChecklistCard supports photo attach and remove without premature review nudge`() {
        val firstStepId = PhysicalHandoverChecklistEngine.STEPS.first().id
        val firstTag = firstStepId.lowercase()
        var removedId: String? = null

        composeRule.setContent {
            DriveLocalTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    PhysicalHandoverChecklistCard(
                        completedIds = setOf(firstStepId),
                        timestamps = mapOf(firstStepId to "10:15 AM"),
                        isSyncedWithCounterparty = true,
                        onToggleItem = {},
                        attachedPhotoUris = mapOf(firstStepId to Uri.parse("content://media/picker/1")),
                        onAttachPhoto = { _, _ -> },
                        onRemovePhoto = { removedId = it },
                        onLeaveReview = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("handover_photo_attached_$firstTag").assertIsDisplayed()
        composeRule.onNodeWithTag("handover_remove_photo_$firstTag").performClick()
        assertEquals(firstStepId, removedId)
        composeRule.onNodeWithTag("handover_review_nudge_card").assertDoesNotExist()
    }

    @Test
    fun `PhysicalHandoverChecklistCard shows review nudge when all steps complete`() {
        val allIds = PhysicalHandoverChecklistEngine.STEPS.map { it.id }.toSet()
        var reviewClicked = false

        composeRule.setContent {
            DriveLocalTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    PhysicalHandoverChecklistCard(
                        completedIds = allIds,
                        timestamps = emptyMap(),
                        isSyncedWithCounterparty = true,
                        onToggleItem = {},
                        onAttachPhoto = { _, _ -> },
                        onRemovePhoto = {},
                        onLeaveReview = { reviewClicked = true }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("handover_leave_review_button").performScrollTo().performClick()
        assertTrue(reviewClicked)
    }

    @Test
    fun `MeetupSpotSearchBar quick chips fire search`() {
        var searchedQuery: String? = null
        var searchedType: SafeExchangeZoneType? = null

        composeRule.setContent {
            DriveLocalTheme {
                MeetupSpotSearchBar(
                    searchQuery = "",
                    isSearching = false,
                    searchStatusMessage = null,
                    onQueryChange = {},
                    onSearch = { q, t ->
                        searchedQuery = q
                        searchedType = t
                    },
                    onOpenCustomSpotDialog = {}
                )
            }
        }

        composeRule.onNodeWithTag("directions_quick_bank").performClick()
        assertEquals("bank credit union", searchedQuery)
        assertEquals(SafeExchangeZoneType.BANK_BRANCH, searchedType)
    }

    @Test
    fun `CustomMeetupSpotDialog validates inputs and emits name and address`() {
        var confirmedName: String? = null
        var confirmedAddress: String? = null

        composeRule.setContent {
            DriveLocalTheme {
                CustomMeetupSpotDialog(
                    initialCity = "San Francisco, CA",
                    isResolving = false,
                    onDismiss = {},
                    onConfirm = { name, addr ->
                        confirmedName = name
                        confirmedAddress = addr
                    }
                )
            }
        }

        composeRule.onNodeWithTag("custom_spot_confirm_button").performClick()
        composeRule.onNodeWithTag("custom_spot_error_text").assertIsDisplayed()

        composeRule.onNodeWithTag("custom_spot_name_input").performTextInput("Civic Center Police")
        composeRule.onNodeWithTag("custom_spot_address_input").performTextInput("850 Bryant St, SF")
        composeRule.onNodeWithTag("custom_spot_confirm_button").performClick()

        assertEquals("Civic Center Police", confirmedName)
        assertEquals("850 Bryant St, SF", confirmedAddress)
    }
}
