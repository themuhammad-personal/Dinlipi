package com.themuhammad.dinlipi.data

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
