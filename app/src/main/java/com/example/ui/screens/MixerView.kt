package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.theme.*
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.math.sin

// Best Classic Music Pro — Glowing Orange Mixer Palette (matched to WA5553 reference photo)
private val MixBgDeep = Color(0xFF14171C)
private val MixOrange = AccentAmber              // #F57518
private val MixOrangeBright = AccentGoldBright   // #FF9A3C
private val MixGold = AccentSolo                 // #F5A623
private val MixRed = AccentRed                   // #E5423E

/**
 * Best Classic Music Pro — Glowing Orange Studio Mixer Console
 * Directly matched to the user's reference photo (IMG-20261229-WA5553):
 * - Wide rounded dark-charcoal channel cards with fiery orange top glow & trim
 * - Custom track glyph + name, MON / M / S pills, glowing-orange rotary PAN knob (L12 / C / R8)
 * - FX button + active FX orange dots, tick-marked vertical fader with circular white/silver knob,
 *   luminous orange segmented vertical peak meter, and bottom recessed dB badge
 * - Dashed "+ Add Channel" card
 * - Right-pinned glowing Master card with gold Crown, MON / M, PAN, FX, AUTO MIX toggle, fader & peak meter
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
    onAddTrack: () -> Unit = {},
    onDeleteTrack: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var autoMixOn by remember { mutableStateOf(false) }
    var masterMonOn by remember { mutableStateOf(false) }
    var masterMuted by remember { mutableStateOf(false) }
    var masterPan by remember { mutableFloatStateOf(0f) }
    val selectedTrack = state.tracks.find { it.id == state.selectedTrackId } ?: state.tracks.firstOrNull()

    Box(modifier = modifier.fillMaxSize()) {
        BrushedMetalBackground(
            topColor = Color(0xFF282C33),
            midColor = Color(0xFF181B20),
            bottomColor = Color(0xFF0E1014),
            grainAlpha = 0.045f
        )
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Scrollable Row of Luminous Orange-Rimmed Channel Cards + Dashed "+ Add Channel" Card
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            state.tracks.forEachIndexed { index, track ->
                val isSel = track.id == selectedTrack?.id
                OrangeMixerChannelCard(
                    track = track,
                    isSelected = isSel,
                    peakLevel = state.meters.trackPeaks[track.id] ?: 0f,
                    onSelect = { onSelectTrack(track.id) },
                    onDelete = { onDeleteTrack(track.id) },
                    onOpenFx = { onOpenTrackFx(track.id) },
                    onToggleMonitor = { onToggleMonitor(track.id) },
                    onUpdate = { transform -> onUpdateTrack(track.id, transform) },
                    index = index
                )
            }

            // Dashed "+ Add Channel" Card matching reference photo
            AddChannelDashedCard(
                onClick = onAddTrack,
                modifier = Modifier
                    .width(106.dp)
                    .fillMaxHeight()
            )
        }

        // Right-pinned Glowing Master Channel Card with Gold Crown & AUTO MIX toggle
        OrangeMasterChannelCard(
            master = state.master,
            peakLevel = maxOf(state.meters.masterPeakL, state.meters.masterPeakR),
            autoMixOn = autoMixOn,
            monOn = masterMonOn,
            muted = masterMuted,
            pan = masterPan,
            onToggleMon = { masterMonOn = !masterMonOn },
            onToggleMute = { masterMuted = !masterMuted },
            onPanChange = { masterPan = it },
            onOpenMasterFx = {
                selectedTrack?.let { onOpenTrackFx(it.id) }
            },
            onToggleAutoMix = {
                autoMixOn = !autoMixOn
                onRunAutoMix()
            },
            onUpdateMaster = onUpdateMaster,
            modifier = Modifier
                .width(124.dp)
                .fillMaxHeight()
        )
    }
    }
}

@Composable
private fun OrangeMixerChannelCard(
    track: StudioTrack,
    isSelected: Boolean,
    peakLevel: Float,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    onOpenFx: () -> Unit,
    onToggleMonitor: () -> Unit,
    onUpdate: ((StudioTrack) -> StudioTrack) -> Unit,
    index: Int
) {
    val activeFxCount = track.fx.activeCount()
    val volDbStr = if (track.volume <= 0.001f) "-∞ dB" else String.format("%.1f dB", 20f * log10(track.volume))
    val panStr = when {
        abs(track.pan) < 0.03f -> "C"
        track.pan < 0f -> "L${(abs(track.pan) * 50f).roundToInt()}"
        else -> "R${(track.pan * 50f).roundToInt()}"
    }

    Box(
        modifier = Modifier
            .width(114.dp)
            .fillMaxHeight()
            .shadow(
                elevation = if (isSelected) 8.dp else 4.dp,
                shape = RoundedCornerShape(10.dp),
                ambientColor = MixOrange,
                spotColor = MixOrange
            )
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF422714),
                        Color(0xFF232224),
                        Color(0xFF1A1E24)
                    )
                )
            )
            .border(
                width = if (isSelected) 1.3.dp else 0.9.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        if (isSelected) Color(0xFFFFB266) else MixOrange.copy(alpha = 0.85f),
                        MixOrange.copy(alpha = 0.35f),
                        Color(0xFF393E47)
                    )
                ),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onSelect)
            .testTag("mixer_strip_${track.name.lowercase().replace(' ', '_')}")
    ) {
        // Subtle top orange glow sheen
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, MixOrangeBright, Color.Transparent)
                    )
                )
        )

        // Crimson circular × delete button on selected track (matches photo)
        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 5.dp, top = 5.dp)
                    .size(15.dp)
                    .clip(CircleShape)
                    .background(MixRed)
                    .clickable(onClick = onDelete)
                    .testTag("mixer_delete_btn_$index"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Delete Track",
                    tint = Color.White,
                    modifier = Modifier.size(9.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Track Icon + Name centered header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(top = 1.dp)
            ) {
                TrackGlyphIcon(
                    track = track,
                    tint = MixOrangeBright,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = track.name,
                    fontFamily = SpaceGroteskFont,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // MON | M | S rounded dark pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MixerPillBtn(
                    label = "MON",
                    active = track.monitor,
                    idleTextColor = Color(0xFFB8C0CC),
                    activeBg = Color(0xFF22C55E),
                    activeBorder = Color(0xFF86EFAC),
                    activeText = Color(0xFF062110),
                    modifier = Modifier.weight(1.35f),
                    tag = "mixer_mon_btn_$index",
                    onClick = onToggleMonitor
                )
                MixerPillBtn(
                    label = "M",
                    active = track.muted,
                    idleTextColor = Color(0xFFB8C0CC),
                    activeBg = AccentRed,
                    activeBorder = Color(0xFFFF8A87),
                    activeText = Color.White,
                    modifier = Modifier.weight(0.9f),
                    tag = "mixer_btn_m",
                    onClick = { onUpdate { it.copy(muted = !it.muted) } }
                )
                MixerPillBtn(
                    label = "S",
                    active = track.solo,
                    idleTextColor = Color(0xFFB8C0CC),
                    activeBg = MixOrange,
                    activeBorder = Color(0xFFFFBD73),
                    activeText = Color(0xFF1A0D02),
                    modifier = Modifier.weight(0.9f),
                    tag = "mixer_btn_s",
                    onClick = { onUpdate { it.copy(solo = !it.solo) } }
                )
            }

            // Glowing-orange rotary PAN knob + readout
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                OrangePanKnob(
                    value = track.pan,
                    onValueChange = { p -> onUpdate { it.copy(pan = p) } },
                    knobSize = 32.dp
                )
                Text(
                    text = "PAN",
                    fontSize = 6.2.sp,
                    color = TextMuted,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 7.sp
                )
                Text(
                    text = panStr,
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 7.2.sp,
                    color = TextSecondary,
                    lineHeight = 8.sp
                )
            }

            // FX Button + Active FX orange dot indicators
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(19.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (activeFxCount > 0) Color(0xFF332419) else Color(0xFF232830))
                        .border(0.8.dp, if (activeFxCount > 0) MixOrange.copy(alpha = 0.8f) else Color(0xFF3B424D), RoundedCornerShape(4.dp))
                        .clickable(onClick = onOpenFx)
                        .padding(horizontal = 6.dp)
                        .testTag("mixer_fx_btn_$index"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = "Open FX",
                        tint = if (activeFxCount > 0) MixOrangeBright else TextMuted,
                        modifier = Modifier.size(10.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "FX",
                        fontSize = 7.2.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (activeFxCount > 0) MixOrangeBright else TextSecondary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.5.dp)) {
                    repeat(3) { dotIdx ->
                        Box(
                            modifier = Modifier
                                .size(4.5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (dotIdx < activeFxCount) MixOrangeBright else Color(0xFF343B45)
                                )
                        )
                    }
                }
            }

            // Vertical Tick-Marked Fader + Glowing Orange Peak Meter
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OrangeVerticalFader(
                    value = track.volume,
                    valueRange = 0f..1.2f,
                    onValueChange = { v -> onUpdate { it.copy(volume = v) } },
                    modifier = Modifier
                        .width(42.dp)
                        .fillMaxHeight()
                )
                OrangePeakMeterBar(
                    level = if (track.muted) 0f else peakLevel,
                    modifier = Modifier
                        .width(12.dp)
                        .fillMaxHeight()
                )
            }

            // Bottom recessed dB readout pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF15181D))
                    .border(0.7.dp, Color(0xFF2D333C), RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = volDbStr,
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 8.2.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun AddChannelDashedCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF171A1F))
            .clickable(onClick = onClick)
            .testTag("mixer_add_channel_card"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRoundRect(
                color = MixOrange.copy(alpha = 0.55f),
                topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                size = Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                style = Stroke(
                    width = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF291D14))
                    .border(1.4.dp, MixOrange, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Add Channel",
                    tint = MixOrangeBright,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = "+ Add Channel",
                fontSize = 8.8.sp,
                fontWeight = FontWeight.Medium,
                color = MixOrangeBright,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun OrangeMasterChannelCard(
    master: MasterParams,
    peakLevel: Float,
    autoMixOn: Boolean,
    monOn: Boolean,
    muted: Boolean,
    pan: Float,
    onToggleMon: () -> Unit,
    onToggleMute: () -> Unit,
    onPanChange: (Float) -> Unit,
    onOpenMasterFx: () -> Unit,
    onToggleAutoMix: () -> Unit,
    onUpdateMaster: ((MasterParams) -> MasterParams) -> Unit,
    modifier: Modifier = Modifier
) {
    val dbVal = if (master.gain <= 0.001f) "-∞ dB" else String.format("%.1f dB", 20f * log10(master.gain))
    val panStr = when {
        abs(pan) < 0.03f -> "C"
        pan < 0f -> "L${(abs(pan) * 50f).roundToInt()}"
        else -> "R${(pan * 50f).roundToInt()}"
    }

    Box(
        modifier = modifier
            .shadow(10.dp, RoundedCornerShape(10.dp), ambientColor = MixOrange, spotColor = MixOrange)
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF5A2C0E),
                        Color(0xFF2B211B),
                        Color(0xFF1A1C20)
                    )
                )
            )
            .border(
                width = 1.4.dp,
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFFFB86B), MixOrange, Color(0xFF7D3E16))
                ),
                shape = RoundedCornerShape(10.dp)
            )
            .testTag("mixer_master_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Gold Crown + Master title
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                CrownGlyph(color = MixGold, modifier = Modifier.size(16.dp))
                Text(
                    text = "Master",
                    fontFamily = SpaceGroteskFont,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            // MON | M pills
            Row(
                modifier = Modifier.fillMaxWidth(0.86f),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MixerPillBtn(
                    label = "MON",
                    active = monOn,
                    idleTextColor = Color(0xFFB8C0CC),
                    activeBg = Color(0xFF22C55E),
                    activeBorder = Color(0xFF86EFAC),
                    activeText = Color(0xFF062110),
                    modifier = Modifier.weight(1.3f),
                    tag = "master_mon_btn",
                    onClick = onToggleMon
                )
                MixerPillBtn(
                    label = "M",
                    active = muted,
                    idleTextColor = Color(0xFFB8C0CC),
                    activeBg = AccentRed,
                    activeBorder = Color(0xFFFF8A87),
                    activeText = Color.White,
                    modifier = Modifier.weight(0.9f),
                    tag = "master_mute_btn",
                    onClick = onToggleMute
                )
            }

            // PAN knob
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                OrangePanKnob(
                    value = pan,
                    onValueChange = onPanChange,
                    knobSize = 30.dp
                )
                Text("PAN  $panStr", fontSize = 6.2.sp, color = TextSecondary, lineHeight = 7.sp)
            }

            // FX button + active dot
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(18.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF332318))
                        .border(0.8.dp, MixOrange.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                        .clickable(onClick = onOpenMasterFx),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = "Master FX", tint = MixOrangeBright, modifier = Modifier.size(10.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("FX", fontSize = 7.2.sp, fontWeight = FontWeight.Bold, color = MixOrangeBright)
                }
                Box(Modifier.size(5.dp).clip(CircleShape).background(MixOrangeBright))
            }

            // Signature AUTO MIX toggle capsule matching reference photo
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Color(0xFF281D16))
                    .border(1.dp, MixOrange, RoundedCornerShape(11.dp))
                    .clickable(onClick = onToggleAutoMix)
                    .padding(horizontal = 5.dp)
                    .testTag("auto_mix_btn"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "AUTO MIX",
                    fontSize = 6.2.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MixOrangeBright,
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(13.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (autoMixOn) MixOrange else Color(0xFF3D444E)),
                    contentAlignment = if (autoMixOn) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier
                            .padding(1.5.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }
            }
            Text(
                text = "Auto Levels • Auto Balance",
                fontSize = 5.4.sp,
                lineHeight = 6.sp,
                color = TextMuted,
                maxLines = 1
            )

            VintageAnalogVuMeter(
                level = if (muted) 0f else peakLevel,
                round = false,
                clipOn = peakLevel > 0.92f,
                modifier = Modifier.fillMaxWidth().height(36.dp)
            )

            // Tall Master Fader + Glowing Orange Peak Meter
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OrangeVerticalFader(
                    value = master.gain,
                    valueRange = 0f..1.5f,
                    onValueChange = { v -> onUpdateMaster { it.copy(gain = v) } },
                    modifier = Modifier
                        .width(44.dp)
                        .fillMaxHeight()
                )
                OrangePeakMeterBar(
                    level = if (muted) 0f else peakLevel,
                    modifier = Modifier
                        .width(13.dp)
                        .fillMaxHeight()
                )
            }

            // Glowing Orange Bottom dB Pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(21.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF3A2111))
                    .border(0.9.dp, MixOrange, RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = dbVal,
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 8.4.sp,
                    fontWeight = FontWeight.Bold,
                    color = MixOrangeBright,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun MixerPillBtn(
    label: String,
    active: Boolean,
    idleTextColor: Color,
    activeBg: Color,
    activeBorder: Color,
    activeText: Color,
    modifier: Modifier = Modifier,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(20.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) activeBg else Color(0xFF1F2329))
            .border(if (active) 1.2.dp else 0.8.dp, if (active) activeBorder else Color(0xFF3E4550), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 6.9.sp,
            lineHeight = 8.sp,
            letterSpacing = 0.2.sp,
            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            style = androidx.compose.ui.text.TextStyle(
                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
            ),
            color = if (active) activeText else idleTextColor,
            maxLines = 1
        )
    }
}

@Composable
private fun OrangePanKnob(
    value: Float,
    onValueChange: (Float) -> Unit,
    knobSize: Dp = 32.dp
) {
    val currentVal by rememberUpdatedState(value)
    val currentChange by rememberUpdatedState(onValueChange)
    val norm = ((value + 1f) / 2f).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .size(knobSize + 4.dp)
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { currentChange(0f) })
            }
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    currentChange((currentVal - drag.y / 90f).coerceIn(-1f, 1f))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(knobSize)) {
            val r = size.minDimension / 2f
            val c = Offset(size.width / 2f, size.height / 2f)
            val arcR = r - 2.dp.toPx()

            // Dark recessed outer track
            drawArc(
                color = Color(0xFF14181D),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(c.x - arcR, c.y - arcR),
                size = Size(arcR * 2f, arcR * 2f),
                style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round)
            )
            // Vivid glowing orange active arc from center
            val sweep = (norm - 0.5f) * 270f
            drawArc(
                color = MixOrangeBright,
                startAngle = 270f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(c.x - arcR, c.y - arcR),
                size = Size(arcR * 2f, arcR * 2f),
                style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round)
            )
            // Matte charcoal rotary cap
            val capR = r - 5.dp.toPx()
            drawCircle(
                brush = Brush.verticalGradient(listOf(Color(0xFF3A4048), Color(0xFF1A1E23))),
                radius = capR,
                center = c
            )
            drawCircle(
                color = Color(0xFF4B535E),
                radius = capR,
                center = c,
                style = Stroke(0.8.dp.toPx())
            )
            // Crisp white pointer indicator
            val ang = Math.toRadians((135f + norm * 270f).toDouble())
            drawLine(
                color = Color.White,
                start = Offset(c.x + cos(ang).toFloat() * (capR * 0.25f), c.y + sin(ang).toFloat() * (capR * 0.25f)),
                end = Offset(c.x + cos(ang).toFloat() * (capR * 0.88f), c.y + sin(ang).toFloat() * (capR * 0.88f)),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun OrangeVerticalFader(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val norm = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
    val latestChange by rememberUpdatedState(onValueChange)

    Box(
        modifier = modifier
            .pointerInput(valueRange) {
                detectTapGestures { pos ->
                    val f = (1f - pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    latestChange(valueRange.start + f * (valueRange.endInclusive - valueRange.start))
                }
            }
            .pointerInput(valueRange) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val f = (1f - change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    latestChange(valueRange.start + f * (valueRange.endInclusive - valueRange.start))
                }
            }
    ) {
        val labels = listOf("+6", "0", "-20", "-40", "-∞")
        // Faint scale labels next to fader slot matching photo
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End
        ) {
            labels.forEach { lbl ->
                Text(lbl, fontSize = 5.6.sp, color = TextMuted, lineHeight = 6.sp)
            }
        }

        Canvas(modifier = Modifier.fillMaxSize().padding(end = 10.dp)) {
            val cx = size.width * 0.5f
            val padY = 8.dp.toPx()
            val usableH = (size.height - padY * 2f).coerceAtLeast(12f)

            // Recessed vertical slot
            drawRoundRect(
                color = Color(0xFF0E1115),
                topLeft = Offset(cx - 2.dp.toPx(), padY),
                size = Size(4.dp.toPx(), usableH),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            // Subtle tick marks along left and right of slot
            for (t in 0..8) {
                val ty = padY + (t / 8f) * usableH
                val tickW = if (t % 2 == 0) 6.dp.toPx() else 3.5.dp.toPx()
                drawLine(Color(0xFF4D5662), Offset(cx - 4.dp.toPx() - tickW, ty), Offset(cx - 4.dp.toPx(), ty), 0.9f)
                drawLine(Color(0xFF4D5662), Offset(cx + 4.dp.toPx(), ty), Offset(cx + 4.dp.toPx() + tickW, ty), 0.9f)
            }

            // Signature metallic white circular knob cap matching reference photo
            val thumbY = padY + (1f - norm) * usableH
            val r = 9.dp.toPx()
            drawCircle(
                color = Color(0x77000000),
                radius = r + 1.5.dp.toPx(),
                center = Offset(cx, thumbY + 1.5.dp.toPx())
            )
            drawCircle(
                brush = Brush.verticalGradient(listOf(Color(0xFFFDFEFF), Color(0xFFCBD2DA), Color(0xFF9EA6B0))),
                radius = r,
                center = Offset(cx, thumbY)
            )
            drawCircle(
                color = Color(0xFF5D656F),
                radius = r - 2.5.dp.toPx(),
                center = Offset(cx, thumbY),
                style = Stroke(0.8.dp.toPx())
            )
        }
    }
}

@Composable
private fun OrangePeakMeterBar(
    level: Float,
    modifier: Modifier = Modifier
) {
    val norm = level.coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF101318))
            .border(0.7.dp, Color(0xFF2D333C), RoundedCornerShape(4.dp))
            .padding(2.dp)
    ) {
        val segs = 26
        val gap = 1.6.dp.toPx()
        val segH = ((size.height - gap * (segs - 1)) / segs).coerceAtLeast(1f)
        val lit = (norm * segs).roundToInt()

        for (i in 0 until segs) {
            val sy = size.height - (i + 1) * segH - i * gap
            val ratio = i.toFloat() / segs
            val col = when {
                ratio >= 0.85f -> Color(0xFFFFCA68)
                ratio >= 0.55f -> Color(0xFFFF9A2E)
                else -> Color(0xFFE8660C)
            }
            if (i < lit) {
                // Soft glow under lit LED segment
                drawRect(
                    color = col.copy(alpha = 0.28f),
                    topLeft = Offset(-1.dp.toPx(), sy - 0.5.dp.toPx()),
                    size = Size(size.width + 2.dp.toPx(), segH + 1.dp.toPx())
                )
            }
            drawRect(
                color = if (i < lit) col else Color(0xFF1E2228),
                topLeft = Offset(0f, sy),
                size = Size(size.width, segH)
            )
        }
    }
}
