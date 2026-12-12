package com.imarixu.arixumusic.player

import com.imarixu.arixumusic.domain.player.PlayerManager
import kotlinx.coroutines.CoroutineScope

/**
 * Conecta [PlayerManager] con la API `navigator.mediaSession` del navegador para mostrar
 * título, autor, portada y controles nativos en pantalla de bloqueo, Centro de Control,
 * Dynamic Island y AirPods (iOS Safari/PWA, Android Chrome y navegadores de escritorio).
 */
internal expect fun bindWebMediaSession(
    playerManager: PlayerManager,
    scope: CoroutineScope,
)
