package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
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

/**
 * Clean, unified Audio Evolution Mobile Studio top toolbar (42dp).
 * Always displays clear navigation tabs + contextual tools — zero clutter.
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
            .background(Color(0xFF1F1F1F))
            .border(width = 1.dp, color = BevelDark)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        ToolbarSquareButton("Hub", Icons.Filled.Home, false, "btn_hub", onClick = onOpenHub)
        // Consistent Primary Studio Tabs (Audio Evolution matte dark + amber active highlight)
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

        Box(Modifier.width(1.dp).height(26.dp).background(Color(0xFF3E3E3E)).padding(horizontal = 2.dp))

        // Compact Arrange editing tools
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

        // Clean compact BPM stepper
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFF2B2B2B))
                .border(1.dp, Color(0xFF141414), RoundedCornerShape(3.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.minimumInteractiveComponentSize().clickable { onBpmDelta(-1) }.padding(horizontal = 7.dp),
                contentAlignment = Alignment.Center
            ) { Text("-", color = AccentAmber, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
            Text("${state.bpm}", style = MaterialTheme.typography.labelMedium, color = LcdText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
            .clip(RoundedCornerShape(3.dp))
            .background(if (active) AccentAmber else Color(0xFF2B2B2B))
            .border(
                width = 1.dp,
                color = if (active) Color(0xFFFFCA8A) else Color(0xFF141414),
                shape = RoundedCornerShape(3.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = when {
                !enabled -> TextMuted.copy(alpha = 0.45f)
                active -> ChassisDeep
                else -> AccentAmber
            },
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = when {
                !enabled -> TextMuted.copy(alpha = 0.45f)
                active -> ChassisDeep
                else -> TextPrimary
            },
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

/**
 * Classic Audio Evolution Mobile bottom transport bar:
 * [RTZ] [Play] [Stop] [Rec] | [Green LCD Timecode] | [White song overview minimap]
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
            .height(38.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF333333), Color(0xFF1F1F1F))))
            .border(width = 1.dp, color = BevelDark)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TransportHardwareKey(false, AccentGreen, "rtz_button", onRtz) {
            Canvas(Modifier.size(18.dp)) {
                val p = Path().apply {
                    moveTo(2.dp.toPx(), 2.dp.toPx())
                    lineTo(12.dp.toPx(), size.height / 2f)
                    lineTo(2.dp.toPx(), size.height - 2.dp.toPx())
                    close()
                }
                drawPath(p, AccentGreen, style = Stroke(width = 1.8.dp.toPx()))
                drawLine(AccentGreen, Offset(15.dp.toPx(), 2.dp.toPx()), Offset(15.dp.toPx(), size.height - 2.dp.toPx()), 2.dp.toPx())
            }
        }

        TransportHardwareKey(state.isPlaying, AccentGreen, "play_pause_button", onTogglePlay) {
            Canvas(Modifier.size(18.dp)) {
                val p = Path().apply {
                    moveTo(4.dp.toPx(), 2.dp.toPx())
                    lineTo(16.dp.toPx(), size.height / 2f)
                    lineTo(4.dp.toPx(), size.height - 2.dp.toPx())
                    close()
                }
                drawPath(p, if (state.isPlaying) Color(0xFF0A240E) else AccentGreen, style = Stroke(width = 1.8.dp.toPx()))
            }
        }

        TransportHardwareKey(false, AccentAmber, "stop_button", onStop) {
            Canvas(Modifier.size(14.dp)) {
                drawRect(AccentAmber, style = Stroke(width = 2.dp.toPx()))
            }
        }

        TransportHardwareKey(state.isRecording, AccentRed, "record_button", onToggleRecord) {
            Canvas(Modifier.size(16.dp)) {
                drawCircle(
                    color = if (state.isRecording) Color.White else AccentRed,
                    radius = 6.dp.toPx(),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        // Classic green-on-black LCD Timecode readout
        Column(
            modifier = Modifier
                .width(96.dp)
                .fillMaxHeight()
                .background(LcdScreenBg)
                .border(1.dp, Color(0xFF3A3A3A))
                .padding(horizontal = 4.dp, vertical = 1.dp)
                .testTag("lcd_timecode"),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (state.countInBeatsRemaining > 0) "COUNT ${state.countInBeatsRemaining}"
                else String.format("%02d:%02d:%03d", mins, secs, millis),
                style = MaterialTheme.typography.labelMedium,
                fontSize = 11.sp,
                color = when {
                    state.countInBeatsRemaining > 0 -> AccentAmber
                    state.isRecording -> AccentRed
                    else -> LcdText
                },
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (state.countInBeatsRemaining > 0) "GET READY"
                else String.format("%02d/%02d/%03d", bar, beat, state.bpm),
                style = MaterialTheme.typography.labelMedium,
                fontSize = 9.5.sp,
                color = if (state.countInBeatsRemaining > 0) AccentAmber.copy(alpha = 0.9f) else LcdText.copy(alpha = 0.88f)
            )
        }

        // Iconic white horizontal Song Overview Minimap Bar
        val maxEnd = max(16.0, state.tracks.flatMap { it.clips }.maxOfOrNull { it.endSec } ?: 16.0)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(Color(0xFF141414))
                .border(1.dp, Color(0xFF4F4F4F))
                .pointerInput(maxEnd) {
                    detectTapGestures { pos ->
                        val frac = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onSeek(frac * maxEnd)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(2.dp)) {
                val trackCount = state.tracks.size.coerceAtLeast(1)
                val rowH = (size.height / trackCount).coerceAtLeast(2f)
                state.tracks.forEachIndexed { idx, tr ->
                    val y = idx * rowH
                    tr.clips.forEach { clip ->
                        val x = ((clip.startSec / maxEnd) * size.width).toFloat()
                        val w = (((clip.durationSec / maxEnd) * size.width).toFloat()).coerceAtLeast(4f)
                        drawRect(
                            color = Color.White,
                            topLeft = Offset(x, y + 1f),
                            size = Size(w, (rowH - 2f).coerceAtLeast(2f))
                        )
                    }
                }
                val px = ((state.playheadSec / maxEnd) * size.width).toFloat().coerceIn(0f, size.width)
                drawLine(AccentGreen, Offset(px, 0f), Offset(px, size.height), strokeWidth = 2.dp.toPx())
            }
        }
    }
}

@Composable
private fun TransportHardwareKey(
    active: Boolean,
    glowColor: Color,
    tag: String,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .width(50.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(3.dp))
            .background(
                if (active) Brush.verticalGradient(listOf(glowColor.copy(alpha = 0.85f), glowColor.copy(alpha = 0.45f)))
                else Brush.verticalGradient(listOf(Color(0xFF3A3A3A), Color(0xFF262626)))
            )
            .border(1.dp, Color(0xFF101010), RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center,
        content = content
    )
}
