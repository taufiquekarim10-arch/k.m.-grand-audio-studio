package com.example.audio

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Lightweight, zero-cloud, on-device smart studio processors inspired by the best unique
 * DAW workflows: Voloco-style Auto Mix, BandLab-style Auto Master, and Android AudioManager
 * hardware input/output device discovery.
 */
object SmartStudioDsp {

    /**
     * Automatic role detector combining English/Swahili filename keywords with lightweight
     * audio DSP heuristics (duration, low-end bass energy, crest factor & vocal mid focus).
     */
    fun detectTrackRole(name: String, samples: FloatArray = FloatArray(0), sampleRate: Int = 44100): TrackRole {
        val n = name.lowercase()
        return when {
            listOf("adlib", "ad-lib", "ad lib", "shout", "hype", "echo").any { n.contains(it) } -> TrackRole.ADLIBS
            listOf("back", "bgv", "bv", "harmony", "harm", "double", "duet", "stack", "nyuma").any { n.contains(it) } -> TrackRole.BACK_VOCAL
            listOf("chorus", "hook", "kiitikio", "refrain", "bridge").any { n.contains(it) } -> TrackRole.CHORUS
            listOf("beat", "inst", "instrumental", "type beat", "riddim", "karaoke", "loop", "piano", "guitar", "synth", "rhodes", "melody", "chord", "music", "ala").any { n.contains(it) } -> TrackRole.INSTRUMENT
            listOf("drum", "kick", "snare", "perc", "hat", "clap", "ngoma").any { n.contains(it) } -> TrackRole.DRUMS
            listOf("bass", "sub", "808").any { n.contains(it) } -> TrackRole.BASS
            listOf("vocal", "vox", "lead", "mic", "sauti", "verse", "rap", "take", "rec").any { n.contains(it) } -> TrackRole.LEAD_VOCAL
            samples.isNotEmpty() -> {
                val durSec = samples.size.toFloat() / sampleRate.coerceAtLeast(8000)
                val stride = (samples.size / 4096).coerceAtLeast(1)
                var prev = 0f
                var lowSq = 0.0
                var totalSq = 0.0
                var absSum = 0.0
                var peak = 0f
                var lp = 0f
                var count = 0
                var i = 0
                while (i < samples.size) {
                    val s = samples[i]
                    val a = abs(s)
                    if (a > peak) peak = a
                    absSum += a
                    totalSq += s * s
                    lp += 0.14f * (s - lp)
                    lowSq += lp * lp
                    prev = s
                    count++
                    i += stride
                }
                val rms = if (count > 0) sqrt(totalSq / count).toFloat() else 0.1f
                val lowRatio = if (totalSq > 1e-6) (lowSq / totalSq).toFloat() else 0f
                val crest = if (rms > 1e-4f) peak / rms else 2f
                when {
                    durSec >= 18f && lowRatio > 0.34f -> TrackRole.INSTRUMENT
                    durSec >= 24f && crest > 3.6f -> TrackRole.INSTRUMENT
                    lowRatio > 0.62f -> TrackRole.BASS
                    crest > 5.8f && lowRatio > 0.25f -> TrackRole.DRUMS
                    else -> TrackRole.LEAD_VOCAL
                }
            }
            else -> TrackRole.AUTO
        }
    }

    private fun resolveRole(tr: StudioTrack): TrackRole {
        if (tr.role != TrackRole.AUTO) return tr.role
        val firstClip = tr.clips.firstOrNull()
        val combinedName = listOfNotNull(tr.name, firstClip?.name).joinToString(" ")
        val detected = detectTrackRole(combinedName, firstClip?.samples ?: FloatArray(0), firstClip?.sampleRate ?: 44100)
        return if (detected == TrackRole.AUTO) TrackRole.LEAD_VOCAL else detected
    }

    fun summarizeAutoMix(tracks: List<StudioTrack>): String {
        val roles = tracks.map { resolveRole(it) }.groupingBy { it }.eachCount()
        if (roles.isEmpty()) return "Auto Mix ready — add tracks first"
        val parts = mutableListOf<String>()
        roles[TrackRole.INSTRUMENT]?.let { parts += "$it Beat" }
        roles[TrackRole.LEAD_VOCAL]?.let { parts += "$it Lead" }
        roles[TrackRole.BACK_VOCAL]?.let { parts += "$it Back" }
        roles[TrackRole.ADLIBS]?.let { parts += "$it Adlib" }
        roles[TrackRole.CHORUS]?.let { parts += "$it Chorus" }
        roles[TrackRole.DRUMS]?.let { parts += "$it Drums" }
        roles[TrackRole.BASS]?.let { parts += "$it Bass" }
        return "Studio Auto Mix balanced: ${parts.joinToString(", ")}"
    }

    /**
     * Studio-grade role-aware Auto Mix:
     * Balances Beat/Instrument (mid-pocket carve so vocals shine), Lead Vocal (front & center),
     * Back Vocals (panned stereo, tucked warm), Adlibs (wide airy delay), Chorus (wide punchy hook),
     * Drums (centered punch), and Bass/808 (tight centered sub).
     */
    fun autoMixTracks(tracks: List<StudioTrack>): List<StudioTrack> {
        if (tracks.isEmpty()) return tracks
        val rmsById = tracks.associate { tr -> tr.id to computeTrackRms(tr) }
        var backIdx = 0
        var adlibIdx = 0
        var chorusIdx = 0

        return tracks.map { tr ->
            val role = resolveRole(tr)
            val rms = (rmsById[tr.id] ?: 0.16f).coerceIn(0.02f, 0.85f)

            when (role) {
                TrackRole.INSTRUMENT -> {
                    val targetRms = 0.17f
                    val gain = if (tr.clips.isEmpty()) 0.72f else (targetRms / rms * 0.76f).coerceIn(0.48f, 0.84f)
                    tr.copy(
                        role = role,
                        routing = RoutingBus.BEAT,
                        volume = gain,
                        pan = 0f,
                        sendReverb = 0.0f,
                        sendDelay = 0.0f,
                        fx = tr.fx.copy(
                            // Carve gentle pocket at 2.4kHz so Lead Vocal sits cleanly inside the beat
                            peq2 = tr.fx.peq2.copy(
                                enabled = true,
                                bands = listOf(
                                    EqBand(55f, 1.0f, 0.8f, FilterType.LOW_SHELF),
                                    EqBand(120f, 0.5f, 1.2f, FilterType.PEAK),
                                    EqBand(310f, -1.6f, 1.5f, FilterType.PEAK),
                                    EqBand(1000f, -0.8f, 1.4f, FilterType.PEAK),
                                    EqBand(2400f, -2.8f, 1.8f, FilterType.PEAK),
                                    EqBand(6000f, 0.0f, 1.4f, FilterType.PEAK),
                                    EqBand(12000f, 0.6f, 0.8f, FilterType.HIGH_SHELF)
                                )
                            ),
                            compressor = tr.fx.compressor.copy(
                                enabled = true,
                                thresholdDb = -16f,
                                ratio = 2.2f,
                                attackMs = 14f,
                                releaseMs = 130f,
                                makeupDb = 0.5f
                            )
                        )
                    )
                }

                TrackRole.LEAD_VOCAL -> {
                    val targetRms = 0.24f
                    val gain = if (tr.clips.isEmpty()) 0.94f else (targetRms / rms * 0.92f).coerceIn(0.70f, 1.05f)
                    tr.copy(
                        role = role,
                        routing = RoutingBus.VOC,
                        volume = gain,
                        pan = 0f,
                        sendReverb = 0.0f,
                        sendDelay = 0.0f,
                        fx = tr.fx.copy(
                            tuneEq = tr.fx.tuneEq.copy(enabled = true, lowCutHz = 105f, warmthDb = 1.4f, presenceDb = 3.0f, airDb = 2.6f),
                            vocalLeveler = tr.fx.vocalLeveler.copy(enabled = true, targetDb = -14f, speed = 0.45f, rangeDb = 10f),
                            compressor = tr.fx.compressor.copy(enabled = true, thresholdDb = -18f, ratio = 3.6f, attackMs = 3.5f, releaseMs = 105f, makeupDb = 2.8f),
                            deEsser = tr.fx.deEsser.copy(enabled = true, freqHz = 6600f, thresholdDb = -22f, reduction = 0.56f),
                            vocalEnhancer = tr.fx.vocalEnhancer.copy(enabled = true, body = 0.38f, clarity = 0.62f, air = 0.58f, mix = 0.65f)
                        )
                    )
                }

                TrackRole.BACK_VOCAL -> {
                    val targetRms = 0.15f
                    val gain = if (tr.clips.isEmpty()) 0.62f else (targetRms / rms * 0.64f).coerceIn(0.42f, 0.76f)
                    val pan = if (backIdx % 2 == 0) -0.45f else 0.45f
                    backIdx++
                    tr.copy(
                        role = role,
                        routing = RoutingBus.VOC,
                        volume = gain,
                        pan = pan,
                        sendReverb = 0.0f,
                        sendDelay = 0.0f,
                        fx = tr.fx.copy(
                            tuneEq = tr.fx.tuneEq.copy(enabled = true, lowCutHz = 185f, warmthDb = -0.5f, presenceDb = 1.2f, airDb = 1.8f),
                            compressor = tr.fx.compressor.copy(enabled = true, thresholdDb = -21f, ratio = 4.0f, attackMs = 4.0f, releaseMs = 130f, makeupDb = 1.8f),
                            deEsser = tr.fx.deEsser.copy(enabled = true, freqHz = 6300f, thresholdDb = -24f, reduction = 0.62f),
                            chorus = tr.fx.chorus.copy(enabled = true, rateHz = 0.7f, depth = 0.42f, mix = 0.28f)
                        )
                    )
                }

                TrackRole.ADLIBS -> {
                    val targetRms = 0.14f
                    val gain = if (tr.clips.isEmpty()) 0.60f else (targetRms / rms * 0.62f).coerceIn(0.40f, 0.74f)
                    val pan = if (adlibIdx % 2 == 0) 0.68f else -0.68f
                    adlibIdx++
                    tr.copy(
                        role = role,
                        routing = RoutingBus.VOC,
                        volume = gain,
                        pan = pan,
                        sendReverb = 0.0f,
                        sendDelay = 0.0f,
                        fx = tr.fx.copy(
                            tuneEq = tr.fx.tuneEq.copy(enabled = true, lowCutHz = 230f, warmthDb = -1.2f, presenceDb = 2.4f, airDb = 3.2f),
                            compressor = tr.fx.compressor.copy(enabled = true, thresholdDb = -20f, ratio = 4.2f, attackMs = 2.5f, releaseMs = 95f, makeupDb = 2.0f),
                            deEsser = tr.fx.deEsser.copy(enabled = true, freqHz = 6800f, thresholdDb = -23f, reduction = 0.58f)
                        )
                    )
                }

                TrackRole.CHORUS -> {
                    val targetRms = 0.22f
                    val gain = if (tr.clips.isEmpty()) 0.86f else (targetRms / rms * 0.86f).coerceIn(0.62f, 0.98f)
                    val pan = when (chorusIdx % 3) {
                        1 -> -0.32f
                        2 -> 0.32f
                        else -> 0f
                    }
                    chorusIdx++
                    tr.copy(
                        role = role,
                        routing = RoutingBus.VOC,
                        volume = gain,
                        pan = pan,
                        sendReverb = 0.0f,
                        sendDelay = 0.0f,
                        fx = tr.fx.copy(
                            tuneEq = tr.fx.tuneEq.copy(enabled = true, lowCutHz = 135f, warmthDb = 0.8f, presenceDb = 2.8f, airDb = 3.0f),
                            compressor = tr.fx.compressor.copy(enabled = true, thresholdDb = -19f, ratio = 4.0f, attackMs = 3.0f, releaseMs = 115f, makeupDb = 2.8f),
                            deEsser = tr.fx.deEsser.copy(enabled = true, freqHz = 6600f, thresholdDb = -22f, reduction = 0.55f),
                            chorus = tr.fx.chorus.copy(enabled = true, rateHz = 0.55f, depth = 0.35f, mix = 0.22f),
                            vocalEnhancer = tr.fx.vocalEnhancer.copy(enabled = true, body = 0.32f, clarity = 0.60f, air = 0.68f, mix = 0.65f)
                        )
                    )
                }

                TrackRole.DRUMS -> {
                    val targetRms = 0.20f
                    val gain = if (tr.clips.isEmpty()) 0.80f else (targetRms / rms * 0.84f).coerceIn(0.55f, 0.92f)
                    tr.copy(
                        role = role,
                        routing = RoutingBus.BEAT,
                        volume = gain,
                        pan = 0f,
                        sendReverb = 0.0f,
                        sendDelay = 0.0f,
                        fx = tr.fx.copy(
                            compressor = tr.fx.compressor.copy(enabled = true, thresholdDb = -15f, ratio = 3.2f, attackMs = 8.0f, releaseMs = 90f, makeupDb = 1.5f),
                            oneKnobPunchy = tr.fx.oneKnobPunchy.copy(enabled = true, punch = 0.38f)
                        )
                    )
                }

                TrackRole.BASS -> {
                    val targetRms = 0.19f
                    val gain = if (tr.clips.isEmpty()) 0.76f else (targetRms / rms * 0.78f).coerceIn(0.52f, 0.88f)
                    tr.copy(
                        role = role,
                        routing = RoutingBus.BEAT,
                        volume = gain,
                        pan = 0f,
                        sendReverb = 0.0f,
                        sendDelay = 0.0f,
                        fx = tr.fx.copy(
                            eq4Band = tr.fx.eq4Band.copy(enabled = true, lowGainDb = 2.0f, lowMidGainDb = -1.2f, highMidGainDb = 0.5f, highGainDb = -2.2f)
                        )
                    )
                }

                TrackRole.AUTO -> tr
            }
        }
    }

    /**
     * One-tap acoustic mastering (BandLab-inspired workflow):
     * Analyzes mix RMS, peak headroom, and spectral tilt across clips, then dials in optimal
     * Master 4-Band EQ, Brickwall Limiter, Stereo Width, and loudness gain for the chosen profile.
     */
    fun analyzeAndAutoMaster(tracks: List<StudioTrack>, profile: MasterProfile): MasterParams {
        val audible = tracks.filter { !it.muted }
        val avgRms = if (audible.isEmpty()) 0.16f else {
            val activeRms = audible.map { computeTrackRms(it) }.filter { it > 0.01f }
            if (activeRms.isEmpty()) 0.16f else activeRms.average().toFloat()
        }
        val spectralTilt = estimateBrightTilt(audible) // > 0 bright, < 0 dark/muddy
        val driveTrim = when {
            avgRms < 0.10f -> 1.12f
            avgRms < 0.18f -> 1.00f
            avgRms < 0.26f -> 0.90f
            else -> 0.82f
        }
        val eqHighAdjust = (-spectralTilt * 2.0f).coerceIn(-1.5f, 2.0f)

        return when (profile) {
            MasterProfile.UNIVERSAL -> MasterParams(
                gain = (0.94f * driveTrim).coerceIn(0.70f, 1.14f),
                eqLowDb = 0.8f,
                eqLowMidDb = -0.5f,
                eqHighMidDb = 0.8f,
                eqHighDb = (1.2f + eqHighAdjust).coerceIn(-1f, 3.5f),
                limiterThresholdDb = -3.2f,
                limiterCeilingDb = -0.3f,
                limiterReleaseMs = 85f,
                stereoWidth = 1.18f
            )
            MasterProfile.FIRE -> MasterParams(
                gain = (1.02f * driveTrim).coerceIn(0.78f, 1.18f),
                eqLowDb = 2.2f,
                eqLowMidDb = -1.2f,
                eqHighMidDb = 1.0f,
                eqHighDb = (1.6f + eqHighAdjust).coerceIn(-0.5f, 4.0f),
                limiterThresholdDb = -4.8f,
                limiterCeilingDb = -0.2f,
                limiterReleaseMs = 60f,
                stereoWidth = 1.24f
            )
            MasterProfile.CLARITY -> MasterParams(
                gain = (0.92f * driveTrim).coerceIn(0.70f, 1.12f),
                eqLowDb = 0.0f,
                eqLowMidDb = -1.4f,
                eqHighMidDb = 1.8f,
                eqHighDb = (2.4f + eqHighAdjust).coerceIn(0.5f, 4.5f),
                limiterThresholdDb = -2.6f,
                limiterCeilingDb = -0.4f,
                limiterReleaseMs = 95f,
                stereoWidth = 1.22f
            )
            MasterProfile.TAPE -> MasterParams(
                gain = (0.90f * driveTrim).coerceIn(0.68f, 1.10f),
                eqLowDb = 1.5f,
                eqLowMidDb = 0.5f,
                eqHighMidDb = -0.3f,
                eqHighDb = (0.2f + eqHighAdjust * 0.5f).coerceIn(-2.0f, 2.0f),
                limiterThresholdDb = -3.8f,
                limiterCeilingDb = -0.5f,
                limiterReleaseMs = 130f,
                stereoWidth = 1.08f
            )
            MasterProfile.GRAND_STUDIO -> MasterParams(
                gain = (1.06f * driveTrim).coerceIn(0.80f, 1.19f),
                eqLowDb = 1.9f,
                eqLowMidDb = -0.9f,
                eqHighMidDb = 1.5f,
                eqHighDb = (2.6f + eqHighAdjust).coerceIn(0.8f, 4.5f),
                limiterThresholdDb = -4.2f,
                limiterCeilingDb = -0.1f,
                limiterReleaseMs = 72f,
                stereoWidth = 1.32f
            )
        }
    }

    /**
     * Fast on-device Auto Key & Scale Detector using zero-allocation autocorrelation
     * pitch-class histogram matching against Krumhansl Major/Minor profiles.
     */
    fun detectKeyAndScale(tracks: List<StudioTrack>, preferredTrackId: String? = null): Pair<Int, MusicalScale> {
        val chroma = FloatArray(12)
        val majorProfile = floatArrayOf(6.35f, 2.23f, 3.48f, 2.33f, 4.38f, 4.09f, 2.52f, 5.19f, 2.39f, 3.66f, 2.29f, 2.88f)
        val minorProfile = floatArrayOf(6.33f, 2.68f, 3.52f, 5.38f, 2.60f, 3.53f, 2.54f, 4.75f, 3.98f, 2.69f, 3.34f, 3.17f)

        val preferred = preferredTrackId?.let { id -> tracks.filter { it.id == id && it.clips.isNotEmpty() } }.orEmpty()
        val candidates = if (preferred.isNotEmpty()) preferred else tracks.filter { !it.muted && it.clips.isNotEmpty() }
        for (tr in candidates) {
            for (clip in tr.clips) {
                val pcm = clip.samples
                val sr = clip.sampleRate.coerceAtLeast(8000)
                val win = 1024
                if (pcm.size < win) continue
                val step = (pcm.size / 36).coerceAtLeast(win)
                var pos = 0
                while (pos + win <= pcm.size) {
                    val f0 = detectFramePitchHz(pcm, pos, win, sr)
                    if (f0 in 70f..900f) {
                        val midi = 69.0 + 12.0 * kotlin.math.log2(f0 / 440.0)
                        val pc = (((kotlin.math.round(midi).toInt()) % 12) + 12) % 12
                        chroma[pc] += 1f
                    }
                    pos += step
                }
            }
        }

        val total = chroma.sum()
        if (total < 1f) return 7 to MusicalScale.MAJOR // Default G Major if empty

        var bestKey = 0
        var bestScale = MusicalScale.MAJOR
        var bestScore = Float.NEGATIVE_INFINITY
        for (k in 0..11) {
            var majScore = 0f
            var minScore = 0f
            for (i in 0..11) {
                val v = chroma[(k + i) % 12]
                majScore += v * majorProfile[i]
                minScore += v * minorProfile[i]
            }
            if (majScore > bestScore) { bestScore = majScore; bestKey = k; bestScale = MusicalScale.MAJOR }
            if (minScore > bestScore) { bestScore = minScore; bestKey = k; bestScale = MusicalScale.MINOR }
        }
        return bestKey to bestScale
    }

    /**
     * Finds the best instrumental/beat track (by name or non-selected longest track)
     * and estimates its musical key & scale using pitch-class histogram matching.
     */
    fun detectBeatKeyAndScale(tracks: List<StudioTrack>, vocalTrackId: String? = null): Triple<Int, MusicalScale, String>? {
        val beatKeywords = listOf("beat", "inst", "drum", "bass", "piano", "guitar", "music", "track")
        val withClips = tracks.filter { !it.muted && it.clips.isNotEmpty() }
        if (withClips.isEmpty()) return null
        val beatTrack = withClips.firstOrNull { tr ->
            tr.id != vocalTrackId && beatKeywords.any { kw -> tr.name.lowercase().contains(kw) }
        } ?: withClips
            .filter { it.id != vocalTrackId }
            .maxByOrNull { tr -> tr.clips.sumOf { it.durationSec } }
            ?: withClips.firstOrNull()
            ?: return null
        val (root, scale) = detectKeyAndScale(listOf(beatTrack), preferredTrackId = beatTrack.id)
        return Triple(root, scale, beatTrack.name)
    }

    /**
     * Estimates track tempo (BPM, 60..180) from onset energy envelope autocorrelation.
     * Returns null when the clip is too short or lacks a rhythmic pulse.
     */
    fun detectBpm(samples: FloatArray, sampleRate: Int): Int? {
        if (samples.size < sampleRate * 3) return null
        val hop = (sampleRate / 100).coerceAtLeast(128) // ~10ms energy frames
        val maxSamples = minOf(samples.size, sampleRate * 45)
        val frames = maxSamples / hop
        if (frames < 300) return null

        val env = FloatArray(frames)
        var prevEnergy = 0f
        var maxOnset = 0f
        for (f in 0 until frames) {
            val base = f * hop
            var e = 0f
            val end = minOf(base + hop, maxSamples)
            var i = base
            while (i < end) {
                val s = samples[i]
                e += s * s
                i += 2
            }
            val rms = sqrt(e / ((end - base) / 2).coerceAtLeast(1))
            val onset = (rms - prevEnergy).coerceAtLeast(0f)
            env[f] = onset
            if (onset > maxOnset) maxOnset = onset
            prevEnergy = rms
        }
        if (maxOnset < 0.01f) return null

        // Autocorrelate over BPM range 68..176 (at ~100 frames/sec)
        val minLag = (100.0 * 60.0 / 176.0).toInt().coerceAtLeast(25)
        val maxLag = (100.0 * 60.0 / 68.0).toInt().coerceAtMost(frames / 2)
        var bestLag = -1
        var bestCorr = 0f
        var sumTotal = 0f
        for (lag in minLag..maxLag) {
            var corr = 0f
            var i = 0
            val lim = frames - lag
            while (i < lim) {
                corr += env[i] * env[i + lag]
                i++
            }
            sumTotal += corr
            if (corr > bestCorr) {
                bestCorr = corr
                bestLag = lag
            }
        }
        val avgCorr = sumTotal / (maxLag - minLag + 1).coerceAtLeast(1)
        if (bestLag <= 0 || bestCorr < avgCorr * 1.25f) return null

        val rawBpm = 60.0 * (sampleRate.toDouble() / hop.toDouble()) / bestLag.toDouble()
        var bpm = rawBpm
        while (bpm < 78.0) bpm *= 2.0
        while (bpm > 164.0) bpm *= 0.5
        return kotlin.math.round(bpm).toInt().coerceIn(60, 180)
    }

    private fun detectFramePitchHz(pcm: FloatArray, start: Int, win: Int, sr: Int): Float {
        var rms = 0f
        for (i in 0 until win) {
            val s = pcm[start + i]
            rms += s * s
        }
        if (sqrt(rms / win) < 0.025f) return -1f
        val minLag = (sr / 850).coerceAtLeast(8)
        val maxLag = (sr / 75).coerceAtMost(win / 2)
        var bestLag = -1
        var bestCorr = 0f
        for (lag in minLag..maxLag) {
            var sum = 0f
            var norm = 0f
            var i = 0
            while (i + lag < win) {
                val a = pcm[start + i]
                val b = pcm[start + i + lag]
                sum += a * b
                norm += a * a + b * b
                i += 2
            }
            val corr = if (norm > 1e-5f) (2f * sum) / norm else 0f
            if (corr > bestCorr) { bestCorr = corr; bestLag = lag }
        }
        return if (bestLag > 0 && bestCorr > 0.42f) sr.toFloat() / bestLag else -1f
    }

    /**
     * Queries real Android AudioManager input/output devices (Mic, Wired Headset, USB DAC, Bluetooth).
     */
    fun queryAudioDevices(context: Context): Pair<List<AudioDeviceOption>, List<AudioDeviceOption>> {
        val defaultsIn = listOf(AudioDeviceOption(-1, "System Default Mic", "Auto"))
        val defaultsOut = listOf(AudioDeviceOption(-1, "System Default Output", "Auto"))
        return try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return defaultsIn to defaultsOut

            val ins = defaultsIn + am.getDevices(AudioManager.GET_DEVICES_INPUTS)
                .distinctBy { it.type to it.productName.toString() }
                .map { dev ->
                    AudioDeviceOption(
                        id = dev.id,
                        label = friendlyDeviceName(dev),
                        typeLabel = deviceTypeShort(dev.type)
                    )
                }

            val outs = defaultsOut + am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                .distinctBy { it.type to it.productName.toString() }
                .map { dev ->
                    AudioDeviceOption(
                        id = dev.id,
                        label = friendlyDeviceName(dev),
                        typeLabel = deviceTypeShort(dev.type)
                    )
                }
            ins to outs
        } catch (_: Throwable) {
            defaultsIn to defaultsOut
        }
    }

    private fun friendlyDeviceName(dev: AudioDeviceInfo): String {
        val prod = dev.productName?.toString()?.trim().orEmpty()
        val type = when (dev.type) {
            AudioDeviceInfo.TYPE_BUILTIN_MIC -> "Built-in Microphone"
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Phone Speaker"
            AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "Earpiece"
            AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired Headset"
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Wired Headphones"
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth Audio"
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth Mic"
            AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET -> "USB Audio Interface"
            else -> if (Build.VERSION.SDK_INT >= 31 && dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET) "BLE Headset"
            else "Audio Device"
        }
        return if (prod.isNotBlank() && !prod.equals("android", ignoreCase = true)) "$type ($prod)" else type
    }

    private fun deviceTypeShort(type: Int): String = when (type) {
        AudioDeviceInfo.TYPE_BUILTIN_MIC -> "MIC"
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "SPK"
        AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "WIRE"
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "BT"
        AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET -> "USB"
        else -> "IO"
    }

    private fun computeTrackRms(track: StudioTrack): Float {
        if (track.clips.isEmpty()) return 0.16f
        var sumSq = 0.0
        var count = 0
        for (c in track.clips) {
            val s = c.samples
            val stride = (s.size / 1024).coerceAtLeast(1)
            var i = 0
            while (i < s.size) {
                val v = s[i].toDouble()
                sumSq += v * v
                count++
                i += stride
            }
        }
        return if (count > 0) sqrt(sumSq / count).toFloat() else 0.16f
    }

    private fun estimateBrightTilt(tracks: List<StudioTrack>): Float {
        var totalEnergy = 0.0
        var hfEnergy = 0.0
        for (tr in tracks) {
            for (c in tr.clips) {
                val s = c.samples
                val stride = (s.size / 1024).coerceAtLeast(1)
                var prev = 0f
                var i = 0
                while (i < s.size) {
                    val v = s[i]
                    val diff = abs(v - prev)
                    totalEnergy += abs(v)
                    hfEnergy += diff
                    prev = v
                    i += stride
                }
            }
        }
        if (totalEnergy < 1e-4) return 0f
        val ratio = (hfEnergy / totalEnergy).toFloat()
        return ((ratio - 0.35f) * 2.5f).coerceIn(-1f, 1f)
    }
}
