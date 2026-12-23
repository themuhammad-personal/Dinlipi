// The live river of the home page, drawn by the web app's own src/scene modules at fixed
// instants and fixed animation times. The Android port draws the same cases in SceneTest,
// so the two can be compared pixel by pixel. Used by reference.mjs.
import { build } from 'esbuild'
import { readFileSync } from 'node:fs'

const harness = `
import { Paint, paintings, needed, layout, buffer } from './src/scene/paint'
import { drawSky, drawMist } from './src/scene/sky'
import { drawBank, drawWater, drawWeather } from './src/scene/riverbank'
import { drawBoat, Voyage } from './src/scene/boat'
import { lightFor } from './src/scene/palette'
import { solarTime, forecast } from './src/lib/clock'
globalThis.drawScene = async ({ iso, t, ripple }, w, h, dpi) => {
  const wall = new Date(Date.parse(iso) + 6 * 3600000), { skyHour, moon } = solarTime(wall)
  const light = lightFor(skyHour, moon, forecast(wall)), paint = new Paint(), voyage = new Voyage()
  paint.replace(await paintings(needed(light)))
  const view = layout(Math.round(w * dpi), Math.round(h * dpi), w)
  const c = document.createElement('canvas').getContext('2d', { alpha: false })
  c.canvas.width = view.w; c.canvas.height = view.h
  paint.update(light)
  const disc = drawSky(c, paint, view, light, t)
  drawBank(c, paint, view, light, t)
  drawWater(c, view, light, disc, t, ripple ? [{ x: view.w * .3, y: view.h * .82, start: t - .9 }, { x: view.w * .55, y: view.h * .7, start: t - 1.5 }] : [])
  drawMist(c, paint, view, light, t)
  drawBoat(c, paint, view, light, t, voyage.update({ motion: true }, t, 1e9))
  drawWeather(c, view, light, t)
  return c.canvas.toDataURL('image/png')
}
globalThis.drawEdge = async (svg, w, h) => {
  const image = new Image(); image.src = svg; await image.decode()
  const c = buffer(w, h); c.drawImage(image, 0, 0, w, h)
  return c.canvas.toDataURL('image/png')
}
`
export async function sceneReferences(page, save) {
  const { outputFiles } = await build({ stdin: { contents: harness, resolveDir: process.cwd(), loader: 'ts' }, bundle: true, format: 'iife', write: false, logLevel: 'error' })
  await page.addScriptTag({ content: outputFiles[0].text })
  const png = url => Buffer.from(url.split(',')[1], 'base64')
  for (const item of JSON.parse(readFileSync('tools/android/scene-cases.json', 'utf8'))) await save('scene-' + item.name, png(await page.evaluate(c => drawScene(c, 412, 222, 2), item)))
  await save('scene-wide', png(await page.evaluate(c => drawScene(c, 860, 310, 1.8), { iso: '2025-03-14T04:30:00Z', t: 3.3 })))
  // .hero::before: the torn lower edge is an SVG mask with feTurbulence.
  const mask = readFileSync('src/scene/clock.css', 'utf8').match(/mask:url\("(data:image\/svg\+xml,[^"]+)"\)/)[1]
  const sized = mask.replace("viewBox='0 0 1080 48'", "width='2160' height='96' viewBox='0 0 1080 48'")
  await save('hero-edge', png(await page.evaluate(([svg]) => drawEdge(svg, 2160, 96), [sized])))
}
