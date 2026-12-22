package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class PerformanceTimeRange(
    val label: String,
    val shortLabel: String,
    val days: Int?
) {
    SEVEN_DAYS(label = "Last 7 Days", shortLabel = "7D", days = 7),
    THIRTY_DAYS(label = "Last 30 Days", shortLabel = "30D", days = 30),
    ALL_TIME(label = "All Time", shortLabel = "All", days = null)
}

@Keep
@IgnoreExtraProperties
data class ListingDailyViewEvent(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val sellerId: String = "",
    val dayKey: String = "",
    val epochDay: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ListingSaveEvent(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val sellerId: String = "",
    val dayKey: String = "",
    val epochDay: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface PerformanceTrend {
    data class LimitedData(val reason: String) : PerformanceTrend
    data class Unavailable(val reason: String) : PerformanceTrend
    data class Available(
        val metricLabel: String,
        val currentCount: Int,
        val previousCount: Int,
        val delta: Int,
        val summary: String,
        val isPositive: Boolean,
        val isFlat: Boolean
    ) : PerformanceTrend
}

enum class PerformanceSuggestionAction {
    EDIT_LISTING,
    OPEN_INBOX,
    VIEW_LISTING
}

data class PerformanceSuggestion(
    val id: String,
    val title: String,
    val detail: String,
    val actionLabel: String?,
    val actionType: PerformanceSuggestionAction?
)

data class ListingPerformanceItem(
    val listing: CarListing,
    val viewsCount: Int,
    val uniqueViewDaysCount: Int,
    val savesInRangeCount: Int,
    val totalCurrentSavesCount: Int,
    val inquiriesCount: Int,
    val awaitingReplyCount: Int,
    val hasLimitedData: Boolean,
    val dataNotice: String?,
    val trend: PerformanceTrend,
    val coachAssessment: ListingCoachAssessment,
    val suggestions: List<PerformanceSuggestion>
)

data class SellerPerformanceDashboardData(
    val timeRange: PerformanceTimeRange,
    val activeListingsCount: Int,
    val totalViews: Int,
    val totalSavesInRange: Int,
    val totalCurrentSaves: Int,
    val totalInquiries: Int,
    val totalAwaitingReply: Int,
    val items: List<ListingPerformanceItem>,
    val hasLimitedOverallData: Boolean
)

object ListingPerformanceEngine {
    const val MILLIS_PER_DAY = 86_400_000L
    const val MIN_COMBINED_VIEWS_FOR_TREND = 4
    const val HIGH_VIEWS_NO_INQUIRY_THRESHOLD = 5

    fun epochDayFromEpochMs(epochMs: Long): Long =
        Math.floorDiv(epochMs, MILLIS_PER_DAY)

    fun dayKeyFromEpochMs(epochMs: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date(epochMs))
    }

    fun uniqueViewDocumentId(listingId: String, dayKey: String, viewerUid: String): String =
        "${listingId}_${dayKey}_${viewerUid}"

    fun saveDocumentId(listingId: String, buyerUid: String): String =
        "${listingId}_${buyerUid}"

    fun shouldTrackView(listing: CarListing, viewerUid: String): Boolean =
        viewerUid.isNotBlank() &&
            listing.id.isNotBlank() &&
            listing.sellerId.isNotBlank() &&
            listing.status == "active" &&
            viewerUid != listing.sellerId

    fun shouldTrackSave(listing: CarListing, buyerUid: String): Boolean =
        buyerUid.isNotBlank() &&
            listing.id.isNotBlank() &&
            listing.sellerId.isNotBlank() &&
            listing.status == "active" &&
            buyerUid != listing.sellerId

    private fun extractViewDedupeKey(event: ListingDailyViewEvent): String =
        event.id.takeIf { it.isNotBlank() }
            ?: "${event.listingId}_${event.dayKey}_${event.epochDay}"

    private fun isOwnedBySellerActor(docId: String, sellerId: String): Boolean =
        docId.isNotBlank() && sellerId.isNotBlank() && docId.endsWith("_$sellerId")

    private fun resolveEpochDay(
        explicitEpochDay: Long,
        dayKey: String,
        timestamp: Timestamp?
    ): Long? {
        if (explicitEpochDay > 0L) return explicitEpochDay
        if (dayKey.length == 10) {
            runCatching {
                val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                    isLenient = false
                }
                fmt.parse(dayKey)?.time?.let { return epochDayFromEpochMs(it) }
            }
        }
        return timestamp?.toDate()?.time?.let(::epochDayFromEpochMs)
    }

    fun aggregateDashboard(
        sellerId: String,
        myListings: List<CarListing>,
        viewEvents: List<ListingDailyViewEvent>,
        saveEvents: List<ListingSaveEvent>,
        conversations: List<Conversation>,
        timeRange: PerformanceTimeRange,
        nowMillis: Long = System.currentTimeMillis()
    ): SellerPerformanceDashboardData {
        val todayEpochDay = epochDayFromEpochMs(nowMillis)
        val windowDays = timeRange.days
        val windowStartDay = windowDays?.let { todayEpochDay - (it - 1).toLong() }

        val activeListings = myListings
            .filter { it.status == "active" && it.sellerId == sellerId && it.id.isNotBlank() }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }

        val validViewsByListing = viewEvents
            .asSequence()
            .filter {
                it.sellerId == sellerId &&
                    it.listingId.isNotBlank() &&
                    !isOwnedBySellerActor(it.id, sellerId)
            }
            .distinctBy { extractViewDedupeKey(it) }
            .groupBy { it.listingId }

        val validSavesByListing = saveEvents
            .asSequence()
            .filter {
                it.sellerId == sellerId &&
                    it.listingId.isNotBlank() &&
                    !isOwnedBySellerActor(it.id, sellerId)
            }
            .distinctBy { it.id.ifBlank { "${it.listingId}_${it.dayKey}" } }
            .groupBy { it.listingId }

        val sellerInquiriesByListing = conversations
            .asSequence()
            .filter {
                it.sellerId == sellerId &&
                    it.buyerId.isNotBlank() &&
                    it.buyerId != sellerId &&
                    it.listingId.isNotBlank()
            }
            .groupBy { it.listingId }

        val items = activeListings.map { listing ->
            val listingViews = validViewsByListing[listing.id].orEmpty()
            val viewsInWindow = listingViews.filter { event ->
                val day = resolveEpochDay(event.epochDay, event.dayKey, event.createdAt)
                windowStartDay == null || (day != null && day in windowStartDay..todayEpochDay)
            }
            val uniqueViewDays = viewsInWindow
                .mapNotNull { resolveEpochDay(it.epochDay, it.dayKey, it.createdAt) }
                .distinct()
                .count()

            val listingSaves = validSavesByListing[listing.id].orEmpty()
            val savesInWindow = listingSaves.count { event ->
                val day = resolveEpochDay(event.epochDay, event.dayKey, event.createdAt)
                windowStartDay == null || (day != null && day in windowStartDay..todayEpochDay)
            }

            val listingConversations = sellerInquiriesByListing[listing.id].orEmpty()
            val inquiriesInWindow = listingConversations.filter { conv ->
                val convEpochMs = (conv.createdAt ?: conv.updatedAt)?.toDate()?.time
                if (windowStartDay == null) {
                    true
                } else {
                    val convDay = convEpochMs?.let(::epochDayFromEpochMs)
                    convDay != null && convDay in windowStartDay..todayEpochDay
                }
            }
            val awaitingReplyCount = inquiriesInWindow.count { conv ->
                conv.lastSenderId.isNotBlank() && conv.lastSenderId != sellerId
            }

            val trend = computeViewTrend(
                listing = listing,
                listingViews = listingViews,
                timeRange = timeRange,
                todayEpochDay = todayEpochDay
            )

            val coachAssessment = ListingCoachEngine.evaluateListing(listing)
            val totalSignals = viewsInWindow.size + savesInWindow + inquiriesInWindow.size
            val hasLimitedData = totalSignals < MIN_COMBINED_VIEWS_FOR_TREND ||
                trend is PerformanceTrend.LimitedData

            val dataNotice = buildDataNotice(
                listing = listing,
                viewsInRange = viewsInWindow.size,
                totalSaves = listingSaves.size,
                inquiriesInRange = inquiriesInWindow.size,
                timeRange = timeRange,
                todayEpochDay = todayEpochDay
            )

            val suggestions = buildSuggestions(
                listing = listing,
                coachAssessment = coachAssessment,
                viewsInRange = viewsInWindow.size,
                inquiriesInRange = inquiriesInWindow.size,
                awaitingReplyCount = awaitingReplyCount,
                totalSaves = listingSaves.size
            )

            ListingPerformanceItem(
                listing = listing,
                viewsCount = viewsInWindow.size,
                uniqueViewDaysCount = uniqueViewDays,
                savesInRangeCount = savesInWindow,
                totalCurrentSavesCount = listingSaves.size,
                inquiriesCount = inquiriesInWindow.size,
                awaitingReplyCount = awaitingReplyCount,
                hasLimitedData = hasLimitedData,
                dataNotice = dataNotice,
                trend = trend,
                coachAssessment = coachAssessment,
                suggestions = suggestions
            )
        }

        val totalViews = items.sumOf { it.viewsCount }
        val totalSavesInRange = items.sumOf { it.savesInRangeCount }
        val totalCurrentSaves = items.sumOf { it.totalCurrentSavesCount }
        val totalInquiries = items.sumOf { it.inquiriesCount }
        val totalAwaitingReply = items.sumOf { it.awaitingReplyCount }
        val hasLimitedOverallData = items.isNotEmpty() &&
            (totalViews + totalCurrentSaves + totalInquiries) < MIN_COMBINED_VIEWS_FOR_TREND

        return SellerPerformanceDashboardData(
            timeRange = timeRange,
            activeListingsCount = items.size,
            totalViews = totalViews,
            totalSavesInRange = totalSavesInRange,
            totalCurrentSaves = totalCurrentSaves,
            totalInquiries = totalInquiries,
            totalAwaitingReply = totalAwaitingReply,
            items = items,
            hasLimitedOverallData = hasLimitedOverallData
        )
    }

    private fun computeViewTrend(
        listing: CarListing,
        listingViews: List<ListingDailyViewEvent>,
        timeRange: PerformanceTimeRange,
        todayEpochDay: Long
    ): PerformanceTrend {
        val days = timeRange.days ?: return PerformanceTrend.Unavailable(
            "Select 7D or 30D to compare consecutive periods."
        )

        val currentStart = todayEpochDay - (days - 1).toLong()
        val previousEnd = currentStart - 1L
        val previousStart = currentStart - days.toLong()

        val listingCreatedDay = listing.createdAt?.toDate()?.time?.let(::epochDayFromEpochMs)
        if (listingCreatedDay != null && listingCreatedDay > currentStart) {
            return PerformanceTrend.LimitedData(
                "Limited data — this listing is newer than a full $days-day comparison window."
            )
        }

        val currentViews = listingViews.count { event ->
            val day = resolveEpochDay(event.epochDay, event.dayKey, event.createdAt)
            day != null && day in currentStart..todayEpochDay
        }
        val previousViews = listingViews.count { event ->
            val day = resolveEpochDay(event.epochDay, event.dayKey, event.createdAt)
            day != null && day in previousStart..previousEnd
        }

        val combined = currentViews + previousViews
        if (combined < MIN_COMBINED_VIEWS_FOR_TREND) {
            return PerformanceTrend.LimitedData(
                if (combined == 0) {
                    "Limited data — no unique daily views recorded across the last ${days * 2} days."
                } else {
                    "Limited data — only $combined tracked views across both $days-day windows (too few to show a trend)."
                }
            )
        }

        val delta = currentViews - previousViews
        val summary = when {
            delta > 0 -> "+$delta unique daily views vs prior $days days ($currentViews vs $previousViews)"
            delta < 0 -> "$delta unique daily views vs prior $days days ($currentViews vs $previousViews)"
            else -> "Same view count as prior $days days ($currentViews vs $previousViews)"
        }
        return PerformanceTrend.Available(
            metricLabel = "Unique Daily Views",
            currentCount = currentViews,
            previousCount = previousViews,
            delta = delta,
            summary = summary,
            isPositive = delta > 0,
            isFlat = delta == 0
        )
    }

    private fun buildDataNotice(
        listing: CarListing,
        viewsInRange: Int,
        totalSaves: Int,
        inquiriesInRange: Int,
        timeRange: PerformanceTimeRange,
        todayEpochDay: Long
    ): String? {
        val createdDay = listing.createdAt?.toDate()?.time?.let(::epochDayFromEpochMs)
        val isNewListing = createdDay != null && (todayEpochDay - createdDay) < 2L
        return when {
            viewsInRange == 0 && totalSaves == 0 && inquiriesInRange == 0 -> {
                if (isNewListing) {
                    "New listing — buyer activity can take a few days to appear. Counts signed-in viewers once per day and excludes you."
                } else {
                    "No views, saves, or inquiries recorded in ${timeRange.label.lowercase(Locale.US)}. View & save tracking started with Listing Performance."
                }
            }
            viewsInRange == 0 && inquiriesInRange > 0 -> {
                "Showing $inquiriesInRange inquiry thread(s). Historical views before view tracking began are unavailable."
            }
            else -> null
        }
    }

    private fun buildSuggestions(
        listing: CarListing,
        coachAssessment: ListingCoachAssessment,
        viewsInRange: Int,
        inquiriesInRange: Int,
        awaitingReplyCount: Int,
        totalSaves: Int
    ): List<PerformanceSuggestion> {
        val result = mutableListOf<PerformanceSuggestion>()

        if (awaitingReplyCount > 0) {
            result += PerformanceSuggestion(
                id = "reply_${listing.id}",
                title = "$awaitingReplyCount buyer ${if (awaitingReplyCount == 1) "inquiry" else "inquiries"} awaiting reply",
                detail = "A buyer sent the latest message. Replying promptly keeps test-drive and inspection coordination moving.",
                actionLabel = "Open Inbox",
                actionType = PerformanceSuggestionAction.OPEN_INBOX
            )
        }

        val missingItems = coachAssessment.items.filter { !it.isCompleted }
        if (missingItems.isNotEmpty()) {
            val missingPreview = missingItems.take(2).joinToString(" & ") { it.title }
            result += PerformanceSuggestion(
                id = "complete_${listing.id}",
                title = "Complete missing details (${coachAssessment.completedCount}/${coachAssessment.totalCount})",
                detail = "Add $missingPreview to answer buyer questions upfront. You stay in control of all edits.",
                actionLabel = "Improve Listing",
                actionType = PerformanceSuggestionAction.EDIT_LISTING
            )
        }

        if (viewsInRange >= HIGH_VIEWS_NO_INQUIRY_THRESHOLD && inquiriesInRange == 0) {
            result += PerformanceSuggestion(
                id = "convert_${listing.id}",
                title = "$viewsInRange views with no inquiries yet",
                detail = "Consider clarifying meetup hours, recent maintenance, or reviewing local comparable prices. Your listing and price are never changed automatically.",
                actionLabel = "Review Listing",
                actionType = PerformanceSuggestionAction.EDIT_LISTING
            )
        }

        if (result.isEmpty() && viewsInRange == 0 && totalSaves == 0 && inquiriesInRange == 0) {
            result += PerformanceSuggestion(
                id = "new_${listing.id}",
                title = "Listing details look ready for shoppers",
                detail = "All ${coachAssessment.totalCount} Listing Coach fields are filled in. Preview how your listing appears to buyers while traffic builds.",
                actionLabel = "View Listing",
                actionType = PerformanceSuggestionAction.VIEW_LISTING
            )
        }

        return result.take(3)
    }
}
