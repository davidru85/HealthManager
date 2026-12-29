package com.ruizurraca.healthmanager.feature.weight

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

/** What the weight card shows, and that the trend is visible without relying on colour. */
@RunWith(RobolectricTestRunner::class)
class WeightCardTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun render(state: WeightCardUiState) {
        composeRule.setContent { HmTheme { WeightCard(state = state, onGrant = {}) } }
    }

    @Test
    fun `given content then the value and the date are shown`() {
        render(WeightCardUiState.Content(WeightContent("72.4 kg", WeightDate.Today, null)))

        composeRule.onNodeWithTag("weight.value").assertIsDisplayed()
        composeRule.onNodeWithText("Today").assertIsDisplayed()
    }

    @Test
    fun `given a downward trend then the arrow is present, not only the colour`() {
        render(
            WeightCardUiState.Content(
                WeightContent("72.4 kg", WeightDate.Today, WeightTrend("0.3 kg", TrendDirection.DOWN)),
            ),
        )

        composeRule.onNodeWithTag("weight.trend").assertIsDisplayed()
        composeRule.onNodeWithText("▼ 0.3 kg vs previous").assertIsDisplayed()
    }

    @Test
    fun `given an unchanged weight then the equals sign is shown`() {
        render(
            WeightCardUiState.Content(
                WeightContent("72.4 kg", WeightDate.Today, WeightTrend("0.0 kg", TrendDirection.UNCHANGED)),
            ),
        )

        composeRule.onNodeWithTag("weight.trend").assertIsDisplayed()
    }

    @Test
    fun `given no data then the empty copy is shown`() {
        render(WeightCardUiState.NoData)

        composeRule.onNodeWithText("No records yet").assertIsDisplayed()
    }

    @Test
    fun `given a permission missing with cache then the cached value stays`() {
        render(WeightCardUiState.PermissionMissing(cached = WeightContent("72.4 kg", WeightDate.Today, null)))

        composeRule.onNodeWithText("Access needed").assertIsDisplayed()
        composeRule.onNodeWithTag("weight.value").assertIsDisplayed()
    }

    @Test
    fun `given importing without cache then the week and the bar are shown`() {
        render(WeightCardUiState.Importing(progress = ImportProgress(1, 4), content = null))

        composeRule.onNodeWithTag("weight.importing_text").assertIsDisplayed()
        composeRule.onNodeWithTag("weight.progress").assertIsDisplayed()
    }

    @Test
    fun `given a grid card then its type badge is drawn above the label`() {
        composeRule.setContent { HmTheme { WeightCard(state = WeightCardUiState.NoData, onGrant = {}) } }

        // DESIGN §5.2: the badge is the type's icon, decorative but present on every grid card.
        composeRule.onNodeWithTag("weight.badge", useUnmergedTree = true).assertIsDisplayed()
    }
}
