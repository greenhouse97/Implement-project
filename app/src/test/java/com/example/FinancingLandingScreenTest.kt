package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.ui.components.FinancingLandingScreen
import com.example.ui.components.FinancingOptionsHubCard
import com.example.ui.theme.DriveLocalTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class FinancingLandingScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `hub card opens financing landing page`() {
        var opened = false
        composeRule.setContent {
            DriveLocalTheme {
                FinancingOptionsHubCard(onOpenOverview = { opened = true })
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Financing Options Overview").assertIsDisplayed()
        composeRule.onNodeWithTag("financing_hub_open_button").performClick()
        composeRule.waitForIdle()
        assertTrue(opened)
    }

    @Test
    fun `landing page displays hero, nearby disclosure, highlights, placeholders, and non-deceptive copy`() {
        var checkClicks = 0
        var dismissed = false

        composeRule.setContent {
            DriveLocalTheme {
                FinancingLandingScreen(
                    onCheckOptions = { checkClicks += 1 },
                    onDismiss = { dismissed = true }
                )
            }
        }
        composeRule.waitForIdle()

        // Hero & nearby disclosure visible immediately
        composeRule.onNodeWithText("Clear, flexible financing options designed for real life")
            .assertIsDisplayed()
        composeRule.onNodeWithText(
            "No traditional credit score required — eligibility is based on a valid government-issued ID, age 21+, and driving record (MVR) review.",
            substring = true
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("financing_nearby_disclosure").assertIsDisplayed()
        composeRule.onNodeWithText("When an Application Moves Forward — Review Full Terms Before Accepting")
            .assertIsDisplayed()
        composeRule.onNodeWithText("only held for follow-up or declined for specific reasons", substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("expired, unreadable, or mismatched ID", substring = true)
            .assertIsDisplayed()

        // Ensure vague boilerplate and deceptive guaranteed-approval language are absent
        composeRule.onNodeWithText("Approval is not guaranteed", substring = true, ignoreCase = true)
            .assertDoesNotExist()
        composeRule.onNodeWithText("guarantee instant approval", substring = true, ignoreCase = true)
            .assertDoesNotExist()
        composeRule.onNodeWithText("guaranteed approval", substring = true, ignoreCase = true)
            .assertDoesNotExist()

        // Primary CTA works
        composeRule.onNodeWithTag("financing_check_options_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, checkClicks)

        // All four highlights render
        val scroller = composeRule.onNode(hasScrollToNodeAction())
        scroller.performScrollToNode(hasTestTag("financing_highlight_90_days"))
        composeRule.onNodeWithText("No payments for up to 90 days").assertIsDisplayed()

        scroller.performScrollToNode(hasTestTag("financing_highlight_zero_down"))
        composeRule.onNodeWithText("\$0-down options").assertIsDisplayed()

        scroller.performScrollToNode(hasTestTag("financing_highlight_proof"))
        composeRule.onNodeWithText("Third-party service payment proof").assertIsDisplayed()

        scroller.performScrollToNode(hasTestTag("financing_highlight_id_decision"))
        composeRule.onNodeWithText("Fast decisions with valid ID").assertIsDisplayed()
        composeRule.onNodeWithText("Valid ID · 21+ · MVR").assertIsDisplayed()

        // Placeholders for unconfirmed terms render cleanly
        scroller.performScrollToNode(hasTestTag("financing_terms_ledger"))
        composeRule.onNodeWithText("Eligibility Basis").assertIsDisplayed()
        composeRule.onNodeWithText("[APR PLACEHOLDER]").assertIsDisplayed()
        composeRule.onNodeWithText("[FEES PLACEHOLDER]").assertIsDisplayed()
        composeRule.onNodeWithText("[REPAYMENT SCHEDULE PLACEHOLDER]").assertIsDisplayed()
        composeRule.onNodeWithText("[OFFER EXPIRATION DATE PLACEHOLDER]").assertIsDisplayed()
        composeRule.onNodeWithText("[PROVIDER NAME, LICENSE & CONTACT PLACEHOLDER]").assertIsDisplayed()

        // Expandable full disclosures
        scroller.performScrollToNode(hasTestTag("financing_disclosure_toggle"))
        composeRule.onNodeWithTag("financing_disclosure_toggle").performClick()
        composeRule.waitForIdle()
        scroller.performScrollToNode(hasText("Informational overview for", substring = true))
        composeRule.onNodeWithText("Informational overview for", substring = true).assertIsDisplayed()

        // Bottom CTA and Close work
        scroller.performScrollToNode(hasTestTag("financing_bottom_check_options_button"))
        composeRule.onNodeWithTag("financing_bottom_check_options_button").performClick()
        composeRule.waitForIdle()
        assertEquals(2, checkClicks)

        scroller.performScrollToNode(hasTestTag("financing_close_button"))
        composeRule.onNodeWithTag("financing_close_button").performClick()
        composeRule.waitForIdle()
        assertTrue(dismissed)
    }
}
