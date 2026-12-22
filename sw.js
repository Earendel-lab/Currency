const VERSION = 'currency-web-3';
const SHELL = [
  './',
  'index.html',
  'manifest.json',
  'icon.png',
  'icon-192.png',
  'icon-maskable.png',
  'fonts/geist.woff2',
  'fonts/ntype82.woff2',
  'rates.json',
  'currencies.json'
];
const FRESH = new Set(['rates.json', 'currencies.json', 'index.html', 'sw.js', 'manifest.json']);

self.addEventListener('install', event => {
  event.waitUntil(
    caches.open(VERSION).then(cache => cache.addAll(SHELL)).then(() => self.skipWaiting())
  );
});

self.addEventListener('activate', event => {
  event.waitUntil(
    caches.keys()
      .then(keys => Promise.all(keys.filter(key => key !== VERSION).map(key => caches.delete(key))))
      .then(() => self.clients.claim())
  );
});

const networkFirst = async request => {
  const cache = await caches.open(VERSION);
  try {
    const response = await fetch(request, { cache: 'no-cache' });
    if (response.ok) cache.put(request, response.clone());
    return response;
  } catch (error) {
    const hit = await cache.match(request, { ignoreSearch: true });
    if (hit) return hit;
    throw error;
  }
};

const staleWhileRevalidate = async request => {
  const cache = await caches.open(VERSION);
  const hit = await cache.match(request);
  const update = fetch(request).then(response => {
    if (response.ok) cache.put(request, response.clone());
    return response;
  });
  if (hit) {
    update.catch(() => {});
    return hit;
  }
  return update;
};

self.addEventListener('fetch', event => {
  const request = event.request;
  if (request.method !== 'GET') return;
  const url = new URL(request.url);
  if (url.origin !== self.location.origin) return;
  if (url.pathname.includes('/api/')) return;
  const name = url.pathname.split('/').pop() || 'index.html';
  if (request.mode === 'navigate' || FRESH.has(name)) {
    event.respondWith(networkFirst(request));
    return;
  }
  event.respondWith(staleWhileRevalidate(request));
});
