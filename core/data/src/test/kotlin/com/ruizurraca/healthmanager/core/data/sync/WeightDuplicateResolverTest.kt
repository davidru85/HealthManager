package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.ruizurraca.healthmanager.core.data.sync.weight.WeightDuplicateResolver
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.RoomTransactionRunner
import com.ruizurraca.healthmanager.core.database.entity.SourcePriorityEntity
import com.ruizurraca.healthmanager.core.database.entity.WeightRecordEntity
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.time.LocalDate

/**
 * The duplicate rules that need the database: the candidate set spans adjacent days, and a stale
 * flag must disappear when its winner changes.
 */
@RunWith(RobolectricTestRunner::class)
class WeightDuplicateResolverTest {
    private val day = LocalDate.of(2026, 12, 14)

    private fun db(): HealthDatabase =
        androidx.room3.Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(androidx.sqlite.driver.AndroidSQLiteDriver())
            .allowMainThreadQueries()
            .build()

    private fun record(
        id: String,
        origin: String,
        at: Instant,
        day: LocalDate = this.day,
    ) = WeightRecordEntity(
        hcId = id,
        timeEpochMs = at.toEpochMilli(),
        zoneOffsetSeconds = 0,
        weightKg = 70.0,
        originPackage = origin,
        lastModifiedEpochMs = 1_000L,
        localDate = day,
        duplicateOf = null,
    )

    private fun resolver(db: HealthDatabase) =
        WeightDuplicateResolver(db.weightDao(), db.sourcePriorityDao(), RoomTransactionRunner(db))

    private suspend fun flags(db: HealthDatabase): Map<String, String?> =
        db.weightDao().recordsBetween(day.minusDays(2), day.plusDays(2)).associate { it.hcId to it.duplicateOf }

    @Test
    fun `given two origins exactly ten minutes apart then the lower priority is a duplicate`() =
        runTest {
            val db = db()
            db.sourcePriorityDao().upsert(
                listOf(
                    SourcePriorityEntity(HealthDataType.WEIGHT.name, "com.best", 0),
                    SourcePriorityEntity(HealthDataType.WEIGHT.name, "com.worse", 1),
                ),
            )
            val base = Instant.parse("2026-12-14T10:00:00Z")
            db.weightDao().upsertRecords(
                listOf(record("a", "com.best", base), record("b", "com.worse", base.plusSeconds(600))),
            )

            resolver(db).resolve(setOf(day))

            assertThat(flags(db)["a"]).isNull()
            assertThat(flags(db)["b"]).isEqualTo("a")
            db.close()
        }

    @Test
    fun `given ten minutes and one second then both are kept`() =
        runTest {
            val db = db()
            db.sourcePriorityDao().upsert(
                listOf(
                    SourcePriorityEntity(HealthDataType.WEIGHT.name, "com.best", 0),
                    SourcePriorityEntity(HealthDataType.WEIGHT.name, "com.worse", 1),
                ),
            )
            val base = Instant.parse("2026-12-14T10:00:00Z")
            db.weightDao().upsertRecords(
                listOf(record("a", "com.best", base), record("b", "com.worse", base.plusSeconds(601))),
            )

            resolver(db).resolve(setOf(day))

            assertThat(flags(db)["b"]).isNull()
            db.close()
        }

    @Test
    fun `given a flagged duplicate 60 days ago when today is resolved then it stays flagged`() =
        runTest {
            val db = db()
            db.sourcePriorityDao().upsert(
                listOf(
                    SourcePriorityEntity(HealthDataType.WEIGHT.name, "com.best", 0),
                    SourcePriorityEntity(HealthDataType.WEIGHT.name, "com.worse", 1),
                ),
            )
            val old = LocalDate.of(2026, 10, 15)
            val oldBase = Instant.parse("2026-10-15T09:00:00Z")
            db.weightDao().upsertRecords(
                listOf(
                    record("old-winner", "com.best", oldBase, old),
                    record("old-dup", "com.worse", oldBase.plusSeconds(60), old),
                ),
            )
            db.weightDao().markDuplicate("old-dup", "old-winner")
            val base = Instant.parse("2026-12-14T10:00:00Z")
            db.weightDao().upsertRecords(
                listOf(record("today", "com.best", base, day)),
            )

            // Only today is resolved; the old pair is outside the candidate window.
            resolver(db).resolve(setOf(day))

            // Clearing every flag in the database used to erase this one and the old pair reappeared.
            val storedOld = db.weightDao().recordsBetween(old, old).associate { it.hcId to it.duplicateOf }
            assertThat(storedOld["old-dup"]).isEqualTo("old-winner")
            db.close()
        }

    @Test
    fun `given a pair across midnight then the adjacent-day window still sees it`() =
        runTest {
            val db = db()
            db.sourcePriorityDao().upsert(
                listOf(SourcePriorityEntity(HealthDataType.WEIGHT.name, "com.best", 0)),
            )
            val lateNight = Instant.parse("2026-12-14T23:55:00Z")
            val justAfter = Instant.parse("2026-12-15T00:03:00Z")
            db.weightDao().upsertRecords(
                listOf(
                    record("a", "com.best", lateNight, day),
                    record("b", "com.other", justAfter, LocalDate.of(2026, 12, 15)),
                ),
            )

            // Only the 14th is requested; the resolver must widen by one day on each side.
            resolver(db).resolve(setOf(day))

            assertThat(flags(db)["b"]).isEqualTo("a")
            db.close()
        }

    @Test
    fun `given the same origin then nothing is flagged`() =
        runTest {
            val db = db()
            db.sourcePriorityDao().upsert(listOf(SourcePriorityEntity(HealthDataType.WEIGHT.name, "com.same", 0)))
            val base = Instant.parse("2026-12-14T10:00:00Z")
            db.weightDao().upsertRecords(
                listOf(record("a", "com.same", base), record("b", "com.same", base.plusSeconds(60))),
            )

            resolver(db).resolve(setOf(day))

            assertThat(flags(db)["b"]).isNull()
            db.close()
        }

    @Test
    fun `given a priority flip then the flags follow the new order`() =
        runTest {
            val db = db()
            db.sourcePriorityDao().upsert(
                listOf(
                    SourcePriorityEntity(HealthDataType.WEIGHT.name, "com.best", 0),
                    SourcePriorityEntity(HealthDataType.WEIGHT.name, "com.worse", 1),
                ),
            )
            val base = Instant.parse("2026-12-14T10:00:00Z")
            db.weightDao().upsertRecords(
                listOf(record("a", "com.best", base), record("b", "com.worse", base.plusSeconds(60))),
            )
            resolver(db).resolve(setOf(day))
            assertThat(flags(db)["b"]).isEqualTo("a")

            db.sourcePriorityDao().clear(HealthDataType.WEIGHT.name)
            db.sourcePriorityDao().upsert(
                listOf(
                    SourcePriorityEntity(HealthDataType.WEIGHT.name, "com.worse", 0),
                    SourcePriorityEntity(HealthDataType.WEIGHT.name, "com.best", 1),
                ),
            )
            resolver(db).resolve(setOf(day))

            // The old flag must be gone, not merely overwritten for one side.
            assertThat(flags(db)["a"]).isEqualTo("b")
            assertThat(flags(db)["b"]).isNull()
            db.close()
        }

    @Test
    fun `given a deletion frees the winner then the other row is promoted`() =
        runTest {
            val db = db()
            db.sourcePriorityDao().upsert(
                listOf(
                    SourcePriorityEntity(HealthDataType.WEIGHT.name, "com.best", 0),
                    SourcePriorityEntity(HealthDataType.WEIGHT.name, "com.worse", 1),
                ),
            )
            val base = Instant.parse("2026-12-14T10:00:00Z")
            db.weightDao().upsertRecords(
                listOf(record("a", "com.best", base), record("b", "com.worse", base.plusSeconds(60))),
            )
            resolver(db).resolve(setOf(day))
            assertThat(flags(db)["b"]).isEqualTo("a")

            db.weightDao().deleteByIds(listOf("a"))
            resolver(db).resolve(setOf(day))

            assertThat(flags(db)["b"]).isNull()
            db.close()
        }
}
