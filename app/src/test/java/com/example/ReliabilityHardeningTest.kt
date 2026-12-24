package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.model.CarListing
import com.example.data.model.MapLayerStyle
import com.example.data.model.MeetupNavigationEngine
import com.example.ui.components.InlineErrorRetryBanner
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.screens.MeetupDirectionsContent
import com.example.ui.theme.DriveLocalTheme
import com.example.util.ErrorMessageMapper
import com.example.util.RapidTapGuard
import com.google.firebase.firestore.FirebaseFirestoreException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.SocketTimeoutException
import java.net.UnknownHostException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class ReliabilityHardeningTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleCar = CarListing(
        id = "car_99",
        sellerId = "seller_1",
        sellerName = "Jordan Lee",
        title = "2021 Toyota Camry SE",
        year = 2021L,
        price = 21900L,
        city = "Austin, TX",
        latitude = 30.2672,
        longitude = -97.7431
    )

    @Test
    fun `errorMessageMapper translates firestore network and internal errors cleanly`() {
        val unavailable = FirebaseFirestoreException("offline", FirebaseFirestoreException.Code.UNAVAILABLE)
        assertTrue(ErrorMessageMapper.toUserMessage(unavailable).contains("offline", ignoreCase = true))

        val denied = FirebaseFirestoreException("PERMISSION_DENIED: missing", FirebaseFirestoreException.Code.PERMISSION_DENIED)
        assertTrue(ErrorMessageMapper.toUserMessage(denied).contains("permission", ignoreCase = true))

        val unauth = FirebaseFirestoreException("expired", FirebaseFirestoreException.Code.UNAUTHENTICATED)
        assertTrue(ErrorMessageMapper.toUserMessage(unauth).contains("sign in", ignoreCase = true))

        val aborted = FirebaseFirestoreException("conflict", FirebaseFirestoreException.Code.ABORTED)
        assertTrue(ErrorMessageMapper.toUserMessage(aborted).contains("updated elsewhere", ignoreCase = true))

        val throttled = FirebaseFirestoreException("quota", FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED)
        assertTrue(ErrorMessageMapper.toUserMessage(throttled).contains("Too many requests", ignoreCase = true))

        assertTrue(ErrorMessageMapper.toUserMessage(SocketTimeoutException("boom")).contains("timed out", ignoreCase = true))
        assertTrue(ErrorMessageMapper.toUserMessage(UnknownHostException("no dns")).contains("No internet", ignoreCase = true))

        val jsonBlob = RuntimeException("""{"error":{"code":500,"message":"internal"}}""")
        assertEquals("Fallback copy", ErrorMessageMapper.toUserMessage(jsonBlob, "Fallback copy"))
    }

    @Test
    fun `rapidTapGuard drops duplicate taps inside debounce window and allows after`() {
        val guard = RapidTapGuard(minIntervalMs = 600L)
        assertTrue(guard.allow(1_000L))
        assertFalse(guard.allow(1_200L))
        assertFalse(guard.allow(1_599L))
        assertTrue(guard.allow(1_600L))
    }

    @Test
    fun `offlineStatusBanner and inlineErrorRetryBanner invoke callbacks cleanly`() {
        var offlineRetries = 0
        var bannerRetries = 0
        var secondaryClicks = 0

        composeRule.setContent {
            DriveLocalTheme {
                androidx.compose.foundation.layout.Column {
                    OfflineStatusBanner(
                        isOffline = true,
                        onRetryConnection = { offlineRetries += 1 }
                    )
                    InlineErrorRetryBanner(
                        title = "Sync failed",
                        message = "Check your signal and try again.",
                        onRetry = { bannerRetries += 1 },
                        secondaryLabel = "Copy Link",
                        onSecondaryAction = { secondaryClicks += 1 },
                        testTag = "test_error_banner"
                    )
                }
            }
        }

        composeRule.onNodeWithTag("global_offline_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("global_offline_retry_button").performClick()
        composeRule.onNodeWithTag("test_error_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("test_error_banner_retry").performClick()
        composeRule.onNodeWithTag("test_error_banner_secondary").performClick()

        assertEquals(1, offlineRetries)
        assertEquals(1, bannerRetries)
        assertEquals(1, secondaryClicks)
    }

    @Test
    fun `directions screen surfaces launch error with copy link and post-share open chat banner`() {
        val zones = MeetupNavigationEngine.buildSafeExchangeZones(sampleCar)
        val route = MeetupNavigationEngine.estimateStraightLineRoute(30.25, -97.76, zones.first().latitude, zones.first().longitude)
        var copyClicks = 0
        var openChatId: String? = null
        var retryNavClicks = 0

        composeRule.setContent {
            DriveLocalTheme {
                MeetupDirectionsContent(
                    car = sampleCar,
                    originLat = 30.25,
                    originLng = -97.76,
                    originLabel = "South Congress",
                    zones = zones,
                    selectedZone = zones.first(),
                    mapLayer = MapLayerStyle.NORMAL,
                    routeResult = route,
                    isLoadingRoute = false,
                    isMapsKeyConfigured = false,
                    hasCoarseLocation = false,
                    canSharePin = true,
                    isSharingPin = false,
                    launchFailed = true,
                    successBannerMessage = "Meetup pin shared in chat.",
                    openChatConversationId = "conv_77",
                    onSelectZone = {},
                    onSelectLayer = {},
                    onRecenterGps = {},
                    onSharePin = {},
                    onOpenExternalNavigation = { retryNavClicks += 1 },
                    onCopyMapLink = { copyClicks += 1 },
                    onOpenChat = { openChatId = it },
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("directions_launch_error_banner").assertIsDisplayed()
        composeRule.onNodeWithText("Could not open Google Maps").assertIsDisplayed()
        composeRule.onNodeWithTag("directions_launch_error_banner_secondary").performClick()
        composeRule.onNodeWithTag("directions_launch_error_banner_retry").performClick()
        composeRule.onNodeWithTag("directions_success_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("directions_success_banner_action").performClick()

        assertEquals(1, copyClicks)
        assertEquals(1, retryNavClicks)
        assertEquals("conv_77", openChatId)
    }
}
