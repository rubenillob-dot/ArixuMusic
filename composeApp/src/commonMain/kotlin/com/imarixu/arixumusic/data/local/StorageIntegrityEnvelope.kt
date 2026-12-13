package com.imarixu.arixumusic.data.local

/**
 * Envoltorio ligero de integridad para almacenamiento del navegador (`localStorage`),
 * donde no existe un Keystore hardware como en Android.
 *
 * Permite:
 * - Validar el prefijo de clave permitido (`arixumusic.`) para no tocar ni limpiar datos ajenos.
 * - Acotar el tamaño máximo por entrada (mitiga `QuotaExceededError` / abuso de memoria).
 * - Detectar corrupción o manipulación trivial mediante checksum ligado a la clave (`key`),
 *   aceptando lectura migratoria de valores heredados sin romper sesiones existentes.
 */
object StorageIntegrityEnvelope {

    const val KEY_PREFIX: String = "arixumusic."
    const val MAX_VALUE_CHARS: Int = 2_500_000

    private const val ENVELOPE_PREFIX = "axm:v1:"

    fun isAllowedKey(key: String): Boolean =
        key.startsWith(KEY_PREFIX) &&
            key.length <= 128 &&
            key.all { it.isLetterOrDigit() || it == '.' || it == '_' || it == '-' }

    fun wrap(key: String, value: String): String? {
        if (!isAllowedKey(key) || value.length > MAX_VALUE_CHARS) return null
        val digest = computeKeyedChecksumHex(key, value)
        return "$ENVELOPE_PREFIX$digest:$value"
    }

    sealed interface UnwrapResult {
        data class Valid(val value: String, val isLegacyPlaintext: Boolean) : UnwrapResult
        data object Corrupted : UnwrapResult
    }

    fun unwrap(key: String, stored: String): UnwrapResult {
        if (!isAllowedKey(key) || stored.length > MAX_VALUE_CHARS + 64) {
            return UnwrapResult.Corrupted
        }
        if (!stored.startsWith(ENVELOPE_PREFIX)) {
            // Migración transparente de entradas antiguas guardadas antes de añadir el envoltorio
            return UnwrapResult.Valid(value = stored, isLegacyPlaintext = true)
        }
        val body = stored.removePrefix(ENVELOPE_PREFIX)
        val sepIndex = body.indexOf(':')
        if (sepIndex != 16) return UnwrapResult.Corrupted

        val storedDigest = body.substring(0, sepIndex)
        val payload = body.substring(sepIndex + 1)
        val expectedDigest = computeKeyedChecksumHex(key, payload)
        return if (constantTimeEquals(storedDigest, expectedDigest)) {
            UnwrapResult.Valid(value = payload, isLegacyPlaintext = false)
        } else {
            UnwrapResult.Corrupted
        }
    }

    /**
     * Checksum FNV-1a de 64 bits ligado a la clave (`key`) para verificar integridad básica
     * y evitar intercambio de claves en almacenamiento web.
     */
    private fun computeKeyedChecksumHex(key: String, value: String): String {
        var hash = -3750763034362895579L // 0xcbf29ce484222325
        val prime = 1099511628211L // 0x100000001b3
        for (ch in key) {
            hash = (hash xor ch.code.toLong()) * prime
        }
        hash = (hash xor 0xFFL) * prime
        for (ch in value) {
            hash = (hash xor ch.code.toLong()) * prime
        }
        return hash.toULong().toString(16).padStart(16, '0')
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }
}
