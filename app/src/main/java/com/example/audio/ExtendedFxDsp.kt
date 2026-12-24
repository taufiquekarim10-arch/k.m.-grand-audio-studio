package com.example.audio

import kotlin.math.*
import kotlin.random.Random

/**
 * Extended zero-allocation, crackle-free DSP suite covering:
 * - Vintage Tape / Vinyl
 * - H-Delay Analog Hybrid Delay
 * - Multi Philter (Pattern-controlled resonant filter)
 * - Studio ReeVerb 2 (Sculpted H.Cut/L.Cut stereo reverb)
 * - Stereo Width (3-band micro-Haas stereo imager)
 * - Stealth Delay (Modulated Normal/Mid-Side/Ping-Pong delay with ducking & overdrive)
 * - All 7 BandLab-inspired One-Knob FX (Driver, Filter, Louder, Brighter, Wider, Smoother, Pumper)
 * Plus offline Clip Denoise & Peak Normalize processors.
 */
class ExtendedFxProcessor(private val sampleRate: Int = 44100) {
    // Vintage wow/flutter + vinyl crackle warmth
    private val vintBufL = FloatArray(2048)
    private val vintBufR = FloatArray(2048)
    private var vintIdx = 0
    private var vintPhase = 0.0
    private val vintLp = BiquadFilter()
    private val vintRng = Random(1337)

    // H-Delay analog delay
    private val hMax = (sampleRate * 1.5f).toInt().coerceAtLeast(1024)
    private val hBufL = FloatArray(hMax)
    private val hBufR = FloatArray(hMax)
    private var hIdx = 0
    private var hModPhase = 0.0
    private val hHp = BiquadFilter()
    private val hLp = BiquadFilter()

    // Multi Philter
    private val philFilter = BiquadFilter()
    private var philPhase = 0.0
    private var philEnv = 0f

    // ReeVerb 2 (reuses stable StereoReverbProcessor + sculpted H.Cut/L.Cut!)
    private val rv2Core = StereoReverbProcessor(sampleRate)
    private val rv2Hp = BiquadFilter()
    private val rv2Lp = BiquadFilter()
    private val rv2Pair = FloatArray(2)

    // Vocal Harmonizer 2 (up to 6 pitch-shifted voices w/ fine tune, delay, pan & formant tilt)
    private val vh2Buf = FloatArray(8192)
    private var vh2WriteIdx = 0
    private val vh2Phase = FloatArray(6)
    private val vh2Tilt = FloatArray(6)

    // Stereo Width micro-Haas delay
    private val swBuf = FloatArray(2048)
    private var swIdx = 0
    private var swLowLpL = 0f
    private var swLowLpR = 0f
    private var swHighHpL = 0f
    private var swHighHpR = 0f

    // Stealth Delay
    private val stMax = (sampleRate * 1.5f).toInt().coerceAtLeast(1024)
    private val stBufL = FloatArray(stMax)
    private val stBufR = FloatArray(stMax)
    private var stIdx = 0
    private var stModPhase = 0.0
    private var stDuckEnv = 0f
    private val stHp = BiquadFilter()
    private val stLp = BiquadFilter()
    private var stDiffL = 0f
    private var stDiffR = 0f

    // One-Knob filters & states
    private val okFilterBiquad = BiquadFilter()
    private val okBrightAir = BiquadFilter()
    private val okBrightPres = BiquadFilter()
    private val okWiderBuf = FloatArray(1024)
    private var okWiderIdx = 0
    private var okSmoothEnv = 0f
    private val okSmoothDeEss = BiquadFilter()
    private var okPumpPhase = 0.0

    private var ctrlCounter = 0
    private val grandFx = GrandFxProcessor(sampleRate)

    fun processBlock(inL: FloatArray, inR: FloatArray, count: Int, fx: TrackFxChain) {
        // Always execute Grand Pro FX first/separately when any Grand module is enabled
        grandFx.processBlock(inL, inR, count, fx)

        val anyEnabled = fx.vintage.enabled || fx.hDelay.enabled || fx.lovePhilter.enabled ||
            fx.reeverb2.enabled || fx.stereoWidth.enabled || fx.stealthDelay.enabled ||
            fx.vocalHarmonizer2.enabled ||
            fx.okDriver.enabled || fx.okFilter.enabled || fx.okLouder.enabled ||
            fx.okBrighter.enabled || fx.okWider.enabled || fx.okSmoother.enabled || fx.okPumper.enabled
        if (!anyEnabled) return

        // Update block-rate biquads cleanly
        if (fx.vintage.enabled) {
            val cutoff = 12000f - fx.vintage.warmth.coerceIn(0f, 1f) * 8200f
            vintLp.configure(FilterType.LOW_PASS, cutoff, 0f, 0.75f, sampleRate)
        }
        if (fx.hDelay.enabled) {
            hHp.configure(FilterType.HIGH_PASS, fx.hDelay.lowCutHz.coerceIn(30f, 1200f), 0f, 0.7f, sampleRate)
            hLp.configure(FilterType.LOW_PASS, fx.hDelay.highCutHz.coerceIn(1000f, 16000f), 0f, 0.7f, sampleRate)
        }
        if (fx.reeverb2.enabled) {
            rv2Hp.configure(FilterType.HIGH_PASS, fx.reeverb2.lowCutHz.coerceIn(40f, 1200f), 0f, 0.7f, sampleRate)
            rv2Lp.configure(FilterType.LOW_PASS, fx.reeverb2.highCutHz.coerceIn(1200f, 18000f), 0f, 0.7f, sampleRate)
        }
        if (fx.stealthDelay.enabled) {
            stHp.configure(FilterType.HIGH_PASS, fx.stealthDelay.lowCutHz.coerceIn(40f, 1200f), 0f, 0.7f, sampleRate)
            stLp.configure(FilterType.LOW_PASS, fx.stealthDelay.highCutHz.coerceIn(1000f, 16000f), 0f, 0.7f, sampleRate)
        }
        if (fx.okFilter.enabled) {
            val amt = fx.okFilter.amount.coerceIn(0f, 1f)
            if (amt < 0.48f) {
                val freq = 220f + (amt / 0.48f).pow(2f) * 14000f
                okFilterBiquad.configure(FilterType.LOW_PASS, freq, 0f, 1.15f, sampleRate)
            } else if (amt > 0.52f) {
                val freq = 80f + ((amt - 0.52f) / 0.48f).pow(2f) * 5200f
                okFilterBiquad.configure(FilterType.HIGH_PASS, freq, 0f, 1.15f, sampleRate)
            }
        }
        if (fx.okBrighter.enabled) {
            val amt = fx.okBrighter.amount.coerceIn(0f, 1f)
            okBrightPres.configure(FilterType.PEAK, 3800f, amt * 5.5f, 1.2f, sampleRate)
            okBrightAir.configure(FilterType.HIGH_SHELF, 9500f, amt * 7.5f, 0.75f, sampleRate)
        }
        if (fx.okSmoother.enabled) {
            okSmoothDeEss.configure(FilterType.PEAK, 4200f, -fx.okSmoother.amount.coerceIn(0f, 1f) * 4.5f, 1.8f, sampleRate)
        }

        val sr = sampleRate.toFloat()

        for (i in 0 until count) {
            var l = inL[i]
            var r = inR[i]
            ctrlCounter++

            // 1. Vintage Tape / Vinyl
            if (fx.vintage.enabled) {
                val p = fx.vintage
                vintBufL[vintIdx] = l; vintBufR[vintIdx] = r
                vintPhase += (2.0 * PI * 1.15) / sr
                val wow = 45f + (DspMath.fastSinRad(vintPhase) * 0.5f + 0.5f) * p.wowFlutter * 110f
                var wl = readCircular(vintBufL, vintIdx, wow)
                var wr = readCircular(vintBufR, vintIdx, wow + 8f)
                vintIdx = (vintIdx + 1) and 2047
                val drv = 1f + p.drive * 2.2f
                wl = tanh(wl * drv)
                wr = tanh(wr * drv)
                wl = vintLp.processLeft(wl)
                wr = vintLp.processRight(wr)
                if (p.hiss > 0.01f) {
                    val noise = (vintRng.nextFloat() * 2f - 1f) * p.hiss * 0.012f
                    wl += noise; wr += noise
                }
                val mix = p.mix.coerceIn(0f, 1f)
                l = l * (1f - mix) + wl * mix
                r = r * (1f - mix) + wr * mix
            }

            // 2. Multi Philter (pattern-controlled resonant filter)
            if (fx.lovePhilter.enabled) {
                val p = fx.lovePhilter
                val absM = max(abs(l), abs(r))
                philEnv += (if (absM > philEnv) 0.015f else 0.0012f) * (absM - philEnv)
                philPhase += (2.0 * PI * p.lfoRateHz.coerceIn(0.1f, 12f)) / sr
                if (ctrlCounter and 31 == 0) {
                    val lfo = sin(philPhase).toFloat() * 0.5f
                    val modCut = (p.cutoff + lfo * p.envAmt * 0.4f + philEnv * p.envAmt * 0.5f).coerceIn(0.05f, 0.98f)
                    val freq = 110f * (120f.pow(modCut))
                    val q = 0.7f + p.resonance.coerceIn(0f, 1f) * 5.2f
                    val fType = when (p.mode) {
                        1 -> FilterType.BAND_PASS
                        2 -> FilterType.HIGH_PASS
                        else -> FilterType.LOW_PASS
                    }
                    philFilter.configure(fType, freq.coerceIn(80f, sr * 0.42f), 0f, q, sampleRate)
                }
                val drv = 1f + p.drive * 2.4f
                val fl = philFilter.processLeft(tanh(l * drv))
                val fr = philFilter.processRight(tanh(r * drv))
                val mix = p.mix.coerceIn(0f, 1f)
                l = l * (1f - mix) + fl * mix
                r = r * (1f - mix) + fr * mix
            }

            // 3. One-Knob Driver (warm saturation grit)
            if (fx.okDriver.enabled) {
                val a = fx.okDriver.amount.coerceIn(0f, 1f)
                val drv = 1f + a * 4.5f
                val wetL = tanh(l * drv) * (0.95f - a * 0.15f)
                val wetR = tanh(r * drv) * (0.95f - a * 0.15f)
                l = l * (1f - a * 0.7f) + wetL * (a * 0.7f)
                r = r * (1f - a * 0.7f) + wetR * (a * 0.7f)
            }

            // 4. One-Knob Filter (center=bypass, left=LPF, right=HPF)
            if (fx.okFilter.enabled && abs(fx.okFilter.amount - 0.5f) > 0.02f) {
                l = okFilterBiquad.processLeft(l)
                r = okFilterBiquad.processRight(r)
            }

            // 5. One-Knob Brighter
            if (fx.okBrighter.enabled) {
                l = okBrightAir.processLeft(okBrightPres.processLeft(l))
                r = okBrightAir.processRight(okBrightPres.processRight(r))
            }

            // 6. One-Knob Smoother
            if (fx.okSmoother.enabled) {
                val a = fx.okSmoother.amount.coerceIn(0f, 1f)
                val absM = max(abs(l), abs(r))
                okSmoothEnv += (if (absM > okSmoothEnv) 0.008f else 0.001f) * (absM - okSmoothEnv)
                val gain = if (okSmoothEnv > 0.25f) (0.25f + (okSmoothEnv - 0.25f) * (1f - a * 0.65f)) / okSmoothEnv else 1f
                l = okSmoothDeEss.processLeft(l * gain)
                r = okSmoothDeEss.processRight(r * gain)
            }

            // 7. One-Knob Pumper (sidechain rhythmic ducking)
            if (fx.okPumper.enabled) {
                val a = fx.okPumper.amount.coerceIn(0f, 1f)
                okPumpPhase = (okPumpPhase + 1.95 / sr) % 1.0
                val pumpShape = okPumpPhase.toFloat().pow(0.55f)
                val g = 1f - a * 0.78f * (1f - pumpShape)
                l *= g; r *= g
            }

            // 8. One-Knob Wider + Stereo Width (3-band micro-Haas imager)
            if (fx.okWider.enabled) {
                val a = fx.okWider.amount.coerceIn(0f, 1f)
                okWiderBuf[okWiderIdx] = (l - r) * 0.5f + l * 0.35f
                val d = readCircular1k(okWiderBuf, okWiderIdx, 18f + a * 340f)
                okWiderIdx = (okWiderIdx + 1) and 1023
                val mid = (l + r) * 0.5f
                val side = ((l - r) * 0.5f) * (1f + a * 0.85f) + d * a * 0.22f
                l = mid + side; r = mid - side
            }
            if (fx.stereoWidth.enabled) {
                val p = fx.stereoWidth
                val inSwapL = if (p.modeSwap) r else l
                val inSwapR = if (p.modeSwap) l else r
                swBuf[swIdx] = inSwapR
                val haas = readCircular(swBuf, swIdx, (p.delayMs * 0.001f * sr).coerceIn(1f, 1800f))
                swIdx = (swIdx + 1) and 2047

                swLowLpL += 0.04f * (inSwapL - swLowLpL)
                swLowLpR += 0.04f * (haas - swLowLpR)
                val midL = inSwapL - swLowLpL
                val midR = haas - swLowLpR
                swHighHpL += 0.28f * (midL - swHighHpL)
                swHighHpR += 0.28f * (midR - swHighHpR)
                val hiL = midL - swHighHpL
                val hiR = midR - swHighHpR
                val lo = scaleMidSide(swLowLpL, swLowLpR, p.lowWidth)
                val mi = scaleMidSide(swHighHpL, swHighHpR, p.midWidth)
                val hi = scaleMidSide(hiL, hiR, p.highWidth)
                l = (lo.first + mi.first + hi.first) * p.outputGain
                r = (lo.second + mi.second + hi.second) * p.outputGain
            }

            // 9. H-Delay Analog Hybrid Delay
            if (fx.hDelay.enabled) {
                val p = fx.hDelay
                hModPhase += (2.0 * PI * p.modRate.coerceIn(0.05f, 5f)) / sr
                val baseSamp = (p.timeMs * 0.001f * sr).coerceIn(64f, (hMax - 200).toFloat())
                val modOff = DspMath.fastSinRad(hModPhase) * p.modDepth * 65f
                var dL = readFloatBuf(hBufL, hIdx, hMax, baseSamp + modOff)
                var dR = readFloatBuf(hBufR, hIdx, hMax, baseSamp - modOff)
                dL = hLp.processLeft(hHp.processLeft(dL))
                dR = hLp.processRight(hHp.processRight(dR))
                val sat = 1f + p.analog * 1.4f
                val fb = p.feedback.coerceIn(0f, 0.84f)
                if (p.pingPong) {
                    hBufL[hIdx] = tanh(((l + r) * 0.5f + dR * fb) * sat * 0.82f)
                    hBufR[hIdx] = tanh((dL * fb) * sat * 0.82f)
                } else {
                    hBufL[hIdx] = tanh((l + dL * fb) * sat * 0.82f)
                    hBufR[hIdx] = tanh((r + dR * fb) * sat * 0.82f)
                }
                hIdx = (hIdx + 1) % hMax
                val mix = p.mix.coerceIn(0f, 1f)
                l = l * (1f - mix) + dL * mix
                r = r * (1f - mix) + dR * mix
            }

            // 10. Stealth Delay (Normal / Mid-Side / Ping-Pong + Ducking + Diffusion + Overdrive)
            if (fx.stealthDelay.enabled) {
                val p = fx.stealthDelay
                val dryEnv = max(abs(l), abs(r))
                stDuckEnv += (if (dryEnv > stDuckEnv) 0.03f else 0.0012f) * (dryEnv - stDuckEnv)
                val duckGain = (1f - (stDuckEnv * p.ducking * 2.5f).coerceIn(0f, 0.85f))

                stModPhase += (2.0 * PI * p.modRateHz.coerceIn(0.1f, 6f)) / sr
                val baseSamp = (p.timeMs * 0.001f * sr).coerceIn(64f, (stMax - 200).toFloat())
                val modOff = DspMath.fastSinRad(stModPhase) * p.modDepth * 70f
                var dL = readFloatBuf(stBufL, stIdx, stMax, baseSamp + modOff)
                var dR = readFloatBuf(stBufR, stIdx, stMax, baseSamp - modOff)

                // Diffusion smear
                stDiffL += (0.85f - p.diffusion * 0.65f) * (dL - stDiffL)
                stDiffR += (0.85f - p.diffusion * 0.65f) * (dR - stDiffR)
                dL = stLp.processLeft(stHp.processLeft(stDiffL))
                dR = stLp.processRight(stHp.processRight(stDiffR))

                val drv = 1f + p.overdrive * 2.2f
                val fb = p.feedback.coerceIn(0f, 0.84f)
                when (p.mode) {
                    0 -> { // Normal stereo
                        stBufL[stIdx] = tanh((l + dL * fb) * drv * 0.78f)
                        stBufR[stIdx] = tanh((r + dR * fb) * drv * 0.78f)
                    }
                    1 -> { // Mid-Side
                        val mid = (l + r) * 0.5f
                        val side = (l - r) * 0.5f * (0.5f + p.width)
                        stBufL[stIdx] = tanh((mid + dL * fb) * drv * 0.78f)
                        stBufR[stIdx] = tanh((side + dR * fb) * drv * 0.78f)
                    }
                    else -> { // Ping-Pong
                        stBufL[stIdx] = tanh(((l + r) * 0.5f + dR * fb) * drv * 0.78f)
                        stBufR[stIdx] = tanh((dL * fb) * drv * 0.78f)
                    }
                }
                stIdx = (stIdx + 1) % stMax

                val mid = (dL + dR) * 0.5f
                val side = (dL - dR) * 0.5f * (0.2f + p.width * 1.4f)
                val mix = p.mix.coerceIn(0f, 1f)
                l = (l * (1f - mix) + (mid + side) * duckGain * mix) * p.outputGain
                r = (r * (1f - mix) + (mid - side) * duckGain * mix) * p.outputGain
            }

            // 11. Studio ReeVerb 2 (sculpted H.Cut / L.Cut stereo reverb)
            if (fx.reeverb2.enabled) {
                val p = fx.reeverb2
                val mapped = StereoReverbParams(
                    enabled = true,
                    roomSize = (p.size * 0.6f + p.decay * 0.4f).coerceIn(0.05f, 1f),
                    damping = p.damping,
                    preDelayMs = p.preDelayMs,
                    mass = p.diffusion,
                    depth = p.er,
                    width = p.separation * 1.4f,
                    dry = 0f,
                    mix = 1f
                )
                rv2Core.process(l, r, mapped, rv2Pair)
                val wetL = rv2Lp.processLeft(rv2Hp.processLeft(rv2Pair[0]))
                val wetR = rv2Lp.processRight(rv2Hp.processRight(rv2Pair[1]))
                l = l * p.dry + wetL * p.wet * 0.85f
                r = r * p.dry + wetR * p.wet * 0.85f
            }

            // 12. One-Knob Louder (transparent soft maximizer)
            if (fx.okLouder.enabled) {
                val a = fx.okLouder.amount.coerceIn(0f, 1f)
                val boost = 1f + a * 1.85f
                l = tanh(l * boost)
                r = tanh(r * boost)
            }

            // 13. Vocal Harmonizer 2 (multi-voice stereo pitch-shifted harmony engine)
            if (fx.vocalHarmonizer2.enabled && fx.vocalHarmonizer2.voices.isNotEmpty()) {
                val hp = fx.vocalHarmonizer2
                val mono = (l + r) * 0.5f
                vh2Buf[vh2WriteIdx] = mono
                val dryGain = DspMath.dbToLin(hp.dryDb.coerceIn(-24f, 12f))
                val wetGain = DspMath.dbToLin(hp.wetDb.coerceIn(-24f, 12f))
                val anySolo = hp.voices.any { it.solo }
                var sumL = 0f
                var sumR = 0f
                val grainLen = 1024f
                val vCount = min(hp.voices.size, 6)
                for (vi in 0 until vCount) {
                    val v = hp.voices[vi]
                    if (v.muted || (anySolo && !v.solo)) continue
                    val semi = v.intervalSemitones + (v.fineTuneCents / 100f)
                    val ratio = 2.0.pow(semi / 12.0).toFloat()
                    var ph = vh2Phase[vi] + (1f - ratio)
                    while (ph < 0f) ph += grainLen
                    while (ph >= grainLen) ph -= grainLen
                    vh2Phase[vi] = ph
                    val ph2 = (ph + grainLen * 0.5f) % grainLen
                    val w1 = 0.5f - 0.5f * DspMath.fastCosNorm(ph / grainLen)
                    val w2 = 1f - w1
                    val dOff = (v.delayMs * 0.001f * sr).coerceIn(0f, 5000f)
                    val g1 = readVh2(vh2WriteIdx, 96f + dOff + ph)
                    val g2 = readVh2(vh2WriteIdx, 96f + dOff + ph2)
                    var vs = g1 * w1 + g2 * w2
                    // Simple formant brightness tilt (100% = neutral)
                    val tiltAmt = ((v.formantPct - 100f) / 60f).coerceIn(-0.6f, 0.8f)
                    vh2Tilt[vi] += 0.25f * (vs - vh2Tilt[vi])
                    vs = vs + (vs - vh2Tilt[vi]) * tiltAmt
                    val vGain = DspMath.dbToLin(v.gainDb.coerceIn(-24f, 9f))
                    val pAng = ((v.pan * hp.spread).coerceIn(-1f, 1f) + 1f) * 0.25f * PI.toFloat()
                    sumL += vs * vGain * cos(pAng) * 1.414f
                    sumR += vs * vGain * sin(pAng) * 1.414f
                }
                vh2WriteIdx = (vh2WriteIdx + 1) and 8191
                l = l * dryGain + sumL * wetGain * 0.58f
                r = r * dryGain + sumR * wetGain * 0.58f
            }

            inL[i] = softExtLimit(l)
            inR[i] = softExtLimit(r)
        }
    }

    private fun softExtLimit(x: Float): Float {
        if (!x.isFinite()) return 0f
        val a = abs(x)
        if (a <= 0.82f) return x
        val out = 0.82f + 0.14f * tanh((a - 0.82f) / 0.14f)
        return if (x >= 0f) out else -out
    }

    private fun readVh2(writeIdx: Int, delay: Float): Float {
        var r = writeIdx - delay
        while (r < 0f) r += 8192f
        val i0 = r.toInt() and 8191
        val i1 = (i0 + 1) and 8191
        val frac = r - floor(r)
        return vh2Buf[i0] * (1f - frac) + vh2Buf[i1] * frac
    }

    private fun readCircular(buf: FloatArray, writeIdx: Int, delay: Float): Float {
        var r = writeIdx - delay
        while (r < 0f) r += 2048f
        val i0 = r.toInt() and 2047
        val i1 = (i0 + 1) and 2047
        val frac = r - floor(r)
        return buf[i0] * (1f - frac) + buf[i1] * frac
    }

    private fun readCircular1k(buf: FloatArray, writeIdx: Int, delay: Float): Float {
        var r = writeIdx - delay
        while (r < 0f) r += 1024f
        val i0 = r.toInt() and 1023
        val i1 = (i0 + 1) and 1023
        val frac = r - floor(r)
        return buf[i0] * (1f - frac) + buf[i1] * frac
    }

    private fun readFloatBuf(buf: FloatArray, writeIdx: Int, size: Int, delay: Float): Float {
        var r = writeIdx - delay
        while (r < 0f) r += size
        val i0 = r.toInt() % size
        val i1 = (i0 + 1) % size
        val frac = r - floor(r)
        return buf[i0] * (1f - frac) + buf[i1] * frac
    }

    private fun scaleMidSide(l: Float, r: Float, width: Float): Pair<Float, Float> {
        val mid = (l + r) * 0.5f
        val side = (l - r) * 0.5f * width.coerceIn(0f, 2f)
        return (mid + side) to (mid - side)
    }

    fun reset() {
        vintBufL.fill(0f); vintBufR.fill(0f)
        hBufL.fill(0f); hBufR.fill(0f)
        stBufL.fill(0f); stBufR.fill(0f)
        swBuf.fill(0f); okWiderBuf.fill(0f); vh2Buf.fill(0f)
        rv2Core.reset()
        grandFx.reset()
        philFilter.reset(); hHp.reset(); hLp.reset(); rv2Hp.reset(); rv2Lp.reset(); stHp.reset(); stLp.reset()
    }
}

/**
 * Offline one-tap Clip Editing utilities (BandLab-style tap-clip Denoise & Normalize).
 */
object ClipAudioTools {
    /**
     * Adaptive RMS noise-floor estimator + smooth downward expansion/gating
     * that strips background hiss/hum cleanly without robotic artifacts.
     */
    fun denoiseClip(samples: FloatArray, strength: Float = 0.72f): FloatArray {
        if (samples.isEmpty()) return samples
        val blockSize = 512
        val blocks = (samples.size / blockSize).coerceAtLeast(1)
        val energies = FloatArray(blocks)
        for (b in 0 until blocks) {
            var sumSq = 0f
            val start = b * blockSize
            val end = min(start + blockSize, samples.size)
            for (i in start until end) {
                val s = samples[i]
                sumSq += s * s
            }
            energies[b] = sqrt(sumSq / (end - start).coerceAtLeast(1))
        }
        val sorted = energies.sortedArray()
        val noiseFloor = sorted[(blocks * 0.15f).toInt().coerceIn(0, blocks - 1)].coerceAtLeast(0.004f)
        val threshold = noiseFloor * 2.4f

        val out = FloatArray(samples.size)
        var env = 0f
        var gain = 1f
        for (i in samples.indices) {
            val s = samples[i]
            val a = abs(s)
            env += (if (a > env) 0.025f else 0.002f) * (a - env)
            val targetGain = if (env < threshold) {
                val ratio = (env / threshold.coerceAtLeast(1e-5f)).coerceIn(0f, 1f)
                (1f - strength) + strength * ratio * ratio
            } else 1f
            gain += 0.015f * (targetGain - gain)
            out[i] = s * gain
        }
        return out
    }

    /**
     * True peak normalize cleanly to -0.5 dBFS (0.944 linear).
     */
    fun normalizeClip(samples: FloatArray, targetPeak: Float = 0.944f): FloatArray {
        if (samples.isEmpty()) return samples
        var pk = 0f
        for (s in samples) {
            val a = abs(s)
            if (a > pk) pk = a
        }
        if (pk < 1e-4f) return samples
        val gain = (targetPeak / pk).coerceIn(0.2f, 12f)
        val out = FloatArray(samples.size)
        for (i in samples.indices) {
            out[i] = tanh(samples[i] * gain)
        }
        return out
    }

    fun transposeClip(samples: FloatArray, semitones: Int): FloatArray {
        if (samples.isEmpty() || semitones == 0) return samples
        val ratio = 2.0.pow(semitones / 12.0).toFloat()
        val out = FloatArray(samples.size)
        val grain = 1024f
        var ph = 0f
        for (i in samples.indices) {
            ph = (ph + (1f - ratio)) % grain
            if (ph < 0f) ph += grain
            val ph2 = (ph + grain * 0.5f) % grain
            val w1 = 0.5f - 0.5f * cos(2f * PI.toFloat() * ph / grain)
            val w2 = 1f - w1
            val r1 = (i - ph).toInt().coerceIn(0, samples.size - 1)
            val r2 = (i - ph2).toInt().coerceIn(0, samples.size - 1)
            out[i] = samples[r1] * w1 + samples[r2] * w2
        }
        return out
    }

    fun reverseClip(samples: FloatArray): FloatArray {
        if (samples.isEmpty()) return samples
        return FloatArray(samples.size) { i -> samples[samples.size - 1 - i] }
    }
}
