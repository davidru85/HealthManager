package com.ruizurraca.healthmanager.core.database

import com.ruizurraca.healthmanager.core.database.key.DatabaseKeyLostException
import com.ruizurraca.healthmanager.core.database.key.DatabaseKeyManager
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The driver's own contract, without opening a connection: SQLCipher's native library exists only on a
 * device, so the encryption itself is proven by `SqlCipherEncryptionTest` in `androidTest`.
 */
class EncryptedSqlCipherDriverTest {
    private class FixedKeyManager(
        private val failures: MutableList<Throwable> = mutableListOf(),
    ) : DatabaseKeyManager {
        var calls = 0

        override fun getOrCreatePassphrase(): ByteArray {
            calls += 1
            failures.removeFirstOrNull()?.let { throw it }
            return ByteArray(32) { 1 }
        }

        override fun deleteKey() = Unit
    }

    private fun driver(
        manager: DatabaseKeyManager,
        loaded: MutableList<Int> = mutableListOf(),
        deletions: MutableList<Int> = mutableListOf(),
        deleteResult: Boolean = true,
        migrator: EncryptedDatabaseMigrator? = null,
    ) = EncryptedSqlCipherDriver(
        keyManager = manager,
        deleteDatabase = {
            deletions += 1
            deleteResult
        },
        migrator = migrator,
        loadNativeLibrary = { loaded += 1 },
    )

    @Test
    fun `given a confirmed key loss then the file is deleted and a new key is requested`() {
        val manager = FixedKeyManager(mutableListOf(DatabaseKeyLostException()))
        val deletions = mutableListOf<Int>()
        val subject = driver(manager, deletions = deletions)

        // open() reaches the native library next; the key is read first, so a fake load keeps the JVM safe.
        runCatching { subject.open("never-opened.db") }

        assertEquals(1, deletions.size)
        assertEquals(2, manager.calls)
    }

    @Test
    fun `given the deletion is refused then a key loss stops the open instead of rebuilding on that file`() {
        val manager = FixedKeyManager(mutableListOf(DatabaseKeyLostException()))
        val subject = driver(manager, deleteResult = false)

        assertFailsWith<DatabaseDeletionFailedException> { subject.open("never-opened.db") }
        assertEquals(1, manager.calls)
    }

    @Test
    fun `given a healthy key then nothing is deleted`() {
        val manager = FixedKeyManager()
        val deletions = mutableListOf<Int>()
        val subject = driver(manager, deletions = deletions)

        runCatching { subject.open("never-opened.db") }

        assertTrue(deletions.isEmpty())
        assertEquals(1, manager.calls)
    }

    @Test
    fun `given the same driver then the native library is loaded once`() {
        val loaded = mutableListOf<Int>()
        val subject = driver(FixedKeyManager(), loaded = loaded)

        runCatching { subject.open("a.db") }
        runCatching { subject.open("b.db") }

        assertEquals(1, loaded.size)
    }
}
