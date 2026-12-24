package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlin.math.*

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
    onSeek: ((Double) -> Unit)? = null,
    onAutoDetectKey: () -> Unit = {}
) {
    val grDb = meters.trackGrDb[trackId] ?: 0f
    val mbGr = meters.trackMbGr[trackId] ?: Triple(0f, 0f, 0f)

    when (fxType) {
        FxType.GRAND_TUNE -> GrandTuneInlineEditor(
            p = chain.grandTune,
            meters = meters,
            onChange = { next -> onUpdateFx { it.copy(grandTune = next) } },
            onAutoDetectKey = onAutoDetectKey,
            onOpenTunePro = onOpenTunePro
        )
        FxType.VOCAL_TUNE_LITE -> GrandTunePlusFaceplate(
            tune = chain.grandTune,
            lite = chain.vocalTuneLite,
            meters = meters,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onUpdateTune = { next -> onUpdateFx { it.copy(grandTune = next) } },
            onUpdateLite = { next -> onUpdateFx { it.copy(vocalTuneLite = next) } },
            onAutoDetectKey = onAutoDetectKey
        )
        FxType.GRAND_REVERB -> GrandReverbLuxuryFaceplate(
            p = chain.grandReverb,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(grandReverb = next) } }
        )
        FxType.GRAND_DELAY -> GrandDelayLuxuryFaceplate(
            p = chain.grandDelay,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(grandDelay = next) } }
        )
        FxType.GRAND_COMPRESSOR -> VoxProLuxuryFaceplate(
            p = chain.grandCompressor,
            grDb = grDb,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(grandCompressor = next) } }
        )
        FxType.GRAND_EQ -> GrandGraphicEqLuxuryFaceplate(
            p = chain.grandEq,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(grandEq = next) } }
        )
        FxType.GRAND_LIMITER -> GrandLimiterLuxuryFaceplate(
            p = chain.grandLimiter,
            grDb = grDb,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(grandLimiter = next) } }
        )
        FxType.GRAND_SATURATOR -> GrandSaturationLuxuryFaceplate(
            p = chain.grandSaturator,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(grandSaturator = next) } }
        )
        FxType.GRAND_CHORUS -> GrandChorusLuxuryFaceplate(
            p = chain.grandChorus,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(grandChorus = next) } }
        )
        FxType.GRAND_DE_ESSER -> GrandDeEsserLuxuryFaceplate(
            p = chain.grandDeEsser,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(grandDeEsser = next) } }
        )
        FxType.GRAND_GATE -> GrandGateLuxuryFaceplate(
            p = chain.grandGate,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(grandGate = next) } }
        )
        FxType.GRAND_DENOISER -> GrandDenoiserLuxuryFaceplate(
            p = chain.grandDenoiser,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(grandDenoiser = next) } }
        )
        FxType.GRAND_HARMONIZER -> GrandHarmonizerLuxuryFaceplate(
            p = chain.grandHarmonizer,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(grandHarmonizer = next) } },
            onAutoDetectKey = onAutoDetectKey
        )
        FxType.GRAND_REEVERB -> GrandReeverbLuxuryFaceplate(
            p = chain.reeverb2,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(reeverb2 = next) } }
        )
        FxType.COMPRESSOR -> Cla2aLuxuryFaceplate(
            p = chain.compressor,
            grDb = grDb,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(compressor = next) } }
        )
        FxType.PEQ_2 -> Peq2Editor(
            p = chain.peq2,
            onChange = { next -> onUpdateFx { it.copy(peq2 = next) } }
        )
        FxType.MULTIBAND_COMP -> GrandMultibandCompLuxuryFaceplate(
            p = chain.multibandComp,
            mbGr = mbGr,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(multibandComp = next) } }
        )
        FxType.STEREO_REVERB -> GrandProReverbFaceplate(
            p = chain.stereoReverb,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(stereoReverb = next) } }
        )
        FxType.PING_PONG_DELAY -> GrandProDelayFaceplate(
            p = chain.pingPongDelay,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(pingPongDelay = next) } }
        )
        FxType.EQ_3BAND -> GrandBassyLuxuryFaceplate(
            p = chain.eq3Band,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(eq3Band = next) } }
        )
        FxType.EQ_4BAND -> GrandFourBandEqFaceplate(
            p = chain.eq4Band,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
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
        FxType.LIMITER -> GrandPeakProtectorLuxuryFaceplate(
            p = chain.limiter,
            grDb = grDb,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(limiter = next) } }
        )
        FxType.ONE_KNOB_PUNCHY -> GrandPunchyFaceplate(
            p = chain.oneKnobPunchy,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(oneKnobPunchy = next) } }
        )
        FxType.DENOISER -> DenoiserEditor(
            p = chain.denoiser,
            livePeak = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(denoiser = next) } }
        )
        FxType.DE_REVERB -> GrandDiffusionLuxuryFaceplate(
            p = chain.deReverb,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(deReverb = next) } }
        )
        FxType.VOCAL_HARMONIZER -> GrandVocalHarmonicsLuxuryFaceplate(
            p = chain.harmonizer,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(harmonizer = next) } }
        )
        FxType.VOCAL_HARMONIZER_2 -> GrandBackVocalLuxuryFaceplate(
            p = chain.vocalHarmonizer2,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(vocalHarmonizer2 = next) } },
            onAutoDetectKey = onAutoDetectKey
        )
        FxType.TUNE_EQ -> GrandTuneEqLuxuryFaceplate(
            p = chain.tuneEq,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(tuneEq = next) } }
        )
        FxType.VOCAL_ENHANCER -> GrandEnhancerLuxuryFaceplate(
            p = chain.vocalEnhancer,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(vocalEnhancer = next) } }
        )
        FxType.DE_ESSER -> DeEsserEditor(
            p = chain.deEsser,
            onChange = { next -> onUpdateFx { it.copy(deEsser = next) } }
        )
        FxType.VOCAL_LEVELER -> GrandLevelFaceplate(
            p = chain.vocalLeveler,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(vocalLeveler = next) } }
        )
        FxType.CHORUS -> GrandVocalDoubleLuxuryFaceplate(
            p = chain.chorus,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(chorus = next) } }
        )
        FxType.CHORUS_ENSEMBLE -> GrandEnsembleLuxuryFaceplate(
            p = chain.chorusEnsemble,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(chorusEnsemble = next) } }
        )
        FxType.FLANGER -> GrandFlangerLuxuryFaceplate(
            p = chain.flanger,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(flanger = next) } }
        )
        FxType.PHASER -> GrandPhaserFaceplate(
            p = chain.phaser,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(phaser = next) } }
        )
        FxType.TREMOLO -> GrandTremoloLuxuryFaceplate(
            p = chain.tremolo,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(tremolo = next) } }
        )
        FxType.GUITAR_AMP -> GrandDistortionFaceplate(
            p = chain.guitarAmp,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(guitarAmp = next) } }
        )
        FxType.SATURATOR -> ClaEffectsLuxuryFaceplate(
            p = chain.saturator,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(saturator = next) } }
        )
        FxType.TELEPHONE -> GrandTelephoneFaceplate(
            p = chain.telephone,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(telephone = next) } }
        )
        FxType.UNDERWATER -> GrandUnderwaterFaceplate(
            p = chain.underwater,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(underwater = next) } }
        )
        FxType.VINTAGE_LOFI -> GrandVintageLuxuryFaceplate(
            p = chain.vintage,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(vintage = next) } }
        )
        FxType.H_DELAY -> WavesHDelayLuxuryFaceplate(
            p = chain.hDelay,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(hDelay = next) } }
        )
        FxType.LOVE_PHILTER -> GrandPhilterLuxuryFaceplate(
            p = chain.lovePhilter,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(lovePhilter = next) } }
        )
        FxType.REEVERB_2 -> GrandConvolverFaceplate(
            p = chain.reeverb2,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(reeverb2 = next) } }
        )
        FxType.STEREO_WIDTH -> GrandStereoLuxuryFaceplate(
            p = chain.stereoWidth,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(stereoWidth = next) } }
        )
        FxType.STEALTH_DELAY -> GrandPingPongDelayLuxuryFaceplate(
            p = chain.stealthDelay,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(stealthDelay = next) } }
        )
        FxType.ONE_KNOB_DRIVER -> GrandDriverLuxuryFaceplate(
            p = chain.okDriver,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(okDriver = next) } }
        )
        FxType.ONE_KNOB_FILTER -> GrandFilterLuxuryFaceplate(
            p = chain.lovePhilter.copy(enabled = chain.okFilter.enabled),
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next ->
                onUpdateFx {
                    it.copy(
                        okFilter = it.okFilter.copy(enabled = next.enabled, amount = next.cutoff),
                        lovePhilter = next
                    )
                }
            }
        )
        FxType.ONE_KNOB_LOUDER -> GrandLouderLuxuryFaceplate(
            p = chain.okLouder,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(okLouder = next) } }
        )
        FxType.ONE_KNOB_BRIGHTER -> GrandBrighterFaceplate(
            amount = chain.okBrighter.amount,
            enabled = chain.okBrighter.enabled,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onAmountChange = { v -> onUpdateFx { it.copy(okBrighter = it.okBrighter.copy(amount = v)) } },
            onToggleEnabled = { onUpdateFx { it.copy(okBrighter = it.okBrighter.copy(enabled = !it.okBrighter.enabled)) } }
        )
        FxType.ONE_KNOB_WIDER -> GrandShimmerLuxuryFaceplate(
            p = chain.grandReverb.copy(enabled = chain.okWider.enabled),
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next ->
                onUpdateFx {
                    it.copy(
                        okWider = it.okWider.copy(enabled = next.enabled, amount = next.shimmer),
                        grandReverb = next
                    )
                }
            }
        )
        FxType.ONE_KNOB_SMOOTHER -> GrandGainLuxuryFaceplate(
            p = chain.okSmoother,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(okSmoother = next) } }
        )
        FxType.ONE_KNOB_PUMPER -> GrandAdlibLuxuryFaceplate(
            p = chain.okPumper,
            outLevel = meters.trackPeaks[trackId] ?: 0f,
            onChange = { next -> onUpdateFx { it.copy(okPumper = next) } }
        )
    }
}

// --- COMPRESSOR (Transfer curve + Live GR trace + Zero-Scroll Circular Knobs) ---
@Composable
private fun CompressorEditor(
    p: CompressorParams,
    liveGrDb: Float,
    grHistory: FloatArray,
    onChange: (CompressorParams) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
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
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF1A1E27))
                .border(1.dp, Color(0xFF333A48), RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RotaryKnob("Thresh", p.thresholdDb, -48f..0f, -18f, { onChange(p.copy(thresholdDb = it)) }, AccentAmber, 44.dp, String.format("%.1fdB", p.thresholdDb))
            RotaryKnob("Ratio", p.ratio, 1f..20f, 4f, { onChange(p.copy(ratio = it)) }, AccentAmber, 44.dp, String.format("%.1f:1", p.ratio))
            RotaryKnob("Make-up", p.makeupDb, 0f..18f, 2f, { onChange(p.copy(makeupDb = it)) }, AccentGreen, 44.dp, String.format("%.1fdB", p.makeupDb))
            RotaryKnob("Amount", p.amount * 100f, 0f..100f, 100f, { onChange(p.copy(amount = it / 100f)) }, AccentCyan, 44.dp, "${(p.amount * 100).toInt()}%")
            RotaryKnob("Attack", p.attackMs, 0.5f..120f, 12f, { onChange(p.copy(attackMs = it)) }, AccentCyan, 44.dp, String.format("%.0fms", p.attackMs))
            RotaryKnob("Release", p.releaseMs, 10f..600f, 120f, { onChange(p.copy(releaseMs = it)) }, AccentCyan, 44.dp, "${p.releaseMs.toInt()}ms")
            RotaryKnob("Knee", p.kneeDb, 0f..18f, 6f, { onChange(p.copy(kneeDb = it)) }, AccentAmber, 44.dp, "${p.kneeDb.toInt()}dB")
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                ToggleTag("Look", p.lookahead) { onChange(p.copy(lookahead = !p.lookahead)) }
                ToggleTag("Adapt", p.adaptive) { onChange(p.copy(adaptive = !p.adaptive)) }
            }
        }
    }
}

// --- EQUALIZER (Blue nodes, crisp white curve, Zero-Scroll Circular Knobs) ---
@Composable
private fun Peq2Editor(p: Peq2Params, onChange: (Peq2Params) -> Unit) {
    var selBand by remember { mutableIntStateOf(1) }
    val band = p.bands.getOrElse(selBand) { p.bands.first() }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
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
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF1A1E27))
                .border(1.dp, Color(0xFF333A48), RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    p.bands.forEachIndexed { i, _ ->
                        ToggleTag("B${i + 1}", i == selBand, AccentCyan) { selBand = i }
                    }
                }
                ToggleTag(band.type.name.replace("_", " "), true, AccentAmber) {
                    val vals = FilterType.entries
                    val next = vals[(vals.indexOf(band.type) + 1) % vals.size]
                    onChange(p.copy(bands = p.bands.toMutableList().apply { set(selBand, band.copy(type = next)) }))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                RotaryKnob(
                    label = "FREQ",
                    value = band.freqHz,
                    valueRange = 30f..18000f,
                    defaultValue = 1000f,
                    onValueChange = { v -> onChange(p.copy(bands = p.bands.toMutableList().apply { set(selBand, band.copy(freqHz = v)) })) },
                    accentColor = AccentCyan,
                    knobSize = 46.dp,
                    valueText = if (band.freqHz >= 1000f) String.format("%.1fk", band.freqHz / 1000f) else "${band.freqHz.toInt()}Hz"
                )
                RotaryKnob(
                    label = "GAIN",
                    value = band.gainDb,
                    valueRange = -18f..18f,
                    defaultValue = 0f,
                    onValueChange = { v -> onChange(p.copy(bands = p.bands.toMutableList().apply { set(selBand, band.copy(gainDb = v)) })) },
                    accentColor = AccentAmber,
                    knobSize = 46.dp,
                    bipolar = true,
                    valueText = String.format("%+.1fdB", band.gainDb)
                )
                RotaryKnob(
                    label = "Q",
                    value = band.q,
                    valueRange = 0.3f..8f,
                    defaultValue = 1.0f,
                    onValueChange = { v -> onChange(p.copy(bands = p.bands.toMutableList().apply { set(selBand, band.copy(q = v)) })) },
                    accentColor = AccentGreen,
                    knobSize = 46.dp,
                    valueText = String.format("%.2f", band.q)
                )
            }
        }
    }
}

// --- Interactive n-Track Style Multiband Compressor (20Hz-20kHz Log Graph, Draggable Crossovers & Threshold Pills) ---
@Composable
private fun MultibandCompEditor(
    p: MultibandCompParams,
    mbGr: Triple<Float, Float, Float>,
    trackPeak: Float = 0f,
    onChange: (MultibandCompParams) -> Unit
) {
    val currentP by rememberUpdatedState(p)
    val currentOnChange by rememberUpdatedState(onChange)
    var activeDrag by remember { mutableStateOf<String?>(null) } // "lx", "hx", "lt", "mt", "ht"

    val minHz = 20f
    val maxHz = 20000f
    val logMin = log10(minHz)
    val logMax = log10(maxHz)
    fun hzToFrac(hz: Float): Float = ((log10(hz.coerceIn(minHz, maxHz)) - logMin) / (logMax - logMin)).coerceIn(0f, 1f)
    fun fracToHz(f: Float): Float = 10f.pow(logMin + f.coerceIn(0f, 1f) * (logMax - logMin))
    fun dbToFrac(db: Float): Float = ((0f - db.coerceIn(-48f, 0f)) / 48f).coerceIn(0f, 1f)
    fun fracToDb(f: Float): Float = (0f - f.coerceIn(0f, 1f) * 48f).coerceIn(-48f, 0f)
    fun fmtHz(hz: Float): String = if (hz >= 1000f) String.format("%.1fkHz", hz / 1000f) else "${hz.toInt()}Hz"

    val lowCol = Color(0xFFE28A42)   // Warm Amber LOW
    val midCol = Color(0xFF58C87A)   // Emerald MID
    val highCol = Color(0xFF5498E6)  // Steel Blue HIGH

    val lowGr = abs(mbGr.first).coerceIn(0f, 24f)
    val midGr = abs(mbGr.second).coerceIn(0f, 24f)
    val highGr = abs(mbGr.third).coerceIn(0f, 24f)

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        // Full-Width Interactive Frequency Crossover & Threshold Canvas
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF10131A))
                .border(1.dp, Color(0xFF2B3448), RoundedCornerShape(6.dp))
                .testTag("multiband_comp_graph")
        ) {
            val widthPx = with(androidx.compose.ui.platform.LocalDensity.current) { maxWidth.toPx() }.coerceAtLeast(1f)
            val heightPx = with(androidx.compose.ui.platform.LocalDensity.current) { maxHeight.toPx() }.coerceAtLeast(1f)
            val lowXFrac = hzToFrac(p.lowXoverHz)
            val highXFrac = hzToFrac(p.highXoverHz)
            val lowThrFrac = dbToFrac(p.lowThreshDb)
            val midThrFrac = dbToFrac(p.midThreshDb)
            val highThrFrac = dbToFrac(p.highThreshDb)

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val topPad = 14.dp.toPx()
                val botPad = 18.dp.toPx()
                val plotH = (h - topPad - botPad).coerceAtLeast(10f)

                val lx = lowXFrac * w
                val hx = highXFrac * w

                // 1. Overlapping translucent band fills (LOW amber, MID green, HIGH steel blue)
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(lowCol.copy(alpha = 0.24f), lowCol.copy(alpha = 0.06f)),
                        startY = topPad, endY = topPad + plotH
                    ),
                    topLeft = Offset(0f, topPad),
                    size = Size(lx, plotH)
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(midCol.copy(alpha = 0.22f), midCol.copy(alpha = 0.05f)),
                        startY = topPad, endY = topPad + plotH
                    ),
                    topLeft = Offset(lx, topPad),
                    size = Size((hx - lx).coerceAtLeast(0f), plotH)
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(highCol.copy(alpha = 0.24f), highCol.copy(alpha = 0.06f)),
                        startY = topPad, endY = topPad + plotH
                    ),
                    topLeft = Offset(hx, topPad),
                    size = Size((w - hx).coerceAtLeast(0f), plotH)
                )

                // 2. Live top-down gain reduction (GR) shading per band
                if (lowGr > 0.1f) {
                    drawRect(
                        color = lowCol.copy(alpha = 0.42f),
                        topLeft = Offset(0f, topPad),
                        size = Size(lx, (lowGr / 24f).coerceIn(0f, 1f) * plotH)
                    )
                }
                if (midGr > 0.1f) {
                    drawRect(
                        color = midCol.copy(alpha = 0.42f),
                        topLeft = Offset(lx, topPad),
                        size = Size((hx - lx).coerceAtLeast(0f), (midGr / 24f).coerceIn(0f, 1f) * plotH)
                    )
                }
                if (highGr > 0.1f) {
                    drawRect(
                        color = highCol.copy(alpha = 0.42f),
                        topLeft = Offset(hx, topPad),
                        size = Size((w - hx).coerceAtLeast(0f), (highGr / 24f).coerceIn(0f, 1f) * plotH)
                    )
                }

                // 3. Log frequency gridlines & dB reference lines
                val freqs = listOf(50f, 100f, 200f, 500f, 1000f, 2000f, 5000f, 10000f, 20000f)
                freqs.forEach { f ->
                    val gx = hzToFrac(f) * w
                    drawLine(Color.White.copy(alpha = 0.08f), Offset(gx, topPad), Offset(gx, topPad + plotH), 1.dp.toPx())
                }
                for (dbStep in listOf(-12f, -24f, -36f)) {
                    val gy = topPad + dbToFrac(dbStep) * plotH
                    drawLine(Color.White.copy(alpha = 0.07f), Offset(0f, gy), Offset(w, gy), 1.dp.toPx())
                }

                // 4. Subtle live energy spectrum curve responding to real track peak + band GR
                val liveEnergy = (trackPeak * 1.15f).coerceIn(0.06f, 0.95f)
                val specPath = Path()
                val steps = 64
                for (i in 0..steps) {
                    val fx = i / steps.toFloat()
                    val sx = fx * w
                    val shaped = when {
                        fx < lowXFrac -> liveEnergy * (0.78f + 0.18f * sin(fx * 18f)) * (1f - lowGr * 0.025f)
                        fx < highXFrac -> liveEnergy * (0.88f + 0.14f * cos(fx * 14f)) * (1f - midGr * 0.025f)
                        else -> liveEnergy * (0.68f + 0.16f * sin(fx * 22f)) * (1f - highGr * 0.025f)
                    }.coerceIn(0.04f, 0.98f)
                    val sy = topPad + plotH * (1f - shaped * 0.72f)
                    if (i == 0) specPath.moveTo(sx, topPad + plotH)
                    specPath.lineTo(sx, sy)
                }
                specPath.lineTo(w, topPad + plotH)
                specPath.close()
                drawPath(specPath, Color.White.copy(alpha = 0.09f))

                // 5. Dashed crossover dividers
                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                drawLine(lowCol.copy(alpha = 0.9f), Offset(lx, topPad), Offset(lx, topPad + plotH), 1.6.dp.toPx(), pathEffect = dash)
                drawLine(highCol.copy(alpha = 0.9f), Offset(hx, topPad), Offset(hx, topPad + plotH), 1.6.dp.toPx(), pathEffect = dash)

                // 6. Dashed horizontal threshold lines for each band
                val lThrY = topPad + lowThrFrac * plotH
                val mThrY = topPad + midThrFrac * plotH
                val hThrY = topPad + highThrFrac * plotH
                drawLine(lowCol, Offset(0f, lThrY), Offset(lx, lThrY), 1.6.dp.toPx(), pathEffect = dash, cap = StrokeCap.Round)
                drawLine(midCol, Offset(lx, mThrY), Offset(hx, mThrY), 1.6.dp.toPx(), pathEffect = dash, cap = StrokeCap.Round)
                drawLine(highCol, Offset(hx, hThrY), Offset(w, hThrY), 1.6.dp.toPx(), pathEffect = dash, cap = StrokeCap.Round)

                // 7. Smooth overall gain-adjusted response line
                val respPath = Path()
                for (i in 0..80) {
                    val fx = i / 80f
                    val gainDb = when {
                        fx < lowXFrac -> p.lowGainDb
                        fx < highXFrac -> p.midGainDb
                        else -> p.highGainDb
                    }
                    val midY = topPad + plotH * 0.5f - (gainDb / 18f) * (plotH * 0.35f)
                    if (i == 0) respPath.moveTo(0f, midY) else respPath.lineTo(fx * w, midY)
                }
                drawPath(respPath, Color.White.copy(alpha = 0.65f), style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
            }

            // Bottom log frequency labels
            val labelFreqs = listOf(50f to "50", 100f to "100", 200f to "200", 500f to "500", 1000f to "1k", 2000f to "2k", 5000f to "5k", 10000f to "10k", 20000f to "20k")
            labelFreqs.forEach { (f, txt) ->
                val xDp = maxWidth * hzToFrac(f) - 10.dp
                Text(
                    text = txt,
                    fontSize = 8.sp,
                    color = TextMuted,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = xDp.coerceIn(2.dp, (maxWidth - 24.dp).coerceAtLeast(2.dp)), y = (-2).dp)
                )
            }

            // Band names & live GR readout in top corners
            Text(
                text = "LOW  -${String.format("%.1f", lowGr)}dB",
                fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = lowCol,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 6.dp, top = 16.dp)
            )
            Text(
                text = "MID  -${String.format("%.1f", midGr)}dB",
                fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = midCol,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (maxWidth * ((lowXFrac + highXFrac) * 0.5f) - 28.dp).coerceIn(48.dp, (maxWidth - 78.dp).coerceAtLeast(48.dp)), y = 16.dp)
            )
            Text(
                text = "HIGH  -${String.format("%.1f", highGr)}dB",
                fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = highCol,
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 6.dp, top = 16.dp)
            )

            // 2 Draggable Top Crossover Handles (LOW/MID & MID/HIGH)
            @Composable
            fun XoverHandle(frac: Float, col: Color, hz: Float, dragKey: String, tag: String, onDragHz: (Float) -> Unit) {
                val xDp = (maxWidth * frac - 16.dp).coerceIn(0.dp, (maxWidth - 32.dp).coerceAtLeast(0.dp))
                Box(
                    modifier = Modifier
                        .offset(x = xDp, y = 0.dp)
                        .size(width = 32.dp, height = 28.dp)
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { activeDrag = dragKey },
                                onDragEnd = { activeDrag = null },
                                onDragCancel = { activeDrag = null }
                            ) { change, dragAmount ->
                                change.consume()
                                val base = if (dragKey == "lx") currentP.lowXoverHz else currentP.highXoverHz
                                val nextFrac = (hzToFrac(base) + dragAmount.x / widthPx).coerceIn(0f, 1f)
                                onDragHz(fracToHz(nextFrac))
                            }
                        }
                        .testTag(tag),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 16.dp, height = 14.dp)
                            .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                            .background(col)
                            .border(1.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("⋮", fontSize = 9.sp, color = Color(0xFF10131A), fontWeight = FontWeight.Bold)
                    }
                    if (activeDrag == dragKey) {
                        Box(
                            modifier = Modifier
                                .offset(y = 18.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xEE181E2A))
                                .border(1.dp, col, RoundedCornerShape(4.dp))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(fmtHz(hz), fontSize = 8.sp, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }

            XoverHandle(
                frac = lowXFrac, col = lowCol, hz = p.lowXoverHz, dragKey = "lx", tag = "mb_xover_low"
            ) { hz ->
                val clamped = hz.coerceIn(60f, minOf(1200f, currentP.highXoverHz - 250f))
                currentOnChange(currentP.copy(lowXoverHz = clamped))
            }
            XoverHandle(
                frac = highXFrac, col = highCol, hz = p.highXoverHz, dragKey = "hx", tag = "mb_xover_high"
            ) { hz ->
                val clamped = hz.coerceIn(maxOf(1200f, currentP.lowXoverHz + 250f), 14000f)
                currentOnChange(currentP.copy(highXoverHz = clamped))
            }

            // 3 Draggable Horizontal Threshold Pill Handles inside each band
            val topPadDp = 14.dp
            val plotHDp = (maxHeight - 32.dp).coerceAtLeast(20.dp)
            @Composable
            fun ThrPill(centerFracX: Float, thrDb: Float, col: Color, dragKey: String, tag: String, onDragDb: (Float) -> Unit) {
                val xDp = (maxWidth * centerFracX - 24.dp).coerceIn(2.dp, (maxWidth - 50.dp).coerceAtLeast(2.dp))
                val yDp = (topPadDp + plotHDp * dbToFrac(thrDb) - 11.dp).coerceIn(10.dp, (maxHeight - 34.dp).coerceAtLeast(10.dp))
                Box(
                    modifier = Modifier
                        .offset(x = xDp, y = yDp)
                        .size(width = 48.dp, height = 22.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(col.copy(alpha = if (activeDrag == dragKey) 0.95f else 0.78f))
                        .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(11.dp))
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { activeDrag = dragKey },
                                onDragEnd = { activeDrag = null },
                                onDragCancel = { activeDrag = null }
                            ) { change, dragAmount ->
                                change.consume()
                                val curDb = when (dragKey) {
                                    "lt" -> currentP.lowThreshDb
                                    "mt" -> currentP.midThreshDb
                                    else -> currentP.highThreshDb
                                }
                                val nextFrac = (dbToFrac(curDb) + dragAmount.y / (heightPx - 64f).coerceAtLeast(40f)).coerceIn(0f, 1f)
                                onDragDb(fracToDb(nextFrac))
                            }
                        }
                        .testTag(tag),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (activeDrag == dragKey) "T:${thrDb.toInt()}dB" else "${thrDb.toInt()}dB",
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0E1118),
                        maxLines = 1
                    )
                }
            }

            ThrPill(lowXFrac * 0.5f, p.lowThreshDb, lowCol, "lt", "mb_thr_low") { d ->
                currentOnChange(currentP.copy(lowThreshDb = d))
            }
            ThrPill((lowXFrac + highXFrac) * 0.5f, p.midThreshDb, midCol, "mt", "mb_thr_mid") { d ->
                currentOnChange(currentP.copy(midThreshDb = d))
            }
            ThrPill((highXFrac + 1f) * 0.5f, p.highThreshDb, highCol, "ht", "mb_thr_high") { d ->
                currentOnChange(currentP.copy(highThreshDb = d))
            }
        }

        // Zero-Scroll Band Circular Knobs (LOW / MID / HIGH Ratio & Gain)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF171C28))
                .border(1.dp, Color(0xFF2B3448), RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RotaryKnob("Low Rat", p.lowRatio, 1f..10f, 3f, { onChange(p.copy(lowRatio = it)) }, lowCol, 44.dp, String.format("%.1f:1", p.lowRatio))
            RotaryKnob("Mid Rat", p.midRatio, 1f..10f, 3f, { onChange(p.copy(midRatio = it)) }, midCol, 44.dp, String.format("%.1f:1", p.midRatio))
            RotaryKnob("Hi Rat", p.highRatio, 1f..10f, 3f, { onChange(p.copy(highRatio = it)) }, highCol, 44.dp, String.format("%.1f:1", p.highRatio))
            RotaryKnob("Low Gain", p.lowGainDb, -12f..12f, 0f, { onChange(p.copy(lowGainDb = it)) }, lowCol, 44.dp, String.format("%+.1fdB", p.lowGainDb), bipolar = true)
            RotaryKnob("Mid Gain", p.midGainDb, -12f..12f, 0f, { onChange(p.copy(midGainDb = it)) }, midCol, 44.dp, String.format("%+.1fdB", p.midGainDb), bipolar = true)
            RotaryKnob("Hi Gain", p.highGainDb, -12f..12f, 0f, { onChange(p.copy(highGainDb = it)) }, highCol, 44.dp, String.format("%+.1fdB", p.highGainDb), bipolar = true)
        }
    }
}

// --- Non-Linear Reverb (Gunmetal steel rack + LCD + chicken-head knobs + bottom slotted MIX) ---
@Composable
fun StereoReverbEditor(p: StereoReverbParams, onChange: (StereoReverbParams) -> Unit) {
    val timeMs = (30 + (p.roomSize * 1200).toInt())
    NonLinearReverbHardwarePanel(
        modelName = "non-linear-reverb",
        lowEq = p.mass,
        highEq = (1f - p.damping).coerceIn(0f, 1f),
        timeMs = p.roomSize,
        timeLabel = "$timeMs ms",
        mix = p.mix,
        onLowEqChange = { onChange(p.copy(mass = it)) },
        onHighEqChange = { onChange(p.copy(damping = (1f - it).coerceIn(0f, 1f))) },
        onTimeChange = { onChange(p.copy(roomSize = it)) },
        onMixChange = { onChange(p.copy(mix = it)) },
        extraControls = {
            GrandTogglePill(if (p.freeze) "FREEZE ON" else "FREEZE", p.freeze, AccentCyan) {
                onChange(p.copy(freeze = !p.freeze))
            }
        }
    )
}

// --- Send B / Insert: Delay (Dark carbon + Timing/Beat/Feedback + vertical Mix fader) ---
@Composable
fun PingPongDelayEditor(p: PingPongDelayParams, onChange: (PingPongDelayParams) -> Unit) {
    DelayHardwarePanel(
        modelName = "delay",
        timeMs = p.timeMs,
        feedback = p.feedback,
        mix = p.mix,
        onTimeChange = { onChange(p.copy(timeMs = it)) },
        onFeedbackChange = { onChange(p.copy(feedback = it)) },
        onMixChange = { onChange(p.copy(mix = it)) },
        extraRow = {
            BrushedHorizontalSlider(
                label = "Tone",
                value = p.tone,
                valueRange = 0f..1f,
                valueText = "${(p.tone * 100).toInt()} %",
                onValueChange = { onChange(p.copy(tone = it)) }
            )
        }
    )
}

// --- 3-Band Console EQ, Noise Gate, Tremolo, Guitar Amp ---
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
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF1A1E27))
                .border(1.dp, Color(0xFF333A48), RoundedCornerShape(6.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RotaryKnob("LOW", p.lowGainDb, -15f..15f, 0f, { onChange(p.copy(lowGainDb = it)) }, AccentCyan, 48.dp, String.format("%+.1fdB", p.lowGainDb), bipolar = true)
            RotaryKnob("MID Hz", p.midFreqHz, 250f..5000f, 1000f, { onChange(p.copy(midFreqHz = it)) }, AccentAmber, 48.dp, "${p.midFreqHz.toInt()}Hz")
            RotaryKnob("MID", p.midGainDb, -15f..15f, 0f, { onChange(p.copy(midGainDb = it)) }, AccentCyan, 48.dp, String.format("%+.1fdB", p.midGainDb), bipolar = true)
            RotaryKnob("HIGH", p.highGainDb, -15f..15f, 0f, { onChange(p.copy(highGainDb = it)) }, AccentGreen, 48.dp, String.format("%+.1fdB", p.highGainDb), bipolar = true)
        }
    }
}

@Composable
private fun GateExpanderEditor(p: GateExpanderParams, onChange: (GateExpanderParams) -> Unit) {
    GateRackFaceplate(
        modelName = "noise gate",
        thresholdDb = p.thresholdDb,
        attackMs = p.attackMs,
        releaseMs = p.releaseMs,
        ratioOrRange = p.ratio,
        ratioOrRangeLabel = "RATIO",
        ratioOrRangeRange = 1.5f..20f,
        ratioOrRangeText = String.format("%.1f:1", p.ratio),
        onThresholdChange = { onChange(p.copy(thresholdDb = it)) },
        onAttackChange = { onChange(p.copy(attackMs = it)) },
        onReleaseChange = { onChange(p.copy(releaseMs = it)) },
        onRatioOrRangeChange = { onChange(p.copy(ratio = it)) }
    )
}

@Composable
private fun TremoloEditor(p: TremoloParams, onChange: (TremoloParams) -> Unit) {
    PanTremoloHardwarePanel(
        rateHz = p.rateHz,
        depth = p.depth,
        stereoPhase = p.stereoPhase,
        onRateChange = { onChange(p.copy(rateHz = it)) },
        onDepthChange = { onChange(p.copy(depth = it)) },
        onPhaseChange = { onChange(p.copy(stereoPhase = it)) }
    )
}

@Composable
private fun GuitarAmpEditor(p: GuitarAmpParams, onChange: (GuitarAmpParams) -> Unit) {
    GuitarAmpFaceplate(
        gain = p.gain,
        bass = p.bass,
        mid = p.mid,
        treble = p.treble,
        cabinet = p.cabinet,
        mix = p.mix,
        onGainChange = { onChange(p.copy(gain = it)) },
        onBassChange = { onChange(p.copy(bass = it)) },
        onMidChange = { onChange(p.copy(mid = it)) },
        onTrebleChange = { onChange(p.copy(treble = it)) },
        onCabinetChange = { onChange(p.copy(cabinet = it)) },
        onMixChange = { onChange(p.copy(mix = it)) }
    )
}

// --- Grand Tune Inline Editor (pinned AUTO KEY button + zero-scroll sliders) ---
@Composable
private fun GrandTuneInlineEditor(
    p: GrandTuneParams,
    meters: MeterSnapshot,
    onChange: (GrandTuneParams) -> Unit,
    onAutoDetectKey: () -> Unit,
    onOpenTunePro: (Boolean) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "KEY: ${NOTE_NAMES.getOrElse(p.rootNote) { "G" }} ${p.scale.label}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = AccentGoldBright,
                modifier = Modifier.weight(1f)
            )
            ToggleTag("AUTO KEY", true, AccentGreen, onAutoDetectKey)
            ToggleTag("Open Console", true, AccentAmber) { onOpenTunePro(false) }
            ToggleTag("Pitch Editor", false, AccentCyan) { onOpenTunePro(true) }
        }
        VocalTuneMeterBars(meters.detectedPitchNote, meters.detectedPitchHz, p.rootNote, p.scale, Modifier.fillMaxWidth().weight(1f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF1A1E27))
                .border(1.dp, Color(0xFF333A48), RoundedCornerShape(6.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            RotaryKnob("Retune", p.retuneTimeMs, 0f..250f, 35f, { onChange(p.copy(retuneTimeMs = it)) }, AccentAmber, 48.dp, "${p.retuneTimeMs.toInt()}ms")
            RotaryKnob("Amount", p.retuneAmount * 100f, 0f..100f, 80f, { onChange(p.copy(retuneAmount = it / 100f)) }, AccentGreen, 48.dp, "${(p.retuneAmount * 100).toInt()}%")
            RotaryKnob("Formant", p.formantCorr * 100f, 0f..100f, 50f, { onChange(p.copy(formantCorr = it / 100f)) }, AccentCyan, 48.dp, "${(p.formantCorr * 100).toInt()}%")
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
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        EqCurveDisplay(bands, AccentCyan, Modifier.fillMaxWidth().weight(1f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF1A1E27))
                .border(1.dp, Color(0xFF333A48), RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RotaryKnob("Low", p.lowGainDb, -15f..15f, 0f, { onChange(p.copy(lowGainDb = it)) }, AccentCyan, 44.dp, String.format("%+.1f", p.lowGainDb), bipolar = true)
            RotaryKnob("LowMid", p.lowMidGainDb, -15f..15f, 0f, { onChange(p.copy(lowMidGainDb = it)) }, AccentCyan, 44.dp, String.format("%+.1f", p.lowMidGainDb), bipolar = true)
            RotaryKnob("HiMid", p.highMidGainDb, -15f..15f, 0f, { onChange(p.copy(highMidGainDb = it)) }, AccentCyan, 44.dp, String.format("%+.1f", p.highMidGainDb), bipolar = true)
            RotaryKnob("High", p.highGainDb, -15f..15f, 0f, { onChange(p.copy(highGainDb = it)) }, AccentCyan, 44.dp, String.format("%+.1f", p.highGainDb), bipolar = true)
            RotaryKnob("Low Hz", p.lowFreqHz, 50f..400f, 120f, { onChange(p.copy(lowFreqHz = it)) }, AccentAmber, 44.dp, "${p.lowFreqHz.toInt()}Hz")
            RotaryKnob("Mid Hz", p.midFreqHz, 300f..3500f, 1000f, { onChange(p.copy(midFreqHz = it)) }, AccentAmber, 44.dp, "${p.midFreqHz.toInt()}Hz")
            RotaryKnob("High Hz", p.highFreqHz, 3500f..14000f, 7000f, { onChange(p.copy(highFreqHz = it)) }, AccentAmber, 44.dp, "${String.format("%.1f", p.highFreqHz / 1000f)}k")
        }
    }
}

@Composable
private fun DynamicEqEditor(p: DynamicEqParams, onChange: (DynamicEqParams) -> Unit) {
    val bands = remember(p) {
        listOf(
            EqBand(120f, p.lowGainDb, 0.9f, FilterType.LOW_SHELF),
            EqBand(p.midFreqHz, (p.midRangeDb * 0.45f), 1.4f, FilterType.PEAK),
            EqBand(8000f, p.highGainDb, 0.9f, FilterType.HIGH_SHELF)
        )
    }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        EqCurveDisplay(bands, AccentCyan, Modifier.fillMaxWidth().weight(1f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF1A1E27))
                .border(1.dp, AccentCyan.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RotaryKnob("Low", p.lowGainDb, -12f..12f, 0f, { onChange(p.copy(lowGainDb = it)) }, AccentCyan, 46.dp, String.format("%+.1fdB", p.lowGainDb), bipolar = true)
            RotaryKnob("Dyn Hz", p.midFreqHz, 300f..8000f, 1800f, { onChange(p.copy(midFreqHz = it)) }, AccentCyan, 46.dp, "${p.midFreqHz.toInt()}Hz")
            RotaryKnob("High", p.highGainDb, -12f..12f, 0f, { onChange(p.copy(highGainDb = it)) }, AccentGreen, 46.dp, String.format("%+.1fdB", p.highGainDb), bipolar = true)
            RotaryKnob("Thresh", p.midThreshDb, -42f..0f, -18f, { onChange(p.copy(midThreshDb = it)) }, AccentAmber, 46.dp, "${p.midThreshDb.toInt()}dB")
            RotaryKnob("Range", p.midRangeDb, -16f..0f, -6f, { onChange(p.copy(midRangeDb = it)) }, AccentAmber, 46.dp, "${p.midRangeDb.toInt()}dB")
        }
    }
}

@Composable
private fun LimiterEditor(p: LimiterParams, liveGrDb: Float, onChange: (LimiterParams) -> Unit) {
    BrickwallHardwarePanel(
        modelName = "brickwall",
        thresholdDb = p.thresholdDb,
        releaseMs = p.releaseMs,
        liveGrDb = liveGrDb,
        ceilingDb = p.ceilingDb,
        onThresholdChange = { onChange(p.copy(thresholdDb = it)) },
        onReleaseChange = { onChange(p.copy(releaseMs = it)) },
        onCeilingChange = { onChange(p.copy(ceilingDb = it)) }
    )
}

@Composable
private fun OneKnobPunchyEditor(p: OneKnobPunchyParams, onChange: (OneKnobPunchyParams) -> Unit) {
    KnobDeckPanel("ONE-KNOB PUNCHY", "Instant transient snap + warm low-end glue in a single macro dial") {
        RotaryKnob("PUNCH", p.punch * 100f, 0f..100f, 45f, { onChange(p.copy(punch = it / 100f)) }, AccentAmber, 96.dp, "${(p.punch * 100).toInt()}", showValueInside = true)
    }
}

@Composable
private fun DenoiserEditor(p: DenoiserParams, livePeak: Float = 0.22f, onChange: (DenoiserParams) -> Unit) {
    DenoiserHardwarePanel(
        title = "DEnoiser",
        thresholdDb = p.thresholdDb,
        reduction = p.reduction,
        smooth = p.smooth,
        livePeak = livePeak,
        onThresholdChange = { onChange(p.copy(thresholdDb = it)) },
        onReductionChange = { onChange(p.copy(reduction = it)) },
        onSmoothChange = { onChange(p.copy(smooth = it)) }
    )
}

@Composable
private fun DeReverbEditor(p: DeReverbParams, onChange: (DeReverbParams) -> Unit) {
    DeReverbRackFaceplate(
        amount = p.amount,
        sensitivity = p.sensitivity,
        tailClamp = p.tailClamp,
        onAmountChange = { onChange(p.copy(amount = it)) },
        onSensitivityChange = { onChange(p.copy(sensitivity = it)) },
        onTailClampChange = { onChange(p.copy(tailClamp = it)) }
    )
}

@Composable
private fun HarmonizerEditor(p: HarmonizerParams, onChange: (HarmonizerParams) -> Unit) {
    HarmonizerRackFaceplate(
        modelName = "vocal harmonizer",
        voices = listOf(
            Triple("V1", p.interval1.toInt()) { onChange(p.copy(interval1 = it.toFloat())) },
            Triple("V2", p.interval2.toInt()) { onChange(p.copy(interval2 = it.toFloat())) }
        ),
        spread = p.spread,
        mix = p.mix,
        onSpreadChange = { onChange(p.copy(spread = it)) },
        onMixChange = { onChange(p.copy(mix = it)) }
    )
}

@Composable
private fun TuneEqEditor(p: TuneEqParams, onChange: (TuneEqParams) -> Unit) {
    GrandConsoleEqFaceplate(
        lowDb = p.warmthDb,
        lowMidDb = p.warmthDb * 0.5f,
        midDb = p.presenceDb * 0.5f,
        highMidDb = p.presenceDb,
        airDb = p.airDb,
        tiltDb = ((p.lowCutHz - 140f) / 30f).coerceIn(-6f, 6f),
        onLowChange = { onChange(p.copy(warmthDb = it.coerceIn(-6f, 8f))) },
        onLowMidChange = { onChange(p.copy(warmthDb = it.coerceIn(-6f, 8f))) },
        onMidChange = { onChange(p.copy(presenceDb = it.coerceIn(-6f, 8f))) },
        onHighMidChange = { onChange(p.copy(presenceDb = it.coerceIn(-6f, 8f))) },
        onAirChange = { onChange(p.copy(airDb = it.coerceIn(-6f, 10f))) },
        onTiltChange = { onChange(p.copy(lowCutHz = (140f + it * 20f).coerceIn(40f, 280f))) }
    )
}

@Composable
private fun VocalEnhancerEditor(p: VocalEnhancerParams, onChange: (VocalEnhancerParams) -> Unit) {
    val lowHz = (60 + (p.body * 180).toInt())
    val highKhz = String.format("%.1f kHz", 3.5f + p.air * 8.5f)
    EnhancerHardwarePanel(
        lowDepth = p.body,
        lowTune = p.clarity,
        highDepth = p.air,
        highTune = p.mix,
        lowTuneLabel = "$lowHz Hz",
        highTuneLabel = highKhz,
        onLowDepthChange = { onChange(p.copy(body = it)) },
        onLowTuneChange = { onChange(p.copy(clarity = it)) },
        onHighDepthChange = { onChange(p.copy(air = it)) },
        onHighTuneChange = { onChange(p.copy(mix = it)) }
    )
}

@Composable
private fun DeEsserEditor(p: DeEsserParams, onChange: (DeEsserParams) -> Unit) {
    DeEsserRackFaceplate(
        modelName = "de-esser",
        freqHz = p.freqHz,
        thresholdDb = p.thresholdDb,
        reduction = p.reduction,
        onFreqChange = { onChange(p.copy(freqHz = it)) },
        onThresholdChange = { onChange(p.copy(thresholdDb = it)) },
        onReductionChange = { onChange(p.copy(reduction = it)) }
    )
}

@Composable
private fun VocalLevelerEditor(p: VocalLevelerParams, onChange: (VocalLevelerParams) -> Unit) {
    VocalLevelerFaceplate(
        targetDb = p.targetDb,
        speed = p.speed,
        rangeDb = p.rangeDb,
        onTargetChange = { onChange(p.copy(targetDb = it)) },
        onSpeedChange = { onChange(p.copy(speed = it)) },
        onRangeChange = { onChange(p.copy(rangeDb = it)) }
    )
}

@Composable
private fun ChorusEditor(p: ChorusParams, onChange: (ChorusParams) -> Unit) {
    ChorusHardwarePanel(
        modelName = "chorus",
        rateHz = p.rateHz,
        depth = p.depth,
        mix = p.mix,
        onRateChange = { onChange(p.copy(rateHz = it)) },
        onDepthChange = { onChange(p.copy(depth = it)) },
        onMixChange = { onChange(p.copy(mix = it)) }
    )
}

@Composable
private fun ChorusEnsembleEditor(p: ChorusEnsembleParams, onChange: (ChorusEnsembleParams) -> Unit) {
    ChorusHardwarePanel(
        modelName = "chorus ensemble",
        rateHz = p.rateHz,
        depth = p.depth,
        mix = p.mix,
        onRateChange = { onChange(p.copy(rateHz = it)) },
        onDepthChange = { onChange(p.copy(depth = it)) },
        onMixChange = { onChange(p.copy(mix = it)) },
        extras = {
            BrushedHorizontalSlider(
                label = "Width",
                value = p.width,
                valueRange = 0f..1f,
                valueText = "${(p.width * 100).toInt()}%",
                onValueChange = { onChange(p.copy(width = it)) },
                modifier = Modifier.weight(1f)
            )
            BrushedHorizontalSlider(
                label = "Voices",
                value = p.voices,
                valueRange = 0f..1f,
                valueText = "${(p.voices * 100).toInt()}%",
                onValueChange = { onChange(p.copy(voices = it)) },
                modifier = Modifier.weight(1f)
            )
        }
    )
}

@Composable
private fun FlangerEditor(p: FlangerParams, onChange: (FlangerParams) -> Unit) {
    StompboxModFaceplate(
        modelName = "flanger",
        bodyTop = Color(0xFF4C1D95),
        bodyBottom = Color(0xFF2E1065),
        ledColor = Color(0xFFC084FC),
        rateHz = p.rateHz,
        depth = p.depth,
        feedback = p.feedback,
        mix = p.mix,
        onRateChange = { onChange(p.copy(rateHz = it)) },
        onDepthChange = { onChange(p.copy(depth = it)) },
        onFeedbackChange = { onChange(p.copy(feedback = it)) },
        onMixChange = { onChange(p.copy(mix = it)) }
    )
}

@Composable
private fun PhaserEditor(p: PhaserParams, onChange: (PhaserParams) -> Unit) {
    StompboxModFaceplate(
        modelName = "phaser",
        bodyTop = Color(0xFF155E75),
        bodyBottom = Color(0xFF083344),
        ledColor = Color(0xFF22D3EE),
        rateHz = p.rateHz,
        depth = p.depth,
        feedback = p.feedback,
        mix = p.mix,
        onRateChange = { onChange(p.copy(rateHz = it)) },
        onDepthChange = { onChange(p.copy(depth = it)) },
        onFeedbackChange = { onChange(p.copy(feedback = it)) },
        onMixChange = { onChange(p.copy(mix = it)) }
    )
}

@Composable
private fun SaturatorEditor(p: SaturatorParams, onChange: (SaturatorParams) -> Unit) {
    TapeSaturatorFaceplate(
        modelName = "tape saturator",
        drive = p.drive,
        tone = p.tone,
        mix = p.mix,
        onDriveChange = { onChange(p.copy(drive = it)) },
        onToneChange = { onChange(p.copy(tone = it)) },
        onMixChange = { onChange(p.copy(mix = it)) }
    )
}

@Composable
private fun TelephoneEditor(p: TelephoneParams, onChange: (TelephoneParams) -> Unit) {
    TelephoneIntercomFaceplate(
        lowCutHz = p.lowCutHz,
        highCutHz = p.highCutHz,
        grit = p.grit,
        mix = p.mix,
        onLowCutChange = { onChange(p.copy(lowCutHz = it)) },
        onHighCutChange = { onChange(p.copy(highCutHz = it)) },
        onGritChange = { onChange(p.copy(grit = it)) },
        onMixChange = { onChange(p.copy(mix = it)) }
    )
}

@Composable
private fun UnderwaterEditor(p: UnderwaterParams, onChange: (UnderwaterParams) -> Unit) {
    val pedalFrac = ((p.cutoffHz - 150f) / 1850f).coerceIn(0f, 1f)
    WahPedalHardwarePanel(
        modelName = "wahpedal • underwater",
        rateHz = p.wobble,
        depth = p.resonance,
        emph = p.resonance,
        mix = p.mix,
        pedalPos = pedalFrac,
        onRateChange = { onChange(p.copy(wobble = it)) },
        onDepthChange = { onChange(p.copy(resonance = it)) },
        onEmphChange = { onChange(p.copy(resonance = it)) },
        onMixChange = { onChange(p.copy(mix = it)) },
        onPedalChange = { onChange(p.copy(cutoffHz = 150f + it * 1850f)) }
    )
}

@Composable
private fun SliderDeckPanel(
    title: String,
    subtitle: String,
    accent: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF17181E))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontSize = 15.sp, color = accent, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, fontSize = 10.sp, color = TextSecondary, maxLines = 1)
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
        Box(Modifier.fillMaxWidth().height(2.dp).background(accent.copy(alpha = 0.35f)))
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
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF17181E))
            .border(1.dp, Color(0xFF3F3F3F), RoundedCornerShape(6.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontSize = 16.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(3.dp))
            Text(subtitle, style = MaterialTheme.typography.labelMedium, fontSize = 10.5.sp, color = TextSecondary)
        }
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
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
