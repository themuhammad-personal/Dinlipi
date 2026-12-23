package com.themuhammad.dinlipi.data

import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

/** Stands for a checkbox inside a sentence, a photo or a divider in [RichDoc.text]. */
const val OBJ = '\uFFFC'

/**
 * One line of an entry, separated by '\n' in [RichDoc.text]. A [soft] line continues the
 * element of the line above after a <br>. [list] is a path of "ul3/ol4" segments (type and
 * group number), [quote] the number of the surrounding blockquote, [tick] -1, 0 or 1.
 */
data class Line(
    val tag: String = "", val soft: Boolean = false, val quote: Int = 0, val list: String = "", val tick: Int = -1,
    val deco: String = "", val align: String = "", val indent: String = "",
) {
    val isObject: Boolean get() = tag == "hr" || tag == "figure"
    val isHeading: Boolean get() = tag == "h1" || tag == "h2" || tag == "h3"
    val isCard: Boolean get() = deco.startsWith("sticky") || deco == "clip"
}

/** An inline element over [start, end): a tag, its canonical style text, and a link target. */
data class Mark(val start: Int, val end: Int, val tag: String, val css: String = "", val href: String = "")

sealed interface Obj {
    data class Tick(val done: Boolean) : Obj
    data class Image(val photo: String, val alt: String, val caption: String?) : Obj
}

/** An entry as text, lines and marks. [parse] and [html] are inverse for the HTML the web app writes. */
class RichDoc(val text: String, val lines: List<Line>, val marks: List<Mark>, val objects: Map<Int, Obj>) {

    fun html(en: Boolean = false): String {
        if (lines.size == 1 && lines[0] == Line() && text.all { it == ZERO }) return ""
        val out = StringBuilder()
        val starts = IntArray(lines.size)
        var at = 0
        for (i in lines.indices) {
            starts[i] = at
            at = text.indexOf('\n', at).let { if (it < 0 || i == lines.lastIndex) text.length else it } + 1
        }
        fun end(i: Int) = if (i == lines.lastIndex) text.length else starts[i + 1] - 1
        var quote = 0
        var stack = emptyList<String>()
        var bare = false
        fun closeLists(keep: Int) {
            for (k in stack.lastIndex downTo keep) out.append("</li></").append(stack[k].take(2)).append('>')
            stack = stack.take(keep)
        }
        var i = 0
        while (i < lines.size) {
            var last = i
            while (last + 1 < lines.size && lines[last + 1].soft && !lines[last + 1].isObject && !lines[i].isObject) last++
            val line = lines[i]
            if (line.quote != quote) {
                closeLists(0)
                if (quote != 0) out.append("</blockquote>")
                if (line.quote != 0) out.append("<blockquote>")
                quote = line.quote
                bare = false
            }
            val path = if (line.list.isEmpty()) emptyList() else line.list.split('/')
            val shared = stack.zip(path).takeWhile { it.first == it.second }.size
            closeLists(shared)
            if (path.isNotEmpty()) {
                if (shared == path.size) out.append("</li>").append(open("li", line)) else for (k in shared until path.size) {
                    out.append('<').append(path[k].take(2)).append('>').append(if (k == path.lastIndex) open("li", line) else "<li>")
                }
                stack = path
            }
            val image = if (line.tag == "figure") objects[starts[i]] as? Obj.Image else null
            when {
                line.tag == "hr" -> { out.append(if (line.deco.isEmpty()) "<hr>" else "<hr data-deco=\"${line.deco}\">"); bare = false }
                line.tag == "figure" -> {
                    if (image != null) {
                        out.append("<figure contenteditable=\"false\">").append(img(image))
                        if (image.caption != null) out.append("<figcaption>").append(Sanitize.escape(image.caption)).append("</figcaption>")
                        out.append("</figure>")
                    }
                    bare = false
                }
                else -> {
                    val body = inline(starts[i], end(last), line.tick, en)
                    val plain = line.tag.isEmpty() && line.tick < 0 && line.deco.isEmpty() && line.align.isEmpty() && line.indent.isEmpty()
                    if (path.isNotEmpty() || (plain && !bare)) {
                        out.append(body)
                        bare = path.isEmpty()
                    } else {
                        val tag = line.tag.ifEmpty { if (quote != 0) "p" else "div" }
                        out.append(open(tag, line)).append(body).append("</").append(tag).append('>')
                        bare = false
                    }
                }
            }
            i = last + 1
        }
        closeLists(0)
        if (quote != 0) out.append("</blockquote>")
        return out.toString()
    }

    private fun open(tag: String, line: Line): String {
        val styles = ArrayList<String>(2)
        if (line.align.isNotEmpty()) styles += "text-align:${line.align}"
        if (line.indent.isNotEmpty()) styles += "margin-left:${line.indent}"
        return buildString {
            append('<').append(tag)
            if (line.isCard && (tag == "p" || tag == "div")) append(" data-deco=\"").append(line.deco).append('"')
            if (styles.isNotEmpty()) append(" style=\"").append(styles.joinToString(";")).append('"')
            append('>')
        }
    }

    private fun img(image: Obj.Image) = "<img data-photo=\"${image.photo}\" alt=\"${Sanitize.escape(image.alt)}\" loading=\"lazy\">"

    private fun inline(from: Int, to: Int, tick: Int, en: Boolean): String {
        val out = StringBuilder()
        if (tick >= 0) out.append(Sanitize.tick(tick == 1, en))
        val active = marks.filter { it.start < to && it.end > from && it.end > it.start }.sortedWith(compareBy({ it.start }, { -it.end }))
        val open = ArrayList<Mark>()
        fun closing(mark: Mark) = "</${mark.tag}>"
        fun opening(mark: Mark) = when {
            mark.tag == "a" -> "<a href=\"${Sanitize.escape(mark.href)}\" target=\"_blank\" rel=\"noopener noreferrer\"${if (mark.css.isEmpty()) "" else " style=\"${mark.css}\""}>"
            mark.css.isEmpty() -> "<${mark.tag}>"
            else -> "<${mark.tag} style=\"${mark.css}\">"
        }
        fun sync(at: Int) {
            val wanted = active.filter { it.start <= at && it.end > at }
            var same = 0
            while (same < open.size && same < wanted.size && open[same] === wanted[same]) same++
            for (k in open.lastIndex downTo same) out.append(closing(open.removeAt(k)))
            for (k in same until wanted.size) { open += wanted[k]; out.append(opening(wanted[k])) }
        }
        for (k in from until to) {
            val c = text[k]
            if (c == ZERO) continue
            if (active.isNotEmpty()) sync(k)
            when (c) {
                '\n' -> out.append("<br>")
                OBJ -> when (val o = objects[k]) {
                    is Obj.Tick -> out.append(Sanitize.tick(o.done, en))
                    is Obj.Image -> out.append(img(o))
                    null -> Unit
                }
                '&', '<', '>', '"', '\'' -> out.append("&#").append(c.code).append(';')
                else -> out.append(c)
            }
        }
        for (k in open.lastIndex downTo 0) out.append(closing(open[k]))
        // An empty line needs a <br> to keep its height; so does an empty last line after a <br>.
        val empty = (from until to).all { text[it] == ZERO }
        if (empty || (to > from && text[to - 1] == '\n')) out.append("<br>")
        return out.toString()
    }

    companion object {
        /** Keeps the style of an empty last line in the native text layout; never saved. */
        const val ZERO = '\u200B'
        private val blocks = setOf("p", "div", "h1", "h2", "h3", "blockquote", "ul", "ol", "li", "hr", "figure", "figcaption")

        fun parse(html: String): RichDoc {
            val reader = Reader()
            reader.flow(Jsoup.parseBodyFragment(html).body().childNodes(), Line())
            if (reader.lines.isEmpty()) reader.lines += Line()
            return RichDoc(reader.text.toString(), reader.lines, reader.marks.filter { it.end > it.start }, reader.objects)
        }

        /** `Ui`: plain text with [ ] and [x], as used for previews, search, counts and exports. */
        fun plain(html: String): String {
            if (html.isEmpty()) return ""
            val doc = parse(html)
            val out = StringBuilder()
            var at = 0
            for ((i, line) in doc.lines.withIndex()) {
                val end = if (i == doc.lines.lastIndex) doc.text.length else doc.text.indexOf('\n', at)
                if (i > 0) out.append('\n')
                if (line.tick >= 0) out.append(if (line.tick == 1) "[x] " else "[ ] ")
                for (k in at until end) when (val c = doc.text[k]) {
                    OBJ -> when (val o = doc.objects[k]) {
                        is Obj.Tick -> out.append(if (o.done) "[x] " else "[ ] ")
                        is Obj.Image -> out.append(o.caption ?: "")
                        null -> Unit
                    }
                    '\u00a0' -> out.append(' ')
                    else -> out.append(c)
                }
                at = end + 1
            }
            return out.toString().replace(Regex("\n{3,}"), "\n\n").jsTrim()
        }

        private fun styles(css: String): Map<String, String> = css.split(';').mapNotNull { part ->
            val at = part.indexOf(':')
            if (at <= 0) null else part.substring(0, at).trim() to part.substring(at + 1).trim()
        }.toMap()
    }

    private class Reader {
        val text = StringBuilder()
        val lines = ArrayList<Line>()
        val marks = ArrayList<Mark>()
        val objects = HashMap<Int, Obj>()
        private var open = false
        private var pending = false
        private var groups = 0

        private fun begin(line: Line) {
            if (lines.isNotEmpty()) text.append('\n')
            lines += line
            open = true
            pending = false
        }

        /** Makes sure inline content has a line to stand on. */
        private fun ensure(base: Line) {
            if (!open) begin(base) else if (pending) begin(lines.last().copy(soft = true, tick = -1))
        }

        private fun close() { open = false; pending = false }

        private fun blank() = lines.isNotEmpty() && (text.isEmpty() || text.last() == '\n') && !lines.last().soft

        fun flow(nodes: List<Node>, base: Line) {
            for (node in nodes) {
                if (node is TextNode) {
                    val value = node.wholeText
                    if (value.isEmpty() || (!open && value.isBlank() && value.contains('\n'))) continue
                    for ((i, part) in value.replace("\r", "").replace(ZERO.toString(), "").split('\n').withIndex()) {
                        if (i > 0) { ensure(base); pending = true }
                        if (part.isNotEmpty()) { ensure(base); text.append(part) }
                    }
                    continue
                }
                if (node !is Element) continue
                val tag = node.tagName().lowercase()
                when {
                    tag == "br" -> { ensure(base); pending = true }
                    tag == "span" && node.hasAttr("data-tick") -> {
                        ensure(base)
                        val done = node.attr("data-tick") == "1"
                        val line = lines.last()
                        if (blank() && line.tick < 0 && (line.tag == "p" || line.tag == "div")) lines[lines.lastIndex] = line.copy(tick = if (done) 1 else 0)
                        else { objects[text.length] = Obj.Tick(done); text.append(OBJ) }
                    }
                    tag == "img" -> { ensure(base); objects[text.length] = Obj.Image(node.attr("data-photo"), node.attr("alt"), null); text.append(OBJ) }
                    tag == "hr" -> { close(); begin(base.copy(tag = "hr", deco = node.attr("data-deco"), tick = -1, align = "", indent = "")); text.append(OBJ); close() }
                    tag == "figure" -> {
                        val image = node.selectFirst("img")
                        if (image == null) { close(); flow(node.childNodes(), base); close() } else {
                            close()
                            begin(base.copy(tag = "figure", deco = "", tick = -1, align = "", indent = ""))
                            objects[text.length] = Obj.Image(image.attr("data-photo"), image.attr("alt"), node.selectFirst("figcaption")?.wholeText())
                            text.append(OBJ)
                            close()
                        }
                    }
                    tag == "blockquote" -> { close(); flow(node.childNodes(), base.copy(tag = "", quote = ++groups)); close() }
                    tag == "ul" || tag == "ol" -> {
                        close()
                        val path = (if (base.list.isEmpty()) "" else base.list + "/") + tag + ++groups
                        for (item in node.childNodes()) {
                            if (item is TextNode && item.wholeText.isBlank()) continue
                            val before = lines.size
                            val line = attributes(item, Line(tag = "li", quote = base.quote, list = path))
                            block(if (item is Element && item.tagName() == "li") item.childNodes() else listOf(item), line, item)
                            if (lines.size == before) begin(line)
                            close()
                        }
                    }
                    tag in blocks -> {
                        // A block inside a card stays part of the card, after a line break.
                        if (base.isCard && lines.isNotEmpty() && lines.last().deco == base.deco) {
                            if (open && !blank()) pending = true
                            block(node.childNodes(), base, node)
                            if (open) pending = true
                        } else {
                            close()
                            val own = if (tag == "li" || tag == "figcaption") "div" else tag
                            val inside = if (base.list.isNotEmpty() && base.tag == "li") base.copy(soft = lines.isNotEmpty() && lines.last().list == base.list && node.previousSibling() != null) else base.copy(tag = own)
                            block(node.childNodes(), attributes(node, inside), node)
                            close()
                        }
                    }
                    else -> {
                        val from = text.length
                        val slot = marks.size // The outer element comes before the ones inside it.
                        val opened = open && !pending
                        flow(node.childNodes(), base)
                        val start = if (!opened && from < text.length && text[from] == '\n') from + 1 else from
                        if (text.length > start) marks.add(slot, Mark(start, text.length, tag, node.attr("style").trim().trimEnd(';'), if (tag == "a") node.attr("href") else ""))
                    }
                }
            }
        }

        /** Block content; colours and weights set on the block itself become an inline mark. */
        private fun block(nodes: List<Node>, line: Line, owner: Node) {
            val from = text.length
            val slot = marks.size
            flow(nodes, line)
            if (owner !is Element) return
            val css = styles(owner.attr("style")).filterKeys { it != "text-align" && it != "margin-left" }
            if (css.isEmpty()) return
            val start = if (from < text.length && text[from] == '\n') from + 1 else from
            if (text.length > start) marks.add(slot, Mark(start, text.length, "span", css.entries.joinToString(";") { "${it.key}:${it.value}" }))
        }

        private fun attributes(node: Node, base: Line): Line {
            if (node !is Element) return base
            val css = styles(node.attr("style"))
            return base.copy(
                deco = node.attr("data-deco").ifEmpty { base.deco },
                align = css["text-align"] ?: base.align,
                indent = css["margin-left"] ?: base.indent,
            )
        }
    }
}
