/**
 * Dinlipi, adapted from the offline docs/app.js at dc21063.
 * This is the original diary's imperative editor and library, with the bundled
 * copy of React and the old scene generators removed. React supplies the shell
 * and the river, while these commands retain the local v2 document format.
 */
import { designs, artGroups, artStyle, isMark, mark, emblemPicker, connectPicker } from './gallery'
import { alignClock, currentDay, dateAt, hijriDate, clockDefaults, numbers, pad as kt } from '../lib/daylight'
import { findInk, letters, previewInk, showHit, watchInk } from '../lib/ink'

const Li = {
  sticky: "M4 4h16v10l-6 6H4ZM14 20v-6h6M8 9h8",
  clip: "M20.5 11.5 12 20a5 5 0 0 1-7-7l9-9a3.3 3.3 0 0 1 4.7 4.7l-9 9a1.7 1.7 0 0 1-2.4-2.4l8-8",
  washi:
    "M5 7h14v10H5ZM5 7 3 8.7 5 10.3 3 12l2 1.7L3 15.3 5 17M19 7l2 1.7-2 1.6 2 1.7-2 1.7 2 1.6-2 1.7",
  h1: "M4 5v14M4 12h8M12 5v14M16 9l2.5-2v12",
  h2: "M4 5v14M4 12h8M12 5v14M15.5 9.5a2.5 2.5 0 1 1 4 2L15.5 18h5",
  h3: "M4 5v14M4 12h8M12 5v14M15.5 8h5l-2.5 3.5a2.5 2.5 0 1 1-2.5 4",
  para: "M13 4v16M17 4v16M13 4H9.5a4 4 0 0 0 0 8H13",
  indent: "M3 5h18M11 10h10M11 15h10M3 20h18M3 9l3 3-3 3",
  outdent: "M3 5h18M11 10h10M11 15h10M3 20h18M6 9l-3 3 3 3",
  cloud: "M7 18a4.5 4.5 0 0 1-.5-9 6 6 0 0 1 11.3 1.5A3.8 3.8 0 0 1 17 18Z",
  rain: "M7 14a4.5 4.5 0 0 1-.5-9 6 6 0 0 1 11.3 1.5A3.8 3.8 0 0 1 17 14ZM8 17l-1 3m5-3-1 3m5-3-1 3",
  snow: "M12 2v20M4.2 7l15.6 10M4.2 17 19.8 7M9.5 3.5 12 6l2.5-2.5m-5 17L12 18l2.5 2.5",
  wind: "M3 8h11a3 3 0 1 0-3-3M3 12h16a3 3 0 1 1-3 3M3 16h8a2.5 2.5 0 1 1-2.5 2.5",
  bolt: "M13 2 4 14h7l-1 8 9-12h-7Z",
  tree: "M12 22v-5M12 3 6 12h3l-4 6h14l-4-6h3Z",
  mountain: "m2 20 7-12 4 6 3-4 6 10Z",
  wave: "M2 9q2.5-3 5 0t5 0 5 0 5 0M2 14q2.5-3 5 0t5 0 5 0 5 0M2 19q2.5-3 5 0t5 0 5 0 5 0",
  coffee:
    "M4 9h13v6a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5ZM17 11h1.5a2.5 2.5 0 0 1 0 5H17M8 3v3m4-3v3",
  music:
    "M9 18V5l11-2v13M9 18a3 3 0 1 1-6 0 3 3 0 0 1 6 0Zm11-2a3 3 0 1 1-6 0 3 3 0 0 1 6 0Z",
  plane: "M21 3 3 10l7 3 3 7ZM10 13l5-5",
  bike: "M6 19a4 4 0 1 0 0-8 4 4 0 0 0 0 8Zm12 0a4 4 0 1 0 0-8 4 4 0 0 0 0 8ZM6 15l4-7h6l2 7M10 8l2.5 7M9 6h3",
  run: "M13 4.5a1.5 1.5 0 1 1-3 0 1.5 1.5 0 0 1 3 0ZM6 21l3.5-6.5 3-1.5-1-5 4 2.5 2.5 1M9 8.5l4.5-1.5M12.5 13.5 15 21",
  dumbbell: "M6.5 6.5v11m11-11v11M3.5 9v6m17-6v6M6.5 12h11",
  food: "M7 3v8a2 2 0 0 0 2 2v8M5 3v6m4-6v6M17 21V3c-2.5 1-4 4-4 8h4",
  pill: "m10.5 20.5 10-10a4.2 4.2 0 0 0-6-6l-10 10a4.2 4.2 0 0 0 6 6ZM8.5 8.5l7 7",
  wallet:
    "M3 7q0-2 2-2h13v3M3 7v11q0 2 2 2h14q2 0 2-2v-8q0-2-2-2H5Q3 8 3 7ZM16.5 14h.1",
  cart: "M2 3h3l2.5 12h11l2-8H6M9 20.5h.1m8.4 0h.1",
  gift: "M3 9h18v4H3ZM5 13v8h14v-8M12 9v12M12 9C9 9 7 7.5 8 6s4 .5 4 3c0-2.5 3-4.5 4-3s-1 3-4 3",
  key: "M8.5 15.5a4.5 4.5 0 1 1 3.9-2.3L21 21.5h-3v-2h-2v-2h-2.2l-1.4-1.4",
  globe:
    "M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20ZM2 12h20M12 2q4 4.5 4 10t-4 10Q8 17.5 8 12t4-10Z",
  gem: "M6 3h12l4 6-10 12L2 9ZM2 9h20M9 3 7 9l5 12 5-12-2-6",
  bookmark: "M6 3h12v18l-6-4.5L6 21Z",
  compass: "M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20ZM15.5 8.5l-2 5-5 2 2-5Z",
  bed: "M3 19V6m0 9h18v4M21 15v-3a3 3 0 0 0-3-3h-7v6M7 12.5h.1",
  umbrella: "M12 3a9 9 0 0 0-9 9h18a9 9 0 0 0-9-9ZM12 12v6.5a2 2 0 0 0 4 0",
  paw: "M12 13c-3 0-5 2.5-4.5 5 .4 1.7 2.2 2 4.5 1.3 2.3.7 4.1.4 4.5-1.3.5-2.5-1.5-5-4.5-5ZM6 10.5h.1M9.5 6.5h.1m5 0h.1M18 10.5h.1",
  palette:
    "M12 3a9 9 0 1 0 0 18c1.4 0 2-1 1.5-2.2-.5-1.3.2-2.8 1.7-2.8H18a3 3 0 0 0 3-3C21 7 17 3 12 3ZM7.5 11h.1M10 7.5h.1m4 0h.1",
  headphones:
    "M4 15v-3a8 8 0 0 1 16 0v3M4 15h3v5H5.5A1.5 1.5 0 0 1 4 18.5ZM20 15h-3v5h1.5a1.5 1.5 0 0 0 1.5-1.5Z",
  mosque:
    "M12 2.5q-1 2 0 3.5M5 21v-7a7 7 0 0 1 14 0v7M3 21h18M9 21v-3a3 3 0 0 1 6 0v3M2.5 21V9m19 12V9",
  lantern:
    "M9 3h6M10 3v2m4-2v2M8 7q4-3 8 0v9q-4 3-8 0ZM12 5v14M9 19.5h6M12 19.5V22",
  sparkle:
    "M12 3q1 6 3.5 8.5T21 12q-6 1-8.5 3.5T12 21q-1-6-3.5-8.5T3 12q6-1 8.5-3.5T12 3Z",
  home: "M3 10 12 2.8 21 10v9a2 2 0 0 1-2 2h-4.6v-7H9.6v7H5a2 2 0 0 1-2-2Z",
  calendar:
    "M5 5h14q2 0 2 2v12q0 2-2 2H5q-2 0-2-2V7q0-2 2-2ZM7.5 2.5v5m9-5v5M3 10h18M7.5 14h.1m4.4 0h.1m4.4 0h.1m-9.1 3.5h.1m4.4 0h.1",
  menu: "M4 5h16M4 12h16M4 19h16",
  search:
    "M18.5 10.75a7.75 7.75 0 1 1-15.5 0 7.75 7.75 0 0 1 15.5 0ZM16.5 16.5l5 5",
  stats:
    "M4 20V10q0-.7.7-.7h1.6q.7 0 .7.7v10ZM10.5 20V4q0-.7.7-.7h1.6q.7 0 .7.7v16ZM17 20v-7q0-.7.7-.7h1.6q.7 0 .7.7v7Z",
  settings:
    "M9.6 4.4 10.3 2h3.4l.7 2.4 2 .9 2.2-1.1 2.3 2.4-1.2 2.1.9 2.1 2.1.7v3.1l-2.3.7-.9 1.9.9 2.1-2.4 2.1-2.1-1.2-1.9.7-.6 1.8h-3.1L9.6 21l-2-.8-2.1 1.1-2.3-2.4 1.1-2.1-.9-2.1-2.1-.6v-3.3l2.3-.7.9-2.1-.9-2.1 2.5-2.1 2.1 1.2ZM15.7 12.4a3.7 3.7 0 1 1-7.4 0 3.7 3.7 0 0 1 7.4 0Z",
  lock: "M6.5 10h11Q20 10 20 12.5v6Q20 21 17.5 21h-11Q4 21 4 18.5v-6Q4 10 6.5 10ZM7 10V7a5 5 0 0 1 10 0v3m-5 4.1v2.8",
  unlock:
    "M6 10h12q2 0 2 2v7q0 2-2 2H6q-2 0-2-2v-7q0-2 2-2ZM7 10V7a5 5 0 0 1 9.8-1.4M12 14v3",
  moon: "M20.8 14.45A9.35 9.35 0 0 1 9.55 3.2a9.17 9.17 0 1 0 11.25 11.25Z",
  sun: "M17 12a5 5 0 1 1-10 0 5 5 0 0 1 10 0ZM12 2v2m0 16v2M2 12h2m16 0h2M5 5l1.3 1.3m11.4 11.4L19 19M5 19l1.3-1.3M17.7 6.3 19 5",
  add: "M12 4v16M4 12h16",
  x: "M6 6l12 12M18 6 6 18",
  back: "M20 12H4m7-7-7 7 7 7",
  arrow: "M4 12h16m-7-7 7 7-7 7",
  left: "m15 5-7 7 7 7",
  right: "m9 5 7 7-7 7",
  up: "m5 15 7-7 7 7",
  down: "m5 9 7 7 7-7",
  check: "m4 12 5 5L20 6",
  more: "M5 12h.1m6.9 0h.1m6.9 0h.1",
  write:
    "M12.5 5H5q-2 0-2 2v12q0 2 2 2h12q2 0 2-2v-7M9 15l.8-3.5L18.4 3a1.7 1.7 0 0 1 2.5 0 1.7 1.7 0 0 1 0 2.5L12.4 14ZM17 4.4l2.6 2.6",
  pen: "M3 21l1-4.4L17.4 3.2a2.36 2.36 0 0 1 3.4 3.4L7.4 20 3 21ZM15.5 5.1l3.4 3.4M12.7 20.5H21",
  book: "M6.5 3H20v18H6.5A2.5 2.5 0 0 1 4 18.5v-13A2.5 2.5 0 0 1 6.5 3ZM4 18.5A2.5 2.5 0 0 1 6.5 16H20M8 3v13m4-9h5",
  folder: "M3.5 5h6L12 8h8q2 0 2 2v8q0 2-2 2H4q-2 0-2-2V7q0-2 1.5-2Z",
  page: "M5 3h9l5 5v13H5ZM14 3v6h5M8 13h8m-8 4h5",
  read: "M2 5q5-2 10 1 5-3 10-1v14q-5-2-10 1-5-3-10-1Zm10 1v14",
  copy: "M9 8h11v13H9zM15 5V3H4v13h2",
  star: "m12 2.6 3 6.1 6.8 1-4.9 4.8 1.2 6.7-6.1-3.1-6.1 3.1 1.2-6.7-4.9-4.8 6.8-1Z",
  pin: "m14.8 2.5 6.7 6.7M16 4l-6.3 4.2-4 .3-1.4 1.4 9.8 9.8 1.4-1.4.3-4L20 8ZM9 15l-6.5 6.5",
  archive: "M2 4h20v5H2zM4 9v11h16V9m-10 4h4",
  trash:
    "M3 6h18M9 6V3h6v3m-10 0 1.2 14q.1 1 1 1h9.6q.9 0 1-1L19 6m-9.5 4 .5 7m4.5-7-.5 7",
  tag: "M3 3h8l10 10-8 8L3 11ZM9 7.5A1.5 1.5 0 1 0 6 7.5a1.5 1.5 0 1 0 3 0Z",
  move: "M13 3H5q-2 0-2 2v14q0 2 2 2h8m-3-9h12m-5-5 5 5-5 5",
  sort: "M4 6h15M4 12h11M4 18h7m7-6v9m-3-3 3 3 3-3",
  filter:
    "M3 6h4m4 0h10M3 12h11m4 0h3M3 18h6m4 0h8M7 4h4v4H7Zm7 6h4v4h-4ZM9 16h4v4H9Z",
  grid: "M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h7v7h-7z",
  list: "M4 6h.1M9 6h12M4 12h.1M9 12h12M4 18h.1M9 18h12",
  clock: "M21 12a9 9 0 1 1-18 0 9 9 0 1 1 18 0ZM12 7v5l3 2",
  leaf: "M3 22 15 9M6 18Q0 8 15 5l6-3q1 23-15 16Z",
  flame:
    "M10 2Q23 10 18 18a7.5 7.5 0 0 1-13-1Q3 13 7 9l2 3q3-5 1-10ZM12 13q6 8 0 8t0-8Z",
  image:
    "M5 3.5h14q2 0 2 2v13q0 2-2 2H5q-2 0-2-2v-13q0-2 2-2ZM3 16l5-5 5 5m-2-2 5-5 5 5M10 8a1.4 1.4 0 1 1-2.8 0A1.4 1.4 0 0 1 10 8Z",
  camera:
    "M4 7h3l2-3h6l2 3h3q2 0 2 2v9q0 2-2 2H4q-2 0-2-2V9q0-2 2-2ZM16 13a4 4 0 1 1-8 0 4 4 0 1 1 8 0Z",
  upload: "M12 16V3m-5 5 5-5 5 5M4 14v6h16v-6",
  download: "M12 3v13m-5-5 5 5 5-5M4 15v5h16v-5",
  share:
    "M17 7 8 11m9 6-9-4M8 12a2.8 2.8 0 1 1-5.6 0A2.8 2.8 0 0 1 8 12ZM22 5a2.8 2.8 0 1 1-5.6 0A2.8 2.8 0 1 1 22 5Zm0 14a2.8 2.8 0 1 1-5.6 0 2.8 2.8 0 1 1 5.6 0Z",
  print: "M6 8V3h12v5M6 18H3V9h18v9h-3M6 14h12v7H6Zm11-3h1",
  undo: "M8 5 3 10l5 5M3 10h12a6 6 0 0 1 6 6v3",
  redo: "m16 5 5 5-5 5m5-5H9a6 6 0 0 0-6 6v3",
  bold: "M7 4h6.5a4 4 0 0 1 0 8H7zm0 8h8a4 4 0 0 1 0 8H7Z",
  italic: "M10 4h9m-8 16 4-16M5 20h10",
  underline: "M6 4v6a6 6 0 0 0 12 0V4M4 20h16",
  strikeThrough:
    "M17.5 6Q16 3 12 3C6 3 5 7 7 9M3 12h18m-7 0c6 2 5 9-2 9q-4.5 0-6-3",
  heading: "M4 4v16m11-16v16M4 12h11m3 2 2-2v8",
  link: "M10 13a5 5 0 0 0 7 0l3-3a4.9 4.9 0 1 0-7-7l-2 2m3 6a5 5 0 0 0-7 0l-3 3a4.9 4.9 0 1 0 7 7l2-2",
  divider: "M2 12h20M12 6v2m0 8v2",
  quote: "M4 6h6v7l-5 5v-5H4ZM14 6h6v7l-5 5v-5h-1Z",
  todo: "M9 4H4v16h16v-8M9 10l4 4 8-10",
  numbers: "M3 5l2-1v6m-2 6q3-4 3 0l-3 4h3M11 7h10m-10 5h10m-10 5h10",
  align: "M3 5h18M3 10h11M3 15h18M3 20h12",
  center: "M3 5h18M6 10h12M3 15h18M6 20h12",
  end: "M3 5h18M10 10h11M3 15h18M9 20h12",
  ink: "M5 17 12 3l7 14M8 12h8M4 21h16",
  high: "m14 4-9 9 6 6 9-9-6-6ZM7 15l-4 4h8m4-15 2-2 5 5-2 2",
  format: "M3 5h13M9.5 5v15M5 20h9M15 10h7m-3.5 0v10",
  focus: "M8 3H3v5m13-5h5v5M8 21H3v-5m13 5h5v-5M8 12h8",
  exit: "M3 8h5V3m13 5h-5V3M3 16h5v5m13-5h-5v5",
  heart:
    "M20.4 5.5a5.3 5.3 0 0 0-7.5 0l-.9 1-.9-1a5.3 5.3 0 0 0-7.5 7.5L12 21l8.4-8a5.3 5.3 0 0 0 0-7.5Z",
  idea: "M9 17c0-4-4-4-4-9a7 7 0 1 1 14 0c0 5-4 5-4 9Zm1 4h4m-2-4v-7",
  recipe: "M6 14a5 5 0 0 1 0-10 7 7 0 0 1 12 0 5 5 0 0 1 0 10v7H6ZM6 17h12",
  goal: "M21 12a9 9 0 1 1-9-9M17 12a5 5 0 1 1-5-5m0 5 9-9m-5 5V4l4-3v4h3l-3 3Z",
  meeting:
    "M11 8a4 4 0 1 1-8 0 4 4 0 0 1 8 0Zm-10 13v-1a6 6 0 0 1 12 0v1M15 4q7 4 0 8m1 2q6 1 6 7",
  travel: "M3 6 9 3l6 3 6-3v15l-6 3-6-3-6 3ZM9 3v15m6-12v15",
  mail: "M4 4h16q2 0 2 2v12q0 2-2 2H4q-2 0-2-2V6q0-2 2-2Zm-1 2 9 7 9-7",
  smile:
    "M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0ZM8 14q4 5 8 0M8 9h.1m7.9 0h.1",
  shuffle:
    "M20 10a8.5 8.5 0 0 0-15-3L3 9m0-5v5h5m-4 5a8.5 8.5 0 0 0 15 3l2-2m0 5v-5h-5",
  info: "M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0ZM12 11v5m0-9v.4",
  bell: "M5 10a7 7 0 0 1 14 0q0 5 2 7H3q2-2 2-7ZM10 21q2 1 4 0",
  shield: "M3.5 6 12 2l8.5 4v5q0 6-8.5 11-8.5-5-8.5-11ZM8 12l3 3 5-6",
  all: "M3 12l3 3 6-7m-3 6 3 3 9-10",
  sliders: "M4 7h16M4 17h16M9 4v6M15 14v6",
  frame: "M4 5h16v14H4Zm3 11 3-4 2.5 3 2-2.5L17 16",
};
function wt($, nt = 22, I = !1) {
  return `<svg aria-hidden="true" width="${nt}" height="${nt}" viewBox="0 0 24 24" fill="${I ? "currentColor" : "none"}" stroke="currentColor" stroke-width="${$ === "more" ? 3.4 : $ === "bold" ? 2.5 : 1.65}" stroke-linecap="round" stroke-linejoin="round"><path d="${Li[$] || Li.page}"/></svg>`;
}
function cr($ = 40) {
  return `<svg aria-hidden="true" width="${$}" height="${$}" viewBox="0 0 48 52" fill="currentColor"><path d="M7 45C12 31 24 19 37 9 23 17 16 25 10 32 13 20 18 14 23 11L22 17 26 9C32 6 40 3 46 2L40 15 31 20 39 18C37 23 31 29 24 31L19 31 22 33 13 36 8 47Z"/><path d="M2 47Q11 42 23 43T43 41Q32 46 23 45T2 49Z"/></svg>`;
}
const sl = {
    natural: {bn:'জলরং',en:'Watercolor',b:'#718455',c:'#df9867',bg:'#f7f3e5',bg2:'#eadcc9'},
    warm: {
      bn: "মাটি",
      en: "Terracotta",
      a: "#3d2013",
      b: "#7a3b20",
      c: "#b07b48",
      d: "#4b5b36",
      e: "#dfd0b8",
      bg: "#ece0cc",
      bg2: "#d9c5a7",
    },
    leaf: {
      bn: "বন",
      en: "Forest",
      a: "#1b2f21",
      b: "#35573e",
      c: "#78906c",
      d: "#2b4730",
      e: "#d5ddcc",
      bg: "#dfe6d8",
      bg2: "#c5d1bc",
    },
    sky: {
      bn: "নীল",
      en: "Indigo",
      a: "#182838",
      b: "#325069",
      c: "#718fa1",
      d: "#2d4e52",
      e: "#d0dce1",
      bg: "#dce4e8",
      bg2: "#c1cfd6",
    },
    rose: {
      bn: "খয়েরি",
      en: "Madder",
      a: "#421925",
      b: "#7a3346",
      c: "#ae7984",
      d: "#4b5a3a",
      e: "#dfd0d1",
      bg: "#e8dadb",
      bg2: "#d4bfc2",
    },
    plum: {
      bn: "জাম",
      en: "Aubergine",
      a: "#271c36",
      b: "#513d69",
      c: "#8c7ca0",
      d: "#3f5548",
      e: "#d9d3de",
      bg: "#e3dee7",
      bg2: "#cbc2d3",
    },
    gold: {
      bn: "কাঁসা",
      en: "Brass",
      a: "#3b290d",
      b: "#7c591d",
      c: "#b38e4e",
      d: "#545c2c",
      e: "#e1d6bd",
      bg: "#ebe2cc",
      bg2: "#d7c8a6",
    },
    ink: {
      bn: "কালি",
      en: "Sepia ink",
      a: "#221913",
      b: "#4d3c30",
      c: "#857261",
      d: "#4d3c30",
      e: "#dbd1c2",
      bg: "#e7dfd2",
      bg2: "#d2c6b4",
    },
  };
function B1() {
  return `<svg viewBox="0 0 160 104" aria-hidden="true" class="scene" fill="none" stroke="currentColor" stroke-linecap="round" stroke-linejoin="round">
    <ellipse cx="78" cy="86" rx="56" ry="7" fill="var(--soft)" stroke="none"/>
    <g transform="rotate(-4 80 58)" stroke-width="1.4">
      <path d="M22 39q34-8 56 7 18-13 52-5v43q-30-8-52 5-24-14-56-6Z" fill="var(--soft)" stroke="var(--line)"/>
      <path d="M25 34q31-7 53 6 18-14 49-5v43q-29-7-49 5-24-12-53-6Z" fill="var(--sheet)"/>
      <path d="M78 40v43M35 45q18-3 33 2M35 54q18-3 33 2M35 63q18-3 33 2M86 64q15-4 28-2" opacity=".42"/>
    </g>
    <g transform="translate(86 2) scale(.86)" stroke="var(--accent)" stroke-width="1.6">${cr(34)}</g>
  </svg>`;
}
// The home shortcuts and the sidebar are two presentations of the same routes.
export function navigation(en) {
  return {
    home: en ? 'Home' : 'হোম',
    diary: en ? 'Diary' : 'ডায়েরি',
    search: en ? 'Search' : 'খুঁজুন',
    stats: en ? 'Insights' : 'পরিসংখ্যান',
    settings: en ? 'Settings' : 'সেটিংস',
  };
}

export function startDiary(setOpening) {
  const $ = (n, c = document) => c.querySelector(n),
    nt = (n, c = document) => Array.from(c.querySelectorAll(n)),
    I = $("#app"),
    m = $("#view"),
    K = $("#modal"),
    ot = $("#nav");
  if (!I || !m || !K || !ot) return () => {};
  if (I.dataset.mounted === "1") return () => {};
  I.dataset.mounted = "1";
  const k = (n) =>
      String(n ?? "").replace(/[&<>"']/g, (c) => `&#${c.charCodeAt(0)};`),
    ct = (n, c, r) => Math.max(c, Math.min(r, Number(n) || 0)),
    at = (n, c) => Array.from({ length: n }, (r, s) => c(s)).join(""),
    yt = 2,
    G = 864e5,
    d = {
      brown: "#6e351b",
      black: "#24201e",
      burgundy: "#5e212d",
      green: "#1f4235",
      navy: "#21344a",
      linen: "#6c7a84",
      kraft: "#9b754b",
      galaxy: "#1f2438",
      white: "#e6dfd2",
      floral: "#5c2b3c",
      map: "#a98c58",
      foil: "#1b3131",
      alpona: "#dfd3bc",
      islamic: "#1c453c",
      watercolor: "#3a6178",
      marble: "#c5c1ba",
    },
    E = [
      "#844126",
      "#8c6926",
      "#3e5f42",
      "#2f5f66",
      "#364e73",
      "#604266",
      "#823a4b",
    ],
    V = ["", "sad", "anxious", "neutral", "happy", "joyful"],
    P = {
      ...clockDefaults(),
      theme: "time",
      cover: "brown",
      binding: "stitched",
      paper: "ruled",
      font: "shamim",
      size: 18,
      spacing: 1.8,
      lang: "bn",
      week: 0,
      retention: 30,
      book: "",
      haptic: !0,
      reduce: !1,
      autoLock: 5,
      reminder: !0,
      at: "19:00",
      sort: "updated",
      layout: "list",
      milestone: 0,
      pageArt: !0,
    };
  let T = null,
    X = { ...P };
  const Tt = (() => {
      const n = designs,
        s = Object.fromEntries(n.map(x => [x.id, x])),
        h = Object.keys(sl),
        y = (x) => Object.prototype.hasOwnProperty.call(s, x),
        A = (x) => u(x.bn, x.en),
        D = (x, B) => artStyle(s[x], B),
        Y = (x, B, dt, pt) => (
          (x = Number(x)),
          Number.isFinite(x) ? Math.min(dt, Math.max(B, x)) : pt
        ),
        J = (x) =>
          x
            .slice(0, 16)
            .filter((B) => B && typeof B.m == "string" && y(B.m))
            .map((B) => {
              const dt = s[B.m].kind === "strip";
              return {
                m: B.m,
                x: Y(B.x, -30, 130, 50),
                y: Y(B.y, -30, 130, 50),
                s: Y(B.s, dt ? 10 : 8, 140, dt ? 24 : 36),
                o: Y(B.o, 0.05, 1, 0.3),
                r: Y(B.r, -180, 180, 0),
                f: B.f ? 1 : 0,
                t: sl[B.t] ? B.t : "warm",
              };
            }),
        drawingStyle = (x, miniature = false) => {
          const B = s[x.m];
          if (!B) return "";
          const dt = D(x.m, x.t);
          const band = miniature ? x.s * .18 : x.s;
          return B.kind === "strip"
            ? `width:100%;height:${band}px;top:calc(${x.y}% - ${(x.y * band) / 100}px);opacity:${x.o};background-image:${dt};${x.f ? "transform:scaleX(-1)" : ""}`
            : `left:${x.x}%;top:${x.y}%;width:${x.s}%;width:min(${x.s}%,${x.s*B.w/B.h}cqh);aspect-ratio:${B.w}/${B.h};opacity:${x.o};background-image:${dt};transform:translate(-50%,-50%) rotate(${x.r}deg) scaleX(${x.f ? -1 : 1})`;
        },
        U = (x, miniature = false) => `<i class="dc${s[x.m].kind === 'strip' ? ' strip' : ''}" style="${drawingStyle(x, miniature)}"></i>`,
        lt = [
          {x: 82, y: 83, s: 34, r: 0}, {x: 18, y: 18, s: 34, r: 0},
          {x: 18, y: 83, s: 34, r: 0}, {x: 82, y: 17, s: 34, r: 0},
          {x: 86, y: 49, s: 28, r: -4}, {x: 14, y: 54, s: 28, r: 4},
        ],
        N = {
          tea: ["cha", "warm"],
          hills: ["pahar", "leaf"],
          stem: ["shiuli", "gold"],
        },
        St = (x) => {
          let B = 7;
          for (const dt of String(x)) B = (B * 31 + dt.charCodeAt(0)) >>> 0;
          return B;
        };
      function Ut(x) {
        const B = St(x.day || x.id),
          dt = n.filter((ne) => ne.kind === "painting"),
          pt = n.filter((ne) => ne.kind === "strip"),
          mt = x.art && N[x.art],
          fe = mt && s[mt[0]] ? s[mt[0]] : dt[B % dt.length],
          ye = mt ? mt[1] : "natural",
          // Reserve the upper-left for the title, date and the first line.
          Le = lt[(B >>> 5) % lt.length === 1 ? 2 : (B >>> 5) % lt.length],
          Ie = [
            {
              m: fe.id,
              x: Le.x,
              y: Le.y,
              s: Le.s,
              o: 0.84,
              r: Le.r,
              f: (B >>> 7) & 1,
              t: ye,
            },
          ];
        return (
          x.day &&
            !mt &&
            Ie.push({
              m: pt[(B >>> 9) % pt.length].id,
              x: 50,
              y: 100,
              s: 26,
              o: 0.88,
              r: 0,
              f: 0,
              t: ye,
            }),
          Ie
        );
      }
      const xt = (x) =>
          Array.isArray(x.deco) ? x.deco : X.pageArt === !1 ? [] : Ut(x),
        Ke = (x) =>
          `<div class="pagedeco" aria-hidden="true">${xt(x).map(art => U(art)).join("")}</div>`;
      function me(x) {
        const B = xt(x);
        if (!B.length) return "";
        const dt = B.find((ne) => s[ne.m]?.kind !== "strip") || B[0],
          pt = B.find((ne) => s[ne.m]?.kind === "strip"),
          mt = sl[dt.t] || sl.warm,
          fe = s[dt.m]?.kind === "strip",
          ye = D(dt.m, dt.t),
          Le = pt && !fe ? D(pt.m, pt.t) : "",
          Ie = fe
            ? ""
            : `transform:rotate(${Math.round(dt.r * 0.35)}deg) scaleX(${dt.f ? -1 : 1});`;
        return `<span class="cover-plate" style="--cp1:${mt.bg};--cp2:${mt.bg2}" aria-hidden="true">${fe ? `<i class="cp-strip-only" style="background-image:${ye}"></i>` : `<i class="cp-art" style="background-image:${ye};${Ie}"></i>`}${Le ? `<i class="cp-edge ${pt.y < 50 ? "top" : "bot"}" style="background-image:${Le}"></i>` : ""}</span>`;
      }
      let Da = null;
      function ol(x = $('.paper'), note = j?.note) {
        const B = x && $('.pagedeco', x);
        if (!B || !note) return;
        // Edge tapes should frame the date and colophon, never obscure them.
        const strips = xt(note).filter(item => s[item.m].kind === 'strip');
        for (const edge of [0, 100]) {
          const inset = Math.max(0, ...strips.filter(item => item.y === edge).map(item => item.s + 6));
          x.style.setProperty(edge ? '--foot-tape' : '--head-tape', `${inset}px`);
        }
        B.style.height = '0px';
        B.style.height = Math.max(x.scrollHeight, x.clientHeight) + 'px';
      }
      function Cl() {
        if ((Da?.disconnect(), (Da = null), ol(), typeof ResizeObserver > "u"))
          return;
        Da = new ResizeObserver(() => requestAnimationFrame(() => ol()));
        const x = $("#writing") || $(".readcopy"),
          B = $(".paper");
        const page = $('.paper-inner');
        (x && Da.observe(x), B && Da.observe(B), page && Da.observe(page));
      }
      const uc = (adjusting = false) => {
        const x = $(".paper .pagedeco"), preview = $('#decoPreview');
        if (x && j) {
          const art = xt(j.note);
          // Preserve the decoded artwork during slider drags, even on a
          // multi-layer page. Refresh just the selected item's presentation.
          for (const layer of [x, preview]) {
            if (!layer) continue;
            if (adjusting && layer.children[ge]) layer.children[ge].style.cssText = drawingStyle(art[ge], layer === preview);
            else layer.innerHTML = art.map(a => U(a, layer === preview)).join('');
          }
          if (!adjusting || s[art[ge].m].kind === 'strip') ol();
        }
      };
      let Dl = "pick",
        ge = 0,
        Ga = "nature",
        sn = 0;
      const gu = artGroups,
        cl = (x) => (
          Array.isArray(x.deco) || (x.deco = xt(x).map((B) => ({ ...B }))),
          x.deco
        ),
        Vn = () => {
          clearTimeout(sn);
          sn = setTimeout(wi, 220);
        },
        wi = () => {
          if (!sn) return;
          (clearTimeout(sn), (sn = 0));
          const x = j?.note;
          x && (Be(x.id) || x.deco?.length) && pa(x);
        },
        Ti = (x) => q(Math.round(x * 100)) + "%",
        xi = (x, B) =>
          x === "o"
            ? Ti(B)
            : x === "r"
              ? q(Math.round(B)) + "°"
              : q(Math.round(B)),
        fn = (x, B, dt, pt, mt, fe) =>
          `<label class="dz-row"><span>${B}</span><input type="range" data-deco="${x}" min="${dt}" max="${pt}" step="${mt}" value="${fe}" aria-label="${B}"><output>${xi(x, fe)}</output></label>`,
        dn = (x) => {
          const pos = [18, 50, 82];
          const names = u(['উপরে বাঁয়ে','উপরে মাঝে','উপরে ডানে','মাঝে বাঁয়ে','মাঝখানে','মাঝে ডানে','নিচে বাঁয়ে','নিচে মাঝে','নিচে ডানে'], ['Top left','Top center','Top right','Middle left','Center','Middle right','Bottom left','Bottom center','Bottom right']);
          return `<div class="dz-pos" role="group" aria-label="${u("অবস্থান", "Position")}">${pos.map((py, row) => pos.map((px, col) => {
            const active = Math.abs(x.x - px) < 8 && Math.abs(x.y - py) < 8;
            return `<button type="button" data-act="decoPos" data-v="${px},${py}" class="${active?'on':''}" aria-pressed="${active}" aria-label="${names[row*3+col]}"><i></i></button>`;
          }).join('')).join('')}</div>`;
        };
      function rc(x) {
        const B = xt(x),
          dt = `<div class="dz-tabs" role="tablist"><button type="button" role="tab" aria-selected="${Dl === "pick"}" data-act="decoTab" data-v="pick" class="${Dl === "pick" ? "on" : ""}">${wt("palette", 17)}${u("নকশা বাছুন", "Choose")}</button><button type="button" role="tab" aria-selected="${Dl === "tune"}" data-act="decoTab" data-v="tune" class="${Dl === "tune" ? "on" : ""}">${wt("sliders", 17)}${u("সাজান", "Adjust")} (${q(B.length)})</button></div>`;
        let pt = "";
        if (Dl === "pick")
          pt = `<div class="dz-cats">${gu.map(([mt, fe, ye]) => `<button type="button" aria-pressed="${Ga===mt}" class="dz-cat ${Ga === mt ? "on" : ""}" data-act="decoCat" data-v="${mt}">${u(fe, ye)}</button>`).join("")}</div>
        <div class="dz-grid">${n
          .filter(item => item.group === Ga)
          .map(
            (mt) =>
              `<button type="button" class="dz-item" data-act="decoAdd" data-v="${mt.id}"><span class="dzthumb${mt.kind === "strip" ? " wide" : ""}" style="background-image:${D(mt.id, "natural")}"></span><small>${k(A(mt))}</small></button>`,
          )
          .join("")}</div>`;
        else if (!B.length)
          pt = `<div class="dz-empty">${wt("palette", 40)}<p>${u("এই পাতায় এখন কোনো নকশা নেই।", "No art on this page yet.")}</p></div>`;
        else {
          const mt = B[Math.min(ge, B.length - 1)],
            fe = s[mt.m].kind === "strip";
          ((ge = Math.min(ge, B.length - 1)),
            (pt = `<div class="dz-chips">${B.map((ye, Le) => `<button type="button" class="dz-chip ${Le === ge ? "on" : ""}" data-act="decoSel" data-v="${Le}" aria-pressed="${Le === ge}" aria-label="${k(A(s[ye.m]))}"><span class="dzthumb${s[ye.m].kind === 'strip' ? ' wide' : ''}" style="background-image:${D(ye.m, ye.t)}"></span></button>`).join("")}</div>
        <p class="dz-name">${k(A(s[mt.m]))}</p>
        <div class="dz-arrange"><div id="decoPreview" class="pagedeco" aria-hidden="true">${B.map(a => U(a, true)).join('')}</div>
        ${
          fe
            ? `<div class="dz-strippos">${[
                [0, u("উপরে", "Top")],
                [50, u("মাঝে", "Middle")],
                [100, u("নিচে", "Bottom")],
              ]
                .map(
                  ([ye, Le]) =>
                    `<button type="button" data-act="decoPos" data-v="50,${ye}" aria-pressed="${Math.abs(mt.y - ye) < 8}" class="${Math.abs(mt.y - ye) < 8 ? "on" : ""}">${Le}</button>`,
                )
                .join("")}</div>`
            : dn(mt)
        }</div>
        ${fn("s", u("আকার", "Size"), fe ? 10 : 8, fe ? 90 : 130, 1, mt.s)}
        ${fn("o", u("গাঢ়ত্ব", "Strength"), 0.08, 1, 0.01, mt.o)}
        ${fe ? fn("y", u("উচ্চতা", "Height"), 0, 100, 1, mt.y) : `${fn("x", u("বাঁ ↔ ডান", "Left ↔ Right"), -10, 110, 1, mt.x)}${fn("y", u("উপর ↕ নিচ", "Top ↕ Bottom"), -10, 110, 1, mt.y)}${fn("r", u("ঘোরান", "Rotate"), -180, 180, 1, mt.r)}`}
        <div class="dz-tones" role="group" aria-label="${u("রং", "Color")}">${h.map((ye) => `<button type="button" data-act="decoTone" data-v="${ye}" aria-pressed="${mt.t === ye}" class="dz-tone ${mt.t === ye ? "on" : ""}" style="--c:${sl[ye].b};--c2:${sl[ye].c}" aria-label="${u(sl[ye].bn, sl[ye].en)}"></button>`).join("")}</div>
        <div class="dz-actions"><button type="button" class="secondary" data-act="decoFlip">${wt("shuffle", 17)}${u("উল্টে দিন", "Flip")}</button>${B.length > 1 && ge > 0 && !fe ? `<button type="button" class="secondary" data-act="decoCover">${wt("frame", 17)}${u("কভার করুন", "Set cover")}</button>` : `<button type="button" class="secondary" data-act="decoDup">${wt("copy", 17)}${u("আরেকটি", "Duplicate")}</button>`}<button type="button" class="secondary danger" data-act="decoDel">${wt("trash", 17)}${u("সরান", "Remove")}</button></div>
        <p class="dz-hint">${u("যুক্ত করা প্রথম মূল নকশাটি সূচিপত্রে কভার ছবি হিসেবে দেখাবে।", "The primary design appears as the cover image in the index.")}</p>`));
        }
        const reset = Array.isArray(x.deco) && X.pageArt ? $e('decoAuto', u('স্বয়ংক্রিয় নকশা', 'Auto art'), 'shuffle', '', 'plainbtn') : '';
        const clear = B.length > (Dl === 'tune' ? 1 : 0) ? $e('decoClear', u('সব মুছুন', 'Clear all'), 'x', '', 'plainbtn danger') : '';
        return dt + pt + (reset || clear ? `<div class="dz-foot">${reset}${clear}</div>` : '');
      }
      function Ya(x = !1) {
        const B = $("#decoBody"),
          dt = $(".sheet", K);
        if (!B || !j) return;
        const pt = x ? 0 : dt.scrollTop;
        const left = B.querySelector('.dz-cats')?.scrollLeft || 0;
        B.innerHTML = rc(j.note);
        const cats = B.querySelector('.dz-cats');
        if(cats) {
          cats.scrollLeft = left;
          const active = cats.querySelector('.on');
          if(active && active.offsetLeft+active.offsetWidth > left+cats.clientWidth) cats.scrollLeft = active.offsetLeft+active.offsetWidth-cats.clientWidth+5;
          if(active && active.offsetLeft < left) cats.scrollLeft = active.offsetLeft;
        }
        const chip = B.querySelector('.dz-chip.on');
        if (chip) chip.parentElement.scrollLeft = chip.offsetLeft - (chip.parentElement.clientWidth - chip.offsetWidth) / 2;
        dt.scrollTop = pt;
      }
      function Ai() {
        const x = $(".paper"),
          B = $(".pagedeco"),
          dt = j && xt(j.note)[ge];
        if (!x || !B || !dt) return;
        const pt = (dt.y / 100) * B.offsetHeight;
        x.scrollTo({
          top: Math.max(0, pt - 140),
          behavior: bl() ? "auto" : "smooth",
        });
      }
      function Va(x = !1, B = !1) {
        (uc(), Ya(B), Vn(), x && setTimeout(Ai, 40));
      }
      function Ol() {
        j &&
          (re(),
          (ge = 0),
          (Dl = j.note.deco?.length ? "tune" : "pick"),
          Ot(
            u("পাতার নকশা", "Page art"),
            `<div id="decoBody">${rc(j.note)}</div>`,
            null,
            "",
            wi,
          ),
          K.classList.add("clear"),
          $(".sheet", K)?.classList.add("peek"));
      }
      const Oa = () => {
          const x = cl(j.note);
          return x[Math.min(ge, x.length - 1)];
        },
        Ei = {
          deco: Ol,
          decoTab: (x) => {
            ((Dl = x), Ya(!0), x === "tune" && Ai());
          },
          decoCat: (x) => {
            ((Ga = x), Ya());
          },
          decoAdd: (x) => {
            const B = cl(j.note);
            if (B.length >= 16) {
              Pt(u("এক পাতায় সর্বোচ্চ ১৬টি নকশা", "Up to 16 designs per page"));
              return;
            }
            const dt = s[x],
              pt = B.length,
              spots = dt.group === 'corner' ? [lt[2], lt[0], lt[1], lt[3]] : lt,
              mt = spots.find(p => !B.some(a => s[a.m].kind !== 'strip' && Math.abs(p.x-a.x)<23 && Math.abs(p.y-a.y)<25)) || spots[pt % spots.length],
              fe = B.some((ye) => s[ye.m].kind === "strip" && ye.y < 50);
            (dt.kind === "strip"
              ? (B.push({
                  m: x,
                  x: 50,
                  y: fe ? 100 : 0,
                  s: 40,
                  o: 0.98,
                  r: 0,
                  f: 0,
                  t: "natural",
                }),
                (ge = B.length - 1))
              : (B.unshift({
                  m: x,
                  x: mt.x,
                  y: Math.min(mt.y, 88),
                  s: dt.group === 'corner' ? 36 : 39,
                  o: 1,
                  r: dt.group === 'corner' && mt.y < 50 ? 180 : mt.r,
                  f: dt.group === 'corner' && ((mt.x > 50) === (mt.y > 50)) ? 1 : 0,
                  t: "natural",
                }),
                (ge = 0)),
              (Dl = "tune"),
              Va(!0, !0));
          },
          decoSel: (x) => {
            ((ge = Number(x) || 0), Ya(), Ai());
          },
          decoPos: (x) => {
            const [B, dt] = x.split(",").map(Number),
              pt = Oa();
            pt && (s[pt.m].kind !== "strip" && (pt.x = B), (pt.y = dt), Va(!0));
          },
          decoTone: (x) => {
            const B = Oa();
            B && sl[x] && ((B.t = x), Va());
          },
          decoFlip: () => {
            const x = Oa();
            x && ((x.f = x.f ? 0 : 1), Va());
          },
          decoCover: () => {
            const x = cl(j.note),
              B = Math.min(ge, x.length - 1);
            if (B <= 0) return;
            const [dt] = x.splice(B, 1);
            (x.unshift(dt),
              (ge = 0),
              Va(),
              Pt(u("কভার ছবি হিসেবে সেট করা হয়েছে", "Set as cover image")));
          },
          decoDup: () => {
            const x = cl(j.note),
              B = Oa();
            !B ||
              x.length >= 16 ||
              (x.push({
                ...B,
                x: Math.min(110, B.x + 14),
                y: Math.min(110, B.y + 12),
              }),
              (ge = x.length - 1),
              Va(!0));
          },
          decoDel: () => {
            const x = cl(j.note);
            (x.splice(Math.min(ge, x.length - 1), 1),
              (ge = Math.max(0, ge - 1)),
              !x.length && (Dl = 'pick'),
              Va(false, !x.length));
          },
          decoClear: () => {
            ((j.note.deco = []), (ge = 0), (Dl = 'pick'), Va(false, true));
          },
          decoAuto: () => {
            if (X.pageArt) ((j.note.deco = null), (ge = 0), Va());
          },
        };
      function vu() {
        (la(Ei),
          K.addEventListener("input", (x) => {
            const B = x.target.dataset?.deco;
            if (!B || !j) return;
            const dt = Oa();
            if (!dt) return;
            dt[B] = Number(x.target.value);
            const pt = x.target.nextElementSibling;
            if (B === 'x' || B === 'y') {
              for (const button of K.querySelectorAll('[data-act=decoPos]')) {
                const [px, py] = button.dataset.v.split(',').map(Number);
                const active = (s[dt.m].kind === 'strip' || Math.abs(dt.x - px) < 8) && Math.abs(dt.y - py) < 8;
                button.classList.toggle('on', active);
                button.setAttribute('aria-pressed', String(active));
              }
            }
            (pt && (pt.textContent = xi(B, dt[B])), uc(true), Vn());
          }));
      }
      return {
        clean: J,
        layer: Ke,
        fit: ol,
        watch: Cl,
        refresh: uc,
        boot: vu,
        openDeco: Ol,
        coverThumb: me,
        decoOf: xt,
        flush: wi,
      };
    })(),
    Et = () => X.lang === "en",
    u = (n, c) => (Et() ? c : n),
    q = (n, c = !1) => Et() && !c ? String(n) : numbers(n),
    ft = (n) => String(n).replace(/[০-৯]/g, (c) => "০১২৩৪৫৬৭৮৯".indexOf(c)),
    W = (n) =>
      String(n ?? "")
        .normalize("NFC")
        .toLowerCase()
        .trim(),
    zt = (n) => `${n.getFullYear()}-${kt(n.getMonth() + 1)}-${kt(n.getDate())}`,
    Mt = (n) => {
      const [c, r, s] = String(n).split("-").map(Number);
      return new Date(c, r - 1, s, 12);
    },
    Kt = (n) =>
      typeof n == "string" && /^\d{4}-\d\d-\d\d$/.test(n) && zt(Mt(n)) === n,
    st = () => currentDay(X.zone),
    ee = (n, c) => {
      const r = Mt(n);
      return (r.setDate(r.getDate() + c), zt(r));
    },
    ae = (n) => n.slice(0, 7) + "-01",
    Ee = (n, c) => {
      const r = Mt(ae(n));
      return (r.setMonth(r.getMonth() + c), zt(r));
    },
    O =
      "জানুয়ারি ফেব্রুয়ারি মার্চ এপ্রিল মে জুন জুলাই আগস্ট সেপ্টেম্বর অক্টোবর নভেম্বর ডিসেম্বর".split(
        " ",
      ),
    et = "রবিবার সোমবার মঙ্গলবার বুধবার বৃহস্পতিবার শুক্রবার শনিবার".split(" "),
    vt =
      "January February March April May June July August September October November December".split(
        " ",
      ),
    Gt = "Sunday Monday Tuesday Wednesday Thursday Friday Saturday".split(" "),
    Jt = new Map();
  function v(n, c = "full", r = X.lang) {
    if (!Kt(n)) return "";
    const s = Mt(n),
      h = r === "en",
      y = { day: "numeric", month: "long", year: "numeric" };
    (c === "full" && (y.weekday = "long"),
      c === "month" && delete y.day,
      c === "short" && delete y.year);
    try {
      const R = c + r;
      Jt.has(R) || Jt.set(R, new Intl.DateTimeFormat(h ? "en-GB" : "bn-BD", y));
      const D = Jt.get(R).format(s);
      if (h || /[অ-৿]/.test(D)) return h ? D : q(D, !0);
    } catch {}
    const A = [
      c === "full" ? (h ? Gt : et)[s.getDay()] + "," : "",
      y.day ? s.getDate() : "",
      (h ? vt : O)[s.getMonth()],
      y.year ? s.getFullYear() : "",
    ]
      .filter(Boolean)
      .join(" ");
    return h ? A : q(A, !0);
  }
  function Z(n) {
    const c = dateAt(n, X.zone);
    return wallTime(c.getUTCHours(), c.getUTCMinutes());
  }
  function wallTime(r, minutes) {
    const s = Et()
        ? r < 12
          ? "AM"
          : "PM"
        : r < 5
          ? "রাত"
          : r < 12
            ? "সকাল"
            : r < 15
              ? "দুপুর"
              : r < 18
                ? "বিকেল"
                : r < 20
                  ? "সন্ধ্যা"
                  : "রাত",
      raw = (X.twentyFour ? kt(r) : r % 12 || 12) + ":" + kt(minutes),
      h = X.bengali ? numbers(raw) : raw;
    if (X.twentyFour) return h;
    return Et() ? h + " " + s : s + " " + h;
  }
  const tt = (n) => n.day || currentDay(X.zone, n.created),
    $t = (n, c = !0) => {
      if (!Kt(n)) return "";
      const [r, s, h] = n.split("-");
      return q(h + "/" + s + (c ? "/" + r : ""));
    },
    Dt = (n) => (Kt(n) ? (Et() ? Gt : et)[Mt(n).getDay()] : ""),
    ta = (n) =>
      n === st()
        ? u("আজ", "Today")
        : n === ee(st(), -1)
          ? u("গতকাল", "Yesterday")
          : $t(n, n.slice(0, 4) !== st().slice(0, 4)),
    ce = (n) =>
      u(
        ["মনের অবস্থা", "মন খারাপ", "অস্থির", "মোটামুটি", "ভালো", "দারুণ"][n],
        ["Mood", "Sad", "Uneasy", "Okay", "Good", "Happy"][n],
      ),
    ci = [
      ["personal", "ব্যক্তিগত", "Personal", "smile", "আজ যা মনে এল:\\n"],
      ["diary", "ডায়েরি", "Diary", "book", "আজকের দিন:\\nসবচেয়ে ভালো মুহূর্ত:\\n"],
      [
        "study",
        "পড়াশোনা",
        "Study",
        "read",
        "বিষয়:\\nমূল পয়েন্ট:\\nপ্রশ্ন ও পুনরালোচনা:\\n",
      ],
      ["work", "কাজ", "Work", "meeting", "লক্ষ্য:\\nকরণীয়:\\nফলো-আপ:\\n"],
      [
        "ideas",
        "ভাবনা",
        "Ideas",
        "idea",
        "ভাবনাটা:\\nকেন গুরুত্বপূর্ণ:\\nপ্রথম পদক্ষেপ:\\n",
      ],
      [
        "travel",
        "ভ্রমণ",
        "Travel",
        "travel",
        "গন্তব্য:\\nযা দেখলাম:\\nযা মনে রাখব:\\n",
      ],
      [
        "health",
        "স্বাস্থ্য",
        "Health",
        "pill",
        "ঘুম:\\nপানি:\\nব্যায়াম:\\nশরীর কেমন:\\n",
      ],
      ["finance", "অর্থ", "Finance", "wallet", "আয়:\\nব্যয়:\\nসঞ্চয়:\\n"],
      ["recipes", "রান্না", "Recipes", "recipe", "উপকরণ:\\nপ্রণালি:\\nমন্তব্য:\\n"],
      [
        "goals",
        "লক্ষ্য",
        "Goals",
        "goal",
        "লক্ষ্য:\\nকেন চাই:\\nধাপ:\\nসময়সীমা:\\n",
      ],
      [
        "quotes",
        "উক্তি ও কবিতা",
        "Quotes & poetry",
        "quote",
        "পঙ্ক্তি বা উক্তি:\\nলেখক:\\nকেন ভালো লাগল:\\n",
      ],
      [
        "memories",
        "স্মৃতি",
        "Memories",
        "camera",
        "কবে, কোথায়:\\nকারা ছিল:\\nযা মনে আছে:\\n",
      ],
      ["dreams", "স্বপ্ন", "Dreams", "moon", "স্বপ্নের গল্প:\\nযা অনুভব করলাম:\\n"],
      [
        "gratitude",
        "কৃতজ্ঞতা",
        "Gratitude",
        "heart",
        "আজ যে তিনটির জন্য কৃতজ্ঞ:\\n১.\\n২.\\n৩.\\n",
      ],
      [
        "projects",
        "প্রকল্প",
        "Projects",
        "folder",
        "প্রকল্প:\\nঅগ্রগতি:\\nপরের কাজ:\\n",
      ],
      ["shopping", "কেনাকাটা", "Shopping", "cart", "কেনার তালিকা:\\n"],
    ],
    qi = (n) =>
      String(n || "")
        .replace(
          /\\n/g,
          `
`,
        )
        .split(
          `
`,
        )
        .map((c) => "<p>" + (k(c) || "<br>") + "</p>")
        .join(""),
    Qa = {
      joyful: {
        l: 5,
        e: "😄",
        bn: "আনন্দিত",
        en: "Joyful",
        s: "<path d='M8 10q1-1.6 2 0M14 10q1-1.6 2 0'/><path d='M7.5 13.5h9a4.5 4.5 0 0 1-9 0Z'/>",
      },
      happy: {
        l: 4,
        e: "🙂",
        bn: "খুশি",
        en: "Happy",
        s: "<path d='M9 10h.01M15 10h.01M8.5 14q3.5 3 7 0'/>",
      },
      calm: {
        l: 4,
        e: "😌",
        bn: "শান্ত",
        en: "Calm",
        s: "<path d='M7.5 10.5q1.5 1.2 3 0M13.5 10.5q1.5 1.2 3 0M9.5 15q2.5 1.2 5 0'/>",
      },
      grateful: {
        l: 5,
        e: "🙏",
        bn: "কৃতজ্ঞ",
        en: "Grateful",
        s: "<path d='M7.5 11q1.5-1.8 3 0M13.5 11q1.5-1.8 3 0M8.5 14q3.5 3.5 7 0'/><circle cx='6.5' cy='13.5' r='.9' fill='currentColor' stroke='none' opacity='.4'/><circle cx='17.5' cy='13.5' r='.9' fill='currentColor' stroke='none' opacity='.4'/>",
      },
      loved: {
        l: 5,
        e: "😍",
        bn: "ভালোবাসায় ভরা",
        en: "Loved",
        s: "<path d='M10 11.5 8.6 10.1a1.2 1.2 0 0 1 1.7-1.7l.7.7.7-.7a1.2 1.2 0 0 1 1.7 1.7ZM8.5 15q3.5 3 7 0M15.2 9.2h.01'/>",
      },
      excited: {
        l: 5,
        e: "🤩",
        bn: "উচ্ছ্বসিত",
        en: "Excited",
        s: "<path d='M8.5 9.5v2M15.5 9.5v2M8 14h8a4 4 0 0 1-8 0Z'/>",
      },
      neutral: {
        l: 3,
        e: "😐",
        bn: "মোটামুটি",
        en: "Okay",
        s: "<path d='M9 10h.01M15 10h.01M9 15h6'/>",
      },
      surprised: {
        l: 3,
        e: "😮",
        bn: "অবাক",
        en: "Surprised",
        s: "<path d='M9 10h.01M15 10h.01'/><ellipse cx='12' cy='15' rx='1.6' ry='2'/>",
      },
      tired: {
        l: 2,
        e: "😴",
        bn: "ক্লান্ত",
        en: "Tired",
        s: "<path d='M7.5 10.5h3M13.5 10.5h3M9.5 15.5q2.5-1.2 5 0'/>",
      },
      anxious: {
        l: 2,
        e: "😰",
        bn: "দুশ্চিন্তায়",
        en: "Anxious",
        s: "<path d='M9 10.5h.01M15 10.5h.01M8 15.5q1.3-1.5 2.7 0t2.6 0 2.7 0'/>",
      },
      sad: {
        l: 1,
        e: "😢",
        bn: "মন খারাপ",
        en: "Sad",
        s: "<path d='M9 10.5h.01M15 10.5h.01M8.5 16q3.5-3 7 0'/>",
      },
      angry: {
        l: 1,
        e: "😠",
        bn: "রাগান্বিত",
        en: "Angry",
        s: "<path d='M7.5 8.5l3 1.4M16.5 8.5l-3 1.4M9 11.5h.01M15 11.5h.01M9 16q3-2 6 0'/>",
      },
      unwell: {
        l: 1,
        e: "🤒",
        bn: "অসুস্থ",
        en: "Unwell",
        s: "<path d='M8 9.5l2 2m0-2-2 2M14 9.5l2 2m0-2-2 2M9 15.5q1.5-1 3 0t3 0'/>",
      },
    },
    Qi = (n, c = 32) =>
      `<svg aria-hidden="true" width="${c}" height="${c}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9.5"/>${Qa[n]?.s || ""}</svg>`,
    fl = (n) =>
      Qa[n.face] && Qa[n.face].l === n.mood
        ? n.face
        : ["", "sad", "anxious", "neutral", "happy", "joyful"][n.mood] || "",
    _i = (n) => {
      const c = fl(n);
      return c ? Qi(c, 17) : "";
    },
    Zi = (n) => {
      const c = Qa[fl(n)];
      return c ? u(c.bn, c.en) : ce(n.mood);
    },
    Qc = [
      "pen",
      "book",
      "star",
      "heart",
      "idea",
      "leaf",
      "tree",
      "mountain",
      "wave",
      "sun",
      "moon",
      "cloud",
      "rain",
      "snow",
      "wind",
      "bolt",
      "flame",
      "coffee",
      "food",
      "music",
      "headphones",
      "camera",
      "palette",
      "plane",
      "bike",
      "run",
      "dumbbell",
      "pill",
      "wallet",
      "cart",
      "gift",
      "key",
      "globe",
      "gem",
      "bookmark",
      "compass",
      "bed",
      "umbrella",
      "paw",
      "mosque",
      "lantern",
      "sparkle",
      "goal",
      "travel",
      "recipe",
      "meeting",
      "home",
      "shield",
    ],
    ui = (n) => Oe(n)?.name || "",
    Oe = (n) => T.books.find((c) => c.id === n),
    Be = (n) => T.notes.find((c) => c.id === n),
    dl = (n) => T.tags.find((c) => c.id === n),
    Ao = () => Oe(X.book) || T.books[0],
    $a = (n) =>
      n.title.trim() || (n.day ? $t(n.day) : u("শিরোনামহীন", "Untitled")),
    je = (n) => q(n) + u("টি লেখা", n === 1 ? " entry" : " entries"),
    hl = (n, c, r) => (c.includes(n) ? n : r),
    wn = (n, c = 1e6) => (typeof n == "string" ? n.slice(0, c) : ""),
    Fa = (n, c) => Object.prototype.hasOwnProperty.call(n, c),
    Yl = (n) =>
      typeof n == "string" &&
      /^[A-Za-z0-9_-]{1,80}$/.test(n) &&
      !Fa(Object.prototype, n),
    pl = () =>
      window.crypto?.getRandomValues
        ? "d" +
          Array.from(crypto.getRandomValues(new Uint8Array(12)), (n) =>
            n.toString(16).padStart(2, "0"),
          ).join("")
        : "d" + Date.now().toString(36) + Math.random().toString(36).slice(2),
    Tn = [
      "আজকের কোন ছোট্ট ঘটনাটি মনে রেখে দিতে ইচ্ছে করছে?",
      "আজ কাকে ধন্যবাদ বলতে ইচ্ছে করছে? কেন?",
      "নিজের জন্য আজ কী করেছ?",
      "শেষ কবে প্রাণ খুলে হেসেছিলে? সেই মুহূর্তটা লিখে রাখো।",
      "আজকের দিনটা যদি একটা রং হতো, কী রং হতো?",
      "এক বছর আগের তুমি আজকের তোমাকে দেখে কী বলতে?",
      "মনের কোন কথাটা আজ কাউকে বলা হয়নি?",
      "শৈশবের কোন গন্ধটা আজও মনে পড়ে?",
      "তোমার প্রিয় জানালা দিয়ে কী দেখা যায়?",
      "সম্প্রতি কোন সিদ্ধান্তটা নিতে সাহস লেগেছে?",
      "আজ কী শিখলে, যা গতকালও জানতে না?",
      "একটা নতুন অভ্যাস গড়তে চাইলে কী দিয়ে শুরু করবে?",
      "আজকের কোন মুহূর্তে সবচেয়ে শান্তি পেয়েছ?",
      "নিজের ছোট্ট একটা জয়ের গল্প লেখো।",
      "কোন চিঠিটা আজও লেখা হয়নি? প্রথম লাইনটা লেখো।",
      "কোন কাজটি করতে গেলে সময়ের হিসাব থাকে না?",
      "আজ শোনা কোন কথাটা বারবার মনে পড়ছে?",
      "কোন ভুলটা তোমাকে নতুন পথ দেখিয়েছে?",
      "প্রিয় একটা গানের সঙ্গে জড়িয়ে থাকা স্মৃতির কথা লেখো।",
      "আজ সারাদিনে আকাশের রং কীভাবে বদলেছে?",
      "ব্যস্ততার ভিড়ে কোন জিনিসটার জন্য সময় রাখতে চাও?",
      "নিজেকে একটু বেশি ভালোবাসতে কী করা যায়?",
      "কোন ভয়টা আস্তে আস্তে কাটিয়ে উঠছ?",
      "কী ছেড়ে দিতে পারলে মনটা হালকা লাগবে?",
      "আজ কার সঙ্গে এক কাপ চা খেতে ইচ্ছে করছে?",
      "একটা আদর্শ ছুটির সকাল তোমার কাছে কেমন?",
      "এই মুহূর্তে চারপাশের পাঁচটি শব্দের কথা লেখো।",
      "নিজের কোন গুণটা তোমার সবচেয়ে প্রিয়?",
      "বাড়ি বলতে প্রথমে কোন ছবিটা মনে আসে?",
      "কোন বইটা তোমার ভাবনা বদলে দিয়েছে?",
      "আজকের ক্লান্তিটুকু যদি কথা বলতে পারত, কী বলত?",
      "ছোটবেলার তোমাকে কী উপহার দিতে চাও?",
      "এখন সবচেয়ে বেশি কীসের অপেক্ষায় আছ?",
      "আগামীকাল একটা কাজ একটু অন্যভাবে করলে সেটা কী হবে?",
      "জীবনের কোন সাধারণ আনন্দটা অমূল্য মনে হয়?",
      "কোন মানুষটির কাছে তুমি মন খুলে কথা বলতে পারো?",
      "আজকের দিনটা নিয়ে চার লাইনের একটা কবিতা লেখো।",
      "কোন স্বপ্নটা এতদিন নিজের কাছে লুকিয়ে রেখেছ?",
      "কবে শেষবার প্রথমবারের মতো কিছু করেছিলে?",
      "মনের ভেতর এই মুহূর্তে কেমন আবহাওয়া?",
      "এই সপ্তাহে অন্যের জন্য কী করতে চাও?",
      "আজকের সবচেয়ে বড় চমক কী ছিল?",
      "একটি পুরোনো ছবির পেছনের গল্প লিখে রাখো।",
      "একদিনের জন্য কোথায় হারিয়ে যেতে চাও?",
      "অপেক্ষা করতে করতে কী শিখেছ?",
      "কী নিয়ে তোমার ভাবনা ইদানীং বদলেছে?",
      "আজ নিজের শরীরটা কী বলতে চাইছে?",
      "কোন কথাটা আজ নিজের কাছেই স্বীকার করতে চাও?",
      "আজকের দিনটার নাম দিলে কী নাম দেবে?",
      "একটা ইচ্ছে পূরণের জন্য ছোট্ট কোন পদক্ষেপটা নেওয়া যায়?",
      "কাছের কারও কোন অভ্যাসটা তোমার খুব ভালো লাগে?",
      "প্রিয় ঋতুর একটা দুপুর কেমন কাটে?",
      "একটা পুরোনো পথের কথা লেখো, যেখান দিয়ে আর হাঁটা হয় না।",
      "কোন স্মৃতিটা আজ হঠাৎ ফিরে এল?",
      "নিজের কোন চেষ্টাটুকুর জন্য তুমি গর্বিত?",
      "কী পেলে আজকের সন্ধ্যাটা আরও সুন্দর হতো?",
      "কার কাছ থেকে পাওয়া কোন পরামর্শটা আজও মনে রেখেছ?",
      "এক বছর পরের তোমাকে আজকের কোন কথাটা জানাতে চাও?",
      "কোন কাজে আরেকটু ধৈর্য ধরতে চাও?",
      "আজ না বলতে পেরে কেমন লেগেছে?",
      "মন খারাপের দিনে কোন ছোট্ট কাজটা তোমাকে সামলে নেয়?",
      "কোন জিনিসটা না থাকলে তার দাম বুঝতে না?",
      "আগামী সকালে চোখ খুলে কী মনে করতে চাও?",
      "নিজের জীবনের কোন গল্পটা অন্যকে শোনাতে ইচ্ছে করে?",
      "এই মাসের বাকি দিনগুলো কীভাবে কাটাতে চাও?",
      "যে কথাটা শুনতে চাও, সেটা নিজেকেই লিখে দাও।",
    ],
    rr = [
      "What small moment from today would you like to keep?",
      "Who would you like to thank and why?",
      "What did you do just for yourself today?",
      "When did you last laugh out loud?",
      "What color was your day?",
      "What would you tell yourself a year ago?",
      "What did you leave unsaid today?",
      "Describe a scent from your childhood.",
      "What do you see from your favorite window?",
      "What recently took courage?",
      "What did you learn today?",
      "Which new habit would you like to start?",
      "Where did you find peace today?",
      "Celebrate a small win in writing.",
      "Write the first line of a letter you never sent.",
      "When do you lose track of time?",
      "What words are still on your mind?",
      "When did a mistake show you a new path?",
      "Describe a memory that a song brings back.",
      "How did the sky change today?",
      "What deserves a little more of your time?",
      "How can you be kinder to yourself?",
      "What fear is getting smaller?",
      "What are you ready to let go of?",
      "Who would you invite for tea today?",
      "Describe a perfect morning off.",
      "Listen closely. Write down five sounds.",
      "What do you love about yourself?",
      "What does home look like to you?",
      "Which book changed your perspective?",
      "If your tiredness could speak, what would it say?",
      "What would you give your younger self?",
      "What are you looking forward to?",
      "What will you do differently tomorrow?",
      "What ordinary joy is priceless to you?",
      "Who can you be completely honest with?",
      "Write a four-line poem about today.",
      "What dream have you kept to yourself?",
      "When did you last try something new?",
      "Describe the weather inside your mind.",
      "How can you help someone this week?",
      "What surprised you today?",
      "Tell the story behind an old photo.",
      "Where would you go for just one day?",
      "What has waiting taught you?",
      "What have you changed your mind about?",
      "What is your body asking for?",
      "What would you like to admit to yourself?",
      "Give today a title.",
      "Take one small step toward a wish. What is it?",
      "What habit do you love in someone close?",
      "Describe an afternoon in your favorite season.",
      "Remember a path you no longer walk.",
      "Which memory came back unexpectedly today?",
      "What effort are you proud of?",
      "What would make this evening sweeter?",
      "What advice have you held onto?",
      "What should your future self know about today?",
      "Where could you use more patience?",
      "How did it feel to say no?",
      "What helps on a sad day?",
      "What would you miss if it were gone?",
      "What would you like to remember tomorrow morning?",
      "Which of your stories would you like to share?",
      "How would you like to spend the rest of this month?",
      "Write the words you wish you could hear.",
    ],
    ri = (n) =>
      Math.abs(
        Math.floor(
          Date.UTC(Mt(n).getFullYear(), Mt(n).getMonth(), Mt(n).getDate()) / G,
        ),
      ) % Tn.length,
    Ll = (n) => (Et() ? rr : Tn)[n] || Tn[0],
    ze = (n) =>
      `<span contenteditable="false" data-tick="${n ? 1 : 0}" role="checkbox" aria-checked="${n ? "true" : "false"}" aria-label="${u("কাজ শেষ", "Completed")}" tabindex="0"></span>`,
    ml = (n) => {
      try {
        const c = new URL(n);
        return ["http:", "https:", "mailto:"].includes(c.protocol)
          ? c.href
          : "";
      } catch {
        return "";
      }
    },
    ea = (n) =>
      /^(#[0-9a-f]{3,8}|rgba?\([\d.,% ]+\)|transparent)$/i.test(n || "")
        ? n
        : "",
    sr = new Set(
      "P DIV BR B STRONG I EM U S STRIKE H1 H2 H3 BLOCKQUOTE UL OL LI SPAN MARK FONT A HR FIGURE FIGCAPTION IMG SUB SUP".split(
        " ",
      ),
    );
  function Eo(n) {
    if (!n) return "";
    const c = document.createElement("template");
    typeof n == "string" && (c.innerHTML = n);
    function r(h, y) {
      if (h.nodeType === 3) return k(h.nodeValue);
      if (
        h.nodeType !== 1 ||
        h.namespaceURI !== "http://www.w3.org/1999/xhtml" ||
        y > 80
      )
        return "";
      const A = h.tagName;
      if (
        [
          "SCRIPT",
          "STYLE",
          "TEMPLATE",
          "IFRAME",
          "OBJECT",
          "LINK",
          "META",
          "NOSCRIPT",
        ].includes(A)
      )
        return "";
      if (A === "SPAN" && h.hasAttribute("data-tick"))
        return ze(h.dataset.tick === "1");
      if (A === "IMG")
        return Yl(h.dataset.photo)
          ? `<img data-photo="${h.dataset.photo}" alt="${k(wn(h.getAttribute("alt"), 300))}" loading="lazy">`
          : "";
      if (A === "HR") {
        const Ut = h.getAttribute("data-deco") || "";
        return /^washi-(pink|mint|sky|sun|lilac)$/.test(Ut)
          ? `<hr data-deco="${Ut}">`
          : "<hr>";
      }
      if (A === "BR") return "<br>";
      const R = Array.from(h.childNodes, (Ut) => r(Ut, y + 1)).join("");
      if (!sr.has(A)) return R;
      let D = "",
        Y = A === "FONT" ? "span" : A.toLowerCase();
      if (A === "A") {
        const Ut = ml(h.getAttribute("href"));
        if (!Ut) return R;
        D = ` href="${k(Ut)}" target="_blank" rel="noopener noreferrer"`;
      }
      (A === "FIGURE" && (D = ' contenteditable="false"'),
        (A === "DIV" || A === "P") &&
          /^(sticky-(yellow|pink|mint|sky|lilac)|clip)$/.test(
            h.getAttribute("data-deco") || "",
          ) &&
          (D += ` data-deco="${h.getAttribute("data-deco")}"`));
      const J = h.style,
        U = [],
        lt = ea(J.color) || ea(h.getAttribute("color"));
      (lt && U.push("color:" + lt),
        ea(J.backgroundColor) &&
          U.push("background-color:" + J.backgroundColor),
        J.fontStyle === "italic" && U.push("font-style:italic"),
        ["bold", "700", "800", "900"].includes(J.fontWeight) &&
          U.push("font-weight:bold"));
      const N = J.textDecorationLine || J.textDecoration;
      /^(underline|line-through|underline line-through)$/.test(N) &&
        U.push("text-decoration:" + N);
      const St = J.textAlign || h.getAttribute("align");
      return (
        ["left", "center", "right", "justify"].includes(St) &&
          U.push("text-align:" + St),
        /^(1\.5|3|4\.5|6)em$/.test(J.marginLeft) &&
          U.push("margin-left:" + J.marginLeft),
        U.length && (D += ` style="${U.join(";")}"`),
        `<${Y}${D}>${R}</${Y}>`
      );
    }
    const s = typeof n == "string" ? c.content : n;
    return Array.from(s.childNodes, (h) => r(h, 0)).join("");
  }
  const _c = new WeakMap();
  function Ui(n) {
    const c = document.createElement("template");
    return (
      (c.innerHTML = n
        .replace(/<br>|<hr\b[^>]*>|<\/(?:div|p|h[123]|li|blockquote|figcaption|figure)>/gi, '\n')
        // A contenteditable often starts with bare text, then a block on Enter.
        .replace(/([^\n])(?=<(?:div|p|h[123]|li|blockquote|figcaption|figure)\b)/gi, '$1\n')
        .replace(/<span [^>]*data-tick="([01])"[^>]*><\/span>/g, (r, s) =>
          s === "1" ? "[x] " : "[ ] ",
        )),
      c.content.textContent
        .replace(/\u00a0/g, " ")
        .replace(
          /\n{3,}/g,
          `

`,
        )
        .trim()
    );
  }
  function si(n) {
    let c = _c.get(n);
    return (
      (!c || c.html !== n.html) &&
        ((c = { html: n.html, copy: Ui(n.html) }), _c.set(n, c)),
      c.copy
    );
  }
  const Vl = (n) =>
      [si(n), n.thanks, n.highlight, n.weather].filter(Boolean).join(`
`),
    Nl = (n) =>
      n
        .replace(/\[[x ]\]/g, " ")
        .trim()
        .split(/\s+/u)
        .filter(Boolean).length,
    xn = (n) => Nl(Vl(n)),
    Xl = (n) =>
      Array.from(n.matchAll(/data-photo="([a-zA-Z0-9_-]+)"/g), (c) => c[1]);
  function fi(n = m) {
    for (const c of nt("img[data-photo]", n)) {
      const r = T?.photos[c.dataset.photo];
      (r && !c.getAttribute("src") && (c.src = r),
        c.alt || (c.alt = u("লেখার ছবি", "Entry photo")));
      if (r && c.closest('.copy')) {
        c.tabIndex = 0;
        c.setAttribute('role','button');
        c.setAttribute('aria-haspopup','dialog');
      }
    }
  }
  function An(n, c = {}) {
    return {
      id: pl(),
      book: n,
      folder: "",
      title: "",
      html: "",
      created: Date.now(),
      updated: Date.now(),
      day: "",
      pin: !1,
      star: !1,
      archived: !1,
      trash: 0,
      tags: [],
      label: "",
      art: "",
      mood: 0,
      face: "",
      energy: 0,
      feeling: "",
      weather: "",
      thanks: "",
      highlight: "",
      prompt: -1,
      capsule: "",
      deco: null,
      ...c,
    };
  }
  function zo() {
    const n = [
        {
          id: "journal",
          name: "আমার ডায়েরি",
          icon: "quill",
          cover: "brown",
          private: !1,
          folders: [],
        },
        {
          id: "ideas",
          name: "ভাবনার খাতা",
          icon: "sprig",
          cover: "green",
          private: !1,
          folders: [{ id: "trips", name: "ভ্রমণ" }],
        },
        {id: 'travel', name: 'ভ্রমণকথা', icon: 'peaks', cover: 'navy', private: false, folders: []},
        {id: 'poems', name: 'গল্প ও কবিতা', icon: 'bloom', cover: 'burgundy', private: false, folders: []},
      ],
      c = [
        { id: "life", name: "দিনযাপন", color: E[0] },
        { id: "nature", name: "প্রকৃতি", color: E[2] },
        { id: "trip", name: "ভ্রমণ", color: E[4] },
        { id: "dream", name: "স্বপ্ন", color: E[5] },
      ];
    return {
      schema: yt,
      prefs: { ...P, book: n[0].id },
      books: n,
      tags: c,
      notes: [],
      photos: {},
    };
  }
  function En(n) {
    const c = () => {
      throw Error(
        u(
          "ফাইলের তথ্য বা সংস্করণ সঠিক নয়।",
          "Invalid data or unsupported version.",
        ),
      );
    };
    ((!n || typeof n != "object") && c(),
      n.schema === 1 &&
        (n = {
          ...n,
          schema: 2,
          books: n.books || n.notebooks,
          photos: n.photos || {},
          tags: n.tags || [],
          prefs: n.prefs || n.settings,
        }),
      (n.schema !== yt ||
        !Array.isArray(n.books) ||
        !n.books.length ||
        !Array.isArray(n.notes) ||
        !Array.isArray(n.tags)) &&
        c());
    const r = new Set(),
      s = (N) => ((!Yl(N) || r.has(N)) && c(), r.add(N), N),
      h = (N) => {
        const St = wn(N?.name ?? N?.title, 80).trim();
        return (St || c(), St);
      },
      y = n.books.map((N) => ({
        id: s(N.id),
        name: h(N),
        cover: hl(N.cover, Object.keys(d), "brown"),
        icon: wn(N.icon, 24) || "quill",
        private: !!N.vault || N.private === !0,
        ...(N.vault ? {vault: readVault(N.vault)} : {}),
        folders: (N.folders || []).map((St) => ({ id: s(St.id), name: h(St) })),
      })),
      A = n.tags.map((N) => ({
        id: s(N.id),
        name: h(N),
        color: hl(N.color, E, E[0]),
        icon: hl(N.icon, Object.keys(Li), ""),
        template: wn(N.template, 600),
      })),
      R = {};
    for (const [N, St] of Object.entries(n.photos || {}))
      ((!Yl(N) ||
        typeof St != "string" ||
        St.length > 16e6 ||
        !/^data:image\/(jpeg|png|webp);base64,[a-z0-9+/]+=*$/i.test(St)) &&
        c(),
        (R[N] = St));
    const D = (N) =>
        Number.isSafeInteger(N) && N >= 0 && N <= 0xe677d21fdbff
          ? N
          : Date.now(),
      Y = n.notes.map((N) => {
        const St = y.find((xt) => xt.id === N.book);
        (!St || St.vault || typeof N.html != "string") && c();
        const Ut = An(N.book, {
          id: s(N.id),
          html: Eo(N.html),
          tags: Array.from(
            new Set(
              (N.tags || []).filter((xt) => A.some((Ke) => Ke.id === xt)),
            ),
          ),
          label: hl(N.label, E, ""),
          art: hl(N.art, ["tea", "stem", "hills"], ""),
          folder: St.folders.some((xt) => xt.id === N.folder) ? N.folder : "",
          created: D(N.created),
          updated: D(N.updated),
          trash: N.trash ? D(N.trash) : 0,
          day: Kt(N.day) ? N.day : "",
          capsule: Kt(N.capsule) ? N.capsule : "",
          prompt: Number.isInteger(N.prompt) && Tn[N.prompt] ? N.prompt : -1,
        });
        for (const xt of ["title", "feeling", "thanks", "highlight", "weather"])
          Ut[xt] = wn(N[xt]);
        for (const xt of ["star", "pin", "archived"]) Ut[xt] = N[xt] === !0;
        for (const xt of ["energy", "mood"])
          Ut[xt] = Math.trunc(ct(N[xt], 0, 5));
        Ut.face = Qa[N.face] && Qa[N.face].l === Ut.mood ? N.face : "";
        for (const xt of Xl(Ut.html)) Fa(R, xt) || c();
        return (
          (Ut.deco = Array.isArray(N.deco) ? Tt.clean(N.deco) : null),
          Ut
        );
      }),
      J = n.prefs || {},
      U = {
        theme: ["auto", "dark", "light", "time"],
        zone: ["local", "dhaka"],
        cover: Object.keys(d),
        binding: ["stitched", "classic", "simple"],
        paper: [
          "plain",
          "ruled",
          "dotted",
          "grid",
          "cream",
          "vintage",
          "margin",
        ],
        font: [
          "shamim",
          "fazlay",
          "fazlaym",
          "kothakoli",
          "hadi",
          "hadimatra",
          "hadirounded",
          "tiro",
          "hind",
          "serif",
          "script",
        ],
        lang: ["bn", "en"],
        hijriAdjust: [-2, -1, 0, 1, 2],
        week: [0, 1, 6],
        retention: [1, 7, 15, 30, 60, 90, 0],
        autoLock: [1, 2, 5, 10, 15, 30, 60],
        sort: ["created", "updated", "title"],
        layout: ["list", "tiles", "timeline"],
        milestone: [0, 7, 30, 100],
      },
      lt = {
        ...P,
        book: hl(
          J.book,
          y.map((N) => N.id),
          y[0].id,
        ),
        size: ct(J.size || 19, 15, 32),
        spacing: ct(J.spacing || 1.8, 1.3, 2.4),
      };
    for (const N in U) lt[N] = hl(J[N], U[N], P[N]);
    for (const N of ["haptic", "reduce", "hijriDate", "reminder", "pageArt", "twentyFour", "seconds", "bengali", "motion", "sound"])
      typeof J[N] == "boolean" && (lt[N] = J[N]);
    return (
      /^([01]\d|2[0-3]):[0-5]\d$/.test(J.at) && (lt.at = J.at),
      { schema: yt, prefs: lt, books: y, tags: A, notes: Y, photos: R }
    );
  }
  const Ge = (() => {
      const n = new TextEncoder(),
        c = new TextDecoder(),
        r = 6e5,
        s = () => !!window.crypto?.subtle;
      function h(U) {
        let lt = "";
        for (let N = 0; N < U.length; N += 8192)
          lt += String.fromCharCode(...U.subarray(N, N + 8192));
        return btoa(lt);
      }
      const y = (U) => Uint8Array.from(atob(U), (lt) => lt.charCodeAt(0)),
        A = (U) => crypto.getRandomValues(new Uint8Array(U));
      function R(U = !1) {
        return {
          salt: h(A(16)),
          iterations: r,
          extra: U,
          algorithm: "PBKDF2-SHA256/AES-256-GCM",
        };
      }
      async function D(U, lt) {
        if (!s() || lt.iterations !== r || y(lt.salt).length !== 16)
          throw Error("Crypto");
        const N = await crypto.subtle.importKey(
          "raw",
          n.encode(U.normalize("NFC")),
          "PBKDF2",
          !1,
          ["deriveKey"],
        );
        return crypto.subtle.deriveKey(
          { name: "PBKDF2", salt: y(lt.salt), iterations: r, hash: "SHA-256" },
          N,
          { name: "AES-GCM", length: 256 },
          !1,
          ["encrypt", "decrypt"],
        );
      }
      async function Y(U, lt, N) {
        const St = A(12),
          Ut = await crypto.subtle.encrypt(
            {
              name: "AES-GCM",
              iv: St,
              additionalData: n.encode("dinlipi:" + N),
            },
            U,
            n.encode(lt),
          );
        return { iv: h(St), cipher: h(new Uint8Array(Ut)) };
      }
      async function J(U, lt, N) {
        return c.decode(
          await crypto.subtle.decrypt(
            {
              name: "AES-GCM",
              iv: y(lt.iv),
              additionalData: n.encode("dinlipi:" + N),
            },
            U,
            y(lt.cipher),
          ),
        );
      }
      return { supported: s, policy: R, derive: D, seal: Y, unseal: J };
    })(),
    Ma = (() => {
      const n = () => window.__dinlipiStore,
        Ke = "dinlipi-pending-save";
      let c = null;
      try {
        c = JSON.parse(localStorage.getItem(Ke)) || null;
      } catch {}
      const St = () => {
        try {
          c
            ? localStorage.setItem(Ke, JSON.stringify(c))
            : localStorage.removeItem(Ke);
        } catch {}
      };
      async function h() {
        const U = await n().load();
        return { head: U.head ?? null, photos: U.photos || {} };
      }
      // A tab that ran out of space may have saved only its recovery copy.
      // Don't overwrite that draft just because the committed revision matches.
      function otherDraft(base) {
        try {
          const pending = JSON.parse(localStorage.getItem(Ke));
          return pending?.base === base && pending.head?.rev && pending.head.rev !== c?.head?.rev;
        } catch { return false; }
      }
      function y(U, lt) {
        if (pendingTab || Wa === 'changed' || otherDraft(U)) return;
        ((c = { base: U, head: lt }), St());
      }
      function A(U) {
        return c && c.base === U && c.head && typeof c.head.rev === "string"
          ? c.head
          : null;
      }
      function R(U) {
        if (U && (!c || (c.head?.rev !== U && otherDraft(c.base)))) return;
        (!U || c?.head?.rev === U ? (c = null) : c && (c.base = U), St());
      }
      async function D(U, lt, N, St) {
        if (c?.head?.rev !== U.head.rev && otherDraft(St)) throw Error('changed');
        const Ke = await n().save({
          head: U.head,
          photos: Object.fromEntries(lt.map((Cl) => [Cl, U.photos[Cl]])),
          deleted: N,
          baseRev: St,
        });
        if (!Ke.ok) throw Error(Ke.error || "storage");
      }
      return {
        open: h,
        stage: y,
        readStage: A,
        clearStage: R,
        put: D,
      };
    })();
  let ue = { head: null, photos: {} },
    zn = null,
    le = null,
    Wa = "",
    pendingTab = false,
    tabTimer = 0,
    Ia = null,
    Co = 0,
    Rt = !1,
    Ft = !1,
    be = !1,
    _a = Date.now(),
    Kl = 0;
  const bookKeys = new Map(), gl = new Set(),
    Za = (n) => !Oe(n)?.private || gl.has(n),
    yl = (n) => Za(n.book) && (!n.capsule || n.capsule <= st()),
    Pa = (n) => !n.trash && !n.archived && yl(n);
  function Cn() {
    const n = $("#saveError");
    n.hidden = (!Wa && !pendingTab) || Rt;
    if (n.hidden) return n.replaceChildren();
    if (!Wa) {
      n.innerHTML = `<span>${u('অন্য ট্যাবে নতুন পরিবর্তন আছে।', 'Another tab has a newer copy.')}</span><div>${$e('loadLatest', u('সর্বশেষ কপি খুলুন','Open latest'))}</div>`;
      return;
    }
    const changed = Wa === 'changed';
    const message = changed ? u('অন্য ট্যাবে বদল হয়েছে। এই কপি সেভ হয়নি।', 'Changed in another tab. This copy is unsaved.')
      : Wa === 'quota' ? u('ব্রাউজারে জায়গা কম। সেভ হয়নি।', 'Storage full. Changes not saved.')
      : u('এই ব্রাউজারে সেভ করা যায়নি।', 'Could not save in this browser.');
    n.innerHTML = `<span>${message}</span><div>${$e('backup',u('ব্যাকআপ নিন','Back up'))}${changed
      ? $e('loadLatest',u('সর্বশেষ কপি খুলুন','Open latest')) : $e('retry',u('আবার চেষ্টা','Retry'))}</div>`;
  }
  async function Jl(n, c, photos = ue.photos) {
    const r = JSON.parse(c ? await Ge.unseal(c, n.body, "index") : n.body);
    r.photos = {};
    for (const [s, h] of Object.entries(photos))
      r.photos[s] = c ? await Ge.unseal(c, h, "photo:" + s) : h;
    const library = En(r);
    // Older private notebooks used the app PIN. Keep that credential for
    // those notebooks even if the app PIN is later changed or removed.
    return library.books.some(legacyBook) ? sealLegacyBooks(library, c, n.lock) : library;
  }
  async function openLibrary(key) {
    const base = ue.head?.rev || '';
    const draft = Ma.readStage(base);
    if (draft && draft.lock?.salt === ue.head?.lock?.salt) {
      // Verify the staged copy before replacing the last good library. If
      // storage is still full, keep the draft available for backup and retry.
      let recovered;
      try { recovered = await Jl(draft, key); } catch { /* Use the committed copy below. */ }
      if (recovered) {
        const copy = { head: draft, photos: ue.photos };
        try {
          await Ma.put(copy, [], [], base);
          ue = copy;
          Ma.clearStage(draft.rev);
        } catch (error) { Wa = error.message || 'storage'; }
        return recovered;
      }
    }
    return ue.head ? Jl(ue.head, key) : zo();
  }
  // Follow a newer committed revision in a browsing tab. Never replace work
  // in progress, or blindly retry an edit against a different base revision.
  function followTab() {
    if (!pendingTab) return;
    clearTimeout(tabTimer);
    tabTimer = setTimeout(async () => {
      const revision = Co, session = Kl, token = tabTimer;
      const busy = () => Wa || Ia || be || Ft || Yt || Qe || !K.hidden || undoAction || j?.dirty || j?.composing;
      try {
        if (busy()) return Cn();
        const saved = await Ma.open();
        if (!saved.head) return Cn();
        if (saved.head.rev === ue.head?.rev) { pendingTab = false; return Cn(); }
        if (Rt && $('#unlockSubmit',m)?.disabled) return;
        if (Rt && !T && le && saved.head.lock?.salt === le.salt) {
          // Refresh the sealed copy without interrupting PIN entry.
          ue = saved;
          pendingTab = false;
          return;
        }
        if (saved.head.lock && (!zn || saved.head.lock.salt !== le?.salt)) {
          // A PIN was enabled or changed elsewhere. Discard the old session.
          if (!busy() && session === Kl && revision === Co) location.reload();
          return;
        }
        const next = await Jl(saved.head, saved.head.lock ? zn : null, saved.photos);
        if (token !== tabTimer || revision !== Co || session !== Kl || busy()) return Cn();
        const changedLock = id => next.books.find(b => b.id === id)?.vault?.policy.salt !== Oe(id)?.vault?.policy.salt;
        if (j && !changedLock(j.note.book)) return Cn();
        const reset = j || gl.size || [F, ...ka].some(page =>
          page.id && !next.books.some(b => b.id === page.id && !b.private && (!page.folder || b.folders.some(f => f.id === page.folder))) ||
          page.tag && !next.tags.some(t => t.id === page.tag));
        const query = document.activeElement === $('#query',m) && $('#query',m);
        const cursor = query && [query.selectionStart, query.selectionEnd];
        if (reset) { j = null; Ba(); }
        pendingTab = false;
        ue = saved;
        le = saved.head.lock;
        if (!le) zn = null;
        T = next;
        X = T.prefs;
        Cn();
        if (reset) Me(); else Ae();
        if (cursor && $('#query',m)) {
          $('#query',m).focus({preventScroll:true});
          $('#query',m).setSelectionRange(...cursor);
        }
      } catch { Cn(); }
    }, 90);
  }
  function readVault({policy, box}) {
    if (policy?.algorithm !== 'PBKDF2-SHA256/AES-256-GCM' || policy.iterations !== 600000 ||
        typeof policy.extra !== 'boolean' || !/^[a-z0-9+/]{22}==$/i.test(policy.salt) ||
        !/^[a-z0-9+/]{16}$/i.test(box?.iv) || typeof box.cipher !== 'string' ||
        box.cipher.length < 24 || !/^[a-z0-9+/]+=*$/i.test(box.cipher)) throw Error('Invalid notebook');
    return {policy, box};
  }
  const legacyBook = book => book.private && !book.vault;
  const vaultLabel = policy => 'notebook:' + policy.salt;
  function photosFor(notes, photos) {
    const refs = new Set(notes.flatMap(note => Xl(note.html)));
    return Object.fromEntries(Array.from(refs, id => [id, photos[id]]));
  }
  // Snapshot before queuing a write. Only the cover belongs in the public
  // index. Even a staged save or an unencrypted backup must not contain
  // private entries, folders or their images outside the notebook envelope.
  function snapshot(library, keys) {
    const jobs = [];
    const notes = keys.size ? library.notes.filter(note => !keys.has(note.book)) : library.notes;
    const photos = keys.size ? photosFor(notes, library.photos) : {...library.photos};
    const books = library.books.map((book, index) => {
      if (!keys.has(book.id)) return book;
      const entries = library.notes.filter(note => note.book === book.id);
      const text = JSON.stringify({folders:book.folders, notes:entries, photos:photosFor(entries, library.photos)});
      jobs.push({index, book, text, key:keys.get(book.id), policy:book.vault.policy});
      return {...book, folders:[], vault:undefined};
    });
    const body = JSON.stringify({...library, books, notes, photos:undefined});
    return {body, photos, jobs};
  }
  async function sealSnapshot({body, jobs}) {
    const copy = JSON.parse(body);
    for (const job of jobs) {
      const box = await Ge.seal(job.key, job.text, vaultLabel(job.policy));
      job.vault = {policy:job.policy, box};
      copy.books[job.index].vault = job.vault;
    }
    return copy;
  }
  async function closedLibrary(library, keys) {
    const snap = snapshot(library, keys);
    return {...await sealSnapshot(snap), photos:snap.photos};
  }
  function sealLegacyBooks(library, key, policy) {
    const keys = new Map();
    for (const book of library.books.filter(legacyBook)) {
      book.vault = {policy};
      keys.set(book.id, key);
    }
    return closedLibrary(library, keys);
  }
  // Decode only the selected book. A backup merge can put two versions of
  // one book on the shelf, so reconcile hidden IDs on opening, not on import.
  function withNotebook(library, book, contents) {
    const data = En({schema:yt, tags:library.tags, photos:contents.photos,
      books:[{...book, private:false, vault:undefined, folders:contents.folders}],
      notes:contents.notes.map(entry => ({...entry, book:book.id}))});
    const used = new Set([...library.tags, ...library.books, ...library.books.flatMap(b => b.folders), ...library.notes].map(item => item.id));
    const folders = new Map(), photos = {...library.photos}, images = new Map();
    for (const folder of data.books[0].folders) {
      const id = folder.id;
      if (used.has(id)) folder.id = pl();
      folders.set(id, folder.id);
    }
    for (const [id, value] of Object.entries(data.photos)) {
      const next = Fa(photos,id) && photos[id] !== value ? pl() : id;
      photos[next] = value;
      images.set(id, next);
    }
    for (const entry of data.notes) {
      if (used.has(entry.id)) entry.id = pl();
      entry.folder = folders.get(entry.folder) || '';
      entry.html = entry.html.replace(/data-photo="([\w-]+)"/g, (_, id) => `data-photo="${images.get(id)}"`);
    }
    return {...library, books:library.books.map(b => b.id === book.id ? {...b, folders:data.books[0].folders} : b),
      notes:library.notes.concat(data.notes), photos};
  }
  function Wt(n = T, c = zn, r = le, s = !1) {
    if (!n) return Promise.resolve(!1);
    const snap = snapshot(n, n === T ? bookKeys : new Map()),
      y = snap.photos,
      A = n.prefs.lang,
      R = n.prefs.theme,
      D = ++Co;
    Ia && !s && !snap.jobs.length && !c &&
      !r &&
      Object.keys(y).length === Object.keys(ue.photos).length &&
      Object.keys(y).every((U) => y[U] === ue.photos[U]) &&
      Ma.stage(ue.head?.rev || "", {
        rev: pl(),
        lock: null,
        lang: A,
        theme: R,
        body: snap.body,
      });
    const Y = async () => {
        const h = snap.jobs.length ? JSON.stringify(await sealSnapshot(snap)) : snap.body,
          U = ue.head?.rev || "",
          lt = pl(),
          N = s || r?.salt !== ue.head?.lock?.salt,
          St = {
            rev: lt,
            lock: r,
            lang: A,
            theme: R,
            body: c ? await Ge.seal(c, h, "index") : h,
          },
          Ut = [],
          xt = Object.keys(ue.photos).filter((me) => !Fa(y, me));
        for (const me of Object.keys(y))
          !N && Fa(ue.photos, me)
            ? (y[me] = ue.photos[me])
            : (Ut.push(me),
              c && (y[me] = await Ge.seal(c, y[me], "photo:" + me)));
        const Ke = { head: St, photos: y };
        !N && !Ut.length && !xt.length && Ma.stage(U, St);
        try {
          await Ma.put(Ke, Ut, xt, U);
        } catch (me) {
          throw (me?.message === "changed" && Ma.clearStage(lt), me);
        }
        for (const job of snap.jobs) job.book.vault = job.vault;
        return ((ue = Ke), Ma.clearStage(N ? null : lt), !0);
      },
      J = (Ia ? Ia.then(Y) : Y())
        .catch((U) => ((Wa = U?.message || "storage"), Cn(), !1))
        .then(
          (U) => (
            U && D === Co && ((Wa = ""), Cn(), $("#storageUsage") && ec()),
            Ia === J && ((Ia = null), discardClosedBooks(), j && to(), U && followTab()),
            U
          ),
        );
    return ((Ia = J), J);
  }
  function ql() {
    const n = new Set(T.notes.flatMap((c) => Xl(c.html)));
    for (const c of Object.keys(T.photos)) n.has(c) || delete T.photos[c];
  }
  function we() {
    if (!X.retention) return !1;
    const n = T.notes.length;
    return (
      (T.notes = T.notes.filter(
        (c) => !c.trash || Date.now() - c.trash < X.retention * G,
      )),
      n !== T.notes.length ? (ql(), !0) : !1
    );
  }
  const Zc = matchMedia("(prefers-reduced-motion: reduce)"),
    bl = () => X.reduce || Zc.matches;
  function Ri() {
    const n = document.documentElement;
    ((n.lang = X.lang),
      n.classList.toggle("reduced", X.reduce),
      n.style.setProperty(
        "--body-font",
        '"Dinlipi Numerals", ' + {
          shamim: "var(--f-shamim)",
          fazlay: "var(--f-fazlay)",
          fazlaym: "var(--f-fazlaym)",
          kothakoli: "var(--f-kothakoli)",
          hadi: "var(--f-hadi)",
          hadimatra: "var(--f-hadimatra)",
          hadirounded: "var(--f-hadirounded)",
          tiro: "var(--serif)",
          hind: "var(--ui)",
          script: "var(--hand)",
          serif: '"Cormorant Garamond", Georgia, serif',
        }[X.font],
      ),
      n.style.setProperty("--fs", X.size + "px"),
      n.style.setProperty("--leading", Math.round(X.size * X.spacing) + "px"),
      (I.dataset.bind = X.binding));
    alignClock(X, !Rt && !Ft, () => {
      X.sound = false;
      const control = $('[data-pref=sound]');
      if (control) control.checked = false;
      Wt();
      Pt(u('এই ব্রাউজারে শব্দ চালু করা যাচ্ছে না।', 'This browser cannot play the river sounds.'));
    });
  }
  function Fl(n = 8) {
    if (X.haptic)
      try {
        navigator.vibrate?.(n);
      } catch {}
  }
  let Do, undoAction;
  function dismissToast() {
    clearTimeout(Do);
    undoAction = null;
    $('#toast').classList.remove('show');
  }
  function Pt(n, c = 2350, undo = null) {
    const r = $("#toast");
    clearTimeout(Do);
    undoAction = undo;
    r.textContent = n;
    if (undo) r.insertAdjacentHTML('beforeend', $e('undoAction', u('ফেরান', 'Undo'), 'undo', '', 'act', 'aria-keyshortcuts="Control+z Meta+z"'));
    r.classList.add('show');
    Do = setTimeout(() => { dismissToast(); followTab(); }, c);
  }
  const $e = (n, c, r = "", s = "", h = "act", y = "") =>
      `<button type="button" class="${h}" data-act="${n}" data-v="${k(s)}" ${y}>${r ? wt(r, 19) : ""}${k(c)}</button>`,
    tl = (n, c, r = "", s = "", h = "") =>
      $e(n, c, r, s, "primary ripple " + h),
    Ht = (n, c, r, s = "", h = !1, y = 22) =>
      `<button type="button" aria-label="${k(r)}" title="${k(r)}" class="tool${h ? " on" : ""}" data-act="${n}" data-v="${k(s)}">${wt(c, y, h && c === "star")}</button>`,
    da = () => Ht("back", "back", u("ফিরে যান", "Back")),
    Bi = (n, c, r = "") => $e(n, c, "add", r),
    te = (n, c, r, s = "", h = "", y = "") =>
      `<button type="button" class="srow ${y}" data-act="${n}" data-v="${k(s)}">${wt(c, 21)}<span class="grow">${k(r)}</span>${h ? `<span class="info cut">${k(h)}</span>` : ""}<span class="arrow">${wt("right", 17)}</span></button>`,
    Uc = (n, c, r) =>
      `<option value="${k(n)}"${String(r) === String(n) ? " selected" : ""}>${k(c)}</option>`,
    hi = (n, c) => n.map((r) => Uc(r[0], r[1], c)).join(""),
    Ql = (n, c, r, s, h = "") =>
      `<label class="field">${k(c)}<select name="${n}" aria-label="${k(c)}" ${h}>${hi(r, s)}</select></label>`,
    Zt = (n, c, r = "", s = "text", h = "") => {
      const input = `<input type="${s}" name="${n}" aria-label="${k(c)}" value="${k(r)}" ${h}>`;
      const field = ['date','time'].includes(s) ? `<span class="date-control">${input}<span aria-hidden="true"><span>${dateFieldText(s,r)}</span>${wt(s === 'date' ? 'calendar' : 'clock',18)}</span></span>` : input;
      return `<label class="field">${k(c)}${field}</label>`;
    },
    pi = (n, c, r = "", s = "") =>
      `<label class="field">${k(c)}<textarea name="${n}" aria-label="${k(c)}" ${s}>${k(r)}</textarea></label>`,
    el = (n, c, r = !1, s = "") =>
      `<label class="tickrow"><input type="checkbox" name="${n}" ${r ? "checked" : ""} ${s}>${k(c)}</label>`,
    Wl = (n, c, r, s, h = "", y = "") =>
      `<label class="choice"><input type="radio" aria-label="${k(r)}" name="${n}" value="${k(c)}" ${String(c) === String(s) ? "checked" : ""}><span class="${y}" style="${h}">${h ? "" : k(r)}</span></label>`,
    Il = (n, c, r = E) =>
      `<div class="choices">${r.map((s, h) => Wl(n, s, u("রং ", "Color ") + q(h + 1), c, "background:" + s, "swatch")).join("")}</div>`,
    vignette = id => `<span aria-hidden="true" class="vignette" style="background-image:${artStyle(designs.find(item => item.id === id),'natural')}"></span>`,
    Rc = (n, c, art) => `<div class="empty">${vignette(art)}<h3>${k(n)}</h3>${c}</div>`,
    nameplate = () => `<span class="wordmark">${u('দিনলিপি','Dinlipi')}</span>`,
    Gi = () =>
      `<h1 class="brand">${cr()}<span>${u("দিনলিপি", "Dinlipi")}</span></h1>`,
    line = () => '<span class="hairline" aria-hidden="true"></span>';
  let restoreTools = null,
    jo = null,
    jn = null,
    Yi = null;
  // Retain the actual form, including its draft, when a choice opens over it.
  // Never keep a submitted form or an authentication secret in the back stack.
  const panels = [];
  function Vi(n, c, r) {
    if (undoAction) dismissToast();
    if (!K.hidden && !K.querySelector('[data-busy],input[type=password]')) {
      const element = K.firstElementChild;
      panels.push({element, top:element.scrollTop, focus:document.activeElement, jo, Yi, style:K.className});
    }
    K.className = '';
    (K.hidden && (jn = document.activeElement),
      (Yi = r),
      (jo = c),
      (K.innerHTML = n),
      (K.hidden = !1),
      $("#workspace").setAttribute("inert", ""),
      $("#workspace").setAttribute("aria-hidden", "true"),
      ($("[autofocus]", K) || $("[role=dialog]", K))?.focus({
        preventScroll: !0,
      }));
    bkSync();
  }
  function dismissSheet() {
    if (K.hidden || be) return;
    if (!panels.length) return Te();
    const prior = panels.pop(), leave = Yi;
    K.className = prior.style;
    K.replaceChildren(prior.element);
    prior.element.scrollTop = prior.top;
    jo = prior.jo;
    Yi = prior.Yi;
    (prior.element.contains(prior.focus) ? prior.focus : prior.element).focus({preventScroll:true});
    leave?.();
    bkSync();
  }
  function Te(n = !0) {
    if (K.hidden) return;
    panels.length = 0;
    restoreTools?.();
    ((K.hidden = !0),
      (K.innerHTML = ""),
      (K.className = ""),
      (jo = null),
      $("#workspace").removeAttribute("inert"),
      $("#workspace").removeAttribute("aria-hidden"));
    const c = Yi;
    ((Yi = null),
      n &&
        !Rt &&
        (jn?.isConnected &&
          jn.matches('button,select,img[role=button]') &&
          jn.focus({ preventScroll: !0 }),
        c?.()),
      (jn = null));
    bkSync();
    followTab();
  }
  function Ot(n, c, r = null, s = "", h = null) {
    Vi(
      `<section role="dialog" aria-modal="true" tabindex="-1" aria-labelledby="sheetTitle" class="sheet"><svg class="sheet-river" aria-hidden="true" viewBox="0 0 1200 400" preserveAspectRatio="xMidYMax slice"><use href="#dl-postcard"/></svg><div class="sheet-title"><h2 id="sheetTitle">${k(n)}</h2>${Ht("close", "x", u("বন্ধ করুন", "Close"))}</div><form id="sheetForm">${c}<div class="formerr" role="alert"></div>${r ? `<div class="actions"><button type="submit" class="primary ripple">${k(s || u("সেভ করুন", "Save"))}</button></div>` : ""}</form></section>`,
      r,
      h,
    );
  }
  function He(n) {
    const c = $(".formerr", K);
    return (
      c ? ((c.textContent = n), c.scrollIntoView({ block: "nearest" })) : Pt(n),
      !1
    );
  }
  function aa(n, c, r, s = u("নিশ্চিত করুন", "Confirm")) {
    Ot(n, `<p class="notice">${k(c)}</p>`, r, s);
  }
  // Keep the original controls as the form's source of truth. A choice made in
  // a paper sheet follows the same input/change path as keyboard entry.
  const pickable = 'select:not([multiple]),.date-control input';
  function dateFieldText(type, value) {
    if (!value) return u('বাছুন','Choose');
    return type === 'date' ? $t(value) : wallTime(...value.split(':').map(Number));
  }
  I.addEventListener('input', ({target}) => {
    if (target.matches('.date-control input')) target.nextElementSibling.firstElementChild.textContent = dateFieldText(target.type,target.value);
  });
  I.addEventListener('mousedown', e => {
    if (e.button === 0 && e.target.matches(pickable)) e.preventDefault();
  });
  I.addEventListener('keydown', e => {
    if (e.target.matches(pickable) && ['Enter',' ','ArrowDown','ArrowUp','F4'].includes(e.key)) {
      e.preventDefault();
      if (!e.repeat) openPicker(e.target);
    }
  });
  function openPicker(field) {
    if (be || Rt || field.disabled || field.closest('[inert]')) return;
    const title = field.getAttribute('aria-label');
    field.focus({preventScroll:true});
    const select = value => {
      dismissSheet();
      if (!field.isConnected || field.value === value) return;
      field.value = value;
      field.dispatchEvent(new Event('input',{bubbles:true}));
      field.dispatchEvent(new Event('change',{bubbles:true}));
    };
    if (field.type === 'date') pickDate(field,title,select);
    else if (field.type === 'time') pickTime(field,title,select);
    else {
      const options = Array.from(field.options);
      const rows = options.map((opt,index) => {
        const icon = field.name === 'book' && opt.value ? notebookMark(opt.value,19)
          : field.dataset.pref === 'theme' ? wt(({light:'sun',dark:'moon',time:'clock',auto:'settings'})[opt.value],20) : '';
        return `<button type="button" class="srow pick-row" role="option" aria-selected="${opt.selected}" data-option="${index}" ${opt.disabled ? 'disabled' : ''}>${icon}<span class="grow">${k(opt.label)}</span>${opt.selected ? wt('check',20) : ''}</button>`;
      });
      Ot(title,`<div class="pick-list" role="listbox" aria-labelledby="sheetTitle">${rows.join('')}</div>`);
      const list = $('.pick-list',K), buttons = nt('button:enabled',list);
      list.onclick = e => {
        const row = e.target.closest('[data-option]');
        if (row) select(options[row.dataset.option].value);
      };
      list.onkeydown = e => {
        const i = buttons.indexOf(e.target);
        const next = {ArrowUp:i-1,ArrowDown:i+1,Home:0,End:buttons.length-1}[e.key];
        if (next == null) return;
        e.preventDefault();
        buttons[ct(next,0,buttons.length-1)]?.focus();
      };
      const active = $('[aria-selected=true]',list) || buttons[0];
      active?.focus({preventScroll:true});
      active?.scrollIntoView({block:'nearest'});
    }
    K.classList.add('is-picker');
  }
  const shortWeek = () => u(['রবি','সোম','মঙ্গল','বুধ','বৃহঃ','শুক্র','শনি'],['Sun','Mon','Tue','Wed','Thu','Fri','Sat']);
  function pickDate(field,title,select) {
    const today = st(), first = field.min || '1000-01-01', last = field.max || '9999-12-31';
    let day = field.value || (today < first ? first : today > last ? last : today);
    const jump = (by, icon, label) => `<button type="button" class="tool" data-shift="${by}" aria-label="${label}">${wt(icon,19)}</button>`;
    Ot(title,`<div class="picker-month">
      ${jump(-1,'left',u('আগের মাস','Previous month'))}<strong aria-live="polite"></strong>
      <input inputmode="numeric" maxlength="4" aria-label="${u('বছর','Year')}">
      ${jump(1,'right',u('পরের মাস','Next month'))}</div>
      <div class="calendar" role="group"></div><div class="spread">${field.required ? '' : `<button type="button" class="act" data-date="">${u('মুছুন','Clear')}</button>`}
      ${today >= first && today <= last ? `<button type="button" class="act" data-date="${today}">${u('আজ','Today')}</button>` : ''}</div>`);
    const form = $('#sheetForm',K), grid = $('.calendar',form), year = $('.picker-month input',form);
    const render = (date, focus = false) => {
      day = date < first ? first : date > last ? last : date;
      const start = ae(day), next = Ee(start,1), end = Mt(ee(next,-1)).getDate(), days = shortWeek();
      year.value = q(day.slice(0,4));
      $('.picker-month strong',form).textContent = u(O,vt)[Mt(day).getMonth()];
      $('[data-shift="-1"]',form).disabled = start <= first;
      $('[data-shift="1"]',form).disabled = !Kt(next) || next > last;
      grid.setAttribute('aria-label',v(day,'month'));
      grid.innerHTML = at(7,i => `<span class="weekday">${days[(i+X.week)%7]}</span>`) +
        at((Mt(start).getDay()+7-X.week)%7,() => '<span></span>') + at(end,i => {
          const d = start.slice(0,8) + kt(i+1);
          return `<button type="button" class="day${d===today?' today':''}" data-date="${d}" aria-label="${v(d)}" aria-pressed="${d===day}" tabindex="${d===day?0:-1}" ${d<first || d>last ? 'disabled':''}><span>${q(i+1)}</span></button>`;
        });
      if (focus) $('[aria-pressed=true]',grid)?.focus();
    };
    const changeMonth = by => {
      const start = Ee(day,by);
      if (Kt(start)) render(start.slice(0,8)+kt(Math.min(Mt(day).getDate(),Mt(ee(Ee(start,1),-1)).getDate())));
    };
    year.onfocus = () => year.select();
    year.oninput = () => {
      const value = ft(year.value);
      if (/^[1-9]\d{3}$/.test(value)) changeMonth((Number(value) - Mt(day).getFullYear()) * 12);
    };
    year.onblur = () => { year.value = q(day.slice(0,4)); };
    form.onclick = e => {
      const button = e.target.closest('button');
      if (button?.dataset.shift) changeMonth(Number(button.dataset.shift));
      else if (button?.hasAttribute('data-date')) select(button.dataset.date);
    };
    grid.onkeydown = e => {
      const delta = {ArrowLeft:-1,ArrowRight:1,ArrowUp:-7,ArrowDown:7}[e.key];
      if (delta) { e.preventDefault(); render(ee(day,delta),true); }
    };
    render(day);
  }
  function pickTime(field,title,select) {
    const [hour,minute] = (field.value || '00:00').split(':').map(Number), full = X.twentyFour;
    const digits = v => X.bengali ? numbers(kt(v)) : kt(v);
    const unit = (name,label,value) => `<label>${label}<input name="${name}" required inputmode="numeric" maxlength="2" value="${digits(value)}"></label>`;
    const periods = full ? '' : `<div class="choices">${['AM','PM'].map((label,i) => Wl('period',i,label,Number(hour>=12))).join('')}</div>`;
    Ot(title,`<div class="pick-time">${unit('hour',u('ঘণ্টা','Hour'),full ? hour : hour%12 || 12)}<b>:</b>${unit('minute',u('মিনিট','Minute'),minute)}${periods}</div>`, values => {
      const h = ft(values.hour), min = ft(values.minute);
      if (![h,min].every(v => /^\d{1,2}$/.test(v)) || +min>59 || (full ? +h>23 : +h<1 || +h>12)) return He(u('সঠিক সময় লিখুন।','Enter a valid time.'));
      select(kt(full ? +h : h%12+12*values.period)+':'+kt(+min));
    },u('ঠিক আছে','Done'));
    for (const input of nt('.pick-time input[inputmode]',K)) input.onfocus = () => input.select();
  }
  K.addEventListener("submit", async (n) => {
    n.preventDefault();
    const c = n.target,
      r = jo;
    if (!r || c.dataset.busy) return;
    const s = $("[type=submit]", c),
      h = Object.fromEntries(new FormData(c));
    ((c.dataset.busy = "true"), s && (s.disabled = !0));
    try {
      (await r(h, c)) !== !1 && c.isConnected && Te();
    } catch {
      c.isConnected &&
        He(
          u(
            "কাজটি করা যায়নি। তথ্য যাচাই করুন।",
            "Unable to complete. Check your input.",
          ),
        );
    } finally {
      (delete c.dataset.busy, s && (s.disabled = !1));
    }
  });
  const Xi = Object.create(null),
    la = (n) => Object.assign(Xi, n);
  let F = { page: "home" },
    ka = [],
    Sa = 0,
    j = null,
    // null = browsing; an empty set lets people choose the first row themselves.
    Yt = null,
    Pl,
    ha = null,
    qe = {},
    wa = "",
    xe = [],
    Ta = 0,
    na = 0,
    Qe = !1;
  // One same-document history entry per visible level. Never put titles,
  // searches or identifiers in the URL or browser history.
  let bkDepth = 0,
    bkTarget = null,
    bkQueued = !1,
    bkEdge = null,
    bkEdgeDoneId = -1,
    bkEdgeAt = 0;
  function backLevel() {
    if (Rt) return 0;
    return Math.max(ka.length, Number(F.page !== 'home')) + Number(Qe) + Number(!!Yt) +
      (K.hidden ? 0 : panels.length + 1) + Number(!!$('.note.reveal',m)) +
      Number(j?.mode === 'focus') + Number(!!j?.returnMode) + Number(!!j?.findOpen) +
      Number(!!F.group) + ka.filter(screen => screen.group).length;
  }
  const bkCan = () => !Ft && !be && backLevel() > 0;
  function bkSync() {
    if (bkQueued) return;
    bkQueued = !0;
    queueMicrotask(() => {
      bkQueued = !1;
      if (bkTarget !== null) return;
      const goal = backLevel();
      try {
        if (bkDepth > goal) {
          bkTarget = goal;
          history.go(goal - bkDepth);
        } else while (bkDepth < goal) {
          history.pushState({dinlipi:true, level:bkDepth + 1}, '');
          bkDepth++;
        }
      } catch { bkTarget = null; }
    });
  }
  function bkPopstate({state}) {
    const prior = bkDepth;
    bkDepth = state?.dinlipi ? state.level || 1 : 0;
    const manual = bkTarget === null && bkDepth < prior;
    bkTarget = null;
    if (manual && bkCan()) {
      bkEdge = null;
      bkEdgeHide();
      bkBack();
    }
    bkSync();
  }
  function bkEdgeHint() {
    let e = document.getElementById("bkEdgeHint");
    if (!e) {
      e = document.createElement("div");
      e.id = "bkEdgeHint";
      e.setAttribute("aria-hidden", "true");
      e.style.cssText =
        "position:fixed;top:50%;width:44px;height:44px;border-radius:50%;display:grid;place-items:center;font-size:30px;line-height:1;pointer-events:none;z-index:2147483647;opacity:0;background:var(--accent,#783219);color:#fff8ec;box-shadow:0 4px 18px rgba(0,0,0,.35);transition:opacity .15s";
      document.body.append(e);
    }
    return e;
  }
  function bkEdgeHide() {
    const e = document.getElementById("bkEdgeHint");
    e && (e.style.opacity = "0");
  }
  function bkEdgeDown(n) {
    try {
      if (bkEdge || n.isPrimary === !1 || n.pointerType === "mouse" || !bkCan())
        return;
      const w = innerWidth,
        x = n.clientX,
        edge = n.target.closest('.paper') ? 13 : 26,
        side = x <= edge ? 1 : x >= w - edge ? -1 : 0;
      if (!side) return;
      if (
        n.target?.closest?.("#nav,#navScrim,#modal,.toolstrip,.strip,.shelf-track,.heat,select,input,textarea")
      )
        return;
      bkEdge = { id: n.pointerId, side, x, y: n.clientY, dx: 0, dy: 0 };
    } catch {}
  }
  function bkEdgeMove(n) {
    const e = bkEdge;
    if (!e || n.pointerId !== e.id) return;
    e.dx = (n.clientX - e.x) * e.side;
    e.dy = n.clientY - e.y;
    if (e.dx > 8) {
      try {
        Xe && clearTimeout(Xe.hold);
      } catch {}
    }
    const h = bkEdgeHint(),
      p = Math.max(0, Math.min(1, e.dx / 56));
    h.textContent = e.side > 0 ? "\u2039" : "\u203a";
    h.style.top = Math.max(30, Math.min(innerHeight - 74, e.y - 22)) + "px";
    const off = -30 + p * 38;
    if (e.side > 0) {
      h.style.left = off + "px";
      h.style.right = "auto";
    } else {
      h.style.right = off + "px";
      h.style.left = "auto";
    }
    h.style.opacity = e.dx > 10 ? String(0.35 + p * 0.65) : "0";
    h.style.transform = "scale(" + (0.8 + p * 0.35) + ")";
  }
  function bkEdgeUp(n, cancel) {
    const e = bkEdge;
    if (!e || n.pointerId !== e.id) return;
    bkEdge = null;
    bkEdgeHide();
    const dx = (n.clientX - e.x) * e.side,
      dy = n.clientY - e.y;
    if (cancel || !bkCan() || dx < 56 || Math.abs(dy) > Math.max(38, dx * 0.65)) return;
    bkEdgeDoneId = n.pointerId;
    bkEdgeAt = performance.now();
    try {
      cn = performance.now() + 420;
    } catch {}
    Fl(10);
    $l();
  }
  function bkInit() {
    try {
      if (history.state?.dinlipi) bkDepth = Math.min(history.state.level || 1,history.length-1);
    } catch {}
    window.addEventListener("popstate", bkPopstate);
    window.addEventListener("pointerdown", bkEdgeDown, !0);
    window.addEventListener("pointermove", bkEdgeMove, !0);
    window.addEventListener("pointerup", (n) => bkEdgeUp(n, !1), !0);
    window.addEventListener("pointercancel", (n) => bkEdgeUp(n, !0), !0);
    window.addEventListener("pageshow", bkSync);
    document.addEventListener("visibilitychange", () => {
      document.hidden || bkSync();
    });
    bkSync();
  }
  function Fe(n, c = {}, r = !0, s = "arrival") {
    Rt ||
      Ft ||
      ((Qe = !1),
      j && qn(),
      r
        ? ka.push({ ...F, scroll: $(".scroll", m)?.scrollTop || 0 })
        : (ka = []),
      (Yt = null),
      (F = { page: n, ...c }),
      Me(s),
      bkSync());
  }
  function bkBack() {
    if (!K.hidden) {
      dismissSheet();
      return;
    }
    if (!(Rt || Ft)) {
      if (Qe) {
        al(!1);
        return;
      }
      if (Yt) {
        endSelection();
        return;
      }
      const revealed = $('.note.reveal',m);
      if (revealed) {
        revealed.classList.remove('reveal');
        syncSwipes(revealed);
        return;
      }
      if (j?.findOpen) return j.find('close');
      if (j?.mode === "focus") {
        Pi("edit");
        return;
      }
      if (j?.returnMode) return Pi(j.returnMode);
      if (F.page === 'settings' && F.group) return toggleSettings(F.group);
      const returning = j && !j.fresh ? j.note.id : null;
      const book = F.kind === 'book' && F.id;
      if (F.previousSearch) ({wa, qe} = F.previousSearch);
      (j && qn(),
        (F = ka.pop() || { page: "home" }),
        book && F.page === 'home' && (F.shelfBook = book),
        Me("arrival", F.scroll || 0));
      if (book && F.page === 'home') $(`[data-act="openBook"][data-v="${book}"]`,m)?.focus({preventScroll:true});
      else if (F.page === 'home' && F.focusBack && !returning) {
        const selector = F.focusBack;
        delete F.focusBack;
        requestAnimationFrame(() => $(selector,m)?.focus({preventScroll:true}));
      }
      else if (F.page === 'diary' && F.cursorDay) $('.day[tabindex="0"]',m)?.focus({preventScroll:true});
      else if (returning) {
        const row = $(`.note-front[data-v="${returning}"]`, m);
        (row || m).focus({preventScroll:true});
        row?.scrollIntoView({block:'nearest'});
      }
      else (F.focusBack && $(F.focusBack,m) || m).focus({preventScroll:true});
    }
  }
  function $l() {
    bkBack();
    bkSync();
  }
  const Ho = Object.keys(navigation(false)),
    ia = () => !j && !Yt && !F.fromStats && !F.fromBook && Ho.includes(F.page);
  function al(n) {
    if (Rt || Ft) return;
    if (undoAction) dismissToast();
    const c = typeof n == "boolean" ? n : !Qe;
    (c && !ia()) ||
      ((Qe = c),
      nt(".brand-quill", m).forEach((r) =>
        r.setAttribute("aria-expanded", String(Qe)),
      ),
      Hn(),
      Qe
        ? setTimeout(() => Qe && $("[aria-current=page]", ot)?.focus({ preventScroll: !0 }), 40)
        : setTimeout(() => {
            if (Qe || !K.hidden) return;
            const r = $(".brand-quill", m);
            r ? r.focus({ preventScroll: !0 }) : m.focus({ preventScroll: !0 });
          }, 20));
    bkSync();
    if (!Qe) followTab();
  }
  function Ml(n, c = "", r = !0) {
    return `<header class="top">${ia() ? `<button type="button" class="brand-quill top-quill" data-act="menu" aria-label="${u("সাইডবার খুলুন", "Open menu")}" aria-expanded="${Qe}" aria-controls="nav">${wt('menu',23)}</button>` : ""}${r ? da() : ""}<h1 class="cut">${k(n)}</h1>${c}</header>`;
  }
  function Hn() {
    const r = $("#navScrim");
    r.hidden = !Qe;
    m.inert = Qe;
    ot.inert = !Qe;
    ot.setAttribute('aria-hidden', String(!Qe));
    if (!Qe) {
      ot.classList.remove('open');
      return;
    }
    const labels = navigation(Et()), c = F.page;
    const n = Ho.filter(page => page !== 'settings').map(page => [page, page === 'diary' ? 'calendar' : page, labels[page]]);
    ((ot.hidden = !1),
      ot.classList.add("open"),
      ot.setAttribute("aria-label", u("মূল মেনু", "Main menu")));
    ot.innerHTML = `<div class="nav-head"><div class="nav-head-copy"><span class="nav-kicker">${cr(28)}${u("দিনলিপি", "Dinlipi")}</span><span class="nav-date">${v(st())}</span></div><button type="button" class="nav-close" data-act="menuClose" aria-label="${u("মেনু বন্ধ করুন", "Close menu")}">${wt("x", 20)}</button></div>
        <div class="nav-items">${n.map(([s, h, y]) => `<button type="button" class="nav-item" data-act="nav" data-v="${s}"${s === c ? ' aria-current="page"' : ""}>${wt(h, 21, s === c && s === "home")}<span class="nav-item-lbl">${y}</span>${wt("right", 15)}</button>`).join("")}<button type="button" class="nav-item" data-act="panic">${wt("lock", 21)}<span class="nav-item-lbl">${le ? u("এখনই তালা দিন", "Lock now") : u("এখনই লুকান", "Hide now")}</span>${wt("right", 15)}</button></div>
        <svg class="nav-river" aria-hidden="true" viewBox="225 0 750 400" preserveAspectRatio="xMidYMax slice"><use href="#dl-postcard"/></svg>
        <div class="nav-foot"><button type="button" class="nav-util" data-act="nav" data-v="settings"${c === "settings" ? ' aria-current="page"' : ""}>${wt("settings", 18)}<span>${labels.settings}</span></button></div>`;
  }
  function Ae() {
    Me("", $(".scroll", m)?.scrollTop || 0);
  }
  function discardClosedBooks() {
    // Pending or failed writes must still be recoverable with Retry/Backup.
    if (!T || Ia || Wa) return;
    for (const id of bookKeys.keys()) {
      if (gl.has(id)) continue;
      bookKeys.delete(id);
      const book = Oe(id);
      if (!book) continue;
      book.folders = [];
      T.notes = T.notes.filter(note => note.book !== id);
      ql();
    }
  }
  function relockPrivate() {
    if (!gl.size) return;
    gl.clear();
    discardClosedBooks();
    // A query can contain text from a book that is no longer visible.
    wa = '';
    qe = {};
  }
  function Me(n = "", c = 0) {
    bkSync();
    followTab();
    watchInk(null);
    if (undoAction) dismissToast();
    m.dataset.page = Rt || Ft ? 'locked' : j ? 'editor' : F.page;
    if (F.page !== 'home' || Rt || Ft || j || Yt) setOpening(null);
    if (
      ((Rt || Ft || !ia()) && (Qe = !1),
      ha?.disconnect(),
      clearTimeout(Pl),
      Te(!1),
      Ri(),
      Hn(),
      (F.page === 'home' || F.page === 'settings') && relockPrivate(),
      m.removeAttribute("aria-busy"),
      m.classList.remove("arrival", "turn", "has-scene"),
      Rt)
    ) {
      Tl();
      return;
    }
    if (j) {
      cu(n, c);
      return;
    }
    if (Yt) {
      m.innerHTML = `<header class="top selection">${selectionTools()}</header><div class="scroll padded"><div id="entries"></div></div>`;
      Qo(xe);
      $('.scroll', m).scrollTop = c;
      return;
    }
    const r = {
      home: Bc,
      collection: fr,
      diary: eo,
      search: dr,
      stats: tc,
      settings: xr,
    };
    xe = ['home','collection','search'].includes(F.page) ? mr() : [];
    ((m.innerHTML = (r[F.page] || Bc)()),
      setOpening($("#frontPage",m)),
      n && m.classList.add(n),
      $("#entries", m) && Qo(xe),
      F.page === 'home' && connectShelf(),
      F.page === "diary" && fi(m));
    const folder = $('.folder.active', m);
    if (folder) {
      const strip = folder.parentElement;
      strip.scrollLeft = folder.offsetLeft - (strip.clientWidth - folder.offsetWidth) / 2;
    }
    const s = $(".scroll", m);
    // The clock portal adds its height after this render. Restore long scrolls
    // once it is mounted instead of anchoring to the newly focused cover.
    if (s && c && F.page === 'home') requestAnimationFrame(() => {
      if (s.isConnected) s.scrollTop = c;
    });
    (s && (s.scrollTop = c),
      F.page === 'settings' && F.group === 'backup' && ec(),
      F.page === "stats" && ao());
  }
  la({
    close: dismissSheet,
    undoAction: () => {
      const undo = undoAction;
      dismissToast();
      undo?.();
    },
    back: $l,
    menu: () => al(),
    menuClose: () => al(!1),
    nav: (n, trigger) => {
      if (n === F.page) return al(false);
      if (trigger?.matches('.mast-search')) F.focusBack = '.mast-search';
      Fe(n, {}, n !== 'home');
      (n === 'search' ? $('#query') : m).focus({ preventScroll: true });
    },
    retry: () => { re(); return Wt(); },
    loadLatest: () => {
      re();
      aa(u('সর্বশেষ কপি খুলবেন?', 'Open the saved copy?'),
        u('এই ট্যাবের সেভ না হওয়া পরিবর্তন হারাবে। আগে ব্যাকআপ নিন। পরে সেটিংস থেকে সেই ব্যাকআপ বর্তমান লেখার সঙ্গে মেশাতে পারবেন।',
          'Unsaved changes in this tab will be lost. Back up first. You can merge the backup into the saved copy from Settings.'),
        async (_, form) => {
          if (Ia) await Ia;
          if (!form.isConnected) return;
          Wa = '';
          location.reload();
        }, u('সর্বশেষ কপি খুলুন', 'Open latest'));
    },
    resetRiver: () => {
      Object.assign(X,clockDefaults()); Wt(); Ae();
      Pt(u('ঘড়ির আগের সেটিংস ফিরেছে','Clock defaults restored'));
    },
    settingsGroup: toggleSettings,
    panic: () => ya(),
  });
  function tn(n, c) {
    return `<div class="dots" role="group" aria-label="${u("পরিচিতি", "Introduction")}">${at(3, (r) => `<button class="dotbtn" data-act="${c}" data-v="${r}" aria-label="${u("পাতা ", "Page ") + q(r + 1)}" ${r === n ? 'aria-current="step"' : ""}></button>`)}</div>`;
  }
  // A swipe changes only the framing of the same live painting, never its time or weather.
  function Lo(n) {
    Sa = (n + 3) % 3;
    const frame = $('.hero',m);
    if (frame) { frame.dataset.slide = Sa; Fl(); }
  }
  I.addEventListener('keydown', e => {
    if (!e.target.closest('.hero') || !K.hidden) return;
    if(e.key === 'ArrowRight' || e.key === 'ArrowLeft') {
      e.preventDefault(); Lo(Sa + (e.key === 'ArrowRight' ? 1 : -1));
    }
  });
  function Ki(n, c = !1) {
    const r = T.notes.filter(
        (A) => A.book === n.id && Pa(A),
      ).length,
      s = n.private && !Za(n.id),
      h = isMark(n.icon),
      y = s ? wt("lock", 17) : je(r);
    const opening = c ? `<span class="volume mini" data-cover="${n.cover}" aria-hidden="true">`
      : `<button type="button" class="volume" data-cover="${n.cover}" data-act="openBook" data-v="${n.id}" aria-label="${k(n.name + ", " + (s ? u("তালাবদ্ধ", "Locked") : je(r)))}">`;
    return `${opening}
        <span class="pageblock"></span><span class="ribbon"></span><span class="lid">
        <svg aria-hidden="true" class="seams"><rect x="1" y="1" width="98.8%" height="98.8%" rx="6"/></svg>
        <span class="emblem${h ? "" : " emoji"}">${h ? mark(n.icon) : /^i:/.test(n.icon) && Li[n.icon.slice(2)] ? wt(n.icon.slice(2), 40) : k(n.icon)}</span>
        <span class="goldtitle cut${n.name.length > 13 ? ' long-title' : ''}">${k(n.name)}</span><span class="booknum">${y}</span>
        <svg class="flourish" viewBox="0 0 90 14" fill="currentColor" aria-hidden="true"><path d="M0 7 31 6.4v1.2ZM90 7 59 6.4v1.2ZM45 1Q40 6 45 11Q50 6 45 1M35 4Q40 4 43 10Q38 10 35 4M55 4Q50 4 47 10Q52 10 55 4"/><path d="M32 7Q36 13 45 12T58 7" fill="none" stroke="currentColor" stroke-width=".85"/></svg>
        <span class="clasp"><span class="stud"></span></span></span>${c ? '</span>' : '</button>'}`;
  }
  const shelfSize = 4;
  function bookShelf() {
    const count = Math.ceil(T.books.length / shelfSize);
    const pages = at(count, i => {
      const books = T.books.slice(i * shelfSize, (i + 1) * shelfSize);
      return `<div class="shelf-page">${books.map(book => Ki(book)).join('')}</div>`;
    });
    const pager = count > 1 ? `<div class="shelf-pager" role="group" aria-label="${u('খাতার পাতা', 'Notebook pages')}">
      ${Ht('shelfStep','left',u('আগের খাতাগুলো','Previous notebooks'),'-1',false,18)}
      <output aria-live="polite" aria-atomic="true"></output>
      ${Ht('shelfStep','right',u('পরের খাতাগুলো','Next notebooks'),'1',false,18)}
    </div>` : '';
    return `<div class="shelf" data-count="${T.books.length}" role="group" aria-labelledby="shelfTitle"><div class="shelf-track${pager ? ' paged' : ''}">${pages}</div>${pager}</div>`;
  }
  // Store the notebook rather than a pixel offset so reordering and rotating
  // the phone both bring the reader back to the right group of covers.
  function syncShelf(track, restore = false) {
    if (!track?.isConnected || !track.nextElementSibling.offsetWidth) return;
    const pager = track.nextElementSibling, count = track.childElementCount;
    if (restore) {
      const index = Math.max(0, T.books.findIndex(book => book.id === F.shelfBook));
      track.scrollLeft = track.children[Math.floor(index / shelfSize)].offsetLeft;
    }
    const page = ct(Math.round(track.scrollLeft / track.clientWidth), 0, count - 1);
    if (pager.dataset.page === String(page)) return;
    pager.dataset.page = page;
    F.shelfBook = track.children[page].firstElementChild.dataset.v;
    pager.firstElementChild.disabled = page === 0;
    pager.lastElementChild.disabled = page === count - 1;
    $('output', pager).textContent = `${q(page + 1)} / ${q(count)}`;
  }
  function stepShelf(by, focus = false) {
    const track = $('.shelf-track.paged', m);
    if (!track || !track.nextElementSibling.offsetWidth) return;
    const target = track.children[Math.round(track.scrollLeft / track.clientWidth) + by];
    if (!target) return;
    if (focus) $('.volume',target).focus({preventScroll:true});
    track.scrollTo({left:target.offsetLeft, behavior:bl() ? 'instant' : 'smooth'});
  }
  function connectShelf() {
    const track = $('.shelf-track.paged', m);
    if (!track) return;
    syncShelf(track, true);
    track.addEventListener('scroll', () => syncShelf(track), {passive:true});
    track.addEventListener('keydown', event => {
      if (event.altKey || event.metaKey || event.ctrlKey || !['ArrowLeft','ArrowRight'].includes(event.key) || !track.nextElementSibling.offsetWidth) return;
      event.preventDefault();
      stepShelf(event.key === 'ArrowRight' ? 1 : -1, true);
    });
  }
  function Bc() {
    const catalog = new Map(collections().map(([id, icon, name]) => [id, { icon, name }]));
    const index = ['stars','capsules','archive','trash'].map(id => {
      const {icon, name} = catalog.get(id);
      return `<button type="button" class="idx-link" data-act="collection" data-v="${id}">${wt(icon,18)}<span class="grow">${name}</span><span class="idx-num">${countIn(id)}</span></button>`;
    });
    return `<div class="scroll home-scroll"><div id="frontPage" data-slide="${Sa}"></div>
    <div class="homebody"><div class="section shelf-head"><h2 id="shelfTitle">${wt('read',24)}${u('আমার খাতা','My notebooks')}</h2>${line()}${Bi('bookForm',u('নতুন খাতা','New notebook'))}</div>${bookShelf()}
    <div class="section recent-head"><h2>${wt('clock',23)}${u('সাম্প্রতিক লেখা','Recent entries')}</h2>${line()}${xe.length ? `<button type="button" class="act" data-act="collection" data-v="all">${u('সব দেখুন','View all')}${wt('right',16)}</button>` : $e('today',pageLabel(),'pen')}</div>
      <div id="entries"></div>
      <nav class="home-index" aria-label="${u("সংগ্রহশালা", "Collections")}">${index.join('')}</nav></div></div>`;
  }
  const Gc = () => (F.page === "home" ? "list" : X.layout),
    Ji = (n) =>
      ({
        list: u("তালিকা", "List"),
        tiles: u("ছক", "Grid"),
        timeline: u("সময়রেখা", "Timeline"),
      })[n],
    Yc = () =>
      Ht(
        "layout",
        { list: "list", tiles: "grid", timeline: "clock" }[X.layout],
        u("দেখার ধরন", "View") + ": " + Ji(X.layout),
      ),
    Vc = () => Ht("sort", "sort", u("সাজান", "Sort")),
    Xc = (n) => [
      ["", u("মূল খাতা", "Notebook root")],
      ...n.folders.map((c) => [c.id, c.name]),
    ],
    No = (n = !1) =>
      T.books.filter((c) => n || Za(c.id)).map((c) => [c.id, c.name]);
  const collections = () => [
    ['all', 'book', u('সব লেখা', 'All entries')],
    ['pinned', 'pin', u('পিন করা লেখা', 'Pinned')],
    ['stars', 'star', u('প্রিয় লেখা', 'Favorites')],
    ['archive', 'archive', u('আর্কাইভ', 'Archive')],
    ['trash', 'trash', u('মুছে ফেলা লেখা', 'Trash')],
    ['capsules', 'mail', u('সময়ের খাম', 'Time capsules')],
  ];
  // Counts and lists must agree, including sealed letters and private books.
  const scopeBook = () => F.kind === 'book' ? F.id : F.scopeBook;
  function inCollection(note, kind, scope = F) {
    if (scope.scopeBook && note.book !== scope.scopeBook) return false;
    if (kind === 'trash') return note.trash && Za(note.book);
    if (kind === 'capsules') return !note.trash && note.capsule && Za(note.book);
    if (kind === 'archive') return !note.trash && note.archived && yl(note);
    if (!Pa(note)) return false;
    switch (kind) {
      case 'book': return note.book === scope.id && (!scope.folder || scope.folder === note.folder);
      case 'date': return tt(note) === scope.date;
      case 'tag': return note.tags.includes(scope.tag);
      case 'pinned': return note.pin;
      case 'stars': return note.star;
      default: return true;
    }
  }
  const countIn = (kind, scope) => q(T.notes.filter(note => inCollection(note,kind,scope)).length);
  function entryList() {
    const tools = `<div class="blankrow"><small id="resultCount" aria-live="polite"></small>${Vc()}${Yc()}${Ht('selectMode', 'all', u('লেখা বাছুন', 'Select entries'))}</div>`;
    const bar = F.kind === 'book'
      ? `<div class="book-actions"><button type="button" class="compose-link" data-act="new">${line()}${cr(23)}${u('লিখতে বসুন', 'Start writing')}${line()}</button>${tools}</div>`
      : tools;
    return `${bar}<div id="entries"></div>`;
  }
  function fr() {
    const n = Oe(F.id),
      c = F.kind === 'date' ? v(F.date, 'date') : n?.name ?? collections().find(([id]) => id === F.kind)?.[2] ?? '#' + (dl(F.tag)?.name || '');
    let r = Ht("collectionMenu", "more", u("বিকল্প", "Options"));
    if (n) r = Ht("bookMenu", "more", u("খাতার বিকল্প", "Notebook options"));
    if (xe.length && F.kind === 'tag') r = Ht('new', 'write', u('নতুন লেখা','New entry')) + r;
    let s = "";
    if (F.kind === 'date') s = tl('diaryPage', pageLabel(), Za(X.book) ? 'pen' : 'lock', F.date, 'full');
    if (n?.folders.length) {
      const current = n.folders.find(folder => folder.id === F.folder);
      const tabs = [{ id: '', name: u('সব লেখা', 'All') }, ...n.folders].map(({id, name}) =>
        $e('folder', name, id ? 'folder' : '', id, 'folder' + (id === F.folder ? ' active' : ''), `aria-pressed="${id === F.folder}"`)
      );
      s = `<div class="folder-row"><div class="strip" role="group" aria-label="${u('ফোল্ডার', 'Folders')}">${tabs.join('')}</div>${current ? Ht('folderMenu','settings',u('ফোল্ডার সাজান: ', 'Manage folder: ') + current.name, current.id) : ''}</div>`;
    }
    (F.kind === "trash" &&
        (s += `<p class="notice">${X.retention ? q(X.retention) + u(" দিন পর লেখা চিরতরে মুছে যাবে।", " days until entries are deleted forever.") : u("নিজে না মোছা পর্যন্ত লেখা এখানে থাকবে।", "Entries stay here until you delete them.")}</p>`),
      F.kind === "capsules" &&
        (s += tl(
          "letter",
          u("নিজেকে চিঠি লিখুন", "Write to your future self"),
          "mail",
          "",
          "full",
        )));
    return Ml(F.scopeBook ? `${c} · ${ui(F.scopeBook)}` : c, r) + `<div class="scroll padded">${s}${entryList()}</div>`;
  }
  const dayParts = () => u(['ভোর ও সকাল','দুপুর','বিকেল','সন্ধ্যা ও রাত'],['Morning','Noon','Afternoon','Night']);
  function dayPart(entry) {
    const h = dateAt(entry.created,X.zone).getUTCHours();
    return h < 5 || h >= 18 ? 3 : h < 12 ? 0 : h < 15 ? 1 : 2;
  }
  function searchFrom(filters, source) {
    const previousSearch = {wa,qe};
    wa = '';
    qe = filters;
    Fe('search', {previousSearch, ...source});
    (source.fromBook ? $('#query') : m).focus({preventScroll:true});
  }
  const activeFilters = () => [
    ['book', qe.book && ui(qe.book)], ['folder', qe.folder && Oe(qe.book)?.folders.find(f => f.id === qe.folder)?.name],
    ['tag', qe.tag && dl(qe.tag) && '#' + dl(qe.tag).name],
    ['from', qe.from && u('শুরু: ', 'From: ') + $t(qe.from)], ['to', qe.to && u('শেষ: ', 'Until: ') + $t(qe.to)],
    ['mood', qe.mood && ce(Number(qe.mood))], ['period', dayParts()[qe.period]],
    ['photo', qe.photo && u('ছবি', 'Photos')], ['check', qe.check && u('চেকলিস্ট', 'Checklists')],
    ['unfinished', qe.unfinished && u('কাজ বাকি', 'Pending tasks')], ['daily', qe.daily && u('ডায়েরির পাতা','Diary pages')],
    ['pin', qe.pin && u('পিন করা', 'Pinned')], ['star', qe.star && u('প্রিয়', 'Favorites')], ['archive', qe.archive && u('আর্কাইভসহ', 'With archive')],
  ].filter(([,label]) => label);
  function dr() {
    const filters = activeFilters();
    const summary = filters.length ? `<div class="filter-summary"><div class="strip" role="group" aria-label="${u('চালু ফিল্টার','Active filters')}">${filters.map(([key,label]) =>
      `<button type="button" data-act="${filters.length === 1 ? 'resetFilters' : 'removeFilter'}" data-v="${key}" aria-label="${u('ফিল্টার মুছুন: ','Remove filter: ')}${k(label)}"><span><span class="cut">${k(label)}</span>${wt('x',15)}</span></button>`
    ).join('')}</div>${filters.length > 1 ? $e('resetFilters',u('সব মুছুন','Clear all')) : ''}</div>` : '';
    return (
      Ml(navigation(Et()).search, Ht('tags','tag',u('আমার ট্যাগ','My tags')) + Ht('filters', 'filter', u('ফিল্টার', 'Filters'), '', !!filters.length), !!ka.length) +
      `<div class="querybox" role="search">${wt("search", 20)}<input autocomplete="off" id="query" enterkeyhint="search" type="search" maxlength="500" aria-label="${u("লেখা খুঁজুন", "Search entries")}" placeholder="${u("লেখা, খাতা বা #ট্যাগ খুঁজুন", "Search entries, notebooks or #tags")}" value="${k(wa)}">${Ht("clearQuery", "x", u("খোঁজার লেখা মুছুন", "Clear search"))}</div>
        <div class="scroll padded">${summary}${entryList()}</div>`
    );
  }
  function hr() {
    const n = u("সব", "All"),
      c = [["", n]];
    Ot(
      u("খোঁজার ফিল্টার", "Search filters"),
      `<div class="fields">${Ql("book", u("খাতা", "Notebook"), c.concat(No()), qe.book)}${Ql("tag", u("ট্যাগ", "Tag"), c.concat(T.tags.map((r) => [r.id, r.name])), qe.tag)}</div>
        <div id="filterFolder"></div>
        <div class="fields">${Zt("from", u("শুরু", "From"), qe.from, "date")}${Zt("to", u("শেষ", "To"), qe.to, "date")}</div>
        <div class="fields">${Ql("mood", u("মনের অবস্থা", "Mood"), c.concat([1, 2, 3, 4, 5].map((r) => [r, ce(r)])), qe.mood)}${Ql('period',u('লেখার সময়','Time of day'), c.concat(dayParts().map((label,i) => [i,label])),qe.period)}</div>
        <div class="fields">${el("photo", u("ছবি আছে", "Has photos"), qe.photo)}${el("check", u("চেকলিস্ট আছে", "Has checklist"), qe.check)}</div>
        <div class="fields">${el('daily',u('ডায়েরির পাতা','Diary pages'),qe.daily)}${el('unfinished',u('কাজ বাকি','Pending tasks'),qe.unfinished)}</div>
        <div class="fields">${el("pin", u("পিন করা", "Pinned"), qe.pin)}${el("star", u("প্রিয়", "Favorite"), qe.star)}</div>
        ${el("archive", u("আর্কাইভেও খুঁজুন", "Include archive"), qe.archive)}`,
      (r) => {
        if (r.from && r.to && r.to < r.from)
          return He(u("শেষের তারিখটি ঠিক করুন।", "Check the end date."));
        ((qe = r), (F.limit = 0), Me());
      },
      u("দেখুন", "Apply"),
    );
    const select = $('[name=book]',K);
    const folders = () => {
      const book = Oe(select.value);
      $('#filterFolder',K).innerHTML = book?.folders.length && Za(book.id)
        ? Ql('folder', u('ফোল্ডার','Folder'), c.concat(book.folders.map(f => [f.id,f.name])), qe.folder) : '';
    };
    select.addEventListener('change', folders);
    folders();
  }
  function Jc(n) {
    return [
      Vl(n),
      n.feeling,
      n.tags.map((c) => '#' + dl(c).name).join(" "),
    ]
      .filter(Boolean)
      .join(" ");
  }
  // Unquoted words can match across fields; quoted text stays together.
  function searchTerms(query = wa) {
    const tokens = ft(W(query)).match(/"[^"]+"|\S+/gu) || [];
    return [...new Set(tokens.map(t => t.replace(/^"(.+)"$/u, '$1')))].sort((a,b) => b.length-a.length);
  }
  function pr(n, terms) {
    const c = qe,
      r = tt(n);
    if (n.trash ||
      (n.archived && !c.archive) ||
      !yl(n) ||
      (c.book && c.book !== n.book) ||
      (c.folder && c.folder !== n.folder) ||
      (c.tag && !n.tags.includes(c.tag)) ||
      (c.mood && n.mood !== Number(c.mood)) ||
      (c.period && dayPart(n) !== Number(c.period)) ||
      (c.daily && !n.day) ||
      (c.unfinished && !n.html.includes('data-tick="0"')) ||
      (c.from && r < c.from) ||
      (c.to && r > c.to) ||
      (c.pin && !n.pin) ||
      (c.star && !n.star) ||
      (c.photo && !n.html.includes("data-photo=")) ||
      (c.check && !n.html.includes("data-tick="))) return false;
    if (!terms.length) return true;
    const book = Oe(n.book), folder = book.folders.find(f => f.id === n.folder);
    const text = ft(W([$a(n), Jc(n), book.name, folder?.name, r, v(r)].join(' ')));
    return terms.every(term => text.includes(term));
  }
  function yi(n, c = X.sort) {
    return n.sort(
      (r, s) =>
        Number(s.pin) - Number(r.pin) ||
        (c === "title"
          ? $a(r).localeCompare($a(s), Et() ? "en" : "bn")
          : s[c] - r[c]),
    );
  }
  function mr() {
    if (F.page === "home") return T.notes.filter(Pa).sort((a,b) => b.updated-a.updated).slice(0,4);
    if (F.page === 'search') {
      if (qe.book && (!Oe(qe.book) || !Za(qe.book))) delete qe.book;
      if (qe.folder && !Oe(qe.book)?.folders.some(f => f.id === qe.folder)) delete qe.folder;
      if (qe.tag && !dl(qe.tag)) delete qe.tag;
    }
    const terms = F.page === 'search' ? searchTerms() : null;
    return listOrder(T.notes.filter(note => terms ? pr(note, terms) : inCollection(note, F.kind)));
  }
  function listOrder(n) {
    return X.layout === "timeline"
      ? n.sort((c, r) => tt(r).localeCompare(tt(c)) || r.updated - c.updated)
      : yi(n);
  }
  function highlights(query = wa) {
    const tokens = searchTerms(query).map(t => t.replace(/[.*+?^${}()|[\]\\]/g,'\\$&').replace(/\d/g,d => `[${d}${numbers(d)}]`));
    return tokens.length ? new RegExp(tokens.join('|'), 'giu') : null;
  }
  function Fc(value, matcher) {
    if (!matcher) return k(value);
    const text = value.normalize('NFC');
    let cursor = 0, html = '';
    for (const hit of text.matchAll(matcher)) {
      html += k(text.slice(cursor,hit.index)) + '<mark>' + k(hit[0]) + '</mark>';
      cursor = hit.index + hit[0].length;
    }
    return html + k(text.slice(cursor));
  }
  function gr(n, matcher) {
    const text = Jc(n).normalize('NFC');
    const start = matcher ? Math.max(0,text.search(matcher)-30) : 0;
    return (start ? '… ' : '') + Fc(text.slice(start,start + Math.max(145,matcher ? wa.length+60 : 0)),matcher);
  }
  function syncSwipes(n) {
    bkSync();
    const c = $(".swipes", n),
      r = n.classList.contains("reveal");
    if (c && r) n.style.setProperty('--swipe-width', `${c.offsetWidth}px`);
    c &&
      (c.setAttribute("aria-hidden", String(!r)),
      c.querySelectorAll("button").forEach((s) => (s.tabIndex = r ? 0 : -1)));
  }
  function qo(n, c = !1, h = null) {
    const r = !yl(n),
      s = Yt?.has(n.id),
      y = r || Yt ? "" : Xl(n.html)[0],
      A = r ? u("তালাবদ্ধ চিঠি", "Sealed letter") : $a(n),
      R = Array.isArray(n.deco) && n.deco.length > 0,
      D =
        !Yt && !r && !y && (R || (n.deco === null && X.pageArt !== !1))
          ? Tt.coverThumb(n)
          : "";
    let Y = r
      ? wt("lock", 22)
      : y
        ? `<img loading="lazy" alt="" data-photo="${y}">`
        : D ||
          (n.art
            ? wt("page", 22)
            : wt(
                n.capsule
                  ? "mail"
                  : n.html.includes("data-tick=")
                    ? "todo"
                    : n.day
                      ? "calendar"
                      : "page",
                22,
              ));
    const J = !r && !Yt && (y || D || n.art);
    if (Yt) Y = wt('check', 18);
    const U = r
        ? ""
        : `${n.pin ? wt("pin", 16, !0) : ""}${n.star ? wt("star", 17, !0) : ""}`,
      lt = n.pin ? u("খুলুন", "Unpin") : u("পিন", "Pin"),
      N = n.archived ? u("ফেরান", "Unarchive") : u("আর্কাইভ", "Archive"),
      St = n.trash
        ? [['restore', 'undo', u('ফেরান', 'Restore')], ['erase', 'trash', u('চিরতরে মুছুন', 'Erase')]]
        : [['pin', 'pin', lt], ['archive', 'archive', N], ['trash', 'trash', u('মুছুন', 'Delete')]],
      savedDay = currentDay(X.zone,n.updated),
      Ut = r ? u("খুলবে ", "Opens ") + v(n.capsule, "date") : F.kind === 'date' && F.date === savedDay
        ? Z(n.updated) : ta(savedDay) + ' · ' + Z(n.updated);
    return `<article class="note ${n.label ? "labeled" : ""} ${n.pin && !r ? "pinned" : ""} ${s ? "selected" : ""}" data-note="${n.id}" style="--label:${n.label || "transparent"}">
        <button type="button" class="note-front" data-act="openNote" data-v="${n.id}" ${Yt ? 'aria-pressed="' + s + '"' : ""}>
          <span class="thumb${J ? " has-cover" : ""}">${Y}</span><span class="grow"><span class="${c ? "compact-title" : ""}"><span class="title cut">${Fc(A, h)}</span>${c ? `<span class="note-status">${U}</span>` : ""}</span>
          ${!c && !r ? `<span class="preview">${gr(n, h)}</span>` : ""}
          <span class="detail"><span${r ? '' : ` title="${k(savedLabel(n))}"`}>${k(Ut)}</span><i class="tiny-dot"></i><span class="cut">${k(ui(n.book))}</span></span></span>
          ${c ? "" : `<span class="note-status">${U}</span>`}</button>
        ${Yt ? '' : `<div class="swipes" aria-hidden="true">${St.map(([xt, Ke, me]) => `<button type="button" tabindex="-1" data-act="quick" data-v="${xt}" aria-label="${me}">${wt(Ke, 19)}${me}</button>`).join("")}</div>`}</article>`;
  }
  function Qo(rows = mr()) {
    const n = $("#entries", m);
    if (!n || !T) return;
    Pl = 0;
    (ha?.disconnect(), (xe = rows), (Ta = 0));
    const c = $("#resultCount");
    if (c) {
      c.textContent = je(xe.length);
      c.parentElement.hidden = !xe.length;
      $('[data-act=sort]', c.parentElement).hidden = xe.length < 2;
    }
    if (
      ((n.className = "notes " + Gc()),
      (n.innerHTML = ""),
      !xe.length)
    ) {
      ((n.className = ""),
        (n.innerHTML = Rc(
          F.page === 'search' && (W(wa) || activeFilters().length)
            ? u("মিল খুঁজে পাওয়া যায়নি", "No results")
            : u("এখনও কোনো লেখা নেই", "No entries yet"),
          F.page === 'home'
            ? `<p class="sub">${u('লেখা শুরু করতে একটি খাতা খুলে ‘লিখতে বসুন’ চাপুন।', 'Open a notebook and choose Start writing to add your first entry.')}</p>`
            : F.kind === 'book' && !F.folder && T.notes.some(note => note.book === F.id)
            ? $e('collectionMenu', u('এই খাতার সংগ্রহ দেখুন','View notebook collections'), 'archive')
            : F.kind === "tag"
            ? tl("new", u("লিখতে বসুন", "Start writing"), "pen")
            : F.page === 'search' && W(wa)
              ? `<p class="sub">${u('কম শব্দ দিয়ে খুঁজুন। হুবহু মিলের জন্য বাক্যটি " " দিয়ে ঘিরে দিন।', 'Try fewer words. Use double quotes for an exact phrase.')}</p>`
              : "",
          F.page === 'search' ? 'boi' : ({stars:'hridoy', capsules:'dak', archive:'boi', trash:'fallen', book:'kolom'})[F.kind] || 'notebook',
        )));
      return;
    }
    _o(Math.max(22, Number(F.limit) || 0));
  }
  function _o(n = 22) {
    const c = $("#entries", m);
    if (!c) return;
    (ha?.disconnect(), $("#moreRows", c)?.remove());
    const r = Math.min(xe.length, Ta + n), matcher = F.page === 'search' ? highlights() : null;
    let s = "";
    for (; Ta < r; Ta++) {
      const h = xe[Ta];
      (Gc() === "timeline" &&
        (!Ta || tt(h) !== tt(xe[Ta - 1])) &&
        (s += `<div class="timehead">${$t(tt(h))}</div>`),
        (s += qo(h, F.page === "home", matcher)));
    }
    ((F.limit = Ta),
      Ta < xe.length &&
        (s += $e(
          "loadRows",
          u("আরও দেখুন", "Show more"),
          "down",
          "",
          "act full",
          'id="moreRows"',
        )),
      c.insertAdjacentHTML("beforeend", s),
      fi(c),
      Ta < xe.length &&
        "IntersectionObserver" in window &&
        ((ha = new IntersectionObserver(
          (h) => {
            h[0].isIntersecting && h[0].target.isConnected && _o();
          },
          { root: $(".scroll", m), rootMargin: "170px" },
        )),
        ha.observe($("#moreRows", c))));
  }
  function yr() {
    const book = scopeBook();
    const n = collections().filter(([id]) => id !== F.kind && !(book && id === 'all'));
    Ot(
      book ? ui(book) : u("লেখা গুছিয়ে নিন", "Organize entries"),
      n.map(([c, r, s]) => te("collection", r, s, c, countIn(c,{scopeBook:book}))).join("") +
        (F.kind === 'trash' ? We('retention',u('ট্র্যাশে রাখুন (সব খাতা)','Keep in trash (all notebooks)'),
          [...[1,7,15,30,60,90].map(days => [days,q(days)+u(' দিন', days === 1 ? ' day' : ' days')]),[0,u('সব সময়','Forever')]]) : '') +
        (F.kind === "trash" && xe.length
          ? te(
              "clearTrash",
              "trash",
              u("ট্র্যাশ খালি করুন", "Empty trash"),
              "",
              "",
              "danger",
            )
          : ""),
    );
  }
  function vr(n, c) {
    if ($('.volume.opening', m)) return;
    Oe(n) &&
      wl(n, () => {
        const s = () =>
          Fe("collection", { kind: "book", id: n, folder: "" }, !0, "turn");
        !bl() && c?.isConnected
          ? (c.classList.add("opening"),
            setTimeout(() => {
              (c.isConnected && K.hidden && !Qe && s(), c.classList.remove("opening"));
            }, 295))
          : s();
      });
  }
  (la({
    openBook: vr,
    shelfStep: (by, button, event) => stepShelf(Number(by), !event.detail),
    collection: kind => {
      // Private entries disappear on returning home, so these lists must
      // also be reachable while the notebook itself is open.
      const scope = {kind, scopeBook:scopeBook()};
      if (!F.scopeBook) return Fe('collection',scope);
      F = {page:'collection', ...scope};
      Me('arrival');
    },
    collectionMenu: yr,
    folder: (n) => {
      if (F.folder === n) return;
      ((F.folder = n), (F.limit = 0), Me());
      $('.folder.active',m)?.focus({preventScroll:true});
    },
    loadRows: () => _o(),
    filters: hr,
    resetFilters: () => removeFilter(),
    removeFilter,
    clearQuery,
    sort: () =>
      Ot(
        u("লেখা সাজান", "Sort by"),
        [
          ["updated", u("শেষ সম্পাদনা", "Last edited")],
          ["created", u("লেখার তারিখ", "Created")],
          ["title", u("শিরোনাম", "Title")],
        ]
          .map(([n, c]) => te("setSort", X.sort === n ? "check" : "sort", c, n))
          .join(""),
      ),
    setSort: (n) => {
      ((X.sort = n),
        X.layout === "timeline" && (X.layout = "list"),
        Wt(),
        Me());
    },
    layout: () =>
      Ot(
        u("দেখার ধরন", "View entries"),
        [
          ["list", "list"],
          ["tiles", "grid"],
          ["timeline", "clock"],
        ]
          .map(([n, c]) =>
            te("setLayout", X.layout === n ? "check" : c, Ji(n), n),
          )
          .join(""),
      ),
    setLayout: (n) => {
      ((X.layout = n), Wt(), Me());
    },
  }),
    m.addEventListener("input", updateQuery));
  m.addEventListener('compositionend', updateQuery);
  function removeFilter(id) {
    if (!id) qe = {};
    else {
      delete qe[id];
      if (id === 'book') delete qe.folder;
    }
    F.limit = 0;
    Me();
    ($('.filter-summary button',m) || $('[data-act=filters]',m)).focus({preventScroll:true});
  }
  function updateQuery(e) {
    if (e.target.id !== 'query') return;
    clearTimeout(Pl);
    if (e.isComposing) return;
    wa = e.target.value;
    F.limit = 0;
    $('.scroll',m).scrollTop = 0;
    Pl = setTimeout(Qo,130);
  }
  m.addEventListener('keydown', e => {
    if (e.target.id !== 'query' || e.isComposing || !['Enter','ArrowDown'].includes(e.key)) return;
    e.preventDefault();
    if (Pl) { clearTimeout(Pl); Qo(); }
    if (e.key === 'Enter') e.target.blur();
    else $('.note-front',m)?.focus();
  });
  function clearQuery() {
    clearTimeout(Pl);
    const input = $('#query', m);
    input.value = wa = '';
    F.limit = 0;
    input.focus({preventScroll: true});
    Qo();
  }
  // Cover names follow the palette order in the notebook editor.
  const coverNames = () => u(
    ['বাদামি', 'কালো', 'বারগান্ডি', 'বন সবুজ', 'নেভি নীল', 'লিনেন', 'ক্রাফট', 'নক্ষত্ররাত', 'সাদা', 'ফুলেল', 'মানচিত্র', 'সোনালি জ্যামিতি', 'আলপনা', 'ইসলামী নকশা', 'জলরং', 'মার্বেল'],
    ['Brown', 'Black', 'Burgundy', 'Forest green', 'Navy', 'Linen', 'Kraft paper', 'Galaxy night', 'Minimal white', 'Floral emboss', 'Vintage map', 'Gold-foil geometric', 'Alpona (Bengali)', 'Islamic geometric', 'Watercolor', 'Marble'],
  );
  function Wc(n = "", c = null) {
    const r = Oe(n),
      s = c || {
        ...r,
        id: r?.id || pl(),
        name: r?.name || "",
        icon: r?.icon || "quill",
        cover: r?.cover || X.cover,
        folders: r?.folders || [],
        private: r?.private || !1,
      },
      y = Object.keys(d),
      A = coverNames(),
      badgePicker = emblemPicker(s.icon, Et());
    Ot(
      r ? u("খাতা সম্পাদনা", "Edit notebook") : u("নতুন খাতা", "New notebook"),
      `<div id="coverPreview">${Ki(s, !0)}</div>${Zt("name", u("খাতার নাম", "Notebook name"), s.name, "text", `placeholder="${u("যেমন, আমার গল্প", "My stories")}" required maxlength="36"`)}
        <div class="choose-label">${u("মলাটের রং", "Cover color")}</div><div class="choices">${y.map((U, lt) => Wl("cover", U, A[lt], s.cover, "background:" + d[U], "swatch")).join("")}</div>
        ${badgePicker}
        ${Zt('symbol', u('অথবা নিজের ইমোজি','Or your own emoji'), isMark(s.icon) || /^i:/.test(s.icon) ? '' : s.icon, 'text','maxlength="16"')}
        ${el("private", u("শুধু এই খাতায় আলাদা তালা দিন", "Use a separate PIN for this notebook"), s.private)}`,
      (U) => {
        if (!U.name.trim()) return He(u("খাতার নাম দিন", "Enter a name"));
        if (T.books.some(book => book !== r && W(book.name) === W(U.name)))
          return He(u('এই নামে একটি খাতা আছে। অন্য নাম দিন।', 'This notebook name is already in use.'));
        Y();
        if (s.private && !r?.private) return setBookPin(s, null, () => Wc(n, s));
        if (!s.private && r?.private) return removeBookPin(s, () => Wc(n, s));
        if (!r) F.shelfBook = s.id;
        (r ? Object.assign(r, s) : T.books.push(s),
          Wt(),
          s.private && F.id === n ? Fe("home", {}, !1) : Ae());
      },
      r ? u("সেভ করুন", "Save") : u("খাতা তৈরি করুন", "Create notebook"),
    );
    const D = $("#sheetForm"),
      Y = () => {
        const U = Object.fromEntries(new FormData(D));
        ((s.name = U.name.trim()),
          (s.icon = U.symbol.trim() || U.icon || "quill"),
          (s.cover = U.cover),
          (s.private = !!U.private),
          ($("#coverPreview").innerHTML = Ki(s, !0)));
      };
    connectPicker(D,Et());
    D.oninput = (U) => {
      if (U.target.name === 'emblem') {
        D.elements.symbol.value = '';
        D.elements.icon.value = U.target.value;
      }
      Y();
    };
  }
  function br(n, c, r) {
    const s = n.findIndex((y) => y.id === c),
      h = s + r;
    s < 0 ||
      h < 0 ||
      h >= n.length ||
      (n.splice(h, 0, ...n.splice(s, 1)), Wt(), Ae());
  }
  function Ic(n, c, r) {
    const s = n.findIndex((h) => h.id === c);
    return `<div class="row">${s > 0 ? $e("reorder", u("আগে আনুন", "Move up"), "up", r + "-up", "secondary grow") : ""}${s < n.length - 1 ? $e("reorder", u("পরে নিন", "Move down"), "down", r + "-down", "secondary grow") : ""}</div>`;
  }
  function $r() {
    const n = Oe(F.id);
    n &&
      Ot(
        n.name,
        `${Ic(T.books, n.id, "book")}${te("newFolder", "folder", u("নতুন ফোল্ডার", "New folder"))}${te("bookForm", "pen", u("খাতা সম্পাদনা", "Edit notebook"), n.id)}
        ${te("bookExport", "download", u("খাতা রপ্তানি করুন", "Export notebook"), n.id)}${te("bookSearch", "search", u("এই খাতায় খুঁজুন", "Search notebook"))}
        ${te('collectionMenu','archive',u('সংগ্রহ, আর্কাইভ ও ট্র্যাশ','Collections, archive and trash'))}
        ${n.private ? te('relockBook', 'lock', u('এখনই তালা দিন', 'Relock now')) : ''}
        ${te('bookLock', n.private ? 'shield' : 'lock', n.private ? u('খাতার তালা বদলান', 'Manage notebook lock') : u('খাতায় তালা দিন', 'Lock notebook'), n.id)}
        ${T.books.length > 1 ? te("deleteBook", "trash", u("খাতা মুছুন", "Delete notebook"), n.id, "", "danger") : ""}`,
      );
  }
  function Pc(n = !1) {
    const c = Oe(F.id);
    if (!c) return;
    const r = n ? c.folders.find((s) => s.id === F.folder) : null;
    Ot(
      r
        ? u("ফোল্ডারের নাম বদলান", "Rename folder")
        : u("নতুন ফোল্ডার", "New folder"),
      Zt(
        "name",
        u("নাম", "Name"),
        r?.name || "",
        "text",
        'required maxlength="45" autofocus',
      ),
      (s) => {
        const h = s.name.trim();
        if (!h) return He(u("নাম লিখুন", "Enter a name"));
        if (c.folders.some(folder => folder !== r && W(folder.name) === W(h)))
          return He(u('এই খাতায় একই নামের ফোল্ডার আছে। অন্য নাম দিন।', 'This folder name is already in use in this notebook.'));
        if (r) r.name = h;
        else {
          const y = { id: pl(), name: h };
          (c.folders.push(y), (F.folder = y.id));
        }
        (Wt(), Me());
      },
    );
  }
  function Zo() {
    const n = Oe(F.id),
      c = n.folders.find((r) => r.id === F.folder);
    Ot(
      c.name,
      Ic(n.folders, c.id, "folder") +
        te('bookSearch', 'search', u('এই ফোল্ডারে খুঁজুন','Search this folder'), c.id) +
        te("renameFolder", "pen", u("নাম বদলান", "Rename")) +
        te(
          "deleteFolder",
          "trash",
          u("ফোল্ডার মুছুন", "Delete folder"),
          "",
          "",
          "danger",
        ),
    );
  }
  function _l() {
    Ot(
      u("আমার ট্যাগ", "My tags"),
      Bi("tagForm", u("নতুন ট্যাগ", "New tag")) +
        $e(
          "addCats",
          u("১৬টি ডিফল্ট বিভাগ যোগ করুন", "Add the 16 default categories"),
          "folder",
        ) +
        T.tags
          .map(
            (n) =>
              `<div class="row"><button type="button" class="srow grow" data-act="tagList" data-v="${n.id}">${n.icon && Li[n.icon] ? `<span style="color:${n.color};display:inline-flex">${wt(n.icon, 19)}</span>` : `<i class="tagdot" style="--color:${n.color}"></i>`}<span class="grow cut">${k(n.name)}</span>${q(T.notes.filter((c) => Pa(c) && c.tags.includes(n.id)).length)}</button>${Ht("tagForm", "pen", u("বদলান", "Edit"), n.id)}</div>`,
          )
          .join(""),
    );
  }
  function tu(n = "", c = _l) {
    const r = dl(n);
    Ot(
      r ? u("ট্যাগ সম্পাদনা", "Edit tag") : u("নতুন ট্যাগ", "New tag"),
      Zt(
        "name",
        u("ট্যাগের নাম", "Tag name"),
        r?.name || "",
        "text",
        'required maxlength="32" autofocus',
      ) +
        Il("color", r?.color || E[2]) +
        `<div class="choose-label">${u("বিভাগের আইকন", "Category icon")}</div><div class="choices iconpick">${Qc.map((s) => `<label class="choice"><input name="icon" type="radio" aria-label="${s}" value="${s}" ${r?.icon === s ? "checked" : ""}><span>${wt(s, 24)}</span></label>`).join("")}</div><label class="field">${u("নতুন নোটের ডিফল্ট টেমপ্লেট", "Default template for new notes")}<textarea name="template" rows="4" maxlength="600">${k(r?.template || "")}</textarea></label>` +
        (r
          ? $e(
              "deleteTag",
              u("ট্যাগ মুছুন", "Delete tag"),
              "trash",
              n,
              "act danger",
            )
          : ""),
      (s) => {
        const h = s.name.replace(/^#+/, "").trim();
        if (!h || T.tags.some((A) => A.id !== n && W(A.name) === W(h)))
          return He(u("অন্য একটি নাম দিন।", "Choose a unique name."));
        const y = {
          id: r?.id || pl(),
          name: h,
          color: s.color,
          icon: Li[s.icon] ? s.icon : "",
          template: String(s.template || "").slice(0, 600),
        };
        (r ? Object.assign(r, y) : T.tags.push(y), Wt(), c(y));
      },
    );
  }
  function Fi(n, c = n.tags, r = n.label) {
    (re(),
      Ot(
        u("ট্যাগ ও রং", "Tags and color"),
        `<div class="choices">${T.tags.map((s) => `<label class="choice"><input type="checkbox" name="tags" value="${s.id}" ${c.includes(s.id) ? "checked" : ""}><span><i class="tagdot" style="--color:${s.color}"></i>${k(s.name)}</span></label>`).join("")}</div>
        ${Bi("addMetaTag", u("নতুন ট্যাগ", "New tag"))}<p class="choose-label">${u("লেখার রং-চিহ্ন", "Color label")}</p>
        <div class="choices">${Wl("label", "", u("কোনোটিই নয়", "None"), r)}${E.map((s, h) => Wl("label", s, u("রং ", "Color ") + q(h + 1), r, "background:" + s, "swatch")).join("")}</div>`,
        (s, h) => {
          ((n.tags = new FormData(h).getAll("tags")),
            (n.label = s.label || ""),
            pa(n),
            Ae());
        },
      ),
      ($("[data-act=addMetaTag]").onclick = (s) => {
        s.stopPropagation();
        const h = new FormData($("#sheetForm")),
          y = h.getAll("tags");
        tu("", (A) => Fi(n, y.concat(A.id), h.get("label")));
      }));
  }
  la({
    bookForm: (n) => Wc(n),
    bookMenu: $r,
    newFolder: () => Pc(),
    renameFolder: () => Pc(!0),
    folderMenu: Zo,
    reorder: (n) => {
      const c = n.startsWith("folder");
      br(
        c ? Oe(F.id).folders : T.books,
        c ? F.folder : F.id,
        n.endsWith("up") ? -1 : 1,
      );
    },
    deleteFolder: () =>
      aa(
        u("ফোল্ডার মুছবেন?", "Delete folder?"),
        u("লেখাগুলো মূল খাতায় থাকবে।", "Entries will remain in the notebook."),
        () => {
          const n = Oe(F.id);
          ((n.folders = n.folders.filter((c) => c.id !== F.folder)),
            T.notes.forEach((c) => {
              c.folder === F.folder && (c.folder = "");
            }),
            (F.folder = ""),
            Wt(),
            Me());
        },
      ),
    deleteBook: (n) => {
      if (T.books.length <= 1) {
        Pt(
          u("অন্তত একটি খাতা থাকতে হবে।", "At least one notebook is required."),
        );
        return;
      }
      if (T.notes.some((c) => c.book === n)) {
        Ot(
          u("খাতায় লেখা আছে", "Notebook not empty"),
          `<p class="notice">${u("আগে লেখাগুলো অন্য খাতায় সরান। আর্কাইভ ও ট্র্যাশও দেখে নিন।", "Move the entries to another notebook first. Check the archive and trash too.")}</p>` + te('collectionMenu','archive',u('এই খাতার সংগ্রহ দেখুন','View notebook collections')),
        );
        return;
      }
      aa(u("খাতা মুছবেন?", "Delete notebook?"), ui(n), () => {
        ((T.books = T.books.filter((c) => c.id !== n)),
          X.book === n && (X.book = T.books[0].id),
          Wt(),
          Fe("home", {}, !1));
      });
    },
    relockBook: () => Fe('home', {shelfBook:F.id}, false),
    bookSearch: folder => searchFrom({book:F.id,folder},{fromBook:true}),
    tags: _l,
    tagForm: (n) => tu(n),
    addCats: () => {
      let n = 0;
      (ci.forEach((c, r) => {
        const s = u(c[1], c[2]);
          T.tags.some((h) => W(h.name) === W(c[1]) || W(h.name) === W(c[2])) ||
          (T.tags.push({
            id: pl(),
            name: s,
            color: E[r % E.length],
            icon: c[3],
            template: c[4],
          }),
          n++);
      }),
        Wt(),
        _l(),
        Pt(
          n
            ? u(q(n) + "টি বিভাগ যোগ হয়েছে", "Added " + n + " categories")
            : u("সব বিভাগ আগেই আছে", "All categories already exist"),
        ));
    },
    tagList: (n) => Fe("collection", { kind: "tag", tag: n }),
    deleteTag: (n) =>
      aa(
        u("ট্যাগ মুছবেন?", "Delete tag?"),
        u(
          "লেখাগুলো থেকে এই ট্যাগ সরে যাবে।",
          "This tag will be removed from all entries.",
        ),
        () => {
          ((T.tags = T.tags.filter((c) => c.id !== n)),
            T.notes.forEach((c) => (c.tags = c.tags.filter((r) => r !== n))),
            Wt(),
            Ae(),
            _l());
        },
      ),
  });
  function Wi(n, c = "") {
    return `<div class="fields">${Ql("book", u("খাতা", "Notebook"), No(!0), n.id, 'id="targetBook"')}<div id="targetFolder">${Ql("folder", u("ফোল্ডার", "Folder"), Za(n.id) ? Xc(n) : [["", u("তালাবদ্ধ", "Locked")]], c)}</div></div>`;
  }
  K.addEventListener("change", (n) => {
    if (n.target.id === "targetBook") {
      const c = Oe(n.target.value);
      $("#targetFolder").innerHTML = Ql(
        "folder",
        u("ফোল্ডার", "Folder"),
        Za(c.id) ? Xc(c) : [["", u("তালাবদ্ধ", "Locked")]],
        "",
      );
    }
  });
  function Uo(n) {
    re();
    const c = Be(n[0]) || j?.note;
    c &&
      Ot(
        u("লেখা সরিয়ে নিন", "Move entries"),
        Wi(Oe(c.book), c.folder),
        (r) => {
          wl(r.book, () => {
            const s = () => {
              for (const h of n) {
                const y = Be(h) || (j?.note.id === h ? j.note : null);
                y && ((y.book = r.book), (y.folder = r.folder), Ro(y));
              }
              (Wt(), Yt ? endSelection() : Ae(), Pt(u("সরানো হয়েছে", "Moved")));
            };
            !Oe(r.book).private &&
            n.some((h) => Oe((Be(h) || j?.note).book).private)
              ? aa(
                  u(
                    "ব্যক্তিগত খাতা থেকে সরাবেন?",
                    "Move out of a private notebook?",
                  ),
                  u(
                    "এই লেখাগুলোর জন্য আর আলাদা তালা থাকবে না।",
                    "These entries will no longer require the notebook PIN.",
                  ),
                  s,
                )
              : s();
          });
        },
        u("সরিয়ে নিন", "Move"),
      );
  }
  // A single selection surface replaces the normal list tools. The set is
  // always scoped to the displayed results, including long-pressed memories.
  let listTop = 0;
  function selectionTools() {
    const count = Yt.size, trash = F.kind === 'trash';
    const tools = [Ht('endSelect', 'x', u('বাছাই বন্ধ করুন', 'Cancel selection')),
      `<h1 class="cut" aria-live="polite">${count ? q(count) + u('টি বাছাই', ' selected') : u('লেখা বাছুন', 'Select entries')}</h1>`];
    if (count < xe.length) tools.push(Ht('selectAll', 'all', u('সব বাছুন', 'Select all')));
    if (count) {
      tools.push(trash ? Ht('batch','undo',u('ফিরিয়ে আনুন', 'Restore'), 'restore') : Ht('multiMove', 'move', u('সরিয়ে নিন','Move')));
      tools.push(Ht('multiDelete', 'trash', trash ? u('চিরতরে মুছুন', 'Delete forever') : u('মুছুন', 'Delete')));
      if (!trash) tools.push(Ht('multi', 'more', u('আরও','More')));
    }
    return tools.join('');
  }
  function beginSelection(id) {
    if (F.page === 'search' && Pl) {
      clearTimeout(Pl);
      Qo();
      if (id && !xe.some(note => note.id === id)) return;
    }
    if (!xe.length) return;
    listTop = $('.scroll', m)?.scrollTop || 0;
    Yt = new Set(id ? [id] : []);
    Me('', F.page === 'home' || F.page === 'diary' ? 0 : listTop);
    bkSync();
  }
  function endSelection() {
    Yt = null;
    Me('', listTop);
    bkSync();
  }
  function Ii(n) {
    if (!Yt) return beginSelection(n);
    Yt.has(n) ? Yt.delete(n) : Yt.add(n);
    const button = $(`.note-front[data-v="${n}"]`,m);
    button.setAttribute('aria-pressed', String(Yt.has(n)));
    button.closest('.note').classList.toggle('selected', Yt.has(n));
    $('.selection', m).innerHTML = selectionTools();
  }
  function eu() {
    const n = Array.from(Yt, (s) => Be(s)).filter(Boolean);
    if (!n.length) return;
    const r = [
          [
            "pin",
            "pin",
            n.every((s) => s.pin) ? u("পিন খুলুন", "Unpin") : u("পিন করুন", "Pin"),
          ],
          [
            "star",
            "star",
            n.every((s) => s.star)
              ? u("প্রিয় থেকে সরান", "Unfavorite")
              : u("প্রিয় করুন", "Favorite"),
          ],
          [
            "archive",
            "archive",
            n.every((s) => s.archived)
              ? u("আর্কাইভ থেকে ফেরান", "Unarchive")
              : u("আর্কাইভ করুন", "Archive"),
          ],
        ];
    const count = n.filter(yl).length;
    const save = count ? te('exportSelected','download',u('বাছাই করা লেখা রপ্তানি','Export selection'),'',je(count)) : '';
    Ot(je(n.length), r.map(([s, h, y]) => te("batch", h, y, s)).join("") + save);
  }
  function xa(n, c) {
    re();
    const r = c
      .map((A) => Be(A) || (j?.note.id === A ? j.note : null))
      .filter(Boolean);
    if (!r.length) return;
    if (n === "move") {
      Uo(c);
      return;
    }
    const s = n === "archive" ? "archived" : n,
      h = !r.every((A) => A[s]),
      y = () => {
        // Undo changes only the filing flags, never the entry text or a permanent deletion.
        const prior = n === 'trash' || n === 'archive'
          ? r.map(({ id, trash, archived }) => ({ id, trash, archived })) : null;
        if (n === "erase")
          ((T.notes = T.notes.filter((A) => !c.includes(A.id))), ql());
        else
          for (const A of r)
            (Ro(A),
              n === "trash"
                ? (A.trash = Date.now())
                : n === "restore"
                  ? ((A.trash = 0), (A.archived = !1))
                  : ["pin", "star", "archived"].includes(s) && (A[s] = h));
        (Wt(),
          Te(!1),
          j && ["archive", "trash", "erase"].includes(n)
            ? ((j.mode = "edit"), (j.returnMode = null), (j.findOpen = false), $l())
            : Yt ? endSelection() : Ae(),
          ["trash", "erase", "restore", "archive"].includes(n) &&
            Pt(
              {
                trash: u("ট্র্যাশে রাখা হয়েছে", "Moved to trash"),
                erase: u("চিরতরে মোছা হয়েছে", "Permanently deleted"),
                restore: u("ফিরিয়ে আনা হয়েছে", "Restored"),
                archive: h
                  ? u("আর্কাইভে রাখা হয়েছে", "Archived")
                  : u("খাতায় ফেরানো হয়েছে", "Unarchived"),
              }[n],
              prior ? 6600 : 2350,
              prior && r.every(note => Za(note.book)) ? () => {
                for (const {id, trash, archived} of prior) {
                  const note = Be(id);
                  if (note && Za(note.book)) Object.assign(note, {trash, archived});
                }
                Wt();
                Ae();
                Pt(u('আগের অবস্থায় ফিরেছে', 'Change undone'));
              } : null,
            ));
      };
    n === "erase"
      ? aa(
          u("চিরতরে মুছবেন?", "Delete forever?"),
          je(r.length) + u(" আর ফেরানো যাবে না।", " cannot be restored."),
          y,
          u("চিরতরে মুছুন", "Delete forever"),
        )
      : y();
  }
  function au(n) {
    Ot(
      u("মুছে ফেলা লেখা", "Trashed entry"),
      te("restoreOne", "undo", u("ফিরিয়ে আনুন", "Restore"), n.id) +
        te(
          "eraseOne",
          "trash",
          u("চিরতরে মুছুন", "Delete forever"),
          n.id,
          "",
          "danger",
        ),
    );
  }
  la({
    endSelect: endSelection,
    selectMode: () => beginSelection(),
    selectAll: () => {
      ((Yt = new Set(xe.map((n) => n.id))), Ae());
    },
    multi: eu,
    exportSelected: () => cc(xe.filter(note => Yt.has(note.id) && !note.trash && yl(note)), u('বাছাই করা লেখা','Selected entries')),
    multiMove: () => Uo([...Yt]),
    multiDelete: () => xa(F.kind === "trash" ? "erase" : "trash", [...Yt]),
    batch: (n) => xa(n, [...Yt]),
    quick: (n, c) => xa(n, [c.closest("[data-note]").dataset.note]),
    clearTrash: () =>
      xa(
        "erase",
        xe.map((n) => n.id),
      ),
    restoreOne: (n) => xa("restore", [n]),
    eraseOne: (n) => xa("erase", [n]),
  });
  const Mr = () => [
    ["todo", "todo", u("কাজের তালিকা", "To-do")],
    ["meeting", "meeting", u("মিটিং", "Meeting")],
    ["idea", "idea", u("নতুন ভাবনা", "Idea")],
    ["recipe", "recipe", u("রেসিপি", "Recipe")],
    ["travel", "travel", u("ভ্রমণকথা", "Travel log")],
    ["thanks", "heart", u("কৃতজ্ঞতা", "Gratitude")],
    ["goal", "goal", u("লক্ষ্য", "Goal")],
  ];
  function kr(n) {
    const c = {
      meeting: u(
        ["আলোচ্য বিষয়", "সিদ্ধান্ত", "পরের কাজ"],
        ["Agenda", "Decisions", "Action items"],
      ),
      idea: u(
        ["ভাবনাটা কী?", "কেন দরকার?", "প্রথম পদক্ষেপ"],
        ["The idea", "Why it matters", "First step"],
      ),
      recipe: u(
        ["উপকরণ", "প্রস্তুত প্রণালী", "টুকিটাকি"],
        ["Ingredients", "Method", "Tips"],
      ),
      travel: u(
        ["কোথায় গেলাম", "যা দেখলাম", "মনে রাখব"],
        ["Where I went", "What I saw", "A memory"],
      ),
      thanks: u(
        ["আজ যে তিনটি বিষয়ে কৃতজ্ঞ", "আজকের সেরা মুহূর্ত"],
        ["Three things I appreciate", "Best moment today"],
      ),
      goal: u(
        ["আমার লক্ষ্য", "সময়সীমা", "ছোট ছোট ধাপ"],
        ["My goal", "Deadline", "Small steps"],
      ),
    };
    if (n === "blank") return "";
    const r = at(3, () => `<div>${ze(!1)}<br></div>`);
    return n === "todo"
      ? r
      : c[n]
          .map(
            (s, h) =>
              `<h2>${k(s)}</h2>` +
              (h === 2 && ["meeting", "goal"].includes(n)
                ? r
                : h === 0 && n === "recipe"
                  ? "<ul><li><br></li></ul>"
                  : h === 0 && n === "thanks"
                    ? "<ol><li><br></li><li><br></li><li><br></li></ol>"
                    : "<p><br></p>"),
          )
          .join("");
  }
  function lu() {
    if (F.kind === "capsules") {
      Wo();
      return;
    }
    const n = Oe(scopeBook()) || Ao();
    const plates = {todo:'watch', meeting:'boi', idea:'lantern', recipe:'cha', travel:'nouka', thanks:'hridoy', goal:'pahar', letter:'dak'};
    const templates = [...Mr(), ['letter', 'mail', u('সময়ের খাম', 'Capsule')]];
    Ot(
      u("নতুন লেখা", "New entry"),
      `${Wi(n, F.folder || "")}${tl('template', pageLabel(), 'pen', 'blank', 'full')}
        ${F.kind === 'tag' && dl(F.tag)?.template ? te('template', 'tag', u('ট্যাগের ছাঁচে লিখুন','Use tag template'), 'tag', '#'+dl(F.tag).name) : ''}
        <div class="format-grid stationery">${templates.map(([key,, label]) =>
          `<button type="button" class="fmt" data-act="${key === 'letter' ? 'letter' : 'template'}" data-v="${key}">${vignette(plates[key])}${label}</button>`
        ).join('')}</div>`,
    );
  }
  const pageLabel = () => u('নতুন পাতা', 'New page');
  const entryTags = () => F.kind === 'tag' && dl(F.tag) ? [F.tag] : [];
  // A date belongs to a page, not to a separate kind of editor. Starting a
  // second page on the same day must never take over an existing entry.
  function startEntry(day = st(), template = 'blank') {
    if (!Kt(day)) return;
    const book = Oe($('#targetBook', K)?.value) || Oe(scopeBook()) || Ao();
    const folder = $('#targetFolder select', K)?.value ?? (book.id === F.id ? F.folder : '');
    const html = template === 'tag' ? qi(dl(F.tag).template) : kr(template);
    wl(book.id, () => vi(An(book.id, {
      day, prompt:ri(day), folder:folder || '', tags:entryTags(), html,
    }), template !== 'blank'));
  }
  la({ new: lu, template: key => startEntry(F.date || st(), key) });
  const Ln = ["title", "html", "thanks", "highlight", "weather"],
    historyPoints = new WeakMap(),
    Nn = (n) => Object.fromEntries(Ln.map((c) => [c, n[c]]));
  function Ro(n) {
    Be(n.id) || T.notes.unshift(n);
  }
  function pa(n) {
    // Whitespace, or undoing the first keystroke in a new page, should not
    // leave a phantom entry. Never prune a pre-existing or marked page.
    if (j?.fresh && n === j.note && !n.title.trim() && !n.pin && !n.star && !n.archived && !n.trash &&
        !n.tags.length && !n.label && !n.art && !n.deco?.length && !n.capsule && !n.mood && !n.energy &&
        !n.feeling && !Vl(n).trim() && !/(?:<img |<hr\b|data-deco=)/.test(n.html)) {
      if (!Be(n.id)) return;
      T.notes = T.notes.filter(note => note !== n);
      return Wt();
    }
    return (Ro(n), (n.updated = Date.now()), Wt());
  }
  function vi(n, c = !1, r = !1, s = "edit", direction = 1) {
    if (!Za(n.book) || Rt) return;
    Qe = !1;
    const h = !Be(n.id), order = r ? j?.order : null, returnMode = r ? j?.returnMode : null;
    (j && qn(),
      r || ka.push({ ...F, scroll: $(".scroll", m)?.scrollTop || 0 }),
      Te(!1),
      (Yt = null),
      (F = { page: "editor" }),
      (j = {
        note: n,
        mode: s,
        order, returnMode,
        query: s === 'read' && ka.at(-1)?.page === 'search' ? wa : '',
        direction,
        fresh: h,
        dirty: !1,
        timer: 0,
        undo: [Nn(n)],
        step: 0,
        last: 0,
        range: null,
        composing: !1,
      }),
      h && c && pa(n),
      Me(r ? '' : 'turn'),
      bkSync(),
      h &&
        !c &&
        s === "edit" &&
        $("#noteTitle")?.focus({ preventScroll: !0 }));
  }
  function Bo(n) {
    const c = Be(n);
    if (c) {
      if (Yt) {
        Ii(n);
        return;
      }
      if (c.trash) {
        au(c);
        return;
      }
      wl(c.book, () => {
        if (c.capsule && c.capsule > st()) {
          Ot(
            u("সময়ের খাম", "Time capsule"),
            `<div class="empty">${wt("mail", 52)}<h3>${u("খোলা যাবে ", "Opens ") + v(c.capsule, "date")}</h3><p class="sub">${u("ততদিন চিঠিটা বন্ধ থাকুক।", "Your letter is sealed until then.")}</p></div>`,
          );
          return;
        }
        vi(c, !1, !1, "read");
      });
    }
  }
  function qn() {
    if (!j) return;
    const n = j.note;
    if (
      (clearTimeout(j.timer),
      re(),
      Tt.flush(),
      (j = null),
      n.html.includes("data-photo=") || Object.keys(T.photos).length)
    ) {
      const c = Object.keys(T.photos).length;
      (ql(), c !== Object.keys(T.photos).length && Wt());
    }
    !Ft && Be(n.id) && Qn();
  }
  function Ye(n = !1) {
    const c = j;
    if (!c || c.mode === "read") return;
    (n && (c.last = 0), (c.dirty = !0), clearTimeout(c.timer));
    syncHistory();
    const r = $("#saved");
    (r && (r.dataset.state = 'saving', r.textContent = u("সেভ হচ্ছে", "Saving")),
      (c.timer = setTimeout(() => {
        j === c && !c.composing && re();
      }, 210)));
  }
  function re() {
    const n = j;
    if (!n || !n.dirty || !$("#writing")) return;
    ((n.dirty = !1), clearTimeout(n.timer));
    const c = n.note;
    ((c.html = Eo($("#writing"))), (c.title = $("#noteTitle").value));
    for (const h of nt("[data-extra]", m)) c[h.dataset.extra] = h.value;
    const r = Nn(c),
      s = performance.now();
    (Ln.some((h) => r[h] !== n.undo[n.step][h]) &&
      (historyPoints.set(r, editorPoint()),
      (n.undo.length = n.step + 1),
      !n.last || s - n.last > 950 || n.step === 0
        ? (n.undo.push(r),
          n.undo.length > 60 && n.undo.shift(),
          (n.step = n.undo.length - 1),
          (n.last = s))
        : (n.undo[n.step] = r),
      pa(c)),
      to());
  }
  function Go(n) {
    re();
    const c = j,
      r = c.step + n;
    if (!c.undo[r]) {
      Pt(
        n < 0
          ? u("আর পেছানো যাবে না", "Nothing to undo")
          : u("আর এগোনো যাবে না", "Nothing to redo"),
      );
      return;
    }
    const field = Ln.find(key => c.undo[r][key] !== c.undo[c.step][key]);
    const point = historyPoints.get(c.undo[r]);
    ((c.step = r),
      (c.last = 0),
      (c.range = null),
      Object.assign(c.note, c.undo[r]),
      pa(c.note));
    const s = $("#writing");
    ((s.innerHTML = c.note.html),
      fi(s),
      ($("#noteTitle").value = c.note.title),
      bi());
    for (const h of nt("[data-extra]", m)) h.value = c.note[h.dataset.extra];
    if (field && field !== 'html') {
      const id = field === 'title' ? 'noteTitle' : field;
      resumeWriting(point?.field === id ? point : {field:id, offset:c.note[field].length});
    } else if (point?.path) resumeWriting(point);
    else Ea();
    to();
  }
  function bi(n = $("#noteTitle")) {
    n && ((n.style.height = "auto"), (n.style.height = n.scrollHeight + "px"));
  }
  // The preview has its own DOM. Keep a path, not a range into a discarded
  // document. A search hit takes precedence over the previous insertion point.
  function editorPoint() {
    const input = j.field === 'noteTitle' ? $('#noteTitle') : $(`[data-extra="${j.field}"]`,m);
    return input ? {field:j.field, offset:input.selectionEnd} : writingPoint(j.range?.endContainer,j.range?.endOffset);
  }
  function writingPoint(node, offset) {
    if (!node) return;
    const field = (node.parentElement || node).closest('.readtitle,[data-read-field]');
    if (field) return { field: field.dataset.readField || 'noteTitle', offset };
    const path = [];
    while (node && !node.matches?.('#writing,.copy.readcopy')) {
      if (!node.parentNode) return;
      path.unshift(Array.prototype.indexOf.call(node.parentNode.childNodes, node));
      node = node.parentNode;
    }
    if (node) return { path, offset };
  }
  function resumeWriting(point) {
    if (point?.field) {
      const input = point.field === 'noteTitle' ? $('#noteTitle') : $(`[data-extra="${point.field}"]`,m);
      if (input) {
        const details = input.closest('details');
        if (details) details.open = true;
        input.focus({preventScroll:true});
        input.setSelectionRange(point.offset, point.offset);
        input.scrollIntoView({block:'nearest'});
        return;
      }
    }
    const editor = $('#writing');
    editor.focus({preventScroll:true});
    if (!point?.path) return;
    const end = point.path.reduce((node,i) => node?.childNodes[i], editor);
    if (!end || (end.nodeType === 1 ? end : end.parentElement)?.closest('[contenteditable=false]')) return;
    j.range = document.createRange();
    j.range.setStart(end, Math.min(point.offset,end.length ?? end.childNodes.length));
    j.range.collapse(true);
    Ea();
    en();
  }
  function Pi(n) {
    if (!j || j.mode === n) return;
    re();
    bkSync();
    if (j.mode !== 'read' && n !== 'read') {
      // Preserve the actual editing nodes, selection and undo stack.
      j.mode = n;
      j.last = 0;
      $('.editor',m).classList.toggle('focusmode', n === 'focus');
      $('.exitfocus',m).hidden = n !== 'focus';
      Ea();
      if (n === 'focus') Mi(); else requestAnimationFrame(en);
      return;
    }
    const paper = $('.paper',m);
    const position = paper.scrollTop / Math.max(1,paper.scrollHeight - paper.clientHeight);
    if (n === 'read') {
      j.point = editorPoint();
      j.toolsLeft = $('.toolstrip',m).scrollLeft;
    } else if (j.hit) {
      j.point = writingPoint(j.hit.end, j.hit.to);
    }
    j.returnMode = j.returnMode === n ? null : j.mode;
    j.mode = n;
    j.findOpen = false;
    j.find = null;
    j.hit = null;
    j.query = '';
    Me();
    const next = $('.paper',m);
    next.scrollTop = position * (next.scrollHeight - next.clientHeight);
    if (n === 'edit') {
      $('.toolstrip',m).scrollLeft = j.toolsLeft || 0;
      resumeWriting(j.point);
    }
    if (n === 'focus') { Ea(); Mi(); }
  }
  const iu = () => [
    ["undo", "undo", u("পেছান", "Undo")],
    ["redo", "redo", u("এগোন", "Redo")],
    ["image", "image", u("ছবি", "Photo")],
    ["todo", "todo", u("চেকলিস্ট", "Checklist")],
    ["bold", "bold", u("মোটা", "Bold")],
    ["italic", "italic", u("বাঁকা", "Italic")],
    ["underline", "underline", u("নিচে দাগ", "Underline")],
    ["strikeThrough", "strikeThrough", u("কেটে দিন", "Strike")],
    ["paragraph", "para", u("সাধারণ অনুচ্ছেদ", "Paragraph")],
    ["removeFormat", "x", u("বিন্যাস মুছুন", "Clear style")],
    ["highlight", "high", u("হাইলাইট", "Highlight")],
    ["color", "ink", u("কালির রং", "Ink color")],
    ["h1", "h1", u("শিরোনাম ১", "Heading 1")],
    ["h2", "h2", u("শিরোনাম ২", "Heading 2")],
    ["h3", "h3", u("শিরোনাম ৩", "Heading 3")],
    ["quote", "quote", u("উদ্ধৃতি", "Quote")],
    ["insertUnorderedList", "list", u("তালিকা", "Bullets")],
    ["insertOrderedList", "numbers", u("নম্বর", "Numbered")],
    ["divider", "divider", u("বিভাজক", "Divider")],
    ["link", "link", u("লিংক", "Link")],
    ["justifyLeft", "align", u("বাঁ দিকে", "Left")],
    ["justifyCenter", "center", u("মাঝে", "Center")],
    ["justifyRight", "end", u("ডান দিকে", "Right")],
    ["sticky", "sticky", u("স্টিকি নোট", "Sticky note")],
    ["clip", "clip", u("পেপার-ক্লিপ", "Paper clip")],
    ["washi", "washi", u("ওয়াশি-টেপ", "Washi tape")],
    ["outdent", "outdent", u("ভেতর থেকে বের করুন", "Outdent")],
    ["indent", "indent", u("ভেতরে সরান", "Indent")],
  ];
  // Count graphemes, not individual Bengali vowel signs or parts of an emoji.
  function Yo(n) {
    const text = Vl(n), cache = _c.get(n);
    if (cache.counted !== text) {
      const plain = text.replace(/\[[x ]\] ?/g, '').replace(/\n/g, '');
      let chars = 0;
      for (const part of letters(plain)) if (part) chars++;
      Object.assign(cache, {counted:text, chars, words:Nl(text)});
    }
    const {words, chars} = cache;
    return [q(words) + u(' শব্দ', words === 1 ? ' word' : ' words'),
      q(chars) + u(' অক্ষর', chars === 1 ? ' char' : ' chars'),
      q(Math.max(1, Math.ceil(words / 200))) + u(' মিনিট',' min')].join(' · ');
  }
  function syncHistory() {
    if (!j || j.mode === 'read') return;
    const undo = $('[data-act=format][data-v=undo]', I);
    const redo = $('[data-act=format][data-v=redo]', I);
    if (undo) undo.disabled = !j.dirty && j.step === 0;
    if (redo) redo.disabled = j.dirty || j.step === j.undo.length - 1;
  }
  function to() {
    const n = $("#counts"),
      c = $("#saved");
    if (!j) return;
    const r = j.note;
    // A quick switch to preview may beat the storage write. Publish the
    // timestamp only after it succeeds, including when retrying a failed save.
    const time = $('.page-saved',m);
    const state = Wa ? 'error' : j.dirty || Ia ? 'saving' : Be(r.id) ? 'saved' : 'draft';
    if (time && state === 'saved' && (time.hidden || time.dataset.at !== String(r.updated))) time.outerHTML = pageTime(r);
    if (time && (state === 'draft' || state === 'error')) time.hidden = true;
    if (!n || !c) return;
    syncHistory();
    const counts = Yo(r);
    if (n.title !== counts) {
      n.title = counts;
      n.innerHTML = counts.split(' · ').map((part,i) => i ? `<span> · ${part}</span>` : part).join('');
    }
    c.dataset.state = state;
    c.textContent = {error: u('সেভ হয়নি','Not saved'), saving: u('সেভ হচ্ছে','Saving'),
      saved: u('সেভ হয়েছে · ','Saved · ') + Z(r.updated), draft: u('খসড়া','Draft')}[state];
  }
  function Sr(n) {
    return `<div class="editlabels row wrap">${n.tags
      .map((c) => dl(c))
      .filter(Boolean)
      .map(
        (c) =>
          `<span class="small"><i class="tagdot" style="--color:${c.color}"></i>${k(c.name)}</span>`,
      )
      .join(
        "",
      )}${n.label ? `<i class="tagdot" style="--color:${n.label}"></i>` : ""}</div>`;
  }
  function notebookMark(id, size) {
    return Oe(id)?.private
      ? `${wt('lock',size)}<span class="sr-only">${u('তালা দেওয়া খাতা: ', 'Protected notebook: ')}</span>`
      : wt('book',size);
  }
  function ma(n, c) {
    if (c) {
      const label = u('পাতায় খুঁজুন','Find on page');
      return `<header class="top reader-top">${da()}<span class="grow book-crumb">${notebookMark(n.book,18)}<span class="cut">${k(ui(n.book))}</span></span>
        ${Ht('findPage','search',label)}${Ht('mode','pen',u('লেখা সম্পাদনা','Edit entry'),'edit')}${Ht('editMenu','more',u('আরও','More'))}</header>
        <div class="paper-find" id="paperFind" role="search" aria-label="${label}" hidden>
          <label>${wt('search',17)}<input id="findText" type="search" aria-label="${label}" autocomplete="off" placeholder="${label}" maxlength="500" enterkeyhint="search"><output for="findText" aria-live="polite"></output></label>
          ${Ht('findPage','up',u('আগের মিল','Previous match'),'-1')}${Ht('findPage','down',u('পরের মিল','Next match'),'1')}${Ht('findPage','x',u('খোঁজা বন্ধ করুন','Close find'),'close')}
        </div>`;
    }
    const h = iu(),
      y = [
        [
          Ht("deco", "palette", u("পাতার নকশা", "Page art")),
          Ht("formats", "format", u("সব সরঞ্জাম", "All tools")),
        ],
        ...[
          [0, 2],
          [2, 4],
          [4, 8],
          [8, 10],
          [10, 12],
          [12, 16],
          [16, 20],
          [20, 23],
          [23, 26],
          [26, 28],
        ].map(([R, D]) =>
          h.slice(R, D).map(([Y, J, W]) => Ht("format", J, W, Y)),
        ),
      ];
    return (
      y.push([Ht("mode", "focus", u("মনোযোগ", "Focus"), "focus")]),
      `<header class="top editor-top">${da()}<div class="toolstrip" role="toolbar" aria-label="${u("লেখার সরঞ্জাম", "Formatting tools")}" aria-orientation="horizontal">${y.map((R) => R.join("")).join('<i class="splitbar"></i>')}</div>${Ht('mode','read',u('পড়ে দেখুন','Read preview'),'read')}${Ht("editMenu", "more", u("আরও", "More"))}</header>`
    );
  }
  function savedLabel(note) {
    return u('সেভ হয়েছে: ', 'Saved: ') + $t(currentDay(X.zone,note.updated)) + ' · ' + Z(note.updated);
  }
  function pageTime(note) {
    if (!Be(note.id) || (note === j?.note && (Ia || Wa))) return '<time class="page-saved" hidden></time>';
    const label = savedLabel(note), sameDay = tt(note) === currentDay(X.zone, note.updated);
    return `<time class="page-saved${sameDay ? '' : ' different-day'}" data-at="${note.updated}" datetime="${new Date(note.updated).toISOString()}" aria-label="${label}" title="${label}">${wt('clock',14)}${sameDay ? Z(note.updated) : label}</time>`;
  }
  function $i(n, c) {
    const day = tt(n), r = n.prompt >= 0 ? n.prompt : ri(day),
      s = [n.mood ? k(Zi(n)) : '', n.energy ? `${q(n.energy)}/${q(5)}` : '', k(n.feeling)].filter(Boolean).join(' · '),
      icon = n.mood ? _i(n) : wt('smile', 18),
      h = s
        ? `<span class="mood-inline">${icon}<span>${s}</span></span>`
        : "",
      y = `<button type="button" class="act mood-trigger" data-act="mood">${icon}<span>${s || k(u("মন কেমন?", "How are you?"))}</span></button>`;
    const lunar = X.hijriDate ? `<span class="hijri-date">${hijriDate(new Date(day+'T12:00:00Z'), Et(), X.hijriAdjust)}</span>` : '';
    const destination = c ? '' : `<span class="date-sub">${notebookMark(n.book,15)}<span class="cut" title="${k(ui(n.book))}">${k(ui(n.book))}</span></span>`;
    return `<div class="paper-head"><div class="spread head-row"><div class="date"><div class="date-line"><time datetime="${day}">${Dt(day)}, ${$t(day)}</time>${pageTime(n)}</div>${lunar}${destination}</div>${c ? h : y}</div>
        ${c ? "" : `<div class="spread mood-row">${Ht("shuffle", "shuffle", u("অন্য প্রশ্ন", "Another prompt"))}<div class="prompt grow"><button class="grow" id="prompt" type="button" data-act="usePrompt">${k(Ll(r))}</button></div></div>`}</div>`;
  }
  function ou(n, c) {
    const r = [
      ["thanks", u("আজ যা নিয়ে কৃতজ্ঞ", "Grateful for")],
      ["highlight", u("দিনের সেরা মুহূর্ত", "Highlight of the day")],
      ["weather", u("আবহাওয়া ও স্থান", "Weather and place")],
    ];
    return c
      ? r
          .filter(([s]) => n[s])
          .map(
            ([s, h]) =>
              `<div class="insight"><h3>${h}</h3><p class="readcopy wraptext" data-read-field="${s}">${k(n[s])}</p></div>`,
          )
          .join("")
      : `<details class="diaryextra" ${r.some(([s]) => n[s]) ? "open" : ""}><summary>${u("কৃতজ্ঞতা, সেরা মুহূর্ত ও আবহাওয়া", "Gratitude, highlight and weather")}</summary>
        ${r.map(([s, h]) => (s === "weather" ? Zt(s, h, n[s], "text", 'data-extra="weather" maxlength="160"') : pi(s, h, n[s], `data-extra="${s}"`))).join("")}</details>`;
  }
  function pageContent(r,s) {
    const y = u("শিরোনাম", "Title"),
      A = u("এখানে লিখুন...", "Write here...");
    return `${Tt.layer(r)}
            <div class="paper-inner">
            ${$i(r, s)}
            ${Sr(r)}${
              s
                ? `<h1 class="readtitle">${k($a(r))}</h1><div class="copy readcopy">${r.html || `<p class="muted">${u("এই পাতায় এখনও কিছু লেখা হয়নি।", "This page is still blank.")}</p>`}</div>`
                : `<textarea class="notetitle" id="noteTitle" rows="1" aria-label="${y}" placeholder="${y}" maxlength="300" enterkeyhint="next" dir="auto">${k(r.title)}</textarea>
              <div contenteditable="true" dir="auto" role="textbox" aria-multiline="true" aria-label="${A}" spellcheck="true" data-placeholder="${A}" class="copy writing" id="writing">${r.html}</div>`
            }
            ${ou(r, s)}
            ${s ? `<p class="read-colophon">${Yo(r)}</p>` : ""}
            </div>`;
  }
  function cu(n = "", c = 0) {
    const r = j.note,
      s = j.mode === "read",
      h = j.mode === "focus";
    j.range = null;
    if (
      ((m.innerHTML = `<div class="editor ${s ? "reading" : ""} ${h ? "focusmode" : ""}">${ma(r, s)}${s ? '' : `<button type="button" data-act="mode" data-v="edit" class="tool exitfocus" ${h ? '' : 'hidden'} aria-label="${u("মনোযোগ মোড বন্ধ করুন", "Exit focus mode")}">${wt("exit")}</button>`}
        <div class="editor-body">
          <div class="editor-main">
            <article class="scroll paper diarypage ${n === "turn" ? "turn" : ""}" data-side="${j.direction < 0 ? 'left' : 'right'}" data-line="${X.paper}">${pageContent(r,s)}</article>
            ${s ? pageLinks(true) : '<div class="statusline"><span class="cut" id="counts"></span><span class="cut" id="saved" aria-live="polite"></span></div>'}
          </div>
          
        </div></div>`),
      fi(),
      bi(),
      to(),
      (() => {
        const R = $(".toolstrip");
        if (R) {
          const D = () => {
            R.classList.toggle('past-start', R.scrollLeft > 4);
            R.classList.toggle('at-end', R.scrollLeft + R.clientWidth >= R.scrollWidth - 4);
          };
          R.addEventListener('scroll', D, {passive:true});
          R.addEventListener('wheel', event => {
            if (event.ctrlKey || event.shiftKey || event.deltaX || !event.deltaY) return;
            event.preventDefault();
            R.scrollLeft += event.deltaY * (event.deltaMode === 1 ? 18 : 1);
          }, {passive:false});
          R.addEventListener('keydown', event => {
            if (!['ArrowLeft','ArrowRight','Home','End'].includes(event.key)) return;
            event.preventDefault();
            const tools = nt('button:enabled', R), i = tools.indexOf(event.target);
            const target = {ArrowLeft:i-1, ArrowRight:i+1, Home:0, End:tools.length-1}[event.key];
            tools[target]?.focus();
          });
          D();
        }
      })(),
      ($(".paper").scrollTop = c),
      Tt.watch(),
      watchInk($('.paper .copy')),
      s)
    )
    {
      for (const R of nt("[data-tick]", m))
        (R.setAttribute("aria-disabled", "true"), (R.tabIndex = -1));
      m.focus({preventScroll:true});
      connectFind();
    }
  }
  function connectFind() {
    const paper = $('.paper',m), bar = $('#paperFind',m), button = $('.reader-top [data-act=findPage]',m);
    const input = $('#findText',bar), count = $('output',bar), session = j;
    button.setAttribute('aria-controls', bar.id);
    button.setAttribute('aria-keyshortcuts','Control+f Meta+f');
    button.setAttribute('aria-expanded','false');
    let hits = [], index = 0, timer;
    function step(by) {
      if (!hits.length) return;
      index = (index + by + hits.length) % hits.length;
      count.textContent = `${q(index+1)} / ${q(hits.length)}`;
      session.hit = hits[index];
      showHit(paper,hits[index]);
    }
    function refresh() {
      if (!bar.isConnected) return;
      clearTimeout(timer);
      session.query = input.value;
      session.hit = null;
      hits = findInk(paper, highlights(input.value));
      index = 0;
      count.textContent = input.value.trim() ? u('মেলেনি','No match') : '';
      for (const b of nt('button:not([data-v=close])',bar)) b.disabled = hits.length < 2;
      step(0);
    }
    function toggle(open, focus = true) {
      bar.hidden = !open;
      session.findOpen = open && focus;
      bkSync();
      button.classList.toggle('on',open);
      button.setAttribute('aria-expanded',String(open));
      if (!open) input.value = '';
      refresh();
      if (focus) {
        (open ? input : button).focus({preventScroll:true});
        if (open) input.select();
      }
    }
    session.find = action => {
      if (action === '1' || action === '-1') return step(Number(action));
      toggle(action === 'open' || (!action && bar.hidden));
    };
    input.oninput = e => {
      clearTimeout(timer);
      if (!e.isComposing) timer = setTimeout(refresh, 105);
    };
    input.oncompositionend = refresh;
    input.onkeydown = e => {
      if (e.key !== 'Enter' || e.isComposing) return;
      e.preventDefault();
      if (session.query !== input.value) refresh();
      else step(e.shiftKey ? -1 : 1);
    };
    if (session.query) {
      input.value = session.query;
      toggle(true,false);
      if (!hits.length) toggle(false,false);
    }
  }
  // Keep page turns inside the originating folder, collection or search.
  function pageLinks(reading) {
    const source = ka[ka.length - 1];
    const diary = source?.page === 'diary';
    const terms = source?.page === 'search' ? searchTerms() : null;
    const pages = T.notes.filter(note => {
      if (terms) return pr(note,terms);
      if (source?.page === 'collection') return inCollection(note,source.kind,source) && yl(note);
      return Pa(note);
    });
    j.neighbors = null;
    if (!pages.includes(j.note)) return '';
    // Editing can change the sort field. Keep the open book's sequence stable
    // until it is closed, still rechecking visibility on every turn.
    if (j.order) pages.sort((a,b) => (j.order.get(a.id) ?? Infinity) - (j.order.get(b.id) ?? Infinity));
    else {
      if (terms || source?.page === 'collection') listOrder(pages);
      else pages.sort((a,b) => diary ? tt(a).localeCompare(tt(b)) : b.updated - a.updated);
      j.order = new Map(pages.map((page,i) => [page.id,i]));
    }
    const at = pages.indexOf(j.note);
    if (source && at >= source.limit) source.limit = at + 1;
    j.neighbors = { '-1': pages[at-1], '1': pages[at+1] };
    if (pages.length < 2) return '';
    const prev = at ? $e('adjacent', u('আগের পাতা', 'Previous'), 'left', '-1') : '';
    const next = j.neighbors[1] ? `<button type="button" class="act" data-act="adjacent" data-v="1">${u('পরের পাতা', 'Next')}${wt('right',17)}</button>` : '';
    return `<div class="page-turns${reading ? ' readbar' : ''}">${prev}<span>${q(at+1)} / ${q(pages.length)}</span>${next}</div>`;
  }
  // The new page sits still under a rolling fold. Only commit a turn after
  // release, so reversing a drag leaves selection, scroll and undo untouched.
  function beginTurn(direction, y) {
    if (!j || j.composing || j.turning || Rt || !K.hidden) return;
    re();
    if (!j.neighbors) pageLinks(false);
    const session = j, paper = $('.paper',m), mode = session.mode;
    const width = paper.clientWidth, height = paper.clientHeight;
    const more = paper.scrollHeight - height;
    const within = mode === 'read' && !j.neighbors?.[1] && !j.neighbors?.[-1] && more > 24;
    const top = within ? ct(paper.scrollTop + direction * (height - X.size * X.spacing),0,more) : 0;
    const next = within ? session.note : session.neighbors?.[direction];
    if (!next || !yl(next) || next.trash || (within && Math.abs(top-paper.scrollTop)<2)) return;
    const bias = y === undefined ? .72 : ct((y-paper.getBoundingClientRect().top)/height,0,1);
    const layer = document.createElement('div');
    const moving = !bl();
    let progress = 0, face, curl;
    if (moving) {
      layer.className = 'turn-layer';
      layer.inert = true;
      layer.setAttribute('aria-hidden','true');
      layer.style.height = height + 'px';
      layer.style.setProperty('--stock',getComputedStyle(paper).getPropertyValue('--leaf'));
      layer.innerHTML = `<div class="next-leaf"><article class="scroll paper diarypage" data-line="${X.paper}">${pageContent(next,mode === 'read')}</article></div><div class="leaf-curl"></div>`;
      face = layer.firstElementChild;
      curl = layer.lastElementChild;
      // The preview must not take over the real editor's IDs or save path.
      for (const field of nt('[id]',face)) field.removeAttribute('id');
      const painting = $('.river-paper',I).cloneNode(true);
      $('defs',painting)?.remove();
      face.prepend(painting);
      paper.after(layer);
      const preview = $('.paper',face);
      fi(preview);
      bi($('.notetitle',preview));
      Tt.fit(preview,next);
      preview.scrollTop = top;
      previewInk($('.copy',preview));
    }
    session.turning = true;
    const paint = fraction => {
      progress = ct(fraction,0,1);
      if (!moving) return;
      const bend = Math.sin(progress * Math.PI), x = width * (direction > 0 ? 1-progress : progress);
      const slope = direction * (bias-.44) * Math.min(width*.3,height*.28) * bend;
      const end = direction > 0 ? '100%' : '0%';
      face.style.clipPath = `polygon(${x+slope}px 0,${end} 0,${end} 100%,${x-slope}px 100%)`;
      curl.style.transform = `translate3d(${x}px,0,0) skewX(${Math.atan(-2*slope/height)}rad) scaleX(${direction})`;
      curl.style.setProperty('--roll', Math.min(width*.18,125) * bend + 'px');
      curl.style.opacity = Math.min(1, bend*6);
    };
    const finish = commit => {
      const from = progress, start = performance.now(), duration = moving ? (commit ? 135+220*(1-from) : 180) : 0;
      function frame(now) {
        const valid = j === session && paper.isConnected && K.hidden && mode === session.mode && !Rt;
        const t = duration ? ct((now-start)/duration,0,1) : 1;
        if (valid && t < 1) {
          paint(from + ((commit ? 1 : 0)-from) * (from ? 1-(1-t)**3 : t*t*(3-2*t)));
          requestAnimationFrame(frame);
          return;
        }
        session.turning = false;
        layer.remove();
        if (!valid || !commit || !yl(next) || next.trash) return;
        if (within) paper.scrollTop = top;
        else vi(next,false,true,mode,direction);
      }
      frame(start);
    };
    return {direction,width,paint,finish};
  }
  function Vo(n) {
    if (!K.hidden) Te(false);
    beginTurn(Number(n))?.finish(true);
  }
  function uu() {
    re();
    const n = j.note,
      c = j.mode === "read",
      r = [
        ...(c ? [["edit", "pen", u("এডিট", "Edit")]] : []),
        [
          "star",
          "star",
          n.star
            ? u("প্রিয় থেকে সরান", "Unfavorite")
            : u("প্রিয় করুন", "Favorite"),
        ],
        ...(c ? [["deco", "palette", u("পাতার নকশা", "Page art")]] : []),
        ["meta", "tag", u("ট্যাগ ও রং", "Tags and color")],
        ["move", "move", u("সরান", "Move")],
        ["pin", "pin", n.pin ? u("পিন খুলুন", "Unpin") : u("পিন", "Pin")],
        ["style", "settings", u("কাগজ ও হরফ", "Paper")],
        ["share", "share", u("শেয়ার", "Share")],
        ["export", "download", u("রপ্তানি", "Export")],
        [
          "archive",
          "archive",
          n.archived ? u("ফেরান", "Unarchive") : u("আর্কাইভ", "Archive"),
        ],
        ["trash", "trash", u("মুছুন", "Delete")],
      ];
    Ot(
      $a(n),
      `<div class="sub">${Yo(n)}<br>${u("শেষ সম্পাদনা: ", "Last edited: ") + v(currentDay(X.zone,n.updated), "date") + " · " + Z(n.updated)}</div>
        <div class="format-grid">${r.map(([s, h, y]) => $e("noteAction", y, h, s, "fmt")).join("")}</div>${c ? '' : pageLinks(false)}`,
    );
  }
  function Xo(n) {
    re();
    const c = j.note;
    switch (n) {
      case "meta":
        return Fi(c);
      case "deco":
        return Tt.openDeco();
      case "edit":
      case "focus":
      case "read":
        return Pi(n);
      case "share":
        return Bn(c);
      case "export":
        return cc([c], $a(c));
      case "style":
        return Ot(u('কাগজ ও হরফ', 'Paper and type'), ln());
      default:
        return xa(n, [c.id]);
    }
  }
  function Aa() {
    const n = $("#writing"),
      c = getSelection();
    if (!j || !n || !c?.rangeCount) return;
    const r = c.getRangeAt(0);
    if (n.contains(r.commonAncestorContainer)) j.range = r.cloneRange();
    else return;
    j.mode === "focus" && Mi();
    const s = (D, Y) => {
      const J = $(`.toolstrip [data-v="${D}"]`);
      J &&
        (J.classList.toggle("on", !!Y),
        J.setAttribute("aria-pressed", String(!!Y)));
    };
    for (const D of [
      "bold",
      "italic",
      "underline",
      "strikeThrough",
      "insertOrderedList",
      "insertUnorderedList",
    ])
      try {
        s(D, document.queryCommandState(D));
      } catch {}
    const h =
        r.startContainer.nodeType === 1
          ? r.startContainer
          : r.startContainer.parentElement,
      y = h?.closest("#writing h1,#writing h2,#writing h3"),
      A = h?.closest(
        "#writing p,#writing div,#writing li,#writing h1,#writing h2,#writing h3,#writing blockquote",
      );
    for (const D of ["h1", "h2", "h3"]) s(D, y?.tagName === D.toUpperCase());
    (s("quote", !!h?.closest("#writing blockquote")),
      s(
        "paragraph",
        !y &&
          !h?.closest("#writing blockquote,#writing li") &&
          !/^(sticky|clip)/.test(A?.getAttribute("data-deco") || "") &&
          !A?.querySelector(":scope > [data-tick]"),
      ),
      s("todo", !!A?.querySelector(":scope > [data-tick]")),
      s("link", !!h?.closest("#writing a")),
      s("sticky", /^sticky/.test(A?.getAttribute("data-deco") || "")),
      s("clip", A?.getAttribute("data-deco") === "clip"));
    const R = getComputedStyle(A || n).textAlign;
    (s("justifyLeft", R === "left" || R === "start"),
      s("justifyCenter", R === "center"),
      s("justifyRight", R === "right" || R === "end"));
  }
  function Ea() {
    const n = $("#writing");
    if (!j || !n) return null;
    const c = getSelection();
    let r = j.range;
    return (
      (!r || !n.contains(r.commonAncestorContainer)) &&
        ((r = document.createRange()), r.selectNodeContents(n), r.collapse(!1)),
      n.focus({ preventScroll: !0 }),
      c.removeAllRanges(),
      c.addRange(r),
      r
    );
  }
  function en() {
    const n = $("#writing");
    if (!j || !n || document.activeElement !== n || j.mode === "focus") return;
    const c = getSelection();
    if (!c?.rangeCount || !c.isCollapsed) return;
    const r = c.getRangeAt(0);
    if (!n.contains(r.startContainer)) return;
    const s = r.getBoundingClientRect(),
      h = $(".paper"),
      y = h.getBoundingClientRect(),
      A = s.height
        ? s.bottom
        : n.getBoundingClientRect().top + X.size * X.spacing;
    A > y.bottom - 14
      ? (h.scrollTop += A - y.bottom + 28)
      : s.height && s.top < y.top + 8 && (h.scrollTop += s.top - y.top - 18);
  }
  function Mi() {
    requestAnimationFrame(() => {
      if (!j?.range || j.mode !== "focus") return;
      const n = j.range.getBoundingClientRect(),
        c = $(".paper"),
        r = c.getBoundingClientRect();
      n.height &&
        j.range.collapsed &&
        (c.scrollTop += n.top - r.top - r.height * 0.44);
    });
  }
  function ll(n, c = null) {
    try {
      return document.execCommand(n, !1, c);
    } catch {
      return !1;
    }
  }
  function Ua(n, c = "") {
    const r = Ea();
    if (!r || r.collapsed) return;
    const s = document.createElement(n);
    (c && (s.style.cssText = c),
      s.append(r.extractContents()),
      r.insertNode(s),
      r.selectNodeContents(s),
      getSelection().removeAllRanges(),
      getSelection().addRange(r));
  }
  function za(n) {
    const c = Ea();
    if (!c) return;
    const r = Eo(n);
    if (!ll("insertHTML", r)) {
      const s = c.createContextualFragment(r),
        h = s.lastChild;
      (c.deleteContents(),
        c.insertNode(s),
        h &&
          (c.setStartAfter(h),
          c.collapse(!0),
          getSelection().removeAllRanges(),
          getSelection().addRange(c)));
    }
    (fi($("#writing")), Aa(), Ye(!0));
  }
  function Ko(n) {
    const c = n === "highlight",
      r = c
        ? ["#e6cf95", "#dfb3a2", "#bfd1b0", "#b5ccd4", "#ccc0d6", "#dbb9c1"]
        : ["#783219", "#7a5514", "#2d523c", "#1d4d5e", "#483a6b", "#7d2c42"];
    Ot(
      c ? u("হাইলাইট", "Highlight") : u("কালির রং", "Ink color"),
      `${Il("tone", r[0], r)}${Wl("tone", "clear", u("আগের মতো", "Default"), "")}`,
      (s) => {
        (Te(!1), Ea());
        const h =
          s.tone === "clear"
            ? c
              ? "transparent"
              : getComputedStyle(m).color
            : s.tone;
        (c
          ? !ll("hiliteColor", h) &&
            !ll("backColor", h) &&
            Ua("span", "background-color:" + h)
          : ll("foreColor", h) || Ua("span", "color:" + h),
          Aa(),
          Ye(!0));
      },
      u("প্রয়োগ করুন", "Apply"),
    );
  }
  function ru() {
    const n = j.range?.toString() || "",
      c = j.range,
      s =
        (
          c &&
          (c.commonAncestorContainer.nodeType === 1
            ? c.commonAncestorContainer
            : c.commonAncestorContainer.parentElement)
        )?.closest("#writing a") || null;
    ((j.linkEl = s),
      Ot(
        s ? u("লিংক সম্পাদনা", "Edit link") : u("লিংক যোগ করুন", "Add link"),
        Zt(
          "url",
          u("ওয়েব ঠিকানা", "Web address"),
          s ? s.getAttribute("href") : "",
          "url",
          'required placeholder="https://" autofocus',
        ) +
          Zt("label", u("লেখা", "Link text"), s ? s.textContent : n) +
          (s
            ? $e(
                "unlink",
                u("লিংক সরান", "Remove link"),
                "trash",
                "",
                "act danger",
              )
            : ""),
        (h) => {
          const y = ml(h.url.trim());
          if (!y)
            return He(u("সঠিক ওয়েব ঠিকানা দিন।", "Enter a valid web address."));
          if (s?.isConnected) {
            (Te(!1),
              s.setAttribute("href", y),
              (s.textContent = h.label || y),
              Ye(!0));
            return;
          }
          (Te(!1), za(`<a href="${k(y)}">${k(h.label || y)}</a> `));
        },
        u("যোগ করুন", "Insert"),
      ));
  }
  function an(n) {
    if ((Te(!1), !j || j.mode === "read")) return;
    if (n === "undo" || n === "redo") {
      Go(n === "undo" ? -1 : 1);
      return;
    }
    re();
    if (n === "image") {
      Ot(
        u("ছবি যোগ করুন", "Add photo"),
        te("photoChoose", "image", u("গ্যালারি", "Photo library"), "gallery") +
          te("photoChoose", "camera", u("ক্যামেরা", "Camera"), "camera"),
      );
      return;
    }
    if (n === "color" || n === "highlight") {
      Ko(n);
      return;
    }
    if (n === "link") {
      ru();
      return;
    }
    const c = Ea();
    if (c) {
      if (n === "divider") {
        za("<hr><p><br></p>");
        return;
      }
      if (n === "todo") {
        const r = $("#writing"),
          s = Array.from(r.children).filter(
            (y) => /^(P|DIV)$/.test(y.tagName) && c.intersectsNode(y),
          );
        if (s.length) {
          const y = s.every((R) => R.querySelector(":scope > [data-tick]"));
          s.forEach((R) => {
            const D = R.querySelector(":scope > [data-tick]");
            y
              ? (D.remove(),
                !R.textContent.trim() &&
                  !R.querySelector("img") &&
                  (R.innerHTML = "<br>"))
              : D || R.insertAdjacentHTML("afterbegin", ze(!1));
          });
          const A = document.createRange();
          (A.selectNodeContents(s[s.length - 1]),
            A.collapse(!1),
            (j.range = A),
            Ea(),
            Aa(),
            Ye(!0));
          return;
        }
        const h = c.toString().split(`
`);
        za(h.map((y) => `<div>${ze(!1)}${y ? k(y) : "<br>"}</div>`).join(""));
        return;
      }
      if (n === "sticky" || n === "clip") {
        const r = $("#writing"),
          s = () =>
            Array.from(r.children).filter(
              (Y) =>
                /^(P|DIV)$/.test(Y.tagName) &&
                !Y.querySelector(":scope > [data-tick]") &&
                c.intersectsNode(Y),
            );
        let h = s();
        if ((h.length || (ll("formatBlock", "p"), (h = s())), !h.length))
          return;
        const y = [
            "sticky-yellow",
            "sticky-pink",
            "sticky-mint",
            "sticky-sky",
            "sticky-lilac",
          ],
          A = h[0].getAttribute("data-deco") || "",
          R = y.indexOf(A),
          D =
            n === "clip"
              ? A === "clip"
                ? ""
                : "clip"
              : R < 0
                ? y[0]
                : R === y.length - 1
                  ? ""
                  : y[R + 1];
        (h.forEach((Y) =>
          D ? Y.setAttribute("data-deco", D) : Y.removeAttribute("data-deco"),
        ),
          Aa(),
          Ye(!0));
        return;
      }
      if (n === "washi") {
        const r = ["pink", "mint", "sky", "sun", "lilac"];
        ((j.washi = ((j.washi ?? -1) + 1) % r.length),
          za(`<hr data-deco="washi-${r[j.washi]}"><p><br></p>`));
        return;
      }
      if (n === "indent" || n === "outdent") {
        const r = $("#writing");
        ((c.startContainer.nodeType === 1
          ? c.startContainer
          : c.startContainer.parentElement
        )?.closest("li")
          ? ll(n)
          : Array.from(r.children)
              .filter(
                (h) =>
                  /^(P|DIV|H[1-3]|BLOCKQUOTE)$/.test(h.tagName) &&
                  c.intersectsNode(h),
              )
              .forEach((h) => {
                const y = parseFloat(h.style.marginLeft) || 0,
                  A = Math.max(
                    0,
                    Math.min(6, y + (n === "indent" ? 1.5 : -1.5)),
                  );
                ((h.style.marginLeft = A ? A + "em" : ""),
                  h.getAttribute("style") || h.removeAttribute("style"));
              }),
          Aa(),
          Ye(!0));
        return;
      }
      if (n === "paragraph" || n === "removeFormat") {
        const r = $("#writing"),
          h =
            c.startContainer.nodeType === 1
              ? c.startContainer
              : c.startContainer.parentElement,
          A = h?.closest(
            "#writing p,#writing div,#writing li,#writing h1,#writing h2,#writing h3,#writing blockquote",
          ),
          isSpecial = (D) =>
            /^(BLOCKQUOTE|H[1-3]|UL|OL)$/.test(D.tagName) ||
            /^(sticky-(yellow|pink|mint|sky|lilac)|clip)$/.test(
              D.getAttribute("data-deco") || "",
            ) ||
            !!D.querySelector(
              ":scope > [data-tick],ul,ol,blockquote,h1,h2,h3",
            ) ||
            !!(D.style.textAlign || D.style.marginLeft),
          specialBlocks = Array.from(r.children).filter(
            (D) => c.intersectsNode(D) && isSpecial(D),
          );
        if (specialBlocks.length && (c.collapsed || n === "paragraph")) {
          const block = specialBlocks[specialBlocks.length - 1],
            plain = document.createElement("p");
          plain.innerHTML = "<br>";
          let next = block.nextElementSibling;
          if (!block.textContent.trim() && !block.querySelector("img"))
            (block.replaceWith(plain), (next = plain));
          else if (!(
            next &&
            /^(P|DIV)$/.test(next.tagName) &&
            !isSpecial(next) &&
            !next.textContent.trim() &&
            !next.querySelector("img")
          ))
            (block.after(plain), (next = plain));
          ((j.range = document.createRange()),
            j.range.setStart(next, 0),
            j.range.collapse(!0),
            Ea());
          for (const D of ["bold", "italic", "underline", "strikeThrough"])
            try {
              document.queryCommandState(D) && ll(D);
            } catch {}
        } else if (c.collapsed && A && A.parentElement === r &&
          !A.textContent.replace(/\u200b/g, '').trim() && !A.querySelector('img,hr')) {
          // Enter inside a highlight can leave a span around the line break.
          // Replace that empty shell only; the preceding text keeps its style.
          const plain = document.createElement('p');
          plain.append(document.createElement('br'));
          A.replaceWith(plain);
          j.range = document.createRange();
          j.range.setStart(plain, 0);
          j.range.collapse(true);
          Ea();
        } else {
          for (const D of ["insertUnorderedList", "insertOrderedList"])
            try {
              document.queryCommandState(D) && ll(D);
            } catch {}
          (Array.from(r.children)
            .filter((Y) => c.intersectsNode(Y))
            .forEach((Y) => {
              (Y.removeAttribute("data-deco"),
                (Y.style.marginLeft = ""),
                (Y.style.textAlign = ""),
                Y.getAttribute("style") || Y.removeAttribute("style"),
                Y.querySelectorAll(":scope > [data-tick]").forEach((D) =>
                  D.remove(),
                ));
            }),
            A &&
              A.parentElement !== r &&
              ((A.style.textAlign = ""),
              A.getAttribute("style") || A.removeAttribute("style")),
            ll("formatBlock", "p") || ll("formatBlock", "<p>"));
          if (n === "removeFormat" || c.collapsed) {
            for (const D of ["bold", "italic", "underline", "strikeThrough"])
              try {
                document.queryCommandState(D) && ll(D);
              } catch {}
            (h?.closest("#writing a") && ll("unlink"),
              ll("removeFormat"),
              ll("foreColor", getComputedStyle(r).color),
              ll("hiliteColor", "transparent") ||
                ll("backColor", "transparent"));
          }
        }
      } else if (["heading", "h1", "h2", "h3", "quote"].includes(n)) {
        const r = {
          heading: "h2",
          h1: "h1",
          h2: "h2",
          h3: "h3",
          quote: "blockquote",
        }[n];
        let s = "";
        try {
          s = document
            .queryCommandValue("formatBlock")
            .toLowerCase()
            .replace(/[<>]/g, "");
        } catch {}
        const h = s === r ? "p" : r;
        !ll("formatBlock", h) && !ll("formatBlock", "<" + h + ">") && Ua(h);
      } else if (!ll(n)) {
        const r = {
          bold: "strong",
          italic: "em",
          underline: "u",
          strikeThrough: "s",
        }[n];
        (r && Ua(r),
          n.startsWith("justify") &&
            Ua("div", "text-align:" + n.slice(7).toLowerCase()));
      }
      (Aa(), Ye(!0));
    }
  }
  function su() {
    // The grid is an expanded view of the toolbar, not a second set of commands.
    const strip = $('.toolstrip', m);
    if (!strip || restoreTools) return;
    const order = [...strip.childNodes], left = strip.scrollLeft;
    const tools = nt('[data-act=format]', strip);
    Ot(u('লেখার সরঞ্জাম', 'Formatting tools'), '<div class="format-grid" id="allFormats"></div>');
    strip.style.visibility = 'hidden';
    for (const tool of tools) tool.classList.replace('tool','fmt');
    $('#allFormats', K).append(...tools);
    restoreTools = () => {
      for (const tool of tools) tool.classList.replace('fmt','tool');
      strip.replaceChildren(...order);
      strip.style.removeProperty('visibility');
      strip.scrollLeft = left;
      restoreTools = null;
    };
  }
  function Jo(n) {
    if (!j || j.mode === "read") return;
    re();
    const c = n.dataset.tick !== "1";
    ((n.dataset.tick = c ? "1" : "0"),
      n.setAttribute("aria-checked", String(c)),
      Ye(!0),
      Fl(13));
  }
  (la({
    openNote: Bo,
    findPage: action => j?.find?.(action),
    mode: Pi,
    editMenu: uu,
    noteAction: Xo,
    adjacent: Vo,
    format: an,
    formats: su,
    unlink: () => {
      const n = j?.linkEl;
      (Te(!1),
        n?.isConnected && (n.replaceWith(...Array.from(n.childNodes)), Ye(!0)));
    },
  }),
    document.addEventListener("selectionchange", Aa),
    m.addEventListener("mousedown", (n) => {
      n.target.closest(".toolstrip,[data-tick]") && n.preventDefault();
    }),
    m.addEventListener("pointerdown", (n) => {
      n.target.closest(".toolstrip [data-act]") && n.preventDefault();
    }),
    m.addEventListener("compositionstart", () => {
      j && (j.composing = !0);
    }),
    m.addEventListener("compositionend", () => {
      j && ((j.composing = !1), Ye());
    }),
    m.addEventListener('focusin', ({target}) => {
      if (!j || j.composing || !target.matches('#writing,#noteTitle,[data-extra]')) return;
      const field = target.id || target.dataset.extra;
      if (j.field === field) return;
      re();
      j.field = field;
      j.last = 0;
    }),
    m.addEventListener("input", (n) => {
      j &&
        (n.target.id === "noteTitle" && bi(),
        n.target.id === "writing" && requestAnimationFrame(en),
        n.target.closest("#writing,#noteTitle,[data-extra]") && Ye());
    }),
    m.addEventListener('beforeinput', event => {
      if (!j || j.composing || !event.cancelable || !event.target.closest('#writing,#noteTitle,[data-extra]')) return;
      if (event.inputType === 'historyUndo' || event.inputType === 'historyRedo') {
        event.preventDefault();
        Go(event.inputType === 'historyUndo' ? -1 : 1);
      }
    }),
    m.addEventListener("keydown", (n) => {
      if (!(!j || n.isComposing || j.composing)) {
        if ((n.metaKey || n.ctrlKey) && !n.altKey && ['z','y'].includes(n.key.toLowerCase()) &&
            n.target.closest('#writing,#noteTitle,[data-extra]')) {
          n.preventDefault();
          Go(n.shiftKey || n.key.toLowerCase() === 'y' ? 1 : -1);
          return;
        }
        if (n.target.matches("[data-tick]") && ["Enter", " "].includes(n.key)) {
          (n.preventDefault(), Jo(n.target));
          return;
        }
        if (n.target.id === "noteTitle" && n.key === "Enter") {
          n.preventDefault();
          const c = $("#writing p,#writing li,#writing div");
          if (c && !j.range) {
            const r = document.createRange();
            (r.selectNodeContents(c), r.collapse(!0));
            const s = $("[data-tick]", c);
            (s && r.setStartAfter(s), (j.range = r));
          }
          (Ea(), requestAnimationFrame(en));
          return;
        }
        if (n.target.closest("#writing")) {
          if (n.key === "Backspace") {
            const c = getSelection()?.rangeCount
              ? getSelection().getRangeAt(0)
              : null;
            if (c && c.collapsed) {
              const r = (
                  c.startContainer.nodeType === 1
                    ? c.startContainer
                    : c.startContainer.parentElement
                ).closest("div,p"),
                s =
                  r && r.id !== "writing"
                    ? r.querySelector(":scope > [data-tick]")
                    : null;
              if (s) {
                const h = document.createRange();
                (h.selectNodeContents(r),
                  h.setEnd(c.startContainer, c.startOffset));
                const y = h.cloneContents();
                if (
                  (y.querySelectorAll("[data-tick]").forEach((A) => A.remove()),
                  !y.textContent.replace(/\u200b/g, ""))
                ) {
                  (n.preventDefault(),
                    re(),
                    s.remove(),
                    !r.textContent.trim() &&
                      !r.querySelector("img") &&
                      (r.innerHTML = "<br>"),
                    (j.range = document.createRange()),
                    j.range.setStart(r, 0),
                    j.range.collapse(!0),
                    Ea(),
                    Ye(!0));
                  return;
                }
              }
            }
          }
          if (n.key === "Enter" && !n.shiftKey) {
            const c = getSelection()?.rangeCount
                ? getSelection().getRangeAt(0)
                : null,
              r =
                c &&
                (c.startContainer.nodeType === 1
                  ? c.startContainer
                  : c.startContainer.parentElement
                ).closest("div,p"),
              h =
                c &&
                (c.startContainer.nodeType === 1
                  ? c.startContainer
                  : c.startContainer.parentElement),
              A = h?.closest("#writing blockquote"),
              Y = h?.closest(
                "#writing [data-deco^='sticky'],#writing [data-deco='clip']",
              );
            if (c?.collapsed && A) {
              const D = h.closest("p,div,li,h1,h2,h3"),
                R =
                  D &&
                  D !== A &&
                  A.contains(D) &&
                  !D.textContent.trim() &&
                  !D.querySelector("img") &&
                  !D.nextElementSibling;
              if ((!A.textContent.trim() && !A.querySelector("img")) || R) {
                (n.preventDefault(), re());
                const Y = document.createElement("p");
                ((Y.innerHTML = "<br>"),
                  R && D.remove(),
                  !A.textContent.trim() && !A.querySelector("img")
                    ? A.replaceWith(Y)
                    : A.after(Y),
                  (j.range = document.createRange()),
                  j.range.setStart(Y, 0),
                  j.range.collapse(!0),
                  Ea(),
                  Ye(!0));
                return;
              }
            }
            if (c?.collapsed && Y) {
              const D = document.createRange();
              (D.selectNodeContents(Y),
                D.setStart(c.startContainer, c.startOffset));
              if (!Y.textContent.trim()) {
                (n.preventDefault(),
                  re(),
                  Y.removeAttribute("data-deco"),
                  (Y.innerHTML = "<br>"),
                  (j.range = document.createRange()),
                  j.range.setStart(Y, 0),
                  j.range.collapse(!0),
                  Ea(),
                  Ye(!0));
                return;
              }
              if (
                !D.toString()
                  .replace(/\u200b/g, "")
                  .trim()
              ) {
                (n.preventDefault(), re());
                const R = document.createElement("p");
                ((R.innerHTML = "<br>"),
                  Y.after(R),
                  (j.range = document.createRange()),
                  j.range.setStart(R, 0),
                  j.range.collapse(!0),
                  Ea(),
                  Ye(!0));
                return;
              }
            }
            if (
              r &&
              r.id !== "writing" &&
              r.querySelector(":scope > [data-tick]")
            ) {
              if ((n.preventDefault(), re(), !r.textContent.trim()))
                ((r.innerHTML = "<br>"),
                  (j.range = document.createRange()),
                  j.range.setStart(r, 0));
              else {
                const s = document.createElement("div");
                if (!c.collapsed) c.deleteContents();
                const tail = c.cloneRange();
                if (c.startContainer === r && !c.startOffset) tail.setStartAfter(r.querySelector('[data-tick]'));
                tail.setEnd(r,r.childNodes.length);
                s.innerHTML = ze(false);
                s.append(tail.extractContents());
                if (!s.textContent && !s.querySelector('br,img')) s.append(document.createElement('br'));
                if (!r.textContent && !r.querySelector('br,img')) r.append(document.createElement('br'));
                (
                  r.after(s),
                  (j.range = document.createRange()),
                  j.range.setStart(s, 1));
              }
              (j.range.collapse(!0), Ea(), Ye(!0));
            }
          }
        }
      }
    }),
    m.addEventListener("paste", (n) => {
      if (!j || !n.target.closest("#writing")) return;
      n.preventDefault();
      const c = n.clipboardData?.files?.[0];
      if (c?.type.startsWith("image/")) {
        Fo(c);
        return;
      }
      const r = n.clipboardData?.getData("text/plain") || "";
      r && za(k(r).replace(/\r?\n/g, "<br>"));
    }),
    m.addEventListener("dragover", (n) => {
      j && n.preventDefault();
    }),
    m.addEventListener("drop", (n) => {
      if (!j) return;
      n.preventDefault();
      const c = n.dataTransfer?.files?.[0];
      c?.type.startsWith("image/") && Fo(c);
    }));
  async function fu(n) {
    if (
      !n ||
      !n.type.startsWith("image/") ||
      n.type.includes("svg") ||
      n.size > 42 * 1024 * 1024
    )
      throw Error("image");
    const c = URL.createObjectURL(n);
    try {
      const r = new Image();
      await new Promise((Y, J) => {
        ((r.onload = Y), (r.onerror = J), (r.src = c));
      });
      const s = r.naturalWidth,
        h = r.naturalHeight,
        y = Math.min(1, 1440 / Math.max(s, h));
      if (!s || !h) throw Error("size");
      const A = document.createElement("canvas");
      ((A.width = Math.max(1, Math.round(s * y))),
        (A.height = Math.max(1, Math.round(h * y))));
      const R = A.getContext("2d");
      ((R.fillStyle = "#fffcf4"),
        R.fillRect(0, 0, A.width, A.height),
        (R.imageSmoothingQuality = "high"),
        R.drawImage(r, 0, 0, A.width, A.height));
      const D = A.toDataURL("image/jpeg", 0.77);
      if (
        ((A.width = 1),
        (A.height = 1),
        !D.startsWith("data:image/jpeg;base64,"))
      )
        throw Error("decode");
      return D;
    } finally {
      URL.revokeObjectURL(c);
    }
  }
  async function Fo(n) {
    const c = j;
    if (!(!n || !c || c.mode === "read")) {
      (re(), Pt(u("ছবি ছোট করা হচ্ছে...", "Resizing photo..."), 1e3));
      try {
        const r = await fu(n);
        if (j !== c || Rt) return;
        Ot(
          u("ছবি যোগ করুন", "Add a photo"),
          `<img alt="" src="${r}" style="display:block;max-width:100%;max-height:32vh;margin:0 auto;border-radius:7px">` +
            Zt(
              "caption",
              u("ছবির কথা (ঐচ্ছিক)", "Caption (optional)"),
              "",
              "text",
              'maxlength="300"',
            ),
          (s) => {
            const h = pl();
            ((T.photos[h] = r),
              Te(!1),
              za(
                `<figure contenteditable="false"><img data-photo="${h}" alt="${k(s.caption)}"><figcaption>${k(s.caption)}</figcaption></figure><p><br></p>`,
              ),
              re());
          },
          u("যোগ করুন", "Insert"),
        );
      } catch {
        Pt(
          u(
            "ছবিটি নেওয়া যায়নি। অন্য ছবি বাছুন।",
            "Could not load this photo. Try another image.",
          ),
        );
      }
    }
  }
  function Tr(n) {
    if (!j) return;
    const c = n.closest("figure"),
      r = c?.querySelector("figcaption")?.textContent || "",
      s = n.dataset.photo;
    if (!T.photos[s]) return;
    Vi(
      `<div role="dialog" tabindex="-1" aria-modal="true" class="zoom" aria-label="${u("ছবি", "Photo")}"><div class="spread">${Ht("close", "x", u("বন্ধ করুন", "Close"))}<div class="row">${j.mode !== "read" ? Ht("caption", "pen", u("ছবির কথা বদলান", "Edit caption")) + Ht("removeImg", "trash", u("ছবি সরান", "Remove photo")) : ""}</div></div><div class="viewer"><img data-act="zoom" alt="${k(r)}" src="${T.photos[s]}"></div><p class="sub">${k(r)}</p></div>`,
    );
    const h = $("[data-act=caption]", K),
      y = $("[data-act=removeImg]", K);
    (h &&
      (h.onclick = (A) => {
        (A.stopPropagation(),
          Ot(
            u("ছবির কথা", "Caption"),
            Zt(
              "caption",
              u("বিবরণ", "Description"),
              r,
              "text",
              'autofocus maxlength="300"',
            ),
            (R) => {
              let D = c;
              D ||
                ((D = document.createElement("figure")),
                (D.contentEditable = "false"),
                n.replaceWith(D),
                D.append(n));
              let Y = $("figcaption", D);
              (Y || ((Y = document.createElement("figcaption")), D.append(Y)),
                (Y.textContent = R.caption),
                (n.alt = R.caption),
                Ye(!0),
                re());
            },
          ));
      }),
      y &&
        (y.onclick = (A) => {
          (A.stopPropagation(), (c || n).remove(), Te(), Ye(!0), re());
        }));
  }
  (la({
    photoChoose: (n) => {
      Te(!1);
      const c = $("#photoFile");
      ((c.value = ""),
        n === "camera"
          ? c.setAttribute("capture", "environment")
          : c.removeAttribute("capture"),
        c.click());
    },
    zoom: () => $(".viewer", K).classList.toggle("zoomed"),
  }),
    $("#photoFile").addEventListener("change", (n) => {
      const c = n.target.files?.[0];
      ((n.target.value = ""), Fo(c));
    }));
  function hu() {
    re();
    const n = j.note,
      c = [
        ["0", u("বাছিনি", "Not set")],
        ...[1, 2, 3, 4, 5].map((r) => [
          r,
          q(r) +
            (r === 1
              ? u(" · কম", " · Low")
              : r === 5
                ? u(" · বেশি", " · High")
                : ""),
        ]),
      ];
    Ot(
      u("আজ মন কেমন?", "How do you feel?"),
      `<div class="choices faces">${Object.entries(Qa)
        .map(
          ([r, s]) =>
            `<label class="choice"><input name="mood" type="radio" aria-label="${k(u(s.bn, s.en))}" value="${r}" ${n.mood && fl(n) === r ? "checked" : ""}><span class="mood">${Qi(r)}<small>${u(s.bn, s.en)}</small></span></label>`,
        )
        .join("")}</div>
        ${Ql("energy", u("প্রাণশক্তি (১ থেকে ৫)", "Energy (1 to 5)"), c, n.energy)}${Zt("feeling", u("অনুভূতি (ঐচ্ছিক)", "Mood tag (optional)"), n.feeling, "text", `maxlength="32" placeholder="${u("যেমন, কৃতজ্ঞ বা ক্লান্ত", "Grateful, tired, productive")}"`)}${$e("clearMood", u("মনের অবস্থা মুছুন", "Clear mood"))}`,
      (r) => {
        {
          const s = Qa[r.mood];
          ((n.face = s ? r.mood : ""), (n.mood = s ? s.l : 0));
        }
        ((n.energy = Number(r.energy) || 0),
          (n.feeling = r.feeling.trim()),
          pa(n),
          Ae());
      },
    );
  }
  function Wo() {
    const n = Oe($('#targetBook', K)?.value || scopeBook()) || Ao();
    const folder = $('#targetFolder select')?.value || '';
    Ot(
      u("আগামীর চিঠি", "Dear future me"),
      `<p class="notice">${u("নির্দিষ্ট দিন পর্যন্ত চিঠি অ্যাপে বন্ধ থাকবে। এটি ডিভাইসের তারিখের ওপর নির্ভর করে, আলাদা এনক্রিপশন নয়।", "The app seals the letter until the device date reaches the date you choose. This is not separate encryption.")}</p>` +
        Wi(n, folder) +
        Zt(
          "date",
          u("যেদিন খুলবেন", "Open on"),
          ee(st(), 30),
          "date",
          `required min="${ee(st(), 1)}"`,
        ) +
        Zt(
          "title",
          u("শিরোনাম", "Title"),
          u("প্রিয় আমি", "Dear me"),
          "text",
          'maxlength="120"',
        ) +
        pi("letter", u("চিঠি", "Letter"), "", 'required rows="5"'),
      (c) => {
        if (!Kt(c.date) || c.date <= st() || !c.letter.trim())
          return He(
            u(
              "চিঠি লিখুন ও ভবিষ্যতের তারিখ দিন।",
              "Write a letter and choose a future date.",
            ),
          );
        wl(c.book, () => {
          const r = An(c.book, {
            folder: c.folder,
            tags: entryTags(),
            capsule: c.date,
            title: c.title.trim(),
            html: "<p>" + k(c.letter).replace(/\n/g, "<br>") + "</p>",
          });
          (pa(r),
            F.kind === "capsules" && (!F.scopeBook || F.scopeBook === r.book)
              ? Ae()
              : Fe("collection", { kind: "capsules", scopeBook: scopeBook() ? r.book : undefined }),
            Pt(u("চিঠি খামবন্দি হলো", "Your letter is sealed")));
        });
      },
      u("খাম বন্ধ করুন", "Seal letter"),
    );
  }
  const Io = (n, c) =>
    `<div class="monthbar">${Ht("month", "left", u("আগের মাস", "Previous month"), "-1")}<button type="button" data-act="${c}">${v(n, "month")}${wt("down", 16)}</button>${Ht("month", "right", u("পরের মাস", "Next month"), "1")}</div>`;
  function Ra(n, c) {
    const r = Mt(ee(Ee(n, 1), -1)).getDate(),
      s = c
        .filter(R => R.mood && tt(R).startsWith(n.slice(0,7)))
        .map(R => ({day:tt(R),mood:R.mood}))
        .sort((R, D) => R.day.localeCompare(D.day));
    if (!s.length)
      return `<p class="notice">${u("এই মাসে এখনও মনের অবস্থা লেখা হয়নি।", "No moods recorded this month yet.")}</p>`;
    const h = (R) => 35 + ((R - 1) * 300) / (r - 1),
      y = (R) => 131 - R * 23,
      A = s.map((R) => [h(Mt(R.day).getDate()), y(R.mood)]);
    return `<svg class="chart" role="img" viewBox="0 0 350 144" aria-label="${k(s.map((R) => v(R.day, "short") + ": " + ce(R.mood)).join(", "))}">
        ${at(5, (R) => `<g transform="translate(4 ${y(R + 1) - 8}) scale(.68)" fill="none" stroke="var(--sub)" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9.5"/>${Qa[V[R + 1]]?.s || ""}</g><path d="M28 ${y(R + 1)}H341" fill="none" stroke="var(--line)" stroke-dasharray="3 4"/>`)}
        <polyline fill="none" points="${A.map((R) => R.join(",")).join(" ")}" stroke="var(--accent)" stroke-width="2" stroke-linejoin="round"/>
        ${A.map(([R, D], Y) => `<circle cx="${R}" cy="${D}" r="3.8" fill="var(--accent)" stroke="var(--paper)" stroke-width="1.5"><title>${v(s[Y].day, "short") + ": " + ce(s[Y].mood)}</title></circle>`).join("")}
        ${[1, 5, 10, 15, 20, 25, r].map((R) => `<text x="${h(R)}" y="135" text-anchor="middle" fill="var(--sub)" font-size="11">${q(R)}</text>`).join("")}</svg>`;
  }
  // The calendar and yearly activity chart use the same visible writing days.
  // A diary page can be backdated; ordinary notes use their creation date.
  function activity(entries, period) {
    const days = new Map();
    let count = 0, words = 0;
    for (const entry of entries) {
      const date = tt(entry);
      if (!date.startsWith(period)) continue;
      if (!days.has(date)) days.set(date, {first: entry, count:0, words:0, mood:0});
      const item = days.get(date), length = xn(entry);
      item.count++;
      item.words += length;
      item.mood ||= entry.mood;
      count++;
      words += length;
    }
    const summary = [q(days.size) + u(' দিন',days.size === 1 ? ' day' : ' days'),je(count),q(words) + u(' শব্দ',words === 1 ? ' word' : ' words')].join(' · ');
    return {days,summary};
  }
  function eo() {
    const n = st(),
      c = F.month || ae(n),
      r = Mt(c),
      s = (7 + r.getDay() - X.week) % 7,
      h = Mt(ee(Ee(c, 1), -1)).getDate(),
      A = T.notes.filter(Pa),
      {days,summary} = activity(A,c.slice(0,7)),
      cursor = F.cursorDay || (ae(n) === c ? n : c),
      prompt = A.find(entry => entry.book === X.book && tt(entry) === n)?.prompt;
    const R = shortWeek(),
      D = A.filter((J) => tt(J) < n && tt(J).slice(5) === n.slice(5)).sort(
        (J, U) => tt(U).localeCompare(tt(J)),
      ),
      Y = ua(A).current;
    xe = D.slice(0, 5);
    return (
      Ml(navigation(Et()).diary, Ht('diaryOptions','settings',u('ডায়েরির পছন্দ','Diary preferences')), !!F.fromStats) +
      `<div class="scroll padded">
        ${Io(c, "jumpMonth")}<p class="month-sum" aria-live="polite">${days.size ? summary : u('এই মাসে এখনও লেখা নেই','Nothing written this month yet')}</p>
        <div class="calendar" role="group" aria-label="${v(c,'month')}">${at(7, (J) => `<div class="weekday">${R[(X.week + J) % 7]}</div>`)}${at(s, () => "<div></div>")}${at(
          h,
          (J) => {
            const U = c.slice(0, 8) + kt(J + 1),
              item = days.get(U),
              title = item ? (item.count > 1 ? je(item.count) : $a(item.first)) + ' · ' + q(item.words) + u(' শব্দ',' words') : '',
              dot = item?.mood ? E[[4,0,1,3,2][item.mood-1]] : '';
            return `<button type="button" data-act="day" data-v="${U}" tabindex="${U === cursor ? 0 : -1}" class="day${U === n ? ' today' : ''}${item ? ' has' : ''}${item?.count > 1 ? ' multiple' : ''}${U === F.cursorDay ? ' chosen' : ''}" ${U === n ? 'aria-current="date"' : ''} style="--opacity:${Math.min(.5,.11+(item?.words || 0)/330)}${dot ? ';--dot:'+dot : ''}" title="${k(title)}" aria-label="${k([v(U),title,item?.mood && ce(item.mood)].filter(Boolean).join(', '))}"><span>${q(J+1)}</span></button>`;
          },
        )}</div>
        <div class="spread">${tl('today', pageLabel(), 'pen')}<div class="row accent">${wt("flame", 21)}<span>${q(Y) + u(" দিন টানা", " day streak")}</span></div></div>
        <section class="insight"><h2>${u("আজকের ভাবনা", "Daily prompt")}</h2><p class="readcopy" style="min-height:0">${k(Ll(prompt >= 0 ? prompt : ri(n)))}</p></section>
        <section class="insight"><h2>${u("মনের ওঠানামা", "Monthly moods")}</h2>${Ra(c, A)}</section>
        <section class="insight"><h2>${u("এই দিনে", "On this day")}</h2>${
          D.length
            ? `<div class="notes list">${xe
                .map((J) => qo(J, !0))
                .join("")}</div>`
            : `<p class="sub">${u("আগের বছরগুলোর এই দিনের স্মৃতি এখানে ফিরে আসবে।", "Memories from this date in previous years will appear here.")}</p>`
        }</section>
        ${te("collection", "mail", u("সময়ের খাম", "Time capsules"), "capsules", countIn('capsules'))}</div>`
    );
  }
  function focusDate(date) {
    if (!Kt(date)) return;
    const change = ae(date) !== (F.month || ae(st()));
    F.cursorDay = date;
    F.month = ae(date);
    if (change || !K.hidden) Me();
    const prev = $('.day[tabindex="0"]',m), next = $(`.day[data-v="${date}"]`,m);
    prev.classList.remove('chosen');
    prev.tabIndex = -1;
    next.tabIndex = 0;
    next.classList.add('chosen');
    next.focus({preventScroll:true});
    next.scrollIntoView({block:'nearest'});
  }
  m.addEventListener('keydown', event => {
    if (!event.target.matches('.day') || event.ctrlKey || event.metaKey || event.altKey) return;
    const day = event.target.dataset.v;
    const weekday = (7+Mt(day).getDay()-X.week)%7;
    const offsets = {ArrowLeft:-1,ArrowRight:1,ArrowUp:-7,ArrowDown:7,Home:-weekday,End:6-weekday};
    if (Fa(offsets,event.key)) focusDate(ee(day,offsets[event.key]));
    else if (event.key === 'PageUp' || event.key === 'PageDown') {
      const to = Ee(day,(event.key === 'PageUp' ? -1 : 1) * (event.shiftKey ? 12 : 1));
      if (Kt(to)) focusDate(to.slice(0,8) + kt(Math.min(Mt(day).getDate(),Mt(ee(Ee(to,1),-1)).getDate())));
    } else return;
    event.preventDefault();
  });
  la({
    diaryOptions: () => {
      Ot(u('ডায়েরির পছন্দ','Diary preferences'),
        Ql('book',u('ডায়েরির জন্য খাতা','Notebook for diary pages'),No(true),X.book) +
        Ql('week',u('সপ্তাহের প্রথম দিন','First day of the week'),[6,0,1].map(i => [i,u(et[i],Gt[i])]),X.week) +
        el('reminder',u('লেখার কথা মনে করান','Writing reminder'),X.reminder) +
        `<div id="reminderTime">${Zt('at',u('কখন মনে করাব','Reminder time'),X.at,'time','required step="60"')}<p class="notice">${u('অ্যাপ খোলা থাকলে আর আজ কিছু না লিখলে মনে করিয়ে দেব।', 'Reminders appear only while the app is open and you haven’t written today.')}</p></div>`,
        values => {
          Object.assign(X, {book:values.book, week:Number(values.week), reminder:!!values.reminder, at:values.at || X.at});
          Wt();
          Ae();
          $('[data-act=diaryOptions]',m)?.focus({preventScroll:true});
        });
      const toggle = $('[name=reminder]',K);
      toggle.onchange = () => { $('#reminderTime',K).hidden = $('[name=at]',K).disabled = !toggle.checked; };
      toggle.onchange();
    },
    day: date => {
      F.cursorDay = date;
      F.month = ae(date);
      const entries = T.notes.filter(entry => Pa(entry) && tt(entry) === date);
      if (!entries.length) return startEntry(date);
      if (entries.length === 1 && entries[0].book === X.book) return Bo(entries[0].id);
      Fe('collection',{kind:'date',date});
    },
    diaryPage: day => startEntry(day),
    today: () => startEntry(),
    mood: hu,
    letter: Wo,
    month: (n) => {
      const month = Ee(F.month || ae(st()), Number(n));
      if (!Kt(month)) return;
      F.month = month;
      F.cursorDay = null;
      Me('turn');
      $(`[data-act=month][data-v="${n}"]`,m).focus({preventScroll:true});
    },
    jumpMonth: () =>
      Ot(
        u("তারিখ বাছুন", "Go to date"),
        Zt(
          "day",
          u("তারিখ", "Date"),
          F.cursorDay || F.month || st(),
          "date",
          'required min="1000-01-01" max="9999-12-31"',
        ),
        n => focusDate(n.day), u('তারিখে যান','Go to date'),
      ),
    clearMood: () => {
      (Object.assign(j.note, { mood: 0, face: "", energy: 0, feeling: "" }),
        pa(j.note),
        Ae());
    },
    shuffle: () => {
      const n = j.note;
      ((n.prompt = ((n.prompt < 0 ? ri(tt(n)) : n.prompt) + 1) % Tn.length),
        ($("#prompt").textContent = Ll(n.prompt)),
        Be(n.id) && Wt());
    },
    usePrompt: () => {
      const n = j.note;
      za(
        "<blockquote>" +
          k(Ll(n.prompt < 0 ? ri(tt(n)) : n.prompt)) +
          "</blockquote><p><br></p>",
      );
    },
  });
  function ua(n) {
    const today = st();
    const c = Array.from(new Set(n.map(tt).filter(day => day <= today))).sort();
    let r = "",
      s = 0,
      h = 0;
    for (const y of c)
      ((s = r && ee(r, 1) === y ? s + 1 : 1), (h = Math.max(s, h)), (r = y));
    return { current: r === today || r === ee(today, -1) ? s : 0, longest: h };
  }
  function Qn() {
    const n = ua(T.notes.filter(Pa)).current;
    if (
      ![7, 30, 100].includes(n) ||
      n <= X.milestone ||
      ((X.milestone = n),
      Wt(),
      Fl([10, 50, 10]),
      Pt(
        q(n) +
          u(
            " দিন টানা লিখেছেন! অভিনন্দন!",
            " days of writing! Congratulations!",
          ),
        3800,
      ),
      bl())
    )
      return;
    const c = document.createElement("div");
    ((c.className = "celebrate"),
      c.setAttribute("aria-hidden", "true"),
      (c.innerHTML = at(
        38,
        (r) =>
          `<i style="left:${Math.random() * 100}%;background:${E[r % 7]};animation-delay:${Math.random() * 0.56}s"></i>`,
      )),
      I.append(c),
      setTimeout(() => c.remove(), 2350));
  }
  function Po(n, c) {
    const {days,summary} = activity(c,n+'-');
    const s = n + "-01-01",
      h = (7 + Mt(s).getDay() - X.week) % 7,
      y = Math.round((Mt(n + 1 + "-01-01") - Mt(s)) / G),
      A =
        at(h, () => "<i></i>") +
        at(y, (Y) => {
          const J = ee(s, Y),
            item = days.get(J),
            lt = item ? Math.min(1,0.23 + Math.sqrt(item.words/280)) : 0;
          return `<i class="cell" title="${v(J,'date')}${item ? ' · '+je(item.count) : ''}" style="--level:${lt}"></i>`;
        }),
      R = [
        "জানু",
        "ফেব্রু",
        "মার্চ",
        "এপ্রিল",
        "মে",
        "জুন",
        "জুলাই",
        "আগস্ট",
        "সেপ্টে",
        "অক্টো",
        "নভে",
        "ডিসে",
      ],
      D = at(12, (Y) => {
        const date = Ee(s,Y), J = Math.round((Mt(date) - Mt(s)) / G);
        const count = [...days.keys()].filter(d => ae(d) === date).length;
        return `<button type="button" data-act="insightMonth" data-v="${date}" style="left:${Math.floor((h+J)/7)*14}px" aria-label="${v(date,'month')} · ${q(count)+u(' দিন',count===1?' day':' days')}">${u(R[Y],vt[Y].slice(0,3))}${wt('right',12)}</button>`;
      });
    return `<p class="month-sum" aria-live="polite">${summary}</p><div id="heat" class="heat" role="group" aria-label="${u("বছরজুড়ে লেখার পরিমাণ", "Yearly writing activity")}"><div class="heatinner"><div class="heatmonths">${D}</div><div class="heatgrid" aria-hidden="true">${A}</div></div></div><div class="row small" style="justify-content:flex-end;margin-top:8px">${u("কম", "Less")}${at(5, (Y) => `<i class="cell" style="--level:${Y * 0.25}"></i>`)}${u("বেশি", "More")}</div>`;
  }
  function ao() {
    const n = $("#heat");
    if (n && F.heatLeft != null) { n.scrollLeft = F.heatLeft; return; }
    n &&
      (F.year || Mt(st()).getFullYear()) === Mt(st()).getFullYear() &&
      (n.scrollLeft = Math.max(
        0,
        (n.scrollWidth * (Mt(st()).getMonth() + 1)) / 12 -
          n.clientWidth * 0.7,
      ));
  }
  function _n(n, facet) {
    if (!n.some((r) => r.count))
      return `<p class="sub">${u("এখনও কোনো তথ্য নেই।", "No data yet.")}</p>`;
    const c = Math.max(...n.map((r) => r.count), 1);
    return n
      .map(({ label: r, glyph: s, count: h, color: y, id: A }, i) => {
        const R = h ? 'button' : 'div';
        const action = A ? `data-act="tagList" data-v="${A}"` : `data-act="insightFilter" data-v="${facet}:${facet === 'mood' ? i+1 : i}"`;
        return `<${R} class="barrow" ${h ? `type="button" ${action}` : ''}><span class="bar-lbl">${s || ''}<span class="cut">${k(r)}</span></span><span class="meter"><i style="width:${(h / c) * 100}%;background:${y || 'var(--accent)'}"></i></span><b>${q(h)}</b>${wt('right',15)}</${R}>`;
      })
      .join("");
  }
  function tc() {
    const n = F.year || Mt(st()).getFullYear(),
      c = T.notes.filter(Pa),
      r = ua(c),
      s = c.reduce((D, Y) => D + xn(Y), 0),
      h = [
        [c.length, u("মোট লেখা", "Entries")],
        [s, u("মোট শব্দ", "Words")],
        [r.current, u("টানা লিখছেন (দিন)", "Current streak (days)")],
        [r.longest, u("দীর্ঘতম ধারা (দিন)", "Longest streak (days)")],
      ],
      y = T.tags
        .map((D) => ({
          ...D,
          label: "#" + D.name,
          count: c.filter((Y) => Y.tags.includes(D.id)).length,
        }))
        .filter((D) => D.count > 0)
        .sort((D, Y) => Y.count - D.count)
        .slice(0, 6),
      A = V.slice(1).map((D, Y) => ({
        label: ce(Y + 1),
        glyph: Qi(D, 16),
        count: c.filter((J) => J.mood === Y + 1).length,
        color: E[[4, 0, 1, 3, 2][Y]],
      })),
      R = dayParts().map(label => ({label, count:0}));
    for (const D of c) R[dayPart(D)].count++;
    return (
      Ml(navigation(Et()).stats, '', false) +
      `<div class="scroll padded"><div class="statgrid">${h.map(([D, Y]) => `<div><b>${q(D)}</b>${Y}</div>`).join("")}</div>
        <section class="insight"><div class="monthbar">${Ht("year", "left", u("আগের বছর", "Previous year"), "-1")}<strong>${q(n)} · ${u("লেখার দিনপঞ্জি", "Writing days")}</strong>${Ht("year", "right", u("পরের বছর", "Next year"), "1")}</div>${Po(n, c)}</section>
        <section class="insight"><h2>${u("বেশি ব্যবহার করা ট্যাগ", "Most used tags")}</h2>${_n(y)}</section>
        <section class="insight"><h2>${u("মনের অবস্থা", "Mood distribution")}</h2>${_n(A,'mood')}</section>
        <section class="insight"><h2>${u("কখন বেশি লিখছেন", "Most active time")}</h2>${_n(R,'period')}</section>
        <p class="notice">${u("খোলা খাতার সক্রিয় লেখাগুলো নিয়ে এই হিসাব।", "Based on active entries in unlocked notebooks.")}</p></div>`
    );
  }
  la({
    insightFilter: value => {
      const [field, id] = value.split(':');
      F.focusBack = `[data-act=insightFilter][data-v="${value}"]`;
      F.heatLeft = $('#heat',m).scrollLeft;
      searchFrom({[field]:id},{fromStats:true});
    },
    insightMonth: month => {
      F.focusBack = `[data-act=insightMonth][data-v="${month}"]`;
      F.heatLeft = $('#heat',m).scrollLeft;
      Fe('diary',{month,fromStats:true});
    },
    year: (n) => {
      delete F.heatLeft;
      ((F.year = ct(
        (F.year || Mt(st()).getFullYear()) + Number(n),
        1e3,
        9998,
      )),
        Ae());
      $(`[data-act=year][data-v="${n}"]`,m).focus({preventScroll:true});
    },
  });
  const We = (n, c, r) =>
      `<label class="srow"><span class="grow">${k(c)}</span><select aria-label="${k(c)}" data-pref="${n}">${hi(r, X[n])}</select></label>`,
    Zn = (n, c, r = "") =>
      `<label class="srow"><span class="grow">${c}${r ? `<small>${r}</small>` : ""}</span><input aria-label="${k(c)}" type="checkbox" class="toggle" data-pref="${n}" ${X[n] ? "checked" : ""}></label>`,
    ki = (n, c, r, s, h) =>
      `<label class="srow"><span class="grow">${c}</span><input type="range" data-pref="${n}" aria-label="${c}" value="${X[n]}" min="${r}" max="${s}" step="${h}"><output>${q(X[n])}</output></label>`;
  function ln() {
    return (
      We("paper", u("পাতার ধরন", "Paper"), [
        ["plain", u("সাদা", "Plain")],
        ["ruled", u("টানা দাগ", "Ruled")],
        ["dotted", u("বিন্দু", "Dotted")],
        ["grid", u("ছক", "Grid")],
        ["cream", u("ক্রিম", "Cream")],
        ["vintage", u("পুরোনো কাগজ", "Aged vintage")],
        ["margin", u("মার্জিন লাইন", "Margin line")],
      ]) +
      We("font", u("লেখার হরফ", "Writing font"), [
        ["shamim", u("শামীম হস্তলিপি", "Shamim Hostolipi")],
        ["fazlay", u("ফজলে মুন্নিসা", "Fazlay Munnisha")],
        ["fazlaym", u("ফজলে মুন্নিসা (মাত্রা)", "Fazlay Munnisha Matra")],
        ["kothakoli", u("কথাকলি", "Kothakoli")],
        ["hadi", u("হাদি", "Hadi")],
        ["hadimatra", u("হাদি (মাত্রা)", "Hadi Matra")],
        ["hadirounded", u("হাদি (গোল)", "Hadi Rounded")],
        ["tiro", u("তিরো বাংলা", "Tiro Bangla")],
        ["hind", u("হিন্দ শিলিগুড়ি", "Hind Siliguri")],
        ["script", u("হাতের লেখা", "Handwriting")],
        ["serif", u("সেরিফ", "Serif")],
      ]) +
      ki("size", u("অক্ষরের আকার", "Font size"), 15, 32, 1) +
      ki("spacing", u("লাইনের ফাঁক", "Line spacing"), 1.3, 2.4, 0.1) +
      Zn('pageArt',u('পাতায় স্বয়ংক্রিয় নকশা','Automatic page art'),u('নিজে বাছা নকশা বদলাবে না।','Your custom designs will not change.')) +
      `<p class="readcopy" id="sampleText" style="min-height:0;padding-block:12px">${u(
        `কাগজের পাতায় কালি দিয়ে লিখে রাখি
আজকের যত গল্প।`,
        `A little bit of ink and paper
to keep the day close.`,
      )}</p>`
    );
  }
  function toggleSettings(group) {
    if (F.page !== 'settings') return;
    F.group = group === F.group ? '' : group;
    if (F.group === 'guide') guideSlide(0);
    for (const button of nt('[data-act="settingsGroup"]',m)) {
      const open = button.dataset.v === F.group;
      const panel = document.getElementById(button.getAttribute('aria-controls'));
      button.setAttribute('aria-expanded', String(open));
      panel.inert = !open;
      panel.setAttribute('aria-hidden', String(!open));
    }
    if (F.group === 'backup') ec();
    const current = $(`[data-act="settingsGroup"][data-v="${group}"]`,m);
    current.focus({preventScroll:true});
    const target = F.group;
    setTimeout(() => {
      if (!current.isConnected || F.group !== target || !K.hidden) return;
      const scroller = current.closest('.scroll'), box = scroller.getBoundingClientRect();
      const area = current.closest('section').getBoundingClientRect();
      const shift = Math.min(area.top - box.top - 6, Math.max(0,area.bottom - box.bottom + 12));
      if (shift) scroller.scrollBy({top:shift,behavior:bl() ? 'instant' : 'smooth'});
    }, bl() ? 0 : 245);
    bkSync();
  }
  function xr() {
    const groups = [
      ['appearance', 'settings', u('চেহারা ও ভাষা', 'Appearance and language')],
      ['clock', 'clock', u('ঘড়ি ও নদীর দৃশ্য', 'Clock and riverscape')],
      ['privacy', 'shield', u('গোপনীয়তা', 'Privacy')],
      ['backup', 'folder', u('ব্যাকআপ ও স্টোরেজ', 'Backup and storage')],
      ['experience', 'read', u('ব্যবহার', 'Experience')],
      ['guide', 'book', Et() ? 'About ' + nameplate() : nameplate() + ' পরিচিতি'],
    ];
    const content = {
      appearance: () => `
        ${We("lang", u("ভাষা", "Language"), [
          ["bn", "বাংলা"],
          ["en", "English"],
        ])}
        ${We("theme", u("থিম", "Theme"), [
          ["time", u("সময় অনুযায়ী", "By time of day")],
          ["light", u("দিনের আলো", "Paper light")],
          ["dark", u("মোমের আলো", "Candlelight dark")],
          ["auto", u("ডিভাইস অনুযায়ী", "System")],
        ])}`,
      clock: () => `
        ${Zn('sound', u('প্রকৃতির শব্দ','Nature sounds'), u('নদীর ঢেউ, পাখি, বৃষ্টি আর ঝিঁঝি','Water, birds, rain and crickets'))}
        ${We('zone',u('সময় অঞ্চল','Time zone'),[['local',u('স্থানীয়','Local')],['dhaka',u('ঢাকা','Dhaka')]])}
        ${We('twentyFour',u('সময়ের ধরন','Clock format'),[['false',u('১২ ঘণ্টা','12 hours')],['true',u('২৪ ঘণ্টা','24 hours')]])}
        ${Zn('bengali',u('বাংলা সংখ্যা','Bengali numerals'))}
        ${Zn('seconds',u('সেকেন্ড দেখান','Show seconds'))}
        ${Zn('hijriDate',u('আরবি (হিজরি) তারিখ দেখান','Show Hijri date'))}
        <div id="hijriOptions" ${X.hijriDate ? '' : 'hidden'}>${We('hijriAdjust',u('হিজরি তারিখ সমন্বয়','Hijri date adjustment'),[-2,-1,0,1,2].map(offset => [offset, offset ? (offset > 0 ? '+' : '−') + q(Math.abs(offset)) + u(' দিন',Math.abs(offset) === 1 ? ' day' : ' days') : u('উম্মুল কুরা','Umm al-Qura')]))}
        <small>${u('স্থানীয় চাঁদ দেখার সঙ্গে তারিখ না মিললে দিন এগিয়ে বা পিছিয়ে নিন।','Adjust the date if your local moon sighting differs.')}</small></div>
        ${Zn('motion',u('দৃশ্যের অ্যানিমেশন','Animate the river'))}
        ${te('resetRiver','undo',u('ঘড়ির ডিফল্ট সেটিংস','Reset clock settings'))}
        <p class="notice">${u('আলো ও আবহাওয়া ঘড়ি আর তারিখ থেকে তৈরি হয়। আপনার অবস্থান জানা হয় না।','Light and weather come from the clock and calendar. Your location is never requested.')}</p>`,
      privacy: () => {
        const count = T.books.filter(book => book.private).length;
        return te('security', 'shield', u('অ্যাপে তালা', 'App lock'), '', le ? u('চালু', 'On') : u('বন্ধ', 'Off')) +
          te('bookLocks', 'lock', u('খাতায় তালা', 'Notebook locks'), '', count ? q(count) + u('টি খাতা', count === 1 ? ' notebook' : ' notebooks') : u('বন্ধ', 'Off')) +
          We('autoLock', u('নিষ্ক্রিয় থাকলে তালা', 'Lock after inactivity'), [1,2,5,10,15,30,60].map(s => [s, q(s) + u(' মিনিট',' min')])) +
          `<p class="notice">${u('অ্যাপে তালা দিলে অ্যাপ খুলতেই পিন লাগবে। শুধু খাতায় তালা দিলে সেই খাতার লেখা ও ছবি এনক্রিপ্ট হবে। অন্য খাতা খুলতে ওই পিন লাগবে না।', 'App lock requires a PIN to open the app. A notebook lock encrypts just that notebook’s entries and photos with its own PIN.')}</p>`;
      },
      backup: () => `
        <div id="storageUsage" class="small" aria-live="polite"></div>
        ${te("backup", "download", u("ব্যাকআপ নিন", "Export backup"))}${te("import", "upload", u("ব্যাকআপ ফেরান", "Restore backup"))}
        <p class="notice">${u("সব তথ্য এই ব্রাউজারেই সেভ থাকে, আবার খুললেও লেখা ফিরে আসবে। ব্রাউজারের ডেটা মুছলে লেখা হারাতে পারে, তাই নিয়মিত ব্যাকআপ রাখুন।", "Everything is saved in this browser and returns when you reopen the app. Clearing browser data can erase it, so keep regular backups.")}</p>`,
      experience: () => `${Zn('haptic',u('স্পর্শে কম্পন','Haptic feedback'))}${Zn('reduce',u('অ্যানিমেশন কমান','Reduce motion'))}`,
      guide: () => F.group === 'guide' ? kl() : '',
    };
    const headings = groups.map(([id,icon,title]) => {
      const open = F.group === id;
      return `<section class="settings-chapter"><h2><button type="button" class="srow settings-heading" id="heading-${id}" data-act="settingsGroup" data-v="${id}" aria-expanded="${open}" aria-controls="prefs-${id}">${wt(icon,22)}<span class="grow">${title}</span><span class="arrow">${wt('down',18)}</span></button></h2>
        <div class="settings-panel" id="prefs-${id}" role="region" aria-labelledby="heading-${id}" aria-hidden="${!open}" ${open ? '' : 'inert'}><div class="settings-detail">${content[id]()}</div></div></section>`;
    });
    return Ml(navigation(Et()).settings, '', false) + `<div class="scroll padded settings-index">${headings.join('')}
      <p class="notice colophon-ver">${nameplate()} · ${u('সংস্করণ ৫.০', 'Version 5.0')}</p></div>`;
  }
  const ra = (n) =>
    n > 1048575
      ? q((n / 1048576).toFixed(1)) + u(" এমবি", " MB")
      : q(Math.max(0, Math.round(n / 1024))) + u(" কেবি", " KB");
  const backupStamp = 'dinlipi-last-backup', backupRevision = 'dinlipi-backup-revision';
  function ec() {
    const n = $("#storageUsage");
    if (!n) return;
    const total = new Blob([JSON.stringify(ue)]).size;
    const images = Object.values(ue.photos).reduce((sum, photo) => sum + (photo.cipher || photo).length, 0);
    let last = 0, revision;
    try {
      last = Number(localStorage.getItem(backupStamp));
      revision = localStorage.getItem(backupRevision);
    } catch { /* Storage can be disabled. */ }
    const date = last > 0 && last <= Date.now() ? `${v(currentDay(X.zone,last),'date')} · ${Z(last)}` : u('এখনও তৈরি হয়নি','Not yet created');
    const current = revision && revision === ue.head?.rev && !Wa && !pendingTab;
    const status = current ? u('সর্বশেষ পরিবর্তন ব্যাকআপে আছে','Backup includes the latest changes')
      : revision ? u('শেষ ব্যাকআপের পর পরিবর্তন হয়েছে','Changes since the last backup') : '';
    n.innerHTML = `<div class="spread"><strong>${u('এই ব্রাউজারে','In this browser')}</strong><b>${ra(total)}</b></div>
      <div class="meter" aria-hidden="true"><i style="width:${100 - images * 100 / total}%"></i></div>
      <div class="spread"><span>${u('লেখা ও খাতা','Journal')} · ${ra(total-images)}</span><span>${u('ছবি','Photos')} · ${ra(images)}</span></div>
      <p>${u('শেষ ব্যাকআপ','Last backup created')}: ${date}</p>
      ${status ? `<div class="row ${current ? 'good' : 'accent'}">${wt(current ? 'check' : 'clock',16)}${status}</div>` : ''}`;
  }
  (I.addEventListener("input", (n) => {
    const c = n.target,
      r = c.dataset.pref;
    !T ||
      !r ||
      c.type !== "range" ||
      ((X[r] = Number(c.value)),
      (c.nextElementSibling.textContent = q(c.value)),
      Ri());
  }),
    I.addEventListener("change", (n) => {
      const c = n.target,
        r = c.dataset.pref;
      if (!T || !r || !Fa(P, r)) return;
      const s =
        c.type === "checkbox"
          ? c.checked
          : typeof P[r] === "boolean" ? c.value === "true" : typeof P[r] == "number"
            ? Number(c.value)
            : c.value;
      if (s === "" && r === "at") {
        c.value = X.at;
        return;
      }
      const h = () => {
        ((X[r] = s),
          r === "retention" && we(),
          r === "haptic" && s && Fl(18),
          Wt());
        if (!j && ['lang','reminder','retention'].includes(r)) {
          Ae();
          $(`[data-pref="${r}"]`,m)?.focus({preventScroll:true});
        } else {
          Ri();
          if (r === 'hijriDate') $('#hijriOptions').hidden = !s;
          if (j && r === 'paper') $('.paper').dataset.line = s;
          if (j && r === 'pageArt') Tt.refresh();
          if (j) bi();
        }
      };
      r === "retention" &&
      s &&
      (T.notes.some((y) => y.trash && Date.now() - y.trash >= s * G) ||
        ((!X.retention || s < X.retention) && T.books.some(book => !Za(book.id))))
        ? ((c.value = X.retention),
          aa(
            u("পুরোনো লেখা মুছবেন?", "Remove old entries?"),
            u(
              "সব খাতার ট্র্যাশে নতুন সময়সীমার চেয়ে পুরোনো লেখা চিরতরে মুছে যাবে। তালাবদ্ধ খাতায় এই নিয়ম কার্যকর হবে তালা খুললে।",
              "Older trashed entries in all notebooks will be deleted permanently. For locked notebooks this happens on unlock.",
            ),
            h,
          ))
        : h();
    }));
  function kl() {
    const n = [
        [
          u('আপনার নিজের ' + nameplate(), 'Your daily journal'),
          u(
            "খাতা খুলে ‘লিখতে বসুন’ চাপুন। ‘নতুন পাতা’ বেছে নিয়ে কথা, ছবি আর মনের অবস্থা একসঙ্গে রাখুন।",
            "Open a notebook and choose Start writing, then New page to keep your words, photos and moods together.",
          ),
        ],
        [
          u("পাতায় পাতায় গল্প", "A place for every story"),
          u(
            "উপরে বাঁ দিকের মেনু থেকে সাইডবার খুলুন। লেখার ওপর বাঁয়ে টানুন, একসঙ্গে কয়েকটি বাছতে চেপে ধরুন।",
            "Tap the menu at the top left to open the sidebar. Swipe an entry left for actions or hold it to select several.",
          ),
        ],
        [
          u("গোপন থাকুক", "Keep it private"),
          u(
            "লেখা এই ব্রাউজারেই সেভ থাকে। সেটিংসে পিন দিয়ে তালা দিন আর নিয়মিত ব্যাকআপ রাখুন।",
            "Your words are saved in this browser. Set a PIN in Settings and make regular backups.",
          ),
        ],
      ],
      [c, r] = n[na];
    return `<div class="guide"><div class="guide-art">${na === 0 ? `<svg class="tour-art" aria-hidden="true" viewBox="0 0 1200 400" preserveAspectRatio="xMidYMax slice"><use href="#dl-postcard"/></svg>` : na === 1 ? Ki(T.books[0], true) : wt('shield',84)}</div>
        <div aria-live="polite"><h3>${c}</h3><p>${r}</p></div>${tn(na,'guideSlide')}<div class="actions">${$e('back',u('বন্ধ করুন','Close'),'','','plainbtn')}${tl('guideNext',na === 2 ? u('শুরু করুন','Get started') : u('পরের পাতা','Next'),'arrow')}</div></div>`;
  }
  function guideSlide(index) {
    const detail = $('#prefs-guide .settings-detail',m);
    if (!detail) return;
    const focus = detail.contains(document.activeElement);
    na = ct(index,0,2);
    detail.innerHTML = kl();
    if (focus) $('[data-act=guideNext]',detail).focus({preventScroll:true});
  }
  la({
    guideSlide,
    guideNext: () => {
      na < 2 ? guideSlide(na+1) : ((Sa = 0), Fe("home", {}, !1));
    },
  });
  const ac = () =>
      u(
        "পিন বা পাসফ্রেজ ভুলে গেলে এনক্রিপ্ট করা লেখা আর ফেরানো যাবে না। শক্তিশালী পাসফ্রেজ যোগ করলে নিরাপত্তা বাড়ে।",
        "If you forget your PIN or passphrase, encrypted data cannot be recovered. Add a strong passphrase for better protection.",
      ),
    nn = () =>
      u(
        "এখানে নিরাপদ এনক্রিপশন পাওয়া যাচ্ছে না। সমর্থিত ব্রাউজারে আবার চেষ্টা করুন।",
        "Web Crypto is unavailable here. Try again in a supported browser.",
      ),
    Sl = (n, c, r = !1) =>
      Zt(
        n,
        c,
        "",
        "password",
        `inputmode="numeric" minlength="4" maxlength="6" pattern="[0-9০-৯]{4,6}" autocomplete="off" required ${r ? "autofocus" : ""}`,
      );
  function lo(n = !1, policy = le) {
    return (
      Sl("pin", u("পিন", "PIN"), n) +
      (policy?.extra
        ? Zt(
            "phrase",
            u("পাসফ্রেজ", "Passphrase"),
            "",
            "password",
            'required autocomplete="current-password"',
          )
        : "")
    );
  }
  function lc(n) {
    return ft(n.pin) + "\0" + (n.phrase || "");
  }
  let Un = 0,
    Si = 0;
  function ga() {
    return Si > Date.now()
      ? u("একটু অপেক্ষা করুন: ", "Wait ") +
          q(Math.ceil((Si - Date.now()) / 1e3)) +
          u(" সেকেন্ড", " seconds")
      : u("পিন বা পাসফ্রেজ মেলেনি।", "Incorrect PIN or passphrase.");
  }
  async function on(n, vault = null) {
    if (Date.now() < Si) return null;
    try {
      const policy = vault ? vault.policy : le;
      const key = await Ge.derive(lc(n), policy);
      const text = vault ? await Ge.unseal(key, vault.box, vaultLabel(policy)) : await Ge.unseal(key, ue.head.body, 'index');
      Un = 0;
      return vault ? {key, contents:JSON.parse(text)} : key;
    } catch {
      return (
        Un++,
        Un >= 4 && (Si = Date.now() + Math.min(3e4, 1e3 * 2 ** (Un - 4))),
        null
      );
    }
  }
  function nl(n, c = u('পরিচয় নিশ্চিত করুন', 'Confirm identity'), book = null, cancel = null) {
    const policy = book ? book.vault?.policy : le;
    if (!policy || !Ge.supported()) return Pt(nn());
    Ot(
      c,
      (book ? `<p class="notice wraptext">${k(book.name)}</p>` : '') + lo(true, policy),
      async (r, s) => {
        const h = await on(r, book?.vault);
        if (!(!s.isConnected || Rt)) {
          if (!h) return He(ga());
          (Te(!1), (_a = Date.now()), n(h));
        }
      },
      u("খুলুন", "Unlock"),
      cancel,
    );
  }
  const unlockTitle = () => u('খাতার তালা খুলুন', 'Unlock notebook');
  function wl(n, c) {
    const book = Oe(n);
    if (!book) return;
    if (Za(n)) return c();
    nl(({key, contents}) => {
      if (!bookKeys.has(n)) {
        try { T = withNotebook(T, book, contents); }
        catch { return Pt(u('খাতাটি পড়া যায়নি। মূল কপি অক্ষত আছে।', 'Cannot read this notebook. The original is intact.')); }
        bookKeys.set(n, key);
      }
      gl.add(n);
      if (!Wa && we()) Wt();
      c();
    }, unlockTitle(), book);
  }
  // Changing a notebook's lock is one atomic library write. The optional
  // outer app key never changes, and the old copy survives a failed save.
  async function saveBookLock(book, access, secret, extra, form) {
    if (be || Rt) return false;
    be = true;
    try {
      if (Ia) await Ia;
      const keys = new Map(bookKeys);
      const draft = {...book, private:!!secret};
      const books = Oe(book.id) ? T.books.map(b => b.id === book.id ? draft : b) : [...T.books, draft];
      let next = {...T, books};
      if (access && !keys.has(book.id)) next = withNotebook(next, draft, access.contents);
      const target = next.books.find(b => b.id === book.id);
      if (secret) {
        const policy = Ge.policy(extra);
        target.vault = {policy};
        keys.set(book.id, await Ge.derive(secret, policy));
      } else {
        delete target.vault;
        keys.delete(book.id);
      }
      const closed = await closedLibrary(next, keys);
      if (!form.isConnected || Rt) return false;
      if (!await Wt(closed, zn, le, true)) return He(u('খাতার তালা বদলানো যায়নি।', 'Could not change the notebook lock.'));
      bookKeys.clear();
      relockPrivate();
      T = closed;
      X = T.prefs;
      _a = Date.now();
      if (F.page === 'home') F.shelfBook = book.id;
      if (F.id === book.id && secret) Fe('home', {shelfBook:book.id}, false);
      else Ae();
      Pt(secret ? u('খাতায় তালা দেওয়া হয়েছে', 'Notebook locked') : u('খাতার তালা তুলে নেওয়া হয়েছে', 'Notebook lock removed'));
    } finally {
      be = false;
    }
  }
  function setBookPin(book, access = null, cancel = null) {
    sa((secret, extra, form) => saveBookLock(book, access, secret, extra, form), book.name, cancel);
  }
  function removeBookPin(book, cancel = null) {
    nl(access => Ot(u('খাতার তালা তুলে নেবেন?', 'Remove notebook lock?'),
      `<p class="notice wraptext">${k(book.name)} · ${u('এই খাতা খুলতে আর আলাদা পিন লাগবে না। অ্যাপের তালা বদলাবে না।', 'This notebook will no longer require a separate PIN. App lock will not change.')}</p>`,
      (_, form) => saveBookLock(book, access, null, false, form), u('তালা তুলে নিন', 'Remove lock'), cancel),
      unlockTitle(), Oe(book.id), cancel);
  }
  async function Rn(n, c, s) {
    if (be || Rt) return !1;
    be = !0;
    try {
      const h = n ? Ge.policy(c) : null,
        y = h ? await Ge.derive(n, h) : null;
      if (!s.isConnected || Rt) return !1;
      if (!(await Wt(T, y, h, !0)))
        return He(u("তালা বদলানো যায়নি।", "Unable to change the lock."));
      ((le = h),
        (zn = y),
        relockPrivate(),
        (_a = Date.now()),
        Te(!1),
        Ae(),
        Pt(
          h
            ? u("তালা দেওয়া হয়েছে", "Lock enabled")
            : u("তালা খোলা হয়েছে", "Lock disabled"),
        ));
    } finally {
      be = !1;
    }
  }
  function sa(commit = Rn, name = '', cancel = null) {
    if (!Ge.supported()) {
      Pt(nn(), 4500);
      return;
    }
    Ot(
      name ? u('খাতার পিন সেট করুন', 'Set notebook PIN') : u('অ্যাপের পিন সেট করুন', 'Set app PIN'),
      `${name ? `<p class="wraptext"><strong>${k(name)}</strong></p>` : ''}<p class="notice danger">${ac()}</p>${Sl("pin", u("৪ থেকে ৬ সংখ্যার পিন", "PIN (4 to 6 digits)"))}${Sl("repeat", u("আবার পিন দিন", "Repeat PIN"))}
        ${Zt("phrase", u("পাসফ্রেজ (ঐচ্ছিক)", "Passphrase (optional)"), "", "password", 'autocomplete="new-password" minlength="8"')}${Zt("repeatPhrase", u("আবার পাসফ্রেজ দিন", "Confirm passphrase"), "", "password", 'autocomplete="new-password"')}
        ${el("agree", u("বুঝেছি, ভুলে গেলে লেখাগুলো হারাব।", "I understand that there is no recovery."), !1, "required")}`,
      (c, r) =>
        !/^\d{4,6}$/.test(ft(c.pin)) ||
        ft(c.pin) !== ft(c.repeat) ||
        c.phrase !== c.repeatPhrase
          ? He(
              u(
                "দুইবার একই পিন ও পাসফ্রেজ দিন।",
                "PIN or passphrase does not match.",
              ),
            )
          : commit(lc(c), !!c.phrase, r),
      u("এনক্রিপ্ট করে সেভ করুন", "Encrypt and save"),
      cancel,
    );
  }
  function Ca() {
    if (!le) {
      sa();
      return;
    }
    Ot(
      u("অ্যাপে তালা", "App lock"),
      `<p class="notice danger">${ac()}</p>` +
        te(
          "changePin",
          "lock",
          u("পিন বা পাসফ্রেজ বদলান", "Change PIN or passphrase"),
        ) +
        te(
          "removePin",
          "unlock",
          u("তালা তুলে নিন", "Disable lock"),
          "",
          "",
          "danger",
        ),
    );
  }
  function Zl() {
    nl(() =>
      aa(
        u('অ্যাপের তালা তুলে নেবেন?', 'Remove app lock?'),
        u(
          'অ্যাপ খুলতে আর পিন লাগবে না। শুধু আলাদা তালা দেওয়া খাতাগুলোর লেখা ও ছবি এনক্রিপ্ট করা থাকবে।',
          'Opening the app will no longer require a PIN. Only separately locked notebooks will stay encrypted.',
        ),
        (n, c) => Rn(null, false, c),
      ),
    );
  }
  function Ba() {
    (Kl++,
      (Yt = null),
      relockPrivate(),
      (wa = ""),
      (qe = {}),
      (xe = []),
      (na = Sa = 0),
      (F = { page: "home" }),
      (ka = []),
      Te(!1),
      bkSync(),
      dismissToast(),
      ($("#printing").innerHTML = ""),
      ($("#restoreFile").value = ""),
      ($("#photoFile").value = ""));
  }
  async function ya() {
    if (Rt || Ft || !T) return;
    if (be) {
      (I.classList.add("obscured"),
        setTimeout(() => {
          (document.hidden || I.classList.remove("obscured"), ya());
        }, 280));
      return;
    }
    ((Ft = !0),
      (Rt = !0),
      qn(),
      Ba(),
      Me(),
      Cn(),
      Ia && (await Ia),
      le &&
        !Wa &&
        ((T = null),
        (zn = null),
        (X = { ...P, lang: ue.head.lang, theme: ue.head.theme })),
      (Ft = !1));
    const n = $("#unlockSubmit");
    n && (n.disabled = !1);
    followTab();
  }
  function Tl() {
    m.innerHTML = `<div class="lockscreen">${Gi()}<div class="lock-mark">${wt("lock", 49)}</div><h2 class="heading">${le ? u("অ্যাপে তালা দেওয়া আছে", "Journal locked") : u("অ্যাপ আড়ালে আছে", "Journal hidden")}</h2>
        <form id="unlockForm">${le ? lo() : `<p class="notice">${u("স্থায়ী তালার জন্য সেটিংসে পিন দিন।", "Set a PIN in Settings to protect your data.")}</p>`}<p role="alert" class="formerr"></p><div class="actions"><button type="submit" class="primary ripple" id="unlockSubmit" ${Ft ? "disabled" : ""}>${wt("unlock", 19)} ${u("খুলুন", "Open journal")}</button></div></form></div>`;
  }
  (m.addEventListener("submit", async (n) => {
    if (n.target.id !== "unlockForm") return;
    n.preventDefault();
    const c = n.target,
      r = $("#unlockSubmit"),
      s = $(".formerr", c);
    if (!(Ft || r.disabled)) {
      r.disabled = !0;
      try {
        if (le) {
          if (!Ge.supported()) {
            s.textContent = nn();
            return;
          }
          const h = await on(Object.fromEntries(new FormData(c)));
          if (!h) {
            ((s.textContent = ga()), c.reset());
            return;
          }
          ((T = T || (await openLibrary(h))), (zn = h));
        }
        ((_a = Date.now()),
          (Rt = !1),
          (X = T.prefs),
          !Wa && we() && Wt(),
          Me("arrival"),
          Cn());
      } catch {
        s.textContent = u(
          "তথ্য খোলা যায়নি। মূল কপি অক্ষত আছে।",
          "Unable to open the data. Original is untouched.",
        );
      } finally {
        r.disabled = !1;
        followTab();
      }
    }
  }),
    la({
      security: Ca,
      changePin: () => nl(() => sa()),
      removePin: Zl,
      bookLocks: () => Ot(u('খাতা বাছুন', 'Choose a notebook'), T.books.map(book =>
        te('bookLock', book.private ? 'lock' : 'book', book.name, book.id, book.private ? u('তালাবদ্ধ','Locked') : u('তালা নেই','Unlocked'))).join('')),
      bookLock: id => {
        const book = Oe(id);
        if (!book.private) return setBookPin(book);
        Ot(book.name,
          te('changeBookPin', 'lock', u('খাতার পিন বা পাসফ্রেজ বদলান', 'Change notebook PIN or passphrase'), id) +
          te('removeBookPin', 'unlock', u('খাতার তালা তুলে নিন', 'Remove notebook lock'), id, '', 'danger'));
      },
      changeBookPin: id => nl(access => setBookPin(Oe(id), access), unlockTitle(), Oe(id)),
      removeBookPin: id => removeBookPin(Oe(id)),
    }));
  function no(n, c, r) {
    const s = new Blob([c], { type: r + ";charset=utf-8" }),
      h = URL.createObjectURL(s),
      y = document.createElement("a");
    ((y.href = h),
      (y.download = n.replace(/[\\/:*?"<>|\u0000-\u001f]/g, "_")),
      (y.rel = "noopener"),
      document.body.append(y),
      y.click(),
      y.remove(),
      setTimeout(() => URL.revokeObjectURL(h), 6e4));
  }
  function io(n = !1) {
    re();
    if (le && !n) return nl(() => io(!0));
    const c = !!le;
    (Ot(
      u("সম্পূর্ণ ব্যাকআপ", "Full backup"),
      `<p class="notice">${u("সব খাতা, ছবি, ট্র্যাশ, বন্ধ চিঠি ও সেটিংস একসঙ্গে সেভ হবে। অ্যাপের পিন এতে থাকবে না।", "Includes all notebooks, images, trash, sealed letters and preferences, but not the app PIN.")}</p>
        ${T.books.some(book => book.private) ? `<p class="notice">${u('ব্যাকআপ ফেরানোর পরও তালাবদ্ধ খাতা খুলতে সেই খাতার পিন লাগবে।', 'Locked notebooks will still need their own PIN after restore.')}</p>` : ''}
        ${el("encrypt", u("ব্যাকআপ এনক্রিপ্ট করুন", "Encrypt this backup"), c)}
        <div id="backupSecret" ${c ? "" : "hidden"}>${Zt("pass", u("ব্যাকআপের পাসফ্রেজ (অন্তত ৮ অক্ষর)", "Backup passphrase (8 or more characters)"), "", "password", 'autocomplete="new-password"')}${Zt("repeat", u("আবার লিখুন", "Repeat passphrase"), "", "password", 'autocomplete="new-password"')}</div>
        <p class="notice danger">${u("এনক্রিপশন না দিলে ফাইলটি যে কেউ পড়তে পারবে। পাসফ্রেজ হারালে এনক্রিপ্ট করা ব্যাকআপ ফেরানো যাবে না।", "Anyone can read a plain backup. An encrypted backup cannot be recovered without its passphrase.")}</p>`,
      async (r, s) => {
        const h = {
          app: "Dinlipi",
          version: yt,
          created: new Date().toISOString(),
          encrypted: !!r.encrypt,
        };
        // Even an emergency backup of an unsaved edit must keep each
        // notebook sealed, independently of the optional backup password.
        if (Ia) await Ia;
        if (!s.isConnected || Rt) return;
        const revision = ue.head?.rev;
        const library = bookKeys.size ? await closedLibrary(T, bookKeys) : T;
        if (!s.isConnected || Rt) return;
        if (r.encrypt) {
          if (!Ge.supported()) return He(nn());
          if (r.pass.length < 8 || r.repeat !== r.pass)
            return He(
              u(
                "একই পাসফ্রেজ দুবার লিখুন, অন্তত ৮ অক্ষর।",
                "Enter the same passphrase twice (at least 8 characters).",
              ),
            );
          h.policy = Ge.policy(!0);
          const y = await Ge.derive(r.pass, h.policy);
          if (!s.isConnected) return;
          h.data = await Ge.seal(y, JSON.stringify(library), "backup");
        } else h.data = library;
        if (!s.isConnected) return;
        no("dinlipi-" + st() + ".json", JSON.stringify(h), "application/json");
        if (revision && !Wa && !pendingTab) try {
          localStorage.setItem(backupStamp, String(Date.now()));
          localStorage.setItem(backupRevision, revision);
        } catch { /* The file still works. */ }
        ec();
      },
      u("ফাইল নামান", "Download JSON"),
    ),
      ($("[name=encrypt]", K).onchange = (r) =>
        ($("#backupSecret").hidden = !r.target.checked)));
  }
  function nc(n, current) {
    const c = JSON.parse(JSON.stringify({ ...current, photos: void 0 }));
    c.photos = { ...current.photos };
    const r = new Set(
        [
          ...c.tags,
          ...c.books,
          ...c.books.flatMap((D) => D.folders),
          ...c.notes,
        ].map((D) => D.id),
      ),
      // Conflicts get stable sibling IDs. A second merge can recognize the
      // saved alternative without deduplicating unrelated, identical entries.
      s = (source, matches = () => false) => {
        let key = source, index = 0;
        while (r.has(key) && !matches(key)) key = `${source.slice(0,60)}_merge_${++index}`;
        r.add(key);
        return key;
      },
      h = new Map(),
      y = new Map(),
      A = new Map(),
      R = new Map();
    for (const [D, Y] of Object.entries(n.photos)) {
      const J = Fa(c.photos, D) && c.photos[D] !== Y
        ? Object.keys(c.photos).find(id => c.photos[id] === Y) || pl() : D;
      (h.set(D, J), (c.photos[J] = Y));
    }
    for (const D of n.tags) {
      let Y = c.tags.find((J) => W(J.name) === W(D.name));
      (Y || ((Y = { ...D, id: s(D.id) }), c.tags.push(Y)), y.set(D.id, Y.id));
    }
    for (const D of n.books) {
      // Reuse an untouched starter cover on a fresh device. Otherwise keep
      // different sealed versions separate: a merge cannot read either one.
      if (D.vault) {
        const empty = c.books.find(b => b.id === D.id && !b.private && b.name === D.name);
        const original = empty && zo().books.find(b => b.id === D.id);
        if (original && empty.cover === original.cover && empty.icon === original.icon &&
            JSON.stringify(empty.folders) === JSON.stringify(original.folders) &&
            !c.notes.some(note => note.book === D.id)) Object.assign(empty, D);
      }
      const id = s(D.id, key => c.books.some(book => book.id === key && book.name === D.name &&
        book.private === D.private && book.vault?.box.cipher === D.vault?.box.cipher));
      let Y = c.books.find(book => book.id === id);
      (Y || ((Y = { ...D, id, folders: [] }), c.books.push(Y)),
        A.set(D.id, Y.id));
      for (const J of D.folders) {
        let U = Y.folders.find((lt) => lt.name === J.name);
        (U || ((U = { ...J, id: s(J.id) }), Y.folders.push(U)),
          R.set(J.id, U.id));
      }
    }
    const existing = new Map(c.notes.map(note => [note.id, note]));
    // Checkbox labels are localized UI, not a change to the author's text.
    const version = note => JSON.stringify({ ...note, id: '',
      html: note.html.replace(/(<span [^>]*data-tick="[01]"[^>]*?)aria-label="[^"]*"/g, '$1') });
    let conflicts = 0, identical = 0;
    for (const D of n.notes) {
      const Y = {
          ...D,
          book: A.get(D.book),
          folder: R.get(D.folder) || "",
          tags: D.tags.map((U) => y.get(U)),
          html: D.html.replace(
            /data-photo="([\w-]+)"/g,
            (U, lt) => `data-photo="${h.get(lt)}"`,
          ),
        };
      Y.id = s(D.id, key => existing.has(key) && version(existing.get(key)) === version(Y));
      if (existing.has(Y.id)) { identical++; continue; }
      if (existing.has(D.id)) conflicts++;
      c.notes.push(Y);
    }
    return { library:c, conflicts, identical, added:n.notes.length - conflicts - identical };
  }
  async function ic(n) {
    let c;
    try {
      c = En(n);
    } catch {
      return (
        Pt(
          u(
            "ব্যাকআপটি সঠিক নয়। কিছুই বদলানো হয়নি।",
            "Invalid backup. Nothing has changed.",
          ),
          3800,
        ),
        !1
      );
    }
    // Old exports carried only a private flag. Protect those books on import
    // without asking the reader to enable a journal-wide lock.
    const legacy = c.books.find(legacyBook);
    if (legacy) {
      return sa(async (secret, extra, form) => {
        const policy = Ge.policy(extra);
        const key = await Ge.derive(secret, policy);
        legacy.vault = {policy};
        const copy = await closedLibrary(c, new Map([[legacy.id, key]]));
        if (form.isConnected && !Rt) await ic(copy);
      }, u('পুরোনো ব্যাকআপের খাতা: ', 'Notebook from an older backup: ') + legacy.name);
    }
    const token = Kl;
    const current = bookKeys.size ? await closedLibrary(T, bookKeys) : T;
    if (token !== Kl || Rt) return;
    const merge = nc(c, current);
    const locked = c.books.filter(book => book.private).length;
    Ot(
      u("ব্যাকআপ ফেরান", "Restore backup"),
      `<p class="notice">${q(c.books.length) + u("টি খাতা · ", " notebooks · ") + je(c.notes.length)}</p>
        ${locked ? `<p class="notice">${u(`তালাবদ্ধ ${q(locked)}টি খাতার লেখা এই গণনায় নেই। খাতাগুলো নিজস্ব পিনসহ ফিরবে।`, `Entries in locked notebooks (${q(locked)}) are not counted. Their PINs will stay the same.`)}</p>` : ''}
        ${Ql(
          "strategy",
          u("কীভাবে ফেরাবেন?", "Restore mode"),
          [
            [
              "merge",
              u("বর্তমান লেখার সঙ্গে মেশান", "Merge with current library"),
            ],
            ["replace", u("পুরোটাই বদলে দিন", "Replace everything")],
          ],
          "merge",
        )}
        <div id="restorePreview" role="status"></div>
        ${el("agree", u("বুঝে নিয়ে এগোচ্ছি", "I understand and want to continue"), !1, "required")}`,
      async (r, s) => {
        const h = r.strategy === "merge" ? merge.library : c;
        be = !0;
        try {
          if (!(await Wt(h, zn, le, !0)))
            return He(
              u(
                "সেভ করা যায়নি। আগের তথ্য রাখা হয়েছে।",
                "Could not save. Previous data preserved.",
              ),
            );
          (Ba(),
            (T = h),
            (X = T.prefs),
            Me("arrival"),
            Pt(u("ব্যাকআপ ফেরানো হয়েছে", "Backup restored")));
        } finally {
          be = !1;
        }
      },
      u("ফিরিয়ে আনুন", "Restore"),
    );
    const mode = $('[name=strategy]', K);
    const preview = () => {
      $('[name=agree]', K).checked = false;
      $('#restorePreview', K).innerHTML = mode.value === 'merge'
        ? `<dl>${[[merge.added,u('নতুন লেখা','New entries')],[merge.conflicts,u('ভিন্ন সংস্করণ','Other versions')],[merge.identical,u('আগেই আছে','Unchanged')]].map(([num,label]) => `<div><dt>${label}</dt><dd>${q(num)}</dd></div>`).join('')}</dl>
           <p class="notice">${u('ভিন্ন সংস্করণ আলাদা থাকবে। হুবহু মিলে যাওয়া লেখা আবার যোগ হবে না।', 'Different versions stay separate. Unchanged entries will not be added again.')}</p>`
        : `<p class="notice danger">${u(`বর্তমান ${je(T.notes.length)} ও সব খাতা সরিয়ে ফাইলের তথ্য বসানো হবে। আগে ব্যাকআপ নিন।`, `All notebooks and ${je(T.notes.length)} on this device will be replaced. Back up first.`)}</p>`;
    };
    mode.addEventListener('change', preview);
    preview();
  }
  async function Ve(n) {
    const c = Kl;
    if (n)
      try {
        if (n.size > 250 * 1024 * 1024) throw Error("size");
        const r = n.text
          ? await n.text()
          : await new Promise((h, y) => {
              const A = new FileReader();
              ((A.onload = () => h(A.result)),
                (A.onerror = y),
                A.readAsText(n));
            });
        if (c !== Kl || Rt) return;
        const s = JSON.parse(r);
        if (s.app !== "Dinlipi" || ![1, 2].includes(s.version))
          throw Error("format");
        if (s.encrypted) {
          if (!Ge.supported()) {
            Pt(nn());
            return;
          }
          Ot(
            u("এনক্রিপ্ট করা ব্যাকআপ", "Encrypted backup"),
            Zt(
              "pass",
              u("ব্যাকআপের পাসফ্রেজ", "Backup passphrase"),
              "",
              "password",
              'required autofocus autocomplete="off"',
            ),
            async (h, y) => {
              try {
                const A = await Ge.derive(h.pass, s.policy),
                  R = await Ge.unseal(A, s.data, "backup");
                if (y.isConnected) await ic(JSON.parse(R));
              } catch {
                return He(
                  u(
                    "পাসফ্রেজ মেলেনি বা ফাইল নষ্ট।",
                    "Incorrect passphrase or damaged file.",
                  ),
                );
              }
            },
            u("খুলুন", "Open"),
          );
        } else await ic(s.data);
      } catch {
        Pt(
          u(
            "এই ফাইলটি পড়া যায়নি। অ্যাপের ব্যাকআপ বাছুন।",
            "Cannot read this file. Select a journal backup.",
          ),
          3500,
        );
      }
  }
  function se() {
    const n = $("#restoreFile");
    ((n.value = ""), n.click());
  }
  $("#restoreFile").addEventListener("change", (n) => {
    const c = n.target.files?.[0];
    ((n.target.value = ""), Ve(c));
  });
  function Lt(n) {
    return [
      [u("মন", "Mood"), n.mood ? Zi(n) : ""],
      [u("প্রাণশক্তি", "Energy"), n.energy ? q(n.energy) + "/" + q(5) : ""],
      [u("অনুভূতি", "Feeling"), n.feeling],
      [u("কৃতজ্ঞতা", "Gratitude"), n.thanks],
      [u("দিনের সেরা মুহূর্ত", "Highlight"), n.highlight],
      [u("আবহাওয়া ও স্থান", "Weather and place"), n.weather],
      [
        u("ট্যাগ", "Tags"),
        n.tags
          .map((c) => dl(c)?.name)
          .filter(Boolean)
          .map((c) => "#" + c)
          .join(" "),
      ],
    ].filter(([, c]) => c);
  }
  function Ul(n) {
    const c = document.createElement("template");
    c.innerHTML = n.html;
    function r(s) {
      if (s.nodeType === 3) return s.nodeValue.replace(/[\\`*_[\]<>]/g, "\\$&");
      const h = Array.from(s.childNodes, r).join("");
      switch (s.tagName) {
        case "DIV":
        case "P":
          return (s.previousSibling ? '\n\n' : '') + h + '\n\n';
        case "BR":
          return `  
`;
        case "HR":
          return `
---
`;
        case "H1":
        case "H2":
        case "H3":
          return (
            `
` +
            "#".repeat(Number(s.tagName[1]) + 1) +
            " " +
            h +
            `

`
          );
        case "STRONG":
        case "B":
          return "**" + h + "**";
        case "EM":
        case "I":
          return "*" + h + "*";
        case "U":
          return "<u>" + h + "</u>";
        case "STRIKE":
        case "S":
          return "~~" + h + "~~";
        case "BLOCKQUOTE":
          return (
            `
> ` +
            h.trim().replace(
              /\n/g,
              `
> `,
            ) +
            `

`
          );
        case "A":
          return (
            "[" + h + "](" + s.getAttribute("href").replace(/\)/g, "%29") + ")"
          );
        case "LI":
          return (
            (s.parentElement.tagName === "OL"
              ? String(Array.from(s.parentElement.children).indexOf(s) + 1) +
                ". "
              : "- ") +
            h.trim() +
            `
`
          );
        case "UL":
        case "OL":
          return (
            `
` +
            h +
            `
`
          );
        case "IMG":
          return `
![${(s.alt || "").replace(/[\[\]]/g, "")}](${T.photos[s.dataset.photo]})
`;
        case "FIGCAPTION":
          return h
            ? `
*` +
                h +
                `*
`
            : "";
        case "SPAN":
          if (s.hasAttribute("data-tick"))
            return s.dataset.tick === "1" ? "- [x] " : "- [ ] ";
      }
      return h;
    }
    return r(c.content)
      .replace(
        /\n{3,}/g,
        `

`,
      )
      .trim();
  }
  function va(n, c = !1) {
    return [
      (c ? "# " : "") + $a(n),
      v(tt(n), "date") + ' · ' + savedLabel(n),
      c ? Ul(n) : si(n),
      Lt(n).map(([r, s]) => `${r}: ${s}`).join(`
`),
    ].filter(Boolean).join(`

`);
  }
  const oc =
    "@page{margin:18mm} .printed{color:#34241c;background:#fffdf8;font:17px/1.85 'Tiro Bangla','Noto Serif Bengali',serif;max-width:780px;padding:24px;margin:auto;overflow-wrap:anywhere;white-space:normal}.printed article+article{break-before:page;page-break-before:always}.printed article{padding-top:18px}.printed h1{font-size:29px;margin:0 0 8px}.printed time{display:block;color:#73452d;border-bottom:1px solid #caa57b;padding-bottom:10px;margin-bottom:20px}.printed figure{margin:18px auto;text-align:center;break-inside:avoid}.printed img{display:block;margin:auto;max-width:100%;max-height:65vh}.printed a{color:#7e4325}.printed blockquote{border-left:3px solid #b2844d;padding-left:16px}.printed .extras{white-space:pre-wrap;margin-top:18px}.printed [data-tick]::before{content:'[ ] '}.printed [data-tick='1']::before{content:'[x] '}.printed .bodycopy{white-space:pre-wrap}";
  function xl(n) {
    return `<style>${oc}</style><div class="printed">${n
      .map(
        (c) =>
          `<article><h1>${k($a(c))}</h1><time>${k(v(tt(c)) + ' · ' + savedLabel(c))}</time><div class="bodycopy">${c.html.replace(/data-photo="([\w-]+)"/g, (r, s) => `src="${T.photos[s]}"`).replace(/loading="lazy"/g, 'loading="eager"')}</div>${Lt(
            c,
          )
            .map(([r, s]) => `<p class="extras"><b>${k(r)}</b>: ${k(s)}</p>`)
            .join("")}</article>`,
      )
      .join("")}</div>`;
  }
  async function pu(n) {
    const c = $("#printing"),
      r = Kl;
    ((c.innerHTML = xl(n)),
      await Promise.all(nt("img", c).map((s) => s.decode?.().catch(() => {}))),
      !(r !== Kl || Rt) &&
        (window.print
          ? window.print()
          : Pt(
              u(
                "প্রিন্টের জন্য HTML ফাইল নামান।",
                "Download the HTML file for printing.",
              ),
            ),
        setTimeout(() => c.replaceChildren(), 6e4)));
  }
  function cc(n, c) {
    if (((n = n.filter(yl)), !n.length)) {
      Pt(
        u(
          "রপ্তানি করার মতো কোনো খোলা পাতা নেই।",
          "No unlocked pages to export.",
        ),
      );
      return;
    }
    const r = [
      ["md", "page", "Markdown (.md)"],
      ["txt", "list", u("সাধারণ লেখা (.txt)", "Plain text (.txt)")],
      ["html", "read", u("প্রিন্টের উপযোগী HTML", "Printable HTML")],
      ["print", "print", u("প্রিন্ট অথবা PDF", "Print or save PDF")],
    ];
    Ot(
      u("রপ্তানি করুন", "Export"),
      `<p class="notice">${k(c)} · ${je(n.length)}</p>` +
        r.map(([s, h, y]) => te("downloadEntry", h, y, s)).join(""),
    );
    for (const s of nt("[data-act=downloadEntry]", K))
      s.onclick = (h) => {
        h.stopPropagation();
        const y = s.dataset.v;
        if ((Te(!1), y === "print")) {
          pu(n);
          return;
        }
        y === "html"
          ? no(
              c + ".html",
              `<!DOCTYPE html><html lang="${X.lang}"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>${k(c)}</title></head><body>${xl(n)}</body></html>`,
              "text/html",
            )
          : no(
              c + "." + y,
              n.map((A) => va(A, y === "md")).join(`

---

`),
              y === "md" ? "text/markdown" : "text/plain",
            );
      };
  }
  async function Bn(n) {
    const c = va(n);
    if ((Te(!1), navigator.share))
      try {
        await navigator.share({ title: $a(n), text: c });
        return;
      } catch (r) {
        if (r.name === "AbortError") return;
      }
    try {
      (await navigator.clipboard.writeText(c),
        Pt(u("লেখা কপি হয়েছে", "Copied to clipboard")));
    } catch {
      (Ot(
        u("লেখা কপি করুন", "Copy entry"),
        pi("entry", u("লেখা", "Text"), c, 'readonly rows="7"'),
      ),
        $("textarea", K).select());
    }
  }
  la({
    backup: () => io(),
    import: () => (le ? nl(se) : se()),
    bookExport: (n) =>
      cc(yi(T.notes.filter((c) => c.book === n && !c.trash && yl(c))), ui(n)),
  });
  let Xe = null,
    cn = 0,
    Gn = st(),
    viewWidth = 0,
    oo = 0;
  function lockIfIdle() {
    if (Rt || Ft || !T || (!le && !gl.size) || Date.now() - _a < X.autoLock * 6e4) return false;
    if (le) ya();
    else if (!be) {
      // Only a notebook is protected. Save and close it, leaving the rest
      // of the diary usable without an app-level unlock screen.
      qn();
      Ba();
      Me();
    }
    return true;
  }
  function Al() {
    if (!lockIfIdle()) _a = Date.now();
  }
  // A sheet at the top can be pulled down. Away from the top its body scrolls
  // normally; the visible grip can always be dragged, even on a long form.
  K.addEventListener('scroll', ({target}) => {
    if (target.matches('.sheet')) target.classList.toggle('scrolled',target.scrollTop > 0);
  },true);
  function El(n) {
    if (n.isPrimary === false || n.button > 0) {
      if (Xe) il({pointerId:Xe.id,clientX:Xe.x,clientY:Xe.y},true);
      return;
    }
    cn = 0;
    Al();
    const c = n.target,
      r = c.closest(".ripple");
    if (r && !bl()) {
      const R = r.getBoundingClientRect(),
        D = document.createElement("i");
      ((D.className = "wave"),
        (D.style.left = n.clientX - R.left + "px"),
        (D.style.top = n.clientY - R.top + "px"),
        r.append(D),
        setTimeout(() => D.remove(), 570));
    }
    if (Rt || Ft || be) return;
    const s = $(".note.reveal", m);
    if (
      (s && !s.contains(c) && (s.classList.remove("reveal"), syncSwipes(s)),
      c.closest(
        "input,textarea,select,.toolstrip,.strip,.viewer.zoomed,.heat,.dz-cats,.dz-chips",
      ))
    )
      return;
    if (n.pointerType === 'mouse' && c.closest('[contenteditable=true]')) return;
    const h = c.closest(".note-front")?.closest(".note"),
      y = c.closest('.sheet,.zoom'),
      A = {
        x: n.clientX,
        y: n.clientY,
        start: performance.now(),
        id: n.pointerId,
        row: h,
        hero: !!c.closest(".hero,.guide"),
        shelf: !!c.closest('.shelf-track.paged'),
        paper: j && c.closest('.paper,.readbar'),
        drawer: Qe && c.closest('#nav,#navScrim') ? ot : y,
        modal: !K.hidden,
        slide: !1,
        hold: 0,
        first: y && (y.scrollTop <= 0 || !!c.closest('.sheet-title')),
      };
    ((Xe = A),
      h &&
        ((A.width = $(".swipes", h)?.offsetWidth || 0),
        (A.open = h.classList.contains("reveal")),
        (A.hold = setTimeout(() => {
          Xe !== A ||
            !h.isConnected ||
            ((Xe = null), (cn = performance.now() + 520), Fl(17), Ii(h.dataset.note));
        }, 510))));
  }
  function Rl(n) {
    if (!Xe || Xe.id !== n.pointerId) return;
    if (bkEdge && bkEdge.id === n.pointerId && bkEdge.dx > 10) return;
    const c = Xe,
      r = n.clientX - c.x,
      s = n.clientY - c.y;
    if (c.drawer) {
      if (!c.axis && Math.max(Math.abs(r),Math.abs(s)) > 9) {
        if (Math.abs(r) > Math.abs(s)*1.25 && (c.drawer !== ot || r < 0)) c.axis = 'x';
        else if (c.first && s > Math.abs(r)*1.25) c.axis = 'y';
        else { Xe = null; return; }
        c.sign = c.axis === 'x' && r < 0 ? -1 : 1;
        c.distance = c.axis === 'x' ? c.drawer.offsetWidth : c.drawer.offsetHeight;
        if (c.drawer.isConnected && n.isTrusted) c.drawer.setPointerCapture?.(n.pointerId);
      }
      if (c.axis && !bl()) {
        const offset = ct((c.axis === 'x' ? r : s)*c.sign,0,c.distance)*c.sign;
        if (c.drawer === ot) {
          ot.style.transition = 'none';
          ot.style.transform = `translateX(${offset}px)`;
          $('#navScrim').style.opacity = 1 + offset/c.distance;
        } else c.drawer.style.translate = c.axis === 'x' ? `${offset}px 0` : `0 ${offset}px`;
      }
      return;
    }
    if (c.turn) {
      c.turn.paint(-c.turn.direction*r/c.turn.width);
      return;
    }
    if (
      (Math.abs(r) + Math.abs(s) > 9 && clearTimeout(c.hold),
      !c.slide && Math.abs(s) > 16 && Math.abs(s) > Math.abs(r) && !c.modal)
    ) {
      Xe = null;
      return;
    }
    if (c.paper && Math.abs(r)>12 && Math.abs(r)>Math.abs(s)*1.4) {
      if (!c.paper.isConnected || !getSelection()?.isCollapsed || performance.now()-c.start>550) {
        Xe = null;
        return;
      }
      c.turn = beginTurn(r<0 ? 1 : -1,c.y);
      if (!c.turn) { Xe = null; return; }
      if (n.isTrusted) c.paper.setPointerCapture?.(n.pointerId);
      c.turn.paint(Math.abs(r)/c.turn.width);
      return;
    }
    if (
      c.row &&
      !Yt &&
      (c.slide ||
        (Math.abs(r) > 10 && Math.abs(r) > Math.abs(s) && (r < 0 || c.open)))
    ) {
      if (!c.slide) {
        ((c.slide = !0), c.row.classList.add("dragging"));
        try {
          c.row.setPointerCapture(n.pointerId);
        } catch {}
      }
      const h = ct(r - (c.open ? c.width : 0), -c.width, 0);
      ($(".note-front", c.row).style.setProperty(
        "transform",
        `translateX(${h}px)`,
        "important",
      ),
        ($(".swipes", c.row).style.transform = `translateX(${c.width + h}px)`));
    }
  }
  function il(n, c = !1) {
    if (n.pointerId === bkEdgeDoneId && performance.now() - bkEdgeAt < 1000) {
      Xe = null;
      return;
    }
    if (!Xe || n.pointerId !== Xe.id) return;
    const r = Xe,
      s = n.clientX - r.x,
      h = n.clientY - r.y;
    if (r.drawer) {
      Xe = null;
      const panel = r.drawer;
      if (!r.axis || !panel.isConnected) return;
      cn = performance.now()+300;
      const travel = (r.axis === 'x' ? s : h)*r.sign;
      const drop = !c && !be && !Rt && (travel > ct(r.distance*.24,48,90) || (travel > 38 && performance.now()-r.start < 240));
      if (panel === ot) {
        ot.style.removeProperty('transition');
        ot.style.removeProperty('transform');
        $('#navScrim').style.removeProperty('opacity');
        if (drop && Qe) al(false);
        return;
      }
      const from = panel.style.translate;
      panel.style.removeProperty('translate');
      if (!from || bl() || !panel.animate) { if (drop) dismissSheet(); return; }
      const to = r.axis === 'x' ? `${r.sign*105}% 0` : '0 105%';
      const settle = panel.animate([{translate:from,opacity:1},{translate:drop ? to : '0 0',opacity:drop ? 0 : 1}],
        {duration:drop ? 165 : 195,easing:'cubic-bezier(.22,.7,.2,1)'});
      if (drop) settle.onfinish = () => { if (panel.isConnected) dismissSheet(); };
      return;
    }
    if (r.turn) {
      Xe = null;
      cn = performance.now()+270;
      const distance = -r.turn.direction*s;
      const commit = !c && Math.abs(h)<distance && (distance>ct(r.turn.width*.21,53,115) || (distance>38 && performance.now()-r.start<245));
      r.turn.finish(commit);
      return;
    }
    if (((Xe = null), clearTimeout(r.hold), r.slide)) {
      (r.row.classList.remove("dragging"),
        $(".note-front", r.row).style.removeProperty("transform"),
        $(".swipes", r.row).style.removeProperty("transform"),
        c ||
          r.row.classList.toggle(
            "reveal",
            r.open ? s < 30 : s < -Math.min(53, r.width / 2),
          ),
        syncSwipes(r.row),
        (cn = performance.now() + 340));
      return;
    }
    if (!(c || Rt || r.paper || r.modal || performance.now() - r.start > 1e3)) {
      if (j?.mode === 'read' && n.pointerType === 'mouse' && !getSelection().isCollapsed) return;
      Math.abs(s) < 65 ||
        Math.abs(s) < Math.abs(h) * 1.55 ||
        ((cn = performance.now() + 360),
        r.hero
          ? F.group === 'guide'
            ? guideSlide(na + (s < 0 ? 1 : -1))
            : Lo(Sa + (s < 0 ? 1 : -1))
          : r.shelf ? stepShelf(s < 0 ? 1 : -1)
          : s > 0 && $l());
    }
  }
  (I.addEventListener("pointerdown", El, { passive: !0 }),
    I.addEventListener("pointermove", Rl, { passive: !0 }),
    I.addEventListener("pointerup", il),
    I.addEventListener("pointercancel", (n) => il(n, !0)),
    I.addEventListener("contextmenu", (n) => {
      n.target.closest(".note,.volume") && n.preventDefault();
    }),
    I.addEventListener("click", async (n) => {
      if (n.detail && performance.now() < cn) {
        n.preventDefault();
        return;
      }
      if (n.target.id === 'navScrim') {
        if (Qe && !be) al(false);
        return;
      }
      if (n.target === K) {
        dismissSheet();
        return;
      }
      if (n.target.matches(pickable)) {
        n.preventDefault();
        openPicker(n.target);
        return;
      }
      const c = n.target.closest("[data-tick]");
      if (c) {
        (n.preventDefault(), Jo(c));
        return;
      }
      const r = n.target.closest(".copy img[data-photo]");
      if (r) {
        (n.preventDefault(), Tr(r));
        return;
      }
      const s = n.target.closest("[data-act]");
      if (!s || Rt || Ft || be || s.disabled) return;
      const h = s.dataset.act;
      if (!K.hidden && !K.contains(s) && h !== "retry") return;
      const y = s.closest(".note.reveal");
      if (y && h !== "quick") {
        (y.classList.remove("reveal"), syncSwipes(y));
        return;
      }
      Fl();
      try {
        await Xi[h]?.(s.dataset.v || "", s, n);
      } catch {
        Pt(
          u(
            "কাজটি করা যায়নি। আবার চেষ্টা করুন।",
            "Could not complete this action. Please try again.",
          ),
        );
      }
    }),
    document.addEventListener("keydown", (n) => {
      Al();
      if (n.isComposing || n.defaultPrevented) return;
      if (n.target.matches?.('.copy img[role=button]') && ['Enter',' '].includes(n.key)) {
        n.preventDefault();
        if (!n.repeat && !Rt && K.hidden) Tr(n.target);
        return;
      }
      if (!Rt && !Ft && !be && K.hidden && !Qe && !Yt && !n.altKey && !n.shiftKey) {
        if (undoAction && (n.ctrlKey || n.metaKey) && n.key.toLowerCase() === 'z' &&
            !n.target.closest('input,textarea,select,[contenteditable]')) {
          n.preventDefault();
          return Xi.undoAction();
        }
        if (!j && (ia() || F.page === 'search' || F.kind === 'book') && (n.ctrlKey || n.metaKey) && n.key.toLowerCase() === 'k') {
          n.preventDefault();
          if (F.kind === 'book') return Xi.bookSearch(F.folder);
          if (F.page === 'search') {
            $('#query').focus(); $('#query').select();
            return;
          }
          return Xi.nav('search');
        }
        if (j?.mode === 'read' && (n.ctrlKey || n.metaKey) && n.key.toLowerCase() === 'f') {
          n.preventDefault();
          return j.find('open');
        }
        if (j?.mode === 'read' && n.target.id !== 'findText' && !n.ctrlKey && !n.metaKey && ['ArrowLeft','ArrowRight'].includes(n.key)) {
          n.preventDefault();
          if (!n.repeat) Vo(n.key === 'ArrowLeft' ? -1 : 1);
          return;
        }
      }
      if (n.key === 'Escape' && !be) {
        const revealed = $('.note.reveal', m);
        n.preventDefault();
        if (K.hidden && !Qe && revealed) {
          revealed.classList.remove('reveal');
          syncSwipes(revealed);
        } else if (K.hidden && !Qe && $('#paperFind:not([hidden])',m)) j.find('close');
        else if (K.hidden && !Qe && n.target.id === 'query' && wa) clearQuery();
        else if (bkCan()) $l();
        return;
      }
      if (n.key === 'Tab' && (!K.hidden || Qe)) {
        const pane = K.hidden ? ot : K;
        const c = nt(
          'button,input,textarea,select,a[href],[tabindex="0"]',
          pane,
        ).filter((h) => h.offsetParent && !h.disabled);
        if (!c.length) return;
        const r = c[0],
          s = c[c.length - 1];
        n.shiftKey &&
        (document.activeElement === r ||
          document.activeElement === $("[role=dialog]", K))
          ? (n.preventDefault(), s.focus())
          : !n.shiftKey &&
            document.activeElement === s &&
            (n.preventDefault(), r.focus());
      }
      (n.ctrlKey || n.metaKey) &&
        n.key.toLowerCase() === "s" &&
        j &&
        (n.preventDefault(), re());
    }));
  function un() {
    const n = window.visualViewport;
    if (n && n.scale > 1.02) return;
    const c = Math.round(n?.height || innerHeight),
      width = Math.round(n?.width || innerWidth),
      r = n?.offsetTop || 0;
    if (
      (document.documentElement.style.setProperty("--vh", c + "px"),
      document.documentElement.style.setProperty("--vy", r + "px"),
      I.classList.toggle("keyboard", innerHeight - c > 100),
      I.classList.toggle("compact-keyboard", c < 360),
      j && (c !== oo || width !== viewWidth))
    ) {
      bi();
      const s = document.activeElement;
      (s?.closest(".paper") &&
        j.mode !== "focus" &&
        s.id !== "writing" &&
        s.scrollIntoView({ block: "nearest" }),
        s?.id === "writing" &&
          requestAnimationFrame(j.mode === "focus" ? Mi : en));
    }
    if (F.page === 'home' && (width !== viewWidth || (c < 530) !== (oo < 530))) syncShelf($('.shelf-track.paged',m), true);
    viewWidth = width;
    oo = c;
  }
  (window.visualViewport?.addEventListener("resize", un),
    window.visualViewport?.addEventListener("scroll", un),
    window.addEventListener("resize", () => {
      un();
    }),
    I.addEventListener("input", Al));
  let co = "";
  function rn() {
    if (Rt || !T || Ft || lockIfIdle()) return;
    const n = dateAt(Date.now(), X.zone);
    (X.reminder &&
      !j &&
      !document.hidden &&
      K.hidden &&
      co !== st() &&
      `${kt(n.getUTCHours())}:${kt(n.getUTCMinutes())}` === X.at &&
      !T.notes.some((c) => c.book === X.book && tt(c) === st() && Pa(c)) &&
      ((co = st()),
      Pt(
        u(
          "আজকের কথা লিখে রাখবেন?",
          "A little time for today’s page?",
        ),
        4200,
      )),
      Gn !== st() && ((Gn = st()), we() && Wt(), !j && K.hidden && Ae()));
  }
  function Yn() {
    (j && re(), I.classList.add("obscured"));
  }
  function zl() {
    (rn(), document.hidden || I.classList.remove("obscured"), un());
  }
  (document.addEventListener("visibilitychange", () => {
    document.hidden ? Yn() : zl();
  }),
    window.addEventListener("pagehide", Yn),
    window.addEventListener("pageshow", zl),
    window.addEventListener("blur", () => {
      le || gl.size || document.hidden ? Yn() : j && re();
    }),
    window.addEventListener("focus", zl),
    window.addEventListener("beforeunload", (n) => {
      (j && re(),
        (Wa || (Ia && (le || bookKeys.size || be))) && (n.preventDefault(), (n.returnValue = "")));
    }),
    window.addEventListener("afterprint", () =>
      $("#printing").replaceChildren(),
    ));
  const uo = setInterval(() => {
    if (!I.isConnected) {
      clearInterval(uo);
      return;
    }
    rn();
  }, 12e3);
  try {
    bkInit();
  } catch {}
  async function mu() {
    (un(), ($("#privacy").innerHTML = cr(62)));
    try {
      ue = await Ma.open();
      if (ue.head?.lock)
        ((Rt = !0),
          (le = ue.head.lock),
          (X = {
            ...P,
            lang: hl(ue.head.lang, ["bn", "en"], "bn"),
            theme: hl(ue.head.theme, ["light", "dark", "auto", "time"], "time"),
          }));
      else {
        T = await openLibrary(null);
        X = T.prefs;
        if (!Wa && (!ue.head || we())) Wt();
        Cn();
      }
      // Show the local library immediately; only subsequent navigation fades.
      Me();
      window.__dinlipiStore.watch?.(() => { pendingTab = true; followTab(); });
      window.addEventListener('storage', e => { if (e.key === backupRevision) ec(); });
    } catch {
      ((m.innerHTML = `<div class="lockscreen">${Gi()}${B1()}<h2 class="heading">${u("অ্যাপ খোলা যায়নি", "Cannot open the journal")}</h2><p class="notice">${u("এই ব্রাউজারে রাখা কপিটি পড়া যায়নি। আগের তথ্য মুছে ফেলা হয়নি।", "The local copy could not be read. Your original data has not been cleared.")}</p><button id="reload" class="primary">${u("আবার চেষ্টা করুন", "Try again")}</button></div>`),
        ($("#reload").onclick = () => location.reload()));
    }
  }
  return (Tt.boot(), mu(), () => {});
}
