/* Build supplies a content hash and the exact list of local files. */
const prefix = 'dinlipi-pages:' + self.registration.scope + ':'
const CACHE = prefix + VERSION
const local = file => new URL(file, self.registration.scope).href
const directory = new Set(FILES.map(local))
async function fillCache(repair = false) {
    const cache = await caches.open(CACHE)
    // Store compressed bytes, not decoded pictures. Limit concurrency so a
    // first-time install never blocks the foreground clock or an editor.
    const present = new Set(repair ? (await cache.keys()).map(request => request.url) : [])
    const list = FILES.filter(file => !present.has(local(file)))
    async function save() {
      while (list.length) {
        const file = list.shift()
        // Vite gives immutable files content hashes. Reuse those resources
        // from the first navigation rather than downloading them twice.
        const policy = file.startsWith('assets/') ? 'force-cache' : 'reload'
        const request = new Request(local(file), { cache: policy, priority: 'low', mode: 'same-origin', credentials: 'same-origin' })
        const response = await fetch(request)
        if (!response.ok || response.redirected && (file !== 'index.html' || response.url !== self.registration.scope)) throw new Error('Offline resource unavailable')
        await cache.put(request, response)
      }
    }
    await Promise.all([save(),save(),save(),save()])
}
self.addEventListener('install', event => {
  event.waitUntil(fillCache().then(() => self.skipWaiting()))
})
// The installed worker owns the authoritative list, even if files.json itself
// has been evicted. The page cannot tell the worker to fetch arbitrary URLs.
self.addEventListener('message', event => {
  const reply = event.ports[0]
  if (event.data !== 'dinlipi:repair' || !reply) return
  event.waitUntil(fillCache(true).then(() => reply.postMessage(true), () => reply.postMessage(false)))
})
self.addEventListener('activate', event => {
  event.waitUntil((async () => {
    const names = await caches.keys()
    await Promise.all(names.filter(name => name.startsWith(prefix) && name !== CACHE).map(name => caches.delete(name)))
    if (names.includes('dinlipi-pages-v1')) {
      const legacy = await caches.open('dinlipi-pages-v1')
      if (await legacy.match(local('index.html'))) await caches.delete('dinlipi-pages-v1')
    }
    await self.clients.claim()
  })())
})
self.addEventListener('fetch', event => {
  const request = event.request
  const url = new URL(request.url)
  if (request.method !== 'GET' || url.origin !== self.location.origin) return
  url.search = ''
  const target = request.mode === 'navigate' ? local('index.html') : url.href
  if (!directory.has(target)) return
  event.respondWith((async () => {
    const cache = await caches.open(CACHE)
    const cached = await cache.match(target, {ignoreVary: true})
    if (cached) return cached
    const response = await fetch(target)
    if (response.ok) await cache.put(target, response.clone())
    return response
  })())
})
