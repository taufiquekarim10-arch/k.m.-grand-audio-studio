package com.example.audio

/**
 * One-tap pro Vocal Chain Presets configuring Tune + EQ + Comp + Reverb + Delay + Limiter
 * in a clean, balanced signal flow tailored for real mobile recording styles.
 */
enum class VocalChainPreset(val label: String, val shortHint: String) {
    BONGO_FLAVA("Bongo Flava", "Silky • Warm"),
    TRAP("Trap", "Tight • Bright"),
    GOSPEL("Gospel", "Big Hall • Wide"),
    RNB_SMOOTH("R&B Smooth", "Airy • Soft"),
    PODCAST("Podcast", "Clean • Dry"),
    CLEAR("Clear FX", "Reset all")
}

fun TrackFxChain.applyVocalChainPreset(preset: VocalChainPreset): TrackFxChain = when (preset) {
    VocalChainPreset.BONGO_FLAVA -> copy(
        grandTune = grandTune.copy(enabled = true, retuneTimeMs = 24f, retuneAmount = 0.88f, humanize = 0.25f, mix = 0.92f),
        peq2 = peq2.copy(
            enabled = true,
            bands = peq2.bands.mapIndexed { idx, b ->
                when (idx) {
                    1 -> b.copy(freqHz = 110f, gainDb = -1.5f)
                    2 -> b.copy(freqHz = 380f, gainDb = -2.0f)
                    4 -> b.copy(freqHz = 3000f, gainDb = 2.2f)
                    6 -> b.copy(freqHz = 11500f, gainDb = 3.2f)
                    else -> b
                }
            }
        ),
        compressor = compressor.copy(enabled = true, thresholdDb = -19f, ratio = 4.2f, attackMs = 9f, releaseMs = 110f, makeupDb = 4.0f, amount = 1f),
        stereoReverb = stereoReverb.copy(enabled = true, roomSize = 0.68f, preDelayMs = 26f, damping = 0.42f, mass = 0.65f, width = 1.25f, mix = 0.30f),
        pingPongDelay = pingPongDelay.copy(enabled = true, timeMs = 375f, feedback = 0.38f, mix = 0.18f),
        chorus = chorus.copy(enabled = false),
        limiter = limiter.copy(enabled = true, thresholdDb = -4.5f, ceilingDb = -0.3f, releaseMs = 70f)
    )
    VocalChainPreset.TRAP -> copy(
        grandTune = grandTune.copy(enabled = true, retuneTimeMs = 4f, retuneAmount = 1.0f, humanize = 0.04f, mix = 1.0f),
        peq2 = peq2.copy(
            enabled = true,
            bands = peq2.bands.mapIndexed { idx, b ->
                when (idx) {
                    1 -> b.copy(freqHz = 120f, gainDb = -2.5f)
                    2 -> b.copy(freqHz = 340f, gainDb = -2.8f)
                    4 -> b.copy(freqHz = 3500f, gainDb = 3.0f)
                    6 -> b.copy(freqHz = 12000f, gainDb = 4.2f)
                    else -> b
                }
            }
        ),
        compressor = compressor.copy(enabled = true, thresholdDb = -22f, ratio = 6.5f, attackMs = 4f, releaseMs = 80f, makeupDb = 5.5f, amount = 1f),
        stereoReverb = stereoReverb.copy(enabled = true, roomSize = 0.58f, preDelayMs = 18f, damping = 0.45f, mass = 0.58f, width = 1.2f, mix = 0.24f),
        pingPongDelay = pingPongDelay.copy(enabled = true, timeMs = 280f, feedback = 0.44f, mix = 0.20f),
        chorus = chorus.copy(enabled = false),
        limiter = limiter.copy(enabled = true, thresholdDb = -6.0f, ceilingDb = -0.2f, releaseMs = 55f)
    )
    VocalChainPreset.GOSPEL -> copy(
        grandTune = grandTune.copy(enabled = true, retuneTimeMs = 58f, retuneAmount = 0.72f, humanize = 0.48f, mix = 0.86f),
        peq2 = peq2.copy(
            enabled = true,
            bands = peq2.bands.mapIndexed { idx, b ->
                when (idx) {
                    1 -> b.copy(freqHz = 115f, gainDb = 1.5f)
                    2 -> b.copy(freqHz = 360f, gainDb = -1.2f)
                    4 -> b.copy(freqHz = 2600f, gainDb = 2.0f)
                    6 -> b.copy(freqHz = 10500f, gainDb = 2.8f)
                    else -> b
                }
            }
        ),
        compressor = compressor.copy(enabled = true, thresholdDb = -18f, ratio = 3.8f, attackMs = 14f, releaseMs = 150f, makeupDb = 3.5f, amount = 1f),
        stereoReverb = stereoReverb.copy(enabled = true, roomSize = 0.88f, preDelayMs = 42f, damping = 0.30f, mass = 0.86f, width = 1.45f, mix = 0.46f),
        pingPongDelay = pingPongDelay.copy(enabled = true, timeMs = 450f, feedback = 0.34f, mix = 0.16f),
        chorus = chorus.copy(enabled = true, rateHz = 0.55f, depth = 0.62f, mix = 0.26f),
        limiter = limiter.copy(enabled = true, thresholdDb = -3.8f, ceilingDb = -0.3f, releaseMs = 95f)
    )
    VocalChainPreset.RNB_SMOOTH -> copy(
        grandTune = grandTune.copy(enabled = true, retuneTimeMs = 42f, retuneAmount = 0.82f, humanize = 0.38f, mix = 0.90f),
        peq2 = peq2.copy(
            enabled = true,
            bands = peq2.bands.mapIndexed { idx, b ->
                when (idx) {
                    1 -> b.copy(freqHz = 120f, gainDb = 1.2f)
                    2 -> b.copy(freqHz = 400f, gainDb = -1.8f)
                    4 -> b.copy(freqHz = 2800f, gainDb = 1.6f)
                    6 -> b.copy(freqHz = 12000f, gainDb = 3.8f)
                    else -> b
                }
            }
        ),
        compressor = compressor.copy(enabled = true, thresholdDb = -17f, ratio = 3.5f, attackMs = 16f, releaseMs = 140f, makeupDb = 3.0f, amount = 1f),
        stereoReverb = stereoReverb.copy(enabled = true, roomSize = 0.78f, preDelayMs = 34f, damping = 0.38f, mass = 0.74f, width = 1.35f, mix = 0.36f),
        pingPongDelay = pingPongDelay.copy(enabled = true, timeMs = 380f, feedback = 0.40f, mix = 0.18f),
        chorus = chorus.copy(enabled = true, rateHz = 0.42f, depth = 0.48f, mix = 0.18f),
        limiter = limiter.copy(enabled = true, thresholdDb = -4.0f, ceilingDb = -0.3f, releaseMs = 90f)
    )
    VocalChainPreset.PODCAST -> copy(
        grandTune = grandTune.copy(enabled = false),
        peq2 = peq2.copy(
            enabled = true,
            bands = peq2.bands.mapIndexed { idx, b ->
                when (idx) {
                    1 -> b.copy(freqHz = 100f, gainDb = 2.0f)
                    2 -> b.copy(freqHz = 360f, gainDb = -2.2f)
                    4 -> b.copy(freqHz = 3200f, gainDb = 2.5f)
                    6 -> b.copy(freqHz = 9500f, gainDb = 1.5f)
                    else -> b
                }
            }
        ),
        compressor = compressor.copy(enabled = true, thresholdDb = -20f, ratio = 4.5f, attackMs = 6f, releaseMs = 100f, makeupDb = 4.8f, amount = 1f),
        stereoReverb = stereoReverb.copy(enabled = false),
        pingPongDelay = pingPongDelay.copy(enabled = false),
        chorus = chorus.copy(enabled = false),
        limiter = limiter.copy(enabled = true, thresholdDb = -3.5f, ceilingDb = -0.5f, releaseMs = 80f)
    )
    VocalChainPreset.CLEAR -> copy(
        grandTune = grandTune.copy(enabled = false),
        peq2 = peq2.copy(enabled = false),
        compressor = compressor.copy(enabled = false),
        stereoReverb = stereoReverb.copy(enabled = false),
        pingPongDelay = pingPongDelay.copy(enabled = false),
        chorus = chorus.copy(enabled = false),
        flanger = flanger.copy(enabled = false),
        phaser = phaser.copy(enabled = false),
        limiter = limiter.copy(enabled = false)
    )
}
