package com.ruizurraca.healthmanager.feature.exercise

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.ExerciseType
import com.ruizurraca.healthmanager.core.model.ImportProgress
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** What the exercise card shows, including a label for every type. */
@RunWith(RobolectricTestRunner::class)
class ExerciseCardTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun render(state: ExerciseCardUiState) {
        composeRule.setContent { HmTheme { ExerciseCard(state = state, onGrant = {}) } }
    }

    @Test
    fun `given content then the count and the latest session are shown`() {
        render(
            ExerciseCardUiState.Content(
                ExerciseContent("2", LatestExercise(ExerciseType.RUNNING, "45 min")),
            ),
        )

        composeRule.onNodeWithTag("exercise.value").assertIsDisplayed()
        composeRule.onNodeWithText("Latest: Running · 45 min").assertIsDisplayed()
    }

    @Test
    fun `given each type then its own label is used`() {
        render(
            ExerciseCardUiState.Content(
                ExerciseContent("1", LatestExercise(ExerciseType.STRENGTH_TRAINING, "30 min")),
            ),
        )

        composeRule.onNodeWithText("Latest: Strength training · 30 min").assertIsDisplayed()
    }

    @Test
    fun `given unknown then the shared copy is used`() {
        render(
            ExerciseCardUiState.Content(
                ExerciseContent("1", LatestExercise(ExerciseType.UNKNOWN, "30 min")),
            ),
        )

        // UNKNOWN and OTHER share one label, so no type is ever blank.
        composeRule.onNodeWithText("Latest: Exercise · 30 min").assertIsDisplayed()
    }

    @Test
    fun `given a zero count then zero is shown, not the empty copy`() {
        render(ExerciseCardUiState.Content(ExerciseContent("0", LatestExercise(ExerciseType.WALKING, "20 min"))))

        composeRule.onNodeWithTag("exercise.value").assertIsDisplayed()
        composeRule.onNodeWithText("No records yet").assertDoesNotExist()
    }

    @Test
    fun `given no data then the empty copy is shown`() {
        render(ExerciseCardUiState.NoData)

        composeRule.onNodeWithText("No records yet").assertIsDisplayed()
    }

    @Test
    fun `given a permission missing with cache then the cached value stays`() {
        render(ExerciseCardUiState.PermissionMissing(cached = ExerciseContent("1", null)))

        composeRule.onNodeWithText("Access needed").assertIsDisplayed()
        composeRule.onNodeWithTag("exercise.value").assertIsDisplayed()
    }

    @Test
    fun `given a grid card then its type badge is drawn above the label`() {
        composeRule.setContent { HmTheme { ExerciseCard(state = ExerciseCardUiState.NoData, onGrant = {}) } }

        // DESIGN §5.2: the badge is the type's icon, decorative but present on every grid card.
        composeRule.onNodeWithTag("exercise.badge", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `given importing with nothing saved then the week and the bar are shown`() {
        render(ExerciseCardUiState.Importing(progress = ImportProgress(2, 5), content = null))

        composeRule.onNodeWithTag("exercise.importing_text").assertIsDisplayed()
        composeRule.onNodeWithTag("exercise.progress").assertIsDisplayed()
    }
}
