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
private fun GrandTogglePill(
    label: String,
    active: Boolean,
    accent: Color,
    tag: String? = null,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(if (active) accent else Color(0xFF242731))
            .border(1.dp, if (active) accent else Color(0xFF474E5E), RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) ChassisDeep else TextPrimary,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun SliderGridRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
internal fun GrandReverbEditor(p: GrandReverbParams, onChange: (GrandReverbParams) -> Unit) {
    GrandPanelShell(
        title = "GRAND REVERB",
        subtitle = "8-line FDN concert hall • Shimmer halo • Ducking • Stereo width",
        accent = Color(0xFFFFB74D),
        headerAction = {
            GrandTogglePill(if (p.freeze) "FREEZE: ON" else "FREEZE", p.freeze, AccentCyan) {
                onChange(p.copy(freeze = !p.freeze))
            }
        }
    ) {
        SliderGridRow {
            AmberPillSlider("Size", p.size, 0f..1f, "${(p.size * 100).toInt()}%", { onChange(p.copy(size = it)) }, Color(0xFFFFB74D), Modifier.weight(1f))
            AmberPillSlider("Decay", p.decay, 0f..1f, String.format("%.1fs", 0.5f + p.decay * 11.5f), { onChange(p.copy(decay = it)) }, Color(0xFFF5A65B), Modifier.weight(1f))
            AmberPillSlider("Dry/Wet", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", { onChange(p.copy(mix = it)) }, AccentAmber, Modifier.weight(1f))
        }
        SliderGridRow {
            AmberPillSlider("Shimmer", p.shimmer, 0f..1f, "${(p.shimmer * 100).toInt()}%", { onChange(p.copy(shimmer = it)) }, AccentCyan, Modifier.weight(1f))
            AmberPillSlider("Width", p.width, 0f..1.8f, "${(p.width * 100).toInt()}%", { onChange(p.copy(width = it)) }, AccentGreen, Modifier.weight(1f))
            AmberPillSlider("Pre-Delay", p.preDelayMs, 0f..180f, "${p.preDelayMs.toInt()}ms", { onChange(p.copy(preDelayMs = it)) }, Color(0xFFF0B46E), Modifier.weight(1f))
        }
        SliderGridRow {
            AmberPillSlider("Mod", p.modulation, 0f..1f, "${(p.modulation * 100).toInt()}%", { onChange(p.copy(modulation = it)) }, AccentCyan, Modifier.weight(1f))
            AmberPillSlider("Damping", p.damping, 0f..1f, "${(p.damping * 100).toInt()}%", { onChange(p.copy(damping = it)) }, Color(0xFFD97706), Modifier.weight(1f))
            AmberPillSlider("Ducking", p.ducking, 0f..1f, "${(p.ducking * 100).toInt()}%", { onChange(p.copy(ducking = it)) }, AccentGreen, Modifier.weight(1f))
        }
        SliderGridRow {
            AmberPillSlider("Low Cut", p.lowCutHz, 40f..1200f, "${p.lowCutHz.toInt()}Hz", { onChange(p.copy(lowCutHz = it)) }, TextSecondary, Modifier.weight(1f))
            AmberPillSlider("High Cut", p.highCutHz, 1200f..16000f, String.format("%.1fk", p.highCutHz / 1000f), { onChange(p.copy(highCutHz = it)) }, TextSecondary, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            GrandTogglePill("HALL", false, AccentAmber) {
                onChange(p.copy(size = 0.88f, decay = 0.80f, shimmer = 0.25f, preDelayMs = 42f, width = 1.4f, mix = 0.40f, freeze = false))
            }
            GrandTogglePill("CATHEDRAL", false, Color(0xFFFFB74D)) {
                onChange(p.copy(size = 0.98f, decay = 0.92f, shimmer = 0.55f, preDelayMs = 55f, width = 1.65f, mix = 0.50f, freeze = false))
            }
            GrandTogglePill("VOCAL PLATE", false, AccentGreen) {
                onChange(p.copy(size = 0.62f, decay = 0.58f, shimmer = 0.18f, preDelayMs = 22f, ducking = 0.42f, width = 1.25f, mix = 0.34f, freeze = false))
            }
        }
    }
}

@Composable
internal fun GrandDelayEditor(p: GrandDelayParams, onChange: (GrandDelayParams) -> Unit) {
    GrandPanelShell(
        title = "GRAND DELAY",
        subtitle = "Dual L/R stereo ping-pong • Tape flutter • Diffusion • Ducking",
        accent = Color(0xFFFBBF24),
        headerAction = {
            GrandTogglePill(if (p.pingPong) "PING-PONG" else "DUAL STEREO", p.pingPong, AccentAmber) {
                onChange(p.copy(pingPong = !p.pingPong))
            }
        }
    ) {
        SliderGridRow {
            AmberPillSlider("Time L", p.timeLMs, 40f..1600f, "${p.timeLMs.toInt()}ms", { onChange(p.copy(timeLMs = it)) }, AccentAmber, Modifier.weight(1f))
            AmberPillSlider("Time R", p.timeRMs, 40f..1600f, "${p.timeRMs.toInt()}ms", { onChange(p.copy(timeRMs = it)) }, AccentAmber, Modifier.weight(1f))
            AmberPillSlider("Feedback", p.feedback, 0f..0.90f, "${(p.feedback * 100).toInt()}%", { onChange(p.copy(feedback = it)) }, Color(0xFFFB923C), Modifier.weight(1f))
        }
        SliderGridRow {
            AmberPillSlider("Ducking", p.ducking, 0f..1f, "${(p.ducking * 100).toInt()}%", { onChange(p.copy(ducking = it)) }, AccentGreen, Modifier.weight(1f))
            AmberPillSlider("Dry/Wet", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", { onChange(p.copy(mix = it)) }, AccentCyan, Modifier.weight(1f))
            AmberPillSlider("Drive", p.drive, 0f..1f, "${(p.drive * 100).toInt()}%", { onChange(p.copy(drive = it)) }, Color(0xFFEF4444), Modifier.weight(1f))
        }
        SliderGridRow {
            AmberPillSlider("Diffuse", p.diffusion, 0f..0.85f, "${(p.diffusion * 100).toInt()}%", { onChange(p.copy(diffusion = it)) }, Color(0xFFF0B46E), Modifier.weight(1f))
            AmberPillSlider("Mod Depth", p.modDepth, 0f..1f, "${(p.modDepth * 100).toInt()}%", { onChange(p.copy(modDepth = it)) }, AccentCyan, Modifier.weight(1f))
            AmberPillSlider("Mod Rate", p.modRateHz, 0.05f..5f, String.format("%.1fHz", p.modRateHz), { onChange(p.copy(modRateHz = it)) }, AccentCyan, Modifier.weight(1f))
        }
        SliderGridRow {
            AmberPillSlider("Low Cut", p.lowCutHz, 40f..1400f, "${p.lowCutHz.toInt()}Hz", { onChange(p.copy(lowCutHz = it)) }, TextSecondary, Modifier.weight(1f))
            AmberPillSlider("High Cut", p.highCutHz, 900f..15000f, String.format("%.1fk", p.highCutHz / 1000f), { onChange(p.copy(highCutHz = it)) }, TextSecondary, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GrandTogglePill("VOCAL SLAP", false, AccentGreen) {
                onChange(p.copy(timeLMs = 110f, timeRMs = 145f, feedback = 0.25f, ducking = 0.45f, mix = 0.28f))
            }
            GrandTogglePill("WIDE 1/4 + 1/8D", false, AccentCyan) {
                onChange(p.copy(timeLMs = 375f, timeRMs = 500f, feedback = 0.56f, pingPong = true, diffusion = 0.42f, mix = 0.40f))
            }
        }
    }
}

@Composable
internal fun GrandCompressorEditor(p: GrandCompressorParams, liveGrDb: Float, onChange: (GrandCompressorParams) -> Unit) {
    GrandPanelShell(
        title = "GRAND COMPRESSOR",
        subtitle = "Dual-stage FET + Opto leveling • Live Gain Reduction: -${String.format("%.1f", liveGrDb)} dB",
        accent = Color(0xFFFB923C)
    ) {
        // Live GR meter bar
        val grFrac = (kotlin.math.abs(liveGrDb) / 24f).coerceIn(0f, 1f)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF0E1117))
                .border(0.8.dp, Color(0xFF333C4F), RoundedCornerShape(4.dp))
                .padding(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(grFrac.coerceAtLeast(0.01f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFFFB923C))
            )
        }
        SliderGridRow {
            AmberPillSlider("Threshold", p.thresholdDb, -42f..0f, "${p.thresholdDb.toInt()}dB", { onChange(p.copy(thresholdDb = it)) }, AccentAmber, Modifier.weight(1f))
            AmberPillSlider("Ratio", p.ratio, 1f..20f, String.format("%.1f:1", p.ratio), { onChange(p.copy(ratio = it)) }, Color(0xFFFB923C), Modifier.weight(1f))
            AmberPillSlider("Makeup", p.makeupDb, -6f..18f, String.format("%+.1fdB", p.makeupDb), { onChange(p.copy(makeupDb = it)) }, AccentGreen, Modifier.weight(1f))
        }
        SliderGridRow {
            AmberPillSlider("Attack", p.attackMs, 0.5f..80f, "${p.attackMs.toInt()}ms", { onChange(p.copy(attackMs = it)) }, AccentCyan, Modifier.weight(1f))
            AmberPillSlider("Release", p.releaseMs, 15f..500f, "${p.releaseMs.toInt()}ms", { onChange(p.copy(releaseMs = it)) }, AccentCyan, Modifier.weight(1f))
            AmberPillSlider("Knee", p.kneeDb, 0f..12f, "${p.kneeDb.toInt()}dB", { onChange(p.copy(kneeDb = it)) }, Color(0xFFF0B46E), Modifier.weight(1f))
        }
        SliderGridRow {
            AmberPillSlider("SC HPF", p.scHpfAmt, 0f..1f, "${(p.scHpfAmt * 100).toInt()}%", { onChange(p.copy(scHpfAmt = it)) }, AccentCyan, Modifier.weight(1f))
            AmberPillSlider("Warmth", p.warmth, 0f..1f, "${(p.warmth * 100).toInt()}%", { onChange(p.copy(warmth = it)) }, Color(0xFFEF4444), Modifier.weight(1f))
            AmberPillSlider("Parallel Mix", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", { onChange(p.copy(mix = it)) }, AccentGreen, Modifier.weight(1f))
        }
    }
}

@Composable
internal fun GrandEqEditor(p: GrandEqParams, onChange: (GrandEqParams) -> Unit) {
    GrandPanelShell(
        title = "GRAND EQUALIZER",
        subtitle = "5-band mastering EQ • Analog tilt • Tube warmth • Mid/Side air",
        accent = Color(0xFF38BDF8)
    ) {
        SliderGridRow {
            AmberPillSlider("Low 95Hz", p.lowDb, -12f..12f, String.format("%+.1fdB", p.lowDb), { onChange(p.copy(lowDb = it)) }, Color(0xFF3B82F6), Modifier.weight(1f))
            AmberPillSlider("Low-Mid", p.lowMidDb, -12f..12f, String.format("%+.1fdB", p.lowMidDb), { onChange(p.copy(lowMidDb = it)) }, Color(0xFF60A5FA), Modifier.weight(1f))
        }
        SliderGridRow {
            AmberPillSlider("Mid 1.1k", p.midDb, -12f..12f, String.format("%+.1fdB", p.midDb), { onChange(p.copy(midDb = it)) }, AccentAmber, Modifier.weight(1f))
            AmberPillSlider("Hi-Mid", p.highMidDb, -12f..12f, String.format("%+.1fdB", p.highMidDb), { onChange(p.copy(highMidDb = it)) }, AccentGreen, Modifier.weight(1f))
        }
        SliderGridRow {
            AmberPillSlider("Air 9.5k", p.airDb, -12f..12f, String.format("%+.1fdB", p.airDb), { onChange(p.copy(airDb = it)) }, AccentCyan, Modifier.weight(1f))
            AmberPillSlider("Tilt", p.tiltDb, -6f..6f, String.format("%+.1fdB", p.tiltDb), { onChange(p.copy(tiltDb = it)) }, AccentAmber, Modifier.weight(1f))
        }
        SliderGridRow {
            AmberPillSlider("Warmth", p.warmth, 0f..1f, "${(p.warmth * 100).toInt()}%", { onChange(p.copy(warmth = it)) }, Color(0xFFEF4444), Modifier.weight(1f))
            AmberPillSlider("Side Air", p.sideWidth, 0f..1f, "${(p.sideWidth * 100).toInt()}%", { onChange(p.copy(sideWidth = it)) }, AccentCyan, Modifier.weight(1f))
        }
    }
}

@Composable
internal fun GrandLimiterEditor(p: GrandLimiterParams, liveGrDb: Float, onChange: (GrandLimiterParams) -> Unit) {
    GrandPanelShell(
        title = "GRAND LIMITER",
        subtitle = "True-peak ceiling • Soft clip • Punch  (GR: -${String.format("%.1f", liveGrDb)} dB)",
        accent = Color(0xFFE0483E)
    ) {
        SliderGridRow {
            AmberPillSlider("Threshold", p.thresholdDb, -18f..0f, String.format("%.1fdB", p.thresholdDb), { onChange(p.copy(thresholdDb = it)) }, Color(0xFFE0483E), Modifier.weight(1f))
            AmberPillSlider("Ceiling", p.ceilingDb, -6f..0f, String.format("%.1fdB", p.ceilingDb), { onChange(p.copy(ceilingDb = it)) }, AccentAmber, Modifier.weight(1f))
        }
        SliderGridRow {
            AmberPillSlider("Release", p.releaseMs, 15f..400f, "${p.releaseMs.toInt()}ms", { onChange(p.copy(releaseMs = it)) }, AccentCyan, Modifier.weight(1f))
            AmberPillSlider("Punch", p.punch, 0f..1f, "${(p.punch * 100).toInt()}%", { onChange(p.copy(punch = it)) }, AccentGreen, Modifier.weight(1f))
        }
    }
}

@Composable
internal fun GrandSaturatorEditor(p: GrandSaturatorParams, onChange: (GrandSaturatorParams) -> Unit) {
    GrandPanelShell(
        title = "GRAND SATURATOR",
        subtitle = "Dual tube + analog tape harmonics • Bias color • Tone filter",
        accent = Color(0xFFF97316)
    ) {
        SliderGridRow {
            AmberPillSlider("Drive", p.drive, 0f..1f, "${(p.drive * 100).toInt()}%", { onChange(p.copy(drive = it)) }, Color(0xFFF97316), Modifier.weight(1f))
            AmberPillSlider("Bias", p.bias, -0.4f..0.4f, String.format("%+.2f", p.bias), { onChange(p.copy(bias = it)) }, AccentAmber, Modifier.weight(1f))
        }
        SliderGridRow {
            AmberPillSlider("Tape Glue", p.tapeGlue, 0f..1f, "${(p.tapeGlue * 100).toInt()}%", { onChange(p.copy(tapeGlue = it)) }, Color(0xFFEF4444), Modifier.weight(1f))
            AmberPillSlider("Tone", p.tone, 0f..1f, "${(p.tone * 100).toInt()}%", { onChange(p.copy(tone = it)) }, AccentCyan, Modifier.weight(1f))
        }
        AmberPillSlider("Mix", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", { onChange(p.copy(mix = it)) }, AccentGreen, Modifier.fillMaxWidth())
    }
}

@Composable
internal fun GrandChorusEditor(p: GrandChorusParams, onChange: (GrandChorusParams) -> Unit) {
    GrandPanelShell(
        title = "GRAND CHORUS",
        subtitle = "4-voice lush stereo dimension ensemble",
        accent = Color(0xFFC084FC)
    ) {
        SliderGridRow {
            AmberPillSlider("Rate", p.rateHz, 0.08f..4.5f, String.format("%.2fHz", p.rateHz), { onChange(p.copy(rateHz = it)) }, Color(0xFFC084FC), Modifier.weight(1f))
            AmberPillSlider("Depth", p.depth, 0f..1f, "${(p.depth * 100).toInt()}%", { onChange(p.copy(depth = it)) }, AccentCyan, Modifier.weight(1f))
        }
        SliderGridRow {
            AmberPillSlider("Spread", p.spread, 0f..1f, "${(p.spread * 100).toInt()}%", { onChange(p.copy(spread = it)) }, AccentAmber, Modifier.weight(1f))
            AmberPillSlider("Mix", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", { onChange(p.copy(mix = it)) }, AccentGreen, Modifier.weight(1f))
        }
    }
}

@Composable
internal fun GrandDeEsserEditor(p: GrandDeEsserParams, onChange: (GrandDeEsserParams) -> Unit) {
    GrandPanelShell(
        title = "GRAND DE-ESSER",
        subtitle = "Adaptive split-band sibilance control keeping vocal air intact",
        accent = Color(0xFFF0B46E)
    ) {
        SliderGridRow {
            AmberPillSlider("Frequency", p.freqHz, 3200f..10500f, String.format("%.1fkHz", p.freqHz / 1000f), { onChange(p.copy(freqHz = it)) }, Color(0xFFF0B46E), Modifier.weight(1f))
            AmberPillSlider("Threshold", p.thresholdDb, -42f..-6f, "${p.thresholdDb.toInt()}dB", { onChange(p.copy(thresholdDb = it)) }, AccentAmber, Modifier.weight(1f))
        }
        SliderGridRow {
            AmberPillSlider("Amount", p.amount, 0f..1f, "${(p.amount * 100).toInt()}%", { onChange(p.copy(amount = it)) }, AccentCyan, Modifier.weight(1f))
            AmberPillSlider("Smooth", p.smooth, 0f..1f, "${(p.smooth * 100).toInt()}%", { onChange(p.copy(smooth = it)) }, AccentGreen, Modifier.weight(1f))
        }
    }
}

@Composable
internal fun GrandGateEditor(p: GrandGateParams, onChange: (GrandGateParams) -> Unit) {
    GrandPanelShell(
        title = "GRAND GATE",
        subtitle = "Hysteresis vocal noise gate with hold time & attenuation range",
        accent = Color(0xFF34D399)
    ) {
        SliderGridRow {
            AmberPillSlider("Threshold", p.thresholdDb, -66f..-12f, "${p.thresholdDb.toInt()}dB", { onChange(p.copy(thresholdDb = it)) }, Color(0xFF34D399), Modifier.weight(1f))
            AmberPillSlider("Hysteresis", p.hysteresisDb, 1f..12f, "${p.hysteresisDb.toInt()}dB", { onChange(p.copy(hysteresisDb = it)) }, AccentAmber, Modifier.weight(1f))
            AmberPillSlider("Range", p.rangeDb, -60f..0f, "${p.rangeDb.toInt()}dB", { onChange(p.copy(rangeDb = it)) }, AccentCyan, Modifier.weight(1f))
        }
        SliderGridRow {
            AmberPillSlider("Attack", p.attackMs, 0.5f..40f, "${p.attackMs.toInt()}ms", { onChange(p.copy(attackMs = it)) }, TextPrimary, Modifier.weight(1f))
            AmberPillSlider("Hold", p.holdMs, 0f..300f, "${p.holdMs.toInt()}ms", { onChange(p.copy(holdMs = it)) }, AccentAmber, Modifier.weight(1f))
            AmberPillSlider("Release", p.releaseMs, 20f..500f, "${p.releaseMs.toInt()}ms", { onChange(p.copy(releaseMs = it)) }, AccentGreen, Modifier.weight(1f))
        }
    }
}

@Composable
internal fun GrandDenoiserEditor(p: GrandDenoiserParams, onChange: (GrandDenoiserParams) -> Unit) {
    GrandPanelShell(
        title = "GRAND DENOISER",
        subtitle = "Adaptive spectral noise-floor tracker with hiss guard",
        accent = Color(0xFF4ADE80)
    ) {
        SliderGridRow {
            AmberPillSlider("Threshold", p.thresholdDb, -70f..-15f, "${p.thresholdDb.toInt()}dB", { onChange(p.copy(thresholdDb = it)) }, Color(0xFF4ADE80), Modifier.weight(1f))
            AmberPillSlider("Reduction", p.reduction, 0f..1f, "${(p.reduction * 100).toInt()}%", { onChange(p.copy(reduction = it)) }, AccentAmber, Modifier.weight(1f))
        }
        AmberPillSlider("Hiss Guard", p.hissGuard, 0f..1f, "${(p.hissGuard * 100).toInt()}%", { onChange(p.copy(hissGuard = it)) }, AccentCyan, Modifier.fillMaxWidth())
    }
}

@Composable
internal fun GrandHarmonizerEditor(
    p: GrandHarmonizerParams,
    onChange: (GrandHarmonizerParams) -> Unit,
    onAutoDetectKey: () -> Unit = {}
) {
    GrandPanelShell(
        title = "GRAND HARMONIZER",
        subtitle = "4-voice lush stereo choir generator with formant character",
        accent = Color(0xFFEFA04A),
        headerAction = {
            GrandTogglePill("AUTO KEY", true, AccentGreen, "grand_harm_auto_key_btn", onAutoDetectKey)
        }
    ) {
        SliderGridRow {
            AmberPillSlider("Voice 1", p.voice1Semi.toFloat(), -12f..12f, "${if (p.voice1Semi >= 0) "+" else ""}${p.voice1Semi}st", { onChange(p.copy(voice1Semi = it.toInt())) }, AccentAmber, Modifier.weight(1f))
            AmberPillSlider("Voice 2", p.voice2Semi.toFloat(), -12f..12f, "${if (p.voice2Semi >= 0) "+" else ""}${p.voice2Semi}st", { onChange(p.copy(voice2Semi = it.toInt())) }, AccentAmber, Modifier.weight(1f))
        }
        SliderGridRow {
            AmberPillSlider("Voice 3", p.voice3Semi.toFloat(), -12f..12f, "${if (p.voice3Semi >= 0) "+" else ""}${p.voice3Semi}st", { onChange(p.copy(voice3Semi = it.toInt())) }, AccentCyan, Modifier.weight(1f))
            AmberPillSlider("Voice 4", p.voice4Semi.toFloat(), -12f..12f, "${if (p.voice4Semi >= 0) "+" else ""}${p.voice4Semi}st", { onChange(p.copy(voice4Semi = it.toInt())) }, AccentCyan, Modifier.weight(1f))
        }
        SliderGridRow {
            AmberPillSlider("Formant", p.formantShift, 0f..1f, "${(p.formantShift * 100).toInt()}%", { onChange(p.copy(formantShift = it)) }, Color(0xFFF0B46E), Modifier.weight(1f))
            AmberPillSlider("Spread", p.spread, 0f..1f, "${(p.spread * 100).toInt()}%", { onChange(p.copy(spread = it)) }, AccentCyan, Modifier.weight(1f))
            AmberPillSlider("Mix", p.mix, 0f..1f, "${(p.mix * 100).toInt()}%", { onChange(p.copy(mix = it)) }, AccentGreen, Modifier.weight(1f))
        }
    }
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
