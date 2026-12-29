package com.ruizurraca.healthmanager.feature.exercise.exercise

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.model.ExerciseSession
import com.ruizurraca.healthmanager.core.model.ExerciseType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.test.Test

/** The type label, the two sides of the title rule, and both timestamps with their own offsets. */
class ExerciseListMapperTest {
    private class FixedLocale(
        private val locale: Locale,
    ) : LocaleProvider {
        override fun locale(): Locale = locale

        override fun region(): String? = locale.country
    }

    private val zone = ZoneId.of("Europe/Madrid")
    private val dates = DateFormatters(FixedLocale(Locale.UK), deviceZone = { zone })

    /** The real label rule: an exhaustive `when` over the enum, never the code. */
    private fun label(type: ExerciseType): String =
        when (type) {
            ExerciseType.RUNNING -> "Running"
            ExerciseType.WALKING -> "Walking"
            ExerciseType.BIKING -> "Biking"
            ExerciseType.STRENGTH_TRAINING -> "Strength training"
            ExerciseType.SWIMMING -> "Swimming"
            ExerciseType.YOGA -> "Yoga"
            ExerciseType.OTHER, ExerciseType.UNKNOWN -> "Exercise"
        }

    private val mapper = ExerciseListMapper(dates, ::label)

    private fun session(
        code: Int,
        title: String? = null,
        start: String = "2026-12-15T08:00:00Z",
        end: String = "2026-12-15T09:00:00Z",
        startOffset: Int = 3600,
        endOffset: Int = 3600,
    ) = ExerciseSession(
        id = "e1",
        exerciseTypeCode = code,
        title = title,
        notes = null,
        start = Instant.parse(start),
        startOffsetSeconds = startOffset,
        end = Instant.parse(end),
        endOffsetSeconds = endOffset,
        originPackage = "com.test",
        localDate = LocalDate.of(2026, 12, 15),
    )

    @Test
    fun `given code 56 then the row says Running`() {
        assertThat(mapper.rows(listOf(session(56))).single().typeLabel).isEqualTo("Running")
    }

    @Test
    fun `given code 12345 then the row says Exercise`() {
        assertThat(mapper.rows(listOf(session(12345))).single().typeLabel).isEqualTo("Exercise")
    }

    @Test
    fun `given a title equal to the type label then line 3 is absent`() {
        assertThat(mapper.rows(listOf(session(56, title = "Running"))).single().title).isNull()
    }

    @Test
    fun `given a title with blanks only then line 3 is absent`() {
        assertThat(mapper.rows(listOf(session(56, title = "   "))).single().title).isNull()
    }

    @Test
    fun `given a different title then it is kept`() {
        assertThat(mapper.rows(listOf(session(56, title = "Morning run"))).single().title).isEqualTo("Morning run")
    }

    @Test
    fun `given a session crossing midnight then both times carry their own offsets`() {
        // 22:30Z = 23:30 local (UTC+1); 00:30Z next day = 01:30 local.
        val row =
            mapper
                .rows(
                    listOf(
                        session(56, start = "2026-12-15T22:30:00Z", end = "2026-12-16T00:30:00Z"),
                    ),
                ).single()

        assertThat(row.range).isEqualTo("15/12/2026 23:30 \u2192 16/12/2026 01:30")
    }
}
