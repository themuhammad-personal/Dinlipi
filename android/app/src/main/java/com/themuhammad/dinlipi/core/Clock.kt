package com.themuhammad.dinlipi.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin

enum class Weather { clear, fair, cloudy, rain, mist }

data class Forecast(val now: Weather, val next: Weather, val fraction: Double)

/** The clock half of the web preferences (src/lib/clock.ts `Preferences`). */
data class ClockPrefs(
    val zone: String = "local",
    val twentyFour: Boolean = false,
    val seconds: Boolean = true,
    val bengali: Boolean = true,
    val hijriDate: Boolean = true,
    val hijriAdjust: Int = 0,
    val motion: Boolean = true,
    val sound: Boolean = false,
    val reduce: Boolean = false,
    val lang: String = "bn",
    val theme: String = "time",
)

/** Port of src/lib/clock.ts. A "wall" time is local wall-clock time stored in UTC fields, as on the web. */
object Clock {
    const val HOUR = 3_600_000L
    const val DAY = 24 * HOUR
    private const val DIGITS = "০১২৩৪৫৬৭৮৯"
    private val weekdays = listOf("রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার")
    private val months = listOf("জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর")
    private val englishWeekdays = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
    private val englishMonths = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    private val lunarBn = listOf("মহররম", "সফর", "রবিউল আউয়াল", "রবিউস সানি", "জমাদিউল আউয়াল", "জমাদিউস সানি", "রজব", "শাবান", "রমজান", "শাওয়াল", "জিলকদ", "জিলহজ")
    private val lunarEn = listOf("Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani", "Jumada al-Awwal", "Jumada al-Thani", "Rajab", "Sha’ban", "Ramadan", "Shawwal", "Dhul Qa’dah", "Dhul Hijjah")

    class Wall(val millis: Long) {
        private val t = Instant.ofEpochMilli(millis).atOffset(ZoneOffset.UTC)
        val year: Int get() = t.year
        val month: Int get() = t.monthValue - 1
        val day: Int get() = t.dayOfMonth
        val weekday: Int get() = t.dayOfWeek.value % 7
        val hours: Int get() = t.hour
        val minutes: Int get() = t.minute
        val seconds: Int get() = t.second
        val iso: String get() = t.toLocalDate().toString()
    }

    fun numbers(value: Any): String {
        val s = value.toString()
        val out = StringBuilder(s.length)
        for (c in s) out.append(if (c in '0'..'9') DIGITS[c - '0'] else c)
        return out.toString()
    }

    fun pad(n: Int): String = n.toString().padStart(2, '0')

    fun dateAt(time: Long, zone: String): Wall {
        val offset = if (zone == "dhaka") 360 else TimeZone.getDefault().getOffset(time) / 60000
        return Wall(time + offset * 60000L)
    }

    fun currentDay(zone: String, now: Long = System.currentTimeMillis()): String = dateAt(now, zone).iso

    fun writtenDate(date: Wall, en: Boolean): String =
        if (en) "${englishWeekdays[date.weekday]} ${date.day} ${englishMonths[date.month]} ${date.year}"
        else "${weekdays[date.weekday]}, ${numbers(date.day)} ${months[date.month]} ${numbers(date.year)}"

    private fun lunarParts(stamp: Long): Triple<Int, Int, Int> {
        try {
            val h = HijrahDate.from(LocalDate.ofEpochDay(Math.floorDiv(stamp, DAY)))
            val day = h.get(ChronoField.DAY_OF_MONTH)
            val month = h.get(ChronoField.MONTH_OF_YEAR)
            val year = h.get(ChronoField.YEAR)
            if (month in 1..12 && day in 1..30 && year != 0) return Triple(day, month, year)
        } catch (_: RuntimeException) { /* Outside the Umm al-Qura table. */ }
        // Tabular Hijri fallback: the civil epoch and the 30-year leap-day cycle.
        val days = (stamp - LocalDate.of(622, 7, 19).toEpochDay() * DAY).toDouble() / DAY
        val year = floor((30 * days + 10646) / 10631)
        val elapsed = days - 354 * (year - 1) - floor((3 + 11 * year) / 30)
        val month = min(12.0, 1 + floor(elapsed / 29.5))
        return Triple((elapsed - ceil((month - 1) * 29.5) + 1).toInt(), month.toInt(), year.toInt())
    }

    fun hijriDate(date: Wall, en: Boolean, adjust: Int = 0): String {
        val (day, month, year) = lunarParts((Math.floorDiv(date.millis, DAY) + adjust) * DAY)
        return if (en) "$day ${lunarEn[month - 1]} $year AH"
        else "${numbers(day)} ${lunarBn[month - 1]} ${numbers(year)} হিজরি"
    }

    /** SunCalc.getTimes(date, lat, lng): sunrise and sunset only (-0.833 degrees). */
    private fun sunTimes(date: Long, lat: Double, lng: Double): Pair<Long, Long> {
        val rad = PI / 180
        val lw = rad * -lng
        val phi = rad * lat
        val d = date / 86400000.0 - 0.5 + 2440588 - 2451545
        val n = floor(d - 0.0009 - lw / (2 * PI) + 0.5)
        val ds = 0.0009 + (0 + lw) / (2 * PI) + n
        val m = rad * (357.5291 + 0.98560028 * ds)
        val c = rad * (1.9148 * sin(m) + 0.02 * sin(2 * m) + 0.0003 * sin(3 * m))
        val l = m + c + rad * 102.9372 + PI
        val dec = asin(sin(0.0) * cos(rad * 23.4397) + cos(0.0) * sin(rad * 23.4397) * sin(l))
        val noon = 2451545 + ds + 0.0053 * sin(m) - 0.0069 * sin(2 * l)
        val h0 = -0.833 * rad
        val w = acos((sin(h0) - sin(phi) * sin(dec)) / (cos(phi) * cos(dec)))
        val a = 0.0009 + (w + lw) / (2 * PI) + n
        val set = 2451545 + a + 0.0053 * sin(m) - 0.0069 * sin(2 * l)
        val rise = noon - (set - noon)
        fun fromJulian(j: Double) = ((j + 0.5 - 2440588) * 86400000.0).toLong()
        return fromJulian(rise) to fromJulian(set)
    }

    private class Almanac(val midnight: Long, val rise: Long, val set: Long, val previousSet: Long, val nextRise: Long)

    @Volatile private var almanac: Almanac? = null

    // This is Nodibela's virtual village, not the coordinates of the visitor.
    private fun villageDay(midnight: Long): Almanac {
        val origin = midnight - 6 * HOUR
        fun sun(day: Int) = sunTimes(origin + day * DAY + 12 * HOUR, 23.8, 90.4)
        val (rise, set) = sun(0)
        return Almanac(midnight, rise, set, sun(-1).second, sun(1).first)
    }

    /** Returns (skyHour, moon) where moon is -1 below the horizon. */
    fun solarTime(wall: Long): Pair<Double, Double> {
        val midnight = Math.floorDiv(wall, DAY) * DAY
        val day = almanac?.takeIf { it.midnight == midnight } ?: villageDay(midnight).also { almanac = it }
        val instant = wall - 6 * HOUR
        val solar = when {
            instant < day.rise -> 6 - 12.0 * (day.rise - instant) / (day.rise - day.previousSet)
            instant > day.set -> 18 + 12.0 * (instant - day.set) / (day.nextRise - day.set)
            else -> 6 + 12.0 * (instant - day.rise) / (day.set - day.rise)
        }
        val skyHour = (solar + 24) % 24
        val moon = ((skyHour + 6) % 24) / 12
        return skyHour to (if (moon <= 1) moon else -1.0)
    }

    // Seasonal, reproducible weather windows. No network, GPS, or time-of-day overrides.
    fun forecast(wall: Long): Forecast {
        val period = wall / (HOUR * 1.5)
        fun scene(i: Int): Weather {
            val stamp = Instant.ofEpochMilli((i * HOUR * 1.5).toLong()).atOffset(ZoneOffset.UTC)
            val m = stamp.monthValue - 1
            val h = stamp.hour
            val monsoon = m in 4..8
            var n = (i xor (i ushr 16)) * 0x7feb352d
            n = (n xor (n ushr 15)) * 0x846ca68b.toInt()
            val key = ((n xor (n ushr 16)).toLong() and 0xFFFFFFFFL) % 100
            if ((m == 11 || m < 2) && h in 4..7 && key < 26) return Weather.mist
            if (key < (if (monsoon) 23 else 3)) return Weather.rain
            if (key < (if (monsoon) 46 else 12)) return Weather.cloudy
            return if (key < 62) Weather.fair else Weather.clear
        }
        val i = floor(period).toInt()
        return Forecast(scene(i), scene(i + 1), period - i)
    }

    fun greeting(hour: Int, en: Boolean): String = when {
        hour < 5 || hour >= 20 -> if (en) "Good night" else "শুভ রাত"
        hour < 12 -> if (en) "Good morning" else "শুভ সকাল"
        hour < 15 -> if (en) "Good afternoon" else "শুভ দুপুর"
        hour < 18 -> if (en) "Good afternoon" else "শুভ বিকেল"
        else -> if (en) "Good evening" else "শুভ সন্ধ্যা"
    }
}

/** One measured instant (src/lib/daylight.ts `measure`). */
class Moment(val date: Clock.Wall, val skyHour: Double, val light: Light, val weather: Weather) {
    companion object {
        fun measure(now: Long, prefs: ClockPrefs): Moment {
            val date = Clock.dateAt(now, prefs.zone)
            val (skyHour, moon) = Clock.solarTime(date.millis)
            val forecast = Clock.forecast(date.millis)
            return Moment(date, skyHour, Light.of(skyHour, moon, forecast), if (forecast.fraction > .955) forecast.next else forecast.now)
        }
    }
}
