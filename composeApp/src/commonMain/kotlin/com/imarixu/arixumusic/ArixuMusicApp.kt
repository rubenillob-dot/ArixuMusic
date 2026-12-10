package com.imarixu.arixumusic

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * Punto de entrada mínimo compartido de Compose Multiplatform.
 * Las pantallas completas se construirán en las siguientes iteraciones.
 */
@Composable
fun ArixuMusicApp() {
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "ArixuMusic — Base KMP lista")
            }
        }
    }
}
