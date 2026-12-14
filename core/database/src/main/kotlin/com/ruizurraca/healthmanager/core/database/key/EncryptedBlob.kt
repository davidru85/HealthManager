package com.ruizurraca.healthmanager.core.database.key

/** Ciphertext plus IV; equality is by content so tests can compare blobs. */
class EncryptedBlob(
    val iv: ByteArray,
    val cipherText: ByteArray,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is EncryptedBlob) return false
        return iv.contentEquals(other.iv) && cipherText.contentEquals(other.cipherText)
    }

    override fun hashCode(): Int = 31 * iv.contentHashCode() + cipherText.contentHashCode()

    override fun toString(): String = "EncryptedBlob(iv=${iv.size} bytes, cipherText=${cipherText.size} bytes)"
}
