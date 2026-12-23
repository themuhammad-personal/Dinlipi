package com.themuhammad.dinlipi.data

import java.net.URI
import kotlin.math.roundToInt
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

/**
 * Port of `Eo` in src/dinlipi/engine.js, the allow-list every entry passes through.
 * The browser reads inline styles through CSSOM; here the style attribute is parsed by
 * hand and serialised the way CSSOM would, so entries written by the web app (already
 * in canonical form) come out byte-for-byte identical.
 */
object Sanitize {
    private val allowed = "P DIV BR B STRONG I EM U S STRIKE H1 H2 H3 BLOCKQUOTE UL OL LI SPAN MARK FONT A HR FIGURE FIGCAPTION IMG SUB SUP".split(" ").toSet()
    private val dropped = setOf("SCRIPT", "STYLE", "TEMPLATE", "IFRAME", "OBJECT", "LINK", "META", "NOSCRIPT")
    private val washi = Regex("^washi-(pink|mint|sky|sun|lilac)$")
    private val sticky = Regex("^(sticky-(yellow|pink|mint|sky|lilac)|clip)$")
    private val color = Regex("^(#[0-9a-f]{3,8}|rgba?\\([\\d.,% ]+\\)|transparent)$", RegexOption.IGNORE_CASE)
    private val decoration = Regex("^(underline|line-through|underline line-through)$")
    private val indent = Regex("^(1\\.5|3|4\\.5|6)em$")
    private val canonical = Regex("^rgba?\\(\\d{1,3}, \\d{1,3}, \\d{1,3}(, [\\d.]+)?\\)$")

    fun escape(value: String?): String {
        val s = value ?: ""
        val out = StringBuilder(s.length + 16)
        for (c in s) if (c == '&' || c == '<' || c == '>' || c == '"' || c == '\'') out.append("&#").append(c.code).append(';') else out.append(c)
        return out.toString()
    }

    fun tick(done: Boolean, en: Boolean): String =
        "<span contenteditable=\"false\" data-tick=\"${if (done) 1 else 0}\" role=\"checkbox\" aria-checked=\"${if (done) "true" else "false"}\" aria-label=\"${if (en) "Completed" else "কাজ শেষ"}\" tabindex=\"0\"></span>"

    fun link(href: String?): String {
        try {
            val uri = URI((href ?: "").trim())
            val scheme = uri.scheme?.lowercase() ?: return ""
            if (scheme != "http" && scheme != "https" && scheme != "mailto") return ""
            val text = uri.toString()
            // `new URL(x).href` gives a bare origin its root path.
            return if (scheme != "mailto" && uri.rawPath.isNullOrEmpty() && uri.rawQuery == null && uri.rawFragment == null) "$text/" else text
        } catch (_: Exception) {
            return ""
        }
    }

    private fun accepted(value: String?): String = if (value != null && color.matches(value)) value else ""

    /** The CSSOM serialisation of a colour that `ea()` would accept, or "" when it would not. */
    private fun cssom(raw: String?): String {
        val value = raw?.trim() ?: return ""
        if (!color.matches(value)) return ""
        if (value.equals("transparent", true)) return "transparent"
        if (value.startsWith("#")) {
            val hex = value.substring(1)
            val digits = when (hex.length) {
                3, 4 -> hex.map { "$it$it" }.joinToString("")
                6, 8 -> hex
                else -> return ""
            }
            val r = digits.substring(0, 2).toInt(16)
            val g = digits.substring(2, 4).toInt(16)
            val b = digits.substring(4, 6).toInt(16)
            if (digits.length == 6) return "rgb($r, $g, $b)"
            val a = digits.substring(6, 8).toInt(16)
            if (a == 255) return "rgb($r, $g, $b)"
            val two = (a / 255.0 * 100).roundToInt() / 100.0
            val alpha = if ((two * 255).roundToInt() == a) two else (a / 255.0 * 1000).roundToInt() / 1000.0
            return "rgba($r, $g, $b, ${jsNumber(alpha).content})"
        }
        if (canonical.matches(value)) return value
        val parts = value.substringAfter('(').substringBeforeLast(')').split(',', ' ').filter { it.isNotEmpty() }
        if (parts.size !in 3..4 || parts.any { it.endsWith("%") }) return ""
        val numbers = parts.map { it.toDoubleOrNull() ?: return "" }
        val rgb = numbers.take(3).joinToString(", ") { it.roundToInt().coerceIn(0, 255).toString() }
        return if (numbers.size == 4 && numbers[3] < 1) "rgba($rgb, ${jsNumber(numbers[3].coerceIn(0.0, 1.0)).content})" else "rgb($rgb)"
    }

    private fun declarations(style: String): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        for (part in style.split(';')) {
            val at = part.indexOf(':')
            if (at <= 0) continue
            map[part.substring(0, at).trim().lowercase()] = part.substring(at + 1).trim()
        }
        return map
    }

    private fun walk(node: Node, depth: Int, en: Boolean): String {
        if (node is TextNode) return escape(node.wholeText)
        if (node !is Element || depth > 80 || node.tag().namespace() != "http://www.w3.org/1999/xhtml") return ""
        val tag = node.tagName().uppercase()
        if (tag in dropped) return ""
        if (tag == "SPAN" && node.hasAttr("data-tick")) return tick(node.attr("data-tick") == "1", en)
        if (tag == "IMG") {
            val photo = node.attr("data-photo")
            return if (node.hasAttr("data-photo") && Schema.validId(photo)) "<img data-photo=\"$photo\" alt=\"${escape((if (node.hasAttr("alt")) node.attr("alt") else "").take(300))}\" loading=\"lazy\">" else ""
        }
        if (tag == "HR") {
            val deco = node.attr("data-deco")
            return if (washi.matches(deco)) "<hr data-deco=\"$deco\">" else "<hr>"
        }
        if (tag == "BR") return "<br>"
        val inner = node.childNodes().joinToString("") { walk(it, depth + 1, en) }
        if (tag !in allowed) return inner
        var attributes = ""
        val name = if (tag == "FONT") "span" else tag.lowercase()
        if (tag == "A") {
            val href = link(if (node.hasAttr("href")) node.attr("href") else null)
            if (href.isEmpty()) return inner
            attributes = " href=\"${escape(href)}\" target=\"_blank\" rel=\"noopener noreferrer\""
        }
        if (tag == "FIGURE") attributes = " contenteditable=\"false\""
        if ((tag == "DIV" || tag == "P") && sticky.matches(node.attr("data-deco"))) attributes += " data-deco=\"${node.attr("data-deco")}\""
        val css = declarations(node.attr("style"))
        val styles = ArrayList<String>()
        val ink = cssom(css["color"]).ifEmpty { accepted(if (node.hasAttr("color")) node.attr("color") else null) }
        if (ink.isNotEmpty()) styles += "color:$ink"
        val paint = cssom(css["background-color"])
        if (paint.isNotEmpty()) styles += "background-color:$paint"
        if (css["font-style"] == "italic") styles += "font-style:italic"
        if (css["font-weight"] in setOf("bold", "700", "800", "900")) styles += "font-weight:bold"
        val line = (css["text-decoration-line"] ?: css["text-decoration"] ?: "")
        if (decoration.matches(line)) styles += "text-decoration:$line"
        val align = css["text-align"] ?: (if (node.hasAttr("align")) node.attr("align") else "")
        if (align in setOf("left", "center", "right", "justify")) styles += "text-align:$align"
        val margin = css["margin-left"] ?: ""
        if (indent.matches(margin)) styles += "margin-left:$margin"
        if (styles.isNotEmpty()) attributes += " style=\"${styles.joinToString(";")}\""
        return "<$name$attributes>$inner</$name>"
    }

    fun html(source: String?, en: Boolean = false): String {
        if (source.isNullOrEmpty()) return ""
        return Jsoup.parseBodyFragment(source).body().childNodes().joinToString("") { walk(it, 0, en) }
    }

    private val photoRef = Regex("data-photo=\"([a-zA-Z0-9_-]+)\"")

    /** `Xl`: photo ids referenced by an entry. */
    fun photos(html: String): List<String> = photoRef.findAll(html).map { it.groupValues[1] }.toList()
}
