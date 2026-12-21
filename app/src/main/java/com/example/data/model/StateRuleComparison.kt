package com.example.data.model

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

enum class ComparisonAlertSeverity {
    POSITIVE,
    INFO,
    WARNING
}

data class ComparisonAlert(
    val id: String,
    val title: String,
    val detail: String,
    val severity: ComparisonAlertSeverity
)

data class ComparisonRow(
    val label: String,
    val originValue: String,
    val destinationValue: String,
    val highlightDifference: Boolean = false
)

data class StateRuleComparisonResult(
    val originRule: StateRegistrationRule,
    val destinationRule: StateRegistrationRule,
    val destinationCounty: CountyFeeRule,
    val destinationCity: CityRule,
    val originProfile: StateStatutoryProfile,
    val destinationProfile: StateStatutoryProfile,
    val modelYear: Int?,
    val odometerEvaluation: FederalOdometerEvaluation,
    val salePriceUsd: Long,
    val taxRateDeltaPercent: Double,
    val estimatedDestStateTaxUsd: Long,
    val estimatedDestTotalTaxUsd: Long,
    val estimatedDestClosingFeesUsd: Long,
    val notaryConflictDetected: Boolean,
    val requiresNotaryBlockInBinder: Boolean,
    val alerts: List<ComparisonAlert>,
    val rows: List<ComparisonRow>
)

data class ClosingWizardStepItem(
    val id: String,
    val title: String,
    val detail: String,
    val authorityRef: String,
    val criticalWarning: Boolean = false
)

object StateRuleComparisonEngine {

    fun compare(
        originStateCode: String,
        destinationStateCode: String,
        destinationCountyName: String = "",
        destinationCityName: String = "",
        vehicleTitle: String = "",
        explicitModelYear: Int? = null,
        salePriceUsd: Long = 18_000L
    ): StateRuleComparisonResult {
        val originRule = JurisdictionRegistrationEngine.stateRule(originStateCode)
        val destRule = JurisdictionRegistrationEngine.stateRule(destinationStateCode)
        val destCounty = JurisdictionRegistrationEngine.resolveCounty(destRule, destinationCountyName)
        val destCity = JurisdictionRegistrationEngine.resolveCity(destCounty, destinationCityName)
        val originProfile = StatutoryTitlingCatalog.profileFor(originRule.stateCode)
        val destProfile = StatutoryTitlingCatalog.profileFor(destRule.stateCode)

        val inferredYear = explicitModelYear ?: StatutoryTitlingCatalog.extractModelYear(vehicleTitle)
        val odoEval = StatutoryTitlingCatalog.evaluateFederalOdometer(inferredYear)
        val safePrice = salePriceUsd.coerceAtLeast(0L)
        val isCrossState = !originRule.stateCode.equals(destRule.stateCode, ignoreCase = true)

        val taxDelta = destRule.stateTaxPercent - originRule.stateTaxPercent
        val destCombinedTaxPct = destRule.stateTaxPercent + destCounty.countyTaxPercent + destCity.cityTaxPercent
        val destStateTaxUsd = (safePrice * (destRule.stateTaxPercent / 100.0)).roundToLong()
        val destTotalTaxUsd = (safePrice * (destCombinedTaxPct / 100.0)).roundToLong()
        val destBaseFeesUsd = destRule.firstTimeTitleFeeUsd +
            destRule.baseRegistrationFeeUsd +
            destCounty.countyFeeUsd +
            destCity.cityFeeUsd
        val destClosingFeesUsd = destBaseFeesUsd + destTotalTaxUsd

        val notaryConflict = originProfile.requiresMandatoryNotary != destProfile.requiresMandatoryNotary
        val requiresNotaryBlock = originProfile.requiresMandatoryNotary || destProfile.requiresMandatoryNotary

        val alerts = buildList {
            if (isCrossState && destProfile.requiresMandatoryNotary && !originProfile.requiresMandatoryNotary) {
                add(
                    ComparisonAlert(
                        id = "notary_conflict_dest",
                        title = "Notary Conflict: ${destRule.stateCode} Requires Notarization",
                        detail = "${originRule.stateCode} does not mandate notarization on standard transfers, but ${destRule.stateCode} requires ${destProfile.notarizationMandate.badgeLabel}. Do not pre-sign the title.",
                        severity = ComparisonAlertSeverity.WARNING
                    )
                )
            } else if (isCrossState && originProfile.requiresMandatoryNotary && !destProfile.requiresMandatoryNotary) {
                add(
                    ComparisonAlert(
                        id = "notary_conflict_origin",
                        title = "Origin Notary Rule: ${originRule.stateCode} Seller Sign-Off",
                        detail = "${originRule.stateCode} titles typically require notarization to release ownership even when titling in ${destRule.stateCode}. Have seller sign before a notary.",
                        severity = ComparisonAlertSeverity.WARNING
                    )
                )
            } else if (requiresNotaryBlock) {
                add(
                    ComparisonAlert(
                        id = "notary_required",
                        title = "Mandatory Title Notarization Applies",
                        detail = "${destProfile.notarizationMandate.badgeLabel} — include the notary acknowledgment block in your Closing Binder PDF.",
                        severity = ComparisonAlertSeverity.WARNING
                    )
                )
            } else {
                add(
                    ComparisonAlert(
                        id = "notary_clear",
                        title = "No Mandatory Title Notary Required",
                        detail = "Standard private-party transfers between ${originRule.stateCode} and ${destRule.stateCode} allow wet-ink signatures without a notary.",
                        severity = ComparisonAlertSeverity.POSITIVE
                    )
                )
            }

            if (isCrossState && destProfile.vinInspectionRequiredOutOfState) {
                add(
                    ComparisonAlert(
                        id = "vin_check_required",
                        title = "Out-of-State VIN Verification Required",
                        detail = "${destRule.stateCode} mandates physical VIN inspection (${destProfile.vinInspectionFormId}) before issuing a title.",
                        severity = ComparisonAlertSeverity.WARNING
                    )
                )
            }

            if (destProfile.buyerTransferDeadlineDays <= 15) {
                add(
                    ComparisonAlert(
                        id = "tight_deadline",
                        title = "Tight ${destProfile.buyerTransferDeadlineDays}-Day Filing Window",
                        detail = "${destRule.stateCode} enforces a short filing window. ${destProfile.latePenaltySummary}",
                        severity = ComparisonAlertSeverity.WARNING
                    )
                )
            } else if (isCrossState && destProfile.buyerTransferDeadlineDays < originProfile.buyerTransferDeadlineDays) {
                add(
                    ComparisonAlert(
                        id = "shorter_deadline",
                        title = "Shorter Destination Deadline (${destProfile.buyerTransferDeadlineDays}d vs ${originProfile.buyerTransferDeadlineDays}d)",
                        detail = "File promptly in ${destRule.stateCode} to avoid late fees: ${destProfile.latePenaltySummary}",
                        severity = ComparisonAlertSeverity.INFO
                    )
                )
            }

            if (destProfile.safetyInspectionCadence == SafetyInspectionCadence.ANNUAL ||
                destProfile.safetyInspectionCadence == SafetyInspectionCadence.BIENNIAL ||
                destProfile.emissionsScope == EmissionsScope.STATEWIDE ||
                destCounty.emissionsOrInspectionRequired
            ) {
                add(
                    ComparisonAlert(
                        id = "inspection_required",
                        title = "${destRule.stateCode} Inspection / Emissions Applies",
                        detail = destProfile.inspectionSummaryNote,
                        severity = ComparisonAlertSeverity.INFO
                    )
                )
            }

            if (isCrossState && abs(taxDelta) >= 0.25) {
                val direction = if (taxDelta > 0) "higher" else "lower"
                val deltaPctStr = String.format(Locale.US, "%.2f", abs(taxDelta))
                val deltaUsd = (safePrice * (abs(taxDelta) / 100.0)).roundToLong()
                add(
                    ComparisonAlert(
                        id = "tax_delta",
                        title = "State Tax Rate $deltaPctStr% $direction in ${destRule.stateCode}",
                        detail = "On a $${formatNumber(safePrice)} sale, base state tax differs by approx. $${formatNumber(deltaUsd)} (local county/city taxes apply in ${destCounty.countyName}).",
                        severity = ComparisonAlertSeverity.INFO
                    )
                )
            }
        }

        val rows = listOf(
            ComparisonRow(
                label = "DMV / Titling Agency",
                originValue = originRule.dmvAgencyName,
                destinationValue = destRule.dmvAgencyName,
                highlightDifference = isCrossState
            ),
            ComparisonRow(
                label = "Notarization Rule",
                originValue = originProfile.notarizationMandate.badgeLabel,
                destinationValue = destProfile.notarizationMandate.badgeLabel,
                highlightDifference = originProfile.notarizationMandate != destProfile.notarizationMandate
            ),
            ComparisonRow(
                label = "Online Notary (RON)",
                originValue = if (originRule.onlineNotarySupported) "Supported ($${originRule.onlineNotaryFeeUsd})" else "In-person",
                destinationValue = if (destRule.onlineNotarySupported) "Supported ($${destRule.onlineNotaryFeeUsd})" else "In-person",
                highlightDifference = originRule.onlineNotarySupported != destRule.onlineNotarySupported
            ),
            ComparisonRow(
                label = "Buyer Filing Window",
                originValue = "${originProfile.buyerTransferDeadlineDays} days",
                destinationValue = "${destProfile.buyerTransferDeadlineDays} days",
                highlightDifference = originProfile.buyerTransferDeadlineDays != destProfile.buyerTransferDeadlineDays
            ),
            ComparisonRow(
                label = "Seller Release Notice",
                originValue = originProfile.sellerReleaseDeadlineDays?.let { "$it days" } ?: "Recommended",
                destinationValue = destProfile.sellerReleaseDeadlineDays?.let { "$it days" } ?: "Recommended",
                highlightDifference = originProfile.sellerReleaseDeadlineDays != destProfile.sellerReleaseDeadlineDays
            ),
            ComparisonRow(
                label = "VIN Check (Import)",
                originValue = if (originProfile.vinInspectionRequiredOutOfState) originProfile.vinInspectionFormId else "Not routine",
                destinationValue = if (destProfile.vinInspectionRequiredOutOfState) destProfile.vinInspectionFormId else "Not routine",
                highlightDifference = originProfile.vinInspectionRequiredOutOfState != destProfile.vinInspectionRequiredOutOfState
            ),
            ComparisonRow(
                label = "Safety Inspection",
                originValue = originProfile.safetyInspectionCadence.badgeLabel.removePrefix("Safety: "),
                destinationValue = destProfile.safetyInspectionCadence.badgeLabel.removePrefix("Safety: "),
                highlightDifference = originProfile.safetyInspectionCadence != destProfile.safetyInspectionCadence
            ),
            ComparisonRow(
                label = "Emissions Scope",
                originValue = originProfile.emissionsScope.badgeLabel.removePrefix("Emissions: "),
                destinationValue = destProfile.emissionsScope.badgeLabel.removePrefix("Emissions: "),
                highlightDifference = originProfile.emissionsScope != destProfile.emissionsScope
            ),
            ComparisonRow(
                label = "State Base Sales Tax",
                originValue = "${String.format(Locale.US, "%.2f", originRule.stateTaxPercent)}%",
                destinationValue = "${String.format(Locale.US, "%.2f", destRule.stateTaxPercent)}%",
                highlightDifference = abs(taxDelta) >= 0.01
            ),
            ComparisonRow(
                label = "Base Title / Reg Fees",
                originValue = "$${originRule.firstTimeTitleFeeUsd} / $${originRule.baseRegistrationFeeUsd}",
                destinationValue = "$${destRule.firstTimeTitleFeeUsd} / $${destRule.baseRegistrationFeeUsd}",
                highlightDifference = originRule.firstTimeTitleFeeUsd != destRule.firstTimeTitleFeeUsd ||
                    originRule.baseRegistrationFeeUsd != destRule.baseRegistrationFeeUsd
            ),
            ComparisonRow(
                label = "Title App Form",
                originValue = originProfile.titleApplicationFormId,
                destinationValue = destProfile.titleApplicationFormId,
                highlightDifference = isCrossState
            ),
            ComparisonRow(
                label = "Statutory Citation",
                originValue = originProfile.statutoryCodeCitation,
                destinationValue = destProfile.statutoryCodeCitation,
                highlightDifference = isCrossState
            )
        )

        return StateRuleComparisonResult(
            originRule = originRule,
            destinationRule = destRule,
            destinationCounty = destCounty,
            destinationCity = destCity,
            originProfile = originProfile,
            destinationProfile = destProfile,
            modelYear = inferredYear,
            odometerEvaluation = odoEval,
            salePriceUsd = safePrice,
            taxRateDeltaPercent = taxDelta,
            estimatedDestStateTaxUsd = destStateTaxUsd,
            estimatedDestTotalTaxUsd = destTotalTaxUsd,
            estimatedDestClosingFeesUsd = destClosingFeesUsd,
            notaryConflictDetected = notaryConflict,
            requiresNotaryBlockInBinder = requiresNotaryBlock,
            alerts = alerts,
            rows = rows
        )
    }

    fun buildWizardChecklist(comparison: StateRuleComparisonResult): List<ClosingWizardStepItem> {
        val origin = comparison.originProfile
        val dest = comparison.destinationProfile
        val isCrossState = !origin.stateCode.equals(dest.stateCode, ignoreCase = true)

        return buildList {
            add(
                ClosingWizardStepItem(
                    id = "wizard_title_assignment",
                    title = if (comparison.requiresNotaryBlockInBinder) {
                        "Sign Title Before Notary (${dest.notarizationMandate.badgeLabel})"
                    } else {
                        "Complete Wet-Ink Title Assignment"
                    },
                    detail = if (comparison.requiresNotaryBlockInBinder) {
                        "DO NOT pre-sign. ${dest.notarizationMandate.detailSummary}"
                    } else {
                        "Verify exact legal names, lienholder release (if any), and clean assignment on the original ${origin.stateCode} title."
                    },
                    authorityRef = dest.statutoryCodeCitation,
                    criticalWarning = comparison.requiresNotaryBlockInBinder
                )
            )
            add(
                ClosingWizardStepItem(
                    id = "wizard_odometer",
                    title = if (comparison.odometerEvaluation.disclosureRequired) {
                        "Record Federal Odometer Disclosure"
                    } else {
                        "Confirm Odometer Exemption Status"
                    },
                    detail = comparison.odometerEvaluation.summary,
                    authorityRef = comparison.odometerEvaluation.citation,
                    criticalWarning = comparison.odometerEvaluation.disclosureRequired
                )
            )
            if (isCrossState && dest.vinInspectionRequiredOutOfState) {
                add(
                    ClosingWizardStepItem(
                        id = "wizard_vin_inspection",
                        title = "Schedule Physical VIN Inspection (${dest.stateCode})",
                        detail = "Required for out-of-state titles entering ${dest.stateCode}. Bring vehicle, original title, and photo ID.",
                        authorityRef = dest.vinInspectionFormId,
                        criticalWarning = true
                    )
                )
            }
            add(
                ClosingWizardStepItem(
                    id = "wizard_bill_of_sale",
                    title = "Execute Bill of Sale & Seller Release Notice",
                    detail = "Document sale price ($${formatNumber(comparison.salePriceUsd)}), date/time, VIN, and buyer/seller signatures. ${dest.deadlineWindowSummary()}.",
                    authorityRef = dest.billOfSaleOrReleaseFormId
                )
            )
            if (dest.safetyInspectionCadence == SafetyInspectionCadence.ANNUAL ||
                dest.safetyInspectionCadence == SafetyInspectionCadence.BIENNIAL ||
                dest.emissionsScope == EmissionsScope.STATEWIDE ||
                comparison.destinationCounty.emissionsOrInspectionRequired
            ) {
                add(
                    ClosingWizardStepItem(
                        id = "wizard_safety_emissions",
                        title = "Complete ${dest.stateCode} Safety / Emissions Check",
                        detail = dest.inspectionSummaryNote,
                        authorityRef = "${comparison.destinationCounty.countyName} · ${dest.safetyInspectionCadence.badgeLabel}"
                    )
                )
            }
            add(
                ClosingWizardStepItem(
                    id = "wizard_insurance_binder",
                    title = "Verify Active Auto Insurance Before Driving",
                    detail = "Place proof of ${dest.stateCode} minimum auto liability coverage in the glovebox alongside the cut-out Transit Card.",
                    authorityRef = "${comparison.destinationRule.dmvAgencyName} Financial Responsibility"
                )
            )
            add(
                ClosingWizardStepItem(
                    id = "wizard_title_app",
                    title = "File ${dest.stateCode} Title & Registration (${dest.buyerTransferDeadlineDays}d Window)",
                    detail = "Submit completed ${dest.titleApplicationFormId}, fees & tax estimate ($${formatNumber(comparison.estimatedDestClosingFeesUsd)}). ${dest.latePenaltySummary}",
                    authorityRef = dest.titleApplicationFormId
                )
            )
        }
    }

    private fun formatNumber(value: Long): String =
        java.text.NumberFormat.getNumberInstance(Locale.US).format(value)

    fun buildSignatureRequirements(
        comparison: StateRuleComparisonResult,
        hasLienholder: Boolean = false
    ): List<SignatureRequirementItem> {
        val origin = comparison.originProfile
        val dest = comparison.destinationProfile
        val needsNotary = comparison.requiresNotaryBlockInBinder
        val odoReq = comparison.odometerEvaluation.disclosureRequired

        return buildList {
            add(
                SignatureRequirementItem(
                    id = "sig_seller_assignment",
                    partyLabel = "Seller",
                    title = "Title Assignment Line (Original ${origin.stateCode} Title)",
                    instruction = if (needsNotary) {
                        "Sign in wet ink ONLY in front of the notary public or required witnesses. Do not pre-sign."
                    } else {
                        "Print exact legal name and sign in wet ink matching the front of the title."
                    },
                    formRef = origin.statutoryCodeCitation,
                    requiresNotaryPresence = needsNotary
                )
            )
            add(
                SignatureRequirementItem(
                    id = "sig_buyer_acceptance",
                    partyLabel = if (dest.notarizationMandate == NotarizationMandate.BOTH_PARTIES) "Buyer (Notarized)" else "Buyer",
                    title = "Buyer Transfer & Title Application",
                    instruction = if (dest.notarizationMandate == NotarizationMandate.BOTH_PARTIES) {
                        "${dest.stateCode} requires BOTH buyer and seller signatures notarized before transfer."
                    } else {
                        "Sign buyer acceptance line on the title assignment and ${dest.titleApplicationFormId}."
                    },
                    formRef = dest.titleApplicationFormId,
                    requiresNotaryPresence = dest.notarizationMandate == NotarizationMandate.BOTH_PARTIES
                )
            )
            if (odoReq) {
                add(
                    SignatureRequirementItem(
                        id = "sig_odometer_disclosure",
                        partyLabel = "Buyer & Seller",
                        title = "Federal Odometer Reading Certification",
                        instruction = "Both parties sign next to exact mileage (${comparison.odometerEvaluation.summary}).",
                        formRef = comparison.odometerEvaluation.citation,
                        requiresNotaryPresence = false
                    )
                )
            }
            add(
                SignatureRequirementItem(
                    id = "sig_bill_of_sale",
                    partyLabel = "Buyer & Seller",
                    title = "Bill of Sale & Release of Liability",
                    instruction = "Record agreed sale price, date/time of delivery, and retain duplicate signed copies.",
                    formRef = dest.billOfSaleOrReleaseFormId,
                    requiresNotaryPresence = dest.notarizationMandate == NotarizationMandate.SELLER_OR_TWO_WITNESSES
                )
            )
            if (hasLienholder) {
                add(
                    SignatureRequirementItem(
                        id = "sig_lien_release",
                        partyLabel = "Lienholder / Bank",
                        title = "Signed Lien Release / Payoff Confirmation",
                        instruction = "Confirm authorized lender signature releasing the security interest or notarized lien satisfaction.",
                        formRef = "${dest.stateCode} Lien Release",
                        requiresNotaryPresence = true
                    )
                )
            }
        }
    }

    fun defaultNotaryMode(comparison: StateRuleComparisonResult): NotaryExecutionMode =
        when (comparison.destinationProfile.notarizationMandate) {
            NotarizationMandate.SELLER_OR_TWO_WITNESSES -> NotaryExecutionMode.TWO_WITNESSES
            NotarizationMandate.SELLER_ONLY,
            NotarizationMandate.BOTH_PARTIES -> {
                if (comparison.destinationRule.onlineNotarySupported) NotaryExecutionMode.ONLINE_RON
                else NotaryExecutionMode.IN_PERSON_NOTARY
            }
            NotarizationMandate.CONDITIONAL_ONLY -> NotaryExecutionMode.NOT_REQUIRED
            NotarizationMandate.NONE -> {
                if (comparison.originProfile.requiresMandatoryNotary) {
                    if (comparison.originRule.onlineNotarySupported) NotaryExecutionMode.ONLINE_RON
                    else NotaryExecutionMode.IN_PERSON_NOTARY
                } else {
                    NotaryExecutionMode.NOT_REQUIRED
                }
            }
        }

    fun buildDefaultPaymentMilestones(
        salePriceUsd: Long,
        hasLienholder: Boolean = false,
        lienPayoffUsd: Long = 0L
    ): List<PaymentMilestoneItem> {
        val safeTotal = salePriceUsd.coerceAtLeast(0L)
        val deposit = if (safeTotal >= 2_000L) (safeTotal * 0.10).roundToLong().coerceAtMost(2_500L) else 0L
        val safePayoff = if (hasLienholder) lienPayoffUsd.coerceIn(0L, (safeTotal - deposit).coerceAtLeast(0L)) else 0L
        val finalBalance = (safeTotal - deposit - safePayoff).coerceAtLeast(0L)

        return buildList {
            if (deposit > 0L) {
                add(
                    PaymentMilestoneItem(
                        id = "pay_deposit",
                        title = "Good-Faith Deposit / Hold",
                        detail = "Optional refundable hold after pre-purchase inspection and VIN verification.",
                        amountUsd = deposit
                    )
                )
            }
            add(
                PaymentMilestoneItem(
                    id = "pay_funds_verified",
                    title = "Verify Buyer Funds (Pre-Signing)",
                    detail = "Confirm cleared wire, bank-verified cashier's check, or escrow lock before signing the title.",
                    amountUsd = 0L,
                    isVerificationStep = true
                )
            )
            if (hasLienholder && safePayoff > 0L) {
                add(
                    PaymentMilestoneItem(
                        id = "pay_lien_payoff",
                        title = "Direct Lienholder Payoff",
                        detail = "Remit payoff directly to lender using an official 10-day payoff letter with receipt.",
                        amountUsd = safePayoff
                    )
                )
            }
            add(
                PaymentMilestoneItem(
                    id = "pay_final_balance",
                    title = "Final Balance at Key & Title Handoff",
                    detail = "Release remaining funds simultaneously upon signed/notarized title and key exchange.",
                    amountUsd = finalBalance
                )
            )
            add(
                PaymentMilestoneItem(
                    id = "pay_receipt_issued",
                    title = "Signed Payment Receipt Issued",
                    detail = "Confirm written receipt listing amount, method, date/time, and 'Paid in Full' note.",
                    amountUsd = 0L,
                    isVerificationStep = true
                )
            )
        }
    }
}

enum class ClosingPaymentMethod(val label: String) {
    CASHIERS_CHECK("Cashier's Check"),
    WIRE_TRANSFER("Bank Wire"),
    ESCROW("Escrow Service"),
    CASH("Cash at Bank")
}

data class PaymentMilestoneItem(
    val id: String,
    val title: String,
    val detail: String,
    val amountUsd: Long,
    val isVerificationStep: Boolean = false
)

data class SignatureRequirementItem(
    val id: String,
    val partyLabel: String,
    val title: String,
    val instruction: String,
    val formRef: String,
    val requiresNotaryPresence: Boolean = false
)

enum class NotaryExecutionMode(val label: String) {
    NOT_REQUIRED("No Notary Needed"),
    IN_PERSON_NOTARY("In-Person Notary"),
    ONLINE_RON("Online Notary (RON)"),
    TWO_WITNESSES("Notary / 2 Witnesses")
}

data class NotaryWitnessRecord(
    val mode: NotaryExecutionMode = NotaryExecutionMode.NOT_REQUIRED,
    val notaryName: String = "",
    val commissionExpiry: String = "",
    val witness1Name: String = "",
    val witness2Name: String = "",
    val confirmedNotPreSigned: Boolean = false
) {
    fun summaryLabel(): String = when (mode) {
        NotaryExecutionMode.NOT_REQUIRED -> "Wet-ink signing (no notary required)"
        NotaryExecutionMode.IN_PERSON_NOTARY -> {
            if (notaryName.isNotBlank()) "In-Person Notary: ${notaryName.trim()}" else "In-Person Notary Public"
        }
        NotaryExecutionMode.ONLINE_RON -> {
            if (notaryName.isNotBlank()) "Remote Online Notary (RON): ${notaryName.trim()}" else "Remote Online Notary (RON)"
        }
        NotaryExecutionMode.TWO_WITNESSES -> {
            val witnesses = listOf(witness1Name, witness2Name).map { it.trim() }.filter { it.isNotEmpty() }
            if (witnesses.isNotEmpty()) "Witnesses: ${witnesses.joinToString(" & ")}" else "Two Subscribing Witnesses / Notary"
        }
    }
}

enum class CoSignerRole(val label: String) {
    CO_BUYER("Co-Buyer / Co-Owner"),
    GUARANTOR("Guarantor (Payment)"),
    PARENT_GUARDIAN("Parent / Legal Guardian")
}

enum class ElectronicApprovalStatus(val label: String) {
    NOT_REQUIRED("Not Needed"),
    PENDING("Pending Approval"),
    INVITED("Request Sent"),
    APPROVED("Approved & E-Signed"),
    DECLINED("Declined")
}

data class CoSignerApprovalRecord(
    val required: Boolean = false,
    val role: CoSignerRole = CoSignerRole.GUARANTOR,
    val fullName: String = "",
    val contact: String = "",
    val status: ElectronicApprovalStatus = ElectronicApprovalStatus.NOT_REQUIRED,
    val consentFinancialResponsibility: Boolean = false,
    val consentElectronicRecord: Boolean = false,
    val typedSignature: String = "",
    val approvalCode: String? = null,
    val approvedAtFormatted: String? = null
) {
    val isReadyToApprove: Boolean
        get() = required &&
            fullName.trim().length >= 2 &&
            consentFinancialResponsibility &&
            consentElectronicRecord &&
            typedSignature.trim().length >= 2

    fun summaryLabel(): String = when {
        !required -> "No co-signer / guarantor required"
        status == ElectronicApprovalStatus.APPROVED -> {
            val codePart = approvalCode?.let { " ($it)" }.orEmpty()
            "${role.label}: ${fullName.trim()} — Approved & E-Signed$codePart"
        }
        status == ElectronicApprovalStatus.DECLINED -> "${role.label}: ${fullName.trim().ifBlank { "Unnamed" }} — Declined"
        status == ElectronicApprovalStatus.INVITED -> "${role.label}: ${fullName.trim().ifBlank { "Unnamed" }} — Request Sent"
        else -> "${role.label}: ${fullName.trim().ifBlank { "Unnamed" }} — Pending Approval"
    }
}

object CoSignerApprovalHelper {
    fun generateApprovalCode(
        fullName: String,
        stateCode: String,
        epochMillis: Long = System.currentTimeMillis()
    ): String {
        val st = stateCode.uppercase(Locale.US).filter { it.isLetter() }.take(2).ifEmpty { "US" }
        val initials = fullName.trim()
            .split(Regex("\\s+"))
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .take(3)
            .ifEmpty { "CS" }
        val suffix = (epochMillis.coerceAtLeast(0L) % 100_000L).toString().padStart(5, '0')
        return "ESIGN-$st-$initials-$suffix"
    }
}

data class ClosingWizardProgressSummary(
    val completedTasks: Int,
    val totalTasks: Int,
    val completionPercent: Int,
    val remainingSignatures: Int,
    val totalSignatures: Int,
    val remainingPayments: Int,
    val totalPayments: Int,
    val coSignerPending: Boolean,
    val notaryGuardrailPending: Boolean,
    val remainingChecklist: Int,
    val estimatedMinutesRemaining: Int,
    val remainingVerificationDocs: Int = 0,
    val totalVerificationDocs: Int = 0
) {
    val isComplete: Boolean
        get() = completedTasks >= totalTasks && totalTasks > 0

    val pendingApprovalsCount: Int
        get() = remainingSignatures +
            (if (coSignerPending) 1 else 0) +
            remainingVerificationDocs +
            (if (notaryGuardrailPending) 1 else 0) +
            remainingChecklist

    fun estimatedTimeLabel(): String = when {
        estimatedMinutesRemaining <= 0 -> "Ready to print"
        estimatedMinutesRemaining == 1 -> "~1 min left"
        else -> "~$estimatedMinutesRemaining min left"
    }
}

enum class ApprovalChecklistCategory(val label: String) {
    SIGNATURE("Signature"),
    COSIGNER("Co-Signer"),
    IDENTITY("ID & Docs"),
    NOTARY("Notary"),
    DOCUMENT("Document")
}

data class HeaderApprovalChecklistItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: ApprovalChecklistCategory,
    val completed: Boolean,
    val targetStepIndex: Int,
    val requiresNotary: Boolean = false
)

object ClosingWizardProgressCalculator {
    fun compute(
        paymentMilestones: List<PaymentMilestoneItem>,
        completedPaymentIds: Set<String>,
        signatureItems: List<SignatureRequirementItem>,
        completedSignatureIds: Set<String>,
        coSignerApproval: CoSignerApprovalRecord,
        requiresNotaryBlock: Boolean,
        notaryWitnessRecord: NotaryWitnessRecord,
        checklistItems: List<ClosingWizardStepItem>,
        completedChecklistIds: Set<String>,
        verificationAttachments: List<VerificationDocumentAttachment> = emptyList(),
        trackVerificationDocs: Boolean = false
    ): ClosingWizardProgressSummary {
        val totalPayments = paymentMilestones.size
        val donePayments = paymentMilestones.count { completedPaymentIds.contains(it.id) }
        val remPayments = (totalPayments - donePayments).coerceAtLeast(0)

        val totalSigs = signatureItems.size
        val doneSigs = signatureItems.count { completedSignatureIds.contains(it.id) }
        val remSigs = (totalSigs - doneSigs).coerceAtLeast(0)

        val needsCoSigner = coSignerApproval.required
        val coSignerDone = !needsCoSigner || coSignerApproval.status == ElectronicApprovalStatus.APPROVED
        val coSignerPending = needsCoSigner && !coSignerDone

        val totalVerifyDocs = if (trackVerificationDocs) {
            ClosingDocumentVault.requiredSlots(coSignerApproval.required).size
        } else 0
        val doneVerifyDocs = if (trackVerificationDocs) {
            ClosingDocumentVault.fulfilledSlotCount(verificationAttachments, coSignerApproval.required)
        } else 0
        val remVerifyDocs = (totalVerifyDocs - doneVerifyDocs).coerceAtLeast(0)

        val needsNotaryCheck = requiresNotaryBlock || notaryWitnessRecord.mode != NotaryExecutionMode.NOT_REQUIRED
        val notaryDone = !needsNotaryCheck || notaryWitnessRecord.confirmedNotPreSigned
        val notaryPending = needsNotaryCheck && !notaryDone

        val totalChecklist = checklistItems.size
        val doneChecklist = checklistItems.count { completedChecklistIds.contains(it.id) }
        val remChecklist = (totalChecklist - doneChecklist).coerceAtLeast(0)

        val totalTasks = totalPayments + totalSigs +
            (if (needsCoSigner) 1 else 0) +
            totalVerifyDocs +
            (if (needsNotaryCheck) 1 else 0) +
            totalChecklist
        val completedTasks = donePayments + doneSigs +
            (if (needsCoSigner && coSignerDone) 1 else 0) +
            doneVerifyDocs +
            (if (needsNotaryCheck && notaryDone) 1 else 0) +
            doneChecklist

        val percent = if (totalTasks > 0) {
            ((completedTasks.toFloat() / totalTasks.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
        } else 0

        val estMinutes = (remPayments * 2) +
            (remSigs * 1) +
            (if (coSignerPending) 3 else 0) +
            (remVerifyDocs * 1) +
            (if (notaryPending) 5 else 0) +
            (remChecklist * 1)

        return ClosingWizardProgressSummary(
            completedTasks = completedTasks,
            totalTasks = totalTasks,
            completionPercent = percent,
            remainingSignatures = remSigs,
            totalSignatures = totalSigs,
            remainingPayments = remPayments,
            totalPayments = totalPayments,
            coSignerPending = coSignerPending,
            notaryGuardrailPending = notaryPending,
            remainingChecklist = remChecklist,
            estimatedMinutesRemaining = estMinutes,
            remainingVerificationDocs = remVerifyDocs,
            totalVerificationDocs = totalVerifyDocs
        )
    }

    fun buildApprovalChecklist(
        signatureItems: List<SignatureRequirementItem>,
        completedSignatureIds: Set<String>,
        coSignerApproval: CoSignerApprovalRecord,
        requiresNotaryBlock: Boolean,
        notaryWitnessRecord: NotaryWitnessRecord,
        checklistItems: List<ClosingWizardStepItem>,
        completedChecklistIds: Set<String>,
        verificationAttachments: List<VerificationDocumentAttachment> = emptyList(),
        includeVerificationSlots: Boolean = false
    ): List<HeaderApprovalChecklistItem> = buildList {
        signatureItems.forEach { sig ->
            add(
                HeaderApprovalChecklistItem(
                    id = sig.id,
                    title = sig.title,
                    subtitle = "${sig.partyLabel} · ${sig.formRef}",
                    category = ApprovalChecklistCategory.SIGNATURE,
                    completed = completedSignatureIds.contains(sig.id),
                    targetStepIndex = 3,
                    requiresNotary = sig.requiresNotaryPresence
                )
            )
        }
        if (coSignerApproval.required) {
            val isApproved = coSignerApproval.status == ElectronicApprovalStatus.APPROVED
            add(
                HeaderApprovalChecklistItem(
                    id = "cosigner_approval",
                    title = "${coSignerApproval.role.label} E-Sign Approval",
                    subtitle = if (isApproved && !coSignerApproval.approvalCode.isNullOrBlank()) {
                        "Verified · ${coSignerApproval.approvalCode}"
                    } else {
                        "Status: ${coSignerApproval.status.label}"
                    },
                    category = ApprovalChecklistCategory.COSIGNER,
                    completed = isApproved,
                    targetStepIndex = 4
                )
            )
        }
        if (includeVerificationSlots) {
            ClosingDocumentVault.requiredSlots(coSignerApproval.required).forEach { (party, docType) ->
                val doc = ClosingDocumentVault.findSlot(verificationAttachments, party, docType)
                add(
                    HeaderApprovalChecklistItem(
                        id = "verify_${party.name.lowercase(Locale.US)}_${docType.name.lowercase(Locale.US)}",
                        title = "${party.label} ${docType.label}",
                        subtitle = if (doc != null) {
                            "${doc.status.label} · ${doc.fileName}"
                        } else {
                            "Attach photo or PDF in Private Vault"
                        },
                        category = ApprovalChecklistCategory.IDENTITY,
                        completed = doc != null,
                        targetStepIndex = 5
                    )
                )
            }
        }
        if (requiresNotaryBlock || notaryWitnessRecord.mode != NotaryExecutionMode.NOT_REQUIRED) {
            add(
                HeaderApprovalChecklistItem(
                    id = "notary_guardrail",
                    title = "Notary / Witness Verification",
                    subtitle = notaryWitnessRecord.summaryLabel(),
                    category = ApprovalChecklistCategory.NOTARY,
                    completed = notaryWitnessRecord.confirmedNotPreSigned,
                    targetStepIndex = 6,
                    requiresNotary = true
                )
            )
        }
        checklistItems.forEach { doc ->
            add(
                HeaderApprovalChecklistItem(
                    id = doc.id,
                    title = doc.title,
                    subtitle = doc.authorityRef,
                    category = ApprovalChecklistCategory.DOCUMENT,
                    completed = completedChecklistIds.contains(doc.id),
                    targetStepIndex = 8,
                    requiresNotary = doc.criticalWarning
                )
            )
        }
    }

    private fun Float.roundToInt(): Int = kotlin.math.round(this).toInt()
}
