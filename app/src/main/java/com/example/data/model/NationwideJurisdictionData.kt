package com.example.data.model

/**
 * Verified nationwide statutory registration & titling baseline rules across
 * all 50 U.S. states and the District of Columbia.
 */
object NationwideJurisdictionData {

    private fun rule(
        stateCode: String,
        stateName: String,
        dmvAgencyName: String,
        baseRegistrationFeeUsd: Long,
        firstTimeTitleFeeUsd: Long,
        replacementTitleFeeUsd: Long,
        replacementStickerFeeUsd: Long,
        stateTaxPercent: Double,
        tempPermitFeeUsd: Long,
        tempPermitMaxDays: Int,
        tempPermitRuleName: String,
        tempPermitRequirements: String,
        onlineNotarySupported: Boolean,
        onlineNotaryFeeUsd: Long,
        onlineNotaryRuleSummary: String,
        counties: List<CountyFeeRule>
    ): StateRegistrationRule = StateRegistrationRule(
        stateCode = stateCode,
        stateName = stateName,
        dmvAgencyName = dmvAgencyName,
        baseRegistrationFeeUsd = baseRegistrationFeeUsd,
        firstTimeTitleFeeUsd = firstTimeTitleFeeUsd,
        replacementTitleFeeUsd = replacementTitleFeeUsd,
        replacementStickerFeeUsd = replacementStickerFeeUsd,
        stateTaxPercent = stateTaxPercent,
        tempPermitFeeUsd = tempPermitFeeUsd,
        tempPermitMaxDays = tempPermitMaxDays,
        tempPermitRuleName = tempPermitRuleName,
        tempPermitRequirements = tempPermitRequirements,
        onlineNotarySupported = onlineNotarySupported,
        onlineNotaryFeeUsd = onlineNotaryFeeUsd,
        onlineNotaryRuleSummary = onlineNotaryRuleSummary,
        counties = counties
    )

    private fun simpleCounty(
        countyName: String,
        stateCode: String,
        cityName: String,
        countyFee: Long = 15L,
        countyTax: Double = 0.0,
        cityFee: Long = 10L,
        cityTax: Double = 0.0,
        inspectionReq: Boolean = false,
        note: String = "$countyName: Standard county road-use fee and title clerk recording apply."
    ): CountyFeeRule = CountyFeeRule(
        countyName = countyName,
        stateCode = stateCode,
        countyFeeUsd = countyFee,
        countyTaxPercent = countyTax,
        emissionsOrInspectionRequired = inspectionReq,
        inspectionRuleNote = note,
        cities = listOf(CityRule(cityName, countyName, cityFee, cityTax))
    )

    val ALL_JURISDICTIONS: List<StateRegistrationRule> = listOf(
        // CA
        rule(
            stateCode = "CA",
            stateName = "California",
            dmvAgencyName = "California DMV",
            baseRegistrationFeeUsd = 69L,
            firstTimeTitleFeeUsd = 27L,
            replacementTitleFeeUsd = 27L,
            replacementStickerFeeUsd = 27L,
            stateTaxPercent = 7.25,
            tempPermitFeeUsd = 25L,
            tempPermitMaxDays = 30,
            tempPermitRuleName = "CA DMV Moving / Temporary Operating Permit Rule",
            tempPermitRequirements = "Valid liability insurance card, signed bill of sale (REG 135), and Smog Check within 90 days for non-exempt model years.",
            onlineNotarySupported = false,
            onlineNotaryFeeUsd = 35L,
            onlineNotaryRuleSummary = "CA paper titles use wet-ink transfer signatures; Remote Online Notary is available via out-of-state commissioned RON for accompanying bill-of-sale packets.",
            counties = listOf(
                CountyFeeRule(
                    countyName = "San Francisco County",
                    stateCode = "CA",
                    countyFeeUsd = 29L,
                    countyTaxPercent = 1.375,
                    emissionsOrInspectionRequired = true,
                    inspectionRuleNote = "San Francisco County: Smog Check required for gas vehicles >4 model years old.",
                    cities = listOf(CityRule("San Francisco", "San Francisco County", 15L, 0.0))
                ),
                CountyFeeRule(
                    countyName = "Santa Clara County",
                    stateCode = "CA",
                    countyFeeUsd = 26L,
                    countyTaxPercent = 1.875,
                    emissionsOrInspectionRequired = true,
                    inspectionRuleNote = "Santa Clara County: Seller provides valid CA Smog Check certificate before transfer.",
                    cities = listOf(
                        CityRule("San Jose", "Santa Clara County", 12L, 0.0),
                        CityRule("Palo Alto", "Santa Clara County", 10L, 0.0)
                    )
                ),
                CountyFeeRule(
                    countyName = "Alameda County",
                    stateCode = "CA",
                    countyFeeUsd = 28L,
                    countyTaxPercent = 3.00,
                    emissionsOrInspectionRequired = true,
                    inspectionRuleNote = "Alameda County: CA Smog Check & Bay Area transit district fee apply.",
                    cities = listOf(CityRule("Oakland", "Alameda County", 14L, 0.0))
                ),
                CountyFeeRule(
                    countyName = "San Mateo County",
                    stateCode = "CA",
                    countyFeeUsd = 24L,
                    countyTaxPercent = 2.625,
                    emissionsOrInspectionRequired = true,
                    inspectionRuleNote = "San Mateo County: CA Smog Check required prior to DMV title transfer.",
                    cities = listOf(CityRule("San Mateo", "San Mateo County", 10L, 0.0))
                ),
                CountyFeeRule(
                    countyName = "Los Angeles County",
                    stateCode = "CA",
                    countyFeeUsd = 31L,
                    countyTaxPercent = 2.25,
                    emissionsOrInspectionRequired = true,
                    inspectionRuleNote = "Los Angeles County: CA Smog Check + LA Metro county transportation fee.",
                    cities = listOf(CityRule("Los Angeles", "Los Angeles County", 14L, 0.0))
                )
            )
        ),
        // TX
        rule(
            stateCode = "TX",
            stateName = "Texas",
            dmvAgencyName = "Texas DMV",
            baseRegistrationFeeUsd = 52L,
            firstTimeTitleFeeUsd = 33L,
            replacementTitleFeeUsd = 5L,
            replacementStickerFeeUsd = 7L,
            stateTaxPercent = 6.25,
            tempPermitFeeUsd = 25L,
            tempPermitMaxDays = 30,
            tempPermitRuleName = "TX 30-Day Temporary Transit Permit Rule",
            tempPermitRequirements = "Proof of TX minimum financial responsibility (30/60/25 insurance), signed Form 130-U / title, and emissions check in non-attainment counties.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 35L,
            onlineNotaryRuleSummary = "Texas Remote Online Notarization (Gov. Code Ch. 406) supported for bill of sale, Form VTR-34 replacement title applications, and power-of-attorney packets.",
            counties = listOf(
                CountyFeeRule(
                    countyName = "Dallas County",
                    stateCode = "TX",
                    countyFeeUsd = 22L,
                    countyTaxPercent = 0.0,
                    emissionsOrInspectionRequired = true,
                    inspectionRuleNote = "Dallas County: Emissions test required on gasoline cars 2–24 years old before county tax-office registration.",
                    cities = listOf(
                        CityRule("Dallas", "Dallas County", 10L, 0.0),
                        CityRule("Richardson", "Dallas County", 10L, 0.0)
                    )
                ),
                CountyFeeRule(
                    countyName = "Collin County",
                    stateCode = "TX",
                    countyFeeUsd = 20L,
                    countyTaxPercent = 0.0,
                    emissionsOrInspectionRequired = true,
                    inspectionRuleNote = "Collin County: Emissions inspection required prior to county registration renewal or transfer.",
                    cities = listOf(
                        CityRule("Plano", "Collin County", 8L, 0.0),
                        CityRule("McKinney", "Collin County", 8L, 0.0)
                    )
                ),
                CountyFeeRule(
                    countyName = "Denton County",
                    stateCode = "TX",
                    countyFeeUsd = 20L,
                    countyTaxPercent = 0.0,
                    emissionsOrInspectionRequired = true,
                    inspectionRuleNote = "Denton County: Emissions inspection required before registration at county tax assessor.",
                    cities = listOf(CityRule("Denton", "Denton County", 8L, 0.0))
                ),
                CountyFeeRule(
                    countyName = "Travis County",
                    stateCode = "TX",
                    countyFeeUsd = 22L,
                    countyTaxPercent = 0.0,
                    emissionsOrInspectionRequired = true,
                    inspectionRuleNote = "Travis County: Austin-area emissions test required for eligible gasoline vehicles.",
                    cities = listOf(CityRule("Austin", "Travis County", 10L, 0.0))
                )
            )
        ),
        // LA
        rule(
            stateCode = "LA",
            stateName = "Louisiana",
            dmvAgencyName = "Louisiana OMV",
            baseRegistrationFeeUsd = 40L,
            firstTimeTitleFeeUsd = 69L,
            replacementTitleFeeUsd = 69L,
            replacementStickerFeeUsd = 15L,
            stateTaxPercent = 4.45,
            tempPermitFeeUsd = 10L,
            tempPermitMaxDays = 60,
            tempPermitRuleName = "LA OMV 60-Day Temporary Transit Rule",
            tempPermitRequirements = "Notarized Bill of Sale & Title assignment, active LA liability insurance card (15/30/25), and OMV safety inspection sticker.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 35L,
            onlineNotaryRuleSummary = "Louisiana requires notarized title/bill-of-sale execution; Verified Remote Online Notary (La. R.S. 35:621) streamlines remote closings.",
            counties = listOf(
                CountyFeeRule(
                    countyName = "Avoyelles Parish",
                    stateCode = "LA",
                    countyFeeUsd = 14L,
                    countyTaxPercent = 4.00,
                    emissionsOrInspectionRequired = false,
                    inspectionRuleNote = "Avoyelles Parish: Annual Louisiana safety inspection sticker & notarized title transfer required.",
                    cities = listOf(CityRule("Marksville", "Avoyelles Parish", 6L, 0.50))
                ),
                CountyFeeRule(
                    countyName = "Orleans Parish",
                    stateCode = "LA",
                    countyFeeUsd = 18L,
                    countyTaxPercent = 5.00,
                    emissionsOrInspectionRequired = true,
                    inspectionRuleNote = "Orleans Parish: New Orleans brake tag safety inspection & parish vehicle tax apply.",
                    cities = listOf(CityRule("New Orleans", "Orleans Parish", 12L, 0.0))
                )
            )
        ),
        // WA
        rule(
            stateCode = "WA",
            stateName = "Washington",
            dmvAgencyName = "Washington DOL",
            baseRegistrationFeeUsd = 43L,
            firstTimeTitleFeeUsd = 15L,
            replacementTitleFeeUsd = 36L,
            replacementStickerFeeUsd = 14L,
            stateTaxPercent = 6.80,
            tempPermitFeeUsd = 33L,
            tempPermitMaxDays = 3,
            tempPermitRuleName = "WA 3-Day Vehicle Trip Permit Rule",
            tempPermitRequirements = "Signed WA Bill of Sale, proof of insurance, and DOL 3-day trip permit for transit prior to county licensing.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 35L,
            onlineNotaryRuleSummary = "Washington RON (RCW 42.45) supported for notarized Bill of Sale, Affidavit of Loss (replacement title), and odometer disclosures.",
            counties = listOf(
                CountyFeeRule(
                    countyName = "King County",
                    stateCode = "WA",
                    countyFeeUsd = 85L,
                    countyTaxPercent = 3.45,
                    emissionsOrInspectionRequired = false,
                    inspectionRuleNote = "King County: Includes Sound Transit RTA motor-vehicle excise & Seattle Transportation Benefit District fee.",
                    cities = listOf(CityRule("Seattle", "King County", 25L, 0.0))
                ),
                CountyFeeRule(
                    countyName = "Pierce County",
                    stateCode = "WA",
                    countyFeeUsd = 45L,
                    countyTaxPercent = 3.30,
                    emissionsOrInspectionRequired = false,
                    inspectionRuleNote = "Pierce County: Regional transit excise & county licensing subagent fees apply.",
                    cities = listOf(CityRule("Tacoma", "Pierce County", 15L, 0.0))
                )
            )
        ),
        // NY
        rule(
            stateCode = "NY",
            stateName = "New York",
            dmvAgencyName = "New York DMV",
            baseRegistrationFeeUsd = 65L,
            firstTimeTitleFeeUsd = 50L,
            replacementTitleFeeUsd = 20L,
            replacementStickerFeeUsd = 15L,
            stateTaxPercent = 4.00,
            tempPermitFeeUsd = 13L,
            tempPermitMaxDays = 30,
            tempPermitRuleName = "NY DMV MV-82IT In-Transit Permit Rule",
            tempPermitRequirements = "NY FS-20 Insurance ID Card, signed DTF-802 tax form, and MV-82IT in-transit permit eligibility prior to permanent plates.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 35L,
            onlineNotaryRuleSummary = "New York Electronic Notarization (Exec. Law §135-c) supported for remote Bill of Sale, DTF-802, and Duplicate Title (MV-902) support packets.",
            counties = listOf(
                CountyFeeRule(
                    countyName = "New York County",
                    stateCode = "NY",
                    countyFeeUsd = 30L,
                    countyTaxPercent = 4.875,
                    emissionsOrInspectionRequired = true,
                    inspectionRuleNote = "NYC (New York County): Annual NY safety + OBD-II emissions inspection within 10 days of registration.",
                    cities = listOf(CityRule("New York", "New York County", 25L, 0.0))
                ),
                CountyFeeRule(
                    countyName = "Westchester County",
                    stateCode = "NY",
                    countyFeeUsd = 22L,
                    countyTaxPercent = 4.375,
                    emissionsOrInspectionRequired = true,
                    inspectionRuleNote = "Westchester County: NY Metropolitan Commuter District tax + annual safety/emissions inspection.",
                    cities = listOf(CityRule("White Plains", "Westchester County", 12L, 0.0))
                )
            )
        ),
        // AL
        rule(
            stateCode = "AL",
            stateName = "Alabama",
            dmvAgencyName = "Alabama Dept of Revenue",
            baseRegistrationFeeUsd = 23L,
            firstTimeTitleFeeUsd = 18L,
            replacementTitleFeeUsd = 15L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 2.00,
            tempPermitFeeUsd = 10L,
            tempPermitMaxDays = 20,
            tempPermitRuleName = "AL DOR 20-Day Temporary Tag Rule",
            tempPermitRequirements = "Bill of sale, proof of liability insurance, and physical VIN inspection on out-of-state/MSO vehicles.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Alabama Remote Online Notary (Ala. Code § 36-20-71) supported for title assignment packets and powers of attorney.",
            counties = listOf(
                simpleCounty("Jefferson County", "AL", "Birmingham", 20L, 1.5, 10L, 1.0, true, "Jefferson County: Emissions/safety check on non-conforming commercial/passenger transfers."),
                simpleCounty("Mobile County", "AL", "Mobile", 15L, 1.0, 8L, 0.5)
            )
        ),
        // AK
        rule(
            stateCode = "AK",
            stateName = "Alaska",
            dmvAgencyName = "Alaska DMV",
            baseRegistrationFeeUsd = 100L,
            firstTimeTitleFeeUsd = 15L,
            replacementTitleFeeUsd = 10L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 0.00,
            tempPermitFeeUsd = 10L,
            tempPermitMaxDays = 60,
            tempPermitRuleName = "AK DMV 60-Day Temporary Permit",
            tempPermitRequirements = "Signed title or MSO, proof of mandatory liability insurance, and Form 811 VIN verification.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Alaska RON (AS 44.50.075) recognized for remote title and bill of sale documents.",
            counties = listOf(
                simpleCounty("Anchorage Municipality", "AK", "Anchorage", 20L, 0.0, 10L, 0.0),
                simpleCounty("Fairbanks North Star Borough", "AK", "Fairbanks", 15L, 0.0, 5L, 0.0)
            )
        ),
        // AZ
        rule(
            stateCode = "AZ",
            stateName = "Arizona",
            dmvAgencyName = "Arizona ADOT MVD",
            baseRegistrationFeeUsd = 8L,
            firstTimeTitleFeeUsd = 4L,
            replacementTitleFeeUsd = 4L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 5.60,
            tempPermitFeeUsd = 15L,
            tempPermitMaxDays = 90,
            tempPermitRuleName = "AZ MVD 90-Day Resident Transit Permit",
            tempPermitRequirements = "Proof of ownership, Arizona insurance certificate, and Level 1 physical inspection if MSO/foreign.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Arizona recognizes electronic and remote online notarizations under A.R.S. § 41-371.",
            counties = listOf(
                simpleCounty("Maricopa County", "AZ", "Phoenix", 35L, 0.7, 15L, 2.3, true, "Maricopa County: ADEQ emissions inspection required for gas/diesel vehicles over 5 years old."),
                simpleCounty("Pima County", "AZ", "Tucson", 25L, 0.5, 10L, 2.6, true, "Pima County: Tucson-area ADEQ emissions test required.")
            )
        ),
        // AR
        rule(
            stateCode = "AR",
            stateName = "Arkansas",
            dmvAgencyName = "Arkansas DFA",
            baseRegistrationFeeUsd = 19L,
            firstTimeTitleFeeUsd = 10L,
            replacementTitleFeeUsd = 10L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 6.50,
            tempPermitFeeUsd = 10L,
            tempPermitMaxDays = 30,
            tempPermitRuleName = "AR DFA 30-Day Temporary Transit Tag",
            tempPermitRequirements = "Bill of sale, Arkansas insurance verification, and county personal property tax clearance.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Arkansas RON supported under Ark. Code Ann. § 21-14-101 et seq.",
            counties = listOf(
                simpleCounty("Pulaski County", "AR", "Little Rock", 18L, 1.0, 10L, 1.5),
                simpleCounty("Benton County", "AR", "Bentonville", 15L, 1.0, 8L, 1.0)
            )
        ),
        // CO
        rule(
            stateCode = "CO",
            stateName = "Colorado",
            dmvAgencyName = "Colorado Dept of Revenue",
            baseRegistrationFeeUsd = 32L,
            firstTimeTitleFeeUsd = 8L,
            replacementTitleFeeUsd = 9L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 2.90,
            tempPermitFeeUsd = 7L,
            tempPermitMaxDays = 60,
            tempPermitRuleName = "CO DOR 60-Day Temporary Permit",
            tempPermitRequirements = "Form DR 2395, valid Colorado insurance, and DR 2698 VIN inspection by certified law enforcement.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Colorado remote notarization (C.R.S. § 24-21-514.5) valid for title documents.",
            counties = listOf(
                simpleCounty("Denver County", "CO", "Denver", 28L, 0.0, 15L, 4.81, true, "Denver County: Air Care Colorado emissions test required before permanent registration."),
                simpleCounty("El Paso County", "CO", "Colorado Springs", 20L, 1.23, 10L, 3.12)
            )
        ),
        // CT
        rule(
            stateCode = "CT",
            stateName = "Connecticut",
            dmvAgencyName = "Connecticut DMV",
            baseRegistrationFeeUsd = 120L,
            firstTimeTitleFeeUsd = 25L,
            replacementTitleFeeUsd = 25L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 6.35,
            tempPermitFeeUsd = 21L,
            tempPermitMaxDays = 30,
            tempPermitRuleName = "CT DMV Temporary Registration",
            tempPermitRequirements = "Form H-13B, CT insurance card, and safety/emissions verification at authorized station.",
            onlineNotarySupported = false,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "CT requires physical signatures on title assignments; RON recognized for supporting out-of-state affidavits.",
            counties = listOf(
                simpleCounty("Hartford County", "CT", "Hartford", 25L, 0.0, 15L, 0.0, true, "Hartford County: Connecticut biennial emissions inspection required."),
                simpleCounty("Fairfield County", "CT", "Stamford", 25L, 0.0, 15L, 0.0, true, "Fairfield County: State emissions test compliance mandatory.")
            )
        ),
        // DE
        rule(
            stateCode = "DE",
            stateName = "Delaware",
            dmvAgencyName = "Delaware DMV",
            baseRegistrationFeeUsd = 40L,
            firstTimeTitleFeeUsd = 35L,
            replacementTitleFeeUsd = 25L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 4.25,
            tempPermitFeeUsd = 20L,
            tempPermitMaxDays = 60,
            tempPermitRuleName = "DE DMV 60-Day Temporary Tag",
            tempPermitRequirements = "Delaware insurance, title/MSO, and passage through DMV safety and emissions inspection lane.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Delaware Electronic Notarization (29 Del. C. § 4320) recognized.",
            counties = listOf(
                simpleCounty("New Castle County", "DE", "Wilmington", 20L, 0.0, 10L, 0.0, true, "New Castle County: Mandatory DMV drive-through inspection lane clearance."),
                simpleCounty("Kent County", "DE", "Dover", 15L, 0.0, 8L, 0.0, true, "Kent County: State safety lane inspection required.")
            )
        ),
        // FL
        rule(
            stateCode = "FL",
            stateName = "Florida",
            dmvAgencyName = "Florida FLHSMV",
            baseRegistrationFeeUsd = 225L,
            firstTimeTitleFeeUsd = 77L,
            replacementTitleFeeUsd = 75L,
            replacementStickerFeeUsd = 28L,
            stateTaxPercent = 6.00,
            tempPermitFeeUsd = 15L,
            tempPermitMaxDays = 30,
            tempPermitRuleName = "FL FLHSMV 30-Day Temporary Metal/Paper Tag",
            tempPermitRequirements = "Form HSMV 82040, Florida insurance policy (PIP/PDL), and HSMV 82042 VIN verification.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Florida RON (F.S. Ch. 117 Part II) fully authorized for out-of-state VIN verifications and bills of sale.",
            counties = listOf(
                simpleCounty("Miami-Dade County", "FL", "Miami", 35L, 1.0, 15L, 0.0, true, "Miami-Dade County: Physical HSMV 82042 VIN inspection by officer or licensed dealer."),
                simpleCounty("Orange County", "FL", "Orlando", 30L, 0.5, 12L, 0.0, true, "Orange County: County tax collector VIN verification lane."),
                simpleCounty("Hillsborough County", "FL", "Tampa", 30L, 1.5, 12L, 0.0, true, "Hillsborough County: Physical VIN verification on out-of-state MSO titles.")
            )
        ),
        // GA
        rule(
            stateCode = "GA",
            stateName = "Georgia",
            dmvAgencyName = "Georgia Dept of Revenue",
            baseRegistrationFeeUsd = 20L,
            firstTimeTitleFeeUsd = 18L,
            replacementTitleFeeUsd = 8L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 6.60,
            tempPermitFeeUsd = 10L,
            tempPermitMaxDays = 30,
            tempPermitRuleName = "GA DOR 30-Day Temporary Tag Rule",
            tempPermitRequirements = "Title Ad Valorem Tax (TAVT) estimate paid, Georgia insurance on file, and Form T-22B VIN inspection.",
            onlineNotarySupported = false,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Georgia requires physical in-person witnessing/notarization on vehicle title transfers.",
            counties = listOf(
                simpleCounty("Fulton County", "GA", "Atlanta", 25L, 2.3, 15L, 0.0, true, "Fulton County: Annual Georgia Clean Air Force emissions inspection required."),
                simpleCounty("Gwinnett County", "GA", "Lawrenceville", 20L, 1.0, 10L, 0.0, true, "Gwinnett County: Metro Atlanta emissions test applies.")
            )
        ),
        // HI
        rule(
            stateCode = "HI",
            stateName = "Hawaii",
            dmvAgencyName = "Hawaii County MVR",
            baseRegistrationFeeUsd = 45L,
            firstTimeTitleFeeUsd = 10L,
            replacementTitleFeeUsd = 10L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 4.00,
            tempPermitFeeUsd = 10L,
            tempPermitMaxDays = 30,
            tempPermitRuleName = "HI County MVR Transit Permit",
            tempPermitRequirements = "Valid Hawaii safety inspection certificate (PMVI) and proof of Hawaii motor vehicle insurance.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Hawaii allows remote notarization under HRS § 456-21.",
            counties = listOf(
                simpleCounty("Honolulu County", "HI", "Honolulu", 50L, 0.5, 20L, 0.0, true, "Honolulu County: Periodic Motor Vehicle Inspection (PMVI) certificate required."),
                simpleCounty("Maui County", "HI", "Kahului", 35L, 0.5, 15L, 0.0, true, "Maui County: PMVI safety sticker clearance mandatory.")
            )
        ),
        // ID
        rule(
            stateCode = "ID",
            stateName = "Idaho",
            dmvAgencyName = "Idaho Transportation Dept",
            baseRegistrationFeeUsd = 69L,
            firstTimeTitleFeeUsd = 14L,
            replacementTitleFeeUsd = 14L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 6.00,
            tempPermitFeeUsd = 20L,
            tempPermitMaxDays = 30,
            tempPermitRuleName = "ID ITD 30-Day Temporary Registration",
            tempPermitRequirements = "Bill of sale, Idaho insurance card, and Form ITD 3403 physical VIN inspection.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Idaho remote online notarization supported under Idaho Code § 51-114A.",
            counties = listOf(
                simpleCounty("Ada County", "ID", "Boise", 22L, 0.0, 10L, 0.0, true, "Ada County: Air Quality Board emissions testing required."),
                simpleCounty("Canyon County", "ID", "Nampa", 18L, 0.0, 8L, 0.0, true, "Canyon County: Vehicle emissions test required before renewal.")
            )
        ),
        // IL
        rule(
            stateCode = "IL",
            stateName = "Illinois",
            dmvAgencyName = "Illinois Secretary of State",
            baseRegistrationFeeUsd = 151L,
            firstTimeTitleFeeUsd = 165L,
            replacementTitleFeeUsd = 50L,
            replacementStickerFeeUsd = 20L,
            stateTaxPercent = 6.25,
            tempPermitFeeUsd = 25L,
            tempPermitMaxDays = 90,
            tempPermitRuleName = "IL SOS 90-Day Drive-Away Permit",
            tempPermitRequirements = "Form VSD 190, proof of Illinois liability insurance, and out-of-state title inspection if applicable.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Illinois Electronic Notarization (5 ILCS 312/6-102.5) recognized.",
            counties = listOf(
                simpleCounty("Cook County", "IL", "Chicago", 40L, 1.75, 25L, 1.25, true, "Cook County: Illinois EPA emissions test required; Chicago wheel tax applies."),
                simpleCounty("DuPage County", "IL", "Naperville", 25L, 0.75, 12L, 0.0, true, "DuPage County: Illinois EPA emissions test mandatory.")
            )
        ),
        // IN
        rule(
            stateCode = "IN",
            stateName = "Indiana",
            dmvAgencyName = "Indiana BMV",
            baseRegistrationFeeUsd = 21L,
            firstTimeTitleFeeUsd = 15L,
            replacementTitleFeeUsd = 15L,
            replacementStickerFeeUsd = 10L,
            stateTaxPercent = 7.00,
            tempPermitFeeUsd = 18L,
            tempPermitMaxDays = 45,
            tempPermitRuleName = "IN BMV 45-Day Temporary Tag",
            tempPermitRequirements = "State Form 205, Indiana insurance verification, and physical inspection on Form 39530.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Indiana Remote Online Notarization (IC 33-42-17) supported.",
            counties = listOf(
                simpleCounty("Marion County", "IN", "Indianapolis", 25L, 0.0, 15L, 0.0),
                simpleCounty("Lake County", "IN", "Gary", 20L, 0.0, 10L, 0.0, true, "Lake County: Clean Air vehicle emissions testing required.")
            )
        ),
        // IA
        rule(
            stateCode = "IA",
            stateName = "Iowa",
            dmvAgencyName = "Iowa DOT",
            baseRegistrationFeeUsd = 55L,
            firstTimeTitleFeeUsd = 25L,
            replacementTitleFeeUsd = 25L,
            replacementStickerFeeUsd = 10L,
            stateTaxPercent = 5.00,
            tempPermitFeeUsd = 10L,
            tempPermitMaxDays = 30,
            tempPermitRuleName = "IA DOT 30-Day Transit Tag",
            tempPermitRequirements = "Form 411007, Iowa liability insurance, and county sheriff inspection if custom/reconstructed.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Iowa RON (Iowa Code Ch. 9B) accepted for titling packets.",
            counties = listOf(
                simpleCounty("Polk County", "IA", "Des Moines", 20L, 1.0, 10L, 1.0),
                simpleCounty("Linn County", "IA", "Cedar Rapids", 16L, 1.0, 8L, 1.0)
            )
        ),
        // KS
        rule(
            stateCode = "KS",
            stateName = "Kansas",
            dmvAgencyName = "Kansas Dept of Revenue",
            baseRegistrationFeeUsd = 40L,
            firstTimeTitleFeeUsd = 10L,
            replacementTitleFeeUsd = 10L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 6.50,
            tempPermitFeeUsd = 13L,
            tempPermitMaxDays = 60,
            tempPermitRuleName = "KS DOR 60-Day Temporary Permit",
            tempPermitRequirements = "Form TR-212a, proof of Kansas insurance, and Kansas Highway Patrol (MVE-1) inspection.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Kansas RON supported under K.S.A. 53-5a01 et seq.",
            counties = listOf(
                simpleCounty("Sedgwick County", "KS", "Wichita", 22L, 1.0, 10L, 0.0, true, "Sedgwick County: MVE-1 VIN inspection at KHP station."),
                simpleCounty("Johnson County", "KS", "Overland Park", 24L, 1.25, 12L, 1.0, true, "Johnson County: KHP VIN verification required.")
            )
        ),
        // KY
        rule(
            stateCode = "KY",
            stateName = "Kentucky",
            dmvAgencyName = "Kentucky Transportation Cab",
            baseRegistrationFeeUsd = 25L,
            firstTimeTitleFeeUsd = 9L,
            replacementTitleFeeUsd = 6L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 6.00,
            tempPermitFeeUsd = 10L,
            tempPermitMaxDays = 60,
            tempPermitRuleName = "KY 60-Day Temporary Tag Rule",
            tempPermitRequirements = "Notarized Form TC 96-182, proof of Kentucky insurance, and Sheriff inspection for out-of-state/MSO.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Kentucky RON (KRS 423.455) supported for notarized title applications and affidavits.",
            counties = listOf(
                simpleCounty("Jefferson County", "KY", "Louisville", 24L, 0.0, 12L, 0.0, true, "Jefferson County: County Sheriff physical VIN inspection required."),
                simpleCounty("Fayette County", "KY", "Lexington", 20L, 0.0, 10L, 0.0, true, "Fayette County: Sheriff VIN verification mandatory.")
            )
        ),
        // ME
        rule(
            stateCode = "ME",
            stateName = "Maine",
            dmvAgencyName = "Maine Bureau of Motor Veh",
            baseRegistrationFeeUsd = 35L,
            firstTimeTitleFeeUsd = 33L,
            replacementTitleFeeUsd = 33L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 5.50,
            tempPermitFeeUsd = 12L,
            tempPermitMaxDays = 14,
            tempPermitRuleName = "ME BMV 14-Day Transit Permit",
            tempPermitRequirements = "Form MVT-2, proof of Maine insurance, and annual state safety inspection sticker.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Maine RON recognized under 4 M.R.S. § 1901 et seq.",
            counties = listOf(
                simpleCounty("Cumberland County", "ME", "Portland", 25L, 0.0, 15L, 0.0, true, "Cumberland County: Annual Maine safety inspection within 10 days."),
                simpleCounty("Penobscot County", "ME", "Bangor", 18L, 0.0, 10L, 0.0, true, "Penobscot County: State safety inspection sticker required.")
            )
        ),
        // MD
        rule(
            stateCode = "MD",
            stateName = "Maryland",
            dmvAgencyName = "Maryland MVA",
            baseRegistrationFeeUsd = 135L,
            firstTimeTitleFeeUsd = 100L,
            replacementTitleFeeUsd = 20L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 6.00,
            tempPermitFeeUsd = 20L,
            tempPermitMaxDays = 30,
            tempPermitRuleName = "MD MVA 30-Day Temporary Registration",
            tempPermitRequirements = "Form VR-005, Maryland insurance policy, and Maryland Safety Inspection Certificate.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Maryland RON (Md. Code Ann., State Gov't § 18-201) valid for bill of sale and title transfers.",
            counties = listOf(
                simpleCounty("Montgomery County", "MD", "Bethesda", 35L, 0.0, 15L, 0.0, true, "Montgomery County: Maryland Safety Inspection certificate mandatory."),
                simpleCounty("Baltimore County", "MD", "Baltimore", 30L, 0.0, 15L, 0.0, true, "Baltimore County: State safety certificate required.")
            )
        ),
        // MA
        rule(
            stateCode = "MA",
            stateName = "Massachusetts",
            dmvAgencyName = "Massachusetts RMV",
            baseRegistrationFeeUsd = 60L,
            firstTimeTitleFeeUsd = 75L,
            replacementTitleFeeUsd = 25L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 6.25,
            tempPermitFeeUsd = 20L,
            tempPermitMaxDays = 7,
            tempPermitRuleName = "MA RMV 7-Day Transfer Grace Rule",
            tempPermitRequirements = "Form RMV-1 with insurance agent stamp, bill of sale, and state safety/emissions inspection within 7 days.",
            onlineNotarySupported = false,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "MA requires insurance company electronic verification stamp on Form RMV-1 before registry counter visit.",
            counties = listOf(
                simpleCounty("Suffolk County", "MA", "Boston", 30L, 0.0, 20L, 0.0, true, "Suffolk County: Massachusetts vehicle safety and emissions inspection within 7 days."),
                simpleCounty("Middlesex County", "MA", "Cambridge", 25L, 0.0, 15L, 0.0, true, "Middlesex County: State safety/emissions sticker required.")
            )
        ),
        // MI
        rule(
            stateCode = "MI",
            stateName = "Michigan",
            dmvAgencyName = "Michigan Secretary of State",
            baseRegistrationFeeUsd = 120L,
            firstTimeTitleFeeUsd = 15L,
            replacementTitleFeeUsd = 15L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 6.00,
            tempPermitFeeUsd = 20L,
            tempPermitMaxDays = 30,
            tempPermitRuleName = "MI SOS 30-Day Temporary Permit",
            tempPermitRequirements = "Form TR-11L, proof of Michigan No-Fault insurance, and police VIN inspection if custom/reconstructed.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Michigan RON (MCL 55.285) recognized for remote title and ownership assignment.",
            counties = listOf(
                simpleCounty("Wayne County", "MI", "Detroit", 35L, 0.0, 15L, 0.0),
                simpleCounty("Oakland County", "MI", "Troy", 25L, 0.0, 10L, 0.0)
            )
        ),
        // MN
        rule(
            stateCode = "MN",
            stateName = "Minnesota",
            dmvAgencyName = "Minnesota DVS",
            baseRegistrationFeeUsd = 46L,
            firstTimeTitleFeeUsd = 11L,
            replacementTitleFeeUsd = 10L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 6.875,
            tempPermitFeeUsd = 15L,
            tempPermitMaxDays = 21,
            tempPermitRuleName = "MN DVS 21-Day Temporary Permit",
            tempPermitRequirements = "Form PS2000, Minnesota insurance declaration, and DVS VIN inspection for custom or foreign MSO.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Minnesota RON (Minn. Stat. § 358.645) supported.",
            counties = listOf(
                simpleCounty("Hennepin County", "MN", "Minneapolis", 30L, 0.15, 15L, 0.5),
                simpleCounty("Ramsey County", "MN", "Saint Paul", 25L, 0.15, 12L, 0.5)
            )
        ),
        // MS
        rule(
            stateCode = "MS",
            stateName = "Mississippi",
            dmvAgencyName = "Mississippi Dept of Revenue",
            baseRegistrationFeeUsd = 14L,
            firstTimeTitleFeeUsd = 10L,
            replacementTitleFeeUsd = 9L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 5.00,
            tempPermitFeeUsd = 13L,
            tempPermitMaxDays = 7,
            tempPermitRuleName = "MS DOR 7-Day In-Transit Tag",
            tempPermitRequirements = "Form 78-002, proof of Mississippi liability insurance, and bill of sale.",
            onlineNotarySupported = false,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Mississippi requires in-person notarization on designated title assignment forms.",
            counties = listOf(
                simpleCounty("Hinds County", "MS", "Jackson", 20L, 0.0, 10L, 1.0),
                simpleCounty("Harrison County", "MS", "Gulfport", 18L, 0.0, 8L, 0.0)
            )
        ),
        // MO
        rule(
            stateCode = "MO",
            stateName = "Missouri",
            dmvAgencyName = "Missouri Dept of Revenue",
            baseRegistrationFeeUsd = 30L,
            firstTimeTitleFeeUsd = 15L,
            replacementTitleFeeUsd = 15L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 4.225,
            tempPermitFeeUsd = 11L,
            tempPermitMaxDays = 30,
            tempPermitRuleName = "MO DOR 30-Day Temporary Permit",
            tempPermitRequirements = "Notarized Form DOR-108, Missouri insurance card, and safety/ID/OD inspection certificate.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Missouri RON (RSMo § 486.1100) supported for notarized title applications.",
            counties = listOf(
                simpleCounty("Saint Louis County", "MO", "St. Louis", 28L, 0.27, 15L, 4.23, true, "Saint Louis County: Gateway Clean Air emissions and safety inspection required."),
                simpleCounty("Jackson County", "MO", "Kansas City", 22L, 1.25, 12L, 3.25, true, "Jackson County: Missouri vehicle safety inspection required.")
            )
        ),
        // MT
        rule(
            stateCode = "MT",
            stateName = "Montana",
            dmvAgencyName = "Montana MVD",
            baseRegistrationFeeUsd = 87L,
            firstTimeTitleFeeUsd = 12L,
            replacementTitleFeeUsd = 10L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 0.00,
            tempPermitFeeUsd = 20L,
            tempPermitMaxDays = 40,
            tempPermitRuleName = "MT MVD 40-Day Temporary Registration",
            tempPermitRequirements = "Notarized Form MV1, proof of Montana insurance, and Stage 1 VIN inspection for out-of-state.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Montana RON (MCA 1-5-615) recognized for remote vehicle titling and business LLC registrations.",
            counties = listOf(
                simpleCounty("Yellowstone County", "MT", "Billings", 20L, 0.0, 10L, 0.0, true, "Yellowstone County: Stage 1 physical VIN verification."),
                simpleCounty("Missoula County", "MT", "Missoula", 20L, 0.0, 10L, 0.0, true, "Missoula County: Physical VIN verification required.")
            )
        ),
        // NE
        rule(
            stateCode = "NE",
            stateName = "Nebraska",
            dmvAgencyName = "Nebraska DMV",
            baseRegistrationFeeUsd = 15L,
            firstTimeTitleFeeUsd = 10L,
            replacementTitleFeeUsd = 10L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 5.50,
            tempPermitFeeUsd = 25L,
            tempPermitMaxDays = 30,
            tempPermitRuleName = "NE DMV 30-Day In-Transit Tag",
            tempPermitRequirements = "Form RV-707, proof of Nebraska insurance, and County Sheriff inspection certificate.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Nebraska RON (Neb. Rev. Stat. § 64-401) supported.",
            counties = listOf(
                simpleCounty("Douglas County", "NE", "Omaha", 24L, 0.5, 12L, 1.5, true, "Douglas County: Sheriff physical VIN verification required."),
                simpleCounty("Lancaster County", "NE", "Lincoln", 20L, 0.0, 10L, 1.75, true, "Lancaster County: Sheriff VIN inspection mandatory.")
            )
        ),
        // NV
        rule(
            stateCode = "NV",
            stateName = "Nevada",
            dmvAgencyName = "Nevada DMV",
            baseRegistrationFeeUsd = 33L,
            firstTimeTitleFeeUsd = 28L,
            replacementTitleFeeUsd = 20L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 8.25,
            tempPermitFeeUsd = 10L,
            tempPermitMaxDays = 30,
            tempPermitRuleName = "NV DMV 30-Day Movement Permit",
            tempPermitRequirements = "Form VP 222, Nevada insurance certificate, and Form VP 015 VIN inspection at DMV station.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Nevada RON (NRS 240.181) supported for title transactions.",
            counties = listOf(
                simpleCounty("Clark County", "NV", "Las Vegas", 35L, 0.125, 15L, 0.0, true, "Clark County: Nevada emissions inspection and DMV drive-through VIN verification."),
                simpleCounty("Washoe County", "NV", "Reno", 28L, 0.0, 12L, 0.0, true, "Washoe County: Smog check required.")
            )
        ),
        // NH
        rule(
            stateCode = "NH",
            stateName = "New Hampshire",
            dmvAgencyName = "New Hampshire DMV",
            baseRegistrationFeeUsd = 31L,
            firstTimeTitleFeeUsd = 25L,
            replacementTitleFeeUsd = 25L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 0.00,
            tempPermitFeeUsd = 10L,
            tempPermitMaxDays = 20,
            tempPermitRuleName = "NH DMV 20-Day Temporary Plate",
            tempPermitRequirements = "Form TDMV 23, bill of sale, and safety/OBD-II inspection within 10 days of registration.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "New Hampshire RON (RSA 456-B) recognized.",
            counties = listOf(
                simpleCounty("Hillsborough County", "NH", "Manchester", 22L, 0.0, 12L, 0.0, true, "Hillsborough County: State safety and emissions inspection within 10 days."),
                simpleCounty("Rockingham County", "NH", "Nashua", 20L, 0.0, 10L, 0.0, true, "Rockingham County: Annual safety inspection sticker.")
            )
        ),
        // NJ
        rule(
            stateCode = "NJ",
            stateName = "New Jersey",
            dmvAgencyName = "New Jersey MVC",
            baseRegistrationFeeUsd = 47L,
            firstTimeTitleFeeUsd = 60L,
            replacementTitleFeeUsd = 60L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 6.625,
            tempPermitFeeUsd = 15L,
            tempPermitMaxDays = 30,
            tempPermitRuleName = "NJ MVC 30-Day Temporary Tag",
            tempPermitRequirements = "Form OS/SS-UTA, New Jersey insurance card, and MVC initial inspection decal.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "New Jersey RON (N.J.S.A. 52:7-10.10) recognized for ownership transfer affidavits.",
            counties = listOf(
                simpleCounty("Essex County", "NJ", "Newark", 30L, 0.0, 15L, 0.0, true, "Essex County: NJ MVC state inspection facility inspection decal."),
                simpleCounty("Bergen County", "NJ", "Hackensack", 25L, 0.0, 12L, 0.0, true, "Bergen County: State emissions inspection lane.")
            )
        ),
        // NM
        rule(
            stateCode = "NM",
            stateName = "New Mexico",
            dmvAgencyName = "New Mexico MVD",
            baseRegistrationFeeUsd = 35L,
            firstTimeTitleFeeUsd = 10L,
            replacementTitleFeeUsd = 10L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 4.00,
            tempPermitFeeUsd = 10L,
            tempPermitMaxDays = 30,
            tempPermitRuleName = "NM MVD 30-Day Temporary Permit",
            tempPermitRequirements = "Form MVD-10002, proof of New Mexico insurance, and MVD physical VIN inspection.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "New Mexico RON (NMSA 1978 § 14-14A-1 et seq.) supported.",
            counties = listOf(
                simpleCounty("Bernalillo County", "NM", "Albuquerque", 25L, 1.3125, 12L, 2.5625, true, "Bernalillo County: Air Care emissions testing required in Albuquerque."),
                simpleCounty("Santa Fe County", "NM", "Santa Fe", 20L, 1.0, 10L, 2.125)
            )
        ),
        // NC
        rule(
            stateCode = "NC",
            stateName = "North Carolina",
            dmvAgencyName = "North Carolina DMV",
            baseRegistrationFeeUsd = 39L,
            firstTimeTitleFeeUsd = 56L,
            replacementTitleFeeUsd = 22L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 3.00,
            tempPermitFeeUsd = 10L,
            tempPermitMaxDays = 10,
            tempPermitRuleName = "NC 10-Day Temporary Transit Tag",
            tempPermitRequirements = "Form MVR-1, Highway Use Tax (HUT) calculation, notarized seller title assignment, and NC insurance.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "North Carolina Emergency Video Notarization / Electronic Notary (N.C.G.S. § 10B-134) supported.",
            counties = listOf(
                simpleCounty("Wake County", "NC", "Raleigh", 28L, 0.5, 15L, 0.0, true, "Wake County: Annual safety and emissions inspection required prior to plate issuance."),
                simpleCounty("Mecklenburg County", "NC", "Charlotte", 30L, 0.5, 15L, 0.0, true, "Mecklenburg County: Safety/emissions inspection required.")
            )
        ),
        // ND
        rule(
            stateCode = "ND",
            stateName = "North Dakota",
            dmvAgencyName = "North Dakota DOT",
            baseRegistrationFeeUsd = 49L,
            firstTimeTitleFeeUsd = 5L,
            replacementTitleFeeUsd = 5L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 5.00,
            tempPermitFeeUsd = 10L,
            tempPermitMaxDays = 30,
            tempPermitRuleName = "ND DOT 30-Day Temporary Registration",
            tempPermitRequirements = "Form SFN 2872, proof of ND insurance, and physical VIN inspection on foreign titles.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "North Dakota RON (N.D.C.C. § 44-06.1-01) recognized.",
            counties = listOf(
                simpleCounty("Cass County", "ND", "Fargo", 20L, 0.0, 10L, 2.0),
                simpleCounty("Burleigh County", "ND", "Bismarck", 16L, 0.0, 8L, 1.5)
            )
        ),
        // OH
        rule(
            stateCode = "OH",
            stateName = "Ohio",
            dmvAgencyName = "Ohio BMV",
            baseRegistrationFeeUsd = 35L,
            firstTimeTitleFeeUsd = 15L,
            replacementTitleFeeUsd = 15L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 5.75,
            tempPermitFeeUsd = 20L,
            tempPermitMaxDays = 45,
            tempPermitRuleName = "OH BMV 45-Day Temporary Tag",
            tempPermitRequirements = "Notarized Form BMV 3774, proof of Ohio financial responsibility, and BMV out-of-state VIN inspection.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Ohio Remote Online Notarization (R.C. 147.60 et seq.) supported for title transfer applications.",
            counties = listOf(
                simpleCounty("Franklin County", "OH", "Columbus", 30L, 1.25, 15L, 0.0),
                simpleCounty("Cuyahoga County", "OH", "Cleveland", 30L, 2.25, 15L, 0.0, true, "Cuyahoga County: E-Check emissions testing required for vehicles 4–25 years old.")
            )
        ),
        // OK
        rule(
            stateCode = "OK",
            stateName = "Oklahoma",
            dmvAgencyName = "Oklahoma Tax Commission",
            baseRegistrationFeeUsd = 96L,
            firstTimeTitleFeeUsd = 11L,
            replacementTitleFeeUsd = 11L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 3.25,
            tempPermitFeeUsd = 10L,
            tempPermitMaxDays = 30,
            tempPermitRuleName = "OK 30-Day Temporary Tag",
            tempPermitRequirements = "Notarized Form 701-6, Oklahoma insurance verification, and physical VIN inspection by tag agent.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Oklahoma Remote Online Notary (49 O.S. § 201) recognized.",
            counties = listOf(
                simpleCounty("Oklahoma County", "OK", "Oklahoma City", 25L, 0.0, 15L, 4.125, true, "Oklahoma County: Physical VIN verification at licensed motor license agency."),
                simpleCounty("Tulsa County", "OK", "Tulsa", 22L, 0.367, 12L, 3.65, true, "Tulsa County: Motor license agent VIN verification.")
            )
        ),
        // OR
        rule(
            stateCode = "OR",
            stateName = "Oregon",
            dmvAgencyName = "Oregon DMV",
            baseRegistrationFeeUsd = 126L,
            firstTimeTitleFeeUsd = 101L,
            replacementTitleFeeUsd = 101L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 0.50,
            tempPermitFeeUsd = 35L,
            tempPermitMaxDays = 21,
            tempPermitRuleName = "OR DMV 21-Day Trip Permit",
            tempPermitRequirements = "Form 735-226, Oregon insurance policy, and DEQ emissions testing in Portland/Medford areas.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Oregon Remote Online Notarization (ORS 194.277) valid.",
            counties = listOf(
                simpleCounty("Multnomah County", "OR", "Portland", 38L, 0.0, 20L, 0.0, true, "Multnomah County: DEQ Clean Air emissions inspection required."),
                simpleCounty("Lane County", "OR", "Eugene", 25L, 0.0, 10L, 0.0)
            )
        ),
        // PA
        rule(
            stateCode = "PA",
            stateName = "Pennsylvania",
            dmvAgencyName = "Pennsylvania PennDOT",
            baseRegistrationFeeUsd = 45L,
            firstTimeTitleFeeUsd = 67L,
            replacementTitleFeeUsd = 67L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 6.00,
            tempPermitFeeUsd = 35L,
            tempPermitMaxDays = 90,
            tempPermitRuleName = "PA PennDOT 90-Day In-Transit Tag",
            tempPermitRequirements = "Notarized Form MV-1, Pennsylvania insurance card, and state safety/emissions inspection within 10 days.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Pennsylvania Remote Online Notarization (57 Pa.C.S. § 301) supported for titling documents.",
            counties = listOf(
                simpleCounty("Philadelphia County", "PA", "Philadelphia", 35L, 2.0, 20L, 0.0, true, "Philadelphia County: Annual PennDOT safety and emissions inspection within 10 days."),
                simpleCounty("Allegheny County", "PA", "Pittsburgh", 30L, 1.0, 15L, 0.0, true, "Allegheny County: Annual PennDOT safety/emissions test required.")
            )
        ),
        // RI
        rule(
            stateCode = "RI",
            stateName = "Rhode Island",
            dmvAgencyName = "Rhode Island DMV",
            baseRegistrationFeeUsd = 30L,
            firstTimeTitleFeeUsd = 53L,
            replacementTitleFeeUsd = 53L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 7.00,
            tempPermitFeeUsd = 20L,
            tempPermitMaxDays = 20,
            tempPermitRuleName = "RI DMV 20-Day Temporary Plate",
            tempPermitRequirements = "Form TR-1, Rhode Island insurance card, and VIN verification at local police department.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Rhode Island RON (R.I. Gen. Laws § 42-30.1-12.2) accepted.",
            counties = listOf(
                simpleCounty("Providence County", "RI", "Providence", 25L, 0.0, 15L, 0.0, true, "Providence County: Local police department physical VIN check."),
                simpleCounty("Kent County", "RI", "Warwick", 20L, 0.0, 10L, 0.0, true, "Kent County: Police VIN verification required.")
            )
        ),
        // SC
        rule(
            stateCode = "SC",
            stateName = "South Carolina",
            dmvAgencyName = "South Carolina SCDMV",
            baseRegistrationFeeUsd = 40L,
            firstTimeTitleFeeUsd = 15L,
            replacementTitleFeeUsd = 15L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 5.00,
            tempPermitFeeUsd = 10L,
            tempPermitMaxDays = 45,
            tempPermitRuleName = "SC SCDMV 45-Day Temporary Plate",
            tempPermitRequirements = "Form 400, Infrastructure Maintenance Fee (IMF cap $500), and SC liability insurance.",
            onlineNotarySupported = false,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "South Carolina requires wet-ink signatures on Form 400 applications.",
            counties = listOf(
                simpleCounty("Richland County", "SC", "Columbia", 20L, 1.0, 10L, 0.0),
                simpleCounty("Charleston County", "SC", "Charleston", 25L, 2.0, 12L, 0.0)
            )
        ),
        // SD
        rule(
            stateCode = "SD",
            stateName = "South Dakota",
            dmvAgencyName = "South Dakota Dept of Revenue",
            baseRegistrationFeeUsd = 36L,
            firstTimeTitleFeeUsd = 10L,
            replacementTitleFeeUsd = 10L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 4.00,
            tempPermitFeeUsd = 10L,
            tempPermitMaxDays = 30,
            tempPermitRuleName = "SD 30-Day Temporary Permit",
            tempPermitRequirements = "Form MV-608, proof of SD insurance, and 4% motor vehicle excise tax calculation.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "South Dakota Remote Notarization (SDCL § 18-1-11.1) supported.",
            counties = listOf(
                simpleCounty("Minnehaha County", "SD", "Sioux Falls", 20L, 0.0, 10L, 2.0),
                simpleCounty("Pennington County", "SD", "Rapid City", 18L, 0.0, 8L, 2.0)
            )
        ),
        // TN
        rule(
            stateCode = "TN",
            stateName = "Tennessee",
            dmvAgencyName = "Tennessee Dept of Revenue",
            baseRegistrationFeeUsd = 27L,
            firstTimeTitleFeeUsd = 14L,
            replacementTitleFeeUsd = 14L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 7.00,
            tempPermitFeeUsd = 10L,
            tempPermitMaxDays = 30,
            tempPermitRuleName = "TN 30-Day Temporary Tag",
            tempPermitRequirements = "Form RV-F1315201, Tennessee insurance verification, and county clerk title filing.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Tennessee Remote Online Notary (TCA § 8-16-301) valid.",
            counties = listOf(
                simpleCounty("Davidson County", "TN", "Nashville", 28L, 2.25, 15L, 0.0),
                simpleCounty("Shelby County", "TN", "Memphis", 28L, 2.75, 15L, 0.0)
            )
        ),
        // UT
        rule(
            stateCode = "UT",
            stateName = "Utah",
            dmvAgencyName = "Utah DMV",
            baseRegistrationFeeUsd = 44L,
            firstTimeTitleFeeUsd = 6L,
            replacementTitleFeeUsd = 6L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 6.85,
            tempPermitFeeUsd = 12L,
            tempPermitMaxDays = 45,
            tempPermitRuleName = "UT DMV 45-Day Temporary Permit",
            tempPermitRequirements = "Form TC-656, Utah insurance policy, and safety/emissions check in urban counties.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Utah Remote Notarization (Utah Code § 46-1-1) recognized.",
            counties = listOf(
                simpleCounty("Salt Lake County", "UT", "Salt Lake City", 30L, 0.5, 15L, 0.0, true, "Salt Lake County: County emissions testing required on vehicles <=6 years old."),
                simpleCounty("Utah County", "UT", "Provo", 22L, 0.35, 10L, 0.0, true, "Utah County: Emissions test mandatory.")
            )
        ),
        // VT
        rule(
            stateCode = "VT",
            stateName = "Vermont",
            dmvAgencyName = "Vermont DMV",
            baseRegistrationFeeUsd = 76L,
            firstTimeTitleFeeUsd = 42L,
            replacementTitleFeeUsd = 42L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 6.00,
            tempPermitFeeUsd = 10L,
            tempPermitMaxDays = 60,
            tempPermitRuleName = "VT DMV 60-Day Temporary Plate",
            tempPermitRequirements = "Form TA-VD-119, Vermont insurance card, and annual state safety inspection sticker.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Vermont Remote Online Notarization (26 V.S.A. § 5301) supported.",
            counties = listOf(
                simpleCounty("Chittenden County", "VT", "Burlington", 25L, 0.0, 15L, 1.0, true, "Chittenden County: Vermont annual safety inspection within 15 days."),
                simpleCounty("Washington County", "VT", "Montpelier", 20L, 0.0, 10L, 0.0, true, "Washington County: State safety inspection sticker required.")
            )
        ),
        // VA
        rule(
            stateCode = "VA",
            stateName = "Virginia",
            dmvAgencyName = "Virginia DMV",
            baseRegistrationFeeUsd = 41L,
            firstTimeTitleFeeUsd = 15L,
            replacementTitleFeeUsd = 15L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 4.15,
            tempPermitFeeUsd = 10L,
            tempPermitMaxDays = 30,
            tempPermitRuleName = "VA DMV 30-Day Trip Permit",
            tempPermitRequirements = "Form VSA 17A, Virginia insurance certificate, and annual Virginia safety inspection sticker.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Virginia pioneered Remote Online Notarization (Va. Code § 47.1-1 et seq.) and accepts digital notarizations.",
            counties = listOf(
                simpleCounty("Fairfax County", "VA", "Fairfax", 33L, 0.0, 15L, 0.0, true, "Fairfax County: Northern Virginia Air Check Virginia emissions test and annual safety inspection."),
                simpleCounty("Richmond City", "VA", "Richmond", 25L, 0.0, 12L, 0.0, true, "Richmond: Annual Virginia safety inspection required.")
            )
        ),
        // WV
        rule(
            stateCode = "WV",
            stateName = "West Virginia",
            dmvAgencyName = "West Virginia DMV",
            baseRegistrationFeeUsd = 52L,
            firstTimeTitleFeeUsd = 15L,
            replacementTitleFeeUsd = 15L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 6.00,
            tempPermitFeeUsd = 10L,
            tempPermitMaxDays = 60,
            tempPermitRuleName = "WV DMV 60-Day Temporary Registration",
            tempPermitRequirements = "Form DMV-1-TR, proof of WV insurance, and annual state safety inspection sticker.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "West Virginia RON (W. Va. Code § 39-4-1 et seq.) recognized.",
            counties = listOf(
                simpleCounty("Kanawha County", "WV", "Charleston", 22L, 0.0, 12L, 0.5, true, "Kanawha County: Annual West Virginia safety inspection sticker within 10 days."),
                simpleCounty("Monongalia County", "WV", "Morgantown", 20L, 0.0, 10L, 0.0, true, "Monongalia County: State safety inspection sticker required.")
            )
        ),
        // WI
        rule(
            stateCode = "WI",
            stateName = "Wisconsin",
            dmvAgencyName = "Wisconsin DOT",
            baseRegistrationFeeUsd = 85L,
            firstTimeTitleFeeUsd = 165L,
            replacementTitleFeeUsd = 20L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 5.00,
            tempPermitFeeUsd = 10L,
            tempPermitMaxDays = 90,
            tempPermitRuleName = "WI DOT 90-Day Temporary Plate",
            tempPermitRequirements = "Form MV1, proof of Wisconsin liability insurance, and emissions inspection in 7 SE counties.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Wisconsin Remote Online Notarization (Wis. Stat. § 140.145) supported.",
            counties = listOf(
                simpleCounty("Milwaukee County", "WI", "Milwaukee", 35L, 0.9, 15L, 0.0, true, "Milwaukee County: Wisconsin Clean Air emissions test required."),
                simpleCounty("Dane County", "WI", "Madison", 28L, 0.5, 12L, 0.0)
            )
        ),
        // WY
        rule(
            stateCode = "WY",
            stateName = "Wyoming",
            dmvAgencyName = "Wyoming County Clerk",
            baseRegistrationFeeUsd = 30L,
            firstTimeTitleFeeUsd = 15L,
            replacementTitleFeeUsd = 15L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 4.00,
            tempPermitFeeUsd = 10L,
            tempPermitMaxDays = 60,
            tempPermitRuleName = "WY 60-Day Temporary Permit",
            tempPermitRequirements = "Notarized Form MV-300, proof of Wyoming insurance, and physical VIN inspection by law enforcement.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "Wyoming Remote Online Notary (Wyo. Stat. § 32-3-101 et seq.) recognized.",
            counties = listOf(
                simpleCounty("Laramie County", "WY", "Cheyenne", 20L, 2.0, 10L, 0.0, true, "Laramie County: Physical VIN verification by Wyoming peace officer."),
                simpleCounty("Natrona County", "WY", "Casper", 18L, 1.0, 8L, 0.0, true, "Natrona County: Peace officer physical VIN inspection.")
            )
        ),
        // DC
        rule(
            stateCode = "DC",
            stateName = "District of Columbia",
            dmvAgencyName = "District of Columbia DMV",
            baseRegistrationFeeUsd = 72L,
            firstTimeTitleFeeUsd = 26L,
            replacementTitleFeeUsd = 26L,
            replacementStickerFeeUsd = 5L,
            stateTaxPercent = 6.00,
            tempPermitFeeUsd = 13L,
            tempPermitMaxDays = 45,
            tempPermitRuleName = "DC DMV 45-Day Temporary Registration",
            tempPermitRequirements = "Certificate of Title application, DC insurance card, and DC DMV Inspection Station certification.",
            onlineNotarySupported = true,
            onlineNotaryFeeUsd = 25L,
            onlineNotaryRuleSummary = "DC RON (D.C. Code § 1-1231.01) supported for title filings.",
            counties = listOf(
                simpleCounty("District of Columbia", "DC", "Washington DC", 35L, 0.0, 15L, 0.0, true, "DC: DC DMV Inspection Station emissions/safety certification mandatory.")
            )
        )
    )
}
