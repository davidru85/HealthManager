package com.ruizurraca.healthmanager.core.healthconnect

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.AggregateGroupByDurationRequest
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.ChangesTokenRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Energy
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDailyAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDurationAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcMetric
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.healthconnect.mapping.mapChanges
import com.ruizurraca.healthmanager.core.healthconnect.mapping.toHcCaloriesRecord
import com.ruizurraca.healthmanager.core.healthconnect.mapping.toHcExerciseRecord
import com.ruizurraca.healthmanager.core.healthconnect.mapping.toHcHeartRateRecord
import com.ruizurraca.healthmanager.core.healthconnect.mapping.toHcRestingHeartRateRecord
import com.ruizurraca.healthmanager.core.healthconnect.mapping.toHcSleepRecord
import com.ruizurraca.healthmanager.core.healthconnect.mapping.toHcStepsRecord
import com.ruizurraca.healthmanager.core.healthconnect.mapping.toHcWeightRecord
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period
import kotlin.reflect.KClass

/**
 * Single SDK implementation. Every call runs on the injected IO dispatcher; validation happens before
 * any SDK call, and the client is obtained lazily per call.
 */
class HealthConnectDataSourceImpl(
    private val provider: HealthConnectClientProvider,
    private val io: CoroutineDispatcher,
    private val readPageSize: Int = READ_PAGE_SIZE,
) : HealthConnectDataSource {
    override suspend fun availability(): HcAvailability = provider.availability()

    override suspend fun grantedPermissions(): Set<String> =
        withContext(io) {
            client()?.permissionController?.getGrantedPermissions().orEmpty()
        }

    override suspend fun isBackgroundReadAvailable(): Boolean =
        featureAvailable(HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_IN_BACKGROUND)

    override suspend fun isHistoryReadAvailable(): Boolean =
        featureAvailable(HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_HISTORY)

    override suspend fun changesToken(
        type: HealthDataType,
        recordClasses: Set<HcRecordClass>,
    ): String =
        withContext(io) {
            val classes = validatedClasses(type, recordClasses)
            client().require().getChangesToken(
                ChangesTokenRequest(recordTypes = classes.map { sdkClass(it) }.toSet()),
            )
        }

    override suspend fun changes(
        type: HealthDataType,
        token: String,
    ): HcChangesPage =
        withContext(io) {
            val response = client().require().getChanges(token)
            mapChanges(
                changes = response.changes,
                nextToken = response.nextChangesToken,
                hasMore = response.hasMore,
                tokenExpired = response.changesTokenExpired,
            )
        }

    override suspend fun read(
        type: HealthDataType,
        window: TimeWindow,
        pageToken: String?,
        recordClasses: Set<HcRecordClass>,
    ): HcRecordsPage =
        withContext(io) {
            val classes = validatedClasses(type, recordClasses)
            val token = PageToken.decode(pageToken, classes.size)
            val recordClass = classes[token.index]
            val response =
                client().require().readRecords(
                    ReadRecordsRequest(
                        recordType = sdkClass(recordClass),
                        timeRangeFilter = TimeRangeFilter.between(window.start, window.end),
                        pageSize = readPageSize,
                        pageToken = token.sdkPageToken,
                    ),
                )
            val sdkToken = response.pageToken
            val nextToken =
                when {
                    sdkToken != null -> PageToken(token.index, sdkToken).encode()
                    token.index + 1 < classes.size -> PageToken(token.index + 1, null).encode()
                    else -> null
                }
            HcRecordsPage(
                records =
                    response.records.mapNotNull { record ->
                        when (record) {
                            is StepsRecord -> record.toHcStepsRecord()
                            is TotalCaloriesBurnedRecord -> record.toHcCaloriesRecord()
                            is ActiveCaloriesBurnedRecord -> record.toHcCaloriesRecord()
                            is WeightRecord -> record.toHcWeightRecord()
                            is ExerciseSessionRecord -> record.toHcExerciseRecord()
                            is SleepSessionRecord -> record.toHcSleepRecord()
                            is HeartRateRecord -> record.toHcHeartRateRecord()
                            is RestingHeartRateRecord -> record.toHcRestingHeartRateRecord()
                            else -> null
                        }
                    },
                nextPageToken = nextToken,
            )
        }

    override suspend fun aggregateDaily(
        type: HealthDataType,
        days: ClosedRange<LocalDate>,
        recordClasses: Set<HcRecordClass>,
    ): List<HcDailyAggregate> =
        withContext(io) {
            require(days.start <= days.endInclusive) { "empty day range" }
            val metrics = metricsFor(type, recordClasses)
            val request =
                AggregateGroupByPeriodRequest(
                    metrics = metrics.keys,
                    timeRangeFilter =
                        TimeRangeFilter.between(
                            days.start.atStartOfDay(),
                            days.endInclusive.plusDays(1).atStartOfDay(),
                        ),
                    timeRangeSlicer = Period.ofDays(1),
                )
            client().require().aggregateGroupByPeriod(request).mapNotNull { bucket ->
                val values = bucket.result.toValues(metrics)
                if (values.isEmpty()) null else HcDailyAggregate(bucket.startTime.toLocalDate(), values)
            }
        }

    override suspend fun aggregateHourly(
        type: HealthDataType,
        start: LocalDateTime,
        endExclusive: LocalDateTime,
        recordClasses: Set<HcRecordClass>,
    ): List<HcDurationAggregate> =
        withContext(io) {
            require(start < endExclusive) { "empty hourly range" }
            val metrics = metricsFor(type, recordClasses)
            val request =
                AggregateGroupByDurationRequest(
                    metrics = metrics.keys,
                    timeRangeFilter = TimeRangeFilter.between(start, endExclusive),
                    timeRangeSlicer = HOURLY_SLICER,
                )
            client().require().aggregateGroupByDuration(request).mapNotNull { bucket ->
                val values = bucket.result.toValues(metrics)
                // The bucket's own offset, never the device zone: a record from another zone must
                // land on the clock hour the user saw it at, and a DST day must keep both buckets.
                // The instant is the identity: on a fall-back day two buckets share the local hour.
                if (values.isEmpty()) {
                    null
                } else {
                    HcDurationAggregate(
                        startEpochMs = bucket.startTime.toEpochMilli(),
                        utcOffsetSeconds = bucket.zoneOffset.totalSeconds,
                        bucketStart = bucket.startTime.atOffset(bucket.zoneOffset).toLocalDateTime(),
                        values = values,
                    )
                }
            }
        }

    override suspend fun revokeAllPermissions() {
        withContext(io) { client().require().permissionController.revokeAllPermissions() }
    }

    private fun AggregationResult.toValues(metrics: Map<AggregateMetric<*>, HcMetric>): Map<HcMetric, Double> =
        buildMap {
            metrics.forEach { (metric, name) ->
                // A metric's converter decides its Kotlin type: `COUNT_TOTAL` yields a `Long` and
                // both energy totals yield an `Energy`. Handling only `Double` dropped every
                // calorie value, so the daily and hourly writers saw days without data.
                when (val value = this@toValues[metric]) {
                    is Long -> put(name, value.toDouble())
                    is Double -> put(name, value)
                    is Energy -> put(name, value.inKilocalories)
                    else -> Unit
                }
            }
        }

    private suspend fun featureAvailable(feature: Int): Boolean {
        val client = provider.clientOrNull() ?: return false
        return runCatching {
            client.features.getFeatureStatus(feature) == HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
        }.getOrDefault(false)
    }

    private fun client(): HealthConnectClient? = provider.clientOrNull()

    private fun HealthConnectClient?.require(): HealthConnectClient = this ?: throw HealthConnectUnavailableException()

    private fun validatedClasses(
        type: HealthDataType,
        requested: Set<HcRecordClass>,
    ): List<HcRecordClass> {
        require(requested.isNotEmpty()) { "at least one record class is required" }
        val allowed = HealthConnectRecordTypes.recordClassOf(type)
        require(requested.all { it in allowed }) { "$requested is not valid for $type" }
        return allowed.filter { it in requested }
    }

    private fun sdkClass(recordClass: HcRecordClass): KClass<out Record> =
        when (recordClass) {
            HcRecordClass.STEPS -> HealthConnectRecordTypes.of(HealthDataType.STEPS).single()
            HcRecordClass.CALORIES_TOTAL -> HealthConnectRecordTypes.of(HealthDataType.CALORIES)[0]
            HcRecordClass.CALORIES_ACTIVE -> HealthConnectRecordTypes.of(HealthDataType.CALORIES)[1]
            HcRecordClass.EXERCISE -> HealthConnectRecordTypes.of(HealthDataType.EXERCISE).single()
            HcRecordClass.SLEEP -> HealthConnectRecordTypes.of(HealthDataType.SLEEP).single()
            HcRecordClass.WEIGHT -> HealthConnectRecordTypes.of(HealthDataType.WEIGHT).single()
            HcRecordClass.HEART_RATE -> HealthConnectRecordTypes.of(HealthDataType.HEART_RATE)[0]
            HcRecordClass.RESTING_HEART_RATE -> HealthConnectRecordTypes.of(HealthDataType.HEART_RATE)[1]
        }

    private fun metricsFor(
        type: HealthDataType,
        recordClasses: Set<HcRecordClass>,
    ): Map<androidx.health.connect.client.aggregate.AggregateMetric<*>, HcMetric> =
        when (type) {
            HealthDataType.STEPS -> {
                require(HcRecordClass.STEPS in recordClasses) { "steps requires the steps class" }
                mapOf(StepsRecord.COUNT_TOTAL to HcMetric.STEPS_COUNT)
            }

            HealthDataType.CALORIES -> {
                require(
                    HcRecordClass.CALORIES_TOTAL in recordClasses || HcRecordClass.CALORIES_ACTIVE in recordClasses,
                ) { "calories requires at least one calorie class" }
                buildMap {
                    // The request carries only the classes that are actually granted: asking for an
                    // ungranted metric makes the whole call fail, losing the one we do have.
                    if (HcRecordClass.CALORIES_TOTAL in recordClasses) {
                        put(TotalCaloriesBurnedRecord.ENERGY_TOTAL, HcMetric.ENERGY_TOTAL_KCAL)
                    }
                    if (HcRecordClass.CALORIES_ACTIVE in recordClasses) {
                        put(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL, HcMetric.ENERGY_ACTIVE_KCAL)
                    }
                }
            }

            else -> throw IllegalArgumentException("daily aggregation is not implemented for $type yet")
        }

    companion object {
        const val READ_PAGE_SIZE: Int = 1000

        /** Fixed, never a `Period`: the Duration slicer is the only one the hourly call accepts. */
        private val HOURLY_SLICER: Duration = Duration.ofHours(1)
    }
}
