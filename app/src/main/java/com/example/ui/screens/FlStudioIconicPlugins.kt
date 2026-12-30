package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
// 10. SOUNDGOODIZER — Iconic Silver Box + Giant Glowing Golden A/B/C/D Wheel!
// ============================================================================
@Composable
fun SoundgoodizerFaceplate(
    enabled: Boolean,
    mode: Int,
    amount: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onMode: (Int) -> Unit,
    onAmount: (Float) -> Unit
) {
    val gold = Color(0xFFFFBC38)
    val labels = listOf("A", "B", "C", "D")
    val descs = listOf("BRIGHT PUNCH", "WARM SUB", "AIRY SPARKLE", "TIGHT GLUE")

    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = "Soundgoodizer",
            brandSubtitle = "MAXIMUS EXCITER",
            presets = listOf(
                EmeraldPresetItem("Mode A — Punch", "Bright & loud"),
                EmeraldPresetItem("Mode B — Warm", "Rich low end"),
                EmeraldPresetItem("Mode C — Air", "Silky top"),
                EmeraldPresetItem("Mode D — Glue", "Mid focus")
            ),
            selectedPresetIndex = mode,
            onSelectPreset = { i -> onMode(i); onAmount(0.6f) },
            modifier = Modifier.width(96.dp)
        )

        FlWrapperFrame(
            pluginName = "Soundgoodizer",
            badge = "MODE ${labels.getOrElse(mode) { "A" }}",
            chassisTop = Color(0xFF636A70),
            chassisBot = Color(0xFF3E4449),
            borderColor = Color(0xFF949CA3),
            accent = gold,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            titleBarColor = Color(0xFF282C30),
            modifier = Modifier.weight(1f)
        ) {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                // Left A/B selector pills
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (i in 0..1) {
                        val active = mode == i
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape)
                                .background(if (active) gold.copy(alpha = 0.25f) else Color(0xFF2A2E32))
                                .border(1.8.dp, if (active) gold else Color(0xFF5D656B), CircleShape)
                                .clickable { onMode(i) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(labels[i], fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = if (active) gold else Color(0xFFB4BCC2))
                        }
                    }
                }

                // Giant glowing golden wheel (signature Soundgoodizer center!)
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.size(118.dp)) {
                            drawCircle(
                                Brush.radialGradient(listOf(gold.copy(alpha = 0.14f + amount * 0.38f), Color.Transparent)),
                                radius = size.minDimension * 0.52f
                            )
                        }
                        FlBevelKnob(
                            label = "",
                            value = amount,
                            valueRange = 0f..1f,
                            onValueChange = onAmount,
                            displayValue = "${(amount * 100).toInt()}%",
                            accent = gold,
                            style = FlKnobStyle.GOLD,
                            defaultValue = 0.55f,
                            size = 96.dp,
                            lcdReadout = true
                        )
                    }
                    Text(descs.getOrElse(mode) { "BRIGHT PUNCH" }, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp, color = gold)
                }

                // Right C/D selector pills
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (i in 2..3) {
                        val active = mode == i
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape)
                                .background(if (active) gold.copy(alpha = 0.25f) else Color(0xFF2A2E32))
                                .border(1.8.dp, if (active) gold else Color(0xFF5D656B), CircleShape)
                                .clickable { onMode(i) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(labels[i], fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = if (active) gold else Color(0xFFB4BCC2))
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 11. GROSS BEAT — Iconic Dual 12-Slot Matrix (TIME Orange / VOL Cyan) + Graph
// ============================================================================
@Composable
fun GrossBeatFaceplate(
    enabled: Boolean,
    timeSlot: Int,
    volSlot: Int,
    timeMix: Float,
    volMix: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onTimeSlot: (Int) -> Unit,
    onVolSlot: (Int) -> Unit,
    onTimeMix: (Float) -> Unit,
    onVolMix: (Float) -> Unit
) {
    var editingVol by remember { mutableStateOf(true) }
    val orange = Color(0xFFFF8F2B)
    val cyan = Color(0xFF39C5E8)
    val activeCol = if (editingVol) cyan else orange

    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = "Gross Beat",
            brandSubtitle = "TIME & VOLUME FX",
            presets = listOf(
                EmeraldPresetItem("Sidechain 4/4", "Pump"),
                EmeraldPresetItem("Trance Gate", "Chop"),
                EmeraldPresetItem("1/4 Stutter", "Repeat"),
                EmeraldPresetItem("Half-Speed", "Slow Mood")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { editingVol = true; onVolSlot(1); onVolMix(0.75f); onTimeMix(0f) }
                    1 -> { editingVol = true; onVolSlot(2); onVolMix(0.88f); onTimeMix(0f) }
                    2 -> { editingVol = false; onTimeSlot(1); onTimeMix(0.85f) }
                    else -> { editingVol = false; onTimeSlot(3); onTimeMix(0.70f) }
                }
            },
            modifier = Modifier.width(96.dp)
        )

        FlWrapperFrame(
            pluginName = "Gross Beat",
            badge = if (editingVol) "VOL ENV" else "TIME ENV",
            chassisTop = Color(0xFF35393E),
            chassisBot = Color(0xFF1F2327),
            borderColor = Color(0xFF5A626B),
            accent = activeCol,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            headerControls = {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    FlChipButton("TIME", !editingVol, orange) { editingVol = false }
                    FlChipButton("VOLUME", editingVol, cyan) { editingVol = true }
                }
            },
            modifier = Modifier.weight(1f)
        ) {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                // LEFT: Dual 6x2 / 4x3 TIME & VOLUME pattern slot buttons
                Column(modifier = Modifier.width(142.dp).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    Text("TIME SLOTS", fontSize = 6.2.sp, fontWeight = FontWeight.Bold, color = orange)
                    for (r in 0..1) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            for (c in 0..3) {
                                val idx = r * 4 + c
                                val act = timeSlot == idx
                                Box(
                                    modifier = Modifier.weight(1f).height(20.dp).clip(RoundedCornerShape(3.dp))
                                        .background(if (act) orange.copy(alpha = 0.28f) else Color(0xFF1A1E22))
                                        .border(1.dp, if (act) orange else Color(0xFF424A52), RoundedCornerShape(3.dp))
                                        .clickable { editingVol = false; onTimeSlot(idx) },
                                    contentAlignment = Alignment.Center
                                ) { Text("${idx + 1}", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = if (act) orange else Color(0xFF9EA6AE)) }
                            }
                        }
                    }
                    Text("VOLUME SLOTS", fontSize = 6.2.sp, fontWeight = FontWeight.Bold, color = cyan)
                    for (r in 0..1) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            for (c in 0..3) {
                                val idx = r * 4 + c
                                val act = volSlot == idx
                                Box(
                                    modifier = Modifier.weight(1f).height(20.dp).clip(RoundedCornerShape(3.dp))
                                        .background(if (act) cyan.copy(alpha = 0.28f) else Color(0xFF1A1E22))
                                        .border(1.dp, if (act) cyan else Color(0xFF424A52), RoundedCornerShape(3.dp))
                                        .clickable { editingVol = true; onVolSlot(idx) },
                                    contentAlignment = Alignment.Center
                                ) { Text("${idx + 1}", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = if (act) cyan else Color(0xFF9EA6AE)) }
                            }
                        }
                    }
                }

                // RIGHT: 4-Beat Envelope Graph + Mix knobs
                Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(4.dp)).background(Color(0xFF101316)).border(1.dp, activeCol.copy(alpha = 0.65f), RoundedCornerShape(4.dp))) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                            val w = size.width; val h = size.height
                            for (b in 1..3) drawLine(Color(0xFF283038), Offset(b * w / 4, 0f), Offset(b * w / 4, h), 1f)
                            val activeSlot = if (editingVol) volSlot else timeSlot
                            val p = Path().apply {
                                val steps = 40
                                for (i in 0..steps) {
                                    val t = i / steps.toFloat()
                                    val beat = (t * 4f) % 1f
                                    val yNorm = if (editingVol) when (activeSlot % 4) {
                                        1 -> beat.pow(0.55f)
                                        2 -> if (((beat * 4f).toInt() % 2) == 0) 0.92f else 0.1f
                                        3 -> (1f - beat).pow(0.7f)
                                        else -> 0.85f
                                    } else when (activeSlot % 4) {
                                        1 -> 1f - beat
                                        2 -> 1f - (beat * 2f) % 1f
                                        3 -> 1f - beat * 0.5f
                                        else -> 1f - t
                                    }
                                    val pt = Offset(t * w, h * (1f - yNorm.coerceIn(0.04f, 0.96f)))
                                    if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                                }
                            }
                            drawPath(p, activeCol, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        FlHorizontalSlider("TIME MIX", timeMix, 0f..1f, onTimeMix, "${(timeMix * 100).toInt()}%", orange, Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        FlHorizontalSlider("VOL MIX", volMix, 0f..1f, onVolMix, "${(volMix * 100).toInt()}%", cyan, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

// ============================================================================
// 12. EFFECTOR — Iconic 12-Pad Mode Grid + Interactive X/Y Touch Pad
// ============================================================================
@Composable
fun EffectorFaceplate(
    enabled: Boolean,
    mode: Int,
    x: Float,
    y: Float,
    mix: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onMode: (Int) -> Unit,
    onXY: (Float, Float) -> Unit,
    onMix: (Float) -> Unit
) {
    val pink = Color(0xFFFF5C8A)
    val pads = listOf("DIST", "LO-FI", "FLNG", "PHAS", "FILT", "DLY", "REV", "PAN", "GATE", "GRN", "VOX", "RING")

    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = "Effector",
            brandSubtitle = "LIVE XY PERFORM",
            presets = listOf(
                EmeraldPresetItem("Filter Sweep", "Resonant X/Y"),
                EmeraldPresetItem("Lo-Fi Crush", "Bit + Rate"),
                EmeraldPresetItem("Delay Throw", "Space Pad")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { onMode(4); onXY(0.45f, 0.55f) }
                    1 -> { onMode(1); onXY(0.55f, 0.65f) }
                    else -> { onMode(5); onXY(0.42f, 0.68f) }
                }
            },
            modifier = Modifier.width(96.dp)
        )

        FlWrapperFrame(
            pluginName = "Effector",
            badge = pads.getOrElse(mode) { "FILT" },
            chassisTop = Color(0xFF2B2F36),
            chassisBot = Color(0xFF191C21),
            borderColor = Color(0xFF565F6D),
            accent = pink,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            modifier = Modifier.weight(1f)
        ) {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // LEFT: 3x4 illuminated mode tiles
                Column(modifier = Modifier.width(146.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (r in 0..3) {
                        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (c in 0..2) {
                                val idx = r * 3 + c
                                val act = mode == idx
                                Box(
                                    modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(4.dp))
                                        .background(if (act) pink.copy(alpha = 0.28f) else Color(0xFF1F2329))
                                        .border(1.1.dp, if (act) pink else Color(0xFF424B57), RoundedCornerShape(4.dp))
                                        .clickable { onMode(idx) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(pads[idx], fontSize = 7.2.sp, fontWeight = FontWeight.Bold, color = if (act) Color.White else Color(0xFF9EA8B5))
                                }
                            }
                        }
                    }
                }
                // RIGHT: Giant Interactive XY Touch Pad
                Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(6.dp)).background(Color(0xFF0E1014)).border(1.4.dp, pink.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    onXY((change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f), (1f - change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f))
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val px = x * size.width; val py = (1f - y) * size.height
                            drawLine(pink.copy(alpha = 0.3f), Offset(px, 0f), Offset(px, size.height), 1.2.dp.toPx())
                            drawLine(pink.copy(alpha = 0.3f), Offset(0f, py), Offset(size.width, py), 1.2.dp.toPx())
                            drawCircle(Brush.radialGradient(listOf(pink.copy(alpha = 0.5f), Color.Transparent), Offset(px, py), 34.dp.toPx()), 34.dp.toPx(), Offset(px, py))
                            drawCircle(pink, 7.dp.toPx(), Offset(px, py))
                            drawCircle(Color.White, 7.dp.toPx(), Offset(px, py), style = Stroke(1.6.dp.toPx()))
                        }
                        Text("X ${(x * 100).toInt()}%  •  Y ${(y * 100).toInt()}%", fontFamily = JetBrainsMonoFont, fontSize = 7.sp, color = pink, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp))
                    }
                    FlHorizontalSlider("DRY / WET", mix, 0f..1f, onMix, "${(mix * 100).toInt()}%", pink)
                }
            }
        }
    }
}

// ============================================================================
// 13. TRANSIENT PROCESSOR, BASS BOOST, SQUEEZE, FREQ SPLITTER, PANOMATIC
// ============================================================================
@Composable
fun TransientProcessorFaceplate(
    enabled: Boolean,
    attack: Float,
    release: Float,
    drive: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onAttack: (Float) -> Unit,
    onRelease: (Float) -> Unit,
    onDrive: (Float) -> Unit
) {
    val cyan = Color(0xFF38BDF8); val amber = Color(0xFFFFA73B)
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar("Transient", "ENVELOPE SHAPER", listOf(EmeraldPresetItem("Drum Snap", "Hard Attack"), EmeraldPresetItem("Smooth Tail", "Soft Sustain")), 0, { i -> if (i == 0) { onAttack(0.65f); onRelease(-0.15f) } else { onAttack(-0.2f); onRelease(0.6f) } }, modifier = Modifier.width(96.dp))
        FlWrapperFrame("Transient Processor", "ATTACK / RELEASE", Color(0xFF2B3540), Color(0xFF1A2027), Color(0xFF4F6275), cyan, enabled, outLevel, onToggleEnabled, modifier = Modifier.weight(1f)) {
            Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(4.dp)).background(Color(0xFF0E1318)).border(1.dp, Color(0xFF3E5063), RoundedCornerShape(4.dp))) {
                Canvas(Modifier.fillMaxSize().padding(10.dp)) {
                    val midY = size.height * 0.5f
                    val attH = (0.35f + attack * 0.35f).coerceIn(0.08f, 0.92f) * size.height * 0.48f
                    val relH = (0.28f + release * 0.25f).coerceIn(0.06f, 0.72f) * size.height * 0.48f
                    drawLine(amber, Offset(size.width * 0.15f, midY - attH), Offset(size.width * 0.15f, midY + attH), 6.dp.toPx(), cap = StrokeCap.Round)
                    val sustain = Path().apply { moveTo(size.width * 0.17f, midY - relH); lineTo(size.width * 0.9f, midY - 4f); lineTo(size.width * 0.9f, midY + 4f); lineTo(size.width * 0.17f, midY + relH); close() }
                    drawPath(sustain, cyan.copy(alpha = 0.4f))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                FlBevelKnob("ATTACK", attack, -1f..1f, onAttack, String.format("%+.0f%%", attack * 100), amber, FlKnobStyle.ORANGE, 0f, 46.dp, bipolar = true, lcdReadout = true)
                FlBevelKnob("RELEASE", release, -1f..1f, onRelease, String.format("%+.0f%%", release * 100), cyan, FlKnobStyle.BLUE, 0f, 46.dp, bipolar = true, lcdReadout = true)
                FlBevelKnob("DRIVE", drive, 0f..1f, onDrive, "${(drive * 100).toInt()}%", Color(0xFF77D94C), FlKnobStyle.DARK, 0.2f, 44.dp, lcdReadout = true)
            }
        }
    }
}

@Composable
fun FruityBassBoostFaceplate(
    enabled: Boolean,
    freqHz: Float,
    amountDb: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onFreq: (Float) -> Unit,
    onAmount: (Float) -> Unit
) {
    val lime = Color(0xFF8CFF24)
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar("Bass Boost", "SUB RESONANCE", listOf(EmeraldPresetItem("Deep 60Hz", "+8 dB Sub"), EmeraldPresetItem("Punch 95Hz", "+6 dB Kick")), 0, { i -> if (i == 0) { onFreq(60f); onAmount(8f) } else { onFreq(95f); onAmount(6f) } }, modifier = Modifier.width(96.dp))
        FlWrapperFrame("Fruity Bass Boost", "SUB SHELF", Color(0xFF1F2B1D), Color(0xFF121A11), Color(0xFF476B40), lime, enabled, outLevel, onToggleEnabled, modifier = Modifier.weight(1f)) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                FlBevelKnob("FREQUENCY", freqHz, 30f..250f, onFreq, "${freqHz.toInt()} Hz", lime, FlKnobStyle.GREEN, 85f, 68.dp, lcdReadout = true)
                Box(Modifier.width(140.dp).height(96.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xFF0C120C)).border(1.dp, lime.copy(alpha = 0.5f), RoundedCornerShape(5.dp))) {
                    Canvas(Modifier.fillMaxSize().padding(8.dp)) {
                        val peakX = ((freqHz - 30f) / 220f).coerceIn(0.1f, 0.85f) * size.width * 0.7f
                        val peakY = size.height * (0.72f - (amountDb / 12f) * 0.58f)
                        val p = Path().apply { moveTo(0f, size.height * 0.65f); quadraticTo(peakX, peakY, size.width, size.height * 0.75f) }
                        drawPath(p, lime, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                    }
                }
                FlBevelKnob("AMOUNT", amountDb, 0f..12f, onAmount, "+${String.format("%.1f", amountDb)} dB", lime, FlKnobStyle.GREEN, 6f, 68.dp, lcdReadout = true)
            }
        }
    }
}

@Composable
fun FruitySqueezeFaceplate(
    enabled: Boolean,
    squarize: Float,
    bitcrush: Float,
    mix: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onSquarize: (Float) -> Unit,
    onBitcrush: (Float) -> Unit,
    onMix: (Float) -> Unit
) {
    val yellow = Color(0xFFF5C842)
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar("Squeeze", "BITCRUSH LO-FI", listOf(EmeraldPresetItem("8-Bit Retro", "Crunchy"), EmeraldPresetItem("Light Grit", "Warm Dust")), 0, { i -> if (i == 0) { onSquarize(0.6f); onBitcrush(0.7f) } else { onSquarize(0.2f); onBitcrush(0.25f) } }, modifier = Modifier.width(96.dp))
        FlWrapperFrame("Fruity Squeeze", "SQUARIZE / BIT", Color(0xFF393622), Color(0xFF211F13), Color(0xFF6E663D), yellow, enabled, outLevel, onToggleEnabled, modifier = Modifier.weight(1f)) {
            Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(4.dp)).background(Color(0xFF12110A)).border(1.dp, yellow.copy(alpha = 0.5f), RoundedCornerShape(4.dp))) {
                Canvas(Modifier.fillMaxSize().padding(8.dp)) {
                    val steps = (6 + ((1f - squarize) * 26f).toInt()).coerceIn(5, 34)
                    val dx = size.width / steps; val midY = size.height / 2f
                    val path = Path()
                    for (i in 0 until steps) {
                        val s = sin(i * 4f * PI / steps).toFloat()
                        val q = (round(s * (2f + (1f - bitcrush) * 8f)) / (2f + (1f - bitcrush) * 8f))
                        val y = midY - q * size.height * 0.38f
                        if (i == 0) path.moveTo(0f, y) else { path.lineTo(i * dx, y) }
                        path.lineTo((i + 1) * dx, y)
                    }
                    drawPath(path, yellow, style = Stroke(2.4.dp.toPx()))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                FlBevelKnob("SQUARIZE", squarize, 0f..1f, onSquarize, "${(squarize * 100).toInt()}%", yellow, FlKnobStyle.GOLD, 0.35f, 44.dp, lcdReadout = true)
                FlBevelKnob("CRUSH", bitcrush, 0f..1f, onBitcrush, "${(bitcrush * 100).toInt()}%", Color(0xFFFF8F2B), FlKnobStyle.ORANGE, 0.25f, 44.dp, lcdReadout = true)
                FlBevelKnob("MIX", mix, 0f..1f, onMix, "${(mix * 100).toInt()}%", Color(0xFF77D94C), FlKnobStyle.DARK, 0.7f, 44.dp, lcdReadout = true)
            }
        }
    }
}

@Composable
fun FrequencySplitterFaceplate(
    enabled: Boolean,
    lowDb: Float,
    midDb: Float,
    highDb: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onLow: (Float) -> Unit,
    onMid: (Float) -> Unit,
    onHigh: (Float) -> Unit
) {
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar("Freq Splitter", "3-BAND CROSSOVER", listOf(EmeraldPresetItem("V-Shape", "Bass + Air"), EmeraldPresetItem("Vocal Mid", "Forward Cut")), 0, { i -> if (i == 0) { onLow(3f); onMid(-1.5f); onHigh(3f) } else { onLow(-2.5f); onMid(2.5f); onHigh(1.5f) } }, modifier = Modifier.width(96.dp))
        FlWrapperFrame("Frequency Splitter", "LOW / MID / HIGH", Color(0xFF282E33), Color(0xFF1A1E22), Color(0xFF56636E), Color(0xFF77D94C), enabled, outLevel, onToggleEnabled, modifier = Modifier.weight(1f)) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1.3f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(Color(0xFF0D1013)).border(1.dp, Color(0xFF47525C), RoundedCornerShape(4.dp))) {
                    Canvas(Modifier.fillMaxSize().padding(8.dp)) {
                        val w = size.width; val h = size.height; val midY = h / 2f
                        drawRect(Color(0xFFFF5252).copy(alpha = 0.2f), Offset(0f, midY - lowDb * 3f), Size(w * 0.33f, h))
                        drawRect(Color(0xFF77D94C).copy(alpha = 0.2f), Offset(w * 0.33f, midY - midDb * 3f), Size(w * 0.34f, h))
                        drawRect(Color(0xFF3AC4E8).copy(alpha = 0.2f), Offset(w * 0.67f, midY - highDb * 3f), Size(w * 0.33f, h))
                        drawLine(Color(0xFFFF5252), Offset(0f, midY - lowDb * 3f), Offset(w * 0.33f, midY - lowDb * 3f), 3.dp.toPx())
                        drawLine(Color(0xFF77D94C), Offset(w * 0.33f, midY - midDb * 3f), Offset(w * 0.67f, midY - midDb * 3f), 3.dp.toPx())
                        drawLine(Color(0xFF3AC4E8), Offset(w * 0.67f, midY - highDb * 3f), Offset(w, midY - highDb * 3f), 3.dp.toPx())
                    }
                }
                Row(Modifier.width(126.dp).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(Color(0xFF1F2429)).padding(6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    FlTallFader("LOW", lowDb, -18f..12f, onLow, Color(0xFFFF5252), bipolar = true)
                    FlTallFader("MID", midDb, -18f..12f, onMid, Color(0xFF77D94C), bipolar = true)
                    FlTallFader("HIGH", highDb, -18f..12f, onHigh, Color(0xFF3AC4E8), bipolar = true)
                }
            }
        }
    }
}

@Composable
fun PanOMaticFaceplate(
    enabled: Boolean,
    pan: Float,
    vol: Float,
    lfoAmt: Float,
    speedHz: Float,
    shape: Int,
    target: Int,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onPan: (Float) -> Unit,
    onVol: (Float) -> Unit,
    onLfoAmt: (Float) -> Unit,
    onSpeed: (Float) -> Unit,
    onShape: (Int) -> Unit,
    onTarget: (Int) -> Unit
) {
    val blue = Color(0xFF60A5FA)
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar("PanOMatic", "AUTO PAN / VOL", listOf(EmeraldPresetItem("Slow Pan", "Smooth L/R"), EmeraldPresetItem("Gate Trem", "Square Vol")), 0, { i -> if (i == 0) { onTarget(0); onShape(0); onSpeed(0.9f) } else { onTarget(1); onShape(2); onSpeed(4f) } }, modifier = Modifier.width(96.dp))
        FlWrapperFrame("Fruity PanOMatic", if (target == 0) "AUTO PAN" else "AUTO VOL", Color(0xFF283340), Color(0xFF192029), Color(0xFF4F6680), blue, enabled, outLevel, onToggleEnabled,
            headerControls = {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    FlChipButton("PAN", target == 0, blue) { onTarget(0) }
                    FlChipButton("VOL", target == 1, Color(0xFF77D94C)) { onTarget(1) }
                    listOf("SIN", "TRI", "SQR").forEachIndexed { i, lbl -> FlChipButton(lbl, shape == i, Color(0xFFF5C842)) { onShape(i) } }
                }
            }, modifier = Modifier.weight(1f)) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                FlBevelKnob("PAN", pan, -1f..1f, onPan, if (pan < -0.05f) "L${(-pan * 100).toInt()}" else if (pan > 0.05f) "R${(pan * 100).toInt()}" else "C", blue, FlKnobStyle.BLUE, 0f, 52.dp, bipolar = true, lcdReadout = true)
                FlBevelKnob("VOL", vol, 0f..1.5f, onVol, "${(vol * 100).toInt()}%", Color(0xFF77D94C), FlKnobStyle.GREEN, 1f, 52.dp, lcdReadout = true)
                FlBevelKnob("AMT", lfoAmt, 0f..1f, onLfoAmt, "${(lfoAmt * 100).toInt()}%", Color(0xFFF5C842), FlKnobStyle.DARK, 0.55f, 48.dp, lcdReadout = true)
                FlBevelKnob("SPEED", speedHz, 0.1f..12f, onSpeed, "${String.format("%.1f", speedHz)}Hz", Color(0xFFFF8F2B), FlKnobStyle.ORANGE, 1.8f, 48.dp, lcdReadout = true)
            }
        }
    }
}
