package com.imarixu.arixumusic.ui.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.imarixu.arixumusic.core.security.InputSanitizer

/**
 * Estado estable de búsqueda y filtros de la pestaña Explorar.
 *
 * Al encapsular los `mutableStateOf` en un holder `@Stable` creado fuera de `ExploreScreen`,
 * escribir en el buscador solo recompone `ExploreScreen` (y no `ArixuMusicApp`, `MiniPlayerBar`
 * ni `BottomNavBar`), conservando además los filtros al cambiar entre pestañas y saneando
 * toda consulta de usuario.
 */
@Stable
class ExploreFilterState {
    var query by mutableStateOf("")
    var selectedEraId by mutableStateOf<String?>(null)
    var selectedStyle by mutableStateOf<String?>(null)

    val hasActiveFilters: Boolean by derivedStateOf {
        query.isNotBlank() || selectedEraId != null || selectedStyle != null
    }

    fun updateQuery(rawQuery: String) {
        query = InputSanitizer.sanitizeSearchQuery(rawQuery)
    }

    fun toggleEra(eraId: String?) {
        val safeEraId = eraId?.let(InputSanitizer::sanitizeIdentifier)
        selectedEraId = if (selectedEraId == safeEraId) null else safeEraId
    }

    fun toggleStyle(style: String?) {
        val safeStyle = style?.let { InputSanitizer.sanitizeText(it, maxLength = 80) }?.ifBlank { null }
        selectedStyle = if (selectedStyle == safeStyle) null else safeStyle
    }

    fun clear() {
        query = ""
        selectedEraId = null
        selectedStyle = null
    }
}
