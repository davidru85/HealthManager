package com.ruizurraca.healthmanager.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.ImportProgress
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** P16-22's shared body: the week's text and a determinate bar, on every card. */
@RunWith(RobolectricTestRunner::class)
class ImportProgressBodyTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given importing with nothing saved then the week and the bar are shown`() {
        composeRule.setContent {
            HmTheme(darkTheme = false) {
                androidx.compose.foundation.layout.Column(
                    modifier =
                        androidx.compose.ui.Modifier
                            .width(320.dp)
                            .background(androidx.compose.material3.MaterialTheme.colorScheme.surface),
                ) {
                    ImportProgressBody(
                        progress = ImportProgress(completedBlocks = 2, totalBlocks = 5),
                        accent = AccentKey.STEPS,
                        tagPrefix = "steps",
                    )
                }
            }
        }

        composeRule.onNodeWithTag("steps.importing_text").assertIsDisplayed()
        composeRule.onNodeWithTag("steps.progress").assertIsDisplayed()
    }
}
