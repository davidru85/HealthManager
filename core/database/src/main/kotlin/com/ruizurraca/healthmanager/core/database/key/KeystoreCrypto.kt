package com.ruizurraca.healthmanager.core.database.key

interface KeystoreCrypto {
    fun encrypt(plain: ByteArray): EncryptedBlob

    fun decrypt(blob: EncryptedBlob): ByteArray

    fun deleteKey()
}
