package com.ruizurraca.healthmanager.feature.dashboard

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing

/**
 * DESIGN §9: the dashboard grid is a function of the **width at that moment**, so a foldable that
 * unfolds gets the three-column layout without a new launch.
 *
 * - Below 600 dp: a two-column card grid, or **one** column from font scale 1.5 (DESIGN §14.7).
 * - From 600 dp: three columns, or two from font scale 1.5.
 * - From 840 dp: the same columns, inside a 720 dp content width, centred.
 *
 * The breakpoints are here, as a pure function, so the layout is testable without Compose — the
 * previous grid was `GridCells.Fixed(2)` at every width, which on a tablet gave two oversized cards.
 */
object DashboardGridPolicy {
    /** Below this width the cards are laid out two per row. */
    val THREE_COLUMN_FROM: Dp = 600.dp

    /** From this width the content stops growing and is centred. */
    val MAX_WIDTH_FROM: Dp = 840.dp

    /** The widest the card area may get, however wide the window is. */
    val MAX_CONTENT_WIDTH: Dp = 720.dp

    /**
     * One hero column always; the card grid changes with the width **and the font scale**. At 1.5 two
     * columns of a phone are too narrow for a card's label and figure, so the grid drops by one.
     */
    fun columns(
        width: Dp,
        fontScale: Float,
    ): Int {
        val wide = width >= THREE_COLUMN_FROM
        return if (fontScale >= LARGE_FONT_SCALE) {
            if (wide) TWO_COLUMNS else ONE_COLUMN
        } else {
            if (wide) THREE_COLUMNS else TWO_COLUMNS
        }
    }

    /** The cap, or null below the breakpoint (the grid then fills the window). */
    fun maxContentWidth(width: Dp): Dp? = MAX_CONTENT_WIDTH.takeIf { width >= MAX_WIDTH_FROM }

    /**
     * The horizontal padding that puts the header in the same column as the capped grid.
     *
     * Without it the header keeps the window's margin while the grid is centred: on a 960 dp window the
     * title started at 16 dp and the cards at 120 dp, which reads as two misaligned columns.
     */
    fun contentPadding(width: Dp): Dp =
        maxContentWidth(width)?.let { cap ->
            val gutter = (width - cap) / 2
            if (gutter > SCREEN_MARGIN) gutter else SCREEN_MARGIN
        } ?: SCREEN_MARGIN

    private val SCREEN_MARGIN: Dp = HmSpacing.screenMargin

    /** The last card spans the whole row when the card count does not fill it. */
    fun spans(
        count: Int,
        columns: Int,
    ): List<Int> {
        require(count >= 0) { "a card count cannot be negative" }
        require(columns >= 1) { "a grid needs at least one column" }
        if (count == 0) return emptyList()
        val last = count - 1
        return List(count) { index ->
            // A single card always fills the row; otherwise the widowed last card does.
            if (index == last && (count == 1 || count % columns != 0)) columns else 1
        }
    }

    /** DESIGN §14.7: the font scale at which one column is dropped. */
    const val LARGE_FONT_SCALE = 1.5f

    private const val ONE_COLUMN = 1
    private const val TWO_COLUMNS = 2
    private const val THREE_COLUMNS = 3
}
