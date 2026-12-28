package com.ruizurraca.healthmanager.core.domain.metrics

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.model.HistoryDepth
import org.junit.Test
import java.time.LocalDate
import kotlin.test.assertFailsWith

/** `[Q7]` and the hourly backfill share these numbers, so the boundary is pinned on both sides. */
class ListWindowsTest {
    private val today = LocalDate.of(2026, 12, 15)

    @Test
    fun `given thirty days when windowing then it starts 29 days before today`() {
        val window = ListWindows.window(today, 30)

        assertThat(window.start).isEqualTo(LocalDate.of(2026, 11, 16))
        assertThat(window.endInclusive).isEqualTo(today)
    }

    @Test
    fun `given one day when windowing then it is today alone`() {
        assertThat(ListWindows.window(today, 1)).isEqualTo(today..today)
    }

    @Test
    fun `given zero days when windowing then it is rejected`() {
        assertFailsWith<IllegalArgumentException> { ListWindows.window(today, 0) }
    }

    @Test
    fun `given each depth when computing list days then today is counted too`() {
        assertThat(ListWindows.listDays(HistoryDepth.THIRTY_DAYS)).isEqualTo(31)
        assertThat(ListWindows.listDays(HistoryDepth.THREE_MONTHS)).isEqualTo(91)
        assertThat(ListWindows.listDays(HistoryDepth.ONE_YEAR)).isEqualTo(366)
    }

    @Test
    fun `given the weight window when comparing with the default depth then it is unchanged`() {
        // The weight detail's trend still reads its own long window (D7); only the lists follow the depth.
        assertThat(ListWindows.WEIGHT_DAYS).isEqualTo(365)
    }
}
