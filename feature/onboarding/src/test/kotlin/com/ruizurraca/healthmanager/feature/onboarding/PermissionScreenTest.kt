package com.ruizurraca.healthmanager.feature.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.HealthDataType
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals

/** The screen's job is to be honest about each type and to make a partial grant usable. */
@RunWith(RobolectricTestRunner::class)
class PermissionScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun state(
        granted: Set<HealthDataType> = emptySet(),
        requestInFlight: Boolean = false,
        showDenied: Boolean = false,
        showSettings: Boolean = false,
    ) = PermissionUiState(
        rows =
            listOf(
                PermissionRow(HealthDataType.STEPS, HealthDataType.STEPS in granted),
                PermissionRow(HealthDataType.SLEEP, HealthDataType.SLEEP in granted),
            ),
        canContinue = granted.isNotEmpty(),
        showDeniedMessage = showDenied,
        showSettingsButton = showSettings,
        requestInFlight = requestInFlight,
    )

    @Test
    fun `given a partial grant then the granted type is marked and continue is offered`() {
        val continued = AtomicInteger()
        composeRule.setContent {
            HmTheme {
                PermissionScreen(
                    state = state(granted = setOf(HealthDataType.STEPS)),
                    onRequest = { },
                    onContinue = { continued.incrementAndGet() },
                    onOpenSettings = { },
                )
            }
        }

        composeRule.onNodeWithText("Granted").assertIsDisplayed()
        composeRule.onNodeWithText("Not granted").assertIsDisplayed()
        composeRule.onNodeWithText("Continue").performClick()

        assertEquals(1, continued.get())
    }

    @Test
    fun `given nothing granted then continue is not offered`() {
        composeRule.setContent {
            HmTheme {
                PermissionScreen(
                    state = state(),
                    onRequest = { },
                    onContinue = { },
                    onOpenSettings = { },
                )
            }
        }

        composeRule.onNodeWithText("Continue").assertDoesNotExist()
    }

    @Test
    fun `given a request in flight then the allow button is disabled`() {
        composeRule.setContent {
            HmTheme {
                PermissionScreen(
                    state = state(requestInFlight = true),
                    onRequest = { },
                    onContinue = { },
                    onOpenSettings = { },
                )
            }
        }

        composeRule.onNodeWithText("Allow access").assertIsNotEnabled()
    }

    @Test
    fun `given no request in flight then the allow button is enabled`() {
        composeRule.setContent {
            HmTheme {
                PermissionScreen(
                    state = state(),
                    onRequest = { },
                    onContinue = { },
                    onOpenSettings = { },
                )
            }
        }

        composeRule.onNodeWithText("Allow access").assertIsEnabled()
    }

    @Test
    fun `given a denial that cannot be re-asked then the settings action appears`() {
        composeRule.setContent {
            HmTheme {
                PermissionScreen(
                    state = state(showDenied = true, showSettings = true),
                    onRequest = { },
                    onContinue = { },
                    onOpenSettings = { },
                )
            }
        }

        composeRule
            .onNodeWithText(
                "No access was granted. You can allow it in Health Connect settings.",
            ).assertIsDisplayed()
        composeRule.onNodeWithText("Open settings").assertIsDisplayed()
    }

    @Test
    fun `given a denial that can be re-asked then settings is not offered`() {
        composeRule.setContent {
            HmTheme {
                PermissionScreen(
                    state = state(showDenied = true, showSettings = false),
                    onRequest = { },
                    onContinue = { },
                    onOpenSettings = { },
                )
            }
        }

        composeRule.onNodeWithText("Open settings").assertDoesNotExist()
    }
}
