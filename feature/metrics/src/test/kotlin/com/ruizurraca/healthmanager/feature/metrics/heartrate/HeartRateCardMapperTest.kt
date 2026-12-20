package com.ruizurraca.healthmanager.feature.metrics.heartrate

import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.model.HeartRatePoint
import com.ruizurraca.healthmanager.core.model.HeartRateRange
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import kotlin.test.Test

/** The card's numbers, its axis pad, its labels, and the gap the chart must break at. */
class HeartRateCardMapperTest {
    private class FixedLocale(
        private val locale: Locale,
    ) : LocaleProvider {
        override fun locale(): Locale = locale

        override fun region(): String? = locale.country
    }

    private val zone = ZoneId.of("Europe/Madrid")
    private val dates = DateFormatters(FixedLocale(Locale.UK), deviceZone = { zone })
    private val mapper = HeartRateCardMapper(dates)
    private val start = Instant.parse("2026-12-15T08:00:00Z")
    private val end = Instant.parse("2026-12-15T09:00:00Z")

    private fun range(
        points: List<HeartRatePoint>,
        min: Int = 50,
        avg: Int = 90,
        max: Int = 140,
    ) = HeartRateRange(start, end, points, min, avg, max, fromBuckets = false)

    @Test
    fun `given the card when reading its semantics then the description carries min avg and max`() {
        val ui = mapper.map(range(listOf(HeartRatePoint(start, 60.0))))

        assertThat(ui.description).contains("Min 50 bpm")
        assertThat(ui.description).contains("average 90 bpm")
        assertThat(ui.description).contains("max 140 bpm")
    }

    @Test
    fun `given the range then the three figures are the range's own`() {
        val ui = mapper.map(range(listOf(HeartRatePoint(start, 60.0))))

        assertThat(ui.min).isEqualTo("50")
        assertThat(ui.avg).isEqualTo("90")
        assertThat(ui.max).isEqualTo("140")
    }

    @Test
    fun `given min 50 and max 140 then the axis has five bpm of headroom each side`() {
        val ui = mapper.map(range(listOf(HeartRatePoint(start, 60.0))))

        assertThat(ui.yMin).isEqualTo(45.0)
        assertThat(ui.yMax).isEqualTo(145.0)
    }

    @Test
    fun `given a low min then the axis does not go negative`() {
        val ui = mapper.map(range(listOf(HeartRatePoint(start, 4.0)), min = 3, avg = 4, max = 5))

        assertThat(ui.yMin).isEqualTo(0.0)
    }

    @Test
    fun `given both timestamps then the labels are the range's own times`() {
        val ui = mapper.map(range(listOf(HeartRatePoint(start, 60.0))))

        assertThat(ui.startLabel).isEqualTo("09:00")
        assertThat(ui.endLabel).isEqualTo("10:00")
    }

    @Test
    fun `given a gap over ten minutes then the chart points carry a separator`() {
        val ui =
            mapper.map(
                range(
                    listOf(
                        HeartRatePoint(start, 60.0),
                        HeartRatePoint(start.plusSeconds(700), 90.0),
                    ),
                ),
            )

        assertThat(ui.chartPoints.size).isEqualTo(3)
        assertThat(ui.chartPoints[1]).isEqualTo(null)
    }

    @Test
    fun `given points ten minutes apart then there is no separator`() {
        val ui =
            mapper.map(
                range(
                    listOf(
                        HeartRatePoint(start, 60.0),
                        HeartRatePoint(start.plusSeconds(600), 90.0),
                    ),
                ),
            )

        assertThat(ui.chartPoints.size).isEqualTo(2)
    }
}
