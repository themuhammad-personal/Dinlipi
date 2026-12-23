package com.themuhammad.dinlipi.data

import kotlin.math.abs
import kotlin.math.floor
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

// JavaScript value semantics over kotlinx JSON trees. The web library is a plain JSON
// document whose key order and number formatting matter (merge compares JSON text),
// so the Android data layer keeps the same document instead of re-modelling it.

internal val JsonElement?.obj: JsonObject? get() = this as? JsonObject
internal val JsonElement?.arr: JsonArray? get() = this as? JsonArray
internal val JsonElement?.str: String? get() = (this as? JsonPrimitive)?.takeIf { it.isString }?.content
internal val JsonElement?.num: Double?
    get() = (this as? JsonPrimitive)?.takeIf { !it.isString && it !is JsonNull }?.content?.toDoubleOrNull()
internal val JsonElement?.bool: Boolean?
    get() = (this as? JsonPrimitive)?.takeIf { !it.isString }?.content?.let { if (it == "true") true else if (it == "false") false else null }

internal fun truthy(e: JsonElement?): Boolean = when {
    e == null || e is JsonNull -> false
    e is JsonPrimitive && e.isString -> e.content.isNotEmpty()
    e is JsonPrimitive -> e.bool ?: (e.num?.let { it != 0.0 && !it.isNaN() } ?: false)
    else -> true
}

/** `Number(value)` for JSON values (arrays and objects become NaN). */
internal fun toNumber(e: JsonElement?): Double = when {
    e == null -> Double.NaN
    e is JsonNull -> 0.0
    e is JsonPrimitive && e.isString -> e.content.trim().let { if (it.isEmpty()) 0.0 else it.toDoubleOrNull() ?: Double.NaN }
    e is JsonPrimitive -> e.bool?.let { if (it) 1.0 else 0.0 } ?: e.num ?: Double.NaN
    else -> Double.NaN
}

/** Numbers print as JavaScript prints them: 18, not 18.0. */
internal fun jsNumber(d: Double): JsonPrimitive =
    if (d == floor(d) && abs(d) < 9.007199254740992E15) JsonPrimitive(d.toLong()) else JsonPrimitive(d)

private const val JS_SPACE = "\t\n\u000B\u000C\r \u00A0\u1680\u2000\u2001\u2002\u2003\u2004\u2005\u2006\u2007\u2008\u2009\u200A\u2028\u2029\u202F\u205F\u3000\uFEFF"

/** `String.prototype.trim`. */
internal fun String.jsTrim(): String = trim { it in JS_SPACE }
