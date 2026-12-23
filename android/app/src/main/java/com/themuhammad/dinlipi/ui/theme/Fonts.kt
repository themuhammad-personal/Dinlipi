package com.themuhammad.dinlipi.ui.theme

import android.content.Context
import android.graphics.Typeface
import android.graphics.fonts.Font
import android.graphics.fonts.FontFamily as PlatformFamily
import android.graphics.fonts.FontStyle as PlatformStyle
import android.os.Build
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontFamily
import java.nio.ByteBuffer

/**
 * The CSS font stacks of the web app (src/type/fonts.css, src/index.css, base.css),
 * rebuilt as per-glyph fallback chains. Android has no `unicode-range`, so each
 * Latin/Bengali subset file is its own family in the chain, in CSS order.
 * Files are converted from the web's WOFF2 by tools/android/convert_fonts.py.
 */
class Fonts(private val context: Context) {
    private val robolectric = Build.FINGERPRINT == "robolectric"
    private val buffers = HashMap<String, ByteBuffer>()
    private val stacks = HashMap<String, FontFamily>()

    private fun font(name: String, weight: Int, italic: Boolean = false, variation: String? = null): Font {
        val builder = if (robolectric) {
            val buffer = buffers.getOrPut(name) {
                val bytes = context.assets.open("fonts/$name.ttf").use { it.readBytes() }
                ByteBuffer.allocateDirect(bytes.size).apply { put(bytes); rewind() }
            }
            Font.Builder(buffer.duplicate())
        } else Font.Builder(context.assets, "fonts/$name.ttf")
        builder.setWeight(weight).setSlant(if (italic) PlatformStyle.FONT_SLANT_ITALIC else PlatformStyle.FONT_SLANT_UPRIGHT)
        if (variation != null) builder.setFontVariationSettings(variation)
        return builder.build()
    }

    private fun family(vararg fonts: Font): PlatformFamily {
        val builder = PlatformFamily.Builder(fonts[0])
        for (i in 1 until fonts.size) builder.addFont(fonts[i])
        return builder.build()
    }

    private fun stack(key: String, system: String, weight: Int = 400, families: () -> List<PlatformFamily>): FontFamily = stacks.getOrPut(key) {
        val list = families()
        val builder = Typeface.CustomFallbackBuilder(list[0])
        for (i in 1 until list.size) builder.addCustomFallback(list[i])
        FontFamily(builder.setSystemFallback(system).setStyle(PlatformStyle(weight, PlatformStyle.FONT_SLANT_UPRIGHT)).build())
    }

    // 'Dinlipi Numerals': Bengali digits of Tiro Bangla (100-500) and Noto Serif Bengali (501-900).
    private val numerals by lazy { family(font("dinlipi_numerals_regular", 500), font("dinlipi_numerals_bold", 501)) }
    private val tiroLatin by lazy { family(font("tiro_bangla_0", 400), font("tiro_bangla_2", 400, italic = true)) }
    private val tiroBengali by lazy { family(font("tiro_bangla_1", 400), font("tiro_bangla_3", 400, italic = true)) }
    private val notoSerifBengali by lazy { family(font("noto_serif_bengali_17", 600)) }
    private val hindLatin by lazy { family(font("hind_siliguri_4", 400), font("hind_siliguri_8", 600)) }
    private val hindBengali by lazy { family(font("hind_siliguri_5", 400), font("hind_siliguri_9", 600)) }
    private val cormorant by lazy { family(font("cormorant_garamond_18", 500), font("cormorant_garamond_19", 600)) }
    private val figtree by lazy { family(*listOf(400, 500, 600, 700).map { font("figtree_variable", it, variation = "'wght' $it") }.toTypedArray()) }
    private fun figtreeAt(weight: Int) = family(font("figtree_variable", weight, variation = "'wght' $weight"))

    /**
     * --ui. Bengali (base.css :root): `"Dinlipi Numerals", "Hind Siliguri", "Noto Sans Bengali", …, sans-serif`;
     * English (index.css): `'Dinlipi Numerals', 'Figtree Variable', 'Hind Siliguri', sans-serif`.
     * Verified against the fonts Chromium reports for the web app (reference/README.md).
     */
    fun ui(en: Boolean): FontFamily =
        if (en) stack("ui-en", "sans-serif") { listOf(numerals, figtree, hindBengali) }
        else stack("ui-bn", "sans-serif") { listOf(numerals, hindLatin, hindBengali) }

    /** --headline. */
    fun headline(en: Boolean): FontFamily =
        if (en) stack("headline-en", "serif", 600) { listOf(numerals, cormorant, notoSerifBengali) }
        else stack("headline-bn", "serif", 600) { listOf(numerals, notoSerifBengali, tiroLatin, tiroBengali) }

    /** --f-kothakoli (the Bengali wordmark). */
    val kothakoli: FontFamily get() = stack("kothakoli", "serif") { listOf(family(font("fn_kothakoli_24", 400)), tiroLatin, tiroBengali, notoSerifBengali) }

    /** --english (the English wordmark). */
    val english: FontFamily get() = stack("english", "serif", 600) { listOf(cormorant) }

    /** `.time-display`: 'Figtree Variable', var(--ui) at an exact variable weight. */
    fun time(weight: Int, en: Boolean): FontFamily = stack("time-$weight-$en", "sans-serif", weight) {
        if (en) listOf(figtreeAt(weight), numerals, hindBengali) else listOf(figtreeAt(weight), numerals, hindLatin, hindBengali)
    }

    /** `.bangla .big-time`: 'Dinlipi Numerals', var(--ui). */
    fun banglaTime(en: Boolean): FontFamily = stack("bangla-time-$en", "sans-serif") {
        if (en) listOf(numerals, figtree, hindBengali) else listOf(numerals, hindLatin, hindBengali)
    }
}

val LocalFonts = staticCompositionLocalOf<Fonts> { error("Fonts are not provided") }
