package com.themuhammad.dinlipi.app

import com.themuhammad.dinlipi.data.Deco
import com.themuhammad.dinlipi.data.Note
import com.themuhammad.dinlipi.data.Sanitize
import com.themuhammad.dinlipi.generated.Generated

/** Page art (`Tt` in engine.js): automatic drawings and the spots new ones are placed at. */
object PageArt {
    class Spot(val x: Double, val y: Double, val s: Double, val r: Double)
    val spots = listOf(Spot(82.0, 83.0, 34.0, 0.0), Spot(18.0, 18.0, 34.0, 0.0), Spot(18.0, 83.0, 34.0, 0.0), Spot(82.0, 17.0, 34.0, 0.0), Spot(86.0, 49.0, 28.0, -4.0), Spot(14.0, 54.0, 28.0, 4.0))
    private val byId = Generated.DESIGNS.associateBy { it.id }
    private val paintings = Generated.DESIGNS.filter { it.kind == "painting" }
    private val strips = Generated.DESIGNS.filter { it.kind == "strip" }
    private val old = mapOf("tea" to ("cha" to "warm"), "hills" to ("pahar" to "leaf"), "stem" to ("shiuli" to "gold"))

    fun design(id: String): Generated.Design? = byId[id]
    fun isStrip(d: Deco) = byId[d.m]?.kind == "strip"

    private fun hash(text: String): Long { var b = 7L; for (c in text) b = (b * 31 + c.code) and 0xFFFFFFFFL; return b }

    /** `Ut`: every page without its own art gets the same drawing each time. */
    fun automatic(note: Note, on: Boolean): List<Deco> {
        if (!on) return emptyList()
        val b = hash(note.day.ifEmpty { note.id })
        val fixed = old[note.art]
        val art = fixed?.let { byId[it.first] } ?: paintings[(b % paintings.size).toInt()]
        val tone = fixed?.second ?: "natural"
        // Reserve the upper left for the title, the date and the first line.
        val spot = spots[((b shr 5) % spots.size).toInt().let { if (it == 1) 2 else it }]
        val list = arrayListOf(Deco(art.id, spot.x, spot.y, spot.s, 0.84, spot.r, ((b shr 7) and 1).toInt(), tone))
        if (note.day.isNotEmpty() && fixed == null) list += Deco(strips[((b shr 9) % strips.size).toInt()].id, 50.0, 100.0, 26.0, 0.88, 0.0, 0, tone)
        return list
    }

    /** `decoAdd`. */
    fun add(art: List<Deco>, id: String): Pair<List<Deco>, Int> {
        val design = byId.getValue(id)
        if (design.kind == "strip") {
            val top = art.any { isStrip(it) && it.y < 50 }
            return art + Deco(id, 50.0, if (top) 100.0 else 0.0, 40.0, 0.98, 0.0, 0, "natural") to art.size
        }
        val corner = design.group == "corner"
        val order = if (corner) listOf(spots[2], spots[0], spots[1], spots[3]) else spots
        val spot = order.firstOrNull { p -> art.none { !isStrip(it) && Math.abs(p.x - it.x) < 23 && Math.abs(p.y - it.y) < 25 } } ?: order[art.size % order.size]
        val new = Deco(
            id, spot.x, minOf(spot.y, 88.0), if (corner) 36.0 else 39.0, 1.0, if (corner && spot.y < 50) 180.0 else spot.r,
            if (corner && (spot.x > 50) == (spot.y > 50)) 1 else 0, "natural",
        )
        return listOf(new) + art to 0
    }
}

/** Starting text of a new page (`kr`, `qi`). */
object Templates {
    private val heads = mapOf(
        "meeting" to (listOf("আলোচ্য বিষয়", "সিদ্ধান্ত", "পরের কাজ") to listOf("Agenda", "Decisions", "Action items")),
        "idea" to (listOf("ভাবনাটা কী?", "কেন দরকার?", "প্রথম পদক্ষেপ") to listOf("The idea", "Why it matters", "First step")),
        "recipe" to (listOf("উপকরণ", "প্রস্তুত প্রণালী", "টুকিটাকি") to listOf("Ingredients", "Method", "Tips")),
        "travel" to (listOf("কোথায় গেলাম", "যা দেখলাম", "মনে রাখব") to listOf("Where I went", "What I saw", "A memory")),
        "thanks" to (listOf("আজ যে তিনটি বিষয়ে কৃতজ্ঞ", "আজকের সেরা মুহূর্ত") to listOf("Three things I appreciate", "Best moment today")),
        "goal" to (listOf("আমার লক্ষ্য", "সময়সীমা", "ছোট ছোট ধাপ") to listOf("My goal", "Deadline", "Small steps")),
    )

    /** Key, icon, Bengali and English name, drawing. */
    class Kind(val id: String, val icon: String, val bn: String, val en: String, val plate: String)
    val kinds = listOf(
        Kind("todo", "todo", "কাজের তালিকা", "To-do", "watch"), Kind("meeting", "meeting", "মিটিং", "Meeting", "boi"),
        Kind("idea", "idea", "নতুন ভাবনা", "Idea", "lantern"), Kind("recipe", "recipe", "রেসিপি", "Recipe", "cha"),
        Kind("travel", "travel", "ভ্রমণকথা", "Travel log", "nouka"), Kind("thanks", "heart", "কৃতজ্ঞতা", "Gratitude", "hridoy"),
        Kind("goal", "goal", "লক্ষ্য", "Goal", "pahar"),
    )

    fun html(id: String, en: Boolean): String {
        val ticks = "<div>${Sanitize.tick(false, en)}<br></div>".repeat(3)
        if (id == "todo") return ticks
        val (bn, english) = heads[id] ?: return ""
        return (if (en) english else bn).withIndex().joinToString("") { (i, head) ->
            "<h2>${Sanitize.escape(head)}</h2>" + when {
                i == 2 && (id == "meeting" || id == "goal") -> ticks
                i == 0 && id == "recipe" -> "<ul><li><br></li></ul>"
                i == 0 && id == "thanks" -> "<ol><li><br></li><li><br></li><li><br></li></ol>"
                else -> "<p><br></p>"
            }
        }
    }

    /** A tag's template: "\n" separates lines. */
    fun lines(text: String): String = text.replace("\\n", "\n").split("\n").joinToString("") { "<p>${Sanitize.escape(it).ifEmpty { "<br>" }}</p>" }
}
