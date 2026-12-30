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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.*
import com.example.ui.theme.JetBrainsMonoFont
import kotlin.math.*

// ============================================================================
// 1. WAVES ONEKNOB SERIES — Walnut Wood Cheeks + Dark Steel + Giant Glowing Dial
// ============================================================================
@Composable
fun OneKnobWoodFaceplate(
    name: String,
    emblem: String,
    accent: Color,
    enabled: Boolean,
    amount: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onAmount: (Float) -> Unit
) {
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = name,
            brandSubtitle = "ONEKNOB SERIES",
            presets = listOf(
                EmeraldPresetItem("Subtle 25%", "Gentle polish"),
                EmeraldPresetItem("Sweet 55%", "Studio balanced"),
                EmeraldPresetItem("Full 85%", "Bold impact")
            ),
            selectedPresetIndex = 1,
            onSelectPreset = { i -> onAmount(when (i) { 0 -> 0.25f; 1 -> 0.55f; else -> 0.85f }) },
            modifier = Modifier.width(96.dp)
        )

        CompactPluginChrome(
            pluginName = "OneKnob $name",
            badge = "${(amount * 100).toInt()}%",
            chassisBrush = Brush.verticalGradient(listOf(Color(0xFF282B2E), Color(0xFF17191B))),
            borderColor = Color(0xFF5D4632),
            accent = accent,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            titleBarColor = Color(0xFF161310),
            modifier = Modifier.weight(1f)
        ) {
            WoodCheekFrame(cheekWidth = 22.dp, modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp))) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0xFF34383D), Color(0xFF1E2023), Color(0xFF111214))
                            )
                        )
                        .border(1.dp, Color(0xFF3B3F44))
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    // Left brand mark
                    Column(
                        modifier = Modifier.align(Alignment.CenterStart),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            "oneknob",
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Light,
                            fontSize = 18.sp,
                            letterSpacing = 1.sp,
                            color = Color(0xFFDDE3EA)
                        )
                        Text(
                            name.uppercase(),
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            letterSpacing = 1.6.sp,
                            color = accent
                        )
                        Text(
                            if (enabled) "ACTIVE" else "BYPASSED",
                            fontFamily = JetBrainsMonoFont,
                            fontSize = 7.5.sp,
                            color = if (enabled) Color(0xFF77D94C) else Color(0xFF8C949C)
                        )
                    }

                    // Center giant wood-framed OneKnob wheel
                    GiantOneKnobDial(
                        value = amount,
                        onValueChange = onAmount,
                        accent = accent,
                        centerBadge = emblem,
                        size = 168.dp,
                        modifier = Modifier.align(Alignment.Center)
                    )

                    // Right numeric LED & vertical peak bar
                    Row(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BigDigitalLedWindow(
                            label = "DRIVE",
                            valueText = String.format("%.1f", amount * 10f),
                            unit = "/10",
                            valueColor = accent,
                            modifier = Modifier.width(96.dp)
                        )
                        Box(
                            modifier = Modifier
                                .width(14.dp)
                                .height(110.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFF0A0C0E))
                                .border(0.8.dp, Color(0xFF3E454C), RoundedCornerShape(3.dp))
                                .padding(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(outLevel.coerceIn(0.05f, 1f))
                                    .align(Alignment.BottomCenter)
                                    .background(Brush.verticalGradient(listOf(Color(0xFFFF453A), accent, Color(0xFF77D94C))))
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 2. ORANGE ANALOG VU COMPRESSOR — Exact match from Image 3 center-right!
//    Bold burnt-orange steel chassis, backlit cream VU meter, black bakelite knobs
// ============================================================================
@Composable
fun OrangeVuCompressorFaceplate(
    title: String,
    enabled: Boolean,
    thresholdDb: Float,
    ratio: Float,
    attackMs: Float,
    releaseMs: Float,
    makeupDb: Float,
    grDb: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onThreshold: (Float) -> Unit,
    onRatio: (Float) -> Unit,
    onAttack: (Float) -> Unit,
    onRelease: (Float) -> Unit,
    onMakeup: (Float) -> Unit
) {
    val darkInk = Color(0xFF1F1206)
    val cream = Color(0xFFFFF4DE)

    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = title,
            brandSubtitle = "ANALOG VU COMP",
            presets = listOf(
                EmeraldPresetItem("Lead Vocal", "Warm 4:1"),
                EmeraldPresetItem("Drum Smash", "Heavy 8:1"),
                EmeraldPresetItem("Opto Glue", "Gentle 2.5:1")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { onThreshold(-18f); onRatio(4f); onAttack(12f); onRelease(120f); onMakeup(3.5f) }
                    1 -> { onThreshold(-24f); onRatio(8f); onAttack(3f); onRelease(85f); onMakeup(6f) }
                    else -> { onThreshold(-14f); onRatio(2.5f); onAttack(25f); onRelease(220f); onMakeup(2f) }
                }
            },
            modifier = Modifier.width(96.dp)
        )

        CompactPluginChrome(
            pluginName = title,
            badge = "OPTICAL VU",
            chassisBrush = Brush.verticalGradient(listOf(Color(0xFFE07A1C), Color(0xFFC25E0E), Color(0xFF8C3E05))),
            borderColor = Color(0xFFFFB25E),
            accent = cream,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            titleBarColor = Color(0xFF2B1606),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // LEFT bank: THRESH + ATTACK
                Column(
                    modifier = Modifier.weight(0.9f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BakeliteKnob("THRESHOLD", thresholdDb, -48f..0f, onThreshold, "${thresholdDb.toInt()} dB", size = 58.dp, labelColor = darkInk, accentRing = cream)
                    BakeliteKnob("ATTACK", attackMs, 0.5f..120f, onAttack, "${attackMs.toInt()} ms", size = 46.dp, labelColor = darkInk, accentRing = cream)
                }

                // CENTER: Big Warm Backlit VU Meter + Giant RATIO/COMP dial underneath
                Column(
                    modifier = Modifier.weight(1.35f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    WarmVuMeter(
                        level = outLevel,
                        grDb = grDb,
                        label = "COMP  GR -${String.format("%.1f", abs(grDb))}dB",
                        showReduction = true,
                        modifier = Modifier.fillMaxWidth().height(98.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF261306))
                            .border(1.dp, Color(0xFF6B360E), RoundedCornerShape(4.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ANALOG VCA • ${String.format("%.1f", ratio)}:1", fontFamily = JetBrainsMonoFont, fontWeight = FontWeight.Bold, fontSize = 8.sp, color = cream)
                        BakeliteKnob("", ratio, 1f..20f, onRatio, "", size = 34.dp, labelColor = cream, accentRing = Color(0xFFFFB25E))
                        Text("MAKEUP +${String.format("%.1f", makeupDb)}", fontFamily = JetBrainsMonoFont, fontWeight = FontWeight.Bold, fontSize = 8.sp, color = Color(0xFFFFC15E))
                    }
                }

                // RIGHT bank: OUTPUT GAIN + RELEASE
                Column(
                    modifier = Modifier.weight(0.9f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BakeliteKnob("OUTPUT", makeupDb, 0f..18f, onMakeup, "+${String.format("%.1f", makeupDb)} dB", size = 58.dp, labelColor = darkInk, accentRing = cream)
                    BakeliteKnob("RELEASE", releaseMs, 10f..600f, onRelease, "${releaseMs.toInt()} ms", size = 46.dp, labelColor = darkInk, accentRing = cream)
                }
            }
        }
    }
}

// ============================================================================
// 3. CREAM / OLIVE VINTAGE VU COMPRESSOR — Exact match from Image 2 & 3!
// ============================================================================
@Composable
fun CreamVintageCompressorFaceplate(
    title: String,
    enabled: Boolean,
    thresholdDb: Float,
    ratio: Float,
    attackMs: Float,
    releaseMs: Float,
    makeupDb: Float,
    grDb: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onThreshold: (Float) -> Unit,
    onRatio: (Float) -> Unit,
    onAttack: (Float) -> Unit,
    onRelease: (Float) -> Unit,
    onMakeup: (Float) -> Unit
) {
    val ink = Color(0xFF1A1E18)
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = title,
            brandSubtitle = "OLIVE CLASSIC VU",
            presets = listOf(
                EmeraldPresetItem("Smooth Level", "Gentle 3:1"),
                EmeraldPresetItem("Broadcast", "Tight 6:1"),
                EmeraldPresetItem("Warm Bus", "Slow 2:1")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { onThreshold(-16f); onRatio(3f); onAttack(15f); onRelease(150f); onMakeup(2.5f) }
                    1 -> { onThreshold(-22f); onRatio(6f); onAttack(5f); onRelease(95f); onMakeup(5f) }
                    else -> { onThreshold(-12f); onRatio(2f); onAttack(30f); onRelease(260f); onMakeup(1.5f) }
                }
            },
            modifier = Modifier.width(96.dp)
        )

        CompactPluginChrome(
            pluginName = title,
            badge = "TUBE OPTO",
            chassisBrush = Brush.verticalGradient(listOf(Color(0xFF8B8E72), Color(0xFF6B6E54), Color(0xFF4F523E))),
            borderColor = Color(0xFFC2C4AB),
            accent = Color(0xFFF5D882),
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            titleBarColor = Color(0xFF2B2D22),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1.25f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally) {
                    WarmVuMeter(outLevel, grDb, "GAIN REDUCTION", modifier = Modifier.fillMaxWidth().height(112.dp))
                    Text(
                        "GR -${String.format("%.1f", abs(grDb))} dB  •  RATIO ${String.format("%.1f", ratio)}:1",
                        fontFamily = JetBrainsMonoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        color = ink
                    )
                }
                Column(modifier = Modifier.weight(1.35f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceEvenly) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        BakeliteKnob("THRESHOLD", thresholdDb, -48f..0f, onThreshold, "${thresholdDb.toInt()} dB", size = 50.dp, labelColor = ink)
                        BakeliteKnob("RATIO", ratio, 1f..20f, onRatio, "${String.format("%.1f", ratio)}:1", size = 50.dp, labelColor = ink)
                        BakeliteKnob("MAKEUP", makeupDb, 0f..18f, onMakeup, "+${String.format("%.1f", makeupDb)}", size = 50.dp, labelColor = ink)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        BakeliteKnob("ATTACK", attackMs, 0.5f..120f, onAttack, "${attackMs.toInt()} ms", size = 44.dp, labelColor = ink)
                        BakeliteKnob("RELEASE", releaseMs, 10f..600f, onRelease, "${releaseMs.toInt()} ms", size = 44.dp, labelColor = ink)
                    }
                }
            }
        }
    }
}

// ============================================================================
// 4. WAVES SILVER RACK EQ — Brushed Silver Frame + Navy Graph + Thin Faders
//    (Exact match from Image 3 left/middle silver EQ units!)
// ============================================================================
@Composable
fun WavesSilverRackEqFaceplate(
    title: String,
    enabled: Boolean,
    bandGains: List<Float>,
    bandLabels: List<String>,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onBandGainChange: (Int, Float) -> Unit
) {
    val navy = Color(0xFF0A1F38)
    val yellow = Color(0xFFFFD84D)
    val darkText = Color(0xFF1F2730)

    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = title,
            brandSubtitle = "SILVER RACK EQ",
            presets = listOf(
                EmeraldPresetItem("Flat", "0 dB"),
                EmeraldPresetItem("Air Vocal", "Silky shine"),
                EmeraldPresetItem("Warm Analog", "Punch low-mid")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                bandGains.indices.forEach { idx ->
                    val g = when (i) {
                        0 -> 0f
                        1 -> if (idx == 0) -2.5f else if (idx == bandGains.lastIndex) 4f else 1f
                        else -> if (idx <= 1) 2.5f else -0.5f
                    }
                    onBandGainChange(idx, g)
                }
            },
            modifier = Modifier.width(96.dp)
        )

        CompactPluginChrome(
            pluginName = title,
            badge = "${bandGains.size}-BAND",
            chassisBrush = Brush.verticalGradient(listOf(Color(0xFFD6DCE2), Color(0xFFB3BDC7), Color(0xFF939FA9))),
            borderColor = Color(0xFFFFFFFF),
            accent = Color(0xFFFF9838),
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            titleBarColor = Color(0xFF283440),
            modifier = Modifier.weight(1f)
        ) {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // LEFT: Deep navy-blue Waves-style graph screen
                Box(
                    modifier = Modifier
                        .weight(1.25f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(navy)
                        .border(1.4.dp, Color(0xFF566778), RoundedCornerShape(3.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                        val w = size.width; val h = size.height; val midY = h / 2f
                        for (c in 1..6) drawLine(Color(0xFF1F3C5E), Offset(c * w / 7f, 0f), Offset(c * w / 7f, h), 1f)
                        for (r in 1..4) drawLine(if (r == 2) Color(0xFF3E6A99) else Color(0xFF1F3C5E), Offset(0f, r * h / 5f), Offset(w, r * h / 5f), 1f)
                        val pts = bandGains.indices.map { i ->
                            val x = (i + 0.5f) / bandGains.size * w
                            Offset(x, midY - (bandGains[i].coerceIn(-12f, 12f) / 12f) * h * 0.42f)
                        }
                        val fill = Path().apply {
                            moveTo(0f, midY)
                            pts.forEach { lineTo(it.x, it.y) }
                            lineTo(w, midY); close()
                        }
                        drawPath(fill, Color(0x33FFD84D))
                        val line = Path().apply {
                            moveTo(0f, pts.firstOrNull()?.y ?: midY)
                            pts.forEach { lineTo(it.x, it.y) }
                            lineTo(w, pts.lastOrNull()?.y ?: midY)
                        }
                        drawPath(line, yellow, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
                        pts.forEach { pt -> drawCircle(Color(0xFFFF8F2B), 4.5.dp.toPx(), pt) }
                    }
                }

                // RIGHT: Thin vertical aluminum/orange sliders
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0x332A333C))
                        .border(0.8.dp, Color(0xFF7B8894), RoundedCornerShape(3.dp))
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    bandGains.forEachIndexed { idx, g ->
                        VintageVerticalSlider(
                            label = bandLabels.getOrElse(idx) { "B${idx + 1}" },
                            value = g,
                            valueRange = -12f..12f,
                            onValueChange = { onBandGainChange(idx, it) },
                            displayValue = String.format("%+.1f", g),
                            accent = if (idx % 2 == 0) Color(0xFFFF8F2B) else Color(0xFF39C5E8),
                            labelColor = darkText,
                            trackBg = Color(0xFF2B3540),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 5. iZOTOPE VINYL — Clean Brushed White Aluminum + 3 Mechanical Vertical Sliders
//    (Exact match from Image 2 center!)
// ============================================================================
@Composable
fun IzotopeVinylFaceplate(
    enabled: Boolean,
    warmth: Float,
    wowFlutter: Float,
    drive: Float,
    hiss: Float,
    mix: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onWarmth: (Float) -> Unit,
    onWow: (Float) -> Unit,
    onDrive: (Float) -> Unit,
    onHiss: (Float) -> Unit,
    onMix: (Float) -> Unit
) {
    var rpm by remember { mutableIntStateOf(33) }
    val ink = Color(0xFF202428)

    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = "Vinyl Lo-Fi",
            brandSubtitle = "RETRO TURNTABLE",
            presets = listOf(
                EmeraldPresetItem("1960s Warm", "Soft crackle"),
                EmeraldPresetItem("1930s Radio", "Dusty horn"),
                EmeraldPresetItem("Modern Tape", "Subtle glue")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { rpm = 33; onWarmth(0.65f); onWow(0.32f); onHiss(0.20f) }
                    1 -> { rpm = 78; onWarmth(0.90f); onWow(0.55f); onHiss(0.45f) }
                    else -> { rpm = 45; onWarmth(0.35f); onWow(0.14f); onHiss(0.05f) }
                }
            },
            modifier = Modifier.width(96.dp)
        )

        CompactPluginChrome(
            pluginName = "Vinyl Retro",
            badge = "$rpm RPM",
            chassisBrush = Brush.verticalGradient(listOf(Color(0xFFEBECEE), Color(0xFFD5D7DA), Color(0xFFC0C3C7))),
            borderColor = Color(0xFFFFFFFF),
            accent = Color(0xFF2E3236),
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            titleBarColor = Color(0xFF292C30),
            headerControls = {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    listOf(33, 45, 78).forEach { r ->
                        FlChipButton("$r", rpm == r, Color(0xFFFF8F2B)) { rpm = r }
                    }
                }
            },
            modifier = Modifier.weight(1f)
        ) {
            Row(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                // LEFT: Iconic bold vertical VINYL typography + spinning disc emblem
                Column(
                    modifier = Modifier.weight(0.9f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Canvas(modifier = Modifier.size(92.dp)) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension * 0.48f
                        drawCircle(Color(0xFF191B1E), r, c)
                        for (g in 1..6) drawCircle(Color(0xFF2F3438), r * (0.35f + g * 0.09f), c, style = Stroke(1f))
                        drawCircle(Color(0xFFD96E18), r * 0.28f, c)
                        drawCircle(Color(0xFFEBECEE), r * 0.08f, c)
                    }
                    Text("vinyl", fontFamily = FontFamily.Serif, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, letterSpacing = 2.sp, color = ink)
                }

                // RIGHT: 5 clean mechanical white-panel sliders
                Row(modifier = Modifier.weight(1.6f).fillMaxHeight(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    VintageVerticalSlider("DUST", hiss, 0f..1f, onHiss, "${(hiss * 100).toInt()}%", Color(0xFFD96E18), ink, Color(0xFF8B9096), Modifier.weight(1f))
                    VintageVerticalSlider("WARP", wowFlutter, 0f..1f, onWow, "${(wowFlutter * 100).toInt()}%", Color(0xFF1F2326), ink, Color(0xFF8B9096), Modifier.weight(1f))
                    VintageVerticalSlider("WARM", warmth, 0f..1f, onWarmth, "${(warmth * 100).toInt()}%", Color(0xFFD96E18), ink, Color(0xFF8B9096), Modifier.weight(1f))
                    VintageVerticalSlider("DRIVE", drive, 0f..1f, onDrive, "${(drive * 100).toInt()}%", Color(0xFFD92D20), ink, Color(0xFF8B9096), Modifier.weight(1f))
                    VintageVerticalSlider("MIX", mix, 0f..1f, onMix, "${(mix * 100).toInt()}%", Color(0xFF2E7D32), ink, Color(0xFF8B9096), Modifier.weight(1f))
                }
            }
        }
    }
}

// ============================================================================
// 6. TAL-CHORUS-LX — Exact match from Image 2 top-right!
//    Royal cobalt blue & matte black panel, chunky black knobs, yellow switches
// ============================================================================
@Composable
fun TalBlueChorusFaceplate(
    title: String,
    enabled: Boolean,
    rateHz: Float,
    depth: Float,
    mix: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onRate: (Float) -> Unit,
    onDepth: (Float) -> Unit,
    onMix: (Float) -> Unit
) {
    var modeI by remember { mutableStateOf(true) }
    var modeII by remember { mutableStateOf(false) }

    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = title,
            brandSubtitle = "ANALOG CHORUS",
            presets = listOf(
                EmeraldPresetItem("Chorus I", "Classic Juno"),
                EmeraldPresetItem("Chorus II", "Wide shimmer"),
                EmeraldPresetItem("I + II Ensemble", "Lush stereo")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { modeI = true; modeII = false; onRate(0.55f); onDepth(0.52f); onMix(0.45f) }
                    1 -> { modeI = false; modeII = true; onRate(0.85f); onDepth(0.75f); onMix(0.55f) }
                    else -> { modeI = true; modeII = true; onRate(1.1f); onDepth(0.88f); onMix(0.68f) }
                }
            },
            modifier = Modifier.width(96.dp)
        )

        CompactPluginChrome(
            pluginName = title,
            badge = "JUNO-60",
            chassisBrush = Brush.verticalGradient(listOf(Color(0xFF14171A), Color(0xFF0D0F12))),
            borderColor = Color(0xFF2875C7),
            accent = Color(0xFF39A0FF),
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            titleBarColor = Color(0xFF0B0E12),
            modifier = Modifier.weight(1f)
        ) {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // LEFT black silkscreen strip: DRY/WET + RATE
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(Color(0xFF16191D)).border(1.dp, Color(0xFF2E343B), RoundedCornerShape(4.dp)).padding(8.dp),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("DRY / WET", fontWeight = FontWeight.Black, fontSize = 9.sp, letterSpacing = 1.sp, color = Color.White)
                    BakeliteKnob("MIX", mix, 0f..1f, onMix, "${(mix * 100).toInt()}%", size = 56.dp, labelColor = Color.White, accentRing = Color(0xFF39A0FF))
                    BakeliteKnob("RATE", rateHz, 0.1f..5f, onRate, "${String.format("%.2f", rateHz)}Hz", size = 46.dp, labelColor = Color.White, accentRing = Color(0xFFFFD84D))
                }

                // RIGHT iconic ROYAL BLUE Juno panel with yellow I / II buttons!
                Column(
                    modifier = Modifier.weight(1.5f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(Color(0xFF0D62B8)).border(1.2.dp, Color(0xFF56A8FF), RoundedCornerShape(4.dp)).padding(10.dp),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("CHORUS-LX", fontWeight = FontWeight.Black, fontSize = 16.sp, letterSpacing = 2.sp, color = Color.White)
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(if (modeI) Color(0xFFFFE042) else Color(0xFF082E57)))
                            Box(
                                modifier = Modifier.size(48.dp, 38.dp).clip(RoundedCornerShape(4.dp))
                                    .background(if (modeI) Color(0xFFFFD842) else Color(0xFFC4A022))
                                    .border(1.4.dp, Color(0xFF211B05), RoundedCornerShape(4.dp))
                                    .clickable { modeI = !modeI },
                                contentAlignment = Alignment.Center
                            ) { Text("I", fontWeight = FontWeight.Black, fontSize = 16.sp, color = Color(0xFF1A1606)) }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(if (modeII) Color(0xFFFFE042) else Color(0xFF082E57)))
                            Box(
                                modifier = Modifier.size(48.dp, 38.dp).clip(RoundedCornerShape(4.dp))
                                    .background(if (modeII) Color(0xFFFFD842) else Color(0xFFC4A022))
                                    .border(1.4.dp, Color(0xFF211B05), RoundedCornerShape(4.dp))
                                    .clickable { modeII = !modeII },
                                contentAlignment = Alignment.Center
                            ) { Text("II", fontWeight = FontWeight.Black, fontSize = 16.sp, color = Color(0xFF1A1606)) }
                        }
                        BakeliteKnob("DEPTH", depth, 0f..1f, onDepth, "${(depth * 100).toInt()}%", size = 56.dp, labelColor = Color.White, accentRing = Color(0xFFFFE042))
                    }
                }
            }
        }
    }
}

// ============================================================================
// 7. HARDCORE 5-PEDAL STOMPBOARD + BRASS AMP HEAD — Exact match from Image 1 & 3!
// ============================================================================
@Composable
fun StompboxPedalboardFaceplate(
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
    val pedals = listOf(
        Triple("DIST", Color(0xFFB33939), gain) to onGain,
        Triple("BASS", Color(0xFF2C7A4B), bass) to onBass,
        Triple("EQ", Color(0xFFD98A1C), mid) to onMid,
        Triple("TREB", Color(0xFF6B3FA0), treble) to onTreble,
        Triple("CAB", Color(0xFF2B6CB0), cabinet) to onCabinet
    )

    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = "Hardcore",
            brandSubtitle = "PEDALBOARD & AMP",
            presets = listOf(
                EmeraldPresetItem("Rock Stack", "Crunch + 4x12"),
                EmeraldPresetItem("Metal Lead", "High gain"),
                EmeraldPresetItem("Clean Blues", "Warm tube")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { onGain(0.62f); onBass(0.58f); onMid(0.55f); onTreble(0.65f); onCabinet(0.78f) }
                    1 -> { onGain(0.90f); onBass(0.72f); onMid(0.38f); onTreble(0.80f); onCabinet(0.85f) }
                    else -> { onGain(0.28f); onBass(0.55f); onMid(0.58f); onTreble(0.52f); onCabinet(0.60f) }
                }
            },
            modifier = Modifier.width(96.dp)
        )

        CompactPluginChrome(
            pluginName = "Hardcore Pedalboard & Amp",
            badge = "5 PEDALS + CAB",
            chassisBrush = Brush.verticalGradient(listOf(Color(0xFF211E19), Color(0xFF12100D))),
            borderColor = brass,
            accent = brass,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            titleBarColor = Color(0xFF14110C),
            modifier = Modifier.weight(1f)
        ) {
            // Top: 5 colorful mini stompboxes side-by-side!
            Row(
                modifier = Modifier.fillMaxWidth().weight(1.35f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                pedals.forEach { (triple, setter) ->
                    val (lbl, col, v) = triple
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Brush.verticalGradient(listOf(col, col.copy(alpha = 0.72f))))
                            .border(1.3.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(if (enabled && v > 0.1f) Color(0xFFFF3B30) else Color(0xFF241010)))
                        Text(lbl, fontWeight = FontWeight.Black, fontSize = 8.5.sp, color = Color.White, letterSpacing = 0.8.sp)
                        BakeliteKnob("", v, 0f..1f, setter, "${(v * 100).toInt()}%", size = 44.dp, labelColor = Color.White, accentRing = Color.White)
                        // Metal footswitch button at bottom
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Brush.radialGradient(listOf(Color(0xFFE6ECEF), Color(0xFF6B737A))))
                                .border(1.5.dp, Color(0xFF202428), CircleShape)
                                .clickable { setter(if (v > 0.2f) 0.0f else 0.65f) }
                        )
                    }
                }
            }

            // Bottom: Brushed brass amp head master strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFD6B263), Color(0xFF9E7B33))))
                    .border(1.dp, Color(0xFFFFE5A6), RoundedCornerShape(4.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(if (enabled) Color(0xFFFF3B30) else Color(0xFF421210)))
                    Text("HARDCORE AMP HEAD", fontWeight = FontWeight.Black, fontSize = 11.sp, letterSpacing = 1.6.sp, color = Color(0xFF1F160A))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("MIX ${(mix * 100).toInt()}%", fontFamily = JetBrainsMonoFont, fontWeight = FontWeight.Bold, fontSize = 8.5.sp, color = Color(0xFF1F160A))
                    BakeliteKnob("", mix, 0f..1f, onMix, "", size = 34.dp, labelColor = Color(0xFF1F160A))
                }
            }
        }
    }
}

// ============================================================================
// 8. WAVES WLM LOUDNESS LIMITER — Huge Red/White Digital Numbers (Image 3 top!)
// ============================================================================
@Composable
fun WavesWlmMeterFaceplate(
    title: String,
    enabled: Boolean,
    gainDb: Float,
    ceilingDb: Float,
    releaseMs: Float,
    grDb: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onGain: (Float) -> Unit,
    onCeiling: (Float) -> Unit,
    onRelease: (Float) -> Unit
) {
    val lufsEst = (-24f + outLevel * 18f + gainDb * 0.45f).coerceIn(-48f, -1f)
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = title,
            brandSubtitle = "TRUE PEAK / LUFS",
            presets = listOf(
                EmeraldPresetItem("Stream -14", "Safe master"),
                EmeraldPresetItem("Club Hot", "Loud -7 LUFS"),
                EmeraldPresetItem("Broadcast", "Tight peak")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { onGain(3f); onCeiling(-1.0f); onRelease(130f) }
                    1 -> { onGain(9f); onCeiling(-0.2f); onRelease(65f) }
                    else -> { onGain(5f); onCeiling(-0.5f); onRelease(100f) }
                }
            },
            modifier = Modifier.width(96.dp)
        )

        CompactPluginChrome(
            pluginName = title,
            badge = "TRUE PEAK LIMITER",
            chassisBrush = Brush.verticalGradient(listOf(Color(0xFF282C30), Color(0xFF141719))),
            borderColor = Color(0xFF566069),
            accent = Color(0xFFFF5252),
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            titleBarColor = Color(0xFF111417),
            modifier = Modifier.weight(1f)
        ) {
            // HUGE bold WLM-style digital readout windows
            Row(modifier = Modifier.fillMaxWidth().height(74.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BigDigitalLedWindow("SHORT TERM", String.format("%.1f", lufsEst), "LUFS", Color(0xFFFF453A), Modifier.weight(1f).fillMaxHeight())
                BigDigitalLedWindow("CEILING", String.format("%.1f", ceilingDb), "dBTP", Color.White, Modifier.weight(1f).fillMaxHeight())
                BigDigitalLedWindow("GAIN RED", "-${String.format("%.1f", abs(grDb))}", "dB", Color(0xFFFFB23F), Modifier.weight(1f).fillMaxHeight())
            }

            // Wide multi-color loudness LED strip
            Box(
                modifier = Modifier.fillMaxWidth().height(20.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF0A0D0F)).border(1.dp, Color(0xFF3E464E), RoundedCornerShape(3.dp)).padding(3.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxHeight().fillMaxWidth((outLevel * 0.7f + gainDb / 36f).coerceIn(0.05f, 1f))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF2E7D32), Color(0xFF77D94C), Color(0xFFFFD84D), Color(0xFFFF453A))))
                )
            }

            // Bottom 3 chunky black controls
            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                BakeliteKnob("INPUT GAIN", gainDb, 0f..18f, onGain, "+${String.format("%.1f", gainDb)} dB", size = 50.dp, labelColor = Color(0xFFDDE3EA), accentRing = Color(0xFF77D94C))
                BakeliteKnob("CEILING", ceilingDb, -12f..0f, onCeiling, "${String.format("%.1f", ceilingDb)} dB", size = 50.dp, labelColor = Color(0xFFDDE3EA), accentRing = Color(0xFFFF453A))
                BakeliteKnob("RELEASE", releaseMs, 10f..500f, onRelease, "${releaseMs.toInt()} ms", size = 50.dp, labelColor = Color(0xFFDDE3EA), accentRing = Color(0xFFFFB23F))
            }
        }
    }
}

// ============================================================================
// 9. VINTAGE CREAM CHORUS / PHASER — Walnut Wood Cheeks + Retro Cream Faceplate
//    (Exact match from Image 1 S-tier Vintage Chorus / Vintage Phaser!)
// ============================================================================
@Composable
fun VintageCreamModFaceplate(
    title: String,
    badge: String,
    accent: Color,
    enabled: Boolean,
    rateHz: Float,
    depth: Float,
    feedback: Float,
    mix: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onRate: (Float) -> Unit,
    onDepth: (Float) -> Unit,
    onFeedback: (Float) -> Unit,
    onMix: (Float) -> Unit
) {
    val ink = Color(0xFF261C12)
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = title,
            brandSubtitle = badge,
            presets = listOf(
                EmeraldPresetItem("Analog Warm", "Slow sweep"),
                EmeraldPresetItem("Jet Sweep", "High regen"),
                EmeraldPresetItem("Subtle Silk", "Air width")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { onRate(0.35f); onDepth(0.55f); onFeedback(0.35f); onMix(0.45f) }
                    1 -> { onRate(0.95f); onDepth(0.85f); onFeedback(0.75f); onMix(0.60f) }
                    else -> { onRate(0.22f); onDepth(0.35f); onFeedback(0.18f); onMix(0.30f) }
                }
            },
            modifier = Modifier.width(96.dp)
        )

        CompactPluginChrome(
            pluginName = title,
            badge = badge,
            chassisBrush = Brush.verticalGradient(listOf(Color(0xFFEDE4D2), Color(0xFFD8CCB4))),
            borderColor = Color(0xFF6B3C20),
            accent = accent,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            titleBarColor = Color(0xFF332014),
            modifier = Modifier.weight(1f)
        ) {
            WoodCheekFrame(cheekWidth = 18.dp, modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp))) {
                Column(
                    modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFF3ECE0), Color(0xFFDFD3BE)))).padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(title.uppercase(), fontWeight = FontWeight.Black, fontSize = 15.sp, letterSpacing = 1.6.sp, color = accent)
                        Box(Modifier.clip(RoundedCornerShape(3.dp)).background(accent).padding(horizontal = 8.dp, vertical = 2.dp)) {
                            Text(badge, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        BakeliteKnob("SPEED", rateHz, 0.05f..4f, onRate, "${String.format("%.2f", rateHz)}Hz", size = 56.dp, labelColor = ink, accentRing = accent)
                        BakeliteKnob("DEPTH", depth, 0f..1f, onDepth, "${(depth * 100).toInt()}%", size = 56.dp, labelColor = ink, accentRing = accent)
                        BakeliteKnob("FEEDBACK", feedback, 0f..0.92f, onFeedback, "${(feedback * 100).toInt()}%", size = 56.dp, labelColor = ink, accentRing = accent)
                        BakeliteKnob("MIX", mix, 0f..1f, onMix, "${(mix * 100).toInt()}%", size = 56.dp, labelColor = ink, accentRing = accent)
                    }
                }
            }
        }
    }
}
