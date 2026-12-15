package com.ruizurraca.healthmanager.core.database

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The throttle reads one number across all types; it must be the newest success, not the first row. */
@RunWith(RobolectricTestRunner::class)
class SyncStateDaoTest {
    private fun db() =
        Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .allowMainThreadQueries()
            .build()

    private fun state(
        type: HealthDataType,
        lastSuccess: Long?,
    ) = SyncStateEntity(
        dataType = type,
        changesToken = null,
        tokenObtainedAtEpochMs = null,
        lastSuccessAtEpochMs = lastSuccess,
        initialSyncCompletedAtEpochMs = null,
        importCursorEpochMs = null,
        importWindowStartEpochMs = null,
        importWindowEndEpochMs = null,
        importTotalBlocks = null,
        importCompletedBlocks = null,
        tokenRecordClasses = null,
        lastError = null,
    )

    @Test
    fun `given no rows then there is no latest success`() =
        runTest {
            val db = db()

            assertNull(db.syncStateDao().latestSuccessAtEpochMs())
            db.close()
        }

    @Test
    fun `given several types then the newest success wins`() =
        runTest {
            val db = db()
            db.syncStateDao().upsert(state(HealthDataType.STEPS, 1_000L))
            db.syncStateDao().upsert(state(HealthDataType.SLEEP, 9_000L))
            db.syncStateDao().upsert(state(HealthDataType.WEIGHT, 5_000L))

            assertEquals(9_000L, db.syncStateDao().latestSuccessAtEpochMs())
            db.close()
        }

    @Test
    fun `given a type that never succeeded then it does not hide the ones that did`() =
        runTest {
            val db = db()
            db.syncStateDao().upsert(state(HealthDataType.STEPS, 2_000L))
            db.syncStateDao().upsert(state(HealthDataType.SLEEP, null))

            assertEquals(2_000L, db.syncStateDao().latestSuccessAtEpochMs())
            db.close()
        }
}
