package com.ruizurraca.healthmanager.core.database

import androidx.test.platform.app.InstrumentationRegistry
import com.ruizurraca.healthmanager.core.database.key.DatabaseKeyManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class EncryptedReadTransactionTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "read-transaction-${System.nanoTime()}.db"

    private class FixedKey : DatabaseKeyManager {
        override fun getOrCreatePassphrase(): ByteArray = ByteArray(32) { (it + 1).toByte() }

        override fun deleteKey() = Unit
    }

    @Test
    fun `given the encrypted database then sleep sessions with stages can be observed`() {
        context.deleteDatabase(name)
        val driver = EncryptedSqlCipherDriver(FixedKey(), { context.deleteDatabase(name) })
        val database = buildHealthDatabase(context, name, driver, Dispatchers.Default)
        try {
            val day = LocalDate.of(2026, 12, 15)
            val sessions = runBlocking { database.sleepDao().observeSessionsWithStages(day, day).first() }
            assertTrue(sessions.isEmpty())
        } finally {
            database.close()
            context.deleteDatabase(name)
        }
    }
}
