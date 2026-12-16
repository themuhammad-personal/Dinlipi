// Export the static GitHub Pages directory without keeping a second copy of
// the app in the installation. This module never reads entries or user storage.
const encoder = new TextEncoder()
const crcTable = Uint32Array.from({ length: 256 }, (_, value) => {
  let crc = value
  for (let i = 0; i < 8; i++) crc = (crc >>> 1) ^ (crc & 1 ? 0xedb88320 : 0)
  return crc >>> 0
})
function crc32(bytes: Uint8Array) {
  let crc = 0xffffffff
  for (const byte of bytes) crc = (crc >>> 8) ^ crcTable[(crc ^ byte) & 255]
  return (crc ^ 0xffffffff) >>> 0
}
async function getFile(path: string) {
  if (path.includes('..') || !/^[a-z\d][\w./-]+$/i.test(path)) throw new Error('Invalid app path')
  const result = await fetch(`./${path}`, {mode: 'same-origin'})
  if (!result.ok) throw new Error('File not available')
  return result
}

// ZIP32 with STORE records: the large files are already AVIF/WOFF2. Deflate
// text only on browsers with a native compressor; the archive works either way.
export async function exportPages() {
  const files: string[] = await (await getFile('files.json')).json()
  const entries: BlobPart[] = [], directory: BlobPart[] = []
  let offset = 0, length = 0
  const date = new Date()
  const day = (date.getFullYear() - 1980) * 512 + (date.getMonth() + 1) * 32 + date.getDate()
  for (const path of files.concat('.nojekyll')) {
    const name = encoder.encode(`docs/${path}`)
    let bytes = path === '.nojekyll' ? new ArrayBuffer(0) : await (await getFile(path)).arrayBuffer()
    if (path === 'index.html') {
      // Preview-only tooling is not needed in a personal GitHub Pages build.
      const html = new TextDecoder().decode(bytes).replace(/<script data-(?:element-picker|arena-[\w-]+)[^>]*>[\s\S]*?<\/script>/g, '').replace("script-src 'self' 'unsafe-inline'", "script-src 'self'")
      bytes = new TextEncoder().encode(html).buffer
    }
    let data = bytes
    if (bytes.byteLength > 400 && !/\.(?:png|woff2|avif|webp)$/.test(path)) {
      try {
        const compressed = new Blob([bytes]).stream().pipeThrough(new CompressionStream('deflate-raw'))
        data = await new Response(compressed).arrayBuffer()
      } catch { data = bytes }
    }
    const record = new DataView(new ArrayBuffer(30))
    record.setUint32(0, 0x04034b50, true)
    record.setUint16(4, 20, true)
    record.setUint16(6, 0x0800, true)
    record.setUint16(8, bytes === data ? 0 : 8, true)
    record.setUint16(12, day, true)
    record.setUint32(14, crc32(new Uint8Array(bytes)), true)
    record.setUint32(18, data.byteLength, true)
    record.setUint32(22, bytes.byteLength, true)
    record.setUint16(26, name.byteLength, true)
    entries.push(record.buffer, name, data)
    const central = new DataView(new ArrayBuffer(46))
    central.setUint32(0, 0x02014b50, true)
    central.setUint16(4, 20, true)
    new Uint8Array(central.buffer, 6).set(new Uint8Array(record.buffer, 4))
    central.setUint32(42, offset, true)
    directory.push(central.buffer, name)
    length += 46 + name.byteLength
    offset += 30 + name.byteLength + data.byteLength
  }
  const end = new DataView(new ArrayBuffer(22))
  end.setUint32(0, 0x06054b50, true)
  end.setUint16(8, directory.length / 2, true)
  end.setUint16(10, directory.length / 2, true)
  end.setUint32(12, length, true)
  end.setUint32(16, offset, true)
  const link = document.createElement('a')
  link.href = URL.createObjectURL(new Blob([...entries, ...directory, end.buffer], { type: 'application/zip' }))
  link.download = 'Dinlipi-docs.zip'
  document.body.append(link)
  link.click()
  link.remove()
  window.setTimeout(() => URL.revokeObjectURL(link.href), 60000)
}
