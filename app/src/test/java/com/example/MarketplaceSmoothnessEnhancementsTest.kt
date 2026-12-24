package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CarListing
import com.example.data.model.Conversation
import com.example.data.model.ConversationFilterEngine
import com.example.data.model.ConversationRoleFilter
import com.example.data.model.ConversationStatusFilter
import com.example.data.model.FavoriteListing
import com.example.data.model.FavoritePriceStatus
import com.example.data.model.ListingShareHelper
import com.example.data.model.SavedPriceDropEngine
import com.example.data.model.UnreadConversationEngine
import com.example.data.model.VehicleSaleConfirmation
import com.example.data.repository.MarketplaceLocalPrefsStore
import com.example.ui.components.ReportListingSheetContent
import com.example.ui.screens.SavedCarRowCard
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
class MarketplaceSmoothnessEnhancementsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `UnreadConversationEngine detects unread incoming replies and clears when marked read`() {
        val convFromOther = Conversation(
            id = "c1",
            listingId = "l1",
            buyerId = "me",
            sellerId = "seller_1",
            lastSenderId = "seller_1",
            lastMessage = "Yes, still available",
            updatedAt = Timestamp(Date(1_700_000_005_000L))
        )
        val convFromMe = Conversation(
            id = "c2",
            listingId = "l2",
            buyerId = "buyer_2",
            sellerId = "me",
            lastSenderId = "me",
            lastMessage = "See you at 3pm",
            updatedAt = Timestamp(Date(1_700_000_010_000L))
        )

        assertTrue(UnreadConversationEngine.isUnread(convFromOther, "me", emptyMap()))
        assertFalse(UnreadConversationEngine.isUnread(convFromMe, "me", emptyMap()))
        assertEquals(1, UnreadConversationEngine.unreadCount(listOf(convFromOther, convFromMe), "me", emptyMap()))

        val seen = mapOf("c1" to 1_700_000_006_000L)
        assertFalse(UnreadConversationEngine.isUnread(convFromOther, "me", seen))
        assertEquals(0, UnreadConversationEngine.unreadCount(listOf(convFromOther, convFromMe), "me", seen))

        val newerReply = convFromOther.copy(updatedAt = Timestamp(Date(1_700_000_020_000L)))
        assertTrue(UnreadConversationEngine.isUnread(newerReply, "me", seen))
    }

    @Test
    fun `ConversationFilterEngine filters by role status keyword and excludes cancelled sales`() {
        val unreadBuying = Conversation(
            id = "c1",
            listingTitle = "2020 Subaru Outback",
            buyerId = "me",
            buyerName = "Alex",
            sellerId = "s1",
            sellerName = "Morgan",
            lastSenderId = "s1",
            lastMessage = "Clean title ready",
            updatedAt = Timestamp(Date(1_700_000_010_000L))
        )
        val pendingSelling = Conversation(
            id = "c2",
            listingTitle = "2019 Honda Civic",
            buyerId = "b2",
            buyerName = "Taylor",
            sellerId = "me",
            sellerName = "Alex",
            lastSenderId = "me",
            lastMessage = "Meet at bank",
            updatedAt = Timestamp(Date(1_700_000_005_000L))
        )
        val finalizedSelling = Conversation(
            id = "c3",
            listingTitle = "2018 Toyota RAV4",
            buyerId = "b3",
            buyerName = "Jordan",
            sellerId = "me",
            sellerName = "Alex",
            lastSenderId = "me",
            lastMessage = "Handover complete",
            updatedAt = Timestamp(Date(1_700_000_003_000L))
        )
        val cancelledSaleConv = Conversation(
            id = "c4",
            listingTitle = "2017 Mazda3",
            buyerId = "b4",
            buyerName = "Sam",
            sellerId = "me",
            sellerName = "Alex",
            lastSenderId = "me",
            lastMessage = "Withdrawn",
            updatedAt = Timestamp(Date(1_700_000_001_000L))
        )

        val sales = mapOf(
            "c2" to VehicleSaleConfirmation(id = "c2", status = "pending_buyer"),
            "c3" to VehicleSaleConfirmation(id = "c3", status = "completed", buyerConfirmed = true, sellerConfirmed = true),
            "c4" to VehicleSaleConfirmation(id = "c4", status = "cancelled")
        )
        val all = listOf(unreadBuying, pendingSelling, finalizedSelling, cancelledSaleConv)

        val unreadOnly = ConversationFilterEngine.filter(
            conversations = all,
            currentUserId = "me",
            roleFilter = ConversationRoleFilter.ALL,
            statusFilter = ConversationStatusFilter.UNREAD,
            query = "",
            readTimestamps = emptyMap(),
            saleConfirmations = sales
        )
        assertEquals(listOf("c1"), unreadOnly.map { it.id })

        val pendingSellingOnly = ConversationFilterEngine.filter(
            conversations = all,
            currentUserId = "me",
            roleFilter = ConversationRoleFilter.SELLING,
            statusFilter = ConversationStatusFilter.SALE_PENDING,
            query = "bank",
            readTimestamps = emptyMap(),
            saleConfirmations = sales
        )
        assertEquals(listOf("c2"), pendingSellingOnly.map { it.id })

        val finalizedOnly = ConversationFilterEngine.filter(
            conversations = all,
            currentUserId = "me",
            roleFilter = ConversationRoleFilter.ALL,
            statusFilter = ConversationStatusFilter.FINALIZED,
            query = "",
            readTimestamps = emptyMap(),
            saleConfirmations = sales
        )
        assertEquals(listOf("c3"), finalizedOnly.map { it.id })
    }

    @Test
    fun `SavedPriceDropEngine flags live price drops unchanged prices and sold listings`() {
        val favorites = listOf(
            FavoriteListing(listingId = "l1", title = "2020 Civic", price = 18500L),
            FavoriteListing(listingId = "l2", title = "2021 Corolla", price = 19000L),
            FavoriteListing(listingId = "l3", title = "2019 Accord", price = 17500L)
        )
        val liveListings = listOf(
            CarListing(id = "l1", title = "2020 Civic", price = 17200L, status = "active"),
            CarListing(id = "l2", title = "2021 Corolla", price = 19500L, status = "active"),
            CarListing(id = "l3", title = "2019 Accord", price = 17500L, status = "sold")
        )
        val baselines = mapOf("l1" to 18500L, "l2" to 19000L)

        val result = SavedPriceDropEngine.evaluate(favorites, liveListings, baselines)

        val s1 = result.getValue("l1")
        assertTrue(s1.hasPriceDrop)
        assertEquals(1300L, s1.dropUsd)
        assertEquals(17200L, s1.livePriceUsd)
        assertFalse(s1.isSold)

        val s2 = result.getValue("l2")
        assertFalse(s2.hasPriceDrop)
        assertEquals(0L, s2.dropUsd)
        assertEquals(19500L, s2.livePriceUsd)

        val s3 = result.getValue("l3")
        assertFalse(s3.hasPriceDrop)
        assertTrue(s3.isSold)
        assertEquals(17500L, s3.baselinePriceUsd)
    }

    @Test
    fun `ListingShareHelper formats rich share text and support report text`() {
        val car = CarListing(
            id = "car_42",
            title = "2021 Mazda CX-5 Touring",
            price = 22400L,
            mileage = 34200L,
            fuelType = "Gasoline",
            transmission = "Automatic",
            condition = "Excellent",
            city = "Austin, TX",
            vin = "JM3KFBCM0M0123456",
            sellerId = "seller_9",
            sellerName = "Jordan",
            sellerVerified = true
        )

        val share = ListingShareHelper.buildShareText(car, distanceMiles = 4.2)
        assertTrue(share.contains("2021 Mazda CX-5 Touring — $22,400"))
        assertTrue(share.contains("34,200 mi"))
        assertTrue(share.contains("Austin, TX (4.2 mi away)"))
        assertTrue(share.contains("JM3KFBCM0M0123456"))
        assertTrue(share.contains("Verified Seller ID"))

        val report = ListingShareHelper.buildSupportReportText(car, "Suspicious or scam pricing", "Asking half market value via wire only")
        assertTrue(report.contains("car_42"))
        assertTrue(report.contains("Suspicious or scam pricing"))
        assertTrue(report.contains("Asking half market value via wire only"))
    }

    @Test
    fun `MarketplaceLocalPrefsStore isolates per-user read timestamps baseline prices and reports`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val store = MarketplaceLocalPrefsStore(context)

        store.saveReadConversationTimestamps("user_a", mapOf("conv_1" to 12345L))
        store.saveSavedBaselinePrices("user_a", mapOf("car_1" to 21000L))
        store.saveReportedListings("user_a", mapOf("car_9" to "Fake VIN or odometer concern"))

        assertEquals(mapOf("conv_1" to 12345L), store.loadReadConversationTimestamps("user_a"))
        assertEquals(mapOf("car_1" to 21000L), store.loadSavedBaselinePrices("user_a"))
        assertEquals(mapOf("car_9" to "Fake VIN or odometer concern"), store.loadReportedListings("user_a"))

        assertTrue(store.loadReadConversationTimestamps("user_b").isEmpty())
        assertTrue(store.loadSavedBaselinePrices("user_b").isEmpty())
        assertTrue(store.loadReportedListings("user_b").isEmpty())
    }

    @Test
    fun `ReportListingSheetContent validates Other reason details before submitting`() {
        val car = CarListing(id = "car_77", title = "2020 Subaru Forester")
        var submittedReason: String? = null
        var submittedDetails: String? = null

        composeRule.setContent {
            DriveLocalTheme {
                ReportListingSheetContent(
                    listing = car,
                    alreadyReportedReason = null,
                    isSubmitting = false,
                    errorMessage = null,
                    onDismiss = {},
                    onSubmit = { reason, details ->
                        submittedReason = reason
                        submittedDetails = details
                    }
                )
            }
        }

        val otherIndex = ListingShareHelper.REPORT_REASONS.lastIndex
        composeRule.onNodeWithTag("report_reason_$otherIndex").performScrollTo().performClick()
        composeRule.onNodeWithTag("report_submit_button").performScrollTo().performClick()

        composeRule.onNodeWithTag("report_validation_error").assertIsDisplayed()
        assertEquals(null, submittedReason)

        composeRule.onNodeWithTag("report_details_input").performScrollTo()
            .performTextInput("VIN sticker mismatches door jamb")
        composeRule.onNodeWithTag("report_submit_button").performScrollTo().performClick()

        assertEquals(ListingShareHelper.REPORT_REASONS[otherIndex], submittedReason)
        assertEquals("VIN sticker mismatches door jamb", submittedDetails)
    }

    @Test
    fun `SavedCarRowCard and unread badge render price drops and count`() {
        val carStatus = FavoritePriceStatus(
            listingId = "car_drop_1",
            baselinePriceUsd = 19500L,
            livePriceUsd = 18000L,
            dropUsd = 1500L,
            isSold = false
        )

        composeRule.setContent {
            DriveLocalTheme {
                Column(modifier = Modifier.padding(16.dp)) {
                    BadgedBox(
                        badge = {
                            Badge(modifier = Modifier.testTag("messages_nav_unread_badge")) {
                                Text("3")
                            }
                        }
                    ) {
                        Icon(Icons.Outlined.Forum, contentDescription = "Messages")
                    }
                    SavedCarRowCard(
                        listingId = "car_drop_1",
                        title = "2020 Honda Civic EX",
                        price = carStatus.livePriceUsd,
                        subtitle = "28,000 mi · Austin, TX",
                        imageKey = "civic",
                        photoBase64 = null,
                        priceStatus = carStatus,
                        onClick = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("messages_nav_unread_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("saved_price_drop_badge_car_drop_1", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Was \$19,500", useUnmergedTree = true).assertIsDisplayed()
    }
}
