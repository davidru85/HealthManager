package com.ruizurraca.healthmanager.core.database.key

import java.security.SecureRandom
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class KeystoreDatabaseKeyManagerTest {
    private val crypto = FakeKeystoreCrypto()
    private val store = InMemoryBlobStore()
    private val manager = KeystoreDatabaseKeyManager(crypto, store, SecureRandom())

    @Test
    fun `given no stored key when asking for the passphrase then 32 random bytes are stored encrypted`() {
        val passphrase = manager.getOrCreatePassphrase()

        assertEquals(32, passphrase.size)
        assertNotNull(store.blob)
        assertTrue(store.blob!!.cipherText.isNotEmpty())
    }

    @Test
    fun `given a stored key when asking twice then the same passphrase is returned`() {
        val first = manager.getOrCreatePassphrase()
        val second = manager.getOrCreatePassphrase()

        assertTrue(first.contentEquals(second))
    }

    @Test
    fun `given the crypto fails to decrypt then DatabaseKeyLostException is thrown and the blob is cleared`() {
        manager.getOrCreatePassphrase()
        crypto.failToDecrypt = true

        assertFailsWith<DatabaseKeyLostException> { manager.getOrCreatePassphrase() }
        assertNull(store.blob)
    }

    @Test
    fun `given deleteKey then the next call creates a new passphrase`() {
        val first = manager.getOrCreatePassphrase()

        manager.deleteKey()
        val second = manager.getOrCreatePassphrase()

        assertTrue(!first.contentEquals(second))
    }

    @Test
    fun `the stored blob never contains the plain passphrase`() {
        val passphrase = manager.getOrCreatePassphrase()
        val stored = store.blob!!

        assertTrue(!stored.cipherText.containsSequence(passphrase))
    }

    private fun ByteArray.containsSequence(other: ByteArray): Boolean {
        if (other.isEmpty() || other.size > size) return false
        return (0..size - other.size).any { start -> other.indices.all { this[start + it] == other[it] } }
    }
}
