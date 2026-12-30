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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlin.math.*

// 1. GRAND SHIMMER — Iridescent crystal prism & diamond sparkle stage
@Composable
fun GrandShimmerLuxuryFaceplate(
    p: GrandReverbParams,
    outLevel: Float,
    onChange: (GrandReverbParams) -> Unit
) {
    var selPreset by remember { mutableIntStateOf(0) }
    var octaveUp by remember { mutableStateOf(true) }
    var autoGain by remember { mutableStateOf(true) }
    var modeIdx by remember { mutableIntStateOf(0) }
    val presets = remember {
        listOf(
            EmeraldPresetItem("Angel Shine", "Bright • Airy • Heavenly"),
            EmeraldPresetItem("Bongo Glow", "Warm • Sparkling • Lifted"),
            EmeraldPresetItem("Gospel Halo", "Wide • Radiant • Divine"),
            EmeraldPresetItem("Trap Sparkle", "Crisp • Glitter • High")
        )
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Transparent)
            .border(1.2.dp, GoldBorderBrush, RoundedCornerShape(8.dp))
    ) {
        EmeraldPluginSidebar(
            brandTitle = "GRAND SHIMMER",
            brandSubtitle = "LIFT • SPARKLE • GLOW",
            presets = presets,
            selectedPresetIndex = selPreset,
            onSelectPreset = { i ->
                selPreset = i
                onChange(
                    when (i) {
                        0 -> p.copy(enabled = true, shimmer = 0.60f, decay = 0.72f, mix = 0.35f, width = 1.45f)
                        1 -> p.copy(enabled = true, shimmer = 0.48f, decay = 0.56f, mix = 0.30f, damping = 0.44f)
                        2 -> p.copy(enabled = true, shimmer = 0.78f, decay = 0.88f, mix = 0.46f, width = 1.65f)
                        else -> p.copy(enabled = true, shimmer = 0.68f, decay = 0.42f, mix = 0.28f, highCutHz = 14000f)
                    }
                )
            },
            modifier = Modifier.width(128.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandShimmerLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFF1EBF8), Color(0xFFE5EFF8), Color(0xFFDDE7F2))
                    )
                )
                
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "GRAND SHIMMER",
                        fontFamily = PlayfairDisplayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF283044),
                        maxLines = 1
                    )
                    Text("GDS", fontFamily = SpaceGroteskFont, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7B67A8))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LuxuryTogglePill(
                        text = if (p.enabled) "ON" else "BYPASS",
                        active = p.enabled,
                        darkPanel = false,
                        onClick = { onChange(p.copy(enabled = !p.enabled)) }
                    )
                    EmeraldHorizontalMeter(level = outLevel, label = "OUTPUT", darkText = true)
                }
            }

            // Crystal prism & rainbow shimmer stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, Color(0xFFD2C4B0), RoundedCornerShape(8.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color(0xFFDDD5E8), Color(0xFFF9F6FF), Color(0xFFCDE6F7), Color(0xFFEBE4F7))
                        )
                    )
                    // Prism chandelier sparkles along top
                    val sparklePts = listOf(0.08f, 0.16f, 0.25f, 0.36f, 0.50f, 0.62f, 0.74f, 0.84f, 0.92f)
                    sparklePts.forEachIndexed { idx, fx ->
                        val sx = w * fx
                        val sy = h * (0.08f + (idx % 3) * 0.05f)
                        drawCircle(
                            brush = Brush.radialGradient(listOf(Color.White, Color(0x88E5B8FF), Color.Transparent), Offset(sx, sy), 22f),
                            radius = 22f,
                            center = Offset(sx, sy)
                        )
                    }
                    // Diagonal rainbow light rays
                    val cy = h * 0.52f
                    val prismColors = listOf(Color(0x88FF9CE3), Color(0x88FFE68A), Color(0x888CFFDA), Color(0x888CB8FF), Color(0x88C89CFF))
                    prismColors.forEachIndexed { i, c ->
                        val path = Path().apply {
                            moveTo(w * 0.12f, cy)
                            cubicTo(
                                w * 0.38f, cy + sin(i + p.shimmer * 3f) * h * (0.12f + p.shimmer * 0.22f),
                                w * 0.64f, cy - cos(i + p.decay * 2f) * h * (0.16f + p.mix * 0.24f),
                                w * 0.96f, cy + (i - 2) * h * 0.07f
                            )
                        }
                        drawPath(path, c, style = Stroke(width = 6f + p.shimmer * 5f, cap = StrokeCap.Round))
                    }
                    // Core white laser wave
                    val wave = Path().apply {
                        for (x in 0..80) {
                            val fx = x / 80f
                            val amp = (0.06f + fx * p.shimmer * 0.18f) * h
                            val yy = cy + sin(fx * 20f) * amp
                            if (x == 0) moveTo(w * 0.12f, yy) else lineTo(w * (0.12f + fx * 0.80f), yy)
                        }
                    }
                    drawPath(wave, Color.White.copy(alpha = 0.92f), style = Stroke(width = 2.6f, cap = StrokeCap.Round))
                    // Central prism burst
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color.White, Color(0x66A7E6FF), Color.Transparent), Offset(w * 0.49f, cy), h * 0.28f),
                        radius = h * 0.28f,
                        center = Offset(w * 0.49f, cy)
                    )
                    // Crystal clusters on bottom corners
                    drawPath(Path().apply { moveTo(0f, h); lineTo(w * 0.08f, h * 0.68f); lineTo(w * 0.14f, h); close() }, Color(0x668DA8D6))
                    drawPath(Path().apply { moveTo(w, h); lineTo(w * 0.90f, h * 0.62f); lineTo(w * 0.82f, h); close() }, Color(0x66A0B8E8))
                }
                Text("♪", fontSize = 28.sp, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterStart).padding(start = 26.dp))
                Text("BEFORE", fontFamily = SpaceGroteskFont, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6B5C4A), modifier = Modifier.align(Alignment.BottomStart).padding(start = 74.dp, bottom = 6.dp))
                Text("AFTER", fontFamily = SpaceGroteskFont, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6B5C4A), modifier = Modifier.align(Alignment.BottomEnd).padding(end = 68.dp, bottom = 6.dp))
            }

            // Bottom pearlescent control strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xE6F8FBFF), Color(0xE6E6ECF7))))
                    .border(1.dp, Color(0xFFD0C4B4), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LuxuryDialKnob("SHIMMER", p.shimmer, 0f..1f, { onChange(p.copy(shimmer = it)) }, "${(p.shimmer * 100).toInt()}%", size = 40.dp, ringColor = Color(0xFF5FA8D3), darkText = true)
                LuxuryDialKnob("DECAY", p.decay, 0.1f..1f, { onChange(p.copy(decay = it)) }, String.format("%.1fs", p.decay * 7f), size = 40.dp, ringColor = Color(0xFF7B8FD9), darkText = true)
                LuxuryDialKnob("MIX", p.mix, 0f..1f, { onChange(p.copy(mix = it)) }, "${(p.mix * 100).toInt()}%", size = 40.dp, ringColor = Color(0xFF4FB3BF), darkText = true)

                // OCTAVE UP +12 card
                Column(
                    modifier = Modifier
                        .width(66.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(7.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF285F9C), Color(0xFF1A3A68))))
                        .border(1.dp, Color(0xFF9DD9FF), RoundedCornerShape(7.dp))
                        .clickable {
                            octaveUp = !octaveUp
                            onChange(p.copy(shimmer = if (octaveUp) p.shimmer.coerceAtLeast(0.45f) else p.shimmer * 0.5f))
                        }
                        .padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("OCTAVE UP", fontFamily = SpaceGroteskFont, fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD5EEFF), maxLines = 1)
                    Text(if (octaveUp) "+12" else "0", fontFamily = JetBrainsMonoFont, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }

                LuxuryVerticalMeterSlider(
                    label = "WOBBLE",
                    value = p.modulation,
                    valueRange = 0f..1f,
                    onValueChange = { onChange(p.copy(modulation = it)) },
                    accentColor = Color(0xFF5FA8D3),
                    darkText = true,
                    meterLevel = p.modulation
                )

                Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("AUTO GAIN", fontFamily = SpaceGroteskFont, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = IvoryTextDark)
                        LuxuryMiniToggleSwitch(checked = autoGain, onCheckedChange = { autoGain = it }, activeColor = Color(0xFF39C6E8))
                        Text(if (autoGain) "ON" else "OFF", fontFamily = JetBrainsMonoFont, fontSize = 7.sp, color = Color(0xFF237D96))
                    }
                    LuxuryModePillGroup(
                        title = "MODE",
                        options = listOf("VOCAL", "INSTRUMENT", "MASTER"),
                        selectedIndex = modeIdx,
                        onSelect = { idx ->
                            modeIdx = idx
                            onChange(
                                when (idx) {
                                    0 -> p.copy(lowCutHz = 180f, width = 1.35f)
                                    1 -> p.copy(lowCutHz = 120f, width = 1.55f)
                                    else -> p.copy(lowCutHz = 220f, width = 1.25f)
                                }
                            )
                        },
                        activeBrush = Brush.horizontalGradient(listOf(Color(0xFF6AE2FF), Color(0xFF288CC4))),
                        darkPanel = false
                    )
                    EmeraldHorizontalMeter(level = outLevel, label = "DYNAMICS", darkText = true, modifier = Modifier.fillMaxWidth())
                }
            }

            LuxuryBatch2FooterBar(
                outLevel = outLevel,
                brandTag = "Grand Shimmer",
                darkText = true,
                allActive = p.enabled,
                onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) }
            )
        }
        }
    }
}

// 2. GRAND TREMOLO — Deep emerald-black cosmos w/ neon-lime modulated sine wave
@Composable
fun GrandTremoloLuxuryFaceplate(
    p: TremoloParams,
    outLevel: Float,
    onChange: (TremoloParams) -> Unit
) {
    var selPreset by remember { mutableIntStateOf(0) }
    var isSquare by remember { mutableStateOf(false) }
    var syncIdx by remember { mutableIntStateOf(1) }
    val syncLabels = listOf("1/4", "1/8", "1/16", "1/32")
    var modeIdx by remember { mutableIntStateOf(0) }
    val lime = Color(0xFF8CFF24)
    val presets = remember {
        listOf(
            EmeraldPresetItem("Pulse Vocal", "Rhythmic • Smooth • Modern"),
            EmeraldPresetItem("Bongo Shake", "Warm • Bouncy • Percussive"),
            EmeraldPresetItem("Gospel Tremble", "Soulful • Wide • Driving"),
            EmeraldPresetItem("Trap Gate", "Hard • Choppy • Neon")
        )
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Transparent)
            .border(1.2.dp, GoldBorderBrush, RoundedCornerShape(8.dp))
    ) {
        EmeraldPluginSidebar(
            brandTitle = "GRAND TREMOLO",
            brandSubtitle = "PULSE • GATED • ALIVE",
            presets = presets,
            selectedPresetIndex = selPreset,
            onSelectPreset = { i ->
                selPreset = i
                onChange(
                    when (i) {
                        0 -> p.copy(enabled = true, rateHz = 4.5f, depth = 0.80f, stereoPhase = 0.60f)
                        1 -> p.copy(enabled = true, rateHz = 3.2f, depth = 0.65f, stereoPhase = 0.40f)
                        2 -> p.copy(enabled = true, rateHz = 5.6f, depth = 0.72f, stereoPhase = 0.85f)
                        else -> p.copy(enabled = true, rateHz = 8.4f, depth = 0.95f, stereoPhase = 0.20f)
                    }
                )
            },
            modifier = Modifier.width(128.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandTremoloLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.verticalGradient(listOf(Color(0xFF042219), Color(0xFF02150E), Color(0xFF010D08))))
                
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("GRAND TREMOLO", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AccentGoldBright, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) })
                    EmeraldHorizontalMeter(level = outLevel, label = "OUTPUT")
                }
            }

            // Neon lime modulated wave stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, lime.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val cy = h * 0.50f
                    drawRect(Brush.radialGradient(listOf(Color(0xFF0B3E26), Color(0xFF02120B)), Offset(w * 0.55f, cy), w * 0.6f))
                    // Subtle grid
                    for (g in 1..7) {
                        val gx = w * g / 8f
                        drawLine(Color(0x168CFF24), Offset(gx, 0f), Offset(gx, h), 1f)
                    }
                    // Envelope glow wave
                    val env = Path()
                    val sig = Path()
                    val carrier = 8f + p.rateHz * 2.2f
                    for (i in 0..140) {
                        val fx = i / 140f
                        val x = fx * w
                        val lfoRaw = sin(fx * PI * 2 * (1.2f + p.rateHz * 0.25f)).toFloat()
                        val mod = if (isSquare) (if (lfoRaw >= 0f) 1f else 0.18f) else (0.5f + 0.5f * lfoRaw)
                        val envAmp = (0.14f + (1f - p.depth) * 0.24f + mod * p.depth * 0.34f) * h
                        if (i == 0) {
                            env.moveTo(x, cy - envAmp)
                            sig.moveTo(x, cy)
                        } else {
                            env.lineTo(x, cy - envAmp)
                            sig.lineTo(x, cy + sin(fx * PI * 2 * carrier).toFloat() * envAmp * 0.85f)
                        }
                    }
                    drawPath(env, lime.copy(alpha = 0.38f), style = Stroke(3.5f, cap = StrokeCap.Round))
                    drawPath(sig, lime.copy(alpha = 0.28f), style = Stroke(7f, cap = StrokeCap.Round))
                    drawPath(sig, lime, style = Stroke(2.2f, cap = StrokeCap.Round))
                    drawLine(Color.White.copy(alpha = 0.4f), Offset(0f, cy), Offset(w, cy), 1.2f)
                }
                Text("BEFORE", fontFamily = SpaceGroteskFont, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = AccentGoldBright.copy(alpha = 0.8f), modifier = Modifier.align(Alignment.BottomStart).padding(start = 80.dp, bottom = 6.dp))
                Text("AFTER", fontFamily = SpaceGroteskFont, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = lime, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 74.dp, bottom = 6.dp))
            }

            // Bottom dark-emerald glowing-lime dials
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xCC031A12))
                    .border(1.dp, lime.copy(alpha = 0.42f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LuxuryDialKnob("RATE", p.rateHz, 0.2f..12f, { onChange(p.copy(rateHz = it)) }, String.format("%.1fHz", p.rateHz), size = 40.dp, ringColor = lime)
                LuxuryDialKnob("DEPTH", p.depth, 0f..1f, { onChange(p.copy(depth = it)) }, "${(p.depth * 100).toInt()}%", size = 40.dp, ringColor = lime)
                LuxuryDialKnob("SHAPE", p.stereoPhase, 0f..1f, { onChange(p.copy(stereoPhase = it)) }, "${(p.stereoPhase * 100).toInt()}%", size = 40.dp, ringColor = lime)

                // WAVE: SINE / SQUARE card
                Column(
                    modifier = Modifier
                        .width(74.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFF062519))
                        .border(1.dp, lime.copy(alpha = 0.5f), RoundedCornerShape(7.dp))
                        .padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text("WAVE", fontFamily = SpaceGroteskFont, fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = AccentGoldBright)
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier.weight(1f).height(18.dp).clip(RoundedCornerShape(4.dp))
                                .background(if (!isSquare) lime else Color(0xFF0D3525))
                                .clickable { isSquare = false },
                            contentAlignment = Alignment.Center
                        ) { Text("SINE", fontSize = 6.sp, fontWeight = FontWeight.Bold, color = if (!isSquare) Color(0xFF041A0F) else TextSecondary) }
                        Box(
                            modifier = Modifier.weight(1f).height(18.dp).clip(RoundedCornerShape(4.dp))
                                .background(if (isSquare) lime else Color(0xFF0D3525))
                                .clickable { isSquare = true },
                            contentAlignment = Alignment.Center
                        ) { Text("SQ", fontSize = 6.sp, fontWeight = FontWeight.Bold, color = if (isSquare) Color(0xFF041A0F) else TextSecondary) }
                    }
                    Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        val cy = size.height / 2f
                        val path = Path()
                        for (i in 0..40) {
                            val fx = i / 40f
                            val v = sin(fx * PI * 4).toFloat()
                            val y = cy - (if (isSquare) (if (v >= 0) 0.7f else -0.7f) else v * 0.72f) * cy
                            if (i == 0) path.moveTo(0f, y) else path.lineTo(fx * size.width, y)
                        }
                        drawPath(path, lime, style = Stroke(2f))
                    }
                }

                LuxuryVerticalMeterSlider(
                    label = "SYNC",
                    value = p.depth,
                    valueRange = 0f..1f,
                    onValueChange = { onChange(p.copy(depth = it)) },
                    accentColor = lime,
                    darkText = false,
                    meterLevel = outLevel
                )

                Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("SYNC", fontFamily = SpaceGroteskFont, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = AccentGoldBright)
                        syncLabels.forEachIndexed { i, lbl ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (syncIdx == i) lime else Color(0xFF093122))
                                    .border(0.8.dp, lime.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                    .clickable {
                                        syncIdx = i
                                        val hz = when (i) { 0 -> 2.0f; 1 -> 4.0f; 2 -> 8.0f; else -> 11.5f }
                                        onChange(p.copy(rateHz = hz))
                                    }
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Text(lbl, fontFamily = JetBrainsMonoFont, fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = if (syncIdx == i) Color(0xFF051A0F) else lime)
                            }
                        }
                    }
                    LuxuryModePillGroup(
                        title = "MODE",
                        options = listOf("VOCAL", "INSTRUMENT", "MASTER"),
                        selectedIndex = modeIdx,
                        onSelect = { modeIdx = it },
                        activeBrush = Brush.horizontalGradient(listOf(lime, Color(0xFF28B53B))),
                        darkPanel = true
                    )
                    EmeraldHorizontalMeter(level = outLevel, label = "DYNAMICS", modifier = Modifier.fillMaxWidth())
                }
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "Grand Tremolo", allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}

// 3. GRAND PING PONG DELAY — Split golden yellow (L) / sky blue (R) bouncing orb arc
@Composable
fun GrandPingPongDelayLuxuryFaceplate(
    p: StealthDelayParams,
    outLevel: Float,
    onChange: (StealthDelayParams) -> Unit
) {
    var selPreset by remember { mutableIntStateOf(0) }
    var syncOn by remember { mutableStateOf(true) }
    var modeIdx by remember { mutableIntStateOf(0) }
    val goldL = Color(0xFFFFCF3A)
    val blueR = Color(0xFF38C5FF)
    val presets = remember {
        listOf(
            EmeraldPresetItem("Wide Bounce", "Stereo • Clean • Classic"),
            EmeraldPresetItem("Bongo Echo", "Groovy • Warm • Dotted"),
            EmeraldPresetItem("Gospel Hall", "Long • Ethereal • Deep"),
            EmeraldPresetItem("Trap Ping", "Tight • Fast • Sharp")
        )
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Transparent)
            .border(1.2.dp, GoldBorderBrush, RoundedCornerShape(8.dp))
    ) {
        EmeraldPluginSidebar(
            brandTitle = "PING PONG",
            brandSubtitle = "LEFT • RIGHT • WIDE",
            presets = presets,
            selectedPresetIndex = selPreset,
            onSelectPreset = { i ->
                selPreset = i
                onChange(
                    when (i) {
                        0 -> p.copy(enabled = true, mode = 2, timeMs = 375f, feedback = 0.40f, mix = 0.32f, width = 1.0f)
                        1 -> p.copy(enabled = true, mode = 2, timeMs = 285f, feedback = 0.48f, mix = 0.35f, width = 0.85f)
                        2 -> p.copy(enabled = true, mode = 2, timeMs = 520f, feedback = 0.62f, mix = 0.44f, width = 1.0f)
                        else -> p.copy(enabled = true, mode = 2, timeMs = 190f, feedback = 0.36f, mix = 0.28f, width = 0.92f)
                    }
                )
            },
            modifier = Modifier.width(128.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandPingPongDelayLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.horizontalGradient(listOf(Color(0xFF3E300C), Color(0xFF142731), Color(0xFF0A2E4D))))
                
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("GRAND PING PONG DELAY", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AccentGoldBright, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) })
                    EmeraldHorizontalMeter(level = outLevel, label = "OUTPUT")
                }
            }

            // Split gold L / blue R bouncing orb visualization
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, Brush.horizontalGradient(listOf(goldL, Color.White.copy(alpha = 0.5f), blueR)), RoundedCornerShape(8.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawRect(Brush.horizontalGradient(listOf(Color(0xFF6B5312), Color(0xFF13262E), Color(0xFF0B4675))))
                    // Center divider glow
                    drawLine(Color.White.copy(alpha = 0.35f), Offset(w / 2f, 0f), Offset(w / 2f, h), 1.5f)
                    // Bouncing arc trail L -> R -> L -> R
                    val bounces = listOf(
                        Offset(w * 0.14f, h * 0.68f) to goldL,
                        Offset(w * 0.32f, h * 0.30f) to goldL,
                        Offset(w * 0.50f, h * 0.58f) to Color.White,
                        Offset(w * 0.68f, h * 0.28f) to blueR,
                        Offset(w * 0.86f, h * 0.66f) to blueR
                    )
                    val arcPath = Path().apply {
                        moveTo(bounces[0].first.x, bounces[0].first.y)
                        for (i in 1 until bounces.size) {
                            val prev = bounces[i - 1].first
                            val cur = bounces[i].first
                            quadraticTo((prev.x + cur.x) / 2f, minOf(prev.y, cur.y) - h * 0.16f, cur.x, cur.y)
                        }
                    }
                    drawPath(arcPath, Brush.horizontalGradient(listOf(goldL, Color.White, blueR)), style = Stroke(3.2f, cap = StrokeCap.Round))
                    bounces.forEachIndexed { idx, (pt, col) ->
                        val r = (18f - idx * 2f) * (0.75f + p.feedback * 0.45f)
                        drawCircle(Brush.radialGradient(listOf(Color.White, col.copy(alpha = 0.65f), Color.Transparent), pt, r * 2.1f), r * 2.1f, pt)
                        drawCircle(col, r * 0.65f, pt)
                    }
                }
                Text("L", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = goldL, modifier = Modifier.align(Alignment.TopStart).padding(10.dp))
                Text("R", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = blueR, modifier = Modifier.align(Alignment.TopEnd).padding(10.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xD9292008), Color(0xD90B2538))))
                    .border(1.dp, Brush.horizontalGradient(listOf(goldL.copy(alpha = 0.6f), blueR.copy(alpha = 0.6f))), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LuxuryDialKnob("TIME", p.timeMs, 40f..1000f, { onChange(p.copy(timeMs = it)) }, "${p.timeMs.toInt()}ms", size = 40.dp, ringColor = goldL)
                LuxuryDialKnob("FEEDBACK", p.feedback, 0f..0.92f, { onChange(p.copy(feedback = it)) }, "${(p.feedback * 100).toInt()}%", size = 40.dp, ringColor = Color.White)
                LuxuryDialKnob("MIX", p.mix, 0f..1f, { onChange(p.copy(mix = it)) }, "${(p.mix * 100).toInt()}%", size = 40.dp, ringColor = blueR)

                Column(modifier = Modifier.width(126.dp).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                    Text("PING PONG WIDTH  ${(p.width * 100).toInt()}%", fontFamily = SpaceGroteskFont, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = AccentGoldBright, maxLines = 1)
                    GoldHorizontalSlider(value = p.width, valueRange = 0f..1f, onValueChange = { onChange(p.copy(width = it)) }, activeColor = blueR, trackColor = Color(0xFF4A3D12))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("SYNC", fontFamily = SpaceGroteskFont, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = goldL)
                        LuxuryMiniToggleSwitch(checked = syncOn, onCheckedChange = { syncOn = it }, activeColor = blueR)
                        Text(if (syncOn) "ON" else "FREE", fontFamily = JetBrainsMonoFont, fontSize = 7.sp, color = blueR)
                    }
                }

                LuxuryVerticalMeterSlider(label = "SYNC", value = p.width, valueRange = 0f..1f, onValueChange = { onChange(p.copy(width = it)) }, accentColor = blueR, darkText = false, meterLevel = outLevel)

                Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    LuxuryModePillGroup(
                        title = "MODE",
                        options = listOf("VOCAL", "INSTRUMENT", "MASTER"),
                        selectedIndex = modeIdx,
                        onSelect = { idx -> modeIdx = idx; onChange(p.copy(mode = if (idx == 2) 1 else 2)) },
                        activeBrush = Brush.horizontalGradient(listOf(goldL, blueR)),
                        darkPanel = true
                    )
                    EmeraldHorizontalMeter(level = outLevel, label = "DYNAMICS", modifier = Modifier.fillMaxWidth())
                }
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "Grand Ping Pong", allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}

// 4. GRAND DIFFUSION — Soft silver-mist cloud haze dissolving echo spikes
@Composable
fun GrandDiffusionLuxuryFaceplate(
    p: DeReverbParams,
    outLevel: Float,
    onChange: (DeReverbParams) -> Unit
) {
    var selPreset by remember { mutableIntStateOf(0) }
    var syncOn by remember { mutableStateOf(true) }
    var modeIdx by remember { mutableIntStateOf(0) }
    val mist = Color(0xFF8AB5C9)
    val presets = remember {
        listOf(
            EmeraldPresetItem("Soft Cloud", "Smooth • Airy • Mist"),
            EmeraldPresetItem("Wide Fog", "Lush • Spacious • Silky"),
            EmeraldPresetItem("Hall Haze", "Long • Dreamy • Warm"),
            EmeraldPresetItem("Clean Room", "Tight • Focused • Dry")
        )
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Transparent)
            .border(1.2.dp, GoldBorderBrush, RoundedCornerShape(8.dp))
    ) {
        EmeraldPluginSidebar(
            brandTitle = "GRAND DIFFUSION",
            brandSubtitle = "MIST • CLOUD • SMOOTH",
            presets = presets,
            selectedPresetIndex = selPreset,
            onSelectPreset = { i ->
                selPreset = i
                onChange(
                    when (i) {
                        0 -> p.copy(enabled = true, amount = 0.70f, sensitivity = 0.65f, tailClamp = 0.50f)
                        1 -> p.copy(enabled = true, amount = 0.85f, sensitivity = 0.72f, tailClamp = 0.35f)
                        2 -> p.copy(enabled = true, amount = 0.60f, sensitivity = 0.82f, tailClamp = 0.25f)
                        else -> p.copy(enabled = true, amount = 0.48f, sensitivity = 0.40f, tailClamp = 0.78f)
                    }
                )
            },
            modifier = Modifier.width(128.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandDiffusionLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.verticalGradient(listOf(Color(0xFFE7EEF2), Color(0xFFD5DFE6), Color(0xFFC8D4DC))))
                
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("GRAND DIFFUSION", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF28363F), maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, darkPanel = false)
                    EmeraldHorizontalMeter(level = outLevel, label = "OUTPUT", darkText = true)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, Color(0xFFB3C3CD), RoundedCornerShape(8.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val cy = h * 0.56f
                    drawRect(Brush.verticalGradient(listOf(Color(0xFFF3F7F9), Color(0xFFC8D5DE), Color(0xFFAABBC7))))
                    // Soft fog clouds on right
                    for (c in 0..5) {
                        val cx = w * (0.45f + c * 0.11f)
                        val cyCloud = cy + sin(c * 1.4f) * h * 0.12f
                        val r = h * (0.28f + p.amount * 0.22f)
                        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.72f), Color.Transparent), Offset(cx, cyCloud), r), r, Offset(cx, cyCloud))
                    }
                    // Discrete sharp echo spikes on left dissolving into smooth mist curve on right
                    for (i in 0..9) {
                        val sx = w * (0.08f + i * 0.04f)
                        val spH = h * (0.38f * (1f - i * 0.075f))
                        drawLine(Color(0xFF4F6978).copy(alpha = 0.9f - i * 0.06f), Offset(sx, cy - spH), Offset(sx, cy + spH * 0.4f), strokeWidth = 3f + i * 0.5f, cap = StrokeCap.Round)
                    }
                    val mistWave = Path().apply {
                        moveTo(w * 0.42f, cy)
                        for (i in 0..60) {
                            val fx = i / 60f
                            val x = w * (0.42f + fx * 0.54f)
                            val y = cy - (0.26f * exp(-fx * (2.6f - p.sensitivity * 1.4f)) * h * (0.6f + p.amount * 0.6f))
                            lineTo(x, y)
                        }
                    }
                    drawPath(mistWave, Color.White.copy(alpha = 0.95f), style = Stroke(4f, cap = StrokeCap.Round))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xE6F4F7FA), Color(0xE6DFE8EE))))
                    .border(1.dp, Color(0xFFB3C3CD), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LuxuryDialKnob("DIFFUSION", p.amount, 0f..1f, { onChange(p.copy(amount = it)) }, "${(p.amount * 100).toInt()}%", size = 40.dp, ringColor = Color(0xFF4D7B91), darkText = true)
                LuxuryDialKnob("SIZE", p.sensitivity, 0f..1f, { onChange(p.copy(sensitivity = it)) }, "${(p.sensitivity * 100).toInt()}%", size = 40.dp, ringColor = Color(0xFF5D8DA3), darkText = true)
                LuxuryDialKnob("DENSITY", p.tailClamp, 0f..1f, { onChange(p.copy(tailClamp = it)) }, "${(p.tailClamp * 100).toInt()}%", size = 40.dp, ringColor = mist, darkText = true)

                LuxuryVerticalMeterSlider(label = "DECAY", value = p.tailClamp, valueRange = 0f..1f, onValueChange = { onChange(p.copy(tailClamp = it)) }, accentColor = Color(0xFF4D7B91), darkText = true, meterLevel = outLevel)

                Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("SYNC", fontFamily = SpaceGroteskFont, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E434F))
                        LuxuryMiniToggleSwitch(checked = syncOn, onCheckedChange = { syncOn = it }, activeColor = Color(0xFF5D9CB8))
                        Text(if (syncOn) "ON" else "OFF", fontFamily = JetBrainsMonoFont, fontSize = 7.sp, color = Color(0xFF3E6375))
                    }
                    LuxuryModePillGroup(
                        title = "MODE",
                        options = listOf("SOFT", "WIDE", "HALL"),
                        selectedIndex = modeIdx,
                        onSelect = { modeIdx = it },
                        activeBrush = Brush.horizontalGradient(listOf(Color(0xFF83B9D1), Color(0xFF46788F))),
                        darkPanel = false
                    )
                    EmeraldHorizontalMeter(level = outLevel, label = "DYNAMICS", darkText = true, modifier = Modifier.fillMaxWidth())
                }
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "Grand Diffusion", darkText = true, allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}

// 5. GRAND REEVERB — Celestial gold-emerald cathedral decay box w/ 4+4 ivory dials
@Composable
fun GrandReeverbLuxuryFaceplate(
    p: Reeverb2Params,
    outLevel: Float,
    onChange: (Reeverb2Params) -> Unit
) {
    var selPreset by remember { mutableIntStateOf(0) }
    val presets = remember {
        listOf(
            EmeraldPresetItem("Large Hall", "Rich • Grand • Cathedral"),
            EmeraldPresetItem("Small Room", "Tight • Warm • Natural"),
            EmeraldPresetItem("Cathedral", "Vast • Ethereal • Gold"),
            EmeraldPresetItem("Vocal Plate", "Silky • Bright • Lush")
        )
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Transparent)
            .border(1.2.dp, GoldBorderBrush, RoundedCornerShape(8.dp))
    ) {
        EmeraldPluginSidebar(
            brandTitle = "GRAND REEVERB",
            brandSubtitle = "CATHEDRAL • GOLD • MIST",
            presets = presets,
            selectedPresetIndex = selPreset,
            onSelectPreset = { i ->
                selPreset = i
                onChange(
                    when (i) {
                        0 -> p.copy(enabled = true, size = 0.78f, decay = 0.70f, preDelayMs = 25f, wet = 0.35f)
                        1 -> p.copy(enabled = true, size = 0.36f, decay = 0.32f, preDelayMs = 12f, wet = 0.24f)
                        2 -> p.copy(enabled = true, size = 0.96f, decay = 0.90f, preDelayMs = 44f, wet = 0.46f)
                        else -> p.copy(enabled = true, size = 0.56f, decay = 0.54f, preDelayMs = 18f, highCutHz = 11500f, wet = 0.32f)
                    }
                )
            },
            modifier = Modifier.width(128.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandReeverbLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.verticalGradient(listOf(Color(0xFF072B21), Color(0xFF0E3D2F), Color(0xFF062018))))
                
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("GRAND REEVERB", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AccentGoldBright, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) })
                    EmeraldHorizontalMeter(level = outLevel, label = "OUTPUT")
                }
            }

            // Main 3-column rack: 4 left ivory dials | celestial decay curve | 4 right ivory dials
            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(
                    modifier = Modifier.width(128.dp).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(IvoryFaceplateBrush).border(1.dp, AccentAmberSoft, RoundedCornerShape(8.dp)).padding(4.dp),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        LuxuryDialKnob("PRE-DELAY", p.preDelayMs, 0f..120f, { onChange(p.copy(preDelayMs = it)) }, "${p.preDelayMs.toInt()}ms", size = 34.dp, ringColor = Color(0xFFC5963E), darkText = true)
                        LuxuryDialKnob("EARLY REF", p.er, 0f..1f, { onChange(p.copy(er = it)) }, "${(p.er * 100).toInt()}%", size = 34.dp, ringColor = Color(0xFFC5963E), darkText = true)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        LuxuryDialKnob("DIFFUSION", p.diffusion, 0f..1f, { onChange(p.copy(diffusion = it)) }, "${(p.diffusion * 100).toInt()}%", size = 34.dp, ringColor = Color(0xFFC5963E), darkText = true)
                        LuxuryDialKnob("DAMPING", p.damping, 0f..1f, { onChange(p.copy(damping = it)) }, "${(p.damping * 100).toInt()}%", size = 34.dp, ringColor = Color(0xFFC5963E), darkText = true)
                    }
                }

                // Center celestial gold decay graph
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xFF041C16)).border(1.2.dp, GoldBorderBrush, RoundedCornerShape(8.dp)).padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ROOM SIZE  ${(p.size * 100).toInt()}%", fontFamily = SpaceGroteskFont, fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = AccentGoldBright)
                            GoldHorizontalSlider(p.size, 0.1f..1f, { onChange(p.copy(size = it)) }, height = 18.dp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("DECAY  ${String.format("%.1fs", 0.3f + p.decay * 5.7f)}", fontFamily = SpaceGroteskFont, fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = AccentGoldBright)
                            GoldHorizontalSlider(p.decay, 0.05f..1f, { onChange(p.copy(decay = it)) }, height = 18.dp)
                        }
                    }
                    Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        val w = size.width
                        val h = size.height
                        for (g in 1..4) {
                            drawLine(Color(0x18F5D47D), Offset(0f, h * g / 5f), Offset(w, h * g / 5f), 1f)
                            drawLine(Color(0x18F5D47D), Offset(w * g / 5f, 0f), Offset(w * g / 5f, h), 1f)
                        }
                        val fill = Path().apply {
                            moveTo(0f, h)
                            for (i in 0..60) {
                                val fx = i / 60f
                                val amp = exp(-fx * (4.2f - p.decay * 2.9f)) * (0.55f + p.size * 0.4f)
                                lineTo(fx * w, h - amp * h * 0.9f)
                            }
                            lineTo(w, h)
                            close()
                        }
                        drawPath(fill, Brush.verticalGradient(listOf(Color(0x99FFD97A), Color(0x11157054))))
                        val line = Path().apply {
                            for (i in 0..60) {
                                val fx = i / 60f
                                val amp = exp(-fx * (4.2f - p.decay * 2.9f)) * (0.55f + p.size * 0.4f)
                                val y = h - amp * h * 0.9f
                                if (i == 0) moveTo(0f, y) else lineTo(fx * w, y)
                            }
                        }
                        drawPath(line, AccentGoldBright, style = Stroke(2.6f, cap = StrokeCap.Round))
                    }
                }

                Column(
                    modifier = Modifier.width(128.dp).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(IvoryFaceplateBrush).border(1.dp, AccentAmberSoft, RoundedCornerShape(8.dp)).padding(4.dp),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        LuxuryDialKnob("HIGH CUT", p.highCutHz, 2000f..16000f, { onChange(p.copy(highCutHz = it)) }, String.format("%.1fk", p.highCutHz / 1000f), size = 34.dp, ringColor = Color(0xFF1F7D63), darkText = true)
                        LuxuryDialKnob("LOW CUT", p.lowCutHz, 40f..800f, { onChange(p.copy(lowCutHz = it)) }, "${p.lowCutHz.toInt()}Hz", size = 34.dp, ringColor = Color(0xFF1F7D63), darkText = true)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        LuxuryDialKnob("WIDTH", p.separation, 0f..1f, { onChange(p.copy(separation = it)) }, "${(p.separation * 100).toInt()}%", size = 34.dp, ringColor = Color(0xFF1F7D63), darkText = true)
                        LuxuryDialKnob("WET", p.wet, 0f..1f, { onChange(p.copy(wet = it)) }, "${(p.wet * 100).toInt()}%", size = 34.dp, ringColor = Color(0xFF1F7D63), darkText = true)
                    }
                }
            }

            // Bottom DRY/WET + Preset bar
            Row(
                modifier = Modifier.fillMaxWidth().height(36.dp).clip(RoundedCornerShape(7.dp)).background(Color(0xFF041C16)).border(1.dp, AccentAmberSoft.copy(alpha = 0.6f), RoundedCornerShape(7.dp)).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("DRY", fontFamily = SpaceGroteskFont, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = AccentGoldBright)
                GoldHorizontalSlider(p.dry, 0f..1f, { onChange(p.copy(dry = it)) }, modifier = Modifier.width(84.dp), height = 18.dp)
                Text("WET", fontFamily = SpaceGroteskFont, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = AccentGoldBright)
                GoldHorizontalSlider(p.wet, 0f..1f, { onChange(p.copy(wet = it)) }, modifier = Modifier.width(84.dp), height = 18.dp)
                Spacer(Modifier.weight(1f))
                listOf("Large Hall", "Small Room", "Cathedral", "Vocal Plate").forEachIndexed { i, lbl ->
                    LuxuryTogglePill(lbl, selPreset == i, {
                        selPreset = i
                        onChange(when (i) { 0 -> p.copy(size = 0.78f, decay = 0.70f); 1 -> p.copy(size = 0.36f, decay = 0.32f); 2 -> p.copy(size = 0.96f, decay = 0.90f); else -> p.copy(size = 0.56f, decay = 0.54f) })
                    })
                }
            }
        }
        }
    }
}

// 6. GRAND FLANGER — Electric magenta-pink & cyan neon cosmic jet trail
@Composable
fun GrandFlangerLuxuryFaceplate(
    p: FlangerParams,
    outLevel: Float,
    onChange: (FlangerParams) -> Unit
) {
    var selPreset by remember { mutableIntStateOf(0) }
    var stageIdx by remember { mutableIntStateOf(1) }
    var modeIdx by remember { mutableIntStateOf(0) }
    val pink = Color(0xFFFF46D1)
    val cyan = Color(0xFF28E7FF)
    val presets = remember {
        listOf(
            EmeraldPresetItem("Jet Sweep", "Wide • Classic • Metallic"),
            EmeraldPresetItem("Neon Glide", "Silky • Cosmic • Smooth"),
            EmeraldPresetItem("Bongo Swirl", "Subtle • Lush • Moving"),
            EmeraldPresetItem("Laser Flange", "Deep • High FB • Sci-Fi")
        )
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Transparent)
            .border(1.2.dp, GoldBorderBrush, RoundedCornerShape(8.dp))
    ) {
        EmeraldPluginSidebar(
            brandTitle = "GRAND FLANGER",
            brandSubtitle = "JET • SWEEP • NEON",
            presets = presets,
            selectedPresetIndex = selPreset,
            onSelectPreset = { i ->
                selPreset = i
                onChange(
                    when (i) {
                        0 -> p.copy(enabled = true, rateHz = 0.4f, depth = 0.75f, feedback = 0.60f, mix = 0.42f)
                        1 -> p.copy(enabled = true, rateHz = 0.25f, depth = 0.55f, feedback = 0.38f, mix = 0.34f)
                        2 -> p.copy(enabled = true, rateHz = 0.65f, depth = 0.50f, feedback = 0.32f, mix = 0.28f)
                        else -> p.copy(enabled = true, rateHz = 1.2f, depth = 0.92f, feedback = 0.80f, mix = 0.55f)
                    }
                )
            },
            modifier = Modifier.width(128.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandFlangerLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.linearGradient(listOf(Color(0xFF280B3D), Color(0xFF101B46), Color(0xFF082E3A))))
                
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("GRAND FLANGER", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AccentGoldBright, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, activeBrush = Brush.horizontalGradient(listOf(pink, cyan)))
                    EmeraldHorizontalMeter(level = outLevel, label = "OUTPUT")
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, Brush.horizontalGradient(listOf(pink, cyan)), RoundedCornerShape(8.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawRect(Brush.linearGradient(listOf(Color(0xFF330A4D), Color(0xFF121038), Color(0xFF063A4B))))
                    // Neon magenta + cyan jet ribbon trails
                    for (t in 0..4) {
                        val trail = Path().apply {
                            moveTo(0f, h * (0.86f - t * 0.05f))
                            cubicTo(
                                w * 0.35f, h * (0.72f - p.depth * 0.28f - t * 0.03f),
                                w * 0.62f, h * (0.48f + sin(t + p.rateHz * 3f) * 0.14f),
                                w * 0.78f, h * 0.22f
                            )
                        }
                        val c = if (t % 2 == 0) pink else cyan
                        drawPath(trail, c.copy(alpha = 0.52f + p.feedback * 0.35f), style = Stroke(width = 7f - t, cap = StrokeCap.Round))
                    }
                    // Sleek futuristic jet silhouette
                    val jx = w * 0.78f
                    val jy = h * 0.22f
                    val jet = Path().apply {
                        moveTo(jx + 28f, jy - 14f)
                        lineTo(jx - 16f, jy + 8f)
                        lineTo(jx - 4f, jy + 18f)
                        lineTo(jx - 26f, jy + 14f)
                        lineTo(jx - 18f, jy + 2f)
                        close()
                    }
                    drawCircle(Brush.radialGradient(listOf(Color.White, cyan, Color.Transparent), Offset(jx - 16f, jy + 10f), 26f), 26f, Offset(jx - 16f, jy + 10f))
                    drawPath(jet, Color.White)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xCC180A2E))
                    .border(1.dp, Brush.horizontalGradient(listOf(pink.copy(alpha = 0.7f), cyan.copy(alpha = 0.7f))), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LuxuryDialKnob("RATE", p.rateHz, 0.05f..4f, { onChange(p.copy(rateHz = it)) }, String.format("%.2fHz", p.rateHz), size = 40.dp, ringColor = pink)
                LuxuryDialKnob("DEPTH", p.depth, 0f..1f, { onChange(p.copy(depth = it)) }, "${(p.depth * 100).toInt()}%", size = 40.dp, ringColor = cyan)
                LuxuryDialKnob("FEEDBACK", p.feedback, 0f..0.92f, { onChange(p.copy(feedback = it)) }, "${(p.feedback * 100).toInt()}%", size = 40.dp, ringColor = pink)

                LuxuryVerticalMeterSlider(label = "MIX", value = p.mix, valueRange = 0f..1f, onValueChange = { onChange(p.copy(mix = it)) }, accentColor = cyan, darkText = false, meterLevel = outLevel)

                Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("MANUAL", fontFamily = SpaceGroteskFont, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = AccentGoldBright)
                        listOf("0", "50", "100").forEachIndexed { idx, lbl ->
                            Box(
                                modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(if (stageIdx == idx) pink else Color(0xFF2B144A)).clickable { stageIdx = idx; onChange(p.copy(depth = listOf(0.25f, 0.6f, 0.95f)[idx])) }.padding(horizontal = 7.dp, vertical = 2.dp)
                            ) { Text(lbl, fontFamily = JetBrainsMonoFont, fontSize = 6.5.sp, color = Color.White, fontWeight = FontWeight.Bold) }
                        }
                    }
                    LuxuryModePillGroup(
                        title = "MODE",
                        options = listOf("VOCAL", "INSTRUMENT", "MASTER"),
                        selectedIndex = modeIdx,
                        onSelect = { modeIdx = it },
                        activeBrush = Brush.horizontalGradient(listOf(pink, cyan)),
                        darkPanel = true
                    )
                    EmeraldHorizontalMeter(level = outLevel, label = "DYNAMICS", modifier = Modifier.fillMaxWidth())
                }
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "Grand Flanger", allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}

// 7. GRAND PHILTER — Cosmic violet-purple & neon lime-green swirling nebula
@Composable
fun GrandPhilterLuxuryFaceplate(
    p: LovePhilterParams,
    outLevel: Float,
    onChange: (LovePhilterParams) -> Unit
) {
    var selPreset by remember { mutableIntStateOf(0) }
    var syncOn by remember { mutableStateOf(true) }
    var modeIdx by remember { mutableIntStateOf(0) }
    val violet = Color(0xFFA855F7)
    val lime = Color(0xFF7BFF38)
    val presets = remember {
        listOf(
            EmeraldPresetItem("Nebula Sweep", "Cosmic • Swirling • Wide"),
            EmeraldPresetItem("Acid Groove", "Resonant • Punchy • Lime"),
            EmeraldPresetItem("Soft Drift", "Silky • Subtle • Liquid"),
            EmeraldPresetItem("Trap Morph", "Fast • Dark • Hypnotic")
        )
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Transparent)
            .border(1.2.dp, GoldBorderBrush, RoundedCornerShape(8.dp))
    ) {
        EmeraldPluginSidebar(
            brandTitle = "GRAND PHILTER",
            brandSubtitle = "SWIRL • MORPH • COSMIC",
            presets = presets,
            selectedPresetIndex = selPreset,
            onSelectPreset = { i ->
                selPreset = i
                onChange(
                    when (i) {
                        0 -> p.copy(enabled = true, lfoRateHz = 1.2f, cutoff = 0.45f, resonance = 0.65f, mode = 0)
                        1 -> p.copy(enabled = true, lfoRateHz = 2.6f, cutoff = 0.60f, resonance = 0.82f, mode = 1)
                        2 -> p.copy(enabled = true, lfoRateHz = 0.6f, cutoff = 0.55f, resonance = 0.35f, mode = 0)
                        else -> p.copy(enabled = true, lfoRateHz = 3.8f, cutoff = 0.35f, resonance = 0.72f, mode = 2)
                    }
                )
            },
            modifier = Modifier.width(128.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandPhilterLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.linearGradient(listOf(Color(0xFF280B42), Color(0xFF14132E), Color(0xFF0D2E1C))))
                
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("GRAND PHILTER", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AccentGoldBright, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, activeBrush = Brush.horizontalGradient(listOf(violet, lime)))
                    EmeraldHorizontalMeter(level = outLevel, label = "OUTPUT")
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, Brush.horizontalGradient(listOf(violet, lime)), RoundedCornerShape(8.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val cy = h * 0.52f
                    drawRect(Brush.radialGradient(listOf(Color(0xFF4A1878), Color(0xFF0E1124), Color(0xFF082D18)), Offset(w * 0.4f, cy), w * 0.7f))
                    for (layer in 0..4) {
                        val path = Path()
                        for (i in 0..90) {
                            val fx = i / 90f
                            val y = cy + sin(fx * PI * (2f + p.lfoRateHz * 0.8f) + layer * 0.9f).toFloat() * h * (0.20f + p.resonance * 0.16f) * cos(fx * PI + layer).toFloat()
                            if (i == 0) path.moveTo(0f, y) else path.lineTo(fx * w, y)
                        }
                        drawPath(path, (if (layer % 2 == 0) violet else lime).copy(alpha = 0.62f), style = Stroke(4.5f - layer * 0.6f, cap = StrokeCap.Round))
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xCC160C28))
                    .border(1.dp, Brush.horizontalGradient(listOf(violet.copy(alpha = 0.7f), lime.copy(alpha = 0.7f))), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val freqHz = 120f + p.cutoff * 11880f
                LuxuryDialKnob("RATE", p.lfoRateHz, 0.1f..8f, { onChange(p.copy(lfoRateHz = it)) }, String.format("%.1fHz", p.lfoRateHz), size = 40.dp, ringColor = violet)
                LuxuryDialKnob("FILTER", p.cutoff, 0f..1f, { onChange(p.copy(cutoff = it)) }, if (freqHz >= 1000f) String.format("%.1fk", freqHz / 1000f) else "${freqHz.toInt()}Hz", size = 40.dp, ringColor = lime)
                LuxuryDialKnob("PHASE", p.resonance, 0f..0.95f, { onChange(p.copy(resonance = it)) }, "${(p.resonance * 100).toInt()}%", size = 40.dp, ringColor = violet)

                LuxuryVerticalMeterSlider(label = "MIX", value = p.mix, valueRange = 0f..1f, onValueChange = { onChange(p.copy(mix = it)) }, accentColor = lime, darkText = false, meterLevel = outLevel)

                Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("SYNC", fontFamily = SpaceGroteskFont, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = AccentGoldBright)
                        LuxuryMiniToggleSwitch(checked = syncOn, onCheckedChange = { syncOn = it }, activeColor = lime)
                        Text(if (syncOn) "ON" else "OFF", fontFamily = JetBrainsMonoFont, fontSize = 7.sp, color = lime)
                    }
                    LuxuryModePillGroup(
                        title = "MODE",
                        options = listOf("SOFT", "WIDE", "HALL"),
                        selectedIndex = modeIdx,
                        onSelect = { modeIdx = it; onChange(p.copy(mode = it)) },
                        activeBrush = Brush.horizontalGradient(listOf(violet, lime)),
                        darkPanel = true
                    )
                    EmeraldHorizontalMeter(level = outLevel, label = "DYNAMICS", modifier = Modifier.fillMaxWidth())
                }
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "Grand Philter", allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}
