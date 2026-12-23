package com.themuhammad.dinlipi.ui.home

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.unit.dp
import com.themuhammad.dinlipi.generated.FontMetrics
import com.themuhammad.dinlipi.ui.theme.CssLinearGradient
import com.themuhammad.dinlipi.ui.theme.CssText
import com.themuhammad.dinlipi.ui.theme.LocalFonts
import com.themuhammad.dinlipi.ui.theme.LocalTokens
import com.themuhammad.dinlipi.ui.theme.Paths
import com.themuhammad.dinlipi.ui.theme.StrokeIcon
import com.themuhammad.dinlipi.ui.theme.color
import kotlin.math.cos

// App.tsx `Masthead` and the `.mast*` rules of src/scene/clock.css.

/** One writing mark that passes through a letter of the wordmark. */
private class Mark(
    val paths: List<String>,
    val quill: Boolean = false,
    val goldFirst: Boolean = false,
    val flip: Boolean = false,
    val wide: Boolean = false,
)

private val QUILL = Mark(
    listOf(
        "M7 47c3-10 12-22 33-36C24 20 18 26 10 36c.5-6 3-11 6-15l.7 6L19 17c2-3 5-5 9-7l-1 6 4-8C36 5 44 4 50 3l-4 11-11 6 8-2c-3 5-7 10-12 13l-9 1 6 1c-4 3-9 4-14 5l-6 10z",
        "M2 51c8-5 18-4 26-4s13 0 19-3c-5 6-12 5-20 5-10 0-18 0-25 4z",
    ),
    quill = true,
)
private val BOOK_MARKED = Mark(
    listOf("M10 2v8l3-3 3 3V2", "M4 19.5v-15A2.5 2.5 0 0 1 6.5 2H19a1 1 0 0 1 1 1v18a1 1 0 0 1-1 1H6.5a1 1 0 0 1 0-5H20"),
    goldFirst = true,
)
private val NOTEBOOK_PEN = Mark(
    listOf(
        "M13.4 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-7.4", "M2 6h4", "M2 10h4", "M2 14h4", "M2 18h4",
        "M21.378 5.626a1 1 0 1 0-3.004-3.004l-5.01 5.012a2 2 0 0 0-.506.854l-.837 2.87a.5.5 0 0 0 .62.62l2.87-.837a2 2 0 0 0 .854-.506z",
    ),
    wide = true,
)
private val PEN_TOOL = Mark(
    listOf(
        "M15.707 21.293a1 1 0 0 1-1.414 0l-1.586-1.586a1 1 0 0 1 0-1.414l5.586-5.586a1 1 0 0 1 1.414 0l1.586 1.586a1 1 0 0 1 0 1.414z",
        "m18 13-1.375-6.874a1 1 0 0 0-.746-.776L3.235 2.028a1 1 0 0 0-1.207 1.207L5.35 15.879a1 1 0 0 0 .776.746L13 18",
        "m2.3 2.3 7.286 7.286", Paths.circle(11f, 11f, 2f),
    ),
    goldFirst = true, flip = true,
)
private val PEN_LINE = Mark(
    listOf("M13 21h8", "M21.174 6.812a1 1 0 0 0-3.986-3.987L3.842 16.174a2 2 0 0 0-.5.83l-1.321 4.352a.5.5 0 0 0 .623.622l4.353-1.32a2 2 0 0 0 .83-.497z"),
)
private val BOOKMARK = Mark(
    listOf("M17 3a2 2 0 0 1 2 2v15a1 1 0 0 1-1.496.868l-4.512-2.578a2 2 0 0 0-1.984 0l-4.512 2.578A1 1 0 0 1 5 20V5a2 2 0 0 1 2-2z"),
)
private val BOOK_OPEN_TEXT = Mark(
    listOf(
        "M12 7v14", "M16 12h2", "M16 8h2",
        "M3 18a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1h5a4 4 0 0 1 4 4 4 4 0 0 1 4-4h5a1 1 0 0 1 1 1v13a1 1 0 0 1-1 1h-6a3 3 0 0 0-3 3 3 3 0 0 0-3-3z",
        "M6 12h2", "M6 8h2",
    ),
    wide = true,
)
private val ELLIPSIS = listOf(Paths.circle(12f, 12f, 1f), Paths.circle(19f, 12f, 1f), Paths.circle(5f, 12f, 1f))
private val SEARCH = listOf("m21 21-4.34-4.34", Paths.circle(11f, 11f, 8f))

// Keep each Bengali vowel sign with its consonant as the wave crosses the name.
private val BENGALI = listOf("দি" to QUILL, "ন" to BOOK_MARKED, "লি" to NOTEBOOK_PEN, "পি" to PEN_TOOL)
private val ENGLISH = listOf("D" to QUILL, "i" to BOOK_MARKED, "n" to NOTEBOOK_PEN, "l" to PEN_LINE, "i" to BOOKMARK, "p" to BOOK_OPEN_TEXT, "i" to PEN_TOOL)

// @keyframes mast-ink / mast-mark: percent, opacity, translateY (em), rotateX (deg), scale.
private val INK = arrayOf(
    floatArrayOf(0f, 1f, 0f, 0f, 1f), floatArrayOf(.035f, 0f, -.33f, 68f, .72f), floatArrayOf(.22f, 0f, -.33f, 68f, .72f),
    floatArrayOf(.266f, 1f, .015f, 0f, 1.022f), floatArrayOf(.29f, 1f, 0f, 0f, 1f), floatArrayOf(1f, 1f, 0f, 0f, 1f),
)
private val MARK = arrayOf(
    floatArrayOf(0f, 0f, .33f, -68f, .72f), floatArrayOf(.0065f, 0f, .33f, -68f, .72f), floatArrayOf(.053f, 1f, -.015f, 0f, 1.048f),
    floatArrayOf(.08f, 1f, 0f, 0f, 1f), floatArrayOf(.2135f, 1f, 0f, 0f, 1f), floatArrayOf(.2565f, 0f, .33f, -68f, .72f),
    floatArrayOf(1f, 0f, .33f, -68f, .72f),
)
// @keyframes mast-glint: percent, opacity, scale.
private val GLINT = arrayOf(floatArrayOf(0f, 0f, .3f), floatArrayOf(.03f, 0f, .3f), floatArrayOf(.07f, .9f, 1f), floatArrayOf(.14f, 0f, .3f), floatArrayOf(1f, 0f, .3f))
private val EASE = CubicBezierEasing(.4f, 0f, .24f, 1f)
private const val WAVE = 5.6f

private fun sample(frames: Array<FloatArray>, p: Float, out: FloatArray) {
    var i = 1
    while (i < frames.size - 1 && frames[i][0] < p) i++
    val a = frames[i - 1]
    val b = frames[i]
    val f = if (b[0] == a[0]) 1f else EASE.transform(((p - a[0]) / (b[0] - a[0])).coerceIn(0f, 1f))
    for (k in 1 until a.size) out[k - 1] = a[k] + (b[k] - a[k]) * f
}

/** Seconds since this composition started, read only inside draw-phase lambdas. */
@Composable
private fun rememberSeconds(): State<Float> {
    val seconds = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { seconds.floatValue = (it - start) / 1e9f }
    }
    return seconds
}

@Composable
fun Masthead(en: Boolean, width: Float, viewportHeight: Float, motion: Boolean, onMenu: () -> Unit = {}, onSearch: () -> Unit = {}) {
    val t = LocalTokens.current
    val height = when {
        width <= 482f -> 65f
        width <= 620f -> 68f
        else -> (viewportHeight * .087f).coerceIn(72f, 86f)
    }
    val fontSize = when {
        width <= 374f -> 35f
        width <= 620f -> 38f
        else -> 44f
    }
    val icon = if (width <= 620f) 23f else 25f
    val edge = (width * .0535f).coerceIn(18f, 36f)
    val line = t.color("line")
    val ink = t.color("ink")
    Box(
        Modifier.fillMaxWidth().height(height.dp)
            .drawBehind { drawRect(line, Offset(0f, size.height - 1.dp.toPx()), Size(size.width, 1.dp.toPx())) }
            .padding(start = (edge - 8f).dp, end = (edge - 8f).dp, bottom = 1.dp),
    ) {
        MastButton(if (en) "Open menu" else "সাইডবার খুলুন", Modifier.align(Alignment.CenterStart), onMenu) { StrokeIcon(ELLIPSIS, icon.dp, 2.8f, ink) }
        Wordmark(en, fontSize, motion, Modifier.align(Alignment.Center))
        MastButton(if (en) "Search entries" else "লেখা খুঁজুন", Modifier.align(Alignment.CenterEnd), onSearch) { StrokeIcon(SEARCH, icon.dp, 1.9f, ink) }
    }
}

@Composable
private fun MastButton(label: String, modifier: Modifier, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier.size(44.dp).clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = label, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun Wordmark(en: Boolean, fontSize: Float, motion: Boolean, modifier: Modifier) {
    val t = LocalTokens.current
    val fonts = LocalFonts.current
    val glyphs = if (en) ENGLISH else BENGALI
    val stagger = if (en) .34f else .48f
    val tracking = if (en) .105f else .125f
    val gold = t.color("gold")
    val accent = t.color("accent")
    val brush = remember(t) { CssLinearGradient(158f, listOf(0f to gold, .25f to accent, .55f to t.color("accent2"), 1f to t.color("ink"))) }
    val seconds = if (motion) rememberSeconds() else null
    fun phase(slot: Int): Float {
        val elapsed = (seconds?.value ?: return -1f) - (1.05f + slot * stagger)
        return if (elapsed < 0f) -1f else (elapsed % WAVE) / WAVE
    }
    Row(
        modifier.clearAndSetSemantics { contentDescription = if (en) "Dinlipi" else "দিনলিপি"; heading() }.padding(horizontal = (fontSize * .15f).dp),
        horizontalArrangement = Arrangement.spacedBy((fontSize * tracking).dp),
    ) {
        glyphs.forEachIndexed { slot, (glyph, mark) ->
            val values = remember { FloatArray(4) }
            // .mast-glyph:lang(en) > span {min-width:.355em}, centred by .mast-glyph {text-align:center}
            Box(Modifier.height((fontSize * 1.25f).dp).widthIn(min = if (en) (fontSize * .355f).dp else 0.dp), contentAlignment = Alignment.Center) {
                CssText(
                    glyph, fontSize, 1.25f, if (en) fonts.english else fonts.kothakoli, if (en) 600 else 400, if (en) FontMetrics.CORMORANT_GARAMOND_19 else FontMetrics.FN_KOTHAKOLI_24, brush = brush, synthesis = FontSynthesis.None,
                    modifier = Modifier.offset(y = (fontSize * if (en) -.055f else .09f).dp).graphicsLayer {
                        val p = phase(slot)
                        if (p >= 0f) {
                            sample(INK, p, values)
                            alpha = values[0]
                            translationY = values[1] * fontSize.dp.toPx()
                            scaleX = values[3]
                            scaleY = values[3] * cos(Math.toRadians(values[2].toDouble())).toFloat()
                            transformOrigin = TransformOrigin(.5f, if (en) .54f else .43f)
                        }
                    },
                )
                if (motion) {
                    val size = fontSize * when {
                        mark.quill -> if (en) .67f else .81f
                        en -> if (mark.wide) .57f else .46f
                        else -> .73f
                    }
                    MarkIcon(mark, size, if (en) 2f else 1.75f, accent, gold, Modifier.graphicsLayer {
                        val p = phase(slot)
                        if (p < 0f) alpha = 0f else {
                            sample(MARK, p, values)
                            alpha = values[0]
                            translationY = values[1] * fontSize.dp.toPx()
                            scaleX = values[3]
                            scaleY = values[3] * cos(Math.toRadians(values[2].toDouble())).toFloat()
                        }
                    })
                    // .mast-glyph:after, a four-point glint at the top right of the letter.
                    Canvas(
                        Modifier.align(Alignment.TopEnd).offset(y = (fontSize * .07f).dp).size((fontSize * .15f).dp, (fontSize * .19f).dp).graphicsLayer {
                            val p = phase(slot)
                            if (p < 0f) alpha = 0f else {
                                sample(GLINT, p, values)
                                alpha = values[0]
                                scaleX = values[1]
                                scaleY = values[1]
                            }
                        },
                    ) {
                        val w = this.size.width
                        val h = this.size.height
                        val star = Path().apply {
                            moveTo(w * .5f, 0f); lineTo(w * .62f, h * .37f); lineTo(w, h * .5f); lineTo(w * .62f, h * .63f)
                            lineTo(w * .5f, h); lineTo(w * .38f, h * .63f); lineTo(0f, h * .5f); lineTo(w * .38f, h * .37f); close()
                        }
                        drawPath(star, gold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MarkIcon(mark: Mark, size: Float, strokeWidth: Float, accent: Color, gold: Color, modifier: Modifier) {
    Canvas(modifier.size(size.dp)) {
        val box = this.size.width
        if (mark.quill) {
            // viewBox 0 0 52 56, filled; the ink line under the quill is gold.
            val k = box / 52f
            translate(0f, (box - 56f * k) / 2f) {
                scale(k, k, Offset.Zero) {
                    drawPath(Paths.get(mark.paths[0]), accent)
                    drawPath(Paths.get(mark.paths[1]), gold)
                }
            }
            return@Canvas
        }
        val k = box / 24f
        scale(if (mark.flip) -1f else 1f, 1f) {
            scale(k, k, Offset.Zero) {
                val stroke = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                mark.paths.forEachIndexed { index, data ->
                    val first = mark.goldFirst && index == 0
                    if (first) drawPath(Paths.get(data), gold.copy(alpha = gold.alpha * .28f))
                    drawPath(Paths.get(data), if (first) gold else accent, style = stroke)
                }
            }
        }
    }
}
