package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import org.junit.Test
import kotlin.test.assertEquals

/**
 * DESIGN §14.3: a group's two ends carry 24 dp and the corners between its rows 8 dp, so a list reads as
 * one block and two adjacent groups never look like one. Pure functions: the shape is a value, not a
 * capture.
 */
class HmGroupPositionTest {
    @Test
    fun `given one row then it is the whole group`() {
        assertEquals(HmGroupPosition.ONLY, hmGroupPosition(0, 1))
    }

    @Test
    fun `given two rows then they are first and last`() {
        assertEquals(HmGroupPosition.FIRST, hmGroupPosition(0, 2))
        assertEquals(HmGroupPosition.LAST, hmGroupPosition(1, 2))
    }

    @Test
    fun `given three rows then the middle has a position of its own`() {
        assertEquals(HmGroupPosition.FIRST, hmGroupPosition(0, 3))
        assertEquals(HmGroupPosition.MIDDLE, hmGroupPosition(1, 3))
        assertEquals(HmGroupPosition.LAST, hmGroupPosition(2, 3))
    }

    @Test
    fun `given a position then its four corners are the design's`() {
        assertEquals(RoundedCornerShape(24.dp), HmGroupPosition.ONLY.shape())
        assertEquals(
            RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomEnd = 8.dp, bottomStart = 8.dp),
            HmGroupPosition.FIRST.shape(),
        )
        assertEquals(RoundedCornerShape(8.dp), HmGroupPosition.MIDDLE.shape())
        assertEquals(
            RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomEnd = 24.dp, bottomStart = 24.dp),
            HmGroupPosition.LAST.shape(),
        )
    }
}
