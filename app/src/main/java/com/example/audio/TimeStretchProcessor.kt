package com.example.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Pitch-preserving WSOLA (Waveform Similarity Overlap-Add) time-stretcher.
 * Keeps vocal & instrument pitch 100% locked when stretching clips longer or shorter
 * across all three algorithms: PRO, EFFICIENT, and MOBILE.
 */
object TimeStretchProcessor {
    private data class CacheKey(
        val clipId: String,
        val sampleCount: Int,
        val sampleRate: Int,
        val ratioQuantized: Int,
        val algo: StretchAlgorithm,
        val reversed: Boolean
    )

    private val cacheLock = Any()
    private val cache = object : LinkedHashMap<CacheKey, FloatArray>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<CacheKey, FloatArray>?): Boolean {
            return size > 6
        }
    }

    /**
     * Returns pitch-preserved time-stretched samples for the given clip and algorithm.
     * When stretchRatio is ~1.0, returns original clip.samples directly with zero overhead.
     */
    fun getStretchedSamples(
        clip: AudioClip,
        algo: StretchAlgorithm
    ): FloatArray {
        val ratio = clip.stretchRatio.coerceIn(0.4f, 3.0f)
        if (abs(ratio - 1.0f) < 0.01f || clip.samples.size < 1024) {
            return clip.samples
        }

        val key = CacheKey(
            clipId = clip.id,
            sampleCount = clip.samples.size,
            sampleRate = clip.sampleRate,
            ratioQuantized = (ratio * 200f).roundToInt(),
            algo = algo,
            reversed = clip.reversed
        )

        synchronized(cacheLock) {
            cache[key]?.let { return it }
        }

        val src = if (clip.reversed) {
            FloatArray(clip.samples.size) { i -> clip.samples[clip.samples.lastIndex - i] }
        } else {
            clip.samples
        }

        val stretched = wsolaStretch(src, clip.sampleRate.coerceAtLeast(8000), ratio, algo)

        synchronized(cacheLock) {
            cache[key] = stretched
        }
        return stretched
    }

    fun clearCacheForClip(clipId: String) {
        synchronized(cacheLock) {
            val it = cache.entries.iterator()
            while (it.hasNext()) {
                if (it.next().key.clipId == clipId) it.remove()
            }
        }
    }

    private fun wsolaStretch(
        input: FloatArray,
        sampleRate: Int,
        stretchRatio: Float,
        algo: StretchAlgorithm
    ): FloatArray {
        val inLen = input.size
        val outLen = (inLen * stretchRatio.toDouble()).toInt().coerceIn(512, inLen * 4)

        val winMs: Float
        val searchMs: Float
        val corrStride: Int
        when (algo) {
            StretchAlgorithm.PRO -> {
                winMs = 56f
                searchMs = 14f
                corrStride = 2
            }
            StretchAlgorithm.EFFICIENT -> {
                winMs = 44f
                searchMs = 10f
                corrStride = 4
            }
            StretchAlgorithm.MOBILE -> {
                winMs = 34f
                searchMs = 6f
                corrStride = 6
            }
        }

        // Window size must be even so synthesis hop = winSize / 2 gives exact 1.0 COLA sum
        var winSize = ((sampleRate * winMs) / 1000f).toInt().coerceIn(256, 4096)
        if (winSize % 2 != 0) winSize += 1
        val hopOut = winSize / 2
        val searchRadius = ((sampleRate * searchMs) / 1000f).toInt().coerceIn(32, winSize / 2)

        // Precompute periodic Hann window (sums cleanly to 1.0 with 50% overlap)
        val window = FloatArray(winSize) { i ->
            (0.5 * (1.0 - cos((2.0 * PI * i) / winSize))).toFloat()
        }

        val output = FloatArray(outLen + winSize)
        val norm = FloatArray(outLen + winSize)

        val analysisStep = hopOut.toDouble() / stretchRatio.toDouble()
        val refTail = FloatArray(hopOut)

        // Copy first grain cleanly
        val firstCopy = min(winSize, inLen)
        for (i in 0 until firstCopy) {
            val w = window[i]
            output[i] += input[i] * w
            norm[i] += w
        }

        var prevBestIn = 0
        var outPos = hopOut
        var frameIdx = 1

        while (outPos < outLen) {
            val nominalIn = (frameIdx * analysisStep).toInt()
            if (nominalIn >= inLen - 1) break

            // Natural continuation after previous grain forms the phase-alignment template
            val natStart = prevBestIn + hopOut
            var hasRef = false
            if (natStart >= 0 && natStart + hopOut <= inLen) {
                for (i in 0 until hopOut) {
                    refTail[i] = input[natStart + i]
                }
                hasRef = true
            }

            // Find best-matching offset within [nominalIn - searchRadius, nominalIn + searchRadius]
            var bestOffset = 0
            if (hasRef) {
                var bestScore = Float.NEGATIVE_INFINITY
                val minOff = max(-searchRadius, -nominalIn)
                val maxOff = min(searchRadius, inLen - winSize - nominalIn)
                val corrStep = max(1, corrStride)
                val offStep = when (algo) {
                    StretchAlgorithm.PRO -> 1
                    StretchAlgorithm.EFFICIENT -> 2
                    StretchAlgorithm.MOBILE -> 4
                }

                if (minOff <= maxOff) {
                    var off = minOff
                    while (off <= maxOff) {
                        val candStart = nominalIn + off
                        var dot = 0f
                        var eRef = 0f
                        var eCand = 0f
                        var i = 0
                        while (i < hopOut) {
                            val r = refTail[i]
                            val c = input[candStart + i]
                            dot += r * c
                            eRef += r * r
                            eCand += c * c
                            i += corrStep
                        }
                        val denom = sqrt((eRef * eCand).toDouble()).toFloat() + 1e-6f
                        val score = dot / denom
                        if (score > bestScore) {
                            bestScore = score
                            bestOffset = off
                        }
                        off += offStep
                    }
                }
            }

            val bestIn = (nominalIn + bestOffset).coerceIn(0, (inLen - 1).coerceAtLeast(0))
            prevBestIn = bestIn

            val copyLen = min(winSize, inLen - bestIn)
            for (i in 0 until copyLen) {
                val w = window[i]
                val oi = outPos + i
                if (oi < output.size) {
                    output[oi] += input[bestIn + i] * w
                    norm[oi] += w
                }
            }

            outPos += hopOut
            frameIdx++
        }

        // Normalize overlap sum and softly clamp to avoid any floating-point overshoot
        val result = FloatArray(outLen)
        for (i in 0 until outLen) {
            val n = norm[i]
            val s = if (n > 0.001f) output[i] / n else output[i]
            result[i] = s.coerceIn(-1.0f, 1.0f)
        }
        return result
    }
}
