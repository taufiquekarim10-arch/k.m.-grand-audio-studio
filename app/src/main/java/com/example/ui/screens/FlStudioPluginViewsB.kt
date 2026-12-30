package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.NOTE_NAMES
import com.example.ui.components.*
import com.example.ui.theme.JetBrainsMonoFont
import kotlin.math.*

// ============================================================================
// 6. FRUITY LOVE PHILTER / FILTER / GATE / DE-ESSER / DENOISER
// ============================================================================
@Composable
fun FlLovePhilterView(
    title: String,
    subtitle: String,
    enabled: Boolean,
    cutoff: Float,
    resonance: Float,
    drive: Float,
    mix: Float,
    outLevel: Float,
    accent: Color = FlAccentOrange,
    onToggleEnabled: () -> Unit,
    onCutoff: (Float) -> Unit,
    onResonance: (Float) -> Unit,
    onDrive: (Float) -> Unit,
    onMix: (Float) -> Unit
) {
    var filterMode by remember { mutableIntStateOf(0) } // 0=LP, 1=BP, 2=HP
    val modes = listOf("LPF", "BPF", "HPF")

    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = title,
            brandSubtitle = subtitle,
            presets = listOf(
                EmeraldPresetItem("Warm Sweep", "Smooth LP"),
                EmeraldPresetItem("Resonant Peak", "Acid Bite"),
                EmeraldPresetItem("Lo-Fi Radio", "Tight Band"),
                EmeraldPresetItem("Air Open", "Subtle Cut")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { filterMode = 0; onCutoff(0.42f); onResonance(0.25f); onMix(0.85f) }
                    1 -> { filterMode = 0; onCutoff(0.55f); onResonance(0.75f); onDrive(0.45f) }
                    2 -> { filterMode = 1; onCutoff(0.50f); onResonance(0.40f); onMix(0.95f) }
                    else -> { filterMode = 2; onCutoff(0.28f); onResonance(0.18f); onMix(0.70f) }
                }
            },
            modifier = Modifier.width(122.dp)
        )

        FlPluginWindow(
            title = title,
            subtitle = subtitle,
            accent = accent,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            headerExtra = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    modes.forEachIndexed { idx, lbl ->
                        FlChipButton(lbl, filterMode == idx, accent) { filterMode = idx }
                    }
                }
            },
            modifier = Modifier.weight(1f)
        ) {
            FlDisplayBox(modifier = Modifier.fillMaxWidth().weight(1f)) {
                Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                    val w = size.width
                    val h = size.height
                    for (g in 1..4) drawLine(FlScreenGrid, Offset(g * w / 5f, 0f), Offset(g * w / 5f, h), 1f)
                    val cx = cutoff.coerceIn(0.08f, 0.92f) * w
                    val peak = h * (0.48f - resonance.coerceIn(0f, 1f) * 0.36f)
                    val path = Path().apply {
                        when (filterMode) {
                            0 -> { moveTo(0f, h * 0.48f); lineTo((cx - 32f).coerceAtLeast(0f), h * 0.48f); quadraticTo(cx, peak, (cx + 28f).coerceAtMost(w), h * 0.65f); lineTo(w, h * 0.94f) }
                            1 -> { moveTo(0f, h * 0.92f); quadraticTo((cx - 24f).coerceAtLeast(0f), h * 0.85f, cx, peak); quadraticTo((cx + 24f).coerceAtMost(w), h * 0.85f, w, h * 0.92f) }
                            else -> { moveTo(0f, h * 0.94f); lineTo((cx - 28f).coerceAtLeast(0f), h * 0.65f); quadraticTo(cx, peak, (cx + 32f).coerceAtMost(w), h * 0.48f); lineTo(w, h * 0.48f) }
                        }
                    }
                    val fill = Path().apply { addPath(path); lineTo(w, h); lineTo(0f, h); close() }
                    drawPath(fill, accent.copy(alpha = 0.20f))
                    drawPath(path, accent, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
                    drawCircle(accent, 6.dp.toPx(), Offset(cx, peak))
                    drawCircle(Color.White, 6.dp.toPx(), Offset(cx, peak), style = Stroke(1.3.dp.toPx()))
                }
            }

            FlKnobGroup("CUTOFF • RESONANCE • DRIVE", accent = accent) {
                FlRotaryKnob("CUT", cutoff, 0.05f..1f, onCutoff, "${(cutoff * 100).toInt()}%", accent, 0.55f, 44.dp)
                FlRotaryKnob("RES", resonance, 0f..1f, onResonance, "${(resonance * 100).toInt()}%", FlAccentYellow, 0.25f, 44.dp)
                FlRotaryKnob("DRIVE", drive, 0f..1f, onDrive, "${(drive * 100).toInt()}%", FlAccentRed, 0.2f, 44.dp)
                FlRotaryKnob("MIX", mix, 0f..1f, onMix, "${(mix * 100).toInt()}%", FlAccentGreen, 0.8f, 44.dp)
            }
        }
    }
}

// ============================================================================
// 7. FRUITY FAST DIST / SATURATOR / OVERDRIVE
// ============================================================================
@Composable
fun FlFastDistView(
    title: String,
    subtitle: String,
    enabled: Boolean,
    drive: Float,
    tone: Float,
    mix: Float,
    outLevel: Float,
    accent: Color = FlAccentOrange,
    onToggleEnabled: () -> Unit,
    onDrive: (Float) -> Unit,
    onTone: (Float) -> Unit,
    onMix: (Float) -> Unit
) {
    var modeB by remember { mutableStateOf(false) }

    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = title,
            brandSubtitle = subtitle,
            presets = listOf(
                EmeraldPresetItem("Warm Tube", "Gentle Harmonics"),
                EmeraldPresetItem("Tape Grit", "Classic Crunch"),
                EmeraldPresetItem("Aggressive", "Hard Clip"),
                EmeraldPresetItem("Subtle Glow", "Vocal Spice")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { modeB = false; onDrive(0.32f); onTone(0.55f); onMix(0.45f) }
                    1 -> { modeB = false; onDrive(0.58f); onTone(0.62f); onMix(0.65f) }
                    2 -> { modeB = true; onDrive(0.84f); onTone(0.75f); onMix(0.82f) }
                    else -> { modeB = false; onDrive(0.20f); onTone(0.50f); onMix(0.30f) }
                }
            },
            modifier = Modifier.width(122.dp)
        )

        FlPluginWindow(
            title = title,
            subtitle = subtitle,
            accent = accent,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            headerExtra = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FlChipButton("MODE A", !modeB, accent) { modeB = false }
                    FlChipButton("MODE B", modeB, FlAccentRed) { modeB = true }
                }
            },
            modifier = Modifier.weight(1f)
        ) {
            FlDisplayBox(modifier = Modifier.fillMaxWidth().weight(1f)) {
                Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                    val w = size.width
                    val h = size.height
                    val midY = h * 0.5f
                    drawLine(FlScreenGrid, Offset(0f, midY), Offset(w, midY), 1f)
                    val path = Path().apply {
                        val steps = 64
                        val amt = 1f + drive.coerceIn(0f, 1f) * 5.2f
                        for (i in 0..steps) {
                            val t = i / steps.toFloat()
                            val s = sin(t * 4f * PI).toFloat()
                            val out = if (modeB) (s * amt).coerceIn(-0.85f, 0.85f) else tanh((s * amt).toDouble()).toFloat()
                            val pt = Offset(t * w, midY - out * h * 0.38f)
                            if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                        }
                    }
                    drawPath(path, accent.copy(alpha = 0.28f), style = Stroke(7.dp.toPx()))
                    drawPath(path, accent, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
                }
                Text(
                    text = if (modeB) "HARD CLIP • ${(drive * 100).toInt()}%" else "SOFT SAT • ${(drive * 100).toInt()}%",
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 8.sp,
                    color = accent,
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                )
            }

            FlKnobGroup("PRE • DRIVE • TONE • MIX", accent = accent) {
                FlRotaryKnob("PRE", drive, 0f..1f, onDrive, "${(drive * 100).toInt()}%", accent, 0.4f, 46.dp)
                FlRotaryKnob("TONE", tone, 0f..1f, onTone, "${(tone * 100).toInt()}%", FlAccentYellow, 0.55f, 44.dp)
                FlRotaryKnob("MIX", mix, 0f..1f, onMix, "${(mix * 100).toInt()}%", FlAccentGreen, 0.5f, 46.dp)
            }
        }
    }
}

// ============================================================================
// 8. FRUITY CHORUS / FLANGUS / PHASER / TREMOLO
// ============================================================================
@Composable
fun FlModulationView(
    title: String,
    subtitle: String,
    enabled: Boolean,
    rateHz: Float,
    depth: Float,
    feedback: Float,
    mix: Float,
    outLevel: Float,
    accent: Color = FlAccentPurple,
    onToggleEnabled: () -> Unit,
    onRate: (Float) -> Unit,
    onDepth: (Float) -> Unit,
    onFeedback: (Float) -> Unit,
    onMix: (Float) -> Unit
) {
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = title,
            brandSubtitle = subtitle,
            presets = listOf(
                EmeraldPresetItem("Lush Wide", "Classic 80s"),
                EmeraldPresetItem("Slow Sweep", "Silky Motion"),
                EmeraldPresetItem("Jet Flanger", "High Feedback"),
                EmeraldPresetItem("Subtle Thick", "Vocal Double")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { onRate(1.1f); onDepth(0.65f); onFeedback(0.25f); onMix(0.45f) }
                    1 -> { onRate(0.45f); onDepth(0.55f); onFeedback(0.35f); onMix(0.40f) }
                    2 -> { onRate(0.75f); onDepth(0.85f); onFeedback(0.78f); onMix(0.55f) }
                    else -> { onRate(1.4f); onDepth(0.30f); onFeedback(0.10f); onMix(0.28f) }
                }
            },
            modifier = Modifier.width(122.dp)
        )

        FlPluginWindow(
            title = title,
            subtitle = subtitle,
            accent = accent,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            modifier = Modifier.weight(1f)
        ) {
            FlDisplayBox(modifier = Modifier.fillMaxWidth().weight(1f)) {
                Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                    val w = size.width
                    val h = size.height
                    val midY = h * 0.5f
                    drawLine(FlScreenGrid, Offset(0f, midY), Offset(w, midY), 1f)
                    val cycles = (1.5f + rateHz.coerceIn(0.1f, 8f) * 0.65f)
                    val amp = h * (0.12f + depth.coerceIn(0f, 1f) * 0.30f)
                    listOf(0f to accent, 1.35f to FlAccentCyan, 2.5f to accent.copy(alpha = 0.45f)).forEachIndexed { idx, (ph, col) ->
                        val p = Path().apply {
                            val steps = 72
                            for (i in 0..steps) {
                                val t = i / steps.toFloat()
                                val y = midY + sin(t * cycles * 2f * PI + ph + outLevel * 2f).toFloat() * amp * (1f - idx * 0.14f)
                                if (i == 0) moveTo(t * w, y) else lineTo(t * w, y)
                            }
                        }
                        drawPath(p, col, style = Stroke(if (idx == 0) 2.5.dp.toPx() else 1.4.dp.toPx()))
                    }
                }
            }

            FlKnobGroup("LFO • DEPTH • FEEDBACK • MIX", accent = accent) {
                FlRotaryKnob("RATE", rateHz, 0.05f..8f, onRate, "${String.format("%.2f", rateHz)}Hz", accent, 0.8f, 44.dp)
                FlRotaryKnob("DEPTH", depth, 0f..1f, onDepth, "${(depth * 100).toInt()}%", FlAccentCyan, 0.55f, 44.dp)
                FlRotaryKnob("FDBK", feedback, 0f..0.95f, onFeedback, "${(feedback * 100).toInt()}%", FlAccentOrange, 0.25f, 44.dp)
                FlRotaryKnob("WET", mix, 0f..1f, onMix, "${(mix * 100).toInt()}%", FlAccentGreen, 0.42f, 44.dp)
            }
        }
    }
}

// ============================================================================
// 9. PITCHER / NEWTONE — Iconic FL Dark Scale Keyboard + Tune Knobs
// ============================================================================
@Composable
fun FlPitcherView(
    title: String,
    subtitle: String,
    enabled: Boolean,
    rootNote: Int,
    enabledIntervals: Set<Int>,
    speedMs: Float,
    amount: Float,
    formant: Float,
    humanize: Float,
    mix: Float,
    outLevel: Float,
    accent: Color = FlAccentGreen,
    onToggleEnabled: () -> Unit,
    onRootNote: (Int) -> Unit,
    onToggleNote: (Int) -> Unit,
    onSpeed: (Float) -> Unit,
    onAmount: (Float) -> Unit,
    onFormant: (Float) -> Unit,
    onHumanize: (Float) -> Unit,
    onMix: (Float) -> Unit,
    onAutoDetectKey: () -> Unit = {},
    onOpenPianoRoll: (() -> Unit)? = null
) {
    val rootName = NOTE_NAMES.getOrElse(rootNote) { "C" }

    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = title,
            brandSubtitle = subtitle,
            presets = listOf(
                EmeraldPresetItem("Natural Pop", "Smooth 35ms"),
                EmeraldPresetItem("Hard Tune", "Instant 0ms"),
                EmeraldPresetItem("Soft R&B", "Human Feel"),
                EmeraldPresetItem("Robot Snap", "Max Lock")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { onSpeed(35f); onAmount(0.75f); onHumanize(0.45f) }
                    1 -> { onSpeed(0f); onAmount(1.0f); onHumanize(0.0f) }
                    2 -> { onSpeed(52f); onAmount(0.62f); onHumanize(0.58f) }
                    else -> { onSpeed(2f); onAmount(1.0f); onFormant(0.6f); onHumanize(0.05f) }
                }
            },
            modifier = Modifier.width(122.dp)
        )

        FlPluginWindow(
            title = title,
            subtitle = subtitle,
            accent = accent,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            headerExtra = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FlChipButton("KEY $rootName", true, FlAccentCyan) { onRootNote((rootNote + 1) % 12) }
                    FlChipButton("AUTO", false, FlAccentYellow) { onAutoDetectKey() }
                    if (onOpenPianoRoll != null) {
                        FlChipButton("EDITOR", false, accent) { onOpenPianoRoll() }
                    }
                }
            },
            modifier = Modifier.weight(1f)
        ) {
            // Iconic FL Pitcher scale note matrix
            FlDisplayBox(modifier = Modifier.fillMaxWidth().weight(1f).padding(6.dp)) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("ALLOWED SCALE NOTES • TAP TO TOGGLE", fontSize = 6.8.sp, fontWeight = FontWeight.Bold, color = FlTextMuted)
                        Text("SPEED ${speedMs.toInt()}ms", fontFamily = JetBrainsMonoFont, fontSize = 7.5.sp, color = accent)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        NOTE_NAMES.forEachIndexed { idx, name ->
                            val isRoot = idx == rootNote
                            val rel = (idx - rootNote + 12) % 12
                            val active = enabledIntervals.isEmpty() || rel in enabledIntervals
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(
                                        when {
                                            isRoot -> FlAccentOrange.copy(alpha = 0.35f)
                                            active -> accent.copy(alpha = 0.22f)
                                            else -> Color(0xFF1D2227)
                                        }
                                    )
                                    .border(
                                        1.2.dp,
                                        when {
                                            isRoot -> FlAccentOrange
                                            active -> accent
                                            else -> Color(0xFF39424A)
                                        },
                                        RoundedCornerShape(5.dp)
                                    )
                                    .clickable { onToggleNote(idx) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    name,
                                    fontFamily = JetBrainsMonoFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = if (isRoot) FlAccentOrange else if (active) accent else FlTextMuted
                                )
                            }
                        }
                    }
                }
            }

            FlKnobGroup("PITCH CORRECTION", accent = accent) {
                FlRotaryKnob("SPEED", speedMs, 0f..120f, onSpeed, "${speedMs.toInt()}ms", accent, 25f, 44.dp)
                FlRotaryKnob("AMOUNT", amount, 0f..1f, onAmount, "${(amount * 100).toInt()}%", FlAccentOrange, 0.85f, 44.dp)
                FlRotaryKnob("FORMANT", formant, 0f..1f, onFormant, "${(formant * 100).toInt()}%", FlAccentCyan, 0.5f, 42.dp)
                FlRotaryKnob("HUMAN", humanize, 0f..1f, onHumanize, "${(humanize * 100).toInt()}%", FlAccentYellow, 0.3f, 42.dp)
                FlRotaryKnob("MIX", mix, 0f..1f, onMix, "${(mix * 100).toInt()}%", FlAccentGreen, 1f, 42.dp)
            }
        }
    }
}

// ============================================================================
// 10. FRUITY STEREO SHAPER — 4 Vertical Faders + Lissajous Vectorscope
// ============================================================================
@Composable
fun FlStereoShaperView(
    title: String,
    subtitle: String,
    enabled: Boolean,
    width: Float,
    pan: Float,
    outLevel: Float,
    accent: Color = FlAccentCyan,
    onToggleEnabled: () -> Unit,
    onWidth: (Float) -> Unit,
    onPan: (Float) -> Unit
) {
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = title,
            brandSubtitle = subtitle,
            presets = listOf(
                EmeraldPresetItem("Wide Vocal", "145% Air"),
                EmeraldPresetItem("Ultra Side", "185% Wide"),
                EmeraldPresetItem("Mono Check", "Center 0%"),
                EmeraldPresetItem("Natural", "100% Stereo")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { onWidth(1.45f); onPan(0f) }
                    1 -> { onWidth(1.85f); onPan(0f) }
                    2 -> { onWidth(0.0f); onPan(0f) }
                    else -> { onWidth(1.0f); onPan(0f) }
                }
            },
            modifier = Modifier.width(122.dp)
        )

        FlPluginWindow(
            title = title,
            subtitle = subtitle,
            accent = accent,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            modifier = Modifier.weight(1f)
        ) {
            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FlDisplayBox(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val rx = size.minDimension * 0.44f
                        drawLine(FlScreenGrid, Offset(c.x - rx, c.y), Offset(c.x + rx, c.y), 1f)
                        drawLine(FlScreenGrid, Offset(c.x, c.y - rx), Offset(c.x, c.y + rx), 1f)
                        val spread = (0.2f + width.coerceIn(0f, 2f) * 0.42f)
                        val shift = pan.coerceIn(-1f, 1f) * rx * 0.35f
                        val p = Path().apply {
                            moveTo(c.x + shift, c.y - rx * 0.9f)
                            lineTo(c.x + shift + rx * spread, c.y)
                            lineTo(c.x + shift, c.y + rx * 0.9f)
                            lineTo(c.x + shift - rx * spread, c.y)
                            close()
                        }
                        drawPath(p, accent.copy(alpha = 0.22f))
                        drawPath(p, accent, style = Stroke(2.2.dp.toPx()))
                        drawCircle(FlAccentGreen, 3.5.dp.toPx(), Offset(c.x + shift, c.y))
                    }
                    Text("WIDTH ${(width * 100).toInt()}%", fontFamily = JetBrainsMonoFont, fontSize = 8.sp, color = accent, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp))
                }

                // Classic 4-slider stereo matrix
                Row(
                    modifier = Modifier.width(168.dp).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(Color(0xFF23282D)).border(0.8.dp, FlScreenBorder, RoundedCornerShape(5.dp)).padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    FlVerticalFader("R->L", (width * 0.45f).coerceIn(0f, 1f), 0f..1f, { onWidth(it * 2f) }, FlAccentOrange)
                    FlVerticalFader("L->L", (1f - pan.coerceAtLeast(0f)).coerceIn(0f, 1f), 0f..1f, { onPan(1f - it) }, accent)
                    FlVerticalFader("R->R", (1f + pan.coerceAtMost(0f)).coerceIn(0f, 1f), 0f..1f, { onPan(it - 1f) }, accent)
                    FlVerticalFader("L->R", (width * 0.5f).coerceIn(0f, 1f), 0f..1f, { onWidth(it * 2f) }, FlAccentGreen)
                }
            }
        }
    }
}

// ============================================================================
// 11. GMFX — 6-Slot FL Studio Mixer Insert Rack
// ============================================================================
@Composable
fun FlMultiFxView(
    chainEnabledStates: List<Triple<String, Boolean, Color>>,
    outLevel: Float,
    onToggleSlot: (Int) -> Unit,
    onClose: () -> Unit
) {
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = "GMFX RACK",
            brandSubtitle = "6-SLOT CHAIN",
            presets = listOf(
                EmeraldPresetItem("Lead Chain", "Comp+EQ+Verb"),
                EmeraldPresetItem("Clean Dry", "Bypass All")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = {},
            modifier = Modifier.width(122.dp)
        )

        FlPluginWindow(
            title = "GMFX • MIXER INSERT RACK",
            subtitle = "6 SERIAL SLOTS",
            accent = FlAccentYellow,
            enabled = true,
            outLevel = outLevel,
            onToggleEnabled = onClose,
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                chainEnabledStates.forEachIndexed { idx, (name, on, col) ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (on) Color(0xFF21282F) else Color(0xFF171B1E))
                            .border(1.dp, if (on) col else Color(0xFF39424A), RoundedCornerShape(5.dp))
                            .clickable { onToggleSlot(idx) }
                            .padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("SLOT ${idx + 1}", fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = FlTextMuted)
                        Text(name, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (on) col else FlTextMuted, maxLines = 1)
                        FlChipButton(if (on) "ON" else "OFF", on, col) { onToggleSlot(idx) }
                    }
                }
            }
        }
    }
}
