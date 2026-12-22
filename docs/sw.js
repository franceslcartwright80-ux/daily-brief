const PREFIX = "franceslou-dailybrief-";
const VERSION = PREFIX + "v4";
const SHELL = ["./", "index.html", "daily.css", "daily.js", "prices.json", "privacy.html", "handout.html", "manifest.webmanifest", "icons/icon-192.png", "icons/icon-512.png", "icons/icon-maskable-512.png"];
self.addEventListener("install", e => e.waitUntil(caches.open(VERSION).then(c => c.addAll(SHELL)).then(() => self.skipWaiting())));
self.addEventListener("activate", e => e.waitUntil(caches.keys().then(keys => Promise.all(keys.filter(key => key.startsWith(PREFIX) && key !== VERSION).map(key => caches.delete(key)))).then(() => self.clients.claim())));
self.addEventListener("fetch", e => {
  const url = new URL(e.request.url);
  if (e.request.method !== "GET" || url.origin !== location.origin || !url.href.startsWith(self.registration.scope)) return;
  e.respondWith((async () => {
    const cache = await caches.open(VERSION);
    if (url.pathname.endsWith("/prices.json")) {
      try {
        const r = await fetch(e.request);
        if (r.ok) {await cache.put(e.request, r.clone());return r;}
      } catch {}
      return (await cache.match(e.request)) || Response.error();
    }
    return (await cache.match(e.request)) || (e.request.mode === "navigate" ? (await cache.match("index.html")) : null) || fetch(e.request);
  })());
});

