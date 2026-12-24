package com.themuhammad.dinlipi.ui.home

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlendMode as NativeBlendMode
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.core.graphics.PathParser
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.themuhammad.dinlipi.core.Light
import com.themuhammad.dinlipi.ui.Pictures
import kotlin.math.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Port of src/scene/{paint.ts, sky.ts, riverbank.ts, boat.ts, River.tsx}.
// All coordinates are in the same units as the web code: the view is in device pixels,
// the painting is 1536×1024 (or 1200×400 for the sky) and is scaled to fit.

private const val TAU = PI * 2.0

internal enum class Mix { OVER, ADD, ATOP, MULTIPLY }

data class Ripple(val x: Double, val y: Double, val start: Double)

class RiverView(
    val w: Int, val h: Int, val left: Int, val top: Int,
    val sx: Double, val sy: Double, val cssWidth: Double, val horizon: Double, val unit: Double,
) {
    companion object {
        fun layout(w: Int, h: Int, cssWidth: Double): RiverView {
            val safeW = max(1, w)
            val safeH = max(1, h)
            val top = (safeH * 0.012).roundToInt()
            val width = min(safeW, (safeH * 2.22).roundToInt())
            val sx = width / 1536.0
            val sy = (safeH - top) / 1024.0
            return RiverView(
                safeW, safeH, safeW - width, top, sx, sy, cssWidth,
                top + sy * 591.0, min(safeW / 1270.0, safeH / 670.0),
            )
        }
    }
}

internal class Drop(val u: Double, val v: Double, val a: Double, val b: Double)

/** `drops`: 820 fixed pseudo-random values, the same sequence as paint.ts (seed 79821). */
private val drops: Array<Drop> = run {
    var seed = 79821L
    fun random(): Double {
        seed = (seed * 16807L) % 2147483647L
        return (seed - 1).toDouble() / 2147483646.0
    }
    Array(820) { Drop(random(), random(), random(), random().also { random() }) }
}

private val flock = arrayOf(
    doubleArrayOf(0.0, 0.0, 1.0), doubleArrayOf(-40.0, 25.0, 0.78), doubleArrayOf(55.0, -18.0, 0.69),
    doubleArrayOf(85.0, 10.0, 0.62), doubleArrayOf(-84.0, 6.0, 0.51), doubleArrayOf(11.0, 41.0, 0.52),
)

private val lampWindows = arrayOf(
    doubleArrayOf(1243.0, 213.0, 15.0, 1.0), doubleArrayOf(1309.0, 126.0, 7.0, 0.61),
    doubleArrayOf(1367.0, 154.0, 11.0, 0.87), doubleArrayOf(1262.0, 122.0, 6.0, 0.6),
)

/** The subset of the HTML5 Canvas 2D API that the scene uses, on top of an Android canvas. */
internal class Ctx2D(var canvas: Canvas) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val clearPaint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }
    private val addXfer = PorterDuffXfermode(PorterDuff.Mode.ADD)
    private val atopXfer = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
    private val path = Path()
    private val ovalPath = Path()
    private val rectF = RectF()
    private val srcRect = Rect()
    private val matrix = Matrix()

    private class Saved(val alpha: Double, val mix: Mix, val fill: Int, val shader: Shader?, val stroke: Int, val width: Float, val cap: Paint.Cap)
    private val stack = ArrayList<Saved>(8)

    var globalAlpha = 1.0
    var mix = Mix.OVER
    var fillColor = 0xFF000000.toInt()
    var shader: Shader? = null
    var stroke = 0xFF000000.toInt()
    var lineWidth = 1f
    var lineCap: Paint.Cap = Paint.Cap.BUTT

    fun reset(target: Canvas) {
        canvas = target
        stack.clear()
        globalAlpha = 1.0; mix = Mix.OVER; fillColor = 0xFF000000.toInt(); shader = null
        stroke = 0xFF000000.toInt(); lineWidth = 1f; lineCap = Paint.Cap.BUTT
        path.reset()
    }

    fun save() {
        canvas.save()
        stack.add(Saved(globalAlpha, mix, fillColor, shader, stroke, lineWidth, lineCap))
    }

    fun restore() {
        if (stack.isNotEmpty()) {
            val s = stack.removeAt(stack.lastIndex)
            globalAlpha = s.alpha; mix = s.mix; fillColor = s.fill; shader = s.shader
            stroke = s.stroke; lineWidth = s.width; lineCap = s.cap
        }
        canvas.restore()
    }

    fun setFill(color: Int) { fillColor = color; shader = null }
    fun setFill(s: Shader) { shader = s; fillColor = 0xFFFFFFFF.toInt() }

    private fun mode(p: Paint) {
        p.xfermode = null
        p.blendMode = null
        when (mix) {
            Mix.OVER -> Unit
            Mix.ADD -> p.xfermode = addXfer
            Mix.ATOP -> p.xfermode = atopXfer
            Mix.MULTIPLY -> p.blendMode = NativeBlendMode.MULTIPLY
        }
    }

    private fun alphaOf(color: Int): Int = (((color ushr 24) and 0xFF) * Light.clamp(globalAlpha)).roundToInt().coerceIn(0, 255)

    private fun fillPaint(): Paint {
        paint.style = Paint.Style.FILL
        paint.shader = shader
        mode(paint)
        if (shader != null) {
            paint.color = 0xFFFFFFFF.toInt()
            paint.alpha = (Light.clamp(globalAlpha) * 255).roundToInt()
        } else {
            paint.color = (alphaOf(fillColor) shl 24) or (fillColor and 0xFFFFFF)
        }
        return paint
    }

    private fun strokePaint(): Paint {
        paint.style = Paint.Style.STROKE
        paint.shader = null
        paint.strokeWidth = lineWidth
        paint.strokeCap = lineCap
        mode(paint)
        paint.color = (alphaOf(stroke) shl 24) or (stroke and 0xFFFFFF)
        return paint
    }

    private fun imagePaint(): Paint {
        paint.style = Paint.Style.FILL
        paint.shader = null
        mode(paint)
        paint.color = 0xFFFFFFFF.toInt()
        paint.alpha = (Light.clamp(globalAlpha) * 255).roundToInt()
        return paint
    }

    fun clearRect(x: Float, y: Float, w: Float, h: Float) = canvas.drawRect(x, y, x + w, y + h, clearPaint)

    fun fillRect(x: Double, y: Double, w: Double, h: Double) {
        val p = fillPaint()
        if (p.alpha == 0) return
        canvas.drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), p)
    }

    fun translate(dx: Double, dy: Double) = canvas.translate(dx.toFloat(), dy.toFloat())
    fun scale(sx: Double, sy: Double) = canvas.scale(sx.toFloat(), sy.toFloat())
    fun rotate(rad: Double) = canvas.rotate(Math.toDegrees(rad).toFloat())

    /** `transform(a, b, c, d, e, f)` */
    fun transform(a: Float, b: Float, c: Float, d: Float, e: Float, f: Float) {
        canvas.concat(Matrix().apply { setValues(floatArrayOf(a, c, e, b, d, f, 0f, 0f, 1f)) })
    }

    fun beginPath() = path.reset()
    fun moveTo(x: Double, y: Double) = path.moveTo(x.toFloat(), y.toFloat())
    fun lineTo(x: Double, y: Double) = path.lineTo(x.toFloat(), y.toFloat())
    fun quadraticCurveTo(cx: Double, cy: Double, x: Double, y: Double) = path.quadTo(cx.toFloat(), cy.toFloat(), x.toFloat(), y.toFloat())
    fun closePath() = path.close()
    fun clip() = canvas.clipPath(path)
    fun clip(custom: Path) = canvas.clipPath(custom)

    fun arc(x: Double, y: Double, r: Double) {
        if (r > 0.0) path.addCircle(x.toFloat(), y.toFloat(), r.toFloat(), Path.Direction.CW)
    }

    fun ellipse(x: Double, y: Double, rx: Double, ry: Double, rotation: Double, a0: Double, a1: Double) {
        if (rx <= 0.0 || ry <= 0.0) return
        val full = a1 - a0 >= TAU - 1e-4
        ovalPath.reset()
        rectF.set((-rx).toFloat(), (-ry).toFloat(), rx.toFloat(), ry.toFloat())
        if (full) ovalPath.addOval(rectF, Path.Direction.CW)
        else ovalPath.addArc(rectF, Math.toDegrees(a0).toFloat(), Math.toDegrees(a1 - a0).toFloat())
        matrix.reset()
        matrix.setRotate(Math.toDegrees(rotation).toFloat())
        matrix.postTranslate(x.toFloat(), y.toFloat())
        ovalPath.transform(matrix)
        path.addPath(ovalPath)
    }

    fun fill() {
        val p = fillPaint()
        if (p.alpha != 0) canvas.drawPath(path, p)
    }

    fun stroke() {
        val p = strokePaint()
        if (p.alpha != 0 && lineWidth > 0f) canvas.drawPath(path, p)
    }

    /** `drawImage(img, dx, dy)` */
    fun image(bmp: Bitmap?, dx: Double, dy: Double, dw: Double, dh: Double) {
        if (bmp == null || dw <= 0.0 || dh <= 0.0) return
        val p = imagePaint()
        if (p.alpha == 0) return
        srcRect.set(0, 0, bmp.width, bmp.height)
        rectF.set(dx.toFloat(), dy.toFloat(), (dx + dw).toFloat(), (dy + dh).toFloat())
        canvas.drawBitmap(bmp, srcRect, rectF, p)
    }

    /** `drawImage(img, sx, sy, sw, sh, dx, dy, dw, dh)` */
    fun slice(bmp: Bitmap?, sx: Double, sy: Double, sw: Double, sh: Double, dx: Double, dy: Double, dw: Double, dh: Double) {
        if (bmp == null || sw <= 0.01 || sh <= 0.01 || dw <= 0.01 || dh <= 0.01) return
        val p = imagePaint()
        if (p.alpha == 0) return
        canvas.save()
        canvas.clipRect(dx.toFloat(), dy.toFloat(), (dx + dw).toFloat(), (dy + dh).toFloat())
        matrix.reset()
        matrix.setTranslate((-sx).toFloat(), (-sy).toFloat())
        matrix.postScale((dw / sw).toFloat(), (dh / sh).toFloat())
        matrix.postTranslate(dx.toFloat(), dy.toFloat())
        canvas.drawBitmap(bmp, matrix, p)
        canvas.restore()
    }
}

/** An offscreen buffer (`buffer()` in paint.ts). */
internal class Buffer2D(val w: Int, val h: Int) {
    val bitmap: Bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val ctx = Ctx2D(Canvas(bitmap))
    fun erase() { bitmap.eraseColor(0); ctx.reset(ctx.canvas) }
}

private fun rgba(r: Double, g: Double, b: Double, a: Double): Int {
    val ai = (Light.clamp(a) * 255.0).roundToInt().coerceIn(0, 255)
    return (ai shl 24) or (r.roundToInt().coerceIn(0, 255) shl 16) or (g.roundToInt().coerceIn(0, 255) shl 8) or b.roundToInt().coerceIn(0, 255)
}

/** `glow()` of paint.ts: a radial gradient ellipse. */
private fun glow(c: Ctx2D, x: Double, y: Double, rx: Double, ry: Double, r: Double, g: Double, b: Double, strength: Double) {
    if (strength <= 0.002 || rx <= 0.0 || ry <= 0.0) return
    c.save()
    c.translate(x, y)
    c.scale(rx, ry)
    val gradient = RadialGradient(
        0f, 0f, 1f,
        intArrayOf(rgba(r, g, b, Light.clamp(strength)), rgba(r, g, b, Light.clamp(strength * 0.51)), rgba(r, g, b, 0.0)),
        floatArrayOf(0f, 0.34f, 1f), Shader.TileMode.CLAMP,
    )
    c.setFill(gradient)
    c.fillRect(-1.0, -1.0, 2.0, 2.0)
    c.restore()
}

private fun lampStrength(light: Light): Double =
    Light.clamp(light.night + 0.53 * light.dusk + 0.24 * light.gold + 0.24 * light.rainfall)

/** `needed()` of paint.ts: the painting names this light uses. */
fun neededPlates(light: Light): List<String> {
    val tones = listOf("night" to light.night, "dusk" to light.dusk, "dawn" to light.dawn, "day" to light.day, "gold" to light.gold)
    val names = ArrayList<String>(8)
    for ((n, v) in tones) if (v > 0.0) names += n
    if (light.cloud > 0.0) names += "rain"
    val layers = ArrayList<String>(20)
    for (n in names) { layers += n; layers += "$n-sky" }
    val lamps = lampStrength(light)
    if (lamps < 1.0) { layers += "boat"; layers += "oar" }
    if (lamps > 0.0) { layers += "boat-night"; layers += "oar-night" }
    if (light.altitude < 0.0) layers += "moon"
    else {
        if (light.dawn > 0.0) layers += "golden"
        if (light.dawn + light.dusk + light.gold > 0.0) layers += "orange"
    }
    layers += "mist"
    return layers
}

/** `Paint` class of paint.ts: the five offscreen buffers, rebuilt when the light changes. */
internal class RiverPaint {
    val sky = Buffer2D(1200, 468)
    val land = Buffer2D(1536, 1024)
    val boat = Buffer2D(1024, 312)
    val oar = Buffer2D(270, 305)
    val fog = Buffer2D(512, 210)
    private var key = ""
    var art: Map<String, Bitmap> = emptyMap(); private set

    fun replace(images: Map<String, Bitmap>) { key = ""; art = images }

    fun update(light: Light) {
        val nextKey = doubleArrayOf(light.night, light.dusk, light.dawn, light.day, light.gold, light.cloud, light.rainfall)
            .joinToString(":") { (it * 250.0).roundToInt().toString() }
        if (nextKey == key) return
        key = nextKey
        val dark = light.night + 0.53 * light.dusk
        val lamps = lampStrength(light)
        val skyCloud = light.cloud
        val landCloud = skyCloud * (0.96 - dark * 0.76)
        for (buf in listOf(sky, land, boat, oar, fog)) {
            buf.erase()
            buf.ctx.mix = Mix.ADD
        }
        fun add(buf: Buffer2D, name: String, strength: Double) {
            val bmp = art[name] ?: return
            if (strength <= 0.0) return
            buf.ctx.globalAlpha = Light.clamp(strength)
            buf.ctx.image(bmp, 0.0, 0.0, buf.w.toDouble(), buf.h.toDouble())
        }
        val tones = listOf("night" to light.night, "dusk" to light.dusk, "dawn" to light.dawn, "day" to light.day, "gold" to light.gold)
        for ((tone, weight) in tones) {
            add(sky, "$tone-sky", (1.0 - skyCloud) * weight)
            add(land, tone, (1.0 - landCloud) * weight)
        }
        val wet = skyCloud * dark * 0.79
        add(sky, "rain-sky", skyCloud - wet)
        if (wet > 0.0) {
            sky.ctx.globalAlpha = wet
            sky.ctx.setFill(0xFF031331.toInt())
            sky.ctx.fillRect(0.0, 0.0, 1200.0, 468.0)
        }
        add(land, "rain", landCloud)
        add(boat, "boat", 1.0 - lamps)
        add(boat, "boat-night", lamps)
        add(oar, "oar", 1.0 - lamps)
        add(oar, "oar-night", lamps)
        add(fog, "mist", 1.0)
        fog.ctx.globalAlpha = 1.0
        fog.ctx.mix = Mix.ATOP
        fog.ctx.setFill(rgba(46.0, 72.0, 111.0, dark * 0.78))
        fog.ctx.fillRect(0.0, 0.0, 512.0, 210.0)
        if (light.rainfall > 0.0) {
            land.ctx.mix = Mix.ATOP
            land.ctx.globalAlpha = light.rainfall * 0.13
            land.ctx.setFill(0xFF27394E.toInt())
            land.ctx.fillRect(0.0, 0.0, 1536.0, 1024.0)
        }
    }
}

/** `Voyage` of boat.ts: the boat's trip along the bend, and the boatman's stroke. */
internal class Voyage {
    private val hull = Buffer2D(1024, 312)
    private val rower: Path = PathParser.createPathFromPathData("M94 0H302V159L280 164V234L195 231L115 216L94 182Z") ?: Path()
    var reach = 0.0
    var bend = 0.0
    var aboard = 0.0
    var lean = 0.0

    fun update(motion: Boolean, t: Double, dt: Double): Voyage {
        val leg = (t * 0.32 + 50.4 + 0.9 * sin(t * 0.062)) % 76.0
        val progress = Light.clamp(leg / 72.0)
        val out = sin(progress * PI).pow(2)
        val near = sin(progress * PI * 2.0).pow(2) * if (progress < 0.5) 0.49 else 1.0
        val crew = 1.0 - Light.smooth(72.0, 73.5, leg) * Light.smooth(76.0, 74.5, leg)
        val ease = if (!motion || t <= dt) 1.0 else 1.0 - exp(-3.0 * dt)
        reach += (out - reach) * ease
        bend += (near - bend) * ease
        aboard += (crew - aboard) * ease
        lean = 0.067 * sin(t * 1.14 - 0.48) * aboard
        return this
    }

    /** Restores the hidden gunwale from the other end of the painting, and adds the rower. */
    fun compose(boat: Bitmap): Bitmap {
        hull.erase()
        val b = hull.ctx
        b.image(boat, 0.0, 0.0, 1024.0, 312.0)
        b.clearRect(96f, 0f, 205f, 205f)
        b.save()
        b.beginPath()
        b.moveTo(96.0, 202.0); b.lineTo(301.0, 210.0); b.lineTo(301.0, 245.0); b.lineTo(96.0, 245.0); b.closePath()
        b.clip()
        b.translate(301.0, 10.0)
        b.scale(-1.0, 1.0)
        b.slice(boat, 746.0, 0.0, 183.0, 237.0, 0.0, 0.0, 205.0, 237.0)
        b.restore()
        if (aboard > 0.01) {
            b.save()
            b.globalAlpha = aboard
            b.transform(1f, 0f, lean.toFloat(), 1f, (-220.0 * lean).toFloat(), 0f)
            b.clip(rower)
            b.image(boat, 0.0, 0.0, 1024.0, 312.0)
            b.restore()
        }
        return hull.bitmap
    }
}

internal class Disc(val x: Double, val r: Double, val moon: Boolean, val strength: Double)

private fun birds(c: Ctx2D, view: RiverView, light: Light, t: Double) {
    val w = view.w.toDouble()
    val h = view.h.toDouble()
    val opacity = (1.0 - max(light.night, light.rainfall)) * (1.0 - light.fog * 0.55)
    if (opacity < 0.03) return
    c.save()
    c.setFill(0xFF282324.toInt())
    val factor = min(w / 1100.0, h / 475.0)
    for (group in 0..1) {
        val p = (t * 0.014 + if (group != 0) 0.71 else 0.21) % 1.0
        val size = if (group != 0) 0.63 else 1.0
        val x = (0.28 + p * 0.53) * w
        val y = h * (0.275 + cos(p * 5.9 + group) * 0.047 + group * 0.102)
        for (i in 0 until flock.size - group * 2) {
            val f = flock[i]
            val bx = x + factor * (f[0] + sin(t * 0.8 + 4 * i) * 7.0)
            val by = y + factor * (f[1] + sin(t * 1.45 + i) * 5.0)
            val k = factor * f[2] * size
            val wing = 4.9 + (2.3 + 3.35 * sin(t * 1.3 + i)) * sin(t * (10.2 + i * 0.52) + i * 9)
            c.globalAlpha = opacity * (if (group != 0) 0.59 else 0.9) * Light.smooth(0.0, 0.13, p) * Light.smooth(1.0, 0.81, p)
            c.beginPath()
            c.moveTo(bx - 11.0 * k, by - (wing + 1.0) * k)
            c.quadraticCurveTo(bx - 4.8 * k, by - wing * k, bx, by - k)
            c.quadraticCurveTo(bx + 4.0 * k, by - wing * k, bx + 10.5 * k, by - wing * k)
            c.quadraticCurveTo(bx + 4.0 * k, by - 0.47 * wing * k, bx + 1.1 * k, by + 1.3 * k)
            c.lineTo(bx + 2.6 * k, by + 1.9 * k)
            c.lineTo(bx - 1.5 * k, by + 1.45 * k)
            c.quadraticCurveTo(bx - 5.0 * k, by - wing * 0.62 * k, bx - 11.0 * k, by - (wing + 1.0) * k)
            c.fill()
        }
    }
    c.restore()
}

private fun stars(c: Ctx2D, view: RiverView, light: Light, t: Double) {
    val alpha = (light.night + light.dusk * 0.39) * (1.0 - light.cloud)
    if (alpha < 0.02) return
    c.save()
    c.setFill(0xFFFFFDDE.toInt())
    for (i in 0 until 126) {
        val d = drops[i]
        val x = d.u * view.w
        val y = d.v * view.horizon * 0.82
        c.globalAlpha = alpha * (0.57 + sin(t * (0.45 + d.b) + 85.0 * d.a) * 0.4)
        val r = (0.39 + d.b * 1.07) * max(0.85, view.unit)
        c.beginPath(); c.arc(x, y, r); c.fill()
        if (d.b > 0.91) glow(c, x, y, r * 5.0, r * 5.0, 196.0, 232.0, 255.0, 0.45)
    }
    c.restore()
}

private fun drawSky(c: Ctx2D, paint: RiverPaint, view: RiverView, light: Light, t: Double): Disc {
    val w = view.w.toDouble()
    val h = view.h.toDouble()
    val horizon = view.horizon
    val skyTop = -max(0.0, w * 0.211 - horizon).roundToInt().toDouble()
    val skyHeight = ceil(horizon + view.sy * 10.0) - skyTop
    val skyWidth = max(w * 1.14, skyHeight * 2.1)
    val offset = sin(t * 0.024) * w * 0.062
    val skyX = (w - skyWidth) / 2.0 + offset
    c.image(paint.sky.bitmap, skyX, skyTop, skyWidth, skyHeight)
    stars(c, view, light, t)
    val lunar = light.altitude < 0.0
    val phase = if (lunar) light.moon else light.sun
    val elevation = if (lunar) light.moonHeight else sin(PI * phase)
    val east = 0.412 + 0.1 * Light.smooth(770.0, 380.0, view.cssWidth)
    val west = 0.684
    val travel = phase * 0.75 + Light.smooth(0.0, 1.0, phase) * 0.25
    val x = w * (east + (west - east) * travel + 0.027 * elevation)
    val r = min(w * 0.048, h * 0.091) * if (lunar) 1.0 - 0.11 * elevation else 1.07 - 0.29 * elevation
    val highPoint = h * if (lunar) 0.19 else 0.168
    val lowPoint = horizon + r * 0.56
    val y = lowPoint + (highPoint - lowPoint) * elevation.coerceAtLeast(0.0).pow(0.78)
    val fade = Light.clamp(1.0 - light.cloud * 1.22) * (1.0 - 0.75 * light.fog)
    val strength = fade * Light.smooth(0.0, 0.028, elevation) * if (lunar) Light.smooth(0.0, 0.7, light.dusk + light.night) else 1.0
    c.save()
    c.globalAlpha = strength
    if (lunar) {
        val low = Light.smooth(0.33, 0.0, elevation)
        glow(c, x, y, r * 3.8, r * 3.8, 172.0 + low * 83.0, 211.0 - low * 21.0, 249.0 - low * 127.0, 0.41)
        glow(c, x + r * 0.32, y + r * 0.3, r * 1.47, r * 1.47, 255.0, 242.0, 197.0, 0.46)
        c.translate(x, y)
        c.rotate((phase - 0.5) * 1.3)
        c.image(paint.art["moon"], -r, -r, r * 2.0, r * 2.0)
        glow(c, 0.0, 0.0, r * 1.5, r * 1.5, 255.0, 155.0, 58.0, 0.46 * low)
    } else {
        val low = Light.smooth(0.61, 0.14, elevation)
        val orange = light.gold * (0.46 + low * 0.54) + light.dusk * 0.74 + light.dawn * (0.21 + low * 0.67)
        glow(c, x, y, r * 4.7, r * 2.1, 255.0, 123.0, 42.0, 0.5 * low)
        glow(c, x, y, r * 5.8, r * 4.2, 255.0, 218.0, 92.0, 0.14 + 0.31 * low)
        glow(c, x, y, r * 2.25, r * 2.25, 255.0, 158.0, 33.0, orange * 0.82)
        glow(c, x, y, r * 2.8, r * 2.8, 255.0, 253.0, 208.0, 0.63 - 0.53 * orange)
        glow(c, x, y, r * 1.42, r * 1.42, 255.0, 255.0, 214.0, 0.72 - 0.56 * orange)
        c.setFill(0xFFFFFDE8.toInt())
        c.beginPath(); c.arc(x, y, r * 0.961); c.fill()
        if (light.dawn > 0.0) {
            c.globalAlpha = strength * light.dawn * (0.61 + 0.31 * low)
            c.image(paint.art["golden"], x - r, y - r, r * 2.0, r * 2.0)
        }
        if (orange > 0.0) {
            c.globalAlpha = strength * orange
            c.image(paint.art["orange"], x - r, y - r, r * 2.0, r * 2.0)
        }
        if (low * light.dawn > 0.01) {
            val rim = LinearGradient(x.toFloat(), (y - r).toFloat(), x.toFloat(), (y + r).toFloat(), 0xFFFFC678.toInt(), 0xFFED3F12.toInt(), Shader.TileMode.CLAMP)
            c.globalAlpha = strength * light.dawn * low * 0.67
            c.mix = Mix.MULTIPLY
            c.setFill(rim)
            c.fill()
            c.mix = Mix.OVER
        }
        if (low > 0.02) {
            c.globalAlpha = strength * low * 0.21
            c.image(paint.fog.bitmap, x - r * (2.1 + sin(t * 0.12)), y, r * 5.35, r * 0.69)
        }
    }
    c.restore()
    birds(c, view, light, t)
    return Disc(x, r, lunar, strength)
}

private fun drawMist(c: Ctx2D, paint: RiverPaint, view: RiverView, light: Light, t: Double) {
    val w = view.w.toDouble()
    val h = view.h.toDouble()
    val fog = light.fog
    val night = light.night > 0.53
    val cr = if (night) 71.0 else 247.0
    val cg = if (night) 94.0 else 243.0
    val cb = if (night) 127.0 else 226.0
    c.save()
    if (fog > 0.01) {
        c.setFill(rgba(cr, cg, cb, fog * 0.31))
        c.fillRect(0.0, 0.0, w, h)
        glow(c, w * 0.59, view.horizon - 0.06 * h, w * 0.91, h * 0.42, cr, cg, cb, fog * 0.67)
    }
    val mist = fog * 0.62 + light.dawn * 0.209
    if (mist > 0.012) {
        for (i in 0 until 10) {
            val d = drops[23 + i]
            val x = ((d.u + t * (0.002 + d.a * 0.0018)) % 1.7 - 0.85) * w
            val y = view.horizon - (d.a - 0.32) * h * (0.16 * fog + 0.06)
            val hh = (0.15 + d.b * 0.24) * h
            c.globalAlpha = mist * (0.44 + d.b * 0.4)
            c.image(paint.fog.bitmap, x, y - hh / 2.0, w * (0.51 + d.a * 0.53), hh)
        }
    }
    for (i in 0 until 6) {
        val p = (t / 18.0 + i / 6.0) % 1.0
        val size = 46.0 + 100.0 * p
        val x = view.left + view.sx * (1384.0 - 51.0 * p * light.breeze + 9.0 * sin(t * 0.27 + p * 4.0))
        c.globalAlpha = sin(PI * p) * (if (light.night != 0.0) 0.076 else 0.164)
        c.image(paint.fog.bitmap, x - view.sx * size * 0.5, view.top + view.sy * (481.0 - 95.0 * p - size * 0.52), view.sx * size, view.sy * size * 0.86)
    }
    c.restore()
}

private fun drawBank(c: Ctx2D, paint: RiverPaint, view: RiverView, light: Light, t: Double) {
    val left = view.left.toDouble()
    val top = view.top.toDouble()
    val sx = view.sx
    val sy = view.sy
    val canvas = paint.land.bitmap
    val width = view.w - left
    val bank = (top + 625.0 * sy).roundToInt()
    val trunk = (top + 471.0 * sy).roundToInt()
    var y = view.top
    if (view.left > 0) {
        c.save()
        c.translate(left + 0.55, 0.0)
        c.scale(-1.0, 1.0)
        c.slice(canvas, 0.0, 0.0, min(930.0, (left + 1.0) / sx), 1024.0, 0.0, top, left + 1.0, view.h - top)
        c.restore()
    }
    val band = max(2, (5.0 * sy).roundToInt())
    val force = light.breeze
    while (y < trunk) {
        val ht = min(band, trunk - y)
        val row = (y - top) / sy
        val gust = sin(t * 0.84) * 2.2 + sin(t * 1.94 + row * 0.021) * 1.16 + sin(t * 0.41 + row * 0.043) * 1.58
        val dx = gust * force * (1.0 - row / 471.0) * sx
        c.slice(canvas, 996.0, row, 540.0, ht / sy, left + sx * 996.0 + dx, y.toDouble(), 540.0 * sx - dx, ht.toDouble())
        y += ht
    }
    c.slice(canvas, 0.0, (trunk - top) / sy, 1536.0, (bank - trunk) / sy, left, trunk.toDouble(), width, (bank - trunk).toDouble())
    val ripple = max(1, (1.7 * sy).roundToInt())
    val vivid = 0.76 + 0.24 * force
    val clock = t * 1.55
    y = bank
    while (y < view.h) {
        val ht = min(ripple, view.h - y)
        val row = (y - top) / sy
        val d = (row - 625.0) / 399.0
        val wave = sin(row * 0.238 - clock + 2.4 * sin(0.055 * row + clock * 0.41))
        val wave2 = sin(row * 0.73 + clock * 1.42 + wave) * 1.67
        val distance = Light.smooth(625.0, 651.0, row)
        val dx = (4.5 * wave + wave2 + 1.9 * sin(row * 0.084 + clock * 1.1)) * vivid * distance
        val dy = (0.23 * wave2 - 0.38 * wave) * (0.61 + d) * min(1.0, (view.h - y - ht) * 0.3)
        val grass = Light.smooth(748.0, 1000.0, row)
        val wind = (sin(2.1 * t + row * 0.03) * 1.27 + sin(t * 1.44 + d * 2.6)) * force
        val shift = dx * (1.0 - grass) + wind * grass
        val inset = distance * 12.0
        val x1 = inset + dx * 0.76
        c.slice(canvas, x1, row + dy, 1536.0 - inset + shift - x1, ht / sy, left, y.toDouble(), width, ht.toDouble())
        y += ripple
    }
}

private fun shimmer(c: Ctx2D, x: Double, y: Double, width: Double, depth: Double, count: Int, t: Double, power: Double, lamp: Boolean, cool: Double = 0.0) {
    if (power < 0.01) return
    c.save()
    val cr = if (lamp) 255.0 else 255.0 - 46.0 * cool
    val cg = if (lamp) 161.0 else 173.0 + 65.0 * cool
    val cb = if (lamp) 56.0 else 38.0 + 217.0 * cool
    val rr = cr
    val rg = if (lamp) cg else 204.0 + 34.0 * cool
    val rb = if (lamp) cb else 58.0 + 197.0 * cool
    val baseColor = rgba(cr, cg, cb, 1.0)
    val gleamColor = rgba(255.0, 250.0 + cool * 3.0, 209.0 + cool * 19.0, 1.0)
    glow(c, x, y + depth * 0.19, width * 2.25, depth * 0.94, cr, cg, cb, power * (0.53 - 0.19 * cool))
    glow(c, x, y + depth * 0.26, width * 0.69, depth * 0.92, rr, rg, rb, power * if (lamp) 0.48 else 0.68 - 0.2 * cool)
    for (i in 0 until count) {
        val d = drops[i]
        val p = (i + d.a) / count
        val size = (0.17 + 0.97 * p) * width
        val wave = sin(p * 65.0 + t + d.a * 2.0) + 0.46 * cos(p * 104.0 - t * 1.28)
        val shine = 0.54 + 0.46 * sin(d.v * 64.0 + t * (1.23 + d.a * 0.82))
        val px = x + size * (wave * 0.27 + (d.u - 0.5) * (0.66 + d.a * 1.64))
        val py = y + p * depth + depth / 160.0 * cos(t * 1.92 + 22.0 * d.v)
        val rad = width * (0.06 + 0.48 * d.b) * (0.6 + p * 0.81)
        c.globalAlpha = Light.clamp(power * (0.23 + shine * 0.76) * (1.0 - Light.smooth(0.44, 1.04, p)))
        c.setFill(if (i % 3 == 0) baseColor else gleamColor)
        c.beginPath()
        c.ellipse(px, py, rad, (0.44 + d.v * 1.52) * depth / (if (lamp) 177.0 else 344.0), (d.b - 0.5) * 0.083, 0.0, TAU)
        c.fill()
    }
    c.restore()
}

private fun drawRipple(c: Ctx2D, view: RiverView, ripple: Ripple, t: Double) {
    val depth = (ripple.y - view.horizon) / (view.h - view.horizon)
    for (i in 0 until 4) {
        val age = (t - ripple.start - 0.165 * i) / 1.95
        if (age <= 0.0 || age > 1.0) continue
        val r = (70.0 + 98.0 * depth) * view.sx * age.pow(0.67)
        c.globalAlpha = (1.0 - age) * (0.81 - i * 0.1)
        c.lineWidth = (view.sy * (2.15 - age)).toFloat()
        for (side in 0..1) {
            c.stroke = if (side != 0) 0xFFFFF6D7.toInt() else 0x9A254054.toInt()
            c.beginPath()
            c.ellipse(ripple.x + r * 0.1, ripple.y - side * 1.8 * view.sy, r, r * (0.074 + 0.073 * depth), 0.0, i * 3.8, i * 3.8 + 5.7)
            c.stroke()
        }
    }
}

private fun drawWater(c: Ctx2D, view: RiverView, light: Light, disc: Disc, t: Double, ripples: List<Ripple>) {
    val w = view.w.toDouble()
    val h = view.h.toDouble()
    val left = view.left.toDouble()
    val top = view.top.toDouble()
    val sx = view.sx
    val sy = view.sy
    val horizon = view.horizon
    val sunPower = disc.strength * if (disc.moon) 0.78 else 1.21 - light.day * 0.74
    c.save()
    c.beginPath()
    c.moveTo(0.0, horizon + 5.0 * sy); c.lineTo(left + sx * 955.0, horizon + sy * 2.0)
    c.lineTo(left + sx * 982.0, top + 616.0 * sy); c.lineTo(w, top + 627.0 * sy)
    c.lineTo(left + 1480.0 * sx, top + 777.0 * sy); c.lineTo(left + 1200.0 * sx, top + 949.0 * sy)
    c.lineTo(left + 873.0 * sx, h); c.lineTo(0.0, h); c.closePath(); c.clip()
    shimmer(c, disc.x, horizon + 3.0 * sy, disc.r * 1.29, h - horizon, 164, t, sunPower, false, if (disc.moon) 1.0 else Light.smooth(0.56, 0.96, light.day))
    val lamps = (light.night + light.dusk + light.gold * 0.45) * (1.0 - light.cloud * 0.68)
    if (lamps > 0.01) {
        for (lw in lampWindows) shimmer(c, left + lw[0] * sx, top + sy * 623.0, lw[2] * sx, lw[1] * sy, 65, t + lw[0], lamps * lw[3], true)
    }
    c.setFill(if (disc.moon) 0xFFC1D7FF.toInt() else 0xFFFFF7CC.toInt())
    for (i in 0 until 175) {
        val d = drops[210 + i]
        val pulse = cos(d.u * 52.0 + t * (1.56 + d.a))
        val depth = 0.01 + d.v * 0.98
        val px = d.u * w + sin(t * 0.78 + d.b * 20.0) * sx * 8.0
        val py = horizon + (h - horizon) * depth + sy * 1.3 * pulse
        c.globalAlpha = (if (disc.moon) 0.36 else 0.56) * (1.0 - light.cloud * 0.75) * (0.51 + pulse * 0.49) * (0.55 + d.b * 0.45)
        c.beginPath(); c.ellipse(px, py, (3.0 + 19.0 * d.a) * (0.58 + depth) * sx, sy * (0.47 + d.b), 0.0, 0.0, TAU); c.fill()
    }
    for (ripple in ripples) drawRipple(c, view, ripple, t)
    c.restore()
}

private fun wake(c: Ctx2D, x: Double, y: Double, w: Double, h: Double, t: Double, dark: Boolean) {
    c.save()
    for (i in 0 until 4) {
        val progress = (t * 0.37 + i / 4.0) % 1.0
        c.globalAlpha = (1.0 - progress) * 0.84
        val rx = w * (0.46 + progress * 0.28)
        val ry = h * (0.19 + progress)
        val angle = i * 1.73
        c.beginPath()
        c.stroke = if (dark) 0xFFABC9EC.toInt() else 0xFFFFF9DA.toInt()
        c.lineWidth = 3.6f
        c.ellipse(x, y, rx, ry, 0.0, angle, angle + 4.81)
        c.stroke()
        c.beginPath()
        c.lineWidth = 3.1f
        c.ellipse(x, y + 4.0, rx * 1.06, ry, 0.0, angle - 2.7, angle + 0.7)
        c.stroke = if (dark) 0xFF00182F.toInt() else 0xFF584B3E.toInt()
        c.stroke()
    }
    c.restore()
}

private fun drawBoat(c: Ctx2D, paint: RiverPaint, view: RiverView, light: Light, t: Double, trip: Voyage) {
    val w = view.w.toDouble()
    val h = view.h.toDouble()
    val left = view.left.toDouble()
    val top = view.top.toDouble()
    val sx = view.sx
    val sy = view.sy
    val reach = trip.reach
    val bend = trip.bend
    val aboard = trip.aboard
    val close = min(w * 0.293, h * 0.766)
    val dock = min(229.0 * sx, close * 0.57)
    val distant = close * 0.358
    val width = dock + (distant - dock) * reach + (close - (dock + distant) / 2.0) * bend
    val scale = width / 1536.0
    val landing = left + 1210.0 * sx - dock * 0.44
    val channel = w * (0.446 + Light.smooth(800.0, 370.0, view.cssWidth) * 0.085 + 0.023 * sin(t * 0.056))
    val heave = sin(t * 1.89 + 0.4) * 6.8 + sin(t * 2.71) * 1.7
    val x = landing + (channel - landing) * reach
    val y = top + (646.0 - 18.0 * reach + 184.0 * bend) * sy + (heave + 6.0 * sin(t * 0.32)) * scale
    val roll = (sin(t * 1.55) * 0.009 + sin(t * 1.11 + 2.71) * 0.005) * (0.37 + aboard * 0.63) - 0.008
    val dark = light.night + light.dusk * 0.66
    val lit = dark + 0.23 * light.gold + 0.16 * light.rainfall
    val post = left + 1239.0 * sx
    val bank = top + 618.0 * sy
    c.save()
    c.setFill(if (dark > 0.55) 0xFF141923.toInt() else 0xFF533F2B.toInt())
    c.fillRect(post, bank - 19.0 * sy, 4.2 * sx, 21.0 * sy)
    c.setFill(if (dark > 0.55) 0xFF754A2A.toInt() else 0xFFBC9257.toInt())
    c.fillRect(post, bank - 19.0 * sy, 1.25 * sx, 18.0 * sy)
    if (aboard < 0.99 && reach + bend < 0.06) {
        c.globalAlpha = (1.0 - aboard) * Light.smooth(0.06, 0.01, reach + bend)
        c.stroke = if (dark > 0.55) 0xFFB49362.toInt() else 0xFF66452A.toInt()
        c.lineWidth = (1.45 * sx).toFloat()
        c.beginPath()
        c.moveTo(post + 4.0 * sx, bank - 14.0 * sy)
        c.quadraticCurveTo(post - 13.0 * sx, bank + 13.0 * sy, x + width * 0.44, y - width * 0.119)
        c.stroke()
    }
    c.restore()
    c.save()
    c.translate(x, y)
    c.scale(scale, scale)
    glow(c, -4.0, 0.0, 770.0, 54.0, 5.0, 22.0, 27.0, 0.58)
    glow(c, 0.0, 8.0, 624.0, 32.0, 16.0, 15.0, 12.0, 0.74)
    wake(c, -4.0, -5.0, 1130.0, 18.0 + 39.0 * aboard, t, dark > 0.55)
    val hull = trip.compose(paint.boat.bitmap)
    // The broken reflection follows the hull; each strip has its own speed and fades with distance.
    c.save()
    c.rotate(-roll)
    c.scale(1.0, -1.0)
    for (i in 0 until 61) {
        val d = i / 61.0
        val f = sin(i * 1.38 - t * 2.49) + sin(0.51 * i + 1.87 * t) * 0.9
        val glint = cos(i * 3.41 + 0.46 * t)
        val j = (1.0 + f * 0.62 + glint * 0.65) * (0.45 + d)
        val row = max(2.0, 284.0 - i * 4.62 + 7.8 * sin(f * 1.6 + i * 0.11))
        c.globalAlpha = (0.65 - 0.54 * d) * (0.84 + glint * 0.32)
        c.slice(hull, 0.0, row, 1024.0, 5.0, -768.0 + 30.0 * j - 32.0, -5.4 * i - 5.0, 1536.0 - j * 13.0, 6.5)
    }
    c.restore()
    if (lit > 0.05) {
        glow(c, -149.0, 87.0, 82.0, 156.0, 255.0, 161.0, 55.0, lit * 0.74)
        c.setFill(0xFFFFD26D.toInt())
        for (i in 0 until 23) {
            c.globalAlpha = lit * (0.29 + 0.23 * sin(t * 2.0 + 1.48 * i))
            c.fillRect(-174.0 + sin(t + i * 3.44) * 23.0, 23.0 + 8.0 * i, 18.0 + 28.0 * (1.0 + sin(i * 4.16)), 3.6)
        }
        c.globalAlpha = 1.0
    }
    c.rotate(roll)
    c.globalAlpha = 1.0 - 0.2 * reach * (1.0 - bend)
    c.slice(hull, 0.0, 0.0, 1024.0, 286.0, -768.0, -428.0, 1536.0, 429.0)
    c.globalAlpha = 1.0
    if (lit > 0.04) {
        val flicker = 0.89 + 0.089 * sin(t * 4.86) + 0.04 * sin(t * 8.1)
        glow(c, -149.0, -195.0, 115.0, 136.0, 255.0, 160.0, 38.0, lit * flicker * 0.34)
        glow(c, -149.0, -195.0, 24.0, 34.0, 255.0, 237.0, 148.0, lit * flicker)
    }
    if (aboard < 0.01) { c.restore(); return }
    // Pivot the paddle at the wrist; its submerged length varies with the stroke.
    val wrist = -445.0 - 64.0 * trip.lean
    val phase = t * 1.14
    val swing = 0.16 * sin(phase) - 0.038
    val entry = 246.0 + 15.0 * cos(phase)
    val length = entry / (cos(swing) - 0.71 * sin(swing))
    val hit = wrist - (0.71 * cos(swing) + sin(swing)) * length
    if (aboard > 0.5) wake(c, hit, -156.0 + entry, 218.0, 28.0, t * 1.37, dark > 0.55)
    c.globalAlpha = aboard
    c.translate(wrist, -156.0)
    c.rotate(swing)
    c.slice(paint.oar.bitmap, 0.0, 0.0, 270.0, length * 305.0 / 406.0, -323.0, 0.0, 360.0, length)
    c.restore()
}

private fun drawWeather(c: Ctx2D, view: RiverView, light: Light, t: Double) {
    val w = view.w.toDouble()
    val h = view.h.toDouble()
    val left = view.left.toDouble()
    val top = view.top.toDouble()
    val sx = view.sx
    val sy = view.sy
    val unit = view.unit
    c.save()
    val night = light.night + light.dusk * 0.6
    if (night > 0.08 && light.cloud < 0.86) {
        for (i in 0 until 39) {
            val d = drops[70 + i]
            val x = left + sx * (1122.0 + 422.0 * d.u + sin(t * 0.61 + i) * 20.0)
            val y = top + sy * ((if (i % 2 != 0) 870.0 else 465.0) + 130.0 * d.v + cos(t * 0.44 + d.b * 5.0) * 10.0)
            val pulse = max(0.0, sin(t * (0.67 + d.a * 0.82) + i * 8.1))
            val r = (0.67 + d.a * 1.05) * sx
            c.globalAlpha = night * (1.0 - light.cloud) * pulse
            glow(c, x, y, r * 7.0, r * 7.0, 255.0, 201.0, 79.0, 0.51)
            c.setFill(0xFFFFED96.toInt())
            c.beginPath(); c.arc(x, y, r); c.fill()
        }
    }
    val rain = light.rainfall
    if (rain > 0.01) {
        c.lineCap = Paint.Cap.ROUND
        c.stroke = 0xFFE5F5FF.toInt()
        val count = min(drops.size, (w * h / 2300.0 + 140.0).roundToInt())
        for (k in 0 until 3) {
            c.beginPath()
            var i = k
            while (i < count) {
                val d = drops[i]
                val y = ((d.v + t * (0.72 + d.a * 0.38 + k * 0.22)) % 1.0) * (h + 44.0) - 22.0
                val x = ((d.u * (w + 0.29 * h) - y * 0.17 + w) % (w + 0.22 * h)) - h * 0.12
                val length = (9.0 + d.b * 14.0 + k * 4.0) * max(unit, 0.72)
                c.moveTo(x, y); c.lineTo(x - length * 0.17, y + length)
                i += 3
            }
            c.lineWidth = ((0.87 + 0.44 * k) * max(unit, 0.76)).toFloat()
            c.globalAlpha = (0.26 + k * 0.072) * rain
            c.stroke()
        }
        for (i in 0 until 104) {
            val d = drops[i + 130]
            val x = w * d.u
            val y = top + sy * (641.0 + d.v * 329.0)
            if (x > left + 1275.0 * sx && d.v > 0.63) continue
            val phase = (d.a + t * (1.21 + d.b * 0.6)) % 1.0
            c.globalAlpha = rain * (1.0 - phase) * 0.68
            c.lineWidth = (sy * (0.85 + d.a)).toFloat()
            c.beginPath()
            c.ellipse(x, y, sx * (2.0 + phase * 16.0), sy * (0.6 + phase * 2.16), 0.0, 0.0, TAU)
            c.stroke()
        }
    }
    c.restore()
}

/** Draws one frame of the river onto any Android canvas (the view's device-pixel size). */
internal class RiverEngine {
    val paint = RiverPaint()
    val voyage = Voyage()
    private val main = Ctx2D(Canvas())

    fun draw(target: Canvas, view: RiverView, light: Light, elapsed: Double, dt: Double, motion: Boolean, ripples: List<Ripple>) {
        main.reset(target)
        paint.update(light)
        val disc = drawSky(main, paint, view, light, elapsed)
        drawBank(main, paint, view, light, elapsed)
        drawWater(main, view, light, disc, elapsed, ripples)
        drawMist(main, paint, view, light, elapsed)
        drawBoat(main, paint, view, light, elapsed, voyage.update(motion, elapsed, dt))
        drawWeather(main, view, light, elapsed)
    }

    companion object {
        fun loadPlates(context: Context, names: List<String>): Map<String, Bitmap> {
            val out = LinkedHashMap<String, Bitmap>(names.size)
            for (name in names) Pictures.asset(context, "scene/$name.webp")?.let { out[name] = it }
            return out
        }
    }
}

/** Shared between the touch handler, the animation loop and the drawing. */
class RiverController {
    val ripples = ArrayList<Ripple>(8)
    var elapsed = 0.0
    var pendingDt = 0.0
    var view: RiverView = RiverView.layout(1, 1, 1.0)
    var touchMotion = false

    /** Coordinates in CSS px of the landscape box. */
    fun touch(cssX: Float, cssY: Float, cssW: Float, cssH: Float) {
        if (!touchMotion || cssW <= 0f || cssH <= 0f) return
        val x = cssX * view.w / cssW.toDouble()
        val y = cssY * view.h / cssH.toDouble()
        if (y < view.horizon) return
        if (ripples.size >= 8) ripples.removeAt(0)
        ripples.add(Ripple(x, y, elapsed))
    }
}

private val SLIDE_EASE = CubicBezierEasing(.18f, .78f, .16f, 1f)

/**
 * The live river of the home page (`<River>`). Drawn in the draw phase; [frame] only changes
 * the drawing, never the composition. The loop runs at 32 frames a second while the app is
 * RESUMED and the river is on screen, and stops otherwise.
 */
@Composable
fun RiverCanvas(
    light: Light,
    motion: Boolean,
    reduce: Boolean,
    en: Boolean,
    slide: Int,
    cssWidth: Float,
    cssHeight: Float,
    controller: RiverController,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val density = LocalDensity.current.density
    val robolectric = remember { Build.FINGERPRINT == "robolectric" }
    val engine = remember { RiverEngine() }
    val names = remember(light) { neededPlates(light) }
    val namesId = remember(names) { names.joinToString("|") }

    // Plates: loaded in the background, or at once when they are already in memory.
    var plates by remember(namesId) {
        mutableStateOf(
            if (robolectric || names.all { Pictures.cached("scene/$it.webp") != null }) RiverEngine.loadPlates(context, names) else null,
        )
    }
    LaunchedEffect(namesId) {
        if (plates == null) plates = withContext(Dispatchers.IO) { RiverEngine.loadPlates(context, names) }
    }
    remember(plates) { plates?.let { engine.paint.replace(it) }; Unit }

    val view = remember(cssWidth, cssHeight, density) {
        val w = max(1f, cssWidth).toDouble()
        val h = max(1f, cssHeight).toDouble()
        val dpi = min(min(max(1.15, density.toDouble()), 2.0), sqrt(1_080_000.0 / (w * h)))
        RiverView.layout((w * dpi).roundToInt(), (h * dpi).roundToInt(), w)
    }
    SideEffect {
        if (controller.view.w != view.w || controller.view.h != view.h) controller.ripples.clear()
        controller.view = view
        controller.touchMotion = motion
    }

    var onScreen by remember { mutableStateOf(true) }
    var frame by remember { mutableIntStateOf(0) }
    val animate = motion && onScreen && plates != null
    LaunchedEffect(animate, lifecycle) {
        if (!animate) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var last = -1.0
            while (true) {
                withFrameNanos { nanos ->
                    val ms = nanos / 1_000_000.0
                    if (last >= 0.0 && ms - last < 1000.0 / 32.0) return@withFrameNanos
                    val dt = if (last < 0.0) 0.0 else ((ms - last) / 1000.0).coerceIn(0.0, 0.09)
                    last = ms
                    controller.elapsed += dt
                    controller.pendingDt = dt
                    while (controller.ripples.isNotEmpty() && controller.elapsed - controller.ripples[0].start > 2.45) {
                        controller.ripples.removeAt(0)
                    }
                    frame += 1
                }
            }
        }
    }

    val fade = remember { Animatable(0f) }
    LaunchedEffect(plates != null, reduce) {
        if (plates != null) fade.animateTo(1f, if (reduce || robolectric) snap<Float>() else tween(160))
    }

    val targetScale = when (slide) { 1 -> 1.22f; 2 -> 1.28f; else -> 1f }
    val targetOx = when (slide) { 1 -> .86f; 2 -> .38f; else -> .55f }
    val targetOy = when (slide) { 1 -> .41f; 2 -> .35f; else -> .52f }
    val zoom = remember { Animatable(targetScale) }
    val originX = remember { Animatable(targetOx) }
    val originY = remember { Animatable(targetOy) }
    LaunchedEffect(slide, reduce) {
        val spec: AnimationSpec<Float> = if (reduce || robolectric) snap() else tween(900, easing = SLIDE_EASE)
        coroutineScope {
            launch { zoom.animateTo(targetScale, spec) }
            launch { originX.animateTo(targetOx, spec) }
            launch { originY.animateTo(targetOy, spec) }
        }
    }

    val label = if (en) "A watercolor river in Bengal with swaying palm trees and a boat"
    else "জলরঙে আঁকা বাংলার গ্রাম, নারকেলগাছ আর নদীতে ভেসে চলা ছইওয়ালা নৌকা"

    ComposeCanvas(
        modifier
            .onGloballyPositioned { coords ->
                val bounds = coords.boundsInWindow()
                onScreen = bounds.width > 0f && bounds.height > 0f
            }
            .graphicsLayer {
                alpha = fade.value
                scaleX = zoom.value
                scaleY = zoom.value
                transformOrigin = TransformOrigin(originX.value, originY.value)
            }
            .semantics { role = Role.Image; contentDescription = label },
    ) {
        val tick = frame // reading it here redraws the canvas whenever a new animation frame is due
        val ready = plates != null && tick >= 0
        val dt = controller.pendingDt
        controller.pendingDt = 0.0
        if (ready) drawIntoCanvas { drawing ->
            val native = drawing.nativeCanvas
            native.save()
            native.scale((size.width / view.w).toFloat(), (size.height / view.h).toFloat())
            engine.draw(native, view, light, controller.elapsed, dt, motion, controller.ripples.toList())
            native.restore()
        }
    }
}

