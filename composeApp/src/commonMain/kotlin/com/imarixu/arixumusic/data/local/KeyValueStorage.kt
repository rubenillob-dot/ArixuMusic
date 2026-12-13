package com.imarixu.arixumusic.data.local

/**
 * Abstracción ligera de almacenamiento clave-valor persistente por plataforma
 * (cifrado con Android Keystore AES-256-GCM en Android, `localStorage` protegido por integridad
 * y minimización en Web, y en memoria para tests).
 */
interface KeyValueStorage {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
    fun clearAll() {}
}

/**
 * Implementación en memoria para pruebas unitarias y entornos sin persistencia.
 */
class InMemoryKeyValueStorage : KeyValueStorage {
    private val map = linkedMapOf<String, String>()

    override fun getString(key: String): String? = map[key]

    override fun putString(key: String, value: String) {
        map[key] = value
    }

    override fun remove(key: String) {
        map.remove(key)
    }

    override fun clearAll() {
        map.clear()
    }
}
