package com.imarixu.arixumusic.data.repository

import com.imarixu.arixumusic.data.local.LocalCatalogCache
import com.imarixu.arixumusic.data.remote.RemoteCatalogDataSource
import com.imarixu.arixumusic.domain.model.Catalog
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.domain.repository.CatalogLoadState
import com.imarixu.arixumusic.domain.repository.CatalogRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Repositorio principal de catálogo con estrategia offline-first:
 * 1. Si existe caché local válida, la muestra inmediatamente incluso sin conexión.
 * 2. Descarga la última versión remota desde [RemoteCatalogDataSource] y actualiza caché.
 * 3. Expone estados claros `Loading`, `Success` (remoto o caché) y `Error` con soporte de reintento.
 */
class RemoteCatalogRepository(
    private val remoteDataSource: RemoteCatalogDataSource,
    private val localCache: LocalCatalogCache,
    private val fallbackMockRepository: CatalogRepository = MockCatalogRepository(),
) : CatalogRepository {

    private val _state = MutableStateFlow<CatalogLoadState>(CatalogLoadState.Loading)
    val state: StateFlow<CatalogLoadState> = _state.asStateFlow()

    /**
     * Carga inicial: muestra primero la caché local si existe y luego intenta sincronizar
     * la versión remota más reciente.
     */
    suspend fun loadCatalog() {
        val cached = localCache.loadCatalog()
        if (cached != null) {
            _state.value = CatalogLoadState.Success(
                catalog = cached,
                isFromCache = true,
            )
        } else {
            _state.value = CatalogLoadState.Loading
        }

        fetchRemoteAndUpdateState(cachedFallback = cached)
    }

    /**
     * Fuerza un reintento explícito de descarga remota.
     */
    suspend fun retry() {
        val currentCached = (state.value as? CatalogLoadState.Success)?.catalog
            ?: localCache.loadCatalog()

        if (currentCached == null) {
            _state.value = CatalogLoadState.Loading
        }
        fetchRemoteAndUpdateState(cachedFallback = currentCached)
    }

    /**
     * Permite abrir el catálogo local de ejemplo bajo demanda si la primera descarga falla
     * y todavía no existe caché remota guardada (sin sobrescribir la caché remota).
     */
    suspend fun loadDemoCatalog() {
        val demo = fallbackMockRepository.getCatalog()
        _state.value = CatalogLoadState.Success(
            catalog = demo,
            isFromCache = true,
            syncWarning = "Mostrando catálogo de ejemplo local. Pulsa reintentar cuando haya conexión o URL válida.",
        )
    }

    private suspend fun fetchRemoteAndUpdateState(cachedFallback: Catalog?) {
        try {
            val remoteCatalog = remoteDataSource.fetchCatalog()
            localCache.saveCatalog(remoteCatalog)
            _state.value = CatalogLoadState.Success(
                catalog = remoteCatalog,
                isFromCache = false,
                syncWarning = null,
            )
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Throwable) {
            val readableMessage = error.message?.takeIf { it.isNotBlank() }
                ?: "No se pudo descargar el catálogo remoto. Comprueba tu conexión a internet."
            if (cachedFallback != null) {
                _state.value = CatalogLoadState.Success(
                    catalog = cachedFallback,
                    isFromCache = true,
                    syncWarning = "Modo sin conexión: usando última copia guardada.",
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
}
