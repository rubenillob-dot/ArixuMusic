# Guía para actualizar el catálogo de ArixuMusic sin recompilar la app

**ArixuMusic** descarga automáticamente `catalogo.json` al iniciarse usando Ktor Client y guarda la última copia válida en caché local (`SharedPreferences` en Android y `localStorage` en Web/PWA).  
Esto significa que puedes añadir nuevos temazos, portadas, letras, lore o playlists **sin publicar una nueva versión de la app**.

---

## 1. Dónde alojar los archivos

Necesitas un alojamiento HTTPS estático público que permita **CORS** (`Access-Control-Allow-Origin: *`) para que la versión Web/PWA pueda leer `catalogo.json` y reproducir los `.mp3`:

- **Opción gratuita y rápida:** **GitHub Pages** o un repositorio público dedicado (ej. `ArixuMusic-Catalog` con `audio/`, `covers/` y `catalogo.json`).
- **Opción recomendada para muchos `.mp3`:** **Cloudflare R2** (almacenamiento de objetos sin costes de salida) + dominio público HTTPS.

Estructura recomendada en tu hosting:
```text
/
├── catalogo.json
├── audio/
│   ├── chat-en-llamas.mp3
│   └── nuevo-temazo.mp3
└── covers/
    ├── playlists/
    │   └── esenciales-imarixu.webp
    └── tracks/
        └── nuevo-temazo.webp
```

---

## 2. Cómo añadir un nuevo temazo paso a paso

### Paso 1: Prepara y sube el audio y la portada
1. Exporta el audio en **MP3** (`192 kbps` o `256 kbps`, volumen normalizado) con nombre limpio en minúsculas y guiones, por ejemplo `nuevo-temazo.mp3`.
2. Exporta la portada cuadrada (`512x512` o `800x800` en `.webp` o `.jpg`, idealmente `< 150 KB`), por ejemplo `nuevo-temazo.webp`.
3. Sube ambos archivos a tu hosting y verifica en el navegador que sus URLs HTTPS abren directamente.

### Paso 2: Añade la entrada en `tracks` dentro de `catalogo.json`
Añade un nuevo objeto dentro del array `"tracks"` respetando exactamente estos campos:

```json
{
  "id": "trk-nuevo-temazo",
  "title": "Nombre del Temazo",
  "credits": {
    "lyricists": ["Usuario1", "Usuario2"],
    "producersOrTools": ["Productor", "FL Studio"],
    "featuredIn": "Directo Especial Viernes"
  },
  "style": "Synthwave",
  "eraId": "era-directos-caoticos",
  "durationSec": 182,
  "audioUrl": "https://tu-dominio.com/audio/nuevo-temazo.mp3",
  "coverUrl": "https://tu-dominio.com/covers/tracks/nuevo-temazo.webp",
  "lyrics": "[Estribillo]\nEscribe aquí la letra con saltos \\n...",
  "loreNote": "Contexto o meme del directo donde nació este temazo.",
  "releaseDate": "2026-12-15",
  "isFeatured": true
}
```

> **Campos opcionales (`null` permitido):** `featuredPlaylistId`, `credits.featuredIn`, `lyrics`, `loreNote`.

### Paso 3: Inclúyelo en una playlist (opcional)
Añade su `"id"` (ej. `"trk-nuevo-temazo"`) dentro de `"trackIds"` en la playlist que quieras dentro de `"playlists"`.

### Paso 4: Actualiza la metadata y publica
1. Incrementa `"version"` (o mantén un entero >= 1) y actualiza `"updatedAt"` en formato ISO-8601 (`"2026-12-15T20:00:00Z"`).
2. Valida que el JSON no tenga comas sobrantes ni errores de sintaxis (por ejemplo con `jsonlint` o VS Code).
3. Sube el `catalogo.json` actualizado a la misma URL configurada en la app (`CatalogConfig.DEFAULT_CATALOG_URL`).

---

## 3. Lista rápida de comprobación antes de publicar

- [ ] Todos los `eraId` de `tracks` y `playlists` existen dentro de `"eras"`.
- [ ] Todos los `trackIds` de cada playlist existen dentro de `"tracks"`.
- [ ] `featuredPlaylistId` (si no es `null`) coincide con el `id` de una playlist existente.
- [ ] `durationSec` es un número entero mayor que `0`.
- [ ] Las URLs `audioUrl` y `coverUrl` usan **HTTPS** y son accesibles públicamente.
- [ ] Si modificas `accentHex` en una Era, usa formato `#RRGGBB` (ejemplo: `"#FF4D8D"`).

En la siguiente apertura de **ArixuMusic** (o pulsando *Reintentar*), tanto Android como Web/PWA descargarán los nuevos temazos y actualizarán la caché local automáticamente.
