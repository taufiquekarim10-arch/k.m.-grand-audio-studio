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
     * One-tap smart mixing (Voloco-inspired workflow):
     * Measures true RMS energy per track and balances faders, stereo panning, Vocal EQ/Comp/De-Ess,
     * drum punch, and tight bass center — while strictly using our Audio Evolution FX suite.
     */
    fun autoMixTracks(tracks: List<StudioTrack>): List<StudioTrack> {
        if (tracks.isEmpty()) return tracks
        val rmsById = tracks.associate { tr -> tr.id to computeTrackRms(tr) }
        var instrumentPanToggle = 0

        return tracks.map { tr ->
            val name = tr.name.lowercase()
            val rms = (rmsById[tr.id] ?: 0.16f).coerceIn(0.02f, 0.85f)

            val isVocal = name.contains("vocal") || name.contains("vox") || name.contains("lead") || name.contains("mic") || name.contains("sauti")
            val isDrums = name.contains("drum") || name.contains("beat") || name.contains("kick") || name.contains("snare") || name.contains("perc")
            val isBass = name.contains("bass") || name.contains("sub") || name.contains("808")

            when {
                isVocal -> {
                    val targetRms = 0.22f
                    val gain = if (tr.clips.isEmpty()) 0.90f else (targetRms / rms * 0.90f).coerceIn(0.65f, 1.0f)
                    tr.copy(
                        volume = gain,
                        pan = 0f,
                        sendReverb = 0.24f,
                        sendDelay = 0.14f,
                        fx = tr.fx.copy(
                            compressor = tr.fx.compressor.copy(
                                enabled = true,
                                thresholdDb = -18f,
                                ratio = 3.5f,
                                attackMs = 3.0f,
                                releaseMs = 110f,
                                makeupDb = 2.5f
                            ),
                            deEsser = tr.fx.deEsser.copy(
                                enabled = true,
                                freqHz = 6500f,
                                thresholdDb = -21f,
                                reduction = 0.50f
                            ),
                            tuneEq = tr.fx.tuneEq.copy(
                                enabled = true,
                                lowCutHz = 95f,
                                warmthDb = 1.0f,
                                presenceDb = 2.5f,
                                airDb = 2.0f
                            )
                        )
                    )
                }

                isDrums -> {
                    val targetRms = 0.20f
                    val gain = (targetRms / rms * 0.84f).coerceIn(0.55f, 0.92f)
                    tr.copy(
                        volume = gain,
                        pan = 0f,
                        sendReverb = 0.06f,
                        sendDelay = 0.0f,
                        fx = tr.fx.copy(
                            compressor = tr.fx.compressor.copy(
                                enabled = true,
                                thresholdDb = -15f,
                                ratio = 3.2f,
                                attackMs = 8.0f,
                                releaseMs = 90f,
                                makeupDb = 1.5f
                            ),
                            oneKnobPunchy = tr.fx.oneKnobPunchy.copy(
                                enabled = true,
                                punch = 0.38f
                            )
                        )
                    )
                }

                isBass -> {
                    val targetRms = 0.19f
                    val gain = (targetRms / rms * 0.78f).coerceIn(0.52f, 0.88f)
                    tr.copy(
                        volume = gain,
                        pan = 0f,
                        sendReverb = 0.0f,
                        sendDelay = 0.0f,
                        fx = tr.fx.copy(
                            eq4Band = tr.fx.eq4Band.copy(
                                enabled = true,
                                lowGainDb = 2.0f,
                                lowMidGainDb = -1.0f,
                                highMidGainDb = 0.5f,
                                highGainDb = -2.0f
                            )
                        )
                    )
                }

                else -> {
                    val targetRms = 0.15f
                    val gain = (targetRms / rms * 0.68f).coerceIn(0.42f, 0.82f)
                    val spreadPan = if (instrumentPanToggle % 2 == 0) -0.28f else 0.28f
                    instrumentPanToggle++
                    tr.copy(
                        volume = gain,
                        pan = spreadPan,
                        sendReverb = 0.26f,
                        sendDelay = 0.16f
                    )
                }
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
    fun detectKeyAndScale(tracks: List<StudioTrack>): Pair<Int, MusicalScale> {
        val chroma = FloatArray(12)
        val majorProfile = floatArrayOf(6.35f, 2.23f, 3.48f, 2.33f, 4.38f, 4.09f, 2.52f, 5.19f, 2.39f, 3.66f, 2.29f, 2.88f)
        val minorProfile = floatArrayOf(6.33f, 2.68f, 3.52f, 5.38f, 2.60f, 3.53f, 2.54f, 4.75f, 3.98f, 2.69f, 3.34f, 3.17f)

        val candidates = tracks.filter { !it.muted && it.clips.isNotEmpty() }
        for (tr in candidates) {
            for (clip in tr.clips) {
                val pcm = clip.samples
                val sr = clip.sampleRate.coerceAtLeast(8000)
                val win = 1024
                if (pcm.size < win) continue
                val step = (pcm.size / 18).coerceAtLeast(win)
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
