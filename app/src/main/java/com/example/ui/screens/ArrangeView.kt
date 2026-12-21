package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import kotlin.math.roundToInt

/**
 * Audio Evolution Mobile Arrange Timeline upgraded with:
 * - Slim Cubasis-style tall scrollable channel strip (94dp wide, 310dp tall fader)
 * - Draggable L/R Loop Region brace along the slate-teal time ruler
 * - Crisp filled mirror waveforms + clip fade overlay
 * - Drag clips both horizontally AND vertically between tracks
 * - Volume & Pan automation lane with tappable node points
 * - BandLab-style clip menu: Gain, Normalize, Transpose, Fade, Denoise, Reverse, Split, Dup, Del
 */
@Composable
fun ArrangeView(
    state: StudioUiState,
    onSelectTrack: (String) -> Unit,
    onOpenTrackFx: (String) -> Unit,
    onUpdateTrack: (String, (StudioTrack) -> StudioTrack) -> Unit,
    onCycleRouting: (String) -> Unit,
    onSelectClip: (String?) -> Unit,
    onMoveClipToTrack: (String, Double, Int) -> Unit,
    onSeek: (Double) -> Unit,
    onSetLoopRegion: (Double, Double) -> Unit,
    onCycleAutomationMode: () -> Unit,
    onAddAutomationPoint: (String, Double, Float) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onAddTrack: () -> Unit,
    onOpenMixer: () -> Unit,
    onOpenTunePro: () -> Unit,
    onToggleMonitor: (String) -> Unit,
    onDenoiseClip: () -> Unit,
    onNormalizeClip: () -> Unit,
    onTransposeClip: (Int) -> Unit,
    onReverseClip: () -> Unit,
    onUpdateClipGain: (Float) -> Unit,
    onUpdateClipFade: (Float, Float) -> Unit,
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

    val rulerHeight = 44.dp
    val rowHeight = 64.dp
    val rowHeightPx = with(density) { rowHeight.toPx() }

    val maxClipEnd = state.tracks.flatMap { it.clips }.maxOfOrNull { it.endSec } ?: 16.0
    val timelineTotalSec = max(28.0, ceil(maxClipEnd + 10.0))
    val gridWidthDp: Dp = dpPerSec * timelineTotalSec.toFloat()

    var showClipGainSheet by remember { mutableStateOf(false) }
    var showClipFadeSheet by remember { mutableStateOf(false) }
    var showClipTransposeSheet by remember { mutableStateOf(false) }

    val selectedClip = remember(state.selectedClipId, state.tracks) {
        state.tracks.flatMap { it.clips }.find { it.id == state.selectedClipId }
    }

    Box(modifier = modifier.fillMaxSize().background(ChassisDeep)) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Slim Cubasis-style Tall Scrollable Channel Strip Inspector (94dp wide!)
            Column(
                modifier = Modifier
                    .width(94.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF282828))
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
                        // Top Pan & Automation pill
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF212121))
                                .padding(horizontal = 3.dp, vertical = 2.dp),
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
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color(0xFF333333))
                                    .border(0.5.dp, Color(0xFF141414), RoundedCornerShape(3.dp))
                                    .clickable { onCycleRouting(selectedTrack.id) }
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(selectedTrack.routing.label, fontSize = 8.sp, color = AccentAmber, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            Spacer(Modifier.height(2.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (state.automationMode != AutomationMode.OFF) AccentAmber.copy(alpha = 0.25f) else Color(0xFF2E2E2E))
                                    .border(0.5.dp, if (state.automationMode != AutomationMode.OFF) AccentAmber else Color(0xFF141414), RoundedCornerShape(3.dp))
                                    .clickable(onClick = onCycleAutomationMode)
                                    .padding(horizontal = 3.dp, vertical = 2.dp)
                                    .testTag("automation_toggle_btn"),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    state.automationMode.label,
                                    fontSize = 7.5.sp,
                                    color = if (state.automationMode != AutomationMode.OFF) AccentAmber else TextSecondary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }

                        // Compact slim M/S/MON/FX/Arm buttons above the tall fader
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 3.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            MiniSideBtn("M", selectedTrack.muted, AccentRed) {
                                onUpdateTrack(selectedTrack.id) { it.copy(muted = !it.muted) }
                            }
                            MiniSideBtn("S", selectedTrack.solo, AccentAmber) {
                                onUpdateTrack(selectedTrack.id) { it.copy(solo = !it.solo) }
                            }
                            MiniSideBtn("FX", selectedTrack.fx.activeCount() > 0, AccentAmber) {
                                onOpenTrackFx(selectedTrack.id)
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 3.dp, vertical = 1.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MiniSideBtn("MON", selectedTrack.monitor, AccentGreen, wide = true) {
                                onToggleMonitor(selectedTrack.id)
                            }
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(if (selectedTrack.armed) AccentRed.copy(alpha = 0.28f) else Color(0xFF383838))
                                    .border(1.5.dp, if (selectedTrack.armed) AccentRed else Color(0xFF555555), CircleShape)
                                    .clickable { onUpdateTrack(selectedTrack.id) { it.copy(armed = !it.armed) } }
                                    .testTag("arrange_arm_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(Modifier.size(9.dp).clip(CircleShape).background(AccentRed))
                            }
                        }

                        // Extra-tall 310dp Fader + 32-segment LED meter (thumb-only drag so scrolling never changes volume!)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(310.dp)
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VerticalHardwareFader(
                                value = selectedTrack.volume,
                                onValueChange = { v -> onUpdateTrack(selectedTrack.id) { it.copy(volume = v) } },
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                            VerticalLedMeter(
                                level = state.meters.trackPeaks[selectedTrack.id] ?: 0f,
                                segments = 32,
                                modifier = Modifier.width(10.dp).fillMaxHeight().padding(vertical = 8.dp)
                            )
                        }

                        // Scrollable Inspector Drawers below the tall fader
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF212121))
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            InspectorDrawerRow("FX", "${selectedTrack.fx.activeCount()} on") { onOpenTrackFx(selectedTrack.id) }
                            Text("SEND REV", fontSize = 7.5.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
                            HorizontalGrooveSlider(
                                value = selectedTrack.sendReverb,
                                onValueChange = { s -> onUpdateTrack(selectedTrack.id) { it.copy(sendReverb = s) } }
                            )
                            Text("SEND DLY", fontSize = 7.5.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
                            HorizontalGrooveSlider(
                                value = selectedTrack.sendDelay,
                                onValueChange = { s -> onUpdateTrack(selectedTrack.id) { it.copy(sendDelay = s) } }
                            )
                            Text("EQ HI", fontSize = 7.5.sp, color = TextMuted)
                            HorizontalGrooveSlider(
                                value = selectedTrack.fx.eq3Band.highGainDb,
                                valueRange = -15f..15f,
                                onValueChange = { g -> onUpdateTrack(selectedTrack.id) { it.copy(fx = it.fx.copy(eq3Band = it.fx.eq3Band.copy(enabled = true, highGainDb = g))) } }
                            )
                            Text("EQ LOW", fontSize = 7.5.sp, color = TextMuted)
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
                                    .heightIn(min = 30.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (state.tracks.size > 1) AccentRed.copy(alpha = 0.16f) else Color(0xFF282828))
                                    .border(1.dp, if (state.tracks.size > 1) AccentRed.copy(alpha = 0.7f) else Color(0xFF3E3E3E), RoundedCornerShape(3.dp))
                                    .clickable(enabled = state.tracks.size > 1) { onDeleteTrack(selectedTrack.id) }
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                                    .testTag("delete_channel_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "DEL CH",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (state.tracks.size > 1) AccentRed else TextMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Bottom matte charcoal Track Footer
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1E1E1E))
                            .border(width = 0.5.dp, color = BevelDark)
                            .clickable(onClick = onOpenMixer)
                            .padding(horizontal = 5.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedTrack.name,
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text("▸", color = AccentAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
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
                // Slate-teal Time Ruler + Draggable L/R Loop Region Brace (Screenshot_20261222-010354_3.jpg!)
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

                    // Loop region highlight bar along top edge
                    val loopL = state.loopStartSec.coerceAtLeast(0.0)
                    val loopR = state.loopEndSec.coerceAtLeast(loopL + 0.5)
                    val loopColor = if (state.loopEnabled) AccentRed.copy(alpha = 0.62f) else Color.White.copy(alpha = 0.22f)
                    val currentLoopStart by rememberUpdatedState(loopL)
                    val currentLoopEnd by rememberUpdatedState(loopR)

                    Box(
                        modifier = Modifier
                            .offset(x = dpPerSec * loopL.toFloat(), y = 0.dp)
                            .width((dpPerSec * (loopR - loopL).toFloat()).coerceAtLeast(24.dp))
                            .height(14.dp)
                            .background(loopColor)
                            .border(1.dp, if (state.loopEnabled) AccentAmber else Color.White.copy(alpha = 0.4f))
                    ) {
                        // Left drag handle
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .width(14.dp)
                                .fillMaxHeight()
                                .background(if (state.loopEnabled) AccentRed else Color(0xFF555555))
                                .pointerInput(pxPerSec) {
                                    detectHorizontalDragGestures { change, dragAmount ->
                                        change.consume()
                                        val nextStart = (currentLoopStart + dragAmount / pxPerSec).coerceIn(0.0, currentLoopEnd - 0.5)
                                        onSetLoopRegion(nextStart, currentLoopEnd)
                                    }
                                }
                        )
                        // Right drag handle
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .width(14.dp)
                                .fillMaxHeight()
                                .background(if (state.loopEnabled) AccentRed else Color(0xFF555555))
                                .pointerInput(pxPerSec) {
                                    detectHorizontalDragGestures { change, dragAmount ->
                                        change.consume()
                                        val nextEnd = (currentLoopEnd + dragAmount / pxPerSec).coerceIn(currentLoopStart + 0.5, timelineTotalSec)
                                        onSetLoopRegion(currentLoopStart, nextEnd)
                                    }
                                }
                        )
                    }

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        var sec = 0.0
                        while (sec <= timelineTotalSec) {
                            val x = (sec * pxPerSec).toFloat()
                            drawLine(Color.White.copy(alpha = 0.45f), Offset(x, size.height * 0.58f), Offset(x, size.height), 1.dp.toPx())
                            sec += barSec
                        }
                        // Signature green inverted triangle playhead
                        val px = (state.playheadSec * pxPerSec).toFloat()
                        val tri = Path().apply {
                            moveTo(px - 9.dp.toPx(), 10.dp.toPx())
                            lineTo(px + 9.dp.toPx(), 10.dp.toPx())
                            lineTo(px, size.height)
                            close()
                        }
                        drawPath(tri, AccentGreen)
                    }

                    var barPos = 0.0; var barIdx = 1
                    while (barPos < timelineTotalSec) {
                        Text(
                            text = "$barIdx",
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 10.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.offset(x = dpPerSec * barPos.toFloat() + 3.dp, y = 20.dp)
                        )
                        barPos += barSec; barIdx++
                    }
                }

                // Track Lanes + Crisp Waveforms + Automation Overlay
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
                        // Soft vertical loop boundary shading
                        if (state.loopEnabled) {
                            val lx = (state.loopStartSec * pxPerSec).toFloat()
                            val rx = (state.loopEndSec * pxPerSec).toFloat()
                            drawLine(AccentRed.copy(alpha = 0.45f), Offset(lx, 0f), Offset(lx, size.height), 1.5.dp.toPx())
                            drawLine(AccentRed.copy(alpha = 0.45f), Offset(rx, 0f), Offset(rx, size.height), 1.5.dp.toPx())
                        }
                    }

                    Column(modifier = Modifier.width(gridWidthDp)) {
                        state.tracks.forEachIndexed { trackIdx, track ->
                            Box(
                                modifier = Modifier
                                    .width(gridWidthDp)
                                    .height(rowHeight)
                                    .background(if (track.id == state.selectedTrackId) Color.White.copy(alpha = 0.05f) else Color.Transparent)
                                    .pointerInput(track.id, state.automationMode, pxPerSec) {
                                        detectTapGestures { offset ->
                                            onSelectTrack(track.id)
                                            if (state.automationMode != AutomationMode.OFF) {
                                                val tSec = (offset.x / pxPerSec).toDouble().coerceAtLeast(0.0)
                                                val normY = 1f - (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                val value = if (state.automationMode == AutomationMode.VOLUME) {
                                                    (normY * 1.2f).coerceIn(0f, 1.2f)
                                                } else {
                                                    (normY * 2f - 1f).coerceIn(-1f, 1f)
                                                }
                                                onAddAutomationPoint(track.id, tSec, value)
                                            } else {
                                                onSelectClip(null)
                                            }
                                        }
                                    }
                            ) {
                                track.clips.forEach { clip ->
                                    AeClipBlock(
                                        clip = clip,
                                        isSelected = clip.id == state.selectedClipId,
                                        pxPerSec = pxPerSec,
                                        dpPerSec = dpPerSec,
                                        rowHeightPx = rowHeightPx,
                                        height = rowHeight - 2.dp,
                                        onSelect = { onSelectTrack(track.id); onSelectClip(clip.id) },
                                        onMoveDelta = { dSec, dTrack ->
                                            onMoveClipToTrack(clip.id, dSec, dTrack)
                                        }
                                    )
                                }

                                // Automation Line & White Node Points (Screenshot_20261222-010354_2.jpg!)
                                if (state.automationMode != AutomationMode.OFF) {
                                    val pts = if (state.automationMode == AutomationMode.VOLUME) track.volumePoints else track.panPoints
                                    val defaultVal = if (state.automationMode == AutomationMode.VOLUME) track.volume else track.pan
                                    val lineColor = if (state.automationMode == AutomationMode.VOLUME) Color.White else AccentCyan
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        fun valToY(v: Float): Float {
                                            val norm = if (state.automationMode == AutomationMode.VOLUME) (v / 1.2f).coerceIn(0f, 1f) else ((v + 1f) / 2f).coerceIn(0f, 1f)
                                            return size.height * (1f - norm)
                                        }
                                        if (pts.isEmpty()) {
                                            val y = valToY(defaultVal)
                                            drawLine(lineColor.copy(alpha = 0.85f), Offset(0f, y), Offset(size.width, y), 2.dp.toPx())
                                        } else {
                                            val path = Path()
                                            val firstY = valToY(pts.first().value)
                                            path.moveTo(0f, firstY)
                                            pts.forEach { pt ->
                                                path.lineTo((pt.timeSec * pxPerSec).toFloat(), valToY(pt.value))
                                            }
                                            path.lineTo(size.width, valToY(pts.last().value))
                                            drawPath(path, lineColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                                            pts.forEach { pt ->
                                                val px = (pt.timeSec * pxPerSec).toFloat()
                                                val py = valToY(pt.value)
                                                drawCircle(Color.Black, radius = 5.5.dp.toPx(), center = Offset(px, py))
                                                drawCircle(lineColor, radius = 4.dp.toPx(), center = Offset(px, py))
                                            }
                                        }
                                    }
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

        // BandLab-style Tap-a-Clip Floating Action Bar (Gain, Normalize, Transpose, Fade, Denoise, Reverse, Split, Dup, Del)
        if (selectedClip != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp, start = 98.dp, end = 128.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xEE1F1F1F))
                    .border(1.dp, AccentAmber.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("clip_quick_menu"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ClipQuickBtn("Gain", Icons.Filled.VolumeUp, AccentAmber, "clip_btn_gain") { showClipGainSheet = true }
                ClipQuickBtn("Normalize", Icons.Filled.GraphicEq, AccentAmber, "clip_btn_normalize", onNormalizeClip)
                ClipQuickBtn("Transpose", Icons.Filled.MusicNote, AccentCyan, "clip_btn_transpose") { showClipTransposeSheet = true }
                ClipQuickBtn("Fade", Icons.Filled.LinearScale, AccentAmber, "clip_btn_fade") { showClipFadeSheet = true }
                ClipQuickBtn("Denoise", Icons.Filled.AutoFixHigh, AccentGreen, "clip_btn_denoise", onDenoiseClip)
                ClipQuickBtn("Reverse", Icons.Filled.SwapHoriz, AccentViolet, "clip_btn_reverse", onReverseClip)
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

        // Bottom-right Zoom & `+` Add Track Floating Controls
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

    // Clip Gain Fader Dialog
    if (showClipGainSheet && selectedClip != null) {
        var tmpGain by remember(selectedClip.id) { mutableFloatStateOf(selectedClip.gain) }
        AlertDialog(
            onDismissRequest = { showClipGainSheet = false },
            containerColor = Color(0xFF242424),
            title = { Text("Clip Gain • ${selectedClip.name}", color = AccentAmber, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${(tmpGain * 100).toInt()}%", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Slider(
                        value = tmpGain,
                        onValueChange = { tmpGain = it },
                        valueRange = 0f..2f,
                        colors = SliderDefaults.colors(thumbColor = AccentAmber, activeTrackColor = AccentAmber)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateClipGain(tmpGain)
                    showClipGainSheet = false
                }) { Text("Apply", color = AccentAmber) }
            },
            dismissButton = {
                TextButton(onClick = { showClipGainSheet = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    // Clip Fade Dialog
    if (showClipFadeSheet && selectedClip != null) {
        var fIn by remember(selectedClip.id) { mutableFloatStateOf(selectedClip.fadeInSec) }
        var fOut by remember(selectedClip.id) { mutableFloatStateOf(selectedClip.fadeOutSec) }
        AlertDialog(
            onDismissRequest = { showClipFadeSheet = false },
            containerColor = Color(0xFF242424),
            title = { Text("Clip Fade In / Out", color = AccentAmber, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Fade In: ${String.format("%.2f", fIn)}s", color = TextPrimary, fontSize = 12.sp)
                    Slider(value = fIn, onValueChange = { fIn = it }, valueRange = 0f..3f, colors = SliderDefaults.colors(thumbColor = AccentAmber, activeTrackColor = AccentAmber))
                    Text("Fade Out: ${String.format("%.2f", fOut)}s", color = TextPrimary, fontSize = 12.sp)
                    Slider(value = fOut, onValueChange = { fOut = it }, valueRange = 0f..3f, colors = SliderDefaults.colors(thumbColor = AccentAmber, activeTrackColor = AccentAmber))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateClipFade(fIn, fOut)
                    showClipFadeSheet = false
                }) { Text("Apply", color = AccentAmber) }
            },
            dismissButton = {
                TextButton(onClick = { showClipFadeSheet = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    // Clip Transpose Dialog
    if (showClipTransposeSheet && selectedClip != null) {
        var semi by remember(selectedClip.id) { mutableFloatStateOf(0f) }
        AlertDialog(
            onDismissRequest = { showClipTransposeSheet = false },
            containerColor = Color(0xFF242424),
            title = { Text("Transpose Clip", color = AccentCyan, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val sInt = semi.roundToInt()
                    Text("${if (sInt > 0) "+$sInt" else "$sInt"} semitones", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Slider(
                        value = semi,
                        onValueChange = { semi = it },
                        valueRange = -12f..12f,
                        steps = 23,
                        colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = AccentCyan)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onTransposeClip(semi.roundToInt())
                    showClipTransposeSheet = false
                }) { Text("Apply", color = AccentCyan) }
            },
            dismissButton = {
                TextButton(onClick = { showClipTransposeSheet = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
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
            .padding(horizontal = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 8.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
        Text(value, fontSize = 7.5.sp, color = AccentAmber, maxLines = 1)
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
            .padding(horizontal = 7.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(13.dp))
        Text(label, fontSize = 9.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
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
    rowHeightPx: Float,
    height: Dp,
    onSelect: () -> Unit,
    onMoveDelta: (Double, Int) -> Unit
) {
    val currentMove by rememberUpdatedState(onMoveDelta)
    val baseColor = Color(clip.colorHex)
    val widthDp = (dpPerSec * clip.durationSec.toFloat()).coerceAtLeast(36.dp)
    var dragAccumY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .offset(x = dpPerSec * clip.startSec.toFloat(), y = 1.dp)
            .width(widthDp)
            .height(height)
            .clip(RoundedCornerShape(4.dp))
            .background(
                Brush.verticalGradient(
                    listOf(baseColor.copy(alpha = 0.96f), baseColor.copy(alpha = 0.72f))
                )
            )
            .border(
                if (isSelected) 2.dp else 1.dp,
                if (isSelected) AccentAmber else Color.Black.copy(alpha = 0.65f),
                RoundedCornerShape(4.dp)
            )
            .pointerInput(clip.id) { detectTapGestures { onSelect() } }
            .pointerInput(clip.id, pxPerSec, rowHeightPx) {
                detectDragGestures(
                    onDragStart = { dragAccumY = 0f; onSelect() },
                    onDragEnd = { dragAccumY = 0f },
                    onDragCancel = { dragAccumY = 0f }
                ) { change, dragAmount ->
                    change.consume()
                    dragAccumY += dragAmount.y
                    var trackDelta = 0
                    if (dragAccumY >= rowHeightPx * 0.65f) {
                        trackDelta = 1
                        dragAccumY = 0f
                    } else if (dragAccumY <= -rowHeightPx * 0.65f) {
                        trackDelta = -1
                        dragAccumY = 0f
                    }
                    currentMove((dragAmount.x / pxPerSec).toDouble(), trackDelta)
                }
            }
    ) {
        // Header strip inside clip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .background(Color.Black.copy(alpha = 0.28f))
        )

        // Crisp High-Resolution Mirror Filled Waveform + bright crest + fade wedges!
        Canvas(modifier = Modifier.fillMaxSize().padding(top = 15.dp, bottom = 3.dp)) {
            val peaks = clip.peaks
            if (peaks.isEmpty()) return@Canvas
            val w = size.width
            val h = size.height
            val cy = h / 2f
            val stepX = w / peaks.size.toFloat()
            val gainVisual = clip.gain.coerceIn(0.15f, 1.8f)

            val topPath = Path().apply { moveTo(0f, cy) }
            val fillPath = Path().apply { moveTo(0f, cy) }
            val botPoints = ArrayList<Offset>(peaks.size)

            for (i in peaks.indices) {
                val srcIdx = if (clip.reversed) (peaks.size - 1 - i) else i
                val amp = (peaks[srcIdx] * gainVisual).coerceIn(0.03f, 1f)
                val halfH = amp * cy * 0.90f
                val x = i * stepX + stepX * 0.5f
                topPath.lineTo(x, cy - halfH)
                fillPath.lineTo(x, cy - halfH)
                botPoints.add(Offset(x, cy + halfH))
            }
            fillPath.lineTo(w, cy)
            for (i in botPoints.indices.reversed()) {
                fillPath.lineTo(botPoints[i].x, botPoints[i].y)
            }
            fillPath.close()

            drawPath(
                fillPath,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.78f), Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.78f))
                )
            )
            drawPath(topPath, Color.White.copy(alpha = 0.95f), style = Stroke(width = 1.dp.toPx()))
            drawLine(Color.Black.copy(alpha = 0.35f), Offset(0f, cy), Offset(w, cy), 1.dp.toPx())

            // Fade In / Fade Out visual overlay wedges
            if (clip.fadeInSec > 0.02f && clip.durationSec > 0.1) {
                val fw = ((clip.fadeInSec / clip.durationSec.toFloat()) * w).coerceIn(0f, w * 0.5f)
                val fp = Path().apply { moveTo(0f, 0f); lineTo(fw, 0f); lineTo(0f, h); close() }
                drawPath(fp, Color.Black.copy(alpha = 0.38f))
                drawLine(AccentAmber, Offset(0f, h), Offset(fw, 0f), 1.5.dp.toPx())
            }
            if (clip.fadeOutSec > 0.02f && clip.durationSec > 0.1) {
                val fw = ((clip.fadeOutSec / clip.durationSec.toFloat()) * w).coerceIn(0f, w * 0.5f)
                val fp = Path().apply { moveTo(w, 0f); lineTo(w - fw, 0f); lineTo(w, h); close() }
                drawPath(fp, Color.Black.copy(alpha = 0.38f))
                drawLine(AccentAmber, Offset(w - fw, 0f), Offset(w, h), 1.5.dp.toPx())
            }
        }

        val gainTag = if (kotlin.math.abs(clip.gain - 1f) > 0.04f) " • ${(clip.gain * 100).toInt()}%" else ""
        val revTag = if (clip.reversed) " ⇄" else ""
        Text(
            text = "${clip.name}$gainTag$revTag",
            style = MaterialTheme.typography.labelSmall,
            fontSize = 8.5.sp,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun MiniSideBtn(
    label: String,
    active: Boolean,
    activeColor: Color,
    wide: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = if (wide) 36.dp else 26.dp, height = 23.dp)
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
            fontSize = if (label.length > 2) 7.5.sp else 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) ChassisDeep else TextPrimary
        )
    }
}
