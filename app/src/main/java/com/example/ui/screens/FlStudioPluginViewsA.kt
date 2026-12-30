package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.*
import com.example.ui.theme.JetBrainsMonoFont
import kotlin.math.*

// ============================================================================
// 1. FRUITY REEVERB 2 — Iconic 3D Wireframe Room Cube + Crisp Slate Knobs
// ============================================================================
@Composable
fun FlReverb2View(
    title: String,
    subtitle: String,
    enabled: Boolean,
    sizeVal: Float,
    decayVal: Float,
    preDelayMs: Float,
    dampingVal: Float,
    lowCutHz: Float,
    highCutHz: Float,
    modVal: Float,
    mixVal: Float,
    outLevel: Float,
    accent: Color = FlAccentOrange,
    onToggleEnabled: () -> Unit,
    onSize: (Float) -> Unit,
    onDecay: (Float) -> Unit,
    onPreDelay: (Float) -> Unit,
    onDamping: (Float) -> Unit,
    onLowCut: (Float) -> Unit,
    onHighCut: (Float) -> Unit,
    onMod: (Float) -> Unit,
    onMix: (Float) -> Unit
) {
    var roomMode by remember { mutableIntStateOf(0) }
    val modes = listOf("HALL", "PLATE", "ROOM", "CATH")

    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = title,
            brandSubtitle = subtitle,
            presets = listOf(
                EmeraldPresetItem("Cathedral", "Long • Wide"),
                EmeraldPresetItem("Vocal Plate", "Silky • Smooth"),
                EmeraldPresetItem("Small Room", "Tight • Natural"),
                EmeraldPresetItem("Large Hall", "Lush • Deep")
            ),
            selectedPresetIndex = roomMode,
            onSelectPreset = { i ->
                roomMode = i
                when (i) {
                    0 -> { onSize(0.92f); onDecay(0.86f); onDamping(0.32f); onMix(0.42f) }
                    1 -> { onSize(0.62f); onDecay(0.58f); onDamping(0.24f); onMix(0.34f) }
                    2 -> { onSize(0.38f); onDecay(0.30f); onDamping(0.55f); onMix(0.22f) }
                    else -> { onSize(0.82f); onDecay(0.76f); onDamping(0.40f); onMix(0.38f) }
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
                    modes.forEachIndexed { i, lbl ->
                        FlChipButton(lbl, roomMode == i, accent) {
                            roomMode = i
                            val sz = listOf(0.82f, 0.62f, 0.38f, 0.94f)[i]
                            val dc = listOf(0.74f, 0.58f, 0.32f, 0.88f)[i]
                            onSize(sz); onDecay(dc)
                        }
                    }
                }
            },
            modifier = Modifier.weight(1f)
        ) {
            // Top half: Iconic FL 3D wireframe room cube + reflection decay visualizer
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlDisplayBox(modifier = Modifier.weight(1.35f).fillMaxHeight()) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.48f
                        val s = (0.34f + sizeVal.coerceIn(0f, 1f) * 0.54f)
                        val fw = size.width * 0.46f * s
                        val fh = size.height * 0.66f * s
                        val bw = fw * 0.54f
                        val bh = fh * 0.54f

                        val fTL = Offset(cx - fw / 2f, cy - fh / 2f)
                        val fTR = Offset(cx + fw / 2f, cy - fh / 2f)
                        val fBR = Offset(cx + fw / 2f, cy + fh / 2f)
                        val fBL = Offset(cx - fw / 2f, cy + fh / 2f)

                        val bTL = Offset(cx - bw / 2f, cy - bh / 2f)
                        val bTR = Offset(cx + bw / 2f, cy - bh / 2f)
                        val bBR = Offset(cx + bw / 2f, cy + bh / 2f)
                        val bBL = Offset(cx - bw / 2f, cy + bh / 2f)

                        // Warm glowing floor reflecting Decay & Damping
                        val floorPath = Path().apply {
                            moveTo(bBL.x, bBL.y); lineTo(bBR.x, bBR.y); lineTo(fBR.x, fBR.y); lineTo(fBL.x, fBL.y); close()
                        }
                        drawPath(floorPath, accent.copy(alpha = 0.08f + decayVal.coerceIn(0f, 1f) * 0.16f))

                        val backWall = Path().apply {
                            moveTo(bTL.x, bTL.y); lineTo(bTR.x, bTR.y); lineTo(bBR.x, bBR.y); lineTo(bBL.x, bBL.y); close()
                        }
                        drawPath(backWall, accent.copy(alpha = 0.06f + (1f - dampingVal.coerceIn(0f, 1f)) * 0.14f))

                        val wire = accent.copy(alpha = 0.85f)
                        val wireDim = accent.copy(alpha = 0.42f)
                        // Back rectangle
                        drawPath(backWall, wireDim, style = Stroke(1.3.dp.toPx()))
                        // Perspective edges
                        listOf(fTL to bTL, fTR to bTR, fBR to bBR, fBL to bBL).forEach { (a, b) ->
                            drawLine(wireDim, a, b, 1.2.dp.toPx())
                        }
                        // Front rectangle
                        val front = Path().apply {
                            moveTo(fTL.x, fTL.y); lineTo(fTR.x, fTR.y); lineTo(fBR.x, fBR.y); lineTo(fBL.x, fBL.y); close()
                        }
                        drawPath(front, wire, style = Stroke(1.8.dp.toPx()))

                        // Center acoustic wave pulsing with outLevel
                        val r = 10.dp.toPx() + (outLevel * 22.dp.toPx())
                        drawCircle(accent.copy(alpha = 0.35f), r, Offset(cx, cy), style = Stroke(1.2.dp.toPx()))
                        drawCircle(accent.copy(alpha = 0.85f), 3.dp.toPx(), Offset(cx, cy))
                    }
                    Text(
                        text = "DEC ${String.format("%.2f", decayVal * 6f)}s  •  SIZE ${(sizeVal * 100).toInt()}%  •  WET ${(mixVal * 100).toInt()}%",
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 7.5.sp,
                        color = accent,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp)
                    )
                }

                // Vertical FL-style DRY / WET / ER faders right beside cube
                Row(
                    modifier = Modifier
                        .width(104.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xFF23282D))
                        .border(0.8.dp, FlScreenBorder, RoundedCornerShape(5.dp))
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    FlVerticalFader("DRY", 1f - mixVal * 0.5f, 0f..1f, { onMix((1f - it).coerceIn(0f, 1f)) }, FlAccentGreen, "${((1f - mixVal * 0.5f) * 100).toInt()}%")
                    FlVerticalFader("WET", mixVal, 0f..1f, onMix, accent, "${(mixVal * 100).toInt()}%")
                    FlVerticalFader("MOD", modVal, 0f..1f, onMod, FlAccentCyan, "${(modVal * 100).toInt()}%")
                }
            }

            // Bottom FL rotary knob strip
            FlKnobGroup(title = "REVERB ENGINE • EARLY / DIFFUSION / FILTERS", accent = accent) {
                FlRotaryKnob("L.CUT", lowCutHz, 20f..800f, onLowCut, "${lowCutHz.toInt()}Hz", FlAccentCyan, 120f, 40.dp)
                FlRotaryKnob("H.CUT", highCutHz, 1500f..18000f, onHighCut, "${String.format("%.1f", highCutHz / 1000f)}k", FlAccentCyan, 9000f, 40.dp)
                FlRotaryKnob("PREDEL", preDelayMs, 0f..200f, onPreDelay, "${preDelayMs.toInt()}ms", accent, 20f, 40.dp)
                FlRotaryKnob("SIZE", sizeVal, 0.05f..1f, onSize, "${(sizeVal * 100).toInt()}%", accent, 0.65f, 44.dp)
                FlRotaryKnob("DECAY", decayVal, 0.05f..0.98f, onDecay, "${String.format("%.1f", decayVal * 6f)}s", FlAccentGreen, 0.55f, 44.dp)
                FlRotaryKnob("DAMP", dampingVal, 0f..1f, onDamping, "${(dampingVal * 100).toInt()}%", FlAccentYellow, 0.4f, 40.dp)
                FlRotaryKnob("MIX", mixVal, 0f..1f, onMix, "${(mixVal * 100).toInt()}%", FlAccentGreen, 0.35f, 40.dp)
            }
        }
    }
}

// ============================================================================
// 2. FRUITY DELAY 3 — Bouncing Stereo Echo Tap Display + Sync Chips + Knobs
// ============================================================================
@Composable
fun FlDelay3View(
    title: String,
    subtitle: String,
    enabled: Boolean,
    timeMs: Float,
    feedback: Float,
    lowCutHz: Float,
    highCutHz: Float,
    modDepth: Float,
    pingPong: Boolean,
    mix: Float,
    outLevel: Float,
    accent: Color = FlAccentCyan,
    onToggleEnabled: () -> Unit,
    onTime: (Float) -> Unit,
    onFeedback: (Float) -> Unit,
    onLowCut: (Float) -> Unit,
    onHighCut: (Float) -> Unit,
    onMod: (Float) -> Unit,
    onPingPong: (Boolean) -> Unit,
    onMix: (Float) -> Unit
) {
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = title,
            brandSubtitle = subtitle,
            presets = listOf(
                EmeraldPresetItem("1/4 Throw", "Classic Echo"),
                EmeraldPresetItem("1/8 PingPong", "Wide Stereo"),
                EmeraldPresetItem("Slapback", "Tight Vocal"),
                EmeraldPresetItem("Dub Tape", "Dark Mod")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { onTime(500f); onFeedback(0.45f); onPingPong(false); onMix(0.32f) }
                    1 -> { onTime(250f); onFeedback(0.55f); onPingPong(true); onMix(0.38f) }
                    2 -> { onTime(115f); onFeedback(0.18f); onPingPong(false); onMix(0.26f) }
                    else -> { onTime(375f); onFeedback(0.68f); onMod(0.5f); onHighCut(3200f); onMix(0.42f) }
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
                    listOf("1/4" to 500f, "1/8D" to 375f, "1/8" to 250f, "1/16" to 125f).forEach { (lbl, ms) ->
                        FlChipButton(lbl, abs(timeMs - ms) < 18f, accent) { onTime(ms) }
                    }
                    FlChipButton("PING", pingPong, FlAccentOrange) { onPingPong(!pingPong) }
                }
            },
            modifier = Modifier.weight(1f)
        ) {
            FlDisplayBox(modifier = Modifier.fillMaxWidth().weight(1f)) {
                Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    val midY = size.height * 0.5f
                    drawLine(FlScreenGrid, Offset(0f, midY), Offset(size.width, midY), 1.dp.toPx())
                    // Vertical time grid
                    val taps = 8
                    val gap = size.width / taps
                    for (i in 0 until taps) {
                        val x = gap * 0.45f + i * gap
                        val amp = (feedback.coerceIn(0.05f, 0.96f)).pow(i.toFloat())
                        val barH = size.height * 0.42f * amp
                        val isRight = pingPong && (i % 2 == 1)
                        val barCol = if (isRight) FlAccentOrange else accent
                        drawLine(
                            color = barCol.copy(alpha = (0.35f + amp * 0.65f).coerceIn(0f, 1f)),
                            start = Offset(x, midY),
                            end = Offset(x, if (isRight) midY + barH else midY - barH),
                            strokeWidth = 6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(barCol, 3.dp.toPx(), Offset(x, if (isRight) midY + barH else midY - barH))
                    }
                }
                Text(
                    text = "${timeMs.toInt()} ms",
                    fontFamily = JetBrainsMonoFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = accent,
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FlKnobGroup("DELAY TIME & FDBK", Modifier.weight(1.2f), accent) {
                    FlRotaryKnob("TIME", timeMs, 20f..1500f, onTime, "${timeMs.toInt()}ms", accent, 375f, 44.dp)
                    FlRotaryKnob("LEVEL", feedback, 0f..0.92f, onFeedback, "${(feedback * 100).toInt()}%", FlAccentOrange, 0.45f, 44.dp)
                    FlRotaryKnob("MOD", modDepth, 0f..1f, onMod, "${(modDepth * 100).toInt()}%", FlAccentPurple, 0.15f, 42.dp)
                }
                FlKnobGroup("FILTERS & OUTPUT", Modifier.weight(1.2f), FlAccentGreen) {
                    FlRotaryKnob("LCUT", lowCutHz, 20f..800f, onLowCut, "${lowCutHz.toInt()}Hz", FlAccentYellow, 120f, 42.dp)
                    FlRotaryKnob("HCUT", highCutHz, 1200f..16000f, onHighCut, "${String.format("%.1f", highCutHz / 1000f)}k", FlAccentYellow, 7500f, 42.dp)
                    FlRotaryKnob("WET", mix, 0f..1f, onMix, "${(mix * 100).toInt()}%", FlAccentGreen, 0.35f, 44.dp)
                }
            }
        }
    }
}

// ============================================================================
// 3. FRUITY PARAMETRIC EQ 2 — Rainbow Spectrum Curve + Numbered Band Tokens
// ============================================================================
@Composable
fun FlParametricEq2View(
    title: String,
    subtitle: String,
    enabled: Boolean,
    bandGains: List<Float>,
    bandFreqs: List<Float>,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onBandGainChange: (Int, Float) -> Unit,
    onBandFreqChange: ((Int, Float) -> Unit)? = null
) {
    val count = bandGains.size.coerceAtLeast(1)
    var selectedBand by remember { mutableIntStateOf((count / 2).coerceAtMost(count - 1)) }
    val tokenColors = listOf(
        Color(0xFFE0574F), Color(0xFFFF8F2B), Color(0xFFF5C842),
        Color(0xFF77D94C), Color(0xFF3AC4E8), Color(0xFF5D7DFF), Color(0xFFA77BFF)
    )

    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = title,
            brandSubtitle = subtitle,
            presets = listOf(
                EmeraldPresetItem("Flat Reset", "0.0 dB All"),
                EmeraldPresetItem("Vocal Air", "Clean + Presence"),
                EmeraldPresetItem("Warm Body", "Smooth Low-Mid"),
                EmeraldPresetItem("Radio Cut", "Crisp Mid Focus")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> bandGains.indices.forEach { onBandGainChange(it, 0f) }
                    1 -> bandGains.indices.forEach { idx ->
                        val g = if (idx == 0) -3.5f else if (idx == count - 1) 4.0f else if (idx == count - 2) 2.5f else 0.5f
                        onBandGainChange(idx, g)
                    }
                    2 -> bandGains.indices.forEach { idx ->
                        val g = if (idx <= 1) 2.8f else if (idx == count - 1) 1.5f else -0.6f
                        onBandGainChange(idx, g)
                    }
                    else -> bandGains.indices.forEach { idx ->
                        val g = if (idx == 0 || idx == count - 1) -6.0f else 3.2f
                        onBandGainChange(idx, g)
                    }
                }
            },
            modifier = Modifier.width(122.dp)
        )

        FlPluginWindow(
            title = title,
            subtitle = subtitle,
            accent = FlAccentOrange,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            headerExtra = {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (i in 0 until min(count, 7)) {
                        FlChipButton("${i + 1}", selectedBand == i, tokenColors[i % tokenColors.size]) { selectedBand = i }
                    }
                }
            },
            modifier = Modifier.weight(1f)
        ) {
            // Iconic PEQ2 black spectrum canvas with draggable colored band tokens
            FlDisplayBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(count, selectedBand) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val deltaDb = -dragAmount.y / size.height.coerceAtLeast(1) * 32f
                            val cur = bandGains.getOrElse(selectedBand) { 0f }
                            onBandGainChange(selectedBand, (cur + deltaDb).coerceIn(-16f, 16f))
                            if (onBandFreqChange != null) {
                                val f = bandFreqs.getOrElse(selectedBand) { 1000f }
                                onBandFreqChange(selectedBand, (f * (1f + dragAmount.x / 300f)).coerceIn(30f, 18000f))
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val midY = h * 0.5f

                    // Subtle logarithmic grid
                    for (c in 1..8) {
                        drawLine(FlScreenGrid, Offset(c * w / 9f, 0f), Offset(c * w / 9f, h), 1f)
                    }
                    for (r in 1..4) {
                        drawLine(if (r == 2) Color(0xFF39444D) else FlScreenGrid, Offset(0f, r * h / 5f), Offset(w, r * h / 5f), if (r == 2) 1.3f else 1f)
                    }

                    // Faint live analyzer vertical bars behind the curve
                    val barCount = 42
                    for (b in 0 until barCount) {
                        val t = b / barCount.toFloat()
                        val spec = (0.14f + 0.35f * sin(t * 7.5f + outLevel * 8f).absoluteValue) * outLevel.coerceIn(0.15f, 1f)
                        val bx = t * w
                        drawRect(
                            color = Color(0xFFFF8F2B).copy(alpha = 0.08f + spec * 0.16f),
                            topLeft = Offset(bx, h - spec * h * 0.78f),
                            size = Size(w / barCount - 1f, spec * h * 0.78f)
                        )
                    }

                    // Smooth composite EQ curve
                    val pts = (0 until count).map { idx ->
                        val tx = (idx + 0.7f) / (count + 0.4f)
                        val gain = bandGains.getOrElse(idx) { 0f }.coerceIn(-16f, 16f)
                        Offset(tx * w, midY - (gain / 16f) * (h * 0.40f))
                    }
                    val curve = Path().apply {
                        moveTo(0f, pts.first().y)
                        pts.forEachIndexed { idx, pt ->
                            if (idx == 0) lineTo(pt.x, pt.y)
                            else {
                                val prev = pts[idx - 1]
                                cubicTo((prev.x + pt.x) / 2f, prev.y, (prev.x + pt.x) / 2f, pt.y, pt.x, pt.y)
                            }
                        }
                        lineTo(w, pts.last().y)
                    }
                    val fill = Path().apply {
                        addPath(curve); lineTo(w, midY); lineTo(0f, midY); close()
                    }
                    drawPath(fill, Brush.horizontalGradient(tokenColors.map { it.copy(alpha = 0.22f) }))
                    drawPath(curve, Brush.horizontalGradient(tokenColors), style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round))

                    // Numbered PEQ2 band token circles
                    pts.forEachIndexed { idx, pt ->
                        val col = tokenColors[idx % tokenColors.size]
                        val isSel = idx == selectedBand
                        drawCircle(if (isSel) col else col.copy(alpha = 0.85f), if (isSel) 9.5.dp.toPx() else 7.dp.toPx(), pt)
                        drawCircle(Color.White.copy(alpha = if (isSel) 1f else 0.7f), if (isSel) 9.5.dp.toPx() else 7.dp.toPx(), pt, style = Stroke(1.3.dp.toPx()))
                    }
                }
            }

            // Bottom row: crisp band gain knobs matching FL PEQ2 sliders
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xFF23282D))
                    .border(0.8.dp, FlScreenBorder, RoundedCornerShape(5.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                for (i in 0 until min(count, 7)) {
                    val g = bandGains.getOrElse(i) { 0f }
                    val freq = bandFreqs.getOrElse(i) { 1000f }
                    val fLabel = if (freq >= 1000f) "${String.format("%.1f", freq / 1000f)}k" else "${freq.toInt()}"
                    FlRotaryKnob(
                        label = fLabel,
                        value = g,
                        valueRange = -15f..15f,
                        onValueChange = { selectedBand = i; onBandGainChange(i, it) },
                        displayValue = String.format("%+.1f", g),
                        accent = tokenColors[i % tokenColors.size],
                        defaultValue = 0f,
                        bipolar = true,
                        size = 38.dp
                    )
                }
            }
        }
    }
}

// ============================================================================
// 4. FRUITY LIMITER — Scrolling Peak Envelope + Green Ceiling + Cyan Threshold
// ============================================================================
@Composable
fun FlLimiterView(
    title: String,
    subtitle: String,
    enabled: Boolean,
    gainDb: Float,
    ceilingDb: Float,
    releaseMs: Float,
    grDb: Float,
    outLevel: Float,
    accent: Color = FlAccentGreen,
    onToggleEnabled: () -> Unit,
    onGain: (Float) -> Unit,
    onCeiling: (Float) -> Unit,
    onRelease: (Float) -> Unit
) {
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = title,
            brandSubtitle = subtitle,
            presets = listOf(
                EmeraldPresetItem("Master -0.3", "Loud & Clean"),
                EmeraldPresetItem("Vocal Catch", "Soft Peaks"),
                EmeraldPresetItem("Pump Bus", "Aggressive"),
                EmeraldPresetItem("Streaming", "-1.0 dB Safe")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { onGain(4.5f); onCeiling(-0.3f); onRelease(120f) }
                    1 -> { onGain(2.5f); onCeiling(-1.2f); onRelease(90f) }
                    2 -> { onGain(8.0f); onCeiling(-0.5f); onRelease(65f) }
                    else -> { onGain(3.0f); onCeiling(-1.0f); onRelease(150f) }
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
                Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                    val w = size.width
                    val h = size.height
                    for (r in 1..4) drawLine(FlScreenGrid, Offset(0f, r * h / 5f), Offset(w, r * h / 5f), 1f)

                    // Scrolling peak waveform bars
                    val cols = 48
                    for (i in 0 until cols) {
                        val t = i / cols.toFloat()
                        val env = ((0.22f + 0.55f * abs(sin(t * 14f + outLevel * 6f))) * (0.45f + outLevel * 0.65f)).coerceIn(0.05f, 0.96f)
                        val x = t * w
                        val topY = h * (1f - env)
                        drawLine(FlAccentGreen.copy(alpha = 0.5f), Offset(x, h), Offset(x, topY), 3.dp.toPx())
                    }

                    // Ceiling guide line (green)
                    val ceilNorm = ((-ceilingDb).coerceIn(0f, 18f) / 18f)
                    val ceilY = h * (0.08f + ceilNorm * 0.65f)
                    drawLine(FlAccentGreen, Offset(0f, ceilY), Offset(w, ceilY), 2.dp.toPx())

                    // Gain reduction dip line (amber/red)
                    val grPath = Path().apply {
                        for (i in 0..32) {
                            val t = i / 32f
                            val dip = abs(grDb).coerceIn(0f, 12f) / 12f * (0.3f + 0.7f * abs(sin(t * 10f)))
                            val pt = Offset(t * w, ceilY + dip * h * 0.35f)
                            if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                        }
                    }
                    drawPath(grPath, FlAccentOrange, style = Stroke(2.dp.toPx()))
                }
                Text(
                    text = "CEIL ${String.format("%.1f", ceilingDb)} dB   •   GR -${String.format("%.1f", abs(grDb))} dB",
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = FlAccentGreen,
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                )
            }

            FlKnobGroup("LOUDNESS & ENVELOPE", accent = accent) {
                FlRotaryKnob("GAIN", gainDb, 0f..18f, onGain, "+${String.format("%.1f", gainDb)}dB", FlAccentCyan, 3f, 44.dp)
                FlRotaryKnob("CEILING", ceilingDb, -12f..0f, onCeiling, "${String.format("%.1f", ceilingDb)}dB", FlAccentGreen, -0.3f, 46.dp)
                FlRotaryKnob("RELEASE", releaseMs, 10f..500f, onRelease, "${releaseMs.toInt()}ms", FlAccentOrange, 120f, 44.dp)
            }
        }
    }
}

// ============================================================================
// 5. FRUITY COMPRESSOR — Live Transfer Curve Knee Graph + GR Bar + Knobs
// ============================================================================
@Composable
fun FlCompressorView(
    title: String,
    subtitle: String,
    enabled: Boolean,
    thresholdDb: Float,
    ratio: Float,
    attackMs: Float,
    releaseMs: Float,
    makeupDb: Float,
    grDb: Float,
    outLevel: Float,
    accent: Color = FlAccentCyan,
    onToggleEnabled: () -> Unit,
    onThreshold: (Float) -> Unit,
    onRatio: (Float) -> Unit,
    onAttack: (Float) -> Unit,
    onRelease: (Float) -> Unit,
    onMakeup: (Float) -> Unit
) {
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = title,
            brandSubtitle = subtitle,
            presets = listOf(
                EmeraldPresetItem("Lead Vocal", "Smooth 4:1"),
                EmeraldPresetItem("Hard Punch", "8:1 Fast"),
                EmeraldPresetItem("Warm Glue", "2.5:1 Slow"),
                EmeraldPresetItem("Broadcast", "Tight Level")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { onThreshold(-18f); onRatio(4f); onAttack(12f); onRelease(120f); onMakeup(3.5f) }
                    1 -> { onThreshold(-22f); onRatio(8f); onAttack(4f); onRelease(80f); onMakeup(5f) }
                    2 -> { onThreshold(-14f); onRatio(2.5f); onAttack(28f); onRelease(220f); onMakeup(2f) }
                    else -> { onThreshold(-24f); onRatio(6f); onAttack(6f); onRelease(100f); onMakeup(6f) }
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
                    Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                        val w = size.width
                        val h = size.height
                        for (g in 1..3) {
                            drawLine(FlScreenGrid, Offset(g * w / 4f, 0f), Offset(g * w / 4f, h), 1f)
                            drawLine(FlScreenGrid, Offset(0f, g * h / 4f), Offset(w, g * h / 4f), 1f)
                        }
                        // 1:1 diagonal ref
                        drawLine(Color(0xFF3E4852), Offset(0f, h), Offset(w, 0f), 1.2f)
                        // Transfer knee curve
                        val threshNorm = ((thresholdDb + 48f) / 48f).coerceIn(0.05f, 0.95f)
                        val kx = threshNorm * w
                        val ky = h * (1f - threshNorm)
                        val slope = (1f / ratio.coerceAtLeast(1f))
                        val endY = (ky - (w - kx) * slope * (h / w)).coerceIn(0f, h)
                        val path = Path().apply {
                            moveTo(0f, h)
                            lineTo(kx, ky)
                            lineTo(w, endY)
                        }
                        drawPath(path, accent, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
                        drawCircle(FlAccentOrange, 5.dp.toPx(), Offset(kx, ky))
                    }
                    Text(
                        text = "THRESH ${thresholdDb.toInt()} dB  •  ${String.format("%.1f", ratio)}:1",
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 7.5.sp,
                        color = accent,
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                    )
                }

                // Vertical glowing red GR meter bar
                Column(
                    modifier = Modifier.width(34.dp).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(Color(0xFF171B1E)).border(1.dp, FlScreenBorder, RoundedCornerShape(5.dp)).padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("GR", fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = FlAccentOrange)
                    Canvas(modifier = Modifier.weight(1f).width(14.dp).padding(vertical = 3.dp)) {
                        val frac = (abs(grDb) / 18f).coerceIn(0f, 1f)
                        drawRect(Color(0xFF282220), Offset.Zero, size)
                        drawRect(FlAccentRed, Offset.Zero, Size(size.width, size.height * frac))
                    }
                    Text("-${String.format("%.0f", abs(grDb))}", fontFamily = JetBrainsMonoFont, fontSize = 6.5.sp, color = FlTextBright)
                }
            }

            FlKnobGroup("COMPRESSOR CONTROLS", accent = accent) {
                FlRotaryKnob("THRESH", thresholdDb, -48f..0f, onThreshold, "${thresholdDb.toInt()}dB", FlAccentOrange, -18f, 42.dp)
                FlRotaryKnob("RATIO", ratio, 1f..20f, onRatio, "${String.format("%.1f", ratio)}:1", accent, 4f, 42.dp)
                FlRotaryKnob("GAIN", makeupDb, 0f..18f, onMakeup, "+${String.format("%.1f", makeupDb)}", FlAccentGreen, 2f, 42.dp)
                FlRotaryKnob("ATTACK", attackMs, 0.5f..120f, onAttack, "${attackMs.toInt()}ms", FlAccentYellow, 12f, 42.dp)
                FlRotaryKnob("RELEASE", releaseMs, 10f..600f, onRelease, "${releaseMs.toInt()}ms", FlAccentYellow, 120f, 42.dp)
            }
        }
    }
}
