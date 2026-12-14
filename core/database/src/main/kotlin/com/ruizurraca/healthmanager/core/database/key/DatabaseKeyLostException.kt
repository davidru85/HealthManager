package com.ruizurraca.healthmanager.core.database.key

/** The stored passphrase cannot be decrypted: P9-06 deletes the database and resyncs. */
class DatabaseKeyLostException(
    cause: Throwable? = null,
) : Exception("database key lost", cause)

/** Raised by [KeystoreCrypto] when the stored blob cannot be decrypted with the current key. */
class DecryptionFailedException(
    cause: Throwable? = null,
) : Exception("cannot decrypt", cause)
