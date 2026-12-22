package com.ruizurraca.healthmanager.core.data.sync

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.data.sync.sleep.SleepDuplicateResolver
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.RoomTransactionRunner
import com.ruizurraca.healthmanager.core.database.dao.SleepCandidate
import com.ruizurraca.healthmanager.core.database.entity.SleepSessionEntity
import com.ruizurraca.healthmanager.core.database.entity.SourcePriorityEntity
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Overlap dedup for sleep (ADR-008): two sessions from different origins that overlap by at least
 * half of the shorter one are the same night or nap, and the configured priority picks the winner.
 *
 * The resolver was the only duplicate path with no test at all — its whole `resolveChunk` body was
 * uncovered — even though it is what decides whether a duplicated nap is shown twice.
 */
@RunWith(RobolectricTestRunner::class)
class SleepDuplicateResolverTest {
    private val day = LocalDate.of(2026, 12, 14)
    private val base = 86_400_000L * day.toEpochDay()

    private fun db(): HealthDatabase =
        Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .allowMainThreadQueries()
            .build()

    private fun session(
        id: String,
        origin: String,
        startMinutes: Long,
        durationMinutes: Long,
    ) = SleepSessionEntity(
        hcId = id,
        startEpochMs = base + startMinutes * 60_000,
        startOffsetSeconds = 0,
        endEpochMs = base + (startMinutes + durationMinutes) * 60_000,
        endOffsetSeconds = 0,
        title = null,
        originPackage = origin,
        lastModifiedEpochMs = 1_000L,
        wakeDate = day,
        duplicateOf = null,
    )

    private fun resolver(db: HealthDatabase) =
        SleepDuplicateResolver(db.sleepDao(), db.sourcePriorityDao(), RoomTransactionRunner(db))

    /** The winner a session points at, or null when it is not a duplicate. */
    private suspend fun storedDuplicate(
        db: HealthDatabase,
        id: String,
    ): String? = db.sleepDao().duplicateOf(id)

    @Test
    fun `given two overlapping sessions from different origins then the lower priority is a duplicate`() =
        runTest {
            val db = db()
            db.sourcePriorityDao().upsert(
                listOf(
                    SourcePriorityEntity(HealthDataType.SLEEP.name, "com.watch", 0),
                    SourcePriorityEntity(HealthDataType.SLEEP.name, "com.phone", 1),
                ),
            )
            db.sleepDao().upsertSessions(
                listOf(session("a", "com.watch", 600, 60), session("b", "com.phone", 610, 60)),
            )

            resolver(db).resolve(setOf(day))

            assertEquals("a", storedDuplicate(db, "b"))
            assertNull(storedDuplicate(db, "a"))
            db.close()
        }

    @Test
    fun `given a small overlap then both sessions are kept`() =
        runTest {
            val db = db()
            db.sourcePriorityDao().upsert(
                listOf(
                    SourcePriorityEntity(HealthDataType.SLEEP.name, "com.watch", 0),
                    SourcePriorityEntity(HealthDataType.SLEEP.name, "com.phone", 1),
                ),
            )
            // 60-minute sessions overlapping by 5 minutes: well under half of the shorter one.
            db.sleepDao().upsertSessions(
                listOf(session("a", "com.watch", 600, 60), session("b", "com.phone", 655, 60)),
            )

            resolver(db).resolve(setOf(day))

            assertNull(storedDuplicate(db, "b"))
            db.close()
        }

    @Test
    fun `given the same origin then nothing is a duplicate`() =
        runTest {
            val db = db()
            db.sourcePriorityDao().upsert(listOf(SourcePriorityEntity(HealthDataType.SLEEP.name, "com.watch", 0)))
            db.sleepDao().upsertSessions(
                listOf(session("a", "com.watch", 600, 60), session("b", "com.watch", 610, 60)),
            )

            resolver(db).resolve(setOf(day))

            assertNull(storedDuplicate(db, "b"))
            db.close()
        }

    @Test
    fun `given a priority flip then the flags follow the new order`() =
        runTest {
            val db = db()
            db.sourcePriorityDao().upsert(
                listOf(
                    SourcePriorityEntity(HealthDataType.SLEEP.name, "com.watch", 0),
                    SourcePriorityEntity(HealthDataType.SLEEP.name, "com.phone", 1),
                ),
            )
            db.sleepDao().upsertSessions(
                listOf(session("a", "com.watch", 600, 60), session("b", "com.phone", 610, 60)),
            )
            resolver(db).resolve(setOf(day))
            assertEquals("a", storedDuplicate(db, "b"))

            db.sourcePriorityDao().clear(HealthDataType.SLEEP.name)
            db.sourcePriorityDao().upsert(
                listOf(
                    SourcePriorityEntity(HealthDataType.SLEEP.name, "com.phone", 0),
                    SourcePriorityEntity(HealthDataType.SLEEP.name, "com.watch", 1),
                ),
            )
            resolver(db).resolve(setOf(day))

            assertEquals("b", storedDuplicate(db, "a"))
            assertNull(storedDuplicate(db, "b"))
            db.close()
        }

    @Test
    fun `given sessions spread over two days then both days are resolved in one call`() =
        runTest {
            val db = db()
            db.sourcePriorityDao().upsert(
                listOf(
                    SourcePriorityEntity(HealthDataType.SLEEP.name, "com.watch", 0),
                    SourcePriorityEntity(HealthDataType.SLEEP.name, "com.phone", 1),
                ),
            )
            val next = day.plusDays(1)
            val nextBase = 86_400_000L * next.toEpochDay()
            db.sleepDao().upsertSessions(
                listOf(
                    session("a", "com.watch", 600, 60),
                    session("b", "com.phone", 610, 60),
                    session("c", "com.watch", 600, 60).copy(
                        startEpochMs = nextBase + 600 * 60_000,
                        endEpochMs = nextBase + 660 * 60_000,
                        wakeDate = next,
                    ),
                    session("d", "com.phone", 610, 60).copy(
                        startEpochMs = nextBase + 610 * 60_000,
                        endEpochMs = nextBase + 670 * 60_000,
                        wakeDate = next,
                    ),
                ),
            )

            // One request covering only the first day still has to resolve the second: the resolver
            // expands to minus/plus one day so a session crossing midnight is not missed.
            resolver(db).resolve(setOf(day))

            assertEquals("a", storedDuplicate(db, "b"))
            assertEquals("c", storedDuplicate(db, "d"))
            db.close()
        }

    @Test
    fun `given no sessions then nothing is written`() =
        runTest {
            val db = db()

            resolver(db).resolve(setOf(day))

            assertEquals(0, db.sleepDao().countSessions())
            db.close()
        }
}
