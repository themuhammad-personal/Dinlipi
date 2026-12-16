import { useEffect, useRef } from 'react'
import type { SceneInput } from './palette'
import { Paint, paintings, needed, layout } from './paint'
import { drawSky, drawMist } from './sky'
import { drawBank, drawWater, drawWeather, type Ripple } from './riverbank'
import { drawBoat, Voyage } from './boat'

// The original layered Nodibela canvas, now a single landscape in the diary.
// The frame loop never runs off-screen or in a background tab.
export function River(input: SceneInput) {
  const canvas = useRef<HTMLCanvasElement>(null)
  const state = useRef(input)
  const update = useRef<() => void>(() => {})
  useEffect(() => { state.current = input; update.current() }, [input])

  useEffect(() => {
    const element = canvas.current!
    const ctx = element.getContext('2d', { alpha: false })
    if (!ctx) return
    const paint = new Paint(), voyage = new Voyage()
    let view = layout(1, 1, 1)
    let frame = 0, elapsed = 0, last = 0, request = '', loaded = ''
    let visible = true, alive = true, dirty = true, retry = 0
    const ripples: Ripple[] = []
    const render = (ms: number) => {
      frame = 0
      if (!visible || document.hidden || !alive || !loaded || loaded !== request) return
      const config = state.current
      if (config.motion) frame = requestAnimationFrame(render)
      if (!dirty && ms >= last && ms - last < 1000 / 32) return
      const dt = Math.max(0, Math.min(.09, (ms - last) / 1000))
      last = ms
      if (config.motion) elapsed += dt
      else ripples.length = 0
      while (ripples.length && elapsed - ripples[0].start > 2.45) ripples.shift()
      if (element.width !== view.w) element.width = view.w
      if (element.height !== view.h) element.height = view.h
      dirty = false
      const light = config.light
      paint.update(light)
      const disc = drawSky(ctx, paint, view, light, elapsed)
      drawBank(ctx, paint, view, light, elapsed)
      drawWater(ctx, view, light, disc, elapsed, ripples)
      drawMist(ctx, paint, view, light, elapsed)
      drawBoat(ctx, paint, view, light, elapsed, voyage.update(config, elapsed, dt))
      drawWeather(ctx, view, light, elapsed)
      if (!element.classList.contains('painted')) element.classList.add('painted')
    }
    const wake = () => {
      if (!visible || document.hidden || !alive) return
      const names = needed(state.current.light), id = names.join('|')
      if (request !== id) {
        request = id
        void paintings(names).then(images => {
          if (!alive || id !== request) return
          paint.replace(images)
          loaded = id
          dirty = true
          wake()
        }).catch(() => {
          if (alive && request === id) retry = window.setTimeout(() => { request = ''; wake() }, 8000)
        })
      } else if (!frame && loaded === id) frame = requestAnimationFrame(render)
    }
    const resize = () => {
      const { clientWidth: w, clientHeight: h } = element
      if (!w || !h) return
      const dpi = Math.min(Math.max(1.15, window.devicePixelRatio || 1), 2, Math.sqrt(1080000 / (w * h)))
      view = layout(Math.round(w * dpi), Math.round(h * dpi), w)
      ripples.length = 0
      dirty = true
      wake()
    }
    const touchWater = (event: PointerEvent) => {
      if (!state.current.motion || event.button !== 0) return
      const x = event.offsetX * view.w / element.clientWidth
      const y = event.offsetY * view.h / element.clientHeight
      if (y < view.horizon) return
      if (ripples.length === 8) ripples.shift()
      ripples.push({ x, y, start: elapsed })
    }
    const observer = new ResizeObserver(resize)
    const visibility = new IntersectionObserver(([entry]) => { visible = entry.isIntersecting; wake() })
    observer.observe(element)
    visibility.observe(element)
    document.addEventListener('visibilitychange', wake)
    element.addEventListener('pointerdown', touchWater)
    update.current = wake
    resize()
    return () => {
      alive = false
      update.current = () => {}
      observer.disconnect()
      visibility.disconnect()
      document.removeEventListener('visibilitychange', wake)
      element.removeEventListener('pointerdown', touchWater)
      clearTimeout(retry)
      cancelAnimationFrame(frame)
    }
  }, [])
  return <canvas ref={canvas} className="landscape" role="img" aria-label={input.en ? 'A watercolor river in Bengal with swaying palm trees and a boat' : 'জলরঙে আঁকা বাংলার গ্রাম, নারকেলগাছ আর নদীতে ভেসে চলা ছইওয়ালা নৌকা'} />
}
