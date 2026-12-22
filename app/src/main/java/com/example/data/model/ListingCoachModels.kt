package com.example.data.model

import com.example.data.remote.VinValidator
import com.example.location.GeoUtils
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class ListingCoachFieldTarget {
    PHOTO,
    VIN,
    BASICS,
    PRICE,
    MILEAGE,
    DETAILS,
    PAYMENT,
    LOCATION,
    DESCRIPTION
}

enum class ListingReadinessLevel(
    val label: String,
    val encouragingHeadline: String
) {
    EARLY_DRAFT(
        label = "Early Draft",
        encouragingHeadline = "Great start—fill in a few core fields or save your draft anytime."
    ),
    GOOD_START(
        label = "Good Start",
        encouragingHeadline = "Looking helpful already—adding a couple more details reduces buyer questions."
    ),
    NEARLY_COMPLETE(
        label = "Nearly Complete",
        encouragingHeadline = "Almost every field is filled—review the remaining optional tips below."
    ),
    ALL_FIELDS_FILLED(
        label = "All Fields Filled",
        encouragingHeadline = "Every checklist field is filled in and ready for buyers."
    )
}

data class ListingCoachChecklistItem(
    val id: String,
    val target: ListingCoachFieldTarget,
    val title: String,
    val statusText: String,
    val actionLabel: String,
    val isCompleted: Boolean,
    val editableInQuickEdit: Boolean
)

data class ListingCoachInput(
    val listingId: String? = null,
    val sellerId: String = "",
    val sellerName: String = "",
    val sellerVerified: Boolean = false,
    val hasPhoto: Boolean = false,
    val photoBase64: String? = null,
    val make: String = "",
    val model: String = "",
    val year: Long? = null,
    val price: Long? = null,
    val mileage: Long? = null,
    val vin: String? = null,
    val bodyType: String = "Sedan",
    val fuelType: String = "Gasoline",
    val transmission: String = "Automatic",
    val drivetrain: String? = null,
    val mpgCombined: Long? = null,
    val color: String? = null,
    val condition: String = "Excellent",
    val city: String = "",
    val latitude: Double = 37.7749,
    val longitude: Double = -122.4194,
    val acceptedPaymentMethods: List<String> = emptyList(),
    val installmentCadences: List<String> = emptyList(),
    val allowZeroDepositPlan: Boolean = false,
    val gigWorkEligible: Boolean = false,
    val gigPlatforms: List<String> = emptyList(),
    val allowRentToOwnZeroDown: Boolean = false,
    val description: String = ""
)

data class ListingCoachAssessment(
    val items: List<ListingCoachChecklistItem>,
    val completedCount: Int,
    val totalCount: Int,
    val readinessPercent: Int,
    val readinessLevel: ListingReadinessLevel,
    val calculationExplanation: String
)

sealed interface LocalPriceComparisonResult {
    data object NeedsMakeModelYear : LocalPriceComparisonResult

    data class InsufficientComparables(
        val foundCount: Int,
        val requiredCount: Int,
        val makeModelLabel: String,
        val scopeLabel: String
    ) : LocalPriceComparisonResult

    data class Available(
        val comparableCount: Int,
        val minPriceUsd: Long,
        val medianPriceUsd: Long,
        val maxPriceUsd: Long,
        val sellerPriceUsd: Long?,
        val sellerPriceComparisonText: String?,
        val sourceLabel: String,
        val radiusMiles: Int,
        val cityLabel: String
    ) : LocalPriceComparisonResult
}

fun CarListing.toCoachInput(): ListingCoachInput = ListingCoachInput(
    listingId = id.takeIf { it.isNotBlank() },
    sellerId = sellerId,
    sellerName = sellerName,
    sellerVerified = sellerVerified,
    hasPhoto = !photoBase64.isNullOrBlank(),
    photoBase64 = photoBase64,
    make = make,
    model = model,
    year = year,
    price = price.takeIf { it > 0L },
    mileage = mileage.takeIf { it >= 0L },
    vin = vin,
    bodyType = bodyType,
    fuelType = fuelType,
    transmission = transmission,
    drivetrain = drivetrain,
    mpgCombined = mpgCombined,
    color = color,
    condition = condition,
    city = city,
    latitude = latitude,
    longitude = longitude,
    acceptedPaymentMethods = acceptedPaymentMethods,
    installmentCadences = installmentCadences,
    allowZeroDepositPlan = allowZeroDepositPlan,
    gigWorkEligible = gigWorkEligible,
    gigPlatforms = gigPlatforms,
    allowRentToOwnZeroDown = allowRentToOwnZeroDown,
    description = description
)

object ListingCoachEngine {
    const val MIN_DESCRIPTION_CHARS = 40
    const val MIN_COMPARABLE_LISTINGS = 3
    const val DEFAULT_COMPARISON_RADIUS_MILES = 50
    const val YEAR_TOLERANCE = 2L

    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale.US).apply {
        maximumFractionDigits = 0
    }
    private val integerFormat = NumberFormat.getIntegerInstance(Locale.US)

    private fun usd(amount: Long): String = currencyFormat.format(amount)

    fun evaluateListing(listing: CarListing): ListingCoachAssessment =
        evaluate(listing.toCoachInput())

    fun evaluate(input: ListingCoachInput): ListingCoachAssessment {
        val cleanMake = input.make.trim()
        val cleanModel = input.model.trim()
        val cleanVin = input.vin?.trim().orEmpty()
        val hasValidVin = cleanVin.isNotEmpty() && VinValidator.isValid(cleanVin)
        val hasValidYear = input.year != null && input.year in 1950L..2030L
        val hasBasics = cleanMake.isNotEmpty() && cleanModel.isNotEmpty() && hasValidYear
        val hasValidPrice = input.price != null && input.price in 100L..10_000_000L
        val hasValidMileage = input.mileage != null && input.mileage in 0L..2_000_000L
        val hasPhoto = input.hasPhoto || !input.photoBase64.isNullOrBlank()
        val hasDrivetrain = !input.drivetrain.isNullOrBlank()
        val hasColor = !input.color.isNullOrBlank()
        val hasMpg = input.mpgCombined != null && input.mpgCombined in 1L..300L
        val hasDetails = input.bodyType.isNotBlank() &&
            input.fuelType.isNotBlank() &&
            input.transmission.isNotBlank() &&
            hasDrivetrain &&
            hasColor &&
            hasMpg
        val descLen = input.description.trim().length
        val hasUsefulDesc = descLen >= MIN_DESCRIPTION_CHARS
        val hasLocationAndPayment = input.city.isNotBlank() &&
            input.condition in MarketplaceConstants.CONDITIONS &&
            input.acceptedPaymentMethods.isNotEmpty()

        val items = listOf(
            ListingCoachChecklistItem(
                id = "photo",
                target = ListingCoachFieldTarget.PHOTO,
                title = "Clear vehicle photo",
                statusText = if (hasPhoto) {
                    "Uploaded photo ready for buyers"
                } else {
                    "Using placeholder graphic — adding a real photo helps buyers see the vehicle clearly"
                },
                actionLabel = if (hasPhoto) "View" else "Add photo",
                isCompleted = hasPhoto,
                editableInQuickEdit = false
            ),
            ListingCoachChecklistItem(
                id = "basics",
                target = ListingCoachFieldTarget.BASICS,
                title = "Year, make & model",
                statusText = if (hasBasics) {
                    "${input.year} $cleanMake $cleanModel"
                } else {
                    "Enter vehicle year, make, and model"
                },
                actionLabel = if (hasBasics) "Edit" else "Add basics",
                isCompleted = hasBasics,
                editableInQuickEdit = false
            ),
            ListingCoachChecklistItem(
                id = "price",
                target = ListingCoachFieldTarget.PRICE,
                title = "Asking price",
                statusText = if (hasValidPrice) {
                    "${usd(input.price)} entered"
                } else {
                    "Enter your asking price ($100+)"
                },
                actionLabel = if (hasValidPrice) "Edit" else "Set price",
                isCompleted = hasValidPrice,
                editableInQuickEdit = true
            ),
            ListingCoachChecklistItem(
                id = "mileage",
                target = ListingCoachFieldTarget.MILEAGE,
                title = "Odometer mileage",
                statusText = if (hasValidMileage) {
                    "${integerFormat.format(input.mileage)} mi entered"
                } else {
                    "Enter current odometer mileage"
                },
                actionLabel = if (hasValidMileage) "Edit" else "Add mileage",
                isCompleted = hasValidMileage,
                editableInQuickEdit = true
            ),
            ListingCoachChecklistItem(
                id = "vin",
                target = ListingCoachFieldTarget.VIN,
                title = "17-character VIN (when available)",
                statusText = when {
                    hasValidVin -> "VIN entered ($cleanVin)"
                    cleanVin.isNotEmpty() -> "VIN is ${cleanVin.length}/17 valid characters — finish or clear"
                    else -> "Optional — sharing VIN lets buyers check NHTSA recalls upfront"
                },
                actionLabel = if (hasValidVin) "Edit" else "Add VIN",
                isCompleted = hasValidVin,
                editableInQuickEdit = false
            ),
            ListingCoachChecklistItem(
                id = "details",
                target = ListingCoachFieldTarget.DETAILS,
                title = "Vehicle details & MPG/MPGe",
                statusText = when {
                    hasDetails -> {
                        val unit = if (input.fuelType.equals("Electric", ignoreCase = true)) "MPGe" else "MPG"
                        "${input.drivetrain} · ${input.color} · ${input.mpgCombined} $unit"
                    }
                    !hasMpg -> {
                        "Combined MPG / MPGe not added yet (${input.drivetrain ?: "drivetrain"} & ${input.color ?: "color"} set)"
                    }
                    else -> "Confirm drivetrain, exterior color, and combined MPG / MPGe"
                },
                actionLabel = if (hasDetails) "Edit" else "Add details",
                isCompleted = hasDetails,
                editableInQuickEdit = false
            ),
            ListingCoachChecklistItem(
                id = "description",
                target = ListingCoachFieldTarget.DESCRIPTION,
                title = "Useful seller description",
                statusText = when {
                    hasUsefulDesc -> "$descLen characters entered"
                    descLen > 0 -> "$descLen/$MIN_DESCRIPTION_CHARS+ chars — mention recent service, tires, or title notes"
                    else -> "Add maintenance notes, condition highlights, and title details ($MIN_DESCRIPTION_CHARS+ chars recommended)"
                },
                actionLabel = if (hasUsefulDesc) "Edit" else "Write notes",
                isCompleted = hasUsefulDesc,
                editableInQuickEdit = true
            ),
            ListingCoachChecklistItem(
                id = "location_payment",
                target = if (input.acceptedPaymentMethods.isEmpty()) ListingCoachFieldTarget.PAYMENT else ListingCoachFieldTarget.LOCATION,
                title = "City, condition & payment methods",
                statusText = if (hasLocationAndPayment) {
                    "${input.city} · ${input.condition} · ${input.acceptedPaymentMethods.size} payment option(s)"
                } else {
                    "Confirm meetup city, vehicle condition, and accepted payment options"
                },
                actionLabel = if (hasLocationAndPayment) "Edit" else "Review",
                isCompleted = hasLocationAndPayment,
                editableInQuickEdit = false
            )
        )

        val completedCount = items.count { it.isCompleted }
        val totalCount = items.size
        val readinessPercent = ((completedCount.toDouble() / totalCount.toDouble()) * 100.0).roundToInt()
        val level = when {
            completedCount == totalCount -> ListingReadinessLevel.ALL_FIELDS_FILLED
            readinessPercent >= 75 -> ListingReadinessLevel.NEARLY_COMPLETE
            readinessPercent >= 50 -> ListingReadinessLevel.GOOD_START
            else -> ListingReadinessLevel.EARLY_DRAFT
        }
        val explanation =
            "Calculated solely from which of the $totalCount listing fields below are filled in " +
                "($completedCount of $totalCount = $readinessPercent%, equal weight). " +
                "This reflects listing completeness only—never vehicle quality, safety, or seller trust."

        return ListingCoachAssessment(
            items = items,
            completedCount = completedCount,
            totalCount = totalCount,
            readinessPercent = readinessPercent,
            readinessLevel = level,
            calculationExplanation = explanation
        )
    }

    fun computeLocalPriceComparison(
        activeListings: List<CarListing>,
        make: String,
        model: String,
        year: Long?,
        cityLabel: String,
        latitude: Double,
        longitude: Double,
        radiusMiles: Int = DEFAULT_COMPARISON_RADIUS_MILES,
        sellerPriceUsd: Long? = null,
        excludeListingId: String? = null
    ): LocalPriceComparisonResult {
        val cleanMake = make.trim()
        val cleanModel = model.trim()
        if (cleanMake.isEmpty() || cleanModel.isEmpty() || year == null || year !in 1950L..2030L) {
            return LocalPriceComparisonResult.NeedsMakeModelYear
        }

        val safeRadius = radiusMiles.coerceAtLeast(25)
        val comparables = activeListings.filter { car ->
            car.status == "active" &&
                (excludeListingId.isNullOrBlank() || car.id != excludeListingId) &&
                car.price > 0L &&
                car.make.trim().equals(cleanMake, ignoreCase = true) &&
                car.model.trim().equals(cleanModel, ignoreCase = true) &&
                abs(car.year - year) <= YEAR_TOLERANCE &&
                GeoUtils.distanceMiles(latitude, longitude, car.latitude, car.longitude) <= safeRadius.toDouble()
        }

        val canonicalMakeModel = "${cleanMake} ${cleanModel}"
        val scopeLabel = "within $safeRadius mi of ${cityLabel.ifBlank { "your selected area" }} ($cleanMake $cleanModel, ${year - YEAR_TOLERANCE}–${year + YEAR_TOLERANCE})"

        if (comparables.size < MIN_COMPARABLE_LISTINGS) {
            return LocalPriceComparisonResult.InsufficientComparables(
                foundCount = comparables.size,
                requiredCount = MIN_COMPARABLE_LISTINGS,
                makeModelLabel = canonicalMakeModel,
                scopeLabel = scopeLabel
            )
        }

        val sortedPrices = comparables.map { it.price }.sorted()
        val minPrice = sortedPrices.first()
        val maxPrice = sortedPrices.last()
        val midIdx = sortedPrices.size / 2
        val medianPrice = if (sortedPrices.size % 2 == 1) {
            sortedPrices[midIdx]
        } else {
            ((sortedPrices[midIdx - 1] + sortedPrices[midIdx]) / 2.0).roundToInt().toLong()
        }
        val minYear = comparables.minOf { it.year }
        val maxYear = comparables.maxOf { it.year }
        val yearSpanLabel = if (minYear == maxYear) "$minYear" else "$minYear–$maxYear"
        val sourceLabel = "${comparables.size} active $yearSpanLabel ${comparables.first().make.trim()} ${comparables.first().model.trim()} listings within $safeRadius mi of ${cityLabel.ifBlank { "your area" }} on Local Lemon Car"

        val validSellerPrice = sellerPriceUsd?.takeIf { it >= 100L }
        val comparisonText = validSellerPrice?.let { price ->
            when {
                price < minPrice -> "Your asking price (${usd(price)}) is below the local comparable range (${usd(minPrice)} – ${usd(maxPrice)})."
                price > maxPrice -> "Your asking price (${usd(price)}) is above the local comparable range (${usd(minPrice)} – ${usd(maxPrice)})—you may want to highlight special trim, low miles, or recent service."
                else -> "Your asking price (${usd(price)}) sits within the local comparable range (${usd(minPrice)} – ${usd(maxPrice)})."
            }
        }

        return LocalPriceComparisonResult.Available(
            comparableCount = comparables.size,
            minPriceUsd = minPrice,
            medianPriceUsd = medianPrice,
            maxPriceUsd = maxPrice,
            sellerPriceUsd = validSellerPrice,
            sellerPriceComparisonText = comparisonText,
            sourceLabel = sourceLabel,
            radiusMiles = safeRadius,
            cityLabel = cityLabel.ifBlank { "your area" }
        )
    }

    fun buildBuyerPreviewListing(input: ListingCoachInput): CarListing {
        val yr = input.year ?: 2022L
        val makeDisplay = input.make.trim().ifBlank { "Vehicle Make" }
        val modelDisplay = input.model.trim().ifBlank { "Model" }
        val title = "$yr $makeDisplay $modelDisplay".take(100)
        val body = input.bodyType.ifBlank { "Sedan" }
        val imageKey = when (body.lowercase(Locale.US)) {
            "suv", "truck" -> "suv"
            "coupe" -> "coupe"
            "hatchback" -> "hatchback"
            else -> "sedan"
        }
        return CarListing(
            id = input.listingId ?: "draft_preview",
            sellerId = input.sellerId,
            sellerName = input.sellerName.trim().ifBlank { "You (Seller)" },
            sellerVerified = input.sellerVerified,
            title = title,
            make = makeDisplay,
            model = modelDisplay,
            year = yr,
            price = input.price ?: 0L,
            mileage = input.mileage ?: 0L,
            bodyType = body,
            fuelType = input.fuelType.ifBlank { "Gasoline" },
            transmission = input.transmission.ifBlank { "Automatic" },
            drivetrain = input.drivetrain?.takeIf { it.isNotBlank() },
            mpgCombined = input.mpgCombined,
            condition = input.condition.ifBlank { "Excellent" },
            color = input.color?.takeIf { it.isNotBlank() },
            city = input.city.trim().ifBlank { "Select City" },
            latitude = input.latitude,
            longitude = input.longitude,
            description = input.description.trim(),
            imageKey = imageKey,
            photoBase64 = input.photoBase64,
            vin = input.vin?.trim()?.takeIf { it.isNotBlank() },
            acceptedPaymentMethods = input.acceptedPaymentMethods.ifEmpty { MarketplaceConstants.DEFAULT_PAYMENT_METHODS },
            installmentCadences = input.installmentCadences,
            allowZeroDepositPlan = input.allowZeroDepositPlan,
            gigWorkEligible = input.gigWorkEligible,
            gigPlatforms = input.gigPlatforms,
            allowRentToOwnZeroDown = input.allowRentToOwnZeroDown,
            status = "active"
        )
    }
}
