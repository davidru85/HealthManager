package com.ruizurraca.healthmanager.core.ui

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
class HeartRateChartCardMapperTest {
    private class FixedLocale(
        private val locale: Locale,
    ) : LocaleProvider {
        override fun locale(): Locale = locale

        override fun region(): String? = locale.country
    }

    private val zone = ZoneId.of("Europe/Madrid")
    private val dates = DateFormatters(FixedLocale(Locale.UK), deviceZone = { zone })

    private class MarkerLabels : HeartRateChartCardLabels {
        override fun description(
            min: Int,
            average: Int,
            max: Int,
        ): String = "MARKER $min $average $max"
    }

    private val mapper = HeartRateChartCardMapper(dates, MarkerLabels())
    private val start = Instant.parse("2026-12-15T08:00:00Z")
    private val end = Instant.parse("2026-12-15T09:00:00Z")

    private fun range(
        points: List<HeartRatePoint>,
        min: Int = 50,
        avg: Int = 90,
        max: Int = 140,
    ) = HeartRateRange(start, end, points, min, avg, max, fromBuckets = false)

    private fun rangeWithOffsets(
        startOffset: Int?,
        endOffset: Int?,
    ) = HeartRateRange(
        start = start,
        end = end,
        points = listOf(HeartRatePoint(start, 60.0)),
        minBpm = 50,
        avgBpm = 90,
        maxBpm = 140,
        fromBuckets = false,
        startOffsetSeconds = startOffset,
        endOffsetSeconds = endOffset,
    )

    @Test
    fun `given offset plus nine and a Madrid device then the labels are the record hours`() {
        // 08:00Z at +09:00 is 17:00 for the writer; the device is in Madrid (one hour ahead in
        // December), so reading the device clock showed 09:00 and 10:00 instead of the record's day.
        val ui = mapper.map(rangeWithOffsets(startOffset = 32_400, endOffset = 32_400))

        assertThat(ui.startLabel).isEqualTo("17:00")
        assertThat(ui.endLabel).isEqualTo("18:00")
    }

    @Test
    fun `given the range then the y labels are the padded floor a rounded midpoint and the ceiling`() {
        val ui = mapper.map(range(listOf(HeartRatePoint(start, 60.0)), min = 50, avg = 90, max = 140))

        // P13-06: the trend chart needs [min, mid, max] as strings, with no decimals.
        assertThat(ui.yLabels).isEqualTo(listOf("45", "95", "145"))
    }

    @Test
    fun `given the card when reading its semantics then the description comes from the labels port`() {
        val ui = mapper.map(range(listOf(HeartRatePoint(start, 60.0))))

        // A sentence with three placeholders cannot be built in code: it is a translated string.
        assertThat(ui.description).isEqualTo("MARKER 50 90 140")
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
    fun `given a range ending at the next local midnight then the end label is 24_00`() {
        val dayStart =
            java.time.LocalDate
                .of(2026, 12, 15)
                .atStartOfDay(zone)
                .toInstant()
        val dayEnd =
            java.time.LocalDate
                .of(2026, 12, 16)
                .atStartOfDay(zone)
                .toInstant()

        val ui =
            mapper.map(
                HeartRateRange(
                    start = dayStart,
                    end = dayEnd,
                    points = listOf(HeartRatePoint(dayStart.plusSeconds(3_600), 60.0)),
                    minBpm = 50,
                    avgBpm = 90,
                    maxBpm = 140,
                    fromBuckets = false,
                ),
            )

        // An exclusive end at midnight is the end of the day, not its start.
        assertThat(ui.endLabel).isEqualTo("24:00")
    }

    @Test
    fun `given a range ending at 13_00 then the end label stays 13_00`() {
        val from =
            java.time.LocalDate
                .of(2026, 12, 15)
                .atTime(9, 0)
                .atZone(zone)
                .toInstant()
        val to =
            java.time.LocalDate
                .of(2026, 12, 15)
                .atTime(13, 0)
                .atZone(zone)
                .toInstant()

        val ui =
            mapper.map(
                HeartRateRange(
                    start = from,
                    end = to,
                    points = listOf(HeartRatePoint(from.plusSeconds(600), 60.0)),
                    minBpm = 50,
                    avgBpm = 90,
                    maxBpm = 140,
                    fromBuckets = false,
                ),
            )

        assertThat(ui.endLabel).isEqualTo("13:00")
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
