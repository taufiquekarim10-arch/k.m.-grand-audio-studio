package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MasterView(
    state: StudioUiState,
    onUpdateMaster: ((MasterParams) -> MasterParams) -> Unit,
    onExportWav: () -> Unit,
    modifier: Modifier = Modifier
) {
    val m = state.master
    val meters = state.meters
    val masterBands = listOf(
        EqBand(110f, m.eqLowDb, 0.8f, FilterType.LOW_SHELF),
        EqBand(420f, m.eqLowMidDb, 1.1f, FilterType.PEAK),
        EqBand(2400f, m.eqHighMidDb, 1.2f, FilterType.PEAK),
        EqBand(8500f, m.eqHighDb, 0.8f, FilterType.HIGH_SHELF)
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ChassisDeep)
            .verticalScroll(rememberScrollState())
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Master Metering Bridge (Peak, RMS, GR, Phase Correlation)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.verticalGradient(listOf(ModuleSurface, ConsoleBase)))
                .border(1.5.dp, AccentAmber.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Dual L/R Peak+RMS vertical meters
            Row(
                modifier = Modifier.height(110.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                VerticalLedMeter(meters.masterPeakL, meters.masterRmsL, segments = 18, modifier = Modifier.width(14.dp).fillMaxHeight())
                VerticalLedMeter(meters.masterPeakR, meters.masterRmsR, segments = 18, modifier = Modifier.width(14.dp).fillMaxHeight())
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "MASTERING SUITE",
                    style = MaterialTheme.typography.titleLarge,
                    fontSize = 16.sp,
                    color = AccentAmber
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MeterReadout("PEAK L/R", "${fmtDb(maxOf(meters.masterPeakL, meters.masterPeakR))} dB", if (maxOf(meters.masterPeakL, meters.masterPeakR) > 0.96f) AccentRed else LcdText)
                    MeterReadout("RMS", "${fmtDb(maxOf(meters.masterRmsL, meters.masterRmsR))} dB", AccentGreen)
                    MeterReadout("GR", "${String.format("%.1f", meters.masterGrDb)} dB", if (meters.masterGrDb < -0.5f) AccentAmber else TextSecondary)
                }
                StereoCorrelationMeter(correlation = meters.correlation, modifier = Modifier.fillMaxWidth())
            }
        }

        // Master 4-Band EQ Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.verticalGradient(listOf(ModuleSurface, ConsoleBase)))
                .border(1.dp, BevelBorder, RoundedCornerShape(10.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "MASTER 4-BAND EQ",
                style = MaterialTheme.typography.titleMedium,
                color = AccentCyan
            )
            EqCurveDisplay(
                bands = masterBands,
                accentColor = AccentCyan,
                modifier = Modifier.fillMaxWidth().height(125.dp)
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RotaryKnob("LOW 110", m.eqLowDb, -10f..10f, 0f, { v -> onUpdateMaster { it.copy(eqLowDb = v) } }, AccentCyan, bipolar = true, valueText = String.format("%+.1fdB", m.eqLowDb))
                RotaryKnob("L-MID 420", m.eqLowMidDb, -10f..10f, 0f, { v -> onUpdateMaster { it.copy(eqLowMidDb = v) } }, AccentCyan, bipolar = true, valueText = String.format("%+.1fdB", m.eqLowMidDb))
                RotaryKnob("H-MID 2.4k", m.eqHighMidDb, -10f..10f, 0f, { v -> onUpdateMaster { it.copy(eqHighMidDb = v) } }, AccentCyan, bipolar = true, valueText = String.format("%+.1fdB", m.eqHighMidDb))
                RotaryKnob("AIR 8.5k", m.eqHighDb, -10f..10f, 0f, { v -> onUpdateMaster { it.copy(eqHighDb = v) } }, AccentCyan, bipolar = true, valueText = String.format("%+.1fdB", m.eqHighDb))
            }
        }

        // Master Brickwall Limiter + Stereo Width
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.verticalGradient(listOf(ModuleSurface, ConsoleBase)))
                .border(1.dp, BevelBorder, RoundedCornerShape(10.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "BRICKWALL LIMITER & STEREO IMAGER",
                style = MaterialTheme.typography.titleMedium,
                color = AccentAmber
            )
            HorizontalLedBar(
                level = (abs(meters.masterGrDb) / 12f).coerceIn(0f, 1f),
                segments = 18,
                invertedColor = AccentAmber,
                modifier = Modifier.fillMaxWidth().height(10.dp)
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RotaryKnob("THRESH", m.limiterThresholdDb, -14f..0f, -2.5f, { v -> onUpdateMaster { it.copy(limiterThresholdDb = v) } }, AccentAmber, valueText = String.format("%.1fdB", m.limiterThresholdDb))
                RotaryKnob("CEILING", m.limiterCeilingDb, -3f..0f, -0.3f, { v -> onUpdateMaster { it.copy(limiterCeilingDb = v) } }, AccentRed, valueText = String.format("%.1fdB", m.limiterCeilingDb))
                RotaryKnob("RELEASE", m.limiterReleaseMs, 15f..350f, 90f, { v -> onUpdateMaster { it.copy(limiterReleaseMs = v) } }, AccentGreen, valueText = "${m.limiterReleaseMs.toInt()}ms")
                RotaryKnob("WIDTH", m.stereoWidth, 0f..2f, 1.15f, { v -> onUpdateMaster { it.copy(stereoWidth = v) } }, AccentViolet, valueText = "${(m.stereoWidth * 100).toInt()}%")
                RotaryKnob("OUT GAIN", m.gain, 0f..1.25f, 0.85f, { v -> onUpdateMaster { it.copy(gain = v) } }, AccentCyan, valueText = "${(m.gain * 100).toInt()}%")
            }
        }

        // Real WAV Export Button
        Button(
            onClick = onExportWav,
            enabled = !state.isExporting,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("export_wav_button"),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AccentAmber,
                contentColor = ChassisDeep
            )
        ) {
            if (state.isExporting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = ChassisDeep,
                    strokeWidth = 2.5.dp
                )
                Spacer(Modifier.width(10.dp))
                Text("RENDERING 44.1kHz WAV...", fontWeight = FontWeight.Bold)
            } else {
                Icon(Icons.Filled.Download, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_export_wav) + "  (16-bit Stereo)", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun MeterReadout(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(LcdScreenBg)
            .border(1.dp, GridLineMajor, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(value, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.Bold)
    }
}

private fun fmtDb(lin: Float): String {
    val db = DspMath.linToDb(lin)
    return if (db <= -60f) "-∞" else String.format("%+.1f", db)
}
