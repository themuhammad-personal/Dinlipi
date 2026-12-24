package com.themuhammad.dinlipi.ui.editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.text.Editable
import android.text.InputType
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextWatcher
import android.text.style.AlignmentSpan
import android.text.style.BackgroundColorSpan
import android.text.style.LeadingMarginSpan
import android.text.style.LineHeightSpan
import android.text.style.MetricAffectingSpan
import android.text.style.ReplacementSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View.IMPORTANT_FOR_AUTOFILL_NO
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputConnectionWrapper
import android.widget.EditText
import com.themuhammad.dinlipi.data.Line
import com.themuhammad.dinlipi.data.Mark
import com.themuhammad.dinlipi.data.OBJ
import com.themuhammad.dinlipi.data.Obj
import com.themuhammad.dinlipi.data.RichDoc
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val ZERO = RichDoc.ZERO

/** Colours of the page, shared by all spans so that a theme change only needs a redraw. */
class Inks {
    var ink = 0; var sub = 0; var dim = 0; var accent = 0; var onAccent = 0; var line = 0; var rule = 0; var gold = 0; var paper = 0; var wash = 0
    /** The six pens; stored colours are matched to them, everything else is plain ink (lib/ink.ts). */
    var pens: Map<Int, Int> = emptyMap()
}

/** An inline element: bold, italic, colour, highlight, link… */
class InkSpan(val tag: String, val css: String, val href: String, private val inks: Inks) : MetricAffectingSpan() {
    private val rules = css.split(';').mapNotNull { p -> p.indexOf(':').let { if (it < 0) null else p.substring(0, it).trim() to p.substring(it + 1).trim() } }.toMap()
    val bold = tag == "b" || tag == "strong" || rules["font-weight"] == "bold"
    val italic = tag == "i" || tag == "em" || rules["font-style"] == "italic"
    val under = tag == "u" || rules["text-decoration"]?.contains("underline") == true
    val strike = tag == "s" || tag == "strike" || rules["text-decoration"]?.contains("line-through") == true
    val color = rules["color"]?.let(::parse)
    val back = if (tag == "mark") 0xFFE6CF95.toInt() else rules["background-color"]?.let(::parse)?.takeIf { it ushr 24 != 0 }

    override fun updateMeasureState(p: TextPaint) {
        if (bold) p.isFakeBoldText = true
        if (italic) p.textSkewX = -.25f
        if (tag == "sub" || tag == "sup") { p.baselineShift += (p.ascent() * if (tag == "sup") .33f else -.16f).toInt(); p.textSize *= .8f }
    }
    override fun updateDrawState(p: TextPaint) {
        updateMeasureState(p)
        if (tag == "a") { p.color = inks.accent; p.isUnderlineText = true }
        if (under) p.isUnderlineText = true
        if (strike) p.isStrikeThruText = true
        if (color != null) p.color = inks.pens[color and 0xFFFFFF] ?: inks.ink
        if (back != null) { p.bgColor = back; p.color = 0xFF271808.toInt() }
    }

    /** This span without one property; null when nothing is left. */
    fun without(kind: String): InkSpan? {
        val drop = when (kind) { "bold" -> "font-weight"; "italic" -> "font-style"; "color" -> "color"; "back" -> "background-color"; else -> "text-decoration" }
        val own = when (kind) { "bold" -> tag == "b" || tag == "strong"; "italic" -> tag == "i" || tag == "em"; "under" -> tag == "u"; "strike" -> tag == "s" || tag == "strike"; "back" -> tag == "mark"; else -> false }
        if (own) return if (css.isEmpty()) null else InkSpan("span", css, "", inks)
        if (drop !in rules) return this
        val rest = rules.filterKeys { it != drop }.entries.joinToString(";") { "${it.key}:${it.value}" }
        return if (rest.isEmpty() && tag == "span") null else InkSpan(tag, rest, href, inks)
    }
    fun has(kind: String) = when (kind) { "bold" -> bold; "italic" -> italic; "under" -> under; "strike" -> strike; "color" -> color != null; "back" -> back != null; else -> false }

    companion object {
        fun parse(css: String): Int? {
            if (css.startsWith("#")) return try { android.graphics.Color.parseColor(if (css.length == 4) "#" + css.drop(1).map { "$it$it" }.joinToString("") else css) } catch (_: IllegalArgumentException) { null }
            if (css == "transparent") return 0
            val n = Regex("[\\d.]+").findAll(css).map { it.value.toFloat() }.toList()
            if (n.size < 3) return null
            return android.graphics.Color.argb(((n.getOrNull(3) ?: 1f) * 255).roundToInt(), n[0].toInt(), n[1].toInt(), n[2].toInt())
        }
    }
}

/** Holds the place of a photo, a divider or a checkbox inside a sentence. */
class ObjSpan(val obj: Obj?, val block: Boolean, private val area: RichArea) : ReplacementSpan() {
    override fun getSize(paint: Paint, text: CharSequence?, start: Int, end: Int, fm: Paint.FontMetricsInt?): Int {
        if (block) return max(1, area.textWidth - 2)
        val picture = obj as? Obj.Image
        if (picture != null) { val (w, h) = area.pictureSize(picture, area.textWidth); if (fm != null) { fm.ascent = min(fm.ascent, -h); fm.top = fm.ascent }; return w }
        return area.px(27f).roundToInt()
    }
    override fun draw(canvas: Canvas, text: CharSequence?, start: Int, end: Int, x: Float, top: Int, y: Int, bottom: Int, paint: Paint) {
        if (block) return
        when (obj) {
            is Obj.Tick -> area.drawTick(canvas, x, y.toFloat(), obj.done)
            is Obj.Image -> area.picture(obj.photo)?.let { val (w, h) = area.pictureSize(obj, area.textWidth); canvas.drawBitmap(it, null, RectF(x, y - h.toFloat(), x + w, y.toFloat()), area.smooth) }
            null -> Unit
        }
    }
}

/** Everything a special line needs from the text layout: margin, height, alignment, size and colour. */
class LineSpan(val line: Line, val number: Int, val first: Boolean, val last: Boolean, val follows: Boolean, private val area: RichArea) :
    MetricAffectingSpan(), LeadingMarginSpan, LineHeightSpan, AlignmentSpan {
    fun same(o: LineSpan) = line == o.line && number == o.number && first == o.first && last == o.last && follows == o.follows
    val scale = when (line.tag) { "h1" -> 1.35f; "h2" -> 1.2f; "h3" -> 1.08f; else -> 1f }
    private val em get() = area.fontPx

    override fun updateMeasureState(p: TextPaint) {
        if (line.isHeading) { p.textSize *= scale; p.isFakeBoldText = true }
        if (line.quote != 0) p.textSkewX = -.25f
    }
    override fun updateDrawState(p: TextPaint) {
        updateMeasureState(p)
        if (line.quote != 0) p.color = area.inks.sub
        if (line.deco.startsWith("sticky")) p.color = 0xFF2A1E15.toInt()
        if (line.tick == 1 && line.tag != "p") { p.color = area.inks.sub; p.isStrikeThruText = true }
    }
    override fun getLeadingMargin(firstLine: Boolean): Int {
        var x = 0f
        if (line.quote != 0) x += area.px(16.5f)
        if (line.list.isNotEmpty()) x += em * 1.4f * (line.list.count { it == '/' } + 1)
        if (line.tick >= 0 || (line.soft && line.deco == "tick")) x += area.px(27f)
        if (line.deco.startsWith("sticky")) x += area.px(18f) else if (line.deco == "clip") x += area.px(18f)
        if (line.indent.isNotEmpty()) x += (line.indent.removeSuffix("em").toFloatOrNull() ?: 0f) * em
        return x.roundToInt()
    }
    override fun drawLeadingMargin(c: Canvas?, p: Paint?, x: Int, dir: Int, top: Int, baseline: Int, bottom: Int, text: CharSequence?, start: Int, end: Int, first: Boolean, layout: Layout?) = Unit
    override fun getAlignment(): Layout.Alignment = when (line.align) { "center" -> Layout.Alignment.ALIGN_CENTER; "right" -> Layout.Alignment.ALIGN_OPPOSITE; else -> Layout.Alignment.ALIGN_NORMAL }

    /** Space above and below the text of the whole line, from the CSS margins and paddings. */
    val above: Float get() = when {
        line.isHeading && first -> em * scale * .7f
        line.deco.startsWith("sticky") && first -> area.px(30f)
        line.deco == "clip" && first -> area.px(30f)
        line.quote != 0 && first -> em * .5f + area.px(2f)
        follows -> em * .75f
        else -> 0f
    }
    val below: Float get() = when {
        line.isHeading && last -> em * scale * .2f
        line.deco.startsWith("sticky") && last -> area.px(28f)
        line.deco == "clip" && last -> area.px(26f)
        line.quote != 0 && last -> em * .5f + area.px(2f)
        else -> 0f
    }

    override fun chooseHeight(text: CharSequence, start: Int, end: Int, spanstartv: Int, lineHeight: Int, fm: Paint.FontMetricsInt) {
        val spanned = text as Spanned
        val height: Float
        val base: Float
        if (line.isObject) { height = area.objectHeight(line, spanned, start); base = height } else {
            height = if (line.isHeading) em * scale * 1.4f else area.leadingPx.toFloat()
            base = area.baseline(em * scale, height)
        }
        val up = if (start <= spanned.getSpanStart(this)) above else 0f
        val down = if (end >= spanned.getSpanEnd(this)) below else 0f
        fm.ascent = -(up + base - area.shift).roundToInt()
        fm.descent = (height - base + down + area.shift - area.extra).roundToInt()
        fm.top = fm.ascent
        fm.bottom = fm.descent
    }
}

/**
 * The writing area: a native text field whose paragraphs follow [Line] by [Line] the rules of
 * the web editor. [lines] always has one entry per '\n'-separated line of the text.
 */
class RichArea(context: Context) : EditText(context) {
    val inks = Inks()
    var fontPx = 0f; private set
    var leadingPx = 0; private set
    /** Distance between the CSS line box and the native line, and the native line spacing. */
    var shift = 0; private set
    var extra = 0; private set
    private var ascentEm = 1f
    private var descentEm = .4f
    private val density = resources.displayMetrics.density
    fun px(css: Float) = css * density

    var reading = false; private set
    var ruled = ""
    var hintText = ""
    var pictures: (String) -> Bitmap? = { null }
    var captionFace: Typeface = Typeface.SERIF
    var onEdit: () -> Unit = {}
    var onTools: (Set<String>) -> Unit = {}
    var onCaret: () -> Unit = {}
    var onPicture: (Obj.Image, Int) -> Unit = { _, _ -> }
    var onLink: (String) -> Unit = {}
    var onTick: () -> Unit = {}
    var onUndo: (Int) -> Unit = {}

    private val lines = arrayListOf(Line())
    private var guard = false
    /** False while the superclass constructor already calls the overridden methods. */
    private var built = false
    val textWidth: Int get() = max(1, width - paddingLeft - paddingRight)
    val smooth = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val pen = Paint(Paint.ANTI_ALIAS_FLAG)

    // Set while typing: styles switched on or off at the caret.
    private val typing = LinkedHashMap<String, InkSpan?>()

    init {
        // Autofill copies the whole text of the field into a binder transaction on every change.
        // A long page (~250 KB) then fails with TransactionTooLargeException, so it is switched off here.
        importantForAutofill = IMPORTANT_FOR_AUTOFILL_NO
        background = null
        setPadding(0, 0, 0, 0)
        gravity = Gravity.TOP or Gravity.START
        includeFontPadding = false
        isFallbackLineSpacing = false
        breakStrategy = Layout.BREAK_STRATEGY_SIMPLE
        hyphenationFrequency = Layout.HYPHENATION_FREQUENCY_NONE
        setTextCursorDrawable(Caret())
        addTextChangedListener(Watcher())
        built = true
    }

    // The writing surface is a book-length rich editor, not an autofill form field. On API 34
    // `importantForAutofill = NO` alone still lets AutofillManager parcel the whole text on every
    // change (TransactionTooLargeException, ~246 KB); reporting no autofill type removes the value.
    override fun getAutofillType(): Int = android.view.View.AUTOFILL_TYPE_NONE
    override fun getAutofillValue(): android.view.autofill.AutofillValue? = null

    fun setMode(read: Boolean) {
        reading = read
        if (read) {
            keyListener = null
            isCursorVisible = false
            setTextIsSelectable(true)
        } else {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or InputType.TYPE_TEXT_FLAG_AUTO_CORRECT
            imeOptions = EditorInfo.IME_FLAG_NO_EXTRACT_UI or EditorInfo.IME_FLAG_NO_FULLSCREEN
            isSingleLine = false
        }
    }

    /** Font, size and line height in CSS px; ascent and descent of the first font of the CSS list. */
    fun setType(face: Typeface, size: Float, leading: Float, ascent: Float, descent: Float) {
        if (typeface == face && fontPx == px(size) && leadingPx == px(leading).roundToInt()) return
        typeface = face
        fontPx = px(size)
        setTextSize(TypedValue.COMPLEX_UNIT_PX, fontPx)
        ascentEm = ascent
        descentEm = descent
        leadingPx = px(leading).roundToInt()
        val fm = paint.fontMetricsInt
        extra = leadingPx - (fm.descent - fm.ascent)
        shift = (baseline(fontPx, leadingPx.toFloat()) + fm.ascent).roundToInt()
        setLineSpacing(extra.toFloat(), 1f)
        setPadding(paddingLeft, max(0, shift), paddingRight, max(0, extra - shift))
        respan(true)
    }
    fun baseline(size: Float, height: Float) = (height - (ascentEm + descentEm) * size) / 2 + ascentEm * size

    fun paint(changes: Inks.() -> Unit) {
        inks.changes()
        setTextColor(inks.ink)
        highlightColor = (inks.accent and 0xFFFFFF) or 0x38000000
        setLinkTextColor(inks.accent)
        invalidate()
    }

    // ---- loading and saving ----
    fun load(html: String, caret: Int = -1) {
        val doc = RichDoc.parse(html)
        val out = SpannableStringBuilder(doc.text)
        for (m in doc.marks) out.setSpan(InkSpan(m.tag, m.css, m.href, inks), m.start, m.end, Spanned.SPAN_EXCLUSIVE_INCLUSIVE)
        for ((at, o) in doc.objects) out.setSpan(ObjSpan(o, false, this), at, at + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        guard = true
        lines.clear()
        lines.addAll(doc.lines)
        var at = 0
        for (line in lines) {
            val end = out.indexOf('\n', at).let { if (it < 0) out.length else it }
            if (line.isObject && at < end) {
                out.getSpans(at, end, ObjSpan::class.java).forEach { out.removeSpan(it) }
                out.setSpan(ObjSpan(doc.objects[at], true, this), at, at + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            at = end + 1
        }
        typing.clear()
        setText(out, BufferType.EDITABLE)
        guard = false
        respan(true)
        tail()
        if (!reading) setSelection(if (caret < 0) length() else min(caret, length()))
        report()
    }

    private fun CharSequence.indexOf(c: Char, from: Int): Int { for (i in from until length) if (this[i] == c) return i; return -1 }

    fun doc(): RichDoc {
        val e = text!!
        val marks = e.getSpans(0, e.length, InkSpan::class.java).map { Mark(e.getSpanStart(it), e.getSpanEnd(it), it.tag, it.css, it.href) }
        val objects = HashMap<Int, Obj>()
        e.getSpans(0, e.length, ObjSpan::class.java).forEach { s -> s.obj?.let { objects[e.getSpanStart(s)] = it } }
        return RichDoc(e.toString(), ArrayList(lines), marks, objects)
    }
    fun html(): String = doc().html()

    // ---- positions ----
    private fun lineAt(offset: Int): Int { val e = text!!; var n = 0; for (i in 0 until min(offset, e.length)) if (e[i] == '\n') n++; return min(n, lines.lastIndex) }
    private fun startOf(line: Int): Int { val e = text!!; var n = line; if (n == 0) return 0; for (i in e.indices) if (e[i] == '\n' && --n == 0) return i + 1; return e.length }
    private fun endOf(line: Int): Int { val e = text!!; for (i in startOf(line) until e.length) if (e[i] == '\n') return i; return e.length }
    private fun blank(from: Int, to: Int): Boolean { val e = text!!; for (i in from until to) if (e[i] != ZERO) return false; return true }
    private fun emptyLine(p: Int) = blank(startOf(p), endOf(p))
    private fun selected(): IntRange { val a = max(0, min(selectionStart, selectionEnd)); val b = max(0, max(selectionStart, selectionEnd)); return lineAt(a)..lineAt(b) }
    /** All lines of the element [p] belongs to. */
    private fun block(p: Int): IntRange { var a = p; while (a > 0 && lines[a].soft) a--; var b = p; while (b < lines.lastIndex && lines[b + 1].soft) b++; return a..b }

    private inline fun edit(change: Editable.() -> Unit) { guard = true; text!!.change(); guard = false }

    // ---- typing ----
    private inner class Watcher : TextWatcher {
        var row = 0; var cutRows = 0; var atHead = false; var cut = ""; var from = 0; var added = 0
        override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {
            if (guard) return
            row = lineAt(start)
            cutRows = (start until start + count).count { s[it] == '\n' }
            atHead = start == 0 || s[start - 1] == '\n'
            cut = if (count <= 4) s.subSequence(start, start + count).toString() else "…"
        }
        override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) { if (!guard) { from = start; added = count } }
        override fun afterTextChanged(e: Editable) {
            if (guard) return
            val p = row
            var structure = cutRows > 0
            if (cutRows > 0) {
                val first = lines[p]
                val last = lines[min(p + cutRows, lines.lastIndex)]
                repeat(cutRows) { if (p + 1 <= lines.lastIndex) lines.removeAt(p + 1) }
                if (atHead) lines[p] = if (last.soft && !first.soft) last.copy(soft = false) else last
            }
            val rows = (from until min(e.length, from + added)).count { e[it] == '\n' }
            if (rows > 0) {
                structure = true
                if (added == 1) enter(p, from) else repeat(rows) { lines.add(p + 1, if (lines[p].isObject) Line("p") else lines[p].copy(soft = true, tick = -1)) }
            }
            if (typing.isNotEmpty() && added > 0 && rows == 0) for ((kind, span) in typing) {
                strip(kind, from, from + added)
                if (span != null) e.setSpan(InkSpan(span.tag, span.css, span.href, inks), from, from + added, Spanned.SPAN_EXCLUSIVE_INCLUSIVE)
            }
            if (e.isEmpty() && lines.size == 1 && !lines[0].isHeading) { if (lines[0] != Line()) structure = true; if (cut == "…") lines[0] = Line() }
            if (isolate(p)) structure = true
            if (structure) { normalize(); respan(false) }
            tail()
            onEdit()
            report()
            post { onCaret() }
        }
    }

    /** Photos and dividers stand alone on their line. */
    private fun isolate(at: Int): Boolean {
        if (lines.none { it.isObject } && text!!.getSpans(0, text!!.length, ObjSpan::class.java).none { it.block }) return false
        var changed = false
        var p = max(0, at - 1)
        while (p <= min(lines.lastIndex, at + 2)) {
            val a = startOf(p)
            val b = endOf(p)
            val e = text!!
            val spot = e.getSpans(a, b, ObjSpan::class.java).firstOrNull { it.block && e.getSpanEnd(it) > e.getSpanStart(it) }?.let { e.getSpanStart(it) } ?: -1
            if (spot < 0) { if (lines[p].isObject) { lines[p] = Line("p"); changed = true } } else {
                val span = e.getSpans(spot, spot + 1, ObjSpan::class.java).first { it.block }
                val own = if (lines[p].isObject) lines[p] else if (span.obj is Obj.Image) Line("figure") else Line("hr")
                val rest = if (lines[p].isObject) Line("p") else lines[p]
                if (spot + 1 < b) { edit { insert(spot + 1, "\n") }; lines[p] = own; lines.add(p + 1, rest); changed = true }
                if (spot > a) { edit { insert(spot, "\n") }; lines[p] = rest; lines.add(p + 1, own); changed = true; p++ } else if (lines[p] != own) { lines[p] = own; changed = true }
            }
            p++
        }
        return changed
    }

    private fun enter(p: Int, at: Int) {
        val line = lines[p]
        val a = startOf(p)
        val end = run { val e = text!!; var i = at + 1; while (i < e.length && e[i] != '\n') i++; i }
        val before = blank(a, at)
        val after = blank(at + 1, end)
        fun cancel(next: Line) { edit { delete(at, at + 1) }; lines[p] = next }
        when {
            line.isObject -> if (before && !after) lines.add(p, Line("p")) else lines.add(p + 1, Line("p"))
            line.tick >= 0 -> if (before && after) cancel(line.copy(tick = -1)) else lines.add(p + 1, line.copy(tag = line.tag.ifEmpty { "div" }, tick = 0, soft = false))
            line.list.isNotEmpty() -> if (before && after && !line.soft) cancel(lift(line)) else lines.add(p + 1, line.copy(soft = false))
            line.quote != 0 -> if (before && after && lines.getOrNull(p + 1)?.quote != line.quote) cancel(Line("p")) else {
                if (line.tag.isEmpty()) block(p).forEach { lines[it] = lines[it].copy(tag = "p") }
                lines.add(p + 1, line.copy(tag = "p", soft = false))
            }
            line.isCard -> {
                val whole = block(p)
                if (whole.first == p && whole.last == p && before && after) cancel(line.copy(deco = "", soft = false))
                else lines.add(p + 1, if (after && p == whole.last) Line("p") else line.copy(soft = false))
            }
            line.isHeading -> lines.add(p + 1, if (after) Line("p") else line.copy(soft = false))
            else -> lines.add(p + 1, line.copy(tag = line.tag.ifEmpty { "div" }, soft = false))
        }
    }

    /** One list level out; from the first level to plain text. */
    private fun lift(line: Line) = if ('/' in line.list) line.copy(list = line.list.substringBeforeLast('/')) else Line("div", align = line.align)

    /** Backspace at the start of a styled line removes the style first. */
    private fun backspace(): Boolean {
        if (reading || selectionStart != selectionEnd) return false
        val at = selectionStart
        val p = lineAt(at)
        val a = startOf(p)
        if (!blank(a, at)) return false
        val line = lines[p]
        val before = lines.getOrNull(p - 1)
        when {
            before?.isObject == true && !line.soft -> { val from = startOf(p - 1); edit { delete(from, a) }; lines.removeAt(p - 1) }
            line.soft -> { if (at == a) return false; edit { delete(a - 1, at) }; lines.removeAt(p) }
            line.tick >= 0 -> lines[p] = line.copy(tick = -1)
            line.list.isNotEmpty() -> lines[p] = lift(line)
            line.quote != 0 && before?.quote != line.quote -> lines[p] = line.copy(quote = 0, tag = "p")
            line.isCard && emptyLine(p) -> lines[p] = line.copy(deco = "")
            line.isHeading && emptyLine(p) -> lines[p] = Line("p")
            line.indent.isNotEmpty() -> lines[p] = line.copy(indent = shifted(line.indent, -1.5f))
            at > a && p > 0 -> { edit { delete(a - 1, at) }; lines.removeAt(p) }
            else -> return false
        }
        changed()
        return true
    }

    private fun changed() { normalize(); respan(false); tail(); onEdit(); report(); post { onCaret() } }

    // The writing area is never an autofill field: the framework would copy its whole text
    // (about 250 KB on a long page) into one binder call on every change.
    override fun getAutofillType(): Int = android.view.View.AUTOFILL_TYPE_NONE
    override fun getAutofillValue(): android.view.autofill.AutofillValue? = null

    override fun onCreateInputConnection(outAttrs: EditorInfo): InputConnection? {
        val base = super.onCreateInputConnection(outAttrs) ?: return null
        return object : InputConnectionWrapper(base, true) {
            override fun deleteSurroundingText(before: Int, after: Int) = (before == 1 && after == 0 && backspace()) || super.deleteSurroundingText(before, after)
            override fun deleteSurroundingTextInCodePoints(before: Int, after: Int) = (before == 1 && after == 0 && backspace()) || super.deleteSurroundingTextInCodePoints(before, after)
            override fun sendKeyEvent(event: KeyEvent) = (event.action == KeyEvent.ACTION_DOWN && event.keyCode == KeyEvent.KEYCODE_DEL && backspace()) || super.sendKeyEvent(event)
        }
    }
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_DEL && backspace()) return true
        if (!reading && event.isCtrlPressed && (keyCode == KeyEvent.KEYCODE_Z || keyCode == KeyEvent.KEYCODE_Y)) { onUndo(if (event.isShiftPressed || keyCode == KeyEvent.KEYCODE_Y) 1 else -1); return true }
        return super.onKeyDown(keyCode, event)
    }
    override fun onTextContextMenuItem(id: Int): Boolean = when (id) {
        android.R.id.paste -> super.onTextContextMenuItem(android.R.id.pasteAsPlainText)
        android.R.id.undo -> { onUndo(-1); true }
        android.R.id.redo -> { onUndo(1); true }
        else -> super.onTextContextMenuItem(id)
    }

    // ---- line styles ----
    private fun normalize() {
        while (lines.size > 1 && lines.size > lineCountOfText()) lines.removeAt(lines.lastIndex)
        while (lines.size < lineCountOfText()) lines += Line("div")
        for (i in lines.indices) if (lines[i].soft) lines[i] = if (i == 0 || lines[i - 1].isObject) lines[i].copy(soft = false) else lines[i - 1].copy(soft = true, tick = -1)
    }
    private fun lineCountOfText(): Int { val e = text!!; var n = 1; for (c in e) if (c == '\n') n++; return n }

    /** Gives every special line its [LineSpan], touching only what changed. */
    private fun respan(all: Boolean) {
        val e = text ?: return
        val old = e.getSpans(0, e.length, LineSpan::class.java).associateByTo(HashMap()) { e.getSpanStart(it) }
        val counters = HashMap<String, Int>()
        guard = true
        var at = 0
        for (i in lines.indices) {
            val line = lines[i]
            val end = e.indexOf('\n', at).let { if (it < 0) e.length else it }
            val to = if (end < e.length) end + 1 else end
            val number = if (line.list.isNotEmpty() && !line.soft) (counters[line.list] ?: 0) + 1 else 0
            if (number > 0) counters[line.list] = number
            val whole = block(i)
            val first = if (line.quote != 0) i == 0 || lines[i - 1].quote != line.quote else i == whole.first
            val last = if (line.quote != 0) i == lines.lastIndex || lines[i + 1].quote != line.quote else i == whole.last
            val follows = reading && line.tag == "p" && !line.soft && i > 0 && lines[i - 1].tag == "p" && line.quote == lines[i - 1].quote && !line.isCard
            val special = line.isObject || line.isHeading || line.quote != 0 || line.list.isNotEmpty() || line.tick >= 0 || line.isCard || line.align.isNotEmpty() || line.indent.isNotEmpty() || follows
            val known = old.remove(at)
            if (!special) { if (known != null) e.removeSpan(known) } else {
                val next = LineSpan(line, number, first, last, follows, this)
                if (all || known == null || !known.same(next) || e.getSpanEnd(known) != to) {
                    if (known != null) e.removeSpan(known)
                    e.setSpan(next, at, to, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
                }
            }
            at = end + 1
        }
        old.values.forEach { e.removeSpan(it) }
        guard = false
        invalidate()
    }

    /** Android ignores paragraph styles on an empty last line, so it gets a zero-width character. */
    private fun tail() {
        if (reading) return
        val e = text ?: return
        val p = lines.lastIndex
        var a = e.length
        while (a > 0 && e[a - 1] != '\n') a--
        val line = lines[p]
        val needs = line.quote != 0 || line.list.isNotEmpty() || line.tick >= 0 || line.isCard || line.align.isNotEmpty() || line.indent.isNotEmpty() || line.isHeading
        if (needs && a == e.length) {
            val caret = selectionStart == e.length && selectionEnd == e.length
            edit { append(ZERO) }
            if (caret) setSelection(e.length)
            respan(false)
        } else if (!needs && a < e.length && blank(a, e.length)) edit { delete(a, length) }
    }

    // ---- tools ----
    private fun strip(kind: String, from: Int, to: Int) {
        val e = text!!
        for (span in e.getSpans(from, to, InkSpan::class.java)) {
            if (!span.has(kind)) continue
            val a = e.getSpanStart(span)
            val b = e.getSpanEnd(span)
            if (a >= to || b <= from) continue
            e.removeSpan(span)
            if (a < from) e.setSpan(InkSpan(span.tag, span.css, span.href, inks), a, from, Spanned.SPAN_EXCLUSIVE_INCLUSIVE)
            if (b > to) e.setSpan(InkSpan(span.tag, span.css, span.href, inks), to, b, Spanned.SPAN_EXCLUSIVE_INCLUSIVE)
            span.without(kind)?.let { e.setSpan(it, max(a, from), min(b, to), Spanned.SPAN_EXCLUSIVE_INCLUSIVE) }
        }
    }

    private fun covered(kind: String, from: Int, to: Int): Boolean {
        val e = text!!
        val spans = e.getSpans(from, to, InkSpan::class.java).filter { it.has(kind) }
        return (from until to).all { i -> e[i] == '\n' || e[i] == ZERO || spans.any { e.getSpanStart(it) <= i && e.getSpanEnd(it) > i } }
    }

    private fun apply(kind: String, span: InkSpan?, toggle: Boolean) {
        val a = min(selectionStart, selectionEnd)
        val b = max(selectionStart, selectionEnd)
        if (a < 0) return
        if (a == b) {
            val on = typing[kind]?.let { true } ?: (if (kind in typing) false else a > 0 && text!![a - 1] != '\n' && covered(kind, a - 1, a))
            typing[kind] = if (toggle && on) null else span
            report()
            return
        }
        val remove = toggle && covered(kind, a, b)
        strip(kind, a, b)
        if (!remove && span != null) text!!.setSpan(span, a, b, Spanned.SPAN_EXCLUSIVE_INCLUSIVE)
        onEdit()
        report()
    }

    fun pen(css: String?, background: Boolean) = apply(if (background) "back" else "color", css?.let { InkSpan("span", (if (background) "background-color:" else "color:") + it, "", inks) }, false)

    /** The link around the caret: its address, text and range. */
    fun link(): Triple<String, String, IntRange>? {
        val e = text!!
        val at = max(0, selectionStart)
        val span = e.getSpans(at, max(at, selectionEnd), InkSpan::class.java).firstOrNull { it.tag == "a" } ?: return null
        val a = e.getSpanStart(span)
        val b = e.getSpanEnd(span)
        return Triple(span.href, e.subSequence(a, b).toString(), a until b)
    }
    fun chosen(): String { val a = min(selectionStart, selectionEnd); val b = max(selectionStart, selectionEnd); return if (a in 0 until b) text!!.subSequence(a, b).toString().replace(ZERO.toString(), "") else "" }
    fun setLink(range: IntRange?, href: String?, label: String) {
        val a = range?.first ?: max(0, min(selectionStart, selectionEnd))
        val b = range?.let { it.last + 1 } ?: max(0, max(selectionStart, selectionEnd))
        val e = text!!
        e.getSpans(a, b, InkSpan::class.java).filter { it.tag == "a" }.forEach { e.removeSpan(it) }
        if (href != null) {
            val clean = label.replace("\n", " ")
            if (clean != e.subSequence(a, b).toString()) e.replace(a, b, clean)
            e.setSpan(InkSpan("a", "", href, inks), a, a + clean.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            if (range == null) { e.insert(a + clean.length, " "); setSelection(a + clean.length + 1) }
        }
        onEdit()
        report()
    }

    private fun shifted(indent: String, by: Float): String { val next = ((indent.removeSuffix("em").toFloatOrNull() ?: 0f) + by).coerceIn(0f, 6f); return if (next == 0f) "" else (if (next % 1f == 0f) next.toInt().toString() else next.toString()) + "em" }
    private fun plain(line: Line) = !line.isObject && !line.isHeading && line.quote == 0 && line.list.isEmpty()
    private fun special(line: Line) = !plain(line) || line.tick >= 0 || line.isCard || line.align.isNotEmpty() || line.indent.isNotEmpty()
    private fun group() = (lines.flatMap { l -> l.list.split('/').mapNotNull { it.drop(2).toIntOrNull() } + l.quote }.maxOrNull() ?: 0) + 1

    /** `an`: one command of the toolbar. */
    fun format(name: String) {
        if (reading) return
        if (selectionStart < 0) setSelection(length())
        val rows = selected()
        when (name) {
            "bold" -> return apply("bold", InkSpan("b", "", "", inks), true)
            "italic" -> return apply("italic", InkSpan("i", "", "", inks), true)
            "underline" -> return apply("under", InkSpan("u", "", "", inks), true)
            "strikeThrough" -> return apply("strike", InkSpan("strike", "", "", inks), true)
            "h1", "h2", "h3" -> { val off = lines[rows.first].tag == name; for (i in rows) if (!lines[i].isObject) lines[i] = Line(if (off) "p" else name, soft = false, align = lines[i].align) }
            "quote" -> { val off = lines[rows.first].quote != 0; val g = group(); for (i in rows) if (!lines[i].isObject) lines[i] = if (off) lines[i].copy(quote = 0, tag = "p", soft = false) else Line("p", quote = g, align = lines[i].align) }
            "insertUnorderedList", "insertOrderedList" -> {
                val type = if (name == "insertOrderedList") "ol" else "ul"
                val off = rows.all { lines[it].isObject || lines[it].list.substringAfterLast('/').startsWith(type) }
                val joined = lines.getOrNull(rows.first - 1)?.list?.substringBefore('/')?.takeIf { it.startsWith(type) } ?: lines.getOrNull(rows.last + 1)?.list?.substringBefore('/')?.takeIf { it.startsWith(type) } ?: (type + group())
                for (i in rows) if (!lines[i].isObject) lines[i] = if (off) Line("div", align = lines[i].align) else Line("li", list = joined, align = lines[i].align)
            }
            "todo" -> {
                val heads = rows.filter { plain(lines[it]) && !lines[it].soft }.ifEmpty { rows.map { block(it).first }.distinct().filter { plain(lines[it]) } }
                if (heads.isEmpty()) after(rows.last, Line("div", tick = 0)) else {
                    val off = heads.all { lines[it].tick >= 0 }
                    for (i in heads) lines[i] = lines[i].copy(tag = lines[i].tag.ifEmpty { "div" }, tick = if (off) -1 else max(0, lines[i].tick))
                }
            }
            "sticky", "clip" -> {
                val heads = rows.map { block(it).first }.distinct().filter { !lines[it].isObject && lines[it].tick < 0 }
                if (heads.isEmpty()) return
                val order = listOf("sticky-yellow", "sticky-pink", "sticky-mint", "sticky-sky", "sticky-lilac")
                val now = lines[heads.first()].deco
                val at = order.indexOf(now)
                val next = if (name == "clip") (if (now == "clip") "" else "clip") else if (at < 0) order[0] else order.getOrElse(at + 1) { "" }
                for (i in heads) lines[i] = Line(if (lines[i].tag == "div") "div" else "p", deco = next, align = lines[i].align)
            }
            "justifyLeft", "justifyCenter", "justifyRight" -> { val align = when (name) { "justifyCenter" -> "center"; "justifyRight" -> "right"; else -> "" }; for (i in rows) block(i).forEach { if (!lines[it].isObject) lines[it] = lines[it].copy(align = align, tag = lines[it].tag.ifEmpty { "div" }) } }
            "indent", "outdent" -> for (i in rows) {
                val line = lines[i]
                if (line.isObject) continue
                if (line.list.isNotEmpty()) {
                    val above = lines.getOrNull(i - 1)?.list ?: ""
                    if (name == "outdent") lines[i] = lift(line)
                    else if (above.isNotEmpty()) lines[i] = line.copy(list = if (above.startsWith(line.list + "/")) above.split('/').take(line.list.count { it == '/' } + 2).joinToString("/") else line.list + "/" + line.list.substringAfterLast('/').take(2) + group())
                } else lines[i] = line.copy(indent = shifted(line.indent, if (name == "indent") 1.5f else -1.5f), tag = line.tag.ifEmpty { "div" })
            }
            "paragraph", "removeFormat" -> clear(name, rows)
            else -> return
        }
        changed()
    }

    private fun clear(name: String, rows: IntRange) {
        val caret = selectionStart == selectionEnd
        val target = rows.lastOrNull { special(lines[it]) }
        if (target != null && (caret || name == "paragraph")) {
            var end = target
            val line = lines[target]
            while (end < lines.lastIndex && (lines[end + 1].soft || (line.quote != 0 && lines[end + 1].quote == line.quote) || (line.list.isNotEmpty() && lines[end + 1].list.substringBefore('/') == line.list.substringBefore('/')))) end++
            if (emptyLine(target) && !line.isObject) lines[target] = Line("p")
            else if (end < lines.lastIndex && !special(lines[end + 1]) && emptyLine(end + 1)) setSelection(startOf(end + 1))
            else after(end, Line("p"))
            typing.clear()
            for (kind in listOf("bold", "italic", "under", "strike", "color", "back")) typing[kind] = null
            return
        }
        for (i in rows) if (!lines[i].isObject) lines[i] = Line("p", soft = lines[i].soft && i > rows.first)
        val a = min(selectionStart, selectionEnd)
        val b = max(selectionStart, selectionEnd)
        if (name == "removeFormat" && a < b) {
            val e = text!!
            for (kind in listOf("bold", "italic", "under", "strike", "color", "back")) strip(kind, a, b)
            e.getSpans(a, b, InkSpan::class.java).filter { it.tag == "a" }.forEach { e.removeSpan(it) }
        } else for (kind in listOf("bold", "italic", "under", "strike", "color", "back")) typing[kind] = null
    }

    private fun after(p: Int, line: Line) {
        val end = endOf(p)
        edit { insert(end, "\n") }
        lines.add(p + 1, line)
        setSelection(end + 1)
    }

    /** Puts whole blocks at the caret; what follows the caret continues in the last one. */
    fun insertHtml(html: String) {
        val doc = RichDoc.parse(html)
        val at = max(0, max(selectionStart, selectionEnd)).let { if (selectionStart < 0) length() else it }
        val p = lineAt(at)
        val head = blank(startOf(p), at)
        val base = group()
        fun renumber(line: Line) = line.copy(quote = if (line.quote == 0) 0 else line.quote + base, list = if (line.list.isEmpty()) "" else line.list.split('/').joinToString("/") { it.take(2) + (it.drop(2).toInt() + base) })
        val added = SpannableStringBuilder(if (head) "" else "\n").append(doc.text)
        val offset = if (head) 0 else 1
        for (m in doc.marks) added.setSpan(InkSpan(m.tag, m.css, m.href, inks), m.start + offset, m.end + offset, Spanned.SPAN_EXCLUSIVE_INCLUSIVE)
        var k = offset
        for (line in doc.lines) {
            val end = added.indexOf('\n', k).let { if (it < 0) added.length else it }
            for (i in k until end) if (added[i] == OBJ) added.setSpan(ObjSpan(doc.objects[i - offset], line.isObject, this), i, i + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            k = end + 1
        }
        edit { insert(at, added) }
        val fresh = doc.lines.map(::renumber)
        if (head) { lines.removeAt(p); lines.addAll(p, fresh) } else lines.addAll(p + 1, fresh)
        setSelection(min(length(), at + added.length))
        isolate(p)
        changed()
    }

    fun removePicture(at: Int) {
        val e = text!!
        if (at !in 0 until e.length) return
        val p = lineAt(at)
        if (lines[p].isObject && lines.size > 1) {
            val a = startOf(p)
            val b = endOf(p)
            edit { if (b < length) delete(a, b + 1) else delete(a - 1, b) }
            lines.removeAt(p)
        } else { edit { delete(at, at + 1) }; if (lines[p].isObject) lines[p] = Line("p") }
        changed()
    }
    fun setCaption(at: Int, caption: String) {
        val e = text!!
        val old = e.getSpans(at, at + 1, ObjSpan::class.java).firstOrNull() ?: return
        val image = old.obj as? Obj.Image ?: return
        e.removeSpan(old)
        e.setSpan(ObjSpan(image.copy(alt = caption, caption = caption), old.block, this), at, at + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        captions.clear()
        respan(true)
        onEdit()
    }

    /** `Aa`: which tools are on at the caret. */
    private fun report() {
        if (reading) return
        val a = max(0, min(selectionStart, selectionEnd))
        val b = max(0, max(selectionStart, selectionEnd))
        val on = HashSet<String>()
        for ((name, kind) in listOf("bold" to "bold", "italic" to "italic", "underline" to "under", "strikeThrough" to "strike")) {
            val state = if (kind in typing) typing[kind] != null else if (a < b) covered(kind, a, b) else a > 0 && text!![a - 1] != '\n' && text!![a - 1] != ZERO && covered(kind, a - 1, a)
            if (state) on += name
        }
        val line = lines[lineAt(a)]
        if (line.isHeading) on += line.tag
        if (line.quote != 0) on += "quote"
        if (line.list.isNotEmpty()) on += if (line.list.substringAfterLast('/').startsWith("ol")) "insertOrderedList" else "insertUnorderedList"
        if (line.tick >= 0) on += "todo"
        if (line.deco.startsWith("sticky")) on += "sticky"
        if (line.deco == "clip") on += "clip"
        if (plain(line) && line.tick < 0 && !line.isCard) on += "paragraph"
        if (link() != null) on += "link"
        on += when (line.align) { "center" -> "justifyCenter"; "right" -> "justifyRight"; else -> "justifyLeft" }
        onTools(on)
    }

    private var lastSelection = -1 to -1
    private var lastLength = -1
    override fun onSelectionChanged(selStart: Int, selEnd: Int) {
        super.onSelectionChanged(selStart, selEnd)
        if (!built || guard) return
        val moved = lastSelection != selStart to selEnd
        if (moved && length() == lastLength) typing.clear()
        lastSelection = selStart to selEnd
        lastLength = length()
        if (moved && selStart >= 0) { report(); post { onCaret() } }
    }

    /** The caret as (top, bottom) inside this view. */
    fun caret(): Pair<Float, Float>? {
        val l = layout ?: return null
        val at = selectionEnd.takeIf { it >= 0 } ?: return null
        val row = l.getLineForOffset(min(at, length()))
        val y = l.getLineBaseline(row) + totalPaddingTop
        return y - fontPx * ascentEm to y + fontPx * descentEm
    }
    fun spanOf(offset: Int): Float { val l = layout ?: return 0f; return (l.getLineTop(l.getLineForOffset(min(offset, length()))) + totalPaddingTop).toFloat() }

    // ---- find ----
    private class Found(color: Int) : BackgroundColorSpan(color)
    /** Marks all matches and returns where they start. */
    fun find(matcher: Regex?, current: Int): List<Int> {
        val e = text ?: return emptyList()
        e.getSpans(0, e.length, Found::class.java).forEach { e.removeSpan(it) }
        if (matcher == null) return emptyList()
        val hits = matcher.findAll(e.toString().replace('\u00a0', ' ')).take(500).toList()
        hits.forEachIndexed { i, m -> e.setSpan(Found(if (i == current) 0xFFE8A35E.toInt() else 0xFFF3DF99.toInt()), m.range.first, m.range.last + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
        return hits.map { it.range.first }
    }

    // ---- touch ----
    private var downX = 0f
    private var downY = 0f
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) { downX = event.x; downY = event.y; if (!reading && tickAt(event.x, event.y) != null) return true }
        if (event.actionMasked == MotionEvent.ACTION_UP) {
            val slop = ViewConfiguration.get(context).scaledTouchSlop
            if (abs(event.x - downX) < slop && abs(event.y - downY) < slop && event.eventTime - event.downTime < ViewConfiguration.getLongPressTimeout()) {
                if (!reading) tickAt(event.x, event.y)?.let { it(); return true }
                pictureAt(event.x, event.y)?.let { (image, at) -> cancelLongPress(); onPicture(image, at); return true }
                if (reading && selectionStart == selectionEnd) linkAt(event.x, event.y)?.let { onLink(it); return true }
            }
        }
        return super.onTouchEvent(event)
    }

    private fun rowAt(y: Float): Int? { val l = layout ?: return null; return l.getLineForVertical((y - totalPaddingTop + shift).toInt()) }

    private fun tickAt(x: Float, y: Float): (() -> Unit)? {
        val l = layout ?: return null
        val e = text!!
        val at = l.getLineStart(rowAt(y) ?: return null)
        val p = lineAt(at)
        val line = lines[p]
        if (line.tick >= 0 && at == startOf(p) && x < paddingLeft + px(34f)) return {
            lines[p] = line.copy(tick = 1 - line.tick)
            respan(false); onTick(); onEdit()
        }
        val offset = getOffsetForPosition(x, y)
        val span = e.getSpans(max(0, offset - 1), min(e.length, offset + 1), ObjSpan::class.java).firstOrNull { it.obj is Obj.Tick } ?: return null
        return {
            val from = e.getSpanStart(span)
            e.removeSpan(span)
            e.setSpan(ObjSpan(Obj.Tick(!(span.obj as Obj.Tick).done), false, this), from, from + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            onTick(); onEdit()
        }
    }
    private fun pictureAt(x: Float, y: Float): Pair<Obj.Image, Int>? {
        val e = text!!
        val row = rowAt(y) ?: return null
        val a = layout.getLineStart(row)
        val b = layout.getLineEnd(row)
        val span = e.getSpans(a, b, ObjSpan::class.java).firstOrNull { it.obj is Obj.Image && (it.block || abs(layout.getPrimaryHorizontal(e.getSpanStart(it)) + paddingLeft - x) < pictureSize(it.obj, textWidth).first) } ?: return null
        return span.obj as Obj.Image to e.getSpanStart(span)
    }
    private fun linkAt(x: Float, y: Float): String? {
        val offset = getOffsetForPosition(x, y)
        return text!!.getSpans(offset, offset, InkSpan::class.java).firstOrNull { it.tag == "a" }?.href
    }

    // ---- drawing ----
    private val captions = HashMap<String, StaticLayout>()
    private var viewHeight = resources.displayMetrics.heightPixels
    fun picture(id: String): Bitmap? = pictures(id)
    fun pictureSize(image: Obj.Image, width: Int): Pair<Int, Int> {
        val bitmap = picture(image.photo) ?: return width to (width * .66f).toInt()
        val density = resources.displayMetrics.density
        val k = min(min(width / bitmap.width.toFloat(), viewHeight * .6f / bitmap.height), density)
        return max(1, (bitmap.width * k).toInt()) to max(1, (bitmap.height * k).toInt())
    }
    private fun caption(text: String): StaticLayout? = if (text.isBlank()) null else captions.getOrPut("$textWidth/$text") {
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = px(13.5f); typeface = captionFace; textSkewX = -.25f }
        StaticLayout.Builder.obtain(text, 0, text.length, p, textWidth).setAlignment(Layout.Alignment.ALIGN_CENTER).setIncludePad(false).build()
    }
    fun objectHeight(line: Line, spanned: Spanned, start: Int): Float {
        if (line.tag == "hr") return if (line.deco.isEmpty()) leadingPx.toFloat() else px(46f)
        val image = spanned.getSpans(start, start + 1, ObjSpan::class.java).firstOrNull()?.obj as? Obj.Image ?: return px(80f)
        return px(28f) + pictureSize(image, textWidth).second + (caption(image.caption ?: "")?.let { it.height + px(6f) } ?: 0f)
    }
    /** Photos that finished loading change the height of their line. */
    fun picturesChanged() { captions.clear(); respan(true); requestLayout() }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) { super.onSizeChanged(w, h, oldw, oldh); if (w != oldw && lines.any { it.isObject }) post { picturesChanged() } }

    override fun onDraw(canvas: Canvas) {
        decorate(canvas)
        super.onDraw(canvas)
    }

    private val box = RectF()
    private val path = Path()
    private fun decorate(canvas: Canvas) {
        val l = layout ?: return
        val clip = canvas.clipBounds
        pen.style = Paint.Style.FILL
        if (!reading) rules(canvas, clip.top, clip.bottom)
        if (!reading && hintText.isNotEmpty() && (length() == 0 || (length() == 1 && text!![0] == ZERO)) && !special(lines[0])) {
            val p = TextPaint(paint).apply { color = inks.dim }
            canvas.drawText(hintText, paddingLeft.toFloat(), (l.getLineBaseline(0) + totalPaddingTop).toFloat(), p)
        }
        val e = text!!
        for (span in e.getSpans(0, e.length, LineSpan::class.java)) {
            val a = e.getSpanStart(span)
            val firstRow = l.getLineForOffset(a)
            val end = e.getSpanEnd(span)
            val lastRow = l.getLineForOffset(if (end > a && e[end - 1] == '\n') end - 1 else end)
            val top = (l.getLineTop(firstRow) + totalPaddingTop - shift).toFloat()
            val bottom = (l.getLineTop(lastRow + 1) + totalPaddingTop - shift).toFloat() + if (lastRow == l.lineCount - 1) extra else 0
            if (bottom < clip.top - px(60f) || top > clip.bottom + px(20f)) continue
            val base = (l.getLineBaseline(firstRow) + totalPaddingTop).toFloat()
            val x = paddingLeft.toFloat()
            val line = span.line
            when {
                line.tag == "hr" && line.deco.isEmpty() -> { pen.color = inks.line; val y = (top + bottom) / 2; canvas.drawRect(x, y, x + textWidth, y + density, pen) }
                line.tag == "hr" -> tape(canvas, x, top + px(16f), textWidth.toFloat(), px(14f), when (line.deco) { "washi-pink" -> 0xCFA9B0; "washi-mint" -> 0xA8BFB0; "washi-sky" -> 0xA3BAC7; "washi-sun" -> 0xD4BC88; else -> 0xBCB0C7 })
                line.tag == "figure" -> figure(canvas, x, top, e.getSpans(a, a + 1, ObjSpan::class.java).firstOrNull()?.obj as? Obj.Image)
            }
            if (line.quote != 0) { pen.color = inks.gold; canvas.drawRect(x, top + if (span.first) fontPx * .5f else 0f, x + px(2.5f), bottom - if (span.last) fontPx * .5f else 0f, pen) }
            if (line.isCard) card(canvas, span, x, top, bottom)
            if (line.tick >= 0) drawTick(canvas, x + span.getLeadingMargin(true) - px(27f), base, line.tick == 1)
            if (line.list.isNotEmpty() && !line.soft) {
                val right = x + span.getLeadingMargin(true)
                val p = TextPaint(paint).apply { color = inks.ink }
                if (line.list.substringAfterLast('/').startsWith("ol")) { val label = "${span.number}."; canvas.drawText(label, right - p.measureText(label) - fontPx * .35f, base, p) }
                else { pen.color = inks.ink; canvas.drawCircle(right - fontPx * .72f, base - fontPx * .3f, fontPx * .13f, pen) }
            }
        }
    }

    private fun rules(canvas: Canvas, top: Int, bottom: Int) {
        pen.color = inks.rule
        if (ruled == "margin") { pen.color = 0x598F2D1F; canvas.drawRect(px(8f) - px(16f) + paddingLeft, 0f, px(9.2f) - px(16f) + paddingLeft, height.toFloat(), pen); pen.color = inks.rule }
        when (ruled) {
            "ruled", "cream", "vintage", "margin" -> { var k = max(1, top / leadingPx); while (k * leadingPx <= min(height, bottom)) { canvas.drawRect(0f, k * leadingPx - density, width.toFloat(), (k * leadingPx).toFloat(), pen); k++ } }
            "grid" -> {
                val step = px(20f)
                var y = (top / step).toInt() * step
                while (y <= min(height, bottom)) { canvas.drawRect(0f, y, width.toFloat(), y + px(.8f), pen); y += step }
                var x = 0f
                while (x <= width) { canvas.drawRect(x, max(0, top).toFloat(), x + px(.8f), min(height, bottom).toFloat(), pen); x += step }
            }
            "dotted" -> { val step = px(18f); var y = (top / step).toInt() * step + step / 2; while (y <= min(height, bottom)) { var x = step / 2; while (x <= width) { canvas.drawCircle(x, y, px(1.1f), pen); x += step }; y += step } }
        }
    }

    fun drawTick(canvas: Canvas, x: Float, baseline: Float, done: Boolean) {
        val y = baseline - px(17f)
        box.set(x + px(.75f), y + px(.75f), x + px(19.25f), y + px(19.25f))
        pen.style = Paint.Style.FILL
        pen.color = if (done) inks.accent else inks.paper
        canvas.drawRoundRect(box, px(4f), px(4f), pen)
        pen.style = Paint.Style.STROKE
        pen.strokeWidth = px(1.5f)
        pen.color = inks.accent
        canvas.drawRoundRect(box, px(4f), px(4f), pen)
        if (done) {
            pen.color = inks.onAccent
            pen.strokeWidth = px(2f)
            path.reset()
            path.moveTo(x + px(5.2f), y + px(10.2f)); path.lineTo(x + px(8.6f), y + px(13.8f)); path.lineTo(x + px(15f), y + px(6.6f))
            canvas.drawPath(path, pen)
        }
        pen.style = Paint.Style.FILL
    }

    private fun tape(canvas: Canvas, x: Float, y: Float, w: Float, h: Float, color: Int) {
        pen.color = color or (0xD9 shl 24)
        canvas.drawRect(x, y, x + w, y + h, pen)
        canvas.save()
        canvas.clipRect(x, y, x + w, y + h)
        pen.color = 0x3DFFFFFF
        pen.strokeWidth = px(4f)
        pen.style = Paint.Style.STROKE
        var k = x - h
        while (k < x + w + h) { canvas.drawLine(k, y + h, k + h, y, pen); k += px(11.3f) }
        pen.style = Paint.Style.FILL
        canvas.restore()
    }

    private fun card(canvas: Canvas, span: LineSpan, x: Float, top: Float, bottom: Float) {
        val sticky = span.line.deco.startsWith("sticky")
        val a = top + if (span.first) px(16f) else 0f
        val b = bottom - if (span.last) (if (sticky) px(16f) else px(14f)) else 0f
        val left = if (sticky) x + px(2f) else x
        val right = x + textWidth + px(6f)
        pen.color = when (span.line.deco) { "sticky-yellow" -> 0xFFECE0B8.toInt(); "sticky-pink" -> 0xFFE6CFD2.toInt(); "sticky-mint" -> 0xFFCFDCD0.toInt(); "sticky-sky" -> 0xFFCCD8DE.toInt(); "sticky-lilac" -> 0xFFDAD3E0.toInt(); else -> inks.wash }
        box.set(left, a, right, b)
        if (sticky && span.first && span.last) pen.setShadowLayer(px(5f), 0f, px(3f), 0x33000000)
        canvas.drawRect(box, pen)
        pen.clearShadowLayer()
        if (!sticky) {
            pen.color = inks.line
            canvas.drawRect(left, a, left + density, b, pen)
            canvas.drawRect(right - density, a, right, b, pen)
            if (span.first) canvas.drawRect(left, a, right, a + density, pen)
            if (span.last) canvas.drawRect(left, b - density, right, b, pen)
        }
        if (!span.first) return
        if (sticky) { val mid = (left + right) / 2; tape(canvas, mid - px(26f), a - px(8f), px(52f), px(15f), when (span.line.deco) { "sticky-pink" -> 0xB8C7B8; "sticky-mint", "sticky-sky" -> 0xD4C196; else -> 0xCBB28E }) } else {
            canvas.save()
            canvas.translate(left + px(14f), a - px(12f))
            val k = px(34f) / 38f
            canvas.scale(k, k)
            pen.style = Paint.Style.STROKE
            pen.strokeWidth = 1.8f
            pen.strokeCap = Paint.Cap.ROUND
            pen.color = 0xFF875F22.toInt()
            path.reset()
            path.moveTo(3f, 13f); path.rLineTo(0f, 17f); path.arcTo(3f, 25f, 13f, 35f, 180f, -180f, false); path.lineTo(13f, 8f); path.arcTo(5f, 4f, 13f, 12f, 0f, -180f, false)
            path.lineTo(5f, 28f); path.arcTo(5f, 26.4f, 8.2f, 29.6f, 180f, -180f, false); path.lineTo(8.2f, 13f)
            canvas.drawPath(path, pen)
            pen.style = Paint.Style.FILL
            canvas.restore()
        }
    }

    private fun figure(canvas: Canvas, x: Float, top: Float, image: Obj.Image?) {
        if (image == null) return
        val (w, h) = pictureSize(image, textWidth)
        val left = x + (textWidth - w) / 2f
        val y = top + px(14f)
        box.set(left, y, left + w, y + h)
        val bitmap = picture(image.photo)
        canvas.save()
        path.reset()
        path.addRoundRect(box, px(6f), px(6f), Path.Direction.CW)
        canvas.clipPath(path)
        if (bitmap == null) { pen.color = inks.wash; canvas.drawRect(box, pen) } else canvas.drawBitmap(bitmap, null, box, smooth)
        canvas.restore()
        caption(image.caption ?: "")?.let {
            it.paint.color = inks.sub
            canvas.save()
            canvas.translate(x, y + h + px(6f))
            it.draw(canvas)
            canvas.restore()
        }
    }

    /** A caret of the height of the letters, whatever space the line has above and below. */
    private inner class Caret : Drawable() {
        private val ink = Paint()
        override fun getIntrinsicWidth() = px(2f).roundToInt()
        override fun draw(canvas: Canvas) {
            val (top, bottom) = caret() ?: return
            ink.color = inks.accent
            canvas.drawRect(bounds.left.toFloat(), max(top, bounds.top.toFloat() - fontPx), bounds.right.toFloat(), bottom, ink)
        }
        override fun setAlpha(alpha: Int) = Unit
        override fun setColorFilter(colorFilter: ColorFilter?) = Unit
        @Deprecated("Deprecated in Java") override fun getOpacity() = PixelFormat.TRANSLUCENT
    }
}
