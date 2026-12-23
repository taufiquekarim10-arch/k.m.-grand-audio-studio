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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Share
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
import com.example.ui.theme.*
import kotlin.math.abs
import kotlin.math.max

/**
 * Full-screen Luxury Midnight-Navy & Brushed-Gold Master Export Studio screen.
 * Every format (WAV 16/24/32-bit float, M4A AAC 192/256/320kbps, native MP3 if supported)
 * and sample-rate tier (44.1 / 48 / 96 kHz) maps directly to real DSP resampling & encoding.
 */
@Composable
fun ExportStudioView(
    state: StudioUiState,
    mp3Supported: Boolean,
    onExport: (fileName: String, format: ExportFormat, quality: ExportQuality) -> Unit,
    onShare: (fileName: String, format: ExportFormat, quality: ExportQuality) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    var projectTitle by remember(state.currentProjectName) {
        mutableStateOf(state.currentProjectName.ifBlank { "My Master Session" })
    }
    var selectedFormat by remember { mutableStateOf(ExportFormat.WAV) }
    var selectedQuality by remember { mutableStateOf(ExportQuality.GRAND) }
    var previewFrac by remember { mutableFloatStateOf(0.32f) }

    val totalDurationSec = remember(state.tracks) {
        (state.tracks.flatMap { it.clips }.maxOfOrNull { it.endSec } ?: 8.0).coerceIn(2.0, 180.0)
    }
    val previewPeaks = remember(state.tracks, totalDurationSec) {
        buildMixPreviewPeaks(state, totalDurationSec, bins = 64)
    }
    val estBytes = remember(totalDurationSec, selectedFormat, selectedQuality) {
        WavCodec.estimateExportSizeBytes(totalDurationSec + 1.2, selectedFormat, selectedQuality)
    }
    val estSizeLabel = remember(estBytes) {
        val mb = estBytes / (1024.0 * 1024.0)
        if (mb >= 1.0) String.format("%.1f MB", mb) else String.format("%.0f KB", estBytes / 1024.0)
    }

    val goldBrush = Brush.horizontalGradient(
        listOf(Color(0xFFC89B4D), Color(0xFFF3D496), Color(0xFFC89B4D))
    )

    val safeFileName = remember(projectTitle) {
        projectTitle.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "best_classic_master" }
    }

    val canExport = selectedFormat != ExportFormat.MP3 || mp3Supported

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A0F1D), Color(0xFF0E1526), Color(0xFF080C17))
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header Bar: [X]   EXPORT   [Share]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(Color(0xFF0C1222))
                    .border(width = 0.8.dp, color = Color(0xFF26324E))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF151E33))
                        .border(1.dp, Color(0xFF334266), CircleShape)
                        .clickable(onClick = onClose)
                        .testTag("export_close_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Export", tint = TextPrimary, modifier = Modifier.size(18.dp))
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "EXPORT",
                        color = AccentGoldBright,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 3.sp
                    )
                    Text(
                        text = "MASTER STUDIO BOUNCE",
                        color = Color(0xFF8EA1C7),
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    )
                }

                Row(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF151E33))
                        .border(1.dp, if (canExport) AccentAmber.copy(alpha = 0.7f) else Color(0xFF2D3852), RoundedCornerShape(8.dp))
                        .clickable(enabled = canExport && !state.isExporting) {
                            onShare("${safeFileName}_master.${selectedFormat.ext}", selectedFormat, selectedQuality)
                        }
                        .padding(horizontal = 12.dp)
                        .testTag("export_share_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        Icons.Filled.Share,
                        contentDescription = "Share Master",
                        tint = if (canExport) AccentGoldBright else TextMuted,
                        modifier = Modifier.size(15.dp)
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
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // LEFT COLUMN: PREVIEW CARD (Artwork + Title + Live Waveform Scrubber + Stats)
                Column(
                    modifier = Modifier
                        .weight(0.46f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF10182B))
                        .border(1.dp, Color(0xFF2A3958), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "PREVIEW",
                            color = AccentAmber,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF1B2844))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${selectedFormat.label} • ${selectedQuality.tierBadge.uppercase()}",
                                color = Color(0xFF9AC5FF),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Artwork + Project Name Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.splash_vinyl_hero),
                            contentDescription = "Session Artwork",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.2.dp, AccentAmber.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = projectTitle.ifBlank { "Untitled Session" },
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${state.tracks.size} Channels • ${state.bpm} BPM • ${state.activeMasterProfile.label}",
                                color = Color(0xFF8EA1C7),
                                fontSize = 10.sp,
                                maxLines = 1
                            )
                        }
                    }

                    // Scrubbable Live Gold/Blue Waveform Preview
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0A101E))
                            .border(0.9.dp, Color(0xFF23304C), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Canvas(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .pointerInput(Unit) {
                                    detectTapGestures { pos ->
                                        previewFrac = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    }
                                }
                                .pointerInput(Unit) {
                                    detectHorizontalDragGestures { change, _ ->
                                        change.consume()
                                        previewFrac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    }
                                }
                        ) {
                            val w = size.width
                            val h = size.height
                            val cy = h / 2f
                            val step = w / previewPeaks.size.coerceAtLeast(1)
                            val barW = (step * 0.62f).coerceAtLeast(2f)
                            val scrubX = previewFrac * w

                            previewPeaks.forEachIndexed { idx, amp ->
                                val x = idx * step + (step - barW) * 0.5f
                                val barH = (amp.coerceIn(0.06f, 1f) * h * 0.86f)
                                val passed = x <= scrubX
                                drawRoundRect(
                                    color = if (passed) AccentGoldBright else Color(0xFF3E6DA8),
                                    topLeft = Offset(x, cy - barH / 2f),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                )
                            }
                            drawLine(Color.White, Offset(scrubX, 0f), Offset(scrubX, h), strokeWidth = 2.dp.toPx())
                            drawCircle(AccentGoldBright, radius = 4.dp.toPx(), center = Offset(scrubX, 4.dp.toPx()))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(formatMmSs(previewFrac * totalDurationSec), color = AccentGoldBright, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(formatMmSs(totalDurationSec), color = Color(0xFF8EA1C7), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Bottom Stats Strip (DURATION | QUALITY | STEREO)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF0C1324))
                            .border(0.8.dp, Color(0xFF23304C), RoundedCornerShape(8.dp))
                            .padding(vertical = 7.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        PreviewStat("DURATION", formatMmSs(totalDurationSec), AccentGoldBright)
                        Box(Modifier.width(1.dp).height(24.dp).background(Color(0xFF263350)))
                        PreviewStat(
                            "QUALITY",
                            if (selectedFormat == ExportFormat.WAV) "${selectedQuality.sampleRate / 1000.0}k / ${selectedQuality.bitDepth}b"
                            else "${selectedQuality.bitRate / 1000} kbps",
                            Color(0xFF7CB4FF)
                        )
                        Box(Modifier.width(1.dp).height(24.dp).background(Color(0xFF263350)))
                        PreviewStat("CHANNELS", "STEREO", AccentGreen)
                    }
                }

                // RIGHT COLUMN: PROJECT NAME + FORMAT CARDS + QUALITY CARDS + SUMMARY + EXPORT NOW
                Column(
                    modifier = Modifier
                        .weight(0.54f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Editable PROJECT NAME
                    Text("PROJECT NAME", color = Color(0xFF8EA1C7), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF10182B))
                            .border(1.dp, Color(0xFF2F4064), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        BasicTextField(
                            value = projectTitle,
                            onValueChange = { projectTitle = it },
                            singleLine = true,
                            textStyle = TextStyle(color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                            cursorBrush = SolidColor(AccentGoldBright),
                            modifier = Modifier.fillMaxWidth().testTag("export_project_name_input")
                        )
                    }

                    // FORMAT Selector (3 Cards)
                    Text("FORMAT", color = Color(0xFF8EA1C7), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExportFormatCard(
                            title = "WAV",
                            subtitle = "LOSSLESS",
                            selected = selectedFormat == ExportFormat.WAV,
                            enabled = true,
                            modifier = Modifier.weight(1f).testTag("export_fmt_wav")
                        ) { selectedFormat = ExportFormat.WAV }

                        ExportFormatCard(
                            title = "MP3",
                            subtitle = if (mp3Supported) "COMPRESSED" else "UNSUPPORTED",
                            selected = selectedFormat == ExportFormat.MP3,
                            enabled = mp3Supported,
                            modifier = Modifier.weight(1f).testTag("export_fmt_mp3")
                        ) { selectedFormat = ExportFormat.MP3 }

                        ExportFormatCard(
                            title = "M4A",
                            subtitle = "AAC",
                            selected = selectedFormat == ExportFormat.M4A,
                            enabled = true,
                            modifier = Modifier.weight(1f).testTag("export_fmt_m4a")
                        ) { selectedFormat = ExportFormat.M4A }
                    }
                    if (!mp3Supported) {
                        Text(
                            text = "Note: This Android device has no native MP3 encoder — use WAV (lossless) or M4A (AAC).",
                            color = AccentAmber,
                            fontSize = 8.5.sp
                        )
                    }

                    // QUALITY Selector (3 Real Encoding Tiers)
                    Text("QUALITY", color = Color(0xFF8EA1C7), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExportQuality.entries.forEach { q ->
                            val isSel = selectedQuality == q
                            val spec = if (selectedFormat == ExportFormat.WAV) {
                                q.specLabel
                            } else {
                                val cappedSr = if (q.sampleRate > 48000) "48 kHz" else "${q.sampleRate / 1000.0} kHz"
                                "$cappedSr / ${q.bitRate / 1000} kbps"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (isSel) Color(0xFF212B42) else Color(0xFF10182B))
                                    .border(
                                        width = if (isSel) 1.5.dp else 0.9.dp,
                                        color = if (isSel) AccentGoldBright else Color(0xFF283550),
                                        shape = RoundedCornerShape(9.dp)
                                    )
                                    .clickable { selectedQuality = q }
                                    .padding(horizontal = 12.dp)
                                    .testTag("export_quality_${q.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .border(1.5.dp, if (isSel) AccentGoldBright else Color(0xFF56688D), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSel) {
                                            Box(Modifier.size(8.dp).clip(CircleShape).background(AccentGoldBright))
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = q.title,
                                            color = if (isSel) AccentGoldBright else TextPrimary,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(text = spec, color = Color(0xFF8EA1C7), fontSize = 8.5.sp)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isSel) AccentAmber.copy(alpha = 0.22f) else Color(0xFF1A2540))
                                        .border(0.8.dp, if (isSel) AccentGoldBright else Color(0xFF334466), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = q.tierBadge,
                                        color = if (isSel) AccentGoldBright else Color(0xFF9FB2D6),
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Live Summary Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF0D1426))
                            .border(0.8.dp, Color(0xFF25324E), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SummaryChip("Duration", formatMmSs(totalDurationSec))
                        SummaryChip("Est. Size", estSizeLabel)
                        SummaryChip("Format", ".${selectedFormat.ext.uppercase()} Stereo")
                    }

                    // EXPORT NOW -> + Cancel
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .height(44.dp)
                                .width(84.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF141D32))
                                .border(1.dp, Color(0xFF2D3C5C), RoundedCornerShape(10.dp))
                                .clickable(onClick = onClose)
                                .testTag("export_cancel_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Cancel", color = TextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (canExport) goldBrush else SolidColor(Color(0xFF283044)))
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
                                    color = Color(0xFF10131C),
                                    strokeWidth = 2.2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("RENDERING...", color = Color(0xFF10131C), fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                            } else {
                                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = Color(0xFF10131C), modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("EXPORT NOW", color = Color(0xFF10131C), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color(0xFF10131C), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportFormatCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(
                when {
                    !enabled -> Color(0xFF101521)
                    selected -> Color(0xFF232E47)
                    else -> Color(0xFF10182B)
                }
            )
            .border(
                width = if (selected) 1.6.dp else 0.9.dp,
                color = when {
                    !enabled -> Color(0xFF222A3C)
                    selected -> AccentGoldBright
                    else -> Color(0xFF2A3958)
                },
                shape = RoundedCornerShape(9.dp)
            )
            .clickable(enabled = enabled, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            color = when {
                !enabled -> TextMuted.copy(alpha = 0.45f)
                selected -> AccentGoldBright
                else -> TextPrimary
            },
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = subtitle,
            color = when {
                !enabled -> AccentRed.copy(alpha = 0.65f)
                selected -> Color(0xFFF3D496)
                else -> Color(0xFF8EA1C7)
            },
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )
    }
}

@Composable
private fun PreviewStat(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Color(0xFF7D90B8), fontSize = 7.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
        Text(value, color = valueColor, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun SummaryChip(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("$label:", color = Color(0xFF7D90B8), fontSize = 8.5.sp)
        Text(value, color = TextPrimary, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
    }
}

private fun formatMmSs(sec: Double): String {
    val s = sec.toInt().coerceAtLeast(0)
    return String.format("%d:%02d", s / 60, s % 60)
}

private fun buildMixPreviewPeaks(state: StudioUiState, totalSec: Double, bins: Int): FloatArray {
    val out = FloatArray(bins)
    val audible = state.tracks.filter { !it.muted }
    if (audible.isEmpty() || totalSec <= 0.1) {
        for (i in 0 until bins) out[i] = 0.12f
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
        out[i] = (out[i] / maxPeak).coerceIn(0.08f, 1f)
    }
    return out
}
