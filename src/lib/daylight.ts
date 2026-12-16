import { clockDefaults, forecast, dateAt, solarTime, type Preferences } from './clock'
import { clamp, lightFor, smooth, tones, type Light } from '../scene/palette'
import { Ambience } from './ambience'
export { dateAt, numbers, pad, currentDay, writtenDate, hijriDate, clockDefaults, greeting } from './clock'

type RGB = [number, number, number]
const parse = (hex: string): RGB => [parseInt(hex.slice(0, 2), 16), parseInt(hex.slice(2, 4), 16), parseInt(hex.slice(4), 16)]
const color = (a: RGB) => '#' + a.map(n => Math.round(clamp(n, 0, 255)).toString(16).padStart(2, '0')).join('')
const mix = (a: RGB, b: RGB, p: number) => a.map((v, i) => v + (b[i] - v) * p) as RGB
const white = parse('ffffff'), black = parse('000000')
function luma(a: RGB) {
  const [r, g, b] = a.map(v => v / 255 <= .04045 ? v / 3294.6 : ((v / 255 + .055) / 1.055) ** 2.4)
  return r * .2126 + g * .7152 + b * .0722
}
function contrast(a: RGB, b: RGB) {
  const x = luma(a), y = luma(b)
  return (Math.max(x, y) + .05) / (Math.min(x, y) + .05)
}

// Near the middle of twilight a naive crossfade would turn both paper and ink
// grey. Keep the paper continuous and constrain each ink to the perceptually
// stronger side of the surface. Reduce decorative contrast in that interval.
function surface(basis: RGB) {
  const paper = parse(color(basis).slice(1))
  const dark = luma(paper) < 0.179
  const deepest = dark ? white : black
  const headroom = smooth(4.6, 10.5, contrast(paper, deepest))
  const ground = (light: string, night: string, fraction: number) => mix(paper, parse(dark ? night : light), fraction * headroom)
  const ink = (light: string, night: string, floor = 6.9) => {
    const preferred = parse(dark ? night : light)
    const target = Math.min(contrast(paper, deepest), floor)
    if (contrast(paper, preferred) >= target) return color(preferred)
    let low = 0, high = 1
    for (let i = 0; i < 10; i++) {
      const p = (low + high) / 2
      if (contrast(paper, mix(preferred, deepest, p)) < target) low = p
      else high = p
    }
    return color(mix(preferred, deepest, high))
  }
  return { paper, dark, headroom, ink, ground }
}

function illuminate(light: Light, theme: Preferences['theme']) {
  const root = document.documentElement
  const manualDark = theme === 'dark' || (theme === 'auto' && media.matches)
  const timed = theme === 'time'
  const pigment = (...stops: string[]) => tones.reduce((sum, tone, i) => {
    const stop = parse(stops[i])
    return sum.map((v, j) => v + stop[j] * light[tone]) as RGB
  }, [0, 0, 0] as RGB)
  // All these layers use exactly the same five paint weights as the sky.
  const depth = light.night + .74 * light.dusk
  const shade = timed ? depth : Number(manualDark)
  const cloud = light.cloud * .23
  const sky = surface(mix(pigment('0a1b37','423957','fff0cf','fff9e9','ffe5bb'), mix(parse('dce7e5'), parse('25354d'), depth), cloud))
  const paperTone = pigment('0e203c','494564','f9ead7','fcf6e9','fae7c8')
  const base = timed ? mix(paperTone, mix(parse('d9e6e6'), parse('112945'), depth), cloud) : parse(manualDark ? '0e203c' : 'fcf4e3')
  const { paper, dark, ink, ground, headroom } = surface(base)
  const warmth = timed ? light.gold * .92 + light.dawn * .57 + light.dusk * .32 : .13 * (1 - shade)
  const desk = (timed ? .96 + light.altitude * .06 - light.cloud * .08 : 1) - shade * .08
  const windowLight = timed ? (1 - depth) * (light.sun - .5) + .5 - .32 * depth : .16
  const primary = dark ? mix(parse('ffddac'), parse('c6e4ff'), shade) : mix(parse('833d24'), parse('713122'), warmth)
  const tone = dark ? '185 215 251' : '80 46 20'
  // The printed panorama follows the river, except when a fixed paper theme
  // was explicitly selected. Blend the pigments, not the whole drawing.
  const overcast = timed ? light.cloud : 0
  const atmosphere = (night: string, dusk: string, dawn: string, day: string, gold: string) => {
    const dry = timed ? pigment(night, dusk, dawn, day, gold) : parse(manualDark ? night : day)
    return color(mix(dry, mix(parse('9fb7c1'), parse('1b324e'), shade), overcast * .54))
  }
  const pair = (day: string, night: string) => color(mix(parse(day), parse(night), shade))
  const vars: Record<string, string | number> = {
    paper: color(paper), sheet: color(ground('fffcf6','1b3656',.58)), bar: color(ground('e4d4be','081736',.42)),
    soft: color(ground('c5a782','81addb',dark ? .20 : .33)), wash: color(ground('cfb484','7899c8',.18)),
    ink: ink('302016','f1f7ff',10), sub: ink('553c2e','d4e6fb',7.6), dim: ink('705342','b8cee6',6.8),
    umber: ink('783219','ffb690',8), ochre: ink('7a5514','fcd486',8), forest: ink('2d523c','a5e6b5',8),
    azure: ink('1d4d5e','97dff4',8), violet: ink('483a6b','d7bcff',8), rose: ink('7d2c42','ffb1c5',8),
    accent: ink('833c22','b2ddff'), accent2: ink('5c2916','e6f3ff'), gold: ink('82501d','ffdd9b'),
    red: ink('8b2623','ffa094'), green: ink('375837','b8d5a5'), heat: ink('954926','dd9662',4.8),
    btn: color(primary), btn2: color(mix(primary, dark ? white : black,.135)),
    'button-ink': dark ? '#081e3b' : '#fffbf0', 'on-accent': dark ? '#071831' : '#fffcf7',
    line: `rgb(${tone} / ${.09 + headroom * .115})`, rule: `rgb(${tone} / ${.158 * headroom})`,
    shadow: `rgb(${dark ? '0 6 22' : '22 11 4'} / ${.19 + shade * .36})`, 'edge-gold': `rgb(${tone} / ${.18 + headroom * .15})`,
    'sky-paper': color(sky.paper), 'sky-ink': sky.ink('30231c','f7faff',10),
    'sky-accent': sky.ink('82391e','ffe5b6',7.8), 'sky-detail': sky.ink('50372d','dbeaff',7.7),
    'sky-gain': 1 - sky.headroom,
    shade, warmth, grain: headroom,
    'sky-top': atmosphere('0d2041','373554','ffc89f','84c9ed','f5ad74'),
    'sky-middle': atmosphere('234876','6d5881','ffd6ae','b0dded','ffbc70'),
    'sky-low': atmosphere('7288b2','e49783','ffdfb0','fff3d0','ffcb81'),
    'mist': atmosphere('9cbfe6','fcc6a2','fff0cf','fff9e7','ffe599'),
    'water': atmosphere('254f80','7d6579','d5bba5','a6d9df','d59861'),
    'deep-water': atmosphere('112c52','3b4662','97b6c5','66a8b5','aa7058'),
    'mountain': atmosphere('25395d','674c6d','858a9a','639ab3','93615e'),
    'shine': pair('fffde2','e2f7ff'), branch: pair('503023','0b162c'),
    'leaf-deep': pair('134741','071932'), 'leaf-mid': pair('448062','1e4670'),
    'young-leaf': pair('94b44f','386690'), tree: pair('25584e','0b2241'),
    reed: pair('a4bc5a','4e82a1'), straw: pair('f5d584','6784ad'),
    'sail-rim': pair('ffdd92','a5cce2'), 'sail-mid': pair('de6b30','457099'), 'sail-shadow': pair('924322','0e2440'),
    'bud-tip': pair('ff6c8b','92c6ff'), 'bud-mid': pair('fff7e0','eff8ff'), 'bud-base': pair('c93c68','91a7e3'),
    'nightlight': shade, 'daylight': 1 - shade, 'disc': 1 - overcast * .94,
    'starlight': shade * (1 - overcast), 'cloud-light': .64 - .48 * shade + .17 * overcast,
    'drizzle': timed ? light.rainfall * .41 : 0,
    'desk-light': desk, 'desk-warm': `${6 + 18 * warmth}%`, 'book-light': (1.055 - shade * .028 - overcast * .03),
    'sunward': `${(12 + windowLight * 72).toFixed(2)}%`,
    'shadow-offset': `${(timed ? (0.5 - light.sun) * (1 - depth) * 12 : 4).toFixed(1)}px`,
    'shadow-softness': `${Math.round(11 + 10 * (timed ? 1 - light.day : shade))}px`,
    'art-filter': `sepia(${(warmth * .1).toFixed(3)}) brightness(${(1.02 + shade * .09).toFixed(3)}) saturate(${(1.12 - shade * .07).toFixed(3)})`,
    'ink-edge': color(ground('efd4a0','364261',.37)), 'old-edge': color(ground('d8b679','414058',.45)),
  }
  for (const [key, value] of Object.entries(vars)) {
    const v = typeof value === 'number' ? value.toFixed(4) : value
    if (root.style.getPropertyValue('--' + key) !== v) root.style.setProperty('--' + key, v)
  }
  const scheme = dark ? 'dark' : 'light'
  if (root.dataset.theme !== scheme) root.dataset.theme = scheme
  if (root.dataset.appearance !== theme) root.dataset.appearance = theme
  const meta = document.querySelector<HTMLMetaElement>('meta[name="theme-color"]')
  if (meta) meta.content = color(paper)
}

const media = matchMedia('(prefers-color-scheme: dark)')
const reduced = matchMedia('(prefers-reduced-motion: reduce)')
let prefs: Preferences = { ...clockDefaults(), theme: 'time', reduce: false, lang: 'bn' }
function measure(now: number) {
  const date = dateAt(now, prefs.zone)
  const { skyHour, moon } = solarTime(date)
  const weather = forecast(date)
  const light = lightFor(skyHour, moon, weather)
  return { date, skyHour, light, weather: weather.fraction > .955 ? weather.next : weather.now, prefs: { ...prefs, reduce: prefs.reduce || reduced.matches } }
}
let moment = measure(Date.now())
let lastSurface = -1, timer = 0
let unlocked = false, soundError = () => {}
let audio: Ambience | undefined
let environment = ''
const updates = new Set<() => void>()
export const getMoment = () => moment
export function subscribe(callback: () => void) {
  updates.add(callback)
  // The first visible second must not wait for the background paper timer.
  if (updates.size === 1) tick()
  return () => { updates.delete(callback) }
}
function soundscape() {
  if (!prefs.sound || !unlocked || document.hidden) {
    audio?.stop()
    audio = undefined
    environment = ''
    return
  }
  const night = moment.skyHour < 5.75 || moment.skyHour > 18.25
  const key = `${moment.weather}:${night}`
  if (audio) {
    if (key !== environment) audio.setEnvironment(moment.weather, night)
    environment = key
    return
  }
  if (navigator.userActivation && !navigator.userActivation.hasBeenActive) return
  const fail = () => {
    audio?.stop()
    audio = undefined
    prefs.sound = false
    soundError()
  }
  try {
    const player = new Ambience()
    audio = player
    environment = key
    void player.play(moment.weather, night).catch(() => { if (audio === player) fail() })
  } catch { fail() }
}
function tick(force = false) {
  window.clearTimeout(timer)
  const now = Date.now()
  moment = measure(now)
  const surfaceTick = Math.floor(now / 10000)
  if (force || surfaceTick !== lastSurface) {
    illuminate(moment.light, prefs.theme)
    lastSurface = surfaceTick
  }
  soundscape()
  if (document.hidden) return
  for (const callback of updates) callback()
  const step = updates.size ? 1000 : 10000
  timer = window.setTimeout(tick, step - now % step + 2)
}
export function alignClock(value: Preferences, awake: boolean, report: () => void) {
  const { theme, zone, bengali, twentyFour, seconds, motion, reduce, lang, hijriDate, hijriAdjust, sound } = value
  prefs = { theme, zone, bengali, twentyFour, seconds, motion, reduce, lang, hijriDate, hijriAdjust, sound }
  unlocked = awake
  soundError = report
  tick(true)
}
const refresh = () => tick(true)
media.addEventListener('change', refresh)
reduced.addEventListener('change', refresh)
document.addEventListener('visibilitychange', refresh)
window.addEventListener('pageshow', refresh)
window.addEventListener('focus', refresh)
for (const key of ['pointerdown', 'keydown']) {
  document.addEventListener(key, () => { if (!audio && prefs.sound) soundscape() }, { passive: true })
}
illuminate(moment.light, prefs.theme)
