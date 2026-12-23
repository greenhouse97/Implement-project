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
import kotlin.math.roundToLong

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

data class PriceAdjustmentSuggestion(
    val currentPriceUsd: Long,
    val suggestedLowUsd: Long,
    val suggestedHighUsd: Long,
    val compMedianUsd: Long,
    val compMinUsd: Long,
    val compMaxUsd: Long,
    val comparableCount: Int,
    val sourceLabel: String,
    val demandLevel: String,
    val dailyViewVelocity: Double,
    val velocityLabel: String,
    val rationale: String,
    val nonAutomatedDisclaimer: String = "Suggestion only — your asking price is never changed automatically."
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
    val suggestions: List<PerformanceSuggestion>,
    val dailyViewVelocity: Double = 0.0,
    val compComparison: LocalPriceComparisonResult? = null,
    val priceAdjustmentSuggestion: PriceAdjustmentSuggestion? = null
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
        nowMillis: Long = System.currentTimeMillis(),
        allActiveListings: List<CarListing> = emptyList()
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

            val dailyViewVelocity = computeDailyViewVelocity(
                listing = listing,
                viewsInWindow = viewsInWindow.size,
                timeRange = timeRange,
                todayEpochDay = todayEpochDay
            )

            val compComparison = if (allActiveListings.isNotEmpty()) {
                ListingCoachEngine.computeLocalPriceComparison(
                    activeListings = allActiveListings,
                    make = listing.make,
                    model = listing.model,
                    year = listing.year.takeIf { it > 0L },
                    cityLabel = listing.city,
                    latitude = listing.latitude,
                    longitude = listing.longitude,
                    sellerPriceUsd = listing.price.takeIf { it >= 100L },
                    excludeListingId = listing.id
                )
            } else {
                null
            }

            val priceAdjustmentSuggestion = buildPriceAdjustmentSuggestion(
                listing = listing,
                compComparison = compComparison,
                dailyViewVelocity = dailyViewVelocity,
                inquiriesInRange = inquiriesInWindow.size,
                totalSaves = listingSaves.size
            )

            val suggestions = buildSuggestions(
                listing = listing,
                coachAssessment = coachAssessment,
                viewsInRange = viewsInWindow.size,
                inquiriesInRange = inquiriesInWindow.size,
                awaitingReplyCount = awaitingReplyCount,
                totalSaves = listingSaves.size,
                priceAdjustmentSuggestion = priceAdjustmentSuggestion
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
                suggestions = suggestions,
                dailyViewVelocity = dailyViewVelocity,
                compComparison = compComparison,
                priceAdjustmentSuggestion = priceAdjustmentSuggestion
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

    private fun computeDailyViewVelocity(
        listing: CarListing,
        viewsInWindow: Int,
        timeRange: PerformanceTimeRange,
        todayEpochDay: Long
    ): Double {
        val createdDay = listing.createdAt?.toDate()?.time?.let(::epochDayFromEpochMs)
        val listingAgeDays = createdDay?.let { (todayEpochDay - it + 1L).coerceAtLeast(1L) }
        val effectiveDays = when (val window = timeRange.days) {
            null -> listingAgeDays ?: 1L
            else -> {
                val maxWindow = window.toLong()
                listingAgeDays?.coerceAtMost(maxWindow) ?: maxWindow
            }
        }.coerceAtLeast(1L)
        return viewsInWindow.toDouble() / effectiveDays.toDouble()
    }

    private fun roundToNearestHundred(value: Long): Long =
        ((value / 100.0).roundToLong() * 100L).coerceAtLeast(100L)

    private fun formatCurrency(value: Long): String =
        java.text.NumberFormat.getCurrencyInstance(Locale.US).apply {
            maximumFractionDigits = 0
        }.format(value)

    private fun buildPriceAdjustmentSuggestion(
        listing: CarListing,
        compComparison: LocalPriceComparisonResult?,
        dailyViewVelocity: Double,
        inquiriesInRange: Int,
        totalSaves: Int
    ): PriceAdjustmentSuggestion? {
        val available = compComparison as? LocalPriceComparisonResult.Available ?: return null
        val currentPrice = listing.price.takeIf { it >= 100L } ?: return null
        val compMin = available.minPriceUsd
        val compMedian = available.medianPriceUsd
        val compMax = available.maxPriceUsd

        val demandLevel = when {
            dailyViewVelocity >= 1.5 || inquiriesInRange >= 2 || totalSaves >= 3 -> "High demand"
            dailyViewVelocity >= 0.5 || inquiriesInRange >= 1 || totalSaves >= 1 -> "Moderate demand"
            else -> "Low demand"
        }
        val velocityLabel = String.format(Locale.US, "%.1f views/day", dailyViewVelocity)

        val (suggestedLow, suggestedHigh, rationale) = when {
            currentPrice > compMax -> {
                val upper = roundToNearestHundred(((currentPrice + compMedian) / 2L).coerceAtMost(currentPrice))
                    .coerceAtLeast(compMedian)
                val lower = compMedian.coerceAtLeast(compMin)
                Triple(
                    minOf(lower, upper),
                    maxOf(lower, upper).coerceAtMost(currentPrice),
                    "Your price sits above ${available.comparableCount} local comps (${formatCurrency(compMin)}–${formatCurrency(compMax)}) with $velocityLabel and $inquiriesInRange inquiry(ies). You could optionally review pricing closer to the local median."
                )
            }
            currentPrice > (compMedian * 1.05).roundToLong() && demandLevel == "Low demand" && inquiriesInRange == 0 -> {
                val lower = roundToNearestHundred(compMedian).coerceIn(compMin, compMax)
                val upper = roundToNearestHundred(((currentPrice + compMedian) / 2L))
                    .coerceIn(lower, currentPrice)
                Triple(
                    lower,
                    upper,
                    "Priced above the ${formatCurrency(compMedian)} local median with slower traffic ($velocityLabel, 0 inquiries). Reviewing this range may help draw more shoppers."
                )
            }
            currentPrice < compMin && demandLevel == "High demand" -> {
                val lower = roundToNearestHundred(compMin).coerceAtLeast(currentPrice)
                val upper = roundToNearestHundred(compMedian).coerceAtLeast(lower)
                Triple(
                    lower,
                    upper,
                    "Strong activity ($velocityLabel, $inquiriesInRange inquiry(ies), $totalSaves save(s)) below the local comp floor (${formatCurrency(compMin)}). Your price is competitive for a quicker sale, or you could compare against this range."
                )
            }
            else -> {
                val band = roundToNearestHundred((compMedian * 0.04).roundToLong()).coerceAtLeast(300L)
                val lower = roundToNearestHundred(compMedian - band).coerceIn(compMin, compMax)
                val upper = roundToNearestHundred(compMedian + band).coerceIn(lower, compMax)
                Triple(
                    lower,
                    upper,
                    "Asking price aligns with ${available.comparableCount} local comps (median ${formatCurrency(compMedian)}) at $velocityLabel ($demandLevel)."
                )
            }
        }

        return PriceAdjustmentSuggestion(
            currentPriceUsd = currentPrice,
            suggestedLowUsd = suggestedLow,
            suggestedHighUsd = suggestedHigh,
            compMedianUsd = compMedian,
            compMinUsd = compMin,
            compMaxUsd = compMax,
            comparableCount = available.comparableCount,
            sourceLabel = available.sourceLabel,
            demandLevel = demandLevel,
            dailyViewVelocity = dailyViewVelocity,
            velocityLabel = velocityLabel,
            rationale = rationale
        )
    }

    private fun buildSuggestions(
        listing: CarListing,
        coachAssessment: ListingCoachAssessment,
        viewsInRange: Int,
        inquiriesInRange: Int,
        awaitingReplyCount: Int,
        totalSaves: Int,
        priceAdjustmentSuggestion: PriceAdjustmentSuggestion? = null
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

        if (priceAdjustmentSuggestion != null &&
            priceAdjustmentSuggestion.currentPriceUsd > priceAdjustmentSuggestion.compMedianUsd &&
            inquiriesInRange == 0
        ) {
            result += PerformanceSuggestion(
                id = "price_comp_${listing.id}",
                title = "Compare price vs ${priceAdjustmentSuggestion.comparableCount} local comps",
                detail = "Optional range ${formatCurrency(priceAdjustmentSuggestion.suggestedLowUsd)}–${formatCurrency(priceAdjustmentSuggestion.suggestedHighUsd)} (${priceAdjustmentSuggestion.velocityLabel}, ${priceAdjustmentSuggestion.demandLevel}). Never changed automatically.",
                actionLabel = "Review Price",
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
