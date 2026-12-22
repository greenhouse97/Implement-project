package com.example.data.model

import java.util.Calendar
import java.util.Locale

enum class MockMvrCheckOutcome(val label: String) {
    ELIGIBLE("Eligible"),
    ACTION_NEEDED("Action Needed"),
    DECLINED("Declined")
}

enum class MockMvrRuleState {
    PASS,
    ACTION_NEEDED,
    DECLINED
}

data class MockMvrRuleEvaluation(
    val id: String,
    val title: String,
    val state: MockMvrRuleState,
    val detail: String
)

data class MockMvrCheckInput(
    val dateOfBirth: String = "",
    val stateCode: String = "",
    val driverLicenseNumber: String = "",
    val licenseExpiration: String = "",
    val licenseValidNonSuspended: Boolean = false,
    val noDuiPast5Years: Boolean = false,
    val noMajorAccidentsPast3Years: Boolean = false,
    val mvrConsentAccepted: Boolean = false,
    val requireMvrConsent: Boolean = true
) {
    companion object {
        fun fromApplication(app: GigLeaseApplication): MockMvrCheckInput = MockMvrCheckInput(
            dateOfBirth = app.dateOfBirth,
            stateCode = app.stateCode,
            driverLicenseNumber = app.driverLicenseNumber,
            licenseExpiration = app.licenseExpiration,
            licenseValidNonSuspended = app.licenseValidNonSuspended,
            noDuiPast5Years = app.noDuiPast5Years,
            noMajorAccidentsPast3Years = app.noMajorAccidentsPast3Years,
            mvrConsentAccepted = app.mvrConsentAccepted,
            requireMvrConsent = true
        )
    }
}

data class MockMvrCheckResult(
    val outcome: MockMvrCheckOutcome,
    val headline: String,
    val summary: String,
    val ageYears: Int?,
    val rules: List<MockMvrRuleEvaluation>,
    val isSimulated: Boolean = true,
    val simulationDisclaimer: String = MockMvrStatusChecker.SIMULATION_DISCLAIMER
)

/**
 * Deterministic client-side Simulated MVR & Age 21+ Pre-Check Utility.
 * Evaluates entered identity, state, license expiration, and driving-history
 * rules locally—without querying any external DMV/MVR service.
 */
object MockMvrStatusChecker {
    const val SIMULATION_BADGE = "Simulated Pre-Check · Local Only"
    const val SIMULATION_DISCLAIMER =
        "Simulated pre-check utility: validates your entered criteria locally on this device. It does not pull an official DMV/MVR report or replace partner review."

    fun evaluate(
        input: MockMvrCheckInput,
        today: Calendar = Calendar.getInstance()
    ): MockMvrCheckResult {
        val rules = mutableListOf<MockMvrRuleEvaluation>()

        // 1. Age 21+ check
        val trimmedDob = input.dateOfBirth.trim()
        val ageYears = if (trimmedDob.isEmpty()) null else GigLeaseEngine.calculateAgeYears(trimmedDob, today)
        val ageRule = when {
            trimmedDob.isEmpty() -> MockMvrRuleEvaluation(
                id = "age_21",
                title = "Age 21+ Requirement",
                state = MockMvrRuleState.ACTION_NEEDED,
                detail = "Enter Date of Birth (MM/DD/YYYY) to verify minimum age 21."
            )
            ageYears == null -> MockMvrRuleEvaluation(
                id = "age_21",
                title = "Age 21+ Requirement",
                state = MockMvrRuleState.ACTION_NEEDED,
                detail = "Date of Birth format is invalid. Use MM/DD/YYYY or YYYY-MM-DD."
            )
            ageYears < GigLeaseEngine.MIN_DRIVER_AGE_YEARS -> MockMvrRuleEvaluation(
                id = "age_21",
                title = "Age 21+ Requirement",
                state = MockMvrRuleState.DECLINED,
                detail = "Calculated age is $ageYears. Drivers must be at least 21 years old."
            )
            else -> MockMvrRuleEvaluation(
                id = "age_21",
                title = "Age 21+ Requirement",
                state = MockMvrRuleState.PASS,
                detail = "Age $ageYears verified (meets 21+ requirement)."
            )
        }
        rules += ageRule

        // 2. Issuing State check
        val normalizedState = input.stateCode.trim().uppercase(Locale.US)
        val validStateFormat = normalizedState.length == 2 && normalizedState.all { it in 'A'..'Z' }
        rules += if (validStateFormat) {
            MockMvrRuleEvaluation(
                id = "state_code",
                title = "Issuing State",
                state = MockMvrRuleState.PASS,
                detail = "Issuing state $normalizedState entered."
            )
        } else {
            MockMvrRuleEvaluation(
                id = "state_code",
                title = "Issuing State",
                state = MockMvrRuleState.ACTION_NEEDED,
                detail = "Enter a valid 2-letter US state code (e.g., CA)."
            )
        }

        // 3. Driver's License # check
        val cleanLicense = input.driverLicenseNumber.trim().filter { !it.isWhitespace() }
        rules += if (cleanLicense.length >= 4) {
            val tail = cleanLicense.takeLast(minOf(4, cleanLicense.length))
            MockMvrRuleEvaluation(
                id = "license_number",
                title = "Driver's License Format",
                state = MockMvrRuleState.PASS,
                detail = "License ending in ••••$tail provided."
            )
        } else {
            MockMvrRuleEvaluation(
                id = "license_number",
                title = "Driver's License Format",
                state = MockMvrRuleState.ACTION_NEEDED,
                detail = "Enter at least 4 characters from your driver's license number."
            )
        }

        // 4. License Expiration check (MM/YYYY, MM/DD/YYYY, YYYY-MM, or MM/YY)
        val expTrimmed = input.licenseExpiration.trim()
        val parsedExp = parseExpirationYearMonth(expTrimmed)
        val currentYear = today.get(Calendar.YEAR)
        val currentMonth = today.get(Calendar.MONTH) + 1
        rules += when {
            expTrimmed.isEmpty() -> MockMvrRuleEvaluation(
                id = "license_expiration",
                title = "License Expiration",
                state = MockMvrRuleState.ACTION_NEEDED,
                detail = "Enter license expiration date (MM/YYYY)."
            )
            parsedExp == null -> MockMvrRuleEvaluation(
                id = "license_expiration",
                title = "License Expiration",
                state = MockMvrRuleState.ACTION_NEEDED,
                detail = "Expiration date format is invalid. Use MM/YYYY."
            )
            parsedExp.first < currentYear ||
                (parsedExp.first == currentYear && parsedExp.second < currentMonth) -> MockMvrRuleEvaluation(
                id = "license_expiration",
                title = "License Expiration",
                state = MockMvrRuleState.DECLINED,
                detail = String.format(
                    Locale.US,
                    "License expired (%02d/%04d). A valid, unexpired license is required.",
                    parsedExp.second,
                    parsedExp.first
                )
            )
            else -> MockMvrRuleEvaluation(
                id = "license_expiration",
                title = "License Expiration",
                state = MockMvrRuleState.PASS,
                detail = String.format(
                    Locale.US,
                    "License unexpired through %02d/%04d.",
                    parsedExp.second,
                    parsedExp.first
                )
            )
        }

        // 5. Driving History criteria
        val historyFailures = buildList {
            if (!input.licenseValidNonSuspended) add("active/non-suspended license not confirmed")
            if (!input.noDuiPast5Years) add("no DUI/DWI in past 5 years not confirmed")
            if (!input.noMajorAccidentsPast3Years) add("no major at-fault accidents in past 3 years not confirmed")
        }
        rules += if (historyFailures.isEmpty()) {
            MockMvrRuleEvaluation(
                id = "driving_history",
                title = "Driving History (MVR Criteria)",
                state = MockMvrRuleState.PASS,
                detail = "Valid license, no DUI/DWI (5 yrs), and no major at-fault accidents (3 yrs) met."
            )
        } else {
            MockMvrRuleEvaluation(
                id = "driving_history",
                title = "Driving History (MVR Criteria)",
                state = MockMvrRuleState.DECLINED,
                detail = "Unmet criteria: ${historyFailures.joinToString("; ")}."
            )
        }

        // 6. MVR Consent (when required in onboarding Step A)
        if (input.requireMvrConsent) {
            rules += if (input.mvrConsentAccepted) {
                MockMvrRuleEvaluation(
                    id = "mvr_consent",
                    title = "MVR Screening Authorization",
                    state = MockMvrRuleState.PASS,
                    detail = "MVR review consent acknowledged."
                )
            } else {
                MockMvrRuleEvaluation(
                    id = "mvr_consent",
                    title = "MVR Screening Authorization",
                    state = MockMvrRuleState.ACTION_NEEDED,
                    detail = "Check the MVR authorization box to proceed with official review."
                )
            }
        }

        val declinedRules = rules.filter { it.state == MockMvrRuleState.DECLINED }
        val actionRules = rules.filter { it.state == MockMvrRuleState.ACTION_NEEDED }

        val outcome = when {
            declinedRules.isNotEmpty() -> MockMvrCheckOutcome.DECLINED
            actionRules.isNotEmpty() -> MockMvrCheckOutcome.ACTION_NEEDED
            else -> MockMvrCheckOutcome.ELIGIBLE
        }

        val headline = when (outcome) {
            MockMvrCheckOutcome.ELIGIBLE -> "Pre-Check Eligible (No Credit Score Required)"
            MockMvrCheckOutcome.ACTION_NEEDED -> "Action Needed — Complete ${actionRules.size} Item${if (actionRules.size == 1) "" else "s"}"
            MockMvrCheckOutcome.DECLINED -> "Pre-Check Declined — Criteria Not Met"
        }

        val summary = when (outcome) {
            MockMvrCheckOutcome.ELIGIBLE ->
                "Age 21+, unexpired license details, and driving-history criteria passed locally. You are ready for official partner review."
            MockMvrCheckOutcome.ACTION_NEEDED ->
                actionRules.joinToString(" ") { it.detail }
            MockMvrCheckOutcome.DECLINED ->
                declinedRules.joinToString(" ") { it.detail }
        }

        return MockMvrCheckResult(
            outcome = outcome,
            headline = headline,
            summary = summary,
            ageYears = ageYears,
            rules = rules
        )
    }

    /**
     * Parses MM/YYYY, M/YYYY, MM/YY, MM/DD/YYYY, or YYYY-MM into (year, month 1..12).
     */
    internal fun parseExpirationYearMonth(raw: String): Pair<Int, Int>? {
        val trimmed = raw.trim()
        val mdy = Regex("^(\\d{1,2})/(\\d{1,2})/(\\d{4})$").matchEntire(trimmed)
        val my4 = Regex("^(\\d{1,2})/(\\d{4})$").matchEntire(trimmed)
        val my2 = Regex("^(\\d{1,2})/(\\d{2})$").matchEntire(trimmed)
        val ym = Regex("^(\\d{4})-(\\d{1,2})$").matchEntire(trimmed)

        val (year, month) = when {
            mdy != null -> {
                val m = mdy.groupValues[1].toIntOrNull() ?: return null
                val d = mdy.groupValues[2].toIntOrNull() ?: return null
                val y = mdy.groupValues[3].toIntOrNull() ?: return null
                if (d !in 1..31) return null
                y to m
            }
            my4 != null -> {
                val m = my4.groupValues[1].toIntOrNull() ?: return null
                val y = my4.groupValues[2].toIntOrNull() ?: return null
                y to m
            }
            my2 != null -> {
                val m = my2.groupValues[1].toIntOrNull() ?: return null
                val yy = my2.groupValues[2].toIntOrNull() ?: return null
                (2000 + yy) to m
            }
            ym != null -> {
                val y = ym.groupValues[1].toIntOrNull() ?: return null
                val m = ym.groupValues[2].toIntOrNull() ?: return null
                y to m
            }
            else -> return null
        }

        if (month !in 1..12 || year !in 1950..2100) return null
        return year to month
    }
}
