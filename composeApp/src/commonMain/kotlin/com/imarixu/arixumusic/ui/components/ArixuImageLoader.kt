package com.imarixu.arixumusic.ui.components

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.memory.MemoryCache
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.CachePolicy
import coil3.request.crossfade
import com.imarixu.arixumusic.data.remote.RemoteCatalogDataSource
import io.ktor.client.HttpClient

/**
 * Configura un único `ImageLoader` multiplataforma reutilizando el mismo [HttpClient]
 * perezoso del catálogo para evitar duplicar pools de conexiones, hilos y sesiones TLS.
 */
fun createArixuImageLoader(
    context: PlatformContext,
    httpClientProvider: () -> HttpClient = RemoteCatalogDataSource::createDefaultHttpClient,
): ImageLoader =
    ImageLoader.Builder(context)
        .components {
            add(KtorNetworkFetcherFactory(httpClient = httpClientProvider))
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
