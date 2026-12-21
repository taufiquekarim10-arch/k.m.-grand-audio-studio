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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.AudioClip
import com.example.audio.StudioTrack
import com.example.audio.StudioUiState
import com.example.ui.components.HardwarePillButton
import com.example.ui.components.HorizontalLedBar
import com.example.ui.theme.*
import kotlin.math.ceil
import kotlin.math.max

@Composable
fun ArrangeView(
    state: StudioUiState,
    onSelectTrack: (String) -> Unit,
    onOpenTrackFx: (String) -> Unit,
    onUpdateTrack: (String, (StudioTrack) -> StudioTrack) -> Unit,
    onSelectClip: (String?) -> Unit,
    onMoveClip: (String, Double) -> Unit,
    onSeek: (Double) -> Unit,
    onSplit: () -> Unit,
    onDup: () -> Unit,
    onTrimLeft: () -> Unit,
    onTrimRight: () -> Unit,
    onDeleteClip: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onAddTrack: () -> Unit,
    onImportAudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()
    val density = LocalDensity.current
    val pxPerSec = state.timelineZoomPxPerSec
    val dpPerSec = with(density) { pxPerSec.toDp() }
    val headerWidth = 148.dp
    val rowHeight = 96.dp
    val rulerHeight = 32.dp

    val maxClipEnd = state.tracks.flatMap { it.clips }.maxOfOrNull { it.endSec } ?: 16.0
    val timelineTotalSec = max(24.0, ceil(maxClipEnd + 8.0))
    val gridWidthDp: Dp = dpPerSec * timelineTotalSec.toFloat()

    Column(modifier = modifier.fillMaxSize().background(ChassisDeep)) {
        // Main Split: Fixed left Track Headers + Scrollable right Grid Timeline
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            // Left Column: Corner + Track Headers
            Column(
                modifier = Modifier
                    .width(headerWidth)
                    .fillMaxHeight()
                    .background(StripSurface)
                    .border(width = 1.dp, color = BevelBorder)
            ) {
                // Ruler corner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(rulerHeight)
                        .background(ConsoleBase)
                        .border(width = 0.5.dp, color = BevelBorder)
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${state.tracks.size} TRACKS",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "dB",
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentCyan
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(vScroll)
                ) {
                    state.tracks.forEach { track ->
                        TrackHeaderCard(
                            track = track,
                            isSelected = track.id == state.selectedTrackId,
                            peakLevel = state.meters.trackPeaks[track.id] ?: 0f,
                            rowHeight = rowHeight,
                            onSelect = { onSelectTrack(track.id) },
                            onOpenFx = { onOpenTrackFx(track.id) },
                            onToggleMute = { onUpdateTrack(track.id) { it.copy(muted = !it.muted) } },
                            onToggleSolo = { onUpdateTrack(track.id) { it.copy(solo = !it.solo) } },
                            onToggleArm = { onUpdateTrack(track.id) { it.copy(armed = !it.armed) } },
                            onVolumeChange = { v -> onUpdateTrack(track.id) { it.copy(volume = v) } }
                        )
                    }
                    // Empty tap target below tracks to add a track
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clickable(onClick = onAddTrack)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(1.dp, BevelBorder, RoundedCornerShape(6.dp))
                            .testTag("arrange_add_track_row"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(16.dp))
                            Text("ADD TRACK", style = MaterialTheme.typography.labelSmall, color = AccentCyan)
                        }
                    }
                }
            }

            // Right Column: Time Ruler + Clips Grid
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .horizontalScroll(hScroll)
            ) {
                // Time Ruler (tap anywhere to seek playhead)
                Box(
                    modifier = Modifier
                        .width(gridWidthDp)
                        .height(rulerHeight)
                        .background(LcdScreenBg)
                        .border(width = 0.5.dp, color = BevelBorder)
                        .pointerInput(pxPerSec) {
                            detectTapGestures { offset ->
                                onSeek((offset.x / pxPerSec).toDouble())
                            }
                        }
                        .testTag("time_ruler")
                ) {
                    val beatSec = 60.0 / state.bpm.coerceIn(40, 240)
                    val barSec = beatSec * 4.0
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        var sec = 0.0
                        var barNum = 1
                        while (sec <= timelineTotalSec) {
                            val x = (sec * pxPerSec).toFloat()
                            drawLine(BevelBorder, Offset(x, 0f), Offset(x, size.height), 1.5.dp.toPx())
                            // Sub-beats
                            for (b in 1..3) {
                                val bx = ((sec + b * beatSec) * pxPerSec).toFloat()
                                if (bx < size.width) {
                                    drawLine(GridLineMinor, Offset(bx, size.height * 0.55f), Offset(bx, size.height), 1.dp.toPx())
                                }
                            }
                            sec += barSec
                            barNum++
                        }
                        // Playhead triangle
                        val px = (state.playheadSec * pxPerSec).toFloat()
                        drawLine(AccentCyan, Offset(px, 0f), Offset(px, size.height), 2.5.dp.toPx())
                    }
                    // Bar labels
                    var barSecPos = 0.0
                    var barLabel = 1
                    while (barSecPos < timelineTotalSec) {
                        Text(
                            text = "$barLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier
                                .offset(x = dpPerSec * barSecPos.toFloat() + 4.dp, y = 4.dp)
                        )
                        barSecPos += barSec
                        barLabel++
                    }
                }

                // Track Lanes + Waveform Clips + Continuous Playhead
                Box(
                    modifier = Modifier
                        .width(gridWidthDp)
                        .weight(1f)
                        .verticalScroll(vScroll)
                ) {
                    val totalHeightDp = rowHeight * state.tracks.size + 56.dp
                    val beatSec = 60.0 / state.bpm.coerceIn(40, 240)
                    val barSec = beatSec * 4.0

                    // Grid lines background
                    Canvas(
                        modifier = Modifier
                            .width(gridWidthDp)
                            .height(totalHeightDp)
                    ) {
                        var sec = 0.0
                        while (sec <= timelineTotalSec) {
                            val x = (sec * pxPerSec).toFloat()
                            drawLine(GridLineMajor, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
                            for (b in 1..3) {
                                val bx = ((sec + b * beatSec) * pxPerSec).toFloat()
                                drawLine(GridLineMinor, Offset(bx, 0f), Offset(bx, size.height), 0.75.dp.toPx())
                            }
                            sec += barSec
                        }
                        // Horizontal lane separators
                        for (i in 0..state.tracks.size) {
                            val y = i * rowHeight.toPx()
                            drawLine(GridLineMajor, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                        }
                    }

                    // Track lanes & clips
                    Column(modifier = Modifier.width(gridWidthDp)) {
                        state.tracks.forEach { track ->
                            Box(
                                modifier = Modifier
                                    .width(gridWidthDp)
                                    .height(rowHeight)
                                    .background(
                                        if (track.id == state.selectedTrackId) {
                                            Color(track.colorHex).copy(alpha = 0.06f)
                                        } else Color.Transparent
                                    )
                                    .clickable {
                                        onSelectTrack(track.id)
                                        onSelectClip(null)
                                    }
                            ) {
                                track.clips.forEach { clip ->
                                    TimelineClipBlock(
                                        clip = clip,
                                        isSelected = clip.id == state.selectedClipId,
                                        pxPerSec = pxPerSec,
                                        dpPerSec = dpPerSec,
                                        height = rowHeight - 8.dp,
                                        onSelect = {
                                            onSelectTrack(track.id)
                                            onSelectClip(clip.id)
                                        },
                                        onDragDeltaSec = { dSec -> onMoveClip(clip.id, dSec) }
                                    )
                                }
                            }
                        }
                    }

                    // Continuous vertical Playhead Line
                    val playheadX = dpPerSec * state.playheadSec.toFloat()
                    Box(
                        modifier = Modifier
                            .offset(x = playheadX)
                            .width(2.dp)
                            .height(totalHeightDp)
                            .background(if (state.isRecording) AccentRed else AccentCyan)
                    )
                }
            }
        }

        // Bottom Timeline Edit Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ConsoleBase)
                .border(width = 1.dp, color = BevelBorder)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ToolbarChip(stringResource(R.string.action_split), Icons.Filled.ContentCut, state.selectedClipId != null, "clip_split_btn", onSplit)
            ToolbarChip(stringResource(R.string.action_dup), Icons.Filled.ContentCopy, state.selectedClipId != null, "clip_dup_btn", onDup)
            ToolbarChip(stringResource(R.string.action_trim_left), Icons.Filled.FirstPage, state.selectedClipId != null, "clip_trim_l_btn", onTrimLeft)
            ToolbarChip(stringResource(R.string.action_trim_right), Icons.Filled.LastPage, state.selectedClipId != null, "clip_trim_r_btn", onTrimRight)
            ToolbarChip(stringResource(R.string.action_delete), Icons.Filled.Delete, state.selectedClipId != null, "clip_del_btn", onDeleteClip, AccentRed)
            Spacer(Modifier.width(4.dp))
            ToolbarChip(stringResource(R.string.action_zoom_out), Icons.Filled.ZoomOut, true, "zoom_out_btn", onZoomOut)
            ToolbarChip(stringResource(R.string.action_zoom_in), Icons.Filled.ZoomIn, true, "zoom_in_btn", onZoomIn)
            ToolbarChip(stringResource(R.string.action_add_track), Icons.Filled.Add, true, "add_track_btn", onAddTrack, AccentGreen)
            ToolbarChip(stringResource(R.string.action_import_audio), Icons.Filled.FileOpen, true, "import_audio_btn", onImportAudio, AccentCyan)
        }
    }
}

@Composable
private fun TrackHeaderCard(
    track: StudioTrack,
    isSelected: Boolean,
    peakLevel: Float,
    rowHeight: Dp,
    onSelect: () -> Unit,
    onOpenFx: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSolo: () -> Unit,
    onToggleArm: () -> Unit,
    onVolumeChange: (Float) -> Unit
) {
    val trackColor = Color(track.colorHex)
    val activeFxCount = track.fx.activeCount()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(rowHeight)
            .background(if (isSelected) ModuleSurface else StripSurface)
            .border(
                width = if (isSelected) 1.dp else 0.5.dp,
                color = if (isSelected) trackColor.copy(alpha = 0.7f) else GridLineMajor
            )
            .clickable(onClick = onSelect)
            .testTag("track_header_${track.name.lowercase().replace(' ', '_')}")
    ) {
        // Left track color stripe
        Box(
            modifier = Modifier
                .width(5.dp)
                .fillMaxHeight()
                .background(trackColor)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(horizontal = 5.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = track.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isSelected) TextPrimary else TextSecondary,
                    modifier = Modifier.weight(1f)
                )
                if (activeFxCount > 0) {
                    Text(
                        text = "$activeFxCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentCyan,
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(LcdScreenBg)
                            .padding(horizontal = 3.dp, vertical = 1.dp)
                    )
                }
            }

            // 2x2 M / S / R / FX button grid (cleanly spaced with >=48dp touch targets)
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HardwarePillButton("M", track.muted, AccentRed, onToggleMute, visualWidth = 54.dp, visualHeight = 22.dp, modifier = Modifier.weight(1f))
                    HardwarePillButton("S", track.solo, AccentSolo, onToggleSolo, visualWidth = 54.dp, visualHeight = 22.dp, modifier = Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HardwarePillButton("R", track.armed, AccentRed, onToggleArm, visualWidth = 54.dp, visualHeight = 22.dp, modifier = Modifier.weight(1f))
                    HardwarePillButton("FX", activeFxCount > 0, AccentCyan, onOpenFx, visualWidth = 54.dp, visualHeight = 22.dp, modifier = Modifier.weight(1f))
                }
            }

            // Mini LED Meter + volume fader slider
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                HorizontalLedBar(
                    level = peakLevel.coerceIn(0f, 1f),
                    segments = 16,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                )
                Slider(
                    value = track.volume,
                    onValueChange = onVolumeChange,
                    valueRange = 0f..1.2f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = trackColor,
                        activeTrackColor = trackColor,
                        inactiveTrackColor = LcdScreenBg
                    )
                )
            }
        }
    }
}

@Composable
private fun TimelineClipBlock(
    clip: AudioClip,
    isSelected: Boolean,
    pxPerSec: Float,
    dpPerSec: Dp,
    height: Dp,
    onSelect: () -> Unit,
    onDragDeltaSec: (Double) -> Unit
) {
    val currentMove by rememberUpdatedState(onDragDeltaSec)
    val clipColor = Color(clip.colorHex)
    val widthDp = (dpPerSec * clip.durationSec.toFloat()).coerceAtLeast(36.dp)
    val xOffsetDp = dpPerSec * clip.startSec.toFloat()

    Column(
        modifier = Modifier
            .offset(x = xOffsetDp, y = 4.dp)
            .width(widthDp)
            .height(height)
            .clip(RoundedCornerShape(6.dp))
            .background(clipColor.copy(alpha = if (isSelected) 0.28f else 0.16f))
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) Color.White else clipColor.copy(alpha = 0.8f),
                shape = RoundedCornerShape(6.dp)
            )
            .pointerInput(clip.id) {
                detectTapGestures { onSelect() }
            }
            .pointerInput(clip.id, pxPerSec) {
                detectHorizontalDragGestures { change, dragAmount ->
                    change.consume()
                    onSelect()
                    currentMove((dragAmount / pxPerSec).toDouble())
                }
            }
            .testTag("clip_${clip.name.lowercase().replace(' ', '_')}")
    ) {
        // Colored clip header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(clipColor.copy(alpha = 0.88f))
                .padding(horizontal = 5.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = clip.name,
                style = MaterialTheme.typography.labelSmall,
                color = ChassisDeep,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        // Waveform Canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 2.dp, vertical = 3.dp)
        ) {
            val peaks = clip.peaks
            if (peaks.isEmpty()) return@Canvas
            val totalRatio = (clip.samples.size.toDouble() / clip.sampleRate.toDouble()).coerceAtLeast(0.01)
            val startFrac = (clip.offsetSec / totalRatio).coerceIn(0.0, 0.99)
            val endFrac = ((clip.offsetSec + clip.durationSec) / totalRatio).coerceIn(startFrac + 0.01, 1.0)
            val iStart = (startFrac * peaks.size).toInt()
            val iEnd = (endFrac * peaks.size).toInt().coerceIn(iStart + 1, peaks.size)
            val count = iEnd - iStart
            val cy = size.height / 2f
            val stepX = size.width / count.toFloat()

            for (i in 0 until count) {
                val amp = peaks[iStart + i].coerceIn(0.04f, 1f)
                val halfH = amp * cy * 0.92f
                val x = i * stepX + stepX * 0.5f
                drawLine(
                    color = clipColor.copy(alpha = 0.95f),
                    start = Offset(x, cy - halfH),
                    end = Offset(x, cy + halfH),
                    strokeWidth = max(1.2.dp.toPx(), stepX * 0.65f)
                )
            }
        }
    }
}

@Composable
private fun ToolbarChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit,
    accent: Color = TextPrimary
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(6.dp))
            .background(if (enabled) ModuleSurface else ChassisDeep)
            .border(1.dp, if (enabled) BevelBorder else GridLineMinor, RoundedCornerShape(6.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = if (enabled) accent else TextMuted, modifier = Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (enabled) accent else TextMuted, fontSize = 10.sp)
    }
}
