package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlin.math.*

// =========================================================================
// 6. GRAND DE-ESSER (GDS) — Crimson Velvet & Gold + Warm Cream Canvas
// =========================================================================
@Composable
fun GrandDeEsserLuxuryFaceplate(
    p: GrandDeEsserParams,
    outLevel: Float,
    onChange: (GrandDeEsserParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var presetIdx by remember { mutableIntStateOf(0) }
    var modeIdx by remember { mutableIntStateOf(1) } // 0=MALE, 1=FEMALE, 2=SPLIT
    var wideMode by remember { mutableStateOf(true) }
    var listenS by remember { mutableStateOf(false) }
    val presets = listOf(
        EmeraldPresetItem("Smooth Vocal", "Natural • Silky"),
        EmeraldPresetItem("Bongo Soft", "Soft • Controlled"),
        EmeraldPresetItem("Gospel Gentle", "Gentle • Warm"),
        EmeraldPresetItem("Trap Clean", "Clean • Precise"),
        EmeraldPresetItem("Crisp Podcast", "Balanced • Clear")
    )
    val crimsonDark = Color(0xFF3E070E)
    val crimsonMid = Color(0xFF6B0F1A)
    val creamCard = Color(0xFFF6ECDD)

    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "GRAND DE-ESSER",
            brandSubtitle = "TAME • SMOOTH • POLISH",
            presets = presets,
            selectedPresetIndex = presetIdx,
            onSelectPreset = { idx ->
                presetIdx = idx
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, freqHz = 6500f, thresholdDb = -24f, amount = 0.62f, smooth = 0.60f)
                        1 -> p.copy(enabled = true, freqHz = 5800f, thresholdDb = -22f, amount = 0.55f, smooth = 0.72f)
                        2 -> p.copy(enabled = true, freqHz = 7200f, thresholdDb = -26f, amount = 0.48f, smooth = 0.65f)
                        3 -> p.copy(enabled = true, freqHz = 6800f, thresholdDb = -20f, amount = 0.76f, smooth = 0.45f)
                        else -> p.copy(enabled = true, freqHz = 6200f, thresholdDb = -23f, amount = 0.58f, smooth = 0.58f)
                    }
                )
            },
            modifier = Modifier.width(120.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandDeEsserLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = false,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.radialGradient(listOf(crimsonMid, crimsonDark), radius = 780f))
                
                .border(1.3.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("GRAND De-Esser", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AccentGoldBright)
                    Box(Modifier.clip(RoundedCornerShape(4.dp)).background(Color(0xFF4D0B13)).border(0.8.dp, AccentAmberSoft, RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                        Text("GDS", fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = AccentGoldBright)
                    }
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) })
                }
                EmeraldHorizontalMeter(outLevel, "OUTPUT")
            }

            // Cream Hero: Spiky S -> Smooth S + Jagged crimson waveform transforming to silky peach
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFFFCF3E6), Color(0xFFF3E2CC))))
                    .border(1.dp, AccentAmberSoft, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("S", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 36.sp, color = Color(0xFF8B1D24))
                    Text("SHARP S", fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6B1E1E))
                }
                Text("→", fontSize = 18.sp, color = Color(0xFFC28C46), fontWeight = FontWeight.Bold)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("S", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Medium, fontSize = 36.sp, color = Color(0xFFD6A888))
                    Text("SMOOTH S", fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8C5B3D))
                }
                Canvas(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    val w = size.width
                    val h = size.height
                    val cy = h * 0.5f
                    val splitX = w * 0.52f
                    // Spiky harsh crimson waveform
                    for (i in 0 until 42) {
                        val x = (i / 42f) * splitX
                        val env = (0.28f + 0.72f * abs(sin(i * 0.9f))) * exp(-((i - 16f) / 18f).pow(2))
                        val bh = h * 0.44f * (env + 0.14f)
                        drawLine(if (i % 2 == 0) Color(0xFF7D1119) else Color(0xFFD47B5A), Offset(x, cy - bh), Offset(x, cy + bh), 2f)
                    }
                    // Divider line
                    drawLine(Color(0xFF8B1D24).copy(alpha = 0.65f), Offset(splitX, 6f), Offset(splitX, h - 6f), 1.4f)
                    // Smooth silky peach ribbon
                    val smoothPath = Path().apply {
                        moveTo(splitX, cy)
                        for (i in 0..32) {
                            val t = i / 32f
                            lineTo(splitX + t * (w - splitX), cy - h * 0.24f * (0.5f + 0.5f * sin(t * PI * 3.0).toFloat()) * (1f - p.amount * 0.4f))
                        }
                        for (i in 32 downTo 0) {
                            val t = i / 32f
                            lineTo(splitX + t * (w - splitX), cy + h * 0.24f * (0.5f + 0.5f * sin(t * PI * 3.0).toFloat()) * (1f - p.amount * 0.4f))
                        }
                        close()
                    }
                    drawPath(smoothPath, Brush.horizontalGradient(listOf(Color(0xFFE79578), Color(0xFFF6C6A8), Color(0xFFD57B63))))
                }
            }

            // Middle Row: FREQ, SENSITIVITY, REDUCTION + MODE + Hear only S
            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(creamCard).border(1.dp, AccentAmberSoft, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("FREQ", p.freqHz, 3000f..11000f, { onChange(p.copy(freqHz = it)) }, "${String.format("%.1f", p.freqHz / 1000f)} kHz", size = 44.dp, ringColor = Color(0xFFA8202B), darkText = true)
                }
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(creamCard).border(1.dp, AccentAmberSoft, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("SENSITIVITY", p.amount, 0f..1f, { onChange(p.copy(amount = it)) }, "${(p.amount * 100).toInt()}%", size = 44.dp, ringColor = Color(0xFFA8202B), darkText = true)
                }
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(creamCard).border(1.dp, AccentAmberSoft, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("REDUCTION", p.thresholdDb, -42f..0f, { onChange(p.copy(thresholdDb = it)) }, String.format("%.1f dB", -(p.amount * 8.4f)), size = 44.dp, ringColor = Color(0xFF9C1620), darkText = true)
                }
                Column(modifier = Modifier.weight(1.45f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    LuxuryModePillGroup(
                        title = "MODE",
                        options = listOf("MALE", "FEMALE", "SPLIT"),
                        selectedIndex = modeIdx,
                        onSelect = { i ->
                            modeIdx = i
                            onChange(p.copy(freqHz = listOf(5200f, 6500f, 7600f)[i]))
                        },
                        activeBrush = Brush.horizontalGradient(listOf(Color(0xFF7B101C), Color(0xFF4A070F))),
                        activeTextColor = AccentGoldBright,
                        darkPanel = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (listenS) Brush.horizontalGradient(listOf(Color(0xFF8E1824), Color(0xFF5D0A13)))
                                else Brush.horizontalGradient(listOf(Color(0xFFF3DAC0), Color(0xFFDAB08B)))
                            )
                            .border(1.dp, AccentAmberSoft, RoundedCornerShape(8.dp))
                            .clickable { listenS = !listenS },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (listenS) "🔊 Listening: Only S" else "🔊 Hear only S",
                            fontFamily = PlayfairDisplayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (listenS) AccentGoldBright else Color(0xFF4A1216)
                        )
                    }
                }
            }

            // Bottom Row: ATTACK / RELEASE + WIDTH + S METER
            Row(modifier = Modifier.fillMaxWidth().height(54.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.weight(1.4f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(creamCard).border(1.dp, AccentAmberSoft, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val atkMs = (1f + (1f - p.smooth) * 8f)
                    LuxuryDialKnob("ATTACK", p.smooth, 0f..1f, { onChange(p.copy(smooth = it)) }, "${atkMs.toInt()} ms", size = 28.dp, ringColor = Color(0xFFA8202B), darkText = true)
                    LuxuryDialKnob("RELEASE", p.smooth, 0f..1f, { onChange(p.copy(smooth = it)) }, "${(30 + p.smooth * 120).toInt()} ms", size = 28.dp, ringColor = Color(0xFFA8202B), darkText = true)
                }
                LuxuryModePillGroup(
                    title = "WIDTH",
                    options = listOf("NARROW", "WIDE"),
                    selectedIndex = if (wideMode) 1 else 0,
                    onSelect = { wideMode = (it == 1) },
                    activeBrush = Brush.horizontalGradient(listOf(Color(0xFF7B101C), Color(0xFF4A070F))),
                    activeTextColor = AccentGoldBright,
                    darkPanel = false,
                    modifier = Modifier.weight(1.1f).fillMaxHeight()
                )
                Column(
                    modifier = Modifier.weight(1.2f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(creamCard).border(1.dp, AccentAmberSoft, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("S METER", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color(0xFF5A151A))
                    Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        val segs = 22
                        val gap = 2f
                        val sw = (size.width - gap * (segs - 1)) / segs
                        for (i in 0 until segs) {
                            val peak = exp(-((i - segs * 0.55f) / 4.2f).pow(2)) * (0.35f + p.amount * 0.65f + outLevel * 0.35f)
                            val bh = (size.height * peak).coerceAtLeast(3f)
                            val col = if (i in 9..14) Color(0xFFB31921) else if (i < 5) Color(0xFF288E56) else Color(0xFFD69F4E)
                            drawRoundRect(col, Offset(i * (sw + gap), size.height - bh), Size(sw, bh), CornerRadius(1.5f, 1.5f))
                        }
                    }
                    Text("S ACTIVITY", fontSize = 6.sp, color = Color(0xFF7D3438))
                }
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "GDS", darkText = false, allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}

// =========================================================================
// 7. GRAND PUNCHY — Fiery Crimson Boxing Ring + Glove Impact Wave
// =========================================================================
@Composable
fun GrandPunchyFaceplate(
    p: OneKnobPunchyParams,
    outLevel: Float,
    onChange: (OneKnobPunchyParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var presetIdx by remember { mutableIntStateOf(0) }
    var attack by remember { mutableFloatStateOf(0.45f) }
    var sustain by remember { mutableFloatStateOf(0.30f) }
    var modeIdx by remember { mutableIntStateOf(0) }
    val presets = listOf(
        EmeraldPresetItem("Kick Punch", "Tight • Powerful"),
        EmeraldPresetItem("Vocal Snap", "Clear • Forward"),
        EmeraldPresetItem("Bongo Hit", "Warm • Percussive"),
        EmeraldPresetItem("Trap Knock", "Hard • Deep"),
        EmeraldPresetItem("Gentle Snap", "Soft • Musical")
    )
    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "PUNCHY",
            brandSubtitle = "PUNCH • IMPACT • PRESENCE",
            presets = presets,
            selectedPresetIndex = presetIdx,
            onSelectPreset = { idx ->
                presetIdx = idx
                val vals = listOf(0.72f, 0.56f, 0.68f, 0.88f, 0.35f)
                onChange(p.copy(enabled = true, punch = vals[idx]))
            },
            modifier = Modifier.width(120.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandPunchyFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = false,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.radialGradient(listOf(Color(0xFF7D1111), Color(0xFF2B0404)), radius = 780f))
                
                .border(1.3.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("GRAND PUNCHY", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AccentGoldBright)
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) })
                }
                EmeraldHorizontalMeter(outLevel, "OUTPUT")
            }

            // Boxing Ring Arena Hero Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF3E0505), Color(0xFF1D0202), Color(0xFF5A0B0B))))
                    .border(1.dp, Color(0xFFD98E4A), RoundedCornerShape(9.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    val w = size.width
                    val h = size.height
                    val cy = h * 0.5f
                    // Boxing ring ropes on sides
                    for (r in 0..2) {
                        val ry = h * (0.2f + r * 0.28f)
                        drawLine(if (r == 1) Color(0xFFEEE8DC).copy(alpha = 0.55f) else Color(0xFFC22121).copy(alpha = 0.6f), Offset(0f, ry), Offset(w, ry), 2.5f)
                    }
                    // Impact spark burst center
                    val gx = w * 0.54f
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xFFFFE58F), Color(0xFFFF6D00).copy(alpha = 0.55f), Color.Transparent), center = Offset(gx, cy), radius = h * 0.58f),
                        radius = h * 0.58f,
                        center = Offset(gx, cy)
                    )
                    // BEFORE soft wave
                    val before = Path().apply {
                        moveTo(0f, cy)
                        for (i in 0..32) {
                            val t = i / 32f
                            lineTo(t * gx * 0.78f, cy - h * 0.16f * sin(t * PI * 3.0).toFloat())
                        }
                    }
                    drawPath(before, Color(0xFFFFDFAA), style = Stroke(3.2f, cap = StrokeCap.Round))
                    // Iconic red boxing glove silhouette
                    drawOval(Brush.radialGradient(listOf(Color(0xFFFF5252), Color(0xFF9E0B0F))), Offset(gx - 28.dp.toPx(), cy - 22.dp.toPx()), Size(52.dp.toPx(), 42.dp.toPx()))
                    drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFFC98A28), Color(0xFF6B0A0A))), Offset(gx + 14.dp.toPx(), cy - 16.dp.toPx()), Size(22.dp.toPx(), 32.dp.toPx()), CornerRadius(6f, 6f))
                    // AFTER massive burst spikes
                    val punchGain = (0.45f + p.punch * 0.55f)
                    for (i in 0 until 32) {
                        val t = i / 32f
                        val x = gx + 36.dp.toPx() + t * (w - gx - 38.dp.toPx())
                        val bh = h * 0.44f * punchGain * exp(-t * 1.4f) * (0.4f + 0.6f * abs(sin(i * 1.9f)))
                        drawLine(Color(0xFFFFC145), Offset(x, cy - bh), Offset(x, cy + bh), 2.3f)
                        drawLine(Color.White.copy(alpha = 0.8f), Offset(x, cy - bh * 0.5f), Offset(x, cy + bh * 0.5f), 1.1f)
                    }
                }
                Row(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 5.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Text("BEFORE", fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Bold, fontSize = 8.5.sp, color = Color(0xFFFFD8A8))
                    Text("AFTER", fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Bold, fontSize = 8.5.sp, color = AccentGoldBright)
                }
            }

            Row(modifier = Modifier.fillMaxWidth().height(80.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xFF470808)).border(1.dp, Color(0xFFE09F43), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("PUNCH", p.punch, 0f..1f, { onChange(p.copy(punch = it)) }, "${(p.punch * 100).toInt()}%", size = 42.dp, ringColor = Color(0xFFFFB703))
                }
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xFF470808)).border(1.dp, Color(0xFFE09F43), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("ATTACK", attack, 0f..1f, { attack = it; onChange(p.copy(punch = ((p.punch + it) * 0.5f).coerceIn(0f, 1f))) }, "${(attack * 100).toInt()}%", size = 42.dp, ringColor = Color(0xFFFF8C00))
                }
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xFF470808)).border(1.dp, Color(0xFFE09F43), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("SUSTAIN", sustain, 0f..1f, { sustain = it }, "${(sustain * 100).toInt()}%", size = 42.dp, ringColor = Color(0xFFFF6D00))
                }
                Column(
                    modifier = Modifier.width(66.dp).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xFF280404)).border(1.dp, Color(0xFFD98E4A), RoundedCornerShape(8.dp)).padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("PUNCH METER", fontSize = 6.sp, fontWeight = FontWeight.Bold, color = AccentGoldBright, maxLines = 1)
                    Canvas(modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 2.dp)) {
                        val segs = 12
                        val gap = 2f
                        val sh = (size.height - gap * (segs - 1)) / segs
                        val lit = ((outLevel * 0.7f + p.punch * 0.35f).coerceIn(0f, 1f) * segs).roundToInt()
                        for (col in 0..1) {
                            val x = if (col == 0) size.width * 0.14f else size.width * 0.54f
                            for (i in 0 until segs) {
                                val y = size.height - (i + 1) * sh - i * gap
                                val c = when {
                                    i >= 10 -> Color(0xFFFF3B30)
                                    i >= 7 -> Color(0xFFFFC145)
                                    else -> Color(0xFF2BF28A)
                                }
                                drawRoundRect(if (i < lit) c else c.copy(alpha = 0.18f), Offset(x, y), Size(size.width * 0.32f, sh), CornerRadius(1.5f, 1.5f))
                            }
                        }
                    }
                }
                LuxuryModePillGroup(
                    title = "MODE",
                    options = listOf("KICK", "VOCAL", "DRUMS"),
                    selectedIndex = modeIdx,
                    onSelect = { modeIdx = it },
                    activeBrush = GoldButtonBrush,
                    activeTextColor = Color(0xFF2B0707),
                    darkPanel = true,
                    modifier = Modifier.weight(1.5f).fillMaxHeight()
                )
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "GRAND PUNCHY", darkText = false, allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}

// =========================================================================
// 8. GRAND DISTORTION — Volcanic Obsidian & Molten Lava Magma
// =========================================================================
@Composable
fun GrandDistortionFaceplate(
    p: GuitarAmpParams,
    outLevel: Float,
    onChange: (GuitarAmpParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var presetIdx by remember { mutableIntStateOf(0) }
    var distType by remember { mutableIntStateOf(1) } // 0=TUBE, 1=FUZZ, 2=BITCRUSH
    var bassCut by remember { mutableStateOf(true) }
    val presets = listOf(
        EmeraldPresetItem("Rock Vocal", "Bold • Aggressive"),
        EmeraldPresetItem("Bongo Grit", "Raw • Warm"),
        EmeraldPresetItem("Gospel Drive", "Rich • Soulful"),
        EmeraldPresetItem("Trap Fuzz", "Dirty • Heavy"),
        EmeraldPresetItem("Edge Bite", "Crisp • Focused")
    )
    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "DISTORTION",
            brandSubtitle = "POWER • GRIT • HEAT",
            presets = presets,
            selectedPresetIndex = presetIdx,
            onSelectPreset = { idx ->
                presetIdx = idx
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, gain = 0.68f, treble = 0.55f, mix = 0.42f)
                        1 -> p.copy(enabled = true, gain = 0.48f, treble = 0.46f, mix = 0.35f)
                        2 -> p.copy(enabled = true, gain = 0.54f, treble = 0.62f, mix = 0.40f)
                        3 -> p.copy(enabled = true, gain = 0.88f, treble = 0.65f, mix = 0.62f)
                        else -> p.copy(enabled = true, gain = 0.40f, treble = 0.70f, mix = 0.30f)
                    }
                )
            },
            modifier = Modifier.width(120.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandDistortionFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = false,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.radialGradient(listOf(Color(0xFF3E1205), Color(0xFF140704)), radius = 780f))
                
                .border(1.3.dp, Brush.linearGradient(listOf(Color(0xFFFF8822), Color(0xFF9E2B07), Color(0xFFFFC145))), RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("GRAND DISTORTION", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFFFFD07A))
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, activeBrush = Brush.horizontalGradient(listOf(Color(0xFFFF6D00), Color(0xFFB32704))))
                }
                EmeraldHorizontalMeter(outLevel, "OUTPUT")
            }

            // Volcanic Lava CLEAN -> DISTORTED Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF230903), Color(0xFF471204), Color(0xFF1B0A06))))
                    .border(1.dp, Color(0xFFFF6A1A), RoundedCornerShape(9.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp)) {
                    val w = size.width
                    val h = size.height
                    val cy = h * 0.48f
                    val splitX = w * 0.34f
                    // Molten rock glow cracks on right
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xFFFF5500).copy(alpha = 0.28f), Color.Transparent), center = Offset(w * 0.72f, h * 0.45f), radius = w * 0.36f),
                        radius = w * 0.36f,
                        center = Offset(w * 0.72f, h * 0.45f)
                    )
                    // Clean sine wave
                    val clean = Path().apply {
                        moveTo(0f, cy)
                        for (i in 0..32) {
                            val t = i / 32f
                            lineTo(t * splitX * 0.9f, cy - h * 0.32f * sin(t * PI * 2.0).toFloat())
                        }
                    }
                    drawPath(clean, Color(0xFFFFB24A), style = Stroke(4f, cap = StrokeCap.Round))
                    drawLine(Color(0xFFFF6A1A).copy(alpha = 0.65f), Offset(splitX, 4f), Offset(splitX, h - 4f), 1.4f)
                    // Jagged lava clipped wave
                    val dist = Path()
                    val drive = 1.6f + p.gain * 5.0f
                    for (i in 0..64) {
                        val t = i / 64f
                        val x = splitX + 10f + t * (w * 0.48f)
                        val s = sin(t * PI * 8.0).toFloat() * drive
                        val clipped = tanh(s)
                        val y = cy - h * 0.32f * clipped
                        if (i == 0) dist.moveTo(x, y) else dist.lineTo(x, y)
                    }
                    drawPath(dist, Color(0xFFFF3D00), style = Stroke(5.5f, cap = StrokeCap.Round))
                    drawPath(dist, Color(0xFFFFD066), style = Stroke(2f, cap = StrokeCap.Round))
                }
                Row(modifier = Modifier.align(Alignment.BottomStart).padding(start = 42.dp, bottom = 5.dp), horizontalArrangement = Arrangement.spacedBy(80.dp)) {
                    Text("CLEAN", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFD088))
                    Text("DISTORTED", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFF7A2E))
                }
            }

            Row(modifier = Modifier.fillMaxWidth().height(76.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xFF2B0E06)).border(1.dp, Color(0xFFFF6D1F), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("DRIVE", p.gain, 0f..1f, { onChange(p.copy(gain = it)) }, "${(p.gain * 100).toInt()}%", size = 40.dp, ringColor = Color(0xFFFF7B29))
                }
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xFF2B0E06)).border(1.dp, Color(0xFFFF6D1F), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("TONE", p.treble, 0f..1f, { onChange(p.copy(treble = it)) }, "${(p.treble * 100).toInt()}%", size = 40.dp, ringColor = Color(0xFFFF9833))
                }
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xFF2B0E06)).border(1.dp, Color(0xFFFF6D1F), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("MIX", p.mix, 0f..1f, { onChange(p.copy(mix = it)) }, "${(p.mix * 100).toInt()}%", size = 40.dp, ringColor = Color(0xFFFFB74D))
                }
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xFF2B0E06)).border(1.dp, Color(0xFFFF6D1F), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("LEVEL", p.cabinet, 0f..1f, { onChange(p.copy(cabinet = it)) }, "${String.format("%.1f", (p.cabinet - 1f) * 12f)} dB", size = 40.dp, ringColor = Color(0xFFFFA726))
                }
                LuxuryModePillGroup(
                    title = "TYPE",
                    options = listOf("TUBE", "FUZZ", "BITCRUSH"),
                    selectedIndex = distType,
                    onSelect = { i -> distType = i; onChange(p.copy(gain = listOf(0.50f, 0.72f, 0.90f)[i])) },
                    activeBrush = Brush.horizontalGradient(listOf(Color(0xFFFF7A1A), Color(0xFF9C1D04))),
                    activeTextColor = Color.White,
                    darkPanel = true,
                    modifier = Modifier.weight(1.7f).fillMaxHeight()
                )
            }

            // Bottom HEAT LEVEL + GRIT + BASS CUT
            Row(modifier = Modifier.fillMaxWidth().height(34.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(7.dp)).background(Color(0xFF220A04)).border(0.9.dp, Color(0xFFFF6A1A), RoundedCornerShape(7.dp)).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("HEAT", fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFC175))
                    Box(Modifier.weight(1f).height(9.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF3E180B))) {
                        Box(Modifier.fillMaxWidth(p.gain.coerceIn(0.08f, 1f)).fillMaxHeight().background(Brush.horizontalGradient(listOf(Color(0xFF6B1405), Color(0xFFFF5500), Color(0xFFFFD05A)))))
                    }
                }
                Row(
                    modifier = Modifier.weight(1.3f).fillMaxHeight().clip(RoundedCornerShape(7.dp)).background(Color(0xFF220A04)).border(0.9.dp, Color(0xFFFF6A1A), RoundedCornerShape(7.dp)).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("GRIT", fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFC175))
                    GoldHorizontalSlider(p.mid, 0f..1f, { onChange(p.copy(mid = it)) }, modifier = Modifier.weight(1f), activeColor = Color(0xFFFF5500), height = 18.dp)
                    Text("BASS CUT", fontSize = 6.5.sp, color = TextSecondary)
                    LuxuryTogglePill(if (bassCut) "ON" else "OFF", bassCut, { bassCut = !bassCut; onChange(p.copy(bass = if (bassCut) 0.35f else 0.72f)) }, activeBrush = Brush.horizontalGradient(listOf(Color(0xFFFF6A1A), Color(0xFF8C2105))))
                }
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "DISTORTION", darkText = false, allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}

// =========================================================================
// 9. GRAND SATURATION — Royal Navy & Amber Gold + 6 Mode Cards + Tape Reel
// =========================================================================
@Composable
fun GrandSaturationLuxuryFaceplate(
    p: GrandSaturatorParams,
    outLevel: Float,
    onChange: (GrandSaturatorParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var presetIdx by remember { mutableIntStateOf(0) }
    var satMode by remember { mutableIntStateOf(0) }
    val modes = listOf(
        "TAPE" to "Warm Smooth",
        "TUBE" to "Warm Round",
        "TRANSISTOR" to "Punchy",
        "TRANSFORMER" to "Thick Heavy",
        "VINYL" to "Crackle Warm",
        "DIGITAL" to "Clean Bright"
    )
    val presets = listOf(
        EmeraldPresetItem("Warm Tape", "Smooth • Classic"),
        EmeraldPresetItem("Tube Vocal", "Round • Musical"),
        EmeraldPresetItem("Vinyl Soul", "Crackle • Warm"),
        EmeraldPresetItem("Bongo Analog", "Natural • Vintage"),
        EmeraldPresetItem("Studio Glue", "Subtle • Rich")
    )
    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "SATURATION",
            brandSubtitle = "WARMTH • BODY • POLISH",
            presets = presets,
            selectedPresetIndex = presetIdx,
            onSelectPreset = { idx ->
                presetIdx = idx
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, drive = 0.45f, tapeGlue = 0.60f, mix = 0.55f)
                        1 -> p.copy(enabled = true, drive = 0.58f, bias = 0.25f, mix = 0.62f)
                        2 -> p.copy(enabled = true, drive = 0.66f, tone = 0.42f, mix = 0.70f)
                        3 -> p.copy(enabled = true, drive = 0.42f, tapeGlue = 0.52f, mix = 0.48f)
                        else -> p.copy(enabled = true, drive = 0.30f, tapeGlue = 0.45f, mix = 0.38f)
                    }
                )
            },
            modifier = Modifier.width(120.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandSaturationLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = false,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.radialGradient(listOf(Color(0xFF0D2140), Color(0xFF040D1C)), radius = 780f))
                
                .border(1.3.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("GRAND SATURATION", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AccentGoldBright)
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) })
                }
                EmeraldHorizontalMeter(outLevel, "OUTPUT")
            }

            // 6 Mode Cards (TAPE, TUBE, TRANSISTOR, TRANSFORMER, VINYL, DIGITAL)
            Row(modifier = Modifier.fillMaxWidth().height(68.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                val icons = listOf("◉", "⏣", "⫶", "▥", "◎", "≡")
                modes.forEachIndexed { i, (title, sub) ->
                    val active = i == satMode
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (active) Brush.verticalGradient(listOf(Color(0xFFF6D48B), Color(0xFFBA8430)))
                                else Brush.verticalGradient(listOf(Color(0xFF0E2342), Color(0xFF071326)))
                            )
                            .border(if (active) 1.5.dp else 0.9.dp, if (active) Color(0xFFFFF2C8) else AccentAmberSoft.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .clickable {
                                satMode = i
                                val drv = listOf(0.45f, 0.55f, 0.68f, 0.60f, 0.52f, 0.35f)[i]
                                onChange(p.copy(enabled = true, drive = drv))
                            }
                            .padding(horizontal = 3.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Text(icons[i], fontSize = 18.sp, color = if (active) Color(0xFF281A04) else AccentGoldBright, fontWeight = FontWeight.Bold)
                        Text(title, fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Bold, fontSize = 7.sp, color = if (active) Color(0xFF1F1402) else AccentGoldBright, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(sub, fontSize = 5.8.sp, color = if (active) Color(0xFF422C08) else TextSecondary.copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // 4 Gold-ringed Dials
            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 3.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF0A1B36)).border(1.dp, AccentAmberSoft.copy(alpha = 0.65f), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("DRIVE", p.drive, 0f..1f, { onChange(p.copy(drive = it)) }, "${(p.drive * 100).toInt()}%", size = 46.dp, ringColor = AccentGoldBright)
                }
                Box(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 3.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF0A1B36)).border(1.dp, AccentAmberSoft.copy(alpha = 0.65f), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("WARMTH", p.tapeGlue, 0f..1f, { onChange(p.copy(tapeGlue = it)) }, "${(p.tapeGlue * 100).toInt()}%", size = 46.dp, ringColor = AccentAmber)
                }
                Box(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 3.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF0A1B36)).border(1.dp, AccentAmberSoft.copy(alpha = 0.65f), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("MIX", p.mix, 0f..1f, { onChange(p.copy(mix = it)) }, "${(p.mix * 100).toInt()}%", size = 46.dp, ringColor = AccentGoldBright)
                }
                Box(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 3.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF0A1B36)).border(1.dp, AccentAmberSoft.copy(alpha = 0.65f), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("TONE", p.tone, 0f..1f, { onChange(p.copy(tone = it)) }, "${String.format("%.1f", (p.tone - 1f) * 6f)} dB", size = 46.dp, ringColor = AccentAmber)
                }
            }

            // Bottom Tape Reels + CLEAN -> SATURATED Wave
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF040D1B))
                    .border(1.dp, AccentAmberSoft.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 4.dp)) {
                    val h = size.height
                    val w = size.width
                    val cy = h * 0.5f
                    // Dual brass tape reels on left
                    val r1 = h * 0.40f
                    val r2 = h * 0.34f
                    drawCircle(Brush.radialGradient(listOf(Color(0xFFF3D28A), Color(0xFF704B14))), r1, Offset(r1 + 8f, cy))
                    drawCircle(Color(0xFF0B172B), r1 * 0.32f, Offset(r1 + 8f, cy))
                    drawCircle(Brush.radialGradient(listOf(Color(0xFFF3D28A), Color(0xFF704B14))), r2, Offset(r1 * 2f + 46f, cy))
                    drawCircle(Color(0xFF0B172B), r2 * 0.32f, Offset(r1 * 2f + 46f, cy))
                    drawLine(Color(0xFF8C5B19), Offset(r1 + 8f, cy - r1 * 0.8f), Offset(r1 * 2f + 46f, cy - r2 * 0.7f), 2.2f)
                    // Clean sine -> Saturated warm glowing wave
                    val startX = r1 * 2f + 95f
                    val clean = Path()
                    val sat = Path()
                    val midX = startX + (w - startX) * 0.44f
                    for (i in 0..32) {
                        val t = i / 32f
                        val x = startX + t * (midX - startX)
                        val y = cy - h * 0.24f * sin(t * PI * 4.0).toFloat()
                        if (i == 0) clean.moveTo(x, y) else clean.lineTo(x, y)
                    }
                    for (i in 0..42) {
                        val t = i / 42f
                        val x = midX + t * (w - midX)
                        val y = cy - h * 0.30f * tanh(sin(t * PI * 5.0).toFloat() * (1f + p.drive * 2.5f))
                        if (i == 0) sat.moveTo(x, y) else sat.lineTo(x, y)
                    }
                    drawPath(clean, Color(0xFFE7C272).copy(alpha = 0.7f), style = Stroke(1.8f))
                    drawPath(sat, Color(0xFFFFB703).copy(alpha = 0.4f), style = Stroke(6f, cap = StrokeCap.Round))
                    drawPath(sat, AccentGoldBright, style = Stroke(2.2f, cap = StrokeCap.Round))
                }
                Row(modifier = Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 3.dp), horizontalArrangement = Arrangement.spacedBy(38.dp)) {
                    Text("CLEAN", fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                    Text("SATURATED", fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = AccentGoldBright)
                }
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "SATURATION", darkText = false, allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}
