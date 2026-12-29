package com.ruizurraca.healthmanager.core.database

import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.ruizurraca.healthmanager.core.database.converter.Converters
import com.ruizurraca.healthmanager.core.database.dao.CaloriesDao
import com.ruizurraca.healthmanager.core.database.dao.DirtyDayDao
import com.ruizurraca.healthmanager.core.database.dao.ExerciseDao
import com.ruizurraca.healthmanager.core.database.dao.HeartRateDao
import com.ruizurraca.healthmanager.core.database.dao.HeartRateRangeDao
import com.ruizurraca.healthmanager.core.database.dao.HeartRateRetentionDao
import com.ruizurraca.healthmanager.core.database.dao.HourlyDao
import com.ruizurraca.healthmanager.core.database.dao.RestingHeartRateDao
import com.ruizurraca.healthmanager.core.database.dao.SleepDao
import com.ruizurraca.healthmanager.core.database.dao.SourcePriorityDao
import com.ruizurraca.healthmanager.core.database.dao.StepsDao
import com.ruizurraca.healthmanager.core.database.dao.SyncStateDao
import com.ruizurraca.healthmanager.core.database.dao.TypeWipeDao
import com.ruizurraca.healthmanager.core.database.dao.WeightDao
import com.ruizurraca.healthmanager.core.database.entity.CaloriesRecordEntity
import com.ruizurraca.healthmanager.core.database.entity.DailyCaloriesEntity
import com.ruizurraca.healthmanager.core.database.entity.DailyHeartRateEntity
import com.ruizurraca.healthmanager.core.database.entity.DailyStepsEntity
import com.ruizurraca.healthmanager.core.database.entity.DirtyDayEntity
import com.ruizurraca.healthmanager.core.database.entity.ExerciseSessionEntity
import com.ruizurraca.healthmanager.core.database.entity.HeartRateBucketEntity
import com.ruizurraca.healthmanager.core.database.entity.HeartRateSampleEntity
import com.ruizurraca.healthmanager.core.database.entity.HeartRateSeriesEntity
import com.ruizurraca.healthmanager.core.database.entity.HourlyCaloriesEntity
import com.ruizurraca.healthmanager.core.database.entity.HourlyStepsEntity
import com.ruizurraca.healthmanager.core.database.entity.RestingHeartRateEntity
import com.ruizurraca.healthmanager.core.database.entity.SleepSessionEntity
import com.ruizurraca.healthmanager.core.database.entity.SleepStageEntity
import com.ruizurraca.healthmanager.core.database.entity.SourcePriorityEntity
import com.ruizurraca.healthmanager.core.database.entity.StepsRecordEntity
import com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity
import com.ruizurraca.healthmanager.core.database.entity.WeightRecordEntity

@Database(
    entities = [
        StepsRecordEntity::class,
        DailyStepsEntity::class,
        SyncStateEntity::class,
        DirtyDayEntity::class,
        CaloriesRecordEntity::class,
        DailyCaloriesEntity::class,
        WeightRecordEntity::class,
        SourcePriorityEntity::class,
        ExerciseSessionEntity::class,
        SleepSessionEntity::class,
        SleepStageEntity::class,
        HeartRateSeriesEntity::class,
        HeartRateSampleEntity::class,
        HeartRateBucketEntity::class,
        DailyHeartRateEntity::class,
        RestingHeartRateEntity::class,
        HourlyStepsEntity::class,
        HourlyCaloriesEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
@ColumnTypeConverters(Converters::class)
abstract class HealthDatabase : RoomDatabase() {
    abstract fun stepsDao(): StepsDao

    abstract fun syncStateDao(): SyncStateDao

    abstract fun dirtyDayDao(): DirtyDayDao

    abstract fun typeWipeDao(): TypeWipeDao

    abstract fun caloriesDao(): CaloriesDao

    abstract fun weightDao(): WeightDao

    abstract fun sourcePriorityDao(): SourcePriorityDao

    abstract fun exerciseDao(): ExerciseDao

    abstract fun sleepDao(): SleepDao

    abstract fun heartRateDao(): HeartRateDao

    abstract fun restingHeartRateDao(): RestingHeartRateDao

    abstract fun heartRateRetentionDao(): HeartRateRetentionDao

    abstract fun heartRateRefreshDao(): com.ruizurraca.healthmanager.core.database.dao.HeartRateRefreshDao

    abstract fun heartRateRangeDao(): HeartRateRangeDao

    abstract fun hourlyDao(): HourlyDao
}
