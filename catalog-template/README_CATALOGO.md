# Guía del catálogo real y sincronización de `Musica Arixu`

**ArixuMusic** soporta tanto un catálogo inicial integrado en `commonMain` (generado directamente desde tus archivos reales en `Musica Arixu`) como sincronización remota automática mediante `catalogo.json` con Ktor Client y caché offline (`SharedPreferences` en Android y `localStorage` en Web/PWA).

---

## 1. Sincronizar archivos desde `Musica Arixu`

El proyecto incluye el script multiplataforma [sync_musica_arixu.py](../scripts/sync_musica_arixu.py), que:
- Localiza automáticamente `Musica Arixu` dentro de tu carpeta estándar de Música (`~/Music/Musica Arixu` en Windows/macOS o `~/Música/Musica Arixu` en Linux).
- **No modifica ni borra** nunca los archivos originales dentro de `Musica Arixu`.
- Empareja automáticamente audios (`.mp3`, `.m4a`, `.ogg`, `.wav`, `.flac`, `.aac`, `.opus`), portadas (`.webp`, `.jpg`, `.jpeg`, `.png`) y letras (`.txt`, `.lrc`, `.md`).
- Calcula la duración real (`durationSec`) y optimiza copias limpias de portadas en WebP `512×512`.
- Actualiza a la vez:
  1. `local-media/` *(ignorado en Git)*: copias limpias de audios, portadas, `catalogo.json` local y `sync-report.json`, listo para pruebas locales y subida a tu hosting remoto.
  2. `catalog-template/catalogo.json`, `catalog-template/covers/` y `catalog-template/sync-report.json`.
  3. `composeApp/src/commonMain/kotlin/com/imarixu/arixumusic/data/repository/GeneratedCommunityCatalog.kt` (usado por `MockCatalogRepository`).

### Ejecutar la sincronización

Desde la raíz del proyecto (`ArixuMusic`):

```powershell
# Windows (PowerShell) — detecta automáticamente Música\Musica Arixu
python scripts\sync_musica_arixu.py
```

```bash
# macOS / Linux — detecta automáticamente ~/Music/Musica Arixu o ~/Música/Musica Arixu
python3 scripts/sync_musica_arixu.py
```

Si quieres indicar una ruta personalizada o tu dominio definitivo de CDN/Cloudflare R2:

```bash
python scripts/sync_musica_arixu.py \
  --source "/ruta/a/Musica Arixu" \
  --base-url "https://tu-dominio-r2.dev"
```

---

## 2. Personalizar metadatos comunitarios sin perder cambios

Cuando añadas más información (estilo musical concreto, herramientas/productores, `loreNote`, `releaseDate` o `isFeatured`), edita [metadata-overrides.json](metadata-overrides.json) usando el `id` de cada pista (por ejemplo `"trk-ot-arixu-cortar-papas"`):

```json
{
  "tracks": {
    "trk-ot-arixu-cortar-papas": {
      "style": "Reggaetón / Urbano",
      "producersOrTools": ["Piyuyin", "Suno"],
      "loreNote": "Himno mítico de cortar papas con los VIP en directo.",
      "isFeatured": true
    }
  }
}
```

Cada vez que vuelvas a ejecutar `sync_musica_arixu.py`, tus ediciones en `metadata-overrides.json` se conservarán automáticamente.

---

## 3. Pruebas locales con audios reales (sin subir todavía a un CDN)

El propio script incluye un servidor HTTP local con **CORS** y soporte de **HTTP Range** (necesario para adelantar/retroceder audio en navegadores y ExoPlayer):

```bash
# Sincroniza y sirve local-media/ en http://127.0.0.1:8080
python scripts/sync_musica_arixu.py --serve --port 8080

# O levanta solo el servidor si ya sincronizaste antes
python scripts/sync_musica_arixu.py --serve-only --port 8080
```

- En **Web/PWA**: apunta `CatalogConfig.DEFAULT_CATALOG_URL` a `http://127.0.0.1:8080/catalogo.json`.
- En **Emulador Android**: usa `http://10.0.2.2:8080/catalogo.json` (generando con `--base-url http://10.0.2.2:8080`).

---

## 4. Subida a alojamiento remoto (Supabase Storage / CDN)

La carpeta `local-media/` generada ya tiene la estructura exacta lista para subir tal cual a **Supabase Storage** (bucket público `arixumusic-media`), **Cloudflare R2** o cualquier hosting HTTPS estático con CORS (`Access-Control-Allow-Origin: *`) y soporte `HTTP Range`:

```text
/
├── catalogo.json
├── audio/
│   ├── ot-arixu-cortar-papas.mp3
│   └── ...
└── covers/
    ├── playlists/
    │   ├── pl-esenciales-imarixu.webp
    │   └── ...
    └── tracks/
        ├── ot-arixu-cortar-papas.webp
        └── ...
```

### Subida automatizada a Supabase Storage

1. Crea un archivo `.env.local` en la raíz del proyecto *(ignorado en Git)* con:
   ```env
   SUPABASE_URL=https://tu-proyecto.supabase.co
   SUPABASE_SECRET_KEY=sb_secret_...
   SUPABASE_BUCKET=arixumusic-media
   ```
2. Sincroniza el catálogo y sube audios, portadas y `catalogo.json`:
   ```powershell
   python scripts\sync_musica_arixu.py
   python scripts\upload_supabase_storage.py --include-catalog
   ```
3. Si cambias de proveedor o dominio en el futuro (por ejemplo, Cloudflare R2), basta con ejecutar `python scripts/sync_musica_arixu.py --base-url "https://tu-cdn.com"` y actualizar `CatalogConfig.DEFAULT_CATALOG_URL` si fuera necesario.
