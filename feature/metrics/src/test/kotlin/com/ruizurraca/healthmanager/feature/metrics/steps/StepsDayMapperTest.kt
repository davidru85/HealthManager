package com.ruizurraca.healthmanager.feature.metrics.steps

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
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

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
        val state = mapper().map(detail(hours = listOf(HourlySteps(day, 9, 500))))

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
    fun `given hours on an earlier day then the chart draws every hour up to 23`() {
        val state = mapper().map(detail(hours = listOf(HourlySteps(day, 0, 10), HourlySteps(day, 23, 20))))

        val chart = (state as MetricsUiState.Content).value.chart
        assertThat(chart).isNotNull()
        assertThat(chart!!.bars.size).isEqualTo(24)
    }

    @Test
    fun `given today at 09 then the chart stops at hour 9`() {
        val state =
            mapper(today = day, hourOfNow = 9)
                .map(detail(hours = listOf(HourlySteps(day, 0, 10), HourlySteps(day, 20, 500))))

        val chart = (state as MetricsUiState.Content).value.chart!!
        assertThat(chart.bars.size).isEqualTo(10)
        // Hour 20 exists in the table but is in the future, so it is not drawn.
        assertThat(chart.bars.drop(1).all { it == null }).isEqualTo(true)
    }

    @Test
    fun `given a peak hour then its range and value are formatted`() {
        val state = mapper().map(detail(hours = listOf(HourlySteps(day, 13, 900), HourlySteps(day, 9, 100))))

        val chart = (state as MetricsUiState.Content).value.chart!!
        assertThat(chart.peakHour).isEqualTo("13:00–14:00")
        assertThat(chart.peakValue).isEqualTo("900")
    }

    @Test
    fun `given the last hour of the day as the peak then the range ends at 24 00`() {
        val state = mapper().map(detail(hours = listOf(HourlySteps(day, 23, 100))))

        val chart = (state as MetricsUiState.Content).value.chart!!
        assertThat(chart.peakHour).isEqualTo("23:00–24:00")
    }

    @Test
    fun `given a cumulative sum above the total then the line uses the running sum scale`() {
        val state =
            mapper().map(detail(total = 100, hours = listOf(HourlySteps(day, 0, 150))))

        val chart = (state as MetricsUiState.Content).value.chart!!
        assertThat(chart.cumulativeMax).isEqualTo(150.0)
        assertThat(chart.cumulative.last().y).isEqualTo(1.0)
    }

    @Test
    fun `given no hours on a day with a row then no peak is reported`() {
        val content = (mapper().map(detail(hours = emptyList())) as MetricsUiState.Content).value

        assertThat(content.chart).isNull()
    }

    @Test
    fun `given a real zero hour then a bar with value zero is drawn`() {
        val state = mapper().map(detail(hours = listOf(HourlySteps(day, 5, 0))))

        val chart = (state as MetricsUiState.Content).value.chart!!
        assertThat(chart.bars[5]?.value).isEqualTo(0.0)
        assertThat(chart.bars[4]).isNull()
    }
}
