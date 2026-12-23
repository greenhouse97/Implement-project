package com.example

import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.model.PhysicalHandoverChecklistEngine
import com.example.ui.components.PhysicalHandoverChecklistCard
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
class PhysicalHandoverChecklistTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `toggleItem tracks completion timestamps ignores invalid ids and computes progress`() {
        val nowMs = 1_766_448_000_000L
        var ids = emptySet<String>()
        var stamps = emptyMap<String, String>()

        // Invalid ID is ignored
        val (invalidIds, invalidStamps) = PhysicalHandoverChecklistEngine.toggleItem(
            ids, stamps, "NOT_A_STEP", "Buyer", nowMs
        )
        assertTrue(invalidIds.isEmpty())
        assertTrue(invalidStamps.isEmpty())

        // Toggle all 6 valid steps on
        PhysicalHandoverChecklistEngine.STEPS.forEachIndexed { idx, step ->
            val result = PhysicalHandoverChecklistEngine.toggleItem(
                completedIds = ids,
                timestamps = stamps,
                itemId = step.id,
                actorLabel = if (idx % 2 == 0) "Buyer" else "Seller",
                nowMillis = nowMs
            )
            ids = result.first
            stamps = result.second
        }

        assertEquals(6, PhysicalHandoverChecklistEngine.completedCount(ids))
        assertEquals(100, PhysicalHandoverChecklistEngine.progressPercent(ids))
        assertTrue(PhysicalHandoverChecklistEngine.isComplete(ids))
        assertTrue(stamps["VIN_ODOMETER_CHECK"].orEmpty().startsWith("Buyer · "))
        assertTrue(stamps["SELLER_ID_VERIFIED"].orEmpty().startsWith("Seller · "))

        // Toggle one off clears both id and timestamp
        val (afterUncheckIds, afterUncheckStamps) = PhysicalHandoverChecklistEngine.toggleItem(
            ids, stamps, "KEYS_HANDED_OVER", "Seller", nowMs
        )
        assertEquals(5, PhysicalHandoverChecklistEngine.completedCount(afterUncheckIds))
        assertEquals(83, PhysicalHandoverChecklistEngine.progressPercent(afterUncheckIds))
        assertFalse(PhysicalHandoverChecklistEngine.isComplete(afterUncheckIds))
        assertFalse(afterUncheckStamps.containsKey("KEYS_HANDED_OVER"))
    }

    @Test
    fun `checklist card toggles steps updates progress badge and displays timestamps`() {
        val idsState = mutableStateOf(emptySet<String>())
        val stampsState = mutableStateOf(emptyMap<String, String>())

        composeRule.setContent {
            DriveLocalTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(
                        androidx.compose.foundation.rememberScrollState()
                    )
                ) {
                    PhysicalHandoverChecklistCard(
                        completedIds = idsState.value,
                        timestamps = stampsState.value,
                        isSyncedWithCounterparty = true,
                        onToggleItem = { itemId ->
                            val (nextIds, nextStamps) = PhysicalHandoverChecklistEngine.toggleItem(
                                completedIds = idsState.value,
                                timestamps = stampsState.value,
                                itemId = itemId,
                                actorLabel = "Buyer"
                            )
                            idsState.value = nextIds
                            stampsState.value = nextStamps
                        }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("handover_checklist_card").assertIsDisplayed()
        composeRule.onNodeWithText("0 of 6 completed").assertIsDisplayed()

        composeRule.onNodeWithTag("handover_item_vin_odometer_check").performClick()
        composeRule.onNodeWithText("1 of 6 completed").assertIsDisplayed()
        composeRule.onNodeWithTag("handover_timestamp_vin_odometer_check", useUnmergedTree = true)
            .assertIsDisplayed()

        PhysicalHandoverChecklistEngine.STEPS.drop(1).forEach { step ->
            composeRule.onNodeWithTag("handover_item_${step.id.lowercase()}")
                .performScrollTo()
                .performClick()
        }
        composeRule.onNodeWithTag("handover_checklist_progress_badge")
            .performScrollTo()
        composeRule.onNodeWithText("Handover Complete").assertIsDisplayed()
    }
}
