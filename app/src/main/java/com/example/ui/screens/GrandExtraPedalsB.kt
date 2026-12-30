package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import com.example.audio.*
import kotlin.math.roundToInt

// ── DYNAMICS PEDALS ──
@Composable
fun VocalLevelerPedal(p: VocalLevelerParams, trackName: String, grDb: Float, peak: Float, onUpdate: (VocalLevelerParams) -> Unit) {
    GrandBoutiquePedalFaceplate(
        title = "Vocal Leveler", subtitle = "AUTO RIDE", badgeLine = String.format("GR %+.1f dB • SMOOTH", grDb),
        trackName = trackName, palette = GrandPedalPalettes.CompCrimson, enabled = p.enabled,
        heroLabel = "TARGET", heroValueText = "${p.targetDb.roundToInt()} dB", heroNorm = ((p.targetDb + 36f) / 36f).coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "-36", 0.25f to "-27", 0.5f to "-18", 0.75f to "-9", 1f to "0"),
        onHeroNormChange = { onUpdate(p.copy(targetDb = it * 36f - 36f)) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("SPEED", pctText(p.speed), p.speed.coerceIn(0f, 1f)) { onUpdate(p.copy(speed = it)) },
            PedalMiniKnobSpec("RANGE", "${p.rangeDb.roundToInt()} dB", (p.rangeDb / 24f).coerceIn(0f, 1f)) { onUpdate(p.copy(rangeDb = it * 24f)) }
        ),
        mix = 1f, showMixSlider = false,
        presets = listOf(
            PedalPresetEntry("Lead Vocal") { onUpdate(p.copy(targetDb = -14f, speed = 0.45f, rangeDb = 12f)) },
            PedalPresetEntry("Broadcast") { onUpdate(p.copy(targetDb = -10f, speed = 0.65f, rangeDb = 16f)) }
        ),
        peakLevel = peak, grDb = grDb, visualKind = PedalVisualKind.COMP_CURVE, visualParamA = (p.targetDb + 36f) / 36f, visualParamB = p.speed,
        layoutMode = PedalLayoutMode.TWIN_DIALS,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun MultibandCompPedal(p: MultibandCompParams, trackName: String, mbGr: Triple<Float, Float, Float>, peak: Float, onUpdate: (MultibandCompParams) -> Unit) {
    val bands = listOf("LOW", "MID", "HIGH")
    var slot by remember { mutableIntStateOf(1) }
    val curT = when (slot) { 0 -> p.lowThreshDb; 1 -> p.midThreshDb; else -> p.highThreshDb }
    val curGr = when (slot) { 0 -> mbGr.first; 1 -> mbGr.second; else -> mbGr.third }
    fun setT(s: Int, v: Float) {
        val t = v.coerceIn(-42f, 0f)
        onUpdate(when (s) { 0 -> p.copy(lowThreshDb = t); 1 -> p.copy(midThreshDb = t); else -> p.copy(highThreshDb = t) })
    }
    GrandBoutiquePedalFaceplate(
        title = "Grand Multiband", subtitle = "3-BAND COMP", badgeLine = "${bands[slot]} • GR ${String.format("%+.1f", curGr)} dB",
        trackName = trackName, palette = GrandPedalPalettes.CompCrimson, enabled = p.enabled,
        heroLabel = "${bands[slot]} THRESH", heroValueText = "${curT.roundToInt()} dB", heroNorm = ((curT + 42f) / 42f).coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "-42", 0.25f to "-31", 0.5f to "-21", 0.75f to "-10", 1f to "0"),
        onHeroNormChange = { setT(slot, it * 42f - 42f) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("LOW TH", "${p.lowThreshDb.roundToInt()} dB", (p.lowThreshDb + 42f) / 42f) { setT(0, it * 42f - 42f) },
            PedalMiniKnobSpec("MID TH", "${p.midThreshDb.roundToInt()} dB", (p.midThreshDb + 42f) / 42f) { setT(1, it * 42f - 42f) },
            PedalMiniKnobSpec("RATIO", String.format("%.1f:1", p.midRatio), ((p.midRatio - 1f) / 11f).coerceIn(0f, 1f)) { onUpdate(p.copy(midRatio = 1f + it * 11f)) },
            PedalMiniKnobSpec("MID GAIN", dbTextSigned(p.midGainDb), ((p.midGainDb + 12f) / 24f).coerceIn(0f, 1f)) { onUpdate(p.copy(midGainDb = it * 24f - 12f)) }
        ),
        mix = 1f, showMixSlider = false,
        presets = listOf(
            PedalPresetEntry("Master Glue") { onUpdate(p.copy(lowThreshDb = -18f, midThreshDb = -20f, highThreshDb = -22f, midRatio = 2.8f, midGainDb = 0.5f)) },
            PedalPresetEntry("Tight Punch") { onUpdate(p.copy(lowThreshDb = -15f, midThreshDb = -16f, highThreshDb = -18f, midRatio = 4.2f, midGainDb = 1.5f)) }
        ),
        peakLevel = peak, grDb = curGr, visualKind = PedalVisualKind.COMP_CURVE, visualParamA = (curT + 42f) / 42f, visualParamB = (p.midRatio - 1f) / 11f,
        extraLeftContent = { Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { bands.forEachIndexed { i, b -> ExtraPedalPill(b, slot == i) { slot = i } } } },
        layoutMode = PedalLayoutMode.VERTICAL_FADERS,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

// ── DRIVE, SATURATION, AMP & VINTAGE PEDALS ──
@Composable
fun GrandSaturatorPedal(p: GrandSaturatorParams, trackName: String, peak: Float, onUpdate: (GrandSaturatorParams) -> Unit) {
    GrandBoutiquePedalFaceplate(
        title = "Grand Saturator", subtitle = "TUBE + TAPE", badgeLine = "HARMONICS • WARMTH",
        trackName = trackName, palette = GrandExtraPalettes.Copper, enabled = p.enabled,
        heroLabel = "DRIVE", heroValueText = pctText(p.drive), heroNorm = p.drive.coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "0%", 0.25f to "25%", 0.5f to "50%", 0.75f to "75%", 1f to "100%"),
        onHeroNormChange = { onUpdate(p.copy(drive = it)) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("BIAS", pctText(p.bias), p.bias.coerceIn(0f, 1f)) { onUpdate(p.copy(bias = it)) },
            PedalMiniKnobSpec("GLUE", pctText(p.tapeGlue), p.tapeGlue.coerceIn(0f, 1f)) { onUpdate(p.copy(tapeGlue = it)) },
            PedalMiniKnobSpec("TONE", pctText(p.tone), p.tone.coerceIn(0f, 1f)) { onUpdate(p.copy(tone = it)) }
        ),
        mix = p.mix, onMix = { onUpdate(p.copy(mix = it)) },
        presets = listOf(
            PedalPresetEntry("Warm Tape") { onUpdate(p.copy(drive = 0.42f, bias = 0.12f, tapeGlue = 0.48f, tone = 0.62f, mix = 0.75f)) },
            PedalPresetEntry("Hot Tube") { onUpdate(p.copy(drive = 0.72f, bias = 0.25f, tapeGlue = 0.65f, tone = 0.55f, mix = 0.85f)) },
            PedalPresetEntry("Subtle Polish") { onUpdate(p.copy(drive = 0.22f, bias = 0.05f, tapeGlue = 0.30f, tone = 0.70f, mix = 0.55f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.COMP_CURVE, visualParamA = 1f - p.drive * 0.6f, visualParamB = p.tapeGlue,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun TapeSaturatorPedal(p: SaturatorParams, trackName: String, peak: Float, onUpdate: (SaturatorParams) -> Unit) {
    GrandBoutiquePedalFaceplate(
        title = "Tape Saturator", subtitle = "ANALOG WARMTH", badgeLine = "SOFT CLIP • STEREO",
        trackName = trackName, palette = GrandExtraPalettes.Copper, enabled = p.enabled,
        heroLabel = "DRIVE", heroValueText = pctText(p.drive), heroNorm = p.drive.coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "0%", 0.25f to "25%", 0.5f to "50%", 0.75f to "75%", 1f to "100%"),
        onHeroNormChange = { onUpdate(p.copy(drive = it)) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("TONE", pctText(p.tone), p.tone.coerceIn(0f, 1f)) { onUpdate(p.copy(tone = it)) }
        ),
        mix = p.mix, onMix = { onUpdate(p.copy(mix = it)) },
        presets = listOf(
            PedalPresetEntry("Warm Glue") { onUpdate(p.copy(drive = 0.40f, tone = 0.55f, mix = 0.50f)) },
            PedalPresetEntry("Crispy Grit") { onUpdate(p.copy(drive = 0.75f, tone = 0.72f, mix = 0.65f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.COMP_CURVE, visualParamA = 1f - p.drive * 0.6f, visualParamB = p.tone,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun GuitarAmpPedal(p: GuitarAmpParams, trackName: String, peak: Float, onUpdate: (GuitarAmpParams) -> Unit) {
    GrandBoutiquePedalFaceplate(
        title = "Guitar Amp", subtitle = "AMP & CAB", badgeLine = "CRUNCH DRIVE • STEREO",
        trackName = trackName, palette = GrandExtraPalettes.Copper, enabled = p.enabled,
        heroLabel = "GAIN", heroValueText = pctText(p.gain), heroNorm = p.gain.coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "0%", 0.25f to "25%", 0.5f to "50%", 0.75f to "75%", 1f to "100%"),
        onHeroNormChange = { onUpdate(p.copy(gain = it)) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("BASS", pctText(p.bass), p.bass.coerceIn(0f, 1f)) { onUpdate(p.copy(bass = it)) },
            PedalMiniKnobSpec("MID", pctText(p.mid), p.mid.coerceIn(0f, 1f)) { onUpdate(p.copy(mid = it)) },
            PedalMiniKnobSpec("TREBLE", pctText(p.treble), p.treble.coerceIn(0f, 1f)) { onUpdate(p.copy(treble = it)) },
            PedalMiniKnobSpec("CAB", pctText(p.cabinet), p.cabinet.coerceIn(0f, 1f)) { onUpdate(p.copy(cabinet = it)) }
        ),
        mix = p.mix, onMix = { onUpdate(p.copy(mix = it)) },
        presets = listOf(
            PedalPresetEntry("Warm Crunch") { onUpdate(p.copy(gain = 0.55f, bass = 0.55f, mid = 0.52f, treble = 0.62f, cabinet = 0.70f, mix = 1f)) },
            PedalPresetEntry("Lead Rock") { onUpdate(p.copy(gain = 0.82f, bass = 0.45f, mid = 0.70f, treble = 0.72f, cabinet = 0.80f, mix = 1f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.COMP_CURVE, visualParamA = 1f - p.gain * 0.5f, visualParamB = p.cabinet,
        layoutMode = PedalLayoutMode.VERTICAL_FADERS,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun VintageLoFiPedal(p: VintageParams, trackName: String, peak: Float, onUpdate: (VintageParams) -> Unit) {
    GrandBoutiquePedalFaceplate(
        title = "Grand Vintage", subtitle = "EST. 1968", badgeLine = "WARMTH • VINYL GRIT",
        trackName = trackName, palette = GrandExtraPalettes.Sepia, enabled = p.enabled,
        heroLabel = "WARMTH", heroValueText = pctText(p.warmth), heroNorm = p.warmth.coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "0%", 0.25f to "25%", 0.5f to "50%", 0.75f to "75%", 1f to "100%"),
        onHeroNormChange = { onUpdate(p.copy(warmth = it)) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("WOW", pctText(p.wowFlutter), p.wowFlutter.coerceIn(0f, 1f)) { onUpdate(p.copy(wowFlutter = it)) },
            PedalMiniKnobSpec("DRIVE", pctText(p.drive), p.drive.coerceIn(0f, 1f)) { onUpdate(p.copy(drive = it)) },
            PedalMiniKnobSpec("HISS", pctText(p.hiss), p.hiss.coerceIn(0f, 1f)) { onUpdate(p.copy(hiss = it)) }
        ),
        mix = p.mix, onMix = { onUpdate(p.copy(mix = it)) },
        presets = listOf(
            PedalPresetEntry("Vinyl 1968") { onUpdate(p.copy(warmth = 0.62f, wowFlutter = 0.35f, drive = 0.38f, hiss = 0.16f, mix = 0.70f)) },
            PedalPresetEntry("Dusty Tape") { onUpdate(p.copy(warmth = 0.80f, wowFlutter = 0.52f, drive = 0.50f, hiss = 0.22f, mix = 0.80f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.CHORUS_WAVE, visualParamA = p.wowFlutter, visualParamB = p.warmth,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

// ── MODULATION & STEREO PEDALS ──
@Composable
fun TremoloPedal(p: TremoloParams, trackName: String, peak: Float, onUpdate: (TremoloParams) -> Unit) {
    GrandBoutiquePedalFaceplate(
        title = "Grand Tremolo", subtitle = "RHYTHMIC PULSE", badgeLine = "STEREO LFO • AMP",
        trackName = trackName, palette = GrandPedalPalettes.FlangerAmber, enabled = p.enabled,
        heroLabel = "RATE", heroValueText = String.format("%.2f Hz", p.rateHz), heroNorm = extraLogNorm(p.rateHz, 0.2f, 12f),
        heroScaleLabels = listOf(0f to "0.2", 0.25f to "0.6", 0.5f to "1.6", 0.75f to "4.4", 1f to "12"),
        onHeroNormChange = { onUpdate(p.copy(rateHz = extraFromLogNorm(it, 0.2f, 12f))) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("DEPTH", pctText(p.depth), p.depth.coerceIn(0f, 1f)) { onUpdate(p.copy(depth = it)) },
            PedalMiniKnobSpec("PHASE", "${(p.stereoPhase * 180f).roundToInt()}°", p.stereoPhase.coerceIn(0f, 1f)) { onUpdate(p.copy(stereoPhase = it)) }
        ),
        mix = p.depth, showMixSlider = false,
        presets = listOf(
            PedalPresetEntry("Vintage Amp") { onUpdate(p.copy(rateHz = 4.2f, depth = 0.55f, stereoPhase = 0.2f)) },
            PedalPresetEntry("Auto Pan") { onUpdate(p.copy(rateHz = 1.6f, depth = 0.75f, stereoPhase = 1.0f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.CHORUS_WAVE, visualParamA = extraLogNorm(p.rateHz, 0.2f, 12f), visualParamB = p.depth,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun StereoWidthPedal(p: StereoWidthParams, trackName: String, peak: Float, onUpdate: (StereoWidthParams) -> Unit) {
    GrandBoutiquePedalFaceplate(
        title = "Stereo Width", subtitle = "M/S IMAGER", badgeLine = if (p.modeSwap) "L/R SWAPPED • HAAS" else "STEREO • HAAS",
        trackName = trackName, palette = GrandExtraPalettes.Mint, enabled = p.enabled,
        heroLabel = "MID WIDTH", heroValueText = pctText(p.midWidth), heroNorm = (p.midWidth / 2f).coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "0%", 0.25f to "50%", 0.5f to "100%", 0.75f to "150%", 1f to "200%"),
        onHeroNormChange = { onUpdate(p.copy(midWidth = it * 2f)) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("LOW W", pctText(p.lowWidth), (p.lowWidth / 2f).coerceIn(0f, 1f)) { onUpdate(p.copy(lowWidth = it * 2f)) },
            PedalMiniKnobSpec("HIGH W", pctText(p.highWidth), (p.highWidth / 2f).coerceIn(0f, 1f)) { onUpdate(p.copy(highWidth = it * 2f)) },
            PedalMiniKnobSpec("HAAS", "${p.delayMs.roundToInt()} ms", (p.delayMs / 35f).coerceIn(0f, 1f)) { onUpdate(p.copy(delayMs = it * 35f)) },
            PedalMiniKnobSpec("GAIN", pctText(p.outputGain), (p.outputGain / 1.5f).coerceIn(0f, 1f)) { onUpdate(p.copy(outputGain = it * 1.5f)) }
        ),
        mix = 1f, showMixSlider = false,
        presets = listOf(
            PedalPresetEntry("Wide Vocal") { onUpdate(p.copy(lowWidth = 0.25f, midWidth = 1.15f, highWidth = 1.45f, delayMs = 14f)) },
            PedalPresetEntry("Mono Bass") { onUpdate(p.copy(lowWidth = 0f, midWidth = 0.90f, highWidth = 1.25f, delayMs = 8f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.REVERB_RIPPLES, visualParamA = (p.midWidth / 2f).coerceIn(0f, 1f), visualParamB = p.delayMs / 35f,
        extraLeftContent = { ExtraPedalPill(if (p.modeSwap) "SWAP ON" else "SWAP OFF", p.modeSwap) { onUpdate(p.copy(modeSwap = !p.modeSwap)) } },
        layoutMode = PedalLayoutMode.CYCLE_RACK,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

// ── FILTER & CREATIVE PEDALS ──
@Composable
fun LovePhilterPedal(p: LovePhilterParams, trackName: String, peak: Float, onUpdate: (LovePhilterParams) -> Unit) {
    val modes = listOf("LP", "BP", "HP")
    val cutHz = extraFromLogNorm(p.cutoff, 120f, 12000f)
    GrandBoutiquePedalFaceplate(
        title = "Grand Philter", subtitle = "RESONANT FILTER", badgeLine = "${modes.getOrElse(p.mode) { "LP" }} • ${extraFreqText(cutHz)}",
        trackName = trackName, palette = GrandExtraPalettes.Violet, enabled = p.enabled,
        heroLabel = "CUTOFF", heroValueText = extraFreqText(cutHz), heroNorm = p.cutoff.coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "120", 0.25f to "380", 0.5f to "1.2k", 0.75f to "3.8k", 1f to "12k"),
        onHeroNormChange = { onUpdate(p.copy(cutoff = it)) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("RESO", pctText(p.resonance), p.resonance.coerceIn(0f, 1f)) { onUpdate(p.copy(resonance = it)) },
            PedalMiniKnobSpec("ENV", pctText(p.envAmt), p.envAmt.coerceIn(0f, 1f)) { onUpdate(p.copy(envAmt = it)) },
            PedalMiniKnobSpec("LFO", String.format("%.1f Hz", p.lfoRateHz), extraLogNorm(p.lfoRateHz, 0.1f, 10f)) { onUpdate(p.copy(lfoRateHz = extraFromLogNorm(it, 0.1f, 10f))) },
            PedalMiniKnobSpec("DRIVE", pctText(p.drive), p.drive.coerceIn(0f, 1f)) { onUpdate(p.copy(drive = it)) }
        ),
        mix = p.mix, onMix = { onUpdate(p.copy(mix = it)) },
        presets = listOf(
            PedalPresetEntry("Warm Sweep") { onUpdate(p.copy(mode = 0, cutoff = 0.55f, resonance = 0.42f, lfoRateHz = 1.6f, mix = 0.85f)) },
            PedalPresetEntry("Radio Band") { onUpdate(p.copy(mode = 1, cutoff = 0.48f, resonance = 0.55f, drive = 0.35f, mix = 1f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.EQ_CURVE, visualParamA = p.cutoff, visualParamB = p.resonance,
        extraLeftContent = { Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { modes.forEachIndexed { i, m -> ExtraPedalPill(m, p.mode == i) { onUpdate(p.copy(mode = i)) } } } },
        layoutMode = PedalLayoutMode.CYCLE_RACK,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun TelephonePedal(p: TelephoneParams, trackName: String, peak: Float, onUpdate: (TelephoneParams) -> Unit) {
    GrandBoutiquePedalFaceplate(
        title = "Telephone FX", subtitle = "RADIO BANDPASS", badgeLine = "LO ${p.lowCutHz.roundToInt()} • HI ${p.highCutHz.roundToInt()}",
        trackName = trackName, palette = GrandExtraPalettes.Sepia, enabled = p.enabled,
        heroLabel = "HIGH CUT", heroValueText = extraFreqText(p.highCutHz), heroNorm = extraLogNorm(p.highCutHz, 1000f, 8000f),
        heroScaleLabels = listOf(0f to "1k", 0.25f to "1.7k", 0.5f to "2.8k", 0.75f to "4.7k", 1f to "8k"),
        onHeroNormChange = { onUpdate(p.copy(highCutHz = extraFromLogNorm(it, 1000f, 8000f))) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("LOW CUT", "${p.lowCutHz.roundToInt()} Hz", extraLogNorm(p.lowCutHz, 180f, 1200f)) { onUpdate(p.copy(lowCutHz = extraFromLogNorm(it, 180f, 1200f))) },
            PedalMiniKnobSpec("GRIT", pctText(p.grit), p.grit.coerceIn(0f, 1f)) { onUpdate(p.copy(grit = it)) }
        ),
        mix = p.mix, onMix = { onUpdate(p.copy(mix = it)) },
        presets = listOf(
            PedalPresetEntry("Old Phone") { onUpdate(p.copy(lowCutHz = 480f, highCutHz = 3000f, grit = 0.40f, mix = 1f)) },
            PedalPresetEntry("Megaphone") { onUpdate(p.copy(lowCutHz = 650f, highCutHz = 2600f, grit = 0.72f, mix = 1f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.EQ_CURVE, visualParamA = 0.25f, visualParamB = p.grit,
        layoutMode = PedalLayoutMode.CYCLE_RACK,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun UnderwaterPedal(p: UnderwaterParams, trackName: String, peak: Float, onUpdate: (UnderwaterParams) -> Unit) {
    GrandBoutiquePedalFaceplate(
        title = "Underwater FX", subtitle = "SUBMERGED", badgeLine = "LOW-PASS • WOBBLE",
        trackName = trackName, palette = GrandExtraPalettes.Ocean, enabled = p.enabled,
        heroLabel = "CUTOFF", heroValueText = extraFreqText(p.cutoffHz), heroNorm = extraLogNorm(p.cutoffHz, 120f, 4000f),
        heroScaleLabels = listOf(0f to "120", 0.25f to "290", 0.5f to "690", 0.75f to "1.6k", 1f to "4k"),
        onHeroNormChange = { onUpdate(p.copy(cutoffHz = extraFromLogNorm(it, 120f, 4000f))) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("RESO", pctText(p.resonance), p.resonance.coerceIn(0f, 1f)) { onUpdate(p.copy(resonance = it)) },
            PedalMiniKnobSpec("WOBBLE", pctText(p.wobble), p.wobble.coerceIn(0f, 1f)) { onUpdate(p.copy(wobble = it)) }
        ),
        mix = p.mix, onMix = { onUpdate(p.copy(mix = it)) },
        presets = listOf(
            PedalPresetEntry("Deep Dive") { onUpdate(p.copy(cutoffHz = 420f, resonance = 0.48f, wobble = 0.35f, mix = 1f)) },
            PedalPresetEntry("Next Room") { onUpdate(p.copy(cutoffHz = 680f, resonance = 0.25f, wobble = 0.12f, mix = 1f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.CHORUS_WAVE, visualParamA = p.wobble, visualParamB = extraLogNorm(p.cutoffHz, 120f, 4000f),
        layoutMode = PedalLayoutMode.CYCLE_RACK,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

// ── UTILITY: DE-ESSER, GATE & DENOISER PEDALS ──
@Composable
fun DeEsserPedal(
    title: String, enabled: Boolean, trackName: String, thresholdDb: Float, freqHz: Float, amount: Float,
    smooth: Float? = null, peak: Float, onToggle: () -> Unit, onThresh: (Float) -> Unit, onFreq: (Float) -> Unit,
    onAmount: (Float) -> Unit, onSmooth: ((Float) -> Unit)? = null
) {
    val extras = if (smooth != null && onSmooth != null) listOf(PedalMiniKnobSpec("SMOOTH", pctText(smooth), smooth.coerceIn(0f, 1f)) { onSmooth(it) }) else emptyList()
    GrandBoutiquePedalFaceplate(
        title = title, subtitle = "SIBILANCE", badgeLine = "SPLIT-BAND ${extraFreqText(freqHz)}",
        trackName = trackName, palette = GrandExtraPalettes.Coral, enabled = enabled,
        heroLabel = "THRESHOLD", heroValueText = "${thresholdDb.roundToInt()} dB", heroNorm = ((thresholdDb + 48f) / 48f).coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "-48", 0.25f to "-36", 0.5f to "-24", 0.75f to "-12", 1f to "0"),
        onHeroNormChange = { onThresh(it * 48f - 48f) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("FREQ", extraFreqText(freqHz), extraLogNorm(freqHz, 3000f, 12000f)) { onFreq(extraFromLogNorm(it, 3000f, 12000f)) },
            PedalMiniKnobSpec("REDUCE", pctText(amount), amount.coerceIn(0f, 1f)) { onAmount(it) }
        ) + extras,
        mix = 1f, showMixSlider = false,
        presets = listOf(
            PedalPresetEntry("Vocal Smooth") { onThresh(-24f); onFreq(6800f); onAmount(0.60f) },
            PedalPresetEntry("Sharp S Cut") { onThresh(-30f); onFreq(7600f); onAmount(0.80f) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.COMP_CURVE, visualParamA = (thresholdDb + 48f) / 48f, visualParamB = amount,
        layoutMode = PedalLayoutMode.CYCLE_RACK,
        onToggleEnabled = onToggle
    )
}

@Composable
fun GatePedal(
    title: String, enabled: Boolean, trackName: String, thresholdDb: Float, releaseMs: Float,
    thirdLabel: String, thirdText: String, thirdNorm: Float, onThird: (Float) -> Unit,
    peak: Float, onToggle: () -> Unit, onThresh: (Float) -> Unit, onRelease: (Float) -> Unit
) {
    GrandBoutiquePedalFaceplate(
        title = title, subtitle = "NOISE GATE", badgeLine = "CLEAN SILENCE • FAST",
        trackName = trackName, palette = GrandExtraPalettes.Mint, enabled = enabled,
        heroLabel = "THRESHOLD", heroValueText = "${thresholdDb.roundToInt()} dB", heroNorm = ((thresholdDb + 72f) / 72f).coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "-72", 0.25f to "-54", 0.5f to "-36", 0.75f to "-18", 1f to "0"),
        onHeroNormChange = { onThresh(it * 72f - 72f) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("RELEASE", "${releaseMs.roundToInt()} ms", extraLogNorm(releaseMs, 10f, 500f)) { onRelease(extraFromLogNorm(it, 10f, 500f)) },
            PedalMiniKnobSpec(thirdLabel, thirdText, thirdNorm.coerceIn(0f, 1f)) { onThird(it) }
        ),
        mix = 1f, showMixSlider = false,
        presets = listOf(
            PedalPresetEntry("Vocal Booth") { onThresh(-42f); onRelease(160f) },
            PedalPresetEntry("Tight Gate") { onThresh(-32f); onRelease(80f) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.COMP_CURVE, visualParamA = (thresholdDb + 72f) / 72f, visualParamB = 0.9f,
        layoutMode = PedalLayoutMode.CYCLE_RACK,
        onToggleEnabled = onToggle
    )
}

@Composable
fun DenoiserPedal(
    title: String, enabled: Boolean, trackName: String, thresholdDb: Float, reduction: Float,
    thirdLabel: String, thirdVal: Float, onThird: (Float) -> Unit,
    peak: Float, onToggle: () -> Unit, onThresh: (Float) -> Unit, onReduce: (Float) -> Unit
) {
    GrandBoutiquePedalFaceplate(
        title = title, subtitle = "NOISE FLOOR", badgeLine = "SPECTRAL • HISS GUARD",
        trackName = trackName, palette = GrandExtraPalettes.Ocean, enabled = enabled,
        heroLabel = "THRESHOLD", heroValueText = "${thresholdDb.roundToInt()} dB", heroNorm = ((thresholdDb + 72f) / 60f).coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "-72", 0.25f to "-57", 0.5f to "-42", 0.75f to "-27", 1f to "-12"),
        onHeroNormChange = { onThresh(it * 60f - 72f) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("REDUCE", pctText(reduction), reduction.coerceIn(0f, 1f)) { onReduce(it) },
            PedalMiniKnobSpec(thirdLabel, pctText(thirdVal), thirdVal.coerceIn(0f, 1f)) { onThird(it) }
        ),
        mix = reduction, showMixSlider = false,
        presets = listOf(
            PedalPresetEntry("Light Clean") { onThresh(-48f); onReduce(0.50f); onThird(0.60f) },
            PedalPresetEntry("Deep Denoise") { onThresh(-38f); onReduce(0.82f); onThird(0.50f) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.DELAY_TAPS, visualParamA = 1f - reduction * 0.5f, visualParamB = thirdVal,
        layoutMode = PedalLayoutMode.CYCLE_RACK,
        onToggleEnabled = onToggle
    )
}

// ── FL STUDIO ICONIC SPECIALS (Unified Clean Boutique Pedal Style) ──
@Composable
fun SoundgoodizerPedal(p: SoundgoodizerParams, trackName: String, peak: Float, onUpdate: (SoundgoodizerParams) -> Unit) {
    val letters = listOf("A", "B", "C", "D")
    GrandBoutiquePedalFaceplate(
        title = "Soundgoodizer", subtitle = "MAXIMIZER", badgeLine = "MODE ${letters.getOrElse(p.mode) { "A" }} • STEREO",
        trackName = trackName, palette = GrandExtraPalettes.Gold, enabled = p.enabled,
        heroLabel = "AMOUNT", heroValueText = pctText(p.amount), heroNorm = p.amount.coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "0%", 0.25f to "25%", 0.5f to "50%", 0.75f to "75%", 1f to "100%"),
        onHeroNormChange = { onUpdate(p.copy(amount = it)) }, secondaryKnobs = emptyList(), mix = p.amount, showMixSlider = false,
        presets = listOf(
            PedalPresetEntry("A • Warm") { onUpdate(p.copy(mode = 0, amount = 0.55f)) },
            PedalPresetEntry("B • Punch") { onUpdate(p.copy(mode = 1, amount = 0.60f)) },
            PedalPresetEntry("C • Crisp") { onUpdate(p.copy(mode = 2, amount = 0.50f)) },
            PedalPresetEntry("D • Full") { onUpdate(p.copy(mode = 3, amount = 0.65f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.COMP_CURVE, visualParamA = 0.6f, visualParamB = p.amount,
        extraLeftContent = { Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { letters.forEachIndexed { i, l -> ExtraPedalPill(l, p.mode == i, darkTextOnLight = true) { onUpdate(p.copy(mode = i)) } } } },
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun GrossBeatPedal(p: GrossBeatParams, trackName: String, peak: Float, onUpdate: (GrossBeatParams) -> Unit) {
    GrandBoutiquePedalFaceplate(
        title = "Gross Beat", subtitle = "TIME & GATE", badgeLine = "TIME S${p.timeSlot + 1} • VOL S${p.volSlot + 1}",
        trackName = trackName, palette = GrandExtraPalettes.Copper, enabled = p.enabled,
        heroLabel = "VOL MIX", heroValueText = pctText(p.volMix), heroNorm = p.volMix.coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "0%", 0.25f to "25%", 0.5f to "50%", 0.75f to "75%", 1f to "100%"),
        onHeroNormChange = { onUpdate(p.copy(volMix = it)) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("TIME MIX", pctText(p.timeMix), p.timeMix.coerceIn(0f, 1f)) { onUpdate(p.copy(timeMix = it)) },
            PedalMiniKnobSpec("T-SLOT", "${p.timeSlot + 1}/12", p.timeSlot / 11f) { onUpdate(p.copy(timeSlot = (it * 11f).roundToInt().coerceIn(0, 11))) },
            PedalMiniKnobSpec("V-SLOT", "${p.volSlot + 1}/12", p.volSlot / 11f) { onUpdate(p.copy(volSlot = (it * 11f).roundToInt().coerceIn(0, 11))) }
        ),
        mix = p.volMix, onMix = { onUpdate(p.copy(volMix = it)) },
        presets = listOf(
            PedalPresetEntry("4/4 Pump") { onUpdate(p.copy(timeSlot = 0, volSlot = 1, timeMix = 0f, volMix = 0.70f)) },
            PedalPresetEntry("Half-Time") { onUpdate(p.copy(timeSlot = 4, volSlot = 0, timeMix = 0.85f, volMix = 0f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.DELAY_TAPS, visualParamA = p.timeMix, visualParamB = p.volMix,
        layoutMode = PedalLayoutMode.CYCLE_RACK,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun TransientPedal(p: TransientProcessorParams, trackName: String, peak: Float, onUpdate: (TransientProcessorParams) -> Unit) {
    GrandBoutiquePedalFaceplate(
        title = "Transient Shaper", subtitle = "ENVELOPE", badgeLine = "ATTACK • RELEASE • DRIVE",
        trackName = trackName, palette = GrandExtraPalettes.Ocean, enabled = p.enabled,
        heroLabel = "ATTACK", heroValueText = String.format("%+.0f%%", p.attack * 100f), heroNorm = ((p.attack + 1f) * 0.5f).coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "-100", 0.25f to "-50", 0.5f to "0", 0.75f to "+50", 1f to "+100"),
        onHeroNormChange = { onUpdate(p.copy(attack = it * 2f - 1f)) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("RELEASE", String.format("%+.0f%%", p.release * 100f), (p.release + 1f) * 0.5f) { onUpdate(p.copy(release = it * 2f - 1f)) },
            PedalMiniKnobSpec("DRIVE", pctText(p.drive), p.drive.coerceIn(0f, 1f)) { onUpdate(p.copy(drive = it)) }
        ),
        mix = 1f, showMixSlider = false,
        presets = listOf(
            PedalPresetEntry("Snap Attack") { onUpdate(p.copy(attack = 0.55f, release = -0.15f, drive = 0.25f)) },
            PedalPresetEntry("Long Sustain") { onUpdate(p.copy(attack = -0.10f, release = 0.55f, drive = 0.20f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.COMP_CURVE, visualParamA = (p.attack + 1f) * 0.5f, visualParamB = (p.release + 1f) * 0.5f,
        layoutMode = PedalLayoutMode.TWIN_DIALS,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun EffectorPedal(p: EffectorParams, trackName: String, peak: Float, onUpdate: (EffectorParams) -> Unit) {
    val modes = listOf("DIST", "LOFI", "FLNG", "PHAS", "FILT", "DLY", "REV", "PAN", "GATE", "GRN", "VOX", "RING")
    GrandBoutiquePedalFaceplate(
        title = "Effector", subtitle = "MULTI-FX", badgeLine = "${modes.getOrElse(p.mode) { "FILT" }} • X/Y PEDAL",
        trackName = trackName, palette = GrandExtraPalettes.Coral, enabled = p.enabled,
        heroLabel = "PARAM X", heroValueText = pctText(p.x), heroNorm = p.x.coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "0%", 0.25f to "25%", 0.5f to "50%", 0.75f to "75%", 1f to "100%"),
        onHeroNormChange = { onUpdate(p.copy(x = it)) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("PARAM Y", pctText(p.y), p.y.coerceIn(0f, 1f)) { onUpdate(p.copy(y = it)) },
            PedalMiniKnobSpec("MODE", modes.getOrElse(p.mode) { "FILT" }, p.mode / 11f) { onUpdate(p.copy(mode = (it * 11f).roundToInt().coerceIn(0, 11))) }
        ),
        mix = p.mix, onMix = { onUpdate(p.copy(mix = it)) },
        presets = listOf(
            PedalPresetEntry("Filter Sweep") { onUpdate(p.copy(mode = 4, x = 0.62f, y = 0.38f, mix = 0.85f)) },
            PedalPresetEntry("Vox Robot") { onUpdate(p.copy(mode = 10, x = 0.55f, y = 0.50f, mix = 0.80f)) },
            PedalPresetEntry("Lo-Fi Grit") { onUpdate(p.copy(mode = 1, x = 0.45f, y = 0.40f, mix = 0.75f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.CHORUS_WAVE, visualParamA = p.x, visualParamB = p.y,
        extraLeftContent = { ExtraPedalPill("NEXT: ${modes.getOrElse(p.mode) { "FILT" }}", true) { onUpdate(p.copy(mode = (p.mode + 1) % modes.size)) } },
        layoutMode = PedalLayoutMode.CYCLE_RACK,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun BassBoostPedal(p: BassBoostParams, trackName: String, peak: Float, onUpdate: (BassBoostParams) -> Unit) {
    GrandBoutiquePedalFaceplate(
        title = "Bass Boost", subtitle = "SUB SHELF", badgeLine = "${p.freqHz.roundToInt()} Hz • RESONANT",
        trackName = trackName, palette = GrandPedalPalettes.EqEmerald, enabled = p.enabled,
        heroLabel = "AMOUNT", heroValueText = String.format("+%.1f dB", p.amountDb), heroNorm = (p.amountDb / 12f).coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "0", 0.25f to "+3", 0.5f to "+6", 0.75f to "+9", 1f to "+12"),
        onHeroNormChange = { onUpdate(p.copy(amountDb = it * 12f)) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("FREQ", "${p.freqHz.roundToInt()} Hz", extraLogNorm(p.freqHz, 30f, 250f)) { onUpdate(p.copy(freqHz = extraFromLogNorm(it, 30f, 250f))) }
        ),
        mix = 1f, showMixSlider = false,
        presets = listOf(
            PedalPresetEntry("Sub 808") { onUpdate(p.copy(freqHz = 65f, amountDb = 7.5f)) },
            PedalPresetEntry("Warm Kick") { onUpdate(p.copy(freqHz = 95f, amountDb = 5.0f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.EQ_CURVE, visualParamA = p.amountDb / 12f, visualParamB = 0.5f,
        layoutMode = PedalLayoutMode.VERTICAL_FADERS,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun SqueezePedal(p: SqueezeParams, trackName: String, peak: Float, onUpdate: (SqueezeParams) -> Unit) {
    GrandBoutiquePedalFaceplate(
        title = "Fruity Squeeze", subtitle = "BITCRUSH LO-FI", badgeLine = "SQUARIZE • RETRO",
        trackName = trackName, palette = GrandExtraPalettes.Sepia, enabled = p.enabled,
        heroLabel = "SQUARIZE", heroValueText = pctText(p.squarize), heroNorm = p.squarize.coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "0%", 0.25f to "25%", 0.5f to "50%", 0.75f to "75%", 1f to "100%"),
        onHeroNormChange = { onUpdate(p.copy(squarize = it)) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("CRUSH", pctText(p.bitcrush), p.bitcrush.coerceIn(0f, 1f)) { onUpdate(p.copy(bitcrush = it)) },
            PedalMiniKnobSpec("PRESERVE", pctText(p.preserve), p.preserve.coerceIn(0f, 1f)) { onUpdate(p.copy(preserve = it)) }
        ),
        mix = p.mix, onMix = { onUpdate(p.copy(mix = it)) },
        presets = listOf(
            PedalPresetEntry("Retro 8-Bit") { onUpdate(p.copy(squarize = 0.55f, bitcrush = 0.45f, mix = 0.75f)) },
            PedalPresetEntry("Soft Grit") { onUpdate(p.copy(squarize = 0.25f, bitcrush = 0.18f, mix = 0.50f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.COMP_CURVE, visualParamA = 1f - p.squarize * 0.5f, visualParamB = p.bitcrush,
        layoutMode = PedalLayoutMode.CYCLE_RACK,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun FreqSplitterPedal(p: FreqSplitterParams, trackName: String, peak: Float, onUpdate: (FreqSplitterParams) -> Unit) {
    GrandBoutiquePedalFaceplate(
        title = "Freq Splitter", subtitle = "3-BAND XOVER", badgeLine = "LOW / MID / HIGH BAL",
        trackName = trackName, palette = GrandPedalPalettes.EqEmerald, enabled = p.enabled,
        heroLabel = "MID BAND", heroValueText = dbTextSigned(p.midDb), heroNorm = ((p.midDb + 12f) / 24f).coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "-12", 0.25f to "-6", 0.5f to "0", 0.75f to "+6", 1f to "+12"),
        onHeroNormChange = { onUpdate(p.copy(midDb = it * 24f - 12f)) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("LOW", dbTextSigned(p.lowDb), (p.lowDb + 12f) / 24f) { onUpdate(p.copy(lowDb = it * 24f - 12f)) },
            PedalMiniKnobSpec("HIGH", dbTextSigned(p.highDb), (p.highDb + 12f) / 24f) { onUpdate(p.copy(highDb = it * 24f - 12f)) }
        ),
        mix = 1f, showMixSlider = false,
        presets = listOf(
            PedalPresetEntry("Tight Mix") { onUpdate(p.copy(lowDb = 1.5f, midDb = 0f, highDb = 2.0f)) },
            PedalPresetEntry("Flat") { onUpdate(p.copy(lowDb = 0f, midDb = 0f, highDb = 0f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.EQ_CURVE, visualParamA = (p.lowDb + 12f) / 24f, visualParamB = (p.highDb + 12f) / 24f,
        layoutMode = PedalLayoutMode.VERTICAL_FADERS,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun PanOMaticPedal(p: PanOMaticParams, trackName: String, peak: Float, onUpdate: (PanOMaticParams) -> Unit) {
    val shapes = listOf("SIN", "TRI", "SQR")
    GrandBoutiquePedalFaceplate(
        title = "PanOMatic", subtitle = "AUTO-PANNER", badgeLine = "${if (p.target == 0) "PAN" else "VOL"} • ${shapes.getOrElse(p.shape) { "SIN" }} LFO",
        trackName = trackName, palette = GrandExtraPalettes.Ocean, enabled = p.enabled,
        heroLabel = "SPEED", heroValueText = String.format("%.2f Hz", p.speedHz), heroNorm = extraLogNorm(p.speedHz, 0.1f, 10f),
        heroScaleLabels = listOf(0f to "0.1", 0.25f to "0.3", 0.5f to "1.0", 0.75f to "3.2", 1f to "10"),
        onHeroNormChange = { onUpdate(p.copy(speedHz = extraFromLogNorm(it, 0.1f, 10f))) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("LFO AMT", pctText(p.lfoAmt), p.lfoAmt.coerceIn(0f, 1f)) { onUpdate(p.copy(lfoAmt = it)) },
            PedalMiniKnobSpec("PAN", String.format("%+.0f%%", p.pan * 100f), (p.pan + 1f) * 0.5f) { onUpdate(p.copy(pan = it * 2f - 1f)) },
            PedalMiniKnobSpec("VOL", pctText(p.vol / 1.5f), (p.vol / 1.5f).coerceIn(0f, 1f)) { onUpdate(p.copy(vol = it * 1.5f)) }
        ),
        mix = p.lfoAmt, showMixSlider = false,
        presets = listOf(
            PedalPresetEntry("Wide Auto-Pan") { onUpdate(p.copy(target = 0, shape = 0, speedHz = 1.2f, lfoAmt = 0.75f)) },
            PedalPresetEntry("Vol Chop") { onUpdate(p.copy(target = 1, shape = 2, speedHz = 4.0f, lfoAmt = 0.65f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.CHORUS_WAVE, visualParamA = extraLogNorm(p.speedHz, 0.1f, 10f), visualParamB = p.lfoAmt,
        extraLeftContent = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ExtraPedalPill(if (p.target == 0) "PAN" else "VOL", true) { onUpdate(p.copy(target = 1 - p.target)) }
                ExtraPedalPill(shapes.getOrElse(p.shape) { "SIN" }, false) { onUpdate(p.copy(shape = (p.shape + 1) % shapes.size)) }
            }
        },
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}
