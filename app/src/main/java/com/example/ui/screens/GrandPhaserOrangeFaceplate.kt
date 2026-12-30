package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.PedalZoomKnobDialog
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.SpaceGroteskFont
import com.example.ui.theme.TextPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.math.sin

private val PhBarDark = Color(0xFF1D2127)
private val PhOrangeTop = Color(0xFFF98827)
private val PhOrangeMain = Color(0xFFF2781B)
private val PhOrangeDeep = Color(0xFFDD6612)
private val PhKnobDark = Color(0xFF202224)
private val PhDarkInk = Color(0xFF231F1D)
private val PhCream = Color(0xFFFFD1A3)
private val PhBrownDark = Color(0xFF5D2A09)

private data class PhaserPresetSpec(
    val name: String,
    val rateHz: Float,
    val depth: Float,
    val feedback: Float,
    val mix: Float
)

private val GRAND_PHASER_PRESETS = listOf(
    PhaserPresetSpec("Phase 90", 1.2f, 0.72f, 0.48f, 0.50f),
    PhaserPresetSpec("Slow Jet", 0.35f, 0.85f, 0.68f, 0.55f),
    PhaserPresetSpec("Deep Sweep", 0.75f, 0.95f, 0.75f, 0.60f),
    PhaserPresetSpec("Funk Bubble", 2.8f, 0.80f, 0.58f, 0.50f),
    PhaserPresetSpec("Wide Shimmer", 0.55f, 0.60f, 0.35f, 0.40f),
    PhaserPresetSpec("Subtle Warm", 0.25f, 0.45f, 0.25f, 0.32f)
)

/**
 * Vintage Boutique Matte-Orange "Grand Phaser" Faceplate matched 1:1 to IMG-20261229-WA5805:
 * - Slim dark charcoal header: "Effects / Phaser", glowing ON switch, Track mic pill, Preset dropdown
 * - Vivid matte-orange body:
 *   - Left: Multi-wave LFO visualizer (live with rate/depth) + LFO / 4-POLE ALL-PASS / [1][2][3][4] selector
 *   - Center: Huge Phase 90 SPEED knob with dense white/dark tick ring (0.05..20 Hz) + dark "1.2 Hz" pill
 *   - Right: ON red LED, horizontal IN/OUT meters with dB scale, COLOR (− Darker / + Brighter) rocker + crossing curve
 * - Bottom strip: Wide dark BYPASS button, MIX slider with ruler ticks & white slotted cap + "50%" pill,
 *   3 subtle icon buttons (Sine depth toggle / Link / Preset cycle)
 */
@Composable
fun GrandPhaserOrangeFaceplate(
    enabled: Boolean,
    trackName: String,
    rateHz: Float,
    depth: Float,
    feedback: Float,
    mix: Float,
    peakLevel: Float,
    onToggleEnabled: () -> Unit,
    onRate: (Float) -> Unit,
    onDepth: (Float) -> Unit,
    onFeedback: (Float) -> Unit,
    onMix: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var presetMenuOpen by remember { mutableStateOf(false) }
    var selectedPreset by remember { mutableStateOf("Phase 90") }
    var stageIdx by remember { mutableIntStateOf(3) } // 0..3 -> buttons 1..4
    var linkColor by remember { mutableStateOf(false) }

    val inDbText = if (peakLevel <= 0.001f) "-∞ dB" else String.format("%.1f dB", 20f * log10(peakLevel.coerceAtLeast(0.001f)))
    val outLevel = (peakLevel * if (enabled) 0.90f else 1f).coerceIn(0f, 1f)
    val outDbText = if (outLevel <= 0.001f) "-∞ dB" else String.format("%.1f dB", 20f * log10(outLevel.coerceAtLeast(0.001f)))

    // Log-scale rate mapping: 0.05 Hz .. 20 Hz
    val minLogR = ln(0.05f)
    val maxLogR = ln(20f)
    val speedNorm = ((ln(rateHz.coerceIn(0.05f, 20f)) - minLogR) / (maxLogR - minLogR)).coerceIn(0f, 1f)
    val speedLabel = when {
        rateHz >= 10f -> String.format("%.0f Hz", rateHz)
        rateHz >= 1f -> String.format("%.1f Hz", rateHz)
        else -> String.format("%.2f Hz", rateHz)
    }

    val applyPreset: (PhaserPresetSpec) -> Unit = { p ->
        selectedPreset = p.name
        onRate(p.rateHz)
        onDepth(p.depth)
        onFeedback(p.feedback)
        onMix(p.mix)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PhOrangeMain)
    ) {
        // ── 1. DARK CHARCOAL TOP TITLE STRIP (30dp) ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .background(PhBarDark)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Effects / ", fontSize = 9.5.sp, color = Color(0xFF9EA6B2))
                Text("Phaser", fontFamily = SpaceGroteskFont, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color.White)

                Box(Modifier.width(1.dp).height(14.dp).background(Color(0xFF39404A)))

                // Glowing amber ON pill toggle
                Row(
                    modifier = Modifier
                        .height(19.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (enabled) Color(0xFF3A2414) else Color(0xFF282E36))
                        .border(0.9.dp, if (enabled) PhOrangeTop else Color(0xFF474E59), RoundedCornerShape(10.dp))
                        .clickable(onClick = onToggleEnabled)
                        .padding(horizontal = 7.dp)
                        .testTag("grand_phaser_on_pill"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .shadow(if (enabled) 5.dp else 0.dp, CircleShape, ambientColor = Color(0xFFFF5511), spotColor = Color(0xFFFF5511))
                            .clip(CircleShape)
                            .background(if (enabled) Color(0xFFFF5C1A) else Color(0xFF5A616C))
                    )
                    Text(
                        text = if (enabled) "ON" else "OFF",
                        fontSize = 7.4.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (enabled) Color.White else Color(0xFF9EA6B2)
                    )
                }

                Box(Modifier.width(1.dp).height(14.dp).background(Color(0xFF39404A)))

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(Icons.Filled.Mic, contentDescription = null, tint = Color(0xFFD0D6DE), modifier = Modifier.size(11.dp))
                    Text(trackName, fontSize = 9.sp, color = Color(0xFFDDE2E8), maxLines = 1)
                }

                Box {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { presetMenuOpen = true }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("grand_phaser_preset_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text("Preset:", fontSize = 9.sp, color = Color(0xFF8C96A5))
                        Text(selectedPreset, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                    DropdownMenu(
                        expanded = presetMenuOpen,
                        onDismissRequest = { presetMenuOpen = false },
                        modifier = Modifier.background(PhBarDark).border(0.9.dp, PhOrangeTop)
                    ) {
                        GRAND_PHASER_PRESETS.forEach { preset ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = preset.name,
                                        color = if (preset.name == selectedPreset) PhOrangeTop else TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = if (preset.name == selectedPreset) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    presetMenuOpen = false
                                    applyPreset(preset)
                                }
                            )
                        }
                    }
                }
            }
        }

        // ── 2. VIVID MATTE-ORANGE PEDAL BODY ──
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(PhOrangeTop, PhOrangeMain, PhOrangeDeep))
                )
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // LEFT: Multi-Wave LFO Visualizer + 4-Pole Stage Selector
                Column(
                    modifier = Modifier
                        .weight(0.32f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        val w = size.width
                        val h = size.height
                        val cy = h * 0.50f

                        // Vertical faint grid lines
                        for (i in 1..6) {
                            val gx = w * i / 7f
                            drawLine(PhBrownDark.copy(alpha = 0.25f), Offset(gx, h * 0.08f), Offset(gx, h * 0.92f), 0.7.dp.toPx())
                        }
                        // Dotted subtle baseline ticks
                        for (gx in 12..w.toInt() step 18) {
                            drawCircle(PhBrownDark.copy(alpha = 0.20f), 0.8.dp.toPx(), Offset(gx.toFloat(), cy + h * 0.24f))
                        }

                        // Multi-layered sine LFO envelopes responding to depth & rateHz
                        val freqVis = (1.1f + speedNorm * 2.2f)
                        val amp = h * (0.20f + depth.coerceIn(0f, 1f) * 0.22f)
                        val whiteWave = Path()
                        val darkWave = Path()
                        val fillWave = Path()
                        val creamWave = Path()
                        val steps = 60
                        for (i in 0..steps) {
                            val t = i.toFloat() / steps
                            val x = t * w
                            val env = sin(t * PI).toFloat()
                            val yW = cy - sin(t * 2f * PI.toFloat() * freqVis) * amp * (0.65f + 0.35f * env)
                            val yD = cy - sin(t * 2f * PI.toFloat() * freqVis + 1.0f) * (amp * 0.72f)
                            val yC = cy + sin(t * 2f * PI.toFloat() * freqVis + 0.5f) * (amp * 0.85f)
                            if (i == 0) {
                                whiteWave.moveTo(x, yW)
                                darkWave.moveTo(x, yD)
                                creamWave.moveTo(x, yC)
                                fillWave.moveTo(x, cy)
                                fillWave.lineTo(x, yC)
                            } else {
                                whiteWave.lineTo(x, yW)
                                darkWave.lineTo(x, yD)
                                creamWave.lineTo(x, yC)
                                fillWave.lineTo(x, yC)
                            }
                        }
                        fillWave.lineTo(w, cy)
                        fillWave.close()

                        drawPath(fillWave, PhBrownDark.copy(alpha = 0.22f))
                        drawPath(darkWave, PhDarkInk.copy(alpha = 0.75f), style = Stroke(1.3.dp.toPx(), cap = StrokeCap.Round))
                        drawPath(creamWave, PhCream.copy(alpha = 0.65f), style = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round))
                        drawPath(whiteWave, Color.White.copy(alpha = 0.90f), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))

                        // Subtle horizontal hairline
                        drawLine(PhBrownDark.copy(alpha = 0.35f), Offset(0f, cy), Offset(w, cy), 0.7.dp.toPx())

                        // Two signature white/dark node markers
                        val n1t = 0.44f
                        val n1y = cy - sin(n1t * 2f * PI.toFloat() * freqVis) * amp * (0.65f + 0.35f * sin(n1t * PI).toFloat())
                        drawCircle(PhDarkInk, 4.dp.toPx(), Offset(n1t * w, n1y))
                        drawCircle(Color.White, 2.5.dp.toPx(), Offset(n1t * w, n1y))

                        val n2t = 0.78f
                        val n2y = cy - sin(n2t * 2f * PI.toFloat() * freqVis + 1.0f) * (amp * 0.72f)
                        drawCircle(PhDarkInk, 3.6.dp.toPx(), Offset(n2t * w, n2y))
                        drawCircle(Color.White.copy(alpha = 0.8f), 2.dp.toPx(), Offset(n2t * w, n2y))
                    }

                    // LFO Label & Stage Buttons [1] [2] [3] [4]
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("LFO", fontFamily = SpaceGroteskFont, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = PhCream.copy(alpha = 0.9f), lineHeight = 12.sp)
                        Text("${(stageIdx + 1)}-POLE ALL-PASS", fontSize = 6.2.sp, fontWeight = FontWeight.Bold, color = PhDarkInk.copy(alpha = 0.8f), lineHeight = 7.sp)
                        Text("STEREO • ${(stageIdx + 1) * 15}°", fontSize = 5.8.sp, color = PhDarkInk.copy(alpha = 0.7f), lineHeight = 6.5.sp)
                        Spacer(Modifier.height(1.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            for (i in 0..3) {
                                val sel = i == stageIdx
                                Box(
                                    modifier = Modifier
                                        .width(22.dp)
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(if (sel) PhCream.copy(alpha = 0.45f) else PhDarkInk.copy(alpha = 0.78f))
                                        .border(0.7.dp, if (sel) Color.White else PhDarkInk, RoundedCornerShape(3.dp))
                                        .clickable {
                                            stageIdx = i
                                            onDepth((0.35f + i * 0.2f).coerceIn(0.2f, 1f))
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${i + 1}",
                                        fontSize = 6.8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (sel) PhDarkInk else PhCream
                                    )
                                }
                            }
                        }
                    }
                }

                // CENTER: HUGE Iconic Phase 90 SPEED Rotary Knob (tap to zoom!)
                var showPhaserZoom by remember { mutableStateOf(false) }
                if (showPhaserZoom) {
                    PedalZoomKnobDialog(
                        label = "SPEED",
                        valueText = speedLabel,
                        norm = speedNorm,
                        defaultNorm = 0.45f,
                        accentColor = PhOrangeTop,
                        onNormChange = { n ->
                            onRate(exp(minLogR + n * (maxLogR - minLogR)).coerceIn(0.05f, 20f))
                        },
                        onDismiss = { showPhaserZoom = false }
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(0.38f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Phase90GiantSpeedKnob(
                        norm = speedNorm,
                        onNormChange = { n ->
                            onRate(exp(minLogR + n * (maxLogR - minLogR)).coerceIn(0.05f, 20f))
                        },
                        onTapZoom = { showPhaserZoom = true }
                    )
                    Text(
                        text = "SPEED",
                        fontFamily = SpaceGroteskFont,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp,
                        color = PhDarkInk
                    )
                    Spacer(Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(PhKnobDark)
                            .border(0.8.dp, Color(0xFF0F1012), RoundedCornerShape(5.dp))
                            .clickable { showPhaserZoom = true }
                            .padding(horizontal = 16.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = speedLabel,
                            fontFamily = JetBrainsMonoFont,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                // RIGHT: ON LED + Horizontal IN/OUT Meters + COLOR Rocker & Crossing Phase Curve
                Column(
                    modifier = Modifier
                        .weight(0.30f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top LED + IN/OUT bars
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .shadow(if (enabled) 6.dp else 0.dp, CircleShape, ambientColor = Color(0xFFFF3322), spotColor = Color(0xFFFF3322))
                                    .clip(CircleShape)
                                    .background(if (enabled) Color(0xFFFF4532) else Color(0xFF6B2F12))
                                    .border(0.8.dp, Color(0x88FFFFFF), CircleShape)
                            )
                            Text("ON", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = PhDarkInk)
                        }
                        PhaserMiniMeterRow("IN", peakLevel, inDbText)
                        PhaserMiniMeterRow("OUT", outLevel, outDbText)
                    }

                    // COLOR Rocker (- Darker / + Brighter) + Crossing Curve Plot
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = "COLOR",
                            fontFamily = SpaceGroteskFont,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = PhDarkInk
                        )
                        Row(
                            modifier = Modifier
                                .height(22.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .border(0.8.dp, PhDarkInk, RoundedCornerShape(5.dp))
                        ) {
                            // Darker (-)
                            Box(
                                modifier = Modifier
                                    .width(34.dp)
                                    .fillMaxHeight()
                                    .background(PhKnobDark)
                                    .clickable {
                                        val nextFb = (feedback - 0.12f).coerceIn(0.05f, 0.90f)
                                        onFeedback(nextFb)
                                        if (linkColor) onDepth((depth - 0.08f).coerceIn(0.1f, 1f))
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("−", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                            // Brighter (+)
                            Box(
                                modifier = Modifier
                                    .width(34.dp)
                                    .fillMaxHeight()
                                    .background(PhCream)
                                    .clickable {
                                        val nextFb = (feedback + 0.12f).coerceIn(0.05f, 0.90f)
                                        onFeedback(nextFb)
                                        if (linkColor) onDepth((depth + 0.08f).coerceIn(0.1f, 1f))
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("+", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PhDarkInk)
                            }
                        }
                        Row(
                            modifier = Modifier.width(68.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Darker", fontSize = 5.8.sp, color = PhDarkInk.copy(alpha = 0.85f))
                            Text("Brighter", fontSize = 5.8.sp, color = PhDarkInk.copy(alpha = 0.85f))
                        }

                        // Crossing Phase Filter Curve Box
                        Canvas(
                            modifier = Modifier
                                .width(74.dp)
                                .height(26.dp)
                        ) {
                            val w = size.width
                            val h = size.height
                            drawLine(PhBrownDark.copy(alpha = 0.5f), Offset(0f, h - 1f), Offset(w, h - 1f), 1f)
                            drawLine(PhBrownDark.copy(alpha = 0.5f), Offset(0f, 0f), Offset(0f, h), 1f)
                            val tilt = feedback.coerceIn(0f, 1f)
                            val pDark = Path()
                            val pDash = Path()
                            val dash = PathEffect.dashPathEffect(floatArrayOf(4f, 3f), 0f)
                            for (i in 0..24) {
                                val t = i / 24f
                                val x = t * w
                                val y1 = h * (0.18f + (0.70f * (1f - kotlin.math.exp(-t * 3f))) * (0.65f + 0.35f * tilt))
                                val y2 = h * (0.85f - 0.65f * sin(t * PI).toFloat() * (0.6f + 0.4f * tilt))
                                if (i == 0) {
                                    pDark.moveTo(x, y1)
                                    pDash.moveTo(x, y2)
                                } else {
                                    pDark.lineTo(x, y1)
                                    pDash.lineTo(x, y2)
                                }
                            }
                            drawPath(pDash, Color.White.copy(alpha = 0.78f), style = Stroke(1.dp.toPx(), pathEffect = dash))
                            drawPath(pDark, PhDarkInk, style = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round))
                        }
                    }
                }
            }

            // ── 3. BOTTOM PEDAL CONTROLS STRIP: BYPASS | MIX Ruler Slider | 50% | Mini Icons ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Wide Matte-Charcoal BYPASS Switch
                val bypassed = !enabled
                Row(
                    modifier = Modifier
                        .width(104.dp)
                        .height(30.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(PhKnobDark)
                        .border(0.9.dp, if (bypassed) Color.White else Color(0xFF141414), RoundedCornerShape(5.dp))
                        .clickable(onClick = onToggleEnabled)
                        .padding(horizontal = 10.dp)
                        .testTag("grand_phaser_bypass_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (bypassed) Color(0xFFFFB240) else Color.Transparent)
                            .border(1.dp, if (bypassed) Color.White else Color(0xFF5D626A), CircleShape)
                    )
                    Text(
                        text = if (bypassed) "BYPASSED" else "BYPASS",
                        fontFamily = SpaceGroteskFont,
                        fontSize = 8.4.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = if (bypassed) Color(0xFFFFB240) else Color.White
                    )
                }

                Text("MIX", fontFamily = SpaceGroteskFont, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = PhDarkInk)

                // Ruler MIX Slider with large crisp white slotted circular cap
                val curOnMix by rememberUpdatedState(onMix)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                        .pointerInput(Unit) {
                            detectTapGestures { pos ->
                                curOnMix((pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                            }
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                curOnMix((change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val cy = size.height * 0.38f
                        val r = 7.dp.toPx()
                        val endX = (w - r).coerceAtLeast(r + 1f)
                        val tx = r + mix.coerceIn(0f, 1f) * (endX - r)

                        // Dark groove & active tail
                        drawLine(PhBrownDark.copy(0.65f), Offset(r, cy), Offset(endX, cy), 3.dp.toPx(), StrokeCap.Round)
                        drawLine(PhDarkInk, Offset(r, cy), Offset(tx, cy), 3.dp.toPx(), StrokeCap.Round)

                        // Ruler tick marks beneath groove
                        val ticks = 20
                        for (i in 0..ticks) {
                            val x = r + (i.toFloat() / ticks) * (endX - r)
                            val major = i % 5 == 0
                            drawLine(
                                PhDarkInk.copy(alpha = if (major) 0.85f else 0.45f),
                                Offset(x, cy + 5.dp.toPx()),
                                Offset(x, cy + if (major) 10.dp.toPx() else 7.5.dp.toPx()),
                                if (major) 1.1.dp.toPx() else 0.7.dp.toPx()
                            )
                        }

                        // Large crisp white vintage dial thumb with dark border & vertical slot
                        drawCircle(PhDarkInk, r + 1.1.dp.toPx(), Offset(tx, cy))
                        drawCircle(Color.White, r - 0.3.dp.toPx(), Offset(tx, cy))
                        drawLine(PhDarkInk, Offset(tx, cy - 4.dp.toPx()), Offset(tx, cy + 4.dp.toPx()), 1.5.dp.toPx(), StrokeCap.Round)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("0%", fontSize = 5.6.sp, fontWeight = FontWeight.Bold, color = PhDarkInk.copy(0.8f))
                        Text("100%", fontSize = 5.6.sp, fontWeight = FontWeight.Bold, color = PhDarkInk.copy(0.8f))
                    }
                }

                // Dark "50%" Readout Badge
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(22.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(PhKnobDark),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${(mix * 100f).roundToInt()}%",
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 8.4.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                // 3 Mini Icon Buttons (Wave Depth / Link Color / Preset Cycle)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    PhaserIconBox(active = depth > 0.75f, onClick = {
                        onDepth(if (depth > 0.75f) 0.45f else 0.90f)
                    }) {
                        Canvas(modifier = Modifier.size(13.dp)) {
                            val p = Path().apply {
                                moveTo(0f, size.height / 2f)
                                cubicTo(size.width * 0.25f, 0f, size.width * 0.35f, 0f, size.width * 0.5f, size.height / 2f)
                                cubicTo(size.width * 0.65f, size.height, size.width * 0.75f, size.height, size.width, size.height / 2f)
                            }
                            drawPath(p, PhDarkInk, style = Stroke(1.3.dp.toPx(), cap = StrokeCap.Round))
                        }
                    }
                    PhaserIconBox(active = linkColor, onClick = { linkColor = !linkColor }) {
                        Icon(Icons.Filled.Link, contentDescription = "Link", tint = PhDarkInk, modifier = Modifier.size(13.dp))
                    }
                    PhaserIconBox(active = false, onClick = {
                        val idx = GRAND_PHASER_PRESETS.indexOfFirst { it.name == selectedPreset }
                        applyPreset(GRAND_PHASER_PRESETS[(idx + 1) % GRAND_PHASER_PRESETS.size])
                    }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Next Preset", tint = PhDarkInk, modifier = Modifier.size(13.dp))
                    }
                }
            }
        }

        // ── 4. BOTTOM DARK STATUS STRIP (16dp) ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
                .background(PhBarDark)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("GRAND PHASER", fontSize = 6.2.sp, letterSpacing = 0.8.sp, color = Color(0xFF8C96A5))
            Text("v3.5 • STEREO", fontFamily = JetBrainsMonoFont, fontSize = 6.2.sp, color = Color(0xFF8C96A5))
        }
    }
}

@Composable
private fun Phase90GiantSpeedKnob(
    norm: Float,
    onNormChange: (Float) -> Unit,
    onTapZoom: () -> Unit
) {
    val curNorm by rememberUpdatedState(norm)
    val curOnNorm by rememberUpdatedState(onNormChange)
    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = Modifier
            .size(126.dp)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onTapZoom() })
            }
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    curOnNorm((curNorm - drag.y / 140f).coerceIn(0f, 1f))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(124.dp)) {
            val r = size.minDimension / 2f
            val c = Offset(size.width / 2f, size.height / 2f)

            // Outer radial scale labels matching reference photo
            val labels = listOf(
                0f to "0.05", 0.14f to "0.1", 0.28f to "0.5", 0.41f to "1",
                0.52f to "1", 0.63f to "2", 0.76f to "5", 0.88f to "10", 1f to "20"
            )
            val lblR = r - 7.dp.toPx()
            labels.forEach { (f, txt) ->
                val ang = Math.toRadians((135f + f * 270f).toDouble())
                val tm = textMeasurer.measure(
                    txt,
                    TextStyle(color = PhDarkInk.copy(alpha = 0.9f), fontSize = 6.sp, fontWeight = FontWeight.SemiBold, fontFamily = JetBrainsMonoFont)
                )
                drawText(
                    tm,
                    topLeft = Offset(
                        c.x + cos(ang).toFloat() * lblR - tm.size.width / 2f,
                        c.y + sin(ang).toFloat() * lblR - tm.size.height / 2f
                    )
                )
            }

            // Dense rectangular radial tick ring (white lit up to current value, dark above)
            val tickCount = 38
            val outerTickR = r - 15.dp.toPx()
            val innerTickR = r - 21.dp.toPx()
            for (i in 0 until tickCount) {
                val frac = i.toFloat() / (tickCount - 1)
                val ang = Math.toRadians((135f + frac * 270f).toDouble())
                val lit = frac <= norm + 0.01f
                drawLine(
                    color = if (lit) Color.White else PhBrownDark.copy(alpha = 0.8f),
                    start = Offset(c.x + cos(ang).toFloat() * innerTickR, c.y + sin(ang).toFloat() * innerTickR),
                    end = Offset(c.x + cos(ang).toFloat() * outerTickR, c.y + sin(ang).toFloat() * outerTickR),
                    strokeWidth = if (i % 6 == 0) 2.2.dp.toPx() else 1.6.dp.toPx(),
                    cap = StrokeCap.Butt
                )
            }

            // Big matte charcoal knob body + shadow bevel
            val capR = r - 24.dp.toPx()
            drawCircle(PhDarkInk.copy(alpha = 0.45f), capR + 2.dp.toPx(), Offset(c.x, c.y + 3.dp.toPx()))
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFF33363A), PhKnobDark, Color(0xFF141517)), Offset(c.x - capR * 0.25f, c.y - capR * 0.3f), capR * 1.4f),
                radius = capR,
                center = c
            )
            drawCircle(Color(0xFF45494F), capR, c, style = Stroke(1.dp.toPx()))

            // Sharp white pointer needle
            val ang = Math.toRadians((135f + norm * 270f).toDouble())
            drawLine(
                Color.White,
                Offset(c.x, c.y),
                Offset(c.x + cos(ang).toFloat() * (capR * 0.90f), c.y + sin(ang).toFloat() * (capR * 0.90f)),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun PhaserMiniMeterRow(label: String, level: Float, dbText: String) {
    val norm = level.coerceIn(0f, 1f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(label, fontSize = 6.2.sp, fontWeight = FontWeight.Bold, color = PhDarkInk)
        Box(
            modifier = Modifier
                .width(58.dp)
                .height(8.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(PhBrownDark.copy(alpha = 0.45f))
                .border(0.6.dp, PhDarkInk.copy(0.6f), RoundedCornerShape(2.dp))
                .padding(1.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val segs = 14
                val gap = 1.dp.toPx()
                val segW = (size.width - gap * (segs - 1)) / segs
                val lit = (norm * segs).roundToInt()
                for (i in 0 until segs) {
                    drawRect(
                        color = if (i < lit) Color.White.copy(alpha = 0.9f) else Color.Transparent,
                        topLeft = Offset(i * (segW + gap), 0f),
                        size = Size(segW, size.height)
                    )
                }
            }
        }
        Text(
            text = dbText,
            fontFamily = JetBrainsMonoFont,
            fontSize = 6.4.sp,
            fontWeight = FontWeight.Bold,
            color = PhDarkInk,
            modifier = Modifier.width(34.dp)
        )
    }
}

@Composable
private fun PhaserIconBox(active: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) PhCream.copy(alpha = 0.6f) else Color.Transparent)
            .border(0.9.dp, PhDarkInk.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
