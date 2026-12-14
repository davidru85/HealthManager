package com.ruizurraca.healthmanager.core.database.key

interface BlobStore {
    fun read(): EncryptedBlob?

    fun write(blob: EncryptedBlob)

    fun clear()
}
