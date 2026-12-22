package com.ruizurraca.healthmanager.core.database

import android.content.Context
import java.io.File
import java.io.IOException

/**
 * Removes a **verified** pre-encryption database before Room opens the encrypted one.
 *
 * The only proof accepted is the exact 16-byte plaintext header `SQLite format 3\u0000`, which is what
 * every v2 build wrote before P9-06. A short read, an I/O failure, a random header or an ambiguous file is
 * not proof and the file is preserved (SC-56): deleting a database nobody can decrypt loses health data
 * that Health Connect would only partly rebuild.
 */
class EncryptedDatabaseMigrator(
    private val context: Context,
    private val name: String,
) {
    /** Call before Room opens the file. Only a verified plaintext legacy DB may be removed. */
    fun replaceVerifiedPlaintextLegacyDatabase(): Replacement {
        val file = context.getDatabasePath(name)
        if (!file.exists() || !isPlaintextLegacy(file)) return Replacement.NONE
        // A failed deletion must stop the caller: building on a plaintext file defeats encryption.
        if (!context.deleteDatabase(name)) throw DeletionFailedException()
        return Replacement.PLAINTEXT_REPLACED
    }

    private fun isPlaintextLegacy(file: File): Boolean = readHeader(file)?.contentEquals(PLAINTEXT_HEADER) == true

    /**
     * Null when there is no proof to be had: a short file or an I/O failure both leave it intact, because
     * an unreadable header is not the plaintext header. The read failure is intentionally not propagated:
     * "cannot read" and "not plaintext" have the same required action, which is to leave the file alone.
     */
    private fun readHeader(file: File): ByteArray? {
        val header = ByteArray(HEADER_BYTES)
        return try {
            file.inputStream().use { stream -> if (stream.readFully(header)) header else null }
        } catch (expected: IOException) {
            null
        }
    }

    private fun java.io.InputStream.readFully(buffer: ByteArray): Boolean {
        var read = 0
        while (read < buffer.size) {
            val count = read(buffer, read, buffer.size - read)
            if (count < 0) return false
            read += count
        }
        return true
    }

    enum class Replacement { NONE, PLAINTEXT_REPLACED }

    /** `Context.deleteDatabase` refused; the caller must not open on top of the file it failed to remove. */
    class DeletionFailedException : Exception("database file could not be deleted")

    private companion object {
        const val HEADER_BYTES = 16

        /** Bytes 0-15 of a plain (unencrypted) SQLite file, NUL included. Named `expected`, so it reads. */
        val PLAINTEXT_HEADER: ByteArray =
            byteArrayOf(
                0x53,
                0x51,
                0x4C,
                0x69,
                0x74,
                0x65,
                0x20,
                0x66,
                0x6F,
                0x72,
                0x6D,
                0x61,
                0x74,
                0x20,
                0x33,
                0x00,
            )
    }
}
