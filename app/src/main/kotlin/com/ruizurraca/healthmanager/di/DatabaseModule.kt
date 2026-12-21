package com.ruizurraca.healthmanager.di

import android.content.Context
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.data.di.IoDispatcher
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.Migrations
import com.ruizurraca.healthmanager.core.database.RoomTransactionRunner
import com.ruizurraca.healthmanager.core.database.TransactionRunner
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.access.DatabaseOpener
import com.ruizurraca.healthmanager.core.database.access.LazyDatabaseAccess
import com.ruizurraca.healthmanager.core.database.buildHealthDatabase
import com.ruizurraca.healthmanager.core.database.dao.DirtyDayDao
import com.ruizurraca.healthmanager.core.database.dao.StepsDao
import com.ruizurraca.healthmanager.core.database.dao.SyncStateDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun sqliteDriver(): SQLiteDriver = AndroidSQLiteDriver()

    @Provides
    @Singleton
    fun database(
        @ApplicationContext context: Context,
        driver: SQLiteDriver,
        @IoDispatcher io: CoroutineDispatcher,
    ): HealthDatabase =
        buildHealthDatabase(
            context,
            DATABASE_NAME,
            driver,
            io,
            Migrations.MIGRATION_1_2,
            Migrations.MIGRATION_2_3,
        )

    @Provides
    fun stepsDao(database: HealthDatabase): StepsDao = database.stepsDao()

    @Provides
    fun syncStateDao(database: HealthDatabase): SyncStateDao = database.syncStateDao()

    @Provides
    fun dirtyDayDao(database: HealthDatabase): DirtyDayDao = database.dirtyDayDao()

    @Provides
    fun transactionRunner(database: HealthDatabase): TransactionRunner = RoomTransactionRunner(database)

    @Provides
    @Singleton
    fun databaseAccess(
        database: HealthDatabase,
        transactionRunner: TransactionRunner,
    ): DatabaseAccess = LazyDatabaseAccess(DatabaseOpener { database }, { transactionRunner })

    const val DATABASE_NAME: String = "healthmanager_v2.db"
}
