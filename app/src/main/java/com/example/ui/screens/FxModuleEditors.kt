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
        FxType.VOCAL_TUNE_LITE -> VocalTuneLiteEditor(
            p = chain.vocalTuneLite,
            onChange = { next -> onUpdateFx { it.copy(vocalTuneLite = next) } },
            track = track,
            selectedClipId = selectedClipId,
            playheadSec = playheadSec,
            meters = meters,
            onSeek = onSeek,
            onOpenTunePro = onOpenTunePro,
            onAutoDetectKey = onAutoDetectKey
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
            onChange = { next -> onUpdateFx { it.copy(grandHarmonizer = next) } },
            onAutoDetectKey = onAutoDetectKey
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
            trackPeak = meters.trackPeaks[trackId] ?: 0f,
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
            onChange = { next -> onUpdateFx { it.copy(vocalHarmonizer2 = next) } },
            onAutoDetectKey = onAutoDetectKey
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

// --- COMPRESSOR (Transfer curve + Live GR trace + Zero-Scroll Studio Sliders) ---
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1E222B))
                .border(1.dp, Color(0xFF333A48))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AmberPillSlider("Threshold", p.thresholdDb, -48f..0f, String.format("%.1fdB", p.thresholdDb), { onChange(p.copy(thresholdDb = it)) }, AccentAmber, Modifier.weight(1f))
                AmberPillSlider("Ratio", p.ratio, 1f..20f, String.format("%.1f:1", p.ratio), { onChange(p.copy(ratio = it)) }, AccentAmber, Modifier.weight(1f))
                AmberPillSlider("Make-up", p.makeupDb, 0f..18f, String.format("%.1fdB", p.makeupDb), { onChange(p.copy(makeupDb = it)) }, AccentGreen, Modifier.weight(1f))
                AmberPillSlider("Amount", p.amount * 100f, 0f..100f, "${(p.amount * 100).toInt()}%", { onChange(p.copy(amount = it / 100f)) }, AccentCyan, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                AmberPillSlider("Attack", p.attackMs, 0.5f..120f, String.format("%.1fms", p.attackMs), { onChange(p.copy(attackMs = it)) }, AccentCyan, Modifier.weight(1f))
                AmberPillSlider("Release", p.releaseMs, 10f..600f, "${p.releaseMs.toInt()}ms", { onChange(p.copy(releaseMs = it)) }, AccentCyan, Modifier.weight(1f))
                AmberPillSlider("Knee", p.kneeDb, 0f..18f, "${p.kneeDb.toInt()}dB", { onChange(p.copy(kneeDb = it)) }, AccentAmber, Modifier.weight(1f))
                ToggleTag("Lookahead", p.lookahead) { onChange(p.copy(lookahead = !p.lookahead)) }
                ToggleTag("Adaptive", p.adaptive) { onChange(p.copy(adaptive = !p.adaptive)) }
            }
        }
    }
}

// --- EQUALIZER (Blue nodes, crisp white curve, Zero-Scroll Sliders) ---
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1E222B))
                .border(1.dp, Color(0xFF333A48))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                p.bands.forEachIndexed { i, _ ->
                    ToggleTag("B${i + 1}", i == selBand, AccentCyan) { selBand = i }
                }
                Spacer(Modifier.weight(1f))
                ToggleTag(band.type.name.replace("_", " "), true, AccentAmber) {
                    val vals = FilterType.entries
                    val next = vals[(vals.indexOf(band.type) + 1) % vals.size]
                    onChange(p.copy(bands = p.bands.toMutableList().apply { set(selBand, band.copy(type = next)) }))
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AmberPillSlider("FREQ", band.freqHz, 30f..18000f, if (band.freqHz >= 1000f) String.format("%.1fk", band.freqHz / 1000f) else "${band.freqHz.toInt()}Hz", { v ->
                    onChange(p.copy(bands = p.bands.toMutableList().apply { set(selBand, band.copy(freqHz = v)) }))
                }, AccentCyan, Modifier.weight(1f))
                AmberPillSlider("GAIN", band.gainDb, -18f..18f, String.format("%+.1fdB", band.gainDb), { v ->
                    onChange(p.copy(bands = p.bands.toMutableList().apply { set(selBand, band.copy(gainDb = v)) }))
                }, AccentAmber, Modifier.weight(1f))
                AmberPillSlider("Q", band.q, 0.3f..8f, String.format("%.2f", band.q), { v ->
                    onChange(p.copy(bands = p.bands.toMutableList().apply { set(selBand, band.copy(q = v)) }))
                }, AccentGreen, Modifier.weight(1f))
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

        // Zero-Scroll Band Sliders (LOW / MID / HIGH Ratio & Gain)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF171C28))
                .border(1.dp, Color(0xFF2B3448))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AmberPillSlider("Low Rat", p.lowRatio, 1f..10f, String.format("%.1f:1", p.lowRatio), { onChange(p.copy(lowRatio = it)) }, lowCol, Modifier.weight(1f))
                AmberPillSlider("Mid Rat", p.midRatio, 1f..10f, String.format("%.1f:1", p.midRatio), { onChange(p.copy(midRatio = it)) }, midCol, Modifier.weight(1f))
                AmberPillSlider("High Rat", p.highRatio, 1f..10f, String.format("%.1f:1", p.highRatio), { onChange(p.copy(highRatio = it)) }, highCol, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AmberPillSlider("Low Gain", p.lowGainDb, -12f..12f, String.format("%+.1fdB", p.lowGainDb), { onChange(p.copy(lowGainDb = it)) }, lowCol, Modifier.weight(1f))
                AmberPillSlider("Mid Gain", p.midGainDb, -12f..12f, String.format("%+.1fdB", p.midGainDb), { onChange(p.copy(midGainDb = it)) }, midCol, Modifier.weight(1f))
                AmberPillSlider("High Gain", p.highGainDb, -12f..12f, String.format("%+.1fdB", p.highGainDb), { onChange(p.copy(highGainDb = it)) }, highCol, Modifier.weight(1f))
            }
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
    SliderDeckPanel("STEREO PING-PONG DELAY", "Cross-fed L/R rhythmic echo with analog tone filter", AccentAmber) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Time", p.timeMs, 40f..1200f, "${p.timeMs.toInt()}ms", { onChange(p.copy(timeMs = it)) }, AccentAmber, Modifier.weight(1f))
            AmberPillSlider("Feedback", p.feedback, 0f..0.92f, "${(p.feedback * 100).toInt()}%", { onChange(p.copy(feedback = it)) }, Color(0xFFFB923C), Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Tone", p.tone, 0f..1f, "${(p.tone * 100).toInt()}%", { onChange(p.copy(tone = it)) }, AccentCyan, Modifier.weight(1f))
            AmberPillSlider("Mix", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", { onChange(p.copy(mix = it)) }, AccentGreen, Modifier.weight(1f))
        }
    }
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
            modifier = Modifier.fillMaxWidth().background(Color(0xFF1E222B)).border(1.dp, Color(0xFF333A48)).padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AmberPillSlider("LOW", p.lowGainDb, -15f..15f, String.format("%+.1fdB", p.lowGainDb), { onChange(p.copy(lowGainDb = it)) }, AccentCyan, Modifier.weight(1f))
            AmberPillSlider("MID FREQ", p.midFreqHz, 250f..5000f, "${p.midFreqHz.toInt()}Hz", { onChange(p.copy(midFreqHz = it)) }, AccentAmber, Modifier.weight(1f))
            AmberPillSlider("MID GAIN", p.midGainDb, -15f..15f, String.format("%+.1fdB", p.midGainDb), { onChange(p.copy(midGainDb = it)) }, AccentCyan, Modifier.weight(1f))
            AmberPillSlider("HIGH", p.highGainDb, -15f..15f, String.format("%+.1fdB", p.highGainDb), { onChange(p.copy(highGainDb = it)) }, AccentGreen, Modifier.weight(1f))
        }
    }
}

@Composable
private fun GateExpanderEditor(p: GateExpanderParams, onChange: (GateExpanderParams) -> Unit) {
    SliderDeckPanel("NOISE GATE / EXPANDER", "Cleans room noise & headphone bleed between vocal phrases", AccentGreen) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Threshold", p.thresholdDb, -72f..-6f, "${p.thresholdDb.toInt()}dB", { onChange(p.copy(thresholdDb = it)) }, AccentGreen, Modifier.weight(1f))
            AmberPillSlider("Ratio", p.ratio, 1.5f..20f, String.format("%.1f:1", p.ratio), { onChange(p.copy(ratio = it)) }, AccentAmber, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Attack", p.attackMs, 0.5f..40f, String.format("%.1fms", p.attackMs), { onChange(p.copy(attackMs = it)) }, AccentCyan, Modifier.weight(1f))
            AmberPillSlider("Release", p.releaseMs, 10f..400f, "${p.releaseMs.toInt()}ms", { onChange(p.copy(releaseMs = it)) }, AccentGreen, Modifier.weight(1f))
        }
    }
}

@Composable
private fun TremoloEditor(p: TremoloParams, onChange: (TremoloParams) -> Unit) {
    SliderDeckPanel("STEREO TREMOLO", "Rhythmic amplitude modulation with stereo L/R phase offset", AccentAmber) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Rate", p.rateHz, 0.2f..18f, String.format("%.1fHz", p.rateHz), { onChange(p.copy(rateHz = it)) }, AccentAmber, Modifier.weight(1f))
            AmberPillSlider("Depth", p.depth, 0f..1f, "${(p.depth * 100).toInt()}%", { onChange(p.copy(depth = it)) }, AccentCyan, Modifier.weight(1f))
        }
        AmberPillSlider("Stereo Phase", p.stereoPhase, 0f..1f, "${(p.stereoPhase * 180).toInt()}°", { onChange(p.copy(stereoPhase = it)) }, AccentGreen, Modifier.fillMaxWidth())
    }
}

@Composable
private fun GuitarAmpEditor(p: GuitarAmpParams, onChange: (GuitarAmpParams) -> Unit) {
    SliderDeckPanel("GUITAR AMP / OVERDRIVE", "Tube preamp saturation with 3-band tone stack & cabinet filter", AccentRed) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Gain", p.gain, 0f..1f, "${(p.gain * 100).toInt()}%", { onChange(p.copy(gain = it)) }, AccentRed, Modifier.weight(1f))
            AmberPillSlider("Bass", p.bass, 0f..1f, "${(p.bass * 100).toInt()}%", { onChange(p.copy(bass = it)) }, AccentAmber, Modifier.weight(1f))
            AmberPillSlider("Mid", p.mid, 0f..1f, "${(p.mid * 100).toInt()}%", { onChange(p.copy(mid = it)) }, AccentAmber, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Treble", p.treble, 0f..1f, "${(p.treble * 100).toInt()}%", { onChange(p.copy(treble = it)) }, AccentCyan, Modifier.weight(1f))
            AmberPillSlider("Cabinet", p.cabinet, 0f..1f, "${(p.cabinet * 100).toInt()}%", { onChange(p.copy(cabinet = it)) }, AccentGreen, Modifier.weight(1f))
            AmberPillSlider("Mix", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", { onChange(p.copy(mix = it)) }, AccentAmber, Modifier.weight(1f))
        }
    }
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
                .background(Color(0xFF1E222B))
                .border(1.dp, Color(0xFF333A48))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AmberPillSlider("Retune", p.retuneTimeMs, 0f..250f, "${p.retuneTimeMs.toInt()}ms", { onChange(p.copy(retuneTimeMs = it)) }, AccentAmber, Modifier.weight(1f))
            AmberPillSlider("Amount", p.retuneAmount * 100f, 0f..100f, "${(p.retuneAmount * 100).toInt()}%", { onChange(p.copy(retuneAmount = it / 100f)) }, AccentGreen, Modifier.weight(1f))
            AmberPillSlider("Formant", p.formantCorr * 100f, 0f..100f, "${(p.formantCorr * 100).toInt()}%", { onChange(p.copy(formantCorr = it / 100f)) }, AccentCyan, Modifier.weight(1f))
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
        Column(
            modifier = Modifier.fillMaxWidth().background(Color(0xFF1E222B)).border(1.dp, Color(0xFF333A48)).padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AmberPillSlider("Low", p.lowGainDb, -15f..15f, String.format("%+.1f", p.lowGainDb), { onChange(p.copy(lowGainDb = it)) }, AccentCyan, Modifier.weight(1f))
                AmberPillSlider("LowMid", p.lowMidGainDb, -15f..15f, String.format("%+.1f", p.lowMidGainDb), { onChange(p.copy(lowMidGainDb = it)) }, AccentCyan, Modifier.weight(1f))
                AmberPillSlider("HiMid", p.highMidGainDb, -15f..15f, String.format("%+.1f", p.highMidGainDb), { onChange(p.copy(highMidGainDb = it)) }, AccentCyan, Modifier.weight(1f))
                AmberPillSlider("High", p.highGainDb, -15f..15f, String.format("%+.1f", p.highGainDb), { onChange(p.copy(highGainDb = it)) }, AccentCyan, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AmberPillSlider("Low Hz", p.lowFreqHz, 50f..400f, "${p.lowFreqHz.toInt()}Hz", { onChange(p.copy(lowFreqHz = it)) }, AccentAmber, Modifier.weight(1f))
                AmberPillSlider("Mid Hz", p.midFreqHz, 300f..3500f, "${p.midFreqHz.toInt()}Hz", { onChange(p.copy(midFreqHz = it)) }, AccentAmber, Modifier.weight(1f))
                AmberPillSlider("High Hz", p.highFreqHz, 3500f..14000f, "${(p.highFreqHz / 1000f).toInt()}kHz", { onChange(p.copy(highFreqHz = it)) }, AccentAmber, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DynamicEqEditor(p: DynamicEqParams, onChange: (DynamicEqParams) -> Unit) {
    SliderDeckPanel("DYNAMIC EQ", "Frequency-dependent attenuation that reacts to vocal resonance spikes", AccentCyan) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Low", p.lowGainDb, -12f..12f, String.format("%+.1fdB", p.lowGainDb), { onChange(p.copy(lowGainDb = it)) }, AccentCyan, Modifier.weight(1f))
            AmberPillSlider("Dyn Freq", p.midFreqHz, 300f..8000f, "${p.midFreqHz.toInt()}Hz", { onChange(p.copy(midFreqHz = it)) }, AccentCyan, Modifier.weight(1f))
            AmberPillSlider("High", p.highGainDb, -12f..12f, String.format("%+.1fdB", p.highGainDb), { onChange(p.copy(highGainDb = it)) }, AccentGreen, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Threshold", p.midThreshDb, -42f..0f, "${p.midThreshDb.toInt()}dB", { onChange(p.copy(midThreshDb = it)) }, AccentAmber, Modifier.weight(1f))
            AmberPillSlider("Range", p.midRangeDb, -16f..0f, "${p.midRangeDb.toInt()}dB", { onChange(p.copy(midRangeDb = it)) }, AccentAmber, Modifier.weight(1f))
        }
    }
}

@Composable
private fun LimiterEditor(p: LimiterParams, liveGrDb: Float, onChange: (LimiterParams) -> Unit) {
    SliderDeckPanel("BRICKWALL LIMITER", "Prevents clipping with transparent ceiling  •  GR: ${String.format("%.1f", liveGrDb)} dB", AccentRed) {
        AmberPillSlider("Threshold", p.thresholdDb, -24f..0f, String.format("%.1fdB", p.thresholdDb), { onChange(p.copy(thresholdDb = it)) }, AccentRed, Modifier.fillMaxWidth())
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Ceiling", p.ceilingDb, -6f..0f, String.format("%.1fdB", p.ceilingDb), { onChange(p.copy(ceilingDb = it)) }, AccentRed, Modifier.weight(1f))
            AmberPillSlider("Release", p.releaseMs, 10f..400f, "${p.releaseMs.toInt()}ms", { onChange(p.copy(releaseMs = it)) }, AccentAmber, Modifier.weight(1f))
        }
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
    SliderDeckPanel("DENOISER", "Adaptive broadband hum & hiss reduction", AccentGreen) {
        AmberPillSlider("Threshold", p.thresholdDb, -70f..-18f, "${p.thresholdDb.toInt()}dB", { onChange(p.copy(thresholdDb = it)) }, AccentGreen, Modifier.fillMaxWidth())
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Reduction", p.reduction, 0f..1f, "${(p.reduction * 100).toInt()}%", { onChange(p.copy(reduction = it)) }, AccentAmber, Modifier.weight(1f))
            AmberPillSlider("Smooth", p.smooth, 0f..1f, "${(p.smooth * 100).toInt()}%", { onChange(p.copy(smooth = it)) }, AccentCyan, Modifier.weight(1f))
        }
    }
}

@Composable
private fun DeReverbEditor(p: DeReverbParams, onChange: (DeReverbParams) -> Unit) {
    SliderDeckPanel("DE-REVERB", "Tightens untreated room reflections & echo tails", AccentCyan) {
        AmberPillSlider("Amount", p.amount, 0f..1f, "${(p.amount * 100).toInt()}%", { onChange(p.copy(amount = it)) }, AccentCyan, Modifier.fillMaxWidth())
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Sensitivity", p.sensitivity, 0f..1f, "${(p.sensitivity * 100).toInt()}%", { onChange(p.copy(sensitivity = it)) }, AccentAmber, Modifier.weight(1f))
            AmberPillSlider("Tail Clamp", p.tailClamp, 0f..1f, "${(p.tailClamp * 100).toInt()}%", { onChange(p.copy(tailClamp = it)) }, AccentGreen, Modifier.weight(1f))
        }
    }
}

@Composable
private fun HarmonizerEditor(p: HarmonizerParams, onChange: (HarmonizerParams) -> Unit) {
    SliderDeckPanel("VOCAL HARMONIZER", "Dual-voice pitch-shifted harmony stack with stereo width", AccentAmber) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Voice 1", p.interval1, -12f..12f, String.format("%+.0f st", p.interval1), { onChange(p.copy(interval1 = it)) }, AccentAmber, Modifier.weight(1f))
            AmberPillSlider("Voice 2", p.interval2, -12f..12f, String.format("%+.0f st", p.interval2), { onChange(p.copy(interval2 = it)) }, AccentCyan, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Spread", p.spread, 0f..1f, "${(p.spread * 100).toInt()}%", { onChange(p.copy(spread = it)) }, AccentCyan, Modifier.weight(1f))
            AmberPillSlider("Mix", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", { onChange(p.copy(mix = it)) }, AccentGreen, Modifier.weight(1f))
        }
    }
}

@Composable
private fun TuneEqEditor(p: TuneEqParams, onChange: (TuneEqParams) -> Unit) {
    SliderDeckPanel("TUNE EQ", "Vocal tone shaper: rumble cut, warmth, presence & air", AccentAmber) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Low Cut", p.lowCutHz, 40f..280f, "${p.lowCutHz.toInt()}Hz", { onChange(p.copy(lowCutHz = it)) }, AccentAmber, Modifier.weight(1f))
            AmberPillSlider("Warmth", p.warmthDb, -6f..8f, String.format("%+.1fdB", p.warmthDb), { onChange(p.copy(warmthDb = it)) }, AccentAmber, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Presence", p.presenceDb, -6f..8f, String.format("%+.1fdB", p.presenceDb), { onChange(p.copy(presenceDb = it)) }, AccentGreen, Modifier.weight(1f))
            AmberPillSlider("Air", p.airDb, -6f..10f, String.format("%+.1fdB", p.airDb), { onChange(p.copy(airDb = it)) }, AccentCyan, Modifier.weight(1f))
        }
    }
}

@Composable
private fun VocalEnhancerEditor(p: VocalEnhancerParams, onChange: (VocalEnhancerParams) -> Unit) {
    SliderDeckPanel("VOCAL ENHANCER", "Harmonic exciter adding body, studio clarity & silky top-end", AccentGreen) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Body", p.body, 0f..1f, "${(p.body * 100).toInt()}%", { onChange(p.copy(body = it)) }, AccentGreen, Modifier.weight(1f))
            AmberPillSlider("Clarity", p.clarity, 0f..1f, "${(p.clarity * 100).toInt()}%", { onChange(p.copy(clarity = it)) }, AccentCyan, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Air", p.air, 0f..1f, "${(p.air * 100).toInt()}%", { onChange(p.copy(air = it)) }, AccentGreen, Modifier.weight(1f))
            AmberPillSlider("Mix", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", { onChange(p.copy(mix = it)) }, AccentAmber, Modifier.weight(1f))
        }
    }
}

@Composable
private fun DeEsserEditor(p: DeEsserParams, onChange: (DeEsserParams) -> Unit) {
    SliderDeckPanel("DE-ESSER", "Tames harsh S / T / Sh sibilance dynamically", AccentAmber) {
        AmberPillSlider("Frequency", p.freqHz, 3500f..11000f, String.format("%.1fkHz", p.freqHz / 1000f), { onChange(p.copy(freqHz = it)) }, AccentAmber, Modifier.fillMaxWidth())
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Threshold", p.thresholdDb, -42f..-4f, "${p.thresholdDb.toInt()}dB", { onChange(p.copy(thresholdDb = it)) }, AccentRed, Modifier.weight(1f))
            AmberPillSlider("Reduction", p.reduction, 0f..1f, "${(p.reduction * 100).toInt()}%", { onChange(p.copy(reduction = it)) }, AccentCyan, Modifier.weight(1f))
        }
    }
}

@Composable
private fun VocalLevelerEditor(p: VocalLevelerParams, onChange: (VocalLevelerParams) -> Unit) {
    SliderDeckPanel("VOCAL LEVELER", "Automatic volume rider keeping lead vocals evenly balanced", AccentCyan) {
        AmberPillSlider("Target", p.targetDb, -30f..-4f, "${p.targetDb.toInt()}dB", { onChange(p.copy(targetDb = it)) }, AccentCyan, Modifier.fillMaxWidth())
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Speed", p.speed, 0f..1f, "${(p.speed * 100).toInt()}%", { onChange(p.copy(speed = it)) }, AccentAmber, Modifier.weight(1f))
            AmberPillSlider("Range", p.rangeDb, 3f..24f, "${p.rangeDb.toInt()}dB", { onChange(p.copy(rangeDb = it)) }, AccentGreen, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ChorusEditor(p: ChorusParams, onChange: (ChorusParams) -> Unit) {
    SliderDeckPanel("CHORUS", "Lush analog stereo chorus modulation", AccentViolet) {
        AmberPillSlider("Rate", p.rateHz, 0.1f..5f, String.format("%.2fHz", p.rateHz), { onChange(p.copy(rateHz = it)) }, AccentViolet, Modifier.fillMaxWidth())
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Depth", p.depth, 0f..1f, "${(p.depth * 100).toInt()}%", { onChange(p.copy(depth = it)) }, AccentCyan, Modifier.weight(1f))
            AmberPillSlider("Mix", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", { onChange(p.copy(mix = it)) }, AccentAmber, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ChorusEnsembleEditor(p: ChorusEnsembleParams, onChange: (ChorusEnsembleParams) -> Unit) {
    SliderDeckPanel("CHORUS ENSEMBLE", "Multi-voice lush ensemble shimmer & stereo widening", AccentViolet) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Rate", p.rateHz, 0.1f..4f, String.format("%.2fHz", p.rateHz), { onChange(p.copy(rateHz = it)) }, AccentViolet, Modifier.weight(1f))
            AmberPillSlider("Depth", p.depth, 0f..1f, "${(p.depth * 100).toInt()}%", { onChange(p.copy(depth = it)) }, AccentCyan, Modifier.weight(1f))
            AmberPillSlider("Voices", p.voices, 0f..1f, "${(p.voices * 100).toInt()}%", { onChange(p.copy(voices = it)) }, AccentViolet, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Width", p.width, 0f..1f, "${(p.width * 100).toInt()}%", { onChange(p.copy(width = it)) }, AccentGreen, Modifier.weight(1f))
            AmberPillSlider("Mix", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", { onChange(p.copy(mix = it)) }, AccentAmber, Modifier.weight(1f))
        }
    }
}

@Composable
private fun FlangerEditor(p: FlangerParams, onChange: (FlangerParams) -> Unit) {
    SliderDeckPanel("FLANGER", "Jet-sweep resonant comb modulation", AccentViolet) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Rate", p.rateHz, 0.05f..4f, String.format("%.2fHz", p.rateHz), { onChange(p.copy(rateHz = it)) }, AccentViolet, Modifier.weight(1f))
            AmberPillSlider("Depth", p.depth, 0f..1f, "${(p.depth * 100).toInt()}%", { onChange(p.copy(depth = it)) }, AccentCyan, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Feedback", p.feedback, 0f..0.9f, "${(p.feedback * 100).toInt()}%", { onChange(p.copy(feedback = it)) }, AccentAmber, Modifier.weight(1f))
            AmberPillSlider("Mix", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", { onChange(p.copy(mix = it)) }, AccentGreen, Modifier.weight(1f))
        }
    }
}

@Composable
private fun PhaserEditor(p: PhaserParams, onChange: (PhaserParams) -> Unit) {
    SliderDeckPanel("PHASER", "Sweeping 4-stage all-pass filter phasing", AccentCyan) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Rate", p.rateHz, 0.05f..4f, String.format("%.2fHz", p.rateHz), { onChange(p.copy(rateHz = it)) }, AccentCyan, Modifier.weight(1f))
            AmberPillSlider("Depth", p.depth, 0f..1f, "${(p.depth * 100).toInt()}%", { onChange(p.copy(depth = it)) }, AccentCyan, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Feedback", p.feedback, 0f..0.85f, "${(p.feedback * 100).toInt()}%", { onChange(p.copy(feedback = it)) }, AccentAmber, Modifier.weight(1f))
            AmberPillSlider("Mix", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", { onChange(p.copy(mix = it)) }, AccentGreen, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SaturatorEditor(p: SaturatorParams, onChange: (SaturatorParams) -> Unit) {
    SliderDeckPanel("TAPE SATURATOR", "Warm analog magnetic tape harmonic drive & glue", AccentAmber) {
        AmberPillSlider("Drive", p.drive, 0f..1f, "${(p.drive * 100).toInt()}%", { onChange(p.copy(drive = it)) }, Color(0xFFF97316), Modifier.fillMaxWidth())
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Tone", p.tone, 0f..1f, "${(p.tone * 100).toInt()}%", { onChange(p.copy(tone = it)) }, AccentCyan, Modifier.weight(1f))
            AmberPillSlider("Mix", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", { onChange(p.copy(mix = it)) }, AccentGreen, Modifier.weight(1f))
        }
    }
}

@Composable
private fun TelephoneEditor(p: TelephoneParams, onChange: (TelephoneParams) -> Unit) {
    SliderDeckPanel("TELEPHONE FX", "Vintage bandpass lo-fi telephone vocal filter", AccentAmber) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Low Cut", p.lowCutHz, 200f..1200f, "${p.lowCutHz.toInt()}Hz", { onChange(p.copy(lowCutHz = it)) }, AccentAmber, Modifier.weight(1f))
            AmberPillSlider("High Cut", p.highCutHz, 1500f..5000f, "${p.highCutHz.toInt()}Hz", { onChange(p.copy(highCutHz = it)) }, AccentAmber, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Grit", p.grit, 0f..1f, "${(p.grit * 100).toInt()}%", { onChange(p.copy(grit = it)) }, AccentRed, Modifier.weight(1f))
            AmberPillSlider("Mix", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", { onChange(p.copy(mix = it)) }, AccentGreen, Modifier.weight(1f))
        }
    }
}

@Composable
private fun UnderwaterEditor(p: UnderwaterParams, onChange: (UnderwaterParams) -> Unit) {
    SliderDeckPanel("UNDERWATER FX", "Submerged resonant low-pass sweep & wobble", AccentCyan) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Cutoff", p.cutoffHz, 150f..2000f, "${p.cutoffHz.toInt()}Hz", { onChange(p.copy(cutoffHz = it)) }, AccentCyan, Modifier.weight(1f))
            AmberPillSlider("Resonance", p.resonance, 0f..1f, "${(p.resonance * 100).toInt()}%", { onChange(p.copy(resonance = it)) }, AccentCyan, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmberPillSlider("Wobble", p.wobble, 0f..1f, "${(p.wobble * 100).toInt()}%", { onChange(p.copy(wobble = it)) }, AccentViolet, Modifier.weight(1f))
            AmberPillSlider("Mix", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", { onChange(p.copy(mix = it)) }, AccentGreen, Modifier.weight(1f))
        }
    }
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
