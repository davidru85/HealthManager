package com.ruizurraca.healthmanager.core.data.sync

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateSyncer
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.model.ApplyResult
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
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class HeartRateRestingGrantedLaterTest {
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
    fun `given a token without resting heart rate when that grant arrives then history is re read`() =
        runTest {
            val database =
                Room
                    .inMemoryDatabaseBuilder<HealthDatabase>()
                    .setDriver(AndroidSQLiteDriver())
                    .build()
            val store = SyncStateStore(access(database))
            val type = HealthDataType.HEART_RATE
            store.saveToken(type, "old", now, setOf(HcRecordClass.HEART_RATE))
            store.markInitialCompleted(type, now)
            val source = Source()

            HeartRateSyncer(
                dataSource = source,
                store = store,
                applySamples = { ApplyResult(0, 0, 0, emptySet()) },
                applyChanges = { ApplyResult(0, 0, 0, emptySet()) },
                resolveDays = { },
                idsInWindow = { _, _ -> emptyList() },
                mapper = SyncExceptionMapper { },
                clock = Clock.fixed(now, ZoneOffset.UTC),
                grantedPermissions = {
                    setOf(HeartRateSyncer.PERMISSION_READ_HEART_RATE, HeartRateSyncer.PERMISSION_READ_RESTING)
                },
            ).sync("manual")

            assertEquals(1, source.tokenRequests, "a token covering resting heart rate must be requested")
            assertEquals("token-1", store.get(type)?.changesToken)
            database.close()
        }
}
