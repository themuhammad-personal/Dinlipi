package com.themuhammad.dinlipi.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Test

/** Entries written by the web editor must survive an edit on Android unchanged, apart from the edit itself. */
class RichDocTest {
    private val tick = Sanitize.tick(false, false)
    private val done = Sanitize.tick(true, false)

    @Test
    fun webHtmlRoundTrips() {
        val samples = listOf(
            "", "শুধু এক লাইন", "প্রথম লাইন<div>দ্বিতীয়</div><div><br></div><div>চতুর্থ</div>",
            "<p>ক</p><p><br></p><p>খ</p>", "<div>ক<br>খ<br><br>গ</div>", "<div>শেষে ফাঁকা<br><br></div>",
            "<div>$tick<br></div><div>${done}কেনাকাটা</div>", "<h1>বড়</h1><h2>মাঝারি</h2><h3>ছোট</h3><p>লেখা</p>",
            "<ul><li>এক</li><li>দুই</li></ul><ol><li>ক</li><li><br></li></ol>",
            "<ul><li>বাইরে<ul><li>ভেতরে</li></ul></li><li>আবার বাইরে</li></ul>",
            "<blockquote>উক্তি</blockquote><p><br></p>", "<blockquote><p>এক</p><p>দুই</p></blockquote><blockquote>আলাদা</blockquote>",
            "<div data-deco=\"sticky-yellow\">স্টিকি<br>দুই লাইন</div><p data-deco=\"clip\" style=\"text-align:center\">ক্লিপ</p>",
            "<p style=\"text-align:right;margin-left:1.5em\">ডানে</p>", "<hr><p>লেখা</p><hr data-deco=\"washi-sky\"><p><br></p>",
            "<div><b>মোটা</b> <i>বাঁকা</i> <u>দাগ</u> <strike>কাটা</strike> <b><i>দুটোই</i></b></div>",
            "<div><span style=\"color:rgb(120, 50, 25)\">কালি</span> ও <span style=\"background-color:rgb(230, 207, 149)\">দাগ</span></div>",
            "<div><b>এক<br>দুই</b></div>", "<div><a href=\"https://example.com/\" target=\"_blank\" rel=\"noopener noreferrer\">লিংক</a> </div>",
            "<figure contenteditable=\"false\"><img data-photo=\"p1\" alt=\"নদী\" loading=\"lazy\"><figcaption>নদী</figcaption></figure><p><br></p>",
            "<div>ক &#38; খ &#60;গ&#62;</div>", "<div>মাঝে ${tick}টিক</div>",
        )
        for (html in samples) {
            assertEquals(html, Sanitize.html(html))
            assertEquals(html, RichDoc.parse(html).html())
        }
        // The editor writes a hex colour; the browser turns it into rgb() the next time it loads the library.
        val fresh = "<div><span style=\"color:#783219\">কালি</span></div>"
        assertEquals(fresh, RichDoc.parse(fresh).html())
        assertEquals("<div><span style=\"color:rgb(120, 50, 25)\">কালি</span></div>", Sanitize.html(fresh))
    }

    @Test
    fun fixtureEntriesRoundTrip() {
        val library = Json.parseToJsonElement(javaClass.getResource("/fixtures/library.json")!!.readText()).jsonObject
        for (note in library["notes"].arr!!) {
            val html = note.obj!!["html"].str!!
            assertEquals(html, RichDoc.parse(html).html())
        }
    }

    @Test
    fun plainText() {
        assertEquals("ক\n[ ] দুধ\n[x] ডিম\n\nশেষ", RichDoc.plain("ক<div>${tick}দুধ</div><div>${done}ডিম</div><div><br></div><div><br></div><div><br></div><div>শেষ</div>"))
        assertEquals("সিলেট\nচা-বাগান\nজাফলং", RichDoc.plain("<h2>সিলেট</h2><ul><li>চা-বাগান</li><li>জাফলং</li></ul>"))
        assertEquals("", RichDoc.plain("<div><br></div>"))
        assertEquals(3, Text.words("এক দুই [x] তিন"))
        assertEquals(4, Text.letters("দিনলিপি"))
        // reference/note-bn-*.png: the web app prints "১৮ শব্দ · ৬৭ অক্ষর" under this entry.
        val note = "আজ বিকেলে নদীর ধারে অনেকক্ষণ হাঁটলাম। হালকা বাতাস ছিল, দূরে একটা পালতোলা নৌকা।\nফিরে এসে এক কাপ চা।"
        assertEquals(18, Text.words(note))
        assertEquals(67, Text.letters(note))
    }

    @Test
    fun linesAndMarks() {
        val doc = RichDoc.parse("<h2>ক</h2><div>${done}খ<br>গ</div><ol><li>এক</li><li>দুই</li></ol>")
        assertEquals("ক\nখ\nগ\nএক\nদুই", doc.text)
        assertEquals(listOf("h2", "div", "div", "li", "li"), doc.lines.map { it.tag })
        assertEquals(listOf(false, false, true, false, false), doc.lines.map { it.soft })
        assertEquals(listOf(-1, 1, -1, -1, -1), doc.lines.map { it.tick })
        assertEquals(doc.lines[3].list, doc.lines[4].list)
    }

    @Test
    fun searchWords() {
        assertEquals(listOf("নদীর ধারে", "চা"), Text.terms("চা \"নদীর ধারে\""))
        assertEquals(true, Text.matcher("২৫")!!.containsMatchIn("মার্চ 2025"))
        assertEquals(true, Text.matcher("25")!!.containsMatchIn("মার্চ ২০২৫"))
    }
}
