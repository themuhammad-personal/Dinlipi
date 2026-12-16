// Keep the original editor's inline color values in the saved document and
// print output. Attach presentation-only attributes to the live editable copy.
const pens = new Map([
  ['783219', 'umber'], ['7a5514', 'ochre'], ['2d523c', 'forest'],
  ['1d4d5e', 'azure'], ['483a6b', 'violet'], ['7d2c42', 'rose'],
])
const selector = '[style*="color"],font[color]'
function styleInk(node: HTMLElement) {
  const ink = node.style.color || node.getAttribute('color')
  if (ink) {
    const code = ink.startsWith('#') ? ink.slice(1).toLowerCase() : (ink.match(/\d+/g) || []).slice(0,3).map(c => (+c).toString(16).padStart(2, '0')).join('')
    node.dataset.pen = pens.get(code) || 'auto'
  } else delete node.dataset.pen
  const mark = node.style.backgroundColor
  node.toggleAttribute('data-highlight', !!mark && mark !== 'transparent' && mark !== 'rgba(0, 0, 0, 0)')
}
// Only protect occupied lines, never the whole writing column. A long blank
// line, the editor's minimum height or the colophon must not fade the art.
function paperWash(copy: HTMLElement) {
  const sheet = copy.parentElement!
  const origin = sheet.getBoundingClientRect()
  const paper = sheet.closest('.paper')!
  const viewport = paper.getBoundingClientRect()
  const backdrop = document.querySelector('.river-paper')?.getBoundingClientRect()
  const scenery = backdrop?.height ? backdrop.top - 26 : Infinity
  const drawings = Array.from(paper.querySelectorAll('.dc'), n => n.getBoundingClientRect())
  const boxes: string[] = []
  function protect(rect: DOMRect, width = rect.width) {
    if (!width || !rect.height || rect.bottom < viewport.top - 50 || rect.top > viewport.bottom + 50) return
    if (rect.bottom < scenery && !drawings.some(art => art.left < rect.left + width && rect.left < art.right && art.top < rect.bottom && rect.top < art.bottom)) return
    const x = Math.round(rect.left - origin.left) + 2
    const y = Math.round(rect.top - origin.top) + 4
    boxes.push(`linear-gradient(var(--leaf),var(--leaf)) ${x}px ${y}px / ${Math.ceil(width)+16}px ${Math.ceil(rect.height)+12}px no-repeat`)
  }
  const title = sheet.querySelector<HTMLTextAreaElement>('.notetitle')
  if (title) {
    const face = getComputedStyle(title)
    const size = parseFloat(face.fontSize)
    const text = title.value || title.placeholder
    if (ruler) ruler.font = `${face.fontWeight} ${face.fontSize} ${face.fontFamily}`
    const width = ruler?.measureText(text).width || text.length * size
    protect(title.getBoundingClientRect(), Math.min(title.offsetWidth, width + 4))
  }
  const range = document.createRange()
  const walker = document.createTreeWalker(sheet, NodeFilter.SHOW_TEXT)
  for (let node = walker.nextNode(); node; node = walker.nextNode()) {
    if (!node.nodeValue?.trim() || node.parentElement?.closest('textarea,svg')) continue
    range.selectNodeContents(node)
    const rects = range.getClientRects()
    if (rects[0]?.top > viewport.bottom + 50) break
    for (const rect of rects) {
      if (rect.top > viewport.bottom + 50) break
      protect(rect)
    }
    // Bound the cost of highly fragmented rich text without covering art
    // outside the visible region, even for book-length entries.
    if (boxes.length > 108) {
      boxes.length = 0
      protect(new DOMRect(origin.x, viewport.y, origin.width, viewport.height))
      break
    }
  }
  const value = boxes.join(',') || 'none'
  if (sheet.style.getPropertyValue('--ink-lines') !== value) sheet.style.setProperty('--ink-lines', value)
}

const ruler = document.createElement('canvas').getContext('2d')
const segmenter = typeof Intl.Segmenter === 'function' ? new Intl.Segmenter('bn') : null
export function* letters(text: string) {
  if (!segmenter) { yield* text; return }
  for (const { segment } of segmenter.segment(text)) yield segment
}

// NFC may expand a single Bengali letter, e.g. ড়. Map matches back to the
// original text instead of normalizing the DOM and shifting the edit caret.
function indexedNode(node: Text, offset: number) {
  const text = node.data.normalize('NFC')
  if (text === node.data) return { node, offset, text }
  const starts = new Uint32Array(text.length), ends = new Uint32Array(text.length)
  let raw = 0, at = 0
  for (const letter of letters(node.data)) {
    const next = at + letter.normalize('NFC').length
    starts.fill(raw, at, next)
    raw += letter.length
    ends.fill(raw, at, next)
    at = next
  }
  return { node, offset, text, starts, ends }
}
// Reader-only ranges preserve the rich text, including a phrase spanning
// different ink colors, bold, links, etc. Never insert marks into saved HTML.
type Hit = { start: Text, from: number, end: Text, to: number }
function hitRange(hit: Hit) {
  const range = document.createRange()
  range.setStart(hit.start, hit.from)
  range.setEnd(hit.end, hit.to)
  return range
}
let selectedHit: Range | null = null
function clearHits() {
  CSS.highlights?.delete('diary-found')
  CSS.highlights?.delete('diary-current')
  if (selectedHit) {
    const selection = window.getSelection()
    if (selection?.rangeCount && selection.getRangeAt(0) === selectedHit) selection.removeAllRanges()
    selectedHit = null
  }
}
export function findInk(paper: HTMLElement, pattern: RegExp | null) {
  clearHits()
  const hits: Hit[] = []
  if (!pattern) return hits
  for (const block of paper.querySelectorAll('.readtitle,.readcopy,.mood-inline,.editlabels .small')) {
    const walker = document.createTreeWalker(block, NodeFilter.SHOW_TEXT | NodeFilter.SHOW_ELEMENT)
    const parts: ReturnType<typeof indexedNode>[] = []
    let text = ''
    for (let node = walker.nextNode(); node; node = walker.nextNode()) {
      if (node instanceof Text) {
        if (!node.length || node.parentElement?.matches('.muted')) continue
        const part = indexedNode(node, text.length)
        parts.push(part)
        text += part.text.replace(/\u00a0/g, ' ')
      } else if (node instanceof Element && node.matches('br,hr,p,div,h1,h2,h3,li,blockquote,figure,figcaption,img')) text += '\n'
    }
    let i = 0
    for (const found of text.matchAll(pattern)) {
      while (parts[i+1]?.offset <= found.index) i++
      const first = parts[i], last = found.index + found[0].length
      while (parts[i+1]?.offset < last) i++
      const end = parts[i], from = found.index-first.offset, to = last-end.offset
      hits.push({ start:first.node, from:first.starts?.[from] ?? from, end:end.node, to:end.ends?.[to-1] ?? to })
    }
  }
  // Bound the number of live DOM ranges for common letters in long entries.
  if (CSS.highlights && hits.length <= 500) CSS.highlights.set('diary-found', new Highlight(...hits.map(hitRange)))
  return hits
}
export function showHit(paper: HTMLElement, hit: Hit) {
  const range = hitRange(hit)
  if (CSS.highlights) CSS.highlights.set('diary-current', new Highlight(range))
  else {
    const selection = window.getSelection()
    selection?.removeAllRanges()
    selection?.addRange(range)
    selectedHit = range
  }
  const rect = range.getBoundingClientRect(), view = paper.getBoundingClientRect()
  if (rect.top < view.top + 8 || rect.bottom > view.bottom - 8) paper.scrollTop += rect.top - view.top - view.height * .35
}
// The reverse leaf is displayed for a fraction of a second and must not
// replace the active page's observer or its search selection.
export function previewInk(copy: HTMLElement) {
  copy.querySelectorAll<HTMLElement>(selector).forEach(styleInk)
  paperWash(copy)
}
let observer: MutationObserver | undefined, resize: ResizeObserver | undefined, frame = 0
export function watchInk(copy: HTMLElement | null) {
  observer?.disconnect()
  resize?.disconnect()
  cancelAnimationFrame(frame)
  frame = 0
  if (!copy) { clearHits(); return }
  const redraw = () => {
    if (!frame) frame = requestAnimationFrame(() => {
      frame = 0
      if (copy.isConnected) paperWash(copy)
    })
  }
  resize = new ResizeObserver(redraw)
  resize.observe(copy)
  resize.observe(copy.parentElement!)
  copy.parentElement!.addEventListener('input', redraw)
  const paper = copy.closest('.paper')!
  paper.addEventListener('scroll', redraw, { passive: true })
  const title = copy.parentElement?.querySelector('#noteTitle')
  if (title) resize.observe(title)
  copy.closest('.turn')?.addEventListener('animationend', redraw, { once: true })
  copy.querySelectorAll<HTMLElement>(selector).forEach(styleInk)
  observer = new MutationObserver(records => {
    redraw()
    for (const record of records) {
      if (record.target instanceof Element && record.target.closest('.pagedeco')) continue
      if (record.type === 'attributes' && record.target instanceof HTMLElement) styleInk(record.target)
      for (const node of record.addedNodes) {
        if (!(node instanceof HTMLElement)) continue
        if (node.matches(selector)) styleInk(node)
        node.querySelectorAll<HTMLElement>(selector).forEach(styleInk)
      }
    }
  })
  observer.observe(copy, { childList: true, characterData: true, subtree: true, attributeFilter: ['style', 'color'] })
  const artwork = paper.querySelector('.pagedeco')
  if (artwork) observer.observe(artwork, { childList: true, subtree: true, attributeFilter: ['style'] })
}
