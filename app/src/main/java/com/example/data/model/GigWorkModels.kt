package com.example.data.model

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

enum class GigPlatformType(
    val key: String,
    val label: String,
    val shortLabel: String,
    val examplesLabel: String,
    val eligibilitySummary: String
) {
    RIDESHARE(
        key = "RIDESHARE",
        label = "Rideshare",
        shortLabel = "Rideshare",
        examplesLabel = "Uber · Lyft",
        eligibilitySummary = "Requires 4-door passenger cabin (Sedan, SUV, Hatchback, or EV) and newer model year."
    ),
    FOOD_DELIVERY(
        key = "FOOD_DELIVERY",
        label = "Food Delivery",
        shortLabel = "Delivery",
        examplesLabel = "DoorDash · Uber Eats · Instacart",
        eligibilitySummary = "Ideal for high-MPG sedans, hybrids, or EVs for urban restaurant & grocery delivery."
    ),
    PACKAGE_COURIER(
        key = "PACKAGE_COURIER",
        label = "Package Courier",
        shortLabel = "Courier",
        examplesLabel = "Amazon Flex · Roadie · Local Courier",
        eligibilitySummary = "Flexible trunk or cargo space for parcel batches, medical courier, or last-mile drops."
    )
}

enum class GigAgreementMode(
    val key: String,
    val label: String,
    val shortLabel: String,
    val description: String
) {
    RENT_TO_OWN(
        key = "RENT_TO_OWN",
        label = "Rent-to-Own ($0 Down)",
        shortLabel = "Rent-to-Own",
        description = "Start driving with $0 upfront deposit; an agreed share of every weekly or biweekly payment builds buyout equity toward ownership."
    ),
    PURCHASE_SPLIT(
        key = "PURCHASE_SPLIT",
        label = "First-Time Purchase Split ($0 Down)",
        shortLabel = "$0-Down Split",
        description = "Direct 0% owner-agreed purchase split with $0 upfront deposit, zero app credit checks, and full principal credit per payment."
    )
}

enum class GigPaymentCadence(
    val key: String,
    val label: String,
    val shortUnit: String
) {
    WEEKLY(
        key = "WEEKLY",
        label = "Weekly",
        shortUnit = "wk"
    ),
    BIWEEKLY(
        key = "BIWEEKLY",
        label = "Every 2 Weeks",
        shortUnit = "2 wks"
    )
}

data class GigPlatformQualification(
    val platform: GigPlatformType,
    val vehicleQualified: Boolean,
    val sellerAuthorized: Boolean,
    val reason: String
) {
    val isReady: Boolean
        get() = vehicleQualified && sellerAuthorized
}

data class GigAgreementDraft(
    val listingId: String = "",
    val selectedPlatforms: Set<GigPlatformType> = setOf(
        GigPlatformType.FOOD_DELIVERY,
        GigPlatformType.PACKAGE_COURIER
    ),
    val mode: GigAgreementMode = GigAgreementMode.RENT_TO_OWN,
    val cadence: GigPaymentCadence = GigPaymentCadence.WEEKLY,
    val termWeeks: Int = 78,
    val weeklyMileageCap: Int = 850,
    val buyoutEquityCreditPercent: Int = 60,
    val acknowledgeRideshareInsurance: Boolean = true,
    val customDriverNote: String = ""
)

data class GigBuyoutMilestone(
    val label: String,
    val weeksElapsed: Int,
    val totalPaidUsd: Long,
    val equityCreditedUsd: Long,
    val remainingBuyoutUsd: Long
)

data class GigAgreementBreakdown(
    val downPaymentUsd: Long,
    val mode: GigAgreementMode,
    val cadence: GigPaymentCadence,
    val termWeeks: Int,
    val totalPeriods: Int,
    val perPeriodPaymentUsd: Long,
    val weeklyEquivalentUsd: Long,
    val totalScheduledUsd: Long,
    val buyoutEquityCreditPercent: Int,
    val platformQualifications: List<GigPlatformQualification>,
    val milestones: List<GigBuyoutMilestone>,
    val insuranceAdvisory: String
)

data class GigProposalDocument(
    val proposalCode: String,
    val vehicleTitle: String,
    val vehiclePriceUsd: Long,
    val vin: String?,
    val city: String,
    val buyerName: String,
    val sellerName: String,
    val platformsLabel: String,
    val modeLabel: String,
    val cadenceLabel: String,
    val downPaymentUsd: Long,
    val perPeriodUsd: Long,
    val weeklyEquivalentUsd: Long,
    val termWeeks: Int,
    val mileageCapLabel: String,
    val equityCreditLabel: String,
    val milestones: List<GigBuyoutMilestone>,
    val insuranceAdvisory: String,
    val customNote: String,
    val complianceDisclaimer: String
)

object GigWorkEngine {

    val TERM_WEEK_OPTIONS = listOf(26, 52, 78, 104)
    val WEEKLY_MILEAGE_CAPS = listOf(500, 850, 1200, 0) // 0 = Unlimited
    val EQUITY_CREDIT_OPTIONS = listOf(50, 60, 70)

    fun evaluatePlatformCompatibility(
        listing: CarListing,
        referenceYear: Int = 2026
    ): List<GigPlatformQualification> {
        val authorizedLabels = listing.effectiveGigPlatforms()
        val body = listing.bodyType.trim()
        val isTwoDoorOrTruck = body.equals("Coupe", ignoreCase = true) ||
            body.equals("Truck", ignoreCase = true)
        val isRecentRideshareYear = listing.year >= (referenceYear - 14).toLong()
        val isCleanCondition = !listing.condition.equals("Salvage", ignoreCase = true)

        val rideshareQualified = !isTwoDoorOrTruck && isRecentRideshareYear && isCleanCondition
        val rideshareReason = when {
            isTwoDoorOrTruck -> "Requires a 4-door cabin (Sedan, SUV, Hatchback, or EV)."
            !isRecentRideshareYear -> "Model year ${listing.year} is older than typical 14-year rideshare cutoff."
            !isCleanCondition -> "Clean non-salvage title condition required for passenger platforms."
            else -> "4-door passenger layout & ${listing.year} model year qualify for Uber/Lyft."
        }

        val deliveryQualified = listing.year >= 2005L && isCleanCondition
        val isHighMpgOrEv = listing.fuelType.equals("Electric", ignoreCase = true) ||
            listing.fuelType.equals("Hybrid", ignoreCase = true) ||
            (listing.mpgCombined ?: 0L) >= 32L
        val deliveryReason = when {
            !deliveryQualified -> "Requires 2005+ reliable street-legal model."
            isHighMpgOrEv -> "High-efficiency ${listing.fuelType} lowers fuel cost per DoorDash / Uber Eats shift."
            else -> "Qualifies for DoorDash, Uber Eats, Grubhub & grocery delivery."
        }

        val courierQualified = listing.year >= 2005L && isCleanCondition
        val hasExtraCargo = body.equals("SUV", ignoreCase = true) ||
            body.equals("Hatchback", ignoreCase = true) ||
            body.equals("Truck", ignoreCase = true)
        val courierReason = when {
            !courierQualified -> "Requires 2005+ street-legal vehicle."
            hasExtraCargo -> "$body cargo bay supports bulk Amazon Flex & Roadie courier routes."
            else -> "Trunk & rear cabin fit standard parcel routes (Amazon Flex / local courier)."
        }

        return listOf(
            GigPlatformQualification(
                platform = GigPlatformType.RIDESHARE,
                vehicleQualified = rideshareQualified,
                sellerAuthorized = authorizedLabels.any { it.equals(GigPlatformType.RIDESHARE.label, ignoreCase = true) },
                reason = rideshareReason
            ),
            GigPlatformQualification(
                platform = GigPlatformType.FOOD_DELIVERY,
                vehicleQualified = deliveryQualified,
                sellerAuthorized = authorizedLabels.any { it.equals(GigPlatformType.FOOD_DELIVERY.label, ignoreCase = true) },
                reason = deliveryReason
            ),
            GigPlatformQualification(
                platform = GigPlatformType.PACKAGE_COURIER,
                vehicleQualified = courierQualified,
                sellerAuthorized = authorizedLabels.any { it.equals(GigPlatformType.PACKAGE_COURIER.label, ignoreCase = true) },
                reason = courierReason
            )
        )
    }

    fun defaultDraftForListing(listing: CarListing?): GigAgreementDraft {
        if (listing == null) return GigAgreementDraft()
        val qualifications = evaluatePlatformCompatibility(listing)
        val defaultPlatforms = qualifications
            .filter { it.vehicleQualified && (it.sellerAuthorized || !listing.gigWorkEligible) }
            .map { it.platform }
            .toSet()
            .ifEmpty { setOf(GigPlatformType.FOOD_DELIVERY, GigPlatformType.PACKAGE_COURIER) }

        val prefersBiweekly = listing.installmentCadences.any { it.equals("Every 2 Weeks", ignoreCase = true) } &&
            listing.installmentCadences.none { it.equals("Weekly", ignoreCase = true) }

        val mode = if (listing.allowRentToOwnZeroDown || listing.gigWorkEligible || listing.allowZeroDepositPlan) {
            GigAgreementMode.RENT_TO_OWN
        } else {
            GigAgreementMode.PURCHASE_SPLIT
        }

        return GigAgreementDraft(
            listingId = listing.id,
            selectedPlatforms = defaultPlatforms,
            mode = mode,
            cadence = if (prefersBiweekly) GigPaymentCadence.BIWEEKLY else GigPaymentCadence.WEEKLY,
            termWeeks = 78,
            weeklyMileageCap = 850,
            buyoutEquityCreditPercent = 60,
            acknowledgeRideshareInsurance = true
        )
    }

    fun estimateWeeklyStartingUsd(listing: CarListing): Long {
        val draft = defaultDraftForListing(listing).copy(
            mode = GigAgreementMode.RENT_TO_OWN,
            cadence = GigPaymentCadence.WEEKLY,
            termWeeks = 78
        )
        return calculateBreakdown(listing, draft).weeklyEquivalentUsd
    }

    fun calculateBreakdown(
        listing: CarListing,
        draft: GigAgreementDraft,
        referenceYear: Int = 2026
    ): GigAgreementBreakdown {
        val safePrice = listing.price.coerceAtLeast(0L)
        val safeWeeks = draft.termWeeks.coerceIn(12, 156)
        val totalPeriods = when (draft.cadence) {
            GigPaymentCadence.WEEKLY -> safeWeeks
            GigPaymentCadence.BIWEEKLY -> (safeWeeks / 2).coerceAtLeast(1)
        }

        val totalScheduledUsd: Long
        val effectiveEquityPercent: Int
        if (draft.mode == GigAgreementMode.RENT_TO_OWN) {
            // Modest 6% annualized rent-to-own flexibility buffer (no bank interest / no credit check)
            val flexMultiplier = 1.0 + (0.06 * (safeWeeks / 52.0))
            totalScheduledUsd = (safePrice * flexMultiplier).roundToLong()
            effectiveEquityPercent = draft.buyoutEquityCreditPercent.coerceIn(40, 80)
        } else {
            totalScheduledUsd = safePrice
            effectiveEquityPercent = 100
        }

        val perPeriodUsd = if (safePrice == 0L) {
            0L
        } else {
            (totalScheduledUsd.toDouble() / totalPeriods).roundToLong().coerceAtLeast(1L)
        }
        val weeklyEquivalentUsd = when (draft.cadence) {
            GigPaymentCadence.WEEKLY -> perPeriodUsd
            GigPaymentCadence.BIWEEKLY -> (perPeriodUsd / 2.0).roundToLong()
        }

        val milestoneWeeks = listOf(12, 26, 52)
            .filter { it <= safeWeeks }
            .ifEmpty { listOf(safeWeeks) }
            .distinct()

        val milestones = milestoneWeeks.map { weeks ->
            val label = when (weeks) {
                12 -> "3 Months (12 wks)"
                26 -> "6 Months (26 wks)"
                52 -> "12 Months (52 wks)"
                else -> "$weeks Weeks"
            }
            val totalPaid = if (weeks == safeWeeks) {
                totalScheduledUsd
            } else {
                weeklyEquivalentUsd * weeks
            }
            val equityCredited = if (draft.mode == GigAgreementMode.PURCHASE_SPLIT) {
                totalPaid.coerceAtMost(safePrice)
            } else {
                (totalPaid * (effectiveEquityPercent / 100.0)).roundToLong().coerceAtMost(safePrice)
            }
            val remainingBuyout = (safePrice - equityCredited).coerceAtLeast(0L)
            GigBuyoutMilestone(
                label = label,
                weeksElapsed = weeks,
                totalPaidUsd = totalPaid,
                equityCreditedUsd = equityCredited,
                remainingBuyoutUsd = remainingBuyout
            )
        }

        val stateCode = JurisdictionRegistrationEngine.defaultDraftForListing(listing).stateCode
        val insuranceAdvisory = buildString {
            append("Driver must carry active $stateCode auto liability insurance with a ")
            if (draft.selectedPlatforms.contains(GigPlatformType.RIDESHARE)) {
                append("Rideshare (TNC Period 1–3) endorsement")
            } else {
                append("Courier / Delivery commercial endorsement")
            }
            append(" naming the vehicle owner as loss payee/additional insured until full buyout.")
        }

        return GigAgreementBreakdown(
            downPaymentUsd = 0L,
            mode = draft.mode,
            cadence = draft.cadence,
            termWeeks = safeWeeks,
            totalPeriods = totalPeriods,
            perPeriodPaymentUsd = perPeriodUsd,
            weeklyEquivalentUsd = weeklyEquivalentUsd,
            totalScheduledUsd = totalScheduledUsd,
            buyoutEquityCreditPercent = effectiveEquityPercent,
            platformQualifications = evaluatePlatformCompatibility(listing, referenceYear),
            milestones = milestones,
            insuranceAdvisory = insuranceAdvisory
        )
    }

    fun formatMileageCapLabel(weeklyMileageCap: Int): String =
        if (weeklyMileageCap <= 0) "Unlimited gig miles" else "${NumberFormat.getIntegerInstance(Locale.US).format(weeklyMileageCap)} mi/week"

    fun formatChatSummary(
        listing: CarListing,
        draft: GigAgreementDraft,
        breakdown: GigAgreementBreakdown
    ): String {
        val usd = NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 }
        val platforms = draft.selectedPlatforms.joinToString(", ") { it.label }
            .ifBlank { "Delivery & Courier" }
        val buyout6Mo = breakdown.milestones.firstOrNull { it.weeksElapsed == 26 } ?: breakdown.milestones.lastOrNull()
        return buildString {
            append("Hi ${listing.sellerName}! I'd like to propose a $0-down third-party gig driver plan for your ${listing.year} ${listing.title}: ")
            append("${breakdown.mode.label} · ${usd.format(breakdown.perPeriodPaymentUsd)}/${breakdown.cadence.shortUnit} ")
            append("for ${breakdown.termWeeks} weeks ($0 deposit). ")
            append("Platforms: $platforms. Mileage: ${formatMileageCapLabel(draft.weeklyMileageCap)}. ")
            if (breakdown.mode == GigAgreementMode.RENT_TO_OWN && buyout6Mo != null) {
                append("Includes ${breakdown.buyoutEquityCreditPercent}% equity credit (est. buyout ${usd.format(buyout6Mo.remainingBuyoutUsd)} at ${buyout6Mo.weeksElapsed} wks). ")
            }
            if (draft.customDriverNote.isNotBlank()) {
                append("Driver note: ${draft.customDriverNote.trim()}")
            }
        }.take(950)
    }

    fun buildProposalDocument(
        listing: CarListing,
        buyerName: String,
        sellerName: String,
        draft: GigAgreementDraft,
        breakdown: GigAgreementBreakdown,
        nowMillis: Long = System.currentTimeMillis()
    ): GigProposalDocument {
        val cleanId = listing.id.filter { it.isLetterOrDigit() }.take(4).uppercase(Locale.US).ifEmpty { "GIG" }
        val suffix = (nowMillis % 100000L).toString().padStart(5, '0')
        val platformsLabel = draft.selectedPlatforms.joinToString(" · ") { it.label }
            .ifBlank { "Food Delivery · Package Courier" }
        val equityLabel = if (breakdown.mode == GigAgreementMode.RENT_TO_OWN) {
            "${breakdown.buyoutEquityCreditPercent}% of every payment credited toward buyout"
        } else {
            "100% principal credited per payment ($0 down direct split)"
        }
        return GigProposalDocument(
            proposalCode = "LLC-GIG-$cleanId-$suffix",
            vehicleTitle = "${listing.year} ${listing.title}".trim(),
            vehiclePriceUsd = listing.price,
            vin = listing.vin,
            city = listing.city,
            buyerName = buyerName.ifBlank { "First-Time Driver" },
            sellerName = sellerName.ifBlank { "Vehicle Owner" },
            platformsLabel = platformsLabel,
            modeLabel = breakdown.mode.label,
            cadenceLabel = breakdown.cadence.label,
            downPaymentUsd = 0L,
            perPeriodUsd = breakdown.perPeriodPaymentUsd,
            weeklyEquivalentUsd = breakdown.weeklyEquivalentUsd,
            termWeeks = breakdown.termWeeks,
            mileageCapLabel = formatMileageCapLabel(draft.weeklyMileageCap),
            equityCreditLabel = equityLabel,
            milestones = breakdown.milestones,
            insuranceAdvisory = breakdown.insuranceAdvisory,
            customNote = draft.customDriverNote.trim(),
            complianceDisclaimer = "Peer-to-peer written schedule proposal only. Local Lemon Car does not run credit checks, originate loans, connect bank accounts, or process payments."
        )
    }
}
