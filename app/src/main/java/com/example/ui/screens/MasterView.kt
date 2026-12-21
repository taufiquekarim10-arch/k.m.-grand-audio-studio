package com.example.ui.screens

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
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlin.math.log10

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

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF1A1A1A))
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Left: Master Output Fader + Dual L/R Lime-Green LED Meters
        Row(
            modifier = Modifier
                .width(168.dp)
                .fillMaxHeight()
                .background(Color(0xFF2B2B2B))
                .border(1.dp, BevelDark)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("MASTER", style = MaterialTheme.typography.titleSmall, color = AccentAmber, fontWeight = FontWeight.Bold)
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
                Text(String.format("%+.1f dB", gainDb), style = MaterialTheme.typography.labelMedium, color = LcdText, fontSize = 10.sp)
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
            // Top LCD Meter Readout + Stereo Correlation + Export WAV
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF262626))
                    .border(1.dp, Color(0xFF3E3E3E))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MasterLcdBox("PEAK", String.format("%.1f dB", peakDb.coerceAtLeast(-60f)), if (peakDb > -0.5f) AccentRed else LcdText)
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
                            Icon(Icons.Filled.FileDownload, contentDescription = "Export WAV", tint = ChassisDeep, modifier = Modifier.size(18.dp))
                            Text("EXPORT WAV", style = MaterialTheme.typography.titleSmall, fontSize = 11.sp, color = ChassisDeep, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // BandLab-style One-Tap Auto Master Profile Bar (Audio Evolution matte dark + amber!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF232323))
                    .border(1.dp, Color(0xFF3E3E3E))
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
                            .background(if (sel) AccentAmber else Color(0xFF333333))
                            .border(1.dp, if (sel) Color(0xFFFFCA8A) else Color(0xFF141414), RoundedCornerShape(3.dp))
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
            }

            // Middle: Master 4-Band EQ Curve
            EqCurveDisplay(
                bands = masterBands,
                accentColor = AccentCyan,
                modifier = Modifier.fillMaxWidth().weight(1f)
            )

            // Bottom: Master EQ + Brickwall Limiter + Stereo Width Knobs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF2B2B2B))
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

@Composable
private fun MasterLcdBox(label: String, value: String, valueColor: Color) {
    Column(
        modifier = Modifier
            .width(86.dp)
            .background(LcdScreenBg)
            .border(1.dp, Color(0xFF3E3E3E))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, fontSize = 8.sp, color = TextMuted)
        Text(value, style = MaterialTheme.typography.labelMedium, fontSize = 11.sp, color = valueColor, fontWeight = FontWeight.Bold)
    }
}
