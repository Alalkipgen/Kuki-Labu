/* Kuki-Labu service worker: offline-first (docs/PLAN.md §10).
   The app shell is cache-first; the hymn pack is stale-while-revalidate
   so data updates arrive when online but the book always opens offline.
   Bump CACHE when the shell files change. */
'use strict';

const CACHE = 'kuki-labu-v13';
const SHELL = [
  './',
  './index.html',
  './styles.css',
  './app.js',
  './manifest.webmanifest',
  './icons/icon-192.png',
  './icons/icon-512.png',
  './icons/apple-touch-icon.png',
  './icons/favicon-32.png',
];
// The pack is cached separately, best-effort: cache.addAll is atomic,
// so one failed pack fetch must not fail the whole install and leave
// the user with no offline shell at all (the fetch handler below can
// still fill the pack in later, and stale-while-revalidate keeps it
// fresh once cached).
const DATA = ['./hymns-pack.json'];

self.addEventListener('install', event => {
  event.waitUntil(
    caches.open(CACHE)
      .then(async cache => {
        await cache.addAll(SHELL);
        await cache.addAll(DATA).catch(() => {});
      })
  );
});

// Updates wait until the current page is ready to reload. The page shows an
// accessible notice and sends this message only after the user chooses it;
// this avoids mixing an old document with a new worker mid-service.
self.addEventListener('message', event => {
  if (event.data && event.data.type === 'SKIP_WAITING') self.skipWaiting();
});

self.addEventListener('activate', event => {
  event.waitUntil(
    caches.keys()
      .then(keys => Promise.all(keys.filter(k => k !== CACHE).map(k => caches.delete(k))))
      .then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', event => {
  const req = event.request;
  if (req.method !== 'GET') return;
  const url = new URL(req.url);
  if (url.origin !== self.location.origin) return;

  if (url.pathname.endsWith('hymns-pack.json')) {
    // Stale-while-revalidate for the data file. The revalidation is held
    // open with waitUntil, so the browser cannot stop the worker before
    // the fresh pack (for example, a content-free holding pack) is stored.
    const network = fetch(req).then(async resp => {
      if (resp.ok) await (await caches.open(CACHE)).put(req, resp.clone());
      return resp;
    });
    event.waitUntil(network.catch(() => {}));
    event.respondWith(
      caches.open(CACHE)
        .then(cache => cache.match(req))
        .then(cached => cached || network)
    );
    return;
  }

  // Cache-first for the shell; navigations fall back to the cached page.
  event.respondWith(
    caches.match(req, { ignoreSearch: true }).then(cached => {
      if (cached) return cached;
      return fetch(req).then(resp => {
        if (resp.ok) {
          const copy = resp.clone();
          caches.open(CACHE).then(cache => cache.put(req, copy));
        }
        return resp;
      }).catch(() => {
        if (req.mode === 'navigate') return caches.match('./index.html');
        throw new Error('offline and not cached: ' + req.url);
      });
    })
  );
});
