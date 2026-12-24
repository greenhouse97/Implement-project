package com.example.data.model

import java.text.NumberFormat
import java.util.Locale

enum class ConversationRoleFilter(val label: String) {
    ALL("All"),
    BUYING("Buying"),
    SELLING("Selling")
}

enum class ConversationStatusFilter(val label: String) {
    ALL("All Status"),
    UNREAD("Unread"),
    SALE_PENDING("Sale Pending"),
    FINALIZED("Finalized")
}

object UnreadConversationEngine {

    fun conversationTimestampMs(conv: Conversation): Long =
        (conv.updatedAt ?: conv.createdAt)?.toDate()?.time ?: 1L

    fun isUnread(
        conv: Conversation,
        currentUserId: String,
        readTimestamps: Map<String, Long>
    ): Boolean {
        if (currentUserId.isBlank() || conv.id.isBlank()) return false
        if (conv.lastSenderId.isBlank() || conv.lastSenderId == currentUserId) return false
        val convTs = conversationTimestampMs(conv)
        val seenTs = readTimestamps[conv.id] ?: 0L
        return convTs > seenTs
    }

    fun unreadCount(
        conversations: List<Conversation>,
        currentUserId: String,
        readTimestamps: Map<String, Long>
    ): Int = conversations.count { isUnread(it, currentUserId, readTimestamps) }
}

object ConversationFilterEngine {

    fun filter(
        conversations: List<Conversation>,
        currentUserId: String,
        roleFilter: ConversationRoleFilter,
        statusFilter: ConversationStatusFilter,
        query: String,
        readTimestamps: Map<String, Long>,
        saleConfirmations: Map<String, VehicleSaleConfirmation>
    ): List<Conversation> {
        val kw = query.trim().lowercase(Locale.US)
        return conversations.filter { conv ->
            val matchesRole = when (roleFilter) {
                ConversationRoleFilter.ALL -> true
                ConversationRoleFilter.BUYING -> conv.buyerId == currentUserId
                ConversationRoleFilter.SELLING -> conv.sellerId == currentUserId
            }
            val sale = saleConfirmations[conv.id]?.takeIf { it.status != "cancelled" }
            val matchesStatus = when (statusFilter) {
                ConversationStatusFilter.ALL -> true
                ConversationStatusFilter.UNREAD -> UnreadConversationEngine.isUnread(
                    conv = conv,
                    currentUserId = currentUserId,
                    readTimestamps = readTimestamps
                )
                ConversationStatusFilter.SALE_PENDING ->
                    sale != null && !SaleConfirmationHelpers.isCompleted(sale)
                ConversationStatusFilter.FINALIZED ->
                    sale != null && SaleConfirmationHelpers.isCompleted(sale)
            }
            val matchesKeyword = kw.isEmpty() ||
                conv.listingTitle.lowercase(Locale.US).contains(kw) ||
                conv.sellerName.lowercase(Locale.US).contains(kw) ||
                conv.buyerName.lowercase(Locale.US).contains(kw) ||
                conv.lastMessage.lowercase(Locale.US).contains(kw)

            matchesRole && matchesStatus && matchesKeyword
        }
    }
}

data class FavoritePriceStatus(
    val listingId: String,
    val baselinePriceUsd: Long,
    val livePriceUsd: Long,
    val dropUsd: Long,
    val isSold: Boolean
) {
    val hasPriceDrop: Boolean get() = dropUsd > 0L
}

object SavedPriceDropEngine {

    fun evaluate(
        favorites: List<FavoriteListing>,
        activeListings: List<CarListing>,
        savedBaselinePrices: Map<String, Long>
    ): Map<String, FavoritePriceStatus> {
        if (favorites.isEmpty()) return emptyMap()
        val liveLookup = activeListings.associateBy { it.id }
        return favorites.associate { fav ->
            val liveCar = liveLookup[fav.listingId]
            val baseline = savedBaselinePrices[fav.listingId] ?: fav.price
            val currentPrice = liveCar?.price ?: fav.price
            val drop = (baseline - currentPrice).coerceAtLeast(0L)
            val isSold = liveCar != null && !liveCar.status.equals("active", ignoreCase = true)
            fav.listingId to FavoritePriceStatus(
                listingId = fav.listingId,
                baselinePriceUsd = baseline,
                livePriceUsd = currentPrice,
                dropUsd = drop,
                isSold = isSold
            )
        }
    }
}

object ListingShareHelper {

    val REPORT_REASONS = listOf(
        "Suspicious or scam pricing",
        "Fake VIN or odometer concern",
        "Already sold or unresponsive seller",
        "Misleading photos or description",
        "Title or lien disclosure issue",
        "Other safety concern"
    )

    fun buildShareText(car: CarListing, distanceMiles: Double? = null): String {
        val nf = NumberFormat.getNumberInstance(Locale.US)
        return buildString {
            append(car.title)
            append(" — $")
            append(nf.format(car.price))
            append('\n')
            append("${nf.format(car.mileage)} mi · ${car.fuelType} · ${car.transmission} · ${car.condition}")
            if (car.city.isNotBlank()) {
                append("\nLocation: ${car.city}")
                if (distanceMiles != null) {
                    append(String.format(Locale.US, " (%.1f mi away)", distanceMiles))
                }
            }
            if (!car.vin.isNullOrBlank()) {
                append("\nVIN: ${car.vin}")
            }
            if (car.sellerVerified) {
                append("\nVerified Seller ID")
            }
            append("\nMeet safely in public and check NHTSA recalls before buying. Shared from Local Lemon Car.")
        }
    }

    fun buildSupportReportText(
        car: CarListing,
        reason: String,
        details: String
    ): String {
        val cleanReason = reason.trim().take(120)
        val cleanDetails = details.trim().take(400)
        return buildString {
            append("Listing Safety Report\n")
            append("Vehicle: ${car.title} (ID: ${car.id})\n")
            append("Seller: ${car.sellerName} (ID: ${car.sellerId})\n")
            append("Price: $${car.price} · City: ${car.city}\n")
            append("Reason: $cleanReason")
            if (cleanDetails.isNotBlank()) {
                append("\nDetails: $cleanDetails")
            }
        }.take(3900)
    }
}
