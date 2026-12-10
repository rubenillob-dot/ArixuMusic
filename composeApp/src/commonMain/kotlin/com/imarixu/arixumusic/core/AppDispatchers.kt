package com.imarixu.arixumusic.core

import kotlinx.coroutines.CoroutineDispatcher

/**
 * Dispatcher multiplataforma para operaciones de E/S (caché en disco, red y JSON)
 * fuera del hilo principal de renderizado.
 */
expect val AppIoDispatcher: CoroutineDispatcher
