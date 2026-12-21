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

    private val preDelayBuf = FloatArray((sampleRate * 0.16f).toInt().coerceAtLeast(128))
    private var preDelayIdx = 0

    fun process(inL: Float, inR: Float, p: StereoReverbParams, out: FloatArray) {
        val preSamp = ((p.preDelayMs / 1000f) * sampleRate).toInt().coerceIn(0, preDelayBuf.size - 1)
        val monoIn = (inL + inR) * 0.5f
        if (!p.freeze) {
            preDelayBuf[preDelayIdx] = monoIn
        }
        var readIdx = preDelayIdx - preSamp
        if (readIdx < 0) readIdx += preDelayBuf.size
        val delayed = if (p.freeze) 0f else preDelayBuf[readIdx] * (0.20f + p.mass * 0.15f)
        preDelayIdx = (preDelayIdx + 1) % preDelayBuf.size

        val fb = if (p.freeze) 0.992f else 0.56f + p.roomSize.coerceIn(0f, 1f) * 0.36f
        val damp = p.damping.coerceIn(0f, 0.92f) * 0.6f

        var wetL = 0f
        var wetR = 0f
        for (i in 0 until 4) {
            val cL = combsL[i]; val idxL = combIdxL[i]; val yL = cL[idxL]
            combLpL[i] = yL * (1f - damp) + combLpL[i] * damp
            cL[idxL] = delayed + combLpL[i] * fb
            combIdxL[i] = (idxL + 1) % cL.size
            wetL += yL

            val cR = combsR[i]; val idxR = combIdxR[i]; val yR = cR[idxR]
            combLpR[i] = yR * (1f - damp) + combLpR[i] * damp
            cR[idxR] = delayed + combLpR[i] * fb
            combIdxR[i] = (idxR + 1) % cR.size
            wetR += yR
        }

        for (i in 0 until 2) {
            val aL = apsL[i]; val idxL = apIdxL[i]; val bufL = aL[idxL]
            val outL = -wetL + bufL
            aL[idxL] = wetL + bufL * 0.5f
            apIdxL[i] = (idxL + 1) % aL.size
            wetL = outL

            val aR = apsR[i]; val idxR = apIdxR[i]; val bufR = aR[idxR]
            val outR = -wetR + bufR
            aR[idxR] = wetR + bufR * 0.5f
            apIdxR[i] = (idxR + 1) % aR.size
            wetR = outR
        }

        val mid = (wetL + wetR) * 0.5f
        val side = (wetL - wetR) * 0.5f * (0.2f + p.width * 1.4f)
        val dryG = p.dry.coerceIn(0f, 1.2f)
        val wetG = p.mix.coerceIn(0f, 1.2f)
        out[0] = inL * dryG + (mid + side) * wetG
        out[1] = inR * dryG + (mid - side) * wetG
    }

    fun reset() {
        combsL.forEach { it.fill(0f) }; combsR.forEach { it.fill(0f) }
        apsL.forEach { it.fill(0f) }; apsR.forEach { it.fill(0f) }
        combLpL.fill(0f); combLpR.fill(0f); preDelayBuf.fill(0f)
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

        val fb = p.feedback.coerceIn(0f, 0.88f)
        bufL[idx] = (inL + inR) * 0.5f + lpR * fb
        bufR[idx] = lpL * fb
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
    private var pitchWrite = 0
    private var pitchPhase = 0f
    private var harmPhase1 = 0f
    private var harmPhase2 = 0f
    private var vibPhase = 0.0
    private var smoothRatio = 1f
    private var samplesSinceDetect = 0
    private var cachedPitchHz = 0f
    private var cachedPitchNote = -1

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
    private var mbLowLp = 0f
    private var mbHighHp = 0f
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
    private var modPhase = 0.0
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

    var lastGrDb: Float = 0f; private set
    var lastMbGr: Triple<Float, Float, Float> = Triple(0f, 0f, 0f); private set
    var lastPitchNote: Int = -1; private set
    var lastPitchHz: Float = 0f; private set

    fun processBlock(inL: FloatArray, inR: FloatArray, count: Int, fx: TrackFxChain) {
        var maxGr = 0f
        var maxMbL = 0f
        var maxMbM = 0f
        var maxMbH = 0f

        for (i in 0 until count) {
            var l = inL[i]
            var r = inR[i]

            if (ctrlCounter++ % 64 == 0) updateCoefficients(fx)
            val mono = (l + r) * 0.5f

            if (fx.grandTune.enabled || fx.harmonizer.enabled) {
                pitchBuf[pitchWrite] = mono
                pitchWrite = (pitchWrite + 1) and 4095
            }

            // 1. Noise Gate / Expander
            if (fx.gateExpander.enabled) {
                val absM = abs(mono)
                val atk = 1f - exp(-1f / (sampleRate * (fx.gateExpander.attackMs.coerceAtLeast(1f) / 1000f)))
                val rel = 1f - exp(-1f / (sampleRate * (fx.gateExpander.releaseMs.coerceAtLeast(10f) / 1000f)))
                gateEnv += (if (absM > gateEnv) atk else rel) * (absM - gateEnv)
                val envDb = DspMath.linToDb(gateEnv)
                if (envDb < fx.gateExpander.thresholdDb) {
                    val under = (fx.gateExpander.thresholdDb - envDb) * (fx.gateExpander.ratio - 1f) * 0.2f
                    val g = DspMath.dbToLin(-under.coerceIn(0f, 60f))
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

            // 4. VOCAL TUNE PRO (with Vibrato)
            if (fx.grandTune.enabled) {
                val gt = fx.grandTune
                if (++samplesSinceDetect >= 512) {
                    samplesSinceDetect = 0
                    val detected = estimatePitchHz()
                    cachedPitchHz = detected
                    val (targetRatio, note) = DspMath.nearestScaleRatio(
                        detected,
                        gt.rootNote,
                        if (gt.autoDetect) gt.scale.intervals else gt.enabledNotes
                    )
                    cachedPitchNote = note
                    val speedFactor = (1f - (gt.retuneTimeMs / 250f).coerceIn(0f, 0.96f))
                    val snap = (speedFactor * gt.retuneAmount * (1f - gt.humanize * 0.4f)).coerceIn(0.04f, 1f)
                    smoothRatio += snap * (targetRatio - smoothRatio)
                }
                lastPitchHz = cachedPitchHz
                lastPitchNote = cachedPitchNote

                vibPhase = (vibPhase + gt.vibratoRate / sampleRate) % 1.0
                val vibMod = if (gt.vibratoDepth > 0.5f) {
                    1f + sin(2.0 * PI * vibPhase).toFloat() * (gt.vibratoDepth / 100f) * 0.03f
                } else 1f

                val rateDelta = 1f - (smoothRatio * vibMod)
                pitchPhase = (pitchPhase + rateDelta + 512f) % 512f
                val w1 = 0.5f - 0.5f * cos(2f * PI.toFloat() * pitchPhase / 512f)
                val shifted = readPitchDelayed(pitchPhase) * w1 +
                    readPitchDelayed((pitchPhase + 256f) % 512f) * (1f - w1)
                val outG = DspMath.dbToLin(gt.volumeDb)
                val mix = (gt.mix * gt.retuneAmount).coerceIn(0f, 1f)
                l = (l * (1f - mix) + shifted * mix) * outG
                r = (r * (1f - mix) + shifted * mix) * outG
            } else {
                lastPitchNote = -1; lastPitchHz = 0f
            }

            // 5. Vocal Harmonizer
            if (fx.harmonizer.enabled) {
                val r1 = 2f.pow(fx.harmonizer.interval1 / 12f)
                val r2 = 2f.pow(fx.harmonizer.interval2 / 12f)
                harmPhase1 = (harmPhase1 + (1f - r1) + 512f) % 512f
                harmPhase2 = (harmPhase2 + (1f - r2) + 512f) % 512f
                val w1 = 0.5f - 0.5f * cos(2f * PI.toFloat() * harmPhase1 / 512f)
                val w2 = 0.5f - 0.5f * cos(2f * PI.toFloat() * harmPhase2 / 512f)
                val h1 = readPitchDelayed(harmPhase1) * w1 + readPitchDelayed((harmPhase1 + 256f) % 512f) * (1f - w1)
                val h2 = readPitchDelayed(harmPhase2) * w2 + readPitchDelayed((harmPhase2 + 256f) % 512f) * (1f - w2)
                val spread = fx.harmonizer.spread.coerceIn(0f, 1f)
                val mix = fx.harmonizer.mix.coerceIn(0f, 1f)
                l += ((h1 * (0.5f + spread * 0.5f) + h2 * (0.5f - spread * 0.4f)) * 0.5f) * mix
                r += ((h2 * (0.5f + spread * 0.5f) + h1 * (0.5f - spread * 0.4f)) * 0.5f) * mix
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

            // 15. Compressor
            if (fx.compressor.enabled) {
                val cp = fx.compressor
                val absM = max(abs(l), abs(r))
                val atk = 1f - exp(-1f / (sampleRate * (cp.attackMs.coerceAtLeast(0.5f) / 1000f)))
                val rel = 1f - exp(-1f / (sampleRate * (cp.releaseMs.coerceAtLeast(5f) / 1000f)))
                compEnv += (if (absM > compEnv) atk else rel) * (absM - compEnv)
                val inDb = DspMath.linToDb(compEnv)
                val outDb = DspMath.evalCompressorOutputDb(inDb, cp.thresholdDb, cp.ratio, cp.kneeDb, cp.makeupDb)
                val gr = (outDb - cp.makeupDb - inDb).coerceIn(-cp.rangeDb, 0f)
                if (gr < maxGr) maxGr = gr
                val gain = DspMath.dbToLin((gr + cp.makeupDb) * cp.amount).coerceIn(0.05f, 6f)
                l *= gain; r *= gain
            }

            // 16. MBC (Multiband Compressor)
            if (fx.multibandComp.enabled) {
                val mb = fx.multibandComp
                val m = (l + r) * 0.5f
                mbLowLp += 0.045f * (m - mbLowLp)
                val lowL = mbLowLp; val lowR = mbLowLp
                val restL = l - lowL; val restR = r - lowR
                mbHighHp += 0.35f * (restL - mbHighHp)
                val midL = mbHighHp; val midR = mbHighHp
                val highL = restL - midL; val highR = restR - midR

                val grL = applySimpleCompEnv(abs(lowL), mbEnvL, mb.lowThreshDb, mb.lowRatio) { mbEnvL = it }
                val grM = applySimpleCompEnv(abs(midL), mbEnvM, mb.midThreshDb, mb.midRatio) { mbEnvM = it }
                val grH = applySimpleCompEnv(abs(highL), mbEnvH, mb.highThreshDb, mb.highRatio) { mbEnvH = it }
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
                val lfoL = 1f - fx.tremolo.depth * (0.5f + 0.5f * sin(2.0 * PI * tremPhase).toFloat())
                val lfoR = 1f - fx.tremolo.depth * (0.5f + 0.5f * sin(2.0 * PI * (tremPhase + fx.tremolo.stereoPhase * 0.5)).toFloat())
                l *= lfoL; r *= lfoR
            }

            // 20-23. Modulation delay line
            modBufL[modIdx] = l; modBufR[modIdx] = r
            if (fx.chorus.enabled) {
                modPhase = (modPhase + fx.chorus.rateHz / sampleRate) % 1.0
                val modS = 300f + sin(2.0 * PI * modPhase).toFloat() * (140f * fx.chorus.depth)
                val dL = readModBuf(modBufL, modS); val dR = readModBuf(modBufR, modS + 80f)
                val m = fx.chorus.mix
                l = l * (1f - m) + dL * m; r = r * (1f - m) + dR * m
            }
            if (fx.chorusEnsemble.enabled) {
                modPhase = (modPhase + fx.chorusEnsemble.rateHz / sampleRate) % 1.0
                val d = 240f * fx.chorusEnsemble.depth
                val e1 = readModBuf(modBufL, 420f + sin(2.0 * PI * modPhase).toFloat() * d)
                val e2 = readModBuf(modBufR, 580f + sin(2.0 * PI * (modPhase + 0.33)).toFloat() * d)
                val e3 = readModBuf(modBufL, 710f + sin(2.0 * PI * (modPhase + 0.66)).toFloat() * d)
                val m = fx.chorusEnsemble.mix; val w = fx.chorusEnsemble.width
                l = l * (1f - m) + (e1 * 0.5f + e3 * 0.5f * (1f - w * 0.3f)) * m
                r = r * (1f - m) + (e2 * 0.5f + e3 * 0.5f * (0.7f + w * 0.3f)) * m
            }
            if (fx.flanger.enabled) {
                modPhase = (modPhase + fx.flanger.rateHz / sampleRate) % 1.0
                val delayS = 40f + (0.5f + 0.5f * sin(2.0 * PI * modPhase).toFloat()) * (220f * fx.flanger.depth)
                val fL = readModBuf(modBufL, delayS); val fR = readModBuf(modBufR, delayS)
                modBufL[modIdx] = (l + fL * fx.flanger.feedback * 0.7f).coerceIn(-1.5f, 1.5f)
                modBufR[modIdx] = (r + fR * fx.flanger.feedback * 0.7f).coerceIn(-1.5f, 1.5f)
                val m = fx.flanger.mix
                l = l * (1f - m) + fL * m; r = r * (1f - m) + fR * m
            }
            if (fx.phaser.enabled) {
                modPhase = (modPhase + fx.phaser.rateHz / sampleRate) % 1.0
                val sweep = 0.15f + (0.5f + 0.5f * sin(2.0 * PI * modPhase).toFloat()) * 0.72f * fx.phaser.depth
                var sig = (l + r) * 0.5f + phaserLp * fx.phaser.feedback * 0.55f
                for (s in 0 until 4) {
                    val y = -sweep * sig + phaserAp[s]
                    phaserAp[s] = sig + sweep * y
                    sig = y
                }
                phaserLp = sig
                val m = fx.phaser.mix
                l = l * (1f - m) + (l + sig) * 0.65f * m
                r = r * (1f - m) + (r - sig) * 0.65f * m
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

            // 27. Underwater FX
            if (fx.underwater.enabled) {
                waterPhase = (waterPhase + (0.35 + fx.underwater.wobble * 1.4) / sampleRate) % 1.0
                if (ctrlCounter % 32 == 0) {
                    val wobHz = fx.underwater.cutoffHz * (0.75f + 0.35f * sin(2.0 * PI * waterPhase).toFloat())
                    waterLp.configure(FilterType.LOW_PASS, wobHz.coerceIn(140f, 3500f), 0f, 0.7f + fx.underwater.resonance * 2.5f, sampleRate)
                }
                val uL = waterLp.processLeft(l); val uR = waterLp.processRight(r)
                val m = fx.underwater.mix
                l = l * (1f - m) + uL * m; r = r * (1f - m) + uR * m
            }

            // 28. Track Brickwall Limiter
            if (fx.limiter.enabled) {
                val ceil = DspMath.dbToLin(fx.limiter.ceilingDb)
                val thresh = DspMath.dbToLin(fx.limiter.thresholdDb)
                val driveGain = (ceil / thresh.coerceAtLeast(0.05f)).coerceIn(1f, 6f)
                l *= driveGain; r *= driveGain
                val peak = max(abs(l), abs(r))
                val targetG = if (peak > ceil) ceil / peak else 1f
                val rel = 1f - exp(-1f / (sampleRate * (fx.limiter.releaseMs.coerceAtLeast(10f) / 1000f)))
                limEnv = if (targetG < limEnv) targetG else limEnv + rel * (targetG - limEnv)
                val gr = DspMath.linToDb(limEnv).coerceAtMost(0f)
                if (gr < maxGr) maxGr = gr
                l *= limEnv; r *= limEnv
            }

            inL[i] = l.coerceIn(-1.5f, 1.5f)
            inR[i] = r.coerceIn(-1.5f, 1.5f)
        }

        lastGrDb = maxGr
        lastMbGr = Triple(maxMbL, maxMbM, maxMbH)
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

    private fun readPitchDelayed(delaySamples: Float): Float {
        var r = pitchWrite - 1 - delaySamples
        while (r < 0f) r += 4096f
        val i0 = r.toInt() and 4095
        val i1 = (i0 + 1) and 4095
        val frac = r - floor(r)
        return pitchBuf[i0] * (1f - frac) + pitchBuf[i1] * frac
    }

    private fun readModBuf(buf: FloatArray, delaySamples: Float): Float {
        var r = modIdx - delaySamples
        while (r < 0f) r += 2048f
        val i0 = r.toInt() and 2047
        val i1 = (i0 + 1) and 2047
        val frac = r - floor(r)
        return buf[i0] * (1f - frac) + buf[i1] * frac
    }

    private fun estimatePitchHz(): Float {
        val window = 512
        val minLag = (sampleRate / 700).coerceAtLeast(32)
        val maxLag = (sampleRate / 85).coerceAtMost(700)
        var energy = 0f
        for (i in 0 until window) {
            val s = pitchBuf[(pitchWrite - window + i + 4096) and 4095]
            energy += s * s
        }
        if (energy < 0.15f) return 0f
        var bestLag = -1; var bestCorr = 0f
        for (lag in minLag..maxLag step 2) {
            var corr = 0f
            for (i in 0 until window step 2) {
                corr += pitchBuf[(pitchWrite - window + i + 4096) and 4095] * pitchBuf[(pitchWrite - window + i - lag + 4096) and 4095]
            }
            if (corr > bestCorr) { bestCorr = corr; bestLag = lag }
        }
        return if (bestLag > 0 && bestCorr > energy * 0.25f) sampleRate.toFloat() / bestLag else 0f
    }

    fun reset() {
        pitchBuf.fill(0f); modBufL.fill(0f); modBufR.fill(0f)
        insertReverb.reset(); insertDelay.reset()
        peqFilters.forEach { it.reset() }; eq3Filters.forEach { it.reset() }; eq4Filters.forEach { it.reset() }
        limEnv = 1f; compEnv = 0f; gateEnv = 0f
    }
}

class MasterDspProcessor(private val sampleRate: Int = 44100) {
    private val eq = Array(4) { BiquadFilter() }
    private var limEnv = 1f
    private var ctrl = 0

    var peakL = 0f; private set
    var peakR = 0f; private set
    var rmsL = 0f; private set
    var rmsR = 0f; private set
    var grDb = 0f; private set
    var correlation = 0f; private set

    fun processBlock(lBuf: FloatArray, rBuf: FloatArray, count: Int, p: MasterParams) {
        if (ctrl++ % 4 == 0) {
            eq[0].configure(FilterType.LOW_SHELF, 110f, p.eqLowDb, 0.8f, sampleRate)
            eq[1].configure(FilterType.PEAK, 420f, p.eqLowMidDb, 1.1f, sampleRate)
            eq[2].configure(FilterType.PEAK, 2400f, p.eqHighMidDb, 1.2f, sampleRate)
            eq[3].configure(FilterType.HIGH_SHELF, 8500f, p.eqHighDb, 0.8f, sampleRate)
        }

        val ceil = DspMath.dbToLin(p.limiterCeilingDb)
        val thresh = DspMath.dbToLin(p.limiterThresholdDb)
        val driveGain = (ceil / thresh.coerceAtLeast(0.08f)).coerceIn(1f, 5f)
        val rel = 1f - exp(-1f / (sampleRate * (p.limiterReleaseMs.coerceAtLeast(10f) / 1000f)))

        var pkL = 0f; var pkR = 0f; var sqL = 0f; var sqR = 0f; var corrNum = 0f; var minLim = 1f

        for (i in 0 until count) {
            var l = lBuf[i] * p.gain; var r = rBuf[i] * p.gain
            for (b in 0 until 4) { l = eq[b].processLeft(l); r = eq[b].processRight(r) }
            val mid = (l + r) * 0.5f
            val side = (l - r) * 0.5f * p.stereoWidth.coerceIn(0f, 2f)
            l = (mid + side) * driveGain; r = (mid - side) * driveGain
            val peak = max(abs(l), abs(r))
            val targetG = if (peak > ceil) ceil / peak else 1f
            limEnv = if (targetG < limEnv) targetG else limEnv + rel * (targetG - limEnv)
            if (limEnv < minLim) minLim = limEnv
            l = (l * limEnv).coerceIn(-ceil, ceil); r = (r * limEnv).coerceIn(-ceil, ceil)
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

    fun reset() { eq.forEach { it.reset() }; limEnv = 1f }
}
