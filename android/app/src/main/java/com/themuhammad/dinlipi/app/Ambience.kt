package com.themuhammad.dinlipi.app

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.themuhammad.dinlipi.core.Moment
import com.themuhammad.dinlipi.core.Weather
import kotlinx.coroutines.delay
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Port of src/lib/ambience.ts. Every sound is synthesised on the device:
 * long filtered noises make the river, breeze and rain; short pitched envelopes
 * make distant birds (day) and crickets (night). No audio assets are shipped.
 */
class AmbienceEngine {
    private val sampleRate = 44_100
    private val block = 1024
    private var track: AudioTrack? = null
    private var worker: Thread? = null
    @Volatile private var active = false
    @Volatile private var stopping = false

    @Volatile var weather: Weather = Weather.fair
    @Volatile var night: Boolean = false

    // Three independent filtered-noise bands (the `band()` calls in Ambience.play).
    private val river = Biquad(Biquad.Type.BANDPASS, 720.0 * 0.93, 0.48, sampleRate)
    private val breeze = Biquad(Biquad.Type.LOWPASS, 260.0 * 0.71, 0.48, sampleRate)
    private val rain = Biquad(Biquad.Type.BANDPASS, 3500.0 * 1.15, 0.48, sampleRate)
    private var riverGain = 0.0
    private var breezeGain = 0.19
    private var rainGain = 0.0
    private var master = 0.0
    private var frame = 0L
    private var noiseState = 0x1234_5678L

    private val voices = ArrayList<Voice>(24)

    /** xorshift32 white noise, roughly -1..1. */
    private fun noise(): Double {
        var x = noiseState
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        noiseState = x
        return ((x and 0xFFFF_FFFFL).toDouble() / 4294967295.0) * 2.0 - 1.0
    }

    fun start() {
        if (active) return
        try {
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(block * 4)
            val t = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build(),
                )
                .setBufferSizeInBytes(minBuffer * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            t.play()
            track = t
            active = true
            stopping = false
            worker = thread(name = "dinlipi-ambience", isDaemon = true) {
                Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
                runCatching { loop(t) }
            }
        } catch (_: Throwable) {
            // No audio device: the rest of the app keeps working.
            releaseQuietly()
        }
    }

    fun setEnvironment(w: Weather, isNight: Boolean) {
        weather = w
        night = isNight
    }

    /** `birdsong()`: a small flock of pitched notes, panned across the stereo field. */
    fun birds() {
        if (!active || stopping || weather == Weather.rain) return
        val isNight = night
        val count = if (isNight) 6 else 2 + Random.nextInt(3)
        val pitch = if (isNight) 4200.0 else 1650.0 + Random.nextDouble(1450.0)
        val pan = Random.nextDouble(-0.8, 0.8)
        var at = frame + (sampleRate * 0.05).toLong()
        synchronized(voices) {
            if (voices.size > 40) voices.clear()
            for (i in 0 until count) {
                val length = if (isNight) 0.059 else 0.108 + Random.nextDouble(0.09)
                val dur = (length * sampleRate).toInt()
                val hz = if (isNight) pitch else pitch * (0.9 + Random.nextDouble(0.22))
                val amp = if (isNight) 0.004 else 0.013
                voices += Voice(at, dur, hz, if (isNight) hz * 1.02 else hz * 1.3, if (isNight) hz else hz * 0.82, amp, pan)
                at += ((if (isNight) 0.085 else 0.24) * sampleRate).toLong()
            }
        }
    }

    private fun loop(t: AudioTrack) {
        val out = ShortArray(block * 2)
        while (active) {
            val dt = block.toDouble() / sampleRate
            // `setTargetAtTime(..., 0.5/0.9)` smoothing, evaluated per block.
            val aFast = 1.0 - exp(-dt / 0.5)
            val aSlow = 1.0 - exp(-dt / 0.9)
            val targetRain = if (weather == Weather.rain) 0.149 else 0.0
            val targetBreeze = if (weather == Weather.rain || weather == Weather.cloudy) 0.32 else 0.19
            rainGain += (targetRain - rainGain) * aFast
            breezeGain += (targetBreeze - breezeGain) * aSlow
            master += ((if (stopping) 0.0 else 0.6) - master) * (1.0 - exp(-dt / if (stopping) 0.12 else 0.4))
            if (stopping && master < 0.01) break

            // Three slow tide LFOs on the river band gain (0.18, 0.257, 0.52 Hz, depth 0.016).
            val seconds = frame.toDouble() / sampleRate
            val lfo = 0.016 * (sin(2 * PI * 0.18 * seconds) + sin(2 * PI * 0.257 * seconds) + sin(2 * PI * 0.52 * seconds))

            for (i in 0 until block) {
                val x = noise()
                val bed = master * (river.process(x) * (0.088 + lfo) + breeze.process(x) * breezeGain + rain.process(x) * rainGain)

                var toneL = 0.0
                var toneR = 0.0
                synchronized(voices) {
                    val it = voices.iterator()
                    while (it.hasNext()) {
                        val v = it.next()
                        val age = frame - v.startFrame
                        if (age < 0) continue
                        if (age >= v.durFrames) { it.remove(); continue }
                        val p = age.toDouble() / v.durFrames
                        val freq = if (p < 0.33) v.f0 + (v.fMid - v.f0) * (p / 0.33)
                        else v.fMid + (v.fEnd - v.fMid) * ((p - 0.33) / 0.67)
                        val phase = 2 * PI * freq * age / sampleRate
                        val env = if (p < 0.22) v.amp * (p / 0.22) else v.amp * exp(-(p - 0.22) * 7.0)
                        val tone = sin(phase) * env * master
                        val angle = (v.pan + 1.0) * PI / 4.0
                        toneL += tone * cos(angle)
                        toneR += tone * sin(angle)
                    }
                }
                out[i * 2] = clip(bed + toneL)
                out[i * 2 + 1] = clip(bed + toneR)
                frame++
            }
            runCatching { t.write(out, 0, out.size) }
        }
    }

    private fun clip(v: Double): Short = (v * 0.9).coerceIn(-1.0, 1.0).let { (it * Short.MAX_VALUE).toInt().toShort() }

    fun stop() {
        if (!active) return
        stopping = true
        active = false
        // Fade/release off the UI thread; the fade is short and the track is daemon-owned.
        Thread {
            try { worker?.join(420) } catch (_: InterruptedException) {}
            releaseQuietly()
        }.apply { isDaemon = true }.start()
    }

    private fun releaseQuietly() {
        runCatching { track?.pause() }
        runCatching { track?.flush() }
        runCatching { track?.stop() }
        runCatching { track?.release() }
        track = null
        synchronized(voices) { voices.clear() }
    }

    private class Voice(
        val startFrame: Long,
        val durFrames: Int,
        val f0: Double,
        val fMid: Double,
        val fEnd: Double,
        val amp: Double,
        val pan: Double,
    )

    /** Minimal RBJ biquad (low-pass / constant-0dB peak band-pass), like BiquadFilterNode. */
    private class Biquad(type: Type, f0: Double, q: Double, rate: Int) {
        enum class Type { LOWPASS, BANDPASS }
        private val b0: Double
        private val b1: Double
        private val b2: Double
        private val a1: Double
        private val a2: Double
        private var x1 = 0.0
        private var x2 = 0.0
        private var y1 = 0.0
        private var y2 = 0.0

        init {
            val omega = 2 * PI * f0 / rate
            val sinO = sin(omega)
            val cosO = cos(omega)
            val alpha = sinO / (2 * q)
            val a0: Double
            val nb0: Double
            val nb1: Double
            val nb2: Double
            val na1: Double
            val na2: Double
            when (type) {
                Type.LOWPASS -> {
                    nb0 = (1 - cosO) / 2; nb1 = 1 - cosO; nb2 = (1 - cosO) / 2
                    a0 = 1 + alpha; na1 = -2 * cosO; na2 = 1 - alpha
                }
                Type.BANDPASS -> {
                    nb0 = alpha; nb1 = 0.0; nb2 = -alpha
                    a0 = 1 + alpha; na1 = -2 * cosO; na2 = 1 - alpha
                }
            }
            b0 = nb0 / a0; b1 = nb1 / a0; b2 = nb2 / a0; a1 = na1 / a0; a2 = na2 / a0
        }

        fun process(x: Double): Double {
            val y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
            x2 = x1; x1 = x; y2 = y1; y1 = y
            return y
        }
    }
}

/**
 * Starts the synthesized soundscape only while the sound preference is on, the app is
 * unlocked and the lifecycle is RESUMED. Stops on background, lock or toggle-off, matching
 * the gating of `soundscape()` in src/lib/daylight.ts.
 */
@Composable
fun AmbienceEffect(app: Diary) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val engine = remember { AmbienceEngine() }
    DisposableEffect(Unit) {
        onDispose { engine.stop() }
    }
    LaunchedEffect(app.prefs.sound, app.locked, lifecycle) {
        if (!app.prefs.sound || app.locked) {
            engine.stop()
            return@LaunchedEffect
        }
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            engine.start()
            delay(850)
            while (true) {
                val moment = Moment.measure(app.now(), app.clockPrefs)
                val isNight = moment.skyHour < 5.75 || moment.skyHour > 18.25
                engine.setEnvironment(moment.weather, isNight)
                engine.birds()
                delay(if (isNight) 1500L else 4600L + Random.nextLong(0L, 5400L))
            }
        }
    }
}
