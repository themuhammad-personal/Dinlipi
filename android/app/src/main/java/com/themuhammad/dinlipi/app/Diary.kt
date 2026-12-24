package com.themuhammad.dinlipi.app

import android.content.Context
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.themuhammad.dinlipi.core.Clock
import com.themuhammad.dinlipi.core.ClockPrefs
import com.themuhammad.dinlipi.data.Book
import com.themuhammad.dinlipi.data.Crypto
import com.themuhammad.dinlipi.data.Folder
import com.themuhammad.dinlipi.data.Ids
import com.themuhammad.dinlipi.data.Library
import com.themuhammad.dinlipi.data.Note
import com.themuhammad.dinlipi.data.Prefs
import com.themuhammad.dinlipi.data.Schema
import com.themuhammad.dinlipi.data.Store
import com.themuhammad.dinlipi.data.Tag
import com.themuhammad.dinlipi.data.Text
import com.themuhammad.dinlipi.data.Vault
import com.themuhammad.dinlipi.data.Vaults
import com.themuhammad.dinlipi.generated.Generated
import java.io.File
import java.text.Collator
import java.util.Locale
import javax.crypto.SecretKey
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject

/** One visited screen (`F` in engine.js). It keeps its own scroll position for the way back. */
@Stable
class Page(
    val page: String, val kind: String = "", val id: String = "", folder: String = "", val date: String = "", val tag: String = "",
    val scopeBook: String = "", month: String = "", val fromStats: Boolean = false, val fromBook: Boolean = false,
    val previousSearch: Pair<String, Filters>? = null,
) {
    var folder by mutableStateOf(folder)
    var month by mutableStateOf(month)
    var cursorDay by mutableStateOf("")
    var year by mutableIntStateOf(0)
    var group by mutableStateOf("")
    val list = LazyListState()
    val scroll = ScrollState(0)
    val heat = ScrollState(-1)
}

/** Search filters (`qe`). Empty means off. */
data class Filters(
    val book: String = "", val folder: String = "", val tag: String = "", val from: String = "", val to: String = "", val mood: String = "",
    val period: String = "", val photo: Boolean = false, val check: Boolean = false, val daily: Boolean = false, val unfinished: Boolean = false,
    val pin: Boolean = false, val star: Boolean = false, val archive: Boolean = false,
)

class Toast(val text: String, val undo: (() -> Unit)?)

/**
 * The whole application state: a port of the closure of `startDiary` in engine.js.
 * Screens read it, every button calls one of its functions. All changes happen on the
 * main thread; files and encryption run in the background.
 */
@Stable
class Diary(private val context: Context, val scope: CoroutineScope, private val clock: () -> Long = System::currentTimeMillis) {
    private val store = Store(File(context.filesDir, "library"))
    val marks = context.getSharedPreferences("dinlipi", Context.MODE_PRIVATE)!!
    val resolver: android.content.ContentResolver get() = context.contentResolver
    var platform: Platform? = null
    /** Counts finished backups, so that the storage summary is read again. */
    var backups by mutableIntStateOf(0)

    var library by mutableStateOf<Library?>(null); private set
    var prefs by mutableStateOf(Prefs()); private set
    var ready by mutableStateOf(false); private set
    var broken by mutableStateOf(false); private set
    /** The screen is closed: with an app PIN, or only hidden (`Rt`). */
    var locked by mutableStateOf(false); private set
    var lock by mutableStateOf<JsonObject?>(null); private set
    private var key: SecretKey? = null
    @Volatile private var head: Store.Head? = null

    var page by mutableStateOf(Page("home")); private set
    val trail = mutableStateListOf<Page>()
    var shelf by mutableIntStateOf(0)
    /** `Sa`: which framing of the live river is shown on the home page (0 to 2). */
    var heroSlide by mutableIntStateOf(0)
    var menu by mutableStateOf(false); private set
    var selection by mutableStateOf<Set<String>?>(null); private set
    var revealed by mutableStateOf("")
    var editor by mutableStateOf<Session?>(null); private set
    val sheets = mutableStateListOf<Sheet>()
    var toast by mutableStateOf<Toast?>(null); private set
    var query by mutableStateOf("")
    var filters by mutableStateOf(Filters())
    var saveError by mutableStateOf(""); private set
    var saving by mutableStateOf(false); private set
    var busy by mutableStateOf(false)
    var celebrate by mutableIntStateOf(0); private set
    var guide by mutableIntStateOf(0)
    /** Changes whenever the calendar day does, so that "today" is drawn again. */
    var today by mutableStateOf(day()); private set
    var savedRevision by mutableStateOf(""); private set

    val en: Boolean get() = prefs.en
    fun u(bn: String, english: String) = if (prefs.en) english else bn
    fun q(n: Any): String = if (prefs.en) n.toString() else Clock.numbers(n)
    fun lib(): Library = library!!
    fun day(at: Long = clock()): String = Clock.currentDay(prefs.zone, at)
    fun now(): Long = clock()
    val clockPrefs: ClockPrefs get() = prefs.let { ClockPrefs(it.zone, it.twentyFour, it.seconds, it.bengali, it.hijriDate, it.hijriAdjust, it.motion, it.sound, it.reduce, it.lang, it.theme) }

    // ---- text ----
    fun long(iso: String, kind: String = "full") = Text.long(iso, kind, en)
    fun short(iso: String, year: Boolean = true) = Text.short(iso, en, year)
    fun time(at: Long): String = Clock.dateAt(at, prefs.zone).let { Text.wallTime(it.hours, it.minutes, prefs) }
    fun relative(iso: String): String = when (iso) {
        today -> u("আজ", "Today")
        Text.plus(today, -1) -> u("গতকাল", "Yesterday")
        else -> short(iso, iso.take(4) != today.take(4))
    }
    fun noteDay(note: Note): String = note.day.ifEmpty { day(note.created) }
    fun title(note: Note): String = note.title.trim().ifEmpty { if (note.day.isNotEmpty()) short(note.day) else u("শিরোনামহীন", "Untitled") }
    fun entries(n: Int): String = q(n) + u("টি লেখা", if (n == 1) " entry" else " entries")
    fun mood(level: Int): String = if (en) listOf("Mood", "Sad", "Uneasy", "Okay", "Good", "Happy")[level] else listOf("মনের অবস্থা", "মন খারাপ", "অস্থির", "মোটামুটি", "ভালো", "দারুণ")[level]
    fun face(note: Note): Generated.Face? {
        if (note.mood == 0) return null
        val own = Generated.MOODS.firstOrNull { it.id == note.face && it.level == note.mood }
        return own ?: Generated.MOODS.first { it.id == listOf("", "sad", "anxious", "neutral", "happy", "joyful")[note.mood] }
    }
    fun moodName(note: Note): String = face(note)?.let { u(it.bn, it.en) } ?: mood(note.mood)
    fun prompt(index: Int): String = (if (en) Generated.PROMPTS_EN else Generated.PROMPTS_BN).let { it.getOrNull(index) ?: it[0] }
    fun promptOf(day: String): Int = Math.floorMod(java.time.LocalDate.parse(day).toEpochDay(), Generated.PROMPTS.toLong()).toInt()
    fun savedLabel(note: Note): String = u("সেভ হয়েছে: ", "Saved: ") + short(day(note.updated)) + " · " + time(note.updated)
    fun counts(note: Note): List<String> {
        val words = note.words
        val chars = Text.letters(note.allText)
        return listOf(
            q(words) + u(" শব্দ", if (words == 1) " word" else " words"), q(chars) + u(" অক্ষর", if (chars == 1) " char" else " chars"),
            q(max(1, (words + 199) / 200)) + u(" মিনিট", " min"),
        )
    }

    // ---- haptics and messages ----
    private val vibrator by lazy { context.getSystemService(Vibrator::class.java) }
    fun buzz(ms: Long = 8) {
        if (prefs.haptic) try { vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE)) } catch (_: RuntimeException) { /* No vibrator. */ }
    }

    private var toastJob: Job? = null
    fun say(text: String, ms: Long = 2350, undo: (() -> Unit)? = null) {
        toastJob?.cancel()
        toast = Toast(text, undo)
        toastJob = scope.launch { delay(ms); toast = null }
    }
    fun undo() { val action = toast?.undo; toast = null; action?.invoke() }

    // ---- opening and saving ----
    fun boot() {
        scope.launch {
            try {
                val saved = withContext(Dispatchers.IO) { store.load() }
                head = saved
                if (saved?.lock != null) {
                    lock = saved.lock
                    locked = true
                    prefs = Prefs(lang = if (saved.lang == "en") "en" else "bn", theme = saved.theme.takeIf { it in Schema.THEMES } ?: "time")
                } else {
                    val opened = withContext(Dispatchers.IO) { if (saved == null) Library.from(Schema.normalize(Schema.starter())) else store.read(saved, null) }
                    adopt(opened)
                    if (expire() || saved == null) save()
                }
                savedRevision = saved?.rev ?: ""
            } catch (_: Exception) { broken = true }
            ready = true
            today = day()
            touch()
        }
    }

    private fun adopt(next: Library) { library = next; prefs = next.prefs }

    /** Shows a library without reading or writing files. For screenshot tests. */
    fun preview(next: Library) { adopt(next); today = day(); ready = true }

    /** Changes the library and saves it. */
    fun change(save: Boolean = true, edit: (Library) -> Library) {
        val next = edit(library ?: return)
        adopt(next)
        if (save) save()
    }
    fun setPrefs(edit: (Prefs) -> Prefs) = change { it.copy(prefs = edit(it.prefs)) }

    private val bookKeys = HashMap<String, SecretKey>()
    var opened by mutableStateOf<Set<String>>(emptySet()); private set
    @Volatile private var writes = 0
    private var writing: Deferred<Boolean>? = null

    /** `Wt`: writes the current library in the background. Later saves replace waiting ones. */
    fun save(): Deferred<Boolean> = write(lib(), HashMap(bookKeys), key, lock, false)

    private fun write(library: Library, keys: Map<String, SecretKey>, key: SecretKey?, lock: JsonObject?, force: Boolean): Deferred<Boolean> {
        val serial = ++writes
        val before = writing
        saving = true
        val job = scope.async(Dispatchers.IO) {
            before?.join()
            if (!force && serial != writes) return@async true
            try {
                val next = store.write(Vaults.closed(library, keys), key, lock, head)
                // Snapshot state may be written from any thread; onStop waits for this job on the main one.
                head = next
                savedRevision = next.rev
                saveError = ""
                true
            } catch (_: Exception) {
                val full = context.filesDir.usableSpace < 2_000_000
                if (serial == writes) saveError = if (full) "quota" else "storage"
                false
            }
        }
        writing = job
        scope.launch { job.join(); if (writing === job) { writing = null; saving = false; dropClosed(); editor?.refresh() } }
        return job
    }

    /** Commits the open page and waits for the file, when the app leaves the screen. */
    suspend fun settle() { editor?.commit(); writing?.join() }

    fun retry() { editor?.commit(); save() }
    fun usage(): Pair<Long, Long> = store.usage()

    /** `we`: deletes trash older than the retention time. */
    private fun expire(): Boolean {
        val current = library ?: return false
        if (current.prefs.retention == 0) return false
        val limit = clock() - current.prefs.retention * Clock.DAY
        val kept = current.notes.filter { it.trash == 0L || it.trash > limit }
        if (kept.size == current.notes.size) return false
        adopt(current.copy(notes = kept).pruned())
        return true
    }

    // ---- which entries can be seen ----
    fun open(book: String): Boolean = library?.book(book)?.let { !it.isPrivate || it.id in opened } ?: true
    /** The capsule date has come and the notebook is open. */
    fun readable(note: Note): Boolean = open(note.book) && (note.capsule.isEmpty() || note.capsule <= today)
    fun active(note: Note): Boolean = note.trash == 0L && !note.archived && readable(note)
    fun homeBook(): Book = lib().book(prefs.book) ?: lib().books[0]
    fun scopeBook(at: Page = page): String = if (at.kind == "book") at.id else at.scopeBook

    fun collections(): List<Triple<String, String, String>> = listOf(
        Triple("all", "book", u("সব লেখা", "All entries")), Triple("pinned", "pin", u("পিন করা লেখা", "Pinned")),
        Triple("stars", "star", u("প্রিয় লেখা", "Favorites")), Triple("archive", "archive", u("আর্কাইভ", "Archive")),
        Triple("trash", "trash", u("মুছে ফেলা লেখা", "Trash")), Triple("capsules", "mail", u("সময়ের খাম", "Time capsules")),
    )

    fun inCollection(note: Note, kind: String, at: Page? = null): Boolean {
        if (at != null && at.scopeBook.isNotEmpty() && note.book != at.scopeBook) return false
        return when (kind) {
            "trash" -> note.trash != 0L && open(note.book)
            "capsules" -> note.trash == 0L && note.capsule.isNotEmpty() && open(note.book)
            "archive" -> note.trash == 0L && note.archived && readable(note)
            else -> active(note) && when (kind) {
                "book" -> note.book == at!!.id && (at.folder.isEmpty() || at.folder == note.folder)
                "date" -> noteDay(note) == at!!.date
                "tag" -> at!!.tag in note.tags
                "pinned" -> note.pin
                "stars" -> note.star
                else -> true
            }
        }
    }
    fun countIn(kind: String, scope: String = ""): String = q(lib().notes.count { (scope.isEmpty() || it.book == scope) && inCollection(it, kind) })

    fun dayPart(note: Note): Int = Clock.dateAt(note.created, prefs.zone).hours.let { if (it < 5 || it >= 18) 3 else if (it < 12) 0 else if (it < 15) 1 else 2 }
    fun dayParts(): List<String> = if (en) listOf("Morning", "Noon", "Afternoon", "Night") else listOf("ভোর ও সকাল", "দুপুর", "বিকেল", "সন্ধ্যা ও রাত")

    fun shown(note: Note): String = listOf(note.allText, note.feeling, note.tags.mapNotNull { lib().tag(it) }.joinToString(" ") { "#" + it.name }).filter { it.isNotEmpty() }.joinToString(" ")

    fun matches(note: Note, terms: List<String>): Boolean {
        val c = filters
        val on = noteDay(note)
        if (note.trash != 0L || (note.archived && !c.archive) || !readable(note) || (c.book.isNotEmpty() && c.book != note.book) ||
            (c.folder.isNotEmpty() && c.folder != note.folder) || (c.tag.isNotEmpty() && c.tag !in note.tags) || (c.mood.isNotEmpty() && note.mood != c.mood.toInt()) ||
            (c.period.isNotEmpty() && dayPart(note) != c.period.toInt()) || (c.daily && note.day.isEmpty()) || (c.unfinished && !note.html.contains("data-tick=\"0\"")) ||
            (c.from.isNotEmpty() && on < c.from) || (c.to.isNotEmpty() && on > c.to) || (c.pin && !note.pin) || (c.star && !note.star) ||
            (c.photo && !note.html.contains("data-photo=")) || (c.check && !note.hasTicks)) return false
        if (terms.isEmpty()) return true
        val book = lib().book(note.book)
        val text = Text.ascii(Text.fold(listOf(title(note), shown(note), book?.name ?: "", book?.folders?.firstOrNull { it.id == note.folder }?.name ?: "", on, long(on)).joinToString(" ")))
        return terms.all { it in text }
    }

    fun ordered(notes: List<Note>): List<Note> = if (prefs.layout == "timeline") notes.sortedWith(compareByDescending<Note> { noteDay(it) }.thenByDescending { it.updated }) else {
        val pinned = compareByDescending<Note> { it.pin }
        when (prefs.sort) {
            "title" -> { val collator = Collator.getInstance(Locale.forLanguageTag(prefs.lang)); notes.sortedWith(pinned.then { a, b -> collator.compare(title(a), title(b)) }) }
            "created" -> notes.sortedWith(pinned.thenByDescending { it.created })
            else -> notes.sortedWith(pinned.thenByDescending { it.updated })
        }
    }

    /** `mr`: the entries of the current screen, in order. */
    fun rows(at: Page = page): List<Note> = when (at.page) {
        "home" -> lib().notes.filter(::active).sortedByDescending { it.updated }.take(4)
        "search" -> Text.terms(query).let { terms -> ordered(lib().notes.filter { matches(it, terms) }) }
        "diary" -> memories()
        else -> ordered(lib().notes.filter { inCollection(it, at.kind, at) })
    }
    fun memories(): List<Note> = lib().notes.filter { active(it) && noteDay(it).let { d -> d < today && d.drop(5) == today.drop(5) } }.sortedByDescending { noteDay(it) }.take(5)

    fun streak(): Pair<Int, Int> {
        val days = lib().notes.filter(::active).map(::noteDay).filter { it <= today }.toSortedSet()
        var last = ""
        var run = 0
        var longest = 0
        for (d in days) { run = if (last.isNotEmpty() && Text.plus(last, 1) == d) run + 1 else 1; longest = max(longest, run); last = d }
        return (if (last == today || last == Text.plus(today, -1)) run else 0) to longest
    }

    // ---- navigation ----
    val rootPage: Boolean get() = editor == null && selection == null && !page.fromStats && !page.fromBook && page.page in listOf("home", "diary", "search", "stats", "settings")

    fun go(next: Page, push: Boolean = true) {
        if (locked) return
        menu = false
        closeEditor()
        if (push) trail += page else trail.clear()
        selection = null
        revealed = ""
        show(next)
    }

    private fun show(next: Page) {
        page = next
        sheets.clear()
        if (next.page == "home" || next.page == "settings") relock()
    }

    fun nav(target: String) {
        if (target == page.page && editor == null) { menu = false; return }
        if (target == "settings") guide = 0
        go(Page(target), push = target != "home")
    }
    fun openMenu() { if (rootPage) menu = true }
    fun closeMenu() { menu = false }
    fun collection(kind: String) {
        val next = Page("collection", kind = kind, scopeBook = scopeBook())
        if (page.page == "collection" && page.scopeBook.isNotEmpty()) { selection = null; show(next) } else go(next)
    }
    fun searchFrom(next: Filters, fromStats: Boolean = false, fromBook: Boolean = false) {
        val previous = query to filters
        go(Page("search", fromStats = fromStats, fromBook = fromBook, previousSearch = previous))
        query = ""
        filters = next
    }

    val canGoBack: Boolean get() = !locked && (sheets.isNotEmpty() || menu || selection != null || revealed.isNotEmpty() || editor != null || page.page != "home" || trail.isNotEmpty())

    /** `bkBack`: one visible level at a time. */
    fun back() {
        if (busy || locked) return
        val session = editor
        when {
            sheets.isNotEmpty() -> dismiss()
            menu -> menu = false
            selection != null -> selection = null
            revealed.isNotEmpty() -> revealed = ""
            session != null && session.findOpen -> session.closeFind()
            session != null && session.mode == "focus" -> session.switchTo("edit")
            session != null && session.returnMode.isNotEmpty() -> session.switchTo(session.returnMode)
            page.page == "settings" && page.group.isNotEmpty() && session == null -> page.group = ""
            session != null -> { closeEditor(); if (page.page == "home" || page.page == "settings") relock() }
            else -> {
                page.previousSearch?.let { (q, f) -> query = q; filters = f }
                val book = if (page.kind == "book") page.id else ""
                show(trail.removeLastOrNull() ?: Page("home"))
                if (book.isNotEmpty() && page.page == "home") reveal(book)
            }
        }
    }
    private fun reveal(book: String) { shelf = max(0, lib().books.indexOfFirst { it.id == book }) / 4 }

    // ---- sheets ----
    fun sheet(sheet: Sheet) { toast?.undo?.let { toast = null }; editor?.commit(); sheets += sheet }
    fun dismiss() { if (!busy) sheets.removeLastOrNull()?.onClose?.invoke() }
    fun closeSheets() { sheets.clear() }

    // ---- entries ----
    fun newNote(book: String, day: String = "", folder: String = "", tags: List<String> = emptyList(), html: String = "", title: String = "", prompt: Int = -1, capsule: String = "") =
        Note(Ids.next(), book, folder, title, html, clock(), clock(), day, tags = tags, prompt = prompt, capsule = capsule)

    fun put(note: Note, save: Boolean = true) = change(save) { l -> if (l.note(note.id) == null) l.copy(notes = listOf(note) + l.notes) else l.copy(notes = l.notes.map { if (it.id == note.id) note else it }) }

    fun openNote(id: String) {
        val note = lib().note(id) ?: return
        if (selection != null) { toggle(id); return }
        if (note.trash != 0L) { trashedSheet(note); return }
        withBook(note.book) {
            val fresh = lib().note(id) ?: return@withBook
            if (fresh.capsule.isNotEmpty() && fresh.capsule > today) capsuleSheet(fresh) else edit(fresh, "read")
        }
    }

    /** `vi`: opens a page for reading or writing. [turn] keeps the order of an open book. */
    fun edit(note: Note, mode: String, saveNow: Boolean = false, turn: Session? = null, direction: Int = 1) {
        if (!open(note.book) || locked) return
        menu = false
        val before = editor
        before?.finish()
        sheets.clear()
        selection = null
        revealed = ""
        val fresh = lib().note(note.id) == null
        val session = Session(this, note, mode, fresh, if (mode == "read" && page.page == "search" && turn == null) query else "")
        session.direction = direction
        if (turn != null) { session.order = turn.order; session.returnMode = turn.returnMode }
        editor = session
        if (fresh && saveNow) session.keep()
        session.refresh()
    }

    fun closeEditor() {
        val session = editor ?: return
        session.finish()
        editor = null
        val current = lib()
        val pruned = current.pruned()
        if (pruned !== current) change { pruned }
        if (lib().note(session.note.id) != null) praise()
    }

    /** `Qn`: congratulates once for 7, 30 and 100 days in a row. */
    private fun praise() {
        val days = streak().first
        if (days !in listOf(7, 30, 100) || days <= prefs.milestone) return
        setPrefs { it.copy(milestone = days) }
        buzz(60)
        say(q(days) + u(" দিন টানা লিখেছেন! অভিনন্দন!", " days of writing! Congratulations!"), 3800)
        if (!prefs.reduce) { celebrate++; scope.launch { delay(2350); celebrate = 0 } }
    }

    fun startEntry(day: String = today, template: String = "blank", book: String = "", folder: String = "") {
        if (!Text.valid(day)) return
        val target = lib().book(book) ?: lib().book(scopeBook()) ?: homeBook()
        val inside = if (book.isEmpty() && target.id == page.id) page.folder else folder
        val tags = if (page.kind == "tag" && lib().tag(page.tag) != null) listOf(page.tag) else emptyList()
        val html = if (template == "tag") Templates.lines(lib().tag(page.tag)?.template ?: "") else Templates.html(template, en)
        withBook(target.id) { edit(newNote(target.id, day, inside, tags, html, prompt = promptOf(day)), "edit", saveNow = template != "blank") }
    }

    // ---- selection and filing ----
    fun beginSelection(id: String = "") { if (rows().isNotEmpty()) { revealed = ""; selection = if (id.isEmpty()) emptySet() else setOf(id) } }
    fun endSelection() { selection = null }
    fun toggle(id: String) { val now = selection ?: return beginSelection(id); selection = if (id in now) now - id else now + id }
    fun selectAll() { selection = rows().map { it.id }.toSet() }

    /** `xa`: pin, star, archive, trash, restore or erase. */
    fun file(action: String, ids: Collection<String>) {
        editor?.commit()
        val open = editor?.note
        val chosen = ids.mapNotNull { id -> lib().note(id) ?: open?.takeIf { it.id == id } }
        if (chosen.isEmpty()) return
        if (action == "move") { moveSheet(ids.toList()); return }
        if (action == "erase") {
            confirm(u("চিরতরে মুছবেন?", "Delete forever?"), entries(chosen.size) + u(" আর ফেরানো যাবে না।", " cannot be restored."), u("চিরতরে মুছুন", "Delete forever")) {
                val gone = ids.toSet()
                change { l -> l.copy(notes = l.notes.filter { it.id !in gone }).pruned() }
                leaveAfter(action)
                say(u("চিরতরে মোছা হয়েছে", "Permanently deleted"))
            }
            return
        }
        fun flag(note: Note) = when (action) { "pin" -> note.pin; "star" -> note.star; else -> note.archived }
        val set = !chosen.all(::flag)
        val stamp = clock()
        val prior = chosen.associate { it.id to (it.trash to it.archived) }
        val changed = chosen.map { note ->
            when (action) {
                "trash" -> note.copy(trash = stamp)
                "restore" -> note.copy(trash = 0, archived = false)
                "pin" -> note.copy(pin = set)
                "star" -> note.copy(star = set)
                else -> note.copy(archived = set)
            }
        }.associateBy { it.id }
        change { l -> l.copy(notes = changed.values.filter { l.note(it.id) == null } + l.notes.map { changed[it.id] ?: it }) }
        editor?.let { session -> changed[session.note.id]?.let { session.note = it } }
        leaveAfter(action)
        val text = when (action) {
            "trash" -> u("ট্র্যাশে রাখা হয়েছে", "Moved to trash")
            "restore" -> u("ফিরিয়ে আনা হয়েছে", "Restored")
            "archive" -> if (set) u("আর্কাইভে রাখা হয়েছে", "Archived") else u("খাতায় ফেরানো হয়েছে", "Unarchived")
            else -> return
        }
        if (action == "restore") { say(text); return }
        // Undo changes only the filing flags, never the entry text.
        say(text, 6600) {
            change { l -> l.copy(notes = l.notes.map { n -> prior[n.id]?.let { (trash, archived) -> n.copy(trash = trash, archived = archived) } ?: n }) }
            say(u("আগের অবস্থায় ফিরেছে", "Change undone"))
        }
    }
    private fun leaveAfter(action: String) {
        sheets.clear()
        revealed = ""
        if (editor != null && action in listOf("archive", "trash", "erase")) { editor?.forget(); closeEditor() } else selection = null
    }

    // ---- books, folders, tags ----
    fun reorder(id: String, by: Int, folder: Boolean) = change { l ->
        fun <T> swap(list: List<T>, at: Int): List<T> { val to = at + by; if (at < 0 || to !in list.indices) return list; return list.toMutableList().apply { add(to, removeAt(at)) } }
        if (folder) l.copy(books = l.books.map { b -> if (b.id == page.id) b.copy(folders = swap(b.folders, b.folders.indexOfFirst { it.id == id })) else b })
        else l.copy(books = swap(l.books, l.books.indexOfFirst { it.id == id }))
    }
    fun putBook(book: Book) {
        val fresh = lib().book(book.id) == null
        change { l -> if (fresh) l.copy(books = l.books + book) else l.copy(books = l.books.map { if (it.id == book.id) book else it }) }
        if (fresh) reveal(book.id)
    }
    fun deleteBook(id: String) {
        change { l -> val left = l.books.filter { it.id != id }; l.copy(books = left, prefs = if (l.prefs.book == id) l.prefs.copy(book = left[0].id) else l.prefs) }
        shelf = 0
        go(Page("home"), push = false)
    }
    fun setFolders(book: String, edit: (List<Folder>) -> List<Folder>) = change { l -> l.copy(books = l.books.map { if (it.id == book) it.copy(folders = edit(it.folders)) else it }) }
    fun deleteFolder(book: String, folder: String) {
        change { l -> l.copy(books = l.books.map { b -> if (b.id == book) b.copy(folders = b.folders.filter { it.id != folder }) else b }, notes = l.notes.map { if (it.folder == folder) it.copy(folder = "") else it }) }
        page.folder = ""
    }
    fun putTag(tag: Tag) = change { l -> if (l.tag(tag.id) == null) l.copy(tags = l.tags + tag) else l.copy(tags = l.tags.map { if (it.id == tag.id) tag else it }) }
    fun deleteTag(id: String) = change { l -> l.copy(tags = l.tags.filter { it.id != id }, notes = l.notes.map { if (id in it.tags) it.copy(tags = it.tags - id) else it }) }

    // ---- locks ----
    private var failures = 0
    private var waitUntil = 0L
    private var lastTouch = 0L
    fun touch() { lastTouch = SystemClock.elapsedRealtime() }

    /** The secret behind the PIN fields (`lc`). */
    fun secret(pin: String, phrase: String) = Text.ascii(pin) + "\u0000" + phrase
    fun refusal(): String = if (waitUntil > clock()) u("একটু অপেক্ষা করুন: ", "Wait ") + q((waitUntil - clock() + 999) / 1000) + u(" সেকেন্ড", " seconds")
        else u("পিন বা পাসফ্রেজ মেলেনি।", "Incorrect PIN or passphrase.")
    private fun failed() { failures++; if (failures >= 4) waitUntil = clock() + min(30_000L, 1000L shl min(5, failures - 4)) }
    private val waiting: Boolean get() = clock() < waitUntil

    /** Runs [action] once notebook [id] is open, asking for its PIN when needed (`wl`). */
    fun withBook(id: String, action: () -> Unit) {
        val book = library?.book(id) ?: return
        if (open(id)) { action(); return }
        unlockBookSheet(book) { action() }
    }

    /** Checks a notebook PIN and opens the notebook. */
    suspend fun unlockBook(id: String, secret: String): Boolean {
        val book = lib().book(id) ?: return false
        if (waiting) return false
        if (bookKeys.containsKey(id)) {
            val policy = book.vault!!.policy
            val same = withContext(Dispatchers.Default) { Crypto.derive(secret, policy).encoded.contentEquals(bookKeys.getValue(id).encoded) }
            if (!same) { failed(); return false }
        } else {
            val (bookKey, contents) = withContext(Dispatchers.Default) { Vaults.open(book, secret) } ?: run { failed(); return false }
            val next = withContext(Dispatchers.Default) { Vaults.withNotebook(lib(), book, contents) }
            bookKeys[id] = bookKey
            adopt(next)
        }
        failures = 0
        opened = opened + id
        touch()
        if (expire()) save()
        return true
    }

    /** Checks the app PIN without opening anything. */
    suspend fun check(secret: String): SecretKey? {
        val policy = lock ?: return null
        val current = head ?: return null
        if (waiting) return null
        return withContext(Dispatchers.Default) {
            try {
                val candidate = Crypto.derive(secret, policy)
                val known = key
                if (known != null) candidate.takeIf { it.encoded.contentEquals(known.encoded) } else { store.load()!!.let { store.read(it, candidate) }; candidate }
            } catch (_: Exception) { null }
        }.also { if (it == null) failed() else failures = 0; head = current }
    }

    suspend fun unlock(secret: String): String {
        if (lock == null) { locked = false; touch(); return "" }
        val candidate = check(secret) ?: return refusal()
        return try {
            val opened = withContext(Dispatchers.IO) { store.read(store.load()!!, candidate) }
            key = candidate
            adopt(opened)
            locked = false
            touch()
            today = day()
            if (expire()) save()
            ""
        } catch (_: Exception) { u("তথ্য খোলা যায়নি। মূল কপি অক্ষত আছে।", "Unable to open the data. Original is untouched.") }
    }

    /** `ya`: hides everything; with an app PIN the entries leave the memory too. */
    fun panic() {
        if (locked || library == null) return
        closeEditor()
        menu = false
        sheets.clear()
        trail.clear()
        heroSlide = 0
        page = Page("home")
        query = ""
        filters = Filters()
        selection = null
        relock()
        locked = true
        if (lock != null) scope.launch {
            writing?.join()
            if (locked && saveError.isEmpty()) { library = null; key = null; bookKeys.clear() }
        }
    }

    private fun relock() {
        if (opened.isEmpty()) return
        opened = emptySet()
        query = ""
        filters = Filters()
        dropClosed()
    }

    /** Forgets the contents of notebooks that were closed, once they are safely written. */
    private fun dropClosed() {
        if (writing != null || saveError.isNotEmpty()) return
        val current = library ?: return
        val closing = bookKeys.keys.filter { it !in opened }
        if (closing.isEmpty()) return
        val sealed = Vaults.closed(current, closing.associateWith { bookKeys.getValue(it) })
        closing.forEach { bookKeys.remove(it) }
        adopt(sealed)
    }

    /** Sets, changes or removes the app PIN by writing everything again with the new key. */
    suspend fun setLock(secret: String?, extra: Boolean): Boolean {
        busy = true
        try {
            val policy = if (secret == null) null else Crypto.policy(extra)
            val next = if (policy == null) null else withContext(Dispatchers.Default) { Crypto.derive(secret!!, policy) }
            if (!write(lib(), HashMap(bookKeys), next, policy, true).await()) return false
            key = next
            lock = policy
            touch()
            return true
        } finally { busy = false }
    }

    /** Sets, changes or removes a notebook's own PIN. The notebook must be open or new. */
    suspend fun setBookLock(book: Book, secret: String?, extra: Boolean): Boolean {
        busy = true
        try {
            val keys = HashMap(bookKeys)
            val vault = if (secret == null) null else Vault(Crypto.policy(extra), null)
            val draft = book.copy(isPrivate = secret != null, vault = vault, folders = lib().book(book.id)?.folders ?: book.folders)
            if (vault == null) keys.remove(book.id) else keys[book.id] = withContext(Dispatchers.Default) { Crypto.derive(secret!!, vault.policy) }
            val books = if (lib().book(book.id) == null) lib().books + draft else lib().books.map { if (it.id == book.id) draft else it }
            val next = lib().copy(books = books)
            val closed = withContext(Dispatchers.Default) { Vaults.closed(next, keys) }
            if (!write(closed, emptyMap(), key, lock, true).await()) return false
            closeEditor()
            bookKeys.clear()
            opened = emptySet()
            adopt(closed)
            touch()
            reveal(book.id)
            if (page.id == book.id && secret != null) go(Page("home"), push = false)
            return true
        } finally { busy = false }
    }

    // ---- backup ----
    /** What a backup holds: sealed notebooks stay sealed even in a plain file. */
    suspend fun exportable(): Library { settle(); return withContext(Dispatchers.Default) { Vaults.closed(lib(), HashMap(bookKeys)) } }

    suspend fun restore(next: Library): Boolean {
        busy = true
        try {
            if (!write(next, emptyMap(), key, lock, true).await()) return false
            closeEditor()
            bookKeys.clear()
            opened = emptySet()
            query = ""
            filters = Filters()
            trail.clear()
            sheets.clear()
            shelf = 0
            page = Page("home")
            adopt(next)
            return true
        } finally { busy = false }
    }

    // ---- time ----
    private var reminded = ""
    /** `rn`, every few seconds while the app is visible: idle lock, reminder, new day. */
    fun tick() {
        if (locked || library == null) return
        if ((lock != null || opened.isNotEmpty()) && SystemClock.elapsedRealtime() - lastTouch >= prefs.autoLock * 60_000L) {
            if (lock != null) panic() else { closeEditor(); trail.clear(); sheets.clear(); show(Page("home")) }
            return
        }
        val wall = Clock.dateAt(clock(), prefs.zone)
        if (prefs.reminder && editor == null && sheets.isEmpty() && reminded != today && "${Clock.pad(wall.hours)}:${Clock.pad(wall.minutes)}" == prefs.at &&
            lib().notes.none { it.book == prefs.book && noteDay(it) == today && active(it) }) {
            reminded = today
            say(u("আজকের কথা লিখে রাখবেন?", "A little time for today’s page?"), 4200)
        }
        val now = day()
        if (now != today) { today = now; if (expire()) save() }
    }
}
