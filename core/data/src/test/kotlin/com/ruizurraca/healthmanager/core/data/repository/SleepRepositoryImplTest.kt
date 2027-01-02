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

    /** Hours are counted from midnight UTC of the wake date; negative means the evening before. */
    private fun span(
        id: String,
        fromHour: Int,
        toHour: Int,
        origin: String = "com.test.watch",
    ): SleepSessionEntity {
        val midnight = wakeDate.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        return session(id).copy(
            startEpochMs = midnight + fromHour * 3_600_000L,
            endEpochMs = midnight + toHour * 3_600_000L,
            originPackage = origin,
        )
    }

    private suspend fun kotlinx.coroutines.test.TestScope.assertDetail(
        sessions: List<SleepSessionEntity>,
        inBed: java.time.Duration,
        asleep: java.time.Duration,
    ) {
        val db = database()
        db.sleepDao().upsertSessions(sessions)

        repository(db, testScheduler).observeDetail("a").test {
            val detail = awaitItem()
            assertEquals(inBed, detail?.inBed)
            assertEquals(asleep, detail?.duration)
            cancelAndIgnoreRemainingEvents()
        }
        db.close()
    }

    @Test
    fun `given overlapping sessions from one origin then the detail counts the shared time once`() =
        runTest {
            assertDetail(
                listOf(span("a", -1, 3), span("b", 2, 7)),
                inBed = java.time.Duration.ofHours(8),
                asleep = java.time.Duration.ofHours(8),
            )
        }

    @Test
    fun `given a partly overlapping session from another origin then the detail keeps its own night`() =
        runTest {
            assertDetail(
                listOf(span("a", -1, 5), span("b", 3, 8, origin = "com.test.phone")),
                inBed = java.time.Duration.ofHours(6),
                asleep = java.time.Duration.ofHours(6),
            )
        }

    @Test
    fun `given a long daytime session on the same date then the night detail does not span it`() =
        runTest {
            assertDetail(
                listOf(span("a", -1, 6), span("b", 14, 18)),
                inBed = java.time.Duration.ofHours(7),
                asleep = java.time.Duration.ofHours(7),
            )
        }
}
