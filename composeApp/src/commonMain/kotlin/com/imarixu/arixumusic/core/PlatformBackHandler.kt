package com.imarixu.arixumusic.core

import androidx.compose.runtime.Composable

/**
 * Intercepta el botón/gesto "Atrás" del sistema cuando [enabled] es `true` para cerrar
 * pantallas superpuestas (reproductor, configuración, información, detalle de playlist)
 * sin salir de la aplicación.
 */
@Composable
expect fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
)
