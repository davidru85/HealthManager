package com.ruizurraca.healthmanager.di

import android.content.Context
import android.util.Log
import androidx.sqlite.SQLiteDriver
import com.ruizurraca.healthmanager.core.data.di.IoDispatcher
import com.ruizurraca.healthmanager.core.database.EncryptedDatabaseMigrator
import com.ruizurraca.healthmanager.core.database.EncryptedSqlCipherDriver
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.Migrations
import com.ruizurraca.healthmanager.core.database.RoomTransactionRunner
import com.ruizurraca.healthmanager.core.database.TransactionRunner
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.access.DatabaseOpenStateStore
import com.ruizurraca.healthmanager.core.database.access.DatabaseOpener
import com.ruizurraca.healthmanager.core.database.access.LazyDatabaseAccess
import com.ruizurraca.healthmanager.core.database.buildHealthDatabase
import com.ruizurraca.healthmanager.core.database.dao.DirtyDayDao
import com.ruizurraca.healthmanager.core.database.dao.StepsDao
import com.ruizurraca.healthmanager.core.database.dao.SyncStateDao
import com.ruizurraca.healthmanager.core.database.key.AndroidKeystoreCrypto
import com.ruizurraca.healthmanager.core.database.key.DatabaseKeyManager
import com.ruizurraca.healthmanager.core.database.key.FileBlobStore
import com.ruizurraca.healthmanager.core.database.key.KeystoreCrypto
import com.ruizurraca.healthmanager.core.database.key.KeystoreDatabaseKeyManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import java.security.SecureRandom
import javax.inject.Singleton

/**
 * The encrypted database (P9-06, ADR-010).
 *
 * Nothing here opens the file. Room builds a handle and opens on the first query, and the encrypted driver
 * defers the Keystore read, the native load and the plaintext check to that same open, so a key-loss
 * recreation happens on a background read and never inside Hilt's singleton construction or
 * `Application.onCreate`.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun keystoreCrypto(): KeystoreCrypto = AndroidKeystoreCrypto()

    @Provides
    @Singleton
    fun databaseKeyManager(
        crypto: KeystoreCrypto,
        @ApplicationContext context: Context,
    ): DatabaseKeyManager =
        KeystoreDatabaseKeyManager(
            crypto = crypto,
            store = FileBlobStore(context),
            random = SecureRandom(),
        )

    @Provides
    @Singleton
    fun encryptedDatabaseMigrator(
        @ApplicationContext context: Context,
    ): EncryptedDatabaseMigrator = EncryptedDatabaseMigrator(context, DATABASE_NAME)

    @Provides
    @Singleton
    fun sqliteDriver(
        @ApplicationContext context: Context,
        keyManager: DatabaseKeyManager,
        migrator: EncryptedDatabaseMigrator,
    ): SQLiteDriver =
        EncryptedSqlCipherDriver(
            keyManager = keyManager,
            deleteDatabase = {
                context.deleteDatabase(DATABASE_NAME).also { deleted ->
                    if (deleted) Log.w(TAG, "db recreated reason=KeyLost") else logDeletionRefused()
                }
            },
            migrator = migrator,
        )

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

    /** Only the reason is logged: an exception message can carry a path or key material. */
    private fun logDeletionRefused() {
        Log.w(TAG, "db recreate failed reason=DeletionRefused")
    }

    private const val TAG = "HealthDatabase"

    const val DATABASE_NAME: String = "healthmanager_v2.db"
}

/**
 * The access surface the rest of the app uses: DAOs behind [DatabaseAccess], plus the transaction runner.
 *
 * Apart from [DatabaseModule] because that one already sits at detekt's function threshold, and one module
 * per concern keeps each list readable; both are bound in the same `SingletonComponent`.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseAccessModule {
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
    fun databaseOpenStates(): DatabaseOpenStateStore = DatabaseOpenStateStore()

    @Provides
    @Singleton
    fun databaseAccess(
        database: HealthDatabase,
        transactionRunner: TransactionRunner,
        openStates: DatabaseOpenStateStore,
    ): DatabaseAccess = LazyDatabaseAccess(DatabaseOpener { database }, { transactionRunner }, openStates)
}
