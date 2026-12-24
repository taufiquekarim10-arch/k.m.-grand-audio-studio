package com.example.ui.screens

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.audio.*
import com.example.ui.components.PhotoSkinPluginShell
import com.example.ui.theme.*
import kotlin.math.abs

/**
 * Exact photorealistic FX Faceplates (Part 2: Vintage CLA-2A / CLA Effects / VOX PRO / H-Delay,
 * Space & Modulation, Amp/Creative, One-Knob Suite, and GMFX).
 */

@Composable
fun PhotoCla2a(
    p: CompressorParams,
    grDb: Float,
    outLevel: Float,
    onChange: (CompressorParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var limitMode by remember { mutableStateOf(false) }
    var analogIdx by remember { mutableIntStateOf(1) }
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_cla_2a,
        brandTitle = "CLA-2A",
        brandSubtitle = "OPTICAL COMP",
        enabled = p.enabled,
        accentColor = AccentGoldBright,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        // Real moving red analog needle inside CLA-2A's cleaned cream VU window!
        VuNeedle(0.484f, 0.435f, 0.21f, 0.21f, grDb)
        // Giant left GAIN knob — real black/silver knob cap spins cleanly inside painted 0..100 scale!
        Knob(0.285f, 0.440f, 0.23f, "GAIN", p.makeupDb, 0f..14f, "+${String.format("%.1f", p.makeupDb)}dB", AccentGoldBright, 5.5f, capScale = 0.72f) {
            onChange(p.copy(makeupDb = it))
        }
        // Giant right PEAK REDUCTION knob
        Knob(0.680f, 0.440f, 0.23f, "PEAK RED.", -p.thresholdDb, 0f..38f, "${(-p.thresholdDb).toInt()}", AccentGoldBright, 19f, capScale = 0.72f) {
            onChange(p.copy(thresholdDb = -it))
        }
        // Compress/Limit toggle switch
        Hotspot(0.135f, 0.565f, 0.08f, 0.22f, if (limitMode) "LIMIT" else "COMPRESS", limitMode, AccentRed) {
            limitMode = !limitMode
            onChange(p.copy(ratio = if (limitMode) 8.5f else 3.2f))
        }
        // Analog 50Hz / 60Hz / OFF buttons
        Hotspot(0.435f, 0.725f, 0.048f, 0.065f, "50Hz", analogIdx == 0, AccentGoldBright) { analogIdx = 0 }
        Hotspot(0.482f, 0.725f, 0.048f, 0.065f, "60Hz", analogIdx == 1, AccentGoldBright) { analogIdx = 1 }
        Hotspot(0.525f, 0.725f, 0.048f, 0.065f, "OFF", analogIdx == 2, AccentGoldBright) { analogIdx = 2 }
    }
}

@Composable
fun PhotoClaEffects(
    p: SaturatorParams,
    outLevel: Float,
    onChange: (SaturatorParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_cla_effects,
        brandTitle = "CLA EFFECTS",
        brandSubtitle = "VOCAL ENERGY",
        enabled = p.enabled,
        accentColor = Color(0xFFFF8F00),
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        VerticalFader(0.100f, 0.65f, 0.075f, 0.44f, "INPUT SENS", p.drive, 0f..1f, "${(p.drive * 100).toInt()}%", Color(0xFFFF8F00)) { onChange(p.copy(drive = it)) }
        VerticalFader(0.292f, 0.60f, 0.065f, 0.42f, "EQ", p.tone, 0f..1f, "${(p.tone * 100).toInt()}%", AccentCyan) { onChange(p.copy(tone = it)) }
        VerticalFader(0.372f, 0.60f, 0.065f, 0.42f, "DISTORTION", p.drive, 0f..1f, "${(p.drive * 100).toInt()}%", Color(0xFFFF8F00)) { onChange(p.copy(drive = it)) }
        VerticalFader(0.450f, 0.60f, 0.065f, 0.42f, "REVERB", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", AccentGreen) { onChange(p.copy(mix = it)) }
        VerticalFader(0.528f, 0.60f, 0.065f, 0.42f, "SHORT DLY", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", AccentGoldBright) { onChange(p.copy(mix = it)) }
        VerticalFader(0.606f, 0.60f, 0.065f, 0.42f, "LONG DLY", p.tone, 0f..1f, "${(p.tone * 100).toInt()}%", AccentCyan) { onChange(p.copy(tone = it)) }
        VerticalFader(0.684f, 0.60f, 0.065f, 0.42f, "PITCH", p.drive, 0f..1f, "${(p.drive * 100).toInt()}%", Color(0xFFA855F7)) { onChange(p.copy(drive = it)) }
        VerticalFader(0.875f, 0.65f, 0.075f, 0.44f, "OUTPUT", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", AccentGreen) { onChange(p.copy(mix = it)) }
    }
}

@Composable
fun PhotoVoxPro(
    p: GrandCompressorParams,
    grDb: Float,
    outLevel: Float,
    onChange: (GrandCompressorParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_vox_pro,
        brandTitle = "VOX PRO",
        brandSubtitle = "4-LANE CONSOLE",
        enabled = p.enabled,
        accentColor = AccentCyan,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Hotspot(0.91f, 0.06f, 0.11f, 0.07f, "BYPASS", !p.enabled, AccentCyan) { onChange(p.copy(enabled = !p.enabled)) }
        // DYNAMICS lane
        VerticalFader(0.055f, 0.70f, 0.05f, 0.40f, "GATE", p.scHpfAmt, 0f..1f, "${(p.scHpfAmt * 100).toInt()}%", Color(0xFFF472B6)) { onChange(p.copy(scHpfAmt = it)) }
        Knob(0.19f, 0.56f, 0.14f, "COMP", p.thresholdDb, -40f..0f, "${p.thresholdDb.toInt()}dB", Color(0xFFF472B6), -19f, capScale = 0.78f) { onChange(p.copy(thresholdDb = it)) }
        Knob(0.19f, 0.78f, 0.14f, "RATIO", p.ratio, 1.5f..12f, "${String.format("%.1f", p.ratio)}:1", Color(0xFFF472B6), 4.2f, capScale = 0.78f) { onChange(p.copy(ratio = it)) }
        // TONE lane
        VerticalFader(0.32f, 0.70f, 0.05f, 0.22f, "LOW", p.warmth, 0f..1f, "${(p.warmth * 100).toInt()}%", AccentCyan) { onChange(p.copy(warmth = it)) }
        VerticalFader(0.40f, 0.70f, 0.05f, 0.22f, "MID", p.scHpfAmt, 0f..1f, "${(p.scHpfAmt * 100).toInt()}%", AccentCyan) { onChange(p.copy(scHpfAmt = it)) }
        VerticalFader(0.46f, 0.70f, 0.05f, 0.22f, "HIGH", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", AccentCyan) { onChange(p.copy(mix = it)) }
        // SPACE lane
        Knob(0.58f, 0.68f, 0.13f, "ATTACK", p.attackMs, 1f..60f, "${p.attackMs.toInt()}ms", Color(0xFFA855F7), 8f, capScale = 0.78f) { onChange(p.copy(attackMs = it)) }
        Knob(0.70f, 0.68f, 0.13f, "RELEASE", p.releaseMs, 20f..500f, "${p.releaseMs.toInt()}ms", Color(0xFFA855F7), 120f, capScale = 0.78f) { onChange(p.copy(releaseMs = it)) }
        // SFX lane
        Knob(0.86f, 0.56f, 0.16f, "MAKEUP", p.makeupDb, 0f..12f, "+${String.format("%.1f", p.makeupDb)}dB", AccentGoldBright, 4f, capScale = 0.78f) { onChange(p.copy(makeupDb = it)) }
        Knob(0.86f, 0.80f, 0.16f, "MIX", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", AccentGoldBright, 1.0f, capScale = 0.78f) { onChange(p.copy(mix = it)) }
        LivePill(0.11f, 0.96f, String.format("GR -%.1fdB", abs(grDb)), Color(0xFFF472B6))
    }
}

@Composable
fun PhotoHDelay(
    p: HDelayParams,
    outLevel: Float,
    onChange: (HDelayParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var lastTap by remember { mutableLongStateOf(0L) }
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_h_delay,
        brandTitle = "H-DELAY",
        brandSubtitle = "ANALOG HYBRID",
        enabled = p.enabled,
        accentColor = Color(0xFFFF8F00),
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        // Real digital amber ms readout blended seamlessly into the orange LCD window!
        LivePill(0.490f, 0.400f, "${p.timeMs.toInt().toString().padStart(4, '0')} ms", Color(0xFFFFA832), Color(0xF5180A00), fontSizeSp = 17)
        Hotspot(0.163f, 0.402f, 0.105f, 0.18f, "TAP", false, Color(0xFFFF8F00), statusText = "TAPPED") {
            val now = System.currentTimeMillis()
            val d = (now - lastTap).toFloat()
            if (lastTap > 0 && d in 100f..1400f) onChange(p.copy(timeMs = d))
            lastTap = now
        }
        Hotspot(0.278f, 0.402f, 0.08f, 0.14f, "LoFi", p.highCutHz < 4000f, Color(0xFFFFB74D)) {
            onChange(p.copy(highCutHz = if (p.highCutHz < 4000f) 7200f else 2800f, lowCutHz = if (p.highCutHz < 4000f) 120f else 380f))
        }
        Knob(0.165f, 0.770f, 0.165f, "FEEDBACK", p.feedback, 0f..0.92f, "${(p.feedback * 100).toInt()}%", Color(0xFFFF8F00), 0.62f, capScale = 0.76f) { onChange(p.copy(feedback = it)) }
        Knob(0.302f, 0.770f, 0.135f, "MOD DEPTH", p.modDepth, 0f..1f, "${(p.modDepth * 100).toInt()}%", Color(0xFFFF8F00), 0.58f, capScale = 0.76f) { onChange(p.copy(modDepth = it)) }
        Knob(0.405f, 0.770f, 0.135f, "MOD RATE", p.modRate, 0.1f..5f, "${String.format("%.1f", p.modRate)}Hz", Color(0xFFFF8F00), 0.55f, capScale = 0.76f) { onChange(p.copy(modRate = it)) }
        Knob(0.542f, 0.770f, 0.135f, "HPASS", p.lowCutHz, 20f..800f, "${p.lowCutHz.toInt()}Hz", Color(0xFFFF8F00), 400f, capScale = 0.76f) { onChange(p.copy(lowCutHz = it)) }
        Knob(0.648f, 0.770f, 0.135f, "LPASS", p.highCutHz, 1200f..16000f, "${String.format("%.1f", p.highCutHz / 1000f)}k", Color(0xFFFF8F00), 8600f, capScale = 0.76f) { onChange(p.copy(highCutHz = it)) }
        Knob(0.785f, 0.770f, 0.135f, "DRY/WET", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", AccentGoldBright, 0.52f, capScale = 0.76f) { onChange(p.copy(mix = it)) }
        Knob(0.888f, 0.770f, 0.135f, "ANALOG", p.analog, 0f..1f, "${(p.analog * 100).toInt()}%", Color(0xFFFFB74D), 0.42f, capScale = 0.76f) { onChange(p.copy(analog = it)) }
    }
}

@Composable
fun PhotoGrandProReverb(
    p: StereoReverbParams,
    outLevel: Float,
    onChange: (StereoReverbParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_pro_reverb,
        brandTitle = "PRO REVERB",
        brandSubtitle = "CATHEDRAL HALL",
        enabled = p.enabled,
        accentColor = AccentGoldBright,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Hotspot(0.15f, 0.35f, 0.19f, 0.28f, "HALL", p.roomSize in 0.55f..0.80f, AccentGoldBright) { onChange(p.copy(enabled = true, roomSize = 0.70f, damping = 0.40f, mix = 0.35f)) }
        Hotspot(0.37f, 0.35f, 0.19f, 0.28f, "ROOM", p.roomSize < 0.45f, AccentGoldBright) { onChange(p.copy(enabled = true, roomSize = 0.35f, damping = 0.52f, mix = 0.22f)) }
        Hotspot(0.59f, 0.35f, 0.19f, 0.28f, "PLATE", p.damping < 0.28f, AccentGoldBright) { onChange(p.copy(enabled = true, roomSize = 0.58f, damping = 0.20f, mix = 0.30f)) }
        Hotspot(0.81f, 0.35f, 0.19f, 0.28f, "CATHEDRAL", p.roomSize > 0.85f, AccentGoldBright) { onChange(p.copy(enabled = true, roomSize = 0.92f, damping = 0.30f, mix = 0.42f)) }
        Knob(0.18f, 0.71f, 0.16f, "DECAY", p.roomSize, 0.08f..1f, "${String.format("%.1f", 0.3f + p.roomSize * 5.7f)}s", AccentGoldBright, 0.62f) { onChange(p.copy(roomSize = it)) }
        Knob(0.40f, 0.71f, 0.16f, "PRE-DELAY", p.preDelayMs, 0f..140f, "${p.preDelayMs.toInt()}ms", AccentGoldBright, 28f) { onChange(p.copy(preDelayMs = it)) }
        Knob(0.61f, 0.71f, 0.16f, "MIX", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", AccentGoldBright, 0.32f) { onChange(p.copy(mix = it)) }
        Knob(0.82f, 0.71f, 0.16f, "WIDTH", p.width, 0.2f..1.6f, "${(p.width * 100).toInt()}%", AccentGoldBright, 1.0f) { onChange(p.copy(width = it)) }
    }
}

@Composable
fun PhotoGrandProDelay(
    p: PingPongDelayParams,
    outLevel: Float,
    onChange: (PingPongDelayParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_pro_delay,
        brandTitle = "PRO DELAY",
        brandSubtitle = "COSMIC ECHO",
        enabled = p.enabled,
        accentColor = AccentCyan,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Knob(0.14f, 0.74f, 0.15f, "TIME", p.timeMs, 40f..1400f, "${p.timeMs.toInt()}ms", AccentCyan, 375f) { onChange(p.copy(timeMs = it)) }
        Knob(0.28f, 0.74f, 0.15f, "FEEDBACK", p.feedback, 0f..0.92f, "${(p.feedback * 100).toInt()}%", AccentCyan, 0.42f) { onChange(p.copy(feedback = it)) }
        Knob(0.42f, 0.74f, 0.15f, "MIX", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", AccentGoldBright, 0.30f) { onChange(p.copy(mix = it)) }
        Knob(0.68f, 0.74f, 0.14f, "TONE", p.tone, 0f..1f, "${(p.tone * 100).toInt()}%", AccentCyan, 0.6f) { onChange(p.copy(tone = it)) }
    }
}

@Composable
fun PhotoGrandVocalDouble(
    p: ChorusParams,
    outLevel: Float,
    onChange: (ChorusParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_vocal_double,
        brandTitle = "VOCAL DOUBLE",
        brandSubtitle = "MIRROR STEREO",
        enabled = p.enabled,
        accentColor = Color(0xFF4CF0D0),
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Knob(0.12f, 0.80f, 0.15f, "MIX", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", Color(0xFF4CF0D0), 0.35f) { onChange(p.copy(mix = it)) }
        Knob(0.27f, 0.80f, 0.15f, "RATE", p.rateHz, 0.1f..4f, "${String.format("%.1f", p.rateHz)}Hz", Color(0xFF4CF0D0), 0.85f) { onChange(p.copy(rateHz = it)) }
        Knob(0.42f, 0.80f, 0.15f, "DETUNE", p.depth, 0f..1f, "${(p.depth * 100).toInt()}%", AccentGoldBright, 0.45f) { onChange(p.copy(depth = it)) }
    }
}

@Composable
fun PhotoGrandEnsemble(
    p: ChorusEnsembleParams,
    outLevel: Float,
    onChange: (ChorusEnsembleParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_ensemble,
        brandTitle = "ENSEMBLE",
        brandSubtitle = "8-VOICE CHOIR",
        enabled = p.enabled,
        accentColor = AccentCyan,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Knob(0.12f, 0.80f, 0.15f, "VOICES", p.voices, 0.1f..1f, "${(2 + p.voices * 6).toInt()}", AccentGoldBright, 0.7f) { onChange(p.copy(voices = it)) }
        Knob(0.26f, 0.80f, 0.15f, "DETUNE", p.depth, 0f..1f, "${(p.depth * 100).toInt()}%", AccentCyan, 0.6f) { onChange(p.copy(depth = it)) }
        Knob(0.41f, 0.80f, 0.15f, "SPREAD", p.width, 0f..1f, "${(p.width * 100).toInt()}%", AccentCyan, 0.8f) { onChange(p.copy(width = it)) }
        Knob(0.92f, 0.80f, 0.14f, "MIX", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", AccentGoldBright, 0.4f) { onChange(p.copy(mix = it)) }
    }
}

@Composable
fun PhotoGrandFlanger(
    p: FlangerParams,
    outLevel: Float,
    onChange: (FlangerParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_flanger,
        brandTitle = "FLANGER",
        brandSubtitle = "NEON JET SWEEP",
        enabled = p.enabled,
        accentColor = Color(0xFFFF46D1),
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Knob(0.11f, 0.81f, 0.14f, "RATE", p.rateHz, 0.05f..4f, "${String.format("%.2f", p.rateHz)}Hz", Color(0xFFFF46D1), 0.35f) { onChange(p.copy(rateHz = it)) }
        Knob(0.25f, 0.81f, 0.14f, "DEPTH", p.depth, 0f..1f, "${(p.depth * 100).toInt()}%", AccentCyan, 0.6f) { onChange(p.copy(depth = it)) }
        Knob(0.39f, 0.81f, 0.14f, "FEEDBACK", p.feedback, 0f..0.95f, "${(p.feedback * 100).toInt()}%", Color(0xFFFF46D1), 0.5f) { onChange(p.copy(feedback = it)) }
        Knob(0.56f, 0.81f, 0.12f, "MIX", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", AccentGoldBright, 0.35f) { onChange(p.copy(mix = it)) }
    }
}

@Composable
fun PhotoGrandPhaser(
    p: PhaserParams,
    outLevel: Float,
    onChange: (PhaserParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_phaser,
        brandTitle = "PHASER",
        brandSubtitle = "COSMIC VORTEX",
        enabled = p.enabled,
        accentColor = AccentCyan,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Knob(0.12f, 0.80f, 0.15f, "RATE", p.rateHz, 0.05f..4f, "${String.format("%.2f", p.rateHz)}Hz", AccentCyan, 0.4f) { onChange(p.copy(rateHz = it)) }
        Knob(0.27f, 0.80f, 0.15f, "DEPTH", p.depth, 0f..1f, "${(p.depth * 100).toInt()}%", AccentCyan, 0.65f) { onChange(p.copy(depth = it)) }
        Knob(0.41f, 0.80f, 0.15f, "FEEDBACK", p.feedback, 0f..0.92f, "${(p.feedback * 100).toInt()}%", AccentGoldBright, 0.45f) { onChange(p.copy(feedback = it)) }
        Knob(0.60f, 0.80f, 0.13f, "MIX", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", AccentGreen, 0.4f) { onChange(p.copy(mix = it)) }
    }
}

@Composable
fun PhotoGrandTremolo(
    p: TremoloParams,
    outLevel: Float,
    onChange: (TremoloParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_tremolo,
        brandTitle = "TREMOLO",
        brandSubtitle = "NEON PULSE",
        enabled = p.enabled,
        accentColor = Color(0xFF8CFF24),
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Knob(0.11f, 0.80f, 0.15f, "RATE", p.rateHz, 0.4f..14f, "${String.format("%.1f", p.rateHz)}Hz", Color(0xFF8CFF24), 4.2f) { onChange(p.copy(rateHz = it)) }
        Knob(0.26f, 0.80f, 0.15f, "DEPTH", p.depth, 0f..1f, "${(p.depth * 100).toInt()}%", Color(0xFF8CFF24), 0.55f) { onChange(p.copy(depth = it)) }
        Knob(0.41f, 0.80f, 0.15f, "PHASE", p.stereoPhase, 0f..1f, "${(p.stereoPhase * 180).toInt()}°", AccentGoldBright, 0.5f) { onChange(p.copy(stereoPhase = it)) }
    }
}

@Composable
fun PhotoGrandDistortion(
    p: GuitarAmpParams,
    outLevel: Float,
    onChange: (GuitarAmpParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_distortion,
        brandTitle = "DISTORTION",
        brandSubtitle = "MOLTEN DRIVE",
        enabled = p.enabled,
        accentColor = Color(0xFFFF6D00),
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Knob(0.11f, 0.58f, 0.15f, "DRIVE", p.gain, 0f..1f, "${(p.gain * 100).toInt()}%", Color(0xFFFF6D00), 0.55f) { onChange(p.copy(gain = it)) }
        Knob(0.24f, 0.58f, 0.15f, "TONE", p.mid, 0f..1f, "${(p.mid * 100).toInt()}%", Color(0xFFFF6D00), 0.5f) { onChange(p.copy(mid = it)) }
        Knob(0.37f, 0.58f, 0.15f, "MIX", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", AccentGoldBright, 0.8f) { onChange(p.copy(mix = it)) }
        Knob(0.50f, 0.58f, 0.15f, "CABINET", p.cabinet, 0f..1f, "${(p.cabinet * 100).toInt()}%", Color(0xFFFF6D00), 0.7f) { onChange(p.copy(cabinet = it)) }
        HorizontalSlider(0.24f, 0.80f, 0.22f, 0.08f, "BASS", p.bass, 0f..1f, "${(p.bass * 100).toInt()}%", Color(0xFFFF6D00)) { onChange(p.copy(bass = it)) }
        HorizontalSlider(0.56f, 0.80f, 0.22f, 0.08f, "TREBLE", p.treble, 0f..1f, "${(p.treble * 100).toInt()}%", Color(0xFFFF6D00)) { onChange(p.copy(treble = it)) }
    }
}

@Composable
fun PhotoGrandTelephone(
    p: TelephoneParams,
    outLevel: Float,
    onChange: (TelephoneParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_telephone,
        brandTitle = "TELEPHONE",
        brandSubtitle = "RETRO ROTARY",
        enabled = p.enabled,
        accentColor = AccentGoldBright,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Knob(0.11f, 0.81f, 0.15f, "LOW CUT", p.lowCutHz, 200f..1200f, "${p.lowCutHz.toInt()}Hz", AccentGoldBright, 450f) { onChange(p.copy(lowCutHz = it)) }
        Knob(0.27f, 0.81f, 0.15f, "GRIT", p.grit, 0f..1f, "${(p.grit * 100).toInt()}%", AccentGoldBright, 0.35f) { onChange(p.copy(grit = it)) }
        Knob(0.43f, 0.81f, 0.15f, "MIX", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", AccentGoldBright, 1.0f) { onChange(p.copy(mix = it)) }
    }
}

@Composable
fun PhotoGrandUnderwater(
    p: UnderwaterParams,
    outLevel: Float,
    onChange: (UnderwaterParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_underwater,
        brandTitle = "UNDERWATER",
        brandSubtitle = "DEEP OCEAN",
        enabled = p.enabled,
        accentColor = AccentCyan,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Knob(0.11f, 0.81f, 0.15f, "CUTOFF", p.cutoffHz, 120f..2200f, "${p.cutoffHz.toInt()}Hz", AccentCyan, 520f) { onChange(p.copy(cutoffHz = it)) }
        Knob(0.26f, 0.81f, 0.15f, "RESONANCE", p.resonance, 0f..0.95f, "${(p.resonance * 100).toInt()}%", AccentCyan, 0.45f) { onChange(p.copy(resonance = it)) }
        Knob(0.41f, 0.81f, 0.15f, "WOBBLE", p.wobble, 0f..1f, "${(p.wobble * 100).toInt()}%", AccentCyan, 0.3f) { onChange(p.copy(wobble = it)) }
        Knob(0.56f, 0.81f, 0.13f, "MIX", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", AccentGoldBright, 1.0f) { onChange(p.copy(mix = it)) }
    }
}

@Composable
fun PhotoGrandVintage(
    p: VintageParams,
    outLevel: Float,
    onChange: (VintageParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_vintage,
        brandTitle = "VINTAGE",
        brandSubtitle = "EST. 1968 VINYL",
        enabled = p.enabled,
        accentColor = AccentAmber,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Knob(0.11f, 0.80f, 0.15f, "WARMTH", p.warmth, 0f..1f, "${(p.warmth * 100).toInt()}%", AccentAmber, 0.55f) { onChange(p.copy(warmth = it)) }
        Knob(0.26f, 0.80f, 0.15f, "WOBBLE", p.wowFlutter, 0f..1f, "${(p.wowFlutter * 100).toInt()}%", AccentAmber, 0.30f) { onChange(p.copy(wowFlutter = it)) }
        Knob(0.41f, 0.80f, 0.15f, "CRACKLE", p.hiss, 0f..1f, "${(p.hiss * 100).toInt()}%", AccentAmber, 0.12f) { onChange(p.copy(hiss = it)) }
        Knob(0.56f, 0.80f, 0.13f, "MIX", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", AccentGoldBright, 0.65f) { onChange(p.copy(mix = it)) }
    }
}

@Composable
fun PhotoGrandPhilter(
    p: LovePhilterParams,
    outLevel: Float,
    onChange: (LovePhilterParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_philter,
        brandTitle = "PHILTER",
        brandSubtitle = "COSMIC SWIRL",
        enabled = p.enabled,
        accentColor = Color(0xFFA855F7),
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Knob(0.12f, 0.80f, 0.15f, "LFO RATE", p.lfoRateHz, 0.1f..8f, "${String.format("%.1f", p.lfoRateHz)}Hz", Color(0xFF8CFF24), 1.8f) { onChange(p.copy(lfoRateHz = it)) }
        Knob(0.27f, 0.80f, 0.15f, "CUTOFF", p.cutoff, 0.05f..1f, "${(120f + p.cutoff * 11880f).toInt()}Hz", Color(0xFFA855F7), 0.58f) { onChange(p.copy(cutoff = it)) }
        Knob(0.42f, 0.80f, 0.15f, "RESONANCE", p.resonance, 0f..0.95f, "${(p.resonance * 100).toInt()}%", Color(0xFF8CFF24), 0.42f) { onChange(p.copy(resonance = it)) }
    }
}

@Composable
fun PhotoGrandConvolverb(
    p: Reeverb2Params,
    outLevel: Float,
    onChange: (Reeverb2Params) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_convolverb,
        brandTitle = "CONVOLVERB",
        brandSubtitle = "IR CAVERN",
        enabled = p.enabled,
        accentColor = AccentCyan,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Hotspot(0.15f, 0.25f, 0.19f, 0.22f, "CATHEDRAL", p.size > 0.85f, AccentCyan) { onChange(p.copy(enabled = true, size = 0.92f, decay = 0.82f, wet = 0.42f)) }
        Hotspot(0.36f, 0.25f, 0.19f, 0.22f, "CAVE", p.size in 0.65f..0.85f, AccentCyan) { onChange(p.copy(enabled = true, size = 0.78f, decay = 0.72f, damping = 0.55f, wet = 0.36f)) }
        Hotspot(0.57f, 0.25f, 0.19f, 0.22f, "STUDIO", p.size < 0.45f, AccentCyan) { onChange(p.copy(enabled = true, size = 0.36f, decay = 0.28f, wet = 0.22f)) }
        Hotspot(0.78f, 0.25f, 0.19f, 0.22f, "TUNNEL", p.damping < 0.25f, AccentCyan) { onChange(p.copy(enabled = true, size = 0.68f, decay = 0.75f, damping = 0.18f, wet = 0.38f)) }
        Knob(0.11f, 0.80f, 0.14f, "DECAY", p.decay, 0.1f..1f, "${String.format("%.1f", 0.3f + p.decay * 5.7f)}s", AccentCyan, 0.58f) { onChange(p.copy(decay = it)) }
        Knob(0.28f, 0.80f, 0.14f, "PRE-DELAY", p.preDelayMs, 0f..140f, "${p.preDelayMs.toInt()}ms", AccentCyan, 24f) { onChange(p.copy(preDelayMs = it)) }
        Knob(0.45f, 0.80f, 0.14f, "MIX", p.wet, 0f..1f, "${(p.wet * 100).toInt()}%", AccentGoldBright, 0.38f) { onChange(p.copy(wet = it)) }
    }
}

@Composable
fun PhotoGrandStereo(
    p: StereoWidthParams,
    outLevel: Float,
    onChange: (StereoWidthParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_stereo,
        brandTitle = "GRAND STEREO",
        brandSubtitle = "HALL IMAGER",
        enabled = p.enabled,
        accentColor = AccentGoldBright,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        HorizontalSlider(0.16f, 0.69f, 0.20f, 0.08f, "WIDTH", p.highWidth, 0f..2f, "${(p.highWidth * 100).toInt()}%", AccentGoldBright) { onChange(p.copy(highWidth = it, midWidth = (it * 0.78f).coerceIn(0f, 1.8f))) }
        Knob(0.36f, 0.73f, 0.12f, "LOW WIDTH", p.lowWidth, 0f..1.4f, "${(p.lowWidth * 100).toInt()}%", AccentGoldBright, 0.4f) { onChange(p.copy(lowWidth = it)) }
        Knob(0.49f, 0.73f, 0.12f, "HAAS ms", p.delayMs, 0f..35f, "${p.delayMs.toInt()}ms", AccentGreen, 12f) { onChange(p.copy(delayMs = it)) }
        Hotspot(0.55f, 0.92f, 0.16f, 0.08f, "BYPASS", !p.enabled, AccentGoldBright) { onChange(p.copy(enabled = !p.enabled)) }
    }
}

@Composable
fun PhotoGrandPingPong(
    p: StealthDelayParams,
    outLevel: Float,
    onChange: (StealthDelayParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_ping_pong,
        brandTitle = "PING PONG",
        brandSubtitle = "SOLAR / ICE",
        enabled = p.enabled,
        accentColor = AccentGoldBright,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Knob(0.11f, 0.80f, 0.15f, "TIME", p.timeMs, 40f..1400f, "${p.timeMs.toInt()}ms", AccentGoldBright, 360f) { onChange(p.copy(timeMs = it)) }
        Knob(0.26f, 0.80f, 0.15f, "FEEDBACK", p.feedback, 0f..0.92f, "${(p.feedback * 100).toInt()}%", AccentCyan, 0.45f) { onChange(p.copy(feedback = it)) }
        Knob(0.41f, 0.80f, 0.15f, "MIX", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", AccentGoldBright, 0.36f) { onChange(p.copy(mix = it)) }
        HorizontalSlider(0.60f, 0.81f, 0.18f, 0.08f, "WIDTH", p.width, 0f..1.4f, "${(p.width * 100).toInt()}%", AccentCyan) { onChange(p.copy(width = it)) }
    }
}

@Composable
fun PhotoGrandBassy(
    p: ThreeBandEqParams,
    outLevel: Float,
    onChange: (ThreeBandEqParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_bassy,
        brandTitle = "GRAND BASSY",
        brandSubtitle = "SUB BOOSTER",
        enabled = p.enabled,
        accentColor = Color(0xFF3396FF),
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Knob(0.09f, 0.25f, 0.12f, "BASS BOOST", p.lowGainDb, -12f..15f, String.format("%+.1fdB", p.lowGainDb), Color(0xFF3396FF), 0f) { onChange(p.copy(lowGainDb = it)) }
        Knob(0.09f, 0.45f, 0.12f, "MID FREQ", p.midFreqHz, 200f..4000f, "${p.midFreqHz.toInt()}Hz", AccentGoldBright, 1200f) { onChange(p.copy(midFreqHz = it)) }
        Knob(0.09f, 0.65f, 0.12f, "PUNCH", p.midGainDb, -12f..12f, String.format("%+.1fdB", p.midGainDb), Color(0xFF3396FF), 0f) { onChange(p.copy(midGainDb = it)) }
        Knob(0.91f, 0.25f, 0.12f, "HARMONIC", p.highGainDb, -12f..12f, String.format("%+.1fdB", p.highGainDb), AccentGoldBright, 0f) { onChange(p.copy(highGainDb = it)) }
    }
}

@Composable
fun PhotoGrandPunchy(
    p: OneKnobPunchyParams,
    outLevel: Float,
    onChange: (OneKnobPunchyParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_punchy,
        brandTitle = "GRAND PUNCHY",
        brandSubtitle = "IMPACT RING",
        enabled = p.enabled,
        accentColor = Color(0xFFFF5722),
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Knob(0.14f, 0.79f, 0.17f, "PUNCH", p.punch, 0f..1f, "${(p.punch * 100).toInt()}%", Color(0xFFFF6D00), 0.45f) { onChange(p.copy(punch = it)) }
        Hotspot(0.72f, 0.80f, 0.08f, 0.09f, "KICK", p.punch > 0.65f, Color(0xFFFF6D00)) { onChange(p.copy(enabled = true, punch = 0.75f)) }
        Hotspot(0.82f, 0.80f, 0.08f, 0.09f, "VOCAL", p.punch in 0.35f..0.65f, AccentGoldBright) { onChange(p.copy(enabled = true, punch = 0.45f)) }
        Hotspot(0.92f, 0.80f, 0.08f, 0.09f, "DRUMS", p.punch > 0.8f, AccentRed) { onChange(p.copy(enabled = true, punch = 0.85f)) }
    }
}

@Composable
fun PhotoGrandDriver(p: OneKnobParams, outLevel: Float, onChange: (OneKnobParams) -> Unit, modifier: Modifier = Modifier) {
    PhotoSkinPluginShell(R.drawable.fx_grand_driver, "GRAND DRIVER", "TURBO DRIVE", p.enabled, Color(0xFFFF3636), { onChange(p.copy(enabled = !p.enabled)) }, outLevel = outLevel, modifier = modifier) {
        Knob(0.09f, 0.28f, 0.14f, "DRIVE", p.amount, 0f..1f, "${(p.amount * 100).toInt()}%", Color(0xFFFF3636), 0.5f) { onChange(p.copy(amount = it)) }
        Knob(0.28f, 0.42f, 0.22f, "SPEED", p.amount, 0f..1f, "${(p.amount * 100).toInt()}%", AccentGoldBright, 0.5f) { onChange(p.copy(amount = it)) }
    }
}

@Composable
fun PhotoGrandFilter(p: LovePhilterParams, outLevel: Float, onChange: (LovePhilterParams) -> Unit, modifier: Modifier = Modifier) {
    PhotoSkinPluginShell(R.drawable.fx_grand_filter, "GRAND FILTER", "GOLDEN SWEEP", p.enabled, Color(0xFFFFD83B), { onChange(p.copy(enabled = !p.enabled)) }, outLevel = outLevel, modifier = modifier) {
        Knob(0.11f, 0.80f, 0.15f, "CUTOFF", p.cutoff, 0.05f..1f, "${(120f + p.cutoff * 11880f).toInt()}Hz", Color(0xFFFFD83B), 0.58f) { onChange(p.copy(cutoff = it)) }
        Knob(0.26f, 0.80f, 0.15f, "RESONANCE", p.resonance, 0f..0.95f, "${(p.resonance * 100).toInt()}%", Color(0xFFFFD83B), 0.42f) { onChange(p.copy(resonance = it)) }
        Knob(0.41f, 0.80f, 0.15f, "DRIVE", p.drive, 0f..1f, "${(p.drive * 100).toInt()}%", Color(0xFFFFD83B), 0.2f) { onChange(p.copy(drive = it)) }
        Hotspot(0.62f, 0.84f, 0.11f, 0.09f, "LOW PASS", p.mode == 0, Color(0xFFFFD83B)) { onChange(p.copy(mode = 0)) }
        Hotspot(0.75f, 0.84f, 0.11f, 0.09f, "HIGH PASS", p.mode == 2, Color(0xFFFFD83B)) { onChange(p.copy(mode = 2)) }
        Hotspot(0.89f, 0.84f, 0.11f, 0.09f, "BAND PASS", p.mode == 1, Color(0xFFFFD83B)) { onChange(p.copy(mode = 1)) }
    }
}

@Composable
fun PhotoGrandLouder(p: OneKnobParams, outLevel: Float, onChange: (OneKnobParams) -> Unit, modifier: Modifier = Modifier) {
    PhotoSkinPluginShell(R.drawable.fx_grand_louder, "GRAND LOUDER", "LOUDNESS MAX", p.enabled, Color(0xFFFFAE2B), { onChange(p.copy(enabled = !p.enabled)) }, outLevel = outLevel, modifier = modifier) {
        Knob(0.11f, 0.31f, 0.15f, "LOUDNESS", p.amount, 0f..1f, "${(p.amount * 100).toInt()}%", Color(0xFFFFAE2B), 0.5f) { onChange(p.copy(amount = it)) }
        Knob(0.11f, 0.55f, 0.15f, "PUNCH", p.amount, 0f..1f, "${(p.amount * 100).toInt()}%", AccentGoldBright, 0.5f) { onChange(p.copy(amount = it)) }
    }
}

@Composable
fun PhotoGrandBrighter(amount: Float, enabled: Boolean, outLevel: Float, onAmountChange: (Float) -> Unit, onToggleEnabled: () -> Unit, modifier: Modifier = Modifier) {
    PhotoSkinPluginShell(R.drawable.fx_grand_brighter, "BRIGHTER", "SOLAR AIR", enabled, AccentGoldBright, onToggleEnabled, outLevel = outLevel, modifier = modifier) {
        Knob(0.12f, 0.80f, 0.16f, "BRIGHTNESS", amount, 0f..1f, "${(amount * 100).toInt()}%", AccentGoldBright, 0.5f) { onAmountChange(it) }
        Knob(0.27f, 0.80f, 0.16f, "AIR", amount, 0f..1f, "${(amount * 100).toInt()}%", AccentGoldBright, 0.5f) { onAmountChange(it) }
        Knob(0.42f, 0.80f, 0.16f, "SHINE", amount, 0f..1f, "${(amount * 100).toInt()}%", AccentGoldBright, 0.5f) { onAmountChange(it) }
    }
}

@Composable
fun PhotoGrandShimmer(p: GrandReverbParams, outLevel: Float, onChange: (GrandReverbParams) -> Unit, modifier: Modifier = Modifier) {
    PhotoSkinPluginShell(R.drawable.fx_grand_shimmer, "SHIMMER", "CRYSTAL HALO", p.enabled, AccentCyan, { onChange(p.copy(enabled = !p.enabled)) }, outLevel = outLevel, modifier = modifier) {
        Knob(0.11f, 0.80f, 0.15f, "SHIMMER", p.shimmer, 0f..1f, "${(p.shimmer * 100).toInt()}%", AccentCyan, 0.35f) { onChange(p.copy(shimmer = it)) }
        Knob(0.26f, 0.80f, 0.15f, "DECAY", p.decay, 0.1f..1f, "${String.format("%.1f", 0.5f + p.decay * 6.5f)}s", AccentCyan, 0.78f) { onChange(p.copy(decay = it)) }
        Knob(0.41f, 0.80f, 0.15f, "MIX", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", AccentGoldBright, 0.42f) { onChange(p.copy(mix = it)) }
    }
}

@Composable
fun PhotoGrandGain(p: OneKnobParams, outLevel: Float, onChange: (OneKnobParams) -> Unit, modifier: Modifier = Modifier) {
    PhotoSkinPluginShell(R.drawable.fx_grand_gain, "GRAND GAIN", "PEARL TRIM", p.enabled, AccentGoldBright, { onChange(p.copy(enabled = !p.enabled)) }, outLevel = outLevel, modifier = modifier) {
        val db = (p.amount - 0.5f) * 24f
        Knob(0.495f, 0.43f, 0.34f, "GAIN", p.amount, 0f..1f, String.format("%+.1fdB", db), AccentGoldBright, 0.5f) { onChange(p.copy(amount = it)) }
        LivePill(0.495f, 0.71f, String.format("%+.1f dB", db), Color(0xFF423010), Color(0xDDFFF5DF), fontSizeSp = 11)
        Hotspot(0.57f, 0.87f, 0.16f, 0.08f, "BYPASS", !p.enabled, AccentGoldBright) { onChange(p.copy(enabled = !p.enabled)) }
    }
}

@Composable
fun PhotoGrandAdlib(p: OneKnobParams, outLevel: Float, onChange: (OneKnobParams) -> Unit, modifier: Modifier = Modifier) {
    PhotoSkinPluginShell(R.drawable.fx_grand_adlib, "AD-LIB FX", "URBAN HYPE", p.enabled, Color(0xFFFF7A28), { onChange(p.copy(enabled = !p.enabled)) }, outLevel = outLevel, modifier = modifier) {
        Knob(0.11f, 0.81f, 0.15f, "AD-LIB LEVEL", p.amount, 0f..1f, "${(p.amount * 100).toInt()}%", Color(0xFFFF7A28), 0.5f) { onChange(p.copy(amount = it)) }
        Knob(0.26f, 0.81f, 0.15f, "ECHO", p.amount, 0f..1f, "${(p.amount * 100).toInt()}%", AccentGoldBright, 0.5f) { onChange(p.copy(amount = it)) }
        Knob(0.41f, 0.81f, 0.15f, "PUNCH", p.amount, 0f..1f, "${(p.amount * 100).toInt()}%", AccentRed, 0.5f) { onChange(p.copy(amount = it)) }
    }
}

@Composable
fun PhotoGrandMultiFx(
    chain: TrackFxChain,
    outLevel: Float,
    onUpdateFx: ((TrackFxChain) -> TrackFxChain) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_multi_fx,
        brandTitle = "GMFX",
        brandSubtitle = "GRAND MULTI FX",
        enabled = true,
        accentColor = AccentGoldBright,
        onToggleEnabled = {},
        outLevel = outLevel,
        modifier = modifier
    ) {
        // 6 live toggle switches across the ivory signal chain
        Hotspot(0.12f, 0.34f, 0.12f, 0.24f, "TUNE", chain.grandTune.enabled, AccentGoldBright) { onUpdateFx { it.copy(grandTune = it.grandTune.copy(enabled = !it.grandTune.enabled)) } }
        Hotspot(0.27f, 0.34f, 0.12f, 0.24f, "GTE EQ", chain.tuneEq.enabled, AccentGoldBright) { onUpdateFx { it.copy(tuneEq = it.tuneEq.copy(enabled = !it.tuneEq.enabled)) } }
        Hotspot(0.42f, 0.34f, 0.12f, 0.24f, "COMP", chain.grandCompressor.enabled, AccentCyan) { onUpdateFx { it.copy(grandCompressor = it.grandCompressor.copy(enabled = !it.grandCompressor.enabled)) } }
        Hotspot(0.57f, 0.34f, 0.12f, 0.24f, "CHORUS", chain.grandChorus.enabled, Color(0xFFC084FC)) { onUpdateFx { it.copy(grandChorus = it.grandChorus.copy(enabled = !it.grandChorus.enabled)) } }
        Hotspot(0.72f, 0.34f, 0.12f, 0.24f, "REVERB", chain.grandReverb.enabled, Color(0xFFFF8F00)) { onUpdateFx { it.copy(grandReverb = it.grandReverb.copy(enabled = !it.grandReverb.enabled)) } }
        Hotspot(0.87f, 0.34f, 0.12f, 0.24f, "LIMITER", chain.grandLimiter.enabled, AccentRed) { onUpdateFx { it.copy(grandLimiter = it.grandLimiter.copy(enabled = !it.grandLimiter.enabled)) } }
        // Bottom Reverb deck knobs
        Knob(0.22f, 0.75f, 0.17f, "DECAY", chain.grandReverb.decay, 0.1f..1f, "${String.format("%.1f", 0.5f + chain.grandReverb.decay * 6.5f)}s", Color(0xFFFF8F00), 0.65f) { v -> onUpdateFx { it.copy(grandReverb = it.grandReverb.copy(decay = v)) } }
        Knob(0.42f, 0.75f, 0.17f, "MIX", chain.grandReverb.mix, 0f..1f, "${(chain.grandReverb.mix * 100).toInt()}%", Color(0xFFFF8F00), 0.35f) { v -> onUpdateFx { it.copy(grandReverb = it.grandReverb.copy(mix = v)) } }
        Knob(0.62f, 0.75f, 0.17f, "SIZE", chain.grandReverb.size, 0.1f..1f, "${(chain.grandReverb.size * 100).toInt()}%", Color(0xFFFF8F00), 0.8f) { v -> onUpdateFx { it.copy(grandReverb = it.grandReverb.copy(size = v)) } }
        Hotspot(0.92f, 0.06f, 0.10f, 0.07f, "CLOSE", false, AccentGoldBright) { onClose() }
    }
}

@Composable
fun PhotoGrandTunePro(
    p: GrandTuneParams,
    outLevel: Float,
    onChange: (GrandTuneParams) -> Unit,
    onAutoDetectKey: () -> Unit,
    onOpenTunePro: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_tune_pro,
        brandTitle = "GRAND TUNE",
        brandSubtitle = "AUTO-TUNE PRO",
        enabled = p.enabled,
        accentColor = AccentGoldBright,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Knob(
            fx = 0.200f,
            fy = 0.312f,
            sizeFrac = 0.195f,
            capScale = 0.80f,
            label = "RETUNE TIME",
            value = p.retuneTimeMs,
            valueRange = 0f..250f,
            displayValue = "${p.retuneTimeMs.toInt()}ms",
            accent = AccentGoldBright,
            defaultValue = 25f,
            centerText = "${p.retuneTimeMs.toInt()}",
            centerTextColor = Color(0xFFFFE599),
            centerBgColor = Color(0xFF14111D),
            centerDiskFrac = 0.64f
        ) { onChange(p.copy(retuneTimeMs = it)) }
        Knob(
            fx = 0.815f,
            fy = 0.312f,
            sizeFrac = 0.195f,
            capScale = 0.80f,
            label = "AMOUNT",
            value = p.retuneAmount,
            valueRange = 0f..1f,
            displayValue = "${(p.retuneAmount * 100).toInt()}%",
            accent = AccentGoldBright,
            defaultValue = 1.0f,
            centerText = "${(p.retuneAmount * 100).toInt()}",
            centerTextColor = Color(0xFFFFE599),
            centerBgColor = Color(0xFF14111D),
            centerDiskFrac = 0.64f
        ) { onChange(p.copy(retuneAmount = it)) }
        // 4 Vibrato knobs across the middle row — real caps rotate!
        Knob(0.236f, 0.490f, 0.105f, "DEPTH", p.vibratoDepth, 0f..100f, "${p.vibratoDepth.toInt()}%", AccentGoldBright, 0f, capScale = 0.78f) { onChange(p.copy(vibratoDepth = it)) }
        Knob(0.410f, 0.490f, 0.105f, "RATE", p.vibratoRate, 1f..12f, "${String.format("%.1f", p.vibratoRate)}Hz", AccentGoldBright, 5.0f, capScale = 0.78f) { onChange(p.copy(vibratoRate = it)) }
        Knob(0.592f, 0.490f, 0.105f, "PRE DELAY", p.vibratoPreDelayMs, 0f..2000f, "${p.vibratoPreDelayMs.toInt()}ms", AccentGoldBright, 1000f, capScale = 0.78f) { onChange(p.copy(vibratoPreDelayMs = it)) }
        Knob(0.775f, 0.490f, 0.105f, "RATE DELAY", p.vibratoRateDelayMs, 0f..1000f, "${p.vibratoRateDelayMs.toInt()}ms", AccentGoldBright, 0f, capScale = 0.78f) { onChange(p.copy(vibratoRateDelayMs = it)) }
        LivePill(0.500f, 0.390f, "${NOTE_NAMES[p.rootNote % 12]} ${p.scale.label}", AccentGoldBright, Color(0xD9161028), fontSizeSp = 11)
        Hotspot(0.125f, 0.805f, 0.15f, 0.11f, "DETECT KEY", false, AccentGoldBright, statusText = "SCANNING...") { onAutoDetectKey() }
        Hotspot(0.665f, 0.785f, 0.26f, 0.13f, "CLIP EDITOR", false, AccentGoldBright, statusText = "OPENING...") { onOpenTunePro(true) }
        Hotspot(0.892f, 0.810f, 0.11f, 0.10f, "AUTO KEY", p.autoDetect, AccentGreen) { onChange(p.copy(autoDetect = !p.autoDetect)) }
    }
}
