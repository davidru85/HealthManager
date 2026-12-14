package com.ruizurraca.healthmanager.core.database.key

import java.security.SecureRandom

/**
 * Creates the passphrase once, stores it encrypted and reuses it afterwards. A blob that cannot be
 * decrypted clears the key and raises [DatabaseKeyLostException]; the plaintext is never stored.
 */
class KeystoreDatabaseKeyManager(
    private val crypto: KeystoreCrypto,
    private val store: BlobStore,
    private val random: SecureRandom,
) : DatabaseKeyManager {
    override fun getOrCreatePassphrase(): ByteArray {
        val stored = store.read()
        if (stored != null) {
            return try {
                crypto.decrypt(stored)
            } catch (e: DecryptionFailedException) {
                deleteKey()
                throw DatabaseKeyLostException(e)
            }
        }
        val passphrase = ByteArray(PASSPHRASE_BYTES).also { random.nextBytes(it) }
        store.write(crypto.encrypt(passphrase))
        return passphrase
    }

    override fun deleteKey() {
        crypto.deleteKey()
        store.clear()
    }

    private companion object {
        const val PASSPHRASE_BYTES = 32
    }
}
