package com.ruizurraca.healthmanager

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.feature.settings.SourcePrioritySection
import com.ruizurraca.healthmanager.feature.settings.SourceRow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * P10-04's source-priority rule: the up and down controls must tell a screen-reader user **which source**,
 * **which way** and **where it lands**. A bare `▲` is read as "black up-pointing triangle", which names
 * neither the source nor the result, so the reorder would be unusable without sight.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class SourcePriorityAccessibilityTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val sources = listOf(SourceRow("com.scale", "Smart scale"), SourceRow("com.phone", "Phone"))

    private fun render(onMove: (Int, Int) -> Unit = { _, _ -> }) {
        composeRule.setContent {
            HmTheme {
                SourcePrioritySection(
                    type = HealthDataType.WEIGHT,
                    sources = sources,
                    onMove = onMove,
                )
            }
        }
    }

    private fun description(tag: String): String =
        composeRule
            .onNodeWithTag(tag)
            .fetchSemanticsNode()
            .config[SemanticsProperties.ContentDescription]
            .joinToString("")

    @Test
    fun `given the first row then its up control names the source the direction and the position`() {
        render()

        val label = description("settings.source.up.0")

        assertTrue("Smart scale" in label, "the source is missing from '$label'")
        assertTrue("up" in label, "the direction is missing from '$label'")
        assertTrue("1" in label && "2" in label, "the position is missing from '$label'")
    }

    @Test
    fun `given the second row then its down control names the source the direction and the position`() {
        render()

        val label = description("settings.source.down.1")

        assertTrue("Phone" in label, "the source is missing from '$label'")
        assertTrue("down" in label, "the direction is missing from '$label'")
        assertTrue("2" in label, "the position is missing from '$label'")
    }

    @Test
    fun `given the down control then activating it asks to move that row one place down`() {
        var moved: Pair<Int, Int>? = null
        render { from, to -> moved = from to to }

        composeRule.onNodeWithTag("settings.source.down.0").performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(0 to 1, moved)
    }

    @Test
    fun `given the first row then its up control is disabled because the move would not change the order`() {
        render()

        val upNode = composeRule.onNodeWithTag("settings.source.up.0").fetchSemanticsNode()

        assertTrue(
            upNode.config.contains(SemanticsProperties.Disabled),
            "the first row must not offer a move that cannot change the order",
        )
    }
}
