// AVIF -> lossless WebP (no second lossy generation), other files copied as-is.
// Usage: node tools/android/convert_images.mjs   (needs `npm i sharp`)
import sharp from 'sharp'
import { readdirSync, mkdirSync, copyFileSync, statSync } from 'node:fs'
import { join } from 'node:path'
const OUT = 'android/app/src/main/assets'
let before = 0, after = 0
for (const dir of ['scene', 'paints', 'materials', 'marks']) {
  mkdirSync(join(OUT, dir), { recursive: true })
  for (const file of readdirSync(join('public', dir))) {
    const src = join('public', dir, file)
    if (file.endsWith('.avif')) {
      const dst = join(OUT, dir, file.replace(/\.avif$/, '.webp'))
      const image = sharp(src)
      const meta = await image.metadata()
      await image.webp({ lossless: true, effort: 6 }).toFile(dst)
      before += statSync(src).size; after += statSync(dst).size
      console.log(`${src} ${meta.width}x${meta.height} alpha=${meta.hasAlpha} ${statSync(src).size} -> ${statSync(dst).size}`)
    } else copyFileSync(src, join(OUT, dir, file))
  }
}
copyFileSync('src/scene/riverlight.svg', join(OUT, 'scene', 'riverlight.svg'))
console.log(`AVIF total ${before} bytes -> WebP lossless ${after} bytes`)
