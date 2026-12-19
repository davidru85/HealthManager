package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNotEmpty
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateSyncer
import com.ruizurraca.healthmanager.core.data.sync.sleep.SleepSyncer
import com.ruizurraca.healthmanager.core.data.sync.weight.WeightSyncer
import com.ruizurraca.healthmanager.core.database.HealthDatabase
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
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** The three timeline syncers share an order: token first, then blocks, then the day resolver. */
@RunWith(RobolectricTestRunner::class)
class TimelineSyncersTest {
    private val now = Instant.parse("2026-12-15T00:00:00Z")

    private fun db(): HealthDatabase =
        androidx.room3.Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(androidx.sqlite.driver.AndroidSQLiteDriver())
            .allowMainThreadQueries()
            .build()

    private fun access(database: HealthDatabase) =
        object : DatabaseAccess {
            override suspend fun <T> read(block: suspend (HealthDatabase) -> T): T = block(database)

            override suspend fun <T> write(block: suspend (HealthDatabase) -> T): T = block(database)

            override fun <T> observe(query: (HealthDatabase) -> Flow<T>): Flow<T> = query(database)
        }

    private class Source(
        private val changes: HcChangesPage? = null,
    ) : HealthConnectDataSource by FailingSource() {
        val tokenClasses = mutableListOf<Set<HcRecordClass>>()
        var readCalls = 0

        override suspend fun changesToken(
            type: HealthDataType,
            recordClasses: Set<HcRecordClass>,
        ): String {
            tokenClasses += recordClasses
            return "token"
        }

        override suspend fun read(
            type: HealthDataType,
            window: TimeWindow,
            pageToken: String?,
            recordClasses: Set<HcRecordClass>,
        ): HcRecordsPage {
            readCalls += 1
            return HcRecordsPage(emptyList(), null)
        }

        override suspend fun changes(
            type: HealthDataType,
            token: String,
        ): HcChangesPage = changes ?: HcChangesPage(emptyList(), emptyList(), "t2", false, false)
    }

    @Test
    fun `given weight then the token asks for the weight class and the import runs`() =
        runTest {
            val database = db()
            val source = Source()
            val applied = mutableListOf<Int>()
            WeightSyncer(
                source,
                SyncStateStore(access(database)),
                applyPage = { _, cursor ->
                    cursor?.let { applied += it.completedBlocks }
                    applied()
                },
                resolveDuplicates = { },
                mapper = SyncExceptionMapper { },
                clock = Clock.fixed(now, ZoneOffset.UTC),
            ).sync("manual")

            assertThat(source.tokenClasses.single()).isEqualTo(setOf(HcRecordClass.WEIGHT))
            assertThat(applied).isNotEmpty()
            database.close()
        }

    @Test
    fun `given weight when a day is dirty then the resolver is called with it`() =
        runTest {
            val database = db()
            val resolved = mutableSetOf<LocalDate>()
            WeightSyncer(
                Source(),
                SyncStateStore(access(database)),
                applyPage = { _, _ -> applied(LocalDate.of(2026, 12, 14)) },
                resolveDuplicates = { resolved += it },
                mapper = SyncExceptionMapper { },
                clock = Clock.fixed(now, ZoneOffset.UTC),
            ).sync("manual")

            assertThat(resolved).isEqualTo(setOf(LocalDate.of(2026, 12, 14)))
            database.close()
        }

    @Test
    fun `given sleep then the token asks for the sleep class`() =
        runTest {
            val database = db()
            val source = Source()
            SleepSyncer(
                source,
                SyncStateStore(access(database)),
                applyPage = { _, _ -> applied() },
                resolveDuplicates = { },
                mapper = SyncExceptionMapper { },
                clock = Clock.fixed(now, ZoneOffset.UTC),
            ).sync("manual")

            assertThat(source.tokenClasses.single()).isEqualTo(setOf(HcRecordClass.SLEEP))
            database.close()
        }

    @Test
    fun `given heart rate then both classes are requested and the resolver runs`() =
        runTest {
            val database = db()
            val source = Source()
            val resolved = mutableSetOf<LocalDate>()
            HeartRateSyncer(
                source,
                SyncStateStore(access(database)),
                applySamples = { applied(LocalDate.of(2026, 12, 14)) },
                resolveDays = { resolved += it },
                mapper = SyncExceptionMapper { },
                clock = Clock.fixed(now, ZoneOffset.UTC),
                grantedPermissions = {
                    setOf(
                        HeartRateSyncer.PERMISSION_READ_HEART_RATE,
                        HeartRateSyncer.PERMISSION_READ_RESTING,
                    )
                },
            ).sync("manual")

            assertThat(source.tokenClasses.single())
                .isEqualTo(setOf(HcRecordClass.HEART_RATE, HcRecordClass.RESTING_HEART_RATE))
            assertThat(resolved).isEqualTo(setOf(LocalDate.of(2026, 12, 14)))
            database.close()
        }

    @Test
    fun `given resting heart rate denied then only the heart rate class is requested and the type still imports`() =
        runTest {
            val database = db()
            val source = Source()
            val store = SyncStateStore(access(database))

            val result =
                HeartRateSyncer(
                    source,
                    store,
                    applySamples = { applied() },
                    resolveDays = { },
                    mapper = SyncExceptionMapper { },
                    clock = Clock.fixed(now, ZoneOffset.UTC),
                    grantedPermissions = { setOf(HeartRateSyncer.PERMISSION_READ_HEART_RATE) },
                ).sync("manual")

            // Requesting an ungranted optional class made Health Connect throw SecurityException and
            // the entire type looked "permission missing".
            assertThat(source.tokenClasses.single()).isEqualTo(setOf(HcRecordClass.HEART_RATE))
            assertThat(result is com.ruizurraca.healthmanager.core.model.TypeSyncResult.Synced).isEqualTo(true)
            database.close()
        }

    @Test
    fun `given a revoked permission then each syncer records it`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            val revoked =
                object : HealthConnectDataSource by FailingSource() {
                    override suspend fun changesToken(
                        type: HealthDataType,
                        recordClasses: Set<HcRecordClass>,
                    ): String = throw SecurityException("revoked")
                }
            WeightSyncer(
                revoked,
                store,
                applyPage = { _, _ -> applied() },
                resolveDuplicates = { },
                mapper = SyncExceptionMapper { },
                clock = Clock.fixed(now, ZoneOffset.UTC),
            ).let { runCatching { it.sync("manual") } }

            assertThat(store.get(HealthDataType.WEIGHT)?.permissionMissing).isEqualTo(true)
            database.close()
        }
}
