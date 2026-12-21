package com.ruizurraca.healthmanager.core.data.sync

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.data.sync.calories.CaloriesSyncer
import com.ruizurraca.healthmanager.core.database.CaloriesChangeApplier
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.RoomTransactionRunner
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class CaloriesTokenReuseSignatureTest {
    private val now = Instant.parse("2026-12-16T12:00:00Z")

    private fun access(database: HealthDatabase) =
        object : DatabaseAccess {
            override suspend fun <T> read(block: suspend (HealthDatabase) -> T): T = block(database)

            override suspend fun <T> write(block: suspend (HealthDatabase) -> T): T = block(database)

            override fun <T> observe(query: (HealthDatabase) -> Flow<T>): Flow<T> = query(database)
        }

    private class Source : HealthConnectDataSource by FailingSource() {
        var tokenRequests = 0

        override suspend fun changesToken(
            type: HealthDataType,
            recordClasses: Set<HcRecordClass>,
        ): String = "token-${++tokenRequests}"

        override suspend fun read(
            type: HealthDataType,
            window: TimeWindow,
            pageToken: String?,
            recordClasses: Set<HcRecordClass>,
        ): HcRecordsPage = HcRecordsPage(records = emptyList(), nextPageToken = null)

        override suspend fun changes(
            type: HealthDataType,
            token: String,
        ): HcChangesPage = HcChangesPage(emptyList(), emptyList(), token, false, false)
    }

    @Test
    fun `given a total-only token when the window widens and active is granted then active changes are covered`() =
        runTest {
            val database =
                Room
                    .inMemoryDatabaseBuilder<HealthDatabase>()
                    .setDriver(AndroidSQLiteDriver())
                    .build()
            val store = SyncStateStore(access(database))
            val source = Source()
            var granted = setOf(CaloriesSyncer.PERMISSION_READ_TOTAL)
            var history = false
            val syncer =
                CaloriesSyncer(
                    dataSource = source,
                    store = store,
                    applyPage = { page, cursor ->
                        CaloriesChangeApplier(
                            RoomTransactionRunner(database),
                            database.caloriesDao(),
                            database.dirtyDayDao(),
                            database.syncStateDao(),
                            nowEpochMs = { now.toEpochMilli() },
                        ).apply(page, cursor = cursor)
                    },
                    drainDays = { 0 },
                    mapper = SyncExceptionMapper { },
                    clock = Clock.fixed(now, ZoneOffset.UTC),
                    historyRange = { Duration.ofDays(365) },
                    historyGranted = { history },
                    grantedPermissions = { granted },
                )

            syncer.sync("manual")
            granted = granted + CaloriesSyncer.PERMISSION_READ_ACTIVE
            history = true
            syncer.sync("manual")
            syncer.sync("manual")

            // A token that covers active calories must have been requested after the grant.
            assertEquals(2, source.tokenRequests)
            assertEquals("token-2", store.get(HealthDataType.CALORIES)?.changesToken)
            database.close()
        }
}
