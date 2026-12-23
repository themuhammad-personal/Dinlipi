package com.themuhammad.dinlipi.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The fixtures are sealed by tools/android/generate.mjs with WebCrypto, using the same
 * calls as `Ge` in src/dinlipi/engine.js (PBKDF2-SHA256 x 600000, AES-256-GCM, AAD
 * "dinlipi:" + label). The library in them is written in the web app's canonical form.
 */
class BackupTest {
    private fun fixture(name: String) = javaClass.getResource("/fixtures/$name")!!.readText()
    private val canonical = Json.parseToJsonElement(fixture("library.json")).toString()
    private val secrets = Json.parseToJsonElement(fixture("secrets.json")).jsonObject

    @Test
    fun plainBackupImportsUnchanged() {
        val file = Backup.parse(fixture("backup-plain.json"))
        assertEquals(false, file.encrypted)
        assertEquals(canonical, Schema.normalize(Backup.open(file)).toString())
    }

    @Test
    fun encryptedBackupOpensWithItsPassphrase() {
        val file = Backup.parse(fixture("backup-encrypted.json"))
        assertTrue(file.encrypted)
        val library = Backup.open(file, secrets["passphrase"]!!.jsonPrimitive.content)
        assertEquals(canonical, Schema.normalize(library).toString())
    }

    @Test
    fun wrongPassphraseIsRejected() {
        val file = Backup.parse(fixture("backup-encrypted.json"))
        assertThrows(Exception::class.java) { Backup.open(file, "ভুল পাসফ্রেজ") }
    }

    @Test
    fun lockedNotebookOpensWithItsPin() {
        val library = Schema.normalize(Backup.open(Backup.parse(fixture("backup-plain.json"))))
        val book = library["books"].arr!!.map { it.jsonObject }.first { it["id"].str == "secret" }
        assertEquals(true, book["private"].bool)
        val vault = book["vault"]!!.jsonObject
        val policy = vault["policy"]!!.jsonObject
        val key = Crypto.derive(secrets["pin"]!!.jsonPrimitive.content, policy)
        val contents = Crypto.unseal(key, vault["box"]!!.jsonObject, "notebook:" + policy["salt"].str)
        assertEquals(secrets["hidden"].toString(), Json.parseToJsonElement(contents).toString())
        assertThrows(Exception::class.java) { Crypto.unseal(Crypto.derive("0000", policy), vault["box"]!!.jsonObject, "notebook:" + policy["salt"].str) }
    }

    @Test
    fun androidBackupRoundTrips() {
        val library = Json.parseToJsonElement(fixture("library.json")).jsonObject
        val text = Backup.create(library, "2025-03-14T04:30:00.000Z", "আমার পাসফ্রেজ ৯")
        assertEquals(canonical, Backup.open(Backup.parse(text), "আমার পাসফ্রেজ ৯").toString())
        assertEquals(canonical, Backup.open(Backup.parse(Backup.create(library, "2025-03-14T04:30:00.000Z"))).toString())
    }

    @Test
    fun starterLibraryIsValid() {
        val starter = Schema.normalize(Schema.starter())
        assertEquals(4, starter["books"].arr!!.size)
        assertEquals("journal", starter["prefs"]!!.jsonObject["book"].str)
        assertEquals(starter.toString(), Schema.normalize(starter).toString())
    }

    @Test
    fun sanitizerKeepsOnlyTheAllowList() {
        assertEquals("<div>hi</div>", Sanitize.html("<script>x</script><div onclick=\"a()\">hi<img src=x onerror=1></div>"))
        assertEquals("<span style=\"color:#844126\">x</span>", Sanitize.html("<font color=\"#844126\">x</font>"))
        assertEquals("<span style=\"color:rgb(132, 65, 38)\">x</span>", Sanitize.html("<span style=\"color:#844126\">x</span>"))
        assertEquals("x", Sanitize.html("<a href=\"javascript:alert(1)\">x</a>"))
        assertEquals("<hr>", Sanitize.html("<hr data-deco=\"washi-unknown\">"))
        assertEquals("a &#60; b", Sanitize.html("a &lt; b"))
    }

    @Test
    fun damagedLibrariesAreRejected() {
        assertThrows(InvalidLibrary::class.java) { Schema.normalize(Json.parseToJsonElement("{\"schema\":3,\"books\":[],\"notes\":[],\"tags\":[]}")) }
        assertThrows(BackupFormatException::class.java) { Backup.parse("{\"app\":\"Other\",\"version\":2}") }
    }
}
