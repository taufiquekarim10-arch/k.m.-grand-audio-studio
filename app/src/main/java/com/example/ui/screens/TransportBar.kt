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
 * Top Audio Evolution Mobile style hardware toolbar with labeled square amber-icon buttons
 * (`Project`, `Scroll`, `Edit`, `Split`, `Range`, `Remove`, `Undo`, `Redo`, `Zoom`, `Import`, `Next`).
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
    onToggleMetronome: () -> Unit,
    onBpmDelta: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .background(Color(0xFF1E1E1E))
            .border(width = 1.dp, color = BevelDark),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Scrollable action buttons
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            ToolbarSquareButton("Project", Icons.Filled.FolderOpen, state.activeTab == StudioTab.ARRANGE && false, "btn_project") {
                onSelectTab(StudioTab.ARRANGE)
            }
            if (state.activeTab == StudioTab.ARRANGE) {
                ToolbarSquareButton("Scroll", Icons.Filled.OpenWith, state.timelineTool == TimelineTool.SCROLL, "btn_scroll") {
                    onSetTool(TimelineTool.SCROLL)
                }
                ToolbarSquareButton("Edit", Icons.Filled.Edit, state.timelineTool == TimelineTool.EDIT, "btn_edit") {
                    onSetTool(TimelineTool.EDIT)
                }
                ToolbarSquareButton("Split", Icons.Filled.ContentCut, false, "btn_split", enabled = state.selectedClipId != null, onClick = onSplit)
                ToolbarSquareButton("Range", Icons.Filled.CropFree, state.timelineTool == TimelineTool.RANGE, "btn_range") {
                    onSetTool(TimelineTool.RANGE)
                }
                ToolbarSquareButton("Remove", Icons.Filled.Close, false, "btn_remove", enabled = state.selectedClipId != null, onClick = onDelete)
                ToolbarSquareButton("Undo", Icons.AutoMirrored.Filled.Undo, false, "btn_undo", enabled = state.canUndo, onClick = onUndo)
                ToolbarSquareButton("Redo", Icons.AutoMirrored.Filled.Redo, false, "btn_redo", enabled = state.canRedo, onClick = onRedo)
                ToolbarSquareButton("Import", Icons.Filled.FileOpen, false, "btn_import", onClick = onImport)
                ToolbarSquareButton("+Track", Icons.Filled.Add, false, "btn_add_track", onClick = onAddTrack)
                ToolbarSquareButton("CLK", Icons.Filled.AvTimer, state.metronomeEnabled, "btn_clk", onClick = onToggleMetronome)
            } else {
                // Quick screen pills on secondary views so navigation is instant in landscape
                StudioTab.entries.forEach { tab ->
                    val icon = when (tab) {
                        StudioTab.ARRANGE -> Icons.Filled.ViewTimeline
                        StudioTab.MIXER -> Icons.Filled.Tune
                        StudioTab.TUNE_PRO -> Icons.Filled.GraphicEq
                        StudioTab.FX -> Icons.Filled.Hub
                        StudioTab.MASTER -> Icons.Filled.Equalizer
                    }
                    ToolbarSquareButton(tab.label, icon, state.activeTab == tab, "top_tab_${tab.name.lowercase()}") {
                        onSelectTab(tab)
                    }
                }
                ToolbarSquareButton("CLK", Icons.Filled.AvTimer, state.metronomeEnabled, "btn_clk", onClick = onToggleMetronome)
            }
            // Compact BPM adjuster
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(horizontal = 4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF2A2A2A))
                    .border(1.dp, Color(0xFF3E3E3E), RoundedCornerShape(4.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.minimumInteractiveComponentSize().clickable { onBpmDelta(-1) }.padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) { Text("-", color = AccentAmber, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                Text("${state.bpm}", style = MaterialTheme.typography.labelMedium, color = LcdText, fontSize = 11.sp)
                Box(
                    Modifier.minimumInteractiveComponentSize().clickable { onBpmDelta(1) }.padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) { Text("+", color = AccentAmber, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            }
        }

        // Right-pinned Quick Tab indicator + "Next" button matching Image 2 & Image 5!
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .background(Color(0xFF1A1A1A))
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            ToolbarSquareButton(
                label = "Next",
                icon = Icons.Filled.PhoneAndroid,
                active = false,
                tag = "btn_next_view",
                onClick = onCycleNext
            )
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
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .widthIn(min = 52.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(3.dp))
            .background(
                if (active) AccentAmber else Color(0xFF2B2B2B)
            )
            .border(
                width = 1.dp,
                color = if (active) Color(0xFFFFCA8A) else Color(0xFF141414),
                shape = RoundedCornerShape(3.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = when {
                !enabled -> TextMuted.copy(alpha = 0.45f)
                active -> Color(0xFF1A1A1A)
                else -> AccentAmber
            },
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 8.5.sp,
            color = when {
                !enabled -> TextMuted.copy(alpha = 0.45f)
                active -> Color(0xFF1A1A1A)
                else -> TextPrimary
            },
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

/**
 * Iconic Audio Evolution Mobile bottom transport bar pinned across ALL screens:
 * [RTZ |>|] [Play >] [Stop []] [Rec o] | [Green LCD Timecode] | [White song overview minimap]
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
            .height(50.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF333333), Color(0xFF1F1F1F))))
            .border(width = 1.dp, color = BevelDark)
            .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // RTZ Button
        TransportHardwareKey(
            active = false,
            glowColor = AccentGreen,
            tag = "rtz_button",
            onClick = onRtz
        ) {
            Canvas(Modifier.size(20.dp)) {
                val p = Path().apply {
                    moveTo(2.dp.toPx(), 2.dp.toPx())
                    lineTo(14.dp.toPx(), size.height / 2f)
                    lineTo(2.dp.toPx(), size.height - 2.dp.toPx())
                    close()
                }
                drawPath(p, AccentGreen, style = Stroke(width = 1.8.dp.toPx()))
                drawLine(AccentGreen, Offset(17.dp.toPx(), 2.dp.toPx()), Offset(17.dp.toPx(), size.height - 2.dp.toPx()), 2.dp.toPx())
            }
        }

        // Play / Pause Button (lit green when playing, matching Image 5!)
        TransportHardwareKey(
            active = state.isPlaying,
            glowColor = AccentGreen,
            tag = "play_pause_button",
            onClick = onTogglePlay
        ) {
            Canvas(Modifier.size(20.dp)) {
                val p = Path().apply {
                    moveTo(4.dp.toPx(), 2.dp.toPx())
                    lineTo(18.dp.toPx(), size.height / 2f)
                    lineTo(4.dp.toPx(), size.height - 2.dp.toPx())
                    close()
                }
                drawPath(p, if (state.isPlaying) Color(0xFF0A240E) else AccentGreen, style = Stroke(width = 1.8.dp.toPx()))
            }
        }

        // Stop Button (amber outline square)
        TransportHardwareKey(
            active = false,
            glowColor = AccentAmber,
            tag = "stop_button",
            onClick = onStop
        ) {
            Canvas(Modifier.size(16.dp)) {
                drawRect(AccentAmber, style = Stroke(width = 2.dp.toPx()))
            }
        }

        // Record Button (red circle outline, filled glow when recording)
        TransportHardwareKey(
            active = state.isRecording,
            glowColor = AccentRed,
            tag = "record_button",
            onClick = onToggleRecord
        ) {
            Canvas(Modifier.size(18.dp)) {
                drawCircle(
                    color = if (state.isRecording) Color.White else AccentRed,
                    radius = 7.dp.toPx(),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        // Classic green-on-black LCD Timecode readout
        Column(
            modifier = Modifier
                .width(102.dp)
                .fillMaxHeight()
                .background(LcdScreenBg)
                .border(1.dp, Color(0xFF3A3A3A))
                .padding(horizontal = 6.dp, vertical = 2.dp)
                .testTag("lcd_timecode"),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = String.format("%02d:%02d:%03d", mins, secs, millis),
                style = MaterialTheme.typography.labelMedium,
                fontSize = 12.sp,
                color = if (state.isRecording) AccentRed else LcdText,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = String.format("%02d/%02d/%03d", bar, beat, state.bpm),
                style = MaterialTheme.typography.labelMedium,
                fontSize = 11.sp,
                color = LcdText.copy(alpha = 0.9f)
            )
        }

        // Iconic white horizontal Song Overview Minimap Bar (tap to seek!)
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
                        drawRect(
                            color = Color.Black.copy(alpha = 0.45f),
                            topLeft = Offset(x, y + 1f),
                            size = Size(w, (rowH - 2f).coerceAtLeast(2f)),
                            style = Stroke(width = 0.8f)
                        )
                    }
                }
                // Live playhead cursor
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
            .width(56.dp)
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
