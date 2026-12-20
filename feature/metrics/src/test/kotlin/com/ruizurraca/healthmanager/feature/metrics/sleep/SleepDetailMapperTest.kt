package com.ruizurraca.healthmanager.feature.metrics.sleep

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.model.SleepDetail
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.core.model.SleepStageSegment
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.test.Test

/** The night detail's strings: wake-date header, asleep total, both denominators, and no-stages. */
class SleepDetailMapperTest {
    private class FixedLocale(
        private val locale: Locale,
    ) : LocaleProvider {
        override fun locale(): Locale = locale

        override fun region(): String? = locale.country
    }

    private val zone = ZoneId.of("Europe/Madrid")
    private val formatters = Formatters(FixedLocale(Locale.UK), deviceZone = { zone })
    private val dates = DateFormatters(FixedLocale(Locale.UK), deviceZone = { zone })
    private val mapper = SleepDetailMapper(formatters, dates)
    private val start = Instant.parse("2026-12-14T23:00:00Z")

    private fun at(minutes: Long): Instant = start.plusSeconds(minutes * 60)

    private fun detail(
        segments: List<SleepStageSegment>,
        breakdown: Map<SleepStageGroup, Duration>,
    ) = SleepDetail(
        wakeDate = LocalDate.of(2026, 12, 15),
        start = start,
        end = at(450),
        inBed = Duration.ofMinutes(450),
        duration = Duration.ofMinutes(420),
        segments = segments,
        breakdown = breakdown,
    )

    @Test
    fun `given the wake date then the header uses it and not the start date`() {
        val ui =
            mapper.map(
                detail(
                    listOf(SleepStageSegment(SleepStageGroup.LIGHT, at(0), at(60))),
                    mapOf(SleepStageGroup.LIGHT to Duration.ofMinutes(420)),
                ),
            )

        // Started 23:00 on the 14th, woke on the 15th: the header says the 15th.
        assertThat(ui.wakeDate).isEqualTo("Tuesday, 15 December")
    }

    @Test
    fun `given time asleep then the total is that figure, not time in bed`() {
        val ui =
            mapper.map(
                detail(
                    listOf(SleepStageSegment(SleepStageGroup.LIGHT, at(0), at(60))),
                    mapOf(SleepStageGroup.LIGHT to Duration.ofMinutes(420)),
                ),
            )

        assertThat(ui.total).isEqualTo("7 h 0 min")
    }

    @Test
    fun `given both timestamps then the caption shows both times`() {
        val ui =
            mapper.map(
                detail(
                    listOf(SleepStageSegment(SleepStageGroup.LIGHT, at(0), at(60))),
                    mapOf(SleepStageGroup.LIGHT to Duration.ofMinutes(420)),
                ),
            )

        assertThat(ui.times).isEqualTo("00:00 - 07:30")
    }

    @Test
    fun `given a breakdown then the percentages come from time in bed, floored`() {
        val ui =
            mapper.map(
                detail(
                    listOf(SleepStageSegment(SleepStageGroup.AWAKE, at(0), at(30))),
                    mapOf(
                        SleepStageGroup.AWAKE to Duration.ofMinutes(30),
                        SleepStageGroup.LIGHT to Duration.ofMinutes(420),
                    ),
                ),
            )

        assertThat(ui.breakdown.first { it.group == SleepStageGroup.AWAKE }.percent).isEqualTo("6 %")
        assertThat(ui.breakdown.first { it.group == SleepStageGroup.LIGHT }.percent).isEqualTo("93 %")
    }

    @Test
    fun `given adjacent segments of one group then the progression shows one block`() {
        val ui =
            mapper.map(
                detail(
                    listOf(
                        SleepStageSegment(SleepStageGroup.LIGHT, at(0), at(60)),
                        SleepStageSegment(SleepStageGroup.LIGHT, at(60), at(120)),
                    ),
                    mapOf(SleepStageGroup.LIGHT to Duration.ofMinutes(120)),
                ),
            )

        val light = ui.progression.first { it.group == SleepStageGroup.LIGHT }
        assertThat(light.blocks.size).isEqualTo(1)
    }

    @Test
    fun `given the four groups then the progression has exactly four rows in order`() {
        val ui =
            mapper.map(
                detail(
                    listOf(SleepStageSegment(SleepStageGroup.DEEP, at(0), at(60))),
                    mapOf(SleepStageGroup.DEEP to Duration.ofMinutes(60)),
                ),
            )

        assertThat(ui.progression.map { it.group })
            .isEqualTo(listOf(SleepStageGroup.AWAKE, SleepStageGroup.REM, SleepStageGroup.LIGHT, SleepStageGroup.DEEP))
    }

    @Test
    fun `given only SLEEPING or no stage at all then hasStages is false`() {
        val onlyLight =
            mapper.map(detail(emptyList(), mapOf(SleepStageGroup.LIGHT to Duration.ofMinutes(420))))
        val none = mapper.map(detail(emptyList(), emptyMap()))

        assertThat(onlyLight.hasStages).isFalse()
        assertThat(none.hasStages).isFalse()
        assertThat(none.breakdown.isEmpty()).isTrue()
    }

    @Test
    fun `given deep and light then hasStages is true`() {
        val ui =
            mapper.map(
                detail(
                    listOf(SleepStageSegment(SleepStageGroup.DEEP, at(0), at(60))),
                    mapOf(
                        SleepStageGroup.DEEP to Duration.ofMinutes(60),
                        SleepStageGroup.LIGHT to Duration.ofMinutes(360),
                    ),
                ),
            )

        assertThat(ui.hasStages).isTrue()
    }
}
