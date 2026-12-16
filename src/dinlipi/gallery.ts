// Only metadata lives in the bundle. Each group has its own local plate.
// Stable IDs from the v2 library are retained for existing entries.
type Group = readonly [string, string, string, string, string, string]
const packs: Group[] = [
  ['nature','প্রকৃতি','Nature', 'banyan pahar bamboo teagarden mangrove waterfall lilypond beach palms krishna pine forest', 'বটগাছ|নীল পাহাড়|বাঁশবন|চা-বাগান|সুন্দরবন|ঝরনা|শাপলা পুকুর|সমুদ্রতট|তালগাছ|কৃষ্ণচূড়া|কুয়াশায় পাহাড়|শালবন', 'Banyan|Blue hills|Bamboo|Tea gardens|Sundarbans|Waterfall|Lotus pond|Beach|Palms|Flame tree|Misty hills|Sal forest'],
  ['season','ঋতু','Seasons', 'mango storm umbrella monsoon autumn peacock harvest fallen winter dates mustard palash', 'কাঁচা আম|কালবৈশাখী|লাল ছাতা|বর্ষা|শরৎ|ময়ূর|হেমন্ত|পাতাঝরা|শীতের সকাল|খেজুরের রস|সরষে ফুল|পলাশ', 'Mangoes|Nor’wester|Red umbrella|Monsoon|Autumn|Peacock|Harvest|Falling leaves|Winter morning|Date sap|Mustard field|Palash'],
  ['village','গ্রাম','Village', 'gram mosque bridge rickshaw scarecrow window yard oxen stall train bicycle lane', 'কুঁড়েঘর|মসজিদ|বাঁশের সাঁকো|রিকশা|কাকতাড়ুয়া|লালবাড়ি|উঠান|গরুর গাড়ি|চায়ের দোকান|রেলগাড়ি|সাইকেল|মেঠোপথ', 'Cottage|Mosque|Bamboo bridge|Rickshaw|Scarecrow|Red house|Courtyard|Ox cart|Tea stall|Steam train|Bicycle|Village lane'],
  ['river','নদী','River', 'nouka shurjo fisher steamer ghat hyacinth egrets moonbank jetty sampan fishnet island', 'পালতোলা নৌকা|সূর্যোদয়|মাছ ধরা|স্টিমার|ঘাট|কচুরিপানা|বকের সারি|জোছনা|কাঠের ঘাট|মাঝি|জাল|নদীর বাঁক', 'Sailboat|Sunrise|Fisherman|Steamer|Steps|Hyacinths|Egrets|Moonlit bank|Jetty|Boatman|Fishing nets|River bend'],
  ['flower','ফুল-পাতা','Flowers', 'shapla shiuli kadam golap lota kash dhan joba jasmine marigold fern bougainvillea', 'শাপলা|শিউলি|কদম|গোলাপ|লতাপাতা|কাশফুল|ধানের শীষ|জবা|বেলি|গাঁদা|ফার্ন|বাগানবিলাস', 'Water lily|Night jasmine|Kadam|Rose|Vines|Kaash|Rice|Hibiscus|Jasmine|Marigolds|Fern|Bougainvillea'],
  ['fauna','আকাশ ও প্রাণী','Sky & wildlife', 'chand megh tara pakhi projapoti jonaki ilish kingfisher deer parakeet doyel duck', 'চাঁদ|মেঘবৃষ্টি|তারার আকাশ|পাখির ঝাঁক|প্রজাপতি|জোনাকি|ইলিশ|মাছরাঙা|হরিণ|টিয়া|দোয়েল|পাতিহাঁস', 'Crescent|Rain clouds|Starry night|Flock|Butterfly|Fireflies|Hilsa|Kingfisher|Deer|Parakeet|Magpie robin|Ducks'],
  ['object','টুকিটাকি','Keepsakes', 'notebook cha lantern ghuri boi hridoy pakha dak sitar watch kolom jug', 'দিনলিপি|এক কাপ চা|হারিকেন|ঘুড়ি|বই ও চশমা|ভালোবাসা|হাতপাখা|চিঠি|সেতার|পকেটঘড়ি|কলম ও দোয়াত|কলস', 'Journal|Cup of tea|Lantern|Kite|Books|Love|Hand fan|Letter|Sitar|Pocket watch|Pen and ink|Pitcher'],
  ['corner','পাতার কোণ','Corners', 'c-rose c-blue c-olive c-gold c-autumn c-poppy c-fern c-peony c-bird c-sun c-cherry c-lilac', 'গোলাপলতা|নীলকণা|জলপাই|সোনালি শীষ|ঝরাপাতা|পপি|বুনোফুল|পিওনি|নীল পাখি|সূর্যমুখী|চেরি ফুল|ল্যাভেন্ডার', 'Rose vine|Forget-me-nots|Olive|Golden grain|Autumn|Poppies|Wild flowers|Peonies|Bluebird|Sunflowers|Cherry blossom|Lavender'],
  ['ribbon','ফিতা','Ribbons', 'r-pink r-green r-night r-red r-orange r-aqua r-ivy r-paisley r-mango r-violet r-sky r-petal', 'গোলাপি|সবুজ পাতা|তারারাত|কাঁথা|কমলা ফুল|জলতরঙ্গ|লতা|কলকা ফিতা|হলুদ নকশা|বেগুনি|নীল আকাশ|পদ্ম', 'Blush|Green leaves|Night sky|Kantha|Orange petals|Ripples|Ivy|Paisley tape|Yellow print|Violet|Clouds|Lotus'],
  ['strip','সীমানা','Borders', 's-kantha s-alpona s-lata s-dheu s-dot s-paisley s-lotus s-gold s-red s-blue s-scroll s-olive', 'কাঁথা সেলাই|আলপনা|লতা-পাতা|ঢেউ|চাঁদ-তারা|কলকা|পদ্মলতা|সোনালি ফুল|জবাফুল|নীল ফুল|সোনালি কাজ|জলপাই পাতা', 'Stitching|Alpona|Vines|Waves|Stars|Paisley|Pink lotus|Golden flowers|Hibiscus|Cornflowers|Gold scroll|Laurel'],
]
export const artGroups = packs.map(([key, bn, en]) => [key, bn, en])
export const designs = packs.flatMap(([group, , , ids, bn, en]) => ids.split(' ').map((id, i) => {
  const strip = group === 'strip' || group === 'ribbon'
  return { id, group, bn: bn.split('|')[i], en: en.split('|')[i], i, w: strip ? 6 : 9, h: strip ? 1 : 8, kind: strip ? 'strip' : 'painting' }
}))
for (const [id,bn,en] of [['kalka','কলকা','Paisley'],['alpona','আলপনা','Alpona']]) {
  designs.push({ id, group: 'heritage', bn, en, i: 0, w: 1, h: 1, kind: 'motif' })
}
const tints: Record<string, string> = {
  natural: 'saturate(1)', warm: 'sepia(.68) saturate(1.48) hue-rotate(-15deg)', leaf: 'sepia(.88) saturate(1.55) hue-rotate(48deg)',
  sky: 'sepia(.92) saturate(1.65) hue-rotate(156deg)', rose: 'sepia(.86) saturate(1.68) hue-rotate(-49deg)',
  plum: 'sepia(.97) saturate(1.45) hue-rotate(230deg)', gold: 'sepia(.96) saturate(1.95)', ink: 'grayscale(.95) sepia(.35) contrast(1.3)',
}
// Six illustrated SVG sheets, with the same 4×3 grid and stable identifiers
// as earlier backups. Keep the fine textile and small-object washes intact.
const illustrations = new Set(['nature', 'season', 'village', 'river', 'flower', 'fauna'])
export function artStyle(item: typeof designs[number], tone: string) {
  const { i, kind, group } = item
  const tint = `--tint:${tints[tone] || tints.natural}`
  if (kind === 'motif') return `url(./paints/${item.id}.svg);${tint}`
  const type = illustrations.has(group) ? 'svg' : 'avif'
  const bg = kind === 'strip'
    ? `background-size:auto 1200%;background-position:50% ${i * 100 / 11}%;background-repeat:repeat-x`
    : `background-size:400% 300%;background-position:${(i % 4) * 100 / 3}% ${Math.floor(i / 4) * 50}%`
  return `url(./paints/${group}.${type});${bg};${tint}`
}

const sets: Group[] = [
  ['journal','লেখালেখি','Writing', 'quill book scroll pen letter inkpot','পালক|খোলা বই|পাণ্ডুলিপি|কলম|চিঠি|দোয়াত','Quill|Open book|Scroll|Pen nib|Letter|Inkpot'],
  ['nature','প্রকৃতি','Nature','sprig bloom tree butterfly sun bird','পাতা|পদ্ম|বৃক্ষ|প্রজাপতি|সূর্য|পাখি','Sprig|Lotus|Tree|Butterfly|Sun|Bird'],
  ['travel','ভ্রমণ','Travel','peaks boat compass globe plane camera','পাহাড়|পালতোলা নৌকা|দিকদর্শন|পৃথিবী|বিমান|ক্যামেরা','Mountains|Sailboat|Compass|Globe|Plane|Camera'],
  ['ideas','ভাবনা','Ideas','night idea cloud star palette music','চাঁদ ও তারা|ভাবনা|মেঘ|ধ্রুবতারা|রংতুলি|সুর','Moon and stars|Inspiration|Clouds|North star|Palette|Music'],
  ['food','খাবার','Food','coffee food apple cherry grain cupcake','চা|বাটি|আপেল|চেরি|ধান|কেক','Tea|Bowl|Apple|Cherries|Rice|Cake'],
  ['mood','আবেগ','Emotion','heart smile love peace rain flame','হৃদয়|হাসি|ভালোবাসা|প্রশান্তি|বৃষ্টি|শিখা','Heart|Smile|Affection|Peace|Rain|Flame'],
  ['family','পরিবার','Family','home kin baby paw swing hands','বাড়ি|পরিবার|শৈশব|পোষা প্রাণী|দোলনা|বন্ধন','Home|Family|Childhood|Pet|Swing|Bond'],
  ['work','কাজ','Work','briefcase goal clock calendar folder gear','কাজের ব্যাগ|লক্ষ্য|ঘড়ি|ক্যালেন্ডার|ফোল্ডার|যন্ত্র','Briefcase|Goal|Clock|Calendar|Folder|Gear'],
  ['study','পড়াশোনা','Study','graduate stack feather ruler atom glasses','স্নাতক|বইয়ের স্তূপ|পেন্সিল|জ্যামিতি|পরমাণু|চশমা','Graduation|Books|Pencil|Geometry|Atom|Glasses'],
  ['festival','উৎসব','Festivals','lantern gift candle kite mosque joy','ফানুস|উপহার|প্রদীপ|ঘুড়ি|মসজিদ|আতশবাজি','Lantern|Gift|Lamp|Kite|Mosque|Fireworks'],
]
const marks = sets.flatMap(([group,,,ids,bn,en]) => ids.split(' ').map((id,i) => ({ id, i, group, bn: bn.split('|')[i], en: en.split('|')[i] })))
const index = new Map(marks.map(m => [m.id, m]))
const aliases = new Map([['mountain','peaks'],['leaf','sprig'],['moon','night'],['travel','globe'],['recipe','food'],['meeting','briefcase']])
function lookup(id: string) {
  const name = id.replace(/^i:/, '')
  return index.get(aliases.get(name) || name)
}
export const isMark = (id: string) => Boolean(lookup(id))
export function mark(id: string) {
  const entry = lookup(id) || marks[0]
  // Custom-property URLs in CSS masks resolve relative to the stylesheet,
  // not the inline variable. Keep these rooted at the PWA's own directory.
  const src = new URL(`./marks/${entry.group}.svg`, document.baseURI).href
  return `<i class="gold-mark" aria-hidden="true" style="--mark:url('${src}');--position:${entry.i * 20}%"></i>`
}
function badges(group: string, chosen: string, en: boolean) {
  return marks.filter(b => b.group === group).map(b => `<label class="choice" title="${en ? b.en : b.bn}"><input type="radio" aria-label="${en ? b.en : b.bn}" value="${b.id}" name="emblem" ${chosen === b.id ? 'checked' : ''}><span>${mark(b.id)}</span></label>`).join('')
}
export function emblemPicker(selected: string, en: boolean) {
  const chosen = lookup(selected), group = chosen?.group || 'journal'
  const id = chosen?.id || (/^i:[a-z]+$/.test(selected) ? selected : 'quill')
  return `<div class="mark-head"><div class="choose-label">${en ? 'Emblem' : 'খাতার চিহ্ন'}</div>
    <select id="markGroup" aria-label="${en ? 'Emblem category' : 'চিহ্নের বিভাগ'}">${sets.map(([key,b,e]) => `<option value="${key}" ${key === group ? 'selected' : ''}>${en ? e : b}</option>`).join('')}</select></div>
    <input type="hidden" name="icon" value="${id}"><div id="markChoices" class="choices iconpick">${badges(group,id,en)}</div>`
}
export function connectPicker(form: HTMLFormElement, en: boolean) {
  const group = form.querySelector<HTMLSelectElement>('#markGroup')!
  group.addEventListener('change', () => {
    const active = form.querySelector<HTMLInputElement>('[name=icon]')!.value
    form.querySelector('#markChoices')!.innerHTML = badges(group.value, active, en)
  })
}
