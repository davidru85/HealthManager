package com.ruizurraca.healthmanager.core.database

import android.content.Context
import androidx.room3.Room
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteDriver
import kotlin.coroutines.CoroutineContext

/**
 * Builds the database from an injected driver; the caller owns the driver choice (P9-06 swaps it).
 *
 * The migrations are named by the caller: production passes both shipped migrations, a test passes only the
 * link it exercises, so a broken chain cannot hide behind a complete one.
 */
fun buildHealthDatabase(
    context: Context,
    name: String,
    driver: SQLiteDriver,
    queryContext: CoroutineContext,
    vararg migrations: Migration,
): HealthDatabase =
    Room
        .databaseBuilder<HealthDatabase>(context, name)
        .setDriver(driver)
        .setQueryCoroutineContext(queryContext)
        .setSingleConnectionPool()
        .apply { migrations.forEach { addMigrations(it) } }
        .build()
