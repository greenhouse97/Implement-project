package com.example

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.example.data.model.BuyerRegistrationLocation
import com.example.data.model.CarListing
import com.example.data.model.FinancingMode
import com.example.data.model.JurisdictionRegistrationEngine
import com.example.data.model.LoanLeaseCalculator
import com.example.data.model.RegistrationPrepDraft
import com.example.data.model.TitleServiceType
import com.example.data.model.TrueCostAssumptions
import com.example.data.model.TrueCostAssumptionsRecord
import com.example.data.model.TrueCostCategory
import com.example.data.model.TrueCostCompareEngine
import com.example.data.model.TrueCostValueSource
import com.example.data.model.UiState
import com.example.ui.components.CompareModalTab
import com.example.ui.components.QuickCompareModalSheet
import com.example.ui.theme.DriveLocalTheme
import com.example.ui.viewmodel.ListingWithDistance
import com.example.ui.viewmodel.TrueCostSaveState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.roundToLong

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class TrueCostCompareTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val gasCar = CarListing(
        id = "car_civic",
        sellerId = "s1",
        sellerName = "Alice",
        title = "2022 Honda Civic EX",
        make = "Honda",
        model = "Civic",
        year = 2022L,
        price = 22_000L,
        mileage = 24_000L,
        fuelType = "Gasoline",
        mpgCombined = 36L,
        city = "Austin, TX",
        status = "active"
    )

    private val evCar = CarListing(
        id = "car_model3",
        sellerId = "s2",
        sellerName = "Bob",
        title = "2023 Tesla Model 3",
        make = "Tesla",
        model = "Model 3",
        year = 2023L,
        price = 32_000L,
        mileage = 18_000L,
        fuelType = "Electric",
        mpgCombined = 132L,
        city = "San Francisco, CA",
        status = "active"
    )

    private val missingMpgCar = CarListing(
        id = "car_mystery",
        sellerId = "s3",
        sellerName = "Cara",
        title = "2019 Subaru Outback",
        make = "Subaru",
        model = "Outback",
        year = 2019L,
        price = 19_000L,
        mileage = 55_000L,
        fuelType = "Gasoline",
        mpgCombined = null,
        city = "Seattle, WA",
        status = "active"
    )

    private val soldCar = CarListing(
        id = "car_sold",
        sellerId = "s4",
        sellerName = "Dan",
        title = "2018 Mazda 3",
        price = 14_000L,
        fuelType = "Gasoline",
        mpgCombined = 31L,
        city = "Austin, TX",
        status = "sold"
    )

    private val sfLocation = BuyerRegistrationLocation(
        stateCode = "CA",
        countyName = "San Francisco County",
        cityName = "San Francisco"
    )

    private val austinLocation = BuyerRegistrationLocation(
        stateCode = "TX",
        countyName = "Travis County",
        cityName = "Austin"
    )

    @Test
    fun `reuses LoanLeaseCalculator and JurisdictionRegistrationEngine using buyer destination instead of seller city`() {
        // gasCar is listed in Austin, TX, while buyer registers in San Francisco, CA
        val assumptions = TrueCostAssumptions(
            downPaymentUsd = 2_000L,
            loanTermMonths = 60,
            aprPercent = 6.9,
            annualMiles = 12_000L,
            fuelPricePerGallon = 3.60,
            monthlyInsuranceUsd = 140.0,
            monthlyMaintenanceUsd = 60.0,
            registrationLocation = sfLocation
        )

        val result = TrueCostCompareEngine.calculateVehicle(gasCar, assumptions)

        val expectedLoan = LoanLeaseCalculator.calculate(
            vehiclePrice = 20_000L,
            mode = FinancingMode.LOAN,
            downPaymentPercent = 0,
            interestRatePercent = 6.9,
            termMonths = 60
        )
        val expectedSfReg = JurisdictionRegistrationEngine.calculateBreakdown(
            vehiclePrice = gasCar.price,
            draft = RegistrationPrepDraft(
                listingId = gasCar.id,
                stateCode = "CA",
                countyName = "San Francisco County",
                cityName = "San Francisco",
                titleServiceType = TitleServiceType.FIRST_TIME,
                includeOnlineNotary = false,
                includePrintableTransitPass = false
            )
        )
        val txReg = JurisdictionRegistrationEngine.calculateBreakdown(
            vehiclePrice = gasCar.price,
            draft = RegistrationPrepDraft(
                listingId = gasCar.id,
                stateCode = "TX",
                countyName = "Travis County",
                cityName = "Austin",
                titleServiceType = TitleServiceType.FIRST_TIME,
                includeOnlineNotary = false,
                includePrintableTransitPass = false
            )
        )

        val expectedFuelYear = (12_000.0 / 36.0 * 3.60).roundToLong() // 1200
        val expectedFuelMonth = ((12_000.0 / 36.0 * 3.60) / 12.0).roundToLong() // 100
        val expectedRegMonth = (expectedSfReg.totalEstimatedClosingFeesUsd / 12.0).roundToLong()

        assertFalse(result.isPartialEstimate)
        assertTrue(result.isTitleRegAvailable)
        assertTrue(result.isFirstYearTotalAvailable)
        assertTrue(result.missingCategories.isEmpty())
        assertEquals("CA", result.stateCode)
        assertEquals("San Francisco County", result.countyName)
        assertEquals("San Francisco", result.cityName)
        assertEquals(TrueCostValueSource.JURISDICTION_DERIVED, result.titleAndRegistration.sourceType)
        assertEquals(TrueCostValueSource.USER_ENTERED, result.financing.sourceType)
        assertEquals(TrueCostValueSource.LISTING_AND_USER, result.fuelOrCharging.sourceType)
        assertEquals(TrueCostValueSource.USER_ENTERED, result.insurance.sourceType)
        assertEquals(TrueCostValueSource.USER_ENTERED, result.maintenance.sourceType)
        assertEquals(expectedLoan.monthlyPayment, result.financing.monthlyUsd)
        assertEquals(expectedLoan.monthlyPayment * 12L, result.financing.firstYearUsd)
        assertEquals(expectedFuelYear, result.fuelOrCharging.firstYearUsd)
        assertEquals(expectedFuelMonth, result.fuelOrCharging.monthlyUsd)
        assertEquals(expectedSfReg.totalEstimatedClosingFeesUsd, result.titleAndRegistration.firstYearUsd)
        assertNotEquals(txReg.totalEstimatedClosingFeesUsd, result.titleAndRegistration.firstYearUsd)
        assertEquals(expectedRegMonth, result.titleAndRegistration.monthlyUsd)
        assertEquals(
            expectedLoan.monthlyPayment + expectedFuelMonth + 140L + 60L + expectedRegMonth,
            result.estimatedMonthlyTotalUsd
        )
        assertEquals(
            (expectedLoan.monthlyPayment * 12L) + expectedFuelYear + 1_680L + 720L + expectedSfReg.totalEstimatedClosingFeesUsd,
            result.estimatedFirstYearTotalUsd
        )

        // Switching buyer destination from CA to TX recalculates fees and first-year total immediately
        val txResult = TrueCostCompareEngine.calculateVehicle(
            gasCar,
            assumptions.copy(registrationLocation = austinLocation)
        )
        assertEquals("TX", txResult.stateCode)
        assertEquals(txReg.totalEstimatedClosingFeesUsd, txResult.titleAndRegistration.firstYearUsd)
        assertNotEquals(result.estimatedFirstYearTotalUsd, txResult.estimatedFirstYearTotalUsd)
    }

    @Test
    fun `incomplete or unsupported destination keeps fees and first-year total unavailable without substituting listing city`() {
        val cases = listOf(
            BuyerRegistrationLocation(),
            BuyerRegistrationLocation(stateCode = "CA"),
            BuyerRegistrationLocation(stateCode = "CA", countyName = "San Francisco County"),
            BuyerRegistrationLocation(stateCode = "ZZ", countyName = "Fake County", cityName = "Fake City"),
            BuyerRegistrationLocation(stateCode = "CA", countyName = "Travis County", cityName = "Austin"),
            BuyerRegistrationLocation(stateCode = "TX", countyName = "Travis County", cityName = "San Francisco")
        )

        for (loc in cases) {
            val summary = TrueCostCompareEngine.compare(
                listings = listOf(gasCar, evCar),
                assumptions = TrueCostAssumptions(
                    monthlyInsuranceUsd = 140.0,
                    monthlyMaintenanceUsd = 60.0,
                    registrationLocation = loc
                )
            )
            assertFalse("Expected locationResolved=false for $loc", summary.locationResolved)
            assertNotNull("Expected status message for $loc", summary.locationStatusMessage)
            assertFalse("Expected comparableTotalsEnabled=false for $loc", summary.comparableTotalsEnabled)
            assertNull(summary.lowestFirstYearListingId)
            assertNull(summary.lowestMonthlyListingId)

            val b = summary.breakdowns.first()
            assertFalse(b.isTitleRegAvailable)
            assertFalse(b.isFirstYearTotalAvailable)
            assertNull(b.titleAndRegistration.monthlyUsd)
            assertNull(b.titleAndRegistration.firstYearUsd)
            assertEquals(TrueCostCompareEngine.UNAVAILABLE_LABEL, b.titleAndRegistration.detailNote)
            assertEquals(TrueCostValueSource.UNAVAILABLE, b.titleAndRegistration.sourceType)
            assertNull(b.estimatedFirstYearTotalUsd)
            assertNull(b.stateCode)
            assertNull(b.cityName)
            assertTrue(b.missingCategories.contains(TrueCostCategory.TITLE_REGISTRATION))
        }
    }

    @Test
    fun `ev charging calculation uses 33_7 kWh per MPGe and electricity rate`() {
        val assumptions = TrueCostAssumptions(
            annualMiles = 12_000L,
            electricityPricePerKwh = 0.20,
            monthlyInsuranceUsd = 150.0,
            monthlyMaintenanceUsd = 30.0,
            registrationLocation = sfLocation
        )
        val result = TrueCostCompareEngine.calculateVehicle(evCar, assumptions)
        val expectedYear = (12_000.0 * (TrueCostCompareEngine.KWH_PER_MPGE / 132.0) * 0.20).roundToLong()
        val expectedMonth = ((12_000.0 * (TrueCostCompareEngine.KWH_PER_MPGE / 132.0) * 0.20) / 12.0).roundToLong()

        assertTrue(result.isElectric)
        assertEquals("MPGe", result.efficiencyUnit)
        assertEquals(expectedYear, result.fuelOrCharging.firstYearUsd)
        assertEquals(expectedMonth, result.fuelOrCharging.monthlyUsd)
        assertTrue(result.fuelOrCharging.detailNote.contains("33.7"))
    }

    @Test
    fun `missing efficiency and blank budgets prevent unfair winner badge even with valid buyer destination`() {
        val defaultsWithLoc = TrueCostAssumptions(registrationLocation = sfLocation)
        val summary = TrueCostCompareEngine.compare(listOf(gasCar, missingMpgCar), defaultsWithLoc)

        val gasBreakdown = summary.breakdowns.first { it.listingId == gasCar.id }
        val mysteryBreakdown = summary.breakdowns.first { it.listingId == missingMpgCar.id }

        assertNull(gasBreakdown.insurance.monthlyUsd)
        assertEquals(TrueCostCompareEngine.NOT_PROVIDED_LABEL, gasBreakdown.insurance.detailNote)
        assertNull(gasBreakdown.maintenance.monthlyUsd)
        assertTrue(gasBreakdown.isPartialEstimate)
        assertEquals(
            setOf(TrueCostCategory.INSURANCE, TrueCostCategory.MAINTENANCE),
            gasBreakdown.missingCategories.toSet()
        )
        assertNull(mysteryBreakdown.fuelOrCharging.monthlyUsd)
        assertTrue(mysteryBreakdown.missingCategories.contains(TrueCostCategory.FUEL_CHARGING))

        assertFalse(summary.comparableTotalsEnabled)
        assertNull(summary.lowestMonthlyListingId)
        assertNull(summary.lowestFirstYearListingId)

        val withOverride = defaultsWithLoc.copy(efficiencyOverrides = mapOf(missingMpgCar.id to 28.0))
        val updated = TrueCostCompareEngine.compare(listOf(gasCar, missingMpgCar), withOverride)
        assertTrue(updated.comparableTotalsEnabled)
        assertNotNull(updated.lowestFirstYearListingId)
    }

    @Test
    fun `assumptions firestore serialization strips nulls omits efficiencyOverrides and clamps bounds`() {
        val assumptions = TrueCostAssumptions(
            downPaymentUsd = 3_500L,
            loanTermMonths = 48,
            aprPercent = 5.4,
            annualMiles = 15_000L,
            fuelPricePerGallon = 4.10,
            electricityPricePerKwh = null,
            efficiencyOverrides = mapOf("car_civic" to 40.0),
            monthlyInsuranceUsd = 185.0,
            monthlyMaintenanceUsd = null,
            registrationLocation = BuyerRegistrationLocation(" ca ", " San Francisco County ", " San Francisco ")
        )

        val map = assumptions.toFirestoreMap()
        assertFalse(map.containsKey("efficiencyOverrides"))
        assertFalse(map.containsKey("electricityPricePerKwh"))
        assertFalse(map.containsKey("monthlyMaintenanceUsd"))
        assertEquals(3_500L, map["downPaymentUsd"])
        assertEquals(48L, map["loanTermMonths"])
        assertEquals(5.4, map["aprPercent"])
        assertEquals(15_000L, map["annualMiles"])
        assertEquals(4.10, map["fuelPricePerGallon"])
        assertEquals(185.0, map["monthlyInsuranceUsd"])
        assertEquals("CA", map["registrationStateCode"])
        assertEquals("San Francisco County", map["registrationCountyName"])
        assertEquals("San Francisco", map["registrationCityName"])
        assertTrue(map.containsKey("savedAt"))

        val record = TrueCostAssumptionsRecord(
            downPaymentUsd = 3_500L,
            loanTermMonths = 48L,
            aprPercent = 5.4,
            annualMiles = 15_000L,
            fuelPricePerGallon = 4.10,
            electricityPricePerKwh = null,
            monthlyInsuranceUsd = 185.0,
            monthlyMaintenanceUsd = null,
            registrationStateCode = "ca",
            registrationCountyName = "San Francisco County",
            registrationCityName = "San Francisco"
        )
        val decoded = record.toAssumptions()
        assertTrue(assumptions.isSamePersistedValues(decoded))
        assertTrue(decoded.efficiencyOverrides.isEmpty())

        // Out-of-bounds values clamp cleanly on decode
        val clamped = TrueCostAssumptionsRecord(
            downPaymentUsd = -100L,
            loanTermMonths = 120L,
            aprPercent = 99.0,
            annualMiles = 999_999L,
            fuelPricePerGallon = 100.0
        ).toAssumptions()
        assertEquals(0L, clamped.downPaymentUsd)
        assertEquals(84, clamped.loanTermMonths)
        assertEquals(25.0, clamped.aprPercent, 0.001)
        assertEquals(TrueCostAssumptions.MAX_ANNUAL_MILES, clamped.annualMiles)
        assertNull(clamped.fuelPricePerGallon)
    }

    @Test
    fun `handles edge cases down payment exceeds price, zero APR, zero miles, invalid term, max 3 cars`() {
        val paidInFull = TrueCostCompareEngine.calculateVehicle(
            gasCar,
            TrueCostAssumptions(
                downPaymentUsd = 99_000L,
                annualMiles = 0L,
                fuelPricePerGallon = null,
                registrationLocation = sfLocation
            )
        )
        assertEquals(22_000L, paidInFull.downPaymentAppliedUsd)
        assertEquals(0L, paidInFull.financedAmountUsd)
        assertEquals(0L, paidInFull.financing.monthlyUsd)
        assertEquals(0L, paidInFull.fuelOrCharging.monthlyUsd)

        val zeroApr = TrueCostCompareEngine.calculateVehicle(
            gasCar,
            TrueCostAssumptions(downPaymentUsd = 10_000L, loanTermMonths = 60, aprPercent = 0.0)
        )
        assertEquals(200L, zeroApr.financing.monthlyUsd)
        assertEquals(2_400L, zeroApr.financing.firstYearUsd)

        val invalidTerm = TrueCostCompareEngine.calculateVehicle(
            gasCar,
            TrueCostAssumptions(downPaymentUsd = 0L, loanTermMonths = 0)
        )
        assertNull(invalidTerm.financing.monthlyUsd)
        assertTrue(invalidTerm.missingCategories.contains(TrueCostCategory.FINANCING))

        val cappedSummary = TrueCostCompareEngine.compare(
            listOf(gasCar, evCar, missingMpgCar, soldCar),
            TrueCostAssumptions.defaults()
        )
        assertEquals(3, cappedSummary.breakdowns.size)
    }

    @Test
    fun `standalone SearchableStatePickerDialog renders and filters`() {
        var picked = ""
        composeRule.setContent {
            DriveLocalTheme {
                com.example.ui.components.SearchableStatePickerDialog(
                    selectedStateCode = "",
                    onSelectState = { picked = it.stateCode },
                    onDismissRequest = {}
                )
            }
        }
        composeRule.onNodeWithTag("searchable_state_picker_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("state_picker_search_input").performTextInput("California")
        composeRule.onNodeWithTag("state_picker_item_CA").performClick()
        assertEquals("CA", picked)
    }

    @Test
    fun `QuickCompareModalSheet searchable state county city pickers replace Unavailable and recalculate totals`() {
        val selected = listOf(
            ListingWithDistance(gasCar, 4.2),
            ListingWithDistance(missingMpgCar, 8.5)
        )
        var resetCalled = false

        composeRule.setContent {
            DriveLocalTheme {
                QuickCompareModalSheet(
                    selectedListings = selected,
                    sellerRatingsMap = emptyMap(),
                    verifiedSellerIds = emptySet(),
                    onRemoveListing = {},
                    onOpenListing = {},
                    onClearAll = {},
                    onDismiss = {},
                    availableListings = selected + ListingWithDistance(evCar, 6.0),
                    onAddListing = {},
                    initialTab = CompareModalTab.SPECS,
                    onResetSavedAssumptions = { resetCalled = true }
                )
            }
        }

        // Specs tab still works as default
        composeRule.onNodeWithTag("compare_column_car_civic").assertIsDisplayed()

        // Switch to True Cost tab
        composeRule.onNodeWithTag("compare_tab_true_cost").performClick()
        composeRule.onNodeWithTag("true_cost_compare_section").assertIsDisplayed()
        composeRule.onNodeWithTag("true_cost_disclaimer_banner")
            .assertTextContains("not financing, insurance, or tax quotes", substring = true)

        // Without buyer destination, Year 1 total and Title/Reg are Unavailable
        composeRule.onNodeWithTag("true_cost_location_status_message")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("true_cost_year1_total_car_civic")
            .performScrollTo()
            .assertTextContains("Unavailable", substring = true)
        composeRule.onNodeWithTag("true_cost_cat_title_registration_car_civic")
            .performScrollTo()
            .assertTextContains("Unavailable", substring = true)

        // Pick State: CA -> County: San Francisco County -> City: San Francisco
        composeRule.onNodeWithTag("true_cost_state_picker_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("searchable_state_picker_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("state_picker_search_input").performTextInput("California")
        composeRule.onNodeWithTag("state_picker_item_CA").performClick()
        composeRule.waitForIdle()

        // Still incomplete after state only
        composeRule.onNodeWithTag("true_cost_year1_total_car_civic")
            .performScrollTo()
            .assertTextContains("Unavailable", substring = true)

        composeRule.onNodeWithTag("true_cost_county_picker_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("searchable_county_picker_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("county_picker_item_San Francisco County").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("true_cost_city_picker_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("searchable_city_picker_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("city_picker_item_San Francisco").performClick()
        composeRule.waitForIdle()

        // Now Year 1 total is calculated with a dollar value and source badge shows Jurisdiction estimate
        val year1Node = composeRule.onNodeWithTag("true_cost_year1_total_car_civic").performScrollTo()
        val year1Text = year1Node.fetchSemanticsNode().config
            .getOrNull(SemanticsProperties.Text)?.joinToString("").orEmpty()
        assertTrue("Expected dollar Year 1 total after choosing SF, CA, got: $year1Text", year1Text.startsWith("$"))
        composeRule.onNodeWithTag("true_cost_cat_title_registration_car_civic")
            .performScrollTo()
            .assertTextContains("Jurisdiction estimate", substring = true)

        // Enter insurance and maintenance -> monthly total increases
        val beforeMonthly = composeRule.onNodeWithTag("true_cost_monthly_total_car_civic")
            .fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text)?.joinToString("").orEmpty()
        composeRule.onNodeWithTag("true_cost_insurance_input").performScrollTo().performTextInput("150")
        composeRule.onNodeWithTag("true_cost_maintenance_input").performScrollTo().performTextInput("50")
        val afterMonthly = composeRule.onNodeWithTag("true_cost_monthly_total_car_civic")
            .fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text)?.joinToString("").orEmpty()
        assertNotEquals(beforeMonthly, afterMonthly)

        // Reset restores defaults, clears destination back to Unavailable, and calls callback
        composeRule.onNodeWithTag("true_cost_reset_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(resetCalled)
        composeRule.onNodeWithTag("true_cost_year1_total_car_civic")
            .performScrollTo()
            .assertTextContains("Unavailable", substring = true)
    }

    @Test
    fun `QuickCompareModalSheet surfaces loading error retry and save callbacks for saved preferences`() {
        var retried = false
        var savedSnapshot: TrueCostAssumptions? = null
        val selected = listOf(ListingWithDistance(gasCar, 4.2))

        composeRule.setContent {
            DriveLocalTheme {
                QuickCompareModalSheet(
                    selectedListings = selected,
                    sellerRatingsMap = emptyMap(),
                    verifiedSellerIds = emptySet(),
                    onRemoveListing = {},
                    onOpenListing = {},
                    onClearAll = {},
                    onDismiss = {},
                    initialTab = CompareModalTab.TRUE_COST,
                    savedPrefsState = UiState.Error("Permission denied loading saved preferences"),
                    saveState = TrueCostSaveState.Error("Save failed: offline"),
                    onSaveAssumptions = { savedSnapshot = it },
                    onRetryLoadPrefs = { retried = true }
                )
            }
        }

        composeRule.onNodeWithTag("true_cost_prefs_error_banner").assertIsDisplayed()
        composeRule.onNodeWithText("Permission denied loading saved preferences").assertIsDisplayed()
        composeRule.onNodeWithTag("true_cost_save_error_banner")
            .assertIsDisplayed()
            .assertTextContains("Save failed: offline", substring = true)

        composeRule.onNodeWithTag("true_cost_retry_load_button").performClick()
        assertTrue(retried)

        composeRule.onNodeWithTag("true_cost_insurance_input").performScrollTo().performTextInput("175")
        composeRule.onNodeWithTag("true_cost_save_button").performScrollTo().performClick()
        assertNotNull(savedSnapshot)
        assertEquals(175.0, savedSnapshot?.monthlyInsuranceUsd ?: 0.0, 0.01)

        // Confirm Value-source legend chips exist
        composeRule.onNodeWithTag("true_cost_source_legend").performScrollTo().assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("User input").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun `QuickCompareModalSheet hydrates saved preferences and Add Car dialog filters sold listings`() {
        var addedId: String? = null
        var removedId: String? = null
        val savedAssumptions = TrueCostAssumptions(
            downPaymentUsd = 4_000L,
            loanTermMonths = 48,
            aprPercent = 5.5,
            annualMiles = 10_000L,
            fuelPricePerGallon = 4.00,
            monthlyInsuranceUsd = 130.0,
            monthlyMaintenanceUsd = 45.0,
            registrationLocation = austinLocation
        )
        val selected = listOf(ListingWithDistance(gasCar, 4.2))
        val available = listOf(
            ListingWithDistance(gasCar, 4.2),
            ListingWithDistance(evCar, 6.0),
            ListingWithDistance(soldCar, 2.0)
        )

        composeRule.setContent {
            DriveLocalTheme {
                QuickCompareModalSheet(
                    selectedListings = selected,
                    sellerRatingsMap = emptyMap(),
                    verifiedSellerIds = emptySet(),
                    onRemoveListing = { removedId = it },
                    onOpenListing = {},
                    onClearAll = {},
                    onDismiss = {},
                    availableListings = available,
                    onAddListing = { addedId = it },
                    initialTab = CompareModalTab.TRUE_COST,
                    savedPrefsState = UiState.Success(savedAssumptions),
                    onSaveAssumptions = {}
                )
            }
        }

        // Hydrated status banner and active summary show saved destination
        composeRule.onNodeWithTag("true_cost_prefs_status_banner")
            .assertIsDisplayed()
            .assertTextContains("Using saved profile assumptions", substring = true)
        composeRule.onNodeWithTag("true_cost_active_assumptions_summary")
            .assertTextContains("Austin, Travis County, TX", substring = true)

        // Open Add Car dialog
        composeRule.onNodeWithTag("compare_add_car_button").performClick()
        composeRule.onNodeWithTag("compare_add_picker_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("2018 Mazda 3").assertDoesNotExist()
        composeRule.onNodeWithTag("compare_add_option_car_model3").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("compare_add_picker_dialog").assertDoesNotExist()
        assertEquals("car_model3", addedId)

        // Collapse assumptions and scroll outer sheet to reach Remove inside nested horizontalScroll card
        composeRule.onNodeWithTag("true_cost_toggle_assumptions_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_compare_modal_sheet").performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("compare_remove_car_civic")
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()
        assertEquals("car_civic", removedId)
    }
}
