package com.ruizurraca.healthmanager.core.data.legacy

import android.database.sqlite.SQLiteDatabase
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * What the one-time cleanup must and must not delete. It used to run `DELETE FROM sync_state` on the
 * **v2** database — concurrently with the first sync, so it could drop a token mid-import — while the
 * actual v1 database file stayed on disk.
 */
@RunWith(RobolectricTestRunner::class)
class LegacyCleanupWiringTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    private fun db(): HealthDatabase =
        Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .build()

    @Test
    fun `given a v1 database file when cleanup runs then it is deleted`() =
        runBlocking {
            val path = context.getDatabasePath(LegacyDatabaseCleaner.LEGACY_DATABASE)
            path.parentFile?.mkdirs()
            SQLiteDatabase.openOrCreateDatabase(path, null).close()
            val cleanup =
                LegacyCleanup(
                    deleteLegacyData = { LegacyDatabaseCleaner(context).deleteLegacyDatabase() },
                    canceller = { },
                    legacyDatabaseExists = { LegacyDatabaseCleaner(context).exists() },
                    flag =
                        object : com.ruizurraca.healthmanager.core.data.settings.LegacyCleanupFlag {
                            private var done = false

                            override suspend fun isDone(): Boolean = done

                            override suspend fun setDone() {
                                done = true
                            }
                        },
                )

            cleanup.runOnce()

            assertFalse(path.exists())
            assertEquals(false, context.getDatabasePath(LegacyDatabaseCleaner.LEGACY_DATABASE).exists())
        }

    @Test
    fun `given v2 sync_state rows when cleanup runs then they remain`() =
        runBlocking {
            val database = db()
            database.syncStateDao().upsert(
                SyncStateEntity(
                    dataType = HealthDataType.STEPS,
                    changesToken = "token",
                    tokenObtainedAtEpochMs = 1,
                    lastSuccessAtEpochMs = 1,
                    initialSyncCompletedAtEpochMs = 1,
                    importCursorEpochMs = null,
                    importWindowStartEpochMs = null,
                    importWindowEndEpochMs = null,
                    importTotalBlocks = null,
                    importCompletedBlocks = null,
                    permissionMissing = false,
                    tokenRecordClasses = null,
                    lastError = null,
                    consecutiveFailures = 0,
                ),
            )
            val cleanup =
                LegacyCleanup(
                    deleteLegacyData = { LegacyDatabaseCleaner(context).deleteLegacyDatabase() },
                    canceller = { },
                    legacyDatabaseExists = { LegacyDatabaseCleaner(context).exists() },
                    flag =
                        object : com.ruizurraca.healthmanager.core.data.settings.LegacyCleanupFlag {
                            private var done = false

                            override suspend fun isDone(): Boolean = done

                            override suspend fun setDone() {
                                done = true
                            }
                        },
                )

            cleanup.runOnce()

            // The cleanup must never touch the current database: a token lost here means a full
            // re-import, and it used to happen while the first sync was writing the same table.
            assertTrue(database.syncStateDao().get(HealthDataType.STEPS)?.changesToken == "token")
            database.close()
        }
}
