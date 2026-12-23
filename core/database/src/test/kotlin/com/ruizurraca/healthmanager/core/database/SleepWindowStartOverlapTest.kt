package com.ruizurraca.healthmanager.core.database

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.database.entity.SleepSessionEntity
import com.ruizurraca.healthmanager.core.database.model.EpochWindow
import com.ruizurraca.healthmanager.core.database.model.SleepChangePage
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * QA-017: the resync re-reads `[start, end)` and deletes every stored record inside that window the
 * SDK did not return. The window query selects by **overlap**, so a night that *began* before
 * `windowStart` and *ends* inside it is a candidate — yet the platform's `TimeRangeFilter.between`
 * is specified for records inside the range, not for intervals that merely start outside it.
 *
 * Whichever way the provider answers, the applier must not delete a record that reaches back beyond
 * the window: that night was never part of the re-read, and the definition forbids inferring orphans
 * from anything but "inside that exact epoch window".
 */
@RunWith(RobolectricTestRunner::class)
class SleepWindowStartOverlapTest {
    private fun db(): HealthDatabase =
        Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .build()

    private val windowStart = 1_766_000_000_000L
    private val windowEnd = windowStart + 86_400_000L
    private val day = LocalDate.of(2026, 12, 16)

    /** A night that starts two hours before the window and ends inside it. */
    private fun nightBeforeTheWindow(id: String) =
        SleepSessionEntity(
            hcId = id,
            startEpochMs = windowStart - 7_200_000L,
            startOffsetSeconds = 0,
            endEpochMs = windowStart + 3_600_000L,
            endOffsetSeconds = 0,
            title = null,
            originPackage = "com.test",
            lastModifiedEpochMs = windowStart - 7_200_000L,
            wakeDate = day,
            duplicateOf = null,
        )

    private fun applier(db: HealthDatabase) =
        SleepChangeApplier(
            transactionRunner = RoomTransactionRunner(db),
            sleepDao = db.sleepDao(),
            dirtyDayDao = db.dirtyDayDao(),
            syncStateDao = db.syncStateDao(),
            nowEpochMs = { 0L },
        )

    private fun page(seen: Set<String>) =
        SleepChangePage(
            upserts = emptyList(),
            stages = emptyMap(),
            deletedIds = emptyList(),
            nextToken = "t",
            tokenObtainedAtEpochMs = 0,
            tokenRecordClasses = setOf("SLEEP"),
            reconciliationWindow = EpochWindow(windowStart, windowEnd),
            seenIds = seen,
        )

    @Test
    fun `given a night starting before the window when unseen then it is not deleted`() =
        runTest {
            val db = db()
            db.sleepDao().upsertSessions(listOf(nightBeforeTheWindow("started-before")))

            applier(db).apply(page(seen = emptySet()), type = HealthDataType.SLEEP)

            val alive =
                db
                    .sleepDao()
                    .observeSessionsWithStages(LocalDate.of(2000, 1, 1), LocalDate.of(2030, 1, 1))
                    .first()
                    .map { it.session.hcId }
                    .toSet()
            assertTrue(
                "started-before" in alive,
                "a night that began before the window was never re-read, so it cannot be an orphan",
            )
            db.close()
        }

    @Test
    fun `given a night wholly inside the window when unseen then it is deleted`() =
        runTest {
            val db = db()
            val inside =
                nightBeforeTheWindow("inside").copy(
                    hcId = "inside",
                    startEpochMs = windowStart + 3_600_000L,
                    endEpochMs = windowStart + 7_200_000L,
                    lastModifiedEpochMs = windowStart + 3_600_000L,
                )
            db.sleepDao().upsertSessions(listOf(inside))

            applier(db).apply(page(seen = emptySet()), type = HealthDataType.SLEEP)

            val alive =
                db
                    .sleepDao()
                    .observeSessionsWithStages(LocalDate.of(2000, 1, 1), LocalDate.of(2030, 1, 1))
                    .first()
                    .map { it.session.hcId }
                    .toSet()
            assertTrue("inside" !in alive, "a night wholly inside the window and unseen is an orphan")
            db.close()
        }
}
