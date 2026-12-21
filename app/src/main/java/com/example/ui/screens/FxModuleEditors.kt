package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FxModuleEditorBody(
    fxType: FxType,
    fx: TrackFxChain,
    meters: MeterSnapshot,
    trackId: String,
    onUpdateFx: ((TrackFxChain) -> TrackFxChain) -> Unit
) {
    when (fxType) {
        FxType.GRAND_TUNE -> {
            val p = fx.grandTune
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Live Pitch Readout + Auto/Manual switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(LcdScreenBg)
                            .border(1.dp, BevelBorder, RoundedCornerShape(6.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("DETECTED PITCH", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        val noteLbl = if (meters.detectedPitchNote in 0..11) {
                            "${NOTE_NAMES[meters.detectedPitchNote]}  (${meters.detectedPitchHz.toInt()} Hz)"
                        } else "-- Hz"
                        Text(noteLbl, style = MaterialTheme.typography.titleMedium, color = AccentGreen)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ScaleChip("AUTO", p.autoDetect, AccentCyan) {
                            onUpdateFx { it.copy(grandTune = p.copy(autoDetect = true)) }
                        }
                        ScaleChip("MANUAL", !p.autoDetect, AccentAmber) {
                            onUpdateFx { it.copy(grandTune = p.copy(autoDetect = false)) }
                        }
                    }
                }

                // Root Key Selector (C..B)
                Text("ROOT KEY", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    NOTE_NAMES.forEachIndexed { idx, name ->
                        ScaleChip(name, p.rootNote == idx, AccentCyan) {
                            onUpdateFx { it.copy(grandTune = p.copy(rootNote = idx)) }
                        }
                    }
                }

                // Scale Selector
                Text("SCALE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MusicalScale.entries.forEach { sc ->
                        ScaleChip(sc.label, p.scale == sc, AccentAmber) {
                            onUpdateFx {
                                it.copy(grandTune = p.copy(scale = sc, enabledNotes = sc.intervals))
                            }
                        }
                    }
                }

                // Interactive 12-Note Piano Scale Roll
                Text("12-NOTE PIANO SCALE ROLL (Tap to toggle notes)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                PianoScaleRoll(
                    rootNote = p.rootNote,
                    enabledNotes = if (p.autoDetect) p.scale.intervals else p.enabledNotes,
                    detectedNote = meters.detectedPitchNote,
                    onToggleNote = { rel ->
                        val cur = if (p.autoDetect) p.scale.intervals else p.enabledNotes
                        val next = if (cur.contains(rel)) cur - rel else cur + rel
                        onUpdateFx { it.copy(grandTune = p.copy(autoDetect = false, enabledNotes = next)) }
                    }
                )

                // Rotary Knobs
                KnobGrid {
                    RotaryKnob("RETUNE", p.retuneSpeed, 0f..1f, 0.72f, { v -> onUpdateFx { it.copy(grandTune = p.copy(retuneSpeed = v)) } }, AccentCyan, valueText = "${(p.retuneSpeed * 100).toInt()}%")
                    RotaryKnob("HUMANIZE", p.humanize, 0f..1f, 0.25f, { v -> onUpdateFx { it.copy(grandTune = p.copy(humanize = v)) } }, AccentAmber, valueText = "${(p.humanize * 100).toInt()}%")
                    RotaryKnob("FORMANT", p.formantShift, -1f..1f, 0f, { v -> onUpdateFx { it.copy(grandTune = p.copy(formantShift = v)) } }, AccentViolet, bipolar = true, valueText = String.format("%+.2f", p.formantShift))
                    RotaryKnob("MIX", p.mix, 0f..1f, 1f, { v -> onUpdateFx { it.copy(grandTune = p.copy(mix = v)) } }, AccentGreen, valueText = "${(p.mix * 100).toInt()}%")
                }
            }
        }

        FxType.PEQ_2 -> {
            val p = fx.peq2
            var selBand by remember { mutableIntStateOf(0) }
            val band = p.bands[selBand.coerceIn(0, p.bands.lastIndex)]
            val bandCol = PEQ2_BAND_COLORS[selBand % PEQ2_BAND_COLORS.size]

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Peq2InteractiveGraph(
                    bands = p.bands,
                    selectedBand = selBand,
                    onSelectBand = { selBand = it },
                    onBandChange = { idx, updated ->
                        val next = p.bands.toMutableList().apply { set(idx, updated) }
                        onUpdateFx { it.copy(peq2 = p.copy(bands = next)) }
                    },
                    modifier = Modifier.fillMaxWidth().height(190.dp)
                )

                // Band selector chips 1..7
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    p.bands.forEachIndexed { idx, b ->
                        val col = PEQ2_BAND_COLORS[idx % PEQ2_BAND_COLORS.size]
                        ScaleChip("${idx + 1} ${DspMath.formatFreq(b.freqHz)}", selBand == idx, col) { selBand = idx }
                    }
                }

                KnobGrid {
                    RotaryKnob("FREQ", DspMath.freqToNorm(band.freqHz), 0f..1f, 0.5f, { n ->
                        val next = p.bands.toMutableList().apply { set(selBand, band.copy(freqHz = DspMath.normToFreq(n))) }
                        onUpdateFx { it.copy(peq2 = p.copy(bands = next)) }
                    }, bandCol, valueText = "${DspMath.formatFreq(band.freqHz)}Hz")
                    RotaryKnob("GAIN", band.gainDb, -18f..18f, 0f, { g ->
                        val next = p.bands.toMutableList().apply { set(selBand, band.copy(gainDb = g)) }
                        onUpdateFx { it.copy(peq2 = p.copy(bands = next)) }
                    }, bandCol, bipolar = true, valueText = String.format("%+.1fdB", band.gainDb))
                    RotaryKnob("Q WIDTH", band.q, 0.35f..8f, 1.4f, { q ->
                        val next = p.bands.toMutableList().apply { set(selBand, band.copy(q = q)) }
                        onUpdateFx { it.copy(peq2 = p.copy(bands = next)) }
                    }, bandCol, valueText = String.format("%.2f", band.q))
                }
            }
        }

        FxType.EQ_4BAND -> {
            val p = fx.eq4Band
            val bands = listOf(
                EqBand(p.lowFreqHz, p.lowGainDb, 0.8f, FilterType.LOW_SHELF),
                EqBand(420f, p.lowMidGainDb, 1.2f, FilterType.PEAK),
                EqBand(p.midFreqHz, p.highMidGainDb, 1.3f, FilterType.PEAK),
                EqBand(p.highFreqHz, p.highGainDb, 0.8f, FilterType.HIGH_SHELF)
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                EqCurveDisplay(bands = bands, accentColor = fxType.accentColor, modifier = Modifier.fillMaxWidth().height(130.dp))
                KnobGrid {
                    RotaryKnob("LOW", p.lowGainDb, -15f..15f, 0f, { v -> onUpdateFx { it.copy(eq4Band = p.copy(lowGainDb = v)) } }, fxType.accentColor, bipolar = true, valueText = String.format("%+.1fdB", p.lowGainDb))
                    RotaryKnob("L-MID", p.lowMidGainDb, -15f..15f, 0f, { v -> onUpdateFx { it.copy(eq4Band = p.copy(lowMidGainDb = v)) } }, fxType.accentColor, bipolar = true, valueText = String.format("%+.1fdB", p.lowMidGainDb))
                    RotaryKnob("H-MID", p.highMidGainDb, -15f..15f, 0f, { v -> onUpdateFx { it.copy(eq4Band = p.copy(highMidGainDb = v)) } }, fxType.accentColor, bipolar = true, valueText = String.format("%+.1fdB", p.highMidGainDb))
                    RotaryKnob("HIGH", p.highGainDb, -15f..15f, 0f, { v -> onUpdateFx { it.copy(eq4Band = p.copy(highGainDb = v)) } }, fxType.accentColor, bipolar = true, valueText = String.format("%+.1fdB", p.highGainDb))
                }
            }
        }

        FxType.TUNE_EQ -> {
            val p = fx.tuneEq
            val bands = listOf(
                EqBand(220f, p.warmthDb, 0.8f, FilterType.LOW_SHELF),
                EqBand(2800f, p.presenceDb, 1.4f, FilterType.PEAK),
                EqBand(9500f, p.airDb, 0.8f, FilterType.HIGH_SHELF)
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                EqCurveDisplay(bands = bands, accentColor = fxType.accentColor, modifier = Modifier.fillMaxWidth().height(120.dp))
                KnobGrid {
                    RotaryKnob("LOW CUT", p.lowCutHz, 40f..300f, 90f, { v -> onUpdateFx { it.copy(tuneEq = p.copy(lowCutHz = v)) } }, fxType.accentColor, valueText = "${vInt(p.lowCutHz)}Hz")
                    RotaryKnob("WARMTH", p.warmthDb, -12f..12f, 1.5f, { v -> onUpdateFx { it.copy(tuneEq = p.copy(warmthDb = v)) } }, fxType.accentColor, bipolar = true, valueText = String.format("%+.1fdB", p.warmthDb))
                    RotaryKnob("PRESENCE", p.presenceDb, -12f..12f, 2.5f, { v -> onUpdateFx { it.copy(tuneEq = p.copy(presenceDb = v)) } }, fxType.accentColor, bipolar = true, valueText = String.format("%+.1fdB", p.presenceDb))
                    RotaryKnob("AIR", p.airDb, -12f..12f, 2f, { v -> onUpdateFx { it.copy(tuneEq = p.copy(airDb = v)) } }, fxType.accentColor, bipolar = true, valueText = String.format("%+.1fdB", p.airDb))
                }
            }
        }

        FxType.DYNAMIC_EQ -> {
            val p = fx.dynamicEq
            val bands = listOf(
                EqBand(160f, p.lowGainDb, 0.8f, FilterType.LOW_SHELF),
                EqBand(p.midFreqHz, p.midRangeDb * 0.5f, 1.8f, FilterType.PEAK),
                EqBand(8500f, p.highGainDb, 0.8f, FilterType.HIGH_SHELF)
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                EqCurveDisplay(bands = bands, accentColor = fxType.accentColor, modifier = Modifier.fillMaxWidth().height(120.dp))
                KnobGrid {
                    RotaryKnob("LOW", p.lowGainDb, -12f..12f, 0f, { v -> onUpdateFx { it.copy(dynamicEq = p.copy(lowGainDb = v)) } }, fxType.accentColor, bipolar = true, valueText = String.format("%+.1f", p.lowGainDb))
                    RotaryKnob("MID FREQ", p.midFreqHz, 300f..8000f, 2400f, { v -> onUpdateFx { it.copy(dynamicEq = p.copy(midFreqHz = v)) } }, fxType.accentColor, valueText = "${DspMath.formatFreq(p.midFreqHz)}")
                    RotaryKnob("THRESH", p.midThreshDb, -40f..0f, -18f, { v -> onUpdateFx { it.copy(dynamicEq = p.copy(midThreshDb = v)) } }, AccentAmber, valueText = "${vInt(p.midThreshDb)}dB")
                    RotaryKnob("RANGE", p.midRangeDb, -15f..0f, -6f, { v -> onUpdateFx { it.copy(dynamicEq = p.copy(midRangeDb = v)) } }, AccentAmber, valueText = "${vInt(p.midRangeDb)}dB")
                    RotaryKnob("HIGH", p.highGainDb, -12f..12f, 1.5f, { v -> onUpdateFx { it.copy(dynamicEq = p.copy(highGainDb = v)) } }, fxType.accentColor, bipolar = true, valueText = String.format("%+.1f", p.highGainDb))
                }
            }
        }

        FxType.COMPRESSOR -> {
            val p = fx.compressor
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CompressorCurveGraph(
                    thresholdDb = p.thresholdDb,
                    ratio = p.ratio,
                    kneeDb = p.kneeDb,
                    makeupDb = p.makeupDb,
                    liveGrDb = meters.trackGrDb[trackId] ?: 0f,
                    accentColor = fxType.accentColor,
                    modifier = Modifier.fillMaxWidth().height(155.dp)
                )
                KnobGrid {
                    RotaryKnob("THRESH", p.thresholdDb, -48f..0f, -18f, { v -> onUpdateFx { it.copy(compressor = p.copy(thresholdDb = v)) } }, fxType.accentColor, valueText = "${vInt(p.thresholdDb)}dB")
                    RotaryKnob("RATIO", p.ratio, 1f..20f, 4f, { v -> onUpdateFx { it.copy(compressor = p.copy(ratio = v)) } }, fxType.accentColor, valueText = "${String.format("%.1f", p.ratio)}:1")
                    RotaryKnob("ATTACK", p.attackMs, 1f..100f, 12f, { v -> onUpdateFx { it.copy(compressor = p.copy(attackMs = v)) } }, AccentCyan, valueText = "${vInt(p.attackMs)}ms")
                    RotaryKnob("RELEASE", p.releaseMs, 15f..500f, 120f, { v -> onUpdateFx { it.copy(compressor = p.copy(releaseMs = v)) } }, AccentCyan, valueText = "${vInt(p.releaseMs)}ms")
                    RotaryKnob("KNEE", p.kneeDb, 0f..18f, 6f, { v -> onUpdateFx { it.copy(compressor = p.copy(kneeDb = v)) } }, AccentAmber, valueText = "${vInt(p.kneeDb)}dB")
                    RotaryKnob("MAKEUP", p.makeupDb, 0f..18f, 2f, { v -> onUpdateFx { it.copy(compressor = p.copy(makeupDb = v)) } }, AccentGreen, valueText = "+${String.format("%.1f", p.makeupDb)}")
                }
            }
        }

        FxType.MULTIBAND_COMP -> {
            val p = fx.multibandComp
            val (grL, grM, grH) = meters.trackMbGr[trackId] ?: Triple(0f, 0f, 0f)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MbBandCard("LOW <320Hz", grL, p.lowThreshDb, p.lowRatio, p.lowGainDb, AccentRed,
                        { onUpdateFx { c -> c.copy(multibandComp = p.copy(lowThreshDb = it)) } },
                        { onUpdateFx { c -> c.copy(multibandComp = p.copy(lowGainDb = it)) } },
                        Modifier.weight(1f)
                    )
                    MbBandCard("MID 320-3.2k", grM, p.midThreshDb, p.midRatio, p.midGainDb, AccentAmber,
                        { onUpdateFx { c -> c.copy(multibandComp = p.copy(midThreshDb = it)) } },
                        { onUpdateFx { c -> c.copy(multibandComp = p.copy(midGainDb = it)) } },
                        Modifier.weight(1f)
                    )
                    MbBandCard("HIGH >3.2k", grH, p.highThreshDb, p.highRatio, p.highGainDb, AccentCyan,
                        { onUpdateFx { c -> c.copy(multibandComp = p.copy(highThreshDb = it)) } },
                        { onUpdateFx { c -> c.copy(multibandComp = p.copy(highGainDb = it)) } },
                        Modifier.weight(1f)
                    )
                }
            }
        }

        FxType.VOCAL_HARMONIZER -> {
            val p = fx.harmonizer
            KnobGrid {
                RotaryKnob("VOICE 1", p.interval1, -12f..12f, 4f, { v -> onUpdateFx { it.copy(harmonizer = p.copy(interval1 = v)) } }, fxType.accentColor, bipolar = true, valueText = "${vInt(p.interval1)}st")
                RotaryKnob("VOICE 2", p.interval2, -12f..12f, 7f, { v -> onUpdateFx { it.copy(harmonizer = p.copy(interval2 = v)) } }, fxType.accentColor, bipolar = true, valueText = "${vInt(p.interval2)}st")
                RotaryKnob("SPREAD", p.spread, 0f..1f, 0.65f, { v -> onUpdateFx { it.copy(harmonizer = p.copy(spread = v)) } }, AccentCyan, valueText = "${(p.spread * 100).toInt()}%")
                RotaryKnob("MIX", p.mix, 0f..1f, 0.35f, { v -> onUpdateFx { it.copy(harmonizer = p.copy(mix = v)) } }, AccentGreen, valueText = "${(p.mix * 100).toInt()}%")
            }
        }

        FxType.VOCAL_ENHANCER -> {
            val p = fx.vocalEnhancer
            KnobGrid {
                RotaryKnob("BODY", p.body, 0f..1f, 0.4f, { v -> onUpdateFx { it.copy(vocalEnhancer = p.copy(body = v)) } }, fxType.accentColor, valueText = "${(p.body * 100).toInt()}%")
                RotaryKnob("CLARITY", p.clarity, 0f..1f, 0.55f, { v -> onUpdateFx { it.copy(vocalEnhancer = p.copy(clarity = v)) } }, fxType.accentColor, valueText = "${(p.clarity * 100).toInt()}%")
                RotaryKnob("AIR", p.air, 0f..1f, 0.5f, { v -> onUpdateFx { it.copy(vocalEnhancer = p.copy(air = v)) } }, AccentCyan, valueText = "${(p.air * 100).toInt()}%")
                RotaryKnob("MIX", p.mix, 0f..1f, 0.75f, { v -> onUpdateFx { it.copy(vocalEnhancer = p.copy(mix = v)) } }, AccentGreen, valueText = "${(p.mix * 100).toInt()}%")
            }
        }

        FxType.DE_ESSER -> {
            val p = fx.deEsser
            KnobGrid {
                RotaryKnob("FREQ", p.freqHz, 3500f..11000f, 6500f, { v -> onUpdateFx { it.copy(deEsser = p.copy(freqHz = v)) } }, fxType.accentColor, valueText = "${DspMath.formatFreq(p.freqHz)}")
                RotaryKnob("THRESH", p.thresholdDb, -42f..0f, -22f, { v -> onUpdateFx { it.copy(deEsser = p.copy(thresholdDb = v)) } }, fxType.accentColor, valueText = "${vInt(p.thresholdDb)}dB")
                RotaryKnob("REDUCE", p.reduction, 0f..1f, 0.55f, { v -> onUpdateFx { it.copy(deEsser = p.copy(reduction = v)) } }, AccentRed, valueText = "${(p.reduction * 100).toInt()}%")
            }
        }

        FxType.VOCAL_LEVELER -> {
            val p = fx.vocalLeveler
            KnobGrid {
                RotaryKnob("TARGET", p.targetDb, -30f..-4f, -14f, { v -> onUpdateFx { it.copy(vocalLeveler = p.copy(targetDb = v)) } }, fxType.accentColor, valueText = "${vInt(p.targetDb)}dB")
                RotaryKnob("SPEED", p.speed, 0f..1f, 0.45f, { v -> onUpdateFx { it.copy(vocalLeveler = p.copy(speed = v)) } }, fxType.accentColor, valueText = "${(p.speed * 100).toInt()}%")
                RotaryKnob("RANGE", p.rangeDb, 3f..24f, 12f, { v -> onUpdateFx { it.copy(vocalLeveler = p.copy(rangeDb = v)) } }, AccentAmber, valueText = "±${vInt(p.rangeDb)}dB")
            }
        }

        FxType.ONE_KNOB_PUNCHY -> {
            val p = fx.oneKnobPunchy
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                RotaryKnob(
                    label = "PUNCH",
                    value = p.punch,
                    valueRange = 0f..1f,
                    defaultValue = 0.45f,
                    onValueChange = { v -> onUpdateFx { it.copy(oneKnobPunchy = p.copy(punch = v)) } },
                    accentColor = fxType.accentColor,
                    knobSize = 110.dp,
                    valueText = "${(p.punch * 100).toInt()}%"
                )
                Spacer(Modifier.height(6.dp))
                Text("Parallel transient weight & harmonic smack", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        FxType.LIMITER -> {
            val p = fx.limiter
            KnobGrid {
                RotaryKnob("THRESH", p.thresholdDb, -18f..0f, -3f, { v -> onUpdateFx { it.copy(limiter = p.copy(thresholdDb = v)) } }, fxType.accentColor, valueText = String.format("%.1fdB", p.thresholdDb))
                RotaryKnob("CEILING", p.ceilingDb, -6f..0f, -0.5f, { v -> onUpdateFx { it.copy(limiter = p.copy(ceilingDb = v)) } }, AccentRed, valueText = String.format("%.1fdB", p.ceilingDb))
                RotaryKnob("RELEASE", p.releaseMs, 10f..400f, 80f, { v -> onUpdateFx { it.copy(limiter = p.copy(releaseMs = v)) } }, AccentAmber, valueText = "${vInt(p.releaseMs)}ms")
            }
        }

        FxType.DENOISER -> {
            val p = fx.denoiser
            KnobGrid {
                RotaryKnob("THRESH", p.thresholdDb, -70f..-18f, -46f, { v -> onUpdateFx { it.copy(denoiser = p.copy(thresholdDb = v)) } }, fxType.accentColor, valueText = "${vInt(p.thresholdDb)}dB")
                RotaryKnob("REDUCE", p.reduction, 0f..1f, 0.65f, { v -> onUpdateFx { it.copy(denoiser = p.copy(reduction = v)) } }, fxType.accentColor, valueText = "${(p.reduction * 100).toInt()}%")
                RotaryKnob("SMOOTH", p.smooth, 0f..1f, 0.5f, { v -> onUpdateFx { it.copy(denoiser = p.copy(smooth = v)) } }, AccentCyan, valueText = "${(p.smooth * 100).toInt()}%")
            }
        }

        FxType.DE_REVERB -> {
            val p = fx.deReverb
            KnobGrid {
                RotaryKnob("AMOUNT", p.amount, 0f..1f, 0.5f, { v -> onUpdateFx { it.copy(deReverb = p.copy(amount = v)) } }, fxType.accentColor, valueText = "${(p.amount * 100).toInt()}%")
                RotaryKnob("SENSE", p.sensitivity, 0f..1f, 0.55f, { v -> onUpdateFx { it.copy(deReverb = p.copy(sensitivity = v)) } }, fxType.accentColor, valueText = "${(p.sensitivity * 100).toInt()}%")
                RotaryKnob("TAIL CUT", p.tailClamp, 0f..1f, 0.6f, { v -> onUpdateFx { it.copy(deReverb = p.copy(tailClamp = v)) } }, AccentAmber, valueText = "${(p.tailClamp * 100).toInt()}%")
            }
        }

        FxType.CHORUS -> {
            val p = fx.chorus
            KnobGrid {
                RotaryKnob("RATE", p.rateHz, 0.1f..4f, 0.85f, { v -> onUpdateFx { it.copy(chorus = p.copy(rateHz = v)) } }, fxType.accentColor, valueText = String.format("%.2fHz", p.rateHz))
                RotaryKnob("DEPTH", p.depth, 0f..1f, 0.45f, { v -> onUpdateFx { it.copy(chorus = p.copy(depth = v)) } }, fxType.accentColor, valueText = "${(p.depth * 100).toInt()}%")
                RotaryKnob("MIX", p.mix, 0f..1f, 0.35f, { v -> onUpdateFx { it.copy(chorus = p.copy(mix = v)) } }, AccentGreen, valueText = "${(p.mix * 100).toInt()}%")
            }
        }

        FxType.CHORUS_ENSEMBLE -> {
            val p = fx.chorusEnsemble
            KnobGrid {
                RotaryKnob("RATE", p.rateHz, 0.1f..3f, 0.55f, { v -> onUpdateFx { it.copy(chorusEnsemble = p.copy(rateHz = v)) } }, fxType.accentColor, valueText = String.format("%.2fHz", p.rateHz))
                RotaryKnob("DEPTH", p.depth, 0f..1f, 0.6f, { v -> onUpdateFx { it.copy(chorusEnsemble = p.copy(depth = v)) } }, fxType.accentColor, valueText = "${(p.depth * 100).toInt()}%")
                RotaryKnob("WIDTH", p.width, 0f..1f, 0.8f, { v -> onUpdateFx { it.copy(chorusEnsemble = p.copy(width = v)) } }, AccentCyan, valueText = "${(p.width * 100).toInt()}%")
                RotaryKnob("MIX", p.mix, 0f..1f, 0.4f, { v -> onUpdateFx { it.copy(chorusEnsemble = p.copy(mix = v)) } }, AccentGreen, valueText = "${(p.mix * 100).toInt()}%")
            }
        }

        FxType.FLANGER -> {
            val p = fx.flanger
            KnobGrid {
                RotaryKnob("RATE", p.rateHz, 0.05f..3f, 0.35f, { v -> onUpdateFx { it.copy(flanger = p.copy(rateHz = v)) } }, fxType.accentColor, valueText = String.format("%.2fHz", p.rateHz))
                RotaryKnob("DEPTH", p.depth, 0f..1f, 0.6f, { v -> onUpdateFx { it.copy(flanger = p.copy(depth = v)) } }, fxType.accentColor, valueText = "${(p.depth * 100).toInt()}%")
                RotaryKnob("FEEDBACK", p.feedback, 0f..0.9f, 0.5f, { v -> onUpdateFx { it.copy(flanger = p.copy(feedback = v)) } }, AccentAmber, valueText = "${(p.feedback * 100).toInt()}%")
                RotaryKnob("MIX", p.mix, 0f..1f, 0.35f, { v -> onUpdateFx { it.copy(flanger = p.copy(mix = v)) } }, AccentGreen, valueText = "${(p.mix * 100).toInt()}%")
            }
        }

        FxType.PHASER -> {
            val p = fx.phaser
            KnobGrid {
                RotaryKnob("RATE", p.rateHz, 0.05f..3f, 0.4f, { v -> onUpdateFx { it.copy(phaser = p.copy(rateHz = v)) } }, fxType.accentColor, valueText = String.format("%.2fHz", p.rateHz))
                RotaryKnob("DEPTH", p.depth, 0f..1f, 0.65f, { v -> onUpdateFx { it.copy(phaser = p.copy(depth = v)) } }, fxType.accentColor, valueText = "${(p.depth * 100).toInt()}%")
                RotaryKnob("FEEDBACK", p.feedback, 0f..0.9f, 0.45f, { v -> onUpdateFx { it.copy(phaser = p.copy(feedback = v)) } }, AccentAmber, valueText = "${(p.feedback * 100).toInt()}%")
                RotaryKnob("MIX", p.mix, 0f..1f, 0.4f, { v -> onUpdateFx { it.copy(phaser = p.copy(mix = v)) } }, AccentGreen, valueText = "${(p.mix * 100).toInt()}%")
            }
        }

        FxType.STEREO_REVERB -> {
            StereoReverbEditor(
                params = fx.stereoReverb,
                showMix = true,
                accentColor = fxType.accentColor,
                onChange = { next -> onUpdateFx { it.copy(stereoReverb = next) } }
            )
        }

        FxType.SATURATOR -> {
            val p = fx.saturator
            KnobGrid {
                RotaryKnob("DRIVE", p.drive, 0f..1f, 0.4f, { v -> onUpdateFx { it.copy(saturator = p.copy(drive = v)) } }, fxType.accentColor, valueText = "${(p.drive * 100).toInt()}%")
                RotaryKnob("TONE", p.tone, 0f..1f, 0.55f, { v -> onUpdateFx { it.copy(saturator = p.copy(tone = v)) } }, AccentAmber, valueText = "${(p.tone * 100).toInt()}%")
                RotaryKnob("MIX", p.mix, 0f..1f, 0.45f, { v -> onUpdateFx { it.copy(saturator = p.copy(mix = v)) } }, AccentGreen, valueText = "${(p.mix * 100).toInt()}%")
            }
        }

        FxType.TELEPHONE -> {
            val p = fx.telephone
            KnobGrid {
                RotaryKnob("LO CUT", p.lowCutHz, 200f..1200f, 450f, { v -> onUpdateFx { it.copy(telephone = p.copy(lowCutHz = v)) } }, fxType.accentColor, valueText = "${vInt(p.lowCutHz)}Hz")
                RotaryKnob("HI CUT", p.highCutHz, 1600f..5000f, 3100f, { v -> onUpdateFx { it.copy(telephone = p.copy(highCutHz = v)) } }, fxType.accentColor, valueText = "${DspMath.formatFreq(p.highCutHz)}")
                RotaryKnob("GRIT", p.grit, 0f..1f, 0.35f, { v -> onUpdateFx { it.copy(telephone = p.copy(grit = v)) } }, AccentRed, valueText = "${(p.grit * 100).toInt()}%")
                RotaryKnob("MIX", p.mix, 0f..1f, 1f, { v -> onUpdateFx { it.copy(telephone = p.copy(mix = v)) } }, AccentGreen, valueText = "${(p.mix * 100).toInt()}%")
            }
        }

        FxType.UNDERWATER -> {
            val p = fx.underwater
            KnobGrid {
                RotaryKnob("CUTOFF", p.cutoffHz, 180f..1800f, 520f, { v -> onUpdateFx { it.copy(underwater = p.copy(cutoffHz = v)) } }, fxType.accentColor, valueText = "${vInt(p.cutoffHz)}Hz")
                RotaryKnob("RESO", p.resonance, 0f..1f, 0.45f, { v -> onUpdateFx { it.copy(underwater = p.copy(resonance = v)) } }, AccentCyan, valueText = "${(p.resonance * 100).toInt()}%")
                RotaryKnob("WOBBLE", p.wobble, 0f..1f, 0.3f, { v -> onUpdateFx { it.copy(underwater = p.copy(wobble = v)) } }, AccentViolet, valueText = "${(p.wobble * 100).toInt()}%")
                RotaryKnob("MIX", p.mix, 0f..1f, 1f, { v -> onUpdateFx { it.copy(underwater = p.copy(mix = v)) } }, AccentGreen, valueText = "${(p.mix * 100).toInt()}%")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StereoReverbEditor(
    params: StereoReverbParams,
    showMix: Boolean,
    accentColor: Color,
    onChange: (StereoReverbParams) -> Unit
) {
    KnobGrid {
        RotaryKnob("SIZE", params.roomSize, 0f..1f, 0.58f, { onChange(params.copy(roomSize = it)) }, accentColor, valueText = "${(params.roomSize * 100).toInt()}%")
        RotaryKnob("DAMP", params.damping, 0f..0.92f, 0.45f, { onChange(params.copy(damping = it)) }, AccentCyan, valueText = "${(params.damping * 100).toInt()}%")
        RotaryKnob("PRE-DLY", params.preDelayMs, 0f..120f, 24f, { onChange(params.copy(preDelayMs = it)) }, AccentAmber, valueText = "${vInt(params.preDelayMs)}ms")
        RotaryKnob("WIDTH", params.width, 0f..1f, 0.85f, { onChange(params.copy(width = it)) }, AccentViolet, valueText = "${(params.width * 100).toInt()}%")
        if (showMix) {
            RotaryKnob("MIX", params.mix, 0f..1f, 0.28f, { onChange(params.copy(mix = it)) }, AccentGreen, valueText = "${(params.mix * 100).toInt()}%")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PingPongDelayEditor(
    params: PingPongDelayParams,
    accentColor: Color,
    onChange: (PingPongDelayParams) -> Unit
) {
    KnobGrid {
        RotaryKnob("TIME", params.timeMs, 60f..1200f, 375f, { onChange(params.copy(timeMs = it)) }, accentColor, valueText = "${vInt(params.timeMs)}ms")
        RotaryKnob("FEEDBK", params.feedback, 0f..0.85f, 0.42f, { onChange(params.copy(feedback = it)) }, AccentRed, valueText = "${(params.feedback * 100).toInt()}%")
        RotaryKnob("TONE", params.tone, 0f..1f, 0.6f, { onChange(params.copy(tone = it)) }, AccentCyan, valueText = "${(params.tone * 100).toInt()}%")
    }
}

@Composable
private fun MbBandCard(
    title: String,
    grDb: Float,
    threshDb: Float,
    ratio: Float,
    gainDb: Float,
    accent: Color,
    onThresh: (Float) -> Unit,
    onGain: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(LcdScreenBg)
            .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
        Text("Ratio ${String.format("%.1f", ratio)}:1", style = MaterialTheme.typography.labelSmall, color = TextMuted)
        HorizontalLedBar(
            level = (abs(grDb) / 15f).coerceIn(0f, 1f),
            segments = 10,
            invertedColor = accent,
            modifier = Modifier.fillMaxWidth().height(8.dp)
        )
        Text("GR ${String.format("%.1f", grDb)} dB", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        RotaryKnob("THRESH", threshDb, -42f..0f, -18f, onThresh, accent, knobSize = 40.dp, valueText = "${vInt(threshDb)}dB")
        RotaryKnob("GAIN", gainDb, -9f..9f, 0f, onGain, AccentGreen, knobSize = 40.dp, bipolar = true, valueText = String.format("%+.1f", gainDb))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KnobGrid(content: @Composable FlowRowScope.() -> Unit) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(ConsoleBase.copy(alpha = 0.7f))
            .border(1.dp, GridLineMajor, RoundedCornerShape(8.dp))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
private fun ScaleChip(label: String, active: Boolean, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) color else ModuleRaised)
            .border(1.dp, if (active) color else BevelBorder, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = if (active) ChassisDeep else TextSecondary,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun vInt(f: Float): Int = f.toInt()
