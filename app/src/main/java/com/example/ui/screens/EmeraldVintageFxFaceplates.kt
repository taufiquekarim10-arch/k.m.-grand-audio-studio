package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// =========================================================================
// 11. WAVES H-DELAY — Matte Black + Glossy Orange Strip + Amber 7-Seg LCD
// =========================================================================
@Composable
fun WavesHDelayLuxuryFaceplate(
    p: HDelayParams,
    outLevel: Float,
    onChange: (HDelayParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var lofi by remember { mutableStateOf(false) }
    var syncMode by remember { mutableStateOf(true) }
    var lastTap by remember { mutableLongStateOf(0L) }

    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "H-DELAY",
            brandSubtitle = "ANALOG DELAY",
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
                .padding(horizontal = 4.dp, vertical = 2.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF191919), Color(0xFF0E0E0E))))
                .hardwareRackBezel(accentColor = HDelayOrange, cornerRadius = 10.dp)
        ) {
            // Top matte-black Waves H-Delay title band
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Waves",
                        fontFamily = PlayfairDisplayFont,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Color(0xFFF5F3EE)
                    )
                    Text(
                        "H-Delay",
                        fontFamily = SpaceGroteskFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        color = HDelayOrange
                    )
                    Text(
                        "ANALOG DELAY PLUGIN",
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF9E9B95),
                        letterSpacing = 0.8.sp
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    LuxuryTogglePill("STEREO", p.pingPong, { onChange(p.copy(pingPong = !p.pingPong)) })
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) })
                }
            }

            // Signature full-width glossy orange center fascia with TAP, LoFi & recessed amber 7-seg LCD
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFFFF921C), Color(0xFFEF6C00), Color(0xFFC94B00))
                        )
                    )
                    .border(width = 1.dp, color = Color(0xFFFFBA63))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Circular black embossed TAP button
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(Color(0xFF2B2825), Color(0xFF0E0D0C))))
                            .border(2.2.dp, Color(0xFF3E2208), CircleShape)
                            .clickable {
                                val now = System.currentTimeMillis()
                                val d = (now - lastTap).toFloat()
                                if (lastTap > 0 && d in 100f..1400f) onChange(p.copy(timeMs = d))
                                lastTap = now
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.TouchApp,
                            contentDescription = "Tap tempo",
                            tint = HDelayAmberLcd,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text("TAP", fontSize = 7.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF1D0B00))
                }

                // Circular black LoFi pill button
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (lofi) Brush.radialGradient(listOf(Color(0xFF5A2E00), Color(0xFF1A0A00)))
                                else Brush.radialGradient(listOf(Color(0xFF2A2622), Color(0xFF0F0E0D)))
                            )
                            .border(1.8.dp, if (lofi) HDelayAmberLcd else Color(0xFF3E2208), CircleShape)
                            .clickable {
                                lofi = !lofi
                                onChange(p.copy(highCutHz = if (!lofi) 6800f else 2800f, lowCutHz = if (!lofi) 120f else 380f))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "LoFi",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (lofi) HDelayAmberLcd else Color(0xFFD8CFC2)
                        )
                    }
                    Text("TONE", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1D0B00))
                }

                // Recessed glowing amber 7-segment delay readout + SYNC / ms / TAP dots
                Row(
                    modifier = Modifier
                        .width(214.dp)
                        .height(54.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF120901))
                        .border(2.dp, Color(0xFF2F1703), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("DELAY TIME", fontSize = 6.sp, color = HDelayOrange.copy(alpha = 0.85f), fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                        Text(
                            text = p.timeMs.toInt().toString().padStart(4, '0'),
                            fontFamily = JetBrainsMonoFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 26.sp,
                            color = HDelayAmberLcd,
                            maxLines = 1
                        )
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        HDelayLedLabel("SYNC", syncMode) { syncMode = true }
                        HDelayLedLabel("ms", !syncMode) { syncMode = false }
                        HDelayLedLabel("PING", p.pingPong) { onChange(p.copy(pingPong = !p.pingPong)) }
                    }
                }
            }

            // Bottom grouped matte-black analog deck with subtle gold vertical dividers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                HDelaySectionGroup("DELAY", Modifier.weight(1.35f)) {
                    LuxuryDialKnob("TIME", p.timeMs, 30f..1500f, { onChange(p.copy(timeMs = it)) }, "${p.timeMs.toInt()}ms", size = 40.dp, ringColor = HDelayOrange, fillCenter = Color(0xFF151515))
                    LuxuryDialKnob("FEEDBACK", p.feedback, 0f..0.92f, { onChange(p.copy(feedback = it)) }, "${(p.feedback * 100).toInt()}%", size = 42.dp, ringColor = HDelayAmberLcd, fillCenter = Color(0xFF151515))
                }
                HDelayDivider()
                HDelaySectionGroup("MODULATION", Modifier.weight(0.85f)) {
                    LuxuryDialKnob("DEPTH", p.modDepth, 0f..1f, { onChange(p.copy(modDepth = it)) }, "${(p.modDepth * 100).toInt()}%", size = 38.dp, ringColor = HDelayOrange, fillCenter = Color(0xFF151515))
                }
                HDelayDivider()
                HDelaySectionGroup("FILTERS", Modifier.weight(1.35f)) {
                    LuxuryDialKnob("HIPASS", p.lowCutHz, 20f..800f, { onChange(p.copy(lowCutHz = it)) }, "${p.lowCutHz.toInt()}Hz", size = 38.dp, ringColor = HDelayOrange, fillCenter = Color(0xFF151515))
                    LuxuryDialKnob("LOPASS", p.highCutHz, 1200f..16000f, { onChange(p.copy(highCutHz = it)) }, "${String.format("%.1f", p.highCutHz / 1000f)}k", size = 38.dp, ringColor = HDelayOrange, fillCenter = Color(0xFF151515))
                }
                HDelayDivider()
                HDelaySectionGroup("OUTPUT", Modifier.weight(1.35f)) {
                    LuxuryDialKnob("DRY/WET", p.mix, 0f..1f, { onChange(p.copy(mix = it)) }, "${(p.mix * 100).toInt()}%", size = 40.dp, ringColor = HDelayAmberLcd, fillCenter = Color(0xFF151515))
                    LuxuryDialKnob("ANALOG", p.analog, 0f..1f, { onChange(p.copy(analog = it)) }, "${(p.analog * 100).toInt()}%", size = 38.dp, ringColor = HDelayOrange, fillCenter = Color(0xFF151515))
                }
            }

            // Subtle bottom hardware footer strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .background(Color(0xFF0A0A0A))
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("H-DELAY • ANALOG MODELING", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = HDelayOrange.copy(alpha = 0.8f), letterSpacing = 0.9.sp)
                EmeraldHorizontalMeter(outLevel, "OUT")
            }
        }
    }
}

@Composable
private fun HDelayLedLabel(label: String, active: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (active) HDelayAmberLcd else Color(0xFF3E3024))
                .border(0.6.dp, if (active) Color(0xFFFFF2B8) else Color(0xFF5A493A), CircleShape)
        )
        Text(label, fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = if (active) HDelayAmberLcd else Color(0xFF8C7E70))
    }
}

@Composable
private fun HDelaySectionGroup(title: String, modifier: Modifier, content: @Composable RowScope.() -> Unit) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD5CFC4), letterSpacing = 1.sp)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

@Composable
private fun HDelayDivider() {
    Box(modifier = Modifier.width(1.dp).height(64.dp).background(Color(0xFF332D26)))
}

// =========================================================================
// 12. CLA-2A — Brushed Vintage Silver Faceplate + Cream VU + Charcoal Bar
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
    var analogMode by remember { mutableIntStateOf(1) } // 0=50Hz, 1=60Hz, 2=OFF
    var vuMode by remember { mutableIntStateOf(1) } // 0=IN, 1=GR, 2=OUT
    val analogLabels = listOf("50Hz", "60Hz", "OFF")
    val vuLabels = listOf("INPUT", "GR", "OUTPUT")

    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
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
                .padding(horizontal = 4.dp, vertical = 2.dp)
                .clip(RoundedCornerShape(10.dp))
                .hardwareRackBezel(accentColor = Color(0xFFDCE1E6), cornerRadius = 10.dp)
        ) {
            // Iconic brushed vintage silver upper faceplate
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Brush.verticalGradient(listOf(Color(0xFFE0E3E6), Color(0xFFC6CBD0), Color(0xFFAEB4BA))))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left: Waves emblem + COMPRESS/LIMIT toggle switch
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxHeight().width(76.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("WAVES", fontFamily = SpaceGroteskFont, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, color = Color(0xFF8C1414), letterSpacing = 1.2.sp)
                            Text("AUDIO LTD.", fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF282D32))
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable {
                                limitMode = !limitMode
                                onChange(p.copy(ratio = if (!limitMode) 3.2f else 8.5f))
                            }
                        ) {
                            Text("COMPRESS", fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = if (!limitMode) Color(0xFF8C1414) else Color(0xFF42484E))
                            Box(
                                modifier = Modifier
                                    .padding(vertical = 3.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Brush.radialGradient(listOf(Color(0xFFF3F5F7), Color(0xFF7D848B))))
                                    .border(1.5.dp, Color(0xFF2F3439), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .offset(y = if (limitMode) 4.dp else (-4).dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF23272B))
                                )
                            }
                            Text("LIMIT", fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = if (limitMode) Color(0xFF8C1414) else Color(0xFF42484E))
                        }
                        LuxuryTogglePill(if (p.enabled) "ON" else "OFF", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, darkPanel = false)
                    }

                    // Giant GAIN knob
                    LuxuryDialKnob(
                        label = "GAIN",
                        value = p.makeupDb,
                        valueRange = 0f..10f,
                        onValueChange = { onChange(p.copy(makeupDb = it)) },
                        displayValue = "+${String.format("%.1f", p.makeupDb)}",
                        size = 76.dp,
                        ringColor = Color(0xFF1F2429),
                        darkText = true,
                        fillCenter = Color(0xFF1D2024)
                    )

                    // Center recessed warm cream backlit VU meter + CLA-2A embossed stamp
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF1E2022))
                                .border(2.dp, Color(0xFF3E4246), RoundedCornerShape(6.dp))
                                .padding(4.dp)
                        ) {
                            VintageCreamVuMeter(
                                grDb = when (vuMode) {
                                    0 -> -(outLevel * 12f)
                                    1 -> grDb
                                    else -> -(outLevel * 10f)
                                },
                                label = "${vuLabels[vuMode]}  ${String.format("%.1f", kotlin.math.abs(grDb))}dB",
                                modifier = Modifier.width(154.dp).height(84.dp)
                            )
                        }
                        Text(
                            "CLA-2A",
                            fontFamily = SpaceGroteskFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp,
                            color = Color(0xFF2B3035),
                            letterSpacing = 1.6.sp
                        )
                    }

                    // Giant PEAK REDUCTION knob
                    LuxuryDialKnob(
                        label = "PEAK RED.",
                        value = -p.thresholdDb,
                        valueRange = 0f..36f,
                        onValueChange = { onChange(p.copy(thresholdDb = -it)) },
                        displayValue = "${(-p.thresholdDb).toInt()}",
                        size = 76.dp,
                        ringColor = Color(0xFF1F2429),
                        darkText = true,
                        fillCenter = Color(0xFF1D2024)
                    )

                    // Right VU-DISPLAY selector dial
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.width(66.dp)
                    ) {
                        Text("VU-DISPLAY", fontSize = 6.5.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF262A2E))
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Brush.radialGradient(listOf(Color(0xFF35393E), Color(0xFF15171A))))
                                .border(1.5.dp, Color(0xFF555B61), CircleShape)
                                .clickable { vuMode = (vuMode + 1) % 3 },
                            contentAlignment = Alignment.Center
                        ) {
                            val angle = when (vuMode) { 0 -> -45f; 1 -> 0f; else -> 45f }
                            Canvas(Modifier.fillMaxSize()) {
                                val rad = (angle - 90f) * (PI / 180.0)
                                drawLine(
                                    color = Color(0xFFEAECEF),
                                    start = center,
                                    end = Offset(center.x + (cos(rad) * 14.dp.toPx()).toFloat(), center.y + (sin(rad) * 14.dp.toPx()).toFloat()),
                                    strokeWidth = 3.dp.toPx()
                                )
                            }
                        }
                        Text(vuLabels[vuMode], fontSize = 7.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF8C1414))
                    }
                }
            }

            // Iconic dark charcoal anodized lower bar: ANALOG 50Hz/60Hz/OFF + HIFREQ + OUTPUT meter
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .background(Brush.verticalGradient(listOf(Color(0xFF2A2E32), Color(0xFF191C1E))))
                    .border(width = 0.8.dp, color = Color(0xFF454B52))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("OPTICAL LEVELING AMPLIFIER", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color(0xFF9EA5AC), letterSpacing = 1.sp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("ANALOG", fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD6DCE2))
                    analogLabels.forEachIndexed { idx, label ->
                        val active = analogMode == idx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (active) Color(0xFFEEE8D8) else Color(0xFF33373C))
                                .border(0.8.dp, if (active) AccentGoldBright else Color(0xFF565D66), RoundedCornerShape(4.dp))
                                .clickable { analogMode = idx }
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(label, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = if (active) Color(0xFF1A1B1D) else Color(0xFFC5CCD4))
                        }
                    }
                }
                EmeraldHorizontalMeter(outLevel, "OUT")
            }
        }
    }
}

// =========================================================================
// 13. CLA EFFECTS — Dark Gunmetal + Fiery Orange Banner + LED Meters + 6 Silver Faders
// =========================================================================
@Composable
fun ClaEffectsLuxuryFaceplate(
    p: SaturatorParams,
    outLevel: Float,
    onChange: (SaturatorParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var eqAmt by remember { mutableFloatStateOf(0.60f) }
    var reverbAmt by remember { mutableFloatStateOf(0.32f) }
    var shortDlyAmt by remember { mutableFloatStateOf(0.24f) }
    var longDlyAmt by remember { mutableFloatStateOf(0.42f) }
    var pitchAmt by remember { mutableFloatStateOf(0.28f) }
    var directOn by remember { mutableStateOf(true) }

    val channelMeta = listOf(
        Triple("EQ", "FILTER", eqAmt) to { v: Float -> eqAmt = v },
        Triple("DISTORTION", "DRIVE", p.drive) to { v: Float -> onChange(p.copy(drive = v)) },
        Triple("REVERB", "HALL", reverbAmt) to { v: Float -> reverbAmt = v },
        Triple("SHORT DLY", "SLAP", shortDlyAmt) to { v: Float -> shortDlyAmt = v },
        Triple("LONG DLY", "QUARTER", longDlyAmt) to { v: Float -> longDlyAmt = v },
        Triple("PITCH", "MR. WIDE", pitchAmt) to { v: Float -> pitchAmt = v }
    )
    var activeCh by remember { mutableStateOf(List(6) { true }) }

    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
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
                .padding(horizontal = 4.dp, vertical = 2.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF2D3135), Color(0xFF1A1C1F))))
                .hardwareRackBezel(accentColor = ClaFxOrange, cornerRadius = 10.dp)
        ) {
            // Iconic fiery crimson-to-orange starburst marquee banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF121010), Color(0xFF9E1F04), Color(0xFFFF6E00), Color(0xFFA82008), Color(0xFF101012))
                        )
                    )
                    .padding(horizontal = 14.dp)
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val cx = size.width * 0.5f
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFFFFE57F).copy(alpha = 0.35f), Color.Transparent),
                            center = Offset(cx, size.height * 0.9f),
                            radius = size.width * 0.32f
                        ),
                        radius = size.width * 0.32f,
                        center = Offset(cx, size.height * 0.9f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Chris Lord-Alge",
                        fontFamily = PlayfairDisplayFont,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color(0xFFF6F4EE)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("EFFECTS", fontFamily = SpaceGroteskFont, fontWeight = FontWeight.ExtraBold, fontSize = 9.sp, color = Color(0xFFFFE0A0), letterSpacing = 1.4.sp)
                        LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) })
                    }
                }
            }

            // Three-section dark steel console: INPUT + LED | 6 Slot Faders | LED + OUTPUT
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Left Input Sens column + vertical LED ladder meter
                Row(
                    modifier = Modifier
                        .width(78.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF1E2023))
                        .border(0.8.dp, Color(0xFF3E4247), RoundedCornerShape(6.dp))
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ClaFaderCol("SENS", p.tone) { onChange(p.copy(tone = it)) }
                    ClaVerticalLedLadder(level = (p.drive * 0.85f).coerceIn(0f, 1f), modifier = Modifier.width(12.dp).fillMaxHeight())
                }

                // Center 6-fader module with glowing yellow toggle buttons & top mode legends
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF23262A))
                        .border(0.8.dp, Color(0xFF42464B), RoundedCornerShape(6.dp))
                        .padding(horizontal = 4.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    channelMeta.forEachIndexed { idx, (meta, setter) ->
                        val (label, modeTag, value) = meta
                        val on = activeCh[idx]
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        ) {
                            Text(
                                modeTag,
                                fontSize = 6.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (on) Color(0xFF77E8FF) else Color(0xFF6B7076),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Box(
                                modifier = Modifier
                                    .width(26.dp)
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (on) Color(0xFFE6DC68) else Color(0xFF3A3E42))
                                    .border(0.8.dp, if (on) Color(0xFFFFF8B0) else Color(0xFF5A5F65), RoundedCornerShape(3.dp))
                                    .clickable { activeCh = activeCh.toMutableList().also { it[idx] = !it[idx] } },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("↑", fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, color = if (on) Color(0xFF1C1808) else Color(0xFF9EA4AA))
                            }
                            GoldCapsuleFader(
                                value = value,
                                valueRange = 0f..1f,
                                onValueChange = setter,
                                capColorTop = Color(0xFFF0F2F4),
                                capColorBottom = Color(0xFF7A8087),
                                showMeter = false,
                                trackAccent = if (idx == 4) Color(0xFF3FB8E6) else ClaFxOrange,
                                modifier = Modifier.weight(1f).width(32.dp)
                            )
                            Text(label, fontSize = 6.2.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD5D8DC), maxLines = 1)
                        }
                    }
                }

                // Right Output column + vertical LED ladder + DIRECT pill
                Column(
                    modifier = Modifier
                        .width(82.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF1E2023))
                        .border(0.8.dp, Color(0xFF3E4247), RoundedCornerShape(6.dp))
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClaVerticalLedLadder(level = outLevel.coerceIn(0f, 1f), modifier = Modifier.width(12.dp).fillMaxHeight())
                        ClaFaderCol("OUTPUT", p.mix) { onChange(p.copy(mix = it)) }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 3.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (directOn) Color(0xFFE6DC68) else Color(0xFF383C42))
                            .clickable { directOn = !directOn }
                            .padding(vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("DIRECT", fontSize = 6.5.sp, fontWeight = FontWeight.ExtraBold, color = if (directOn) Color(0xFF1A1606) else Color(0xFFC0C6CC))
                    }
                }
            }
        }
    }
}

@Composable
private fun ClaVerticalLedLadder(level: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.clip(RoundedCornerShape(2.dp)).background(Color(0xFF0A0B0D)).padding(1.dp)) {
        val segs = 16
        val gap = 1.5.dp.toPx()
        val segH = ((size.height - gap * (segs - 1)) / segs).coerceAtLeast(1f)
        val lit = (level * segs).toInt()
        for (i in 0 until segs) {
            val idxFromBottom = segs - 1 - i
            val on = idxFromBottom < lit
            val col = when {
                idxFromBottom >= segs - 2 -> Color(0xFFFF3B30)
                idxFromBottom >= segs - 5 -> Color(0xFFFFD60A)
                else -> Color(0xFF32D74B)
            }
            drawRoundRect(
                color = if (on) col else col.copy(alpha = 0.14f),
                topLeft = Offset(1f, i * (segH + gap)),
                size = Size((size.width - 2f).coerceAtLeast(1f), segH),
                cornerRadius = CornerRadius(1.5f, 1.5f)
            )
        }
    }
}

@Composable
private fun ClaFaderCol(label: String, value: Float, onChange: (Float) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxHeight()) {
        Text("${(value * 100).toInt()}", fontFamily = JetBrainsMonoFont, fontSize = 6.5.sp, color = ClaFxOrange)
        GoldCapsuleFader(
            value = value,
            valueRange = 0f..1f,
            onValueChange = onChange,
            capColorTop = Color(0xFFF0F2F4),
            capColorBottom = Color(0xFF7D8287),
            showMeter = false,
            trackAccent = ClaFxOrange,
            modifier = Modifier.weight(1f).width(28.dp)
        )
        Text(label, fontSize = 6.2.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1)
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
    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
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
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("VoxProLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled,
            onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) },
            readoutText = "GR -${String.format("%.1f", kotlin.math.abs(grDb))}dB",
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF142029), Color(0xFF0A1218))))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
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
