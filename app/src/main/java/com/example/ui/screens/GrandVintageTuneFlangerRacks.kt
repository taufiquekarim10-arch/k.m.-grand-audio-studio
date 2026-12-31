package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.components.PedalZoomKnobDialog
import com.example.ui.theme.JetBrainsMonoFont
import kotlin.math.log2
import kotlin.math.roundToInt

// ============================================================================
// Final Core Rack Brushed Analog Faceplates:
// - Sapphire Auto-Tune (LED tuning meter + AUTO KEY + CLIP EDITOR)
// - Amber/Gold Flanger (jet sweep + VU meter + louvered vent)
// ============================================================================

@Composable
fun VintageSapphireTuneRack(
    params: GrandTuneParams,
    trackName: String,
    peakLevel: Float,
    detectedNote: Int = -1,
    detectedHz: Float = 0f,
    onUpdate: (GrandTuneParams) -> Unit,
    onAutoDetectKey: () -> Unit,
    onOpenPitchEditor: () -> Unit
) {
    var zoomSpec by remember { mutableStateOf<VintageKnobSpec?>(null) }
    val accent = Color(0xFF4DA3FF)
    val keyLabel = NOTE_NAMES.getOrElse(params.rootNote) { "C" }
    val scaleLabel = params.scale.label

    val retuneSpec = VintageKnobSpec("RETUNE", "${params.retuneTimeMs.roundToInt()} ms", (params.retuneTimeMs / 250f).coerceIn(0f, 1f), 0.1f) {
        onUpdate(params.copy(retuneTimeMs = (it * 250f).coerceIn(0f, 250f)))
    }
    val humanSpec = VintageKnobSpec("HUMAN", "${(params.humanize * 100).roundToInt()}%", params.humanize.coerceIn(0f, 1f), 0.25f) {
        onUpdate(params.copy(humanize = it))
    }
    val flexSpec = VintageKnobSpec("FLEX", "${(params.retuneAmount * 100).roundToInt()}%", params.retuneAmount.coerceIn(0f, 1f), 0.9f) {
        onUpdate(params.copy(retuneAmount = it))
    }
    val formSpec = VintageKnobSpec("FORMANT", "${(params.formantCorr * 100).roundToInt()}%", params.formantCorr.coerceIn(0f, 1f), 1f) {
        onUpdate(params.copy(formantCorr = it))
    }

    val activeIntervals = if (params.enabledNotes.isNotEmpty()) params.enabledNotes else params.scale.intervals
    val pitchValid = detectedHz > 55f
    val targetRatioAndNote = remember(detectedHz, params.rootNote, activeIntervals) {
        if (pitchValid) DspMath.nearestScaleRatio(detectedHz, params.rootNote, activeIntervals) else (1f to -1)
    }
    val centsOff = remember(targetRatioAndNote.first, pitchValid) {
        if (pitchValid && targetRatioAndNote.first > 0f) (-1200.0 * log2(targetRatioAndNote.first.toDouble())).toFloat().coerceIn(-50f, 50f) else 0f
    }
    val liveNoteLabel = if (pitchValid) {
        val midi = (69.0 + 12.0 * log2(detectedHz / 440.0)).roundToInt()
        val noteName = NOTE_NAMES[((midi % 12) + 12) % 12]
        val octave = midi / 12 - 1
        val centsInt = centsOff.roundToInt()
        val centsStr = if (centsInt > 0) "+${centsInt}¢" else "${centsInt}¢"
        "$noteName$octave • $centsStr"
    } else "$keyLabel $scaleLabel"

    Column(Modifier.fillMaxSize()) {
        VintageTopHeaderBar(
            title = "Grand Auto-Tune",
            trackName = trackName,
            accentColor = accent,
            enabled = params.enabled,
            presets = listOf(
                PedalPresetEntry("Natural Vocal") { onUpdate(params.copy(retuneTimeMs = 55f, retuneAmount = 0.78f, humanize = 0.42f, formantCorr = 0.95f, mix = 0.88f)) },
                PedalPresetEntry("Smooth Pop") { onUpdate(params.copy(retuneTimeMs = 24f, retuneAmount = 0.90f, humanize = 0.22f, formantCorr = 1f, mix = 0.95f)) },
                PedalPresetEntry("Tight Trap") { onUpdate(params.copy(retuneTimeMs = 4f, retuneAmount = 1f, humanize = 0.04f, formantCorr = 1f, mix = 1f)) },
                PedalPresetEntry("Hard Robot") { onUpdate(params.copy(retuneTimeMs = 0f, retuneAmount = 1f, humanize = 0f, formantCorr = 1f, mix = 1f)) }
            ),
            onToggleEnabled = { onUpdate(params.copy(enabled = !params.enabled)) }
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            BrushedMetalBackground(topColor = Color(0xFF2162B5), midColor = Color(0xFF133E7A), bottomColor = Color(0xFF081F40))
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Left Control Cluster: Key/Scale/Auto Key/Clip Editor + LED Tuning Bar
                Column(
                    modifier = Modifier.width(178.dp).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // LED In-Tune Meter Panel
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF0B1424))
                            .border(1.dp, Color(0xFF3A67A8), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(liveNoteLabel, fontFamily = JetBrainsMonoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF9AD0FF))
                        val activeLed = when {
                            !pitchValid || peakLevel < 0.015f -> 4
                            else -> (4 + (centsOff / 12.5f).roundToInt()).coerceIn(0, 8)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                            repeat(9) { idx ->
                                val isCenter = idx == 4
                                val lit = params.enabled && pitchValid && peakLevel > 0.015f && idx == activeLed
                                val col = when {
                                    isCenter && lit -> Color(0xFF22E58B)
                                    lit -> Color(0xFFFFB240)
                                    isCenter -> Color(0xFF184D38)
                                    else -> Color(0xFF203049)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(if (isCenter) 14.dp else 11.dp)
                                        .clip(CircleShape)
                                        .background(if (lit) col.copy(alpha = 0.28f) else Color.Transparent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (isCenter) 10.dp else 7.dp)
                                            .clip(CircleShape)
                                            .background(col)
                                    )
                                }
                            }
                        }
                    }

                    // Key & Scale Gold Push Buttons
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VintageGoldPushButton(keyLabel, "KEY", true, wide = true) {
                            onUpdate(params.copy(rootNote = (params.rootNote + 1) % NOTE_NAMES.size))
                        }
                        VintageGoldPushButton(scaleLabel.take(3).uppercase(), "SCALE", false, wide = true) {
                            val scales = MusicalScale.entries
                            val nextScale = scales[(scales.indexOf(params.scale) + 1) % scales.size]
                            onUpdate(params.copy(scale = nextScale, enabledNotes = nextScale.intervals))
                        }
                    }

                    // Restored AUTO KEY + CLIP EDITOR action pills
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .height(22.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (params.autoDetect) Color(0xFF0E4D8A) else Color(0xFF172740))
                                .border(0.9.dp, Color(0xFF72B7FF), RoundedCornerShape(4.dp))
                                .clickable {
                                    onAutoDetectKey()
                                }
                                .padding(horizontal = 8.dp)
                                .testTag("tune_auto_key_pill"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("AUTO KEY", fontFamily = JetBrainsMonoFont, fontSize = 6.8.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Box(
                            modifier = Modifier
                                .height(22.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFFFB240))
                                .border(0.9.dp, Color(0xFFFFE1A6), RoundedCornerShape(4.dp))
                                .clickable(onClick = onOpenPitchEditor)
                                .padding(horizontal = 8.dp)
                                .testTag("tune_clip_editor_pill"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("CLIP EDITOR", fontFamily = JetBrainsMonoFont, fontSize = 6.8.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF1B1408))
                        }
                    }
                }

                VintageRedRockerSwitch("POWER", params.enabled, "tune_power_switch") {
                    onUpdate(params.copy(enabled = !params.enabled))
                }

                // Chunky center RETUNE chicken-head dial
                VintageBlackDial(retuneSpec, 92.dp, ridgeBar = true) { zoomSpec = retuneSpec }

                // Right fluted silver/sapphire rotary knobs
                Column(verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxHeight()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        VintageFlutedKnob(humanSpec, 58.dp, Color(0xFF1E65C4), Color(0xFFD6ECFF)) { zoomSpec = humanSpec }
                        VintageFlutedKnob(flexSpec, 58.dp, Color(0xFF1E65C4), Color(0xFFD6ECFF)) { zoomSpec = flexSpec }
                    }
                    VintageFlutedKnob(formSpec, 56.dp, Color(0xFF174A94), Color(0xFFD6ECFF)) { zoomSpec = formSpec }
                }
            }
        }
        VintageBottomBar(params.enabled, accent, peakLevel, params.mix, true, { onUpdate(params.copy(mix = it)) }) {
            onUpdate(params.copy(enabled = !params.enabled))
        }
    }

    zoomSpec?.let { spec ->
        PedalZoomKnobDialog(
            label = spec.label,
            valueText = spec.valueText,
            norm = spec.norm,
            defaultNorm = spec.defaultNorm,
            accentColor = accent,
            onNormChange = { n ->
                spec.onNormChange(n)
                zoomSpec = spec.copy(norm = n)
            },
            onDismiss = { zoomSpec = null }
        )
    }
}

@Composable
fun VintageAmberFlangerRack(
    params: FlangerParams,
    trackName: String,
    peakLevel: Float,
    onUpdate: (FlangerParams) -> Unit
) {
    var zoomSpec by remember { mutableStateOf<VintageKnobSpec?>(null) }
    val accent = Color(0xFFFFC145)

    val rateSpec = VintageKnobSpec("RATE", String.format("%.2f Hz", params.rateHz), ((params.rateHz - 0.05f) / 4.95f).coerceIn(0f, 1f), 0.12f) {
        onUpdate(params.copy(rateHz = (0.05f + it * 4.95f).coerceIn(0.05f, 5f)))
    }
    val depthSpec = VintageKnobSpec("DEPTH", "${(params.depth * 100).roundToInt()}%", params.depth.coerceIn(0f, 1f), 0.65f) {
        onUpdate(params.copy(depth = it))
    }
    val fbSpec = VintageKnobSpec("FDBK", "${(params.feedback * 100).roundToInt()}%", params.feedback.coerceIn(0f, 0.85f) / 0.85f, 0.58f) {
        onUpdate(params.copy(feedback = (it * 0.85f).coerceIn(0f, 0.85f)))
    }
    val mixSpec = VintageKnobSpec("MIX", "${(params.mix * 100).roundToInt()}%", params.mix.coerceIn(0f, 1f), 0.45f) {
        onUpdate(params.copy(mix = it))
    }

    Column(Modifier.fillMaxSize()) {
        VintageTopHeaderBar(
            title = "Flanger",
            trackName = trackName,
            accentColor = accent,
            enabled = params.enabled,
            presets = listOf(
                PedalPresetEntry("Jet Sweep") { onUpdate(params.copy(rateHz = 0.25f, depth = 0.88f, feedback = 0.72f, mix = 0.55f)) },
                PedalPresetEntry("Stereo Shimmer") { onUpdate(params.copy(rateHz = 0.72f, depth = 0.58f, feedback = 0.35f, mix = 0.38f)) },
                PedalPresetEntry("Metallic Edge") { onUpdate(params.copy(rateHz = 1.6f, depth = 0.78f, feedback = 0.78f, mix = 0.50f)) }
            ),
            onToggleEnabled = { onUpdate(params.copy(enabled = !params.enabled)) }
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            BrushedMetalBackground(topColor = Color(0xFFD0901A), midColor = Color(0xFF96620C), bottomColor = Color(0xFF472C04))
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(108.dp).fillMaxHeight()) {
                    VintageAnalogVuMeter(level = (peakLevel * (0.45f + params.mix * 0.7f)).coerceIn(0f, 1f), round = false, modifier = Modifier.width(96.dp).height(52.dp))
                    VintageLouverVent(modifier = Modifier.width(96.dp).height(34.dp))
                }
                VintageRedRockerSwitch("POWER", params.enabled, "flanger_power_switch") {
                    onUpdate(params.copy(enabled = !params.enabled))
                }
                VintageFlutedKnob(rateSpec, 64.dp, Color(0xFFB36D09), Color(0xFFFFEDC2)) { zoomSpec = rateSpec }
                VintageBlackDial(depthSpec, 90.dp, ridgeBar = true) { zoomSpec = depthSpec }
                VintageFlutedKnob(fbSpec, 64.dp, Color(0xFFB36D09), Color(0xFFFFEDC2)) { zoomSpec = fbSpec }
                VintageFlutedKnob(mixSpec, 64.dp, Color(0xFFCF8211), Color(0xFFFFEDC2)) { zoomSpec = mixSpec }
            }
        }
        VintageBottomBar(params.enabled, accent, peakLevel, params.mix, true, { onUpdate(params.copy(mix = it)) }) {
            onUpdate(params.copy(enabled = !params.enabled))
        }
    }

    zoomSpec?.let { spec ->
        PedalZoomKnobDialog(
            label = spec.label,
            valueText = spec.valueText,
            norm = spec.norm,
            defaultNorm = spec.defaultNorm,
            accentColor = accent,
            onNormChange = { n ->
                spec.onNormChange(n)
                zoomSpec = spec.copy(norm = n)
            },
            onDismiss = { zoomSpec = null }
        )
    }
}
