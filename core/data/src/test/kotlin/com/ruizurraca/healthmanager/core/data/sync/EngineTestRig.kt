package com.ruizurraca.healthmanager.core.data.sync

import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.access.DatabaseOpener
import com.ruizurraca.healthmanager.core.database.access.LazyDatabaseAccess
import com.ruizurraca.healthmanager.core.healthconnect.HcAvailability
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDailyAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDurationAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHealthAccessRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSettingsRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Shared rig for the engine scenarios: real in-memory Room, the neutral data-source contract over an
 * in-memory fake (no SDK type is reachable from `:core:data`, not even in tests), a mutable clock and
 * the settings/permission fakes. It contains **no** scenario assertions.
 */
class EngineTestRig(
    val clock: FakeClock = FakeClock(TestDates.NOW),
    val settings: FakeSettingsRepository = FakeSettingsRepository(),
    val access: FakeHealthAccessRepository = FakeHealthAccessRepository(),
    val sync: FakeSyncRepository = FakeSyncRepository(),
) : AutoCloseable {
    val zone: ZoneId = ZoneId.of("UTC")
    val fake = FakeDataSource()
    val counters = CallCounters()
    private val gateHolder = Gate()
    val dataSource: HealthConnectDataSource = CountingDataSource(fake, counters, gateHolder)

    val database: HealthDatabase =
        androidx.room3.Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .build()

    val databaseAccess: DatabaseAccess = LazyDatabaseAccess(DatabaseOpener { database })

    fun insert(records: List<HcRecord>) {
        fake.records.putAll(records.associateBy { it.id })
    }

    fun update(records: List<HcRecord>) {
        fake.records.putAll(records.associateBy { it.id })
    }

    fun delete(ids: List<String>) {
        fake.records.keys.removeAll(ids.toSet())
        fake.deleted += ids
    }

    fun advanceClock(duration: Duration) = clock.advanceBy(duration)

    fun gateNextChangesToken(): CompletableDeferred<Unit> = gateHolder.arm()

    fun releaseGate() {
        gateHolder.armed = false
        gateHolder.deferred.complete(Unit)
    }

    /** Required permission granted → every class the type owns; otherwise none. */
    fun readableClasses(
        type: HealthDataType,
        requiredGranted: Boolean = true,
    ): Set<HcRecordClass> {
        val required =
            com.ruizurraca.healthmanager.core.healthconnect.HealthPermissions
                .required(type)
        val granted = runBlocking { dataSource.grantedPermissions() }
        return if (requiredGranted && required.all { it in granted }) typeToClasses(type).toSet() else emptySet()
    }

    fun snapshot(): List<String> =
        runBlocking {
            val records = database.stepsDao().countRecords()
            val dirty = database.dirtyDayDao().pending(HealthDataType.STEPS)
            val state = database.syncStateDao().get(HealthDataType.STEPS)
            listOf(records.toString(), dirty.toString(), state.toString())
        }

    fun dailySteps(): List<LocalDate> =
        runBlocking {
            database
                .stepsDao()
                .observeDaily(TestDates.day(1), TestDates.day(28))
                .first()
                .map { it.localDate }
        }

    override fun close() {
        database.close()
    }

    class CallCounters {
        var tokenRequests = 0
        var readPages = 0
        var aggregates = 0
    }

    private fun typeToClasses(type: HealthDataType): List<HcRecordClass> =
        when (type) {
            HealthDataType.STEPS -> listOf(HcRecordClass.STEPS)
            HealthDataType.CALORIES -> listOf(HcRecordClass.CALORIES_TOTAL, HcRecordClass.CALORIES_ACTIVE)
            HealthDataType.EXERCISE -> listOf(HcRecordClass.EXERCISE)
            HealthDataType.SLEEP -> listOf(HcRecordClass.SLEEP)
            HealthDataType.WEIGHT -> listOf(HcRecordClass.WEIGHT)
            HealthDataType.HEART_RATE -> listOf(HcRecordClass.HEART_RATE, HcRecordClass.RESTING_HEART_RATE)
        }
}

/** In-memory implementation of the neutral contract; no SDK type is involved. */
class FakeDataSource : HealthConnectDataSource {
    val records: MutableMap<String, HcRecord> = linkedMapOf()
    val deleted: MutableList<String> = mutableListOf()
    var grants: Set<String> = emptySet()
    var backgroundFeature = true
    var historyFeature = true

    override suspend fun availability(): HcAvailability = HcAvailability.AVAILABLE

    override suspend fun grantedPermissions(): Set<String> = grants

    override suspend fun isBackgroundReadAvailable(): Boolean = backgroundFeature

    override suspend fun isHistoryReadAvailable(): Boolean = historyFeature

    override suspend fun changesToken(
        type: HealthDataType,
        recordClasses: Set<HcRecordClass>,
    ): String = "token-1"

    override suspend fun changes(
        type: HealthDataType,
        token: String,
    ): HcChangesPage {
        val upserts = records.values.filter { it.recordClass in typeClasses(type) }
        records.clear()
        val deletions = deleted.toList()
        deleted.clear()
        return HcChangesPage(upserts, deletions, "token-2", hasMore = false, tokenExpired = false)
    }

    override suspend fun read(
        type: HealthDataType,
        window: TimeWindow,
        pageToken: String?,
        recordClasses: Set<HcRecordClass>,
    ): HcRecordsPage = HcRecordsPage(records.values.toList(), null)

    override suspend fun aggregateDaily(
        type: HealthDataType,
        days: ClosedRange<LocalDate>,
        recordClasses: Set<HcRecordClass>,
    ): List<HcDailyAggregate> = emptyList()

    override suspend fun aggregateHourly(
        type: HealthDataType,
        start: LocalDateTime,
        endExclusive: LocalDateTime,
        recordClasses: Set<HcRecordClass>,
    ): List<HcDurationAggregate> = emptyList()

    override suspend fun revokeAllPermissions() {
        grants = emptySet()
    }

    private fun typeClasses(type: HealthDataType): Set<HcRecordClass> =
        when (type) {
            HealthDataType.STEPS -> setOf(HcRecordClass.STEPS)
            HealthDataType.CALORIES -> setOf(HcRecordClass.CALORIES_TOTAL, HcRecordClass.CALORIES_ACTIVE)
            HealthDataType.EXERCISE -> setOf(HcRecordClass.EXERCISE)
            HealthDataType.SLEEP -> setOf(HcRecordClass.SLEEP)
            HealthDataType.WEIGHT -> setOf(HcRecordClass.WEIGHT)
            HealthDataType.HEART_RATE -> setOf(HcRecordClass.HEART_RATE, HcRecordClass.RESTING_HEART_RATE)
        }
}

/** Holds the optional gate a test installs to block the next token request. */
class Gate {
    var deferred: CompletableDeferred<Unit> = CompletableDeferred(Unit)
    var armed = false

    fun arm(): CompletableDeferred<Unit> {
        deferred = CompletableDeferred()
        armed = true
        return deferred
    }
}

/** Counts calls and records the exact requested class set; never alters behaviour. */
class CountingDataSource(
    private val delegate: HealthConnectDataSource,
    private val counters: EngineTestRig.CallCounters,
    private val gate: Gate,
) : HealthConnectDataSource by delegate {
    private val requested = mutableListOf<Set<HcRecordClass>>()

    val observedClasses: List<Set<HcRecordClass>> get() = requested.toList()

    override suspend fun changesToken(
        type: HealthDataType,
        recordClasses: Set<HcRecordClass>,
    ): String {
        if (gate.armed) gate.deferred.await()
        counters.tokenRequests += 1
        requested += recordClasses
        return delegate.changesToken(type, recordClasses)
    }

    override suspend fun read(
        type: HealthDataType,
        window: TimeWindow,
        pageToken: String?,
        recordClasses: Set<HcRecordClass>,
    ): HcRecordsPage {
        counters.readPages += 1
        requested += recordClasses
        return delegate.read(type, window, pageToken, recordClasses)
    }

    override suspend fun aggregateDaily(
        type: HealthDataType,
        days: ClosedRange<LocalDate>,
        recordClasses: Set<HcRecordClass>,
    ): List<HcDailyAggregate> {
        counters.aggregates += 1
        requested += recordClasses
        return delegate.aggregateDaily(type, days, recordClasses)
    }
}
