package com.themuhammad.dinlipi

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.themuhammad.dinlipi.app.*
import com.themuhammad.dinlipi.data.Library
import com.themuhammad.dinlipi.data.Note
import com.themuhammad.dinlipi.data.RichDoc
import com.themuhammad.dinlipi.data.Schema
import java.io.File
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The real app on an Android emulator: touches, the keyboard connection, files and restarts.
 * Tags are the web app's `data-act` names, so a failing name can be looked up in PARITY.md.
 */
@RunWith(AndroidJUnit4::class)
class PhoneTest {
    @get:Rule val rule = createEmptyComposeRule()
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val holder get() = context as DinlipiApplication
    private val app get() = holder.diary
    private lateinit var scenario: ActivityScenario<MainActivity>

    private fun <T> main(block: () -> T): T { var out: Result<T>? = null; InstrumentationRegistry.getInstrumentation().runOnMainSync { out = runCatching(block) }; return out!!.getOrThrow() }
    private fun until(what: String, ms: Long = 8000, check: () -> Boolean) { val end = System.currentTimeMillis() + ms; while (!main(check)) { if (System.currentTimeMillis() > end) fail("Timed out: $what"); Thread.sleep(50) }; if (::scenario.isInitialized) rule.waitForIdle() }
    private fun untilShown(name: String, ms: Long = 60_000) { val end = System.currentTimeMillis() + ms; while (!exists(name)) { if (System.currentTimeMillis() > end) fail("Not shown: $name"); Thread.sleep(100) }; rule.waitForIdle() }

    /** Stands in for the file picker, the share sheet and the printer. */
    private inner class Desk : Platform {
        var file: Pair<String, ByteArray>? = null
        var shared = ""
        var printed = 0
        var opened = ""
        var calls = 0
        var backup: String? = null
        override fun pickPhoto(camera: Boolean, result: (Uri) -> Unit) { calls++; result(picture()) }
        override fun createFile(name: String, mime: String, bytes: ByteArray, done: (Boolean) -> Unit) { calls++; file = name to bytes; done(true) }
        override fun openBackup(result: (String?) -> Unit) { calls++; result(backup) }
        override fun share(title: String, text: String): Boolean { calls++; shared = text; return true }
        override fun copy(text: String) { calls++ }
        override fun print(title: String, notes: List<Note>) { calls++; printed = notes.size }
        override fun browse(url: String) { calls++; opened = url }
    }
    private val desk = Desk()

    private fun picture(): Uri {
        val file = File(context.cacheDir, "test.png")
        Bitmap.createBitmap(1800, 1200, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(60, 120, 160)) }.let { b -> file.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        return Uri.fromFile(file)
    }

    @Before
    fun start() {
        main { File(context.filesDir, "library").deleteRecursively(); context.getSharedPreferences("dinlipi", 0).edit().clear().commit(); holder.reload() }
        until("boot") { app.ready }
        main { app.setPrefs { it.copy(motion = false, reduce = true, seconds = false, haptic = false) } }
        scenario = ActivityScenario.launch(MainActivity::class.java)
        main { app.platform = desk }
        rule.waitForIdle()
    }
    @After fun stop() { main { app.platform = null }; if (::scenario.isInitialized) scenario.close() }

    private fun seed() {
        val text = InstrumentationRegistry.getInstrumentation().context.assets.open("reference-library.json").use { it.readBytes().toString(Charsets.UTF_8) }
        val library = Library.from(Schema.normalize(Json.parseToJsonElement(text)))
        if (main { app.locked }) { main { app.scope.launch { app.unlock("") } }; until("shown again") { !app.locked } }
        main { app.preview(library.copy(prefs = library.prefs.copy(motion = false, reduce = true, seconds = false, haptic = false))) ; app.closeEditor(); app.closeSheets(); app.endSelection(); app.closeMenu(); app.query = ""; app.filters = Filters(); app.shelf = 0; app.go(Page("home"), push = false) }
        rule.waitForIdle()
    }

    private fun tag(name: String) = rule.onNodeWithTag(name)
    private fun exists(name: String) = rule.onAllNodesWithTag(name).fetchSemanticsNodes().isNotEmpty()
    private fun tap(name: String) { try { tag(name).performScrollTo() } catch (_: AssertionError) { }; tag(name).performTouchInput { click() }; rule.waitForIdle() }
    private fun write(name: String, text: String) { tag(name).performTextClearance(); tag(name).performTextInput(text); rule.waitForIdle() }
    private fun where() = main { listOf(app.page, app.trail.size, app.sheets.size, app.menu, app.selection, app.revealed, app.editor, app.editor?.mode, app.editor?.findOpen) }
    /** The phone's back gesture. With the keyboard open the first one only closes the keyboard. */
    private fun back() {
        val before = where()
        repeat(3) {
            InstrumentationRegistry.getInstrumentation().uiAutomation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)
            val end = System.currentTimeMillis() + 2500
            while (System.currentTimeMillis() < end) { if (where() != before) { rule.waitForIdle(); return }; Thread.sleep(50) }
        }
        fail("Back did nothing at $before")
    }
    private fun saved() = until("saved") { !app.saving && app.editor?.dirty != true && app.saveError.isEmpty() }
    private fun shot(name: String) {
        rule.waitForIdle(); Thread.sleep(450)
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        File(context.getExternalFilesDir("shots"), "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    // The keyboard's own way into the text: an InputConnection, as Gboard or Ridmik use it.
    private var keys: InputConnection? = null
    private fun keyboard(): InputConnection { val c = main { app.editor!!.area!!.requestFocus(); app.editor!!.area!!.onCreateInputConnection(EditorInfo())!! }; keys = c; return c }
    private fun type(text: String) { val c = keys ?: keyboard(); main { c.commitText(text, 1) }; rule.waitForIdle() }
    /** Letter by letter through the composing region, like a Bengali keyboard. */
    private fun compose(text: String) { val c = keys ?: keyboard(); main { for (i in 1..text.length) c.setComposingText(text.substring(0, i), 1); c.finishComposingText() }; rule.waitForIdle() }
    private fun rub(times: Int = 1) { val c = keys ?: keyboard(); repeat(times) { main { c.deleteSurroundingText(1, 0) } }; rule.waitForIdle() }
    private fun select(from: Int, to: Int) { main { app.editor!!.area!!.setSelection(from, to) }; rule.waitForIdle() }
    private fun html(): String = main { app.editor!!.area!!.html() }
    private fun page(book: String = "journal") { seed(); main { app.go(Page("collection", kind = "book", id = book)); app.edit(app.newNote(book, day = app.today), "edit") }; keys = null; rule.waitForIdle() }

    // ---- the first goal: menu, notebooks, lists, editor, saving, search ----

    @Test
    fun menuOpensEveryPage() {
        for ((id, title) in listOf("diary" to "ডায়েরি", "search" to "খুঁজুন", "stats" to "পরিসংখ্যান", "settings" to "সেটিংস")) {
            tap("menu"); if (id == "diary") shot("menu")
            tap("nav:$id")
            tag("title").assertTextEquals(title)
            tap("menu"); tap("nav:home")
            assertTrue(exists("shelf"))
        }
        tap("menu"); tap("menuClose"); assertFalse(main { app.menu })
        tap("menu"); back(); assertFalse("system back closes the menu", main { app.menu })
        tap("nav:search"); back(); assertTrue("system back leaves the page", exists("shelf"))
    }

    @Test
    fun writeSaveCloseFindAndRestart() {
        tap("openBook:journal")
        tag("title").assertTextEquals("আমার ডায়েরি")
        tap("new"); tap("template:blank")
        write("noteTitle", "নদীর ধারে বিকেল")
        compose("আজ"); type(" "); compose("বিকেলে"); type(" অনেকক্ষণ হাঁটলাম।"); type("\n"); type("ফিরে এসে এক কাপ চা।")
        assertEquals("আজ বিকেলে অনেকক্ষণ হাঁটলাম।<div>ফিরে এসে এক কাপ চা।</div>", html())
        saved()
        shot("editor")
        back()
        rule.onNodeWithText("নদীর ধারে বিকেল").assertExists()
        tag("resultCount").assertTextEquals("১টি লেখা")
        shot("book")
        back()
        rule.onNodeWithText("নদীর ধারে বিকেল").performScrollTo().assertExists()
        // A new process reads the same file.
        main { holder.reload() }
        until("boot again") { app.ready }
        assertEquals("নদীর ধারে বিকেল", main { app.lib().notes.single().title })
        assertEquals("আজ বিকেলে অনেকক্ষণ হাঁটলাম।\nফিরে এসে এক কাপ চা।", main { app.lib().notes.single().plain })
        scenario.recreate(); main { app.platform = desk }; rule.waitForIdle()
        tap("nav:search")
        write("query", "বিকেলে হাঁটলাম")
        rule.mainClock.advanceTimeBy(400); rule.waitForIdle()
        tag("resultCount").assertTextEquals("১টি লেখা")
        shot("search")
        val id = main { app.lib().notes.single().id }
        tap("openNote:$id")
        tag("readtitle").assertExists()
        tag("findCount").assertExists()
        shot("reader")
        tap("findPage:close"); tap("mode:edit"); keys = null
        main { app.editor!!.area!!.setSelection(app.editor!!.area!!.length()) }
        type("\nশেষ।"); saved()
        back(); back()
        assertTrue(main { app.lib().notes.single().plain.endsWith("শেষ।") })
        write("query", "নেই এমন শব্দ"); rule.mainClock.advanceTimeBy(400); rule.waitForIdle()
        assertTrue(exists("empty"))
        tap("clearQuery"); rule.mainClock.advanceTimeBy(400); rule.waitForIdle()
        tag("resultCount").assertExists()
    }

    @Test
    fun blankPagesAreNotKept() {
        tap("openBook:journal"); tap("new"); tap("template:blank")
        type("ক"); saved(); assertEquals(1, main { app.lib().notes.size })
        rub(); saved(); back()
        assertEquals(0, main { app.lib().notes.size })
    }

    @Test
    fun enterAndBackspaceFollowTheWebRules() {
        page(); main { app.format("todo") }
        type("দুধ"); type("\n"); type("ডিম"); type("\n"); type("\n"); type("শেষ")
        assertEquals("[ ] দুধ\n[ ] ডিম\nশেষ", RichDoc.plain(html()))
        page(); main { app.format("insertOrderedList") }
        type("এক"); type("\n"); type("দুই"); type("\n"); type("\n"); type("পরে")
        assertTrue(html(), html().contains("<ol><li>এক</li><li>দুই</li></ol><div>পরে</div>"))
        page(); main { app.format("quote") }
        type("উক্তি"); type("\n"); type("\n"); type("সাধারণ")
        assertTrue(html(), html().endsWith("</blockquote><p>সাধারণ</p>"))
        page(); main { app.format("h1") }
        type("শিরোনাম"); type("\n"); type("লেখা")
        assertEquals("<h1>শিরোনাম</h1><p>লেখা</p>", html())
        page(); main { app.format("sticky") }
        type("চিরকুট"); type("\n"); type("বাইরে")
        assertEquals("<p data-deco=\"sticky-yellow\">চিরকুট</p><p>বাইরে</p>", html())
        page(); main { app.format("todo") }; rub(); type("ক")
        assertEquals("backspace first removes the checkbox", "<div>ক</div>", html())
        page(); type("ক"); main { app.format("divider") }; type("খ")
        assertEquals("ক<hr><p>খ</p>", html())
        select(4, 4); rub()
        assertEquals("backspace after a divider removes it", "ক<p>খ</p>", html())
    }

    @Test
    fun everyToolChangesTheText() {
        val expected = linkedMapOf(
            "bold" to "<b>", "italic" to "<i>", "underline" to "<u>", "strikeThrough" to "<strike>", "h1" to "<h1>", "h2" to "<h2>", "h3" to "<h3>", "quote" to "<blockquote>",
            "insertUnorderedList" to "<ul>", "insertOrderedList" to "<ol>", "todo" to "data-tick", "justifyCenter" to "text-align:center", "justifyRight" to "text-align:right",
            "indent" to "margin-left:1.5em", "sticky" to "sticky-yellow", "clip" to "data-deco=\"clip\"", "divider" to "<hr>", "washi" to "washi-pink",
        )
        for ((tool, piece) in expected) {
            page(); type("কলম")
            select(0, 3)
            tap("format:$tool")
            assertTrue("$tool: ${html()}", html().contains(piece))
            if (tool in listOf("bold", "italic", "underline", "strikeThrough", "h1", "h2", "h3", "quote", "insertUnorderedList", "insertOrderedList", "todo", "clip")) {
                select(0, 3); tap("format:$tool")
                assertFalse("$tool again: ${html()}", html().contains(piece))
            }
        }
        page(); type("কলম"); select(0, 3); tap("format:bold"); tap("format:removeFormat"); assertEquals("<p>কলম</p>", html())
        page(); type("কলম"); select(0, 3); tap("format:h2"); tap("format:paragraph"); type("খাতা"); assertEquals("<h2>কলম</h2><p>খাতা</p>", html())
        page(); type("কলম"); select(0, 3); tap("format:indent"); tap("format:outdent"); assertFalse(html().contains("margin"))
        page(); type("কলম"); select(0, 3); tap("format:justifyRight"); tap("format:justifyLeft"); assertFalse(html().contains("text-align"))
        page(); type("কলম"); select(0, 3); tap("format:color"); tap("tone:3"); tap("submit"); assertTrue(html(), html().contains("color:#1d4d5e"))
        page(); type("কলম"); select(0, 3); tap("format:highlight"); tap("tone:0"); tap("submit"); assertTrue(html(), html().contains("background-color:rgb(230, 207, 149)"))
        page(); type("কলম"); select(0, 3); tap("format:link"); write("url", "https://example.com"); tap("submit"); assertTrue(html(), html().contains("<a href=\"https://example.com/\""))
        select(1, 1); tap("format:link"); tap("unlink"); assertFalse(html(), html().contains("<a "))
        // Typing after switching bold on, without a selection.
        page(); type("ক "); tap("format:bold"); type("মোটা"); tap("format:bold"); type(" সরু"); assertEquals("ক <b>মোটা</b> সরু", html())
        // Undo and redo.
        page(); type("এক"); saved(); Thread.sleep(1000); type(" দুই"); saved()
        tap("format:undo"); assertEquals("এক", html()); tap("format:redo"); assertEquals("এক দুই", html())
        tap("formats"); shot("tools"); tap("format:insertUnorderedList").also { assertTrue(html().contains("<ul>")) }
    }

    @Test
    fun photosMoodPromptArtAndModes() {
        page(); type("ছবি")
        tap("format:image"); tap("photoChoose:gallery")
        until("photo sheet") { app.sheets.isNotEmpty() }
        write("caption", "নীল নদী"); tap("submit"); saved()
        assertTrue(html(), html().contains("<figcaption>নীল নদী</figcaption>"))
        assertTrue(main { app.lib().photos.size == 1 && app.lib().photos.values.first().text().startsWith("data:image/jpeg;base64,") })
        shot("editor-photo")
        main { app.viewer(com.themuhammad.dinlipi.data.Obj.Image(app.editor!!.note.photos[0], "", "নীল নদী"), app.editor!!.area!!.text.indexOf('\uFFFC')) }; rule.waitForIdle()
        tap("caption"); write("caption", "সন্ধ্যার নদী"); tap("submit"); assertTrue(html(), html().contains("সন্ধ্যার নদী"))
        main { app.viewer(com.themuhammad.dinlipi.data.Obj.Image(app.editor!!.note.photos[0], "", ""), app.editor!!.area!!.text.indexOf('\uFFFC')) }; rule.waitForIdle()
        tap("removeImg"); assertFalse(html(), html().contains("<img"))
        tap("mood"); tap("face:calm"); write("feeling", "শান্ত বিকেল"); tap("submit")
        assertEquals(4, main { app.editor!!.note.mood })
        tap("mood"); tap("clearMood"); assertEquals(0, main { app.editor!!.note.mood })
        val prompt = main { app.editor!!.note.prompt }; tap("shuffle"); assertTrue(main { app.editor!!.note.prompt } != prompt)
        tap("usePrompt"); assertTrue(html().contains("<blockquote>"))
        tap("extras"); write("thanks", "মা"); saved(); assertEquals("মা", main { app.editor!!.note.thanks })
        tap("deco"); if (exists("decoTab:pick")) tap("decoTab:pick"); tap("decoCat:river"); tap("decoAdd:nouka"); assertEquals("nouka", main { app.editor!!.note.deco!![0].m })
        shot("deco"); tap("decoFlip"); tap("decoTone:leaf"); tap("decoPos:50,50"); assertEquals(50.0, main { app.editor!!.note.deco!![0].x }, .01)
        tap("decoDup"); tap("decoDel"); tap("decoAuto"); assertEquals(null, main { app.editor!!.note.deco }); back()
        main { app.editor!!.scroll.let { } }
        tap("mode:focus"); assertEquals("focus", main { app.editor!!.mode }); back(); assertEquals("edit", main { app.editor!!.mode })
        tap("mode:read"); shot("reader-art"); tap("editMenu"); shot("page-menu"); tap("noteAction:style"); tap("paper"); tap("pick:grid"); assertEquals("grid", main { app.prefs.paper })
        tap("font"); tap("pick:tiro"); assertEquals("tiro", main { app.prefs.font }); back()
        while (main { app.sheets.isNotEmpty() }) back()
        tap("editMenu"); tap("noteAction:share"); assertTrue(desk.shared.contains("মা"))
        tap("editMenu"); tap("noteAction:export"); tap("downloadEntry:md"); assertTrue(String(desk.file!!.second).startsWith("# "))
        tap("editMenu"); tap("noteAction:export"); tap("downloadEntry:print"); assertEquals(1, desk.printed)
        // The pages the print service would get.
        val pdf = android.graphics.pdf.PdfDocument()
        val long = main { app.editor!!.note.copy(html = "<p>দীর্ঘ লেখা</p>".repeat(120)) }
        assertTrue(PrintedPages.render(pdf, app, listOf(main { app.editor!!.note }, long), android.graphics.Typeface.SERIF) >= 4)
        val file = File(context.cacheDir, "test.pdf"); file.outputStream().use { pdf.writeTo(it) }; pdf.close(); assertTrue(file.length() > 1000)
    }

    @Test
    fun notebooksAndFolders() {
        tap("bookForm"); write("name", "রান্নার খাতা"); tap("cover:alpona"); tap("markGroup"); tap("pick:food"); tap("emblem:coffee"); shot("book-form"); tap("submit")
        val id = main { app.lib().books.last().id }
        assertEquals("coffee", main { app.lib().books.last().icon })
        rule.waitForIdle(); shot("home"); tap("shelfStep:-1"); tap("shelfStep:1"); tap("openBook:$id")
        tap("bookMenu"); tap("newFolder"); write("name", "মিষ্টি"); tap("submit"); assertEquals("মিষ্টি", main { app.lib().book(id)!!.folders.single().name })
        tap("folderMenu"); tap("renameFolder"); write("name", "ঝাল"); tap("submit"); assertEquals("ঝাল", main { app.lib().book(id)!!.folders.single().name })
        tap("folderMenu"); tap("deleteFolder"); tap("submit"); assertTrue(main { app.lib().book(id)!!.folders.isEmpty() })
        tap("bookMenu"); tap("reorder:book-up"); assertEquals(3, main { app.lib().books.indexOfFirst { it.id == id } })
        tap("bookForm"); write("name", "রান্না"); tap("submit"); assertEquals("রান্না", main { app.lib().book(id)!!.name })
        tap("bookMenu"); tap("deleteBook"); tap("submit"); assertEquals(null, main { app.lib().book(id) })
        assertTrue(exists("shelf"))
    }

    @Test
    fun listFiling() {
        seed(); main { app.go(Page("collection", kind = "all")) }; rule.waitForIdle()
        fun reveal(id: String) { tag("openNote:$id").performTouchInput { swipeLeft(startX = centerX, endX = centerX - 420f) }; rule.waitForIdle(); assertEquals(id, main { app.revealed }) }
        reveal("ref1"); shot("swipe"); tap("quick:pin"); assertTrue(main { app.lib().note("ref1")!!.pin })
        reveal("ref3"); tap("quick:archive"); assertTrue(main { app.lib().note("ref3")!!.archived }); tap("undoAction"); assertFalse(main { app.lib().note("ref3")!!.archived })
        reveal("ref3"); tap("quick:trash"); assertTrue(main { app.lib().note("ref3")!!.trash > 0 })
        tap("collectionMenu"); tap("collection:trash"); tap("openNote:ref3"); tap("restoreOne"); assertEquals(0L, main { app.lib().note("ref3")!!.trash }); back()
        tag("openNote:ref1").performTouchInput { longClick() }; rule.waitForIdle(); assertEquals(setOf("ref1"), main { app.selection })
        tap("selectAll"); assertEquals(3, main { app.selection!!.size }); shot("selection")
        tap("multi"); tap("batch:star"); assertTrue(main { app.lib().notes.all { it.star } })
        tap("selectMode"); tap("openNote:ref2"); tap("multiMove"); tap("targetBook"); tap("pick:poems"); tap("submit"); assertEquals("poems", main { app.lib().note("ref2")!!.book })
        tap("sort"); tap("setSort:title"); assertEquals("title", main { app.prefs.sort })
        tap("layout"); tap("setLayout:tiles"); shot("tiles"); tap("layout"); tap("setLayout:timeline"); shot("timeline"); tap("layout"); tap("setLayout:list")
        tap("selectMode"); tap("openNote:ref2"); tap("multiDelete"); assertTrue(main { app.lib().note("ref2")!!.trash > 0 })
        tap("collectionMenu"); tap("collection:trash"); tap("collectionMenu"); tap("clearTrash"); tap("submit"); assertEquals(null, main { app.lib().note("ref2") })
    }

    @Test
    fun tagsFiltersAndCapsules() {
        seed(); tap("nav:search")
        tap("tags"); tap("tagForm"); write("name", "রেলগাড়ি"); tap("color:4"); tap("icon:plane"); tap("submit")
        val id = main { app.lib().tags.last().id }; assertEquals("রেলগাড়ি", main { app.lib().tag(id)!!.name })
        tap("addCats"); assertTrue(main { app.lib().tags.size > 15 }); back()
        main { app.openNote("ref1") }; rule.waitForIdle(); tap("editMenu"); tap("noteAction:meta"); tap("tag:$id"); tap("label:2"); tap("submit"); assertTrue(main { id in app.lib().note("ref1")!!.tags }); back()
        tap("filters"); shot("filters"); tap("tag"); tap("pick:$id"); tap("submit"); assertEquals(1, main { app.rows().size }); tap("removeFilter:tag"); assertEquals(3, main { app.rows().size })
        tap("filters"); tap("from"); tap("date:today"); tap("star"); tap("submit"); assertEquals(0, main { app.rows().size }); tap("resetFilters"); assertEquals(3, main { app.rows().size })
        main { app.go(Page("home"), push = false) }; rule.waitForIdle()
        tap("collection:capsules"); tap("letter"); write("letter", "এক বছর পরের আমাকে"); tap("submit")
        val letter = main { app.lib().notes.first { it.capsule.isNotEmpty() } }
        rule.onNodeWithText("তালাবদ্ধ চিঠি").assertExists(); tap("openNote:${letter.id}"); assertEquals(null, main { app.editor }); back()
    }

    @Test
    fun diaryStatsAndSettings() {
        seed(); main { app.nav("diary") }; rule.waitForIdle(); shot("diary")
        tap("month:-1"); tap("month:1"); tap("jumpMonth"); tap("shift:-1"); tap("date:today"); tap("day:${main { app.today }}")
        assertNotNull(main { app.editor }); type("আজকের পাতা"); saved(); back(); assertEquals(1, main { app.streak().first })
        tap("diaryOptions"); tap("week"); tap("pick:6"); tap("at"); write("hour", "৮"); tap("am"); tap("submit"); tap("submit")
        assertEquals("08:00", main { app.prefs.at }); assertEquals(6, main { app.prefs.week })
        main { app.nav("stats") }; rule.waitForIdle(); shot("stats"); tap("year:-1"); tap("year:1")
        main { app.nav("settings") }; rule.waitForIdle()
        tap("settingsGroup:appearance"); tap("theme"); tap("pick:dark"); assertEquals("dark", main { app.prefs.theme }); shot("settings-dark"); tap("lang"); tap("pick:en"); tag("title").assertTextEquals("Settings"); shot("settings-en"); tap("lang"); tap("pick:bn")
        tap("settingsGroup:clock"); tap("twentyFour"); tap("pick:true"); assertTrue(main { app.prefs.twentyFour }); tap("resetRiver"); assertFalse(main { app.prefs.twentyFour })
        tap("settingsGroup:guide"); tap("guideNext"); tap("guideNext"); tap("guideNext"); assertTrue(exists("shelf"))
    }

    @Test
    fun aFailedSaveIsShownAndRetried() {
        seed(); main { app.save() }; saved()
        val blocked = File(context.filesDir, "library/library.tmp").apply { mkdirs() } // The new copy cannot be written.
        main { app.file("star", listOf("ref1")) }; untilShown("saveError"); shot("save-error")
        tap("retry"); until("still blocked") { app.saveError.isNotEmpty() && !app.saving }
        blocked.deleteRecursively(); tap("retry"); until("saved after all") { app.saveError.isEmpty() && !app.saving }
        main { holder.reload() }; until("boot") { app.ready }; assertTrue("the earlier copy was kept and the change arrived", main { app.lib().note("ref1")!!.star })
    }

    @Test
    fun aLongPageStaysQuick() {
        val html = (1..1500).joinToString("") { "<div>এটি একটি দীর্ঘ পাতার লাইন নম্বর $it, যেখানে নদী আর নৌকার কথা আছে।</div>" }
        seed(); main { app.edit(app.newNote("journal", day = app.today, html = html), "edit", saveNow = true) }; keys = null; rule.waitForIdle()
        val c = keyboard()
        val times = LongArray(40) { val from = System.nanoTime(); main { c.commitText("ক", 1) }; System.nanoTime() - from }.sorted()
        println("typing in a ${html.length} character page: median ${times[20] / 1000} us, slowest ${times.last() / 1000} us")
        assertTrue("median ${times[20] / 1000} us", times[20] < 60_000_000)
        saved()
    }

    @Test
    fun locks() {
        seed(); main { app.save() }; saved()
        main { app.nav("settings") }; rule.waitForIdle(); tap("settingsGroup:privacy"); tap("security")
        write("pin", "2468"); write("repeat", "2468"); tap("agree"); tap("submit"); until("lock set", 60_000) { app.lock != null && app.sheets.isEmpty() }
        assertFalse("nothing readable on disk", File(context.filesDir, "library").walkTopDown().filter { it.isFile }.any { it.readText().contains("নদীর ধারে") })
        main { app.panic() }; rule.waitForIdle(); until("closed") { app.library == null }; shot("lock")
        write("pin", "1111"); tap("unlockSubmit"); untilShown("error"); assertTrue(main { app.locked })
        write("pin", "2468"); val from = System.currentTimeMillis(); tap("unlockSubmit"); until("opened", 60_000) { !app.locked }; println("unlock took ${System.currentTimeMillis() - from} ms")
        assertEquals(3, main { app.lib().notes.size })
        // A new process asks for the PIN again.
        main { holder.reload() }; until("boot") { app.ready }; assertTrue(main { app.locked && app.library == null })
        main { app.platform = desk }; scenario.recreate(); main { app.platform = desk }; rule.waitForIdle()
        write("pin", "2468"); tap("unlockSubmit"); until("opened", 60_000) { !app.locked }
        // One notebook with its own PIN.
        main { app.go(Page("collection", kind = "book", id = "ideas")) }; rule.waitForIdle(); tap("bookMenu"); tap("bookLock"); write("pin", "1357"); write("repeat", "1357"); tap("agree"); tap("submit")
        until("notebook locked", 60_000) { app.lib().book("ideas")!!.vault != null && app.sheets.isEmpty() }
        assertTrue(main { app.lib().notes.none { it.book == "ideas" } })
        tap("openBook:ideas"); write("pin", "1357"); tap("submit"); until("notebook open", 60_000) { app.page.id == "ideas" }
        rule.onNodeWithText("ভ্রমণের পরিকল্পনা").assertExists()
        tap("bookMenu"); tap("relockBook"); saved(); until("closed again") { app.lib().notes.none { it.book == "ideas" } }
    }

    @Test
    fun backupAndRestore() {
        seed(); main { app.save() }; saved()
        main { app.nav("settings") }; rule.waitForIdle(); tap("settingsGroup:backup"); shot("storage"); tap("backup"); tap("submit"); until("backup") { desk.file != null }
        val plain = String(desk.file!!.second); assertTrue(desk.file!!.first.startsWith("dinlipi-")); assertTrue(plain.contains("নদীর ধারে"))
        desk.file = null; tap("backup"); tap("encrypt"); write("pass", "নদীর পাসফ্রেজ"); write("repeat", "নদীর পাসফ্রেজ"); tap("submit"); until("sealed backup", 60_000) { desk.file != null }
        val sealed = String(desk.file!!.second); assertFalse(sealed.contains("নদীর ধারে"))
        main { app.change { it.copy(notes = it.notes.filter { n -> n.id != "ref1" }) } }; saved()
        desk.backup = sealed; tap("import"); until("asks") { app.sheets.isNotEmpty() }; write("pass", "নদীর পাসফ্রেজ"); tap("submit"); untilShown("strategy")
        shot("restore"); tap("agree"); tap("submit"); until("restored") { app.lib().notes.size == 3 }
        desk.backup = plain; main { app.nav("settings") }; rule.waitForIdle(); tap("settingsGroup:backup"); tap("import"); until("preview") { app.sheets.isNotEmpty() }; tap("strategy"); tap("pick:replace"); tap("agree"); tap("submit"); until("replaced") { app.sheets.isEmpty() && app.page.page == "home" }
        assertEquals(3, main { app.lib().notes.size })
        desk.backup = "নষ্ট"; main { app.nav("settings") }; rule.waitForIdle(); tap("settingsGroup:backup"); tap("import"); until("refused") { app.toast != null }; assertEquals(3, main { app.lib().notes.size })
    }

    // ---- every button of every screen ----

    private fun dump(node: SemanticsNode, out: StringBuilder) {
        val c = node.config
        for (p in listOf(SemanticsProperties.Text, SemanticsProperties.ContentDescription, SemanticsProperties.EditableText, SemanticsProperties.Selected, SemanticsProperties.ToggleableState, SemanticsProperties.ProgressBarRangeInfo, SemanticsProperties.TestTag)) c.getOrNull(p)?.let { out.append(it).append('|') }
        node.children.forEach { dump(it, out) }
    }
    private fun state(): String = main { listOf(app.page.page, app.page.kind, app.page.id, app.page.folder, app.page.month, app.page.year, app.page.group, app.trail.size, app.sheets.size, app.sheets.lastOrNull()?.title, app.sheets.lastOrNull()?.error, app.menu, app.selection, app.editor?.mode, app.editor?.note?.copy(updated = 0), app.editor?.area?.html(), app.editor?.findOpen, app.toast?.text, app.prefs, app.library?.notes?.size, app.library?.books?.map { it.id }, app.locked, app.shelf, app.guide, app.query, app.filters, desk.calls).joinToString("|") } +
        StringBuilder().also { out -> rule.onAllNodes(isRoot()).fetchSemanticsNodes().forEach { dump(it, out) } }

    @Test
    fun everyButtonDoesSomething() {
        val note = { id: String, mode: String -> app.openNote(id); if (mode != "read") app.editor!!.switchTo(mode) }
        val screens = linkedMapOf<String, () -> Unit>(
            "home" to { }, "menu" to { app.openMenu() }, "book" to { app.go(Page("collection", kind = "book", id = "ideas")) }, "folder" to { app.go(Page("collection", kind = "book", id = "ideas", folder = "trips")) },
            "all" to { app.go(Page("collection", kind = "all")) }, "trash" to { app.file("trash", listOf("ref3")); app.go(Page("collection", kind = "trash")) }, "capsules" to { app.go(Page("collection", kind = "capsules")) },
            "tag" to { app.go(Page("collection", kind = "tag", tag = "life")) }, "date" to { app.go(Page("collection", kind = "date", date = "2025-03-13")) }, "selection" to { app.go(Page("collection", kind = "all")); app.beginSelection("ref1") },
            "search" to { app.nav("search"); app.query = "নদী"; app.filters = Filters(tag = "life", mood = "4") }, "diary" to { app.nav("diary") }, "stats" to { app.nav("stats") },
            "settings" to { app.nav("settings") }, "appearance" to { app.nav("settings"); app.page.group = "appearance" }, "clock" to { app.nav("settings"); app.page.group = "clock" }, "privacy" to { app.nav("settings"); app.page.group = "privacy" },
            "backup" to { app.nav("settings"); app.page.group = "backup" }, "experience" to { app.nav("settings"); app.page.group = "experience" }, "guide" to { app.nav("settings"); app.page.group = "guide" },
            "read" to { note("ref1", "read") }, "find" to { note("ref1", "read"); app.editor!!.find = "এ"; app.editor!!.openFind() }, "edit" to { note("ref1", "edit") }, "focus" to { note("ref1", "focus") },
            "sheet new" to { app.go(Page("collection", kind = "book", id = "ideas")); app.newSheet() }, "sheet book" to { app.bookForm("ideas") }, "sheet bookMenu" to { app.go(Page("collection", kind = "book", id = "ideas")); app.bookMenu() }, "sheet folderMenu" to { app.go(Page("collection", kind = "book", id = "ideas", folder = "trips")); app.folderMenu() },
            "sheet collections" to { app.go(Page("collection", kind = "all")); app.collectionMenu() }, "sheet trash" to { app.file("trash", listOf("ref3")); app.go(Page("collection", kind = "trash")); app.collectionMenu() }, "sheet sort" to { app.sortSheet() }, "sheet layout" to { app.layoutSheet() },
            "sheet letter" to { app.letterSheet() }, "sheet move" to { app.moveSheet(listOf("ref1")) }, "sheet tags" to { app.tagsSheet() }, "sheet tag" to { app.tagForm("life") }, "sheet filters" to { app.nav("search"); app.filterSheet() }, "sheet diary" to { app.nav("diary"); app.diaryOptions() },
            "sheet meta" to { note("ref1", "edit"); app.metaSheet() }, "sheet mood" to { note("ref1", "edit"); app.moodSheet() }, "sheet pen" to { note("ref1", "edit") }, "sheet highlight" to { note("ref1", "edit") }, "sheet link" to { note("ref1", "edit") },
            "sheet photo" to { note("ref1", "edit"); app.photoSheet() }, "sheet page" to { note("ref1", "read"); app.editMenu() }, "sheet page edit" to { note("ref1", "edit"); app.editMenu() }, "sheet style" to { note("ref1", "read"); app.noteAction("style") }, "sheet tools" to { note("ref1", "edit"); app.formatsSheet() },
            "sheet art" to { note("ref1", "edit"); app.editor!!.setArt(PageArt.add(emptyList(), "nouka").first + PageArt.automatic(app.editor!!.note, true)); app.decoSheet() }, "sheet export" to { app.exportSheet(app.lib().notes, "সব") }, "sheet security" to { app.security() }, "sheet locks" to { app.bookLocks() }, "sheet backup" to { app.backup() },
        )
        // Pressing these again, or in this state, rightly changes nothing.
        val idle = setOf("nav:search", "folder:", "folder:trips", "format:justifyLeft", "format:paragraph", "format:undo", "format:redo", "format:outdent", "cover:green", "emblem:sprig", "decoTab:tune", "decoSel:0", "tone:0", "label:none", "setSort:updated", "setLayout:list", "guideSlide:0", "icon:", "color:0", "am", "pm", "decoTone:natural")
        val dead = ArrayList<String>()
        var pressed = 0
        for ((name, open) in screens) {
            // These need the text field, which exists only once the page is on the screen.
            val second: () -> Unit = when (name) { "sheet pen" -> { { app.penSheet(false) } }; "sheet highlight" -> { { app.penSheet(true) } }; "sheet link" -> { { app.linkSheet() } }; "edit" -> { { app.editor!!.area!!.setSelection(0, 5) } }; else -> { { } } }
            fun prepare(index: Int) { seed(); main(open); rule.waitForIdle(); main(second); rule.waitForIdle(); if (index > 0) try { rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex)).onFirst().performScrollToIndex(index) } catch (_: AssertionError) { } catch (_: IllegalArgumentException) { }; rule.waitForIdle() }
            val found = LinkedHashMap<String, Int>()
            for (index in 0..6) {
                prepare(index)
                val lazy = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex)).fetchSemanticsNodes().isNotEmpty()
                for (n in rule.onAllNodes(hasClickAction() and isEnabled() and !hasSetTextAction()).fetchSemanticsNodes()) n.config.getOrNull(SemanticsProperties.TestTag)?.let { found.putIfAbsent(it, index) }
                if (!lazy) break
            }
            for ((act, index) in found) {
                if (act.startsWith("openNote:") && found.keys.first { it.startsWith("openNote:") } != act || act.startsWith("day:") && !act.endsWith("-13") || act.startsWith("decoAdd:") || act.startsWith("date:") && !act.endsWith("-15") || act in setOf("scrim", "navScrim", "noteTitle", "query", "writing")) continue
                prepare(index)
                val before = state()
                try { tap(act) } catch (e: Throwable) { dead += "$name / $act (${e.message?.lineSequence()?.first()?.take(120)})"; continue }
                Thread.sleep(60); rule.waitForIdle()
                pressed++
                if (state() == before && act !in idle) dead += "$name / $act"
            }
        }
        println("Pressed $pressed buttons on ${screens.size} screens; without effect: $dead")
        File(context.getExternalFilesDir("shots"), "buttons.txt").writeText("Pressed $pressed buttons on ${screens.size} screens.\nWithout effect:\n" + dead.joinToString("\n") { "- $it" } + "\n")
        assertTrue("Buttons without effect:\n" + dead.joinToString("\n"), dead.isEmpty())
    }
}
