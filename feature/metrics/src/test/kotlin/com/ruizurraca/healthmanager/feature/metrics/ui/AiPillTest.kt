package com.ruizurraca.healthmanager.feature.metrics.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The pill is inert by decision (Q8=B). These tests pin that: no click node, a disabled node, and a name a
 * screen reader can announce.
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
}
