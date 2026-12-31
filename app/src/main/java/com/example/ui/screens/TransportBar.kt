package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.shadow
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.R
import com.example.audio.*
import com.example.ui.components.GoldBorderBrush
import com.example.ui.theme.*
import kotlin.math.floor
import kotlin.math.max

private val GoldActiveBrush = Brush.verticalGradient(
    listOf(Color(0xFFFFA547), Color(0xFFDB6F14))
)

private val TopGoldGlyph = Color(0xFFDAE2EA)
private val TopGoldMuted = Color(0xFF83909C)
private val BarDividerGold = Brush.horizontalGradient(
    listOf(Color(0xFF202429), Color(0xFF56616D), Color(0xFF66727F), Color(0xFF56616D), Color(0xFF202429))
)

/**
 * Best Classic Music Pro — Top Transport Bar (40dp) & Edit Tool Strip (26dp)
 * Matched to the user's reference layout on Sony Xperia 5 Mark III (21:9 landscape).
 * Row 1: Gold Crown + Brand + Project dropdown | Transport (|< ■ ► ●) | BPM | LOOP | Time | Metronome | Save | Import Beat | Master | Settings
 * Row 2: Undo | Redo | Select | Erase | Plot | Glue | Split | Copy | Paste | optional Auto Stretch | Snap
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
    onSaveProject: () -> Unit = {},
    onNewProject: () -> Unit = {},
    onExport: () -> Unit = {},
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onSetTool: (TimelineTool) -> Unit = {},
    onSplit: () -> Unit = {},
    onGlue: () -> Unit = {},
    onCopy: () -> Unit = {},
    onPaste: () -> Unit = {},
    onDuplicateClip: () -> Unit = {},
    onDeleteClip: () -> Unit = {},
    onAutoStretch: () -> Unit = {},
    onAddTrack: () -> Unit = {},
    onImport: () -> Unit = {},
    onToggleSnap: () -> Unit = {},
    onToggleRecClick: () -> Unit = {},
    onCycleCountIn: () -> Unit = {},
    onTogglePunchIn: () -> Unit = {},
    onRunAutoMix: () -> Unit = {},
    onRunAutoMaster: (MasterProfile) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val totalSec = state.playheadSec.coerceAtLeast(0.0)
    val mins = (totalSec / 60.0).toInt()
    val secs = (totalSec % 60.0).toInt()
    val totalBeats = totalSec * (state.bpm / 60.0)
    val bar = (totalBeats / 4.0).toInt() + 1
    val beat = (totalBeats % 4.0).toInt() + 1
    val sixteenth = ((totalBeats - floor(totalBeats)) * 4.0).toInt() + 1
    var projectMenuOpen by remember { mutableStateOf(false) }
    val selectedTrackClipCount = state.tracks.find { it.id == state.selectedTrackId }?.clips?.size ?: 0
    val clkAudible = state.metronomeEnabled || (state.isRecording && state.audioSettings.metronomeInRecord)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ConsoleBase)
    ) {
        // ── ROW 1: Main Transport & Studio Header (40dp) ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1E2228), ConsoleBase)
                    )
                )
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Brand: Gold Crown + Best Classic (white) + Music Pro (orange)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(onClick = onOpenHub)
                    .padding(horizontal = 2.dp, vertical = 2.dp)
                    .testTag("btn_hub"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                CrownGlyph(
                    color = AccentSolo,
                    modifier = Modifier.size(18.dp)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Best Classic ",
                        fontFamily = SpaceGroteskFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = TextPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = "Music Pro",
                        fontFamily = SpaceGroteskFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = AccentAmber,
                        maxLines = 1
                    )
                }
            }

            // Vertical hairline separator
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(18.dp)
                    .background(BevelBorder)
            )

            // Project Selector Dropdown
            Box {
                Row(
                    modifier = Modifier
                        .height(26.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { projectMenuOpen = true }
                        .padding(horizontal = 4.dp)
                        .testTag("btn_project_menu"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Project: ",
                        fontSize = 8.5.sp,
                        color = TextMuted,
                        maxLines = 1
                    )
                    Text(
                        text = state.currentProjectName.take(14),
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Project Menu",
                        tint = TextMuted,
                        modifier = Modifier.size(13.dp)
                    )
                }
                DropdownMenu(
                    expanded = projectMenuOpen,
                    onDismissRequest = { projectMenuOpen = false },
                    modifier = Modifier
                        .background(StripSurface)
                        .border(0.9.dp, BevelBorder)
                ) {
                    FlMenuItem("Project Hub…") { projectMenuOpen = false; onOpenHub() }
                    FlMenuItem("New Empty Project") { projectMenuOpen = false; onNewProject() }
                    FlMenuItem("Add Audio Track") { projectMenuOpen = false; onAddTrack() }
                    FlMenuItem("Import Audio…") { projectMenuOpen = false; onImport() }
                    FlMenuItem("Save Now") { projectMenuOpen = false; onSaveProject() }
                    FlMenuItem("Duplicate Selected Clip", enabled = state.selectedClipId != null) {
                        projectMenuOpen = false; onDuplicateClip()
                    }
                    FlMenuItem(if (state.audioSettings.metronomeInRecord) "✓ Record Click ON" else "Record Click OFF") {
                        projectMenuOpen = false; onToggleRecClick()
                    }
                    FlMenuItem("Auto-Mix Console") { projectMenuOpen = false; onRunAutoMix() }
                    FlMenuItem("Auto-Master (Universal)") { projectMenuOpen = false; onRunAutoMaster(MasterProfile.UNIVERSAL) }
                    FlMenuItem("Auto-Master (Fire)") { projectMenuOpen = false; onRunAutoMaster(MasterProfile.FIRE) }
                    FlMenuItem("Export Master…") { projectMenuOpen = false; onExport() }
                    FlMenuItem("Audio Settings…") { projectMenuOpen = false; onOpenSettings() }
                }
            }

            Spacer(Modifier.width(4.dp))

            // Transport Cluster: |<  ■  (big orange ►)  ●
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(onClick = onRtz)
                        .testTag("rtz_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.SkipPrevious,
                        contentDescription = "Return to Start",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                val haptic = LocalHapticFeedback.current
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onStop()
                        }
                        .testTag("stop_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(TextPrimary, RoundedCornerShape(1.5.dp))
                    )
                }

                // Signature glowing orange circular Play/Pause button (safe outer glow ring, no HWUI colored shadow)
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(AccentAmber.copy(alpha = if (state.isPlaying) 0.28f else 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(31.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(Color(0xFFFFA547), AccentAmber, Color(0xFFD9580C))
                                )
                            )
                            .border(1.dp, Color(0xFFFFBE7A), CircleShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTogglePlay()
                            }
                            .testTag("play_pause_button"),
                        contentAlignment = Alignment.Center
                    ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (state.isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                    }
                }

                // Crimson Record Circle Button
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (state.isRecording) Color(0xFF4D1A1B) else Color(0xFF282D34))
                        .border(1.2.dp, if (state.isRecording) Color(0xFFFF6B67) else BevelBorder, CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleRecord()
                        }
                        .testTag("record_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(if (state.isRecording) Color(0xFFFF6B67) else AccentRed)
                    )
                }
            }

            Spacer(Modifier.width(4.dp))

            // Recessed BPM Control Well
            Row(
                modifier = Modifier
                    .height(29.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(LcdScreenBg)
                    .border(0.9.dp, BevelBorder, RoundedCornerShape(6.dp))
                    .padding(horizontal = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "BPM",
                        fontSize = 6.sp,
                        lineHeight = 6.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextMuted
                    )
                    Text(
                        text = "${state.bpm}",
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 11.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1
                    )
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 14.dp, height = 12.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .clickable { onBpmDelta(1) }
                            .testTag("bpm_plus_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.KeyboardArrowUp,
                            contentDescription = "Increase BPM",
                            tint = TextSecondary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(width = 14.dp, height = 12.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .clickable { onBpmDelta(-1) }
                            .testTag("bpm_minus_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Decrease BPM",
                            tint = TextSecondary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            // Signature Vivid Orange LOOP ON/OFF Capsule Pill
            Row(
                modifier = Modifier
                    .height(23.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (state.loopEnabled) AccentAmber.copy(alpha = 0.22f) else ModuleSurface)
                    .border(1.dp, if (state.loopEnabled) AccentAmber else BevelBorder, RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleLoop)
                    .padding(horizontal = 4.dp)
                    .testTag("btn_loop"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "LOOP",
                    fontSize = 6.8.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (state.loopEnabled) TextPrimary else TextMuted,
                    modifier = Modifier.padding(start = 3.dp)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (state.loopEnabled) AccentAmber else BevelBorder)
                        .padding(horizontal = 5.dp, vertical = 1.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (state.loopEnabled) "ON" else "OFF",
                        fontSize = 6.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (state.loopEnabled) Color.White else TextSecondary
                    )
                }
            }

            // Recessed Time / Bar:Beat Well
            Column(
                modifier = Modifier
                    .height(29.dp)
                    .widthIn(min = 54.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(LcdScreenBg)
                    .border(0.9.dp, BevelBorder, RoundedCornerShape(6.dp))
                    .padding(horizontal = 7.dp)
                    .testTag("lcd_timecode"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Time",
                    fontSize = 5.8.sp,
                    lineHeight = 6.sp,
                    color = TextMuted,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (state.countInBeatsRemaining > 0) "CNT ${state.countInBeatsRemaining}"
                    else "%02d:%02d".format(mins, secs),
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 9.5.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        state.countInBeatsRemaining > 0 -> AccentSolo
                        state.isRecording -> AccentRed
                        state.isPlaying -> LcdText
                        else -> TextPrimary
                    },
                    maxLines = 1
                )
                Text(
                    text = "%02d:%02d:%02d".format(bar, beat, sixteenth),
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 6.sp,
                    lineHeight = 6.5.sp,
                    color = TextMuted,
                    maxLines = 1
                )
            }

            // 1-tap Count-In toggle pill (OFF / 1B / 2B)
            val cntBars = state.audioSettings.countInBars
            val cntActive = cntBars != CountInBars.OFF
            Box(
                modifier = Modifier
                    .height(28.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (cntActive) AccentAmber.copy(alpha = 0.22f) else Color.Transparent)
                    .border(0.8.dp, if (cntActive) AccentAmber else BevelBorder, RoundedCornerShape(5.dp))
                    .clickable(onClick = onCycleCountIn)
                    .padding(horizontal = 6.dp)
                    .testTag("transport_countin_btn"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(
                        text = "CNT",
                        fontSize = 5.4.sp,
                        lineHeight = 6.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (cntActive) AccentGoldBright else TextMuted
                    )
                    Text(
                        text = when (cntBars) {
                            CountInBars.OFF -> "OFF"
                            CountInBars.ONE -> "1B"
                            CountInBars.TWO -> "2B"
                        },
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 7.8.sp,
                        lineHeight = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (cntActive) AccentAmber else TextSecondary
                    )
                }
            }

            // 1-tap Punch-In Recording toggle pill (records inside Loop region)
            val pchOn = state.punchInEnabled
            Box(
                modifier = Modifier
                    .height(28.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (pchOn) AccentRed.copy(alpha = 0.25f) else Color.Transparent)
                    .border(0.8.dp, if (pchOn) AccentRed else BevelBorder, RoundedCornerShape(5.dp))
                    .clickable(onClick = onTogglePunchIn)
                    .padding(horizontal = 6.dp)
                    .testTag("transport_punchin_btn"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(
                        text = "PCH",
                        fontSize = 5.4.sp,
                        lineHeight = 6.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (pchOn) Color(0xFFFFB4B4) else TextMuted
                    )
                    Text(
                        text = if (pchOn) "IN" else "OFF",
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 7.5.sp,
                        lineHeight = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (pchOn) AccentRed else TextSecondary
                    )
                }
            }

            // Live Mic Input Meter & Clip Guard (visible while recording, armed, or monitoring)
            if (state.isRecording || state.tracks.any { it.armed || it.monitor }) {
                val micLvl = state.meters.inputPeak.coerceIn(0f, 1.1f)
                val isClipping = micLvl > 0.88f
                Column(
                    modifier = Modifier
                        .height(28.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xFF13171D))
                        .border(0.8.dp, if (isClipping) AccentRed else BevelBorder, RoundedCornerShape(5.dp))
                        .padding(horizontal = 5.dp, vertical = 3.dp)
                        .testTag("transport_mic_meter"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (isClipping) "CLIP!" else "MIC",
                        fontSize = 5.2.sp,
                        lineHeight = 5.8.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isClipping) AccentRed else TextMuted
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(1.5.dp), verticalAlignment = Alignment.CenterVertically) {
                        repeat(8) { idx ->
                            val thr = (idx + 1) / 8f
                            val lit = micLvl >= thr * 0.88f
                            val col = when {
                                idx >= 7 -> AccentRed
                                idx >= 5 -> AccentAmber
                                else -> AccentGreen
                            }
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(if (lit) col else Color(0xFF28303A))
                            )
                        }
                    }
                }
            }

            // Metronome Icon Toggle
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (clkAudible) AccentAmber.copy(alpha = 0.2f) else Color.Transparent)
                    .border(0.8.dp, if (clkAudible) AccentAmber else BevelBorder, RoundedCornerShape(5.dp))
                    .clickable(onClick = onToggleMetronome)
                    .testTag("btn_clk"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.ChangeHistory,
                    contentDescription = "Metronome",
                    tint = if (clkAudible) AccentAmber else TextSecondary,
                    modifier = Modifier.size(15.dp)
                )
            }

            // Save Pill Button
            Row(
                modifier = Modifier
                    .height(26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(ModuleSurface)
                    .border(0.9.dp, BevelBorder, RoundedCornerShape(6.dp))
                    .clickable(onClick = onSaveProject)
                    .padding(horizontal = 9.dp)
                    .testTag("btn_save"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Save,
                    contentDescription = "Save Project",
                    tint = TextPrimary,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "Save",
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1
                )
            }

            // Vivid Orange Import Beat Button
            Row(
                modifier = Modifier
                    .height(26.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(AccentGoldBright, AccentAmber, Color(0xFFE0620E))
                        )
                    )
                    .clickable(onClick = onImport)
                    .padding(horizontal = 10.dp)
                    .testTag("btn_import_beat"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.FileDownload,
                    contentDescription = "Import Beat",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "Import Beat",
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1
                )
            }

            // Vivid Orange Master Button
            Row(
                modifier = Modifier
                    .height(26.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(AccentGoldBright, AccentAmber, Color(0xFFE0620E))
                        )
                    )
                    .border(
                        width = if (state.activeTab == StudioTab.MASTER) 1.2.dp else 0.dp,
                        color = if (state.activeTab == StudioTab.MASTER) Color.White else Color.Transparent,
                        shape = RoundedCornerShape(13.dp)
                    )
                    .clickable { onSelectTab(StudioTab.MASTER) }
                    .padding(horizontal = 10.dp)
                    .testTag("btn_master_top"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = "Master Bus",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "Master",
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1
                )
            }

            // Settings Gear Button
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (state.settingsOpen) AccentAmber.copy(alpha = 0.2f) else ModuleSurface)
                    .border(0.9.dp, if (state.settingsOpen) AccentAmber else BevelBorder, RoundedCornerShape(6.dp))
                    .clickable(onClick = onOpenSettings)
                    .testTag("btn_setup"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Settings",
                    tint = if (state.settingsOpen) AccentAmber else TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        // Hairline bevel between main transport and editing tools strip
        Box(Modifier.fillMaxWidth().height(0.8.dp).background(BevelDark))

        // ── ROW 2: Editing Tools Strip (26dp) ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .background(Color(0xFF1F242B))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            StudioToolChip(
                label = "Undo",
                icon = Icons.AutoMirrored.Filled.Undo,
                active = false,
                enabled = state.canUndo,
                tag = "tool_undo",
                onClick = onUndo
            )
            StudioToolChip(
                label = "Redo",
                icon = Icons.AutoMirrored.Filled.Redo,
                active = false,
                enabled = state.canRedo,
                tag = "tool_redo",
                onClick = onRedo
            )

            Box(Modifier.width(1.dp).height(14.dp).background(BevelBorder))

            StudioToolChip(
                label = "Select",
                icon = Icons.Filled.SelectAll,
                active = state.timelineTool == TimelineTool.SELECT,
                enabled = true,
                tag = "tool_select",
                onClick = { onSetTool(TimelineTool.SELECT) }
            )
            StudioToolChip(
                label = "Erase",
                icon = Icons.Filled.Backspace,
                active = false,
                enabled = state.selectedClipId != null,
                tag = "tool_erase",
                onClick = onDeleteClip
            )
            StudioToolChip(
                label = "Plot",
                icon = Icons.Filled.Timeline,
                active = state.timelineTool == TimelineTool.DRAW_ENVELOPES,
                enabled = true,
                tag = "tool_plot",
                onClick = {
                    val next = if (state.timelineTool == TimelineTool.DRAW_ENVELOPES) {
                        TimelineTool.PAN
                    } else {
                        TimelineTool.DRAW_ENVELOPES
                    }
                    onSetTool(next)
                }
            )
            StudioToolChip(
                label = "Glue",
                icon = Icons.Filled.MergeType,
                active = false,
                enabled = selectedTrackClipCount >= 2,
                tag = "tool_glue",
                onClick = onGlue
            )
            StudioToolChip(
                label = "Split",
                icon = Icons.Filled.ContentCut,
                active = false,
                enabled = state.selectedClipId != null,
                tag = "tool_split",
                onClick = onSplit
            )
            StudioToolChip(
                label = "Copy",
                icon = Icons.Filled.ContentCopy,
                active = false,
                enabled = state.selectedClipId != null,
                tag = "tool_copy",
                onClick = onCopy
            )
            StudioToolChip(
                label = "Paste",
                icon = Icons.Filled.ContentPaste,
                active = false,
                enabled = state.canPaste,
                tag = "tool_paste",
                onClick = onPaste
            )

            Box(Modifier.width(1.dp).height(14.dp).background(BevelBorder))

            // Optional Auto Stretch (not required for normal playback)
            StudioToolChip(
                label = "Auto Stretch",
                icon = Icons.Filled.OpenInFull,
                active = state.showTimeStretchPanel,
                enabled = true,
                tag = "tool_auto_stretch",
                onClick = onAutoStretch
            )
            StudioToolChip(
                label = "Snap",
                icon = Icons.Filled.GridOn,
                active = state.audioSettings.snapToGrid,
                enabled = true,
                tag = "toolbar_snap_btn",
                onClick = onToggleSnap
            )
        }

        // Bottom recessed shadow seam
        Box(Modifier.fillMaxWidth().height(1.dp).background(BevelDark))
    }
}

@Composable
private fun StudioToolChip(
    label: String,
    icon: ImageVector,
    active: Boolean,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val bg = when {
        active -> AccentAmber.copy(alpha = 0.22f)
        enabled -> StripSurface
        else -> Color(0xFF1A1E24)
    }
    val border = when {
        active -> AccentAmber
        enabled -> BevelBorder
        else -> Color(0xFF282E36)
    }
    val contentTint = when {
        active -> AccentGoldBright
        enabled -> TextPrimary
        else -> TextMuted.copy(alpha = 0.45f)
    }
    Row(
        modifier = Modifier
            .height(20.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .border(0.8.dp, border, RoundedCornerShape(4.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentTint,
            modifier = Modifier.size(11.dp)
        )
        Text(
            text = label,
            fontSize = 7.5.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = contentTint,
            maxLines = 1
        )
    }
}

/**
 * Best Classic Music Pro — Bottom Navigation Bar (28dp)
 * Left: v3.5 | Center: Timeline • Mixer • Tune • Effects • Export • Master | Right: live sample rate
 */
@Composable
fun StudioBottomNavBar(
    state: StudioUiState,
    onSelectTab: (StudioTab) -> Unit,
    onOpenExport: () -> Unit,
    onOpenMixDoctor: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val sampleRateKhz = state.audioSettings.sampleRate / 1000
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ConsoleBase)
    ) {
        Box(Modifier.fillMaxWidth().height(0.8.dp).background(BevelBorder))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Version label
            Text(
                text = "v3.5",
                fontFamily = JetBrainsMonoFont,
                fontSize = 7.5.sp,
                color = TextMuted,
                maxLines = 1
            )

            // Center: Primary navigation tabs matching reference photo
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                BottomNavItem(
                    label = "Timeline",
                    icon = Icons.Filled.GraphicEq,
                    active = state.activeTab == StudioTab.ARRANGE,
                    tag = "bottom_tab_arrange",
                    onClick = { onSelectTab(StudioTab.ARRANGE) }
                )
                Box(Modifier.width(1.dp).height(12.dp).background(BevelBorder))
                BottomNavItem(
                    label = "Mixer",
                    icon = Icons.Filled.Equalizer,
                    active = state.activeTab == StudioTab.MIXER,
                    tag = "bottom_tab_mixer",
                    onClick = { onSelectTab(StudioTab.MIXER) }
                )
                Box(Modifier.width(1.dp).height(12.dp).background(BevelBorder))
                BottomNavItem(
                    label = "Tune",
                    icon = Icons.Filled.MusicNote,
                    active = state.activeTab == StudioTab.TUNE_PRO,
                    tag = "bottom_tab_tune",
                    onClick = { onSelectTab(StudioTab.TUNE_PRO) }
                )
                Box(Modifier.width(1.dp).height(12.dp).background(BevelBorder))
                BottomNavItem(
                    label = "Effects",
                    icon = Icons.Filled.AutoFixHigh,
                    active = state.activeTab == StudioTab.FX,
                    tag = "bottom_tab_fx",
                    onClick = { onSelectTab(StudioTab.FX) }
                )
                Box(Modifier.width(1.dp).height(12.dp).background(BevelBorder))
                BottomNavItem(
                    label = "Doctor",
                    icon = Icons.Filled.Troubleshoot,
                    active = state.showMixDoctor,
                    tag = "bottom_tab_doctor",
                    onClick = onOpenMixDoctor
                )
                Box(Modifier.width(1.dp).height(12.dp).background(BevelBorder))
                BottomNavItem(
                    label = "Export",
                    icon = Icons.Filled.FileUpload,
                    active = state.showExportDialog,
                    tag = "bottom_export",
                    onClick = onOpenExport
                )
                Box(Modifier.width(1.dp).height(12.dp).background(BevelBorder))
                BottomNavItem(
                    label = "Master",
                    icon = Icons.Filled.Tune,
                    active = state.activeTab == StudioTab.MASTER,
                    tag = "bottom_tab_master",
                    onClick = { onSelectTab(StudioTab.MASTER) }
                )
            }

            // Right: Orange live audio indicator + sample rate
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (state.isRecording) AccentRed else AccentAmber)
                )
                Text(
                    text = "$sampleRateKhz kHz • 24-bit • STEREO",
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 7.sp,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: ImageVector,
    active: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) AccentAmber else TextMuted,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                fontSize = 8.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) TextPrimary else TextSecondary,
                maxLines = 1
            )
        }
        if (active) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .width(42.dp)
                    .height(2.dp)
                    .background(AccentAmber, RoundedCornerShape(1.dp))
            )
        }
    }
}

@Composable
private fun FlMenuButton(
    label: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    onDismiss: () -> Unit,
    items: @Composable ColumnScope.() -> Unit
) {
    Box {
        Box(
            modifier = Modifier
                .height(16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (expanded) Color(0xFF515C68) else Color.Transparent)
                .clickable(onClick = onToggle)
                .padding(horizontal = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 6.8.sp,
                fontWeight = FontWeight.Bold,
                color = if (expanded) AccentAmber else Color(0xFFCFD8E0),
                maxLines = 1
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismiss,
            modifier = Modifier
                .background(Color(0xFF2B3239))
                .border(0.9.dp, Color(0xFF54606C)),
            content = items
        )
    }
}

@Composable
private fun FlMenuItem(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (enabled) Color(0xFFEDF1F5) else Color(0xFF6B7783)
            )
        },
        enabled = enabled,
        onClick = onClick,
        modifier = Modifier.height(32.dp)
    )
}

@Composable
private fun FlToolbarSquareToggle(
    active: Boolean,
    activeColor: Color,
    tag: String,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .size(25.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(if (active) activeColor.copy(alpha = 0.22f) else Color(0xFF30373E))
            .border(0.8.dp, if (active) activeColor else Color(0xFF4B5560), RoundedCornerShape(2.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * FL Studio Desktop Playlist Action Toolbar:
 * SEL | SPLIT | IMPORT | ERASE | DRAW | CLK | ADD | NEW | 1/16 | STRETCH | UNDO | REDO | DUP | SNAP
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

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF333940), Color(0xFF2B3036))
                )
            )
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(0.9.dp)
                .background(BarDividerGold)
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // SEL / Mode Picker Dropdown
            Box(modifier = Modifier.fillMaxHeight()) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(min = 42.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (state.timelineTool != TimelineTool.PAN) TopGoldGlyph.copy(alpha = 0.16f)
                            else Color.Transparent
                        )
                        .border(
                            width = if (state.timelineTool != TimelineTool.PAN) 0.9.dp else 0.dp,
                            color = if (state.timelineTool != TimelineTool.PAN) TopGoldGlyph.copy(alpha = 0.85f) else Color.Transparent,
                            shape = RoundedCornerShape(4.dp)
                        )
                        .clickable { showModeMenu = true }
                        .padding(horizontal = 4.dp)
                        .testTag("timeline_mode_picker_btn"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    TimelineModeIcon(
                        tool = state.timelineTool,
                        tint = TopGoldGlyph,
                        iconSize = 15.dp
                    )
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = if (state.timelineTool == TimelineTool.SELECT) "SEL" else state.timelineTool.shortLabel,
                        fontSize = 6.5.sp,
                        lineHeight = 7.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TopGoldGlyph,
                        maxLines = 1
                    )
                }

                if (showModeMenu) {
                    TimelineModePickerPopup(
                        selectedTool = state.timelineTool,
                        alignment = Alignment.TopStart,
                        offset = IntOffset(0, 102),
                        onSelect = { tool ->
                            showModeMenu = false
                            onSetTool(tool)
                        },
                        onDismiss = { showModeMenu = false }
                    )
                }
            }

            ActionToolItem("SPLIT", Icons.Filled.ContentCut, false, state.selectedClipId != null, "btn_split", onSplit)
            ActionToolItem("IMPORT", Icons.Filled.FolderOpen, false, true, "btn_import", onImport)
            ActionToolItem("ERASE", Icons.Filled.DeleteOutline, false, state.selectedClipId != null, "btn_remove", onDeleteClip, accentOverride = AccentRed)
            ActionToolItem(
                label = "DRAW",
                icon = Icons.Filled.Edit,
                active = state.timelineTool == TimelineTool.DRAW_ENVELOPES,
                enabled = true,
                tag = "btn_draw",
                onClick = {
                    val next = if (state.timelineTool == TimelineTool.DRAW_ENVELOPES) TimelineTool.PAN else TimelineTool.DRAW_ENVELOPES
                    onSetTool(next)
                }
            )
            ActionToolItem(
                label = if (state.audioSettings.metronomeInRecord) "CLK ON" else "MUTE",
                icon = if (state.audioSettings.metronomeInRecord) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                active = state.audioSettings.metronomeInRecord,
                enabled = true,
                tag = "btn_rec_clk",
                onClick = onToggleRecClick,
                accentOverride = if (state.audioSettings.metronomeInRecord) TopGoldGlyph else AccentRed
            )
            ActionToolItem("ADD", Icons.Filled.Add, false, true, "btn_add_track", onAddTrack)
            ActionToolItem("NEW", Icons.Filled.NoteAdd, false, true, "btn_new_project", onNewProject)

            // Crisp gold vertical divider + quantization readout matching WA9666
            Box(Modifier.width(0.8.dp).height(20.dp).background(TopGoldGlyph.copy(alpha = 0.55f)))

            Text(
                text = if (state.audioSettings.snapToGrid) "1/16" else "OFF",
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = if (state.audioSettings.snapToGrid) Color(0xFFF6F2E4) else TopGoldMuted,
                modifier = Modifier
                    .clickable(onClick = onToggleSnap)
                    .padding(horizontal = 4.dp)
            )

            // Framed gold STRETCH button matching WA9666
            val stretchActive = state.timelineTool == TimelineTool.FLEXTIME || state.showTimeStretchPanel
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(min = 48.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (stretchActive) TopGoldGlyph.copy(alpha = 0.24f) else Color.Transparent)
                    .clickable(onClick = onToggleStretch)
                    .padding(horizontal = 4.dp)
                    .testTag("btn_stretch"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .height(15.dp)
                        .border(
                            width = 1.1.dp,
                            color = if (stretchActive) AccentGoldBright else TopGoldGlyph,
                            shape = RoundedCornerShape(2.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Code,
                        contentDescription = "Stretch",
                        tint = if (stretchActive) AccentGoldBright else TopGoldGlyph,
                        modifier = Modifier.size(11.dp)
                    )
                }
                Spacer(Modifier.height(1.dp))
                Text(
                    text = "STRETCH",
                    fontSize = 6.2.sp,
                    lineHeight = 7.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (stretchActive) AccentGoldBright else TopGoldGlyph,
                    maxLines = 1
                )
            }

            ActionToolItem("UNDO", Icons.AutoMirrored.Filled.Undo, false, state.canUndo, "btn_undo", onUndo, showBadge = state.canUndo)
            ActionToolItem("REDO", Icons.AutoMirrored.Filled.Redo, false, state.canRedo, "btn_redo", onRedo, showBadge = state.canRedo)
            ActionToolItem("DUP", Icons.Filled.ContentCopy, false, state.selectedClipId != null, "act_dup", onDuplicateClip)
            ActionToolItem(
                label = if (state.audioSettings.snapToGrid) "1/8" else "FREE",
                icon = Icons.Filled.GridOn,
                active = state.audioSettings.snapToGrid,
                enabled = true,
                tag = "btn_snap",
                onClick = onToggleSnap
            )
        }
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
    accentOverride: Color = TopGoldGlyph,
    showBadge: Boolean = false
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .widthIn(min = 34.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) accentOverride.copy(alpha = 0.18f) else Color.Transparent)
            .border(
                width = if (active) 0.8.dp else 0.dp,
                color = if (active) accentOverride.copy(alpha = 0.72f) else Color.Transparent,
                shape = RoundedCornerShape(4.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 3.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = when {
                    !enabled -> TopGoldGlyph.copy(alpha = 0.34f)
                    active -> accentOverride
                    else -> TopGoldGlyph
                },
                modifier = Modifier.size(16.dp)
            )
            if (showBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-2).dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1B212E))
                        .border(0.8.dp, AccentGoldBright, CircleShape)
                )
            }
        }
        Spacer(Modifier.height(1.dp))
        Text(
            text = label,
            fontSize = 6.2.sp,
            lineHeight = 7.sp,
            fontWeight = FontWeight.SemiBold,
            color = when {
                !enabled -> TopGoldGlyph.copy(alpha = 0.34f)
                active -> accentOverride
                else -> TopGoldGlyph.copy(alpha = 0.92f)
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
                if (active) Brush.verticalGradient(listOf(Color(0x55E8BD63), Color(0x339E6E21)))
                else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
            )
            .border(
                width = if (active) 0.9.dp else 0.dp,
                color = if (active) TopGoldGlyph else Color.Transparent,
                shape = RoundedCornerShape(5.dp)
            )
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = if (active) AccentGoldBright else TopGoldGlyph.copy(alpha = 0.88f),
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun TopGlyphTransportBtn(
    active: Boolean,
    tag: String,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(if (active) Color(0x284CF7A8) else Color.Transparent)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * Slim bottom overview seek bar (28dp) maximizing vertical workspace.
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

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp)
            .background(Color(0xFF2B3036))
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(0.8.dp)
                .background(Color(0xFF4F5964))
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF394048))
                        .border(0.8.dp, Color(0xFF535E6A), RoundedCornerShape(3.dp))
                        .clickable(onClick = onRtz)
                        .testTag("dock_rtz_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Skip", tint = TextPrimary, modifier = Modifier.size(13.dp))
                }
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (state.isPlaying) Color(0xFF2D4A27) else Color(0xFF394048))
                        .border(1.dp, if (state.isPlaying) AccentGreen else Color(0xFF535E6A), RoundedCornerShape(3.dp))
                        .clickable(onClick = onTogglePlay)
                        .testTag("dock_play_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = "Play",
                        tint = if (state.isPlaying) AccentGreen else TextPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF394048))
                        .border(0.8.dp, Color(0xFF535E6A), RoundedCornerShape(3.dp))
                        .clickable(onClick = onStop)
                        .testTag("dock_stop_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Stop, contentDescription = "Stop", tint = TextPrimary, modifier = Modifier.size(12.dp))
                }
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (state.isRecording) Color(0xFF5C2224) else Color(0xFF394048))
                        .border(0.9.dp, if (state.isRecording) AccentRed else Color(0xFF535E6A), RoundedCornerShape(3.dp))
                        .clickable(onClick = onToggleRecord)
                        .testTag("dock_record_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (state.isRecording) Color(0xFFFF666B) else AccentRed)
                    )
                }
            }

            Text(
                text = "SONG",
                fontSize = 7.sp,
                fontWeight = FontWeight.Bold,
                color = AccentAmber,
                letterSpacing = 0.6.sp
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF1A1E22))
                    .border(0.75.dp, Color(0xFF47515C), RoundedCornerShape(3.dp))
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
                    drawLine(Color(0xFF39424B), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 1.4.dp.toPx(), cap = StrokeCap.Round)
                    state.tracks.forEachIndexed { idx, tr ->
                        val y = idx * rowH
                        tr.clips.forEach { clip ->
                            val x = ((clip.startSec / maxEnd) * size.width).toFloat()
                            val w = (((clip.durationSec / maxEnd) * size.width).toFloat()).coerceAtLeast(4f)
                            drawRect(
                                color = AccentGreen.copy(alpha = 0.78f),
                                topLeft = Offset(x, y + 0.5f),
                                size = Size(w, (rowH - 1f).coerceAtLeast(2f))
                            )
                        }
                    }
                    val px = ((state.playheadSec / maxEnd) * size.width).toFloat().coerceIn(0f, size.width)
                    drawLine(AccentAmber.copy(alpha = 0.35f), Offset(px, 0f), Offset(px, size.height), strokeWidth = 5.dp.toPx())
                    drawLine(AccentAmber, Offset(px, 0f), Offset(px, size.height), strokeWidth = 1.6.dp.toPx())
                }
            }

            if (state.activeTab == StudioTab.ARRANGE) {
                Box {
                    Row(
                        modifier = Modifier
                            .height(21.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                if (state.timelineTool != TimelineTool.PAN) AccentAmber.copy(alpha = 0.22f)
                                else Color(0xFF394048)
                            )
                            .border(
                                0.85.dp,
                                if (state.timelineTool != TimelineTool.PAN) AccentAmber else Color(0xFF535E6A),
                                RoundedCornerShape(3.dp)
                            )
                            .clickable { showBottomModeMenu = true }
                            .padding(horizontal = 6.dp)
                            .testTag("bottom_mode_picker_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TimelineModeIcon(
                            tool = state.timelineTool,
                            tint = if (state.timelineTool != TimelineTool.PAN) AccentAmber else TextPrimary,
                            iconSize = 12.dp
                        )
                        Text(
                            text = state.timelineTool.shortLabel,
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (state.timelineTool != TimelineTool.PAN) AccentAmber else TextPrimary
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
                text = "${state.tracks.size} INS",
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Bold,
                color = TextSecondary
            )
        }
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
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xF52A3037))
                .border(
                    width = 1.dp,
                    color = Color(0xFF54606C),
                    shape = RoundedCornerShape(4.dp)
                )
                .padding(horizontal = 6.dp, vertical = 6.dp)
                .testTag("timeline_mode_popup"),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Top
        ) {
            TimelineTool.entries.forEach { tool ->
                val isSelected = tool == selectedTool
                Column(
                    modifier = Modifier
                        .width(78.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (isSelected) Color(0xFF47515C) else Color.Transparent)
                        .border(
                            width = if (isSelected) 1.dp else 0.dp,
                            color = if (isSelected) AccentAmber else Color.Transparent,
                            shape = RoundedCornerShape(3.dp)
                        )
                        .clickable { onSelect(tool) }
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                        .testTag("mode_opt_${tool.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TimelineModeIcon(
                        tool = tool,
                        tint = if (isSelected) AccentAmber else Color(0xFFD6DEE6),
                        iconSize = 24.dp
                    )
                    Text(
                        text = tool.label,
                        fontSize = 9.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) AccentAmber else TextPrimary,
                        textAlign = TextAlign.Center,
                        lineHeight = 11.sp,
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
        TimelineTool.SELECT -> Canvas(modifier = modifier.size(iconSize)) {
            val pad = size.minDimension * 0.14f
            drawRect(
                color = tint,
                topLeft = Offset(pad, pad),
                size = Size(size.width - pad * 2f, size.height - pad * 2f),
                style = Stroke(width = (size.minDimension * 0.09f).coerceAtLeast(1.3f))
            )
        }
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
