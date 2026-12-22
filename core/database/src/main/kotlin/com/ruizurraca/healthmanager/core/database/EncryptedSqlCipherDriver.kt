package com.ruizurraca.healthmanager.core.database

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import com.ruizurraca.healthmanager.core.database.key.DatabaseKeyLostException
import com.ruizurraca.healthmanager.core.database.key.DatabaseKeyManager
import net.zetetic.database.sqlcipher.SQLiteDatabaseHook
import net.zetetic.database.sqlcipher.driver.SQLCipherDriver

/**
 * The encrypted `SQLiteDriver` (P9-06, ADR-010). Every step that can fail lives in [open], because Room
 * builds eagerly and opens lazily.
 *
 * Three properties were established by measurement while writing this task, not assumed:
 *
 * 1. **The native core must be loaded explicitly.** `net.zetetic:sqlcipher-android` 4.22.0 bundles
 *    `libsqlcipher.so` for four ABIs but loads nothing by itself; without `System.loadLibrary("sqlcipher")`
 *    the first open dies with `UnsatisfiedLinkError: nativeOpen`, reproduced on the emulator and under
 *    Robolectric.
 * 2. **Room opens on the first query, not on `build()`.** Measured on the device: the file does not exist
 *    after `databaseBuilder(...).build()` and does after the first DAO call. So constructing the Hilt graph
 *    or the Room instance touches neither the Keystore, the file nor native code.
 * 3. **`net.zetetic.database.sqlcipher.driver.SQLCipherDriver` implements `androidx.sqlite.SQLiteDriver`**,
 *    which is exactly the seam Room 3 plugs into (verified with `javap`, V-07).
 *
 * **Order on the first open:** load the native core, replace a verified plaintext legacy file (it predates
 * encryption and must be gone before an encrypted connection is attempted on that name), read the key,
 * open. A confirmed [DatabaseKeyLostException] deletes and rebuilds, because no build of this app can ever
 * read that file again and the cost is a resync from Health Connect. A wrong key, corruption, `IOException`
 * and a full disk all propagate with every byte on disk: deleting a file a correct key could still read is
 * the one unrecoverable act (SC-56). A refused deletion stops the open.
 *
 * The passphrase reaches SQLCipher as raw bytes: a `ByteArray` is a raw key, while a `String` would run
 * through SQLCipher's own derivation. The 32 random bytes from the key manager are the key already.
 */
class EncryptedSqlCipherDriver(
    private val keyManager: DatabaseKeyManager,
    private val deleteDatabase: () -> Boolean,
    private val migrator: EncryptedDatabaseMigrator? = null,
    private val loadNativeLibrary: () -> Unit = { System.loadLibrary("sqlcipher") },
) : SQLiteDriver {
    @Volatile
    private var prepared = false

    override fun open(fileName: String): SQLiteConnection {
        prepareOnce()
        val passphrase = passphraseOrRecovered()
        return SQLCipherDriver(passphrase, NO_HOOK, null).open(fileName)
    }

    /** Native load and plaintext replacement, once per process; both are idempotent after the first call. */
    private fun prepareOnce() {
        if (prepared) return
        synchronized(this) {
            if (prepared) return
            loadNativeLibrary()
            migrator?.replaceVerifiedPlaintextLegacyDatabase()
            prepared = true
        }
    }

    private fun passphraseOrRecovered(): ByteArray =
        try {
            keyManager.getOrCreatePassphrase()
        } catch (expected: DatabaseKeyLostException) {
            // A confirmed key loss: no build of this app can read that file, so it is rebuilt.
            if (!deleteDatabase()) throw DatabaseDeletionFailedException()
            keyManager.getOrCreatePassphrase()
        }

    private companion object {
        /** No per-connection hook: the key is supplied by the driver, not by a `PRAGMA` callback. */
        val NO_HOOK: SQLiteDatabaseHook? = null
    }
}

/** `Context.deleteDatabase` returned false; opening on top of that file is refused. */
class DatabaseDeletionFailedException : Exception("database file could not be deleted")
