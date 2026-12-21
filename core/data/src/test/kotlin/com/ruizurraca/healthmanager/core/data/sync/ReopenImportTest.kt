package com.ruizurraca.healthmanager.core.data.sync

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@RunWith(RobolectricTestRunner::class)
class ReopenImportTest {
    private val now = Instant.parse("2026-12-16T12:00:00Z")
    private val month = Duration.ofDays(30)

    private fun access(database: HealthDatabase) =
        object : DatabaseAccess {
            override suspend fun <T> read(block: suspend (HealthDatabase) -> T): T = block(database)

            override suspend fun <T> write(block: suspend (HealthDatabase) -> T): T = block(database)

            override fun <T> observe(query: (HealthDatabase) -> Flow<T>): Flow<T> = query(database)
        }

    @Test
    fun `given a completed import when the window grows then it is reopened and the token stays`() =
        runTest {
            val database =
                Room
                    .inMemoryDatabaseBuilder<HealthDatabase>()
                    .setDriver(AndroidSQLiteDriver())
                    .build()
            val store = SyncStateStore(access(database))
            val type = HealthDataType.STEPS
            store.saveToken(type, "token", now, emptySet())
            store.saveImportProgress(type, now.minus(month), now, 5, 5, now)
            store.markInitialCompleted(type, now)

            store.reopenImportIfWindowWidened(type, month)
            assertNotNull(store.get(type)?.initialSyncCompletedAtEpochMs)

            store.reopenImportIfWindowWidened(type, Duration.ofDays(365))

            val state = store.get(type)
            assertNull(state?.initialSyncCompletedAtEpochMs)
            assertEquals(0, state?.importCompletedBlocks)
            assertEquals("token", state?.changesToken)
            database.close()
        }
}
