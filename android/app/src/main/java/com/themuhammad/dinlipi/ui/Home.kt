package com.themuhammad.dinlipi.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.themuhammad.dinlipi.app.*
import com.themuhammad.dinlipi.core.Moment
import com.themuhammad.dinlipi.ui.home.Hero
import com.themuhammad.dinlipi.ui.home.Masthead
import com.themuhammad.dinlipi.ui.kit.*
import com.themuhammad.dinlipi.ui.theme.Paths
import kotlin.math.min
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** `cr()`: the quill of the brand. */
@Composable
fun Quill(size: Float, color: Color = tone("accent"), modifier: Modifier = Modifier) = Canvas(modifier.size(size.dp)) {
    val k = this.size.height / 52f
    translate((this.size.width - 48 * k) / 2, 0f) { scale(k, k, Offset.Zero) {
        drawPath(Paths.get("M7 45C12 31 24 19 37 9 23 17 16 25 10 32 13 20 18 14 23 11L22 17 26 9C32 6 40 3 46 2L40 15 31 20 39 18C37 23 31 29 24 31L19 31 22 33 13 36 8 47Z"), color)
        drawPath(Paths.get("M2 47Q11 42 23 43T43 41Q32 46 23 45T2 49Z"), color)
    } }
}

@Composable
private fun SectionHead(icon: String, title: String, top: Float, bottom: Float, action: @Composable () -> Unit) = Row(Modifier.fillMaxWidth().padding(top = top.dp, bottom = bottom.dp).heightIn(min = 44.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Icon(icon, 21f, tone("accent"), stroke = 1.7f); T(title, 20f, Modifier.semantics { heading() }, weight = 600, face = Face.HEAD, line = 1.5f, lines = 1) }
    Flourish(Modifier.weight(1f))
    action()
}

/** `Bc`: clock, shelf, recent entries and collections. The river itself is the last step of the port. */
@Composable
fun HomeScreen(app: Diary, moment: Moment) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val width = maxWidth.value
    val height = maxHeight.value
    val edge = (width * .0535f).coerceIn(18f, 36f)
    val rows = remember(app.library, app.today, app.opened) { app.rows() }
    Column(Modifier.fillMaxSize()) {
        if (app.selection != null) SelectionBar(app) else Masthead(app.en, width, height, app.prefs.motion && !app.prefs.reduce, onMenu = { app.openMenu() }, onSearch = { app.nav("search") })
        Column(Modifier.weight(1f).verticalScroll(app.page.scroll).testTag("home")) {
            if (app.selection == null) {
                Hero(moment, app.clockPrefs, width, height, app.heroSlide) { app.heroSlide = it }
                Column(Modifier.padding(horizontal = edge.dp)) {
                    SectionHead("read", app.u("আমার খাতা", "My notebooks"), 15f, 14f) { Act("bookForm", app.u("নতুন খাতা", "New notebook"), "add", size = 15.5f) { app.bookForm() } }
                }
                Shelf(app, width, edge)
            }
            Column(Modifier.padding(horizontal = edge.dp)) {
                if (app.selection == null) SectionHead("clock", app.u("সাম্প্রতিক লেখা", "Recent entries"), 25f, 4f) {
                    if (rows.isNotEmpty()) Act("collection:all", app.u("সব দেখুন", "View all"), after = "right", size = 15.5f) { app.collection("all") } else Act("today", app.u("নতুন পাতা", "New page"), "pen", size = 15.5f) { app.startEntry() }
                }
                if (rows.isEmpty()) Empty("notebook", app.u("এখনও কোনো লেখা নেই", "No entries yet")) { T(app.u("লেখা শুরু করতে একটি খাতা খুলে ‘লিখতে বসুন’ চাপুন।", "Open a notebook and choose Start writing to add your first entry."), 14.5f, color = tone("sub"), align = TextAlign.Center) }
                rows.forEachIndexed { i, note -> key(note.id) { NoteRow(app, note, compact = true, last = i == rows.lastIndex) } }
                if (app.selection == null) Column(Modifier.padding(top = 24.dp)) {
                    Hairline()
                    Spacer(Modifier.height(10.dp))
                    app.collections().filter { it.first in listOf("stars", "capsules", "archive", "trash") }.sortedBy { listOf("stars", "capsules", "archive", "trash").indexOf(it.first) }.forEach { (id, icon, name) ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).press("collection:$id", name, shrink = false) { app.collection(id) }.padding(horizontal = 2.dp, vertical = 11.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Icon(icon, 18f, tone("accent")); T(name, 15f, Modifier.weight(1f), color = tone("sub")); T(app.countIn(id), 16f, color = tone("sub")) }
                        Hairline()
                    }
                }
                Spacer(Modifier.height(38.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()))
            }
        }
    }
}

/** `bookShelf`: four covers to a page. */
@Composable
private fun Shelf(app: Diary, width: Float, edge: Float) {
    val scope = rememberCoroutineScope()
    val books = app.lib().books
    val pages = books.chunked(4)
    val inner = width - 2 * edge
    val gap = if (width <= 420) width * .062f else (width * .07f).coerceIn(26f, 40f)
    val inset = width * if (width <= 420) .01f else .0155f
    val columns = if (width > 690) 4 else 2
    val cover = min(210f, (inner - 2 * inset - gap * (columns - 1)) / columns)
    var opening by remember { mutableStateOf("") }
    val pager = rememberPagerState(app.shelf.coerceIn(0, pages.lastIndex)) { pages.size }
    LaunchedEffect(app.shelf, pages.size) { if (pager.currentPage != app.shelf) pager.scrollToPage(app.shelf.coerceIn(0, pages.lastIndex)) }
    LaunchedEffect(pager.settledPage) { app.shelf = pager.settledPage }
    HorizontalPager(pager, Modifier.fillMaxWidth().testTag("shelf"), beyondViewportPageCount = 1, verticalAlignment = Alignment.Top, key = { pages.getOrNull(it)?.firstOrNull()?.id ?: it }) { index ->
        Column(Modifier.fillMaxWidth().padding(horizontal = edge.dp).padding(top = 2.dp, bottom = 22.dp), Arrangement.spacedBy(32.dp), Alignment.CenterHorizontally) {
            pages.getOrNull(index).orEmpty().chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap.dp)) {
                    row.forEach { book ->
                        val shut = book.isPrivate && !app.open(book.id)
                        val count = app.entries(app.lib().notes.count { it.book == book.id && app.active(it) })
                        Volume(app, book, count, shut, cover, opening = opening == book.id, modifier = Modifier.press("openBook:${book.id}", book.name + ", " + if (shut) app.u("তালাবদ্ধ", "Locked") else count, soft = false) {
                            if (opening.isEmpty()) app.withBook(book.id) {
                                val enter = { app.go(Page("collection", kind = "book", id = book.id)) }
                                if (app.prefs.reduce || shut) enter() else { opening = book.id; scope.launch { delay(290); if (app.sheets.isEmpty() && app.page.page == "home") enter(); opening = "" } }
                            }
                        })
                    }
                }
            }
        }
    }
    if (pages.size > 1) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        val at = pager.currentPage
        Tool("shelfStep:-1", "left", app.u("আগের খাতাগুলো", "Previous notebooks"), color = tone("accent"), size = 18f, enabled = at > 0) { scope.launch { pager.animateScrollToPage(at - 1) } }
        T("${app.q(at + 1)} / ${app.q(pages.size)}", 15f, Modifier.widthIn(min = 42.dp), weight = 500, color = tone("sub"), align = TextAlign.Center, line = 1.4f)
        Tool("shelfStep:1", "right", app.u("পরের খাতাগুলো", "Next notebooks"), color = tone("accent"), size = 18f, enabled = at < pages.lastIndex) { scope.launch { pager.animateScrollToPage(at + 1) } }
    }
}
