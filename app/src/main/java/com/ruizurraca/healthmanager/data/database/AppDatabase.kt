package com.ruizurraca.healthmanager.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        StepsEntity::class,
        WeightEntity::class,
        SleepEntity::class,
        HeartRateEntity::class,
        CaloriesEntity::class,
        ExerciseEntity::class,
        BodyFatEntity::class,
        SyncMetadataEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun stepsDao(): StepsDao
    abstract fun weightDao(): WeightDao
    abstract fun bodyFatDao(): BodyFatDao
    abstract fun sleepDao(): SleepDao
    abstract fun heartRateDao(): HeartRateDao
    abstract fun caloriesDao(): CaloriesDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun syncMetadataDao(): SyncMetadataDao
}
