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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlin.math.*

// 1. GRAND VINTAGE — Aged sepia parchment manuscript (Est. 1968) w/ vinyl & condenser mic
@Composable
fun GrandVintageLuxuryFaceplate(
    p: VintageParams,
    outLevel: Float,
    onChange: (VintageParams) -> Unit
) {
    var selPreset by remember { mutableIntStateOf(0) }
    var eraIdx by remember { mutableIntStateOf(0) }
    var syncOn by remember { mutableStateOf(true) }
    var modeIdx by remember { mutableIntStateOf(0) }
    val sepiaDark = Color(0xFF4A3118)
    val sepiaGold = Color(0xFFB37E32)
    val presets = remember {
        listOf(
            EmeraldPresetItem("1968 Gold", "Warm • Analog • Classic"),
            EmeraldPresetItem("Vinyl Dust", "Gritty • Crackle • Lo-Fi"),
            EmeraldPresetItem("Tape Soul", "Thick • Smooth • Vintage"),
            EmeraldPresetItem("Radio 70s", "Middy • Retro • Nostalgic")
        )
    }

    Row(
        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(Color.Transparent).border(1.2.dp, GoldBorderBrush, RoundedCornerShape(8.dp))
    ) {
        EmeraldPluginSidebar(
            brandTitle = "GRAND VINTAGE",
            brandSubtitle = "EST. 1968 • ANALOG • SOUL",
            presets = presets,
            selectedPresetIndex = selPreset,
            onSelectPreset = { i ->
                selPreset = i
                onChange(when (i) { 0 -> p.copy(enabled = true, warmth = 0.65f, wowFlutter = 0.35f, hiss = 0.15f); 1 -> p.copy(enabled = true, warmth = 0.55f, wowFlutter = 0.55f, hiss = 0.42f); 2 -> p.copy(enabled = true, warmth = 0.85f, wowFlutter = 0.25f, drive = 0.52f); else -> p.copy(enabled = true, warmth = 0.70f, drive = 0.65f, hiss = 0.28f) })
            },
            modifier = Modifier.width(128.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandVintageLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight().background(Brush.verticalGradient(listOf(Color(0xFFEAD9BA), Color(0xFFDCC49B), Color(0xFFCDB184)))).padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("GRAND VINTAGE  •  Est. 1968", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = sepiaDark, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, darkPanel = false)
                    EmeraldHorizontalMeter(level = outLevel, label = "OUTPUT", darkText = true)
                }
            }

            Box(modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(8.dp)).border(1.dp, sepiaDark.copy(alpha = 0.55f), RoundedCornerShape(8.dp))) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val cy = h * 0.52f
                    drawRect(Brush.horizontalGradient(listOf(Color(0xFFE3CFA8), Color(0xFFDFC79A), Color(0xFFCBB082))))
                    // Vinyl record grooves on left
                    val vx = w * 0.20f
                    val vr = h * 0.40f
                    drawCircle(Color(0xFF281C11), vr, Offset(vx, cy))
                    for (g in 1..4) drawCircle(Color(0x448B6B44), vr * (0.45f + g * 0.12f), Offset(vx, cy), style = Stroke(1.2f))
                    drawCircle(sepiaGold, vr * 0.30f, Offset(vx, cy))
                    drawCircle(Color(0xFFEAD9BA), vr * 0.08f, Offset(vx, cy))
                    // Warm golden wave on right
                    val wave = Path()
                    for (i in 0..70) {
                        val fx = i / 70f
                        val y = cy + sin(fx * PI * 8).toFloat() * h * (0.14f + p.warmth * 0.18f) * sin(fx * PI).toFloat()
                        if (i == 0) wave.moveTo(w * 0.38f, y) else wave.lineTo(w * (0.38f + fx * 0.56f), y)
                    }
                    drawPath(wave, sepiaGold, style = Stroke(3.6f, cap = StrokeCap.Round))
                    drawPath(wave, Color(0x88FFF0C2), style = Stroke(1.4f))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(8.dp)).background(IvoryFaceplateBrush).border(1.dp, sepiaDark.copy(alpha = 0.5f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LuxuryDialKnob("WARMTH", p.warmth, 0f..1f, { onChange(p.copy(warmth = it)) }, "${(p.warmth * 100).toInt()}%", size = 38.dp, ringColor = sepiaGold, darkText = true)
                LuxuryDialKnob("AGE", p.wowFlutter, 0f..1f, { onChange(p.copy(wowFlutter = it)) }, "${(p.wowFlutter * 100).toInt()}%", size = 38.dp, ringColor = sepiaDark, darkText = true)
                LuxuryDialKnob("CRACKLE", p.hiss, 0f..0.8f, { onChange(p.copy(hiss = it)) }, "${(p.hiss * 100).toInt()}%", size = 38.dp, ringColor = sepiaGold, darkText = true)
                LuxuryVerticalMeterSlider(label = "DRIVE", value = p.drive, valueRange = 0f..1f, onValueChange = { onChange(p.copy(drive = it)) }, accentColor = sepiaGold, darkText = true, meterLevel = outLevel)
                Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("ERA", fontFamily = SpaceGroteskFont, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = sepiaDark)
                        listOf("60s", "70s", "80s").forEachIndexed { i, e ->
                            LuxuryTogglePill(e, eraIdx == i, { eraIdx = i; onChange(p.copy(warmth = listOf(0.8f, 0.65f, 0.45f)[i])) }, darkPanel = false)
                        }
                        LuxuryMiniToggleSwitch(checked = syncOn, onCheckedChange = { syncOn = it }, activeColor = sepiaGold)
                    }
                    LuxuryModePillGroup(
                        title = "MODE",
                        options = listOf("VOCAL", "INSTRUMENT", "MASTER"),
                        selectedIndex = modeIdx,
                        onSelect = { modeIdx = it },
                        activeBrush = Brush.horizontalGradient(listOf(sepiaGold, sepiaDark)),
                        activeTextColor = Color.White,
                        darkPanel = false
                    )
                }
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "Grand Vintage", darkText = true, allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}

// 2. GRAND FILTER — Dark charcoal-obsidian canvas w/ electric yellow-gold resonant curve
@Composable
fun GrandFilterLuxuryFaceplate(
    p: LovePhilterParams,
    outLevel: Float,
    onChange: (LovePhilterParams) -> Unit
) {
    var selPreset by remember { mutableIntStateOf(0) }
    var envOn by remember { mutableStateOf(true) }
    var envSpd by remember { mutableIntStateOf(1) }
    var lfoDiv by remember { mutableIntStateOf(2) }
    val yellow = Color(0xFFFFD83B)
    val presets = remember {
        listOf(
            EmeraldPresetItem("Warm Sweep", "Smooth • Analog • Gold"),
            EmeraldPresetItem("Auto Wah", "Envelope • Funk • Tight"),
            EmeraldPresetItem("Sub Dive", "Deep LP • Dark • Heavy"),
            EmeraldPresetItem("Radio Rise", "High Pass • Crisp • Air")
        )
    }

    Row(
        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(Color.Transparent).border(1.2.dp, GoldBorderBrush, RoundedCornerShape(8.dp))
    ) {
        EmeraldPluginSidebar(
            brandTitle = "GRAND FILTER",
            brandSubtitle = "SWEEP • RESONATE • GLOW",
            presets = presets,
            selectedPresetIndex = selPreset,
            onSelectPreset = { i ->
                selPreset = i
                onChange(when (i) { 0 -> p.copy(enabled = true, cutoff = 0.52f, resonance = 0.55f, mode = 0); 1 -> p.copy(enabled = true, cutoff = 0.42f, resonance = 0.78f, envAmt = 0.68f, mode = 1); 2 -> p.copy(enabled = true, cutoff = 0.25f, resonance = 0.62f, mode = 0); else -> p.copy(enabled = true, cutoff = 0.68f, resonance = 0.45f, mode = 2) })
            },
            modifier = Modifier.width(128.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandFilterLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight().background(Brush.verticalGradient(listOf(Color(0xFF141414), Color(0xFF0C0C0E), Color(0xFF181409)))).padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("GRAND FILTER", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = yellow, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, activeBrush = Brush.horizontalGradient(listOf(yellow, Color(0xFFD69B1A))))
                    EmeraldHorizontalMeter(level = outLevel, label = "OUTPUT")
                }
            }

            Box(modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(8.dp)).border(1.dp, yellow.copy(alpha = 0.55f), RoundedCornerShape(8.dp))) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawRect(Brush.radialGradient(listOf(Color(0xFF362C08), Color(0xFF0A0A0C)), Offset(w * p.cutoff, h * 0.45f), w * 0.55f))
                    // Subtle frequency grid
                    for (g in 1..6) drawLine(Color(0x18FFD83B), Offset(w * g / 7f, 0f), Offset(w * g / 7f, h), 1f)
                    val cx = p.cutoff.coerceIn(0.12f, 0.88f)
                    val resBoost = p.resonance * 0.36f
                    val path = Path()
                    val fill = Path().apply { moveTo(0f, h) }
                    for (i in 0..100) {
                        val fx = i / 100f
                        val d = fx - cx
                        val base = when (p.mode) {
                            0 -> if (fx < cx) 0.58f else (0.58f * exp(-d * 7.5f))
                            2 -> if (fx > cx) 0.58f else (0.58f * exp(d * 7.5f))
                            else -> 0.56f * exp(-d * d * 24f)
                        }
                        val peak = resBoost * exp(-d * d * 180f)
                        val y = h - (base + peak).coerceIn(0.05f, 0.92f) * h
                        if (i == 0) path.moveTo(0f, y) else path.lineTo(fx * w, y)
                        fill.lineTo(fx * w, y)
                    }
                    fill.lineTo(w, h); fill.close()
                    drawPath(fill, Brush.verticalGradient(listOf(yellow.copy(alpha = 0.42f), Color.Transparent)))
                    drawPath(path, yellow, style = Stroke(3.2f, cap = StrokeCap.Round))
                    drawCircle(Brush.radialGradient(listOf(Color.White, yellow, Color.Transparent), Offset(cx * w, h * 0.30f), 28f), 28f, Offset(cx * w, h * 0.30f))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().height(84.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xCC12110C)).border(1.dp, yellow.copy(alpha = 0.5f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val freqHz = 120f + p.cutoff * 11880f
                LuxuryDialKnob("CUTOFF", p.cutoff, 0f..1f, { onChange(p.copy(cutoff = it)) }, if (freqHz >= 1000f) String.format("%.1fk", freqHz / 1000f) else "${freqHz.toInt()}Hz", size = 38.dp, ringColor = yellow)
                LuxuryDialKnob("RES", p.resonance, 0f..0.95f, { onChange(p.copy(resonance = it)) }, "${(p.resonance * 100).toInt()}%", size = 38.dp, ringColor = yellow)
                LuxuryDialKnob("DRIVE", p.drive, 0f..1f, { onChange(p.copy(drive = it)) }, "${(p.drive * 100).toInt()}%", size = 38.dp, ringColor = Color(0xFFFF9F2E))
                Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("ENV", fontFamily = SpaceGroteskFont, fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = yellow)
                        LuxuryMiniToggleSwitch(checked = envOn, onCheckedChange = { envOn = it }, activeColor = yellow)
                        listOf("SLOW", "MED", "FAST").forEachIndexed { idx, s ->
                            LuxuryTogglePill(s, envSpd == idx, { envSpd = idx; onChange(p.copy(envAmt = listOf(0.3f, 0.6f, 0.9f)[idx])) })
                        }
                        Spacer(Modifier.width(4.dp))
                        listOf("1/16", "1/8", "1/4", "1/2").forEachIndexed { idx, d ->
                            LuxuryTogglePill(d, lfoDiv == idx, { lfoDiv = idx; onChange(p.copy(lfoRateHz = listOf(4f, 2f, 1f, 0.5f)[idx])) })
                        }
                    }
                    LuxuryModePillGroup(
                        title = "TYPE",
                        options = listOf("LOW PASS", "BAND PASS", "HIGH PASS"),
                        selectedIndex = p.mode.coerceIn(0, 2),
                        onSelect = { onChange(p.copy(mode = it)) },
                        activeBrush = Brush.horizontalGradient(listOf(yellow, Color(0xFFD18E14))),
                        darkPanel = true
                    )
                }
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "Grand Filter", allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}

// 3. GRAND DRIVER — Racing crimson supercar cockpit & red tachometer (0-320 km/h)
@Composable
fun GrandDriverLuxuryFaceplate(
    p: OneKnobParams,
    outLevel: Float,
    onChange: (OneKnobParams) -> Unit
) {
    var selPreset by remember { mutableIntStateOf(0) }
    var tone by remember { mutableFloatStateOf(0.55f) }
    var warmth by remember { mutableFloatStateOf(0.55f) }
    var push by remember { mutableFloatStateOf(0.50f) }
    var mix by remember { mutableFloatStateOf(0.80f) }
    val red = Color(0xFFFF3636)
    val presets = remember {
        listOf(
            EmeraldPresetItem("Drive Hard", "Aggressive • Bold • Red"),
            EmeraldPresetItem("Warm Tube", "Smooth • Fat • Glowing"),
            EmeraldPresetItem("Vocal Bite", "Crisp • Cut • Forward"),
            EmeraldPresetItem("Trap Heavy", "Thick • Loud • Overdrive")
        )
    }

    Row(
        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(Color.Transparent).border(1.2.dp, GoldBorderBrush, RoundedCornerShape(8.dp))
    ) {
        EmeraldPluginSidebar(
            brandTitle = "GRAND DRIVER",
            brandSubtitle = "TURBO • DRIVE • CHROME",
            presets = presets,
            selectedPresetIndex = selPreset,
            onSelectPreset = { i ->
                selPreset = i
                onChange(p.copy(enabled = true, amount = listOf(0.65f, 0.45f, 0.58f, 0.88f)[i]))
            },
            modifier = Modifier.width(128.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandDriverLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight().background(Brush.verticalGradient(listOf(Color(0xFF2B090C), Color(0xFF471016), Color(0xFF1A0608)))).padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("GRAND DRIVER", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AccentGoldBright, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, activeBrush = Brush.horizontalGradient(listOf(red, Color(0xFFFF8229))))
                    EmeraldHorizontalMeter(level = outLevel, label = "OUTPUT")
                }
            }

            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(
                    modifier = Modifier.width(126.dp).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(IvoryFaceplateBrush).border(1.dp, red.copy(alpha = 0.6f), RoundedCornerShape(8.dp)).padding(4.dp),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        LuxuryDialKnob("DRIVE", p.amount, 0f..1f, { onChange(p.copy(amount = it)) }, "${(p.amount * 100).toInt()}%", size = 34.dp, ringColor = red, darkText = true)
                        LuxuryDialKnob("TONE", tone, 0f..1f, { tone = it }, "${(tone * 100).toInt()}%", size = 34.dp, ringColor = red, darkText = true)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        LuxuryDialKnob("WARMTH", warmth, 0f..1f, { warmth = it }, "${(warmth * 100).toInt()}%", size = 34.dp, ringColor = Color(0xFFD9641F), darkText = true)
                        LuxuryDialKnob("PUSH", push, 0f..1f, { push = it }, "${(push * 100).toInt()}%", size = 34.dp, ringColor = Color(0xFFD9641F), darkText = true)
                    }
                }

                // Center crimson tachometer 0–320 km/h
                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Brush.radialGradient(listOf(Color(0xFF4F1117), Color(0xFF140507)))).border(1.2.dp, red.copy(alpha = 0.8f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                        val r = size.minDimension * 0.44f
                        val c = center
                        drawArc(Color(0x33FFFFFF), 135f, 270f, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(12f, cap = StrokeCap.Round))
                        drawArc(Brush.sweepGradient(listOf(Color(0xFFFFA529), red, Color(0xFFFF2222))), 135f, 270f * p.amount, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(12f, cap = StrokeCap.Round))
                        val ang = Math.toRadians((135f + 270f * p.amount).toDouble())
                        drawLine(Color.White, c, Offset(c.x + r * 0.86f * cos(ang).toFloat(), c.y + r * 0.86f * sin(ang).toFloat()), 4f, StrokeCap.Round)
                        drawCircle(red, 8f, c)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)) {
                        Text("${(p.amount * 320).roundToInt()} km/h", fontFamily = JetBrainsMonoFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                        Text("TURBO DRIVE", fontFamily = SpaceGroteskFont, fontSize = 7.sp, color = red, fontWeight = FontWeight.Bold)
                    }
                }

                Column(
                    modifier = Modifier.width(126.dp).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(IvoryFaceplateBrush).border(1.dp, red.copy(alpha = 0.6f), RoundedCornerShape(8.dp)).padding(4.dp),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        LuxuryDialKnob("PRESENCE", tone, 0f..1f, { tone = it }, "${(tone * 100).toInt()}%", size = 34.dp, ringColor = red, darkText = true)
                        LuxuryDialKnob("THRESH", push, 0f..1f, { push = it }, "${(push * 100).toInt()}%", size = 34.dp, ringColor = red, darkText = true)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        LuxuryDialKnob("MIX", mix, 0f..1f, { mix = it }, "${(mix * 100).toInt()}%", size = 34.dp, ringColor = Color(0xFFB33824), darkText = true)
                        LuxuryDialKnob("OUTPUT", outLevel.coerceIn(0f, 1f), 0f..1f, { onChange(p.copy(amount = it)) }, "${(p.amount * 100).toInt()}%", size = 34.dp, ringColor = Color(0xFFB33824), darkText = true)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(7.dp)).background(Color(0xCC1E0709)).border(1.dp, red.copy(alpha = 0.55f), RoundedCornerShape(7.dp)).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Drive Hard", "Warm Tube", "Vocal Bite", "Trap Heavy").forEachIndexed { i, lbl ->
                    LuxuryTogglePill(lbl, selPreset == i, { selPreset = i; onChange(p.copy(amount = listOf(0.65f, 0.45f, 0.58f, 0.88f)[i])) }, activeBrush = Brush.horizontalGradient(listOf(red, Color(0xFFFF8229))))
                }
                Spacer(Modifier.weight(1f))
                EmeraldHorizontalMeter(level = outLevel, label = "MASTER")
            }
        }
        }
    }
}

// 4. GRAND GAIN — White pearl marble & giant centered brushed-gold GAIN knob
@Composable
fun GrandGainLuxuryFaceplate(
    p: OneKnobParams,
    outLevel: Float,
    onChange: (OneKnobParams) -> Unit
) {
    var selPreset by remember { mutableIntStateOf(0) }
    val dbVal = (p.amount - 0.5f) * 36f // -18dB .. +18dB
    val presets = remember {
        listOf(
            EmeraldPresetItem("Clean +6dB", "Transparent • Warm • Lift"),
            EmeraldPresetItem("Trim -6dB", "Safe • Headroom • Clean"),
            EmeraldPresetItem("Unity 0dB", "Neutral • Pure • Balanced"),
            EmeraldPresetItem("Boost +12dB", "Hot • Bold • Loud")
        )
    }

    Row(
        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(Color.Transparent).border(1.2.dp, GoldBorderBrush, RoundedCornerShape(8.dp))
    ) {
        EmeraldPluginSidebar(
            brandTitle = "GRAND GAIN",
            brandSubtitle = "PURE • CLEAN • GOLD",
            presets = presets,
            selectedPresetIndex = selPreset,
            onSelectPreset = { i ->
                selPreset = i
                onChange(p.copy(enabled = true, amount = listOf(0.67f, 0.33f, 0.50f, 0.83f)[i]))
            },
            modifier = Modifier.width(128.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandGainLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight().background(Brush.verticalGradient(listOf(Color(0xFFFCFAF5), Color(0xFFF0E9DC), Color(0xFFE6DCC8)))).padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("GRAND GAIN", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF3E2D12), maxLines = 1)
                LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, darkPanel = false)
            }

            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LuxuryVerticalMeterSlider(label = "INPUT", value = outLevel.coerceIn(0f, 1f), valueRange = 0f..1f, onValueChange = {}, accentColor = Color(0xFF28C76F), darkText = true, meterLevel = outLevel * 0.85f)
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    LuxuryDialKnob(
                        label = "GAIN",
                        value = p.amount,
                        valueRange = 0f..1f,
                        onValueChange = { onChange(p.copy(amount = it)) },
                        displayValue = String.format("%+.1f dB", dbVal),
                        size = 112.dp,
                        ringColor = Color(0xFFC5963E),
                        darkText = true
                    )
                }
                LuxuryVerticalMeterSlider(label = "OUTPUT", value = (outLevel * (0.4f + p.amount * 1.2f)).coerceIn(0f, 1f), valueRange = 0f..1f, onValueChange = {}, accentColor = Color(0xFFC5963E), darkText = true, meterLevel = (outLevel * (0.4f + p.amount * 1.2f)).coerceIn(0f, 1f))
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "Grand Gain", darkText = true, allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}

// 5. GRAND PEAK PROTECTOR — Emerald-gold shield guarding audio wave from red peaks
@Composable
fun GrandPeakProtectorLuxuryFaceplate(
    p: LimiterParams,
    grDb: Float,
    outLevel: Float,
    onChange: (LimiterParams) -> Unit
) {
    var selPreset by remember { mutableIntStateOf(0) }
    val safeAqua = Color(0xFF39E5C9)
    val presets = remember {
        listOf(
            EmeraldPresetItem("Safe -0.5dB", "Clean • Shield • Zero Clip"),
            EmeraldPresetItem("Streaming -1dB", "Balanced • Loud • True Peak"),
            EmeraldPresetItem("Gentle Guard", "Transparent • Soft • Vocal"),
            EmeraldPresetItem("Brickwall 0dB", "Maximum • Tight • Club")
        )
    }

    Row(
        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(Color.Transparent).border(1.2.dp, GoldBorderBrush, RoundedCornerShape(8.dp))
    ) {
        EmeraldPluginSidebar(
            brandTitle = "PEAK GUARD",
            brandSubtitle = "SHIELD • SAFE • CLEAN",
            presets = presets,
            selectedPresetIndex = selPreset,
            onSelectPreset = { i ->
                selPreset = i
                onChange(when (i) { 0 -> p.copy(enabled = true, ceilingDb = -0.5f, thresholdDb = -3.0f, releaseMs = 120f); 1 -> p.copy(enabled = true, ceilingDb = -1.0f, thresholdDb = -4.5f, releaseMs = 100f); 2 -> p.copy(enabled = true, ceilingDb = -1.5f, thresholdDb = -2.0f, releaseMs = 180f); else -> p.copy(enabled = true, ceilingDb = -0.1f, thresholdDb = -6.0f, releaseMs = 60f) })
            },
            modifier = Modifier.width(128.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandPeakProtectorLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight().background(Brush.verticalGradient(listOf(Color(0xFF072B21), Color(0xFF0B3D2F), Color(0xFF041C16)))).padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("GRAND PEAK PROTECTOR", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AccentGoldBright, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LuxuryTogglePill(if (p.enabled) "SHIELD ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) })
                    EmeraldHorizontalMeter(level = outLevel, label = "OUTPUT")
                }
            }

            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(
                    modifier = Modifier.width(122.dp).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(IvoryFaceplateBrush).border(1.dp, AccentAmberSoft, RoundedCornerShape(8.dp)).padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    LuxuryDialKnob("CEILING", p.ceilingDb, -6f..0f, { onChange(p.copy(ceilingDb = it)) }, String.format("%.1fdB", p.ceilingDb), size = 36.dp, ringColor = Color(0xFF1A8F6B), darkText = true)
                    LuxuryDialKnob("PROTECT", p.thresholdDb, -18f..0f, { onChange(p.copy(thresholdDb = it)) }, String.format("%.1fdB", p.thresholdDb), size = 36.dp, ringColor = Color(0xFFC5963E), darkText = true)
                    LuxuryDialKnob("RELEASE", p.releaseMs, 20f..400f, { onChange(p.copy(releaseMs = it)) }, "${p.releaseMs.toInt()}ms", size = 36.dp, ringColor = Color(0xFF1A8F6B), darkText = true)
                }

                // Shield guarding calm aqua wave from fiery red peak spikes
                Box(modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).border(1.2.dp, GoldBorderBrush, RoundedCornerShape(8.dp))) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val cy = h * 0.55f
                        drawRect(Brush.horizontalGradient(listOf(Color(0xFF063128), Color(0xFF0A2424), Color(0xFF421010))))
                        // Calm aqua wave on left
                        val safe = Path()
                        for (i in 0..45) {
                            val fx = i / 45f
                            val y = cy + sin(fx * PI * 6).toFloat() * h * 0.18f
                            if (i == 0) safe.moveTo(0f, y) else safe.lineTo(fx * w * 0.46f, y)
                        }
                        drawPath(safe, safeAqua, style = Stroke(3.2f))
                        // Red spikes on right
                        val danger = Path()
                        for (i in 0..45) {
                            val fx = i / 45f
                            val y = cy + sin(fx * PI * 10).toFloat() * h * 0.40f
                            if (i == 0) danger.moveTo(w * 0.54f, y) else danger.lineTo(w * (0.54f + fx * 0.46f), y)
                        }
                        drawPath(danger, Color(0xFFFF463B), style = Stroke(3.2f))
                        // Central gold shield emblem
                        val sc = Offset(w * 0.5f, h * 0.52f)
                        val shield = Path().apply {
                            moveTo(sc.x, sc.y - 36f)
                            lineTo(sc.x + 28f, sc.y - 22f)
                            lineTo(sc.x + 22f, sc.y + 18f)
                            lineTo(sc.x, sc.y + 38f)
                            lineTo(sc.x - 22f, sc.y + 18f)
                            lineTo(sc.x - 28f, sc.y - 22f)
                            close()
                        }
                        drawPath(shield, Brush.verticalGradient(listOf(Color(0xFFFFE599), Color(0xFF158A63))))
                        drawPath(shield, GoldBorderBrush, style = Stroke(3f))
                    }
                    Box(modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xCC06281E)).border(1.dp, safeAqua, RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                        Text("${String.format("%.1f", p.ceilingDb)} dB SAFE", fontFamily = JetBrainsMonoFont, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = safeAqua)
                    }
                }

                LuxuryVerticalMeterSlider(label = "PEAK", value = (1f - abs(grDb) / 18f).coerceIn(0f, 1f), valueRange = 0f..1f, onValueChange = {}, accentColor = safeAqua, darkText = false, meterLevel = outLevel)
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "Grand Peak Protector", allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}

// 6. GRAND LOUDER — Blazing amber-gold sonic megaphone rings & LUFS meter
@Composable
fun GrandLouderLuxuryFaceplate(
    p: OneKnobParams,
    outLevel: Float,
    onChange: (OneKnobParams) -> Unit
) {
    var selPreset by remember { mutableIntStateOf(0) }
    var punch by remember { mutableFloatStateOf(0.60f) }
    var limit by remember { mutableFloatStateOf(0.85f) }
    val amber = Color(0xFFFFAE2B)
    val presets = remember {
        listOf(
            EmeraldPresetItem("Loud Vocal", "Clear • Big • Upfront"),
            EmeraldPresetItem("Bongo Loud", "Warm • Full • Punchy"),
            EmeraldPresetItem("Gospel Loud", "Rich • Open • Soaring"),
            EmeraldPresetItem("Trap Loud", "Huge • Bold • Hard")
        )
    }

    Row(
        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(Color.Transparent).border(1.2.dp, GoldBorderBrush, RoundedCornerShape(8.dp))
    ) {
        EmeraldPluginSidebar(
            brandTitle = "GRAND LOUDER",
            brandSubtitle = "BOOST • PUNCH • POWER",
            presets = presets,
            selectedPresetIndex = selPreset,
            onSelectPreset = { i ->
                selPreset = i
                onChange(p.copy(enabled = true, amount = listOf(0.72f, 0.64f, 0.68f, 0.90f)[i]))
            },
            modifier = Modifier.width(128.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandLouderLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight().background(Brush.verticalGradient(listOf(Color(0xFF472706), Color(0xFF6B3909), Color(0xFF2B1504)))).padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("GRAND LOUDER", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AccentGoldBright, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, activeBrush = Brush.horizontalGradient(listOf(Color(0xFFFFD86B), amber)))
                    EmeraldHorizontalMeter(level = outLevel, label = "OUTPUT")
                }
            }

            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(
                    modifier = Modifier.width(122.dp).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(IvoryFaceplateBrush).border(1.dp, amber, RoundedCornerShape(8.dp)).padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    LuxuryDialKnob("LOUDNESS", p.amount, 0f..1f, { onChange(p.copy(amount = it)) }, "${(p.amount * 100).toInt()}%", size = 36.dp, ringColor = Color(0xFFD97C16), darkText = true)
                    LuxuryDialKnob("PUNCH", punch, 0f..1f, { punch = it }, "${(punch * 100).toInt()}%", size = 36.dp, ringColor = Color(0xFFC5963E), darkText = true)
                    LuxuryDialKnob("LIMIT", limit, 0f..1f, { limit = it }, String.format("-%.1fdB", (1f - limit) * 6f), size = 36.dp, ringColor = Color(0xFFB33824), darkText = true)
                }

                // Concentric sonic boom rings
                Box(modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).border(1.2.dp, amber, RoundedCornerShape(8.dp))) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width * 0.36f, size.height * 0.52f)
                        drawRect(Brush.radialGradient(listOf(Color(0xFFFFB53B), Color(0xFF7D3708), Color(0xFF2B1203)), c, size.width * 0.8f))
                        for (ring in 1..6) {
                            val r = ring * (24f + p.amount * 26f)
                            drawCircle(Color(0xFFFFF0A8).copy(alpha = (0.75f - ring * 0.1f).coerceAtLeast(0.12f)), r, c, style = Stroke(3.2f))
                        }
                        // Megaphone cone silhouette
                        val mega = Path().apply { moveTo(c.x - 28f, c.y - 10f); lineTo(c.x + 20f, c.y - 26f); lineTo(c.x + 20f, c.y + 26f); lineTo(c.x - 28f, c.y + 10f); close() }
                        drawPath(mega, Color(0xFFFFE594))
                        drawPath(mega, Color(0xFF5A2A02), style = Stroke(2f))
                    }
                    val lufs = -22f + p.amount * 16f
                    Box(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xCC241002)).border(1.dp, amber, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 3.dp)) {
                        Text("INTEGRATED  ${String.format("%.1f", lufs)} LUFS", fontFamily = JetBrainsMonoFont, fontWeight = FontWeight.Bold, fontSize = 8.5.sp, color = Color(0xFFFFE7A0))
                    }
                }

                LuxuryVerticalMeterSlider(label = "LUFS", value = p.amount, valueRange = 0f..1f, onValueChange = { onChange(p.copy(amount = it)) }, accentColor = amber, darkText = false, meterLevel = outLevel)
            }

            Row(
                modifier = Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(7.dp)).background(Color(0xCC261204)).border(1.dp, amber.copy(alpha = 0.6f), RoundedCornerShape(7.dp)).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Loud Vocal", "Bongo Loud", "Gospel Loud", "Trap Loud").forEachIndexed { idx, lbl ->
                    LuxuryTogglePill(lbl, selPreset == idx, { selPreset = idx; onChange(p.copy(amount = listOf(0.72f, 0.64f, 0.68f, 0.90f)[idx])) }, activeBrush = Brush.horizontalGradient(listOf(Color(0xFFFFD86B), amber)))
                }
            }
        }
        }
    }
}

// 7. GRAND BASSY — Deep electric cobalt-blue & gold subwoofer cone
@Composable
fun GrandBassyLuxuryFaceplate(
    p: ThreeBandEqParams,
    outLevel: Float,
    onChange: (ThreeBandEqParams) -> Unit
) {
    var selPreset by remember { mutableIntStateOf(0) }
    val cobalt = Color(0xFF3396FF)
    val gold = Color(0xFFFFC95C)
    val presets = remember {
        listOf(
            EmeraldPresetItem("Deep Bass", "Heavy • Warm • Round"),
            EmeraldPresetItem("Subwoofer", "Massive • Low • Clean"),
            EmeraldPresetItem("Kick Boost", "Punchy • Tight • Bold"),
            EmeraldPresetItem("Sub Drop", "Shake • Chest • Epic")
        )
    }

    Row(
        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(Color.Transparent).border(1.2.dp, GoldBorderBrush, RoundedCornerShape(8.dp))
    ) {
        EmeraldPluginSidebar(
            brandTitle = "GRAND BASSY",
            brandSubtitle = "SUB • PUNCH • WEIGHT",
            presets = presets,
            selectedPresetIndex = selPreset,
            onSelectPreset = { i ->
                selPreset = i
                onChange(when (i) { 0 -> p.copy(enabled = true, lowGainDb = 6.5f, midGainDb = -1.5f, highGainDb = 1.0f); 1 -> p.copy(enabled = true, lowGainDb = 9.0f, midGainDb = -2.5f, highGainDb = 0.0f); 2 -> p.copy(enabled = true, lowGainDb = 5.0f, midFreqHz = 320f, midGainDb = 2.0f); else -> p.copy(enabled = true, lowGainDb = 11.0f, midGainDb = -3.0f, highGainDb = -1.0f) })
            },
            modifier = Modifier.width(128.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandBassyLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight().background(Brush.verticalGradient(listOf(Color(0xFF061633), Color(0xFF0A2457), Color(0xFF040E21)))).padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("GRAND BASSY", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = gold, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, activeBrush = Brush.horizontalGradient(listOf(cobalt, gold)))
                    EmeraldHorizontalMeter(level = outLevel, label = "OUTPUT")
                }
            }

            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(
                    modifier = Modifier.width(126.dp).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(IvoryFaceplateBrush).border(1.dp, cobalt.copy(alpha = 0.7f), RoundedCornerShape(8.dp)).padding(4.dp),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        LuxuryDialKnob("BASS BOOST", p.lowGainDb, -12f..15f, { onChange(p.copy(lowGainDb = it)) }, String.format("%+.1fdB", p.lowGainDb), size = 34.dp, ringColor = cobalt, darkText = true)
                        LuxuryDialKnob("MID FREQ", p.midFreqHz, 250f..4000f, { onChange(p.copy(midFreqHz = it)) }, "${p.midFreqHz.toInt()}Hz", size = 34.dp, ringColor = cobalt, darkText = true)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        LuxuryDialKnob("MID", p.midGainDb, -12f..12f, { onChange(p.copy(midGainDb = it)) }, String.format("%+.1fdB", p.midGainDb), size = 34.dp, ringColor = gold, darkText = true)
                        LuxuryDialKnob("HIGH", p.highGainDb, -12f..12f, { onChange(p.copy(highGainDb = it)) }, String.format("%+.1fdB", p.highGainDb), size = 34.dp, ringColor = gold, darkText = true)
                    }
                }

                // Glowing cobalt-blue & gold subwoofer cone blasting ripples
                Box(modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).border(1.2.dp, cobalt, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = center
                        val boost = ((p.lowGainDb + 12f) / 27f).coerceIn(0f, 1f)
                        drawRect(Brush.radialGradient(listOf(Color(0xFF13489C), Color(0xFF040D22)), c, size.maxDimension * 0.7f))
                        // Bass ripple rings
                        for (i in 1..4) {
                            val r = size.minDimension * (0.28f + i * 0.08f) + boost * 8f * outLevel
                            drawCircle((if (i % 2 == 0) cobalt else gold).copy(alpha = 0.55f - i * 0.1f), r, c, style = Stroke(2.4f))
                        }
                        // Subwoofer cone surround & dome
                        val outerR = size.minDimension * 0.36f
                        drawCircle(Brush.radialGradient(listOf(Color(0xFF08142E), Color(0xFF1D3E78), Color(0xFF060E1F)), c, outerR), outerR, c)
                        drawCircle(gold, outerR, c, style = Stroke(3.2f))
                        drawCircle(Brush.radialGradient(listOf(cobalt, Color(0xFF081A3D)), c, outerR * 0.42f), outerR * 0.42f, c)
                        drawCircle(Color.White.copy(alpha = 0.65f), outerR * 0.14f, Offset(c.x - outerR * 0.1f, c.y - outerR * 0.1f))
                    }
                }

                Column(
                    modifier = Modifier.width(126.dp).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(IvoryFaceplateBrush).border(1.dp, gold.copy(alpha = 0.8f), RoundedCornerShape(8.dp)).padding(6.dp),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Text("SUB BOOST  ${String.format("%+.1fdB", p.lowGainDb)}", fontFamily = SpaceGroteskFont, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0D2854))
                    GoldHorizontalSlider(p.lowGainDb, -12f..15f, { onChange(p.copy(lowGainDb = it)) }, activeColor = cobalt, height = 18.dp)
                    Text("WEIGHT  ${String.format("%+.1fdB", p.midGainDb)}", fontFamily = SpaceGroteskFont, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0D2854))
                    GoldHorizontalSlider(p.midGainDb, -12f..12f, { onChange(p.copy(midGainDb = it)) }, activeColor = gold, height = 18.dp)
                    Text("PRESENCE  ${String.format("%+.1fdB", p.highGainDb)}", fontFamily = SpaceGroteskFont, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0D2854))
                    GoldHorizontalSlider(p.highGainDb, -12f..12f, { onChange(p.copy(highGainDb = it)) }, activeColor = cobalt, height = 18.dp)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(7.dp)).background(Color(0xCC061633)).border(1.dp, cobalt.copy(alpha = 0.6f), RoundedCornerShape(7.dp)).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Deep Bass", "Subwoofer", "Kick Boost", "Sub Drop").forEachIndexed { idx, lbl ->
                    LuxuryTogglePill(lbl, selPreset == idx, { selPreset = idx }, activeBrush = Brush.horizontalGradient(listOf(cobalt, gold)))
                }
            }
        }
        }
    }
}
