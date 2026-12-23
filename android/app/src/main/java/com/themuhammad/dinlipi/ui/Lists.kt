package com.themuhammad.dinlipi.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.themuhammad.dinlipi.app.*
import com.themuhammad.dinlipi.data.Note
import com.themuhammad.dinlipi.data.Text
import com.themuhammad.dinlipi.generated.Generated
import com.themuhammad.dinlipi.ui.editor.highlighted
import com.themuhammad.dinlipi.ui.kit.*
import com.themuhammad.dinlipi.ui.theme.Paths
import com.themuhammad.dinlipi.ui.theme.mixSrgb
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** `Ml`: the bar at the top of every screen but home and the open page. */
@Composable
fun TopBar(app: Diary, title: String, back: Boolean, tools: @Composable RowScope.() -> Unit = {}) = Column {
    Row(Modifier.fillMaxWidth().heightIn(min = 59.dp).padding(horizontal = 9.dp), Arrangement.spacedBy(3.dp), Alignment.CenterVertically) {
        if (app.rootPage) Tool("menu", "menu", app.u("সাইডবার খুলুন", "Open menu"), size = 21f) { app.openMenu() }
        if (back) Tool("back", "back", app.u("ফিরে যান", "Back")) { app.back() }
        T(title, 21f, Modifier.weight(1f).padding(start = 2.dp).semantics { heading() }.testTag("title"), weight = 600, face = Face.HEAD, line = 1.55f, lines = 1)
        tools()
    }
    Hairline()
}

/** `selectionTools`. */
@Composable
fun SelectionBar(app: Diary) = Column(Modifier.background(tone("soft"))) {
    val chosen = app.selection ?: return@Column
    val rows = app.rows()
    val trash = app.page.kind == "trash"
    Row(Modifier.fillMaxWidth().heightIn(min = 59.dp).padding(horizontal = 6.dp), Arrangement.spacedBy(2.dp), Alignment.CenterVertically) {
        Tool("endSelect", "x", app.u("বাছাই বন্ধ করুন", "Cancel selection")) { app.endSelection() }
        T(if (chosen.isEmpty()) app.u("লেখা বাছুন", "Select entries") else app.q(chosen.size) + app.u("টি বাছাই", " selected"), 14f, Modifier.weight(1f).testTag("title"), weight = 600, line = 1.55f, lines = 1)
        if (chosen.size < rows.size) Tool("selectAll", "all", app.u("সব বাছুন", "Select all")) { app.selectAll() }
        if (chosen.isNotEmpty()) {
            if (trash) Tool("batch:restore", "undo", app.u("ফিরিয়ে আনুন", "Restore")) { app.file("restore", chosen) } else Tool("multiMove", "move", app.u("সরিয়ে নিন", "Move")) { app.moveSheet(chosen.toList()) }
            Tool("multiDelete", "trash", if (trash) app.u("চিরতরে মুছুন", "Delete forever") else app.u("মুছুন", "Delete"), color = tone("red")) { app.file(if (trash) "erase" else "trash", chosen) }
            if (!trash) Tool("multi", "more", app.u("আরও", "More")) { app.multiSheet() }
        }
    }
    Hairline()
}

@Composable
private fun Clip(modifier: Modifier) = Canvas(modifier.size(11.dp, 26.dp)) {
    val k = size.height / 38f
    scale(k, k, Offset.Zero) { drawPath(Paths.get("M3 13v17a5 5 0 0 0 10 0V8a4 4 0 0 0-8 0v20a1.6 1.6 0 0 0 3.2 0V13"), Color(0xFF875F22), style = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round), alpha = .85f) }
}

private val markStyle = SpanStyle(background = Color(0xFFE6CF95), color = Color(0xFF2A1A0C))

/** `.thumb`: photo, page art or an icon. */
@Composable
private fun Thumb(app: Diary, note: Note, modifier: Modifier, sealed: Boolean, picked: Boolean?) {
    val shape = RoundedCornerShape(7.dp)
    Box(modifier.clip(shape).background(tone("wash")).border(1.dp, tone("line"), shape), contentAlignment = Alignment.Center) {
        val photo = note.photos.firstOrNull()
        when {
            picked != null -> Box(Modifier.size(24.dp).background(if (picked) tone("accent") else Color.Transparent, RoundedCornerShape(5.dp)).border(1.5.dp, if (picked) tone("accent") else tone("dim"), RoundedCornerShape(5.dp)), contentAlignment = Alignment.Center) { if (picked) Icon("check", 18f, tone("on-accent")) }
            sealed -> Icon("lock", 22f, tone("sub"))
            photo != null -> rememberPhoto(photo, app.library?.photos?.get(photo), 320)?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            else -> {
                val art = remember(note.deco, note.day, note.id, note.art, app.prefs.pageArt) { note.deco ?: PageArt.automatic(note, app.prefs.pageArt) }
                if (art.isNotEmpty()) CoverPlate(art, Modifier.fillMaxSize()) else Icon(if (note.capsule.isNotEmpty()) "mail" else if (note.hasTicks) "todo" else if (note.day.isNotEmpty()) "calendar" else "page", 22f, tone("sub"))
            }
        }
        if (note.label.isNotEmpty()) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp).background(hex(note.label)))
    }
}

/** `qo`: one entry in a list. Swipe left for actions, hold to select. */
@Composable
fun NoteRow(app: Diary, note: Note, compact: Boolean = false, tile: Boolean = false, matcher: Regex? = null, last: Boolean = false, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val selecting = app.selection != null
    val chosen = app.selection?.contains(note.id) == true
    val sealed = !app.readable(note)
    val actions = if (note.trash != 0L) listOf(Triple("restore", "undo", app.u("ফেরান", "Restore")), Triple("erase", "trash", app.u("চিরতরে মুছুন", "Erase")))
        else listOf(Triple("pin", "pin", if (note.pin) app.u("খুলুন", "Unpin") else app.u("পিন", "Pin")), Triple("archive", "archive", if (note.archived) app.u("ফেরান", "Unarchive") else app.u("আর্কাইভ", "Archive")), Triple("trash", "trash", app.u("মুছুন", "Delete")))
    val width = with(LocalDensity.current) { (if (tile) 48 else 62 * actions.size).dp.toPx() }
    val x = remember(note.id) { Animatable(0f) }
    val open = app.revealed == note.id
    LaunchedEffect(open, width) { x.animateTo(if (open) -width else 0f, tween(if (app.prefs.reduce) 0 else 220, easing = CubicBezierEasing(.22f, 1f, .36f, 1f))) }
    val line = tone("line")
    val saved = app.day(note.updated)
    val detail = if (sealed) app.u("খুলবে ", "Opens ") + app.long(note.capsule, "date") else if (app.page.kind == "date" && app.page.date == saved) app.time(note.updated) else app.relative(saved) + " · " + app.time(note.updated)
    val title = if (sealed) app.u("তালাবদ্ধ চিঠি", "Sealed letter") else app.title(note)
    val status: @Composable () -> Unit = {
        if (!sealed) { if (note.pin) Icon("pin", 16f, tone("gold"), filled = true); if (note.star) Icon("star", 17f, tone("gold"), filled = true) }
    }
    val drag = Modifier.draggable(rememberDraggableState { by -> scope.launch { x.snapTo((x.value + by).coerceIn(-width, 0f)) } }, Orientation.Horizontal, enabled = !selecting, onDragStopped = { speed ->
        val reveal = if (open) x.value < -width * .7f && speed < 800 else x.value < -min(53.dp.value * 2, width / 3) || speed < -900
        if (reveal) { app.revealed = note.id; x.animateTo(-width, tween(200)) } else { if (open) app.revealed = ""; x.animateTo(0f, tween(200)) }
    })
    val front = Modifier.fillMaxWidth().graphicsLayer { translationX = x.value }.press("openNote:${note.id}", title, shrink = false, onLong = { app.buzz(17); app.toggle(note.id) }) { if (app.revealed.isNotEmpty()) app.revealed = "" else app.openNote(note.id) }.semantics { selected = chosen }
    Box(modifier.fillMaxWidth().clipToBounds().then(if (tile) Modifier.clip(RoundedCornerShape(9.dp)).background(tone("sheet").copy(alpha = .42f)).border(1.dp, line, RoundedCornerShape(9.dp)) else Modifier.drawBehind { if (!last) drawRect(line, Offset(0f, size.height - 1.dp.toPx()), Size(size.width, 1.dp.toPx())) }).then(drag)) {
        if (x.value != 0f || open) Row(Modifier.matchParentSize().graphicsLayer { translationX = width + x.value }, Arrangement.End) {
            val colors = listOf(Color(0xFF6F4D2D), Color(0xFF3B5246), Color(0xFF7F2D21))
            @Composable fun button(i: Int, m: Modifier) { val (id, icon, label) = actions[i]; Column(m.background(if (i == actions.lastIndex) colors[2] else colors[i]).press("quick:$id", label, soft = false) { app.file(id, listOf(note.id)) }, Arrangement.Center, Alignment.CenterHorizontally) { Icon(icon, 19f, Color(0xFFF6ECDA)); if (!tile) T(label, 11.5f, Modifier.padding(top = 4.dp), color = Color(0xFFF6ECDA), align = TextAlign.Center, line = 1.2f, lines = 2) } }
            if (tile) Column(Modifier.width(48.dp).fillMaxHeight()) { actions.indices.forEach { button(it, Modifier.fillMaxWidth().weight(1f)) } } else actions.indices.forEach { button(it, Modifier.width(62.dp).fillMaxHeight()) }
        }
        if (tile) Column(front.then(if (chosen) Modifier.background(tone("soft")) else Modifier)) {
            Box { Thumb(app, note, Modifier.fillMaxWidth().height(104.dp), sealed, if (selecting) chosen else null); Row(Modifier.align(Alignment.TopEnd).padding(8.dp).background(tone("sheet").copy(alpha = .86f), RoundedCornerShape(5.dp)).padding(horizontal = 5.dp, vertical = 2.dp)) { status() } }
            Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 12.dp)) {
                T(highlighted(title, matcher, markStyle), 15.5f, weight = 600, face = Face.SERIF, line = 1.42f, lines = 1)
                if (!sealed) T(highlighted(Text.excerpt(app.shown(note), matcher, app.query), matcher, markStyle), 14f, Modifier.padding(top = 3.dp, bottom = 4.dp), color = tone("sub"), face = Face.BODY, lines = 2)
                T(detail, 12f, color = tone("sub"), lines = 1)
                T(app.lib().book(note.book)?.name ?: "", 12f, color = tone("sub"), lines = 1)
            }
        } else Box {
            val accent = tone("accent")
            Row(front.then(if (chosen) Modifier.background(tone("soft"), RoundedCornerShape(6.dp)).drawBehind { drawRect(accent, size = Size(3.dp.toPx(), size.height)) } else Modifier).heightIn(min = 72.dp).padding(horizontal = if (compact) 10.dp else 2.dp, vertical = 12.dp), Arrangement.spacedBy(11.dp), Alignment.CenterVertically) {
                Thumb(app, note, Modifier.size(52.dp), sealed, if (selecting) chosen else null)
                Column(Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { T(highlighted(title, matcher, markStyle), 16f, Modifier.weight(1f, fill = false), weight = 600, face = Face.SERIF, line = 1.42f, lines = 1); if (compact) status() }
                    if (!compact && !sealed) T(highlighted(Text.excerpt(app.shown(note), matcher, app.query), matcher, markStyle), 14f, Modifier.padding(top = 3.dp, bottom = 4.dp), color = tone("sub"), face = Face.BODY, line = 1.5f, lines = 2)
                    Row(Modifier.padding(top = 3.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { T(detail, 13f, color = tone("sub"), lines = 1); Box(Modifier.size(3.dp).background(tone("sub").copy(alpha = .6f), CircleShape)); T(app.lib().book(note.book)?.name ?: "", 13f, color = tone("sub"), lines = 1) }
                }
                if (!compact) Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { status() }
            }
            if (note.pin && !sealed && !selecting) Clip(Modifier.offset(x = 8.dp, y = (-3).dp))
        }
    }
}

/** `Rc`: nothing here yet. */
@Composable
fun Empty(art: String, title: String, more: @Composable () -> Unit = {}) = Column(Modifier.fillMaxWidth().padding(top = 32.dp, bottom = 20.dp, start = 12.dp, end = 12.dp).testTag("empty"), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
    Plate(art, modifier = Modifier.size(148.dp, 132.dp))
    T(title, 18f, weight = 500, face = Face.SERIF, align = TextAlign.Center)
    more()
}

private fun LazyListScope.entries(app: Diary, rows: List<Note>, matcher: Regex?) {
    val layout = app.prefs.layout
    if (layout == "tiles") {
        items(rows.chunked(2), key = { it[0].id }) { pair -> Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(top = 6.dp, bottom = 6.dp), Arrangement.spacedBy(12.dp)) { pair.forEach { NoteRow(app, it, tile = true, matcher = matcher, modifier = Modifier.weight(1f).fillMaxHeight()) }; if (pair.size == 1) Spacer(Modifier.weight(1f)) } }
        return
    }
    val timeline = layout == "timeline"
    items(rows.size, key = { rows[it].id }) { i ->
        val note = rows[i]
        val rail = tone("line")
        val dot = tone("accent")
        Column(if (timeline) Modifier.padding(start = 7.dp).drawBehind { drawRect(rail, size = Size(1.dp.toPx(), size.height)) }.padding(start = 18.dp) else Modifier) {
            val day = app.noteDay(note)
            if (timeline && (i == 0 || day != app.noteDay(rows[i - 1]))) T(app.short(day), 13.5f, Modifier.drawBehind { drawCircle(dot, 3.5.dp.toPx(), Offset((-18.5).dp.toPx(), size.height - 10.dp.toPx())) }.padding(top = 16.dp), weight = 600, color = tone("accent"), face = Face.SERIF)
            NoteRow(app, note, matcher = matcher, last = i == rows.lastIndex)
        }
    }
}

@Composable
private fun ListTools(app: Diary, count: Int) {
    if (count == 0) return
    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
        T(app.entries(count), 14f, Modifier.weight(1f).testTag("resultCount"), weight = 500, color = tone("sub"))
        if (count > 1) Tool("sort", "sort", app.u("সাজান", "Sort")) { app.sortSheet() }
        Tool("layout", when (app.prefs.layout) { "tiles" -> "grid"; "timeline" -> "clock"; else -> "list" }, app.u("দেখার ধরন", "View") + ": " + app.layoutName(app.prefs.layout)) { app.layoutSheet() }
        Tool("selectMode", "all", app.u("লেখা বাছুন", "Select entries")) { app.beginSelection() }
    }
}

@Composable
private fun bottom() = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

/** `fr`: a notebook, a collection, a tag or a day. */
@Composable
fun CollectionScreen(app: Diary) {
    val page = app.page
    val lib = app.lib()
    val book = if (page.kind == "book") lib.book(page.id) else null
    val rows = remember(lib, page.folder, page, app.today, app.opened) { app.rows() }
    val name = when (page.kind) { "date" -> app.long(page.date, "date"); "book" -> book?.name ?: ""; "tag" -> "#" + (lib.tag(page.tag)?.name ?: ""); else -> app.collections().firstOrNull { it.first == page.kind }?.third ?: "" }
    Column(Modifier.fillMaxSize()) {
        if (app.selection != null) SelectionBar(app) else TopBar(app, if (page.scopeBook.isNotEmpty()) "$name · ${lib.book(page.scopeBook)?.name ?: ""}" else name, true) {
            if (rows.isNotEmpty() && page.kind == "tag") Tool("new", "write", app.u("নতুন লেখা", "New entry")) { app.newSheet() }
            if (book != null) Tool("bookMenu", "more", app.u("খাতার বিকল্প", "Notebook options")) { app.bookMenu() } else Tool("collectionMenu", "more", app.u("বিকল্প", "Options")) { app.collectionMenu() }
        }
        if (book != null && app.selection == null) Column(Modifier.padding(horizontal = 22.dp)) {
            if (book.folders.isNotEmpty()) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()).padding(top = 6.dp), Arrangement.spacedBy(18.dp)) {
                    (listOf("" to app.u("সব লেখা", "All")) + book.folders.map { it.id to it.name }).forEach { (id, label) ->
                        val on = id == page.folder
                        val accent = tone("accent")
                        Row(Modifier.heightIn(min = 44.dp).press("folder:$id", label) { page.folder = id }.semantics { selected = on }.drawBehind { if (on) drawRect(accent, Offset(0f, size.height - 1.5.dp.toPx()), Size(size.width, 1.5.dp.toPx())) }.padding(horizontal = 2.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { if (id.isNotEmpty()) Icon("folder", 19f, if (on) tone("accent2") else tone("sub")); T(label, 15f, weight = if (on) 600 else 400, color = if (on) tone("accent2") else tone("sub"), lines = 1) }
                    }
                }
                if (page.folder.isNotEmpty()) Tool("folderMenu", "settings", app.u("ফোল্ডার সাজান: ", "Manage folder: ") + (book.folders.firstOrNull { it.id == page.folder }?.name ?: "")) { app.folderMenu() }
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp).heightIn(min = 46.dp).press("new", app.u("লিখতে বসুন", "Start writing"), shrink = false) { app.newSheet() }, Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                Flourish(Modifier.weight(1f), flip = true)
                Quill(23f, tone("accent"))
                T(app.u("লিখতে বসুন", "Start writing"), 18f, weight = 600, color = tone("accent2"), face = Face.HEAD, lines = 1)
                Flourish(Modifier.weight(1f))
            }
            ListTools(app, rows.size)
            Hairline()
        }
        LazyColumn(Modifier.weight(1f).testTag("entries"), page.list, PaddingValues(start = 22.dp, end = 22.dp, top = if (book != null) 0.dp else 14.dp, bottom = 56.dp + bottom())) {
            if (app.selection == null) {
                if (page.kind == "date") item(key = "today") { Primary("diaryPage", app.u("নতুন পাতা", "New page"), if (app.open(app.prefs.book)) "pen" else "lock", Modifier.fillMaxWidth()) { app.startEntry(page.date) } }
                if (page.kind == "trash") item(key = "notice") { Notice(if (app.prefs.retention > 0) app.q(app.prefs.retention) + app.u(" দিন পর লেখা চিরতরে মুছে যাবে।", " days until entries are deleted forever.") else app.u("নিজে না মোছা পর্যন্ত লেখা এখানে থাকবে।", "Entries stay here until you delete them.")) }
                if (page.kind == "capsules") item(key = "letter") { Primary("letter", app.u("নিজেকে চিঠি লিখুন", "Write to your future self"), "mail", Modifier.fillMaxWidth()) { app.letterSheet() } }
                if (book == null) item(key = "tools") { ListTools(app, rows.size) }
            }
            if (rows.isEmpty()) item(key = "empty") {
                Empty(mapOf("stars" to "hridoy", "capsules" to "dak", "archive" to "boi", "trash" to "fallen", "book" to "kolom")[page.kind] ?: "notebook", app.u("এখনও কোনো লেখা নেই", "No entries yet")) {
                    if (page.kind == "book" && page.folder.isEmpty() && lib.notes.any { it.book == page.id }) Act("collectionMenu", app.u("এই খাতার সংগ্রহ দেখুন", "View notebook collections"), "archive") { app.collectionMenu() }
                    else if (page.kind == "tag") Primary("new", app.u("লিখতে বসুন", "Start writing"), "pen") { app.newSheet() }
                }
            } else entries(app, rows, null)
        }
    }
}

/** `dr`: search with filters. */
@Composable
fun SearchScreen(app: Diary) {
    val page = app.page
    val focus = remember { FocusRequester() }
    val keyboard = LocalFocusManager.current
    // The list follows the typing after a short pause (130 ms on the web).
    var settled by remember(page) { mutableStateOf(app.query) }
    LaunchedEffect(app.query) { if (app.query != settled) { delay(130); settled = app.query; page.list.scrollToItem(0) } }
    val lib = app.lib()
    val rows = remember(lib, settled, app.filters, app.today, app.opened) { app.rows() }
    val matcher = remember(settled) { Text.matcher(settled) }
    val filters = app.activeFilters()
    if (page.scroll.value == 0 && !page.fromStats) LaunchedEffect(page) { if (app.query.isEmpty() && filters.isEmpty() && app.selection == null) try { focus.requestFocus() } catch (_: IllegalStateException) { } }
    Column(Modifier.fillMaxSize()) {
        if (app.selection != null) SelectionBar(app) else {
            TopBar(app, app.u("খুঁজুন", "Search"), app.trail.isNotEmpty()) {
                Tool("tags", "tag", app.u("আমার ট্যাগ", "My tags")) { app.tagsSheet() }
                Tool("filters", "filter", app.u("ফিল্টার", "Filters"), on = filters.isNotEmpty()) { app.filterSheet() }
            }
            var focused by remember { mutableStateOf(false) }
            val shape = RoundedCornerShape(8.dp)
            val hint = app.u("লেখা, খাতা বা #ট্যাগ খুঁজুন", "Search entries, notebooks or #tags")
            Row(Modifier.padding(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 5.dp).fillMaxWidth().heightIn(min = 50.dp).background(tone("wash"), shape).border(if (focused) 1.5.dp else 1.dp, if (focused) tone("accent") else tone("line"), shape).padding(start = 12.dp, end = 4.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Icon("search", 20f, tone("sub"))
                Selectable {
                    BasicTextField(app.query, { app.touch(); app.query = it.take(500) }, Modifier.weight(1f).focusRequester(focus).onFocusChanged { focused = it.isFocused }.testTag("query").semantics { contentDescription = app.u("লেখা খুঁজুন", "Search entries") }, textStyle = styleOf(16f), singleLine = true, cursorBrush = SolidColor(tone("accent")), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { keyboard.clearFocus() })) { inner -> Box(contentAlignment = Alignment.CenterStart) { if (app.query.isEmpty()) T(hint, 16f, color = tone("dim"), lines = 1); inner() } }
                }
                if (app.query.isNotEmpty()) Tool("clearQuery", "x", app.u("খোঁজার লেখা মুছুন", "Clear search"), color = tone("sub")) { app.query = "" }
            }
            if (filters.isNotEmpty()) Row(Modifier.padding(horizontal = 22.dp).fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), Arrangement.spacedBy(7.dp)) { filters.forEach { (key, label) -> Row(Modifier.heightIn(min = 44.dp).press("removeFilter:$key", app.u("ফিল্টার মুছুন: ", "Remove filter: ") + label) { app.removeFilter(key) }, verticalAlignment = Alignment.CenterVertically) { Row(Modifier.background(tone("soft"), RoundedCornerShape(7.dp)).padding(start = 12.dp, end = 9.dp, top = 6.dp, bottom = 6.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { T(label, 14f, color = tone("accent"), lines = 1); Icon("x", 15f, tone("accent")) } } } }
                if (filters.size > 1) Act("resetFilters", app.u("সব মুছুন", "Clear all"), size = 14f) { app.removeFilter("") }
            }
        }
        LazyColumn(Modifier.weight(1f).testTag("entries"), page.list, PaddingValues(start = 22.dp, end = 22.dp, top = 5.dp, bottom = 56.dp + bottom())) {
            if (app.selection == null) item(key = "tools") { ListTools(app, rows.size) }
            if (rows.isEmpty()) item(key = "empty") {
                val asked = settled.isNotBlank() || filters.isNotEmpty()
                Empty("boi", if (asked) app.u("মিল খুঁজে পাওয়া যায়নি", "No results") else app.u("এখনও কোনো লেখা নেই", "No entries yet")) { if (settled.isNotBlank()) T(app.u("কম শব্দ দিয়ে খুঁজুন। হুবহু মিলের জন্য বাক্যটি \" \" দিয়ে ঘিরে দিন।", "Try fewer words. Use double quotes for an exact phrase."), 14.5f, color = tone("sub"), align = TextAlign.Center) }
            } else entries(app, rows, matcher)
        }
    }
}

/** `eo`: the month, the streak, today's prompt, moods and memories. */
@Composable
fun DiaryScreen(app: Diary) {
    val page = app.page
    val lib = app.lib()
    val month = page.month.ifEmpty { Text.monthOf(app.today) }
    val active = remember(lib, app.today, app.opened) { lib.notes.filter(app::active) }
    val days = remember(active, month) { active.filter { app.noteDay(it).startsWith(month.take(7)) }.groupBy { app.noteDay(it) } }
    Column(Modifier.fillMaxSize()) {
        if (app.selection != null) { SelectionBar(app) } else TopBar(app, app.u("ডায়েরি", "Diary"), page.fromStats) { Tool("diaryOptions", "settings", app.u("ডায়েরির পছন্দ", "Diary preferences")) { app.diaryOptions() } }
        androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f).testTag("diary"), page.list, PaddingValues(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 56.dp + bottom())) {
            if (app.selection != null) { entries(app, app.memories(), null); return@LazyColumn }
            item(key = "month") {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Tool("month:-1", "left", app.u("আগের মাস", "Previous month")) { page.month = Text.addMonths(month, -1); page.cursorDay = "" }
                    Row(Modifier.heightIn(min = 44.dp).press("jumpMonth", app.u("তারিখ বাছুন", "Go to date")) { app.pickDate(app.u("তারিখ বাছুন", "Go to date"), page.cursorDay.ifEmpty { if (page.month.isEmpty()) app.today else page.month }, required = true) { app.showDate(it) } }.padding(horizontal = 6.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { T(app.long(month, "month"), 19f, weight = 600, face = Face.SERIF); Icon("down", 16f) }
                    Tool("month:1", "right", app.u("পরের মাস", "Next month")) { page.month = Text.addMonths(month, 1); page.cursorDay = "" }
                }
                T(if (days.isEmpty()) app.u("এই মাসে এখনও লেখা নেই", "Nothing written this month yet") else activity(app, days), 13f, Modifier.fillMaxWidth().padding(bottom = 6.dp), color = tone("sub"), align = TextAlign.Center)
                MonthGrid(month, app.prefs.week, app.weekdays()) { day -> DayCell(app, day, days[day].orEmpty(), page.cursorDay == day) }
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Primary("today", app.u("নতুন পাতা", "New page"), "pen") { app.startEntry() }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { Icon("flame", 21f, tone("accent")); T(app.q(app.streak().first) + app.u(" দিন টানা", " day streak"), 16f, color = tone("accent")) }
                }
            }
            item(key = "prompt") { Insight(app.u("আজকের ভাবনা", "Daily prompt")) { val own = active.firstOrNull { it.book == app.prefs.book && app.noteDay(it) == app.today }?.prompt ?: -1; T(app.prompt(if (own >= 0) own else app.promptOf(app.today)), app.prefs.size.toFloat(), face = Face.BODY, line = app.prefs.spacing.toFloat()) } }
            item(key = "moods") { Insight(app.u("মনের ওঠানামা", "Monthly moods")) { MoodChart(app, month, active) } }
            item(key = "memories") {
                Insight(app.u("এই দিনে", "On this day")) {
                    val memories = app.memories()
                    if (memories.isEmpty()) T(app.u("আগের বছরগুলোর এই দিনের স্মৃতি এখানে ফিরে আসবে।", "Memories from this date in previous years will appear here."), 14.5f, color = tone("sub")) else memories.forEachIndexed { i, n -> NoteRow(app, n, compact = true, last = i == memories.lastIndex) }
                }
                SRow("collection:capsules", "mail", app.u("সময়ের খাম", "Time capsules"), app.countIn("capsules"), last = true) { app.collection("capsules") }
            }
        }
    }
}

fun activity(app: Diary, days: Map<String, List<Note>>): String {
    val count = days.values.sumOf { it.size }
    val words = days.values.sumOf { list -> list.sumOf { it.words } }
    return listOf(app.q(days.size) + app.u(" দিন", if (days.size == 1) " day" else " days"), app.entries(count), app.q(words) + app.u(" শব্দ", if (words == 1) " word" else " words")).joinToString(" · ")
}

private val moodColors = listOf("#364e73", "#844126", "#8c6926", "#2f5f66", "#3e5f42")

@Composable
private fun DayCell(app: Diary, day: String, notes: List<Note>, chosen: Boolean) {
    val today = day == app.today
    val words = notes.sumOf { it.words }
    val mood = notes.firstOrNull { it.mood != 0 }?.mood ?: 0
    val heat = tone("heat")
    val accent = tone("accent")
    val dot = if (mood == 0) accent else hex(moodColors[mood - 1])
    val paper = tone("paper")
    val label = listOf(app.long(day), if (notes.isEmpty()) "" else if (notes.size > 1) app.entries(notes.size) else app.title(notes[0]), if (mood != 0) app.mood(mood) else "").filter { it.isNotEmpty() }.joinToString(", ")
    Box(Modifier.fillMaxWidth().height(52.dp).press("day:$day", label, soft = false) {
        app.showDate(day)
        if (notes.isEmpty()) app.startEntry(day) else if (notes.size == 1 && notes[0].book == app.prefs.book) app.openNote(notes[0].id) else app.go(Page("collection", kind = "date", date = day))
    }.padding(horizontal = 2.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.widthIn(max = 48.dp).fillMaxSize().drawBehind {
            val r = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx())
            if (notes.isNotEmpty()) {
                drawRoundRect(heat, cornerRadius = r, alpha = min(.5f, .11f + words / 330f))
                val y = size.height - 8.dp.toPx()
                for (dx in if (notes.size > 1) listOf(-5f, 5f) else listOf(0f)) { drawCircle(paper, 4.5.dp.toPx(), Offset(size.width / 2 + dx.dp.toPx(), y)); drawCircle(dot, 3.dp.toPx(), Offset(size.width / 2 + dx.dp.toPx(), y)) }
            }
            if (today) drawRoundRect(accent, cornerRadius = r, style = Stroke(1.5.dp.toPx())) else if (chosen) drawRoundRect(accent, cornerRadius = r, style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))))
        }, contentAlignment = Alignment.Center) { T(app.q(day.takeLast(2).toInt()), 16f, weight = if (today) 700 else 500, color = if (today) accent else tone("ink").copy(alpha = if (notes.isEmpty()) .82f else 1f)) }
    }
}

@Composable
private fun Insight(title: String, content: @Composable ColumnScope.() -> Unit) = Column(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 6.dp)) { Hairline(); T(title, 19f, Modifier.padding(top = 16.dp, bottom = 10.dp).semantics { heading() }, weight = 600, face = Face.SERIF); content() }

/** `Ra`. */
@Composable
private fun MoodChart(app: Diary, month: String, notes: List<Note>) {
    val points = notes.filter { it.mood != 0 && app.noteDay(it).startsWith(month.take(7)) }.map { app.noteDay(it) to it.mood }.sortedBy { it.first }
    if (points.isEmpty()) { Notice(app.u("এই মাসে এখনও মনের অবস্থা লেখা হয়নি।", "No moods recorded this month yet.")); return }
    val days = Text.between(month, Text.addMonths(month, 1))
    val line = tone("line")
    val accent = tone("accent")
    val paper = tone("paper")
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(350f / 144f).semantics { contentDescription = points.joinToString(", ") { app.long(it.first, "short") + ": " + app.mood(it.second) } }) {
        val k = maxWidth.value / 350f
        fun x(day: Int) = 35 + (day - 1) * 300f / (days - 1)
        fun y(mood: Int) = 131 - mood * 23f
        Canvas(Modifier.fillMaxSize()) {
            scale(size.width / 350f, size.width / 350f, Offset.Zero) {
                for (m in 1..5) drawLine(line, Offset(28f, y(m)), Offset(341f, y(m)), 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 4f)))
                val path = Path()
                points.forEachIndexed { i, (day, m) -> val p = Offset(x(day.takeLast(2).toInt()), y(m)); if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y) }
                drawPath(path, accent, style = Stroke(2f, join = StrokeJoin.Round))
                points.forEach { (day, m) -> val p = Offset(x(day.takeLast(2).toInt()), y(m)); drawCircle(accent, 3.8f, p); drawCircle(paper, 4.4f, p, style = Stroke(1.5f)) }
            }
        }
        for (m in 1..5) MoodFace(Generated.MOODS.first { it.id == listOf("", "sad", "anxious", "neutral", "happy", "joyful")[m] }, 16f * k, tone("sub"), Modifier.offset(x = (4 * k).dp, y = ((y(m) - 8) * k).dp))
        for (d in listOf(1, 5, 10, 15, 20, 25, days)) T(app.q(d), 11f * k, Modifier.offset(x = ((x(d) - 10) * k).dp, y = (126 * k).dp).width((20 * k).dp), color = tone("sub"), align = TextAlign.Center, line = 1.2f)
    }
}

/** `tc`: totals, the year at a glance, tags, moods and hours. */
@Composable
fun StatsScreen(app: Diary) {
    val page = app.page
    val lib = app.lib()
    val year = if (page.year == 0) app.today.take(4).toInt() else page.year
    val notes = remember(lib, app.today, app.opened) { lib.notes.filter(app::active) }
    val (streak, longest) = remember(notes) { app.streak() }
    Column(Modifier.fillMaxSize()) {
        TopBar(app, app.u("পরিসংখ্যান", "Insights"), false)
        LazyColumn(Modifier.weight(1f).testTag("stats"), page.list, PaddingValues(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 56.dp + bottom())) {
            item(key = "totals") {
                listOf(notes.size to app.u("মোট লেখা", "Entries"), notes.sumOf { it.words } to app.u("মোট শব্দ", "Words"), streak to app.u("টানা লিখছেন (দিন)", "Current streak (days)"), longest to app.u("দীর্ঘতম ধারা (দিন)", "Longest streak (days)")).chunked(2).forEach { row -> Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 6.dp), Arrangement.spacedBy(16.dp)) { row.forEach { (n, label) -> Column(Modifier.weight(1f)) { T(app.q(n), 32f, weight = 500, color = tone("accent2"), face = Face.SERIF, line = 1.2f); T(label, 13.5f, color = tone("sub")) } } } }
            }
            item(key = "year") {
                Column(Modifier.padding(top = 20.dp)) {
                    Hairline()
                    Row(Modifier.fillMaxWidth().padding(top = 16.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Tool("year:-1", "left", app.u("আগের বছর", "Previous year")) { page.year = year - 1 }
                        T(app.q(year) + " · " + app.u("লেখার দিনপঞ্জি", "Writing days"), 19f, weight = 600, face = Face.SERIF, lines = 1)
                        Tool("year:1", "right", app.u("পরের বছর", "Next year")) { page.year = year + 1 }
                    }
                    YearMap(app, year, notes)
                }
            }
            item(key = "tags") { Insight(app.u("বেশি ব্যবহার করা ট্যাগ", "Most used tags")) { Bars(app, lib.tags.map { t -> Bar("#" + t.name, notes.count { t.id in it.tags }, hex(t.color), null, "tagList:${t.id}") { app.go(Page("collection", kind = "tag", tag = t.id)) } }.filter { it.count > 0 }.sortedByDescending { it.count }.take(6)) } }
            item(key = "moods") { Insight(app.u("মনের অবস্থা", "Mood distribution")) { Bars(app, (1..5).map { m -> Bar(app.mood(m), notes.count { it.mood == m }, hex(moodColors[m - 1]), Generated.MOODS.first { it.id == listOf("", "sad", "anxious", "neutral", "happy", "joyful")[m] }, "insightFilter:mood:$m") { app.searchFrom(Filters(mood = "$m"), fromStats = true) } }) } }
            item(key = "hours") { Insight(app.u("কখন বেশি লিখছেন", "Most active time")) { val counts = IntArray(4); notes.forEach { counts[app.dayPart(it)]++ }; Bars(app, app.dayParts().mapIndexed { i, label -> Bar(label, counts[i], null, null, "insightFilter:period:$i") { app.searchFrom(Filters(period = "$i"), fromStats = true) } }) }; Notice(app.u("খোলা খাতার সক্রিয় লেখাগুলো নিয়ে এই হিসাব।", "Based on active entries in unlocked notebooks.")) }
        }
    }
}

private class Bar(val label: String, val count: Int, val color: Color?, val face: Generated.Face?, val act: String, val onClick: () -> Unit)

@Composable
private fun Bars(app: Diary, bars: List<Bar>) {
    if (bars.none { it.count > 0 }) { T(app.u("এখনও কোনো তথ্য নেই।", "No data yet."), 14.5f, color = tone("sub")); return }
    val top = max(1, bars.maxOf { it.count })
    bars.forEach { bar ->
        Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).then(if (bar.count > 0) Modifier.press(bar.act, bar.label, onClick = bar.onClick) else Modifier), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            Row(Modifier.weight(.39f), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { if (bar.face != null) MoodFace(bar.face, 16f, tone("sub")); T(bar.label, 14f, lines = 1) }
            Box(Modifier.weight(.5f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(tone("soft"))) { Box(Modifier.fillMaxHeight().fillMaxWidth(bar.count.toFloat() / top).background(bar.color ?: tone("accent"), RoundedCornerShape(4.dp))) }
            T(app.q(bar.count), 13.5f, Modifier.width(32.dp), weight = 600, color = tone("sub"), align = TextAlign.End)
            if (bar.count > 0) Icon("right", 15f, tone("accent")) else Spacer(Modifier.width(15.dp))
        }
    }
}

/** `Po`: a year of days, week by week. */
@Composable
private fun YearMap(app: Diary, year: Int, notes: List<Note>) {
    val start = "$year-01-01"
    val days = remember(notes, year) { notes.filter { app.noteDay(it).startsWith("$year-") }.groupBy { app.noteDay(it) } }
    val lead = (7 + Text.weekday(start) - app.prefs.week) % 7
    val length = Text.between(start, "${year + 1}-01-01")
    val soft = tone("soft")
    val green = tone("green")
    val scroll = app.page.heat
    val density = LocalDensity.current
    LaunchedEffect(year, scroll.maxValue) { if (scroll.value < 0 || (scroll.value == 0 && scroll.maxValue in 1 until Int.MAX_VALUE && year == app.today.take(4).toInt())) scroll.scrollTo(with(density) { ((lead + Text.between(start, app.today)) / 7 * 14 - 200).coerceAtLeast(0).dp.toPx().roundToInt() }) }
    T(activity(app, days), 13f, Modifier.fillMaxWidth(), color = tone("sub"), align = TextAlign.Center)
    Box(Modifier.fillMaxWidth().padding(top = 10.dp).horizontalScroll(scroll)) {
        val weeks = (lead + length + 6) / 7
        Canvas(Modifier.padding(top = 44.dp).size((weeks * 14).dp, 98.dp)) {
            val cell = 11.dp.toPx()
            val step = 14.dp.toPx()
            for (i in 0 until length) {
                val at = Offset((lead + i) / 7 * step, (lead + i) % 7 * step)
                drawRoundRect(soft, at, Size(cell, cell), androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
                val words = days[Text.plus(start, i)]?.sumOf { it.words } ?: continue
                drawRoundRect(green, at, Size(cell, cell), androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()), alpha = min(1f, .23f + kotlin.math.sqrt(words / 280f)))
            }
        }
        val names = if (app.en) Text.monthsEn.map { it.take(3) } else listOf("জানু", "ফেব্রু", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টে", "অক্টো", "নভে", "ডিসে")
        for (m in 0..11) {
            val date = Text.addMonths(start, m)
            Row(Modifier.offset(x = ((lead + Text.between(start, date)) / 7 * 14).dp).heightIn(min = 44.dp).width(54.dp).press("insightMonth:$date", app.long(date, "month")) { app.go(Page("diary", month = date, fromStats = true)) }, verticalAlignment = Alignment.CenterVertically) { T(names[m], 13f, weight = 600, color = tone("accent"), lines = 1); Icon("right", 12f, tone("accent")) }
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(10.dp, Alignment.End), Alignment.CenterVertically) {
        T(app.u("কম", "Less"), 13.5f, color = tone("sub"))
        for (i in 0..4) Box(Modifier.size(11.dp).background(mixSrgb(soft, green, i * .25f), RoundedCornerShape(2.dp)))
        T(app.u("বেশি", "More"), 13.5f, color = tone("sub"))
    }
}
