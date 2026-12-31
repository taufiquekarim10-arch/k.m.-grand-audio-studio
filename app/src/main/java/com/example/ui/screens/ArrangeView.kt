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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.theme.*
import kotlin.math.ceil
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.roundToInt

// Best Classic Music Pro — Dark Charcoal & Vivid Orange Timeline Palette
private val TlBgDeep = ChassisDeep               // #1A1E24
private val TlLaneEven = Color(0xFF1A1E24)
private val TlLaneOdd = Color(0xFF1D2228)
private val TlLaneSel = Color(0xFF232120)
private val TlBarLine = Color(0xFF363D47)
private val TlBeatLine = Color(0xFF242931)
private val TlRulerBg = RulerTeal                // #1D2229
private val TlHeaderBg = StripSurface            // #252A31
private val TlHeaderSelBg = Color(0xFF2B3038)
private val TlSeam = BevelDark                   // #111418
private val TlBorder = BevelBorder               // #363D47
private val TlOrange = AccentAmber               // #F57518
private val TlOrangeBright = AccentGoldBright    // #FF9A3C
private val TlGold = AccentSolo                  // #F5A623
private val TlRed = AccentRed                    // #E5423E

/**
 * Best Classic Music Pro — Full-Width Playlist / Timeline Workspace
 * Styled directly after the user's reference photo on Sony Xperia 5 Mark III (21:9 landscape):
 * - Left: Crisp Track Headers (crimson × delete, icon, name, MON / M / S pills, white-thumb volume slider, dB readout, + Import)
 * - Right: Dark charcoal studio grid with crisp bar/beat lines, vivid orange inverted-triangle playhead + vertical line,
 *   glowing warm orange waveform clips, top-right & bottom-right zoom controls, and all editing/FX actions preserved.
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
    onImport: () -> Unit = {},
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onToggleSnap: () -> Unit = {},
    onToggleStretch: () -> Unit = {},
    onOpenFxDirect: (FxType) -> Unit = { _ -> },
    onRenameTrack: (String, String) -> Unit = { _, _ -> },
    onUnmuteAll: () -> Unit = {},
    onBounceTrack: (String) -> Unit = {},
    onCycleTake: (String) -> Unit = {},
    onAutoDeClickAll: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()
    val density = LocalDensity.current
    val pxPerSec = state.timelineZoomPxPerSec.takeIf { it.isFinite() }?.coerceIn(16f, 400f) ?: 64f
    val dpPerSec = with(density) { pxPerSec.toDp() }
    val selectedTrack = state.tracks.find { it.id == state.selectedTrackId } ?: state.tracks.firstOrNull()

    val rulerHeight = 24.dp
    val headerWidth = 206.dp
    val rowHeight = 68.dp
    val rowHeightPx = with(density) { rowHeight.toPx() }
    val footerHeight = 28.dp

    val maxClipEnd = state.tracks.flatMap { it.clips }.maxOfOrNull { it.endSec }?.takeIf { it.isFinite() } ?: 16.0
    val timelineTotalSec = max(28.0, ceil(maxClipEnd + 10.0)).coerceIn(28.0, 600.0)
    val gridWidthDp: Dp = (dpPerSec * timelineTotalSec.toFloat()).coerceIn(240.dp, 24000.dp)

    var showClipGainSheet by remember { mutableStateOf(false) }
    var showClipFadeSheet by remember { mutableStateOf(false) }
    var showClipTransposeSheet by remember { mutableStateOf(false) }
    var showSystemInfoDialog by remember { mutableStateOf(false) }
    var renameTargetTrack by remember { mutableStateOf<StudioTrack?>(null) }
    var renameInput by remember { mutableStateOf("") }

    val selectedClip = remember(state.selectedClipId, state.tracks) {
        state.tracks.flatMap { it.clips }.find { it.id == state.selectedClipId }
    }

    val pulseInf = rememberInfiniteTransition(label = "rec_pulse")
    val recPulseAlpha by pulseInf.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "rec_pulse_alpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TlBgDeep)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // ── Top Fixed Ruler Row: Track Corner + Bar Ruler + Top-Right Zoom ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(rulerHeight)
                    .background(TlRulerBg)
            ) {
                // Top-left header corner
                Row(
                    modifier = Modifier
                        .width(headerWidth)
                        .fillMaxHeight()
                        .background(Color(0xFF1B1F26))
                        .border(0.6.dp, TlSeam)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${state.tracks.size} Tracks",
                        fontSize = 7.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextMuted
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val anyMuted = state.tracks.any { it.muted || it.solo }
                        if (anyMuted) {
                            Text(
                                text = "UNMUTE",
                                fontSize = 5.8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1A1204),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(TlGold)
                                    .clickable(onClick = onUnmuteAll)
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                    .testTag("arrange_unmute_all_btn")
                            )
                        }
                        if (state.automationMode != AutomationMode.OFF) {
                            Text(
                                text = state.automationMode.label.uppercase(),
                                fontSize = 6.sp,
                                fontWeight = FontWeight.Bold,
                                color = TlOrange,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(TlOrange.copy(alpha = 0.18f))
                                    .clickable(onClick = onCycleAutomationMode)
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                // Horizontal-scrolling Timeline Bar Ruler
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .horizontalScroll(hScroll)
                ) {
                    Box(
                        modifier = Modifier
                            .width(gridWidthDp)
                            .height(rulerHeight)
                            .background(TlRulerBg)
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
                        val loopColor = if (state.loopEnabled) TlOrange else TlOrange.copy(alpha = 0.35f)

                        // Subtle orange loop selection highlight on ruler
                        Box(
                            modifier = Modifier
                                .offset(x = dpPerSec * loopL.toFloat(), y = 0.dp)
                                .width((dpPerSec * (loopR - loopL).toFloat()).coerceAtLeast(36.dp))
                                .height(rulerHeight)
                                .background(loopColor.copy(alpha = if (state.loopEnabled) 0.16f else 0.06f))
                                .border(0.7.dp, loopColor.copy(alpha = 0.55f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .size(14.dp)
                                    .pointerInput(pxPerSec) {
                                        detectHorizontalDragGestures { change, drag ->
                                            change.consume()
                                            onSetLoopRegion(
                                                (currentLoopStart + drag / pxPerSec).coerceIn(0.0, currentLoopEnd - 0.5),
                                                currentLoopEnd
                                            )
                                        }
                                    }
                                    .testTag("loop_handle_l")
                            ) {
                                Canvas(Modifier.fillMaxSize()) {
                                    drawPath(
                                        Path().apply { moveTo(0f, 0f); lineTo(size.width * 0.7f, size.height); lineTo(0f, size.height); close() },
                                        loopColor
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(14.dp)
                                    .pointerInput(pxPerSec) {
                                        detectHorizontalDragGestures { change, drag ->
                                            change.consume()
                                            onSetLoopRegion(
                                                currentLoopStart,
                                                (currentLoopEnd + drag / pxPerSec).coerceIn(currentLoopStart + 0.5, timelineTotalSec)
                                            )
                                        }
                                    }
                                    .testTag("loop_handle_r")
                            ) {
                                Canvas(Modifier.fillMaxSize()) {
                                    drawPath(
                                        Path().apply { moveTo(size.width, 0f); lineTo(size.width, size.height); lineTo(size.width * 0.3f, size.height); close() },
                                        loopColor
                                    )
                                }
                            }
                        }

                        // Crisp ruler tick lines + vivid orange inverted-triangle playhead cap
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            var sec = 0.0
                            while (sec <= timelineTotalSec) {
                                val x = (sec * pxPerSec).toFloat()
                                drawLine(TlBarLine, Offset(x, 0f), Offset(x, size.height), 1.1f)
                                for (b in 1..3) {
                                    val bx = ((sec + b * beatSec) * pxPerSec).toFloat()
                                    drawLine(Color(0xFF2C333C), Offset(bx, size.height * 0.65f), Offset(bx, size.height), 0.7f)
                                }
                                sec += barSec
                            }
                            // Bottom hairline
                            drawLine(TlSeam, Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f), 1f)

                            // Vivid orange playhead triangle matching reference photo
                            val px = (state.playheadSec * pxPerSec).toFloat()
                            val capCol = if (state.isRecording) TlRed else TlOrange
                            val tri = Path().apply {
                                moveTo(px - 6.5.dp.toPx(), size.height - 10.dp.toPx())
                                lineTo(px + 6.5.dp.toPx(), size.height - 10.dp.toPx())
                                lineTo(px, size.height)
                                close()
                            }
                            drawPath(tri, capCol)
                        }

                        // Crisp bar numbers (1, 2, 3, 4...)
                        var barPos = 0.0
                        var barIdx = 1
                        while (barPos < timelineTotalSec) {
                            Text(
                                text = "$barIdx",
                                fontFamily = JetBrainsMonoFont,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFBDC5CF),
                                modifier = Modifier.offset(x = dpPerSec * barPos.toFloat() + 4.dp, y = 4.dp)
                            )
                            barPos += barSec
                            barIdx++
                        }
                    }
                }
            }

            // ── Shared Vertical-Scroll Body: Track Headers + Dark Charcoal Grid ──
            val currentZoomByFactor by rememberUpdatedState(onZoomByFactor)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(vScroll)
                ) {
                    // Left Track Header Column (192dp) — clean, airy match to user's reference photo
                    Column(
                        modifier = Modifier
                            .width(headerWidth)
                            .background(Color(0xFF1F2329))
                    ) {
                        state.tracks.forEachIndexed { idx, track ->
                            val isSel = track.id == state.selectedTrackId
                            val volDb = if (track.volume <= 0.001f) "-∞ dB" else String.format("%.1f dB", 20f * log10(track.volume))
                            val iconTint = resolveTrackIconTint(track, isSel)

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(rowHeight)
                                    .background(
                                        Brush.verticalGradient(
                                            if (isSel) listOf(Color(0xFF2D333B), Color(0xFF252A31))
                                            else listOf(Color(0xFF282D34), Color(0xFF21262C))
                                        )
                                    )
                                    .border(0.6.dp, TlSeam)
                                    .clickable { onSelectTrack(track.id) }
                                    .testTag("track_header_$idx")
                            ) {
                                // Subtle top inner bevel highlight
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth()
                                        .height(0.8.dp)
                                        .background(Color(0xFF353C46))
                                )

                                // Glowing orange left-edge stripe on selected track (exact match to photo)
                                if (isSel) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .width(3.dp)
                                            .fillMaxHeight()
                                            .background(TlOrange)
                                    )
                                }

                                // Top-left crimson circular × delete button standing cleanly alone
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(start = 6.dp, top = 5.dp)
                                        .size(15.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFD9413B))
                                        .clickable { onDeleteTrack(track.id) }
                                        .testTag("track_delete_btn_$idx"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Delete Track",
                                        tint = Color.White,
                                        modifier = Modifier.size(9.5.dp)
                                    )
                                }

                                // Clean two-column layout matching reference photo pixel-for-pixel
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(start = 8.dp, end = 8.dp, top = 7.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Left half: pure clean [dot] [icon] [Track Name] centered vertically
                                    Row(
                                        modifier = Modifier.width(80.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (isSel || track.armed) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(if (track.armed) TlRed else TlOrange)
                                            )
                                        }
                                        TrackGlyphIcon(
                                            track = track,
                                            tint = iconTint,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = track.name,
                                                fontSize = 10.sp,
                                                fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .clickable {
                                                        renameTargetTrack = track
                                                        renameInput = track.name
                                                    }
                                                    .testTag("track_name_rename_$idx")
                                            )
                                            if (track.takeClips.size > 1) {
                                                Text(
                                                    text = "T${track.activeTakeIdx + 1}/${track.takeClips.size}",
                                                    fontFamily = JetBrainsMonoFont,
                                                    fontSize = 5.6.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = AccentCyan,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(3.dp))
                                                        .background(Color(0xFF143547))
                                                        .border(0.6.dp, AccentCyan.copy(alpha = 0.8f), RoundedCornerShape(3.dp))
                                                        .clickable { onCycleTake(track.id) }
                                                        .padding(horizontal = 3.dp, vertical = 0.5.dp)
                                                        .testTag("track_take_cycle_$idx")
                                                )
                                            }
                                        }
                                    }

                                    Spacer(Modifier.width(6.dp))

                                    // Right half: clean, airy MON/M/S | slim slider | dB (no + Import clutter)
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        // Row 1: MON | M | S rounded dark pills — wide, centered, uncramped
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            TrackStatePill(
                                                label = "MON",
                                                active = track.monitor,
                                                idleTextColor = Color(0xFFB8C0CC),
                                                activeBg = Color(0xFF22C55E),
                                                activeBorder = Color(0xFF86EFAC),
                                                activeText = Color(0xFF062110),
                                                modifier = Modifier.weight(1.48f),
                                                tag = "arrange_mon_btn_$idx"
                                            ) { onToggleMonitor(track.id) }
                                            TrackStatePill(
                                                label = "M",
                                                active = track.muted,
                                                idleTextColor = Color(0xFFB8C0CC),
                                                activeBg = AccentRed,
                                                activeBorder = Color(0xFFFF8A87),
                                                activeText = Color.White,
                                                modifier = Modifier.weight(1f),
                                                tag = "arrange_btn_m"
                                            ) { onUpdateTrack(track.id) { it.copy(muted = !it.muted) } }
                                            TrackStatePill(
                                                label = "S",
                                                active = track.solo,
                                                idleTextColor = Color(0xFFB8C0CC),
                                                activeBg = TlOrange,
                                                activeBorder = Color(0xFFFFBD73),
                                                activeText = Color(0xFF1A0D02),
                                                modifier = Modifier.weight(1f),
                                                tag = "arrange_btn_s"
                                            ) { onUpdateTrack(track.id) { it.copy(solo = !it.solo) } }
                                        }

                                        Spacer(Modifier.height(6.dp))

                                        // Row 2: Custom ultra-clean slim volume slider (pure white dot thumb)
                                        ChannelSlimVolumeSlider(
                                            value = track.volume,
                                            valueRange = 0f..1.2f,
                                            onValueChange = { v -> onUpdateTrack(track.id) { it.copy(volume = v) } },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(14.dp)
                                        )

                                        Spacer(Modifier.height(2.dp))

                                        // Row 3: Clean centered dB readout
                                        Text(
                                            text = volDb,
                                            fontFamily = JetBrainsMonoFont,
                                            fontSize = 7.sp,
                                            lineHeight = 8.sp,
                                            color = Color(0xFFB4BCC6),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        // Extra blank spacer so bottom footer doesn't overlap last track
                        Spacer(Modifier.height(footerHeight + 28.dp))
                    }

                    // Right Area: Dark Charcoal Timeline Grid + Glowing Orange Waveform Clips
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(hScroll)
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
                    ) {
                        Box(modifier = Modifier.width(gridWidthDp)) {
                            val totalH = maxOf(rowHeight * state.tracks.size + footerHeight + 28.dp, 260.dp)
                            val beatSec = 60.0 / state.bpm.coerceIn(40, 240)
                            val barSec = beatSec * 4.0

                            // Dark matte charcoal lanes + subtle crisp gridlines matching reference photo
                            Canvas(modifier = Modifier.width(gridWidthDp).height(totalH)) {
                                val laneH = rowHeight.toPx()
                                val laneCount = maxOf(state.tracks.size + 3, 7)
                                for (i in 0 until laneCount) {
                                    val tr = state.tracks.getOrNull(i)
                                    val bg = when {
                                        tr != null && tr.id == state.selectedTrackId -> TlLaneSel
                                        i % 2 == 0 -> TlLaneEven
                                        else -> TlLaneOdd
                                    }
                                    drawRect(bg, topLeft = Offset(0f, i * laneH), size = Size(size.width, laneH))
                                    // Clean horizontal track separator
                                    drawLine(Color(0xFF2B313A), Offset(0f, (i + 1) * laneH), Offset(size.width, (i + 1) * laneH), 1f)
                                }

                                // Crisp vertical bar lines & subtle beat subdivisions
                                var sec = 0.0
                                while (sec <= timelineTotalSec) {
                                    val x = (sec * pxPerSec).toFloat()
                                    drawLine(TlBarLine, Offset(x, 0f), Offset(x, size.height), 1.1f)
                                    for (b in 1..3) {
                                        val bx = ((sec + b * beatSec) * pxPerSec).toFloat()
                                        drawLine(TlBeatLine, Offset(bx, 0f), Offset(bx, size.height), 0.7f)
                                    }
                                    sec += barSec
                                }

                                // Subtle vertical orange loop bounds
                                if (state.loopEnabled) {
                                    val lx = (state.loopStartSec * pxPerSec).toFloat()
                                    val rx = (state.loopEndSec * pxPerSec).toFloat()
                                    drawLine(TlOrange.copy(alpha = 0.30f), Offset(lx, 0f), Offset(lx, size.height), 1.dp.toPx())
                                    drawLine(TlOrange.copy(alpha = 0.30f), Offset(rx, 0f), Offset(rx, size.height), 1.dp.toPx())
                                }
                            }

                            // Track Clip Lanes
                            Column(modifier = Modifier.width(gridWidthDp)) {
                                state.tracks.forEach { track ->
                                    Box(
                                        modifier = Modifier
                                            .width(gridWidthDp)
                                            .height(rowHeight)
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
                                                            onDragStart = { s -> dragStartSec = (s.x / pxPerSec).toDouble().coerceAtLeast(0.0) }
                                                        ) { change, _ ->
                                                            change.consume()
                                                            val curSec = (change.position.x / pxPerSec).toDouble().coerceAtLeast(0.0)
                                                            onSetLoopRegion(
                                                                minOf(dragStartSec, curSec),
                                                                maxOf(dragStartSec, curSec).coerceAtLeast(minOf(dragStartSec, curSec) + 0.5)
                                                            )
                                                        }
                                                    }
                                                } else Modifier
                                            )
                                    ) {
                                        track.clips.forEach { clip ->
                                            GlowingOrangeClipBlock(
                                                clip = clip,
                                                isSelected = clip.id == state.selectedClipId,
                                                timelineTool = state.timelineTool,
                                                pxPerSec = pxPerSec,
                                                dpPerSec = dpPerSec,
                                                rowHeightPx = rowHeightPx,
                                                height = rowHeight - 4.dp,
                                                onSelect = { onSelectTrack(track.id); onSelectClip(clip.id) },
                                                onMoveDelta = { dSec, dTrack -> onMoveClipToTrack(clip.id, dSec, dTrack) },
                                                onFlexStretch = { newDur -> onFlexStretchClip(clip.id, newDur) },
                                                onTrimEdge = { isLeft, delta -> onTrimClipEdge(clip.id, isLeft, delta) },
                                                onFadeChange = { fIn, fOut -> onUpdateClipFadeForId(clip.id, fIn, fOut) }
                                            )
                                        }

                                        // Live Punch-In Recording Clip Region (glowing crimson waveform)
                                        val recTargetId = state.meters.recordingTrackId
                                            ?: state.tracks.firstOrNull { it.armed }?.id
                                            ?: state.selectedTrackId
                                        if (state.isRecording && track.id == recTargetId) {
                                            val recStart = if (state.meters.isActivelyRecording) state.meters.recordingStartSec else state.playheadSec
                                            val recDur = (state.playheadSec - recStart).coerceAtLeast(0.18)
                                            val recWidthDp = (dpPerSec * recDur.toFloat()).coerceAtLeast(32.dp)
                                            val liveBins = state.meters.recordingLivePeaks
                                            Box(
                                                modifier = Modifier
                                                    .offset(x = dpPerSec * recStart.toFloat(), y = 2.dp)
                                                    .width(recWidthDp)
                                                    .height(rowHeight - 4.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color(0x886E1616))
                                                    .border(1.2.dp, TlRed.copy(alpha = recPulseAlpha), RoundedCornerShape(6.dp))
                                                    .testTag("live_recording_region")
                                            ) {
                                                Canvas(modifier = Modifier.fillMaxSize()) {
                                                    if (liveBins.isNotEmpty()) {
                                                        drawGlowingOrangeWaveform(
                                                            peaks = liveBins,
                                                            w = size.width,
                                                            cy = size.height / 2f,
                                                            maxHalfH = size.height * 0.44f,
                                                            gain = 1f,
                                                            reversed = false,
                                                            glowColor = Color(0xFFFF4542),
                                                            barColor = Color(0xFFFF6B67),
                                                            coreColor = Color(0xFFFFD0CE)
                                                        )
                                                    } else {
                                                        drawLine(Color(0xFFFFB0B0), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 1.4.dp.toPx())
                                                    }
                                                }
                                                Row(
                                                    modifier = Modifier
                                                        .align(Alignment.TopStart)
                                                        .padding(start = 5.dp, top = 3.dp)
                                                        .clip(RoundedCornerShape(3.dp))
                                                        .background(Color(0xCC9E1C1C))
                                                        .padding(horizontal = 4.dp, vertical = 1.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Box(Modifier.size(4.5.dp).clip(CircleShape).background(Color.White.copy(alpha = recPulseAlpha)))
                                                    Text("REC ${String.format("%.1f", recDur)}s", color = Color.White, fontSize = 6.2.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                                }
                                            }
                                        }

                                        // Automation Envelope Curve (drawn cleanly when Plot / Automation is active)
                                        if (state.automationMode != AutomationMode.OFF || state.timelineTool == TimelineTool.DRAW_ENVELOPES) {
                                            val pts = if (state.automationMode == AutomationMode.PAN) track.panPoints else track.volumePoints
                                            val defaultVal = if (state.automationMode == AutomationMode.PAN) track.pan else track.volume
                                            val lineColor = if (state.automationMode == AutomationMode.PAN) AccentCyan else TlOrangeBright
                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                fun valToY(v: Float): Float {
                                                    val norm = if (state.automationMode == AutomationMode.PAN) ((v + 1f) / 2f).coerceIn(0f, 1f) else (v / 1.2f).coerceIn(0f, 1f)
                                                    return size.height * (1f - norm)
                                                }
                                                if (pts.isEmpty()) {
                                                    val y = valToY(defaultVal)
                                                    drawLine(lineColor.copy(alpha = 0.7f), Offset(0f, y), Offset(size.width, y), 1.4.dp.toPx())
                                                } else {
                                                    val sorted = pts.sortedBy { it.timeSec }
                                                    val path = Path().apply {
                                                        moveTo(0f, valToY(sorted.first().value))
                                                        sorted.forEach { lineTo((it.timeSec * pxPerSec).toFloat(), valToY(it.value)) }
                                                        lineTo(size.width, valToY(sorted.last().value))
                                                    }
                                                    drawPath(path, lineColor, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round))
                                                    sorted.forEach { pt ->
                                                        drawCircle(lineColor, 3.5.dp.toPx(), Offset((pt.timeSec * pxPerSec).toFloat(), valToY(pt.value)))
                                                        drawCircle(Color.White, 1.3.dp.toPx(), Offset((pt.timeSec * pxPerSec).toFloat(), valToY(pt.value)))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Signature Vivid Orange Vertical Playhead Line with safe translucent halo (no HWUI shadow layer)
                            val safePhSec = state.playheadSec.takeIf { it.isFinite() }?.coerceIn(0.0, timelineTotalSec) ?: 0.0
                            val phX = (dpPerSec * safePhSec.toFloat()).coerceIn(0.dp, gridWidthDp)
                            val phColor = if (state.isRecording) TlRed.copy(alpha = recPulseAlpha) else TlOrange
                            Box(
                                modifier = Modifier
                                    .offset(x = (phX - 2.dp).coerceAtLeast(0.dp))
                                    .width(5.6.dp)
                                    .height(totalH)
                                    .background(phColor.copy(alpha = 0.24f))
                            )
                            Box(
                                modifier = Modifier
                                    .offset(x = phX)
                                    .width(1.6.dp)
                                    .height(totalH)
                                    .background(phColor)
                            )
                        }
                    }
                }

                // Pinned bottom-left compact actions footer for selected track (Arm, FX, + Track, Mixer)
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .width(headerWidth)
                        .height(footerHeight)
                        .background(Color(0xFF1A1E24))
                        .border(0.6.dp, TlSeam)
                        .padding(horizontal = 4.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val selArmed = selectedTrack?.armed == true
                    val selFxCount = selectedTrack?.fx?.activeCount() ?: 0
                    Box(
                        modifier = Modifier
                            .weight(0.75f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (selArmed) TlRed else ModuleSurface)
                            .border(0.7.dp, if (selArmed) Color(0xFFFF7A76) else TlBorder, RoundedCornerShape(4.dp))
                            .clickable(enabled = selectedTrack != null) {
                                selectedTrack?.let { tr -> onUpdateTrack(tr.id) { it.copy(armed = !it.armed) } }
                            }
                            .testTag("arrange_arm_btn_selected"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "● R",
                            fontSize = 6.4.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selArmed) Color.White else TlRed,
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(0.8f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (selFxCount > 0) TlOrange.copy(alpha = 0.22f) else ModuleSurface)
                            .border(0.7.dp, if (selFxCount > 0) TlOrange else TlBorder, RoundedCornerShape(4.dp))
                            .clickable(enabled = selectedTrack != null) {
                                selectedTrack?.let { onOpenTrackFx(it.id) }
                            }
                            .testTag("arrange_fx_btn_selected"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (selFxCount > 0) "FX $selFxCount" else "FX",
                            fontSize = 6.4.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selFxCount > 0) TlOrangeBright else TextSecondary,
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(0.75f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF182A35))
                            .border(0.7.dp, AccentCyan.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                            .clickable(enabled = selectedTrack != null && selectedTrack.clips.isNotEmpty()) {
                                selectedTrack?.let { onBounceTrack(it.id) }
                            }
                            .testTag("arrange_freeze_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "FRZ",
                            fontSize = 6.2.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (selectedTrack != null && selectedTrack.clips.isNotEmpty()) AccentCyan else TextMuted,
                            maxLines = 1
                        )
                    }
                    Row(
                        modifier = Modifier
                            .weight(1.25f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF2D221B))
                            .border(0.7.dp, TlOrange.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                            .clickable(onClick = onAddTrack)
                            .testTag("add_track_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add Track", tint = TlOrangeBright, modifier = Modifier.size(10.dp))
                        Spacer(Modifier.width(1.dp))
                        Text("Track", fontSize = 6.4.sp, fontWeight = FontWeight.Bold, color = TlOrangeBright, maxLines = 1)
                    }
                    Row(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp))
                            .background(ModuleSurface)
                            .border(0.7.dp, TlBorder, RoundedCornerShape(4.dp))
                            .clickable(onClick = onOpenMixer)
                            .testTag("inline_channel_open_full_mixer"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text("Mixer", fontSize = 6.4.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, maxLines = 1)
                    }
                }
            }
        }

        // Rename Track Dialog
        renameTargetTrack?.let { target ->
            AlertDialog(
                onDismissRequest = { renameTargetTrack = null },
                containerColor = Color(0xFF1F242C),
                titleContentColor = AccentGoldBright,
                title = { Text("Rename Track", fontSize = 14.sp, fontWeight = FontWeight.Bold) },
                text = {
                    OutlinedTextField(
                        value = renameInput,
                        onValueChange = { if (it.length <= 20) renameInput = it },
                        singleLine = true,
                        label = { Text("Track name", fontSize = 11.sp) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentAmber,
                            unfocusedBorderColor = Color(0xFF4C5566),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("rename_track_input")
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        onRenameTrack(target.id, renameInput)
                        renameTargetTrack = null
                    }) {
                        Text("Save", color = AccentAmber, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { renameTargetTrack = null }) {
                        Text("Cancel", color = TextSecondary)
                    }
                }
            )
        }

        // Subtle Top-Right & Bottom-Right Zoom Magnifier Buttons matching reference photo
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = rulerHeight + 6.dp, end = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color(0xCC252A31))
                    .border(0.7.dp, TlBorder, CircleShape)
                    .clickable(onClick = onZoomIn)
                    .testTag("zoom_in_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.ZoomIn, contentDescription = "Zoom In", tint = TextSecondary, modifier = Modifier.size(13.dp))
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 6.dp, end = 6.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(Color(0xCC252A31))
                .border(0.7.dp, TlBorder, CircleShape)
                .clickable(onClick = onZoomOut)
                .testTag("zoom_out_btn"),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.ZoomOut, contentDescription = "Zoom Out", tint = TextSecondary, modifier = Modifier.size(13.dp))
        }

        // Clip Quick Action Bar (only shown when a clip is selected)
        if (selectedClip != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp, start = 160.dp, end = 36.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xEE1E2329))
                    .border(1.dp, TlOrange, RoundedCornerShape(6.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 3.dp)
                    .testTag("clip_quick_menu"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ClipActionChip("Gain", TlOrangeBright, "clip_btn_gain") { showClipGainSheet = true }
                ClipActionChip("Stretch", AccentCyan, "clip_btn_stretch") { onSetStretchMode(TimelineTool.FLEXTIME) }
                ClipActionChip("Norm", AccentGreen, "clip_btn_normalize", onNormalizeClip)
                ClipActionChip("Pitch", AccentCyan, "clip_btn_transpose") { showClipTransposeSheet = true }
                ClipActionChip("Fade", TlOrangeBright, "clip_btn_fade") { showClipFadeSheet = true }
                ClipActionChip("Denoise", AccentGreen, "clip_btn_denoise", onDenoiseClip)
                ClipActionChip("Rev", AccentViolet, "clip_btn_reverse", onReverseClip)
                ClipActionChip("Split", TextPrimary, "clip_btn_split", onSplitClip)
                ClipActionChip("Dup", TextPrimary, "clip_btn_dup", onDuplicateClip)
                ClipActionChip("Del", TlRed, "clip_btn_del", onDeleteClip)
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { onSelectClip(null) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextMuted, modifier = Modifier.size(12.dp))
                }
            }
        }

        // Optional Time Stretch Floating Panel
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
                    .padding(top = 30.dp)
            )
        }
    }

    // ── Studio Dialogs ──
    if (showSystemInfoDialog) {
        val infoText = remember(showSystemInfoDialog) { onGetSystemInfo() }
        AlertDialog(
            onDismissRequest = { showSystemInfoDialog = false },
            containerColor = StripSurface,
            titleContentColor = TlOrange,
            title = { Text("Audio Engine Diagnostics", fontSize = 14.sp, fontWeight = FontWeight.Bold) },
            text = { Text(infoText, color = TextPrimary, fontSize = 11.sp, lineHeight = 16.sp) },
            confirmButton = {
                TextButton(onClick = { showSystemInfoDialog = false }) { Text("Close", color = TlOrange, fontWeight = FontWeight.Bold) }
            }
        )
    }

    if (showClipGainSheet && selectedClip != null) {
        var tmpGain by remember(selectedClip.id) { mutableFloatStateOf(selectedClip.gain) }
        AlertDialog(
            onDismissRequest = { showClipGainSheet = false },
            containerColor = StripSurface,
            title = { Text("Clip Gain — ${selectedClip.name}", color = TlOrange, fontSize = 14.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${(tmpGain * 100).toInt()}%", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Slider(
                        value = tmpGain,
                        onValueChange = { tmpGain = it },
                        valueRange = 0f..2f,
                        colors = SliderDefaults.colors(thumbColor = TlOrange, activeTrackColor = TlOrange)
                    )
                }
            },
            confirmButton = { TextButton(onClick = { onUpdateClipGain(tmpGain); showClipGainSheet = false }) { Text("Apply", color = TlOrange) } },
            dismissButton = { TextButton(onClick = { showClipGainSheet = false }) { Text("Cancel", color = TextSecondary) } }
        )
    }

    if (showClipFadeSheet && selectedClip != null) {
        var fIn by remember(selectedClip.id) { mutableFloatStateOf(selectedClip.fadeInSec) }
        var fOut by remember(selectedClip.id) { mutableFloatStateOf(selectedClip.fadeOutSec) }
        AlertDialog(
            onDismissRequest = { showClipFadeSheet = false },
            containerColor = StripSurface,
            title = { Text("Clip Fade In / Out", color = TlOrange, fontSize = 14.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Fade In: ${String.format("%.2f", fIn)}s", color = TextPrimary, fontSize = 11.5.sp)
                    Slider(value = fIn, onValueChange = { fIn = it }, valueRange = 0f..3f, colors = SliderDefaults.colors(thumbColor = TlOrange, activeTrackColor = TlOrange))
                    Text("Fade Out: ${String.format("%.2f", fOut)}s", color = TextPrimary, fontSize = 11.5.sp)
                    Slider(value = fOut, onValueChange = { fOut = it }, valueRange = 0f..3f, colors = SliderDefaults.colors(thumbColor = TlOrange, activeTrackColor = TlOrange))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        listOf(
                            Triple("De-Click", 0.02f, 0.04f),
                            Triple("Soft", 0.15f, 0.20f),
                            Triple("Smooth", 0.50f, 0.65f),
                            Triple("Reset", 0f, 0f)
                        ).forEach { (lbl, iVal, oVal) ->
                            Text(
                                text = lbl,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1A1205),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(TlGold)
                                    .clickable { fIn = iVal; fOut = oVal }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = "Smooth All",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0A1B24),
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(AccentCyan)
                                .clickable {
                                    onAutoDeClickAll()
                                    showClipFadeSheet = false
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("fade_smooth_all_btn")
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { onUpdateClipFade(fIn, fOut); showClipFadeSheet = false }) { Text("Apply", color = TlOrange) } },
            dismissButton = { TextButton(onClick = { showClipFadeSheet = false }) { Text("Cancel", color = TextSecondary) } }
        )
    }

    if (showClipTransposeSheet && selectedClip != null) {
        var semi by remember(selectedClip.id) { mutableFloatStateOf(0f) }
        AlertDialog(
            onDismissRequest = { showClipTransposeSheet = false },
            containerColor = StripSurface,
            title = { Text("Pitch Shift Clip", color = AccentCyan, fontSize = 14.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val sInt = semi.roundToInt()
                    Text("${if (sInt > 0) "+$sInt" else "$sInt"} semitones", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Slider(value = semi, onValueChange = { semi = it }, valueRange = -12f..12f, steps = 23, colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = AccentCyan))
                }
            },
            confirmButton = { TextButton(onClick = { onTransposeClip(semi.roundToInt()); showClipTransposeSheet = false }) { Text("Apply", color = AccentCyan) } },
            dismissButton = { TextButton(onClick = { showClipTransposeSheet = false }) { Text("Cancel", color = TextSecondary) } }
        )
    }
}

@Composable
private fun TrackStatePill(
    label: String,
    active: Boolean,
    idleTextColor: Color = Color(0xFFB5BDC6),
    activeBg: Color,
    activeBorder: Color,
    activeText: Color,
    modifier: Modifier = Modifier,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(20.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) activeBg else Color(0xFF1F2329))
            .border(if (active) 1.2.dp else 0.8.dp, if (active) activeBorder else Color(0xFF3E4550), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 7.sp,
            lineHeight = 8.sp,
            letterSpacing = 0.2.sp,
            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            style = androidx.compose.ui.text.TextStyle(
                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
            ),
            color = if (active) activeText else idleTextColor,
            maxLines = 1
        )
    }
}

/**
 * Custom slim channel volume slider matching the user's reference photo:
 * thin dark recessed rail with a crisp pure-white circular thumb — zero Material3 clipping.
 */
@Composable
private fun ChannelSlimVolumeSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentCallback by rememberUpdatedState(onValueChange)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val norm = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .pointerInput(valueRange) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    currentCallback(valueRange.start + frac * span)
                }
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    currentCallback(valueRange.start + frac * span)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val r = 4.2.dp.toPx()
            val trackStart = r
            val trackEnd = (size.width - r).coerceAtLeast(r + 1f)
            val thumbX = trackStart + norm * (trackEnd - trackStart)

            // Recessed dark track rail
            drawLine(
                color = Color(0xFF121519),
                start = Offset(trackStart, cy),
                end = Offset(trackEnd, cy),
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Subtle warm active segment up to thumb
            drawLine(
                color = Color(0xFF5D6672),
                start = Offset(trackStart, cy),
                end = Offset(thumbX, cy),
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Crisp pure white circular thumb with faint shadow
            drawCircle(
                color = Color(0x55000000),
                radius = r + 0.9.dp.toPx(),
                center = Offset(thumbX, cy + 0.7.dp.toPx())
            )
            drawCircle(
                color = Color(0xFFF6F7F9),
                radius = r,
                center = Offset(thumbX, cy)
            )
        }
    }
}

private fun resolveTrackIconTint(track: StudioTrack, isSelected: Boolean): Color {
    val lower = track.name.lowercase()
    return when {
        track.role == TrackRole.LEAD_VOCAL || track.role == TrackRole.BACK_VOCAL ||
            track.role == TrackRole.ADLIBS || track.role == TrackRole.CHORUS ||
            lower.contains("vox") || lower.contains("vocal") || lower.contains("mic") ->
            Color(0xFFF5882B)
        track.role == TrackRole.DRUMS || track.role == TrackRole.INSTRUMENT ||
            lower.contains("beat") || lower.contains("drum") ->
            Color(0xFFEB9B4C)
        track.role == TrackRole.BASS || lower.contains("bass") || lower.contains("808") ->
            Color(0xFFD9722E)
        lower.contains("key") || lower.contains("piano") ->
            Color(0xFFDDE3EA)
        isSelected -> TlOrangeBright
        else -> Color(0xFFD5DCE4)
    }
}

@Composable
private fun ClipActionChip(label: String, tint: Color, tag: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(21.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(ModuleSurface)
            .border(0.7.dp, TlBorder, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = tint, maxLines = 1)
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
            .width(232.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xF520252C))
            .border(1.dp, TlOrange.copy(alpha = 0.72f), RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("time_stretch_panel"),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Text("Time Stretch (Optional)", color = TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Center))
            Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextSecondary, modifier = Modifier.align(Alignment.CenterEnd).size(18.dp).clickable(onClick = onDismiss))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            StretchModeBtn("MANUAL", isManualActive, "stretch_btn_manual", Modifier.weight(1f), onSelectManual)
            StretchModeBtn("AUTO", false, "stretch_btn_auto", Modifier.weight(1f), onAutoStretch)
            StretchModeBtn("RESET", false, "stretch_btn_reset", Modifier.weight(1f), onResetStretch)
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Mode:", fontSize = 10.sp, color = TextSecondary)
            Box(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(LcdScreenBg)
                        .border(0.8.dp, TlBorder, RoundedCornerShape(4.dp))
                        .clickable { algoExpanded = true }
                        .padding(horizontal = 7.dp)
                        .testTag("stretch_algo_dropdown"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(selectedAlgo.label, fontSize = 10.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
                    Text("▾", fontSize = 10.sp, color = TextSecondary)
                }
                DropdownMenu(
                    expanded = algoExpanded,
                    onDismissRequest = { algoExpanded = false },
                    modifier = Modifier.background(StripSurface)
                ) {
                    StretchAlgorithm.entries.forEach { algo ->
                        DropdownMenuItem(
                            text = { Text(algo.label, color = if (algo == selectedAlgo) TlOrange else TextPrimary, fontSize = 10.5.sp) },
                            onClick = { algoExpanded = false; onSelectAlgorithm(algo) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StretchModeBtn(label: String, active: Boolean, tag: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(28.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) TlOrange else ModuleSurface)
            .border(0.8.dp, if (active) TlOrangeBright else TlBorder, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 7.8.sp, fontWeight = FontWeight.ExtraBold, color = if (active) Color.White else TextPrimary)
    }
}
