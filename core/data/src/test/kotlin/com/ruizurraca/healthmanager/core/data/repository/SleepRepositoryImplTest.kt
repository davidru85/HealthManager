package com.ruizurraca.healthmanager.core.data.repository

import androidx.sqlite.driver.AndroidSQLiteDriver
import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseOpener
import com.ruizurraca.healthmanager.core.database.access.LazyDatabaseAccess
import com.ruizurraca.healthmanager.core.database.entity.SleepSessionEntity
import com.ruizurraca.healthmanager.core.domain.DayAssigner
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class SleepRepositoryImplTest {
    private val wakeDate = LocalDate.of(2026, 12, 15)

    private fun database(): HealthDatabase =
        androidx.room3.Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .build()

    private fun session(
        id: String,
        wake: LocalDate = wakeDate,
    ) = SleepSessionEntity(
        hcId = id,
        startEpochMs =
            wake
                .minusDays(1)
                .atStartOfDay(ZoneId.of("UTC"))
                .toInstant()
                .toEpochMilli() + 23 * 3_600_000,
        startOffsetSeconds = 0,
        endEpochMs = wake.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli() + 7 * 3_600_000,
        endOffsetSeconds = 0,
        title = null,
        originPackage = "com.test.watch",
        lastModifiedEpochMs = 5,
        wakeDate = wake,
        duplicateOf = null,
    )

    private fun repository(
        db: HealthDatabase,
        scheduler: kotlinx.coroutines.test.TestCoroutineScheduler,
    ) = SleepRepositoryImpl(
        LazyDatabaseAccess(DatabaseOpener { db }),
        DayAssigner { ZoneId.of("UTC") },
        StandardTestDispatcher(scheduler),
    )

    @Test
    fun `given a night then the day exposes it on its wake date`() =
        runTest {
            val db = database()
            db.sleepDao().upsertSessions(listOf(session("night")))

            repository(db, testScheduler).observeDays(wakeDate..wakeDate).test {
                val day = awaitItem().single()
                assertEquals(wakeDate, day.date)
                assertEquals(listOf("night"), day.night?.sessionIds)
                cancelAndIgnoreRemainingEvents()
            }
            db.close()
        }

    @Test
    fun `given a session outside the range then it is filtered out`() =
        runTest {
            val db = database()
            db.sleepDao().upsertSessions(listOf(session("other", wake = wakeDate.plusDays(5))))

            repository(db, testScheduler).observeDays(wakeDate..wakeDate).test {
                assertTrue(awaitItem().isEmpty())
                cancelAndIgnoreRemainingEvents()
            }
            db.close()
        }

    @Test
    fun `given a night without stages then the detail duration is the time in the session`() =
        runTest {
            val db = database()
            db.sleepDao().upsertSessions(listOf(session("night")))

            repository(db, testScheduler).observeDetail("night").test {
                assertEquals(java.time.Duration.ofHours(8), awaitItem()?.duration)
                cancelAndIgnoreRemainingEvents()
            }
            db.close()
        }
}
