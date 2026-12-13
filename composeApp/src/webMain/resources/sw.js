const CACHE_VERSION = "arixumusic-shell-v3";
const APP_SHELL_ASSETS = [
  "./",
  "./index.html",
  "./splash.js",
  "./manifest.webmanifest",
  "./favicon.ico",
  "./icons/icon-192.png",
  "./icons/icon-512.png",
  "./icons/apple-touch-icon.png",
  "./icons/logo-claro.webp"
];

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

  // Estrategia network-first con fallback seguro a caché / respuesta offline válida
  event.respondWith(
    fetch(request)
      .then((networkResponse) => {
        // Evitar crecimiento ilimitado con query strings arbitrarios
        if (
          networkResponse &&
          networkResponse.status === 200 &&
          networkResponse.type === "basic" &&
          !url.search
        ) {
          const clone = networkResponse.clone();
          event.waitUntil(
            caches
              .open(CACHE_VERSION)
              .then((cache) => cache.put(request, clone))
              .catch(() => {})
          );
        }
        return networkResponse;
      })
      .catch(() =>
        caches.match(request).then((cached) => {
          if (cached) return cached;
          if (request.mode === "navigate") {
            return caches.match("./index.html").then(
              (shell) => shell || new Response("Sin conexión", { status: 503, statusText: "Service Unavailable" })
            );
          }
          return new Response("Sin conexión", { status: 503, statusText: "Service Unavailable" });
        })
      )
  );
});
