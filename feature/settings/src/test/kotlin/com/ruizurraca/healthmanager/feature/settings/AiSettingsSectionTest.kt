package com.ruizurraca.healthmanager.feature.settings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class AiSettingsSectionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<String>()

    private fun render(
        state: AiSettingsUiState,
        fontScale: Float = 1f,
    ) {
        composeRule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale)) {
                HmTheme {
                    SettingsScreen(
                        state = SettingsUiState(),
                        onSyncNow = {},
                        onDismissError = {},
                        ai = state,
                        aiActions =
                            AiSettingsActions(
                                setCloudAi = { events += "switch $it" },
                                allow = { events += "allow" },
                                decline = { events += "decline" },
                            ),
                    )
                }
            }
        }
    }

    private fun scrollToSwitch() {
        composeRule.onNodeWithTag("settings.list").performScrollToNode(hasTestTag("settings.ai.switch"))
    }

    @Test
    fun `given no consent then the switch is off and asks to turn on`() {
        render(AiSettingsUiState())
        scrollToSwitch()

        composeRule.onNodeWithTag("settings.ai.switch").assertIsOff().performClick()

        composeRule.onNodeWithTag("ai.consent.dialog").assertDoesNotExist()
        assertEquals(listOf("switch true"), events)
    }

    @Test
    fun `given consent then the switch is on and asks to turn off`() {
        render(AiSettingsUiState(cloudAllowed = true))
        scrollToSwitch()

        composeRule.onNodeWithTag("settings.ai.switch").assertIsOn().performClick()

        assertEquals(listOf("switch false"), events)
    }

    @Test
    fun `given the dialog at font scale 2 then both answers are shown and report back`() {
        render(AiSettingsUiState(dialogVisible = true), fontScale = 2f)

        composeRule.onNodeWithTag("ai.consent.accept").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("ai.consent.decline").assertIsDisplayed().performClick()

        assertEquals(listOf("allow", "decline"), events)
    }
}
