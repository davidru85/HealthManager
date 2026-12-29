package com.ruizurraca.healthmanager.di

import android.content.Context
import androidx.work.WorkManager
import com.ruizurraca.healthmanager.core.data.sync.SyncLogger
import com.ruizurraca.healthmanager.core.data.work.SyncScheduler
import com.ruizurraca.healthmanager.core.data.work.WorkManagerSyncScheduler
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** WorkManager is created by the app's own Configuration.Provider, never by the default initializer. */
@Module
@InstallIn(SingletonComponent::class)
object WorkModule {
    @Provides
    @Singleton
    fun workManager(
        @ApplicationContext context: Context,
    ): WorkManager = WorkManager.getInstance(context)

    @Provides
    @Singleton
    fun syncScheduler(workManager: WorkManager): SyncScheduler = WorkManagerSyncScheduler(workManager)

    /**
     * Counts and class names only: a log line must never carry a health value or a date. The lines
     * are kept in a bounded in-memory buffer rather than written to logcat, because the project rule
     * forbids logging health data and a buffer is inspectable in the debug bench without leaking to
     * the system log.
     */
    @Provides
    @Singleton
    fun syncLogger(recorder: com.ruizurraca.healthmanager.sync.SyncLogRecorder): SyncLogger =
        SyncLogger { line -> recorder.record(line) }

    @Provides
    @Singleton
    fun reminderScheduler(workManager: WorkManager): com.ruizurraca.healthmanager.core.data.work.ReminderScheduler =
        com.ruizurraca.healthmanager.core.data.work
            .WorkManagerReminderScheduler(workManager)

    @Provides
    @Singleton
    fun reminderNotifier(
        @ApplicationContext context: Context,
    ): com.ruizurraca.healthmanager.core.data.notification.ReminderNotifier =
        com.ruizurraca.healthmanager.notification
            .ReminderNotifierImpl(context)

    @Provides
    @Singleton
    fun lastSyncSuccessReader(
        database: com.ruizurraca.healthmanager.core.database.HealthDatabase,
    ): com.ruizurraca.healthmanager.core.data.work.LastSyncSuccessReader =
        com.ruizurraca.healthmanager.core.data.work
            .RoomLastSyncSuccessReader(database.syncStateDao())

    @Provides
    @Singleton
    fun retentionScheduler(workManager: WorkManager): com.ruizurraca.healthmanager.core.data.work.RetentionScheduler =
        com.ruizurraca.healthmanager.core.data.work
            .WorkManagerRetentionScheduler(workManager)

    @Provides
    @Singleton
    fun heartRateRetention(
        database: com.ruizurraca.healthmanager.core.database.HealthDatabase,
        transactionRunner: com.ruizurraca.healthmanager.core.database.TransactionRunner,
        clock: java.time.Clock,
        deviceZone: @kotlin.jvm.JvmSuppressWildcards () -> java.time.ZoneId,
    ): com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateRetention =
        com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateRetention(
            heartRateDao = database.heartRateRetentionDao(),
            transactionRunner = transactionRunner,
            clock = clock,
            zone = deviceZone,
        )

    @Provides
    @Singleton
    fun backgroundSyncController(
        healthAccess: com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository,
        settings: com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository,
        scheduler: SyncScheduler,
        reminderScheduler: com.ruizurraca.healthmanager.core.data.work.ReminderScheduler,
        retentionScheduler: com.ruizurraca.healthmanager.core.data.work.RetentionScheduler,
        @com.ruizurraca.healthmanager.core.data.di.ApplicationScope scope: kotlinx.coroutines.CoroutineScope,
    ): com.ruizurraca.healthmanager.core.data.work.BackgroundSyncController =
        com.ruizurraca.healthmanager.core.data.work.BackgroundSyncController(
            healthAccess = healthAccess,
            settings = settings,
            scheduler = scheduler,
            reminderScheduler = reminderScheduler,
            retentionScheduler = retentionScheduler,
            scope = scope,
        )
}
