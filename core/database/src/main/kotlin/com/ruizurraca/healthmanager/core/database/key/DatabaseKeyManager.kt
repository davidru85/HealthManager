package com.ruizurraca.healthmanager.core.database.key

/** Supplies the database passphrase; P9-06 consumes exactly these names (SC-30). */
interface DatabaseKeyManager {
    fun getOrCreatePassphrase(): ByteArray

    fun deleteKey()
}
