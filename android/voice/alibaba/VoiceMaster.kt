package com.xavieros.companion.alibaba

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * A small "mastering" chain for Xavier's voice, run on the phone over the raw
 * 16-bit mono PCM that Alibaba Cloud streams back.
 *
 *   1. High-pass at 70 Hz        removes rumble and DC
 *   2. Low shelf +3 dB at 160 Hz adds chest and depth
 *   3. Cut -2 dB at 350 Hz       clears the "boxy" mud a deep voice can get
 *   4. Presence +2 dB at 3.5 kHz keeps words clear on a phone speaker
 *   5. Compressor (3:1)          evens out loud and quiet words
 *   6. Soft limiter at -1 dBFS   stops clipping, so it can be loud and clean
 *
 * It is pure Kotlin with no Android classes, so it is the same on every phone
 * and can be tested on a computer. State carries across chunks, so feed every
 * chunk of one sentence through the same instance, and call reset() between
 * separate replies.
 */
class VoiceMaster(
    private val sampleRate: Int = 24000,
    var depthDb: Double = 3.0,
    var presenceDb: Double = 2.0,
    var outputGainDb: Double = 4.0,
) {
    private val highPass = Biquad.highPass(sampleRate, 70.0, 0.707)
    private var lowShelf = Biquad.lowShelf(sampleRate, 160.0, depthDb)
    private val mudCut = Biquad.peaking(sampleRate, 350.0, 1.0, -2.0)
    private var presence = Biquad.peaking(sampleRate, 3500.0, 0.9, presenceDb)

    // Compressor settings
    private val thresholdDb = -18.0
    private val ratio = 3.0
    private val attackCoef = exp(-1.0 / (0.005 * sampleRate))   // 5 ms
    private val releaseCoef = exp(-1.0 / (0.120 * sampleRate))  // 120 ms
    private var envelopeDb = -120.0

    /** Call after changing depthDb or presenceDb. */
    fun rebuild() {
        lowShelf = Biquad.lowShelf(sampleRate, 160.0, depthDb)
        presence = Biquad.peaking(sampleRate, 3500.0, 0.9, presenceDb)
    }

    fun reset() {
        highPass.reset(); lowShelf.reset(); mudCut.reset(); presence.reset()
        envelopeDb = -120.0
    }

    /** Processes [count] samples of [pcm] in place and returns their loudness (0..1) for lip sync. */
    fun process(pcm: ShortArray, count: Int = pcm.size): Float {
        val makeup = 10.0.pow(outputGainDb / 20.0)
        var sumSquares = 0.0
        for (i in 0 until count) {
            var x = pcm[i] / 32768.0
            x = highPass.run(x)
            x = lowShelf.run(x)
            x = mudCut.run(x)
            x = presence.run(x)

            // Compressor: follow the level in dB, reduce gain above the threshold.
            val levelDb = 20.0 * kotlin.math.log10(abs(x) + 1e-9)
            val coef = if (levelDb > envelopeDb) attackCoef else releaseCoef
            envelopeDb = coef * envelopeDb + (1 - coef) * levelDb
            val overDb = envelopeDb - thresholdDb
            val gainDb = if (overDb > 0) -overDb * (1 - 1 / ratio) else 0.0
            x *= 10.0.pow(gainDb / 20.0) * makeup

            // Soft limiter: smooth ceiling at about -1 dBFS, never hard clips.
            val ceiling = 0.89
            x = ceiling * tanh(x / ceiling)

            sumSquares += x * x
            pcm[i] = (x * 32767.0).toInt().coerceIn(-32768, 32767).toShort()
        }
        return if (count == 0) 0f else (sqrt(sumSquares / count) * 3.0).coerceAtMost(1.0).toFloat()
    }
}

/** RBJ audio-EQ-cookbook biquad filter. */
class Biquad private constructor(
    private val b0: Double, private val b1: Double, private val b2: Double,
    private val a1: Double, private val a2: Double,
) {
    private var x1 = 0.0; private var x2 = 0.0; private var y1 = 0.0; private var y2 = 0.0

    fun run(x: Double): Double {
        val y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
        x2 = x1; x1 = x; y2 = y1; y1 = y
        return y
    }

    fun reset() { x1 = 0.0; x2 = 0.0; y1 = 0.0; y2 = 0.0 }

    companion object {
        private fun make(b0: Double, b1: Double, b2: Double, a0: Double, a1: Double, a2: Double) =
            Biquad(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)

        fun highPass(fs: Int, f0: Double, q: Double): Biquad {
            val w = 2 * PI * f0 / fs; val alpha = sin(w) / (2 * q); val c = cos(w)
            return make((1 + c) / 2, -(1 + c), (1 + c) / 2, 1 + alpha, -2 * c, 1 - alpha)
        }

        fun peaking(fs: Int, f0: Double, q: Double, gainDb: Double): Biquad {
            val a = 10.0.pow(gainDb / 40); val w = 2 * PI * f0 / fs
            val alpha = sin(w) / (2 * q); val c = cos(w)
            return make(1 + alpha * a, -2 * c, 1 - alpha * a, 1 + alpha / a, -2 * c, 1 - alpha / a)
        }

        fun lowShelf(fs: Int, f0: Double, gainDb: Double): Biquad {
            val a = 10.0.pow(gainDb / 40); val w = 2 * PI * f0 / fs; val c = cos(w)
            val alpha = sin(w) / 2 * sqrt(2.0) // shelf slope 1
            val sa = 2 * sqrt(a) * alpha
            return make(
                a * ((a + 1) - (a - 1) * c + sa),
                2 * a * ((a - 1) - (a + 1) * c),
                a * ((a + 1) - (a - 1) * c - sa),
                (a + 1) + (a - 1) * c + sa,
                -2 * ((a - 1) + (a + 1) * c),
                (a + 1) + (a - 1) * c - sa,
            )
        }
    }
}
