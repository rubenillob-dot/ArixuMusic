package com.imarixu.arixumusic.core

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/**
 * Observa cambios de ruta en el navegador (`window.location.hash`, ej. `#/explorar` o `#/404`)
 * para integrarlos de forma reactiva con [com.imarixu.arixumusic.ui.navigation.ArixuRouter]
 * sin recargar la página ni interrumpir la reproducción activa.
 */
expect fun observeWebLocationRoute(scope: CoroutineScope): StateFlow<String?>
