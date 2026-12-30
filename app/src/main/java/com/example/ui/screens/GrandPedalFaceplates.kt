package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.theme.JetBrainsMonoFont
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

// ============================================================================
// Signature Matte Boutique Pedal Palettes (MXR Phase-90 aesthetic)
// ============================================================================
object GrandPedalPalettes {
    val TuneBlue = PedalPalette(
        top = Color(0xFF2B95F2),
        main = Color(0xFF147AD9),
        deep = Color(0xFF0E5BA8),
        ink = Color.White,
        accentSoft = Color(0xFF9ED4FF),
        lightInkOnBody = true
    )
    val EqEmerald = PedalPalette(
        top = Color(0xFF2EC474),
        main = Color(0xFF1A9E5C),
        deep = Color(0xFF117A45),
        ink = Color.White,
        accentSoft = Color(0xFFA6FFD0),
        lightInkOnBody = true
    )
    val CompCrimson = PedalPalette(
        top = Color(0xFFE04652),
        main = Color(0xFFC92C38),
        deep = Color(0xFF9B1E28),
        ink = Color.White,
        accentSoft = Color(0xFFFFB2B8),
        lightInkOnBody = true
    )
    val ReverbMagenta = PedalPalette(
        top = Color(0xFFDF4397),
        main = Color(0xFFC4287A),
        deep = Color(0xFF961A5B),
        ink = Color.White,
        accentSoft = Color(0xFFFFB3DC),
        lightInkOnBody = true
    )
    val DelayTeal = PedalPalette(
        top = Color(0xFF26B0B2),
        main = Color(0xFF148C8E),
        deep = Color(0xFF0D686A),
        ink = Color.White,
        accentSoft = Color(0xFFA1F7F8),
        lightInkOnBody = true
    )
    val ChorusIndigo = PedalPalette(
        top = Color(0xFF6B6BE0),
        main = Color(0xFF4B4BC8),
        deep = Color(0xFF37379E),
        ink = Color.White,
        accentSoft = Color(0xFFC7C7FF),
        lightInkOnBody = true
    )
    val FlangerAmber = PedalPalette(
        top = Color(0xFFEDAA26),
        main = Color(0xFFD18812),
        deep = Color(0xFFA6680A),
        ink = Color(0xFF231B0E),
        accentSoft = Color(0xFFFFF0C2),
        lightInkOnBody = false
    )
    val LimiterSlate = PedalPalette(
        top = Color(0xFF556070),
        main = Color(0xFF3B434F),
        deep = Color(0xFF282E38),
        ink = Color.White,
        accentSoft = Color(0xFFFFB240),
        lightInkOnBody = true
    )
}

@Composable
private fun PedalCompactPill(
    text: String,
    active: Boolean,
    activeBg: Color = Color(0xFF1C2026),
    activeInk: Color = Color.White,
    testTag: String? = null,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(20.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) activeBg else Color.Black.copy(alpha = 0.24f))
            .border(
                width = 0.8.dp,
                color = if (active) Color.White else Color.White.copy(alpha = 0.35f),
                shape = RoundedCornerShape(4.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = JetBrainsMonoFont,
            fontSize = 6.8.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) activeInk else Color.White.copy(alpha = 0.86f),
            maxLines = 1
        )
    }
}

private fun formatFreqLabel(hz: Float): String =
    if (hz >= 1000f) String.format("%.1fk", hz / 1000f) else "${hz.roundToInt()} Hz"

private fun logNorm(value: Float, minV: Float, maxV: Float): Float {
    val safe = value.coerceIn(minV, maxV)
    return (log10(safe / minV) / log10(maxV / minV)).coerceIn(0f, 1f)
}

private fun fromLogNorm(norm: Float, minV: Float, maxV: Float): Float =
    (minV * (maxV / minV).pow(norm.coerceIn(0f, 1f))).coerceIn(minV, maxV)

// ── 1. GRAND AUTO-TUNE (Electric Blue Matte Pedal) ──
@Composable
fun GrandTuneBoutiquePedal(
    params: GrandTuneParams,
    trackName: String,
    peakLevel: Float,
    onUpdate: (GrandTuneParams) -> Unit,
    onAutoDetectKey: () -> Unit,
    onOpenPitchEditor: () -> Unit = {}
) {
    val keyLabel = NOTE_NAMES.getOrElse(params.rootNote) { "C" }
    val scaleLabel = params.scale.label

    GrandBoutiquePedalFaceplate(
        title = "Grand Auto-Tune",
        subtitle = "VOCAL PITCH",
        badgeLine = "$keyLabel $scaleLabel • REAL-TIME",
        trackName = trackName,
        palette = GrandPedalPalettes.TuneBlue,
        enabled = params.enabled,
        heroLabel = "RETUNE SPEED",
        heroValueText = "${params.retuneTimeMs.roundToInt()} ms",
        heroNorm = (params.retuneTimeMs / 250f).coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "0", 0.25f to "60", 0.5f to "125", 0.75f to "190", 1f to "250"),
        onHeroNormChange = { n -> onUpdate(params.copy(retuneTimeMs = (n * 250f).coerceIn(0f, 250f))) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec(
                label = "HUMANIZE",
                valueText = "${(params.humanize * 100).roundToInt()}%",
                norm = params.humanize.coerceIn(0f, 1f),
                onNormChange = { onUpdate(params.copy(humanize = it)) }
            ),
            PedalMiniKnobSpec(
                label = "FLEX",
                valueText = "${(params.retuneAmount * 100).roundToInt()}%",
                norm = params.retuneAmount.coerceIn(0f, 1f),
                onNormChange = { onUpdate(params.copy(retuneAmount = it)) }
            ),
            PedalMiniKnobSpec(
                label = "FORMANT",
                valueText = "${(params.formantCorr * 100).roundToInt()}%",
                norm = params.formantCorr.coerceIn(0f, 1f),
                onNormChange = { onUpdate(params.copy(formantCorr = it)) }
            )
        ),
        mix = params.mix,
        onMix = { onUpdate(params.copy(mix = it)) },
        presets = listOf(
            PedalPresetEntry("Tight Trap") { onUpdate(params.copy(retuneTimeMs = 5f, retuneAmount = 1f, humanize = 0.05f, formantCorr = 1f, mix = 1f)) },
            PedalPresetEntry("Smooth Pop") { onUpdate(params.copy(retuneTimeMs = 28f, retuneAmount = 0.92f, humanize = 0.25f, formantCorr = 1f, mix = 0.9f)) },
            PedalPresetEntry("Natural Vocal") { onUpdate(params.copy(retuneTimeMs = 65f, retuneAmount = 0.75f, humanize = 0.45f, formantCorr = 0.9f, mix = 0.8f)) },
            PedalPresetEntry("Hard Robot") { onUpdate(params.copy(retuneTimeMs = 0f, retuneAmount = 1f, humanize = 0f, formantCorr = 1f, mix = 1f)) }
        ),
        peakLevel = peakLevel,
        visualKind = PedalVisualKind.TUNE_CURVE,
        visualParamA = (1f - params.retuneTimeMs / 250f).coerceIn(0f, 1f),
        visualParamB = params.retuneAmount,
        extraLeftContent = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    PedalCompactPill(
                        text = "KEY:$keyLabel",
                        active = true,
                        testTag = "tune_key_cycle_pill"
                    ) {
                        val nextRoot = (params.rootNote + 1) % NOTE_NAMES.size
                        onUpdate(params.copy(rootNote = nextRoot))
                    }
                    PedalCompactPill(
                        text = scaleLabel.take(6).uppercase(),
                        active = false,
                        testTag = "tune_scale_cycle_pill"
                    ) {
                        val scales = MusicalScale.entries
                        val nextIdx = (scales.indexOf(params.scale) + 1) % scales.size
                        val nextScale = scales[nextIdx]
                        onUpdate(params.copy(scale = nextScale, enabledNotes = nextScale.intervals))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    PedalCompactPill(
                        text = "AUTO KEY",
                        active = params.autoDetect,
                        activeBg = Color(0xFF0B3A63),
                        testTag = "tune_auto_key_pill"
                    ) {
                        onUpdate(params.copy(autoDetect = true))
                        onAutoDetectKey()
                    }
                    PedalCompactPill(
                        text = "CLIP EDITOR",
                        active = true,
                        activeBg = Color(0xFFFFB240),
                        activeInk = Color(0xFF1A140A),
                        testTag = "tune_clip_editor_pill",
                        onClick = onOpenPitchEditor
                    )
                }
            }
        },
        layoutMode = PedalLayoutMode.CYCLE_RACK,
        onToggleEnabled = { onUpdate(params.copy(enabled = !params.enabled)) }
    )
}

// ── 2. GRAND EQ — PEQ 2 (Studio Emerald Matte Pedal) ──
@Composable
fun GrandPeq2BoutiquePedal(
    params: Peq2Params,
    trackName: String,
    peakLevel: Float,
    onUpdate: (Peq2Params) -> Unit
) {
    val bandMap = remember { listOf(1, 2, 4, 6) }
    val bandLabels = remember { listOf("LOW", "L-M", "H-M", "HI") }
    val ranges = remember { listOf(20f to 350f, 120f to 1400f, 700f to 7000f, 3000f to 20000f) }
    var activeSlot by remember { mutableIntStateOf(0) }

    val realIdx = bandMap[activeSlot]
    val band = params.bands.getOrNull(realIdx) ?: EqBand(100f, 0f, 1.0f, FilterType.PEAK)
    val (fMin, fMax) = ranges[activeSlot]

    fun patchBand(transform: (EqBand) -> EqBand) {
        val list = params.bands.toMutableList()
        if (realIdx in list.indices) {
            list[realIdx] = transform(list[realIdx])
        }
        onUpdate(params.copy(bands = list))
    }

    val lowG = params.bands.getOrNull(1)?.gainDb ?: 0f
    val hiG = params.bands.getOrNull(6)?.gainDb ?: 0f

    GrandBoutiquePedalFaceplate(
        title = "Grand EQ",
        subtitle = "4-BAND TONE",
        badgeLine = "${bandLabels[activeSlot]} • ${formatFreqLabel(band.freqHz)}",
        trackName = trackName,
        palette = GrandPedalPalettes.EqEmerald,
        enabled = params.enabled,
        heroLabel = "${bandLabels[activeSlot]} GAIN",
        heroValueText = String.format("%+.1f dB", band.gainDb),
        heroNorm = ((band.gainDb + 15f) / 30f).coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "-15", 0.25f to "-7", 0.5f to "0", 0.75f to "+7", 1f to "+15"),
        onHeroNormChange = { n -> patchBand { it.copy(gainDb = (n * 30f - 15f).coerceIn(-15f, 15f)) } },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec(
                label = "FREQ",
                valueText = formatFreqLabel(band.freqHz),
                norm = logNorm(band.freqHz, fMin, fMax),
                onNormChange = { n -> patchBand { it.copy(freqHz = fromLogNorm(n, fMin, fMax)) } }
            ),
            PedalMiniKnobSpec(
                label = "Q WIDTH",
                valueText = String.format("%.2f", band.q),
                norm = ((band.q - 0.3f) / 5.7f).coerceIn(0f, 1f),
                onNormChange = { n -> patchBand { it.copy(q = (0.3f + n * 5.7f).coerceIn(0.3f, 6.0f)) } }
            )
        ),
        mix = 1f,
        showMixSlider = false,
        presets = listOf(
            PedalPresetEntry("Vocal Clear") {
                val list = params.bands.toMutableList()
                if (list.size > 6) {
                    list[1] = list[1].copy(freqHz = 110f, gainDb = -1.5f)
                    list[2] = list[2].copy(freqHz = 360f, gainDb = -2.5f)
                    list[4] = list[4].copy(freqHz = 2800f, gainDb = 2.5f)
                    list[6] = list[6].copy(freqHz = 11000f, gainDb = 3.0f)
                }
                onUpdate(params.copy(bands = list))
            },
            PedalPresetEntry("Warm Body") {
                val list = params.bands.toMutableList()
                if (list.size > 6) {
                    list[1] = list[1].copy(freqHz = 120f, gainDb = 3.0f)
                    list[2] = list[2].copy(freqHz = 420f, gainDb = 1.2f)
                    list[4] = list[4].copy(freqHz = 2500f, gainDb = -0.8f)
                    list[6] = list[6].copy(freqHz = 10000f, gainDb = 0.5f)
                }
                onUpdate(params.copy(bands = list))
            },
            PedalPresetEntry("Air & Shine") {
                val list = params.bands.toMutableList()
                if (list.size > 6) {
                    list[1] = list[1].copy(freqHz = 100f, gainDb = -1.0f)
                    list[2] = list[2].copy(freqHz = 400f, gainDb = -1.5f)
                    list[4] = list[4].copy(freqHz = 3500f, gainDb = 2.0f)
                    list[6] = list[6].copy(freqHz = 12000f, gainDb = 4.5f)
                }
                onUpdate(params.copy(bands = list))
            },
            PedalPresetEntry("Flat Reset") {
                val list = params.bands.map { it.copy(gainDb = 0f) }
                onUpdate(params.copy(bands = list))
            }
        ),
        peakLevel = peakLevel,
        visualKind = PedalVisualKind.EQ_CURVE,
        visualParamA = ((lowG + 15f) / 30f).coerceIn(0f, 1f),
        visualParamB = ((hiG + 15f) / 30f).coerceIn(0f, 1f),
        extraLeftContent = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                bandLabels.forEachIndexed { idx, lbl ->
                    PedalCompactPill(
                        text = lbl,
                        active = activeSlot == idx,
                        testTag = "eq_band_pill_${lbl.lowercase()}"
                    ) { activeSlot = idx }
                }
            }
        },
        layoutMode = PedalLayoutMode.VERTICAL_FADERS,
        onToggleEnabled = { onUpdate(params.copy(enabled = !params.enabled)) }
    )
}

// ── 2b. GRAND EQ — Dedicated GrandEqParams (Studio Emerald Matte Pedal) ──
@Composable
fun GrandEqDirectBoutiquePedal(
    params: GrandEqParams,
    trackName: String,
    peakLevel: Float,
    onUpdate: (GrandEqParams) -> Unit
) {
    val bandLabels = remember { listOf("LOW", "L-M", "H-M", "HI") }
    var activeSlot by remember { mutableIntStateOf(0) }

    val activeGain = when (activeSlot) {
        0 -> params.lowDb
        1 -> params.lowMidDb
        2 -> params.highMidDb
        else -> params.airDb
    }

    fun setBand(slot: Int, g: Float) {
        val clamped = g.coerceIn(-12f, 12f)
        onUpdate(
            when (slot) {
                0 -> params.copy(lowDb = clamped)
                1 -> params.copy(lowMidDb = clamped)
                2 -> params.copy(highMidDb = clamped)
                else -> params.copy(airDb = clamped)
            }
        )
    }

    GrandBoutiquePedalFaceplate(
        title = "Grand EQ",
        subtitle = "MASTER TONE",
        badgeLine = "${bandLabels[activeSlot]} • MUSICAL SHELF",
        trackName = trackName,
        palette = GrandPedalPalettes.EqEmerald,
        enabled = params.enabled,
        heroLabel = "${bandLabels[activeSlot]} GAIN",
        heroValueText = String.format("%+.1f dB", activeGain),
        heroNorm = ((activeGain + 12f) / 24f).coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "-12", 0.25f to "-6", 0.5f to "0", 0.75f to "+6", 1f to "+12"),
        onHeroNormChange = { n -> setBand(activeSlot, n * 24f - 12f) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("LOW", String.format("%+.1f", params.lowDb), ((params.lowDb + 12f) / 24f).coerceIn(0f, 1f)) { n -> setBand(0, n * 24f - 12f) },
            PedalMiniKnobSpec("L-MID", String.format("%+.1f", params.lowMidDb), ((params.lowMidDb + 12f) / 24f).coerceIn(0f, 1f)) { n -> setBand(1, n * 24f - 12f) },
            PedalMiniKnobSpec("H-MID", String.format("%+.1f", params.highMidDb), ((params.highMidDb + 12f) / 24f).coerceIn(0f, 1f)) { n -> setBand(2, n * 24f - 12f) },
            PedalMiniKnobSpec("AIR", String.format("%+.1f", params.airDb), ((params.airDb + 12f) / 24f).coerceIn(0f, 1f)) { n -> setBand(3, n * 24f - 12f) }
        ),
        mix = 1f,
        showMixSlider = false,
        presets = listOf(
            PedalPresetEntry("Vocal Clear") { onUpdate(params.copy(lowDb = -1.5f, lowMidDb = -2.0f, highMidDb = 2.0f, airDb = 3.0f)) },
            PedalPresetEntry("Warm Body") { onUpdate(params.copy(lowDb = 2.5f, lowMidDb = 1.0f, highMidDb = -0.5f, airDb = 0.5f)) },
            PedalPresetEntry("Air & Shine") { onUpdate(params.copy(lowDb = -0.5f, lowMidDb = -1.0f, highMidDb = 1.8f, airDb = 4.0f)) },
            PedalPresetEntry("Flat Reset") { onUpdate(params.copy(lowDb = 0f, lowMidDb = 0f, highMidDb = 0f, airDb = 0f)) }
        ),
        peakLevel = peakLevel,
        visualKind = PedalVisualKind.EQ_CURVE,
        visualParamA = ((params.lowDb + 12f) / 24f).coerceIn(0f, 1f),
        visualParamB = ((params.airDb + 12f) / 24f).coerceIn(0f, 1f),
        extraLeftContent = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                bandLabels.forEachIndexed { idx, lbl ->
                    PedalCompactPill(text = lbl, active = activeSlot == idx) { activeSlot = idx }
                }
            }
        },
        layoutMode = PedalLayoutMode.VERTICAL_FADERS,
        showHeroInFaders = false,
        onToggleEnabled = { onUpdate(params.copy(enabled = !params.enabled)) }
    )
}

// ── 3. GRAND COMPRESSOR (Vintage Crimson Matte Pedal) ──
@Composable
fun GrandCompBoutiquePedal(
    enabled: Boolean,
    trackName: String,
    thresholdDb: Float,
    ratio: Float,
    attackMs: Float,
    releaseMs: Float,
    makeupDb: Float,
    mix: Float,
    grDb: Float,
    peakLevel: Float,
    onToggleEnabled: () -> Unit,
    onThreshold: (Float) -> Unit,
    onRatio: (Float) -> Unit,
    onAttack: (Float) -> Unit,
    onRelease: (Float) -> Unit,
    onMakeup: (Float) -> Unit,
    onMix: (Float) -> Unit
) {
    GrandBoutiquePedalFaceplate(
        title = "Grand Compressor",
        subtitle = "DYNAMICS",
        badgeLine = String.format("GR %+.1f dB • STEREO", grDb),
        trackName = trackName,
        palette = GrandPedalPalettes.CompCrimson,
        enabled = enabled,
        heroLabel = "THRESHOLD",
        heroValueText = "${thresholdDb.roundToInt()} dB",
        heroNorm = ((thresholdDb + 48f) / 48f).coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "-48", 0.25f to "-36", 0.5f to "-24", 0.75f to "-12", 1f to "0"),
        onHeroNormChange = { n -> onThreshold((n * 48f - 48f).coerceIn(-48f, 0f)) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec(
                label = "RATIO",
                valueText = String.format("%.1f:1", ratio),
                norm = ((ratio - 1f) / 19f).coerceIn(0f, 1f),
                onNormChange = { onRatio((1f + it * 19f).coerceIn(1f, 20f)) }
            ),
            PedalMiniKnobSpec(
                label = "ATTACK",
                valueText = if (attackMs < 10f) String.format("%.1f ms", attackMs) else "${attackMs.roundToInt()} ms",
                norm = logNorm(attackMs, 0.1f, 100f),
                onNormChange = { onAttack(fromLogNorm(it, 0.1f, 100f)) }
            ),
            PedalMiniKnobSpec(
                label = "RELEASE",
                valueText = "${releaseMs.roundToInt()} ms",
                norm = logNorm(releaseMs, 10f, 500f),
                onNormChange = { onRelease(fromLogNorm(it, 10f, 500f)) }
            ),
            PedalMiniKnobSpec(
                label = "MAKEUP",
                valueText = String.format("%+.1f dB", makeupDb),
                norm = ((makeupDb + 12f) / 24f).coerceIn(0f, 1f),
                onNormChange = { onMakeup((it * 24f - 12f).coerceIn(-12f, 12f)) }
            )
        ),
        mix = mix,
        onMix = onMix,
        presets = listOf(
            PedalPresetEntry("Vocal Clear") { onThreshold(-18f); onRatio(4f); onAttack(10f); onRelease(120f); onMakeup(3f); onMix(1f) },
            PedalPresetEntry("Punchy Bus") { onThreshold(-14f); onRatio(3f); onAttack(25f); onRelease(90f); onMakeup(2f); onMix(0.85f) },
            PedalPresetEntry("Gentle Glue") { onThreshold(-16f); onRatio(2f); onAttack(18f); onRelease(160f); onMakeup(1.5f); onMix(0.75f) },
            PedalPresetEntry("Heavy Squeeze") { onThreshold(-26f); onRatio(8f); onAttack(4f); onRelease(80f); onMakeup(6f); onMix(1f) }
        ),
        peakLevel = peakLevel,
        grDb = grDb,
        visualKind = PedalVisualKind.COMP_CURVE,
        visualParamA = ((thresholdDb + 48f) / 48f).coerceIn(0f, 1f),
        visualParamB = ((ratio - 1f) / 19f).coerceIn(0f, 1f),
        layoutMode = PedalLayoutMode.TWIN_DIALS,
        onToggleEnabled = onToggleEnabled
    )
}

// ── 4. GRAND REVERB (Boutique Magenta Matte Pedal) ──
@Composable
fun GrandReverbBoutiquePedal(
    enabled: Boolean,
    trackName: String,
    preDelayMs: Float,
    roomSize: Float,
    decay: Float,
    damping: Float,
    width: Float,
    mix: Float,
    peakLevel: Float,
    onToggleEnabled: () -> Unit,
    onPreDelay: (Float) -> Unit,
    onSize: (Float) -> Unit,
    onDecay: (Float) -> Unit,
    onDamping: (Float) -> Unit,
    onWidth: (Float) -> Unit,
    onMix: (Float) -> Unit
) {
    val decaySec = 0.3f + decay.coerceIn(0f, 1f) * 5.7f
    GrandBoutiquePedalFaceplate(
        title = "Grand Reverb",
        subtitle = "VOCAL SPACE",
        badgeLine = "STEREO HALL • DIFFUSED",
        trackName = trackName,
        palette = GrandPedalPalettes.ReverbMagenta,
        enabled = enabled,
        heroLabel = "DECAY",
        heroValueText = String.format("%.1f s", decaySec),
        heroNorm = decay.coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "0.3", 0.25f to "1.7", 0.5f to "3.1", 0.75f to "4.6", 1f to "6.0"),
        onHeroNormChange = { onDecay(it.coerceIn(0.05f, 0.98f)) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec(
                label = "PRE-DELAY",
                valueText = "${preDelayMs.roundToInt()} ms",
                norm = (preDelayMs / 150f).coerceIn(0f, 1f),
                onNormChange = { onPreDelay((it * 150f).coerceIn(0f, 150f)) }
            ),
            PedalMiniKnobSpec(
                label = "SIZE",
                valueText = "${(roomSize * 100).roundToInt()}%",
                norm = roomSize.coerceIn(0f, 1f),
                onNormChange = { onSize(it.coerceIn(0.05f, 1f)) }
            ),
            PedalMiniKnobSpec(
                label = "DAMPING",
                valueText = "${(damping * 100).roundToInt()}%",
                norm = damping.coerceIn(0f, 1f),
                onNormChange = { onDamping(it.coerceIn(0f, 1f)) }
            ),
            PedalMiniKnobSpec(
                label = "WIDTH",
                valueText = "${(width * 100).roundToInt()}%",
                norm = (width / 1.5f).coerceIn(0f, 1f),
                onNormChange = { onWidth((it * 1.5f).coerceIn(0f, 1.5f)) }
            )
        ),
        mix = mix,
        onMix = onMix,
        presets = listOf(
            PedalPresetEntry("Vocal Hall") { onPreDelay(35f); onSize(0.70f); onDecay(0.50f); onDamping(0.40f); onWidth(1.0f); onMix(0.28f) },
            PedalPresetEntry("Tight Room") { onPreDelay(12f); onSize(0.35f); onDecay(0.22f); onDamping(0.55f); onWidth(0.75f); onMix(0.18f) },
            PedalPresetEntry("Lush Plate") { onPreDelay(24f); onSize(0.65f); onDecay(0.62f); onDamping(0.28f); onWidth(1.25f); onMix(0.35f) },
            PedalPresetEntry("Dream Space") { onPreDelay(55f); onSize(0.92f); onDecay(0.88f); onDamping(0.32f); onWidth(1.45f); onMix(0.48f) }
        ),
        peakLevel = peakLevel,
        visualKind = PedalVisualKind.REVERB_RIPPLES,
        visualParamA = roomSize,
        visualParamB = damping,
        onToggleEnabled = onToggleEnabled
    )
}

// ── 5. GRAND DELAY (Deep Teal Matte Pedal) ──
@Composable
fun GrandDelayBoutiquePedal(
    params: PingPongDelayParams,
    trackName: String,
    peakLevel: Float,
    onUpdate: (PingPongDelayParams) -> Unit
) {
    val timeText = if (params.timeMs >= 1000f) String.format("%.2f s", params.timeMs / 1000f) else "${params.timeMs.roundToInt()} ms"
    GrandBoutiquePedalFaceplate(
        title = "Grand Delay",
        subtitle = "PING-PONG",
        badgeLine = "STEREO ECHO • ANALOG TONE",
        trackName = trackName,
        palette = GrandPedalPalettes.DelayTeal,
        enabled = params.enabled,
        heroLabel = "TIME",
        heroValueText = timeText,
        heroNorm = logNorm(params.timeMs, 40f, 1200f),
        heroScaleLabels = listOf(0f to "40", 0.25f to "95", 0.5f to "220", 0.75f to "510", 1f to "1.2s"),
        onHeroNormChange = { onUpdate(params.copy(timeMs = fromLogNorm(it, 40f, 1200f))) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec(
                label = "FEEDBACK",
                valueText = "${(params.feedback * 100).roundToInt()}%",
                norm = (params.feedback / 0.9f).coerceIn(0f, 1f),
                onNormChange = { onUpdate(params.copy(feedback = (it * 0.9f).coerceIn(0f, 0.9f))) }
            ),
            PedalMiniKnobSpec(
                label = "TONE",
                valueText = "${(params.tone * 100).roundToInt()}%",
                norm = params.tone.coerceIn(0f, 1f),
                onNormChange = { onUpdate(params.copy(tone = it.coerceIn(0f, 1f))) }
            )
        ),
        mix = params.mix,
        onMix = { onUpdate(params.copy(mix = it)) },
        presets = listOf(
            PedalPresetEntry("Vocal Slap") { onUpdate(params.copy(timeMs = 115f, feedback = 0.22f, tone = 0.65f, mix = 0.22f)) },
            PedalPresetEntry("Quarter Bounce") { onUpdate(params.copy(timeMs = 375f, feedback = 0.42f, tone = 0.60f, mix = 0.28f)) },
            PedalPresetEntry("Dub Echo") { onUpdate(params.copy(timeMs = 500f, feedback = 0.68f, tone = 0.35f, mix = 0.38f)) },
            PedalPresetEntry("Warm Tape") { onUpdate(params.copy(timeMs = 280f, feedback = 0.48f, tone = 0.42f, mix = 0.26f)) }
        ),
        peakLevel = peakLevel,
        visualKind = PedalVisualKind.DELAY_TAPS,
        visualParamA = logNorm(params.timeMs, 40f, 1200f),
        visualParamB = params.feedback,
        layoutMode = PedalLayoutMode.TWIN_DIALS,
        onToggleEnabled = { onUpdate(params.copy(enabled = !params.enabled)) }
    )
}

// ── 6. GRAND CHORUS (Royal Indigo Matte Pedal) ──
@Composable
fun GrandChorusBoutiquePedal(
    title: String = "Grand Chorus",
    badgeLine: String = "STEREO VOICES • LFO",
    enabled: Boolean,
    trackName: String,
    rateHz: Float,
    depth: Float,
    mix: Float,
    extraKnobs: List<PedalMiniKnobSpec> = emptyList(),
    peakLevel: Float,
    onToggleEnabled: () -> Unit,
    onRate: (Float) -> Unit,
    onDepth: (Float) -> Unit,
    onMix: (Float) -> Unit
) {
    GrandBoutiquePedalFaceplate(
        title = title,
        subtitle = "MODULATION",
        badgeLine = badgeLine,
        trackName = trackName,
        palette = GrandPedalPalettes.ChorusIndigo,
        enabled = enabled,
        heroLabel = "RATE",
        heroValueText = String.format("%.2f Hz", rateHz),
        heroNorm = logNorm(rateHz, 0.05f, 6f),
        heroScaleLabels = listOf(0f to "0.05", 0.25f to "0.2", 0.5f to "0.55", 0.75f to "1.8", 1f to "6.0"),
        onHeroNormChange = { onRate(fromLogNorm(it, 0.05f, 6f)) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec(
                label = "DEPTH",
                valueText = "${(depth * 100).roundToInt()}%",
                norm = depth.coerceIn(0f, 1f),
                onNormChange = { onDepth(it.coerceIn(0f, 1f)) }
            )
        ) + extraKnobs,
        mix = mix,
        onMix = onMix,
        presets = listOf(
            PedalPresetEntry("Rich Vocal") { onRate(0.85f); onDepth(0.45f); onMix(0.32f) },
            PedalPresetEntry("Subtle Wide") { onRate(0.45f); onDepth(0.30f); onMix(0.24f) },
            PedalPresetEntry("Lush Ensemble") { onRate(1.15f); onDepth(0.72f); onMix(0.48f) },
            PedalPresetEntry("Fast Shimmer") { onRate(3.2f); onDepth(0.55f); onMix(0.40f) }
        ),
        peakLevel = peakLevel,
        visualKind = PedalVisualKind.CHORUS_WAVE,
        visualParamA = logNorm(rateHz, 0.05f, 6f),
        visualParamB = depth,
        onToggleEnabled = onToggleEnabled
    )
}

// ── 7. GRAND FLANGER (Warm Amber-Gold Matte Pedal) ──
@Composable
fun GrandFlangerBoutiquePedal(
    params: FlangerParams,
    trackName: String,
    peakLevel: Float,
    onUpdate: (FlangerParams) -> Unit
) {
    GrandBoutiquePedalFaceplate(
        title = "Grand Flanger",
        subtitle = "SWEEP COMB",
        badgeLine = "ZERO-THRU • STEREO",
        trackName = trackName,
        palette = GrandPedalPalettes.FlangerAmber,
        enabled = params.enabled,
        heroLabel = "RATE",
        heroValueText = String.format("%.2f Hz", params.rateHz),
        heroNorm = logNorm(params.rateHz, 0.05f, 5f),
        heroScaleLabels = listOf(0f to "0.05", 0.25f to "0.2", 0.5f to "0.5", 0.75f to "1.6", 1f to "5.0"),
        onHeroNormChange = { onUpdate(params.copy(rateHz = fromLogNorm(it, 0.05f, 5f))) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec(
                label = "DEPTH",
                valueText = "${(params.depth * 100).roundToInt()}%",
                norm = params.depth.coerceIn(0f, 1f),
                onNormChange = { onUpdate(params.copy(depth = it.coerceIn(0f, 1f))) }
            ),
            PedalMiniKnobSpec(
                label = "FEEDBACK",
                valueText = "${(params.feedback * 100).roundToInt()}%",
                norm = (params.feedback / 0.9f).coerceIn(0f, 1f),
                onNormChange = { onUpdate(params.copy(feedback = (it * 0.9f).coerceIn(0f, 0.9f))) }
            )
        ),
        mix = params.mix,
        onMix = { onUpdate(params.copy(mix = it)) },
        presets = listOf(
            PedalPresetEntry("Jet Sweep") { onUpdate(params.copy(rateHz = 0.35f, depth = 0.75f, feedback = 0.68f, mix = 0.45f)) },
            PedalPresetEntry("Subtle Thick") { onUpdate(params.copy(rateHz = 0.65f, depth = 0.38f, feedback = 0.28f, mix = 0.26f)) },
            PedalPresetEntry("Classic Tape") { onUpdate(params.copy(rateHz = 0.22f, depth = 0.60f, feedback = 0.50f, mix = 0.35f)) },
            PedalPresetEntry("Wild Space") { onUpdate(params.copy(rateHz = 1.85f, depth = 0.88f, feedback = 0.78f, mix = 0.52f)) }
        ),
        peakLevel = peakLevel,
        visualKind = PedalVisualKind.FLANGER_COMB,
        visualParamA = logNorm(params.rateHz, 0.05f, 5f),
        visualParamB = params.depth,
        onToggleEnabled = { onUpdate(params.copy(enabled = !params.enabled)) }
    )
}

// ── 9. GRAND LIMITER (Slate Charcoal Matte Pedal) ──
@Composable
fun GrandLimiterBoutiquePedal(
    enabled: Boolean,
    trackName: String,
    thresholdDb: Float,
    ceilingDb: Float,
    releaseMs: Float,
    extraKnobs: List<PedalMiniKnobSpec> = emptyList(),
    grDb: Float,
    peakLevel: Float,
    onToggleEnabled: () -> Unit,
    onThreshold: (Float) -> Unit,
    onCeiling: (Float) -> Unit,
    onRelease: (Float) -> Unit
) {
    GrandBoutiquePedalFaceplate(
        title = "Grand Limiter",
        subtitle = "BRICKWALL",
        badgeLine = String.format("CEIL %.1f dB • GR %+.1f", ceilingDb, grDb),
        trackName = trackName,
        palette = GrandPedalPalettes.LimiterSlate,
        enabled = enabled,
        heroLabel = "THRESHOLD",
        heroValueText = String.format("%.1f dB", thresholdDb),
        heroNorm = ((thresholdDb + 24f) / 24f).coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "-24", 0.25f to "-18", 0.5f to "-12", 0.75f to "-6", 1f to "0"),
        onHeroNormChange = { onThreshold((it * 24f - 24f).coerceIn(-24f, 0f)) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec(
                label = "CEILING",
                valueText = String.format("%.1f dB", ceilingDb),
                norm = ((ceilingDb + 6f) / 6f).coerceIn(0f, 1f),
                onNormChange = { onCeiling((it * 6f - 6f).coerceIn(-6f, 0f)) }
            ),
            PedalMiniKnobSpec(
                label = "RELEASE",
                valueText = "${releaseMs.roundToInt()} ms",
                norm = logNorm(releaseMs, 10f, 400f),
                onNormChange = { onRelease(fromLogNorm(it, 10f, 400f)) }
            )
        ) + extraKnobs,
        mix = 1f,
        showMixSlider = false,
        presets = listOf(
            PedalPresetEntry("Safe Master") { onThreshold(-3.0f); onCeiling(-0.3f); onRelease(80f) },
            PedalPresetEntry("Vocal Catch") { onThreshold(-6.0f); onCeiling(-0.5f); onRelease(60f) },
            PedalPresetEntry("Loud Club") { onThreshold(-9.5f); onCeiling(-0.1f); onRelease(45f) },
            PedalPresetEntry("Transparent") { onThreshold(-2.0f); onCeiling(-0.6f); onRelease(120f) }
        ),
        peakLevel = peakLevel,
        grDb = grDb,
        visualKind = PedalVisualKind.LIMITER_WALL,
        visualParamA = ((thresholdDb + 24f) / 24f).coerceIn(0f, 1f),
        visualParamB = ((ceilingDb + 6f) / 6f).coerceIn(0f, 1f),
        layoutMode = PedalLayoutMode.TWIN_DIALS,
        onToggleEnabled = onToggleEnabled
    )
}
