package com.ruizurraca.healthmanager.core.database.key

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * AES-256-GCM key in the Android Keystore. It is usable while the device is locked (background sync)
 * and requires no user authentication.
 */
class AndroidKeystoreCrypto(
    private val alias: String = DATABASE_ALIAS,
) : KeystoreCrypto {
    override fun encrypt(plain: ByteArray): EncryptedBlob {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        return EncryptedBlob(iv = cipher.iv, cipherText = cipher.doFinal(plain))
    }

    override fun decrypt(blob: EncryptedBlob): ByteArray =
        try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(GCM_TAG_BITS, blob.iv))
            cipher.doFinal(blob.cipherText)
        } catch (e: javax.crypto.AEADBadTagException) {
            throw DecryptionFailedException(e)
        } catch (e: android.security.keystore.KeyPermanentlyInvalidatedException) {
            throw DecryptionFailedException(e)
        }

    override fun deleteKey() {
        val store = KeyStore.getInstance(PROVIDER).apply { load(null) }
        if (store.containsAlias(alias)) store.deleteEntry(alias)
    }

    private fun secretKey(): SecretKey {
        val store = KeyStore.getInstance(PROVIDER).apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER)
        generator.init(
            KeyGenParameterSpec
                .Builder(
                    alias,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_BITS)
                .setUnlockedDeviceRequired(false)
                .setUserAuthenticationRequired(false)
                .build(),
        )
        return generator.generateKey()
    }

    private companion object {
        const val PROVIDER = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_TAG_BITS = 128
        const val KEY_BITS = 256
    }
}

/** The database key's alias: never reused for another secret, so losing one never loses the other. */
const val DATABASE_ALIAS = "healthmanager_db_key"

/** The AI providers' keys alias, separate from the database's (P19-20). */
const val AI_KEYS_ALIAS = "healthmanager_ai_keys"
