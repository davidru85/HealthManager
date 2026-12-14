package com.ruizurraca.healthmanager.core.database.key

class InMemoryBlobStore : BlobStore {
    var blob: EncryptedBlob? = null

    override fun read(): EncryptedBlob? = blob

    override fun write(blob: EncryptedBlob) {
        this.blob = blob
    }

    override fun clear() {
        blob = null
    }
}
