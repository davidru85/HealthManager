package com.ruizurraca.healthmanager.core.database

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
abstract class TestDb {
    protected fun openDatabase(): HealthDatabase =
        Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .allowMainThreadQueries()
            .build()
}
