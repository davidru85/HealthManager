package com.ruizurraca.healthmanager.feature.settings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.domain.ai.AiKeyPreview
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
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
                                typeKey = { provider, text -> events += "type ${provider.name} $text" },
                                saveKey = { provider, _ -> events += "save ${provider.name}" },
                                deleteKey = { provider -> events += "delete ${provider.name}" },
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

    /** Without a consent there is no key to use, so no field is offered (P19-20). */
    @Test
    fun `given no consent then the key fields are not shown`() {
        render(AiSettingsUiState())

        composeRule.onNodeWithTag("settings.ai.key.field.GEMINI").assertDoesNotExist()
    }

    @Test
    fun `given consent then each cloud provider has a field and the on-device one does not`() {
        render(AiSettingsUiState(cloudAllowed = true))

        AiProviderId.entries.filter { it != AiProviderId.ON_DEVICE }.forEach { provider ->
            composeRule
                .onNodeWithTag("settings.list")
                .performScrollToNode(hasTestTag("settings.ai.key.field.${provider.name}"))
            composeRule.onNodeWithTag("settings.ai.key.field.${provider.name}").assertIsDisplayed()
        }
        composeRule.onNodeWithTag("settings.ai.key.field.ON_DEVICE").assertDoesNotExist()
    }

    /** A saved key is never shown again, only its tail: the field starts empty even when a key exists. */
    @Test
    fun `given a saved key then the field is empty and only the last four are named`() {
        render(
            AiSettingsUiState(
                cloudAllowed = true,
                keyPreviews = mapOf(AiProviderId.GEMINI to AiKeyPreview("9876")),
            ),
        )
        composeRule
            .onNodeWithTag("settings.list")
            .performScrollToNode(hasTestTag("settings.ai.key.field.GEMINI"))

        // The whole key is never on screen, only the four characters the store chooses to reveal.
        composeRule.onNodeWithText("AIza-super-secret-9876").assertDoesNotExist()
        composeRule.onNodeWithText("Saved, ending in 9876").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings.ai.key.delete.GEMINI").performScrollTo().assertIsDisplayed()
    }

    /** The fields are content of their section, not lazy items of their own (QA-001). */
    @Test
    fun `given consent then the key fields belong to the key section`() {
        render(AiSettingsUiState(cloudAllowed = true))
        composeRule
            .onNodeWithTag("settings.list")
            .performScrollToNode(hasTestTag("settings.ai.key.field.GEMINI"))

        composeRule
            .onNode(
                hasTestTag("settings.ai.key.field.GEMINI") and
                    hasAnyAncestor(hasTestTag("settings.card.settings.heading.ai_keys")),
                useUnmergedTree = true,
            ).assertExists()
    }

    @Test
    fun `given consent when swiping down and up then the screen keeps working`() {
        render(AiSettingsUiState(cloudAllowed = true))
        val list = composeRule.onNodeWithTag("settings.list")

        repeat(3) {
            repeat(6) { list.performTouchInput { swipeUp() } }
            composeRule.waitForIdle()
            repeat(6) { list.performTouchInput { swipeDown() } }
            composeRule.waitForIdle()
        }

        list.performScrollToNode(hasTestTag("settings.ai.key.field.GEMINI"))
        composeRule.onNodeWithTag("settings.ai.key.field.GEMINI").assertIsDisplayed()
    }

    @Test
    fun `given no saved key then there is nothing to delete`() {
        render(AiSettingsUiState(cloudAllowed = true))

        composeRule.onNodeWithTag("settings.ai.key.delete.OPENAI").assertDoesNotExist()
    }

    @Test
    fun `given the dialog at font scale 2 then both answers are shown and report back`() {
        render(AiSettingsUiState(dialogVisible = true), fontScale = 2f)

        composeRule.onNodeWithTag("ai.consent.accept").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("ai.consent.decline").assertIsDisplayed().performClick()

        assertEquals(listOf("allow", "decline"), events)
    }
}
