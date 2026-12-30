package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.foundation.layout.Row
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

/**
 * DESIGN §14.6: a granted chip draws the check **and** the granted copy in the weight accent; the other
 * state draws the same text with no glyph and no accent. The two differ by tone and by glyph, so the
 * meaning never rests on colour alone.
 */
@RunWith(RobolectricTestRunner::class)
class HmStatusChipTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given a granted row then the chip shows the check and the granted copy`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                Row {
                    HmStatusChip(text = "Granted", granted = true, iconTag = "chip.granted.icon")
                }
            }
        }

        composeRule.onNodeWithText("Granted").assertIsDisplayed()
        composeRule.onNodeWithTag("chip.granted.icon", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Not granted").assertDoesNotExist()
    }

    @Test
    fun `given a not-granted row then the chip shows the copy and no check`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                Row {
                    HmStatusChip(text = "Not granted", granted = false, iconTag = "chip.denied.icon")
                }
            }
        }

        composeRule.onNodeWithText("Not granted").assertIsDisplayed()
        composeRule.onNodeWithTag("chip.denied.icon", useUnmergedTree = true).assertDoesNotExist()
    }

    /** DESIGN §14.1: the chip's fill is the theme's own alpha of the weight accent, or the inner tone. */
    @Test
    fun `given each state then the fill alpha is the design's`() {
        assertEquals(0.10f, HmAccents.statusChipAlpha(dark = false))
        assertEquals(0.16f, HmAccents.statusChipAlpha(dark = true))
    }
}
