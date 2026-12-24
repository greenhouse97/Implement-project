package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val city: String = "San Francisco, CA",
    val bio: String? = null,
    val preferredRadiusMiles: Long = 25L,
    val notifyMessages: Boolean = true,
    val notifySavedSearches: Boolean = true,
    val verifiedSeller: Boolean = false,
    val verifiedAt: Timestamp? = null,
    val trueCostAssumptions: TrueCostAssumptionsRecord? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VerifiedSellerStatus(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val verified: Boolean = false,
    @ServerTimestamp val verifiedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class DriverLicenseCheckResult(
    val isDriverLicense: Boolean,
    val isReadable: Boolean,
    val notExpired: Boolean,
    val notScreenCapture: Boolean,
    val nameConsistent: Boolean,
    val verified: Boolean,
    val rejectionReason: String?
)

sealed interface SellerVerificationUiState {
    data object Idle : SellerVerificationUiState
    data object Inspecting : SellerVerificationUiState
    data object Verified : SellerVerificationUiState
    data class Rejected(val reason: String) : SellerVerificationUiState
    data class Error(val message: String) : SellerVerificationUiState
}

enum class TransitDuration(
    val key: String,
    val label: String,
    val shortLabel: String,
    val hours: Long,
    val baseRateUsd: Long
) {
    HOURS_24("24H", "24 Hours", "24h", 24L, 29L),
    DAYS_3("3D", "3 Days", "3d", 72L, 59L),
    DAYS_7("7D", "7 Days", "7d", 168L, 99L);

    companion object {
        fun fromKey(raw: String?): TransitDuration =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: DAYS_3
    }
}

enum class TransitCoverageTier(
    val key: String,
    val label: String,
    val summary: String,
    val deductibleUsd: Long,
    val liabilityLimitLabel: String,
    val tierMultiplier: Double
) {
    BASIC(
        key = "BASIC",
        label = "Basic Transit",
        summary = "State-minimum transit liability & 50-mile roadside tow during delivery.",
        deductibleUsd = 0L,
        liabilityLimitLabel = "$30k / $60k / $25k Liability + 50-mi Tow",
        tierMultiplier = 1.0
    ),
    FULL(
        key = "FULL",
        label = "Full Protection",
        summary = "Higher liability plus collision & comprehensive transit damage protection.",
        deductibleUsd = 500L,
        liabilityLimitLabel = "$100k / $300k + Collision & Comp",
        tierMultiplier = 1.75
    );

    companion object {
        fun fromKey(raw: String?): TransitCoverageTier =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: FULL
    }
}

enum class DeliveryMethod(
    val key: String,
    val label: String,
    val shortLabel: String
) {
    IN_PERSON("IN_PERSON", "In-Person Drive-Home Handoff", "Drive-Home Handoff"),
    CARRIER_TRANSPORT("CARRIER_TRANSPORT", "Enclosed / Flatbed Delivery", "Carrier Delivery");

    companion object {
        fun fromKey(raw: String?): DeliveryMethod =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: IN_PERSON
    }
}

data class TransitInsuranceQuote(
    val duration: TransitDuration,
    val tier: TransitCoverageTier,
    val baseRateUsd: Long,
    val vehicleValueFactorUsd: Long,
    val totalPremiumUsd: Long,
    val deductibleUsd: Long,
    val liabilityLimitLabel: String
)

object TransitInsuranceQuoteCalculator {
    fun calculate(
        vehiclePrice: Long,
        vehicleYear: Long,
        duration: TransitDuration,
        tier: TransitCoverageTier
    ): TransitInsuranceQuote {
        val safePrice = vehiclePrice.coerceIn(500L, 1_000_000L)
        val priceBracketFactor = when {
            safePrice >= 60_000L -> 24L
            safePrice >= 35_000L -> 16L
            safePrice >= 18_000L -> 10L
            else -> 5L
        }
        val durationScale = when (duration) {
            TransitDuration.HOURS_24 -> 1.0
            TransitDuration.DAYS_3 -> 1.6
            TransitDuration.DAYS_7 -> 2.4
        }
        val newerVehicleSurcharge = if (vehicleYear >= 2022L) 4L else 0L
        val tierAdjustedBase = kotlin.math.round(duration.baseRateUsd * tier.tierMultiplier).toLong()
        val valueFactor = kotlin.math.round((priceBracketFactor + newerVehicleSurcharge) * durationScale).toLong()
        val total = (tierAdjustedBase + valueFactor).coerceIn(19L, 999L)
        return TransitInsuranceQuote(
            duration = duration,
            tier = tier,
            baseRateUsd = tierAdjustedBase,
            vehicleValueFactorUsd = valueFactor,
            totalPremiumUsd = total,
            deductibleUsd = tier.deductibleUsd,
            liabilityLimitLabel = tier.liabilityLimitLabel
        )
    }
}

@Keep
@IgnoreExtraProperties
data class TransitInsurancePass(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val listingPrice: Long = 0L,
    val listingYear: Long = 2022L,
    val listingVin: String? = null,
    val buyerId: String = "",
    val buyerName: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val participantIds: List<String> = emptyList(),
    val durationKey: String = TransitDuration.DAYS_3.key,
    val coverageTier: String = TransitCoverageTier.FULL.key,
    val estimatedPremiumUsd: Long = 0L,
    val deductibleUsd: Long = 500L,
    val liabilityLimitLabel: String = TransitCoverageTier.FULL.liabilityLimitLabel,
    val deliveryMethod: String = DeliveryMethod.IN_PERSON.key,
    val handoffCity: String = "",
    val handoffNotes: String? = null,
    val status: String = "pending_seller",
    val buyerConfirmed: Boolean = false,
    val sellerConfirmed: Boolean = false,
    val certificateCode: String? = null,
    val issuedAt: Timestamp? = null,
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun durationEnum(): TransitDuration = TransitDuration.fromKey(durationKey)
    fun tierEnum(): TransitCoverageTier = TransitCoverageTier.fromKey(coverageTier)
    fun deliveryEnum(): DeliveryMethod = DeliveryMethod.fromKey(deliveryMethod)
}

data class InsuranceSummaryDocument(
    val certificateCode: String,
    val vehicleSummary: String,
    val vin: String?,
    val durationLabel: String,
    val tierLabel: String,
    val estimatedPremiumUsd: Long,
    val deductibleUsd: Long,
    val liabilityLimitLabel: String,
    val buyerName: String,
    val sellerName: String,
    val deliveryLabel: String,
    val handoffCity: String,
    val effectiveLabel: String,
    val expiresLabel: String,
    val confirmationStatus: String = "Dual-Party Confirmed"
)

object InsuranceSummaryDocumentCodec {
    const val HEADER_PREFIX = "Digital Insurance Certificate · "
    private const val MAX_MESSAGE_CHARS = 1000

    fun isInsuranceCertificateMessage(text: String): Boolean =
        text.startsWith(HEADER_PREFIX)

    fun fromTransitPass(
        pass: TransitInsurancePass,
        nowMillis: Long = System.currentTimeMillis()
    ): InsuranceSummaryDocument {
        val fmt = java.text.SimpleDateFormat("MMM d, yyyy h:mm a", java.util.Locale.US)
        val effectiveDate = pass.issuedAt?.toDate() ?: java.util.Date(nowMillis)
        val durationMillis = pass.durationEnum().hours * 3_600_000L
        val expiresDate = pass.expiresAt?.toDate() ?: java.util.Date(effectiveDate.time + durationMillis)
        val vehicleText = if (pass.listingYear > 0L && !pass.listingTitle.startsWith(pass.listingYear.toString())) {
            "${pass.listingYear} ${pass.listingTitle}".trim()
        } else {
            pass.listingTitle.ifBlank { "Vehicle" }
        }
        return InsuranceSummaryDocument(
            certificateCode = pass.certificateCode?.takeIf { it.isNotBlank() } ?: "LLC-PASS",
            vehicleSummary = vehicleText,
            vin = pass.listingVin?.takeIf { it.isNotBlank() },
            durationLabel = pass.durationEnum().label,
            tierLabel = pass.tierEnum().label,
            estimatedPremiumUsd = pass.estimatedPremiumUsd,
            deductibleUsd = pass.deductibleUsd,
            liabilityLimitLabel = pass.liabilityLimitLabel,
            buyerName = pass.buyerName.ifBlank { "Buyer" },
            sellerName = pass.sellerName.ifBlank { "Seller" },
            deliveryLabel = pass.deliveryEnum().label,
            handoffCity = pass.handoffCity.ifBlank { "Local Meetup" },
            effectiveLabel = fmt.format(effectiveDate),
            expiresLabel = fmt.format(expiresDate),
            confirmationStatus = "Dual-Party Confirmed"
        )
    }

    fun fromSaleConfirmation(
        sale: VehicleSaleConfirmation,
        listingPrice: Long,
        duration: TransitDuration,
        tier: TransitCoverageTier,
        deliveryMethod: DeliveryMethod,
        handoffCity: String,
        nowMillis: Long = System.currentTimeMillis()
    ): InsuranceSummaryDocument {
        val quote = TransitInsuranceQuoteCalculator.calculate(
            vehiclePrice = listingPrice.takeIf { it > 0L } ?: sale.agreedPriceUsd.coerceAtLeast(500L),
            vehicleYear = sale.listingYear,
            duration = duration,
            tier = tier
        )
        val left = sale.listingId.filter { it.isLetterOrDigit() }.uppercase().take(4).ifEmpty { "CAR1" }
        val right = sale.buyerId.filter { it.isLetterOrDigit() }.uppercase().take(3).ifEmpty { "BUY" }
        val suffix = (nowMillis.coerceAtLeast(0L) % 100_000L).toString().padStart(5, '0')
        val certCode = "LLC-INS-$left-$right-$suffix"

        val fmt = java.text.SimpleDateFormat("MMM d, yyyy h:mm a", java.util.Locale.US)
        val effectiveDate = java.util.Date(nowMillis)
        val expiresDate = java.util.Date(nowMillis + duration.hours * 3_600_000L)
        val vehicleText = if (sale.listingYear > 0L && !sale.listingTitle.startsWith(sale.listingYear.toString())) {
            "${sale.listingYear} ${sale.listingTitle}".trim()
        } else {
            sale.listingTitle.ifBlank { "Vehicle" }
        }
        return InsuranceSummaryDocument(
            certificateCode = certCode,
            vehicleSummary = vehicleText,
            vin = sale.listingVin?.takeIf { it.isNotBlank() },
            durationLabel = duration.label,
            tierLabel = tier.label,
            estimatedPremiumUsd = quote.totalPremiumUsd,
            deductibleUsd = quote.deductibleUsd,
            liabilityLimitLabel = quote.liabilityLimitLabel,
            buyerName = sale.buyerName.ifBlank { "Buyer" },
            sellerName = sale.sellerName.ifBlank { "Seller" },
            deliveryLabel = deliveryMethod.label,
            handoffCity = handoffCity.trim().ifBlank { "Local Meetup" },
            effectiveLabel = fmt.format(effectiveDate),
            expiresLabel = fmt.format(expiresDate),
            confirmationStatus = "Dual-Party Confirmed"
        )
    }

    fun formatMessage(doc: InsuranceSummaryDocument): String {
        fun clean(v: String): String = v.replace("|", "/").replace("\n", " ").trim()
        val lines = listOf(
            "$HEADER_PREFIX${clean(doc.certificateCode)}",
            "Vehicle: ${clean(doc.vehicleSummary).take(90)}",
            "VIN: ${clean(doc.vin ?: "Not Provided").take(32)}",
            "Coverage: ${clean(doc.durationLabel)} | ${clean(doc.tierLabel)} | $${doc.estimatedPremiumUsd} | Deductible $${doc.deductibleUsd}",
            "Limits: ${clean(doc.liabilityLimitLabel).take(90)}",
            "Parties: Buyer ${clean(doc.buyerName).take(45)} | Seller ${clean(doc.sellerName).take(45)}",
            "Delivery: ${clean(doc.deliveryLabel).take(50)} | ${clean(doc.handoffCity).take(60)}",
            "Term: ${clean(doc.effectiveLabel)} | ${clean(doc.expiresLabel)}",
            "Status: ${clean(doc.confirmationStatus)}"
        )
        return lines.joinToString("\n").take(MAX_MESSAGE_CHARS)
    }

    fun parse(text: String): InsuranceSummaryDocument? {
        if (!isInsuranceCertificateMessage(text)) return null
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size < 8) return null
        val code = lines.first().removePrefix(HEADER_PREFIX).trim()
        if (code.isBlank()) return null

        val map = mutableMapOf<String, String>()
        lines.drop(1).forEach { line ->
            val colonIdx = line.indexOf(':')
            if (colonIdx > 0) {
                val k = line.substring(0, colonIdx).trim()
                val v = line.substring(colonIdx + 1).trim()
                map[k] = v
            }
        }

        val coverageParts = map["Coverage"]?.split("|")?.map { it.trim() }.orEmpty()
        val durationLabel = coverageParts.getOrNull(0)?.takeIf { it.isNotBlank() } ?: return null
        val tierLabel = coverageParts.getOrNull(1)?.takeIf { it.isNotBlank() } ?: return null
        val premiumUsd = coverageParts.getOrNull(2)?.removePrefix("$")?.toLongOrNull() ?: 0L
        val deductibleUsd = coverageParts.getOrNull(3)?.removePrefix("Deductible $")?.removePrefix("$")?.toLongOrNull() ?: 0L

        val partyParts = map["Parties"]?.split("|")?.map { it.trim() }.orEmpty()
        val buyerName = partyParts.getOrNull(0)?.removePrefix("Buyer ")?.trim().orEmpty().ifBlank { "Buyer" }
        val sellerName = partyParts.getOrNull(1)?.removePrefix("Seller ")?.trim().orEmpty().ifBlank { "Seller" }

        val deliveryParts = map["Delivery"]?.split("|")?.map { it.trim() }.orEmpty()
        val deliveryLabel = deliveryParts.getOrNull(0).orEmpty().ifBlank { "In-Person Drive-Home Handoff" }
        val handoffCity = deliveryParts.getOrNull(1).orEmpty().ifBlank { "Local Meetup" }

        val termParts = map["Term"]?.split("|")?.map { it.trim() }.orEmpty()
        val effectiveLabel = termParts.getOrNull(0).orEmpty().ifBlank { "Issued" }
        val expiresLabel = termParts.getOrNull(1).orEmpty().ifBlank { "See Duration" }

        val rawVin = map["VIN"]?.takeIf { it.isNotBlank() && !it.equals("Not Provided", ignoreCase = true) }

        return InsuranceSummaryDocument(
            certificateCode = code,
            vehicleSummary = map["Vehicle"].orEmpty().ifBlank { "Vehicle" },
            vin = rawVin,
            durationLabel = durationLabel,
            tierLabel = tierLabel,
            estimatedPremiumUsd = premiumUsd,
            deductibleUsd = deductibleUsd,
            liabilityLimitLabel = map["Limits"].orEmpty().ifBlank { "Transit Coverage" },
            buyerName = buyerName,
            sellerName = sellerName,
            deliveryLabel = deliveryLabel,
            handoffCity = handoffCity,
            effectiveLabel = effectiveLabel,
            expiresLabel = expiresLabel,
            confirmationStatus = map["Status"].orEmpty().ifBlank { "Dual-Party Confirmed" }
        )
    }
}

@Keep
@IgnoreExtraProperties
data class VehicleSaleConfirmation(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val listingMake: String = "",
    val listingModel: String = "",
    val listingYear: Long = 2022L,
    val listingMileage: Long = 0L,
    val listingVin: String? = null,
    val agreedPriceUsd: Long = 0L,
    val paymentMethod: String = "Cash",
    val buyerId: String = "",
    val buyerName: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val participantIds: List<String> = emptyList(),
    val status: String = "pending_seller",
    val buyerConfirmed: Boolean = false,
    val sellerConfirmed: Boolean = false,
    val certificateCode: String? = null,
    val buyerConfirmedAt: Timestamp? = null,
    val sellerConfirmedAt: Timestamp? = null,
    val finalizedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object SaleConfirmationHelpers {
    fun resolveSaleId(listingId: String, buyerId: String): String =
        "${listingId}_${buyerId}".take(128)

    fun generateCertificateCode(
        listingId: String,
        buyerId: String,
        timestampMillis: Long = System.currentTimeMillis()
    ): String {
        val left = listingId.filter { it.isLetterOrDigit() }.uppercase().take(4).ifEmpty { "CAR1" }
        val right = buyerId.filter { it.isLetterOrDigit() }.uppercase().take(3).ifEmpty { "BUY" }
        val suffix = (timestampMillis.coerceAtLeast(0L) % 100_000L).toString().padStart(5, '0')
        return "LLC-SALE-$left-$right-$suffix"
    }

    fun isCompleted(confirmation: VehicleSaleConfirmation?): Boolean =
        confirmation != null &&
            confirmation.status == "completed" &&
            confirmation.buyerConfirmed &&
            confirmation.sellerConfirmed

    fun isAwaitingMyConfirmation(
        confirmation: VehicleSaleConfirmation?,
        currentUserId: String
    ): Boolean {
        if (confirmation == null) return false
        return (confirmation.status == "pending_seller" &&
            confirmation.buyerConfirmed &&
            !confirmation.sellerConfirmed &&
            currentUserId == confirmation.sellerId) ||
            (confirmation.status == "pending_buyer" &&
                confirmation.sellerConfirmed &&
                !confirmation.buyerConfirmed &&
                currentUserId == confirmation.buyerId)
    }

    fun isWaitingForCounterparty(
        confirmation: VehicleSaleConfirmation?,
        currentUserId: String
    ): Boolean {
        if (confirmation == null) return false
        return (confirmation.status == "pending_seller" &&
            confirmation.buyerConfirmed &&
            currentUserId == confirmation.buyerId) ||
            (confirmation.status == "pending_buyer" &&
                confirmation.sellerConfirmed &&
                currentUserId == confirmation.sellerId)
    }
}

@Keep
@IgnoreExtraProperties
data class CarListing(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val sellerVerified: Boolean = false,
    val sellerRatingAvg: Double? = null,
    val sellerRatingCount: Int? = null,
    val title: String = "",
    val make: String = "",
    val model: String = "",
    val year: Long = 2022L,
    val price: Long = 0L,
    val mileage: Long = 0L,
    val bodyType: String = "Sedan",
    val fuelType: String = "Gasoline",
    val transmission: String = "Automatic",
    val drivetrain: String? = null,
    val mpgCombined: Long? = null,
    val condition: String = "Excellent",
    val color: String? = null,
    val city: String = "",
    val latitude: Double = 37.7749,
    val longitude: Double = -122.4194,
    val description: String = "",
    val imageKey: String = "sedan",
    val photoBase64: String? = null,
    val photoCount: Int = 0,
    val gallerySlotKeys: List<String> = emptyList(),
    val vin: String? = null,
    val acceptedPaymentMethods: List<String> = emptyList(),
    val installmentCadences: List<String> = emptyList(),
    val allowZeroDepositPlan: Boolean = false,
    val gigWorkEligible: Boolean = false,
    val gigPlatforms: List<String> = emptyList(),
    val allowRentToOwnZeroDown: Boolean = false,
    val firstTimeMsoTitle: Boolean = false,
    val titlePrepStatus: String? = null,
    val titlePrepVerifiedCount: Int? = null,
    val titlePrepTotalCount: Int? = null,
    val titlePrepJurisdiction: String? = null,
    val sellerType: String? = null,
    val dealerId: String? = null,
    val dealerName: String? = null,
    val dealerWarrantyLabel: String? = null,
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectivePhotoCount(): Int {
        val baseCount = if (!photoBase64.isNullOrBlank()) 1 else 0
        return maxOf(photoCount, maxOf(gallerySlotKeys.size, baseCount)).coerceIn(0, 6)
    }

    fun isDealerListing(): Boolean =
        sellerType.equals("DEALER", ignoreCase = true) || !dealerId.isNullOrBlank()

    fun effectiveDealerId(): String? =
        dealerId?.takeIf { it.isNotBlank() }
            ?: sellerId.takeIf { isDealerListing() && it.isNotBlank() }

    fun effectiveDealerName(): String =
        dealerName?.takeIf { it.isNotBlank() }
            ?: sellerName.ifBlank { "Local Dealership" }

    fun effectivePaymentMethods(): List<String> =
        acceptedPaymentMethods.ifEmpty { MarketplaceConstants.DEFAULT_PAYMENT_METHODS }

    fun sellerRatingSummary(): SellerRatingSummary? {
        val count = sellerRatingCount ?: return null
        val avg = sellerRatingAvg ?: return null
        if (count <= 0) return null
        return SellerRatingSummary(averageRating = avg, reviewCount = count)
    }

    fun isFirstTimeTitleVerifiedReady(): Boolean =
        firstTimeMsoTitle && titlePrepStatus == TitleReadinessStatus.VERIFIED_READY.key

    fun titlePrepBadgeLabel(): String? {
        if (!firstTimeMsoTitle) return null
        val done = titlePrepVerifiedCount ?: 0
        val total = titlePrepTotalCount ?: 7
        return when (TitleReadinessStatus.fromKey(titlePrepStatus)) {
            TitleReadinessStatus.VERIFIED_READY -> "1st-Time MSO Title Verified ($done/$total)"
            TitleReadinessStatus.IN_PROGRESS -> "1st-Time MSO Title Prep ($done/$total)"
            TitleReadinessStatus.DRAFT -> "1st-Time MSO Vehicle"
        }
    }

    fun isGigZeroDownReady(): Boolean =
        gigWorkEligible ||
            allowRentToOwnZeroDown ||
            allowZeroDepositPlan ||
            installmentCadences.any {
                it.equals("Weekly", ignoreCase = true) ||
                    it.equals("Every 2 Weeks", ignoreCase = true)
            }

    fun effectiveGigPlatforms(): List<String> {
        if (gigPlatforms.isNotEmpty()) return gigPlatforms
        if (!isGigZeroDownReady()) return emptyList()
        val inferred = mutableListOf<String>()
        val isTwoDoorOrTruck = bodyType.equals("Coupe", ignoreCase = true) ||
            bodyType.equals("Truck", ignoreCase = true)
        if (!isTwoDoorOrTruck && year >= 2012L && !condition.equals("Salvage", ignoreCase = true)) {
            inferred.add("Rideshare")
        }
        if (year >= 2005L && !condition.equals("Salvage", ignoreCase = true)) {
            inferred.add("Food Delivery")
            inferred.add("Package Courier")
        }
        return inferred
    }
}

@Keep
@IgnoreExtraProperties
data class FavoriteListing(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val title: String = "",
    val price: Long = 0L,
    val year: Long = 2022L,
    val mileage: Long = 0L,
    val city: String = "",
    val latitude: Double = 37.7749,
    val longitude: Double = -122.4194,
    val imageKey: String = "sedan",
    val photoBase64: String? = null,
    val sellerId: String = "",
    val sellerName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HistoryEntry(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val title: String = "",
    val price: Long = 0L,
    val year: Long = 2022L,
    val mileage: Long = 0L,
    val city: String = "",
    val imageKey: String = "sedan",
    val photoBase64: String? = null,
    val sellerId: String = "",
    val sellerName: String = "",
    @ServerTimestamp val viewedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedSearch(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "",
    val locationLabel: String? = null,
    val make: String? = null,
    val model: String? = null,
    val keyword: String = "",
    val bodyType: String = "All",
    val minPrice: Long? = null,
    val maxPrice: Long = 100000L,
    val maxMileage: Long? = null,
    val transmission: String? = null,
    val fuelType: String? = null,
    val drivetrain: String? = null,
    val minMpg: Long? = null,
    val radiusMiles: Long = 25L,
    val centerLat: Double = 37.7749,
    val centerLng: Double = -122.4194,
    val alertsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RecentSearch(
    @DocumentId val id: String = "",
    val userId: String = "",
    val query: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val listingPrice: Long = 0L,
    val listingImageKey: String = "sedan",
    val buyerId: String = "",
    val buyerName: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val participantIds: List<String> = emptyList(),
    val lastMessage: String = "",
    val lastSenderId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val participantIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val topic: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SellerReview(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val reviewerId: String = "",
    val reviewerName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val transactionOutcome: String = "Purchased",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class SellerRatingSummary(
    val averageRating: Double,
    val reviewCount: Int
)

data class FirestorePage<T>(
    val items: List<T>,
    val lastVisible: DocumentSnapshot? = null,
    val hasMore: Boolean = false
)

enum class CarSortOption(val label: String) {
    NEAREST("Nearest"),
    PRICE_LOW("Price: Low"),
    PRICE_HIGH("Price: High"),
    LOWEST_MILEAGE("Lowest Miles"),
    NEWEST("Newest")
}

data class LocationFilterState(
    val latitude: Double = 37.7749,
    val longitude: Double = -122.4194,
    val cityLabel: String = "San Francisco, CA",
    val isLiveGps: Boolean = false,
    val radiusMiles: Int = 25,
    val limitByRadius: Boolean = true
)

data class CityPreset(
    val label: String,
    val latitude: Double,
    val longitude: Double
)

enum class PaymentCadence(
    val label: String,
    val periodsPerYear: Int,
    val unitLabel: String
) {
    WEEKLY("Weekly", 52, "wk"),
    BIWEEKLY("Every 2 Weeks", 26, "every 2 wks"),
    MONTHLY("Monthly", 12, "mo");

    companion object {
        fun fromLabel(label: String?): PaymentCadence =
            entries.firstOrNull { it.label.equals(label, ignoreCase = true) } ?: MONTHLY
    }
}

data class InstallmentEstimate(
    val perPeriodAmount: Long,
    val totalPeriods: Int,
    val depositAmount: Long,
    val cadence: PaymentCadence,
    val includeAprEstimate: Boolean
)

object PaymentScheduleCalculator {
    private const val ESTIMATED_ANNUAL_RATE = 0.065

    fun calculate(
        price: Long,
        downPaymentPercent: Int,
        termMonths: Int,
        cadence: PaymentCadence,
        includeAprEstimate: Boolean
    ): InstallmentEstimate {
        val safePrice = price.coerceAtLeast(0L)
        val safeDownPct = downPaymentPercent.coerceIn(0, 90)
        val safeMonths = termMonths.coerceIn(1, 84)
        val depositAmount = kotlin.math.round(safePrice * (safeDownPct / 100.0)).toLong()
        val principal = (safePrice - depositAmount).coerceAtLeast(0L).toDouble()
        val totalPeriods = ((safeMonths * cadence.periodsPerYear) / 12.0)
            .let { kotlin.math.round(it).toInt() }
            .coerceAtLeast(1)

        val perPeriod = if (principal <= 0.0) {
            0L
        } else if (!includeAprEstimate) {
            kotlin.math.round(principal / totalPeriods).toLong()
        } else {
            val periodicRate = ESTIMATED_ANNUAL_RATE / cadence.periodsPerYear.toDouble()
            val factor = Math.pow(1.0 + periodicRate, -totalPeriods.toDouble())
            kotlin.math.round((principal * periodicRate) / (1.0 - factor)).toLong()
        }

        return InstallmentEstimate(
            perPeriodAmount = perPeriod,
            totalPeriods = totalPeriods,
            depositAmount = depositAmount,
            cadence = cadence,
            includeAprEstimate = includeAprEstimate
        )
    }
}

enum class FinancingMode(val label: String) {
    LOAN("Loan"),
    LEASE("Lease")
}

data class LoanLeaseEstimate(
    val mode: FinancingMode,
    val vehiclePrice: Long,
    val downPaymentPercent: Int,
    val downPaymentAmount: Long,
    val interestRatePercent: Double,
    val termMonths: Int,
    val residualPercent: Int,
    val residualValue: Long,
    val financedAmount: Long,
    val monthlyPayment: Long,
    val monthlyDepreciation: Long,
    val monthlyFinanceCharge: Long,
    val totalInterestOrCharge: Long,
    val totalPaymentsAmount: Long,
    val totalCost: Long,
    val moneyFactor: Double,
    val creditCheckRequired: Boolean = false,
    val workHistoryRequired: Boolean = false
)

object LoanLeaseCalculator {
    fun calculate(
        vehiclePrice: Long,
        mode: FinancingMode,
        downPaymentPercent: Int,
        interestRatePercent: Double,
        termMonths: Int,
        residualPercent: Int = 55
    ): LoanLeaseEstimate {
        val safePrice = vehiclePrice.coerceAtLeast(0L)
        val safeDownPct = downPaymentPercent.coerceIn(0, 50)
        val downPaymentAmount = kotlin.math.round(safePrice * (safeDownPct / 100.0)).toLong()
        val financedAmount = (safePrice - downPaymentAmount).coerceAtLeast(0L)
        val safeRate = interestRatePercent.coerceIn(0.0, 25.0)
        val moneyFactor = safeRate / 2400.0

        return when (mode) {
            FinancingMode.LOAN -> {
                val safeTerm = termMonths.coerceIn(12, 84)
                val exactMonthly = if (financedAmount <= 0L) {
                    0.0
                } else if (safeRate <= 0.0) {
                    financedAmount.toDouble() / safeTerm.toDouble()
                } else {
                    val monthlyRate = (safeRate / 100.0) / 12.0
                    val factor = Math.pow(1.0 + monthlyRate, -safeTerm.toDouble())
                    (financedAmount * monthlyRate) / (1.0 - factor)
                }
                val monthlyPayment = kotlin.math.round(exactMonthly).toLong().coerceAtLeast(0L)
                val totalPayments = kotlin.math.round(exactMonthly * safeTerm).toLong().coerceAtLeast(0L)
                val totalInterest = if (safeRate <= 0.0) 0L else (totalPayments - financedAmount).coerceAtLeast(0L)
                val totalCost = downPaymentAmount + totalPayments

                LoanLeaseEstimate(
                    mode = FinancingMode.LOAN,
                    vehiclePrice = safePrice,
                    downPaymentPercent = safeDownPct,
                    downPaymentAmount = downPaymentAmount,
                    interestRatePercent = safeRate,
                    termMonths = safeTerm,
                    residualPercent = 0,
                    residualValue = 0L,
                    financedAmount = financedAmount,
                    monthlyPayment = monthlyPayment,
                    monthlyDepreciation = 0L,
                    monthlyFinanceCharge = if (safeTerm > 0) kotlin.math.round(totalInterest.toDouble() / safeTerm).toLong() else 0L,
                    totalInterestOrCharge = totalInterest,
                    totalPaymentsAmount = totalPayments,
                    totalCost = totalCost,
                    moneyFactor = moneyFactor,
                    creditCheckRequired = false,
                    workHistoryRequired = false
                )
            }

            FinancingMode.LEASE -> {
                val safeTerm = termMonths.coerceIn(12, 60)
                val safeResidualPct = residualPercent.coerceIn(25, 80)
                val residualValue = kotlin.math.round(safePrice * (safeResidualPct / 100.0)).toLong()
                val depreciationTotal = (financedAmount - residualValue).coerceAtLeast(0L).toDouble()
                val exactDepreciation = depreciationTotal / safeTerm.toDouble()
                val exactFinanceCharge = (financedAmount + residualValue).toDouble() * moneyFactor
                val exactMonthly = (exactDepreciation + exactFinanceCharge).coerceAtLeast(0.0)
                val monthlyDep = kotlin.math.round(exactDepreciation).toLong().coerceAtLeast(0L)
                val monthlyCharge = kotlin.math.round(exactFinanceCharge).toLong().coerceAtLeast(0L)
                val monthlyPayment = kotlin.math.round(exactMonthly).toLong().coerceAtLeast(0L)
                val totalPayments = kotlin.math.round(exactMonthly * safeTerm).toLong().coerceAtLeast(0L)
                val totalCharge = kotlin.math.round(exactFinanceCharge * safeTerm).toLong().coerceAtLeast(0L)
                val totalCost = downPaymentAmount + totalPayments

                LoanLeaseEstimate(
                    mode = FinancingMode.LEASE,
                    vehiclePrice = safePrice,
                    downPaymentPercent = safeDownPct,
                    downPaymentAmount = downPaymentAmount,
                    interestRatePercent = safeRate,
                    termMonths = safeTerm,
                    residualPercent = safeResidualPct,
                    residualValue = residualValue,
                    financedAmount = financedAmount,
                    monthlyPayment = monthlyPayment,
                    monthlyDepreciation = monthlyDep,
                    monthlyFinanceCharge = monthlyCharge,
                    totalInterestOrCharge = totalCharge,
                    totalPaymentsAmount = totalPayments,
                    totalCost = totalCost,
                    moneyFactor = moneyFactor,
                    creditCheckRequired = false,
                    workHistoryRequired = false
                )
            }
        }
    }

    fun quickMonthlyEstimateUsd(
        vehiclePrice: Long,
        downPaymentPercent: Int = 10,
        interestRatePercent: Double = 6.9,
        termMonths: Int = 60
    ): Long = calculate(
        vehiclePrice = vehiclePrice,
        mode = FinancingMode.LOAN,
        downPaymentPercent = downPaymentPercent,
        interestRatePercent = interestRatePercent,
        termMonths = termMonths
    ).monthlyPayment

    fun maxVehiclePriceForMonthlyBudget(
        targetMonthlyUsd: Long,
        downPaymentUsd: Long = 1500L,
        interestRatePercent: Double = 6.9,
        termMonths: Int = 60
    ): Long {
        val safeMonthly = targetMonthlyUsd.coerceAtLeast(0L).toDouble()
        val safeTerm = termMonths.coerceIn(12, 84)
        val safeRate = interestRatePercent.coerceIn(0.0, 25.0)
        val maxFinanced = if (safeMonthly <= 0.0) {
            0.0
        } else if (safeRate <= 0.0) {
            safeMonthly * safeTerm.toDouble()
        } else {
            val monthlyRate = (safeRate / 100.0) / 12.0
            val factor = Math.pow(1.0 + monthlyRate, -safeTerm.toDouble())
            safeMonthly * ((1.0 - factor) / monthlyRate)
        }
        val rawTotal = kotlin.math.round(maxFinanced).toLong() + downPaymentUsd.coerceAtLeast(0L)
        return ((rawTotal / 500L) * 500L).coerceIn(1000L, 150_000L)
    }

    data class BudgetFitResult(
        val targetMonthlyBudgetUsd: Long,
        val estimatedMonthlyUsd: Long,
        val monthlyDeltaUsd: Long,
        val isWithinBudget: Boolean,
        val recommendedDownPaymentPercent: Int,
        val recommendedDownPaymentAmount: Long,
        val reachableAtMaxDown: Boolean
    )

    fun solveDownPaymentPercentForMonthlyBudget(
        vehiclePrice: Long,
        mode: FinancingMode,
        targetMonthlyBudgetUsd: Long,
        interestRatePercent: Double,
        termMonths: Int,
        residualPercent: Int = 55
    ): Int {
        val safePrice = vehiclePrice.coerceAtLeast(0L)
        if (safePrice <= 0L) return 0
        val safeBudget = targetMonthlyBudgetUsd.coerceAtLeast(0L).toDouble()
        val safeRate = interestRatePercent.coerceIn(0.0, 25.0)

        val estimatedPct = when (mode) {
            FinancingMode.LOAN -> {
                val safeTerm = termMonths.coerceIn(12, 84)
                val factor = if (safeRate <= 0.0) {
                    1.0 / safeTerm.toDouble()
                } else {
                    val monthlyRate = (safeRate / 100.0) / 12.0
                    monthlyRate / (1.0 - Math.pow(1.0 + monthlyRate, -safeTerm.toDouble()))
                }
                val maxFinanced = if (factor > 0.0) safeBudget / factor else 0.0
                val requiredDown = (safePrice.toDouble() - maxFinanced).coerceAtLeast(0.0)
                kotlin.math.ceil((requiredDown / safePrice.toDouble()) * 100.0).toInt()
            }

            FinancingMode.LEASE -> {
                val safeTerm = termMonths.coerceIn(12, 60)
                val safeResidualPct = residualPercent.coerceIn(25, 80)
                val residualValue = kotlin.math.round(safePrice * (safeResidualPct / 100.0))
                val moneyFactor = safeRate / 2400.0
                val slope = (1.0 / safeTerm.toDouble()) + moneyFactor
                val intercept = residualValue * (moneyFactor - (1.0 / safeTerm.toDouble()))
                val maxFinanced = if (slope > 0.0) (safeBudget - intercept) / slope else 0.0
                val requiredDown = (safePrice.toDouble() - maxFinanced).coerceAtLeast(0.0)
                kotlin.math.ceil((requiredDown / safePrice.toDouble()) * 100.0).toInt()
            }
        }.coerceIn(0, 50)

        // Ensure rounding does not leave monthly payment above target if a slightly higher pct fits
        var adjustedPct = estimatedPct
        while (adjustedPct > 0 && calculate(
                vehiclePrice = safePrice,
                mode = mode,
                downPaymentPercent = adjustedPct - 1,
                interestRatePercent = safeRate,
                termMonths = termMonths,
                residualPercent = residualPercent
            ).monthlyPayment <= targetMonthlyBudgetUsd
        ) {
            adjustedPct -= 1
        }
        while (adjustedPct < 50 && calculate(
                vehiclePrice = safePrice,
                mode = mode,
                downPaymentPercent = adjustedPct,
                interestRatePercent = safeRate,
                termMonths = termMonths,
                residualPercent = residualPercent
            ).monthlyPayment > targetMonthlyBudgetUsd
        ) {
            adjustedPct += 1
        }
        return adjustedPct.coerceIn(0, 50)
    }

    fun evaluateBudgetFit(
        vehiclePrice: Long,
        mode: FinancingMode,
        downPaymentPercent: Int,
        targetMonthlyBudgetUsd: Long,
        interestRatePercent: Double,
        termMonths: Int,
        residualPercent: Int = 55
    ): BudgetFitResult {
        val safeBudget = targetMonthlyBudgetUsd.coerceAtLeast(0L)
        val currentEstimate = calculate(
            vehiclePrice = vehiclePrice,
            mode = mode,
            downPaymentPercent = downPaymentPercent,
            interestRatePercent = interestRatePercent,
            termMonths = termMonths,
            residualPercent = residualPercent
        )
        val maxDownEstimate = calculate(
            vehiclePrice = vehiclePrice,
            mode = mode,
            downPaymentPercent = 50,
            interestRatePercent = interestRatePercent,
            termMonths = termMonths,
            residualPercent = residualPercent
        )
        val recommendedPct = solveDownPaymentPercentForMonthlyBudget(
            vehiclePrice = vehiclePrice,
            mode = mode,
            targetMonthlyBudgetUsd = safeBudget,
            interestRatePercent = interestRatePercent,
            termMonths = termMonths,
            residualPercent = residualPercent
        )
        val recommendedDownUsd = kotlin.math.round(
            vehiclePrice.coerceAtLeast(0L) * (recommendedPct / 100.0)
        ).toLong()
        val delta = currentEstimate.monthlyPayment - safeBudget
        return BudgetFitResult(
            targetMonthlyBudgetUsd = safeBudget,
            estimatedMonthlyUsd = currentEstimate.monthlyPayment,
            monthlyDeltaUsd = delta,
            isWithinBudget = currentEstimate.monthlyPayment <= safeBudget,
            recommendedDownPaymentPercent = recommendedPct,
            recommendedDownPaymentAmount = recommendedDownUsd,
            reachableAtMaxDown = maxDownEstimate.monthlyPayment <= safeBudget
        )
    }

    fun budgetSliderRange(
        vehiclePrice: Long,
        mode: FinancingMode,
        interestRatePercent: Double,
        termMonths: Int,
        residualPercent: Int = 55
    ): ClosedFloatingPointRange<Float> {
        val zeroDownMonthly = calculate(
            vehiclePrice = vehiclePrice,
            mode = mode,
            downPaymentPercent = 0,
            interestRatePercent = interestRatePercent,
            termMonths = termMonths,
            residualPercent = residualPercent
        ).monthlyPayment
        val maxDownMonthly = calculate(
            vehiclePrice = vehiclePrice,
            mode = mode,
            downPaymentPercent = 50,
            interestRatePercent = interestRatePercent,
            termMonths = termMonths,
            residualPercent = residualPercent
        ).monthlyPayment

        val minRaw = ((maxDownMonthly * 0.7).toLong() / 25L) * 25L
        val minBound = minRaw.coerceIn(50L, 400L)
        val maxRaw = (((zeroDownMonthly * 1.25).toLong() + 49L) / 50L) * 50L
        val maxBound = maxRaw.coerceAtLeast(minBound + 300L).coerceAtMost(5000L)
        return minBound.toFloat()..maxBound.toFloat()
    }

    fun buildSchedule(estimate: LoanLeaseEstimate): List<AmortizationRow> {
        val term = estimate.termMonths.coerceAtLeast(1)
        return when (estimate.mode) {
            FinancingMode.LOAN -> {
                val principalTotal = estimate.financedAmount.coerceAtLeast(0L)
                if (principalTotal == 0L) {
                    return (1..term).map { month ->
                        AmortizationRow(
                            monthNumber = month,
                            primaryComponent = 0L,
                            costComponent = 0L,
                            paymentAmount = 0L,
                            endingBalance = 0L
                        )
                    }
                }
                val rate = estimate.interestRatePercent.coerceIn(0.0, 25.0)
                val monthlyRate = (rate / 100.0) / 12.0
                val exactMonthly = if (rate <= 0.0) {
                    principalTotal.toDouble() / term.toDouble()
                } else {
                    val factor = Math.pow(1.0 + monthlyRate, -term.toDouble())
                    (principalTotal * monthlyRate) / (1.0 - factor)
                }

                var remainingExact = principalTotal.toDouble()
                var runningPrincipalPaid = 0L
                val rows = ArrayList<AmortizationRow>(term)

                for (month in 1..term) {
                    if (month == term) {
                        val interest = if (rate <= 0.0) 0L else kotlin.math.round(remainingExact * monthlyRate).toLong().coerceAtLeast(0L)
                        val principal = (principalTotal - runningPrincipalPaid).coerceAtLeast(0L)
                        runningPrincipalPaid += principal
                        remainingExact = 0.0
                        rows.add(
                            AmortizationRow(
                                monthNumber = month,
                                primaryComponent = principal,
                                costComponent = interest,
                                paymentAmount = principal + interest,
                                endingBalance = 0L
                            )
                        )
                    } else {
                        val interestExact = if (rate <= 0.0) 0.0 else remainingExact * monthlyRate
                        val principalExact = (exactMonthly - interestExact).coerceIn(0.0, remainingExact)
                        val interestRounded = kotlin.math.round(interestExact).toLong().coerceAtLeast(0L)
                        val maxRemainingPrincipal = (principalTotal - runningPrincipalPaid).coerceAtLeast(0L)
                        val principalRounded = kotlin.math.round(principalExact).toLong().coerceIn(0L, maxRemainingPrincipal)
                        runningPrincipalPaid += principalRounded
                        remainingExact = (remainingExact - principalExact).coerceAtLeast(0.0)
                        val endingBalance = (principalTotal - runningPrincipalPaid).coerceAtLeast(0L)
                        rows.add(
                            AmortizationRow(
                                monthNumber = month,
                                primaryComponent = principalRounded,
                                costComponent = interestRounded,
                                paymentAmount = principalRounded + interestRounded,
                                endingBalance = endingBalance
                            )
                        )
                    }
                }
                rows
            }

            FinancingMode.LEASE -> {
                val capCost = estimate.financedAmount.coerceAtLeast(0L)
                val residual = estimate.residualValue.coerceAtLeast(0L)
                val depreciableTotal = (capCost - residual).coerceAtLeast(0L)
                val exactDepPerMonth = depreciableTotal.toDouble() / term.toDouble()
                val exactRentPerMonth = (capCost + residual).toDouble() * estimate.moneyFactor

                var runningDep = 0L
                val rows = ArrayList<AmortizationRow>(term)

                for (month in 1..term) {
                    val targetCumulativeDep = if (month == term) {
                        depreciableTotal
                    } else {
                        kotlin.math.round(exactDepPerMonth * month).toLong().coerceIn(runningDep, depreciableTotal)
                    }
                    val depThisMonth = (targetCumulativeDep - runningDep).coerceAtLeast(0L)
                    runningDep += depThisMonth
                    val rentFee = kotlin.math.round(exactRentPerMonth).toLong().coerceAtLeast(0L)
                    val bookBalance = (capCost - runningDep).coerceAtLeast(0L)
                    rows.add(
                        AmortizationRow(
                            monthNumber = month,
                            primaryComponent = depThisMonth,
                            costComponent = rentFee,
                            paymentAmount = depThisMonth + rentFee,
                            endingBalance = bookBalance
                        )
                    )
                }
                rows
            }
        }
    }

    fun buildScheduleDocument(
        listing: CarListing,
        estimate: LoanLeaseEstimate,
        instantApprovalActive: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): AmortizationScheduleDocument {
        val rows = buildSchedule(estimate)
        val listingTag = listing.id.filter { it.isLetterOrDigit() }.uppercase().take(6).ifEmpty { "CAR" }
        val modeTag = if (estimate.mode == FinancingMode.LOAN) "LN" else "LS"
        val scheduleId = "LLC-SCH-$listingTag-$modeTag-${estimate.termMonths}M"
        val vehicleTitle = if (listing.year > 0L && !listing.title.startsWith(listing.year.toString())) {
            "${listing.year} ${listing.title}".trim()
        } else {
            listing.title.ifBlank { "Vehicle Listing" }
        }
        val fmt = java.text.SimpleDateFormat("MMM d, yyyy h:mm a", java.util.Locale.US)
        return AmortizationScheduleDocument(
            scheduleId = scheduleId,
            vehicleTitle = vehicleTitle,
            vin = listing.vin?.takeIf { it.isNotBlank() },
            estimate = estimate,
            rows = rows,
            totalPrimaryPaid = rows.sumOf { it.primaryComponent },
            totalCostChargesPaid = rows.sumOf { it.costComponent },
            totalScheduledPayments = rows.sumOf { it.paymentAmount },
            instantApprovalActive = instantApprovalActive,
            generatedLabel = fmt.format(java.util.Date(nowMillis))
        )
    }
}

data class AmortizationRow(
    val monthNumber: Int,
    val primaryComponent: Long,
    val costComponent: Long,
    val paymentAmount: Long,
    val endingBalance: Long
)

data class AmortizationScheduleDocument(
    val scheduleId: String,
    val vehicleTitle: String,
    val vin: String?,
    val estimate: LoanLeaseEstimate,
    val rows: List<AmortizationRow>,
    val totalPrimaryPaid: Long,
    val totalCostChargesPaid: Long,
    val totalScheduledPayments: Long,
    val instantApprovalActive: Boolean,
    val generatedLabel: String
)

data class LoanComparisonOffer(
    val id: String,
    val lenderName: String,
    val downPaymentPercent: Int,
    val interestRatePercent: Double,
    val termMonths: Int
)

data class LoanLenderPreset(
    val id: String,
    val label: String,
    val lenderName: String,
    val interestRatePercent: Double,
    val termMonths: Int
)

data class EvaluatedLoanOffer(
    val offer: LoanComparisonOffer,
    val estimate: LoanLeaseEstimate,
    val isLowestMonthly: Boolean,
    val isLowestInterest: Boolean,
    val isLowestTotalCost: Boolean,
    val monthlyDeltaVsBest: Long,
    val interestDeltaVsBest: Long
)

data class LoanComparisonSummary(
    val vehiclePrice: Long,
    val evaluatedOffers: List<EvaluatedLoanOffer>,
    val lowestMonthlyOfferId: String?,
    val lowestInterestOfferId: String?,
    val lowestTotalCostOfferId: String?,
    val maxMonthlySavingsUsd: Long,
    val maxInterestSavingsUsd: Long
)

object LoanComparisonCalculator {
    const val MIN_OFFERS = 2
    const val MAX_OFFERS = 3

    val LENDER_PRESETS = listOf(
        LoanLenderPreset(
            id = "split_0",
            label = "0% Split",
            lenderName = "Seller Direct Split",
            interestRatePercent = 0.0,
            termMonths = 36
        ),
        LoanLenderPreset(
            id = "credit_union",
            label = "Credit Union 4.9%",
            lenderName = "Local Credit Union",
            interestRatePercent = 4.9,
            termMonths = 48
        ),
        LoanLenderPreset(
            id = "auto_bank",
            label = "Bank 6.5%",
            lenderName = "National Auto Bank",
            interestRatePercent = 6.5,
            termMonths = 60
        ),
        LoanLenderPreset(
            id = "dealer_long",
            label = "Dealer 8.9%",
            lenderName = "Dealer Standard",
            interestRatePercent = 8.9,
            termMonths = 72
        )
    )

    fun defaultOffers(
        initialDownPaymentPercent: Int,
        initialRatePercent: Double,
        initialTermMonths: Int
    ): List<LoanComparisonOffer> {
        val safeDown = initialDownPaymentPercent.coerceIn(0, 50)
        val safeRate = initialRatePercent.coerceIn(0.0, 18.0)
        val safeTerm = initialTermMonths.coerceIn(12, 84)

        val firstOffer = LoanComparisonOffer(
            id = "offer_1",
            lenderName = "Current Plan",
            downPaymentPercent = safeDown,
            interestRatePercent = safeRate,
            termMonths = safeTerm
        )

        val secondPreset = if (kotlin.math.abs(safeRate - 4.9) < 0.4 && safeTerm == 48) {
            LENDER_PRESETS[2]
        } else {
            LENDER_PRESETS[1]
        }

        val secondOffer = LoanComparisonOffer(
            id = "offer_2",
            lenderName = secondPreset.lenderName,
            downPaymentPercent = safeDown,
            interestRatePercent = secondPreset.interestRatePercent,
            termMonths = secondPreset.termMonths
        )
        return listOf(firstOffer, secondOffer)
    }

    fun createAdditionalOffer(
        existingOffers: List<LoanComparisonOffer>,
        fallbackDownPaymentPercent: Int
    ): LoanComparisonOffer {
        val nextPreset = LENDER_PRESETS.firstOrNull { preset ->
            existingOffers.none { offer ->
                kotlin.math.abs(offer.interestRatePercent - preset.interestRatePercent) < 0.2 &&
                    offer.termMonths == preset.termMonths
            }
        } ?: LENDER_PRESETS.last()

        val existingIds = existingOffers.map { it.id }.toSet()
        var seq = existingOffers.size + 1
        while ("offer_$seq" in existingIds) {
            seq++
        }
        return LoanComparisonOffer(
            id = "offer_$seq",
            lenderName = nextPreset.lenderName,
            downPaymentPercent = fallbackDownPaymentPercent.coerceIn(0, 50),
            interestRatePercent = nextPreset.interestRatePercent,
            termMonths = nextPreset.termMonths
        )
    }

    fun evaluate(
        vehiclePrice: Long,
        offers: List<LoanComparisonOffer>
    ): LoanComparisonSummary {
        val safePrice = vehiclePrice.coerceAtLeast(0L)
        if (offers.isEmpty()) {
            return LoanComparisonSummary(
                vehiclePrice = safePrice,
                evaluatedOffers = emptyList(),
                lowestMonthlyOfferId = null,
                lowestInterestOfferId = null,
                lowestTotalCostOfferId = null,
                maxMonthlySavingsUsd = 0L,
                maxInterestSavingsUsd = 0L
            )
        }

        val pairs = offers.map { raw ->
            val sanitized = raw.copy(
                downPaymentPercent = raw.downPaymentPercent.coerceIn(0, 50),
                interestRatePercent = raw.interestRatePercent.coerceIn(0.0, 18.0),
                termMonths = raw.termMonths.coerceIn(12, 84)
            )
            val estimate = LoanLeaseCalculator.calculate(
                vehiclePrice = safePrice,
                mode = FinancingMode.LOAN,
                downPaymentPercent = sanitized.downPaymentPercent,
                interestRatePercent = sanitized.interestRatePercent,
                termMonths = sanitized.termMonths
            )
            sanitized to estimate
        }

        val lowestMonthlyPair = pairs.minWithOrNull(
            compareBy<Pair<LoanComparisonOffer, LoanLeaseEstimate>> { it.second.monthlyPayment }
                .thenBy { it.second.totalInterestOrCharge }
                .thenBy { it.first.termMonths }
        )
        val lowestInterestPair = pairs.minWithOrNull(
            compareBy<Pair<LoanComparisonOffer, LoanLeaseEstimate>> { it.second.totalInterestOrCharge }
                .thenBy { it.second.monthlyPayment }
                .thenBy { it.first.termMonths }
        )
        val lowestTotalCostPair = pairs.minWithOrNull(
            compareBy<Pair<LoanComparisonOffer, LoanLeaseEstimate>> { it.second.totalCost }
                .thenBy { it.second.totalInterestOrCharge }
        )

        val minMonthly = lowestMonthlyPair?.second?.monthlyPayment ?: 0L
        val maxMonthly = pairs.maxOfOrNull { it.second.monthlyPayment } ?: 0L
        val minInterest = lowestInterestPair?.second?.totalInterestOrCharge ?: 0L
        val maxInterest = pairs.maxOfOrNull { it.second.totalInterestOrCharge } ?: 0L

        val evaluated = pairs.map { (offer, est) ->
            EvaluatedLoanOffer(
                offer = offer,
                estimate = est,
                isLowestMonthly = offer.id == lowestMonthlyPair?.first?.id && safePrice > 0L,
                isLowestInterest = offer.id == lowestInterestPair?.first?.id && safePrice > 0L,
                isLowestTotalCost = offer.id == lowestTotalCostPair?.first?.id && safePrice > 0L,
                monthlyDeltaVsBest = (est.monthlyPayment - minMonthly).coerceAtLeast(0L),
                interestDeltaVsBest = (est.totalInterestOrCharge - minInterest).coerceAtLeast(0L)
            )
        }

        return LoanComparisonSummary(
            vehiclePrice = safePrice,
            evaluatedOffers = evaluated,
            lowestMonthlyOfferId = lowestMonthlyPair?.first?.id,
            lowestInterestOfferId = lowestInterestPair?.first?.id,
            lowestTotalCostOfferId = lowestTotalCostPair?.first?.id,
            maxMonthlySavingsUsd = (maxMonthly - minMonthly).coerceAtLeast(0L),
            maxInterestSavingsUsd = (maxInterest - minInterest).coerceAtLeast(0L)
        )
    }
}

object MarketplaceConstants {
    val BODY_TYPES = listOf("All", "Sedan", "SUV", "Coupe", "Hatchback", "Truck", "EV")
    val LISTING_BODY_TYPES = listOf("Sedan", "SUV", "Coupe", "Hatchback", "Truck", "EV")
    val FUEL_TYPES = listOf("Gasoline", "Hybrid", "Electric", "Diesel")
    val TRANSMISSIONS = listOf("Automatic", "Manual")
    val DRIVETRAINS = listOf("FWD", "RWD", "AWD", "4WD")
    val CONDITIONS = listOf("Excellent", "Good", "Fair")
    val EXTERIOR_COLORS = listOf("Black", "White", "Silver", "Gray", "Blue", "Red", "Green", "Other")
    val PAYMENT_METHODS = listOf(
        "Cash",
        "Cashier's Check",
        "Checking / ACH (At Bank)",
        "Bank Wire",
        "Certified Escrow",
        "Pre-Approved Loan",
        "Debit / Card"
    )
    val DEFAULT_PAYMENT_METHODS = listOf("Cash", "Cashier's Check")
    val INSTALLMENT_CADENCES = listOf("Weekly", "Every 2 Weeks", "Monthly")
    val GIG_PLATFORMS = listOf("Rideshare", "Food Delivery", "Package Courier")
    val INSTALLMENT_TERM_MONTHS = listOf(6, 12, 24, 36, 48, 60)
    val LOAN_TERM_MONTHS = listOf(12, 24, 36, 48, 60, 72, 84)
    val LEASE_TERM_MONTHS = listOf(24, 36, 48)
    val LEASE_RESIDUAL_PRESETS = listOf(45, 55, 65)
    val REVIEW_OUTCOMES = listOf("Purchased", "Test Drive", "Inspection & Chat")
    val RADIUS_OPTIONS = listOf(5, 15, 25, 50, 100, 250)
    val MIN_PRICE_OPTIONS = listOf(0L, 5000L, 10000L, 20000L, 30000L)
    val MAX_PRICE_OPTIONS = listOf(15000L, 25000L, 40000L, 65000L, 150000L)
    val MAX_MILEAGE_OPTIONS = listOf(30000L, 60000L, 100000L, 150000L, 200000L)
    val MIN_MPG_OPTIONS = listOf(0, 25, 30, 40, 90)

    val CITY_PRESETS = listOf(
        CityPreset("San Francisco, CA", 37.7749, -122.4194),
        CityPreset("Oakland, CA", 37.8044, -122.2712),
        CityPreset("San Mateo, CA", 37.5630, -122.3255),
        CityPreset("Palo Alto, CA", 37.4419, -122.1430),
        CityPreset("San Jose, CA", 37.3382, -121.8863),
        CityPreset("Richardson, TX", 32.9483, -96.7299),
        CityPreset("Plano, TX", 33.0198, -96.6989),
        CityPreset("Dallas, TX", 32.7767, -96.7970),
        CityPreset("Denton, TX", 33.2148, -97.1331),
        CityPreset("Collin County, TX", 33.1795, -96.4930),
        CityPreset("Dallas County, TX", 32.7767, -96.7970),
        CityPreset("Los Angeles, CA", 34.0522, -118.2437),
        CityPreset("Seattle, WA", 47.6062, -122.3321),
        CityPreset("Austin, TX", 30.2672, -97.7431),
        CityPreset("Marksville, LA", 31.1277, -92.0662),
        CityPreset("New York, NY", 40.7128, -74.0060)
    )
}
