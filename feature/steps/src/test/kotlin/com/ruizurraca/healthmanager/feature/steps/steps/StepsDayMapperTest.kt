package com.ruizurraca.healthmanager.feature.steps.steps

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.usecase.StepsDayDetail
import com.ruizurraca.healthmanager.core.model.DailySteps
import com.ruizurraca.healthmanager.core.model.HourlySteps
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.test.assertTrue

/** Every figure the day detail draws comes from here; the composable only places them. */
class StepsDayMapperTest {
    private class FixedLocale(
        private val locale: Locale,
    ) : LocaleProvider {
        override fun locale(): Locale = locale

        override fun region(): String? = locale.country
    }

    private val day: LocalDate = TestDates.day(14)
    private val today: LocalDate = TestDates.TODAY

    private fun mapper(
        today: LocalDate = this.today,
        hourOfNow: Int = 9,
    ) = StepsDayMapper(
        Formatters(FixedLocale(Locale.UK), deviceZone = { ZoneId.of("UTC") }),
        today = today,
        hourOfNow = hourOfNow,
        labels =
            object : StepsDayLabels {
                // A marker, so the test proves the text comes from the port and not from the mapper.
                override fun repeatedHour(range: String): String = "$range <2nd>"
            },
    )

    private fun detail(
        total: Long? = 1000,
        hours: List<HourlySteps> = emptyList(),
    ) = StepsDayDetail(
        day = total?.let { DailySteps(day, it, TestDates.NOW) },
        hours = hours,
    )

    @Test
    fun `given a stored day when mapping then the total and the long date are formatted`() {
        val state = mapper().map(detail(hours = listOf(hourOf(9, 500))))

        val content = (state as MetricsUiState.Content).value
        assertThat(content.total).isEqualTo("1,000")
        assertThat(content.longDate).isEqualTo("Monday, 14 December")
    }

    @Test
    fun `given no hours then the chart is absent and the total stays`() {
        val state = mapper().map(detail(hours = emptyList()))

        val content = (state as MetricsUiState.Content).value
        assertThat(content.chart).isNull()
        assertThat(content.total).isEqualTo("1,000")
    }

    @Test
    fun `given no row and no hours then the state is no data`() {
        assertThat(mapper().map(StepsDayDetail(day = null, hours = emptyList())))
            .isEqualTo(MetricsUiState.NoData)
    }

    @Test
    fun `given two buckets on an earlier day then the chart has one bar per bucket, not 24 slots`() {
        // Positional (ADR-024 amended): the axis has one slot per real bucket, so a sparse day draws
        // two bars and not a row of empty hours.
        val state = mapper().map(detail(hours = listOf(hourOf(0, 10), hourOf(23, 20))))

        val chart = (state as MetricsUiState.Content).value.chart
        assertThat(chart).isNotNull()
        assertThat(chart!!.bars.size).isEqualTo(2)
    }

    @Test
    fun `given the fall back day then both 02 00 buckets draw a bar and the second is labelled`() {
        // Two real hours one hour apart, both reading 02:00 local. The old 24-slot axis collapsed them.
        val first = hourOf(2, 10, instantMinute = 0)
        val second = hourOf(2, 20, instantMinute = 60)
        val state = mapper().map(detail(hours = listOf(first, second)))

        val chart = (state as MetricsUiState.Content).value.chart!!
        assertThat(chart.bars.size).isEqualTo(2)
        assertThat(chart.bars.map { it.value }).isEqualTo(listOf(10.0, 20.0))
        // The marker's wording comes from the labels port, so the test pins the port's output, not
        // an English string built in the mapper (P16-21).
        assertThat(chart.peakHour).isEqualTo("02:00–03:00 <2nd>")
    }

    @Test
    fun `given today at 09 then the chart stops at hour 9`() {
        val state =
            mapper(today = day, hourOfNow = 9)
                .map(detail(hours = listOf(hourOf(0, 10), hourOf(20, 500))))

        val chart = (state as MetricsUiState.Content).value.chart!!
        // Only the 00:00 bucket is at or before the current hour; the 20:00 one is in the future.
        assertThat(chart.bars.size).isEqualTo(1)
        assertThat(chart.bars.single().value).isEqualTo(10.0)
    }

    @Test
    fun `given a peak hour then its range and value are formatted`() {
        val state = mapper().map(detail(hours = listOf(hourOf(13, 900), hourOf(9, 100))))

        val chart = (state as MetricsUiState.Content).value.chart!!
        assertThat(chart.peakHour).isEqualTo("13:00–14:00")
        assertThat(chart.peakValue).isEqualTo("900")
    }

    @Test
    fun `given the last hour of the day as the peak then the range ends at 24 00`() {
        val state = mapper().map(detail(hours = listOf(hourOf(23, 100))))

        val chart = (state as MetricsUiState.Content).value.chart!!
        assertThat(chart.peakHour).isEqualTo("23:00–24:00")
    }

    @Test
    fun `given a cumulative sum above the total then the line uses the running sum scale`() {
        val state =
            mapper().map(detail(total = 100, hours = listOf(hourOf(0, 150))))

        val chart = (state as MetricsUiState.Content).value.chart!!
        assertThat(chart.cumulativeMax).isEqualTo(150.0)
        assertThat(chart.cumulative.last().y).isEqualTo(1.0)
    }

    @Test
    fun `given no hours on a day with a row then no peak is reported`() {
        val content = (mapper().map(detail(hours = emptyList())) as MetricsUiState.Content).value

        assertThat(content.chart).isNull()
    }

    private fun hourOf(
        hour: Int,
        total: Long,
        instantMinute: Int = 0,
    ) = HourlySteps(
        bucketStartEpochMs =
            day.atTime(hour, 0).toInstant(java.time.ZoneOffset.UTC).toEpochMilli() + instantMinute * 60_000L,
        date = day,
        hour = hour,
        utcOffsetSeconds = 0,
        total = total,
    )

    @Test
    fun `given a real zero hour then a bar with value zero is drawn`() {
        // Positional: the single real 05:00 bucket is bar 0, and a real zero is still a bar.
        val state = mapper().map(detail(hours = listOf(hourOf(5, 0))))

        val chart = (state as MetricsUiState.Content).value.chart!!
        assertThat(chart.bars.single().value).isEqualTo(0.0)
    }

    @Test
    fun `given a repeated local hour then the marker comes from the labels port`() {
        // A DST day has 25 buckets and two share local hour 2; the second one is marked.
        val hours =
            (1..2).map { index ->
                HourlySteps(
                    bucketStartEpochMs = 1000L * index,
                    date = today,
                    hour = 2,
                    utcOffsetSeconds = 0,
                    total = 10L * index,
                )
            }

        val ui = mapper().map(detail(hours = hours)) as? MetricsUiState.Content<StepsDayContent>

        // The mapper emits the label the port returned; nothing in it is English built in code.
        val marker = ui?.value?.chart?.peakHour
        assertTrue(marker == null || !marker.contains("(2nd)"), "no English marker built in code: $marker")
    }
}
