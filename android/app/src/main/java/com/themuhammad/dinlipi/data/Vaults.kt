package com.themuhammad.dinlipi.data

import java.security.SecureRandom
import javax.crypto.SecretKey
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

object Ids {
    private val random = SecureRandom()
    /** `pl`: "d" and 24 hex digits. */
    fun next(): String = "d" + ByteArray(12).also { random.nextBytes(it) }.joinToString("") { "%02x".format(it) }
}

/** Locked notebooks (`snapshot`, `sealSnapshot`, `closedLibrary`, `withNotebook`) and merging (`nc`) from engine.js. */
object Vaults {
    fun label(policy: JsonObject): String = "notebook:" + policy["salt"].str

    /** Opens the sealed half of [book]; null when the secret is wrong. */
    fun open(book: Book, secret: String): Pair<SecretKey, JsonObject>? {
        val vault = book.vault ?: return null
        val box = vault.box ?: return null
        return try {
            val key = Crypto.derive(secret, vault.policy)
            key to Json.parseToJsonElement(Crypto.unseal(key, box, label(vault.policy))).obj!!
        } catch (_: Exception) { null }
    }

    /**
     * The library as it may be written: every notebook in [keys] keeps only its cover outside,
     * its folders, entries and photos are sealed with the notebook's own key.
     */
    fun closed(library: Library, keys: Map<String, SecretKey>): Library {
        if (keys.isEmpty()) return library
        val notes = library.notes.filter { it.book !in keys }
        val used = notes.flatMapTo(HashSet()) { it.photos }
        val books = library.books.map { book ->
            val key = keys[book.id] ?: return@map book
            val policy = book.vault!!.policy
            val own = library.notes.filter { it.book == book.id }
            val text = buildJsonObject {
                put("folders", book.folders.toFolderJson())
                put("notes", buildJsonArray { own.forEach { add(it.toJson()) } })
                put("photos", buildJsonObject { own.flatMap { it.photos }.distinct().forEach { id -> library.photos[id]?.let { put(id, it.text()) } } })
            }.toString()
            book.copy(isPrivate = true, folders = emptyList(), vault = Vault(policy, Crypto.seal(key, text, label(policy))))
        }
        return library.copy(books = books, notes = notes, photos = library.photos.filterKeys { it in used })
    }

    /** Older backups only flagged a notebook as private. Give those the app's key, as the web app does. */
    fun sealLegacy(library: Library, key: SecretKey, policy: JsonObject): Library {
        val legacy = library.books.filter { it.isPrivate && it.vault == null }
        if (legacy.isEmpty()) return library
        val marked = library.copy(books = library.books.map { if (it in legacy) it.copy(vault = Vault(policy, null)) else it })
        return closed(marked, legacy.associate { it.id to key })
    }

    /** Adds the opened contents of [book] to the library, giving clashing ids new ones. */
    fun withNotebook(library: Library, book: Book, contents: JsonObject): Library {
        val document = buildJsonObject {
            put("schema", Schema.VERSION)
            put("tags", buildJsonArray { library.tags.forEach { add(it.toJson()) } })
            put("photos", contents["photos"] ?: JsonObject(emptyMap()))
            put("books", buildJsonArray {
                add(JsonObject(LinkedHashMap(book.copy(isPrivate = false, vault = null).toJson()).apply { contents["folders"]?.let { put("folders", it) } }))
            })
            put("notes", buildJsonArray {
                contents["notes"].arr?.forEach { note -> add(JsonObject(LinkedHashMap(note.obj!!).apply { put("book", kotlinx.serialization.json.JsonPrimitive(book.id)) })) }
            })
        }
        val data = Library.from(Schema.normalize(document, library.prefs.en))
        val used = HashSet<String>().apply {
            library.tags.forEach { add(it.id) }; library.notes.forEach { add(it.id) }
            library.books.forEach { b -> add(b.id); b.folders.forEach { add(it.id) } }
        }
        val folders = HashMap<String, String>()
        val opened = data.books[0].folders.map { folder ->
            val id = if (folder.id in used) Ids.next() else folder.id
            folders[folder.id] = id
            folder.copy(id = id)
        }
        val photos = LinkedHashMap(library.photos)
        val images = HashMap<String, String>()
        for ((id, photo) in data.photos) {
            val next = if (id in photos && photos.getValue(id).text() != photo.text()) Ids.next() else id
            photos[next] = photo
            images[id] = next
        }
        val notes = data.notes.map { note ->
            note.copy(id = if (note.id in used) Ids.next() else note.id, folder = folders[note.folder] ?: "", html = relink(note.html, images))
        }
        return library.copy(books = library.books.map { if (it.id == book.id) it.copy(folders = opened) else it }, notes = library.notes + notes, photos = photos)
    }

    private val photoRef = Regex("data-photo=\"([\\w-]+)\"")
    private fun relink(html: String, ids: Map<String, String>) = if (ids.isEmpty()) html else photoRef.replace(html) { "data-photo=\"${ids[it.groupValues[1]] ?: it.groupValues[1]}\"" }

    class Merge(val library: Library, val added: Int, val conflicts: Int, val identical: Int)

    private val tickLabel = Regex("(<span [^>]*data-tick=\"[01]\"[^>]*?)aria-label=\"[^\"]*\"")
    // Checkbox labels are localized UI, not a change to the author's text.
    private fun version(note: Note) = note.copy(id = "", html = tickLabel.replace(note.html, "$1")).toJson().toString()

    /** `nc`: adds [incoming] to [current]. Different versions stay separate, equal entries are not added again. */
    fun merge(incoming: Library, current: Library): Merge {
        val taken = HashSet<String>().apply {
            current.tags.forEach { add(it.id) }; current.notes.forEach { add(it.id) }
            current.books.forEach { b -> add(b.id); b.folders.forEach { add(it.id) } }
        }
        fun claim(source: String, matches: (String) -> Boolean = { false }): String {
            var key = source
            var index = 0
            while (key in taken && !matches(key)) key = "${source.take(60)}_merge_${++index}"
            taken += key
            return key
        }
        val photos = LinkedHashMap(current.photos)
        val images = HashMap<String, String>()
        for ((id, photo) in incoming.photos) {
            val text = photo.text()
            val next = if (id in photos && photos.getValue(id).text() != text) photos.entries.firstOrNull { it.value.text() == text }?.key ?: Ids.next() else id
            images[id] = next
            photos[next] = photo
        }
        val tags = ArrayList(current.tags)
        val tagIds = HashMap<String, String>()
        for (tag in incoming.tags) {
            val same = tags.firstOrNull { Text.fold(it.name) == Text.fold(tag.name) } ?: tag.copy(id = claim(tag.id)).also { tags += it }
            tagIds[tag.id] = same.id
        }
        val books = ArrayList(current.books)
        val bookIds = HashMap<String, String>()
        val folderIds = HashMap<String, String>()
        val starter = Library.from(Schema.starter())
        for (book in incoming.books) {
            if (book.vault != null) {
                // Reuse an untouched starter cover on a fresh device.
                val at = books.indexOfFirst { it.id == book.id && !it.isPrivate && it.name == book.name }
                val original = starter.book(book.id)
                if (at >= 0 && original != null && books[at].cover == original.cover && books[at].icon == original.icon &&
                    books[at].folders == original.folders && current.notes.none { it.book == book.id }) books[at] = book
            }
            val id = claim(book.id) { key -> books.any { it.id == key && it.name == book.name && it.isPrivate == book.isPrivate && it.vault?.box?.get("cipher") == book.vault?.box?.get("cipher") } }
            var at = books.indexOfFirst { it.id == id }
            if (at < 0) { books += book.copy(id = id, folders = emptyList()); at = books.lastIndex }
            bookIds[book.id] = id
            for (folder in book.folders) {
                val known = books[at].folders.firstOrNull { it.name == folder.name } ?: folder.copy(id = claim(folder.id)).also { books[at] = books[at].copy(folders = books[at].folders + it) }
                folderIds[folder.id] = known.id
            }
        }
        val existing = current.notes.associateBy { it.id }
        val notes = ArrayList(current.notes)
        var conflicts = 0
        var identical = 0
        for (note in incoming.notes) {
            val moved = note.copy(book = bookIds.getValue(note.book), folder = folderIds[note.folder] ?: "", tags = note.tags.mapNotNull { tagIds[it] }, html = relink(note.html, images))
            val text = version(moved)
            val id = claim(note.id) { key -> existing[key]?.let { version(it) == text } == true }
            if (id in existing) { identical++; continue }
            if (note.id in existing) conflicts++
            notes += moved.copy(id = id)
        }
        return Merge(current.copy(books = books, tags = tags, notes = notes, photos = photos), incoming.notes.size - conflicts - identical, conflicts, identical)
    }
}
