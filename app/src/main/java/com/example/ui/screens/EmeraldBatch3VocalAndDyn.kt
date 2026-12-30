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

// 1. GRAND MULTIBAND COMPRESSOR — 4 tall glass columns (LOW/LOW-MID/HIGH-MID/HIGH) + crossover slider
@Composable
fun GrandMultibandCompLuxuryFaceplate(
    p: MultibandCompParams,
    mbGr: Triple<Float, Float, Float>,
    outLevel: Float,
    onChange: (MultibandCompParams) -> Unit
) {
    var selPreset by remember { mutableIntStateOf(0) }
    val presets = remember {
        listOf(
            EmeraldPresetItem("Balanced Master", "Even • Clean • Polished"),
            EmeraldPresetItem("Bongo Tight", "Tight • Groovy • Controlled"),
            EmeraldPresetItem("Gospel Smooth", "Smooth • Warm • Lifting"),
            EmeraldPresetItem("Trap Punch", "Punch • Hard • Driving")
        )
    }
    val lowCol = Color(0xFF39D98A)
    val lMidCol = Color(0xFFFFB84D)
    val hMidCol = Color(0xFFFF6B57)
    val highCol = Color(0xFF4FB3FF)

    Row(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Transparent)
            .border(1.2.dp, GoldBorderBrush, RoundedCornerShape(8.dp))
    ) {
        EmeraldPluginSidebar(
            brandTitle = "MULTIBAND",
            brandSubtitle = "CONTROL • CLARITY • PUNCH",
            presets = presets,
            selectedPresetIndex = selPreset,
            onSelectPreset = { i ->
                selPreset = i
                onChange(
                    when (i) {
                        0 -> p.copy(enabled = true, lowThreshDb = -18f, midThreshDb = -14.5f, highThreshDb = -16f, lowRatio = 2.5f, midRatio = 2.0f, highRatio = 2.0f)
                        1 -> p.copy(enabled = true, lowThreshDb = -21f, midThreshDb = -17f, highThreshDb = -19f, lowRatio = 3.5f, midRatio = 2.8f, highRatio = 2.5f)
                        2 -> p.copy(enabled = true, lowThreshDb = -16f, midThreshDb = -15f, highThreshDb = -14f, lowRatio = 2.0f, midRatio = 2.2f, highRatio = 1.8f)
                        else -> p.copy(enabled = true, lowThreshDb = -24f, midThreshDb = -19f, highThreshDb = -20f, lowRatio = 4.5f, midRatio = 3.2f, highRatio = 3.0f)
                    }
                )
            },
            modifier = Modifier.width(128.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandMultibandCompLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.verticalGradient(listOf(Color(0xFF0A2426), Color(0xFF0E1D2D), Color(0xFF08141E))))
                
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("GRAND MULTIBAND COMPRESSOR", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = AccentGoldBright, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) })
                    EmeraldHorizontalMeter(level = outLevel, label = "OUTPUT")
                }
            }

            // 4 Translucent glass band columns
            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                @Composable
                fun BandColumn(
                    title: String,
                    color: Color,
                    threshDb: Float,
                    ratio: Float,
                    gainDb: Float,
                    grDb: Float,
                    onThresh: (Float) -> Unit,
                    onRatio: (Float) -> Unit,
                    onGain: (Float) -> Unit,
                    modifier: Modifier
                ) {
                    Column(
                        modifier = modifier
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.verticalGradient(listOf(color.copy(alpha = 0.22f), Color(0xCC0D1B22))))
                            .border(1.dp, color.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 5.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(18.dp).clip(RoundedCornerShape(5.dp)).background(color.copy(alpha = 0.85f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(title, fontFamily = SpaceGroteskFont, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0A1412))
                        }
                        LuxuryDialKnob("THRESH", threshDb, -42f..0f, onThresh, "${String.format("%.1f", threshDb)}dB", size = 38.dp, ringColor = color)
                        LuxuryDialKnob("RATIO", ratio, 1f..12f, onRatio, String.format("%.1f:1", ratio), size = 30.dp, ringColor = color)
                        LuxuryDialKnob("GAIN", gainDb, -12f..12f, onGain, String.format("%+.1fdB", gainDb), size = 30.dp, ringColor = color)
                        // Vertical GR LED bar
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Canvas(modifier = Modifier.width(12.dp).height(28.dp)) {
                                val segs = 8
                                val gap = 1.6f
                                val sh = (size.height - gap * (segs - 1)) / segs
                                val lit = ((abs(grDb) / 12f).coerceIn(0f, 1f) * segs).roundToInt()
                                for (i in 0 until segs) {
                                    val y = size.height - (i + 1) * sh - i * gap
                                    drawRoundRect(if (i < lit) color else color.copy(alpha = 0.16f), Offset(0f, y), Size(size.width, sh), CornerRadius(2f, 2f))
                                }
                            }
                            Text("-${String.format("%.1f", abs(grDb))}dB", fontFamily = JetBrainsMonoFont, fontSize = 7.sp, color = color, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                BandColumn("LOW", lowCol, p.lowThreshDb, p.lowRatio, p.lowGainDb, mbGr.first, { onChange(p.copy(lowThreshDb = it)) }, { onChange(p.copy(lowRatio = it)) }, { onChange(p.copy(lowGainDb = it)) }, Modifier.weight(1f))
                BandColumn("LOW-MID", lMidCol, p.subThreshDb, p.midRatio, p.midGainDb * 0.5f, mbGr.second * 0.7f, { onChange(p.copy(subThreshDb = it)) }, { onChange(p.copy(midRatio = it)) }, { onChange(p.copy(midGainDb = it)) }, Modifier.weight(1f))
                BandColumn("HIGH-MID", hMidCol, p.midThreshDb, p.midRatio, p.midGainDb, mbGr.second, { onChange(p.copy(midThreshDb = it)) }, { onChange(p.copy(midRatio = it)) }, { onChange(p.copy(midGainDb = it)) }, Modifier.weight(1f))
                BandColumn("HIGH", highCol, p.highThreshDb, p.highRatio, p.highGainDb, mbGr.third, { onChange(p.copy(highThreshDb = it)) }, { onChange(p.copy(highRatio = it)) }, { onChange(p.copy(highGainDb = it)) }, Modifier.weight(1f))
            }

            // Bottom Crossover dual slider bar
            Row(
                modifier = Modifier.fillMaxWidth().height(28.dp).clip(RoundedCornerShape(7.dp)).background(Color(0xCC06171C)).border(1.dp, AccentAmberSoft.copy(alpha = 0.6f), RoundedCornerShape(7.dp)).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("CROSSOVER", fontFamily = SpaceGroteskFont, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = AccentGoldBright)
                Text("${p.lowXoverHz.toInt()} Hz", fontFamily = JetBrainsMonoFont, fontSize = 7.sp, color = lowCol)
                GoldHorizontalSlider(p.lowXoverHz, 80f..900f, { onChange(p.copy(lowXoverHz = it)) }, modifier = Modifier.weight(1f), activeColor = lMidCol, height = 16.dp)
                Text(String.format("%.1f kHz", p.highXoverHz / 1000f), fontFamily = JetBrainsMonoFont, fontSize = 7.sp, color = highCol)
                GoldHorizontalSlider(p.highXoverHz, 1200f..10000f, { onChange(p.copy(highXoverHz = it)) }, modifier = Modifier.weight(1f), activeColor = highCol, height = 16.dp)
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "Grand Multiband", allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}

// 2. GRAND BACK VOCAL FX — Burgundy-plum & golden choir stage + genre selector
@Composable
fun GrandBackVocalLuxuryFaceplate(
    p: VocalHarmonizer2Params,
    outLevel: Float,
    onChange: (VocalHarmonizer2Params) -> Unit,
    onAutoDetectKey: () -> Unit = {}
) {
    var selPreset by remember { mutableIntStateOf(0) }
    val genres = listOf("AFRO", "BONGO", "FLEVA", "HIP HOP", "AMAPIANO", "GOSPEL", "R&B")
    var genreIdx by remember { mutableIntStateOf(1) }
    val gold = Color(0xFFFFCF6E)
    val presets = remember {
        listOf(
            EmeraldPresetItem("Choir Warm", "Lush • Golden • Wide"),
            EmeraldPresetItem("Bongo Back", "Smooth • Stereo • Pop"),
            EmeraldPresetItem("Gospel Stack", "Full • Radiant • Soul"),
            EmeraldPresetItem("R&B Velvet", "Silky • Tight • Intimate")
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
            brandTitle = "BACK VOCAL FX",
            brandSubtitle = "CHOIR • WARM • GOLDEN",
            presets = presets,
            selectedPresetIndex = selPreset,
            onSelectPreset = { i ->
                selPreset = i
                onChange(when (i) { 0 -> p.copy(enabled = true, spread = 0.78f, wetDb = 0f); 1 -> p.copy(enabled = true, spread = 0.65f, wetDb = -1.5f); 2 -> p.copy(enabled = true, spread = 0.95f, wetDb = 1.5f); else -> p.copy(enabled = true, spread = 0.50f, wetDb = -2.0f) })
            },
            modifier = Modifier.width(128.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandBackVocalLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.verticalGradient(listOf(Color(0xFF421426), Color(0xFF6B2138), Color(0xFF280A18))))
                
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("GRAND BACK VOCAL FX", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AccentGoldBright, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LuxuryGoldButton(text = "AUTO KEY", onClick = onAutoDetectKey, height = 22.dp, fontSize = 7)
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) })
                    EmeraldHorizontalMeter(level = outLevel, label = "OUTPUT")
                }
            }

            // Burgundy & gold choir silhouette stage
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(8.dp)).border(1.dp, gold.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawRect(Brush.radialGradient(listOf(Color(0xFFB34C38), Color(0xFF52132A), Color(0xFF220714)), Offset(w * 0.5f, h * 0.45f), w * 0.65f))
                    // Golden ribbon waves connecting backing choir silhouettes
                    for (r in 0..3) {
                        val ribbon = Path().apply {
                            moveTo(0f, h * (0.48f + r * 0.08f))
                            cubicTo(w * 0.30f, h * (0.28f + r * 0.10f), w * 0.65f, h * (0.72f - r * 0.08f), w, h * (0.42f + r * 0.06f))
                        }
                        drawPath(ribbon, gold.copy(alpha = 0.34f + r * 0.1f), style = Stroke(3.2f, cap = StrokeCap.Round))
                    }
                    // Choir silhouettes (3 back + 1 lead)
                    val positions = listOf(0.28f, 0.72f, 0.50f)
                    positions.forEachIndexed { idx, fx ->
                        val cx = w * fx
                        val sc = if (idx == 2) 1.25f else 0.92f
                        drawCircle(Color(0xCC240712), 14f * sc, Offset(cx, h * 0.42f))
                        drawOval(Color(0xCC240712), Offset(cx - 20f * sc, h * 0.55f), Size(40f * sc, h * 0.55f))
                        drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = 0.55f), Color.Transparent), Offset(cx, h * 0.42f), 32f * sc), 32f * sc, Offset(cx, h * 0.42f))
                    }
                }
            }

            // Genre selector pill strip
            Row(
                modifier = Modifier.fillMaxWidth().height(26.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xB3280B16)).border(1.dp, gold.copy(alpha = 0.5f), RoundedCornerShape(6.dp)).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text("GENRE", fontFamily = SpaceGroteskFont, fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = gold, modifier = Modifier.padding(horizontal = 4.dp))
                genres.forEachIndexed { idx, g ->
                    Box(
                        modifier = Modifier.weight(1f).height(20.dp).clip(RoundedCornerShape(4.dp)).background(if (genreIdx == idx) GoldButtonBrush else Brush.verticalGradient(listOf(Color(0xFF421726), Color(0xFF2B0E18)))).clickable { genreIdx = idx },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(g, fontFamily = SpaceGroteskFont, fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = if (genreIdx == idx) Color(0xFF221304) else Color(0xFFF7E7C8), maxLines = 1)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().height(72.dp).clip(RoundedCornerShape(8.dp)).background(IvoryFaceplateBrush).border(1.dp, AccentAmberSoft, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LuxuryDialKnob("BACK LEVEL", p.wetDb, -18f..6f, { onChange(p.copy(wetDb = it)) }, String.format("%+.1fdB", p.wetDb), size = 38.dp, ringColor = Color(0xFF9C3052), darkText = true)
                LuxuryDialKnob("HARMONY", p.spread, 0f..1f, { onChange(p.copy(spread = it)) }, "${(p.spread * 100).toInt()}%", size = 38.dp, ringColor = Color(0xFFC48B28), darkText = true)
                LuxuryDialKnob("DRY LEVEL", p.dryDb, -18f..6f, { onChange(p.copy(dryDb = it)) }, String.format("%+.1fdB", p.dryDb), size = 38.dp, ringColor = Color(0xFF7D2442), darkText = true)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                    Text("STEREO PAN  L  —  R  (${(p.spread * 100).toInt()}% WIDE)", fontFamily = SpaceGroteskFont, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = IvoryTextDark)
                    GoldHorizontalSlider(p.spread, 0f..1f, { onChange(p.copy(spread = it)) }, activeColor = Color(0xFFC48B28), height = 22.dp)
                }
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "Grand Back Vocal", allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}

// 3. GRAND ENSEMBLE — Royal sapphire blue & gold choir ribbon stream stage
@Composable
fun GrandEnsembleLuxuryFaceplate(
    p: ChorusEnsembleParams,
    outLevel: Float,
    onChange: (ChorusEnsembleParams) -> Unit
) {
    var selPreset by remember { mutableIntStateOf(0) }
    var harmIdx by remember { mutableIntStateOf(0) }
    val sapphire = Color(0xFF3E8BFF)
    val gold = Color(0xFFFFD166)
    val presets = remember {
        listOf(
            EmeraldPresetItem("Royal Choir", "8 Voices • Wide • Majestic"),
            EmeraldPresetItem("Golden Unison", "Thick • Rich • Warm"),
            EmeraldPresetItem("Fifth Lift", "Ethereal • Bright • Airy"),
            EmeraldPresetItem("Octave Stack", "Massive • Epic • Deep")
        )
    }

    Row(
        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(Color.Transparent).border(1.2.dp, GoldBorderBrush, RoundedCornerShape(8.dp))
    ) {
        EmeraldPluginSidebar(
            brandTitle = "ENSEMBLE",
            brandSubtitle = "CHOIR • WIDE • MAJESTIC",
            presets = presets,
            selectedPresetIndex = selPreset,
            onSelectPreset = { i ->
                selPreset = i
                onChange(when (i) { 0 -> p.copy(enabled = true, voices = 0.78f, width = 0.85f, mix = 0.45f); 1 -> p.copy(enabled = true, voices = 0.62f, width = 0.70f, mix = 0.36f); 2 -> p.copy(enabled = true, voices = 0.88f, width = 0.92f, mix = 0.50f); else -> p.copy(enabled = true, voices = 1.0f, width = 1.0f, mix = 0.58f) })
            },
            modifier = Modifier.width(128.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandEnsembleLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight().background(Brush.verticalGradient(listOf(Color(0xFF071A40), Color(0xFF0B2963), Color(0xFF04122E)))).padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("GRAND ENSEMBLE", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AccentGoldBright, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, activeBrush = Brush.horizontalGradient(listOf(gold, sapphire)))
                    EmeraldHorizontalMeter(level = outLevel, label = "OUTPUT")
                }
            }

            Box(modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(8.dp)).border(1.dp, gold.copy(alpha = 0.6f), RoundedCornerShape(8.dp))) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawRect(Brush.linearGradient(listOf(Color(0xFF0A2463), Color(0xFF1E4C9C), Color(0xFF28204A))))
                    // Glowing golden stream from lead singer into choir arc
                    for (i in 0..7) {
                        val spreadY = (i - 3.5f) * h * (0.04f + p.width * 0.06f)
                        val stream = Path().apply {
                            moveTo(w * 0.16f, h * 0.56f)
                            cubicTo(w * 0.42f, h * 0.50f + spreadY * 0.5f, w * 0.62f, h * 0.48f + spreadY, w * 0.88f, h * 0.52f + spreadY)
                        }
                        drawPath(stream, gold.copy(alpha = 0.25f + (if (i < (p.voices * 8).roundToInt()) 0.45f else 0f)), style = Stroke(3f, cap = StrokeCap.Round))
                    }
                    drawCircle(Brush.radialGradient(listOf(gold, Color.Transparent), Offset(w * 0.16f, h * 0.56f), 42f), 42f, Offset(w * 0.16f, h * 0.56f))
                    drawCircle(Color.White, 11f, Offset(w * 0.16f, h * 0.46f))
                    for (c in 0..4) {
                        val cx = w * (0.76f + (c - 2) * 0.045f)
                        drawCircle(Color(0xEEFFD57E), 8f, Offset(cx, h * (0.42f + abs(c - 2) * 0.04f)))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().height(78.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xCC061736)).border(1.dp, gold.copy(alpha = 0.55f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val voiceCount = (2 + (p.voices * 10).roundToInt())
                LuxuryDialKnob("VOICES", p.voices, 0f..1f, { onChange(p.copy(voices = it)) }, "$voiceCount", size = 38.dp, ringColor = gold)
                LuxuryDialKnob("DETUNE", p.depth, 0f..1f, { onChange(p.copy(depth = it)) }, "${(p.depth * 40).toInt()}¢", size = 38.dp, ringColor = sapphire)
                LuxuryDialKnob("SPREAD", p.width, 0f..1f, { onChange(p.copy(width = it)) }, "${(p.width * 100).toInt()}%", size = 38.dp, ringColor = gold)
                Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    LuxuryModePillGroup(
                        title = "HARMONY",
                        options = listOf("UNISON", "3RD", "5TH", "OCTAVE"),
                        selectedIndex = harmIdx,
                        onSelect = { harmIdx = it; onChange(p.copy(mix = listOf(0.32f, 0.42f, 0.52f, 0.62f)[it])) },
                        activeBrush = Brush.horizontalGradient(listOf(gold, Color(0xFFD99E2B))),
                        darkPanel = true
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("HUMANIZE  ${(p.mix * 100).toInt()}%", fontFamily = SpaceGroteskFont, fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = AccentGoldBright)
                        GoldHorizontalSlider(p.mix, 0f..1f, { onChange(p.copy(mix = it)) }, modifier = Modifier.weight(1f), activeColor = sapphire, height = 16.dp)
                    }
                }
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "Grand Ensemble", allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}

// 4. GRAND VOCAL HARMONICS — Indigo-gold night w/ 5 rainbow harmonic curves (1st..5th)
@Composable
fun GrandVocalHarmonicsLuxuryFaceplate(
    p: HarmonizerParams,
    outLevel: Float,
    onChange: (HarmonizerParams) -> Unit
) {
    var selPreset by remember { mutableIntStateOf(0) }
    var voiceIdx by remember { mutableIntStateOf(0) }
    var addHarm by remember { mutableStateOf(true) }
    val rainbow = listOf(Color(0xFFFF595E), Color(0xFFFFCA3A), Color(0xFF8AC926), Color(0xFF1982C4), Color(0xFFA855F7))
    val presets = remember {
        listOf(
            EmeraldPresetItem("Rich Vocal", "Warm • Lush • Full"),
            EmeraldPresetItem("Natural", "Subtle • Clean • Pure"),
            EmeraldPresetItem("Wide Choir", "Massive • Airy • Deep"),
            EmeraldPresetItem("Trap Stack", "Sharp • Octave • Modern")
        )
    }

    Row(
        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(Color.Transparent).border(1.2.dp, GoldBorderBrush, RoundedCornerShape(8.dp))
    ) {
        EmeraldPluginSidebar(
            brandTitle = "HARMONICS",
            brandSubtitle = "STACK • OVERTONE • GLOW",
            presets = presets,
            selectedPresetIndex = selPreset,
            onSelectPreset = { i ->
                selPreset = i
                onChange(when (i) { 0 -> p.copy(enabled = true, interval1 = 4f, interval2 = 7f, spread = 0.72f, mix = 0.42f); 1 -> p.copy(enabled = true, interval1 = 3f, interval2 = 7f, spread = 0.45f, mix = 0.25f); 2 -> p.copy(enabled = true, interval1 = 7f, interval2 = 12f, spread = 0.96f, mix = 0.56f); else -> p.copy(enabled = true, interval1 = -12f, interval2 = 12f, spread = 0.80f, mix = 0.48f) })
            },
            modifier = Modifier.width(128.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandVocalHarmonicsLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight().background(Brush.verticalGradient(listOf(Color(0xFF151238), Color(0xFF221A4A), Color(0xFF0E0B24)))).padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("GRAND VOCAL HARMONICS", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AccentGoldBright, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) })
                    EmeraldHorizontalMeter(level = outLevel, label = "OUTPUT")
                }
            }

            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(
                    modifier = Modifier.width(88.dp).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xCC110D2C)).border(1.dp, AccentAmberSoft.copy(alpha = 0.6f), RoundedCornerShape(8.dp)).padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    LuxuryDialKnob("HARMONIC", p.mix, 0f..1f, { onChange(p.copy(mix = it)) }, "${(p.mix * 100).toInt()}%", size = 34.dp, ringColor = rainbow[0])
                    LuxuryDialKnob("SPREAD", p.spread, 0f..1f, { onChange(p.copy(spread = it)) }, "${(p.spread * 100).toInt()}%", size = 34.dp, ringColor = rainbow[2])
                    LuxuryDialKnob("INTERVAL", p.interval1, -12f..12f, { onChange(p.copy(interval1 = it)) }, "${p.interval1.toInt()}st", size = 34.dp, ringColor = rainbow[4])
                }

                // 5 Rainbow harmonic wave curves
                Box(modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).border(1.dp, GoldBorderBrush, RoundedCornerShape(8.dp))) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        drawRect(Brush.radialGradient(listOf(Color(0xFF33266B), Color(0xFF0E0A26)), Offset(w * 0.25f, h * 0.5f), w * 0.7f))
                        rainbow.forEachIndexed { idx, col ->
                            val harmPath = Path()
                            val order = idx + 1
                            for (i in 0..80) {
                                val fx = i / 80f
                                val env = exp(-fx * 0.7f) * (0.14f + p.mix * 0.24f) * (1f - idx * 0.1f)
                                val y = h * 0.52f + sin(fx * PI * 2 * order).toFloat() * h * env
                                if (i == 0) harmPath.moveTo(w * 0.10f, y) else harmPath.lineTo(w * (0.10f + fx * 0.86f), y)
                            }
                            drawPath(harmPath, col.copy(alpha = 0.88f), style = Stroke(2.8f, cap = StrokeCap.Round))
                        }
                    }
                    Text("♪", fontSize = 28.sp, color = AccentGoldBright, modifier = Modifier.align(Alignment.CenterStart).padding(start = 14.dp))
                }

                Column(
                    modifier = Modifier.width(126.dp).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xCC110D2C)).border(1.dp, AccentAmberSoft.copy(alpha = 0.6f), RoundedCornerShape(8.dp)).padding(6.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("ADD HARMONIC", fontFamily = SpaceGroteskFont, fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = AccentGoldBright)
                        LuxuryMiniToggleSwitch(checked = addHarm, onCheckedChange = { addHarm = it; onChange(p.copy(enabled = it)) }, activeColor = rainbow[1])
                    }
                    LuxuryModePillGroup(
                        title = "VOICE",
                        options = listOf("Lead", "Back", "Choir", "Oct"),
                        selectedIndex = voiceIdx,
                        onSelect = { voiceIdx = it; onChange(p.copy(interval2 = listOf(4f, 7f, 5f, 12f)[it])) },
                        activeBrush = Brush.horizontalGradient(listOf(rainbow[0], rainbow[4])),
                        darkPanel = true
                    )
                    Text("FORMANT  ${p.interval2.toInt()}st", fontFamily = SpaceGroteskFont, fontSize = 6.5.sp, color = TextSecondary)
                    GoldHorizontalSlider(p.interval2, -12f..12f, { onChange(p.copy(interval2 = it)) }, activeColor = rainbow[3], height = 16.dp)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(7.dp)).background(Color(0xCC110D2C)).border(1.dp, AccentAmberSoft.copy(alpha = 0.6f), RoundedCornerShape(7.dp)).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("MIX", fontFamily = SpaceGroteskFont, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = AccentGoldBright)
                GoldHorizontalSlider(p.mix, 0f..1f, { onChange(p.copy(mix = it)) }, modifier = Modifier.width(100.dp), activeColor = rainbow[4], height = 16.dp)
                Spacer(Modifier.weight(1f))
                listOf("Rich Vocal", "Natural", "Wide Choir", "Trap Stack").forEachIndexed { idx, lbl ->
                    LuxuryTogglePill(lbl, selPreset == idx, { selPreset = idx })
                }
            }
        }
        }
    }
}

// 5. GRAND VOCAL DOUBLE — Mirrored silver-emerald twin vocalists stereo symmetry wave
@Composable
fun GrandVocalDoubleLuxuryFaceplate(
    p: ChorusParams,
    outLevel: Float,
    onChange: (ChorusParams) -> Unit
) {
    var selPreset by remember { mutableIntStateOf(0) }
    var tightMode by remember { mutableStateOf(true) }
    var wideMode by remember { mutableStateOf(true) }
    var modeIdx by remember { mutableIntStateOf(1) }
    val aqua = Color(0xFF4CF0D0)
    val presets = remember {
        listOf(
            EmeraldPresetItem("Tight Double", "Pop • Clean • Center"),
            EmeraldPresetItem("Wide Hook", "Stereo • Huge • Lush"),
            EmeraldPresetItem("Bongo Stack", "Warm • Smooth • Silky"),
            EmeraldPresetItem("Vintage Tape", "Organic • Subtle • Airy")
        )
    }

    Row(
        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(Color.Transparent).border(1.2.dp, GoldBorderBrush, RoundedCornerShape(8.dp))
    ) {
        EmeraldPluginSidebar(
            brandTitle = "VOCAL DOUBLE",
            brandSubtitle = "TWIN • STEREO • THICK",
            presets = presets,
            selectedPresetIndex = selPreset,
            onSelectPreset = { i ->
                selPreset = i
                onChange(when (i) { 0 -> p.copy(enabled = true, rateHz = 0.65f, depth = 0.36f, mix = 0.42f); 1 -> p.copy(enabled = true, rateHz = 1.15f, depth = 0.72f, mix = 0.58f); 2 -> p.copy(enabled = true, rateHz = 0.85f, depth = 0.48f, mix = 0.45f); else -> p.copy(enabled = true, rateHz = 0.42f, depth = 0.55f, mix = 0.34f) })
            },
            modifier = Modifier.width(128.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandVocalDoubleLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight().background(Brush.verticalGradient(listOf(Color(0xFFDCEBE8), Color(0xFFC4DBD6), Color(0xFFADC9C4)))).padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("GRAND VOCAL DOUBLE", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF14352E), maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, darkPanel = false)
                    EmeraldHorizontalMeter(level = outLevel, label = "OUTPUT", darkText = true)
                }
            }

            Box(modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(8.dp)).border(1.dp, Color(0xFF7CAFA6), RoundedCornerShape(8.dp))) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val cy = h * 0.52f
                    drawRect(Brush.horizontalGradient(listOf(Color(0xFFEAF5F2), Color(0xFF103F36), Color(0xFFEAF5F2))))
                    // Symmetry center line
                    drawLine(Color.White.copy(alpha = 0.65f), Offset(w / 2f, 0f), Offset(w / 2f, h), 1.6f)
                    // Mirrored twin wave arcs
                    val waveL = Path()
                    val waveR = Path()
                    for (i in 0..45) {
                        val fx = i / 45f
                        val y = sin(fx * PI * 4).toFloat() * h * (0.14f + p.depth * 0.22f) * sin(fx * PI).toFloat()
                        val xl = w * 0.5f - fx * w * 0.42f
                        val xr = w * 0.5f + fx * w * 0.42f
                        if (i == 0) { waveL.moveTo(xl, cy + y); waveR.moveTo(xr, cy - y) } else { waveL.lineTo(xl, cy + y); waveR.lineTo(xr, cy - y) }
                    }
                    drawPath(waveL, aqua, style = Stroke(3.2f, cap = StrokeCap.Round))
                    drawPath(waveR, Color(0xFFFFD87A), style = Stroke(3.2f, cap = StrokeCap.Round))
                }
                Row(
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LuxuryTogglePill(if (tightMode) "TIGHT" else "LOOSE", tightMode, { tightMode = !tightMode }, darkPanel = false)
                    LuxuryTogglePill(if (wideMode) "WIDE" else "STEREO", wideMode, { wideMode = !wideMode }, darkPanel = false)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(8.dp)).background(IvoryFaceplateBrush).border(1.dp, AccentAmberSoft, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LuxuryDialKnob("DOUBLE", p.mix, 0f..1f, { onChange(p.copy(mix = it)) }, "${(p.mix * 100).toInt()}%", size = 38.dp, ringColor = Color(0xFF149E84), darkText = true)
                LuxuryDialKnob("DELAY", p.rateHz, 0.1f..3f, { onChange(p.copy(rateHz = it)) }, "${(10 + p.rateHz * 14).toInt()}ms", size = 38.dp, ringColor = Color(0xFF1C7E70), darkText = true)
                LuxuryDialKnob("DETUNE", p.depth, 0f..1f, { onChange(p.copy(depth = it)) }, "${(p.depth * 24).toInt()}¢", size = 38.dp, ringColor = Color(0xFFC4922B), darkText = true)
                LuxuryVerticalMeterSlider(label = "WIDTH", value = p.depth, valueRange = 0f..1f, onValueChange = { onChange(p.copy(depth = it)) }, accentColor = Color(0xFF149E84), darkText = true, meterLevel = outLevel)
                Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    LuxuryModePillGroup(
                        title = "MODE",
                        options = listOf("SOFT", "WIDE", "HALL"),
                        selectedIndex = modeIdx,
                        onSelect = { modeIdx = it },
                        activeBrush = Brush.horizontalGradient(listOf(aqua, Color(0xFF118B76))),
                        darkPanel = false
                    )
                    EmeraldHorizontalMeter(level = outLevel, label = "STEREO", darkText = true, modifier = Modifier.fillMaxWidth())
                }
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "Grand Vocal Double", darkText = true, allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}

// 6. GRAND AD-LIB FX — Urban graffiti brick wall w/ mic & YEAH!/WOW!/SKRR! bubbles
@Composable
fun GrandAdlibLuxuryFaceplate(
    p: OneKnobParams,
    outLevel: Float,
    onChange: (OneKnobParams) -> Unit
) {
    var selPreset by remember { mutableIntStateOf(0) }
    var autoTrigger by remember { mutableStateOf(true) }
    var genreIdx by remember { mutableIntStateOf(5) }
    val orange = Color(0xFFFF7A28)
    val gold = Color(0xFFFFD447)
    val presets = remember {
        listOf(
            EmeraldPresetItem("Trap Hype", "Loud • Echo • Punchy"),
            EmeraldPresetItem("Afro Throw", "Wide • Bright • Airy"),
            EmeraldPresetItem("Bongo Shout", "Warm • Delay • Crisp"),
            EmeraldPresetItem("Gospel Call", "Deep • Hall • Soaring")
        )
    }

    Row(
        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(Color.Transparent).border(1.2.dp, GoldBorderBrush, RoundedCornerShape(8.dp))
    ) {
        EmeraldPluginSidebar(
            brandTitle = "AD-LIB FX",
            brandSubtitle = "HYPE • ECHO • PUNCH",
            presets = presets,
            selectedPresetIndex = selPreset,
            onSelectPreset = { i ->
                selPreset = i
                onChange(p.copy(enabled = true, amount = listOf(0.75f, 0.58f, 0.65f, 0.85f)[i]))
            },
            modifier = Modifier.width(128.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandAdlibLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight().background(Brush.linearGradient(listOf(Color(0xFF331428), Color(0xFF471B10), Color(0xFF1F0E1B)))).padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("GRAND AD-LIB FX", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = gold, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, activeBrush = Brush.horizontalGradient(listOf(orange, gold)))
                    EmeraldHorizontalMeter(level = outLevel, label = "OUTPUT")
                }
            }

            // Graffiti brick wall & comic hype callout bubbles
            Box(modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(8.dp)).border(1.dp, orange.copy(alpha = 0.7f), RoundedCornerShape(8.dp))) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawRect(Brush.linearGradient(listOf(Color(0xFF4C1D42), Color(0xFF8C2D19), Color(0xFF2B1221))))
                    // Subtle graffiti brick grid lines
                    for (r in 1..6) {
                        val y = h * r / 7f
                        drawLine(Color(0x24000000), Offset(0f, y), Offset(w, y), 2f)
                    }
                    // Dynamic splatter bursts
                    drawCircle(Brush.radialGradient(listOf(orange.copy(alpha = 0.55f), Color.Transparent), Offset(w * 0.50f, h * 0.50f), h * 0.55f), h * 0.55f, Offset(w * 0.50f, h * 0.50f))
                    drawCircle(Brush.radialGradient(listOf(Color(0x66B14BFF), Color.Transparent), Offset(w * 0.18f, h * 0.35f), h * 0.38f), h * 0.38f, Offset(w * 0.18f, h * 0.35f))
                }
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(gold).padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Text("YEAH!", fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Black, fontSize = 15.sp, color = Color(0xFF2B1002))
                    }
                    Box(modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0xE61F0D18)).border(2.dp, orange, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 8.dp)) {
                        Text("WOW!", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = orange)
                    }
                    Box(modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFFA855F7)).padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Text("SKRR!", fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Black, fontSize = 15.sp, color = Color.White)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xCC210E14)).border(1.dp, orange.copy(alpha = 0.6f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LuxuryDialKnob("AD-LIB", p.amount, 0f..1f, { onChange(p.copy(amount = it)) }, "${(p.amount * 100).toInt()}%", size = 38.dp, ringColor = orange)
                LuxuryDialKnob("ECHO", p.amount * 0.8f, 0f..1f, { onChange(p.copy(amount = it)) }, "${(p.amount * 80).toInt()}%", size = 38.dp, ringColor = gold)
                LuxuryDialKnob("PITCH", p.amount, 0f..1f, { onChange(p.copy(amount = it)) }, "+${(p.amount * 4).roundToInt()}", size = 38.dp, ringColor = Color(0xFFC084FC))
                Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("TRIGGER", fontFamily = SpaceGroteskFont, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = gold)
                        LuxuryTogglePill(if (autoTrigger) "AUTO" else "MANUAL", autoTrigger, { autoTrigger = !autoTrigger }, activeBrush = Brush.horizontalGradient(listOf(orange, gold)))
                    }
                    LuxuryModePillGroup(
                        title = "GENRE",
                        options = listOf("AFRO", "BONGO", "HIP HOP", "AMAPIANO", "TRAP"),
                        selectedIndex = genreIdx.coerceIn(0, 4),
                        onSelect = { genreIdx = it },
                        activeBrush = Brush.horizontalGradient(listOf(orange, gold)),
                        darkPanel = true
                    )
                }
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "Grand Ad-Lib FX", allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}
