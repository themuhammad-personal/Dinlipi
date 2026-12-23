package com.themuhammad.dinlipi.ui.theme

import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import com.themuhammad.dinlipi.core.Tokens
import com.themuhammad.dinlipi.generated.FontBox
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

val LocalTokens = compositionLocalOf<Tokens> { error("Tokens are not provided") }

fun Tokens.color(name: String): Color = Color(argb(name))

/** `color-mix(in srgb, a (1-p), b p)`. Compose's own lerp works in Oklab and would not match. */
fun mixSrgb(a: Color, b: Color, p: Float): Color = Color(
    red = a.red + (b.red - a.red) * p, green = a.green + (b.green - a.green) * p,
    blue = a.blue + (b.blue - a.blue) * p, alpha = a.alpha + (b.alpha - a.alpha) * p,
)

/** CSS `linear-gradient(<angle>, stops)` over the box it paints. */
class CssLinearGradient(private val degrees: Float, private val stops: List<Pair<Float, Color>>) : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val radians = Math.toRadians(degrees.toDouble())
        val dx = sin(radians).toFloat()
        val dy = -cos(radians).toFloat()
        val half = (abs(size.width * dx) + abs(size.height * dy)) / 2
        val cx = size.width / 2
        val cy = size.height / 2
        return LinearGradientShader(
            Offset(cx - dx * half, cy - dy * half), Offset(cx + dx * half, cy + dy * half),
            stops.map { it.second }, stops.map { it.first },
        )
    }
}

/** CSS `radial-gradient(ellipse rx ry at cx cy, stops)`, all in pixels of this scope. */
fun DrawScope.radialEllipse(cx: Float, cy: Float, rx: Float, ry: Float, stops: List<Pair<Float, Color>>, alpha: Float = 1f) {
    if (rx <= 0f || ry <= 0f || alpha <= 0f) return
    val width = size.width
    val height = size.height
    val brush = Brush.radialGradient(*stops.toTypedArray(), center = Offset.Zero, radius = 1f)
    withTransform({
        translate(cx, cy)
        scale(rx, ry, Offset.Zero)
    }) {
        drawRect(brush, topLeft = Offset(-cx / rx, -cy / ry), size = Size(width / rx, height / ry), alpha = alpha)
    }
}

/**
 * `#app, #app .mast …` in src/index.css: paper colour, the fibre texture blended with
 * soft-light at 265px, a veil of paper at (100% - 24% * grain), then the two window lights.
 */
fun Modifier.paper(tokens: Tokens): Modifier = composed {
    val context = LocalContext.current
    val paint = remember {
        val bitmap = context.assets.open("materials/fibre.webp").use { BitmapFactory.decodeStream(it) }
        Paint().apply {
            shader = BitmapShader(bitmap, android.graphics.Shader.TileMode.REPEAT, android.graphics.Shader.TileMode.REPEAT)
            blendMode = android.graphics.BlendMode.SOFT_LIGHT
            isFilterBitmap = true
        } to bitmap.width
    }
    val matrix = remember { Matrix() }
    drawBehind {
        val paper = tokens.color("paper")
        val grain = tokens.float("grain")
        drawRect(paper)
        val k = 265.dp.toPx() / paint.second
        matrix.setScale(k, k)
        paint.first.shader.setLocalMatrix(matrix)
        drawIntoCanvas { it.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paint.first) }
        drawRect(paper, alpha = 1f - .24f * grain)
        val warm = Color(255, 202, 135).copy(alpha = .047f * grain * tokens.float("daylight"))
        radialEllipse(size.width * tokens.float("sunward") / 100f, size.height * .23f, size.width * .76f, size.height * .63f, listOf(0f to warm, 1f to warm.copy(alpha = 0f)))
        val cool = Color(108, 173, 236).copy(alpha = .112f * grain * tokens.float("nightlight"))
        radialEllipse(size.width * .59f, size.height * .16f, size.width * .86f, size.height * .82f, listOf(0f to cool, 1f to cool.copy(alpha = 0f)))
    }
}

object Paths {
    private val cache = HashMap<String, Path>()
    // The androidx.core parser: after "Z" it returns to the start of the closed shape, as SVG does.
    fun get(data: String): Path = cache.getOrPut(data) { (androidx.core.graphics.PathParser.createPathFromPathData(data) ?: android.graphics.Path()).asComposePath() }
    fun circle(cx: Float, cy: Float, r: Float): String = "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0Z"
}

/** A 24x24 line icon: the `wt()` icons of engine.js and the lucide-react icons of App.tsx. */
@Composable
fun StrokeIcon(paths: List<String>, size: Dp, strokeWidth: Float, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val k = this.size.minDimension / 24f
        scale(k, k, Offset.Zero) {
            for (path in paths) drawPath(Paths.get(path), color, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** Android's shadow radius for a CSS text-shadow blur (sigma = blur / 2). */
fun cssBlur(blurPx: Float): Float = ((blurPx / 2f - .5f) / .57735f).coerceAtLeast(.01f)

/** `<html lang>`: shaping language of all text ("bn" or "en"). */
val LocalLanguage = compositionLocalOf { "bn" }

/**
 * Text measured the CSS way: sizes in CSS px (dp, never scaled by the system font size)
 * and a CSS line box. Compose does not shrink a line below the font's own height, so the
 * box is built here as a browser builds it: [strut] is the first available font of the
 * CSS font-family list (the first one whose unicode-range holds U+0020), [glyphs] the
 * font that actually draws the text; each is centred in line-height around the shared
 * baseline and the box is their union. [halo] is `text-shadow: 0 0 2px c, 0 0 5px c`.
 */
@Composable
fun CssText(
    text: String,
    size: Float,
    lineHeight: Float,
    family: FontFamily,
    weight: Int,
    strut: FontBox,
    modifier: Modifier = Modifier,
    glyphs: FontBox = strut,
    color: Color = Color.Unspecified,
    brush: Brush? = null,
    letterSpacing: Float = 0f,
    features: String? = null,
    halo: Color? = null,
    wrap: Boolean = false,
    synthesis: FontSynthesis = FontSynthesis.All,
    layer: Int = 0,
) {
    val density = LocalDensity.current
    val language = LocalLanguage.current
    val base = remember(size, lineHeight, family, weight, color, brush, letterSpacing, features, synthesis, density, language, wrap) {
        val fontSize = with(density) { size.dp.toSp() }
        val style = TextStyle(
            color = color, fontSize = fontSize, fontFamily = family, fontWeight = FontWeight(weight),
            letterSpacing = letterSpacing.em, fontFeatureSettings = features, localeList = LocaleList(language),
            lineHeight = if (wrap) fontSize * lineHeight else TextUnit.Unspecified,
            lineHeightStyle = if (wrap) LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None) else null,
            platformStyle = PlatformTextStyle(includeFontPadding = false), fontSynthesis = synthesis,
        )
        if (brush != null) style.copy(brush = brush) else style
    }
    val lines = if (wrap) Int.MAX_VALUE else 1
    val glow = halo?.copy(alpha = .996f)
    val wide = with(density) { cssBlur(5.dp.toPx()) }
    val near = with(density) { cssBlur(2.dp.toPx()) }
    val content: @Composable () -> Unit = {
        // layer 0: halo and ink; 1: halo only; 2: ink only (see CssSpacedText).
        if (glow == null || layer == 2) BasicText(text, Modifier, base, softWrap = wrap, overflow = TextOverflow.Visible, maxLines = lines)
        else {
            BasicText(text, Modifier, base.copy(color = Color.Transparent, shadow = Shadow(glow, Offset.Zero, wide)), softWrap = wrap, overflow = TextOverflow.Visible, maxLines = lines)
            BasicText(text, Modifier, base.copy(color = if (layer == 1) Color.Transparent else color, shadow = Shadow(glow, Offset.Zero, near)), softWrap = wrap, overflow = TextOverflow.Visible, maxLines = lines)
        }
    }
    if (wrap) {
        Box(modifier) { content() }
        return
    }
    // Blink (FontHeight / CalculateLeadingSpace): ascent and descent are rounded per font,
    // and the half-leading above the baseline is floored; the rest goes below.
    fun extent(font: FontBox): Pair<Float, Float> {
        val ascent = Math.round(font.ascent * size).toFloat()
        val descent = Math.round(font.descent * size).toFloat()
        val top = floor((lineHeight * size - (ascent + descent)) / 2f)
        return (ascent + top) to (lineHeight * size - ascent - top)
    }
    val a = extent(strut)
    val b = extent(glyphs)
    val above = with(density) { max(a.first, b.first).dp.toPx() }
    val below = with(density) { max(a.second, b.second).dp.toPx() }
    Layout(content, modifier) { measurables, _ ->
        val placeables = measurables.map { it.measure(Constraints()) }
        val first = placeables[0]
        val baseline = first[FirstBaseline].let { if (it == AlignmentLine.Unspecified) first.height else it }
        val y = Math.round(above - baseline)
        layout(first.width, Math.round(above + below)) { placeables.forEach { it.place(0, y) } }
    }
}

/**
 * CSS `letter-spacing` for Bengali. Android (minikin) never letter-spaces connected
 * scripts, Bengali digits included, while browsers do. Each character gets its own box
 * and the spacing goes between them; like CSS, all halos are painted under all glyphs.
 * The spacing CSS adds after the last character is left to the caller.
 */
@Composable
fun CssSpacedText(
    text: String,
    size: Float,
    lineHeight: Float,
    family: FontFamily,
    weight: Int,
    strut: FontBox,
    letterSpacing: Float,
    modifier: Modifier = Modifier,
    glyphs: FontBox = strut,
    color: Color = Color.Unspecified,
    features: String? = null,
    halo: Color? = null,
) {
    val spacing = Arrangement.spacedBy((size * letterSpacing).dp)
    Box(modifier) {
        for (layer in if (halo == null) listOf(2) else listOf(1, 2)) {
            Row(horizontalArrangement = spacing) {
                for (character in text) {
                    CssText(character.toString(), size, lineHeight, family, weight, strut, glyphs = glyphs, color = color, features = features, halo = halo, layer = layer)
                }
            }
        }
    }
}
