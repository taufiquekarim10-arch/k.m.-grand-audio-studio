package com.example.audio

import kotlin.math.*

/**
 * Pure Kotlin biquad filter & frequency-response math shared by both the real-time DSP engine
 * and the interactive Compose EQ/Dynamics graphs so visual curves match actual audio filtering.
 */
class BiquadFilter {
    private var b0 = 1.0
    private var b1 = 0.0
    private var b2 = 0.0
    private var a1 = 0.0
    private var a2 = 0.0

    private var z1L = 0.0
    private var z2L = 0.0
    private var z1R = 0.0
    private var z2R = 0.0

    private var lastType: FilterType? = null
    private var lastFreq = -1f
    private var lastGain = -999f
    private var lastQ = -1f
    private var lastSr = -1

    fun configure(type: FilterType, freqHz: Float, gainDb: Float, q: Float, sampleRate: Int) {
        if (type == lastType && sampleRate == lastSr &&
            abs(freqHz - lastFreq) < 0.25f &&
            abs(gainDb - lastGain) < 0.02f &&
            abs(q - lastQ) < 0.01f
        ) {
            return
        }
        lastType = type
        lastFreq = freqHz
        lastGain = gainDb
        lastQ = q
        lastSr = sampleRate

        val sr = sampleRate.toDouble()
        val fc = freqHz.toDouble().coerceIn(20.0, sr * 0.44)
        val safeQ = q.toDouble().coerceIn(0.3, 10.0)
        val safeGain = gainDb.toDouble().coerceIn(-24.0, 24.0)
        val a = 10.0.pow(safeGain / 40.0)
        val omega = 2.0 * PI * fc / sr
        val sinW = sin(omega)
        val cosW = cos(omega)
        val alpha = sinW / (2.0 * safeQ)

        var rawB0 = 1.0
        var rawB1 = 0.0
        var rawB2 = 0.0
        var rawA0 = 1.0
        var rawA1 = 0.0
        var rawA2 = 0.0

        when (type) {
            FilterType.PEAK -> {
                rawB0 = 1.0 + alpha * a
                rawB1 = -2.0 * cosW
                rawB2 = 1.0 - alpha * a
                rawA0 = 1.0 + alpha / a
                rawA1 = -2.0 * cosW
                rawA2 = 1.0 - alpha / a
            }
            FilterType.LOW_SHELF -> {
                val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                rawB0 = a * ((a + 1.0) - (a - 1.0) * cosW + twoSqrtAAlpha)
                rawB1 = 2.0 * a * ((a - 1.0) - (a + 1.0) * cosW)
                rawB2 = a * ((a + 1.0) - (a - 1.0) * cosW - twoSqrtAAlpha)
                rawA0 = (a + 1.0) + (a - 1.0) * cosW + twoSqrtAAlpha
                rawA1 = -2.0 * ((a - 1.0) + (a + 1.0) * cosW)
                rawA2 = (a + 1.0) + (a - 1.0) * cosW - twoSqrtAAlpha
            }
            FilterType.HIGH_SHELF -> {
                val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                rawB0 = a * ((a + 1.0) + (a - 1.0) * cosW + twoSqrtAAlpha)
                rawB1 = -2.0 * a * ((a - 1.0) + (a + 1.0) * cosW)
                rawB2 = a * ((a + 1.0) + (a - 1.0) * cosW - twoSqrtAAlpha)
                rawA0 = (a + 1.0) - (a - 1.0) * cosW + twoSqrtAAlpha
                rawA1 = 2.0 * ((a - 1.0) - (a + 1.0) * cosW)
                rawA2 = (a + 1.0) - (a - 1.0) * cosW - twoSqrtAAlpha
            }
            FilterType.LOW_PASS -> {
                rawB0 = (1.0 - cosW) / 2.0
                rawB1 = 1.0 - cosW
                rawB2 = (1.0 - cosW) / 2.0
                rawA0 = 1.0 + alpha
                rawA1 = -2.0 * cosW
                rawA2 = 1.0 - alpha
            }
            FilterType.HIGH_PASS -> {
                rawB0 = (1.0 + cosW) / 2.0
                rawB1 = -(1.0 + cosW)
                rawB2 = (1.0 + cosW) / 2.0
                rawA0 = 1.0 + alpha
                rawA1 = -2.0 * cosW
                rawA2 = 1.0 - alpha
            }
            FilterType.BAND_PASS -> {
                rawB0 = alpha
                rawB1 = 0.0
                rawB2 = -alpha
                rawA0 = 1.0 + alpha
                rawA1 = -2.0 * cosW
                rawA2 = 1.0 - alpha
            }
        }

        if (abs(rawA0) < 1e-12) return
        b0 = rawB0 / rawA0
        b1 = rawB1 / rawA0
        b2 = rawB2 / rawA0
        a1 = rawA1 / rawA0
        a2 = rawA2 / rawA0
    }

    fun processMono(x: Float): Float {
        val xd = if (x.isFinite()) x.toDouble() else 0.0
        var y = b0 * xd + z1L
        z1L = b1 * xd - a1 * y + z2L
        z2L = b2 * xd - a2 * y
        if (!y.isFinite() || abs(y) < 1e-18) {
            y = 0.0; z1L = 0.0; z2L = 0.0
        }
        return y.toFloat()
    }

    fun processLeft(x: Float): Float {
        val xd = if (x.isFinite()) x.toDouble() else 0.0
        var y = b0 * xd + z1L
        z1L = b1 * xd - a1 * y + z2L
        z2L = b2 * xd - a2 * y
        if (!y.isFinite() || abs(y) < 1e-18) {
            y = 0.0; z1L = 0.0; z2L = 0.0
        }
        return y.toFloat()
    }

    fun processRight(x: Float): Float {
        val xd = if (x.isFinite()) x.toDouble() else 0.0
        var y = b0 * xd + z1R
        z1R = b1 * xd - a1 * y + z2R
        z2R = b2 * xd - a2 * y
        if (!y.isFinite() || abs(y) < 1e-18) {
            y = 0.0; z1R = 0.0; z2R = 0.0
        }
        return y.toFloat()
    }

    fun reset() {
        z1L = 0.0; z2L = 0.0; z1R = 0.0; z2R = 0.0
        lastType = null
    }

    fun magnitudeDb(freqHz: Float, sampleRate: Int): Float {
        val w = 2.0 * PI * freqHz.toDouble() / sampleRate.toDouble()
        val cosW = cos(w)
        val sinW = sin(w)
        val cos2W = cos(2.0 * w)
        val sin2W = sin(2.0 * w)

        val numRe = b0 + b1 * cosW + b2 * cos2W
        val numIm = -(b1 * sinW + b2 * sin2W)
        val denRe = 1.0 + a1 * cosW + a2 * cos2W
        val denIm = -(a1 * sinW + a2 * sin2W)

        val numMag = numRe * numRe + numIm * numIm
        val denMag = (denRe * denRe + denIm * denIm).coerceAtLeast(1e-12)
        val mag = sqrt(numMag / denMag).coerceAtLeast(1e-6)
        return (20.0 * log10(mag)).toFloat().coerceIn(-24f, 24f)
    }
}

object DspMath {
    private const val LN10_OVER_20 = 0.115129255f
    private const val SIN_LUT_SIZE = 2048
    private const val SIN_LUT_MASK = SIN_LUT_SIZE - 1
    private val SIN_LUT = FloatArray(SIN_LUT_SIZE) { i ->
        sin((2.0 * PI * i) / SIN_LUT_SIZE).toFloat()
    }
    private const val TWO_PI_INV = (1.0 / (2.0 * PI)).toFloat()

    /** Zero-allocation fast sine for real-time audio DSP loops (takes radians). */
    fun fastSinRad(rad: Double): Float {
        val norm = rad * (1.0 / (2.0 * PI))
        val idx = ((norm - floor(norm)) * SIN_LUT_SIZE).toInt() and SIN_LUT_MASK
        return SIN_LUT[idx]
    }

    /** Zero-allocation fast sine for normalized phase [0..1). */
    fun fastSinNorm(phase: Float): Float {
        val p = phase - floor(phase)
        return SIN_LUT[(p * SIN_LUT_SIZE).toInt() and SIN_LUT_MASK]
    }

    /** Zero-allocation fast cosine for normalized phase [0..1). */
    fun fastCosNorm(phase: Float): Float {
        val p = phase + 0.25f
        val wrapped = p - floor(p)
        return SIN_LUT[(wrapped * SIN_LUT_SIZE).toInt() and SIN_LUT_MASK]
    }

    fun fastSinRadF(rad: Float): Float {
        val norm = rad * TWO_PI_INV
        val p = norm - floor(norm)
        return SIN_LUT[(p * SIN_LUT_SIZE).toInt() and SIN_LUT_MASK]
    }

    fun dbToLin(db: Float): Float = exp(db.coerceIn(-90f, 36f) * LN10_OVER_20)
    fun linToDb(lin: Float): Float = if (lin <= 1e-6f) -100f else (20f * log10(lin))

    fun freqToNorm(freqHz: Float, minHz: Float = 20f, maxHz: Float = 20000f): Float {
        val f = freqHz.coerceIn(minHz, maxHz)
        return (ln(f / minHz) / ln(maxHz / minHz)).coerceIn(0f, 1f)
    }

    fun normToFreq(norm: Float, minHz: Float = 20f, maxHz: Float = 20000f): Float {
        val n = norm.coerceIn(0f, 1f)
        return minHz * (maxHz / minHz).pow(n)
    }

    fun evalBandsMagnitudeDb(bands: List<EqBand>, freqHz: Float, sampleRate: Int = 44100): Float {
        val probe = BiquadFilter()
        var total = 0f
        for (b in bands) {
            probe.configure(b.type, b.freqHz, b.gainDb, b.q, sampleRate)
            total += probe.magnitudeDb(freqHz, sampleRate)
        }
        return total.coerceIn(-22f, 22f)
    }

    fun evalCompressorOutputDb(
        inputDb: Float,
        thresholdDb: Float,
        ratio: Float,
        kneeDb: Float,
        makeupDb: Float
    ): Float {
        val r = ratio.coerceAtLeast(1f)
        val halfKnee = (kneeDb / 2f).coerceAtLeast(0.1f)
        val over = inputDb - thresholdDb
        val out = when {
            over <= -halfKnee -> inputDb
            over >= halfKnee -> thresholdDb + over / r
            else -> {
                val x = over + halfKnee
                inputDb + (1f / r - 1f) * (x * x) / (4f * halfKnee)
            }
        }
        return (out + makeupDb).coerceIn(-60f, 6f)
    }

    fun formatFreq(hz: Float): String = when {
        hz >= 1000f -> String.format("%.1fk", hz / 1000f)
        else -> "${hz.roundToInt()}"
    }

    fun nearestScaleRatio(freqHz: Float, rootNote: Int, enabledNotes: Set<Int>): Pair<Float, Int> {
        if (freqHz < 65f || freqHz > 1100f || enabledNotes.isEmpty()) return 1f to -1
        val midi = 69.0 + 12.0 * log2(freqHz / 440.0)
        var bestMidi = midi.roundToInt()
        var bestDist = 999.0
        val baseOctave = (midi.roundToInt() / 12) - 1
        for (oct in baseOctave..(baseOctave + 2)) {
            for (n in enabledNotes) {
                val candidate = oct * 12 + ((rootNote + n) % 12)
                val dist = abs(candidate - midi)
                if (dist < bestDist) {
                    bestDist = dist
                    bestMidi = candidate
                }
            }
        }
        val targetFreq = 440.0 * 2.0.pow((bestMidi - 69.0) / 12.0)
        val ratio = (targetFreq / freqHz).toFloat().coerceIn(0.65f, 1.55f)
        return ratio to ((bestMidi % 12 + 12) % 12)
    }
}
