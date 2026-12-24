/* ATELIER — service worker: apre l'app anche senza rete, i dati restano sul dispositivo */
const CACHE = 'atelier-v84';
const SHELL = ['/', '/atelier.min.css?v=4', '/atelier-core.min.js?v=3', '/atelier-extra.min.js?v=3', '/index.html', '/manifest.json', '/icons/icon-192.png', '/icons/icon-512.png', '/icons/apple-touch-icon.png', '/fonts/cormorant-garamond-latin-600-normal.woff2', '/assets/prada/look-campaign.webp', '/assets/prada/nylon-jacket.webp', '/assets/prada/poplin-shirt.webp', '/assets/prada/tailored-trousers.webp', '/assets/prada/leather-loafers.webp', '/icons/icon-maskable-512.png', '/fonts/cormorant-garamond-latin-500-normal.woff2'];

self.addEventListener('install', e => {
  e.waitUntil(caches.open(CACHE).then(c => c.addAll(SHELL)));
  self.skipWaiting();
});

self.addEventListener('activate', e => {
  e.waitUntil(
    caches.keys()
      .then(keys => Promise.all(keys.filter(k => k !== CACHE).map(k => caches.delete(k))))
      .then(() => self.clients.claim())
  );
});

// Prima la rete (così dopo un aggiornamento vedi subito la versione nuova), cache come riserva offline.
self.addEventListener('fetch', e => {
  const req = e.request;
  const url = new URL(req.url);
  if (req.method !== 'GET' || url.origin !== location.origin || url.pathname.startsWith('/api/') || url.pathname.startsWith('/app/')) return;
  e.respondWith(
    fetch(req)
      .then(res => {
        if (res.ok) {
          const copy = res.clone();
          caches.open(CACHE).then(c => c.put(req, copy));
        }
        return res;
      })
      .catch(() => caches.match(req).then(hit => hit || caches.match('/index.html')))
  );
});
