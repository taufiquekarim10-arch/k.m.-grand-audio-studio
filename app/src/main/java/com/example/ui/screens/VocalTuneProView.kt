package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
 * Lightweight autocorrelation-free zero-crossing pitch note extractor so the Pitch Editor
 * shows real note blocks aligned directly over the user's actual audio clip!
 */
internal fun extractPitchBlocksFromClip(clip: AudioClip, maxSegments: Int = 36): List<PitchNoteBlock> {
    val samples = clip.samples
    if (samples.size < 2048 || clip.durationSec <= 0.1) return emptyList()
    val sr = clip.sampleRate.coerceAtLeast(16000)
    val clipDur = clip.durationSec.toFloat().coerceAtLeast(0.25f)
    val targetSlices = (clip.durationSec / 0.24).roundToInt().coerceIn(10, maxSegments.coerceIn(16, 40))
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

/**
 * Snaps a raw MIDI note strictly to the nearest pitch belonging to the target key/scale.
 */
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

/**
 * Automatically smooths isolated pitch glitches and snaps every vocal note block
 * to the nearest valid note in the active Key/Scale. Returns blockId -> semitone delta.
 */
private fun computeAutoEditedOffsets(
    blocks: List<PitchNoteBlock>,
    rootNote: Int,
    allowedIntervals: Set<Int>
): Map<String, Int> {
    if (blocks.isEmpty()) return emptyMap()
    val sorted = blocks.sortedBy { it.startSec }
    val smoothedMidi = sorted.map { it.midiNote }.toMutableList()
    // Remove isolated single-note glitch jumps (> 5 semitones away from close neighbors)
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
        val delta = (snapped - block.midiNote).coerceIn(-12, 12)
        out[block.id] = delta
    }
    return out
}

/**
 * Reusable interactive Audio Clip waveform + playhead preview shown inside BOTH
 * regular VOCAL TUNE (Lite) and GRAND TUNE PRO so users always see which exact clip & spot they're tuning.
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
            .background(Color(0xFF10141E))
            .border(1.dp, Color(0xFF2E384E), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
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
                        "CLIP: ${clip.name}  (${String.format("%.1f", clip.startSec)}s – ${String.format("%.1f", clip.endSec)}s)"
                    } else {
                        "TRACK: $trackName — No clip recorded yet"
                    },
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (clip != null) TextPrimary else TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (detectedPitchNote in 0..127) {
                    val noteLabel = "${NOTE_NAMES[detectedPitchNote % 12]}${detectedPitchNote / 12 - 1} (${detectedPitchHz.toInt()} Hz)"
                    Text(noteLabel, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = AccentGreen)
                }
                if (onAutoDetectKey != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(AccentGreen.copy(alpha = 0.2f))
                            .border(0.8.dp, AccentGreen, RoundedCornerShape(4.dp))
                            .clickable(onClick = onAutoDetectKey)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("clip_strip_auto_key_btn")
                    ) {
                        Text("AUTO KEY", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = AccentGreen)
                    }
                }
                if (onOpenPitchEditor != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(accentColor.copy(alpha = 0.2f))
                            .border(0.8.dp, accentColor, RoundedCornerShape(4.dp))
                            .clickable(onClick = onOpenPitchEditor)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("EDIT CLIP", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = accentColor)
                    }
                }
            }
        }

        if (clip != null) {
            val bars = remember(clip.id, clip.samples.size, clip.peaks.size) { computeClipBars(clip, 100) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF0A0D14))
                    .border(0.75.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                    .pointerInput(clip.id, clip.startSec, clip.durationSec) {
                        detectTapGestures { pos ->
                            val frac = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            onSeek?.invoke(clip.startSec + frac * clip.durationSec)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize().clipToBounds().padding(horizontal = 4.dp, vertical = 3.dp)) {
                    val cy = size.height / 2f
                    val step = size.width / bars.size.toFloat()
                    val barW = (step * 0.62f).coerceAtLeast(1.5f)
                    bars.forEachIndexed { i, amp ->
                        val h = (amp * size.height * 0.85f).coerceIn(2f, size.height * 0.90f)
                        val x = i * step
                        drawLine(
                            color = accentColor.copy(alpha = 0.50f + amp * 0.45f),
                            start = Offset(x, cy - h / 2f),
                            end = Offset(x, cy + h / 2f),
                            strokeWidth = barW,
                            cap = StrokeCap.Round
                        )
                    }
                    val rel = ((playheadSec - clip.startSec) / clip.durationSec.coerceAtLeast(0.05)).toFloat()
                    if (rel in 0f..1f) {
                        val px = (rel * size.width).coerceIn(0f, size.width)
                        drawLine(AccentGreen, Offset(px, 0f), Offset(px, size.height), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                        drawCircle(AccentGreen, radius = 2.5.dp.toPx(), center = Offset(px, 2.5.dp.toPx()))
                    }
                }
            }
        }
    }
}

/**
 * Full-featured Grand Tune Pro screen & real-clip Pitch Editor.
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
        PitchEditorScreen(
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

    Row(modifier = modifier.fillMaxSize().background(Color(0xFF10141E))) {
        FxTrackSidebar(
            track = track,
            effectEnabled = p.enabled,
            onTogglePower = { onUpdateFx { it.copy(grandTune = p.copy(enabled = !p.enabled)) } },
            onUpdateTrack = { tr -> onUpdateTrack(track.id, tr) },
            onOpenFxGrid = onOpenFxGrid
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Top section: Retune Time knob | Center Header/Key/Scale/Meter | Amount knob
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RotaryKnob(
                    label = "Retune Time",
                    value = p.retuneTimeMs,
                    valueRange = 0f..250f,
                    defaultValue = 25f,
                    onValueChange = { v -> onUpdateFx { it.copy(grandTune = p.copy(retuneTimeMs = v)) } },
                    accentColor = AccentAmber,
                    knobSize = 78.dp,
                    valueText = "${p.retuneTimeMs.toInt()}",
                    showValueInside = true
                )

                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "GRAND TUNE PRO",
                            style = MaterialTheme.typography.titleMedium,
                            color = AccentGoldBright,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF1E2535))
                                    .border(1.dp, AccentAmber, RoundedCornerShape(4.dp))
                                    .clickable { onToggleEditorMode(true) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .testTag("open_pitch_editor_btn"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.EditNote, contentDescription = "Pitch Editor", tint = AccentAmber, modifier = Modifier.size(15.dp))
                                Text("Editor", style = MaterialTheme.typography.labelSmall, color = AccentAmber, fontWeight = FontWeight.Bold)
                            }
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (state.isPlaying) AccentGreen else Color(0xFF1E2535))
                                    .border(1.dp, Color(0xFF333E54), RoundedCornerShape(4.dp))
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
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF1E2535))
                                    .border(1.dp, Color(0xFF333E54), RoundedCornerShape(4.dp))
                                    .clickable(onClick = onClose),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Close Tune Pro", tint = TextPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InlineCycleDropdown("Key", NOTE_NAMES[p.rootNote], Modifier.weight(1f)) {
                            onUpdateFx { it.copy(grandTune = p.copy(rootNote = (p.rootNote + 1) % 12)) }
                        }
                        InlineCycleDropdown("Scale", p.scale.label, Modifier.weight(1f)) {
                            val vals = MusicalScale.entries
                            val next = vals[(vals.indexOf(p.scale) + 1) % vals.size]
                            onUpdateFx { it.copy(grandTune = p.copy(scale = next, enabledNotes = next.intervals)) }
                        }
                        Box(
                            modifier = Modifier
                                .height(28.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(AccentGreen.copy(alpha = 0.2f))
                                .border(1.dp, AccentGreen, RoundedCornerShape(4.dp))
                                .clickable(onClick = onAutoDetectKey)
                                .padding(horizontal = 8.dp)
                                .testTag("auto_key_detect_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("AUTO KEY", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = AccentGreen, maxLines = 1)
                        }
                    }

                    VocalTuneMeterBars(
                        detectedNote = state.meters.detectedPitchNote,
                        detectedHz = state.meters.detectedPitchHz,
                        rootNote = p.rootNote,
                        scale = p.scale,
                        modifier = Modifier.fillMaxWidth().weight(1f)
                    )
                }

                RotaryKnob(
                    label = "Amount",
                    value = p.retuneAmount * 100f,
                    valueRange = 0f..100f,
                    defaultValue = 100f,
                    onValueChange = { v -> onUpdateFx { it.copy(grandTune = p.copy(retuneAmount = v / 100f)) } },
                    accentColor = AccentAmber,
                    knobSize = 78.dp,
                    valueText = "${(p.retuneAmount * 100).toInt()}",
                    showValueInside = true
                )
            }

            // REAL AUDIO CLIP PREVIEW directly inside Grand Tune Pro!
            ClipPitchPreviewStrip(
                trackName = track.name,
                clip = activeClip,
                playheadSec = state.playheadSec,
                detectedPitchNote = state.meters.detectedPitchNote,
                detectedPitchHz = state.meters.detectedPitchHz,
                accentColor = AccentAmber,
                onSeek = onSeek,
                onOpenPitchEditor = { onToggleEditorMode(true) },
                onAutoDetectKey = onAutoDetectKey
            )

            // Vibrato Row
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF171C28))
                    .border(1.dp, Color(0xFF2B354A))
                    .padding(vertical = 3.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    RotaryKnob("Depth", p.vibratoDepth, 0f..100f, 0f, { v -> onUpdateFx { it.copy(grandTune = p.copy(vibratoDepth = v)) } }, AccentAmber, knobSize = 40.dp, valueText = "${p.vibratoDepth.toInt()}", showValueInside = true)
                    RotaryKnob("Rate", p.vibratoRate, 1f..12f, 5f, { v -> onUpdateFx { it.copy(grandTune = p.copy(vibratoRate = v)) } }, AccentAmber, knobSize = 40.dp, valueText = String.format("%.1f", p.vibratoRate), showValueInside = true)
                    RotaryKnob("Pre Delay", p.vibratoPreDelayMs, 0f..2000f, 1000f, { v -> onUpdateFx { it.copy(grandTune = p.copy(vibratoPreDelayMs = v)) } }, AccentAmber, knobSize = 40.dp, valueText = "${p.vibratoPreDelayMs.toInt()}", showValueInside = true)
                    RotaryKnob("Rate Delay", p.vibratoRateDelayMs, 0f..1000f, 0f, { v -> onUpdateFx { it.copy(grandTune = p.copy(vibratoRateDelayMs = v)) } }, AccentAmber, knobSize = 40.dp, valueText = "${p.vibratoRateDelayMs.toInt()}", showValueInside = true)
                }
            }

            PianoScaleRoll(
                rootNote = p.rootNote,
                enabledNotes = if (p.autoDetect) p.scale.intervals else p.enabledNotes,
                detectedNote = state.meters.detectedPitchNote,
                onToggleNote = { rel ->
                    val cur = if (p.autoDetect) p.scale.intervals else p.enabledNotes
                    val next = if (cur.contains(rel)) cur - rel else cur + rel
                    onUpdateFx { it.copy(grandTune = p.copy(autoDetect = false, enabledNotes = next)) }
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .background(Color(0xFF0C1018))
                    .border(1.dp, Color(0xFF2B354A))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                PatchNodeBox("IN", false) {}
                PatchWire()
                PatchNodeBox("Grand Tune", p.enabled) {}
                PatchWire()
                PatchNodeBox("Reverb", track.fx.grandReverb.enabled || track.fx.stereoReverb.enabled) { onSelectFx(FxType.GRAND_REVERB) }
                PatchWire()
                PatchNodeBox("Delay", track.fx.grandDelay.enabled || track.fx.pingPongDelay.enabled) { onSelectFx(FxType.GRAND_DELAY) }
                PatchWire()
                PatchNodeBox("EQ", track.fx.grandEq.enabled || track.fx.peq2.enabled) { onSelectFx(FxType.GRAND_EQ) }
                PatchWire()
                PatchNodeBox("Comp", track.fx.grandCompressor.enabled || track.fx.compressor.enabled) { onSelectFx(FxType.GRAND_COMPRESSOR) }
                PatchWire()
                PatchNodeBox("OUT", false) {}
            }
        }
    }
}

/**
 * Full-screen Pitch Editor showing the REAL audio clip waveform, exact clip start/end ruler,
 * live playhead line, and draggable pitch note blocks derived from the actual vocal recording!
 */
@Composable
private fun PitchEditorScreen(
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
    // Extract full real note blocks from the actual clip waveform; allow auto-edit + manual drag/tap adjustments
    val initialClipBlocks = remember(clip?.id, clip?.samples?.size) {
        if (clip != null) extractPitchBlocksFromClip(clip, 36) else emptyList()
    }
    val hasRealClipBlocks = initialClipBlocks.isNotEmpty()
    val baseFallbackBlocks = remember(clip?.id, hasRealClipBlocks) {
        if (!hasRealClipBlocks) pitchBlocks else emptyList()
    }
    var localOffsets by remember(clip?.id) { mutableStateOf(mapOf<String, Int>()) }
    var autoEditedIds by remember(clip?.id) { mutableStateOf(setOf<String>()) }
    var manualEditedIds by remember(clip?.id) { mutableStateOf(setOf<String>()) }
    var selectedBlockId by remember(clip?.id) { mutableStateOf<String?>(null) }
    var editStatusText by remember(clip?.id) {
        mutableStateOf("Tap AUTO EDIT to snap notes in key, then drag or tap any bar to adjust")
    }

    val effectiveScaleNotes = if (params.autoDetect) params.scale.intervals else params.enabledNotes.ifEmpty { params.scale.intervals }

    val displayBlocks = if (hasRealClipBlocks) {
        initialClipBlocks.map { b -> b.copy(midiNote = (b.midiNote + (localOffsets[b.id] ?: 0)).coerceIn(40, 72)) }
    } else pitchBlocks

    val hasAnyEdits = localOffsets.values.any { it != 0 } || autoEditedIds.isNotEmpty() || manualEditedIds.isNotEmpty()

    val totalSec = (clip?.durationSec?.toFloat() ?: 7.0f).coerceIn(1.5f, 60f)
    val clipBars = remember(clip?.id, clip?.samples?.size, clip?.peaks?.size) {
        if (clip != null) computeClipBars(clip, 120) else FloatArray(0)
    }

    fun applyManualDelta(blockId: String, delta: Int) {
        if (hasRealClipBlocks) {
            val base = initialClipBlocks.find { it.id == blockId } ?: return
            val nextOff = ((localOffsets[blockId] ?: 0) + delta).coerceIn(40 - base.midiNote, 72 - base.midiNote)
            localOffsets = localOffsets + (blockId to nextOff)
            manualEditedIds = manualEditedIds + blockId
            autoEditedIds = autoEditedIds - blockId
            val finalMidi = (base.midiNote + nextOff).coerceIn(40, 72)
            val label = "${NOTE_NAMES[finalMidi % 12]}${finalMidi / 12 - 1}"
            editStatusText = "Manual: $label (${if (nextOff >= 0) "+$nextOff" else "$nextOff"} st)"
        } else {
            onMovePitchBlock(blockId, delta)
            manualEditedIds = manualEditedIds + blockId
            autoEditedIds = autoEditedIds - blockId
            editStatusText = "Manual pitch adjustment applied"
        }
    }

    fun resetSingleBlock(blockId: String) {
        if (hasRealClipBlocks) {
            localOffsets = localOffsets - blockId
            manualEditedIds = manualEditedIds - blockId
            autoEditedIds = autoEditedIds - blockId
            editStatusText = "Note restored to original pitch"
        } else {
            val orig = baseFallbackBlocks.find { it.id == blockId } ?: return
            onSetPitchBlocks?.invoke(pitchBlocks.map { if (it.id == blockId) orig else it })
            manualEditedIds = manualEditedIds - blockId
            autoEditedIds = autoEditedIds - blockId
            editStatusText = "Note restored to original pitch"
        }
    }

    fun runAutoEdit() {
        val sourceBlocks = if (hasRealClipBlocks) initialClipBlocks else pitchBlocks
        val deltas = computeAutoEditedOffsets(sourceBlocks, params.rootNote, effectiveScaleNotes)
        val changedIds = deltas.filterValues { it != 0 }.keys
        if (hasRealClipBlocks) {
            localOffsets = deltas
        } else if (onSetPitchBlocks != null) {
            val updated = sourceBlocks.map { b ->
                b.copy(midiNote = (b.midiNote + (deltas[b.id] ?: 0)).coerceIn(40, 72))
            }
            onSetPitchBlocks(updated)
        }
        autoEditedIds = changedIds
        manualEditedIds = emptySet()
        onUpdateFx {
            it.copy(
                grandTune = params.copy(
                    enabled = true,
                    enabledNotes = effectiveScaleNotes,
                    retuneTimeMs = 20f,
                    retuneAmount = 0.88f,
                    formantCorr = params.formantCorr.coerceAtLeast(0.80f)
                )
            )
        }
        val keyLabel = "${NOTE_NAMES[params.rootNote]} ${params.scale.label}"
        editStatusText = if (changedIds.isEmpty()) {
            "All notes already in $keyLabel — drag or tap any bar to customize"
        } else {
            "AUTO EDIT: ${changedIds.size} notes snapped → $keyLabel • Drag or tap to adjust"
        }
    }

    fun resetAllEdits() {
        if (hasRealClipBlocks) {
            localOffsets = emptyMap()
        } else if (onSetPitchBlocks != null && baseFallbackBlocks.isNotEmpty()) {
            onSetPitchBlocks(baseFallbackBlocks)
        }
        autoEditedIds = emptySet()
        manualEditedIds = emptySet()
        selectedBlockId = null
        editStatusText = "Reset to original pitch"
    }

    Column(modifier = modifier.fillMaxSize().background(Color(0xFF0E121B))) {
        // Top Header + Clip Name Badge + Amber Horizontal Pill Sliders + AUTO KEY / AUTO EDIT
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(Color(0xFF161B28))
                .border(1.dp, Color(0xFF2B354A))
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            IconButton(onClick = { onUpdateFx { it.copy(grandTune = params.copy(enabled = !params.enabled)) } }) {
                Icon(Icons.Filled.PowerSettingsNew, contentDescription = "Power", tint = if (params.enabled) AccentAmber else TextMuted)
            }
            IconButton(onClick = onTogglePlay) {
                Icon(
                    if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = AccentGreen
                )
            }
            // Clear clip badge so user ALWAYS sees which exact clip is loaded
            Column(
                modifier = Modifier
                    .widthIn(max = 108.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF0C1018))
                    .border(1.dp, AccentAmberSoft.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    clip?.name ?: track.name,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = AccentGoldBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (clip != null) "${String.format("%.1f", clip.startSec)}s–${String.format("%.1f", clip.endSec)}s" else "No clip yet",
                    fontSize = 7.5.sp,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
            Spacer(Modifier.weight(0.4f))
            RotaryKnob(
                label = "Retune",
                value = params.retuneTimeMs,
                valueRange = 0f..250f,
                defaultValue = 35f,
                onValueChange = { v -> onUpdateFx { it.copy(grandTune = params.copy(retuneTimeMs = v)) } },
                accentColor = AccentAmber,
                knobSize = 40.dp,
                valueText = "${params.retuneTimeMs.toInt()}ms",
                showValueInside = true
            )
            RotaryKnob(
                label = "Amount",
                value = params.retuneAmount * 100f,
                valueRange = 0f..100f,
                defaultValue = 80f,
                onValueChange = { v -> onUpdateFx { it.copy(grandTune = params.copy(retuneAmount = v / 100f)) } },
                accentColor = AccentGreen,
                knobSize = 40.dp,
                valueText = "${(params.retuneAmount * 100).toInt()}%",
                showValueInside = true
            )
            RotaryKnob(
                label = "Formant",
                value = params.formantCorr * 100f,
                valueRange = 0f..100f,
                defaultValue = 50f,
                onValueChange = { v -> onUpdateFx { it.copy(grandTune = params.copy(formantCorr = v / 100f)) } },
                accentColor = AccentCyan,
                knobSize = 40.dp,
                valueText = "${(params.formantCorr * 100).toInt()}%",
                showValueInside = true
            )
            Spacer(Modifier.weight(0.4f))
            Box(
                modifier = Modifier
                    .height(30.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(AccentGreen.copy(alpha = 0.2f))
                    .border(1.dp, AccentGreen, RoundedCornerShape(4.dp))
                    .clickable(onClick = onAutoDetectKey)
                    .padding(horizontal = 7.dp)
                    .testTag("pitch_editor_auto_key_btn"),
                contentAlignment = Alignment.Center
            ) {
                Text("AUTO KEY", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = AccentGreen, maxLines = 1)
            }
            Row(
                modifier = Modifier
                    .height(30.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(AccentAmber)
                    .border(1.dp, AccentGoldBright, RoundedCornerShape(4.dp))
                    .clickable(onClick = ::runAutoEdit)
                    .padding(horizontal = 8.dp)
                    .testTag("pitch_editor_auto_edit_btn"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(Icons.Filled.AutoFixHigh, contentDescription = "Auto Edit", tint = ChassisDeep, modifier = Modifier.size(13.dp))
                Text("AUTO EDIT", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = ChassisDeep, maxLines = 1)
            }
            IconButton(onClick = onCloseEditor) {
                Icon(Icons.Filled.Close, contentDescription = "Close Editor", tint = TextPrimary)
            }
        }

        // Slim Smart-Edit Sub-Toolbar: Key/Scale selectors | Status | Selected Note Nudge (-1/+1/ORIG) | Reset
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .background(Color(0xFF121722))
                .border(0.75.dp, Color(0xFF252E42))
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF1B2334))
                    .border(0.75.dp, Color(0xFF33415C), RoundedCornerShape(3.dp))
                    .clickable {
                        onUpdateFx { it.copy(grandTune = params.copy(rootNote = (params.rootNote + 1) % 12)) }
                    }
                    .padding(horizontal = 6.dp, vertical = 3.dp)
                    .testTag("pitch_editor_key_chip")
            ) {
                Text("KEY: ${NOTE_NAMES[params.rootNote]}", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = AccentGoldBright, maxLines = 1)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF1B2334))
                    .border(0.75.dp, Color(0xFF33415C), RoundedCornerShape(3.dp))
                    .clickable {
                        val vals = MusicalScale.entries
                        val next = vals[(vals.indexOf(params.scale) + 1) % vals.size]
                        onUpdateFx { it.copy(grandTune = params.copy(scale = next, enabledNotes = next.intervals)) }
                    }
                    .padding(horizontal = 6.dp, vertical = 3.dp)
                    .testTag("pitch_editor_scale_chip")
            ) {
                Text(params.scale.label.uppercase(), fontSize = 8.sp, fontWeight = FontWeight.Bold, color = AccentAmber, maxLines = 1)
            }

            // Legend dots (Auto vs Manual)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(modifier = Modifier.size(6.dp).clip(RoundedCornerShape(2.dp)).background(AccentGreen))
                Text("Auto", fontSize = 7.5.sp, color = TextSecondary, maxLines = 1)
                Box(modifier = Modifier.size(6.dp).clip(RoundedCornerShape(2.dp)).background(AccentCyan))
                Text("Manual", fontSize = 7.5.sp, color = TextSecondary, maxLines = 1)
            }

            Text(
                text = editStatusText,
                fontSize = 8.sp,
                color = if (autoEditedIds.isNotEmpty()) AccentGreen else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            // Fine nudge controls for the tapped note bar
            val selBlock = selectedBlockId?.let { id -> displayBlocks.find { it.id == id } }
            if (selBlock != null) {
                val selNoteLabel = "${NOTE_NAMES[selBlock.midiNote % 12]}${selBlock.midiNote / 12 - 1}"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(selNoteLabel, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = AccentCyan, maxLines = 1)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFF1E293B))
                            .border(0.75.dp, AccentCyan, RoundedCornerShape(3.dp))
                            .clickable { applyManualDelta(selBlock.id, -1) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("pitch_editor_nudge_down_btn")
                    ) {
                        Text("-1", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFF1E293B))
                            .border(0.75.dp, AccentCyan, RoundedCornerShape(3.dp))
                            .clickable { applyManualDelta(selBlock.id, 1) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("pitch_editor_nudge_up_btn")
                    ) {
                        Text("+1", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    }
                    if ((localOffsets[selBlock.id] ?: 0) != 0 || selBlock.id in autoEditedIds || selBlock.id in manualEditedIds) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFF28201E))
                                .border(0.75.dp, AccentAmberSoft, RoundedCornerShape(3.dp))
                                .clickable { resetSingleBlock(selBlock.id) }
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                .testTag("pitch_editor_note_orig_btn")
                        ) {
                            Text("ORIG", fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = AccentAmber)
                        }
                    }
                }
            }

            if (hasAnyEdits) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF2A1B1D))
                        .border(0.75.dp, Color(0xFFEF4444).copy(alpha = 0.7f), RoundedCornerShape(3.dp))
                        .clickable(onClick = ::resetAllEdits)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                        .testTag("pitch_editor_reset_btn")
                ) {
                    Text("RESET", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFCA5A5), maxLines = 1)
                }
            }
        }

        // Main Pitch Grid with REAL Clip Time Ruler & Waveform
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val minMidi = displayBlocks.minOfOrNull { it.midiNote }?.minus(3)?.coerceIn(36, 52) ?: 45
            val maxMidi = (minMidi + 15).coerceAtMost(72)
            val notesDesc = (maxMidi downTo minMidi).toList()

            Column(modifier = Modifier.width(42.dp).fillMaxHeight()) {
                Spacer(Modifier.height(18.dp))
                notesDesc.forEach { midi ->
                    val n = NOTE_NAMES[midi % 12]
                    val isSharp = n.contains("#")
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(if (isSharp) Color(0xFF151923) else Color(0xFFDCD8CE))
                            .border(0.5.dp, Color(0xFF333D52)),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (!isSharp) {
                            Text(
                                text = "$n${midi / 12 - 1}",
                                fontSize = 7.5.sp,
                                color = Color(0xFF1B1F2A),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 3.dp)
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                // Real clip time ruler (tap to seek playhead!)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .background(Color(0xFF1A2232))
                        .border(0.75.dp, Color(0xFF2D384E))
                        .pointerInput(clip?.startSec, totalSec) {
                            detectTapGestures { pos ->
                                val frac = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val base = clip?.startSec ?: 0.0
                                onSeek?.invoke(base + frac * totalSec)
                            }
                        }
                ) {
                    val ticks = 6
                    Row(modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        for (t in 0..ticks) {
                            val secLabel = (clip?.startSec ?: 0.0) + (t.toFloat() / ticks) * totalSec
                            Text(String.format("%.1fs", secLabel), fontSize = 8.sp, color = AccentGoldBright)
                        }
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clipToBounds()
                        .background(Color(0xFF111621))
                ) {
                    val midiSpan = (maxMidi - minMidi + 1).toFloat()
                    val laneH = maxHeight / midiSpan
                    val pxPerSec = maxWidth / totalSec

                    Canvas(modifier = Modifier.fillMaxSize().clipToBounds()) {
                        for (r in 0..midiSpan.toInt()) {
                            val y = (r / midiSpan) * size.height
                            drawLine(Color(0xFF1F2738), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                        }
                        val secTicks = 6
                        for (s in 0..secTicks) {
                            val x = (s.toFloat() / secTicks) * size.width
                            drawLine(Color(0xFF29344A), Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
                        }

                        // Full rich waveform bars across the entire clip behind the note blocks
                        if (clipBars.isNotEmpty()) {
                            val step = size.width / clipBars.size.toFloat()
                            val barW = (step * 0.62f).coerceAtLeast(1.5f)
                            val cy = size.height / 2f
                            clipBars.forEachIndexed { i, amp ->
                                val h = (amp * size.height * 0.70f).coerceIn(3f, size.height * 0.74f)
                                val x = i * step
                                drawLine(
                                    color = AccentAmber.copy(alpha = 0.24f),
                                    start = Offset(x, cy - h / 2f),
                                    end = Offset(x, cy + h / 2f),
                                    strokeWidth = barW,
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        // Subtle short pitch-center indicator strictly inside each note block's own bounds
                        // (no long wild lines crossing across gaps or screen edges!)
                        displayBlocks.forEach { block ->
                            val bx1 = ((block.startSec / totalSec) * size.width).coerceIn(0f, size.width)
                            val bx2 = (((block.startSec + block.durationSec) / totalSec) * size.width).coerceIn(bx1, size.width)
                            val by = ((maxMidi - block.midiNote + 0.5f) / midiSpan) * size.height
                            if (bx2 - bx1 > 4f) {
                                drawLine(
                                    color = AccentGoldBright.copy(alpha = 0.72f),
                                    start = Offset(bx1 + 2f, by),
                                    end = Offset(bx2 - 2f, by),
                                    strokeWidth = 1.4.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        // Live Playhead line synced to the real clip position
                        val relPlay = ((playheadSec - (clip?.startSec ?: 0.0)) / totalSec).toFloat()
                        if (relPlay in 0f..1f) {
                            val px = (relPlay * size.width).coerceIn(0f, size.width)
                            drawLine(AccentGreen, Offset(px, 0f), Offset(px, size.height), strokeWidth = 2.dp.toPx())
                        }
                    }

                    // Full-length draggable & tappable Champagne-Gold Note Blocks strictly clamped inside the screen
                    displayBlocks.forEach { block ->
                        val rowIdx = (maxMidi - block.midiNote).coerceIn(0, midiSpan.toInt() - 1)
                        val startFrac = (block.startSec / totalSec).coerceIn(0f, 0.98f)
                        val xDp = maxWidth * startFrac
                        val maxRemain = (maxWidth - xDp).coerceAtLeast(18.dp)
                        val wDp = (pxPerSec * block.durationSec).coerceIn(18.dp, maxRemain)
                        val isAuto = block.id in autoEditedIds
                        val isManual = block.id in manualEditedIds
                        val isSelected = block.id == selectedBlockId
                        val borderCol = when {
                            isSelected -> Color.White
                            isManual -> AccentCyan
                            isAuto -> AccentGreen
                            else -> Color(0xFF151820)
                        }
                        var dragAccum by remember(block.id) { mutableFloatStateOf(0f) }
                        Box(
                            modifier = Modifier
                                .offset(x = xDp, y = laneH * rowIdx + 1.dp)
                                .width(wDp)
                                .height((laneH - 2.dp).coerceAtLeast(14.dp))
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (isSelected) AccentGoldBright else AccentAmber)
                                .border(if (isSelected) 1.5.dp else 1.dp, borderCol, RoundedCornerShape(4.dp))
                                .pointerInput(block.id) {
                                    detectTapGestures {
                                        selectedBlockId = if (selectedBlockId == block.id) null else block.id
                                    }
                                }
                                .pointerInput(block.id) {
                                    detectVerticalDragGestures(
                                        onDragStart = { selectedBlockId = block.id },
                                        onDragEnd = { dragAccum = 0f },
                                        onVerticalDrag = { change, dy ->
                                            change.consume()
                                            dragAccum += dy
                                            val stepPx = laneH.toPx().coerceAtLeast(16f)
                                            if (dragAccum <= -stepPx) {
                                                applyManualDelta(block.id, 1)
                                                dragAccum = 0f
                                            } else if (dragAccum >= stepPx) {
                                                applyManualDelta(block.id, -1)
                                                dragAccum = 0f
                                            }
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isAuto || isManual) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth()
                                        .height(2.5.dp)
                                        .background(if (isManual) AccentCyan else AccentGreen)
                                )
                            }
                            Text(
                                text = "${NOTE_NAMES[block.midiNote % 12]}${block.midiNote / 12 - 1}",
                                fontSize = 7.sp,
                                color = Color(0xFF151820),
                                fontWeight = FontWeight.Bold,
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
fun FxTrackSidebar(
    track: StudioTrack,
    effectEnabled: Boolean,
    onTogglePower: () -> Unit,
    onUpdateTrack: ((StudioTrack) -> StudioTrack) -> Unit,
    onOpenFxGrid: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(108.dp)
            .fillMaxHeight()
            .background(Color(0xFF151924))
            .border(1.dp, Color(0xFF283044))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(track.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            SidebarBox("Mono 1")
            SidebarBox(track.routing.label)
            Spacer(Modifier.height(4.dp))
            Text("FX SENDS", fontSize = 8.5.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
            HorizontalGrooveSlider(value = track.sendReverb, onValueChange = { s -> onUpdateTrack { it.copy(sendReverb = s) } })
            HorizontalGrooveSlider(value = track.sendDelay, onValueChange = { s -> onUpdateTrack { it.copy(sendDelay = s) } })
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("EFFECTS", fontSize = 8.5.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (effectEnabled) AccentAmber else Color(0xFF232A3B))
                        .border(1.dp, BevelDark, RoundedCornerShape(4.dp))
                        .clickable(onClick = onTogglePower)
                        .testTag("fx_power_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.PowerSettingsNew, contentDescription = "Power", tint = if (effectEnabled) ChassisDeep else TextSecondary, modifier = Modifier.size(18.dp))
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF232A3B))
                        .border(1.dp, BevelDark, RoundedCornerShape(4.dp))
                        .clickable(onClick = onOpenFxGrid),
                    contentAlignment = Alignment.Center
                ) {
                    Text("FX List", fontSize = 9.5.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SidebarBox(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF1F2636))
            .border(0.75.dp, Color(0xFF2E384E), RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 9.sp, color = TextPrimary, maxLines = 1)
    }
}

@Composable
private fun InlineCycleDropdown(label: String, value: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier = modifier
            .height(28.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF10141E))
            .border(1.dp, Color(0xFF2E384E), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("$label:", fontSize = 9.sp, color = TextMuted)
        Text(value, fontSize = 10.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PatchNodeBox(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(20.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (active) Color(0xFF2A241A) else Color(0xFF181D29))
            .border(1.dp, if (active) AccentAmber else Color(0xFF333D52), RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 8.5.sp, color = if (active) AccentGoldBright else TextSecondary)
    }
}

@Composable
private fun PatchWire() {
    Box(modifier = Modifier.width(10.dp).height(1.5.dp).background(AccentAmberSoft))
}
