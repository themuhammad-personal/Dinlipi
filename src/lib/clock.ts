import SunCalc from 'suncalc'

export type Weather = 'clear' | 'fair' | 'cloudy' | 'rain' | 'mist'
export type Preferences = {
  zone: 'local' | 'dhaka'
  twentyFour: boolean
  bengali: boolean
  seconds: boolean
  hijriDate: boolean
  hijriAdjust: number
  motion: boolean
  sound: boolean
  reduce: boolean
  lang: 'bn' | 'en'
  theme: 'time' | 'light' | 'dark' | 'auto'
}

export const clockDefaults = () => ({
  zone: 'local' as const, twentyFour: false, seconds: true, bengali: true,
  hijriDate: true, hijriAdjust: 0, motion: !matchMedia('(prefers-reduced-motion: reduce)').matches, sound: false,
})
export const numbers = (s: string | number) => String(s).replace(/\d/g, d => '০১২৩৪৫৬৭৮৯'[+d])
export const pad = (n: number) => String(n).padStart(2, '0')
const weekdays = ['রবিবার', 'সোমবার', 'মঙ্গলবার', 'বুধবার', 'বৃহস্পতিবার', 'শুক্রবার', 'শনিবার']
const months = ['জানুয়ারি', 'ফেব্রুয়ারি', 'মার্চ', 'এপ্রিল', 'মে', 'জুন', 'জুলাই', 'আগস্ট', 'সেপ্টেম্বর', 'অক্টোবর', 'নভেম্বর', 'ডিসেম্বর']
const english = new Intl.DateTimeFormat('en-GB', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric', timeZone: 'UTC' })

export function writtenDate(date: Date, en: boolean) {
  if (en) return english.format(date)
  return `${weekdays[date.getUTCDay()]}, ${numbers(date.getUTCDate())} ${months[date.getUTCMonth()]} ${numbers(date.getUTCFullYear())}`
}
const HOUR = 3600000, DAY = 24 * HOUR

// Ask the calendar only for numbers. Some locale packs abbreviate two different
// months to the same name, or silently substitute the Gregorian calendar.
const lunarMonths = [
  ['মহররম', 'সফর', 'রবিউল আউয়াল', 'রবিউস সানি', 'জমাদিউল আউয়াল', 'জমাদিউস সানি', 'রজব', 'শাবান', 'রমজান', 'শাওয়াল', 'জিলকদ', 'জিলহজ'],
  ['Muharram', 'Safar', 'Rabi al-Awwal', 'Rabi al-Thani', 'Jumada al-Awwal', 'Jumada al-Thani', 'Rajab', 'Sha’ban', 'Ramadan', 'Shawwal', 'Dhul Qa’dah', 'Dhul Hijjah'],
]
const lunar = (() => {
  try {
    const format = new Intl.DateTimeFormat('en-GB', {
      calendar: 'islamic-umalqura', numberingSystem: 'latn', timeZone: 'UTC', day: 'numeric', month: 'numeric', year: 'numeric',
    })
    if (format.resolvedOptions().calendar === 'islamic-umalqura' && typeof format.formatToParts === 'function') return format
  } catch { /* A few offline WebViews have no Umm al-Qura data. */ }
})()
function lunarParts(stamp: number) {
  if (lunar) {
    const { day, month, year } = Object.fromEntries(lunar.formatToParts(stamp).map(part => [part.type, Number(part.value)]))
    if (month >= 1 && month <= 12 && day >= 1 && day <= 30 && year) return { day, month, year }
  }
  // Tabular Hijri fallback: the civil epoch and the 30-year leap-day cycle.
  const days = (stamp - Date.UTC(622, 6, 19)) / DAY
  const year = Math.floor((30 * days + 10646) / 10631)
  const elapsed = days - 354 * (year - 1) - Math.floor((3 + 11 * year) / 30)
  const month = Math.min(12, 1 + Math.floor(elapsed / 29.5))
  return { day: elapsed - Math.ceil((month - 1) * 29.5) + 1, month, year }
}
// Both the live clock and a diary page already represent wall time in UTC.
// Apply the local sighting adjustment to the calendar day, not the instant.
export function hijriDate(date: Date, en: boolean, adjust = 0) {
  const { day, month, year } = lunarParts((Math.floor(+date / DAY) + adjust) * DAY)
  return en ? `${day} ${lunarMonths[1][month - 1]} ${year} AH`
    : `${numbers(day)} ${lunarMonths[0][month - 1]} ${numbers(year)} হিজরি`
}

// Use UTC accessors on wall time so that Dhaka works independently of host DST.
export function dateAt(time: number, zone: Preferences['zone']) {
  const offset = zone === 'dhaka' ? 360 : -new Date(time).getTimezoneOffset()
  return new Date(time + offset * 60000)
}
export const currentDay = (zone: Preferences['zone'], now = Date.now()) => dateAt(now, zone).toISOString().slice(0, 10)

// This is Nodibela's virtual village, not the coordinates of the visitor.
function villageDay(midnight: number) {
  const origin = midnight - 6 * HOUR
  const sun = (day: number) => SunCalc.getTimes(new Date(origin + day * DAY + 12 * HOUR), 23.8, 90.4)
  const { sunrise, sunset } = sun(0)
  return { midnight, rise: +sunrise, set: +sunset, previousSet: +sun(-1).sunset, nextRise: +sun(1).sunrise }
}
let almanac: ReturnType<typeof villageDay> | undefined
export function solarTime(date: Date) {
  const wall = date.getTime(), midnight = Math.floor(wall / DAY) * DAY
  if (midnight !== almanac?.midnight) almanac = villageDay(midnight)
  const { rise, set, previousSet, nextRise } = almanac
  const instant = wall - 6 * HOUR
  const solar = instant < rise ? 6 - 12 * (rise - instant) / (rise - previousSet)
    : instant > set ? 18 + 12 * (instant - set) / (nextRise - set)
      : 6 + 12 * (instant - rise) / (set - rise)
  const skyHour = (solar + 24) % 24
  // A painted crescent completes its arc over each seasonal night.
  const moon = ((skyHour + 6) % 24) / 12
  return { skyHour, moon: moon <= 1 ? moon : -1 }
}

// Choose from seasonal, reproducible weather windows. No network, GPS, or
// time-of-day overrides. The last few minutes of a window mix into the next.
export function forecast(date: Date) {
  const period = date.getTime() / (HOUR * 1.5)
  function scene(i: number): Weather {
    const stamp = new Date(i * HOUR * 1.5)
    const m = stamp.getUTCMonth(), h = stamp.getUTCHours()
    const monsoon = m >= 4 && m <= 8
    let n = Math.imul(i ^ (i >>> 16), 0x7feb352d)
    n = Math.imul(n ^ (n >>> 15), 0x846ca68b)
    const key = ((n ^ n >>> 16) >>> 0) % 100
    if ((m === 11 || m < 2) && h >= 4 && h <= 7 && key < 26) return 'mist'
    if (key < (monsoon ? 23 : 3)) return 'rain'
    if (key < (monsoon ? 46 : 12)) return 'cloudy'
    return key < 62 ? 'fair' : 'clear'
  }
  const i = Math.floor(period)
  return { now: scene(i), next: scene(i + 1), fraction: period - i }
}

export function greeting(hour: number, en: boolean) {
  if (hour < 5 || hour >= 20) return en ? 'Good night' : 'শুভ রাত'
  if (hour < 12) return en ? 'Good morning' : 'শুভ সকাল'
  if (hour < 15) return en ? 'Good afternoon' : 'শুভ দুপুর'
  if (hour < 18) return en ? 'Good afternoon' : 'শুভ বিকেল'
  return en ? 'Good evening' : 'শুভ সন্ধ্যা'
}
