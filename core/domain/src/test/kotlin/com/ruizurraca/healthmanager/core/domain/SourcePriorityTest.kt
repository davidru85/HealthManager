package com.ruizurraca.healthmanager.core.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SourcePriorityTest {
    private val priority = SourcePriority(listOf("watch", "phone", "scale"))

    @Test
    fun `given listed origins then rank follows the list`() {
        assertEquals(0, priority.rank("watch"))
        assertEquals(2, priority.rank("scale"))
    }

    @Test
    fun `given an unknown origin then it ranks after every listed one`() {
        assertEquals(3, priority.rank("unknown"))
        assertEquals(3, priority.rank("another"))
    }

    @Test
    fun `given unknown origins then the comparator breaks ties alphabetically`() {
        val sorted = listOf("zeta", "alpha", "watch").sortedWith(priority.comparator)

        assertEquals(listOf("watch", "alpha", "zeta"), sorted)
    }

    @Test
    fun `given a comparator then lower rank sorts first`() {
        assertTrue(priority.comparator.compare("watch", "phone") < 0)
    }
}
