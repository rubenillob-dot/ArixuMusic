const CACHE_VERSION = "arixumusic-shell-v4";
const APP_SHELL_ASSETS = [
  "./",
  "./index.html",
  "./splash.js",
  "./app-loader.js",
  "./manifest.webmanifest",
  "./favicon.ico",
  "./icons/icon-192.png",
  "./icons/icon-512.png",
  "./icons/apple-touch-icon.png",
  "./icons/logo-claro.webp"
];

const HASHED_IMMUTABLE_PATTERN = /\/[a-f0-9]{12,}\.(wasm|js|mjs)$/i;
const STATIC_ASSET_PATTERN = /\.(webp|png|jpg|jpeg|ico|woff2?|ttf|otf)$/i;

function isSafeScopedPath(url) {
  const scopePathname = new URL(self.registration.scope).pathname;
  const pathname = url.pathname;
  const lower = pathname.toLowerCase();
  if (!pathname.startsWith(scopePathname)) return false;
  if (lower.endsWith("/sw.js")) return false;
  if (lower.includes("..") || lower.includes("%2e") || lower.includes("%2f") || lower.includes("\\")) {
    return false;
  }
  return true;
}

function isCacheableResponse(response, url) {
  return (
    response &&
    response.status === 200 &&
    response.type === "basic" &&
    !url.search
  );
}

function isImmutableAsset(pathname) {
  return (
    HASHED_IMMUTABLE_PATTERN.test(pathname) ||
    pathname.includes("/composeResources/") ||
    (pathname.includes("/icons/") && STATIC_ASSET_PATTERN.test(pathname))
  );
}

self.addEventListener("install", (event) => {
  event.waitUntil(
    caches
      .open(CACHE_VERSION)
      .then((cache) => cache.addAll(APP_SHELL_ASSETS))
      .then(() => self.skipWaiting())
  );
});

self.addEventListener("activate", (event) => {
  event.waitUntil(
    caches
      .keys()
      .then((keys) =>
        Promise.all(
          keys
            .filter((key) => key !== CACHE_VERSION)
            .map((key) => caches.delete(key))
        )
      )
      .then(() => self.clients.claim())
  );
});

self.addEventListener("fetch", (event) => {
  const { request } = event;

  // Solo cacheamos GET del mismo origen dentro del scope y nunca interceptamos Range (streaming de audio)
  if (request.method !== "GET" || request.headers.has("range")) {
    return;
  }

  const url = new URL(request.url);
  if (url.origin !== self.location.origin || !isSafeScopedPath(url)) {
    return;
  }

  // 1. Recursos inmutables (chunks .wasm/.js con hash, iconos, composeResources): Cache-First
  if (isImmutableAsset(url.pathname)) {
    event.respondWith(
      caches.open(CACHE_VERSION).then((cache) =>
        cache.match(request).then((cached) => {
          if (cached) return cached;
          return fetch(request)
            .then((networkResponse) => {
              if (isCacheableResponse(networkResponse, url)) {
                cache.put(request, networkResponse.clone()).catch(() => {});
              }
              return networkResponse;
            })
            .catch(
              () => new Response("Sin conexión", { status: 503, statusText: "Service Unavailable" })
            );
        })
      )
    );
    return;
  }

  // 2. Shell y scripts de arranque (index.html, arixumusicApp.js, skiko.wasm, etc.): Stale-While-Revalidate
  // Devuelve al instante desde caché en aperturas repetidas y refresca en segundo plano.
  event.respondWith(
    caches.open(CACHE_VERSION).then((cache) =>
      cache.match(request).then((cached) => {
        const networkUpdate = fetch(request)
          .then((networkResponse) => {
            if (isCacheableResponse(networkResponse, url)) {
              cache.put(request, networkResponse.clone()).catch(() => {});
            }
            return networkResponse;
          })
          .catch(() => null);

        if (cached) {
          event.waitUntil(networkUpdate);
          return cached;
        }

        return networkUpdate.then((networkResponse) => {
          if (networkResponse) return networkResponse;
          if (request.mode === "navigate") {
            return cache.match("./index.html").then(
              (shell) =>
                shell || new Response("Sin conexión", { status: 503, statusText: "Service Unavailable" })
            );
          }
          return new Response("Sin conexión", { status: 503, statusText: "Service Unavailable" });
        });
      })
    )
  );
});
