package com.imarixu.arixumusic.data.remote

/**
 * Punto único de configuración de la URL remota del catálogo de ArixuMusic.
 *
 * Cambia [DEFAULT_CATALOG_URL] para apuntar a tu `catalogo.json` publicado en
 * GitHub Pages, GitHub Raw, Cloudflare R2, Netlify o cualquier hosting HTTPS con CORS.
 */
object CatalogConfig {
    const val DEFAULT_CATALOG_URL: String =
        "https://raw.githubusercontent.com/rubenillob-dot/ArixuMusic/main/catalog-template/catalogo.json"

    /**
     * Espejo de respaldo en Supabase Storage por si GitHub Raw falla o corta la conexión.
     */
    const val FALLBACK_CATALOG_URL: String =
        "https://xhlnplcdobwaqtfzcvxw.supabase.co/storage/v1/object/public/arixumusic-media/catalogo.json"
}
