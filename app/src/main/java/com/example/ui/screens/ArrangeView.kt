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
import com.example.ui.components.HardwarePillButton
import com.example.ui.components.HorizontalGrooveSlider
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
    modifier: Modifier = Modifier
) {
    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()
    val density = LocalDensity.current
    val pxPerSec = state.timelineZoomPxPerSec
    val dpPerSec = with(density) { pxPerSec.toDp() }
    val selectedTrack = state.tracks.find { it.id == state.selectedTrackId } ?: state.tracks.firstOrNull()

    val sidebarWidth = 148.dp
    val rulerHeight = 40.dp
    val rowHeight = 62.dp

    val maxClipEnd = state.tracks.flatMap { it.clips }.maxOfOrNull { it.endSec } ?: 16.0
    val timelineTotalSec = max(28.0, ceil(maxClipEnd + 10.0))
    val gridWidthDp: Dp = dpPerSec * timelineTotalSec.toFloat()

    Box(modifier = modifier.fillMaxSize().background(ChassisDeep)) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Left Fixed Track Inspector Panel (matching Image 2 exactly!)
            Column(
                modifier = Modifier
                    .width(sidebarWidth)
                    .fillMaxHeight()
                    .background(Color(0xFF2E2E2E))
                    .border(width = 1.dp, color = BevelDark)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                if (selectedTrack != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = selectedTrack.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        // Routing button `[-> Picked Bass / Master]`
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF363636))
                                .border(1.dp, Color(0xFF141414), RoundedCornerShape(4.dp))
                                .clickable { onCycleRouting(selectedTrack.id) }
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Login, contentDescription = "Route", tint = TextPrimary, modifier = Modifier.size(16.dp))
                            Text(
                                text = selectedTrack.routing.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 11.sp,
                                color = TextPrimary,
                                maxLines = 1
                            )
                        }

                        // M & S square hardware buttons
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            HardwarePillButton(
                                "M", selectedTrack.muted, AccentRed,
                                { onUpdateTrack(selectedTrack.id) { it.copy(muted = !it.muted) } },
                                visualWidth = 58.dp, visualHeight = 32.dp, modifier = Modifier.weight(1f)
                            )
                            HardwarePillButton(
                                "S", selectedTrack.solo, AccentAmber,
                                { onUpdateTrack(selectedTrack.id) { it.copy(solo = !it.solo) } },
                                visualWidth = 58.dp, visualHeight = 32.dp, modifier = Modifier.weight(1f)
                            )
                        }

                        // Full-width Record Arm `O` button
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (selectedTrack.armed) AccentRed.copy(alpha = 0.25f) else Color(0xFF363636))
                                .border(1.dp, if (selectedTrack.armed) AccentRed else Color(0xFF141414), RoundedCornerShape(4.dp))
                                .clickable { onUpdateTrack(selectedTrack.id) { it.copy(armed = !it.armed) } }
                                .testTag("arrange_arm_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, AccentRed, CircleShape)
                                    .background(if (selectedTrack.armed) AccentRed else Color.Transparent)
                            )
                        }

                        // PAN horizontal groove slider
                        Text("PAN", style = MaterialTheme.typography.labelSmall, color = AccentAmber, fontWeight = FontWeight.Bold)
                        HorizontalGrooveSlider(
                            value = selectedTrack.pan,
                            valueRange = -1f..1f,
                            leftLabel = "L/off",
                            rightLabel = "R",
                            onValueChange = { p -> onUpdateTrack(selectedTrack.id) { it.copy(pan = p) } }
                        )

                        // Quick FX / Tune jump buttons
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF363636))
                                    .border(1.dp, AccentAmber.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                    .clickable { onOpenTrackFx(selectedTrack.id) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("FX (${selectedTrack.fx.activeCount()})", style = MaterialTheme.typography.labelSmall, color = AccentAmber, fontWeight = FontWeight.Bold)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF363636))
                                    .border(1.dp, Color(0xFF141414), RoundedCornerShape(4.dp))
                                    .clickable(onClick = onOpenTunePro),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("TUNE", style = MaterialTheme.typography.labelSmall, color = AccentGreen, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Bottom 3-dot page indicator matching Image 2 (tap to open Mixer!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenMixer)
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(TextMuted))
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.size(7.dp).clip(CircleShape).background(TextPrimary))
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.size(6.dp).clip(CircleShape).background(TextMuted))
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
