interface InstallEvent extends Event {
  prompt: () => Promise<void>
  userChoice: Promise<{ outcome: 'accepted' | 'dismissed' }>
}
let request: InstallEvent | null = null
let registered = false
// A sandboxed browser can throw even when reading this property. Offline
// installation is optional; it must never prevent the diary from opening.
export const offlineWorker = (() => {
  try { return navigator.serviceWorker } catch { return undefined }
})()
export function registerOffline() {
  if (registered) return
  registered = true
  window.addEventListener('beforeinstallprompt', event => {
    event.preventDefault()
    request = event as InstallEvent
  })
  window.addEventListener('appinstalled', () => { request = null })
  if (import.meta.env.PROD && offlineWorker) {
    const register = () => offlineWorker.register('./sw.js', { scope: './' }).catch(() => {})
    if (document.readyState === 'complete') void register()
    else window.addEventListener('load', register, { once: true })
  }
}
// A registered worker alone is not proof that the browser still has all
// files. Check the local manifest and cache keys, without a network request.
export async function offlineReady() {
  try {
    const scope = new URL('./', location.href).href
    const registration = await offlineWorker?.getRegistration(scope)
    if (registration?.active?.scriptURL !== scope + 'sw.js') return false
    for (const name of await caches.keys()) {
      if (!name.startsWith('dinlipi-pages:' + scope + ':')) continue
      const cache = await caches.open(name)
      const manifest = await cache.match(scope + 'files.json', { ignoreVary: true })
      if (!manifest) continue
      const files: string[] = await manifest.json()
      const stored = new Set((await cache.keys()).map(file => file.url))
      if (files.includes('index.html') && files.every(path => stored.has(scope + path))) return true
    }
  } catch { /* Storage or workers may be disabled in a private browser. */ }
  return false
}
export async function repairOffline() {
  if (!offlineWorker || !navigator.onLine || !import.meta.env.PROD) return false
  const channel = new MessageChannel()
  let timeout = 0
  try {
    const registration = await offlineWorker.register('./sw.js', { scope: './' })
    const limit = new Promise<boolean>(resolve => { timeout = window.setTimeout(() => resolve(false), 25000) })
    const repair = async () => {
      if (!registration.active) await offlineWorker.ready
      const active = registration.active
      if (!active || active.scriptURL !== registration.scope + 'sw.js') return false
      const completed = new Promise<boolean>(resolve => { channel.port1.onmessage = e => resolve(e.data === true) })
      active.postMessage('dinlipi:repair', [channel.port2])
      return await completed && await offlineReady()
    }
    return await Promise.race([repair(), limit])
  } catch { return false }
  finally { clearTimeout(timeout); channel.port1.close() }
}
export async function installDiary(en: boolean) {
  if (!offlineWorker) return en ? 'Offline installation is unavailable here. Open Dinlipi in its own browser tab and allow site storage.' : 'এখানে অফলাইন ইনস্টল করা যাচ্ছে না। ব্রাউজারে আলাদা ট্যাবে দিনলিপি খুলে সাইটের তথ্য রাখার অনুমতি দিন।'
  if (matchMedia('(display-mode: standalone)').matches) return en ? 'Dinlipi is installed on this device.' : 'এই যন্ত্রে দিনলিপি ইনস্টল করা আছে।'
  if (request) {
    const event = request
    request = null
    await event.prompt()
    await event.userChoice
    return ''
  }
  const ready = await offlineReady()
  const info = en ? (ready ? 'The offline copy is ready. ' : 'Open Dinlipi in its own tab and let it load completely. ') : (ready ? 'অফলাইন কপি প্রস্তুত। ' : 'আলাদা ট্যাবে দিনলিপি খুলে প্রথমবার পুরোটা লোড হতে দিন। ')
  return info + (en ? 'Choose Install app or Add to Home Screen in your browser menu. On iOS, use Share → Add to Home Screen.' : 'ব্রাউজারের মেনু থেকে “Install app” বা “Add to Home Screen” বেছে নিন। আইফোনে শেয়ার মেনু থেকে “Add to Home Screen” চাপুন।')
}
