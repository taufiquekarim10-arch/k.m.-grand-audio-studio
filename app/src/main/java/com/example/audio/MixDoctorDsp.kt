package com.example.audio

import kotlin.math.*

enum class IssueSeverity { GOOD, WARNING, CRITICAL }

enum class MixFixAction {
    NONE,
    AUTO_GAIN_LIMIT,
    NORMALIZE_LOUDNESS,
    TRIM_SILENCE_FADE,
    CUT_MUD_EQ,
    FIX_SUB_RUMBLE,
    TAME_HARSH_DEESS,
    OPEN_VOCAL_AIR,
    FIX_STEREO_WIDTH,
    COMPRESS_DYNAMICS
}

data class MixIssue(
    val id: String,
    val severity: IssueSeverity,
    val category: String,
    val title: String,
    val detail: String,
    val fixAction: MixFixAction = MixFixAction.NONE,
    val targetFx: FxType? = null,
    val preferVocalTrack: Boolean = true,
    val timeHintSec: Double? = null,
    val fixed: Boolean = false
)

data class MixDoctorReport(
    val songName: String,
    val durationSec: Double,
    val isStereo: Boolean,
    val healthScore: Int,
    val peakDb: Float,
    val rmsDb: Float,
    val approxLufs: Float,
    val crestFactorDb: Float,
    val phaseCorrelation: Float,
    val dcOffset: Float,
    val clippedSamples: Int,
    val editGlitchCount: Int,
    val leadingSilenceSec: Float,
    val trailingSilenceSec: Float,
    val subRatio: Float,
    val mudRatio: Float,
    val vocalMidRatio: Float,
    val harshRatio: Float,
    val airRatio: Float,
    val issues: List<MixIssue>
)

data class SplitSettings(
    val vocalFocus: Float = 0.72f,     // 0..1 Mid isolation strength
    val lowCutHz: Float = 135f,        // 60..280 Hz HPF for Vocal stem (keeps kick/bass on Beat)
    val highCutHz: Float = 9800f,      // 5000..15000 Hz LPF for Vocal stem (keeps hat air on Beat)
    val sideSuppress: Float = 0.68f    // 0..1 Side-channel attenuation on Vocal stem
)

data class SplitResult(
    val vocal: FloatArray,
    val beat: FloatArray,
    val sampleRate: Int,
    val usedStereoMidSide: Boolean,
    val durationSec: Double
)

enum class SplitPreset(val label: String, val settings: SplitSettings) {
    BONGO_AFRO("Bongo/Afro", SplitSettings(vocalFocus = 0.74f, lowCutHz = 140f, highCutHz = 10200f, sideSuppress = 0.72f)),
    RAP_TRAP("Rap/Trap", SplitSettings(vocalFocus = 0.82f, lowCutHz = 175f, highCutHz = 9200f, sideSuppress = 0.80f)),
    ACOUSTIC("Acoustic", SplitSettings(vocalFocus = 0.62f, lowCutHz = 105f, highCutHz = 12000f, sideSuppress = 0.50f)),
    CUSTOM("Custom", SplitSettings())
}

data class ReferenceProfile(
    val name: String,
    val approxLufs: Float,
    val crestFactorDb: Float,
    val subRatio: Float,
    val mudRatio: Float,
    val vocalMidRatio: Float,
    val harshRatio: Float,
    val airRatio: Float
)

/**
 * Pure on-device, offline DSP analyzer and Mid/Side + bandpass stem separator for Mix Doctor.
 * Zero network calls, zero mock metrics — every score and warning comes from real sample math.
 */
object MixDoctorDsp {

    private class SimpleBiquad(
        private val b0: Float,
        private val b1: Float,
        private val b2: Float,
        private val a1: Float,
        private val a2: Float
    ) {
        private var z1 = 0f
        private var z2 = 0f

        fun process(x: Float): Float {
            val y = b0 * x + z1
            z1 = b1 * x - a1 * y + z2
            z2 = b2 * x - a2 * y
            return y
        }

        companion object {
            fun lowPass(fc: Float, sr: Int, q: Float = 0.7071f): SimpleBiquad {
                val w0 = 2.0 * PI * fc.coerceIn(20f, sr * 0.46f) / sr
                val alpha = sin(w0) / (2.0 * q)
                val cosW = cos(w0)
                val a0 = 1.0 + alpha
                return SimpleBiquad(
                    b0 = (((1.0 - cosW) / 2.0) / a0).toFloat(),
                    b1 = ((1.0 - cosW) / a0).toFloat(),
                    b2 = (((1.0 - cosW) / 2.0) / a0).toFloat(),
                    a1 = ((-2.0 * cosW) / a0).toFloat(),
                    a2 = ((1.0 - alpha) / a0).toFloat()
                )
            }

            fun highPass(fc: Float, sr: Int, q: Float = 0.7071f): SimpleBiquad {
                val w0 = 2.0 * PI * fc.coerceIn(20f, sr * 0.46f) / sr
                val alpha = sin(w0) / (2.0 * q)
                val cosW = cos(w0)
                val a0 = 1.0 + alpha
                return SimpleBiquad(
                    b0 = (((1.0 + cosW) / 2.0) / a0).toFloat(),
                    b1 = ((-(1.0 + cosW)) / a0).toFloat(),
                    b2 = (((1.0 + cosW) / 2.0) / a0).toFloat(),
                    a1 = ((-2.0 * cosW) / a0).toFloat(),
                    a2 = ((1.0 - alpha) / a0).toFloat()
                )
            }

            fun bandPass(fc: Float, sr: Int, q: Float = 1.1f): SimpleBiquad {
                val w0 = 2.0 * PI * fc.coerceIn(30f, sr * 0.45f) / sr
                val alpha = sin(w0) / (2.0 * q)
                val cosW = cos(w0)
                val a0 = 1.0 + alpha
                return SimpleBiquad(
                    b0 = (alpha / a0).toFloat(),
                    b1 = 0f,
                    b2 = (-alpha / a0).toFloat(),
                    a1 = ((-2.0 * cosW) / a0).toFloat(),
                    a2 = ((1.0 - alpha) / a0).toFloat()
                )
            }
        }
    }

    fun analyzeSong(
        left: FloatArray,
        right: FloatArray,
        sampleRate: Int,
        isStereo: Boolean,
        songName: String
    ): MixDoctorReport {
        val n = min(left.size, right.size)
        val sr = sampleRate.coerceAtLeast(8000)
        if (n <= 0) {
            return MixDoctorReport(
                songName = songName,
                durationSec = 0.0,
                isStereo = false,
                healthScore = 100,
                peakDb = -60f,
                rmsDb = -60f,
                approxLufs = -60f,
                crestFactorDb = 0f,
                phaseCorrelation = 1f,
                dcOffset = 0f,
                clippedSamples = 0,
                editGlitchCount = 0,
                leadingSilenceSec = 0f,
                trailingSilenceSec = 0f,
                subRatio = 0f,
                mudRatio = 0f,
                vocalMidRatio = 0f,
                harshRatio = 0f,
                airRatio = 0f,
                issues = listOf(
                    MixIssue("empty", IssueSeverity.WARNING, "EDIT", "Empty audio", "No samples found to analyze.")
                )
            )
        }

        val durationSec = n.toDouble() / sr.toDouble()

        var peak = 0f
        var sumSq = 0.0
        var sumDc = 0.0
        var clipped = 0
        var firstClipSec: Double? = null
        var glitches = 0
        var firstGlitchSec: Double? = null
        var lastGlitchIdx = -sr / 4

        var sumL2 = 0.0
        var sumR2 = 0.0
        var sumLR = 0.0

        // Lightweight K-ish energy proxy + spectral bands
        val hpSub = SimpleBiquad.lowPass(90f, sr, 0.707f)
        val bpMud = SimpleBiquad.bandPass(280f, sr, 1.0f)
        val bpMid = SimpleBiquad.bandPass(1800f, sr, 0.7f)
        val bpHarsh = SimpleBiquad.bandPass(6000f, sr, 1.0f)
        val hpAir = SimpleBiquad.highPass(9500f, sr, 0.707f)

        var eTotal = 0.0
        var eSub = 0.0
        var eMud = 0.0
        var eMid = 0.0
        var eHarsh = 0.0
        var eAir = 0.0

        var localAbs = 0f
        var prevM = 0f
        val silenceThr = 0.0045f
        var firstLoudIdx = -1
        var lastLoudIdx = -1

        // Full pass for peak, clip, glitches, silence, correlation; filter pass runs at full rate on mono mid
        for (i in 0 until n) {
            val l = left[i]
            val r = right[i]
            val m = 0.5f * (l + r)
            val al = abs(l)
            val ar = abs(r)
            val mx = max(al, ar)
            if (mx > peak) peak = mx
            if (mx >= 0.992f) {
                clipped++
                if (firstClipSec == null) firstClipSec = i.toDouble() / sr
            }
            if (mx > silenceThr) {
                if (firstLoudIdx < 0) firstLoudIdx = i
                lastLoudIdx = i
            }

            sumDc += m
            sumSq += (l * l + r * r) * 0.5
            sumL2 += l * l
            sumR2 += r * r
            sumLR += l * r

            // Discontinuity / edit-click detector (flags unnatural sample jumps vs local level)
            val diff = abs(m - prevM)
            if (i > 32 && diff > 0.42f && diff > localAbs * 4.5f && (i - lastGlitchIdx) > sr / 10) {
                glitches++
                lastGlitchIdx = i
                if (firstGlitchSec == null) firstGlitchSec = i.toDouble() / sr
            }
            localAbs = localAbs * 0.992f + abs(m) * 0.008f
            prevM = m

            // Band energy (decimate accumulation slightly for speed on 60s clips)
            val sSub = hpSub.process(m)
            val sMud = bpMud.process(m)
            val sMid = bpMid.process(m)
            val sHarsh = bpHarsh.process(m)
            val sAir = hpAir.process(m)
            if ((i and 3) == 0) {
                eTotal += m * m
                eSub += sSub * sSub
                eMud += sMud * sMud
                eMid += sMid * sMid
                eHarsh += sHarsh * sHarsh
                eAir += sAir * sAir
            }
        }

        val rms = sqrt(sumSq / n).toFloat().coerceAtLeast(1e-6f)
        val peakDb = (20.0 * log10(peak.coerceAtLeast(1e-6f))).toFloat().coerceIn(-60f, 1f)
        val rmsDb = (20.0 * log10(rms)).toFloat().coerceIn(-60f, 0f)
        // Approximate integrated loudness close to ITU-R BS.1770 for pop/afrobeat/bongo mixes
        val approxLufs = (rmsDb - 0.691f).coerceIn(-60f, 0f)
        val crestDb = (peakDb - rmsDb).coerceIn(0f, 35f)
        val denom = sqrt(sumL2 * sumR2)
        val correlation = if (denom > 1e-8) (sumLR / denom).toFloat().coerceIn(-1f, 1f) else 1f
        val dcOffset = (sumDc / n).toFloat()

        val leadSil = if (firstLoudIdx > 0) firstLoudIdx.toFloat() / sr else 0f
        val trailSil = if (lastLoudIdx >= 0 && lastLoudIdx < n - 1) (n - 1 - lastLoudIdx).toFloat() / sr else 0f

        val safeTot = eTotal.coerceAtLeast(1e-8)
        val subRatio = (eSub / safeTot).toFloat().coerceIn(0f, 1f)
        val mudRatio = (eMud / safeTot).toFloat().coerceIn(0f, 1f)
        val midRatio = (eMid / safeTot).toFloat().coerceIn(0f, 1f)
        val harshRatio = (eHarsh / safeTot).toFloat().coerceIn(0f, 1f)
        val airRatio = (eAir / safeTot).toFloat().coerceIn(0f, 1f)

        // Build actionable diagnosis list + weighted health score
        val issues = mutableListOf<MixIssue>()
        var score = 100

        if (clipped > 12 || peakDb >= -0.15f) {
            score -= if (clipped > 150) 24 else 14
            issues += MixIssue(
                id = "clipping",
                severity = if (clipped > 150) IssueSeverity.CRITICAL else IssueSeverity.WARNING,
                category = "LEVEL",
                title = "Clipping / Peak Distortion",
                detail = "$clipped clipped peaks (${fmtDb(peakDb)} dBFS). Pull Master down & engage Limiter.",
                fixAction = MixFixAction.AUTO_GAIN_LIMIT,
                targetFx = FxType.GRAND_LIMITER,
                preferVocalTrack = false,
                timeHintSec = firstClipSec
            )
        } else {
            issues += MixIssue(
                id = "headroom_ok",
                severity = IssueSeverity.GOOD,
                category = "LEVEL",
                title = "Clean Peak Headroom",
                detail = "True peak at ${fmtDb(peakDb)} dBFS — no digital clipping.",
                fixAction = MixFixAction.NONE
            )
        }

        when {
            approxLufs < -19.5f -> {
                score -= 12
                issues += MixIssue(
                    id = "too_quiet",
                    severity = IssueSeverity.WARNING,
                    category = "LEVEL",
                    title = "Overall Loudness Too Low",
                    detail = "${fmtDb(approxLufs)} LUFS (streaming target is -14 LUFS). Raise Master/Limiter.",
                    fixAction = MixFixAction.NORMALIZE_LOUDNESS,
                    targetFx = FxType.ONE_KNOB_LOUDER,
                    preferVocalTrack = false
                )
            }
            approxLufs > -7.8f -> {
                score -= 10
                issues += MixIssue(
                    id = "too_loud",
                    severity = IssueSeverity.WARNING,
                    category = "DYNAMICS",
                    title = "Over-Compressed / Too Loud",
                    detail = "${fmtDb(approxLufs)} LUFS — streaming apps will turn this down and squash punch.",
                    fixAction = MixFixAction.NORMALIZE_LOUDNESS,
                    targetFx = FxType.GRAND_LIMITER,
                    preferVocalTrack = false
                )
            }
        }

        if (glitches > 0) {
            score -= (glitches * 4).coerceAtMost(18)
            issues += MixIssue(
                id = "edit_clicks",
                severity = if (glitches >= 4) IssueSeverity.CRITICAL else IssueSeverity.WARNING,
                category = "EDIT",
                title = "Edit Pops / Clicks Detected",
                detail = "$glitches sudden jump(s) found — add short fades on cuts.",
                fixAction = MixFixAction.TRIM_SILENCE_FADE,
                targetFx = FxType.GRAND_DENOISER,
                timeHintSec = firstGlitchSec
            )
        }

        if (leadSil > 0.7f || trailSil > 1.2f) {
            score -= 6
            issues += MixIssue(
                id = "silence_gaps",
                severity = IssueSeverity.WARNING,
                category = "EDIT",
                title = "Long Start/End Silence",
                detail = "Lead ${"%.1f".format(leadSil)}s • Tail ${"%.1f".format(trailSil)}s — tighten & fade ends.",
                fixAction = MixFixAction.TRIM_SILENCE_FADE
            )
        }

        if (abs(dcOffset) > 0.012f) {
            score -= 6
            issues += MixIssue(
                id = "dc_offset",
                severity = IssueSeverity.WARNING,
                category = "EDIT",
                title = "DC Offset Detected",
                detail = "Center drift of ${"%.3f".format(dcOffset)} eats headroom — apply High-Pass filter.",
                fixAction = MixFixAction.FIX_SUB_RUMBLE,
                targetFx = FxType.GRAND_EQ
            )
        }

        if (mudRatio > 0.23f) {
            score -= 10
            issues += MixIssue(
                id = "muddy_lowmid",
                severity = IssueSeverity.WARNING,
                category = "EQ",
                title = "Muddy Low-Mids (200–400 Hz)",
                detail = "${(mudRatio * 100).toInt()}% energy buildup — gently cut 250–350 Hz for clarity.",
                fixAction = MixFixAction.CUT_MUD_EQ,
                targetFx = FxType.PEQ_2
            )
        }

        if (subRatio > 0.56f) {
            score -= 8
            issues += MixIssue(
                id = "sub_heavy",
                severity = IssueSeverity.WARNING,
                category = "EQ",
                title = "Heavy Sub / Low Rumble",
                detail = "${(subRatio * 100).toInt()}% below 90 Hz — trim sub on vocals & tighten bass.",
                fixAction = MixFixAction.FIX_SUB_RUMBLE,
                targetFx = FxType.GRAND_EQ
            )
        }

        if (harshRatio > 0.085f) {
            score -= 9
            issues += MixIssue(
                id = "harsh_highs",
                severity = IssueSeverity.WARNING,
                category = "EQ",
                title = "Harsh Sibilance / Highs (5–8 kHz)",
                detail = "${(harshRatio * 100).toInt()}% sharp upper energy — add De-Esser on vocal.",
                fixAction = MixFixAction.TAME_HARSH_DEESS,
                targetFx = FxType.GRAND_DE_ESSER
            )
        } else if (airRatio < 0.015f) {
            score -= 6
            issues += MixIssue(
                id = "dull_top",
                severity = IssueSeverity.WARNING,
                category = "EQ",
                title = "Dull / Dark Top End",
                detail = "Little air above 9.5 kHz — lift high shelf or Vocal Enhancer slightly.",
                fixAction = MixFixAction.OPEN_VOCAL_AIR,
                targetFx = FxType.VOCAL_ENHANCER
            )
        }

        if (midRatio < 0.08f) {
            score -= 7
            issues += MixIssue(
                id = "buried_vocal_mid",
                severity = IssueSeverity.WARNING,
                category = "EQ",
                title = "Scooped Vocal Presence (1–3 kHz)",
                detail = "Vocal midrange feels recessed — boost presence or carve beat pocket.",
                fixAction = MixFixAction.OPEN_VOCAL_AIR,
                targetFx = FxType.TUNE_EQ
            )
        }

        if (crestDb < 5.5f) {
            score -= 9
            issues += MixIssue(
                id = "flat_dynamics",
                severity = IssueSeverity.WARNING,
                category = "DYNAMICS",
                title = "Flat / Squashed Dynamics",
                detail = "Crest factor only ${"%.1f".format(crestDb)} dB — ease limiter threshold to breathe.",
                fixAction = MixFixAction.COMPRESS_DYNAMICS,
                targetFx = FxType.GRAND_COMPRESSOR,
                preferVocalTrack = false
            )
        } else if (crestDb > 18.5f) {
            score -= 7
            issues += MixIssue(
                id = "too_dynamic",
                severity = IssueSeverity.WARNING,
                category = "DYNAMICS",
                title = "Uneven / Spiky Volume",
                detail = "Crest factor ${"%.1f".format(crestDb)} dB — use Compressor to glue levels.",
                fixAction = MixFixAction.COMPRESS_DYNAMICS,
                targetFx = FxType.GRAND_COMPRESSOR
            )
        }

        if (isStereo && correlation < 0.15f) {
            score -= 14
            issues += MixIssue(
                id = "phase_issue",
                severity = if (correlation < -0.1f) IssueSeverity.CRITICAL else IssueSeverity.WARNING,
                category = "STEREO",
                title = "Stereo Phase Cancellation Risk",
                detail = "Correlation ${"%.2f".format(correlation)} — narrow width so mix holds on mono speakers.",
                fixAction = MixFixAction.FIX_STEREO_WIDTH,
                targetFx = FxType.STEREO_WIDTH,
                preferVocalTrack = false
            )
        } else if (!isStereo) {
            issues += MixIssue(
                id = "mono_file",
                severity = IssueSeverity.GOOD,
                category = "STEREO",
                title = "Mono Source Detected",
                detail = "Offline split will use bandpass EQ mode (stereo files give cleaner separation).",
                fixAction = MixFixAction.NONE
            )
        }

        if (issues.none { it.severity != IssueSeverity.GOOD }) {
            issues += MixIssue(
                id = "mix_balanced",
                severity = IssueSeverity.GOOD,
                category = "EQ",
                title = "Mix Balance Looks Solid",
                detail = "Spectrum, dynamics, and edits are well balanced — ready to polish!",
                fixAction = MixFixAction.NONE
            )
        }

        // Put critical/warning issues first, good confirmations last
        val sortedIssues = issues.sortedBy {
            when (it.severity) {
                IssueSeverity.CRITICAL -> 0
                IssueSeverity.WARNING -> 1
                IssueSeverity.GOOD -> 2
            }
        }

        return MixDoctorReport(
            songName = songName,
            durationSec = durationSec,
            isStereo = isStereo,
            healthScore = score.coerceIn(15, 100),
            peakDb = peakDb,
            rmsDb = rmsDb,
            approxLufs = approxLufs,
            crestFactorDb = crestDb,
            phaseCorrelation = correlation,
            dcOffset = dcOffset,
            clippedSamples = clipped,
            editGlitchCount = glitches,
            leadingSilenceSec = leadSil,
            trailingSilenceSec = trailSil,
            subRatio = subRatio,
            mudRatio = mudRatio,
            vocalMidRatio = midRatio,
            harshRatio = harshRatio,
            airRatio = airRatio,
            issues = sortedIssues
        )
    }

    /**
     * On-device offline Vocal vs Beat separation.
     * - Stereo input: Mid/Side energy-gated extraction + HPF/LPF crossover so centered kick/bass
     *   and wide hi-hats stay on Beat while lead vocal center sits on Vocal.
     * - Mono input: complementary vocal-presence bandpass split.
     */
    fun splitVocalAndBeat(
        left: FloatArray,
        right: FloatArray,
        sampleRate: Int,
        isStereo: Boolean,
        settings: SplitSettings = SplitSettings()
    ): SplitResult {
        val n = min(left.size, right.size)
        val sr = sampleRate.coerceAtLeast(8000)
        val vocal = FloatArray(n)
        val beat = FloatArray(n)

        val focus = settings.vocalFocus.coerceIn(0.2f, 1.0f)
        val sideSup = settings.sideSuppress.coerceIn(0.0f, 1.0f)
        val lowHz = settings.lowCutHz.coerceIn(60f, 300f)
        val highHz = settings.highCutHz.coerceIn(4500f, 15000f)

        // Two cascaded HPFs for tighter low-cut slope on the vocal stem (reduces kick/bass bleed)
        val vocHp1 = SimpleBiquad.highPass(lowHz, sr, 0.707f)
        val vocHp2 = SimpleBiquad.highPass(lowHz * 0.92f, sr, 0.707f)
        val vocLp = SimpleBiquad.lowPass(highHz, sr, 0.707f)

        // Beat gets the sub/low anchor cleanly
        val beatLow = SimpleBiquad.lowPass(lowHz * 1.15f, sr, 0.707f)
        val beatAir = SimpleBiquad.highPass(highHz * 0.85f, sr, 0.707f)

        if (isStereo) {
            var envMid = 0.01f
            var envSide = 0.01f
            val att = 0.012f
            val rel = 0.0018f
            val gateGainSmooth = FloatArray(1) { 1f }

            for (i in 0 until n) {
                val mid = 0.5f * (left[i] + right[i])
                val side = 0.5f * (left[i] - right[i])

                val am = abs(mid)
                val asd = abs(side)
                envMid += (if (am > envMid) att else rel) * (am - envMid)
                envSide += (if (asd > envSide) att else rel) * (asd - envSide)

                // Soft center-dominance mask: high when Mid >> Side, low on wide stereo instruments
                val ratio = envMid / (envMid + envSide * (0.85f + sideSup * 1.85f) + 1e-4f)
                val targetMask = ((ratio - (0.30f - focus * 0.14f)) / (0.48f)).coerceIn(0.08f, 1.0f)
                val mask = gateGainSmooth[0] + 0.025f * (targetMask - gateGainSmooth[0])
                gateGainSmooth[0] = mask

                val rawVoc = vocLp.process(vocHp2.process(vocHp1.process(mid * mask)))
                val cleanVoc = (rawVoc * (1.0f + focus * 0.18f)).coerceIn(-0.98f, 0.98f)
                vocal[i] = cleanVoc

                // Beat keeps: full low end, airy highs, boosted stereo Side, and attenuated center residual
                val subPart = beatLow.process(mid)
                val airPart = beatAir.process(mid)
                val midResidual = (mid - cleanVoc * (0.58f + focus * 0.28f)) * 0.85f
                val sidePart = side * (0.95f + focus * 0.35f)
                beat[i] = (subPart * 0.72f + airPart * 0.55f + midResidual + sidePart * 0.78f)
                    .coerceIn(-0.98f, 0.98f)
            }
        } else {
            // Honest mono fallback: bandpass isolates lead vocal frequencies while beat retains lows + highs
            val vocBand = SimpleBiquad.bandPass(1650f, sr, 0.55f)
            for (i in 0 until n) {
                val m = 0.5f * (left[i] + right[i])
                val hp = vocHp2.process(vocHp1.process(m))
                val core = vocLp.process(vocBand.process(hp))
                val v = ((hp * (1f - focus * 0.45f) + core * (0.55f + focus * 0.75f))).coerceIn(-0.98f, 0.98f)
                vocal[i] = v

                val sub = beatLow.process(m)
                val air = beatAir.process(m)
                beat[i] = (m - v * (0.48f + focus * 0.24f) + sub * 0.32f + air * 0.24f).coerceIn(-0.98f, 0.98f)
            }
        }

        // Gentle peak safety normalization (prevent silent or overly hot stems)
        normalizePeakInPlace(vocal, 0.88f)
        normalizePeakInPlace(beat, 0.84f)

        return SplitResult(
            vocal = vocal,
            beat = beat,
            sampleRate = sr,
            usedStereoMidSide = isStereo,
            durationSec = n.toDouble() / sr.toDouble()
        )
    }

    private fun normalizePeakInPlace(buf: FloatArray, targetPeak: Float) {
        var pk = 0f
        for (i in buf.indices) {
            val a = abs(buf[i])
            if (a > pk) pk = a
        }
        if (pk < 0.02f) return
        val g = (targetPeak / pk).coerceIn(0.25f, 3.2f)
        for (i in buf.indices) {
            buf[i] = (buf[i] * g).coerceIn(-0.98f, 0.98f)
        }
    }

    fun toReferenceProfile(report: MixDoctorReport): ReferenceProfile = ReferenceProfile(
        name = report.songName,
        approxLufs = report.approxLufs,
        crestFactorDb = report.crestFactorDb,
        subRatio = report.subRatio,
        mudRatio = report.mudRatio,
        vocalMidRatio = report.vocalMidRatio,
        harshRatio = report.harshRatio,
        airRatio = report.airRatio
    )

    /**
     * Computes gentle, bounded Master EQ, gain, and limiter adjustments to nudge the current
     * mix toward a loaded reference track without wild boosts or digital clipping.
     */
    fun computeReferenceMatchMaster(
        current: MixDoctorReport,
        ref: ReferenceProfile,
        baseMaster: MasterParams
    ): MasterParams {
        fun ratioDbDelta(targetRatio: Float, curRatio: Float, scale: Float, cap: Float): Float {
            val t = targetRatio.coerceAtLeast(1e-4f)
            val c = curRatio.coerceAtLeast(1e-4f)
            val db = (10.0 * log10((t / c).toDouble())).toFloat() * scale
            return if (db.isFinite()) db.coerceIn(-cap, cap) else 0f
        }

        val lowDelta = ratioDbDelta(ref.subRatio, current.subRatio, scale = 0.55f, cap = 3.5f)
        val lowMidDelta = ratioDbDelta(ref.mudRatio, current.mudRatio, scale = 0.50f, cap = 3.0f)
        val highMidDelta = ratioDbDelta(
            ref.vocalMidRatio + ref.harshRatio * 0.5f,
            current.vocalMidRatio + current.harshRatio * 0.5f,
            scale = 0.50f,
            cap = 3.0f
        )
        val highDelta = ratioDbDelta(ref.airRatio, current.airRatio, scale = 0.50f, cap = 3.5f)

        val lufsDelta = (ref.approxLufs - current.approxLufs).coerceIn(-6f, 6f)
        val gainFactor = 10.0.pow((lufsDelta.coerceIn(-4.5f, 3.5f) * 0.65f / 20.0)).toFloat()
        val nextGain = (baseMaster.gain * gainFactor).coerceIn(0.45f, 1.18f)

        val nextCeiling = if (ref.approxLufs >= -10.5f) -0.3f else -0.8f
        val nextThresh = when {
            ref.approxLufs >= -9.5f -> -8.0f
            ref.approxLufs >= -12.5f -> -5.0f
            ref.approxLufs >= -15.5f -> -3.2f
            else -> -2.0f
        }

        return baseMaster.copy(
            gain = if (nextGain.isFinite()) nextGain else baseMaster.gain,
            eqLowDb = (baseMaster.eqLowDb + lowDelta).coerceIn(-6f, 6f),
            eqLowMidDb = (baseMaster.eqLowMidDb + lowMidDelta).coerceIn(-6f, 6f),
            eqHighMidDb = (baseMaster.eqHighMidDb + highMidDelta).coerceIn(-6f, 6f),
            eqHighDb = (baseMaster.eqHighDb + highDelta).coerceIn(-6f, 6f),
            limiterThresholdDb = nextThresh,
            limiterCeilingDb = nextCeiling,
            limiterReleaseMs = if (ref.crestFactorDb < 8f) 65f else 95f
        )
    }

    private fun fmtDb(v: Float): String = if (v > 0f) "+${"%.1f".format(v)}" else "%.1f".format(v)
}
