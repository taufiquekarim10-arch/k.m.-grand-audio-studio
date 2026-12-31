package com.example.audio

import androidx.compose.ui.graphics.Color
import java.util.UUID

enum class StudioTab(val label: String) {
    ARRANGE("Arrange"),
    MIXER("Mixer"),
    TUNE_PRO("Tune Pro"),
    FX("FX Grid"),
    MASTER("Master")
}

enum class TimelineTool(val label: String, val shortLabel: String) {
    PAN("Pan mode", "PAN"),
    SELECT("Selection mode", "SELECT"),
    MOVE_CLIPS("Move clips mode", "MOVE"),
    DRAW_ENVELOPES("Draw envelopes mode", "ENV"),
    FLEXTIME("Flextime", "FLEX")
}

enum class RoutingBus(val label: String) {
    MST("Master"),
    VOC("Voc Bus"),
    BEAT("Beat Bus")
}

enum class AudioSourceMode(val label: String, val subtitle: String) {
    MIC("Standard Mic", "Cleanest on Android 13 phones (Recommended)"),
    VOICE_REC("Clean Voice", "Bypass echo/noise coloring"),
    UNPROCESSED("Raw Studio", "For USB audio interfaces & supported phones")
}

enum class MasterProfile(val label: String, val subtitle: String) {
    UNIVERSAL("Universal", "Balanced punch & clarity"),
    FIRE("Fire", "Deep bass & loud modern shine"),
    CLARITY("Clarity", "Crisp vocal air & separation"),
    TAPE("Tape", "Warm analog glue & smooth highs"),
    GRAND_STUDIO("Grand Studio", "Flagship analog console mastering")
}

enum class TrackRole(val label: String, val badge: String, val accentHex: Long) {
    AUTO("Auto", "AUTO", 0xFF94A3B8),
    INSTRUMENT("Beat / Inst", "BEAT", 0xFF38BDF8),
    LEAD_VOCAL("Lead Vocal", "LEAD", 0xFFF5A65B),
    BACK_VOCAL("Back Vocal", "BACK", 0xFFC084FC),
    ADLIBS("Adlibs", "ADLIB", 0xFF34D399),
    CHORUS("Chorus / Hook", "HOOK", 0xFFFB7185),
    BASS("Bass / 808", "BASS", 0xFF60A5FA),
    DRUMS("Drums / Perc", "DRUM", 0xFFEF4444)
}

enum class ExportFormat(val label: String, val ext: String, val mime: String, val subtitle: String) {
    WAV("WAV", "wav", "audio/wav", "Lossless PCM Studio Master"),
    MP3("MP3", "mp3", "audio/mpeg", "Universal compressed sharing format"),
    M4A("M4A (AAC)", "m4a", "audio/mp4", "High-efficiency AAC for streaming")
}

enum class ExportQuality(
    val title: String,
    val specLabel: String,
    val tierBadge: String,
    val sampleRate: Int,
    val bitDepth: Int,
    val bitRate: Int
) {
    HIGH("HIGH QUALITY", "44.1 kHz / 16-bit", "Good", 44100, 16, 192_000),
    GRAND("GRAND QUALITY", "48 kHz / 24-bit", "Better", 48000, 24, 256_000),
    GRAND_PRO("GRAND PRO QUALITY", "96 kHz / 32-bit", "Best", 96000, 32, 320_000)
}

enum class AutomationMode(val label: String) {
    OFF("Auto: Off"),
    VOLUME("Volume"),
    PAN("Pan")
}

data class AutomationPoint(
    val timeSec: Double,
    val value: Float // 0..1.2 for volume, -1..1 for pan
)

data class ProjectSummary(
    val id: String,
    val name: String,
    val bpm: Int,
    val trackCount: Int,
    val updatedAtMs: Long
)

enum class CountInBars(val bars: Int, val label: String) {
    OFF(0, "Off"),
    ONE(1, "1 Bar"),
    TWO(2, "2 Bars")
}

data class AudioDeviceOption(
    val id: Int,
    val label: String,
    val typeLabel: String
)

enum class AppScreenMode(val label: String, val scaleFactor: Float) {
    PHONE("Phone", 1.12f),
    PHONE_XL("Phone XL", 1.02f),
    PHABLET("Phablet", 0.94f),
    TABLET("Tablet", 0.82f),
    TABLET_XL("Tablet XL", 0.72f)
}

data class AudioIoSettings(
    val inputDeviceId: Int = -1,
    val outputDeviceId: Int = -1,
    val audioSource: AudioSourceMode = AudioSourceMode.MIC,
    val sampleRate: Int = 48000,
    val bufferSize: Int = 512,
    val lowLatencyMode: Boolean = false,
    val inputGainDb: Float = 0f,
    val softwareMonitoring: Boolean = true,
    val directMonitorBypassFx: Boolean = false,
    val latencyOffsetMs: Float = 0f,
    val countInBars: CountInBars = CountInBars.OFF,
    val metronomeInRecord: Boolean = false,
    val metronomeVolume: Float = 0.24f,
    val autoLoop: Boolean = true,
    val snapToGrid: Boolean = true,
    val dcOffsetRemoval: Boolean = true,
    val softClipProtection: Boolean = true,
    val idlePowerSaver: Boolean = true,
    val screenMode: AppScreenMode = AppScreenMode.PHABLET
) {
    val estimatedBufferMs: Float
        get() = (bufferSize * 1000f) / sampleRate.coerceAtLeast(8000)
}

enum class FxCategory(val label: String) {
    ALL("All (63)"),
    GRAND("Grand Pro"),
    ONE_KNOB("FL Specials"),
    VOCAL("Vocal & Tune"),
    EQ_DYN("EQ & Dynamics"),
    MOD_SPACE("Space & Mod"),
    AMP_CREATIVE("Vintage & Pro")
}

enum class FxType(
    val title: String,
    val shortName: String,
    val category: FxCategory,
    val accentHex: Long,
    val isGrand: Boolean = false,
    val subtitle: String = ""
) {
    // --- Flagship Grand Pro Suite (12 doubled powerhouse FX) ---
    GRAND_TUNE("GRAND TUNE PRO", "Grand Tune", FxCategory.GRAND, 0xFFF5A65B, true, "Pro pitch correction, scale lock & formant"),
    GRAND_REVERB("GRAND REVERB", "Grand Reverb", FxCategory.GRAND, 0xFFFFB74D, true, "8-line FDN hall, shimmer halo, freeze & ducking"),
    GRAND_DELAY("GRAND DELAY", "Grand Delay", FxCategory.GRAND, 0xFFFBBF24, true, "Dual L/R ping-pong, tape mod, drive & ducking"),
    GRAND_COMPRESSOR("GRAND COMPRESSOR", "Grand Comp", FxCategory.GRAND, 0xFFFB923C, true, "Dual-stage FET/Opto, soft knee, SC HPF & parallel mix"),
    GRAND_EQ("GRAND EQUALIZER", "Grand EQ", FxCategory.GRAND, 0xFF38BDF8, true, "5-band console EQ, tilt, warmth & M/S air"),
    GRAND_LIMITER("GRAND LIMITER", "Grand Limiter", FxCategory.GRAND, 0xFFE0483E, true, "True-peak ceiling, soft clip & transient punch"),
    GRAND_SATURATOR("GRAND SATURATOR", "Grand Sat", FxCategory.GRAND, 0xFFF97316, true, "Dual tube + tape harmonics, bias & tone"),
    GRAND_CHORUS("GRAND CHORUS", "Grand Chorus", FxCategory.GRAND, 0xFFC084FC, true, "4-voice lush stereo dimension ensemble"),
    GRAND_DE_ESSER("GRAND DE-ESSER", "Grand De-Esser", FxCategory.GRAND, 0xFFF0B46E, true, "Adaptive split-band sibilance control"),
    GRAND_GATE("GRAND GATE", "Grand Gate", FxCategory.GRAND, 0xFF34D399, true, "Hysteresis vocal gate w/ hold, range & SC HPF"),
    GRAND_DENOISER("GRAND DENOISER", "Grand Denoise", FxCategory.GRAND, 0xFF4ADE80, true, "Adaptive spectral noise floor & hiss guard"),
    GRAND_HARMONIZER("GRAND HARMONIZER", "Grand Harmony", FxCategory.GRAND, 0xFFEFA04A, true, "4-voice stereo choir w/ formant & spread"),
    GRAND_REEVERB("GRAND REEVERB", "Grand Reeverb", FxCategory.GRAND, 0xFFF0B46E, true, "Cathedral gold-mist reverb w/ ER & damping"),

    // Vocal & Tune
    VOCAL_TUNE_LITE("GRAND TUNE PLUS", "Tune Plus", FxCategory.GRAND, 0xFF39E59A, true, "Pitch correction: Natural, Hard Tune & Super Vocoder"),
    VOCAL_HARMONIZER("GRAND VOCAL HARMONICS", "Harmonics", FxCategory.VOCAL, 0xFFEFA04A, true, "5-order rainbow harmonic vocal stack"),
    VOCAL_HARMONIZER_2("GRAND BACK VOCAL FX", "Back Vocal FX", FxCategory.VOCAL, 0xFF38BDF8, true, "Genre-tuned choir & backing vocal stack"),
    TUNE_EQ("Tune EQ", "Tune EQ", FxCategory.VOCAL, 0xFFF0B46E, false, "3-band vocal sweetener"),
    VOCAL_ENHANCER("Vocal Enhancer", "Enhancer", FxCategory.VOCAL, 0xFF39E55A, false, "Air & body vocal exciter"),
    DE_ESSER("De-Esser", "De-Esser", FxCategory.VOCAL, 0xFFFFB74D, false, "Standard harsh S tamer"),
    VOCAL_LEVELER("Vocal Leveler", "Leveler", FxCategory.VOCAL, 0xFF64B5F6, false, "Smooth vocal riding"),

    // EQ & Dynamics
    PEQ_2("EQUALIZER", "EQ Pro", FxCategory.EQ_DYN, 0xFF3B82F6, false, "7-band parametric EQ"),
    EQ_3BAND("GRAND BASSY", "Grand Bassy", FxCategory.EQ_DYN, 0xFF3396FF, true, "Subwoofer bass boost, punch & weight"),
    EQ_4BAND("4-Band EQ", "4-Band EQ", FxCategory.EQ_DYN, 0xFF38BDF8, false, "4-band sculpting EQ"),
    DYNAMIC_EQ("Dynamic EQ", "Dyn EQ", FxCategory.EQ_DYN, 0xFF818CF8, false, "Dynamic resonance tamer"),
    COMPRESSOR("COMPRESSOR", "Compressor", FxCategory.EQ_DYN, 0xFFF5A65B, false, "Classic single-stage compressor"),
    MULTIBAND_COMP("GRAND MULTIBAND COMPRESSOR", "Multiband", FxCategory.EQ_DYN, 0xFFEFA04A, true, "4-band glass compressor w/ crossovers"),
    ONE_KNOB_PUNCHY("One-Knob Punchy", "Punchy", FxCategory.EQ_DYN, 0xFFFB923C, false, "Instant transient punch"),
    GATE_EXPANDER("Noise Gate / Expander", "Gate", FxCategory.EQ_DYN, 0xFF34D399, false, "Basic room noise gate"),
    LIMITER("GRAND PEAK PROTECTOR", "Peak Guard", FxCategory.EQ_DYN, 0xFF39E5C9, true, "Safe ceiling shield & peak limiter"),
    DENOISER("Denoiser", "Denoiser", FxCategory.EQ_DYN, 0xFF4ADE80, false, "Quick hiss remover"),
    DE_REVERB("GRAND DIFFUSION", "Diffusion", FxCategory.EQ_DYN, 0xFF8AB5C9, true, "Soft mist room smoothing & tail control"),

    // Space & Modulation
    STEREO_REVERB("REVERB", "Reverb", FxCategory.MOD_SPACE, 0xFFF5A65B, false, "Standard stereo room reverb"),
    PING_PONG_DELAY("Stereo Ping-Pong Delay", "Delay", FxCategory.MOD_SPACE, 0xFFFBBF24, false, "Classic ping-pong delay"),
    CHORUS("GRAND VOCAL DOUBLE", "Vocal Double", FxCategory.MOD_SPACE, 0xFF4CF0D0, true, "Mirrored stereo twin vocal doubler"),
    CHORUS_ENSEMBLE("GRAND ENSEMBLE", "Ensemble", FxCategory.MOD_SPACE, 0xFF3E8BFF, true, "8-voice royal choir stereo ensemble"),
    FLANGER("GRAND FLANGER", "Flanger", FxCategory.MOD_SPACE, 0xFFFF46D1, true, "Neon magenta/cyan jet flanger"),
    PHASER("Phaser", "Phaser", FxCategory.MOD_SPACE, 0xFF93C5FD, false, "All-pass phase sweep"),
    TREMOLO("GRAND TREMOLO", "Tremolo", FxCategory.MOD_SPACE, 0xFF8CFF24, true, "Neon-lime rhythmic volume pulse"),
    H_DELAY("H-Delay Analog", "H-Delay", FxCategory.MOD_SPACE, 0xFFF5A65B, false, "Analog hybrid delay"),
    REEVERB_2("Studio ReeVerb 2", "ReeVerb 2", FxCategory.MOD_SPACE, 0xFFF0B46E, false, "Sculpted H.Cut/L.Cut reverb"),
    STEREO_WIDTH("Stereo Width", "StereoWidth", FxCategory.MOD_SPACE, 0xFF60A5FA, false, "3-band micro-Haas imager"),
    STEALTH_DELAY("GRAND PING PONG DELAY", "Ping Pong", FxCategory.MOD_SPACE, 0xFFFFCF3A, true, "L/R bouncing stereo ping-pong delay"),

    // Amp & Creative + Vintage
    GUITAR_AMP("Guitar Amp / Drive", "Amp Sim", FxCategory.AMP_CREATIVE, 0xFFEF4444, false, "Warm amp crunch"),
    SATURATOR("Tape Saturator", "Saturator", FxCategory.AMP_CREATIVE, 0xFFF97316, false, "Analog tape saturation"),
    TELEPHONE("Telephone FX", "Telephone", FxCategory.AMP_CREATIVE, 0xFFEAB308, false, "Band-pass radio voice"),
    UNDERWATER("Underwater FX", "Underwater", FxCategory.AMP_CREATIVE, 0xFF38BDF8, false, "Deep submerged filter"),
    VINTAGE_LOFI("GRAND VINTAGE", "Vintage", FxCategory.AMP_CREATIVE, 0xFFD97706, true, "Est. 1968 sepia warmth & vinyl grit"),
    LOVE_PHILTER("GRAND PHILTER", "Philter", FxCategory.AMP_CREATIVE, 0xFFA855F7, true, "Cosmic resonant swirling filter"),

    // One-Knob Suite
    ONE_KNOB_DRIVER("GRAND DRIVER", "Driver", FxCategory.ONE_KNOB, 0xFFFF3636, true, "Turbo crimson drive & harmonic grit"),
    ONE_KNOB_FILTER("GRAND FILTER", "Filter", FxCategory.ONE_KNOB, 0xFFFFD83B, true, "Resonant yellow-gold filter sweep"),
    ONE_KNOB_LOUDER("GRAND LOUDER", "Louder", FxCategory.ONE_KNOB, 0xFFFFAE2B, true, "Sonic loudness maximizer & LUFS meter"),
    ONE_KNOB_BRIGHTER("One-Knob Brighter", "Brighter", FxCategory.ONE_KNOB, 0xFFFBBF24, false, "One-dial vocal air"),
    ONE_KNOB_WIDER("GRAND SHIMMER", "Shimmer", FxCategory.ONE_KNOB, 0xFF5FA8D3, true, "Prismatic octave shimmer & glow"),
    ONE_KNOB_SMOOTHER("GRAND GAIN", "Grand Gain", FxCategory.ONE_KNOB, 0xFFC5963E, true, "Clean pearl-gold trim & boost gain"),
    ONE_KNOB_PUMPER("GROSS BEAT PUMP", "Ad-Lib FX", FxCategory.ONE_KNOB, 0xFFFF7A28, true, "Urban hype echo, pitch & punch"),

    // --- Missing Iconic FL Studio Desktop Effects ---
    FL_SOUNDGOODIZER("SOUNDGOODIZER", "Soundgoodizer", FxCategory.ONE_KNOB, 0xFFFFB732, true, "FL A/B/C/D Maximus psychoacoustic maximizer"),
    FL_GROSS_BEAT("GROSS BEAT", "Gross Beat", FxCategory.ONE_KNOB, 0xFFFF8F2B, true, "FL 12-slot Time stutter & Volume sidechain matrix"),
    FL_TRANSIENT("TRANSIENT PROCESSOR", "Transient", FxCategory.EQ_DYN, 0xFF38BDF8, true, "FL attack/sustain dynamic envelope shaper"),
    FL_EFFECTOR("EFFECTOR", "Effector", FxCategory.AMP_CREATIVE, 0xFFFF5C8A, true, "FL 12-mode live XY touch multi-effect pad"),
    FL_BASS_BOOST("FRUITY BASS BOOST", "Bass Boost", FxCategory.EQ_DYN, 0xFF8CFF24, false, "FL sub-bass frequency resonant shelf boost"),
    FL_SQUEEZE("FRUITY SQUEEZE", "Squeeze", FxCategory.AMP_CREATIVE, 0xFFF5C842, false, "FL retro bitcrusher & squarize lo-fi engine"),
    FL_FREQ_SPLITTER("FREQUENCY SPLITTER", "Freq Split", FxCategory.EQ_DYN, 0xFF77D94C, true, "FL 3-band linear crossover mixer & balancer"),
    FL_PANOMATIC("FRUITY PANOMATIC", "PanOMatic", FxCategory.MOD_SPACE, 0xFF60A5FA, false, "FL dual pan/volume LFO auto-panner");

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

data class PitchNoteBlock(
    val id: String = UUID.randomUUID().toString(),
    val startSec: Float,
    val durationSec: Float,
    val midiNote: Int // e.g. 48 = C3, 57 = A3
)

data class GrandTuneParams(
    val enabled: Boolean = false,
    val autoDetect: Boolean = true,
    val rootNote: Int = 7, // G
    val scale: MusicalScale = MusicalScale.MAJOR,
    val retuneTimeMs: Float = 25f, // 0..250 ms
    val retuneAmount: Float = 1.0f, // 0..1 (100%)
    val volumeDb: Float = 0.0f,
    val formantCorr: Float = 1.0f, // 0..1 (100%)
    val humanize: Float = 0.15f,
    val vibratoDepth: Float = 0f, // 0..100
    val vibratoRate: Float = 5.0f, // 1..12 Hz
    val vibratoPreDelayMs: Float = 1000f,
    val vibratoRateDelayMs: Float = 0f,
    val enabledNotes: Set<Int> = setOf(0, 2, 4, 5, 7, 9, 11),
    val mix: Float = 1.0f
)

data class HarmonizerParams(
    val enabled: Boolean = false,
    val interval1: Float = 4f,
    val interval2: Float = 7f,
    val spread: Float = 0.65f,
    val mix: Float = 0.35f
)

data class HarmonizerVoice(
    val id: String = UUID.randomUUID().toString(),
    val intervalSemitones: Int = 5,
    val fineTuneCents: Float = 0f,
    val delayMs: Float = 0f,
    val formantPct: Float = 100f,
    val gainDb: Float = -3f,
    val pan: Float = 0f, // -1..1
    val muted: Boolean = false,
    val solo: Boolean = false
) {
    val label: String
        get() = when {
            intervalSemitones == 12 -> "+Oct"
            intervalSemitones == -12 -> "-Oct"
            intervalSemitones > 0 -> "+$intervalSemitones"
            else -> "$intervalSemitones"
        }
}

data class VocalHarmonizer2Params(
    val enabled: Boolean = false,
    val autoKey: Boolean = true,
    val dryDb: Float = 0f,
    val wetDb: Float = 0f,
    val spread: Float = 0.65f,
    val voices: List<HarmonizerVoice> = listOf(
        HarmonizerVoice(id = "v1", intervalSemitones = 5, pan = -0.35f, gainDb = -3f, formantPct = 115f),
        HarmonizerVoice(id = "v2", intervalSemitones = 12, pan = 0.35f, gainDb = -3f, formantPct = 105f)
    )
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
        EqBand(60f, -1.0f, 0.8f, FilterType.LOW_SHELF),
        EqBand(110f, 2.2f, 1.4f, FilterType.PEAK),
        EqBand(320f, -2.5f, 1.5f, FilterType.PEAK),
        EqBand(1000f, 0.5f, 1.4f, FilterType.PEAK),
        EqBand(2800f, 1.8f, 1.6f, FilterType.PEAK),
        EqBand(6500f, 0.0f, 1.5f, FilterType.PEAK),
        EqBand(12000f, 1.5f, 0.8f, FilterType.HIGH_SHELF)
    )
)

data class ThreeBandEqParams(
    val enabled: Boolean = false,
    val lowGainDb: Float = 0f,
    val midGainDb: Float = 0f,
    val midFreqHz: Float = 1200f,
    val highGainDb: Float = 0f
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
    val ratio: Float = 3.2f,
    val attackMs: Float = 3.0f,
    val releaseMs: Float = 120f,
    val kneeDb: Float = 6f,
    val rangeDb: Float = 24f,
    val holdMs: Float = 2f,
    val makeupDb: Float = 2.0f,
    val amount: Float = 1.0f,
    val lookahead: Boolean = true,
    val adaptive: Boolean = true
)

data class MultibandCompParams(
    val enabled: Boolean = false,
    val lowThreshDb: Float = -18f,
    val midThreshDb: Float = -20f,
    val highThreshDb: Float = -22f,
    val lowRatio: Float = 3.2f,
    val midRatio: Float = 2.8f,
    val highRatio: Float = 3.6f,
    val lowGainDb: Float = 1.0f,
    val midGainDb: Float = 0.0f,
    val highGainDb: Float = 1.5f,
    val subThreshDb: Float = -16f,
    val presThreshDb: Float = -20f,
    val lowXoverHz: Float = 250f,
    val highXoverHz: Float = 3600f
)

data class OneKnobPunchyParams(
    val enabled: Boolean = false,
    val punch: Float = 0.45f
)

data class GateExpanderParams(
    val enabled: Boolean = false,
    val thresholdDb: Float = -38f,
    val ratio: Float = 6.0f,
    val attackMs: Float = 4f,
    val releaseMs: Float = 95f
)

data class LimiterParams(
    val enabled: Boolean = false,
    val thresholdDb: Float = -3.0f,
    val ceilingDb: Float = -0.3f,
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

data class TremoloParams(
    val enabled: Boolean = false,
    val rateHz: Float = 4.2f,
    val depth: Float = 0.55f,
    val stereoPhase: Float = 0.5f
)

data class StereoReverbParams(
    val enabled: Boolean = false,
    val roomSize: Float = 0.62f, // mapped as 0.3..6.0 sec
    val damping: Float = 0.45f,
    val preDelayMs: Float = 28f,
    val mass: Float = 0.72f, // mapped 0..200%
    val depth: Float = 0.5f,
    val comp: Float = 0.18f,
    val width: Float = 1.0f,
    val dry: Float = 1.0f,
    val mix: Float = 0.35f, // wet
    val freeze: Boolean = false
)

data class PingPongDelayParams(
    val enabled: Boolean = false,
    val timeMs: Float = 375f,
    val feedback: Float = 0.42f,
    val tone: Float = 0.6f,
    val mix: Float = 0.30f
)

data class GuitarAmpParams(
    val enabled: Boolean = false,
    val gain: Float = 0.55f,
    val bass: Float = 0.55f,
    val mid: Float = 0.50f,
    val treble: Float = 0.60f,
    val cabinet: Float = 0.70f,
    val mix: Float = 1.0f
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

// --- New FX Param Classes: Vintage + 5 Pictured FX + 7 One-Knob FX ---
data class VintageParams(
    val enabled: Boolean = false,
    val warmth: Float = 0.55f,
    val wowFlutter: Float = 0.30f,
    val drive: Float = 0.35f,
    val hiss: Float = 0.12f,
    val mix: Float = 0.65f
)

data class HDelayParams(
    val enabled: Boolean = false,
    val timeMs: Float = 320f,
    val feedback: Float = 0.42f,
    val analog: Float = 0.45f,
    val lowCutHz: Float = 120f,
    val highCutHz: Float = 6500f,
    val modRate: Float = 0.6f,
    val modDepth: Float = 0.25f,
    val pingPong: Boolean = true,
    val mix: Float = 0.35f
)

data class LovePhilterParams(
    val enabled: Boolean = false,
    val mode: Int = 0, // 0=LP, 1=BP, 2=HP
    val cutoff: Float = 0.58f, // 0..1 mapped to 120..12000Hz
    val resonance: Float = 0.42f,
    val envAmt: Float = 0.35f,
    val lfoRateHz: Float = 1.8f,
    val drive: Float = 0.20f,
    val mix: Float = 0.85f
)

data class Reeverb2Params(
    val enabled: Boolean = false,
    val preDelayMs: Float = 24f,
    val highCutHz: Float = 9500f,
    val lowCutHz: Float = 180f,
    val size: Float = 0.62f,
    val decay: Float = 0.58f,
    val damping: Float = 0.42f,
    val diffusion: Float = 0.72f,
    val separation: Float = 0.80f,
    val dry: Float = 0.95f,
    val er: Float = 0.35f,
    val wet: Float = 0.38f
)

data class StereoWidthParams(
    val enabled: Boolean = false,
    val modeSwap: Boolean = false,
    val delayMs: Float = 12f,
    val lowWidth: Float = 0.40f,
    val midWidth: Float = 0.90f,
    val highWidth: Float = 1.25f,
    val outputGain: Float = 1.0f
)

data class StealthDelayParams(
    val enabled: Boolean = false,
    val mode: Int = 2, // 0=Normal, 1=Mid-Side, 2=Ping-Pong
    val timeMs: Float = 360f,
    val feedback: Float = 0.45f,
    val lowCutHz: Float = 160f,
    val highCutHz: Float = 7200f,
    val width: Float = 0.82f,
    val diffusion: Float = 0.35f,
    val overdrive: Float = 0.22f,
    val ducking: Float = 0.30f,
    val modCutoff: Float = 0.70f,
    val modDepth: Float = 0.30f,
    val modRateHz: Float = 0.85f,
    val mix: Float = 0.36f,
    val outputGain: Float = 1.0f
)

data class OneKnobParams(
    val enabled: Boolean = false,
    val amount: Float = 0.5f
)

// --- Flagship Grand Pro Suite Parameter Models ---
data class VocalTuneLiteParams(
    val enabled: Boolean = false,
    val rootNote: Int = 7,
    val scale: MusicalScale = MusicalScale.MAJOR,
    val amount: Float = 0.72f
)

data class GrandReverbParams(
    val enabled: Boolean = false,
    val size: Float = 0.82f,
    val decay: Float = 0.78f,
    val preDelayMs: Float = 32f,
    val damping: Float = 0.38f,
    val shimmer: Float = 0.35f,
    val modulation: Float = 0.45f,
    val ducking: Float = 0.30f,
    val width: Float = 1.35f,
    val lowCutHz: Float = 150f,
    val highCutHz: Float = 11500f,
    val freeze: Boolean = false,
    val mix: Float = 0.42f
)

data class GrandDelayParams(
    val enabled: Boolean = false,
    val timeLMs: Float = 375f,
    val timeRMs: Float = 500f,
    val feedback: Float = 0.52f,
    val pingPong: Boolean = true,
    val modDepth: Float = 0.32f,
    val modRateHz: Float = 0.85f,
    val drive: Float = 0.25f,
    val diffusion: Float = 0.35f,
    val ducking: Float = 0.38f,
    val lowCutHz: Float = 160f,
    val highCutHz: Float = 7800f,
    val mix: Float = 0.38f
)

data class GrandCompressorParams(
    val enabled: Boolean = false,
    val thresholdDb: Float = -19f,
    val ratio: Float = 4.5f,
    val attackMs: Float = 8f,
    val releaseMs: Float = 120f,
    val kneeDb: Float = 6f,
    val makeupDb: Float = 4f,
    val scHpfAmt: Float = 0.55f,
    val warmth: Float = 0.35f,
    val mix: Float = 1.0f
)

data class GrandEqParams(
    val enabled: Boolean = false,
    val lowDb: Float = 0.5f,
    val lowMidDb: Float = 0f,
    val midDb: Float = 0f,
    val highMidDb: Float = 0.8f,
    val airDb: Float = 1.5f,
    val tiltDb: Float = 0f,
    val warmth: Float = 0.25f,
    val sideWidth: Float = 0.20f
)

data class GrandLimiterParams(
    val enabled: Boolean = false,
    val thresholdDb: Float = -4.5f,
    val ceilingDb: Float = -0.2f,
    val releaseMs: Float = 70f,
    val punch: Float = 0.35f
)

data class GrandSaturatorParams(
    val enabled: Boolean = false,
    val drive: Float = 0.42f,
    val bias: Float = 0.08f,
    val tapeGlue: Float = 0.45f,
    val tone: Float = 0.65f,
    val mix: Float = 0.75f
)

data class GrandChorusParams(
    val enabled: Boolean = false,
    val rateHz: Float = 0.65f,
    val depth: Float = 0.62f,
    val spread: Float = 0.85f,
    val mix: Float = 0.45f
)

data class GrandDeEsserParams(
    val enabled: Boolean = false,
    val freqHz: Float = 6800f,
    val thresholdDb: Float = -24f,
    val amount: Float = 0.65f,
    val smooth: Float = 0.60f
)

data class GrandGateParams(
    val enabled: Boolean = false,
    val thresholdDb: Float = -42f,
    val hysteresisDb: Float = 5f,
    val rangeDb: Float = -32f,
    val attackMs: Float = 3f,
    val holdMs: Float = 55f,
    val releaseMs: Float = 180f
)

data class GrandDenoiserParams(
    val enabled: Boolean = false,
    val thresholdDb: Float = -44f,
    val reduction: Float = 0.72f,
    val hissGuard: Float = 0.55f
)

data class GrandHarmonizerParams(
    val enabled: Boolean = false,
    val voice1Semi: Int = 4,
    val voice2Semi: Int = 7,
    val voice3Semi: Int = -12,
    val voice4Semi: Int = 12,
    val formantShift: Float = 0.35f,
    val spread: Float = 0.85f,
    val mix: Float = 0.42f
)

// --- 8 Missing FL Studio Desktop Effect Param Classes ---
data class SoundgoodizerParams(
    val enabled: Boolean = false,
    val mode: Int = 0, // 0=A, 1=B, 2=C, 3=D
    val amount: Float = 0.55f
)

data class GrossBeatParams(
    val enabled: Boolean = false,
    val timeSlot: Int = 0, // 0..11
    val volSlot: Int = 1, // 0..11 (1 = classic 4/4 sidechain)
    val timeMix: Float = 0.0f,
    val volMix: Float = 0.65f
)

data class TransientProcessorParams(
    val enabled: Boolean = false,
    val attack: Float = 0.35f, // -1..1
    val release: Float = 0.0f, // -1..1
    val drive: Float = 0.25f,
    val shape: Float = 0.5f
)

data class EffectorParams(
    val enabled: Boolean = false,
    val mode: Int = 4, // 0=DIST,1=LOFI,2=FLANG,3=PHAS,4=FILT,5=DELAY,6=REV,7=PAN,8=GATE,9=GRAIN,10=VOX,11=RING
    val x: Float = 0.62f,
    val y: Float = 0.38f,
    val mix: Float = 0.85f
)

data class BassBoostParams(
    val enabled: Boolean = false,
    val freqHz: Float = 85f, // 30..250 Hz
    val amountDb: Float = 6.0f // 0..12 dB
)

data class SqueezeParams(
    val enabled: Boolean = false,
    val squarize: Float = 0.35f,
    val bitcrush: Float = 0.25f,
    val preserve: Float = 0.45f,
    val mix: Float = 0.70f
)

data class FreqSplitterParams(
    val enabled: Boolean = false,
    val lowHz: Float = 240f,
    val highHz: Float = 3600f,
    val lowDb: Float = 1.5f,
    val midDb: Float = 0.0f,
    val highDb: Float = 1.5f
)

data class PanOMaticParams(
    val enabled: Boolean = false,
    val pan: Float = 0f, // -1..1
    val vol: Float = 1.0f, // 0..1.5
    val lfoAmt: Float = 0.55f,
    val speedHz: Float = 1.8f,
    val shape: Int = 0, // 0=Sine, 1=Tri, 2=Square
    val target: Int = 0 // 0=Pan, 1=Vol
)

data class TrackFxChain(
    val grandTune: GrandTuneParams = GrandTuneParams(),
    val vocalTuneLite: VocalTuneLiteParams = VocalTuneLiteParams(),
    val grandReverb: GrandReverbParams = GrandReverbParams(),
    val grandDelay: GrandDelayParams = GrandDelayParams(),
    val grandCompressor: GrandCompressorParams = GrandCompressorParams(),
    val grandEq: GrandEqParams = GrandEqParams(),
    val grandLimiter: GrandLimiterParams = GrandLimiterParams(),
    val grandSaturator: GrandSaturatorParams = GrandSaturatorParams(),
    val grandChorus: GrandChorusParams = GrandChorusParams(),
    val grandDeEsser: GrandDeEsserParams = GrandDeEsserParams(),
    val grandGate: GrandGateParams = GrandGateParams(),
    val grandDenoiser: GrandDenoiserParams = GrandDenoiserParams(),
    val grandHarmonizer: GrandHarmonizerParams = GrandHarmonizerParams(),
    val harmonizer: HarmonizerParams = HarmonizerParams(),
    val vocalHarmonizer2: VocalHarmonizer2Params = VocalHarmonizer2Params(),
    val tuneEq: TuneEqParams = TuneEqParams(),
    val vocalEnhancer: VocalEnhancerParams = VocalEnhancerParams(),
    val deEsser: DeEsserParams = DeEsserParams(),
    val vocalLeveler: VocalLevelerParams = VocalLevelerParams(),
    val peq2: Peq2Params = Peq2Params(),
    val eq3Band: ThreeBandEqParams = ThreeBandEqParams(),
    val eq4Band: FourBandEqParams = FourBandEqParams(),
    val dynamicEq: DynamicEqParams = DynamicEqParams(),
    val compressor: CompressorParams = CompressorParams(),
    val multibandComp: MultibandCompParams = MultibandCompParams(),
    val oneKnobPunchy: OneKnobPunchyParams = OneKnobPunchyParams(),
    val gateExpander: GateExpanderParams = GateExpanderParams(),
    val limiter: LimiterParams = LimiterParams(),
    val denoiser: DenoiserParams = DenoiserParams(),
    val deReverb: DeReverbParams = DeReverbParams(),
    val stereoReverb: StereoReverbParams = StereoReverbParams(),
    val pingPongDelay: PingPongDelayParams = PingPongDelayParams(enabled = false),
    val chorus: ChorusParams = ChorusParams(),
    val chorusEnsemble: ChorusEnsembleParams = ChorusEnsembleParams(),
    val flanger: FlangerParams = FlangerParams(),
    val phaser: PhaserParams = PhaserParams(),
    val tremolo: TremoloParams = TremoloParams(),
    val guitarAmp: GuitarAmpParams = GuitarAmpParams(),
    val saturator: SaturatorParams = SaturatorParams(),
    val telephone: TelephoneParams = TelephoneParams(),
    val underwater: UnderwaterParams = UnderwaterParams(),
    val vintage: VintageParams = VintageParams(),
    val hDelay: HDelayParams = HDelayParams(),
    val lovePhilter: LovePhilterParams = LovePhilterParams(),
    val reeverb2: Reeverb2Params = Reeverb2Params(),
    val stereoWidth: StereoWidthParams = StereoWidthParams(),
    val stealthDelay: StealthDelayParams = StealthDelayParams(),
    val okDriver: OneKnobParams = OneKnobParams(amount = 0.45f),
    val okFilter: OneKnobParams = OneKnobParams(amount = 0.50f),
    val okLouder: OneKnobParams = OneKnobParams(amount = 0.45f),
    val okBrighter: OneKnobParams = OneKnobParams(amount = 0.50f),
    val okWider: OneKnobParams = OneKnobParams(amount = 0.50f),
    val okSmoother: OneKnobParams = OneKnobParams(amount = 0.45f),
    val okPumper: OneKnobParams = OneKnobParams(amount = 0.40f),
    val flSoundgoodizer: SoundgoodizerParams = SoundgoodizerParams(),
    val flGrossBeat: GrossBeatParams = GrossBeatParams(),
    val flTransient: TransientProcessorParams = TransientProcessorParams(),
    val flEffector: EffectorParams = EffectorParams(),
    val flBassBoost: BassBoostParams = BassBoostParams(),
    val flSqueeze: SqueezeParams = SqueezeParams(),
    val flFreqSplitter: FreqSplitterParams = FreqSplitterParams(),
    val flPanOMatic: PanOMaticParams = PanOMaticParams()
) {
    fun isEnabled(type: FxType): Boolean = when (type) {
        FxType.GRAND_TUNE -> grandTune.enabled
        FxType.VOCAL_TUNE_LITE -> vocalTuneLite.enabled
        FxType.GRAND_REVERB -> grandReverb.enabled
        FxType.GRAND_DELAY -> grandDelay.enabled
        FxType.GRAND_COMPRESSOR -> grandCompressor.enabled
        FxType.GRAND_EQ -> grandEq.enabled
        FxType.GRAND_LIMITER -> grandLimiter.enabled
        FxType.GRAND_SATURATOR -> grandSaturator.enabled
        FxType.GRAND_CHORUS -> grandChorus.enabled
        FxType.GRAND_DE_ESSER -> grandDeEsser.enabled
        FxType.GRAND_GATE -> grandGate.enabled
        FxType.GRAND_DENOISER -> grandDenoiser.enabled
        FxType.GRAND_HARMONIZER -> grandHarmonizer.enabled
        FxType.GRAND_REEVERB -> reeverb2.enabled
        FxType.VOCAL_HARMONIZER -> harmonizer.enabled
        FxType.VOCAL_HARMONIZER_2 -> vocalHarmonizer2.enabled
        FxType.TUNE_EQ -> tuneEq.enabled
        FxType.VOCAL_ENHANCER -> vocalEnhancer.enabled
        FxType.DE_ESSER -> deEsser.enabled
        FxType.VOCAL_LEVELER -> vocalLeveler.enabled
        FxType.PEQ_2 -> peq2.enabled
        FxType.EQ_3BAND -> eq3Band.enabled
        FxType.EQ_4BAND -> eq4Band.enabled
        FxType.DYNAMIC_EQ -> dynamicEq.enabled
        FxType.COMPRESSOR -> compressor.enabled
        FxType.MULTIBAND_COMP -> multibandComp.enabled
        FxType.ONE_KNOB_PUNCHY -> oneKnobPunchy.enabled
        FxType.GATE_EXPANDER -> gateExpander.enabled
        FxType.LIMITER -> limiter.enabled
        FxType.DENOISER -> denoiser.enabled
        FxType.DE_REVERB -> deReverb.enabled
        FxType.STEREO_REVERB -> stereoReverb.enabled
        FxType.PING_PONG_DELAY -> pingPongDelay.enabled
        FxType.CHORUS -> chorus.enabled
        FxType.CHORUS_ENSEMBLE -> chorusEnsemble.enabled
        FxType.FLANGER -> flanger.enabled
        FxType.PHASER -> phaser.enabled
        FxType.TREMOLO -> tremolo.enabled
        FxType.GUITAR_AMP -> guitarAmp.enabled
        FxType.SATURATOR -> saturator.enabled
        FxType.TELEPHONE -> telephone.enabled
        FxType.UNDERWATER -> underwater.enabled
        FxType.VINTAGE_LOFI -> vintage.enabled
        FxType.H_DELAY -> hDelay.enabled
        FxType.LOVE_PHILTER -> lovePhilter.enabled
        FxType.REEVERB_2 -> reeverb2.enabled
        FxType.STEREO_WIDTH -> stereoWidth.enabled
        FxType.STEALTH_DELAY -> stealthDelay.enabled
        FxType.ONE_KNOB_DRIVER -> okDriver.enabled
        FxType.ONE_KNOB_FILTER -> okFilter.enabled
        FxType.ONE_KNOB_LOUDER -> okLouder.enabled
        FxType.ONE_KNOB_BRIGHTER -> okBrighter.enabled
        FxType.ONE_KNOB_WIDER -> okWider.enabled
        FxType.ONE_KNOB_SMOOTHER -> okSmoother.enabled
        FxType.ONE_KNOB_PUMPER -> okPumper.enabled
        FxType.FL_SOUNDGOODIZER -> flSoundgoodizer.enabled
        FxType.FL_GROSS_BEAT -> flGrossBeat.enabled
        FxType.FL_TRANSIENT -> flTransient.enabled
        FxType.FL_EFFECTOR -> flEffector.enabled
        FxType.FL_BASS_BOOST -> flBassBoost.enabled
        FxType.FL_SQUEEZE -> flSqueeze.enabled
        FxType.FL_FREQ_SPLITTER -> flFreqSplitter.enabled
        FxType.FL_PANOMATIC -> flPanOMatic.enabled
    }

    fun hasAnyEnabled(): Boolean =
        grandTune.enabled || vocalTuneLite.enabled || grandReverb.enabled || grandDelay.enabled ||
            grandCompressor.enabled || grandEq.enabled || grandLimiter.enabled || grandSaturator.enabled ||
            grandChorus.enabled || grandDeEsser.enabled || grandGate.enabled || grandDenoiser.enabled ||
            grandHarmonizer.enabled || harmonizer.enabled || vocalHarmonizer2.enabled || tuneEq.enabled ||
            vocalEnhancer.enabled || deEsser.enabled || vocalLeveler.enabled || peq2.enabled ||
            eq3Band.enabled || eq4Band.enabled || dynamicEq.enabled || compressor.enabled ||
            multibandComp.enabled || oneKnobPunchy.enabled || gateExpander.enabled || limiter.enabled ||
            denoiser.enabled || deReverb.enabled || stereoReverb.enabled || pingPongDelay.enabled ||
            chorus.enabled || chorusEnsemble.enabled || flanger.enabled || phaser.enabled ||
            tremolo.enabled || guitarAmp.enabled || saturator.enabled || telephone.enabled ||
            underwater.enabled || vintage.enabled || hDelay.enabled || lovePhilter.enabled ||
            reeverb2.enabled || stereoWidth.enabled || stealthDelay.enabled || okDriver.enabled ||
            okFilter.enabled || okLouder.enabled || okBrighter.enabled || okWider.enabled ||
            okSmoother.enabled || okPumper.enabled ||
            flSoundgoodizer.enabled || flGrossBeat.enabled || flTransient.enabled || flEffector.enabled ||
            flBassBoost.enabled || flSqueeze.enabled || flFreqSplitter.enabled || flPanOMatic.enabled

    fun activeCount(): Int = FxType.entries.count { isEnabled(it) }
    fun activeList(): List<FxType> = FxType.entries.filter { isEnabled(it) }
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
    val samples: FloatArray,
    val sampleRate: Int = 44100,
    val peaks: FloatArray,
    val colorHex: Long,
    val gain: Float = 1.0f, // 0..2.0 linear fader on clip
    val fadeInSec: Float = 0f,
    val fadeOutSec: Float = 0f,
    val transposeSemitones: Int = 0,
    val reversed: Boolean = false,
    val stretchRatio: Float = 1.0f
) {
    val endSec: Double get() = startSec + durationSec
}

data class StudioTrack(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val colorHex: Long,
    val volume: Float = 0.80f,
    val pan: Float = 0f,
    val sendReverb: Float = 0f,
    val sendDelay: Float = 0f,
    val muted: Boolean = false,
    val solo: Boolean = false,
    val armed: Boolean = false,
    val monitor: Boolean = false,
    val routing: RoutingBus = RoutingBus.MST,
    val clips: List<AudioClip> = emptyList(),
    val fx: TrackFxChain = TrackFxChain(),
    val mixerPage: Int = 0, // 0=Fader/Pan, 1=Inserts+3BandEQ, 2=Routing+Sends
    val volumePoints: List<AutomationPoint> = emptyList(),
    val panPoints: List<AutomationPoint> = emptyList(),
    val role: TrackRole = TrackRole.AUTO,
    val takeClips: List<AudioClip> = emptyList(),
    val activeTakeIdx: Int = 0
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
    val inputPeak: Float = 0f,
    val grHistory: FloatArray = FloatArray(0),
    val isActivelyRecording: Boolean = false,
    val recordingStartSec: Double = 0.0,
    val recordingTrackId: String? = null,
    val recordingLivePeaks: FloatArray = FloatArray(0)
)

enum class StretchAlgorithm(val label: String) {
    PRO("Pro"),
    EFFICIENT("Efficient"),
    MOBILE("Mobile")
}

enum class FxRackPanel {
    INSERT_FX,
    SEND_REVERB,
    SEND_DELAY
}

data class StudioUiState(
    val activeTab: StudioTab = StudioTab.ARRANGE,
    val timelineTool: TimelineTool = TimelineTool.PAN,
    val tracks: List<StudioTrack> = emptyList(),
    val selectedTrackId: String = "",
    val selectedClipId: String? = null,
    val selectedFx: FxType = FxType.COMPRESSOR,
    val selectedFxCategory: FxCategory = FxCategory.ALL,
    val fxPanelMode: FxRackPanel = FxRackPanel.INSERT_FX,
    val tuneEditorMode: Boolean = false, // false=Knob/Scale (Image 3), true=Pitch Editor (Image 1)
    val pitchBlocks: List<PitchNoteBlock> = listOf(
        PitchNoteBlock(startSec = 0.4f, durationSec = 0.35f, midiNote = 50),
        PitchNoteBlock(startSec = 0.9f, durationSec = 0.45f, midiNote = 50),
        PitchNoteBlock(startSec = 1.6f, durationSec = 0.85f, midiNote = 52),
        PitchNoteBlock(startSec = 2.6f, durationSec = 0.70f, midiNote = 57),
        PitchNoteBlock(startSec = 3.5f, durationSec = 0.95f, midiNote = 55),
        PitchNoteBlock(startSec = 4.5f, durationSec = 0.65f, midiNote = 52),
        PitchNoteBlock(startSec = 5.2f, durationSec = 1.0f, midiNote = 55)
    ),
    val sendReverb: StereoReverbParams = StereoReverbParams(enabled = false, roomSize = 0.65f, mix = 0.0f),
    val sendDelay: PingPongDelayParams = PingPongDelayParams(enabled = false, timeMs = 375f, feedback = 0.44f, mix = 0.0f),
    val master: MasterParams = MasterParams(),
    val activeMasterProfile: MasterProfile = MasterProfile.UNIVERSAL,
    val audioSettings: AudioIoSettings = AudioIoSettings(),
    val settingsOpen: Boolean = false,
    val settingsTab: Int = 0, // 0=Audio I/O, 1=Calibration, 2=Recording, 3=Smart Studio
    val availableInputs: List<AudioDeviceOption> = emptyList(),
    val availableOutputs: List<AudioDeviceOption> = emptyList(),
    val isCalibrating: Boolean = false,
    val lastCalibrationResult: String? = null,
    val countInBeatsRemaining: Int = 0,
    val bpm: Int = 116,
    val metronomeEnabled: Boolean = false,
    val isPlaying: Boolean = false,
    val isRecording: Boolean = false,
    val isMonitoring: Boolean = false,
    val playheadSec: Double = 0.0,
    val timelineZoomPxPerSec: Float = 64f,
    val meters: MeterSnapshot = MeterSnapshot(),
    val hasMicPermission: Boolean = false,
    val isExporting: Boolean = false,
    val statusMessage: String? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val canPaste: Boolean = false,
    val showLauncherHub: Boolean = true,
    val currentProjectId: String = "default_session",
    val currentProjectName: String = "Untitled Session",
    val recentProjects: List<ProjectSummary> = emptyList(),
    val loopEnabled: Boolean = true,
    val loopStartSec: Double = 0.0,
    val loopEndSec: Double = 8.27,
    val automationMode: AutomationMode = AutomationMode.OFF,
    val showExportDialog: Boolean = false,
    val showTimeStretchPanel: Boolean = false,
    val stretchAlgorithm: StretchAlgorithm = StretchAlgorithm.MOBILE,
    val punchInEnabled: Boolean = false,
    val showMixDoctor: Boolean = false,
    val mixDoctorBusy: Boolean = false,
    val mixDoctorProgressLabel: String? = null,
    val mixDoctorSourceName: String? = null,
    val mixDoctorReport: MixDoctorReport? = null,
    val mixDoctorSplitSettings: SplitSettings = SplitSettings(),
    val mixDoctorSplitPreset: SplitPreset = SplitPreset.BONGO_AFRO,
    val mixDoctorReference: ReferenceProfile? = null,
    val mixDoctorSplitLoaded: Boolean = false,
    val mixDoctorCompareOriginal: Boolean = false
)

// Classic PEQ2 / FL Studio band colors
val PEQ2_BAND_COLORS = listOf(
    Color(0xFF5B8FF9),
    Color(0xFF61D4EA),
    Color(0xFF74D65F),
    Color(0xFFF5C842),
    Color(0xFFFF8C24),
    Color(0xFFE066FF),
    Color(0xFFE5484D)
)

// Warm studio orange & amber track palette matching Best Classic Music Pro theme
val TRACK_PALETTE = listOf(
    0xFFF57518L, // Studio Vivid Orange (Vocal)
    0xFFE86314L, // Deep Tangerine (Beat)
    0xFFFF8F2EL, // Bright Amber Orange (Bass)
    0xFFDC5E1AL, // Burnt Copper (Keys)
    0xFFF5A623L, // Gold Amber (Synth)
    0xFFCF5118L, // Terracotta (Adlibs)
    0xFFE88628L, // Warm Ochre (Percussion)
    0xFFD96E24L  // Sunset Orange (Backing)
)
