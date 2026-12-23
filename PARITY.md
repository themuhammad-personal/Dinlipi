# PARITY.md — ওয়েব ↔ অ্যান্ড্রয়েড মিলের চেকলিস্ট

একমাত্র চূড়ান্ত নমুনা: `main` ব্রাঞ্চের ওয়েব অ্যাপ (`src/`, `public/`)।

**কাজের ক্রম (বর্তমান):** আগে সব মূল কাজ সচল → তারপর সূক্ষ্ম পিক্সেল মিল ও নদীর দৃশ্য। ডিজাইন শুরু থেকেই ওয়েবের টোকেন, ফন্ট ও মাপে।

চিহ্ন: ✅ কাজ করে, এমুলেটরে টেস্ট করা · 🟢 বানানো, আলাদা টেস্ট নেই · 🟡 আংশিক (মন্তব্যে কী বাকি) · ⬜ বাকি · ➖ শুধু ওয়েবের, বাদ
"কাজ করে" মানে আচরণ ঠিক; পিক্সেল-মিল আলাদা ধাপ, শেষে।

বন্ধনীর নাম = `engine.js`-এর `data-act`। কোনো বোতাম খুঁজতে এই নাম ধরে খুঁজুন।

## সোর্স পাঠের অবস্থা

| ফাইল | অবস্থা |
|---|---|
| `src/dinlipi/engine.js` (৭৩৫৮ লাইন) | সম্পূর্ণ |
| `src/dinlipi/base.css`, `books.css`, `paper.css`, `src/index.css`, `src/scene/clock.css`, `src/type/fonts.css` | সম্পূর্ণ |
| `src/App.tsx`, `main.tsx`, `index.html`, `store.js`, `gallery.ts`, `lib/clock.ts`, `lib/daylight.ts`, `lib/ink.ts`, `scene/palette.ts` | সম্পূর্ণ |
| `src/scene/River.tsx`, `boat.ts`, `sky.ts`, `riverbank.ts`, `paint.ts`, `riverlight.svg`, `lib/ambience.ts` | বাকি, নদীর দৃশ্যের ধাপে পড়া হবে |
| `src/lib/folder.ts` (GitHub Pages এক্সপোর্ট), `lib/install.ts`, `offline-worker.js` | ➖ শুধু ওয়েবের |

## ১. খোলস ও নেভিগেশন

| কাজ | ওয়েবে | অবস্থা | মন্তব্য |
|---|---|---|---|
| মেনু খোলা/বন্ধ (`menu`, `menuClose`), পাশ টেনে বন্ধ, ছায়ায় চাপ | `al`, `Hn` | ⬜ | |
| মেনুর পাতা (`nav`: home, diary, search, stats, settings) | `Hn` | ⬜ | |
| এখনই লুকান / তালা দিন (`panic`) | `ya` | ⬜ | |
| ফিরে যাওয়া (`back`), ফোনের ব্যাক বাটন/জেসচার | `bkBack` | ⬜ | ধাপের ক্রম: শিট → মেনু → বাছাই → সোয়াইপ → খোঁজা → ফোকাস → আগের পাতা |
| শিট: টেনে নামানো, ছায়ায় চাপ, `close`, একটির ওপর আরেকটি | `Vi`, `Ot`, `dismissSheet` | ⬜ | |
| তালিকা-বাছাই, তারিখ ও সময়ের শিট | `openPicker`, `pickDate`, `pickTime` | ⬜ | |
| টোস্ট ও ফেরান (`undoAction`) | `Pt` | ⬜ | |
| সেভ-ত্রুটির বার (`retry`, `backup`) | `Cn` | ⬜ | |
| অন্য ট্যাবের কপি (`loadLatest`) | `followTab` | ➖ | অ্যান্ড্রয়েডে একটিই কপি |
| কম্পন | `Fl` | ⬜ | |

## ২. হোম

| কাজ | ওয়েবে | অবস্থা | মন্তব্য |
|---|---|---|---|
| মাস্টহেড, ঘড়ি, তারিখ | `App.tsx` | 🟢 | |
| নদীর দৃশ্য, সোয়াইপ, তুলির কিনারা | `scene/*.ts` | ⬜ | শেষ ধাপ |
| খাতার তাক, চারটি করে পাতা (`shelfStep`), মলাটের ছবি | `bookShelf`, `Ki`, `books.css` | ⬜ | |
| খাতা খোলা (`openBook`) ও মলাট খোলার অ্যানিমেশন | `vr` | ⬜ | |
| নতুন খাতা (`bookForm`) | `Wc` | ⬜ | |
| সাম্প্রতিক ৪টি লেখা, সব দেখুন (`collection:all`), খালি হলে নতুন পাতা (`today`) | `Bc` | ⬜ | |
| সংগ্রহের সূচি (`collection`: stars, capsules, archive, trash) | `Bc` | ⬜ | |

## ৩. খাতা ও লেখার তালিকা

| কাজ | ওয়েবে | অবস্থা | মন্তব্য |
|---|---|---|---|
| সব লেখা, পিন করা, প্রিয়, আর্কাইভ, ট্র্যাশ, সময়ের খাম, ট্যাগ, তারিখ | `fr`, `inCollection` | ⬜ | |
| লিখতে বসুন (`new`), নতুন লেখার শিট, ৭টি ছাঁচ (`template`), ট্যাগের ছাঁচ | `lu`, `kr` | ⬜ | |
| ফোল্ডার: বাছা (`folder`), নতুন (`newFolder`), নাম বদল (`renameFolder`), মোছা (`deleteFolder`), মেনু (`folderMenu`) | `Pc`, `Zo` | ⬜ | |
| খাতার মেনু (`bookMenu`): আগে/পরে নেওয়া (`reorder`), সম্পাদনা, রপ্তানি (`bookExport`), খোঁজ (`bookSearch`), সংগ্রহ (`collectionMenu`), মোছা (`deleteBook`) | `$r` | ⬜ | |
| সাজানো (`sort`, `setSort`), দেখার ধরন তালিকা/ছক/সময়রেখা (`layout`, `setLayout`) | | ⬜ | |
| সারি সোয়াইপ (`quick`: pin, archive, trash, restore, erase) | `qo`, `syncSwipes` | ⬜ | |
| চেপে ধরে বা বোতামে বাছাই (`selectMode`, `selectAll`, `endSelect`, `multi`, `multiMove`, `multiDelete`, `batch`, `exportSelected`) | `selectionTools`, `eu` | ⬜ | |
| ট্র্যাশ: ফেরানো (`restoreOne`), চিরতরে মোছা (`eraseOne`), খালি করা (`clearTrash`), মেয়াদ | `au`, `we` | ⬜ | |
| অন্য খাতায় সরানো | `Uo` | ⬜ | |
| ট্যাগ (`tags`, `tagForm`, `tagList`, `deleteTag`, `addCats`), লেখার ট্যাগ ও রং (`addMetaTag`) | `_l`, `tu`, `Fi` | ⬜ | |
| সময়ের খাম (`letter`), তারিখের আগে বন্ধ | `Wo`, `Bo` | ⬜ | |
| লম্বা তালিকা ধাপে ধাপে (`loadRows`) | `_o` | ⬜ | অ্যান্ড্রয়েডে LazyColumn, তাই "আরও দেখুন" বোতাম লাগে না |

## ৪. সম্পাদক

| কাজ | ওয়েবে | অবস্থা | মন্তব্য |
|---|---|---|---|
| শিরোনাম, মূল লেখা, কৃতজ্ঞতা/সেরা মুহূর্ত/আবহাওয়া | `pageContent`, `ou` | ⬜ | |
| নিজে থেকে সেভ (২১০ ms), অবস্থা দেখানো, খালি পাতা না রাখা | `Ye`, `re`, `pa`, `to` | ⬜ | |
| পেছানো/এগোনো (`format`: undo, redo) | `Go` | ⬜ | |
| অক্ষর: bold, italic, underline, strikeThrough, highlight, color, link (`unlink`), removeFormat | `an`, `Ko`, `ru` | ⬜ | |
| অনুচ্ছেদ: paragraph, h1, h2, h3, quote, insertUnorderedList, insertOrderedList, todo, justifyLeft/Center/Right, indent, outdent | `an` | ⬜ | |
| সাজ: divider, washi, sticky, clip | `an` | ⬜ | |
| ছবি: গ্যালারি/ক্যামেরা (`photoChoose`), ছবির কথা, বড় করে দেখা (`zoom`), সরানো | `Fo`, `Tr` | ⬜ | |
| Enter ও Backspace-এর নিয়ম (তালিকা, টিক, উদ্ধৃতি, স্টিকি) | `keydown` | ⬜ | |
| সব সরঞ্জাম (`formats`) | `su` | ⬜ | |
| পাতার নকশা (`deco`, `decoTab/Cat/Add/Sel/Pos/Tone/Flip/Cover/Dup/Del/Clear/Auto`) | `Tt` | ⬜ | |
| মন কেমন (`mood`, `clearMood`) | `hu` | ⬜ | |
| প্রশ্ন বদল (`shuffle`), প্রশ্ন বসানো (`usePrompt`) | | ⬜ | |
| পড়া / লেখা / মনোযোগ (`mode`) | `Pi` | ⬜ | |
| পাতায় খুঁজুন (`findPage`) | `connectFind` | ⬜ | |
| আগের/পরের পাতা (`adjacent`), আঙুলে পাতা ওল্টানো | `pageLinks`, `beginTurn` | ⬜ | |
| আরও (`editMenu`, `noteAction`: star, deco, meta, move, pin, style, share, export, archive, trash) | `uu`, `Xo` | ⬜ | |
| ৭ ধরনের কাগজ, ১১টি হরফ, আকার, লাইনের ফাঁক | `ln`, `paper.css` | ⬜ | |

## ৫. খোঁজ, ডায়েরি, পরিসংখ্যান

| কাজ | ওয়েবে | অবস্থা | মন্তব্য |
|---|---|---|---|
| খোঁজ: শব্দ, "হুবহু বাক্য", বাংলা/ইংরেজি অঙ্ক এক, মিল দাগানো (`clearQuery`) | `searchTerms`, `pr` | ⬜ | |
| ফিল্টার ১৩টি (`filters`, `removeFilter`, `resetFilters`) | `hr` | ⬜ | |
| ক্যালেন্ডার (`month`, `jumpMonth`, `day`, `diaryPage`, `today`) | `eo` | ⬜ | |
| ডায়েরির পছন্দ (`diaryOptions`): খাতা, সপ্তাহের শুরু, মনে করানো | | ⬜ | মনে করানো ওয়েবের মতোই, শুধু অ্যাপ খোলা থাকলে |
| টানা দিন, ৭/৩০/১০০ দিনের অভিনন্দন, আজকের ভাবনা, মনের ওঠানামা, এই দিনে | `ua`, `Ra`, `Qn` | ⬜ | |
| পরিসংখ্যান: মোট, বছরের দিনপঞ্জি (`year`, `insightMonth`), ট্যাগ, মন, সময় (`insightFilter`) | `tc`, `Po`, `_n` | ⬜ | |

## ৬. সেটিংস

| কাজ | ওয়েবে | অবস্থা | মন্তব্য |
|---|---|---|---|
| ছয়টি অধ্যায় খোলা/বন্ধ (`settingsGroup`) | `xr` | ⬜ | |
| ভাষা, থিম | `lang`, `theme` | ⬜ | |
| ঘড়ি: zone, twentyFour, bengali, seconds, hijriDate, hijriAdjust, ডিফল্ট (`resetRiver`) | | ⬜ | |
| দৃশ্যের অ্যানিমেশন | `motion` | 🟡 | এখন শুধু নামের ঢেউ মানে; নদী শেষ ধাপে |
| প্রকৃতির শব্দ | `sound`, `lib/ambience.ts` | ⬜ | শেষ ধাপ |
| কম্পন, কম অ্যানিমেশন | `haptic`, `reduce` | ⬜ | |
| ট্র্যাশের মেয়াদ, স্বয়ংক্রিয় তালা | `retention`, `autoLock` | ⬜ | |
| পরিচিতি (`guideSlide`, `guideNext`) | `kl` | ⬜ | |

## ৭. তালা, ব্যাকআপ, রপ্তানি

| কাজ | ওয়েবে | অবস্থা | মন্তব্য |
|---|---|---|---|
| অ্যাপের পিন ও পাসফ্রেজ (`security`, `changePin`, `removePin`), তালার স্ক্রিন, ভুল হলে অপেক্ষা | `sa`, `Rn`, `Tl`, `on` | ⬜ | |
| খাতার আলাদা তালা (`bookLocks`, `bookLock`, `changeBookPin`, `removeBookPin`, `relockBook`) | `saveBookLock`, `wl` | ⬜ | |
| নিষ্ক্রিয় থাকলে তালা, অ্যাপ সরালে আড়াল | `lockIfIdle`, `Yn` | ⬜ | |
| ব্যাকআপ নেওয়া, এনক্রিপ্ট করা (`backup`) | `io` | ⬜ | |
| ব্যাকআপ ফেরানো (`import`): মেশানো/বদলানো, আগেই গণনা | `Ve`, `ic`, `nc` | ⬜ | |
| পুরোনো ব্যাকআপের ব্যক্তিগত খাতা | `sealLegacyBooks` | ⬜ | |
| রপ্তানি (`downloadEntry`): md, txt, html, প্রিন্ট/PDF | `cc`, `va`, `Ul`, `xl`, `pu` | ⬜ | |
| শেয়ার | `Bn` | ⬜ | |

## ৮. ভিত্তি

| বিষয় | অবস্থা | মন্তব্য |
|---|---|---|
| ঘড়ি, তারিখ, হিজরি, আলো, ৭২টি টোকেন | ✅ | ওয়েবের নিজের কোডের ফলের সঙ্গে ইউনিট টেস্ট (এমুলেটর নয়) |
| স্কিমা, এনক্রিপশন, ব্যাকআপ ফাইল পড়া-লেখা | ✅ | ইউনিট টেস্ট |
| ফন্ট, ছবি রূপান্তর | 🟢 | নিচের তালিকা |
| স্থায়ী সাইনিং কী | 🟡 | Secrets বসানো বাকি (`android/SIGNING.md`) |

## ৯. অ্যান্ড্রয়েডের জন্য বদলানো লেখা

শুধু যেখানে "ব্রাউজার" বললে তথ্যটা ভুল হতো:

| ওয়েবে | অ্যান্ড্রয়েডে |
|---|---|
| এই ব্রাউজারে সেভ করা যায়নি। | এই ফোনে সেভ করা যায়নি। |
| ব্রাউজারে জায়গা কম। সেভ হয়নি। | ফোনে জায়গা কম। সেভ হয়নি। |
| এই ব্রাউজারে (স্টোরেজের শিরোনাম) | এই ফোনে |
| সব তথ্য এই ব্রাউজারেই সেভ থাকে… ব্রাউজারের ডেটা মুছলে… | সব তথ্য এই ফোনেই সেভ থাকে… অ্যাপের ডেটা মুছলে বা অ্যাপ আনইনস্টল করলে… |
| লেখা এই ব্রাউজারেই সেভ থাকে। | লেখা এই ফোনেই সেভ থাকে। |
| এই ব্রাউজারে রাখা কপিটি পড়া যায়নি। | এই ফোনে রাখা কপিটি পড়া যায়নি। |

## ১০. অ্যাসেট

| অ্যাসেট | অ্যান্ড্রয়েডে | চেহারা বদলেছে? |
|---|---|---|
| ২০টি ফন্ট + Figtree (WOFF2) | TTF | না |
| 'Dinlipi Numerals' | আলাদা দুটি TTF | না |
| ২৬টি AVIF | lossless WebP | না |
| `paints/*` (পাতার ১২২টি নকশা) | প্রতিটি আলাদা WebP, `tools/android/convert_art.mjs` | SVG পাতাগুলো librsvg দিয়ে ছবিতে বদলানো; সূক্ষ্ম পার্থক্য থাকতে পারে |
| `marks/*` (খাতার ৬০টি চিহ্ন) | আলফা মাস্ক WebP | একই পদ্ধতি |
| `riverlight.svg` | আঁকা হয়নি | শেষ ধাপ |
| অ্যাপ আইকন | `ic_launcher.png` | adaptive icon এখনো নয় |

## ১১. Reference স্ক্রিনশট

`reference/`: ৫০টি ছবি (৪১২×৯১৫, ২x), হেডলেস Chromium-এ তোলা। তালিকা `reference/README.md`-এ।
এখনো ধরা হয়নি: প্রতিটি ডায়ালগ, সম্পাদকের টুলবার, তালার স্ক্রিন, ১৬টি মলাট, ৭টি কাগজ, ১১টি ফন্ট।
