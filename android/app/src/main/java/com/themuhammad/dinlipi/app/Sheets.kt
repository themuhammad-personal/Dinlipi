package com.themuhammad.dinlipi.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.themuhammad.dinlipi.data.*
import com.themuhammad.dinlipi.generated.Generated
import com.themuhammad.dinlipi.ui.*
import com.themuhammad.dinlipi.ui.kit.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Every dialog of engine.js except the editor's own (see EditorSheets.kt). Form values live
// outside the content, so they survive while a picker is open on top.

fun Diary.confirm(title: String, text: String, button: String = u("নিশ্চিত করুন", "Confirm"), action: suspend () -> Unit) =
    sheet(Sheet(title, submit = button, onSubmit = { action(); true }) { Notice(text) })

/** A `select` inside a form. */
@Composable
fun Diary.Select(act: String, label: String, value: String, options: List<Option>, modifier: Modifier = Modifier, onPick: (String) -> Unit) =
    PickField(act, label, options.firstOrNull { it.value == value }?.label ?: "", modifier = modifier) { pick(label, options, value, onPick) }

@Composable
private fun Pair2(a: @Composable (Modifier) -> Unit, b: @Composable (Modifier) -> Unit) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { a(Modifier.weight(1f)); b(Modifier.weight(1f)) }

fun Diary.bookOptions(all: Boolean = false) = lib().books.filter { all || open(it.id) }.map { Option(it.id, it.name, if (it.isPrivate) "lock" else "book") }

// ---- notebooks ----
fun Diary.bookForm(id: String = "") {
    val old = lib().book(id)
    val draft = mutableStateOf(old ?: Book(Ids.next(), "", prefs.cover))
    val group = mutableStateOf(Generated.MARKS.firstOrNull { it.id == (Generated.MARK_ALIASES[draft.value.icon] ?: draft.value.icon) }?.group ?: "journal")
    val symbol = mutableStateOf(if (isMark(draft.value.icon) || draft.value.icon.startsWith("i:")) "" else draft.value.icon)
    sheet(Sheet(if (old != null) u("খাতা সম্পাদনা", "Edit notebook") else u("নতুন খাতা", "New notebook"), submit = if (old != null) u("সেভ করুন", "Save") else u("খাতা তৈরি করুন", "Create notebook"), onSubmit = { s ->
        val book = draft.value.copy(name = draft.value.name.trim(), icon = symbol.value.trim().ifEmpty { draft.value.icon })
        when {
            book.name.isEmpty() -> s.fail(u("খাতার নাম দিন", "Enter a name"))
            lib().books.any { it.id != book.id && Text.fold(it.name) == Text.fold(book.name) } -> s.fail(u("এই নামে একটি খাতা আছে। অন্য নাম দিন।", "This notebook name is already in use."))
            book.isPrivate && old?.isPrivate != true -> { setBookPin(book.copy(isPrivate = false)); false }
            !book.isPrivate && old?.isPrivate == true -> { removeBookPin(book); false }
            else -> { putBook(book); true }
        }
    }) {
        val book = draft.value
        Box(Modifier.fillMaxWidth().padding(bottom = 20.dp), contentAlignment = Alignment.Center) {
            val n = lib().notes.count { it.book == book.id && active(it) }
            Volume(this@bookForm, book.copy(icon = symbol.value.trim().ifEmpty { book.icon }), entries(n), book.isPrivate && old != null && !open(book.id), 118f, 139f)
        }
        TextInput("name", u("খাতার নাম", "Notebook name"), book.name, { draft.value = book.copy(name = it) }, hint = u("যেমন, আমার গল্প", "My stories"), limit = 36)
        ChooseLabel(u("মলাটের রং", "Cover color"))
        val names = if (en) Generated.COVERS_EN else Generated.COVERS_BN
        coverSwatches.entries.chunked(8).forEachIndexed { row, chunk ->
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { chunk.forEachIndexed { i, (key, color) -> Swatch("cover:$key", names[row * 8 + i], Color(color), book.cover == key) { draft.value = book.copy(cover = key) } } }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            ChooseLabel(u("খাতার চিহ্ন", "Emblem"))
            val groups = Generated.MARK_GROUPS.map { Option(it.first, u(it.second, it.third)) }
            Act("markGroup", groups.first { it.value == group.value }.label, after = "down") { pick(u("চিহ্নের বিভাগ", "Emblem category"), groups, group.value) { group.value = it } }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
            Generated.MARKS.filter { it.group == group.value }.forEach { mark ->
                val on = symbol.value.isEmpty() && (Generated.MARK_ALIASES[book.icon] ?: book.icon) == mark.id
                val shape = RoundedCornerShape(6.dp)
                Box(Modifier.weight(1f).height(50.dp).press("emblem:${mark.id}", u(mark.bn, mark.en), soft = false) { symbol.value = ""; draft.value = draft.value.copy(icon = mark.id) }.background(if (on) tone("soft") else Color.Transparent, shape).border(if (on) 1.5.dp else 1.dp, if (on) tone("accent") else tone("line"), shape).semantics { selected = on }, contentAlignment = Alignment.Center) {
                    Emblem(mark.id, SolidColor(if (on) tone("accent") else tone("sub")), Modifier.size(32.dp))
                }
            }
        }
        TextInput("symbol", u("অথবা নিজের ইমোজি", "Or your own emoji"), symbol.value, { symbol.value = it }, limit = 16)
        CheckRow("private", u("শুধু এই খাতায় আলাদা তালা দিন", "Use a separate PIN for this notebook"), book.isPrivate) { draft.value = draft.value.copy(isPrivate = it) }
    })
}

@Composable
private fun Diary.Reorder(id: String, index: Int, count: Int, folder: Boolean) {
    if (count < 2) return
    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), Arrangement.spacedBy(10.dp)) {
        val name = if (folder) "folder" else "book"
        if (index > 0) Secondary("reorder:$name-up", u("আগে আনুন", "Move up"), "up", Modifier.weight(1f)) { reorder(id, -1, folder) }
        if (index < count - 1) Secondary("reorder:$name-down", u("পরে নিন", "Move down"), "down", Modifier.weight(1f)) { reorder(id, 1, folder) }
    }
}

fun Diary.bookMenu() {
    val id = page.id
    sheet(Sheet(lib().book(id)?.name ?: return) {
        val book = lib().book(id) ?: return@Sheet
        Reorder(id, lib().books.indexOf(book), lib().books.size, false)
        SRow("newFolder", "folder", u("নতুন ফোল্ডার", "New folder")) { folderForm(false) }
        SRow("bookForm", "pen", u("খাতা সম্পাদনা", "Edit notebook")) { bookForm(id) }
        SRow("bookExport", "download", u("খাতা রপ্তানি করুন", "Export notebook")) { exportSheet(ordered(lib().notes.filter { it.book == id && it.trash == 0L && readable(it) }), book.name) }
        SRow("bookSearch", "search", u("এই খাতায় খুঁজুন", "Search notebook")) { searchFrom(Filters(book = id), fromBook = true) }
        SRow("collectionMenu", "archive", u("সংগ্রহ, আর্কাইভ ও ট্র্যাশ", "Collections, archive and trash")) { collectionMenu() }
        if (book.isPrivate) SRow("relockBook", "lock", u("এখনই তালা দিন", "Relock now")) { shelf = maxOf(0, lib().books.indexOf(book)) / 4; go(Page("home"), push = false) }
        SRow("bookLock", if (book.isPrivate) "shield" else "lock", if (book.isPrivate) u("খাতার তালা বদলান", "Manage notebook lock") else u("খাতায় তালা দিন", "Lock notebook")) { bookLock(id) }
        if (lib().books.size > 1) SRow("deleteBook", "trash", u("খাতা মুছুন", "Delete notebook"), danger = true, last = true) {
            if (lib().notes.any { it.book == id }) sheet(Sheet(u("খাতায় লেখা আছে", "Notebook not empty")) {
                Notice(u("আগে লেখাগুলো অন্য খাতায় সরান। আর্কাইভ ও ট্র্যাশও দেখে নিন।", "Move the entries to another notebook first. Check the archive and trash too."))
                SRow("collectionMenu", "archive", u("এই খাতার সংগ্রহ দেখুন", "View notebook collections"), last = true) { collectionMenu() }
            }) else confirm(u("খাতা মুছবেন?", "Delete notebook?"), book.name) { deleteBook(id) }
        }
    })
}

fun Diary.folderForm(rename: Boolean) {
    val book = lib().book(page.id) ?: return
    val old = if (rename) book.folders.firstOrNull { it.id == page.folder } else null
    val name = mutableStateOf(old?.name ?: "")
    sheet(Sheet(if (old != null) u("ফোল্ডারের নাম বদলান", "Rename folder") else u("নতুন ফোল্ডার", "New folder"), submit = u("সেভ করুন", "Save"), onSubmit = { s ->
        val next = name.value.trim()
        val folders = lib().book(book.id)!!.folders
        if (next.isEmpty()) s.fail(u("নাম লিখুন", "Enter a name"))
        else if (folders.any { it.id != old?.id && Text.fold(it.name) == Text.fold(next) }) s.fail(u("এই খাতায় একই নামের ফোল্ডার আছে। অন্য নাম দিন।", "This folder name is already in use in this notebook."))
        else {
            if (old != null) setFolders(book.id) { l -> l.map { if (it.id == old.id) it.copy(name = next) else it } } else { val folder = Folder(Ids.next(), next); setFolders(book.id) { it + folder }; page.folder = folder.id }
            true
        }
    }) { TextInput("name", u("নাম", "Name"), name.value, { name.value = it }, limit = 45, autofocus = true) })
}

fun Diary.folderMenu() {
    val book = page.id
    val id = page.folder
    sheet(Sheet(lib().book(book)?.folders?.firstOrNull { it.id == id }?.name ?: return) {
        val folders = lib().book(book)?.folders ?: return@Sheet
        Reorder(id, folders.indexOfFirst { it.id == id }, folders.size, true)
        SRow("bookSearch", "search", u("এই ফোল্ডারে খুঁজুন", "Search this folder")) { searchFrom(Filters(book = book, folder = id), fromBook = true) }
        SRow("renameFolder", "pen", u("নাম বদলান", "Rename")) { folderForm(true) }
        SRow("deleteFolder", "trash", u("ফোল্ডার মুছুন", "Delete folder"), danger = true, last = true) { confirm(u("ফোল্ডার মুছবেন?", "Delete folder?"), u("লেখাগুলো মূল খাতায় থাকবে।", "Entries will remain in the notebook.")) { deleteFolder(book, id) } }
    })
}

fun Diary.collectionMenu() {
    val book = scopeBook()
    val here = page.kind
    sheet(Sheet(if (book.isNotEmpty()) lib().book(book)!!.name else u("লেখা গুছিয়ে নিন", "Organize entries")) {
        collections().filter { it.first != here && !(book.isNotEmpty() && it.first == "all") }.forEach { (kind, icon, name) -> SRow("collection:$kind", icon, name, countIn(kind, book)) { collection(kind) } }
        if (here == "trash") {
            val days = listOf(1, 7, 15, 30, 60, 90).map { Option("$it", q(it) + u(" দিন", if (it == 1) " day" else " days")) } + Option("0", u("সব সময়", "Forever"))
            val label = u("ট্র্যাশে রাখুন (সব খাতা)", "Keep in trash (all notebooks)")
            PickRow("retention", label, days.firstOrNull { it.value == "${prefs.retention}" }?.label ?: "") { pick(label, days, "${prefs.retention}") { setRetention(it.toInt()) } }
            if (rows().isNotEmpty()) SRow("clearTrash", "trash", u("ট্র্যাশ খালি করুন", "Empty trash"), danger = true, last = true) { file("erase", rows().map { it.id }) }
        }
    })
}

private fun Diary.setRetention(days: Int) {
    val limit = now() - days * com.themuhammad.dinlipi.core.Clock.DAY
    val drops = days > 0 && (lib().notes.any { it.trash != 0L && it.trash <= limit } || ((prefs.retention == 0 || days < prefs.retention) && lib().books.any { !open(it.id) }))
    if (!drops) { setPrefs { it.copy(retention = days) }; return }
    confirm(u("পুরোনো লেখা মুছবেন?", "Remove old entries?"), u("সব খাতার ট্র্যাশে নতুন সময়সীমার চেয়ে পুরোনো লেখা চিরতরে মুছে যাবে। তালাবদ্ধ খাতায় এই নিয়ম কার্যকর হবে তালা খুললে।", "Older trashed entries in all notebooks will be deleted permanently. For locked notebooks this happens on unlock.")) {
        change { l -> l.copy(prefs = l.prefs.copy(retention = days), notes = l.notes.filter { it.trash == 0L || it.trash > limit }).pruned() }
    }
}

fun Diary.sortSheet() = sheet(Sheet(u("লেখা সাজান", "Sort by")) {
    for ((id, label) in listOf("updated" to u("শেষ সম্পাদনা", "Last edited"), "created" to u("লেখার তারিখ", "Created"), "title" to u("শিরোনাম", "Title")))
        SRow("setSort:$id", if (prefs.sort == id) "check" else "sort", label) { closeSheets(); setPrefs { it.copy(sort = id, layout = if (it.layout == "timeline") "list" else it.layout) } }
})
fun Diary.layoutName(id: String) = when (id) { "tiles" -> u("ছক", "Grid"); "timeline" -> u("সময়রেখা", "Timeline"); else -> u("তালিকা", "List") }
fun Diary.layoutSheet() = sheet(Sheet(u("দেখার ধরন", "View entries")) {
    for ((id, icon) in listOf("list" to "list", "tiles" to "grid", "timeline" to "clock")) SRow("setLayout:$id", if (prefs.layout == id) "check" else icon, layoutName(id)) { closeSheets(); setPrefs { it.copy(layout = id) } }
})

// ---- entries ----
@Composable
private fun Diary.Target(book: MutableState<String>, folder: MutableState<String>) {
    val chosen = lib().book(book.value) ?: return
    Pair2({ m -> Select("targetBook", u("খাতা", "Notebook"), book.value, bookOptions(true), m) { book.value = it; folder.value = "" } }, { m ->
        val folders = if (open(chosen.id)) listOf(Option("", u("মূল খাতা", "Notebook root"))) + chosen.folders.map { Option(it.id, it.name, "folder") } else listOf(Option("", u("তালাবদ্ধ", "Locked")))
        Select("targetFolder", u("ফোল্ডার", "Folder"), folder.value, folders, m) { folder.value = it }
    })
}

fun Diary.newSheet() {
    if (page.kind == "capsules") { letterSheet(); return }
    val book = mutableStateOf(lib().book(scopeBook())?.id ?: homeBook().id)
    val folder = mutableStateOf(if (page.kind == "book") page.folder else "")
    val day = page.date.ifEmpty { today }
    fun start(template: String) { val b = book.value; val f = folder.value; closeSheets(); startEntry(day, template, b, f) }
    sheet(Sheet(u("নতুন লেখা", "New entry")) {
        Target(book, folder)
        Primary("template:blank", u("নতুন পাতা", "New page"), "pen", Modifier.fillMaxWidth().padding(top = 6.dp)) { start("blank") }
        val tag = if (page.kind == "tag") lib().tag(page.tag) else null
        if (tag != null && tag.template.isNotEmpty()) SRow("template:tag", "tag", u("ট্যাগের ছাঁচে লিখুন", "Use tag template"), "#" + tag.name) { start("tag") }
        Column(Modifier.padding(top = 17.dp), Arrangement.spacedBy(7.dp)) {
            (Templates.kinds + Templates.Kind("letter", "mail", "সময়ের খাম", "Capsule", "dak")).chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp)) {
                    row.forEach { kind ->
                        Column(Modifier.weight(1f).press(if (kind.id == "letter") "letter" else "template:${kind.id}", u(kind.bn, kind.en)) { if (kind.id == "letter") letterSheet(book.value, folder.value) else start(kind.id) }.padding(horizontal = 2.dp, vertical = 8.dp), Arrangement.spacedBy(5.dp), Alignment.CenterHorizontally) {
                            Plate(kind.plate, modifier = Modifier.size(70.dp, 62.dp))
                            T(u(kind.bn, kind.en), 14f, weight = 500, align = TextAlign.Center, line = 1.4f, lines = 2)
                        }
                    }
                }
            }
        }
    })
}

fun Diary.letterSheet(inBook: String = "", inFolder: String = "") {
    val book = mutableStateOf(inBook.ifEmpty { lib().book(scopeBook())?.id ?: homeBook().id })
    val folder = mutableStateOf(inFolder)
    val day = mutableStateOf(Text.plus(today, 30))
    val title = mutableStateOf(u("প্রিয় আমি", "Dear me"))
    val letter = mutableStateOf("")
    sheet(Sheet(u("আগামীর চিঠি", "Dear future me"), submit = u("খাম বন্ধ করুন", "Seal letter"), onSubmit = { s ->
        if (day.value <= today || letter.value.isBlank()) s.fail(u("চিঠি লিখুন ও ভবিষ্যতের তারিখ দিন।", "Write a letter and choose a future date.")) else {
            val tags = if (page.kind == "tag") listOf(page.tag) else emptyList()
            withBook(book.value) {
                closeSheets()
                put(newNote(book.value, folder = folder.value, tags = tags, title = title.value.trim(), html = "<p>" + Sanitize.escape(letter.value).replace("\n", "<br>") + "</p>", capsule = day.value))
                if (page.kind != "capsules") go(Page("collection", kind = "capsules", scopeBook = if (scopeBook().isNotEmpty()) book.value else ""))
                say(u("চিঠি খামবন্দি হলো", "Your letter is sealed"))
            }
            false
        }
    }) {
        Notice(u("নির্দিষ্ট দিন পর্যন্ত চিঠি অ্যাপে বন্ধ থাকবে। এটি ডিভাইসের তারিখের ওপর নির্ভর করে, আলাদা এনক্রিপশন নয়।", "The app seals the letter until the device date reaches the date you choose. This is not separate encryption."))
        Target(book, folder)
        val label = u("যেদিন খুলবেন", "Open on")
        PickField("date", label, short(day.value), "calendar") { pickDate(label, day.value, min = Text.plus(today, 1), required = true) { day.value = it } }
        TextInput("title", u("শিরোনাম", "Title"), title.value, { title.value = it }, limit = 120)
        TextInput("letter", u("চিঠি", "Letter"), letter.value, { letter.value = it }, rows = 5)
    })
}

fun Diary.capsuleSheet(note: Note) = sheet(Sheet(u("সময়ের খাম", "Time capsule")) {
    Column(Modifier.fillMaxWidth().padding(vertical = 28.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
        Icon("mail", 52f, tone("sub"))
        T(u("খোলা যাবে ", "Opens ") + long(note.capsule, "date"), 18f, weight = 500, face = Face.SERIF)
        T(u("ততদিন চিঠিটা বন্ধ থাকুক।", "Your letter is sealed until then."), 14.5f, color = tone("sub"))
    }
})

fun Diary.trashedSheet(note: Note) = sheet(Sheet(u("মুছে ফেলা লেখা", "Trashed entry")) {
    SRow("restoreOne", "undo", u("ফিরিয়ে আনুন", "Restore")) { file("restore", listOf(note.id)) }
    SRow("eraseOne", "trash", u("চিরতরে মুছুন", "Delete forever"), danger = true, last = true) { file("erase", listOf(note.id)) }
})

fun Diary.moveSheet(ids: List<String>) {
    fun find(id: String) = lib().note(id) ?: editor?.note?.takeIf { it.id == id }
    val first = find(ids.firstOrNull() ?: return) ?: return
    val book = mutableStateOf(first.book)
    val folder = mutableStateOf(first.folder)
    sheet(Sheet(u("লেখা সরিয়ে নিন", "Move entries"), submit = u("সরিয়ে নিন", "Move"), onSubmit = {
        withBook(book.value) {
            val move: suspend () -> Unit = {
                val moved = ids.mapNotNull(::find).map { it.copy(book = book.value, folder = folder.value) }.associateBy { it.id }
                change { l -> l.copy(notes = moved.values.filter { l.note(it.id) == null } + l.notes.map { moved[it.id] ?: it }) }
                editor?.let { s -> moved[s.note.id]?.let { s.note = it } }
                endSelection()
                closeSheets()
                say(u("সরানো হয়েছে", "Moved"))
            }
            val leaves = lib().book(book.value)?.isPrivate == false && ids.mapNotNull(::find).any { lib().book(it.book)?.isPrivate == true }
            if (leaves) confirm(u("ব্যক্তিগত খাতা থেকে সরাবেন?", "Move out of a private notebook?"), u("এই লেখাগুলোর জন্য আর আলাদা তালা থাকবে না।", "These entries will no longer require the notebook PIN."), action = move) else scope.launch { move() }
        }
        false
    }) { Target(book, folder) })
}

fun Diary.multiSheet() {
    val ids = selection ?: return
    val notes = ids.mapNotNull { lib().note(it) }
    if (notes.isEmpty()) return
    sheet(Sheet(entries(notes.size)) {
        SRow("batch:pin", "pin", if (notes.all { it.pin }) u("পিন খুলুন", "Unpin") else u("পিন করুন", "Pin")) { file("pin", ids) }
        SRow("batch:star", "star", if (notes.all { it.star }) u("প্রিয় থেকে সরান", "Unfavorite") else u("প্রিয় করুন", "Favorite")) { file("star", ids) }
        SRow("batch:archive", "archive", if (notes.all { it.archived }) u("আর্কাইভ থেকে ফেরান", "Unarchive") else u("আর্কাইভ করুন", "Archive")) { file("archive", ids) }
        val visible = notes.filter(::readable)
        if (visible.isNotEmpty()) SRow("exportSelected", "download", u("বাছাই করা লেখা রপ্তানি", "Export selection"), entries(visible.size), last = true) { exportSheet(rows().filter { it.id in ids && it.trash == 0L && readable(it) }, u("বাছাই করা লেখা", "Selected entries")) }
    })
}

// ---- tags ----
@Composable
fun TagDot(color: String, modifier: Modifier = Modifier) = Box(modifier.size(8.dp).background(hex(color), CircleShape))

fun Diary.tagsSheet() = sheet(Sheet(u("আমার ট্যাগ", "My tags")) {
    Act("tagForm", u("নতুন ট্যাগ", "New tag"), "add") { tagForm() }
    Act("addCats", u("১৬টি ডিফল্ট বিভাগ যোগ করুন", "Add the 16 default categories"), "folder") {
        val known = lib().tags.map { Text.fold(it.name) }.toSet()
        val new = Generated.CATEGORIES.withIndex().filter { (_, c) -> Text.fold(c.bn) !in known && Text.fold(c.en) !in known }.map { (i, c) -> Tag(Ids.next(), u(c.bn, c.en), Schema.LABELS[i % 7], c.icon, c.template) }
        if (new.isNotEmpty()) change { it.copy(tags = it.tags + new) }
        say(if (new.isEmpty()) u("সব বিভাগ আগেই আছে", "All categories already exist") else u(q(new.size) + "টি বিভাগ যোগ হয়েছে", "Added ${new.size} categories"))
    }
    lib().tags.forEach { tag ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).heightIn(min = 50.dp).press("tagList:${tag.id}", tag.name) { go(Page("collection", kind = "tag", tag = tag.id)) }.padding(horizontal = 2.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                if (tag.icon.isNotEmpty()) Icon(tag.icon, 19f, hex(tag.color)) else TagDot(tag.color)
                T(tag.name, 16f, Modifier.weight(1f), lines = 1)
                T(q(lib().notes.count { active(it) && tag.id in it.tags }), 15f, color = tone("sub"))
            }
            Tool("tagForm:${tag.id}", "pen", u("বদলান", "Edit")) { tagForm(tag.id) }
        }
        Hairline()
    }
})

private val tagIcons = "pen book star heart idea leaf tree mountain wave sun moon cloud rain snow wind bolt flame coffee food music headphones camera palette plane bike run dumbbell pill wallet cart gift key globe gem bookmark compass bed umbrella paw mosque lantern sparkle goal travel recipe meeting home shield".split(" ")

fun Diary.tagForm(id: String = "", done: ((Tag) -> Unit)? = null) {
    val old = lib().tag(id)
    val draft = mutableStateOf(old ?: Tag(Ids.next(), "", Schema.LABELS[2]))
    val finished: (Tag) -> Unit = done ?: { closeSheets(); tagsSheet() }
    sheet(Sheet(if (old != null) u("ট্যাগ সম্পাদনা", "Edit tag") else u("নতুন ট্যাগ", "New tag"), submit = u("সেভ করুন", "Save"), onSubmit = { s ->
        val name = draft.value.name.trimStart('#').trim()
        if (name.isEmpty() || lib().tags.any { it.id != draft.value.id && Text.fold(it.name) == Text.fold(name) }) s.fail(u("অন্য একটি নাম দিন।", "Choose a unique name.")) else {
            val tag = draft.value.copy(name = name, template = draft.value.template.take(600))
            putTag(tag)
            finished(tag)
            false
        }
    }) {
        val tag = draft.value
        TextInput("name", u("ট্যাগের নাম", "Tag name"), tag.name, { draft.value = tag.copy(name = it) }, limit = 32, autofocus = old == null)
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Schema.LABELS.forEachIndexed { i, c -> Swatch("color:$i", u("রং ", "Color ") + q(i + 1), hex(c), tag.color == c) { draft.value = tag.copy(color = c) } } }
        ChooseLabel(u("বিভাগের আইকন", "Category icon"))
        tagIcons.chunked(7).forEach { row -> Row(Modifier.fillMaxWidth()) {
            row.forEach { name ->
                val on = tag.icon == name
                Box(Modifier.weight(1f).height(44.dp).press("icon:$name", name, soft = false) { draft.value = tag.copy(icon = if (on) "" else name) }.semantics { selected = on }, contentAlignment = Alignment.Center) {
                    Box(Modifier.size(38.dp).then(if (on) Modifier.background(tone("soft"), RoundedCornerShape(6.dp)).border(1.5.dp, tone("accent"), RoundedCornerShape(6.dp)) else Modifier), contentAlignment = Alignment.Center) { Icon(name, 24f) }
                }
            }
            repeat(7 - row.size) { Spacer(Modifier.weight(1f)) }
        } }
        TextInput("template", u("নতুন নোটের ডিফল্ট টেমপ্লেট", "Default template for new notes"), tag.template.replace("\\n", "\n"), { draft.value = tag.copy(template = it) }, rows = 4, limit = 600)
        if (old != null) Act("deleteTag", u("ট্যাগ মুছুন", "Delete tag"), "trash", color = tone("red")) {
            confirm(u("ট্যাগ মুছবেন?", "Delete tag?"), u("লেখাগুলো থেকে এই ট্যাগ সরে যাবে।", "This tag will be removed from all entries.")) { closeSheets(); if (page.tag == old.id) back(); deleteTag(old.id); tagsSheet() }
        }
    })
}

/** `Fi`: tags and colour label of the open page. */
@OptIn(ExperimentalLayoutApi::class)
fun Diary.metaSheet() {
    val session = editor ?: return
    val tags = mutableStateOf(session.note.tags)
    val label = mutableStateOf(session.note.label)
    sheet(Sheet(u("ট্যাগ ও রং", "Tags and color"), submit = u("সেভ করুন", "Save"), onSubmit = { session.update { it.copy(tags = tags.value, label = label.value) }; true }) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            lib().tags.forEach { tag ->
                val on = tag.id in tags.value
                val shape = RoundedCornerShape(6.dp)
                Row(Modifier.heightIn(min = 44.dp).press("tag:${tag.id}", tag.name, soft = false) { tags.value = if (on) tags.value - tag.id else tags.value + tag.id }.padding(4.dp).then(if (on) Modifier.background(tone("soft"), shape).border(1.5.dp, tone("accent"), shape) else Modifier).padding(horizontal = 8.dp, vertical = 5.dp).semantics { selected = on }, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { TagDot(tag.color); T(tag.name, 15f) }
            }
        }
        Act("addMetaTag", u("নতুন ট্যাগ", "New tag"), "add") { tagForm(done = { tags.value = tags.value + it.id; dismiss() }) }
        ChooseLabel(u("লেখার রং-চিহ্ন", "Color label"))
        FlowRow(verticalArrangement = Arrangement.Center) {
            Choice("label:none", u("কোনোটিই নয়", "None"), label.value.isEmpty()) { label.value = "" }
            Schema.LABELS.forEachIndexed { i, c -> Swatch("label:$i", u("রং ", "Color ") + q(i + 1), hex(c), label.value == c) { label.value = c } }
        }
    })
}

// ---- search ----
fun Diary.filterSheet() {
    val f = mutableStateOf(filters)
    val all = Option("", u("সব", "All"))
    sheet(Sheet(u("খোঁজার ফিল্টার", "Search filters"), submit = u("দেখুন", "Apply"), onSubmit = { s ->
        if (f.value.from.isNotEmpty() && f.value.to.isNotEmpty() && f.value.to < f.value.from) s.fail(u("শেষের তারিখটি ঠিক করুন।", "Check the end date.")) else { filters = f.value; true }
    }) {
        val v = f.value
        Pair2({ m -> Select("book", u("খাতা", "Notebook"), v.book, listOf(all) + bookOptions(), m) { f.value = f.value.copy(book = it, folder = "") } }, { m -> Select("tag", u("ট্যাগ", "Tag"), v.tag, listOf(all) + lib().tags.map { Option(it.id, it.name) }, m) { f.value = f.value.copy(tag = it) } })
        val folders = lib().book(v.book)?.folders.orEmpty()
        if (folders.isNotEmpty()) Select("folder", u("ফোল্ডার", "Folder"), v.folder, listOf(all) + folders.map { Option(it.id, it.name, "folder") }) { f.value = f.value.copy(folder = it) }
        fun shown(day: String) = if (day.isEmpty()) u("বাছুন", "Choose") else short(day)
        Pair2({ m -> PickField("from", u("শুরু", "From"), shown(v.from), "calendar", m) { pickDate(u("শুরু", "From"), v.from) { f.value = f.value.copy(from = it) } } }, { m -> PickField("to", u("শেষ", "To"), shown(v.to), "calendar", m) { pickDate(u("শেষ", "To"), v.to) { f.value = f.value.copy(to = it) } } })
        Pair2({ m -> Select("mood", u("মনের অবস্থা", "Mood"), v.mood, listOf(all) + (1..5).map { Option("$it", mood(it)) }, m) { f.value = f.value.copy(mood = it) } }, { m -> Select("period", u("লেখার সময়", "Time of day"), v.period, listOf(all) + dayParts().mapIndexed { i, s -> Option("$i", s) }, m) { f.value = f.value.copy(period = it) } })
        Pair2({ m -> CheckRow("photo", u("ছবি আছে", "Has photos"), v.photo, m) { f.value = v.copy(photo = it) } }, { m -> CheckRow("check", u("চেকলিস্ট আছে", "Has checklist"), v.check, m) { f.value = v.copy(check = it) } })
        Pair2({ m -> CheckRow("daily", u("ডায়েরির পাতা", "Diary pages"), v.daily, m) { f.value = v.copy(daily = it) } }, { m -> CheckRow("unfinished", u("কাজ বাকি", "Pending tasks"), v.unfinished, m) { f.value = v.copy(unfinished = it) } })
        Pair2({ m -> CheckRow("pin", u("পিন করা", "Pinned"), v.pin, m) { f.value = v.copy(pin = it) } }, { m -> CheckRow("star", u("প্রিয়", "Favorite"), v.star, m) { f.value = v.copy(star = it) } })
        CheckRow("archive", u("আর্কাইভেও খুঁজুন", "Include archive"), v.archive) { f.value = v.copy(archive = it) }
    })
}

/** Active filters as (key, label). */
fun Diary.activeFilters(): List<Pair<String, String>> = filters.let { f ->
    listOf(
        "book" to (lib().book(f.book)?.name ?: ""), "folder" to (lib().book(f.book)?.folders?.firstOrNull { it.id == f.folder }?.name ?: ""), "tag" to (lib().tag(f.tag)?.let { "#" + it.name } ?: ""),
        "from" to (if (f.from.isEmpty()) "" else u("শুরু: ", "From: ") + short(f.from)), "to" to (if (f.to.isEmpty()) "" else u("শেষ: ", "Until: ") + short(f.to)),
        "mood" to (if (f.mood.isEmpty()) "" else mood(f.mood.toInt())), "period" to (f.period.toIntOrNull()?.let { dayParts()[it] } ?: ""),
        "photo" to (if (f.photo) u("ছবি", "Photos") else ""), "check" to (if (f.check) u("চেকলিস্ট", "Checklists") else ""), "unfinished" to (if (f.unfinished) u("কাজ বাকি", "Pending tasks") else ""),
        "daily" to (if (f.daily) u("ডায়েরির পাতা", "Diary pages") else ""), "pin" to (if (f.pin) u("পিন করা", "Pinned") else ""), "star" to (if (f.star) u("প্রিয়", "Favorites") else ""), "archive" to (if (f.archive) u("আর্কাইভসহ", "With archive") else ""),
    ).filter { it.second.isNotEmpty() }
}
fun Diary.removeFilter(id: String) {
    filters = when (id) {
        "book" -> filters.copy(book = "", folder = ""); "folder" -> filters.copy(folder = ""); "tag" -> filters.copy(tag = ""); "from" -> filters.copy(from = ""); "to" -> filters.copy(to = "")
        "mood" -> filters.copy(mood = ""); "period" -> filters.copy(period = ""); "photo" -> filters.copy(photo = false); "check" -> filters.copy(check = false); "unfinished" -> filters.copy(unfinished = false)
        "daily" -> filters.copy(daily = false); "pin" -> filters.copy(pin = false); "star" -> filters.copy(star = false); "archive" -> filters.copy(archive = false); else -> Filters()
    }
}

// ---- diary ----
fun Diary.diaryOptions() {
    val book = mutableStateOf(homeBook().id)
    val week = mutableStateOf("${prefs.week}")
    val remind = mutableStateOf(prefs.reminder)
    val at = mutableStateOf(prefs.at)
    sheet(Sheet(u("ডায়েরির পছন্দ", "Diary preferences"), submit = u("সেভ করুন", "Save"), onSubmit = { setPrefs { it.copy(book = book.value, week = week.value.toInt(), reminder = remind.value, at = at.value) }; true }) {
        Select("book", u("ডায়েরির জন্য খাতা", "Notebook for diary pages"), book.value, bookOptions(true)) { book.value = it }
        Select("week", u("সপ্তাহের প্রথম দিন", "First day of the week"), week.value, listOf(6, 0, 1).map { Option("$it", if (en) Text.weekdaysEn[it] else Text.weekdaysBn[it]) }) { week.value = it }
        CheckRow("reminder", u("লেখার কথা মনে করান", "Writing reminder"), remind.value) { remind.value = it }
        if (remind.value) {
            val label = u("কখন মনে করাব", "Reminder time")
            PickField("at", label, at.value.split(":").let { (h, m) -> Text.wallTime(h.toInt(), m.toInt(), prefs) }, "clock") { pickTime(label, at.value) { at.value = it } }
            Notice(u("অ্যাপ খোলা থাকলে আর আজ কিছু না লিখলে মনে করিয়ে দেব।", "Reminders appear only while the app is open and you haven’t written today."))
        }
    })
}

fun Diary.showDate(day: String) { page.cursorDay = day; page.month = Text.monthOf(day) }

// ---- locks ----
private fun Diary.lossWarning() = u("পিন বা পাসফ্রেজ ভুলে গেলে এনক্রিপ্ট করা লেখা আর ফেরানো যাবে না। শক্তিশালী পাসফ্রেজ যোগ করলে নিরাপত্তা বাড়ে।", "If you forget your PIN or passphrase, encrypted data cannot be recovered. Add a strong passphrase for better protection.")

@Composable
fun Diary.PinFields(pin: MutableState<String>, phrase: MutableState<String>, extra: Boolean, onDone: (() -> Unit)? = null, autofocus: Boolean = true) {
    TextInput("pin", u("পিন", "PIN"), pin.value, { pin.value = it }, password = true, digits = true, limit = 6, autofocus = autofocus, onDone = if (extra) null else onDone)
    if (extra) TextInput("phrase", u("পাসফ্রেজ", "Passphrase"), phrase.value, { phrase.value = it }, password = true, onDone = onDone)
}

private fun Diary.askPin(title: String, name: String, extra: Boolean, check: suspend (String) -> Boolean, then: () -> Unit) {
    val pin = mutableStateOf("")
    val phrase = mutableStateOf("")
    sheet(Sheet(title, submit = u("খুলুন", "Unlock"), onSubmit = { s ->
        if (check(secret(pin.value, phrase.value))) { dismiss(); then(); false } else { pin.value = ""; phrase.value = ""; s.fail(refusal()) }
    }) { if (name.isNotEmpty()) Notice(name); PinFields(pin, phrase, extra) })
}

fun Diary.unlockBookSheet(book: Book, then: () -> Unit) = askPin(u("খাতার তালা খুলুন", "Unlock notebook"), book.name, book.vault?.extra == true, { unlockBook(book.id, it) }, then)
private fun Diary.confirmIdentity(then: () -> Unit) = askPin(u("পরিচয় নিশ্চিত করুন", "Confirm identity"), "", lock?.get("extra").bool == true, { check(it) != null }, then)

private fun Diary.newPin(name: String, save: suspend (String, Boolean) -> Boolean) {
    val pin = mutableStateOf("")
    val again = mutableStateOf("")
    val phrase = mutableStateOf("")
    val phraseAgain = mutableStateOf("")
    val agree = mutableStateOf(false)
    sheet(Sheet(if (name.isEmpty()) u("অ্যাপের পিন সেট করুন", "Set app PIN") else u("খাতার পিন সেট করুন", "Set notebook PIN"), submit = u("এনক্রিপ্ট করে সেভ করুন", "Encrypt and save"), onSubmit = { s ->
        val code = Text.ascii(pin.value)
        when {
            !Regex("\\d{4,6}").matches(code) || code != Text.ascii(again.value) || phrase.value != phraseAgain.value || (phrase.value.isNotEmpty() && phrase.value.length < 8) -> s.fail(u("দুইবার একই পিন ও পাসফ্রেজ দিন।", "PIN or passphrase does not match."))
            !agree.value -> s.fail(u("বুঝেছি, ভুলে গেলে লেখাগুলো হারাব।", "I understand that there is no recovery.") + " ✓")
            save(secret(code, phrase.value), phrase.value.isNotEmpty()) -> true
            else -> s.fail(u("তালা বদলানো যায়নি।", "Unable to change the lock."))
        }
    }) {
        if (name.isNotEmpty()) T(name, 16f, weight = 600)
        Notice(lossWarning(), danger = true)
        TextInput("pin", u("৪ থেকে ৬ সংখ্যার পিন", "PIN (4 to 6 digits)"), pin.value, { pin.value = it }, password = true, digits = true, limit = 6)
        TextInput("repeat", u("আবার পিন দিন", "Repeat PIN"), again.value, { again.value = it }, password = true, digits = true, limit = 6)
        TextInput("phrase", u("পাসফ্রেজ (ঐচ্ছিক)", "Passphrase (optional)"), phrase.value, { phrase.value = it }, password = true)
        TextInput("repeatPhrase", u("আবার পাসফ্রেজ দিন", "Confirm passphrase"), phraseAgain.value, { phraseAgain.value = it }, password = true)
        CheckRow("agree", u("বুঝেছি, ভুলে গেলে লেখাগুলো হারাব।", "I understand that there is no recovery."), agree.value) { agree.value = it }
    })
}

private fun Diary.setAppPin() = newPin("") { secret, extra -> setLock(secret, extra).also { if (it) say(u("তালা দেওয়া হয়েছে", "Lock enabled")) } }
fun Diary.setBookPin(book: Book) = newPin(book.name) { secret, extra -> setBookLock(book, secret, extra).also { if (it) say(u("খাতায় তালা দেওয়া হয়েছে", "Notebook locked")) } }
fun Diary.removeBookPin(book: Book) = askPin(u("খাতার তালা খুলুন", "Unlock notebook"), book.name, lib().book(book.id)?.vault?.extra == true, { unlockBook(book.id, it) }) {
    confirm(u("খাতার তালা তুলে নেবেন?", "Remove notebook lock?"), book.name + " · " + u("এই খাতা খুলতে আর আলাদা পিন লাগবে না। অ্যাপের তালা বদলাবে না।", "This notebook will no longer require a separate PIN. App lock will not change."), u("তালা তুলে নিন", "Remove lock")) {
        if (setBookLock(book, null, false)) say(u("খাতার তালা তুলে নেওয়া হয়েছে", "Notebook lock removed"))
    }
}

fun Diary.security() {
    if (lock == null) { setAppPin(); return }
    sheet(Sheet(u("অ্যাপে তালা", "App lock")) {
        Notice(lossWarning(), danger = true)
        SRow("changePin", "lock", u("পিন বা পাসফ্রেজ বদলান", "Change PIN or passphrase")) { confirmIdentity { setAppPin() } }
        SRow("removePin", "unlock", u("তালা তুলে নিন", "Disable lock"), danger = true, last = true) {
            confirmIdentity { confirm(u("অ্যাপের তালা তুলে নেবেন?", "Remove app lock?"), u("অ্যাপ খুলতে আর পিন লাগবে না। শুধু আলাদা তালা দেওয়া খাতাগুলোর লেখা ও ছবি এনক্রিপ্ট করা থাকবে।", "Opening the app will no longer require a PIN. Only separately locked notebooks will stay encrypted.")) { if (setLock(null, false)) say(u("তালা খোলা হয়েছে", "Lock disabled")) } }
        }
    })
}

fun Diary.bookLocks() = sheet(Sheet(u("খাতা বাছুন", "Choose a notebook")) {
    lib().books.forEach { book -> SRow("bookLock:${book.id}", if (book.isPrivate) "lock" else "book", book.name, if (book.isPrivate) u("তালাবদ্ধ", "Locked") else u("তালা নেই", "Unlocked")) { bookLock(book.id) } }
})

fun Diary.bookLock(id: String) {
    val book = lib().book(id) ?: return
    if (!book.isPrivate) { setBookPin(book); return }
    sheet(Sheet(book.name) {
        SRow("changeBookPin", "lock", u("খাতার পিন বা পাসফ্রেজ বদলান", "Change notebook PIN or passphrase")) { askPin(u("খাতার তালা খুলুন", "Unlock notebook"), book.name, book.vault?.extra == true, { unlockBook(id, it) }) { setBookPin(lib().book(id)!!) } }
        SRow("removeBookPin", "unlock", u("খাতার তালা তুলে নিন", "Remove notebook lock"), danger = true, last = true) { removeBookPin(lib().book(id)!!) }
    })
}

// ---- backup ----
fun Diary.backup() {
    if (lock != null) confirmIdentity { backupForm() } else backupForm()
}

private fun Diary.backupForm() {
    val encrypt = mutableStateOf(lock != null)
    val pass = mutableStateOf("")
    val again = mutableStateOf("")
    sheet(Sheet(u("সম্পূর্ণ ব্যাকআপ", "Full backup"), submit = u("ফাইল নামান", "Download JSON"), onSubmit = { s ->
        if (encrypt.value && (pass.value.length < 8 || pass.value != again.value)) s.fail(u("একই পাসফ্রেজ দুবার লিখুন, অন্তত ৮ অক্ষর।", "Enter the same passphrase twice (at least 8 characters).")) else {
            val library = exportable()
            val revision = savedRevision
            val text = withContext(Dispatchers.Default) { Backup.create(library.toJson(withPhotos = true), java.time.Instant.ofEpochMilli(now()).toString(), if (encrypt.value) pass.value else null) }
            platform?.createFile("dinlipi-$today.json", "application/json", text.toByteArray()) { saved ->
                if (saved) { marks.edit().putLong("backup-at", now()).putString("backup-rev", if (saveError.isEmpty()) revision else "").apply(); backups++; say(u("ব্যাকআপ সেভ হয়েছে", "Backup saved")) }
            }
            true
        }
    }) {
        Notice(u("সব খাতা, ছবি, ট্র্যাশ, বন্ধ চিঠি ও সেটিংস একসঙ্গে সেভ হবে। অ্যাপের পিন এতে থাকবে না।", "Includes all notebooks, images, trash, sealed letters and preferences, but not the app PIN."))
        if (lib().books.any { it.isPrivate }) Notice(u("ব্যাকআপ ফেরানোর পরও তালাবদ্ধ খাতা খুলতে সেই খাতার পিন লাগবে।", "Locked notebooks will still need their own PIN after restore."))
        CheckRow("encrypt", u("ব্যাকআপ এনক্রিপ্ট করুন", "Encrypt this backup"), encrypt.value) { encrypt.value = it }
        if (encrypt.value) {
            TextInput("pass", u("ব্যাকআপের পাসফ্রেজ (অন্তত ৮ অক্ষর)", "Backup passphrase (8 or more characters)"), pass.value, { pass.value = it }, password = true)
            TextInput("repeat", u("আবার লিখুন", "Repeat passphrase"), again.value, { again.value = it }, password = true)
        }
        Notice(u("এনক্রিপশন না দিলে ফাইলটি যে কেউ পড়তে পারবে। পাসফ্রেজ হারালে এনক্রিপ্ট করা ব্যাকআপ ফেরানো যাবে না।", "Anyone can read a plain backup. An encrypted backup cannot be recovered without its passphrase."), danger = true)
    })
}

fun Diary.chooseBackup() {
    val open = { platform?.openBackup { text -> scope.launch { readBackup(text) } }; Unit }
    if (lock != null) confirmIdentity { open() } else open()
}

suspend fun Diary.readBackup(text: String?) {
    if (text == null || locked) return
    val file = try { withContext(Dispatchers.Default) { Backup.parse(text) } } catch (_: Exception) { say(u("এই ফাইলটি পড়া যায়নি। অ্যাপের ব্যাকআপ বাছুন।", "Cannot read this file. Select a journal backup."), 3500); return }
    if (!file.encrypted) { restoreSheet(try { file.root["data"] } catch (_: Exception) { null }); return }
    val pass = mutableStateOf("")
    sheet(Sheet(u("এনক্রিপ্ট করা ব্যাকআপ", "Encrypted backup"), submit = u("খুলুন", "Open"), onSubmit = { s ->
        val data = try { withContext(Dispatchers.Default) { Backup.open(file, pass.value) } } catch (_: Exception) { null }
        if (data == null) s.fail(u("পাসফ্রেজ মেলেনি বা ফাইল নষ্ট।", "Incorrect passphrase or damaged file.")) else { dismiss(); restoreSheet(data); false }
    }) { TextInput("pass", u("ব্যাকআপের পাসফ্রেজ", "Backup passphrase"), pass.value, { pass.value = it }, password = true, autofocus = true) })
}

private suspend fun Diary.restoreSheet(data: kotlinx.serialization.json.JsonElement?) {
    val incoming = try { withContext(Dispatchers.Default) { Library.from(Schema.normalize(data, en, prefs.motion, now())) } } catch (_: Exception) { say(u("ব্যাকআপটি সঠিক নয়। কিছুই বদলানো হয়নি।", "Invalid backup. Nothing has changed."), 3800); return }
    // Old exports carried only a private flag. Protect those books on import.
    val legacy = incoming.books.firstOrNull { it.isPrivate && it.vault == null }
    if (legacy != null) {
        newPin(u("পুরোনো ব্যাকআপের খাতা: ", "Notebook from an older backup: ") + legacy.name) { secret, extra ->
            val policy = Crypto.policy(extra)
            val sealed = withContext(Dispatchers.Default) {
                val marked = incoming.copy(books = incoming.books.map { if (it.id == legacy.id) it.copy(vault = Vault(policy, null)) else it })
                Vaults.closed(marked, mapOf(legacy.id to Crypto.derive(secret, policy)))
            }
            closeSheets()
            restoreSheet(sealed.toJson(withPhotos = true))
            true
        }
        return
    }
    val current = exportable()
    val merge = withContext(Dispatchers.Default) { Vaults.merge(incoming, current) }
    val whole = mutableStateOf(false)
    val agree = mutableStateOf(false)
    val lockedBooks = incoming.books.count { it.isPrivate }
    sheet(Sheet(u("ব্যাকআপ ফেরান", "Restore backup"), submit = u("ফিরিয়ে আনুন", "Restore"), onSubmit = { s ->
        if (!agree.value) s.fail(u("আগে নিচের ঘরে টিক দিন।", "Tick the box first."))
        else if (!restore(if (whole.value) incoming else merge.library)) s.fail(u("সেভ করা যায়নি। আগের তথ্য রাখা হয়েছে।", "Could not save. Previous data preserved.")) else { say(u("ব্যাকআপ ফেরানো হয়েছে", "Backup restored")); true }
    }) {
        Notice(q(incoming.books.size) + u("টি খাতা · ", " notebooks · ") + entries(incoming.notes.size))
        if (lockedBooks > 0) Notice(u("তালাবদ্ধ ${q(lockedBooks)}টি খাতার লেখা এই গণনায় নেই। খাতাগুলো নিজস্ব পিনসহ ফিরবে।", "Entries in locked notebooks (${q(lockedBooks)}) are not counted. Their PINs will stay the same."))
        Select("strategy", u("কীভাবে ফেরাবেন?", "Restore mode"), if (whole.value) "replace" else "merge", listOf(Option("merge", u("বর্তমান লেখার সঙ্গে মেশান", "Merge with current library")), Option("replace", u("পুরোটাই বদলে দিন", "Replace everything")))) { whole.value = it == "replace"; agree.value = false }
        if (whole.value) Notice(u("বর্তমান ${entries(lib().notes.size)} ও সব খাতা সরিয়ে ফাইলের তথ্য বসানো হবে। আগে ব্যাকআপ নিন।", "All notebooks and ${entries(lib().notes.size)} on this device will be replaced. Back up first."), danger = true) else {
            Hairline(Modifier.padding(top = 12.dp))
            Row(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                for ((n, label) in listOf(merge.added to u("নতুন লেখা", "New entries"), merge.conflicts to u("ভিন্ন সংস্করণ", "Other versions"), merge.identical to u("আগেই আছে", "Unchanged"))) Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp), Alignment.CenterHorizontally) { T(q(n), 25f, weight = 600, face = Face.HEAD, color = tone("accent2"), line = 1.38f); T(label, 14f, color = tone("sub")) }
            }
            Hairline()
            Notice(u("ভিন্ন সংস্করণ আলাদা থাকবে। হুবহু মিলে যাওয়া লেখা আবার যোগ হবে না।", "Different versions stay separate. Unchanged entries will not be added again."))
        }
        CheckRow("agree", u("বুঝে নিয়ে এগোচ্ছি", "I understand and want to continue"), agree.value) { agree.value = it }
    })
}

// ---- export and share ----
fun Diary.exportSheet(notes: List<Note>, title: String) {
    val list = notes.filter(::readable)
    if (list.isEmpty()) { say(u("রপ্তানি করার মতো কোনো খোলা পাতা নেই।", "No unlocked pages to export.")); return }
    fun file(ext: String, mime: String, text: String) { closeSheets(); platform?.createFile(title.replace(Regex("[\\\\/:*?\"<>|\\u0000-\\u001f]"), "_") + "." + ext, mime, text.toByteArray()) { if (it) say(u("ফাইল সেভ হয়েছে", "File saved")) } }
    sheet(Sheet(u("রপ্তানি করুন", "Export")) {
        Notice("$title · ${entries(list.size)}")
        SRow("downloadEntry:md", "page", "Markdown (.md)") { file("md", "text/markdown", list.joinToString("\n\n---\n\n") { Exports.text(this@exportSheet, it, true) }) }
        SRow("downloadEntry:txt", "list", u("সাধারণ লেখা (.txt)", "Plain text (.txt)")) { file("txt", "text/plain", list.joinToString("\n\n---\n\n") { Exports.text(this@exportSheet, it, false) }) }
        SRow("downloadEntry:html", "read", u("প্রিন্টের উপযোগী HTML", "Printable HTML")) { file("html", "text/html", Exports.page(this@exportSheet, list, title)) }
        SRow("downloadEntry:print", "print", u("প্রিন্ট অথবা PDF", "Print or save PDF"), last = true) { closeSheets(); platform?.print(title, list) }
    })
}

fun Diary.share(note: Note) {
    val text = Exports.text(this, note, false)
    closeSheets()
    if (platform?.share(title(note), text) != true) { platform?.copy(text); say(u("লেখা কপি হয়েছে", "Copied to clipboard")) }
}
