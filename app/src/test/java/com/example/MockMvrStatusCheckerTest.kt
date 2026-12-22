package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.data.model.GigLeaseApplication
import com.example.data.model.MockMvrCheckInput
import com.example.data.model.MockMvrCheckOutcome
import com.example.data.model.MockMvrRuleState
import com.example.data.model.MockMvrStatusChecker
import com.example.ui.components.SimulatedMvrPreCheckCard
import com.example.ui.theme.DriveLocalTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class MockMvrStatusCheckerTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun fixedCalendar(year: Int = 2026, month1Based: Int = 6, day: Int = 15): Calendar =
        Calendar.getInstance().apply {
            clear()
            set(year, month1Based - 1, day)
        }

    // region Pure Engine Unit Tests

    @Test
    fun `evaluate returns ELIGIBLE at exact 21st birthday and current expiration month`() {
        val today = fixedCalendar(year = 2026, month1Based = 6, day = 15)
        val result = MockMvrStatusChecker.evaluate(
            input = MockMvrCheckInput(
                dateOfBirth = "06/15/2005", // turns 21 today
                stateCode = "ca",
                driverLicenseNumber = "D1234567",
                licenseExpiration = "06/2026", // expires this exact month -> still valid
                licenseValidNonSuspended = true,
                noDuiPast5Years = true,
                noMajorAccidentsPast3Years = true,
                mvrConsentAccepted = true,
                requireMvrConsent = true
            ),
            today = today
        )

        assertEquals(MockMvrCheckOutcome.ELIGIBLE, result.outcome)
        assertEquals(21, result.ageYears)
        assertTrue(result.isSimulated)
        assertTrue(result.rules.all { it.state == MockMvrRuleState.PASS })
        assertTrue(result.simulationDisclaimer.contains("Simulated pre-check utility"))
    }

    @Test
    fun `evaluate returns DECLINED one day before 21st birthday`() {
        val today = fixedCalendar(year = 2026, month1Based = 6, day = 15)
        val result = MockMvrStatusChecker.evaluate(
            input = MockMvrCheckInput(
                dateOfBirth = "06/16/2005", // still 20
                stateCode = "TX",
                driverLicenseNumber = "DL998877",
                licenseExpiration = "12/2028",
                licenseValidNonSuspended = true,
                noDuiPast5Years = true,
                noMajorAccidentsPast3Years = true,
                mvrConsentAccepted = true
            ),
            today = today
        )

        assertEquals(MockMvrCheckOutcome.DECLINED, result.outcome)
        assertEquals(20, result.ageYears)
        assertEquals(
            MockMvrRuleState.DECLINED,
            result.rules.first { it.id == "age_21" }.state
        )
        assertTrue(result.summary.contains("at least 21 years old"))
    }

    @Test
    fun `evaluate returns DECLINED when license expiration is in past month`() {
        val today = fixedCalendar(year = 2026, month1Based = 6, day = 15)
        val result = MockMvrStatusChecker.evaluate(
            input = MockMvrCheckInput(
                dateOfBirth = "01/10/1992",
                stateCode = "NY",
                driverLicenseNumber = "NY12345",
                licenseExpiration = "05/2026", // previous month
                licenseValidNonSuspended = true,
                noDuiPast5Years = true,
                noMajorAccidentsPast3Years = true,
                mvrConsentAccepted = true
            ),
            today = today
        )

        assertEquals(MockMvrCheckOutcome.DECLINED, result.outcome)
        assertEquals(
            MockMvrRuleState.DECLINED,
            result.rules.first { it.id == "license_expiration" }.state
        )
        assertTrue(result.summary.contains("License expired (05/2026)"))
    }

    @Test
    fun `evaluate returns DECLINED with detailed unmet driving history reasons and takes precedence over ACTION_NEEDED`() {
        val today = fixedCalendar(year = 2026, month1Based = 6, day = 15)
        val result = MockMvrStatusChecker.evaluate(
            input = MockMvrCheckInput(
                dateOfBirth = "", // ACTION_NEEDED
                stateCode = "C", // ACTION_NEEDED
                driverLicenseNumber = "12", // ACTION_NEEDED
                licenseExpiration = "bad", // ACTION_NEEDED
                licenseValidNonSuspended = false, // DECLINED
                noDuiPast5Years = false, // DECLINED
                noMajorAccidentsPast3Years = true,
                mvrConsentAccepted = false // ACTION_NEEDED
            ),
            today = today
        )

        assertEquals(MockMvrCheckOutcome.DECLINED, result.outcome)
        val historyRule = result.rules.first { it.id == "driving_history" }
        assertEquals(MockMvrRuleState.DECLINED, historyRule.state)
        assertTrue(historyRule.detail.contains("active/non-suspended license not confirmed"))
        assertTrue(historyRule.detail.contains("no DUI/DWI in past 5 years not confirmed"))
    }

    @Test
    fun `evaluate returns ACTION_NEEDED when only formatting or consent items are incomplete`() {
        val today = fixedCalendar(year = 2026, month1Based = 6, day = 15)
        val result = MockMvrStatusChecker.evaluate(
            input = MockMvrCheckInput(
                dateOfBirth = "1994-03-20",
                stateCode = "99", // invalid digits
                driverLicenseNumber = "AB", // too short
                licenseExpiration = "",
                licenseValidNonSuspended = true,
                noDuiPast5Years = true,
                noMajorAccidentsPast3Years = true,
                mvrConsentAccepted = false,
                requireMvrConsent = true
            ),
            today = today
        )

        assertEquals(MockMvrCheckOutcome.ACTION_NEEDED, result.outcome)
        assertEquals(32, result.ageYears)
        assertEquals(2, result.rules.count { it.state == MockMvrRuleState.PASS })
        assertEquals(4, result.rules.count { it.state == MockMvrRuleState.ACTION_NEEDED })
    }

    @Test
    fun `parseExpirationYearMonth supports standard date formats and rejects invalid months`() {
        assertEquals(2028 to 8, MockMvrStatusChecker.parseExpirationYearMonth("08/2028"))
        assertEquals(2027 to 3, MockMvrStatusChecker.parseExpirationYearMonth("3/2027"))
        assertEquals(2029 to 11, MockMvrStatusChecker.parseExpirationYearMonth("11/29"))
        assertEquals(2028 to 12, MockMvrStatusChecker.parseExpirationYearMonth("12/31/2028"))
        assertEquals(2030 to 4, MockMvrStatusChecker.parseExpirationYearMonth("2030-04"))
        assertNull(MockMvrStatusChecker.parseExpirationYearMonth("13/2028"))
        assertNull(MockMvrStatusChecker.parseExpirationYearMonth("00/2028"))
        assertNull(MockMvrStatusChecker.parseExpirationYearMonth("abc"))
    }

    // endregion

    // region Compose UI Tests

    @Test
    fun `financing editable precheck card evaluates inputs to Eligible and forwards precheck values`() {
        var forwarded: MockMvrCheckInput? = null
        composeRule.setContent {
            DriveLocalTheme {
                var input by remember {
                    mutableStateOf(MockMvrCheckInput(requireMvrConsent = false))
                }
                SimulatedMvrPreCheckCard(
                    input = input,
                    editableFields = true,
                    initiallyExpanded = false,
                    onInputChanged = { input = it },
                    onUseInApplication = { forwarded = it },
                    testTagPrefix = "test_fin_mvr"
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(MockMvrStatusChecker.SIMULATION_BADGE).assertIsDisplayed()

        // Expand card
        composeRule.onNodeWithTag("test_fin_mvr_header_toggle").performClick()
        composeRule.waitForIdle()

        // Fill valid fields
        composeRule.onNodeWithTag("test_fin_mvr_dob_input").performTextInput("05/12/1995")
        composeRule.onNodeWithTag("test_fin_mvr_state_input").performTextInput("LA")
        composeRule.onNodeWithTag("test_fin_mvr_license_input").performTextInput("LA998811")
        composeRule.onNodeWithTag("test_fin_mvr_exp_input").performTextInput("08/2029")
        composeRule.onNodeWithTag("test_fin_mvr_valid_license_checkbox").performClick()
        composeRule.onNodeWithTag("test_fin_mvr_no_dui_checkbox").performClick()
        composeRule.onNodeWithTag("test_fin_mvr_no_accidents_checkbox").performClick()

        // Run simulated pre-check
        composeRule.onNodeWithTag("test_fin_mvr_run_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("test_fin_mvr_outcome_badge").assertIsDisplayed()
        composeRule.onNodeWithText("Eligible").assertIsDisplayed()
        composeRule.onNodeWithTag("test_fin_mvr_continue_button").performClick()
        composeRule.waitForIdle()

        assertEquals("LA", forwarded?.stateCode)
        assertEquals("LA998811", forwarded?.driverLicenseNumber)
        assertTrue(forwarded?.licenseValidNonSuspended == true)
    }

    @Test
    fun `step a readonly precheck card surfaces Action Needed when consent missing and Declined when underage`() {
        val incompleteApp = GigLeaseApplication(
            dateOfBirth = "05/12/1995",
            stateCode = "CA",
            driverLicenseNumber = "D987654",
            licenseExpiration = "09/2028",
            licenseValidNonSuspended = true,
            noDuiPast5Years = true,
            noMajorAccidentsPast3Years = true,
            mvrConsentAccepted = false
        )

        var currentApp by mutableStateOf(incompleteApp)
        composeRule.setContent {
            DriveLocalTheme {
                SimulatedMvrPreCheckCard(
                    input = MockMvrCheckInput.fromApplication(currentApp),
                    editableFields = false,
                    initiallyExpanded = true,
                    testTagPrefix = "test_step_a"
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("test_step_a_run_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Action Needed").assertIsDisplayed()

        // Switch to underage DOB -> immediately updates visible result to Declined
        currentApp = currentApp.copy(dateOfBirth = "05/12/2010", mvrConsentAccepted = true)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Declined").assertIsDisplayed()
    }

    // endregion
}
