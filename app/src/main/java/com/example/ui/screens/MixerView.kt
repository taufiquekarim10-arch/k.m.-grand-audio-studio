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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.DspMath
import com.example.audio.MasterParams
import com.example.audio.StudioTrack
import com.example.audio.StudioUiState
import com.example.ui.components.HardwarePillButton
import com.example.ui.components.RotaryKnob
import com.example.ui.components.VerticalHardwareFader
import com.example.ui.components.VerticalLedMeter
import com.example.ui.theme.*
import kotlin.math.abs

@Composable
fun MixerView(
    state: StudioUiState,
    onSelectTrack: (String) -> Unit,
    onOpenTrackFx: (String) -> Unit,
    onUpdateTrack: (String, (StudioTrack) -> StudioTrack) -> Unit,
    onCycleRouting: (String) -> Unit,
    onUpdateMaster: ((MasterParams) -> MasterParams) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .background(ChassisDeep)
            .padding(vertical = 4.dp)
    ) {
        // Scrollable Channel Strips
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .horizontalScroll(rememberScrollState())
                .padding(start = 6.dp, end = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            state.tracks.forEach { track ->
                ChannelStrip(
                    track = track,
                    isSelected = track.id == state.selectedTrackId,
                    peakLevel = state.meters.trackPeaks[track.id] ?: 0f,
                    onSelect = { onSelectTrack(track.id) },
                    onOpenFx = { onOpenTrackFx(track.id) },
                    onCycleRouting = { onCycleRouting(track.id) },
                    onUpdate = { transform -> onUpdateTrack(track.id, transform) }
                )
            }
        }

        // Fixed Master Strip pinned on the right
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(106.dp)
                .padding(end = 6.dp, start = 2.dp)
        ) {
            MasterChannelStrip(
                master = state.master,
                peakL = state.meters.masterPeakL,
                peakR = state.meters.masterPeakR,
                rmsL = state.meters.masterRmsL,
                rmsR = state.meters.masterRmsR,
                grDb = state.meters.masterGrDb,
                onUpdateMaster = onUpdateMaster
            )
        }
    }
}

@Composable
private fun ChannelStrip(
    track: StudioTrack,
    isSelected: Boolean,
    peakLevel: Float,
    onSelect: () -> Unit,
    onOpenFx: () -> Unit,
    onCycleRouting: () -> Unit,
    onUpdate: ((StudioTrack) -> StudioTrack) -> Unit
) {
    val trackColor = Color(track.colorHex)
    val dbText = if (track.volume <= 0.005f) "-∞" else String.format("%+.1f", DspMath.linToDb(track.volume / 0.85f))

    Column(
        modifier = Modifier
            .width(116.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(8.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        if (isSelected) ModuleRaised else StripSurface,
                        ConsoleBase
                    )
                )
            )
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) trackColor else BevelBorder,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onSelect)
            .padding(horizontal = 4.dp, vertical = 5.dp)
            .testTag("mixer_strip_${track.name.lowercase().replace(' ', '_')}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Color top cap & track name
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(trackColor)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = track.name,
            style = MaterialTheme.typography.titleSmall,
            fontSize = 11.sp,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // FX Insert count button + Routing Bus selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val fxCount = track.fx.activeCount()
            HardwarePillButton(
                label = if (fxCount > 0) "FX$fxCount" else "FX",
                active = fxCount > 0,
                activeColor = AccentCyan,
                onClick = onOpenFx,
                visualWidth = 36.dp,
                visualHeight = 22.dp
            )
            HardwarePillButton(
                label = track.routing.label,
                active = track.routing != com.example.audio.RoutingBus.MST,
                activeColor = AccentAmber,
                onClick = onCycleRouting,
                visualWidth = 36.dp,
                visualHeight = 22.dp
            )
        }

        // Send A (Reverb) & Send B (Delay) Knobs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            RotaryKnob(
                label = "REV",
                value = track.sendReverb,
                onValueChange = { v -> onUpdate { it.copy(sendReverb = v) } },
                accentColor = AccentCyan,
                knobSize = 34.dp,
                valueText = "${(track.sendReverb * 100).toInt()}%",
                modifier = Modifier.weight(1f)
            )
            RotaryKnob(
                label = "DLY",
                value = track.sendDelay,
                onValueChange = { v -> onUpdate { it.copy(sendDelay = v) } },
                accentColor = AccentAmber,
                knobSize = 34.dp,
                valueText = "${(track.sendDelay * 100).toInt()}%",
                modifier = Modifier.weight(1f)
            )
        }

        // Bipolar Pan Knob
        RotaryKnob(
            label = "PAN",
            value = track.pan,
            valueRange = -1f..1f,
            defaultValue = 0f,
            bipolar = true,
            onValueChange = { p -> onUpdate { it.copy(pan = p) } },
            accentColor = trackColor,
            knobSize = 36.dp,
            valueText = when {
                abs(track.pan) < 0.04f -> "C"
                track.pan < 0f -> "L${(-track.pan * 100).toInt()}"
                else -> "R${(track.pan * 100).toInt()}"
            }
        )

        // M / S / R Buttons (clean non-overlapping 48dp targets)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            HardwarePillButton("M", track.muted, AccentRed, { onUpdate { it.copy(muted = !it.muted) } }, visualWidth = 42.dp, visualHeight = 22.dp, modifier = Modifier.weight(1f))
            HardwarePillButton("S", track.solo, AccentSolo, { onUpdate { it.copy(solo = !it.solo) } }, visualWidth = 42.dp, visualHeight = 22.dp, modifier = Modifier.weight(1f))
        }
        HardwarePillButton("REC", track.armed, AccentRed, { onUpdate { it.copy(armed = !it.armed) } }, visualWidth = 88.dp, visualHeight = 22.dp)

        // Tall Vertical Hardware Fader + LED Peak Meter
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            VerticalHardwareFader(
                value = track.volume,
                onValueChange = { v -> onUpdate { it.copy(volume = v) } },
                accentColor = trackColor,
                modifier = Modifier
                    .width(48.dp)
                    .fillMaxHeight()
            )
            Spacer(Modifier.width(4.dp))
            VerticalLedMeter(
                level = peakLevel,
                segments = 20,
                modifier = Modifier
                    .width(12.dp)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp)
            )
        }

        // dB readout pill
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(LcdScreenBg)
                .padding(vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$dbText dB",
                style = MaterialTheme.typography.labelSmall,
                color = if (peakLevel > 0.96f) AccentRed else LcdText
            )
        }
    }
}

@Composable
private fun MasterChannelStrip(
    master: MasterParams,
    peakL: Float,
    peakR: Float,
    rmsL: Float,
    rmsR: Float,
    grDb: Float,
    onUpdateMaster: ((MasterParams) -> MasterParams) -> Unit
) {
    val dbText = if (master.gain <= 0.005f) "-∞" else String.format("%+.1f", DspMath.linToDb(master.gain / 0.85f))
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(8.dp))
            .background(
                Brush.verticalGradient(listOf(Color(0xFF28241C), ConsoleBase))
            )
            .border(1.5.dp, AccentAmber, RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 5.dp)
            .testTag("mixer_master_strip"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(AccentAmber)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = "MASTER",
            style = MaterialTheme.typography.labelLarge,
            color = AccentAmber,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "OUT 1-2",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        Spacer(Modifier.height(6.dp))
        RotaryKnob(
            label = "WIDTH",
            value = master.stereoWidth,
            valueRange = 0f..2f,
            defaultValue = 1.0f,
            onValueChange = { w -> onUpdateMaster { it.copy(stereoWidth = w) } },
            accentColor = AccentAmber,
            knobSize = 38.dp,
            valueText = "${(master.stereoWidth * 100).toInt()}%"
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(LcdScreenBg)
                .padding(vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "GR ${String.format("%.1f", grDb)}",
                style = MaterialTheme.typography.labelSmall,
                color = if (grDb < -0.5f) AccentAmber else AccentGreen
            )
        }

        // Stereo fader + dual L/R segmented LED meters
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            VerticalHardwareFader(
                value = master.gain,
                onValueChange = { g -> onUpdateMaster { it.copy(gain = g) } },
                accentColor = AccentAmber,
                modifier = Modifier
                    .width(48.dp)
                    .fillMaxHeight()
            )
            Spacer(Modifier.width(4.dp))
            VerticalLedMeter(
                level = peakL,
                rms = rmsL,
                segments = 22,
                modifier = Modifier
                    .width(10.dp)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp)
            )
            Spacer(Modifier.width(3.dp))
            VerticalLedMeter(
                level = peakR,
                rms = rmsR,
                segments = 22,
                modifier = Modifier
                    .width(10.dp)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(LcdScreenBg)
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$dbText dB",
                style = MaterialTheme.typography.labelMedium,
                color = if (peakL > 0.96f || peakR > 0.96f) AccentRed else AccentAmber
            )
        }
    }
}
