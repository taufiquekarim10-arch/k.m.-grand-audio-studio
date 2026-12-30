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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.NOTE_NAMES
import com.example.ui.components.*
import com.example.ui.theme.JetBrainsMonoFont
import kotlin.math.*

// ============================================================================
// 1. BLOOD OVERDRIVE — Iconic Deep Crimson Metallic Pedal + Red Pilot Jewel
// ============================================================================
@Composable
fun BloodOverdriveFaceplate(
    enabled: Boolean,
    preAmp: Float,
    color: Float,
    postGain: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onPreAmp: (Float) -> Unit,
    onColor: (Float) -> Unit,
    onPostGain: (Float) -> Unit
) {
    var x100 by remember { mutableStateOf(false) }
    val redGlow = Color(0xFFFF4040)
    val cream = Color(0xFFFFECE2)

    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = "Blood Overdrive",
            brandSubtitle = "TUBE SATURATION",
            presets = listOf(
                EmeraldPresetItem("Warm Grit", "Gentle crunch"),
                EmeraldPresetItem("Scream Lead", "High gain"),
                EmeraldPresetItem("Fuzz Wall", "x100 Extreme")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { x100 = false; onPreAmp(0.38f); onColor(0.52f); onPostGain(0.75f) }
                    1 -> { x100 = false; onPreAmp(0.74f); onColor(0.68f); onPostGain(0.65f) }
                    else -> { x100 = true; onPreAmp(0.92f); onColor(0.80f); onPostGain(0.55f) }
                }
            },
            modifier = Modifier.width(96.dp)
        )

        FlWrapperFrame(
            pluginName = "Fruity Blood Overdrive",
            badge = if (x100) "x100" else "OVERDRIVE",
            chassisTop = Color(0xFF6B1A1A),
            chassisBot = Color(0xFF2B0909),
            borderColor = Color(0xFFA83E3E),
            accent = redGlow,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            titleBarColor = Color(0xFF220707),
            headerControls = {
                FlChipButton("x100", x100, redGlow) { x100 = !x100 }
            },
            modifier = Modifier.weight(1f)
        ) {
            // Iconic top faceplate branding strip with glowing red pilot jewel
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF3E0D0D), Color(0xFF561313), Color(0xFF3E0D0D))))
                    .border(1.dp, Color(0xFF8C3131), RoundedCornerShape(4.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    if (enabled) listOf(Color(0xFFFFB0A8), redGlow, Color(0xFF6E0E0E))
                                    else listOf(Color(0xFF4A1B1B), Color(0xFF1F0808))
                                )
                            )
                            .border(1.dp, Color(0xFFC25E5E), CircleShape)
                    )
                    Text(
                        "BLOOD OVERDRIVE",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        letterSpacing = 2.sp,
                        color = cream
                    )
                }
                Text(
                    if (x100) "BOOST ×100 ENGAGED" else "CLASS-A VALVE DRIVE",
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 7.5.sp,
                    color = if (x100) Color(0xFFFFC15E) else Color(0xFFE09F9F)
                )
            }

            // Classic 6-knob horizontal stompbox deck
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0x33140404))
                    .border(0.8.dp, Color(0xFF7D2E2E), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                FlBevelKnob("PRE-BAND", (color * 0.85f).coerceIn(0f, 1f), 0f..1f, onColor, "${(color * 85).toInt()}%", cream, FlKnobStyle.CRIMSON, 0.5f, 44.dp, labelColor = cream, lcdReadout = true)
                FlBevelKnob("COLOR", color, 0f..1f, onColor, "${(color * 100).toInt()}%", Color(0xFFFF9A66), FlKnobStyle.CRIMSON, 0.55f, 44.dp, labelColor = cream, lcdReadout = true)
                FlBevelKnob("PRE-AMP", preAmp, 0f..1f, onPreAmp, "${(preAmp * 100).toInt()}%", redGlow, FlKnobStyle.CRIMSON, 0.45f, 54.dp, labelColor = cream, lcdReadout = true)
                FlBevelKnob("POST FILT", (0.25f + color * 0.65f).coerceIn(0f, 1f), 0f..1f, onColor, "${(color * 100).toInt()}%", Color(0xFFFFC299), FlKnobStyle.CRIMSON, 0.5f, 44.dp, labelColor = cream, lcdReadout = true)
                FlBevelKnob("POST GAIN", postGain, 0f..1f, onPostGain, "${(postGain * 100).toInt()}%", cream, FlKnobStyle.CRIMSON, 0.7f, 48.dp, labelColor = cream, lcdReadout = true)
            }
        }
    }
}

// ============================================================================
// 2. FRUITY FAST DIST — Olive-Charcoal Stompbox + A/B Toggle + Orange Knobs
// ============================================================================
@Composable
fun FruityFastDistFaceplate(
    enabled: Boolean,
    drive: Float,
    tone: Float,
    mix: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onDrive: (Float) -> Unit,
    onTone: (Float) -> Unit,
    onMix: (Float) -> Unit
) {
    var modeB by remember { mutableStateOf(false) }
    val orange = Color(0xFFFF9838)

    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = "Fast Dist",
            brandSubtitle = "CLIPPER PEDAL",
            presets = listOf(
                EmeraldPresetItem("Type A Soft", "Warm saturation"),
                EmeraldPresetItem("Type B Hard", "Aggressive clip"),
                EmeraldPresetItem("Drum Grit", "Parallel punch")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { modeB = false; onDrive(0.45f); onTone(0.58f); onMix(0.75f) }
                    1 -> { modeB = true; onDrive(0.78f); onTone(0.68f); onMix(0.90f) }
                    else -> { modeB = false; onDrive(0.65f); onTone(0.50f); onMix(0.42f) }
                }
            },
            modifier = Modifier.width(96.dp)
        )

        FlWrapperFrame(
            pluginName = "Fruity Fast Dist",
            badge = if (modeB) "MODE B" else "MODE A",
            chassisTop = Color(0xFF3E4234),
            chassisBot = Color(0xFF23261D),
            borderColor = Color(0xFF6B7358),
            accent = orange,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            titleBarColor = Color(0xFF1B1E17),
            headerControls = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FlChipButton("A", !modeB, orange) { modeB = false }
                    FlChipButton("B", modeB, Color(0xFFFFC15E)) { modeB = true }
                }
            },
            modifier = Modifier.weight(1f)
        ) {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF141610))
                        .border(1.2.dp, Color(0xFF535B43), RoundedCornerShape(4.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                        val w = size.width; val h = size.height; val midY = h / 2f
                        drawLine(Color(0xFF2D3324), Offset(0f, midY), Offset(w, midY), 1f)
                        drawLine(Color(0xFF2D3324), Offset(w / 2f, 0f), Offset(w / 2f, h), 1f)
                        val k = 1.2f + drive * 7.5f
                        val path = Path()
                        for (i in 0..80) {
                            val x = (i / 80f) * 2f - 1f
                            val y = if (modeB) (x * k).coerceIn(-0.92f, 0.92f) else tanh(x * k)
                            val px = (i / 80f) * w
                            val py = midY - y * h * 0.44f
                            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                        }
                        drawPath(path, orange, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
                    }
                    Text(
                        if (modeB) "HARD CLIP • ${(drive * 100).toInt()}%" else "SOFT TANH • ${(drive * 100).toInt()}%",
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 6.8.sp,
                        color = orange,
                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1.1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        FlBevelKnob("PRE", drive, 0f..1f, onDrive, "${(drive * 100).toInt()}%", orange, FlKnobStyle.ORANGE, 0.45f, 48.dp, lcdReadout = true)
                        FlBevelKnob("THRES", tone, 0f..1f, onTone, "${(tone * 100).toInt()}%", Color(0xFFFFC15E), FlKnobStyle.ORANGE, 0.55f, 48.dp, lcdReadout = true)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        FlBevelKnob("MIX", mix, 0f..1f, onMix, "${(mix * 100).toInt()}%", Color(0xFFA8E05F), FlKnobStyle.DARK, 0.7f, 44.dp, lcdReadout = true)
                        FlBevelKnob("POST", (0.5f + mix * 0.5f).coerceIn(0f, 1f), 0f..1f, onMix, "${(50 + mix * 50).toInt()}%", Color(0xFFDDE3CF), FlKnobStyle.DARK, 0.8f, 44.dp, lcdReadout = true)
                    }
                }
            }
        }
    }
}

// ============================================================================
// 3. FRUITY WAVESHAPER — Iconic Black Grid + Glowing Yellow Bipolar Spline
// ============================================================================
@Composable
fun FruityWaveshaperFaceplate(
    enabled: Boolean,
    drive: Float,
    tone: Float,
    mix: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onDrive: (Float) -> Unit,
    onTone: (Float) -> Unit,
    onMix: (Float) -> Unit
) {
    val gold = Color(0xFFFFD24D)
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = "WaveShaper",
            brandSubtitle = "SPLINE DISTORTION",
            presets = listOf(
                EmeraldPresetItem("Tube Curve", "Warm fold"),
                EmeraldPresetItem("Aggressive", "Steep S-curve"),
                EmeraldPresetItem("Wavefold", "Harmonic bite")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { onDrive(0.40f); onTone(0.55f); onMix(0.65f) }
                    1 -> { onDrive(0.85f); onTone(0.75f); onMix(0.90f) }
                    else -> { onDrive(0.68f); onTone(0.90f); onMix(0.72f) }
                }
            },
            modifier = Modifier.width(96.dp)
        )

        FlWrapperFrame(
            pluginName = "Fruity WaveShaper",
            badge = "BIPOLAR",
            chassisTop = Color(0xFF2B2E33),
            chassisBot = Color(0xFF181A1D),
            borderColor = Color(0xFF565E68),
            accent = gold,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            modifier = Modifier.weight(1f)
        ) {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1.45f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF090A0C))
                        .border(1.2.dp, Color(0xFF474E56), RoundedCornerShape(4.dp))
                        .pointerInput(Unit) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                onDrive((drive - drag.y / 140f).coerceIn(0f, 1f))
                                onTone((tone + drag.x / 180f).coerceIn(0f, 1f))
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                        val w = size.width; val h = size.height
                        for (i in 0..8) {
                            val gx = i * w / 8f
                            val gy = i * h / 8f
                            drawLine(Color(0xFF232830), Offset(gx, 0f), Offset(gx, h), if (i == 4) 1.4f else 0.7f)
                            drawLine(Color(0xFF232830), Offset(0f, gy), Offset(w, gy), if (i == 4) 1.4f else 0.7f)
                        }
                        // Diagonal unity reference
                        drawLine(Color.White.copy(alpha = 0.14f), Offset(0f, h), Offset(w, 0f), 1f)
                        // Bipolar golden waveshaper curve
                        val path = Path()
                        for (i in 0..64) {
                            val t = i / 64f
                            val shaped = if (tone > 0.7f) {
                                sin(t * (1f + drive * 2.4f) * PI * 0.5).toFloat().coerceIn(0f, 1f)
                            } else {
                                t.pow(1f / (1f + drive * 3.2f))
                            }
                            val px = t * w
                            val py = h - shaped * h
                            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                        }
                        drawPath(path, gold.copy(alpha = 0.22f), style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
                        drawPath(path, gold, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
                        // Control handle dot
                        val hx = w * 0.42f
                        val hy = h * (1f - (0.42f).pow(1f / (1f + drive * 3.2f)))
                        drawCircle(gold, 6.dp.toPx(), Offset(hx, hy))
                        drawCircle(Color.White, 6.dp.toPx(), Offset(hx, hy), style = Stroke(1.3.dp.toPx()))
                    }
                    Text("DRAG CURVE", fontFamily = JetBrainsMonoFont, fontSize = 6.5.sp, color = gold.copy(alpha = 0.8f), modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp))
                }
                Column(
                    modifier = Modifier.width(86.dp).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    FlBevelKnob("PRE", drive, 0f..1f, onDrive, "${(drive * 100).toInt()}%", gold, FlKnobStyle.GOLD, 0.4f, 44.dp, lcdReadout = true)
                    FlBevelKnob("SHAPE", tone, 0f..1f, onTone, "${(tone * 100).toInt()}%", Color(0xFFFF9838), FlKnobStyle.DARK, 0.55f, 44.dp, lcdReadout = true)
                    FlBevelKnob("MIX", mix, 0f..1f, onMix, "${(mix * 100).toInt()}%", Color(0xFF77D94C), FlKnobStyle.DARK, 0.5f, 42.dp, lcdReadout = true)
                }
            }
        }
    }
}

// ============================================================================
// 4. HARDCORE AMP — Brushed Gold/Brass Head + Black Tolex Cabinet
// ============================================================================
@Composable
fun HardcoreAmpFaceplate(
    enabled: Boolean,
    gain: Float,
    bass: Float,
    mid: Float,
    treble: Float,
    cabinet: Float,
    mix: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onGain: (Float) -> Unit,
    onBass: (Float) -> Unit,
    onMid: (Float) -> Unit,
    onTreble: (Float) -> Unit,
    onCabinet: (Float) -> Unit,
    onMix: (Float) -> Unit
) {
    val brass = Color(0xFFE0B454)
    val darkText = Color(0xFF1F170A)

    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = "Hardcore",
            brandSubtitle = "GUITAR AMP STACK",
            presets = listOf(
                EmeraldPresetItem("Classic Crunch", "British stack"),
                EmeraldPresetItem("High Gain", "Metal lead"),
                EmeraldPresetItem("Warm Clean", "Jazz combo")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { onGain(0.58f); onBass(0.6f); onMid(0.55f); onTreble(0.62f); onCabinet(0.75f) }
                    1 -> { onGain(0.88f); onBass(0.7f); onMid(0.35f); onTreble(0.78f); onCabinet(0.82f) }
                    else -> { onGain(0.24f); onBass(0.55f); onMid(0.50f); onTreble(0.58f); onCabinet(0.65f) }
                }
            },
            modifier = Modifier.width(96.dp)
        )

        FlWrapperFrame(
            pluginName = "Hardcore Guitar Effects",
            badge = "4×12 CAB",
            chassisTop = Color(0xFF232220),
            chassisBot = Color(0xFF121110),
            borderColor = Color(0xFF9C7A33),
            accent = brass,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            titleBarColor = Color(0xFF161411),
            modifier = Modifier.weight(1f)
        ) {
            // Black tolex mesh grille strip on top
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF171614))
                    .border(1.dp, Color(0xFF524428), RoundedCornerShape(4.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    var x = 0f
                    while (x < size.width) {
                        drawLine(Color.White.copy(alpha = 0.04f), Offset(x, 0f), Offset(x, size.height), 1f)
                        x += 6.dp.toPx()
                    }
                    var y = 0f
                    while (y < size.height) {
                        drawLine(Color.White.copy(alpha = 0.04f), Offset(0f, y), Offset(size.width, y), 1f)
                        y += 6.dp.toPx()
                    }
                }
                Text(
                    "HARDCORE",
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    letterSpacing = 4.sp,
                    color = brass,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // Iconic brushed brass/gold control strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFD1AE62), Color(0xFFA68138), Color(0xFF8C6B2C))))
                    .border(1.2.dp, Color(0xFFFFE099), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Red amp pilot jewel
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (enabled) Color(0xFFFF3B30) else Color(0xFF421210))
                        .border(1.5.dp, Color(0xFF2B1E0D), CircleShape)
                )
                FlBevelKnob("GAIN", gain, 0f..1f, onGain, "${(gain * 100).toInt()}%", Color(0xFFFF453A), FlKnobStyle.DARK, 0.55f, 44.dp, labelColor = darkText, lcdReadout = true)
                FlBevelKnob("BASS", bass, 0f..1f, onBass, "${(bass * 10).toInt()}", brass, FlKnobStyle.DARK, 0.55f, 40.dp, labelColor = darkText, lcdReadout = true)
                FlBevelKnob("MID", mid, 0f..1f, onMid, "${(mid * 10).toInt()}", brass, FlKnobStyle.DARK, 0.5f, 40.dp, labelColor = darkText, lcdReadout = true)
                FlBevelKnob("TREBLE", treble, 0f..1f, onTreble, "${(treble * 10).toInt()}", brass, FlKnobStyle.DARK, 0.6f, 40.dp, labelColor = darkText, lcdReadout = true)
                FlBevelKnob("CAB", cabinet, 0f..1f, onCabinet, "${(cabinet * 100).toInt()}%", Color(0xFFFF9838), FlKnobStyle.DARK, 0.7f, 40.dp, labelColor = darkText, lcdReadout = true)
                FlBevelKnob("MIX", mix, 0f..1f, onMix, "${(mix * 100).toInt()}%", Color(0xFF77D94C), FlKnobStyle.DARK, 1f, 40.dp, labelColor = darkText, lcdReadout = true)
            }
        }
    }
}

// ============================================================================
// 5. FRUITY LOVE PHILTER — Dark Plum 8-Bank Matrix + Magenta Filter Curve
// ============================================================================
@Composable
fun FruityLovePhilterFaceplate(
    enabled: Boolean,
    mode: Int,
    cutoff: Float,
    resonance: Float,
    envAmt: Float,
    lfoRateHz: Float,
    drive: Float,
    mix: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onMode: (Int) -> Unit,
    onCutoff: (Float) -> Unit,
    onResonance: (Float) -> Unit,
    onEnvAmt: (Float) -> Unit,
    onLfoRate: (Float) -> Unit,
    onDrive: (Float) -> Unit,
    onMix: (Float) -> Unit
) {
    var bank by remember { mutableIntStateOf(0) }
    val pink = Color(0xFFFF4FA3)

    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = "Love Philter",
            brandSubtitle = "8-BANK MOD FILTER",
            presets = listOf(
                EmeraldPresetItem("Warm LP Sweep", "Resonant lowpass"),
                EmeraldPresetItem("Band Vocal", "Formant bandpass"),
                EmeraldPresetItem("HP Build-Up", "DJ riser sweep")
            ),
            selectedPresetIndex = mode,
            onSelectPreset = { i -> onMode(i); onCutoff(if (i == 0) 0.55f else if (i == 1) 0.5f else 0.35f) },
            modifier = Modifier.width(96.dp)
        )

        FlWrapperFrame(
            pluginName = "Fruity Love Philter",
            badge = "BANK ${bank + 1}",
            chassisTop = Color(0xFF342638),
            chassisBot = Color(0xFF1D1520),
            borderColor = Color(0xFF7D508A),
            accent = pink,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            titleBarColor = Color(0xFF18111B),
            headerControls = {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (b in 0..7) {
                        FlChipButton("${b + 1}", bank == b, pink) { bank = b }
                    }
                }
            },
            modifier = Modifier.weight(1f)
        ) {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Resonant curve window
                Column(modifier = Modifier.weight(1.1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF120C14))
                            .border(1.2.dp, pink.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                            .pointerInput(Unit) {
                                detectDragGestures { change, drag ->
                                    change.consume()
                                    onCutoff((cutoff + drag.x / 200f).coerceIn(0.05f, 0.98f))
                                    onResonance((resonance - drag.y / 140f).coerceIn(0f, 1f))
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                            val w = size.width; val h = size.height
                            val fc = cutoff.coerceIn(0.08f, 0.92f)
                            val path = Path()
                            for (i in 0..64) {
                                val t = i / 64f
                                val base = when (mode) {
                                    1 -> exp(-((t - fc) * 7f).pow(2)).coerceIn(0f, 1f)
                                    2 -> 1f / (1f + exp(-(t - fc) * 14f))
                                    else -> 1f / (1f + exp((t - fc) * 14f))
                                }
                                val peak = resonance * 0.45f * exp(-((t - fc) * 14f).pow(2))
                                val y = h * (0.90f - (base * 0.58f + peak).coerceIn(0f, 0.88f))
                                if (i == 0) path.moveTo(0f, y) else path.lineTo(t * w, y)
                            }
                            drawPath(path, pink.copy(alpha = 0.25f), style = Stroke(7.dp.toPx()))
                            drawPath(path, pink, style = Stroke(2.4.dp.toPx()))
                            drawCircle(pink, 5.dp.toPx(), Offset(fc * w, h * (0.4f - resonance * 0.24f)))
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        listOf("LP" to 0, "BP" to 1, "HP" to 2).forEach { (lbl, m) ->
                            FlChipButton(lbl, mode == m, pink) { onMode(m) }
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceEvenly) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        FlBevelKnob("CUT", cutoff, 0.05f..0.98f, onCutoff, "${(cutoff * 100).toInt()}%", pink, FlKnobStyle.PURPLE, 0.58f, 44.dp, lcdReadout = true)
                        FlBevelKnob("RES", resonance, 0f..1f, onResonance, "${(resonance * 100).toInt()}%", Color(0xFFFF8AD4), FlKnobStyle.PURPLE, 0.42f, 44.dp, lcdReadout = true)
                        FlBevelKnob("ENV", envAmt, 0f..1f, onEnvAmt, "${(envAmt * 100).toInt()}%", Color(0xFFA77BFF), FlKnobStyle.DARK, 0.35f, 40.dp)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        FlBevelKnob("LFO", lfoRateHz, 0.1f..10f, onLfoRate, "${String.format("%.1f", lfoRateHz)}Hz", Color(0xFF39C5E8), FlKnobStyle.DARK, 1.8f, 40.dp)
                        FlBevelKnob("DRIVE", drive, 0f..1f, onDrive, "${(drive * 100).toInt()}%", Color(0xFFFF8F2B), FlKnobStyle.ORANGE, 0.2f, 40.dp)
                        FlBevelKnob("MIX", mix, 0f..1f, onMix, "${(mix * 100).toInt()}%", Color(0xFF77D94C), FlKnobStyle.DARK, 0.85f, 40.dp)
                    }
                }
            }
        }
    }
}

// ============================================================================
// 6. FRUITY MODULATION SLIDER RACK — Chorus, Flangus, Phaser, Tremolo, Lo-Fi
//    Authentic classic FL Desktop HORIZONTAL SLIDERS + Distinct Chassis Hue
// ============================================================================
data class ModSliderControl(
    val label: String,
    val value: Float,
    val range: ClosedFloatingPointRange<Float>,
    val display: String,
    val onChange: (Float) -> Unit
)

@Composable
fun FruityModSliderFaceplate(
    title: String,
    badge: String,
    chassisTop: Color,
    chassisBot: Color,
    borderColor: Color,
    accent: Color,
    enabled: Boolean,
    lfoRateHz: Float,
    lfoDepth: Float,
    outLevel: Float,
    controls: List<ModSliderControl>,
    onToggleEnabled: () -> Unit
) {
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = title,
            brandSubtitle = badge,
            presets = listOf(
                EmeraldPresetItem("Subtle", "Natural width"),
                EmeraldPresetItem("Wide Lush", "Deep stereo"),
                EmeraldPresetItem("Extreme", "Psychedelic")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                controls.getOrNull(1)?.onChange?.invoke(
                    when (i) { 0 -> 0.30f; 1 -> 0.65f; else -> 0.92f }.let { norm ->
                        val r = controls[1].range
                        r.start + norm * (r.endInclusive - r.start)
                    }
                )
            },
            modifier = Modifier.width(96.dp)
        )

        FlWrapperFrame(
            pluginName = title,
            badge = badge,
            chassisTop = chassisTop,
            chassisBot = chassisBot,
            borderColor = borderColor,
            accent = accent,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            modifier = Modifier.weight(1f)
        ) {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // LEFT: Animated dual-phase LFO wave oscilloscope
                Box(
                    modifier = Modifier
                        .weight(0.75f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF0D1114))
                        .border(1.1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                        val midY = size.height / 2f
                        drawLine(Color.White.copy(alpha = 0.1f), Offset(0f, midY), Offset(size.width, midY), 1f)
                        val pL = Path(); val pR = Path()
                        val freq = (1.5f + lfoRateHz * 0.7f).coerceIn(1.2f, 8f)
                        val amp = size.height * 0.38f * lfoDepth.coerceIn(0.15f, 1f)
                        for (i in 0..64) {
                            val t = i / 64f
                            val yL = midY - sin(t * freq * PI).toFloat() * amp
                            val yR = midY - sin(t * freq * PI + 1.3f).toFloat() * amp
                            if (i == 0) { pL.moveTo(0f, yL); pR.moveTo(0f, yR) }
                            else { pL.lineTo(t * size.width, yL); pR.lineTo(t * size.width, yR) }
                        }
                        drawPath(pR, accent.copy(alpha = 0.45f), style = Stroke(2.dp.toPx()))
                        drawPath(pL, accent, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
                    }
                    Text(
                        "LFO ${String.format("%.1f", lfoRateHz)}Hz",
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 6.5.sp,
                        color = accent,
                        modifier = Modifier.align(Alignment.BottomStart).padding(5.dp)
                    )
                }

                // RIGHT: Classic FL horizontal slider rack
                Column(
                    modifier = Modifier
                        .weight(1.35f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0x440D1114))
                        .border(0.8.dp, borderColor.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    controls.forEach { ctrl ->
                        FlHorizontalSlider(
                            label = ctrl.label,
                            value = ctrl.value,
                            valueRange = ctrl.range,
                            onValueChange = ctrl.onChange,
                            displayValue = ctrl.display,
                            accent = accent
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 7. PITCHER — Cool Blue-Steel, REAL Black & White Piano Keys + Pitch Needle
// ============================================================================
@Composable
fun PitcherFaceplate(
    title: String = "Pitcher",
    enabled: Boolean,
    rootNote: Int,
    enabledIntervals: Set<Int>,
    speedMs: Float,
    amount: Float,
    formant: Float,
    humanize: Float,
    mix: Float,
    outLevel: Float,
    accent: Color = Color(0xFF77D94C),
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
    val blackNotes = setOf(1, 3, 6, 8, 10)
    val whiteNotes = listOf(0, 2, 4, 5, 7, 9, 11)

    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = title,
            brandSubtitle = "REALTIME PITCH",
            presets = listOf(
                EmeraldPresetItem("Hard Auto", "0ms T-Pain lock"),
                EmeraldPresetItem("Natural Pop", "35ms smooth"),
                EmeraldPresetItem("Afro Melodic", "18ms warm")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { onSpeed(0f); onAmount(1f); onHumanize(0f) }
                    1 -> { onSpeed(38f); onAmount(0.85f); onHumanize(0.28f) }
                    else -> { onSpeed(18f); onAmount(0.95f); onHumanize(0.14f) }
                }
            },
            modifier = Modifier.width(96.dp)
        )

        FlWrapperFrame(
            pluginName = title,
            badge = "KEY ${NOTE_NAMES.getOrElse(rootNote) { "C" }}",
            chassisTop = Color(0xFF283745),
            chassisBot = Color(0xFF172029),
            borderColor = Color(0xFF4F6B85),
            accent = accent,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            titleBarColor = Color(0xFF141C24),
            headerControls = {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    FlChipButton("AUTO KEY", false, Color(0xFF39C5E8), onClick = onAutoDetectKey)
                    if (onOpenPianoRoll != null) {
                        FlChipButton("EDITOR", true, Color(0xFFFFB23F), onClick = onOpenPianoRoll)
                    }
                }
            },
            modifier = Modifier.weight(1f)
        ) {
            // Top section: Giant Pitch Gauge + Speed Knob + 4 Fine Knobs
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Iconic Pitcher semicircular pitch-correction dial
                Box(
                    modifier = Modifier
                        .width(110.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF10171E))
                        .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                        val c = Offset(size.width / 2f, size.height * 0.82f)
                        val r = size.minDimension * 0.68f
                        drawArc(Color(0xFF2A3846), 190f, 160f, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
                        drawArc(accent, 250f, 40f, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
                        val sway = sin(outLevel * 12f) * (1f - amount * 0.7f) * 35f
                        val ang = (270f + sway) * (PI / 180.0)
                        drawLine(Color(0xFFFF5252), c, Offset(c.x + (cos(ang) * r * 0.88f).toFloat(), c.y + (sin(ang) * r * 0.88f).toFloat()), 2.dp.toPx(), cap = StrokeCap.Round)
                        drawCircle(accent, 4.dp.toPx(), c)
                    }
                    Text(
                        NOTE_NAMES.getOrElse(rootNote) { "C" },
                        fontFamily = JetBrainsMonoFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = accent,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp)
                    )
                }

                FlBevelKnob("SPEED", speedMs, 0f..150f, onSpeed, "${speedMs.toInt()}ms", accent, FlKnobStyle.BLUE, 25f, 48.dp, lcdReadout = true)
                FlBevelKnob("AMT", amount, 0f..1f, onAmount, "${(amount * 100).toInt()}%", Color(0xFF39C5E8), FlKnobStyle.BLUE, 0.9f, 42.dp, lcdReadout = true)
                FlBevelKnob("FORMANT", formant, 0f..1f, onFormant, "${(formant * 100).toInt()}%", Color(0xFFFFB23F), FlKnobStyle.DARK, 0.5f, 42.dp, lcdReadout = true)
                FlBevelKnob("HUMAN", humanize, 0f..1f, onHumanize, "${(humanize * 100).toInt()}%", Color(0xFFA77BFF), FlKnobStyle.DARK, 0.15f, 40.dp)
                FlBevelKnob("MIX", mix, 0f..1f, onMix, "${(mix * 100).toInt()}%", accent, FlKnobStyle.DARK, 1f, 40.dp)
            }

            // Bottom section: Real 1-octave interactive Black & White piano keyboard!
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF0E1318))
                    .border(1.dp, Color(0xFF42586B), RoundedCornerShape(4.dp))
                    .padding(3.dp)
            ) {
                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    whiteNotes.forEach { n ->
                        val rel = (n - rootNote + 12) % 12
                        val active = enabledIntervals.contains(rel)
                        val isRoot = n == rootNote
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
                                .background(
                                    when {
                                        isRoot -> accent
                                        active -> Color(0xFFCDEBD8)
                                        else -> Color(0xFFECEFF2)
                                    }
                                )
                                .border(0.7.dp, Color(0xFF28323C), RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
                                .clickable { onToggleNote(n) },
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Text(
                                NOTE_NAMES[n],
                                fontSize = 7.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isRoot) Color(0xFF0B1410) else Color(0xFF222930),
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                    }
                }
                // Overlaid black keys aligned between white keys
                Row(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.58f).padding(horizontal = 12.dp)) {
                    listOf(1, 3, -1, 6, 8, 10).forEach { bn ->
                        Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                            if (bn in blackNotes) {
                                val rel = (bn - rootNote + 12) % 12
                                val active = enabledIntervals.contains(rel)
                                val isRoot = bn == rootNote
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.62f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
                                        .background(if (isRoot) accent else if (active) Color(0xFF2C5B44) else Color(0xFF171C22))
                                        .border(0.8.dp, if (active) accent else Color(0xFF3E4A56), RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
                                        .clickable {
                                            if (active) onToggleNote(bn) else onRootNote(bn)
                                        }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 8. FRUITY STEREO SHAPER — Teal-Silver 4 Bipolar Matrix Faders + Lissajous
// ============================================================================
@Composable
fun FruityStereoShaperFaceplate(
    enabled: Boolean,
    width: Float,
    delayMs: Float,
    outGain: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onWidth: (Float) -> Unit,
    onDelay: (Float) -> Unit,
    onOutGain: (Float) -> Unit
) {
    val cyan = Color(0xFF5CE1E6)
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = "Stereo Shaper",
            brandSubtitle = "M/S MATRIX MIXER",
            presets = listOf(
                EmeraldPresetItem("Wide Stereo", "Lush spread"),
                EmeraldPresetItem("Haas Doubler", "18ms offset"),
                EmeraldPresetItem("Mono Check", "Center focus")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { onWidth(1.35f); onDelay(6f) }
                    1 -> { onWidth(1.1f); onDelay(18f) }
                    else -> { onWidth(0f); onDelay(0f) }
                }
            },
            modifier = Modifier.width(96.dp)
        )

        FlWrapperFrame(
            pluginName = "Fruity Stereo Shaper",
            badge = "4-CH MATRIX",
            chassisTop = Color(0xFF3D494F),
            chassisBot = Color(0xFF232B2F),
            borderColor = Color(0xFF637680),
            accent = cyan,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            modifier = Modifier.weight(1f)
        ) {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Classic 4 tall bipolar center-zero faders (R->L, L->L, R->R, L->R)
                Row(
                    modifier = Modifier
                        .weight(1.3f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF1A2024))
                        .border(1.dp, Color(0xFF4D5D66), RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    FlTallFader("R→L", (width - 1f).coerceIn(-1f, 1f), -1f..1f, { onWidth(1f + it) }, Color(0xFFFF8F2B), bipolar = true, displayValue = "${((width - 1f) * 100).toInt()}%")
                    FlTallFader("L→L", outGain, 0f..1.5f, onOutGain, Color(0xFF77D94C), bipolar = false, displayValue = "${(outGain * 100).toInt()}%")
                    FlTallFader("R→R", outGain, 0f..1.5f, onOutGain, Color(0xFF77D94C), bipolar = false, displayValue = "${(outGain * 100).toInt()}%")
                    FlTallFader("L→R", (width - 1f).coerceIn(-1f, 1f), -1f..1f, { onWidth(1f + it) }, cyan, bipolar = true, displayValue = "${((width - 1f) * 100).toInt()}%")
                    FlTallFader("DEL", delayMs, 0f..35f, onDelay, Color(0xFFF5C842), bipolar = false, displayValue = "${delayMs.toInt()}ms")
                }

                // Live Lissajous diamond vectorscope
                Box(
                    modifier = Modifier
                        .weight(0.9f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF0C1114))
                        .border(1.dp, cyan.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension * 0.44f
                        drawLine(Color.White.copy(alpha = 0.12f), Offset(c.x - r, c.y), Offset(c.x + r, c.y), 1f)
                        drawLine(Color.White.copy(alpha = 0.12f), Offset(c.x, c.y - r), Offset(c.x, c.y + r), 1f)
                        val wSpread = (0.15f + width.coerceIn(0f, 1.8f) * 0.45f) * r
                        val hLen = r * (0.45f + outLevel.coerceIn(0.15f, 1f) * 0.52f)
                        val p = Path().apply {
                            moveTo(c.x, c.y - hLen); lineTo(c.x + wSpread, c.y); lineTo(c.x, c.y + hLen); lineTo(c.x - wSpread, c.y); close()
                        }
                        drawPath(p, cyan.copy(alpha = 0.18f))
                        drawPath(p, cyan, style = Stroke(2.dp.toPx()))
                    }
                    Text("WIDTH ${(width * 100).toInt()}%", fontFamily = JetBrainsMonoFont, fontSize = 6.8.sp, color = cyan, modifier = Modifier.align(Alignment.BottomCenter).padding(5.dp))
                }
            }
        }
    }
}

// ============================================================================
// 9. FRUITY BALANCE — Minimal Classic Charcoal 2-Giant-Knob Utility
// ============================================================================
@Composable
fun FruityBalanceFaceplate(
    enabled: Boolean,
    volume: Float,
    pan: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onVolume: (Float) -> Unit,
    onPan: (Float) -> Unit
) {
    val green = Color(0xFF77D94C)
    val cyan = Color(0xFF39C5E8)
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = "Fruity Balance",
            brandSubtitle = "TRIM & PAN",
            presets = listOf(
                EmeraldPresetItem("Unity", "0 dB Center"),
                EmeraldPresetItem("Boost +3dB", "Clean trim"),
                EmeraldPresetItem("Wide Right", "R35 pan")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { onVolume(1f); onPan(0f) }
                    1 -> { onVolume(1.3f); onPan(0f) }
                    else -> { onVolume(1f); onPan(0.35f) }
                }
            },
            modifier = Modifier.width(96.dp)
        )

        FlWrapperFrame(
            pluginName = "Fruity Balance",
            badge = "GAIN UTILITY",
            chassisTop = Color(0xFF363B40),
            chassisBot = Color(0xFF212428),
            borderColor = Color(0xFF565E66),
            accent = green,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                FlBevelKnob("PAN", pan, -1f..1f, onPan, if (pan < -0.05f) "L${(-pan * 100).toInt()}" else if (pan > 0.05f) "R${(pan * 100).toInt()}" else "C", cyan, FlKnobStyle.BLUE, 0f, 74.dp, bipolar = true, lcdReadout = true)
                // Center dual vertical peak meter column
                Row(
                    modifier = Modifier.height(100.dp).width(34.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF0F1215)).border(1.dp, Color(0xFF454E56), RoundedCornerShape(4.dp)).padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    repeat(2) { ch ->
                        val lvl = (outLevel * volume * if (ch == 0) (1f - pan.coerceAtLeast(0f) * 0.5f) else (1f + pan.coerceAtMost(0f) * 0.5f)).coerceIn(0f, 1f)
                        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFF1A2026))) {
                            Box(modifier = Modifier.fillMaxWidth().fillMaxHeight(lvl).align(Alignment.BottomCenter).background(Brush.verticalGradient(listOf(Color(0xFFFF5252), Color(0xFFF5C842), green))))
                        }
                    }
                }
                FlBevelKnob("VOLUME", volume, 0f..1.5f, onVolume, "${(volume * 100).toInt()}%", green, FlKnobStyle.GREEN, 1f, 74.dp, lcdReadout = true)
            }
        }
    }
}

// ============================================================================
// 10. GATE / DE-ESSER / DENOISER — Distinct Floor/Notch Scopes
// ============================================================================
@Composable
fun FruityGateDeEsserFaceplate(
    title: String,
    badge: String,
    accent: Color,
    chassisTop: Color,
    chassisBot: Color,
    enabled: Boolean,
    primaryLabel: String,
    primaryValue: Float,
    primaryRange: ClosedFloatingPointRange<Float>,
    primaryDisplay: String,
    onPrimary: (Float) -> Unit,
    secondaryLabel: String,
    secondaryValue: Float,
    secondaryRange: ClosedFloatingPointRange<Float>,
    secondaryDisplay: String,
    onSecondary: (Float) -> Unit,
    tertiaryLabel: String,
    tertiaryValue: Float,
    tertiaryRange: ClosedFloatingPointRange<Float>,
    tertiaryDisplay: String,
    onTertiary: (Float) -> Unit,
    outLevel: Float,
    onToggleEnabled: () -> Unit
) {
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = title,
            brandSubtitle = badge,
            presets = listOf(
                EmeraldPresetItem("Light Clean", "Transparent"),
                EmeraldPresetItem("Vocal Tight", "Studio focus"),
                EmeraldPresetItem("Aggressive", "Max clamp")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                val f = when (i) { 0 -> 0.25f; 1 -> 0.55f; else -> 0.85f }
                onPrimary(primaryRange.start + f * (primaryRange.endInclusive - primaryRange.start))
            },
            modifier = Modifier.width(96.dp)
        )

        FlWrapperFrame(
            pluginName = title,
            badge = badge,
            chassisTop = chassisTop,
            chassisBot = chassisBot,
            borderColor = accent.copy(alpha = 0.55f),
            accent = accent,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF0E1214))
                    .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    val norm = ((primaryValue - primaryRange.start) / (primaryRange.endInclusive - primaryRange.start).coerceAtLeast(1e-4f)).coerceIn(0f, 1f)
                    val floorY = size.height * (1f - norm * 0.72f)
                    drawRect(Color(0x28FF4040), Offset(0f, floorY), Size(size.width, size.height - floorY))
                    val cols = 48
                    val bw = size.width / cols
                    for (i in 0 until cols) {
                        val hFrac = (0.12f + 0.78f * abs(sin(i * 0.42f + outLevel * 8f))) * outLevel.coerceIn(0.32f, 1f)
                        val barTop = size.height * (1f - hFrac)
                        val col = if (barTop > floorY) Color(0xFF475159) else accent
                        drawRect(col, Offset(i * bw + 1f, barTop), Size((bw - 2f).coerceAtLeast(1f), size.height - barTop))
                    }
                    drawLine(Color(0xFFFF5252), Offset(0f, floorY), Offset(size.width, floorY), 2.dp.toPx())
                }
                Text(
                    "$primaryLabel $primaryDisplay",
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 7.sp,
                    color = accent,
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                FlBevelKnob(primaryLabel, primaryValue, primaryRange, onPrimary, primaryDisplay, accent, FlKnobStyle.DARK, (primaryRange.start + primaryRange.endInclusive) / 2f, 44.dp, lcdReadout = true)
                FlBevelKnob(secondaryLabel, secondaryValue, secondaryRange, onSecondary, secondaryDisplay, Color(0xFFF5C842), FlKnobStyle.DARK, (secondaryRange.start + secondaryRange.endInclusive) / 2f, 44.dp, lcdReadout = true)
                FlBevelKnob(tertiaryLabel, tertiaryValue, tertiaryRange, onTertiary, tertiaryDisplay, Color(0xFF5CE1E6), FlKnobStyle.DARK, (tertiaryRange.start + tertiaryRange.endInclusive) / 2f, 44.dp, lcdReadout = true)
            }
        }
    }
}
