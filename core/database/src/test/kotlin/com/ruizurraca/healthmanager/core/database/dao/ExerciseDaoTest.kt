package com.ruizurraca.healthmanager.core.database.dao

import com.ruizurraca.healthmanager.core.database.TestDb
import com.ruizurraca.healthmanager.core.database.entity.ExerciseSessionEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class ExerciseDaoTest : TestDb() {
    private val day = LocalDate.of(2026, 12, 15)

    private fun session(
        id: String,
        duplicateOf: String? = null,
        type: Int = 0,
    ) = ExerciseSessionEntity(
        hcId = id,
        exerciseType = type,
        title = null,
        notes = null,
        startEpochMs = 1_000,
        startOffsetSeconds = 0,
        endEpochMs = 2_000,
        endOffsetSeconds = 0,
        originPackage = "com.test.watch",
        lastModifiedEpochMs = 5,
        localDateStart = day,
        localDateEnd = day,
        duplicateOf = duplicateOf,
    )

    @Test
    fun `given duplicates flagged then only non duplicates are observed`() =
        runTest {
            val db = openDatabase()
            db.exerciseDao().upsertSessions(listOf(session("winner"), session("dup", duplicateOf = "winner")))

            val sessions = db.exerciseDao().observeSessions(day, day).first()

            assertEquals(listOf("winner"), sessions.map { it.hcId })
            db.close()
        }

    @Test
    fun `given a record on a date then it is a dedup candidate`() =
        runTest {
            val db = openDatabase()
            db.exerciseDao().upsertSessions(listOf(session("a")))

            val candidates = db.exerciseDao().candidatesForDates(listOf(day))

            assertEquals(listOf("a"), candidates.map { it.hcId })
            db.close()
        }

    @Test
    fun `given a duplicate when clearing then it becomes visible again`() =
        runTest {
            val db = openDatabase()
            db.exerciseDao().upsertSessions(listOf(session("winner"), session("dup", duplicateOf = "winner")))

            db.exerciseDao().clearDuplicates(listOf("winner", "dup"))

            assertEquals(
                2,
                db
                    .exerciseDao()
                    .observeSessions(day, day)
                    .first()
                    .size,
            )
            db.close()
        }

    @Test
    fun `given versions then dates and versions are exposed`() =
        runTest {
            val db = openDatabase()
            db.exerciseDao().upsertSessions(listOf(session("a")))

            assertEquals(
                5,
                db
                    .exerciseDao()
                    .findVersions(listOf("a"))
                    .single()
                    .lastModifiedEpochMs,
            )
            assertEquals(1, db.exerciseDao().findDates(listOf("a")).size)
            db.close()
        }
}
