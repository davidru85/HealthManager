package com.ruizurraca.healthmanager.core.database.key

import android.content.Context
import java.io.File

/** Stores the encrypted passphrase as one file, by default under `noBackupFilesDir`. */
class FileBlobStore(
    private val file: File,
) : BlobStore {
    constructor(context: Context) : this(File(context.noBackupFilesDir, FILE_NAME))

    override fun read(): EncryptedBlob? {
        val bytes = if (file.exists()) file.readBytes() else null
        return if (bytes == null || bytes.size <= IV_BYTES) {
            null
        } else {
            EncryptedBlob(
                iv = bytes.copyOfRange(0, IV_BYTES),
                cipherText = bytes.copyOfRange(IV_BYTES, bytes.size),
            )
        }
    }

    override fun write(blob: EncryptedBlob) {
        file.parentFile?.mkdirs()
        file.writeBytes(blob.iv + blob.cipherText)
    }

    override fun clear() {
        file.delete()
    }

    private companion object {
        const val IV_BYTES = 12
        const val FILE_NAME = "db_key.bin"
    }
}
