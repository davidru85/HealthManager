package com.ruizurraca.healthmanager.core.database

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
 * P9-06, SC-56: only a **verified** plaintext legacy file may be deleted before the encrypted database
 * opens. Every ambiguous file is preserved, because losing it would lose health data Health Connect can
 * only partly rebuild.
 */
@RunWith(RobolectricTestRunner::class)
class EncryptedDatabaseMigratorTest {
    private val context = RuntimeEnvironment.getApplication()

    private fun migrator(name: String) = EncryptedDatabaseMigrator(context, name)

    private fun write(
        name: String,
        bytes: ByteArray,
    ) {
        context.getDatabasePath(name).also { it.parentFile?.mkdirs() }.writeBytes(bytes)
    }

    private fun plaintextHeader() = "SQLite format 3\u0000".toByteArray(Charsets.ISO_8859_1)

    @Test
    fun `given no file then nothing is replaced`() {
        assertEquals(
            EncryptedDatabaseMigrator.Replacement.NONE,
            migrator("absent.db").replaceVerifiedPlaintextLegacyDatabase(),
        )
    }

    @Test
    fun `given the exact plaintext header then the file is deleted and reported`() {
        val name = "plain-legacy.db"
        write(name, plaintextHeader() + ByteArray(64))

        val result = migrator(name).replaceVerifiedPlaintextLegacyDatabase()

        assertEquals(EncryptedDatabaseMigrator.Replacement.PLAINTEXT_REPLACED, result)
        assertFalse(context.getDatabasePath(name).exists())
    }

    @Test
    fun `given a plaintext header then the wal shm and journal siblings go too`() {
        val name = "plain-with-siblings.db"
        write(name, plaintextHeader() + ByteArray(64))
        val siblings =
            listOf("-wal", "-shm", "-journal").map { suffix ->
                File(context.getDatabasePath(name).path + suffix).also { it.writeBytes(byteArrayOf(1, 2, 3)) }
            }

        migrator(name).replaceVerifiedPlaintextLegacyDatabase()

        siblings.forEach { assertFalse(it.exists(), "sibling ${it.name} survived") }
    }

    @Test
    fun `given an empty file then it is preserved`() {
        val name = "empty.db"
        write(name, ByteArray(0))

        assertEquals(
            EncryptedDatabaseMigrator.Replacement.NONE,
            migrator(name).replaceVerifiedPlaintextLegacyDatabase(),
        )
        assertTrue(context.getDatabasePath(name).exists())
    }

    @Test
    fun `given a short header then it is preserved byte for byte`() {
        val name = "short.db"
        val bytes = plaintextHeader().copyOfRange(0, 10)
        write(name, bytes)

        assertEquals(
            EncryptedDatabaseMigrator.Replacement.NONE,
            migrator(name).replaceVerifiedPlaintextLegacyDatabase(),
        )
        assertContentEquals(bytes, context.getDatabasePath(name).readBytes())
    }

    @Test
    fun `given a random header then it is preserved byte for byte`() {
        val name = "random.db"
        val bytes = ByteArray(64) { (it * 7 + 3).toByte() }
        write(name, bytes)

        assertEquals(
            EncryptedDatabaseMigrator.Replacement.NONE,
            migrator(name).replaceVerifiedPlaintextLegacyDatabase(),
        )
        assertContentEquals(bytes, context.getDatabasePath(name).readBytes())
    }

    @Test
    fun `given an unrecognized but header-shaped file then it is preserved`() {
        val name = "other.db"
        // A SQLCipher file: the plaintext marker's first bytes are absent.
        val bytes = plaintextHeader().also { it[15] = 0x01 }
        write(name, bytes)

        assertEquals(
            EncryptedDatabaseMigrator.Replacement.NONE,
            migrator(name).replaceVerifiedPlaintextLegacyDatabase(),
        )
        assertTrue(context.getDatabasePath(name).exists())
    }

    @Test
    fun `given a directory where the file should be then the read failure preserves it`() {
        val name = "unreadable.db"
        val file = context.getDatabasePath(name).also { it.parentFile?.mkdirs() }
        assertTrue(file.mkdirs() || file.isDirectory)

        assertEquals(
            EncryptedDatabaseMigrator.Replacement.NONE,
            migrator(name).replaceVerifiedPlaintextLegacyDatabase(),
        )
        assertTrue(file.isDirectory)
    }
}
