package com.example.audio

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Real Factory & User Preset engine for Best Classic Music Pro.
 * - Factory presets apply genuinely distinct, studio-tuned DSP parameters for every FX plugin.
 * - User presets ("My Presets") serialize the exact active FX parameters to SharedPreferences
 *   via org.json so they persist across restarts and can be recalled or deleted anytime.
 */
data class FactoryFxPreset(
    val name: String,
    val subtitle: String,
    val apply: (TrackFxChain) -> TrackFxChain
)

data class UserFxPreset(
    val id: String,
    val fxKey: String,
    val name: String,
    val paramsJson: String
)

object FxPresetManager {
    private const val PREFS_NAME = "grand_fx_user_presets_v1"
    private const val KEY_LIST_PREFIX = "presets_"

    /** Return 4-5 real, audible studio factory presets tailored for the given FX type. */
    fun factoryPresetsFor(fx: FxType): List<FactoryFxPreset> = when (fx) {
        FxType.GRAND_TUNE -> listOf(
            FactoryFxPreset("Natural Lead", "Smooth • 45ms • Subtle") {
                it.copy(grandTune = it.grandTune.copy(enabled = true, retuneTimeMs = 45f, retuneAmount = 0.78f, humanize = 0.35f, mix = 0.90f))
            },
            FactoryFxPreset("Hard Trap", "0ms • Locked • Crisp") {
                it.copy(grandTune = it.grandTune.copy(enabled = true, retuneTimeMs = 0f, retuneAmount = 1.0f, humanize = 0.0f, mix = 1.0f))
            },
            FactoryFxPreset("Bongo Silk", "18ms • Warm • Melodic") {
                it.copy(grandTune = it.grandTune.copy(enabled = true, retuneTimeMs = 18f, retuneAmount = 0.92f, humanize = 0.14f, formantCorr = 0.95f, mix = 1.0f))
            },
            FactoryFxPreset("Gospel Vibrato", "32ms • Lively • Rich") {
                it.copy(grandTune = it.grandTune.copy(enabled = true, retuneTimeMs = 32f, retuneAmount = 0.85f, vibratoDepth = 28f, vibratoRate = 5.4f, humanize = 0.28f))
            },
            FactoryFxPreset("Robot Shine", "0ms • Formant • Bright") {
                it.copy(grandTune = it.grandTune.copy(enabled = true, retuneTimeMs = 0f, retuneAmount = 1.0f, formantCorr = 0.55f, humanize = 0f, mix = 1.0f))
            }
        )
        FxType.VOCAL_TUNE_LITE -> listOf(
            FactoryFxPreset("Natural Tune", "Gentle • Smooth • Open") {
                it.copy(vocalTuneLite = it.vocalTuneLite.copy(enabled = true, amount = 0.52f))
            },
            FactoryFxPreset("Hard Tune", "Snappy • Tight • Modern") {
                it.copy(vocalTuneLite = it.vocalTuneLite.copy(enabled = true, amount = 0.95f))
            },
            FactoryFxPreset("Super Vocoder", "Locked • Synth • Bold") {
                it.copy(vocalTuneLite = it.vocalTuneLite.copy(enabled = true, amount = 1.0f))
            },
            FactoryFxPreset("Soft Polish", "Light • Transparent") {
                it.copy(vocalTuneLite = it.vocalTuneLite.copy(enabled = true, amount = 0.30f))
            }
        )
        FxType.GRAND_REVERB -> listOf(
            FactoryFxPreset("Cathedral Gold", "Lush • Long • Wide") {
                it.copy(grandReverb = it.grandReverb.copy(enabled = true, size = 0.94f, decay = 0.88f, preDelayMs = 45f, shimmer = 0.42f, width = 1.5f, mix = 0.44f))
            },
            FactoryFxPreset("Bongo Room", "Tight • Warm • Clear") {
                it.copy(grandReverb = it.grandReverb.copy(enabled = true, size = 0.52f, decay = 0.42f, preDelayMs = 18f, damping = 0.58f, shimmer = 0.12f, mix = 0.24f))
            },
            FactoryFxPreset("Vocal Halo", "Airy • Shimmer • Duck") {
                it.copy(grandReverb = it.grandReverb.copy(enabled = true, size = 0.82f, decay = 0.72f, preDelayMs = 34f, shimmer = 0.65f, ducking = 0.55f, mix = 0.36f))
            },
            FactoryFxPreset("Plate Silk", "Dense • Bright • Smooth") {
                it.copy(grandReverb = it.grandReverb.copy(enabled = true, size = 0.68f, decay = 0.58f, preDelayMs = 12f, damping = 0.28f, lowCutHz = 260f, mix = 0.30f))
            },
            FactoryFxPreset("Dream Wash", "Huge • Ethereal • Deep") {
                it.copy(grandReverb = it.grandReverb.copy(enabled = true, size = 0.98f, decay = 0.95f, shimmer = 0.78f, modulation = 0.70f, mix = 0.58f))
            }
        )
        FxType.GRAND_DELAY -> listOf(
            FactoryFxPreset("Bongo Echo", "1/4 • Warm • Ducked") {
                it.copy(grandDelay = it.grandDelay.copy(enabled = true, timeLMs = 360f, timeRMs = 360f, feedback = 0.40f, ducking = 0.52f, highCutHz = 6200f, mix = 0.28f))
            },
            FactoryFxPreset("Wide Ping Pong", "L/R • Bouncing • Crisp") {
                it.copy(grandDelay = it.grandDelay.copy(enabled = true, timeLMs = 280f, timeRMs = 420f, feedback = 0.54f, pingPong = true, drive = 0.22f, mix = 0.36f))
            },
            FactoryFxPreset("Slapback Tape", "Short • Analog • Thick") {
                it.copy(grandDelay = it.grandDelay.copy(enabled = true, timeLMs = 115f, timeRMs = 128f, feedback = 0.18f, drive = 0.48f, modDepth = 0.40f, mix = 0.30f))
            },
            FactoryFxPreset("Throw Tail", "Long • Spacious • Airy") {
                it.copy(grandDelay = it.grandDelay.copy(enabled = true, timeLMs = 500f, timeRMs = 750f, feedback = 0.62f, diffusion = 0.60f, ducking = 0.60f, mix = 0.42f))
            }
        )
        FxType.GRAND_COMPRESSOR -> listOf(
            FactoryFxPreset("Smooth Vocal", "Opto • Gentle • Full") {
                it.copy(grandCompressor = it.grandCompressor.copy(enabled = true, thresholdDb = -18f, ratio = 3.2f, attackMs = 12f, releaseMs = 140f, kneeDb = 8f, makeupDb = 3.5f, mix = 1f))
            },
            FactoryFxPreset("In-Your-Face", "FET • Punchy • Loud") {
                it.copy(grandCompressor = it.grandCompressor.copy(enabled = true, thresholdDb = -24f, ratio = 6.0f, attackMs = 3f, releaseMs = 85f, kneeDb = 3f, makeupDb = 6.5f, warmth = 0.5f, mix = 1f))
            },
            FactoryFxPreset("Parallel Glue", "Blended • Thick • Alive") {
                it.copy(grandCompressor = it.grandCompressor.copy(enabled = true, thresholdDb = -28f, ratio = 8.0f, attackMs = 5f, releaseMs = 110f, makeupDb = 8f, mix = 0.48f))
            },
            FactoryFxPreset("Gentle Level", "Broadcast • Clean • Even") {
                it.copy(grandCompressor = it.grandCompressor.copy(enabled = true, thresholdDb = -14f, ratio = 2.2f, attackMs = 20f, releaseMs = 180f, kneeDb = 10f, makeupDb = 2f, mix = 1f))
            }
        )
        FxType.GRAND_EQ -> listOf(
            FactoryFxPreset("Vocal Presence", "Air • Clarity • Cut Mud") {
                it.copy(grandEq = it.grandEq.copy(enabled = true, lowDb = -1.5f, lowMidDb = -2.2f, midDb = 0.5f, highMidDb = 2.8f, airDb = 3.2f, warmth = 0.25f))
            },
            FactoryFxPreset("Warm Velvet", "Rich • Smooth • Silky") {
                it.copy(grandEq = it.grandEq.copy(enabled = true, lowDb = 2.2f, lowMidDb = 0.8f, midDb = -0.5f, highMidDb = 0.5f, airDb = 1.8f, tiltDb = -1.0f, warmth = 0.55f))
            },
            FactoryFxPreset("Radio Crisp", "Bright • Wide • Open") {
                it.copy(grandEq = it.grandEq.copy(enabled = true, lowDb = -2.5f, lowMidDb = -1.8f, midDb = 1.2f, highMidDb = 3.5f, airDb = 4.5f, sideWidth = 0.45f))
            },
            FactoryFxPreset("Flat Reset", "Neutral • Zero Gain") {
                it.copy(grandEq = it.grandEq.copy(enabled = true, lowDb = 0f, lowMidDb = 0f, midDb = 0f, highMidDb = 0f, airDb = 0f, tiltDb = 0f, warmth = 0.1f, sideWidth = 0f))
            }
        )
        FxType.GRAND_LIMITER -> listOf(
            FactoryFxPreset("Streaming Safe", "-1.0 dB • Clean • Open") {
                it.copy(grandLimiter = it.grandLimiter.copy(enabled = true, thresholdDb = -3.5f, ceilingDb = -1.0f, releaseMs = 85f, punch = 0.25f))
            },
            FactoryFxPreset("Club Loud", "-0.2 dB • Hot • Punch") {
                it.copy(grandLimiter = it.grandLimiter.copy(enabled = true, thresholdDb = -7.5f, ceilingDb = -0.2f, releaseMs = 55f, punch = 0.65f))
            },
            FactoryFxPreset("Vocal Peak Cap", "-0.5 dB • Tight • Safe") {
                it.copy(grandLimiter = it.grandLimiter.copy(enabled = true, thresholdDb = -4.0f, ceilingDb = -0.5f, releaseMs = 70f, punch = 0.35f))
            }
        )
        FxType.GRAND_SATURATOR -> listOf(
            FactoryFxPreset("Warm Tube", "Gentle • Golden • Full") {
                it.copy(grandSaturator = it.grandSaturator.copy(enabled = true, drive = 0.36f, bias = 0.12f, tapeGlue = 0.45f, tone = 0.62f, mix = 0.60f))
            },
            FactoryFxPreset("Analog Tape", "Glue • Soft • Vintage") {
                it.copy(grandSaturator = it.grandSaturator.copy(enabled = true, drive = 0.28f, bias = 0.05f, tapeGlue = 0.78f, tone = 0.52f, mix = 0.75f))
            },
            FactoryFxPreset("Crispy Grit", "Bold • Harmonic • Edge") {
                it.copy(grandSaturator = it.grandSaturator.copy(enabled = true, drive = 0.68f, bias = 0.22f, tapeGlue = 0.35f, tone = 0.76f, mix = 0.70f))
            }
        )
        FxType.GRAND_CHORUS -> listOf(
            FactoryFxPreset("Silk Spread", "Subtle • Wide • Smooth") {
                it.copy(grandChorus = it.grandChorus.copy(enabled = true, rateHz = 0.55f, depth = 0.48f, spread = 0.85f, mix = 0.32f))
            },
            FactoryFxPreset("Dream Choir", "Lush • Deep • Stereo") {
                it.copy(grandChorus = it.grandChorus.copy(enabled = true, rateHz = 0.78f, depth = 0.78f, spread = 1.0f, mix = 0.55f))
            },
            FactoryFxPreset("Tight Double", "Focused • Thick • Crisp") {
                it.copy(grandChorus = it.grandChorus.copy(enabled = true, rateHz = 1.15f, depth = 0.36f, spread = 0.70f, mix = 0.42f))
            }
        )
        FxType.GRAND_DE_ESSER -> listOf(
            FactoryFxPreset("Soft Sibilance", "6.8k • Natural • Clean") {
                it.copy(grandDeEsser = it.grandDeEsser.copy(enabled = true, freqHz = 6800f, thresholdDb = -22f, amount = 0.52f, smooth = 0.65f))
            },
            FactoryFxPreset("Heavy Tame", "5.8k • Tight • Safe") {
                it.copy(grandDeEsser = it.grandDeEsser.copy(enabled = true, freqHz = 5800f, thresholdDb = -28f, amount = 0.82f, smooth = 0.55f))
            },
            FactoryFxPreset("Bright Air Guard", "8.2k • Gentle • Open") {
                it.copy(grandDeEsser = it.grandDeEsser.copy(enabled = true, freqHz = 8200f, thresholdDb = -20f, amount = 0.45f, smooth = 0.75f))
            }
        )
        FxType.GRAND_GATE -> listOf(
            FactoryFxPreset("Studio Booth", "Clean • Silent Gaps") {
                it.copy(grandGate = it.grandGate.copy(enabled = true, thresholdDb = -40f, hysteresisDb = 5f, rangeDb = -36f, attackMs = 3f, holdMs = 60f, releaseMs = 170f))
            },
            FactoryFxPreset("Tight Rap Gate", "Fast • Crisp • Punch") {
                it.copy(grandGate = it.grandGate.copy(enabled = true, thresholdDb = -34f, hysteresisDb = 4f, rangeDb = -40f, attackMs = 1.5f, holdMs = 35f, releaseMs = 110f))
            },
            FactoryFxPreset("Gentle Room", "Natural • Soft Decay") {
                it.copy(grandGate = it.grandGate.copy(enabled = true, thresholdDb = -46f, hysteresisDb = 6f, rangeDb = -20f, attackMs = 5f, holdMs = 90f, releaseMs = 260f))
            }
        )
        FxType.GRAND_DENOISER -> listOf(
            FactoryFxPreset("Phone Mic Clean", "Removes fan & hiss") {
                it.copy(grandDenoiser = it.grandDenoiser.copy(enabled = true, thresholdDb = -42f, reduction = 0.76f, hissGuard = 0.62f))
            },
            FactoryFxPreset("Light Polish", "Natural • Transparent") {
                it.copy(grandDenoiser = it.grandDenoiser.copy(enabled = true, thresholdDb = -48f, reduction = 0.45f, hissGuard = 0.50f))
            },
            FactoryFxPreset("Max Silence", "Strong room cut") {
                it.copy(grandDenoiser = it.grandDenoiser.copy(enabled = true, thresholdDb = -36f, reduction = 0.90f, hissGuard = 0.75f))
            }
        )
        FxType.GRAND_HARMONIZER -> listOf(
            FactoryFxPreset("Angel Choir", "Wide 3rd/5th/+Oct") {
                it.copy(grandHarmonizer = it.grandHarmonizer.copy(enabled = true, voice1Semi = 4, voice2Semi = 7, voice3Semi = -12, voice4Semi = 12, spread = 0.92f, mix = 0.46f))
            },
            FactoryFxPreset("Afro Backing", "Warm • Octave + 5th") {
                it.copy(grandHarmonizer = it.grandHarmonizer.copy(enabled = true, voice1Semi = 7, voice2Semi = 12, voice3Semi = -12, voice4Semi = 4, formantShift = 0.30f, mix = 0.38f))
            },
            FactoryFxPreset("Sub Thickener", "Deep octave below") {
                it.copy(grandHarmonizer = it.grandHarmonizer.copy(enabled = true, voice1Semi = -12, voice2Semi = -12, voice3Semi = 0, voice4Semi = 12, spread = 0.60f, mix = 0.34f))
            }
        )
        FxType.GRAND_REEVERB, FxType.REEVERB_2 -> listOf(
            FactoryFxPreset("Gold Cathedral", "Deep • Warm • Wide") {
                it.copy(reeverb2 = it.reeverb2.copy(enabled = true, size = 0.88f, decay = 0.82f, preDelayMs = 38f, highCutHz = 8800f, lowCutHz = 220f, wet = 0.44f, dry = 0.92f))
            },
            FactoryFxPreset("Vocal Plate", "Smooth • Bright • Close") {
                it.copy(reeverb2 = it.reeverb2.copy(enabled = true, size = 0.56f, decay = 0.52f, preDelayMs = 16f, damping = 0.32f, wet = 0.30f, dry = 1.0f))
            },
            FactoryFxPreset("Small Studio", "Natural • Intimate") {
                it.copy(reeverb2 = it.reeverb2.copy(enabled = true, size = 0.38f, decay = 0.32f, er = 0.55f, wet = 0.22f, dry = 1.0f))
            }
        )
        FxType.STEREO_REVERB -> listOf(
            FactoryFxPreset("Warm Hall", "Lush • Balanced • Wide") {
                it.copy(stereoReverb = it.stereoReverb.copy(enabled = true, roomSize = 0.78f, damping = 0.42f, preDelayMs = 32f, mix = 0.34f, width = 1.2f))
            },
            FactoryFxPreset("Tight Room", "Punchy • Close • Dry") {
                it.copy(stereoReverb = it.stereoReverb.copy(enabled = true, roomSize = 0.35f, damping = 0.62f, preDelayMs = 10f, mix = 0.20f, width = 0.9f))
            },
            FactoryFxPreset("Long Shimmer", "Ethereal • Huge Tail") {
                it.copy(stereoReverb = it.stereoReverb.copy(enabled = true, roomSize = 0.95f, damping = 0.24f, preDelayMs = 45f, mix = 0.52f, width = 1.5f))
            }
        )
        FxType.PING_PONG_DELAY -> listOf(
            FactoryFxPreset("Classic Bounce", "375ms • Balanced") {
                it.copy(pingPongDelay = it.pingPongDelay.copy(enabled = true, timeMs = 375f, feedback = 0.44f, tone = 0.62f, mix = 0.32f))
            },
            FactoryFxPreset("Fast Triplet", "240ms • Energetic") {
                it.copy(pingPongDelay = it.pingPongDelay.copy(enabled = true, timeMs = 240f, feedback = 0.50f, tone = 0.72f, mix = 0.28f))
            },
            FactoryFxPreset("Ambient Tail", "540ms • Soft • Dark") {
                it.copy(pingPongDelay = it.pingPongDelay.copy(enabled = true, timeMs = 540f, feedback = 0.60f, tone = 0.40f, mix = 0.40f))
            }
        )
        FxType.H_DELAY -> listOf(
            FactoryFxPreset("Analog Vocal", "320ms • Warm Lo-Fi") {
                it.copy(hDelay = it.hDelay.copy(enabled = true, timeMs = 320f, feedback = 0.42f, analog = 0.65f, highCutHz = 5200f, pingPong = true, mix = 0.30f))
            },
            FactoryFxPreset("Slap Echo", "110ms • Thick • Vintage") {
                it.copy(hDelay = it.hDelay.copy(enabled = true, timeMs = 110f, feedback = 0.22f, analog = 0.55f, pingPong = false, mix = 0.36f))
            },
            FactoryFxPreset("Dub Space", "480ms • Deep Feedback") {
                it.copy(hDelay = it.hDelay.copy(enabled = true, timeMs = 480f, feedback = 0.68f, modDepth = 0.45f, highCutHz = 3800f, pingPong = true, mix = 0.44f))
            }
        )
        FxType.COMPRESSOR -> listOf(
            FactoryFxPreset("CLA Vocal", "Smooth • Present • Warm") {
                it.copy(compressor = it.compressor.copy(enabled = true, thresholdDb = -20f, ratio = 4.0f, attackMs = 6f, releaseMs = 110f, makeupDb = 3.5f))
            },
            FactoryFxPreset("Punchy Lead", "Fast • Bold • Loud") {
                it.copy(compressor = it.compressor.copy(enabled = true, thresholdDb = -24f, ratio = 5.5f, attackMs = 2.5f, releaseMs = 80f, makeupDb = 5.5f))
            },
            FactoryFxPreset("Gentle Glue", "Soft • Musical • Open") {
                it.copy(compressor = it.compressor.copy(enabled = true, thresholdDb = -14f, ratio = 2.4f, attackMs = 18f, releaseMs = 160f, makeupDb = 2.0f))
            }
        )
        FxType.MULTIBAND_COMP -> listOf(
            FactoryFxPreset("Radio Ready", "Balanced 4-band glue") {
                it.copy(multibandComp = it.multibandComp.copy(enabled = true, lowThreshDb = -18f, midThreshDb = -20f, highThreshDb = -22f, lowGainDb = 1.5f, highGainDb = 2.0f))
            },
            FactoryFxPreset("Deep Control", "Tight low & crisp air") {
                it.copy(multibandComp = it.multibandComp.copy(enabled = true, lowThreshDb = -22f, lowRatio = 4.5f, midThreshDb = -24f, highGainDb = 2.8f))
            },
            FactoryFxPreset("Smooth Warm", "Gentle vocal leveling") {
                it.copy(multibandComp = it.multibandComp.copy(enabled = true, lowThreshDb = -15f, midThreshDb = -18f, highThreshDb = -20f, lowGainDb = 2.2f, highGainDb = 0.8f))
            }
        )
        FxType.EQ_3BAND -> listOf(
            FactoryFxPreset("Deep Bassy", "Sub weight + punch") {
                it.copy(eq3Band = it.eq3Band.copy(enabled = true, lowGainDb = 5.5f, midGainDb = -1.2f, highGainDb = 1.5f))
            },
            FactoryFxPreset("Club Sub", "Heavy bottom end") {
                it.copy(eq3Band = it.eq3Band.copy(enabled = true, lowGainDb = 7.5f, midGainDb = -2.0f, highGainDb = 0.5f))
            },
            FactoryFxPreset("Clear Air", "Balanced crisp tone") {
                it.copy(eq3Band = it.eq3Band.copy(enabled = true, lowGainDb = 1.0f, midGainDb = 0.5f, highGainDb = 4.0f))
            }
        )
        FxType.VINTAGE_LOFI -> listOf(
            FactoryFxPreset("1968 Vinyl", "Warm tape + soft hiss") {
                it.copy(vintage = it.vintage.copy(enabled = true, warmth = 0.72f, wowFlutter = 0.35f, drive = 0.38f, hiss = 0.22f, mix = 0.75f))
            },
            FactoryFxPreset("Cassette Dream", "Wobbly • Nostalgic") {
                it.copy(vintage = it.vintage.copy(enabled = true, warmth = 0.65f, wowFlutter = 0.68f, drive = 0.45f, hiss = 0.30f, mix = 0.85f))
            },
            FactoryFxPreset("Subtle Warmth", "Analog sheen only") {
                it.copy(vintage = it.vintage.copy(enabled = true, warmth = 0.45f, wowFlutter = 0.12f, drive = 0.20f, hiss = 0.04f, mix = 0.50f))
            }
        )
        FxType.STEALTH_DELAY -> listOf(
            FactoryFxPreset("Wide Ping Pong", "360ms • Stereo Bounce") {
                it.copy(stealthDelay = it.stealthDelay.copy(enabled = true, mode = 2, timeMs = 360f, feedback = 0.46f, width = 0.90f, ducking = 0.35f, mix = 0.34f))
            },
            FactoryFxPreset("Mid-Side Silk", "280ms • Centered Lead") {
                it.copy(stealthDelay = it.stealthDelay.copy(enabled = true, mode = 1, timeMs = 280f, feedback = 0.40f, width = 0.75f, mix = 0.28f))
            },
            FactoryFxPreset("Dirty Dub", "500ms • Overdrive Tail") {
                it.copy(stealthDelay = it.stealthDelay.copy(enabled = true, mode = 2, timeMs = 500f, feedback = 0.62f, overdrive = 0.55f, highCutHz = 4500f, mix = 0.44f))
            }
        )
        FxType.CHORUS -> listOf(
            FactoryFxPreset("Twin Vocal", "Clean stereo double") {
                it.copy(chorus = it.chorus.copy(enabled = true, rateHz = 0.75f, depth = 0.42f, mix = 0.36f))
            },
            FactoryFxPreset("Wide Stack", "Thick chorus sheen") {
                it.copy(chorus = it.chorus.copy(enabled = true, rateHz = 1.05f, depth = 0.68f, mix = 0.52f))
            },
            FactoryFxPreset("Subtle Sheen", "Light airy width") {
                it.copy(chorus = it.chorus.copy(enabled = true, rateHz = 0.48f, depth = 0.28f, mix = 0.22f))
            }
        )
        FxType.CHORUS_ENSEMBLE -> listOf(
            FactoryFxPreset("Royal Choir", "8-voice wide halo") {
                it.copy(chorusEnsemble = it.chorusEnsemble.copy(enabled = true, rateHz = 0.52f, depth = 0.65f, voices = 0.90f, width = 0.95f, mix = 0.44f))
            },
            FactoryFxPreset("Soft Strings", "Gentle lush spread") {
                it.copy(chorusEnsemble = it.chorusEnsemble.copy(enabled = true, rateHz = 0.38f, depth = 0.45f, voices = 0.65f, width = 0.75f, mix = 0.30f))
            },
            FactoryFxPreset("Hyper Wide", "Maximum stereo depth") {
                it.copy(chorusEnsemble = it.chorusEnsemble.copy(enabled = true, rateHz = 0.85f, depth = 0.82f, voices = 1.0f, width = 1.0f, mix = 0.56f))
            }
        )
        FxType.FLANGER -> listOf(
            FactoryFxPreset("Jet Sweep", "Dramatic rising swoosh") {
                it.copy(flanger = it.flanger.copy(enabled = true, rateHz = 0.32f, depth = 0.78f, feedback = 0.68f, mix = 0.46f))
            },
            FactoryFxPreset("Velvet Motion", "Subtle shimmer sweep") {
                it.copy(flanger = it.flanger.copy(enabled = true, rateHz = 0.55f, depth = 0.42f, feedback = 0.32f, mix = 0.28f))
            },
            FactoryFxPreset("Neon Metal", "Fast tight comb") {
                it.copy(flanger = it.flanger.copy(enabled = true, rateHz = 1.25f, depth = 0.65f, feedback = 0.78f, mix = 0.52f))
            }
        )
        FxType.TREMOLO -> listOf(
            FactoryFxPreset("Gentle Pulse", "Warm rhythmic motion") {
                it.copy(tremolo = it.tremolo.copy(enabled = true, rateHz = 3.8f, depth = 0.42f, stereoPhase = 0.5f))
            },
            FactoryFxPreset("Helicopter Chop", "Fast hard stereo pan") {
                it.copy(tremolo = it.tremolo.copy(enabled = true, rateHz = 7.2f, depth = 0.88f, stereoPhase = 1.0f))
            },
            FactoryFxPreset("Slow Breathe", "Wide ambient swell") {
                it.copy(tremolo = it.tremolo.copy(enabled = true, rateHz = 1.6f, depth = 0.55f, stereoPhase = 0.75f))
            }
        )
        FxType.LOVE_PHILTER -> listOf(
            FactoryFxPreset("Warm Low Pass", "Smooth underwater glow") {
                it.copy(lovePhilter = it.lovePhilter.copy(enabled = true, mode = 0, cutoff = 0.38f, resonance = 0.45f, lfoRateHz = 1.2f, mix = 0.85f))
            },
            FactoryFxPreset("Cosmic Swirl", "Resonant sweeping filter") {
                it.copy(lovePhilter = it.lovePhilter.copy(enabled = true, mode = 1, cutoff = 0.55f, resonance = 0.72f, lfoRateHz = 2.6f, drive = 0.32f, mix = 0.90f))
            },
            FactoryFxPreset("Radio Air", "High-pass telephone") {
                it.copy(lovePhilter = it.lovePhilter.copy(enabled = true, mode = 2, cutoff = 0.48f, resonance = 0.30f, lfoRateHz = 0.5f, mix = 0.92f))
            }
        )
        FxType.LIMITER -> listOf(
            FactoryFxPreset("Safe Shield", "-0.3 dB • Clean Cap") {
                it.copy(limiter = it.limiter.copy(enabled = true, thresholdDb = -3.0f, ceilingDb = -0.3f, releaseMs = 80f))
            },
            FactoryFxPreset("Tight Peak", "-1.0 dB • Streaming") {
                it.copy(limiter = it.limiter.copy(enabled = true, thresholdDb = -5.5f, ceilingDb = -1.0f, releaseMs = 60f))
            },
            FactoryFxPreset("Hot Boost", "-0.1 dB • Loudest") {
                it.copy(limiter = it.limiter.copy(enabled = true, thresholdDb = -8.0f, ceilingDb = -0.1f, releaseMs = 50f))
            }
        )
        FxType.DE_REVERB -> listOf(
            FactoryFxPreset("Dry Booth", "Removes room echo") {
                it.copy(deReverb = it.deReverb.copy(enabled = true, amount = 0.68f, sensitivity = 0.62f, tailClamp = 0.72f))
            },
            FactoryFxPreset("Soft Smooth", "Tames reflective room") {
                it.copy(deReverb = it.deReverb.copy(enabled = true, amount = 0.42f, sensitivity = 0.50f, tailClamp = 0.50f))
            },
            FactoryFxPreset("Tight Close", "Maximum dry focus") {
                it.copy(deReverb = it.deReverb.copy(enabled = true, amount = 0.85f, sensitivity = 0.78f, tailClamp = 0.85f))
            }
        )
        FxType.VOCAL_HARMONIZER -> listOf(
            FactoryFxPreset("Rainbow 3rd+5th", "Classic lush stack") {
                it.copy(harmonizer = it.harmonizer.copy(enabled = true, interval1 = 4f, interval2 = 7f, spread = 0.75f, mix = 0.36f))
            },
            FactoryFxPreset("Octave Glow", "High & low richness") {
                it.copy(harmonizer = it.harmonizer.copy(enabled = true, interval1 = 12f, interval2 = -12f, spread = 0.85f, mix = 0.32f))
            },
            FactoryFxPreset("Soul Minor", "Deep emotional chord") {
                it.copy(harmonizer = it.harmonizer.copy(enabled = true, interval1 = 3f, interval2 = 7f, spread = 0.70f, mix = 0.38f))
            }
        )
        FxType.VOCAL_HARMONIZER_2 -> listOf(
            FactoryFxPreset("Bongo Choir", "Warm backing vocal") {
                it.copy(vocalHarmonizer2 = it.vocalHarmonizer2.copy(enabled = true, spread = 0.72f, wetDb = -1.5f))
            },
            FactoryFxPreset("Wide Gospel", "Big lush stereo choir") {
                it.copy(vocalHarmonizer2 = it.vocalHarmonizer2.copy(enabled = true, spread = 0.95f, wetDb = 0.5f))
            },
            FactoryFxPreset("Intimate Double", "Soft tight support") {
                it.copy(vocalHarmonizer2 = it.vocalHarmonizer2.copy(enabled = true, spread = 0.45f, wetDb = -4.0f))
            }
        )
        FxType.ONE_KNOB_DRIVER -> oneKnobPresets("Subtle Grit", "Turbo Drive", "Fire Fuzz") { c, v -> c.copy(okDriver = c.okDriver.copy(enabled = true, amount = v)) }
        FxType.ONE_KNOB_FILTER -> oneKnobPresets("Warm Tone", "Mid Sweep", "Deep Cut") { c, v -> c.copy(okFilter = c.okFilter.copy(enabled = true, amount = v)) }
        FxType.ONE_KNOB_LOUDER -> oneKnobPresets("Clean Lift", "Radio Loud", "Max Club") { c, v -> c.copy(okLouder = c.okLouder.copy(enabled = true, amount = v)) }
        FxType.ONE_KNOB_BRIGHTER -> oneKnobPresets("Silk Air", "Crisp Sparkle", "Bright Top") { c, v -> c.copy(okBrighter = c.okBrighter.copy(enabled = true, amount = v)) }
        FxType.ONE_KNOB_WIDER -> oneKnobPresets("Angel Shine", "Bongo Glow", "Gospel Halo") { c, v -> c.copy(okWider = c.okWider.copy(enabled = true, amount = v)) }
        FxType.ONE_KNOB_SMOOTHER -> oneKnobPresets("Trim +2dB", "Boost +6dB", "Hot +10dB") { c, v -> c.copy(okSmoother = c.okSmoother.copy(enabled = true, amount = v)) }
        FxType.ONE_KNOB_PUMPER -> oneKnobPresets("Light Hype", "Ad-Lib Pop", "Crowd Bounce") { c, v -> c.copy(okPumper = c.okPumper.copy(enabled = true, amount = v)) }
        FxType.FL_SOUNDGOODIZER -> listOf(
            FactoryFxPreset("Mode A — Punch", "Bright & loud") { it.copy(flSoundgoodizer = SoundgoodizerParams(true, 0, 0.58f)) },
            FactoryFxPreset("Mode B — Warm", "Deep sub warmth") { it.copy(flSoundgoodizer = SoundgoodizerParams(true, 1, 0.62f)) },
            FactoryFxPreset("Mode C — Air", "Crisp sparkle") { it.copy(flSoundgoodizer = SoundgoodizerParams(true, 2, 0.52f)) },
            FactoryFxPreset("Mode D — Glue", "Mid presence") { it.copy(flSoundgoodizer = SoundgoodizerParams(true, 3, 0.65f)) }
        )
        FxType.FL_GROSS_BEAT -> listOf(
            FactoryFxPreset("Sidechain 4/4", "Classic pump") { it.copy(flGrossBeat = GrossBeatParams(true, 0, 1, 0f, 0.72f)) },
            FactoryFxPreset("Trance Gate", "Rhythmic chop") { it.copy(flGrossBeat = GrossBeatParams(true, 0, 2, 0f, 0.85f)) },
            FactoryFxPreset("1/4 Stutter", "Beat repeat") { it.copy(flGrossBeat = GrossBeatParams(true, 1, 0, 0.85f, 0f)) }
        )
        FxType.FL_TRANSIENT -> listOf(
            FactoryFxPreset("Snap Attack", "Crisp drums") { it.copy(flTransient = TransientProcessorParams(true, 0.65f, -0.15f, 0.3f, 0.6f)) },
            FactoryFxPreset("Lush Sustain", "Fuller body") { it.copy(flTransient = TransientProcessorParams(true, -0.15f, 0.65f, 0.2f, 0.5f)) }
        )
        FxType.FL_EFFECTOR -> listOf(
            FactoryFxPreset("Filter Sweep", "Resonant XY") { it.copy(flEffector = EffectorParams(true, 4, 0.45f, 0.55f, 0.9f)) },
            FactoryFxPreset("Lo-Fi Crush", "Gritty retro") { it.copy(flEffector = EffectorParams(true, 1, 0.55f, 0.62f, 0.8f)) },
            FactoryFxPreset("Space Delay", "Echo throw") { it.copy(flEffector = EffectorParams(true, 5, 0.42f, 0.68f, 0.55f)) }
        )
        FxType.FL_BASS_BOOST -> listOf(
            FactoryFxPreset("Sub 60Hz", "Deep cinema") { it.copy(flBassBoost = BassBoostParams(true, 60f, 7.5f)) },
            FactoryFxPreset("Punch 95Hz", "Tight kick/bass") { it.copy(flBassBoost = BassBoostParams(true, 95f, 5.5f)) }
        )
        FxType.FL_SQUEEZE -> listOf(
            FactoryFxPreset("8-Bit Console", "Retro crunch") { it.copy(flSqueeze = SqueezeParams(true, 0.55f, 0.65f, 0.3f, 0.85f)) },
            FactoryFxPreset("Warm Grit", "Subtle texture") { it.copy(flSqueeze = SqueezeParams(true, 0.22f, 0.28f, 0.6f, 0.45f)) }
        )
        FxType.FL_FREQ_SPLITTER -> listOf(
            FactoryFxPreset("Smiley V-Curve", "Low + Air lift") { it.copy(flFreqSplitter = FreqSplitterParams(true, 220f, 3800f, 3.0f, -1.5f, 3.0f)) },
            FactoryFxPreset("Vocal Focus", "Clean mid forward") { it.copy(flFreqSplitter = FreqSplitterParams(true, 180f, 4200f, -2.5f, 2.5f, 1.5f)) }
        )
        FxType.FL_PANOMATIC -> listOf(
            FactoryFxPreset("Slow Auto-Pan", "Smooth L/R") { it.copy(flPanOMatic = PanOMaticParams(true, 0f, 1f, 0.65f, 0.8f, 0, 0)) },
            FactoryFxPreset("Pulse Trem", "Volume chop") { it.copy(flPanOMatic = PanOMaticParams(true, 0f, 1f, 0.75f, 4.0f, 2, 1)) }
        )
        else -> listOf(
            FactoryFxPreset("Studio Default", "Clean starting tone") { it },
            FactoryFxPreset("Warm Vocal", "Rich body & silky air") { it.copy(grandEq = it.grandEq.copy(enabled = true, lowDb = 1.5f, airDb = 2.0f)) },
            FactoryFxPreset("Bright Lead", "Crisp radio clarity") { it.copy(grandEq = it.grandEq.copy(enabled = true, highMidDb = 2.5f, airDb = 3.5f)) }
        )
    }

    private fun oneKnobPresets(a: String, b: String, c: String, setter: (TrackFxChain, Float) -> TrackFxChain) = listOf(
        FactoryFxPreset(a, "30% • Subtle") { setter(it, 0.30f) },
        FactoryFxPreset(b, "60% • Balanced") { setter(it, 0.60f) },
        FactoryFxPreset(c, "90% • Maximum") { setter(it, 0.90f) }
    )

    // --- Real JSON persistence for "My Presets" ---
    fun loadUserPresets(context: Context, fx: FxType): List<UserFxPreset> {
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_LIST_PREFIX + fx.name, null) ?: return emptyList()
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        UserFxPreset(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            fxKey = fx.name,
                            name = obj.optString("name", "My Preset"),
                            paramsJson = obj.optString("params", "{}")
                        )
                    )
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun saveUserPreset(context: Context, fx: FxType, name: String, chain: TrackFxChain): List<UserFxPreset> {
        val current = loadUserPresets(context, fx).toMutableList()
        val json = serializeParams(fx, chain)
        val trimmed = name.trim().ifBlank { "${fx.shortName} ${current.size + 1}" }
        current.add(0, UserFxPreset(UUID.randomUUID().toString(), fx.name, trimmed, json))
        persistUserPresets(context, fx, current)
        return current
    }

    fun deleteUserPreset(context: Context, fx: FxType, presetId: String): List<UserFxPreset> {
        val next = loadUserPresets(context, fx).filterNot { it.id == presetId }
        persistUserPresets(context, fx, next)
        return next
    }

    private fun persistUserPresets(context: Context, fx: FxType, list: List<UserFxPreset>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("params", p.paramsJson)
            })
        }
        prefs.edit().putString(KEY_LIST_PREFIX + fx.name, arr.toString()).apply()
    }

    fun applyUserPreset(fx: FxType, preset: UserFxPreset, chain: TrackFxChain): TrackFxChain {
        val j = try { JSONObject(preset.paramsJson) } catch (_: Throwable) { return chain }
        return deserializeParams(fx, j, chain)
    }

    private fun serializeParams(fx: FxType, c: TrackFxChain): String {
        val j = JSONObject()
        when (fx) {
            FxType.GRAND_TUNE -> with(c.grandTune) {
                j.put("root", rootNote); j.put("scale", scale.name); j.put("rt", retuneTimeMs); j.put("ra", retuneAmount)
                j.put("hum", humanize); j.put("fmt", formantCorr); j.put("vd", vibratoDepth); j.put("vr", vibratoRate); j.put("mix", mix)
            }
            FxType.VOCAL_TUNE_LITE -> with(c.vocalTuneLite) {
                j.put("root", rootNote); j.put("scale", scale.name); j.put("amt", amount)
            }
            FxType.GRAND_REVERB -> with(c.grandReverb) {
                j.put("size", size); j.put("decay", decay); j.put("pd", preDelayMs); j.put("damp", damping)
                j.put("shim", shimmer); j.put("mod", modulation); j.put("duck", ducking); j.put("w", width)
                j.put("lc", lowCutHz); j.put("hc", highCutHz); j.put("frz", freeze); j.put("mix", mix)
            }
            FxType.GRAND_DELAY -> with(c.grandDelay) {
                j.put("tl", timeLMs); j.put("tr", timeRMs); j.put("fb", feedback); j.put("pp", pingPong)
                j.put("md", modDepth); j.put("mr", modRateHz); j.put("drv", drive); j.put("diff", diffusion)
                j.put("duck", ducking); j.put("lc", lowCutHz); j.put("hc", highCutHz); j.put("mix", mix)
            }
            FxType.GRAND_COMPRESSOR -> with(c.grandCompressor) {
                j.put("th", thresholdDb); j.put("ra", ratio); j.put("at", attackMs); j.put("re", releaseMs)
                j.put("kn", kneeDb); j.put("mk", makeupDb); j.put("sc", scHpfAmt); j.put("wm", warmth); j.put("mix", mix)
            }
            FxType.GRAND_EQ -> with(c.grandEq) {
                j.put("lo", lowDb); j.put("lm", lowMidDb); j.put("md", midDb); j.put("hm", highMidDb)
                j.put("air", airDb); j.put("tilt", tiltDb); j.put("wm", warmth); j.put("sw", sideWidth)
            }
            FxType.GRAND_LIMITER -> with(c.grandLimiter) {
                j.put("th", thresholdDb); j.put("ce", ceilingDb); j.put("re", releaseMs); j.put("pu", punch)
            }
            FxType.GRAND_SATURATOR -> with(c.grandSaturator) {
                j.put("dr", drive); j.put("bi", bias); j.put("tg", tapeGlue); j.put("tn", tone); j.put("mix", mix)
            }
            FxType.GRAND_CHORUS -> with(c.grandChorus) {
                j.put("rt", rateHz); j.put("dp", depth); j.put("sp", spread); j.put("mix", mix)
            }
            FxType.GRAND_DE_ESSER -> with(c.grandDeEsser) {
                j.put("fq", freqHz); j.put("th", thresholdDb); j.put("am", amount); j.put("sm", smooth)
            }
            FxType.GRAND_GATE -> with(c.grandGate) {
                j.put("th", thresholdDb); j.put("hy", hysteresisDb); j.put("rg", rangeDb)
                j.put("at", attackMs); j.put("hl", holdMs); j.put("re", releaseMs)
            }
            FxType.GRAND_DENOISER -> with(c.grandDenoiser) {
                j.put("th", thresholdDb); j.put("rd", reduction); j.put("hg", hissGuard)
            }
            FxType.GRAND_HARMONIZER -> with(c.grandHarmonizer) {
                j.put("v1", voice1Semi); j.put("v2", voice2Semi); j.put("v3", voice3Semi); j.put("v4", voice4Semi)
                j.put("fm", formantShift); j.put("sp", spread); j.put("mix", mix)
            }
            FxType.GRAND_REEVERB, FxType.REEVERB_2 -> with(c.reeverb2) {
                j.put("pd", preDelayMs); j.put("hc", highCutHz); j.put("lc", lowCutHz); j.put("sz", size)
                j.put("dc", decay); j.put("dp", damping); j.put("df", diffusion); j.put("sp", separation)
                j.put("dr", dry); j.put("er", er); j.put("wt", wet)
            }
            FxType.STEREO_REVERB -> with(c.stereoReverb) {
                j.put("rs", roomSize); j.put("dp", damping); j.put("pd", preDelayMs); j.put("w", width); j.put("mix", mix)
            }
            FxType.PING_PONG_DELAY -> with(c.pingPongDelay) {
                j.put("tm", timeMs); j.put("fb", feedback); j.put("tn", tone); j.put("mix", mix)
            }
            FxType.H_DELAY -> with(c.hDelay) {
                j.put("tm", timeMs); j.put("fb", feedback); j.put("an", analog); j.put("lc", lowCutHz)
                j.put("hc", highCutHz); j.put("mr", modRate); j.put("md", modDepth); j.put("pp", pingPong); j.put("mix", mix)
            }
            FxType.COMPRESSOR -> with(c.compressor) {
                j.put("th", thresholdDb); j.put("ra", ratio); j.put("at", attackMs); j.put("re", releaseMs); j.put("mk", makeupDb)
            }
            FxType.MULTIBAND_COMP -> with(c.multibandComp) {
                j.put("lt", lowThreshDb); j.put("mt", midThreshDb); j.put("ht", highThreshDb)
                j.put("lr", lowRatio); j.put("mr", midRatio); j.put("hr", highRatio)
                j.put("lg", lowGainDb); j.put("mg", midGainDb); j.put("hg", highGainDb)
            }
            FxType.EQ_3BAND -> with(c.eq3Band) {
                j.put("lo", lowGainDb); j.put("md", midGainDb); j.put("mf", midFreqHz); j.put("hi", highGainDb)
            }
            FxType.VINTAGE_LOFI -> with(c.vintage) {
                j.put("wm", warmth); j.put("wf", wowFlutter); j.put("dr", drive); j.put("hs", hiss); j.put("mix", mix)
            }
            FxType.STEALTH_DELAY -> with(c.stealthDelay) {
                j.put("mo", mode); j.put("tm", timeMs); j.put("fb", feedback); j.put("w", width)
                j.put("lc", lowCutHz); j.put("hc", highCutHz); j.put("ov", overdrive); j.put("dk", ducking); j.put("mix", mix)
            }
            FxType.CHORUS -> with(c.chorus) { j.put("rt", rateHz); j.put("dp", depth); j.put("mix", mix) }
            FxType.CHORUS_ENSEMBLE -> with(c.chorusEnsemble) {
                j.put("rt", rateHz); j.put("dp", depth); j.put("vc", voices); j.put("w", width); j.put("mix", mix)
            }
            FxType.FLANGER -> with(c.flanger) { j.put("rt", rateHz); j.put("dp", depth); j.put("fb", feedback); j.put("mix", mix) }
            FxType.TREMOLO -> with(c.tremolo) { j.put("rt", rateHz); j.put("dp", depth); j.put("sp", stereoPhase) }
            FxType.LOVE_PHILTER -> with(c.lovePhilter) {
                j.put("mo", mode); j.put("co", cutoff); j.put("re", resonance); j.put("lf", lfoRateHz); j.put("dr", drive); j.put("mix", mix)
            }
            FxType.LIMITER -> with(c.limiter) { j.put("th", thresholdDb); j.put("ce", ceilingDb); j.put("re", releaseMs) }
            FxType.DE_REVERB -> with(c.deReverb) { j.put("am", amount); j.put("se", sensitivity); j.put("tc", tailClamp) }
            FxType.VOCAL_HARMONIZER -> with(c.harmonizer) { j.put("i1", interval1); j.put("i2", interval2); j.put("sp", spread); j.put("mix", mix) }
            FxType.VOCAL_HARMONIZER_2 -> with(c.vocalHarmonizer2) { j.put("sp", spread); j.put("dr", dryDb); j.put("wt", wetDb) }
            FxType.ONE_KNOB_DRIVER -> j.put("am", c.okDriver.amount)
            FxType.ONE_KNOB_FILTER -> j.put("am", c.okFilter.amount)
            FxType.ONE_KNOB_LOUDER -> j.put("am", c.okLouder.amount)
            FxType.ONE_KNOB_BRIGHTER -> j.put("am", c.okBrighter.amount)
            FxType.ONE_KNOB_WIDER -> j.put("am", c.okWider.amount)
            FxType.ONE_KNOB_SMOOTHER -> j.put("am", c.okSmoother.amount)
            FxType.ONE_KNOB_PUMPER -> j.put("am", c.okPumper.amount)
            FxType.FL_SOUNDGOODIZER -> with(c.flSoundgoodizer) { j.put("md", mode); j.put("am", amount) }
            FxType.FL_GROSS_BEAT -> with(c.flGrossBeat) { j.put("ts", timeSlot); j.put("vs", volSlot); j.put("tm", timeMix); j.put("vm", volMix) }
            FxType.FL_TRANSIENT -> with(c.flTransient) { j.put("at", attack); j.put("rl", release); j.put("dr", drive); j.put("sh", shape) }
            FxType.FL_EFFECTOR -> with(c.flEffector) { j.put("md", mode); j.put("x", x); j.put("y", y); j.put("mx", mix) }
            FxType.FL_BASS_BOOST -> with(c.flBassBoost) { j.put("fq", freqHz); j.put("am", amountDb) }
            FxType.FL_SQUEEZE -> with(c.flSqueeze) { j.put("sq", squarize); j.put("bc", bitcrush); j.put("pr", preserve); j.put("mx", mix) }
            FxType.FL_FREQ_SPLITTER -> with(c.flFreqSplitter) { j.put("lh", lowHz); j.put("hh", highHz); j.put("ld", lowDb); j.put("md", midDb); j.put("hd", highDb) }
            FxType.FL_PANOMATIC -> with(c.flPanOMatic) { j.put("pn", pan); j.put("vl", vol); j.put("la", lfoAmt); j.put("sp", speedHz); j.put("sh", shape); j.put("tg", target) }
            else -> j.put("saved", true)
        }
        return j.toString()
    }

    private fun JSONObject.f(k: String, d: Float): Float = optDouble(k, d.toDouble()).toFloat()

    private fun deserializeParams(fx: FxType, j: JSONObject, c: TrackFxChain): TrackFxChain = when (fx) {
        FxType.GRAND_TUNE -> c.copy(grandTune = c.grandTune.copy(
            enabled = true,
            rootNote = j.optInt("root", c.grandTune.rootNote),
            scale = runCatching { MusicalScale.valueOf(j.optString("scale")) }.getOrDefault(c.grandTune.scale),
            retuneTimeMs = j.f("rt", c.grandTune.retuneTimeMs),
            retuneAmount = j.f("ra", c.grandTune.retuneAmount),
            humanize = j.f("hum", c.grandTune.humanize),
            formantCorr = j.f("fmt", c.grandTune.formantCorr),
            vibratoDepth = j.f("vd", c.grandTune.vibratoDepth),
            vibratoRate = j.f("vr", c.grandTune.vibratoRate),
            mix = j.f("mix", c.grandTune.mix)
        ))
        FxType.VOCAL_TUNE_LITE -> c.copy(vocalTuneLite = c.vocalTuneLite.copy(
            enabled = true,
            rootNote = j.optInt("root", c.vocalTuneLite.rootNote),
            scale = runCatching { MusicalScale.valueOf(j.optString("scale")) }.getOrDefault(c.vocalTuneLite.scale),
            amount = j.f("amt", c.vocalTuneLite.amount)
        ))
        FxType.GRAND_REVERB -> c.copy(grandReverb = c.grandReverb.copy(
            enabled = true,
            size = j.f("size", c.grandReverb.size), decay = j.f("decay", c.grandReverb.decay),
            preDelayMs = j.f("pd", c.grandReverb.preDelayMs), damping = j.f("damp", c.grandReverb.damping),
            shimmer = j.f("shim", c.grandReverb.shimmer), modulation = j.f("mod", c.grandReverb.modulation),
            ducking = j.f("duck", c.grandReverb.ducking), width = j.f("w", c.grandReverb.width),
            lowCutHz = j.f("lc", c.grandReverb.lowCutHz), highCutHz = j.f("hc", c.grandReverb.highCutHz),
            freeze = j.optBoolean("frz", c.grandReverb.freeze), mix = j.f("mix", c.grandReverb.mix)
        ))
        FxType.GRAND_DELAY -> c.copy(grandDelay = c.grandDelay.copy(
            enabled = true,
            timeLMs = j.f("tl", c.grandDelay.timeLMs), timeRMs = j.f("tr", c.grandDelay.timeRMs),
            feedback = j.f("fb", c.grandDelay.feedback), pingPong = j.optBoolean("pp", c.grandDelay.pingPong),
            modDepth = j.f("md", c.grandDelay.modDepth), modRateHz = j.f("mr", c.grandDelay.modRateHz),
            drive = j.f("drv", c.grandDelay.drive), diffusion = j.f("diff", c.grandDelay.diffusion),
            ducking = j.f("duck", c.grandDelay.ducking), lowCutHz = j.f("lc", c.grandDelay.lowCutHz),
            highCutHz = j.f("hc", c.grandDelay.highCutHz), mix = j.f("mix", c.grandDelay.mix)
        ))
        FxType.GRAND_COMPRESSOR -> c.copy(grandCompressor = c.grandCompressor.copy(
            enabled = true,
            thresholdDb = j.f("th", c.grandCompressor.thresholdDb), ratio = j.f("ra", c.grandCompressor.ratio),
            attackMs = j.f("at", c.grandCompressor.attackMs), releaseMs = j.f("re", c.grandCompressor.releaseMs),
            kneeDb = j.f("kn", c.grandCompressor.kneeDb), makeupDb = j.f("mk", c.grandCompressor.makeupDb),
            scHpfAmt = j.f("sc", c.grandCompressor.scHpfAmt), warmth = j.f("wm", c.grandCompressor.warmth),
            mix = j.f("mix", c.grandCompressor.mix)
        ))
        FxType.GRAND_EQ -> c.copy(grandEq = c.grandEq.copy(
            enabled = true,
            lowDb = j.f("lo", c.grandEq.lowDb), lowMidDb = j.f("lm", c.grandEq.lowMidDb),
            midDb = j.f("md", c.grandEq.midDb), highMidDb = j.f("hm", c.grandEq.highMidDb),
            airDb = j.f("air", c.grandEq.airDb), tiltDb = j.f("tilt", c.grandEq.tiltDb),
            warmth = j.f("wm", c.grandEq.warmth), sideWidth = j.f("sw", c.grandEq.sideWidth)
        ))
        FxType.GRAND_LIMITER -> c.copy(grandLimiter = c.grandLimiter.copy(
            enabled = true, thresholdDb = j.f("th", c.grandLimiter.thresholdDb),
            ceilingDb = j.f("ce", c.grandLimiter.ceilingDb), releaseMs = j.f("re", c.grandLimiter.releaseMs),
            punch = j.f("pu", c.grandLimiter.punch)
        ))
        FxType.GRAND_SATURATOR -> c.copy(grandSaturator = c.grandSaturator.copy(
            enabled = true, drive = j.f("dr", c.grandSaturator.drive), bias = j.f("bi", c.grandSaturator.bias),
            tapeGlue = j.f("tg", c.grandSaturator.tapeGlue), tone = j.f("tn", c.grandSaturator.tone), mix = j.f("mix", c.grandSaturator.mix)
        ))
        FxType.GRAND_CHORUS -> c.copy(grandChorus = c.grandChorus.copy(
            enabled = true, rateHz = j.f("rt", c.grandChorus.rateHz), depth = j.f("dp", c.grandChorus.depth),
            spread = j.f("sp", c.grandChorus.spread), mix = j.f("mix", c.grandChorus.mix)
        ))
        FxType.GRAND_DE_ESSER -> c.copy(grandDeEsser = c.grandDeEsser.copy(
            enabled = true, freqHz = j.f("fq", c.grandDeEsser.freqHz), thresholdDb = j.f("th", c.grandDeEsser.thresholdDb),
            amount = j.f("am", c.grandDeEsser.amount), smooth = j.f("sm", c.grandDeEsser.smooth)
        ))
        FxType.GRAND_GATE -> c.copy(grandGate = c.grandGate.copy(
            enabled = true, thresholdDb = j.f("th", c.grandGate.thresholdDb), hysteresisDb = j.f("hy", c.grandGate.hysteresisDb),
            rangeDb = j.f("rg", c.grandGate.rangeDb), attackMs = j.f("at", c.grandGate.attackMs),
            holdMs = j.f("hl", c.grandGate.holdMs), releaseMs = j.f("re", c.grandGate.releaseMs)
        ))
        FxType.GRAND_DENOISER -> c.copy(grandDenoiser = c.grandDenoiser.copy(
            enabled = true, thresholdDb = j.f("th", c.grandDenoiser.thresholdDb),
            reduction = j.f("rd", c.grandDenoiser.reduction), hissGuard = j.f("hg", c.grandDenoiser.hissGuard)
        ))
        FxType.GRAND_HARMONIZER -> c.copy(grandHarmonizer = c.grandHarmonizer.copy(
            enabled = true, voice1Semi = j.optInt("v1", 4), voice2Semi = j.optInt("v2", 7),
            voice3Semi = j.optInt("v3", -12), voice4Semi = j.optInt("v4", 12),
            formantShift = j.f("fm", c.grandHarmonizer.formantShift), spread = j.f("sp", c.grandHarmonizer.spread), mix = j.f("mix", c.grandHarmonizer.mix)
        ))
        FxType.GRAND_REEVERB, FxType.REEVERB_2 -> c.copy(reeverb2 = c.reeverb2.copy(
            enabled = true, preDelayMs = j.f("pd", c.reeverb2.preDelayMs), highCutHz = j.f("hc", c.reeverb2.highCutHz),
            lowCutHz = j.f("lc", c.reeverb2.lowCutHz), size = j.f("sz", c.reeverb2.size), decay = j.f("dc", c.reeverb2.decay),
            damping = j.f("dp", c.reeverb2.damping), diffusion = j.f("df", c.reeverb2.diffusion),
            separation = j.f("sp", c.reeverb2.separation), dry = j.f("dr", c.reeverb2.dry), er = j.f("er", c.reeverb2.er), wet = j.f("wt", c.reeverb2.wet)
        ))
        FxType.STEREO_REVERB -> c.copy(stereoReverb = c.stereoReverb.copy(
            enabled = true, roomSize = j.f("rs", c.stereoReverb.roomSize), damping = j.f("dp", c.stereoReverb.damping),
            preDelayMs = j.f("pd", c.stereoReverb.preDelayMs), width = j.f("w", c.stereoReverb.width), mix = j.f("mix", c.stereoReverb.mix)
        ))
        FxType.PING_PONG_DELAY -> c.copy(pingPongDelay = c.pingPongDelay.copy(
            enabled = true, timeMs = j.f("tm", c.pingPongDelay.timeMs), feedback = j.f("fb", c.pingPongDelay.feedback),
            tone = j.f("tn", c.pingPongDelay.tone), mix = j.f("mix", c.pingPongDelay.mix)
        ))
        FxType.H_DELAY -> c.copy(hDelay = c.hDelay.copy(
            enabled = true, timeMs = j.f("tm", c.hDelay.timeMs), feedback = j.f("fb", c.hDelay.feedback),
            analog = j.f("an", c.hDelay.analog), lowCutHz = j.f("lc", c.hDelay.lowCutHz), highCutHz = j.f("hc", c.hDelay.highCutHz),
            modRate = j.f("mr", c.hDelay.modRate), modDepth = j.f("md", c.hDelay.modDepth),
            pingPong = j.optBoolean("pp", c.hDelay.pingPong), mix = j.f("mix", c.hDelay.mix)
        ))
        FxType.COMPRESSOR -> c.copy(compressor = c.compressor.copy(
            enabled = true, thresholdDb = j.f("th", c.compressor.thresholdDb), ratio = j.f("ra", c.compressor.ratio),
            attackMs = j.f("at", c.compressor.attackMs), releaseMs = j.f("re", c.compressor.releaseMs), makeupDb = j.f("mk", c.compressor.makeupDb)
        ))
        FxType.MULTIBAND_COMP -> c.copy(multibandComp = c.multibandComp.copy(
            enabled = true, lowThreshDb = j.f("lt", c.multibandComp.lowThreshDb), midThreshDb = j.f("mt", c.multibandComp.midThreshDb),
            highThreshDb = j.f("ht", c.multibandComp.highThreshDb), lowRatio = j.f("lr", c.multibandComp.lowRatio),
            midRatio = j.f("mr", c.multibandComp.midRatio), highRatio = j.f("hr", c.multibandComp.highRatio),
            lowGainDb = j.f("lg", c.multibandComp.lowGainDb), midGainDb = j.f("mg", c.multibandComp.midGainDb), highGainDb = j.f("hg", c.multibandComp.highGainDb)
        ))
        FxType.EQ_3BAND -> c.copy(eq3Band = c.eq3Band.copy(
            enabled = true, lowGainDb = j.f("lo", c.eq3Band.lowGainDb), midGainDb = j.f("md", c.eq3Band.midGainDb),
            midFreqHz = j.f("mf", c.eq3Band.midFreqHz), highGainDb = j.f("hi", c.eq3Band.highGainDb)
        ))
        FxType.VINTAGE_LOFI -> c.copy(vintage = c.vintage.copy(
            enabled = true, warmth = j.f("wm", c.vintage.warmth), wowFlutter = j.f("wf", c.vintage.wowFlutter),
            drive = j.f("dr", c.vintage.drive), hiss = j.f("hs", c.vintage.hiss), mix = j.f("mix", c.vintage.mix)
        ))
        FxType.STEALTH_DELAY -> c.copy(stealthDelay = c.stealthDelay.copy(
            enabled = true, mode = j.optInt("mo", c.stealthDelay.mode), timeMs = j.f("tm", c.stealthDelay.timeMs),
            feedback = j.f("fb", c.stealthDelay.feedback), width = j.f("w", c.stealthDelay.width),
            lowCutHz = j.f("lc", c.stealthDelay.lowCutHz), highCutHz = j.f("hc", c.stealthDelay.highCutHz),
            overdrive = j.f("ov", c.stealthDelay.overdrive), ducking = j.f("dk", c.stealthDelay.ducking), mix = j.f("mix", c.stealthDelay.mix)
        ))
        FxType.CHORUS -> c.copy(chorus = c.chorus.copy(enabled = true, rateHz = j.f("rt", c.chorus.rateHz), depth = j.f("dp", c.chorus.depth), mix = j.f("mix", c.chorus.mix)))
        FxType.CHORUS_ENSEMBLE -> c.copy(chorusEnsemble = c.chorusEnsemble.copy(
            enabled = true, rateHz = j.f("rt", c.chorusEnsemble.rateHz), depth = j.f("dp", c.chorusEnsemble.depth),
            voices = j.f("vc", c.chorusEnsemble.voices), width = j.f("w", c.chorusEnsemble.width), mix = j.f("mix", c.chorusEnsemble.mix)
        ))
        FxType.FLANGER -> c.copy(flanger = c.flanger.copy(enabled = true, rateHz = j.f("rt", c.flanger.rateHz), depth = j.f("dp", c.flanger.depth), feedback = j.f("fb", c.flanger.feedback), mix = j.f("mix", c.flanger.mix)))
        FxType.TREMOLO -> c.copy(tremolo = c.tremolo.copy(enabled = true, rateHz = j.f("rt", c.tremolo.rateHz), depth = j.f("dp", c.tremolo.depth), stereoPhase = j.f("sp", c.tremolo.stereoPhase)))
        FxType.LOVE_PHILTER -> c.copy(lovePhilter = c.lovePhilter.copy(
            enabled = true, mode = j.optInt("mo", 0), cutoff = j.f("co", c.lovePhilter.cutoff),
            resonance = j.f("re", c.lovePhilter.resonance), lfoRateHz = j.f("lf", c.lovePhilter.lfoRateHz),
            drive = j.f("dr", c.lovePhilter.drive), mix = j.f("mix", c.lovePhilter.mix)
        ))
        FxType.LIMITER -> c.copy(limiter = c.limiter.copy(enabled = true, thresholdDb = j.f("th", c.limiter.thresholdDb), ceilingDb = j.f("ce", c.limiter.ceilingDb), releaseMs = j.f("re", c.limiter.releaseMs)))
        FxType.DE_REVERB -> c.copy(deReverb = c.deReverb.copy(enabled = true, amount = j.f("am", c.deReverb.amount), sensitivity = j.f("se", c.deReverb.sensitivity), tailClamp = j.f("tc", c.deReverb.tailClamp)))
        FxType.VOCAL_HARMONIZER -> c.copy(harmonizer = c.harmonizer.copy(enabled = true, interval1 = j.f("i1", 4f), interval2 = j.f("i2", 7f), spread = j.f("sp", 0.7f), mix = j.f("mix", 0.35f)))
        FxType.VOCAL_HARMONIZER_2 -> c.copy(vocalHarmonizer2 = c.vocalHarmonizer2.copy(enabled = true, spread = j.f("sp", 0.65f), dryDb = j.f("dr", 0f), wetDb = j.f("wt", 0f)))
        FxType.ONE_KNOB_DRIVER -> c.copy(okDriver = c.okDriver.copy(enabled = true, amount = j.f("am", 0.5f)))
        FxType.ONE_KNOB_FILTER -> c.copy(okFilter = c.okFilter.copy(enabled = true, amount = j.f("am", 0.5f)))
        FxType.ONE_KNOB_LOUDER -> c.copy(okLouder = c.okLouder.copy(enabled = true, amount = j.f("am", 0.5f)))
        FxType.ONE_KNOB_BRIGHTER -> c.copy(okBrighter = c.okBrighter.copy(enabled = true, amount = j.f("am", 0.5f)))
        FxType.ONE_KNOB_WIDER -> c.copy(okWider = c.okWider.copy(enabled = true, amount = j.f("am", 0.5f)))
        FxType.ONE_KNOB_SMOOTHER -> c.copy(okSmoother = c.okSmoother.copy(enabled = true, amount = j.f("am", 0.5f)))
        FxType.ONE_KNOB_PUMPER -> c.copy(okPumper = c.okPumper.copy(enabled = true, amount = j.f("am", 0.5f)))
        FxType.FL_SOUNDGOODIZER -> c.copy(flSoundgoodizer = SoundgoodizerParams(true, j.optInt("md", 0), j.f("am", 0.55f)))
        FxType.FL_GROSS_BEAT -> c.copy(flGrossBeat = GrossBeatParams(true, j.optInt("ts", 0), j.optInt("vs", 1), j.f("tm", 0f), j.f("vm", 0.65f)))
        FxType.FL_TRANSIENT -> c.copy(flTransient = TransientProcessorParams(true, j.f("at", 0.35f), j.f("rl", 0f), j.f("dr", 0.25f), j.f("sh", 0.5f)))
        FxType.FL_EFFECTOR -> c.copy(flEffector = EffectorParams(true, j.optInt("md", 4), j.f("x", 0.62f), j.f("y", 0.38f), j.f("mx", 0.85f)))
        FxType.FL_BASS_BOOST -> c.copy(flBassBoost = BassBoostParams(true, j.f("fq", 85f), j.f("am", 6f)))
        FxType.FL_SQUEEZE -> c.copy(flSqueeze = SqueezeParams(true, j.f("sq", 0.35f), j.f("bc", 0.25f), j.f("pr", 0.45f), j.f("mx", 0.7f)))
        FxType.FL_FREQ_SPLITTER -> c.copy(flFreqSplitter = FreqSplitterParams(true, j.f("lh", 240f), j.f("hh", 3600f), j.f("ld", 1.5f), j.f("md", 0f), j.f("hd", 1.5f)))
        FxType.FL_PANOMATIC -> c.copy(flPanOMatic = PanOMaticParams(true, j.f("pn", 0f), j.f("vl", 1f), j.f("la", 0.55f), j.f("sp", 1.8f), j.optInt("sh", 0), j.optInt("tg", 0)))
        else -> c
    }
}
