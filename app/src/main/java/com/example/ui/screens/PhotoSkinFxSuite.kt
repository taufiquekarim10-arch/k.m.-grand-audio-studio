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
 * Exact photorealistic FX Faceplates (Part 1: Grand Flagship, Vocal, EQ & Dynamics).
 * Every plugin renders the user's exact cropped reference artwork pixel-for-pixel
 * with transparent interactive DSP controls aligned directly over the painted controls.
 */
@Composable
fun PhotoGrandReverb(
    p: GrandReverbParams,
    outLevel: Float,
    onChange: (GrandReverbParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_reverb,
        brandTitle = "GRAND REVERB",
        brandSubtitle = "CATHEDRAL FDN",
        enabled = p.enabled,
        accentColor = AccentCyan,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Hotspot(0.675f, 0.068f, 0.11f, 0.07f, "FREEZE", p.freeze, AccentCyan) {
            onChange(p.copy(freeze = !p.freeze))
        }
        Hotspot(0.790f, 0.068f, 0.10f, 0.07f, "BYPASS", !p.enabled, AccentGoldBright) {
            onChange(p.copy(enabled = !p.enabled))
        }
        // Center glowing Decay dial — outer ring spins, center readout stays upright & live!
        val decaySec = "${String.format("%.1f", 0.5f + p.decay * 6.5f)}s"
        Knob(
            fx = 0.502f,
            fy = 0.535f,
            sizeFrac = 0.27f,
            capScale = 0.80f,
            label = "DECAY",
            value = p.decay,
            valueRange = 0.08f..1.0f,
            displayValue = decaySec,
            accent = AccentGoldBright,
            defaultValue = 0.57f,
            centerText = decaySec,
            centerTextColor = Color(0xFFFFD875),
            centerBgColor = Color(0xFF0E1319),
            centerDiskFrac = 0.64f
        ) {
            onChange(p.copy(decay = it))
        }
        // Bottom row 6 knobs — real knob caps rotate cleanly inside their painted rings!
        Knob(0.100f, 0.792f, 0.135f, "PRE-DELAY", p.preDelayMs, 0f..140f, "${p.preDelayMs.toInt()}ms", AccentCyan, 35f, capScale = 0.78f) { onChange(p.copy(preDelayMs = it)) }
        Knob(0.205f, 0.792f, 0.135f, "SIZE", p.size, 0.1f..1f, "${(p.size * 100).toInt()}%", AccentCyan, 0.80f, capScale = 0.78f) { onChange(p.copy(size = it)) }
        Knob(0.310f, 0.792f, 0.135f, "DIFFUSION", p.width, 0.4f..1.6f, "${(p.width * 100).toInt()}%", AccentCyan, 0.90f, capScale = 0.78f) { onChange(p.copy(width = it)) }
        Knob(0.415f, 0.792f, 0.135f, "DAMPING", p.damping, 0f..1f, "${(p.damping * 100).toInt()}%", AccentCyan, 0.40f, capScale = 0.78f) { onChange(p.copy(damping = it)) }
        Knob(0.518f, 0.792f, 0.135f, "MODULATION", p.modulation, 0f..1f, "${(p.modulation * 100).toInt()}%", AccentCyan, 0.25f, capScale = 0.78f) { onChange(p.copy(modulation = it)) }
        Knob(0.625f, 0.792f, 0.135f, "MIX", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", AccentGoldBright, 0.35f, capScale = 0.78f) { onChange(p.copy(mix = it)) }
        HorizontalSlider(0.757f, 0.835f, 0.11f, 0.08f, "LOW CUT", p.lowCutHz, 20f..600f, "${p.lowCutHz.toInt()}Hz", AccentCyan) { onChange(p.copy(lowCutHz = it)) }
        HorizontalSlider(0.892f, 0.835f, 0.11f, 0.08f, "HIGH CUT", p.highCutHz, 2500f..18000f, "${String.format("%.1f", p.highCutHz / 1000f)}k", AccentCyan) { onChange(p.copy(highCutHz = it)) }
        // Space presets along bottom
        Hotspot(0.280f, 0.960f, 0.095f, 0.065f, "HALL", p.size in 0.75f..0.88f, AccentGoldBright) { onChange(p.copy(enabled = true, size = 0.82f, decay = 0.62f, mix = 0.36f)) }
        Hotspot(0.388f, 0.960f, 0.095f, 0.065f, "CHURCH", p.size > 0.88f && p.decay > 0.78f, AccentCyan) { onChange(p.copy(enabled = true, size = 0.92f, decay = 0.86f, mix = 0.42f)) }
        Hotspot(0.492f, 0.960f, 0.095f, 0.065f, "ROOM", p.size < 0.50f, AccentCyan) { onChange(p.copy(enabled = true, size = 0.42f, decay = 0.32f, mix = 0.24f)) }
        Hotspot(0.594f, 0.960f, 0.095f, 0.065f, "PLATE", p.damping < 0.3f && p.size in 0.5f..0.75f, AccentCyan) { onChange(p.copy(enabled = true, size = 0.65f, decay = 0.56f, damping = 0.22f, mix = 0.32f)) }
        Hotspot(0.708f, 0.960f, 0.105f, 0.065f, "STADIUM", p.decay > 0.90f, AccentCyan) { onChange(p.copy(enabled = true, size = 0.98f, decay = 0.95f, mix = 0.48f)) }
    }
}

@Composable
fun PhotoGrandDelay(
    p: GrandDelayParams,
    outLevel: Float,
    onChange: (GrandDelayParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_delay,
        brandTitle = "GRAND DELAY",
        brandSubtitle = "DUAL PING-PONG",
        enabled = p.enabled,
        accentColor = AccentGoldBright,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        val msText = "${p.timeLMs.toInt()}ms"
        Knob(
            fx = 0.500f,
            fy = 0.495f,
            sizeFrac = 0.26f,
            capScale = 0.80f,
            label = "TIME",
            value = p.timeLMs,
            valueRange = 40f..1400f,
            displayValue = msText,
            accent = AccentGoldBright,
            defaultValue = 375f,
            centerText = msText,
            centerTextColor = Color(0xFFFFE599),
            centerBgColor = Color(0xFF0A1412),
            centerDiskFrac = 0.66f
        ) {
            onChange(p.copy(timeLMs = it, timeRMs = (it * 1.33f).coerceAtMost(1500f)))
        }
        Knob(0.103f, 0.705f, 0.145f, "FEEDBACK", p.feedback, 0f..0.92f, "${(p.feedback * 100).toInt()}%", AccentGoldBright, 0.45f, capScale = 0.78f) { onChange(p.copy(feedback = it)) }
        Knob(0.208f, 0.705f, 0.145f, "MIX", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", AccentGreen, 0.30f, capScale = 0.78f) { onChange(p.copy(mix = it)) }
        Knob(0.313f, 0.705f, 0.145f, "MOD", p.modDepth, 0f..1f, "${(p.modDepth * 100).toInt()}%", AccentCyan, 0.30f, capScale = 0.78f) { onChange(p.copy(modDepth = it)) }
        Hotspot(0.422f, 0.735f, 0.10f, 0.08f, "PING PONG", p.pingPong, AccentGoldBright) { onChange(p.copy(pingPong = !p.pingPong)) }
        var lastTap by remember { mutableLongStateOf(0L) }
        Hotspot(0.622f, 0.735f, 0.11f, 0.16f, "TAP TEMPO", false, AccentGoldBright, statusText = "TAPPED") {
            val now = System.currentTimeMillis()
            val dt = (now - lastTap).toFloat()
            if (lastTap > 0 && dt in 120f..1350f) onChange(p.copy(timeLMs = dt, timeRMs = (dt * 1.33f).coerceAtMost(1500f)))
            lastTap = now
        }
        HorizontalSlider(0.760f, 0.745f, 0.11f, 0.08f, "LOW CUT", p.lowCutHz, 20f..800f, "${p.lowCutHz.toInt()}Hz", AccentGoldBright) { onChange(p.copy(lowCutHz = it)) }
        HorizontalSlider(0.895f, 0.745f, 0.11f, 0.08f, "HIGH CUT", p.highCutHz, 1200f..16000f, "${String.format("%.1f", p.highCutHz / 1000f)}k", AccentGoldBright) { onChange(p.copy(highCutHz = it)) }
        Hotspot(0.300f, 0.968f, 0.12f, 0.065f, "STEREO", !p.pingPong, AccentGreen) { onChange(p.copy(pingPong = false)) }
        Hotspot(0.432f, 0.968f, 0.12f, 0.065f, "PING PONG", p.pingPong, AccentGoldBright) { onChange(p.copy(pingPong = true)) }
        Hotspot(0.562f, 0.968f, 0.11f, 0.065f, "DOTTED", abs(p.timeLMs - 375f) < 15f, AccentGoldBright) { onChange(p.copy(timeLMs = 375f, timeRMs = 500f)) }
        Hotspot(0.692f, 0.968f, 0.11f, 0.065f, "TRIPLET", abs(p.timeLMs - 166f) < 15f, AccentGoldBright) { onChange(p.copy(timeLMs = 166f, timeRMs = 250f)) }
    }
}

@Composable
fun PhotoGrandGraphicEq(
    p: GrandEqParams,
    outLevel: Float,
    onChange: (GrandEqParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_graphic_eq,
        brandTitle = "GGE",
        brandSubtitle = "GRAPHIC EQ",
        enabled = p.enabled,
        accentColor = AccentGoldBright,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Hotspot(0.68f, 0.07f, 0.11f, 0.07f, "EQ ON", p.enabled, AccentGoldBright) { onChange(p.copy(enabled = !p.enabled)) }
        Hotspot(0.81f, 0.07f, 0.10f, 0.07f, "BYPASS", !p.enabled, AccentGoldBright) { onChange(p.copy(enabled = !p.enabled)) }
        // Curve presets
        Hotspot(0.06f, 0.625f, 0.08f, 0.06f, "FLAT", false, AccentGoldBright) { onChange(p.copy(lowDb = 0f, lowMidDb = 0f, midDb = 0f, highMidDb = 0f, airDb = 0f, tiltDb = 0f)) }
        Hotspot(0.13f, 0.625f, 0.06f, 0.06f, "V SHAPE", false, AccentGoldBright) { onChange(p.copy(lowDb = 3.5f, lowMidDb = -1f, midDb = -2f, highMidDb = 2f, airDb = 4f)) }
        Hotspot(0.20f, 0.625f, 0.08f, 0.06f, "SMILE", false, AccentGoldBright) { onChange(p.copy(lowDb = 2.5f, midDb = -1.5f, airDb = 3.5f)) }
        Hotspot(0.29f, 0.625f, 0.10f, 0.06f, "BASS BOOST", false, AccentGoldBright) { onChange(p.copy(lowDb = 5.5f, lowMidDb = 2.5f, midDb = 0f, airDb = 1.0f)) }
        // Vertical faders across the 10-band rack mapped to our 5-band + tilt engine
        VerticalFader(0.068f, 0.80f, 0.07f, 0.25f, "31Hz", p.lowDb, -12f..12f, String.format("%+.1fdB", p.lowDb), AccentGoldBright) { onChange(p.copy(lowDb = it)) }
        VerticalFader(0.168f, 0.80f, 0.07f, 0.25f, "63Hz", p.lowDb, -12f..12f, String.format("%+.1fdB", p.lowDb), AccentGoldBright) { onChange(p.copy(lowDb = it)) }
        VerticalFader(0.268f, 0.80f, 0.07f, 0.25f, "125Hz", p.lowMidDb, -12f..12f, String.format("%+.1fdB", p.lowMidDb), AccentGoldBright) { onChange(p.copy(lowMidDb = it)) }
        VerticalFader(0.368f, 0.80f, 0.07f, 0.25f, "250Hz", p.lowMidDb, -12f..12f, String.format("%+.1fdB", p.lowMidDb), AccentGoldBright) { onChange(p.copy(lowMidDb = it)) }
        VerticalFader(0.468f, 0.80f, 0.07f, 0.25f, "500Hz", p.midDb, -12f..12f, String.format("%+.1fdB", p.midDb), AccentGoldBright) { onChange(p.copy(midDb = it)) }
        VerticalFader(0.568f, 0.80f, 0.07f, 0.25f, "1kHz", p.midDb, -12f..12f, String.format("%+.1fdB", p.midDb), AccentGoldBright) { onChange(p.copy(midDb = it)) }
        VerticalFader(0.668f, 0.80f, 0.07f, 0.25f, "2kHz", p.highMidDb, -12f..12f, String.format("%+.1fdB", p.highMidDb), AccentGoldBright) { onChange(p.copy(highMidDb = it)) }
        VerticalFader(0.768f, 0.80f, 0.07f, 0.25f, "4kHz", p.highMidDb, -12f..12f, String.format("%+.1fdB", p.highMidDb), AccentGoldBright) { onChange(p.copy(highMidDb = it)) }
        VerticalFader(0.865f, 0.80f, 0.07f, 0.25f, "8kHz", p.airDb, -12f..12f, String.format("%+.1fdB", p.airDb), AccentGoldBright) { onChange(p.copy(airDb = it)) }
        VerticalFader(0.955f, 0.80f, 0.07f, 0.25f, "16kHz", p.airDb, -12f..12f, String.format("%+.1fdB", p.airDb), AccentGoldBright) { onChange(p.copy(airDb = it)) }
    }
}

@Composable
fun PhotoGrandLimiter(
    p: GrandLimiterParams,
    grDb: Float,
    outLevel: Float,
    onChange: (GrandLimiterParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_limiter,
        brandTitle = "GRAND LIMITER",
        brandSubtitle = "BRICKWALL PEAK",
        enabled = p.enabled,
        accentColor = AccentGoldBright,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        LivePill(0.512f, 0.390f, String.format("-%.1f dB", abs(grDb)), Color(0xFF1F6E3D), Color(0xF5F5EFE0), fontSizeSp = 15)
        HorizontalSlider(0.108f, 0.765f, 0.13f, 0.09f, "THRESHOLD", p.thresholdDb, -24f..0f, String.format("%.1fdB", p.thresholdDb), AccentGoldBright) { onChange(p.copy(thresholdDb = it)) }
        HorizontalSlider(0.258f, 0.765f, 0.12f, 0.09f, "CEILING", p.ceilingDb, -6f..0f, String.format("%.1fdB", p.ceilingDb), AccentGoldBright) { onChange(p.copy(ceilingDb = it)) }
        HorizontalSlider(0.402f, 0.765f, 0.12f, 0.09f, "RELEASE", p.releaseMs, 10f..400f, "${p.releaseMs.toInt()}ms", AccentGoldBright) { onChange(p.copy(releaseMs = it)) }
        HorizontalSlider(0.528f, 0.765f, 0.12f, 0.09f, "ATTACK", p.punch, 0f..1f, "${(p.punch * 100).toInt()}%", AccentGoldBright) { onChange(p.copy(punch = it)) }
        HorizontalSlider(0.658f, 0.765f, 0.12f, 0.09f, "LOOKAHEAD", p.punch, 0f..1f, "${(p.punch * 100).toInt()}%", AccentGoldBright) { onChange(p.copy(punch = it)) }
        VerticalFader(0.753f, 0.818f, 0.055f, 0.18f, "INPUT", p.thresholdDb, -24f..0f, String.format("%.1fdB", p.thresholdDb), AccentGreen) { onChange(p.copy(thresholdDb = it)) }
        VerticalFader(0.825f, 0.818f, 0.055f, 0.18f, "OUTPUT", p.ceilingDb, -6f..0f, String.format("%.1fdB", p.ceilingDb), AccentGoldBright) { onChange(p.copy(ceilingDb = it)) }
        Hotspot(0.68f, 0.06f, 0.12f, 0.07f, "LIMITER ON", p.enabled, AccentGoldBright) { onChange(p.copy(enabled = !p.enabled)) }
        Hotspot(0.80f, 0.06f, 0.11f, 0.07f, "BYPASS", !p.enabled, AccentGoldBright) { onChange(p.copy(enabled = !p.enabled)) }
    }
}

@Composable
fun PhotoGrandSaturation(
    p: GrandSaturatorParams,
    outLevel: Float,
    onChange: (GrandSaturatorParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var mode by remember { mutableIntStateOf(0) }
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_saturation,
        brandTitle = "GRAND SAT",
        brandSubtitle = "TAPE & TUBE",
        enabled = p.enabled,
        accentColor = Color(0xFFFBBF24),
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        // 6 Saturation mode cards across top
        val modes = listOf(0.160f to 0.35f, 0.302f to 0.55f, 0.452f to 0.72f, 0.610f to 0.65f, 0.768f to 0.82f, 0.916f to 0.28f)
        val labels = listOf("TAPE", "TUBE", "TRANSISTOR", "TRANSFORMER", "VINYL", "DIGITAL")
        modes.forEachIndexed { idx, (fx, drv) ->
            Hotspot(fx, 0.280f, 0.13f, 0.26f, labels[idx], mode == idx, Color(0xFFFBBF24)) {
                mode = idx
                onChange(p.copy(enabled = true, drive = drv))
            }
        }
        Knob(0.220f, 0.555f, 0.185f, "DRIVE", p.drive, 0f..1f, "${(p.drive * 100).toInt()}%", Color(0xFFFBBF24), 0.45f, capScale = 0.76f) { onChange(p.copy(drive = it)) }
        Knob(0.428f, 0.555f, 0.185f, "WARMTH", p.tapeGlue, 0f..1f, "${(p.tapeGlue * 100).toInt()}%", Color(0xFFFBBF24), 0.60f, capScale = 0.76f) { onChange(p.copy(tapeGlue = it)) }
        Knob(0.618f, 0.555f, 0.185f, "MIX", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", Color(0xFFFBBF24), 0.55f, capScale = 0.76f) { onChange(p.copy(mix = it)) }
        Knob(0.818f, 0.555f, 0.185f, "TONE", p.tone, 0f..1f, "${(p.tone * 100).toInt()}%", Color(0xFFFBBF24), 0.65f, capScale = 0.76f) { onChange(p.copy(tone = it)) }
    }
}

@Composable
fun PhotoGrandChorus(
    p: GrandChorusParams,
    outLevel: Float,
    onChange: (GrandChorusParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_chorus,
        brandTitle = "GRAND CHORUS",
        brandSubtitle = "CONCERT STAGE",
        enabled = p.enabled,
        accentColor = Color(0xFFC084FC),
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Hotspot(0.80f, 0.06f, 0.10f, 0.06f, "BYPASS", !p.enabled, Color(0xFFC084FC)) { onChange(p.copy(enabled = !p.enabled)) }
        Knob(0.75f, 0.72f, 0.09f, "RATE", p.rateHz, 0.1f..4f, "${String.format("%.1f", p.rateHz)}Hz", Color(0xFFC084FC), 0.65f) { onChange(p.copy(rateHz = it)) }
        Knob(0.82f, 0.72f, 0.09f, "DEPTH", p.depth, 0f..1f, "${(p.depth * 100).toInt()}%", AccentCyan, 0.62f) { onChange(p.copy(depth = it)) }
        Knob(0.89f, 0.72f, 0.09f, "WIDTH", p.spread, 0f..1f, "${(p.spread * 100).toInt()}%", AccentGoldBright, 0.85f) { onChange(p.copy(spread = it)) }
        Knob(0.95f, 0.72f, 0.09f, "MIX", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", AccentGreen, 0.45f) { onChange(p.copy(mix = it)) }
        // Voice stage blend vertical faders
        VerticalFader(0.37f, 0.45f, 0.07f, 0.34f, "LEFT VOICE", p.spread, 0f..1f, "${(p.spread * 100).toInt()}%", AccentCyan) { onChange(p.copy(spread = it)) }
        VerticalFader(0.50f, 0.45f, 0.07f, 0.34f, "LEAD", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", AccentGoldBright) { onChange(p.copy(mix = it)) }
        VerticalFader(0.62f, 0.45f, 0.07f, 0.34f, "RIGHT VOICE", p.depth, 0f..1f, "${(p.depth * 100).toInt()}%", Color(0xFFF472B6)) { onChange(p.copy(depth = it)) }
    }
}

@Composable
fun PhotoGrandDeEsser(
    p: GrandDeEsserParams,
    outLevel: Float,
    onChange: (GrandDeEsserParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_de_esser,
        brandTitle = "DE-ESSER",
        brandSubtitle = "SIBILANCE TAMER",
        enabled = p.enabled,
        accentColor = Color(0xFFF0B46E),
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Knob(0.11f, 0.56f, 0.14f, "FREQ", p.freqHz, 3000f..11000f, "${String.format("%.1f", p.freqHz / 1000f)}k", Color(0xFFF0B46E), 6800f) { onChange(p.copy(freqHz = it)) }
        Knob(0.30f, 0.56f, 0.14f, "SENSITIVITY", p.thresholdDb, -45f..0f, "${p.thresholdDb.toInt()}dB", Color(0xFFF0B46E), -24f) { onChange(p.copy(thresholdDb = it)) }
        Knob(0.50f, 0.56f, 0.14f, "REDUCTION", p.amount, 0f..1f, "${(p.amount * 100).toInt()}%", Color(0xFFF0B46E), 0.65f) { onChange(p.copy(amount = it)) }
        HorizontalSlider(0.76f, 0.80f, 0.18f, 0.08f, "SMOOTH", p.smooth, 0f..1f, "${(p.smooth * 100).toInt()}%", Color(0xFFF0B46E)) { onChange(p.copy(smooth = it)) }
    }
}

@Composable
fun PhotoGrandGate(
    p: GrandGateParams,
    outLevel: Float,
    onChange: (GrandGateParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_gate,
        brandTitle = "GRAND GATE",
        brandSubtitle = "STUDIO VAULT",
        enabled = p.enabled,
        accentColor = AccentGreen,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Hotspot(0.82f, 0.06f, 0.11f, 0.06f, "BYPASS", !p.enabled, AccentGreen) { onChange(p.copy(enabled = !p.enabled)) }
        HorizontalSlider(0.36f, 0.59f, 0.20f, 0.08f, "ATTACK", p.attackMs, 0.5f..60f, "${p.attackMs.toInt()}ms", AccentGreen) { onChange(p.copy(attackMs = it)) }
        HorizontalSlider(0.66f, 0.59f, 0.20f, 0.08f, "HOLD", p.holdMs, 0f..400f, "${p.holdMs.toInt()}ms", AccentGreen) { onChange(p.copy(holdMs = it)) }
        HorizontalSlider(0.36f, 0.72f, 0.20f, 0.08f, "RELEASE", p.releaseMs, 20f..800f, "${p.releaseMs.toInt()}ms", AccentGreen) { onChange(p.copy(releaseMs = it)) }
        HorizontalSlider(0.66f, 0.72f, 0.20f, 0.08f, "RANGE", p.rangeDb, -60f..-6f, "${p.rangeDb.toInt()}dB", AccentGreen) { onChange(p.copy(rangeDb = it)) }
        HorizontalSlider(0.36f, 0.85f, 0.20f, 0.08f, "THRESHOLD", p.thresholdDb, -60f..-12f, "${p.thresholdDb.toInt()}dB", AccentGoldBright) { onChange(p.copy(thresholdDb = it)) }
    }
}

@Composable
fun PhotoGrandDenoiser(
    p: GrandDenoiserParams,
    outLevel: Float,
    onChange: (GrandDenoiserParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_denoiser,
        brandTitle = "DENOISER",
        brandSubtitle = "NOISE PROFILE",
        enabled = p.enabled,
        accentColor = AccentGreen,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Hotspot(0.81f, 0.06f, 0.10f, 0.06f, "BYPASS", !p.enabled, AccentGreen) { onChange(p.copy(enabled = !p.enabled)) }
        HorizontalSlider(0.54f, 0.50f, 0.25f, 0.08f, "REDUCTION", p.reduction, 0f..1f, "${(p.reduction * 100).toInt()}%", AccentGreen) { onChange(p.copy(reduction = it)) }
        HorizontalSlider(0.54f, 0.65f, 0.25f, 0.08f, "THRESHOLD", p.thresholdDb, -60f..-18f, "${p.thresholdDb.toInt()}dB", AccentCyan) { onChange(p.copy(thresholdDb = it)) }
        HorizontalSlider(0.54f, 0.82f, 0.25f, 0.08f, "HISS GUARD", p.hissGuard, 0f..1f, "${(p.hissGuard * 100).toInt()}%", AccentGoldBright) { onChange(p.copy(hissGuard = it)) }
        Hotspot(0.18f, 0.83f, 0.22f, 0.09f, "LEARN NOISE", false, AccentGoldBright) { onChange(p.copy(enabled = true, thresholdDb = -44f, reduction = 0.72f)) }
    }
}

@Composable
fun PhotoGrandHarmonizer(
    p: GrandHarmonizerParams,
    outLevel: Float,
    onChange: (GrandHarmonizerParams) -> Unit,
    onAutoDetectKey: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_harmonizer,
        brandTitle = "HARMONIZER",
        brandSubtitle = "4-VOICE CHOIR",
        enabled = p.enabled,
        accentColor = Color(0xFFA855F7),
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Knob(0.10f, 0.83f, 0.12f, "MIX", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", Color(0xFFA855F7), 0.42f) { onChange(p.copy(mix = it)) }
        Knob(0.24f, 0.83f, 0.12f, "SPREAD", p.spread, 0f..1f, "${(p.spread * 100).toInt()}%", AccentCyan, 0.85f) { onChange(p.copy(spread = it)) }
        Knob(0.38f, 0.83f, 0.12f, "FORMANT", p.formantShift, -1f..1f, "${(p.formantShift * 100).toInt()}%", AccentGoldBright, 0.0f) { onChange(p.copy(formantShift = it)) }
        Hotspot(0.55f, 0.83f, 0.11f, 0.10f, "AUTO KEY", false, AccentGoldBright) { onAutoDetectKey() }
        Hotspot(0.70f, 0.86f, 0.10f, 0.09f, "OCTAVE", p.voice3Semi == -12, AccentCyan) { onChange(p.copy(enabled = true, voice3Semi = -12, voice4Semi = 12)) }
        Hotspot(0.82f, 0.86f, 0.10f, 0.09f, "3RD", p.voice1Semi == 4, Color(0xFFA855F7)) { onChange(p.copy(enabled = true, voice1Semi = 4, voice2Semi = 7)) }
        Hotspot(0.92f, 0.86f, 0.08f, 0.09f, "5TH", p.voice2Semi == 7, Color(0xFFA855F7)) { onChange(p.copy(enabled = true, voice1Semi = 7, voice2Semi = 12)) }
    }
}

@Composable
fun PhotoGrandReeverb(
    p: Reeverb2Params,
    outLevel: Float,
    onChange: (Reeverb2Params) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_reeverb,
        brandTitle = "REEVERB",
        brandSubtitle = "GOLD MIST HALL",
        enabled = p.enabled,
        accentColor = AccentGoldBright,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Knob(0.09f, 0.25f, 0.10f, "PRE-DELAY", p.preDelayMs, 0f..140f, "${p.preDelayMs.toInt()}ms", AccentGoldBright, 24f) { onChange(p.copy(preDelayMs = it)) }
        Knob(0.09f, 0.44f, 0.10f, "ER", p.er, 0f..1f, "${(p.er * 100).toInt()}%", AccentGoldBright, 0.35f) { onChange(p.copy(er = it)) }
        Knob(0.09f, 0.62f, 0.10f, "DIFFUSION", p.diffusion, 0f..1f, "${(p.diffusion * 100).toInt()}%", AccentGoldBright, 0.72f) { onChange(p.copy(diffusion = it)) }
        Knob(0.09f, 0.78f, 0.10f, "DAMPING", p.damping, 0f..1f, "${(p.damping * 100).toInt()}%", AccentGoldBright, 0.42f) { onChange(p.copy(damping = it)) }
        Knob(0.91f, 0.25f, 0.10f, "HIGH CUT", p.highCutHz, 2000f..18000f, "${String.format("%.1f", p.highCutHz / 1000f)}k", AccentGoldBright, 9500f) { onChange(p.copy(highCutHz = it)) }
        Knob(0.91f, 0.44f, 0.10f, "LOW CUT", p.lowCutHz, 20f..800f, "${p.lowCutHz.toInt()}Hz", AccentGoldBright, 180f) { onChange(p.copy(lowCutHz = it)) }
        Knob(0.91f, 0.62f, 0.10f, "SIZE", p.size, 0.1f..1f, "${(p.size * 100).toInt()}%", AccentGoldBright, 0.62f) { onChange(p.copy(size = it)) }
        Knob(0.91f, 0.78f, 0.10f, "DECAY", p.decay, 0.1f..1f, "${(p.decay * 100).toInt()}%", AccentGoldBright, 0.58f) { onChange(p.copy(decay = it)) }
        HorizontalSlider(0.18f, 0.93f, 0.18f, 0.08f, "DRY", p.dry, 0f..1f, "${(p.dry * 100).toInt()}%", AccentGoldBright) { onChange(p.copy(dry = it)) }
        HorizontalSlider(0.41f, 0.93f, 0.18f, 0.08f, "WET", p.wet, 0f..1f, "${(p.wet * 100).toInt()}%", AccentGreen) { onChange(p.copy(wet = it)) }
    }
}

@Composable
fun PhotoGrandTuneEq(
    p: TuneEqParams,
    outLevel: Float,
    onChange: (TuneEqParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_tune_eq,
        brandTitle = "GTE",
        brandSubtitle = "GRAND TUNE EQ",
        enabled = p.enabled,
        accentColor = Color(0xFFE09F87),
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Hotspot(0.75f, 0.06f, 0.11f, 0.06f, "TUNE ON", p.enabled, Color(0xFFE09F87)) { onChange(p.copy(enabled = !p.enabled)) }
        Hotspot(0.89f, 0.92f, 0.16f, 0.08f, "BYPASS", !p.enabled, Color(0xFFE09F87)) { onChange(p.copy(enabled = !p.enabled)) }
        Knob(0.08f, 0.91f, 0.11f, "WARMTH", p.warmthDb, -6f..8f, String.format("%+.1fdB", p.warmthDb), Color(0xFFE09F87), 1.5f) { onChange(p.copy(warmthDb = it)) }
        Knob(0.18f, 0.91f, 0.11f, "PRESENCE", p.presenceDb, -6f..8f, String.format("%+.1fdB", p.presenceDb), Color(0xFFE09F87), 2.5f) { onChange(p.copy(presenceDb = it)) }
        Knob(0.28f, 0.91f, 0.11f, "AIR", p.airDb, -6f..8f, String.format("%+.1fdB", p.airDb), Color(0xFFE09F87), 2.0f) { onChange(p.copy(airDb = it)) }
        HorizontalSlider(0.46f, 0.91f, 0.15f, 0.08f, "LOW CUT", p.lowCutHz, 20f..300f, "${p.lowCutHz.toInt()}Hz", Color(0xFFE09F87)) { onChange(p.copy(lowCutHz = it)) }
    }
}

@Composable
fun PhotoGrandEnhancer(
    p: VocalEnhancerParams,
    outLevel: Float,
    onChange: (VocalEnhancerParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_enhancer,
        brandTitle = "ENHANCER",
        brandSubtitle = "CLARITY & AIR",
        enabled = p.enabled,
        accentColor = AccentGoldBright,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Hotspot(0.80f, 0.06f, 0.11f, 0.06f, "BYPASS", !p.enabled, AccentGoldBright) { onChange(p.copy(enabled = !p.enabled)) }
        HorizontalSlider(0.13f, 0.32f, 0.18f, 0.08f, "CLARITY", p.clarity, 0f..1f, "${(p.clarity * 100).toInt()}%", AccentGoldBright) { onChange(p.copy(clarity = it)) }
        HorizontalSlider(0.13f, 0.50f, 0.18f, 0.08f, "BODY", p.body, 0f..1f, "${(p.body * 100).toInt()}%", AccentGoldBright) { onChange(p.copy(body = it)) }
        HorizontalSlider(0.13f, 0.67f, 0.18f, 0.08f, "AIR", p.air, 0f..1f, "${(p.air * 100).toInt()}%", AccentGoldBright) { onChange(p.copy(air = it)) }
        HorizontalSlider(0.88f, 0.32f, 0.18f, 0.08f, "MIX", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", AccentGoldBright) { onChange(p.copy(mix = it)) }
        HorizontalSlider(0.88f, 0.50f, 0.18f, 0.08f, "HARMONICS", p.air, 0f..1f, "${(p.air * 100).toInt()}%", AccentGoldBright) { onChange(p.copy(air = it)) }
        HorizontalSlider(0.88f, 0.67f, 0.18f, 0.08f, "WARMTH", p.body, 0f..1f, "${(p.body * 100).toInt()}%", AccentGoldBright) { onChange(p.copy(body = it)) }
    }
}

@Composable
fun PhotoGrandLevel(
    p: VocalLevelerParams,
    outLevel: Float,
    onChange: (VocalLevelerParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_level,
        brandTitle = "GRAND LEVEL",
        brandSubtitle = "VOCAL RIDER",
        enabled = p.enabled,
        accentColor = AccentCyan,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Knob(0.14f, 0.80f, 0.15f, "TARGET", p.targetDb, -30f..-4f, "${p.targetDb.toInt()} LUFS", AccentCyan, -14f) { onChange(p.copy(targetDb = it)) }
        Knob(0.32f, 0.80f, 0.15f, "RANGE", p.rangeDb, 3f..24f, "${p.rangeDb.toInt()}dB", AccentCyan, 12f) { onChange(p.copy(rangeDb = it)) }
        Knob(0.49f, 0.80f, 0.15f, "SMOOTH", p.speed, 0.05f..1f, "${(p.speed * 100).toInt()}%", AccentGreen, 0.45f) { onChange(p.copy(speed = it)) }
        Hotspot(0.50f, 0.94f, 0.16f, 0.07f, "BYPASS", !p.enabled, AccentGoldBright) { onChange(p.copy(enabled = !p.enabled)) }
    }
}

@Composable
fun PhotoGrandMultiband(
    p: MultibandCompParams,
    mbGr: Triple<Float, Float, Float>,
    outLevel: Float,
    onChange: (MultibandCompParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_multiband,
        brandTitle = "MULTIBAND",
        brandSubtitle = "4-BAND GLASS",
        enabled = p.enabled,
        accentColor = AccentGoldBright,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        VerticalFader(0.17f, 0.56f, 0.12f, 0.45f, "LOW THR", p.lowThreshDb, -40f..0f, "${p.lowThreshDb.toInt()}dB", AccentGreen) { onChange(p.copy(lowThreshDb = it)) }
        VerticalFader(0.38f, 0.56f, 0.12f, 0.45f, "LOW-MID THR", p.midThreshDb, -40f..0f, "${p.midThreshDb.toInt()}dB", AccentGoldBright) { onChange(p.copy(midThreshDb = it)) }
        VerticalFader(0.59f, 0.56f, 0.12f, 0.45f, "HI-MID THR", p.presThreshDb, -40f..0f, "${p.presThreshDb.toInt()}dB", AccentRed) { onChange(p.copy(presThreshDb = it)) }
        VerticalFader(0.80f, 0.56f, 0.12f, 0.45f, "HIGH THR", p.highThreshDb, -40f..0f, "${p.highThreshDb.toInt()}dB", AccentCyan) { onChange(p.copy(highThreshDb = it)) }
        LivePill(0.17f, 0.25f, String.format("-%.1f", abs(mbGr.first)), AccentGreen)
        LivePill(0.38f, 0.25f, String.format("-%.1f", abs(mbGr.second)), AccentGoldBright)
        LivePill(0.80f, 0.25f, String.format("-%.1f", abs(mbGr.third)), AccentCyan)
        Hotspot(0.50f, 0.94f, 0.18f, 0.08f, "BYPASS", !p.enabled, AccentGoldBright) { onChange(p.copy(enabled = !p.enabled)) }
    }
}

@Composable
fun PhotoGrandFourBandEq(
    p: FourBandEqParams,
    outLevel: Float,
    onChange: (FourBandEqParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_four_band_eq,
        brandTitle = "4-BAND EQ",
        brandSubtitle = "STUDIO SCULPT",
        enabled = p.enabled,
        accentColor = AccentGoldBright,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Knob(0.13f, 0.62f, 0.11f, "LOW FREQ", p.lowFreqHz, 40f..400f, "${p.lowFreqHz.toInt()}Hz", AccentGreen, 120f) { onChange(p.copy(lowFreqHz = it)) }
        Knob(0.13f, 0.80f, 0.11f, "LOW GAIN", p.lowGainDb, -15f..15f, String.format("%+.1fdB", p.lowGainDb), AccentGreen, 0f) { onChange(p.copy(lowGainDb = it)) }
        Knob(0.37f, 0.62f, 0.11f, "MID FREQ", p.midFreqHz, 250f..4000f, "${p.midFreqHz.toInt()}Hz", AccentGoldBright, 1000f) { onChange(p.copy(midFreqHz = it)) }
        Knob(0.37f, 0.80f, 0.11f, "LOW-MID", p.lowMidGainDb, -15f..15f, String.format("%+.1fdB", p.lowMidGainDb), AccentGoldBright, 0f) { onChange(p.copy(lowMidGainDb = it)) }
        Knob(0.61f, 0.80f, 0.11f, "HI-MID", p.highMidGainDb, -15f..15f, String.format("%+.1fdB", p.highMidGainDb), AccentRed, 0f) { onChange(p.copy(highMidGainDb = it)) }
        Knob(0.84f, 0.62f, 0.11f, "HIGH FREQ", p.highFreqHz, 2500f..16000f, "${String.format("%.1f", p.highFreqHz / 1000f)}k", AccentCyan, 7500f) { onChange(p.copy(highFreqHz = it)) }
        Knob(0.84f, 0.80f, 0.11f, "HIGH GAIN", p.highGainDb, -15f..15f, String.format("%+.1fdB", p.highGainDb), AccentCyan, 0f) { onChange(p.copy(highGainDb = it)) }
        Hotspot(0.56f, 0.93f, 0.14f, 0.08f, "BYPASS", !p.enabled, AccentGoldBright) { onChange(p.copy(enabled = !p.enabled)) }
    }
}

@Composable
fun PhotoGrandPeakProtector(
    p: LimiterParams,
    grDb: Float,
    outLevel: Float,
    onChange: (LimiterParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_peak_protector,
        brandTitle = "PEAK GUARD",
        brandSubtitle = "SHIELD LIMITER",
        enabled = p.enabled,
        accentColor = AccentGreen,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Knob(0.10f, 0.30f, 0.14f, "CEILING", p.ceilingDb, -6f..0f, String.format("%.1fdB", p.ceilingDb), AccentGreen, -0.3f) { onChange(p.copy(ceilingDb = it)) }
        Knob(0.10f, 0.54f, 0.14f, "THRESHOLD", p.thresholdDb, -24f..0f, String.format("%.1fdB", p.thresholdDb), AccentGoldBright, -3.0f) { onChange(p.copy(thresholdDb = it)) }
        Knob(0.10f, 0.77f, 0.14f, "RELEASE", p.releaseMs, 10f..400f, "${p.releaseMs.toInt()}ms", AccentCyan, 80f) { onChange(p.copy(releaseMs = it)) }
        LivePill(0.45f, 0.76f, String.format("GR -%.1fdB", abs(grDb)), AccentGreen)
        Hotspot(0.50f, 0.93f, 0.16f, 0.08f, "BYPASS", !p.enabled, AccentGoldBright) { onChange(p.copy(enabled = !p.enabled)) }
    }
}

@Composable
fun PhotoGrandDiffusion(
    p: DeReverbParams,
    outLevel: Float,
    onChange: (DeReverbParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_diffusion,
        brandTitle = "DIFFUSION",
        brandSubtitle = "ROOM MIST",
        enabled = p.enabled,
        accentColor = AccentCyan,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Knob(0.15f, 0.80f, 0.16f, "AMOUNT", p.amount, 0f..1f, "${(p.amount * 100).toInt()}%", AccentCyan, 0.5f) { onChange(p.copy(amount = it)) }
        Knob(0.32f, 0.80f, 0.16f, "SENSITIVITY", p.sensitivity, 0f..1f, "${(p.sensitivity * 100).toInt()}%", AccentCyan, 0.55f) { onChange(p.copy(sensitivity = it)) }
        Knob(0.48f, 0.80f, 0.16f, "TAIL CLAMP", p.tailClamp, 0f..1f, "${(p.tailClamp * 100).toInt()}%", AccentGoldBright, 0.6f) { onChange(p.copy(tailClamp = it)) }
        Hotspot(0.50f, 0.94f, 0.16f, 0.07f, "BYPASS", !p.enabled, AccentGoldBright) { onChange(p.copy(enabled = !p.enabled)) }
    }
}

@Composable
fun PhotoGrandVocalHarmonics(
    p: HarmonizerParams,
    outLevel: Float,
    onChange: (HarmonizerParams) -> Unit,
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_vocal_harmonics,
        brandTitle = "HARMONICS",
        brandSubtitle = "5-ORDER STACK",
        enabled = p.enabled,
        accentColor = AccentGoldBright,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Knob(0.10f, 0.31f, 0.14f, "INTERVAL 1", p.interval1, -12f..12f, "${p.interval1.toInt()} st", AccentGoldBright, 4f) { onChange(p.copy(interval1 = it)) }
        Knob(0.10f, 0.55f, 0.14f, "INTERVAL 2", p.interval2, -12f..12f, "${p.interval2.toInt()} st", Color(0xFFA855F7), 7f) { onChange(p.copy(interval2 = it)) }
        Knob(0.10f, 0.77f, 0.14f, "SPREAD", p.spread, 0f..1f, "${(p.spread * 100).toInt()}%", AccentCyan, 0.65f) { onChange(p.copy(spread = it)) }
        HorizontalSlider(0.41f, 0.93f, 0.22f, 0.08f, "MIX", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", AccentGoldBright) { onChange(p.copy(mix = it)) }
    }
}

@Composable
fun PhotoGrandBackVocal(
    p: VocalHarmonizer2Params,
    outLevel: Float,
    onChange: (VocalHarmonizer2Params) -> Unit,
    onAutoDetectKey: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    PhotoSkinPluginShell(
        faceplateRes = R.drawable.fx_grand_back_vocal,
        brandTitle = "BACK VOCAL",
        brandSubtitle = "CHOIR ENGINE",
        enabled = p.enabled,
        accentColor = AccentGoldBright,
        onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
        outLevel = outLevel,
        modifier = modifier
    ) {
        Knob(0.10f, 0.80f, 0.14f, "DRY", p.dryDb, -18f..6f, String.format("%+.1fdB", p.dryDb), AccentGoldBright, 0f) { onChange(p.copy(dryDb = it)) }
        Knob(0.24f, 0.80f, 0.14f, "WET", p.wetDb, -18f..6f, String.format("%+.1fdB", p.wetDb), Color(0xFFA855F7), 0f) { onChange(p.copy(wetDb = it)) }
        Knob(0.38f, 0.80f, 0.14f, "SPREAD", p.spread, 0f..1f, "${(p.spread * 100).toInt()}%", AccentCyan, 0.65f) { onChange(p.copy(spread = it)) }
        Hotspot(0.55f, 0.80f, 0.12f, 0.08f, "AUTO KEY", p.autoKey, AccentGoldBright) { onAutoDetectKey() }
    }
}
