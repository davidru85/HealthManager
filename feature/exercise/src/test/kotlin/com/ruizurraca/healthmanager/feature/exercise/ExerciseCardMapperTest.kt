package com.ruizurraca.healthmanager.feature.exercise

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.usecase.ExerciseSummary
import com.ruizurraca.healthmanager.core.domain.usecase.TypeCard
import com.ruizurraca.healthmanager.core.model.ExerciseSession
import com.ruizurraca.healthmanager.core.model.ExerciseType
import com.ruizurraca.healthmanager.core.model.TypePhase
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Exercise's rules: today's count is the headline (not a week total), the latest session comes from
 * `recent`, and a real zero today with older sessions is not NoData.
 */
class ExerciseCardMapperTest {
    private val formatters =
        Formatters(
            object : LocaleProvider {
                override fun locale(): Locale = Locale.US

                override fun region(): String? = "US"
            },
            deviceZone = { ZoneId.of("UTC") },
        )
    private val mapper = ExerciseCardMapper(formatters)
    private val base = Instant.parse("2026-12-15T10:00:00Z")

    private fun session(
        code: Int = ExerciseType.WALKING.code,
        minutes: Long = 30,
        start: Instant = base,
    ) = ExerciseSession(
        id = "e1",
        exerciseTypeCode = code,
        title = null,
        notes = null,
        start = start,
        startOffsetSeconds = 0,
        end = start.plus(Duration.ofMinutes(minutes)),
        endOffsetSeconds = 0,
        originPackage = "com.test",
        localDate = java.time.LocalDate.of(2026, 12, 15),
    )

    private fun card(
        summary: ExerciseSummary?,
        phase: TypePhase = TypePhase.UP_TO_DATE,
    ) = TypeCard(content = summary, phase = phase, importProgress = null, lastSuccessAt = Instant.EPOCH)

    private fun content(state: ExerciseCardUiState): ExerciseContent? =
        when (state) {
            is ExerciseCardUiState.Content -> state.content
            else -> null
        }

    @Test
    fun `given no sessions today then the count is a real zero`() {
        val state = mapper.map(card(ExerciseSummary(today = emptyList(), recent = listOf(session()))))

        assertEquals("0", content(state)?.todayCount)
    }

    @Test
    fun `given one session today then the count is one`() {
        val state = mapper.map(card(ExerciseSummary(today = listOf(session()), recent = listOf(session()))))

        assertEquals("1", content(state)?.todayCount)
    }

    @Test
    fun `given several sessions then the count is grouped like any integer`() {
        val many = List(1_234) { session() }
        val state = mapper.map(card(ExerciseSummary(today = many, recent = many)))

        assertEquals("1,234", content(state)?.todayCount)
    }

    @Test
    fun `given a known code then the type is resolved`() {
        val state =
            mapper.map(card(ExerciseSummary(today = emptyList(), recent = listOf(session(ExerciseType.RUNNING.code)))))

        assertEquals(ExerciseType.RUNNING, content(state)?.latest?.type)
    }

    @Test
    fun `given an unknown code then it resolves to UNKNOWN and the screen uses the shared copy`() {
        val state = mapper.map(card(ExerciseSummary(today = emptyList(), recent = listOf(session(code = 9999)))))

        assertEquals(ExerciseType.UNKNOWN, content(state)?.latest?.type)
    }

    @Test
    fun `given a session then the duration is the difference between start and end`() {
        val state =
            mapper.map(card(ExerciseSummary(today = emptyList(), recent = listOf(session(minutes = 45)))))

        assertEquals("45 min", content(state)?.latest?.duration)
    }

    @Test
    fun `given today empty but older sessions then the latest comes from recent`() {
        val state = mapper.map(card(ExerciseSummary(today = emptyList(), recent = listOf(session()))))

        // The latest is a distinct fact from the today count, which is zero here.
        assertEquals("0", content(state)?.todayCount)
        assertEquals(ExerciseType.WALKING, content(state)?.latest?.type)
    }

    @Test
    fun `given nothing at all then the card is NoData`() {
        assertEquals(ExerciseCardUiState.NoData, mapper.map(card(ExerciseSummary(emptyList(), emptyList()))))
    }

    @Test
    fun `given no summary then the card is NoData`() {
        assertEquals(ExerciseCardUiState.NoData, mapper.map(card(null)))
    }

    @Test
    fun `given a permission missing with cache then the cached content is kept`() {
        val state =
            mapper.map(
                card(
                    ExerciseSummary(today = listOf(session()), recent = listOf(session())),
                    TypePhase.PERMISSION_MISSING,
                ),
            )

        assertEquals("1", (state as ExerciseCardUiState.PermissionMissing).cached?.todayCount)
    }

    @Test
    fun `given no recent sessions then there is no latest`() {
        val state = mapper.map(card(ExerciseSummary(today = emptyList(), recent = emptyList())))

        // Nothing at all is NoData; the latest is only absent when the count exists.
        assertEquals(ExerciseCardUiState.NoData, state)
        assertNull(content(state))
    }
}
