# PARITY.md — ওয়েব ↔ অ্যান্ড্রয়েড মিলের চেকলিস্ট

একমাত্র চূড়ান্ত নমুনা: ওয়েব অ্যাপ (`src/`, `public/`)। বিস্তারিত বাগ ও পার্থক্যের তালিকা: [`AUDIT.md`](AUDIT.md)।

চিহ্ন: ✅ কাজ করে, এমুলেটরে বা ইউনিট টেস্টে যাচাই করা · 🟢 বানানো আছে, ফোনে/স্ক্রিনশটে সূক্ষ্ম যাচাই বাকি · 🟡 আংশিক বা বাগ আছে (মন্তব্যে কী বাকি) · ⬜ বাকি · ➖ শুধু ওয়েবের, বাদ

বন্ধনীর নাম = `engine.js`-এর `data-act`। কোনো বোতাম খুঁজতে এই নাম ধরে খুঁজুন।

## সোর্স পাঠের অবস্থা

| ফাইল | অবস্থা |
|---|---|
| `src/dinlipi/engine.js` (৭৩৫৮ লাইন) | ✅ সম্পূর্ণ পঠিত ও অডিটকৃত |
| `src/dinlipi/base.css`, `books.css`, `paper.css`, `src/index.css`, `src/scene/clock.css`, `src/type/fonts.css` | ✅ সম্পূর্ণ পঠিত ও অডিটকৃত |
| `src/App.tsx`, `main.tsx`, `index.html`, `store.js`, `gallery.ts`, `lib/clock.ts`, `lib/daylight.ts`, `lib/ink.ts`, `scene/palette.ts` | ✅ সম্পূর্ণ পঠিত ও অডিটকৃত |
| `src/scene/River.tsx`, `boat.ts`, `sky.ts`, `riverbank.ts`, `paint.ts`, `riverlight.svg`, `lib/ambience.ts` | ✅ সম্পূর্ণ পঠিত ও অডিটকৃত |
| `src/lib/folder.ts` (GitHub Pages এক্সপোর্ট), `lib/install.ts`, `offline-worker.js` | ➖ শুধু ওয়েবের |

## ১. খোলস ও নেভিগেশন

| কাজ | ওয়েবে | অবস্থা | মন্তব্য |
|---|---|---|---|
| মেনু খোলা/বন্ধ (`menu`, `menuClose`), পাশ টেনে বন্ধ, ছায়ায় চাপ | `al`, `Hn` | 🟡 | কাজ করে (টেস্টকৃত); মেনুর ভেতরে `.nav-river` ও কাগজের আঁশ বাকি |
| মেনুর পাতা (`nav`: home, diary, search, stats, settings) | `Hn` | ✅ | `PhoneTest.menuOpensEveryPage`-এ পরীক্ষিত |
| এখনই লুকান / তালা দিন (`panic`) | `ya` | ✅ | `PhoneTest.locks`-এ পরীক্ষিত |
| ফিরে যাওয়া (`back`), ফোনের ব্যাক বাটন/জেসচার | `bkBack` | ✅ | শিট → মেনু → বাছাই → সোয়াইপ → খোঁজা → ফোকাস → রিটার্ন মোড → সেটিংস অধ্যায় → আগের পাতা |
| শিট: টেনে নামানো, ছায়ায় চাপ, `close`, একটির ওপর আরেকটি | `Vi`, `Ot`, `dismissSheet` | 🟡 | কাজ করে; শিটের পটভূমিতে কাগজের আঁশ ও `.sheet-river` বাকি |
| তালিকা-বাছাই, তারিখ ও সময়ের শিট | `openPicker`, `pickDate`, `pickTime` | ✅ | এমুলেটর টেস্টে যাচাই করা |
| টোস্ট ও ফেরান (`undoAction`) | `Pt` | ✅ | `PhoneTest.listFiling`-এ পরীক্ষিত |
| সেভ-ত্রুটির বার (`retry`, `backup`) | `Cn` | ✅ | `PhoneTest.aFailedSaveIsShownAndRetried`-এ পরীক্ষিত |
| অন্য ট্যাবের কপি (`loadLatest`) | `followTab` | ➖ | অ্যান্ড্রয়েডে একটিই কপি |
| কম্পন | `Fl` | 🟢 | `Vibrator` API দিয়ে বানানো; বাস্তব ফোনে যাচাই বাকি |

## ২. হোম

| কাজ | ওয়েবে | অবস্থা | মন্তব্য |
|---|---|---|---|
| মাস্টহেড, ঘড়ি, তারিখ | `App.tsx` | 🟡 | বাংলা তারিখের ৫০০ ওজন বাগ (`Hero.kt:193`), ল্যান্ডস্কেপ মিডিয়া কুয়েরি ও `.mast` কাগজের টেক্সচার বাকি |
| নদীর লাইভ দৃশ্য, সোয়াইপ, তুলির কিনারা | `scene/*.ts`, `clock.css` | 🟢 | `RiverScene.kt`, `Hero.kt`: বানানো ও CI build সফল; ফোনে ও এমুলেটরে সূক্ষ্ম যাচাই বাকি; নিচের `.river-paper` ধাপ ২ |
| খাতার তাক, চারটি করে পাতা (`shelfStep`), মলাটের ছবি | `bookShelf`, `Ki`, `books.css` | 🟡 | তাক সচল; `.shelf:before`, হালকা মলাটের `soft-light` ও `--book-light` বাকি |
| খাতা খোলা (`openBook`) ও মলাট খোলার অ্যানিমেশন | `vr` | ✅ | এমুলেটরে পরীক্ষিত |
| নতুন খাতা (`bookForm`) | `Wc` | ✅ | এমুলেটরে পরীক্ষিত |
| সাম্প্রতিক ৪টি লেখা, সব দেখুন (`collection:all`), খালি হলে নতুন পাতা (`today`) | `Bc` | ✅ | এমুলেটরে পরীক্ষিত |
| সংগ্রহের সূচি (`collection`: stars, capsules, archive, trash) | `Bc` | 🟡 | কাজ করে; ৪২০dp-এর বেশি চওড়া পর্দায় ২ কলাম লেআউট বাকি |

## ৩. খাতা ও লেখার তালিকা

| কাজ | ওয়েবে | অবস্থা | মন্তব্য |
|---|---|---|---|
| সব লেখা, পিন করা, প্রিয়, আর্কাইভ, ট্র্যাশ, সময়ের খাম, ট্যাগ, তারিখ | `fr`, `inCollection` | ✅ | এমুলেটরে পরীক্ষিত |
| লিখতে বসুন (`new`), নতুন লেখার শিট, ৭টি ছাঁচ (`template`), ট্যাগের ছাঁচ | `lu`, `kr` | ✅ | এমুলেটরে পরীক্ষিত |
| ফোল্ডার: বাছা (`folder`), নতুন (`newFolder`), নাম বদল (`renameFolder`), মোছা (`deleteFolder`), মেনু (`folderMenu`) | `Pc`, `Zo` | ✅ | এমুলেটরে পরীক্ষিত |
| খাতার মেনু (`bookMenu`): আগে/পরে নেওয়া (`reorder`), সম্পাদনা, রপ্তানি (`bookExport`), খোঁজ (`bookSearch`), সংগ্রহ (`collectionMenu`), মোছা (`deleteBook`) | `$r` | ✅ | এমুলেটরে পরীক্ষিত |
| সাজানো (`sort`, `setSort`), দেখার ধরন তালিকা/ছক/সময়রেখা (`layout`, `setLayout`) | | ✅ | `PhoneTest.listFiling`-এ পরীক্ষিত |
| সারি সোয়াইপ (`quick`: pin, archive, trash, restore, erase) | `qo`, `syncSwipes` | ✅ | `PhoneTest.listFiling`-এ পরীক্ষিত |
| চেপে ধরে বা বোতামে বাছাই (`selectMode`, `selectAll`, `endSelect`, `multi`, `multiMove`, `multiDelete`, `batch`, `exportSelected`) | `selectionTools`, `eu` | ✅ | `PhoneTest.listFiling`-এ পরীক্ষিত |
| ট্র্যাশ: ফেরানো (`restoreOne`), চিরতরে মোছা (`eraseOne`), খালি করা (`clearTrash`), মেয়াদ | `au`, `we` | ✅ | `PhoneTest.listFiling`-এ পরীক্ষিত |
| অন্য খাতায় সরানো | `Uo` | ✅ | `PhoneTest.listFiling`-এ পরীক্ষিত |
| ট্যাগ (`tags`, `tagForm`, `tagList`, `deleteTag`, `addCats`), লেখার ট্যাগ ও রং (`addMetaTag`) | `_l`, `tu`, `Fi` | ✅ | `PhoneTest.tagsFiltersAndCapsules`-এ পরীক্ষিত |
| সময়ের খাম (`letter`), তারিখের আগে বন্ধ | `Wo`, `Bo` | ✅ | `PhoneTest.tagsFiltersAndCapsules`-এ পরীক্ষিত |
| লম্বা তালিকা ধাপে ধাপে (`loadRows`) | `_o` | ✅ | অ্যান্ড্রয়েডে `LazyColumn` ব্যবহৃত |

## ৪. সম্পাদক

| কাজ | ওয়েবে | অবস্থা | মন্তব্য |
|---|---|---|---|
| দীর্ঘ লেখায় পারফরম্যান্স ও স্থায়িত্ব (`aLongPageStaysQuick`) | `pageContent` | 🟡 | **ক্র্যাশ করে** (`Constraints` ২,৬২,১৪২ px সীমা); ধাপ ৩-এ ঠিক করা হবে |
| শিরোনাম, মূল লেখা, কৃতজ্ঞতা/সেরা মুহূর্ত/আবহাওয়া | `pageContent`, `ou` | ✅ | এমুলেটরে পরীক্ষিত |
| নিজে থেকে সেভ (২১০ ms), অবস্থা দেখানো, খালি পাতা না রাখা | `Ye`, `re`, `pa`, `to` | ✅ | `PhoneTest.blankPagesAreNotKept`-এ পরীক্ষিত |
| পেছানো/এগোনো (`format`: undo, redo) | `Go` | ✅ | `PhoneTest.everyToolChangesTheText`-এ পরীক্ষিত |
| অক্ষর: bold, italic, underline, strikeThrough, highlight, color, link (`unlink`), removeFormat | `an`, `Ko`, `ru` | 🟡 | সচল; গাঢ় থিমে স্টিকি নোটের ভেতর কালি/লিংকের রং `#271808` করা বাকি |
| অনুচ্ছেদ: paragraph, h1, h2, h3, quote, insertUnorderedList, insertOrderedList, todo, justifyLeft/Center/Right, indent, outdent | `an` | ✅ | `PhoneTest.everyToolChangesTheText`-এ পরীক্ষিত |
| সাজ: divider, washi, sticky, clip | `an` | ✅ | `PhoneTest.everyToolChangesTheText`-এ পরীক্ষিত |
| ছবি: গ্যালারি/ক্যামেরা (`photoChoose`), ছবির কথা, বড় করে দেখা (`zoom`), সরানো | `Fo`, `Tr` | ✅ | এমুলেটরে মক পিকার দিয়ে পরীক্ষিত; বাস্তব ফোনের ক্যামেরায় যাচাই বাকি |
| Enter ও Backspace-এর নিয়ম (তালিকা, টিক, উদ্ধৃতি, স্টিকি) | `keydown` | ✅ | `PhoneTest.enterAndBackspaceFollowTheWebRules`-এ পরীক্ষিত |
| সব সরঞ্জাম (`formats`) | `su` | ✅ | এমুলেটরে পরীক্ষিত |
| পাতার নকশা (`deco`, `decoTab/Cat/Add/Sel/Pos/Tone/Flip/Cover/Dup/Del/Clear/Auto`) | `Tt` | ✅ | `PhoneTest.photosMoodPromptArtAndModes`-এ পরীক্ষিত |
| মন কেমন (`mood`, `clearMood`) | `hu` | ✅ | এমুলেটরে পরীক্ষিত |
| প্রশ্ন বদল (`shuffle`), প্রশ্ন বসানো (`usePrompt`) | | ✅ | এমুলেটরে পরীক্ষিত |
| পড়া / লেখা / মনোযোগ (`mode`) | `Pi` | ✅ | এমুলেটরে পরীক্ষিত |
| পাতায় খুঁজুন (`findPage`) | `connectFind` | ✅ | এমুলেটরে পরীক্ষিত |
| আগের/পরের পাতা (`adjacent`), আঙুলে পাতা ওল্টানো | `pageLinks`, `beginTurn` | 🟡 | পাশের পাতায় টার্ন সচল; একক দীর্ঘ পাতায় স্ক্রোল-সোয়াইপ বাকি |
| আরও (`editMenu`, `noteAction`: star, deco, meta, move, pin, style, share, export, archive, trash) | `uu`, `Xo` | ✅ | এমুলেটরে পরীক্ষিত |
| ৭ ধরনের কাগজ, ১১টি হরফ, আকার, লাইনের ফাঁক | `ln`, `paper.css` | 🟡 | দাগ ও হরফ সচল; কাগজের কালির ছোপ (`ink.webp`) ও ভিন্টেজ ইনসেট ছায়া বাকি |

## ৫. খোঁজ, ডায়েরি, পরিসংখ্যান

| কাজ | ওয়েবে | অবস্থা | মন্তব্য |
|---|---|---|---|
| খোঁজ: শব্দ, "হুবহু বাক্য", বাংলা/ইংরেজি অঙ্ক এক, মিল দাগানো (`clearQuery`) | `searchTerms`, `pr` | ✅ | এমুলেটরে পরীক্ষিত |
| ফিল্টার ১৩টি (`filters`, `removeFilter`, `resetFilters`) | `hr` | ✅ | `PhoneTest.tagsFiltersAndCapsules`-এ পরীক্ষিত |
| ক্যালেন্ডার (`month`, `jumpMonth`, `day`, `diaryPage`, `today`) | `eo` | ✅ | `PhoneTest.diaryStatsAndSettings`-এ পরীক্ষিত |
| ডায়েরির পছন্দ (`diaryOptions`): খাতা, সপ্তাহের শুরু, মনে করানো | | ✅ | এমুলেটরে পরীক্ষিত |
| টানা দিন, ৭/৩০/১০০ দিনের অভিনন্দন, আজকের ভাবনা, মনের ওঠানামা, এই দিনে | `ua`, `Ra`, `Qn` | ✅ | এমুলেটরে পরীক্ষিত |
| পরিসংখ্যান: মোট, বছরের দিনপঞ্জি (`year`, `insightMonth`), ট্যাগ, মন, সময় (`insightFilter`) | `tc`, `Po`, `_n` | ✅ | এমুলেটরে পরীক্ষিত |

## ৬. সেটিংস

| কাজ | ওয়েবে | অবস্থা | মন্তব্য |
|---|---|---|---|
| ছয়টি অধ্যায় খোলা/বন্ধ (`settingsGroup`) | `xr` | ✅ | এমুলেটরে পরীক্ষিত |
| ভাষা, থিম | `lang`, `theme` | ✅ | এমুলেটরে পরীক্ষিত |
| ঘড়ি: zone, twentyFour, bengali, seconds, hijriDate, hijriAdjust, ডিফল্ট (`resetRiver`) | | ✅ | এমুলেটরে পরীক্ষিত |
| দৃশ্যের অ্যানিমেশন | `motion` | 🟡 | নামের ঢেউ মানে; নদীর দৃশ্য ধাপ ১-এ যুক্ত হবে |
| প্রকৃতির শব্দ | `sound`, `lib/ambience.ts` | ⬜ | ধাপ ৪-এ বানানো হবে (এখন টোস্ট দেখায়) |
| কম্পন, কম অ্যানিমেশন | `haptic`, `reduce` | ✅ | বানানো ও পরীক্ষিত |
| ট্র্যাশের মেয়াদ, স্বয়ংক্রিয় তালা | `retention`, `autoLock` | ✅ | বানানো ও পরীক্ষিত |
| পরিচিতি (`guideSlide`, `guideNext`) | `kl` | 🟡 | ১ম স্লাইডের `.tour-art` (`#dl-postcard`) ও সোয়াইপ বাকি |

## ৭. তালা, ব্যাকআপ, রপ্তানি

| কাজ | ওয়েবে | অবস্থা | মন্তব্য |
|---|---|---|---|
| অ্যাপের পিন ও পাসফ্রেজ (`security`, `changePin`, `removePin`), তালার স্ক্রিন, ভুল হলে অপেক্ষা | `sa`, `Rn`, `Tl`, `on` | ✅ | `PhoneTest.locks`-এ পরীক্ষিত |
| খাতার আলাদা তালা (`bookLocks`, `bookLock`, `changeBookPin`, `removeBookPin`, `relockBook`) | `saveBookLock`, `wl` | ✅ | `PhoneTest.locks`-এ পরীক্ষিত |
| নিষ্ক্রিয় থাকলে তালা, অ্যাপ সরালে আড়াল | `lockIfIdle`, `Yn` | 🟡 | `FLAG_SECURE` আছে; `onResume`-এ তাৎক্ষণিক `tick()` ও `#privacy` আড়াল পর্দা বাকি |
| ব্যাকআপ নেওয়া, এনক্রিপ্ট করা (`backup`) | `io` | ✅ | ইউনিট ও এমুলেটর টেস্টে পরীক্ষিত |
| ব্যাকআপ ফেরানো (`import`): মেশানো/বদলানো, আগেই গণনা | `Ve`, `ic`, `nc` | ✅ | `BackupTest` ও `PhoneTest.backupAndRestore`-এ পরীক্ষিত |
| পুরোনো ব্যাকআপের ব্যক্তিগত খাতা | `sealLegacyBooks` | 🟢 | বানানো আছে; অতিরিক্ত ইউনিট টেস্ট যোগ করা হবে |
| রপ্তানি (`downloadEntry`): md, txt, html, প্রিন্ট/PDF | `cc`, `va`, `Ul`, `xl`, `pu` | 🟡 | সচল; প্রিন্টে থ্রেড-নিরাপদ স্ন্যাপশট ও ইংরেজি ফন্ট/কোটেশন স্টাইল উন্নত করা বাকি |
| শেয়ার | `Bn` | 🟢 | সিস্টেম শেয়ার শিট ও ক্লিপবোর্ড ফলব্যাক বানানো আছে |

## ৮. ভিত্তি ও CI

| বিষয় | অবস্থা | মন্তব্য |
|---|---|---|
| ঘড়ি, তারিখ, হিজরি, আলো, ৭২টি টোকেন | ✅ | `DaylightTest` পাস |
| স্কিমা, এনক্রিপশন, ব্যাকআপ ফাইল পড়া-লেখা | ✅ | `BackupTest`, `LibraryTest`, `RichDocTest` পাস |
| প্রতিটি স্ক্রিনের নিচে `.river-paper` (`riverlight.svg`) | ⬜ | ধাপ ২-এ যুক্ত হবে |
| CI স্ক্রিনশট তুলনা (`tools/android/compare.sh`) | 🟡 | `.webp` রেফারেন্স না খোঁজার বাগ আছে; ঠিক করা হচ্ছে |
| স্থায়ী সাইনিং কী | 🟡 | রিপোতে রাখা নিষেধ; মালিককে GitHub Secrets বসাতে হবে (`android/SIGNING.md`) |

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

| অ্যাসেট | অ্যান্ড্রয়েডে | অবস্থা |
|---|---|---|
| ২০টি ফন্ট + Figtree (WOFF2) | TTF (`assets/fonts/`) | ✅ |
| 'Dinlipi Numerals' | আলাদা দুটি TTF | ✅ |
| ২৬টি AVIF (`scene/*`, `materials/*`) | lossless WebP | 🟡 `scene/*` ও `ink.webp` এখনো কোডে ব্যবহৃত হয়নি |
| `paints/*` (পাতার ১২২টি নকশা) | WebP (`assets/art/`) | ✅ |
| `marks/*` (খাতার ৬০টি চিহ্ন) | আলফা মাস্ক WebP (`assets/emblems/`) | ✅ |
| `riverlight.svg` | ক্যানভাস রেন্ডারার বাকি | ⬜ ধাপ ২ |
| `hero-edge.webp` (তুলির কিনারা) | `assets/scene/hero-edge.webp`-এ যুক্ত হবে | ⬜ ধাপ ১ |
| অ্যাপ আইকন | `ic_launcher.png` | ✅ |

## ১১. Reference স্ক্রিনশট

`reference/`: ১১৮টি WebP ছবি (৪১২×৯১৫ CSS px, ২x এবং ১৩টি `scene-*.webp` + `hero-edge.webp`), হেডলেস Chromium-এ তোলা। পূর্ণ তালিকা `reference/README.md`-এ।
