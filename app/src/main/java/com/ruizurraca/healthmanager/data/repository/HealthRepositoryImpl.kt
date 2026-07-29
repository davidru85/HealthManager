package com.ruizurraca.healthmanager.data.repository

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.BasalMetabolicRateRecord
import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.AggregateGroupByDurationRequest
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.ChangesTokenRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.changes.UpsertionChange
import androidx.health.connect.client.changes.DeletionChange
import androidx.room.withTransaction
import com.ruizurraca.healthmanager.data.database.AppDatabase
import com.ruizurraca.healthmanager.data.database.toEntity
import com.ruizurraca.healthmanager.data.database.toDomain
import com.ruizurraca.healthmanager.data.health.HealthConnectDataSource
import com.ruizurraca.healthmanager.domain.analytics.AggregationWindows
import com.ruizurraca.healthmanager.domain.analytics.DateRange
import com.ruizurraca.healthmanager.domain.model.DailyCalorieTotal
import com.ruizurraca.healthmanager.domain.model.DailyStepTotal
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.model.HourlyStepTotal
import com.ruizurraca.healthmanager.domain.model.SyncChangesResult
import com.ruizurraca.healthmanager.domain.repository.CrashReporter
import com.ruizurraca.healthmanager.domain.repository.HealthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.Duration
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.reflect.KClass

@Singleton
class HealthRepositoryImpl @Inject constructor(
    private val db: AppDatabase,
    private val healthConnectDataSource: HealthConnectDataSource,
    private val crashReporter: CrashReporter
) : HealthRepository {

    override fun getStepsRecordsFlow(): Flow<List<HealthRecord.Steps>> =
        db.stepsDao().getStepsFlow().map { list -> list.map { it.toDomain() } }

    override fun getWeightRecordsFlow(): Flow<List<HealthRecord.Weight>> =
        db.weightDao().getWeightFlow().map { list -> list.map { it.toDomain() } }

    override fun getBodyFatRecordsFlow(): Flow<List<HealthRecord.BodyFat>> =
        db.bodyFatDao().getBodyFatFlow().map { list -> list.map { it.toDomain() } }

    override fun getSleepRecordsFlow(): Flow<List<HealthRecord.Sleep>> =
        db.sleepDao().getSleepFlow().map { list -> list.map { it.toDomain() } }

    override fun getHeartRateRecordsFlow(): Flow<List<HealthRecord.HeartRate>> =
        db.heartRateDao().getHeartRateFlow().map { list -> list.map { it.toDomain() } }

    override fun getHeartRateRecordsFlow(start: Instant, end: Instant): Flow<List<HealthRecord.HeartRate>> =
        db.heartRateDao().getHeartRateFlow(start, end).map { list -> list.map { it.toDomain() } }

    override fun getCaloriesRecordsFlow(): Flow<List<HealthRecord.Calories>> =
        db.caloriesDao().getCaloriesFlow().map { list -> list.map { it.toDomain() } }

    override fun getExerciseRecordsFlow(): Flow<List<HealthRecord.ExerciseActivity>> =
        db.exerciseDao().getExerciseFlow().map { list -> list.map { it.toDomain() } }

    override suspend fun getStepsRecords(start: Instant, end: Instant): List<HealthRecord.Steps> =
        db.stepsDao().getSteps(start, end).map { it.toDomain() }

    override suspend fun getWeightRecords(start: Instant, end: Instant): List<HealthRecord.Weight> =
        db.weightDao().getWeight(start, end).map { it.toDomain() }

    override suspend fun getBodyFatRecords(start: Instant, end: Instant): List<HealthRecord.BodyFat> =
        db.bodyFatDao().getBodyFat(start, end).map { it.toDomain() }

    override suspend fun getSleepRecords(start: Instant, end: Instant): List<HealthRecord.Sleep> =
        db.sleepDao().getSleep(start, end).map { it.toDomain() }

    override suspend fun getHeartRateRecords(start: Instant, end: Instant): List<HealthRecord.HeartRate> =
        db.heartRateDao().getHeartRate(start, end).map { it.toDomain() }

    override suspend fun getCaloriesRecords(start: Instant, end: Instant): List<HealthRecord.Calories> =
        db.caloriesDao().getCalories(start, end).map { it.toDomain() }

    override suspend fun getExerciseRecords(start: Instant, end: Instant): List<HealthRecord.ExerciseActivity> =
        db.exerciseDao().getExercise(start, end).map { it.toDomain() }

    override suspend fun insertSteps(records: List<HealthRecord.Steps>) {
        db.stepsDao().insertSteps(records.map { it.toEntity() })
    }

    override suspend fun insertWeight(records: List<HealthRecord.Weight>) {
        db.weightDao().insertWeight(records.map { it.toEntity() })
    }

    override suspend fun insertBodyFat(records: List<HealthRecord.BodyFat>) {
        db.bodyFatDao().insertBodyFat(records.map { it.toEntity() })
    }

    override suspend fun insertSleep(records: List<HealthRecord.Sleep>) {
        db.sleepDao().insertSleep(records.map { it.toEntity() })
    }

    override suspend fun insertHeartRate(records: List<HealthRecord.HeartRate>) {
        db.heartRateDao().insertHeartRate(records.map { it.toEntity() })
    }

    override suspend fun insertCalories(records: List<HealthRecord.Calories>) {
        db.caloriesDao().insertCalories(records.map { it.toEntity() })
    }

    override suspend fun insertExercise(records: List<HealthRecord.ExerciseActivity>) {
        db.exerciseDao().insertExercise(records.map { it.toEntity() })
    }

    override suspend fun deleteRecords(ids: List<String>) {
        db.withTransaction {
            // Delete from all tables
            db.stepsDao().deleteSteps(ids)
            db.weightDao().deleteWeight(ids)
            db.bodyFatDao().deleteBodyFat(ids)
            db.sleepDao().deleteSleep(ids)
            db.heartRateDao().deleteHeartRate(ids)
            db.caloriesDao().deleteCalories(ids)
            db.exerciseDao().deleteExercise(ids)
        }
    }

    /**
     * Reads every page of a record type in the window and processes them via [onPageRead].
     * This avoids accumulating all records in memory for large datasets.
     */
    private suspend fun <T : Record> HealthConnectClient.readRecordsPaged(
        recordType: KClass<T>,
        start: Instant,
        end: Instant,
        onPageRead: suspend (List<T>) -> Unit
    ) {
        var token: String? = null
        var pages = 0
        do {
            val response = readRecords(
                ReadRecordsRequest(
                    recordType = recordType,
                    timeRangeFilter = TimeRangeFilter.between(start, end),
                    pageToken = token
                )
            )
            if (response.records.isNotEmpty()) {
                onPageRead(response.records)
            }
            token = response.pageToken
            pages++
        } while (token != null && pages < MAX_READ_PAGES)

        if (token != null) {
            crashReporter.logNonFatal(
                IllegalStateException("readRecords hit the $MAX_READ_PAGES page cap"),
                "Truncated read of ${recordType.simpleName} between $start and $end"
            )
        }
    }

    private suspend fun <T : Record> HealthConnectClient.readAllRecords(
        recordType: KClass<T>,
        start: Instant,
        end: Instant
    ): List<T> {
        val all = mutableListOf<T>()
        readRecordsPaged(recordType, start, end) { all += it }
        return all
    }

    override suspend fun fetchStepsFromHealthConnect(start: Instant, end: Instant): List<HealthRecord.Steps> {
        val client = healthConnectDataSource.getClient() ?: return emptyList()
        return client.readAllRecords(StepsRecord::class, start, end).map { record ->
            HealthRecord.Steps(
                id = record.metadata.id,
                lastModifiedTime = record.metadata.lastModifiedTime,
                packageName = record.metadata.dataOrigin.packageName ?: "",
                startTime = record.startTime,
                endTime = record.endTime,
                count = record.count
            )
        }
    }

    override suspend fun fetchWeightFromHealthConnect(start: Instant, end: Instant): List<HealthRecord.Weight> {
        val client = healthConnectDataSource.getClient() ?: return emptyList()
        return client.readAllRecords(WeightRecord::class, start, end).map { record ->
            HealthRecord.Weight(
                id = record.metadata.id,
                lastModifiedTime = record.metadata.lastModifiedTime,
                packageName = record.metadata.dataOrigin.packageName ?: "",
                time = record.time,
                weightKg = record.weight.inKilograms
            )
        }
    }

    override suspend fun fetchBodyFatFromHealthConnect(start: Instant, end: Instant): List<HealthRecord.BodyFat> {
        val client = healthConnectDataSource.getClient() ?: return emptyList()
        return client.readAllRecords(BodyFatRecord::class, start, end).map { record ->
            HealthRecord.BodyFat(
                id = record.metadata.id,
                lastModifiedTime = record.metadata.lastModifiedTime,
                packageName = record.metadata.dataOrigin.packageName ?: "",
                time = record.time,
                percentage = record.percentage.value
            )
        }
    }

    override suspend fun fetchSleepFromHealthConnect(start: Instant, end: Instant): List<HealthRecord.Sleep> {
        val client = healthConnectDataSource.getClient() ?: return emptyList()
        return client.readAllRecords(SleepSessionRecord::class, start, end).map { record ->
            HealthRecord.Sleep(
                id = record.metadata.id,
                lastModifiedTime = record.metadata.lastModifiedTime,
                packageName = record.metadata.dataOrigin.packageName ?: "",
                startTime = record.startTime,
                endTime = record.endTime,
                durationMinutes = Duration.between(record.startTime, record.endTime).toMinutes(),
                stages = mapSleepStages(record.stages)
            )
        }
    }

    override suspend fun fetchHeartRateFromHealthConnect(start: Instant, end: Instant): List<HealthRecord.HeartRate> {
        val client = healthConnectDataSource.getClient() ?: return emptyList()
        val all = mutableListOf<HealthRecord.HeartRate>()
        client.readRecordsPaged(HeartRateRecord::class, start, end) { records ->
            val mapped = records.map { record ->
                val samples = record.samples.map { sample ->
                    HealthRecord.HeartRateSample(sample.time, sample.beatsPerMinute.toInt())
                }
                val avg = if (samples.isNotEmpty()) samples.map { it.bpm }.average().toInt() else 0
                val max = if (samples.isNotEmpty()) samples.maxOf { it.bpm } else 0
                val min = if (samples.isNotEmpty()) samples.minOf { it.bpm } else 0
                HealthRecord.HeartRate(
                    id = record.metadata.id,
                    lastModifiedTime = record.metadata.lastModifiedTime,
                    packageName = record.metadata.dataOrigin.packageName ?: "",
                    startTime = record.startTime,
                    endTime = record.endTime,
                    minBpm = min,
                    maxBpm = max,
                    avgBpm = avg,
                    samples = samples
                )
            }
            all += mapped
        }
        return all
    }

    override suspend fun syncHeartRateRecords(start: Instant, end: Instant) {
        val client = healthConnectDataSource.getClient() ?: return
        client.readRecordsPaged(HeartRateRecord::class, start, end) { records ->
            val mapped = records.map { record ->
                val samples = record.samples.map { sample ->
                    HealthRecord.HeartRateSample(sample.time, sample.beatsPerMinute.toInt())
                }
                val avg = if (samples.isNotEmpty()) samples.map { it.bpm }.average().toInt() else 0
                val max = if (samples.isNotEmpty()) samples.maxOf { it.bpm } else 0
                val min = if (samples.isNotEmpty()) samples.minOf { it.bpm } else 0
                HealthRecord.HeartRate(
                    id = record.metadata.id,
                    lastModifiedTime = record.metadata.lastModifiedTime,
                    packageName = record.metadata.dataOrigin.packageName ?: "",
                    startTime = record.startTime,
                    endTime = record.endTime,
                    minBpm = min,
                    maxBpm = max,
                    avgBpm = avg,
                    samples = samples
                )
            }
            insertHeartRate(mapped)
        }
    }

    override suspend fun fetchDailyHeartRateSummariesFromHealthConnect(
        startDate: LocalDate,
        endDateExclusive: LocalDate
    ): List<com.ruizurraca.healthmanager.domain.analytics.DailyHeartRateSummary> {
        val client = healthConnectDataSource.getClient()
        if (client == null || !startDate.isBefore(endDateExclusive)) return emptyList()

        val summaries = mutableListOf<com.ruizurraca.healthmanager.domain.analytics.DailyHeartRateSummary>()

        AggregationWindows.chunk(startDate, endDateExclusive, DAILY_CHUNK_DAYS).forEach { range ->
            client.aggregateGroupByPeriod(
                AggregateGroupByPeriodRequest(
                    metrics = setOf(
                        HeartRateRecord.BPM_AVG,
                        HeartRateRecord.BPM_MAX,
                        HeartRateRecord.BPM_MIN,
                        HeartRateRecord.MEASUREMENTS_COUNT
                    ),
                    timeRangeFilter = localDayRange(range),
                    timeRangeSlicer = Period.ofDays(1)
                )
            ).forEach { bucket ->
                val date = bucket.startTime.toLocalDate()
                val avg = bucket.result[HeartRateRecord.BPM_AVG]
                if (avg != null) {
                    summaries.add(
                        com.ruizurraca.healthmanager.domain.analytics.DailyHeartRateSummary(
                            date = date,
                            avgBpm = avg.toInt(),
                            minBpm = bucket.result[HeartRateRecord.BPM_MIN]?.toInt() ?: 0,
                            maxBpm = bucket.result[HeartRateRecord.BPM_MAX]?.toInt() ?: 0,
                            sampleCount = bucket.result[HeartRateRecord.MEASUREMENTS_COUNT]?.toInt() ?: 0
                        )
                    )
                }
            }
        }
        return summaries
    }

    override suspend fun fetchCaloriesFromHealthConnect(start: Instant, end: Instant): List<HealthRecord.Calories> {
        val client = healthConnectDataSource.getClient() ?: return emptyList()
        val active = client.readAllRecords(ActiveCaloriesBurnedRecord::class, start, end).map { record ->
            HealthRecord.Calories(
                id = record.metadata.id,
                lastModifiedTime = record.metadata.lastModifiedTime,
                packageName = record.metadata.dataOrigin.packageName ?: "",
                startTime = record.startTime,
                endTime = record.endTime,
                calories = record.energy.inKilocalories,
                type = HealthRecord.Calories.CalorieType.ACTIVE
            )
        }
        val basal = client.readAllRecords(BasalMetabolicRateRecord::class, start, end).map { record ->
            HealthRecord.Calories(
                id = record.metadata.id,
                lastModifiedTime = record.metadata.lastModifiedTime,
                packageName = record.metadata.dataOrigin.packageName ?: "",
                startTime = record.time,
                endTime = record.time,
                calories = record.basalMetabolicRate.inKilocaloriesPerDay,
                type = HealthRecord.Calories.CalorieType.BASAL
            )
        }
        return active + basal
    }

    override suspend fun fetchExerciseFromHealthConnect(start: Instant, end: Instant): List<HealthRecord.ExerciseActivity> {
        val client = healthConnectDataSource.getClient() ?: return emptyList()
        return client.readAllRecords(ExerciseSessionRecord::class, start, end).map { record ->
            HealthRecord.ExerciseActivity(
                id = record.metadata.id,
                lastModifiedTime = record.metadata.lastModifiedTime,
                packageName = record.metadata.dataOrigin.packageName ?: "",
                startTime = record.startTime,
                endTime = record.endTime,
                exerciseType = mapExerciseTypeToString(record.exerciseType),
                title = record.title,
                notes = record.notes
            )
        }
    }

    override suspend fun fetchDailyStepTotalsFromHealthConnect(
        startDate: LocalDate,
        endDateExclusive: LocalDate
    ): List<DailyStepTotal> {
        val client = healthConnectDataSource.getClient()
        if (client == null || !startDate.isBefore(endDateExclusive)) return emptyList()

        // Seed every day with zero. Health Connect omits buckets that no record contributed
        // to, so without this a gap would be indistinguishable from "not synced yet".
        val totals = linkedMapOf<LocalDate, Long>()
        AggregationWindows.datesBetween(startDate, endDateExclusive.minusDays(1))
            .forEach { totals[it] = 0L }

        AggregationWindows.chunk(startDate, endDateExclusive, DAILY_CHUNK_DAYS).forEach { range ->
            client.aggregateGroupByPeriod(
                AggregateGroupByPeriodRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = localDayRange(range),
                    timeRangeSlicer = Period.ofDays(1)
                )
            ).forEach { bucket ->
                val date = bucket.startTime.toLocalDate()
                if (totals.containsKey(date)) {
                    totals[date] = bucket.result[StepsRecord.COUNT_TOTAL] ?: 0L
                }
            }
        }
        return totals.map { (date, count) -> DailyStepTotal(date, count) }
    }

    override suspend fun fetchHourlyStepTotalsFromHealthConnect(date: LocalDate): List<HourlyStepTotal> {
        val client = healthConnectDataSource.getClient() ?: return emptyList()
        val zone = ZoneId.systemDefault()
        val buckets = LongArray(HOURS_PER_DAY)

        client.aggregateGroupByDuration(
            AggregateGroupByDurationRequest(
                metrics = setOf(StepsRecord.COUNT_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(
                    date.atStartOfDay(zone).toInstant(),
                    date.plusDays(1).atStartOfDay(zone).toInstant()
                ),
                timeRangeSlicer = Duration.ofHours(1)
            )
        ).forEach { bucket ->
            // Never index buckets by position: hours with no data are omitted from the
            // response. Deriving the hour from the bucket's own start also folds a 25-hour
            // DST day correctly, where two buckets map onto the same local hour.
            val hour = bucket.startTime.atZone(zone).hour
            buckets[hour] += bucket.result[StepsRecord.COUNT_TOTAL] ?: 0L
        }
        return buckets.mapIndexed { hour, count -> HourlyStepTotal(date, hour, count) }
    }

    override suspend fun fetchDailyCalorieTotalsFromHealthConnect(
        startDate: LocalDate,
        endDateExclusive: LocalDate
    ): List<DailyCalorieTotal> {
        val client = healthConnectDataSource.getClient()
        if (client == null || !startDate.isBefore(endDateExclusive)) return emptyList()

        val totals = linkedMapOf<LocalDate, DailyCalorieTotal>()
        AggregationWindows.datesBetween(startDate, endDateExclusive.minusDays(1))
            .forEach { totals[it] = DailyCalorieTotal(it, 0.0, 0.0) }

        AggregationWindows.chunk(startDate, endDateExclusive, DAILY_CHUNK_DAYS).forEach { range ->
            client.aggregateGroupByPeriod(
                AggregateGroupByPeriodRequest(
                    metrics = setOf(
                        ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL,
                        // BASAL_CALORIES_TOTAL integrates the basal metabolic *rate* over the
                        // bucket. Summing raw BasalMetabolicRateRecord samples instead — as
                        // the record-based path does — multiplies the day's true figure by
                        // the number of samples the device wrote.
                        BasalMetabolicRateRecord.BASAL_CALORIES_TOTAL
                    ),
                    timeRangeFilter = localDayRange(range),
                    timeRangeSlicer = Period.ofDays(1)
                )
            ).forEach { bucket ->
                val date = bucket.startTime.toLocalDate()
                if (totals.containsKey(date)) {
                    totals[date] = DailyCalorieTotal(
                        date = date,
                        activeKcal = bucket.result[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]
                            ?.inKilocalories ?: 0.0,
                        basalKcal = bucket.result[BasalMetabolicRateRecord.BASAL_CALORIES_TOTAL]
                            ?.inKilocalories ?: 0.0
                    )
                }
            }
        }
        return totals.values.toList()
    }

    /**
     * [AggregateGroupByPeriodRequest] rejects an `Instant`-based filter in its `init` block —
     * it must be given local wall-clock bounds. That is also what makes `Period.ofDays(1)`
     * correct across DST, where a local day is 23 or 25 hours long.
     */
    private fun localDayRange(range: DateRange): TimeRangeFilter = TimeRangeFilter.between(
        range.start.atStartOfDay(),
        range.endInclusive.plusDays(1).atStartOfDay()
    )

    override suspend fun getChangesToken(category: String): String {
        val client = healthConnectDataSource.getClient() ?: throw IllegalStateException("Health Connect Client not available")
        val types = getRecordTypesForCategory(category)
        return client.getChangesToken(ChangesTokenRequest(types))
    }

    override suspend fun getChanges(category: String, token: String): SyncChangesResult {
        val client = healthConnectDataSource.getClient() ?: throw IllegalStateException("Health Connect Client not available")
        val response = client.getChanges(token)
        
        val upserts = mutableListOf<HealthRecord>()
        val deletes = mutableListOf<String>()

        response.changes.forEach { change ->
            when (change) {
                is UpsertionChange -> {
                    val domainRecord = mapHealthConnectRecordToDomain(change.record)
                    if (domainRecord != null) {
                        upserts.add(domainRecord)
                    }
                }
                is DeletionChange -> {
                    deletes.add(change.recordId)
                }
            }
        }

        return SyncChangesResult(
            upsertedRecords = upserts,
            deletedIds = deletes,
            nextChangesToken = response.nextChangesToken,
            hasMore = response.hasMore
        )
    }

    private fun getRecordTypesForCategory(category: String): Set<KClass<out Record>> {
        return when (category.lowercase()) {
            "steps" -> setOf(StepsRecord::class)
            "weight" -> setOf(WeightRecord::class, BodyFatRecord::class)
            "sleep" -> setOf(SleepSessionRecord::class)
            "heart_rate" -> setOf(HeartRateRecord::class)
            "calories" -> setOf(ActiveCaloriesBurnedRecord::class, BasalMetabolicRateRecord::class)
            "activity" -> setOf(ExerciseSessionRecord::class)
            else -> throw IllegalArgumentException("Unknown category: $category")
        }
    }

    private fun mapHealthConnectRecordToDomain(record: Record): HealthRecord? {
        return when (record) {
            is StepsRecord -> HealthRecord.Steps(
                id = record.metadata.id,
                lastModifiedTime = record.metadata.lastModifiedTime,
                packageName = record.metadata.dataOrigin.packageName ?: "",
                startTime = record.startTime,
                endTime = record.endTime,
                count = record.count
            )
            is WeightRecord -> HealthRecord.Weight(
                id = record.metadata.id,
                lastModifiedTime = record.metadata.lastModifiedTime,
                packageName = record.metadata.dataOrigin.packageName ?: "",
                time = record.time,
                weightKg = record.weight.inKilograms
            )
            is BodyFatRecord -> HealthRecord.BodyFat(
                id = record.metadata.id,
                lastModifiedTime = record.metadata.lastModifiedTime,
                packageName = record.metadata.dataOrigin.packageName ?: "",
                time = record.time,
                percentage = record.percentage.value
            )
            is SleepSessionRecord -> HealthRecord.Sleep(
                id = record.metadata.id,
                lastModifiedTime = record.metadata.lastModifiedTime,
                packageName = record.metadata.dataOrigin.packageName ?: "",
                startTime = record.startTime,
                endTime = record.endTime,
                durationMinutes = Duration.between(record.startTime, record.endTime).toMinutes(),
                stages = mapSleepStages(record.stages)
            )
            is HeartRateRecord -> {
                val samples = record.samples.map { sample ->
                    HealthRecord.HeartRateSample(sample.time, sample.beatsPerMinute.toInt())
                }
                val avg = if (samples.isNotEmpty()) samples.map { it.bpm }.average().toInt() else 0
                val max = if (samples.isNotEmpty()) samples.maxOf { it.bpm } else 0
                val min = if (samples.isNotEmpty()) samples.minOf { it.bpm } else 0
                HealthRecord.HeartRate(
                    id = record.metadata.id,
                    lastModifiedTime = record.metadata.lastModifiedTime,
                    packageName = record.metadata.dataOrigin.packageName ?: "",
                    startTime = record.startTime,
                    endTime = record.endTime,
                    minBpm = min,
                    maxBpm = max,
                    avgBpm = avg,
                    samples = samples
                )
            }
            is ActiveCaloriesBurnedRecord -> HealthRecord.Calories(
                id = record.metadata.id,
                lastModifiedTime = record.metadata.lastModifiedTime,
                packageName = record.metadata.dataOrigin.packageName ?: "",
                startTime = record.startTime,
                endTime = record.endTime,
                calories = record.energy.inKilocalories,
                type = HealthRecord.Calories.CalorieType.ACTIVE
            )
            is BasalMetabolicRateRecord -> HealthRecord.Calories(
                id = record.metadata.id,
                lastModifiedTime = record.metadata.lastModifiedTime,
                packageName = record.metadata.dataOrigin.packageName ?: "",
                startTime = record.time,
                endTime = record.time,
                calories = record.basalMetabolicRate.inKilocaloriesPerDay,
                type = HealthRecord.Calories.CalorieType.BASAL
            )
            is ExerciseSessionRecord -> HealthRecord.ExerciseActivity(
                id = record.metadata.id,
                lastModifiedTime = record.metadata.lastModifiedTime,
                packageName = record.metadata.dataOrigin.packageName ?: "",
                startTime = record.startTime,
                endTime = record.endTime,
                exerciseType = mapExerciseTypeToString(record.exerciseType),
                title = record.title,
                notes = record.notes
            )
            else -> null
        }
    }

    private fun mapSleepStages(stages: List<SleepSessionRecord.Stage>): List<HealthRecord.SleepStage> {
        return stages.map { stage ->
            HealthRecord.SleepStage(
                type = mapSleepStageType(stage.stage),
                startTime = stage.startTime,
                endTime = stage.endTime,
                durationMinutes = Duration.between(stage.startTime, stage.endTime).toMinutes()
            )
        }.sortedBy { it.startTime }
    }

    private fun mapSleepStageType(stage: Int): HealthRecord.SleepStageType {
        return when (stage) {
            SleepSessionRecord.STAGE_TYPE_AWAKE,
            SleepSessionRecord.STAGE_TYPE_AWAKE_IN_BED -> HealthRecord.SleepStageType.AWAKE
            SleepSessionRecord.STAGE_TYPE_SLEEPING -> HealthRecord.SleepStageType.SLEEPING
            SleepSessionRecord.STAGE_TYPE_OUT_OF_BED -> HealthRecord.SleepStageType.OUT_OF_BED
            SleepSessionRecord.STAGE_TYPE_LIGHT -> HealthRecord.SleepStageType.LIGHT
            SleepSessionRecord.STAGE_TYPE_DEEP -> HealthRecord.SleepStageType.DEEP
            SleepSessionRecord.STAGE_TYPE_REM -> HealthRecord.SleepStageType.REM
            else -> HealthRecord.SleepStageType.UNKNOWN
        }
    }

    private fun mapExerciseTypeToString(type: Int): String {
        return when (type) {
            ExerciseSessionRecord.EXERCISE_TYPE_RUNNING -> "Running"
            ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> "Walking"
            ExerciseSessionRecord.EXERCISE_TYPE_BIKING -> "Biking"
            ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL,
            ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER -> "Swimming"
            ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING -> "Strength Training"
            else -> "Exercise"
        }
    }

    private companion object {
        /** Backstop against a pathological pagination loop; 500 pages is ~500k records. */
        const val MAX_READ_PAGES = 500

        /**
         * Days per aggregation request. A response crosses a Binder transaction in one piece,
         * so asking for 730 daily buckets at once risks `TransactionTooLargeException`.
         */
        const val DAILY_CHUNK_DAYS = 32L

        const val HOURS_PER_DAY = 24
    }
}
