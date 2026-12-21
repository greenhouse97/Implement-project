package com.example.data.model

import java.util.Locale

enum class NotarizationMandate(
    val key: String,
    val badgeLabel: String,
    val detailSummary: String
) {
    NONE(
        key = "NONE",
        badgeLabel = "No Notary Required",
        detailSummary = "Standard private-party title transfer does not require a notary public; wet-ink signatures and accurate odometer disclosure apply."
    ),
    SELLER_ONLY(
        key = "SELLER_ONLY",
        badgeLabel = "Notary: Seller Sign",
        detailSummary = "Mandatory notarization — seller MUST sign the title assignment in front of a notary public. Do not pre-sign before meeting the notary."
    ),
    BOTH_PARTIES(
        key = "BOTH_PARTIES",
        badgeLabel = "Notary: Both Parties",
        detailSummary = "Mandatory notarization — BOTH seller and buyer must sign title transfer paperwork before a commissioned notary or authorized agent. Do not pre-sign."
    ),
    SELLER_OR_TWO_WITNESSES(
        key = "SELLER_OR_TWO_WITNESSES",
        badgeLabel = "Notary or 2 Witnesses",
        detailSummary = "Seller signature must be notarized OR executed with two subscribing witnesses per state statute. Do not pre-sign the title."
    ),
    CONDITIONAL_ONLY(
        key = "CONDITIONAL_ONLY",
        badgeLabel = "Notary: Conditional",
        detailSummary = "Standard clean title transfers do not require notarization, but duplicate titles, bills of sale, gifts, or lien/heirship affidavits may require a notary."
    )
}

enum class SafetyInspectionCadence(
    val key: String,
    val badgeLabel: String
) {
    NONE("NONE", "Safety: None"),
    ANNUAL("ANNUAL", "Safety: Annual"),
    BIENNIAL("BIENNIAL", "Safety: Biennial"),
    OUT_OF_STATE_OR_SALVAGE_ONLY("OUT_OF_STATE_OR_SALVAGE_ONLY", "Safety: Import/Salvage"),
    PHASING_OUT("PHASING_OUT", "Safety: Phasing Out")
}

enum class EmissionsScope(
    val key: String,
    val badgeLabel: String
) {
    NONE("NONE", "Emissions: None"),
    STATEWIDE("STATEWIDE", "Emissions: Statewide"),
    SELECT_COUNTIES("SELECT_COUNTIES", "Emissions: Metro Counties")
}

enum class StatutoryFlagSeverity {
    POSITIVE,
    NEUTRAL,
    WARNING
}

data class StatutoryFlag(
    val id: String,
    val label: String,
    val severity: StatutoryFlagSeverity
)

data class FederalOdometerEvaluation(
    val modelYear: Int?,
    val disclosureRequired: Boolean,
    val exemptionYear: Int?,
    val citation: String = "49 CFR § 580.17",
    val summary: String
)

data class StateStatutoryProfile(
    val stateCode: String,
    val statutoryCodeCitation: String,
    val titleApplicationFormId: String,
    val vinInspectionFormId: String,
    val billOfSaleOrReleaseFormId: String,
    val officialDmvUrl: String,
    val buyerTransferDeadlineDays: Int,
    val sellerReleaseDeadlineDays: Int?,
    val latePenaltySummary: String,
    val notarizationMandate: NotarizationMandate,
    val vinInspectionRequiredOutOfState: Boolean,
    val safetyInspectionCadence: SafetyInspectionCadence,
    val emissionsScope: EmissionsScope,
    val inspectionSummaryNote: String,
    val odometerRuleNote: String = "49 CFR § 580.17: Model Year 2011+ vehicles require odometer disclosure for 20 years; 2010 and older are exempt.",
    val feeScheduleNote: String = "State base title and registration fees exclude county/city local taxes, specialty plates, and optional lien recording."
) {
    val requiresMandatoryNotary: Boolean
        get() = notarizationMandate == NotarizationMandate.SELLER_ONLY ||
            notarizationMandate == NotarizationMandate.BOTH_PARTIES ||
            notarizationMandate == NotarizationMandate.SELLER_OR_TWO_WITNESSES

    fun deadlineWindowSummary(): String {
        val sellerPart = sellerReleaseDeadlineDays?.let { " | Seller notice: $it days" }.orEmpty()
        return "Buyer filing: $buyerTransferDeadlineDays days$sellerPart"
    }

    fun isSafeOfficialUrl(): Boolean =
        officialDmvUrl.startsWith("https://", ignoreCase = true)
}

/**
 * Verified 2025/2026 statutory titling and registration profile catalog covering
 * all 50 U.S. states and the District of Columbia.
 */
object StatutoryTitlingCatalog {

    private fun p(
        code: String,
        citation: String,
        titleForm: String,
        vinForm: String,
        releaseForm: String,
        url: String,
        buyerDays: Int,
        sellerDays: Int?,
        penalty: String,
        notary: NotarizationMandate,
        vinOutOfState: Boolean,
        safety: SafetyInspectionCadence,
        emissions: EmissionsScope,
        inspectionNote: String,
        feeNote: String = "Base state title and registration fees exclude local county/city taxes, plates, and lien recording."
    ) = StateStatutoryProfile(
        stateCode = code,
        statutoryCodeCitation = citation,
        titleApplicationFormId = titleForm,
        vinInspectionFormId = vinForm,
        billOfSaleOrReleaseFormId = releaseForm,
        officialDmvUrl = url,
        buyerTransferDeadlineDays = buyerDays,
        sellerReleaseDeadlineDays = sellerDays,
        latePenaltySummary = penalty,
        notarizationMandate = notary,
        vinInspectionRequiredOutOfState = vinOutOfState,
        safetyInspectionCadence = safety,
        emissionsScope = emissions,
        inspectionSummaryNote = inspectionNote,
        feeScheduleNote = feeNote
    )

    val ALL_PROFILES: Map<String, StateStatutoryProfile> = listOf(
        p("AL", "Ala. Code § 32-8-44", "Form MVT 5-1", "Form MVT 5-10 (VIN Insp.)", "Bill of Sale (Optional)", "https://www.revenue.alabama.gov/division/motor-vehicle/", 20, null, "Penalty fees apply after 20 calendar days via county licensing office.", NotarizationMandate.NONE, true, SafetyInspectionCadence.NONE, EmissionsScope.NONE, "No periodic safety or emissions testing; physical VIN inspection required for out-of-state and first-time titles."),
        p("AK", "Alaska Stat. § 28.10.351", "Form 812 (Title & Reg.)", "Form 811 (VIN Verification)", "Form 808 (Notice of Transfer)", "https://dmv.alaska.gov/", 30, null, "$25 late penalty applies if transfer is filed after 30 days.", NotarizationMandate.CONDITIONAL_ONLY, true, SafetyInspectionCadence.NONE, EmissionsScope.NONE, "No statewide periodic safety or emissions inspections; Form 811 physical VIN check required for out-of-state titles."),
        p("AZ", "A.R.S. § 28-2058", "Form 96-0236 (Title & Reg.)", "Level I/II/III VIN Check", "Sold Notice (AZ MVD Now)", "https://azdot.gov/mvd", 15, 10, "$8 first month late, then $4 each additional month up to $100.", NotarizationMandate.NONE, true, SafetyInspectionCadence.NONE, EmissionsScope.SELECT_COUNTIES, "No periodic safety inspection; emissions testing required in Phoenix (Maricopa) and Tucson (Pima) metro areas."),
        p("AR", "Ark. Code Ann. § 27-14-903", "Form 10-381 (Vehicle Reg.)", "Police VIN Verification", "Bill of Sale / Odometer", "https://www.dfa.arkansas.gov/office/motor-vehicle/", 30, null, "$3 per 10 days late (plus tax penalty after 30 days, max $100).", NotarizationMandate.NONE, true, SafetyInspectionCadence.NONE, EmissionsScope.NONE, "No periodic safety or emissions inspections; VIN verification required for out-of-state/salvage titles."),
        p("CA", "Cal. Veh. Code § 5900–5902", "Form REG 343 / REG 227", "Form REG 31 (VIN Verif.)", "Form REG 138 (NRL)", "https://www.dmv.ca.gov/", 10, 5, "$15 late title transfer penalty after 30 days plus escalating registration/CHP fees.", NotarizationMandate.NONE, true, SafetyInspectionCadence.NONE, EmissionsScope.STATEWIDE, "Smog Check required statewide for most gas vehicles >4 model years old at transfer and biennially; REG 31 physical VIN check for out-of-state imports."),
        p("CO", "C.R.S. § 42-6-110", "Form DR 2395 (Title App.)", "Form DR 2698 (VIN Verif.)", "Form DR 2173 (Bill of Sale)", "https://dmv.colorado.gov/", 60, null, "$25/month late registration fee (capped at $100) after 60 days.", NotarizationMandate.NONE, true, SafetyInspectionCadence.NONE, EmissionsScope.SELECT_COUNTIES, "Emissions testing required in Denver Metro / Front Range counties; DR 2698 VIN inspection required for out-of-state titles."),
        p("CT", "Conn. Gen. Stat. § 14-179", "Form H-13B (Reg. & Title)", "VIN Verification Station", "Form Q-1 (Bill of Sale)", "https://portal.ct.gov/dmv", 60, null, "Operating unregistered or late registration incurs statutory DMV fees and penalties.", NotarizationMandate.NONE, true, SafetyInspectionCadence.OUT_OF_STATE_OR_SALVAGE_ONLY, EmissionsScope.STATEWIDE, "Statewide emissions testing every 2 years (exempt <4 model years); VIN verification required for out-of-state vehicles."),
        p("DE", "21 Del. C. § 2504", "Form MV212 (Title App.)", "DMV Lane VIN Check", "Form MV35 (Seller Notice)", "https://www.dmv.de.gov/", 30, 30, "$35 late title transfer fee assessed after 30 days from sale.", NotarizationMandate.NONE, true, SafetyInspectionCadence.BIENNIAL, EmissionsScope.STATEWIDE, "Biennial safety and emissions lane inspection combined at DE DMV facilities."),
        p("DC", "D.C. Code § 50-1501.02", "Form DMV-CTC-01", "DC DMV Inspection Station", "Bill of Sale / Odometer", "https://dmv.dc.gov/", 30, null, "Late transfer/registration penalties apply after 30 days of D.C. residency or purchase.", NotarizationMandate.NONE, true, SafetyInspectionCadence.BIENNIAL, EmissionsScope.STATEWIDE, "Biennial safety and emissions inspection required for passenger vehicles >4 model years old at D.C. DMV inspection station."),
        p("FL", "Fla. Stat. § 319.23", "Form HSMV 82040", "Form HSMV 82042 (VIN)", "Form HSMV 82050 (Notice)", "https://www.flhsmv.gov/", 30, 30, "$20 flat late title transfer fee if applied for more than 30 days after sale.", NotarizationMandate.NONE, true, SafetyInspectionCadence.NONE, EmissionsScope.NONE, "No periodic safety or emissions inspections; Form HSMV 82042 physical VIN & odometer verification required for out-of-state titles."),
        p("GA", "O.C.G.A. § 40-3-32", "Form MV-1 (Tag/Title App.)", "Form T-22B (VIN Insp.)", "Form T-7 (Bill of Sale)", "https://dor.georgia.gov/motor-vehicles", 30, null, "$10 title penalty plus 10% TAVT tax penalty (plus 1%/mo interest) after 30 days.", NotarizationMandate.NONE, true, SafetyInspectionCadence.NONE, EmissionsScope.SELECT_COUNTIES, "No periodic safety inspection; annual emissions test required in 13 metro Atlanta counties."),
        p("HI", "HRS § 286-52", "County Title Form (CS-L)", "County Police/DMV VIN", "Notice of Transfer Form", "https://www.honolulu.gov/csd/", 30, 10, "$50 late transfer fee assessed if buyer fails to transfer within 30 days.", NotarizationMandate.NONE, true, SafetyInspectionCadence.ANNUAL, EmissionsScope.NONE, "Annual state safety inspection required (vehicles >2 years old); no periodic emissions testing."),
        p("ID", "Idaho Code § 49-504", "Form ITD 3337 (Title App.)", "Form ITD 3403 (VIN Insp.)", "Form ITD 3738 (Bill of Sale)", "https://itd.idaho.gov/itddmv/", 30, 5, "$20 late title filing fee assessed after 30 days.", NotarizationMandate.CONDITIONAL_ONLY, true, SafetyInspectionCadence.NONE, EmissionsScope.NONE, "No statewide safety or emissions testing (Ada/Canyon repealed); ITD 3403 VIN inspection required for out-of-state titles."),
        p("IL", "625 ILCS 5/3-112", "Form VSD 190 (Title & Reg.)", "SOS VIN Verification", "Form VSD 703 (Seller Notice)", "https://www.ilsos.gov/", 20, null, "$20 late transfer penalty applies if submitted past 20 days of assignment.", NotarizationMandate.NONE, true, SafetyInspectionCadence.NONE, EmissionsScope.SELECT_COUNTIES, "No passenger safety inspection; biennial OBD-II emissions test required in Chicago and Metro-East (St. Louis) counties."),
        p("IN", "Ind. Code § 9-17-2-1", "Form 205 (Title App.)", "Form 39530 (VIN Check)", "Form 44237 (Bill of Sale)", "https://www.in.gov/bmv/", 45, null, "$30 administrative penalty for late title application past 45 days.", NotarizationMandate.NONE, true, SafetyInspectionCadence.NONE, EmissionsScope.SELECT_COUNTIES, "No safety inspection; emissions testing required only in Lake and Porter counties (NW Indiana)."),
        p("IA", "Iowa Code § 321.45", "Form 411007 (Title & Reg.)", "County Treasurer VIN", "Form 411107 (Notice)", "https://iowadot.gov/mvd", 30, null, "$5 late penalty plus 5% use-tax penalty after 30 days from sale.", NotarizationMandate.NONE, false, SafetyInspectionCadence.NONE, EmissionsScope.NONE, "No periodic safety or emissions inspections; county treasurer handles title & tax recording."),
        p("KS", "K.S.A. § 8-135", "Form TR-212a (Title/Reg.)", "Form MVE-1 (KHP VIN)", "Form TR-312 (Bill of Sale)", "https://www.ksrevenue.gov/dovindex.html", 60, null, "$2 per month late fee (up to $100) plus potential sales-tax interest after 60 days.", NotarizationMandate.NONE, true, SafetyInspectionCadence.OUT_OF_STATE_OR_SALVAGE_ONLY, EmissionsScope.NONE, "No periodic safety or emissions testing; Kansas Highway Patrol MVE-1 VIN inspection mandatory for out-of-state titles."),
        p("KY", "KRS § 186A.215", "Form TC 96-182 (VTR)", "Sheriff Form TC 96-182", "Form TC 96-3 (Bill of Sale)", "https://drive.ky.gov/", 15, 15, "County Clerk late fees apply when transferring after 15 days of purchase.", NotarizationMandate.BOTH_PARTIES, true, SafetyInspectionCadence.NONE, EmissionsScope.NONE, "Mandatory notarization of BOTH buyer and seller signatures. Sheriff VIN inspection required for all out-of-state titles."),
        p("LA", "La. R.S. § 32:705", "Form DPSMV 1799", "OMV/Law Enforcement VIN", "Notarized Bill of Sale", "https://www.expresslane.org/", 40, null, "5% delinquent tax penalty per 30 days (up to 25%) + $15 late fee after 40 days.", NotarizationMandate.SELLER_OR_TWO_WITNESSES, false, SafetyInspectionCadence.ANNUAL, EmissionsScope.SELECT_COUNTIES, "Annual safety inspection (brake tag) required; seller signature requires notarization OR 2 witnesses. Emissions check in 5 Baton Rouge-area parishes."),
        p("ME", "29-A M.R.S. § 654", "Form MVT-2 (Title App.)", "Inspection Station VIN", "Bill of Sale / Odometer", "https://www.maine.gov/sos/bmv/", 30, null, "Late filing or temporary transit violations incur state BMV statutory penalties.", NotarizationMandate.NONE, false, SafetyInspectionCadence.ANNUAL, EmissionsScope.SELECT_COUNTIES, "Annual statewide safety inspection required; emissions/gas-cap check applies in Cumberland County."),
        p("MD", "Md. Code, Transp. § 13-112", "Form VR-005 (Title App.)", "MSIP Inspection Cert.", "Form VR-181 (Bill of Sale)", "https://mva.maryland.gov/", 30, null, "$20+ late fee and MVA penalty apply if titled past 30 days.", NotarizationMandate.CONDITIONAL_ONLY, true, SafetyInspectionCadence.OUT_OF_STATE_OR_SALVAGE_ONLY, EmissionsScope.SELECT_COUNTIES, "Comprehensive safety inspection required at ownership transfer/import; VEIP emissions test required in central/DC-metro counties."),
        p("MA", "Mass. Gen. Laws ch. 90D § 15", "Form RTA (Reg. & Title)", "MA State Inspection", "Bill of Sale / Odometer", "https://www.mass.gov/orgs/massachusetts-registry-of-motor-vehicles", 10, null, "5%–25% sales tax penalty & interest apply if sales tax/title not filed timely (10 days after purchase).", NotarizationMandate.NONE, false, SafetyInspectionCadence.ANNUAL, EmissionsScope.STATEWIDE, "Annual statewide combined safety and OBD-II emissions inspection required within 7 days of registration."),
        p("MI", "MCL § 257.234", "Form TR-11 (Title App.)", "SOS Branch / Police VIN", "Bill of Sale (Record)", "https://www.michigan.gov/sos", 15, null, "$15 late title transfer fee assessed if submitted more than 15 days after sale.", NotarizationMandate.NONE, false, SafetyInspectionCadence.NONE, EmissionsScope.NONE, "No periodic safety or emissions inspections; buyer must apply within 15 days at a Secretary of State branch."),
        p("MN", "Minn. Stat. § 168A.10", "Form PS2000 (Title App.)", "DVS Verification (if req.)", "Notice of Sale (Online)", "https://dps.mn.gov/divisions/dvs", 10, 10, "$2 late transfer penalty if not submitted within 10 business days of assignment.", NotarizationMandate.NONE, false, SafetyInspectionCadence.NONE, EmissionsScope.NONE, "No periodic safety or emissions inspections; seller must submit Notice of Sale within 10 days to release liability."),
        p("MS", "Miss. Code Ann. § 63-21-31", "Form 78-002 (Title App.)", "Designated Agent Check", "Bill of Sale / Odometer", "https://www.dor.ms.gov/motor-vehicle", 7, null, "7-working-day registration window; late tag/tax penalties accrue at county tax collector.", NotarizationMandate.NONE, false, SafetyInspectionCadence.NONE, EmissionsScope.NONE, "No periodic safety or emissions inspections; county tax collector processes titles and ad valorem road/privilege taxes."),
        p("MO", "Mo. Rev. Stat. § 301.190", "Form DOR-108 (Title App.)", "Form ID/OD (DOR-4319)", "Form DOR-5049 (Notice)", "https://dor.mo.gov/motor-vehicle/", 30, 30, "$25 late fee per 30 days late (capped at $200) after 30 days from purchase.", NotarizationMandate.NONE, true, SafetyInspectionCadence.BIENNIAL, EmissionsScope.SELECT_COUNTIES, "Biennial safety inspection required for vehicles >10 years old or >150,000 miles; emissions testing in St. Louis metro; ID/OD VIN check for out-of-state titles."),
        p("MT", "Mont. Code Ann. § 61-3-220", "Form MV1 (Title App.)", "Form MV20 (VIN Insp.)", "Form MV24 (Bill of Sale)", "https://mvdmt.gov/", 40, null, "$10 late title transfer fee applies after 40 days from sale.", NotarizationMandate.NONE, true, SafetyInspectionCadence.NONE, EmissionsScope.NONE, "Montana repealed mandatory title notarization; no periodic safety or emissions inspections. MV20 VIN check applies to out-of-state titles."),
        p("NE", "Neb. Rev. Stat. § 60-144", "Application for Title", "Sheriff VIN Inspection", "Bill of Sale / Odometer", "https://dmv.nebraska.gov/", 30, null, "Late fees & interest accrue on sales tax and registration after 30 days.", NotarizationMandate.CONDITIONAL_ONLY, true, SafetyInspectionCadence.NONE, EmissionsScope.NONE, "No periodic safety or emissions testing; county sheriff physical VIN inspection mandatory for all out-of-state titles."),
        p("NV", "NRS § 482.400", "Form VP-104 (Bill of Sale)", "Form VP-015 (VIN Insp.)", "Bill of Sale / Release", "https://dmv.nv.gov/", 30, null, "Late penalties apply if title/registration not completed within 30 days.", NotarizationMandate.NONE, true, SafetyInspectionCadence.NONE, EmissionsScope.SELECT_COUNTIES, "Annual smog check required in Clark County (Las Vegas) and Washoe County (Reno) urban zones; VP-015 VIN check for out-of-state titles."),
        p("NH", "RSA § 261:14", "Form TDMV 23 (Title App.)", "Form TDMV 19A (VIN)", "Bill of Sale (Required)", "https://www.dmv.nh.gov/", 20, null, "Town clerk and DMV registration delays risk citations and fee adjustments.", NotarizationMandate.NONE, true, SafetyInspectionCadence.PHASING_OUT, EmissionsScope.NONE, "New Hampshire is phasing out universal annual safety/emissions inspections via HB 2; verify local town clerk requirements and TDMV 19A VIN verification for out-of-state titles."),
        p("NJ", "N.J.S.A. § 39:10-11", "Form OS/SS-UTA (Title)", "MVC VIN Inspection", "Seller Plate Surrender", "https://www.nj.gov/mvc/", 10, null, "$25 late title transfer penalty if not submitted within 10 business days.", NotarizationMandate.NONE, false, SafetyInspectionCadence.NONE, EmissionsScope.STATEWIDE, "Statewide biennial OBD-II emissions inspection required for vehicles >5 model years old (passenger safety component ended)."),
        p("NM", "NMSA § 66-3-103", "Form MVD-10002 (Title)", "MVD Physical VIN Check", "Form MVD-10009 (Bill)", "https://www.mvd.newmexico.gov/", 30, null, "50% registration penalty (capped) plus excise tax interest after 30 days.", NotarizationMandate.NONE, true, SafetyInspectionCadence.NONE, EmissionsScope.SELECT_COUNTIES, "No periodic safety inspection; biennial emissions test required in Bernalillo County (Albuquerque)."),
        p("NY", "N.Y. Veh. & Traf. Law § 2113", "Form MV-82 (Reg./Title)", "NY Insp. Sticker Check", "Form DTF-802 (Sales Tax)", "https://dmv.ny.gov/", 30, null, "Escalating administrative fees & use-tax penalties apply past 30 days; temporary plates invalid.", NotarizationMandate.NONE, false, SafetyInspectionCadence.ANNUAL, EmissionsScope.STATEWIDE, "Annual statewide safety AND emissions inspection required within 10 days of registration."),
        p("NC", "N.C.G.S. § 20-72", "Form MVR-1 (Title App.)", "NC License & Theft VIN", "Form MVR-181 (Odom.)", "https://www.ncdot.gov/dmv/", 28, null, "$20 late title transfer fee assessed after 28 days of assignment.", NotarizationMandate.SELLER_ONLY, false, SafetyInspectionCadence.ANNUAL, EmissionsScope.SELECT_COUNTIES, "Mandatory seller notarization on title. Annual safety inspection required statewide; emissions check required in select urban counties."),
        p("ND", "N.D.C.C. § 39-05-17", "Form SFN 2872 (Title)", "Law Enforcement VIN", "Form SFN 2888 (Bill)", "https://www.dot.nd.gov/divisions/mv/", 30, null, "$5 late transfer penalty after 30 days plus accrued excise tax penalties.", NotarizationMandate.NONE, false, SafetyInspectionCadence.NONE, EmissionsScope.NONE, "No periodic safety or emissions inspections; buyer files Form SFN 2872 within 30 days."),
        p("OH", "Ohio Rev. Code § 4505.06", "Form BMV 3774 (Title)", "BMV Deputy Reg. VIN", "Bill of Sale (Notarized)", "https://www.bmv.ohio.gov/", 30, null, "$5 late filing fee assessed by County Clerk of Courts after 30 days.", NotarizationMandate.SELLER_ONLY, true, SafetyInspectionCadence.NONE, EmissionsScope.SELECT_COUNTIES, "Mandatory seller notarization on title. E-Check emissions testing required in 7 NE Ohio (Cleveland-Akron) counties; out-of-state VIN check required."),
        p("OK", "47 Okla. Stat. § 1107", "Form 701-6 (Title App.)", "Service OK VIN/Odom.", "Form 773 (Notice/BOS)", "https://oklahoma.gov/service.html", 30, null, "$1/day late registration penalty (max $100) + $1/day excise tax penalty after 30 days.", NotarizationMandate.SELLER_ONLY, true, SafetyInspectionCadence.NONE, EmissionsScope.NONE, "Mandatory seller notarization on title assignment. No periodic safety or emissions testing; out-of-state VIN/odometer check required at Service Oklahoma."),
        p("OR", "ORS § 803.105", "Form 735-226 (Title App.)", "Form 735-6500 (VIN)", "Form 735-6890 (Notice)", "https://www.oregon.gov/odot/dmv/", 30, 10, "$25 late title fee (days 31–60) and $50 late fee (61+ days).", NotarizationMandate.NONE, true, SafetyInspectionCadence.NONE, EmissionsScope.SELECT_COUNTIES, "No periodic safety inspection; DEQ emissions check required in Portland and Medford metro areas."),
        p("PA", "75 Pa.C.S. § 1111", "Form MV-4ST (Tag/Title)", "Authorized Agent VIN", "MV-4ST Affidavit", "https://www.pa.gov/agencies/dmv.html", 20, null, "PennDOT enforces Title 75 deadlines after 20 days; late filing invalidates tag processing.", NotarizationMandate.BOTH_PARTIES, true, SafetyInspectionCadence.ANNUAL, EmissionsScope.SELECT_COUNTIES, "BOTH seller and buyer must sign MV-4ST/title before an authorized PennDOT notary/agent. Annual safety inspection statewide; emissions check in metro counties."),
        p("RI", "R.I. Gen. Laws § 31-3.1-12", "Form TR-1 (Title/Reg.)", "Police VIN Verification", "Bill of Sale / Odometer", "https://dmv.ri.gov/", 30, null, "Sales tax interest & penalties apply if transfer/tax payment is overdue past 30 days.", NotarizationMandate.NONE, true, SafetyInspectionCadence.BIENNIAL, EmissionsScope.STATEWIDE, "Biennial safety and emissions inspection required; police VIN check required for out-of-state titles (model year 2001+)."),
        p("SC", "S.C. Code § 56-19-360", "Form 400 (Title & Reg.)", "DMV Physical Check", "Form 416 (Notice/Sold)", "https://www.scdmvonline.com/", 45, null, "$10–$75 tiered late title transfer penalties start after 45 days.", NotarizationMandate.NONE, false, SafetyInspectionCadence.NONE, EmissionsScope.NONE, "No periodic safety or emissions inspections; county Infrastructure Maintenance Fee (IMF) caps tax at $500."),
        p("SD", "SDCL § 32-3-26", "Form MV-608 (Title App.)", "County Treasurer Check", "Form MV-216 (Seller)", "https://dor.sd.gov/individuals/motor-vehicle/", 45, 15, "$1/week (up to $50) late fee plus 10% excise tax penalty after 45 days.", NotarizationMandate.NONE, false, SafetyInspectionCadence.NONE, EmissionsScope.NONE, "No periodic safety or emissions inspections; file with county treasurer within 45 days."),
        p("TN", "Tenn. Code Ann. § 55-3-103", "Form RV-F1310401", "County Clerk Check", "Bill of Sale / Odometer", "https://www.tn.gov/revenue/title-and-registration.html", 30, null, "County clerk collects back-registration and penalty assessments after 30 days.", NotarizationMandate.NONE, false, SafetyInspectionCadence.NONE, EmissionsScope.NONE, "No periodic safety or emissions testing (all remaining county emissions programs ended)."),
        p("TX", "Tex. Transp. Code § 501.071", "Form 130-U (Title App.)", "Form VTR-270 (if req.)", "Form VTR-346 (Transfer)", "https://www.txdmv.gov/", 30, 30, "$25 on day 31, plus $25 every subsequent 30-day period (max $250) + separate sales tax penalty.", NotarizationMandate.NONE, false, SafetyInspectionCadence.NONE, EmissionsScope.SELECT_COUNTIES, "Routine passenger safety inspections ended Jan 1, 2025 ($7.50 replacement fee). Emissions testing remains in 17–18 metro counties (DFW, Houston, Austin, El Paso, Bexar/San Antonio)."),
        p("UT", "Utah Code § 41-1a-702", "Form TC-656 (Title App.)", "Form TC-661 (VIN Insp.)", "Form TC-843 (Bill/Sale)", "https://dmv.utah.gov/", 30, null, "Late fees & statutory penalty interest apply if sales tax/title not paid within 30 days.", NotarizationMandate.NONE, true, SafetyInspectionCadence.NONE, EmissionsScope.SELECT_COUNTIES, "Emissions testing required in Salt Lake, Davis, Utah, Weber, and Cache urban counties; TC-661 VIN inspection required for out-of-state titles."),
        p("VT", "23 V.S.A. § 2023", "Form VD-119 (Reg./Title)", "Form VT-010 (VIN Verif.)", "Form VT-005 (Bill/Sale)", "https://dmv.vermont.gov/", 30, null, "Late purchase & use tax penalties apply if not filed timely (within 30 days).", NotarizationMandate.NONE, true, SafetyInspectionCadence.ANNUAL, EmissionsScope.STATEWIDE, "Annual statewide safety and OBD-II inspection required within 15 days of registration."),
        p("VA", "Va. Code § 46.2-629", "Form VSA 17A (Title App.)", "State Insp. Station", "Bill of Sale / Odometer", "https://www.dmv.virginia.gov/", 30, 30, "$10 late title transfer fee plus escalating registration delinquency fees after 30 days.", NotarizationMandate.NONE, false, SafetyInspectionCadence.ANNUAL, EmissionsScope.SELECT_COUNTIES, "Annual safety inspection required statewide; biennial emissions testing required in Northern Virginia metro counties."),
        p("WA", "RCW § 46.12.650", "Form TD-420-001 (Title)", "WSP Inspection (if req.)", "Form TD-420-062 (BOS)", "https://dol.wa.gov/", 15, 5, "$50 penalty on day 16, then $2/day late fee up to $125 maximum.", NotarizationMandate.CONDITIONAL_ONLY, false, SafetyInspectionCadence.NONE, EmissionsScope.NONE, "No periodic safety or emissions testing (emissions ended statewide). Seller must file Report of Sale within 5 business days."),
        p("WV", "W. Va. Code § 17A-4-2", "Form DMV-1-TR (Title)", "Form DMV-1-TR VIN", "Bill of Sale (Notarized)", "https://transportation.wv.gov/DMV/", 30, null, "$5 late transfer penalty + accruing statutory tax interest after 30 days.", NotarizationMandate.SELLER_ONLY, false, SafetyInspectionCadence.ANNUAL, EmissionsScope.NONE, "Mandatory seller notarization on title transfer. Annual state safety inspection required; no periodic emissions testing."),
        p("WI", "Wis. Stat. § 342.16", "Form MV1 (Title & Plate)", "DOT Verification (if req.)", "Seller Notice (Online)", "https://wisconsindot.gov/pages/home.aspx", 30, 30, "$5 late transfer fee (for transfers past deadline) + sales tax interest.", NotarizationMandate.NONE, false, SafetyInspectionCadence.NONE, EmissionsScope.SELECT_COUNTIES, "No periodic safety inspection; biennial emissions test required in 7 SE Wisconsin (Milwaukee-area) counties."),
        p("WY", "Wyo. Stat. § 31-2-104", "County Clerk Title App.", "Form MV-300A (VIN Insp.)", "Bill of Sale (Notarized)", "https://www.dot.state.wy.us/home/titles_plates_registration.html", 45, null, "10% sales-tax penalty + 1%/month interest if title & tax are unpaid after 45 days.", NotarizationMandate.SELLER_ONLY, true, SafetyInspectionCadence.NONE, EmissionsScope.NONE, "Mandatory seller notarization on title assignment. No periodic safety/emissions testing; MV-300A VIN inspection required for out-of-state titles.")
    ).associateBy { it.stateCode }

    fun profileFor(stateCode: String): StateStatutoryProfile {
        val code = stateCode.trim().uppercase(Locale.US)
        return ALL_PROFILES[code] ?: ALL_PROFILES.getValue("CA")
    }

    /**
     * Evaluates federal odometer disclosure mandate under 49 CFR § 580.17 (20-year rule).
     * Model Year 2010 and older are permanently exempt; 2011 and newer require disclosure
     * for 20 years from January 1 of the model year.
     */
    fun evaluateFederalOdometer(modelYear: Int?): FederalOdometerEvaluation {
        if (modelYear == null || modelYear < 1900 || modelYear > 2100) {
            return FederalOdometerEvaluation(
                modelYear = null,
                disclosureRequired = true,
                exemptionYear = null,
                summary = "Enter a model year to check exemption. Under 49 CFR § 580.17, MY 2011+ vehicles require odometer disclosure for 20 years; MY 2010 and older are exempt."
            )
        }
        return if (modelYear <= 2010) {
            FederalOdometerEvaluation(
                modelYear = modelYear,
                disclosureRequired = false,
                exemptionYear = modelYear + 10,
                summary = "MY $modelYear is EXEMPT from federal odometer disclosure under 49 CFR § 580.17 (permanently locked under the legacy 10-year rule for MY 2010 and older)."
            )
        } else {
            val exemptJan1 = modelYear + 20
            FederalOdometerEvaluation(
                modelYear = modelYear,
                disclosureRequired = true,
                exemptionYear = exemptJan1,
                summary = "MY $modelYear REQUIRES federal odometer disclosure until Jan 1, $exemptJan1 (20-year rule under 49 CFR § 580.17)."
            )
        }
    }

    /**
     * Builds concise deep-tier compliance flags displayed as non-blocking pills
     * across checklists, fee calculators, and exported PDF packets.
     */
    fun buildDeepTierFlags(
        stateRule: StateRegistrationRule,
        countyRule: CountyFeeRule,
        profile: StateStatutoryProfile
    ): List<StatutoryFlag> = buildList {
        val notarySeverity = when {
            profile.requiresMandatoryNotary -> StatutoryFlagSeverity.WARNING
            profile.notarizationMandate == NotarizationMandate.CONDITIONAL_ONLY -> StatutoryFlagSeverity.NEUTRAL
            else -> StatutoryFlagSeverity.POSITIVE
        }
        add(StatutoryFlag("notary", profile.notarizationMandate.badgeLabel, notarySeverity))

        if (stateRule.onlineNotarySupported) {
            add(StatutoryFlag("ron", "RON Eligible", StatutoryFlagSeverity.POSITIVE))
        }

        val safetySeverity = when (profile.safetyInspectionCadence) {
            SafetyInspectionCadence.ANNUAL, SafetyInspectionCadence.BIENNIAL -> StatutoryFlagSeverity.WARNING
            SafetyInspectionCadence.OUT_OF_STATE_OR_SALVAGE_ONLY, SafetyInspectionCadence.PHASING_OUT -> StatutoryFlagSeverity.NEUTRAL
            SafetyInspectionCadence.NONE -> StatutoryFlagSeverity.POSITIVE
        }
        add(StatutoryFlag("safety", profile.safetyInspectionCadence.badgeLabel, safetySeverity))

        val emissionsLabel = when {
            profile.emissionsScope == EmissionsScope.STATEWIDE -> "Emissions: Statewide"
            profile.emissionsScope == EmissionsScope.SELECT_COUNTIES && countyRule.emissionsOrInspectionRequired -> "Emissions: County Req."
            profile.emissionsScope == EmissionsScope.SELECT_COUNTIES -> "Emissions: Select Counties"
            else -> "Emissions: None"
        }
        val emissionsSeverity = when {
            profile.emissionsScope == EmissionsScope.STATEWIDE || countyRule.emissionsOrInspectionRequired -> StatutoryFlagSeverity.WARNING
            profile.emissionsScope == EmissionsScope.SELECT_COUNTIES -> StatutoryFlagSeverity.NEUTRAL
            else -> StatutoryFlagSeverity.POSITIVE
        }
        add(StatutoryFlag("emissions", emissionsLabel, emissionsSeverity))

        if (profile.vinInspectionRequiredOutOfState) {
            add(StatutoryFlag("vin_check", "VIN Check (Import)", StatutoryFlagSeverity.WARNING))
        }

        val deadlineSeverity = if (profile.buyerTransferDeadlineDays <= 15) {
            StatutoryFlagSeverity.WARNING
        } else {
            StatutoryFlagSeverity.NEUTRAL
        }
        add(StatutoryFlag("deadline", "File: ${profile.buyerTransferDeadlineDays}d Window", deadlineSeverity))
    }

    /**
     * Attempts to infer a 4-digit vehicle model year from a title string such as
     * "2023 Dodge Challenger" or "2010 Honda Civic".
     */
    fun extractModelYear(vehicleTitle: String): Int? {
        val match = Regex("\\b(19[5-9]\\d|20[0-3]\\d)\\b").find(vehicleTitle) ?: return null
        return match.value.toIntOrNull()
    }
}
