package com.imarixu.arixumusic.data.local

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Cifrado autenticado en reposo respaldado por **Android Keystore (`AES-256-GCM`)**.
 *
 * - La clave maestra AES-256 se genera dentro de `AndroidKeyStore` (no exportable) sin depender
 *   de librerías deprecadas ni secretos hardcodeados.
 * - Cada operación de cifrado genera un IV único de 12 bytes y autentica el nombre de la clave
 *   como AAD (*Additional Authenticated Data*) para evitar intercambio de registros.
 * - Si un registro fue manipulado o corrompido, el tag GCM de 128 bits falla y se devuelve [DecryptResult.Corrupted].
 */
internal class AndroidKeystoreCipher(
    private val keyAlias: String = DEFAULT_KEY_ALIAS,
) {
    sealed interface DecryptResult {
        data class Success(val plaintext: String, val wasLegacyPlaintext: Boolean) : DecryptResult
        data object Corrupted : DecryptResult
    }

    fun encrypt(associatedKey: String, plaintext: String): String? = runCatching {
        val secretKey = getOrCreateSecretKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        cipher.updateAAD(associatedKey.toByteArray(Charsets.UTF_8))

        val iv = cipher.iv
        require(iv != null && iv.size == GCM_IV_LENGTH_BYTES) { "IV GCM inválido." }
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))

        val combined = ByteArray(iv.size + ciphertext.size)
        iv.copyInto(combined, destinationOffset = 0)
        ciphertext.copyInto(combined, destinationOffset = iv.size)

        ENCRYPTED_PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
    }.getOrNull()

    fun decrypt(associatedKey: String, storedValue: String): DecryptResult {
        if (!storedValue.startsWith(ENCRYPTED_PREFIX)) {
            // Valor heredado guardado antes del cifrado en reposo: permitir migración transparente
            return DecryptResult.Success(plaintext = storedValue, wasLegacyPlaintext = true)
        }

        return runCatching {
            val encodedPayload = storedValue.removePrefix(ENCRYPTED_PREFIX)
            val combined = Base64.decode(encodedPayload, Base64.NO_WRAP)
            // Un texto vacío cifrado con AES-GCM ocupa exactamente IV (12) + Tag (16) = 28 bytes
            if (combined.size < GCM_IV_LENGTH_BYTES + GCM_MIN_TAG_BYTES) {
                return DecryptResult.Corrupted
            }

            val iv = combined.copyOfRange(0, GCM_IV_LENGTH_BYTES)
            val ciphertext = combined.copyOfRange(GCM_IV_LENGTH_BYTES, combined.size)

            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            cipher.updateAAD(associatedKey.toByteArray(Charsets.UTF_8))

            val decryptedBytes = cipher.doFinal(ciphertext)
            DecryptResult.Success(
                plaintext = decryptedBytes.toString(Charsets.UTF_8),
                wasLegacyPlaintext = false,
            )
        }.getOrElse {
            DecryptResult.Corrupted
        }
    }

    @Synchronized
    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (keyStore.containsAlias(keyAlias)) {
            val existing = keyStore.getKey(keyAlias, null) as? SecretKey
            if (existing != null) return existing
            throw IllegalStateException("La clave del Android Keystore existe pero no está disponible temporalmente.")
        }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(AES_KEY_SIZE_BITS)
            .setRandomizedEncryptionRequired(true)
            .build()

        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    companion object {
        const val DEFAULT_KEY_ALIAS: String = "com.imarixu.arixumusic.storage.aes256.v1"
        private const val ANDROID_KEYSTORE: String = "AndroidKeyStore"
        private const val TRANSFORMATION: String = "AES/GCM/NoPadding"
        private const val AES_KEY_SIZE_BITS: Int = 256
        private const val GCM_IV_LENGTH_BYTES: Int = 12
        private const val GCM_TAG_LENGTH_BITS: Int = 128
        private const val GCM_MIN_TAG_BYTES: Int = 16
        private const val ENCRYPTED_PREFIX: String = "enc:v1:"
    }
}
