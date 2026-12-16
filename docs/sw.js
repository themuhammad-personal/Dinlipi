const VERSION='076b0475fdccb68a', FILES=["assets/bh-shamim-hostolipi-21-G4GQesPi.woff2","assets/cormorant-garamond-18-9k2iwsYa.woff2","assets/cormorant-garamond-19-okW6fFy-.woff2","assets/figtree-latin-wght-normal-D_ZTVpCC.woff2","assets/fn-kothakoli-24-BptwvHRX.woff2","assets/hadi-25-B3OgTWhK.woff2","assets/hadi-matra-26-D8qvbYhc.woff2","assets/hadi-rounded-27-BhK2rYfu.woff2","assets/hind-siliguri-4-z3fieSwK.woff2","assets/hind-siliguri-5-CXRZlHy2.woff2","assets/hind-siliguri-8-j5zt5IhG.woff2","assets/hind-siliguri-9-C2vmlahZ.woff2","assets/index-CUkg-zEb.css","assets/index-pu649N9Y.js","assets/li-alinur-saikat-28-Dhknsezw.woff2","assets/li-fazlay-munnisha-22-BLVhUcWh.woff2","assets/li-fazlay-munnisha-matra-23-D5l7it7Q.woff2","assets/noto-serif-bengali-17-D-DvOkGY.woff2","assets/react-C-5IVu-5.js","assets/tiro-bangla-0-DOT5fShN.woff2","assets/tiro-bangla-1-D9y5O4vo.woff2","assets/tiro-bangla-2-CpuoxERZ.woff2","assets/tiro-bangla-3-DcwpP4Dk.woff2","favicon.svg","icon-192.png","icon-512.png","index.html","manifest.webmanifest","marks/family.svg","marks/festival.svg","marks/food.svg","marks/ideas.svg","marks/journal.svg","marks/mood.svg","marks/nature.svg","marks/study.svg","marks/travel.svg","marks/work.svg","materials/desk.avif","materials/fibre.webp","materials/ink.webp","materials/leather.avif","paints/alpona.svg","paints/corner.avif","paints/fauna.svg","paints/flower.svg","paints/kalka.svg","paints/nature.svg","paints/object.avif","paints/ribbon.avif","paints/river.svg","paints/season.svg","paints/strip.avif","paints/village.svg","scene/boat-night.avif","scene/boat.avif","scene/dawn-sky.avif","scene/dawn.avif","scene/day-sky.avif","scene/day.avif","scene/dusk-sky.avif","scene/dusk.avif","scene/gold-sky.avif","scene/gold.avif","scene/golden.avif","scene/mist.avif","scene/moon.avif","scene/night-sky.avif","scene/night.avif","scene/oar-night.avif","scene/oar.avif","scene/orange.avif","scene/rain-sky.avif","scene/rain.avif","files.json","sw.js"];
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
