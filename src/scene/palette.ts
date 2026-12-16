import type { forecast, Weather } from '../lib/clock'

export const tones = ['night', 'dusk', 'dawn', 'day', 'gold'] as const
export type Tone = typeof tones[number]
export type Light = Record<Tone, number> & {
  sun: number, moon: number, moonHeight: number, altitude: number,
  cloud: number, fog: number, rainfall: number, breeze: number,
}
export interface SceneInput {
  light: Light
  motion: boolean
  en: boolean
}

const cycle: [number, Tone][] = [
  [0, 'night'], [4.8, 'night'], [5.46, 'dusk'], [6.09, 'dawn'], [7.55, 'dawn'],
  [10.22, 'day'], [13.8, 'day'], [16.68, 'gold'], [17.92, 'gold'],
  [18.52, 'dusk'], [19.35, 'night'], [24, 'night'],
]
const sky = {
  clear:  { cloud: 0,    fog: 0,    rainfall: 0, breeze: 0.74 },
  fair:   { cloud: 0.06, fog: 0,    rainfall: 0, breeze: 1.06 },
  cloudy: { cloud: 0.68, fog: 0.11, rainfall: 0, breeze: 1.65 },
  rain:   { cloud: 1,    fog: 0.23, rainfall: 1, breeze: 2.4 },
  mist:   { cloud: 0.32, fog: 1,    rainfall: 0, breeze: 0.4 },
} satisfies Record<Weather, object>

export const clamp = (v: number, min = 0, max = 1) => Math.max(min, Math.min(max, v))
export const smooth = (a: number, b: number, v: number) => {
  const p = clamp((v - a) / (b - a))
  return p * p * (3 - 2 * p)
}

export function lightFor(hour: number, moon: number, skyState: ReturnType<typeof forecast>): Light {
  const i = cycle.findIndex(([start]) => start > hour)
  const [a, from] = cycle[i - 1], [b, to] = cycle[i]
  const ratio = smooth(a, b, hour)
  const result: Light = {
    night: 0, dusk: 0, dawn: 0, day: 0, gold: 0,
    sun: clamp((hour - 6) / 12), moon: clamp(moon),
    moonHeight: moon < 0 ? 0 : Math.sin(moon * Math.PI),
    altitude: Math.sin((hour - 6) * Math.PI / 12), ...sky[skyState.now],
  }
  result[from] += 1 - ratio
  result[to] += ratio
  const blend = smooth(0.91, 1, skyState.fraction)
  for (const k of ['cloud', 'fog', 'breeze', 'rainfall'] as const) {
    result[k] += (sky[skyState.next][k] - result[k]) * blend
  }
  return result
}
