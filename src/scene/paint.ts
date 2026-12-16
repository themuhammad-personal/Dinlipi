import { clamp, tones, type Light } from './palette'

export type Ctx = CanvasRenderingContext2D
export type Pictures = Record<string, HTMLImageElement>
export function buffer(w: number, h: number): Ctx {
  const canvas = document.createElement('canvas')
  canvas.width = w
  canvas.height = h
  return canvas.getContext('2d')!
}

const assets = new Map<string, Promise<HTMLImageElement>>()
function lampStrength(light: Light) {
  return clamp(light.night + .53 * light.dusk + .24 * light.gold + .24 * light.rainfall)
}
export function needed(light: Light) {
  const names: string[] = tones.filter(n => light[n] > 0)
  if (light.cloud > 0) names.push('rain')
  const layers = names.flatMap(n => [n, n + '-sky'])
  const lamps = lampStrength(light)
  if (lamps < 1) layers.push('boat', 'oar')
  if (lamps > 0) layers.push('boat-night', 'oar-night')
  if (light.altitude < 0) layers.push('moon')
  else {
    if (light.dawn > 0) layers.push('golden')
    if (light.dawn + light.dusk + light.gold > 0) layers.push('orange')
  }
  layers.push('mist')
  return layers
}
// Decode only the active plates. The service worker stores the rest as bytes.
export async function paintings(names: string[]) {
  const pictures = await Promise.all(names.map(async name => {
    let promise = assets.get(name)
    if (!promise) {
      const image = new Image()
      image.fetchPriority = 'high'
      image.src = `./scene/${name}.avif`
      promise = image.decode().then(() => image).catch(error => {
        assets.delete(name)
        throw error
      })
      assets.set(name, promise)
    }
    return [name, await promise] as const
  }))
  for (const key of assets.keys()) if (!names.includes(key)) assets.delete(key)
  return Object.fromEntries(pictures) as Pictures
}

export class Paint {
  sky = buffer(1200, 468)
  land = buffer(1536, 1024)
  boat = buffer(1024, 312)
  oar = buffer(270, 305)
  fog = buffer(512, 210)
  private key = ''
  art: Pictures = {}

  replace(images: Pictures) {
    this.key = ''
    this.art = images
  }
  update(light: Light) {
    const key = [...tones.map(t => light[t]), light.cloud, light.rainfall].map(v => Math.round(v * 250)).join(':')
    if (key === this.key) return
    this.key = key
    const dark = light.night + 0.53 * light.dusk
    const lamps = lampStrength(light)
    const skyCloud = light.cloud
    const landCloud = skyCloud * (0.96 - dark * 0.76)
    for (const ctx of [this.sky, this.land, this.boat, this.oar, this.fog]) {
      ctx.clearRect(0, 0, ctx.canvas.width, ctx.canvas.height)
      ctx.globalCompositeOperation = 'lighter'
    }
    const add = (ctx: Ctx, name: string, strength: number) => {
      if (strength <= 0 || !this.art[name]) return
      ctx.globalAlpha = clamp(strength)
      ctx.drawImage(this.art[name], 0, 0, ctx.canvas.width, ctx.canvas.height)
    }
    for (const tone of tones) {
      add(this.sky, tone + '-sky', (1 - skyCloud) * light[tone])
      add(this.land, tone, (1 - landCloud) * light[tone])
    }
    const wet = skyCloud * dark * .79
    add(this.sky, 'rain-sky', skyCloud - wet)
    if (wet > 0) {
      this.sky.globalAlpha = wet
      this.sky.fillStyle = '#031331'
      this.sky.fillRect(0, 0, 1200, 468)
    }
    add(this.land, 'rain', landCloud)
    add(this.boat, 'boat', 1 - lamps)
    add(this.boat, 'boat-night', lamps)
    add(this.oar, 'oar', 1 - lamps)
    add(this.oar, 'oar-night', lamps)
    add(this.fog, 'mist', 1)
    this.fog.globalCompositeOperation = 'source-atop'
    this.fog.fillStyle = `rgba(46,72,111,${dark * .78})`
    this.fog.fillRect(0, 0, 512, 210)
    if (light.rainfall > 0) {
      this.land.globalCompositeOperation = 'source-atop'
      this.land.globalAlpha = light.rainfall * .13
      this.land.fillStyle = '#27394e'
      this.land.fillRect(0, 0, 1536, 1024)
    }
  }
}

export interface View {
  w: number; h: number; left: number; top: number; sx: number; sy: number;
  cssWidth: number; horizon: number; unit: number
}
export function layout(w: number, h: number, cssWidth: number): View {
  const top = Math.round(h * .012)
  const width = Math.min(w, Math.round(h * 2.22))
  const sx = width / 1536, sy = (h - top) / 1024
  return { w, h, left: w - width, top, sx, sy, cssWidth, horizon: top + sy * 591, unit: Math.min(w / 1270, h / 670) }
}
export function glow(c: Ctx, x: number, y: number, rx: number, ry: number, color: string, strength: number) {
  if (strength <= 0.002) return
  c.save()
  c.translate(x, y)
  c.scale(rx, ry)
  const g = c.createRadialGradient(0, 0, 0, 0, 0, 1)
  g.addColorStop(0, `rgba(${color},${clamp(strength)})`)
  g.addColorStop(.34, `rgba(${color},${clamp(strength * .51)})`)
  g.addColorStop(1, `rgba(${color},0)`)
  c.fillStyle = g
  c.fillRect(-1, -1, 2, 2)
  c.restore()
}
let seed = 79821
function random() {
  seed = (seed * 16807) % 2147483647
  return (seed - 1) / 2147483646
}
export const drops = Array.from({ length: 820 }, () => ({ u: random(), v: random(), a: random(), b: random(), c: random() }))
