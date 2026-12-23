package com.themuhammad.dinlipi.data

import java.io.File
import java.nio.file.Files
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryTest {
    private fun fixture(name: String) = javaClass.getResource("/fixtures/$name")!!.readText()
    private val library = Library.from(Schema.normalize(Json.parseToJsonElement(fixture("library.json"))))
    private val pin = Json.parseToJsonElement(fixture("secrets.json")).jsonObject["pin"]!!.jsonPrimitive.content
    private fun folder(): File = Files.createTempDirectory("dinlipi").toFile().apply { deleteOnExit() }

    @Test
    fun modelKeepsTheWebDocument() {
        assertEquals(Json.parseToJsonElement(fixture("library.json")).toString(), library.toJson(withPhotos = true).toString())
    }

    @Test
    fun lockedNotebookOpensAndSealsAgain() {
        val book = library.book("secret")!!
        assertNull(Vaults.open(book, "0000"))
        val (key, contents) = Vaults.open(book, pin)!!
        val open = Vaults.withNotebook(library, book, contents)
        assertEquals("গোপন কথা", open.notes.single { it.book == "secret" }.title)
        assertEquals("ভেতরের পাতা", open.book("secret")!!.folders.single().name)
        val changed = open.copy(notes = open.notes.map { if (it.book == "secret") it.copy(title = "নতুন গোপন কথা") else it })
        val closed = Vaults.closed(changed, mapOf("secret" to key))
        assertTrue(closed.notes.none { it.book == "secret" })
        assertFalse(closed.toJson(true).toString().contains("গোপন কথা"))
        val again = Vaults.open(closed.book("secret")!!, pin)!!
        assertEquals("নতুন গোপন কথা", Vaults.withNotebook(closed, closed.book("secret")!!, again.second).notes.single { it.book == "secret" }.title)
    }

    @Test
    fun mergingTwiceAddsNothing() {
        val starter = Library.from(Schema.starter())
        val first = Vaults.merge(library, starter)
        assertEquals(library.notes.size, first.added)
        assertEquals(0, first.conflicts)
        val second = Vaults.merge(library, first.library)
        assertEquals(library.notes.size, second.identical)
        assertEquals(0, second.added)
        assertEquals(first.library.notes.size, second.library.notes.size)
        val edited = first.library.copy(notes = first.library.notes.map { it.copy(title = it.title + "!") })
        val third = Vaults.merge(library, edited)
        assertEquals(library.notes.size, third.conflicts)
        assertEquals(library.notes.size * 2, third.library.notes.size)
    }

    @Test
    fun storeKeepsEntriesAndPhotos() {
        val dir = folder()
        val store = Store(dir)
        assertNull(store.load())
        val head = store.write(library, null, null, null)
        val reopened = Store(dir)
        assertEquals(library.toJson(true).toString(), reopened.read(reopened.load()!!, null).toJson(true).toString())
        val without = library.copy(notes = library.notes.filter { it.photos.isEmpty() }).pruned()
        store.write(without, null, null, head)
        assertTrue(reopened.read(reopened.load()!!, null).photos.isEmpty())
    }

    @Test
    fun appLockSealsEverythingOnDisk() {
        val dir = folder()
        val store = Store(dir)
        val plain = store.write(library, null, null, null)
        val policy = Crypto.policy()
        val key = Crypto.derive("1234\u0000", policy)
        val locked = store.write(library, key, policy, plain)
        val files = dir.walkTopDown().filter { it.isFile }.toList()
        assertTrue(files.none { it.readText().contains("নদীর ধারে") || it.readText().contains("data:image") })
        val saved = store.load()!!
        assertNotNull(saved.lock)
        assertThrows(Exception::class.java) { store.read(saved, Crypto.derive("9999\u0000", policy)) }
        assertEquals(library.toJson(true).toString(), store.read(saved, key).toJson(true).toString())
        // Same key: only the head is rewritten. Without a lock again: photos are readable again.
        val open = store.write(store.read(saved, key), null, null, locked)
        assertNull(open.lock)
        assertEquals(library.toJson(true).toString(), store.read(store.load()!!, null).toJson(true).toString())
    }

    @Test
    fun damagedStoreIsReported() {
        val dir = folder()
        Store(dir).write(library, null, null, null)
        File(dir, "library.txt").writeText("নষ্ট ফাইল")
        assertThrows(Exception::class.java) { Store(dir).load() }
    }
}
