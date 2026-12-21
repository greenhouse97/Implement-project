package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TransferType(
    val key: String,
    val label: String,
    val description: String
) {
    OUT_OF_STATE("OUT_OF_STATE", "Out-of-State Transfer", "For vehicles transferring titles from another US state"),
    IMPORTED("IMPORTED", "Imported Vehicle (EPA/DOT)", "For international or JDM imports requiring customs & federal release")
}

data class OutStateImportRequirement(
    val id: String,
    val tier: TitleComplianceTier,
    val title: String,
    val formOrCodeRef: String,
    val guidance: String,
    val estimatedFeeUsd: Long = 0L
)

data class ParsedTransferLocation(
    val stateCode: String,
    val countyName: String,
    val cityName: String
)

@Keep
@IgnoreExtraProperties
data class OutStateImportPrep(
    @DocumentId val id: String = "",
    val userId: String = "",
    val listingId: String? = null,
    val vehicleTitle: String = "",
    val vin: String? = null,
    val transferType: String = TransferType.OUT_OF_STATE.key,
    val sourceStateOrCountry: String = "TX",
    val stateCode: String = "CA",
    val countyName: String = "San Francisco County",
    val cityName: String = "San Francisco",
    val completedItemIds: List<String> = emptyList(),
    val verificationNote: String? = null,
    val vinInspected: Boolean = false,
    val emissionsOrEpaCleared: Boolean = false,
    val readinessStatus: String = TitleReadinessStatus.DRAFT.key,
    val verifiedCount: Int = 0,
    val totalCount: Int = 5,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun transferTypeEnum(): TransferType =
        TransferType.entries.firstOrNull { it.key.equals(transferType, ignoreCase = true) } ?: TransferType.OUT_OF_STATE

    fun statusEnum(): TitleReadinessStatus = TitleReadinessStatus.fromKey(readinessStatus)

    fun jurisdictionLabel(): String = "$cityName, $countyName, $stateCode"
}

object OutStateImportComplianceEngine {

    fun parseCityLabel(cityLabel: String): ParsedTransferLocation {
        val parts = cityLabel.split(",").map { it.trim() }
        val cityName = parts.getOrNull(0) ?: "San Francisco"
        val countyName = parts.getOrNull(1) ?: "San Francisco County"
        val stateCode = parts.getOrNull(2) ?: "CA"
        return ParsedTransferLocation(stateCode, countyName, cityName)
    }

    fun buildRequirements(
        transferType: TransferType,
        stateCode: String,
        countyName: String,
        cityName: String
    ): List<OutStateImportRequirement> {
        val stateRule = JurisdictionRegistrationEngine.stateRule(stateCode)
        val countyRule = JurisdictionRegistrationEngine.resolveCounty(stateRule, countyName)
        val cityRule = JurisdictionRegistrationEngine.resolveCity(countyRule, cityName)
        val statutory = StatutoryTitlingCatalog.profileFor(stateRule.stateCode)

        if (transferType == TransferType.OUT_OF_STATE) {
            val vinRef = "${stateRule.stateCode} ${statutory.vinInspectionFormId} (${statutory.statutoryCodeCitation})"
            val emissionsTitle = when (statutory.emissionsScope) {
                EmissionsScope.STATEWIDE -> "Statewide Emissions & Safety Check"
                EmissionsScope.SELECT_COUNTIES -> if (countyRule.emissionsOrInspectionRequired) {
                    "$countyName Emissions / Smog Check"
                } else {
                    "Emissions / Safety Exemption Check"
                }
                EmissionsScope.NONE -> when (statutory.safetyInspectionCadence) {
                    SafetyInspectionCadence.ANNUAL, SafetyInspectionCadence.BIENNIAL -> "${stateRule.stateName} Safety Inspection"
                    else -> "Inspection Exemption Verification"
                }
            }
            val emissionsFee = if (
                statutory.emissionsScope == EmissionsScope.STATEWIDE ||
                countyRule.emissionsOrInspectionRequired ||
                statutory.safetyInspectionCadence == SafetyInspectionCadence.ANNUAL ||
                statutory.safetyInspectionCadence == SafetyInspectionCadence.BIENNIAL
            ) 55L else 0L
            val notaryNote = if (statutory.requiresMandatoryNotary) {
                " ${statutory.notarizationMandate.detailSummary}"
            } else ""

            return listOf(
                OutStateImportRequirement(
                    id = "outstate_vin_inspection",
                    tier = TitleComplianceTier.MSO_FEDERAL,
                    title = if (statutory.vinInspectionRequiredOutOfState) {
                        "Mandatory Physical VIN & Odometer Check"
                    } else {
                        "VIN & Federal Odometer Verification"
                    },
                    formOrCodeRef = vinRef,
                    guidance = "Verify the 17-character dashboard/door-jamb VIN and federal odometer disclosure (49 CFR § 580.17: 20-year rule for MY 2011+)." +
                        if (statutory.vinInspectionRequiredOutOfState) " Physical verification is required for out-of-state titles entering ${stateRule.stateName}." else " Confirm VIN matches title assignment prior to filing.",
                    estimatedFeeUsd = if (statutory.vinInspectionRequiredOutOfState) 35L else 0L
                ),
                OutStateImportRequirement(
                    id = "outstate_title_surrender",
                    tier = TitleComplianceTier.STATE,
                    title = "Out-of-State Title Surrender (${statutory.buyerTransferDeadlineDays}d Window)",
                    formOrCodeRef = "${stateRule.stateName} ${statutory.titleApplicationFormId} · ${statutory.statutoryCodeCitation}",
                    guidance = "Endorse the original source-state title (with lien release if financed) and submit within ${statutory.buyerTransferDeadlineDays} days.${notaryNote} Late rule: ${statutory.latePenaltySummary}",
                    estimatedFeeUsd = stateRule.firstTimeTitleFeeUsd + stateRule.baseRegistrationFeeUsd
                ),
                OutStateImportRequirement(
                    id = "outstate_smog_emissions",
                    tier = TitleComplianceTier.STATE,
                    title = emissionsTitle,
                    formOrCodeRef = "${stateRule.dmvAgencyName} · ${statutory.safetyInspectionCadence.badgeLabel}",
                    guidance = statutory.inspectionSummaryNote,
                    estimatedFeeUsd = emissionsFee
                ),
                OutStateImportRequirement(
                    id = "outstate_county_use_tax",
                    tier = TitleComplianceTier.COUNTY,
                    title = "$countyName Use Tax & Document Filing",
                    formOrCodeRef = "${countyRule.countyName} (${stateRule.stateCode} ${statutory.billOfSaleOrReleaseFormId})",
                    guidance = "County office collects local use tax differential and filing fees based on purchase price (${stateRule.stateTaxPercent}% state + ${countyRule.countyTaxPercent}% county).",
                    estimatedFeeUsd = countyRule.countyFeeUsd
                ),
                OutStateImportRequirement(
                    id = "outstate_city_clearance",
                    tier = TitleComplianceTier.CITY,
                    title = "$cityName Local Transit & Parking Permit Clearance",
                    formOrCodeRef = "${cityRule.cityName} · ${stateRule.dmvAgencyName}",
                    guidance = "Verify city residential parking district rules, local wheel/transit tax, and registration requirements in $cityName.",
                    estimatedFeeUsd = cityRule.cityFeeUsd
                )
            )
        } else {
            return listOf(
                OutStateImportRequirement(
                    id = "import_epa_3520_1",
                    tier = TitleComplianceTier.MSO_FEDERAL,
                    title = "EPA Form 3520-1 Import Declaration",
                    formOrCodeRef = "US EPA Form 3520-1 (Clean Air Act)",
                    guidance = "Declare motor vehicle emissions conformity under EPA import regulations (vehicles 21+ years old are generally exempt from strict catalyst standards).",
                    estimatedFeeUsd = 100L
                ),
                OutStateImportRequirement(
                    id = "import_dot_hs_7",
                    tier = TitleComplianceTier.MSO_FEDERAL,
                    title = "DOT Form HS-7 Federal Motor Vehicle Safety",
                    formOrCodeRef = "NHTSA Form HS-7 / FMVSS & 49 CFR § 580.17",
                    guidance = "Declare compliance with FMVSS (or 25-year classic exemption / Registered Importer bond) and verify federal odometer disclosure for MY 2011+ imports.",
                    estimatedFeeUsd = 150L
                ),
                OutStateImportRequirement(
                    id = "import_customs_7501",
                    tier = TitleComplianceTier.STATE,
                    title = "US Customs Entry Form 7501 & Duty Clearance",
                    formOrCodeRef = "CBP Form 7501 · ${statutory.statutoryCodeCitation}",
                    guidance = "Provide official CBP entry summary showing paid customs duties (typically 2.5% passenger cars) and release stamp before applying with ${stateRule.dmvAgencyName}.",
                    estimatedFeeUsd = 200L
                ),
                OutStateImportRequirement(
                    id = "import_state_special_insp",
                    tier = TitleComplianceTier.COUNTY,
                    title = "$countyName Assigned VIN & Safety Inspection",
                    formOrCodeRef = "${stateRule.stateCode} ${statutory.vinInspectionFormId}",
                    guidance = "${statutory.inspectionSummaryNote} Imported vehicles lacking 17-char FMVSS labels require state patrol verification.",
                    estimatedFeeUsd = 125L
                ),
                OutStateImportRequirement(
                    id = "import_city_registration",
                    tier = TitleComplianceTier.CITY,
                    title = "$cityName Final Registration & Plate Issuance",
                    formOrCodeRef = "${statutory.titleApplicationFormId} · ${cityRule.cityName}",
                    guidance = "Complete ${stateRule.stateName} initial title filing within ${statutory.buyerTransferDeadlineDays} days and attach plates. ${statutory.latePenaltySummary}",
                    estimatedFeeUsd = stateRule.firstTimeTitleFeeUsd + stateRule.baseRegistrationFeeUsd + cityRule.cityFeeUsd
                )
            )
        }
    }

    fun createDefaultPrep(
        userId: String,
        transferType: TransferType,
        sourceStateOrCountry: String,
        cityLabel: String,
        vehicleTitle: String,
        vin: String? = null,
        listingId: String? = null
    ): OutStateImportPrep {
        val parsed = parseCityLabel(cityLabel)
        val reqs = buildRequirements(transferType, parsed.stateCode, parsed.countyName, parsed.cityName)
        return OutStateImportPrep(
            id = "outstate_${System.currentTimeMillis()}",
            userId = userId,
            listingId = listingId,
            vehicleTitle = vehicleTitle,
            vin = vin,
            transferType = transferType.key,
            sourceStateOrCountry = sourceStateOrCountry,
            stateCode = parsed.stateCode,
            countyName = parsed.countyName,
            cityName = parsed.cityName,
            completedItemIds = emptyList(),
            vinInspected = false,
            emissionsOrEpaCleared = false,
            readinessStatus = TitleReadinessStatus.DRAFT.key,
            verifiedCount = 0,
            totalCount = reqs.size
        )
    }

    fun normalizePrep(prep: OutStateImportPrep): OutStateImportPrep {
        val reqs = buildRequirements(prep.transferTypeEnum(), prep.stateCode, prep.countyName, prep.cityName)
        val validIds = reqs.map { it.id }
        val checked = prep.completedItemIds.filter { it in validIds }.distinct()
        val count = checked.size
        val total = reqs.size

        val status = when {
            count == total && prep.vinInspected && prep.emissionsOrEpaCleared -> TitleReadinessStatus.VERIFIED_READY.key
            count > 0 || prep.vinInspected || prep.emissionsOrEpaCleared -> TitleReadinessStatus.IN_PROGRESS.key
            else -> TitleReadinessStatus.DRAFT.key
        }

        return prep.copy(
            completedItemIds = checked,
            verifiedCount = count,
            totalCount = total,
            readinessStatus = status
        )
    }
}
