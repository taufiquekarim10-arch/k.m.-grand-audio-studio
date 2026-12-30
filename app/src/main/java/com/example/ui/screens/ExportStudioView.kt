package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.ExportFormat
import com.example.audio.ExportQuality
import com.example.audio.StudioUiState
import com.example.audio.WavCodec
import com.example.ui.components.EmeraldMarbleSurface
import com.example.ui.components.GoldBorderBrush
import com.example.ui.components.GoldButtonBrush
import com.example.ui.theme.*
import kotlin.math.abs
import kotlin.math.max

/**
 * Emerald Luxury Edition Master Export Studio matching the user's exact layout:
 * - Left: Grand Piano framed artwork, project title, scrubbable emerald-gold waveform, stats
 * - Right: Project name input, 3 Format cards (WAV/MP3/M4A), 3 side-by-side Quality cards,
 *   summary bar, big brushed-gold EXPORT NOW button + Cancel + top-right Share pill.
 */
@Composable
fun ExportStudioView(
    state: StudioUiState,
    mp3Supported: Boolean,
    onExport: (fileName: String, format: ExportFormat, quality: ExportQuality) -> Unit,
    onShare: (fileName: String, format: ExportFormat, quality: ExportQuality) -> Unit,
    onExportStems: (baseName: String, format: ExportFormat, quality: ExportQuality) -> Unit = { _, _, _ -> },
    onTogglePlay: () -> Unit = {},
    onSeek: (Double) -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    var projectTitle by remember(state.currentProjectName) {
        mutableStateOf(state.currentProjectName.ifBlank { "My Classic Song" })
    }
    var selectedFormat by remember { mutableStateOf(ExportFormat.WAV) }
    var selectedQuality by remember { mutableStateOf(ExportQuality.GRAND_PRO) }
    var previewFrac by remember { mutableFloatStateOf(0.32f) }

    val totalDurationSec = remember(state.tracks) {
        (state.tracks.flatMap { it.clips }.maxOfOrNull { it.endSec } ?: 8.0).coerceIn(2.0, 180.0)
    }
    LaunchedEffect(state.playheadSec, state.isPlaying, totalDurationSec) {
        if (state.isPlaying) {
            previewFrac = (state.playheadSec / totalDurationSec).toFloat().coerceIn(0f, 1f)
        }
    }
    val previewPeaks = remember(state.tracks, totalDurationSec) {
        buildMixPreviewPeaks(state, totalDurationSec, bins = 56)
    }
    val estBytes = remember(totalDurationSec, selectedFormat, selectedQuality) {
        WavCodec.estimateExportSizeBytes(totalDurationSec + 1.2, selectedFormat, selectedQuality)
    }
    val estSizeLabel = remember(estBytes) {
        val mb = estBytes / (1024.0 * 1024.0)
        if (mb >= 1.0) String.format("%.1f MB", mb) else String.format("%.0f KB", estBytes / 1024.0)
    }

    val safeFileName = remember(projectTitle) {
        projectTitle.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "best_classic_master" }
    }
    val canExport = selectedFormat != ExportFormat.MP3 || mp3Supported

    EmeraldMarbleSurface(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .border(1.dp, GoldBorderBrush, RoundedCornerShape(0.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Header: [X] EXPORT (BEST CLASSIC MUSIC PRO)   [Share]
            Row(
                modifier = Modifier.fillMaxWidth().height(42.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1B212E))
                            .border(1.2.dp, GoldBorderBrush, CircleShape)
                            .clickable(onClick = onClose)
                            .testTag("export_close_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Export", tint = AccentGoldBright, modifier = Modifier.size(18.dp))
                    }
                    Column {
                        Text(
                            text = "EXPORT",
                            fontFamily = PlayfairDisplayFont,
                            color = AccentGoldBright,
                            fontSize = 20.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp
                        )
                        Text(
                            text = "BEST CLASSIC MUSIC PRO",
                            fontFamily = SpaceGroteskFont,
                            color = AccentAmber.copy(alpha = 0.85f),
                            fontSize = 7.2.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF1B212E))
                        .border(1.dp, if (canExport) GoldBorderBrush else SolidColor(Color(0xFF39445C)), RoundedCornerShape(50))
                        .clickable(enabled = canExport && !state.isExporting) {
                            onShare("${safeFileName}_master.${selectedFormat.ext}", selectedFormat, selectedQuality)
                        }
                        .padding(horizontal = 14.dp)
                        .testTag("export_share_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        Icons.Filled.Share,
                        contentDescription = "Share Master",
                        tint = if (canExport) AccentGoldBright else TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Share",
                        color = if (canExport) AccentGoldBright else TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Main 2-Column Landscape Body
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // LEFT: Framed Grand Piano Album Art + Title + Waveform Scrubber + Footer Stats
                Column(
                    modifier = Modifier
                        .weight(0.39f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF1B2230), Color(0xFF11151E))))
                        .border(1.3.dp, GoldBorderBrush, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f, matchHeightConstraintsFirst = true)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.4.dp, GoldBorderBrush, RoundedCornerShape(8.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.export_piano_art),
                            contentDescription = "Classic Piano Cover Art",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Text(
                        text = projectTitle.ifBlank { "My Classic Song" },
                        fontFamily = PlayfairDisplayFont,
                        color = AccentGoldBright,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Waveform scrubber with round gold play dot
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .border(1.dp, if (state.isPlaying) AccentGreen else AccentAmber, CircleShape)
                                .background(if (state.isPlaying) Color(0xFF133A29) else Color(0xFF272D33))
                                .clickable(onClick = onTogglePlay)
                                .testTag("export_preview_play_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (state.isPlaying) "Pause Preview" else "Play Preview",
                                tint = if (state.isPlaying) AccentGreen else AccentGoldBright,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Canvas(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .pointerInput(totalDurationSec) {
                                    detectTapGestures { pos ->
                                        val f = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        previewFrac = f
                                        onSeek(f * totalDurationSec)
                                    }
                                }
                                .pointerInput(totalDurationSec) {
                                    detectHorizontalDragGestures { change, _ ->
                                        change.consume()
                                        val f = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        previewFrac = f
                                        onSeek(f * totalDurationSec)
                                    }
                                }
                        ) {
                            val w = size.width
                            val h = size.height
                            val cy = h / 2f
                            val step = w / previewPeaks.size.coerceAtLeast(1)
                            val barW = (step * 0.56f).coerceAtLeast(2f)
                            val scrubX = previewFrac * w
                            previewPeaks.forEachIndexed { idx, amp ->
                                val x = idx * step + (step - barW) * 0.5f
                                val barH = amp.coerceIn(0.10f, 1f) * h * 0.90f
                                val passed = x <= scrubX
                                drawRoundRect(
                                    color = if (passed) AccentGreen else AccentAmber.copy(alpha = 0.52f),
                                    topLeft = Offset(x, cy - barH / 2f),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                )
                            }
                            drawCircle(AccentGoldBright, radius = 3.5.dp.toPx(), center = Offset(scrubX, cy))
                        }
                    }

                    // Bottom 3-stat strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.6.dp, BevelBorder.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                            .background(Color(0xFF041D17), RoundedCornerShape(6.dp))
                            .padding(vertical = 5.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExportStat(Icons.Filled.Schedule, "Duration", formatMmSs(totalDurationSec))
                        Box(Modifier.width(0.8.dp).height(20.dp).background(BevelBorder.copy(alpha = 0.35f)))
                        ExportStat(
                            Icons.Filled.GraphicEq,
                            "Quality",
                            if (selectedFormat == ExportFormat.WAV) "${selectedQuality.sampleRate / 1000.0} kHz"
                            else "${selectedQuality.bitRate / 1000} kbps"
                        )
                        Box(Modifier.width(0.8.dp).height(20.dp).background(BevelBorder.copy(alpha = 0.35f)))
                        ExportStat(Icons.Filled.Headphones, "Stereo", "Stereo")
                    }

                    // Live Master Headroom & Loudness Readiness Strip
                    val estPeakDb = remember(previewPeaks, state.master.limiterCeilingDb) {
                        val rawMax = previewPeaks.maxOrNull() ?: 0f
                        if (rawMax <= 0.001f) -60f else (20.0 * kotlin.math.log10(rawMax.toDouble())).toFloat().coerceAtMost(state.master.limiterCeilingDb)
                    }
                    val estLufs = remember(previewPeaks, state.master.gain) {
                        val rms = kotlin.math.sqrt(previewPeaks.map { (it * state.master.gain) * (it * state.master.gain) }.average().coerceAtLeast(1e-6)).toFloat()
                        (20.0 * kotlin.math.log10(rms.toDouble())).toFloat().coerceIn(-48f, -6f)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF0A1F1A))
                            .border(0.7.dp, AccentGreen.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = String.format("LOUDNESS %.1f LUFS", estLufs),
                            fontFamily = JetBrainsMonoFont,
                            fontSize = 6.8.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentGreen
                        )
                        Text(
                            text = String.format("CEIL %.1f dB", state.master.limiterCeilingDb),
                            fontFamily = JetBrainsMonoFont,
                            fontSize = 6.8.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (estPeakDb > -0.2f) AccentRed else AccentGoldBright
                        )
                    }
                }

                // RIGHT: PROJECT NAME + FORMAT CARDS + 3-COLUMN QUALITY CARDS + SUMMARY + EXPORT NOW
                Column(
                    modifier = Modifier
                        .weight(0.61f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "— PROJECT NAME —",
                        fontFamily = SpaceGroteskFont,
                        color = AccentAmber,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF272D33))
                            .border(1.dp, GoldBorderBrush, RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BasicTextField(
                            value = projectTitle,
                            onValueChange = { projectTitle = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = AccentGoldBright,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlayfairDisplayFont
                            ),
                            cursorBrush = SolidColor(AccentGoldBright),
                            modifier = Modifier.weight(1f).testTag("export_project_name_input")
                        )
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = "Edit Name",
                            tint = AccentAmber,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // FORMAT (3 Gold/Emerald Cards)
                    Text(
                        "♫ FORMAT",
                        fontFamily = SpaceGroteskFont,
                        color = AccentAmber,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExportFormatLuxuryCard(
                            title = "WAV",
                            subtitle = "Lossless • Uncompressed",
                            selected = selectedFormat == ExportFormat.WAV,
                            enabled = true,
                            modifier = Modifier.weight(1f).testTag("export_fmt_wav")
                        ) { selectedFormat = ExportFormat.WAV }

                        ExportFormatLuxuryCard(
                            title = "MP3",
                            subtitle = if (mp3Supported) "Compressed • Smaller" else "Not supported",
                            selected = selectedFormat == ExportFormat.MP3,
                            enabled = mp3Supported,
                            modifier = Modifier.weight(1f).testTag("export_fmt_mp3")
                        ) { selectedFormat = ExportFormat.MP3 }

                        ExportFormatLuxuryCard(
                            title = "M4A",
                            subtitle = "AAC • High Efficiency",
                            selected = selectedFormat == ExportFormat.M4A,
                            enabled = true,
                            modifier = Modifier.weight(1f).testTag("export_fmt_m4a")
                        ) { selectedFormat = ExportFormat.M4A }
                    }

                    // QUALITY (3 Side-by-Side Cards with Crown on GRAND PRO QUALITY!)
                    Text(
                        "◇ QUALITY",
                        fontFamily = SpaceGroteskFont,
                        color = AccentAmber,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExportQuality.entries.forEach { q ->
                            val isSel = selectedQuality == q
                            val isPro = q == ExportQuality.GRAND_PRO
                            val rateText = if (selectedFormat == ExportFormat.WAV) "${q.sampleRate / 1000.0} kHz" else "${q.bitRate / 1000} kbps"
                            val subText = if (selectedFormat == ExportFormat.WAV) "${q.bitDepth}-bit • ${q.tierBadge}" else q.tierBadge
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(74.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSel) GoldButtonBrush else Brush.verticalGradient(listOf(Color(0xFF3B4249), Color(0xFF2C3238))))
                                    .border(
                                        width = if (isSel) 1.5.dp else 0.9.dp,
                                        color = if (isSel) Color(0xFFFFF0C2) else BevelBorder.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { selectedQuality = q }
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                                    .testTag("export_quality_${q.name.lowercase()}")
                            ) {
                                // Check ring top-right
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(15.dp)
                                        .clip(CircleShape)
                                        .background(if (isSel) Color(0xFF1B1508) else Color.Transparent)
                                        .border(1.dp, if (isSel) Color(0xFF1B1508) else BevelBorder.copy(alpha = 0.55f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSel) {
                                        Icon(Icons.Filled.Check, contentDescription = null, tint = AccentGoldBright, modifier = Modifier.size(10.dp))
                                    }
                                }
                                Column(
                                    modifier = Modifier.align(Alignment.Center),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPro) Icons.Filled.WorkspacePremium else if (q == ExportQuality.GRAND) Icons.Filled.GraphicEq else Icons.Filled.Equalizer,
                                        contentDescription = null,
                                        tint = if (isSel) Color(0xFF1E1607) else AccentAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = q.title.uppercase(),
                                        color = if (isSel) Color(0xFF1E1607) else AccentGoldBright,
                                        fontSize = 7.8.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = rateText,
                                        color = if (isSel) Color(0xFF33260C) else TextPrimary,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = subText,
                                        color = if (isSel) Color(0xFF473612) else TextMuted,
                                        fontSize = 7.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Info Summary Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF272D33))
                            .border(0.9.dp, BevelBorder.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Duration", fontSize = 7.5.sp, color = TextMuted)
                            Text(formatMmSs(totalDurationSec), fontSize = 11.5.sp, color = AccentGoldBright, fontWeight = FontWeight.Bold)
                        }
                        Box(Modifier.width(0.8.dp).height(24.dp).background(BevelBorder.copy(alpha = 0.35f)))
                        Column {
                            Text("Size", fontSize = 7.5.sp, color = TextMuted)
                            Text(estSizeLabel, fontSize = 11.5.sp, color = AccentGoldBright, fontWeight = FontWeight.Bold)
                        }
                        Box(Modifier.width(0.8.dp).height(24.dp).background(BevelBorder.copy(alpha = 0.35f)))
                        Text(
                            text = "${selectedFormat.label} • ${selectedQuality.sampleRate / 1000.0} kHz • Stereo",
                            fontSize = 9.5.sp,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Action Row: big gold EXPORT NOW + Cancel
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (canExport) GoldButtonBrush else SolidColor(Color(0xFF363D45)))
                                .border(1.2.dp, if (canExport) Color(0xFFFFF0C2) else Color(0xFF3A455C), RoundedCornerShape(50))
                                .clickable(enabled = canExport && !state.isExporting) {
                                    onExport(
                                        "${safeFileName}_master.${selectedFormat.ext}",
                                        selectedFormat,
                                        selectedQuality
                                    )
                                }
                                .testTag("export_now_btn"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (state.isExporting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color(0xFF1A1408),
                                    strokeWidth = 2.2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("RENDERING...", color = Color(0xFF1A1408), fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                            } else {
                                Icon(Icons.Filled.Download, contentDescription = null, tint = Color(0xFF1A1408), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "EXPORT NOW",
                                    fontFamily = PlayfairDisplayFont,
                                    color = Color(0xFF1A1408),
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.6.sp
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .height(42.dp)
                                .width(84.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF1E2936))
                                .border(1.dp, if (canExport) AccentCyan.copy(alpha = 0.8f) else BevelBorder.copy(alpha = 0.4f), RoundedCornerShape(50))
                                .clickable(enabled = canExport && !state.isExporting) {
                                    onExportStems(safeFileName, selectedFormat, selectedQuality)
                                }
                                .testTag("export_stems_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Icon(Icons.Filled.Layers, contentDescription = "Export Stems", tint = AccentCyan, modifier = Modifier.size(14.dp))
                                Text("STEMS", color = AccentCyan, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .height(42.dp)
                                .width(78.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF272D33))
                                .border(1.dp, BevelBorder.copy(alpha = 0.65f), RoundedCornerShape(50))
                                .clickable(onClick = onClose)
                                .testTag("export_cancel_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Cancel", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportFormatLuxuryCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(62.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    !enabled -> SolidColor(Color(0xFF2C3238))
                    selected -> GoldButtonBrush
                    else -> Brush.verticalGradient(listOf(Color(0xFF3B4249), Color(0xFF2C3238)))
                }
            )
            .border(
                width = if (selected) 1.5.dp else 0.9.dp,
                color = when {
                    !enabled -> Color(0xFF2E374B)
                    selected -> Color(0xFFFFF0C2)
                    else -> BevelBorder.copy(alpha = 0.5f)
                },
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(6.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(15.dp)
                .clip(CircleShape)
                .background(if (selected) Color(0xFF1B1508) else Color.Transparent)
                .border(1.dp, if (selected) Color(0xFF1B1508) else BevelBorder.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = AccentGoldBright, modifier = Modifier.size(10.dp))
            }
        }
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = if (title == "WAV") Icons.Filled.GraphicEq else Icons.Filled.AudioFile,
                contentDescription = null,
                tint = when {
                    !enabled -> TextMuted.copy(alpha = 0.4f)
                    selected -> Color(0xFF1A1408)
                    else -> AccentAmber
                },
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                color = when {
                    !enabled -> TextMuted.copy(alpha = 0.45f)
                    selected -> Color(0xFF1A1408)
                    else -> AccentGoldBright
                },
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = subtitle,
                color = when {
                    !enabled -> AccentRed.copy(alpha = 0.65f)
                    selected -> Color(0xFF3E2E0E)
                    else -> TextMuted
                },
                fontSize = 6.8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExportStat(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Icon(icon, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(12.dp))
        Column {
            Text(label, fontSize = 6.5.sp, color = TextMuted)
            Text(value, fontSize = 8.5.sp, color = AccentGoldBright, fontWeight = FontWeight.Bold)
        }
    }
}

private fun formatMmSs(sec: Double): String {
    val s = sec.toInt().coerceAtLeast(0)
    return String.format("%02d:%02d", s / 60, s % 60)
}

private fun buildMixPreviewPeaks(state: StudioUiState, totalSec: Double, bins: Int): FloatArray {
    val out = FloatArray(bins)
    val audible = state.tracks.filter { !it.muted }
    if (audible.isEmpty() || totalSec <= 0.1) {
        for (i in 0 until bins) out[i] = 0.18f + 0.55f * kotlin.math.abs(kotlin.math.sin(i * 0.45)).toFloat()
        return out
    }
    for (tr in audible) {
        for (clip in tr.clips) {
            if (clip.peaks.isEmpty() || clip.durationSec <= 0.01) continue
            val startBin = ((clip.startSec / totalSec) * bins).toInt().coerceIn(0, bins - 1)
            val endBin = ((clip.endSec / totalSec) * bins).toInt().coerceIn(startBin, bins - 1)
            val span = max(1, endBin - startBin + 1)
            for (b in startBin..endBin) {
                val frac = (b - startBin).toFloat() / span.toFloat()
                val pIdx = (frac * (clip.peaks.size - 1)).toInt().coerceIn(0, clip.peaks.lastIndex)
                val v = abs(clip.peaks[pIdx]) * tr.volume.coerceIn(0f, 1.1f) * clip.gain.coerceIn(0f, 1.6f)
                out[b] = max(out[b], v)
            }
        }
    }
    val maxPeak = out.maxOrNull()?.coerceAtLeast(0.05f) ?: 1f
    for (i in 0 until bins) {
        out[i] = (out[i] / maxPeak).coerceIn(0.10f, 1f)
    }
    return out
}
