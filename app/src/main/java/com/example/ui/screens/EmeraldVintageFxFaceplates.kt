package com.example.ui.screens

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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.components.*
import com.example.ui.theme.*

// =========================================================================
// 11. WAVES H-DELAY — Black/Orange Analog Chassis + Glowing Amber 7-Seg LCD
// =========================================================================
@Composable
fun WavesHDelayLuxuryFaceplate(
    p: HDelayParams,
    outLevel: Float,
    onChange: (HDelayParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var lofi by remember { mutableStateOf(false) }
    var lastTap by remember { mutableLongStateOf(0L) }
    Row(modifier = modifier.fillMaxSize().background(HDelayBlack)) {
        EmeraldPluginSidebar(
            brandTitle = "H-DELAY",
            brandSubtitle = "ANALOG HYBRID",
            presets = listOf(
                EmeraldPresetItem("Slap Vocal", "125ms Warm"),
                EmeraldPresetItem("Ping Pong 1/4", "Classic Throw"),
                EmeraldPresetItem("LoFi Echo", "Dark Filter"),
                EmeraldPresetItem("Dub Mod", "Analog Sweep")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { idx ->
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, timeMs = 125f, feedback = 0.25f, analog = 0.65f, mix = 0.30f)
                        1 -> p.copy(enabled = true, timeMs = 375f, feedback = 0.48f, pingPong = true, mix = 0.38f)
                        2 -> p.copy(enabled = true, timeMs = 280f, lowCutHz = 360f, highCutHz = 3200f, analog = 0.85f, mix = 0.40f)
                        else -> p.copy(enabled = true, timeMs = 480f, feedback = 0.66f, modDepth = 0.55f, mix = 0.44f)
                    }
                )
            },
            modifier = Modifier.width(122.dp)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(Brush.verticalGradient(listOf(Color(0xFF1D1D1D), Color(0xFF0D0D0D))))
                .border(2.dp, HDelayOrange, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Orange Header Strip + 7-seg LCD Time Readout
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(HDelayOrange)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("H-DELAY", fontFamily = SpaceGroteskFont, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color(0xFF120800))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) })
                    LuxuryTogglePill("PING PONG", p.pingPong, { onChange(p.copy(pingPong = !p.pingPong)) })
                    LuxuryTogglePill("LoFi", lofi, {
                        lofi = !lofi
                        onChange(p.copy(highCutHz = if (!lofi) 6800f else 2800f, lowCutHz = if (!lofi) 120f else 380f))
                    })
                }
            }

            // Giant Glowing Amber Digital LCD + Primary Knobs
            Row(modifier = Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                Box(
                    modifier = Modifier
                        .width(138.dp)
                        .height(64.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1A0D00))
                        .border(2.dp, HDelayOrange.copy(alpha = 0.85f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "${p.timeMs.toInt()}",
                            fontFamily = JetBrainsMonoFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 30.sp,
                            color = HDelayAmberLcd
                        )
                        Text("DELAY ms", fontSize = 7.sp, color = HDelayOrange, fontWeight = FontWeight.Bold)
                    }
                }
                LuxuryDialKnob("TIME", p.timeMs, 30f..1500f, { onChange(p.copy(timeMs = it)) }, "${p.timeMs.toInt()}ms", size = 50.dp, ringColor = HDelayOrange)
                LuxuryDialKnob("FEEDBACK", p.feedback, 0f..0.92f, { onChange(p.copy(feedback = it)) }, "${(p.feedback * 100).toInt()}%", size = 50.dp, ringColor = HDelayOrange)
                LuxuryDialKnob("MIX", p.mix, 0f..1f, { onChange(p.copy(mix = it)) }, "${(p.mix * 100).toInt()}%", size = 50.dp, ringColor = HDelayAmberLcd)
            }

            // Bottom Analog / Filter / Mod + TAP Button
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                LuxuryDialKnob("ANALOG", p.analog, 0f..1f, { onChange(p.copy(analog = it)) }, "${(p.analog * 100).toInt()}%", size = 34.dp, ringColor = HDelayAmberLcd)
                LuxuryDialKnob("LO CUT", p.lowCutHz, 20f..800f, { onChange(p.copy(lowCutHz = it)) }, "${p.lowCutHz.toInt()}Hz", size = 34.dp, ringColor = HDelayOrange)
                LuxuryDialKnob("HI CUT", p.highCutHz, 1200f..16000f, { onChange(p.copy(highCutHz = it)) }, "${String.format("%.1f", p.highCutHz / 1000f)}k", size = 34.dp, ringColor = HDelayOrange)
                LuxuryDialKnob("MOD", p.modDepth, 0f..1f, { onChange(p.copy(modDepth = it)) }, "${(p.modDepth * 100).toInt()}%", size = 34.dp, ringColor = HDelayAmberLcd)
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(HDelayOrange)
                        .border(1.dp, HDelayAmberLcd, RoundedCornerShape(6.dp))
                        .clickable {
                            val now = System.currentTimeMillis()
                            val d = (now - lastTap).toFloat()
                            if (lastTap > 0 && d in 100f..1400f) onChange(p.copy(timeMs = d))
                            lastTap = now
                        }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) { Text("TAP", fontWeight = FontWeight.ExtraBold, fontSize = 10.sp, color = Color(0xFF140800)) }
                EmeraldHorizontalMeter(outLevel, "OUT")
            }
        }
    }
}

// =========================================================================
// 12. CLA-2A — Brushed Silver Vintage Optical Compressor + Cream VU Needle
// =========================================================================
@Composable
fun Cla2aLuxuryFaceplate(
    p: CompressorParams,
    grDb: Float,
    outLevel: Float,
    onChange: (CompressorParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var limitMode by remember { mutableStateOf(false) }
    var analogMode by remember { mutableIntStateOf(1) } // 0=OFF, 1=50Hz, 2=60Hz
    val analogLabels = listOf("OFF", "50Hz", "60Hz")

    Row(modifier = modifier.fillMaxSize().background(Color(0xFF8C939A))) {
        EmeraldPluginSidebar(
            brandTitle = "CLA-2A",
            brandSubtitle = "OPTICAL CLASSIC",
            presets = listOf(
                EmeraldPresetItem("Lead Vocal", "Silky Levelling"),
                EmeraldPresetItem("Warm Bass", "Smooth Glue"),
                EmeraldPresetItem("Soft Limit", "Peak Catch"),
                EmeraldPresetItem("Gospel Air", "Rich Sustain")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { idx ->
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, thresholdDb = -18f, ratio = 3.2f, makeupDb = 3.5f)
                        1 -> p.copy(enabled = true, thresholdDb = -20f, ratio = 4.0f, makeupDb = 4.0f)
                        2 -> p.copy(enabled = true, thresholdDb = -14f, ratio = 8.0f, makeupDb = 2.0f)
                        else -> p.copy(enabled = true, thresholdDb = -22f, ratio = 3.5f, makeupDb = 4.5f)
                    }
                )
            },
            modifier = Modifier.width(122.dp)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(Brush.verticalGradient(listOf(ClaSilverTop, ClaSilverBottom)))
                .border(1.4.dp, Color(0xFF5D6369), RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("CLA-2A", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF1A1D20))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, darkPanel = false)
                    LuxuryTogglePill(
                        text = if (limitMode) "LIMIT" else "COMPRESS",
                        active = limitMode,
                        onClick = {
                            limitMode = !limitMode
                            onChange(p.copy(ratio = if (!limitMode) 3.2f else 8.5f))
                        },
                        darkPanel = false
                    )
                    LuxuryTogglePill("ANALOG ${analogLabels[analogMode]}", analogMode > 0, { analogMode = (analogMode + 1) % 3 }, darkPanel = false)
                }
            }

            // Classic Symmetry: Giant GAIN Knob | Cream VU Meter | Giant PEAK REDUCTION Knob
            Row(modifier = Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                LuxuryDialKnob(
                    label = "GAIN",
                    value = p.makeupDb,
                    valueRange = 0f..10f,
                    onValueChange = { onChange(p.copy(makeupDb = it)) },
                    displayValue = "+${String.format("%.1f", p.makeupDb)} dB",
                    size = 76.dp,
                    ringColor = Color(0xFF1F2429),
                    darkText = true,
                    fillCenter = Color(0xFF282C30)
                )
                VintageCreamVuMeter(
                    grDb = grDb,
                    label = "GR  -${String.format("%.1f", kotlin.math.abs(grDb))} dB",
                    modifier = Modifier.width(156.dp).height(94.dp)
                )
                LuxuryDialKnob(
                    label = "PEAK RED.",
                    value = -p.thresholdDb,
                    valueRange = 0f..36f,
                    onValueChange = { onChange(p.copy(thresholdDb = -it)) },
                    displayValue = "${(-p.thresholdDb).toInt()}",
                    size = 76.dp,
                    ringColor = Color(0xFF1F2429),
                    darkText = true,
                    fillCenter = Color(0xFF282C30)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("OPTICAL LEVELING AMPLIFIER • STUDIO EDITION", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2C3136), letterSpacing = 1.sp)
                EmeraldHorizontalMeter(outLevel, "OUT", darkText = true)
            }
        }
    }
}

// =========================================================================
// 13. CLA EFFECTS — Dark Metallic + Fiery Orange Banner + 6 Vertical Faders
// =========================================================================
@Composable
fun ClaEffectsLuxuryFaceplate(
    p: SaturatorParams,
    outLevel: Float,
    onChange: (SaturatorParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var bassAmt by remember { mutableFloatStateOf(0.45f) }
    var trebleAmt by remember { mutableFloatStateOf(0.55f) }
    var reverbAmt by remember { mutableFloatStateOf(0.25f) }
    var delayAmt by remember { mutableFloatStateOf(0.20f) }

    Row(modifier = modifier.fillMaxSize().background(ClaFxMetal)) {
        EmeraldPluginSidebar(
            brandTitle = "CLA FX",
            brandSubtitle = "VOCAL ENERGY",
            presets = listOf(
                EmeraldPresetItem("Warm Drive", "Analog Grit"),
                EmeraldPresetItem("Crisp Edge", "Cut Through"),
                EmeraldPresetItem("Radio Grit", "Punchy Mid"),
                EmeraldPresetItem("Subtle Glue", "Clean Tape")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { idx ->
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, drive = 0.45f, tone = 0.55f, mix = 0.55f)
                        1 -> p.copy(enabled = true, drive = 0.65f, tone = 0.80f, mix = 0.68f)
                        2 -> p.copy(enabled = true, drive = 0.82f, tone = 0.48f, mix = 0.78f)
                        else -> p.copy(enabled = true, drive = 0.25f, tone = 0.62f, mix = 0.40f)
                    }
                )
            },
            modifier = Modifier.width(122.dp)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(Brush.verticalGradient(listOf(Color(0xFF34383D), Color(0xFF1A1C1F))))
                .border(1.4.dp, ClaFxOrange, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Fiery orange top banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(5.dp))
                    .background(Brush.horizontalGradient(listOf(ClaFxOrange, Color(0xFFFF8F00))))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("CLA EFFECTS", fontFamily = SpaceGroteskFont, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Color(0xFF1B0A00))
                LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) })
            }

            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.SpaceEvenly) {
                ClaFaderCol("BASS", bassAmt) { bassAmt = it }
                ClaFaderCol("TREBLE", trebleAmt) { trebleAmt = it; onChange(p.copy(tone = it)) }
                ClaFaderCol("DIST", p.drive) { onChange(p.copy(drive = it)) }
                ClaFaderCol("REVERB", reverbAmt) { reverbAmt = it }
                ClaFaderCol("DELAY", delayAmt) { delayAmt = it }
                ClaFaderCol("MIX", p.mix) { onChange(p.copy(mix = it)) }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                EmeraldHorizontalMeter((p.drive * 0.85f).coerceIn(0f, 1f), "INPUT SENS")
                EmeraldHorizontalMeter(outLevel, "OUTPUT")
            }
        }
    }
}

@Composable
private fun ClaFaderCol(label: String, value: Float, onChange: (Float) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxHeight()) {
        Text("${(value * 100).toInt()}", fontFamily = JetBrainsMonoFont, fontSize = 7.2.sp, color = ClaFxOrange)
        GoldCapsuleFader(
            value = value,
            valueRange = 0f..1f,
            onValueChange = onChange,
            capColorTop = Color(0xFFE0E2E5),
            capColorBottom = Color(0xFF7D8287),
            showMeter = false,
            trackAccent = ClaFxOrange,
            modifier = Modifier.weight(1f).width(34.dp)
        )
        Text(label, fontSize = 7.2.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
    }
}

// =========================================================================
// 14. VOX PRO — Sleek 4-Column Dark Console: DYNAMICS | TONE | SPACE | SFX
// =========================================================================
@Composable
fun VoxProLuxuryFaceplate(
    p: GrandCompressorParams,
    grDb: Float,
    outLevel: Float,
    onChange: (GrandCompressorParams) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier.fillMaxSize().background(VoxProDark)) {
        EmeraldPluginSidebar(
            brandTitle = "VOX PRO",
            brandSubtitle = "4-LANE CONSOLE",
            presets = listOf(
                EmeraldPresetItem("Radio Ready", "Balanced Punch"),
                EmeraldPresetItem("Trap Lead", "Aggressive"),
                EmeraldPresetItem("R&B Silk", "Warm Velvet"),
                EmeraldPresetItem("Podcast Pro", "Clear Level")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { idx ->
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, thresholdDb = -19f, ratio = 4.2f, warmth = 0.35f, makeupDb = 4f)
                        1 -> p.copy(enabled = true, thresholdDb = -24f, ratio = 6.0f, warmth = 0.45f, makeupDb = 5f)
                        2 -> p.copy(enabled = true, thresholdDb = -16f, ratio = 3.0f, warmth = 0.55f, makeupDb = 3f)
                        else -> p.copy(enabled = true, thresholdDb = -20f, ratio = 4.5f, scHpfAmt = 0.72f, makeupDb = 4f)
                    }
                )
            },
            modifier = Modifier.width(122.dp)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(VoxProDark)
                .border(1.3.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("VOX PRO", fontFamily = SpaceGroteskFont, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = AccentGoldBright)
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) })
                }
                EmeraldHorizontalMeter(outLevel, "GR -${String.format("%.1f", kotlin.math.abs(grDb))}dB")
            }

            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                VoxCol("DYNAMICS", VoxProPink, Modifier.weight(1f).fillMaxHeight()) {
                    LuxuryDialKnob("THRESH", p.thresholdDb, -40f..0f, { onChange(p.copy(thresholdDb = it)) }, "${p.thresholdDb.toInt()}dB", size = 38.dp, ringColor = VoxProPink)
                    LuxuryDialKnob("RATIO", p.ratio, 1.5f..12f, { onChange(p.copy(ratio = it)) }, "${String.format("%.1f", p.ratio)}:1", size = 38.dp, ringColor = VoxProPink)
                }
                VoxCol("TONE", VoxProBlue, Modifier.weight(1f).fillMaxHeight()) {
                    LuxuryDialKnob("SC HPF", p.scHpfAmt, 0f..1f, { onChange(p.copy(scHpfAmt = it)) }, "${(p.scHpfAmt * 100).toInt()}%", size = 38.dp, ringColor = VoxProBlue)
                    LuxuryDialKnob("WARMTH", p.warmth, 0f..1f, { onChange(p.copy(warmth = it)) }, "${(p.warmth * 100).toInt()}%", size = 38.dp, ringColor = VoxProBlue)
                }
                VoxCol("SPACE", VoxProPurple, Modifier.weight(1f).fillMaxHeight()) {
                    LuxuryDialKnob("ATTACK", p.attackMs, 1f..60f, { onChange(p.copy(attackMs = it)) }, "${p.attackMs.toInt()}ms", size = 38.dp, ringColor = VoxProPurple)
                    LuxuryDialKnob("RELEASE", p.releaseMs, 20f..500f, { onChange(p.copy(releaseMs = it)) }, "${p.releaseMs.toInt()}ms", size = 38.dp, ringColor = VoxProPurple)
                }
                VoxCol("SFX", VoxProGold, Modifier.weight(1f).fillMaxHeight()) {
                    LuxuryDialKnob("MAKEUP", p.makeupDb, 0f..12f, { onChange(p.copy(makeupDb = it)) }, "+${String.format("%.1f", p.makeupDb)}", size = 38.dp, ringColor = VoxProGold)
                    LuxuryDialKnob("MIX", p.mix, 0f..1f, { onChange(p.copy(mix = it)) }, "${(p.mix * 100).toInt()}%", size = 38.dp, ringColor = VoxProGold)
                }
            }
        }
    }
}

@Composable
private fun VoxCol(title: String, accent: Color, modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(VoxProCol)
            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Text(title, fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Bold, fontSize = 8.5.sp, color = accent, letterSpacing = 1.sp)
        content()
    }
}
