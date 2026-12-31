package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.theme.*
import kotlin.math.roundToInt

/**
 * Mix Doctor — Offline song diagnostics & Mid/Side vocal/beat separator with manual FX editing
 * and A/B compare, styled in Best Classic Music Pro's dark console palette.
 */
@Composable
fun MixDoctorView(
    state: StudioUiState,
    onImportSong: () -> Unit,
    onAnalyzeCurrentMix: () -> Unit,
    onRescanMix: () -> Unit,
    onPickReference: () -> Unit,
    onMatchReference: () -> Unit,
    onClearReference: () -> Unit,
    onSelectSplitPreset: (SplitPreset) -> Unit,
    onUpdateSplitSettings: (SplitSettings) -> Unit,
    onSeparateToTimeline: () -> Unit,
    onToggleAbCompare: () -> Unit,
    onTogglePreviewPlay: () -> Unit,
    onSeekPreview: (Double) -> Unit,
    onSeekAndPlay: (Double) -> Unit,
    onApplyFix: (MixIssue) -> Unit,
    onApplyAllFixes: () -> Unit,
    onOpenFx: (FxType, Boolean) -> Unit,
    onJumpTimeline: (Double?) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val report = state.mixDoctorReport
    val split = state.mixDoctorSplitSettings
    val previewDurationSec = if (report != null) {
        val timelineDur = state.tracks.maxOfOrNull { tr -> tr.clips.maxOfOrNull { it.endSec } ?: 0.0 } ?: 0.0
        maxOf(report.durationSec, timelineDur, 1.0)
    } else 1.0

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF14181E))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Top Header Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF1B2028), Color(0xFF161A20))))
                    .border(1.dp, Color(0xFF343C48), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Brush.verticalGradient(listOf(AccentGoldBright, AccentAmber))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Troubleshoot,
                            contentDescription = "Mix Doctor",
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "MIX DOCTOR",
                                fontFamily = SpaceGroteskFont,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                letterSpacing = 0.8.sp
                            )
                            if (report != null) {
                                Text(
                                    text = if (report.isStereo) "STEREO M/S" else "MONO EQ",
                                    fontFamily = JetBrainsMonoFont,
                                    fontSize = 6.8.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (report.isStereo) AccentCyan else AccentGoldBright,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFF0E1319))
                                        .border(0.7.dp, if (report.isStereo) AccentCyan.copy(alpha = 0.6f) else AccentAmber.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = report?.let { "${it.songName} • ${"%.1f".format(it.durationSec)}s • Offline Analysis" }
                                ?: "Detect mixing & edit issues, split Vocal/Beat, tweak manually",
                            fontSize = 8.sp,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .height(30.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xFFE65D0E), Color(0xFFF57518))))
                            .border(0.8.dp, Color(0xFFFFA54F), RoundedCornerShape(6.dp))
                            .clickable(enabled = !state.mixDoctorBusy, onClick = onImportSong)
                            .padding(horizontal = 10.dp)
                            .testTag("mixdoc_import_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.AudioFile, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text("Import Song", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }

                    Row(
                        modifier = Modifier
                            .height(30.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF252C36))
                            .border(0.9.dp, Color(0xFF455061), RoundedCornerShape(6.dp))
                            .clickable(enabled = !state.mixDoctorBusy, onClick = onAnalyzeCurrentMix)
                            .padding(horizontal = 10.dp)
                            .testTag("mixdoc_scan_mix_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(14.dp))
                        Text("Scan Mix", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("mixdoc_close_btn")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Mix Doctor", tint = TextSecondary, modifier = Modifier.size(19.dp))
                    }
                }
            }

            // Inline Zero-Conflict Preview Player Strip (reuses single AudioEngine)
            if (report != null) {
                MixDoctorPreviewBar(
                    isPlaying = state.isPlaying,
                    playheadSec = state.playheadSec,
                    durationSec = previewDurationSec,
                    splitLoaded = state.mixDoctorSplitLoaded,
                    compareOriginal = state.mixDoctorCompareOriginal,
                    onTogglePlay = onTogglePreviewPlay,
                    onSeek = onSeekPreview,
                    onToggleAb = onToggleAbCompare
                )
            }

            // Main Workspace
            if (report == null) {
                MixDoctorEmptyState(
                    onImportSong = onImportSong,
                    onAnalyzeCurrentMix = onAnalyzeCurrentMix,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
            } else {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Left Pane: Score Gauge, Spectrum Balance, Reference Match, Split Vocal/Beat Controls
                    Column(
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Health Score + Telemetry Card
                        HealthScoreCard(report = report)

                        // 5-Band Spectrum Balance
                        SpectrumBalanceCard(report = report)

                        // Reference Match Card
                        ReferenceMatchCard(
                            current = report,
                            reference = state.mixDoctorReference,
                            busy = state.mixDoctorBusy,
                            onPickReference = onPickReference,
                            onMatchReference = onMatchReference,
                            onClearReference = onClearReference
                        )

                        // Offline Vocal & Beat Split Controls
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1D2229))
                                .border(0.9.dp, Color(0xFF333B47), RoundedCornerShape(8.dp))
                                .padding(9.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.Filled.CallSplit, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(14.dp))
                                    Text("VOCAL & BEAT SPLIT", fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary, letterSpacing = 0.5.sp)
                                }
                                Text(
                                    text = if (report.isStereo) "Mid/Side" else "Bandpass",
                                    fontFamily = JetBrainsMonoFont,
                                    fontSize = 7.sp,
                                    color = AccentGoldBright
                                )
                            }

                            // Split Preset Chips
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                SplitPreset.entries.forEach { preset ->
                                    val active = state.mixDoctorSplitPreset == preset
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(22.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (active) AccentAmber.copy(alpha = 0.24f) else Color(0xFF12161D))
                                            .border(0.8.dp, if (active) AccentAmber else Color(0xFF2D3542), RoundedCornerShape(4.dp))
                                            .clickable(enabled = !state.mixDoctorBusy) { onSelectSplitPreset(preset) }
                                            .testTag("mixdoc_preset_${preset.name.lowercase()}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = preset.label,
                                            fontSize = 6.7.sp,
                                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            color = if (active) AccentGoldBright else TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            CompactSplitSlider(
                                label = "Vocal Focus",
                                valueText = "${(split.vocalFocus * 100).roundToInt()}%",
                                value = split.vocalFocus,
                                range = 0.25f..1.0f,
                                accent = AccentAmber,
                                onChange = { onUpdateSplitSettings(split.copy(vocalFocus = it)) }
                            )
                            CompactSplitSlider(
                                label = "Low Cut (Beat Keep)",
                                valueText = "${split.lowCutHz.roundToInt()} Hz",
                                value = split.lowCutHz,
                                range = 70f..260f,
                                accent = AccentCyan,
                                onChange = { onUpdateSplitSettings(split.copy(lowCutHz = it)) }
                            )
                            if (report.isStereo) {
                                CompactSplitSlider(
                                    label = "Side Suppress",
                                    valueText = "${(split.sideSuppress * 100).roundToInt()}%",
                                    value = split.sideSuppress,
                                    range = 0.0f..1.0f,
                                    accent = AccentGreen,
                                    onChange = { onUpdateSplitSettings(split.copy(sideSuppress = it)) }
                                )
                            }

                            Text(
                                text = if (report.isStereo) {
                                    "Offline DSP: centered kick/snare may bleed slightly into Vocal."
                                } else {
                                    "Mono file: EQ split only — stereo songs separate much cleaner."
                                },
                                fontSize = 6.8.sp,
                                color = TextMuted,
                                lineHeight = 8.5.sp
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Brush.horizontalGradient(listOf(Color(0xFFE65D0E), Color(0xFFF57518))))
                                        .border(0.8.dp, Color(0xFFFFA54F), RoundedCornerShape(6.dp))
                                        .clickable(enabled = !state.mixDoctorBusy, onClick = onSeparateToTimeline)
                                        .testTag("mixdoc_split_btn"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Filled.CallSplit, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (state.mixDoctorSplitLoaded) "Re-Split Stems" else "Split Vocal & Beat",
                                        fontSize = 8.8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }

                            if (state.mixDoctorSplitLoaded) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val compOrig = state.mixDoctorCompareOriginal
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(29.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (compOrig) Color(0xFF3A2F18) else Color(0xFF173226))
                                            .border(0.9.dp, if (compOrig) AccentGoldBright else AccentGreen, RoundedCornerShape(6.dp))
                                            .clickable(onClick = onToggleAbCompare)
                                            .testTag("mixdoc_ab_btn"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Filled.CompareArrows, contentDescription = null, tint = if (compOrig) AccentGoldBright else AccentGreen, modifier = Modifier.size(13.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = if (compOrig) "A: ORIGINAL" else "B: FIXED SPLIT",
                                            fontSize = 7.8.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (compOrig) AccentGoldBright else AccentGreen,
                                            maxLines = 1
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .weight(0.85f)
                                            .height(29.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFF233040))
                                            .border(0.9.dp, AccentCyan, RoundedCornerShape(6.dp))
                                            .clickable { onJumpTimeline(null) }
                                            .testTag("mixdoc_open_timeline_btn"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Filled.Tune, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(13.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text("Edit Tracks", fontSize = 7.8.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    // Right Pane: Detected Mixing & Editing Issues List
                    Column(
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1A1F26))
                            .border(0.9.dp, Color(0xFF323A46), RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val issueCount = report.issues.count { it.severity != IssueSeverity.GOOD && !it.fixed }
                        val fixableCount = report.issues.count { !it.fixed && it.fixAction != MixFixAction.NONE }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "MIX & EDIT ISSUES",
                                    fontFamily = SpaceGroteskFont,
                                    fontSize = 9.2.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    letterSpacing = 0.5.sp,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (issueCount == 0) "ALL CLEAR" else "$issueCount TO REVIEW",
                                    fontFamily = JetBrainsMonoFont,
                                    fontSize = 6.8.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (issueCount == 0) AccentGreen else AccentGoldBright,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFF10141A))
                                        .padding(horizontal = 5.dp, vertical = 2.dp),
                                    maxLines = 1
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .height(24.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(Color(0xFF18222F))
                                        .border(0.8.dp, AccentCyan.copy(alpha = 0.75f), RoundedCornerShape(5.dp))
                                        .clickable(enabled = !state.mixDoctorBusy, onClick = onRescanMix)
                                        .padding(horizontal = 7.dp)
                                        .testTag("mixdoc_rescan_btn"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = "Re-Scan", tint = AccentCyan, modifier = Modifier.size(12.dp))
                                    Text("Re-Scan", fontSize = 7.2.sp, fontWeight = FontWeight.ExtraBold, color = AccentCyan, maxLines = 1)
                                }

                                Row(
                                    modifier = Modifier
                                        .height(24.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(if (fixableCount > 0) AccentAmber else Color(0xFF282E38))
                                        .border(
                                            0.8.dp,
                                            if (fixableCount > 0) Color(0xFFFFB266) else Color(0xFF3A424E),
                                            RoundedCornerShape(5.dp)
                                        )
                                        .clickable(enabled = fixableCount > 0 && !state.mixDoctorBusy, onClick = onApplyAllFixes)
                                        .padding(horizontal = 8.dp)
                                        .testTag("mixdoc_fix_all_btn"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.AutoFixHigh,
                                        contentDescription = "Fix All",
                                        tint = if (fixableCount > 0) Color.White else TextMuted,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = if (fixableCount > 0) "Fix All ($fixableCount)" else "All Fixed",
                                        fontSize = 7.2.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (fixableCount > 0) Color.White else TextMuted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(report.issues, key = { it.id }) { issue ->
                                MixIssueCard(
                                    issue = issue,
                                    onApplyFix = { onApplyFix(issue) },
                                    onOpenFx = { fx -> onOpenFx(fx, issue.preferVocalTrack) },
                                    onJumpTime = { sec -> onSeekAndPlay(sec) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Progress Scrim
        if (state.mixDoctorBusy) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xB80E1116))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1E242D))
                        .border(1.dp, AccentAmber, RoundedCornerShape(10.dp))
                        .padding(horizontal = 24.dp, vertical = 18.dp)
                ) {
                    CircularProgressIndicator(
                        color = AccentAmber,
                        trackColor = Color(0xFF323B48),
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = state.mixDoctorProgressLabel ?: "Processing audio...",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun MixDoctorEmptyState(
    onImportSong: () -> Unit,
    onAnalyzeCurrentMix: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.radialGradient(listOf(Color(0xFF232934), Color(0xFF151920))))
            .border(1.dp, Color(0xFF313945), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier.padding(20.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(AccentAmber.copy(alpha = 0.16f))
                    .border(1.4.dp, AccentAmber.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Troubleshoot, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(28.dp))
            }
            Text(
                text = "Check Mix & Edit Issues Offline",
                fontFamily = SpaceGroteskFont,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = "Import any song to scan clipping, muddiness, harsh S's, silence gaps, clicks & stereo phase — then split Vocal & Beat onto Timeline tracks so you can adjust everything yourself.",
                fontSize = 9.5.sp,
                color = TextSecondary,
                modifier = Modifier.widthIn(max = 460.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFFE65D0E), Color(0xFFF57518))))
                        .clickable(onClick = onImportSong)
                        .padding(horizontal = 16.dp)
                        .testTag("mixdoc_empty_import_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.AudioFile, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text("Import Song", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Row(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFF252C36))
                        .border(1.dp, AccentCyan.copy(alpha = 0.8f), RoundedCornerShape(7.dp))
                        .clickable(onClick = onAnalyzeCurrentMix)
                        .padding(horizontal = 16.dp)
                        .testTag("mixdoc_empty_scan_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(16.dp))
                    Text("Analyze Current Mix", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun HealthScoreCard(report: MixDoctorReport) {
    val scoreColor = when {
        report.healthScore >= 80 -> AccentGreen
        report.healthScore >= 60 -> AccentGoldBright
        else -> AccentRed
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF1D2229))
            .border(0.9.dp, Color(0xFF333B47), RoundedCornerShape(8.dp))
            .padding(9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeW = 7.dp.toPx()
                val inset = strokeW / 2f
                val arcSize = Size(size.width - strokeW, size.height - strokeW)
                drawArc(
                    color = Color(0xFF2C3440),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(strokeW, cap = StrokeCap.Round)
                )
                drawArc(
                    color = scoreColor,
                    startAngle = 135f,
                    sweepAngle = 270f * (report.healthScore / 100f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(strokeW, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${report.healthScore}",
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = scoreColor
                )
                Text("SCORE", fontSize = 5.8.sp, color = TextMuted, fontWeight = FontWeight.Bold)
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TelemetryChip("PEAK", "${"%.1f".format(report.peakDb)} dB", if (report.peakDb > -0.2f) AccentRed else TextPrimary, Modifier.weight(1f))
                TelemetryChip("LUFS", "${"%.1f".format(report.approxLufs)}", if (report.approxLufs < -19f || report.approxLufs > -8f) AccentGoldBright else AccentGreen, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TelemetryChip("CREST", "${"%.1f".format(report.crestFactorDb)} dB", TextPrimary, Modifier.weight(1f))
                TelemetryChip("PHASE", "${"%.2f".format(report.phaseCorrelation)}", if (report.phaseCorrelation < 0.15f) AccentRed else AccentCyan, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TelemetryChip(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xFF11151B))
            .border(0.7.dp, Color(0xFF2B323D), RoundedCornerShape(5.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp)
    ) {
        Text(label, fontSize = 5.6.sp, color = TextMuted, fontWeight = FontWeight.Bold)
        Text(value, fontFamily = JetBrainsMonoFont, fontSize = 8.4.sp, color = valueColor, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun SpectrumBalanceCard(report: MixDoctorReport) {
    val bands = listOf(
        Triple("SUB", report.subRatio, AccentCyan),
        Triple("MUD", report.mudRatio, if (report.mudRatio > 0.23f) AccentRed else AccentGoldBright),
        Triple("MID", report.vocalMidRatio, AccentAmber),
        Triple("HARSH", report.harshRatio * 3.5f, if (report.harshRatio > 0.085f) AccentRed else AccentGreen),
        Triple("AIR", report.airRatio * 5.0f, AccentCyan)
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF1D2229))
            .border(0.9.dp, Color(0xFF333B47), RoundedCornerShape(8.dp))
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("TONAL BALANCE", fontSize = 7.2.sp, fontWeight = FontWeight.ExtraBold, color = TextMuted, letterSpacing = 0.5.sp)
        Row(
            modifier = Modifier.fillMaxWidth().height(34.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            bands.forEach { (label, rawFrac, col) ->
                val frac = rawFrac.coerceIn(0.06f, 1.0f)
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFF11151B)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(frac)
                                .clip(RoundedCornerShape(3.dp))
                                .background(col)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(label, fontFamily = JetBrainsMonoFont, fontSize = 5.8.sp, color = TextSecondary, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun CompactSplitSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 7.4.sp, color = TextSecondary, fontWeight = FontWeight.SemiBold)
            Text(valueText, fontFamily = JetBrainsMonoFont, fontSize = 7.4.sp, color = accent, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = Color(0xFF2D3542)
            ),
            modifier = Modifier.height(18.dp)
        )
    }
}

@Composable
private fun MixIssueCard(
    issue: MixIssue,
    onApplyFix: () -> Unit,
    onOpenFx: (FxType) -> Unit,
    onJumpTime: (Double) -> Unit
) {
    val accent = when {
        issue.fixed -> AccentGreen
        issue.severity == IssueSeverity.CRITICAL -> AccentRed
        issue.severity == IssueSeverity.WARNING -> AccentGoldBright
        else -> AccentGreen
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF222831))
            .border(0.8.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
            .padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(52.dp)
                .clip(RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp))
                .background(accent)
        )
        Spacer(Modifier.width(8.dp))
        Column(
            modifier = Modifier.weight(1f).padding(vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = issue.category,
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 6.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                )
                Text(
                    text = issue.title,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                issue.timeHintSec?.let { tSec ->
                    Text(
                        text = "@${"%.1f".format(tSec)}s",
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 6.8.sp,
                        color = AccentCyan,
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFF131922))
                            .clickable { onJumpTime(tSec) }
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
            Text(
                text = issue.detail,
                fontSize = 7.7.sp,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 9.5.sp
            )
        }

        Spacer(Modifier.width(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (issue.targetFx != null) {
                Box(
                    modifier = Modifier
                        .height(26.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xFF17202C))
                        .border(0.8.dp, AccentCyan.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                        .clickable { onOpenFx(issue.targetFx) }
                        .padding(horizontal = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("FX", fontSize = 7.5.sp, fontWeight = FontWeight.ExtraBold, color = AccentCyan)
                }
            }
            if (issue.fixed) {
                Box(
                    modifier = Modifier
                        .height(26.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(AccentGreen.copy(alpha = 0.18f))
                        .border(0.8.dp, AccentGreen, RoundedCornerShape(5.dp))
                        .padding(horizontal = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("FIXED", fontSize = 7.2.sp, fontWeight = FontWeight.ExtraBold, color = AccentGreen)
                }
            } else if (issue.fixAction != MixFixAction.NONE) {
                Box(
                    modifier = Modifier
                        .height(26.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(AccentAmber)
                        .clickable(onClick = onApplyFix)
                        .padding(horizontal = 8.dp)
                        .testTag("mixdoc_fix_${issue.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Fix", fontSize = 7.8.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun MixDoctorPreviewBar(
    isPlaying: Boolean,
    playheadSec: Double,
    durationSec: Double,
    splitLoaded: Boolean,
    compareOriginal: Boolean,
    onTogglePlay: () -> Unit,
    onSeek: (Double) -> Unit,
    onToggleAb: () -> Unit
) {
    val safeDur = durationSec.coerceAtLeast(1.0)
    val clampedPos = playheadSec.coerceIn(0.0, safeDur)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(Color(0xFF181D24))
            .border(0.8.dp, Color(0xFF303845), RoundedCornerShape(7.dp))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(if (isPlaying) AccentGreen else AccentAmber)
                .clickable(onClick = onTogglePlay)
                .testTag("mixdoc_preview_play_btn"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }

        Text(
            text = fmtMmSs(clampedPos),
            fontFamily = JetBrainsMonoFont,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            maxLines = 1
        )

        Slider(
            value = clampedPos.toFloat(),
            onValueChange = { onSeek(it.toDouble()) },
            valueRange = 0f..safeDur.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = AccentAmber,
                activeTrackColor = AccentAmber,
                inactiveTrackColor = Color(0xFF2D3542)
            ),
            modifier = Modifier.weight(1f).height(20.dp).testTag("mixdoc_preview_seek")
        )

        Text(
            text = fmtMmSs(safeDur),
            fontFamily = JetBrainsMonoFont,
            fontSize = 7.6.sp,
            color = TextMuted,
            maxLines = 1
        )

        if (splitLoaded) {
            Row(
                modifier = Modifier
                    .height(24.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (compareOriginal) Color(0xFF3A2F18) else Color(0xFF173226))
                    .border(0.8.dp, if (compareOriginal) AccentGoldBright else AccentGreen, RoundedCornerShape(5.dp))
                    .clickable(onClick = onToggleAb)
                    .padding(horizontal = 8.dp)
                    .testTag("mixdoc_preview_ab_btn"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CompareArrows,
                    contentDescription = "A/B compare",
                    tint = if (compareOriginal) AccentGoldBright else AccentGreen,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = if (compareOriginal) "A: ORIG" else "B: SPLIT",
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (compareOriginal) AccentGoldBright else AccentGreen,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ReferenceMatchCard(
    current: MixDoctorReport,
    reference: ReferenceProfile?,
    busy: Boolean,
    onPickReference: () -> Unit,
    onMatchReference: () -> Unit,
    onClearReference: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF1D2229))
            .border(0.9.dp, Color(0xFF333B47), RoundedCornerShape(8.dp))
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Filled.Equalizer, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(13.dp))
                Text(
                    text = "REFERENCE MATCH",
                    fontSize = 7.6.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary,
                    letterSpacing = 0.5.sp
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (reference != null) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF282F3A))
                            .clickable(onClick = onClearReference),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear reference", tint = TextMuted, modifier = Modifier.size(12.dp))
                    }
                }
                Row(
                    modifier = Modifier
                        .height(22.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF172433))
                        .border(0.8.dp, AccentCyan.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                        .clickable(enabled = !busy, onClick = onPickReference)
                        .padding(horizontal = 7.dp)
                        .testTag("mixdoc_pick_ref_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(11.dp))
                    Text(if (reference == null) "Pick Ref" else "Change", fontSize = 6.9.sp, fontWeight = FontWeight.Bold, color = AccentCyan)
                }
            }
        }

        if (reference == null) {
            Text(
                text = "Pick a pro song to compare LUFS & tonal balance, then match Master in 1 tap.",
                fontSize = 6.8.sp,
                color = TextMuted,
                lineHeight = 8.5.sp
            )
        } else {
            val lufsDelta = reference.approxLufs - current.approxLufs
            val deltaSign = if (lufsDelta >= 0f) "+" else ""
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = reference.name,
                    fontSize = 7.4.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AccentCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "LUFS Δ ${deltaSign}${"%.1f".format(lufsDelta)} dB",
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 6.8.sp,
                    fontWeight = FontWeight.Bold,
                    color = AccentGoldBright,
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF10141A))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }

            // Paired mini bars: Amber = Your Song, Cyan = Reference
            val pairs = listOf(
                Triple("SUB", current.subRatio, reference.subRatio),
                Triple("MUD", current.mudRatio, reference.mudRatio),
                Triple("MID", current.vocalMidRatio, reference.vocalMidRatio),
                Triple("HARSH", current.harshRatio * 3.5f, reference.harshRatio * 3.5f),
                Triple("AIR", current.airRatio * 5.0f, reference.airRatio * 5.0f)
            )
            Row(
                modifier = Modifier.fillMaxWidth().height(26.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                pairs.forEach { (label, curVal, refVal) ->
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(1.5.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(curVal.coerceIn(0.08f, 1.0f))
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(AccentAmber)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(refVal.coerceIn(0.08f, 1.0f))
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(AccentCyan)
                            )
                        }
                        Spacer(Modifier.height(1.dp))
                        Text(label, fontFamily = JetBrainsMonoFont, fontSize = 5.4.sp, color = TextMuted, maxLines = 1)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Amber: You • Cyan: Ref",
                    fontSize = 6.2.sp,
                    color = TextMuted
                )
                Box(
                    modifier = Modifier
                        .height(24.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF0E7490), AccentCyan)))
                        .clickable(enabled = !busy, onClick = onMatchReference)
                        .padding(horizontal = 10.dp)
                        .testTag("mixdoc_match_ref_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Match Ref", fontSize = 7.3.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF08131A))
                }
            }
        }
    }
}

private fun fmtMmSs(seconds: Double): String {
    val total = seconds.roundToInt().coerceAtLeast(0)
    val m = total / 60
    val s = total % 60
    return "%02d:%02d".format(m, s)
}

