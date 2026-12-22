package com.example.data.model

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

enum class TitleServiceType(
    val key: String,
    val label: String,
    val shortLabel: String
) {
    FIRST_TIME(
        key = "FIRST_TIME",
        label = "First-Time Title & Registration",
        shortLabel = "First-Time"
    ),
    REPLACEMENT(
        key = "REPLACEMENT",
        label = "Replacement Title & Registration",
        shortLabel = "Replacement"
    )
}

enum class SecondaryTitleVestingMode(
    val key: String,
    val label: String,
    val shortLabel: String,
    val legalSummary: String
) {
    JOINT_CO_OWNER(
        key = "JOINT_CO_OWNER",
        label = "Joint Co-Owner (Equal Title Rights)",
        shortLabel = "Joint Co-Owner",
        legalSummary = "Both parties listed on title. Select 'OR' for right of survivorship or 'AND' requiring both signatures to sell or transfer."
    ),
    TOD_BENEFICIARY(
        key = "TOD_BENEFICIARY",
        label = "Transfer-on-Death (TOD) Beneficiary",
        shortLabel = "TOD Beneficiary",
        legalSummary = "Primary buyer maintains sole title and operation during lifetime; vehicle ownership transfers directly to named beneficiary upon death without probate."
    ),
    GUARDIAN_HOLD(
        key = "GUARDIAN_HOLD",
        label = "Guardian / Custody Hold (Minor or Dependent)",
        shortLabel = "Guardian Hold",
        legalSummary = "Vehicle titled with adult custodian or legal guardian holding legal fiduciary custody for the designated minor child until age of majority (18)."
    )
}

data class SecondaryTitleHolder(
    val enabled: Boolean = false,
    val fullName: String = "",
    val relationship: String = "Child / Minor",
    val isMinorOrChild: Boolean = false,
    val vestingMode: SecondaryTitleVestingMode = SecondaryTitleVestingMode.JOINT_CO_OWNER,
    val jointJoiner: String = "OR",
    val custodianName: String = "",
    val purposeNote: String = ""
) {
    val isValid: Boolean
        get() = enabled && fullName.trim().length >= 2

    val displaySummary: String
        get() = if (!enabled || fullName.trim().isEmpty()) {
            "None"
        } else {
            val relStr = relationship.trim().ifEmpty { "Family" }
            val minorTag = if (isMinorOrChild) " (Minor Child)" else ""
            val vestingTag = when (vestingMode) {
                SecondaryTitleVestingMode.JOINT_CO_OWNER -> "Joint Co-Owner ($jointJoiner)"
                SecondaryTitleVestingMode.TOD_BENEFICIARY -> "TOD Beneficiary"
                SecondaryTitleVestingMode.GUARDIAN_HOLD -> {
                    if (custodianName.isNotBlank()) "Guardian Hold (Cust.: ${custodianName.trim()})" else "Guardian Custody Hold"
                }
            }
            "${fullName.trim()} · $relStr$minorTag · $vestingTag"
        }
}

data class FamilyCoOwnerPreset(
    val id: String,
    val label: String,
    val holder: SecondaryTitleHolder,
    val isStarter: Boolean = false
)

data class TitleConfirmationBadge(
    val badgeLabel: String,
    val badgeSubtitle: String,
    val isSealed: Boolean,
    val vestingShortLabel: String
)

data class CityRule(
    val cityName: String,
    val countyName: String,
    val cityFeeUsd: Long,
    val cityTaxPercent: Double,
    val cityInspectionNote: String? = null
)

data class CountyFeeRule(
    val countyName: String,
    val stateCode: String,
    val countyFeeUsd: Long,
    val countyTaxPercent: Double,
    val emissionsOrInspectionRequired: Boolean,
    val inspectionRuleNote: String,
    val cities: List<CityRule>
)

data class StateRegistrationRule(
    val stateCode: String,
    val stateName: String,
    val dmvAgencyName: String,
    val baseRegistrationFeeUsd: Long,
    val firstTimeTitleFeeUsd: Long,
    val replacementTitleFeeUsd: Long,
    val replacementStickerFeeUsd: Long,
    val stateTaxPercent: Double,
    val tempPermitFeeUsd: Long,
    val tempPermitMaxDays: Int,
    val tempPermitRuleName: String,
    val tempPermitRequirements: String,
    val onlineNotarySupported: Boolean,
    val onlineNotaryFeeUsd: Long,
    val onlineNotaryRuleSummary: String,
    val counties: List<CountyFeeRule>
)

data class RegistrationPrepDraft(
    val listingId: String = "",
    val stateCode: String = "CA",
    val countyName: String = "San Francisco County",
    val cityName: String = "San Francisco",
    val titleServiceType: TitleServiceType = TitleServiceType.FIRST_TIME,
    val includeOnlineNotary: Boolean = false,
    val onlineNotaryNote: String = "",
    val includePrintableTransitPass: Boolean = true,
    val transitDurationDays: Int = 3,
    val secondaryHolder: SecondaryTitleHolder = SecondaryTitleHolder()
)

data class RegistrationFeeBreakdown(
    val stateRule: StateRegistrationRule,
    val countyRule: CountyFeeRule,
    val cityRule: CityRule,
    val titleServiceType: TitleServiceType,
    val stateRegistrationFeeUsd: Long,
    val titleOrReplacementFeeUsd: Long,
    val countyAndCityLocalFeeUsd: Long,
    val combinedTaxPercent: Double,
    val estimatedSalesTaxUsd: Long,
    val onlineNotaryFeeUsd: Long,
    val transitPermitFeeUsd: Long,
    val totalEstimatedClosingFeesUsd: Long,
    val validPermitDays: Int,
    val jurisdictionRuleSummary: String,
    val checklistItems: List<String>,
    val isJurisdictionValidated: Boolean,
    val secondaryHolder: SecondaryTitleHolder = SecondaryTitleHolder(),
    val secondaryHolderSummary: String? = null,
    val secondaryHolderAdvisory: String? = null,
    val statutoryProfile: StateStatutoryProfile = StatutoryTitlingCatalog.profileFor(stateRule.stateCode),
    val deepTierFlags: List<StatutoryFlag> = emptyList(),
    val odometerRuleSummary: String = statutoryProfile.odometerRuleNote
)

data class PrintableTransitPassDocument(
    val passCode: String,
    val vehicleTitle: String,
    val vin: String?,
    val buyerName: String,
    val sellerName: String,
    val stateName: String,
    val stateCode: String,
    val countyName: String,
    val cityName: String,
    val dmvAgencyName: String,
    val titleServiceLabel: String,
    val onlineNotaryEnabled: Boolean,
    val onlineNotarySummary: String,
    val validPermitDays: Int,
    val validWindowLabel: String,
    val permitRuleName: String,
    val permitRequirements: String,
    val inspectionRuleNote: String,
    val insuranceTierLabel: String,
    val insuranceLimitsLabel: String,
    val insuranceCertificateCode: String?,
    val estimatedClosingFeesUsd: Long,
    val issuedLabel: String,
    val expiresLabel: String,
    val secondaryHolderSummary: String? = null,
    val secondaryHolderVestingLabel: String? = null,
    val secondaryHolderAdvisoryNote: String? = null,
    val statutoryCitation: String = "",
    val transferDeadlineSummary: String = "",
    val notaryMandateLabel: String = "",
    val officialDmvUrl: String = ""
)

object JurisdictionRegistrationEngine {

    val SUPPORTED_STATES: List<StateRegistrationRule> = NationwideJurisdictionData.ALL_JURISDICTIONS

    fun stateRule(stateCode: String): StateRegistrationRule =
        SUPPORTED_STATES.firstOrNull { it.stateCode.equals(stateCode, ignoreCase = true) }
            ?: SUPPORTED_STATES.first()

    fun resolveCounty(stateRule: StateRegistrationRule, countyName: String): CountyFeeRule =
        stateRule.counties.firstOrNull { it.countyName.equals(countyName, ignoreCase = true) }
            ?: stateRule.counties.first()

    fun resolveCity(countyRule: CountyFeeRule, cityName: String): CityRule =
        countyRule.cities.firstOrNull { it.cityName.equals(cityName, ignoreCase = true) }
            ?: countyRule.cities.first()

    sealed interface ResolvedJurisdictionResult {
        data class Supported(
            val stateRule: StateRegistrationRule,
            val countyRule: CountyFeeRule,
            val cityRule: CityRule
        ) : ResolvedJurisdictionResult

        data class Incomplete(val reason: String) : ResolvedJurisdictionResult

        data class Unsupported(val reason: String) : ResolvedJurisdictionResult
    }

    /**
     * Resolves an exact State -> County -> City hierarchy against [SUPPORTED_STATES]
     * without substituting any default or listing fallback when input is missing or unsupported.
     */
    fun resolveExactJurisdiction(
        stateCode: String?,
        countyName: String?,
        cityName: String?
    ): ResolvedJurisdictionResult {
        val cleanState = stateCode?.trim().orEmpty()
        val cleanCounty = countyName?.trim().orEmpty()
        val cleanCity = cityName?.trim().orEmpty()

        val missing = buildList {
            if (cleanState.isEmpty()) add("state")
            if (cleanCounty.isEmpty()) add("county")
            if (cleanCity.isEmpty()) add("city")
        }
        if (missing.isNotEmpty()) {
            return ResolvedJurisdictionResult.Incomplete(
                "Select registration ${missing.joinToString(", ")}"
            )
        }

        val state = SUPPORTED_STATES.firstOrNull {
            it.stateCode.equals(cleanState, ignoreCase = true)
        } ?: return ResolvedJurisdictionResult.Unsupported(
            "Unsupported registration state: $cleanState"
        )

        val county = state.counties.firstOrNull {
            it.countyName.equals(cleanCounty, ignoreCase = true)
        } ?: return ResolvedJurisdictionResult.Unsupported(
            "Unsupported county \"$cleanCounty\" for ${state.stateCode}"
        )

        val city = county.cities.firstOrNull {
            it.cityName.equals(cleanCity, ignoreCase = true)
        } ?: return ResolvedJurisdictionResult.Unsupported(
            "Unsupported city \"$cleanCity\" in ${county.countyName}, ${state.stateCode}"
        )

        return ResolvedJurisdictionResult.Supported(
            stateRule = state,
            countyRule = county,
            cityRule = city
        )
    }

    fun defaultDraftForListing(listing: CarListing?): RegistrationPrepDraft {
        val rawCity = listing?.city?.trim().orEmpty()
        val listingId = listing?.id.orEmpty()

        for (state in SUPPORTED_STATES) {
            for (county in state.counties) {
                for (city in county.cities) {
                    if (rawCity.contains(city.cityName, ignoreCase = true)) {
                        return RegistrationPrepDraft(
                            listingId = listingId,
                            stateCode = state.stateCode,
                            countyName = county.countyName,
                            cityName = city.cityName,
                            transitDurationDays = 3.coerceAtMost(state.tempPermitMaxDays)
                        )
                    }
                }
                if (rawCity.contains(county.countyName.removeSuffix(" County").removeSuffix(" Parish"), ignoreCase = true)) {
                    val firstCity = county.cities.first()
                    return RegistrationPrepDraft(
                        listingId = listingId,
                        stateCode = state.stateCode,
                        countyName = county.countyName,
                        cityName = firstCity.cityName,
                        transitDurationDays = 3.coerceAtMost(state.tempPermitMaxDays)
                    )
                }
            }
            if (rawCity.endsWith(", ${state.stateCode}", ignoreCase = true) ||
                rawCity.contains(state.stateName, ignoreCase = true)
            ) {
                val firstCounty = state.counties.first()
                return RegistrationPrepDraft(
                    listingId = listingId,
                    stateCode = state.stateCode,
                    countyName = firstCounty.countyName,
                    cityName = firstCounty.cities.first().cityName,
                    transitDurationDays = 3.coerceAtMost(state.tempPermitMaxDays)
                )
            }
        }

        val fallback = SUPPORTED_STATES.first()
        val fallbackCounty = fallback.counties.first()
        return RegistrationPrepDraft(
            listingId = listingId,
            stateCode = fallback.stateCode,
            countyName = fallbackCounty.countyName,
            cityName = fallbackCounty.cities.first().cityName,
            transitDurationDays = 3
        )
    }

    fun minorOwnershipAdvisory(stateCode: String, holder: SecondaryTitleHolder): String? {
        if (!holder.enabled || !holder.isMinorOrChild) return null
        return when (stateCode.uppercase(Locale.US)) {
            "CA" -> "California DMV allows minor child on title with parent/guardian signature on REG 343; Transfer-on-Death (TOD) or joint 'OR' vesting recommended."
            "TX" -> "Texas DMV requires adult co-owner or custodian co-signature (Form 130-U) for minor title holders under 18."
            "LA" -> "Louisiana OMV requires notarized parent/guardian concurrence or Act of Donation for minor child title registration."
            "WA" -> "Washington DOL permits minor child title with parent/guardian co-signature on title application TD-420-001."
            "NY" -> "New York DMV requires parent/guardian consent (MV-82) for minor child title; joint custodian hold advised."
            else -> "Verify state DMV parental consent & minor title endorsement requirements prior to final title issuance."
        }
    }

    fun calculateBreakdown(
        vehiclePrice: Long,
        draft: RegistrationPrepDraft
    ): RegistrationFeeBreakdown {
        val safePrice = vehiclePrice.coerceAtLeast(0L)
        val stateRule = stateRule(draft.stateCode)
        val countyRule = resolveCounty(stateRule, draft.countyName)
        val cityRule = resolveCity(countyRule, draft.cityName)

        val stateRegFee = if (draft.titleServiceType == TitleServiceType.FIRST_TIME) {
            stateRule.baseRegistrationFeeUsd
        } else {
            stateRule.replacementStickerFeeUsd
        }

        val titleFee = if (draft.titleServiceType == TitleServiceType.FIRST_TIME) {
            stateRule.firstTimeTitleFeeUsd
        } else {
            stateRule.replacementTitleFeeUsd
        }

        val localFee = countyRule.countyFeeUsd + cityRule.cityFeeUsd
        val combinedTaxPercent = stateRule.stateTaxPercent + countyRule.countyTaxPercent + cityRule.cityTaxPercent
        val estimatedTax = if (draft.titleServiceType == TitleServiceType.FIRST_TIME) {
            (safePrice * (combinedTaxPercent / 100.0)).roundToLong().coerceAtLeast(0L)
        } else {
            0L // Replacement title & sticker for an already-owned/titled transfer does not re-assess full sales tax
        }

        val notaryFee = if (draft.includeOnlineNotary) stateRule.onlineNotaryFeeUsd else 0L
        val permitFee = if (draft.includePrintableTransitPass) stateRule.tempPermitFeeUsd else 0L
        val validDays = draft.transitDurationDays.coerceIn(1, stateRule.tempPermitMaxDays)

        val totalClosingFees = stateRegFee + titleFee + localFee + estimatedTax + notaryFee + permitFee

        val secHolder = draft.secondaryHolder
        val secSummary = if (secHolder.isValid) secHolder.displaySummary else null
        val secAdvisory = minorOwnershipAdvisory(draft.stateCode, secHolder)

        val statutoryProfile = StatutoryTitlingCatalog.profileFor(stateRule.stateCode)
        val deepFlags = StatutoryTitlingCatalog.buildDeepTierFlags(stateRule, countyRule, statutoryProfile)

        val checklist = buildList {
            add("${stateRule.dmvAgencyName} (${statutoryProfile.statutoryCodeCitation}) · ${draft.titleServiceType.label}: ${usd(titleFee)} title + ${usd(stateRegFee)} reg/sticker")
            add("Filing Deadline: ${statutoryProfile.deadlineWindowSummary()} — ${statutoryProfile.latePenaltySummary}")
            add("Required Forms: ${statutoryProfile.titleApplicationFormId} · ${statutoryProfile.vinInspectionFormId} · ${statutoryProfile.billOfSaleOrReleaseFormId}")
            add("${countyRule.countyName} & ${cityRule.cityName}: ${usd(localFee)} local county/city fee (${formatPct(combinedTaxPercent)} tax rate)")
            add(countyRule.inspectionRuleNote)
            add("Notarization Rule: ${statutoryProfile.notarizationMandate.detailSummary}")
            if (draft.includeOnlineNotary) {
                add("Verified Online Notary (RON): ${stateRule.onlineNotaryRuleSummary}")
            }
            if (draft.includePrintableTransitPass) {
                add("${stateRule.tempPermitRuleName} (up to $validDays of ${stateRule.tempPermitMaxDays} max days): ${stateRule.tempPermitRequirements}")
            }
            add(statutoryProfile.odometerRuleNote)
            if (secHolder.isValid) {
                add("Secondary Title Holder ($0 Free Local): ${secHolder.displaySummary}")
                if (secAdvisory != null) {
                    add("Minor / Family Title Rule (${stateRule.stateCode}): $secAdvisory")
                }
            }
        }

        val ruleSummary = "${cityRule.cityName}, ${countyRule.countyName}, ${stateRule.stateCode} · ${statutoryProfile.buyerTransferDeadlineDays}d filing · Validated up to ${stateRule.tempPermitMaxDays}-day transit"

        return RegistrationFeeBreakdown(
            stateRule = stateRule,
            countyRule = countyRule,
            cityRule = cityRule,
            titleServiceType = draft.titleServiceType,
            stateRegistrationFeeUsd = stateRegFee,
            titleOrReplacementFeeUsd = titleFee,
            countyAndCityLocalFeeUsd = localFee,
            combinedTaxPercent = combinedTaxPercent,
            estimatedSalesTaxUsd = estimatedTax,
            onlineNotaryFeeUsd = notaryFee,
            transitPermitFeeUsd = permitFee,
            totalEstimatedClosingFeesUsd = totalClosingFees,
            validPermitDays = validDays,
            jurisdictionRuleSummary = ruleSummary,
            checklistItems = checklist,
            isJurisdictionValidated = true,
            secondaryHolder = secHolder,
            secondaryHolderSummary = secSummary,
            secondaryHolderAdvisory = secAdvisory,
            statutoryProfile = statutoryProfile,
            deepTierFlags = deepFlags,
            odometerRuleSummary = statutoryProfile.odometerRuleNote
        )
    }

    fun buildPrintableTransitDocument(
        listing: CarListing?,
        saleConfirmation: VehicleSaleConfirmation?,
        transitPass: TransitInsurancePass?,
        buyerName: String,
        sellerName: String,
        draft: RegistrationPrepDraft,
        breakdown: RegistrationFeeBreakdown,
        nowMillis: Long = System.currentTimeMillis()
    ): PrintableTransitPassDocument {
        val rawTitle = listing?.title
            ?: saleConfirmation?.listingTitle
            ?: transitPass?.listingTitle
            ?: "Vehicle"
        val year = listing?.year ?: saleConfirmation?.listingYear ?: transitPass?.listingYear ?: 0L
        val vehicleTitle = if (year > 0L && !rawTitle.startsWith(year.toString())) {
            "$year $rawTitle".trim()
        } else {
            rawTitle
        }
        val vin = listing?.vin ?: saleConfirmation?.listingVin ?: transitPass?.listingVin
        val idTag = (listing?.id ?: saleConfirmation?.listingId ?: "CAR")
            .filter { it.isLetterOrDigit() }
            .uppercase(Locale.US)
            .take(5)
            .ifEmpty { "CAR" }
        val suffix = (nowMillis.coerceAtLeast(0L) % 100_000L).toString().padStart(5, '0')
        val passCode = "LLC-REG-${breakdown.stateRule.stateCode}-$idTag-$suffix"

        val validDays = breakdown.validPermitDays
        val fmt = SimpleDateFormat("MMM d, yyyy h:mm a", Locale.US)
        val issuedDate = Date(nowMillis)
        val expiresDate = Date(nowMillis + validDays * 86_400_000L)

        val insTierLabel = when {
            transitPass != null -> "${transitPass.durationEnum().label} · ${transitPass.tierEnum().label}"
            else -> "Buyer Active Auto Policy / Transit Pass Card"
        }
        val insLimitsLabel = transitPass?.liabilityLimitLabel
            ?: "Verify ${breakdown.stateRule.stateCode} minimum auto liability coverage prior to driving"

        return PrintableTransitPassDocument(
            passCode = passCode,
            vehicleTitle = vehicleTitle,
            vin = vin?.takeIf { it.isNotBlank() },
            buyerName = buyerName.ifBlank { "Buyer" },
            sellerName = sellerName.ifBlank { "Seller" },
            stateName = breakdown.stateRule.stateName,
            stateCode = breakdown.stateRule.stateCode,
            countyName = breakdown.countyRule.countyName,
            cityName = breakdown.cityRule.cityName,
            dmvAgencyName = breakdown.stateRule.dmvAgencyName,
            titleServiceLabel = breakdown.titleServiceType.label,
            onlineNotaryEnabled = draft.includeOnlineNotary,
            onlineNotarySummary = if (draft.includeOnlineNotary) {
                val noteSuffix = draft.onlineNotaryNote.trim().takeIf { it.isNotEmpty() }?.let { " ($it)" } ?: ""
                "Verified Online Notary (RON) Selected$noteSuffix"
            } else {
                "In-Person Signing / Standard DMV Title Execution"
            },
            validPermitDays = validDays,
            validWindowLabel = "$validDays-Day Validated Window (${breakdown.stateRule.stateCode} Max: ${breakdown.stateRule.tempPermitMaxDays}d)",
            permitRuleName = breakdown.stateRule.tempPermitRuleName,
            permitRequirements = breakdown.stateRule.tempPermitRequirements,
            inspectionRuleNote = breakdown.countyRule.inspectionRuleNote,
            insuranceTierLabel = insTierLabel,
            insuranceLimitsLabel = insLimitsLabel,
            insuranceCertificateCode = transitPass?.certificateCode,
            estimatedClosingFeesUsd = breakdown.totalEstimatedClosingFeesUsd,
            issuedLabel = fmt.format(issuedDate),
            expiresLabel = fmt.format(expiresDate),
            secondaryHolderSummary = breakdown.secondaryHolderSummary,
            secondaryHolderVestingLabel = if (draft.secondaryHolder.isValid) draft.secondaryHolder.vestingMode.shortLabel else null,
            secondaryHolderAdvisoryNote = breakdown.secondaryHolderAdvisory,
            statutoryCitation = breakdown.statutoryProfile.statutoryCodeCitation,
            transferDeadlineSummary = breakdown.statutoryProfile.deadlineWindowSummary(),
            notaryMandateLabel = breakdown.statutoryProfile.notarizationMandate.badgeLabel,
            officialDmvUrl = breakdown.statutoryProfile.officialDmvUrl
        )
    }

    fun formatChatSummary(
        vehicleTitle: String,
        draft: RegistrationPrepDraft,
        breakdown: RegistrationFeeBreakdown
    ): String {
        val notaryText = if (draft.includeOnlineNotary) {
            "Verified Online Notary (${usd(breakdown.onlineNotaryFeeUsd)})"
        } else {
            "In-person signing"
        }
        val permitText = if (draft.includePrintableTransitPass) {
            "${breakdown.validPermitDays}-day Private Transit Pass & Insurance Card (${breakdown.stateRule.tempPermitRuleName})"
        } else {
            "No temp permit needed"
        }
        val secText = if (draft.secondaryHolder.isValid) {
            " · Secondary Title Holder: ${draft.secondaryHolder.displaySummary}"
        } else ""
        return "Pre-Signing Registration Prep for $vehicleTitle: ${breakdown.cityRule.cityName}, ${breakdown.countyRule.countyName}, ${breakdown.stateRule.stateCode} · ${breakdown.titleServiceType.label} · Est. Reg/Tax/Fees ${usd(breakdown.totalEstimatedClosingFeesUsd)} · Title Transfer: $notaryText · Transit: $permitText$secText."
            .take(500)
    }

    private fun usd(amount: Long): String =
        NumberFormat.getCurrencyInstance(Locale.US).apply {
            maximumFractionDigits = 0
        }.format(amount)

    private fun formatPct(value: Double): String =
        String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.') + "%"
}
