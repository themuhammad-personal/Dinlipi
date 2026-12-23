package com.themuhammad.dinlipi.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.themuhammad.dinlipi.app.PageArt
import com.themuhammad.dinlipi.core.Tokens
import com.themuhammad.dinlipi.data.Deco
import com.themuhammad.dinlipi.data.Photo
import com.themuhammad.dinlipi.generated.Generated
import com.themuhammad.dinlipi.ui.theme.LocalTokens
import com.themuhammad.dinlipi.ui.theme.color
import com.themuhammad.dinlipi.ui.theme.mixSrgb
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Decoded drawings and photos, shared by all screens. */
object Pictures {
    private val cache = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 6).toInt()) { override fun sizeOf(key: String, value: Bitmap) = value.byteCount }
    fun cached(key: String): Bitmap? = cache.get(key)
    fun clear() = cache.evictAll()

    fun asset(context: android.content.Context, path: String): Bitmap? = cache.get(path) ?: try {
        context.assets.open(path).use { BitmapFactory.decodeStream(it) }?.also { cache.put(path, it) }
    } catch (_: java.io.IOException) { null }

    /** A data URL photo, no larger than [side] pixels on its longer side. */
    fun photo(id: String, photo: Photo, side: Int): Bitmap? {
        val key = "photo:$id@$side"
        cache.get(key)?.let { return it }
        return try {
            val text = photo.text()
            val bytes = Base64.decode(text.substring(text.indexOf(',') + 1), Base64.DEFAULT)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= side) sample *= 2
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })?.also { cache.put(key, it) }
        } catch (_: Exception) { null }
    }
}

@Composable
fun rememberAsset(path: String): ImageBitmap? {
    val context = LocalContext.current
    val state = produceState(Pictures.cached(path)?.asImageBitmap(), path) { if (value == null) value = withContext(Dispatchers.IO) { Pictures.asset(context, path)?.asImageBitmap() } }
    return state.value
}

@Composable
fun rememberPhoto(id: String, photo: Photo?, side: Int): ImageBitmap? {
    val state = produceState(Pictures.cached("photo:$id@$side")?.asImageBitmap(), id, photo) { if (value == null && photo != null) value = withContext(Dispatchers.IO) { Pictures.photo(id, photo, side)?.asImageBitmap() } }
    return state.value
}

/** CSS filter functions as colour matrices (Filter Effects, section 9), applied left to right. */
object Filters {
    private fun of(vararg v: Float) = floatArrayOf(v[0], v[1], v[2], 0f, 0f, v[3], v[4], v[5], 0f, 0f, v[6], v[7], v[8], 0f, 0f, 0f, 0f, 0f, 1f, 0f)
    fun sepia(a: Float): FloatArray { val k = 1 - a.coerceIn(0f, 1f); return of(.393f + .607f * k, .769f - .769f * k, .189f - .189f * k, .349f - .349f * k, .686f + .314f * k, .168f - .168f * k, .272f - .272f * k, .534f - .534f * k, .131f + .869f * k) }
    fun saturate(s: Float) = of(.213f + .787f * s, .715f - .715f * s, .072f - .072f * s, .213f - .213f * s, .715f + .285f * s, .072f - .072f * s, .213f - .213f * s, .715f - .715f * s, .072f + .928f * s)
    fun grayscale(a: Float): FloatArray { val k = 1 - a; return of(.2126f + .7874f * k, .7152f - .7152f * k, .0722f - .0722f * k, .2126f - .2126f * k, .7152f + .2848f * k, .0722f - .0722f * k, .2126f - .2126f * k, .7152f - .7152f * k, .0722f + .9278f * k) }
    fun hue(degrees: Float): FloatArray {
        val a = Math.toRadians(degrees.toDouble())
        val c = cos(a).toFloat()
        val s = sin(a).toFloat()
        return of(.213f + c * .787f - s * .213f, .715f - c * .715f - s * .715f, .072f - c * .072f + s * .928f, .213f - c * .213f + s * .143f, .715f + c * .285f + s * .14f, .072f - c * .072f - s * .283f, .213f - c * .213f - s * .787f, .715f - c * .715f + s * .715f, .072f + c * .928f + s * .072f)
    }
    fun brightness(b: Float) = of(b, 0f, 0f, 0f, b, 0f, 0f, 0f, b)
    fun contrast(c: Float): FloatArray { val t = 127.5f * (1 - c); return floatArrayOf(c, 0f, 0f, 0f, t, 0f, c, 0f, 0f, t, 0f, 0f, c, 0f, t, 0f, 0f, 0f, 1f, 0f) }

    /** One matrix that does [steps] in order. */
    fun chain(vararg steps: FloatArray): FloatArray {
        var out = of(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
        for (m in steps) {
            val next = FloatArray(20)
            for (row in 0..3) for (column in 0..4) { var sum = if (column == 4) m[row * 5 + 4] else 0f; for (k in 0..3) sum += m[row * 5 + k] * out[k * 5 + column]; next[row * 5 + column] = sum }
            out = next
        }
        return out
    }

    /** `tints` of gallery.ts followed by --art-filter. */
    fun art(tone: String, t: Tokens): ColorFilter {
        val tint = when (tone) {
            "warm" -> chain(sepia(.68f), saturate(1.48f), hue(-15f)); "leaf" -> chain(sepia(.88f), saturate(1.55f), hue(48f)); "sky" -> chain(sepia(.92f), saturate(1.65f), hue(156f))
            "rose" -> chain(sepia(.86f), saturate(1.68f), hue(-49f)); "plum" -> chain(sepia(.97f), saturate(1.45f), hue(230f)); "gold" -> chain(sepia(.96f), saturate(1.95f))
            "ink" -> chain(grayscale(.95f), sepia(.35f), contrast(1.3f)); else -> chain()
        }
        return ColorFilter.colorMatrix(ColorMatrix(chain(tint, sepia(t.float("art-sepia")), brightness(t.float("art-brightness")), saturate(t.float("art-saturate")))))
    }
}

/** One drawing of the gallery, contained in its box. */
@Composable
fun Plate(id: String, tone: String = "natural", modifier: Modifier = Modifier, small: Boolean = true) {
    val design = PageArt.design(id) ?: return
    val strip = design.kind == "strip"
    val image = rememberAsset(if (small && !strip) "art/s/$id.webp" else "art/$id.webp")
    val tokens = LocalTokens.current
    val filter = remember(tone, tokens) { Filters.art(tone, tokens) }
    Canvas(modifier.clipToBounds()) {
        if (image == null) return@Canvas
        if (strip) tiles(image, 0f, size.height, 1f, filter, false) else {
            val k = min(size.width / design.w, size.height / design.h)
            val w = design.w * k
            val h = design.h * k
            drawImage(image, dstOffset = IntOffset(((size.width - w) / 2).roundToInt(), ((size.height - h) / 2).roundToInt()), dstSize = IntSize(w.roundToInt(), h.roundToInt()), colorFilter = filter, filterQuality = FilterQuality.Medium)
        }
    }
}

private fun DrawScope.tiles(image: ImageBitmap, top: Float, band: Float, alpha: Float, filter: ColorFilter?, flip: Boolean) {
    val w = band * 6
    if (w < 1f) return
    scale(if (flip) -1f else 1f, 1f, Offset(size.width / 2, top)) {
        var x = (size.width - w) / 2
        while (x > 0) x -= w
        while (x < size.width) { drawImage(image, dstOffset = IntOffset(x.roundToInt(), top.roundToInt()), dstSize = IntSize(w.roundToInt() + 1, band.roundToInt()), alpha = alpha, colorFilter = filter, filterQuality = FilterQuality.Medium); x += w }
    }
}

/** `.pagedeco`: the drawings of a page, placed in percent of its whole height. */
@Composable
fun PageDeco(art: List<Deco>, modifier: Modifier = Modifier, miniature: Boolean = false) {
    val tokens = LocalTokens.current
    val images = art.map { rememberAsset("art/" + (if (miniature && !PageArt.isStrip(it)) "s/" else "") + it.m + ".webp") }
    Canvas(modifier.clipToBounds()) {
        art.forEachIndexed { i, d ->
            val image = images[i] ?: return@forEachIndexed
            val design = PageArt.design(d.m) ?: return@forEachIndexed
            val filter = Filters.art(d.t, tokens)
            if (design.kind == "strip") {
                val band = (d.s * if (miniature) .18 else 1.0).toFloat().dp.toPx()
                tiles(image, (size.height - band) * (d.y / 100).toFloat(), band, d.o.toFloat(), filter, d.f == 1)
            } else {
                val w = min(size.width * d.s / 100, size.height * d.s * design.w / design.h / 100).toFloat()
                val h = w * design.h / design.w
                val cx = size.width * (d.x / 100).toFloat()
                val cy = size.height * (d.y / 100).toFloat()
                withTransform({ rotate(d.r.toFloat(), Offset(cx, cy)); scale(if (d.f == 1) -1f else 1f, 1f, Offset(cx, cy)) }) {
                    drawImage(image, dstOffset = IntOffset((cx - w / 2).roundToInt(), (cy - h / 2).roundToInt()), dstSize = IntSize(w.roundToInt(), h.roundToInt()), alpha = d.o.toFloat(), colorFilter = filter, filterQuality = FilterQuality.Medium)
                }
            }
        }
    }
}

/** Space the tapes at the top and bottom edge need, in CSS px. */
fun tapes(art: List<Deco>): Pair<Float, Float> {
    fun inset(edge: Double) = art.filter { PageArt.isStrip(it) && it.y == edge }.maxOfOrNull { it.s + 6 }?.toFloat() ?: 0f
    return inset(0.0) to inset(100.0)
}

/** `me()`: the cover picture of an entry without a photo. */
@Composable
fun CoverPlate(art: List<Deco>, modifier: Modifier) {
    val main = art.firstOrNull { !PageArt.isStrip(it) } ?: art.firstOrNull() ?: return
    val tokens = LocalTokens.current
    val tone = Generated.TONES.firstOrNull { it.id == main.t } ?: Generated.TONES[1]
    val shade = tokens.float("shade")
    val inner = mixSrgb(tokens.color("paper"), hex(tone.bg), 1 - .68f * shade)
    val outer = mixSrgb(tokens.color("bar"), hex(tone.bg2), 1 - .8f * shade)
    val strip = PageArt.isStrip(main)
    val edge = art.firstOrNull { PageArt.isStrip(it) }.takeIf { !strip }
    Box(modifier.clipToBounds().drawBehind { drawRect(Brush.radialGradient(listOf(inner, outer), Offset(size.width / 2, size.height * .4f), max(size.width, size.height) * .72f)) }) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val h = maxHeight
            if (strip) Plate(main.m, main.t, Modifier.fillMaxWidth().height(h * .36f).offset(y = h * .32f))
            else Plate(main.m, main.t, Modifier.fillMaxSize().padding(horizontal = maxWidth * .04f, vertical = h * .09f).then(if (main.f == 1) Modifier.graphicsFlip() else Modifier))
            if (edge != null) Plate(edge.m, edge.t, Modifier.fillMaxWidth().height(h * .18f).offset(y = if (edge.y < 50) 0.dp else h * .82f))
        }
    }
}

private fun Modifier.graphicsFlip() = this.then(Modifier.graphicsLayer { scaleX = -1f })

fun hex(text: String): Color = Color(android.graphics.Color.parseColor(text))
