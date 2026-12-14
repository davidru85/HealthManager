package com.ruizurraca.healthmanager.core.database.key

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** In-memory AES-GCM stand-in for the Android Keystore. */
class FakeKeystoreCrypto : KeystoreCrypto {
    var failToDecrypt = false
    private val random = SecureRandom()
    private var key: SecretKey? = null

    override fun encrypt(plain: ByteArray): EncryptedBlob {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        return EncryptedBlob(cipher.iv, cipher.doFinal(plain))
    }

    override fun decrypt(blob: EncryptedBlob): ByteArray {
        if (failToDecrypt) throw DecryptionFailedException()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, blob.iv))
        return cipher.doFinal(blob.cipherText)
    }

    override fun deleteKey() {
        key = null
    }

    private fun secretKey(): SecretKey =
        key ?: KeyGenerator
            .getInstance("AES")
            .apply {
                init(256, random)
            }.generateKey()
            .also { key = it }

    private companion object {
        const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
