package com.themuhammad.dinlipi.app

import android.app.Activity
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.LeadingMarginSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan
import com.themuhammad.dinlipi.data.Note
import com.themuhammad.dinlipi.data.OBJ
import com.themuhammad.dinlipi.data.Obj
import com.themuhammad.dinlipi.data.RichDoc
import com.themuhammad.dinlipi.ui.Pictures
import com.themuhammad.dinlipi.ui.editor.InkSpan
import com.themuhammad.dinlipi.ui.theme.Fonts
import java.io.FileOutputStream

/** `pu`: entries on paper or in a PDF, drawn with the system print service (18 mm margins, 17px Tiro Bangla). */
object PrintedPages {
    private sealed interface Block { class Text(val layout: StaticLayout, val gap: Float) : Block; class Picture(val id: String, val caption: StaticLayout?) : Block; object Break : Block; object Rule : Block }

    fun print(activity: Activity, app: Diary, title: String, notes: List<Note>) {
        val fonts = Fonts(activity)
        val manager = activity.getSystemService(PrintManager::class.java)
        manager.print(title, object : PrintDocumentAdapter() {
            private var attributes: PrintAttributes? = null
            override fun onLayout(old: PrintAttributes?, new: PrintAttributes, cancel: CancellationSignal?, callback: LayoutResultCallback, extras: Bundle?) {
                attributes = new
                callback.onLayoutFinished(PrintDocumentInfo.Builder("$title.pdf").setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).build(), old != new)
            }
            override fun onWrite(pages: Array<out PageRange>, destination: ParcelFileDescriptor, cancel: CancellationSignal?, callback: WriteResultCallback) {
                val pdf = PrintedPdfDocument(activity, attributes!!)
                try {
                    render(pdf, app, notes, fonts.serifFace(false))
                    FileOutputStream(destination.fileDescriptor).use { pdf.writeTo(it) }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) { callback.onWriteFailed(e.message) } finally { pdf.close() }
            }
        }, null)
    }

    /** Points: 1 CSS px = 0.75 pt. */
    fun render(pdf: PdfDocument, app: Diary, notes: List<Note>, face: Typeface, pageWidth: Int = (pdf as? PrintedPdfDocument)?.pageWidth ?: 595, pageHeight: Int = (pdf as? PrintedPdfDocument)?.pageHeight ?: 842): Int {
        val margin = 51f
        val width = (pageWidth - margin * 2).toInt()
        var number = 0
        var page: PdfDocument.Page? = null
        var y = 0f
        fun next() { page?.let { pdf.finishPage(it) }; page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, ++number).create()); y = margin }
        val rule = Paint().apply { color = 0xFFCAA57B.toInt() }
        for (block in blocks(app, notes, face, width)) when (block) {
            is Block.Break -> next()
            is Block.Rule -> { page!!.canvas.drawRect(margin, y + 6, margin + width, y + 6.7f, rule); y += 18 }
            is Block.Picture -> {
                val photo = app.lib().photos[block.id]
                val bitmap = photo?.let { Pictures.photo(block.id, it, 1440) } ?: continue
                val k = minOf(width / bitmap.width.toFloat(), pageHeight * .6f / bitmap.height, .75f)
                val h = bitmap.height * k + (block.caption?.height ?: 0) + 24
                if (y + h > pageHeight - margin && y > margin) next()
                val x = margin + (width - bitmap.width * k) / 2
                page!!.canvas.drawBitmap(bitmap, null, RectF(x, y + 8, x + bitmap.width * k, y + 8 + bitmap.height * k), Paint(Paint.FILTER_BITMAP_FLAG))
                block.caption?.let { val c = page!!.canvas; c.save(); c.translate(margin, y + 12 + bitmap.height * k); it.draw(c); c.restore() }
                y += h
            }
            is Block.Text -> {
                val l = block.layout
                var line = 0
                while (line < l.lineCount) {
                    val from = l.getLineTop(line)
                    var to = line
                    while (to < l.lineCount && y + l.getLineBottom(to) - from <= pageHeight - margin) to++
                    if (to == line) { if (y > margin) { next(); continue } else to = line + 1 }
                    val c = page!!.canvas
                    c.save()
                    c.clipRect(0f, y - 2, pageWidth.toFloat(), y + l.getLineBottom(to - 1) - from + 2)
                    c.translate(margin, y - from)
                    l.draw(c)
                    c.restore()
                    y += l.getLineBottom(to - 1) - from
                    line = to
                    if (line < l.lineCount) next()
                }
                y += block.gap
            }
        }
        page?.let { pdf.finishPage(it) }
        return number
    }

    private fun blocks(app: Diary, notes: List<Note>, face: Typeface, width: Int): List<Block> = buildList {
        fun paint(size: Float, color: Int = 0xFF34241C.toInt(), bold: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; typeface = face; this.color = color; isFakeBoldText = bold }
        fun layout(text: CharSequence, paint: TextPaint, align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL, line: Float = 1.35f) = StaticLayout.Builder.obtain(text, 0, text.length, paint, width).setAlignment(align).setLineSpacing(0f, line).setIncludePad(false).build()
        for (note in notes) {
            add(Block.Break)
            add(Block.Text(layout(app.title(note), paint(21.75f, bold = true), line = 1.2f), 6f))
            add(Block.Text(layout(app.long(app.noteDay(note)) + " · " + app.savedLabel(note), paint(11f, 0xFF73452D.toInt())), 0f))
            add(Block.Rule)
            val doc = RichDoc.parse(note.html)
            var at = 0
            val counters = HashMap<String, Int>()
            for ((i, line) in doc.lines.withIndex()) {
                val end = if (i == doc.lines.lastIndex) doc.text.length else doc.text.indexOf('\n', at)
                val image = doc.objects[at] as? Obj.Image
                if (line.tag == "hr") add(Block.Rule) else if (line.tag == "figure") { if (image != null) add(Block.Picture(image.photo, image.caption?.takeIf { it.isNotBlank() }?.let { layout(it, paint(10f, 0xFF6B5443.toInt()), Layout.Alignment.ALIGN_CENTER) })) } else {
                    val mark = when { line.tick == 1 -> "[x] "; line.tick == 0 -> "[ ] "; line.list.isNotEmpty() && !line.soft -> if (line.list.substringAfterLast('/').startsWith("ol")) "${(counters[line.list] ?: 0) + 1}. ".also { counters[line.list] = (counters[line.list] ?: 0) + 1 } else "• "; else -> "" }
                    val text = SpannableStringBuilder(mark).append(doc.text.substring(at, end).replace(OBJ.toString(), " "))
                    for (m in doc.marks) {
                        val a = maxOf(m.start, at) - at + mark.length
                        val b = minOf(m.end, end) - at + mark.length
                        if (a >= b) continue
                        val s = InkSpan(m.tag, m.css, m.href, com.themuhammad.dinlipi.ui.editor.Inks())
                        fun set(span: Any) = text.setSpan(span, a, b, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        if (s.bold) set(StyleSpan(Typeface.BOLD)); if (s.italic) set(StyleSpan(Typeface.ITALIC)); if (s.under || m.tag == "a") set(UnderlineSpan()); if (s.strike) set(StrikethroughSpan())
                        s.color?.let { set(ForegroundColorSpan(it)) }; s.back?.let { set(BackgroundColorSpan(it)) }
                    }
                    val indent = (if (line.list.isNotEmpty()) 14 * (line.list.count { it == '/' } + 1) else 0) + (if (line.quote != 0) 14 else 0) + ((line.indent.removeSuffix("em").toFloatOrNull() ?: 0f) * 12.75f).toInt()
                    if (indent > 0) text.setSpan(LeadingMarginSpan.Standard(indent), 0, text.length, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
                    if (line.isHeading) text.setSpan(RelativeSizeSpan(when (line.tag) { "h1" -> 1.35f; "h2" -> 1.2f; else -> 1.08f }), 0, text.length, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
                    if (text.isEmpty()) text.append(" ")
                    add(Block.Text(layout(text, paint(12.75f, bold = line.isHeading), when (line.align) { "center" -> Layout.Alignment.ALIGN_CENTER; "right" -> Layout.Alignment.ALIGN_OPPOSITE; else -> Layout.Alignment.ALIGN_NORMAL }), 2f))
                }
                at = end + 1
            }
            for ((label, value) in Exports.details(app, note)) add(Block.Text(layout("$label: $value", paint(12.75f)), 6f))
        }
    }
}
