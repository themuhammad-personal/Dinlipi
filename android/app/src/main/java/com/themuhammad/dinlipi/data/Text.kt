package com.themuhammad.dinlipi.data

import com.themuhammad.dinlipi.core.Clock
import java.text.Normalizer
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.max

/** Dates, numbers and search text (`ft`, `W`, `v`, `Z`, `$t`, `ta`, `Nl`, `searchTerms`, `highlights`). */
object Text {
    private val monthsBn = listOf("জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর")
    val monthsEn = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    val weekdaysBn = listOf("রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার")
    val weekdaysEn = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")

    fun months(en: Boolean) = if (en) monthsEn else monthsBn
    fun ascii(text: String): String = buildString(text.length) { for (c in text) append(if (c in '০'..'৯') '0' + (c - '০') else c) }
    fun nfc(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFC)
    fun fold(text: String): String = nfc(text).lowercase(Locale.ROOT).jsTrim()

    fun day(iso: String): LocalDate? = if (iso.length != 10) null else try { LocalDate.parse(iso) } catch (_: Exception) { null }
    fun valid(iso: String): Boolean = day(iso)?.let { it.year in 100..9999 } == true
    fun plus(iso: String, days: Int): String = LocalDate.parse(iso).plusDays(days.toLong()).toString()
    fun monthOf(iso: String): String = iso.take(7) + "-01"
    fun addMonths(iso: String, months: Int): String = LocalDate.parse(monthOf(iso)).plusMonths(months.toLong()).toString()
    fun weekday(iso: String): Int = LocalDate.parse(iso).dayOfWeek.value % 7
    fun between(a: String, b: String): Int = ChronoUnit.DAYS.between(LocalDate.parse(a), LocalDate.parse(b)).toInt()

    /** `v(date, kind)`: "full" with the weekday, "date", "month" or "short". */
    fun long(iso: String, kind: String, en: Boolean): String {
        val d = day(iso) ?: return ""
        val month = months(en)[d.monthValue - 1]
        if (en) return when (kind) {
            "full" -> "${weekdaysEn[d.dayOfWeek.value % 7]} ${d.dayOfMonth} $month ${d.year}"
            "month" -> "$month ${d.year}"
            "short" -> "${d.dayOfMonth} $month"
            else -> "${d.dayOfMonth} $month ${d.year}"
        }
        return Clock.numbers(when (kind) {
            "full" -> "${weekdaysBn[d.dayOfWeek.value % 7]}, ${d.dayOfMonth} $month, ${d.year}"
            "month" -> "$month ${d.year}"
            "short" -> "${d.dayOfMonth} $month"
            else -> "${d.dayOfMonth} $month, ${d.year}"
        })
    }

    /** `$t`: 14/03/2025, or 14/03 without the year. */
    fun short(iso: String, en: Boolean, year: Boolean = true): String {
        if (!valid(iso)) return ""
        val (y, m, d) = iso.split("-")
        val text = "$d/$m" + if (year) "/$y" else ""
        return if (en) text else Clock.numbers(text)
    }

    fun wallTime(hour: Int, minute: Int, prefs: Prefs): String {
        val raw = (if (prefs.twentyFour) Clock.pad(hour) else (if (hour % 12 == 0) 12 else hour % 12).toString()) + ":" + Clock.pad(minute)
        val shown = if (prefs.bengali) Clock.numbers(raw) else raw
        if (prefs.twentyFour) return shown
        if (prefs.en) return shown + if (hour < 12) " AM" else " PM"
        val part = when { hour < 5 -> "রাত"; hour < 12 -> "সকাল"; hour < 15 -> "দুপুর"; hour < 18 -> "বিকেল"; hour < 20 -> "সন্ধ্যা"; else -> "রাত" }
        return "$part $shown"
    }

    private val ticks = Regex("\\[[x ]]")
    private val spaces = Regex("\\s+")
    fun words(text: String): Int = text.replace(ticks, " ").jsTrim().split(spaces).count { it.isNotEmpty() }

    /** Counts graphemes, not individual vowel signs or parts of an emoji. */
    fun letters(text: String): Int {
        val plain = text.replace(Regex("\\[[x ]] ?"), "").replace("\n", "")
        // Extended grapheme clusters as Intl.Segmenter counts them, including Bengali conjuncts.
        var count = 0
        var previous = 0
        var i = 0
        while (i < plain.length) {
            val c = plain.codePointAt(i)
            i += Character.charCount(c)
            val type = Character.getType(c).toByte()
            val joins = type == Character.NON_SPACING_MARK || type == Character.COMBINING_SPACING_MARK || type == Character.ENCLOSING_MARK ||
                c == 0x200C || c == 0x200D || c in 0xFE00..0xFE0F || c in 0x1F3FB..0x1F3FF
            if (!joins && previous != 0x200D && !(previous == 0x09CD && c in 0x0995..0x09DF)) count++
            previous = c
        }
        return count
    }

    private val token = Regex("\"[^\"]+\"|\\S+")

    /** Unquoted words can match across fields; quoted text stays together. */
    fun terms(query: String): List<String> = token.findAll(ascii(fold(query)))
        .map { it.value.let { t -> if (t.length > 2 && t.startsWith('"') && t.endsWith('"')) t.substring(1, t.length - 1) else t } }
        .distinct().sortedByDescending { it.length }.toList()

    fun matcher(query: String): Regex? {
        val parts = terms(query).map { term -> term.map { c -> if (c in '0'..'9') "[$c${Clock.numbers(c)}]" else Regex.escape(c.toString()) }.joinToString("") }
        return if (parts.isEmpty()) null else Regex(parts.joinToString("|"), RegexOption.IGNORE_CASE)
    }

    /** `gr`: the piece of an entry shown under its title, starting near the first match. */
    fun excerpt(text: String, matcher: Regex?, query: String): String {
        val source = nfc(text).replace('\n', ' ')
        val start = if (matcher == null) 0 else max(0, (matcher.find(source)?.range?.first ?: -1) - 30)
        val length = max(145, if (matcher == null) 0 else query.length + 60)
        return (if (start > 0) "… " else "") + source.substring(start, minOf(source.length, start + length))
    }
}
