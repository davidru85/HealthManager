package com.ruizurraca.healthmanager.data.repository

import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.BasalMetabolicRateRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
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
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.model.SyncChangesResult
import com.ruizurraca.healthmanager.domain.repository.HealthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.Duration
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.reflect.KClass

@Singleton
class HealthRepositoryImpl @Inject constructor(
    private val db: AppDatabase,
    private val healthConnectDataSource: HealthConnectDataSource
) : HealthRepository {

    override fun getStepsRecordsFlow(): Flow<List<HealthRecord.Steps>> =
        db.stepsDao().getStepsFlow().map { list -> list.map { it.toDomain() } }

    override fun getWeightRecordsFlow(): Flow<List<HealthRecord.Weight>> =
        db.weightDao().getWeightFlow().map { list -> list.map { it.toDomain() } }

    override fun getSleepRecordsFlow(): Flow<List<HealthRecord.Sleep>> =
        db.sleepDao().getSleepFlow().map { list -> list.map { it.toDomain() } }

    override fun getHeartRateRecordsFlow(): Flow<List<HealthRecord.HeartRate>> =
        db.heartRateDao().getHeartRateFlow().map { list -> list.map { it.toDomain() } }

    override fun getCaloriesRecordsFlow(): Flow<List<HealthRecord.Calories>> =
        db.caloriesDao().getCaloriesFlow().map { list -> list.map { it.toDomain() } }

    override fun getExerciseRecordsFlow(): Flow<List<HealthRecord.ExerciseActivity>> =
        db.exerciseDao().getExerciseFlow().map { list -> list.map { it.toDomain() } }

    override suspend fun getStepsRecords(start: Instant, end: Instant): List<HealthRecord.Steps> =
        db.stepsDao().getSteps(start, end).map { it.toDomain() }

    override suspend fun getWeightRecords(start: Instant, end: Instant): List<HealthRecord.Weight> =
        db.weightDao().getWeight(start, end).map { it.toDomain() }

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
            db.sleepDao().deleteSleep(ids)
            db.heartRateDao().deleteHeartRate(ids)
            db.caloriesDao().deleteCalories(ids)
            db.exerciseDao().deleteExercise(ids)
        }
    }

    override suspend fun fetchStepsFromHealthConnect(start: Instant, end: Instant): List<HealthRecord.Steps> {
        val client = healthConnectDataSource.getClient() ?: return emptyList()
        val response = client.readRecords(
            ReadRecordsRequest(
                recordType = StepsRecord::class,
                timeRangeFilter = TimeRangeFilter.between(start, end)
            )
        )
        return response.records.map { record ->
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
        val response = client.readRecords(
            ReadRecordsRequest(
                recordType = WeightRecord::class,
                timeRangeFilter = TimeRangeFilter.between(start, end)
            )
        )
        return response.records.map { record ->
            HealthRecord.Weight(
                id = record.metadata.id,
                lastModifiedTime = record.metadata.lastModifiedTime,
                packageName = record.metadata.dataOrigin.packageName ?: "",
                time = record.time,
                weightKg = record.weight.inKilograms
            )
        }
    }

    override suspend fun fetchSleepFromHealthConnect(start: Instant, end: Instant): List<HealthRecord.Sleep> {
        val client = healthConnectDataSource.getClient() ?: return emptyList()
        val response = client.readRecords(
            ReadRecordsRequest(
                recordType = SleepSessionRecord::class,
                timeRangeFilter = TimeRangeFilter.between(start, end)
            )
        )
        return response.records.map { record ->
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
        val response = client.readRecords(
            ReadRecordsRequest(
                recordType = HeartRateRecord::class,
                timeRangeFilter = TimeRangeFilter.between(start, end)
            )
        )
        return response.records.map { record ->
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
    }

    override suspend fun fetchCaloriesFromHealthConnect(start: Instant, end: Instant): List<HealthRecord.Calories> {
        val client = healthConnectDataSource.getClient() ?: return emptyList()
        val active = client.readRecords(
            ReadRecordsRequest(
                recordType = ActiveCaloriesBurnedRecord::class,
                timeRangeFilter = TimeRangeFilter.between(start, end)
            )
        ).records.map { record ->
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
        val basal = client.readRecords(
            ReadRecordsRequest(
                recordType = BasalMetabolicRateRecord::class,
                timeRangeFilter = TimeRangeFilter.between(start, end)
            )
        ).records.map { record ->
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
        val response = client.readRecords(
            ReadRecordsRequest(
                recordType = ExerciseSessionRecord::class,
                timeRangeFilter = TimeRangeFilter.between(start, end)
            )
        )
        return response.records.map { record ->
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
            "weight" -> setOf(WeightRecord::class)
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
}
