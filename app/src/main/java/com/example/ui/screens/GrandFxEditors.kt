package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.components.RotaryKnob
import com.example.ui.theme.*

@Composable
private fun GrandPanelShell(
    title: String,
    subtitle: String,
    accent: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xFF1D1A15))
            .border(1.2.dp, accent.copy(alpha = 0.72f), RoundedCornerShape(5.dp))
            .verticalScroll(rememberScrollState())
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(accent)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("GRAND PRO", color = ChassisDeep, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Text(subtitle, color = TextMuted, fontSize = 10.sp)
            }
        }
        content()
    }
}

@Composable
private fun GrandTogglePill(label: String, active: Boolean, accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(30.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) accent else Color(0xFF2D2A24))
            .border(1.dp, if (active) accent else Color(0xFF554D3E), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) ChassisDeep else TextPrimary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
internal fun GrandReverbEditor(p: GrandReverbParams, onChange: (GrandReverbParams) -> Unit) {
    GrandPanelShell(
        title = "GRAND REVERB",
        subtitle = "8-line FDN concert hall • Shimmer octave halo • Ducking • Stereo width • Infinite freeze",
        accent = Color(0xFFFFB74D)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RotaryKnob("Size", p.size, 0f..1f, 0.82f, { onChange(p.copy(size = it)) }, Color(0xFFFFB74D), 54.dp, "${(p.size * 100).toInt()}%")
            RotaryKnob("Decay", p.decay, 0f..1f, 0.78f, { onChange(p.copy(decay = it)) }, Color(0xFFF5A65B), 54.dp, String.format("%.1fs", 0.5f + p.decay * 11.5f))
            RotaryKnob("Shimmer", p.shimmer, 0f..1f, 0.35f, { onChange(p.copy(shimmer = it)) }, AccentCyan, 54.dp, "${(p.shimmer * 100).toInt()}%")
            RotaryKnob("Width", p.width, 0f..1.8f, 1.35f, { onChange(p.copy(width = it)) }, AccentGreen, 54.dp, "${(p.width * 100).toInt()}%")
            RotaryKnob("Dry/Wet", p.mix, 0f..1f, 0.42f, { onChange(p.copy(mix = it)) }, AccentAmber, 56.dp, "${(p.mix * 100).toInt()}%")
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RotaryKnob("Pre-Dly", p.preDelayMs, 0f..180f, 32f, { onChange(p.copy(preDelayMs = it)) }, Color(0xFFF0B46E), 48.dp, "${p.preDelayMs.toInt()}ms")
            RotaryKnob("Mod", p.modulation, 0f..1f, 0.45f, { onChange(p.copy(modulation = it)) }, AccentCyan, 48.dp, "${(p.modulation * 100).toInt()}%")
            RotaryKnob("Damp", p.damping, 0f..1f, 0.38f, { onChange(p.copy(damping = it)) }, Color(0xFFD97706), 48.dp, "${(p.damping * 100).toInt()}%")
            RotaryKnob("Ducking", p.ducking, 0f..1f, 0.30f, { onChange(p.copy(ducking = it)) }, AccentGreen, 48.dp, "${(p.ducking * 100).toInt()}%")
            RotaryKnob("LoCut", p.lowCutHz, 40f..1200f, 150f, { onChange(p.copy(lowCutHz = it)) }, TextSecondary, 48.dp, "${p.lowCutHz.toInt()}Hz")
            RotaryKnob("HiCut", p.highCutHz, 1200f..16000f, 11500f, { onChange(p.copy(highCutHz = it)) }, TextSecondary, 48.dp, String.format("%.1fk", p.highCutHz / 1000f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            GrandTogglePill(if (p.freeze) "FREEZE: ON" else "FREEZE TAIL", p.freeze, AccentCyan) {
                onChange(p.copy(freeze = !p.freeze))
            }
            GrandTogglePill("PRESET: HALL", false, AccentAmber) {
                onChange(p.copy(size = 0.88f, decay = 0.80f, shimmer = 0.25f, preDelayMs = 42f, width = 1.4f, mix = 0.40f, freeze = false))
            }
            GrandTogglePill("PRESET: CATHEDRAL", false, Color(0xFFFFB74D)) {
                onChange(p.copy(size = 0.98f, decay = 0.92f, shimmer = 0.55f, preDelayMs = 55f, width = 1.65f, mix = 0.50f, freeze = false))
            }
            GrandTogglePill("PRESET: VOCAL PLATE", false, AccentGreen) {
                onChange(p.copy(size = 0.62f, decay = 0.58f, shimmer = 0.18f, preDelayMs = 22f, ducking = 0.42f, width = 1.25f, mix = 0.34f, freeze = false))
            }
        }
    }
}

@Composable
internal fun GrandDelayEditor(p: GrandDelayParams, onChange: (GrandDelayParams) -> Unit) {
    GrandPanelShell(
        title = "GRAND DELAY",
        subtitle = "Dual L/R stereo ping-pong • Tape flutter • Harmonic drive • Diffusion • Auto ducking",
        accent = Color(0xFFFBBF24)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RotaryKnob("Time L", p.timeLMs, 40f..1600f, 375f, { onChange(p.copy(timeLMs = it)) }, AccentAmber, 52.dp, "${p.timeLMs.toInt()}ms")
            RotaryKnob("Time R", p.timeRMs, 40f..1600f, 500f, { onChange(p.copy(timeRMs = it)) }, AccentAmber, 52.dp, "${p.timeRMs.toInt()}ms")
            RotaryKnob("Feedback", p.feedback, 0f..0.90f, 0.52f, { onChange(p.copy(feedback = it)) }, Color(0xFFFB923C), 52.dp, "${(p.feedback * 100).toInt()}%")
            RotaryKnob("Ducking", p.ducking, 0f..1f, 0.38f, { onChange(p.copy(ducking = it)) }, AccentGreen, 52.dp, "${(p.ducking * 100).toInt()}%")
            RotaryKnob("Dry/Wet", p.mix, 0f..1f, 0.38f, { onChange(p.copy(mix = it)) }, AccentCyan, 54.dp, "${(p.mix * 100).toInt()}%")
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RotaryKnob("Drive", p.drive, 0f..1f, 0.25f, { onChange(p.copy(drive = it)) }, Color(0xFFEF4444), 48.dp, "${(p.drive * 100).toInt()}%")
            RotaryKnob("Diffuse", p.diffusion, 0f..0.85f, 0.35f, { onChange(p.copy(diffusion = it)) }, Color(0xFFF0B46E), 48.dp, "${(p.diffusion * 100).toInt()}%")
            RotaryKnob("Mod Dep", p.modDepth, 0f..1f, 0.32f, { onChange(p.copy(modDepth = it)) }, AccentCyan, 48.dp, "${(p.modDepth * 100).toInt()}%")
            RotaryKnob("Mod Rate", p.modRateHz, 0.05f..5f, 0.85f, { onChange(p.copy(modRateHz = it)) }, AccentCyan, 48.dp, String.format("%.1fHz", p.modRateHz))
            RotaryKnob("LoCut", p.lowCutHz, 40f..1400f, 160f, { onChange(p.copy(lowCutHz = it)) }, TextSecondary, 48.dp, "${p.lowCutHz.toInt()}Hz")
            RotaryKnob("HiCut", p.highCutHz, 900f..15000f, 7800f, { onChange(p.copy(highCutHz = it)) }, TextSecondary, 48.dp, String.format("%.1fk", p.highCutHz / 1000f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GrandTogglePill(if (p.pingPong) "PING-PONG: ON" else "DUAL STEREO", p.pingPong, AccentAmber) {
                onChange(p.copy(pingPong = !p.pingPong))
            }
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
        subtitle = "Dual-stage FET + Opto leveling • Soft knee • Sidechain HPF • Warmth • Parallel mix  (GR: -${String.format("%.1f", liveGrDb)} dB)",
        accent = Color(0xFFFB923C)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RotaryKnob("Thresh", p.thresholdDb, -42f..0f, -19f, { onChange(p.copy(thresholdDb = it)) }, AccentAmber, 52.dp, "${p.thresholdDb.toInt()}dB")
            RotaryKnob("Ratio", p.ratio, 1f..20f, 4.5f, { onChange(p.copy(ratio = it)) }, Color(0xFFFB923C), 52.dp, String.format("%.1f:1", p.ratio))
            RotaryKnob("Attack", p.attackMs, 0.5f..80f, 8f, { onChange(p.copy(attackMs = it)) }, AccentCyan, 50.dp, "${p.attackMs.toInt()}ms")
            RotaryKnob("Release", p.releaseMs, 15f..500f, 120f, { onChange(p.copy(releaseMs = it)) }, AccentCyan, 50.dp, "${p.releaseMs.toInt()}ms")
            RotaryKnob("Makeup", p.makeupDb, -6f..18f, 4f, { onChange(p.copy(makeupDb = it)) }, AccentGreen, 52.dp, String.format("+%.1fdB", p.makeupDb))
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RotaryKnob("Knee", p.kneeDb, 0f..12f, 6f, { onChange(p.copy(kneeDb = it)) }, Color(0xFFF0B46E), 48.dp, "${p.kneeDb.toInt()}dB")
            RotaryKnob("SC HPF", p.scHpfAmt, 0f..1f, 0.55f, { onChange(p.copy(scHpfAmt = it)) }, AccentCyan, 48.dp, "${(p.scHpfAmt * 100).toInt()}%")
            RotaryKnob("Warmth", p.warmth, 0f..1f, 0.35f, { onChange(p.copy(warmth = it)) }, Color(0xFFEF4444), 48.dp, "${(p.warmth * 100).toInt()}%")
            RotaryKnob("Par. Mix", p.mix, 0f..1f, 1f, { onChange(p.copy(mix = it)) }, AccentGreen, 50.dp, "${(p.mix * 100).toInt()}%")
        }
    }
}

@Composable
internal fun GrandEqEditor(p: GrandEqParams, onChange: (GrandEqParams) -> Unit) {
    GrandPanelShell(
        title = "GRAND EQUALIZER",
        subtitle = "5-band mastering EQ • Analog tilt • Tube warmth • Mid/Side air width",
        accent = Color(0xFF38BDF8)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RotaryKnob("Low 95", p.lowDb, -12f..12f, 0.5f, { onChange(p.copy(lowDb = it)) }, Color(0xFF3B82F6), 50.dp, String.format("%+.1fdB", p.lowDb))
            RotaryKnob("LowMid", p.lowMidDb, -12f..12f, 0f, { onChange(p.copy(lowMidDb = it)) }, Color(0xFF60A5FA), 50.dp, String.format("%+.1fdB", p.lowMidDb))
            RotaryKnob("Mid 1.1k", p.midDb, -12f..12f, 0f, { onChange(p.copy(midDb = it)) }, AccentAmber, 50.dp, String.format("%+.1fdB", p.midDb))
            RotaryKnob("HiMid", p.highMidDb, -12f..12f, 0.8f, { onChange(p.copy(highMidDb = it)) }, AccentGreen, 50.dp, String.format("%+.1fdB", p.highMidDb))
            RotaryKnob("Air 9.5k", p.airDb, -12f..12f, 1.5f, { onChange(p.copy(airDb = it)) }, AccentCyan, 50.dp, String.format("%+.1fdB", p.airDb))
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RotaryKnob("Tilt", p.tiltDb, -6f..6f, 0f, { onChange(p.copy(tiltDb = it)) }, AccentAmber, 48.dp, String.format("%+.1fdB", p.tiltDb))
            RotaryKnob("Warmth", p.warmth, 0f..1f, 0.25f, { onChange(p.copy(warmth = it)) }, Color(0xFFEF4444), 48.dp, "${(p.warmth * 100).toInt()}%")
            RotaryKnob("Side Air", p.sideWidth, 0f..1f, 0.20f, { onChange(p.copy(sideWidth = it)) }, AccentCyan, 48.dp, "${(p.sideWidth * 100).toInt()}%")
        }
    }
}

@Composable
internal fun GrandLimiterEditor(p: GrandLimiterParams, liveGrDb: Float, onChange: (GrandLimiterParams) -> Unit) {
    GrandPanelShell(
        title = "GRAND LIMITER",
        subtitle = "True-peak ceiling • Soft clip saturation • Transient punch  (GR: -${String.format("%.1f", liveGrDb)} dB)",
        accent = Color(0xFFE0483E)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            RotaryKnob("Thresh", p.thresholdDb, -18f..0f, -4.5f, { onChange(p.copy(thresholdDb = it)) }, Color(0xFFE0483E), 56.dp, String.format("%.1fdB", p.thresholdDb))
            RotaryKnob("Ceiling", p.ceilingDb, -6f..0f, -0.2f, { onChange(p.copy(ceilingDb = it)) }, AccentAmber, 56.dp, String.format("%.1fdB", p.ceilingDb))
            RotaryKnob("Release", p.releaseMs, 15f..400f, 70f, { onChange(p.copy(releaseMs = it)) }, AccentCyan, 56.dp, "${p.releaseMs.toInt()}ms")
            RotaryKnob("Punch", p.punch, 0f..1f, 0.35f, { onChange(p.copy(punch = it)) }, AccentGreen, 56.dp, "${(p.punch * 100).toInt()}%")
        }
    }
}

@Composable
internal fun GrandSaturatorEditor(p: GrandSaturatorParams, onChange: (GrandSaturatorParams) -> Unit) {
    GrandPanelShell(
        title = "GRAND SATURATOR",
        subtitle = "Dual tube + analog tape harmonics • Bias color • Tone filter • Parallel mix",
        accent = Color(0xFFF97316)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            RotaryKnob("Drive", p.drive, 0f..1f, 0.42f, { onChange(p.copy(drive = it)) }, Color(0xFFF97316), 54.dp, "${(p.drive * 100).toInt()}%")
            RotaryKnob("Bias", p.bias, -0.4f..0.4f, 0.08f, { onChange(p.copy(bias = it)) }, AccentAmber, 54.dp, String.format("%+.2f", p.bias))
            RotaryKnob("Tape Glue", p.tapeGlue, 0f..1f, 0.45f, { onChange(p.copy(tapeGlue = it)) }, Color(0xFFEF4444), 54.dp, "${(p.tapeGlue * 100).toInt()}%")
            RotaryKnob("Tone", p.tone, 0f..1f, 0.65f, { onChange(p.copy(tone = it)) }, AccentCyan, 54.dp, "${(p.tone * 100).toInt()}%")
            RotaryKnob("Mix", p.mix, 0f..1f, 0.75f, { onChange(p.copy(mix = it)) }, AccentGreen, 54.dp, "${(p.mix * 100).toInt()}%")
        }
    }
}

@Composable
internal fun GrandChorusEditor(p: GrandChorusParams, onChange: (GrandChorusParams) -> Unit) {
    GrandPanelShell(
        title = "GRAND CHORUS",
        subtitle = "4-voice lush stereo dimension ensemble with wide spread",
        accent = Color(0xFFC084FC)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            RotaryKnob("Rate", p.rateHz, 0.08f..4.5f, 0.65f, { onChange(p.copy(rateHz = it)) }, Color(0xFFC084FC), 56.dp, String.format("%.2fHz", p.rateHz))
            RotaryKnob("Depth", p.depth, 0f..1f, 0.62f, { onChange(p.copy(depth = it)) }, AccentCyan, 56.dp, "${(p.depth * 100).toInt()}%")
            RotaryKnob("Spread", p.spread, 0f..1f, 0.85f, { onChange(p.copy(spread = it)) }, AccentAmber, 56.dp, "${(p.spread * 100).toInt()}%")
            RotaryKnob("Mix", p.mix, 0f..1f, 0.45f, { onChange(p.copy(mix = it)) }, AccentGreen, 56.dp, "${(p.mix * 100).toInt()}%")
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
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            RotaryKnob("Freq", p.freqHz, 3200f..10500f, 6800f, { onChange(p.copy(freqHz = it)) }, Color(0xFFF0B46E), 54.dp, String.format("%.1fkHz", p.freqHz / 1000f))
            RotaryKnob("Thresh", p.thresholdDb, -42f..-6f, -24f, { onChange(p.copy(thresholdDb = it)) }, AccentAmber, 54.dp, "${p.thresholdDb.toInt()}dB")
            RotaryKnob("Amount", p.amount, 0f..1f, 0.65f, { onChange(p.copy(amount = it)) }, AccentCyan, 54.dp, "${(p.amount * 100).toInt()}%")
            RotaryKnob("Smooth", p.smooth, 0f..1f, 0.60f, { onChange(p.copy(smooth = it)) }, AccentGreen, 54.dp, "${(p.smooth * 100).toInt()}%")
        }
    }
}

@Composable
internal fun GrandGateEditor(p: GrandGateParams, onChange: (GrandGateParams) -> Unit) {
    GrandPanelShell(
        title = "GRAND GATE",
        subtitle = "Hysteresis vocal noise gate with hold time, attenuation range & sidechain HPF",
        accent = Color(0xFF34D399)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RotaryKnob("Thresh", p.thresholdDb, -66f..-12f, -42f, { onChange(p.copy(thresholdDb = it)) }, Color(0xFF34D399), 50.dp, "${p.thresholdDb.toInt()}dB")
            RotaryKnob("Hyst.", p.hysteresisDb, 1f..12f, 5f, { onChange(p.copy(hysteresisDb = it)) }, AccentAmber, 50.dp, "${p.hysteresisDb.toInt()}dB")
            RotaryKnob("Range", p.rangeDb, -60f..0f, -32f, { onChange(p.copy(rangeDb = it)) }, AccentCyan, 50.dp, "${p.rangeDb.toInt()}dB")
            RotaryKnob("Attack", p.attackMs, 0.5f..40f, 3f, { onChange(p.copy(attackMs = it)) }, TextPrimary, 50.dp, "${p.attackMs.toInt()}ms")
            RotaryKnob("Hold", p.holdMs, 0f..300f, 55f, { onChange(p.copy(holdMs = it)) }, AccentAmber, 50.dp, "${p.holdMs.toInt()}ms")
            RotaryKnob("Release", p.releaseMs, 20f..500f, 180f, { onChange(p.copy(releaseMs = it)) }, AccentGreen, 50.dp, "${p.releaseMs.toInt()}ms")
        }
    }
}

@Composable
internal fun GrandDenoiserEditor(p: GrandDenoiserParams, onChange: (GrandDenoiserParams) -> Unit) {
    GrandPanelShell(
        title = "GRAND DENOISER",
        subtitle = "Adaptive spectral noise-floor tracker with high-band hiss guard",
        accent = Color(0xFF4ADE80)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            RotaryKnob("Thresh", p.thresholdDb, -70f..-15f, -44f, { onChange(p.copy(thresholdDb = it)) }, Color(0xFF4ADE80), 58.dp, "${p.thresholdDb.toInt()}dB")
            RotaryKnob("Reduction", p.reduction, 0f..1f, 0.72f, { onChange(p.copy(reduction = it)) }, AccentAmber, 58.dp, "${(p.reduction * 100).toInt()}%")
            RotaryKnob("Hiss Guard", p.hissGuard, 0f..1f, 0.55f, { onChange(p.copy(hissGuard = it)) }, AccentCyan, 58.dp, "${(p.hissGuard * 100).toInt()}%")
        }
    }
}

@Composable
internal fun GrandHarmonizerEditor(p: GrandHarmonizerParams, onChange: (GrandHarmonizerParams) -> Unit) {
    GrandPanelShell(
        title = "GRAND HARMONIZER",
        subtitle = "4-voice lush stereo choir generator with formant character & wide spread",
        accent = Color(0xFFEFA04A)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RotaryKnob("Voice 1", p.voice1Semi.toFloat(), -12f..12f, 4f, { onChange(p.copy(voice1Semi = it.toInt())) }, AccentAmber, 50.dp, "${if (p.voice1Semi >= 0) "+" else ""}${p.voice1Semi}st")
            RotaryKnob("Voice 2", p.voice2Semi.toFloat(), -12f..12f, 7f, { onChange(p.copy(voice2Semi = it.toInt())) }, AccentAmber, 50.dp, "${if (p.voice2Semi >= 0) "+" else ""}${p.voice2Semi}st")
            RotaryKnob("Voice 3", p.voice3Semi.toFloat(), -12f..12f, -12f, { onChange(p.copy(voice3Semi = it.toInt())) }, AccentCyan, 50.dp, "${if (p.voice3Semi >= 0) "+" else ""}${p.voice3Semi}st")
            RotaryKnob("Voice 4", p.voice4Semi.toFloat(), -12f..12f, 12f, { onChange(p.copy(voice4Semi = it.toInt())) }, AccentCyan, 50.dp, "${if (p.voice4Semi >= 0) "+" else ""}${p.voice4Semi}st")
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RotaryKnob("Formant", p.formantShift, 0f..1f, 0.35f, { onChange(p.copy(formantShift = it)) }, Color(0xFFF0B46E), 52.dp, "${(p.formantShift * 100).toInt()}%")
            RotaryKnob("Spread", p.spread, 0f..1f, 0.85f, { onChange(p.copy(spread = it)) }, AccentCyan, 52.dp, "${(p.spread * 100).toInt()}%")
            RotaryKnob("Mix", p.mix, 0f..1f, 0.42f, { onChange(p.copy(mix = it)) }, AccentGreen, 54.dp, "${(p.mix * 100).toInt()}%")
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
    onOpenTunePro: ((Boolean) -> Unit)? = null
) {
    val activeClip = remember(track?.id, track?.clips, selectedClipId, playheadSec) {
        if (track != null) resolveActiveClip(track, selectedClipId, playheadSec) else null
    }
    GrandPanelShell(
        title = "VOCAL TUNE (LITE)",
        subtitle = "Fast pitch corrector — clip preview shows exact position being tuned",
        accent = Color(0xFFF0B46E)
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
                onOpenPitchEditor = onOpenTunePro?.let { cb -> { cb(true) } }
            )
            Spacer(Modifier.height(8.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RotaryKnob("Amount", p.amount, 0f..1f, 0.72f, { onChange(p.copy(amount = it)) }, AccentAmber, 58.dp, "${(p.amount * 100).toInt()}%")
            RotaryKnob("Key", p.rootNote.toFloat(), 0f..11f, 7f, { onChange(p.copy(rootNote = it.toInt().coerceIn(0, 11))) }, AccentCyan, 58.dp, NOTE_NAMES.getOrElse(p.rootNote) { "G" })
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("SCALE", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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
