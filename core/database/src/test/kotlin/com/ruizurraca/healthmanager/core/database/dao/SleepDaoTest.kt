package com.ruizurraca.healthmanager.core.database.dao

import com.ruizurraca.healthmanager.core.database.TestDb
import com.ruizurraca.healthmanager.core.database.entity.SleepSessionEntity
import com.ruizurraca.healthmanager.core.database.entity.SleepStageEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SleepDaoTest : TestDb() {
    private val wakeDate = LocalDate.of(2026, 12, 15)

    private fun session(
        id: String,
        duplicateOf: String? = null,
    ) = SleepSessionEntity(
        hcId = id,
        startEpochMs = 1_000,
        startOffsetSeconds = 0,
        endEpochMs = 2_000,
        endOffsetSeconds = 0,
        title = null,
        originPackage = "com.test.watch",
        lastModifiedEpochMs = 5,
        wakeDate = wakeDate,
        duplicateOf = duplicateOf,
    )

    private fun stage(
        sessionId: String,
        type: String = "DEEP",
    ) = SleepStageEntity(sessionId, 1_000, 1_500, type)

    @Test
    fun `given a session with stages then the relation returns them`() =
        runTest {
            val db = openDatabase()
            db.sleepDao().upsertSessions(listOf(session("a")))
            db.sleepDao().insertStages(listOf(stage("a")))

            val row =
                db
                    .sleepDao()
                    .observeSessionsWithStages(wakeDate, wakeDate)
                    .first()
                    .single()

            assertEquals(1, row.stages.size)
            assertEquals("DEEP", row.stages.single().stageType)
            db.close()
        }

    @Test
    fun `given a session deleted then its stages cascade away`() =
        runTest {
            val db = openDatabase()
            db.sleepDao().upsertSessions(listOf(session("a")))
            db.sleepDao().insertStages(listOf(stage("a")))

            db.sleepDao().deleteByIds(listOf("a"))

            db.sleepDao().upsertSessions(listOf(session("b")))
            db.sleepDao().insertStages(listOf(stage("b")))
            assertEquals(
                1,
                db
                    .sleepDao()
                    .observeSessionsWithStages(wakeDate, wakeDate)
                    .first()
                    .size,
            )
            db.close()
        }

    @Test
    fun `given stages replaced then only the new block remains`() =
        runTest {
            val db = openDatabase()
            db.sleepDao().upsertSessions(listOf(session("a")))
            db.sleepDao().insertStages(listOf(stage("a", "DEEP")))

            db.sleepDao().deleteStages("a")
            db.sleepDao().insertStages(listOf(stage("a", "REM")))

            val row =
                db
                    .sleepDao()
                    .observeSessionsWithStages(wakeDate, wakeDate)
                    .first()
                    .single()
            assertEquals(listOf("REM"), row.stages.map { it.stageType })
            db.close()
        }

    @Test
    fun `given a duplicate session then it is hidden from the relation query`() =
        runTest {
            val db = openDatabase()
            db.sleepDao().upsertSessions(listOf(session("winner"), session("dup", duplicateOf = "winner")))

            val rows = db.sleepDao().observeSessionsWithStages(wakeDate, wakeDate).first()

            assertEquals(listOf("winner"), rows.map { it.session.hcId })
            db.close()
        }

    @Test
    fun `given a stage for a missing session then the foreign key rejects it`() =
        runTest {
            val db = openDatabase()

            val failure = runCatching { db.sleepDao().insertStages(listOf(stage("missing"))) }

            assertTrue(failure.isFailure)
            db.close()
        }

    @Test
    fun `given a version query then the wake date is exposed as both bounds`() =
        runTest {
            val db = openDatabase()
            db.sleepDao().upsertSessions(listOf(session("a")))

            val version = db.sleepDao().findVersions(listOf("a")).single()

            assertEquals(wakeDate, version.localDateStart)
            db.close()
        }
}
