package com.ruizurraca.healthmanager.feature.settings

import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.HealthDataType
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RevocationPromptRowTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given weight was revoked then the prompt names weight`() {
        composeRule.setContent {
            HmTheme {
                RevocationPromptRow(
                    types = listOf(HealthDataType.WEIGHT),
                    inFlight = false,
                    onKeep = {},
                    onDelete = {},
                )
            }
        }

        composeRule.onNodeWithTag("settings.revoked.body").assertTextContains("Weight", substring = true)
    }
}
