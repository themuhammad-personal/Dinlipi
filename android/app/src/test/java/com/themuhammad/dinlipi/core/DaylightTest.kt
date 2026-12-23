package com.themuhammad.dinlipi.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * fixtures/daylight.json is written by tools/android/generate.mjs, which runs the web
 * app's own src/lib/daylight.ts, clock.ts and palette.ts. Every clock value and every
 * CSS custom property must come out the same here.
 */
class DaylightTest {
    private val cases = Json.parseToJsonElement(javaClass.getResource("/fixtures/daylight.json")!!.readText()).jsonArray.map { it.jsonObject }
    private val prefs = ClockPrefs(zone = "dhaka")

    @Test
    fun clockMatchesWeb() {
        for (case in cases) {
            val now = case["now"]!!.jsonPrimitive.long
            val moment = Moment.measure(now, prefs)
            val where = "at $now"
            assertEquals(where, case["skyHour"]!!.jsonPrimitive.double, moment.skyHour, 1e-6)
            assertEquals(where, case["weather"]!!.jsonPrimitive.content, moment.weather.name)
            val light = case["light"]!!.jsonObject
            val actual = mapOf(
                "night" to moment.light.night, "dusk" to moment.light.dusk, "dawn" to moment.light.dawn, "day" to moment.light.day,
                "gold" to moment.light.gold, "sun" to moment.light.sun, "moon" to moment.light.moon, "moonHeight" to moment.light.moonHeight,
                "altitude" to moment.light.altitude, "cloud" to moment.light.cloud, "fog" to moment.light.fog,
                "rainfall" to moment.light.rainfall, "breeze" to moment.light.breeze,
            )
            for ((key, value) in actual) assertEquals("$where light.$key", light[key]!!.jsonPrimitive.double, value, 1e-6)
            assertEquals(where, case["written"]!!.jsonPrimitive.content, Clock.writtenDate(moment.date, false))
            assertEquals(where, case["hijri"]!!.jsonPrimitive.content, Clock.hijriDate(moment.date, false, 0))
            assertEquals(where, case["day"]!!.jsonPrimitive.content, Clock.currentDay("dhaka", now))
            assertEquals(where, case["greeting"]!!.jsonPrimitive.content, Clock.greeting(moment.date.hours, false))
        }
    }

    @Test
    fun tokensMatchWeb() {
        val rgbAlpha = Regex("rgb\\((\\d+) (\\d+) (\\d+) / ([\\d.eE+-]+)\\)")
        for (case in cases) {
            val now = case["now"]!!.jsonPrimitive.long
            val theme = case["theme"]!!.jsonPrimitive.content
            val tokens = Daylight.illuminate(Moment.measure(now, prefs).light, theme, false)
            for ((key, element) in case["vars"]!!.jsonObject) {
                val name = key.removePrefix("--")
                val expected = element.jsonPrimitive.content
                val where = "$theme at $now --$name"
                when {
                    expected.startsWith("#") -> assertEquals(where, expected, "#%06x".format(tokens.rgb.getValue(name)))
                    expected.startsWith("rgb(") -> {
                        val (r, g, b, a) = rgbAlpha.matchEntire(expected)!!.destructured
                        assertEquals(where, (r.toInt() shl 16) or (g.toInt() shl 8) or b.toInt(), tokens.rgb.getValue(name))
                        assertEquals(where, a.toDouble(), tokens.alpha.getValue(name), 1e-9)
                    }
                    expected.startsWith("sepia(") -> {
                        val (sepia, brightness, saturate) = Regex("[\\d.]+").findAll(expected).map { it.value.toDouble() }.toList()
                        assertEquals(where, sepia, tokens.number("art-sepia"), 6e-4)
                        assertEquals(where, brightness, tokens.number("art-brightness"), 6e-4)
                        assertEquals(where, saturate, tokens.number("art-saturate"), 6e-4)
                    }
                    expected.endsWith("%") -> assertEquals(where, expected.dropLast(1).toDouble(), tokens.number(name), 6e-3)
                    expected.endsWith("px") -> assertEquals(where, expected.dropLast(2).toDouble(), tokens.number(name), .051)
                    else -> assertEquals(where, expected.toDouble(), tokens.number(name), 6e-5)
                }
            }
        }
    }
}
