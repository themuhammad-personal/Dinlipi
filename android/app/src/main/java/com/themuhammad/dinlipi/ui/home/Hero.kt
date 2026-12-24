package com.themuhammad.dinlipi.ui.home

import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.themuhammad.dinlipi.core.Clock
import com.themuhammad.dinlipi.core.ClockPrefs
import com.themuhammad.dinlipi.core.Moment
import com.themuhammad.dinlipi.generated.FontBox
import com.themuhammad.dinlipi.generated.FontMetrics
import com.themuhammad.dinlipi.ui.Pictures
import com.themuhammad.dinlipi.ui.theme.CssLinearGradient
import com.themuhammad.dinlipi.ui.theme.CssSpacedText
import com.themuhammad.dinlipi.ui.theme.CssText
import com.themuhammad.dinlipi.ui.theme.LocalFonts
import com.themuhammad.dinlipi.ui.theme.LocalTokens
import com.themuhammad.dinlipi.ui.theme.Paths
import com.themuhammad.dinlipi.ui.theme.color
import com.themuhammad.dinlipi.ui.theme.mixSrgb
import com.themuhammad.dinlipi.ui.theme.radialEllipse
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// App.tsx `FrontPage` and `.hero`, `.clock-panel`, `.time-display`, `.dates` in src/scene/clock.css.

private const val SPRIG_LINES = "M2 26.5c31-2 60 0 94-19M20 25q16-1 25-5M39 24Q56 22 67 26M55 21Q63 18 72 9"
private const val SPRIG_LEAVES = "M26 25C34 16 40 14 51 14q-7 9-25 11Zm13-.6C52 24 54 29 61 33q-13 1-22-8.6Zm13-3C61 9 65 8 73 6q-4 10-21 15.4Zm8.7 1.4C73 19.2 79 24 87 24q-15 7-26.3-1.2Zm12-6.8C79 14 91 15 95 17q-10 6-22.3-1Zm10-3.2C87 4 94 4 103 2c-4 6.7-11.5 9.3-20.3 10.8Z"

@Composable
private fun Sprig(width: Float, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(width.dp, (width * 38f / 110f).dp)) {
        val k = size.width / 110f
        scale(k, k, Offset.Zero) {
            drawPath(Paths.get(SPRIG_LINES), color, alpha = .92f, style = Stroke(1.5f, cap = StrokeCap.Round))
            drawPath(Paths.get(SPRIG_LEAVES), color, alpha = .92f)
            drawCircle(color, 1.7f, Offset(56f, 10f), alpha = .92f)
            drawCircle(color, 1.35f, Offset(98.5f, 24f), alpha = .92f)
        }
    }
}

@Composable
private fun rememberPicture(path: String): ImageBitmap? {
    val context = LocalContext.current
    val state = produceState(Pictures.cached(path)?.asImageBitmap(), path) {
        if (value == null) value = withContext(Dispatchers.IO) { Pictures.asset(context, path)?.asImageBitmap() }
    }
    return state.value
}

/**
 * The home page's painting and clock. [slide] is the framing (`data-slide`, 0 to 2); a
 * horizontal swipe changes it through [onSlide]. Touching the water sends a ripple.
 */
@Composable
fun Hero(
    moment: Moment,
    prefs: ClockPrefs,
    width: Float,
    viewportHeight: Float,
    slide: Int = 0,
    onSlide: (Int) -> Unit = {},
) {
    val t = LocalTokens.current
    val fonts = LocalFonts.current
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val en = prefs.lang == "en"
    val narrow = width <= 620f
    val shortLandscape = viewportHeight <= 529f && width > viewportHeight
    val midHeight = width >= 1041f && viewportHeight in 530f..752f

    val height: Float
    val time: Float
    when {
        shortLandscape -> { height = (viewportHeight * .53f).coerceIn(194f, 258f); time = min(width * .1f, viewportHeight * .145f) }
        midHeight -> { height = max(222f, viewportHeight * .88f - 394f); time = (viewportHeight * .106f).coerceIn(61f, 81f) }
        width <= 374f -> { height = width * .555f; time = width * .1215f }
        width <= 482f -> { height = (width * .54f).coerceIn(186f, 240f); time = width * .1215f }
        narrow -> { height = (width * .5f).coerceIn(200f, 255f); time = width * .115f }
        width <= 830f -> { height = (width * .39f).coerceIn(248f, 310f); time = min(width * .113f, 86f) }
        else -> { height = (viewportHeight * .363f).coerceIn(272f, 365f); time = min(width * .106f, (viewportHeight * .106f).coerceIn(82f, 112f)) }
    }
    val greetingSize = when {
        shortLandscape -> 21f
        midHeight -> 26f
        width <= 482f -> width * .0495f
        narrow -> (width * .046f).coerceIn(18f, 23f)
        width <= 830f -> (width * .032f).coerceIn(21f, 27f)
        else -> (width * .027f).coerceIn(24f, 30f)
    }
    val dateSize = when {
        shortLandscape -> 16f
        midHeight -> 20f
        width <= 482f -> (width * .037f).coerceIn(12f, 16f)
        narrow -> (width * .0355f).coerceIn(13f, 17f)
        else -> (width * .02f).coerceIn(18f, 22f)
    }
    val dateLine = if (narrow) 1.35f else 1.38f
    val skyPaper = t.color("sky-paper")
    val skyInk = t.color("sky-ink")
    val skyAccent = t.color("sky-accent")
    val paperColor = t.color("paper")
    val gain = t.float("sky-gain")
    val motion = prefs.motion && !prefs.reduce

    val date = moment.date
    val h = date.hours
    fun num(value: Int) = if (prefs.bengali) Clock.numbers(Clock.pad(value)) else Clock.pad(value)
    val hour = num(if (prefs.twentyFour) h else if (h % 12 == 0) 12 else h % 12)
    val minute = num(date.minutes)
    val second = num(date.seconds)
    val period = if (h < 12) "AM" else "PM"
    val label = "$hour:$minute${if (prefs.seconds) ":$second" else ""}${if (prefs.twentyFour) "" else " $period"}"
    val hello = Clock.greeting(h, en)
    val uiStrut = if (en) FontMetrics.FIGTREE_VARIABLE else FontMetrics.HIND_SILIGURI_4

    val riverController = remember { RiverController() }
    val brushEdge = rememberPicture("scene/hero-edge.webp")
    val fibre = remember {
        Pictures.asset(context, "materials/fibre.webp")?.let { bmp ->
            val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                shader = BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
                blendMode = android.graphics.BlendMode.SOFT_LIGHT
            }
            paint to bmp.width
        }
    }
    val fibreMatrix = remember { Matrix() }

    val latestSlide by rememberUpdatedState(slide)
    val latestOnSlide by rememberUpdatedState(onSlide)
    val latestWidth by rememberUpdatedState(width)
    val latestHeight by rememberUpdatedState(height)

    Box(
        Modifier
            .fillMaxWidth()
            .height(height.dp)
            .clipToBounds()
            .background(CssLinearGradient(159f, listOf(0f to skyPaper, 1f to mixSrgb(skyPaper, Color(0xFFAF8B73), .5f))))
            .pointerInput(Unit) {
                val swipe = 42.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    riverController.touch(down.position.x / density, down.position.y / density, latestWidth, latestHeight)
                    var swiped = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val dx = change.position.x - down.position.x
                        val dy = change.position.y - down.position.y
                        if (!swiped && abs(dx) >= swipe && abs(dx) > abs(dy) * 1.2f) {
                            swiped = true
                            change.consume()
                            latestOnSlide((latestSlide + (if (dx < 0f) 1 else -1) + 3) % 3)
                        }
                    }
                }
            }
            .testTag("hero"),
        contentAlignment = Alignment.CenterStart,
    ) {
        // .landscape: the live river
        RiverCanvas(
            light = moment.light,
            motion = motion,
            reduce = prefs.reduce,
            en = en,
            slide = slide,
            cssWidth = latestWidth,
            cssHeight = latestHeight,
            controller = riverController,
            modifier = Modifier.fillMaxSize(),
        )

        // .sky-wash, under the clock; .hero::after (paper fibre) and .hero::before (brushed edge)
        Canvas(Modifier.fillMaxSize()) {
            val washWidth = min(size.width * .44f, (4.2f * time).dp.toPx() + size.width * .04f)
            val left = -size.width * .04f
            radialEllipse(
                left + washWidth * .08f, size.height * .51f, washWidth * .92f, size.height * .85f,
                listOf(0f to skyPaper, .42f to skyPaper.copy(alpha = .73f), 1f to skyPaper.copy(alpha = 0f)),
                alpha = .5f + .22f * gain,
            )
            fibre?.let { (paint, side) ->
                val k = 300.dp.toPx() / side
                fibreMatrix.setScale(k, k)
                paint.shader?.setLocalMatrix(fibreMatrix)
                drawIntoCanvas { it.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paint.apply { alpha = 11 }) }
            }
            brushEdge?.let { edge ->
                val edgeH = (min(max(17f, width * .031f), 34f)).dp.toPx().roundToInt().coerceAtLeast(1)
                drawImage(
                    image = edge,
                    dstOffset = IntOffset(0, size.height.roundToInt() - edgeH + 1),
                    dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), edgeH),
                    colorFilter = ColorFilter.tint(paperColor, BlendMode.SrcIn),
                    filterQuality = FilterQuality.Medium,
                )
            }
        }

        // .clock-panel
        Column(Modifier.padding(start = (width * if (narrow) .044f else .05f).dp, bottom = 5.dp)) {
            Row(
                Modifier.padding(bottom = (greetingSize * if (narrow) .31f else .2f).dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy((greetingSize * .45f).dp),
            ) {
                CssText(hello, greetingSize, 1.27f, fonts.headline(en), 600, if (en) FontMetrics.CORMORANT_GARAMOND_19 else FontMetrics.TIRO_BANGLA_0, glyphs = if (en) FontMetrics.CORMORANT_GARAMOND_19 else FontMetrics.NOTO_SERIF_BENGALI_17, color = skyAccent, halo = skyPaper)
                Sprig(greetingSize * if (narrow) 2f else 2.3f, skyAccent, Modifier.offset(y = (-greetingSize * .08f).dp))
            }
            Row(
                Modifier.height((time * .94f).dp).offset(x = (-time * .043f).dp).clearAndSetSemantics { contentDescription = label },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier.fillMaxHeight().graphicsLayer { if (prefs.bengali) translationY = (time * .055f).dp.toPx() },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Digits(hour, time, prefs.bengali, en, uiStrut, skyInk, skyPaper)
                    Column(
                        Modifier.padding(start = (time * .122f).dp, end = (time * .105f).dp).offset(y = (time * if (prefs.bengali) -.028f else .01f).dp),
                        verticalArrangement = Arrangement.spacedBy((time * if (prefs.bengali) .17f else .191f).dp),
                    ) {
                        repeat(2) { Box(Modifier.size((time * .071f).dp).background(skyInk, CircleShape)) }
                    }
                    Digits(minute, time, prefs.bengali, en, uiStrut, skyInk, skyPaper)
                }
                if (!prefs.twentyFour || prefs.seconds) {
                    val meridiem = time * if (narrow) .21f else .185f
                    Column(
                        Modifier.height((time * if (narrow) .72f else .655f).dp).padding(start = (time * .17f).dp, top = (time * .01f).dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = if (!prefs.twentyFour && prefs.seconds) Arrangement.SpaceBetween else Arrangement.Bottom,
                    ) {
                        if (!prefs.twentyFour) {
                            CssText(
                                period, meridiem, 1.1f, fonts.time(660, en), 660, FontMetrics.FIGTREE_VARIABLE, color = skyAccent, letterSpacing = .044f, features = "tnum", halo = skyPaper,
                                modifier = if (prefs.seconds) Modifier else Modifier.padding(bottom = (meridiem * .18f).dp),
                            )
                        }
                        if (prefs.seconds) {
                            val size = time * .325f
                            Box(Modifier.width((size * 1.44f).dp).offset(y = if (prefs.bengali) (size * .06f).dp else 0.dp), contentAlignment = Alignment.Center) {
                                if (prefs.bengali) {
                                    CssSpacedText(second, size, .95f, fonts.banglaTime(en), 400, uiStrut, -.02f, glyphs = FontMetrics.TIRO_BANGLA_1, color = skyInk, features = "tnum", halo = skyPaper, modifier = Modifier.offset(x = (size * .01f).dp))
                                } else {
                                    CssText(second, size, .95f, fonts.time(470, en), 470, FontMetrics.FIGTREE_VARIABLE, color = skyInk, letterSpacing = -.02f, features = "tnum", halo = skyPaper)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height((time * if (narrow) .2f else .14f).dp))
            if (en) {
                val size = dateSize * if (narrow) .82f else .91f
                CssText(Clock.writtenDate(date, true), size, 1.4f, fonts.time(520, true), 520, FontMetrics.FIGTREE_VARIABLE, color = skyInk, halo = skyPaper, wrap = narrow, modifier = if (narrow) Modifier.widthIn(max = (width * .45f).dp) else Modifier)
            } else {
                CssText(Clock.writtenDate(date, false), dateSize, dateLine, fonts.at(fonts.uiFace(false), 500, false), 500, FontMetrics.HIND_SILIGURI_4, glyphs = FontMetrics.TIRO_BANGLA_1, color = skyInk, halo = skyPaper)
            }
            if (prefs.hijriDate) {
                val size = dateSize * if (narrow) .86f else .826f
                Spacer(Modifier.height((size * .17f).dp))
                CssText(Clock.hijriDate(date, en, prefs.hijriAdjust), size, dateLine, fonts.ui(en), 400, uiStrut, glyphs = if (en) FontMetrics.FIGTREE_VARIABLE else FontMetrics.TIRO_BANGLA_1, color = t.color("sky-detail"), halo = skyPaper)
            }
        }
    }
}

/** One pair of clock digits (`.big-time > span`). */
@Composable
private fun Digits(text: String, time: Float, bengali: Boolean, en: Boolean, uiStrut: FontBox, color: Color, halo: Color) {
    val fonts = LocalFonts.current
    if (bengali) {
        Box(Modifier.widthIn(min = (time * 1.22f).dp), contentAlignment = Alignment.Center) {
            CssSpacedText(text, time, 1f, fonts.banglaTime(en), 400, uiStrut, -.035f, glyphs = FontMetrics.TIRO_BANGLA_1, color = color, features = "tnum", halo = halo, modifier = Modifier.offset(x = (time * .0175f).dp))
        }
    } else {
        CssText(text, time, 1f, fonts.time(425, en), 425, FontMetrics.FIGTREE_VARIABLE, color = color, letterSpacing = -.047f, features = "tnum", halo = halo)
    }
}
