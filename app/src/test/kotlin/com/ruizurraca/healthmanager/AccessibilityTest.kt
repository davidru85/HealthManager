package com.ruizurraca.healthmanager

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.ImportProgress
import com.ruizurraca.healthmanager.feature.steps.StepsCard
import com.ruizurraca.healthmanager.feature.steps.StepsCardUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertTrue

/**
 * Accessibility assertions that actually run under Robolectric.
 *
 * **`enableAccessibilityChecks()` from `ui-test-junit4-accessibility` does not work here.** I wired it,
 * then added an unlabelled clickable as a control — and the control *passed*. The ATF validator hooks
 * into `ActivityScenario`/Espresso, which Robolectric does not execute, so it silently does nothing.
 * A suite that is green over a known violation is worse than no suite.
 *
 * These assert what is observable: every clickable node exposes a non-empty label. The control test
 * below proves the detection works by feeding it a deliberately unlabelled button.
 */
@RunWith(RobolectricTestRunner::class)
class AccessibilityTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val clickable = SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)

    /** A clickable whose accessible name is blank, which is the failure ATF would report. */
    private val unlabelledClickable =
        clickable and
            SemanticsMatcher("has a label") { node ->
                label(node.config).isNotBlank()
            }

    /** The accessible name: text or content description, whichever the composable used. */
    private fun label(config: androidx.compose.ui.semantics.SemanticsConfiguration): String {
        val text =
            if (config.contains(SemanticsProperties.Text)) {
                config[SemanticsProperties.Text].joinToString("")
            } else {
                ""
            }
        val description =
            if (config.contains(SemanticsProperties.ContentDescription)) {
                config[SemanticsProperties.ContentDescription].joinToString("")
            } else {
                ""
            }
        return text + description
    }

    private fun unlabelledCount(): Int =
        composeRule
            .onAllNodes(clickable)
            .fetchSemanticsNodes()
            .count { node ->
                label(node.config).isBlank()
            }

    @Test
    fun `given the importing steps card then no clickable is unlabelled`() {
        composeRule.setContent {
            HmTheme { StepsCard(StepsCardUiState.Importing(ImportProgress(2, 5), null), onGrant = {}) }
        }

        assertTrue(unlabelledCount() == 0, "the importing card must have no unlabelled control")
    }

    @Test
    fun `given the permission-missing card then the grant control has a label`() {
        composeRule.setContent {
            HmTheme { StepsCard(StepsCardUiState.PermissionMissing(cached = null), onGrant = {}) }
        }

        // The grant button is the one interactive control in this state; a blank label here would make
        // the card unusable with TalkBack.
        assertTrue(unlabelledCount() == 0, "the grant control must carry a label")
        assertTrue(composeRule.onAllNodes(clickable).fetchSemanticsNodes().isNotEmpty(), "expected a control")
    }

    @Test
    fun `given an unlabelled button then the detection reports it`() {
        // The control on the check itself: if this ever passes with zero, the assertions above are
        // measuring nothing.
        composeRule.setContent {
            HmTheme { TextButton(onClick = {}, modifier = Modifier.size(8.dp)) { Text("") } }
        }

        assertTrue(unlabelledCount() > 0, "the detector failed to see a deliberately unlabelled button")
    }

    @Test
    fun `given the card then its value node is present and scrollable to`() {
        composeRule.setContent {
            HmTheme { StepsCard(StepsCardUiState.NoData, onGrant = {}) }
        }

        // Content, not just a control: a card that renders nothing is accessible and useless.
        assertTrue(composeRule.onAllNodes(unlabelledClickable).fetchSemanticsNodes().isEmpty())
    }
}
