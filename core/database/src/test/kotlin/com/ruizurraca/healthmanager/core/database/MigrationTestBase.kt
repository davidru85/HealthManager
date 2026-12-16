package com.ruizurraca.healthmanager.core.database

import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.driver.AndroidSQLiteDriver
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.util.UUID

/**
 * The shared machinery for schema tests: a real helper, a unique database file per test, and the
 * exported schema as its input. It invents no migrations — at version 1 there are none to invent.
 */
@RunWith(RobolectricTestRunner::class)
abstract class MigrationTestBase {
    protected val databaseName: String = "migration-test-${UUID.randomUUID()}.db"

    /** One file per test, removed first: the helper refuses to create over an existing database. */
    protected val databaseFile: File = File("build/migration-test-${UUID.randomUUID()}.db")

    @get:Rule
    val helper: MigrationTestHelper =
        MigrationTestHelper(
            instrumentation =
                androidx.test.platform.app.InstrumentationRegistry
                    .getInstrumentation(),
            file =
                databaseFile.apply {
                    parentFile?.mkdirs()
                    delete()
                },
            driver = AndroidSQLiteDriver(),
            databaseClass = HealthDatabase::class,
        )
}
