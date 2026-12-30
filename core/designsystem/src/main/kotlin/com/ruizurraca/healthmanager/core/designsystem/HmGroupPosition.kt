package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Where a row sits in its group, which decides its two outer corners and its two inner ones. */
enum class HmGroupPosition { ONLY, FIRST, MIDDLE, LAST }

fun hmGroupPosition(
    index: Int,
    count: Int,
): HmGroupPosition =
    when {
        count == 1 -> HmGroupPosition.ONLY
        index == 0 -> HmGroupPosition.FIRST
        index == count - 1 -> HmGroupPosition.LAST
        else -> HmGroupPosition.MIDDLE
    }

/** DESIGN §14.3: 24 dp at the ends of a group, 8 dp between its rows. */
fun HmGroupPosition.shape(): RoundedCornerShape {
    val outer = HmShape.groupOuterCorner
    val inner = MATERIAL_SMALL_CORNER
    val top = if (this == HmGroupPosition.ONLY || this == HmGroupPosition.FIRST) outer else inner
    val bottom = if (this == HmGroupPosition.ONLY || this == HmGroupPosition.LAST) outer else inner
    return RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
}

/**
 * A block in a list whose arrangement is `spacedBy(HmSpacing.groupGap)`: it carries `cardGap` above it,
 * which is what the list would have had between items before the gap shrank. Composed of
 * `cardGap - groupGap` here plus the list's own `groupGap`, so a section header and a group of rows are
 * the same distance apart as two groups.
 */
fun LazyListScope.hmSection(
    key: Any,
    content: @Composable () -> Unit,
) {
    item(key = key) {
        Box(Modifier.padding(top = HmSpacing.cardGap - HmSpacing.groupGap)) { content() }
    }
}

/** The rows of one list as one connected group: `groupGap` between them, `cardGap` above the first. */
fun <T> LazyListScope.hmGroup(
    rows: List<T>,
    key: (T) -> Any,
    row: @Composable (T, HmGroupPosition) -> Unit,
) {
    itemsIndexed(rows, key = { _, item -> key(item) }) { index, item ->
        val top = if (index == 0) HmSpacing.cardGap - HmSpacing.groupGap else 0.dp
        Box(Modifier.padding(top = top)) { row(item, hmGroupPosition(index, rows.size)) }
    }
}

/** DESIGN §14.3: the corner between two rows of a group is Material's `small`, 8 dp. */
private val MATERIAL_SMALL_CORNER = 8.dp
