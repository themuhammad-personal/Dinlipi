// The library shown in reference/ and in the Android screenshots.
export const DAY = '2025-03-14T10:30:00+06:00', NIGHT = '2025-03-14T21:15:00+06:00'
const note = (id, book, extra) => ({ id, book, html: '', created: Date.parse(DAY) - 864e5, updated: Date.parse(DAY) - 36e5, ...extra })
export const library = (theme, lang) => ({
  schema: 2,
  prefs: { theme, lang, zone: 'dhaka', motion: false, book: 'journal' },
  books: [
    { id: 'journal', name: 'আমার ডায়েরি', icon: 'quill', cover: 'brown', private: false, folders: [] },
    { id: 'ideas', name: 'ভাবনার খাতা', icon: 'sprig', cover: 'green', private: false, folders: [{ id: 'trips', name: 'ভ্রমণ' }] },
    { id: 'travel', name: 'ভ্রমণকথা', icon: 'peaks', cover: 'navy', private: false, folders: [] },
    { id: 'poems', name: 'গল্প ও কবিতা', icon: 'bloom', cover: 'burgundy', private: false, folders: [] },
  ],
  tags: [
    { id: 'life', name: 'দিনযাপন', color: '#844126' }, { id: 'nature', name: 'প্রকৃতি', color: '#3e5f42' },
    { id: 'trip', name: 'ভ্রমণ', color: '#364e73' }, { id: 'dream', name: 'স্বপ্ন', color: '#604266' },
  ],
  notes: [
    note('ref1', 'journal', { title: 'নদীর ধারে', day: '2025-03-13', tags: ['life', 'nature'], mood: 4, html: '<div>আজ বিকেলে নদীর ধারে অনেকক্ষণ হাঁটলাম। হালকা বাতাস ছিল, দূরে একটা পালতোলা নৌকা।</div><div>ফিরে এসে এক কাপ চা।</div>' }),
    note('ref2', 'ideas', { title: 'ভ্রমণের পরিকল্পনা', folder: 'trips', tags: ['trip'], pin: true, html: '<h2>সিলেট</h2><ul><li>চা-বাগান</li><li>জাফলং</li></ul>' }),
    note('ref3', 'poems', { title: 'বৃষ্টির দিন', star: true, html: '<div>জানালার কাচে বৃষ্টি লেখে<br>ছোট ছোট চিঠি।</div>' }),
  ],
  photos: {},
})
