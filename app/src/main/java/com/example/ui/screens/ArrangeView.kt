package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.components.HorizontalGrooveSlider
import com.example.ui.components.VerticalHardwareFader
import com.example.ui.components.VerticalLedMeter
import com.example.ui.theme.*
import kotlin.math.ceil
import kotlin.math.max

/**
 * Authentic Audio Evolution Mobile Studio Arrange Timeline (Image 2):
 * - Left fixed panel showing selected track inspector (`Track Name`, `[-> Routing]`, `M`/`S`, `O` Arm, `PAN` slider, page dots)
 * - Right scrollable timeline with slate-teal time ruler + bright green inverted triangle playhead
 * - Colored waveform clips (crimson, magenta, violet, royal blue) + floating `+` add track button
 */
@Composable
fun ArrangeView(
    state: StudioUiState,
    onSelectTrack: (String) -> Unit,
    onOpenTrackFx: (String) -> Unit,
    onUpdateTrack: (String, (StudioTrack) -> StudioTrack) -> Unit,
    onCycleRouting: (String) -> Unit,
    onSelectClip: (String?) -> Unit,
    onMoveClip: (String, Double) -> Unit,
    onSeek: (Double) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onAddTrack: () -> Unit,
    onOpenMixer: () -> Unit,
    onOpenTunePro: () -> Unit,
    onToggleMonitor: (String) -> Unit,
    onDenoiseClip: () -> Unit,
    onNormalizeClip: () -> Unit,
    onSplitClip: () -> Unit,
    onDuplicateClip: () -> Unit,
    onDeleteClip: () -> Unit,
    onDeleteTrack: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()
    val density = LocalDensity.current
    val pxPerSec = state.timelineZoomPxPerSec
    val dpPerSec = with(density) { pxPerSec.toDp() }
    val selectedTrack = state.tracks.find { it.id == state.selectedTrackId } ?: state.tracks.firstOrNull()

    val rulerHeight = 40.dp
    val rowHeight = 62.dp

    val maxClipEnd = state.tracks.flatMap { it.clips }.maxOfOrNull { it.endSec } ?: 16.0
    val timelineTotalSec = max(28.0, ceil(maxClipEnd + 10.0))
    val gridWidthDp: Dp = dpPerSec * timelineTotalSec.toFloat()

    Box(modifier = modifier.fillMaxSize().background(ChassisDeep)) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Left Fixed Tall Scrollable Channel Strip Inspector (exact workflow from user's video, Audio Evolution palette!)
            Column(
                modifier = Modifier
                    .width(128.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF2B2B2B))
                    .border(width = 1.dp, color = BevelDark),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (selectedTrack != null) {
                    val accent = Color(selectedTrack.colorHex)
                    Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(accent))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Top Pan + Routing strip
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF232323))
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            HorizontalGrooveSlider(
                                value = selectedTrack.pan,
                                valueRange = -1f..1f,
                                onValueChange = { p -> onUpdateTrack(selectedTrack.id) { it.copy(pan = p) } }
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onCycleRouting(selectedTrack.id) }
                                    .padding(horizontal = 3.dp, vertical = 1.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(selectedTrack.routing.label, style = MaterialTheme.typography.labelSmall, fontSize = 8.5.sp, color = AccentAmber)
                                Text(
                                    "TUNE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 8.5.sp,
                                    color = AccentGreen,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable(onClick = onOpenTunePro)
                                )
                            }
                        }

                        // Tall scrollable vertical fader + buttons + meter (228dp throw like the video!)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(228.dp)
                                .padding(horizontal = 3.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.width(34.dp).fillMaxHeight(),
                                verticalArrangement = Arrangement.SpaceEvenly,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                ArrangeSideBtn("M", selectedTrack.muted, AccentRed) {
                                    onUpdateTrack(selectedTrack.id) { it.copy(muted = !it.muted) }
                                }
                                ArrangeSideBtn("S", selectedTrack.solo, AccentAmber) {
                                    onUpdateTrack(selectedTrack.id) { it.copy(solo = !it.solo) }
                                }
                                ArrangeSideBtn("MON", selectedTrack.monitor, AccentGreen) {
                                    onToggleMonitor(selectedTrack.id)
                                }
                                ArrangeSideBtn("FX", selectedTrack.fx.activeCount() > 0, AccentAmber) {
                                    onOpenTrackFx(selectedTrack.id)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(if (selectedTrack.armed) AccentRed.copy(alpha = 0.28f) else Color(0xFF383838))
                                        .border(1.5.dp, if (selectedTrack.armed) AccentRed else Color(0xFF555555), CircleShape)
                                        .clickable { onUpdateTrack(selectedTrack.id) { it.copy(armed = !it.armed) } }
                                        .testTag("arrange_arm_btn"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(Modifier.size(11.dp).clip(CircleShape).background(AccentRed))
                                }
                            }

                            VerticalHardwareFader(
                                value = selectedTrack.volume,
                                onValueChange = { v -> onUpdateTrack(selectedTrack.id) { it.copy(volume = v) } },
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )

                            VerticalLedMeter(
                                level = state.meters.trackPeaks[selectedTrack.id] ?: 0f,
                                segments = 28,
                                modifier = Modifier.width(11.dp).fillMaxHeight().padding(vertical = 6.dp)
                            )
                        }

                        // Scrollable Inspector Drawers below the tall fader (Routing / Inserts / Sends / EQ!)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF222222))
                                .padding(horizontal = 5.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            InspectorDrawerRow("Routing", selectedTrack.routing.label) { onCycleRouting(selectedTrack.id) }
                            InspectorDrawerRow("Insert FX", "${selectedTrack.fx.activeCount()} Active") { onOpenTrackFx(selectedTrack.id) }

                            Text("SEND A • REVERB", fontSize = 8.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
                            HorizontalGrooveSlider(
                                value = selectedTrack.sendReverb,
                                onValueChange = { s -> onUpdateTrack(selectedTrack.id) { it.copy(sendReverb = s) } }
                            )
                            Text("SEND B • DELAY", fontSize = 8.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
                            HorizontalGrooveSlider(
                                value = selectedTrack.sendDelay,
                                onValueChange = { s -> onUpdateTrack(selectedTrack.id) { it.copy(sendDelay = s) } }
                            )

                            Text("CHANNEL EQ", fontSize = 8.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
                            Text("Hi", fontSize = 7.5.sp, color = TextMuted)
                            HorizontalGrooveSlider(
                                value = selectedTrack.fx.eq3Band.highGainDb,
                                valueRange = -15f..15f,
                                onValueChange = { g -> onUpdateTrack(selectedTrack.id) { it.copy(fx = it.fx.copy(eq3Band = it.fx.eq3Band.copy(enabled = true, highGainDb = g))) } }
                            )
                            Text("Low", fontSize = 7.5.sp, color = TextMuted)
                            HorizontalGrooveSlider(
                                value = selectedTrack.fx.eq3Band.lowGainDb,
                                valueRange = -15f..15f,
                                onValueChange = { g -> onUpdateTrack(selectedTrack.id) { it.copy(fx = it.fx.copy(eq3Band = it.fx.eq3Band.copy(enabled = true, lowGainDb = g))) } }
                            )
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 32.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (state.tracks.size > 1) AccentRed.copy(alpha = 0.16f) else Color(0xFF282828))
                                    .border(1.dp, if (state.tracks.size > 1) AccentRed.copy(alpha = 0.7f) else Color(0xFF3E3E3E), RoundedCornerShape(3.dp))
                                    .clickable(enabled = state.tracks.size > 1) { onDeleteTrack(selectedTrack.id) }
                                    .padding(horizontal = 6.dp, vertical = 5.dp)
                                    .testTag("delete_channel_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete channel",
                                        tint = if (state.tracks.size > 1) AccentRed else TextMuted,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "DEL CHANNEL",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (state.tracks.size > 1) AccentRed else TextMuted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Bottom matte charcoal Track Footer (tap to jump to full Mixer)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF202020))
                            .border(width = 0.5.dp, color = BevelDark)
                            .clickable(onClick = onOpenMixer)
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedTrack.name,
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text("▸", color = AccentAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Right Scrollable Timeline Area
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .horizontalScroll(hScroll)
            ) {
                // Slate-teal Time Ruler with green inverted triangle playhead (Image 2!)
                Box(
                    modifier = Modifier
                        .width(gridWidthDp)
                        .height(rulerHeight)
                        .background(RulerTeal)
                        .border(width = 1.dp, color = BevelDark)
                        .pointerInput(pxPerSec) {
                            detectTapGestures { pos -> onSeek((pos.x / pxPerSec).toDouble()) }
                        }
                        .testTag("time_ruler")
                ) {
                    val beatSec = 60.0 / state.bpm.coerceIn(40, 240)
                    val barSec = beatSec * 4.0
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        var sec = 0.0
                        while (sec <= timelineTotalSec) {
                            val x = (sec * pxPerSec).toFloat()
                            drawLine(Color.White.copy(alpha = 0.45f), Offset(x, size.height * 0.55f), Offset(x, size.height), 1.dp.toPx())
                            sec += barSec
                        }
                        // Signature green inverted triangle playhead!
                        val px = (state.playheadSec * pxPerSec).toFloat()
                        val tri = Path().apply {
                            moveTo(px - 10.dp.toPx(), 2.dp.toPx())
                            lineTo(px + 10.dp.toPx(), 2.dp.toPx())
                            lineTo(px, size.height)
                            close()
                        }
                        drawPath(tri, AccentGreen)
                    }
                    var secLbl = 0
                    while (secLbl <= timelineTotalSec.toInt()) {
                        if (secLbl % 5 == 0) {
                            val mm = secLbl / 60
                            val ss = secLbl % 60
                            Text(
                                text = String.format("%d:%02d", mm, ss),
                                style = MaterialTheme.typography.labelMedium,
                                fontSize = 10.sp,
                                color = Color.White,
                                modifier = Modifier.offset(x = dpPerSec * secLbl.toFloat() + 3.dp, y = 2.dp)
                            )
                        }
                        secLbl += 5
                    }
                    var barPos = 0.0; var barIdx = 1
                    while (barPos < timelineTotalSec) {
                        if (barIdx % 2 == 1) {
                            Text(
                                text = "$barIdx",
                                style = MaterialTheme.typography.labelMedium,
                                fontSize = 11.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.offset(x = dpPerSec * barPos.toFloat() + 3.dp, y = 20.dp)
                            )
                        }
                        barPos += barSec; barIdx++
                    }
                }

                // Track Lanes + Colored Waveform Clips
                Box(
                    modifier = Modifier
                        .width(gridWidthDp)
                        .weight(1f)
                        .verticalScroll(vScroll)
                ) {
                    val totalH = rowHeight * state.tracks.size + 48.dp
                    val beatSec = 60.0 / state.bpm.coerceIn(40, 240)
                    val barSec = beatSec * 4.0

                    Canvas(modifier = Modifier.width(gridWidthDp).height(totalH)) {
                        var sec = 0.0
                        while (sec <= timelineTotalSec) {
                            val x = (sec * pxPerSec).toFloat()
                            drawLine(Color(0xFF282828), Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
                            sec += barSec
                        }
                        for (i in 0..state.tracks.size) {
                            val y = i * rowHeight.toPx()
                            drawLine(Color(0xFF333333), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                        }
                    }

                    Column(modifier = Modifier.width(gridWidthDp)) {
                        state.tracks.forEach { track ->
                            Box(
                                modifier = Modifier
                                    .width(gridWidthDp)
                                    .height(rowHeight)
                                    .background(if (track.id == state.selectedTrackId) Color.White.copy(alpha = 0.04f) else Color.Transparent)
                                    .clickable { onSelectTrack(track.id); onSelectClip(null) }
                            ) {
                                track.clips.forEach { clip ->
                                    AeClipBlock(
                                        clip = clip,
                                        isSelected = clip.id == state.selectedClipId,
                                        pxPerSec = pxPerSec,
                                        dpPerSec = dpPerSec,
                                        height = rowHeight - 2.dp,
                                        onSelect = { onSelectTrack(track.id); onSelectClip(clip.id) },
                                        onDragDeltaSec = { d -> onMoveClip(clip.id, d) }
                                    )
                                }
                            }
                        }
                    }

                    // Green vertical playhead line across timeline
                    Box(
                        modifier = Modifier
                            .offset(x = dpPerSec * state.playheadSec.toFloat())
                            .width(2.dp)
                            .height(totalH)
                            .background(AccentGreen)
                    )
                }
            }
        }

        // BandLab-style Tap-a-Clip Floating Quick Action Bar (Denoise, Normalize, Split, Dup, Del)
        val selectedClip = remember(state.selectedClipId, state.tracks) {
            state.tracks.flatMap { it.clips }.find { it.id == state.selectedClipId }
        }
        if (selectedClip != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp, start = 136.dp, end = 128.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xEE1F1F1F))
                    .border(1.dp, AccentAmber.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("clip_quick_menu"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                ClipQuickBtn("Denoise", Icons.Filled.AutoFixHigh, AccentGreen, "clip_btn_denoise", onDenoiseClip)
                ClipQuickBtn("Normalize", Icons.Filled.GraphicEq, AccentAmber, "clip_btn_normalize", onNormalizeClip)
                ClipQuickBtn("Split", Icons.Filled.ContentCut, TextPrimary, "clip_btn_split", onSplitClip)
                ClipQuickBtn("Dup", Icons.Filled.ContentCopy, TextPrimary, "clip_btn_dup", onDuplicateClip)
                ClipQuickBtn("Del", Icons.Filled.DeleteOutline, AccentRed, "clip_btn_del", onDeleteClip)
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .clickable { onSelectClip(null) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Clip Menu", tint = TextMuted, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Bottom-right Zoom & `+` Add Track Floating Controls (matching Image 2 `+` square!)
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SmallSquareFab(Icons.Filled.ZoomOut, "Zoom out", onZoomOut)
            SmallSquareFab(Icons.Filled.ZoomIn, "Zoom in", onZoomIn)
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(Color(0xAA181818))
                    .border(1.5.dp, Color.White)
                    .clickable(onClick = onAddTrack)
                    .testTag("add_track_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Track", tint = Color.White)
            }
        }
    }
}

@Composable
private fun InspectorDrawerRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(Color(0xFF313131))
            .border(1.dp, Color(0xFF141414), RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 8.5.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
        Text(value, fontSize = 8.sp, color = AccentAmber, maxLines = 1)
    }
}

@Composable
private fun ClipQuickBtn(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(30.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF2E2E2E))
            .border(1.dp, Color(0xFF444444), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(14.dp))
        Text(label, fontSize = 9.5.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SmallSquareFab(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .background(Color(0xAA242424))
            .border(1.dp, Color(0xFF555555))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = AccentAmber, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun AeClipBlock(
    clip: AudioClip,
    isSelected: Boolean,
    pxPerSec: Float,
    dpPerSec: Dp,
    height: Dp,
    onSelect: () -> Unit,
    onDragDeltaSec: (Double) -> Unit
) {
    val currentMove by rememberUpdatedState(onDragDeltaSec)
    val baseColor = Color(clip.colorHex)
    val widthDp = (dpPerSec * clip.durationSec.toFloat()).coerceAtLeast(36.dp)

    Box(
        modifier = Modifier
            .offset(x = dpPerSec * clip.startSec.toFloat(), y = 1.dp)
            .width(widthDp)
            .height(height)
            .background(baseColor)
            .border(if (isSelected) 2.dp else 1.dp, if (isSelected) AccentAmber else Color.Black.copy(alpha = 0.6f))
            .pointerInput(clip.id) { detectTapGestures { onSelect() } }
            .pointerInput(clip.id, pxPerSec) {
                detectHorizontalDragGestures { change, dragAmount ->
                    change.consume()
                    onSelect()
                    currentMove((dragAmount / pxPerSec).toDouble())
                }
            }
    ) {
        // Dark dense waveform inside solid colored Audio Evolution clip!
        Canvas(modifier = Modifier.fillMaxSize().padding(top = 12.dp, bottom = 2.dp)) {
            val peaks = clip.peaks
            if (peaks.isEmpty()) return@Canvas
            val cy = size.height / 2f
            val stepX = size.width / peaks.size.toFloat()
            for (i in peaks.indices) {
                val amp = peaks[i].coerceIn(0.05f, 1f)
                val halfH = amp * cy * 0.94f
                val x = i * stepX + stepX * 0.5f
                drawLine(Color.Black.copy(alpha = 0.62f), Offset(x, cy - halfH), Offset(x, cy + halfH), strokeWidth = max(1.2.dp.toPx(), stepX * 0.72f))
            }
        }
        Text(
            text = clip.name,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun ArrangeSideBtn(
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
            .testTag("arrange_btn_${label.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontSize = if (label.length > 2) 8.5.sp else 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) ChassisDeep else TextPrimary
        )
    }
}

