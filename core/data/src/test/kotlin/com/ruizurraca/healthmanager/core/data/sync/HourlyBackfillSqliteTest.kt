package com.ruizurraca.healthmanager.core.data.sync

import android.database.sqlite.SQLiteException
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSettingsRepository
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.assertEquals

/**
 * QA-022: `writeChunk` classified an `IOException`, a `SecurityException`, a `RemoteException` and an
 * `IllegalStateException`, but not a Room failure. A database that is full or cannot write therefore
 * threw out of `runIfNeeded()`, and the runner that calls it after every `syncAll` turned the whole
 * run into a failure for something that is not a sync.
 */
class HourlyBackfillSqliteTest {
    private val writer =
        object : HourlyWriter {
            override suspend fun drainSteps(pending: List<LocalDate>): Unit = throw SQLiteException("disk I/O")

            override suspend fun drainCalories(
                pending: List<LocalDate>,
                recordClasses: Set<HcRecordClass>,
            ) = Unit
        }

    @Test
    fun `given the chunk write fails in Room then the backfill stops and resumes later`() =
        runTest {
            val backfill =
                HourlyBackfill(
                    writer = writer,
                    settings = FakeSettingsRepository(),
                    clock = Clock.fixed(Instant.parse("2026-12-15T10:00:00Z"), ZoneOffset.UTC),
                    grantedClasses = { setOf(HcRecordClass.CALORIES_TOTAL) },
                )

            // Throwing here aborted the run that every trigger goes through: a broken hourly write
            // is not a reason to lose the day's steps.
            assertEquals(BackfillResult.RESUMED_CHUNK, backfill.runIfNeeded())
        }
}
