package com.ruizurraca.healthmanager

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.ImportProgress
import com.ruizurraca.healthmanager.feature.steps.StepsCard
import com.ruizurraca.healthmanager.feature.steps.StepsCardUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Large-font behaviour. The value must stay reachable at 2.0 scale: a card whose number is ellipsised
 * at the largest font has failed the user who needs the largest font, which is the whole point of the
 * setting.
 *
 * Robolectric drives the scale through `@Config(fontScale = ...)`, the observable knob available in a
 * JVM test. Actual glyph truncation is not visible to semantics, so this pins presence and reachability;
 * the visual pass on a device is recorded in the verification log and is not claimed here.
 */
@RunWith(RobolectricTestRunner::class)
class FontScaleTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun render() {
        // `Content`, not `Importing`: the importing state shows progress instead of a value, so a value
        // assertion there would be testing a node the card deliberately does not draw.
        composeRule.setContent {
            HmTheme {
                StepsCard(StepsCardUiState.Content(aStepsContent()), onGrant = {})
            }
        }
    }

    private fun aStepsContent() =
        com.ruizurraca.healthmanager.feature.steps.StepsContent(
            value = "1,234",
            caption = "Today",
            week = emptyList(),
            accessibilityValue = "1,234 steps",
        )

    @Test
    @Config(fontScale = 2.0f)
    fun `given font scale 2 then the value stays displayed`() {
        render()

        composeRule.onNodeWithTag("steps.value", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `given font scale 1_3 then the value stays displayed`() {
        render()

        composeRule.onNodeWithTag("steps.value", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    @Config(fontScale = 2.0f)
    fun `given font scale 2 while importing then the progress line stays displayed`() {
        composeRule.setContent {
            HmTheme { StepsCard(StepsCardUiState.Importing(ImportProgress(2, 5), null), onGrant = {}) }
        }

        composeRule.onNodeWithTag("steps.importing_text").assertIsDisplayed()
    }
}
