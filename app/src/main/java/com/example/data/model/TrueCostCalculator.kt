package com.example.data.model

data class TrueCostAssumptions(
    val downPaymentPercent: Int = 10,
    val interestRatePercent: Double = 6.9,
    val loanTermMonths: Int = 60,
    val annualMiles: Long = 12_000L,
    val gasPricePerGallonUsd: Double = 3.50,
    val electricityPricePerKwhUsd: Double = 0.17,
    val monthlyInsuranceUsd: Long = 150L,
    val monthlyMaintenanceUsd: Long = 100L
)

data class TrueCostEstimate(
    val monthlyLoanPaymentUsd: Long,
    val monthlyFuelOrEnergyUsd: Long?,
    val monthlyInsuranceUsd: Long,
    val monthlyMaintenanceUsd: Long,
    val monthlyOwnershipCostUsd: Long?,
    val localTitleAndRegistrationFeesUsd: Long?,
    val firstYearCostUsd: Long?
)

object TrueCostCalculator {
    private const val KWH_PER_GALLON_EQUIVALENT = 33.7

    fun estimate(
        car: CarListing,
        assumptions: TrueCostAssumptions
    ): TrueCostEstimate {
        val safeAnnualMiles = assumptions.annualMiles.coerceIn(0L, 100_000L)
        val safeInsurance = assumptions.monthlyInsuranceUsd.coerceAtLeast(0L)
        val safeMaintenance = assumptions.monthlyMaintenanceUsd.coerceAtLeast(0L)
        val loan = LoanLeaseCalculator.calculate(
            vehiclePrice = car.price,
            mode = FinancingMode.LOAN,
            downPaymentPercent = assumptions.downPaymentPercent,
            interestRatePercent = assumptions.interestRatePercent,
            termMonths = assumptions.loanTermMonths
        )
        val monthlyFuel = estimateMonthlyEnergyCost(
            car = car,
            annualMiles = safeAnnualMiles,
            gasPricePerGallonUsd = assumptions.gasPricePerGallonUsd,
            electricityPricePerKwhUsd = assumptions.electricityPricePerKwhUsd
        )
        val monthlyOwnership = monthlyFuel?.let {
            loan.monthlyPayment + it + safeInsurance + safeMaintenance
        }
        val localFees = estimateLocalTitleAndRegistrationFees(car)
        val firstYearCost = if (monthlyFuel != null && localFees != null) {
            loan.downPaymentAmount +
                (loan.monthlyPayment + safeInsurance + safeMaintenance) * 12L +
                monthlyFuel * 12L +
                localFees
        } else {
            null
        }

        return TrueCostEstimate(
            monthlyLoanPaymentUsd = loan.monthlyPayment,
            monthlyFuelOrEnergyUsd = monthlyFuel,
            monthlyInsuranceUsd = safeInsurance,
            monthlyMaintenanceUsd = safeMaintenance,
            monthlyOwnershipCostUsd = monthlyOwnership,
            localTitleAndRegistrationFeesUsd = localFees,
            firstYearCostUsd = firstYearCost
        )
    }

    private fun estimateMonthlyEnergyCost(
        car: CarListing,
        annualMiles: Long,
        gasPricePerGallonUsd: Double,
        electricityPricePerKwhUsd: Double
    ): Long? {
        val efficiency = car.mpgCombined?.takeIf { it > 0L }?.toDouble() ?: return null
        val annualCost = if (car.fuelType.equals("Electric", ignoreCase = true)) {
            val safeElectricityRate = electricityPricePerKwhUsd.coerceIn(0.0, 10.0)
            annualMiles / efficiency * KWH_PER_GALLON_EQUIVALENT * safeElectricityRate
        } else {
            val safeGasPrice = gasPricePerGallonUsd.coerceIn(0.0, 100.0)
            annualMiles / efficiency * safeGasPrice
        }
        return kotlin.math.round(annualCost / 12.0).toLong().coerceAtLeast(0L)
    }

    private fun estimateLocalTitleAndRegistrationFees(car: CarListing): Long? {
        val locationParts = car.city.split(',').map(String::trim)
        if (locationParts.size < 2) return null
        val cityName = locationParts.dropLast(1).joinToString(", ")
        val stateCode = locationParts.last()
        val stateRule = JurisdictionRegistrationEngine.SUPPORTED_STATES
            .firstOrNull { it.stateCode.equals(stateCode, ignoreCase = true) }
            ?: return null
        val matchedCounty = stateRule.counties.firstNotNullOfOrNull { county ->
            county.cities.firstOrNull { it.cityName.equals(cityName, ignoreCase = true) }
                ?.let { county }
        } ?: return null

        return JurisdictionRegistrationEngine.calculateBreakdown(
            vehiclePrice = car.price,
            draft = RegistrationPrepDraft(
                listingId = car.id,
                stateCode = stateRule.stateCode,
                countyName = matchedCounty.countyName,
                cityName = cityName,
                includeOnlineNotary = false,
                includePrintableTransitPass = false
            )
        ).takeIf { it.isJurisdictionValidated }?.totalEstimatedClosingFeesUsd
    }
}
