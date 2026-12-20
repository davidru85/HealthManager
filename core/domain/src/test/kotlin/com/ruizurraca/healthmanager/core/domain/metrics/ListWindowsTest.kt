package com.ruizurraca.healthmanager.core.domain.metrics

import assertk.assertThat
import assertk.assertions.isEqualTo
import org.junit.Test
import java.time.LocalDate
import kotlin.test.assertFailsWith

/** `[Q7]` and the hourly backfill share these numbers, so the boundary is pinned on both sides. */
class ListWindowsTest {
    private val today = LocalDate.of(2026, 12, 15)

    @Test
    fun `given 365 days when windowing then it starts 364 days before today`() {
        val window = ListWindows.window(today, ListWindows.STEPS_DAYS)

        assertThat(window.start).isEqualTo(LocalDate.of(2025, 12, 16))
        assertThat(window.endInclusive).isEqualTo(today)
        assertThat(window.start.plusDays(364)).isEqualTo(today)
    }

    @Test
    fun `given thirty days when windowing then it starts 29 days before today`() {
        val window = ListWindows.window(today, ListWindows.CALORIES_DAYS)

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
    fun `given the calories window when comparing with steps then calories is the shorter one`() {
        assertThat(ListWindows.CALORIES_DAYS < ListWindows.STEPS_DAYS).isEqualTo(true)
        assertThat(ListWindows.SLEEP_DAYS).isEqualTo(ListWindows.STEPS_DAYS)
        assertThat(ListWindows.WEIGHT_DAYS).isEqualTo(ListWindows.STEPS_DAYS)
        assertThat(ListWindows.EXERCISE_DAYS).isEqualTo(ListWindows.STEPS_DAYS)
    }
}
