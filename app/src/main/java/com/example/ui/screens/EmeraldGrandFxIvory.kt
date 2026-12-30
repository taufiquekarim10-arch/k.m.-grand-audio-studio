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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlin.math.*

// =========================================================================
// 6. GRAND TUNE EQ (GTE) — Cream & Rose-Gold Panel matching exact attachment
// =========================================================================
@Composable
fun GrandTuneEqLuxuryFaceplate(
    p: TuneEqParams,
    outLevel: Float,
    onChange: (TuneEqParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var presetIdx by remember { mutableIntStateOf(0) }
    var activeKey by remember { mutableIntStateOf(7) } // G
    var activeScale by remember { mutableIntStateOf(0) }
    var abSlot by remember { mutableIntStateOf(0) }
    val scales = listOf("Major", "Minor", "Dorian")

    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "GTE",
            brandSubtitle = "GRAND TUNE EQ",
            presets = listOf(
                EmeraldPresetItem("Tune Vocal", "Smooth • Natural"),
                EmeraldPresetItem("Bongo Key", "Warm • Balanced"),
                EmeraldPresetItem("Gospel Harmony", "Rich • Lush"),
                EmeraldPresetItem("Trap Pitch", "Bold • Deep")
            ),
            selectedPresetIndex = presetIdx,
            onSelectPreset = { idx ->
                presetIdx = idx
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, warmthDb = 1.5f, presenceDb = 2.5f, airDb = 2.0f)
                        1 -> p.copy(enabled = true, warmthDb = 3.0f, presenceDb = 1.8f, airDb = 2.2f)
                        2 -> p.copy(enabled = true, warmthDb = 2.4f, presenceDb = 3.2f, airDb = 3.6f)
                        else -> p.copy(enabled = true, warmthDb = 0.8f, presenceDb = 4.0f, airDb = 3.0f)
                    }
                )
            },
            modifier = Modifier.width(122.dp)
        )

        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandTuneEqLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(IvoryFaceplateBrush)
                
                .border(1.4.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Top cream header bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("GRAND TUNE EQ", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = IvoryTextDark)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .border(1.dp, RoseGoldAccent, RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) { Text("GTE", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = IvoryTextDark) }

                IvoryChip("KEY: ${NOTE_NAMES[activeKey]}") { activeKey = (activeKey + 1) % 12 }
                IvoryChip("SCALE: ${scales[activeScale]}") { activeScale = (activeScale + 1) % scales.size }
                Spacer(Modifier.weight(1f))
                LuxuryTogglePill(
                    text = if (p.enabled) "TUNE ON" else "BYPASS",
                    active = p.enabled,
                    onClick = { onChange(p.copy(enabled = !p.enabled)) },
                    activeBrush = Brush.horizontalGradient(listOf(RoseGoldAccent, Color(0xFFC27260))),
                    darkPanel = false
                )
                EmeraldHorizontalMeter(outLevel, "OUTPUT", darkText = true)
            }

            // Center rose-gold spline graph with vertical piano left & note nodes C D E G A
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFFAF3EA))
                    .border(1.dp, RoseGoldAccent.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
            ) {
                // Vertical mini piano strip
                Column(modifier = Modifier.width(22.dp).fillMaxHeight()) {
                    repeat(12) { idx ->
                        val black = idx % 12 in setOf(1, 3, 6, 8, 10)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .background(if (black) Color(0xFF282026) else Color(0xFFFFFFFF))
                                .border(0.4.dp, Color(0xFFD5C4BA))
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Subtle grid
                        for (c in 1..10) {
                            val gx = c * (size.width / 11f)
                            drawLine(Color(0xFFEBD8CE), Offset(gx, 0f), Offset(gx, size.height), 1f)
                        }
                        for (r in 1..4) {
                            val gy = r * (size.height / 5f)
                            drawLine(Color(0xFFEBD8CE), Offset(0f, gy), Offset(size.width, gy), 1f)
                        }
                        val pts = listOf(
                            Offset(size.width * 0.14f, size.height * (0.62f - p.warmthDb * 0.03f)),
                            Offset(size.width * 0.30f, size.height * 0.56f),
                            Offset(size.width * 0.48f, size.height * (0.45f - p.presenceDb * 0.03f)),
                            Offset(size.width * 0.68f, size.height * (0.32f - p.airDb * 0.025f)),
                            Offset(size.width * 0.86f, size.height * 0.48f)
                        )
                        val curve = Path().apply {
                            moveTo(0f, size.height * 0.58f)
                            pts.forEachIndexed { idx, pt ->
                                if (idx == 0) lineTo(pt.x, pt.y)
                                else {
                                    val prev = pts[idx - 1]
                                    cubicTo((prev.x + pt.x) / 2f, prev.y, (prev.x + pt.x) / 2f, pt.y, pt.x, pt.y)
                                }
                            }
                            lineTo(size.width, size.height * 0.52f)
                        }
                        val fill = Path().apply {
                            addPath(curve)
                            lineTo(size.width, size.height)
                            lineTo(0f, size.height)
                            close()
                        }
                        drawPath(fill, Brush.verticalGradient(listOf(RoseGoldAccent.copy(alpha = 0.50f), RoseGoldLight.copy(alpha = 0.12f))))
                        drawPath(curve, RoseGoldAccent, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                        pts.forEachIndexed { idx, pt ->
                            val rad = if (idx == 3) 14.dp.toPx() else 10.dp.toPx()
                            drawCircle(RoseGoldLight, rad + 3f, pt)
                            drawCircle(RoseGoldAccent, rad, pt)
                            drawCircle(Color.White, rad - 3f, pt, style = Stroke(1.5f))
                        }
                    }
                    // Note badges floating under curve
                    Row(
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        listOf("C", "D", "E", "G", "A").forEach { n ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (n == "G") RoseGoldAccent else Color(0xFFF3E5DC))
                                    .border(0.7.dp, RoseGoldAccent, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(n, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = if (n == "G") Color.White else IvoryTextDark)
                            }
                        }
                    }
                }
            }

            // Bottom Mini Piano Keyboard Strip
            Row(modifier = Modifier.fillMaxWidth().height(20.dp).clip(RoundedCornerShape(4.dp)).border(0.8.dp, IvoryBorder, RoundedCornerShape(4.dp))) {
                val notes = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
                (0 until 18).forEach { i ->
                    val n = notes[i % 12]
                    val sharp = n.contains("#")
                    val highlight = i % 12 == activeKey
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(if (highlight) RoseGoldAccent else if (sharp) Color(0xFF231D1A) else Color.White)
                            .border(0.35.dp, Color(0xFFB5A495))
                            .clickable { activeKey = i % 12 }
                    )
                }
            }

            // Bottom Knobs & Low/High Cut Sliders
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LuxuryDialKnob("WARMTH", p.warmthDb, -10f..10f, { onChange(p.copy(warmthDb = it)) }, String.format("%+.1fdB", p.warmthDb), size = 34.dp, ringColor = RoseGoldAccent, darkText = true)
                LuxuryDialKnob("PRES", p.presenceDb, -10f..10f, { onChange(p.copy(presenceDb = it)) }, String.format("%+.1fdB", p.presenceDb), size = 34.dp, ringColor = RoseGoldAccent, darkText = true)
                LuxuryDialKnob("AIR", p.airDb, -10f..10f, { onChange(p.copy(airDb = it)) }, String.format("%+.1fdB", p.airDb), size = 34.dp, ringColor = RoseGoldAccent, darkText = true)
                Column(modifier = Modifier.weight(1f)) {
                    Text("LOW CUT ${p.lowCutHz.toInt()}Hz", fontSize = 7.sp, color = IvoryTextDark, fontWeight = FontWeight.Bold)
                    GoldHorizontalSlider(p.lowCutHz, 20f..400f, { onChange(p.copy(lowCutHz = it)) }, trackColor = Color(0xFFD9C7B8), activeColor = RoseGoldAccent, height = 16.dp)
                }
                IvoryChip(if (abSlot == 0) "A" else "B") { abSlot = 1 - abSlot }
                LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, darkPanel = false)
            }
        }
        }
    }
}

// =========================================================================
// 7. GRAND GRAPHIC EQ (GGE) — Cream/Ivory 10-Band Amber Curve + Faders
// =========================================================================
@Composable
fun GrandGraphicEqLuxuryFaceplate(
    p: GrandEqParams,
    outLevel: Float,
    onChange: (GrandEqParams) -> Unit,
    modifier: Modifier = Modifier
) {
    val bands = listOf(
        "60" to p.lowDb,
        "180" to p.lowMidDb,
        "400" to (p.lowMidDb + p.midDb) * 0.5f,
        "1k" to p.midDb,
        "2.5k" to p.highMidDb,
        "4k" to (p.highMidDb + p.airDb) * 0.5f,
        "8k" to p.airDb,
        "12k" to p.airDb + p.tiltDb * 0.3f
    )
    var curvePreset by remember { mutableIntStateOf(0) }
    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "GGE",
            brandSubtitle = "GRAND GRAPHIC EQ",
            presets = listOf(
                EmeraldPresetItem("Flat Clean", "Zero Color"),
                EmeraldPresetItem("Vocal Smile", "Warm + Air"),
                EmeraldPresetItem("V-Curve", "Punchy Modern"),
                EmeraldPresetItem("Bass Boost", "Rich Low End")
            ),
            selectedPresetIndex = curvePreset,
            onSelectPreset = { idx ->
                curvePreset = idx
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, lowDb = 0f, lowMidDb = 0f, midDb = 0f, highMidDb = 0f, airDb = 0f)
                        1 -> p.copy(enabled = true, lowDb = 2.0f, lowMidDb = -1.2f, midDb = 0.5f, highMidDb = 2.5f, airDb = 3.5f)
                        2 -> p.copy(enabled = true, lowDb = 3.5f, lowMidDb = -2.0f, midDb = -1.5f, highMidDb = 2.0f, airDb = 3.8f)
                        else -> p.copy(enabled = true, lowDb = 5.0f, lowMidDb = 2.0f, midDb = 0f, highMidDb = 0.5f, airDb = 1.0f)
                    }
                )
            },
            modifier = Modifier.width(122.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandGraphicEqLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(IvoryFaceplateBrush)
                
                .border(1.4.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("GRAND GRAPHIC EQ", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = IvoryTextDark)
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, darkPanel = false)
                }
                EmeraldHorizontalMeter(outLevel, "OUT", darkText = true)
            }

            // Amber curve + spectrum canvas
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFFAF4E6))
                    .border(1.dp, IvoryBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                val midY = size.height / 2f
                drawLine(Color(0xFFD5C4A1), Offset(0f, midY), Offset(size.width, midY), 1.2f)
                val step = size.width / (bands.size - 1).coerceAtLeast(1)
                val path = Path()
                bands.forEachIndexed { idx, (_, g) ->
                    val bx = idx * step
                    val by = midY - (g / 12f) * (size.height * 0.42f)
                    if (idx == 0) path.moveTo(bx, by) else path.lineTo(bx, by)
                    drawCircle(AccentAmberSoft, 5.dp.toPx(), Offset(bx, by))
                }
                drawPath(path, AccentAmberSoft, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
            }

            // Interactive Faders Row
            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.SpaceEvenly) {
                EqFaderCol("LOW", p.lowDb) { onChange(p.copy(lowDb = it)) }
                EqFaderCol("L-MID", p.lowMidDb) { onChange(p.copy(lowMidDb = it)) }
                EqFaderCol("MID", p.midDb) { onChange(p.copy(midDb = it)) }
                EqFaderCol("H-MID", p.highMidDb) { onChange(p.copy(highMidDb = it)) }
                EqFaderCol("AIR", p.airDb) { onChange(p.copy(airDb = it)) }
                EqFaderCol("TILT", p.tiltDb) { onChange(p.copy(tiltDb = it)) }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf("FLAT", "SMILE", "V-CURVE", "BASS BOOST").forEachIndexed { i, lbl ->
                    IvoryChip(lbl) {
                        curvePreset = i
                        onChange(
                            when (i) {
                                0 -> p.copy(enabled = true, lowDb = 0f, lowMidDb = 0f, midDb = 0f, highMidDb = 0f, airDb = 0f)
                                1 -> p.copy(enabled = true, lowDb = 2.0f, lowMidDb = -1.2f, midDb = 0.5f, highMidDb = 2.5f, airDb = 3.5f)
                                2 -> p.copy(enabled = true, lowDb = 3.5f, lowMidDb = -2.0f, midDb = -1.5f, highMidDb = 2.0f, airDb = 3.8f)
                                else -> p.copy(enabled = true, lowDb = 5.0f, lowMidDb = 2.0f, midDb = 0f, highMidDb = 0.5f, airDb = 1.0f)
                            }
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun EqFaderCol(label: String, valueDb: Float, onChange: (Float) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxHeight()) {
        Text(String.format("%+.0f", valueDb), fontFamily = JetBrainsMonoFont, fontSize = 7.2.sp, color = IvoryTextDark)
        GoldCapsuleFader(valueDb, -10f..10f, onChange, showMeter = false, trackAccent = AccentAmberSoft, modifier = Modifier.weight(1f).width(32.dp))
        Text(label, fontSize = 7.2.sp, fontWeight = FontWeight.Bold, color = IvoryTextDark)
    }
}

// =========================================================================
// 8. GRAND DENOISER — Ivory Before/After Wave + LEARN NOISE + HUM 50Hz
// =========================================================================
@Composable
fun GrandDenoiserLuxuryFaceplate(
    p: GrandDenoiserParams,
    outLevel: Float,
    onChange: (GrandDenoiserParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var hum50 by remember { mutableStateOf(false) }
    var learned by remember { mutableStateOf(false) }
    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "DENOISER",
            brandSubtitle = "SPECTRAL CLEAN",
            presets = listOf(
                EmeraldPresetItem("Room Hiss", "Gentle Clean"),
                EmeraldPresetItem("Phone Mic", "Strong Guard"),
                EmeraldPresetItem("Studio Floor", "Transparent"),
                EmeraldPresetItem("Fan Killer", "Deep Cut")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { idx ->
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, thresholdDb = -46f, reduction = 0.55f, hissGuard = 0.50f)
                        1 -> p.copy(enabled = true, thresholdDb = -38f, reduction = 0.80f, hissGuard = 0.72f)
                        2 -> p.copy(enabled = true, thresholdDb = -52f, reduction = 0.42f, hissGuard = 0.40f)
                        else -> p.copy(enabled = true, thresholdDb = -34f, reduction = 0.90f, hissGuard = 0.85f)
                    }
                )
            },
            modifier = Modifier.width(122.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandDenoiserLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(IvoryFaceplateBrush)
                
                .border(1.4.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("GRAND DENOISER", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = IvoryTextDark)
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, darkPanel = false)
                    LuxuryTogglePill("HUM 50Hz", hum50, { hum50 = !hum50 }, darkPanel = false)
                }
                EmeraldHorizontalMeter(outLevel, "NOISE / OUT", darkText = true)
            }

            // Before / After Wave Comparator
            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NoiseWaveCard("BEFORE", true, p.reduction, Modifier.weight(1f).fillMaxHeight())
                NoiseWaveCard("AFTER (CLEAN)", false, p.reduction, Modifier.weight(1f).fillMaxHeight())
            }

            // Controls + Gold LEARN NOISE button
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    IvorySliderRow("THRESHOLD", "${p.thresholdDb.toInt()} dB", p.thresholdDb, -70f..-12f) { onChange(p.copy(thresholdDb = it)) }
                    IvorySliderRow("REDUCTION", "${(p.reduction * 100).toInt()}%", p.reduction, 0f..1f) { onChange(p.copy(reduction = it)) }
                    IvorySliderRow("HISS GUARD", "${(p.hissGuard * 100).toInt()}%", p.hissGuard, 0f..1f) { onChange(p.copy(hissGuard = it)) }
                }
                LuxuryGoldButton(
                    text = if (learned) "LEARNED ✓" else "LEARN NOISE",
                    onClick = {
                        learned = true
                        onChange(p.copy(enabled = true, thresholdDb = -42f, reduction = 0.72f))
                    },
                    height = 42.dp,
                    fontSize = 10
                )
            }
        }
        }
    }
}

@Composable
private fun NoiseWaveCard(title: String, noisy: Boolean, reduction: Float, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFFFAF4E6))
            .border(1.dp, IvoryBorder, RoundedCornerShape(8.dp))
            .padding(6.dp)
    ) {
        Text(title, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = if (noisy) Color(0xFFB45309) else Color(0xFF047857))
        Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
            val cy = size.height / 2f
            val bars = 40
            val step = size.width / bars
            for (i in 0 until bars) {
                val base = sin(i * 0.45f).absoluteValue * 0.65f + 0.12f
                val floor = if (noisy) 0.25f else 0.25f * (1f - reduction * 0.88f)
                val h = ((base + floor) * size.height * 0.46f).coerceIn(2f, size.height * 0.88f)
                drawLine(
                    color = if (noisy) Color(0xFFD97706) else Color(0xFF10B981),
                    start = Offset(i * step + 2f, cy - h / 2f),
                    end = Offset(i * step + 2f, cy + h / 2f),
                    strokeWidth = (step * 0.55f).coerceAtLeast(1.6f),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

// =========================================================================
// 9. GRAND ENHANCER — Warm Cream/Gold Parchment + Golden Harmonic Curve
// =========================================================================
@Composable
fun GrandEnhancerLuxuryFaceplate(
    p: VocalEnhancerParams,
    outLevel: Float,
    onChange: (VocalEnhancerParams) -> Unit,
    modifier: Modifier = Modifier
) {
    val styles = listOf("BODY", "CLARITY", "AIR", "SILK", "TUBE", "BROADCAST")
    var styleIdx by remember { mutableIntStateOf(1) }
    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "ENHANCER",
            brandSubtitle = "HARMONIC SHINE",
            presets = listOf(
                EmeraldPresetItem("Pop Presence", "Bright • Clear"),
                EmeraldPresetItem("Warm Radio", "Full Body"),
                EmeraldPresetItem("Silky Air", "Open Top"),
                EmeraldPresetItem("Crisp Rap", "Forward Punch")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { idx ->
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, body = 0.35f, clarity = 0.72f, air = 0.68f, mix = 0.70f)
                        1 -> p.copy(enabled = true, body = 0.78f, clarity = 0.45f, air = 0.38f, mix = 0.65f)
                        2 -> p.copy(enabled = true, body = 0.30f, clarity = 0.60f, air = 0.88f, mix = 0.75f)
                        else -> p.copy(enabled = true, body = 0.55f, clarity = 0.82f, air = 0.55f, mix = 0.80f)
                    }
                )
            },
            modifier = Modifier.width(122.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandEnhancerLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(IvoryFaceplateBrush)
                
                .border(1.4.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("GRAND ENHANCER", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = IvoryTextDark)
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, darkPanel = false)
                }
                EmeraldHorizontalMeter(outLevel, "SHINE", darkText = true)
            }

            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Golden Harmonic Curve
                Canvas(
                    modifier = Modifier
                        .weight(0.65f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFFAF3E2))
                        .border(1.dp, IvoryBorder, RoundedCornerShape(8.dp))
                        .padding(10.dp)
                ) {
                    val midY = size.height * 0.65f
                    val path = Path().apply {
                        moveTo(0f, midY - p.body * size.height * 0.25f)
                        cubicTo(
                            size.width * 0.30f, midY - p.body * size.height * 0.35f,
                            size.width * 0.55f, midY - p.clarity * size.height * 0.45f,
                            size.width, midY - p.air * size.height * 0.52f
                        )
                    }
                    val fill = Path().apply {
                        addPath(path)
                        lineTo(size.width, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(fill, Brush.verticalGradient(listOf(AccentAmber.copy(alpha = 0.48f), Color.Transparent)))
                    drawPath(path, AccentAmberSoft, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                }
                // 6 Side Cards
                Column(modifier = Modifier.weight(0.35f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceEvenly) {
                    styles.forEachIndexed { idx, s ->
                        IvoryChip(s, modifier = Modifier.fillMaxWidth()) {
                            styleIdx = idx
                            onChange(p.copy(enabled = true, clarity = (0.35f + idx * 0.1f).coerceAtMost(0.95f)))
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                LuxuryDialKnob("BODY", p.body, 0f..1f, { onChange(p.copy(body = it)) }, "${(p.body * 100).toInt()}%", size = 36.dp, ringColor = AccentAmberSoft, darkText = true)
                LuxuryDialKnob("CLARITY", p.clarity, 0f..1f, { onChange(p.copy(clarity = it)) }, "${(p.clarity * 100).toInt()}%", size = 36.dp, ringColor = AccentAmberSoft, darkText = true)
                LuxuryDialKnob("AIR", p.air, 0f..1f, { onChange(p.copy(air = it)) }, "${(p.air * 100).toInt()}%", size = 36.dp, ringColor = AccentAmberSoft, darkText = true)
                LuxuryDialKnob("MIX", p.mix, 0f..1f, { onChange(p.copy(mix = it)) }, "${(p.mix * 100).toInt()}%", size = 36.dp, ringColor = AccentAmberSoft, darkText = true)
            }
        }
        }
    }
}

// =========================================================================
// 10. GRAND LIMITER — Ivory + Golden Brickwall + Giant GR Dial
// =========================================================================
@Composable
fun GrandLimiterLuxuryFaceplate(
    p: GrandLimiterParams,
    grDb: Float,
    outLevel: Float,
    onChange: (GrandLimiterParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var truePeak by remember { mutableStateOf(true) }
    var dither by remember { mutableStateOf(false) }
    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "LIMITER",
            brandSubtitle = "BRICKWALL MASTER",
            presets = listOf(
                EmeraldPresetItem("Streaming -1dB", "Safe Clean"),
                EmeraldPresetItem("Loud Club", "Punchy Energy"),
                EmeraldPresetItem("Vocal Safety", "Zero Clip"),
                EmeraldPresetItem("Warm Glue", "Soft Peak")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { idx ->
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, thresholdDb = -4.5f, ceilingDb = -1.0f, punch = 0.25f)
                        1 -> p.copy(enabled = true, thresholdDb = -8.5f, ceilingDb = -0.2f, punch = 0.55f)
                        2 -> p.copy(enabled = true, thresholdDb = -3.0f, ceilingDb = -0.5f, punch = 0.20f)
                        else -> p.copy(enabled = true, thresholdDb = -5.5f, ceilingDb = -0.3f, punch = 0.40f)
                    }
                )
            },
            modifier = Modifier.width(122.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandLimiterLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(IvoryFaceplateBrush)
                
                .border(1.4.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("GRAND LIMITER", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = IvoryTextDark)
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, darkPanel = false)
                    LuxuryTogglePill("TRUE PEAK", truePeak, { truePeak = !truePeak }, darkPanel = false)
                    LuxuryTogglePill("DITHER", dither, { dither = !dither }, darkPanel = false)
                }
                EmeraldHorizontalMeter(outLevel, "OUTPUT", darkText = true)
            }

            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                // Golden Brickwall Ceiling Visualizer
                Canvas(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFFAF3E2))
                        .border(1.dp, IvoryBorder, RoundedCornerShape(8.dp))
                ) {
                    val ceilY = size.height * (0.20f + (-p.ceilingDb / 10f).coerceIn(0f, 0.5f))
                    // Ceiling brickwall beam
                    drawRect(AccentAmberSoft.copy(alpha = 0.25f), Offset(0f, 0f), Size(size.width, ceilY))
                    drawLine(Color(0xFFB91C1C), Offset(0f, ceilY), Offset(size.width, ceilY), 2.5.dp.toPx())
                    // Gain curve
                    val path = Path().apply {
                        moveTo(0f, size.height)
                        lineTo(size.width * 0.62f, ceilY)
                        lineTo(size.width, ceilY)
                    }
                    drawPath(path, AccentAmberSoft, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                }

                LuxuryDialKnob(
                    label = "GAIN RED.",
                    value = abs(grDb).coerceIn(0f, 18f),
                    valueRange = 0f..18f,
                    onValueChange = {},
                    displayValue = "-${String.format("%.1f", abs(grDb))} dB",
                    size = 76.dp,
                    ringColor = Color(0xFFD97706),
                    darkText = true
                )

                Column(modifier = Modifier.weight(0.45f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceEvenly) {
                    IvorySliderRow("THRESHOLD", "${String.format("%.1f", p.thresholdDb)}dB", p.thresholdDb, -24f..0f) { onChange(p.copy(thresholdDb = it)) }
                    IvorySliderRow("CEILING", "${String.format("%.1f", p.ceilingDb)}dB", p.ceilingDb, -6f..0f) { onChange(p.copy(ceilingDb = it)) }
                    IvorySliderRow("RELEASE", "${p.releaseMs.toInt()}ms", p.releaseMs, 10f..400f) { onChange(p.copy(releaseMs = it)) }
                    IvorySliderRow("PUNCH", "${(p.punch * 100).toInt()}%", p.punch, 0f..1f) { onChange(p.copy(punch = it)) }
                }
            }
        }
        }
    }
}

@Composable
private fun IvoryChip(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .heightIn(min = 24.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xFFEEE3CC))
            .border(0.85.dp, IvoryBorder, RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 7.8.sp, fontWeight = FontWeight.Bold, color = IvoryTextDark, maxLines = 1)
    }
}

@Composable
private fun IvorySliderRow(label: String, valText: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = IvoryTextDark, modifier = Modifier.width(62.dp))
        GoldHorizontalSlider(value, range, onChange, trackColor = Color(0xFFD9C7B0), activeColor = AccentAmberSoft, modifier = Modifier.weight(1f), height = 16.dp)
        Text(valText, fontFamily = JetBrainsMonoFont, fontSize = 7.5.sp, color = Color(0xFF7D5324), modifier = Modifier.width(40.dp))
    }
}
