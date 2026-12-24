package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.audio.*
import com.example.ui.theme.*
import kotlin.math.floor
import kotlin.math.max

private val GoldActiveBrush = Brush.verticalGradient(
    listOf(Color(0xFFF0D39B), Color(0xFFC89D58))
)

/**
 * Compact Cubasis-style Top Transport Bar (36dp) tuned so ALL controls fit simultaneously
 * on a single phone landscape screen with ZERO horizontal clipping:
 * [Hub] [Tabs: Arrange/Mixer/Tune/FX/Master icons] | [1.1.1] | [RTZ][Loop][Play][Stop][Rec][CLK] | [-120+] | [Setup]
 */
@Composable
fun StudioTopToolbar(
    state: StudioUiState,
    onSelectTab: (StudioTab) -> Unit,
    onOpenHub: () -> Unit,
    onRtz: () -> Unit,
    onToggleLoop: () -> Unit,
    onTogglePlay: () -> Unit,
    onStop: () -> Unit,
    onToggleRecord: () -> Unit,
    onToggleMetronome: () -> Unit,
    onBpmDelta: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalSec = state.playheadSec.coerceAtLeast(0.0)
    val totalBeats = totalSec * (state.bpm / 60.0)
    val bar = (totalBeats / 4.0).toInt() + 1
    val beat = (totalBeats % 4.0).toInt() + 1
    val sixteenth = ((totalBeats - floor(totalBeats)) * 4.0).toInt() + 1

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF0A3A2E), Color(0xFF04221B))))
            .border(width = 0.8.dp, color = AccentAmberSoft.copy(alpha = 0.65f))
            .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Hub + Compact icon view tabs (all visible at once!)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            TopIconButton(Icons.Filled.Home, "Hub", false, "btn_hub", onOpenHub)
            StudioTab.entries.forEach { tab ->
                val icon = when (tab) {
                    StudioTab.ARRANGE -> Icons.Filled.ViewTimeline
                    StudioTab.MIXER -> Icons.Filled.Tune
                    StudioTab.TUNE_PRO -> Icons.Filled.GraphicEq
                    StudioTab.FX -> Icons.Filled.Hub
                    StudioTab.MASTER -> Icons.Filled.Equalizer
                }
                TopIconButton(
                    icon = icon,
                    desc = tab.label,
                    active = state.activeTab == tab,
                    tag = "top_tab_${tab.name.lowercase()}",
                    onClick = { onSelectTab(tab) }
                )
            }
        }

        // Center-Left: Bar.Beat.16th Timecode LCD
        Box(
            modifier = Modifier
                .width(58.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF031914))
                .border(0.9.dp, AccentAmberSoft.copy(alpha = 0.78f), RoundedCornerShape(4.dp))
                .testTag("lcd_timecode"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (state.countInBeatsRemaining > 0) "CNT ${state.countInBeatsRemaining}"
                else "$bar.$beat.$sixteenth",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = when {
                    state.countInBeatsRemaining > 0 -> AccentGoldBright
                    state.isRecording -> AccentRed
                    else -> TextPrimary
                },
                maxLines = 1
            )
        }

        // Center: All Transport Keys always visible!
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            TopTransportKey(false, AccentAmber, "rtz_button", onRtz) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = "Return to Zero", tint = TextPrimary, modifier = Modifier.size(17.dp))
            }
            TopTransportKey(state.loopEnabled, AccentAmber, "btn_loop", onToggleLoop) {
                Icon(
                    Icons.Filled.Repeat,
                    contentDescription = "Loop",
                    tint = if (state.loopEnabled) Color(0xFF10131C) else TextPrimary,
                    modifier = Modifier.size(15.dp)
                )
            }
            // Circular Emerald-Gold Play/Pause button matching WA1480
            Box(
                modifier = Modifier
                    .size(31.dp)
                    .clip(CircleShape)
                    .background(
                        if (state.isPlaying) GoldActiveBrush
                        else Brush.radialGradient(listOf(Color(0xFF146B54), Color(0xFF062920)))
                    )
                    .border(
                        width = 1.4.dp,
                        brush = Brush.verticalGradient(listOf(Color(0xFFFFEBB8), AccentAmber, Color(0xFF8C6934))),
                        shape = CircleShape
                    )
                    .clickable(onClick = onTogglePlay)
                    .testTag("play_pause_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = if (state.isPlaying) Color(0xFF141008) else AccentGoldBright,
                    modifier = Modifier.size(19.dp)
                )
            }
            TopTransportKey(false, AccentAmber, "stop_button", onStop) {
                Icon(Icons.Filled.Stop, contentDescription = "Stop", tint = AccentGoldBright, modifier = Modifier.size(16.dp))
            }
            // Circular glowing red Record button matching WA1480
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(
                        if (state.isRecording) Brush.radialGradient(listOf(Color(0xFFFF5252), Color(0xFFB71C1C)))
                        else Brush.radialGradient(listOf(Color(0xFF4A1313), Color(0xFF1C0909)))
                    )
                    .border(
                        width = 1.2.dp,
                        color = if (state.isRecording) Color(0xFFFFB4B4) else AccentRed.copy(alpha = 0.85f),
                        shape = CircleShape
                    )
                    .clickable(onClick = onToggleRecord)
                    .testTag("record_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(if (state.isRecording) Color.White else AccentRed)
                )
            }
            val clkAudible = state.metronomeEnabled || (state.isRecording && state.audioSettings.metronomeInRecord)
            TopTransportKey(clkAudible, AccentAmber, "btn_clk", onToggleMetronome) {
                Icon(
                    if (clkAudible) Icons.Filled.AvTimer else Icons.Filled.VolumeOff,
                    contentDescription = if (clkAudible) "Mute Metronome" else "Metronome Off",
                    tint = if (clkAudible) Color(0xFF10131C) else AccentRed,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        // Right: Compact BPM Stepper + Settings Gear
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF05241C))
                    .border(0.9.dp, Color(0xFF256150), RoundedCornerShape(4.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .width(22.dp)
                        .clickable { onBpmDelta(-1) }
                        .testTag("bpm_minus_btn"),
                    contentAlignment = Alignment.Center
                ) { Text("-", color = AccentAmber, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                Text(
                    text = "${state.bpm}.0",
                    fontSize = 10.sp,
                    color = AccentGoldBright,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Box(
                    Modifier
                        .fillMaxHeight()
                        .width(22.dp)
                        .clickable { onBpmDelta(1) }
                        .testTag("bpm_plus_btn"),
                    contentAlignment = Alignment.Center
                ) { Text("+", color = AccentAmber, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
            }
            TopIconButton(Icons.Filled.Settings, "Setup", state.settingsOpen, "btn_setup", onOpenSettings)
        }
    }
}

/**
 * Crisp unclipped Secondary Action Toolbar (32dp) directly under top bar on ARRANGE.
 * Every icon & label is sized cleanly for landscape phone screens — ZERO sliced text!
 */
@Composable
fun ArrangeActionBar(
    state: StudioUiState,
    onSetTool: (TimelineTool) -> Unit,
    onToggleStretch: () -> Unit = {},
    onSplit: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onImport: () -> Unit,
    onAddTrack: () -> Unit,
    onDuplicateClip: () -> Unit,
    onDeleteClip: () -> Unit,
    onNewProject: () -> Unit,
    onToggleRecClick: () -> Unit,
    onToggleSnap: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showModeMenu by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .background(Color(0xFF062920))
            .border(width = 0.7.dp, color = Color(0xFF1F5446))
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        // Active Interaction Mode trigger button (opens 5-mode popup menu!)
        Box(modifier = Modifier.fillMaxHeight()) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(min = 46.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        if (state.timelineTool == TimelineTool.MOVE_CLIPS) AccentAmber.copy(alpha = 0.24f)
                        else Color(0xFF0B3A2E)
                    )
                    .border(
                        width = 0.9.dp,
                        color = if (state.timelineTool == TimelineTool.MOVE_CLIPS) AccentAmber else Color(0xFF2C6B59),
                        shape = RoundedCornerShape(4.dp)
                    )
                    .clickable { showModeMenu = true }
                    .padding(horizontal = 5.dp)
                    .testTag("timeline_mode_picker_btn"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    TimelineModeIcon(
                        tool = state.timelineTool,
                        tint = if (state.timelineTool == TimelineTool.MOVE_CLIPS) AccentGoldBright else TextPrimary,
                        iconSize = 13.dp
                    )
                    Text("▾", fontSize = 7.sp, color = AccentAmber)
                }
                Text(
                    text = state.timelineTool.shortLabel,
                    fontSize = 6.5.sp,
                    lineHeight = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (state.timelineTool == TimelineTool.MOVE_CLIPS) AccentGoldBright else TextSecondary,
                    maxLines = 1
                )
            }

            if (showModeMenu) {
                TimelineModePickerPopup(
                    selectedTool = state.timelineTool,
                    alignment = Alignment.TopStart,
                    offset = IntOffset(0, 96),
                    onSelect = { tool ->
                        showModeMenu = false
                        onSetTool(tool)
                    },
                    onDismiss = { showModeMenu = false }
                )
            }
        }

        ActionToolItem("SPLIT", Icons.Filled.ContentCut, false, state.selectedClipId != null, "btn_split", onSplit)
        val stretchActive = state.timelineTool == TimelineTool.FLEXTIME || state.showTimeStretchPanel
        ActionToolItem(
            label = "STRETCH",
            icon = Icons.Filled.OpenInFull,
            active = stretchActive,
            enabled = true,
            tag = "btn_stretch",
            onClick = onToggleStretch,
            accentOverride = Color(0xFF38BDF8)
        )
        ActionToolItem("UNDO", Icons.AutoMirrored.Filled.Undo, false, state.canUndo, "btn_undo", onUndo)
        ActionToolItem("REDO", Icons.AutoMirrored.Filled.Redo, false, state.canRedo, "btn_redo", onRedo)

        Box(Modifier.width(0.8.dp).height(18.dp).background(Color(0xFF1F5446)))

        ActionToolItem("IMPORT", Icons.Filled.FolderOpen, false, true, "btn_import", onImport)
        ActionToolItem("ADD", Icons.Filled.Add, false, true, "btn_add_track", onAddTrack)
        ActionToolItem("DUP", Icons.Filled.ContentCopy, false, state.selectedClipId != null, "act_dup", onDuplicateClip)
        ActionToolItem("DEL", Icons.Filled.DeleteOutline, false, state.selectedClipId != null, "btn_remove", onDeleteClip, accentOverride = AccentRed)
        ActionToolItem("NEW", Icons.Filled.NoteAdd, false, true, "btn_new_project", onNewProject)

        Box(Modifier.width(0.8.dp).height(18.dp).background(Color(0xFF1F5446)))

        ActionToolItem(
            label = if (state.audioSettings.metronomeInRecord) "CLK ON" else "CLK OFF",
            icon = if (state.audioSettings.metronomeInRecord) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
            active = state.audioSettings.metronomeInRecord,
            enabled = true,
            tag = "btn_rec_clk",
            onClick = onToggleRecClick,
            accentOverride = if (state.audioSettings.metronomeInRecord) AccentAmber else AccentRed
        )
        ActionToolItem(
            label = if (state.audioSettings.snapToGrid) "1/8 SNAP" else "FREE",
            icon = Icons.Filled.GridOn,
            active = state.audioSettings.snapToGrid,
            enabled = true,
            tag = "btn_snap",
            onClick = onToggleSnap
        )
    }
}

@Composable
private fun ActionToolItem(
    label: String,
    icon: ImageVector,
    active: Boolean,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit,
    accentOverride: Color = AccentAmber
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .widthIn(min = 38.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) accentOverride.copy(alpha = 0.22f) else Color.Transparent)
            .border(
                width = if (active) 0.8.dp else 0.dp,
                color = if (active) accentOverride.copy(alpha = 0.7f) else Color.Transparent,
                shape = RoundedCornerShape(4.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = when {
                !enabled -> TextMuted.copy(alpha = 0.35f)
                active -> accentOverride
                else -> TextSecondary
            },
            modifier = Modifier.size(13.dp)
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = label,
            fontSize = 6.5.sp,
            lineHeight = 7.sp,
            fontWeight = FontWeight.Bold,
            color = when {
                !enabled -> TextMuted.copy(alpha = 0.35f)
                active -> accentOverride
                else -> TextSecondary
            },
            maxLines = 1
        )
    }
}

@Composable
private fun TopIconButton(
    icon: ImageVector,
    desc: String,
    active: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(
                if (active) GoldActiveBrush
                else Brush.verticalGradient(listOf(Color(0xFF0D3E31), Color(0xFF06251D)))
            )
            .border(
                width = 0.9.dp,
                color = if (active) Color(0xFFFFEBB8) else Color(0xFF256150),
                shape = RoundedCornerShape(5.dp)
            )
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = if (active) Color(0xFF1A1408) else AccentAmber,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun TopTransportKey(
    active: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(
                if (active) Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.78f)))
                else Brush.verticalGradient(listOf(Color(0xFF0D3E31), Color(0xFF06251D)))
            )
            .border(
                width = 0.9.dp,
                color = if (active) Color(0xFFFFEBB8) else Color(0xFF2C6B59),
                shape = RoundedCornerShape(5.dp)
            )
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * Ultra-slim bottom overview seek bar (24dp) maximizing vertical track workspace while
 * keeping the quick Mode Picker button (`↔●↔`) right at your thumb.
 */
@Composable
fun BottomTransportDock(
    state: StudioUiState,
    onRtz: () -> Unit,
    onTogglePlay: () -> Unit,
    onStop: () -> Unit,
    onToggleRecord: () -> Unit,
    onSeek: (Double) -> Unit,
    onSetTool: (TimelineTool) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val maxEnd = max(16.0, state.tracks.flatMap { it.clips }.maxOfOrNull { it.endSec } ?: 16.0)
    var showBottomModeMenu by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF062920), Color(0xFF031914))))
            .border(width = 0.7.dp, color = AccentAmberSoft.copy(alpha = 0.45f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Slim Emerald-Gold quick thumb transport cluster matching WA1480
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0B3A2E))
                    .border(0.8.dp, AccentAmberSoft.copy(alpha = 0.65f), CircleShape)
                    .clickable(onClick = onRtz)
                    .testTag("dock_rtz_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = "Skip", tint = AccentGoldBright, modifier = Modifier.size(13.dp))
            }
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        if (state.isPlaying) GoldActiveBrush
                        else Brush.radialGradient(listOf(Color(0xFF146B54), Color(0xFF05241C)))
                    )
                    .border(1.1.dp, AccentAmber, CircleShape)
                    .clickable(onClick = onTogglePlay)
                    .testTag("dock_play_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = "Play",
                    tint = if (state.isPlaying) Color(0xFF141008) else AccentGoldBright,
                    modifier = Modifier.size(14.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0B3A2E))
                    .border(0.8.dp, AccentAmberSoft.copy(alpha = 0.65f), CircleShape)
                    .clickable(onClick = onStop)
                    .testTag("dock_stop_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Stop, contentDescription = "Stop", tint = AccentGoldBright, modifier = Modifier.size(12.dp))
            }
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (state.isRecording) AccentRed else Color(0xFF3E1111))
                    .border(0.9.dp, if (state.isRecording) Color.White else AccentRed.copy(alpha = 0.85f), CircleShape)
                    .clickable(onClick = onToggleRecord)
                    .testTag("dock_record_btn"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (state.isRecording) Color.White else AccentRed)
                )
            }
        }

        Text(
            text = "TIMELINE",
            fontSize = 7.sp,
            fontWeight = FontWeight.Bold,
            color = AccentAmberSoft,
            letterSpacing = 0.6.sp
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF041D17))
                .border(0.75.dp, Color(0xFF225C4C), RoundedCornerShape(4.dp))
                .pointerInput(maxEnd) {
                    detectTapGestures { pos ->
                        val frac = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onSeek(frac * maxEnd)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 2.dp)) {
                val trackCount = state.tracks.size.coerceAtLeast(1)
                val rowH = (size.height / trackCount).coerceAtLeast(2f)
                drawLine(Color(0xFF1F5446), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 1.4.dp.toPx(), cap = StrokeCap.Round)
                state.tracks.forEachIndexed { idx, tr ->
                    val y = idx * rowH
                    tr.clips.forEach { clip ->
                        val x = ((clip.startSec / maxEnd) * size.width).toFloat()
                        val w = (((clip.durationSec / maxEnd) * size.width).toFloat()).coerceAtLeast(4f)
                        drawRect(
                            color = AccentAmber.copy(alpha = 0.72f),
                            topLeft = Offset(x, y + 0.5f),
                            size = Size(w, (rowH - 1f).coerceAtLeast(2f))
                        )
                    }
                }
                val px = ((state.playheadSec / maxEnd) * size.width).toFloat().coerceIn(0f, size.width)
                drawLine(AccentGreen.copy(alpha = 0.35f), Offset(px, 0f), Offset(px, size.height), strokeWidth = 5.dp.toPx())
                drawLine(AccentGreen, Offset(px, 0f), Offset(px, size.height), strokeWidth = 1.8.dp.toPx())
            }
        }

        if (state.activeTab == StudioTab.ARRANGE) {
            Box {
                Row(
                    modifier = Modifier
                        .height(22.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (state.timelineTool == TimelineTool.MOVE_CLIPS) AccentAmber.copy(alpha = 0.25f)
                            else Color(0xFF0A3A2E)
                        )
                        .border(
                            0.85.dp,
                            if (state.timelineTool == TimelineTool.MOVE_CLIPS) AccentAmber else Color(0xFF2C6B59),
                            RoundedCornerShape(4.dp)
                        )
                        .clickable { showBottomModeMenu = true }
                        .padding(horizontal = 6.dp)
                        .testTag("bottom_mode_picker_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TimelineModeIcon(
                        tool = state.timelineTool,
                        tint = if (state.timelineTool == TimelineTool.MOVE_CLIPS) AccentGoldBright else TextPrimary,
                        iconSize = 13.dp
                    )
                    Text(
                        text = state.timelineTool.shortLabel,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (state.timelineTool == TimelineTool.MOVE_CLIPS) AccentGoldBright else TextSecondary
                    )
                }

                if (showBottomModeMenu) {
                    TimelineModePickerPopup(
                        selectedTool = state.timelineTool,
                        alignment = Alignment.BottomEnd,
                        offset = IntOffset(0, -82),
                        onSelect = { tool ->
                            showBottomModeMenu = false
                            onSetTool(tool)
                        },
                        onDismiss = { showBottomModeMenu = false }
                    )
                }
            }
        }

        Text(
            text = "${state.tracks.size} CH",
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Bold,
            color = AccentGoldBright
        )
    }
}

/**
 * Floating 5-option Timeline Interaction Mode Picker:
 * Pan mode | Selection mode | Move clips mode | Draw envelopes mode | Flextime
 */
@Composable
fun TimelineModePickerPopup(
    selectedTool: TimelineTool,
    alignment: Alignment,
    offset: IntOffset,
    onSelect: (TimelineTool) -> Unit,
    onDismiss: () -> Unit
) {
    Popup(
        alignment = alignment,
        offset = offset,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, dismissOnClickOutside = true, dismissOnBackPress = true)
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xF504221B))
                .border(
                    width = 1.2.dp,
                    brush = Brush.verticalGradient(listOf(Color(0xFFF0D39B), AccentAmberSoft, Color(0xFF256150))),
                    shape = RoundedCornerShape(10.dp)
                )
                .padding(horizontal = 8.dp, vertical = 8.dp)
                .testTag("timeline_mode_popup"),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Top
        ) {
            TimelineTool.entries.forEach { tool ->
                val isSelected = tool == selectedTool
                Column(
                    modifier = Modifier
                        .width(82.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) AccentAmber.copy(alpha = 0.20f) else Color.Transparent)
                        .border(
                            width = if (isSelected) 1.dp else 0.dp,
                            color = if (isSelected) AccentAmber else Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { onSelect(tool) }
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                        .testTag("mode_opt_${tool.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    TimelineModeIcon(
                        tool = tool,
                        tint = if (isSelected) AccentGoldBright else Color.White,
                        iconSize = 26.dp
                    )
                    Text(
                        text = tool.label,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) AccentGoldBright else Color.White,
                        textAlign = TextAlign.Center,
                        lineHeight = 12.sp,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

@Composable
fun TimelineModeIcon(
    tool: TimelineTool,
    tint: Color,
    iconSize: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    when (tool) {
        TimelineTool.SELECT -> Icon(
            imageVector = Icons.Filled.Edit,
            contentDescription = tool.label,
            tint = tint,
            modifier = modifier.size(iconSize)
        )
        TimelineTool.MOVE_CLIPS -> Icon(
            imageVector = Icons.Filled.OpenWith,
            contentDescription = tool.label,
            tint = tint,
            modifier = modifier.size(iconSize)
        )
        TimelineTool.PAN -> Canvas(modifier = modifier.size(iconSize)) {
            val w = size.width
            val h = size.height
            val cy = h / 2f
            val stroke = (h * 0.11f).coerceAtLeast(1.5f)
            drawCircle(tint, radius = h * 0.17f, center = Offset(w / 2f, cy))
            drawLine(tint, Offset(w * 0.08f, cy), Offset(w * 0.27f, cy), stroke, cap = StrokeCap.Round)
            val lHead = Path().apply {
                moveTo(w * 0.21f, cy - h * 0.16f)
                lineTo(w * 0.05f, cy)
                lineTo(w * 0.21f, cy + h * 0.16f)
                close()
            }
            drawPath(lHead, tint)
            drawLine(tint, Offset(w * 0.73f, cy), Offset(w * 0.92f, cy), stroke, cap = StrokeCap.Round)
            val rHead = Path().apply {
                moveTo(w * 0.79f, cy - h * 0.16f)
                lineTo(w * 0.95f, cy)
                lineTo(w * 0.79f, cy + h * 0.16f)
                close()
            }
            drawPath(rHead, tint)
        }
        TimelineTool.DRAW_ENVELOPES -> Canvas(modifier = modifier.size(iconSize)) {
            val w = size.width
            val h = size.height
            val stroke = (h * 0.09f).coerceAtLeast(1.4f)
            drawLine(tint, Offset(w * 0.48f, h * 0.56f), Offset(w * 0.76f, h * 0.16f), stroke * 1.5f, cap = StrokeCap.Round)
            val tip = Path().apply {
                moveTo(w * 0.41f, h * 0.65f)
                lineTo(w * 0.45f, h * 0.51f)
                lineTo(w * 0.53f, h * 0.57f)
                close()
            }
            drawPath(tip, tint)
            val env = Path().apply {
                moveTo(w * 0.12f, h * 0.58f)
                lineTo(w * 0.12f, h * 0.86f)
                lineTo(w * 0.88f, h * 0.86f)
                lineTo(w * 0.88f, h * 0.58f)
                lineTo(w * 0.50f, h * 0.74f)
                close()
            }
            drawPath(env, tint.copy(alpha = 0.25f))
            val line = Path().apply {
                moveTo(w * 0.12f, h * 0.58f)
                lineTo(w * 0.50f, h * 0.74f)
                lineTo(w * 0.88f, h * 0.58f)
            }
            drawPath(line, tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawLine(tint, Offset(w * 0.12f, h * 0.86f), Offset(w * 0.88f, h * 0.86f), stroke, cap = StrokeCap.Round)
        }
        TimelineTool.FLEXTIME -> Canvas(modifier = modifier.size(iconSize)) {
            val w = size.width
            val h = size.height
            val stroke = (h * 0.085f).coerceAtLeast(1.3f)
            val cx = w * 0.5f
            val cy = h * 0.34f
            val cr = h * 0.25f
            drawCircle(tint, radius = cr, center = Offset(cx, cy), style = Stroke(width = stroke))
            drawLine(tint, Offset(cx, cy), Offset(cx, cy - cr * 0.55f), stroke, cap = StrokeCap.Round)
            drawLine(tint, Offset(cx, cy), Offset(cx + cr * 0.45f, cy + cr * 0.2f), stroke, cap = StrokeCap.Round)
            val ay = h * 0.80f
            drawLine(tint, Offset(w * 0.16f, ay), Offset(w * 0.84f, ay), stroke * 1.1f, cap = StrokeCap.Round)
            val lh = Path().apply {
                moveTo(w * 0.28f, ay - h * 0.13f)
                lineTo(w * 0.10f, ay)
                lineTo(w * 0.28f, ay + h * 0.13f)
                close()
            }
            val rh = Path().apply {
                moveTo(w * 0.72f, ay - h * 0.13f)
                lineTo(w * 0.90f, ay)
                lineTo(w * 0.72f, ay + h * 0.13f)
                close()
            }
            drawPath(lh, tint)
            drawPath(rh, tint)
        }
    }
}
