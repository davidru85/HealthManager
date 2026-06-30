package com.ruizurraca.healthmanager.di

import android.content.Context
import androidx.room.Room
import com.ruizurraca.healthmanager.data.database.AppDatabase
import com.ruizurraca.healthmanager.data.database.Converters
import com.ruizurraca.healthmanager.data.database.StepsDao
import com.ruizurraca.healthmanager.data.database.WeightDao
import com.ruizurraca.healthmanager.data.database.SleepDao
import com.ruizurraca.healthmanager.data.database.HeartRateDao
import com.ruizurraca.healthmanager.data.database.CaloriesDao
import com.ruizurraca.healthmanager.data.database.ExerciseDao
import com.ruizurraca.healthmanager.data.database.SyncMetadataDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
        converters: Converters
    ): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "health_manager_database"
        ).addTypeConverter(converters)
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    fun provideStepsDao(db: AppDatabase): StepsDao = db.stepsDao()

    @Provides
    fun provideWeightDao(db: AppDatabase): WeightDao = db.weightDao()

    @Provides
    fun provideSleepDao(db: AppDatabase): SleepDao = db.sleepDao()

    @Provides
    fun provideHeartRateDao(db: AppDatabase): HeartRateDao = db.heartRateDao()

    @Provides
    fun provideCaloriesDao(db: AppDatabase): CaloriesDao = db.caloriesDao()

    @Provides
    fun provideExerciseDao(db: AppDatabase): ExerciseDao = db.exerciseDao()

    @Provides
    fun provideSyncMetadataDao(db: AppDatabase): SyncMetadataDao = db.syncMetadataDao()
}
