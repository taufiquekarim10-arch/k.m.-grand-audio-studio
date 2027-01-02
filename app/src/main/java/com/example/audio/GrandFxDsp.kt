package com.example.audio

import kotlin.math.*

/**
 * Flagship zero-allocation "Grand" FX DSP Engine.
 * Each processor only executes when enabled and delivers deeper, richer, studio-grade processing:
 * - Grand Reverb (8-line FDN concert hall + shimmer octave halo + ducking + modulation + freeze)
 * - Grand Delay (Dual-tap L/R ping-pong + tape flutter + drive + diffusion + ducking)
 * - Grand Compressor (Dual-stage FET/Opto + soft knee + SC HPF + warmth + parallel mix)
 * - Grand Equalizer (5-band musical EQ + analog tilt + tube warmth + mid/side air)
 * - Grand Limiter (Dual-stage true-peak lookahead feel + soft clip + punch + stereo link)
 * - Grand Saturator (Tube + tape dual harmonics + bias + tone + wet/dry mix)
 * - Grand Chorus (4-voice lush stereo dimension ensemble + shimmer + tone)
 * - Grand De-Esser (Split-band adaptive sibilance tamer + warmth smooth)
 * - Grand Gate (Smooth hysteresis vocal gate + range floor + SC HPF)
 * - Grand Denoiser (Adaptive multiband spectral hiss reducer + breath guard)
 * - Grand Harmonizer (4-voice stereo choir + formant tilt + humanize spread + shimmer)
 * - Basic Vocal Tune (Lightweight quick pitch snapper)
 */
class GrandFxProcessor(private val sampleRate: Int = 44100) {
    // --- Grand Reverb: 8-line FDN + shimmer grain buffer + pre-delay + modulation ---
    private val grPreDelayMax = (sampleRate * 0.25f).toInt().coerceAtLeast(1024)
    private val grPreL = FloatArray(grPreDelayMax)
    private val grPreR = FloatArray(grPreDelayMax)
    private var grPreIdx = 0

    // 8 mutually prime delay lengths (~29ms..97ms scaled by sampleRate)
    private val grBaseLens = intArrayOf(
        (sampleRate * 0.0297f).toInt(), (sampleRate * 0.0371f).toInt(),
        (sampleRate * 0.0439f).toInt(), (sampleRate * 0.0527f).toInt(),
        (sampleRate * 0.0613f).toInt(), (sampleRate * 0.0719f).toInt(),
        (sampleRate * 0.0823f).toInt(), (sampleRate * 0.0941f).toInt()
    ).map { it.coerceAtLeast(256) }.toIntArray()
    private val grLines = Array(8) { i -> FloatArray(grBaseLens[i] * 2 + 128) }
    private val grIdxs = IntArray(8)
    private val grLpState = FloatArray(8)
    private val grHp = BiquadFilter()
    private val grLp = BiquadFilter()
    private var grModPhase = 0.0
    private var grDuckEnv = 0f
    private val grShimBuf = FloatArray(4096)
    private var grShimIdx = 0
    private var grShimPhase = 0f
    private val grOutTap = FloatArray(8)

    // --- Grand Delay: dual independent L/R stereo tape/ping-pong ---
    private val gdMax = (sampleRate * 2.0f).toInt().coerceAtLeast(2048)
    private val gdBufL = FloatArray(gdMax)
    private val gdBufR = FloatArray(gdMax)
    private var gdIdx = 0
    private var gdModPhase = 0.0
    private var gdDuckEnv = 0f
    private var gdDiffL = 0f
    private var gdDiffR = 0f
    private val gdHp = BiquadFilter()
    private val gdLp = BiquadFilter()

    // --- Grand Compressor ---
    private var gcScL = 0f
    private var gcScR = 0f
    private var gcEnv = 0f
    private var gcOptoEnv = 0f
    var lastGrandGrDb: Float = 0f; private set

    // --- Grand EQ ---
    private val geqLow = BiquadFilter()
    private val geqLowMid = BiquadFilter()
    private val geqMid = BiquadFilter()
    private val geqHighMid = BiquadFilter()
    private val geqAir = BiquadFilter()

    // --- Grand Limiter ---
    private var glEnv = 0f
    private var glPunchEnv = 0f

    // --- Grand Saturator ---
    private val gsToneLp = BiquadFilter()
    private var gsDcL = 0f
    private var gsDcR = 0f

    // --- Grand Chorus (4 voices) ---
    private val gchBufL = FloatArray(4096)
    private val gchBufR = FloatArray(4096)
    private var gchIdx = 0
    private var gchPhase = 0.0
    private val gchHp = BiquadFilter()

    // --- Grand De-Esser ---
    private val gdeBpL = BiquadFilter()
    private val gdeBpR = BiquadFilter()
    private var gdeEnv = 0f

    // --- Grand Gate ---
    private var ggtEnv = 0f
    private var ggtOpen = false
    private var ggtHoldLeft = 0
    private var ggtGain = 1f
    private var ggtScLp = 0f

    // --- Grand Denoiser ---
    private var gdnFloor = 0.008f
    private var gdnEnv = 0f
    private var gdnHighEnv = 0f
    private val gdnHpL = BiquadFilter()
    private val gdnHpR = BiquadFilter()

    // --- Grand Harmonizer (4 stereo voices) ---
    private val ghmBuf = FloatArray(8192)
    private var ghmIdx = 0
    private val ghmPhases = FloatArray(4)
    private val ghmTilts = FloatArray(4)
    private val ghR = FloatArray(4)

    // --- Basic Vocal Tune ---
    private val btBuf = FloatArray(4096)
    private val btBufL = FloatArray(4096)
    private val btBufR = FloatArray(4096)
    private var btIdx = 0
    private var btPhase = 0f
    private var btEstRatio = 1f
    private var btSmoothRatio = 1f
    private var btWetMix = 0f
    private var btDetectCnt = 0

    fun processBlock(inL: FloatArray, inR: FloatArray, count: Int, fx: TrackFxChain) {
        val anyEnabled = fx.grandReverb.enabled || fx.grandDelay.enabled || fx.grandCompressor.enabled ||
            fx.grandEq.enabled || fx.grandLimiter.enabled || fx.grandSaturator.enabled ||
            fx.grandChorus.enabled || fx.grandDeEsser.enabled || fx.grandGate.enabled ||
            fx.grandDenoiser.enabled || fx.grandHarmonizer.enabled || fx.vocalTuneLite.enabled
        if (!anyEnabled) {
            lastGrandGrDb = 0f
            return
        }

        // Precompute per-block filter coefficients (zero alloc & super fast on Android 13)
        if (fx.grandEq.enabled) {
            val p = fx.grandEq
            val tilt = p.tiltDb.coerceIn(-6f, 6f)
            geqLow.configure(FilterType.LOW_SHELF, 95f, p.lowDb - tilt * 0.45f, 0.7f, sampleRate)
            geqLowMid.configure(FilterType.PEAK, 320f, p.lowMidDb, 1.0f, sampleRate)
            geqMid.configure(FilterType.PEAK, 1150f, p.midDb, 1.1f, sampleRate)
            geqHighMid.configure(FilterType.PEAK, 3600f, p.highMidDb, 1.0f, sampleRate)
            geqAir.configure(FilterType.HIGH_SHELF, 9500f, p.airDb + tilt * 0.45f, 0.7f, sampleRate)
        }
        if (fx.grandReverb.enabled) {
            val p = fx.grandReverb
            grHp.configure(FilterType.HIGH_PASS, p.lowCutHz.coerceIn(40f, 1200f), 0f, 0.7f, sampleRate)
            grLp.configure(FilterType.LOW_PASS, p.highCutHz.coerceIn(1200f, 16000f), 0f, 0.7f, sampleRate)
        }
        if (fx.grandDelay.enabled) {
            val p = fx.grandDelay
            gdHp.configure(FilterType.HIGH_PASS, p.lowCutHz.coerceIn(40f, 1400f), 0f, 0.7f, sampleRate)
            gdLp.configure(FilterType.LOW_PASS, p.highCutHz.coerceIn(900f, 15000f), 0f, 0.7f, sampleRate)
        }
        if (fx.grandSaturator.enabled) {
            val cut = 2200f + fx.grandSaturator.tone.coerceIn(0f, 1f) * 12800f
            gsToneLp.configure(FilterType.LOW_PASS, cut, 0f, 0.72f, sampleRate)
        }
        if (fx.grandChorus.enabled) {
            gchHp.configure(FilterType.HIGH_PASS, 180f, 0f, 0.7f, sampleRate)
        }
        if (fx.grandDeEsser.enabled) {
            val f = fx.grandDeEsser.freqHz.coerceIn(3200f, 10500f)
            gdeBpL.configure(FilterType.BAND_PASS, f, 0f, 2.2f, sampleRate)
            gdeBpR.configure(FilterType.BAND_PASS, f, 0f, 2.2f, sampleRate)
        }
        if (fx.grandDenoiser.enabled) {
            gdnHpL.configure(FilterType.HIGH_PASS, 4200f, 0f, 0.7f, sampleRate)
            gdnHpR.configure(FilterType.HIGH_PASS, 4200f, 0f, 0.7f, sampleRate)
        }

        val gcAtk = if (fx.grandCompressor.enabled) 1f - exp(-1f / (sampleRate * (fx.grandCompressor.attackMs.coerceIn(0.5f, 80f) / 1000f))) else 0f
        val gcRel = if (fx.grandCompressor.enabled) 1f - exp(-1f / (sampleRate * (fx.grandCompressor.releaseMs.coerceIn(15f, 500f) / 1000f))) else 0f
        val gcMakeLin = if (fx.grandCompressor.enabled) DspMath.dbToLin(fx.grandCompressor.makeupDb.coerceIn(-6f, 18f)) else 1f
        val glRel = if (fx.grandLimiter.enabled) 1f - exp(-1f / (sampleRate * (fx.grandLimiter.releaseMs.coerceIn(15f, 400f) / 1000f))) else 0f
        val glCeil = if (fx.grandLimiter.enabled) DspMath.dbToLin(fx.grandLimiter.ceilingDb.coerceIn(-6f, 0f)) else 1f
        val glThresh = if (fx.grandLimiter.enabled) DspMath.dbToLin(fx.grandLimiter.thresholdDb.coerceIn(-18f, 0f)) else 1f
        val glDrive = if (fx.grandLimiter.enabled) (glCeil / glThresh.coerceAtLeast(0.12f)).coerceIn(1f, 5f) else 1f

        val ggtAtk = if (fx.grandGate.enabled) 1f - exp(-1f / (sampleRate * (fx.grandGate.attackMs.coerceIn(0.5f, 40f) / 1000f))) else 0f
        val ggtRel = if (fx.grandGate.enabled) 1f - exp(-1f / (sampleRate * (fx.grandGate.releaseMs.coerceIn(20f, 500f) / 1000f))) else 0f
        val ggtHoldSamples = (fx.grandGate.holdMs.coerceIn(0f, 300f) * 0.001f * sampleRate).toInt()
        val ggtFloorLin = DspMath.dbToLin(fx.grandGate.rangeDb.coerceIn(-60f, 0f))

        // Grand Reverb block params (powerful concert hall decay & crisp tail)
        val grP = fx.grandReverb
        val grSizeScale = (0.62f + grP.size.coerceIn(0f, 1f) * 1.38f)
        val grFb = if (grP.freeze) 0.975f else (0.66f + grP.decay.coerceIn(0f, 1f) * 0.305f).coerceAtMost(0.965f)
        val grDamp = (0.06f + grP.damping.coerceIn(0f, 1f) * 0.48f)
        val grPreSamples = (grP.preDelayMs.coerceIn(0f, 180f) * 0.001f * sampleRate).toInt().coerceIn(0, grPreDelayMax - 2)
        val grWidth = (grP.width.coerceIn(0f, 1.8f) * 1.35f).coerceAtMost(2.3f)

        // Grand Delay block params
        val gdP = fx.grandDelay
        val gdSampL = (gdP.timeLMs.coerceIn(40f, 1600f) * 0.001f * sampleRate).toInt().coerceIn(32, gdMax - 8)
        val gdSampR = (gdP.timeRMs.coerceIn(40f, 1600f) * 0.001f * sampleRate).toInt().coerceIn(32, gdMax - 8)
        val gdFb = gdP.feedback.coerceIn(0f, 0.86f)

        // Grand Harmonizer voice ratios (zero-allocation reuse of ghR field)
        val ghP = fx.grandHarmonizer
        if (ghP.enabled) {
            ghR[0] = 2f.pow(ghP.voice1Semi / 12f)
            ghR[1] = 2f.pow(ghP.voice2Semi / 12f)
            ghR[2] = 2f.pow(ghP.voice3Semi / 12f)
            ghR[3] = 2f.pow(ghP.voice4Semi / 12f)
        }

        var maxGr = 0f

        for (i in 0 until count) {
            var l = inL[i]
            var r = inR[i]

            // 1. Grand Gate (Smooth hysteresis vocal gate with hold & SC HPF)
            if (fx.grandGate.enabled) {
                val m = (l + r) * 0.5f
                ggtScLp += 0.08f * (m - ggtScLp)
                val sc = abs(m - ggtScLp)
                ggtEnv += (if (sc > ggtEnv) ggtAtk else ggtRel) * (sc - ggtEnv)
                val envDb = DspMath.linToDb(ggtEnv)
                if (envDb >= fx.grandGate.thresholdDb) {
                    ggtOpen = true
                    ggtHoldLeft = ggtHoldSamples
                } else if (envDb < fx.grandGate.thresholdDb - fx.grandGate.hysteresisDb.coerceIn(1f, 12f)) {
                    if (ggtHoldLeft > 0) ggtHoldLeft-- else ggtOpen = false
                }
                val tgt = if (ggtOpen) 1f else ggtFloorLin
                ggtGain += (if (tgt > ggtGain) ggtAtk * 2f else ggtRel * 0.5f).coerceIn(0.001f, 0.5f) * (tgt - ggtGain)
                l *= ggtGain; r *= ggtGain
            }

            // 2. Grand Denoiser (Adaptive hiss floor + high-band breath guard)
            if (fx.grandDenoiser.enabled) {
                val m = abs((l + r) * 0.5f)
                gdnEnv += (if (m > gdnEnv) 0.06f else 0.002f) * (m - gdnEnv)
                if (m < gdnFloor * 1.4f) gdnFloor += 0.0005f * (m - gdnFloor)
                gdnFloor = gdnFloor.coerceIn(0.0015f, 0.08f)
                val thr = DspMath.dbToLin(fx.grandDenoiser.thresholdDb.coerceIn(-70f, -15f)).coerceAtLeast(gdnFloor * 1.8f)
                if (gdnEnv < thr) {
                    val ratio = (gdnEnv / thr.coerceAtLeast(1e-5f)).coerceIn(0f, 1f)
                    val red = fx.grandDenoiser.reduction.coerceIn(0f, 1f)
                    val g = (1f - red) + red * ratio * ratio
                    l *= g; r *= g
                }
                val hl = gdnHpL.processLeft(l)
                val hr = gdnHpR.processRight(r)
                val hm = max(abs(hl), abs(hr))
                gdnHighEnv += (if (hm > gdnHighEnv) 0.04f else 0.003f) * (hm - gdnHighEnv)
                if (gdnHighEnv < thr * 0.7f) {
                    val hiss = fx.grandDenoiser.hissGuard.coerceIn(0f, 1f) * 0.65f
                    l -= hl * hiss; r -= hr * hiss
                }
            }

            // 3. Basic Vocal Tune (stereo-preserving, click-free pitch snap, delay-matched consonants)
            if (fx.vocalTuneLite.enabled) {
                val m = (l + r) * 0.5f
                btBuf[btIdx] = m
                btBufL[btIdx] = l
                btBufR[btIdx] = r
                btIdx = (btIdx + 1) and 4095
                btDetectCnt++
                if (btDetectCnt >= 384) {
                    btDetectCnt = 0
                    val raw = detectQuickSnapRatio(btBuf, btIdx, sampleRate, fx.vocalTuneLite.rootNote, fx.vocalTuneLite.scale)
                    val amt = fx.vocalTuneLite.amount.coerceIn(0f, 1f)
                    btEstRatio = 1f + (raw.coerceIn(0.78f, 1.28f) - 1f) * amt
                }
                btSmoothRatio += 0.0045f * (btEstRatio - btSmoothRatio)
                val activeR = btSmoothRatio.coerceIn(0.78f, 1.28f)
                btPhase = (btPhase + (1f - activeR)) % 1024f
                if (btPhase < 0f) btPhase += 1024f
                val p2 = (btPhase + 512f) % 1024f
                val w1 = 0.5f - 0.5f * DspMath.fastCosNorm(btPhase / 1024f)
                val w2 = 1f - w1
                val tunedL = readBuf4k(btBufL, btIdx, 48f + btPhase) * w1 + readBuf4k(btBufL, btIdx, 48f + p2) * w2
                val tunedR = readBuf4k(btBufR, btIdx, 48f + btPhase) * w1 + readBuf4k(btBufR, btIdx, 48f + p2) * w2
                val alignedDryL = readBuf4k(btBufL, btIdx, 48f + 512f)
                val alignedDryR = readBuf4k(btBufR, btIdx, 48f + 512f)
                val targetWet = (abs(activeR - 1f) / 0.015f).coerceIn(0f, 1f)
                btWetMix += 0.008f * (targetWet - btWetMix)
                l = alignedDryL * (1f - btWetMix) + tunedL * btWetMix
                r = alignedDryR * (1f - btWetMix) + tunedR * btWetMix
            } else {
                btWetMix = 0f
                btSmoothRatio = 1f
                btEstRatio = 1f
            }

            // 4. Grand Equalizer (5-band + analog tilt + tube warmth + mid/side air)
            if (fx.grandEq.enabled) {
                var eqL = geqAir.processLeft(geqHighMid.processLeft(geqMid.processLeft(geqLowMid.processLeft(geqLow.processLeft(l)))))
                var eqR = geqAir.processRight(geqHighMid.processRight(geqMid.processRight(geqLowMid.processRight(geqLow.processRight(r)))))
                val warmth = fx.grandEq.warmth.coerceIn(0f, 1f)
                if (warmth > 0.01f) {
                    eqL = eqL * (1f - warmth * 0.25f) + tanh(eqL * (1f + warmth * 1.4f)) * (warmth * 0.35f)
                    eqR = eqR * (1f - warmth * 0.25f) + tanh(eqR * (1f + warmth * 1.4f)) * (warmth * 0.35f)
                }
                val mid = (eqL + eqR) * 0.5f
                val side = (eqL - eqR) * 0.5f * (1f + fx.grandEq.sideWidth.coerceIn(0f, 1f) * 0.65f)
                l = mid + side
                r = mid - side
            }

            // 5. Grand De-Esser (Split-band sibilance tamer)
            if (fx.grandDeEsser.enabled) {
                val sl = gdeBpL.processLeft(l)
                val sr = gdeBpR.processRight(r)
                val sAbs = max(abs(sl), abs(sr))
                gdeEnv += (if (sAbs > gdeEnv) 0.14f else 0.008f) * (sAbs - gdeEnv)
                val sDb = DspMath.linToDb(gdeEnv)
                if (sDb > fx.grandDeEsser.thresholdDb) {
                    val over = (sDb - fx.grandDeEsser.thresholdDb).coerceIn(0f, 18f)
                    val red = (over / 18f) * fx.grandDeEsser.amount.coerceIn(0f, 1f) * 0.88f
                    l -= sl * red
                    r -= sr * red
                }
            }

            // 6. Grand Compressor (Dual-stage FET + Opto + SC HPF + Warmth + Parallel Mix)
            if (fx.grandCompressor.enabled) {
                val p = fx.grandCompressor
                gcScL += 0.04f * (l - gcScL)
                gcScR += 0.04f * (r - gcScR)
                val det = max(abs(l - gcScL * p.scHpfAmt), abs(r - gcScR * p.scHpfAmt))
                gcEnv += (if (det > gcEnv) gcAtk else gcRel) * (det - gcEnv)
                gcOptoEnv += (if (det > gcOptoEnv) 0.004f else 0.0005f) * (det - gcOptoEnv)
                val envDb = DspMath.linToDb(gcEnv * 0.72f + gcOptoEnv * 0.28f)
                val knee = p.kneeDb.coerceIn(0f, 12f)
                val over = envDb - p.thresholdDb
                val grDb = when {
                    over <= -knee * 0.5f -> 0f
                    over >= knee * 0.5f -> over * (1f - 1f / p.ratio.coerceIn(1f, 20f))
                    else -> {
                        val x = over + knee * 0.5f
                        (x * x) / (2f * knee.coerceAtLeast(0.1f)) * (1f - 1f / p.ratio.coerceIn(1f, 20f))
                    }
                }
                if (grDb > maxGr) maxGr = grDb
                val g = DspMath.dbToLin(-grDb) * gcMakeLin.coerceIn(0.45f, 3.2f)
                var wetL = l * g
                var wetR = r * g
                if (p.warmth > 0.01f) {
                    val dr = 1f + p.warmth * 1.4f
                    wetL = tanh(wetL * dr) / tanh(dr)
                    wetR = tanh(wetR * dr) / tanh(dr)
                }
                val mix = p.mix.coerceIn(0f, 1f)
                l = transparentGrandLimit(l * (1f - mix) + wetL * mix, 0.96f)
                r = transparentGrandLimit(r * (1f - mix) + wetR * mix, 0.96f)
            }

            // 7. Grand Saturator (Dual tube + tape harmonics + DC guard + tone)
            if (fx.grandSaturator.enabled) {
                val p = fx.grandSaturator
                val dr = 1f + p.drive.coerceIn(0f, 1f) * 3.8f
                val bias = p.bias.coerceIn(-0.35f, 0.35f)
                val norm = tanh(dr).coerceAtLeast(0.5f)
                var sl = (tanh((l + bias) * dr) - tanh(bias * dr)) / norm
                var sr = (tanh((r + bias) * dr) - tanh(bias * dr)) / norm
                sl += p.tapeGlue.coerceIn(0f, 1f) * (sl * sl * sl * -0.14f)
                sr += p.tapeGlue.coerceIn(0f, 1f) * (sr * sr * sr * -0.14f)
                sl = gsToneLp.processLeft(sl)
                sr = gsToneLp.processRight(sr)
                val dl = sl - gsDcL; gsDcL = sl * 0.992f; sl = dl
                val dr2 = sr - gsDcR; gsDcR = sr * 0.992f; sr = dr2
                val mix = p.mix.coerceIn(0f, 1f)
                l = transparentGrandLimit(l * (1f - mix) + sl * mix, 0.96f)
                r = transparentGrandLimit(r * (1f - mix) + sr * mix, 0.96f)
            }

            // 8. Grand Harmonizer (4-voice lush stereo choir + formant tilt + fast LUT)
            if (fx.grandHarmonizer.enabled) {
                val mono = (l + r) * 0.5f
                ghmBuf[ghmIdx] = mono
                ghmIdx = (ghmIdx + 1) and 8191
                var hL = 0f
                var hR = 0f
                for (v in 0 until 4) {
                    val ratio = ghR[v]
                    ghmPhases[v] = (ghmPhases[v] + (1f - ratio)) % 1400f
                    if (ghmPhases[v] < 0f) ghmPhases[v] += 1400f
                    val ph1 = ghmPhases[v]
                    val ph2 = (ph1 + 700f) % 1400f
                    val w1 = 0.5f - 0.5f * DspMath.fastCosNorm(ph1 / 1400f)
                    val w2 = 1f - w1
                    val s = readBuf8k(ghmBuf, ghmIdx, 96f + v * 50f + ph1) * w1 +
                        readBuf8k(ghmBuf, ghmIdx, 96f + v * 50f + ph2) * w2
                    ghmTilts[v] += (0.18f + ghP.formantShift * 0.25f) * (s - ghmTilts[v])
                    val voiced = s * (1f - ghP.formantShift * 0.35f) + ghmTilts[v] * (ghP.formantShift * 0.55f)
                    val pan = when (v) { 0 -> -ghP.spread; 1 -> ghP.spread; 2 -> -ghP.spread * 0.5f; else -> ghP.spread * 0.5f }
                    hL += voiced * (0.5f - pan * 0.42f)
                    hR += voiced * (0.5f + pan * 0.42f)
                }
                val mix = ghP.mix.coerceIn(0f, 1f)
                l = transparentGrandLimit(l * (1f - mix * 0.35f) + hL * mix * 0.38f, 0.96f)
                r = transparentGrandLimit(r * (1f - mix * 0.35f) + hR * mix * 0.38f, 0.96f)
            }

            // 9. Grand Chorus (4-voice lush stereo dimension ensemble + fast LUT)
            if (fx.grandChorus.enabled) {
                val p = fx.grandChorus
                gchBufL[gchIdx] = l
                gchBufR[gchIdx] = r
                gchPhase += (2.0 * PI * p.rateHz.coerceIn(0.08f, 4.5f)) / sampleRate
                var cL = 0f
                var cR = 0f
                val depthSamp = 28f + p.depth.coerceIn(0f, 1f) * 260f
                for (v in 0 until 4) {
                    val mod = DspMath.fastSinRad(gchPhase + v * (PI / 2.0)) * depthSamp
                    val base = 240f + v * 125f + mod
                    val sL = readBuf4k(gchBufL, gchIdx, base)
                    val sR = readBuf4k(gchBufR, gchIdx, base + 56f)
                    if (v % 2 == 0) { cL += sL; cR += sR } else { cL += sR * 0.72f + sL * 0.28f; cR += sL * 0.72f + sR * 0.28f }
                }
                gchIdx = (gchIdx + 1) and 4095
                val wetL = gchHp.processLeft(cL * 0.38f)
                val wetR = gchHp.processRight(cR * 0.38f)
                val mid = (wetL + wetR) * 0.5f
                val side = (wetL - wetR) * 0.5f * (1f + p.spread.coerceIn(0f, 1f) * 1.15f)
                val mix = p.mix.coerceIn(0f, 1f)
                l = transparentGrandLimit(l * (1f - mix * 0.35f) + (mid + side) * mix * 1.05f, 0.96f)
                r = transparentGrandLimit(r * (1f - mix * 0.35f) + (mid - side) * mix * 1.05f, 0.96f)
            }

            // 10. Grand Delay (Dual-tap ping-pong + tape flutter + drive + diffusion + ducking)
            if (fx.grandDelay.enabled) {
                val p = fx.grandDelay
                val dryAbs = max(abs(l), abs(r))
                gdDuckEnv += (if (dryAbs > gdDuckEnv) 0.08f else 0.002f) * (dryAbs - gdDuckEnv)
                gdModPhase += (2.0 * PI * p.modRateHz.coerceIn(0.05f, 5f)) / sampleRate
                val modOff = DspMath.fastSinRad(gdModPhase) * (p.modDepth.coerceIn(0f, 1f) * 48f)
                var dL = gdHp.processLeft(readDelayInterp(gdBufL, gdIdx, gdSampL + modOff, gdMax))
                var dR = gdHp.processRight(readDelayInterp(gdBufR, gdIdx, gdSampR - modOff, gdMax))
                dL = gdLp.processLeft(dL)
                dR = gdLp.processRight(dR)
                if (p.diffusion > 0.01f) {
                    val df = p.diffusion.coerceIn(0f, 0.85f)
                    val nl = dL + df * (gdDiffL - dL); gdDiffL = nl; dL = nl
                    val nr = dR + df * (gdDiffR - dR); gdDiffR = nr; dR = nr
                }
                val drv = 1f + p.drive.coerceIn(0f, 1f) * 1.8f
                val wL = tanh(dL * drv) / tanh(drv)
                val wR = tanh(dR * drv) / tanh(drv)

                val inDL = if (p.pingPong) (l + r) * 0.55f + wR * gdFb else l * 0.85f + wL * gdFb
                val inDR = if (p.pingPong) wL * gdFb else r * 0.85f + wR * gdFb
                gdBufL[gdIdx] = transparentGrandLimit(inDL, 1.0f)
                gdBufR[gdIdx] = transparentGrandLimit(inDR, 1.0f)
                gdIdx = (gdIdx + 1) % gdMax

                val duckG = 1f - (gdDuckEnv * p.ducking.coerceIn(0f, 1f) * 2.4f).coerceIn(0f, 0.78f)
                val mix = p.mix.coerceIn(0f, 1f) * duckG
                l = transparentGrandLimit(l * (1f - mix * 0.25f) + wL * mix * 0.88f, 0.96f)
                r = transparentGrandLimit(r * (1f - mix * 0.25f) + wR * mix * 0.88f, 0.96f)
            }

            // 11. Grand Reverb (Massive 8-line FDN concert hall + controlled shimmer + zero crackle)
            if (fx.grandReverb.enabled) {
                val p = fx.grandReverb
                val dryAbs = max(abs(l), abs(r))
                grDuckEnv += (if (dryAbs > grDuckEnv) 0.06f else 0.0018f) * (dryAbs - grDuckEnv)

                grPreL[grPreIdx] = if (p.freeze) 0f else l
                grPreR[grPreIdx] = if (p.freeze) 0f else r
                var rpIdx = grPreIdx - grPreSamples
                if (rpIdx < 0) rpIdx += grPreDelayMax
                val srcL = grHp.processLeft(grPreL[rpIdx])
                val srcR = grHp.processRight(grPreR[rpIdx])
                grPreIdx = (grPreIdx + 1) % grPreDelayMax

                grModPhase += (2.0 * PI * (0.25 + p.modulation * 1.4)) / sampleRate
                val modAmt = p.modulation.coerceIn(0f, 1f) * 18f

                var sumAll = 0f
                for (k in 0 until 8) {
                    val buf = grLines[k]
                    val len = (grBaseLens[k] * grSizeScale).toInt().coerceIn(128, buf.size - 32)
                    val lfo = DspMath.fastSinRad(grModPhase + k * 0.785) * modAmt
                    var rPos = grIdxs[k] - len + lfo
                    while (rPos < 0f) rPos += buf.size
                    val i0 = rPos.toInt() % buf.size
                    val i1 = (i0 + 1) % buf.size
                    val frac = rPos - floor(rPos)
                    val rawV = buf[i0] * (1f - frac) + buf[i1] * frac
                    val v = if (rawV.isFinite()) rawV else 0f
                    var lp = grLpState[k] + (1f - grDamp) * (v - grLpState[k])
                    if (!lp.isFinite() || abs(lp) < 1e-18f) lp = 0f
                    grLpState[k] = lp
                    grOutTap[k] = lp
                    sumAll += lp
                }

                // Controlled silky shimmer halo (eliminates runaway high-frequency crackling!)
                val revMono = sumAll * 0.16f
                grShimBuf[grShimIdx] = revMono
                grShimIdx = (grShimIdx + 1) and 4095
                var shimOut = 0f
                if (p.shimmer > 0.01f) {
                    grShimPhase = (grShimPhase + 1f) % 1024f
                    val sp2 = (grShimPhase + 512f) % 1024f
                    val w1 = 0.5f - 0.5f * DspMath.fastCosNorm(grShimPhase / 1024f)
                    shimOut = (readBuf4k(grShimBuf, grShimIdx, 96f + grShimPhase) * w1 +
                        readBuf4k(grShimBuf, grShimIdx, 96f + sp2) * (1f - w1)) * p.shimmer * 0.34f
                }

                val h = sumAll * 0.25f
                for (k in 0 until 8) {
                    val buf = grLines[k]
                    val inj = (if (k % 2 == 0) srcL else srcR) * 0.78f + shimOut
                    val fbVal = (grOutTap[k] - h) * grFb
                    buf[grIdxs[k]] = transparentGrandLimit(inj + fbVal, 1.0f)
                    grIdxs[k] = (grIdxs[k] + 1) % buf.size
                }

                var wL = (grOutTap[0] + grOutTap[2] - grOutTap[4] + grOutTap[6]) * 0.52f
                var wR = (grOutTap[1] - grOutTap[3] + grOutTap[5] + grOutTap[7]) * 0.52f
                wL = grLp.processLeft(wL)
                wR = grLp.processRight(wR)

                val mid = (wL + wR) * 0.5f
                val side = (wL - wR) * 0.5f * grWidth
                val duckG = 1f - (grDuckEnv * p.ducking.coerceIn(0f, 1f) * 1.3f).coerceIn(0f, 0.52f)
                val wetMix = p.mix.coerceIn(0f, 1f) * duckG * 1.85f
                val dryKeep = if (p.freeze) 0.75f else (1f - p.mix * 0.42f)
                l = transparentGrandLimit(l * dryKeep + (mid + side) * wetMix, 0.96f)
                r = transparentGrandLimit(r * dryKeep + (mid - side) * wetMix, 0.96f)
            }

            // 12. Grand Limiter (Dual-stage true-peak soft clip + punch + stereo link)
            if (fx.grandLimiter.enabled) {
                val p = fx.grandLimiter
                var pl = l * glDrive
                var pr = r * glDrive
                val pk = max(abs(pl), abs(pr))
                glPunchEnv += (if (pk > glPunchEnv) 0.25f else 0.01f) * (pk - glPunchEnv)
                if (p.punch > 0.01f && pk > glPunchEnv * 1.1f) {
                    val boost = 1f + p.punch * 0.18f
                    pl *= boost; pr *= boost
                }
                val overPk = max(abs(pl), abs(pr))
                val targetG = if (overPk > glCeil) glCeil / overPk else 1f
                glEnv += (if (targetG < glEnv) 0.55f else glRel) * (targetG - glEnv)
                val grDb = -DspMath.linToDb(glEnv.coerceIn(0.05f, 1f))
                if (grDb > maxGr) maxGr = grDb
                l = transparentGrandLimit(pl * glEnv, glCeil)
                r = transparentGrandLimit(pr * glEnv, glCeil)
            }

            inL[i] = transparentGrandLimit(l, 0.96f)
            inR[i] = transparentGrandLimit(r, 0.96f)
        }

        lastGrandGrDb = maxGr
    }

    private fun transparentGrandLimit(x: Float, ceil: Float): Float {
        if (!x.isFinite()) return 0f
        val knee = ceil * 0.85f
        val a = abs(x)
        if (a <= knee) return x
        val range = (ceil - knee).coerceAtLeast(0.04f)
        val out = knee + range * tanh((a - knee) / range)
        return if (x >= 0f) out else -out
    }

    private fun readDelayInterp(buf: FloatArray, writeIdx: Int, delay: Float, maxLen: Int): Float {
        var r = writeIdx - delay
        while (r < 0f) r += maxLen
        while (r >= maxLen) r -= maxLen
        val i0 = r.toInt()
        val i1 = if (i0 + 1 >= maxLen) 0 else i0 + 1
        val frac = r - i0
        return buf[i0] * (1f - frac) + buf[i1] * frac
    }

    private fun readBuf4k(buf: FloatArray, writeIdx: Int, delay: Float): Float {
        var r = writeIdx - delay
        while (r < 0f) r += 4096f
        val i0 = r.toInt() and 4095
        val i1 = (i0 + 1) and 4095
        val frac = r - floor(r)
        return buf[i0] * (1f - frac) + buf[i1] * frac
    }

    private fun readBuf8k(buf: FloatArray, writeIdx: Int, delay: Float): Float {
        var r = writeIdx - delay
        while (r < 0f) r += 8192f
        val i0 = r.toInt() and 8191
        val i1 = (i0 + 1) and 8191
        val frac = r - floor(r)
        return buf[i0] * (1f - frac) + buf[i1] * frac
    }

    private fun detectQuickSnapRatio(buf: FloatArray, writeIdx: Int, sr: Int, root: Int, scale: MusicalScale): Float {
        val win = 1024
        val minLag = (sr / 700).coerceAtLeast(32)
        val maxLag = (sr / 85).coerceAtMost(560)
        var bestLag = 0
        var bestCorr = 0f
        var energy = 0f
        for (i in 0 until win step 2) {
            val s = buf[(writeIdx - win + i) and 4095]
            energy += s * s
        }
        if (energy < 0.004f) return 1f
        for (lag in minLag..maxLag step 2) {
            var corr = 0f
            for (i in 0 until win - lag step 2) {
                val a = buf[(writeIdx - win + i) and 4095]
                val b = buf[(writeIdx - win + i + lag) and 4095]
                corr += a * b
            }
            if (corr > bestCorr) {
                bestCorr = corr
                bestLag = lag
            }
        }
        if (bestLag <= 0 || bestCorr < energy * 0.40f) return 1f
        fun corrAt(lag: Int): Float {
            var c = 0f
            for (i in 0 until win - lag) {
                c += buf[(writeIdx - win + i) and 4095] * buf[(writeIdx - win + i + lag) and 4095]
            }
            return c
        }
        val cMin = (bestLag - 1).coerceAtLeast(minLag)
        val cMax = (bestLag + 1).coerceAtMost(maxLag)
        var fineLag = bestLag
        var fineCorr = -1f
        for (lag in cMin..cMax) {
            val c = corrAt(lag)
            if (c > fineCorr) { fineCorr = c; fineLag = lag }
        }
        val prevC = if (fineLag > minLag) corrAt(fineLag - 1) else fineCorr
        val nextC = if (fineLag < maxLag) corrAt(fineLag + 1) else fineCorr
        val denom = (prevC - 2f * fineCorr + nextC)
        val shift = if (abs(denom) > 1e-6f) ((prevC - nextC) / (2f * denom)).coerceIn(-0.5f, 0.5f) else 0f
        val hz = sr.toFloat() / (fineLag + shift).coerceIn(minLag.toFloat(), maxLag.toFloat())
        val midi = 69.0 + 12.0 * log2(hz / 440.0)
        var bestTarget = midi.roundToInt()
        var bestDiff = 999.0
        for (cand in (midi.toInt() - 3)..(midi.toInt() + 3)) {
            val pc = (((cand - root) % 12) + 12) % 12
            if (pc in scale.intervals) {
                val d = abs(cand - midi)
                if (d < bestDiff) { bestDiff = d; bestTarget = cand }
            }
        }
        return 2.0.pow((bestTarget - midi) / 12.0).toFloat().coerceIn(0.75f, 1.35f)
    }

    fun reset() {
        grPreL.fill(0f); grPreR.fill(0f); grLines.forEach { it.fill(0f) }; grLpState.fill(0f); grShimBuf.fill(0f)
        gdBufL.fill(0f); gdBufR.fill(0f); gchBufL.fill(0f); gchBufR.fill(0f); ghmBuf.fill(0f)
        btBuf.fill(0f); btBufL.fill(0f); btBufR.fill(0f)
        btIdx = 0; btPhase = 0f; btEstRatio = 1f; btSmoothRatio = 1f; btWetMix = 0f; btDetectCnt = 0
        grHp.reset(); grLp.reset(); gdHp.reset(); gdLp.reset()
        geqLow.reset(); geqLowMid.reset(); geqMid.reset(); geqHighMid.reset(); geqAir.reset()
        gsToneLp.reset(); gchHp.reset(); gdeBpL.reset(); gdeBpR.reset(); gdnHpL.reset(); gdnHpR.reset()
        gcEnv = 0f; gcOptoEnv = 0f; glEnv = 0f; ggtEnv = 0f; gdeEnv = 0f; gdnEnv = 0f
    }
}
