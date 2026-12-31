package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sin

/**
 * Audio Evolution Mobile styled Master Bus Suite:
 * Left: Master ribbed 3D silver fader + L/R lime-green LED peak/RMS meters + LCD readouts + Correlation.
 * Right: 4-Band Master EQ curve & knobs + Brickwall Limiter + Stereo Width + Real 16-bit WAV Export.
 */
@Composable
fun MasterView(
    state: StudioUiState,
    onUpdateMaster: ((MasterParams) -> MasterParams) -> Unit,
    onAutoMaster: (MasterProfile) -> Unit,
    onMatchLoudness: (Float, String) -> Unit = { _, _ -> },
    onExportWav: () -> Unit,
    modifier: Modifier = Modifier
) {
    val m = state.master
    val meters = state.meters
    val masterBands = remember(m.eqLowDb, m.eqLowMidDb, m.eqHighMidDb, m.eqHighDb) {
        listOf(
            EqBand(100f, m.eqLowDb, 0.9f, FilterType.LOW_SHELF),
            EqBand(450f, m.eqLowMidDb, 1.2f, FilterType.PEAK),
            EqBand(2800f, m.eqHighMidDb, 1.2f, FilterType.PEAK),
            EqBand(10000f, m.eqHighDb, 0.9f, FilterType.HIGH_SHELF)
        )
    }

    val peakMax = maxOf(meters.masterPeakL, meters.masterPeakR, 0.0001f)
    val peakDb = 20f * log10(peakMax)
    val rmsAvg = maxOf((meters.masterRmsL + meters.masterRmsR) * 0.5f, 0.0001f)
    val rmsDb = 20f * log10(rmsAvg)

    Box(modifier = modifier.fillMaxSize()) {
        BrushedMetalBackground(
            topColor = Color(0xFF474C54),
            midColor = Color(0xFF2B2F36),
            bottomColor = Color(0xFF191B20),
            grainAlpha = 0.06f
        )
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Left: Brushed Analog Master Output Fader + Dual L/R Meters + Amber VU
        Row(
            modifier = Modifier
                .width(178.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF24282E).copy(alpha = 0.92f))
                .border(1.1.dp, Color(0xFF6B717C), RoundedCornerShape(8.dp))
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("MASTER", style = MaterialTheme.typography.titleSmall, color = Color(0xFFE7D394), fontWeight = FontWeight.Bold, fontSize = 10.sp)
                Spacer(Modifier.height(3.dp))
                VintageAnalogVuMeter(
                    level = (peakMax * 0.95f).coerceIn(0f, 1f),
                    round = false,
                    clipOn = peakDb > -0.5f,
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                )
                Spacer(Modifier.height(4.dp))
                VerticalHardwareFader(
                    value = m.gain,
                    valueRange = 0f..1.2f,
                    onValueChange = { g -> onUpdateMaster { it.copy(gain = g) } },
                    accentColor = AccentAmber,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                val gainDb = 20f * log10(m.gain.coerceAtLeast(0.001f))
                Text(String.format("%+.1f dB", gainDb), style = MaterialTheme.typography.labelMedium, color = Color(0xFFE7D394), fontSize = 10.sp)
            }
            Column(
                modifier = Modifier.width(42.dp).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("L / R", style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = TextSecondary)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
                ) {
                    VerticalLedMeter(level = meters.masterPeakL, rms = meters.masterRmsL, segments = 24, modifier = Modifier.width(14.dp).fillMaxHeight())
                    VerticalLedMeter(level = meters.masterPeakR, rms = meters.masterRmsR, segments = 24, modifier = Modifier.width(14.dp).fillMaxHeight())
                }
                Spacer(Modifier.height(4.dp))
                Text("dBFS", style = MaterialTheme.typography.labelSmall, fontSize = 8.sp, color = TextMuted)
            }
        }

        // Right: Master Processing Suite
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Top LCD Meter Readout + Resettable CLIP lamp + Stereo Correlation + Export WAV
            var clipLatched by remember { mutableStateOf(false) }
            LaunchedEffect(peakDb) {
                if (peakDb > -0.3f) clipLatched = true
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF2E343B))
                    .border(1.dp, Color(0xFF4E5965))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MasterLcdBox("PEAK", String.format("%.1f dB", peakDb.coerceAtLeast(-60f)), if (peakDb > -0.5f || clipLatched) AccentRed else LcdText)
                // Resettable latched CLIP lamp
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (clipLatched) Color(0xFF6B1518) else Color(0xFF1D2228))
                        .border(1.dp, if (clipLatched) AccentRed else Color(0xFF45505C), RoundedCornerShape(4.dp))
                        .clickable { clipLatched = false }
                        .padding(horizontal = 7.dp)
                        .testTag("master_clip_lamp"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (clipLatched) "CLIP!" else "SAFE",
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (clipLatched) Color(0xFFFFD0CE) else AccentGreen
                    )
                }
                MasterLcdBox("RMS", String.format("%.1f dB", rmsDb.coerceAtLeast(-60f)), LcdText)
                MasterLcdBox("LIMIT GR", String.format("%.1f dB", meters.masterGrDb), AccentAmber)
                StereoCorrelationMeter(
                    correlation = meters.correlation,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .height(44.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (state.isExporting) Color(0xFF3D3D3D) else AccentAmber)
                        .border(1.dp, if (state.isExporting) BevelBorder else Color(0xFFFFCA8A), RoundedCornerShape(4.dp))
                        .clickable(enabled = !state.isExporting, onClick = onExportWav)
                        .padding(horizontal = 14.dp)
                        .testTag("export_wav_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.isExporting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = AccentAmber)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.FileDownload, contentDescription = "Export Audio", tint = ChassisDeep, modifier = Modifier.size(18.dp))
                            Text("EXPORT", style = MaterialTheme.typography.titleSmall, fontSize = 11.sp, color = ChassisDeep, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // BandLab-style One-Tap Auto Master Profile Bar (Audio Evolution matte dark + amber!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF2A3037))
                    .border(1.dp, Color(0xFF4E5965))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "AUTO MASTER:",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    color = AccentAmber,
                    fontWeight = FontWeight.Bold
                )
                MasterProfile.entries.forEach { prof ->
                    val sel = state.activeMasterProfile == prof
                    Box(
                        modifier = Modifier
                            .height(26.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (sel) AccentAmber else Color(0xFF38414A))
                            .border(1.dp, if (sel) Color(0xFFFFCA8A) else Color(0xFF4E5965), RoundedCornerShape(3.dp))
                            .clickable { onAutoMaster(prof) }
                            .padding(horizontal = 10.dp)
                            .testTag("auto_master_${prof.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = prof.label,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (sel) ChassisDeep else TextPrimary
                        )
                    }
                }
                Spacer(Modifier.width(4.dp))
                // Master A/B Compare & Bypass (before / after mastering audition)
                var masterBypassed by remember { mutableStateOf(false) }
                var savedActiveMaster by remember { mutableStateOf<MasterParams?>(null) }
                var masterSlotB by remember { mutableStateOf(false) }
                var masterSnapA by remember { mutableStateOf<MasterParams?>(null) }
                var masterSnapB by remember { mutableStateOf<MasterParams?>(null) }
                Row(
                    modifier = Modifier
                        .height(26.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF1A1E24))
                        .border(0.9.dp, Color(0xFF4E5965), RoundedCornerShape(4.dp))
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (!masterSlotB) AccentAmber else Color.Transparent)
                            .clickable {
                                if (masterSlotB) {
                                    masterSnapB = m
                                    val next = masterSnapA ?: m
                                    masterSlotB = false
                                    masterBypassed = false
                                    onUpdateMaster { next }
                                }
                            }
                            .padding(horizontal = 7.dp)
                            .testTag("master_ab_a"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("A", fontFamily = JetBrainsMonoFont, fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold, color = if (!masterSlotB) ChassisDeep else TextSecondary)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (masterSlotB) AccentCyan else Color.Transparent)
                            .clickable {
                                if (!masterSlotB) {
                                    masterSnapA = m
                                    val next = masterSnapB ?: m
                                    masterSlotB = true
                                    masterBypassed = false
                                    onUpdateMaster { next }
                                }
                            }
                            .padding(horizontal = 7.dp)
                            .testTag("master_ab_b"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("B", fontFamily = JetBrainsMonoFont, fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold, color = if (masterSlotB) ChassisDeep else TextSecondary)
                    }
                }
                Box(
                    modifier = Modifier
                        .height(26.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (masterBypassed) AccentRed else Color(0xFF38414A))
                        .border(0.9.dp, if (masterBypassed) Color(0xFFFF9A96) else Color(0xFF4E5965), RoundedCornerShape(4.dp))
                        .clickable {
                            if (!masterBypassed) {
                                savedActiveMaster = m
                                masterBypassed = true
                                onUpdateMaster {
                                    MasterParams(gain = m.gain)
                                }
                            } else {
                                val restore = savedActiveMaster ?: m
                                masterBypassed = false
                                onUpdateMaster { restore }
                            }
                        }
                        .padding(horizontal = 9.dp)
                        .testTag("master_bypass_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (masterBypassed) "BYPASSED" else "BYPASS",
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }

            // Streaming / Club Loudness Target (LUFS) & 1-Tap MATCH Strip
            val lufsTargets = remember {
                listOf(
                    "Spotify" to -14f,
                    "YouTube" to -14f,
                    "Apple" to -16f,
                    "Radio" to -11f,
                    "Club" to -9f
                )
            }
            var selectedTargetIdx by remember { mutableStateOf(0) }
            val (targetName, targetLufsVal) = lufsTargets[selectedTargetIdx]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1F252C))
                    .border(1.dp, Color(0xFF3E4B59))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "TARGET LUFS:",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 8.5.sp,
                    color = AccentCyan,
                    fontWeight = FontWeight.ExtraBold
                )
                lufsTargets.forEachIndexed { idx, (label, lufs) ->
                    val sel = selectedTargetIdx == idx
                    Box(
                        modifier = Modifier
                            .height(24.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (sel) Color(0xFF194B5E) else Color(0xFF2B323A))
                            .border(0.9.dp, if (sel) AccentCyan else Color(0xFF45515E), RoundedCornerShape(4.dp))
                            .clickable { selectedTargetIdx = idx }
                            .padding(horizontal = 8.dp)
                            .testTag("lufs_target_${label.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$label (${lufs.toInt()})",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (sel) Color(0xFFE0FAFF) else TextSecondary
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .height(24.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            Brush.horizontalGradient(listOf(AccentGoldBright, AccentAmber))
                        )
                        .clickable { onMatchLoudness(targetLufsVal, targetName) }
                        .padding(horizontal = 12.dp)
                        .testTag("lufs_match_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "MATCH",
                        fontSize = 8.8.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF1A1206)
                    )
                }
                Text(
                    text = String.format("NOW: %.1f dB", (rmsDb - 0.7f).coerceAtLeast(-60f)),
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = AccentGoldBright
                )
            }

            // Middle: Master 4-Band EQ Curve + Live Stereo Spectrum & Phase Monitor
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EqCurveDisplay(
                    bands = masterBands,
                    accentColor = AccentCyan,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                MasterStereoSpectrumMonitor(
                    peakL = meters.masterPeakL,
                    peakR = meters.masterPeakR,
                    rmsL = meters.masterRmsL,
                    rmsR = meters.masterRmsR,
                    correlation = meters.correlation,
                    modifier = Modifier.width(178.dp).fillMaxHeight()
                )
            }

            // Bottom: Master EQ + Brickwall Limiter + Stereo Width Knobs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF32383F))
                    .border(1.dp, Color(0xFF3E3E3E))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RotaryKnob("EQ Low", m.eqLowDb, -10f..10f, 0.5f, { v -> onUpdateMaster { it.copy(eqLowDb = v) } }, AccentCyan, 46.dp, String.format("%+.1fdB", m.eqLowDb), bipolar = true)
                RotaryKnob("LowMid", m.eqLowMidDb, -10f..10f, 0f, { v -> onUpdateMaster { it.copy(eqLowMidDb = v) } }, AccentCyan, 46.dp, String.format("%+.1fdB", m.eqLowMidDb), bipolar = true)
                RotaryKnob("HiMid", m.eqHighMidDb, -10f..10f, 0.5f, { v -> onUpdateMaster { it.copy(eqHighMidDb = v) } }, AccentCyan, 46.dp, String.format("%+.1fdB", m.eqHighMidDb), bipolar = true)
                RotaryKnob("EQ High", m.eqHighDb, -10f..10f, 1f, { v -> onUpdateMaster { it.copy(eqHighDb = v) } }, AccentCyan, 46.dp, String.format("%+.1fdB", m.eqHighDb), bipolar = true)
                Box(Modifier.width(1.dp).height(46.dp).background(BevelBorder))
                RotaryKnob("Lim Thr", m.limiterThresholdDb, -18f..0f, -2.5f, { v -> onUpdateMaster { it.copy(limiterThresholdDb = v) } }, AccentRed, 46.dp, String.format("%.1fdB", m.limiterThresholdDb))
                RotaryKnob("Ceiling", m.limiterCeilingDb, -4f..0f, -0.3f, { v -> onUpdateMaster { it.copy(limiterCeilingDb = v) } }, AccentRed, 46.dp, String.format("%.1fdB", m.limiterCeilingDb))
                RotaryKnob("Release", m.limiterReleaseMs, 15f..300f, 90f, { v -> onUpdateMaster { it.copy(limiterReleaseMs = v) } }, AccentAmber, 46.dp, "${m.limiterReleaseMs.toInt()}ms")
                Box(Modifier.width(1.dp).height(46.dp).background(BevelBorder))
                RotaryKnob("Width", m.stereoWidth, 0f..2f, 1.15f, { v -> onUpdateMaster { it.copy(stereoWidth = v) } }, AccentAmber, 46.dp, "${(m.stereoWidth * 100).toInt()}%")
            }
        }
    }
    }
}

@Composable
private fun MasterLcdBox(label: String, value: String, valueColor: Color) {
    Column(
        modifier = Modifier
            .width(86.dp)
            .background(LcdScreenBg)
            .border(0.9.dp, Color(0xFF4E5965))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, fontSize = 8.sp, color = TextMuted)
        Text(value, style = MaterialTheme.typography.labelMedium, fontSize = 11.sp, color = valueColor, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun MasterStereoSpectrumMonitor(
    peakL: Float,
    peakR: Float,
    rmsL: Float,
    rmsR: Float,
    correlation: Float,
    modifier: Modifier = Modifier
) {
    var phase by remember { mutableFloatStateOf(0f) }
    val energy = ((peakL + peakR) * 0.5f).coerceIn(0f, 1.2f)
    LaunchedEffect(energy > 0.005f) {
        if (energy > 0.005f) {
            while (true) {
                phase += 0.34f
                delay(42L)
            }
        }
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF0E131A))
            .border(1.dp, Color(0xFF3E4B5A), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("master_spectrum_monitor"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "SPECTRUM L/R",
                fontFamily = JetBrainsMonoFont,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = AccentCyan
            )
            Text(
                String.format("Φ %+.2f", correlation.coerceIn(-1f, 1f)),
                fontFamily = JetBrainsMonoFont,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (correlation >= 0f) AccentAmber else AccentRed
            )
        }

        Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
            val barCount = 20
            val gap = 3.dp.toPx()
            val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
            val midY = size.height * 0.5f

            // Subtle center line & horizontal grid
            drawLine(
                color = Color(0x28475C72),
                start = Offset(0f, midY),
                end = Offset(size.width, midY),
                strokeWidth = 1f
            )

            for (i in 0 until barCount) {
                val frac = i.toFloat() / (barCount - 1).coerceAtLeast(1)
                val x = i * (barW + gap)
                val tilt = 1f - 0.35f * frac
                val rippleL = 0.72f + 0.28f * sin(phase + i * 0.73f)
                val rippleR = 0.72f + 0.28f * sin(phase * 1.13f + i * 0.91f + 1.2f)
                val ampL = ((rmsL * 0.65f + peakL * 0.55f) * tilt * rippleL).coerceIn(0.03f, 1f)
                val ampR = ((rmsR * 0.65f + peakR * 0.55f) * tilt * rippleR).coerceIn(0.03f, 1f)

                val hL = ((midY - 3f) * ampL).coerceAtLeast(0f)
                val hR = ((midY - 3f) * ampR).coerceAtLeast(0f)
                val colorL = if (ampL > 0.85f) AccentRed else if (frac > 0.6f) AccentCyan else AccentAmber
                val colorR = if (ampR > 0.85f) AccentRed else if (frac > 0.6f) AccentCyan else AccentAmber

                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(colorL, colorL.copy(alpha = 0.35f)),
                        startY = midY - hL,
                        endY = midY
                    ),
                    topLeft = Offset(x, midY - hL),
                    size = Size(barW, hL),
                    cornerRadius = CornerRadius(2f, 2f)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(colorR.copy(alpha = 0.35f), colorR),
                        startY = midY,
                        endY = midY + hR
                    ),
                    topLeft = Offset(x, midY + 1f),
                    size = Size(barW, hR),
                    cornerRadius = CornerRadius(2f, 2f)
                )
            }
        }

        // Stereo correlation rail
        val corrNorm = ((correlation.coerceIn(-1f, 1f) + 1f) * 0.5f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFF1A222C))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerX = size.width * 0.5f
                val targetX = size.width * corrNorm
                val left = minOf(centerX, targetX)
                val w = abs(targetX - centerX).coerceAtLeast(3f)
                drawRoundRect(
                    color = if (correlation >= 0f) Color(0xFF5AD78A) else AccentRed,
                    topLeft = Offset(left, 0f),
                    size = Size(w, size.height),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                drawLine(Color.White.copy(alpha = 0.55f), Offset(centerX, 0f), Offset(centerX, size.height), 1f)
            }
        }
    }
}
