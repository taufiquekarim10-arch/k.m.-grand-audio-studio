package com.example.audio

import androidx.compose.ui.graphics.Color
import java.util.UUID

enum class StudioTab(val label: String) {
    ARRANGE("Arrange"),
    MIXER("Mixer"),
    FX("FX"),
    MASTER("Master")
}

enum class RoutingBus(val label: String) {
    MST("Mst"),
    VOC("Voc"),
    BEAT("Beat")
}

enum class FxCategory(val label: String) {
    ALL("All (23)"),
    VOCAL("Vocal"),
    EQ_DYN("EQ & Dyn"),
    MOD_SPACE("Mod & Space"),
    CREATIVE("Creative")
}

enum class FxType(
    val title: String,
    val shortName: String,
    val category: FxCategory,
    val accentHex: Long
) {
    // Vocal & Tune (6)
    GRAND_TUNE("GRAND TUNE", "Tune", FxCategory.VOCAL, 0xFF00E5FF),
    VOCAL_HARMONIZER("Vocal Harmonizer", "Harm", FxCategory.VOCAL, 0xFF26C6DA),
    TUNE_EQ("Tune EQ", "TunEQ", FxCategory.VOCAL, 0xFF4DD0E1),
    VOCAL_ENHANCER("Vocal Enhancer", "Enhnc", FxCategory.VOCAL, 0xFF80DEEA),
    DE_ESSER("De-Esser", "DeEss", FxCategory.VOCAL, 0xFFFFB74D),
    VOCAL_LEVELER("Vocal Leveler", "Lvlr", FxCategory.VOCAL, 0xFF4DB6AC),

    // EQ & Dynamics (9)
    PEQ_2("PEQ-2 (7-Band EQ)", "PEQ-2", FxCategory.EQ_DYN, 0xFF7C4DFF),
    EQ_4BAND("4-Band EQ", "EQ4", FxCategory.EQ_DYN, 0xFF40C4FF),
    DYNAMIC_EQ("Dynamic EQ", "DynEQ", FxCategory.EQ_DYN, 0xFF448AFF),
    COMPRESSOR("Compressor", "Comp", FxCategory.EQ_DYN, 0xFFFFAB00),
    MULTIBAND_COMP("Multiband Comp", "MB-C", FxCategory.EQ_DYN, 0xFFFF9100),
    ONE_KNOB_PUNCHY("One-Knob Punchy", "Punch", FxCategory.EQ_DYN, 0xFFFF6D00),
    LIMITER("Track Limiter", "Limit", FxCategory.EQ_DYN, 0xFFFF5252),
    DENOISER("Denoiser", "DeNse", FxCategory.EQ_DYN, 0xFF69F0AE),
    DE_REVERB("De-Reverb", "DeRev", FxCategory.EQ_DYN, 0xFF00E676),

    // Mod & Space (5)
    CHORUS("Chorus", "Chrs", FxCategory.MOD_SPACE, 0xFFEA80FC),
    CHORUS_ENSEMBLE("Chorus Ensemble", "Ensmb", FxCategory.MOD_SPACE, 0xFFE040FB),
    FLANGER("Flanger", "Flng", FxCategory.MOD_SPACE, 0xFFD500F9),
    PHASER("Phaser", "Phsr", FxCategory.MOD_SPACE, 0xFFB388FF),
    STEREO_REVERB("Stereo Reverb", "Revrb", FxCategory.MOD_SPACE, 0xFF18FFFF),

    // Creative / Lo-Fi (3)
    SATURATOR("Saturator", "Sat", FxCategory.CREATIVE, 0xFFFF7043),
    TELEPHONE("Telephone FX", "Phone", FxCategory.CREATIVE, 0xFFFFD54F),
    UNDERWATER("Underwater FX", "Water", FxCategory.CREATIVE, 0xFF00B0FF);

    val accentColor: Color get() = Color(accentHex)
}

val NOTE_NAMES = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

enum class MusicalScale(val label: String, val intervals: Set<Int>) {
    CHROMATIC("Chromatic", (0..11).toSet()),
    MAJOR("Major", setOf(0, 2, 4, 5, 7, 9, 11)),
    MINOR("Minor", setOf(0, 2, 3, 5, 7, 8, 10)),
    PENT_MAJOR("Pent Maj", setOf(0, 2, 4, 7, 9)),
    PENT_MINOR("Pent Min", setOf(0, 3, 5, 7, 10)),
    DORIAN("Dorian", setOf(0, 2, 3, 5, 7, 9, 10))
}

data class EqBand(
    val freqHz: Float,
    val gainDb: Float = 0f,
    val q: Float = 1.4f,
    val type: FilterType = FilterType.PEAK
)

enum class FilterType { LOW_SHELF, HIGH_SHELF, PEAK, LOW_PASS, HIGH_PASS, BAND_PASS }

data class GrandTuneParams(
    val enabled: Boolean = false,
    val autoDetect: Boolean = true,
    val rootNote: Int = 0, // 0=C .. 11=B
    val scale: MusicalScale = MusicalScale.MINOR,
    val retuneSpeed: Float = 0.72f, // 0=slow natural, 1=hard snap
    val humanize: Float = 0.25f,
    val formantShift: Float = 0.0f, // -1..1
    val enabledNotes: Set<Int> = setOf(0, 2, 3, 5, 7, 8, 10), // Manual scale mask
    val mix: Float = 1.0f
)

data class HarmonizerParams(
    val enabled: Boolean = false,
    val interval1: Float = 4f, // semitones (+4 maj 3rd)
    val interval2: Float = 7f, // semitones (+7 fifth)
    val spread: Float = 0.65f,
    val mix: Float = 0.35f
)

data class TuneEqParams(
    val enabled: Boolean = false,
    val lowCutHz: Float = 90f,
    val warmthDb: Float = 1.5f,
    val presenceDb: Float = 2.5f,
    val airDb: Float = 2.0f
)

data class VocalEnhancerParams(
    val enabled: Boolean = false,
    val body: Float = 0.4f,
    val clarity: Float = 0.55f,
    val air: Float = 0.5f,
    val mix: Float = 0.75f
)

data class DeEsserParams(
    val enabled: Boolean = false,
    val freqHz: Float = 6500f,
    val thresholdDb: Float = -22f,
    val reduction: Float = 0.55f
)

data class VocalLevelerParams(
    val enabled: Boolean = false,
    val targetDb: Float = -14f,
    val speed: Float = 0.45f,
    val rangeDb: Float = 12f
)

data class Peq2Params(
    val enabled: Boolean = false,
    val bands: List<EqBand> = listOf(
        EqBand(60f, 0f, 0.8f, FilterType.LOW_SHELF),
        EqBand(150f, 0f, 1.4f, FilterType.PEAK),
        EqBand(400f, 0f, 1.5f, FilterType.PEAK),
        EqBand(1000f, 0f, 1.4f, FilterType.PEAK),
        EqBand(2800f, 0f, 1.6f, FilterType.PEAK),
        EqBand(6500f, 0f, 1.5f, FilterType.PEAK),
        EqBand(12000f, 0f, 0.8f, FilterType.HIGH_SHELF)
    )
)

data class FourBandEqParams(
    val enabled: Boolean = false,
    val lowGainDb: Float = 0f,
    val lowMidGainDb: Float = 0f,
    val highMidGainDb: Float = 0f,
    val highGainDb: Float = 0f,
    val lowFreqHz: Float = 120f,
    val midFreqHz: Float = 1000f,
    val highFreqHz: Float = 7500f
)

data class DynamicEqParams(
    val enabled: Boolean = false,
    val lowGainDb: Float = 0f,
    val midFreqHz: Float = 2400f,
    val midThreshDb: Float = -18f,
    val midRangeDb: Float = -6f,
    val highGainDb: Float = 1.5f
)

data class CompressorParams(
    val enabled: Boolean = false,
    val thresholdDb: Float = -18f,
    val ratio: Float = 4.0f,
    val attackMs: Float = 12f,
    val releaseMs: Float = 120f,
    val kneeDb: Float = 6f,
    val makeupDb: Float = 2.0f
)

data class MultibandCompParams(
    val enabled: Boolean = false,
    val lowThreshDb: Float = -18f,
    val midThreshDb: Float = -20f,
    val highThreshDb: Float = -22f,
    val lowRatio: Float = 3.5f,
    val midRatio: Float = 3.0f,
    val highRatio: Float = 4.0f,
    val lowGainDb: Float = 1.0f,
    val midGainDb: Float = 0.0f,
    val highGainDb: Float = 1.5f
)

data class OneKnobPunchyParams(
    val enabled: Boolean = false,
    val punch: Float = 0.45f
)

data class LimiterParams(
    val enabled: Boolean = false,
    val thresholdDb: Float = -3.0f,
    val ceilingDb: Float = -0.5f,
    val releaseMs: Float = 80f
)

data class DenoiserParams(
    val enabled: Boolean = false,
    val thresholdDb: Float = -46f,
    val reduction: Float = 0.65f,
    val smooth: Float = 0.5f
)

data class DeReverbParams(
    val enabled: Boolean = false,
    val amount: Float = 0.5f,
    val sensitivity: Float = 0.55f,
    val tailClamp: Float = 0.6f
)

data class ChorusParams(
    val enabled: Boolean = false,
    val rateHz: Float = 0.85f,
    val depth: Float = 0.45f,
    val mix: Float = 0.35f
)

data class ChorusEnsembleParams(
    val enabled: Boolean = false,
    val rateHz: Float = 0.55f,
    val depth: Float = 0.6f,
    val voices: Float = 0.7f,
    val width: Float = 0.8f,
    val mix: Float = 0.4f
)

data class FlangerParams(
    val enabled: Boolean = false,
    val rateHz: Float = 0.35f,
    val depth: Float = 0.6f,
    val feedback: Float = 0.5f,
    val mix: Float = 0.35f
)

data class PhaserParams(
    val enabled: Boolean = false,
    val rateHz: Float = 0.4f,
    val depth: Float = 0.65f,
    val feedback: Float = 0.45f,
    val mix: Float = 0.4f
)

data class StereoReverbParams(
    val enabled: Boolean = false,
    val roomSize: Float = 0.58f,
    val damping: Float = 0.45f,
    val preDelayMs: Float = 24f,
    val width: Float = 0.85f,
    val mix: Float = 0.28f
)

data class PingPongDelayParams(
    val enabled: Boolean = true,
    val timeMs: Float = 375f, // 1/8 note @ 120-ish
    val feedback: Float = 0.42f,
    val tone: Float = 0.6f,
    val mix: Float = 0.30f
)

data class SaturatorParams(
    val enabled: Boolean = false,
    val drive: Float = 0.4f,
    val tone: Float = 0.55f,
    val mix: Float = 0.45f
)

data class TelephoneParams(
    val enabled: Boolean = false,
    val lowCutHz: Float = 450f,
    val highCutHz: Float = 3100f,
    val grit: Float = 0.35f,
    val mix: Float = 1.0f
)

data class UnderwaterParams(
    val enabled: Boolean = false,
    val cutoffHz: Float = 520f,
    val resonance: Float = 0.45f,
    val wobble: Float = 0.3f,
    val mix: Float = 1.0f
)

data class TrackFxChain(
    val grandTune: GrandTuneParams = GrandTuneParams(),
    val harmonizer: HarmonizerParams = HarmonizerParams(),
    val tuneEq: TuneEqParams = TuneEqParams(),
    val vocalEnhancer: VocalEnhancerParams = VocalEnhancerParams(),
    val deEsser: DeEsserParams = DeEsserParams(),
    val vocalLeveler: VocalLevelerParams = VocalLevelerParams(),
    val peq2: Peq2Params = Peq2Params(),
    val eq4Band: FourBandEqParams = FourBandEqParams(),
    val dynamicEq: DynamicEqParams = DynamicEqParams(),
    val compressor: CompressorParams = CompressorParams(),
    val multibandComp: MultibandCompParams = MultibandCompParams(),
    val oneKnobPunchy: OneKnobPunchyParams = OneKnobPunchyParams(),
    val limiter: LimiterParams = LimiterParams(),
    val denoiser: DenoiserParams = DenoiserParams(),
    val deReverb: DeReverbParams = DeReverbParams(),
    val chorus: ChorusParams = ChorusParams(),
    val chorusEnsemble: ChorusEnsembleParams = ChorusEnsembleParams(),
    val flanger: FlangerParams = FlangerParams(),
    val phaser: PhaserParams = PhaserParams(),
    val stereoReverb: StereoReverbParams = StereoReverbParams(),
    val saturator: SaturatorParams = SaturatorParams(),
    val telephone: TelephoneParams = TelephoneParams(),
    val underwater: UnderwaterParams = UnderwaterParams()
) {
    fun isEnabled(type: FxType): Boolean = when (type) {
        FxType.GRAND_TUNE -> grandTune.enabled
        FxType.VOCAL_HARMONIZER -> harmonizer.enabled
        FxType.TUNE_EQ -> tuneEq.enabled
        FxType.VOCAL_ENHANCER -> vocalEnhancer.enabled
        FxType.DE_ESSER -> deEsser.enabled
        FxType.VOCAL_LEVELER -> vocalLeveler.enabled
        FxType.PEQ_2 -> peq2.enabled
        FxType.EQ_4BAND -> eq4Band.enabled
        FxType.DYNAMIC_EQ -> dynamicEq.enabled
        FxType.COMPRESSOR -> compressor.enabled
        FxType.MULTIBAND_COMP -> multibandComp.enabled
        FxType.ONE_KNOB_PUNCHY -> oneKnobPunchy.enabled
        FxType.LIMITER -> limiter.enabled
        FxType.DENOISER -> denoiser.enabled
        FxType.DE_REVERB -> deReverb.enabled
        FxType.CHORUS -> chorus.enabled
        FxType.CHORUS_ENSEMBLE -> chorusEnsemble.enabled
        FxType.FLANGER -> flanger.enabled
        FxType.PHASER -> phaser.enabled
        FxType.STEREO_REVERB -> stereoReverb.enabled
        FxType.SATURATOR -> saturator.enabled
        FxType.TELEPHONE -> telephone.enabled
        FxType.UNDERWATER -> underwater.enabled
    }

    fun activeCount(): Int = FxType.entries.count { isEnabled(it) }
}

data class MasterParams(
    val gain: Float = 0.85f,
    val eqLowDb: Float = 0.5f,
    val eqLowMidDb: Float = 0f,
    val eqHighMidDb: Float = 0.5f,
    val eqHighDb: Float = 1.0f,
    val limiterThresholdDb: Float = -2.5f,
    val limiterCeilingDb: Float = -0.3f,
    val limiterReleaseMs: Float = 90f,
    val stereoWidth: Float = 1.15f
)

data class AudioClip(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val startSec: Double,
    val offsetSec: Double = 0.0,
    val durationSec: Double,
    val samples: FloatArray, // Interleaved stereo L,R or mono mapped cleanly (stored mono for compact memory or stereo? mono @ 44100 is tiny & fast)
    val sampleRate: Int = 44100,
    val peaks: FloatArray, // Normalized 0..1 waveform preview bins
    val colorHex: Long
) {
    val endSec: Double get() = startSec + durationSec
}

data class StudioTrack(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val colorHex: Long,
    val volume: Float = 0.80f, // 0..1.2 (0.8 = ~0dB nominal)
    val pan: Float = 0f, // -1..1
    val sendReverb: Float = 0.12f,
    val sendDelay: Float = 0.08f,
    val muted: Boolean = false,
    val solo: Boolean = false,
    val armed: Boolean = false,
    val routing: RoutingBus = RoutingBus.MST,
    val clips: List<AudioClip> = emptyList(),
    val fx: TrackFxChain = TrackFxChain()
)

data class MeterSnapshot(
    val trackPeaks: Map<String, Float> = emptyMap(),
    val trackGrDb: Map<String, Float> = emptyMap(),
    val trackMbGr: Map<String, Triple<Float, Float, Float>> = emptyMap(),
    val masterPeakL: Float = 0f,
    val masterPeakR: Float = 0f,
    val masterRmsL: Float = 0f,
    val masterRmsR: Float = 0f,
    val masterGrDb: Float = 0f,
    val correlation: Float = 0f,
    val detectedPitchNote: Int = -1,
    val detectedPitchHz: Float = 0f,
    val inputPeak: Float = 0f
)

enum class FxRackPanel {
    INSERT_FX,
    SEND_REVERB,
    SEND_DELAY
}

data class StudioUiState(
    val activeTab: StudioTab = StudioTab.ARRANGE,
    val tracks: List<StudioTrack> = emptyList(),
    val selectedTrackId: String = "",
    val selectedClipId: String? = null,
    val selectedFx: FxType = FxType.GRAND_TUNE,
    val selectedFxCategory: FxCategory = FxCategory.ALL,
    val fxPanelMode: FxRackPanel = FxRackPanel.INSERT_FX,
    val sendReverb: StereoReverbParams = StereoReverbParams(enabled = true, roomSize = 0.65f, mix = 1.0f),
    val sendDelay: PingPongDelayParams = PingPongDelayParams(enabled = true, timeMs = 375f, feedback = 0.44f, mix = 1.0f),
    val master: MasterParams = MasterParams(),
    val bpm: Int = 116,
    val metronomeEnabled: Boolean = false,
    val isPlaying: Boolean = false,
    val isRecording: Boolean = false,
    val isMonitoring: Boolean = false,
    val playheadSec: Double = 0.0,
    val timelineZoomPxPerSec: Float = 56f,
    val meters: MeterSnapshot = MeterSnapshot(),
    val hasMicPermission: Boolean = false,
    val isExporting: Boolean = false,
    val statusMessage: String? = null
)

val PEQ2_BAND_COLORS = listOf(
    Color(0xFFFF5252), // 1 Sub / Low
    Color(0xFFFF9100), // 2 Bass
    Color(0xFFFFEA00), // 3 Low-Mid
    Color(0xFF69F0AE), // 4 Mid
    Color(0xFF00E5FF), // 5 High-Mid
    Color(0xFF448AFF), // 6 Presence
    Color(0xFFE040FB)  // 7 Air
)

val TRACK_PALETTE = listOf(
    0xFF00E5FFL,
    0xFFFFAB00L,
    0xFF7C4DFFL,
    0xFF39E58CL,
    0xFFFF5252L,
    0xFFFF6D00L,
    0xFF448AFFL,
    0xFFEA80FCL
)
