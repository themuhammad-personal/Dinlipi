// Captures the web app, the single source of truth, at phone size (412x915 CSS px, 2x)
// into reference/. Run by .github/workflows/reference.yml after `npx vite build`.
// Time is frozen so that the clock, the sky and the paper are reproducible; the same
// instants are used by the Compose screenshot tests.
import { chromium } from 'playwright'
import { spawn } from 'node:child_process'
import { mkdirSync, writeFileSync } from 'node:fs'

const OUT = 'reference'
mkdirSync(OUT, { recursive: true })
const server = spawn('npx', ['vite', 'preview', '--port', '4173', '--strictPort'], { stdio: 'inherit' })
const base = 'http://localhost:4173/'
for (let i = 0; i < 80; i++) {
  try { if ((await fetch(base)).ok) break } catch { /* not up yet */ }
  await new Promise(resolve => setTimeout(resolve, 500))
}

const DAY = '2025-03-14T10:30:00+06:00', NIGHT = '2025-03-14T21:15:00+06:00'
const scenes = [
  { name: 'time-day', theme: 'time', at: DAY }, { name: 'time-night', theme: 'time', at: NIGHT },
  { name: 'light', theme: 'light', at: DAY }, { name: 'dark', theme: 'dark', at: DAY },
]
const note = (id, book, extra) => ({ id, book, html: '', created: Date.parse(DAY) - 864e5, updated: Date.parse(DAY) - 36e5, ...extra })
const library = (theme, lang) => ({
  schema: 2,
  prefs: { theme, lang, zone: 'dhaka', motion: false, book: 'journal' },
  books: [
    { id: 'journal', name: 'আমার ডায়েরি', icon: 'quill', cover: 'brown', private: false, folders: [] },
    { id: 'ideas', name: 'ভাবনার খাতা', icon: 'sprig', cover: 'green', private: false, folders: [{ id: 'trips', name: 'ভ্রমণ' }] },
    { id: 'travel', name: 'ভ্রমণকথা', icon: 'peaks', cover: 'navy', private: false, folders: [] },
    { id: 'poems', name: 'গল্প ও কবিতা', icon: 'bloom', cover: 'burgundy', private: false, folders: [] },
  ],
  tags: [
    { id: 'life', name: 'দিনযাপন', color: '#844126' }, { id: 'nature', name: 'প্রকৃতি', color: '#3e5f42' },
    { id: 'trip', name: 'ভ্রমণ', color: '#364e73' }, { id: 'dream', name: 'স্বপ্ন', color: '#604266' },
  ],
  notes: [
    note('ref1', 'journal', { title: 'নদীর ধারে', day: '2025-03-13', tags: ['life', 'nature'], mood: 4, html: '<div>আজ বিকেলে নদীর ধারে অনেকক্ষণ হাঁটলাম। হালকা বাতাস ছিল, দূরে একটা পালতোলা নৌকা।</div><div>ফিরে এসে এক কাপ চা।</div>' }),
    note('ref2', 'ideas', { title: 'ভ্রমণের পরিকল্পনা', folder: 'trips', tags: ['trip'], pin: true, html: '<h2>সিলেট</h2><ul><li>চা-বাগান</li><li>জাফলং</li></ul>' }),
    note('ref3', 'poems', { title: 'বৃষ্টির দিন', star: true, html: '<div>জানালার কাচে বৃষ্টি লেখে<br>ছোট ছোট চিঠি।</div>' }),
  ],
  photos: {},
})

const browser = await chromium.launch()
const report = []
const fontReport = []
async function capture(page, name) {
  await page.waitForTimeout(700)
  await page.screenshot({ path: `${OUT}/${name}.png` })
  report.push(`- ✅ \`${name}.png\``)
  console.log('captured', name)
}
async function attempt(name, action) {
  try { await action() } catch (error) {
    report.push(`- ❌ \`${name}\`: ${String(error.message || error).split('\n')[0]}`)
    console.log('FAILED', name, error.message)
  }
}

for (const lang of ['bn', 'en']) {
  for (const scene of scenes) {
    if (lang === 'en' && scene.name !== 'time-day') continue
    const context = await browser.newContext({
      viewport: { width: 412, height: 915 }, deviceScaleFactor: 2, isMobile: true, hasTouch: true,
      timezoneId: 'Asia/Dhaka', locale: lang === 'en' ? 'en-GB' : 'bn-BD', reducedMotion: 'reduce', serviceWorkers: 'block',
    })
    const body = JSON.stringify(library(scene.theme, lang))
    await context.addInitScript(value => {
      try { if (!localStorage.getItem('dinlipi-pages-library')) localStorage.setItem('dinlipi-pages-library', value) } catch { /* ignore */ }
    }, JSON.stringify({ head: { rev: 'reference', lock: null, lang, theme: scene.theme, body }, photos: {} }))
    const page = await context.newPage()
    await page.clock.setFixedTime(new Date(scene.at))
    const tag = `${lang}-${scene.name}`
    const click = selector => page.evaluate(s => {
      const target = document.querySelector(s)
      if (!target) throw new Error('missing ' + s)
      target.click()
    }, selector)
    const home = async () => {
      await page.goto(base, { waitUntil: 'load' })
      await page.waitForSelector('.mast', { timeout: 15000 })
      await page.evaluate(() => document.fonts.ready)
    }
    await attempt(`home-${tag}`, async () => { await home(); await capture(page, `home-${tag}`) })
    await attempt(`fonts-${tag}`, async () => {
      // Which fonts Chromium really drew with. The capture machine must behave like a phone here.
      const cdp = await context.newCDPSession(page)
      await cdp.send('DOM.enable'); await cdp.send('CSS.enable')
      const { root } = await cdp.send('DOM.getDocument')
      const lines = []
      for (const selector of ['.mast-brand .mast-glyph > span', '.greeting h2', '.big-time > span', '.seconds', '.meridiem', '.dates p', '.dates p + p']) {
        const { nodeId } = await cdp.send('DOM.querySelector', { nodeId: root.nodeId, selector })
        if (!nodeId) { lines.push(`  - \`${selector}\`: not found`); continue }
        const { fonts } = await cdp.send('CSS.getPlatformFontsForNode', { nodeId })
        lines.push(`  - \`${selector}\`: ${fonts.map(f => `${f.familyName}${f.isCustomFont ? ' (web font)' : ' (system)'} x${f.glyphCount}`).join(', ') || 'no text'}`)
      }
      fontReport.push(`- ${tag}\n${lines.join('\n')}`)
    })
    await attempt(`home-scrolled-${tag}`, async () => {
      await page.evaluate(() => { const scroller = document.querySelector('.home-scroll') || document.querySelector('#view'); scroller.scrollTop = 520 })
      await capture(page, `home-scrolled-${tag}`)
    })
    await attempt(`menu-${tag}`, async () => { await home(); await click('[data-act="menu"]'); await capture(page, `menu-${tag}`) })
    for (const view of ['diary', 'search', 'stats', 'settings']) {
      await attempt(`${view}-${tag}`, async () => {
        await home()
        if (!(await page.$(`[data-act="nav"][data-v="${view}"]`))) { await click('[data-act="menu"]'); await page.waitForTimeout(400) }
        await click(`[data-act="nav"][data-v="${view}"]`)
        await capture(page, `${view}-${tag}`)
      })
    }
    await attempt(`new-${tag}`, async () => {
      await home()
      const selector = await page.evaluate(() => ['[data-act="new"]', '[data-act="quick"]', '[data-act="day"]'].find(s => document.querySelector(s)) || '')
      if (!selector) {
        const acts = await page.evaluate(() => [...new Set([...document.querySelectorAll('[data-act]')].map(e => e.dataset.act + (e.dataset.v ? ':' + e.dataset.v : '')))].join(' '))
        throw new Error('no entry action on home; available: ' + acts)
      }
      await click(selector)
      await capture(page, `new-${tag}`)
    })
    await attempt(`note-${tag}`, async () => { await home(); await click('[data-act="openNote"]'); await capture(page, `note-${tag}`) })
    await attempt(`book-${tag}`, async () => { await home(); await click('[data-act="openBook"]'); await capture(page, `book-${tag}`) })
    await context.close()
  }
}
await browser.close()
server.kill()
writeFileSync(`${OUT}/README.md`, `# Reference screenshots

The web app (\`src/\`, built with \`npx vite build\`) captured by \`tools/android/reference.mjs\`
in headless Chromium at 412x915 CSS px, device scale 2, reduced motion, Asia/Dhaka.
Frozen instants: day ${DAY}, night ${NIGHT}. File name: \`<screen>-<language>-<theme>.png\`.

Do not edit these by hand. They are regenerated by the "Reference screenshots" workflow.

${report.join('\n')}

## Fonts Chromium used on the home screen

${fontReport.join('\n')}
`)
process.exit(0)
