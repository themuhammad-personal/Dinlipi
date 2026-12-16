import { clamp, smooth, type Light, type SceneInput } from './palette'
import { buffer, glow, type Ctx, type Paint, type View } from './paint'

// Follow the bend out past the far bank and return through the foreground.
// Both ends of a trip meet the same landing at rest, including across loops.
export class Voyage {
  private hull = buffer(1024, 312)
  private rower = new Path2D('M94 0H302V159L280 164V234L195 231L115 216L94 182Z')
  reach = 0
  bend = 0
  aboard = 0
  lean = 0

  update({ motion }: SceneInput, t: number, dt: number) {
    const leg = (t * 0.32 + 50.4 + 0.9 * Math.sin(t * 0.062)) % 76
    const progress = clamp(leg / 72)
    const out = Math.sin(progress * Math.PI) ** 2
    const near = Math.sin(progress * Math.PI * 2) ** 2 * (progress < 0.5 ? 0.49 : 1)
    const crew = 1 - smooth(72, 73.5, leg) * smooth(76, 74.5, leg)
    const ease = !motion || t <= dt ? 1 : 1 - Math.exp(-3 * dt)
    this.reach += (out - this.reach) * ease
    this.bend += (near - this.bend) * ease
    this.aboard += (crew - this.aboard) * ease
    this.lean = 0.067 * Math.sin(t * 1.14 - 0.48) * this.aboard
    return this
  }

  // Restore the hidden gunwale from the opposite end of the same painting.
  // The boatman leans into each stroke, and steps off when the boat is tied up.
  compose(boat: HTMLCanvasElement) {
    const b = this.hull
    b.clearRect(0, 0, 1024, 312)
    b.drawImage(boat, 0, 0)
    b.clearRect(96, 0, 205, 205)
    b.save()
    b.beginPath()
    b.moveTo(96, 202); b.lineTo(301, 210); b.lineTo(301, 245); b.lineTo(96, 245); b.clip()
    b.translate(301, 10)
    b.scale(-1, 1)
    b.drawImage(boat, 746, 0, 183, 237, 0, 0, 205, 237)
    b.restore()
    if (this.aboard > 0.01) {
      b.save()
      b.globalAlpha = this.aboard
      b.transform(1, 0, this.lean, 1, -220 * this.lean, 0)
      b.clip(this.rower)
      b.drawImage(boat, 0, 0)
      b.restore()
    }
    return b.canvas
  }
}

function wake(c: Ctx, x: number, y: number, w: number, h: number, t: number, dark: boolean) {
  c.save()
  for (let i = 0; i < 4; ++i) {
    const progress = (t * 0.37 + i / 4) % 1
    c.globalAlpha = (1 - progress) * 0.84
    const rx = w * (0.46 + progress * 0.28)
    const ry = h * (0.19 + progress)
    const angle = i * 1.73
    c.beginPath()
    c.strokeStyle = dark ? '#abc9ec' : '#fff9da'
    c.lineWidth = 3.6
    c.ellipse(x, y, rx, ry, 0, angle, angle + 4.81)
    c.stroke()
    c.beginPath()
    c.lineWidth = 3.1
    c.ellipse(x, y + 4, rx * 1.06, ry, 0, angle - 2.7, angle + 0.7)
    c.strokeStyle = dark ? '#00182f' : '#584b3e'
    c.stroke()
  }
  c.restore()
}

export function drawBoat(c: Ctx, paint: Paint, view: View, light: Light, t: number, trip: Voyage) {
  const { w, h, left, top, sx, sy } = view
  const { reach, bend, aboard } = trip
  const close = Math.min(w * 0.293, h * 0.766)
  const dock = Math.min(229 * sx, close * 0.57)
  const distant = close * 0.358
  const width = dock + (distant - dock) * reach + (close - (dock + distant) / 2) * bend
  const scale = width / 1536
  const landing = left + 1210 * sx - dock * 0.44
  const channel = w * (0.446 + smooth(800, 370, view.cssWidth) * 0.085 + 0.023 * Math.sin(t * 0.056))
  const heave = Math.sin(t * 1.89 + 0.4) * 6.8 + Math.sin(t * 2.71) * 1.7
  const x = landing + (channel - landing) * reach
  const y = top + (646 - 18 * reach + 184 * bend) * sy + (heave + 6 * Math.sin(t * 0.32)) * scale
  const roll = (Math.sin(t * 1.55) * 0.009 + Math.sin(t * 1.11 + 2.71) * 0.005) * (0.37 + aboard * 0.63) - 0.008
  const dark = light.night + light.dusk * 0.66
  const lit = dark + 0.23 * light.gold + 0.16 * light.rainfall
  // The mooring post is fixed at the foot of the steps, not to the moving boat.
  const post = left + 1239 * sx, bank = top + 618 * sy
  c.save()
  c.fillStyle = dark > 0.55 ? '#141923' : '#533f2b'
  c.fillRect(post, bank - 19 * sy, 4.2 * sx, 21 * sy)
  c.fillStyle = dark > 0.55 ? '#754a2a' : '#bc9257'
  c.fillRect(post, bank - 19 * sy, 1.25 * sx, 18 * sy)
  if (aboard < 0.99 && reach + bend < 0.06) {
    c.globalAlpha = (1 - aboard) * smooth(0.06, 0.01, reach + bend)
    c.strokeStyle = dark > 0.55 ? '#b49362' : '#66452a'
    c.lineWidth = 1.45 * sx
    c.beginPath()
    c.moveTo(post + 4 * sx, bank - 14 * sy)
    c.quadraticCurveTo(post - 13 * sx, bank + 13 * sy, x + width * 0.44, y - width * 0.119)
    c.stroke()
  }
  c.restore()
  c.save()
  c.translate(x, y)
  c.scale(scale, scale)
  glow(c, -4, 0, 770, 54, '5,22,27', 0.58)
  glow(c, 0, 8, 624, 32, '16,15,12', 0.74)
  wake(c, -4, -5, 1130, 18 + 39 * aboard, t, dark > 0.55)
  const hull = trip.compose(paint.boat.canvas)
  // The broken reflection follows the hull rather than the camera. Each
  // strip moves at a different speed and fades with distance from the boat.
  c.save()
  c.rotate(-roll)
  c.scale(1, -1)
  for (let i = 0; i < 61; i++) {
    const d = i / 61
    const f = Math.sin(i * 1.38 - t * 2.49) + Math.sin(0.51 * i + 1.87 * t) * 0.9
    const glint = Math.cos(i * 3.41 + 0.46 * t)
    const j = (1 + f * 0.62 + glint * 0.65) * (0.45 + d)
    const row = Math.max(2, 284 - i * 4.62 + 7.8 * Math.sin(f * 1.6 + i * 0.11))
    c.globalAlpha = (0.65 - 0.54 * d) * (0.84 + glint * 0.32)
    c.drawImage(hull, 0, row, 1024, 5, -768 + 30 * j - 32, -5.4 * i - 5, 1536 - j * 13, 6.5)
  }
  c.restore()
  if (lit > 0.05) {
    glow(c, -149, 87, 82, 156, '255,161,55', lit * 0.74)
    c.fillStyle = '#ffd26d'
    for (let i = 0; i < 23; i++) {
      c.globalAlpha = lit * (0.29 + 0.23 * Math.sin(t * 2 + 1.48 * i))
      c.fillRect(-174 + Math.sin(t + i * 3.44) * 23, 23 + 8 * i, 18 + 28 * (1 + Math.sin(i * 4.16)), 3.6)
    }
    c.globalAlpha = 1
  }
  c.rotate(roll)
  c.globalAlpha = 1 - 0.2 * reach * (1 - bend)
  c.drawImage(hull, 0, 0, 1024, 286, -768, -428, 1536, 429)
  c.globalAlpha = 1
  if (lit > 0.04) {
    const flicker = 0.89 + 0.089 * Math.sin(t * 4.86) + 0.04 * Math.sin(t * 8.1)
    glow(c, -149, -195, 115, 136, '255,160,38', lit * flicker * 0.34)
    glow(c, -149, -195, 24, 34, '255,237,148', lit * flicker)
  }
  // Pivot the paddle at the wrist. Its submerged length varies with the stroke.
  if (aboard < 0.01) { c.restore(); return }
  const wrist = -445 - 64 * trip.lean
  const phase = t * 1.14
  const swing = 0.16 * Math.sin(phase) - 0.038
  const entry = 246 + 15 * Math.cos(phase)
  const length = entry / (Math.cos(swing) - 0.71 * Math.sin(swing))
  const hit = wrist - (0.71 * Math.cos(swing) + Math.sin(swing)) * length
  if (aboard > 0.5) wake(c, hit, -156 + entry, 218, 28, t * 1.37, dark > 0.55)
  c.globalAlpha = aboard
  c.translate(wrist, -156)
  c.rotate(swing)
  c.drawImage(paint.oar.canvas, 0, 0, 270, length * 305 / 406, -323, 0, 360, length)
  c.restore()
}
