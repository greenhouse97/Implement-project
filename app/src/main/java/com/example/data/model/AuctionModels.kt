package com.example.data.model

import java.text.NumberFormat
import java.util.Locale

enum class AuctionType(
    val key: String,
    val label: String,
    val shortLabel: String,
    val description: String
) {
    ONLINE_LIVE(
        key = "ONLINE_LIVE",
        label = "Live Online Auction",
        shortLabel = "Live Online",
        description = "Real-time digital bidding with live ticking clock and anti-sniping protection."
    ),
    IN_PERSON_MEETUP(
        key = "IN_PERSON_MEETUP",
        label = "In-Person Meetup Auction",
        shortLabel = "In-Person Meetup",
        description = "Scheduled physical gathering with paddle numbers, vehicle viewing, and live floor bidding."
    );

    companion object {
        fun fromKey(key: String?): AuctionType =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: ONLINE_LIVE
    }
}

enum class AuctionStatus(
    val key: String,
    val label: String
) {
    UPCOMING("UPCOMING", "Upcoming"),
    LIVE("LIVE", "Live Bidding"),
    ENDED("ENDED", "Auction Ended"),
    ACCEPTED_TO_CLOSING("ACCEPTED_TO_CLOSING", "Accepted · Closing Room");

    companion object {
        fun fromKey(key: String?): AuctionStatus =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: LIVE
    }
}

data class VehicleBid(
    val bidId: String = "",
    val auctionId: String = "",
    val bidderId: String = "",
    val bidderName: String = "",
    val amountUsd: Long = 0L,
    val timestampMillis: Long = System.currentTimeMillis(),
    val paddleNumber: Int? = null,
    val isOnline: Boolean = true,
    val isAutoProxy: Boolean = false
)

data class AuctionAttendee(
    val userId: String = "",
    val displayName: String = "",
    val paddleNumber: Int = 1,
    val rsvpTimestampMillis: Long = System.currentTimeMillis(),
    val isCheckedIn: Boolean = false
)

data class AuctionProxyBid(
    val userId: String = "",
    val auctionId: String = "",
    val bidderName: String = "",
    val maxBidUsd: Long = 0L,
    val enabled: Boolean = true,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class VehicleAuction(
    val id: String = "",
    val listingId: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val sellerVerified: Boolean = false,
    val vehicleTitle: String = "",
    val vehicleYear: Long = 2022L,
    val vehicleImageKey: String = "sedan",
    val vehiclePrice: Long = 0L,
    val vehicleMileage: Long = 0L,
    val vehicleCity: String = "",
    val startingBidUsd: Long = 1000L,
    val reservePriceUsd: Long? = null,
    val currentHighBidUsd: Long = 1000L,
    val highBidderId: String? = null,
    val highBidderName: String? = null,
    val totalBidsCount: Int = 0,
    val auctionType: AuctionType = AuctionType.ONLINE_LIVE,
    val status: AuctionStatus = AuctionStatus.LIVE,
    val startTimeMillis: Long = System.currentTimeMillis(),
    val endTimeMillis: Long = System.currentTimeMillis() + 86_400_000L,
    val antiSnipingWindowSeconds: Int = 120,
    val bidIncrementUsd: Long = 250L,
    val venueName: String? = null,
    val venueAddress: String? = null,
    val eventDateLabel: String? = null,
    val attendees: List<AuctionAttendee> = emptyList(),
    val bids: List<VehicleBid> = emptyList(),
    val note: String = "",
    val closingRoomId: String? = null,
    val acceptedBidUsd: Long? = null,
    val acceptedAtMillis: Long? = null,
    val winningBuyerId: String? = null,
    val winningBuyerName: String? = null
) {
    val isReserveMet: Boolean
        get() = reservePriceUsd == null || currentHighBidUsd >= reservePriceUsd

    val minNextBidUsd: Long
        get() = if (bids.isEmpty()) {
            startingBidUsd.coerceAtLeast(100L)
        } else {
            currentHighBidUsd + bidIncrementUsd
        }

    fun effectiveStatus(now: Long = System.currentTimeMillis()): AuctionStatus {
        if (status == AuctionStatus.ACCEPTED_TO_CLOSING) return AuctionStatus.ACCEPTED_TO_CLOSING
        if (status == AuctionStatus.ENDED) return AuctionStatus.ENDED
        return when {
            now < startTimeMillis -> AuctionStatus.UPCOMING
            now >= endTimeMillis -> AuctionStatus.ENDED
            else -> AuctionStatus.LIVE
        }
    }

    fun timeRemainingMillis(now: Long = System.currentTimeMillis()): Long =
        if (status == AuctionStatus.ACCEPTED_TO_CLOSING || status == AuctionStatus.ENDED) 0L
        else (endTimeMillis - now).coerceAtLeast(0L)

    fun isUserAttendee(userId: String): Boolean =
        attendees.any { it.userId == userId }

    fun userPaddleNumber(userId: String): Int? =
        attendees.firstOrNull { it.userId == userId }?.paddleNumber

    fun isUserWinning(userId: String): Boolean =
        highBidderId != null && highBidderId == userId

    fun hasClosingHandoff(): Boolean =
        !closingRoomId.isNullOrBlank() || status == AuctionStatus.ACCEPTED_TO_CLOSING

    fun resolvedWinnerId(): String? =
        winningBuyerId?.takeIf { it.isNotBlank() } ?: highBidderId?.takeIf { it.isNotBlank() }

    fun resolvedWinnerName(): String? =
        winningBuyerName?.takeIf { it.isNotBlank() } ?: highBidderName?.takeIf { it.isNotBlank() }

    fun resolvedAcceptedAmountUsd(): Long =
        acceptedBidUsd ?: currentHighBidUsd

    fun canUserAcceptToClosing(userId: String, now: Long = System.currentTimeMillis()): Boolean {
        if (userId.isBlank()) return false
        val winner = resolvedWinnerId() ?: return false
        if (hasClosingHandoff()) {
            return userId == sellerId || userId == winner
        }
        val effective = effectiveStatus(now)
        if (userId == sellerId) {
            return effective == AuctionStatus.LIVE || effective == AuctionStatus.ENDED
        }
        if (userId == winner) {
            return effective == AuctionStatus.ENDED && isReserveMet
        }
        return false
    }

    fun deterministicClosingRoomId(): String {
        val clean = id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(48)
        return "room_auc_$clean"
    }
}

data class ProxyCounterBidPlan(
    val winningBidderId: String,
    val winningBidderName: String,
    val winningAmountUsd: Long,
    val autoCounterBidPlaced: Boolean
)

object AuctionProxyEngine {
    /**
     * Computes the minimum counter-bid required for a user's secret proxy ceiling to regain the lead,
     * or null if the user is already winning, the auction is not live, or their ceiling is reached.
     */
    fun computeAutoCounterBidUsd(
        auction: VehicleAuction,
        proxyBid: AuctionProxyBid?,
        now: Long = System.currentTimeMillis()
    ): Long? {
        if (proxyBid == null || !proxyBid.enabled) return null
        if (auction.effectiveStatus(now) != AuctionStatus.LIVE) return null
        if (proxyBid.userId.isBlank() || proxyBid.userId == auction.sellerId) return null
        if (auction.isUserWinning(proxyBid.userId)) return null

        val minRequired = auction.minNextBidUsd
        return if (proxyBid.maxBidUsd >= minRequired) {
            minRequired
        } else {
            null
        }
    }

    /**
     * Resolves a manual bid against an existing active proxy ceiling (second-price increment rule).
     */
    fun resolveManualBidAgainstProxy(
        auction: VehicleAuction,
        incomingBidderId: String,
        incomingBidderName: String,
        incomingBidUsd: Long,
        existingLeaderProxy: AuctionProxyBid?
    ): ProxyCounterBidPlan {
        if (existingLeaderProxy == null ||
            !existingLeaderProxy.enabled ||
            existingLeaderProxy.userId == incomingBidderId ||
            existingLeaderProxy.userId != auction.highBidderId
        ) {
            return ProxyCounterBidPlan(
                winningBidderId = incomingBidderId,
                winningBidderName = incomingBidderName,
                winningAmountUsd = incomingBidUsd,
                autoCounterBidPlaced = false
            )
        }

        val proxyCeiling = existingLeaderProxy.maxBidUsd
        return if (proxyCeiling >= incomingBidUsd) {
            val counterAmount = (incomingBidUsd + auction.bidIncrementUsd).coerceAtMost(proxyCeiling)
            ProxyCounterBidPlan(
                winningBidderId = existingLeaderProxy.userId,
                winningBidderName = existingLeaderProxy.bidderName.ifBlank { auction.highBidderName ?: "Auto-Bidder" },
                winningAmountUsd = counterAmount,
                autoCounterBidPlaced = true
            )
        } else {
            ProxyCounterBidPlan(
                winningBidderId = incomingBidderId,
                winningBidderName = incomingBidderName,
                winningAmountUsd = incomingBidUsd,
                autoCounterBidPlaced = false
            )
        }
    }
}

object AuctionFormatters {
    fun formatUsd(amount: Long): String =
        NumberFormat.getCurrencyInstance(Locale.US).apply {
            maximumFractionDigits = 0
        }.format(amount.coerceAtLeast(0L))

    fun formatCountdown(remainingMillis: Long): String {
        if (remainingMillis <= 0L) return "Ended"
        val totalSeconds = remainingMillis / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L

        return when {
            hours > 0L -> String.format(Locale.US, "%02dh %02dm %02ds", hours, minutes, seconds)
            minutes > 0L -> String.format(Locale.US, "%02dm %02ds", minutes, seconds)
            else -> String.format(Locale.US, "%02ds", seconds)
        }
    }
}
