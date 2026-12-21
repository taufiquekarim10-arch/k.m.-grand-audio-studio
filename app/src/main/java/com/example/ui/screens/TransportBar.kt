package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import com.example.audio.StudioTab
import com.example.audio.StudioUiState
import com.example.ui.theme.*
import kotlin.math.floor

@Composable
fun TransportBar(
    state: StudioUiState,
    onRtz: () -> Unit,
    onTogglePlay: () -> Unit,
    onToggleRecord: () -> Unit,
    onToggleMonitor: () -> Unit,
    onToggleMetronome: () -> Unit,
    onBpmDelta: (Int) -> Unit,
    onSelectTab: (StudioTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalSec = state.playheadSec.coerceAtLeast(0.0)
    val mins = floor(totalSec / 60.0).toInt()
    val secs = floor(totalSec % 60.0).toInt()
    val centi = ((totalSec - floor(totalSec)) * 100.0).toInt()
    val beatsPerSec = state.bpm / 60.0
    val totalBeats = totalSec * beatsPerSec
    val bar = (totalBeats / 4.0).toInt() + 1
    val beat = (totalBeats % 4.0).toInt() + 1

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF1A222B), ConsoleBase))
            )
            .border(width = 1.dp, color = BevelBorder)
    ) {
        // Upper hardware strip: Brand + LCD Timecode + BPM / CLK + Transport buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // LCD Timecode Readout
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(LcdScreenBg)
                    .border(1.dp, BevelBorder, RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .testTag("lcd_timecode"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = String.format("%02d:%02d.%02d", mins, secs, centi),
                    style = MaterialTheme.typography.displaySmall,
                    fontSize = 16.sp,
                    color = if (state.isRecording) AccentRed else LcdText
                )
                Text(
                    text = "BAR $bar.$beat  •  ${state.bpm} BPM",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 8.5.sp,
                    color = AccentAmber
                )
            }

            // Metronome CLK + BPM stepper
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(ModuleSurface)
                    .border(1.dp, BevelBorder, RoundedCornerShape(6.dp))
                    .padding(horizontal = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (state.metronomeEnabled) AccentAmber else ModuleRaised)
                        .clickable(onClick = onToggleMetronome)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("metronome_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.action_metronome),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (state.metronomeEnabled) ChassisDeep else TextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = { onBpmDelta(-1) },
                    modifier = Modifier.testTag("bpm_minus_button")
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = "Decrease BPM", tint = TextPrimary, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = { onBpmDelta(1) },
                    modifier = Modifier.testTag("bpm_plus_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Increase BPM", tint = TextPrimary, modifier = Modifier.size(18.dp))
                }
            }

            // Transport buttons: RTZ, Play/Pause, Record, Monitor
            IconButton(
                onClick = onRtz,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(ModuleRaised)
                    .testTag("rtz_button")
            ) {
                Icon(
                    Icons.Filled.SkipPrevious,
                    contentDescription = stringResource(R.string.action_rtz),
                    tint = TextPrimary
                )
            }

            IconButton(
                onClick = onTogglePlay,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (state.isPlaying) AccentGreen else ModuleRaised)
                    .testTag("play_pause_button")
            ) {
                Icon(
                    if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (state.isPlaying) stringResource(R.string.action_pause) else stringResource(R.string.action_play),
                    tint = if (state.isPlaying) ChassisDeep else AccentGreen
                )
            }

            IconButton(
                onClick = onToggleRecord,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (state.isRecording) AccentRed else ModuleRaised)
                    .testTag("record_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (state.isRecording) ChassisDeep else AccentRed)
                )
            }

            IconButton(
                onClick = onToggleMonitor,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (state.isMonitoring) AccentCyan else ModuleRaised)
                    .testTag("monitor_button")
            ) {
                Icon(
                    Icons.Filled.Headphones,
                    contentDescription = stringResource(R.string.action_monitor),
                    tint = if (state.isMonitoring) ChassisDeep else TextSecondary
                )
            }
        }

        // Bottom strip of transport: Arrange | Mixer | FX | Master Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ChassisDeep)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "GRAND AUDIO",
                style = MaterialTheme.typography.labelMedium,
                color = AccentCyan,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.width(2.dp))
            StudioTab.entries.forEach { tab ->
                val selected = state.activeTab == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) AccentCyan else ModuleSurface)
                        .border(
                            1.dp,
                            if (selected) AccentCyan else BevelBorder,
                            RoundedCornerShape(6.dp)
                        )
                        .clickable { onSelectTab(tab) }
                        .testTag("tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 11.5.sp,
                        color = if (selected) ChassisDeep else TextPrimary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun Color(hex: Long) = androidx.compose.ui.graphics.Color(hex)
