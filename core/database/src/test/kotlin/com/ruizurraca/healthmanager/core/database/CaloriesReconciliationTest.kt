package com.ruizurraca.healthmanager.core.database

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.database.entity.CaloriesRecordEntity
import com.ruizurraca.healthmanager.core.database.model.CaloriesChangePage
import com.ruizurraca.healthmanager.core.database.model.EpochWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertTrue

/** The same reconciliation rules as weight: inside the window and unseen is an orphan, outside is not. */
@RunWith(RobolectricTestRunner::class)
class CaloriesReconciliationTest {
    private fun db(): HealthDatabase =
        Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .build()

    private fun row(
        id: String,
        start: Long,
    ) = CaloriesRecordEntity(
        hcId = id,
        kind = "CALORIES_TOTAL",
        startEpochMs = start,
        startOffsetSeconds = 0,
        endEpochMs = start + 60_000L,
        endOffsetSeconds = 0,
        kcal = 10.0,
        originPackage = "com.test",
        lastModifiedEpochMs = start,
        localDateStart = LocalDate.of(2026, 12, 16),
        localDateEnd = LocalDate.of(2026, 12, 16),
    )

    private fun applier(db: HealthDatabase) =
        CaloriesChangeApplier(
            transactionRunner = RoomTransactionRunner(db),
            caloriesDao = db.caloriesDao(),
            dirtyDayDao = db.dirtyDayDao(),
            syncStateDao = db.syncStateDao(),
            nowEpochMs = { 0L },
        )

    private val inside = 1_766_000_000_000L
    private val windowStart = inside - 3_600_000L
    private val windowEnd = inside + 3_600_000L

    /** The DAO has no raw-record read, so existence is checked through the date lookup. */
    private suspend fun exists(
        db: HealthDatabase,
        id: String,
    ): Boolean = db.caloriesDao().findDates(listOf(id)).isNotEmpty()

    @Test
    fun `given an unseen record inside the window then it is deleted`() =
        runTest {
            val db = db()
            db.caloriesDao().upsertRecords(listOf(row("inside", inside), row("outside", inside - 90L * 86_400_000L)))

            applier(db).apply(
                CaloriesChangePage(
                    upserts = emptyList(),
                    deletedIds = emptyList(),
                    nextToken = "t",
                    tokenObtainedAtEpochMs = 0,
                    tokenRecordClasses = setOf("CALORIES_TOTAL"),
                    reconciliationWindow = EpochWindow(windowStart, windowEnd),
                    seenIds = emptySet(),
                ),
                type = HealthDataType.CALORIES,
            )

            assertTrue(!exists(db, "inside"), "the orphan inside the window must be deleted")
            assertTrue(exists(db, "outside"), "a record outside the window must survive")
            db.close()
        }

    @Test
    fun `given a seen record then it is kept`() =
        runTest {
            val db = db()
            db.caloriesDao().upsertRecords(listOf(row("inside", inside)))

            applier(db).apply(
                CaloriesChangePage(
                    upserts = emptyList(),
                    deletedIds = emptyList(),
                    nextToken = "t",
                    tokenObtainedAtEpochMs = 0,
                    tokenRecordClasses = setOf("CALORIES_TOTAL"),
                    reconciliationWindow = EpochWindow(windowStart, windowEnd),
                    seenIds = setOf("inside"),
                ),
                type = HealthDataType.CALORIES,
            )

            assertTrue(exists(db, "inside"))
            db.close()
        }
}
