package com.themuhammad.dinlipi.app

import android.os.SystemClock
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.themuhammad.dinlipi.data.Deco
import com.themuhammad.dinlipi.data.Note
import com.themuhammad.dinlipi.data.Sanitize
import com.themuhammad.dinlipi.data.Text
import com.themuhammad.dinlipi.ui.editor.RichArea
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** A bottom sheet (`Ot`). [onSubmit] returns false to stay open; [error] is the line above the button. */
@Stable
class Sheet(
    val title: String, val submit: String = "", val peek: Boolean = false, val picker: Boolean = false, val bare: Boolean = false,
    val onClose: (() -> Unit)? = null, val onSubmit: (suspend (Sheet) -> Boolean)? = null, val content: @Composable (Sheet) -> Unit,
) {
    var error by mutableStateOf("")
    var working by mutableStateOf(false)
    val scroll = ScrollState(0)
    fun fail(text: String): Boolean { error = text; return false }
}

/** An open page (`j` in engine.js): its fields, autosave, undo steps and mode. */
@Stable
class Session(val app: Diary, note: Note, mode: String, private val fresh: Boolean, query: String) {
    private data class Step(val title: String, val html: String, val thanks: String, val highlight: String, val weather: String, val caret: Int)
    private fun Step.same(other: Step) = copy(caret = 0) == other.copy(caret = 0)

    var note by mutableStateOf(note)
    var mode by mutableStateOf(mode); private set
    var returnMode by mutableStateOf("")
    var direction = 1
    var order: Map<String, Int>? = null
    var title by mutableStateOf(TextFieldValue(note.title, TextRange(note.title.length)))
    var thanks by mutableStateOf(note.thanks)
    var highlight by mutableStateOf(note.highlight)
    var weather by mutableStateOf(note.weather)
    var extrasOpen by mutableStateOf(note.thanks.isNotEmpty() || note.highlight.isNotEmpty() || note.weather.isNotEmpty())
    var dirty by mutableStateOf(false); private set
    var counts by mutableStateOf(emptyList<String>()); private set
    var active by mutableStateOf(emptySet<String>())
    val scroll = ScrollState(0)
    var area: RichArea? = null
    /** A new blank page opens with the caret in its title. */
    var wantsTitle = fresh && mode == "edit" && note.html.isEmpty()
    var washi = -1

    private var steps = arrayListOf(step(note, 0))
    private var at by mutableIntStateOf(0)
    private var last by mutableIntStateOf(0)
    private var stamp = 0L
    private var timer: Job? = null

    val canUndo: Boolean get() = dirty || at > 0
    val canRedo: Boolean get() = !dirty && at < last
    val state: String get() = when {
        app.saveError.isNotEmpty() -> "error"
        dirty || app.saving -> "saving"
        app.library?.note(note.id) != null -> "saved"
        else -> "draft"
    }

    private fun step(n: Note, caret: Int) = Step(n.title, n.html, n.thanks, n.highlight, n.weather, caret)
    private var counting: Job? = null
    /** Counting words and letters of a long page must not hold up typing. */
    fun refresh() {
        val now = note
        counting?.cancel()
        counting = app.scope.launch { counts = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { app.counts(now) } }
    }

    /** `Ye`: something was typed. Saves 210 ms after the last change. */
    fun touch(boundary: Boolean = false) {
        if (mode == "read") return
        if (boundary) stamp = 0
        dirty = true
        app.touch()
        timer?.cancel()
        timer = app.scope.launch { delay(210); commit() }
    }

    /** `re`: takes the fields into the entry, adds an undo step and saves. */
    fun commit() {
        if (!dirty) return
        dirty = false
        timer?.cancel()
        val next = note.copy(title = title.text, html = area?.html() ?: note.html, thanks = thanks, highlight = highlight, weather = weather)
        val step = step(next, area?.selectionStart ?: 0)
        if (!step.same(steps[at])) {
            while (steps.lastIndex > at) steps.removeAt(steps.lastIndex)
            val now = SystemClock.uptimeMillis()
            if (stamp == 0L || now - stamp > 950 || at == 0) {
                steps += step
                if (steps.size > 60) steps.removeAt(0)
                at = steps.lastIndex
                stamp = now
            } else steps[at] = step
            last = steps.lastIndex
            write(next)
        }
        refresh()
    }

    /** `Go`. */
    fun travel(by: Int) {
        commit()
        val next = steps.getOrNull(at + by) ?: run {
            app.say(if (by < 0) app.u("আর পেছানো যাবে না", "Nothing to undo") else app.u("আর এগোনো যাবে না", "Nothing to redo"))
            return
        }
        at += by
        stamp = 0
        title = TextFieldValue(next.title, TextRange(next.title.length))
        thanks = next.thanks
        highlight = next.highlight
        weather = next.weather
        area?.load(next.html, next.caret)
        write(note.copy(title = next.title, html = next.html, thanks = next.thanks, highlight = next.highlight, weather = next.weather))
        refresh()
    }

    /** `pa`: a new page that is still blank is not kept. */
    private fun write(next: Note) {
        val stored = app.lib().note(next.id) != null
        val blank = fresh && next.title.isBlank() && !next.pin && !next.star && !next.archived && next.trash == 0L && next.tags.isEmpty() && next.label.isEmpty() &&
            next.art.isEmpty() && next.deco.isNullOrEmpty() && next.capsule.isEmpty() && next.mood == 0 && next.energy == 0 && next.feeling.isEmpty() &&
            next.allText.isBlank() && !blankMarks.containsMatchIn(next.html)
        if (blank) {
            note = next
            if (stored) app.change { l -> l.copy(notes = l.notes.filter { it.id != next.id }) }
            return
        }
        note = next.copy(updated = app.now())
        app.put(note)
    }

    fun keep() = write(note)

    /** Changes anything but the typed fields: mood, tags, art. */
    fun update(edit: (Note) -> Note) { commit(); write(edit(note)); refresh() }
    /** A change that does not count as an edit, like another prompt. */
    fun quietly(edit: (Note) -> Note) { note = edit(note); if (app.lib().note(note.id) != null) app.put(note) }

    fun finish() { commit(); timer?.cancel(); area = null }
    fun forget() { dirty = false; timer?.cancel() }

    fun switchTo(next: String) {
        if (mode == next) return
        commit()
        if (mode != "read" && next != "read") { mode = next; return }
        closeFind()
        returnMode = if (returnMode == next) "" else mode
        mode = next
    }

    // ---- find on page ----
    var findOpen by mutableStateOf(query.isNotBlank() && mode == "read")
    var find by mutableStateOf(query)
    var hit by mutableIntStateOf(0)
    fun openFind() { findOpen = true }
    fun closeFind() { findOpen = false; find = ""; hit = 0 }

    // ---- photos and links ----
    fun insertPhoto(data: String, caption: String) {
        val id = com.themuhammad.dinlipi.data.Ids.next()
        app.change(save = false) { it.copy(photos = it.photos + (id to com.themuhammad.dinlipi.data.Photo.of(data))) }
        area?.insertHtml("<figure contenteditable=\"false\"><img data-photo=\"$id\" alt=\"${Sanitize.escape(caption)}\" loading=\"lazy\"><figcaption>${Sanitize.escape(caption)}</figcaption></figure><p><br></p>")
        commit()
    }

    /** The pages before and after this one, inside the list it was opened from (`pageLinks`). */
    fun neighbors(): Triple<Note?, Note?, String> {
        val page = app.page
        val terms = if (page.page == "search") Text.terms(app.query) else null
        val visible = app.lib().notes.filter { n ->
            if (terms != null) app.matches(n, terms) else if (page.page == "collection") app.inCollection(n, page.kind, page) && app.readable(n) else app.active(n)
        }
        if (visible.none { it.id == note.id }) return Triple(null, null, "")
        val known = order
        val pages = if (known != null) visible.sortedBy { known[it.id] ?: Int.MAX_VALUE } else {
            val sorted = if (terms != null || page.page == "collection") app.ordered(visible) else if (page.page == "diary") visible.sortedBy { app.noteDay(it) } else visible.sortedByDescending { it.updated }
            order = sorted.withIndex().associate { it.value.id to it.index }
            sorted
        }
        if (pages.size < 2) return Triple(null, null, "")
        val index = pages.indexOfFirst { it.id == note.id }
        return Triple(pages.getOrNull(index - 1), pages.getOrNull(index + 1), "${app.q(index + 1)} / ${app.q(pages.size)}")
    }

    fun turn(by: Int) {
        commit()
        val (previous, next, _) = neighbors()
        val target = (if (by < 0) previous else next) ?: return
        app.sheets.clear()
        app.edit(target, mode, turn = this, direction = by)
    }

    // ---- page art ----
    fun art(): List<Deco> = note.deco ?: PageArt.automatic(note, app.prefs.pageArt)
    fun setArt(list: List<Deco>?) = update { it.copy(deco = list) }

    private companion object { val blankMarks = Regex("<img |<hr\\b|data-deco=") }
}
