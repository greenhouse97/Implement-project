package com.example.data.model

import androidx.annotation.Keep
import com.example.location.GeoUtils
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToLong

@Keep
@IgnoreExtraProperties
data class DealershipProfile(
    @DocumentId val id: String = "",
    val dealerId: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val city: String = "",
    val streetAddress: String = "",
    val latitude: Double = 37.7749,
    val longitude: Double = -122.4194,
    val phone: String? = null,
    val hoursLabel: String = "Mon–Sat 9:00 AM – 7:00 PM",
    val warrantySummary: String = "90-Day / 3,000-mi Powertrain Warranty",
    val warrantyMonths: Int = 3,
    val specialtyMakes: List<String> = emptyList(),
    val description: String = "",
    val verifiedDealer: Boolean = false,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectiveDealerId(): String = dealerId.ifBlank { id }.ifBlank { ownerUid }

    fun formattedFullAddress(): String =
        listOf(streetAddress.trim(), city.trim())
            .filter { it.isNotEmpty() }
            .joinToString(", ")

    fun hasWarrantyCoverage(): Boolean = warrantyMonths > 0 || warrantySummary.isNotBlank()
}

data class PlacesDealerSpot(
    val placeId: String,
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val cityLabel: String,
    val distanceMiles: Double
)

enum class TradeInSegment(
    val label: String,
    val baseMsrpUsd: Double,
    val annualRetentionRate: Double
) {
    SEDAN("Sedan / Hatchback", 25_500.0, 0.87),
    COMPACT_SUV("Compact SUV / Crossover", 31_000.0, 0.89),
    FULL_SUV("3-Row SUV / Minivan", 38_500.0, 0.88),
    TRUCK("Pickup Truck", 42_000.0, 0.90),
    HYBRID_EV("Hybrid / Electric", 36_000.0, 0.88),
    LUXURY_SPORT("Luxury / Performance", 46_000.0, 0.85)
}

enum class TradeInCondition(
    val label: String,
    val multiplier: Double,
    val note: String
) {
    EXCELLENT("Excellent", 1.07, "Clean paint, fresh tires, zero warning lights"),
    GOOD("Good", 1.00, "Normal minor wear, solid mechanical condition"),
    FAIR("Fair", 0.86, "Visible cosmetic wear or minor reconditioning needed")
}

data class TradeInInput(
    val year: Int = 2019,
    val segment: TradeInSegment = TradeInSegment.SEDAN,
    val mileage: Long = 62_000L,
    val condition: TradeInCondition = TradeInCondition.GOOD,
    val hasCleanTitle: Boolean = true,
    val vehicleLabel: String = ""
)

data class TradeInEstimate(
    val lowUsd: Long,
    val midUsd: Long,
    val highUsd: Long,
    val targetCarPriceUsd: Long?,
    val netEstimatedPriceUsd: Long?,
    val disclaimer: String
)

object TradeInEstimatorEngine {
    const val CURRENT_MODEL_YEAR = 2026

    val WARRANTY_PRESETS = listOf(
        "30-Day / 1,000-mi Powertrain Warranty" to 1,
        "90-Day / 3,000-mi Powertrain Warranty" to 3,
        "6-Month / 6,000-mi Limited Warranty" to 6,
        "12-Month / 12,000-mi Certified Warranty" to 12,
        "Dealer Multi-Point Inspected · As-Is" to 0
    )

    fun estimate(
        input: TradeInInput,
        targetDealerCarPriceUsd: Long? = null
    ): TradeInEstimate {
        val safeYear = input.year.coerceIn(1995, CURRENT_MODEL_YEAR + 1)
        val safeMileage = input.mileage.coerceIn(0L, 350_000L)
        val ageYears = (CURRENT_MODEL_YEAR - safeYear).coerceAtLeast(0)

        // Exponential age retention with floor so older running cars retain realistic baseline trade value
        val ageFactor = input.segment.annualRetentionRate.pow(ageYears.toDouble()).coerceAtLeast(0.14)
        val ageAdjustedValue = input.segment.baseMsrpUsd * ageFactor

        // Expected 12,000 mi/year baseline; reward low mileage, penalize excess mileage
        val expectedMiles = (ageYears.coerceAtLeast(1) * 12_000L).toDouble()
        val mileageDeltaRatio = ((expectedMiles - safeMileage) / 100_000.0).coerceIn(-0.35, 0.16)
        val mileageFactor = (1.0 + mileageDeltaRatio * 0.55).coerceIn(0.62, 1.15)

        val titleFactor = if (input.hasCleanTitle) 1.0 else 0.58
        val rawMid = (ageAdjustedValue * mileageFactor * input.condition.multiplier * titleFactor)
            .roundToLong()
            .coerceIn(800L, 85_000L)

        // Round cleanly to nearest $50 increment
        val mid = ((rawMid + 25L) / 50L) * 50L
        val spread = ((mid * 0.08).roundToLong().coerceAtLeast(250L) / 50L) * 50L
        val low = (mid - spread).coerceAtLeast(500L)
        val high = mid + spread

        val netTarget = targetDealerCarPriceUsd?.let { price ->
            (price - mid).coerceAtLeast(0L)
        }

        return TradeInEstimate(
            lowUsd = low,
            midUsd = mid,
            highUsd = high,
            targetCarPriceUsd = targetDealerCarPriceUsd,
            netEstimatedPriceUsd = netTarget,
            disclaimer = "Estimated trade-in range only — final trade credit is confirmed after an in-person dealer appraisal."
        )
    }

    fun formatChatInquiryMessage(
        dealerName: String,
        targetListingTitle: String?,
        input: TradeInInput,
        estimate: TradeInEstimate
    ): String {
        val nf = NumberFormat.getNumberInstance(Locale.US)
        val tradeLabel = input.vehicleLabel.trim().ifBlank {
            "${input.year} ${input.segment.label}"
        }
        val titleStatus = if (input.hasCleanTitle) "Clean title" else "Rebuilt/Salvage title"
        return buildString {
            append("Hi $dealerName! ")
            if (!targetListingTitle.isNullOrBlank()) {
                append("I'm interested in your $targetListingTitle and have a trade-in: ")
            } else {
                append("I'd like to ask about trading in my vehicle toward one of your cars: ")
            }
            append("$tradeLabel (${nf.format(input.mileage)} mi, ${input.condition.label}, $titleStatus). ")
            append("App estimate range: \$${nf.format(estimate.lowUsd)}–\$${nf.format(estimate.highUsd)}")
            if (estimate.netEstimatedPriceUsd != null) {
                append(" (est. net difference ~\$${nf.format(estimate.netEstimatedPriceUsd)}).")
            } else {
                append(".")
            }
            append(" Could we schedule an appraisal & test drive?")
        }
    }
}

data class DealershipWithStats(
    val profile: DealershipProfile,
    val distanceMiles: Double,
    val activeInventoryCount: Int,
    val averageRating: Double?,
    val reviewCount: Int
)

object DealershipDirectoryEngine {

    fun filterAndRankDealerships(
        dealerships: List<DealershipProfile>,
        activeListings: List<CarListing>,
        sellerRatingsMap: Map<String, SellerRatingSummary>,
        verifiedSellerIds: Set<String>,
        searchQuery: String,
        userLat: Double,
        userLng: Double,
        onlyVerified: Boolean,
        onlyWithWarranty: Boolean
    ): List<DealershipWithStats> {
        val q = searchQuery.trim().lowercase(Locale.US)
        val listingsByDealer = activeListings
            .filter { it.status.equals("active", ignoreCase = true) }
            .groupBy { it.effectiveDealerId() ?: it.sellerId }

        return dealerships
            .filter { it.active }
            .map { dealer ->
                val id = dealer.effectiveDealerId()
                val dist = GeoUtils.distanceMiles(userLat, userLng, dealer.latitude, dealer.longitude)
                val inventory = listingsByDealer[id].orEmpty()
                val rating = sellerRatingsMap[dealer.ownerUid]
                val effectiveVerified = dealer.verifiedDealer || verifiedSellerIds.contains(dealer.ownerUid)
                DealershipWithStats(
                    profile = dealer.copy(verifiedDealer = effectiveVerified),
                    distanceMiles = dist,
                    activeInventoryCount = inventory.size,
                    averageRating = rating?.averageRating,
                    reviewCount = rating?.reviewCount ?: 0
                )
            }
            .filter { entry ->
                val d = entry.profile
                val matchesVerified = !onlyVerified || d.verifiedDealer
                val matchesWarranty = !onlyWithWarranty || d.warrantyMonths > 0
                val matchesQuery = q.isEmpty() ||
                    d.name.lowercase(Locale.US).contains(q) ||
                    d.city.lowercase(Locale.US).contains(q) ||
                    d.streetAddress.lowercase(Locale.US).contains(q) ||
                    d.warrantySummary.lowercase(Locale.US).contains(q) ||
                    d.specialtyMakes.any { it.lowercase(Locale.US).contains(q) }
                matchesVerified && matchesWarranty && matchesQuery
            }
            .sortedWith(
                compareByDescending<DealershipWithStats> { it.profile.verifiedDealer }
                    .thenBy { it.distanceMiles }
                    .thenByDescending { it.activeInventoryCount }
            )
    }

    fun inventoryForDealership(
        dealerId: String,
        activeListings: List<CarListing>
    ): List<CarListing> {
        if (dealerId.isBlank()) return emptyList()
        return activeListings.filter { car ->
            car.status.equals("active", ignoreCase = true) &&
                (car.dealerId == dealerId || car.sellerId == dealerId)
        }
    }
}
