package com.ruizurraca.healthmanager.core.database

import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.database.dao.DirtyDayDao
import com.ruizurraca.healthmanager.core.database.dao.StepsDao
import com.ruizurraca.healthmanager.core.database.dao.SyncStateDao
import com.ruizurraca.healthmanager.core.database.entity.StepsRecordEntity
import com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity
import com.ruizurraca.healthmanager.core.database.model.CursorUpdate
import com.ruizurraca.healthmanager.core.database.model.EpochWindow
import com.ruizurraca.healthmanager.core.database.model.StepsChangePage
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

@RunWith(RobolectricTestRunner::class)
class StepsChangeApplierTest {
    private val day12 = LocalDate.of(2026, 12, 12)
    private val day13 = LocalDate.of(2026, 12, 13)
    private val now = 1_000L

    private fun db(): HealthDatabase =
        androidx.room3.Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .build()

    private fun applier(
        db: HealthDatabase,
        syncStateDao: SyncStateDao = db.syncStateDao(),
    ) = StepsChangeApplier(
        transactionRunner = RoomTransactionRunner(db),
        stepsDao = db.stepsDao(),
        dirtyDayDao = db.dirtyDayDao(),
        syncStateDao = syncStateDao,
        nowEpochMs = { now },
    )

    private fun record(
        id: String = "a",
        count: Long = 10,
        lastModified: Long = 5,
        startDay: LocalDate = day13,
        endDay: LocalDate = day13,
    ) = StepsRecordEntity(
        hcId = id,
        startEpochMs = 100,
        startOffsetSeconds = 0,
        endEpochMs = 200,
        endOffsetSeconds = 0,
        count = count,
        originPackage = "com.test.watch",
        lastModifiedEpochMs = lastModified,
        localDateStart = startDay,
        localDateEnd = endDay,
    )

    private fun page(
        upserts: List<StepsRecordEntity> = emptyList(),
        deletedIds: List<String> = emptyList(),
        token: String? = null,
        window: EpochWindow? = null,
        seenIds: Set<String> = emptySet(),
    ) = StepsChangePage(
        upserts = upserts,
        deletedIds = deletedIds,
        nextToken = token,
        tokenObtainedAtEpochMs = token?.let { 42L },
        tokenRecordClasses = if (token == null) emptySet() else setOf("StepsRecord"),
        reconciliationWindow = window,
        seenIds = seenIds,
    )

    @Test
    fun `given a new record when applying then it is stored its day is dirty and the token is saved`() =
        runTest {
            val db = db()

            val result = applier(db).apply(page(upserts = listOf(record()), token = "t1"))

            assertEquals(1, result.written)
            assertEquals(1, db.stepsDao().countRecords())
            assertEquals(listOf(day13), db.dirtyDayDao().pending(HealthDataType.STEPS))
            assertEquals("t1", db.syncStateDao().get(HealthDataType.STEPS)?.changesToken)
            db.close()
        }

    @Test
    fun `given the same page applied twice then the database state is identical`() =
        runTest {
            val db = db()
            val applier = applier(db)
            val page = page(upserts = listOf(record()), deletedIds = emptyList(), token = "t1")

            applier.apply(page)
            val first = snapshot(db)
            applier.apply(page)

            assertEquals(first, snapshot(db))
            db.close()
        }

    @Test
    fun `given a stored record and an older incoming version then it is ignored and no day becomes dirty`() =
        runTest {
            val db = db()
            val applier = applier(db)
            applier.apply(page(upserts = listOf(record(lastModified = 10))))
            db.dirtyDayDao().clear(HealthDataType.STEPS)

            val result = applier.apply(page(upserts = listOf(record(lastModified = 9, count = 99))))

            assertEquals(1, result.skippedStale)
            assertEquals(emptyList(), db.dirtyDayDao().pending(HealthDataType.STEPS))
            db.close()
        }

    @Test
    fun `given an incoming version with the same last modified then it is written`() =
        runTest {
            val db = db()
            val applier = applier(db)
            applier.apply(page(upserts = listOf(record(lastModified = 10, count = 10))))

            val result = applier.apply(page(upserts = listOf(record(lastModified = 10, count = 20))))

            assertEquals(1, result.written)
            db.close()
        }

    @Test
    fun `given a record moved from day 12 to day 13 when applying then both days are dirty`() =
        runTest {
            val db = db()
            val applier = applier(db)
            applier.apply(page(upserts = listOf(record(lastModified = 5, startDay = day12, endDay = day12))))
            db.dirtyDayDao().clear(HealthDataType.STEPS)

            applier.apply(page(upserts = listOf(record(lastModified = 6, startDay = day13, endDay = day13))))

            assertEquals(listOf(day12, day13), db.dirtyDayDao().pending(HealthDataType.STEPS))
            db.close()
        }

    @Test
    fun `given a deleted id when applying then the record is gone and its day is dirty`() =
        runTest {
            val db = db()
            val applier = applier(db)
            applier.apply(page(upserts = listOf(record())))
            db.dirtyDayDao().clear(HealthDataType.STEPS)

            applier.apply(page(deletedIds = listOf("a")))

            assertEquals(0, db.stepsDao().countRecords())
            assertEquals(listOf(day13), db.dirtyDayDao().pending(HealthDataType.STEPS))
            db.close()
        }

    @Test
    fun `given a record crossing midnight when deleted then both days are dirty`() =
        runTest {
            val db = db()
            val applier = applier(db)
            applier.apply(page(upserts = listOf(record(startDay = day12, endDay = day13))))
            db.dirtyDayDao().clear(HealthDataType.STEPS)

            applier.apply(page(deletedIds = listOf("a")))

            assertEquals(listOf(day12, day13), db.dirtyDayDao().pending(HealthDataType.STEPS))
            db.close()
        }

    @Test
    fun `given a deleted id that does not exist then nothing happens`() =
        runTest {
            val db = db()

            val result = applier(db).apply(page(deletedIds = listOf("missing")))

            assertEquals(0, result.deleted)
            assertEquals(emptyList(), db.dirtyDayDao().pending(HealthDataType.STEPS))
            db.close()
        }

    @Test
    fun `given duplicate ids inside one page then the newest version wins`() =
        runTest {
            val db = db()

            applier(
                db,
            ).apply(page(upserts = listOf(record(count = 1, lastModified = 5), record(count = 2, lastModified = 6))))

            db.stepsDao().findVersions(listOf("a")).let { versions ->
                assertEquals(listOf(6L), versions.map { it.lastModifiedEpochMs })
            }
            db.close()
        }

    @Test
    fun `given the sync state dao throws then everything is rolled back`() =
        runTest {
            val db = db()
            val throwing =
                object : SyncStateDao by db.syncStateDao() {
                    override suspend fun upsert(state: SyncStateEntity) = error("boom")
                }

            assertFailsWith<IllegalStateException> {
                applier(db, throwing).apply(page(upserts = listOf(record()), token = "t1"))
            }

            assertEquals(0, db.stepsDao().countRecords())
            assertEquals(emptyList(), db.dirtyDayDao().pending(HealthDataType.STEPS))
            db.close()
        }

    @Test
    fun `given a page without a token and with a cursor then the token is unchanged and the cursor moves`() =
        runTest {
            val db = db()
            val applier = applier(db)
            applier.apply(page(token = "t1"))

            applier.apply(
                page(),
                cursor =
                    CursorUpdate(
                        cursorStart = Instant.ofEpochMilli(500),
                        windowStart = Instant.ofEpochMilli(100),
                        windowEnd = Instant.ofEpochMilli(900),
                        completedBlocks = 2,
                        totalBlocks = 5,
                    ),
            )

            val state = db.syncStateDao().get(HealthDataType.STEPS)!!
            assertEquals("t1", state.changesToken)
            assertEquals(500, state.importCursorEpochMs)
            assertEquals(2, state.importCompletedBlocks)
            assertEquals(5, state.importTotalBlocks)
            db.close()
        }

    @Test
    fun `given extra dirty days then they are enqueued in the same transaction`() =
        runTest {
            val db = db()

            applier(db).apply(page(), extraDirtyDays = setOf(day12))

            assertEquals(listOf(day12), db.dirtyDayDao().pending(HealthDataType.STEPS))
            db.close()
        }

    @Test
    fun `given a reconciliation window when applying then orphans are deleted and their days dirty`() =
        runTest {
            val db = db()
            val applier = applier(db)
            applier.apply(page(upserts = listOf(record(id = "keep"), record(id = "orphan"))))
            db.dirtyDayDao().clear(HealthDataType.STEPS)

            applier.apply(
                page(
                    window = EpochWindow(50, 300),
                    seenIds = setOf("keep"),
                ),
            )

            assertEquals(
                setOf("keep"),
                db
                    .stepsDao()
                    .findDates(listOf("keep", "orphan"))
                    .map { it.hcId }
                    .toSet(),
            )
            assertEquals(listOf(day13), db.dirtyDayDao().pending(HealthDataType.STEPS))
            db.close()
        }

    @Test
    fun `given a token already stored for another type then only this type changes`() =
        runTest {
            val db = db()
            db.syncStateDao().upsert(
                SyncStateEntity(
                    HealthDataType.SLEEP,
                    "sleep-token",
                    1,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    tokenRecordClasses = "SleepSessionRecord",
                    lastError = null,
                ),
            )

            applier(db).apply(page(token = "steps-token"))

            assertEquals("sleep-token", db.syncStateDao().get(HealthDataType.SLEEP)?.changesToken)
            assertEquals("steps-token", db.syncStateDao().get(HealthDataType.STEPS)?.changesToken)
            db.close()
        }

    @Test
    fun `given 1200 upserts and deletions in one page then it completes`() =
        runTest {
            val db = db()
            val ids = (0 until 1200).map { "id-$it" }

            applier(db).apply(page(upserts = ids.map { record(id = it) }))
            applier(db).apply(page(deletedIds = ids))

            assertEquals(0, db.stepsDao().countRecords())
            db.close()
        }

    @Test
    fun `given the same token set as sorted signature then the stored value is stable`() =
        runTest {
            val db = db()
            val applier = applier(db)

            applier.apply(
                StepsChangePage(
                    upserts = emptyList(),
                    deletedIds = emptyList(),
                    nextToken = "t",
                    tokenObtainedAtEpochMs = 1,
                    tokenRecordClasses = setOf("ZRecord", "ARecord"),
                ),
            )

            assertEquals("ARecord,ZRecord", db.syncStateDao().get(HealthDataType.STEPS)?.tokenRecordClasses)
            db.close()
        }

    private suspend fun snapshot(db: HealthDatabase): List<Any?> =
        listOf(
            db.stepsDao().findVersions((0 until db.stepsDao().countRecords()).map { "a" }),
            db.dirtyDayDao().pending(HealthDataType.STEPS),
            db.syncStateDao().get(HealthDataType.STEPS),
        )
}
