package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import com.ruizurraca.healthmanager.core.data.settings.SettingsRepositoryImpl
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.model.AppSettings
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.UnitSystem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * The one-shot backfill (ADR-024): newest chunk first, a cursor stored only after the chunk's write,
 * the done flag only when the oldest chunk completed, and every failure leaving the state where it
 * was so the next sync resumes instead of skipping a gap.
 */
class HourlyBackfillTest {
    private val zone: ZoneId = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 12, 15)

    /** Records what the backfill asked for and can fail the chosen call. */
    private class RecordingWriter : HourlyWriter {
        val steps = mutableListOf<ClosedRange<LocalDate>>()
        val calories = mutableListOf<Pair<ClosedRange<LocalDate>, Set<HcRecordClass>>>()
        var failOnCall: Int? = null
        var calls = 0
        var error: Throwable = java.io.IOException("quota")

        override suspend fun drainSteps(pending: List<LocalDate>) {
            calls += 1
            if (failOnCall == calls) throw error
            steps += pending.min()..pending.max()
        }

        override suspend fun drainCalories(
            pending: List<LocalDate>,
            recordClasses: Set<HcRecordClass>,
        ) {
            calls += 1
            if (failOnCall == calls) throw error
            calories += (pending.min()..pending.max()) to recordClasses
        }
    }

    private fun settings(): SettingsRepository = FakeSettings()

    private fun backfill(
        writer: RecordingWriter,
        settings: SettingsRepository,
        granted: Set<HcRecordClass> = setOf(HcRecordClass.CALORIES_TOTAL),
        stepsDays: Int = HourlyBackfill.STEPS_DAYS,
    ) = HourlyBackfill(
        writer = writer,
        settings = settings,
        clock = Clock.fixed(today.atStartOfDay(zone).toInstant(), zone),
        grantedClasses = { granted },
        stepsDays = stepsDays,
    )

    @Test
    fun `given a device ahead of UTC then today is the device's local date`() =
        runTest {
            val writer = RecordingWriter()

            HourlyBackfill(
                writer = writer,
                settings = settings(),
                clock = Clock.fixed(Instant.parse("2026-12-15T23:30:00Z"), ZoneOffset.UTC),
                deviceZone = { ZoneId.of("Europe/Madrid") },
                grantedClasses = { setOf(HcRecordClass.CALORIES_TOTAL) },
            ).runIfNeeded()

            assertThat(writer.steps.first().endInclusive).isEqualTo(LocalDate.of(2026, 12, 16))
        }

    @Test
    fun `given a fresh install then each hourly type is backfilled for thirty days only`() =
        runTest {
            val writer = RecordingWriter()

            backfill(writer, settings()).runIfNeeded()

            assertThat(writer.steps).isEqualTo(listOf(today.minusDays(29)..today))
        }

    @Test
    fun `given a fresh install when running then the newest thirty days are written first`() =
        runTest {
            val writer = RecordingWriter()

            backfill(writer, settings(), stepsDays = 365).runIfNeeded()

            assertThat(writer.steps.first()).isEqualTo(today.minusDays(29)..today)
            assertThat(writer.steps.last()).isEqualTo(today.minusDays(364)..today.minusDays(360))
        }

    @Test
    fun `given a fresh install when running then no chunk spans more than thirty days`() =
        runTest {
            val writer = RecordingWriter()

            backfill(writer, settings()).runIfNeeded()

            assertThat(writer.steps.all { it.endInclusive.toEpochDay() - it.start.toEpochDay() + 1 <= 30 }).isTrue()
            assertThat(
                writer.calories.all { it.first.endInclusive.toEpochDay() - it.first.start.toEpochDay() + 1 <= 30 },
            ).isTrue()
        }

    @Test
    fun `given a fresh install when every chunk completes then the flag is set`() =
        runTest {
            val settings = settings()

            val result = backfill(RecordingWriter(), settings).runIfNeeded()

            assertThat(result).isEqualTo(BackfillResult.COMPLETED)
            assertThat(settings.hourlyBackfillDone()).isTrue()
        }

    @Test
    fun `given the flag set when running then no aggregate call is made`() =
        runTest {
            val writer = RecordingWriter()
            val settings = settings()
            settings.setHourlyBackfillDone(true)

            val result = backfill(writer, settings).runIfNeeded()

            assertThat(result).isEqualTo(BackfillResult.SKIPPED_DONE)
            assertThat(writer.calls).isEqualTo(0)
        }

    @Test
    fun `given a quota failure when running then the cursor is the last completed chunk and the flag stays unset`() =
        runTest {
            val writer = RecordingWriter().apply { failOnCall = 2 }
            val settings = settings()

            val result = backfill(writer, settings).runIfNeeded()

            assertThat(result).isEqualTo(BackfillResult.RESUMED_CHUNK)
            assertThat(settings.hourlyBackfillCursor(HealthDataType.STEPS)).isEqualTo(today.minusDays(29))
            assertThat(settings.hourlyBackfillDone()).isFalse()
        }

    @Test
    fun `given a failed first chunk when running again then that chunk is rewritten not skipped`() =
        runTest {
            val writer = RecordingWriter().apply { failOnCall = 1 }
            val settings = settings()

            backfill(writer, settings).runIfNeeded()
            assertThat(settings.hourlyBackfillCursor(HealthDataType.STEPS)).isEqualTo(null)
            assertThat(settings.hourlyBackfillDone()).isFalse()

            writer.failOnCall = null
            backfill(writer, settings).runIfNeeded()

            assertThat(writer.steps.first()).isEqualTo(today.minusDays(29)..today)
        }

    @Test
    fun `given a permission failure when running then nothing is written and no flag is set`() =
        runTest {
            val writer =
                RecordingWriter().apply {
                    failOnCall = 1
                    error = SecurityException("revoked")
                }
            val settings = settings()

            val result = backfill(writer, settings).runIfNeeded()

            assertThat(result).isEqualTo(BackfillResult.RESUMED_CHUNK)
            assertThat(writer.steps).isEqualTo(emptyList<ClosedRange<LocalDate>>())
            assertThat(settings.hourlyBackfillDone()).isFalse()
            assertThat(settings.hourlyBackfillCursor(HealthDataType.STEPS)).isEqualTo(null)
        }

    @Test
    fun `given only the total class granted then the active class is never requested`() =
        runTest {
            val writer = RecordingWriter()

            backfill(writer, settings(), setOf(HcRecordClass.CALORIES_TOTAL)).runIfNeeded()

            assertThat(writer.calories.isNotEmpty()).isTrue()
            assertThat(writer.calories.all { it.second == setOf(HcRecordClass.CALORIES_TOTAL) }).isTrue()
        }

    @Test
    fun `given active calories granted then both classes travel in each calories chunk`() =
        runTest {
            val writer = RecordingWriter()

            backfill(writer, settings(), setOf(HcRecordClass.CALORIES_TOTAL, HcRecordClass.CALORIES_ACTIVE))
                .runIfNeeded()

            assertThat(writer.calories.all { HcRecordClass.CALORIES_ACTIVE in it.second }).isTrue()
        }

    @Test
    fun `given a DST day inside a chunk then the chunk still spans thirty local dates`() =
        runTest {
            // Europe/Madrid falls back on 2026-10-25; the chunks are calendar days, never hours.
            val madrid = ZoneId.of("Europe/Madrid")
            val dstToday = LocalDate.of(2026, 11, 5)
            val writer = RecordingWriter()
            val backfill =
                HourlyBackfill(
                    writer = writer,
                    settings = settings(),
                    clock = Clock.fixed(dstToday.atStartOfDay(madrid).toInstant(), madrid),
                    grantedClasses = { setOf(HcRecordClass.CALORIES_TOTAL) },
                )

            backfill.runIfNeeded()

            val first = writer.steps.first()
            assertThat(first.endInclusive).isEqualTo(dstToday)
            assertThat(first.start).isEqualTo(dstToday.minusDays(29))
        }

    @Test
    fun `given resetToDefaults then the cursor and the flag are absent on the real repository`() =
        runTest {
            val repository = SettingsRepositoryImpl(MemoryStore())
            repository.setHourlyBackfillCursor(HealthDataType.STEPS, LocalDate.of(2026, 1, 1))
            repository.setHourlyBackfillDone(true)

            repository.resetToDefaults()

            assertThat(repository.hourlyBackfillCursor(HealthDataType.STEPS)).isEqualTo(null)
            assertThat(repository.hourlyBackfillDone()).isFalse()
        }
}

private class FakeSettings : SettingsRepository {
    private val state = MutableStateFlow(AppSettings())
    private val cursors = mutableMapOf<HealthDataType, LocalDate?>()
    private var done = false

    override val settings: Flow<AppSettings> = state

    override suspend fun hourlyBackfillCursor(type: HealthDataType): LocalDate? = cursors[type]

    override suspend fun setHourlyBackfillCursor(
        type: HealthDataType,
        date: LocalDate?,
    ) {
        cursors[type] = date
    }

    override suspend fun hourlyBackfillDone(): Boolean = done

    override suspend fun setHourlyBackfillDone(done: Boolean) {
        this.done = done
    }

    override suspend fun setSyncInterval(interval: Duration) = Unit

    override suspend fun setOnboardingCompleted(completed: Boolean) = Unit

    override suspend fun addPendingRevocationPrompt(type: HealthDataType) = Unit

    override suspend fun clearPendingRevocationPrompt(type: HealthDataType) = Unit

    override suspend fun setLastReminderAt(at: Instant?) = Unit

    override suspend fun setUnitsOverride(units: UnitSystem?) = Unit

    override suspend fun setLastGrantedTypes(types: Set<HealthDataType>) = Unit

    override suspend fun lastGrantedTypes(): Set<HealthDataType> = emptySet()

    override suspend fun resetToDefaults() {
        cursors.clear()
        done = false
        state.value = AppSettings()
    }
}

private class MemoryStore : androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences> {
    private val state =
        MutableStateFlow(
            androidx.datastore.preferences.core
                .emptyPreferences(),
        )
    override val data = state

    override suspend fun updateData(
        transform: suspend (
            t: androidx.datastore.preferences.core.Preferences,
        ) -> androidx.datastore.preferences.core.Preferences,
    ): androidx.datastore.preferences.core.Preferences = transform(state.value).also { state.value = it }
}
