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
 * Cubasis-inspired Top Transport & Studio Navigation Bar (44dp) styled in Midnight-Navy & Champagne Gold:
 * [Hub] [Tabs: Arrange/Mixer/Tune/FX/Master] | [Bar.Beat LCD] | [RTZ] [Loop] [Play] [Stop] [Rec] [CLK] | [BPM -/+] | [Setup]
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
    val mins = floor(totalSec / 60.0).toInt()
    val secs = floor(totalSec % 60.0).toInt()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF1D2332), Color(0xFF121620))))
            .border(width = 0.8.dp, color = Color(0xFF2B3448))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Left: Hub + Primary Studio View Switchers
        TopIconButton(
            icon = Icons.Filled.Home,
            desc = "Hub",
            active = false,
            tag = "btn_hub",
            onClick = onOpenHub
        )
        StudioTab.entries.forEach { tab ->
            val icon = when (tab) {
                StudioTab.ARRANGE -> Icons.Filled.ViewTimeline
                StudioTab.MIXER -> Icons.Filled.Tune
                StudioTab.TUNE_PRO -> Icons.Filled.GraphicEq
                StudioTab.FX -> Icons.Filled.Hub
                StudioTab.MASTER -> Icons.Filled.Equalizer
            }
            TopTabChip(
                label = if (tab == StudioTab.FX) "FX" else if (tab == StudioTab.TUNE_PRO) "Tune" else tab.label,
                icon = icon,
                active = state.activeTab == tab,
                tag = "top_tab_${tab.name.lowercase()}"
            ) { onSelectTab(tab) }
        }

        Box(Modifier.width(1.dp).height(24.dp).background(Color(0xFF2E384E)))

        // Position / Bar.Beat.16th Timecode Display (matches Cubasis top readout)
        Column(
            modifier = Modifier
                .width(72.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0xFF0A0D14))
                .border(1.dp, AccentAmberSoft.copy(alpha = 0.65f), RoundedCornerShape(5.dp))
                .padding(horizontal = 4.dp)
                .testTag("lcd_timecode"),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (state.countInBeatsRemaining > 0) "CNT ${state.countInBeatsRemaining}"
                else "$bar.$beat.$sixteenth",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = when {
                    state.countInBeatsRemaining > 0 -> AccentGoldBright
                    state.isRecording -> AccentRed
                    else -> TextPrimary
                },
                maxLines = 1
            )
            Text(
                text = String.format("%02d:%02d", mins, secs),
                fontSize = 8.sp,
                color = AccentAmber.copy(alpha = 0.9f),
                maxLines = 1
            )
        }

        // Center Transport Controls right in the Top Bar (Cubasis blue-marked region!)
        TopTransportKey(false, AccentAmber, "rtz_button", onRtz) {
            Icon(Icons.Filled.SkipPrevious, contentDescription = "Return to Zero", tint = TextPrimary, modifier = Modifier.size(19.dp))
        }
        TopTransportKey(state.loopEnabled, AccentAmber, "btn_loop", onToggleLoop) {
            Icon(
                Icons.Filled.Repeat,
                contentDescription = "Loop",
                tint = if (state.loopEnabled) Color(0xFF10131C) else TextPrimary,
                modifier = Modifier.size(17.dp)
            )
        }
        TopTransportKey(state.isPlaying, AccentAmber, "play_pause_button", onTogglePlay) {
            Icon(
                if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = "Play/Pause",
                tint = if (state.isPlaying) Color(0xFF10131C) else AccentGoldBright,
                modifier = Modifier.size(21.dp)
            )
        }
        TopTransportKey(false, AccentAmber, "stop_button", onStop) {
            Icon(Icons.Filled.Stop, contentDescription = "Stop", tint = TextPrimary, modifier = Modifier.size(18.dp))
        }
        TopTransportKey(state.isRecording, AccentRed, "record_button", onToggleRecord) {
            Box(
                Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(if (state.isRecording) Color.White else AccentRed)
            )
        }
        TopTransportKey(state.metronomeEnabled, AccentAmber, "btn_clk", onToggleMetronome) {
            Icon(
                Icons.Filled.AvTimer,
                contentDescription = "Metronome",
                tint = if (state.metronomeEnabled) Color(0xFF10131C) else AccentAmber,
                modifier = Modifier.size(17.dp)
            )
        }

        Box(Modifier.width(1.dp).height(24.dp).background(Color(0xFF2E384E)))

        // BPM Stepper (matches 120.0 in top bar)
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0xFF131824))
                .border(1.dp, Color(0xFF2E384E), RoundedCornerShape(5.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { onBpmDelta(-1) }
                    .padding(horizontal = 6.dp)
                    .testTag("bpm_minus_btn"),
                contentAlignment = Alignment.Center
            ) { Text("-", color = AccentAmber, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
            Text(
                text = "${state.bpm}.0",
                fontSize = 11.sp,
                color = AccentGoldBright,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Box(
                Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { onBpmDelta(1) }
                    .padding(horizontal = 6.dp)
                    .testTag("bpm_plus_btn"),
                contentAlignment = Alignment.Center
            ) { Text("+", color = AccentAmber, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
        }

        // Right: Settings Gear
        TopIconButton(
            icon = Icons.Filled.Settings,
            desc = "Setup",
            active = state.settingsOpen,
            tag = "btn_setup",
            onClick = onOpenSettings
        )
    }
}

/**
 * Cubasis-inspired Secondary Compact Action Toolbar (38dp) directly under top bar on ARRANGE:
 * SEL | SPLIT | UNDO | REDO | IMPORT | ADD | DUP | DEL | NEW | CLK REC | SNAP 1/8
 */
@Composable
fun ArrangeActionBar(
    state: StudioUiState,
    onSetTool: (TimelineTool) -> Unit,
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
            .height(38.dp)
            .background(Color(0xFF141822))
            .border(width = 0.6.dp, color = Color(0xFF283044))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Active Interaction Mode trigger button (opens 5-mode popup menu!)
        Box {
            Column(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .widthIn(min = 54.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(5.dp))
                    .background(
                        if (state.timelineTool == TimelineTool.MOVE_CLIPS) AccentAmber.copy(alpha = 0.24f)
                        else Color(0xFF202636)
                    )
                    .border(
                        width = 1.dp,
                        color = if (state.timelineTool == TimelineTool.MOVE_CLIPS) AccentAmber else Color(0xFF3E4963),
                        shape = RoundedCornerShape(5.dp)
                    )
                    .clickable { showModeMenu = true }
                    .padding(horizontal = 6.dp, vertical = 1.dp)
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
                        iconSize = 15.dp
                    )
                    Text("▾", fontSize = 8.sp, color = AccentAmber)
                }
                Text(
                    text = state.timelineTool.shortLabel,
                    fontSize = 6.8.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (state.timelineTool == TimelineTool.MOVE_CLIPS) AccentGoldBright else TextSecondary,
                    maxLines = 1
                )
            }

            if (showModeMenu) {
                TimelineModePickerPopup(
                    selectedTool = state.timelineTool,
                    alignment = Alignment.TopStart,
                    offset = IntOffset(0, 108),
                    onSelect = { tool ->
                        showModeMenu = false
                        onSetTool(tool)
                    },
                    onDismiss = { showModeMenu = false }
                )
            }
        }
        ActionToolItem("SPLIT", Icons.Filled.ContentCut, false, state.selectedClipId != null, "btn_split", onSplit)
        ActionToolItem("UNDO", Icons.AutoMirrored.Filled.Undo, false, state.canUndo, "btn_undo", onUndo)
        ActionToolItem("REDO", Icons.AutoMirrored.Filled.Redo, false, state.canRedo, "btn_redo", onRedo)

        Box(Modifier.width(1.dp).height(22.dp).background(Color(0xFF2B3448)))

        ActionToolItem("IMPORT", Icons.Filled.FolderOpen, false, true, "btn_import", onImport)
        ActionToolItem("ADD", Icons.Filled.Add, false, true, "btn_add_track", onAddTrack)
        ActionToolItem("DUP", Icons.Filled.ContentCopy, false, state.selectedClipId != null, "act_dup", onDuplicateClip)
        ActionToolItem("DEL", Icons.Filled.DeleteOutline, false, state.selectedClipId != null, "btn_remove", onDeleteClip, accentOverride = AccentRed)
        ActionToolItem("NEW", Icons.Filled.NoteAdd, false, true, "btn_new_project", onNewProject)

        Box(Modifier.width(1.dp).height(22.dp).background(Color(0xFF2B3448)))

        ActionToolItem(
            label = if (state.audioSettings.metronomeInRecord) "REC CLK" else "MUTE CLK",
            icon = if (state.audioSettings.metronomeInRecord) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
            active = state.audioSettings.metronomeInRecord,
            enabled = true,
            tag = "btn_rec_clk",
            onClick = onToggleRecClick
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
            .minimumInteractiveComponentSize()
            .widthIn(min = 46.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) accentOverride.copy(alpha = 0.2f) else Color.Transparent)
            .border(
                width = if (active) 0.8.dp else 0.dp,
                color = if (active) accentOverride.copy(alpha = 0.7f) else Color.Transparent,
                shape = RoundedCornerShape(4.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 1.dp)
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
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            fontSize = 7.sp,
            fontWeight = FontWeight.Bold,
            color = when {
                !enabled -> TextMuted.copy(alpha = 0.35f)
                active -> accentOverride
                else -> TextMuted
            },
            maxLines = 1
        )
    }
}

@Composable
private fun TopTabChip(
    label: String,
    icon: ImageVector,
    active: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .fillMaxHeight()
            .clip(RoundedCornerShape(5.dp))
            .background(
                if (active) GoldActiveBrush
                else Brush.verticalGradient(listOf(Color(0xFF202636), Color(0xFF161B26)))
            )
            .border(
                width = 0.9.dp,
                color = if (active) Color(0xFFFFE5B4) else Color(0xFF2F394F),
                shape = RoundedCornerShape(5.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) Color(0xFF10131C) else AccentAmber,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) Color(0xFF10131C) else TextPrimary,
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
            .minimumInteractiveComponentSize()
            .size(34.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(if (active) AccentAmber else Color(0xFF1C2230))
            .border(1.dp, if (active) Color(0xFFFFE5B4) else Color(0xFF2F394F), RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = if (active) Color(0xFF10131C) else AccentAmber,
            modifier = Modifier.size(17.dp)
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
            .minimumInteractiveComponentSize()
            .size(34.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(
                if (active) Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.78f)))
                else Brush.verticalGradient(listOf(Color(0xFF232A3A), Color(0xFF161B26)))
            )
            .border(
                width = 1.dp,
                color = if (active) Color(0xFFFFE5B4) else Color(0xFF333E54),
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * Slim bottom overview seek bar (28dp) giving Arrange view extra vertical room while
 * hosting the quick-access Interaction Mode button (`↔●↔`) matching the user's screenshot!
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
            .height(30.dp)
            .background(Color(0xFF0E121A))
            .border(width = 0.6.dp, color = Color(0xFF283044))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "TIMELINE",
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            color = TextMuted,
            letterSpacing = 0.8.sp
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF141925))
                .border(0.75.dp, Color(0xFF2B3448), RoundedCornerShape(4.dp))
                .pointerInput(maxEnd) {
                    detectTapGestures { pos ->
                        val frac = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onSeek(frac * maxEnd)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 5.dp, vertical = 3.dp)) {
                val trackCount = state.tracks.size.coerceAtLeast(1)
                val rowH = (size.height / trackCount).coerceAtLeast(2f)
                drawLine(Color(0xFF2C364C), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 1.5.dp.toPx(), cap = StrokeCap.Round)
                state.tracks.forEachIndexed { idx, tr ->
                    val y = idx * rowH
                    tr.clips.forEach { clip ->
                        val x = ((clip.startSec / maxEnd) * size.width).toFloat()
                        val w = (((clip.durationSec / maxEnd) * size.width).toFloat()).coerceAtLeast(4f)
                        drawRect(
                            color = AccentAmber.copy(alpha = 0.68f),
                            topLeft = Offset(x, y + 0.5f),
                            size = Size(w, (rowH - 1f).coerceAtLeast(2f))
                        )
                    }
                }
                val px = ((state.playheadSec / maxEnd) * size.width).toFloat().coerceIn(0f, size.width)
                drawLine(Color(0xFF5F9BE6), Offset(px, 0f), Offset(px, size.height), strokeWidth = 2.dp.toPx())
            }
        }

        // Bottom-right quick Mode Picker Button (matches the blue arrow in user's screenshot!)
        if (state.activeTab == StudioTab.ARRANGE) {
            Box {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(24.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (state.timelineTool == TimelineTool.MOVE_CLIPS) AccentAmber.copy(alpha = 0.25f)
                            else Color(0xFF1D2332)
                        )
                        .border(
                            0.9.dp,
                            if (state.timelineTool == TimelineTool.MOVE_CLIPS) AccentAmber else Color(0xFF39445C),
                            RoundedCornerShape(4.dp)
                        )
                        .clickable { showBottomModeMenu = true }
                        .padding(horizontal = 7.dp)
                        .testTag("bottom_mode_picker_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TimelineModeIcon(
                        tool = state.timelineTool,
                        tint = if (state.timelineTool == TimelineTool.MOVE_CLIPS) AccentGoldBright else Color.White,
                        iconSize = 15.dp
                    )
                    Text(
                        text = state.timelineTool.shortLabel,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (state.timelineTool == TimelineTool.MOVE_CLIPS) AccentGoldBright else TextSecondary
                    )
                }

                if (showBottomModeMenu) {
                    TimelineModePickerPopup(
                        selectedTool = state.timelineTool,
                        alignment = Alignment.BottomEnd,
                        offset = IntOffset(-24, -108),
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
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            color = AccentAmber
        )
    }
}

/**
 * Floating 5-option Timeline Interaction Mode Picker matching the user's screenshot:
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
                .background(Color(0xF5212630))
                .border(1.2.dp, Color(0xFF3E485E), RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 10.dp)
                .testTag("timeline_mode_popup"),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Top
        ) {
            TimelineTool.entries.forEach { tool ->
                val isSelected = tool == selectedTool
                Column(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .width(86.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) AccentAmber.copy(alpha = 0.20f) else Color.Transparent)
                        .border(
                            width = if (isSelected) 1.dp else 0.dp,
                            color = if (isSelected) AccentAmber else Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { onSelect(tool) }
                        .padding(horizontal = 4.dp, vertical = 8.dp)
                        .testTag("mode_opt_${tool.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TimelineModeIcon(
                        tool = tool,
                        tint = if (isSelected) AccentGoldBright else Color.White,
                        iconSize = 28.dp
                    )
                    Text(
                        text = tool.label,
                        fontSize = 10.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) AccentGoldBright else Color.White,
                        textAlign = TextAlign.Center,
                        lineHeight = 13.sp,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

/**
 * Crisp custom icons matching the user's screenshot:
 * - Pan mode: horizontal double arrows with center dot (`↔●↔`)
 * - Selection mode: diagonal pencil
 * - Move clips mode: 4-way directional arrows
 * - Draw envelopes mode: pencil drawing a V-envelope path
 * - Flextime: clock dial over horizontal stretch arrow
 */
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
            val stroke = (h * 0.11f).coerceAtLeast(1.6f)
            // Center dot
            drawCircle(tint, radius = h * 0.17f, center = Offset(w / 2f, cy))
            // Left arrow
            drawLine(tint, Offset(w * 0.08f, cy), Offset(w * 0.27f, cy), stroke, cap = StrokeCap.Round)
            val lHead = Path().apply {
                moveTo(w * 0.21f, cy - h * 0.16f)
                lineTo(w * 0.05f, cy)
                lineTo(w * 0.21f, cy + h * 0.16f)
                close()
            }
            drawPath(lHead, tint)
            // Right arrow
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
            val stroke = (h * 0.09f).coerceAtLeast(1.5f)
            // Diagonal pencil in upper center-right
            drawLine(tint, Offset(w * 0.48f, h * 0.56f), Offset(w * 0.76f, h * 0.16f), stroke * 1.5f, cap = StrokeCap.Round)
            val tip = Path().apply {
                moveTo(w * 0.41f, h * 0.65f)
                lineTo(w * 0.45f, h * 0.51f)
                lineTo(w * 0.53f, h * 0.57f)
                close()
            }
            drawPath(tip, tint)
            // Envelope V-line trough underneath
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
            val stroke = (h * 0.085f).coerceAtLeast(1.4f)
            // Clock circle on top
            val cx = w * 0.5f
            val cy = h * 0.34f
            val cr = h * 0.25f
            drawCircle(tint, radius = cr, center = Offset(cx, cy), style = Stroke(width = stroke))
            drawLine(tint, Offset(cx, cy), Offset(cx, cy - cr * 0.55f), stroke, cap = StrokeCap.Round)
            drawLine(tint, Offset(cx, cy), Offset(cx + cr * 0.45f, cy + cr * 0.2f), stroke, cap = StrokeCap.Round)
            // Horizontal double arrow below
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
