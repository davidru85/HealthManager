package com.ruizurraca.healthmanager.feature.settings

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A screen reader must announce the destructive action as a button. */
@RunWith(RobolectricTestRunner::class)
class WipeActionRoleTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given the settings list then the wipe action is exposed as a button`() {
        composeRule.setContent {
            HmTheme { SettingsScreen(state = SettingsUiState(), onSyncNow = {}, onDismissError = {}) }
        }
        composeRule.onNodeWithTag("settings.list").performScrollToNode(hasTestTag("settings.wipe.open"))

        composeRule
            .onNodeWithTag("settings.wipe.open")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
    }
}
