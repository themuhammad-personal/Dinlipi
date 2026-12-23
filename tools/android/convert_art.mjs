// Cuts the page-art plates and the emblem sheets into one file per drawing.
// SVG plates are rasterised with librsvg; AVIF plates are cut without resampling.
// Usage: npm i --no-save sharp && node tools/android/convert_art.mjs
import sharp from 'sharp'
import { mkdirSync, readFileSync, rmSync } from 'node:fs'
const OUT = 'android/app/src/main/assets'
const source = readFileSync('src/dinlipi/gallery.ts', 'utf8')
const literal = name => { const at = source.indexOf(name); const from = source.indexOf('= [', at) + 2; return new Function('return ' + source.slice(from, source.indexOf('\n]', from) + 2))() }
const packs = literal('const packs'), sets = literal('const sets')
for (const dir of ['art', 'art/s', 'emblems']) { rmSync(`${OUT}/${dir}`, { recursive: true, force: true }); mkdirSync(`${OUT}/${dir}`, { recursive: true }) }
async function plate(file, width) {
  if (!file.endsWith('.svg')) return sharp(file).ensureAlpha().raw().toBuffer({ resolveWithObject: true })
  const meta = await sharp(file).metadata()
  return sharp(file, { density: Math.min(2400, 72 * width / meta.width), limitInputPixels: false }).resize({ width }).ensureAlpha().raw().toBuffer({ resolveWithObject: true })
}
const pixels = ({ data, info }) => sharp(data, { raw: { width: info.width, height: info.height, channels: info.channels } })
const illustrated = new Set(['nature', 'season', 'village', 'river', 'flower', 'fauna'])
let count = 0
for (const [group, , , ids] of packs) {
  const strip = group === 'strip' || group === 'ribbon'
  const sheet = await plate(`public/paints/${group}.${illustrated.has(group) ? 'svg' : 'avif'}`, 2880), { info } = sheet
  const columns = strip ? 1 : 4, rows = strip ? 12 : 3
  for (const [i, id] of ids.split(' ').entries()) {
    const left = Math.round((i % columns) * info.width / columns), top = Math.round(Math.floor(i / columns) * info.height / rows)
    const cell = pixels(sheet).extract({ left, top, width: Math.floor(info.width / columns), height: Math.floor(info.height / rows) })
    const image = await cell.png().toBuffer()
    await sharp(image).webp(illustrated.has(group) ? { quality: 88, alphaQuality: 100, effort: 4 } : { lossless: true, effort: 4 }).toFile(`${OUT}/art/${id}.webp`)
    if (!strip) await sharp(image).resize({ width: 198, height: 176, fit: 'fill' }).webp({ quality: 86, alphaQuality: 100, effort: 4 }).toFile(`${OUT}/art/s/${id}.webp`)
    count++
  }
}
for (const id of ['kalka', 'alpona']) {
  const sheet = await plate(`public/paints/${id}.svg`, 640)
  await pixels(sheet).webp({ quality: 90, alphaQuality: 100 }).toFile(`${OUT}/art/${id}.webp`)
  await pixels(sheet).resize(176).webp({ quality: 88, alphaQuality: 100 }).toFile(`${OUT}/art/s/${id}.webp`)
  count++
}
for (const [group, , , ids] of sets) {
  const sheet = await plate(`public/marks/${group}.svg`, 1536), { info } = sheet
  for (const [i, id] of ids.split(' ').entries()) {
    const size = Math.floor(info.width / 6)
    await pixels(sheet).extract({ left: i * size, top: 0, width: size, height: Math.min(size, info.height) }).webp({ lossless: true, effort: 4 }).toFile(`${OUT}/emblems/${id}.webp`)
    count++
  }
}
console.log(count, 'drawings')
