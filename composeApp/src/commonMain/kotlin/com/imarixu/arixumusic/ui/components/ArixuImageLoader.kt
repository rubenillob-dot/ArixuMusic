package com.imarixu.arixumusic.ui.components

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.memory.MemoryCache
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.CachePolicy
import coil3.request.crossfade

/**
 * Configura un único `ImageLoader` multiplataforma con:
 * - Caché de memoria acotada al 20% de la memoria disponible (evita picos de RAM/OOM).
 * - Caché de disco habilitada en plataformas compatibles (Android) y caché HTTP del navegador en Web.
 * - Fetcher Ktor 3 compartido para Android, WasmJS y JS.
 */
fun createArixuImageLoader(context: PlatformContext): ImageLoader =
    ImageLoader.Builder(context)
        .components {
            add(KtorNetworkFetcherFactory())
        }
        .memoryCache {
            MemoryCache.Builder()
                .maxSizePercent(context, percent = 0.20)
                .build()
        }
        .memoryCachePolicy(CachePolicy.ENABLED)
        .diskCachePolicy(CachePolicy.ENABLED)
        .crossfade(true)
        .build()
