package com.ruizurraca.healthmanager.core.database

import androidx.room3.Room
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.platform.app.InstrumentationRegistry
import com.ruizurraca.healthmanager.core.database.entity.StepsRecordEntity
import com.ruizurraca.healthmanager.core.database.key.AndroidKeystoreCrypto
import com.ruizurraca.healthmanager.core.database.key.DatabaseKeyLostException
import com.ruizurraca.healthmanager.core.database.key.DatabaseKeyManager
import com.ruizurraca.healthmanager.core.database.key.EncryptedBlob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SQLiteDatabaseHook
import net.zetetic.database.sqlcipher.driver.SQLCipherDriver
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.time.LocalDate

/**
 * P9-06 on a real device: SQLCipher's native library and the Android Keystore do not exist on the test
 * JVM. Both facts were proven while writing this task — `SQLCipherDriver.open` fails with
 * `UnsatisfiedLinkError: nativeOpen` under Robolectric, and `AndroidKeystoreCrypto` fails with
 * `KeyStoreException: AndroidKeyStore not found`. So the encryption itself is proven here, on the
 * authorized device, and nowhere else.
 *
 * One synthetic row carries the marker `HM_ENCRYPTION_TEST_MARKER` in a text column. The test closes Room
 * so every byte is durable, then checks the file has no plaintext SQLite header and that the marker is
 * absent from the database and its `-wal`/`-shm` siblings. A plaintext control proves the scan can find
 * the marker, so the encrypted assertion cannot pass vacuously. No health value is written or printed.
 */
class SqlCipherEncryptionTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val marker = "HM_ENCRYPTION_TEST_MARKER"
    private val name = "encryption-${System.nanoTime()}.db"
    private val control = "encryption-control-${System.nanoTime()}.db"

    private class FixedKey(
        private val bytes: ByteArray,
    ) : DatabaseKeyManager {
        override fun getOrCreatePassphrase(): ByteArray = bytes.copyOf()

        override fun deleteKey() = Unit
    }

    @Before
    fun clean() {
        context.deleteDatabase(name)
        context.deleteDatabase(control)
    }

    private fun encrypted(
        passphrase: ByteArray,
        databaseName: String = name,
    ): HealthDatabase =
        Room
            .databaseBuilder<HealthDatabase>(context, databaseName)
            .setDriver(EncryptedSqlCipherDriver(FixedKey(passphrase), { context.deleteDatabase(databaseName) }))
            .build()

    /** The control's writer: a plaintext database, so the scan has a file it can actually read. */
    private fun writeMarkerPlain(databaseName: String) {
        writeMarkerInto(AndroidSQLiteDriver(), databaseName)
    }

    /** One row whose `origin_package` is the marker, so the scan has a unique needle to look for. */
    private fun writeMarker(
        passphrase: ByteArray,
        databaseName: String,
    ) {
        writeMarkerInto(
            EncryptedSqlCipherDriver(FixedKey(passphrase), { context.deleteDatabase(databaseName) }),
            databaseName,
        )
    }

    private fun writeMarkerInto(
        driver: SQLiteDriver,
        databaseName: String,
    ) {
        val database =
            Room
                .databaseBuilder<HealthDatabase>(context, databaseName)
                .setDriver(driver)
                .build()
        runBlocking {
            database.stepsDao().upsertRecords(
                listOf(
                    StepsRecordEntity(
                        hcId = "marker-1",
                        startEpochMs = 1_766_000_000_000,
                        startOffsetSeconds = 0,
                        endEpochMs = 1_766_000_000_001,
                        endOffsetSeconds = 0,
                        count = 1,
                        originPackage = marker,
                        lastModifiedEpochMs = 1,
                        localDateStart = LocalDate.of(2026, 12, 15),
                        localDateEnd = LocalDate.of(2026, 12, 15),
                    ),
                ),
            )
        }
        database.close()
    }

    private fun bytesOf(databaseName: String): List<ByteArray> =
        listOf("", "-wal", "-shm")
            .map { File(context.getDatabasePath(databaseName).path + it) }
            .filter { it.exists() }
            .map { it.readBytes() }

    private fun contains(
        haystack: ByteArray,
        needle: ByteArray,
    ): Boolean =
        haystack.size >= needle.size &&
            (0..haystack.size - needle.size).any { start ->
                haystack.copyOfRange(start, start + needle.size).contentEquals(needle)
            }

    private fun passphrase() = ByteArray(32) { (it + 1).toByte() }

    @Test
    fun `given a written row then the file has no plaintext sqlite header`() {
        writeMarker(passphrase(), name)

        val header = context.getDatabasePath(name).readBytes().copyOfRange(0, 16)

        assertFalse(
            "the plaintext SQLite header is present: the database is not encrypted",
            header.contentEquals("SQLite format 3\u0000".toByteArray(Charsets.ISO_8859_1)),
        )
    }

    @Test
    fun `given a written marker then neither the database nor its siblings contain it`() {
        writeMarker(passphrase(), name)

        val needle = marker.toByteArray()
        val files = bytesOf(name)
        assertTrue("the database file must exist", files.isNotEmpty())
        files.forEach { bytes ->
            assertFalse("the plaintext marker survived on disk", contains(bytes, needle))
        }
    }

    @Test
    fun `given the control then the plaintext database does contain the marker`() {
        writeMarkerPlain(control)

        val needle = marker.toByteArray()
        assertTrue(
            "the control must find the marker, otherwise the encrypted check proves nothing",
            bytesOf(control).any { contains(it, needle) },
        )
    }

    @Test
    fun `given the same passphrase then the row survives a reopen`() {
        val key = passphrase()
        writeMarker(key, name)

        val reopened = encrypted(key)
        val rows = runBlocking { reopened.stepsDao().countRecords() }

        assertTrue("the encrypted database must reopen with its own key", rows > 0)
        reopened.close()
    }

    @Test
    fun `given a wrong passphrase then the open fails and every byte is preserved`() {
        val key = passphrase()
        writeMarker(key, name)
        val before = context.getDatabasePath(name).readBytes()

        var failed = false
        try {
            val wrong = encrypted(ByteArray(32) { (it + 99).toByte() })
            runBlocking {
                wrong
                    .stepsDao()
                    .observeDaily(
                        LocalDate.of(2026, 12, 15),
                        LocalDate.of(2026, 12, 15),
                    ).first()
            }
            wrong.close()
        } catch (expected: Exception) {
            failed = true
        }

        assertTrue("a wrong key must fail", failed)
        assertArrayEquals(
            "a wrong key must never delete or rewrite the database",
            before,
            context.getDatabasePath(name).readBytes(),
        )
    }

    @Test
    fun `given the android keystore then a blob round trips and a corrupt one is rejected`() {
        val crypto = AndroidKeystoreCrypto()
        val plain = "round trip".toByteArray()

        val blob = crypto.encrypt(plain)
        assertArrayEquals(plain, crypto.decrypt(blob))

        val corrupt = EncryptedBlob(blob.iv, blob.cipherText.copyOf().also { it[0] = (it[0] + 1).toByte() })
        var rejected = false
        try {
            crypto.decrypt(corrupt)
        } catch (expected: Exception) {
            rejected = true
        }
        assertTrue("a corrupt blob must be rejected", rejected)
    }

    @Test
    fun `given the android keystore then the stored blob never contains the plaintext`() {
        val crypto = AndroidKeystoreCrypto()
        val plain = ByteArray(32) { (it + 7).toByte() }

        val blob = crypto.encrypt(plain)

        assertFalse(contains(blob.cipherText, plain))
    }

    @Suppress("unused")
    private fun assertKeyLost(failure: Throwable) = failure is DatabaseKeyLostException

    @Test
    fun `given the encrypted file then its first sixteen bytes are not the plaintext header`() {
        val key = passphrase()
        writeMarker(key, name)

        val header = context.getDatabasePath(name).readBytes().copyOfRange(0, 16)
        val hex = header.joinToString("") { "%02x".format(it) }

        // Printed as hex only: no health value, no row id, no key material.
        println("SQLCIPHER_HEADER_HEX=$hex")
        assertFalse(header.contentEquals("SQLite format 3\u0000".toByteArray(Charsets.ISO_8859_1)))
    }
}
