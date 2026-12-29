package com.ruizurraca.healthmanager.feature.steps.steps

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.usecase.StepsDayDetail
import com.ruizurraca.healthmanager.core.model.HourlySteps
import com.ruizurraca.healthmanager.core.ui.ChartGeometry
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The regression P13-03 names: the mapper emits the cumulative line as **fractions** in `0..1`, and the
 * screen drew it with `yMax = cumulativeMax` (the step total). Every point was therefore at most
 * `1 / total` of the plot high, and the line lay flat on the baseline.
 *
 * The test maps the point the mapper builds for the last cumulative value with the arguments the screen
 * must pass. Mapping it with the total instead reproduces the defect.
 */
class StepsDayCumulativeRegressionTest {
    private val day: LocalDate = LocalDate.of(2026, 12, 15)

    private class FixedLocale : LocaleProvider {
        override fun locale(): Locale = Locale.UK

        override fun region(): String? = "GB"
    }

    private fun mapper() =
        StepsDayMapper(
            Formatters(FixedLocale(), deviceZone = { ZoneId.of("UTC") }),
            today = day,
            hourOfNow = 23,
            labels =
                object : StepsDayLabels {
                    override fun repeatedHour(range: String): String = "$range (2.ª)"
                },
        )

    @Test
    fun `given the last cumulative value then it maps to the top of the plot with the screen's arguments`() {
        val state =
            mapper().map(
                StepsDayDetail(
                    day = null,
                    hours = listOf(hourOf(0, 120), hourOf(1, 300)),
                ),
            )

        val chart = (state as MetricsUiState.Content).value.chart!!
        val last = chart.cumulative.last()

        // The screen draws fractions: 0.0 at the baseline and 1.0 at the top.
        assertEquals(0f, ChartGeometry.y(last.y, min = 0.0, max = 1.0, height = 100f))
        // With `yMax = cumulativeMax` (the step total) the same point is a sliver above the baseline:
        // 1 / 420 of the plot. That is the defect the screen used to draw.
        val flattened = ChartGeometry.y(last.y, min = 0.0, max = chart.cumulativeMax, height = 100f)
        assertTrue(flattened > 99f, "with the total as the axis the line lay on the baseline, was $flattened")
    }

    @Test
    fun `given every cumulative value then each is a fraction of its own scale`() {
        val state =
            mapper().map(
                StepsDayDetail(
                    day = null,
                    hours = listOf(hourOf(0, 100), hourOf(1, 100), hourOf(2, 200)),
                ),
            )

        val chart = (state as MetricsUiState.Content).value.chart!!

        assertEquals(listOf(0.25, 0.5, 1.0), chart.cumulative.map { it.y })
    }

    private fun hourOf(
        hour: Int,
        total: Long,
    ) = HourlySteps(
        bucketStartEpochMs = day.atTime(hour, 0).toInstant(ZoneOffset.UTC).toEpochMilli(),
        date = day,
        hour = hour,
        utcOffsetSeconds = 0,
        total = total,
    )
}
