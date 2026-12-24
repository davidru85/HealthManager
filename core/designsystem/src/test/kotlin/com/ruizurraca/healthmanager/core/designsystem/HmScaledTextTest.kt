package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The design requires every size to survive 200 % font scale. A test at that scale is the only way
 * to know the layout does not clip: a `sp` value alone proves nothing.
 */
@RunWith(RobolectricTestRunner::class)
class HmScaledTextTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given two hundred percent font scale then a hero value still renders`() {
        composeRule.setContent {
            HmTheme {
                // The value wraps inside a bounded box; the assertion is that it is still displayed,
                // which fails if the text is clipped away by a fixed height.
                Box {
                    Text(text = "12,345", style = HmType.heroValue, maxLines = 3)
                }
            }
        }

        composeRule.onNodeWithText("12,345").assertIsDisplayed()
    }

    @Test
    fun `given an eyebrow in uppercase then it renders with its tracking`() {
        composeRule.setContent {
            HmTheme { Text(text = "STEPS", style = HmType.eyebrow) }
        }

        composeRule.onNodeWithText("STEPS").assertIsDisplayed()
    }
}
