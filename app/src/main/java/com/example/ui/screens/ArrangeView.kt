package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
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
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Cubasis-inspired 3-Column Arrange Workspace (matching user's blue-marked reference):
 * 1) Left Track Inspector (`1 Track 1`, Routing, Insert Effects, Send Effects, Automation, Channel, Color, System Info)
 * 2) Compact Track Header column (number/name + 2x2 M/S & ARM/MON grid + bottom DELETE / ADD / DUPLC footer)
 * 3) Timeline Ruler with crisp draggable `L` — `R` Loop Locator bracket + waveforms + automation lane
 */
@Composable
fun ArrangeView(
    state: StudioUiState,
    onSelectTrack: (String) -> Unit,
    onOpenTrackFx: (String) -> Unit,
    onOpenSendFx: (String) -> Unit,
    onUpdateTrack: (String, (StudioTrack) -> StudioTrack) -> Unit,
    onCycleRouting: (String) -> Unit,
    onCycleTrackColor: (String) -> Unit,
    onDuplicateTrack: (String) -> Unit,
    onGetSystemInfo: () -> String,
    onSelectClip: (String?) -> Unit,
    onMoveClipToTrack: (String, Double, Int) -> Unit,
    onFlexStretchClip: (String, Double) -> Unit = { _, _ -> },
    onSetStretchMode: (TimelineTool) -> Unit = {},
    onAutoStretchClip: () -> Unit = {},
    onResetStretchClip: () -> Unit = {},
    onSetStretchAlgorithm: (StretchAlgorithm) -> Unit = {},
    onDismissStretchPanel: () -> Unit = {},
    onTrimClipEdge: (String, Boolean, Double) -> Unit = { _, _, _ -> },
    onUpdateClipFadeForId: (String, Float, Float) -> Unit = { _, _, _ -> },
    onCycleTrackRole: (String) -> Unit = {},
    onSeek: (Double) -> Unit,
    onSetLoopRegion: (Double, Double) -> Unit,
    onCycleAutomationMode: () -> Unit,
    onAddAutomationPoint: (String, Double, Float) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomByFactor: (Float) -> Unit = { f -> if (f > 1f) onZoomIn() else if (f < 1f) onZoomOut() },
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
    val selectedTrackIndex = state.tracks.indexOfFirst { it.id == selectedTrack?.id }.coerceAtLeast(0)

    val rulerHeight = 36.dp
    val rowHeight = 78.dp
    val rowHeightPx = with(density) { rowHeight.toPx() }
    val headerFooterHeight = 34.dp

    val maxClipEnd = state.tracks.flatMap { it.clips }.maxOfOrNull { it.endSec } ?: 16.0
    val timelineTotalSec = max(28.0, ceil(maxClipEnd + 10.0))
    val gridWidthDp: Dp = dpPerSec * timelineTotalSec.toFloat()

    var showClipGainSheet by remember { mutableStateOf(false) }
    var showClipFadeSheet by remember { mutableStateOf(false) }
    var showClipTransposeSheet by remember { mutableStateOf(false) }
    var showSystemInfoDialog by remember { mutableStateOf(false) }
    var showInlineChannel by remember { mutableStateOf(false) }
    var inspectorCollapsed by remember { mutableStateOf(false) }
    val inspectorScroll = rememberScrollState()
    val channelTopPx = with(density) { 108.dp.roundToPx() }

    LaunchedEffect(state.tracks.isEmpty()) {
        if (state.tracks.isEmpty()) {
            showInlineChannel = false
        }
    }

    LaunchedEffect(showInlineChannel) {
        if (showInlineChannel) {
            inspectorScroll.animateScrollTo(channelTopPx)
        }
    }

    val selectedClip = remember(state.selectedClipId, state.tracks) {
        state.tracks.flatMap { it.clips }.find { it.id == state.selectedClipId }
    }

    val pulseInf = rememberInfiniteTransition(label = "rec_pulse")
    val recPulseAlpha by pulseInf.animateFloat(
        initialValue = 0.40f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "rec_pulse_alpha"
    )

    Box(modifier = modifier.fillMaxSize().background(ChassisDeep)) {
        Row(modifier = Modifier.fillMaxSize()) {

            // ==========================================================
            // COLUMN 1: CUBASIS-STYLE LEFT TRACK INSPECTOR (106.dp)
            // Hidden on empty 0-track projects (Master channel stays in Mixer ONLY!).
            // Shows a slim toggle rail when collapsed or empty, matching user's green-circled screenshot.
            // ==========================================================
            if (selectedTrack == null || inspectorCollapsed) {
                Column(
                    modifier = Modifier
                        .width(24.dp)
                        .fillMaxHeight()
                        .background(Color(0xFF062920))
                        .border(width = 0.7.dp, color = Color(0xFF1E5244)),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(rulerHeight)
                            .clickable(enabled = selectedTrack != null) { inspectorCollapsed = false }
                            .testTag("inspector_expand_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = "Expand Track Inspector",
                            tint = if (selectedTrack != null) AccentGoldBright else TextMuted.copy(alpha = 0.45f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .width(106.dp)
                        .fillMaxHeight()
                        .background(Color(0xFF062920))
                        .border(width = 0.7.dp, color = Color(0xFF1E5244))
                        .padding(horizontal = 3.dp, vertical = 3.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val trColor = Color(selectedTrack.colorHex)
                    // Sticky Selected Track Header Banner (toggles inline channel strip; small X collapses Inspector)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xFF14785D), Color(0xFF0A4A3A))))
                            .border(0.8.dp, AccentAmber.copy(alpha = 0.78f), RoundedCornerShape(4.dp))
                            .clickable { showInlineChannel = !showInlineChannel }
                            .padding(start = 5.dp, end = 2.dp)
                            .testTag("inspector_track_header"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${selectedTrackIndex + 1} ${selectedTrack.name}",
                            fontSize = 8.5.sp,
                            lineHeight = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { inspectorCollapsed = true }
                                .testTag("inspector_collapse_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.ChevronLeft,
                                contentDescription = "Collapse Inspector",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    // ONE continuous scrollable Inspector column:
                    // Routing -> Insert FX -> Send FX -> Automation -> Channel -> [Slim Tall Channel Strip] -> Color -> System Info
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(inspectorScroll),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        InspectorMenuRow(
                            label = "Routing",
                            subValue = selectedTrack.routing.label,
                            icon = Icons.Filled.AccountTree,
                            active = false,
                            tag = "inspector_routing"
                        ) { onCycleRouting(selectedTrack.id) }

                        val insertCount = selectedTrack.fx.activeCount()
                        InspectorMenuRow(
                            label = "Insert FX",
                            subValue = if (insertCount > 0) "$insertCount on" else null,
                            icon = Icons.Filled.Tune,
                            active = insertCount > 0,
                            activeColor = AccentAmber,
                            tag = "inspector_insert_fx"
                        ) { onOpenTrackFx(selectedTrack.id) }

                        val hasSend = selectedTrack.sendReverb > 0.02f || selectedTrack.sendDelay > 0.02f
                        InspectorMenuRow(
                            label = "Send FX",
                            subValue = if (hasSend) "ON" else null,
                            icon = Icons.Filled.Hub,
                            active = hasSend,
                            activeColor = Color(0xFF5F9BE6),
                            tag = "inspector_send_fx"
                        ) { onOpenSendFx(selectedTrack.id) }

                        InspectorMenuRow(
                            label = "Automation",
                            subValue = if (state.automationMode != AutomationMode.OFF) state.automationMode.label else null,
                            icon = Icons.Filled.ShowChart,
                            active = state.automationMode != AutomationMode.OFF,
                            activeColor = AccentAmber,
                            tag = "automation_toggle_btn"
                        ) { onCycleAutomationMode() }

                        InspectorMenuRow(
                            label = "Channel",
                            subValue = if (showInlineChannel) "▾" else "▸",
                            icon = Icons.Filled.Equalizer,
                            active = showInlineChannel,
                            activeColor = AccentGoldBright,
                            tag = "inspector_channel"
                        ) { showInlineChannel = !showInlineChannel }

                        if (showInlineChannel) {
                            // TALL, SLIM, SCROLLABLE INLINE CHANNEL STRIP (matches video 0:14–0:26!)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(316.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF191F2C))
                                    .border(0.8.dp, Color(0xFF34415A), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 3.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                // Slim Pan bar readout (L / C / R)
                                val panTxt = when {
                                    kotlin.math.abs(selectedTrack.pan) < 0.05f -> "C"
                                    selectedTrack.pan < 0f -> "L${(-selectedTrack.pan * 100).toInt()}"
                                    else -> "R${(selectedTrack.pan * 100).toInt()}"
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("PAN", fontSize = 6.5.sp, color = TextMuted, fontWeight = FontWeight.Bold)
                                    Text(panTxt, fontSize = 7.5.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
                                }
                                HorizontalGrooveSlider(
                                    value = selectedTrack.pan,
                                    valueRange = -1f..1f,
                                    onValueChange = { p -> onUpdateTrack(selectedTrack.id) { it.copy(pan = p) } },
                                    modifier = Modifier.fillMaxWidth().height(18.dp)
                                )

                                // Routing mini pill + live dB readout
                                val volDb = if (selectedTrack.volume <= 0.001f) "-∞" else String.format("%.2f", 20f * log10(selectedTrack.volume))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(Color(0xFF0F131C))
                                            .border(0.6.dp, Color(0xFF333F58), RoundedCornerShape(3.dp))
                                            .clickable { onCycleRouting(selectedTrack.id) }
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    ) {
                                        Text(selectedTrack.routing.label, fontSize = 6.5.sp, color = Color(0xFF5F9BE6), fontWeight = FontWeight.Bold)
                                    }
                                    Text("$volDb dB", fontSize = 7.2.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
                                }

                                // Tall slim fader row: M/S/R/W/e stack + compact thumb-only Fader + thin LED Meter
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .width(24.dp)
                                            .fillMaxHeight(),
                                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        TrackGridBtn("M", selectedTrack.muted, AccentRed, Modifier.fillMaxWidth()) {
                                            onUpdateTrack(selectedTrack.id) { it.copy(muted = !it.muted) }
                                        }
                                        TrackGridBtn("S", selectedTrack.solo, AccentAmber, Modifier.fillMaxWidth()) {
                                            onUpdateTrack(selectedTrack.id) { it.copy(solo = !it.solo) }
                                        }
                                        TrackGridBtn("R", selectedTrack.armed, AccentRed, Modifier.fillMaxWidth()) {
                                            onUpdateTrack(selectedTrack.id) { it.copy(armed = !it.armed) }
                                        }
                                        TrackGridBtn("W", selectedTrack.monitor, AccentGreen, Modifier.fillMaxWidth()) {
                                            onToggleMonitor(selectedTrack.id)
                                        }
                                        // 'e' button opens Insert FX just like Cubasis!
                                        TrackGridBtn("e", selectedTrack.fx.activeCount() > 0, Color(0xFF5F9BE6), Modifier.fillMaxWidth()) {
                                            onOpenTrackFx(selectedTrack.id)
                                        }
                                    }

                                    VerticalHardwareFader(
                                        value = selectedTrack.volume,
                                        onValueChange = { v -> onUpdateTrack(selectedTrack.id) { it.copy(volume = v) } },
                                        compact = true,
                                        modifier = Modifier.weight(1f).fillMaxHeight()
                                    )

                                    VerticalLedMeter(
                                        level = state.meters.trackPeaks[selectedTrack.id] ?: 0f,
                                        segments = 24,
                                        modifier = Modifier.width(6.dp).fillMaxHeight().padding(vertical = 6.dp)
                                    )
                                }

                                // Bottom Track badge + jump to Full Mixer button
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(21.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(trColor.copy(alpha = 0.25f))
                                        .border(0.7.dp, trColor, RoundedCornerShape(3.dp))
                                        .clickable(onClick = onOpenMixer)
                                        .padding(horizontal = 4.dp)
                                        .testTag("inline_channel_open_full_mixer"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${selectedTrackIndex + 1} ${selectedTrack.name}",
                                        fontSize = 6.8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text("MIX▸", fontSize = 6.2.sp, fontWeight = FontWeight.Bold, color = AccentAmber)
                                }
                            }
                        }

                        InspectorMenuRow(
                            label = "Color",
                            subValue = null,
                            icon = Icons.Filled.Palette,
                            active = false,
                            swatchColor = trColor,
                            tag = "inspector_color"
                        ) { onCycleTrackColor(selectedTrack.id) }

                        InspectorMenuRow(
                            label = "System Info",
                            subValue = null,
                            icon = Icons.Filled.Info,
                            active = false,
                            tag = "inspector_system_info"
                        ) { showSystemInfoDialog = true }

                        Spacer(Modifier.height(10.dp))
                    }
                }
            }

            // ==========================================================
            // COLUMN 2: COMPACT TRACK HEADERS (108.dp) + DEL/ADD/DUP
            // ==========================================================
            Column(
                modifier = Modifier
                    .width(108.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF072D23))
                    .border(width = 0.7.dp, color = Color(0xFF1F5446))
            ) {
                // Header cell aligned with timeline ruler
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(rulerHeight)
                        .background(Color(0xFF0A3A2E))
                        .border(width = 0.6.dp, color = Color(0xFF1F5446))
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = "TRACKS (${state.tracks.size})",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = AccentGoldBright,
                        letterSpacing = 0.5.sp,
                        maxLines = 1
                    )
                }

                // Scroll-synced Track Header Rows (unclipped 1 badge + name + 2x2 M/S & ARM/MON grid)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(vScroll)
                ) {
                    state.tracks.forEachIndexed { idx, track ->
                        val isSel = track.id == state.selectedTrackId
                        val accent = Color(track.colorHex)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(rowHeight)
                                .background(if (isSel) Color(0xFF0F4A3B) else Color(0xFF072B22))
                                .border(
                                    width = if (isSel) 1.dp else 0.5.dp,
                                    color = if (isSel) AccentAmber else Color(0xFF1C4F41)
                                )
                                .clickable { onSelectTrack(track.id) }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            // Top row: Crisp Track Number badge + Name
                            Row(
                                modifier = Modifier.fillMaxWidth().height(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(accent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        fontSize = 9.sp,
                                        lineHeight = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0E1118),
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = track.name,
                                    fontSize = 8.5.sp,
                                    lineHeight = 10.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSel) TextPrimary else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(track.role.accentHex).copy(alpha = 0.24f))
                                        .border(0.6.dp, Color(track.role.accentHex).copy(alpha = 0.8f), RoundedCornerShape(3.dp))
                                        .clickable { onCycleTrackRole(track.id) }
                                        .padding(horizontal = 3.dp, vertical = 1.dp)
                                        .testTag("track_role_badge_${idx}")
                                ) {
                                    Text(
                                        text = track.role.badge,
                                        fontSize = 5.8.sp,
                                        lineHeight = 6.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(track.role.accentHex)
                                    )
                                }
                            }

                            // Row 2: M | S (cleanly sized, zero clipping!)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                TrackGridBtn("M", track.muted, AccentRed, Modifier.weight(1f)) {
                                    onUpdateTrack(track.id) { it.copy(muted = !it.muted) }
                                }
                                TrackGridBtn("S", track.solo, AccentAmber, Modifier.weight(1f)) {
                                    onUpdateTrack(track.id) { it.copy(solo = !it.solo) }
                                }
                            }
                            // Row 3: ARM | MON (cleanly sized, zero clipping!)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                TrackGridBtn("●", track.armed, AccentRed, Modifier.weight(1f), tag = "arrange_arm_btn_${idx}") {
                                    onUpdateTrack(track.id) { it.copy(armed = !it.armed) }
                                }
                                TrackGridBtn("MON", track.monitor, AccentGreen, Modifier.weight(1f), tag = "arrange_mon_btn_${idx}") {
                                    onToggleMonitor(track.id)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(48.dp))
                }

                // Bottom fixed footer: DELETE | ADD | DUPLC (weighted evenly — zero overflow!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(headerFooterHeight)
                        .background(Color(0xFF041D17))
                        .border(width = 0.7.dp, color = Color(0xFF1F5446))
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FooterTrackBtn(
                        label = "DEL",
                        icon = Icons.Filled.Remove,
                        enabled = selectedTrack != null,
                        tint = AccentRed,
                        tag = "delete_channel_button",
                        modifier = Modifier.weight(1f)
                    ) { selectedTrack?.let { onDeleteTrack(it.id) } }

                    FooterTrackBtn(
                        label = "ADD",
                        icon = Icons.Filled.Add,
                        enabled = true,
                        tint = AccentAmber,
                        tag = "add_track_btn",
                        modifier = Modifier.weight(1f)
                    ) { onAddTrack() }

                    FooterTrackBtn(
                        label = "DUP",
                        icon = Icons.Filled.ContentCopy,
                        enabled = selectedTrack != null,
                        tint = AccentGreen,
                        tag = "duplicate_track_btn",
                        modifier = Modifier.weight(1f)
                    ) { selectedTrack?.let { onDuplicateTrack(it.id) } }
                }
            }

            // ==========================================================
            // COLUMN 3: TIMELINE RULER (L — R Bracket) + TRACK LANES
            // ==========================================================
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .horizontalScroll(hScroll)
            ) {
                // Ruler with Crisp Draggable L — R Loop Locator Bracket
                Box(
                    modifier = Modifier
                        .width(gridWidthDp)
                        .height(rulerHeight)
                        .background(Color(0xFF0A3A2E))
                        .border(width = 0.8.dp, color = Color(0xFF266553))
                        .pointerInput(pxPerSec) {
                            detectTapGestures { pos -> onSeek((pos.x / pxPerSec).toDouble()) }
                        }
                        .testTag("time_ruler")
                ) {
                    val beatSec = 60.0 / state.bpm.coerceIn(40, 240)
                    val barSec = beatSec * 4.0

                    val loopL = state.loopStartSec.coerceAtLeast(0.0)
                    val loopR = state.loopEndSec.coerceAtLeast(loopL + 0.5)
                    val currentLoopStart by rememberUpdatedState(loopL)
                    val currentLoopEnd by rememberUpdatedState(loopR)
                    val bracketColor = if (state.loopEnabled) Color.White else Color.White.copy(alpha = 0.45f)

                    // Loop Bracket highlight region inside ruler (crisp unclipped L — R!)
                    Box(
                        modifier = Modifier
                            .offset(x = dpPerSec * loopL.toFloat(), y = 1.dp)
                            .width((dpPerSec * (loopR - loopL).toFloat()).coerceAtLeast(36.dp))
                            .height(16.dp)
                            .background(if (state.loopEnabled) Color(0xFF5F9BE6).copy(alpha = 0.30f) else Color.White.copy(alpha = 0.08f))
                            .border(width = 1.2.dp, color = bracketColor, shape = RoundedCornerShape(2.dp))
                    ) {
                        // Left draggable 'L' handle
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .width(15.dp)
                                .fillMaxHeight()
                                .background(bracketColor)
                                .pointerInput(pxPerSec) {
                                    detectHorizontalDragGestures { change, dragAmount ->
                                        change.consume()
                                        val nextStart = (currentLoopStart + dragAmount / pxPerSec).coerceIn(0.0, currentLoopEnd - 0.5)
                                        onSetLoopRegion(nextStart, currentLoopEnd)
                                    }
                                }
                                .testTag("loop_handle_l"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("L", fontSize = 8.5.sp, lineHeight = 9.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF10131C))
                        }

                        // Right draggable 'R' handle
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .width(15.dp)
                                .fillMaxHeight()
                                .background(bracketColor)
                                .pointerInput(pxPerSec) {
                                    detectHorizontalDragGestures { change, dragAmount ->
                                        change.consume()
                                        val nextEnd = (currentLoopEnd + dragAmount / pxPerSec).coerceIn(currentLoopStart + 0.5, timelineTotalSec)
                                        onSetLoopRegion(currentLoopStart, nextEnd)
                                    }
                                }
                                .testTag("loop_handle_r"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("R", fontSize = 8.5.sp, lineHeight = 9.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF10131C))
                        }
                    }

                    // Bar ticks & playhead triangle
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        var sec = 0.0
                        while (sec <= timelineTotalSec) {
                            val x = (sec * pxPerSec).toFloat()
                            drawLine(Color.White.copy(alpha = 0.35f), Offset(x, size.height * 0.55f), Offset(x, size.height), 1.dp.toPx())
                            sec += barSec
                        }
                        val px = (state.playheadSec * pxPerSec).toFloat()
                        val tri = Path().apply {
                            moveTo(px - 6.dp.toPx(), size.height - 13.dp.toPx())
                            lineTo(px + 6.dp.toPx(), size.height - 13.dp.toPx())
                            lineTo(px, size.height)
                            close()
                        }
                        drawPath(tri, AccentGoldBright)
                    }

                    var barPos = 0.0; var barIdx = 1
                    while (barPos < timelineTotalSec) {
                        Text(
                            text = "$barIdx",
                            fontSize = 9.sp,
                            lineHeight = 10.sp,
                            color = TextSecondary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.offset(x = dpPerSec * barPos.toFloat() + 3.dp, y = 20.dp)
                        )
                        barPos += barSec; barIdx++
                    }
                }

                // Track Lanes + Waveforms + Automation Overlay + Smooth 2-Finger Pinch-to-Zoom
                val currentZoomByFactor by rememberUpdatedState(onZoomByFactor)
                Box(
                    modifier = Modifier
                        .width(gridWidthDp)
                        .weight(1f)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    if (event.changes.count { it.pressed } >= 2) {
                                        val zoom = event.calculateZoom()
                                        if (zoom != 1f && zoom.isFinite()) {
                                            currentZoomByFactor(zoom)
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                    if (event.changes.none { it.pressed }) break
                                }
                            }
                        }
                        .verticalScroll(vScroll)
                ) {
                    val totalH = maxOf(rowHeight * state.tracks.size + 48.dp, 280.dp)
                    val beatSec = 60.0 / state.bpm.coerceIn(40, 240)
                    val barSec = beatSec * 4.0

                    Canvas(modifier = Modifier.width(gridWidthDp).height(totalH)) {
                        var sec = 0.0
                        while (sec <= timelineTotalSec) {
                            val x = (sec * pxPerSec).toFloat()
                            drawLine(Color(0xFF1C4F41), Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
                            // Subtle beat subdivisions
                            for (b in 1..3) {
                                val bx = ((sec + b * beatSec) * pxPerSec).toFloat()
                                drawLine(Color(0xFF0E2F26), Offset(bx, 0f), Offset(bx, size.height), 0.7.dp.toPx())
                            }
                            sec += barSec
                        }
                        for (i in 0..state.tracks.size) {
                            val y = i * rowHeight.toPx()
                            drawLine(Color(0xFF1C4F41), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                        }
                        if (state.loopEnabled) {
                            val lx = (state.loopStartSec * pxPerSec).toFloat()
                            val rx = (state.loopEndSec * pxPerSec).toFloat()
                            drawLine(AccentGreen.copy(alpha = 0.65f), Offset(lx, 0f), Offset(lx, size.height), 1.5.dp.toPx())
                            drawLine(AccentGreen.copy(alpha = 0.65f), Offset(rx, 0f), Offset(rx, size.height), 1.5.dp.toPx())
                        }
                    }

                    Column(modifier = Modifier.width(gridWidthDp)) {
                        state.tracks.forEach { track ->
                            Box(
                                modifier = Modifier
                                    .width(gridWidthDp)
                                    .height(rowHeight)
                                    .background(if (track.id == state.selectedTrackId) Color(0xFF5F9BE6).copy(alpha = 0.08f) else Color.Transparent)
                                    .pointerInput(track.id, state.automationMode, state.timelineTool, pxPerSec) {
                                        detectTapGestures { offset ->
                                            onSelectTrack(track.id)
                                            if (state.automationMode != AutomationMode.OFF || state.timelineTool == TimelineTool.DRAW_ENVELOPES) {
                                                val tSec = (offset.x / pxPerSec).toDouble().coerceAtLeast(0.0)
                                                val normY = 1f - (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                val value = if (state.automationMode == AutomationMode.PAN) {
                                                    (normY * 2f - 1f).coerceIn(-1f, 1f)
                                                } else {
                                                    (normY * 1.2f).coerceIn(0f, 1.2f)
                                                }
                                                onAddAutomationPoint(track.id, tSec, value)
                                            } else {
                                                onSelectClip(null)
                                            }
                                        }
                                    }
                                    .then(
                                        if (state.timelineTool == TimelineTool.SELECT) {
                                            Modifier.pointerInput(track.id, pxPerSec) {
                                                var dragStartSec = 0.0
                                                detectHorizontalDragGestures(
                                                    onDragStart = { startOffset ->
                                                        dragStartSec = (startOffset.x / pxPerSec).toDouble().coerceAtLeast(0.0)
                                                    }
                                                ) { change, _ ->
                                                    change.consume()
                                                    val curSec = (change.position.x / pxPerSec).toDouble().coerceAtLeast(0.0)
                                                    val a = minOf(dragStartSec, curSec)
                                                    val b = maxOf(dragStartSec, curSec).coerceAtLeast(a + 0.5)
                                                    onSetLoopRegion(a, b)
                                                }
                                            }
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                track.clips.forEach { clip ->
                                    AeClipBlock(
                                        clip = clip,
                                        isSelected = clip.id == state.selectedClipId,
                                        timelineTool = state.timelineTool,
                                        pxPerSec = pxPerSec,
                                        dpPerSec = dpPerSec,
                                        rowHeightPx = rowHeightPx,
                                        height = rowHeight - 2.dp,
                                        onSelect = { onSelectTrack(track.id); onSelectClip(clip.id) },
                                        onMoveDelta = { dSec, dTrack ->
                                            onMoveClipToTrack(clip.id, dSec, dTrack)
                                        },
                                        onFlexStretch = { newDur ->
                                            onFlexStretchClip(clip.id, newDur)
                                        },
                                        onTrimEdge = { isLeft, deltaSec ->
                                            onTrimClipEdge(clip.id, isLeft, deltaSec)
                                        },
                                        onFadeChange = { fIn, fOut ->
                                            onUpdateClipFadeForId(clip.id, fIn, fOut)
                                        }
                                    )
                                }

                                // Cubasis-style Live Recording Region & Moving Waveform while actively recording
                                val recTargetId = state.meters.recordingTrackId
                                    ?: state.tracks.firstOrNull { it.armed }?.id
                                    ?: state.selectedTrackId
                                if (state.isRecording && track.id == recTargetId) {
                                    val recStart = if (state.meters.isActivelyRecording) state.meters.recordingStartSec else state.playheadSec
                                    val recDur = (state.playheadSec - recStart).coerceAtLeast(0.18)
                                    val recWidthDp = (dpPerSec * recDur.toFloat()).coerceAtLeast(18.dp)
                                    val liveBins = state.meters.recordingLivePeaks
                                    Box(
                                        modifier = Modifier
                                            .offset(x = dpPerSec * recStart.toFloat(), y = 1.dp)
                                            .width(recWidthDp)
                                            .height(rowHeight - 2.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        AccentRed.copy(alpha = 0.58f),
                                                        AccentRed.copy(alpha = 0.28f)
                                                    )
                                                )
                                            )
                                            .border(
                                                width = 1.6.dp,
                                                color = AccentRed.copy(alpha = recPulseAlpha),
                                                shape = RoundedCornerShape(4.dp)
                                            )
                                            .testTag("live_recording_region")
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize().padding(top = 15.dp, bottom = 3.dp)) {
                                            val w = size.width
                                            val h = size.height
                                            val cy = h / 2f
                                            if (liveBins.isNotEmpty()) {
                                                val step = w / liveBins.size.toFloat()
                                                val bw = (step * 0.65f).coerceAtLeast(1.5f)
                                                for (i in liveBins.indices) {
                                                    val amp = liveBins[i].coerceIn(0.05f, 1f)
                                                    val bh = amp * h * 0.88f
                                                    drawRect(
                                                        color = Color.White.copy(alpha = 0.88f),
                                                        topLeft = Offset(i * step, cy - bh / 2f),
                                                        size = Size(bw, bh)
                                                    )
                                                }
                                            } else {
                                                drawLine(Color.White.copy(alpha = 0.6f), Offset(0f, cy), Offset(w, cy), 1.5.dp.toPx())
                                            }
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(14.dp)
                                                .background(AccentRed.copy(alpha = 0.85f))
                                                .padding(horizontal = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White.copy(alpha = recPulseAlpha))
                                            )
                                            Text(
                                                text = "REC ${String.format("%.1f", recDur)}s",
                                                color = Color.White,
                                                fontSize = 7.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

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
                                            path.moveTo(0f, valToY(pts.first().value))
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

                    // Crisp Gold Playhead Line (pulses Red during recording like Cubasis!)
                    Box(
                        modifier = Modifier
                            .offset(x = dpPerSec * state.playheadSec.toFloat())
                            .width(if (state.isRecording) 2.5.dp else 2.dp)
                            .height(totalH)
                            .background(if (state.isRecording) AccentRed.copy(alpha = recPulseAlpha) else AccentGoldBright)
                    )
                    if (state.isRecording) {
                        Box(
                            modifier = Modifier
                                .offset(x = (dpPerSec * state.playheadSec.toFloat() - 5.dp).coerceAtLeast(0.dp), y = 0.dp)
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(AccentRed.copy(alpha = recPulseAlpha))
                                .border(1.5.dp, Color.White, CircleShape)
                        )
                    }
                }
            }
        }

        // BandLab-style Tap-a-Clip Floating Quick Action Bar
        if (selectedClip != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp, start = 216.dp, end = 98.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xEE141822))
                    .border(1.dp, AccentAmber.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("clip_quick_menu"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ClipQuickBtn("Gain", Icons.Filled.VolumeUp, AccentAmber, "clip_btn_gain") { showClipGainSheet = true }
                ClipQuickBtn("Stretch", Icons.Filled.OpenInFull, Color(0xFF38BDF8), "clip_btn_stretch") { onSetStretchMode(TimelineTool.FLEXTIME) }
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
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .clickable { onSelectClip(null) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Clip Menu", tint = TextMuted, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Cubasis-style Floating Dark Time Stretch Panel (matching user screenshot)
        if (state.showTimeStretchPanel) {
            TimeStretchFloatingPanel(
                isManualActive = state.timelineTool == TimelineTool.FLEXTIME,
                selectedAlgo = state.stretchAlgorithm,
                onSelectManual = { onSetStretchMode(TimelineTool.FLEXTIME) },
                onAutoStretch = onAutoStretchClip,
                onResetStretch = onResetStretchClip,
                onSelectAlgorithm = onSetStretchAlgorithm,
                onDismiss = onDismissStretchPanel,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
            )
        }

        // Bottom-right Compact Zoom Controls (matching Cubasis corner slider vibe)
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xDD171C28))
                .border(1.dp, Color(0xFF2B3448), RoundedCornerShape(6.dp))
                .padding(horizontal = 3.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmallSquareFab(Icons.Filled.ZoomOut, "Zoom out", onZoomOut)
            SmallSquareFab(Icons.Filled.ZoomIn, "Zoom in", onZoomIn)
        }
    }

    // System Info Diagnostic Dialog
    if (showSystemInfoDialog) {
        val infoText = remember(showSystemInfoDialog) { onGetSystemInfo() }
        AlertDialog(
            onDismissRequest = { showSystemInfoDialog = false },
            containerColor = Color(0xFF171C28),
            titleContentColor = AccentAmber,
            title = { Text("System Info • Audio Engine", fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = infoText,
                    color = TextPrimary,
                    fontSize = 11.5.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { showSystemInfoDialog = false }) {
                    Text("Close", color = AccentAmber, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Clip Gain Dialog
    if (showClipGainSheet && selectedClip != null) {
        var tmpGain by remember(selectedClip.id) { mutableFloatStateOf(selectedClip.gain) }
        AlertDialog(
            onDismissRequest = { showClipGainSheet = false },
            containerColor = Color(0xFF171C28),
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
            containerColor = Color(0xFF171C28),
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
            containerColor = Color(0xFF171C28),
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
private fun InspectorMenuRow(
    label: String,
    subValue: String?,
    icon: ImageVector,
    active: Boolean,
    activeColor: Color = Color(0xFF5F9BE6),
    swatchColor: Color? = null,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(25.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (active) activeColor.copy(alpha = 0.22f) else Color(0xFF202636))
            .border(
                width = 0.7.dp,
                color = if (active) activeColor else Color(0xFF323C52),
                shape = RoundedCornerShape(3.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 5.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                fontSize = 8.2.sp,
                lineHeight = 9.sp,
                fontWeight = FontWeight.Bold,
                color = if (active) Color.White else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subValue != null) {
                Text(
                    text = subValue,
                    fontSize = 6.5.sp,
                    lineHeight = 7.sp,
                    color = if (active) activeColor else AccentAmber,
                    maxLines = 1
                )
            }
        }
        if (swatchColor != null) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(0.8.dp, Color.White.copy(alpha = 0.75f), CircleShape)
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) activeColor else TextSecondary,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun TrackGridBtn(
    label: String,
    active: Boolean,
    activeColor: Color,
    modifier: Modifier = Modifier,
    tag: String = "arrange_btn_${label.lowercase()}",
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(21.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (active) activeColor else Color(0xFF2A3244))
            .border(0.7.dp, if (active) activeColor else Color(0xFF141822), RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = if (label.length > 2) 7.sp else 8.5.sp,
            lineHeight = 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) Color(0xFF0E1118) else TextPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun FooterTrackBtn(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    tint: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 1.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) tint else TextMuted.copy(alpha = 0.35f),
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            fontSize = 6.5.sp,
            lineHeight = 7.sp,
            fontWeight = FontWeight.Bold,
            color = if (enabled) TextSecondary else TextMuted.copy(alpha = 0.35f),
            maxLines = 1
        )
    }
}

@Composable
private fun ClipQuickBtn(
    label: String,
    icon: ImageVector,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(30.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF232A3A))
            .border(1.dp, Color(0xFF39435A), RoundedCornerShape(4.dp))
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
private fun SmallSquareFab(icon: ImageVector, desc: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF232A3A))
            .border(0.8.dp, Color(0xFF38435B), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = AccentAmber, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun AeClipBlock(
    clip: AudioClip,
    isSelected: Boolean,
    timelineTool: TimelineTool,
    pxPerSec: Float,
    dpPerSec: Dp,
    rowHeightPx: Float,
    height: Dp,
    onSelect: () -> Unit,
    onMoveDelta: (Double, Int) -> Unit,
    onFlexStretch: (Double) -> Unit,
    onTrimEdge: (isLeft: Boolean, deltaSec: Double) -> Unit = { _, _ -> },
    onFadeChange: (fadeInSec: Float, fadeOutSec: Float) -> Unit = { _, _ -> }
) {
    val currentMove by rememberUpdatedState(onMoveDelta)
    val currentFlex by rememberUpdatedState(onFlexStretch)
    val currentTrim by rememberUpdatedState(onTrimEdge)
    val currentFade by rememberUpdatedState(onFadeChange)
    val currentDur by rememberUpdatedState(clip.durationSec)
    val currentFadeIn by rememberUpdatedState(clip.fadeInSec)
    val currentFadeOut by rememberUpdatedState(clip.fadeOutSec)
    val canMove = timelineTool == TimelineTool.MOVE_CLIPS
    val isFlexMode = timelineTool == TimelineTool.FLEXTIME
    val baseColor = Color(clip.colorHex)
    val widthDp = (dpPerSec * clip.durationSec.toFloat()).coerceAtLeast(42.dp)
    var dragAccumY by remember { mutableFloatStateOf(0f) }

    val borderCol = when {
        canMove && isSelected -> AccentGoldBright
        canMove -> AccentAmber.copy(alpha = 0.85f)
        isFlexMode -> Color(0xFF38BDF8)
        isSelected -> Color(0xFF7CF0A8)
        else -> Color.Black.copy(alpha = 0.65f)
    }

    Box(
        modifier = Modifier
            .offset(x = dpPerSec * clip.startSec.toFloat(), y = 1.dp)
            .width(widthDp)
            .height(height)
            .clip(RoundedCornerShape(4.dp))
            .background(
                Brush.verticalGradient(
                    listOf(baseColor.copy(alpha = 0.90f), baseColor.copy(alpha = 0.56f))
                )
            )
            .border(
                if (isSelected || canMove || isFlexMode) 1.8.dp else 1.dp,
                borderCol,
                RoundedCornerShape(4.dp)
            )
            .pointerInput(clip.id) { detectTapGestures { onSelect() } }
            .then(
                // STRICT LOCK: clips ONLY drag-move when user explicitly allows "Move clips mode"!
                if (canMove) {
                    Modifier.pointerInput(clip.id, pxPerSec, rowHeightPx) {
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
                } else {
                    Modifier
                }
            )
    ) {
        // n-Track style dark crisp clip title strip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(15.dp)
                .background(Color.Black.copy(alpha = 0.42f))
        )

        // n-Track style fine centered waveform bars + translucent diagonal Fade wedges
        Canvas(modifier = Modifier.fillMaxSize().padding(top = 15.dp, bottom = 3.dp)) {
            val peaks = clip.peaks
            if (peaks.isEmpty()) return@Canvas
            val w = size.width
            val h = size.height
            val cy = h / 2f
            val gainVisual = clip.gain.coerceIn(0.15f, 1.8f)

            // Draw crisp centered horizontal baseline
            drawLine(Color.White.copy(alpha = 0.20f), Offset(0f, cy), Offset(w, cy), 0.9.dp.toPx())

            val barCount = (w / 2.6.dp.toPx()).toInt().coerceIn(12, 220)
            val barStep = w / barCount.toFloat()
            val barWidth = (barStep * 0.62f).coerceAtLeast(1.2f)
            for (i in 0 until barCount) {
                val frac = i.toFloat() / barCount.toFloat()
                val rawIdx = (frac * (peaks.size - 1)).toInt().coerceIn(0, peaks.lastIndex)
                val srcIdx = if (clip.reversed) (peaks.lastIndex - rawIdx) else rawIdx
                val amp = (peaks[srcIdx] * gainVisual).coerceIn(0.03f, 1f)
                val halfH = amp * cy * 0.92f
                val x = i * barStep
                drawLine(
                    color = Color.White.copy(alpha = 0.90f),
                    start = Offset(x, cy - halfH),
                    end = Offset(x, cy + halfH),
                    strokeWidth = barWidth,
                    cap = StrokeCap.Round
                )
            }

            if (clip.fadeInSec > 0.02f && clip.durationSec > 0.1) {
                val fw = ((clip.fadeInSec / clip.durationSec.toFloat()) * w).coerceIn(0f, w * 0.5f)
                val fp = Path().apply { moveTo(0f, 0f); lineTo(fw, 0f); lineTo(0f, h); close() }
                drawPath(fp, Color(0xFF0A101C).copy(alpha = 0.52f))
                drawLine(Color(0xFF7CF0A8), Offset(0f, h), Offset(fw, 0f), 2.dp.toPx())
            }
            if (clip.fadeOutSec > 0.02f && clip.durationSec > 0.1) {
                val fw = ((clip.fadeOutSec / clip.durationSec.toFloat()) * w).coerceIn(0f, w * 0.5f)
                val fp = Path().apply { moveTo(w, 0f); lineTo(w - fw, 0f); lineTo(w, h); close() }
                drawPath(fp, Color(0xFF0A101C).copy(alpha = 0.52f))
                drawLine(Color(0xFF7CF0A8), Offset(w - fw, 0f), Offset(w, h), 2.dp.toPx())
            }
        }

        val gainTag = if (kotlin.math.abs(clip.gain - 1f) > 0.04f) " • ${(clip.gain * 100).toInt()}%" else ""
        val stretchTag = if (kotlin.math.abs(clip.stretchRatio - 1f) > 0.03f) " • ${String.format("%.2f", clip.stretchRatio)}x" else ""
        val revTag = if (clip.reversed) " ⇄" else ""
        Text(
            text = "${clip.name}$gainTag$stretchTag$revTag",
            fontSize = 8.5.sp,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = if (isSelected) 16.dp else 4.dp, vertical = 1.dp)
        )

        // n-Track style TAP-TO-TRIM `||` handles + circular FADE IN/OUT handles on selected clip!
        if (isSelected && !isFlexMode) {
            // Left Trim `||` pill handle
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(14.dp)
                    .fillMaxHeight(0.68f)
                    .clip(RoundedCornerShape(topEnd = 5.dp, bottomEnd = 5.dp))
                    .background(Color(0xFF7CF0A8).copy(alpha = 0.90f))
                    .border(0.8.dp, Color(0xFF0E1812), RoundedCornerShape(topEnd = 5.dp, bottomEnd = 5.dp))
                    .pointerInput(clip.id, pxPerSec) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            currentTrim(true, (dragAmount / pxPerSec).toDouble())
                        }
                    }
                    .testTag("clip_trim_left_${clip.id}"),
                contentAlignment = Alignment.Center
            ) {
                Text("||", color = Color(0xFF0D1812), fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
            }

            // Right Trim `||` pill handle
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(14.dp)
                    .fillMaxHeight(0.68f)
                    .clip(RoundedCornerShape(topStart = 5.dp, bottomStart = 5.dp))
                    .background(Color(0xFF7CF0A8).copy(alpha = 0.90f))
                    .border(0.8.dp, Color(0xFF0E1812), RoundedCornerShape(topStart = 5.dp, bottomStart = 5.dp))
                    .pointerInput(clip.id, pxPerSec) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            currentTrim(false, (dragAmount / pxPerSec).toDouble())
                        }
                    }
                    .testTag("clip_trim_right_${clip.id}"),
                contentAlignment = Alignment.Center
            ) {
                Text("||", color = Color(0xFF0D1812), fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
            }

            // Top-Left Emerald-Gold One-Tap + Drag Fade-In Handle
            val fadeInOffsetDp = (dpPerSec * clip.fadeInSec).coerceIn(0.dp, (widthDp * 0.45f).coerceAtLeast(0.dp))
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = fadeInOffsetDp, y = 0.dp)
                    .size(20.dp)
                    .clip(RoundedCornerShape(bottomEnd = 6.dp, topStart = 3.dp))
                    .background(Brush.linearGradient(listOf(AccentGoldBright, Color(0xFFD5A64E))))
                    .border(1.dp, Color(0xFF041A14), RoundedCornerShape(bottomEnd = 6.dp, topStart = 3.dp))
                    .pointerInput(clip.id, pxPerSec) {
                        detectTapGestures {
                            val maxFade = (currentDur * 0.5).toFloat().coerceAtLeast(0.1f)
                            val nextIn = when {
                                currentFadeIn < 0.08f -> minOf(0.25f, maxFade)
                                currentFadeIn < 0.42f -> minOf(0.60f, maxFade)
                                currentFadeIn < 0.80f -> minOf(1.00f, maxFade)
                                else -> 0f
                            }
                            currentFade(nextIn, currentFadeOut)
                        }
                    }
                    .pointerInput(clip.id, pxPerSec) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            val maxFade = (currentDur * 0.5).toFloat().coerceAtLeast(0f)
                            val nextIn = (currentFadeIn + dragAmount / pxPerSec).coerceIn(0f, maxFade)
                            currentFade(nextIn, currentFadeOut)
                        }
                    }
                    .testTag("clip_fade_in_${clip.id}"),
                contentAlignment = Alignment.Center
            ) {
                Text("◢", color = Color(0xFF041A14), fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold)
            }

            // Top-Right Emerald-Gold One-Tap + Drag Fade-Out Handle
            val fadeOutOffsetDp = (dpPerSec * clip.fadeOutSec).coerceIn(0.dp, (widthDp * 0.45f).coerceAtLeast(0.dp))
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = -fadeOutOffsetDp, y = 0.dp)
                    .size(20.dp)
                    .clip(RoundedCornerShape(bottomStart = 6.dp, topEnd = 3.dp))
                    .background(Brush.linearGradient(listOf(AccentGoldBright, Color(0xFFD5A64E))))
                    .border(1.dp, Color(0xFF041A14), RoundedCornerShape(bottomStart = 6.dp, topEnd = 3.dp))
                    .pointerInput(clip.id, pxPerSec) {
                        detectTapGestures {
                            val maxFade = (currentDur * 0.5).toFloat().coerceAtLeast(0.1f)
                            val nextOut = when {
                                currentFadeOut < 0.08f -> minOf(0.25f, maxFade)
                                currentFadeOut < 0.42f -> minOf(0.60f, maxFade)
                                currentFadeOut < 0.80f -> minOf(1.00f, maxFade)
                                else -> 0f
                            }
                            currentFade(currentFadeIn, nextOut)
                        }
                    }
                    .pointerInput(clip.id, pxPerSec) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            val maxFade = (currentDur * 0.5).toFloat().coerceAtLeast(0f)
                            val nextOut = (currentFadeOut - dragAmount / pxPerSec).coerceIn(0f, maxFade)
                            currentFade(currentFadeIn, nextOut)
                        }
                    }
                    .testTag("clip_fade_out_${clip.id}"),
                contentAlignment = Alignment.Center
            ) {
                Text("◣", color = Color(0xFF041A14), fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        // MOVE badge when in MOVE_CLIPS mode
        if (canMove) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 18.dp, top = 1.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(AccentAmber)
                    .padding(horizontal = 3.dp)
            ) {
                Text("MOVE", fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0E1118))
            }
        }

        // Cubasis-style Stretch Mode visuals: white top-right ◄ 100% ► readout + bottom-right blue corner ► handle
        if (isFlexMode) {
            val pct = (clip.stretchRatio * 100f).roundToInt()
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 3.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.96f))
                    .border(0.8.dp, Color(0xFF0E1726), RoundedCornerShape(3.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
                    .testTag("clip_stretch_pct_${clip.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text("◄", fontSize = 7.sp, color = Color(0xFF0E1726), fontWeight = FontWeight.Bold)
                Text("$pct%", fontSize = 8.sp, color = Color(0xFF0E1726), fontWeight = FontWeight.ExtraBold)
                Text("►", fontSize = 7.sp, color = Color(0xFF0E1726), fontWeight = FontWeight.Bold)
            }

            // Wide transparent right-edge drag zone for effortless stretching
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(26.dp)
                    .pointerInput(clip.id, pxPerSec) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            val nextDur = (currentDur + dragAmount / pxPerSec).coerceIn(0.35, 90.0)
                            currentFlex(nextDur)
                        }
                    }
                    .testTag("clip_flex_handle_${clip.id}"),
                contentAlignment = Alignment.BottomEnd
            ) {
                // Bright sky-blue corner triangle handle (►) matching screenshot
                Box(
                    modifier = Modifier
                        .padding(end = 2.dp, bottom = 2.dp)
                        .size(18.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF38BDF8))
                        .border(0.8.dp, Color(0xFF0E1726), RoundedCornerShape(3.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("►", fontSize = 10.sp, color = Color(0xFF0E1726), fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun TimeStretchFloatingPanel(
    isManualActive: Boolean,
    selectedAlgo: StretchAlgorithm,
    onSelectManual: () -> Unit,
    onAutoStretch: () -> Unit,
    onResetStretch: () -> Unit,
    onSelectAlgorithm: (StretchAlgorithm) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var algoExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .width(236.dp)
            .shadow(10.dp, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xF5343A43))
            .border(1.dp, Color(0xFF555E6B), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp)
            .testTag("time_stretch_panel"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header row: centered title + close icon
        Box(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Time Stretch",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center)
            )
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Close Time Stretch",
                tint = TextSecondary,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(20.dp)
                    .clickable(onClick = onDismiss)
            )
        }

        // Action row: MANUAL (glowing sky-blue) | AUTO | RESET
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TimeStretchModeTile(
                label = "MANUAL",
                active = isManualActive,
                tag = "stretch_btn_manual",
                modifier = Modifier.weight(1f),
                onClick = onSelectManual
            ) { tint ->
                Icon(Icons.Filled.OpenInFull, contentDescription = "Manual Stretch", tint = tint, modifier = Modifier.size(18.dp))
            }
            TimeStretchModeTile(
                label = "AUTO",
                active = false,
                tag = "stretch_btn_auto",
                modifier = Modifier.weight(1f),
                onClick = onAutoStretch
            ) { tint ->
                Box(
                    modifier = Modifier
                        .border(1.3.dp, tint, RoundedCornerShape(3.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text("A", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = tint)
                }
            }
            TimeStretchModeTile(
                label = "RESET",
                active = false,
                tag = "stretch_btn_reset",
                modifier = Modifier.weight(1f),
                onClick = onResetStretch
            ) { tint ->
                Icon(Icons.Filled.HighlightOff, contentDescription = "Reset Stretch", tint = tint, modifier = Modifier.size(18.dp))
            }
        }

        // Algorithm selector dropdown row matching screenshot
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Algorithm:", fontSize = 12.sp, color = Color(0xFFCBD5E1))
            Box(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF232830))
                        .border(1.dp, Color(0xFF6B7280), RoundedCornerShape(4.dp))
                        .clickable { algoExpanded = true }
                        .padding(horizontal = 8.dp)
                        .testTag("stretch_algo_dropdown"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(selectedAlgo.label, fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Medium)
                    Text("▾", fontSize = 11.sp, color = Color(0xFFCBD5E1))
                }
                DropdownMenu(
                    expanded = algoExpanded,
                    onDismissRequest = { algoExpanded = false },
                    modifier = Modifier.background(Color(0xFF232830))
                ) {
                    StretchAlgorithm.entries.forEach { algo ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = algo.label,
                                    color = if (algo == selectedAlgo) Color(0xFF38BDF8) else Color.White,
                                    fontWeight = if (algo == selectedAlgo) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                algoExpanded = false
                                onSelectAlgorithm(algo)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeStretchModeTile(
    label: String,
    active: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit
) {
    val bg = if (active) Color(0xFF38BDF8) else Color(0xFF2B313A)
    val fg = if (active) Color(0xFF0E1726) else Color(0xFFD1D5DB)
    Column(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(bg)
            .border(1.dp, if (active) Color(0xFF7DD3FC) else Color(0xFF4B5563), RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        icon(fg)
        Spacer(Modifier.height(2.dp))
        Text(label, fontSize = 7.5.sp, fontWeight = FontWeight.ExtraBold, color = fg, maxLines = 1)
    }
}

