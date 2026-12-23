package com.themuhammad.dinlipi.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

// Immutable snapshot of the v2 library. Key order in toJson() is the web app's own order,
// because a merge compares entries as JSON text.

data class Folder(val id: String, val name: String)

/** The sealed half of a locked notebook. [box] is null while the notebook is open. */
data class Vault(val policy: JsonObject, val box: JsonObject?) {
    val salt: String get() = policy["salt"].str ?: ""
    val extra: Boolean get() = policy["extra"].bool == true
}

data class Book(
    val id: String, val name: String, val cover: String = "brown", val icon: String = "quill",
    val isPrivate: Boolean = false, val vault: Vault? = null, val folders: List<Folder> = emptyList(),
)

data class Tag(val id: String, val name: String, val color: String, val icon: String = "", val template: String = "")

/** One drawing placed on a page: design, position and size in percent, opacity, rotation, flip, tone. */
data class Deco(val m: String, val x: Double, val y: Double, val s: Double, val o: Double, val r: Double, val f: Int, val t: String)

data class Note(
    val id: String, val book: String, val folder: String = "", val title: String = "", val html: String = "",
    val created: Long = System.currentTimeMillis(), val updated: Long = System.currentTimeMillis(), val day: String = "",
    val pin: Boolean = false, val star: Boolean = false, val archived: Boolean = false, val trash: Long = 0,
    val tags: List<String> = emptyList(), val label: String = "", val art: String = "", val mood: Int = 0, val face: String = "",
    val energy: Int = 0, val feeling: String = "", val weather: String = "", val thanks: String = "", val highlight: String = "",
    val prompt: Int = -1, val capsule: String = "", val deco: List<Deco>? = null,
) {
    /** `si` + `Vl`: the entry as plain text, with [ ] and [x] for checkboxes. */
    val plain: String by lazy(LazyThreadSafetyMode.PUBLICATION) { RichDoc.plain(html) }
    val allText: String get() = listOf(plain, thanks, highlight, weather).filter { it.isNotEmpty() }.joinToString("\n")
    val words: Int by lazy(LazyThreadSafetyMode.PUBLICATION) { Text.words(allText) }
    val photos: List<String> by lazy(LazyThreadSafetyMode.PUBLICATION) { Sanitize.photos(html) }
    val hasTicks: Boolean get() = html.contains("data-tick=")
}

data class Prefs(
    val zone: String = "local", val twentyFour: Boolean = false, val seconds: Boolean = true, val bengali: Boolean = true,
    val hijriDate: Boolean = true, val hijriAdjust: Int = 0, val motion: Boolean = true, val sound: Boolean = false,
    val theme: String = "time", val cover: String = "brown", val binding: String = "stitched", val paper: String = "ruled",
    val font: String = "shamim", val size: Double = 18.0, val spacing: Double = 1.8, val lang: String = "bn", val week: Int = 0,
    val retention: Int = 30, val book: String = "", val haptic: Boolean = true, val reduce: Boolean = false, val autoLock: Int = 5,
    val reminder: Boolean = true, val at: String = "19:00", val sort: String = "updated", val layout: String = "list",
    val milestone: Int = 0, val pageArt: Boolean = true,
) {
    val en: Boolean get() = lang == "en"
}

/** A photo as the web app keeps it (a data URL), read only when it is needed. */
class Photo(private val source: () -> String) {
    fun text(): String = source()
    companion object { fun of(text: String) = Photo { text } }
}

data class Library(
    val prefs: Prefs, val books: List<Book>, val tags: List<Tag>, val notes: List<Note>, val photos: Map<String, Photo> = emptyMap(),
) {
    fun book(id: String): Book? = books.firstOrNull { it.id == id }
    fun note(id: String): Note? = notes.firstOrNull { it.id == id }
    fun tag(id: String): Tag? = tags.firstOrNull { it.id == id }

    /** Drops photos no entry refers to (`ql`). */
    fun pruned(): Library {
        val used = notes.flatMapTo(HashSet()) { it.photos }
        return if (photos.keys.all { it in used }) this else copy(photos = photos.filterKeys { it in used })
    }

    fun toJson(withPhotos: Boolean): JsonObject = buildJsonObject {
        put("schema", Schema.VERSION)
        put("prefs", prefs.toJson())
        put("books", buildJsonArray { books.forEach { add(it.toJson()) } })
        put("tags", buildJsonArray { tags.forEach { add(it.toJson()) } })
        put("notes", buildJsonArray { notes.forEach { add(it.toJson()) } })
        if (withPhotos) put("photos", buildJsonObject { photos.forEach { (id, photo) -> put(id, photo.text()) } })
    }

    companion object {
        /** Reads a document that [Schema.normalize] has already checked. */
        fun from(o: JsonObject, photos: Map<String, Photo>? = null): Library = Library(
            prefs = prefsFrom(o["prefs"].obj ?: JsonObject(emptyMap())),
            books = o["books"].arr.orEmpty().map { bookFrom(it.obj!!) },
            tags = o["tags"].arr.orEmpty().map { it.obj!! }.map { Tag(it["id"].str!!, it["name"].str!!, it["color"].str!!, it["icon"].str ?: "", it["template"].str ?: "") },
            notes = o["notes"].arr.orEmpty().map { noteFrom(it.obj!!) },
            photos = photos ?: o["photos"].obj.orEmpty().mapValues { (_, value) -> Photo.of(value.str!!) },
        )
    }
}

fun Prefs.toJson(): JsonObject = buildJsonObject {
    put("zone", zone); put("twentyFour", twentyFour); put("seconds", seconds); put("bengali", bengali)
    put("hijriDate", hijriDate); put("hijriAdjust", hijriAdjust); put("motion", motion); put("sound", sound)
    put("theme", theme); put("cover", cover); put("binding", binding); put("paper", paper)
    put("font", font); put("size", jsNumber(size)); put("spacing", jsNumber(spacing)); put("lang", lang); put("week", week)
    put("retention", retention); put("book", book); put("haptic", haptic); put("reduce", reduce); put("autoLock", autoLock)
    put("reminder", reminder); put("at", at); put("sort", sort); put("layout", layout)
    put("milestone", milestone); put("pageArt", pageArt)
}

fun prefsFrom(o: JsonObject): Prefs {
    val d = Prefs()
    fun s(k: String, v: String) = o[k].str ?: v
    fun b(k: String, v: Boolean) = o[k].bool ?: v
    fun i(k: String, v: Int) = o[k].num?.toInt() ?: v
    return Prefs(
        s("zone", d.zone), b("twentyFour", d.twentyFour), b("seconds", d.seconds), b("bengali", d.bengali),
        b("hijriDate", d.hijriDate), i("hijriAdjust", d.hijriAdjust), b("motion", d.motion), b("sound", d.sound),
        s("theme", d.theme), s("cover", d.cover), s("binding", d.binding), s("paper", d.paper), s("font", d.font),
        o["size"].num ?: d.size, o["spacing"].num ?: d.spacing, s("lang", d.lang), i("week", d.week), i("retention", d.retention),
        s("book", d.book), b("haptic", d.haptic), b("reduce", d.reduce), i("autoLock", d.autoLock), b("reminder", d.reminder),
        s("at", d.at), s("sort", d.sort), s("layout", d.layout), i("milestone", d.milestone), b("pageArt", d.pageArt),
    )
}

fun List<Folder>.toFolderJson(): JsonArray = buildJsonArray { forEach { f -> add(buildJsonObject { put("id", f.id); put("name", f.name) }) } }

fun Book.toJson(): JsonObject = buildJsonObject {
    put("id", id); put("name", name); put("cover", cover); put("icon", icon); put("private", isPrivate)
    val sealed = vault?.box
    if (vault != null && sealed != null) put("vault", buildJsonObject { put("policy", vault.policy); put("box", sealed) })
    put("folders", folders.toFolderJson())
}

fun Tag.toJson(): JsonObject = buildJsonObject {
    put("id", id); put("name", name); put("color", color); put("icon", icon); put("template", template)
}

fun Deco.toJson(): JsonObject = buildJsonObject {
    put("m", m); put("x", jsNumber(x)); put("y", jsNumber(y)); put("s", jsNumber(s)); put("o", jsNumber(o)); put("r", jsNumber(r)); put("f", f); put("t", t)
}

fun Note.toJson(): JsonObject = buildJsonObject {
    put("id", id); put("book", book); put("folder", folder); put("title", title); put("html", html)
    put("created", created); put("updated", updated); put("day", day)
    put("pin", pin); put("star", star); put("archived", archived); put("trash", trash)
    put("tags", buildJsonArray { tags.forEach { add(JsonPrimitive(it)) } })
    put("label", label); put("art", art); put("mood", mood); put("face", face); put("energy", energy)
    put("feeling", feeling); put("weather", weather); put("thanks", thanks); put("highlight", highlight)
    put("prompt", prompt); put("capsule", capsule)
    put("deco", deco?.let { list -> buildJsonArray { list.forEach { add(it.toJson()) } } } ?: JsonNull)
}

fun foldersFrom(e: JsonElement?): List<Folder> = e.arr.orEmpty().map { Folder(it.obj!!["id"].str!!, it.obj!!["name"].str!!) }

fun bookFrom(o: JsonObject): Book = Book(
    o["id"].str!!, o["name"].str!!, o["cover"].str ?: "brown", o["icon"].str ?: "quill", o["private"].bool == true,
    o["vault"].obj?.let { Vault(it["policy"].obj!!, it["box"].obj) }, foldersFrom(o["folders"]),
)

fun noteFrom(o: JsonObject): Note {
    fun s(k: String) = o[k].str ?: ""
    fun l(k: String) = o[k].num?.toLong() ?: 0L
    fun i(k: String, v: Int = 0) = o[k].num?.toInt() ?: v
    return Note(
        s("id"), s("book"), s("folder"), s("title"), s("html"), l("created"), l("updated"), s("day"),
        o["pin"].bool == true, o["star"].bool == true, o["archived"].bool == true, l("trash"),
        o["tags"].arr.orEmpty().mapNotNull { it.str }, s("label"), s("art"), i("mood"), s("face"), i("energy"),
        s("feeling"), s("weather"), s("thanks"), s("highlight"), i("prompt", -1), s("capsule"),
        o["deco"].arr?.map { it.obj!! }?.map { d ->
            Deco(d["m"].str!!, d["x"].num!!, d["y"].num!!, d["s"].num!!, d["o"].num!!, d["r"].num!!, d["f"].num!!.toInt(), d["t"].str!!)
        },
    )
}

private fun JsonArray?.orEmpty(): List<JsonElement> = this ?: emptyList()
private fun JsonObject?.orEmpty(): Map<String, JsonElement> = this ?: emptyMap()
