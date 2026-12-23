package com.themuhammad.dinlipi.data

import com.themuhammad.dinlipi.generated.Generated
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min
import kotlin.math.truncate
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class InvalidLibrary : Exception("Invalid data or unsupported version.")

/**
 * The v2 library document of the web app (`P`, `zo`, `An`, `En`, `readVault` and
 * `Tt.clean` in src/dinlipi/engine.js). `normalize` is `En`: it also migrates schema 1.
 */
object Schema {
    const val VERSION = 2
    val COVERS = listOf("brown", "black", "burgundy", "green", "navy", "linen", "kraft", "galaxy", "white", "floral", "map", "foil", "alpona", "islamic", "watercolor", "marble")
    val LABELS = listOf("#844126", "#8c6926", "#3e5f42", "#2f5f66", "#364e73", "#604266", "#823a4b")
    val TONES = listOf("natural", "warm", "leaf", "sky", "rose", "plum", "gold", "ink")
    val THEMES = listOf("auto", "dark", "light", "time")
    val BINDINGS = listOf("stitched", "classic", "simple")
    val PAPERS = listOf("plain", "ruled", "dotted", "grid", "cream", "vintage", "margin")
    val FONTS = listOf("shamim", "fazlay", "fazlaym", "kothakoli", "hadi", "hadimatra", "hadirounded", "tiro", "hind", "serif", "script")
    private val RESERVED = setOf("constructor", "toString", "valueOf", "hasOwnProperty", "isPrototypeOf", "propertyIsEnumerable", "toLocaleString", "__proto__", "__defineGetter__", "__defineSetter__", "__lookupGetter__", "__lookupSetter__")
    private val ID = Regex("^[A-Za-z0-9_-]{1,80}$")
    private val SALT = Regex("^[a-z0-9+/]{22}==$", RegexOption.IGNORE_CASE)
    private val IV = Regex("^[a-z0-9+/]{16}$", RegexOption.IGNORE_CASE)
    private val B64 = Regex("^[a-z0-9+/]+=*$", RegexOption.IGNORE_CASE)
    private val DAY = Regex("^\\d{4}-\\d\\d-\\d\\d$")
    private val AT = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")
    private val designs by lazy { Generated.DESIGNS.associateBy { it.id } }

    private fun fail(): Nothing = throw InvalidLibrary()

    fun validId(id: String?): Boolean = id != null && ID.matches(id) && id !in RESERVED

    fun validDay(value: JsonElement?): Boolean {
        val text = value.str ?: return false
        if (!DAY.matches(text)) return false
        return try { LocalDate.parse(text).year >= 100 } catch (_: Exception) { false }
    }

    private fun clampNumber(e: JsonElement?, lo: Double, hi: Double): Double = max(lo, min(hi, toNumber(e).let { if (it.isNaN()) 0.0 else it }))
    private fun text(e: JsonElement?, limit: Int = 1_000_000): String = e.str?.take(limit) ?: ""
    private fun pick(e: JsonElement?, list: List<String>, fallback: String): String = e.str?.takeIf { it in list } ?: fallback
    private fun pickNumber(e: JsonElement?, list: List<Int>, fallback: Int): JsonPrimitive {
        val value = e.num
        return jsNumber(if (value != null && list.any { it.toDouble() == value }) value else fallback.toDouble())
    }

    /** `P`: default preferences in the web app's key order. */
    fun defaults(motion: Boolean = true): JsonObject = buildJsonObject {
        put("zone", "local"); put("twentyFour", false); put("seconds", true); put("bengali", true)
        put("hijriDate", true); put("hijriAdjust", 0); put("motion", motion); put("sound", false)
        put("theme", "time"); put("cover", "brown"); put("binding", "stitched"); put("paper", "ruled")
        put("font", "shamim"); put("size", 18); put("spacing", 1.8); put("lang", "bn"); put("week", 0)
        put("retention", 30); put("book", ""); put("haptic", true); put("reduce", false); put("autoLock", 5)
        put("reminder", true); put("at", "19:00"); put("sort", "updated"); put("layout", "list")
        put("milestone", 0); put("pageArt", true)
    }

    private fun book(id: String, name: String, icon: String, cover: String, folders: JsonArray = JsonArray(emptyList())) = buildJsonObject {
        put("id", id); put("name", name); put("icon", icon); put("cover", cover); put("private", false); put("folders", folders)
    }

    private fun tag(id: String, name: String, color: String) = buildJsonObject { put("id", id); put("name", name); put("color", color) }

    /** `zo`: the library of a first launch. */
    fun starter(motion: Boolean = true): JsonObject = buildJsonObject {
        put("schema", VERSION)
        put("prefs", JsonObject(LinkedHashMap(defaults(motion)).apply { put("book", JsonPrimitive("journal")) }))
        put("books", buildJsonArray {
            add(book("journal", "আমার ডায়েরি", "quill", "brown"))
            add(book("ideas", "ভাবনার খাতা", "sprig", "green", buildJsonArray { add(buildJsonObject { put("id", "trips"); put("name", "ভ্রমণ") }) }))
            add(book("travel", "ভ্রমণকথা", "peaks", "navy"))
            add(book("poems", "গল্প ও কবিতা", "bloom", "burgundy"))
        })
        put("tags", buildJsonArray {
            add(tag("life", "দিনযাপন", LABELS[0])); add(tag("nature", "প্রকৃতি", LABELS[2]))
            add(tag("trip", "ভ্রমণ", LABELS[4])); add(tag("dream", "স্বপ্ন", LABELS[5]))
        })
        put("notes", JsonArray(emptyList()))
        put("photos", JsonObject(emptyMap()))
    }

    fun readVault(value: JsonElement?): JsonObject {
        val vault = value.obj ?: fail()
        val policy = vault["policy"].obj
        val box = vault["box"].obj
        val valid = policy != null && box != null &&
            policy["algorithm"].str == Crypto.ALGORITHM && policy["iterations"].num == 600000.0 &&
            policy["extra"].bool != null && policy["salt"].str?.let { SALT.matches(it) } == true &&
            box["iv"].str?.let { IV.matches(it) } == true &&
            box["cipher"].str?.let { it.length >= 24 && B64.matches(it) } == true
        if (!valid) fail()
        return buildJsonObject { put("policy", policy!!); put("box", box!!) }
    }

    private fun validPhoto(value: String): Boolean {
        if (value.length > 16_000_000) return false
        val head = Regex("^data:image/(jpeg|png|webp);base64,", RegexOption.IGNORE_CASE).find(value) ?: return false
        var i = head.value.length
        val start = i
        while (i < value.length && (value[i].isLetterOrDigit() && value[i].code < 128 || value[i] == '+' || value[i] == '/')) i++
        if (i == start) return false
        while (i < value.length && value[i] == '=') i++
        return i == value.length
    }

    /** `Tt.clean`: page art placed on an entry. */
    private fun cleanDeco(list: JsonArray): JsonArray = buildJsonArray {
        for (item in list.take(16)) {
            val o = item.obj ?: continue
            val design = designs[o["m"].str ?: continue] ?: continue
            val strip = design.kind == "strip"
            fun range(e: JsonElement?, lo: Double, hi: Double, fallback: Double): JsonPrimitive {
                val x = toNumber(e)
                return jsNumber(if (x.isNaN() || x.isInfinite()) fallback else min(hi, max(lo, x)))
            }
            add(buildJsonObject {
                put("m", design.id)
                put("x", range(o["x"], -30.0, 130.0, 50.0))
                put("y", range(o["y"], -30.0, 130.0, 50.0))
                put("s", range(o["s"], if (strip) 10.0 else 8.0, 140.0, if (strip) 24.0 else 36.0))
                put("o", range(o["o"], 0.05, 1.0, 0.3))
                put("r", range(o["r"], -180.0, 180.0, 0.0))
                put("f", if (truthy(o["f"])) 1 else 0)
                put("t", pick(o["t"], TONES, "warm"))
            })
        }
    }

    /**
     * `En`. [en] is the current interface language (checkbox labels are localised),
     * [motion] the device default for a missing motion preference.
     */
    fun normalize(input: JsonElement?, en: Boolean = false, motion: Boolean = true, now: Long = System.currentTimeMillis()): JsonObject =
        try {
            build(input, en, motion, now)
        } catch (e: InvalidLibrary) {
            throw e
        } catch (_: RuntimeException) {
            throw InvalidLibrary()
        }

    private fun build(input: JsonElement?, en: Boolean, motion: Boolean, now: Long): JsonObject {
        var n = input.obj ?: fail()
        if (n["schema"].num == 1.0) {
            val old = n
            fun either(a: String, b: String): JsonElement = old[a].takeIf { truthy(it) } ?: old[b] ?: JsonNull
            n = JsonObject(LinkedHashMap(old).apply {
                put("schema", JsonPrimitive(2))
                put("books", either("books", "notebooks"))
                put("photos", old["photos"].takeIf { truthy(it) } ?: JsonObject(emptyMap()))
                put("tags", old["tags"].takeIf { truthy(it) } ?: JsonArray(emptyList()))
                put("prefs", either("prefs", "settings"))
            })
        }
        val booksIn = n["books"].arr
        val notesIn = n["notes"].arr
        val tagsIn = n["tags"].arr
        if (n["schema"].num != VERSION.toDouble() || booksIn == null || booksIn.isEmpty() || notesIn == null || tagsIn == null) fail()

        val seen = HashSet<String>()
        fun takeId(e: JsonElement?): String {
            val id = e.str
            if (id == null || !validId(id) || !seen.add(id)) fail()
            return id
        }
        fun name(o: JsonObject): String {
            val source = o["name"].takeIf { it != null && it !is JsonNull } ?: o["title"]
            return text(source, 80).jsTrim().ifEmpty { fail() }
        }

        val books = booksIn.map { item ->
            val b = item.obj ?: fail()
            val vault = b["vault"]
            buildJsonObject {
                put("id", takeId(b["id"]))
                put("name", name(b))
                put("cover", pick(b["cover"], COVERS, "brown"))
                put("icon", text(b["icon"], 24).ifEmpty { "quill" })
                put("private", truthy(vault) || b["private"].bool == true)
                if (truthy(vault)) put("vault", readVault(vault))
                put("folders", buildJsonArray {
                    val folders = if (truthy(b["folders"])) b["folders"].arr ?: fail() else emptyList()
                    for (f in folders) {
                        val o = f.obj ?: fail()
                        add(buildJsonObject { put("id", takeId(o["id"])); put("name", name(o)) })
                    }
                })
            }
        }
        val tags = tagsIn.map { item ->
            val t = item.obj ?: fail()
            buildJsonObject {
                put("id", takeId(t["id"]))
                put("name", name(t))
                put("color", pick(t["color"], LABELS, LABELS[0]))
                put("icon", t["icon"].str?.takeIf { Generated.ICONS.containsKey(it) } ?: "")
                put("template", text(t["template"], 600))
            }
        }
        val tagIds = tags.map { it["id"].str!! }.toSet()

        val photos = LinkedHashMap<String, JsonElement>()
        for ((id, value) in (if (truthy(n["photos"])) n["photos"].obj ?: fail() else emptyMap())) {
            val data = value.str
            if (!validId(id) || data == null || !validPhoto(data)) fail()
            photos[id] = value
        }

        fun stamp(e: JsonElement?): Long {
            val v = e.num
            return if (v != null && v == truncate(v) && v >= 0 && v <= 0xe677d21fdbffL.toDouble()) v.toLong() else now
        }
        val notes = notesIn.map { item ->
            val note = item.obj ?: fail()
            val book = books.firstOrNull { it["id"].str == note["book"].str && note["book"].str != null }
            val source = note["html"].str
            if (book == null || book["vault"] != null || source == null) fail()
            val html = Sanitize.html(source, en)
            val mood = truncate(clampNumber(note["mood"], 0.0, 5.0))
            val built = buildJsonObject {
                put("id", takeId(note["id"]))
                put("book", book["id"]!!)
                put("folder", note["folder"].str?.takeIf { f -> book["folders"].arr!!.any { it.obj!!["id"].str == f } } ?: "")
                put("title", text(note["title"]))
                put("html", html)
                put("created", stamp(note["created"]))
                put("updated", stamp(note["updated"]))
                put("day", if (validDay(note["day"])) note["day"].str!! else "")
                put("pin", note["pin"].bool == true)
                put("star", note["star"].bool == true)
                put("archived", note["archived"].bool == true)
                put("trash", if (truthy(note["trash"])) stamp(note["trash"]) else 0L)
                put("tags", buildJsonArray {
                    val list = if (truthy(note["tags"])) note["tags"].arr ?: fail() else emptyList()
                    for (id in list.mapNotNull { it.str }.filter { it in tagIds }.distinct()) add(JsonPrimitive(id))
                })
                put("label", pick(note["label"], LABELS, ""))
                put("art", pick(note["art"], listOf("tea", "stem", "hills"), ""))
                put("mood", jsNumber(mood))
                put("face", note["face"].str?.takeIf { Generated.FACES[it]?.toDouble() == mood } ?: "")
                put("energy", jsNumber(truncate(clampNumber(note["energy"], 0.0, 5.0))))
                put("feeling", text(note["feeling"]))
                put("weather", text(note["weather"]))
                put("thanks", text(note["thanks"]))
                put("highlight", text(note["highlight"]))
                val prompt = note["prompt"].num
                put("prompt", if (prompt != null && prompt == truncate(prompt) && prompt >= 0 && prompt < Generated.PROMPTS) prompt.toInt() else -1)
                put("capsule", if (validDay(note["capsule"])) note["capsule"].str!! else "")
                put("deco", note["deco"].arr?.let { cleanDeco(it) } ?: JsonNull)
            }
            if (Sanitize.photos(html).any { it !in photos }) fail()
            built
        }

        val j = if (truthy(n["prefs"])) n["prefs"].obj ?: JsonObject(emptyMap()) else JsonObject(emptyMap())
        val base = defaults(motion)
        val prefs = LinkedHashMap<String, JsonElement>(base)
        prefs["book"] = JsonPrimitive(pick(j["book"], books.map { it["id"].str!! }, books[0]["id"].str!!))
        prefs["size"] = jsNumber(clampNumber(j["size"].takeIf { truthy(it) } ?: JsonPrimitive(19), 15.0, 32.0))
        prefs["spacing"] = jsNumber(clampNumber(j["spacing"].takeIf { truthy(it) } ?: JsonPrimitive(1.8), 1.3, 2.4))
        prefs["theme"] = JsonPrimitive(pick(j["theme"], THEMES, "time"))
        prefs["zone"] = JsonPrimitive(pick(j["zone"], listOf("local", "dhaka"), "local"))
        prefs["cover"] = JsonPrimitive(pick(j["cover"], COVERS, "brown"))
        prefs["binding"] = JsonPrimitive(pick(j["binding"], BINDINGS, "stitched"))
        prefs["paper"] = JsonPrimitive(pick(j["paper"], PAPERS, "ruled"))
        prefs["font"] = JsonPrimitive(pick(j["font"], FONTS, "shamim"))
        prefs["lang"] = JsonPrimitive(pick(j["lang"], listOf("bn", "en"), "bn"))
        prefs["hijriAdjust"] = pickNumber(j["hijriAdjust"], listOf(-2, -1, 0, 1, 2), 0)
        prefs["week"] = pickNumber(j["week"], listOf(0, 1, 6), 0)
        prefs["retention"] = pickNumber(j["retention"], listOf(1, 7, 15, 30, 60, 90, 0), 30)
        prefs["autoLock"] = pickNumber(j["autoLock"], listOf(1, 2, 5, 10, 15, 30, 60), 5)
        prefs["sort"] = JsonPrimitive(pick(j["sort"], listOf("created", "updated", "title"), "updated"))
        prefs["layout"] = JsonPrimitive(pick(j["layout"], listOf("list", "tiles", "timeline"), "list"))
        prefs["milestone"] = pickNumber(j["milestone"], listOf(0, 7, 30, 100), 0)
        for (key in listOf("haptic", "reduce", "hijriDate", "reminder", "pageArt", "twentyFour", "seconds", "bengali", "motion", "sound")) {
            j[key].bool?.let { prefs[key] = JsonPrimitive(it) }
        }
        j["at"].str?.takeIf { AT.matches(it) }?.let { prefs["at"] = JsonPrimitive(it) }

        return buildJsonObject {
            put("schema", VERSION)
            put("prefs", JsonObject(prefs))
            put("books", JsonArray(books))
            put("tags", JsonArray(tags))
            put("notes", JsonArray(notes))
            put("photos", JsonObject(photos))
        }
    }
}
