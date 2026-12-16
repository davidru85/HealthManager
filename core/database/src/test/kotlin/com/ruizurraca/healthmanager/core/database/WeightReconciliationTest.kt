package com.ruizurraca.healthmanager.core.database

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.database.entity.WeightRecordEntity
import com.ruizurraca.healthmanager.core.database.model.EpochWindow
import com.ruizurraca.healthmanager.core.database.model.WeightChangePage
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The resync reconciliation: a record **inside** the re-read window that the SDK did not return is
 * deleted, and one **outside** it is untouched even when the SDK did not return it either.
 *
 * The second half is what makes this safe. Without the window check, every resync would delete the
 * user's entire history beyond the window — data that was never re-read and so can never be "seen".
 */
@RunWith(RobolectricTestRunner::class)
class WeightReconciliationTest {
    private fun db(): HealthDatabase =
        Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .build()

    private fun row(
        id: String,
        epochMs: Long,
    ) = WeightRecordEntity(
        hcId = id,
        timeEpochMs = epochMs,
        zoneOffsetSeconds = 0,
        weightKg = 70.0,
        originPackage = "com.test",
        lastModifiedEpochMs = epochMs,
        localDate = LocalDate.of(2026, 12, 16),
        duplicateOf = null,
    )

    private fun applier(db: HealthDatabase) =
        WeightChangeApplier(
            transactionRunner = RoomTransactionRunner(db),
            weightDao = db.weightDao(),
            dirtyDayDao = db.dirtyDayDao(),
            syncStateDao = db.syncStateDao(),
            nowEpochMs = { 0L },
        )

    /** `12:00 UTC` on 2026-12-16. */
    private val inside = 1_766_000_000_000L
    private val windowStart = inside - 3_600_000L
    private val windowEnd = inside + 3_600_000L

    private suspend fun seed(db: HealthDatabase) {
        db.weightDao().upsertRecords(
            listOf(
                row("inside", inside),
                // A year earlier: outside any resync window this test uses.
                row("far-away", inside - 365L * 86_400_000L),
            ),
        )
    }

    private suspend fun ids(db: HealthDatabase): Set<String> =
        db
            .weightDao()
            .observeEntries(
                LocalDate.of(2000, 1, 1),
                LocalDate.of(2030, 1, 1),
            ).first()
            .map { it.hcId }
            .toSet()

    @Test
    fun `given a window and an unseen record inside it then that record is deleted`() =
        runTest {
            val db = db()
            seed(db)

            applier(db).apply(
                WeightChangePage(
                    upserts = emptyList(),
                    deletedIds = emptyList(),
                    nextToken = "t",
                    tokenObtainedAtEpochMs = 0,
                    tokenRecordClasses = setOf("WEIGHT"),
                    reconciliationWindow = EpochWindow(windowStart, windowEnd),
                    // The SDK returned nothing for the window.
                    seenIds = emptySet(),
                ),
                type = HealthDataType.WEIGHT,
            )

            assertTrue("inside" !in ids(db), "an orphan inside the window must be removed")
            db.close()
        }

    @Test
    fun `given a record outside the window then reconciliation leaves it alone`() =
        runTest {
            val db = db()
            seed(db)

            applier(db).apply(
                WeightChangePage(
                    upserts = emptyList(),
                    deletedIds = emptyList(),
                    nextToken = "t",
                    tokenObtainedAtEpochMs = 0,
                    tokenRecordClasses = setOf("WEIGHT"),
                    reconciliationWindow = EpochWindow(windowStart, windowEnd),
                    seenIds = emptySet(),
                ),
                type = HealthDataType.WEIGHT,
            )

            // Never re-read, so never "seen": deleting it would erase a year of history on every resync.
            assertTrue("far-away" in ids(db), "a record outside the window must survive")
            db.close()
        }

    @Test
    fun `given the record is in seenIds then it is kept`() =
        runTest {
            val db = db()
            seed(db)

            applier(db).apply(
                WeightChangePage(
                    upserts = emptyList(),
                    deletedIds = emptyList(),
                    nextToken = "t",
                    tokenObtainedAtEpochMs = 0,
                    tokenRecordClasses = setOf("WEIGHT"),
                    reconciliationWindow = EpochWindow(windowStart, windowEnd),
                    seenIds = setOf("inside"),
                ),
                type = HealthDataType.WEIGHT,
            )

            assertTrue("inside" in ids(db))
            db.close()
        }

    @Test
    fun `given no window then nothing is reconciled`() =
        runTest {
            val db = db()
            seed(db)

            applier(db).apply(
                WeightChangePage(
                    upserts = emptyList(),
                    deletedIds = emptyList(),
                    nextToken = "t",
                    tokenObtainedAtEpochMs = 0,
                    tokenRecordClasses = setOf("WEIGHT"),
                ),
                type = HealthDataType.WEIGHT,
            )

            // A normal page must not delete anything it was not explicitly told to.
            assertEquals(setOf("inside", "far-away"), ids(db))
            db.close()
        }
}
