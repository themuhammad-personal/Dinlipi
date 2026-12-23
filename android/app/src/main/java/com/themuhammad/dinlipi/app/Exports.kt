package com.themuhammad.dinlipi.app

import android.net.Uri
import com.themuhammad.dinlipi.data.Note
import com.themuhammad.dinlipi.data.Sanitize
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

/** What only the system can do. The activity implements it; tests use their own. */
interface Platform {
    fun pickPhoto(camera: Boolean, result: (Uri) -> Unit)
    fun createFile(name: String, mime: String, bytes: ByteArray, done: (Boolean) -> Unit)
    fun openBackup(result: (String?) -> Unit)
    fun share(title: String, text: String): Boolean
    fun copy(text: String)
    fun print(title: String, notes: List<Note>)
    fun browse(url: String)
}

/** `va`, `Ul`, `Lt` and `xl` of engine.js: entries as text, Markdown and printable HTML. */
object Exports {
    fun details(app: Diary, note: Note): List<Pair<String, String>> = listOf(
        app.u("মন", "Mood") to (if (note.mood == 0) "" else app.moodName(note)), app.u("প্রাণশক্তি", "Energy") to (if (note.energy == 0) "" else app.q(note.energy) + "/" + app.q(5)),
        app.u("অনুভূতি", "Feeling") to note.feeling, app.u("কৃতজ্ঞতা", "Gratitude") to note.thanks, app.u("দিনের সেরা মুহূর্ত", "Highlight") to note.highlight,
        app.u("আবহাওয়া ও স্থান", "Weather and place") to note.weather, app.u("ট্যাগ", "Tags") to note.tags.mapNotNull { app.lib().tag(it)?.name }.joinToString(" ") { "#$it" },
    ).filter { it.second.isNotEmpty() }

    fun text(app: Diary, note: Note, markdown: Boolean): String = listOf(
        (if (markdown) "# " else "") + app.title(note), app.long(app.noteDay(note), "date") + " · " + app.savedLabel(note),
        if (markdown) markdown(app, note.html) else note.plain, details(app, note).joinToString("\n") { "${it.first}: ${it.second}" },
    ).filter { it.isNotEmpty() }.joinToString("\n\n")

    private val special = Regex("[\\\\`*_\\[\\]<>]")
    fun markdown(app: Diary, html: String): String {
        fun walk(node: Node): String {
            if (node is TextNode) return special.replace(node.wholeText) { "\\" + it.value }
            if (node !is Element) return ""
            val body = node.childNodes().joinToString("") { walk(it) }
            return when (node.tagName()) {
                "div", "p" -> (if (node.previousSibling() != null) "\n\n" else "") + body + "\n\n"
                "br" -> "  \n"
                "hr" -> "\n\n---\n\n"
                "h1", "h2", "h3" -> "\n\n" + "#".repeat(node.tagName()[1].digitToInt() + 1) + " " + body + "\n\n"
                "strong", "b" -> "**$body**"
                "em", "i" -> "*$body*"
                "u" -> "<u>$body</u>"
                "strike", "s" -> "~~$body~~"
                "blockquote" -> "\n\n> " + body.trim().replace("\n", "\n> ") + "\n\n"
                "a" -> "[$body](" + node.attr("href").replace(")", "%29") + ")"
                "li" -> (if (node.parent()?.tagName() == "ol") "${node.elementSiblingIndex() + 1}. " else "- ") + body.trim() + "\n"
                "ul", "ol" -> "\n\n$body\n\n"
                "img" -> "\n\n![${node.attr("alt").replace(Regex("[\\[\\]]"), "")}](${app.lib().photos[node.attr("data-photo")]?.text() ?: ""})\n\n"
                "figcaption" -> if (body.isEmpty()) "" else "\n\n*$body*\n\n"
                "span" -> if (node.hasAttr("data-tick")) (if (node.attr("data-tick") == "1") "- [x] " else "- [ ] ") else body
                else -> body
            }
        }
        return Jsoup.parseBodyFragment(html).body().childNodes().joinToString("") { walk(it) }.replace(Regex("\n{3,}"), "\n\n").trim()
    }

    private const val STYLE = "@page{margin:18mm} .printed{color:#34241c;background:#fffdf8;font:17px/1.85 'Tiro Bangla','Noto Serif Bengali',serif;max-width:780px;padding:24px;margin:auto;overflow-wrap:anywhere;white-space:normal}.printed article+article{break-before:page;page-break-before:always}.printed article{padding-top:18px}.printed h1{font-size:29px;margin:0 0 8px}.printed time{display:block;color:#73452d;border-bottom:1px solid #caa57b;padding-bottom:10px;margin-bottom:20px}.printed figure{margin:18px auto;text-align:center;break-inside:avoid}.printed img{display:block;margin:auto;max-width:100%;max-height:65vh}.printed a{color:#7e4325}.printed blockquote{border-left:3px solid #b2844d;padding-left:16px}.printed .extras{white-space:pre-wrap;margin-top:18px}.printed [data-tick]::before{content:'[ ] '}.printed [data-tick='1']::before{content:'[x] '}.printed .bodycopy{white-space:pre-wrap}"
    private val photo = Regex("data-photo=\"([\\w-]+)\"")

    fun page(app: Diary, notes: List<Note>, title: String): String {
        val k = Sanitize::escape
        val articles = notes.joinToString("") { note ->
            val body = photo.replace(note.html) { "src=\"${app.lib().photos[it.groupValues[1]]?.text() ?: ""}\"" }.replace("loading=\"lazy\"", "loading=\"eager\"")
            "<article><h1>${k(app.title(note))}</h1><time>${k(app.long(app.noteDay(note)) + " · " + app.savedLabel(note))}</time><div class=\"bodycopy\">$body</div>" +
                details(app, note).joinToString("") { "<p class=\"extras\"><b>${k(it.first)}</b>: ${k(it.second)}</p>" } + "</article>"
        }
        return "<!DOCTYPE html><html lang=\"${app.prefs.lang}\"><head><meta charset=\"UTF-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"><title>${k(title)}</title></head><body><style>$STYLE</style><div class=\"printed\">$articles</div></body></html>"
    }
}
