package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.data.sync.weight.WeightSyncer
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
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

/** The changes token is taken before the initial read, or changes made during it are lost. */
@RunWith(RobolectricTestRunner::class)
class TokenBeforeReadTest {
    private class OrderedSource : HealthConnectDataSource by FailingSource() {
        val calls = mutableListOf<String>()

        override suspend fun changesToken(
            type: HealthDataType,
            recordClasses: Set<HcRecordClass>,
        ): String {
            calls += "token"
            return "token"
        }

        override suspend fun read(
            type: HealthDataType,
            window: TimeWindow,
            pageToken: String?,
            recordClasses: Set<HcRecordClass>,
        ): HcRecordsPage {
            calls += "read"
            return HcRecordsPage(emptyList(), null)
        }
    }

    @Test
    fun `given a first import then the token is requested before any read`() =
        runTest {
            val database =
                androidx.room3.Room
                    .inMemoryDatabaseBuilder<HealthDatabase>()
                    .setDriver(androidx.sqlite.driver.AndroidSQLiteDriver())
                    .allowMainThreadQueries()
                    .build()
            val access =
                object : DatabaseAccess {
                    override suspend fun <T> read(block: suspend (HealthDatabase) -> T): T = block(database)

                    override suspend fun <T> write(block: suspend (HealthDatabase) -> T): T = block(database)

                    override fun <T> observe(query: (HealthDatabase) -> Flow<T>): Flow<T> = query(database)
                }
            val source = OrderedSource()

            WeightSyncer(
                source,
                SyncStateStore(access),
                applyPage = { _, _ -> applied() },
                resolveDuplicates = { },
                mapper = SyncExceptionMapper { },
                clock = Clock.fixed(Instant.parse("2026-12-15T00:00:00Z"), ZoneOffset.UTC),
            ).sync("manual")

            assertThat(source.calls.first()).isEqualTo("token")
            assertThat(source.calls.drop(1).toSet()).isEqualTo(setOf("read"))
            database.close()
        }
}
