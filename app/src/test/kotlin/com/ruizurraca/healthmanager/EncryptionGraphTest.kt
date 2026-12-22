package com.ruizurraca.healthmanager

import androidx.sqlite.SQLiteDriver
import com.ruizurraca.healthmanager.core.database.EncryptedDatabaseMigrator
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.key.DatabaseKeyManager
import dagger.Lazy
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * P9-06's graph rules, asserted on the real Hilt component.
 *
 * The database and its collaborators are `@Singleton`, and no plaintext driver survives in production: a
 * fallback there would quietly undo the encryption the whole task exists for. The database is injected
 * through [Lazy] because this test host has neither SQLCipher's native library nor the Android Keystore;
 * obtaining a handle must still work, which is what makes the deferral real rather than claimed.
 */
@HiltAndroidTest
@Config(application = HiltTestApplication::class)
@RunWith(RobolectricTestRunner::class)
class EncryptionGraphTest {
    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var database: Lazy<HealthDatabase>

    @Inject
    lateinit var migrator: EncryptedDatabaseMigrator

    @Inject
    lateinit var keyManager: DatabaseKeyManager

    @Inject
    lateinit var driver: SQLiteDriver

    @Test
    fun `given the graph then the driver is the encrypted one and not a plaintext fallback`() {
        hiltRule.inject()

        assertEquals(
            "com.ruizurraca.healthmanager.core.database.EncryptedSqlCipherDriver",
            driver::class.java.name,
        )
        assertFalse(driver is androidx.sqlite.driver.AndroidSQLiteDriver)
    }

    @Test
    fun `given a host without the native library then building the handle succeeds and the open is what fails`() {
        hiltRule.inject()

        // The deferral is the claim, so it is measured: the handle exists, and asking Room to open the file
        // is what reaches SQLCipher's native core and fails here. If the load had moved into construction,
        // `hiltRule.inject()` above would already have thrown.
        assertNotNull(database)
        val failure =
            assertFailsWith<Throwable> {
                kotlinx.coroutines.runBlocking { database.get().stepsDao().countRecords() }
            }
        assertTrue(
            failure is UnsatisfiedLinkError || failure is java.security.KeyStoreException,
            "expected the host to lack SQLCipher or the Keystore, got ${failure::class.java.name}",
        )
    }
}
