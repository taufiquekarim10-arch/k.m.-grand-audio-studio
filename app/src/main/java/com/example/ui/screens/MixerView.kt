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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.components.EmeraldMarbleSurface
import com.example.ui.components.GoldBorderBrush
import com.example.ui.components.GoldCapsuleFader
import com.example.ui.components.HorizontalGrooveSlider
import com.example.ui.components.LuxuryDialKnob
import com.example.ui.components.LuxuryTogglePill
import com.example.ui.theme.*
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.math.sin

private val EmeraldStripBg = Brush.verticalGradient(
    listOf(Color(0xEE0B3A2E), Color(0xEE06261E), Color(0xEE041913))
)
private val EmeraldMasterBg = Brush.verticalGradient(
    listOf(Color(0xFF103F32), Color(0xFF06251D), Color(0xFF031712))
)

/**
 * Emerald Luxury Edition Mixer Console:
 * Deep emerald marble backdrop, brushed-gold borders, 2x2 gold EQ knobs, M/S/R + glowing green MONITOR button,
 * metallic gold capsule faders + emerald segmented LED meters, INSERTS & FX SENDS dropdowns (starting at 0%),
 * and right-pinned MASTER strip with LEVEL knob, L/R meter, HEADPHONES/SPEAKER/MONO/DIM, and AUTO MIX ON pill.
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
    var autoMixOn by remember { mutableStateOf(false) }
    var monoActive by remember { mutableStateOf(false) }
    var dimActive by remember { mutableStateOf(false) }
    var phonesMode by remember { mutableStateOf(true) }

    EmeraldMarbleSurface(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (state.tracks.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxHeight().widthIn(min = 240.dp).padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No tracks yet — tap ADD in Arrange to create your first channel.",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                } else {
                    state.tracks.forEach { track ->
                        EmeraldConsoleChannelStrip(
                            track = track,
                            isSelected = track.id == state.selectedTrackId,
                            peakLevel = state.meters.trackPeaks[track.id] ?: 0f,
                            onSelect = { onSelectTrack(track.id) },
                            onOpenFx = { onOpenTrackFx(track.id) },
                            onToggleMonitor = { onToggleMonitor(track.id) },
                            onUpdate = { transform -> onUpdateTrack(track.id, transform) }
                        )
                    }
                }
            }

            // Right-pinned Emerald Luxury Master Strip
            EmeraldMasterChannelStrip(
                master = state.master,
                peakL = state.meters.masterPeakL,
                peakR = state.meters.masterPeakR,
                autoMixOn = autoMixOn,
                monoActive = monoActive,
                dimActive = dimActive,
                phonesMode = phonesMode,
                onTogglePhones = { phonesMode = !phonesMode },
                onToggleMono = { monoActive = !monoActive },
                onToggleDim = { dimActive = !dimActive },
                onRunAutoMix = {
                    autoMixOn = true
                    onRunAutoMix()
                },
                onUpdateMaster = onUpdateMaster
            )
        }
    }
}

@Composable
private fun EmeraldConsoleChannelStrip(
    track: StudioTrack,
    isSelected: Boolean,
    peakLevel: Float,
    onSelect: () -> Unit,
    onOpenFx: () -> Unit,
    onToggleMonitor: () -> Unit,
    onUpdate: ((StudioTrack) -> StudioTrack) -> Unit
) {
    var sendsExpanded by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val eq = track.fx.eq3Band
    val volDb = if (track.volume <= 0.001f) "-∞" else String.format("%+.1f", 20f * log10(track.volume))

    Column(
        modifier = Modifier
            .width(92.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(8.dp))
            .background(EmeraldStripBg)
            .border(
                width = if (isSelected) 1.5.dp else 0.9.dp,
                brush = if (isSelected) GoldBorderBrush else Brush.linearGradient(listOf(Color(0xFF286956), Color(0xFF164336))),
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onSelect)
            .padding(horizontal = 5.dp, vertical = 4.dp)
            .verticalScroll(scrollState)
            .testTag("mixer_strip_${track.name.lowercase().replace(' ', '_')}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        // Header row with track name + 'e' FX icon button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = track.name,
                fontFamily = SpaceGroteskFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) AccentGoldBright else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (track.fx.activeCount() > 0) AccentAmber else Color(0xFF0A3A2E))
                    .border(0.8.dp, AccentAmberSoft.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                    .clickable(onClick = onOpenFx),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "e",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (track.fx.activeCount() > 0) Color(0xFF1A1408) else AccentGoldBright
                )
            }
        }

        // Gold divider hairline
        Box(
            Modifier
                .fillMaxWidth(0.92f)
                .height(0.8.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, AccentAmberSoft.copy(alpha = 0.75f), Color.Transparent)))
        )

        // 2x2 Gold EQ Rotary Knobs
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            MiniGoldKnob(
                label = "HIGH",
                value = eq.highGainDb,
                valueRange = -15f..15f,
                defaultValue = 0f,
                bipolar = true,
                onValueChange = { g -> onUpdate { it.copy(fx = it.fx.copy(eq3Band = it.fx.eq3Band.copy(enabled = true, highGainDb = g))) } }
            )
            MiniGoldKnob(
                label = "MID",
                value = eq.midGainDb,
                valueRange = -15f..15f,
                defaultValue = 0f,
                bipolar = true,
                onValueChange = { g -> onUpdate { it.copy(fx = it.fx.copy(eq3Band = it.fx.eq3Band.copy(enabled = true, midGainDb = g))) } }
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            MiniGoldKnob(
                label = "FREQ",
                value = eq.midFreqHz,
                valueRange = 200f..6000f,
                defaultValue = 1000f,
                bipolar = false,
                onValueChange = { f -> onUpdate { it.copy(fx = it.fx.copy(eq3Band = it.fx.eq3Band.copy(enabled = true, midFreqHz = f))) } }
            )
            MiniGoldKnob(
                label = "LOW",
                value = eq.lowGainDb,
                valueRange = -15f..15f,
                defaultValue = 0f,
                bipolar = true,
                onValueChange = { g -> onUpdate { it.copy(fx = it.fx.copy(eq3Band = it.fx.eq3Band.copy(enabled = true, lowGainDb = g))) } }
            )
        }

        // M / S buttons
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            StripMiniBtn("M", track.muted, AccentRed, Modifier.weight(1f)) {
                onUpdate { it.copy(muted = !it.muted) }
            }
            StripMiniBtn("S", track.solo, AccentAmber, Modifier.weight(1f)) {
                onUpdate { it.copy(solo = !it.solo) }
            }
        }

        // R + Glowing Green MONITOR button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(21.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (track.armed) AccentRed.copy(alpha = 0.25f) else Color(0xFF0A2F25))
                    .border(0.9.dp, if (track.armed) AccentRed else Color(0xFF286252), RoundedCornerShape(4.dp))
                    .clickable { onUpdate { it.copy(armed = !it.armed) } }
                    .testTag("mixer_btn_arm"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .border(1.4.dp, AccentRed, CircleShape)
                        .background(if (track.armed) AccentRed else Color.Transparent)
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(21.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        if (track.monitor) Brush.horizontalGradient(listOf(Color(0xFF2BF28A), Color(0xFF0AA862)))
                        else Brush.horizontalGradient(listOf(Color(0xFF0A3328), Color(0xFF06241C)))
                    )
                    .border(
                        0.9.dp,
                        if (track.monitor) Color(0xFFA7FFD0) else Color(0xFF286252),
                        RoundedCornerShape(4.dp)
                    )
                    .clickable(onClick = onToggleMonitor)
                    .testTag("mixer_btn_mon"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.Headphones,
                    contentDescription = "Monitor",
                    tint = if (track.monitor) Color(0xFF042219) else AccentGreen,
                    modifier = Modifier.size(10.dp)
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    "MON",
                    fontSize = 6.8.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (track.monitor) Color(0xFF042219) else TextPrimary
                )
            }
        }

        // Centered Gold PAN knob
        MiniGoldKnob(
            label = "PAN",
            value = track.pan,
            valueRange = -1f..1f,
            defaultValue = 0f,
            bipolar = true,
            knobSize = 26.dp,
            onValueChange = { p -> onUpdate { it.copy(pan = p) } }
        )

        // Metallic Gold Capsule Fader + Built-in Emerald Segmented LED Meter
        GoldCapsuleFader(
            value = track.volume,
            valueRange = 0f..1.2f,
            onValueChange = { v -> onUpdate { it.copy(volume = v) } },
            meterLevel = peakLevel,
            showMeter = true,
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
                .padding(horizontal = 4.dp)
        )

        // Crisp champagne dB readout
        Text(
            text = "$volDb dB",
            fontFamily = JetBrainsMonoFont,
            fontSize = 8.5.sp,
            color = if (isSelected) AccentGoldBright else LcdText,
            fontWeight = FontWeight.Bold
        )

        // Bottom INSERTS & FX SENDS buttons
        ConsoleDropdownBtn(
            label = if (track.fx.activeCount() > 0) "INSERTS (${track.fx.activeCount()})" else "INSERTS",
            highlighted = track.fx.activeCount() > 0,
            expanded = false,
            onClick = onOpenFx,
            testTag = "mixer_btn_fx"
        )

        ConsoleDropdownBtn(
            label = "FX SENDS",
            highlighted = track.sendReverb > 0.01f || track.sendDelay > 0.01f,
            expanded = sendsExpanded,
            onClick = { sendsExpanded = !sendsExpanded },
            testTag = "mixer_btn_sends"
        )

        if (sendsExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xFF041A14))
                    .border(0.75.dp, AccentAmberSoft.copy(alpha = 0.6f), RoundedCornerShape(5.dp))
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text("REV ${(track.sendReverb * 100).toInt()}%", fontSize = 7.2.sp, color = AccentAmber)
                HorizontalGrooveSlider(track.sendReverb, 0f..1f, { s -> onUpdate { it.copy(sendReverb = s) } })
                Text("DLY ${(track.sendDelay * 100).toInt()}%", fontSize = 7.2.sp, color = AccentCyan)
                HorizontalGrooveSlider(track.sendDelay, 0f..1f, { s -> onUpdate { it.copy(sendDelay = s) } })
            }
        }
    }
}

@Composable
private fun EmeraldMasterChannelStrip(
    master: MasterParams,
    peakL: Float,
    peakR: Float,
    autoMixOn: Boolean,
    monoActive: Boolean,
    dimActive: Boolean,
    phonesMode: Boolean,
    onTogglePhones: () -> Unit,
    onToggleMono: () -> Unit,
    onToggleDim: () -> Unit,
    onRunAutoMix: () -> Unit,
    onUpdateMaster: ((MasterParams) -> MasterParams) -> Unit
) {
    val gainDb = if (master.gain <= 0.001f) "-∞" else String.format("%+.1f", 20f * log10(master.gain))
    Column(
        modifier = Modifier
            .width(126.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(9.dp))
            .background(EmeraldMasterBg)
            .border(1.3.dp, GoldBorderBrush, RoundedCornerShape(9.dp))
            .padding(horizontal = 7.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            "MASTER",
            fontFamily = PlayfairDisplayFont,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = AccentGoldBright,
            letterSpacing = 1.sp
        )

        LuxuryDialKnob(
            label = "LEVEL",
            value = master.gain,
            valueRange = 0f..1.2f,
            onValueChange = { g -> onUpdateMaster { it.copy(gain = g) } },
            displayValue = "$gainDb dB",
            size = 44.dp,
            ringColor = AccentGoldBright
        )

        // Dual L / R Emerald LED Meter
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF031712))
                .border(0.8.dp, AccentAmberSoft.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            EmeraldVerticalLedColumn(peakL, "L", Modifier.weight(1f).fillMaxHeight())
            Spacer(Modifier.width(6.dp))
            EmeraldVerticalLedColumn(peakR, "R", Modifier.weight(1f).fillMaxHeight())
        }

        // Headphones / Speaker toggle row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(22.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (phonesMode) AccentAmber.copy(alpha = 0.25f) else Color(0xFF072B22))
                    .border(0.8.dp, if (phonesMode) AccentGoldBright else Color(0xFF285F50), RoundedCornerShape(4.dp))
                    .clickable(onClick = onTogglePhones),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Headphones, contentDescription = "Headphones", tint = if (phonesMode) AccentGoldBright else TextSecondary, modifier = Modifier.size(12.dp))
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(22.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (!phonesMode) AccentAmber.copy(alpha = 0.25f) else Color(0xFF072B22))
                    .border(0.8.dp, if (!phonesMode) AccentGoldBright else Color(0xFF285F50), RoundedCornerShape(4.dp))
                    .clickable(onClick = onTogglePhones),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.VolumeUp, contentDescription = "Speakers", tint = if (!phonesMode) AccentGoldBright else TextSecondary, modifier = Modifier.size(12.dp))
            }
        }

        // MONO / DIM row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            StripMiniBtn("MONO", monoActive, AccentAmber, Modifier.weight(1f), onClick = onToggleMono)
            StripMiniBtn("DIM", dimActive, AccentCyan, Modifier.weight(1f), onClick = onToggleDim)
        }

        // Glowing AUTO MIX ON button
        LuxuryTogglePill(
            text = if (autoMixOn) "AUTO MIX ON" else "AUTO MIX",
            active = autoMixOn,
            onClick = onRunAutoMix,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auto_mix_btn")
        )
    }
}

@Composable
private fun EmeraldVerticalLedColumn(
    level: Float,
    label: String,
    modifier: Modifier = Modifier
) {
    val norm = level.coerceIn(0f, 1.0f)
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(modifier = Modifier.weight(1f).width(14.dp)) {
            val segs = 18
            val gap = 2.2f
            val segH = (size.height - gap * (segs - 1)) / segs
            val lit = (norm * segs).roundToInt()
            for (i in 0 until segs) {
                val sy = size.height - (i + 1) * segH - i * gap
                val c = when {
                    i >= 15 -> Color(0xFFE54D42)
                    i >= 12 -> Color(0xFFFFC145)
                    else -> Color(0xFF2BF28A)
                }
                drawRoundRect(
                    color = if (i < lit) c else c.copy(alpha = 0.14f),
                    topLeft = Offset(0f, sy),
                    size = Size(size.width, segH),
                    cornerRadius = CornerRadius(2f, 2f)
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(label, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = AccentAmber)
    }
}

@Composable
private fun MiniGoldKnob(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    defaultValue: Float,
    bipolar: Boolean,
    knobSize: Dp = 26.dp,
    onValueChange: (Float) -> Unit
) {
    val currentVal by rememberUpdatedState(value)
    val currentChange by rememberUpdatedState(onValueChange)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val norm = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.widthIn(min = 34.dp)
    ) {
        Box(
            modifier = Modifier
                .size(knobSize + 6.dp)
                .pointerInput(valueRange) {
                    detectTapGestures(onDoubleTap = { currentChange(defaultValue) })
                }
                .pointerInput(valueRange) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val delta = -dragAmount.y / 110f
                        val nextN = (((currentVal - valueRange.start) / span) + delta).coerceIn(0f, 1f)
                        currentChange(valueRange.start + nextN * span)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(knobSize)) {
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)
                val arcR = r - 1.5.dp.toPx()
                val tl = Offset(c.x - arcR, c.y - arcR)
                val sz = Size(arcR * 2f, arcR * 2f)

                drawArc(Color(0xFF153D32), 135f, 270f, false, tl, sz, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                val vs = if (bipolar) 270f else 135f
                val vw = if (bipolar) (norm - 0.5f) * 270f else norm * 270f
                drawArc(AccentGoldBright, vs, vw, false, tl, sz, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))

                val capR = r - 4.dp.toPx()
                drawCircle(
                    brush = Brush.verticalGradient(listOf(Color(0xFF28584A), Color(0xFF0A241D)), c.y - capR, c.y + capR),
                    radius = capR,
                    center = c
                )
                drawCircle(AccentAmberSoft.copy(alpha = 0.75f), capR, c, style = Stroke(0.9.dp.toPx()))

                val ang = Math.toRadians((135f + norm * 270f).toDouble())
                val p1 = Offset(c.x + cos(ang).toFloat() * (capR * 0.25f), c.y + sin(ang).toFloat() * (capR * 0.25f))
                val p2 = Offset(c.x + cos(ang).toFloat() * (capR - 1.2.dp.toPx()), c.y + sin(ang).toFloat() * (capR - 1.2.dp.toPx()))
                drawLine(AccentGoldBright, p1, p2, strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        Text(text = label, fontSize = 7.2.sp, color = TextSecondary, maxLines = 1)
    }
}

@Composable
private fun StripMiniBtn(
    label: String,
    active: Boolean,
    activeColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(21.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) activeColor else Color(0xFF0A2F25))
            .border(0.9.dp, if (active) activeColor else Color(0xFF286252), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .testTag("mixer_btn_${label.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = if (label.length > 2) 7.sp else 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) Color(0xFF041C16) else TextPrimary
        )
    }
}

@Composable
private fun ConsoleDropdownBtn(
    label: String,
    highlighted: Boolean,
    expanded: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (highlighted) Color(0xFF2B2310) else Color(0xFF082B22))
            .border(0.85.dp, if (highlighted) AccentGoldBright else Color(0xFF296050), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 5.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 6.8.sp,
            fontWeight = FontWeight.Bold,
            color = if (highlighted) AccentGoldBright else TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Icon(
            if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
            contentDescription = label,
            tint = if (highlighted) AccentAmber else TextMuted,
            modifier = Modifier.size(11.dp)
        )
    }
}
