package com.ruizurraca.healthmanager.feature.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The rationale makes four claims. Each one is a property the code enforces, so the test asserts the
 * text is present — a claim that silently disappeared would be worse than a broken layout.
 */
@RunWith(RobolectricTestRunner::class)
class RationaleScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun render() {
        composeRule.setContent {
            HmTheme { RationaleScreen(onContinue = { }, onOpenPrivacyPolicy = { }) }
        }
    }

    @Test
    fun `given the rationale then every privacy claim is shown`() {
        render()

        composeRule
            .onNodeWithText(
                "HealthManager only reads from Health Connect. It never writes to it.",
            ).assertIsDisplayed()
        composeRule.onNodeWithText("Everything it reads stays in a database on this device.").assertIsDisplayed()
        composeRule
            .onNodeWithText(
                "Your health data is only sent to an AI provider if you allow cloud AI and ask for a report.",
            ).assertIsDisplayed()
        composeRule.onNodeWithText("You can revoke access at any time in Health Connect settings.").assertIsDisplayed()
    }

    @Test
    fun `given the rationale then the privacy policy action is reachable`() {
        render()

        composeRule.onNodeWithText("Privacy policy").assertIsDisplayed()
    }

    @Test
    fun `given the rationale then continue is offered`() {
        render()

        composeRule.onNodeWithText("Continue").assertIsDisplayed()
    }

    @Test
    fun `given the copy then it names no health value or date`() {
        val context =
            androidx.test.core.app.ApplicationProvider
                .getApplicationContext<android.content.Context>()
        val claims =
            listOf(
                com.ruizurraca.healthmanager.feature.onboarding.R.string.onboarding_rationale_title,
                com.ruizurraca.healthmanager.feature.onboarding.R.string.onboarding_rationale_read_only,
                com.ruizurraca.healthmanager.feature.onboarding.R.string.onboarding_rationale_on_device,
                com.ruizurraca.healthmanager.feature.onboarding.R.string.onboarding_rationale_ai,
                com.ruizurraca.healthmanager.feature.onboarding.R.string.onboarding_rationale_revocable,
            ).joinToString(" ") { context.getString(it) }

        // A rationale that quotes a step count would be a privacy leak in the permission flow itself.
        org.junit.Assert.assertFalse(Regex("\\d").containsMatchIn(claims))
    }
}
