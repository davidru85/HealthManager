package com.ruizurraca.healthmanager.feature.settings

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

/** The dialog states what survives, and a running wipe cannot be confirmed twice. */
@RunWith(RobolectricTestRunner::class)
class WipeDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given the dialog then it says the Health Connect data is unaffected`() {
        composeRule.setContent { HmTheme { WipeDialog(false, {}, {}) } }

        composeRule
            .onNodeWithText("This removes the data saved by this app. Your data in Health Connect is not affected.")
            .assertExists()
    }

    @Test
    fun `given a confirmation then it is reported once`() {
        var confirmations = 0
        composeRule.setContent { HmTheme { WipeDialog(false, { confirmations++ }, {}) } }

        composeRule.onNodeWithTag("settings.wipe.confirm").performClick()

        assertEquals(1, confirmations)
    }

    @Test
    fun `given a wipe in flight then confirm and cancel are disabled`() {
        composeRule.setContent { HmTheme { WipeDialog(true, {}, {}) } }

        composeRule.onNodeWithTag("settings.wipe.confirm").assertIsNotEnabled()
        composeRule.onNodeWithTag("settings.wipe.cancel").assertIsNotEnabled()
    }

    @Test
    fun `given no wipe in flight then confirm is enabled`() {
        composeRule.setContent { HmTheme { WipeDialog(false, {}, {}) } }

        composeRule.onNodeWithTag("settings.wipe.confirm").assertIsEnabled()
    }
}
