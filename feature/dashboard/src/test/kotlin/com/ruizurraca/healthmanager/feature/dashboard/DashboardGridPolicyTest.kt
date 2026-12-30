package com.ruizurraca.healthmanager.feature.dashboard

import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * The span rule at two and three columns: the widowed last card fills the row, so the grid never ends
 * with an empty cell (DESIGN §9, problem 7 of the reference).
 */
class DashboardGridPolicyTest {
    @Test
    fun `given no cards then no spans`() {
        assertEquals(emptyList(), DashboardGridPolicy.spans(0, columns = 2))
    }

    @Test
    fun `given one card then it spans the whole row`() {
        assertEquals(listOf(2), DashboardGridPolicy.spans(1, columns = 2))
        assertEquals(listOf(3), DashboardGridPolicy.spans(1, columns = 3))
    }

    @Test
    fun `given four cards then all span one`() {
        assertEquals(listOf(1, 1, 1, 1), DashboardGridPolicy.spans(4, columns = 2))
    }

    @Test
    fun `given five cards in one column then every card spans the row`() {
        assertEquals(listOf(1, 1, 1, 1, 1), DashboardGridPolicy.spans(5, columns = 1))
    }

    @Test
    fun `given five cards then the last spans the row it would leave half empty`() {
        assertEquals(listOf(1, 1, 1, 1, 2), DashboardGridPolicy.spans(5, columns = 2))
        assertEquals(listOf(1, 1, 1, 1, 3), DashboardGridPolicy.spans(5, columns = 3))
    }

    /**
     * DESIGN §14.7: below 600 dp at font scale 1.0 the grid is two columns; at 1.5 and more it drops to
     * one, because a card at that scale no longer fits its label in half a phone. From 600 dp it is
     * three, or two when the text is large.
     */
    @Test
    fun `given a width and a font scale then the column count follows the design table`() {
        assertEquals(2, DashboardGridPolicy.columns(599.dp, fontScale = 1.0f))
        assertEquals(1, DashboardGridPolicy.columns(599.dp, fontScale = 1.5f))
        assertEquals(3, DashboardGridPolicy.columns(600.dp, fontScale = 1.0f))
        assertEquals(2, DashboardGridPolicy.columns(600.dp, fontScale = 2.0f))
        assertEquals(2, DashboardGridPolicy.columns(360.dp, fontScale = 1.0f))
        assertEquals(1, DashboardGridPolicy.columns(360.dp, fontScale = 1.5f))
        assertEquals(3, DashboardGridPolicy.columns(1_000.dp, fontScale = 1.0f))
    }

    @Test
    fun `given a capped width then the header gutter matches the grid's`() {
        // The header and the grid must land in one column: on a 960 dp window the title began at 16 dp
        // and the first card at 120 dp, so the two read as misaligned columns.
        assertEquals(HmSpacing.screenMargin, DashboardGridPolicy.contentPadding(411.dp))
        assertEquals(HmSpacing.screenMargin, DashboardGridPolicy.contentPadding(839.dp))
        // 840 dp is the breakpoint itself: the 720 dp cap leaves a 60 dp gutter on each side.
        assertEquals(60.dp, DashboardGridPolicy.contentPadding(840.dp))
        assertEquals(120.dp, DashboardGridPolicy.contentPadding(960.dp))
        assertEquals(240.dp, DashboardGridPolicy.contentPadding(1200.dp))
    }

    @Test
    fun `given a width then the content cap only applies from 840 dp`() {
        assertEquals(null, DashboardGridPolicy.maxContentWidth(839.dp))
        assertEquals(720.dp, DashboardGridPolicy.maxContentWidth(840.dp))
        assertEquals(720.dp, DashboardGridPolicy.maxContentWidth(1_200.dp))
    }

    @Test
    fun `given two cards then both span one`() {
        assertEquals(listOf(1, 1), DashboardGridPolicy.spans(2, columns = 2))
        assertEquals(listOf(1, 1, 1), DashboardGridPolicy.spans(3, columns = 3))
    }

    @Test
    fun `given three cards then the last spans two`() {
        assertEquals(listOf(1, 1, 2), DashboardGridPolicy.spans(3, columns = 2))
    }

    @Test
    fun `given a negative count then it fails instead of returning a nonsense layout`() {
        assertFailsWith<IllegalArgumentException> { DashboardGridPolicy.spans(-1, columns = 2) }
        assertFailsWith<IllegalArgumentException> { DashboardGridPolicy.spans(3, columns = 0) }
    }
}
