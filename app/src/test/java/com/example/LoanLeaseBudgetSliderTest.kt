package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import com.example.data.model.CarListing
import com.example.data.model.FinancingMode
import com.example.data.model.LoanLeaseCalculator
import com.example.ui.components.LoanLeaseCalculatorCard
import com.example.ui.theme.DriveLocalTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class LoanLeaseBudgetSliderTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleListing(price: Long = 20_000L): CarListing = CarListing(
        id = "car_budget_test_1",
        title = "2022 Toyota Camry SE",
        make = "Toyota",
        model = "Camry SE",
        year = 2022L,
        price = price,
        mileage = 28_000L,
        city = "Austin, TX",
        sellerId = "seller_1",
        sellerName = "Alex M.",
        status = "active"
    )

    @Test
    fun `solveDownPaymentPercentForMonthlyBudget solves loan and lease targets accurately`() {
        // $20,000 at 6.5% for 36 mo -> 0% down is ~$613/mo, 50% down is ~$306/mo
        val highBudgetDown = LoanLeaseCalculator.solveDownPaymentPercentForMonthlyBudget(
            vehiclePrice = 20_000L,
            mode = FinancingMode.LOAN,
            targetMonthlyBudgetUsd = 700L,
            interestRatePercent = 6.5,
            termMonths = 36
        )
        assertEquals(0, highBudgetDown)

        val midBudgetDown = LoanLeaseCalculator.solveDownPaymentPercentForMonthlyBudget(
            vehiclePrice = 20_000L,
            mode = FinancingMode.LOAN,
            targetMonthlyBudgetUsd = 450L,
            interestRatePercent = 6.5,
            termMonths = 36
        )
        assertTrue(midBudgetDown in 25..30)
        val solvedEstimate = LoanLeaseCalculator.calculate(
            vehiclePrice = 20_000L,
            mode = FinancingMode.LOAN,
            downPaymentPercent = midBudgetDown,
            interestRatePercent = 6.5,
            termMonths = 36
        )
        assertTrue(solvedEstimate.monthlyPayment <= 450L)

        // Lease mode target
        val leaseDown = LoanLeaseCalculator.solveDownPaymentPercentForMonthlyBudget(
            vehiclePrice = 25_000L,
            mode = FinancingMode.LEASE,
            targetMonthlyBudgetUsd = 350L,
            interestRatePercent = 5.9,
            termMonths = 36,
            residualPercent = 55
        )
        val leaseEstimate = LoanLeaseCalculator.calculate(
            vehiclePrice = 25_000L,
            mode = FinancingMode.LEASE,
            downPaymentPercent = leaseDown,
            interestRatePercent = 5.9,
            termMonths = 36,
            residualPercent = 55
        )
        assertTrue(leaseEstimate.monthlyPayment <= 350L)
    }

    @Test
    fun `evaluateBudgetFit detects within budget, reachable overage, and unreachable at max down`() {
        val reachable = LoanLeaseCalculator.evaluateBudgetFit(
            vehiclePrice = 20_000L,
            mode = FinancingMode.LOAN,
            downPaymentPercent = 0,
            targetMonthlyBudgetUsd = 450L,
            interestRatePercent = 6.5,
            termMonths = 36
        )
        assertFalse(reachable.isWithinBudget)
        assertTrue(reachable.reachableAtMaxDown)
        assertTrue(reachable.monthlyDeltaUsd > 0L)
        assertTrue(reachable.recommendedDownPaymentPercent in 25..30)

        val unreachable = LoanLeaseCalculator.evaluateBudgetFit(
            vehiclePrice = 20_000L,
            mode = FinancingMode.LOAN,
            downPaymentPercent = 50,
            targetMonthlyBudgetUsd = 200L,
            interestRatePercent = 6.5,
            termMonths = 36
        )
        assertFalse(unreachable.isWithinBudget)
        assertFalse(unreachable.reachableAtMaxDown)
        assertEquals(50, unreachable.recommendedDownPaymentPercent)

        val range = LoanLeaseCalculator.budgetSliderRange(
            vehiclePrice = 20_000L,
            mode = FinancingMode.LOAN,
            interestRatePercent = 6.5,
            termMonths = 36
        )
        assertTrue(range.start >= 50f)
        assertTrue(range.endInclusive > range.start)
    }

    @Test
    fun `vehicle financing card connects down payment and monthly budget sliders interactively`() {
        composeRule.setContent {
            DriveLocalTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    LoanLeaseCalculatorCard(
                        listing = sampleListing(20_000L),
                        selectedPaymentMethod = "Cash",
                        isOwner = false,
                        onAskSeller = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Both sliders & budget readout render cleanly
        composeRule.onNodeWithTag("down_payment_slider").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("monthly_budget_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("monthly_budget_slider").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("monthly_budget_readout").assertIsDisplayed()

        // Drag/set monthly budget slider down to $400/mo -> auto-sync raises down payment %
        composeRule.onNodeWithTag("monthly_budget_slider").performSemanticsAction(
            SemanticsActions.SetProgress
        ) { action ->
            action(400f)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("monthly_budget_readout")
            .assertTextContains("$400 / mo", substring = true)
        composeRule.onNodeWithTag("down_payment_readout")
            .assertTextContains("%", substring = true)
        composeRule.onNodeWithTag("monthly_budget_fit_headline")
            .assertTextContains("Within budget", substring = true)

        // Now tap $0 Down chip -> monthly payment rises above $400/mo budget and banner shows quick fix
        composeRule.onNodeWithTag("deposit_chip_0").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("down_payment_readout")
            .assertTextContains("$0 (No Deposit)", substring = true)
        composeRule.onNodeWithTag("monthly_budget_fit_headline")
            .assertTextContains("over your $400/mo target", substring = true)
        composeRule.onNodeWithTag("hero_budget_comparison_label")
            .performScrollTo()
            .assertTextContains("over", substring = true)

        // Tapping recommended down payment button brings payment back within budget
        composeRule.onNodeWithTag("apply_recommended_down_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("monthly_budget_fit_headline")
            .performScrollTo()
            .assertTextContains("Within budget", substring = true)

        // Switching to Lease mode preserves both interactive sliders
        composeRule.onNodeWithTag("calculator_mode_lease").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("down_payment_slider").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("monthly_budget_slider").performScrollTo().assertIsDisplayed()
    }
}
