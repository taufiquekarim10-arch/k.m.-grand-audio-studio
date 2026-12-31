package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlin.math.*

/**
 * Picks the exact audio clip the user is currently working on for the given track:
 * 1. Selected clip (if it lives on this track)
 * 2. Clip under the current playhead
 * 3. First clip on the track
 */
internal fun resolveActiveClip(
    track: StudioTrack,
    selectedClipId: String?,
    playheadSec: Double
): AudioClip? {
    if (track.clips.isEmpty()) return null
    selectedClipId?.let { id ->
        track.clips.firstOrNull { it.id == id }?.let { return it }
    }
    track.clips.firstOrNull { playheadSec in it.startSec..it.endSec }?.let { return it }
    return track.clips.firstOrNull()
}

/**
 * Extracts real waveform bars directly from clip.samples (fallback to clip.peaks).
 */
internal fun computeClipBars(clip: AudioClip, barCount: Int = 96): FloatArray {
    if (clip.samples.isNotEmpty()) {
        val out = FloatArray(barCount)
        val total = clip.samples.size
        val step = (total.toFloat() / barCount).coerceAtLeast(1f)
        for (i in 0 until barCount) {
            val from = (i * step).toInt().coerceIn(0, total - 1)
            val to = ((i + 1) * step).toInt().coerceIn(from + 1, total)
            var peak = 0f
            val stride = ((to - from) / 24).coerceAtLeast(1)
            var idx = from
            while (idx < to) {
                val a = abs(clip.samples[idx])
                if (a > peak) peak = a
                idx += stride
            }
            out[i] = peak.coerceIn(0f, 1f)
        }
        return out
    }
    if (clip.peaks.isNotEmpty()) {
        return FloatArray(barCount) { i ->
            val pIdx = (i * clip.peaks.size / barCount).coerceIn(0, clip.peaks.lastIndex)
            clip.peaks[pIdx].coerceIn(0f, 1f)
        }
    }
    return FloatArray(barCount)
}

/**
 * Zero-crossing pitch extractor so the Grand Tune Pro Clip Editor displays editable
 * glowing orange pitch bars aligned directly over the user's real vocal waveform.
 */
internal fun extractPitchBlocksFromClip(clip: AudioClip, maxSegments: Int = 32): List<PitchNoteBlock> {
    val samples = clip.samples
    if (samples.size < 2048 || clip.durationSec <= 0.1) return emptyList()
    val sr = clip.sampleRate.coerceAtLeast(16000)
    val clipDur = clip.durationSec.toFloat().coerceAtLeast(0.25f)
    val targetSlices = (clip.durationSec / 0.25).roundToInt().coerceIn(10, maxSegments.coerceIn(14, 36))
    val segLen = samples.size / targetSlices
    val blocks = mutableListOf<PitchNoteBlock>()

    for (s in 0 until targetSlices) {
        val start = s * segLen
        val end = min(samples.size, start + segLen)
        var energy = 0.0
        var zc = 0
        var prev = samples[start]
        for (i in start + 1 until end) {
            val cur = samples[i]
            energy += cur * cur
            if ((prev >= 0f && cur < 0f) || (prev < 0f && cur >= 0f)) zc++
            prev = cur
        }
        val rms = sqrt(energy / (end - start).coerceAtLeast(1)).toFloat()
        if (rms < 0.022f) continue

        val startSec = (start.toFloat() / sr).coerceIn(0f, (clipDur - 0.06f).coerceAtLeast(0f))
        val rawDur = ((end - start).toDouble() / sr).toFloat()
        val maxAllowedDur = (clipDur - startSec).coerceAtLeast(0.05f)
        val clampedDur = rawDur.coerceIn(0.06f, maxAllowedDur)
        val estHz = (zc * 0.5 / rawDur.coerceAtLeast(0.05f)).toFloat().coerceIn(82f, 880f)
        val midi = (69.0 + 12.0 * ln(estHz / 440.0) / ln(2.0)).roundToInt().coerceIn(40, 72)
        blocks += PitchNoteBlock(
            id = "${clip.id}_n_$s",
            startSec = startSec,
            durationSec = clampedDur,
            midiNote = midi
        )
    }
    return blocks
}

private fun snapMidiToScale(midi: Int, rootNote: Int, allowedIntervals: Set<Int>): Int {
    val safeIntervals = allowedIntervals.ifEmpty { MusicalScale.MAJOR.intervals }
    val clamped = midi.coerceIn(40, 72)
    var bestNote = clamped
    var bestDist = Int.MAX_VALUE
    for (candidate in 40..72) {
        val rel = ((candidate - rootNote) % 12 + 12) % 12
        if (rel in safeIntervals) {
            val d = abs(candidate - clamped)
            if (d < bestDist) {
                bestDist = d
                bestNote = candidate
            }
        }
    }
    return bestNote
}

private fun computeAutoEditedOffsets(
    blocks: List<PitchNoteBlock>,
    rootNote: Int,
    allowedIntervals: Set<Int>
): Map<String, Int> {
    if (blocks.isEmpty()) return emptyMap()
    val sorted = blocks.sortedBy { it.startSec }
    val smoothedMidi = sorted.map { it.midiNote }.toMutableList()
    for (i in 1 until sorted.lastIndex) {
        val prev = sorted[i - 1].midiNote
        val cur = sorted[i].midiNote
        val next = sorted[i + 1].midiNote
        if (abs(prev - next) <= 3 && abs(cur - prev) > 5 && abs(cur - next) > 5) {
            smoothedMidi[i] = ((prev + next) / 2.0).roundToInt()
        }
    }
    val out = mutableMapOf<String, Int>()
    sorted.forEachIndexed { idx, block ->
        val snapped = snapMidiToScale(smoothedMidi[idx], rootNote, allowedIntervals)
        out[block.id] = (snapped - block.midiNote).coerceIn(-12, 12)
    }
    return out
}

/**
 * Reusable Clip waveform preview strip used in Vocal Tune Lite & inline cards.
 */
@Composable
internal fun ClipPitchPreviewStrip(
    trackName: String,
    clip: AudioClip?,
    playheadSec: Double,
    detectedPitchNote: Int,
    detectedPitchHz: Float,
    accentColor: Color = AccentAmber,
    onSeek: ((Double) -> Unit)? = null,
    onOpenPitchEditor: (() -> Unit)? = null,
    onAutoDetectKey: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF11151E))
            .border(0.9.dp, AccentAmberSoft.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Audiotrack, contentDescription = "Active clip", tint = accentColor, modifier = Modifier.size(13.dp))
                Text(
                    text = if (clip != null) {
                        "CLIP: ${clip.name} (${String.format("%.1f", clip.startSec)}s–${String.format("%.1f", clip.endSec)}s)"
                    } else {
                        "TRACK: $trackName — No clip recorded yet"
                    },
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (clip != null) TextPrimary else TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (detectedPitchNote in 0..127) {
                    Text(
                        "${NOTE_NAMES[detectedPitchNote % 12]}${detectedPitchNote / 12 - 1} (${detectedPitchHz.toInt()} Hz)",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = AccentGreen
                    )
                }
                if (onAutoDetectKey != null) {
                    LuxuryTogglePill("AUTO KEY", false, onAutoDetectKey, modifier = Modifier.testTag("clip_strip_auto_key_btn"))
                }
                if (onOpenPitchEditor != null) {
                    LuxuryGoldButton("EDIT CLIP", onOpenPitchEditor, height = 24.dp, fontSize = 8)
                }
            }
        }
        if (clip != null) {
            val bars = remember(clip.id, clip.samples.size, clip.peaks.size) { computeClipBars(clip, 100) }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF061613))
                    .pointerInput(clip.id, clip.startSec, clip.durationSec) {
                        detectTapGestures { pos ->
                            val frac = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            onSeek?.invoke(clip.startSec + frac * clip.durationSec)
                        }
                    }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                val cy = size.height / 2f
                val step = size.width / bars.size.toFloat()
                bars.forEachIndexed { i, amp ->
                    val h = (amp * size.height * 0.85f).coerceIn(2f, size.height * 0.90f)
                    drawLine(
                        color = accentColor.copy(alpha = 0.55f + amp * 0.4f),
                        start = Offset(i * step, cy - h / 2f),
                        end = Offset(i * step, cy + h / 2f),
                        strokeWidth = (step * 0.6f).coerceAtLeast(1.4f),
                        cap = StrokeCap.Round
                    )
                }
                val rel = ((playheadSec - clip.startSec) / clip.durationSec.coerceAtLeast(0.05)).toFloat()
                if (rel in 0f..1f) {
                    val px = (rel * size.width).coerceIn(0f, size.width)
                    drawLine(AccentGreen, Offset(px, 0f), Offset(px, size.height), strokeWidth = 2.dp.toPx())
                }
            }
        }
    }
}

private val GrandTunePresets = listOf(
    EmeraldPresetItem("Natural Pop", "Smooth • Musical"),
    EmeraldPresetItem("Bongo Gloss", "Tight • Warm"),
    EmeraldPresetItem("Trap Hard", "Fast 0ms • Bold"),
    EmeraldPresetItem("Gospel Rich", "Soft • Wide"),
    EmeraldPresetItem("R&B Silk", "Gentle • Airy")
)

/**
 * Emerald Luxury Edition — Grand Tune Pro Main Console & Integrated Clip Editor.
 * Main console features Royal Purple + Gold Bevel chassis, 4 amber pill sliders,
 * amber vertical pitch meter bars, 4 gold vibrato knobs, glowing piano keyboard,
 * AUTO KEY DETECTOR bar, and gold CLIP EDITOR button opening the orange-bar piano roll.
 */
@Composable
fun VocalTuneProView(
    state: StudioUiState,
    onUpdateTrack: (String, (StudioTrack) -> StudioTrack) -> Unit,
    onUpdateFx: ((TrackFxChain) -> TrackFxChain) -> Unit,
    onToggleEditorMode: (Boolean) -> Unit,
    onMovePitchBlock: (String, Int) -> Unit,
    onSetPitchBlocks: ((List<PitchNoteBlock>) -> Unit)? = null,
    onOpenFxGrid: () -> Unit,
    onSelectFx: (FxType) -> Unit,
    onTogglePlay: () -> Unit,
    onAutoDetectKey: () -> Unit,
    onSeek: ((Double) -> Unit)? = null,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = state.tracks.find { it.id == state.selectedTrackId } ?: state.tracks.firstOrNull() ?: return
    val p = track.fx.grandTune
    val activeClip = remember(track.id, track.clips, state.selectedClipId, state.playheadSec) {
        resolveActiveClip(track, state.selectedClipId, state.playheadSec)
    }

    if (state.tuneEditorMode) {
        GrandTuneClipEditorScreen(
            track = track,
            clip = activeClip,
            playheadSec = state.playheadSec,
            params = p,
            pitchBlocks = state.pitchBlocks,
            isPlaying = state.isPlaying,
            onTogglePlay = onTogglePlay,
            onSeek = onSeek,
            onUpdateFx = onUpdateFx,
            onMovePitchBlock = onMovePitchBlock,
            onSetPitchBlocks = onSetPitchBlocks,
            onAutoDetectKey = onAutoDetectKey,
            onCloseEditor = { onToggleEditorMode(false) },
            modifier = modifier
        )
        return
    }

    val outLevel = state.meters.trackPeaks[track.id] ?: 0f
    val tunePresetCtrl = remember(track.fx) {
        com.example.ui.components.FxPresetController(
            fxType = FxType.GRAND_TUNE,
            currentChain = track.fx,
            onUpdateFx = onUpdateFx,
            onOpenBrowser = onOpenFxGrid
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        CompositionLocalProvider(com.example.ui.components.LocalFxPresetController provides tunePresetCtrl) {
            VintageSapphireTuneRack(
                params = p,
                trackName = track.name,
                peakLevel = outLevel,
                detectedNote = state.meters.detectedPitchNote,
                detectedHz = state.meters.detectedPitchHz,
                onUpdate = { next -> onUpdateFx { it.copy(grandTune = next) } },
                onAutoDetectKey = onAutoDetectKey,
                onOpenPitchEditor = { onToggleEditorMode(true) }
            )
        }
        // Subtle compact floating Play + Close pill in top-right corner
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 6.dp, end = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (state.isPlaying) AccentGreen else Color(0xFF394048))
                    .border(1.dp, AccentGoldBright, RoundedCornerShape(6.dp))
                    .clickable(onClick = onTogglePlay),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = if (state.isPlaying) ChassisDeep else AccentGreen,
                    modifier = Modifier.size(16.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF394048))
                    .border(1.dp, AccentGoldBright.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                    .clickable(onClick = onClose)
                    .testTag("grand_tune_close_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = AccentGoldBright, modifier = Modifier.size(15.dp))
            }
        }
    }
}

/**
 * Clean single-layer native Emerald Luxury Edition faceplate for GRAND TUNE PRO.
 * Zero ghost knobs or misaligned overlays: uses the real EmeraldPluginSidebar, gold-rimmed
 * royal-emerald chassis, amber pitch correction sliders, live pitch deviation meter,
 * brushed-gold rotary vibrato knobs, interactive scale piano keys, and gold CLIP EDITOR button.
 */
@Composable
fun GrandTuneProLuxuryFaceplate(
    p: GrandTuneParams,
    meters: MeterSnapshot,
    outLevel: Float,
    onChange: (GrandTuneParams) -> Unit,
    onAutoDetectKey: () -> Unit = {},
    onOpenTunePro: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selPreset by remember { mutableIntStateOf(0) }
    val keyName = NOTE_NAMES.getOrElse(p.rootNote) { "C" }
    val scaleLabel = p.scale.label
    val activeIntervals = if (p.enabledNotes.isNotEmpty()) p.enabledNotes else p.scale.intervals

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF121722))
            .border(1.2.dp, GoldBorderBrush, RoundedCornerShape(6.dp))
    ) {
        EmeraldPluginSidebar(
            brandTitle = "GRAND TUNE",
            brandSubtitle = "PRO PITCH SUITE",
            presets = GrandTunePresets,
            selectedPresetIndex = selPreset,
            onSelectPreset = { idx ->
                selPreset = idx
                val next = when (idx) {
                    0 -> p.copy(enabled = true, retuneTimeMs = 38f, retuneAmount = 0.72f, formantCorr = 0.90f, humanize = 0.45f)
                    1 -> p.copy(enabled = true, retuneTimeMs = 18f, retuneAmount = 0.88f, formantCorr = 0.85f, humanize = 0.25f)
                    2 -> p.copy(enabled = true, retuneTimeMs = 0f, retuneAmount = 1.0f, formantCorr = 0.82f, humanize = 0.0f)
                    3 -> p.copy(enabled = true, retuneTimeMs = 45f, retuneAmount = 0.78f, formantCorr = 0.95f, vibratoDepth = 22f)
                    else -> p.copy(enabled = true, retuneTimeMs = 58f, retuneAmount = 0.62f, formantCorr = 0.98f, humanize = 0.55f)
                }
                onChange(next)
            },
            modifier = Modifier.width(150.dp)
        )

        // Main Gold-Framed Hardware Chassis in unified H-Delay 4-band architecture
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandTuneProLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled,
            onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
            readoutText = "$keyName • ${p.retuneTimeMs.toInt()}ms",
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1C2332), Color(0xFF2C3238), Color(0xFF252A2F))
                    )
                )
        ) {
            FxSignatureGlyphBackdrop(fxType = FxType.GRAND_TUNE)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header: Title + Key/Scale + Bypass + Clip Editor
                Row(
                    modifier = Modifier.fillMaxWidth().padding(end = 68.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "GRAND TUNE PRO",
                        fontFamily = PlayfairDisplayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = AccentGoldBright,
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xCC062920))
                            .border(1.dp, AccentGoldBright.copy(alpha = 0.75f), RoundedCornerShape(5.dp))
                            .clickable {
                                val nextRoot = (p.rootNote + 1) % 12
                                onChange(p.copy(rootNote = nextRoot))
                            }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "KEY: $keyName",
                            fontFamily = JetBrainsMonoFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentGoldBright
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xCC062920))
                            .border(1.dp, Color(0xFF39E59A).copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                            .clickable {
                                val vals = MusicalScale.entries
                                val nextScale = vals[(vals.indexOf(p.scale) + 1) % vals.size]
                                onChange(p.copy(scale = nextScale, enabledNotes = nextScale.intervals))
                            }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = scaleLabel.uppercase(),
                            fontFamily = JetBrainsMonoFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF4CF7A8)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    LuxuryTogglePill(
                        text = if (p.enabled) "ACTIVE" else "BYPASS",
                        active = p.enabled,
                        onClick = { onChange(p.copy(enabled = !p.enabled)) }
                    )
                    LuxuryGoldButton(
                        text = "AUTO KEY",
                        onClick = onAutoDetectKey,
                        height = 26.dp,
                        fontSize = 9
                    )
                    LuxuryGoldButton(
                        text = "CLIP EDITOR",
                        onClick = { onOpenTunePro(true) },
                        height = 26.dp,
                        fontSize = 9
                    )
                }

                // Middle Stage: Left Sliders + Center Live Pitch Meter + Right Vibrato Knobs
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Pitch Correction Amber Pill Sliders
                    Column(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x880E6C51))
                            .border(1.dp, AccentGoldBright.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        TuneAmberPillSlider(
                            label = "RETUNE TIME",
                            valueText = "${p.retuneTimeMs.toInt()} ms",
                            value = p.retuneTimeMs,
                            range = 0f..250f,
                            onChange = { onChange(p.copy(retuneTimeMs = it)) }
                        )
                        TuneAmberPillSlider(
                            label = "RETUNE AMOUNT",
                            valueText = "${(p.retuneAmount * 100).toInt()}%",
                            value = p.retuneAmount,
                            range = 0f..1f,
                            onChange = { onChange(p.copy(retuneAmount = it)) }
                        )
                        TuneAmberPillSlider(
                            label = "FORMANT",
                            valueText = "${(p.formantCorr * 100).toInt()}%",
                            value = p.formantCorr,
                            range = 0f..1f,
                            onChange = { onChange(p.copy(formantCorr = it)) }
                        )
                        TuneAmberPillSlider(
                            label = "HUMANIZE",
                            valueText = "${(p.humanize * 100).toInt()}%",
                            value = p.humanize,
                            range = 0f..1f,
                            onChange = { onChange(p.copy(humanize = it)) }
                        )
                    }

                    // Center Live Pitch Meter Bars & Detected Note
                    Column(
                        modifier = Modifier
                            .weight(0.9f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF394048))
                            .border(1.dp, Color(0xFF3A455C), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (meters.detectedPitchNote in 24..108) {
                                "${NOTE_NAMES[meters.detectedPitchNote % 12]}${meters.detectedPitchNote / 12 - 1}"
                            } else keyName,
                            fontFamily = PlayfairDisplayFont,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF4CF7A8)
                        )
                        Text(
                            text = if (meters.detectedPitchHz > 20f) String.format("%.1f Hz", meters.detectedPitchHz) else "READY",
                            fontFamily = JetBrainsMonoFont,
                            fontSize = 9.sp,
                            color = AccentGoldBright.copy(alpha = 0.85f)
                        )
                        // Clean emerald/gold meter bars
                        Canvas(modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 4.dp)) {
                            val barCount = 14
                            val w = size.width
                            val h = size.height
                            val gap = 3.dp.toPx()
                            val bw = ((w - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
                            val activeLevel = outLevel.coerceIn(0.05f, 1f)
                            for (i in 0 until barCount) {
                                val dist = abs(i - (barCount - 1) / 2f) / (barCount / 2f)
                                val frac = (activeLevel * (1f - dist * 0.65f) * p.retuneAmount).coerceIn(0.08f, 1f)
                                val bh = h * frac
                                val x = i * (bw + gap)
                                val col = if (dist < 0.25f) Color(0xFF4CF7A8) else AccentGoldBright
                                drawRoundRect(
                                    color = col.copy(alpha = 0.88f),
                                    topLeft = Offset(x, h - bh),
                                    size = Size(bw, bh),
                                    cornerRadius = CornerRadius(2.dp.toPx())
                                )
                            }
                        }
                        Text(
                            text = "MIX ${(p.mix * 100).toInt()}%",
                            fontFamily = JetBrainsMonoFont,
                            fontSize = 8.5.sp,
                            color = TextSecondary
                        )
                    }

                    // Right Brushed-Gold Vibrato Knobs (single-layer crisp vector dials)
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x880E6C51))
                            .border(1.dp, AccentGoldBright.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "EXPRESSION & VIBRATO",
                            fontFamily = SpaceGroteskFont,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentGoldBright,
                            letterSpacing = 1.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            RotaryKnob(
                                label = "DEPTH",
                                value = p.vibratoDepth,
                                valueRange = 0f..100f,
                                defaultValue = 12f,
                                onValueChange = { onChange(p.copy(vibratoDepth = it)) },
                                accentColor = AccentGoldBright,
                                knobSize = 48.dp,
                                valueText = "${p.vibratoDepth.toInt()}%"
                            )
                            RotaryKnob(
                                label = "RATE",
                                value = p.vibratoRate,
                                valueRange = 1f..12f,
                                defaultValue = 5.0f,
                                onValueChange = { onChange(p.copy(vibratoRate = it)) },
                                accentColor = Color(0xFF4CF7A8),
                                knobSize = 48.dp,
                                valueText = String.format("%.1fHz", p.vibratoRate)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            RotaryKnob(
                                label = "PRE-DLY",
                                value = p.vibratoPreDelayMs,
                                valueRange = 0f..500f,
                                defaultValue = 120f,
                                onValueChange = { onChange(p.copy(vibratoPreDelayMs = it)) },
                                accentColor = AccentGoldBright,
                                knobSize = 48.dp,
                                valueText = "${p.vibratoPreDelayMs.toInt()}ms"
                            )
                            RotaryKnob(
                                label = "MIX",
                                value = p.mix * 100f,
                                valueRange = 0f..100f,
                                defaultValue = 100f,
                                onValueChange = { onChange(p.copy(mix = it / 100f)) },
                                accentColor = Color(0xFF4CF7A8),
                                knobSize = 48.dp,
                                valueText = "${(p.mix * 100).toInt()}%"
                            )
                        }
                    }
                }

                // Bottom Interactive 12-Note Scale Strip (Emerald + Gold Luxury Keys)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF151A25))
                        .border(1.dp, AccentGoldBright.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    NOTE_NAMES.forEachIndexed { noteIdx, name ->
                        val relInterval = (noteIdx - p.rootNote + 12) % 12
                        val isInScale = activeIntervals.contains(relInterval)
                        val isRoot = noteIdx == p.rootNote
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    when {
                                        isRoot -> GoldButtonBrush
                                        isInScale -> Brush.verticalGradient(listOf(Color(0xFF2D374D), Color(0xFF1C2332)))
                                        else -> Brush.verticalGradient(listOf(Color(0xFF31373F), Color(0xFF121721)))
                                    }
                                )
                                .border(
                                    width = if (isRoot || isInScale) 0.9.dp else 0.5.dp,
                                    color = if (isRoot) Color(0xFFFFF0C4) else if (isInScale) AccentCyan.copy(alpha = 0.7f) else Color(0xFF4A545F),
                                    shape = RoundedCornerShape(4.dp)
                                )
                                .clickable {
                                    val nextSet = if (isInScale) {
                                        if (activeIntervals.size > 1) activeIntervals - relInterval else activeIntervals
                                    } else {
                                        activeIntervals + relInterval
                                    }
                                    onChange(p.copy(enabledNotes = nextSet))
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = name,
                                fontFamily = JetBrainsMonoFont,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isRoot) Color(0xFF1A1306) else if (isInScale) Color.White else Color(0xFF5D8A7D)
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun TuneAmberPillSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontFamily = SpaceGroteskFont, fontSize = 8.sp, color = TextSecondary, fontWeight = FontWeight.SemiBold)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF3A1E08))
                    .border(0.7.dp, TuneOrangeBar, RoundedCornerShape(4.dp))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(valueText, fontFamily = JetBrainsMonoFont, fontSize = 7.8.sp, color = AccentGoldBright, fontWeight = FontWeight.Bold)
            }
        }
        GoldHorizontalSlider(
            value = value,
            valueRange = range,
            onValueChange = onChange,
            trackColor = Color(0xFF281247),
            activeColor = TuneOrangeBar,
            height = 18.dp
        )
    }
}

/**
 * Integrated GRAND TUNE PRO Clip Editor (matching IMG-20261224-WA1107_8b48e6d0.jpg):
 * - Emerald Luxury left sidebar
 * - Royal Purple / Gold top bar with zoom, AUTO EDIT, Pencil / Scissors / Glue tools, Play, Close
 * - Vertical piano roll left
 * - Dark navy grid with real gray waveform + glowing AMBER/ORANGE editable pitch bars + thin black pitch trace curve
 * - Strictly part of Grand Tune Pro — NOT a separate FX module!
 */
@Composable
private fun GrandTuneClipEditorScreen(
    track: StudioTrack,
    clip: AudioClip?,
    playheadSec: Double,
    params: GrandTuneParams,
    pitchBlocks: List<PitchNoteBlock>,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onSeek: ((Double) -> Unit)?,
    onUpdateFx: ((TrackFxChain) -> TrackFxChain) -> Unit,
    onMovePitchBlock: (String, Int) -> Unit,
    onSetPitchBlocks: ((List<PitchNoteBlock>) -> Unit)? = null,
    onAutoDetectKey: () -> Unit = {},
    onCloseEditor: () -> Unit,
    modifier: Modifier = Modifier
) {
    val initialClipBlocks = remember(clip?.id, clip?.samples?.size) {
        if (clip != null) extractPitchBlocksFromClip(clip, 30) else emptyList()
    }
    val hasRealClipBlocks = initialClipBlocks.isNotEmpty()
    val baseFallbackBlocks = remember(clip?.id, hasRealClipBlocks) {
        if (!hasRealClipBlocks) pitchBlocks else emptyList()
    }

    var localOffsets by remember(clip?.id) { mutableStateOf(mapOf<String, Int>()) }
    var autoEditedIds by remember(clip?.id) { mutableStateOf(setOf<String>()) }
    var manualEditedIds by remember(clip?.id) { mutableStateOf(setOf<String>()) }
    var selectedBlockId by remember(clip?.id) { mutableStateOf<String?>(null) }
    var activeTool by remember { mutableIntStateOf(0) } // 0=Select/Drag, 1=Pencil, 2=Scissors, 3=Glue
    var editStatus by remember(clip?.id) {
        mutableStateOf("Drag orange pitch bars up/down or tap AUTO EDIT")
    }

    val effectiveScaleNotes = if (params.autoDetect) params.scale.intervals else params.enabledNotes.ifEmpty { params.scale.intervals }
    val displayBlocks = if (hasRealClipBlocks) {
        initialClipBlocks.map { b -> b.copy(midiNote = (b.midiNote + (localOffsets[b.id] ?: 0)).coerceIn(40, 72)) }
    } else pitchBlocks
    val clipBars = remember(clip?.id, clip?.samples?.size, clip?.peaks?.size) {
        if (clip != null) computeClipBars(clip, 140) else FloatArray(0)
    }
    val totalSec = (clip?.durationSec?.toFloat() ?: 7.0f).coerceIn(1.5f, 60f)

    fun applyManualDelta(blockId: String, delta: Int) {
        if (hasRealClipBlocks) {
            val base = initialClipBlocks.find { it.id == blockId } ?: return
            val nextOff = ((localOffsets[blockId] ?: 0) + delta).coerceIn(40 - base.midiNote, 72 - base.midiNote)
            localOffsets = localOffsets + (blockId to nextOff)
            manualEditedIds = manualEditedIds + blockId
            autoEditedIds = autoEditedIds - blockId
            val fm = (base.midiNote + nextOff).coerceIn(40, 72)
            editStatus = "Adjusted: ${NOTE_NAMES[fm % 12]}${fm / 12 - 1}"
        } else {
            onMovePitchBlock(blockId, delta)
            manualEditedIds = manualEditedIds + blockId
        }
    }

    fun runAutoEdit() {
        val src = if (hasRealClipBlocks) initialClipBlocks else pitchBlocks
        val deltas = computeAutoEditedOffsets(src, params.rootNote, effectiveScaleNotes)
        val changed = deltas.filterValues { it != 0 }.keys
        if (hasRealClipBlocks) {
            localOffsets = deltas
        } else if (onSetPitchBlocks != null) {
            onSetPitchBlocks(src.map { b -> b.copy(midiNote = (b.midiNote + (deltas[b.id] ?: 0)).coerceIn(40, 72)) })
        }
        autoEditedIds = changed
        manualEditedIds = emptySet()
        onUpdateFx { it.copy(grandTune = params.copy(enabled = true, enabledNotes = effectiveScaleNotes, retuneTimeMs = 18f, retuneAmount = 0.90f)) }
        editStatus = "AUTO EDIT: ${changed.size} notes snapped to ${NOTE_NAMES[params.rootNote]} ${params.scale.label}"
    }

    fun resetAll() {
        if (hasRealClipBlocks) localOffsets = emptyMap()
        else if (onSetPitchBlocks != null && baseFallbackBlocks.isNotEmpty()) onSetPitchBlocks(baseFallbackBlocks)
        autoEditedIds = emptySet()
        manualEditedIds = emptySet()
        selectedBlockId = null
        editStatus = "Reset to original clip pitch"
    }

    Row(modifier = modifier.fillMaxSize().background(RoyalPurpleDeep)) {
        EmeraldPluginSidebar(
            brandTitle = "CLIP EDITOR",
            brandSubtitle = "GRAND TUNE PRO",
            presets = listOf(
                EmeraldPresetItem("Natural Tune", "Light snap"),
                EmeraldPresetItem("Tight Pop", "Centered pitch"),
                EmeraldPresetItem("Hard Trap", "Zero drift"),
                EmeraldPresetItem("Smooth Curve", "Soft transitions")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { runAutoEdit() },
            modifier = Modifier.width(118.dp)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .border(1.3.dp, GoldBorderBrush, androidx.compose.ui.graphics.RectangleShape)
        ) {
            // Purple + Gold Clip Editor Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .background(Brush.horizontalGradient(listOf(RoyalPurpleMid, RoyalPurpleGlow.copy(alpha = 0.7f), RoyalPurpleMid)))
                    .border(0.8.dp, AccentAmberSoft)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (isPlaying) AccentGreen else Color(0xFF1A0936))
                        .border(1.dp, AccentGoldBright, CircleShape)
                        .clickable(onClick = onTogglePlay),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = if (isPlaying) ChassisDeep else AccentGreen,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    clip?.name ?: track.name,
                    fontFamily = PlayfairDisplayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = AccentGoldBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 100.dp)
                )

                // Tool Icons: Drag / Pencil / Scissors / Glue
                ClipToolChip(Icons.Filled.OpenWith, "Drag", activeTool == 0) { activeTool = 0 }
                ClipToolChip(Icons.Filled.Edit, "Pencil", activeTool == 1) { activeTool = 1 }
                ClipToolChip(Icons.Filled.ContentCut, "Split", activeTool == 2) { activeTool = 2 }
                ClipToolChip(Icons.Filled.Link, "Glue", activeTool == 3) { activeTool = 3 }

                Spacer(Modifier.weight(1f))

                LuxuryTogglePill("AUTO KEY", false, onAutoDetectKey)
                LuxuryGoldButton("AUTO EDIT", ::runAutoEdit, height = 26.dp, fontSize = 9, modifier = Modifier.testTag("pitch_editor_auto_edit_btn"))

                val sel = selectedBlockId?.let { id -> displayBlocks.find { it.id == id } }
                if (sel != null) {
                    ClipToolChip(Icons.Filled.ArrowDownward, "-1", false) { applyManualDelta(sel.id, -1) }
                    ClipToolChip(Icons.Filled.ArrowUpward, "+1", false) { applyManualDelta(sel.id, 1) }
                }
                if (localOffsets.isNotEmpty() || autoEditedIds.isNotEmpty() || manualEditedIds.isNotEmpty()) {
                    LuxuryTogglePill("RESET", false, ::resetAll)
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF1A0936))
                        .border(0.9.dp, AccentAmberSoft, RoundedCornerShape(6.dp))
                        .clickable(onClick = onCloseEditor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Back to Grand Tune", tint = AccentGoldBright, modifier = Modifier.size(16.dp))
                }
            }

            // Status strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .background(Color(0xFF120626))
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "KEY: ${NOTE_NAMES[params.rootNote]} ${params.scale.label.uppercase()}   •   $editStatus",
                    fontSize = 8.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val selInfo = selectedBlockId?.let { id -> displayBlocks.find { it.id == id } }?.let { b ->
                    val name = "${NOTE_NAMES[b.midiNote % 12]}${b.midiNote / 12 - 1}"
                    val off = localOffsets[b.id] ?: 0
                    val offTxt = if (off == 0) "0st" else String.format("%+dst", off)
                    "SEL $name ($offTxt)  •  "
                } ?: ""
                Text(
                    "${selInfo}${displayBlocks.size} notes",
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 8.sp,
                    color = TuneOrangeBar
                )
            }

            // Main Piano Roll + Dark Navy Grid + Gray Waveform + Glowing Orange Pitch Bars + Black Trace Curve
            val minMidi = displayBlocks.minOfOrNull { it.midiNote }?.minus(3)?.coerceIn(36, 52) ?: 45
            val maxMidi = (minMidi + 15).coerceAtMost(72)
            val notesDesc = (maxMidi downTo minMidi).toList()
            val rowCount = notesDesc.size.coerceAtLeast(1)

            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Vertical Piano Roll Left
                Column(modifier = Modifier.width(42.dp).fillMaxHeight()) {
                    notesDesc.forEach { midi ->
                        val n = NOTE_NAMES[midi % 12]
                        val isSharp = n.contains("#")
                        val inScale = ((midi - params.rootNote) % 12 + 12) % 12 in effectiveScaleNotes
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .background(
                                    when {
                                        isSharp -> Color(0xFF181426)
                                        inScale -> Color(0xFFF3ECDC)
                                        else -> Color(0xFFD5CEBE)
                                    }
                                )
                                .border(0.4.dp, Color(0xFF392F50)),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (!isSharp) {
                                Text(
                                    "$n${midi / 12 - 1}",
                                    fontSize = 7.2.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (inScale) Color(0xFF281247) else Color(0xFF6B6575),
                                    modifier = Modifier.padding(start = 3.dp)
                                )
                            }
                        }
                    }
                }

                // Dark Navy Waveform + Editable Orange Bars Canvas
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(Color(0xFF0A1024))
                        .clipToBounds()
                        .pointerInput(clip?.id, clip?.startSec, totalSec) {
                            detectTapGestures { pos ->
                                if (clip != null) {
                                    val frac = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    onSeek?.invoke(clip.startSec + frac * totalSec)
                                }
                            }
                        }
                ) {
                    val areaW = maxWidth
                    val areaH = maxHeight
                    val rowH = areaH / rowCount

                    // Grid lines + background gray waveform + black continuous pitch trace curve
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        for (i in 0..rowCount) {
                            val y = i * (size.height / rowCount)
                            drawLine(Color(0xFF182442), Offset(0f, y), Offset(size.width, y), 0.7f)
                        }
                        val beatCols = 16
                        for (c in 0..beatCols) {
                            val x = c * (size.width / beatCols)
                            drawLine(
                                if (c % 4 == 0) Color(0xFF2B3D6B) else Color(0xFF141E38),
                                Offset(x, 0f), Offset(x, size.height),
                                if (c % 4 == 0) 1.2f else 0.7f
                            )
                        }
                        // Background subtle gray vocal waveform
                        if (clipBars.isNotEmpty()) {
                            val cy = size.height / 2f
                            val step = size.width / clipBars.size.toFloat()
                            clipBars.forEachIndexed { i, amp ->
                                val h = amp * size.height * 0.72f
                                drawLine(
                                    color = Color(0xFF8C96AD).copy(alpha = 0.22f),
                                    start = Offset(i * step, cy - h / 2f),
                                    end = Offset(i * step, cy + h / 2f),
                                    strokeWidth = (step * 0.55f).coerceAtLeast(1f)
                                )
                            }
                        }
                        // Compact black pitch curve connecting centers of bars cleanly (no overflowing lines!)
                        val sorted = displayBlocks.sortedBy { it.startSec }
                        if (sorted.size >= 2) {
                            val curvePath = Path()
                            sorted.forEachIndexed { idx, b ->
                                val rowIdx = (maxMidi - b.midiNote).coerceIn(0, rowCount - 1)
                                val bx = ((b.startSec + b.durationSec * 0.5f) / totalSec).coerceIn(0f, 1f) * size.width
                                val by = (rowIdx + 0.5f) * (size.height / rowCount)
                                if (idx == 0) curvePath.moveTo(bx, by) else curvePath.lineTo(bx, by)
                            }
                            drawPath(
                                path = curvePath,
                                color = Color.Black.copy(alpha = 0.75f),
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        // Playhead
                        if (clip != null) {
                            val rel = ((playheadSec - clip.startSec) / totalSec).toFloat()
                            if (rel in 0f..1f) {
                                val px = rel * size.width
                                drawLine(AccentGoldBright, Offset(px, 0f), Offset(px, size.height), strokeWidth = 2.dp.toPx())
                            }
                        }
                    }

                    // Interactive Glowing Amber/Orange Editable Pitch Bars
                    displayBlocks.forEach { block ->
                        val rowIdx = (maxMidi - block.midiNote).coerceIn(0, rowCount - 1)
                        val startFrac = (block.startSec / totalSec).coerceIn(0f, 0.96f)
                        val widthFrac = (block.durationSec / totalSec).coerceIn(0.025f, 1f - startFrac)
                        val isSel = block.id == selectedBlockId
                        val isAuto = block.id in autoEditedIds
                        val isMan = block.id in manualEditedIds
                        var dragAccum by remember(block.id) { mutableFloatStateOf(0f) }

                        val barBrush = when {
                            isAuto -> Brush.verticalGradient(listOf(Color(0xFF63FFA8), Color(0xFF17A85E)))
                            isMan -> Brush.verticalGradient(listOf(Color(0xFF8BE9FF), Color(0xFF2196F3)))
                            else -> Brush.verticalGradient(listOf(Color(0xFFFFC15E), TuneOrangeBar, Color(0xFFD96D00)))
                        }

                        Box(
                            modifier = Modifier
                                .offset(x = areaW * startFrac, y = rowH * rowIdx + 1.dp)
                                .width((areaW * widthFrac).coerceAtLeast(14.dp))
                                .height((rowH - 2.dp).coerceAtLeast(10.dp))
                                .clip(RoundedCornerShape(4.dp))
                                .background(barBrush)
                                .border(
                                    width = if (isSel) 1.6.dp else 0.8.dp,
                                    color = if (isSel) Color.White else Color(0xFFFFE7BA),
                                    shape = RoundedCornerShape(4.dp)
                                )
                                .clickable { selectedBlockId = block.id }
                                .pointerInput(block.id, rowH) {
                                    detectVerticalDragGestures(
                                        onDragStart = {
                                            selectedBlockId = block.id
                                            dragAccum = 0f
                                        },
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            dragAccum += dragAmount
                                            val stepPx = 24f
                                            if (abs(dragAccum) >= stepPx) {
                                                val steps = (-dragAccum / stepPx).toInt()
                                                dragAccum += steps * stepPx
                                                if (steps != 0) applyManualDelta(block.id, steps)
                                            }
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${NOTE_NAMES[block.midiNote % 12]}",
                                fontSize = 6.8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF241000),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClipToolChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(if (active) GoldButtonBrush else Brush.verticalGradient(listOf(Color(0xFF2A1250), Color(0xFF1A0936))))
            .border(0.9.dp, if (active) Color(0xFFFFEBB8) else AccentAmberSoft.copy(alpha = 0.6f), RoundedCornerShape(5.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = desc,
            tint = if (active) Color(0xFF1A1408) else AccentGoldBright,
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
private fun InlineCycleDropdown(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(26.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xFF210C44))
            .border(0.9.dp, AccentAmberSoft.copy(alpha = 0.8f), RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = SpaceGroteskFont,
            fontSize = 7.2.sp,
            fontWeight = FontWeight.Bold,
            color = AccentAmber,
            maxLines = 1
        )
        Text(
            text = "$value ▾",
            fontFamily = JetBrainsMonoFont,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            color = AccentGoldBright,
            maxLines = 1
        )
    }
}
