// Captures the web app, the single source of truth, at phone size (412x915 CSS px, 2x)
// into reference/. Run by .github/workflows/reference.yml after `npx vite build`.
// Time is frozen so that the clock, the sky and the paper are reproducible; the same
// instants are used by the Compose screenshot tests.
import { chromium } from 'playwright'
import { spawn } from 'node:child_process'
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs'
import sharp from 'sharp'
import { DAY, NIGHT, library } from './seed.mjs'
import { sceneReferences } from './scene-reference.mjs'

const OUT = 'reference'
mkdirSync(OUT, { recursive: true })
const server = spawn('npx', ['vite', 'preview', '--port', '4173', '--strictPort'], { stdio: 'inherit' })
const base = 'http://localhost:4173/'
for (let i = 0; i < 80; i++) {
  try { if ((await fetch(base)).ok) break } catch { /* not up yet */ }
  await new Promise(resolve => setTimeout(resolve, 500))
}

const scenes = [
  { name: 'time-day', theme: 'time', at: DAY }, { name: 'time-night', theme: 'time', at: NIGHT },
  { name: 'light', theme: 'light', at: DAY }, { name: 'dark', theme: 'dark', at: DAY },
]
// Headless Chromium rounds every letter to whole pixels by default; Chrome on a phone does not.
const browser = await chromium.launch({ args: ['--font-render-hinting=none'] })
const report = []
const fontReport = []
mkdirSync('/tmp/reference-png', { recursive: true })
// Exact PNGs go to the workflow artifact; the repository keeps small WebP files.
async function save(name, png) {
  writeFileSync(`/tmp/reference-png/${name}.png`, png)
  await sharp(png).webp({ quality: 95, effort: 6 }).toFile(`${OUT}/${name}.webp`)
  report.push(`- ✅ \`${name}.webp\``)
  console.log('captured', name)
}
async function attempt(name, action) {
  try { await action() } catch (error) {
    report.push(`- ❌ \`${name}\`: ${String(error.message || error).split('\n')[0]}`)
    console.log('FAILED', name, error.message)
  }
}

// Each flow starts from a fresh home page: names of data-act (with :data-v), or a function.
const edit = ['openNote', 'mode:edit'], menu = ['openNote', 'editMenu'], group = id => ['menu', 'nav:settings', 'settingsGroup:' + id]
const flows = {
  menu: ['menu'], diary: ['menu', 'nav:diary'], search: ['nav:search'], stats: ['menu', 'nav:stats'], settings: ['menu', 'nav:settings'], note: ['openNote'], book: ['openBook'],
  'book-folders': ['openBook:ideas'], all: ['collection:all'], trash: ['collection:trash'], capsules: ['collection:capsules'],
  tiles: ['collection:all', 'layout', 'setLayout:tiles'], timeline: ['collection:all', 'layout', 'setLayout:timeline'], selection: ['collection:all', 'selectMode', 'openNote'],
  edit, focus: [...edit, 'mode:focus'], find: ['openNote', 'findPage'],
  'settings-appearance': group('appearance'), 'settings-clock': group('clock'), 'settings-privacy': group('privacy'), 'settings-backup': group('backup'), 'settings-experience': group('experience'), 'settings-guide': group('guide'),
  hidden: ['menu', 'panic'],
  'sheet-new': ['openBook', 'new'], 'sheet-book': ['bookForm'], 'sheet-book-menu': ['openBook', 'bookMenu'], 'sheet-collections': ['collection:all', 'collectionMenu'], 'sheet-sort': ['collection:all', 'sort'], 'sheet-layout': ['collection:all', 'layout'],
  'sheet-letter': ['collection:capsules', 'letter'], 'sheet-tags': ['nav:search', 'tags'], 'sheet-tag': ['nav:search', 'tags', 'tagForm:life'], 'sheet-filters': ['nav:search', 'filters'], 'sheet-diary': ['menu', 'nav:diary', 'diaryOptions'],
  'sheet-date': ['menu', 'nav:diary', 'jumpMonth', page => page.evaluate(() => document.querySelector('#modal .date-control input').click())],
  'sheet-pick': [...group('appearance'), page => page.evaluate(() => document.querySelector('[data-pref=theme]').click())],
  'sheet-mood': [...edit, 'mood'], 'sheet-page': menu, 'sheet-paper': [...menu, 'noteAction:style'], 'sheet-meta': [...menu, 'noteAction:meta'], 'sheet-move': [...menu, 'noteAction:move'], 'sheet-export': [...menu, 'noteAction:export'],
  'sheet-tools': [...edit, 'formats'], 'sheet-pen': [...edit, 'format:color'], 'sheet-link': [...edit, 'format:link'], 'sheet-photo': [...edit, 'format:image'], 'sheet-deco': [...edit, 'deco', 'decoTab:pick', 'decoAdd:banyan'], 'sheet-deco-pick': [...edit, 'deco', 'decoTab:pick'],
  'sheet-pin': [...group('privacy'), 'security'], 'sheet-backup': [...group('backup'), 'backup'],
}
const plain = new Set(['menu', 'diary', 'search', 'stats', 'settings', 'note', 'book'])
const nightly = new Set(['edit', 'all', 'tiles', 'sheet-new', 'sheet-book', 'sheet-filters', 'sheet-tools', 'sheet-page', 'settings-appearance', 'hidden'])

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
    const click = act => page.evaluate(act => {
      const [name, value] = act.split(/:(.*)/s)
      const target = [...document.querySelectorAll(`[data-act="${name}"]`)].find(e => value === undefined || e.dataset.v === value)
      if (!target) throw new Error('missing ' + act)
      target.click()
    }, act)
    const home = async () => {
      if (page.url().startsWith('http')) await page.evaluate(() => localStorage.clear()) // Every flow starts from the same library.
      await page.goto(base, { waitUntil: 'load' })
      await page.waitForSelector('.mast', { timeout: 15000 })
      await page.evaluate(() => document.fonts.ready)
      await page.waitForSelector('.landscape.painted', { timeout: 15000 })
    }
    const capture = async name => { await page.waitForTimeout(500); await save(name, await page.screenshot()) }
    await attempt(`home-${tag}`, async () => { await home(); await capture(`home-${tag}`) })
    if (tag === 'bn-time-day') await attempt('scene', () => sceneReferences(page, save))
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
      await home()
      await page.evaluate(() => { document.querySelector('.home-scroll').scrollTop = 520 })
      await capture(`home-scrolled-${tag}`)
    })
    for (const [name, steps] of Object.entries(flows)) {
      if (!plain.has(name) && !(tag === 'bn-time-day' || (tag === 'bn-dark' && nightly.has(name)))) continue
      await attempt(`${name}-${tag}`, async () => {
        await home()
        for (const step of steps) { if (typeof step === 'string') await click(step); else await step(page); await page.waitForTimeout(380) }
        await capture(`${name}-${tag}`)
      })
    }
    await context.close()
  }
}
// The home page at other hours, for the paper and the light around the river.
for (const { name, iso } of JSON.parse(readFileSync('tools/android/scene-cases.json', 'utf8')).filter(c => ['dawn', 'gold', 'dusk', 'rain', 'mist'].includes(c.name))) {
  const context = await browser.newContext({ viewport: { width: 412, height: 915 }, deviceScaleFactor: 2, isMobile: true, hasTouch: true, timezoneId: 'Asia/Dhaka', locale: 'bn-BD', reducedMotion: 'reduce', serviceWorkers: 'block' })
  await context.addInitScript(value => { try { localStorage.setItem('dinlipi-pages-library', value) } catch { /* ignore */ } }, JSON.stringify({ head: { rev: 'reference', lock: null, lang: 'bn', theme: 'time', body: JSON.stringify(library('time', 'bn')) }, photos: {} }))
  const page = await context.newPage()
  await page.clock.setFixedTime(new Date(iso))
  await attempt(`home-bn-${name}`, async () => { await page.goto(base, { waitUntil: 'load' }); await page.waitForSelector('.landscape.painted', { timeout: 15000 }); await page.waitForTimeout(500); await save(`home-bn-${name}`, await page.screenshot()) })
  await context.close()
}
await browser.close()
server.kill()
writeFileSync(`${OUT}/README.md`, `# Reference screenshots

The web app (\`src/\`, built with \`npx vite build\`) captured by \`tools/android/reference.mjs\`
in headless Chromium at 412x915 CSS px, device scale 2, reduced motion, Asia/Dhaka.
Frozen instants: day ${DAY}, night ${NIGHT}. File name: \`<screen>-<language>-<theme>.webp\`.
\`scene-*.webp\` is the live river alone, drawn by the web app's own \`src/scene\` modules at the
instants and animation times of \`tools/android/scene-cases.json\`.

Do not edit these by hand. They are regenerated by the "Reference screenshots" workflow.

${report.join('\n')}

## Fonts Chromium used on the home screen

${fontReport.join('\n')}
`)
process.exit(0)
