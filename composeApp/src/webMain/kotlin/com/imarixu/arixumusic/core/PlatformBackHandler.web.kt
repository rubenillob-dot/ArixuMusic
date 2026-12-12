package com.imarixu.arixumusic.core

import androidx.compose.runtime.Composable

@Composable
actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    // En navegador web el cierre se gestiona mediante botón minimizar o gesto de arrastre.
}
