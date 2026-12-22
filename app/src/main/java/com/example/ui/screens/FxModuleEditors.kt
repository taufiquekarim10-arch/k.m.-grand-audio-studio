package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlin.math.abs

/**
 * Complete editors for ALL 28 Audio Evolution Mobile FX modules styled directly
 * after the user's reference screenshots (Compressor, Equalizer, 5-Band MBC, Reverb, Vocal Tune Pro).
 */
@Composable
fun FxModuleEditorContent(
    fxType: FxType,
    chain: TrackFxChain,
    meters: MeterSnapshot,
    trackId: String,
    onUpdateFx: ((TrackFxChain) -> TrackFxChain) -> Unit,
    onOpenTunePro: (Boolean) -> Unit,
    track: StudioTrack? = null,
    selectedClipId: String? = null,
    playheadSec: Double = 0.0,
    onSeek: ((Double) -> Unit)? = null
) {
    val grDb = meters.trackGrDb[trackId] ?: 0f
    val mbGr = meters.trackMbGr[trackId] ?: Triple(0f, 0f, 0f)

    when (fxType) {
        FxType.GRAND_TUNE -> GrandTuneInlineEditor(
            p = chain.grandTune,
            meters = meters,
            onChange = { next -> onUpdateFx { it.copy(grandTune = next) } },
            onOpenTunePro = onOpenTunePro
        )
        FxType.VOCAL_TUNE_LITE -> VocalTuneLiteEditor(
            p = chain.vocalTuneLite,
            onChange = { next -> onUpdateFx { it.copy(vocalTuneLite = next) } },
            track = track,
            selectedClipId = selectedClipId,
            playheadSec = playheadSec,
            meters = meters,
            onSeek = onSeek,
            onOpenTunePro = onOpenTunePro
        )
        FxType.GRAND_REVERB -> GrandReverbEditor(
            p = chain.grandReverb,
            onChange = { next -> onUpdateFx { it.copy(grandReverb = next) } }
        )
        FxType.GRAND_DELAY -> GrandDelayEditor(
            p = chain.grandDelay,
            onChange = { next -> onUpdateFx { it.copy(grandDelay = next) } }
        )
        FxType.GRAND_COMPRESSOR -> GrandCompressorEditor(
            p = chain.grandCompressor,
            liveGrDb = grDb,
            onChange = { next -> onUpdateFx { it.copy(grandCompressor = next) } }
        )
        FxType.GRAND_EQ -> GrandEqEditor(
            p = chain.grandEq,
            onChange = { next -> onUpdateFx { it.copy(grandEq = next) } }
        )
        FxType.GRAND_LIMITER -> GrandLimiterEditor(
            p = chain.grandLimiter,
            liveGrDb = grDb,
            onChange = { next -> onUpdateFx { it.copy(grandLimiter = next) } }
        )
        FxType.GRAND_SATURATOR -> GrandSaturatorEditor(
            p = chain.grandSaturator,
            onChange = { next -> onUpdateFx { it.copy(grandSaturator = next) } }
        )
        FxType.GRAND_CHORUS -> GrandChorusEditor(
            p = chain.grandChorus,
            onChange = { next -> onUpdateFx { it.copy(grandChorus = next) } }
        )
        FxType.GRAND_DE_ESSER -> GrandDeEsserEditor(
            p = chain.grandDeEsser,
            onChange = { next -> onUpdateFx { it.copy(grandDeEsser = next) } }
        )
        FxType.GRAND_GATE -> GrandGateEditor(
            p = chain.grandGate,
            onChange = { next -> onUpdateFx { it.copy(grandGate = next) } }
        )
        FxType.GRAND_DENOISER -> GrandDenoiserEditor(
            p = chain.grandDenoiser,
            onChange = { next -> onUpdateFx { it.copy(grandDenoiser = next) } }
        )
        FxType.GRAND_HARMONIZER -> GrandHarmonizerEditor(
            p = chain.grandHarmonizer,
            onChange = { next -> onUpdateFx { it.copy(grandHarmonizer = next) } }
        )
        FxType.COMPRESSOR -> CompressorEditor(
            p = chain.compressor,
            liveGrDb = grDb,
            grHistory = meters.grHistory,
            onChange = { next -> onUpdateFx { it.copy(compressor = next) } }
        )
        FxType.PEQ_2 -> Peq2Editor(
            p = chain.peq2,
            onChange = { next -> onUpdateFx { it.copy(peq2 = next) } }
        )
        FxType.MULTIBAND_COMP -> MultibandCompEditor(
            p = chain.multibandComp,
            mbGr = mbGr,
            onChange = { next -> onUpdateFx { it.copy(multibandComp = next) } }
        )
        FxType.STEREO_REVERB -> StereoReverbEditor(
            p = chain.stereoReverb,
            onChange = { next -> onUpdateFx { it.copy(stereoReverb = next) } }
        )
        FxType.PING_PONG_DELAY -> PingPongDelayEditor(
            p = chain.pingPongDelay,
            onChange = { next -> onUpdateFx { it.copy(pingPongDelay = next) } }
        )
        FxType.EQ_3BAND -> ThreeBandEqEditor(
            p = chain.eq3Band,
            onChange = { next -> onUpdateFx { it.copy(eq3Band = next) } }
        )
        FxType.EQ_4BAND -> FourBandEqEditor(
            p = chain.eq4Band,
            onChange = { next -> onUpdateFx { it.copy(eq4Band = next) } }
        )
        FxType.DYNAMIC_EQ -> DynamicEqEditor(
            p = chain.dynamicEq,
            onChange = { next -> onUpdateFx { it.copy(dynamicEq = next) } }
        )
        FxType.GATE_EXPANDER -> GateExpanderEditor(
            p = chain.gateExpander,
            onChange = { next -> onUpdateFx { it.copy(gateExpander = next) } }
        )
        FxType.LIMITER -> LimiterEditor(
            p = chain.limiter,
            liveGrDb = grDb,
            onChange = { next -> onUpdateFx { it.copy(limiter = next) } }
        )
        FxType.ONE_KNOB_PUNCHY -> OneKnobPunchyEditor(
            p = chain.oneKnobPunchy,
            onChange = { next -> onUpdateFx { it.copy(oneKnobPunchy = next) } }
        )
        FxType.DENOISER -> DenoiserEditor(
            p = chain.denoiser,
            onChange = { next -> onUpdateFx { it.copy(denoiser = next) } }
        )
        FxType.DE_REVERB -> DeReverbEditor(
            p = chain.deReverb,
            onChange = { next -> onUpdateFx { it.copy(deReverb = next) } }
        )
        FxType.VOCAL_HARMONIZER -> HarmonizerEditor(
            p = chain.harmonizer,
            onChange = { next -> onUpdateFx { it.copy(harmonizer = next) } }
        )
        FxType.VOCAL_HARMONIZER_2 -> VocalHarmonizer2Editor(
            p = chain.vocalHarmonizer2,
            onChange = { next -> onUpdateFx { it.copy(vocalHarmonizer2 = next) } }
        )
        FxType.TUNE_EQ -> TuneEqEditor(
            p = chain.tuneEq,
            onChange = { next -> onUpdateFx { it.copy(tuneEq = next) } }
        )
        FxType.VOCAL_ENHANCER -> VocalEnhancerEditor(
            p = chain.vocalEnhancer,
            onChange = { next -> onUpdateFx { it.copy(vocalEnhancer = next) } }
        )
        FxType.DE_ESSER -> DeEsserEditor(
            p = chain.deEsser,
            onChange = { next -> onUpdateFx { it.copy(deEsser = next) } }
        )
        FxType.VOCAL_LEVELER -> VocalLevelerEditor(
            p = chain.vocalLeveler,
            onChange = { next -> onUpdateFx { it.copy(vocalLeveler = next) } }
        )
        FxType.CHORUS -> ChorusEditor(
            p = chain.chorus,
            onChange = { next -> onUpdateFx { it.copy(chorus = next) } }
        )
        FxType.CHORUS_ENSEMBLE -> ChorusEnsembleEditor(
            p = chain.chorusEnsemble,
            onChange = { next -> onUpdateFx { it.copy(chorusEnsemble = next) } }
        )
        FxType.FLANGER -> FlangerEditor(
            p = chain.flanger,
            onChange = { next -> onUpdateFx { it.copy(flanger = next) } }
        )
        FxType.PHASER -> PhaserEditor(
            p = chain.phaser,
            onChange = { next -> onUpdateFx { it.copy(phaser = next) } }
        )
        FxType.TREMOLO -> TremoloEditor(
            p = chain.tremolo,
            onChange = { next -> onUpdateFx { it.copy(tremolo = next) } }
        )
        FxType.GUITAR_AMP -> GuitarAmpEditor(
            p = chain.guitarAmp,
            onChange = { next -> onUpdateFx { it.copy(guitarAmp = next) } }
        )
        FxType.SATURATOR -> SaturatorEditor(
            p = chain.saturator,
            onChange = { next -> onUpdateFx { it.copy(saturator = next) } }
        )
        FxType.TELEPHONE -> TelephoneEditor(
            p = chain.telephone,
            onChange = { next -> onUpdateFx { it.copy(telephone = next) } }
        )
        FxType.UNDERWATER -> UnderwaterEditor(
            p = chain.underwater,
            onChange = { next -> onUpdateFx { it.copy(underwater = next) } }
        )
        FxType.VINTAGE_LOFI -> VintageEditor(
            p = chain.vintage,
            onChange = { next -> onUpdateFx { it.copy(vintage = next) } }
        )
        FxType.H_DELAY -> HDelayEditor(
            p = chain.hDelay,
            onChange = { next -> onUpdateFx { it.copy(hDelay = next) } }
        )
        FxType.LOVE_PHILTER -> LovePhilterEditor(
            p = chain.lovePhilter,
            onChange = { next -> onUpdateFx { it.copy(lovePhilter = next) } }
        )
        FxType.REEVERB_2 -> Reeverb2Editor(
            p = chain.reeverb2,
            onChange = { next -> onUpdateFx { it.copy(reeverb2 = next) } }
        )
        FxType.STEREO_WIDTH -> StereoWidthEditor(
            p = chain.stereoWidth,
            onChange = { next -> onUpdateFx { it.copy(stereoWidth = next) } }
        )
        FxType.STEALTH_DELAY -> StealthDelayEditor(
            p = chain.stealthDelay,
            onChange = { next -> onUpdateFx { it.copy(stealthDelay = next) } }
        )
        FxType.ONE_KNOB_DRIVER -> OneKnobBigEditor(
            title = "ONE-KNOB DRIVER",
            subtitle = "Warm analog saturation & harmonic grit in one dial",
            amount = chain.okDriver.amount,
            accent = fxType.accentColor,
            onChange = { v -> onUpdateFx { it.copy(okDriver = it.okDriver.copy(amount = v)) } }
        )
        FxType.ONE_KNOB_FILTER -> OneKnobBigEditor(
            title = "ONE-KNOB FILTER",
            subtitle = "Left: warm low-pass sweep  •  Center: bypass  •  Right: crisp high-pass",
            amount = chain.okFilter.amount,
            accent = fxType.accentColor,
            onChange = { v -> onUpdateFx { it.copy(okFilter = it.okFilter.copy(amount = v)) } }
        )
        FxType.ONE_KNOB_LOUDER -> OneKnobBigEditor(
            title = "ONE-KNOB LOUDER",
            subtitle = "Instant loudness boost with soft peak limiting",
            amount = chain.okLouder.amount,
            accent = fxType.accentColor,
            onChange = { v -> onUpdateFx { it.copy(okLouder = it.okLouder.copy(amount = v)) } }
        )
        FxType.ONE_KNOB_BRIGHTER -> OneKnobBigEditor(
            title = "ONE-KNOB BRIGHTER",
            subtitle = "Adds silky presence & airy vocal shine",
            amount = chain.okBrighter.amount,
            accent = fxType.accentColor,
            onChange = { v -> onUpdateFx { it.copy(okBrighter = it.okBrighter.copy(amount = v)) } }
        )
        FxType.ONE_KNOB_WIDER -> OneKnobBigEditor(
            title = "ONE-KNOB WIDER",
            subtitle = "Expands stereo image while keeping center solid",
            amount = chain.okWider.amount,
            accent = fxType.accentColor,
            onChange = { v -> onUpdateFx { it.copy(okWider = it.okWider.copy(amount = v)) } }
        )
        FxType.ONE_KNOB_SMOOTHER -> OneKnobBigEditor(
            title = "ONE-KNOB SMOOTHER",
            subtitle = "Tames harsh highs & softens edgy transients",
            amount = chain.okSmoother.amount,
            accent = fxType.accentColor,
            onChange = { v -> onUpdateFx { it.copy(okSmoother = it.okSmoother.copy(amount = v)) } }
        )
        FxType.ONE_KNOB_PUMPER -> OneKnobBigEditor(
            title = "ONE-KNOB PUMPER",
            subtitle = "Rhythmic sidechain pumping groove in one knob",
            amount = chain.okPumper.amount,
            accent = fxType.accentColor,
            onChange = { v -> onUpdateFx { it.copy(okPumper = it.okPumper.copy(amount = v)) } }
        )
    }
}

// --- Image 4 Top-Left: COMPRESSOR (Transfer curve + Live GR trace + Amber knobs) ---
@Composable
private fun CompressorEditor(
    p: CompressorParams,
    liveGrDb: Float,
    grHistory: FloatArray,
    onChange: (CompressorParams) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CompressorCurveGraph(
            thresholdDb = p.thresholdDb,
            ratio = p.ratio,
            kneeDb = p.kneeDb,
            makeupDb = p.makeupDb,
            liveGrDb = liveGrDb,
            grHistory = grHistory,
            accentColor = AccentAmber,
            modifier = Modifier.fillMaxWidth().weight(1f)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF2B2B2B))
                .border(1.dp, Color(0xFF3F3F3F))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RotaryKnob("Threshold", p.thresholdDb, -48f..0f, -18f, { onChange(p.copy(thresholdDb = it)) }, AccentAmber, 44.dp, String.format("%.1fdB", p.thresholdDb))
            RotaryKnob("Ratio", p.ratio, 1f..20f, 3.2f, { onChange(p.copy(ratio = it)) }, AccentAmber, 44.dp, String.format("%.1f:1", p.ratio))
            RotaryKnob("Make-up", p.makeupDb, 0f..18f, 2f, { onChange(p.copy(makeupDb = it)) }, AccentAmber, 44.dp, String.format("%.1fdB", p.makeupDb))
            RotaryKnob("Range", p.rangeDb, 0f..48f, 24f, { onChange(p.copy(rangeDb = it)) }, AccentAmber, 44.dp, "${p.rangeDb.toInt()}dB")
            RotaryKnob("Knee", p.kneeDb, 0f..18f, 6f, { onChange(p.copy(kneeDb = it)) }, AccentAmber, 44.dp, "${p.kneeDb.toInt()}dB")
            RotaryKnob("Hold", p.holdMs, 0f..50f, 2f, { onChange(p.copy(holdMs = it)) }, AccentAmber, 44.dp, "${p.holdMs.toInt()}ms")
            RotaryKnob("Attack", p.attackMs, 0.5f..120f, 3f, { onChange(p.copy(attackMs = it)) }, AccentAmber, 44.dp, String.format("%.1fms", p.attackMs))
            RotaryKnob("Release", p.releaseMs, 10f..600f, 120f, { onChange(p.copy(releaseMs = it)) }, AccentAmber, 44.dp, "${p.releaseMs.toInt()}ms")
            RotaryKnob("Amount", p.amount * 100f, 0f..100f, 100f, { onChange(p.copy(amount = it / 100f)) }, AccentAmber, 44.dp, "${(p.amount * 100).toInt()}%")
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ToggleTag("Lookahead", p.lookahead) { onChange(p.copy(lookahead = !p.lookahead)) }
                ToggleTag("Adaptive", p.adaptive) { onChange(p.copy(adaptive = !p.adaptive)) }
            }
        }
    }
}

// --- Image 4 Top-Right: EQUALIZER (Blue nodes, crisp white curve) ---
@Composable
private fun Peq2Editor(p: Peq2Params, onChange: (Peq2Params) -> Unit) {
    var selBand by remember { mutableIntStateOf(1) }
    val band = p.bands.getOrElse(selBand) { p.bands.first() }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Peq2InteractiveGraph(
            bands = p.bands,
            selectedBand = selBand,
            onSelectBand = { selBand = it },
            onBandChange = { idx, b -> onChange(p.copy(bands = p.bands.toMutableList().apply { set(idx, b) })) },
            modifier = Modifier.fillMaxWidth().weight(1f)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF2B2B2B))
                .border(1.dp, Color(0xFF3F3F3F))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            p.bands.forEachIndexed { i, _ ->
                ToggleTag("B${i + 1}", i == selBand, AccentCyan) { selBand = i }
            }
            RotaryKnob("FREQ", band.freqHz, 30f..18000f, 1000f, { v ->
                onChange(p.copy(bands = p.bands.toMutableList().apply { set(selBand, band.copy(freqHz = v)) }))
            }, AccentCyan, 42.dp, if (band.freqHz >= 1000f) String.format("%.1fk", band.freqHz / 1000f) else "${band.freqHz.toInt()}Hz")
            RotaryKnob("GAIN", band.gainDb, -18f..18f, 0f, { v ->
                onChange(p.copy(bands = p.bands.toMutableList().apply { set(selBand, band.copy(gainDb = v)) }))
            }, AccentCyan, 42.dp, String.format("%+.1fdB", band.gainDb), bipolar = true)
            RotaryKnob("Q", band.q, 0.3f..8f, 1.4f, { v ->
                onChange(p.copy(bands = p.bands.toMutableList().apply { set(selBand, band.copy(q = v)) }))
            }, AccentCyan, 42.dp, String.format("%.2f", band.q))
            ToggleTag(band.type.name.replace("_", " "), true, AccentAmber) {
                val vals = FilterType.entries
                val next = vals[(vals.indexOf(band.type) + 1) % vals.size]
                onChange(p.copy(bands = p.bands.toMutableList().apply { set(selBand, band.copy(type = next)) }))
            }
        }
    }
}

// --- Image 4 Bottom-Left: 5-Band MBC (Sub, Low, Mid, Pres, Air) ---
@Composable
private fun MultibandCompEditor(
    p: MultibandCompParams,
    mbGr: Triple<Float, Float, Float>,
    onChange: (MultibandCompParams) -> Unit
) {
    val bands = listOf(
        Triple("SUB", p.subThreshDb, Color(0xFFF5A65B)) to (abs(mbGr.first) * 0.8f),
        Triple("LOW", p.lowThreshDb, Color(0xFF8BE23E)) to abs(mbGr.first),
        Triple("MID", p.midThreshDb, Color(0xFF39E55A)) to abs(mbGr.second),
        Triple("PRES", p.presThreshDb, Color(0xFF38BDF8)) to (abs(mbGr.third) * 0.85f),
        Triple("AIR", p.highThreshDb, Color(0xFF818CF8)) to abs(mbGr.third)
    )
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Visual 5-Band Vertical Meter Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color(0xFF1A1A1A))
                .border(1.dp, Color(0xFF3E3E3E))
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            bands.forEach { (meta, gr) ->
                val (lbl, thr, col) = meta
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(lbl, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = col)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .weight(1f)
                            .background(Color(0xFF121212))
                            .border(1.dp, col.copy(alpha = 0.6f))
                            .padding(3.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        val thrFrac = ((thr + 48f) / 48f).coerceIn(0.08f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(thrFrac)
                                .background(col.copy(alpha = 0.25f))
                        )
                        val grFrac = (gr / 16f).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .fillMaxHeight(grFrac)
                                .background(col.copy(alpha = 0.85f))
                        )
                    }
                    Text(String.format("%.0fdB", thr), style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = TextSecondary)
                }
            }
        }
        // Bottom Controls Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF2B2B2B))
                .border(1.dp, Color(0xFF3F3F3F))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RotaryKnob("Sub Thr", p.subThreshDb, -48f..0f, -16f, { onChange(p.copy(subThreshDb = it)) }, Color(0xFFF5A65B), 42.dp, "${p.subThreshDb.toInt()}")
            RotaryKnob("Low Thr", p.lowThreshDb, -48f..0f, -18f, { onChange(p.copy(lowThreshDb = it)) }, Color(0xFF8BE23E), 42.dp, "${p.lowThreshDb.toInt()}")
            RotaryKnob("Mid Thr", p.midThreshDb, -48f..0f, -20f, { onChange(p.copy(midThreshDb = it)) }, Color(0xFF39E55A), 42.dp, "${p.midThreshDb.toInt()}")
            RotaryKnob("Pres Thr", p.presThreshDb, -48f..0f, -20f, { onChange(p.copy(presThreshDb = it)) }, Color(0xFF38BDF8), 42.dp, "${p.presThreshDb.toInt()}")
            RotaryKnob("Air Thr", p.highThreshDb, -48f..0f, -22f, { onChange(p.copy(highThreshDb = it)) }, Color(0xFF818CF8), 42.dp, "${p.highThreshDb.toInt()}")
            RotaryKnob("Low Rat", p.lowRatio, 1f..10f, 3.2f, { onChange(p.copy(lowRatio = it)) }, AccentAmber, 42.dp, String.format("%.1f", p.lowRatio))
            RotaryKnob("Mid Rat", p.midRatio, 1f..10f, 2.8f, { onChange(p.copy(midRatio = it)) }, AccentAmber, 42.dp, String.format("%.1f", p.midRatio))
            RotaryKnob("High Rat", p.highRatio, 1f..10f, 3.6f, { onChange(p.copy(highRatio = it)) }, AccentAmber, 42.dp, String.format("%.1f", p.highRatio))
            RotaryKnob("Low Gn", p.lowGainDb, -12f..12f, 1f, { onChange(p.copy(lowGainDb = it)) }, AccentAmber, 42.dp, String.format("%+.1f", p.lowGainDb), bipolar = true)
            RotaryKnob("Mid Gn", p.midGainDb, -12f..12f, 0f, { onChange(p.copy(midGainDb = it)) }, AccentAmber, 42.dp, String.format("%+.1f", p.midGainDb), bipolar = true)
            RotaryKnob("High Gn", p.highGainDb, -12f..12f, 1.5f, { onChange(p.copy(highGainDb = it)) }, AccentAmber, 42.dp, String.format("%+.1f", p.highGainDb), bipolar = true)
        }
    }
}

// --- Image 4 Bottom-Right: REVERB (Orange curve + right knobs + bottom amber pill bars) ---
@Composable
fun StereoReverbEditor(p: StereoReverbParams, onChange: (StereoReverbParams) -> Unit) {
    val curveBands = remember(p.damping, p.mass, p.depth, p.roomSize) {
        listOf(
            EqBand(140f, (p.mass - 0.5f) * 8f, 0.9f, FilterType.LOW_SHELF),
            EqBand(420f, (p.depth - 0.3f) * 10f, 1.1f, FilterType.PEAK),
            EqBand(2200f, -(p.damping - 0.4f) * 12f, 1.0f, FilterType.PEAK),
            EqBand(8500f, -p.damping * 14f, 0.8f, FilterType.HIGH_SHELF)
        )
    }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EqCurveDisplay(
                bands = curveBands,
                accentColor = AccentAmber,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            Column(
                modifier = Modifier
                    .width(96.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF282828))
                    .border(1.dp, Color(0xFF3E3E3E))
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                RotaryKnob("Size", p.roomSize, 0.1f..1f, 0.62f, { onChange(p.copy(roomSize = it)) }, AccentAmber, 44.dp, String.format("%.2fs", 0.3f + p.roomSize * 5.7f))
                ToggleTag("Freeze", p.freeze, AccentCyan) { onChange(p.copy(freeze = !p.freeze)) }
                RotaryKnob("Mass", p.mass, 0f..1f, 0.72f, { onChange(p.copy(mass = it)) }, AccentAmber, 44.dp, "${(p.mass * 200).toInt()}%")
                RotaryKnob("Depth", p.depth, 0f..1f, 0.5f, { onChange(p.copy(depth = it)) }, AccentAmber, 44.dp, "${(p.depth * 100).toInt()}%")
                RotaryKnob("Comp", p.comp, 0f..1f, 0.18f, { onChange(p.copy(comp = it)) }, AccentAmber, 44.dp, "${(p.comp * 100).toInt()}%")
            }
        }
        // Bottom Amber Pill Bars matching Image 4 REVERB (`Dry`, `Wet`, `Width`, `Delay`)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF262626))
                .border(1.dp, Color(0xFF3E3E3E))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AmberPillSlider("Dry", p.dry, 0f..1f, "${(p.dry * 100).toInt()}%", { onChange(p.copy(dry = it)) }, AccentAmber, Modifier.weight(1f))
            AmberPillSlider("Wet", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", { onChange(p.copy(mix = it)) }, AccentAmber, Modifier.weight(1f))
            AmberPillSlider("Width", p.width, 0f..1.5f, "${(p.width * 100).toInt()}%", { onChange(p.copy(width = it)) }, AccentAmber, Modifier.weight(1f))
            AmberPillSlider("Delay", p.preDelayMs, 0f..120f, "${p.preDelayMs.toInt()}ms", { onChange(p.copy(preDelayMs = it)) }, AccentAmber, Modifier.weight(1f))
        }
    }
}

// --- Send B / Insert: Stereo Ping-Pong Delay ---
@Composable
fun PingPongDelayEditor(p: PingPongDelayParams, onChange: (PingPongDelayParams) -> Unit) {
    KnobDeckPanel("STEREO PING-PONG DELAY", "Cross-fed L/R rhythmic echo with analog tone filter") {
        RotaryKnob("Time", p.timeMs, 40f..1200f, 375f, { onChange(p.copy(timeMs = it)) }, AccentAmber, 58.dp, "${p.timeMs.toInt()}ms")
        RotaryKnob("Feedback", p.feedback, 0f..0.92f, 0.42f, { onChange(p.copy(feedback = it)) }, AccentAmber, 58.dp, "${(p.feedback * 100).toInt()}%")
        RotaryKnob("Tone", p.tone, 0f..1f, 0.6f, { onChange(p.copy(tone = it)) }, AccentAmber, 58.dp, "${(p.tone * 100).toInt()}%")
        RotaryKnob("Mix", p.mix, 0f..1f, 0.3f, { onChange(p.copy(mix = it)) }, AccentAmber, 58.dp, "${(p.mix * 100).toInt()}%")
    }
}

// --- New Audio Evolution FX: 3-Band Console EQ, Noise Gate, Tremolo, Guitar Amp ---
@Composable
private fun ThreeBandEqEditor(p: ThreeBandEqParams, onChange: (ThreeBandEqParams) -> Unit) {
    val bands = remember(p) {
        listOf(
            EqBand(120f, p.lowGainDb, 0.9f, FilterType.LOW_SHELF),
            EqBand(p.midFreqHz, p.midGainDb, 1.3f, FilterType.PEAK),
            EqBand(8000f, p.highGainDb, 0.9f, FilterType.HIGH_SHELF)
        )
    }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        EqCurveDisplay(bands, AccentCyan, Modifier.fillMaxWidth().weight(1f))
        Row(
            modifier = Modifier.fillMaxWidth().background(Color(0xFF2B2B2B)).border(1.dp, Color(0xFF3F3F3F)).padding(8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            RotaryKnob("LOW", p.lowGainDb, -15f..15f, 0f, { onChange(p.copy(lowGainDb = it)) }, AccentCyan, 48.dp, String.format("%+.1fdB", p.lowGainDb), bipolar = true)
            RotaryKnob("MID FREQ", p.midFreqHz, 250f..5000f, 1200f, { onChange(p.copy(midFreqHz = it)) }, AccentCyan, 48.dp, "${p.midFreqHz.toInt()}Hz")
            RotaryKnob("MID GAIN", p.midGainDb, -15f..15f, 0f, { onChange(p.copy(midGainDb = it)) }, AccentCyan, 48.dp, String.format("%+.1fdB", p.midGainDb), bipolar = true)
            RotaryKnob("HIGH", p.highGainDb, -15f..15f, 0f, { onChange(p.copy(highGainDb = it)) }, AccentCyan, 48.dp, String.format("%+.1fdB", p.highGainDb), bipolar = true)
        }
    }
}

@Composable
private fun GateExpanderEditor(p: GateExpanderParams, onChange: (GateExpanderParams) -> Unit) {
    KnobDeckPanel("NOISE GATE / EXPANDER", "Cleans room noise & headphone bleed between vocal phrases") {
        RotaryKnob("Threshold", p.thresholdDb, -72f..-6f, -38f, { onChange(p.copy(thresholdDb = it)) }, AccentGreen, 56.dp, "${p.thresholdDb.toInt()}dB")
        RotaryKnob("Ratio", p.ratio, 1.5f..20f, 6f, { onChange(p.copy(ratio = it)) }, AccentGreen, 56.dp, String.format("%.1f:1", p.ratio))
        RotaryKnob("Attack", p.attackMs, 0.5f..40f, 4f, { onChange(p.copy(attackMs = it)) }, AccentGreen, 56.dp, String.format("%.1fms", p.attackMs))
        RotaryKnob("Release", p.releaseMs, 10f..400f, 95f, { onChange(p.copy(releaseMs = it)) }, AccentGreen, 56.dp, "${p.releaseMs.toInt()}ms")
    }
}

@Composable
private fun TremoloEditor(p: TremoloParams, onChange: (TremoloParams) -> Unit) {
    KnobDeckPanel("STEREO TREMOLO", "Rhythmic amplitude modulation with stereo L/R phase offset") {
        RotaryKnob("Rate", p.rateHz, 0.2f..18f, 4.2f, { onChange(p.copy(rateHz = it)) }, AccentAmber, 58.dp, String.format("%.1fHz", p.rateHz))
        RotaryKnob("Depth", p.depth, 0f..1f, 0.55f, { onChange(p.copy(depth = it)) }, AccentAmber, 58.dp, "${(p.depth * 100).toInt()}%")
        RotaryKnob("Phase", p.stereoPhase, 0f..1f, 0.5f, { onChange(p.copy(stereoPhase = it)) }, AccentAmber, 58.dp, "${(p.stereoPhase * 180).toInt()}°")
    }
}

@Composable
private fun GuitarAmpEditor(p: GuitarAmpParams, onChange: (GuitarAmpParams) -> Unit) {
    KnobDeckPanel("GUITAR AMP / OVERDRIVE", "Tube preamp saturation with 3-band tone stack & cabinet filter") {
        RotaryKnob("Gain", p.gain, 0f..1f, 0.55f, { onChange(p.copy(gain = it)) }, AccentRed, 52.dp, "${(p.gain * 100).toInt()}%")
        RotaryKnob("Bass", p.bass, 0f..1f, 0.55f, { onChange(p.copy(bass = it)) }, AccentAmber, 52.dp, "${(p.bass * 100).toInt()}%")
        RotaryKnob("Mid", p.mid, 0f..1f, 0.5f, { onChange(p.copy(mid = it)) }, AccentAmber, 52.dp, "${(p.mid * 100).toInt()}%")
        RotaryKnob("Treble", p.treble, 0f..1f, 0.6f, { onChange(p.copy(treble = it)) }, AccentAmber, 52.dp, "${(p.treble * 100).toInt()}%")
        RotaryKnob("Cabinet", p.cabinet, 0f..1f, 0.7f, { onChange(p.copy(cabinet = it)) }, AccentAmber, 52.dp, "${(p.cabinet * 100).toInt()}%")
        RotaryKnob("Mix", p.mix, 0f..1f, 1f, { onChange(p.copy(mix = it)) }, AccentAmber, 52.dp, "${(p.mix * 100).toInt()}%")
    }
}

// --- Remaining Vocal, EQ, Dynamics, Mod & Creative Editors ---
@Composable
private fun GrandTuneInlineEditor(
    p: GrandTuneParams,
    meters: MeterSnapshot,
    onChange: (GrandTuneParams) -> Unit,
    onOpenTunePro: (Boolean) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        VocalTuneMeterBars(meters.detectedPitchNote, meters.detectedPitchHz, p.rootNote, p.scale, Modifier.fillMaxWidth().weight(1f))
        Row(
            modifier = Modifier.fillMaxWidth().background(Color(0xFF2B2B2B)).border(1.dp, Color(0xFF3F3F3F)).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            RotaryKnob("Retune", p.retuneTimeMs, 0f..250f, 25f, { onChange(p.copy(retuneTimeMs = it)) }, AccentAmber, 48.dp, "${p.retuneTimeMs.toInt()}ms")
            RotaryKnob("Amount", p.retuneAmount * 100f, 0f..100f, 100f, { onChange(p.copy(retuneAmount = it / 100f)) }, AccentAmber, 48.dp, "${(p.retuneAmount * 100).toInt()}%")
            RotaryKnob("Formant", p.formantCorr * 100f, 0f..100f, 100f, { onChange(p.copy(formantCorr = it / 100f)) }, AccentAmber, 48.dp, "${(p.formantCorr * 100).toInt()}%")
            ToggleTag("Open Console", true, AccentAmber) { onOpenTunePro(false) }
            ToggleTag("Pitch Editor", false, AccentGreen) { onOpenTunePro(true) }
        }
    }
}

@Composable
private fun FourBandEqEditor(p: FourBandEqParams, onChange: (FourBandEqParams) -> Unit) {
    val bands = remember(p) {
        listOf(
            EqBand(p.lowFreqHz, p.lowGainDb, 0.9f, FilterType.LOW_SHELF),
            EqBand(p.midFreqHz * 0.5f, p.lowMidGainDb, 1.3f, FilterType.PEAK),
            EqBand(p.midFreqHz * 1.8f, p.highMidGainDb, 1.3f, FilterType.PEAK),
            EqBand(p.highFreqHz, p.highGainDb, 0.9f, FilterType.HIGH_SHELF)
        )
    }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        EqCurveDisplay(bands, AccentCyan, Modifier.fillMaxWidth().weight(1f))
        Row(
            modifier = Modifier.fillMaxWidth().background(Color(0xFF2B2B2B)).border(1.dp, Color(0xFF3F3F3F)).horizontalScroll(rememberScrollState()).padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RotaryKnob("Low", p.lowGainDb, -15f..15f, 0f, { onChange(p.copy(lowGainDb = it)) }, AccentCyan, 44.dp, String.format("%+.1f", p.lowGainDb), bipolar = true)
            RotaryKnob("LowMid", p.lowMidGainDb, -15f..15f, 0f, { onChange(p.copy(lowMidGainDb = it)) }, AccentCyan, 44.dp, String.format("%+.1f", p.lowMidGainDb), bipolar = true)
            RotaryKnob("HiMid", p.highMidGainDb, -15f..15f, 0f, { onChange(p.copy(highMidGainDb = it)) }, AccentCyan, 44.dp, String.format("%+.1f", p.highMidGainDb), bipolar = true)
            RotaryKnob("High", p.highGainDb, -15f..15f, 0f, { onChange(p.copy(highGainDb = it)) }, AccentCyan, 44.dp, String.format("%+.1f", p.highGainDb), bipolar = true)
            RotaryKnob("LowHz", p.lowFreqHz, 50f..400f, 120f, { onChange(p.copy(lowFreqHz = it)) }, AccentAmber, 44.dp, "${p.lowFreqHz.toInt()}")
            RotaryKnob("MidHz", p.midFreqHz, 300f..3500f, 1000f, { onChange(p.copy(midFreqHz = it)) }, AccentAmber, 44.dp, "${p.midFreqHz.toInt()}")
            RotaryKnob("HighHz", p.highFreqHz, 3500f..14000f, 7500f, { onChange(p.copy(highFreqHz = it)) }, AccentAmber, 44.dp, "${(p.highFreqHz / 1000f).toInt()}k")
        }
    }
}

@Composable
private fun DynamicEqEditor(p: DynamicEqParams, onChange: (DynamicEqParams) -> Unit) {
    KnobDeckPanel("DYNAMIC EQ", "Frequency-dependent attenuation that reacts to vocal resonance spikes") {
        RotaryKnob("Low", p.lowGainDb, -12f..12f, 0f, { onChange(p.copy(lowGainDb = it)) }, AccentCyan, 48.dp, String.format("%+.1fdB", p.lowGainDb), bipolar = true)
        RotaryKnob("Dyn Freq", p.midFreqHz, 300f..8000f, 2400f, { onChange(p.copy(midFreqHz = it)) }, AccentCyan, 48.dp, "${p.midFreqHz.toInt()}Hz")
        RotaryKnob("Thresh", p.midThreshDb, -42f..0f, -18f, { onChange(p.copy(midThreshDb = it)) }, AccentAmber, 48.dp, "${p.midThreshDb.toInt()}dB")
        RotaryKnob("Range", p.midRangeDb, -16f..0f, -6f, { onChange(p.copy(midRangeDb = it)) }, AccentAmber, 48.dp, "${p.midRangeDb.toInt()}dB")
        RotaryKnob("High", p.highGainDb, -12f..12f, 1.5f, { onChange(p.copy(highGainDb = it)) }, AccentCyan, 48.dp, String.format("%+.1fdB", p.highGainDb), bipolar = true)
    }
}

@Composable
private fun LimiterEditor(p: LimiterParams, liveGrDb: Float, onChange: (LimiterParams) -> Unit) {
    KnobDeckPanel("BRICKWALL LIMITER", "Prevents clipping with transparent ceiling protection  •  GR: ${String.format("%.1f", liveGrDb)} dB") {
        RotaryKnob("Threshold", p.thresholdDb, -24f..0f, -3f, { onChange(p.copy(thresholdDb = it)) }, AccentRed, 58.dp, String.format("%.1fdB", p.thresholdDb))
        RotaryKnob("Ceiling", p.ceilingDb, -6f..0f, -0.3f, { onChange(p.copy(ceilingDb = it)) }, AccentRed, 58.dp, String.format("%.1fdB", p.ceilingDb))
        RotaryKnob("Release", p.releaseMs, 10f..400f, 80f, { onChange(p.copy(releaseMs = it)) }, AccentAmber, 58.dp, "${p.releaseMs.toInt()}ms")
    }
}

@Composable
private fun OneKnobPunchyEditor(p: OneKnobPunchyParams, onChange: (OneKnobPunchyParams) -> Unit) {
    KnobDeckPanel("ONE-KNOB PUNCHY", "Instant transient snap + warm low-end glue in a single macro dial") {
        RotaryKnob("PUNCH", p.punch * 100f, 0f..100f, 45f, { onChange(p.copy(punch = it / 100f)) }, AccentAmber, 96.dp, "${(p.punch * 100).toInt()}", showValueInside = true)
    }
}

@Composable
private fun DenoiserEditor(p: DenoiserParams, onChange: (DenoiserParams) -> Unit) {
    KnobDeckPanel("DENOISER", "Adaptive broadband hum & hiss reduction") {
        RotaryKnob("Threshold", p.thresholdDb, -70f..-18f, -46f, { onChange(p.copy(thresholdDb = it)) }, AccentGreen, 56.dp, "${p.thresholdDb.toInt()}dB")
        RotaryKnob("Reduction", p.reduction, 0f..1f, 0.65f, { onChange(p.copy(reduction = it)) }, AccentGreen, 56.dp, "${(p.reduction * 100).toInt()}%")
        RotaryKnob("Smooth", p.smooth, 0f..1f, 0.5f, { onChange(p.copy(smooth = it)) }, AccentGreen, 56.dp, "${(p.smooth * 100).toInt()}%")
    }
}

@Composable
private fun DeReverbEditor(p: DeReverbParams, onChange: (DeReverbParams) -> Unit) {
    KnobDeckPanel("DE-REVERB", "Tightens untreated room reflections & echo tails") {
        RotaryKnob("Amount", p.amount, 0f..1f, 0.5f, { onChange(p.copy(amount = it)) }, AccentCyan, 56.dp, "${(p.amount * 100).toInt()}%")
        RotaryKnob("Sens", p.sensitivity, 0f..1f, 0.55f, { onChange(p.copy(sensitivity = it)) }, AccentCyan, 56.dp, "${(p.sensitivity * 100).toInt()}%")
        RotaryKnob("Tail", p.tailClamp, 0f..1f, 0.6f, { onChange(p.copy(tailClamp = it)) }, AccentCyan, 56.dp, "${(p.tailClamp * 100).toInt()}%")
    }
}

@Composable
private fun HarmonizerEditor(p: HarmonizerParams, onChange: (HarmonizerParams) -> Unit) {
    KnobDeckPanel("VOCAL HARMONIZER", "Dual-voice pitch-shifted harmony stack with stereo width") {
        RotaryKnob("Voice 1", p.interval1, -12f..12f, 4f, { onChange(p.copy(interval1 = it)) }, AccentAmber, 54.dp, String.format("%+.0f st", p.interval1), bipolar = true)
        RotaryKnob("Voice 2", p.interval2, -12f..12f, 7f, { onChange(p.copy(interval2 = it)) }, AccentAmber, 54.dp, String.format("%+.0f st", p.interval2), bipolar = true)
        RotaryKnob("Spread", p.spread, 0f..1f, 0.65f, { onChange(p.copy(spread = it)) }, AccentAmber, 54.dp, "${(p.spread * 100).toInt()}%")
        RotaryKnob("Mix", p.mix, 0f..1f, 0.35f, { onChange(p.copy(mix = it)) }, AccentAmber, 54.dp, "${(p.mix * 100).toInt()}%")
    }
}

@Composable
private fun TuneEqEditor(p: TuneEqParams, onChange: (TuneEqParams) -> Unit) {
    KnobDeckPanel("TUNE EQ", "Vocal tone shaper: high-pass rumble cut, chest warmth, presence & air") {
        RotaryKnob("Low Cut", p.lowCutHz, 40f..280f, 90f, { onChange(p.copy(lowCutHz = it)) }, AccentAmber, 52.dp, "${p.lowCutHz.toInt()}Hz")
        RotaryKnob("Warmth", p.warmthDb, -6f..8f, 1.5f, { onChange(p.copy(warmthDb = it)) }, AccentAmber, 52.dp, String.format("%+.1fdB", p.warmthDb), bipolar = true)
        RotaryKnob("Presence", p.presenceDb, -6f..8f, 2.5f, { onChange(p.copy(presenceDb = it)) }, AccentAmber, 52.dp, String.format("%+.1fdB", p.presenceDb), bipolar = true)
        RotaryKnob("Air", p.airDb, -6f..10f, 2f, { onChange(p.copy(airDb = it)) }, AccentAmber, 52.dp, String.format("%+.1fdB", p.airDb), bipolar = true)
    }
}

@Composable
private fun VocalEnhancerEditor(p: VocalEnhancerParams, onChange: (VocalEnhancerParams) -> Unit) {
    KnobDeckPanel("VOCAL ENHANCER", "Harmonic exciter adding body, studio clarity & silky top-end") {
        RotaryKnob("Body", p.body, 0f..1f, 0.4f, { onChange(p.copy(body = it)) }, AccentGreen, 54.dp, "${(p.body * 100).toInt()}%")
        RotaryKnob("Clarity", p.clarity, 0f..1f, 0.55f, { onChange(p.copy(clarity = it)) }, AccentGreen, 54.dp, "${(p.clarity * 100).toInt()}%")
        RotaryKnob("Air", p.air, 0f..1f, 0.5f, { onChange(p.copy(air = it)) }, AccentGreen, 54.dp, "${(p.air * 100).toInt()}%")
        RotaryKnob("Mix", p.mix, 0f..1f, 0.75f, { onChange(p.copy(mix = it)) }, AccentAmber, 54.dp, "${(p.mix * 100).toInt()}%")
    }
}

@Composable
private fun DeEsserEditor(p: DeEsserParams, onChange: (DeEsserParams) -> Unit) {
    KnobDeckPanel("DE-ESSER", "Tames harsh S / T / Sh sibilance dynamically") {
        RotaryKnob("Freq", p.freqHz, 3500f..11000f, 6500f, { onChange(p.copy(freqHz = it)) }, AccentAmber, 56.dp, String.format("%.1fk", p.freqHz / 1000f))
        RotaryKnob("Threshold", p.thresholdDb, -42f..-4f, -22f, { onChange(p.copy(thresholdDb = it)) }, AccentAmber, 56.dp, "${p.thresholdDb.toInt()}dB")
        RotaryKnob("Reduction", p.reduction, 0f..1f, 0.55f, { onChange(p.copy(reduction = it)) }, AccentAmber, 56.dp, "${(p.reduction * 100).toInt()}%")
    }
}

@Composable
private fun VocalLevelerEditor(p: VocalLevelerParams, onChange: (VocalLevelerParams) -> Unit) {
    KnobDeckPanel("VOCAL LEVELER", "Automatic volume rider keeping lead vocals evenly balanced") {
        RotaryKnob("Target", p.targetDb, -30f..-4f, -14f, { onChange(p.copy(targetDb = it)) }, AccentCyan, 56.dp, "${p.targetDb.toInt()}dB")
        RotaryKnob("Speed", p.speed, 0f..1f, 0.45f, { onChange(p.copy(speed = it)) }, AccentCyan, 56.dp, "${(p.speed * 100).toInt()}%")
        RotaryKnob("Range", p.rangeDb, 3f..24f, 12f, { onChange(p.copy(rangeDb = it)) }, AccentCyan, 56.dp, "${p.rangeDb.toInt()}dB")
    }
}

@Composable
private fun ChorusEditor(p: ChorusParams, onChange: (ChorusParams) -> Unit) {
    KnobDeckPanel("CHORUS", "Lush analog stereo chorus modulation") {
        RotaryKnob("Rate", p.rateHz, 0.1f..5f, 0.85f, { onChange(p.copy(rateHz = it)) }, AccentViolet, 64.dp, String.format("%.2fHz", p.rateHz))
        RotaryKnob("Depth", p.depth, 0f..1f, 0.45f, { onChange(p.copy(depth = it)) }, AccentViolet, 64.dp, "${(p.depth * 100).toInt()}%")
        RotaryKnob("Mix", p.mix, 0f..1f, 0.35f, { onChange(p.copy(mix = it)) }, AccentAmber, 64.dp, "${(p.mix * 100).toInt()}%")
    }
}

@Composable
private fun ChorusEnsembleEditor(p: ChorusEnsembleParams, onChange: (ChorusEnsembleParams) -> Unit) {
    KnobDeckPanel("CHORUS ENSEMBLE", "Multi-voice lush ensemble shimmer & stereo widening") {
        RotaryKnob("Rate", p.rateHz, 0.1f..4f, 0.55f, { onChange(p.copy(rateHz = it)) }, AccentViolet, 60.dp, String.format("%.2fHz", p.rateHz))
        RotaryKnob("Depth", p.depth, 0f..1f, 0.6f, { onChange(p.copy(depth = it)) }, AccentViolet, 60.dp, "${(p.depth * 100).toInt()}%")
        RotaryKnob("Voices", p.voices, 0f..1f, 0.7f, { onChange(p.copy(voices = it)) }, AccentViolet, 60.dp, "${(p.voices * 100).toInt()}%")
        RotaryKnob("Width", p.width, 0f..1f, 0.8f, { onChange(p.copy(width = it)) }, AccentViolet, 60.dp, "${(p.width * 100).toInt()}%")
        RotaryKnob("Mix", p.mix, 0f..1f, 0.4f, { onChange(p.copy(mix = it)) }, AccentAmber, 60.dp, "${(p.mix * 100).toInt()}%")
    }
}

@Composable
private fun FlangerEditor(p: FlangerParams, onChange: (FlangerParams) -> Unit) {
    KnobDeckPanel("FLANGER", "Jet-sweep resonant comb modulation") {
        RotaryKnob("Rate", p.rateHz, 0.05f..4f, 0.35f, { onChange(p.copy(rateHz = it)) }, AccentViolet, 62.dp, String.format("%.2fHz", p.rateHz))
        RotaryKnob("Depth", p.depth, 0f..1f, 0.6f, { onChange(p.copy(depth = it)) }, AccentViolet, 62.dp, "${(p.depth * 100).toInt()}%")
        RotaryKnob("Feedback", p.feedback, 0f..0.9f, 0.5f, { onChange(p.copy(feedback = it)) }, AccentViolet, 62.dp, "${(p.feedback * 100).toInt()}%")
        RotaryKnob("Mix", p.mix, 0f..1f, 0.35f, { onChange(p.copy(mix = it)) }, AccentAmber, 62.dp, "${(p.mix * 100).toInt()}%")
    }
}

@Composable
private fun PhaserEditor(p: PhaserParams, onChange: (PhaserParams) -> Unit) {
    KnobDeckPanel("PHASER", "Sweeping 4-stage all-pass filter phasing") {
        RotaryKnob("Rate", p.rateHz, 0.05f..4f, 0.4f, { onChange(p.copy(rateHz = it)) }, AccentCyan, 62.dp, String.format("%.2fHz", p.rateHz))
        RotaryKnob("Depth", p.depth, 0f..1f, 0.65f, { onChange(p.copy(depth = it)) }, AccentCyan, 62.dp, "${(p.depth * 100).toInt()}%")
        RotaryKnob("Feedback", p.feedback, 0f..0.85f, 0.45f, { onChange(p.copy(feedback = it)) }, AccentCyan, 62.dp, "${(p.feedback * 100).toInt()}%")
        RotaryKnob("Mix", p.mix, 0f..1f, 0.4f, { onChange(p.copy(mix = it)) }, AccentAmber, 62.dp, "${(p.mix * 100).toInt()}%")
    }
}

@Composable
private fun SaturatorEditor(p: SaturatorParams, onChange: (SaturatorParams) -> Unit) {
    KnobDeckPanel("TAPE SATURATOR", "Warm analog magnetic tape harmonic drive & glue") {
        RotaryKnob("Drive", p.drive, 0f..1f, 0.4f, { onChange(p.copy(drive = it)) }, AccentAmber, 66.dp, "${(p.drive * 100).toInt()}%")
        RotaryKnob("Tone", p.tone, 0f..1f, 0.55f, { onChange(p.copy(tone = it)) }, AccentAmber, 66.dp, "${(p.tone * 100).toInt()}%")
        RotaryKnob("Mix", p.mix, 0f..1f, 0.45f, { onChange(p.copy(mix = it)) }, AccentAmber, 66.dp, "${(p.mix * 100).toInt()}%")
    }
}

@Composable
private fun TelephoneEditor(p: TelephoneParams, onChange: (TelephoneParams) -> Unit) {
    KnobDeckPanel("TELEPHONE FX", "Vintage bandpass lo-fi telephone vocal filter") {
        RotaryKnob("Low Cut", p.lowCutHz, 200f..1200f, 450f, { onChange(p.copy(lowCutHz = it)) }, AccentAmber, 62.dp, "${p.lowCutHz.toInt()}Hz")
        RotaryKnob("High Cut", p.highCutHz, 1500f..5000f, 3100f, { onChange(p.copy(highCutHz = it)) }, AccentAmber, 62.dp, "${p.highCutHz.toInt()}Hz")
        RotaryKnob("Grit", p.grit, 0f..1f, 0.35f, { onChange(p.copy(grit = it)) }, AccentAmber, 62.dp, "${(p.grit * 100).toInt()}%")
        RotaryKnob("Mix", p.mix, 0f..1f, 1f, { onChange(p.copy(mix = it)) }, AccentAmber, 62.dp, "${(p.mix * 100).toInt()}%")
    }
}

@Composable
private fun UnderwaterEditor(p: UnderwaterParams, onChange: (UnderwaterParams) -> Unit) {
    KnobDeckPanel("UNDERWATER FX", "Submerged resonant low-pass sweep & wobble") {
        RotaryKnob("Cutoff", p.cutoffHz, 150f..2000f, 520f, { onChange(p.copy(cutoffHz = it)) }, AccentCyan, 62.dp, "${p.cutoffHz.toInt()}Hz")
        RotaryKnob("Reso", p.resonance, 0f..1f, 0.45f, { onChange(p.copy(resonance = it)) }, AccentCyan, 62.dp, "${(p.resonance * 100).toInt()}%")
        RotaryKnob("Wobble", p.wobble, 0f..1f, 0.3f, { onChange(p.copy(wobble = it)) }, AccentCyan, 62.dp, "${(p.wobble * 100).toInt()}%")
        RotaryKnob("Mix", p.mix, 0f..1f, 1f, { onChange(p.copy(mix = it)) }, AccentAmber, 62.dp, "${(p.mix * 100).toInt()}%")
    }
}

@Composable
private fun KnobDeckPanel(
    title: String,
    subtitle: String,
    content: @Composable RowScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF212121))
            .border(1.dp, Color(0xFF3F3F3F), RoundedCornerShape(4.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontSize = 17.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.labelMedium, fontSize = 11.sp, color = TextSecondary)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
        Box(Modifier.fillMaxWidth().height(2.dp).background(AccentAmber.copy(alpha = 0.4f)))
    }
}

@Composable
private fun ToggleTag(
    label: String,
    active: Boolean,
    color: Color = AccentAmber,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(26.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (active) color.copy(alpha = 0.25f) else Color(0xFF1F1F1F))
            .border(1.dp, if (active) color else Color(0xFF474747), RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            color = if (active) color else TextSecondary,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
