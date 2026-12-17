package com.imarixu.arixumusic.data.repository

import com.imarixu.arixumusic.core.AppIoDispatcher
import com.imarixu.arixumusic.core.security.InputSanitizer
import com.imarixu.arixumusic.data.local.CachedCatalogEnvelope
import com.imarixu.arixumusic.data.local.LocalCatalogCache
import com.imarixu.arixumusic.data.remote.RemoteCatalogDataSource
import com.imarixu.arixumusic.data.remote.RemoteCatalogResult
import com.imarixu.arixumusic.domain.model.Catalog
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.domain.repository.CatalogLoadState
import com.imarixu.arixumusic.domain.repository.CatalogRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Repositorio principal de catálogo con estrategia offline-first y ahorro de red:
 * 1. Si existe caché local válida, la muestra inmediatamente (latencia percibida = 0 ms).
 * 2. Deduplica peticiones concurrentes mediante [Mutex] (sin descargas duplicadas por doble toque).
 * 3. Revalida con `ETag` / `If-Modified-Since` (`304 Not Modified`) y respeta un TTL en sesión
 *    para evitar llamadas repetitivas innecesarias.
 */
class RemoteCatalogRepository(
    private val remoteDataSource: RemoteCatalogDataSource,
    private val localCache: LocalCatalogCache,
    private val fallbackMockRepository: CatalogRepository = MockCatalogRepository(),
    private val freshnessTtl: Duration = DEFAULT_FRESHNESS_TTL,
    private val timeSource: TimeSource = TimeSource.Monotonic,
    private val ioDispatcher: CoroutineDispatcher = AppIoDispatcher,
    private val seedWithFallbackOnColdStart: Boolean = false,
) : CatalogRepository {

    private val _state = MutableStateFlow<CatalogLoadState>(CatalogLoadState.Loading)
    val state: StateFlow<CatalogLoadState> = _state.asStateFlow()

    private val syncMutex = Mutex()
    private var lastSuccessfulSyncMark: TimeMark? = null

    /**
     * Carga inicial: pinta primero la caché local si existe y sincroniza la red solo si
     * la sesión aún no está fresca o [forceRefresh] es `true`.
     */
    suspend fun loadCatalog(forceRefresh: Boolean = false) {
        if (!forceRefresh && isFreshInSession() && state.value is CatalogLoadState.Success) {
            return
        }

        syncMutex.withLock {
            if (!forceRefresh && isFreshInSession() && state.value is CatalogLoadState.Success) {
                return
            }

            val cachedEnvelope = withContext(ioDispatcher) { localCache.loadEnvelope() }
            if (cachedEnvelope != null && state.value !is CatalogLoadState.Success) {
                _state.value = CatalogLoadState.Success(
                    catalog = cachedEnvelope.catalog,
                    isFromCache = true,
                )
            } else if (cachedEnvelope == null && state.value !is CatalogLoadState.Success) {
                if (seedWithFallbackOnColdStart) {
                    _state.value = CatalogLoadState.Success(
                        catalog = fallbackMockRepository.getCatalog(),
                        isFromCache = true,
                    )
                } else {
                    _state.value = CatalogLoadState.Loading
                }
            }

            fetchRemoteLocked(cachedEnvelope = cachedEnvelope)
        }
    }

    /**
     * Fuerza una revalidación remota (sigue aprovechando `304 Not Modified` si no hubo cambios).
     */
    suspend fun retry() {
        syncMutex.withLock {
            val cachedEnvelope = withContext(ioDispatcher) { localCache.loadEnvelope() }
            val visibleCatalog = (state.value as? CatalogLoadState.Success)?.catalog
            if (cachedEnvelope == null && visibleCatalog == null) {
                _state.value = CatalogLoadState.Loading
            }
            fetchRemoteLocked(cachedEnvelope = cachedEnvelope)
        }
    }

    /**
     * Permite abrir el catálogo de ejemplo local bajo demanda si la primera descarga falla
     * y todavía no existe caché remota guardada (sin sobrescribir la caché remota).
     */
    suspend fun loadDemoCatalog() {
        syncMutex.withLock {
            val demo = fallbackMockRepository.getCatalog()
            _state.value = CatalogLoadState.Success(
                catalog = demo,
                isFromCache = true,
                syncWarning = "Mostrando catálogo local integrado. Pulsa reintentar para sincronizar con el remoto.",
            )
        }
    }

    /** Limpia la caché local de catálogo almacenada en disco/localStorage sin interrumpir la sesión actual. */
    suspend fun clearLocalCache() {
        syncMutex.withLock {
            withContext(ioDispatcher) {
                localCache.clear()
            }
            lastSuccessfulSyncMark = null
        }
    }

    private fun isFreshInSession(): Boolean {
        val lastSync = lastSuccessfulSyncMark ?: return false
        return lastSync.elapsedNow() < freshnessTtl
    }

    private suspend fun fetchRemoteLocked(cachedEnvelope: CachedCatalogEnvelope?) {
        try {
            val result = withContext(ioDispatcher) {
                remoteDataSource.fetchCatalog(
                    etag = cachedEnvelope?.etag,
                    lastModified = cachedEnvelope?.lastModified,
                )
            }

            when (result) {
                is RemoteCatalogResult.Updated -> {
                    withContext(ioDispatcher) {
                        localCache.saveCatalog(
                            catalog = result.catalog,
                            etag = result.etag,
                            lastModified = result.lastModified,
                        )
                    }
                    lastSuccessfulSyncMark = timeSource.markNow()
                    _state.value = CatalogLoadState.Success(
                        catalog = result.catalog,
                        isFromCache = false,
                        syncWarning = null,
                    )
                }

                is RemoteCatalogResult.NotModified -> {
                    withContext(ioDispatcher) {
                        localCache.updateValidators(
                            etag = result.etag,
                            lastModified = result.lastModified,
                        )
                    }
                    val catalog = cachedEnvelope?.catalog
                    if (catalog != null) {
                        lastSuccessfulSyncMark = timeSource.markNow()
                        _state.value = CatalogLoadState.Success(
                            catalog = catalog,
                            isFromCache = false,
                            syncWarning = null,
                        )
                    } else {
                        _state.value = CatalogLoadState.Error(
                            message = "El servidor indicó sin cambios (304), pero no había copia local.",
                        )
                    }
                }
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            val readableMessage = InputSanitizer.sanitizeUserErrorMessage(
                error = error,
                fallback = "No se pudo descargar el catálogo remoto. Comprueba tu conexión a internet.",
            )
            if (cachedEnvelope != null) {
                _state.value = CatalogLoadState.Success(
                    catalog = cachedEnvelope.catalog,
                    isFromCache = true,
                    syncWarning = "Modo sin conexión: usando última copia guardada.",
                )
            } else if (seedWithFallbackOnColdStart) {
                val visibleCatalog = (state.value as? CatalogLoadState.Success)?.catalog
                    ?: fallbackMockRepository.getCatalog()
                _state.value = CatalogLoadState.Success(
                    catalog = visibleCatalog,
                    isFromCache = true,
                    syncWarning = "Modo sin conexión: mostrando catálogo integrado.",
                )
            } else {
                _state.value = CatalogLoadState.Error(message = readableMessage)
            }
        }
    }

    override suspend fun getCatalog(): Catalog {
        val current = state.value
        if (current is CatalogLoadState.Success) {
            return current.catalog
        }
        loadCatalog()
        return when (val loaded = state.value) {
            is CatalogLoadState.Success -> loaded.catalog
            is CatalogLoadState.Error -> throw IllegalStateException(loaded.message)
            CatalogLoadState.Loading -> throw IllegalStateException("El catálogo sigue cargando.")
        }
    }

    override suspend fun getTrackById(trackId: String): Track? =
        getCatalog().tracks.firstOrNull { it.id == trackId }

    override suspend fun getPlaylistById(playlistId: String): Playlist? =
        getCatalog().playlists.firstOrNull { it.id == playlistId }

    override suspend fun getTracksByEra(eraId: String): List<Track> =
        getCatalog().tracks.filter { it.eraId == eraId }

    companion object {
        val DEFAULT_FRESHNESS_TTL: Duration = 60.seconds
    }
}
