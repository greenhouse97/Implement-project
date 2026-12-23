package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.model.CarListing
import com.example.data.model.Conversation
import com.example.data.model.ListingDailyViewEvent
import com.example.data.model.ListingPerformanceEngine
import com.example.data.model.ListingSaveEvent
import com.example.data.model.PerformanceSuggestionAction
import com.example.data.model.PerformanceTimeRange
import com.example.data.model.PerformanceTrend
import com.example.data.model.UiState
import com.example.ui.components.ListingPerformanceDashboardDialog
import com.example.ui.components.ListingPerformanceSummaryCard
import com.example.ui.theme.DriveLocalTheme
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class ListingPerformanceTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sellerId = "seller_alice"
    private val nowMs = 1_766_448_000_000L // 2025-12-23T00:00:00Z approx
    private val todayEpochDay = ListingPerformanceEngine.epochDayFromEpochMs(nowMs)

    private fun tsDaysAgo(daysAgo: Int): Timestamp =
        Timestamp(Date(nowMs - daysAgo * ListingPerformanceEngine.MILLIS_PER_DAY))

    private fun makeListing(
        id: String,
        seller: String = sellerId,
        status: String = "active",
        price: Long = 24_500L,
        createdDaysAgo: Int = 20,
        completeDetails: Boolean = true
    ): CarListing = CarListing(
        id = id,
        sellerId = seller,
        sellerName = "Alice M.",
        title = "2022 Honda Civic EX",
        make = "Honda",
        model = "Civic",
        year = 2022L,
        price = price,
        mileage = 28_000L,
        bodyType = "Sedan",
        fuelType = "Gasoline",
        transmission = "Automatic",
        drivetrain = if (completeDetails) "FWD" else null,
        mpgCombined = if (completeDetails) 36L else null,
        condition = "Excellent",
        color = if (completeDetails) "Blue" else null,
        city = "San Francisco, CA",
        description = if (completeDetails) {
            "Single owner, clean title, synthetic oil changes every 5k miles, new Michelin tires."
        } else {
            "Nice car."
        },
        photoBase64 = if (completeDetails) "dGVzdA==" else null,
        vin = if (completeDetails) "1HGCV1F32NA000123" else null,
        acceptedPaymentMethods = listOf("Cash", "Cashier's Check"),
        status = status,
        createdAt = tsDaysAgo(createdDaysAgo)
    )

    private fun viewEvent(
        listingId: String,
        viewerUid: String,
        daysAgo: Int,
        eventSellerId: String = sellerId
    ): ListingDailyViewEvent {
        val eventMs = nowMs - daysAgo * ListingPerformanceEngine.MILLIS_PER_DAY
        val dayKey = ListingPerformanceEngine.dayKeyFromEpochMs(eventMs)
        val epochDay = ListingPerformanceEngine.epochDayFromEpochMs(eventMs)
        return ListingDailyViewEvent(
            id = ListingPerformanceEngine.uniqueViewDocumentId(listingId, dayKey, viewerUid),
            listingId = listingId,
            sellerId = eventSellerId,
            dayKey = dayKey,
            epochDay = epochDay,
            createdAt = Timestamp(Date(eventMs))
        )
    }

    private fun saveEvent(
        listingId: String,
        buyerUid: String,
        daysAgo: Int,
        eventSellerId: String = sellerId
    ): ListingSaveEvent {
        val eventMs = nowMs - daysAgo * ListingPerformanceEngine.MILLIS_PER_DAY
        val dayKey = ListingPerformanceEngine.dayKeyFromEpochMs(eventMs)
        val epochDay = ListingPerformanceEngine.epochDayFromEpochMs(eventMs)
        return ListingSaveEvent(
            id = ListingPerformanceEngine.saveDocumentId(listingId, buyerUid),
            listingId = listingId,
            sellerId = eventSellerId,
            dayKey = dayKey,
            epochDay = epochDay,
            createdAt = Timestamp(Date(eventMs))
        )
    }

    @Test
    fun `owner exclusion prevents tracking self views and self saves and filters active status`() {
        val activeCar = makeListing("car_1", seller = sellerId, status = "active")
        val soldCar = makeListing("car_sold", seller = sellerId, status = "sold")

        assertFalse(ListingPerformanceEngine.shouldTrackView(activeCar, sellerId))
        assertFalse(ListingPerformanceEngine.shouldTrackSave(activeCar, sellerId))
        assertFalse(ListingPerformanceEngine.shouldTrackView(activeCar, ""))
        assertFalse(ListingPerformanceEngine.shouldTrackView(soldCar, "buyer_bob"))
        assertFalse(ListingPerformanceEngine.shouldTrackSave(soldCar, "buyer_bob"))
        assertTrue(ListingPerformanceEngine.shouldTrackView(activeCar, "buyer_bob"))
        assertTrue(ListingPerformanceEngine.shouldTrackSave(activeCar, "buyer_bob"))

        // Even if spoofed/owner-suffixed events appear in memory, aggregateDashboard drops them
        val dashboard = ListingPerformanceEngine.aggregateDashboard(
            sellerId = sellerId,
            myListings = listOf(activeCar, soldCar),
            viewEvents = listOf(
                viewEvent("car_1", sellerId, daysAgo = 1), // owner view excluded
                viewEvent("car_1", "buyer_bob", daysAgo = 1),
                viewEvent("car_1", "buyer_carol", daysAgo = 1, eventSellerId = "other_seller")
            ),
            saveEvents = listOf(
                saveEvent("car_1", sellerId, daysAgo = 1), // owner save excluded
                saveEvent("car_1", "buyer_bob", daysAgo = 1)
            ),
            conversations = listOf(
                Conversation(
                    id = "car_1_self",
                    listingId = "car_1",
                    buyerId = sellerId,
                    sellerId = sellerId,
                    lastSenderId = sellerId,
                    createdAt = tsDaysAgo(1)
                )
            ),
            timeRange = PerformanceTimeRange.SEVEN_DAYS,
            nowMillis = nowMs
        )

        assertEquals(1, dashboard.activeListingsCount) // sold listing excluded
        val item = dashboard.items.single()
        assertEquals(1, item.viewsCount)
        assertEquals(1, item.totalCurrentSavesCount)
        assertEquals(0, item.inquiriesCount)
    }

    @Test
    fun `unique daily view deduplication and time range filtering aggregate deterministically`() {
        val listing = makeListing("car_range", createdDaysAgo = 45)
        val views = listOf(
            // Duplicate same buyer, same day -> deduplicates to 1
            viewEvent("car_range", "buyer_1", daysAgo = 0),
            viewEvent("car_range", "buyer_1", daysAgo = 0),
            // Different buyer same day -> +1
            viewEvent("car_range", "buyer_2", daysAgo = 0),
            // Same buyer on a different day within 7D -> +1
            viewEvent("car_range", "buyer_1", daysAgo = 3),
            // Prior 7D window (10 days ago -> included in 30D & All, excluded from 7D)
            viewEvent("car_range", "buyer_3", daysAgo = 10),
            // Older than 30D (35 days ago -> included in All only)
            viewEvent("car_range", "buyer_4", daysAgo = 35)
        )
        val saves = listOf(
            saveEvent("car_range", "buyer_1", daysAgo = 2),
            saveEvent("car_range", "buyer_3", daysAgo = 12),
            saveEvent("car_range", "buyer_4", daysAgo = 40)
        )
        val convs = listOf(
            Conversation(
                id = "c1",
                listingId = "car_range",
                buyerId = "buyer_1",
                sellerId = sellerId,
                lastSenderId = "buyer_1", // awaiting seller reply
                createdAt = tsDaysAgo(2)
            ),
            Conversation(
                id = "c2",
                listingId = "car_range",
                buyerId = "buyer_3",
                sellerId = sellerId,
                lastSenderId = sellerId, // seller already replied
                createdAt = tsDaysAgo(14)
            )
        )

        val d7 = ListingPerformanceEngine.aggregateDashboard(
            sellerId = sellerId,
            myListings = listOf(listing),
            viewEvents = views,
            saveEvents = saves,
            conversations = convs,
            timeRange = PerformanceTimeRange.SEVEN_DAYS,
            nowMillis = nowMs
        )
        val item7 = d7.items.single()
        assertEquals(3, item7.viewsCount)
        assertEquals(2, item7.uniqueViewDaysCount)
        assertEquals(1, item7.savesInRangeCount)
        assertEquals(3, item7.totalCurrentSavesCount)
        assertEquals(1, item7.inquiriesCount)
        assertEquals(1, item7.awaitingReplyCount)

        val d30 = ListingPerformanceEngine.aggregateDashboard(
            sellerId = sellerId,
            myListings = listOf(listing),
            viewEvents = views,
            saveEvents = saves,
            conversations = convs,
            timeRange = PerformanceTimeRange.THIRTY_DAYS,
            nowMillis = nowMs
        )
        val item30 = d30.items.single()
        assertEquals(4, item30.viewsCount)
        assertEquals(2, item30.savesInRangeCount)
        assertEquals(2, item30.inquiriesCount)
        assertEquals(1, item30.awaitingReplyCount)

        val dAll = ListingPerformanceEngine.aggregateDashboard(
            sellerId = sellerId,
            myListings = listOf(listing),
            viewEvents = views,
            saveEvents = saves,
            conversations = convs,
            timeRange = PerformanceTimeRange.ALL_TIME,
            nowMillis = nowMs
        )
        val itemAll = dAll.items.single()
        assertEquals(5, itemAll.viewsCount)
        assertEquals(3, itemAll.savesInRangeCount)
        assertEquals(2, itemAll.inquiriesCount)
        assertTrue(itemAll.trend is PerformanceTrend.Unavailable)
    }

    @Test
    fun `insufficient data and brand new listings gate trends honestly without statistical claims`() {
        val brandNewListing = makeListing("car_new", createdDaysAgo = 1)
        val sparseOlderListing = makeListing("car_sparse", createdDaysAgo = 25)
        val steadyOlderListing = makeListing("car_steady", createdDaysAgo = 25)

        val dashboard = ListingPerformanceEngine.aggregateDashboard(
            sellerId = sellerId,
            myListings = listOf(brandNewListing, sparseOlderListing, steadyOlderListing),
            viewEvents = listOf(
                // New listing with 2 views -> still too new for 7D vs prior 7D comparison
                viewEvent("car_new", "b1", daysAgo = 0),
                viewEvent("car_new", "b2", daysAgo = 0),
                // Sparse listing: only 2 combined views across 14 days (< MIN_COMBINED_VIEWS_FOR_TREND = 4)
                viewEvent("car_sparse", "b1", daysAgo = 2),
                viewEvent("car_sparse", "b2", daysAgo = 10),
                // Steady listing: 4 current views vs 1 prior view (combined = 5 >= 4)
                viewEvent("car_steady", "b1", daysAgo = 1),
                viewEvent("car_steady", "b2", daysAgo = 1),
                viewEvent("car_steady", "b3", daysAgo = 2),
                viewEvent("car_steady", "b4", daysAgo = 3),
                viewEvent("car_steady", "b5", daysAgo = 9)
            ),
            saveEvents = emptyList(),
            conversations = emptyList(),
            timeRange = PerformanceTimeRange.SEVEN_DAYS,
            nowMillis = nowMs
        )

        val newItem = dashboard.items.first { it.listing.id == "car_new" }
        assertTrue(newItem.hasLimitedData)
        assertTrue(newItem.trend is PerformanceTrend.LimitedData)

        val sparseItem = dashboard.items.first { it.listing.id == "car_sparse" }
        assertTrue(sparseItem.hasLimitedData)
        assertTrue(sparseItem.trend is PerformanceTrend.LimitedData)

        val steadyItem = dashboard.items.first { it.listing.id == "car_steady" }
        val trend = steadyItem.trend as PerformanceTrend.Available
        assertEquals(4, trend.currentCount)
        assertEquals(1, trend.previousCount)
        assertEquals(3, trend.delta)
        assertTrue(trend.isPositive)
        assertFalse(trend.summary.contains("%"))
    }

    @Test
    fun `suggestions reflect observable signals and never mutate listing price or text`() {
        val originalPrice = 19_900L
        val originalDesc = "Short."
        val incompleteCar = makeListing(
            id = "car_incomplete",
            price = originalPrice,
            createdDaysAgo = 20,
            completeDetails = false
        ).copy(description = originalDesc)

        val dashboard = ListingPerformanceEngine.aggregateDashboard(
            sellerId = sellerId,
            myListings = listOf(incompleteCar),
            viewEvents = (1..5).map { idx ->
                viewEvent("car_incomplete", "buyer_$idx", daysAgo = 1)
            },
            saveEvents = emptyList(),
            conversations = listOf(
                Conversation(
                    id = "conv_pending",
                    listingId = "car_incomplete",
                    buyerId = "buyer_99",
                    sellerId = sellerId,
                    lastSenderId = "buyer_99",
                    createdAt = tsDaysAgo(1)
                )
            ),
            timeRange = PerformanceTimeRange.SEVEN_DAYS,
            nowMillis = nowMs
        )

        val item = dashboard.items.single()
        val actionTypes = item.suggestions.mapNotNull { it.actionType }
        assertTrue(actionTypes.contains(PerformanceSuggestionAction.OPEN_INBOX))
        assertTrue(actionTypes.contains(PerformanceSuggestionAction.EDIT_LISTING))
        assertEquals(originalPrice, incompleteCar.price)
        assertEquals(originalDesc, incompleteCar.description)
    }

    @Test
    fun `summary card renders loading error retry and empty states accurately`() {
        var retried = false
        var opened = false
        var createClicked = false
        val stateHolder = androidx.compose.runtime.mutableStateOf<UiState<com.example.data.model.SellerPerformanceDashboardData>>(UiState.Loading)

        composeRule.setContent {
            DriveLocalTheme {
                ListingPerformanceSummaryCard(
                    dashboardState = stateHolder.value,
                    selectedRange = PerformanceTimeRange.SEVEN_DAYS,
                    onOpenDashboard = { opened = true },
                    onRetry = { retried = true },
                    onCreateListing = { createClicked = true }
                )
            }
        }
        composeRule.onNodeWithTag("listing_performance_summary_loading").assertIsDisplayed()

        composeRule.runOnUiThread {
            stateHolder.value = UiState.Error("Permissions missing")
        }
        composeRule.onNodeWithTag("listing_performance_summary_error").assertIsDisplayed()
        composeRule.onNodeWithTag("listing_performance_summary_retry").performClick()
        assertTrue(retried)

        composeRule.runOnUiThread {
            stateHolder.value = UiState.Success(
                ListingPerformanceEngine.aggregateDashboard(
                    sellerId = sellerId,
                    myListings = emptyList(),
                    viewEvents = emptyList(),
                    saveEvents = emptyList(),
                    conversations = emptyList(),
                    timeRange = PerformanceTimeRange.SEVEN_DAYS,
                    nowMillis = nowMs
                )
            )
        }
        composeRule.onNodeWithTag("listing_performance_summary_empty").assertIsDisplayed()
        composeRule.onNodeWithTag("listing_performance_open_button").performClick()
        assertTrue(opened)
    }

    @Test
    fun `dashboard dialog displays metrics limited data notice time range switching and suggestion actions`() {
        val car = makeListing("car_ui", createdDaysAgo = 20, completeDetails = false)
        val initialData = ListingPerformanceEngine.aggregateDashboard(
            sellerId = sellerId,
            myListings = listOf(car),
            viewEvents = listOf(viewEvent("car_ui", "buyer_1", daysAgo = 1)),
            saveEvents = listOf(saveEvent("car_ui", "buyer_1", daysAgo = 1)),
            conversations = emptyList(),
            timeRange = PerformanceTimeRange.SEVEN_DAYS,
            nowMillis = nowMs
        )
        var selectedRange = PerformanceTimeRange.SEVEN_DAYS
        var editClicked = false

        composeRule.setContent {
            DriveLocalTheme {
                ListingPerformanceDashboardDialog(
                    dashboardState = UiState.Success(initialData),
                    selectedRange = selectedRange,
                    onSelectRange = { selectedRange = it },
                    onRetry = {},
                    onEditListing = { editClicked = true },
                    onOpenListing = {},
                    onOpenInbox = {},
                    onCreateListing = {},
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("listing_performance_dashboard_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("perf_listing_card_car_ui").assertIsDisplayed()
        composeRule.onNodeWithTag("perf_limited_badge_car_ui").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Limited data", substring = true).fetchSemanticsNodes().isNotEmpty())

        composeRule.onNodeWithTag("perf_range_thirty_days").performClick()
        assertEquals(PerformanceTimeRange.THIRTY_DAYS, selectedRange)

        composeRule.onNodeWithTag("perf_edit_listing_car_ui").performScrollTo().performClick()
        assertTrue(editClicked)
    }

    @Test
    fun `price adjustment suggestion uses local comps and daily view velocity without altering listing`() {
        val sellerCar = makeListing("car_seller", price = 27_500L, createdDaysAgo = 20).copy(
            latitude = 37.7749,
            longitude = -122.4194
        )
        val comps = listOf(
            makeListing("comp_1", seller = "other_1", price = 22_000L).copy(latitude = 37.78, longitude = -122.42),
            makeListing("comp_2", seller = "other_2", price = 23_000L).copy(latitude = 37.76, longitude = -122.41),
            makeListing("comp_3", seller = "other_3", price = 24_000L).copy(latitude = 37.79, longitude = -122.43)
        )

        // With < 3 comps -> no price suggestion generated
        val insufficientDashboard = ListingPerformanceEngine.aggregateDashboard(
            sellerId = sellerId,
            myListings = listOf(sellerCar),
            viewEvents = listOf(viewEvent("car_seller", "b1", daysAgo = 1)),
            saveEvents = emptyList(),
            conversations = emptyList(),
            timeRange = PerformanceTimeRange.SEVEN_DAYS,
            nowMillis = nowMs,
            allActiveListings = comps.take(2)
        )
        assertEquals(null, insufficientDashboard.items.single().priceAdjustmentSuggestion)

        // With 3 comps and slow traffic -> non-automated range below current asking price
        val dashboard = ListingPerformanceEngine.aggregateDashboard(
            sellerId = sellerId,
            myListings = listOf(sellerCar),
            viewEvents = listOf(
                viewEvent("car_seller", "b1", daysAgo = 1),
                viewEvent("car_seller", "b2", daysAgo = 3)
            ),
            saveEvents = emptyList(),
            conversations = emptyList(),
            timeRange = PerformanceTimeRange.SEVEN_DAYS,
            nowMillis = nowMs,
            allActiveListings = comps + sellerCar
        )

        val item = dashboard.items.single()
        val suggestion = requireNotNull(item.priceAdjustmentSuggestion)
        assertEquals(27_500L, sellerCar.price) // never mutated automatically
        assertEquals(3, suggestion.comparableCount)
        assertEquals(23_000L, suggestion.compMedianUsd)
        assertEquals("Low demand", suggestion.demandLevel)
        assertTrue(suggestion.suggestedLowUsd <= suggestion.suggestedHighUsd)
        assertTrue(suggestion.suggestedHighUsd <= 27_500L)
        assertTrue(suggestion.nonAutomatedDisclaimer.contains("never changed automatically", ignoreCase = true))
        assertTrue(item.suggestions.any { it.id == "price_comp_car_seller" })
        assertEquals(2.0 / 7.0, item.dailyViewVelocity, 0.001)
    }

    @Test
    fun `dashboard dialog renders price adjustment suggestion card with velocity and review action`() {
        val sellerCar = makeListing("car_price_ui", price = 27_000L, createdDaysAgo = 20).copy(
            latitude = 37.7749,
            longitude = -122.4194
        )
        val comps = listOf(
            makeListing("comp_a", seller = "s1", price = 21_500L).copy(latitude = 37.78, longitude = -122.42),
            makeListing("comp_b", seller = "s2", price = 22_500L).copy(latitude = 37.76, longitude = -122.41),
            makeListing("comp_c", seller = "s3", price = 23_500L).copy(latitude = 37.79, longitude = -122.43)
        )
        val data = ListingPerformanceEngine.aggregateDashboard(
            sellerId = sellerId,
            myListings = listOf(sellerCar),
            viewEvents = listOf(
                viewEvent("car_price_ui", "b1", daysAgo = 0),
                viewEvent("car_price_ui", "b2", daysAgo = 1)
            ),
            saveEvents = emptyList(),
            conversations = emptyList(),
            timeRange = PerformanceTimeRange.SEVEN_DAYS,
            nowMillis = nowMs,
            allActiveListings = comps + sellerCar
        )
        var reviewClicked = false

        composeRule.setContent {
            DriveLocalTheme {
                ListingPerformanceDashboardDialog(
                    dashboardState = UiState.Success(data),
                    selectedRange = PerformanceTimeRange.SEVEN_DAYS,
                    onSelectRange = {},
                    onRetry = {},
                    onEditListing = { reviewClicked = true },
                    onOpenListing = {},
                    onOpenInbox = {},
                    onCreateListing = {},
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("perf_price_suggestion_car_price_ui").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("perf_velocity_car_price_ui").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithText("never changed automatically", substring = true, ignoreCase = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        composeRule.onNodeWithTag("perf_review_price_car_price_ui").performScrollTo().performClick()
        assertTrue(reviewClicked)
    }
}
