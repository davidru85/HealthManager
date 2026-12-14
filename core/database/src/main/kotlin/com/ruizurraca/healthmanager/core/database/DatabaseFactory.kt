package com.ruizurraca.healthmanager.core.database

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.SQLiteDriver
import kotlin.coroutines.CoroutineContext

/** Builds the database from an injected driver; the caller owns the driver choice (P9-06 swaps it). */
fun buildHealthDatabase(
    context: Context,
    name: String,
    driver: SQLiteDriver,
    queryContext: CoroutineContext,
): HealthDatabase =
    Room
        .databaseBuilder<HealthDatabase>(context, name)
        .setDriver(driver)
        .setQueryCoroutineContext(queryContext)
        .build()
