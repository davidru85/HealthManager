package com.ruizurraca.healthmanager.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** ADR-032: three depths, each one press further; the last has no next. */
class HistoryDepthTest {
    @Test
    fun `given each depth then the next walks to one year and stops`() {
        assertEquals(HistoryDepth.THREE_MONTHS, HistoryDepth.THIRTY_DAYS.next())
        assertEquals(HistoryDepth.ONE_YEAR, HistoryDepth.THREE_MONTHS.next())
        assertNull(HistoryDepth.ONE_YEAR.next())
    }

    @Test
    fun `given the depths then their days are thirty, ninety and a year`() {
        assertEquals(30, HistoryDepth.THIRTY_DAYS.days)
        assertEquals(90, HistoryDepth.THREE_MONTHS.days)
        assertEquals(365, HistoryDepth.ONE_YEAR.days)
    }

    @Test
    fun `given a depth state then it carries what was asked and what is loaded`() {
        val state = HistoryDepthState(HistoryDepth.THREE_MONTHS, HistoryDepth.THIRTY_DAYS)

        assertEquals(HistoryDepth.THREE_MONTHS, state.requested)
        assertEquals(HistoryDepth.THIRTY_DAYS, state.loaded)
    }
}
