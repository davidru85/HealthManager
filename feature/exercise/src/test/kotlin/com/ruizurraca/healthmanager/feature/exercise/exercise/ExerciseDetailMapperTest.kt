package com.ruizurraca.healthmanager.feature.exercise.exercise

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.usecase.ExerciseDetailPhase
import com.ruizurraca.healthmanager.core.domain.usecase.ExerciseDetailState
import com.ruizurraca.healthmanager.core.model.ExerciseSession
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.test.Test

/** The detail's strings: offsets, the 40-minute duration, the origin and the missing-id case. */
class ExerciseDetailMapperTest {
    private class FixedLocale(
        private val locale: Locale,
    ) : LocaleProvider {
        override fun locale(): Locale = locale

        override fun region(): String? = locale.country
    }

    private object Labels : ExerciseDetailRowLabels {
        override fun type(): Int = 1

        override fun duration(): Int = 2

        override fun start(): Int = 3

        override fun end(): Int = 4
    }

    private val zone = ZoneId.of("Europe/Madrid")
    private val mapper =
        ExerciseDetailMapper(
            Formatters(FixedLocale(Locale.UK), deviceZone = { zone }),
            DateFormatters(FixedLocale(Locale.UK), deviceZone = { zone }),
            Labels,
        )

    private fun state(
        origin: String = "com.fitbit.FitbitMobile",
        start: String = "2026-12-15T08:00:00Z",
        end: String = "2026-12-15T08:40:00Z",
    ) = ExerciseDetailState(
        session =
            ExerciseSession(
                id = "e1",
                exerciseTypeCode = 56,
                title = null,
                notes = null,
                start = Instant.parse(start),
                startOffsetSeconds = 3600,
                end = Instant.parse(end),
                endOffsetSeconds = 3600,
                originPackage = origin,
                localDate = LocalDate.of(2026, 12, 15),
            ),
        typeLabel = "Running",
        sourceLabel = if (origin == "com.fitbit.FitbitMobile") "Fitbit" else origin,
        phase = ExerciseDetailPhase.CONTENT,
    )

    @Test
    fun `given a session when mapping then start and end use their own offsets`() {
        val ui = mapper.map(state())

        assertThat(ui.range).isEqualTo("09:00 - 09:40")
    }

    @Test
    fun `given a session whose end offset differs from its start then each time uses its own`() {
        // 23:00Z is 23:00 in UTC+0; 00:30Z is 01:30 in UTC+1. A mapper reusing the start offset
        // would print 00:30 for the end, so this pair pins the second lookup.
        val session =
            ExerciseSession(
                id = "e1",
                exerciseTypeCode = 56,
                title = null,
                notes = null,
                start = Instant.parse("2026-12-15T23:00:00Z"),
                startOffsetSeconds = 0,
                end = Instant.parse("2026-12-16T00:30:00Z"),
                endOffsetSeconds = 3600,
                originPackage = "com.test",
                localDate = LocalDate.of(2026, 12, 15),
            )
        val ui =
            mapper.map(
                ExerciseDetailState(session, "Running", "com.test", ExerciseDetailPhase.CONTENT),
            )

        assertThat(ui.range).isEqualTo("23:00 - 01:30")
    }

    @Test
    fun `given a 40-minute session then the duration is 40 min`() {
        val ui = mapper.map(state())

        assertThat(ui.rows.first { it.labelKey == 2 }.value).isEqualTo("40 min")
    }

    @Test
    fun `given a session whose origin cannot be resolved then the row shows the package name`() {
        val ui = mapper.map(state(origin = "com.example.tracker"))

        assertThat(ui.origin).isEqualTo("com.example.tracker")
    }

    @Test
    fun `given an unknown id then the body is empty and the phase says NoData`() {
        val ui =
            mapper.map(
                ExerciseDetailState(
                    session = null,
                    typeLabel = "",
                    sourceLabel = "",
                    phase = ExerciseDetailPhase.NO_DATA,
                ),
            )

        assertThat(ui.phase).isEqualTo(ExerciseDetailPhase.NO_DATA)
        assertThat(ui.rows).isEqualTo(emptyList())
        assertThat(ui.date).isNull()
    }

    @Test
    fun `given a session when mapping then the four summary rows are exactly the spec's`() {
        val ui = mapper.map(state())

        assertThat(ui.rows.map { it.labelKey }).isEqualTo(listOf(1, 2, 3, 4))
    }
}
