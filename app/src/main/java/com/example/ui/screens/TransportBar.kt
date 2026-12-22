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
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.theme.*
import kotlin.math.floor
import kotlin.math.max

private val GoldActiveBrush = Brush.verticalGradient(
    listOf(Color(0xFFF0D39B), Color(0xFFC89D58))
)

/**
 * Luxury Midnight-Navy & Brushed-Gold Top Studio Toolbar (42dp).
 * Active tabs glow in champagne gold matching the user's official console mockup.
 */
@Composable
fun StudioTopToolbar(
    state: StudioUiState,
    onSelectTab: (StudioTab) -> Unit,
    onCycleNext: () -> Unit,
    onSetTool: (TimelineTool) -> Unit,
    onSplit: () -> Unit,
    onDelete: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onImport: () -> Unit,
    onAddTrack: () -> Unit,
    onNewProject: () -> Unit,
    onOpenHub: () -> Unit,
    onToggleMetronome: () -> Unit,
    onToggleRecClick: () -> Unit,
    onToggleLoop: () -> Unit,
    onOpenSettings: () -> Unit,
    onBpmDelta: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF191F2D), Color(0xFF111520))))
            .border(width = 0.8.dp, color = Color(0xFF283044))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 5.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ToolbarSquareButton("Hub", Icons.Filled.Home, false, "btn_hub", onClick = onOpenHub)
        StudioTab.entries.forEach { tab ->
            val icon = when (tab) {
                StudioTab.ARRANGE -> Icons.Filled.ViewTimeline
                StudioTab.MIXER -> Icons.Filled.Tune
                StudioTab.TUNE_PRO -> Icons.Filled.GraphicEq
                StudioTab.FX -> Icons.Filled.Hub
                StudioTab.MASTER -> Icons.Filled.Equalizer
            }
            ToolbarSquareButton(
                label = tab.label,
                icon = icon,
                active = state.activeTab == tab,
                tag = "top_tab_${tab.name.lowercase()}"
            ) { onSelectTab(tab) }
        }

        Box(Modifier.width(1.dp).height(24.dp).background(Color(0xFF2E384E)))

        if (state.activeTab == StudioTab.ARRANGE) {
            ToolbarSquareButton("Split", Icons.Filled.ContentCut, false, "btn_split", enabled = state.selectedClipId != null, onClick = onSplit)
            ToolbarSquareButton("Remove", Icons.Filled.DeleteOutline, false, "btn_remove", enabled = state.selectedClipId != null, onClick = onDelete)
            ToolbarSquareButton("Undo", Icons.AutoMirrored.Filled.Undo, false, "btn_undo", enabled = state.canUndo, onClick = onUndo)
            ToolbarSquareButton("New", Icons.Filled.NoteAdd, false, "btn_new_project", onClick = onNewProject)
            ToolbarSquareButton("Import", Icons.Filled.FolderOpen, false, "btn_import", onClick = onImport)
            ToolbarSquareButton("+Track", Icons.Filled.Add, false, "btn_add_track", onClick = onAddTrack)
        }

        ToolbarSquareButton("CLK", Icons.Filled.AvTimer, state.metronomeEnabled, "btn_clk", onClick = onToggleMetronome)
        ToolbarSquareButton(
            if (state.audioSettings.metronomeInRecord) "REC CLK ON" else "REC CLK OFF",
            if (state.audioSettings.metronomeInRecord) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
            state.audioSettings.metronomeInRecord,
            "btn_rec_clk",
            onClick = onToggleRecClick
        )
        ToolbarSquareButton("Loop", Icons.Filled.Repeat, state.loopEnabled, "btn_loop", onClick = onToggleLoop)
        ToolbarSquareButton("Setup", Icons.Filled.Settings, state.settingsOpen, "btn_setup", onClick = onOpenSettings)

        Row(
            modifier = Modifier
                .fillMaxHeight()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF171C28))
                .border(1.dp, Color(0xFF2E384E), RoundedCornerShape(6.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.minimumInteractiveComponentSize().clickable { onBpmDelta(-1) }.padding(horizontal = 7.dp),
                contentAlignment = Alignment.Center
            ) { Text("-", color = AccentAmber, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
            Text("${state.bpm}", style = MaterialTheme.typography.labelMedium, color = AccentGoldBright, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Box(
                Modifier.minimumInteractiveComponentSize().clickable { onBpmDelta(1) }.padding(horizontal = 7.dp),
                contentAlignment = Alignment.Center
            ) { Text("+", color = AccentAmber, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun ToolbarSquareButton(
    label: String,
    icon: ImageVector,
    active: Boolean,
    tag: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .fillMaxHeight()
            .clip(RoundedCornerShape(6.dp))
            .background(
                if (active) GoldActiveBrush
                else Brush.verticalGradient(listOf(Color(0xFF1D2332), Color(0xFF151924)))
            )
            .border(
                width = 1.dp,
                color = if (active) Color(0xFFFFE5B4) else Color(0xFF2E374B),
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 9.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = when {
                !enabled -> TextMuted.copy(alpha = 0.45f)
                active -> Color(0xFF151820)
                else -> AccentAmber
            },
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = when {
                !enabled -> TextMuted.copy(alpha = 0.45f)
                active -> Color(0xFF151820)
                else -> TextPrimary
            },
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

/**
 * Luxury Gold-Ringed Bottom Transport Bar matching the user's official console design:
 * Circular gold transport buttons [RTZ] [Play] [Pause/Stop] [Rec] | [Gold Timecode Box] | [Overview Seek Bar with Blue Playhead]
 */
@Composable
fun BottomTransportDock(
    state: StudioUiState,
    onRtz: () -> Unit,
    onTogglePlay: () -> Unit,
    onStop: () -> Unit,
    onToggleRecord: () -> Unit,
    onSeek: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalSec = state.playheadSec.coerceAtLeast(0.0)
    val mins = floor(totalSec / 60.0).toInt()
    val secs = floor(totalSec % 60.0).toInt()
    val millis = ((totalSec - floor(totalSec)) * 1000.0).toInt()
    val totalBeats = totalSec * (state.bpm / 60.0)
    val bar = (totalBeats / 4.0).toInt() + 1
    val beat = (totalBeats % 4.0).toInt() + 1

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF191E2A), Color(0xFF10131C))))
            .border(width = 0.8.dp, color = Color(0xFF283044))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TransportCircleKey(false, AccentAmber, "rtz_button", onRtz) {
            Icon(Icons.Filled.FastRewind, contentDescription = "Return to Zero", tint = AccentAmber, modifier = Modifier.size(18.dp))
        }

        TransportCircleKey(state.isPlaying, AccentAmber, "play_pause_button", onTogglePlay, sizeDp = 36) {
            Icon(
                if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = "Play/Pause",
                tint = if (state.isPlaying) Color(0xFF151820) else AccentGoldBright,
                modifier = Modifier.size(21.dp)
            )
        }

        TransportCircleKey(false, AccentAmber, "stop_button", onStop) {
            Icon(Icons.Filled.Stop, contentDescription = "Stop", tint = AccentAmber, modifier = Modifier.size(18.dp))
        }

        TransportCircleKey(state.isRecording, AccentRed, "record_button", onToggleRecord) {
            Box(
                Modifier
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(if (state.isRecording) Color.White else AccentRed)
            )
        }

        // Gold-framed recessed LCD Timecode readout
        Column(
            modifier = Modifier
                .width(102.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0A0D13))
                .border(1.dp, AccentAmberSoft.copy(alpha = 0.72f), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 1.dp)
                .testTag("lcd_timecode"),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (state.countInBeatsRemaining > 0) "COUNT ${state.countInBeatsRemaining}"
                else String.format("%02d:%02d:%03d", mins, secs, millis),
                style = MaterialTheme.typography.labelMedium,
                fontSize = 11.5.sp,
                color = when {
                    state.countInBeatsRemaining > 0 -> AccentGoldBright
                    state.isRecording -> AccentRed
                    else -> AccentGoldBright
                },
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (state.countInBeatsRemaining > 0) "GET READY"
                else String.format("%02d/%02d/%03d", bar, beat, state.bpm),
                style = MaterialTheme.typography.labelMedium,
                fontSize = 9.sp,
                color = TextSecondary
            )
        }

        // Sleek horizontal song overview seek bar with steel-blue playhead line
        val maxEnd = max(16.0, state.tracks.flatMap { it.clips }.maxOfOrNull { it.endSec } ?: 16.0)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF121622))
                .border(0.9.dp, Color(0xFF2B3448), RoundedCornerShape(6.dp))
                .pointerInput(maxEnd) {
                    detectTapGestures { pos ->
                        val frac = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onSeek(frac * maxEnd)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp)) {
                val trackCount = state.tracks.size.coerceAtLeast(1)
                val rowH = (size.height / trackCount).coerceAtLeast(2f)
                // Center subtle track line
                drawLine(Color(0xFF2C364C), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 2.dp.toPx(), cap = StrokeCap.Round)
                state.tracks.forEachIndexed { idx, tr ->
                    val y = idx * rowH
                    tr.clips.forEach { clip ->
                        val x = ((clip.startSec / maxEnd) * size.width).toFloat()
                        val w = (((clip.durationSec / maxEnd) * size.width).toFloat()).coerceAtLeast(4f)
                        drawRect(
                            color = AccentAmber.copy(alpha = 0.65f),
                            topLeft = Offset(x, y + 1f),
                            size = Size(w, (rowH - 2f).coerceAtLeast(2f))
                        )
                    }
                }
                val px = ((state.playheadSec / maxEnd) * size.width).toFloat().coerceIn(0f, size.width)
                drawLine(Color(0xFF6EA8FE), Offset(px, 0f), Offset(px, size.height), strokeWidth = 2.5.dp.toPx())
            }
        }
    }
}

@Composable
private fun TransportCircleKey(
    active: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    sizeDp: Int = 32,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(
                if (active) Brush.radialGradient(listOf(accent, accent.copy(alpha = 0.72f)))
                else Brush.radialGradient(listOf(Color(0xFF212635), Color(0xFF131722)))
            )
            .border(
                width = 1.2.dp,
                color = if (active) Color(0xFFFFE5B4) else accent.copy(alpha = 0.6f),
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center,
        content = content
    )
}
