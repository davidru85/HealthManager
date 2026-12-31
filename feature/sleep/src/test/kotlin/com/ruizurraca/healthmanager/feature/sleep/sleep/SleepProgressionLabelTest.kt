package com.ruizurraca.healthmanager.feature.sleep.sleep

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * FIX-030: the night-progression labels sat in a fixed 44 dp column, so "Despierto" and "Profundo"
 * broke in the middle of the word. Native graphics is required: the legacy mode measures fake text.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-w411dp-h891dp-xhdpi")
class SleepProgressionLabelTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val night =
        SleepDetailUi(
            wakeDate = "Jueves, 31 de diciembre",
            times = "01:03 - 07:57",
            total = "6 h 41 min",
            hasStages = true,
            proportion = listOf(SleepStageGroup.LIGHT to 1f),
            progression = SleepStageGroup.entries.map { SleepProgressionRow(it, emptyList()) },
            breakdown = emptyList(),
        )

    private fun assertLabelsFit(fontScale: Float) {
        composeRule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale)) {
                HmTheme {
                    SleepDetailScreen(state = MetricsUiState.Content(night), onBack = {}, onRefresh = {})
                }
            }
        }

        val laneLefts =
            SleepStageGroup.entries.map { group ->
                val name = group.name.lowercase()
                val label =
                    composeRule.onNodeWithTag("sleep.detail.progression.label.$name", useUnmergedTree = true)
                val layouts = mutableListOf<TextLayoutResult>()
                label
                    .fetchSemanticsNode()
                    .config[SemanticsActions.GetTextLayoutResult]
                    .action
                    ?.invoke(layouts)
                assertEquals(1, layouts.single().lineCount, "$name wraps at font scale $fontScale")
                assertFalse(layouts.single().hasVisualOverflow, "$name is cut at font scale $fontScale")

                val lane =
                    composeRule.onNodeWithTag("sleep.detail.progression.lane.$name", useUnmergedTree = true)
                val laneBounds = lane.getUnclippedBoundsInRoot()
                assertTrue(laneBounds.left - label.getUnclippedBoundsInRoot().right >= 7.dp, "$name touches its lane")
                assertTrue(laneBounds.right - laneBounds.left >= 100.dp, "$name lane is too narrow")
                laneBounds.left
            }

        assertEquals(1, laneLefts.distinct().size, "the four lanes must start at the same x")
    }

    @Test
    fun `given the default font then every stage label is on one line`() = assertLabelsFit(fontScale = 1f)

    @Test
    fun `given font scale 1_5 then every stage label is on one line`() = assertLabelsFit(fontScale = 1.5f)

    @Test
    fun `given font scale 2 then every stage label is on one line`() = assertLabelsFit(fontScale = 2f)

    @Test
    @Config(qualifiers = "w411dp-h891dp-xhdpi")
    fun `given English then every stage label is on one line`() = assertLabelsFit(fontScale = 1f)
}
