package com.ruizurraca.healthmanager.core.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * ADR-039: without an action the pill is inert (no click node, a disabled node); with one it is a button. In
 * both cases it carries a name a screen reader can announce.
 */
@RunWith(RobolectricTestRunner::class)
class AiPillTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given the pill then its label is shown and it is disabled`() {
        composeRule.setContent { HmTheme { AiPill() } }

        composeRule.onNodeWithTag("metrics.ai_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("metrics.ai_pill").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Disabled))
    }

    @Test
    fun `given the pill then it announces the AI analysis label`() {
        composeRule.setContent { HmTheme { AiPill() } }

        composeRule.onNodeWithTag("metrics.ai_pill").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("AI analysis")),
        )
    }

    @Test
    fun `given a tap on the pill then nothing happens and no click action exists`() {
        composeRule.setContent { HmTheme { AiPill() } }

        // performClick on a node with no click action is the assertion: it must not throw a fake success.
        composeRule.onNodeWithTag("metrics.ai_pill").performClick()

        composeRule.onNodeWithTag("metrics.ai_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("metrics.ai_pill").assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
    }

    @Test
    fun `given an action when tapped then it is invoked once`() {
        var taps = 0
        composeRule.setContent { HmTheme { AiPill(onClick = { taps++ }) } }

        composeRule
            .onNodeWithTag(
                "metrics.ai_pill",
            ).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Disabled))
        composeRule.onNodeWithTag("metrics.ai_pill").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button),
        )
        composeRule.onNodeWithTag("metrics.ai_pill").performClick()

        assertThat(taps).isEqualTo(1)
    }

    @Test
    fun `given ASK then it announces Ask the AI`() {
        composeRule.setContent { HmTheme { AiPill(kind = AiPillKind.ASK) } }

        composeRule.onNodeWithTag("metrics.ai_pill").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Ask the AI")),
        )
    }

    @Test
    fun `given font scale 2 then the label is not clipped`() {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                HmTheme { AiPill(kind = AiPillKind.ASK, onClick = {}) }
            }
        }

        composeRule.onNodeWithText("Ask the AI", useUnmergedTree = true).assertIsDisplayed()
    }
}
