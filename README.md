<div align="center">

<img src="assets/branding/arixumusic-logo-claro.webp" alt="Logo de ArixuMusic" width="128" height="128" />

# ArixuMusic

**El reproductor musical comunitario de [ImArixu](https://www.twitch.tv/imarixu) y los Arixulitos**

Escucha en un solo lugar todos los temazos, tiraderas y dedicatorias nacidas en directo, desde **Android** o directamente en tu navegador como **Web App (PWA)** — sin registro, sin anuncios y con privacidad 100 % local.

<p>
  <a href="https://rubenillob-dot.github.io/ArixuMusic/">
    <img src="https://img.shields.io/badge/Abrir_Web_App_(PWA)-C084FC?style=for-the-badge&logo=googlechrome&logoColor=160A26" alt="Abrir ArixuMusic Web App" />
  </a>
  <a href="https://github.com/rubenillob-dot/ArixuMusic/actions/workflows/deploy-web.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/rubenillob-dot/ArixuMusic/deploy-web.yml?style=for-the-badge&label=Deploy%20PWA&logo=githubactions&logoColor=white" alt="Estado del despliegue PWA" />
  </a>
</p>

<p>
  <img src="https://img.shields.io/badge/Kotlin_Multiplatform-2.2.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin Multiplatform 2.2.21" />
  <img src="https://img.shields.io/badge/Compose_Multiplatform-1.10.1-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Compose Multiplatform 1.10.1" />
  <img src="https://img.shields.io/badge/Android-API_24%2B-3DDC84?style=flat-square&logo=android&logoColor=11131A" alt="Android API 24+" />
  <img src="https://img.shields.io/badge/Web_/_PWA-JS_%26_Wasm-F7DF1E?style=flat-square&logo=javascript&logoColor=11131A" alt="Web JS y Wasm" />
  <img src="https://img.shields.io/badge/Catálogo-v3_·_30_pistas-FF4D8D?style=flat-square" alt="Catálogo v3 con 30 pistas" />
</p>

[Qué es](#qué-es-arixumusic) ·
[Catálogo actual](#catálogo-actual) ·
[Funcionalidades](#funcionalidades-implementadas) ·
[Arquitectura](#arquitectura-y-stack) ·
[Cómo ejecutarlo](#cómo-ejecutar-el-proyecto) ·
[Gestión del catálogo](#gestión-del-catálogo-y-scripts)

</div>

---

## Qué es ArixuMusic

**ArixuMusic** es una aplicación multiplataforma diseñada para reunir, ordenar y reproducir las canciones creadas por la comunidad del canal de Twitch de **ImArixu** (Ariadna «Ari»).

Está construida con **Kotlin Multiplatform** y **Compose Multiplatform**, lo que permite compartir casi toda la interfaz y la lógica de negocio entre:

- **Android (app nativa):** reproducción en segundo plano con AndroidX Media3 (ExoPlayer + notificación y controles en pantalla de bloqueo).
- **Web / PWA (escritorio, Android e iOS):** desplegada automáticamente en [GitHub Pages](https://rubenillob-dot.github.io/ArixuMusic/), instalable en la pantalla de inicio con Service Worker y controles multimedia del sistema mediante Media Session API.

---

## Catálogo actual

El catálogo se encuentra en su **versión 3** e incluye **30 canciones completas**, cada una con su **audio**, **portada optimizada en WebP** y **letra íntegra** con créditos comunitarios:

| Era | Acento | Pistas | Descripción |
| :--- | :---: | :---: | :--- |
| **Operación Temazo** | `#FF4D8D` | 14 | Temazos originales creados por la comunidad para Operación Temazo. |
| **Batalla de Arixulitos** | `#7C4DFF` | 11 | Tiraderas, barras y duelos musicales entre los arixulitos del chat. |
| **Cumpleaños de Arixu** | `#00E5FF` | 5 | Canciones homenaje dedicadas a Ariadna por su cumpleaños. |

Además, organiza el contenido en **4 playlists**:
1. **Esenciales de ArixuMusic** *(selección destacada de las tres eras)*
2. **Operación Temazo**
3. **Batalla de Arixulitos**
4. **Cumpleaños de Arixu**

> **Resiliencia y disponibilidad:** el catálogo JSON se carga desde GitHub Raw con **espejo automático de respaldo en Supabase Storage**, **caché offline local** (`SharedPreferences` en Android y `localStorage` en Web) y catálogo base embebido por si no hay conexión. Los audios y portadas se sirven desde **Supabase Storage**.

---

## Funcionalidades implementadas

### Reproductor inmersivo y letras
- **Vista panorámica (`NowPlayingScreen`):** portada envolvente a pantalla completa con degradado tintado según la Era de la canción y apertura directa al pulsar cualquier pista.
- **Modo `LYRICS` inmersivo:** alterna con una transición suave entre la vista de portada y la letra completa con notas de *lore* del directo y créditos de autores/colaboradores, sin cortar la reproducción.
- **Gestos y navegación fluida:** deslizar hacia abajo para minimizar, soporte nativo del botón atrás (`PlatformBackHandler`) y **MiniPlayer persistente** sobre la barra de navegación.
- **Control total de cola:** reproducir/pausar, anterior/siguiente, barra de progreso con búsqueda (*seek*), modo aleatorio (*shuffle*), repetición (`Desactivada`, `Toda la cola`, `Una canción`) y *Autoplay* continuo.
- **Segundo plano y sistema:** servicio en primer plano `ArixuPlaybackService` (Media3) en Android y `MediaSession` + soporte iOS en Web/PWA.

### Pantallas y experiencia de usuario
- **Inicio (`HomeScreen`):** saludo dinámico según la hora del día, menú superior rápido, grid de accesos rápidos (Favoritos, playlists y recientes), carrusel *Mixes de la Comunidad*, sección *Más de la Comunidad* por autor y selección de temazos en un toque.
- **Explorar (`ExploreScreen`):** buscador instantáneo por título, autor o letra, filtros combinables por **Era** y **estilo musical**, y reproducción directa de los resultados filtrados.
- **Biblioteca y Recientes (`LibraryScreen`, `RecentsScreen`):** gestión de canciones favoritas (con el icono personalizado de la mascota de Arixu), playlists guardadas e historial de escuchas recientes.
- **Detalle de Playlist (`PlaylistDetailScreen`):** cabecera temática, duración total, reproducción ordenada o aleatoria y acceso rápido a favoritos.
- **Acerca de ImArixu (`AboutImArixuScreen`):** pantalla dedicada con estética Twitch, tarjeta del código de creador **`ARIXU`** (Epic Games / Fortnite) con botón de copiado rápido y cuadrícula de redes oficiales con **logos vectoriales propios** (Twitch, Kick, YouTube, Instagram, TikTok, Discord, WhatsApp y Solo.to).
- **Configuración y privacidad (`SettingsScreen`):**
  - Selector de tema **Oscuro / Claro / Sistema** con cambio al instante sin interrumpir el audio.
  - Ajustes de reproducción: *Autoplay*, repetición por defecto y mostrar letras/lore por defecto.
  - **Modo ahorro de datos**, limpieza de historial reciente, refresco limpio de caché del catálogo y confirmaciones opcionales.
  - Privacidad local granular (decidir si se guarda historial o favoritos) y borrado total de datos del dispositivo.
- **Información y legal (`InfoScreen`):** créditos técnicos y comunitarios, política frente al plagio, aviso legal y acceso directo a GitHub para reportar errores.

### Identidad visual y rendimiento
- **Tema dual con acento morado claro:** paleta oscura (`#121212` con acento `#C084FC`) y clara de alto contraste (`#F4F5F9` con acento `#8E44EC`), verificadas mediante pruebas automáticas de contraste WCAG y sincronizadas con la barra del sistema en Android y el navegador en Web.
- **Branding unificado:** recorte integrado de Arixu en Favoritos, Inicio y Biblioteca, pantalla de carga (*splash*) en Web y conjunto completo de iconos adaptativos (Android) y PWA/iOS.
- **Optimizado para fluidez:** el progreso de reproducción se aísla en un `StateFlow` independiente consumido solo por los componentes hoja para evitar recomposiciones innecesarias, y las portadas se cachean en memoria y disco con **Coil 3**.

---

## Arquitectura y stack

### Flujo de datos y capas

```mermaid
flowchart LR
    subgraph Origen["Catálogo y medios"]
        GH["GitHub Raw<br/>(catalogo.json)"]
        SB["Supabase Storage<br/>(espejo + audios + portadas)"]
    end

    subgraph Data["Capa Data (commonMain)"]
        REPO["RemoteCatalogRepository<br/>(Ktor + caché offline + fallback)"]
        STORE["KeyValueStorage<br/>(SharedPreferences / localStorage)"]
    end

    subgraph Domain["Capa Domain"]
        PM["PlayerManager"]
        LM["LibraryManager"]
        SM["AppSettingsManager"]
    end

    subgraph Platform["Motores de plataforma"]
        AND["Android: Media3 ExoPlayer<br/>+ MediaSessionService"]
        WEB["Web/PWA: HTMLAudioElement<br/>+ Media Session API"]
    end

    UI["Compose Multiplatform UI<br/>(Material 3 · Tema Oscuro/Claro)"]

    GH --> REPO
    SB --> REPO
    REPO <--> STORE
    LM <--> STORE
    SM <--> STORE
    REPO --> UI
    PM --> UI
    LM --> UI
    SM --> UI
    PM --> AND
    PM --> WEB
```

### Stack tecnológico

| Área | Tecnología | Versión |
| :--- | :--- | :--- |
| **Lenguaje y base** | Kotlin Multiplatform | `2.2.21` |
| **Interfaz** | Compose Multiplatform + Material 3 | `1.10.1` / `1.9.0` |
| **Plataformas** | Android (`minSdk 24`, `targetSdk 36`), Web JS (PWA) y Wasm (`wasmJs`) | AGP `8.13.1` |
| **Audio Android** | AndroidX Media3 (`exoplayer`, `session`, `common`) | `1.9.0` |
| **Audio Web** | `HTMLAudioElement` + `MediaSession` + Service Worker | Nativo |
| **Red y datos** | Ktor Client (OkHttp / JS), `kotlinx.serialization`, `kotlinx.coroutines` | `3.2.3` / `1.9.0` / `1.10.2` |
| **Imágenes** | Coil 3 (`coil-compose`, `coil-network-ktor3`) | `3.3.0` |
| **Infraestructura** | Supabase Storage (media) · GitHub Actions & Pages (CI/CD PWA) | Automático en `main` |
| **Toolchain** | Gradle Daemon con JDK 21 (`jvmTarget 17` en Android) | JDK 21 |

### Estructura del repositorio

```text
ArixuMusic/
├── .github/workflows/
│   └── deploy-web.yml            # Build JS de producción y despliegue automático a GitHub Pages
├── assets/branding/              # Logos principales, icono .ico y recorte base de la mascota
├── catalog-template/
│   ├── catalogo.json             # Catálogo publicado (v3, 30 pistas, 3 eras, 4 playlists)
│   ├── metadata-overrides.json   # Metadatos editables (estilo, lore, destacados) conservados al sincronizar
│   ├── sync-report.json          # Reporte de verificación de la última sincronización
│   ├── covers/                   # Portadas optimizadas WebP (tracks y playlists)
│   └── README_CATALOGO.md        # Guía detallada del pipeline de catálogo y hosting
├── composeApp/
│   └── src/
│       ├── commonMain/           # Código compartido: UI, temas, pantallas, dominio, red y caché
│       ├── commonTest/           # Suite de tests unitarios compartidos (6 archivos de pruebas)
│       ├── androidMain/          # MainActivity, ArixuPlaybackService (Media3), previews y recursos
│       ├── webMain/              # Entrada Web, index.html, manifest.webmanifest, sw.js e iconos PWA
│       ├── jsMain/               # Implementaciones JS (audio, almacenamiento, tema y MediaSession)
│       └── wasmJsMain/           # Implementaciones WebAssembly equivalentes
└── scripts/                      # Utilidades Python para catálogo, Supabase Storage y branding
```

---

## Cómo ejecutar el proyecto

### Requisitos previos
- **JDK 21** (el proyecto usa Gradle Daemon Toolchain con JDK 21).
- **Android Studio** (o Android SDK con API 36) si vas a compilar o ejecutar la app Android.
- **Python 3** *(opcional)*, únicamente si vas a usar los scripts de sincronización de canciones, branding o subida a Supabase.

> En Windows PowerShell usa `.\gradlew.bat`; en macOS/Linux usa `./gradlew`.

### 1. Ejecutar la versión Web / PWA en local

```bash
# Servidor de desarrollo Web (JS)
./gradlew :composeApp:jsBrowserDevelopmentRun

# Servidor de desarrollo WebAssembly (Wasm)
./gradlew :composeApp:wasmJsBrowserDevelopmentRun

# Generar bundle de producción (el mismo que se despliega en GitHub Pages)
./gradlew :composeApp:jsBrowserDistribution
```

### 2. Compilar e instalar en Android

- Abre la carpeta raíz `ArixuMusic` en **Android Studio**, selecciona un emulador o dispositivo físico y ejecuta la configuración `composeApp` (también incluye `@Preview` en [ArixuPreviews.kt](composeApp/src/androidMain/kotlin/com/imarixu/arixumusic/ui/previews/ArixuPreviews.kt)).
- O compila el APK de depuración desde terminal:

```bash
./gradlew :composeApp:assembleDebug
```

### 3. Ejecutar las pruebas automatizadas

La suite de `commonTest` cubre dominio del catálogo, buscador y biblioteca, motor del reproductor (`PlayerManager`), catálogo remoto/caché, configuración/privacidad y contraste WCAG del tema:

```bash
# Tests compartidos en JVM/Android
./gradlew :composeApp:testDebugUnitTest

# Tests compartidos en navegador (JS)
./gradlew :composeApp:jsBrowserTest
```

---

## Gestión del catálogo y scripts

El repositorio incluye cuatro scripts en [`scripts/`](scripts/) para mantener el catálogo y los recursos visuales sin tareas manuales repetitivas:

| Script | Propósito |
| :--- | :--- |
| [`scripts/sync_musica_arixu.py`](scripts/sync_musica_arixu.py) | Escanea de forma no destructiva la carpeta local `Musica Arixu`, empareja audio/portada/letra, optimiza carátulas a WebP `512×512`, actualiza `catalogo.json` + `GeneratedCommunityCatalog.kt` e incluye un servidor HTTP local con CORS y soporte `Range`. |
| [`scripts/upload_supabase_storage.py`](scripts/upload_supabase_storage.py) | Sube en paralelo audios, portadas y `catalogo.json` al bucket público `arixumusic-media` de Supabase Storage leyendo credenciales desde `.env.local` (ignorado en Git). |
| [`scripts/generate_branding_assets.py`](scripts/generate_branding_assets.py) | Genera todos los iconos `mipmap` de Android, favicons e iconos PWA/iOS a partir del logo claro principal. |
| [`scripts/prepare_arixu_mascot.py`](scripts/prepare_arixu_mascot.py) | Procesa el recorte de la mascota para generar el recurso multiplataforma transparente `arixu_mascot.png`. |

Para el paso a paso completo (metadatos personalizados, pruebas en local y publicación en Supabase o Cloudflare R2), consulta la guía dedicada: **[catalog-template/README_CATALOGO.md](catalog-template/README_CATALOGO.md)**.

---

## Comunidad ImArixu, autoría y aviso legal

- **Canal de Twitch:** [twitch.tv/imarixu](https://www.twitch.tv/imarixu) · **Hub de redes:** [solo.to/imarixu](https://solo.to/imarixu) · **Discord:** [Comunidad Arixulitos](https://discord.gg/Mnnwahbtd3)
- **Código de creador en Fortnite / Epic Games:** `ARIXU`
- **Diseño y desarrollo:** **Rubén** ([`@rubenillob-dot`](https://github.com/rubenillob-dot))
- **Soporte y reporte de bugs:** puedes abrir una *Issue* en este repositorio de GitHub para informar de errores, sugerir mejoras o comunicar correcciones de créditos.

> **Nota legal:** ArixuMusic es un proyecto comunitario independiente sin fines comerciales creado exclusivamente para escuchar y conservar las canciones surgidas en torno a la comunidad de ImArixu. La autoría creativa y las letras de cada tema pertenecen a los miembros acreditados en cada pista. Ante cualquier error de atribución o solicitud de retirada, se revisará y corregirá a la mayor brevedad.
