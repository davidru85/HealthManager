package com.ruizurraca.healthmanager.core.database

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.database.entity.SleepSessionEntity
import com.ruizurraca.healthmanager.core.database.entity.SleepStageEntity
import com.ruizurraca.healthmanager.core.database.model.SleepChangePage
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import kotlin.test.assertEquals

/** Stages are the unit Health Connect reports, so a shorter list must shorten the stored block. */
@RunWith(RobolectricTestRunner::class)
class SleepChangeApplierTest {
    private val wakeDate = LocalDate.of(2026, 12, 14)

    private fun db() =
        Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .allowMainThreadQueries()
            .build()

    private fun applier(db: HealthDatabase) =
        SleepChangeApplier(
            transactionRunner = RoomTransactionRunner(db),
            sleepDao = db.sleepDao(),
            dirtyDayDao = db.dirtyDayDao(),
            syncStateDao = db.syncStateDao(),
            nowEpochMs = { 1_000L },
        )

    private fun session(
        id: String,
        lastModified: Long = 100L,
    ) = SleepSessionEntity(
        hcId = id,
        startEpochMs = 1_000L,
        startOffsetSeconds = 0,
        endEpochMs = 28_000L,
        endOffsetSeconds = 0,
        title = null,
        originPackage = "com.test",
        lastModifiedEpochMs = lastModified,
        wakeDate = wakeDate,
        duplicateOf = null,
    )

    private fun stage(
        id: String,
        at: Long,
        type: String,
    ) = SleepStageEntity(sessionHcId = id, startEpochMs = at, endEpochMs = at + 500, stageType = type)

    private fun page(
        sessions: List<SleepSessionEntity> = emptyList(),
        stages: Map<String, List<SleepStageEntity>> = emptyMap(),
        deleted: List<String> = emptyList(),
    ) = SleepChangePage(
        upserts = sessions,
        stages = stages,
        deletedIds = deleted,
        nextToken = null,
        tokenObtainedAtEpochMs = null,
    )

    @Test
    fun `given a session with stages then the block is stored`() =
        runTest {
            val db = db()
            applier(db).apply(page(listOf(session("s1")), mapOf("s1" to listOf(stage("s1", 1_000L, "DEEP")))))

            assertEquals(1, db.sleepDao().countSessions())
            assertEquals(1, db.sleepDao().stages("s1").size)
            db.close()
        }

    @Test
    fun `given fewer stages on a later page then the stored block shrinks`() =
        runTest {
            val db = db()
            val applier = applier(db)
            applier.apply(
                page(
                    listOf(session("s1", lastModified = 100L)),
                    mapOf("s1" to listOf(stage("s1", 1_000L, "DEEP"), stage("s1", 2_000L, "LIGHT"))),
                ),
            )
            applier.apply(
                page(
                    listOf(session("s1", lastModified = 200L)),
                    mapOf("s1" to listOf(stage("s1", 1_000L, "DEEP"))),
                ),
            )

            assertEquals(1, db.sleepDao().stages("s1").size)
            db.close()
        }

    @Test
    fun `given no stages then the old block is gone`() =
        runTest {
            val db = db()
            val applier = applier(db)
            applier.apply(page(listOf(session("s1", 100L)), mapOf("s1" to listOf(stage("s1", 1_000L, "REM")))))
            applier.apply(page(listOf(session("s1", 200L)), mapOf("s1" to emptyList())))

            assertEquals(0, db.sleepDao().stages("s1").size)
            db.close()
        }

    @Test
    fun `given stages then their stored order is by start time`() =
        runTest {
            val db = db()
            applier(db).apply(
                page(
                    listOf(session("s1")),
                    mapOf("s1" to listOf(stage("s1", 3_000L, "LIGHT"), stage("s1", 1_000L, "DEEP"))),
                ),
            )

            assertEquals(listOf(1_000L, 3_000L), db.sleepDao().stages("s1").map { it.startEpochMs })
            db.close()
        }

    @Test
    fun `given a session then its wake date is dirty`() =
        runTest {
            val db = db()
            applier(db).apply(page(listOf(session("s1"))))

            assertEquals(listOf(wakeDate), db.dirtyDayDao().pending(HealthDataType.SLEEP))
            db.close()
        }

    @Test
    fun `given a deletion then the stages cascade instead of being orphaned`() =
        runTest {
            val db = db()
            val applier = applier(db)
            applier.apply(page(listOf(session("s1")), mapOf("s1" to listOf(stage("s1", 1_000L, "DEEP")))))
            applier.apply(page(deleted = listOf("s1")))

            assertEquals(0, db.sleepDao().countSessions())
            assertEquals(0, db.sleepDao().stages("s1").size)
            db.close()
        }
}
