package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale

enum class TitleComplianceTier(
    val key: String,
    val label: String,
    val shortLabel: String
) {
    MSO_FEDERAL("MSO_FEDERAL", "MSO / VIN Verification", "MSO / FEDERAL"),
    STATE("STATE", "State Law", "STATE"),
    COUNTY("COUNTY", "County Rules", "COUNTY"),
    CITY("CITY", "City Guidelines", "CITY")
}

enum class TitleReadinessStatus(
    val key: String,
    val label: String
) {
    DRAFT("DRAFT", "Action Needed"),
    IN_PROGRESS("IN_PROGRESS", "In Progress"),
    VERIFIED_READY("VERIFIED_READY", "Verified Ready");

    companion object {
        fun fromKey(raw: String?): TitleReadinessStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: DRAFT
    }
}

data class SellerLegalRequirement(
    val id: String,
    val tier: TitleComplianceTier,
    val title: String,
    val formOrCodeRef: String,
    val guidance: String,
    val estimatedFeeUsd: Long = 0L,
    val cautionNote: String? = null
)

@Keep
@IgnoreExtraProperties
data class SellerTitlePrep(
    @DocumentId val id: String = "",
    val prepId: String = "",
    val sellerId: String = "",
    val listingId: String? = null,
    val vehicleTitle: String = "",
    val vin: String? = null,
    val msoNumberHint: String? = null,
    val stateCode: String = "CA",
    val countyName: String = "San Francisco County",
    val cityName: String = "San Francisco",
    val completedItemIds: List<String> = emptyList(),
    val itemNotes: Map<String, String> = emptyMap(),
    val readinessStatus: String = TitleReadinessStatus.DRAFT.key,
    val verifiedCount: Int = 0,
    val totalCount: Int = 7,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectivePrepId(): String = prepId.ifBlank { id }

    fun statusEnum(): TitleReadinessStatus = TitleReadinessStatus.fromKey(readinessStatus)

    fun jurisdictionLabel(): String = "$cityName · $countyName · $stateCode"

    fun legacyJurisdictionLabel(): String = "$cityName, $countyName, $stateCode"
}

data class EvaluatedTitlePrepSummary(
    val stateRule: StateRegistrationRule,
    val countyRule: CountyFeeRule,
    val cityRule: CityRule,
    val requirements: List<SellerLegalRequirement>,
    val validCompletedIds: List<String>,
    val verifiedCount: Int,
    val totalCount: Int,
    val status: TitleReadinessStatus,
    val estimatedFirstTimeFeesUsd: Long,
    val combinedTaxPercent: Double,
    val tierProgress: Map<TitleComplianceTier, Pair<Int, Int>>,
    val feeBreakdown: List<Pair<String, Long>>,
    val statutoryProfile: StateStatutoryProfile = StatutoryTitlingCatalog.profileFor(stateRule.stateCode),
    val deepTierFlags: List<StatutoryFlag> = emptyList()
) {
    fun tierVerified(tier: TitleComplianceTier): Boolean =
        tierProgress[tier]?.let { (done, total) -> total > 0 && done == total } == true
}

object FirstTimeTitleComplianceEngine {

    private fun stateApplicationForm(stateCode: String): Triple<String, String, String?> =
        when (stateCode.uppercase(Locale.US)) {
            "AL" -> Triple(
                "AL DOR Form MVT 5-1",
                "Complete Alabama Application for Certificate of Title (MVT 5-1) with original MSO, dealer reassignment, and designated agent VIN inspection.",
                "Designated agent or physical VIN inspection required for initial Alabama title issuance."
            )
            "AK" -> Triple(
                "AK DMV Form 812",
                "Submit Alaska Application for Title & Registration (Form 812) with original MCO/MSO and physical VIN verification Form 811.",
                "Form 811 physical inspection required for first-time Alaska titling."
            )
            "AZ" -> Triple(
                "AZ ADOT Form 96-0236",
                "Complete Arizona Title and Registration Application (96-0236) with original MSO, odometer disclosure, and Level 1 physical inspection.",
                "Level 1 VIN inspection required for vehicles entering or never titled in Arizona."
            )
            "AR" -> Triple(
                "AR DFA Form 10-381",
                "Complete Arkansas Vehicle Registration & Title Application (Form 10-381) with manufacturer certificate of origin and personal property tax clearance.",
                "Proof of county personal property tax assessment required prior to registration."
            )
            "CA" -> Triple(
                "CA DMV REG 343 & REG 31",
                "Complete Application for Title or Registration (REG 343) with original MSO, seller/dealer reassignment, and Verification of Vehicle (REG 31) by DMV, CHP, or licensed verifier.",
                "Physical REG 31 VIN verification & smog certification required prior to initial California plates."
            )
            "CO" -> Triple(
                "CO DOR Form DR 2395 & DR 2698",
                "Submit Application for Title and/or Registration (DR 2395) with MSO and Verification of Vehicle Identification Number (DR 2698).",
                "Physical DR 2698 VIN inspection by certified peace officer or emissions station required."
            )
            "CT" -> Triple(
                "CT DMV Form H-13B",
                "Submit Application for Registration and Certificate of Title (H-13B) with original MSO and emissions inspection clearance.",
                "VIN and emissions verification at official inspection station required prior to plates."
            )
            "DE" -> Triple(
                "DE DMV Form MV-212",
                "Complete Delaware Application for Title and Registration (MV-212) with original MSO and state lane safety/emissions certification.",
                "Mandatory drive-through inspection lane passage at Delaware DMV facility."
            )
            "FL" -> Triple(
                "FL FLHSMV Form HSMV 82040 & 82042",
                "Submit Application for Certificate of Motor Vehicle Title (HSMV 82040) with original MSO, Florida insurance binder, and Vehicle Identification Number verification (HSMV 82042).",
                "Physical HSMV 82042 VIN verification by law enforcement officer, dealer, or notary required."
            )
            "GA" -> Triple(
                "GA DOR Form MV-1 & Form T-22B",
                "Complete Motor Vehicle Title/Tag Application (MV-1) with MSO and Title Ad Valorem Tax (TAVT) calculation.",
                "Form T-22B physical VIN inspection required for never-before-registered vehicles."
            )
            "HI" -> Triple(
                "HI County Form CS-L(MVR)1",
                "Submit Application for Registration and Title (CS-L(MVR)1) with original MSO, county weight tax certification, and safety inspection.",
                "Periodic Motor Vehicle Inspection (PMVI) safety sticker required before registration."
            )
            "ID" -> Triple(
                "ID ITD Form 3337 & 3403",
                "Submit Application for Certificate of Title (ITD 3337) with original MSO and physical VIN inspection certification (ITD 3403).",
                "Physical ITD 3403 VIN inspection by county assessor or officer required."
            )
            "IL" -> Triple(
                "IL SOS Form VSD 190",
                "Complete Application for Vehicle Transaction(s) (Form VSD 190) with original MSO, manufacturer invoice, and tax form RUT-50 / ST-556.",
                "Out-of-state/MSO transaction requires Form VSD 190 filing within 20 days."
            )
            "IN" -> Triple(
                "IN BMV State Form 205 & 39530",
                "Submit Indiana Application for Certificate of Title (State Form 205) with original MSO and physical inspection Form 39530.",
                "Physical VIN inspection Form 39530 by police officer or BMV branch required."
            )
            "IA" -> Triple(
                "IA DOT Form 411007",
                "Submit Application for Certificate of Title (Form 411007) with original MSO to county treasurer.",
                "Sheriff inspection required if imported or custom-manufactured."
            )
            "KS" -> Triple(
                "KS DOR Form TR-212a & MVE-1",
                "Submit Title and Registration Application (TR-212a) with original MSO and Kansas Highway Patrol Motor Vehicle Examination (MVE-1).",
                "KHP Form MVE-1 physical inspection mandatory for out-of-state/MSO titles."
            )
            "KY" -> Triple(
                "KY Form TC 96-182 (Notarized)",
                "Submit Application for Kentucky Certificate of Title or Registration (TC 96-182) with original MSO and Sheriff inspection.",
                "Notarized application and Sheriff physical inspection required by Kentucky statute."
            )
            "LA" -> Triple(
                "LA OMV Form DPSMV 1799 (Notarized)",
                "Complete Vehicle Application (DPSMV 1799) with original MCO/MSO, notarized Act of Sale / MSO assignment (La. R.S. 32:705), and physical VIN verification.",
                "Louisiana statute (La. R.S. 32:705) requires notarized Bill of Sale / MSO assignment signatures."
            )
            "ME" -> Triple(
                "ME BMV Form MVT-2",
                "Submit Application for Certificate of Title (MVT-2) with original MSO and proof of excise tax payment to town clerk.",
                "Municipal excise tax receipt must be presented before state BMV title issuance."
            )
            "MD" -> Triple(
                "MD MVA Form VR-005",
                "Submit Application for Certificate of Title (VR-005) with original MSO and Maryland Safety Inspection Certificate.",
                "Safety inspection certificate from licensed Maryland inspection station required."
            )
            "MA" -> Triple(
                "MA RMV Form RMV-1",
                "Submit Application for Title and Registration (RMV-1) with insurance company stamp, original MSO, and bill of sale.",
                "Insurance agent must physically or electronically stamp Form RMV-1 before registry filing."
            )
            "MI" -> Triple(
                "MI SOS Form TR-11L",
                "Submit Application for Michigan Title and Registration (TR-11L) with original MSO and proof of Michigan No-Fault insurance.",
                "Police inspection (Form TR-54) required if assembled or imported."
            )
            "MN" -> Triple(
                "MN DVS Form PS2000",
                "Submit Application to Title/Register a Motor Vehicle (PS2000) with original MSO and vehicle sales tax calculation.",
                "DVS inspection required for custom or non-conforming foreign MSO vehicles."
            )
            "MS" -> Triple(
                "MS DOR Form 78-002",
                "Submit Application for Title and Registration (Form 78-002) with original MSO and designated agent endorsement.",
                "Designated agent inspection required for initial Mississippi title."
            )
            "MO" -> Triple(
                "MO DOR Form DOR-108 (Notarized)",
                "Submit Application for Missouri Title and License (DOR-108) with original MSO, safety inspection, and personal property tax receipt.",
                "Notarized Form DOR-108 and state safety inspection required."
            )
            "MT" -> Triple(
                "MT MVD Form MV1 (Notarized)",
                "Submit Application for Certificate of Title (MV1) with original MSO, notarized bill of sale, and Stage 1 VIN inspection.",
                "Notarized title application and physical Stage 1 inspection required."
            )
            "NE" -> Triple(
                "NE DMV Form RV-707",
                "Submit Application for Certificate of Title (RV-707) with original MSO and County Sheriff inspection certificate.",
                "County Sheriff physical VIN verification required for first-time Nebraska titling."
            )
            "NV" -> Triple(
                "NV DMV Form VP 222 & VP 015",
                "Submit Application for Vehicle Registration (VP 222) with original MSO and DMV physical VIN inspection (VP 015).",
                "Physical VIN verification at DMV inspection station required."
            )
            "NH" -> Triple(
                "NH DMV Form TDMV 23",
                "Submit Application for Certificate of Title (TDMV 23) with original MSO and Town Clerk registration receipt.",
                "Town Clerk municipal permit fee must be paid prior to state DMV title filing."
            )
            "NJ" -> Triple(
                "NJ MVC Form OS/SS-UTA",
                "Submit Universal Title Application (OS/SS-UTA) with original MSO, dealer reassignment, and sales tax satisfaction.",
                "New Jersey MVC requires original MSO with continuous authorized assignments."
            )
            "NM" -> Triple(
                "NM MVD Form MVD-10002",
                "Submit Application for Title and Registration (MVD-10002) with original MSO and certified MVD VIN inspection.",
                "Physical VIN verification by certified MVD agent required."
            )
            "NY" -> Triple(
                "NY DMV MV-82 & DTF-802",
                "Submit Vehicle Registration/Title Application (MV-82), Statement of Transaction (DTF-802), original MSO/MCO, and factory invoice or proof of ownership.",
                "Statutory inspection due within 10 days of temporary registration issuance."
            )
            "NC" -> Triple(
                "NC DMV Form MVR-1 (Notarized)",
                "Submit Title and Registration Application (MVR-1) with notarized MSO assignment and Highway Use Tax (HUT) filing.",
                "North Carolina statute requires notarized seller assignment on MSO or title."
            )
            "ND" -> Triple(
                "ND DOT Form SFN 2872",
                "Submit Application for Certificate of Title & Registration (SFN 2872) with original MSO and 5% motor vehicle excise tax.",
                "Physical VIN verification required on out-of-state/foreign transfers."
            )
            "OH" -> Triple(
                "OH BMV Form BMV 3774 (Notarized)",
                "Submit Application for Certificate of Title to a Motor Vehicle (BMV 3774) with original MSO and BMV physical VIN inspection.",
                "Notarized application and BMV out-of-state physical inspection required."
            )
            "OK" -> Triple(
                "OK Form 701-6 (Notarized)",
                "Submit Application for Oklahoma Certificate of Title (Form 701-6) with original MSO and motor license agent VIN check.",
                "Notarized transfer and physical VIN inspection by tag agent required."
            )
            "OR" -> Triple(
                "OR DMV Form 735-226",
                "Submit Application for Title and Registration (Form 735-226) with original MSO and DEQ emissions certification if in test boundary.",
                "Physical VIN inspection by DMV or licensed dealer required for initial titling."
            )
            "PA" -> Triple(
                "PA PennDOT Form MV-1 (Notarized)",
                "Submit Application for Certificate of Title (MV-1) with original MSO through an authorized PennDOT issuing agent.",
                "PennDOT requires notarized Form MV-1 and state safety inspection within 10 days."
            )
            "RI" -> Triple(
                "RI DMV Form TR-1",
                "Submit Application for Registration and Certificate of Title (TR-1) with original MSO and local police VIN verification.",
                "Police department physical VIN verification required for out-of-state or MSO titling."
            )
            "SC" -> Triple(
                "SC SCDMV Form 400",
                "Submit Application for Certificate of Title/Registration (Form 400) with original MSO and Infrastructure Maintenance Fee (IMF).",
                "SC requires Form 400 and paid IMF ($500 cap) prior to registration."
            )
            "SD" -> Triple(
                "SD DOR Form MV-608",
                "Submit Application for Motor Vehicle Title and Registration (MV-608) with original MSO and 4% excise tax calculation.",
                "Physical VIN verification by law enforcement if requested by county treasurer."
            )
            "TN" -> Triple(
                "TN DOR Form RV-F1315201",
                "Submit Vehicle Title and Registration Application (RV-F1315201) with original MSO to County Clerk.",
                "County Clerk recording and wheel tax apply."
            )
            "TX" -> Triple(
                "TxDMV Form 130-U & VTR-68-A",
                "Complete Application for Texas Title and/or Registration (Form 130-U) with Manufacturer's Certificate of Origin (MCO/MSO) and law-enforcement/certified VIN inspection if imported or custom-built.",
                "County Tax Assessor-Collector requires wet-ink or verified MSO assignment & VTR-68-A if custom/import."
            )
            "UT" -> Triple(
                "UT DMV Form TC-656",
                "Submit Application for Utah Title (TC-656) with original MSO and safety/emissions inspection certificate.",
                "Emissions inspection required in urban counties (Salt Lake, Utah, Davis, Weber)."
            )
            "VT" -> Triple(
                "VT DMV Form TA-VD-119",
                "Submit Motor Vehicle Registration, Tax and Title Application (TA-VD-119) with original MSO and 6% purchase/use tax.",
                "Annual Vermont safety inspection required within 15 days of registration."
            )
            "VA" -> Triple(
                "VA DMV Form VSA 17A",
                "Submit Application for Certificate of Title and Registration (VSA 17A) with original MSO and Sales & Use Tax (SUT).",
                "Virginia state safety inspection sticker required before road operation."
            )
            "WA" -> Triple(
                "WA DOL Form TD-420-001",
                "Complete Vehicle Certificate of Ownership Application (TD-420-001) at a county licensing subagent with original MSO and Washington State Patrol VIN inspection if required.",
                "WSP VIN inspection applies to out-of-country, custom-built, or mismatched MSO builds."
            )
            "WV" -> Triple(
                "WV DMV Form DMV-1-TR",
                "Submit Application for Certificate of Title (DMV-1-TR) with original MSO and 6% sales tax calculation.",
                "Annual West Virginia safety inspection sticker required within 10 days."
            )
            "WI" -> Triple(
                "WI DOT Form MV1",
                "Submit Wisconsin Title & License Plate Application (MV1) with original MSO and county wheel tax calculation.",
                "Wisconsin emissions inspection applies in designated southeastern counties."
            )
            "WY" -> Triple(
                "WY Form MV-300 (Notarized)",
                "Submit Application for Certificate of Title (MV-300) with original MSO and physical VIN verification Form MV-301.",
                "Notarized bill of sale and law enforcement physical VIN verification required."
            )
            "DC" -> Triple(
                "DC DMV Certificate of Title & Reg App",
                "Submit DC DMV Certificate of Title and Registration Application with original MSO and DC Inspection Station pass slip.",
                "Mandatory vehicle inspection pass at DC DMV Inspection Station prior to titling."
            )
            else -> Triple(
                "State Initial Title Application",
                "Complete your state DMV initial title and registration packet with the original Manufacturer's Statement of Origin.",
                null
            )
        }

    private fun cityGuidance(stateCode: String, cityRule: CityRule): String {
        val feePart = if (cityRule.cityFeeUsd > 0L) {
            "Includes \$${cityRule.cityFeeUsd} ${cityRule.cityName} municipal wheel/local registration fee"
        } else {
            "Verify ${cityRule.cityName} local municipal transit/registration surcharges"
        }
        val taxPart = if (cityRule.cityTaxPercent > 0.0) {
            " + ${String.format(Locale.US, "%.2f", cityRule.cityTaxPercent)}% city sales/use tax"
        } else {
            ""
        }
        val extra = when {
            cityRule.cityName.equals("New York", ignoreCase = true) ->
                ". Schedule NYC safety & OBD-II inspection within 10 days of first-time plates and register local residential parking if applicable."
            cityRule.cityName.equals("Seattle", ignoreCase = true) ->
                ". Includes Seattle Transportation Benefit District (TBD) fee and municipal street-use compliance."
            cityRule.cityName.equals("New Orleans", ignoreCase = true) ->
                ". Confirm City of New Orleans brake tag inspection sticker and municipal registration compliance."
            cityRule.cityName.equals("Chicago", ignoreCase = true) ->
                ". Purchase City of Chicago vehicle sticker within 30 days to avoid municipal wheel tax violations."
            cityRule.cityName.equals("Miami", ignoreCase = true) ->
                ". Confirm municipal parking permit and county transit surtax satisfaction."
            cityRule.cityName.equals("Philadelphia", ignoreCase = true) ->
                ". Annual Pennsylvania inspection within 10 days and municipal parking authority permit if street parking."
            cityRule.cityName.equals("Denver", ignoreCase = true) ->
                ". Air Care Colorado emissions inspection clearance required prior to municipal registration."
            cityRule.cityName.equals("Phoenix", ignoreCase = true) ->
                ". Maricopa County ADEQ emissions certificate and municipal air-quality surcharge apply."
            cityRule.cityName.equals("Atlanta", ignoreCase = true) ->
                ". Metro Atlanta Clean Air Force vehicle emissions compliance required."
            stateCode.equals("CA", ignoreCase = true) ->
                ". Verify municipal clean-air/transportation district surcharges and local street-sweeping/parking permit rules."
            else ->
                ". Confirm ${cityRule.cityName} local road-use, municipal tag, and neighborhood parking permit requirements."
        }
        return "$feePart$taxPart$extra"
    }

    fun buildRequirementsForJurisdiction(
        stateCode: String,
        countyName: String,
        cityName: String
    ): List<SellerLegalRequirement> {
        val stateRule = JurisdictionRegistrationEngine.stateRule(stateCode)
        val countyRule = JurisdictionRegistrationEngine.resolveCounty(stateRule, countyName)
        val cityRule = JurisdictionRegistrationEngine.resolveCity(countyRule, cityName)
        val (stateForm, stateGuidance, stateCaution) = stateApplicationForm(stateRule.stateCode)

        val notaryExtra = if (stateRule.onlineNotarySupported) {
            " ${stateRule.onlineNotaryRuleSummary}"
        } else {
            " Wet-ink signatures required on original MSO assignment."
        }

        return listOf(
            SellerLegalRequirement(
                id = "mso_original_chain",
                tier = TitleComplianceTier.MSO_FEDERAL,
                title = "Original MSO / MCO & Assignment Chain Verified",
                formOrCodeRef = "Original Manufacturer's Statement of Origin",
                guidance = "Confirm this vehicle has never been previously titled and that you hold the physical, un-defaced Manufacturer's Statement/Certificate of Origin with continuous endorsed reassignments.",
                cautionNote = "Strictly for new MSO/MCO or never-before-titled vehicles—excludes used title transfers or duplicate titles."
            ),
            SellerLegalRequirement(
                id = "vin_fmvss_safety_label",
                tier = TitleComplianceTier.MSO_FEDERAL,
                title = "Physical VIN & FMVSS Safety Compliance Label Match",
                formOrCodeRef = "49 CFR Part 567 · State VIN Inspection",
                guidance = "Verify the 17-character dashboard/door-jamb VIN matches the MSO exactly and the federal FMVSS / EPA emissions certification label is intact for initial U.S. road titling.",
                cautionNote = "Mismatched VINs or missing FMVSS labels block first-time state title issuance."
            ),
            SellerLegalRequirement(
                id = "federal_odometer_bill_of_sale",
                tier = TitleComplianceTier.MSO_FEDERAL,
                title = "Federal Odometer Disclosure & First-Time Bill of Sale",
                formOrCodeRef = "49 CFR Part 580 · Odometer & Transfer Packet",
                guidance = "Prepare accurate initial odometer disclosure reading on the MSO reassignment or state odometer form, plus a matching signed Bill of Sale."
            ),
            SellerLegalRequirement(
                id = "state_initial_title_filing",
                tier = TitleComplianceTier.STATE,
                title = "${stateRule.dmvAgencyName} First-Time Title & Reg Packet",
                formOrCodeRef = "$stateForm · \$${stateRule.firstTimeTitleFeeUsd} title + \$${stateRule.baseRegistrationFeeUsd} reg",
                guidance = "$stateGuidance$notaryExtra",
                estimatedFeeUsd = stateRule.firstTimeTitleFeeUsd + stateRule.baseRegistrationFeeUsd,
                cautionNote = stateCaution
            ),
            SellerLegalRequirement(
                id = "state_insurance_binder",
                tier = TitleComplianceTier.STATE,
                title = "${stateRule.stateCode} Minimum Liability Insurance Binder Ready",
                formOrCodeRef = "${stateRule.stateCode} Financial Responsibility Statute",
                guidance = "Ensure active state-minimum auto liability insurance referencing this VIN (or buyer binder at closing) is ready—${stateRule.dmvAgencyName} requires proof of coverage before issuing first-time registration & plates."
            ),
            SellerLegalRequirement(
                id = "county_inspection_and_tax",
                tier = TitleComplianceTier.COUNTY,
                title = "${countyRule.countyName} Inspection & County Excise/Tax Rules",
                formOrCodeRef = "${countyRule.countyName} · \$${countyRule.countyFeeUsd} fee (${String.format(Locale.US, "%.2f", countyRule.countyTaxPercent)}% county tax)",
                guidance = "${countyRule.inspectionRuleNote} Confirm county tax-assessor/clerk use-tax calculation and any county transit district fee before filing.",
                estimatedFeeUsd = countyRule.countyFeeUsd,
                cautionNote = countyRule.inspectionRuleNote
            ),
            SellerLegalRequirement(
                id = "city_municipal_guidelines",
                tier = TitleComplianceTier.CITY,
                title = "${cityRule.cityName} Municipal Fee & Local Compliance",
                formOrCodeRef = "${cityRule.cityName} City Code · \$${cityRule.cityFeeUsd} municipal fee",
                guidance = cityGuidance(stateRule.stateCode, cityRule),
                estimatedFeeUsd = cityRule.cityFeeUsd
            )
        )
    }

    fun evaluate(prep: SellerTitlePrep): EvaluatedTitlePrepSummary {
        val stateRule = JurisdictionRegistrationEngine.stateRule(prep.stateCode)
        val countyRule = JurisdictionRegistrationEngine.resolveCounty(stateRule, prep.countyName)
        val cityRule = JurisdictionRegistrationEngine.resolveCity(countyRule, prep.cityName)
        val requirements = buildRequirementsForJurisdiction(
            stateCode = stateRule.stateCode,
            countyName = countyRule.countyName,
            cityName = cityRule.cityName
        )
        val allowedIds = requirements.map { it.id }.toSet()
        val validCompleted = prep.completedItemIds.filter { it in allowedIds }.distinct()
        val verifiedCount = validCompleted.size
        val totalCount = requirements.size
        val status = when {
            totalCount > 0 && verifiedCount == totalCount -> TitleReadinessStatus.VERIFIED_READY
            verifiedCount > 0 -> TitleReadinessStatus.IN_PROGRESS
            else -> TitleReadinessStatus.DRAFT
        }
        val estimatedFees = stateRule.firstTimeTitleFeeUsd +
            stateRule.baseRegistrationFeeUsd +
            countyRule.countyFeeUsd +
            cityRule.cityFeeUsd
        val combinedTax = stateRule.stateTaxPercent + countyRule.countyTaxPercent + cityRule.cityTaxPercent
        val tierProgress = TitleComplianceTier.entries.associateWith { tier ->
            val itemsForTier = requirements.filter { it.tier == tier }
            val doneForTier = itemsForTier.count { it.id in validCompleted }
            doneForTier to itemsForTier.size
        }
        val feeBreakdown = listOf(
            "Initial Title Fee (${stateRule.stateCode})" to stateRule.firstTimeTitleFeeUsd,
            "Base Registration (${stateRule.stateCode})" to stateRule.baseRegistrationFeeUsd,
            countyRule.countyName to countyRule.countyFeeUsd,
            cityRule.cityName to cityRule.cityFeeUsd
        ).filter { it.second > 0L }

        val statutoryProfile = StatutoryTitlingCatalog.profileFor(stateRule.stateCode)
        val deepFlags = StatutoryTitlingCatalog.buildDeepTierFlags(stateRule, countyRule, statutoryProfile)

        return EvaluatedTitlePrepSummary(
            stateRule = stateRule,
            countyRule = countyRule,
            cityRule = cityRule,
            requirements = requirements,
            validCompletedIds = validCompleted,
            verifiedCount = verifiedCount,
            totalCount = totalCount,
            status = status,
            estimatedFirstTimeFeesUsd = estimatedFees,
            combinedTaxPercent = combinedTax,
            tierProgress = tierProgress,
            feeBreakdown = feeBreakdown,
            statutoryProfile = statutoryProfile,
            deepTierFlags = deepFlags
        )
    }

    fun normalizePrep(prep: SellerTitlePrep): SellerTitlePrep {
        val evaluated = evaluate(prep)
        val allowedIds = evaluated.requirements.map { it.id }.toSet()
        val sanitizedNotes = prep.itemNotes.entries
            .filter { (key, value) ->
                (key in allowedIds || key.length in 1..64) && value.trim().isNotEmpty()
            }
            .take(20)
            .associate { (key, value) -> key.take(64) to value.trim().take(250) }
        val resolvedPrepId = prep.effectivePrepId()
        return prep.copy(
            prepId = resolvedPrepId,
            stateCode = evaluated.stateRule.stateCode,
            countyName = evaluated.countyRule.countyName,
            cityName = evaluated.cityRule.cityName,
            completedItemIds = evaluated.validCompletedIds,
            itemNotes = sanitizedNotes,
            verifiedCount = evaluated.verifiedCount,
            totalCount = evaluated.totalCount,
            readinessStatus = evaluated.status.key
        )
    }

    fun changeState(prep: SellerTitlePrep, newStateCode: String): SellerTitlePrep {
        val stateRule = JurisdictionRegistrationEngine.stateRule(newStateCode)
        val defaultCounty = stateRule.counties.first()
        val defaultCity = defaultCounty.cities.first()
        return normalizePrep(
            prep.copy(
                stateCode = stateRule.stateCode,
                countyName = defaultCounty.countyName,
                cityName = defaultCity.cityName
            )
        )
    }

    fun changeCounty(prep: SellerTitlePrep, newCountyName: String): SellerTitlePrep {
        val stateRule = JurisdictionRegistrationEngine.stateRule(prep.stateCode)
        val countyRule = JurisdictionRegistrationEngine.resolveCounty(stateRule, newCountyName)
        val defaultCity = countyRule.cities.first()
        return normalizePrep(
            prep.copy(
                stateCode = stateRule.stateCode,
                countyName = countyRule.countyName,
                cityName = defaultCity.cityName
            )
        )
    }

    fun changeCity(prep: SellerTitlePrep, newCityName: String): SellerTitlePrep {
        val stateRule = JurisdictionRegistrationEngine.stateRule(prep.stateCode)
        val countyRule = JurisdictionRegistrationEngine.resolveCounty(stateRule, prep.countyName)
        val cityRule = JurisdictionRegistrationEngine.resolveCity(countyRule, newCityName)
        return normalizePrep(
            prep.copy(
                stateCode = stateRule.stateCode,
                countyName = countyRule.countyName,
                cityName = cityRule.cityName
            )
        )
    }

    fun createDefaultPrep(
        sellerId: String,
        cityLabel: String,
        listing: CarListing? = null
    ): SellerTitlePrep {
        val regDraft = if (listing != null) {
            JurisdictionRegistrationEngine.defaultDraftForListing(listing)
        } else {
            val dummy = CarListing(city = cityLabel)
            JurisdictionRegistrationEngine.defaultDraftForListing(dummy)
        }
        val defaultPrepId = listing?.id?.takeIf { it.isNotBlank() }?.let { "prep_$it" } ?: ""
        val raw = SellerTitlePrep(
            id = defaultPrepId,
            prepId = defaultPrepId,
            sellerId = sellerId,
            listingId = listing?.id?.takeIf { it.isNotBlank() },
            vehicleTitle = listing?.title?.ifBlank { "First-Time MSO Vehicle" } ?: "First-Time MSO Vehicle",
            vin = listing?.vin,
            stateCode = regDraft.stateCode,
            countyName = regDraft.countyName,
            cityName = regDraft.cityName
        )
        return normalizePrep(raw)
    }
}
