package com.imarixu.arixumusic.ui.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Estado estable de búsqueda y filtros de la pestaña Explorar.
 *
 * Al encapsular los `mutableStateOf` en un holder `@Stable` creado fuera de `ExploreScreen`,
 * escribir en el buscador solo recompone `ExploreScreen` (y no `ArixuMusicApp`, `MiniPlayerBar`
 * ni `BottomNavBar`), conservando además los filtros al cambiar entre pestañas.
 */
@Stable
class ExploreFilterState {
    var query by mutableStateOf("")
    var selectedEraId by mutableStateOf<String?>(null)
    var selectedStyle by mutableStateOf<String?>(null)

    val hasActiveFilters: Boolean by derivedStateOf {
        query.isNotBlank() || selectedEraId != null || selectedStyle != null
    }

    fun toggleEra(eraId: String?) {
        selectedEraId = if (selectedEraId == eraId) null else eraId
    }

    fun toggleStyle(style: String?) {
        selectedStyle = if (selectedStyle == style) null else style
    }

    fun clear() {
        query = ""
        selectedEraId = null
        selectedStyle = null
    }
}
