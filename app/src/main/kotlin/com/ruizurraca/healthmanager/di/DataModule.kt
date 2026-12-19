package com.ruizurraca.healthmanager.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.ruizurraca.healthmanager.core.data.access.HealthAccessRepositoryImpl
import com.ruizurraca.healthmanager.core.data.di.ApplicationScope
import com.ruizurraca.healthmanager.core.data.repository.CaloriesRepositoryImpl
import com.ruizurraca.healthmanager.core.data.repository.ExerciseRepositoryImpl
import com.ruizurraca.healthmanager.core.data.repository.HeartRateRepositoryImpl
import com.ruizurraca.healthmanager.core.data.repository.SleepRepositoryImpl
import com.ruizurraca.healthmanager.core.data.repository.StepsRepositoryImpl
import com.ruizurraca.healthmanager.core.data.repository.WeightRepositoryImpl
import com.ruizurraca.healthmanager.core.data.settings.LegacyCleanupFlag
import com.ruizurraca.healthmanager.core.data.settings.SettingsRepositoryImpl
import com.ruizurraca.healthmanager.core.domain.DayAssigner
import com.ruizurraca.healthmanager.core.domain.repository.CaloriesRepository
import com.ruizurraca.healthmanager.core.domain.repository.ExerciseRepository
import com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository
import com.ruizurraca.healthmanager.core.domain.repository.HeartRateRepository
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.domain.repository.SleepRepository
import com.ruizurraca.healthmanager.core.domain.repository.StepsRepository
import com.ruizurraca.healthmanager.core.domain.repository.WeightRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {
    @Binds
    abstract fun stepsRepository(impl: StepsRepositoryImpl): StepsRepository

    @Binds
    abstract fun settingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    abstract fun dataLifecycle(
        impl: com.ruizurraca.healthmanager.core.data.wipe.DataWiper,
    ): com.ruizurraca.healthmanager.core.domain.repository.DataLifecycleRepository

    @Binds
    abstract fun legacyCleanupFlag(impl: SettingsRepositoryImpl): LegacyCleanupFlag

    @Binds
    abstract fun healthAccessRepository(impl: HealthAccessRepositoryImpl): HealthAccessRepository

    @Binds
    abstract fun caloriesRepository(impl: CaloriesRepositoryImpl): CaloriesRepository

    @Binds
    abstract fun syncRepository(
        impl: com.ruizurraca.healthmanager.core.data.repository.SyncRepositoryImpl,
    ): com.ruizurraca.healthmanager.core.domain.repository.SyncRepository

    @Binds
    abstract fun sourcePriorityRepository(
        impl: com.ruizurraca.healthmanager.core.data.repository.SourcePriorityRepositoryImpl,
    ): com.ruizurraca.healthmanager.core.domain.repository.SourcePriorityRepository

    @Binds
    abstract fun weightRepository(impl: WeightRepositoryImpl): WeightRepository

    @Binds
    abstract fun exerciseRepository(impl: ExerciseRepositoryImpl): ExerciseRepository

    @Binds
    abstract fun sleepRepository(impl: SleepRepositoryImpl): SleepRepository

    @Binds
    abstract fun heartRateRepository(impl: HeartRateRepositoryImpl): HeartRateRepository

    companion object {
        /** The adapter is a concrete class: Hilt needs this because its two inputs are provided. */
        @Provides
        @Singleton
        fun syncRepositoryImpl(
            coordinator: com.ruizurraca.healthmanager.core.data.sync.SyncCoordinator,
            typeStates: com.ruizurraca.healthmanager.core.data.repository.TypeSyncStateReader,
        ): com.ruizurraca.healthmanager.core.data.repository.SyncRepositoryImpl =
            com.ruizurraca.healthmanager.core.data.repository
                .SyncRepositoryImpl(coordinator) { typeStates.observe() }

        @Provides
        @Singleton
        fun sourcePriorityRepositoryImpl(
            databaseAccess: com.ruizurraca.healthmanager.core.database.access.DatabaseAccess,
            store: com.ruizurraca.healthmanager.core.data.sync.SourcePriorityStore,
            recomputer: com.ruizurraca.healthmanager.core.data.repository.SourcePriorityRecomputer,
        ): com.ruizurraca.healthmanager.core.data.repository.SourcePriorityRepositoryImpl =
            com.ruizurraca.healthmanager.core.data.repository
                .SourcePriorityRepositoryImpl(databaseAccess, store) { type -> recomputer.recompute(type) }

        @Provides
        @Singleton
        fun sourcePriorityRecomputer(
            coordinator: com.ruizurraca.healthmanager.core.data.sync.SyncCoordinator,
            databaseAccess: com.ruizurraca.healthmanager.core.database.access.DatabaseAccess,
            weight: com.ruizurraca.healthmanager.core.data.sync.weight.WeightDuplicateResolver,
            exercise: com.ruizurraca.healthmanager.core.data.sync.exercise.ExerciseDuplicateResolver,
            sleep: com.ruizurraca.healthmanager.core.data.sync.sleep.SleepDuplicateResolver,
            heartRate: com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateDayResolver,
        ): com.ruizurraca.healthmanager.core.data.repository.SourcePriorityRecomputer =
            com.ruizurraca.healthmanager.core.data.repository
                .SourcePriorityRecomputer(coordinator, databaseAccess, weight, exercise, sleep, heartRate)

        @Provides
        @Singleton
        fun typeSyncStates(
            databaseAccess: com.ruizurraca.healthmanager.core.database.access.DatabaseAccess,
        ): com.ruizurraca.healthmanager.core.data.repository.TypeSyncStateReader =
            com.ruizurraca.healthmanager.core.data.repository
                .TypeSyncStateReader(databaseAccess)

        @Provides
        @Singleton
        fun dayAssigner(deviceZone: @JvmSuppressWildcards () -> java.time.ZoneId): DayAssigner = DayAssigner(deviceZone)

        @Provides
        @Singleton
        fun preferences(
            @ApplicationContext context: Context,
            @ApplicationScope scope: CoroutineScope,
        ): DataStore<Preferences> =
            PreferenceDataStoreFactory.create(scope = scope) {
                context.preferencesDataStoreFile("settings")
            }
    }
}
