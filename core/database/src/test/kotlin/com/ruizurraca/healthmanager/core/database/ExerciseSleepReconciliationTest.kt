package com.ruizurraca.healthmanager.core.database

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.database.entity.ExerciseSessionEntity
import com.ruizurraca.healthmanager.core.database.entity.SleepSessionEntity
import com.ruizurraca.healthmanager.core.database.model.EpochWindow
import com.ruizurraca.healthmanager.core.database.model.ExerciseChangePage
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
 * The same orphan rules for the last two types: a record inside the re-read window that the SDK did
 * not return is an orphan, and one outside it is never touched. The outside case is the dangerous
 * one — it was never re-read, so deleting it would erase history on every resync.
 */
@RunWith(RobolectricTestRunner::class)
class ExerciseSleepReconciliationTest {
    private fun db(): HealthDatabase =
        Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .build()

    private val inside = 1_766_000_000_000L
    private val windowStart = inside - 3_600_000L
    private val windowEnd = inside + 3_600_000L
    private val day = LocalDate.of(2026, 12, 16)

    private fun session(
        id: String,
        start: Long,
    ) = ExerciseSessionEntity(
        hcId = id,
        exerciseType = 0,
        title = null,
        notes = null,
        startEpochMs = start,
        startOffsetSeconds = 0,
        endEpochMs = start + 600_000L,
        endOffsetSeconds = 0,
        originPackage = "com.test",
        lastModifiedEpochMs = start,
        localDateStart = day,
        localDateEnd = day,
        duplicateOf = null,
    )

    private fun night(
        id: String,
        start: Long,
    ) = SleepSessionEntity(
        hcId = id,
        startEpochMs = start,
        startOffsetSeconds = 0,
        endEpochMs = start + 600_000L,
        endOffsetSeconds = 0,
        title = null,
        originPackage = "com.test",
        lastModifiedEpochMs = start,
        wakeDate = day,
        duplicateOf = null,
    )

    private fun exerciseApplier(db: HealthDatabase) =
        ExerciseChangeApplier(
            transactionRunner = RoomTransactionRunner(db),
            exerciseDao = db.exerciseDao(),
            dirtyDayDao = db.dirtyDayDao(),
            syncStateDao = db.syncStateDao(),
            nowEpochMs = { 0L },
        )

    private fun sleepApplier(db: HealthDatabase) =
        SleepChangeApplier(
            transactionRunner = RoomTransactionRunner(db),
            sleepDao = db.sleepDao(),
            dirtyDayDao = db.dirtyDayDao(),
            syncStateDao = db.syncStateDao(),
            nowEpochMs = { 0L },
        )

    @Test
    fun `given an exercise session inside the window and unseen then it is deleted`() =
        runTest {
            val db = db()
            db.exerciseDao().upsertSessions(
                listOf(session("inside", inside), session("far", inside - 90L * 86_400_000L)),
            )

            exerciseApplier(db).apply(
                ExerciseChangePage(
                    upserts = emptyList(),
                    deletedIds = emptyList(),
                    nextToken = "t",
                    tokenObtainedAtEpochMs = 0,
                    tokenRecordClasses = setOf("EXERCISE"),
                    reconciliationWindow = EpochWindow(windowStart, windowEnd),
                    seenIds = emptySet(),
                ),
                type = HealthDataType.EXERCISE,
            )

            val alive =
                db
                    .exerciseDao()
                    .observeSessions(LocalDate.of(2000, 1, 1), LocalDate.of(2030, 1, 1))
                    .first()
                    .map { it.hcId }
                    .toSet()
            assertTrue("inside" !in alive, "orphan inside the window must be removed")
            assertTrue("far" in alive, "a session outside the window must survive")
            db.close()
        }

    @Test
    fun `given a sleep session inside the window and unseen then it is deleted`() =
        runTest {
            val db = db()
            db.sleepDao().upsertSessions(listOf(night("inside", inside), night("far", inside - 90L * 86_400_000L)))

            sleepApplier(db).apply(
                SleepChangePage(
                    upserts = emptyList(),
                    stages = emptyMap(),
                    deletedIds = emptyList(),
                    nextToken = "t",
                    tokenObtainedAtEpochMs = 0,
                    tokenRecordClasses = setOf("SLEEP"),
                    reconciliationWindow = EpochWindow(windowStart, windowEnd),
                    seenIds = emptySet(),
                ),
                type = HealthDataType.SLEEP,
            )

            val alive =
                db
                    .sleepDao()
                    .observeSessionsWithStages(LocalDate.of(2000, 1, 1), LocalDate.of(2030, 1, 1))
                    .first()
                    .map { it.session.hcId }
                    .toSet()
            assertTrue("inside" !in alive, "orphan inside the window must be removed")
            assertTrue("far" in alive, "a night outside the window must survive")
            db.close()
        }

    @Test
    fun `given no window then exercise and sleep reconcile nothing`() =
        runTest {
            val db = db()
            db.exerciseDao().upsertSessions(listOf(session("inside", inside)))
            db.sleepDao().upsertSessions(listOf(night("inside", inside)))

            exerciseApplier(db).apply(
                ExerciseChangePage(emptyList(), emptyList(), "t", 0, setOf("EXERCISE")),
                type = HealthDataType.EXERCISE,
            )
            sleepApplier(db).apply(
                SleepChangePage(emptyList(), emptyMap(), emptyList(), "t", 0, setOf("SLEEP")),
                type = HealthDataType.SLEEP,
            )

            // A normal page must not delete anything it was not explicitly told to.
            assertTrue(
                "inside" in
                    db
                        .exerciseDao()
                        .observeSessions(day, day)
                        .first()
                        .map { it.hcId },
            )
            assertTrue(
                "inside" in
                    db
                        .sleepDao()
                        .observeSessionsWithStages(day, day)
                        .first()
                        .map { it.session.hcId },
            )
            db.close()
        }
}
