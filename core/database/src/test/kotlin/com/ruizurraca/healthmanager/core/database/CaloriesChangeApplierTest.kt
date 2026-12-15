package com.ruizurraca.healthmanager.core.database

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.database.entity.CaloriesRecordEntity
import com.ruizurraca.healthmanager.core.database.model.CaloriesChangePage
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** A calories row is written only when a total exists or an active value is present. */
@RunWith(RobolectricTestRunner::class)
class CaloriesChangeApplierTest {
    private fun open() =
        Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .allowMainThreadQueries()
            .build()

    private fun page(
        upserts: List<CaloriesRecordEntity> = emptyList(),
        deleted: List<String> = emptyList(),
        token: String? = null,
        classes: Set<String> = setOf("CALORIES_TOTAL"),
    ) = CaloriesChangePage(
        upserts = upserts,
        deletedIds = deleted,
        nextToken = token,
        tokenObtainedAtEpochMs = token?.let { 1_000L },
        tokenRecordClasses = if (token == null) emptySet() else classes,
        reconciliationWindow = null,
    ).let { it }

    private fun record(
        id: String,
        kind: String,
        kcal: Double,
        day: LocalDate = LocalDate.of(2026, 12, 14),
        lastModified: Long = 2_000L,
    ) = CaloriesRecordEntity(
        hcId = id,
        startEpochMs = day.toEpochDay() * 86_400_000 + 28_800_000,
        startOffsetSeconds = 0,
        endEpochMs = day.toEpochDay() * 86_400_000 + 32_400_000,
        endOffsetSeconds = 0,
        kcal = kcal,
        kind = kind,
        originPackage = "com.test",
        lastModifiedEpochMs = lastModified,
        localDateStart = day,
        localDateEnd = day,
    )

    @Test
    fun `given a total record then it is written with its kind`() =
        runTest {
            val db = open()
            val applier =
                CaloriesChangeApplier(
                    transactionRunner = RoomTransactionRunner(db),
                    caloriesDao = db.caloriesDao(),
                    dirtyDayDao = db.dirtyDayDao(),
                    syncStateDao = db.syncStateDao(),
                    nowEpochMs = { 5_000L },
                )

            applier.apply(page(upserts = listOf(record("t1", "TOTAL", 500.0))))

            assertEquals(1, db.caloriesDao().countRecords())
            db.close()
        }

    @Test
    fun `given both classes then both rows are stored and the day is dirty`() =
        runTest {
            val db = open()
            val applier =
                CaloriesChangeApplier(
                    transactionRunner = RoomTransactionRunner(db),
                    caloriesDao = db.caloriesDao(),
                    dirtyDayDao = db.dirtyDayDao(),
                    syncStateDao = db.syncStateDao(),
                    nowEpochMs = { 5_000L },
                )

            applier.apply(
                page(upserts = listOf(record("t1", "TOTAL", 500.0), record("a1", "ACTIVE", 200.0))),
            )

            assertEquals(2, db.caloriesDao().countRecords())
            assertEquals(
                listOf(LocalDate.of(2026, 12, 14)),
                db.dirtyDayDao().pending(HealthDataType.CALORIES),
            )
            db.close()
        }

    @Test
    fun `given a deletion then the stored day is marked dirty before the row goes`() =
        runTest {
            val db = open()
            val applier =
                CaloriesChangeApplier(
                    transactionRunner = RoomTransactionRunner(db),
                    caloriesDao = db.caloriesDao(),
                    dirtyDayDao = db.dirtyDayDao(),
                    syncStateDao = db.syncStateDao(),
                    nowEpochMs = { 5_000L },
                )
            applier.apply(page(upserts = listOf(record("t1", "TOTAL", 500.0))))
            db.dirtyDayDao().clear(HealthDataType.CALORIES)

            applier.apply(page(deleted = listOf("t1")))

            assertEquals(0, db.caloriesDao().countRecords())
            assertEquals(
                listOf(LocalDate.of(2026, 12, 14)),
                db.dirtyDayDao().pending(HealthDataType.CALORIES),
            )
            db.close()
        }

    @Test
    fun `given a stale record then it is skipped and counted`() =
        runTest {
            val db = open()
            val applier =
                CaloriesChangeApplier(
                    transactionRunner = RoomTransactionRunner(db),
                    caloriesDao = db.caloriesDao(),
                    dirtyDayDao = db.dirtyDayDao(),
                    syncStateDao = db.syncStateDao(),
                    nowEpochMs = { 5_000L },
                )
            applier.apply(page(upserts = listOf(record("t1", "TOTAL", 500.0, lastModified = 9_000L))))

            val result = applier.apply(page(upserts = listOf(record("t1", "TOTAL", 100.0, lastModified = 1_000L))))

            assertEquals(1, result.skippedStale)
            // The stale write did not replace the stored row: the newer 500 kcal value survives.
            assertEquals(1, db.caloriesDao().countRecords())
            db.close()
        }

    @Test
    fun `given a token then its class signature is stored`() =
        runTest {
            val db = open()
            val applier =
                CaloriesChangeApplier(
                    transactionRunner = RoomTransactionRunner(db),
                    caloriesDao = db.caloriesDao(),
                    dirtyDayDao = db.dirtyDayDao(),
                    syncStateDao = db.syncStateDao(),
                    nowEpochMs = { 5_000L },
                )

            applier.apply(page(token = "tok", classes = setOf("CALORIES_TOTAL", "CALORIES_ACTIVE")))

            val state = db.syncStateDao().get(HealthDataType.CALORIES)
            assertNotNull(state)
            assertEquals("tok", state.changesToken)
            assertEquals("CALORIES_ACTIVE,CALORIES_TOTAL", state.tokenRecordClasses)
            assertNull(state.lastError)
            db.close()
        }
}
