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
import com.example.ui.components.HorizontalGrooveSlider
import com.example.ui.components.VerticalHardwareFader
import com.example.ui.components.VerticalLedMeter
import com.example.ui.theme.*
import kotlin.math.log10

/**
 * Tall Cubasis-style Console Mixer (matching user's Screenshot 3!)
 * Vertical left side buttons (M / S / e-FX / O-Arm) free nearly the ENTIRE screen height
 * for tall, smooth 3D silver faders + full-height lime-green LED peak meters!
 * Still flips across 3 pages via the 3 bottom dots (0=Fader, 1=Inserts+3BandEQ, 2=Routing+Sends).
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
            .background(Color(0xFF1A1D21))
    ) {
        // Scrollable tall channel strips
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 2.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            state.tracks.forEach { track ->
                CubasisChannelStrip(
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

        // Fixed Dark-Blue / Crimson Master Strip on right (Cubasis Screenshot 3 style!)
        CubasisMasterStrip(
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
private fun CubasisChannelStrip(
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
    val bgStrip = if (isSelected) Color(0xFF32363D) else Color(0xFF282B31)
    val accent = Color(track.colorHex)

    Column(
        modifier = Modifier
            .width(124.dp)
            .fillMaxHeight()
            .background(bgStrip)
            .border(width = if (isSelected) 1.5.dp else 1.dp, color = if (isSelected) accent else Color(0xFF14161A))
            .clickable(onClick = onSelect)
            .testTag("mixer_strip_${track.name.lowercase().replace(' ', '_')}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top compact Pan slider bar + Routing & dB readout
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1F2227))
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HorizontalGrooveSlider(
                value = track.pan,
                valueRange = -1f..1f,
                onValueChange = { p -> onUpdate { it.copy(pan = p) } }
            )
            val volDb = if (track.volume <= 0.001f) "-inf" else String.format("%.1f", 20f * log10(track.volume))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = track.routing.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 8.sp,
                    color = AccentAmber,
                    modifier = Modifier.clickable(onClick = onCycleRouting)
                )
                Text(volDb, style = MaterialTheme.typography.labelSmall, fontSize = 8.5.sp, color = LcdText, fontWeight = FontWeight.Bold)
            }
        }

        // Main Tall Body (switches across 3 pages!)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 3.dp, vertical = 3.dp)
        ) {
            when (track.mixerPage % 3) {
                0 -> {
                    // Page 0: Tall Cubasis Fader Layout (Vertical M/S/e/O left + Full-Height Fader + Tall Meter!)
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.width(34.dp).fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceEvenly,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            StripSideButton("M", track.muted, AccentRed) { onUpdate { it.copy(muted = !it.muted) } }
                            StripSideButton("S", track.solo, AccentAmber) { onUpdate { it.copy(solo = !it.solo) } }
                            StripSideButton("e", track.fx.activeCount() > 0, Color(0xFF38BDF8), onClick = onOpenFx)
                            // Round Arm button
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(if (track.armed) AccentRed.copy(alpha = 0.28f) else Color(0xFF353942))
                                    .border(1.5.dp, if (track.armed) AccentRed else Color(0xFF545A66), CircleShape)
                                    .clickable { onUpdate { it.copy(armed = !it.armed) } },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(AccentRed)
                                )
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
                            modifier = Modifier
                                .width(11.dp)
                                .fillMaxHeight()
                                .padding(vertical = 8.dp)
                        )
                    }
                }

                1 -> {
                    // Page 1: INSERTS + 3-Band Console EQ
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
                                            .size(22.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(if (fxItem != null) AccentAmber else Color(0xFF383838))
                                            .clickable { if (fxItem != null) onToggleFx(fxItem) else onOpenFx() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Filled.PowerSettingsNew,
                                            contentDescription = "FX Power",
                                            tint = if (fxItem != null) ChassisDeep else TextMuted,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(22.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(Color(0xFF363A42))
                                            .clickable(onClick = onOpenFx)
                                            .padding(horizontal = 4.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Text(
                                            text = fxItem?.shortName ?: "+ FX",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 8.5.sp,
                                            color = if (fxItem != null) TextPrimary else TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text("3-BAND EQ", style = MaterialTheme.typography.labelSmall, fontSize = 8.5.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
                            Text("HI", fontSize = 7.5.sp, color = TextSecondary)
                            HorizontalGrooveSlider(track.fx.eq3Band.highGainDb, -15f..15f, { g -> onUpdate { it.copy(fx = it.fx.copy(eq3Band = it.fx.eq3Band.copy(enabled = true, highGainDb = g))) } })
                            Text("MID", fontSize = 7.5.sp, color = TextSecondary)
                            HorizontalGrooveSlider(track.fx.eq3Band.midGainDb, -15f..15f, { g -> onUpdate { it.copy(fx = it.fx.copy(eq3Band = it.fx.eq3Band.copy(enabled = true, midGainDb = g))) } })
                            Text("LO", fontSize = 7.5.sp, color = TextSecondary)
                            HorizontalGrooveSlider(track.fx.eq3Band.lowGainDb, -15f..15f, { g -> onUpdate { it.copy(fx = it.fx.copy(eq3Band = it.fx.eq3Band.copy(enabled = true, lowGainDb = g))) } })
                        }
                    }
                }

                else -> {
                    // Page 2: Routing + FX Sends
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
                                .background(Color(0xFF363A42))
                                .border(1.dp, Color(0xFF141414), RoundedCornerShape(3.dp))
                                .clickable(onClick = onCycleRouting)
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Login, contentDescription = "Route", tint = TextPrimary, modifier = Modifier.size(14.dp))
                            Text(track.routing.label, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1)
                        }
                        Text("SEND A • REV", style = MaterialTheme.typography.labelSmall, fontSize = 8.sp, color = AccentAmber)
                        HorizontalGrooveSlider(track.sendReverb, 0f..1f, { s -> onUpdate { it.copy(sendReverb = s) } })
                        Text("SEND B • DLY", style = MaterialTheme.typography.labelSmall, fontSize = 8.sp, color = AccentAmber)
                        HorizontalGrooveSlider(track.sendDelay, 0f..1f, { s -> onUpdate { it.copy(sendDelay = s) } })
                    }
                }
            }
        }

        // Colored Bottom Track Name Banner + 3-Page Flip Dots (matching Cubasis Screenshot 3!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(accent.copy(alpha = 0.88f))
                .clickable(onClick = onCyclePage)
                .padding(horizontal = 4.dp, vertical = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = track.name,
                    style = MaterialTheme.typography.labelMedium,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (p in 0..2) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (track.mixerPage % 3 == p) Color.White else Color.White.copy(alpha = 0.35f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CubasisMasterStrip(
    master: MasterParams,
    peakL: Float,
    peakR: Float,
    rmsL: Float,
    rmsR: Float,
    onUpdateMaster: ((MasterParams) -> MasterParams) -> Unit
) {
    val gainDb = if (master.gain <= 0.001f) "-inf" else String.format("%.1f", 20f * log10(master.gain))
    Column(
        modifier = Modifier
            .width(116.dp)
            .fillMaxHeight()
            .background(Color(0xFF162A38)) // Cubasis signature deep blue master channel!
            .border(1.dp, Color(0xFF0E1B24)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF10202B))
                .padding(vertical = 4.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("STEREO", style = MaterialTheme.typography.labelSmall, fontSize = 8.5.sp, color = Color(0xFF7DD3FC), fontWeight = FontWeight.Bold)
            Text("$gainDb dB", style = MaterialTheme.typography.labelSmall, fontSize = 9.5.sp, color = LcdText, fontWeight = FontWeight.Bold)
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
                accentColor = AccentRed,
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
                .background(Color(0xFFB91C1C)) // Crimson master badge matching Screenshot 3!
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Master", style = MaterialTheme.typography.labelMedium, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

@Composable
private fun StripSideButton(
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = 32.dp, height = 30.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (active) activeColor else Color(0xFF393E47))
            .border(1.dp, if (active) activeColor else Color(0xFF181B20), RoundedCornerShape(3.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) ChassisDeep else TextPrimary
        )
    }
}
