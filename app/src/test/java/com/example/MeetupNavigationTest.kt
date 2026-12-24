package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.data.model.CarListing
import com.example.data.model.MapLayerStyle
import com.example.data.model.MeetupNavigationEngine
import com.example.data.model.SafeExchangeZoneType
import com.example.data.repository.GoogleRoutesRepository
import com.example.ui.screens.MeetupDirectionsContent
import com.example.ui.theme.DriveLocalTheme
import kotlinx.coroutines.runBlocking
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
class MeetupNavigationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleCar = CarListing(
        id = "car_42",
        sellerId = "seller_9",
        sellerName = "Alex Rivera",
        title = "2022 Honda Civic Touring",
        year = 2022L,
        price = 23500L,
        city = "San Francisco, CA",
        latitude = 37.7749,
        longitude = -122.4194
    )

    @Test
    fun `decodeGooglePolyline decodes standard Google encoded sample accurately`() {
        val decoded = MeetupNavigationEngine.decodeGooglePolyline("_p~iF~ps|U_ulLnnqC_mqNvxq`@")
        assertEquals(3, decoded.size)
        assertEquals(38.5, decoded[0].latitude, 0.0001)
        assertEquals(-120.2, decoded[0].longitude, 0.0001)
        assertEquals(40.7, decoded[1].latitude, 0.0001)
        assertEquals(-120.95, decoded[1].longitude, 0.0001)
        assertEquals(43.252, decoded[2].latitude, 0.0001)
        assertEquals(-126.453, decoded[2].longitude, 0.0001)
    }

    @Test
    fun `estimateStraightLineRoute returns fallback curve with minimum duration`() {
        val route = MeetupNavigationEngine.estimateStraightLineRoute(
            originLat = 37.7749,
            originLng = -122.4194,
            destLat = 37.7751,
            destLng = -122.4192
        )
        assertFalse(route.isLiveGoogleRoute)
        assertTrue(route.durationMinutes >= 3)
        assertTrue(route.distanceMiles >= 0.2)
        assertEquals(5, route.encodedPolylinePoints.size)
    }

    @Test
    fun `buildSafeExchangeZones creates four public meetup options`() {
        val zones = MeetupNavigationEngine.buildSafeExchangeZones(sampleCar)
        assertEquals(4, zones.size)
        assertEquals(
            setOf(
                SafeExchangeZoneType.VEHICLE_AREA,
                SafeExchangeZoneType.POLICE_SAFE_ZONE,
                SafeExchangeZoneType.BANK_BRANCH,
                SafeExchangeZoneType.DMV_OFFICE
            ),
            zones.map { it.type }.toSet()
        )
        assertTrue(zones.all { it.name.isNotBlank() && it.cityLabel == "San Francisco, CA" })
    }

    @Test
    fun `uri and share pin builders produce valid Google Maps links`() {
        val navUri = MeetupNavigationEngine.buildGoogleMapsNavigationUriString(37.7749, -122.4194)
        assertTrue(navUri.startsWith("google.navigation:q=37.774900,-122.419400"))

        val webUrl = MeetupNavigationEngine.buildGoogleMapsWebDirectionsUrl(37.7749, -122.4194)
        assertTrue(webUrl.startsWith("https://www.google.com/maps/dir/?api=1&destination="))

        val zone = MeetupNavigationEngine.buildSafeExchangeZones(sampleCar)[1]
        val route = MeetupNavigationEngine.estimateStraightLineRoute(37.78, -122.42, zone.latitude, zone.longitude)
        val msg = MeetupNavigationEngine.buildSharePinMessage(sampleCar.title, zone, route)
        assertTrue(msg.contains("Police Safe-Exchange Lot"))
        assertTrue(msg.contains("2022 Honda Civic Touring"))
        assertTrue(msg.contains("https://www.google.com/maps/dir/?api=1"))
    }

    @Test
    fun `routes repository falls back without network when API key is unset`() = runBlocking {
        val repo = GoogleRoutesRepository()
        val result = repo.computeDrivingRoute(
            originLat = 37.7749,
            originLng = -122.4194,
            destLat = 37.8044,
            destLng = -122.2712,
            apiKey = "MAPS_API_KEY_DEFAULT_VALUE"
        )
        assertFalse(result.isLiveGoogleRoute)
        assertTrue(result.sourceLabel.contains("MAPS_API_KEY"))
        assertTrue(result.distanceMiles > 5.0)
    }

    @Test
    fun `directions screen switches layers selects zone and fires share and navigate callbacks`() {
        val zones = MeetupNavigationEngine.buildSafeExchangeZones(sampleCar)
        var selectedZoneIdSeen = zones.first().id
        var shareClicks = 0
        var navigateClicks = 0

        composeRule.setContent {
            var activeLayer by remember { mutableStateOf(MapLayerStyle.NORMAL) }
            var activeZone by remember { mutableStateOf(zones.first()) }
            val route = remember(activeZone) {
                MeetupNavigationEngine.estimateStraightLineRoute(
                    originLat = 37.76,
                    originLng = -122.44,
                    destLat = activeZone.latitude,
                    destLng = activeZone.longitude
                )
            }
            DriveLocalTheme {
                MeetupDirectionsContent(
                    car = sampleCar,
                    originLat = 37.76,
                    originLng = -122.44,
                    originLabel = "Mission",
                    zones = zones,
                    selectedZone = activeZone,
                    mapLayer = activeLayer,
                    routeResult = route,
                    isLoadingRoute = false,
                    isMapsKeyConfigured = false,
                    hasCoarseLocation = false,
                    canSharePin = true,
                    isSharingPin = false,
                    onSelectZone = {
                        activeZone = it
                        selectedZoneIdSeen = it.id
                    },
                    onSelectLayer = { activeLayer = it },
                    onRecenterGps = {},
                    onSharePin = { shareClicks += 1 },
                    onOpenExternalNavigation = { navigateClicks += 1 },
                    onBack = {}
                )
            }
        }

        // Missing key banner & fallback radar preview are visible
        composeRule.onNodeWithTag("directions_missing_key_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("directions_radar_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("directions_route_summary").assertIsDisplayed()

        // Switch layer chips and verify the active layer badge updates
        composeRule.onNodeWithTag("directions_layer_satellite").performClick()
        composeRule.onNodeWithTag("directions_active_layer_badge").assertTextEquals("Satellite")
        composeRule.onNodeWithTag("directions_layer_traffic").performClick()
        composeRule.onNodeWithTag("directions_active_layer_badge").assertTextEquals("Traffic")

        // Select Police Safe-Exchange zone
        val policeZone = zones.first { it.type == SafeExchangeZoneType.POLICE_SAFE_ZONE }
        composeRule.onNodeWithTag("directions_zone_${policeZone.id}").performClick()
        assertEquals(policeZone.id, selectedZoneIdSeen)

        // Fire share pin & turn-by-turn actions
        composeRule.onNodeWithTag("directions_share_pin_button").performClick()
        composeRule.onNodeWithTag("directions_start_navigation_button").performClick()
        assertEquals(1, shareClicks)
        assertEquals(1, navigateClicks)
    }
}
