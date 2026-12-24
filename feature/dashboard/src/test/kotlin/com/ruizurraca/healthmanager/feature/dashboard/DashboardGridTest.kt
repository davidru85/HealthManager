package com.ruizurraca.healthmanager.feature.dashboard

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * DESIGN §9: one column below 600 dp, three from 600 dp, and from 840 dp three columns inside a 720 dp
 * content width, centred. The previous grid was two fixed columns at every width, so a tablet showed
 * two oversized cards and a 900 dp window stretched them edge to edge.
 */
@RunWith(RobolectricTestRunner::class)
class DashboardGridTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun render(cards: Int) {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                DashboardScreen(
                    state = DashboardUiState(),
                    onRefresh = {},
                    onOpenSettings = {},
                    onBannerAction = {},
                    hero = { androidx.compose.material3.Text("hero") },
                    cards = List(cards) { index -> { androidx.compose.material3.Text("card-$index") } },
                )
            }
        }
    }

    private fun cardBounds(index: Int) =
        composeRule.onNodeWithTag("dashboard.card_slot.$index").getUnclippedBoundsInRoot()

    @Test
    @Config(qualifiers = "w411dp-h891dp-xhdpi")
    fun `given a phone width then the cards form two columns with one gap`() {
        render(cards = 4)

        val first = cardBounds(0)
        val second = cardBounds(1)
        val third = cardBounds(2)

        assertEquals(first.top.value, second.top.value, absoluteTolerance = 1f, message = "the first two share a row")
        assertTrue(third.top > first.bottom, "the third card starts the next row")
    }

    @Test
    @Config(qualifiers = "w700dp-h1000dp-xhdpi")
    fun `given a tablet width then the cards form three columns`() {
        render(cards = 6)

        val first = cardBounds(0)
        val second = cardBounds(1)
        val third = cardBounds(2)
        val fourth = cardBounds(3)

        assertEquals(first.top.value, second.top.value, absoluteTolerance = 1f)
        assertEquals(first.top.value, third.top.value, absoluteTolerance = 1f, message = "three cards share one row")
        assertTrue(fourth.top > first.bottom, "the fourth card starts a second row")
    }

    @Test
    @Config(qualifiers = "w1000dp-h1200dp-xhdpi")
    fun `given a very wide window then the content is capped at 720 dp and centred`() {
        render(cards = 6)

        val root = composeRule.onRoot().getUnclippedBoundsInRoot()
        val first = cardBounds(0)
        val third = cardBounds(2)

        val contentWidth = third.right - first.left
        assertTrue(
            contentWidth <= 720.dp + 1.dp,
            "content width $contentWidth must not exceed the 720 dp maximum",
        )
        // Centred: the left and right gutters are equal within a dp.
        val leftGutter = first.left - root.left
        val rightGutter = root.right - third.right
        assertEquals(leftGutter.value, rightGutter.value, absoluteTolerance = 1.5f, message = "content is centred")
    }
}
