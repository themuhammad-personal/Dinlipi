package com.themuhammad.dinlipi.data

import java.io.File
import java.io.FileOutputStream
import javax.crypto.SecretKey
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * The library on the phone. The web app keeps `{head, photos}` in one localStorage value;
 * here the head is one file (a line of JSON, then the library text) and every photo its own,
 * so that a keystroke never rewrites the photos. Sealing is the web app's: with an app PIN
 * the body is `{iv,cipher}` with the label "index" and each photo with "photo:<id>".
 *
 * New photos are written first, then the head replaces the old one in a single rename, and
 * only then are unused photos removed, so an interrupted save leaves the previous library.
 * A damaged file is not a first launch: it is reported, never replaced with an empty one.
 */
class Store(private val directory: File) {
    class Head(val rev: String, val lock: JsonObject?, val lang: String, val theme: String, val gen: Int, val body: String)

    private val head = File(directory, "library.txt")
    private val temp = File(directory, "library.tmp")
    private fun album(gen: Int) = File(directory, "photos-$gen")

    fun load(): Head? {
        if (!head.exists()) return null
        val text = head.readText()
        val cut = text.indexOf('\n')
        val meta = (if (cut < 0) null else Json.parseToJsonElement(text.substring(0, cut)).obj) ?: throw IllegalStateException("Invalid stored diary")
        return Head(
            meta["rev"].str ?: throw IllegalStateException("Invalid stored diary"), meta["lock"].obj,
            meta["lang"].str ?: "bn", meta["theme"].str ?: "time", meta["gen"].num?.toInt() ?: 0, text.substring(cut + 1),
        )
    }

    /** Reads the whole library; throws when [key] does not fit or the file is damaged. */
    fun read(saved: Head, key: SecretKey?): Library {
        val body = if (saved.lock == null) saved.body else Crypto.unseal(key!!, Json.parseToJsonElement(saved.body).obj!!, "index")
        val folder = album(saved.gen)
        val photos = folder.list().orEmpty().sorted().associateWith { id -> photo(File(folder, id), if (saved.lock == null) null else key) }
        return Library.from(Json.parseToJsonElement(body).obj!!, photos)
    }

    private fun photo(file: File, key: SecretKey?) = Photo {
        val text = file.readText()
        if (key == null) text else Crypto.unseal(key, Json.parseToJsonElement(text).obj!!, "photo:" + file.name)
    }

    /** Writes [library] (already closed, see [Vaults.closed]) and returns the new head. */
    fun write(library: Library, key: SecretKey?, lock: JsonObject?, previous: Head?): Head {
        directory.mkdirs()
        val same = previous != null && previous.lock?.get("salt") == lock?.get("salt")
        val gen = if (previous == null) 1 else if (same) previous.gen else previous.gen + 1
        val folder = album(gen).apply { mkdirs() }
        val present = folder.list().orEmpty().toSet()
        for ((id, photo) in library.photos) {
            if (same && id in present) continue
            val text = photo.text()
            write(File(folder, id), if (key == null) text else Crypto.seal(key, text, "photo:$id").toString())
        }
        val text = library.toJson(withPhotos = false).toString()
        val rev = Ids.next()
        val meta = buildJsonObject {
            put("rev", rev); put("lock", lock ?: JsonNull); put("lang", library.prefs.lang); put("theme", library.prefs.theme); put("gen", gen)
        }
        val body = if (key == null) text else Crypto.seal(key, text, "index").toString()
        write(temp, meta.toString() + "\n" + body)
        if (!temp.renameTo(head)) throw java.io.IOException("rename")
        for (id in folder.list().orEmpty()) if (id !in library.photos) File(folder, id).delete()
        directory.listFiles().orEmpty().filter { it.isDirectory && it.name.startsWith("photos-") && it != folder }.forEach { it.deleteRecursively() }
        return Head(rev, lock, library.prefs.lang, library.prefs.theme, gen, "")
    }

    private fun write(file: File, text: String) = FileOutputStream(file).use { out ->
        out.write(text.toByteArray(Charsets.UTF_8))
        out.fd.sync()
    }

    /** Bytes used by the entries and by the photos. */
    fun usage(): Pair<Long, Long> = head.length() to directory.listFiles().orEmpty().filter { it.isDirectory }.sumOf { d -> d.listFiles().orEmpty().sumOf { it.length() } }
}
