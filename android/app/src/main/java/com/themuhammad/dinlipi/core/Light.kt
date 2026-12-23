package com.themuhammad.dinlipi.core

import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** Port of src/scene/palette.ts. */
data class Light(
    val night: Double, val dusk: Double, val dawn: Double, val day: Double, val gold: Double,
    val sun: Double, val moon: Double, val moonHeight: Double, val altitude: Double,
    val cloud: Double, val fog: Double, val rainfall: Double, val breeze: Double,
) {
    companion object {
        // night=0, dusk=1, dawn=2, day=3, gold=4
        private val cycle = listOf(
            0.0 to 0, 4.8 to 0, 5.46 to 1, 6.09 to 2, 7.55 to 2, 10.22 to 3, 13.8 to 3,
            16.68 to 4, 17.92 to 4, 18.52 to 1, 19.35 to 0, 24.0 to 0,
        )
        // cloud, fog, rainfall, breeze
        private val sky = mapOf(
            Weather.clear to doubleArrayOf(0.0, 0.0, 0.0, 0.74),
            Weather.fair to doubleArrayOf(0.06, 0.0, 0.0, 1.06),
            Weather.cloudy to doubleArrayOf(0.68, 0.11, 0.0, 1.65),
            Weather.rain to doubleArrayOf(1.0, 0.23, 1.0, 2.4),
            Weather.mist to doubleArrayOf(0.32, 1.0, 0.0, 0.4),
        )

        fun clamp(v: Double, lo: Double = 0.0, hi: Double = 1.0): Double = max(lo, min(hi, v))

        fun smooth(a: Double, b: Double, v: Double): Double {
            val p = clamp((v - a) / (b - a))
            return p * p * (3 - 2 * p)
        }

        fun of(hour: Double, moon: Double, forecast: Forecast): Light {
            val i = cycle.indexOfFirst { it.first > hour }
            val (a, from) = cycle[i - 1]
            val (b, to) = cycle[i]
            val ratio = smooth(a, b, hour)
            val tones = DoubleArray(5)
            tones[from] += 1 - ratio
            tones[to] += ratio
            val now = sky.getValue(forecast.now)
            val next = sky.getValue(forecast.next)
            val blend = smooth(0.91, 1.0, forecast.fraction)
            fun weather(k: Int) = now[k] + (next[k] - now[k]) * blend
            return Light(
                tones[0], tones[1], tones[2], tones[3], tones[4],
                sun = clamp((hour - 6) / 12), moon = clamp(moon),
                moonHeight = if (moon < 0) 0.0 else sin(moon * PI),
                altitude = sin((hour - 6) * PI / 12),
                cloud = weather(0), fog = weather(1), rainfall = weather(2), breeze = weather(3),
            )
        }
    }
}

/**
 * Every custom property that `illuminate()` in src/lib/daylight.ts writes to :root.
 * [rgb] holds 0xRRGGBB, [alpha] the opacity of `rgb(r g b / a)` values, [numbers] the rest
 * (percentages and px values as plain numbers; art-filter as art-sepia/-brightness/-saturate).
 */
class Tokens(
    val dark: Boolean,
    val theme: String,
    val rgb: Map<String, Int>,
    val alpha: Map<String, Double>,
    val numbers: Map<String, Double>,
) {
    fun number(name: String): Double = numbers.getValue(name)
    fun float(name: String): Float = numbers.getValue(name).toFloat()
    fun argb(name: String): Int {
        val a = alpha[name] ?: 1.0
        return (floor(a * 255 + .5).toInt() shl 24) or rgb.getValue(name)
    }
}

object Daylight {
    private fun parse(hex: String) = doubleArrayOf(
        hex.substring(0, 2).toInt(16).toDouble(), hex.substring(2, 4).toInt(16).toDouble(), hex.substring(4, 6).toInt(16).toDouble(),
    )
    private fun channel(v: Double) = floor(Light.clamp(v, 0.0, 255.0) + .5).toInt()
    private fun pack(a: DoubleArray) = (channel(a[0]) shl 16) or (channel(a[1]) shl 8) or channel(a[2])
    private fun quantize(a: DoubleArray) = doubleArrayOf(channel(a[0]).toDouble(), channel(a[1]).toDouble(), channel(a[2]).toDouble())
    private fun mix(a: DoubleArray, b: DoubleArray, p: Double) = DoubleArray(3) { a[it] + (b[it] - a[it]) * p }
    private val white = parse("ffffff")
    private val black = parse("000000")

    private fun luma(a: DoubleArray): Double {
        fun linear(v: Double) = if (v / 255 <= .04045) v / 3294.6 else ((v / 255 + .055) / 1.055).pow(2.4)
        return linear(a[0]) * .2126 + linear(a[1]) * .7152 + linear(a[2]) * .0722
    }

    private fun contrast(a: DoubleArray, b: DoubleArray): Double {
        val x = luma(a)
        val y = luma(b)
        return (max(x, y) + .05) / (min(x, y) + .05)
    }

    // Near the middle of twilight a naive crossfade would turn both paper and ink grey.
    private class Surface(basis: DoubleArray) {
        val paper = quantize(basis)
        val dark = luma(paper) < 0.179
        val deepest = if (dark) white else black
        val headroom = Light.smooth(4.6, 10.5, contrast(paper, deepest))
        fun ground(light: String, night: String, fraction: Double) = pack(mix(paper, parse(if (dark) night else light), fraction * headroom))
        fun ink(light: String, night: String, floor: Double = 6.9): Int {
            val preferred = parse(if (dark) night else light)
            val target = min(contrast(paper, deepest), floor)
            if (contrast(paper, preferred) >= target) return pack(preferred)
            var low = 0.0
            var high = 1.0
            repeat(10) {
                val p = (low + high) / 2
                if (contrast(paper, mix(preferred, deepest, p)) < target) low = p else high = p
            }
            return pack(mix(preferred, deepest, high))
        }
    }

    fun illuminate(light: Light, theme: String, systemDark: Boolean): Tokens {
        val manualDark = theme == "dark" || (theme == "auto" && systemDark)
        val timed = theme == "time"
        val weights = doubleArrayOf(light.night, light.dusk, light.dawn, light.day, light.gold)
        fun pigment(vararg stops: String): DoubleArray {
            val sum = DoubleArray(3)
            for (i in 0..4) {
                val stop = parse(stops[i])
                for (j in 0..2) sum[j] += stop[j] * weights[i]
            }
            return sum
        }
        // All these layers use exactly the same five paint weights as the sky.
        val depth = light.night + .74 * light.dusk
        val shade = if (timed) depth else if (manualDark) 1.0 else 0.0
        val cloud = light.cloud * .23
        val sky = Surface(mix(pigment("0a1b37", "423957", "fff0cf", "fff9e9", "ffe5bb"), mix(parse("dce7e5"), parse("25354d"), depth), cloud))
        val paperTone = pigment("0e203c", "494564", "f9ead7", "fcf6e9", "fae7c8")
        val base = if (timed) mix(paperTone, mix(parse("d9e6e6"), parse("112945"), depth), cloud) else parse(if (manualDark) "0e203c" else "fcf4e3")
        val s = Surface(base)
        val dark = s.dark
        val headroom = s.headroom
        val warmth = if (timed) light.gold * .92 + light.dawn * .57 + light.dusk * .32 else .13 * (1 - shade)
        val desk = (if (timed) .96 + light.altitude * .06 - light.cloud * .08 else 1.0) - shade * .08
        val windowLight = if (timed) (1 - depth) * (light.sun - .5) + .5 - .32 * depth else .16
        val primary = if (dark) mix(parse("ffddac"), parse("c6e4ff"), shade) else mix(parse("833d24"), parse("713122"), warmth)
        val tone = if (dark) 0xB9D7FB else 0x502E14
        val overcast = if (timed) light.cloud else 0.0
        fun atmosphere(night: String, dusk: String, dawn: String, day: String, gold: String): Int {
            val dry = if (timed) pigment(night, dusk, dawn, day, gold) else parse(if (manualDark) night else day)
            return pack(mix(dry, mix(parse("9fb7c1"), parse("1b324e"), shade), overcast * .54))
        }
        fun pair(day: String, night: String) = pack(mix(parse(day), parse(night), shade))

        val rgb = LinkedHashMap<String, Int>()
        val alpha = HashMap<String, Double>()
        val n = LinkedHashMap<String, Double>()
        rgb["paper"] = pack(s.paper)
        rgb["sheet"] = s.ground("fffcf6", "1b3656", .58)
        rgb["bar"] = s.ground("e4d4be", "081736", .42)
        rgb["soft"] = s.ground("c5a782", "81addb", if (dark) .20 else .33)
        rgb["wash"] = s.ground("cfb484", "7899c8", .18)
        rgb["ink"] = s.ink("302016", "f1f7ff", 10.0)
        rgb["sub"] = s.ink("553c2e", "d4e6fb", 7.6)
        rgb["dim"] = s.ink("705342", "b8cee6", 6.8)
        rgb["umber"] = s.ink("783219", "ffb690", 8.0)
        rgb["ochre"] = s.ink("7a5514", "fcd486", 8.0)
        rgb["forest"] = s.ink("2d523c", "a5e6b5", 8.0)
        rgb["azure"] = s.ink("1d4d5e", "97dff4", 8.0)
        rgb["violet"] = s.ink("483a6b", "d7bcff", 8.0)
        rgb["rose"] = s.ink("7d2c42", "ffb1c5", 8.0)
        rgb["accent"] = s.ink("833c22", "b2ddff")
        rgb["accent2"] = s.ink("5c2916", "e6f3ff")
        rgb["gold"] = s.ink("82501d", "ffdd9b")
        rgb["red"] = s.ink("8b2623", "ffa094")
        rgb["green"] = s.ink("375837", "b8d5a5")
        rgb["heat"] = s.ink("954926", "dd9662", 4.8)
        rgb["btn"] = pack(primary)
        rgb["btn2"] = pack(mix(primary, if (dark) white else black, .135))
        rgb["button-ink"] = if (dark) 0x081e3b else 0xfffbf0
        rgb["on-accent"] = if (dark) 0x071831 else 0xfffcf7
        rgb["line"] = tone; alpha["line"] = .09 + headroom * .115
        rgb["rule"] = tone; alpha["rule"] = .158 * headroom
        rgb["shadow"] = if (dark) 0x000616 else 0x160B04; alpha["shadow"] = .19 + shade * .36
        rgb["edge-gold"] = tone; alpha["edge-gold"] = .18 + headroom * .15
        rgb["sky-paper"] = pack(sky.paper)
        rgb["sky-ink"] = sky.ink("30231c", "f7faff", 10.0)
        rgb["sky-accent"] = sky.ink("82391e", "ffe5b6", 7.8)
        rgb["sky-detail"] = sky.ink("50372d", "dbeaff", 7.7)
        n["sky-gain"] = 1 - sky.headroom
        n["shade"] = shade
        n["warmth"] = warmth
        n["grain"] = headroom
        rgb["sky-top"] = atmosphere("0d2041", "373554", "ffc89f", "84c9ed", "f5ad74")
        rgb["sky-middle"] = atmosphere("234876", "6d5881", "ffd6ae", "b0dded", "ffbc70")
        rgb["sky-low"] = atmosphere("7288b2", "e49783", "ffdfb0", "fff3d0", "ffcb81")
        rgb["mist"] = atmosphere("9cbfe6", "fcc6a2", "fff0cf", "fff9e7", "ffe599")
        rgb["water"] = atmosphere("254f80", "7d6579", "d5bba5", "a6d9df", "d59861")
        rgb["deep-water"] = atmosphere("112c52", "3b4662", "97b6c5", "66a8b5", "aa7058")
        rgb["mountain"] = atmosphere("25395d", "674c6d", "858a9a", "639ab3", "93615e")
        rgb["shine"] = pair("fffde2", "e2f7ff")
        rgb["branch"] = pair("503023", "0b162c")
        rgb["leaf-deep"] = pair("134741", "071932")
        rgb["leaf-mid"] = pair("448062", "1e4670")
        rgb["young-leaf"] = pair("94b44f", "386690")
        rgb["tree"] = pair("25584e", "0b2241")
        rgb["reed"] = pair("a4bc5a", "4e82a1")
        rgb["straw"] = pair("f5d584", "6784ad")
        rgb["sail-rim"] = pair("ffdd92", "a5cce2")
        rgb["sail-mid"] = pair("de6b30", "457099")
        rgb["sail-shadow"] = pair("924322", "0e2440")
        rgb["bud-tip"] = pair("ff6c8b", "92c6ff")
        rgb["bud-mid"] = pair("fff7e0", "eff8ff")
        rgb["bud-base"] = pair("c93c68", "91a7e3")
        n["nightlight"] = shade
        n["daylight"] = 1 - shade
        n["disc"] = 1 - overcast * .94
        n["starlight"] = shade * (1 - overcast)
        n["cloud-light"] = .64 - .48 * shade + .17 * overcast
        n["drizzle"] = if (timed) light.rainfall * .41 else 0.0
        n["desk-light"] = desk
        n["desk-warm"] = 6 + 18 * warmth
        n["book-light"] = 1.055 - shade * .028 - overcast * .03
        n["sunward"] = 12 + windowLight * 72
        n["shadow-offset"] = if (timed) (0.5 - light.sun) * (1 - depth) * 12 else 4.0
        n["shadow-softness"] = floor(11 + 10 * (if (timed) 1 - light.day else shade) + .5)
        n["art-sepia"] = warmth * .1
        n["art-brightness"] = 1.02 + shade * .09
        n["art-saturate"] = 1.12 - shade * .07
        rgb["ink-edge"] = s.ground("efd4a0", "364261", .37)
        rgb["old-edge"] = s.ground("d8b679", "414058", .45)
        return Tokens(dark, theme, rgb, alpha, n)
    }
}
