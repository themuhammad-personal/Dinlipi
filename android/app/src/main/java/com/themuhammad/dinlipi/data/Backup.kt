package com.themuhammad.dinlipi.data

import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class BackupFormatException : Exception("format")

/**
 * The backup file of the web app (`io` and the restore handler in src/dinlipi/engine.js):
 * `{app:"Dinlipi", version:2, created, encrypted, policy?, data}` where `data` is the
 * library, or `{iv, cipher}` sealed with the label "backup" when `encrypted` is true.
 */
object Backup {
    class File(val root: JsonObject) {
        val encrypted: Boolean get() = truthy(root["encrypted"])
    }

    fun parse(text: String): File {
        val root = try { Json.parseToJsonElement(text).obj } catch (_: Exception) { null } ?: throw BackupFormatException()
        val version = root["version"].num
        if (root["app"].str != "Dinlipi" || (version != 1.0 && version != 2.0)) throw BackupFormatException()
        return File(root)
    }

    /** The stored library, not yet normalised. Throws when the passphrase is wrong or the file is damaged. */
    fun open(file: File, passphrase: String? = null): JsonElement {
        if (!file.encrypted) return file.root["data"] ?: throw BackupFormatException()
        val policy = file.root["policy"].obj ?: throw BackupFormatException()
        val box = file.root["data"].obj ?: throw BackupFormatException()
        val key = Crypto.derive(passphrase ?: "", policy)
        return Json.parseToJsonElement(Crypto.unseal(key, box, "backup"))
    }

    fun create(library: JsonObject, created: String, passphrase: String? = null): String = buildJsonObject {
        put("app", "Dinlipi")
        put("version", Schema.VERSION)
        put("created", created)
        put("encrypted", passphrase != null)
        if (passphrase != null) {
            val policy = Crypto.policy(true)
            put("policy", policy)
            put("data", Crypto.seal(Crypto.derive(passphrase, policy), library.toString(), "backup"))
        } else put("data", library)
    }.toString()
}

/**
 * The same `{head, photos}` record the web app keeps under the localStorage key
 * "dinlipi-pages-library" (src/dinlipi/store.js), kept in one private file.
 * A damaged file is not a first launch: it is never replaced with an empty library.
 */
class Store(directory: java.io.File) {
    private val file = File(directory, "dinlipi-pages-library.json")
    private val temp = File(directory, "dinlipi-pages-library.json.tmp")

    class Saved(val head: JsonObject?, val photos: JsonObject)

    @Synchronized
    fun load(): Saved {
        if (!file.exists()) return Saved(null, JsonObject(emptyMap()))
        val data = Json.parseToJsonElement(file.readText()).obj ?: throw IllegalStateException("Invalid stored diary")
        val head = data["head"].obj ?: throw IllegalStateException("Invalid stored diary")
        val body = head["body"]
        val valid = if (truthy(head["lock"])) body.obj?.let { it["iv"].str != null && it["cipher"].str != null } == true else body.str != null
        if (!valid) throw IllegalStateException("Invalid stored diary")
        return Saved(head, data["photos"].obj ?: JsonObject(emptyMap()))
    }

    /** Returns false ("changed") when [baseRev] is no longer the stored revision. */
    @Synchronized
    fun save(head: JsonObject, photos: Map<String, JsonElement>, deleted: List<String>, baseRev: String): Boolean {
        val current = load()
        if (baseRev != (current.head?.get("rev").str ?: "")) return false
        val merged = LinkedHashMap<String, JsonElement>(current.photos)
        merged.putAll(photos)
        deleted.forEach { merged.remove(it) }
        temp.writeText(buildJsonObject { put("head", head); put("photos", JsonObject(merged)) }.toString())
        if (!temp.renameTo(file)) {
            file.delete()
            if (!temp.renameTo(file)) throw IllegalStateException("storage")
        }
        return true
    }
}
