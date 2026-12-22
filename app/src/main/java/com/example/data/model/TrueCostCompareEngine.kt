package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Buyer-selected intended registration destination.
 * All three fields must match a supported State -> County -> City entry in
 * [JurisdictionRegistrationEngine.SUPPORTED_STATES] before fees or first-year
 * totals can be calculated.
 */
data class BuyerRegistrationLocation(
    val stateCode: String = "",
    val countyName: String = "",
    val cityName: String = ""
) {
    val isBlank: Boolean
        get() = stateCode.isBlank() && countyName.isBlank() && cityName.isBlank()

    val isCompleteText: Boolean
        get() = stateCode.isNotBlank() && countyName.isNotBlank() && cityName.isNotBlank()

    fun formattedLabel(): String =
        listOf(cityName.trim(), countyName.trim(), stateCode.trim().uppercase(Locale.US))
            .filter { it.isNotEmpty() }
            .joinToString(", ")

    fun resolveExact(): JurisdictionRegistrationEngine.ResolvedJurisdictionResult =
        JurisdictionRegistrationEngine.resolveExactJurisdiction(
            stateCode = stateCode,
            countyName = countyName,
            cityName = cityName
        )
}

/**
 * Firestore-serializable saved True-Cost Compare preferences stored on `/users/{uid}`.
 * Optional numeric/string fields omit nulls on write to align with `firestore.rules`.
 */
@Keep
@IgnoreExtraProperties
data class TrueCostAssumptionsRecord(
    val downPaymentUsd: Long = TrueCostAssumptions.DEFAULT_DOWN_PAYMENT_USD,
    val loanTermMonths: Long = TrueCostAssumptions.DEFAULT_LOAN_TERM_MONTHS.toLong(),
    val aprPercent: Double = TrueCostAssumptions.DEFAULT_APR_PERCENT,
    val annualMiles: Long = TrueCostAssumptions.DEFAULT_ANNUAL_MILES,
    val fuelPricePerGallon: Double? = TrueCostAssumptions.DEFAULT_FUEL_PRICE_PER_GALLON,
    val electricityPricePerKwh: Double? = TrueCostAssumptions.DEFAULT_ELECTRICITY_PRICE_PER_KWH,
    val monthlyInsuranceUsd: Double? = null,
    val monthlyMaintenanceUsd: Double? = null,
    val registrationStateCode: String? = null,
    val registrationCountyName: String? = null,
    val registrationCityName: String? = null,
    val savedAt: Timestamp? = null
) {
    fun toAssumptions(): TrueCostAssumptions = TrueCostAssumptions(
        downPaymentUsd = downPaymentUsd.coerceIn(0L, TrueCostAssumptions.MAX_DOWN_PAYMENT_USD),
        loanTermMonths = loanTermMonths.toInt().coerceIn(12, 84),
        aprPercent = aprPercent.takeIf { it.isFinite() }?.coerceIn(0.0, 25.0)
            ?: TrueCostAssumptions.DEFAULT_APR_PERCENT,
        annualMiles = annualMiles.coerceIn(0L, TrueCostAssumptions.MAX_ANNUAL_MILES),
        fuelPricePerGallon = fuelPricePerGallon?.takeIf { it.isFinite() && it in 0.0..TrueCostAssumptions.MAX_FUEL_PRICE_PER_GAL },
        electricityPricePerKwh = electricityPricePerKwh?.takeIf { it.isFinite() && it in 0.0..TrueCostAssumptions.MAX_KWH_PRICE },
        monthlyInsuranceUsd = monthlyInsuranceUsd?.takeIf { it.isFinite() && it in 0.0..TrueCostAssumptions.MAX_MONTHLY_BUDGET_USD },
        monthlyMaintenanceUsd = monthlyMaintenanceUsd?.takeIf { it.isFinite() && it in 0.0..TrueCostAssumptions.MAX_MONTHLY_BUDGET_USD },
        registrationLocation = BuyerRegistrationLocation(
            stateCode = registrationStateCode?.trim()?.uppercase(Locale.US).orEmpty(),
            countyName = registrationCountyName?.trim().orEmpty(),
            cityName = registrationCityName?.trim().orEmpty()
        )
    )
}

/**
 * Editable personal assumptions used by [TrueCostCompareEngine].
 *
 * Fields that depend on individual driver quotes or budgets ([monthlyInsuranceUsd],
 * [monthlyMaintenanceUsd]) and the buyer's destination ([registrationLocation])
 * intentionally default to blank / `null` so the app never invents quotes or
 * silently substitutes the listing's city.
 */
data class TrueCostAssumptions(
    val downPaymentUsd: Long = DEFAULT_DOWN_PAYMENT_USD,
    val loanTermMonths: Int = DEFAULT_LOAN_TERM_MONTHS,
    val aprPercent: Double = DEFAULT_APR_PERCENT,
    val annualMiles: Long = DEFAULT_ANNUAL_MILES,
    val fuelPricePerGallon: Double? = DEFAULT_FUEL_PRICE_PER_GALLON,
    val electricityPricePerKwh: Double? = DEFAULT_ELECTRICITY_PRICE_PER_KWH,
    val efficiencyOverrides: Map<String, Double> = emptyMap(),
    val monthlyInsuranceUsd: Double? = null,
    val monthlyMaintenanceUsd: Double? = null,
    val registrationLocation: BuyerRegistrationLocation = BuyerRegistrationLocation()
) {
    /**
     * Validates and builds a Firestore map strictly aligned with `firestore.rules`.
     * Per-listing [efficiencyOverrides] remain session-local and are intentionally omitted.
     */
    fun toFirestoreMap(): Map<String, Any> {
        val safeDown = downPaymentUsd.coerceIn(0L, MAX_DOWN_PAYMENT_USD)
        val safeTerm = loanTermMonths.coerceIn(12, 84).toLong()
        val safeApr = aprPercent.takeIf { it.isFinite() }?.coerceIn(0.0, 25.0) ?: DEFAULT_APR_PERCENT
        val safeMiles = annualMiles.coerceIn(0L, MAX_ANNUAL_MILES)
        val safeFuel = fuelPricePerGallon?.takeIf { it.isFinite() }?.coerceIn(0.0, MAX_FUEL_PRICE_PER_GAL)
        val safeKwh = electricityPricePerKwh?.takeIf { it.isFinite() }?.coerceIn(0.0, MAX_KWH_PRICE)
        val safeIns = monthlyInsuranceUsd?.takeIf { it.isFinite() }?.coerceIn(0.0, MAX_MONTHLY_BUDGET_USD)
        val safeMaint = monthlyMaintenanceUsd?.takeIf { it.isFinite() }?.coerceIn(0.0, MAX_MONTHLY_BUDGET_USD)

        val stateClean = registrationLocation.stateCode.trim().uppercase(Locale.US).takeIf { it.isNotEmpty() }
        val countyClean = registrationLocation.countyName.trim().take(80).takeIf { it.isNotEmpty() }
        val cityClean = registrationLocation.cityName.trim().take(80).takeIf { it.isNotEmpty() }

        return mapOf(
            "downPaymentUsd" to safeDown,
            "loanTermMonths" to safeTerm,
            "aprPercent" to safeApr,
            "annualMiles" to safeMiles,
            "fuelPricePerGallon" to safeFuel,
            "electricityPricePerKwh" to safeKwh,
            "monthlyInsuranceUsd" to safeIns,
            "monthlyMaintenanceUsd" to safeMaint,
            "registrationStateCode" to stateClean,
            "registrationCountyName" to countyClean,
            "registrationCityName" to cityClean,
            "savedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>
    }

    fun isSamePersistedValues(other: TrueCostAssumptions): Boolean =
        downPaymentUsd == other.downPaymentUsd &&
            loanTermMonths == other.loanTermMonths &&
            aprPercent == other.aprPercent &&
            annualMiles == other.annualMiles &&
            fuelPricePerGallon == other.fuelPricePerGallon &&
            electricityPricePerKwh == other.electricityPricePerKwh &&
            monthlyInsuranceUsd == other.monthlyInsuranceUsd &&
            monthlyMaintenanceUsd == other.monthlyMaintenanceUsd &&
            registrationLocation.stateCode.trim().equals(other.registrationLocation.stateCode.trim(), ignoreCase = true) &&
            registrationLocation.countyName.trim().equals(other.registrationLocation.countyName.trim(), ignoreCase = true) &&
            registrationLocation.cityName.trim().equals(other.registrationLocation.cityName.trim(), ignoreCase = true)

    companion object {
        const val DEFAULT_DOWN_PAYMENT_USD = 2_000L
        const val DEFAULT_LOAN_TERM_MONTHS = 60
        const val DEFAULT_APR_PERCENT = 6.9
        const val DEFAULT_ANNUAL_MILES = 12_000L
        const val DEFAULT_FUEL_PRICE_PER_GALLON = 3.65
        const val DEFAULT_ELECTRICITY_PRICE_PER_KWH = 0.16

        const val MAX_DOWN_PAYMENT_USD = 10_000_000L
        const val MAX_ANNUAL_MILES = 500_000L
        const val MAX_FUEL_PRICE_PER_GAL = 25.0
        const val MAX_KWH_PRICE = 5.0
        const val MAX_MONTHLY_BUDGET_USD = 10_000.0

        val LOAN_TERM_OPTIONS = listOf(36, 48, 60, 72, 84)

        fun defaults(): TrueCostAssumptions = TrueCostAssumptions()
    }
}

enum class TrueCostCategory(val label: String) {
    FINANCING("Financing"),
    FUEL_CHARGING("Fuel / Charging"),
    INSURANCE("Insurance"),
    MAINTENANCE("Maintenance"),
    TITLE_REGISTRATION("Title / Registration")
}

/**
 * Explicitly distinguishes buyer-entered assumptions from jurisdiction-derived fees
 * and listing-derived attributes so users know what drives each number.
 */
enum class TrueCostValueSource(val badgeLabel: String) {
    USER_ENTERED("User input"),
    LISTING_AND_USER("Listed + user input"),
    JURISDICTION_DERIVED("Jurisdiction estimate"),
    UNAVAILABLE("Unavailable")
}

data class TrueCostLineItem(
    val category: TrueCostCategory,
    val monthlyUsd: Long?,
    val firstYearUsd: Long?,
    val detailNote: String,
    val missingReason: String? = null,
    val sourceType: TrueCostValueSource = TrueCostValueSource.UNAVAILABLE
) {
    val isProvided: Boolean
        get() = monthlyUsd != null && firstYearUsd != null
}

data class TrueCostVehicleBreakdown(
    val listingId: String,
    val vehicleTitle: String,
    val vehiclePriceUsd: Long,
    val fuelType: String,
    val isElectric: Boolean,
    val effectiveEfficiency: Double?,
    val efficiencyUnit: String,
    val isEfficiencyUserOverride: Boolean,
    val downPaymentAppliedUsd: Long,
    val financedAmountUsd: Long,
    val stateCode: String?,
    val countyName: String?,
    val cityName: String?,
    val isTitleRegAvailable: Boolean,
    val locationStatusMessage: String?,
    val financing: TrueCostLineItem,
    val fuelOrCharging: TrueCostLineItem,
    val insurance: TrueCostLineItem,
    val maintenance: TrueCostLineItem,
    val titleAndRegistration: TrueCostLineItem,
    val estimatedMonthlyTotalUsd: Long,
    val estimatedFirstYearTotalUsd: Long?,
    val missingCategories: List<TrueCostCategory>
) {
    val allCategories: List<TrueCostLineItem>
        get() = listOf(financing, fuelOrCharging, insurance, maintenance, titleAndRegistration)

    val isFirstYearTotalAvailable: Boolean
        get() = estimatedFirstYearTotalUsd != null

    val isPartialEstimate: Boolean
        get() = missingCategories.isNotEmpty()
}

data class TrueCostComparisonSummary(
    val breakdowns: List<TrueCostVehicleBreakdown>,
    val lowestMonthlyListingId: String?,
    val lowestFirstYearListingId: String?,
    val comparableTotalsEnabled: Boolean,
    val locationResolved: Boolean,
    val locationStatusMessage: String?
)

/**
 * Deterministic ownership cost calculator that reuses [LoanLeaseCalculator]
 * and [JurisdictionRegistrationEngine] without duplicating existing formulas.
 *
 * Buyer destination location is strictly required for title, registration, and local
 * tax fees — the seller's listing city or any default city is never substituted.
 */
object TrueCostCompareEngine {
    const val MAX_COMPARE_LISTINGS = 3
    const val KWH_PER_MPGE = 33.7
    const val NOT_PROVIDED_LABEL = "Not provided"
    const val UNAVAILABLE_LABEL = "Unavailable"

    fun isElectricFuel(fuelType: String): Boolean =
        fuelType.equals("Electric", ignoreCase = true) ||
            fuelType.equals("EV", ignoreCase = true) ||
            fuelType.equals("BEV", ignoreCase = true)

    fun compare(
        listings: List<CarListing>,
        assumptions: TrueCostAssumptions = TrueCostAssumptions.defaults()
    ): TrueCostComparisonSummary {
        val capped = listings.take(MAX_COMPARE_LISTINGS)
        val breakdowns = capped.map { calculateVehicle(it, assumptions) }

        val locationResult = assumptions.registrationLocation.resolveExact()
        val locationResolved = locationResult is JurisdictionRegistrationEngine.ResolvedJurisdictionResult.Supported
        val locationMessage = when (locationResult) {
            is JurisdictionRegistrationEngine.ResolvedJurisdictionResult.Supported -> null
            is JurisdictionRegistrationEngine.ResolvedJurisdictionResult.Incomplete -> locationResult.reason
            is JurisdictionRegistrationEngine.ResolvedJurisdictionResult.Unsupported -> locationResult.reason
        }

        // Only highlight winners when all vehicles have a resolved buyer destination
        // and the exact same set of provided categories.
        val comparableTotals = breakdowns.size >= 2 &&
            breakdowns.all { it.isFirstYearTotalAvailable } &&
            breakdowns.map { it.missingCategories.toSet() }.distinct().size == 1 &&
            breakdowns.all { it.missingCategories.size < TrueCostCategory.entries.size }

        val lowestMonthlyId = if (comparableTotals) {
            val minMonthly = breakdowns.minOfOrNull { it.estimatedMonthlyTotalUsd }
            breakdowns.firstOrNull { it.estimatedMonthlyTotalUsd == minMonthly }?.listingId
        } else {
            null
        }

        val lowestFirstYearId = if (comparableTotals) {
            val minYear = breakdowns.mapNotNull { it.estimatedFirstYearTotalUsd }.minOrNull()
            breakdowns.firstOrNull { it.estimatedFirstYearTotalUsd == minYear }?.listingId
        } else {
            null
        }

        return TrueCostComparisonSummary(
            breakdowns = breakdowns,
            lowestMonthlyListingId = lowestMonthlyId,
            lowestFirstYearListingId = lowestFirstYearId,
            comparableTotalsEnabled = comparableTotals,
            locationResolved = locationResolved,
            locationStatusMessage = locationMessage
        )
    }

    fun calculateVehicle(
        listing: CarListing,
        assumptions: TrueCostAssumptions = TrueCostAssumptions.defaults()
    ): TrueCostVehicleBreakdown {
        val safePrice = listing.price.coerceAtLeast(0L)
        val safeDownPayment = assumptions.downPaymentUsd.coerceIn(0L, safePrice)
        val financedAmount = (safePrice - safeDownPayment).coerceAtLeast(0L)
        val isElectric = isElectricFuel(listing.fuelType)
        val efficiencyUnit = if (isElectric) "MPGe" else "MPG"

        // 1. Financing — reuse LoanLeaseCalculator directly with exact financed principal
        val financingItem = buildFinancingItem(
            financedAmount = financedAmount,
            downPaymentApplied = safeDownPayment,
            assumptions = assumptions
        )

        // 2. Fuel / Charging — never invent efficiency when missing
        val overrideEff = assumptions.efficiencyOverrides[listing.id]?.takeIf { it.isFinite() && it > 0.0 }
        val listingEff = listing.mpgCombined?.takeIf { it > 0L }?.toDouble()
        val effectiveEff = overrideEff ?: listingEff
        val isEffOverride = overrideEff != null

        val fuelItem = buildFuelOrChargingItem(
            isElectric = isElectric,
            efficiencyUnit = efficiencyUnit,
            effectiveEfficiency = effectiveEff,
            isUserOverride = isEffOverride,
            assumptions = assumptions
        )

        // 3. Insurance — strictly user-provided
        val insuranceItem = buildBudgetLineItem(
            category = TrueCostCategory.INSURANCE,
            monthlyInput = assumptions.monthlyInsuranceUsd,
            providedNote = "Your monthly quote/budget",
            missingNote = "Enter your insurance estimate"
        )

        // 4. Maintenance — strictly user-provided
        val maintenanceItem = buildBudgetLineItem(
            category = TrueCostCategory.MAINTENANCE,
            monthlyInput = assumptions.monthlyMaintenanceUsd,
            providedNote = "Your monthly upkeep budget",
            missingNote = "Enter your maintenance budget"
        )

        // 5. Title / Registration — strictly derived from buyer-selected destination
        val locationResult = assumptions.registrationLocation.resolveExact()
        val stateCode: String?
        val countyName: String?
        val cityName: String?
        val locationStatusMessage: String?
        val titleRegItem: TrueCostLineItem

        when (locationResult) {
            is JurisdictionRegistrationEngine.ResolvedJurisdictionResult.Supported -> {
                val draft = RegistrationPrepDraft(
                    listingId = listing.id,
                    stateCode = locationResult.stateRule.stateCode,
                    countyName = locationResult.countyRule.countyName,
                    cityName = locationResult.cityRule.cityName,
                    titleServiceType = TitleServiceType.FIRST_TIME,
                    includeOnlineNotary = false,
                    includePrintableTransitPass = false
                )
                val feeBreakdown = JurisdictionRegistrationEngine.calculateBreakdown(
                    vehiclePrice = safePrice,
                    draft = draft
                )
                val firstYearFees = feeBreakdown.totalEstimatedClosingFeesUsd.coerceAtLeast(0L)
                val monthlyFees = (firstYearFees / 12.0).roundToLong()
                val regAndTitleOnly = feeBreakdown.stateRegistrationFeeUsd +
                    feeBreakdown.titleOrReplacementFeeUsd +
                    feeBreakdown.countyAndCityLocalFeeUsd
                val taxPct = String.format(Locale.US, "%.2f", feeBreakdown.combinedTaxPercent)
                    .trimEnd('0').trimEnd('.')

                val note = buildString {
                    append("${feeBreakdown.cityRule.cityName}, ${feeBreakdown.stateRule.stateCode}")
                    append(" · Title/Reg $$regAndTitleOnly")
                    if (feeBreakdown.estimatedSalesTaxUsd > 0L) {
                        append(" + Tax $${feeBreakdown.estimatedSalesTaxUsd} ($taxPct%)")
                    }
                    append(" (1st-yr ÷ 12)")
                }

                stateCode = feeBreakdown.stateRule.stateCode
                countyName = feeBreakdown.countyRule.countyName
                cityName = feeBreakdown.cityRule.cityName
                locationStatusMessage = null
                titleRegItem = TrueCostLineItem(
                    category = TrueCostCategory.TITLE_REGISTRATION,
                    monthlyUsd = monthlyFees,
                    firstYearUsd = firstYearFees,
                    detailNote = note,
                    sourceType = TrueCostValueSource.JURISDICTION_DERIVED
                )
            }

            is JurisdictionRegistrationEngine.ResolvedJurisdictionResult.Incomplete -> {
                stateCode = null
                countyName = null
                cityName = null
                locationStatusMessage = locationResult.reason
                titleRegItem = TrueCostLineItem(
                    category = TrueCostCategory.TITLE_REGISTRATION,
                    monthlyUsd = null,
                    firstYearUsd = null,
                    detailNote = UNAVAILABLE_LABEL,
                    missingReason = locationResult.reason,
                    sourceType = TrueCostValueSource.UNAVAILABLE
                )
            }

            is JurisdictionRegistrationEngine.ResolvedJurisdictionResult.Unsupported -> {
                stateCode = null
                countyName = null
                cityName = null
                locationStatusMessage = locationResult.reason
                titleRegItem = TrueCostLineItem(
                    category = TrueCostCategory.TITLE_REGISTRATION,
                    monthlyUsd = null,
                    firstYearUsd = null,
                    detailNote = UNAVAILABLE_LABEL,
                    missingReason = locationResult.reason,
                    sourceType = TrueCostValueSource.UNAVAILABLE
                )
            }
        }

        val allItems = listOf(financingItem, fuelItem, insuranceItem, maintenanceItem, titleRegItem)
        val missingCategories = allItems.filterNot { it.isProvided }.map { it.category }

        val monthlyTotal = allItems.sumOf { it.monthlyUsd ?: 0L }
        val firstYearTotal: Long? = if (titleRegItem.isProvided) {
            allItems.sumOf { it.firstYearUsd ?: 0L }
        } else {
            null
        }

        return TrueCostVehicleBreakdown(
            listingId = listing.id,
            vehicleTitle = listing.title,
            vehiclePriceUsd = safePrice,
            fuelType = listing.fuelType,
            isElectric = isElectric,
            effectiveEfficiency = effectiveEff,
            efficiencyUnit = efficiencyUnit,
            isEfficiencyUserOverride = isEffOverride,
            downPaymentAppliedUsd = safeDownPayment,
            financedAmountUsd = financedAmount,
            stateCode = stateCode,
            countyName = countyName,
            cityName = cityName,
            isTitleRegAvailable = titleRegItem.isProvided,
            locationStatusMessage = locationStatusMessage,
            financing = financingItem,
            fuelOrCharging = fuelItem,
            insurance = insuranceItem,
            maintenance = maintenanceItem,
            titleAndRegistration = titleRegItem,
            estimatedMonthlyTotalUsd = monthlyTotal,
            estimatedFirstYearTotalUsd = firstYearTotal,
            missingCategories = missingCategories
        )
    }

    private fun buildFinancingItem(
        financedAmount: Long,
        downPaymentApplied: Long,
        assumptions: TrueCostAssumptions
    ): TrueCostLineItem {
        if (financedAmount <= 0L) {
            return TrueCostLineItem(
                category = TrueCostCategory.FINANCING,
                monthlyUsd = 0L,
                firstYearUsd = 0L,
                detailNote = "Paid in full ($0 financed · $$downPaymentApplied down)",
                sourceType = TrueCostValueSource.USER_ENTERED
            )
        }
        val rawTerm = assumptions.loanTermMonths
        if (rawTerm !in 1..84) {
            return TrueCostLineItem(
                category = TrueCostCategory.FINANCING,
                monthlyUsd = null,
                firstYearUsd = null,
                detailNote = NOT_PROVIDED_LABEL,
                missingReason = "Enter a valid loan term (12–84 mo)",
                sourceType = TrueCostValueSource.UNAVAILABLE
            )
        }
        val safeApr = assumptions.aprPercent.takeIf { it.isFinite() }?.coerceIn(0.0, 25.0) ?: 0.0
        val estimate = LoanLeaseCalculator.calculate(
            vehiclePrice = financedAmount,
            mode = FinancingMode.LOAN,
            downPaymentPercent = 0,
            interestRatePercent = safeApr,
            termMonths = rawTerm
        )
        val firstYearMonths = estimate.termMonths.coerceAtMost(12)
        val firstYearPayments = estimate.monthlyPayment * firstYearMonths
        val aprLabel = formatRate(estimate.interestRatePercent)

        return TrueCostLineItem(
            category = TrueCostCategory.FINANCING,
            monthlyUsd = estimate.monthlyPayment,
            firstYearUsd = firstYearPayments,
            detailNote = "${estimate.termMonths} mo · $aprLabel% APR · $$downPaymentApplied down",
            sourceType = TrueCostValueSource.USER_ENTERED
        )
    }

    private fun buildFuelOrChargingItem(
        isElectric: Boolean,
        efficiencyUnit: String,
        effectiveEfficiency: Double?,
        isUserOverride: Boolean,
        assumptions: TrueCostAssumptions
    ): TrueCostLineItem {
        val safeAnnualMiles = assumptions.annualMiles.coerceAtLeast(0L)
        if (safeAnnualMiles == 0L) {
            return TrueCostLineItem(
                category = TrueCostCategory.FUEL_CHARGING,
                monthlyUsd = 0L,
                firstYearUsd = 0L,
                detailNote = "0 mi/yr entered",
                sourceType = TrueCostValueSource.USER_ENTERED
            )
        }
        if (effectiveEfficiency == null || !effectiveEfficiency.isFinite() || effectiveEfficiency <= 0.0) {
            return TrueCostLineItem(
                category = TrueCostCategory.FUEL_CHARGING,
                monthlyUsd = null,
                firstYearUsd = null,
                detailNote = NOT_PROVIDED_LABEL,
                missingReason = "Enter $efficiencyUnit to estimate",
                sourceType = TrueCostValueSource.UNAVAILABLE
            )
        }
        val unitPrice = if (isElectric) assumptions.electricityPricePerKwh else assumptions.fuelPricePerGallon
        if (unitPrice == null || !unitPrice.isFinite() || unitPrice < 0.0) {
            val missingLabel = if (isElectric) "Enter $/kWh rate" else "Enter $/gal fuel price"
            return TrueCostLineItem(
                category = TrueCostCategory.FUEL_CHARGING,
                monthlyUsd = null,
                firstYearUsd = null,
                detailNote = NOT_PROVIDED_LABEL,
                missingReason = missingLabel,
                sourceType = TrueCostValueSource.UNAVAILABLE
            )
        }

        val firstYearDouble = if (isElectric) {
            // EPA conversion: 1 gallon gasoline equivalent = 33.7 kWh
            val annualKwh = safeAnnualMiles * (KWH_PER_MPGE / effectiveEfficiency)
            annualKwh * unitPrice
        } else {
            val annualGallons = safeAnnualMiles / effectiveEfficiency
            annualGallons * unitPrice
        }
        val firstYearUsd = firstYearDouble.roundToLong().coerceAtLeast(0L)
        val monthlyUsd = (firstYearDouble / 12.0).roundToLong().coerceAtLeast(0L)
        val effFormatted = formatEfficiency(effectiveEfficiency)
        val effSource = if (isUserOverride) "custom" else "listed"
        val priceFormatted = if (isElectric) {
            String.format(Locale.US, "$%.2f/kWh", unitPrice)
        } else {
            String.format(Locale.US, "$%.2f/gal", unitPrice)
        }
        val detailNote = if (isElectric) {
            "$effFormatted $efficiencyUnit ($effSource) · $priceFormatted ($KWH_PER_MPGE kWh/gal eq.)"
        } else {
            "$effFormatted $efficiencyUnit ($effSource) · $priceFormatted"
        }

        return TrueCostLineItem(
            category = TrueCostCategory.FUEL_CHARGING,
            monthlyUsd = monthlyUsd,
            firstYearUsd = firstYearUsd,
            detailNote = detailNote,
            sourceType = if (isUserOverride) TrueCostValueSource.USER_ENTERED else TrueCostValueSource.LISTING_AND_USER
        )
    }

    private fun buildBudgetLineItem(
        category: TrueCostCategory,
        monthlyInput: Double?,
        providedNote: String,
        missingNote: String
    ): TrueCostLineItem {
        val validMonthly = monthlyInput?.takeIf { it.isFinite() && it >= 0.0 }
            ?: return TrueCostLineItem(
                category = category,
                monthlyUsd = null,
                firstYearUsd = null,
                detailNote = NOT_PROVIDED_LABEL,
                missingReason = missingNote,
                sourceType = TrueCostValueSource.UNAVAILABLE
            )
        val monthlyUsd = validMonthly.roundToLong().coerceAtLeast(0L)
        val firstYearUsd = (validMonthly * 12.0).roundToLong().coerceAtLeast(0L)
        return TrueCostLineItem(
            category = category,
            monthlyUsd = monthlyUsd,
            firstYearUsd = firstYearUsd,
            detailNote = providedNote,
            sourceType = TrueCostValueSource.USER_ENTERED
        )
    }

    private fun formatRate(rate: Double): String =
        String.format(Locale.US, "%.2f", rate).trimEnd('0').trimEnd('.')

    private fun formatEfficiency(value: Double): String =
        if (value == value.roundToLong().toDouble()) {
            value.roundToLong().toString()
        } else {
            String.format(Locale.US, "%.1f", value)
        }
}
