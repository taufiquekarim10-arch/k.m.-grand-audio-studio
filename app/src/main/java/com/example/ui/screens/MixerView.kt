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
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.components.HardwarePillButton
import com.example.ui.components.HorizontalGrooveSlider
import com.example.ui.components.VerticalHardwareFader
import com.example.ui.components.VerticalLedMeter
import com.example.ui.theme.*

/**
 * Exact replica of Audio Evolution Mobile Console Mixer (Image 5):
 * Every channel strip flips across 3 pages via the 3-dot indicator at the bottom!
 *   Page 0: Track name, M/S, O (Arm), PAN horizontal slider, 3D Silver Fader + LED Peak Meter
 *   Page 1: INSERTS slots (Power + FX button) + HIGH / MID / MID Freq / LOW horizontal sliders
 *   Page 2: Routing (`Mono 1` / `Master`) + Send A (Reverb) & Send B (Delay) horizontal sliders
 */
@Composable
fun MixerView(
    state: StudioUiState,
    onSelectTrack: (String) -> Unit,
    onOpenTrackFx: (String) -> Unit,
    onToggleFx: (FxType, String) -> Unit,
    onUpdateTrack: (String, (StudioTrack) -> StudioTrack) -> Unit,
    onCycleMixerPage: (String) -> Unit,
    onCycleRouting: (String) -> Unit,
    onUpdateMaster: ((MasterParams) -> MasterParams) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF1A1A1A))
    ) {
        // Scrollable tall channel strips
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            state.tracks.forEach { track ->
                AeMixerChannelStrip(
                    track = track,
                    isSelected = track.id == state.selectedTrackId,
                    peakLevel = state.meters.trackPeaks[track.id] ?: 0f,
                    onSelect = { onSelectTrack(track.id) },
                    onOpenFx = { onOpenTrackFx(track.id) },
                    onToggleFx = { fxType -> onToggleFx(fxType, track.id) },
                    onCyclePage = { onCycleMixerPage(track.id) },
                    onCycleRouting = { onCycleRouting(track.id) },
                    onUpdate = { transform -> onUpdateTrack(track.id, transform) }
                )
            }
        }

        // Fixed Master strip on right
        MasterAeStrip(
            master = state.master,
            peakL = state.meters.masterPeakL,
            peakR = state.meters.masterPeakR,
            rmsL = state.meters.masterRmsL,
            rmsR = state.meters.masterRmsR,
            onUpdateMaster = onUpdateMaster
        )
    }
}

@Composable
private fun AeMixerChannelStrip(
    track: StudioTrack,
    isSelected: Boolean,
    peakLevel: Float,
    onSelect: () -> Unit,
    onOpenFx: () -> Unit,
    onToggleFx: (FxType) -> Unit,
    onCyclePage: () -> Unit,
    onCycleRouting: () -> Unit,
    onUpdate: ((StudioTrack) -> StudioTrack) -> Unit
) {
    Column(
        modifier = Modifier
            .width(126.dp)
            .fillMaxHeight()
            .background(if (isSelected) Color(0xFF333333) else Color(0xFF2B2B2B))
            .border(width = 1.dp, color = Color(0xFF141414))
            .clickable(onClick = onSelect)
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag("mixer_strip_${track.name.lowercase().replace(' ', '_')}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = track.name,
            style = MaterialTheme.typography.titleMedium,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(6.dp))

        when (track.mixerPage % 3) {
            0 -> {
                // Page 0: Classic Mixer (Image 5: Kick, Snare, Bass, Organ, Rhodes)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    HardwarePillButton("M", track.muted, AccentRed, { onUpdate { it.copy(muted = !it.muted) } }, visualWidth = 52.dp, visualHeight = 32.dp, modifier = Modifier.weight(1f))
                    HardwarePillButton("S", track.solo, AccentAmber, { onUpdate { it.copy(solo = !it.solo) } }, visualWidth = 52.dp, visualHeight = 32.dp, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (track.armed) AccentRed.copy(alpha = 0.25f) else Color(0xFF353535))
                        .border(1.dp, if (track.armed) AccentRed else Color(0xFF141414), RoundedCornerShape(4.dp))
                        .clickable { onUpdate { it.copy(armed = !it.armed) } },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .clip(CircleShape)
                            .border(2.dp, AccentRed, CircleShape)
                            .background(if (track.armed) AccentRed else Color.Transparent)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text("PAN", style = MaterialTheme.typography.labelSmall, color = AccentAmber, fontWeight = FontWeight.Bold)
                HorizontalGrooveSlider(
                    value = track.pan,
                    valueRange = -1f..1f,
                    leftLabel = "L",
                    rightLabel = "R",
                    onValueChange = { p -> onUpdate { it.copy(pan = p) } }
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VerticalLedMeter(
                        level = peakLevel,
                        segments = 26,
                        modifier = Modifier.width(14.dp).fillMaxHeight().padding(vertical = 10.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    VerticalHardwareFader(
                        value = track.volume,
                        onValueChange = { v -> onUpdate { it.copy(volume = v) } },
                        modifier = Modifier.width(74.dp).fillMaxHeight()
                    )
                }
            }

            1 -> {
                // Page 1: INSERTS + 3-Band Console EQ (EXACT match to "Toms" strip in Image 5!)
                Text("INSERTS", style = MaterialTheme.typography.labelSmall, color = AccentAmber, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                val slots = track.fx.activeList().take(3)
                for (i in 0 until 3) {
                    val fxItem = slots.getOrNull(i)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFF383838))
                                .border(1.dp, Color(0xFF141414), RoundedCornerShape(3.dp))
                                .clickable { if (fxItem != null) onToggleFx(fxItem) else onOpenFx() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.PowerSettingsNew, contentDescription = null, tint = if (fxItem != null) AccentAmber else TextMuted, modifier = Modifier.size(16.dp))
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFF383838))
                                .border(1.dp, Color(0xFF141414), RoundedCornerShape(3.dp))
                                .clickable(onClick = onOpenFx),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(fxItem?.shortName ?: "---", style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                val eq = track.fx.eq3Band
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.SpaceEvenly) {
                    CompactEqSlider("HIGH", eq.highGainDb, -15f..15f, "-15", "15") { g ->
                        onUpdate { it.copy(fx = it.fx.copy(eq3Band = eq.copy(enabled = true, highGainDb = g))) }
                    }
                    CompactEqSlider("MID", eq.midGainDb, -15f..15f, "-15", "15") { g ->
                        onUpdate { it.copy(fx = it.fx.copy(eq3Band = eq.copy(enabled = true, midGainDb = g))) }
                    }
                    CompactEqSlider("MID Freq", eq.midFreqHz, 300f..12000f, "300", "12k") { f ->
                        onUpdate { it.copy(fx = it.fx.copy(eq3Band = eq.copy(enabled = true, midFreqHz = f))) }
                    }
                    CompactEqSlider("LOW", eq.lowGainDb, -15f..15f, "-15", "15") { g ->
                        onUpdate { it.copy(fx = it.fx.copy(eq3Band = eq.copy(enabled = true, lowGainDb = g))) }
                    }
                }
            }

            else -> {
                // Page 2: Routing + Send A/B (EXACT match to "Guitar" strip in Image 5!)
                Spacer(Modifier.weight(1f))
                Text("FX SENDS", style = MaterialTheme.typography.labelSmall, color = AccentAmber, fontWeight = FontWeight.Bold)
                CompactEqSlider("Send A (Rev)", track.sendReverb, 0f..1f, "-inf", "+6") { s ->
                    onUpdate { it.copy(sendReverb = s) }
                }
                CompactEqSlider("Send B (Dly)", track.sendDelay, 0f..1f, "-inf", "+6") { s ->
                    onUpdate { it.copy(sendDelay = s) }
                }
                Spacer(Modifier.height(10.dp))
                RoutingBox("Mono 1", onOpenFx)
                Spacer(Modifier.height(6.dp))
                RoutingBox(track.routing.label, onCycleRouting)
                Spacer(Modifier.height(10.dp))
            }
        }

        // Bottom 3-dot page flipper matching Image 5!
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onCyclePage)
                .padding(vertical = 6.dp)
                .testTag("mixer_page_dots_${track.name.lowercase().replace(' ', '_')}"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (p in 0 until 3) {
                Box(
                    Modifier
                        .size(if (track.mixerPage % 3 == p) 8.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (track.mixerPage % 3 == p) AccentAmber else TextMuted)
                )
                if (p < 2) Spacer(Modifier.width(8.dp))
            }
        }
    }
}

@Composable
private fun CompactEqSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, left: String, right: String, onChange: (Float) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
        HorizontalGrooveSlider(value = value, valueRange = range, leftLabel = left, rightLabel = right, onValueChange = onChange)
    }
}

@Composable
private fun RoutingBox(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF383838))
            .border(1.dp, Color(0xFF141414), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(Icons.Filled.Login, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, fontSize = 11.sp, color = TextPrimary, maxLines = 1)
    }
}

@Composable
private fun MasterAeStrip(
    master: MasterParams,
    peakL: Float,
    peakR: Float,
    rmsL: Float,
    rmsR: Float,
    onUpdateMaster: ((MasterParams) -> MasterParams) -> Unit
) {
    Column(
        modifier = Modifier
            .width(120.dp)
            .fillMaxHeight()
            .background(Color(0xFF222222))
            .border(width = 1.5.dp, color = AccentAmber.copy(alpha = 0.7f))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Master", style = MaterialTheme.typography.titleMedium, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AccentAmber)
        Text("OUT 1-2", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            VerticalLedMeter(peakL, rmsL, segments = 28, modifier = Modifier.width(10.dp).fillMaxHeight().padding(vertical = 10.dp))
            Spacer(Modifier.width(2.dp))
            VerticalLedMeter(peakR, rmsR, segments = 28, modifier = Modifier.width(10.dp).fillMaxHeight().padding(vertical = 10.dp))
            Spacer(Modifier.width(4.dp))
            VerticalHardwareFader(
                value = master.gain,
                onValueChange = { g -> onUpdateMaster { it.copy(gain = g) } },
                modifier = Modifier.width(70.dp).fillMaxHeight()
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${String.format("%+.1f", DspMath.linToDb(master.gain / 0.85f))} dB",
            style = MaterialTheme.typography.labelMedium,
            color = if (peakL > 0.96f || peakR > 0.96f) AccentRed else LcdText
        )
    }
}
