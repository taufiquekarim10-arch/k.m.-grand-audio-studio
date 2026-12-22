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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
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
import com.example.ui.components.HorizontalGrooveSlider
import com.example.ui.theme.*
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.sin

private val ConsoleStripBg = Brush.verticalGradient(
    listOf(Color(0xFF1D222E), Color(0xFF151923), Color(0xFF11151E))
)
private val GoldCapBrush = Brush.horizontalGradient(
    listOf(Color(0xFFB89254), Color(0xFFF3D9A6), Color(0xFFBA9456))
)
private val GoldPillBrush = Brush.verticalGradient(
    listOf(Color(0xFFEDD097), Color(0xFFC89D58))
)

/**
 * Luxury Midnight-Navy & Brushed-Gold Console Mixer matching the user's official channel mockup:
 * 2x2 gold-ringed EQ knobs (HIGH, MID, MID Freq, LOW), M / S buttons + MON / Arm micro controls,
 * PAN rotary knob, luminous steel-blue vertical level meter + gold capsule fader thumb,
 * and INSERTS v / FX SENDS v footer dropdowns.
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
            .background(Color(0xFF0D1017))
            .padding(horizontal = 3.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (state.tracks.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxHeight().widthIn(min = 240.dp).padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No tracks yet — tap ADD in Arrange to create your first channel.",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
            } else {
                state.tracks.forEach { track ->
                    GoldConsoleChannelStrip(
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

        // Right-pinned Master Strip in matching Midnight-Navy & Champagne Gold
        GoldMasterChannelStrip(
            master = state.master,
            peakL = state.meters.masterPeakL,
            peakR = state.meters.masterPeakR,
            onRunAutoMix = onRunAutoMix,
            onUpdateMaster = onUpdateMaster
        )
    }
}

@Composable
private fun GoldConsoleChannelStrip(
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
    val volDb = if (track.volume <= 0.001f) "-inf" else String.format("%+.1f", 20f * log10(track.volume))

    Column(
        modifier = Modifier
            .width(86.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(8.dp))
            .background(ConsoleStripBg)
            .border(
                width = if (isSelected) 1.3.dp else 0.9.dp,
                color = if (isSelected) AccentAmber else Color(0xFF2B3242),
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onSelect)
            .padding(horizontal = 5.dp, vertical = 4.dp)
            .verticalScroll(scrollState)
            .testTag("mixer_strip_${track.name.lowercase().replace(' ', '_')}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Subtle track name header
        Text(
            text = track.name,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isSelected) AccentGoldBright else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // Gold top divider hairline
        Box(
            Modifier
                .fillMaxWidth(0.85f)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, AccentAmberSoft.copy(alpha = 0.65f), Color.Transparent)))
        )

        // 2x2 Gold-Ringed EQ Rotary Knobs: HIGH, MID / MID Freq, LOW
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            MiniGoldKnob(
                label = "MID Freq",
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

        // M / S pill buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StripMiniBtn("M", track.muted, AccentRed, Modifier.weight(1f)) {
                onUpdate { it.copy(muted = !it.muted) }
            }
            StripMiniBtn("S", track.solo, AccentAmber, Modifier.weight(1f)) {
                onUpdate { it.copy(solo = !it.solo) }
            }
        }

        // Compact MON / ARM row (preserves live monitoring & record arm!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StripMiniBtn("MON", track.monitor, AccentGreen, Modifier.weight(1f), onClick = onToggleMonitor)
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(21.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (track.armed) AccentRed.copy(alpha = 0.25f) else Color(0xFF1D222F))
                    .border(1.dp, if (track.armed) AccentRed else Color(0xFF333B4E), RoundedCornerShape(4.dp))
                    .clickable { onUpdate { it.copy(armed = !it.armed) } }
                    .testTag("mixer_btn_arm"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, AccentRed, CircleShape)
                        .background(if (track.armed) AccentRed else Color.Transparent)
                )
            }
        }

        // Centered PAN gold knob
        MiniGoldKnob(
            label = "PAN",
            value = track.pan,
            valueRange = -1f..1f,
            defaultValue = 0f,
            bipolar = true,
            knobSize = 28.dp,
            onValueChange = { p -> onUpdate { it.copy(pan = p) } }
        )

        // Luminous Blue Vertical Meter + Brushed-Gold Capsule Fader Thumb
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LuminousBlueMeter(
                level = peakLevel,
                modifier = Modifier
                    .width(12.dp)
                    .fillMaxHeight()
                    .padding(vertical = 4.dp)
            )
            GoldCapsuleFader(
                value = track.volume,
                valueRange = 0f..1.2f,
                onValueChange = { v -> onUpdate { it.copy(volume = v) } },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        // Subtle dB readout
        Text(
            text = "$volDb dB",
            fontSize = 8.5.sp,
            color = if (isSelected) AccentGoldBright else LcdText.copy(alpha = 0.85f),
            fontWeight = FontWeight.Medium
        )

        // Bottom INSERTS v button -> opens FX List directly for this track
        ConsoleDropdownBtn(
            label = if (track.fx.activeCount() > 0) "INSERTS (${track.fx.activeCount()})" else "INSERTS",
            highlighted = track.fx.activeCount() > 0,
            expanded = false,
            onClick = onOpenFx,
            testTag = "mixer_btn_fx"
        )

        // FX SENDS v button -> toggles inline Reverb/Delay send sliders
        ConsoleDropdownBtn(
            label = "FX SENDS",
            highlighted = track.sendReverb > 0.02f || track.sendDelay > 0.02f,
            expanded = sendsExpanded,
            onClick = { sendsExpanded = !sendsExpanded },
            testTag = "mixer_btn_sends"
        )

        if (sendsExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xFF10141D))
                    .border(0.75.dp, Color(0xFF2B3447), RoundedCornerShape(5.dp))
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text("REV ${(track.sendReverb * 100).toInt()}%", fontSize = 7.5.sp, color = AccentAmber)
                HorizontalGrooveSlider(track.sendReverb, 0f..1f, { s -> onUpdate { it.copy(sendReverb = s) } })
                Text("DLY ${(track.sendDelay * 100).toInt()}%", fontSize = 7.5.sp, color = AccentCyan)
                HorizontalGrooveSlider(track.sendDelay, 0f..1f, { s -> onUpdate { it.copy(sendDelay = s) } })
            }
        }
    }
}

@Composable
private fun GoldMasterChannelStrip(
    master: MasterParams,
    peakL: Float,
    peakR: Float,
    onRunAutoMix: () -> Unit,
    onUpdateMaster: ((MasterParams) -> MasterParams) -> Unit
) {
    val gainDb = if (master.gain <= 0.001f) "-inf" else String.format("%+.1f", 20f * log10(master.gain))
    Column(
        modifier = Modifier
            .width(96.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(8.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF24211E), Color(0xFF141822), Color(0xFF0F131C))))
            .border(1.2.dp, AccentAmberSoft.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            "MASTER",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = AccentGoldBright,
            letterSpacing = 0.8.sp
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(GoldPillBrush)
                .border(0.8.dp, Color(0xFFFFE5B4), RoundedCornerShape(5.dp))
                .clickable(onClick = onRunAutoMix)
                .testTag("auto_mix_btn"),
            contentAlignment = Alignment.Center
        ) {
            Text("AUTO MIX", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF151820))
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LuminousBlueMeter(peakL, Modifier.width(9.dp).fillMaxHeight().padding(vertical = 4.dp))
            LuminousBlueMeter(peakR, Modifier.width(9.dp).fillMaxHeight().padding(vertical = 4.dp))
            GoldCapsuleFader(
                value = master.gain,
                valueRange = 0f..1.2f,
                onValueChange = { g -> onUpdateMaster { it.copy(gain = g) } },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }

        Text(
            text = "$gainDb dB",
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = AccentGoldBright
        )
    }
}

@Composable
private fun MiniGoldKnob(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    defaultValue: Float,
    bipolar: Boolean,
    knobSize: Dp = 27.dp,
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

                // Dark metallic track ring
                drawArc(Color(0xFF2F3647), 135f, 270f, false, tl, sz, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                // Champagne gold value arc
                val vs = if (bipolar) 270f else 135f
                val vw = if (bipolar) (norm - 0.5f) * 270f else norm * 270f
                drawArc(AccentAmber, vs, vw, false, tl, sz, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))

                // Inner obsidian cap
                val capR = r - 4.dp.toPx()
                drawCircle(
                    brush = Brush.verticalGradient(listOf(Color(0xFF2E3342), Color(0xFF141822)), c.y - capR, c.y + capR),
                    radius = capR,
                    center = c
                )
                drawCircle(AccentAmberSoft.copy(alpha = 0.5f), capR, c, style = Stroke(0.8.dp.toPx()))

                // Gold pointer needle
                val ang = Math.toRadians((135f + norm * 270f).toDouble())
                val p1 = Offset(c.x + cos(ang).toFloat() * (capR * 0.25f), c.y + sin(ang).toFloat() * (capR * 0.25f))
                val p2 = Offset(c.x + cos(ang).toFloat() * (capR - 1.2.dp.toPx()), c.y + sin(ang).toFloat() * (capR - 1.2.dp.toPx()))
                drawLine(AccentGoldBright, p1, p2, strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        Text(
            text = label,
            fontSize = 7.5.sp,
            color = TextSecondary,
            maxLines = 1
        )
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
            .background(if (active) activeColor else Color(0xFF1D222F))
            .border(1.dp, if (active) activeColor else Color(0xFF333B4E), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .testTag("mixer_btn_${label.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = if (label.length > 2) 7.5.sp else 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) Color(0xFF121620) else TextPrimary
        )
    }
}

@Composable
private fun LuminousBlueMeter(
    level: Float,
    modifier: Modifier = Modifier
) {
    val norm = level.coerceIn(0f, 1.0f)
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(Color(0xFF0C1018))
            .border(0.75.dp, Color(0xFF283247), RoundedCornerShape(3.dp))
            .padding(1.5.dp)
    ) {
        val barH = size.height * norm
        if (barH > 1f) {
            val topY = size.height - barH
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFB5D6FF), Color(0xFF6BA2EB), Color(0xFF2C4A78)),
                    startY = topY,
                    endY = size.height
                ),
                topLeft = Offset(0f, topY),
                size = Size(size.width, barH),
                cornerRadius = CornerRadius(2.dp.toPx())
            )
            // Soft luminous top peak cap
            drawRect(
                color = if (norm > 0.94f) AccentRed else Color(0xFFE5F1FF),
                topLeft = Offset(0f, topY),
                size = Size(size.width, 2.dp.toPx())
            )
        }
    }
}

@Composable
private fun GoldCapsuleFader(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1.2f,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnChange by rememberUpdatedState(onValueChange)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val currentNorm by rememberUpdatedState(((value - valueRange.start) / span).coerceIn(0f, 1f))
    val norm = currentNorm

    Box(
        modifier = modifier
            .pointerInput(valueRange) {
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitPointerEvent().changes.firstOrNull { it.pressed && !it.previousPressed } ?: continue
                        val topPad = 14.dp.toPx()
                        val usableH = (size.height - 28.dp.toPx()).coerceAtLeast(1f)
                        val thumbY = topPad + (1f - currentNorm) * usableH
                        if (abs(down.position.y - thumbY) > 28.dp.toPx()) {
                            continue
                        }
                        down.consume()
                        val pid = down.id
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == pid } ?: break
                            if (!ch.pressed) break
                            ch.consume()
                            val n = 1f - ((ch.position.y - topPad) / usableH).coerceIn(0f, 1f)
                            currentOnChange(valueRange.start + n * span)
                        }
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val topPad = 14.dp.toPx()
            val botPad = 14.dp.toPx()
            val trackH = (size.height - topPad - botPad).coerceAtLeast(10f)

            // Recessed vertical slot
            drawRoundRect(
                color = Color(0xFF0A0D13),
                topLeft = Offset(cx - 2.dp.toPx(), topPad),
                size = Size(4.dp.toPx(), trackH),
                cornerRadius = CornerRadius(2.dp.toPx())
            )

            // Delicate horizontal tick ladder on both sides
            val ticks = 18
            for (i in 0..ticks) {
                val ty = topPad + (i.toFloat() / ticks) * trackH
                val major = i % 3 == 0
                val half = if (major) 13.dp.toPx() else 9.dp.toPx()
                val col = if (i == 3) AccentAmber else Color(0xFF475066)
                drawLine(col, Offset(cx - half, ty), Offset(cx - 5.dp.toPx(), ty), 1.dp.toPx())
                drawLine(col, Offset(cx + 5.dp.toPx(), ty), Offset(cx + half, ty), 1.dp.toPx())
            }

            // Brushed-gold capsule fader thumb matching mockup
            val thumbY = topPad + (1f - norm) * trackH
            val capW = 30.dp.toPx().coerceAtMost(size.width - 2.dp.toPx())
            val capH = 18.dp.toPx()
            val capTop = thumbY - capH / 2f

            drawRoundRect(
                color = Color.Black.copy(alpha = 0.6f),
                topLeft = Offset(cx - capW / 2f, capTop + 2.dp.toPx()),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(9.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFF1A1E28),
                topLeft = Offset(cx - capW / 2f, capTop),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(9.dp.toPx())
            )
            drawRoundRect(
                brush = GoldCapBrush,
                topLeft = Offset(cx - capW / 2f, capTop),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(9.dp.toPx()),
                style = Stroke(width = 1.6.dp.toPx())
            )
            // Center brushed gold indicator stripe
            drawLine(
                brush = GoldCapBrush,
                start = Offset(cx - capW * 0.28f, thumbY),
                end = Offset(cx + capW * 0.28f, thumbY),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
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
            .background(if (highlighted) Color(0xFF262118) else Color(0xFF171B26))
            .border(0.9.dp, if (highlighted) AccentAmberSoft else Color(0xFF313A4D), RoundedCornerShape(4.dp))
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
