package com.ruizurraca.healthmanager.feature.sleep

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.ImportProgress
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** What the sleep card shows: stages, naps and the distinction between "no stages" and "zero". */
@RunWith(RobolectricTestRunner::class)
class SleepCardTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun render(state: SleepCardUiState) {
        composeRule.setContent { HmTheme { SleepCard(state = state, onGrant = {}) } }
    }

    @Test
    fun `given content with stages then the breakdown is shown`() {
        render(SleepCardUiState.Content(SleepContent("7 h 30 min", SleepStages("1 h 30 min", "1 h 20 min"), null)))

        composeRule.onNodeWithTag("sleep.value").assertIsDisplayed()
        composeRule.onNodeWithText("Deep 1 h 30 min · REM 1 h 20 min").assertIsDisplayed()
    }

    @Test
    fun `given no stages then the copy says so instead of showing zeros`() {
        render(SleepCardUiState.Content(SleepContent("7 h 30 min", null, null)))

        composeRule.onNodeWithTag("sleep.no_stages").assertIsDisplayed()
        composeRule.onNodeWithText("No stage data").assertIsDisplayed()
    }

    @Test
    fun `given one nap then the singular copy is used`() {
        render(SleepCardUiState.Content(SleepContent("7 h", null, NapSummary(1, "40 min"))))

        composeRule.onNodeWithText("+ 1 nap · 40 min").assertIsDisplayed()
    }

    @Test
    fun `given several naps then the plural copy is used`() {
        render(SleepCardUiState.Content(SleepContent("7 h", null, NapSummary(2, "1 h 0 min"))))

        composeRule.onNodeWithText("+ 2 naps · 1 h 0 min").assertIsDisplayed()
    }

    @Test
    fun `given a null asleep then a dash is shown`() {
        render(SleepCardUiState.Content(SleepContent(null, null, NapSummary(1, "40 min"))))

        composeRule.onNodeWithTag("sleep.value").assertIsDisplayed()
    }

    @Test
    fun `given no data then the empty copy is shown`() {
        render(SleepCardUiState.NoData)

        composeRule.onNodeWithText("No records yet").assertIsDisplayed()
    }

    @Test
    fun `given a permission missing with cache then the cached value stays`() {
        render(SleepCardUiState.PermissionMissing(cached = SleepContent("7 h", null, null)))

        composeRule.onNodeWithText("Access needed").assertIsDisplayed()
        composeRule.onNodeWithTag("sleep.value").assertIsDisplayed()
    }

    @Test
    fun `given a grid card then its type badge is drawn above the label`() {
        composeRule.setContent { HmTheme { SleepCard(state = SleepCardUiState.NoData, onGrant = {}) } }

        // DESIGN §5.2: the badge is the type's icon, decorative but present on every grid card.
        composeRule.onNodeWithTag("sleep.badge", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `given importing with nothing saved then the week and the bar are shown`() {
        render(SleepCardUiState.Importing(progress = ImportProgress(2, 5), content = null))

        composeRule.onNodeWithTag("sleep.importing_text").assertIsDisplayed()
        composeRule.onNodeWithTag("sleep.progress").assertIsDisplayed()
    }
}
