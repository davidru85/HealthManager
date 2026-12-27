package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.ruizurraca.healthmanager.core.data.sync.exercise.ExerciseDuplicateResolver
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.RoomTransactionRunner
import com.ruizurraca.healthmanager.core.database.entity.ExerciseSessionEntity
import com.ruizurraca.healthmanager.core.database.entity.SourcePriorityEntity
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

/** Only an overlap of at least half, between different origins, marks a session as duplicate. */
@RunWith(RobolectricTestRunner::class)
class ExerciseDuplicateResolverTest {
    private val day = LocalDate.of(2026, 12, 14)
    private val base = 86_400_000L * day.toEpochDay()

    private fun db(): HealthDatabase =
        androidx.room3.Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(androidx.sqlite.driver.AndroidSQLiteDriver())
            .allowMainThreadQueries()
            .build()

    private fun session(
        id: String,
        origin: String,
        startMinutes: Long,
        durationMinutes: Long,
    ) = ExerciseSessionEntity(
        hcId = id,
        exerciseType = 0,
        title = null,
        notes = null,
        startEpochMs = base + startMinutes * 60_000,
        startOffsetSeconds = 0,
        endEpochMs = base + (startMinutes + durationMinutes) * 60_000,
        endOffsetSeconds = 0,
        originPackage = origin,
        lastModifiedEpochMs = 1_000L,
        localDateStart = day,
        localDateEnd = day,
        duplicateOf = null,
    )

    private fun resolver(db: HealthDatabase) =
        ExerciseDuplicateResolver(db.exerciseDao(), db.sourcePriorityDao(), RoomTransactionRunner(db))

    @Test
    fun `given two overlapping sessions from different origins then the lower priority is a duplicate`() =
        runTest {
            val db = db()
            db.sourcePriorityDao().upsert(
                listOf(
                    SourcePriorityEntity(HealthDataType.EXERCISE.name, "com.watch", 0),
                    SourcePriorityEntity(HealthDataType.EXERCISE.name, "com.phone", 1),
                ),
            )
            db.exerciseDao().upsertSessions(
                listOf(session("a", "com.watch", 600, 60), session("b", "com.phone", 610, 60)),
            )

            resolver(db).resolve(setOf(day))

            assertThat(db.exerciseDao().duplicateOf("b")).isEqualTo("a")
            assertThat(db.exerciseDao().duplicateOf("a")).isNull()
            db.close()
        }

    @Test
    fun `given a small overlap then both are kept`() =
        runTest {
            val db = db()
            db.sourcePriorityDao().upsert(
                listOf(
                    SourcePriorityEntity(HealthDataType.EXERCISE.name, "com.watch", 0),
                    SourcePriorityEntity(HealthDataType.EXERCISE.name, "com.phone", 1),
                ),
            )
            // 60-minute sessions overlapping by 5 minutes: well under half.
            db.exerciseDao().upsertSessions(
                listOf(session("a", "com.watch", 600, 60), session("b", "com.phone", 655, 60)),
            )

            resolver(db).resolve(setOf(day))

            assertThat(db.exerciseDao().duplicateOf("b")).isNull()
            db.close()
        }

    @Test
    fun `given the same origin then nothing is a duplicate`() =
        runTest {
            val db = db()
            db.sourcePriorityDao().upsert(listOf(SourcePriorityEntity(HealthDataType.EXERCISE.name, "com.watch", 0)))
            db.exerciseDao().upsertSessions(
                listOf(session("a", "com.watch", 600, 60), session("b", "com.watch", 610, 60)),
            )

            resolver(db).resolve(setOf(day))

            assertThat(db.exerciseDao().duplicateOf("b")).isNull()
            db.close()
        }

    @Test
    fun `given a priority flip then the flags follow the new order`() =
        runTest {
            val db = db()
            db.sourcePriorityDao().upsert(
                listOf(
                    SourcePriorityEntity(HealthDataType.EXERCISE.name, "com.watch", 0),
                    SourcePriorityEntity(HealthDataType.EXERCISE.name, "com.phone", 1),
                ),
            )
            db.exerciseDao().upsertSessions(
                listOf(session("a", "com.watch", 600, 60), session("b", "com.phone", 610, 60)),
            )
            resolver(db).resolve(setOf(day))
            assertThat(db.exerciseDao().duplicateOf("b")).isEqualTo("a")

            db.sourcePriorityDao().clear(HealthDataType.EXERCISE.name)
            db.sourcePriorityDao().upsert(
                listOf(
                    SourcePriorityEntity(HealthDataType.EXERCISE.name, "com.phone", 0),
                    SourcePriorityEntity(HealthDataType.EXERCISE.name, "com.watch", 1),
                ),
            )
            resolver(db).resolve(setOf(day))

            assertThat(db.exerciseDao().duplicateOf("a")).isEqualTo("b")
            assertThat(db.exerciseDao().duplicateOf("b")).isNull()
            db.close()
        }

    @Test
    fun `given overlapping sessions of different types from different origins then both are kept`() =
        runTest {
            val db = db()
            db.sourcePriorityDao().upsert(
                listOf(
                    SourcePriorityEntity(HealthDataType.EXERCISE.name, "com.watch", 0),
                    SourcePriorityEntity(HealthDataType.EXERCISE.name, "com.phone", 1),
                ),
            )
            db.exerciseDao().upsertSessions(
                listOf(
                    session("a", "com.watch", 600, 60).copy(exerciseType = 56),
                    session("b", "com.phone", 610, 60).copy(exerciseType = 8),
                ),
            )

            resolver(db).resolve(setOf(day))

            assertThat(db.exerciseDao().duplicateOf("b")).isNull()
            db.close()
        }
}
