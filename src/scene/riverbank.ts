import { clamp, smooth, type Light } from './palette'
import { drops, glow, type Ctx, type View, type Paint } from './paint'
import type { Disc } from './sky'

const TAU = 2 * Math.PI

// The shore spans rows 590–625. Palm fronds flex above their roots while
// the ripple field starts just below the shore and gains depth downstream.
export function drawBank(c: Ctx, paint: Paint, view: View, light: Light, t: number) {
  const { left, top, w, h, sx, sy } = view
  const canvas = paint.land.canvas
  const width = w - left
  const bank = Math.round(top + 625 * sy)
  const trunk = Math.round(top + 471 * sy)
  let y = top
  // Continue the far shore underneath the clock on very wide pages, without
  // stretching the palm trees or the huts on the right of the painting.
  if (left > 0) {
    c.save()
    c.translate(left + 0.55, 0)
    c.scale(-1, 1)
    c.drawImage(canvas, 0, 0, Math.min(930, (left + 1) / sx), 1024, 0, top, left + 1, h - top)
    c.restore()
  }
  const band = Math.max(2, Math.round(5 * sy))
  const force = light.breeze
  while (y < trunk) {
    const ht = Math.min(band, trunk - y)
    const row = (y - top) / sy
    const gust = Math.sin(t * 0.84) * 2.2 + Math.sin(t * 1.94 + row * 0.021) * 1.16 + Math.sin(t * 0.41 + row * 0.043) * 1.58
    const dx = gust * force * (1 - row / 471) * sx
    c.drawImage(canvas, 996, row, 540, ht / sy, left + sx * 996 + dx, y, 540 * sx - dx, ht)
    y += ht
  }
  c.drawImage(canvas, 0, (trunk - top) / sy, 1536, (bank - trunk) / sy, left, trunk, width, bank - trunk)
  const ripple = Math.max(1, Math.round(1.7 * sy))
  const vivid = 0.76 + 0.24 * force
  const clock = t * 1.55
  for (y = bank; y < h; y += ripple) {
    const ht = Math.min(ripple, h - y)
    const row = (y - top) / sy
    const d = (row - 625) / 399
    const wave = Math.sin(row * 0.238 - clock + 2.4 * Math.sin(0.055 * row + clock * 0.41))
    const wave2 = Math.sin(row * 0.73 + clock * 1.42 + wave) * 1.67
    const distance = smooth(625, 651, row)
    const dx = (4.5 * wave + wave2 + 1.9 * Math.sin(row * 0.084 + clock * 1.1)) * vivid * distance
    const dy = (0.23 * wave2 - 0.38 * wave) * (0.61 + d) * Math.min(1, (h - y - ht) * 0.3)
    const grass = smooth(748, 1000, row)
    const wind = (Math.sin(2.1 * t + row * 0.03) * 1.27 + Math.sin(t * 1.44 + d * 2.6)) * force
    const shift = dx * (1 - grass) + wind * grass
    const inset = distance * 12
    const x1 = inset + dx * 0.76
    c.drawImage(canvas, x1, row + dy, 1536 - inset + shift - x1, ht / sy, left, y, width, ht)
  }
}

function shimmer(c: Ctx, x: number, y: number, width: number, depth: number, count: number, t: number, power: number, lamp: boolean, cool = 0) {
  if (power < 0.01) return
  c.save()
  const color = lamp ? '255,161,56' : `${255 - 46 * cool},${173 + 65 * cool},${38 + 217 * cool}`
  const reflected = lamp ? color : `${255 - 46 * cool},${204 + 34 * cool},${58 + 197 * cool}`
  const gleam = `rgb(255,${250 + cool * 3},${209 + cool * 19})`
  glow(c, x, y + depth * 0.19, width * 2.25, depth * 0.94, color, power * (0.53 - 0.19 * cool))
  glow(c, x, y + depth * 0.26, width * 0.69, depth * 0.92, reflected, power * (lamp ? 0.48 : 0.68 - 0.2 * cool))
  for (let i = 0; i < count; i++) {
    const { u, v, a, b } = drops[i]
    const p = (i + a) / count
    const size = (0.17 + 0.97 * p) * width
    const wave = Math.sin(p * 65 + t + a * 2) + 0.46 * Math.cos(p * 104 - t * 1.28)
    const shine = 0.54 + 0.46 * Math.sin(v * 64 + t * (1.23 + a * 0.82))
    const px = x + size * (wave * 0.27 + (u - 0.5) * (0.66 + a * 1.64))
    const py = y + p * depth + depth / 160 * Math.cos(t * 1.92 + 22 * v)
    const rad = width * (0.06 + 0.48 * b) * (0.6 + p * 0.81)
    c.globalAlpha = clamp(power * (0.23 + shine * 0.76) * (1 - smooth(0.44, 1.04, p)))
    c.fillStyle = i % 3 === 0 ? `rgb(${color})` : gleam
    c.beginPath()
    c.ellipse(px, py, rad, (0.44 + v * 1.52) * depth / (lamp ? 177 : 344), (b - 0.5) * 0.083, 0, TAU)
    c.fill()
  }
  c.restore()
}

export interface Ripple { x: number; y: number; start: number }

function drawRipple(c: Ctx, view: View, ripple: Ripple, t: number) {
  const { x, y, start } = ripple
  const depth = (y - view.horizon) / (view.h - view.horizon)
  for (let i = 0; i < 4; i++) {
    const age = (t - start - 0.165 * i) / 1.95
    if (age <= 0 || age > 1) continue
    const r = (70 + 98 * depth) * view.sx * age ** 0.67
    c.globalAlpha = (1 - age) * (0.81 - i * 0.1)
    c.lineWidth = view.sy * (2.15 - age)
    for (let side = 0; side < 2; side++) {
      c.strokeStyle = side ? '#fff6d7' : '#2540549a'
      c.beginPath()
      c.ellipse(x + r * 0.1, y - side * 1.8 * view.sy, r, r * (0.074 + 0.073 * depth), 0, i * 3.8, i * 3.8 + 5.7)
      c.stroke()
    }
  }
}

export function drawWater(c: Ctx, view: View, light: Light, disc: Disc, t: number, ripples: Ripple[]) {
  const { w, h, left, top, sx, sy, horizon } = view
  const { strength, moon, x, r } = disc
  const sunPower = strength * (moon ? 0.78 : 1.21 - light.day * 0.74)
  c.save()
  c.beginPath()
  c.moveTo(0, horizon + 5 * sy); c.lineTo(left + sx * 955, horizon + sy * 2)
  c.lineTo(left + sx * 982, top + 616 * sy); c.lineTo(w, top + 627 * sy)
  c.lineTo(left + 1480 * sx, top + 777 * sy); c.lineTo(left + 1200 * sx, top + 949 * sy)
  c.lineTo(left + 873 * sx, h); c.lineTo(0, h); c.closePath(); c.clip()
  shimmer(c, x, horizon + 3 * sy, r * 1.29, h - horizon, 164, t, sunPower, false, moon ? 1 : smooth(0.56, 0.96, light.day))
  const lamps = (light.night + light.dusk + light.gold * 0.45) * (1 - light.cloud * 0.68)
  if (lamps > 0.01) {
    for (const [wx, length, width, brightness] of [[1243, 213, 15, 1], [1309, 126, 7, 0.61], [1367, 154, 11, 0.87], [1262, 122, 6, 0.6]]) {
      shimmer(c, left + wx * sx, top + sy * 623, width * sx, length * sy, 65, t + wx, lamps * brightness, true)
    }
  }
  c.fillStyle = moon ? '#c1d7ff' : '#fff7cc'
  for (let i = 0; i < 175; ++i) {
    const { u, v, a, b } = drops[210 + i]
    const pulse = Math.cos(u * 52 + t * (1.56 + a))
    const depth = 0.01 + v * 0.98
    const px = u * w + Math.sin(t * 0.78 + b * 20) * sx * 8
    const py = horizon + (h - horizon) * depth + sy * 1.3 * pulse
    c.globalAlpha = (moon ? 0.36 : 0.56) * (1 - light.cloud * 0.75) * (0.51 + pulse * 0.49) * (0.55 + b * 0.45)
    c.beginPath(); c.ellipse(px, py, (3 + 19 * a) * (0.58 + depth) * sx, sy * (0.47 + b), 0, 0, TAU); c.fill()
  }
  for (const ripple of ripples) drawRipple(c, view, ripple, t)
  c.restore()
}

export function drawWeather(c: Ctx, view: View, light: Light, t: number) {
  const { w, h, left, top, sx, sy, unit } = view
  c.save()
  const night = light.night + light.dusk * 0.6
  if (night > 0.08 && light.cloud < 0.86) {
    for (let i = 0; i < 39; ++i) {
      const { u, v, a, b } = drops[70 + i]
      const x = left + sx * (1122 + 422 * u + Math.sin(t * 0.61 + i) * 20)
      const y = top + sy * ((i % 2 ? 870 : 465) + 130 * v + Math.cos(t * 0.44 + b * 5) * 10)
      const pulse = Math.max(0, Math.sin(t * (0.67 + a * 0.82) + i * 8.1))
      const r = (0.67 + a * 1.05) * sx
      c.globalAlpha = night * (1 - light.cloud) * pulse
      glow(c, x, y, r * 7, r * 7, '255,201,79', 0.51)
      c.fillStyle = '#ffed96'
      c.beginPath(); c.arc(x, y, r, 0, TAU); c.fill()
    }
  }
  const rain = light.rainfall
  if (rain > 0.01) {
    c.lineCap = 'round'
    c.strokeStyle = '#e5f5ff'
    const count = Math.min(drops.length, Math.round(w * h / 2300 + 140))
    for (let k = 0; k < 3; k++) {
      c.beginPath()
      for (let i = k; i < count; i += 3) {
        const { u, v, a, b } = drops[i]
        const y = ((v + t * (0.72 + a * 0.38 + k * 0.22)) % 1) * (h + 44) - 22
        const x = ((u * (w + 0.29 * h) - y * 0.17 + w) % (w + 0.22 * h)) - h * 0.12
        const length = (9 + b * 14 + k * 4) * Math.max(unit, 0.72)
        c.moveTo(x, y); c.lineTo(x - length * 0.17, y + length)
      }
      c.lineWidth = (0.87 + 0.44 * k) * Math.max(unit, 0.76)
      c.globalAlpha = (0.26 + k * 0.072) * rain
      c.stroke()
    }
    for (let i = 0; i < 104; i++) {
      const { u, v, a, b } = drops[i + 130]
      const x = w * u, y = top + sy * (641 + v * 329)
      if (x > left + 1275 * sx && v > 0.63) continue
      const phase = (a + t * (1.21 + b * 0.6)) % 1
      c.globalAlpha = rain * (1 - phase) * 0.68
      c.lineWidth = sy * (0.85 + a)
      c.beginPath()
      c.ellipse(x, y, sx * (2 + phase * 16), sy * (0.6 + phase * 2.16), 0, 0, TAU)
      c.stroke()
    }
  }
  c.restore()
}
