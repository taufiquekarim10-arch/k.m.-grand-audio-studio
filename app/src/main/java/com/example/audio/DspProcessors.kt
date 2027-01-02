package com.example.audio

import kotlin.math.*

/**
 * Stereo Schroeder/Comb+Allpass Reverb used for both Insert Reverb and Send A Reverb.
 */
class StereoReverbProcessor(private val sampleRate: Int = 44100) {
    private val combDelaysL = intArrayOf(1116, 1188, 1277, 1356).map { (it * sampleRate / 44100).coerceAtLeast(64) }
    private val combDelaysR = intArrayOf(1139, 1211, 1300, 1379).map { (it * sampleRate / 44100).coerceAtLeast(64) }
    private val combsL = Array(4) { FloatArray(combDelaysL[it]) }
    private val combsR = Array(4) { FloatArray(combDelaysR[it]) }
    private val combIdxL = IntArray(4)
    private val combIdxR = IntArray(4)
    private val combLpL = FloatArray(4)
    private val combLpR = FloatArray(4)

    private val apDelaysL = intArrayOf(556, 441).map { (it * sampleRate / 44100).coerceAtLeast(32) }
    private val apDelaysR = intArrayOf(579, 464).map { (it * sampleRate / 44100).coerceAtLeast(32) }
    private val apsL = Array(2) { FloatArray(apDelaysL[it]) }
    private val apsR = Array(2) { FloatArray(apDelaysR[it]) }
    private val apIdxL = IntArray(2)
    private val apIdxR = IntArray(2)

    private val preDelayBufL = FloatArray((sampleRate * 0.18f).toInt().coerceAtLeast(128))
    private val preDelayBufR = FloatArray((sampleRate * 0.18f).toInt().coerceAtLeast(128))
    private var preDelayIdx = 0
    private var wetHpL = 0f
    private var wetHpR = 0f
    private val erTap1 = (sampleRate * 0.011f).toInt().coerceAtLeast(16)
    private val erTap2 = (sampleRate * 0.019f).toInt().coerceAtLeast(24)
    private val erTap3 = (sampleRate * 0.029f).toInt().coerceAtLeast(36)
    private val erTap4 = (sampleRate * 0.041f).toInt().coerceAtLeast(48)

    fun process(inL: Float, inR: Float, p: StereoReverbParams, out: FloatArray) {
        val preSize = preDelayBufL.size
        val preSamp = ((p.preDelayMs / 1000f) * sampleRate).toInt().coerceIn(0, preSize - 1)
        if (!p.freeze) {
            preDelayBufL[preDelayIdx] = inL
            preDelayBufR[preDelayIdx] = inR
        }
        var readIdx = preDelayIdx - preSamp
        if (readIdx < 0) readIdx += preSize
        // Rich stereo input drive + early reflection taps for immediate studio presence & power
        val inputDrive = 0.78f + p.mass.coerceIn(0f, 1.5f) * 0.55f
        val er1 = preDelayBufL[(readIdx - erTap1 + preSize) % preSize]
        val er2 = preDelayBufR[(readIdx - erTap2 + preSize) % preSize]
        val er3 = preDelayBufL[(readIdx - erTap3 + preSize) % preSize]
        val er4 = preDelayBufR[(readIdx - erTap4 + preSize) % preSize]
        val delayedL = if (p.freeze) 0f else (preDelayBufL[readIdx] + (er2 * 0.34f + er3 * 0.24f)) * inputDrive
        val delayedR = if (p.freeze) 0f else (preDelayBufR[readIdx] + (er1 * 0.34f + er4 * 0.24f)) * inputDrive
        preDelayIdx = (preDelayIdx + 1) % preSize

        // Long lush vocal hall decay curve (roomSize 0.62 -> ~2s, 0.85 -> ~4.2s, 1.0 -> cathedral)
        val fb = if (p.freeze) 0.975f else (0.72f + p.roomSize.coerceIn(0f, 1f) * 0.245f).coerceAtMost(0.968f)
        val damp = p.damping.coerceIn(0f, 0.92f) * 0.32f

        var wetL = 0f
        var wetR = 0f
        for (i in 0 until 4) {
            val cL = combsL[i]; val idxL = combIdxL[i]; val yL = cL[idxL]
            var lpL = yL * (1f - damp) + combLpL[i] * damp
            if (abs(lpL) < 1e-18f || !lpL.isFinite()) lpL = 0f
            combLpL[i] = lpL
            cL[idxL] = softReverbGuard(delayedL + lpL * fb)
            combIdxL[i] = (idxL + 1) % cL.size
            wetL += yL

            val cR = combsR[i]; val idxR = combIdxR[i]; val yR = cR[idxR]
            var lpR = yR * (1f - damp) + combLpR[i] * damp
            if (abs(lpR) < 1e-18f || !lpR.isFinite()) lpR = 0f
            combLpR[i] = lpR
            cR[idxR] = softReverbGuard(delayedR + lpR * fb)
            combIdxR[i] = (idxR + 1) % cR.size
            wetR += yR
        }
        // Full, dense stereo Schroeder summation + early reflection glue
        wetL = wetL * 0.38f + (er1 * 0.18f + er3 * 0.14f)
        wetR = wetR * 0.38f + (er2 * 0.18f + er4 * 0.14f)

        for (i in 0 until 2) {
            val aL = apsL[i]; val idxL = apIdxL[i]; val bufL = aL[idxL]
            val outL = -0.6f * wetL + bufL
            aL[idxL] = softReverbGuard(wetL + bufL * 0.6f)
            apIdxL[i] = (idxL + 1) % aL.size
            wetL = outL

            val aR = apsR[i]; val idxR = apIdxR[i]; val bufR = aR[idxR]
            val outR = -0.6f * wetR + bufR
            aR[idxR] = softReverbGuard(wetR + bufR * 0.6f)
            apIdxR[i] = (idxR + 1) % aR.size
            wetR = outR
        }

        // Gentle ~130Hz wet high-pass removes muddiness so powerful reverb stays crisp & clean
        wetHpL += 0.019f * (wetL - wetHpL)
        wetHpR += 0.019f * (wetR - wetHpR)
        val cleanL = wetL - wetHpL
        val cleanR = wetR - wetHpR

        val mid = (cleanL + cleanR) * 0.5f
        val side = (cleanL - cleanR) * 0.5f * (0.55f + p.width.coerceIn(0f, 1.5f) * 1.35f)
        val mixClamped = p.mix.coerceIn(0f, 1.0f)
        val dryG = p.dry.coerceIn(0f, 1.0f) * (1f - mixClamped * 0.42f)
        val wetG = mixClamped * 1.95f
        out[0] = softReverbGuard(inL * dryG + (mid + side) * wetG)
        out[1] = softReverbGuard(inR * dryG + (mid - side) * wetG)
    }

    private fun softReverbGuard(x: Float): Float {
        if (!x.isFinite()) return 0f
        val a = abs(x)
        if (a <= 0.85f) return x
        val out = 0.85f + 0.15f * tanh((a - 0.85f) / 0.15f)
        return if (x >= 0f) out else -out
    }

    fun reset() {
        combsL.forEach { it.fill(0f) }; combsR.forEach { it.fill(0f) }
        apsL.forEach { it.fill(0f) }; apsR.forEach { it.fill(0f) }
        combLpL.fill(0f); combLpR.fill(0f)
        preDelayBufL.fill(0f); preDelayBufR.fill(0f)
        preDelayIdx = 0; wetHpL = 0f; wetHpR = 0f
    }
}

/**
 * Stereo Ping-Pong Delay processor used for both Insert Delay and Send B.
 */
class PingPongDelayProcessor(private val sampleRate: Int = 44100) {
    private val maxSamples = (sampleRate * 1.5f).toInt()
    private val bufL = FloatArray(maxSamples)
    private val bufR = FloatArray(maxSamples)
    private var idx = 0
    private var lpL = 0f
    private var lpR = 0f

    fun process(inL: Float, inR: Float, p: PingPongDelayParams, out: FloatArray) {
        val delaySamples = ((p.timeMs / 1000f) * sampleRate).toInt().coerceIn(32, maxSamples - 1)
        var readIdx = idx - delaySamples
        if (readIdx < 0) readIdx += maxSamples

        val dL = bufL[readIdx]
        val dR = bufR[readIdx]
        val alpha = 0.08f + p.tone.coerceIn(0f, 1f) * 0.8f
        lpL += alpha * (dL - lpL)
        lpR += alpha * (dR - lpR)

        val fb = p.feedback.coerceIn(0f, 0.82f)
        val writeL = tanh(((inL + inR) * 0.5f + lpR * fb) * 0.9f)
        val writeR = tanh(lpL * fb * 0.9f)
        bufL[idx] = if (abs(writeL) < 1e-18f) 0f else writeL
        bufR[idx] = if (abs(writeR) < 1e-18f) 0f else writeR
        idx = (idx + 1) % maxSamples

        val mix = p.mix.coerceIn(0f, 1f)
        out[0] = inL * (1f - mix) + dL * mix
        out[1] = inR * (1f - mix) + dR * mix
    }

    fun reset() {
        bufL.fill(0f); bufR.fill(0f); lpL = 0f; lpR = 0f
    }
}

/**
 * Complete per-track real-time DSP processor covering ALL 28 Audio Evolution Mobile FX modules.
 */
class TrackDspProcessor(private val sampleRate: Int = 44100) {
    private val pitchBuf = FloatArray(4096)
    private val pitchBufL = FloatArray(4096)
    private val pitchBufR = FloatArray(4096)
    private var pitchWrite = 0
    private var pitchPhase = 0f
    private var harmPhase1 = 0f
    private var harmPhase2 = 0f
    private var vibPhase = 0.0
    private var smoothRatio = 1f
    private var targetTuneRatio = 1f
    private var tuneVoicedEnv = 0f
    private var tuneWetMix = 0f
    private var voicedTimeSec = 0f
    private var samplesSinceDetect = 0
    private var cachedPitchHz = 0f
    private var cachedPitchNote = -1
    private var prevPitchHz1 = 0f
    private var prevPitchHz2 = 0f
    private var targetSyncHalf = 512f
    private var smoothSyncHalf = 512f
    private var octaveJumpConfirm = 0
    private var lastFormantShift = 0f
    private val tuneFormantBody = BiquadFilter()
    private val tuneFormantNasal = BiquadFilter()
    private val tuneFormantPresence = BiquadFilter()

    private val tuneEqLow = BiquadFilter()
    private val tuneEqMid = BiquadFilter()
    private val tuneEqHigh = BiquadFilter()
    private val tuneEqHp = BiquadFilter()
    private val enhLow = BiquadFilter()
    private val enhMid = BiquadFilter()
    private val enhAir = BiquadFilter()
    private val deEssBand = BiquadFilter()
    private var deEssEnv = 0f

    private val peqFilters = Array(7) { BiquadFilter() }
    private val eq3Filters = Array(3) { BiquadFilter() }
    private val eq4Filters = Array(4) { BiquadFilter() }
    private val dynLow = BiquadFilter()
    private val dynMid = BiquadFilter()
    private val dynHigh = BiquadFilter()
    private var dynEnv = 0f

    private var levelerEnv = 0.1f
    private var gateEnv = 0f
    private var compEnv = 0f
    private var mbLowLpL = 0f
    private var mbLowLpR = 0f
    private var mbHighLpL = 0f
    private var mbHighLpR = 0f
    private var mbEnvL = 0f
    private var mbEnvM = 0f
    private var mbEnvH = 0f
    private var limEnv = 1f
    private var denoiseEnv = 0f
    private var deRevFast = 0f
    private var deRevSlow = 0f

    private val modBufL = FloatArray(2048)
    private val modBufR = FloatArray(2048)
    private var modIdx = 0
    private var chorusPhase = 0.0
    private var ensPhase = 0.0
    private var flangerPhase = 0.0
    private var phaserPhase = 0.0
    private var tremPhase = 0.0
    private var phaserLp = 0f
    private val phaserAp = FloatArray(4)

    private val insertReverb = StereoReverbProcessor(sampleRate)
    private val insertDelay = PingPongDelayProcessor(sampleRate)
    private val ampLow = BiquadFilter()
    private val ampMid = BiquadFilter()
    private val ampHigh = BiquadFilter()
    private val ampCabLp = BiquadFilter()
    private val phoneHp = BiquadFilter()
    private val phoneLp = BiquadFilter()
    private val waterLp = BiquadFilter()
    private var waterPhase = 0.0
    private var satLp = 0f

    private var ctrlCounter = 0
    private val tmpPair = FloatArray(2)
    private val extendedFx = ExtendedFxProcessor(sampleRate)

    var lastGrDb: Float = 0f; private set
    var lastMbGr: Triple<Float, Float, Float> = Triple(0f, 0f, 0f); private set
    var lastPitchNote: Int = -1; private set
    var lastPitchHz: Float = 0f; private set

    fun processBlock(inL: FloatArray, inR: FloatArray, count: Int, fx: TrackFxChain) {
        val anyCore = fx.gateExpander.enabled || fx.denoiser.enabled || fx.deReverb.enabled ||
            fx.grandTune.enabled || fx.harmonizer.enabled || fx.tuneEq.enabled ||
            fx.vocalEnhancer.enabled || fx.deEsser.enabled || fx.vocalLeveler.enabled ||
            fx.guitarAmp.enabled || fx.eq3Band.enabled || fx.peq2.enabled || fx.eq4Band.enabled ||
            fx.dynamicEq.enabled || fx.compressor.enabled || fx.multibandComp.enabled ||
            fx.oneKnobPunchy.enabled || fx.saturator.enabled || fx.tremolo.enabled ||
            fx.chorus.enabled || fx.chorusEnsemble.enabled || fx.flanger.enabled ||
            fx.phaser.enabled || fx.pingPongDelay.enabled || fx.stereoReverb.enabled ||
            fx.telephone.enabled || fx.underwater.enabled || fx.limiter.enabled

        if (!anyCore) {
            lastPitchNote = -1
            lastPitchHz = 0f
            extendedFx.processBlock(inL, inR, count, fx)
            lastGrDb = 0f
            lastMbGr = Triple(0f, 0f, 0f)
            return
        }

        var maxGr = 0f
        var maxMbL = 0f
        var maxMbM = 0f
        var maxMbH = 0f

        // Precompute per-block envelope coefficients (eliminates expensive per-sample exp() calls!)
        updateCoefficients(fx)
        val gateAtk = if (fx.gateExpander.enabled) 1f - exp(-1f / (sampleRate * (fx.gateExpander.attackMs.coerceAtLeast(1f) / 1000f))) else 0f
        val gateRel = if (fx.gateExpander.enabled) 1f - exp(-1f / (sampleRate * (fx.gateExpander.releaseMs.coerceAtLeast(10f) / 1000f))) else 0f
        val compAtk = if (fx.compressor.enabled) 1f - exp(-1f / (sampleRate * (fx.compressor.attackMs.coerceAtLeast(1f) / 1000f))) else 0f
        val compRel = if (fx.compressor.enabled) 1f - exp(-1f / (sampleRate * (fx.compressor.releaseMs.coerceAtLeast(8f) / 1000f))) else 0f
        val limRel = if (fx.limiter.enabled) 1f - exp(-1f / (sampleRate * (fx.limiter.releaseMs.coerceAtLeast(15f) / 1000f))) else 0f
        val harmR1 = if (fx.harmonizer.enabled) 2f.pow(fx.harmonizer.interval1 / 12f) else 1f
        val harmR2 = if (fx.harmonizer.enabled) 2f.pow(fx.harmonizer.interval2 / 12f) else 1f
        val limCeil = if (fx.limiter.enabled) DspMath.dbToLin(fx.limiter.ceilingDb) else 1f
        val limThresh = if (fx.limiter.enabled) DspMath.dbToLin(fx.limiter.thresholdDb) else 1f
        val limDrive = if (fx.limiter.enabled) (limCeil / limThresh.coerceAtLeast(0.08f)).coerceIn(1f, 4f) else 1f
        val mbLowAlpha = if (fx.multibandComp.enabled) {
            (1f - exp(-2f * PI.toFloat() * fx.multibandComp.lowXoverHz.coerceIn(60f, 1500f) / sampleRate)).coerceIn(0.005f, 0.5f)
        } else 0.03f
        val mbHighAlpha = if (fx.multibandComp.enabled) {
            (1f - exp(-2f * PI.toFloat() * fx.multibandComp.highXoverHz.coerceIn(1200f, 14000f) / sampleRate)).coerceIn(0.08f, 0.85f)
        } else 0.35f

        val pitchWin = 2048f // Smooth 43-46ms window eliminates buzz/crackling on vocals
        val pitchHalf = 1024f
        val pitchGuard = 96f // Safety read margin so pitch read never collides with live write pointer

        for (i in 0 until count) {
            var l = inL[i]
            var r = inR[i]

            ctrlCounter++
            val mono = (l + r) * 0.5f

            if (fx.grandTune.enabled || fx.harmonizer.enabled) {
                pitchBuf[pitchWrite] = mono
                pitchBufL[pitchWrite] = l
                pitchBufR[pitchWrite] = r
                pitchWrite = (pitchWrite + 1) and 4095
            }

            // 1. Noise Gate / Expander
            if (fx.gateExpander.enabled) {
                val absM = abs(mono)
                gateEnv += (if (absM > gateEnv) gateAtk else gateRel) * (absM - gateEnv)
                val envDb = DspMath.linToDb(gateEnv)
                if (envDb < fx.gateExpander.thresholdDb) {
                    val under = (fx.gateExpander.thresholdDb - envDb) * (fx.gateExpander.ratio - 1f) * 0.18f
                    val g = DspMath.dbToLin(-under.coerceIn(0f, 54f))
                    l *= g; r *= g
                }
            }

            // 2. Denoiser
            if (fx.denoiser.enabled) {
                val absM = abs(mono)
                val coeff = if (absM > denoiseEnv) 0.08f else 0.002f + (1f - fx.denoiser.smooth) * 0.01f
                denoiseEnv += coeff * (absM - denoiseEnv)
                val threshLin = DspMath.dbToLin(fx.denoiser.thresholdDb)
                if (denoiseEnv < threshLin) {
                    val ratio = (denoiseEnv / threshLin.coerceAtLeast(1e-5f)).coerceIn(0f, 1f)
                    val gate = ratio + (1f - ratio) * (1f - fx.denoiser.reduction)
                    l *= gate; r *= gate
                }
            }

            // 3. De-Reverb
            if (fx.deReverb.enabled) {
                val absM = abs(mono)
                deRevFast += (if (absM > deRevFast) 0.06f else 0.008f) * (absM - deRevFast)
                deRevSlow += 0.0008f * (absM - deRevSlow)
                val ratio = (deRevFast / (deRevSlow + 0.0005f)).coerceIn(0f, 2f)
                if (ratio < (0.85f + fx.deReverb.sensitivity * 0.35f)) {
                    val clamp = (1f - fx.deReverb.amount * fx.deReverb.tailClamp * 0.72f).coerceIn(0.18f, 1f)
                    l *= clamp; r *= clamp
                }
            }

            // 4. GRAND AUTO-TUNE (pitch-synchronous period-aligned shifter, 3-frame median tracker, real exponential retune slew, 3-band formant preservation)
            if (fx.grandTune.enabled) {
                val gt = fx.grandTune
                if (++samplesSinceDetect >= 256) {
                    samplesSinceDetect = 0
                    val rawDetected = estimatePitchHz()
                    if (rawDetected > 0f) {
                        // 3-frame median filter removes single-frame consonant chirps while tracking real melody immediately
                        val detected = if (prevPitchHz1 > 60f && prevPitchHz2 > 60f) {
                            val a = rawDetected; val b = prevPitchHz1; val c = prevPitchHz2
                            max(min(a, b), min(max(a, b), c))
                        } else rawDetected
                        prevPitchHz2 = prevPitchHz1
                        prevPitchHz1 = rawDetected
                        cachedPitchHz = detected

                        // Lock grain jump offset to an EXACT integer multiple of the vocal pitch period (eliminates hollow/watery comb phasing!)
                        val periodSamp = (sampleRate.toFloat() / detected).coerceIn(50f, 520f)
                        val nPeriods = (520f / periodSamp).roundToInt().coerceIn(2, 16)
                        targetSyncHalf = (nPeriods * periodSamp).coerceIn(180f, 920f)

                        val activeIntervals = if (gt.enabledNotes.isNotEmpty()) gt.enabledNotes else gt.scale.intervals
                        val (rawRatio, note) = DspMath.nearestScaleRatio(
                            detected,
                            gt.rootNote,
                            activeIntervals
                        )
                        cachedPitchNote = note

                        // Humanize-aware natural dead-zone preserves gentle micro-vibrato & emotion on held notes
                        val centsErr = abs((ln(rawRatio.coerceIn(0.65f, 1.55f)) / ln(2f)) * 1200f)
                        val hum = gt.humanize.coerceIn(0f, 1f)
                        val deadZoneCents = hum * 30f
                        val humanPull = if (deadZoneCents > 1f && centsErr < deadZoneCents) {
                            0.32f + 0.68f * (centsErr / deadZoneCents)
                        } else 1f
                        val strength = (gt.retuneAmount * gt.mix * humanPull).coerceIn(0f, 1f)
                        val gentlyClamped = rawRatio.coerceIn(0.78f, 1.28f)
                        targetTuneRatio = 1f + (gentlyClamped - 1f) * strength
                        tuneVoicedEnv = (tuneVoicedEnv + 0.55f).coerceAtMost(1f)
                    } else {
                        // Smoothly glide back to untouched natural 1.0x voice on breaths & unvoiced consonants
                        cachedPitchHz = 0f
                        cachedPitchNote = -1
                        prevPitchHz1 = 0f
                        prevPitchHz2 = 0f
                        targetTuneRatio = 1f
                        tuneVoicedEnv = (tuneVoicedEnv - 0.38f).coerceAtLeast(0f)
                    }
                    // Update 3-band formant preservation filters (body warmth + nasal control + presence air)
                    val semiShift = (ln(smoothRatio.coerceIn(0.7f, 1.4f)) / ln(2f)) * 12f
                    val desiredFormant = (-semiShift * gt.formantCorr.coerceIn(0f, 1f)).coerceIn(-5.8f, 5.8f)
                    if (abs(desiredFormant - lastFormantShift) > 0.12f) {
                        lastFormantShift = desiredFormant
                        tuneFormantBody.configure(FilterType.PEAK, 520f, -desiredFormant * 0.72f, 0.85f, sampleRate)
                        tuneFormantNasal.configure(FilterType.PEAK, 1380f, desiredFormant * 0.42f, 1.15f, sampleRate)
                        tuneFormantPresence.configure(FilterType.PEAK, 2850f, desiredFormant * 0.68f, 0.95f, sampleRate)
                    }
                }
                lastPitchHz = cachedPitchHz
                lastPitchNote = cachedPitchNote

                // Track sustained voiced duration for vibrato pre-delay & rate delay ramp
                if (tuneVoicedEnv > 0.35f) {
                    voicedTimeSec = (voicedTimeSec + 1f / sampleRate).coerceAtMost(10f)
                } else {
                    voicedTimeSec = (voicedTimeSec - 4f / sampleRate).coerceAtLeast(0f)
                }

                // True musical exponential slew rate matching retuneTimeMs (0ms = hard, 25ms = pop, 65ms+ = natural)
                val tauSec = (gt.retuneTimeMs.coerceIn(1.5f, 250f) / 1000f)
                val baseSlew = (1f - exp(-1f / (sampleRate * tauSec))).coerceIn(0.00018f, 0.035f)
                val slew = baseSlew * (1f - gt.humanize.coerceIn(0f, 1f) * 0.55f)
                smoothRatio += slew * (targetTuneRatio - smoothRatio)

                // Smooth period-locked grain half-width so note transitions stay completely click-free
                smoothSyncHalf += 0.015f * (targetSyncHalf - smoothSyncHalf)
                val tuneHalf = smoothSyncHalf.coerceIn(180f, 920f)
                val tuneWin = tuneHalf * 2f
                val tuneGuard = 64f

                val preDelaySec = (gt.vibratoPreDelayMs / 1000f).coerceIn(0f, 4f)
                val rateDelaySec = (gt.vibratoRateDelayMs / 1000f).coerceIn(0.02f, 4f)
                val vibDelayEnv = if (preDelaySec > 0.01f || gt.vibratoRateDelayMs > 10f) {
                    ((voicedTimeSec - preDelaySec) / rateDelaySec).coerceIn(0f, 1f)
                } else 1f
                vibPhase = (vibPhase + gt.vibratoRate / sampleRate) % 1.0
                val vibMod = if (gt.vibratoDepth > 0.5f) {
                    1f + DspMath.fastSinNorm(vibPhase.toFloat()) * (gt.vibratoDepth / 100f) * 0.020f * tuneVoicedEnv * vibDelayEnv
                } else 1f

                val activeRatio = (smoothRatio * vibMod).coerceIn(0.78f, 1.28f)
                val rateDelta = (1f - activeRatio).coerceIn(-0.45f, 0.45f)
                pitchPhase += rateDelta
                while (pitchPhase < 0f) pitchPhase += tuneWin
                while (pitchPhase >= tuneWin) pitchPhase -= tuneWin
                var p2 = pitchPhase + tuneHalf
                if (p2 >= tuneWin) p2 -= tuneWin
                val w1 = 0.5f - 0.5f * DspMath.fastCosNorm(pitchPhase / tuneWin)
                val w2 = 1f - w1
                var shiftedL = readBuf4k(pitchBufL, tuneGuard + pitchPhase) * w1 +
                    readBuf4k(pitchBufL, tuneGuard + p2) * w2
                var shiftedR = readBuf4k(pitchBufR, tuneGuard + pitchPhase) * w1 +
                    readBuf4k(pitchBufR, tuneGuard + p2) * w2
                if (abs(lastFormantShift) > 0.12f) {
                    shiftedL = tuneFormantPresence.processLeft(tuneFormantNasal.processLeft(tuneFormantBody.processLeft(shiftedL)))
                    shiftedR = tuneFormantPresence.processRight(tuneFormantNasal.processRight(tuneFormantBody.processRight(shiftedR)))
                }
                // Delay-matched unshifted stereo consonant path keeps exact phase alignment & stereo width
                val alignedDryL = readBuf4k(pitchBufL, tuneGuard + tuneHalf)
                val alignedDryR = readBuf4k(pitchBufR, tuneGuard + tuneHalf)
                val outG = DspMath.dbToLin(gt.volumeDb.coerceIn(-12f, 6f))
                val devNorm = (abs(activeRatio - 1f) / 0.012f).coerceIn(0f, 1f)
                val targetWetMix = (tuneVoicedEnv * devNorm).coerceIn(0f, 1f)
                tuneWetMix += 0.008f * (targetWetMix - tuneWetMix)
                l = (alignedDryL * (1f - tuneWetMix) + shiftedL * tuneWetMix) * outG
                r = (alignedDryR * (1f - tuneWetMix) + shiftedR * tuneWetMix) * outG
            } else {
                lastPitchNote = -1; lastPitchHz = 0f
                smoothRatio = 1f; targetTuneRatio = 1f; tuneVoicedEnv = 0f
                tuneWetMix = 0f; voicedTimeSec = 0f; prevPitchHz1 = 0f; prevPitchHz2 = 0f
            }

            // 5. Vocal Harmonizer (smooth 2048-sample dual grain shifter with safe guard offset)
            if (fx.harmonizer.enabled) {
                harmPhase1 += (1f - harmR1).coerceIn(-0.75f, 0.75f)
                harmPhase2 += (1f - harmR2).coerceIn(-0.75f, 0.75f)
                while (harmPhase1 < 0f) harmPhase1 += pitchWin
                while (harmPhase1 >= pitchWin) harmPhase1 -= pitchWin
                while (harmPhase2 < 0f) harmPhase2 += pitchWin
                while (harmPhase2 >= pitchWin) harmPhase2 -= pitchWin
                var hp1b = harmPhase1 + pitchHalf; if (hp1b >= pitchWin) hp1b -= pitchWin
                var hp2b = harmPhase2 + pitchHalf; if (hp2b >= pitchWin) hp2b -= pitchWin
                val w1 = 0.5f - 0.5f * DspMath.fastCosNorm(harmPhase1 / pitchWin)
                val w2 = 0.5f - 0.5f * DspMath.fastCosNorm(harmPhase2 / pitchWin)
                val h1 = readPitchDelayed(pitchGuard + harmPhase1) * w1 + readPitchDelayed(pitchGuard + hp1b) * (1f - w1)
                val h2 = readPitchDelayed(pitchGuard + harmPhase2) * w2 + readPitchDelayed(pitchGuard + hp2b) * (1f - w2)
                val spread = fx.harmonizer.spread.coerceIn(0f, 1f)
                val mix = fx.harmonizer.mix.coerceIn(0f, 1f) * 0.58f
                l = l * (1f - mix * 0.25f) + ((h1 * (0.5f + spread * 0.45f) + h2 * (0.5f - spread * 0.35f)) * 0.5f) * mix
                r = r * (1f - mix * 0.25f) + ((h2 * (0.5f + spread * 0.45f) + h1 * (0.5f - spread * 0.35f)) * 0.5f) * mix
            }

            // 6. Tune EQ
            if (fx.tuneEq.enabled) {
                l = tuneEqHigh.processLeft(tuneEqMid.processLeft(tuneEqLow.processLeft(tuneEqHp.processLeft(l))))
                r = tuneEqHigh.processRight(tuneEqMid.processRight(tuneEqLow.processRight(tuneEqHp.processRight(r))))
            }

            // 7. Vocal Enhancer
            if (fx.vocalEnhancer.enabled) {
                val eL = enhAir.processLeft(enhMid.processLeft(enhLow.processLeft(l)))
                val eR = enhAir.processRight(enhMid.processRight(enhLow.processRight(r)))
                val m = fx.vocalEnhancer.mix
                l = l * (1f - m) + eL * m; r = r * (1f - m) + eR * m
            }

            // 8. De-Esser
            if (fx.deEsser.enabled) {
                val sib = abs(deEssBand.processMono((l + r) * 0.5f))
                deEssEnv += (if (sib > deEssEnv) 0.12f else 0.004f) * (sib - deEssEnv)
                val thresh = DspMath.dbToLin(fx.deEsser.thresholdDb)
                if (deEssEnv > thresh) {
                    val over = (deEssEnv / thresh.coerceAtLeast(1e-5f)).coerceIn(1f, 6f)
                    val att = (1f - ((over - 1f) / 5f) * fx.deEsser.reduction * 0.7f).coerceIn(0.25f, 1f)
                    l *= att; r *= att
                }
            }

            // 9. Vocal Leveler
            if (fx.vocalLeveler.enabled) {
                val absM = abs((l + r) * 0.5f)
                val alpha = 0.0004f + fx.vocalLeveler.speed * 0.003f
                levelerEnv += alpha * (absM - levelerEnv)
                if (levelerEnv > 0.002f) {
                    val target = DspMath.dbToLin(fx.vocalLeveler.targetDb)
                    val gainDb = DspMath.linToDb(target / levelerEnv).coerceIn(-fx.vocalLeveler.rangeDb, fx.vocalLeveler.rangeDb)
                    val g = DspMath.dbToLin(gainDb * 0.6f)
                    l *= g; r *= g
                }
            }

            // 10. Guitar Amp / Drive
            if (fx.guitarAmp.enabled) {
                val g = 1f + fx.guitarAmp.gain * 9f
                var aL = tanh(l * g) * 0.7f
                var aR = tanh(r * g) * 0.7f
                aL = ampCabLp.processLeft(ampHigh.processLeft(ampMid.processLeft(ampLow.processLeft(aL))))
                aR = ampCabLp.processRight(ampHigh.processRight(ampMid.processRight(ampLow.processRight(aR))))
                val m = fx.guitarAmp.mix
                l = l * (1f - m) + aL * m; r = r * (1f - m) + aR * m
            }

            // 11. 3-Band Console EQ
            if (fx.eq3Band.enabled) {
                for (b in 0 until 3) {
                    l = eq3Filters[b].processLeft(l)
                    r = eq3Filters[b].processRight(r)
                }
            }

            // 12. PEQ-2 / Equalizer Pro (7-Band)
            if (fx.peq2.enabled) {
                for (b in 0 until 7) {
                    l = peqFilters[b].processLeft(l)
                    r = peqFilters[b].processRight(r)
                }
            }

            // 13. 4-Band EQ
            if (fx.eq4Band.enabled) {
                for (b in 0 until 4) {
                    l = eq4Filters[b].processLeft(l)
                    r = eq4Filters[b].processRight(r)
                }
            }

            // 14. Dynamic EQ
            if (fx.dynamicEq.enabled) {
                val absM = abs((l + r) * 0.5f)
                dynEnv += (if (absM > dynEnv) 0.03f else 0.002f) * (absM - dynEnv)
                val envDb = DspMath.linToDb(dynEnv)
                val dynCut = if (envDb > fx.dynamicEq.midThreshDb) {
                    ((envDb - fx.dynamicEq.midThreshDb) * 0.45f).coerceIn(0f, abs(fx.dynamicEq.midRangeDb))
                } else 0f
                if (ctrlCounter % 16 == 0) dynMid.configure(FilterType.PEAK, fx.dynamicEq.midFreqHz, -dynCut, 1.8f, sampleRate)
                l = dynHigh.processLeft(dynMid.processLeft(dynLow.processLeft(l)))
                r = dynHigh.processRight(dynMid.processRight(dynLow.processRight(r)))
            }

            // 15. Compressor (uses precomputed compAtk / compRel)
            if (fx.compressor.enabled) {
                val cp = fx.compressor
                val absM = max(abs(l), abs(r))
                compEnv += (if (absM > compEnv) compAtk else compRel) * (absM - compEnv)
                val inDb = DspMath.linToDb(compEnv)
                val outDb = DspMath.evalCompressorOutputDb(inDb, cp.thresholdDb, cp.ratio, cp.kneeDb, cp.makeupDb)
                val gr = (outDb - cp.makeupDb - inDb).coerceIn(-cp.rangeDb, 0f)
                if (gr < maxGr) maxGr = gr
                val gain = DspMath.dbToLin((gr + cp.makeupDb.coerceIn(-6f, 10f)) * cp.amount).coerceIn(0.08f, 2.8f)
                l *= gain; r *= gain
            }

            // 16. MBC (True Stereo 3-Band Crossover Multiband Compressor)
            if (fx.multibandComp.enabled) {
                val mb = fx.multibandComp
                mbLowLpL += mbLowAlpha * (l - mbLowLpL)
                mbLowLpR += mbLowAlpha * (r - mbLowLpR)
                val lowL = mbLowLpL; val lowR = mbLowLpR
                val remL = l - lowL; val remR = r - lowR
                mbHighLpL += mbHighAlpha * (remL - mbHighLpL)
                mbHighLpR += mbHighAlpha * (remR - mbHighLpR)
                val midL = mbHighLpL; val midR = mbHighLpR
                val highL = remL - midL; val highR = remR - midR

                val grL = applySimpleCompEnv(max(abs(lowL), abs(lowR)), mbEnvL, mb.lowThreshDb, mb.lowRatio) { mbEnvL = it }
                val grM = applySimpleCompEnv(max(abs(midL), abs(midR)), mbEnvM, mb.midThreshDb, mb.midRatio) { mbEnvM = it }
                val grH = applySimpleCompEnv(max(abs(highL), abs(highR)), mbEnvH, mb.highThreshDb, mb.highRatio) { mbEnvH = it }
                if (grL < maxMbL) maxMbL = grL
                if (grM < maxMbM) maxMbM = grM
                if (grH < maxMbH) maxMbH = grH

                val gL = DspMath.dbToLin(grL + mb.lowGainDb)
                val gM = DspMath.dbToLin(grM + mb.midGainDb)
                val gH = DspMath.dbToLin(grH + mb.highGainDb)
                l = lowL * gL + midL * gM + highL * gH
                r = lowR * gL + midR * gM + highR * gH
            }

            // 17. One-Knob Punchy
            if (fx.oneKnobPunchy.enabled) {
                val p = fx.oneKnobPunchy.punch.coerceIn(0f, 1f)
                val drive = 1f + p * 2.4f
                val satL = tanh(l * drive) / tanh(drive)
                val satR = tanh(r * drive) / tanh(drive)
                val boost = 1f + p * 0.25f
                l = (l * (1f - p * 0.55f) + satL * (p * 0.55f)) * boost
                r = (r * (1f - p * 0.55f) + satR * (p * 0.55f)) * boost
            }

            // 18. Saturator
            if (fx.saturator.enabled) {
                val drv = 1f + fx.saturator.drive * 4.5f
                val wL = tanh(l * drv); val wR = tanh(r * drv)
                satLp += (0.15f + fx.saturator.tone * 0.8f) * (((wL + wR) * 0.5f) - satLp)
                val mix = fx.saturator.mix
                l = l * (1f - mix) + (wL * 0.7f + satLp * 0.3f) * mix
                r = r * (1f - mix) + (wR * 0.7f + satLp * 0.3f) * mix
            }

            // 19. Tremolo
            if (fx.tremolo.enabled) {
                tremPhase = (tremPhase + fx.tremolo.rateHz / sampleRate) % 1.0
                val lfoL = 1f - fx.tremolo.depth * (0.5f + 0.5f * DspMath.fastSinNorm(tremPhase.toFloat()))
                val lfoR = 1f - fx.tremolo.depth * (0.5f + 0.5f * DspMath.fastSinNorm((tremPhase + fx.tremolo.stereoPhase * 0.5).toFloat()))
                l *= lfoL; r *= lfoR
            }

            // 20-23. Modulation delay line (separate LFO phases prevent speed-collision crackling!)
            modBufL[modIdx] = l; modBufR[modIdx] = r
            if (fx.chorus.enabled) {
                chorusPhase = (chorusPhase + fx.chorus.rateHz / sampleRate) % 1.0
                val depthS = 240f * fx.chorus.depth.coerceIn(0f, 1f)
                val modL = 320f + DspMath.fastSinNorm(chorusPhase.toFloat()) * depthS
                val modR = 360f + DspMath.fastSinNorm((chorusPhase + 0.5).toFloat()) * depthS
                val dL = readModBuf(modBufL, modL)
                val dR = readModBuf(modBufR, modR)
                val m = fx.chorus.mix.coerceIn(0f, 1f)
                l = transparentLimit(l * (1f - m * 0.35f) + (dL * 0.85f + dR * 0.25f) * m * 1.08f, 0.98f)
                r = transparentLimit(r * (1f - m * 0.35f) + (dR * 0.85f + dL * 0.25f) * m * 1.08f, 0.98f)
            }
            if (fx.chorusEnsemble.enabled) {
                ensPhase = (ensPhase + fx.chorusEnsemble.rateHz / sampleRate) % 1.0
                val d = 320f * fx.chorusEnsemble.depth.coerceIn(0f, 1f)
                val e1 = readModBuf(modBufL, 380f + DspMath.fastSinNorm(ensPhase.toFloat()) * d)
                val e2 = readModBuf(modBufR, 540f + DspMath.fastSinNorm((ensPhase + 0.33).toFloat()) * d)
                val e3 = readModBuf(modBufL, 690f + DspMath.fastSinNorm((ensPhase + 0.66).toFloat()) * d)
                val e4 = readModBuf(modBufR, 460f + DspMath.fastSinNorm((ensPhase + 0.5).toFloat()) * d)
                val m = fx.chorusEnsemble.mix.coerceIn(0f, 1f); val w = fx.chorusEnsemble.width.coerceIn(0f, 1f)
                val wetL = (e1 * 0.55f + e3 * 0.45f) * (0.9f + w * 0.15f)
                val wetR = (e2 * 0.55f + e4 * 0.45f) * (0.9f + w * 0.15f)
                l = transparentLimit(l * (1f - m * 0.45f) + wetL * m * 1.05f, 0.98f)
                r = transparentLimit(r * (1f - m * 0.45f) + wetR * m * 1.05f, 0.98f)
            }
            if (fx.flanger.enabled) {
                flangerPhase = (flangerPhase + fx.flanger.rateHz / sampleRate) % 1.0
                val depthF = 258f * fx.flanger.depth.coerceIn(0f, 1f)
                val delayL = 22f + (0.5f + 0.5f * DspMath.fastSinNorm(flangerPhase.toFloat())) * depthF
                val delayR = 22f + (0.5f + 0.5f * DspMath.fastSinNorm((flangerPhase + 0.25).toFloat())) * depthF
                val fL = readModBuf(modBufL, delayL)
                val fR = readModBuf(modBufR, delayR)
                val fb = fx.flanger.feedback.coerceIn(0f, 0.84f) * 0.78f
                modBufL[modIdx] = transparentLimit(l + fL * fb, 1.0f)
                modBufR[modIdx] = transparentLimit(r + fR * fb, 1.0f)
                val m = fx.flanger.mix.coerceIn(0f, 1f)
                l = transparentLimit(l * (1f - m * 0.5f) + fL * m * 0.88f, 0.98f)
                r = transparentLimit(r * (1f - m * 0.5f) + fR * m * 0.88f, 0.98f)
            }
            if (fx.phaser.enabled) {
                phaserPhase = (phaserPhase + fx.phaser.rateHz / sampleRate) % 1.0
                val sweep = (0.08f + (0.5f + 0.5f * DspMath.fastSinNorm(phaserPhase.toFloat())) * 0.80f * fx.phaser.depth.coerceIn(0f, 1f)).coerceIn(0.06f, 0.88f)
                val fb = fx.phaser.feedback.coerceIn(0f, 0.82f) * 0.68f
                var sig = transparentLimit((l + r) * 0.5f + phaserLp * fb, 1.0f)
                for (s in 0 until 4) {
                    val y = (-sweep * sig + phaserAp[s]).coerceIn(-1.1f, 1.1f)
                    phaserAp[s] = (sig + sweep * y).coerceIn(-1.1f, 1.1f)
                    sig = y
                }
                phaserLp = if (abs(sig) < 1e-18f) 0f else sig
                val m = fx.phaser.mix.coerceIn(0f, 1f)
                l = transparentLimit(l * (1f - m) + (l + sig * 0.88f) * m, 0.98f)
                r = transparentLimit(r * (1f - m) + (r - sig * 0.88f) * m, 0.98f)
            }
            modIdx = (modIdx + 1) and 2047

            // 24. Insert Ping-Pong Delay
            if (fx.pingPongDelay.enabled) {
                insertDelay.process(l, r, fx.pingPongDelay, tmpPair)
                l = tmpPair[0]; r = tmpPair[1]
            }

            // 25. Insert Stereo Reverb
            if (fx.stereoReverb.enabled) {
                insertReverb.process(l, r, fx.stereoReverb, tmpPair)
                l = tmpPair[0]; r = tmpPair[1]
            }

            // 26. Telephone FX
            if (fx.telephone.enabled) {
                val pL = tanh(phoneLp.processLeft(phoneHp.processLeft(l)) * (1f + fx.telephone.grit * 3f))
                val pR = tanh(phoneLp.processRight(phoneHp.processRight(r)) * (1f + fx.telephone.grit * 3f))
                val m = fx.telephone.mix
                l = l * (1f - m) + pL * m; r = r * (1f - m) + pR * m
            }

            // 27. Underwater FX (smoothly throttled filter update)
            if (fx.underwater.enabled) {
                waterPhase = (waterPhase + (0.35 + fx.underwater.wobble * 1.2) / sampleRate) % 1.0
                if (ctrlCounter % 64 == 0) {
                    val wobHz = fx.underwater.cutoffHz * (0.75f + 0.35f * sin(2.0 * PI * waterPhase).toFloat())
                    waterLp.configure(FilterType.LOW_PASS, wobHz.coerceIn(140f, 3500f), 0f, 0.7f + fx.underwater.resonance * 2.0f, sampleRate)
                }
                val uL = waterLp.processLeft(l); val uR = waterLp.processRight(r)
                val m = fx.underwater.mix
                l = l * (1f - m) + uL * m; r = r * (1f - m) + uR * m
            }

            // 28. Track Brickwall Limiter
            if (fx.limiter.enabled) {
                l *= limDrive; r *= limDrive
                val peak = max(abs(l), abs(r))
                val targetG = if (peak > limCeil) limCeil / peak else 1f
                limEnv = if (targetG < limEnv) targetG else limEnv + limRel * (targetG - limEnv)
                val gr = DspMath.linToDb(limEnv).coerceAtMost(0f)
                if (gr < maxGr) maxGr = gr
                l *= limEnv; r *= limEnv
            }

            // Transparent soft safety limiter: zero distortion below 0.82, smooth peaks above
            inL[i] = transparentLimit(l, 0.96f)
            inR[i] = transparentLimit(r, 0.96f)
        }

        extendedFx.processBlock(inL, inR, count, fx)
        lastGrDb = maxGr
        lastMbGr = Triple(maxMbL, maxMbM, maxMbH)
    }

    private fun transparentLimit(x: Float, ceiling: Float): Float {
        if (!x.isFinite()) return 0f
        val knee = ceiling * 0.85f
        val a = abs(x)
        if (a <= knee) return x
        val range = (ceiling - knee).coerceAtLeast(0.05f)
        val out = knee + range * tanh((a - knee) / range)
        return if (x >= 0f) out else -out
    }

    private inline fun applySimpleCompEnv(absSample: Float, currentEnv: Float, threshDb: Float, ratio: Float, updateEnv: (Float) -> Unit): Float {
        val next = currentEnv + (if (absSample > currentEnv) 0.015f else 0.0015f) * (absSample - currentEnv)
        updateEnv(next)
        val inDb = DspMath.linToDb(next)
        if (inDb <= threshDb) return 0f
        return ((threshDb + (inDb - threshDb) / ratio.coerceAtLeast(1f)) - inDb).coerceAtMost(0f)
    }

    private fun updateCoefficients(fx: TrackFxChain) {
        if (fx.tuneEq.enabled) {
            tuneEqHp.configure(FilterType.HIGH_PASS, fx.tuneEq.lowCutHz, 0f, 0.7f, sampleRate)
            tuneEqLow.configure(FilterType.LOW_SHELF, 220f, fx.tuneEq.warmthDb, 0.8f, sampleRate)
            tuneEqMid.configure(FilterType.PEAK, 2800f, fx.tuneEq.presenceDb, 1.4f, sampleRate)
            tuneEqHigh.configure(FilterType.HIGH_SHELF, 9500f, fx.tuneEq.airDb, 0.8f, sampleRate)
        }
        if (fx.vocalEnhancer.enabled) {
            enhLow.configure(FilterType.LOW_SHELF, 180f, fx.vocalEnhancer.body * 5f, 0.8f, sampleRate)
            enhMid.configure(FilterType.PEAK, 3200f, fx.vocalEnhancer.clarity * 6f, 1.3f, sampleRate)
            enhAir.configure(FilterType.HIGH_SHELF, 10000f, fx.vocalEnhancer.air * 6.5f, 0.75f, sampleRate)
        }
        if (fx.deEsser.enabled) deEssBand.configure(FilterType.BAND_PASS, fx.deEsser.freqHz, 0f, 2.2f, sampleRate)
        if (fx.eq3Band.enabled) {
            eq3Filters[0].configure(FilterType.LOW_SHELF, 160f, fx.eq3Band.lowGainDb, 0.8f, sampleRate)
            eq3Filters[1].configure(FilterType.PEAK, fx.eq3Band.midFreqHz, fx.eq3Band.midGainDb, 1.3f, sampleRate)
            eq3Filters[2].configure(FilterType.HIGH_SHELF, 6500f, fx.eq3Band.highGainDb, 0.8f, sampleRate)
        }
        if (fx.peq2.enabled) {
            fx.peq2.bands.forEachIndexed { idx, band ->
                if (idx < peqFilters.size) peqFilters[idx].configure(band.type, band.freqHz, band.gainDb, band.q, sampleRate)
            }
        }
        if (fx.eq4Band.enabled) {
            eq4Filters[0].configure(FilterType.LOW_SHELF, fx.eq4Band.lowFreqHz, fx.eq4Band.lowGainDb, 0.8f, sampleRate)
            eq4Filters[1].configure(FilterType.PEAK, 420f, fx.eq4Band.lowMidGainDb, 1.2f, sampleRate)
            eq4Filters[2].configure(FilterType.PEAK, fx.eq4Band.midFreqHz, fx.eq4Band.highMidGainDb, 1.3f, sampleRate)
            eq4Filters[3].configure(FilterType.HIGH_SHELF, fx.eq4Band.highFreqHz, fx.eq4Band.highGainDb, 0.8f, sampleRate)
        }
        if (fx.dynamicEq.enabled) {
            dynLow.configure(FilterType.LOW_SHELF, 160f, fx.dynamicEq.lowGainDb, 0.8f, sampleRate)
            dynHigh.configure(FilterType.HIGH_SHELF, 8500f, fx.dynamicEq.highGainDb, 0.8f, sampleRate)
        }
        if (fx.guitarAmp.enabled) {
            ampLow.configure(FilterType.LOW_SHELF, 180f, (fx.guitarAmp.bass - 0.5f) * 14f, 0.8f, sampleRate)
            ampMid.configure(FilterType.PEAK, 900f, (fx.guitarAmp.mid - 0.5f) * 14f, 1.2f, sampleRate)
            ampHigh.configure(FilterType.HIGH_SHELF, 3200f, (fx.guitarAmp.treble - 0.5f) * 12f, 0.8f, sampleRate)
            ampCabLp.configure(FilterType.LOW_PASS, 2200f + (1f - fx.guitarAmp.cabinet) * 5800f, 0f, 0.9f, sampleRate)
        }
        if (fx.telephone.enabled) {
            phoneHp.configure(FilterType.HIGH_PASS, fx.telephone.lowCutHz, 0f, 0.9f, sampleRate)
            phoneLp.configure(FilterType.LOW_PASS, fx.telephone.highCutHz, 0f, 0.9f, sampleRate)
        }
    }

    private fun readPitchDelayed(delaySamples: Float): Float = readBuf4k(pitchBuf, delaySamples)

    private fun readBuf4k(buf: FloatArray, delaySamples: Float): Float {
        var r = pitchWrite - 1 - delaySamples
        while (r < 0f) r += 4096f
        val i0 = r.toInt() and 4095
        val i1 = (i0 + 1) and 4095
        val frac = r - floor(r)
        return buf[i0] * (1f - frac) + buf[i1] * frac
    }

    private fun readModBuf(buf: FloatArray, delaySamples: Float): Float {
        var r = modIdx - delaySamples
        while (r < 0f) r += 2048f
        val i0 = r.toInt() and 2047
        val i1 = (i0 + 1) and 2047
        val frac = r - floor(r)
        return buf[i0] * (1f - frac) + buf[i1] * frac
    }

    private fun autocorrAtLag(lag: Int, window: Int): Float {
        var corr = 0f
        for (i in 0 until window) {
            val a = pitchBuf[(pitchWrite - window + i + 4096) and 4095]
            val b = pitchBuf[(pitchWrite - window + i - lag + 4096) and 4095]
            corr += a * b
        }
        return corr
    }

    private fun estimatePitchHz(): Float {
        val window = 1024
        val minLag = (sampleRate / 700).coerceAtLeast(32)
        val maxLag = (sampleRate / 85).coerceAtMost(560)
        var energy = 0f
        for (i in 0 until window step 2) {
            val s = pitchBuf[(pitchWrite - window + i + 4096) and 4095]
            energy += s * s
        }
        // Lower energy gate so soft/quiet vocals are still tracked accurately
        if (energy < 0.004f) {
            octaveJumpConfirm = 0
            return 0f
        }
        var bestLag = -1
        var bestCorr = 0f
        for (lag in minLag..maxLag step 2) {
            var corr = 0f
            for (i in 0 until window step 2) {
                val a = pitchBuf[(pitchWrite - window + i + 4096) and 4095]
                val b = pitchBuf[(pitchWrite - window + i - lag + 4096) and 4095]
                corr += a * b
            }
            if (corr > bestCorr) {
                bestCorr = corr
                bestLag = lag
            }
        }
        // Strict voiced gate prevents shifting breaths/sibilants (s, t, f, k)
        if (bestLag <= 0 || bestCorr < energy * 0.40f) {
            octaveJumpConfirm = 0
            return 0f
        }
        // Exact single-sample refinement around the coarse lag peak (fixes step-2 loss & edge skew)
        val cMin = (bestLag - 1).coerceAtLeast(minLag)
        val cMax = (bestLag + 1).coerceAtMost(maxLag)
        var fineLag = bestLag
        var fineCorr = -1f
        for (lag in cMin..cMax) {
            val c = autocorrAtLag(lag, window)
            if (c > fineCorr) {
                fineCorr = c
                fineLag = lag
            }
        }
        val prevC = if (fineLag > minLag) autocorrAtLag(fineLag - 1, window) else fineCorr
        val nextC = if (fineLag < maxLag) autocorrAtLag(fineLag + 1, window) else fineCorr
        val denom = (prevC - 2f * fineCorr + nextC)
        val shift = if (abs(denom) > 1e-6f) ((prevC - nextC) / (2f * denom)).coerceIn(-0.5f, 0.5f) else 0f
        val refinedLag = (fineLag + shift).coerceIn(minLag.toFloat(), maxLag.toFloat())
        val hz = sampleRate.toFloat() / refinedLag
        // Confirmed octave-jump guard: blocks brief glitches but tracks real octave leaps after 4 frames
        if (cachedPitchHz > 60f) {
            val ratio = hz / cachedPitchHz
            if ((ratio in 1.88f..2.12f) || (ratio in 0.47f..0.53f)) {
                octaveJumpConfirm++
                if (octaveJumpConfirm < 4) {
                    return cachedPitchHz
                }
            }
        }
        octaveJumpConfirm = 0
        return hz
    }

    fun reset() {
        pitchBuf.fill(0f); pitchBufL.fill(0f); pitchBufR.fill(0f)
        modBufL.fill(0f); modBufR.fill(0f)
        pitchWrite = 0; pitchPhase = 0f; harmPhase1 = 0f; harmPhase2 = 0f; vibPhase = 0.0
        smoothRatio = 1f; targetTuneRatio = 1f; tuneVoicedEnv = 0f; tuneWetMix = 0f
        voicedTimeSec = 0f; samplesSinceDetect = 0
        cachedPitchHz = 0f; cachedPitchNote = -1; octaveJumpConfirm = 0
        prevPitchHz1 = 0f; prevPitchHz2 = 0f; targetSyncHalf = 512f; smoothSyncHalf = 512f
        lastPitchHz = 0f; lastPitchNote = -1; lastFormantShift = 0f
        tuneFormantBody.reset(); tuneFormantNasal.reset(); tuneFormantPresence.reset()
        insertReverb.reset(); insertDelay.reset(); extendedFx.reset()
        peqFilters.forEach { it.reset() }; eq3Filters.forEach { it.reset() }; eq4Filters.forEach { it.reset() }
        limEnv = 1f; compEnv = 0f; gateEnv = 0f
    }
}

class MasterDspProcessor(private val sampleRate: Int = 44100) {
    private val eq = Array(4) { BiquadFilter() }
    private var limEnv = 1f
    private var lastEqLow = Float.NaN
    private var lastEqLowMid = Float.NaN
    private var lastEqHighMid = Float.NaN
    private var lastEqHigh = Float.NaN

    var peakL = 0f; private set
    var peakR = 0f; private set
    var rmsL = 0f; private set
    var rmsR = 0f; private set
    var grDb = 0f; private set
    var correlation = 0f; private set

    fun processBlock(lBuf: FloatArray, rBuf: FloatArray, count: Int, p: MasterParams) {
        val useEq = abs(p.eqLowDb) >= 0.05f || abs(p.eqLowMidDb) >= 0.05f ||
            abs(p.eqHighMidDb) >= 0.05f || abs(p.eqHighDb) >= 0.05f
        if (useEq && (p.eqLowDb != lastEqLow || p.eqLowMidDb != lastEqLowMid ||
                p.eqHighMidDb != lastEqHighMid || p.eqHighDb != lastEqHigh)
        ) {
            eq[0].configure(FilterType.LOW_SHELF, 110f, p.eqLowDb, 0.8f, sampleRate)
            eq[1].configure(FilterType.PEAK, 420f, p.eqLowMidDb, 1.1f, sampleRate)
            eq[2].configure(FilterType.PEAK, 2400f, p.eqHighMidDb, 1.2f, sampleRate)
            eq[3].configure(FilterType.HIGH_SHELF, 8500f, p.eqHighDb, 0.8f, sampleRate)
            lastEqLow = p.eqLowDb
            lastEqLowMid = p.eqLowMidDb
            lastEqHighMid = p.eqHighMidDb
            lastEqHigh = p.eqHighDb
        }

        val ceil = DspMath.dbToLin(p.limiterCeilingDb.coerceIn(-6f, -0.1f))
        val thresh = DspMath.dbToLin(p.limiterThresholdDb.coerceIn(-18f, 0f))
        // Transparent makeup: gentle boost only when threshold is below ceiling, never slams into tanh!
        val driveGain = if (p.limiterThresholdDb < p.limiterCeilingDb - 0.5f) {
            (ceil / thresh.coerceAtLeast(0.25f)).coerceIn(1f, 1.6f)
        } else 1f
        val rel = 1f - exp(-1f / (sampleRate * (p.limiterReleaseMs.coerceAtLeast(25f) / 1000f)))
        val width = p.stereoWidth.coerceIn(0f, 1.8f)
        val useMs = abs(width - 1f) > 0.02f
        val masterGain = p.gain.coerceIn(0f, 1.5f)

        var pkL = 0f; var pkR = 0f; var sqL = 0f; var sqR = 0f; var corrNum = 0f; var minLim = 1f

        for (i in 0 until count) {
            var l = lBuf[i] * masterGain
            var r = rBuf[i] * masterGain
            if (useEq) {
                for (b in 0 until 4) {
                    l = eq[b].processLeft(l)
                    r = eq[b].processRight(r)
                }
            }
            if (useMs) {
                val mid = (l + r) * 0.5f
                val side = (l - r) * 0.5f * width
                l = mid + side
                r = mid - side
            }
            l *= driveGain
            r *= driveGain
            val peak = max(abs(l), abs(r))
            val targetG = if (peak > ceil) ceil / peak else 1f
            limEnv = if (targetG < limEnv) targetG else limEnv + rel * (targetG - limEnv)
            if (limEnv < minLim) minLim = limEnv
            l = transparentMasterLimit(l * limEnv, ceil)
            r = transparentMasterLimit(r * limEnv, ceil)
            lBuf[i] = l; rBuf[i] = r
            val al = abs(l); val ar = abs(r)
            if (al > pkL) pkL = al; if (ar > pkR) pkR = ar
            sqL += l * l; sqR += r * r; corrNum += l * r
        }

        peakL = pkL; peakR = pkR
        rmsL = sqrt((sqL / count.coerceAtLeast(1)).coerceAtLeast(0f))
        rmsR = sqrt((sqR / count.coerceAtLeast(1)).coerceAtLeast(0f))
        grDb = DspMath.linToDb(minLim).coerceAtMost(0f)
        correlation = (corrNum / sqrt(sqL * sqR).coerceAtLeast(1e-7f)).coerceIn(-1f, 1f)
    }

    private fun transparentMasterLimit(x: Float, ceil: Float): Float {
        if (!x.isFinite()) return 0f
        val knee = ceil * 0.85f
        val a = abs(x)
        if (a <= knee) return x
        val range = (ceil - knee).coerceAtLeast(0.04f)
        val out = knee + range * tanh((a - knee) / range)
        return if (x >= 0f) out else -out
    }

    fun reset() {
        eq.forEach { it.reset() }
        limEnv = 1f
        lastEqLow = Float.NaN
        lastEqLowMid = Float.NaN
        lastEqHighMid = Float.NaN
        lastEqHigh = Float.NaN
    }
}
