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
// 1. FRUITY REEVERB 2 — Warm Pewter Chassis, 3D Orange Cube LEFT, DRY/ER/WET Faders RIGHT
// ============================================================================
@Composable
fun FruityReeverb2Faceplate(
    title: String = "Fruity Reeverb 2",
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
    accent: Color = Color(0xFF91D952),
    chassisTop: Color = Color(0xFF4B5357),
    chassisBot: Color = Color(0xFF33393D),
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
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = title,
            brandSubtitle = "FL SPACE ENGINE",
            presets = listOf(
                EmeraldPresetItem("Cathedral", "Long • Wide"),
                EmeraldPresetItem("Vocal Plate", "Silky Air"),
                EmeraldPresetItem("Small Studio", "Tight Room"),
                EmeraldPresetItem("Drum Hall", "Punchy Tail")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { onSize(0.92f); onDecay(0.86f); onDamping(0.32f); onMix(0.45f) }
                    1 -> { onSize(0.62f); onDecay(0.58f); onDamping(0.24f); onMix(0.34f) }
                    2 -> { onSize(0.32f); onDecay(0.28f); onDamping(0.55f); onMix(0.20f) }
                    else -> { onSize(0.75f); onDecay(0.68f); onDamping(0.42f); onMix(0.36f) }
                }
            },
            modifier = Modifier.width(96.dp)
        )

        FlWrapperFrame(
            pluginName = title,
            badge = "MID/SIDE",
            chassisTop = chassisTop,
            chassisBot = chassisBot,
            borderColor = Color(0xFF6B7479),
            accent = accent,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            modifier = Modifier.weight(1f)
        ) {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // LEFT: Iconic FL Reeverb 2 3D amber wireframe room cube
                Column(
                    modifier = Modifier.weight(0.95f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF15181B))
                            .border(1.4.dp, Color(0xFF23272A), RoundedCornerShape(4.dp))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                            val cx = size.width * 0.5f
                            val cy = size.height * 0.5f
                            val s = 0.36f + sizeVal.coerceIn(0f, 1f) * 0.58f
                            val fw = size.width * 0.72f * s
                            val fh = size.height * 0.76f * s
                            val bw = fw * 0.52f
                            val bh = fh * 0.52f
                            val f = listOf(
                                Offset(cx - fw / 2, cy - fh / 2), Offset(cx + fw / 2, cy - fh / 2),
                                Offset(cx + fw / 2, cy + fh / 2), Offset(cx - fw / 2, cy + fh / 2)
                            )
                            val b = listOf(
                                Offset(cx - bw / 2, cy - bh / 2), Offset(cx + bw / 2, cy - bh / 2),
                                Offset(cx + bw / 2, cy + bh / 2), Offset(cx - bw / 2, cy + bh / 2)
                            )
                            val floor = Path().apply { moveTo(b[3].x, b[3].y); lineTo(b[2].x, b[2].y); lineTo(f[2].x, f[2].y); lineTo(f[3].x, f[3].y); close() }
                            drawPath(floor, accent.copy(alpha = 0.14f + decayVal * 0.16f))
                            val back = Path().apply { moveTo(b[0].x, b[0].y); lineTo(b[1].x, b[1].y); lineTo(b[2].x, b[2].y); lineTo(b[3].x, b[3].y); close() }
                            drawPath(back, accent.copy(alpha = 0.45f), style = Stroke(1.3.dp.toPx()))
                            for (i in 0..3) drawLine(accent.copy(alpha = 0.45f), f[i], b[i], 1.2.dp.toPx())
                            val front = Path().apply { moveTo(f[0].x, f[0].y); lineTo(f[1].x, f[1].y); lineTo(f[2].x, f[2].y); lineTo(f[3].x, f[3].y); close() }
                            drawPath(front, accent, style = Stroke(2.dp.toPx()))
                            // Interior acoustic grid rings
                            val r = 8.dp.toPx() + outLevel * 20.dp.toPx()
                            drawCircle(Color(0xFFFFA73B).copy(alpha = 0.4f), r, Offset(cx, cy), style = Stroke(1.2.dp.toPx()))
                            drawCircle(Color(0xFFFFA73B), 3.dp.toPx(), Offset(cx, cy))
                        }
                        Text(
                            "SIZE ${(sizeVal * 100).toInt()}%  •  DEC ${String.format("%.1f", decayVal * 6f)}s",
                            fontFamily = JetBrainsMonoFont,
                            fontSize = 6.8.sp,
                            color = accent,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        FlBevelKnob("H.CUT", highCutHz, 1500f..18000f, onHighCut, "${String.format("%.1f", highCutHz / 1000f)}k", accent, FlKnobStyle.GREEN, 9500f, 36.dp)
                        FlBevelKnob("L.CUT", lowCutHz, 20f..800f, onLowCut, "${lowCutHz.toInt()}Hz", accent, FlKnobStyle.GREEN, 160f, 36.dp)
                        FlBevelKnob("DEL", preDelayMs, 0f..200f, onPreDelay, "${preDelayMs.toInt()}ms", Color(0xFFFFA73B), FlKnobStyle.DARK, 24f, 36.dp)
                    }
                }

                // CENTER: 2x2 Classic Reeverb 2 green/dark knob grid
                FlSectionBox("DIFFUSION / DECAY / DAMPING", accent, modifier = Modifier.weight(1.1f).fillMaxHeight()) {
                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            FlBevelKnob("SIZE", sizeVal, 0.05f..1f, onSize, "${(sizeVal * 100).toInt()}%", accent, FlKnobStyle.GREEN, 0.65f, 46.dp, lcdReadout = true)
                            FlBevelKnob("DIFF", modVal, 0f..1f, onMod, "${(modVal * 100).toInt()}%", Color(0xFF60E0C8), FlKnobStyle.DARK, 0.65f, 46.dp, lcdReadout = true)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            FlBevelKnob("DEC", decayVal, 0.05f..0.98f, onDecay, "${String.format("%.1f", decayVal * 6f)}s", Color(0xFFFFA73B), FlKnobStyle.GREEN, 0.55f, 46.dp, lcdReadout = true)
                            FlBevelKnob("DAMP", dampingVal, 0f..1f, onDamping, "${(dampingVal * 100).toInt()}%", Color(0xFFF5C842), FlKnobStyle.DARK, 0.42f, 46.dp, lcdReadout = true)
                        }
                    }
                }

                // RIGHT: Signature vertical DRY / ER / WET slider bay
                Row(
                    modifier = Modifier
                        .width(106.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF282E32))
                        .border(1.dp, Color(0xFF566066), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    FlTallFader("DRY", (1f - mixVal * 0.4f).coerceIn(0f, 1f), 0f..1f, { onMix((1f - it).coerceIn(0f, 1f)) }, Color(0xFF9EE870))
                    FlTallFader("ER", (modVal * 0.85f).coerceIn(0f, 1f), 0f..1f, onMod, Color(0xFFF5C842))
                    FlTallFader("WET", mixVal, 0f..1f, onMix, Color(0xFFFFA73B))
                }
            }
        }
    }
}

// ============================================================================
// 2. FRUITY DELAY 3 — Warm Umber-Charcoal 3-Column Classic FL Rack
// ============================================================================
@Composable
fun FruityDelay3Faceplate(
    title: String = "Fruity Delay 3",
    enabled: Boolean,
    timeMs: Float,
    feedback: Float,
    lowCutHz: Float,
    highCutHz: Float,
    modDepth: Float,
    pingPong: Boolean,
    mix: Float,
    outLevel: Float,
    accent: Color = Color(0xFFFF9838),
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
            brandSubtitle = "ANALOG STEREO DELAY",
            presets = listOf(
                EmeraldPresetItem("1/4 Classic", "500ms Stereo"),
                EmeraldPresetItem("1/8D PingPong", "Bouncing Air"),
                EmeraldPresetItem("Slapback", "Tight Vocal"),
                EmeraldPresetItem("Tape Dub", "Dark Mod")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { onTime(500f); onFeedback(0.45f); onPingPong(false); onMix(0.32f) }
                    1 -> { onTime(375f); onFeedback(0.54f); onPingPong(true); onMix(0.38f) }
                    2 -> { onTime(115f); onFeedback(0.20f); onPingPong(false); onMix(0.26f) }
                    else -> { onTime(375f); onFeedback(0.68f); onHighCut(3200f); onMod(0.5f); onMix(0.44f) }
                }
            },
            modifier = Modifier.width(96.dp)
        )

        FlWrapperFrame(
            pluginName = title,
            badge = if (pingPong) "PING PONG" else "STEREO",
            chassisTop = Color(0xFF3A322C),
            chassisBot = Color(0xFF231E1A),
            borderColor = Color(0xFF6B5849),
            accent = accent,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            titleBarColor = Color(0xFF1F1A16),
            headerControls = {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    listOf("1/4" to 500f, "1/8D" to 375f, "1/8" to 250f, "1/16" to 125f).forEach { (lbl, ms) ->
                        FlChipButton(lbl, abs(timeMs - ms) < 18f, accent) { onTime(ms) }
                    }
                }
            },
            modifier = Modifier.weight(1f)
        ) {
            // Iconic 3-column Delay 3 panel layout
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FlSectionBox("TIME", accent, Modifier.weight(1f).fillMaxHeight(), Color(0xFF1F1B17), Color(0xFF5C4B3E)) {
                    Text(
                        "${timeMs.toInt()} ms",
                        fontFamily = JetBrainsMonoFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = accent
                    )
                    FlBevelKnob("TIME", timeMs, 20f..1500f, onTime, "", accent, FlKnobStyle.ORANGE, 375f, 54.dp)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FlChipButton("STEREO", !pingPong, accent) { onPingPong(false) }
                        FlChipButton("PING", pingPong, Color(0xFF5CE1E6)) { onPingPong(true) }
                    }
                }

                FlSectionBox("FEEDBACK", Color(0xFFF5C842), Modifier.weight(1.25f).fillMaxHeight(), Color(0xFF1F1B17), Color(0xFF5C4B3E)) {
                    // Compact tap decay indicator strip
                    Canvas(modifier = Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF12100E)).padding(horizontal = 6.dp, vertical = 4.dp)) {
                        val taps = 8
                        val step = size.width / taps
                        for (i in 0 until taps) {
                            val amp = feedback.coerceIn(0.05f, 0.96f).pow(i.toFloat())
                            val x = i * step + step * 0.5f
                            val col = if (pingPong && i % 2 == 1) Color(0xFF5CE1E6) else accent
                            drawLine(col, Offset(x, size.height), Offset(x, size.height * (1f - amp)), 5.dp.toPx(), cap = StrokeCap.Round)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        FlBevelKnob("LEVEL", feedback, 0f..0.92f, onFeedback, "${(feedback * 100).toInt()}%", accent, FlKnobStyle.ORANGE, 0.45f, 44.dp, lcdReadout = true)
                        FlBevelKnob("H.CUT", highCutHz, 1200f..16000f, onHighCut, "${String.format("%.1f", highCutHz / 1000f)}k", Color(0xFFF5C842), FlKnobStyle.DARK, 7000f, 44.dp, lcdReadout = true)
                    }
                }

                FlSectionBox("MOD • MIX", Color(0xFF77D94C), Modifier.weight(1f).fillMaxHeight(), Color(0xFF1F1B17), Color(0xFF5C4B3E)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        FlBevelKnob("L.CUT", lowCutHz, 20f..800f, onLowCut, "${lowCutHz.toInt()}Hz", Color(0xFF5CE1E6), FlKnobStyle.DARK, 120f, 40.dp)
                        FlBevelKnob("MOD", modDepth, 0f..1f, onMod, "${(modDepth * 100).toInt()}%", Color(0xFFA77BFF), FlKnobStyle.DARK, 0.2f, 40.dp)
                    }
                    FlBevelKnob("WET LEVEL", mix, 0f..1f, onMix, "${(mix * 100).toInt()}%", Color(0xFF77D94C), FlKnobStyle.GREEN, 0.35f, 48.dp, lcdReadout = true)
                }
            }
        }
    }
}

// ============================================================================
// 3. FRUITY DELAY BANK — 8-Bank Tabbed Matrix + Tap Sequencer Bars
// ============================================================================
@Composable
fun FruityDelayBankFaceplate(
    enabled: Boolean,
    timeMs: Float,
    feedback: Float,
    tone: Float,
    mix: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onTime: (Float) -> Unit,
    onFeedback: (Float) -> Unit,
    onTone: (Float) -> Unit,
    onMix: (Float) -> Unit
) {
    var activeBank by remember { mutableIntStateOf(0) }
    val bankColor = Color(0xFFFFB240)
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = "Delay Bank",
            brandSubtitle = "8-TAP MULTI DELAY",
            presets = listOf(
                EmeraldPresetItem("Ping-Pong 1/8", "Wide Bounce"),
                EmeraldPresetItem("Ambient Wash", "Long Multi-Tap"),
                EmeraldPresetItem("Slap Stack", "Stereo Thick")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { onTime(250f); onFeedback(0.52f); onMix(0.36f) }
                    1 -> { onTime(480f); onFeedback(0.72f); onMix(0.45f) }
                    else -> { onTime(110f); onFeedback(0.28f); onMix(0.28f) }
                }
            },
            modifier = Modifier.width(96.dp)
        )

        FlWrapperFrame(
            pluginName = "Fruity Delay Bank",
            badge = "BANK ${activeBank + 1}/8",
            chassisTop = Color(0xFF393E43),
            chassisBot = Color(0xFF23272B),
            borderColor = Color(0xFF606870),
            accent = bankColor,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            headerControls = {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (b in 0..7) {
                        FlChipButton("${b + 1}", activeBank == b, bankColor) { activeBank = b }
                    }
                }
            },
            modifier = Modifier.weight(1f)
        ) {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(modifier = Modifier.weight(1.3f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    FlHorizontalSlider("TIME", timeMs, 20f..1500f, onTime, "${timeMs.toInt()}ms", bankColor)
                    FlHorizontalSlider("FEEDBACK", feedback, 0f..0.92f, onFeedback, "${(feedback * 100).toInt()}%", Color(0xFFFF7A30))
                    FlHorizontalSlider("TONE CUT", tone, 0f..1f, onTone, "${(tone * 100).toInt()}%", Color(0xFF5CE1E6))
                    FlHorizontalSlider("WET OUT", mix, 0f..1f, onMix, "${(mix * 100).toInt()}%", Color(0xFF77D94C))
                }
                Box(
                    modifier = Modifier.weight(0.9f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(Color(0xFF14171A)).border(1.dp, Color(0xFF475058), RoundedCornerShape(4.dp)).padding(8.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val n = 8
                        val gap = 4.dp.toPx()
                        val bw = (size.width - gap * (n - 1)) / n
                        for (i in 0 until n) {
                            val hFrac = (feedback.pow(i.toFloat() * 0.8f) * (0.4f + 0.6f * ((i == activeBank).let { if (it) 1f else 0.72f }))).coerceIn(0.08f, 0.96f)
                            val col = if (i == activeBank) bankColor else Color(0xFF4B6D7D)
                            drawRect(col, Offset(i * (bw + gap), size.height * (1f - hFrac)), Size(bw, size.height * hFrac))
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 4. FRUITY CONVOLVER — Navy-Slate Impulse Response Waveform Display
// ============================================================================
@Composable
fun FruityConvolverFaceplate(
    enabled: Boolean,
    sizeVal: Float,
    decayVal: Float,
    preDelayMs: Float,
    dampingVal: Float,
    mixVal: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onSize: (Float) -> Unit,
    onDecay: (Float) -> Unit,
    onPreDelay: (Float) -> Unit,
    onDamping: (Float) -> Unit,
    onMix: (Float) -> Unit
) {
    val cyan = Color(0xFF4FC3F7)
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = "Convolver",
            brandSubtitle = "IMPULSE RESPONSE",
            presets = listOf(
                EmeraldPresetItem("Concert Hall", "Lush IR"),
                EmeraldPresetItem("Bright Plate", "Studio IR"),
                EmeraldPresetItem("Spring Tank", "Vintage IR")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { onSize(0.88f); onDecay(0.82f); onDamping(0.30f); onMix(0.40f) }
                    1 -> { onSize(0.58f); onDecay(0.55f); onDamping(0.20f); onMix(0.32f) }
                    else -> { onSize(0.45f); onDecay(0.48f); onDamping(0.50f); onMix(0.35f) }
                }
            },
            modifier = Modifier.width(96.dp)
        )

        FlWrapperFrame(
            pluginName = "Fruity Convolver",
            badge = "IR ENGINE",
            chassisTop = Color(0xFF283444),
            chassisBot = Color(0xFF1A222D),
            borderColor = Color(0xFF496280),
            accent = cyan,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            titleBarColor = Color(0xFF151C24),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(4.dp)).background(Color(0xFF0F151D)).border(1.dp, Color(0xFF3E5570), RoundedCornerShape(4.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    val midY = size.height / 2f
                    drawLine(Color(0xFF233242), Offset(0f, midY), Offset(size.width, midY), 1f)
                    val cols = 96
                    for (i in 0 until cols) {
                        val t = i / cols.toFloat()
                        val env = exp((-t * (4.5f - decayVal * 3.1f)).toDouble()).toFloat() * (0.35f + 0.65f * abs(sin(t * 48f + sizeVal * 6f)))
                        val x = t * size.width
                        val dy = env * size.height * 0.45f
                        drawLine(cyan.copy(alpha = 0.25f + env * 0.7f), Offset(x, midY - dy), Offset(x, midY + dy), 2.dp.toPx())
                    }
                }
                Text("IMPULSE WAVEFORM • ${(sizeVal * 100).toInt()}% STRETCH", fontFamily = JetBrainsMonoFont, fontSize = 6.8.sp, color = cyan, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                FlBevelKnob("PRE-DEL", preDelayMs, 0f..200f, onPreDelay, "${preDelayMs.toInt()}ms", cyan, FlKnobStyle.BLUE, 20f, 40.dp)
                FlBevelKnob("STRETCH", sizeVal, 0.05f..1f, onSize, "${(sizeVal * 100).toInt()}%", cyan, FlKnobStyle.BLUE, 0.65f, 42.dp)
                FlBevelKnob("DECAY", decayVal, 0.05f..0.98f, onDecay, "${String.format("%.1f", decayVal * 6f)}s", Color(0xFF77D94C), FlKnobStyle.BLUE, 0.6f, 42.dp)
                FlBevelKnob("EQ DAMP", dampingVal, 0f..1f, onDamping, "${(dampingVal * 100).toInt()}%", Color(0xFFF5C842), FlKnobStyle.BLUE, 0.35f, 40.dp)
                FlBevelKnob("WET", mixVal, 0f..1f, onMix, "${(mixVal * 100).toInt()}%", Color(0xFF77D94C), FlKnobStyle.BLUE, 0.35f, 42.dp)
            }
        }
    }
}
