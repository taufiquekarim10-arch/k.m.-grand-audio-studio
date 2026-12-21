package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.example.ui.components.HorizontalGrooveSlider
import com.example.ui.components.VerticalHardwareFader
import com.example.ui.components.VerticalLedMeter
import com.example.ui.theme.*
import kotlin.math.log10

/**
 * Pure, uniform Audio Evolution Mobile Studio Console Mixer:
 * Matte dark charcoal strips (#2B2B2B) with warm amber accents (#F5A65B),
 * tall ribbed 3D silver vertical faders + full-height lime-green LED meters,
 * vertical M/S/FX/Arm buttons on the left for maximum fader height,
 * and 3-page flip via bottom indicator dots.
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
    onToggleMonitor: (String) -> Unit,
    onRunAutoMix: () -> Unit,
    onUpdateMaster: ((MasterParams) -> MasterParams) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF181818))
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 2.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            state.tracks.forEach { track ->
                AeConsoleChannelStrip(
                    track = track,
                    isSelected = track.id == state.selectedTrackId,
                    peakLevel = state.meters.trackPeaks[track.id] ?: 0f,
                    onSelect = { onSelectTrack(track.id) },
                    onOpenFx = { onOpenTrackFx(track.id) },
                    onToggleFx = { fxType -> onToggleFx(fxType, track.id) },
                    onCyclePage = { onCycleMixerPage(track.id) },
                    onCycleRouting = { onCycleRouting(track.id) },
                    onToggleMonitor = { onToggleMonitor(track.id) },
                    onUpdate = { transform -> onUpdateTrack(track.id, transform) }
                )
            }
        }

        // Right-pinned Master Strip in matching Audio Evolution matte charcoal + warm amber!
        AeMasterChannelStrip(
            master = state.master,
            peakL = state.meters.masterPeakL,
            peakR = state.meters.masterPeakR,
            rmsL = state.meters.masterRmsL,
            rmsR = state.meters.masterRmsR,
            onRunAutoMix = onRunAutoMix,
            onUpdateMaster = onUpdateMaster
        )
    }
}

@Composable
private fun AeConsoleChannelStrip(
    track: StudioTrack,
    isSelected: Boolean,
    peakLevel: Float,
    onSelect: () -> Unit,
    onOpenFx: () -> Unit,
    onToggleFx: (FxType) -> Unit,
    onCyclePage: () -> Unit,
    onCycleRouting: () -> Unit,
    onToggleMonitor: () -> Unit,
    onUpdate: ((StudioTrack) -> StudioTrack) -> Unit
) {
    val bgStrip = if (isSelected) Color(0xFF333333) else Color(0xFF2B2B2B)
    val trackAccent = Color(track.colorHex)

    Column(
        modifier = Modifier
            .width(122.dp)
            .fillMaxHeight()
            .background(bgStrip)
            .border(width = 1.dp, color = if (isSelected) AccentAmber.copy(alpha = 0.7f) else Color(0xFF121212))
            .clickable(onClick = onSelect)
            .testTag("mixer_strip_${track.name.lowercase().replace(' ', '_')}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Subtle 3dp track color line at top (clean, organized Audio Evolution look!)
        Box(Modifier.fillMaxWidth().height(3.dp).background(trackAccent))

        // Header: Track Name + dB readout
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF232323))
                .padding(horizontal = 5.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = track.name,
                style = MaterialTheme.typography.labelMedium,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            HorizontalGrooveSlider(
                value = track.pan,
                valueRange = -1f..1f,
                onValueChange = { p -> onUpdate { it.copy(pan = p) } }
            )
        }

        // Tall Main Body (flips across 3 pages!)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 3.dp, vertical = 3.dp)
        ) {
            when (track.mixerPage % 3) {
                0 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(228.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.width(34.dp).fillMaxHeight(),
                                verticalArrangement = Arrangement.SpaceEvenly,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AeStripBtn("M", track.muted, AccentRed) { onUpdate { it.copy(muted = !it.muted) } }
                                AeStripBtn("S", track.solo, AccentAmber) { onUpdate { it.copy(solo = !it.solo) } }
                                AeStripBtn("MON", track.monitor, AccentGreen, onClick = onToggleMonitor)
                                AeStripBtn("FX", track.fx.activeCount() > 0, AccentAmber, onClick = onOpenFx)
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(if (track.armed) AccentRed.copy(alpha = 0.25f) else Color(0xFF383838))
                                        .border(1.dp, if (track.armed) AccentRed else Color(0xFF141414), RoundedCornerShape(3.dp))
                                        .clickable { onUpdate { it.copy(armed = !it.armed) } },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(Modifier.size(10.dp).clip(CircleShape).border(1.8.dp, AccentRed, CircleShape).background(if (track.armed) AccentRed else Color.Transparent))
                                }
                            }

                            VerticalHardwareFader(
                                value = track.volume,
                                onValueChange = { v -> onUpdate { it.copy(volume = v) } },
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )

                            VerticalLedMeter(
                                level = peakLevel,
                                segments = 28,
                                modifier = Modifier.width(12.dp).fillMaxHeight().padding(vertical = 8.dp)
                            )
                        }

                        // Scrollable Sends + Routing right below the tall fader!
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF222222))
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text("REV SEND", fontSize = 7.5.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
                            HorizontalGrooveSlider(track.sendReverb, 0f..1f, { s -> onUpdate { it.copy(sendReverb = s) } })
                            Text("DLY SEND", fontSize = 7.5.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
                            HorizontalGrooveSlider(track.sendDelay, 0f..1f, { s -> onUpdate { it.copy(sendDelay = s) } })
                        }
                    }
                }

                1 -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 3.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("INSERTS", style = MaterialTheme.typography.labelSmall, fontSize = 8.5.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
                            val slots = track.fx.activeList().take(3)
                            for (i in 0 until 3) {
                                val fxItem = slots.getOrNull(i)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(if (fxItem != null) AccentAmber else Color(0xFF383838))
                                            .clickable { if (fxItem != null) onToggleFx(fxItem) else onOpenFx() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.PowerSettingsNew, "FX Power", tint = if (fxItem != null) ChassisDeep else TextMuted, modifier = Modifier.size(13.dp))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(24.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(Color(0xFF383838))
                                            .clickable(onClick = onOpenFx)
                                            .padding(horizontal = 4.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Text(fxItem?.shortName ?: "+ FX", fontSize = 8.5.sp, color = if (fxItem != null) TextPrimary else TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text("3-BAND EQ", style = MaterialTheme.typography.labelSmall, fontSize = 8.5.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
                            Text("HIGH", fontSize = 7.5.sp, color = TextSecondary)
                            HorizontalGrooveSlider(track.fx.eq3Band.highGainDb, -15f..15f, { g -> onUpdate { it.copy(fx = it.fx.copy(eq3Band = it.fx.eq3Band.copy(enabled = true, highGainDb = g))) } })
                            Text("MID", fontSize = 7.5.sp, color = TextSecondary)
                            HorizontalGrooveSlider(track.fx.eq3Band.midGainDb, -15f..15f, { g -> onUpdate { it.copy(fx = it.fx.copy(eq3Band = it.fx.eq3Band.copy(enabled = true, midGainDb = g))) } })
                            Text("LOW", fontSize = 7.5.sp, color = TextSecondary)
                            HorizontalGrooveSlider(track.fx.eq3Band.lowGainDb, -15f..15f, { g -> onUpdate { it.copy(fx = it.fx.copy(eq3Band = it.fx.eq3Band.copy(enabled = true, lowGainDb = g))) } })
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("ROUTING", style = MaterialTheme.typography.labelSmall, fontSize = 8.5.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFF383838))
                                .border(1.dp, Color(0xFF141414), RoundedCornerShape(3.dp))
                                .clickable(onClick = onCycleRouting)
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Login, "Route", tint = AccentAmber, modifier = Modifier.size(14.dp))
                            Text(track.routing.label, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1)
                        }
                        Text("SEND A • REVERB", fontSize = 8.sp, color = AccentAmber)
                        HorizontalGrooveSlider(track.sendReverb, 0f..1f, { s -> onUpdate { it.copy(sendReverb = s) } })
                        Text("SEND B • DELAY", fontSize = 8.sp, color = AccentAmber)
                        HorizontalGrooveSlider(track.sendDelay, 0f..1f, { s -> onUpdate { it.copy(sendDelay = s) } })
                    }
                }
            }
        }

        // Bottom Audio Evolution matte footer with dB value + 3 page dots
        val volDb = if (track.volume <= 0.001f) "-inf" else String.format("%+.1f", 20f * log10(track.volume))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF202020))
                .clickable(onClick = onCyclePage)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(volDb, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = LcdText)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (p in 0..2) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (track.mixerPage % 3 == p) AccentAmber else TextMuted.copy(alpha = 0.5f))
                    )
                }
            }
        }
    }
}

@Composable
private fun AeMasterChannelStrip(
    master: MasterParams,
    peakL: Float,
    peakR: Float,
    rmsL: Float,
    rmsR: Float,
    onRunAutoMix: () -> Unit,
    onUpdateMaster: ((MasterParams) -> MasterParams) -> Unit
) {
    val gainDb = if (master.gain <= 0.001f) "-inf" else String.format("%+.1f", 20f * log10(master.gain))
    Column(
        modifier = Modifier
            .width(116.dp)
            .fillMaxHeight()
            .background(Color(0xFF242424))
            .border(1.dp, Color(0xFF121212)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.fillMaxWidth().height(3.dp).background(AccentAmber))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1C1C1C))
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text("MASTER", style = MaterialTheme.typography.labelMedium, fontSize = 10.5.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(AccentAmber)
                    .clickable(onClick = onRunAutoMix)
                    .testTag("auto_mix_btn"),
                contentAlignment = Alignment.Center
            ) {
                Text("AUTO MIX", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = ChassisDeep)
            }
        }

        Row(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VerticalHardwareFader(
                value = master.gain,
                valueRange = 0f..1.2f,
                onValueChange = { g -> onUpdateMaster { it.copy(gain = g) } },
                accentColor = AccentAmber,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            Row(
                modifier = Modifier.fillMaxHeight().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                VerticalLedMeter(level = peakL, rms = rmsL, segments = 28, modifier = Modifier.width(8.dp).fillMaxHeight())
                VerticalLedMeter(level = peakR, rms = rmsR, segments = 28, modifier = Modifier.width(8.dp).fillMaxHeight())
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1C1C1C))
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("$gainDb dB", style = MaterialTheme.typography.labelSmall, fontSize = 9.5.sp, color = LcdText, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AeStripBtn(
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = 32.dp, height = 26.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (active) activeColor else Color(0xFF383838))
            .border(1.dp, if (active) activeColor else Color(0xFF141414), RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .testTag("mixer_btn_${label.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = if (label.length > 2) 8.5.sp else 10.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) ChassisDeep else TextPrimary
        )
    }
}
