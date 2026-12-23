package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.components.AmberPillSlider
import com.example.ui.components.BrushedHorizontalSlider
import com.example.ui.components.DarkMetalKnob
import com.example.ui.components.RotaryKnob
import com.example.ui.theme.*

@Composable
private fun GrandPanelShell(
    title: String,
    subtitle: String,
    accent: Color,
    headerAction: @Composable (RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF17181E))
            .border(1.2.dp, accent.copy(alpha = 0.72f), RoundedCornerShape(6.dp))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(accent)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("GRAND PRO", color = ChassisDeep, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(title, color = TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                }
                Text(subtitle, color = TextMuted, fontSize = 9.5.sp, maxLines = 1)
            }
            if (headerAction != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = headerAction
                )
            }
        }
        content()
    }
}

@Composable
internal fun GrandTogglePill(
    label: String,
    active: Boolean,
    accent: Color,
    tag: String? = null,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(26.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(if (active) accent else Color(0xFF1F242E))
            .border(1.dp, if (active) accent else Color(0xFF525A6B), RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) ChassisDeep else Color(0xFFE5E7EB),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
internal fun GrandReverbEditor(p: GrandReverbParams, onChange: (GrandReverbParams) -> Unit) {
    val decayMs = (20 + (p.decay * 1180).toInt())
    EarlyReflectionsHardwarePanel(
        modelName = "grand reverb • early reflections",
        lcdText = "$decayMs ms",
        timeValue = p.decay,
        timeRange = 0f..1f,
        mix = p.mix,
        eqLow = (1f - (p.lowCutHz / 1200f)).coerceIn(0f, 1f),
        eqHigh = (p.highCutHz / 16000f).coerceIn(0f, 1f),
        onTimeChange = { onChange(p.copy(decay = it, size = (0.3f + it * 0.7f).coerceIn(0.1f, 1f))) },
        onMixChange = { onChange(p.copy(mix = it)) },
        onEqLowChange = { onChange(p.copy(lowCutHz = (40f + (1f - it) * 1160f).coerceIn(40f, 1200f))) },
        onEqHighChange = { onChange(p.copy(highCutHz = (1200f + it * 14800f).coerceIn(1200f, 16000f))) },
        presetStrip = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                GrandTogglePill("HALL", p.size in 0.84f..0.92f, Color(0xFF7DD3FC)) {
                    onChange(p.copy(size = 0.88f, decay = 0.80f, shimmer = 0.25f, preDelayMs = 42f, width = 1.4f, mix = 0.40f, freeze = false))
                }
                GrandTogglePill("CATHEDRAL", p.size > 0.93f, Color(0xFFFDE047)) {
                    onChange(p.copy(size = 0.98f, decay = 0.92f, shimmer = 0.55f, preDelayMs = 55f, width = 1.65f, mix = 0.50f, freeze = false))
                }
                GrandTogglePill("VOCAL PLATE", p.size in 0.58f..0.68f, Color(0xFF4ADE80)) {
                    onChange(p.copy(size = 0.62f, decay = 0.58f, shimmer = 0.18f, preDelayMs = 22f, ducking = 0.42f, width = 1.25f, mix = 0.34f, freeze = false))
                }
                GrandTogglePill(if (p.freeze) "FREEZE: ON" else "FREEZE", p.freeze, AccentCyan) {
                    onChange(p.copy(freeze = !p.freeze))
                }
            }
        }
    )
}

@Composable
internal fun GrandDelayEditor(p: GrandDelayParams, onChange: (GrandDelayParams) -> Unit) {
    DelayHardwarePanel(
        modelName = "grand delay",
        timeMs = p.timeLMs,
        feedback = p.feedback,
        mix = p.mix,
        onTimeChange = { onChange(p.copy(timeLMs = it, timeRMs = (it * 1.25f).coerceIn(40f, 1600f))) },
        onFeedbackChange = { onChange(p.copy(feedback = it)) },
        onMixChange = { onChange(p.copy(mix = it)) },
        extraRow = {
            GrandTogglePill(if (p.pingPong) "PING-PONG" else "DUAL", p.pingPong, AccentAmber) {
                onChange(p.copy(pingPong = !p.pingPong))
            }
            GrandTogglePill("SLAP", p.timeLMs < 160f, AccentGreen) {
                onChange(p.copy(timeLMs = 110f, timeRMs = 145f, feedback = 0.25f, ducking = 0.45f, mix = 0.28f))
            }
            GrandTogglePill("1/4+1/8D", p.timeLMs in 340f..420f, AccentCyan) {
                onChange(p.copy(timeLMs = 375f, timeRMs = 500f, feedback = 0.56f, pingPong = true, diffusion = 0.42f, mix = 0.40f))
            }
            Spacer(Modifier.weight(1f))
            Text("R: ${p.timeRMs.toInt()}ms  DUCK: ${(p.ducking * 100).toInt()}%", fontSize = 9.sp, color = Color(0xFF9CA3AF))
        }
    )
}

@Composable
internal fun GrandCompressorEditor(p: GrandCompressorParams, liveGrDb: Float, onChange: (GrandCompressorParams) -> Unit) {
    GrandCompressorVuFaceplate(
        liveGrDb = liveGrDb,
        thresholdDb = p.thresholdDb,
        ratio = p.ratio,
        attackMs = p.attackMs,
        releaseMs = p.releaseMs,
        makeupDb = p.makeupDb,
        mix = p.mix,
        onThresholdChange = { onChange(p.copy(thresholdDb = it)) },
        onRatioChange = { onChange(p.copy(ratio = it)) },
        onAttackChange = { onChange(p.copy(attackMs = it)) },
        onReleaseChange = { onChange(p.copy(releaseMs = it)) },
        onMakeupChange = { onChange(p.copy(makeupDb = it)) },
        onMixChange = { onChange(p.copy(mix = it)) }
    )
}

@Composable
internal fun GrandEqEditor(p: GrandEqParams, onChange: (GrandEqParams) -> Unit) {
    GrandConsoleEqFaceplate(
        lowDb = p.lowDb,
        lowMidDb = p.lowMidDb,
        midDb = p.midDb,
        highMidDb = p.highMidDb,
        airDb = p.airDb,
        tiltDb = p.tiltDb,
        onLowChange = { onChange(p.copy(lowDb = it)) },
        onLowMidChange = { onChange(p.copy(lowMidDb = it)) },
        onMidChange = { onChange(p.copy(midDb = it)) },
        onHighMidChange = { onChange(p.copy(highMidDb = it)) },
        onAirChange = { onChange(p.copy(airDb = it)) },
        onTiltChange = { onChange(p.copy(tiltDb = it)) }
    )
}

@Composable
internal fun GrandLimiterEditor(p: GrandLimiterParams, liveGrDb: Float, onChange: (GrandLimiterParams) -> Unit) {
    BrickwallHardwarePanel(
        modelName = "grand brickwall",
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
internal fun GrandSaturatorEditor(p: GrandSaturatorParams, onChange: (GrandSaturatorParams) -> Unit) {
    TapeSaturatorFaceplate(
        modelName = "grand saturator",
        drive = p.drive,
        tone = p.tone,
        mix = p.mix,
        onDriveChange = { onChange(p.copy(drive = it)) },
        onToneChange = { onChange(p.copy(tone = it)) },
        onMixChange = { onChange(p.copy(mix = it)) },
        extraKnob = {
            DarkMetalKnob(
                label = "GLUE",
                value = p.tapeGlue,
                valueRange = 0f..1f,
                valueText = "${(p.tapeGlue * 100).toInt()}%",
                onValueChange = { onChange(p.copy(tapeGlue = it)) },
                bodyColor = Color(0xFF451A03),
                ringColor = Color(0xFFFB923C),
                knobSize = 54.dp
            )
        }
    )
}

@Composable
internal fun GrandChorusEditor(p: GrandChorusParams, onChange: (GrandChorusParams) -> Unit) {
    ChorusHardwarePanel(
        modelName = "grand chorus",
        rateHz = p.rateHz,
        depth = p.depth,
        mix = p.mix,
        onRateChange = { onChange(p.copy(rateHz = it)) },
        onDepthChange = { onChange(p.copy(depth = it)) },
        onMixChange = { onChange(p.copy(mix = it)) },
        extras = {
            BrushedHorizontalSlider(
                label = "Spread",
                value = p.spread,
                valueRange = 0f..1f,
                valueText = "${(p.spread * 100).toInt()} %",
                onValueChange = { onChange(p.copy(spread = it)) }
            )
        }
    )
}

@Composable
internal fun GrandDeEsserEditor(p: GrandDeEsserParams, onChange: (GrandDeEsserParams) -> Unit) {
    DeEsserRackFaceplate(
        modelName = "grand de-esser",
        freqHz = p.freqHz,
        thresholdDb = p.thresholdDb,
        reduction = p.amount,
        onFreqChange = { onChange(p.copy(freqHz = it)) },
        onThresholdChange = { onChange(p.copy(thresholdDb = it)) },
        onReductionChange = { onChange(p.copy(amount = it)) }
    )
}

@Composable
internal fun GrandGateEditor(p: GrandGateParams, onChange: (GrandGateParams) -> Unit) {
    GateRackFaceplate(
        modelName = "grand gate",
        thresholdDb = p.thresholdDb,
        attackMs = p.attackMs,
        releaseMs = p.releaseMs,
        ratioOrRange = p.rangeDb,
        ratioOrRangeLabel = "RANGE",
        ratioOrRangeRange = -60f..0f,
        ratioOrRangeText = "${p.rangeDb.toInt()}dB",
        onThresholdChange = { onChange(p.copy(thresholdDb = it)) },
        onAttackChange = { onChange(p.copy(attackMs = it)) },
        onReleaseChange = { onChange(p.copy(releaseMs = it)) },
        onRatioOrRangeChange = { onChange(p.copy(rangeDb = it)) }
    )
}

@Composable
internal fun GrandDenoiserEditor(p: GrandDenoiserParams, onChange: (GrandDenoiserParams) -> Unit) {
    DenoiserHardwarePanel(
        title = "DEnoiser Pro",
        thresholdDb = p.thresholdDb,
        reduction = p.reduction,
        smooth = p.hissGuard,
        onThresholdChange = { onChange(p.copy(thresholdDb = it)) },
        onReductionChange = { onChange(p.copy(reduction = it)) },
        onSmoothChange = { onChange(p.copy(hissGuard = it)) },
        extraLabel = "Hiss",
        extraValue = p.hissGuard,
        onExtraChange = { onChange(p.copy(hissGuard = it)) }
    )
}

@Composable
internal fun GrandHarmonizerEditor(
    p: GrandHarmonizerParams,
    onChange: (GrandHarmonizerParams) -> Unit,
    onAutoDetectKey: () -> Unit = {}
) {
    HarmonizerRackFaceplate(
        modelName = "grand harmonizer",
        voices = listOf(
            Triple("V1", p.voice1Semi) { onChange(p.copy(voice1Semi = it)) },
            Triple("V2", p.voice2Semi) { onChange(p.copy(voice2Semi = it)) },
            Triple("V3", p.voice3Semi) { onChange(p.copy(voice3Semi = it)) },
            Triple("V4", p.voice4Semi) { onChange(p.copy(voice4Semi = it)) }
        ),
        spread = p.spread,
        mix = p.mix,
        onSpreadChange = { onChange(p.copy(spread = it)) },
        onMixChange = { onChange(p.copy(mix = it)) },
        onAutoDetectKey = onAutoDetectKey
    )
}

@Composable
internal fun VocalTuneLiteEditor(
    p: VocalTuneLiteParams,
    onChange: (VocalTuneLiteParams) -> Unit,
    track: StudioTrack? = null,
    selectedClipId: String? = null,
    playheadSec: Double = 0.0,
    meters: MeterSnapshot? = null,
    onSeek: ((Double) -> Unit)? = null,
    onOpenTunePro: ((Boolean) -> Unit)? = null,
    onAutoDetectKey: () -> Unit = {}
) {
    val activeClip = remember(track?.id, track?.clips, selectedClipId, playheadSec) {
        if (track != null) resolveActiveClip(track, selectedClipId, playheadSec) else null
    }
    GrandPanelShell(
        title = "VOCAL TUNE (LITE)",
        subtitle = "Fast pitch corrector — tap AUTO KEY to lock your vocal key",
        accent = Color(0xFFF0B46E),
        headerAction = {
            GrandTogglePill("AUTO KEY", true, AccentGreen, "tune_lite_auto_key_btn", onAutoDetectKey)
        }
    ) {
        if (track != null) {
            ClipPitchPreviewStrip(
                trackName = track.name,
                clip = activeClip,
                playheadSec = playheadSec,
                detectedPitchNote = meters?.detectedPitchNote ?: -1,
                detectedPitchHz = meters?.detectedPitchHz ?: 0f,
                accentColor = Color(0xFFF0B46E),
                onSeek = onSeek,
                onOpenPitchEditor = onOpenTunePro?.let { cb -> { cb(true) } },
                onAutoDetectKey = onAutoDetectKey
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RotaryKnob(
                label = "Amount",
                value = p.amount,
                valueRange = 0f..1f,
                defaultValue = 0.72f,
                onValueChange = { onChange(p.copy(amount = it)) },
                accentColor = AccentAmber,
                knobSize = 62.dp,
                valueText = "${(p.amount * 100).toInt()}%",
                showValueInside = true
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AmberPillSlider(
                    label = "Root Key",
                    value = p.rootNote.toFloat(),
                    valueRange = 0f..11f,
                    valueText = NOTE_NAMES.getOrElse(p.rootNote) { "G" },
                    onValueChange = { onChange(p.copy(rootNote = it.toInt().coerceIn(0, 11))) },
                    accentColor = AccentCyan,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("SCALE:", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    listOf(MusicalScale.MAJOR, MusicalScale.MINOR, MusicalScale.CHROMATIC).forEach { sc ->
                        GrandTogglePill(sc.label, p.scale == sc, AccentAmber) {
                            onChange(p.copy(scale = sc))
                        }
                    }
                }
            }
        }
    }
}
