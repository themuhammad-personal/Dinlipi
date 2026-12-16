import { memo, useLayoutEffect, useState, useSyncExternalStore, type CSSProperties } from 'react'
import { createPortal } from 'react-dom'
import { Bookmark, BookMarked, BookOpenText, Ellipsis, NotebookPen, PenLine, PenTool, Search } from 'lucide-react'
import './dinlipi/store.js'
import { startDiary } from './dinlipi/engine.js'
import { getMoment, subscribe, hijriDate, writtenDate, numbers, pad, greeting } from './lib/daylight'
import { River } from './scene/River'
import riverlight from './scene/riverlight.svg?raw'
import { registerOffline } from './lib/install'

function Quill() {
  return <svg viewBox="0 0 52 56" className="quill-mark" fill="currentColor" aria-hidden="true">
    <path d="M7 47c3-10 12-22 33-36C24 20 18 26 10 36c.5-6 3-11 6-15l.7 6L19 17c2-3 5-5 9-7l-1 6 4-8C36 5 44 4 50 3l-4 11-11 6 8-2c-3 5-7 10-12 13l-9 1 6 1c-4 3-9 4-14 5l-6 10z"/>
    <path d="M2 51c8-5 18-4 26-4s13 0 19-3c-5 6-12 5-20 5-10 0-18 0-25 4z"/>
  </svg>
}

// Keep each Bengali vowel sign with its consonant as the wave crosses the name.
const wordmarks = {
  bn: [['দি', Quill], ['ন', BookMarked], ['লি', NotebookPen], ['পি', PenTool]],
  en: [['D', Quill], ['i', BookMarked], ['n', NotebookPen], ['l', PenLine],
    ['i', Bookmark], ['p', BookOpenText], ['i', PenTool]],
} as const

const Masthead = memo(function Masthead({ en }: { en: boolean }) {
  const menu = en ? 'Open menu' : 'সাইডবার খুলুন'
  const search = en ? 'Search entries' : 'লেখা খুঁজুন'
  const letters = wordmarks[en ? 'en' : 'bn']
  return <header className="mast">
    <button type="button" className="brand-quill" data-act="menu" aria-controls="nav" aria-expanded="false" aria-label={menu} title={menu}>
      <Ellipsis strokeWidth={2.8} aria-hidden="true" />
    </button>
    <h1 className="mast-brand" aria-label={en ? 'Dinlipi' : 'দিনলিপি'}>
      {letters.map(([glyph, Mark], index) => (
        <span className="mast-glyph" key={glyph + index} aria-hidden="true" style={{ '--slot': index } as CSSProperties}>
          <span>{glyph}</span>
          <Mark />
        </span>
      ))}
    </h1>
    <button type="button" className="mast-search" data-act="nav" data-v="search" aria-label={search} title={search} aria-keyshortcuts="Control+k Meta+k">
      <Search strokeWidth={1.9} aria-hidden="true" />
    </button>
  </header>
})

function Sprig() {
  return <svg aria-hidden="true" className="sprig" viewBox="0 0 110 38" fill="currentColor">
    <path d="M2 26.5c31-2 60 0 94-19M20 25q16-1 25-5M39 24Q56 22 67 26M55 21Q63 18 72 9" fill="none" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" />
    <path d="M26 25C34 16 40 14 51 14q-7 9-25 11Zm13-.6C52 24 54 29 61 33q-13 1-22-8.6Zm13-3C61 9 65 8 73 6q-4 10-21 15.4Zm8.7 1.4C73 19.2 79 24 87 24q-15 7-26.3-1.2Zm12-6.8C79 14 91 15 95 17q-10 6-22.3-1Zm10-3.2C87 4 94 4 103 2c-4 6.7-11.5 9.3-20.3 10.8Z"/>
    <circle cx="56" cy="10" r="1.7"/><circle cx="98.5" cy="24" r="1.35"/>
  </svg>
}

// Mounted directly inside the original home scroller. It has no independent
// app state, time controls, audio controls or service worker.
function FrontPage({ slide }: { slide?: string }) {
  const { date, light, prefs } = useSyncExternalStore(subscribe, getMoment)
  const { twentyFour, seconds, bengali, hijriDate: showHijri, lang } = prefs
  const h = date.getUTCHours(), m = date.getUTCMinutes(), s = date.getUTCSeconds()
  const en = lang === 'en'
  const num = (value: number) => bengali ? numbers(pad(value)) : pad(value)
  const hour = num(twentyFour ? h : h % 12 || 12)
  const period = h < 12 ? 'AM' : 'PM'
  const label = `${hour}:${num(m)}${seconds ? ':' + num(s) : ''}${twentyFour ? '' : ' ' + period}`
  const hello = greeting(h, en)
  return <>
    <Masthead en={en}/>
    <section className="hero" tabIndex={0} data-slide={slide} aria-keyshortcuts="ArrowLeft ArrowRight"
      aria-label={en ? 'Riverscape and current time' : 'নদীর দৃশ্য ও বর্তমান সময়'}
      aria-description={en ? 'Swipe or use the left and right arrow keys to pan.' : 'নদীর অন্য অংশ দেখতে সোয়াইপ করুন বা বাঁ ও ডান তীরচিহ্নের কী চাপুন।'}>
      <River light={light} motion={prefs.motion && !prefs.reduce} en={en} />
      <div className="sky-wash" aria-hidden="true" />
      <div className="clock-panel">
        <div className="greeting flex items-center"><h2 key={hello}>{hello}</h2><Sprig /></div>
        <time className={'time-display flex items-center' + (bengali ? ' bangla' : '')} dateTime={`${pad(h)}:${pad(m)}:${pad(s)}`}>
          <span className="sr-only">{label}</span>
          <span className="big-time flex items-center" aria-hidden="true"><span>{hour}</span><span className="colon"><i/><i/></span><span>{num(m)}</span></span>
          {(!twentyFour || seconds) && <span className="small-time flex flex-col items-center" aria-hidden="true">
            {!twentyFour && <span className="meridiem">{period}</span>}
            {seconds && <span className="seconds">{num(s)}</span>}
          </span>}
        </time>
        <div className="dates"><p>{writtenDate(date, en)}</p>{showHijri && <p>{hijriDate(date, en, prefs.hijriAdjust)}</p>}</div>
      </div>
    </section>
  </>
}

function App() {
  const [opening, setOpening] = useState<HTMLElement | null>(null)
  useLayoutEffect(() => {
    registerOffline()
    startDiary(setOpening)
  }, [])
  return <>
    <div className="desk" aria-hidden="true" />
    <div id="app">
      <div className="river-paper" aria-hidden="true" dangerouslySetInnerHTML={{ __html: riverlight }} />
      <div id="workspace">
        <nav id="nav" aria-label="প্রধান মেনু" aria-hidden="true" />
        <div id="navScrim" aria-hidden="true" hidden />
        <main id="view" tabIndex={-1} />
      </div>
      <div id="modal" hidden />
      <div id="toast" aria-live="polite" role="status" />
      <div id="saveError" role="alert" hidden />
      <div id="privacy" aria-hidden="true" />
      <input type="file" id="photoFile" accept="image/*" aria-label="ছবি বাছুন" hidden />
      <input type="file" id="restoreFile" accept="application/json,.json" aria-label="ব্যাকআপ বাছুন" hidden />
    </div>
    <div id="printing" />
    {opening && createPortal(<FrontPage slide={opening.dataset.slide} />, opening)}
  </>
}

export default App
