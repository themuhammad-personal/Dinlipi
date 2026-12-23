package com.themuhammad.dinlipi.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.themuhammad.dinlipi.app.Diary
import com.themuhammad.dinlipi.data.Book
import com.themuhammad.dinlipi.generated.Generated
import com.themuhammad.dinlipi.ui.kit.*
import com.themuhammad.dinlipi.ui.theme.CssLinearGradient
import com.themuhammad.dinlipi.ui.theme.LocalTokens
import com.themuhammad.dinlipi.ui.theme.Paths
import com.themuhammad.dinlipi.ui.theme.mixSrgb
import kotlin.math.roundToInt

// `.volume` of books.css, drawn layer by layer: page block, ribbon, lid with leather, spine,
// stitches, emblem, titles and clasp.

private class Cover(base: Long, dark: Long, glow: Long, ribbon: Long) {
    val base = Color(0xFF000000 or base); val dark = Color(0xFF000000 or dark); val glow = Color(0xFF000000 or glow); val ribbon = Color(0xFF000000 or ribbon)
}
private val covers = mapOf(
    "brown" to Cover(0x803d1e, 0x421d0e, 0xaa6035, 0x902c20), "black" to Cover(0x282422, 0x110e0d, 0x463f39, 0x8c662e),
    "burgundy" to Cover(0x72273a, 0x42131e, 0x943c49, 0xc28f4c), "green" to Cover(0x1d4c3e, 0x0a271f, 0x397063, 0xb98232),
    "navy" to Cover(0x233f5f, 0x111e30, 0x3b587d, 0x973a31), "linen" to Cover(0x6c7a84, 0x38444d, 0x919fa8, 0x733026),
    "kraft" to Cover(0x9b754b, 0x5c4022, 0xba956b, 0x4d3018), "galaxy" to Cover(0x1f2438, 0x0c0f1b, 0x363e5c, 0x8a4256),
    "white" to Cover(0xe6dfd2, 0xa69d8d, 0xf2ede3, 0x73572f), "floral" to Cover(0x5c2b3c, 0x2c101b, 0x82475a, 0xa87f35),
    "map" to Cover(0xa98c58, 0x5c4420, 0xc7ac7a, 0x73281d), "foil" to Cover(0x1b3131, 0x0a1616, 0x325452, 0x946c24),
    "alpona" to Cover(0xdfd3bc, 0x937f5e, 0xede4d1, 0x7d2922), "islamic" to Cover(0x1c453c, 0x09211c, 0x326b5e, 0x9e752e),
    "watercolor" to Cover(0x3a6178, 0x162e40, 0x668da3, 0x8f414f), "marble" to Cover(0xc5c1ba, 0x6e6a64, 0xdedbd4, 0x323c4a),
)
private val pale = setOf("kraft", "white", "map", "alpona", "marble")
/** The palette of the notebook form (`d` in engine.js). */
val coverSwatches = mapOf(
    "brown" to 0xFF6E351B, "black" to 0xFF24201E, "burgundy" to 0xFF5E212D, "green" to 0xFF1F4235, "navy" to 0xFF21344A, "linen" to 0xFF6C7A84, "kraft" to 0xFF9B754B, "galaxy" to 0xFF1F2438,
    "white" to 0xFFE6DFD2, "floral" to 0xFF5C2B3C, "map" to 0xFFA98C58, "foil" to 0xFF1B3131, "alpona" to 0xFFDFD3BC, "islamic" to 0xFF1C453C, "watercolor" to 0xFF3A6178, "marble" to 0xFFC5C1BA,
)

/** `--pat`: the printed patterns, one tile each. */
private class Shape(val path: String, val color: Long, val alpha: Float, val width: Float, val dash: FloatArray? = null)
private val patterns: Map<String, Pair<Float, List<Shape>>> = mapOf(
    "linen" to (6f to listOf(Shape("M0 3h6M3 0v6", 0xffffff, .14f, .7f))),
    "kraft" to (40f to listOf(Shape(Paths.circle(7f, 9f, .8f), 0x58391a, .28f, 0f), Shape(Paths.circle(27f, 22f, .7f), 0x58391a, .26f, 0f), Shape(Paths.circle(15f, 33f, .9f), 0x58391a, .22f, 0f))),
    "galaxy" to (60f to listOf(Shape(Paths.circle(8f, 12f, .9f), 0xffffff, .65f, 0f), Shape(Paths.circle(41f, 7f, .6f), 0xffffff, .55f, 0f), Shape(Paths.circle(30f, 33f, 1f), 0xe8d7a8, .75f, 0f), Shape(Paths.circle(52f, 48f, .7f), 0xffffff, .5f, 0f), Shape(Paths.circle(14f, 50f, .55f), 0xffffff, .45f, 0f))),
    "floral" to (44f to listOf(Shape(Paths.circle(22f, 22f, 3f), 0xffffff, .15f, 1f), Shape("M22 19q-4-8 0-12 4 4 0 12ZM25 22q8-4 12 0-4 4-12 0ZM22 25q4 8 0 12-4-4 0-12ZM19 22q-8 4-12 0 4-4 12 0Z", 0xffffff, .15f, 1f))),
    "map" to (80f to listOf(Shape("M0 30q20-14 40 0t40-6M0 52q22 10 44-2t36 8", 0x5d4420, .28f, .8f), Shape(Paths.circle(58f, 20f, 4f), 0x5d4420, .28f, .8f, floatArrayOf(2f, 2f)))),
    "foil" to (40f to listOf(Shape("M20 2 38 20 20 38 2 20Z", 0xc9a65d, .28f, .9f), Shape("M20 11 29 20 20 29 11 20Z", 0xc9a65d, .28f, .9f))),
    "alpona" to (52f to listOf(Shape(Paths.circle(26f, 26f, 4f), 0x8c3428, .28f, 1.1f), Shape("M26 22q-7-8 0-15 7 7 0 15ZM30 26q8-7 15 0-7 7-15 0ZM26 30q7 8 0 15-7-7 0-15ZM22 26q-8 7-15 0 7-7 15 0Z", 0x8c3428, .28f, 1.1f), Shape(Paths.circle(26f, 26f, 19f), 0x8c3428, .28f, 1.1f, floatArrayOf(1f, 4f)))),
    "islamic" to (48f to listOf(Shape("M24 3 33 15 45 24 33 33 24 45 15 33 3 24 15 15Z", 0xc9ae6b, .28f, .9f), Shape("M24 3V45M3 24H45", 0xc9ae6b, .2f, .9f), Shape(Paths.circle(24f, 24f, 5f), 0xc9ae6b, .28f, .9f))),
    "marble" to (90f to listOf(Shape("M0 20q25-18 45 0t45-6M10 70q30-30 50-8t30-14M40 0q-8 30 14 50t-4 40", 0x4b4742, .24f, .8f))),
)

private const val FLOURISH = "M0 7 31 6.4v1.2ZM90 7 59 6.4v1.2ZM45 1Q40 6 45 11Q50 6 45 1M35 4Q40 4 43 10Q38 10 35 4M55 4Q50 4 47 10Q52 10 55 4"

/** `mark()`: the emblem as a mask filled with [brush]. */
@Composable
fun Emblem(icon: String, brush: Brush, modifier: Modifier) {
    val name = icon.removePrefix("i:")
    val mark = Generated.MARKS.firstOrNull { it.id == (Generated.MARK_ALIASES[name] ?: name) }
    val image = rememberAsset("emblems/${mark?.id ?: "quill"}.webp")
    Canvas(modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)) {
        if (image == null) return@Canvas
        val side = size.minDimension
        translate((size.width - side) / 2, (size.height - side) / 2) {
            drawImage(image, dstSize = IntSize(side.roundToInt(), side.roundToInt()), filterQuality = FilterQuality.Medium)
            drawRect(brush, size = Size(side, side), blendMode = BlendMode.SrcIn)
        }
    }
}
fun isMark(icon: String): Boolean { val name = icon.removePrefix("i:"); return Generated.MARKS.any { it.id == (Generated.MARK_ALIASES[name] ?: name) } }

/** A notebook of [width] CSS px. [height] defaults to the shelf's aspect ratio. */
@Composable
fun Volume(app: Diary, book: Book, label: String, locked: Boolean, width: Float, height: Float = width / .818f, opening: Boolean = false, modifier: Modifier = Modifier) {
    val t = LocalTokens.current
    val cover = covers[book.cover] ?: covers.getValue("brown")
    val light = book.cover in pale
    val foil = if (light) Color(0xFF301C0D) else Color(0xFFF9DDA3)
    val bright = if (light) Color(0xFF66421F) else Color(0xFFFFF0C6)
    val deep = if (light) Color(0xFF301A0E) else Color(0xFFCA944D)
    val seam = if (light) Color(0xFF68401B) else Color(0xFFEBC78A)
    val ink = if (light) Color(0xFF372312) else bright
    val leather = rememberAsset("materials/leather.webp")
    val turn by animateFloatAsState(if (opening) 1f else 0f, tween(300, easing = CubicBezierEasing(.5f, .05f, .22f, .97f)), label = "open")
    val simple = app.prefs.binding == "simple"
    val long = book.name.length > 13
    val sun = t.float("sunward") / 100f
    Box(modifier.size(width.dp, height.dp).graphicsLayer { translationX = size.width * .07f * turn; val s = 1 + .045f * turn; scaleX = s; scaleY = s }) {
        Canvas(Modifier.fillMaxSize()) {
            val shadow = androidx.compose.ui.graphics.Paint()
            shadow.asFrameworkPaint().apply { color = 0xFF2A140A.toInt(); setShadowLayer(9.dp.toPx(), t.float("shadow-offset").dp.toPx() / 2, 6.dp.toPx(), if (t.dark) 0xB0000000.toInt() else 0x66210E04) }
            drawIntoCanvas { it.drawRoundRect(3.dp.toPx(), 2.dp.toPx(), size.width - 2.dp.toPx(), size.height, 11.dp.toPx(), 11.dp.toPx(), shadow) }
            // .ribbon, below the page block
            val rw = size.width * .088f
            val rx = size.width * .85f - rw
            val ry = size.height + 12.dp.toPx()
            val ribbon = Path().apply { moveTo(rx, size.height - 14.dp.toPx()); lineTo(rx + rw, size.height - 14.dp.toPx()); lineTo(rx + rw, ry); lineTo(rx + rw / 2, ry - 6.dp.toPx()); lineTo(rx, ry); close() }
            drawPath(ribbon, cover.ribbon)
            drawPath(ribbon, Brush.verticalGradient(listOf(Color(0xCC130601), Color.Transparent), size.height - 4.dp.toPx(), size.height + 7.dp.toPx()))
            // .pageblock
            val paper = if (t.dark) Color(0xFFE1C297) else Color(0xFFF5E2B8)
            val block = Path().apply { addRoundRect(RoundRect(Rect(6.dp.toPx(), 3.dp.toPx(), size.width - 2.dp.toPx(), size.height - 2.dp.toPx()), CornerRadius(3.dp.toPx()), CornerRadius(11.dp.toPx()), CornerRadius(10.dp.toPx()), CornerRadius(3.dp.toPx()))) }
            drawPath(block, paper)
            clipPath(block) {
                var y = size.height - 2.dp.toPx()
                while (y > size.height - 9.dp.toPx()) { drawRect(Color(0xFFC2A478), Offset(0f, y), Size(size.width, .8.dp.toPx())); y -= 2.1.dp.toPx() }
                drawRect(Brush.horizontalGradient(0f to Color(0x993A180A), .12f to Color(0x11452611), .35f to Color.Transparent, .89f to Color(0x11774222), 1f to Color(0xBB2E180D)))
            }
        }
        // .lid
        Box(
            Modifier.fillMaxSize().padding(end = 2.dp, bottom = 7.dp).graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
                rotationY = -127f * turn
                transformOrigin = TransformOrigin(.02f, .5f)
                cameraDistance = 14f * density
            },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val shape = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(6.dp.toPx()), CornerRadius(11.dp.toPx()), CornerRadius(10.dp.toPx()), CornerRadius(5.dp.toPx()))) }
                clipPath(shape) {
                    drawRect(CssLinearGradient(109f, listOf(0f to cover.base, .4f to cover.base, 1f to mixSrgb(cover.base, cover.dark, .47f))))
                    if (book.cover == "watercolor") {
                        drawRect(Brush.radialGradient(listOf(Color(0x29FFFFFF), Color.Transparent), Offset(size.width * .24f, size.height * .22f), size.width * .6f))
                        drawRect(Brush.radialGradient(listOf(Color(0x4710202E), Color.Transparent), Offset(size.width * .76f, size.height * .78f), size.width * .65f))
                    }
                    pattern(book.cover)
                    drawRect(Brush.radialGradient(listOf(Color(0x24FFCE83), Color(0x00FFCE83)), Offset(size.width * sun, 0f), size.height * .8f))
                    if (leather != null) drawImage(leather, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), alpha = if (light || book.cover == "linen") .4f else .9f, blendMode = if (light || book.cover == "linen") BlendMode.Multiply else BlendMode.Overlay)
                    drawRect(Brush.horizontalGradient(0f to Color(0x66280E03), .02f to Color(0x00280E03), .04f to Color(0x29FFF4CE), .07f to Color(0x2E140501), .0935f to Color(0x631E0C03), .103f to Color(0x24FFE9B7), .15f to Color(0x00FFE9B7)))
                    if (!simple) for ((from, to) in listOf(.08f to .085f, .1f to .108f, .892f to .9f, .915f to .92f)) drawRect(foil.copy(alpha = .72f), Offset(size.width * .009f, size.height * from), Size(size.width * .08f, size.height * (to - from)))
                    drawRect(Brush.verticalGradient(0f to Color(0x0B110400), .09f to Color.Transparent, .84f to Color.Transparent, 1f to Color(0x36180500)))
                }
                drawPath(shape, Color(0x42301202), style = Stroke(3.dp.toPx()))
                drawPath(shape, Color(0x40FFE5B1), style = Stroke(1.dp.toPx()))
                if (!simple) {
                    val x = size.width * .125f
                    val y = 5.dp.toPx()
                    drawRoundRect(seam, Offset(x, y), Size(size.width - x - 6.dp.toPx(), size.height - y - 6.dp.toPx()), CornerRadius(6.dp.toPx()), Stroke(.95.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.6.dp.toPx(), 3.1.dp.toPx()))), alpha = .73f)
                }
            }
            Column(Modifier.fillMaxSize().padding(start = (width * .14f).dp, end = (width * .1f).dp, top = (height * .055f).dp, bottom = (height * .04f).dp), Arrangement.Center, Alignment.CenterHorizontally) {
                val side = height * if (long) .235f else .3f
                if (isMark(book.icon)) Emblem(book.icon, CssLinearGradient(122f, listOf(0f to deep, .24f to foil, .4f to bright, .6f to deep, .8f to foil, 1f to bright)), Modifier.size(side.dp))
                else if (book.icon.startsWith("i:")) Icon(book.icon.drop(2), side * .8f, foil)
                else T(book.icon, width * .22f, line = 1.2f, lines = 1)
                Spacer(Modifier.height((width * .055f).dp))
                val en = app.en
                T(
                    book.name, if (long) (width * .092f).coerceIn(13.5f, 21f) else if (en) (width * .104f).coerceIn(14f, 24f) else (width * .1065f).coerceIn(13.5f, 24f),
                    Modifier.fillMaxWidth(if (app.prefs.binding == "stitched") .9f else 1f), weight = 600, color = ink, face = Face.HEAD, line = if (long) 1.35f else 1.5f, lines = if (long) 2 else 1, align = TextAlign.Center,
                )
                if (locked) Icon("lock", 17f, foil, Modifier.padding(top = 3.dp)) else T(label, (width * .079f).coerceIn(12f, 16f), Modifier.padding(top = 2.dp), color = if (light) ink else foil, line = 1.4f, lines = 1)
                if (!simple) Canvas(Modifier.padding(top = (width * .06f).dp).size((width * .45f).dp, 11.dp)) {
                    val k = minOf(size.width / 90f, size.height / 14f)
                    translate((size.width - 90 * k) / 2, (size.height - 14 * k) / 2) { scale(k, k, Offset.Zero) {
                        drawPath(Paths.get(FLOURISH), foil, alpha = .92f)
                        drawPath(Paths.get("M32 7Q36 13 45 12T58 7"), foil, alpha = .92f, style = Stroke(.85f))
                    } }
                }
            }
        }
        // .clasp
        if (app.prefs.binding == "stitched") Canvas(Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (height * .47f).dp).size((width * .165f).dp, (height * .145f).dp).graphicsLayer { alpha = (1 - turn * 2.4f).coerceIn(0f, 1f) }) {
            val w = size.width
            val h = size.height
            val tab = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(w * .42f, h * .42f), CornerRadius(w * .13f), CornerRadius(w * .12f), CornerRadius(w * .42f, h * .42f))) }
            val shadow = androidx.compose.ui.graphics.Paint().apply { asFrameworkPaint().apply { color = cover.dark.toArgb(); setShadowLayer(3.dp.toPx(), -1.5.dp.toPx(), 2.dp.toPx(), 0x89090202.toInt()) } }
            drawIntoCanvas { it.drawPath(tab, shadow) }
            drawPath(tab, Brush.verticalGradient(listOf(cover.glow, mixSrgb(cover.base, Color(0xFF180C04), .06f), mixSrgb(cover.base, cover.dark, .5f))))
            drawPath(tab, Color(0x38FFE2A7), style = Stroke(.8.dp.toPx()))
            drawPath(tab, seam.copy(alpha = .35f), style = Stroke(.8.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 2.dp.toPx()))))
            val c = Offset(w * .49f, h * .5f)
            val r = w * .265f
            drawCircle(Color(0x9918090A), r * 1.12f, c + Offset(0f, 1.2.dp.toPx()))
            drawCircle(Brush.sweepGradient(listOf(Color(0xFF523213), Color(0xFFEBB75B), Color(0xFF98611D), Color(0xFFFFE596), Color(0xFF6B421B), Color(0xFFC49553), Color(0xFFFFDF8A), Color(0xFF674311), Color(0xFF523213)), c), r, c)
            drawCircle(Brush.radialGradient(0f to Color(0xFFFFF5CA), .23f to Color(0xFFEEC478), .47f to Color(0xFFBD8233), .77f to Color(0xFF81511E), 1f to Color(0xFFE9BC70), center = c - Offset(r * .3f, r * .4f), radius = r * 1.35f), r * .8f, c)
        }
    }
}

private fun DrawScope.pattern(cover: String) {
    val (tile, shapes) = patterns[cover] ?: return
    val k = density
    val step = tile * k
    var y = 0f
    while (y < size.height) {
        var x = 0f
        while (x < size.width) {
            translate(x, y) { scale(k, k, Offset.Zero) {
                for (s in shapes) {
                    val color = Color(0xFF000000 or s.color)
                    if (s.width == 0f) drawPath(Paths.get(s.path), color, alpha = s.alpha) else drawPath(Paths.get(s.path), color, alpha = s.alpha, style = Stroke(s.width, cap = StrokeCap.Round, pathEffect = s.dash?.let { PathEffect.dashPathEffect(it) }))
                }
            } }
            x += step
        }
        y += step
    }
}
