package com.ruizurraca.healthmanager.feature.dashboard

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The spans the design specifies, including the odd-count case that makes the grid look finished. */
class GridLayoutPolicyTest {
    @Test
    fun `given no cards then no spans`() {
        assertEquals(emptyList(), GridLayoutPolicy.spans(0))
    }

    @Test
    fun `given one card then it spans both columns`() {
        assertEquals(listOf(2), GridLayoutPolicy.spans(1))
    }

    @Test
    fun `given four cards then all span one`() {
        assertEquals(listOf(1, 1, 1, 1), GridLayoutPolicy.spans(4))
    }

    @Test
    fun `given five cards then the last spans two`() {
        assertEquals(listOf(1, 1, 1, 1, 2), GridLayoutPolicy.spans(5))
    }

    @Test
    fun `given two cards then both span one`() {
        assertEquals(listOf(1, 1), GridLayoutPolicy.spans(2))
    }

    @Test
    fun `given three cards then the last spans two`() {
        assertEquals(listOf(1, 1, 2), GridLayoutPolicy.spans(3))
    }

    @Test
    fun `given a negative count then it fails instead of returning a nonsense layout`() {
        assertFailsWith<IllegalArgumentException> { GridLayoutPolicy.spans(-1) }
    }
}
