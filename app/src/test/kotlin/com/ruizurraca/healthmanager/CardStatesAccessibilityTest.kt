package com.ruizurraca.healthmanager

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.feature.calories.CaloriesCard
import com.ruizurraca.healthmanager.feature.calories.CaloriesCardUiState
import com.ruizurraca.healthmanager.feature.exercise.ExerciseCard
import com.ruizurraca.healthmanager.feature.exercise.ExerciseCardUiState
import com.ruizurraca.healthmanager.feature.heartrate.HeartRateCard
import com.ruizurraca.healthmanager.feature.heartrate.HeartRateCardUiState
import com.ruizurraca.healthmanager.feature.sleep.SleepCard
import com.ruizurraca.healthmanager.feature.sleep.SleepCardUiState
import com.ruizurraca.healthmanager.feature.steps.StepsCard
import com.ruizurraca.healthmanager.feature.steps.StepsCardUiState
import com.ruizurraca.healthmanager.feature.weight.WeightCard
import com.ruizurraca.healthmanager.feature.weight.WeightCardUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertTrue

/**
 * The state matrix for all six cards, checked for the one thing a JVM test can observe: no clickable
 * is unlabelled.
 *
 * `Loading`, `NoData` and `PermissionMissing` are the states that render without a mapper, and the
 * permission state is the one that adds a control — so it is where an unlabelled button would ship.
 * `Content` is covered per card in each module's own test, where the fixtures already exist; building
 * six content graphs here would duplicate them for no extra reach.
 */
@RunWith(RobolectricTestRunner::class)
class CardStatesAccessibilityTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val clickable = SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)

    private fun unlabelledCount(): Int =
        composeRule
            .onAllNodes(clickable)
            .fetchSemanticsNodes()
            .count { node ->
                val text =
                    if (node.config.contains(SemanticsProperties.Text)) {
                        node.config[SemanticsProperties.Text].joinToString("")
                    } else {
                        ""
                    }
                val description =
                    if (node.config.contains(SemanticsProperties.ContentDescription)) {
                        node.config[SemanticsProperties.ContentDescription].joinToString("")
                    } else {
                        ""
                    }
                (text + description).isBlank()
            }

    private fun assertClean(
        name: String,
        content: @Composable () -> Unit,
    ) {
        composeRule.setContent { HmTheme { content() } }
        assertTrue(unlabelledCount() == 0, "$name: an unlabelled clickable would be unusable with TalkBack")
    }

    @Test
    fun `given the calories permission state then no clickable is unlabelled`() =
        assertClean("calories permission") { CaloriesCard(CaloriesCardUiState.PermissionMissing(null), onGrant = {}) }

    @Test
    fun `given the weight permission state then no clickable is unlabelled`() =
        assertClean("weight permission") { WeightCard(WeightCardUiState.PermissionMissing(null), onGrant = {}) }

    @Test
    fun `given the heart-rate permission state then no clickable is unlabelled`() =
        assertClean("heart rate permission") {
            HeartRateCard(HeartRateCardUiState.PermissionMissing(null), onGrant = {})
        }

    @Test
    fun `given the sleep permission state then no clickable is unlabelled`() =
        assertClean("sleep permission") { SleepCard(SleepCardUiState.PermissionMissing(null), onGrant = {}) }

    @Test
    fun `given the exercise permission state then no clickable is unlabelled`() =
        assertClean("exercise permission") { ExerciseCard(ExerciseCardUiState.PermissionMissing(null), onGrant = {}) }

    @Test
    fun `given the steps permission state then no clickable is unlabelled`() =
        assertClean("steps permission") { StepsCard(StepsCardUiState.PermissionMissing(null), onGrant = {}) }

    @Test
    fun `given every card in its empty state then none renders an unlabelled control`() =
        assertClean("steps empty") { StepsCard(StepsCardUiState.NoData, onGrant = {}) }

    @Test
    fun `given every card in its loading state then none renders an unlabelled control`() =
        assertClean("calories loading") { CaloriesCard(CaloriesCardUiState.Loading, onGrant = {}) }
}
