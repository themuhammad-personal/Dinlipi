import { clamp, smooth, type Light } from './palette'
import { drops, glow, type Ctx, type View, type Paint } from './paint'

const TAU = Math.PI * 2
const flock = [[0,0,1],[-40,25,0.78],[55,-18,0.69],[85,10,0.62],[-84,6,0.51],[11,41,0.52]]

function birds(c: Ctx, view: View, light: Light, t: number) {
  const { w, h } = view
  const opacity = (1 - Math.max(light.night, light.rainfall)) * (1 - light.fog * 0.55)
  if (opacity < 0.03) return
  c.save()
  c.fillStyle = '#282324'
  const factor = Math.min(w / 1100, h / 475)
  for (let group = 0; group < 2; group++) {
    const p = (t * 0.014 + (group ? 0.71 : 0.21)) % 1
    const size = group ? 0.63 : 1
    const x = (0.28 + p * 0.53) * w
    const y = h * (0.275 + Math.cos(p * 5.9 + group) * 0.047 + group * 0.102)
    for (let i = 0; i < flock.length - group * 2; i++) {
      const [dx, dy, scale] = flock[i]
      const bx = x + factor * (dx + Math.sin(t * 0.8 + 4 * i) * 7)
      const by = y + factor * (dy + Math.sin(t * 1.45 + i) * 5)
      const k = factor * scale * size
      const wing = 4.9 + (2.3 + 3.35 * Math.sin(t * 1.3 + i)) * Math.sin(t * (10.2 + i * 0.52) + i * 9)
      c.globalAlpha = opacity * (group ? 0.59 : 0.9) * smooth(0, 0.13, p) * smooth(1, 0.81, p)
      c.beginPath()
      c.moveTo(bx - 11 * k, by - (wing + 1) * k)
      c.quadraticCurveTo(bx - 4.8 * k, by - wing * k, bx, by - k)
      c.quadraticCurveTo(bx + 4 * k, by - wing * k, bx + 10.5 * k, by - wing * k)
      c.quadraticCurveTo(bx + 4 * k, by - 0.47 * wing * k, bx + 1.1 * k, by + 1.3 * k)
      c.lineTo(bx + 2.6 * k, by + 1.9 * k)
      c.lineTo(bx - 1.5 * k, by + 1.45 * k)
      c.quadraticCurveTo(bx - 5 * k, by - wing * 0.62 * k, bx - 11 * k, by - (wing + 1) * k)
      c.fill()
    }
  }
  c.restore()
}

function stars(c: Ctx, view: View, light: Light, t: number) {
  const alpha = (light.night + light.dusk * 0.39) * (1 - light.cloud)
  if (alpha < 0.02) return
  c.save()
  c.fillStyle = '#fffdde'
  for (let i = 0; i < 126; i++) {
    const { u, v, a, b } = drops[i]
    const x = u * view.w, y = v * view.horizon * 0.82
    c.globalAlpha = alpha * (0.57 + Math.sin(t * (0.45 + b) + 85 * a) * 0.4)
    const r = (0.39 + b * 1.07) * Math.max(0.85, view.unit)
    c.beginPath(); c.arc(x, y, r, 0, TAU); c.fill()
    if (b > 0.91) glow(c, x, y, r * 5, r * 5, '196,232,255', 0.45)
  }
  c.restore()
}

export interface Disc { x: number; r: number; moon: boolean; strength: number }

export function drawSky(c: Ctx, paint: Paint, view: View, light: Light, t: number): Disc {
  const { w, h, horizon } = view
  const skyTop = -Math.round(Math.max(0, w * 0.211 - horizon))
  const skyHeight = Math.ceil(horizon + view.sy * 10) - skyTop
  const skyWidth = Math.max(w * 1.14, skyHeight * 2.1)
  const offset = Math.sin(t * 0.024) * w * 0.062
  const skyX = (w - skyWidth) / 2 + offset
  c.drawImage(paint.sky.canvas, skyX, skyTop, skyWidth, skyHeight)
  stars(c, view, light, t)
  const lunar = light.altitude < 0
  const phase = lunar ? light.moon : light.sun
  const elevation = lunar ? light.moonHeight : Math.sin(Math.PI * phase)
  // Project east to west across the open sky. The painted banks mask the
  // lower rim and the water catches the light at the same longitude.
  const east = 0.412 + 0.1 * smooth(770, 380, view.cssWidth)
  const west = 0.684
  const travel = phase * 0.75 + smooth(0, 1, phase) * 0.25
  const x = w * (east + (west - east) * travel + 0.027 * elevation)
  const r = Math.min(w * 0.048, h * 0.091) * (lunar ? 1 - 0.11 * elevation : 1.07 - 0.29 * elevation)
  const highPoint = h * (lunar ? 0.19 : 0.168)
  const lowPoint = horizon + r * 0.56
  const y = lowPoint + (highPoint - lowPoint) * elevation ** 0.78
  const fade = clamp(1 - light.cloud * 1.22) * (1 - 0.75 * light.fog)
  const strength = fade * smooth(0, 0.028, elevation) * (lunar ? smooth(0, 0.7, light.dusk + light.night) : 1)
  c.save()
  c.globalAlpha = strength
  if (lunar) {
    const low = smooth(0.33, 0, elevation)
    glow(c, x, y, r * 3.8, r * 3.8, `${172 + low * 83},${211 - low * 21},${249 - low * 127}`, 0.41)
    glow(c, x + r * 0.32, y + r * 0.3, r * 1.47, r * 1.47, '255,242,197', 0.46)
    c.translate(x, y)
    c.rotate((phase - 0.5) * 1.3)
    c.drawImage(paint.art.moon, -r, -r, r * 2, r * 2)
    glow(c, 0, 0, r * 1.5, r * 1.5, '255,155,58', 0.46 * low)
  } else {
    const low = smooth(0.61, 0.14, elevation)
    const orange = light.gold * (0.46 + low * 0.54) + light.dusk * 0.74 + light.dawn * (0.21 + low * 0.67)
    glow(c, x, y, r * 4.7, r * 2.1, '255,123,42', 0.5 * low)
    glow(c, x, y, r * 5.8, r * 4.2, '255,218,92', 0.14 + 0.31 * low)
    glow(c, x, y, r * 2.25, r * 2.25, '255,158,33', orange * 0.82)
    glow(c, x, y, r * 2.8, r * 2.8, '255,253,208', 0.63 - 0.53 * orange)
    glow(c, x, y, r * 1.42, r * 1.42, '255,255,214', 0.72 - 0.56 * orange)
    c.fillStyle = '#fffde8'
    c.beginPath(); c.arc(x, y, r * 0.961, 0, TAU); c.fill()
    if (light.dawn > 0) {
      c.globalAlpha = strength * light.dawn * (0.61 + 0.31 * low)
      c.drawImage(paint.art.golden, x - r, y - r, r * 2, r * 2)
    }
    if (orange > 0) {
      c.globalAlpha = strength * orange
      c.drawImage(paint.art.orange, x - r, y - r, r * 2, r * 2)
    }
    // Warm the lower limb through the morning haze without losing the paper grain.
    if (low * light.dawn > 0.01) {
      const rim = c.createLinearGradient(x, y - r, x, y + r)
      rim.addColorStop(0, '#ffc678')
      rim.addColorStop(1, '#ed3f12')
      c.globalAlpha = strength * light.dawn * low * 0.67
      c.globalCompositeOperation = 'multiply'
      c.fillStyle = rim
      c.fill()
      c.globalCompositeOperation = 'source-over'
    }
    if (low > 0.02) {
      c.globalAlpha = strength * low * 0.21
      c.drawImage(paint.fog.canvas, x - r * (2.1 + Math.sin(t * 0.12)), y, r * 5.35, r * 0.69)
    }
  }
  c.restore()
  birds(c, view, light, t)
  return { x, r, moon: lunar, strength }
}

export function drawMist(c: Ctx, paint: Paint, view: View, light: Light, t: number) {
  const { w, h, horizon, left, top, sx, sy } = view
  const fog = light.fog
  const color = light.night > 0.53 ? '71,94,127' : '247,243,226'
  c.save()
  if (fog > 0.01) {
    c.fillStyle = `rgba(${color},${fog * 0.31})`
    c.fillRect(0, 0, w, h)
    glow(c, w * 0.59, horizon - 0.06 * h, w * 0.91, h * 0.42, color, fog * 0.67)
  }
  const mist = fog * 0.62 + light.dawn * 0.209
  if (mist > 0.012) {
    for (let i = 0; i < 10; ++i) {
      const { u, a, b } = drops[23 + i]
      const x = ((u + t * (0.002 + a * 0.0018)) % 1.7 - 0.85) * w
      const y = horizon - (a - 0.32) * h * (0.16 * fog + 0.06)
      const hh = (0.15 + b * 0.24) * h
      c.globalAlpha = mist * (0.44 + b * 0.4)
      c.drawImage(paint.fog.canvas, x, y - hh / 2, w * (0.51 + a * 0.53), hh)
    }
  }
  // Several soft puffs rise from the kitchens on the far bank.
  for (let i = 0; i < 6; i++) {
    const p = (t / 18 + i / 6) % 1
    const size = 46 + 100 * p
    const x = left + sx * (1384 - 51 * p * light.breeze + 9 * Math.sin(t * 0.27 + p * 4))
    c.globalAlpha = Math.sin(Math.PI * p) * (light.night ? 0.076 : 0.164)
    c.drawImage(paint.fog.canvas, x - sx * size * 0.5, top + sy * (481 - 95 * p - size * 0.52), sx * size, sy * size * 0.86)
  }
  c.restore()
}
