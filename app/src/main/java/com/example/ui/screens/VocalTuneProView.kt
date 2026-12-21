package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import kotlin.math.sin

/**
 * Exact landscape recreation of Audio Evolution Mobile VOCAL TUNE PRO (Image 3)
 * and Pitch Editor (Image 1), complete with real DSP tuning + Vibrato + FX Grid patch chain!
 */
@Composable
fun VocalTuneProView(
    state: StudioUiState,
    onUpdateTrack: (String, (StudioTrack) -> StudioTrack) -> Unit,
    onUpdateFx: ((TrackFxChain) -> TrackFxChain) -> Unit,
    onToggleEditorMode: (Boolean) -> Unit,
    onMovePitchBlock: (String, Int) -> Unit,
    onOpenFxGrid: () -> Unit,
    onSelectFx: (FxType) -> Unit,
    onTogglePlay: () -> Unit,
    onAutoDetectKey: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = state.tracks.find { it.id == state.selectedTrackId } ?: state.tracks.firstOrNull() ?: return
    val p = track.fx.grandTune

    if (state.tuneEditorMode) {
        PitchEditorScreen(
            track = track,
            params = p,
            pitchBlocks = state.pitchBlocks,
            onUpdateFx = onUpdateFx,
            onMovePitchBlock = onMovePitchBlock,
            onCloseEditor = { onToggleEditorMode(false) },
            modifier = modifier
        )
        return
    }

    Row(modifier = modifier.fillMaxSize().background(Color(0xFF1E1E1E))) {
        // Left Sidebar matching Image 3 & 4 verbatim
        FxTrackSidebar(
            track = track,
            effectEnabled = p.enabled,
            onTogglePower = { onUpdateFx { it.copy(grandTune = p.copy(enabled = !p.enabled)) } },
            onUpdateTrack = { tr -> onUpdateTrack(track.id, tr) },
            onOpenFxGrid = onOpenFxGrid
        )

        // Main VOCAL TUNE PRO Faceplate
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Top section: Retune Time knob | Center Header/Key/Scale/Meter | Amount knob
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Big Left Knob: Retune Time
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    RotaryKnob(
                        label = "Retune Time",
                        value = p.retuneTimeMs,
                        valueRange = 0f..250f,
                        defaultValue = 25f,
                        onValueChange = { v -> onUpdateFx { it.copy(grandTune = p.copy(retuneTimeMs = v)) } },
                        accentColor = AccentAmber,
                        knobSize = 92.dp,
                        valueText = "${p.retuneTimeMs.toInt()}",
                        showValueInside = true
                    )
                }

                // Center Panel: Title + Key/Scale Dropdowns + Editor Button + Vertical Amber Meter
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
                            text = "VOCAL TUNE PRO",
                            style = MaterialTheme.typography.titleMedium,
                            color = AccentAmber,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF343434))
                                    .border(1.dp, AccentAmber, RoundedCornerShape(4.dp))
                                    .clickable { onToggleEditorMode(true) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .testTag("open_pitch_editor_btn"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.EditNote, contentDescription = "Pitch Editor", tint = AccentAmber, modifier = Modifier.size(16.dp))
                                Text("Editor", style = MaterialTheme.typography.labelSmall, color = AccentAmber, fontWeight = FontWeight.Bold)
                            }
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (state.isPlaying) AccentGreen else Color(0xFF333333))
                                    .border(1.dp, Color(0xFF141414), RoundedCornerShape(4.dp))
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
                                    .background(Color(0xFF333333))
                                    .border(1.dp, Color(0xFF141414), RoundedCornerShape(4.dp))
                                    .clickable(onClick = onClose),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Close Tune Pro", tint = TextPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    // Key & Scale pickers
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
                                .height(30.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(AccentGreen.copy(alpha = 0.22f))
                                .border(1.dp, AccentGreen, RoundedCornerShape(4.dp))
                                .clickable(onClick = onAutoDetectKey)
                                .padding(horizontal = 8.dp)
                                .testTag("auto_key_detect_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "AUTO KEY",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = AccentGreen,
                                maxLines = 1
                            )
                        }
                    }

                    // Glowing Vertical Amber Bar Meter (Image 3 center!)
                    VocalTuneMeterBars(
                        detectedNote = state.meters.detectedPitchNote,
                        detectedHz = state.meters.detectedPitchHz,
                        rootNote = p.rootNote,
                        scale = p.scale,
                        modifier = Modifier.fillMaxWidth().weight(1f)
                    )
                }

                // Big Right Knob: Amount
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    RotaryKnob(
                        label = "Amount",
                        value = p.retuneAmount * 100f,
                        valueRange = 0f..100f,
                        defaultValue = 100f,
                        onValueChange = { v -> onUpdateFx { it.copy(grandTune = p.copy(retuneAmount = v / 100f)) } },
                        accentColor = AccentAmber,
                        knobSize = 92.dp,
                        valueText = "${(p.retuneAmount * 100).toInt()}",
                        showValueInside = true
                    )
                }
            }

            // Vibrato Row (4 knobs matching Image 3!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF262626))
                    .border(1.dp, Color(0xFF3D3D3D))
                    .padding(vertical = 4.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Vibrato", style = MaterialTheme.typography.labelSmall, color = TextSecondary, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    RotaryKnob("Depth", p.vibratoDepth, 0f..100f, 0f, { v -> onUpdateFx { it.copy(grandTune = p.copy(vibratoDepth = v)) } }, AccentAmber, knobSize = 44.dp, valueText = "${p.vibratoDepth.toInt()}", showValueInside = true)
                    RotaryKnob("Rate", p.vibratoRate, 1f..12f, 5f, { v -> onUpdateFx { it.copy(grandTune = p.copy(vibratoRate = v)) } }, AccentAmber, knobSize = 44.dp, valueText = String.format("%.1f", p.vibratoRate), showValueInside = true)
                    RotaryKnob("Pre Delay", p.vibratoPreDelayMs, 0f..2000f, 1000f, { v -> onUpdateFx { it.copy(grandTune = p.copy(vibratoPreDelayMs = v)) } }, AccentAmber, knobSize = 44.dp, valueText = "${p.vibratoPreDelayMs.toInt()}", showValueInside = true)
                    RotaryKnob("Rate Delay", p.vibratoRateDelayMs, 0f..1000f, 0f, { v -> onUpdateFx { it.copy(grandTune = p.copy(vibratoRateDelayMs = v)) } }, AccentAmber, knobSize = 44.dp, valueText = "${p.vibratoRateDelayMs.toInt()}", showValueInside = true)
                }
            }

            // 12-Note Piano Keyboard Scale Roll (Image 3!)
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

            // Bottom Mini FX Patch Chain Strip matching Image 3!
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .background(Color(0xFF141414))
                    .border(1.dp, Color(0xFF3A3A3A))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                PatchNodeBox("IN", false) {}
                PatchWire()
                PatchNodeBox("Vocal PRO", p.enabled) {}
                PatchWire()
                PatchNodeBox("Reverb", track.fx.stereoReverb.enabled) { onSelectFx(FxType.STEREO_REVERB) }
                PatchWire()
                PatchNodeBox("Delay", track.fx.pingPongDelay.enabled) { onSelectFx(FxType.PING_PONG_DELAY) }
                PatchWire()
                PatchNodeBox("EQ", track.fx.peq2.enabled) { onSelectFx(FxType.PEQ_2) }
                PatchWire()
                PatchNodeBox("Comp", track.fx.compressor.enabled) { onSelectFx(FxType.COMPRESSOR) }
                PatchWire()
                PatchNodeBox("OUT", false) {}
            }
        }
    }
}

/**
 * Exact recreation of Image 1 (Pitch Editor with orange draggable pitch blocks + black/yellow curves + amber top pill sliders!).
 */
@Composable
private fun PitchEditorScreen(
    track: StudioTrack,
    params: GrandTuneParams,
    pitchBlocks: List<PitchNoteBlock>,
    onUpdateFx: ((TrackFxChain) -> TrackFxChain) -> Unit,
    onMovePitchBlock: (String, Int) -> Unit,
    onCloseEditor: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize().background(Color(0xFF1E1E1E))) {
        // Top Amber Horizontal Pill Bar (Image 1!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(Color(0xFF242424))
                .border(1.dp, BevelDark)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(onClick = { onUpdateFx { it.copy(grandTune = params.copy(enabled = !params.enabled)) } }) {
                Icon(Icons.Filled.PowerSettingsNew, contentDescription = "Power", tint = if (params.enabled) AccentAmber else TextMuted)
            }
            AmberPillSlider(
                label = "Retune Time",
                value = params.retuneTimeMs,
                valueRange = 0f..250f,
                valueText = "${params.retuneTimeMs.toInt()} msec",
                onValueChange = { v -> onUpdateFx { it.copy(grandTune = params.copy(retuneTimeMs = v)) } },
                modifier = Modifier.weight(1f)
            )
            AmberPillSlider(
                label = "Retune Amount",
                value = params.retuneAmount * 100f,
                valueRange = 0f..100f,
                valueText = "${(params.retuneAmount * 100).toInt()} %",
                onValueChange = { v -> onUpdateFx { it.copy(grandTune = params.copy(retuneAmount = v / 100f)) } },
                modifier = Modifier.weight(1f)
            )
            AmberPillSlider(
                label = "Volume",
                value = params.volumeDb,
                valueRange = -12f..12f,
                valueText = String.format("%+.1f dB", params.volumeDb),
                onValueChange = { v -> onUpdateFx { it.copy(grandTune = params.copy(volumeDb = v)) } },
                modifier = Modifier.weight(1f)
            )
            AmberPillSlider(
                label = "Formant corr.",
                value = params.formantCorr * 100f,
                valueRange = 0f..100f,
                valueText = "${(params.formantCorr * 100).toInt()} %",
                onValueChange = { v -> onUpdateFx { it.copy(grandTune = params.copy(formantCorr = v / 100f)) } },
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onCloseEditor) {
                Icon(Icons.Filled.Close, contentDescription = "Close Editor", tint = TextPrimary)
            }
        }

        // Main Pitch Blob Grid
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            // Left Vertical Tool Icons
            Column(
                modifier = Modifier.width(42.dp).fillMaxHeight().background(Color(0xFF262626)).border(1.dp, BevelDark),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Filled.Undo, null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                Icon(Icons.Filled.Redo, null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                Icon(Icons.Filled.Crop, null, tint = AccentAmber, modifier = Modifier.size(18.dp))
                Icon(Icons.Filled.VerticalSplit, null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                Icon(Icons.Filled.AutoFixNormal, null, tint = TextSecondary, modifier = Modifier.size(18.dp))
            }

            // Left Piano Key Rail
            val notesDesc = (60 downTo 45).toList() // C4..A2
            Column(modifier = Modifier.width(46.dp).fillMaxHeight()) {
                notesDesc.forEach { midi ->
                    val n = NOTE_NAMES[midi % 12]
                    val isSharp = n.contains("#")
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(if (isSharp) Color(0xFF1F1F1F) else Color(0xFFE0E0E0))
                            .border(0.5.dp, Color(0xFF444444)),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (!isSharp) {
                            Text(
                                text = "$n${midi / 12 - 1}",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 7.5.sp,
                                color = Color(0xFF222222),
                                modifier = Modifier.padding(start = 3.dp)
                            )
                        }
                    }
                }
            }

            // Right Interactive Pitch-Blob Grid
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(Color(0xFF262626))
            ) {
                val totalSec = 7.0f
                val minMidi = 45; val maxMidi = 60
                val midiSpan = (maxMidi - minMidi + 1).toFloat()
                val laneH = maxHeight / midiSpan
                val pxPerSec = maxWidth / totalSec

                // Background grid + shadow waveform + raw black / corrected yellow pitch curves
                Canvas(modifier = Modifier.fillMaxSize()) {
                    for (r in 0..midiSpan.toInt()) {
                        val y = (r / midiSpan) * size.height
                        drawLine(Color(0xFF333333), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                    }
                    for (s in 0..7) {
                        val x = (s / totalSec) * size.width
                        drawLine(Color(0xFF404040), Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
                    }
                    // Subtle waveform silhouette behind pitch notes
                    for (i in 0 until 80) {
                        val x = (i / 80f) * size.width
                        val amp = (0.12f + 0.25f * Math.abs(sin(i * 0.28)).toFloat()) * size.height
                        drawLine(Color.White.copy(alpha = 0.08f), Offset(x, size.height / 2f - amp / 2f), Offset(x, size.height / 2f + amp / 2f), 2.dp.toPx())
                    }
                    // Draw yellow corrected pitch line & black raw pitch curve through blocks
                    val corrPath = Path(); val rawPath = Path()
                    pitchBlocks.forEachIndexed { idx, b ->
                        val bx = ((b.startSec + b.durationSec * 0.5f) / totalSec) * size.width
                        val by = ((maxMidi - b.midiNote + 0.5f) / midiSpan) * size.height
                        if (idx == 0) {
                            corrPath.moveTo(bx, by)
                            rawPath.moveTo(bx, by + 6.dp.toPx())
                        } else {
                            corrPath.lineTo(bx, by)
                            rawPath.lineTo(bx, by + (if (idx % 2 == 0) -8f else 9f).dp.toPx())
                        }
                    }
                    drawPath(rawPath, Color.Black, style = Stroke(width = 1.6.dp.toPx()))
                    drawPath(corrPath, Color(0xFFFFD54F), style = Stroke(width = 2.dp.toPx()))
                }

                // Draggable Orange Pitch Note Blocks (matching Image 1!)
                pitchBlocks.forEach { block ->
                    val rowIdx = (maxMidi - block.midiNote).coerceIn(0, midiSpan.toInt() - 1)
                    var dragAccum by remember(block.id) { mutableFloatStateOf(0f) }
                    Box(
                        modifier = Modifier
                            .offset(x = pxPerSec * block.startSec, y = laneH * rowIdx + 1.dp)
                            .width((pxPerSec * block.durationSec).coerceAtLeast(24.dp))
                            .height(laneH - 2.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(AccentAmber)
                            .border(1.dp, Color(0xFF1A1A1A), RoundedCornerShape(3.dp))
                            .pointerInput(block.id) {
                                detectVerticalDragGestures(
                                    onDragEnd = { dragAccum = 0f },
                                    onVerticalDrag = { change, dy ->
                                        change.consume()
                                        dragAccum += dy
                                        val stepPx = laneH.toPx().coerceAtLeast(18f)
                                        if (dragAccum <= -stepPx) {
                                            onMovePitchBlock(block.id, 1); dragAccum = 0f
                                        } else if (dragAccum >= stepPx) {
                                            onMovePitchBlock(block.id, -1); dragAccum = 0f
                                        }
                                    }
                                )
                            }
                    )
                }
            }
        }
    }
}

/**
 * Shared Audio Evolution Left Track FX Sidebar (Images 3 & 4).
 */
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
            .width(114.dp)
            .fillMaxHeight()
            .background(Color(0xFF2B2B2B))
            .border(1.dp, BevelDark)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = track.name,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            SidebarBox("Mono 1")
            SidebarBox(track.routing.label)
            Spacer(Modifier.height(4.dp))
            Text("FX SENDS", style = MaterialTheme.typography.labelSmall, fontSize = 8.5.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
            HorizontalGrooveSlider(value = track.sendReverb, onValueChange = { s -> onUpdateTrack { it.copy(sendReverb = s) } })
            HorizontalGrooveSlider(value = track.sendDelay, onValueChange = { s -> onUpdateTrack { it.copy(sendDelay = s) } })
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("EFFECTS", style = MaterialTheme.typography.labelSmall, fontSize = 8.5.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (effectEnabled) AccentAmber else Color(0xFF3A3A3A))
                        .border(1.dp, BevelDark, RoundedCornerShape(3.dp))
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
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF3A3A3A))
                        .border(1.dp, BevelDark, RoundedCornerShape(3.dp))
                        .clickable(onClick = onOpenFxGrid),
                    contentAlignment = Alignment.Center
                ) {
                    Text("FX grid", style = MaterialTheme.typography.labelSmall, fontSize = 9.5.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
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
            .height(26.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(Color(0xFF383838))
            .border(1.dp, BevelDark, RoundedCornerShape(3.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1)
    }
}

@Composable
private fun InlineCycleDropdown(label: String, value: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier = modifier
            .height(28.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(Color(0xFF1A1A1A))
            .border(1.dp, Color(0xFF424242), RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("$label:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(value, style = MaterialTheme.typography.labelMedium, color = AccentAmber, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PatchNodeBox(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(22.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(if (active) Color(0xFF382F22) else Color(0xFF222222))
            .border(1.dp, if (active) AccentAmber else Color(0xFF555555), RoundedCornerShape(2.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, fontSize = 8.5.sp, color = if (active) AccentAmber else TextSecondary)
    }
}

@Composable
private fun PatchWire() {
    Box(modifier = Modifier.width(12.dp).height(2.dp).background(AccentAmber))
}
