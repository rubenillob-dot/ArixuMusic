package com.imarixu.arixumusic.domain.repository

import androidx.compose.runtime.Immutable
import com.imarixu.arixumusic.domain.model.Catalog

/**
 * Estados observables de carga del catálogo remoto y su caché local.
 */
sealed interface CatalogLoadState {
    data object Loading : CatalogLoadState

    @Immutable
    data class Success(
        val catalog: Catalog,
        val isFromCache: Boolean = false,
        val syncWarning: String? = null,
    ) : CatalogLoadState

    @Immutable
    data class Error(
        val message: String,
    ) : CatalogLoadState
}
