package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.components.RotaryKnob
import com.example.ui.theme.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Matte Audio Evolution Mobile faceplate helpers
@Composable
private fun ExtTogglePill(
    label: String,
    active: Boolean,
    color: Color = AccentAmber,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 28.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (active) color.copy(alpha = 0.25f) else Color(0xFF1E1E1E))
            .border(1.dp, if (active) color else Color(0xFF4A4A4A), RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) color else TextSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun ExtSectionHeader(title: String, accent: Color = AccentAmber) {
    Text(
        text = title,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.9.sp,
        color = accent,
        maxLines = 1
    )
}

// 1. VINTAGE (Warm Tape / Vinyl Lo-Fi)
@Composable
internal fun VintageEditor(p: VintageParams, onChange: (VintageParams) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF211E1A))
            .border(1.dp, Color(0xFF4F3E28), RoundedCornerShape(4.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "VINTAGE TAPE & VINYL",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AccentAmber,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    "Analog tape warmth, pitch wow/flutter, harmonic saturation & soft vinyl hiss",
                    fontSize = 10.sp,
                    color = TextSecondary
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF14110E))
                    .border(1.dp, AccentAmber.copy(alpha = 0.5f), RoundedCornerShape(3.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    "DRIVE ${(p.drive * 100).toInt()}% • WOW ${(p.wowFlutter * 100).toInt()}%",
                    fontSize = 10.sp,
                    color = AccentAmber,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // Warm analog tape reel visual
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RotaryKnob("Warmth", p.warmth, 0f..1f, 0.55f, { onChange(p.copy(warmth = it)) }, AccentAmber, 60.dp, "${(p.warmth * 100).toInt()}%")
            RotaryKnob("Wow/Flut", p.wowFlutter, 0f..1f, 0.30f, { onChange(p.copy(wowFlutter = it)) }, Color(0xFFD97706), 60.dp, "${(p.wowFlutter * 100).toInt()}%")
            RotaryKnob("Drive", p.drive, 0f..1f, 0.35f, { onChange(p.copy(drive = it)) }, Color(0xFFEF6C00), 60.dp, "${(p.drive * 100).toInt()}%")
            RotaryKnob("Vinyl Hiss", p.hiss, 0f..0.6f, 0.12f, { onChange(p.copy(hiss = it)) }, Color(0xFFF0B46E), 60.dp, "${(p.hiss * 100).toInt()}%")
            RotaryKnob("Mix", p.mix, 0f..1f, 0.65f, { onChange(p.copy(mix = it)) }, AccentGreen, 60.dp, "${(p.mix * 100).toInt()}%")
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(Brush.horizontalGradient(listOf(Color(0xFF78350F), AccentAmber, Color(0xFF78350F))))
        )
    }
}

// 2. H-DELAY ANALOG (Amber horizontal faceplate matching IMG_ec42961f...jpg)
@Composable
internal fun HDelayEditor(p: HDelayParams, onChange: (HDelayParams) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF1D1D1D))
            .border(1.dp, Color(0xFF4A4A4A), RoundedCornerShape(4.dp))
    ) {
        // Dark metallic top strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF282828))
                .padding(horizontal = 12.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "H-DELAY HYBRID ANALOG",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = AccentAmber,
                letterSpacing = 1.sp
            )
            Text(
                if (p.pingPong) "MODE: PING-PONG" else "MODE: STEREO",
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                color = AccentGreen
            )
        }

        // Bold amber faceplate (inside dark matte chassis)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFD97706), Color(0xFFB45309))
                    )
                )
                .border(1.dp, Color(0xFF78350F), RoundedCornerShape(4.dp))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            // Top row: Giant DELAY | LCD Display | Giant FEEDBACK | Analog toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF1A140F).copy(alpha = 0.85f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    RotaryKnob(
                        "DELAY", p.timeMs, 30f..1400f, 320f,
                        { onChange(p.copy(timeMs = it)) },
                        AccentAmber, 66.dp, "${p.timeMs.toInt()}ms"
                    )
                }

                // Black LCD readout box
                Column(
                    modifier = Modifier
                        .width(146.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF101010))
                        .border(1.dp, Color(0xFF3E3E3E), RoundedCornerShape(4.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "${p.timeMs.toInt()}",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = AccentAmber
                    )
                    Text(
                        "MS  •  FB ${(p.feedback * 100).toInt()}%",
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        color = TextSecondary
                    )
                    ExtTogglePill(
                        label = if (p.pingPong) "PING-PONG ON" else "PING-PONG OFF",
                        active = p.pingPong,
                        color = AccentAmber,
                        onClick = { onChange(p.copy(pingPong = !p.pingPong)) }
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF1A140F).copy(alpha = 0.85f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    RotaryKnob(
                        "FEEDBACK", p.feedback, 0f..0.92f, 0.42f,
                        { onChange(p.copy(feedback = it)) },
                        AccentAmber, 66.dp, "${(p.feedback * 100).toInt()}%"
                    )
                }

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF1A140F).copy(alpha = 0.85f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RotaryKnob(
                        "ANALOG", p.analog, 0f..1f, 0.45f,
                        { onChange(p.copy(analog = it)) },
                        Color(0xFFFBBF24), 48.dp, "${(p.analog * 100).toInt()}%"
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // Bottom row: Lo-Cut, Hi-Cut, Mod Rate, Mod Depth, Dry/Wet Mix
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF1A140F).copy(alpha = 0.88f))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RotaryKnob("LoCut", p.lowCutHz, 40f..1200f, 120f, { onChange(p.copy(lowCutHz = it)) }, AccentAmber, 48.dp, "${p.lowCutHz.toInt()}Hz")
                RotaryKnob("HiCut", p.highCutHz, 1200f..14000f, 6500f, { onChange(p.copy(highCutHz = it)) }, AccentAmber, 48.dp, String.format("%.1fk", p.highCutHz / 1000f))
                RotaryKnob("Mod Rate", p.modRate, 0.05f..6f, 0.6f, { onChange(p.copy(modRate = it)) }, AccentCyan, 48.dp, String.format("%.2fHz", p.modRate))
                RotaryKnob("Mod Depth", p.modDepth, 0f..1f, 0.25f, { onChange(p.copy(modDepth = it)) }, AccentCyan, 48.dp, "${(p.modDepth * 100).toInt()}%")
                RotaryKnob("Dry/Wet", p.mix, 0f..1f, 0.35f, { onChange(p.copy(mix = it)) }, AccentGreen, 52.dp, "${(p.mix * 100).toInt()}%")
            }
        }
    }
}

// 3. MULTI PHILTER (Pattern filter + curve + interactive XY pad matching IMG_92e60512...png)
@Composable
internal fun LovePhilterEditor(p: LovePhilterParams, onChange: (LovePhilterParams) -> Unit) {
    val modeNames = listOf("LP", "BP", "HP")
    val currentOnChange by rememberUpdatedState(onChange)
    val currentP by rememberUpdatedState(p)

    Row(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF1F2224))
            .border(1.dp, Color(0xFF42484C), RoundedCornerShape(4.dp))
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Left side: Filter controls + orange pattern modulation curve
        Column(
            modifier = Modifier
                .weight(1.45f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF282C2E), RoundedCornerShape(3.dp))
                    .border(1.dp, Color(0xFF454B4F), RoundedCornerShape(3.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    ExtSectionHeader("FILTER", AccentAmber)
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        modeNames.forEachIndexed { idx, name ->
                            ExtTogglePill(name, p.mode == idx, AccentAmber) {
                                onChange(p.copy(mode = idx))
                            }
                        }
                    }
                }
                RotaryKnob("ENV", p.envAmt, 0f..1f, 0.35f, { onChange(p.copy(envAmt = it)) }, AccentAmber, 44.dp, "${(p.envAmt * 100).toInt()}%")
                RotaryKnob("CUT", p.cutoff, 0f..1f, 0.58f, { onChange(p.copy(cutoff = it)) }, AccentAmber, 44.dp, "${(120 + p.cutoff * 11880).toInt()}Hz")
                RotaryKnob("RES", p.resonance, 0f..0.95f, 0.42f, { onChange(p.copy(resonance = it)) }, AccentAmber, 44.dp, "${(p.resonance * 100).toInt()}%")
                RotaryKnob("DRIVE", p.drive, 0f..1f, 0.2f, { onChange(p.copy(drive = it)) }, Color(0xFFEF6C00), 44.dp, "${(p.drive * 100).toInt()}%")
                RotaryKnob("LFO", p.lfoRateHz, 0.1f..8f, 1.8f, { onChange(p.copy(lfoRateHz = it)) }, AccentGreen, 44.dp, String.format("%.1fHz", p.lfoRateHz))
                RotaryKnob("MIX", p.mix, 0f..1f, 0.85f, { onChange(p.copy(mix = it)) }, AccentGreen, 44.dp, "${(p.mix * 100).toInt()}%")
            }

            // Orange envelope pattern display matching screenshot
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF141816))
                    .border(1.dp, Color(0xFF3E4A43), RoundedCornerShape(3.dp))
                    .padding(6.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // Grid
                    for (i in 1..7) {
                        val gx = w * i / 8f
                        drawLine(Color(0xFF23302A), Offset(gx, 0f), Offset(gx, h), 1f)
                    }
                    for (j in 1..3) {
                        val gy = h * j / 4f
                        drawLine(Color(0xFF23302A), Offset(0f, gy), Offset(w, gy), 1f)
                    }
                    val depth = (0.18f + p.envAmt * 0.72f).coerceIn(0.15f, 0.92f)
                    val baseLine = h * (1f - p.cutoff * 0.75f).coerceIn(0.15f, 0.88f)
                    val peakY = (baseLine - h * depth * 0.65f).coerceAtLeast(8f)
                    val dropY = (baseLine + h * depth * 0.35f).coerceAtMost(h - 6f)

                    val pts = listOf(
                        Offset(0f, peakY),
                        Offset(w * 0.22f, dropY),
                        Offset(w * 0.22f, peakY),
                        Offset(w * 0.48f, dropY),
                        Offset(w * 0.48f, peakY),
                        Offset(w * 0.82f, baseLine),
                        Offset(w, peakY * 0.9f + baseLine * 0.1f)
                    )
                    val fillPath = Path().apply {
                        moveTo(0f, h)
                        pts.forEach { lineTo(it.x, it.y) }
                        lineTo(w, h)
                        close()
                    }
                    drawPath(fillPath, AccentAmber.copy(alpha = 0.18f))
                    val strokePath = Path().apply {
                        moveTo(pts.first().x, pts.first().y)
                        pts.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(strokePath, Color(0xFFEA8A3A), style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
                    pts.forEach { pt ->
                        drawCircle(AccentAmber, radius = 3.dp.toPx(), center = pt)
                    }
                }
                Text(
                    "PATTERN CUT  •  ${modeNames.getOrElse(p.mode) { "LP" }}  •  LFO ${String.format("%.1f", p.lfoRateHz)}Hz",
                    fontSize = 9.sp,
                    color = AccentAmber,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.align(Alignment.TopStart)
                )
            }
        }

        // Right side: Interactive XY Modulation Pad
        Column(
            modifier = Modifier
                .weight(0.9f)
                .fillMaxHeight()
                .background(Color(0xFF282C2E), RoundedCornerShape(3.dp))
                .border(1.dp, Color(0xFF454B4F), RoundedCornerShape(3.dp))
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            ExtSectionHeader("MODULATION XY PAD", AccentAmber)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF171E1B))
                    .border(1.dp, Color(0xFF4B5C54), RoundedCornerShape(3.dp))
                    .testTag("philter_xy_pad")
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val x = (offset.x / size.width).coerceIn(0f, 1f)
                            val y = (1f - offset.y / size.height).coerceIn(0f, 0.95f)
                            currentOnChange(currentP.copy(cutoff = x, resonance = y))
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val x = (change.position.x / size.width).coerceIn(0f, 1f)
                            val y = (1f - change.position.y / size.height).coerceIn(0f, 0.95f)
                            currentOnChange(currentP.copy(cutoff = x, resonance = y))
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = p.cutoff * size.width
                    val cy = (1f - p.resonance / 0.95f) * size.height
                    val mid = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(Color(0xFF2A3B33), radius = size.minDimension * 0.36f, center = mid, style = Stroke(1.5.dp.toPx()))
                    drawCircle(Color(0xFF2A3B33), radius = size.minDimension * 0.20f, center = mid, style = Stroke(1.dp.toPx()))
                    drawLine(Color(0xFF9EB3A7).copy(alpha = 0.55f), Offset(cx, 0f), Offset(cx, size.height), 1.5f)
                    drawLine(Color(0xFF9EB3A7).copy(alpha = 0.55f), Offset(0f, cy), Offset(size.width, cy), 1.5f)
                    drawCircle(AccentAmber.copy(alpha = 0.3f), radius = 14.dp.toPx(), center = Offset(cx, cy))
                    drawCircle(AccentAmber, radius = 6.dp.toPx(), center = Offset(cx, cy))
                }
            }
            Text(
                "X: ${(p.cutoff * 100).toInt()}%  •  Y: ${(p.resonance * 100).toInt()}%",
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                color = AccentAmber
            )
        }
    }
}

// 4. STUDIO REEVERB 2 (3D wireframe basket + H.Cut/L.Cut + Dry/ER/Wet sliders matching IMG_40c27b14...png)
@Composable
internal fun Reeverb2Editor(p: Reeverb2Params, onChange: (Reeverb2Params) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF232629))
            .border(1.dp, Color(0xFF454B50), RoundedCornerShape(4.dp))
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Left: 3D Wireframe Basket room visualizer
        Box(
            modifier = Modifier
                .width(156.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(3.dp))
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color(0xFF4B3D38).copy(alpha = (0.35f + (p.highCutHz / 16000f) * 0.5f).coerceIn(0.3f, 0.85f)),
                            Color(0xFF1D1A18)
                        )
                    )
                )
                .border(1.dp, Color(0xFF4E4A47), RoundedCornerShape(3.dp))
                .padding(8.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val topRx = size.width * (0.28f + p.size * 0.16f)
                val topRy = topRx * 0.34f
                val botRx = topRx * (0.62f + p.separation * 0.22f)
                val botRy = botRx * 0.34f
                val topY = cy - size.height * (0.18f + p.decay * 0.14f)
                val botY = cy + size.height * (0.18f + p.decay * 0.14f)
                val wireAlpha = (0.45f + (p.highCutHz / 16000f) * 0.50f).coerceIn(0.4f, 0.95f)
                val wireColor = Color.White.copy(alpha = wireAlpha)

                // Top & bottom ellipses
                drawOval(wireColor, Offset(cx - topRx, topY - topRy), Size(topRx * 2, topRy * 2), style = Stroke(1.6.dp.toPx()))
                drawOval(wireColor.copy(alpha = wireAlpha * 0.7f), Offset(cx - botRx, botY - botRy), Size(botRx * 2, botRy * 2), style = Stroke(1.2.dp.toPx()))
                // Middle ring
                val midRx = (topRx + botRx) * 0.5f
                val midRy = (topRy + botRy) * 0.5f
                drawOval(wireColor.copy(alpha = wireAlpha * 0.35f), Offset(cx - midRx, cy - midRy), Size(midRx * 2, midRy * 2), style = Stroke(1.dp.toPx()))

                // Vertical basket ribs
                val ribs = 16
                for (i in 0 until ribs) {
                    val ang = (2.0 * PI * i) / ribs
                    val tx = cx + cos(ang).toFloat() * topRx
                    val ty = topY + sin(ang).toFloat() * topRy
                    val bx = cx + cos(ang).toFloat() * botRx
                    val by = botY + sin(ang).toFloat() * botRy
                    drawLine(wireColor.copy(alpha = wireAlpha * 0.75f), Offset(tx, ty), Offset(bx, by), strokeWidth = 1.dp.toPx())
                }
            }
            Text(
                "H.CUT ${String.format("%.1fk", p.highCutHz / 1000f)}",
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                color = AccentAmber,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // Middle: H.CUT / L.CUT + DELAY / SIZE / DECAY / DAMP / DIFF / SEP
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(Color(0xFF2B2E32), RoundedCornerShape(3.dp))
                .border(1.dp, Color(0xFF454B50), RoundedCornerShape(3.dp))
                .verticalScroll(rememberScrollState())
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RotaryKnob("H.CUT", p.highCutHz, 1200f..16000f, 9500f, { onChange(p.copy(highCutHz = it)) }, AccentAmber, 48.dp, String.format("%.1fk", p.highCutHz / 1000f))
                RotaryKnob("L.CUT", p.lowCutHz, 40f..1200f, 180f, { onChange(p.copy(lowCutHz = it)) }, AccentAmber, 48.dp, "${p.lowCutHz.toInt()}Hz")
                RotaryKnob("DELAY", p.preDelayMs, 0f..150f, 24f, { onChange(p.copy(preDelayMs = it)) }, AccentCyan, 48.dp, "${p.preDelayMs.toInt()}ms")
                RotaryKnob("SIZE", p.size, 0.1f..1f, 0.62f, { onChange(p.copy(size = it)) }, AccentCyan, 48.dp, "${(p.size * 100).toInt()}%")
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RotaryKnob("DECAY", p.decay, 0.1f..1f, 0.58f, { onChange(p.copy(decay = it)) }, AccentAmber, 48.dp, String.format("%.1fs", 0.4f + p.decay * 5.2f))
                RotaryKnob("DAMP", p.damping, 0f..1f, 0.42f, { onChange(p.copy(damping = it)) }, AccentAmber, 48.dp, "${(p.damping * 100).toInt()}%")
                RotaryKnob("DIFF", p.diffusion, 0f..1f, 0.72f, { onChange(p.copy(diffusion = it)) }, AccentGreen, 48.dp, "${(p.diffusion * 100).toInt()}%")
                RotaryKnob("SEP", p.separation, 0f..1f, 0.80f, { onChange(p.copy(separation = it)) }, AccentGreen, 48.dp, "${(p.separation * 100).toInt()}%")
            }
        }

        // Right: Dry / ER / Wet sliders
        Column(
            modifier = Modifier
                .width(142.dp)
                .fillMaxHeight()
                .background(Color(0xFF2B2E32), RoundedCornerShape(3.dp))
                .border(1.dp, Color(0xFF454B50), RoundedCornerShape(3.dp))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            ExtSectionHeader("OUTPUT MIX", AccentAmber)
            MixSliderRow("DRY", p.dry, AccentAmber) { onChange(p.copy(dry = it)) }
            MixSliderRow("ER", p.er, AccentCyan) { onChange(p.copy(er = it)) }
            MixSliderRow("WET", p.wet, AccentGreen) { onChange(p.copy(wet = it)) }
        }
    }
}

@Composable
private fun MixSliderRow(label: String, value: Float, color: Color, onChange: (Float) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
            Text("${(value * 100).toInt()}%", fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = color)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth().height(26.dp),
            colors = SliderDefaults.colors(
                thumbColor = color,
                activeTrackColor = color,
                inactiveTrackColor = Color(0xFF161616)
            )
        )
    }
}

// 5. STEREO WIDTH (Speaker spread bar + Swap + Delay + Low/Mid/High + Out matching IMG_ed2d7f26...jpg)
@Composable
internal fun StereoWidthEditor(p: StereoWidthParams, onChange: (StereoWidthParams) -> Unit) {
    val avgPct = (((p.lowWidth + p.midWidth + p.highWidth) / 3f) * 100f).toInt().coerceIn(0, 200)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF1E2228))
            .border(1.dp, Color(0xFF3E4C5E), RoundedCornerShape(4.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top visual speaker spread meter
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF111418))
                .border(1.dp, Color(0xFF34414F), RoundedCornerShape(4.dp))
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            val spreadFrac = (avgPct / 160f).coerceIn(0.18f, 1f)
            Row(
                modifier = Modifier.fillMaxWidth(spreadFrac),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SpeakerIconBox("L")
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(22.dp)
                        .padding(horizontal = 6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF2563EB), Color(0xFF38BDF8), Color(0xFF2563EB))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "$avgPct%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0A1016),
                        fontFamily = FontFamily.Monospace
                    )
                }
                SpeakerIconBox("R")
            }
        }

        // Bottom hardware control strip matching image layout
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF222830))
                .border(1.dp, Color(0xFF3A4654), RoundedCornerShape(4.dp))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ExtSectionHeader("MODE", AccentCyan)
                ExtTogglePill(
                    label = if (p.modeSwap) "SWAP L/R" else "NORMAL",
                    active = p.modeSwap,
                    color = AccentCyan,
                    onClick = { onChange(p.copy(modeSwap = !p.modeSwap)) }
                )
            }
            RotaryKnob("DELAY", p.delayMs, 0f..35f, 12f, { onChange(p.copy(delayMs = it)) }, AccentCyan, 52.dp, String.format("%.1fms", p.delayMs))
            RotaryKnob("LOW", p.lowWidth * 100f, 0f..200f, 40f, { onChange(p.copy(lowWidth = it / 100f)) }, Color(0xFF60A5FA), 54.dp, "${(p.lowWidth * 100).toInt()}%")
            RotaryKnob("MID", p.midWidth * 100f, 0f..200f, 90f, { onChange(p.copy(midWidth = it / 100f)) }, AccentCyan, 54.dp, "${(p.midWidth * 100).toInt()}%")
            RotaryKnob("HIGH", p.highWidth * 100f, 0f..200f, 125f, { onChange(p.copy(highWidth = it / 100f)) }, Color(0xFF38BDF8), 54.dp, "${(p.highWidth * 100).toInt()}%")
            RotaryKnob("OUT", p.outputGain * 100f, 0f..150f, 100f, { onChange(p.copy(outputGain = it / 100f)) }, AccentAmber, 52.dp, "${(p.outputGain * 100).toInt()}%")
        }
    }
}

@Composable
private fun SpeakerIconBox(side: String) {
    Box(
        modifier = Modifier
            .size(width = 34.dp, height = 38.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF20252B))
            .border(1.dp, Color(0xFF5D6C7C), RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(side, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF60A5FA))
    }
}

// 6. STEALTH DELAY (Normal / Mid-Side / Ping-Pong, Ducking, Diffusion, Overdrive, Mod — IMG_a0d73c53...png)
@Composable
internal fun StealthDelayEditor(p: StealthDelayParams, onChange: (StealthDelayParams) -> Unit) {
    val modes = listOf("Normal", "Mid-Side", "Ping-Pong")
    Row(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF1A1E1B))
            .border(1.dp, Color(0xFF2E4D36), RoundedCornerShape(4.dp))
            .horizontalScroll(rememberScrollState())
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // DELAY + WIDTH + MODE
        Column(
            modifier = Modifier
                .width(128.dp)
                .fillMaxHeight()
                .background(Color(0xFF222624), RoundedCornerShape(3.dp))
                .border(1.dp, Color(0xFF39453B), RoundedCornerShape(3.dp))
                .verticalScroll(rememberScrollState())
                .padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ExtSectionHeader("DELAY", AccentGreen)
            RotaryKnob("Time", p.timeMs, 30f..1400f, 360f, { onChange(p.copy(timeMs = it)) }, AccentGreen, 50.dp, "${p.timeMs.toInt()}ms")
            MixSliderRow("Width", p.width, AccentGreen) { onChange(p.copy(width = it)) }
            modes.forEachIndexed { idx, label ->
                ExtTogglePill(label, p.mode == idx, AccentGreen, Modifier.fillMaxWidth()) {
                    onChange(p.copy(mode = idx))
                }
            }
        }

        // FEEDBACK + LOW CUT / HIGH CUT
        Column(
            modifier = Modifier
                .width(126.dp)
                .fillMaxHeight()
                .background(Color(0xFF222624), RoundedCornerShape(3.dp))
                .border(1.dp, Color(0xFF39453B), RoundedCornerShape(3.dp))
                .verticalScroll(rememberScrollState())
                .padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            ExtSectionHeader("FEEDBACK", AccentGreen)
            RotaryKnob("Fdbk", p.feedback, 0f..0.92f, 0.45f, { onChange(p.copy(feedback = it)) }, AccentGreen, 52.dp, "${(p.feedback * 100).toInt()}%")
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                RotaryKnob("LoCut", p.lowCutHz, 40f..1200f, 160f, { onChange(p.copy(lowCutHz = it)) }, AccentGreen, 40.dp, "${p.lowCutHz.toInt()}")
                RotaryKnob("HiCut", p.highCutHz, 1200f..14000f, 7200f, { onChange(p.copy(highCutHz = it)) }, AccentGreen, 40.dp, "${(p.highCutHz / 1000f).toInt()}k")
            }
        }

        // EFFECTS (Diffusion, Overdrive, Ducking)
        Column(
            modifier = Modifier
                .width(136.dp)
                .fillMaxHeight()
                .background(Color(0xFF222624), RoundedCornerShape(3.dp))
                .border(1.dp, Color(0xFF39453B), RoundedCornerShape(3.dp))
                .verticalScroll(rememberScrollState())
                .padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            ExtSectionHeader("EFFECTS", AccentGreen)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                RotaryKnob("Diffus", p.diffusion, 0f..1f, 0.35f, { onChange(p.copy(diffusion = it)) }, AccentGreen, 44.dp, "${(p.diffusion * 100).toInt()}%")
                RotaryKnob("Drive", p.overdrive, 0f..1f, 0.22f, { onChange(p.copy(overdrive = it)) }, AccentAmber, 44.dp, "${(p.overdrive * 100).toInt()}%")
            }
            RotaryKnob("Ducking", p.ducking, 0f..1f, 0.30f, { onChange(p.copy(ducking = it)) }, AccentGreen, 48.dp, "${(p.ducking * 100).toInt()}%")
        }

        // MODULATION (Cutoff, Depth, Rate + live wave box)
        Column(
            modifier = Modifier
                .width(188.dp)
                .fillMaxHeight()
                .background(Color(0xFF222624), RoundedCornerShape(3.dp))
                .border(1.dp, Color(0xFF39453B), RoundedCornerShape(3.dp))
                .verticalScroll(rememberScrollState())
                .padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ExtSectionHeader("MODULATION", AccentGreen)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                RotaryKnob("Cut", p.modCutoff, 0f..1f, 0.7f, { onChange(p.copy(modCutoff = it)) }, AccentGreen, 42.dp, "${(p.modCutoff * 100).toInt()}%")
                RotaryKnob("Depth", p.modDepth, 0f..1f, 0.3f, { onChange(p.copy(modDepth = it)) }, AccentGreen, 42.dp, "${(p.modDepth * 100).toInt()}%")
                RotaryKnob("Rate", p.modRateHz, 0.1f..6f, 0.85f, { onChange(p.copy(modRateHz = it)) }, AccentGreen, 42.dp, String.format("%.1f", p.modRateHz))
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF0C120E))
                    .border(1.dp, AccentGreen.copy(alpha = 0.4f), RoundedCornerShape(3.dp))
                    .padding(4.dp)
            ) {
                val path = Path()
                val steps = 40
                for (i in 0..steps) {
                    val x = size.width * (i / steps.toFloat())
                    val phase = (i / steps.toFloat()) * 2.0 * PI * (1.0 + p.modRateHz * 0.4)
                    val y = size.height / 2f - sin(phase).toFloat() * (size.height * 0.36f * p.modDepth.coerceAtLeast(0.12f))
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, AccentGreen, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
            }
        }

        // MIX (Dry/Wet + Output)
        Column(
            modifier = Modifier
                .width(98.dp)
                .fillMaxHeight()
                .background(Color(0xFF222624), RoundedCornerShape(3.dp))
                .border(1.dp, Color(0xFF39453B), RoundedCornerShape(3.dp))
                .verticalScroll(rememberScrollState())
                .padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            ExtSectionHeader("MIX", AccentGreen)
            RotaryKnob("Dry/Wet", p.mix, 0f..1f, 0.36f, { onChange(p.copy(mix = it)) }, AccentGreen, 50.dp, "${(p.mix * 100).toInt()}%")
            RotaryKnob("Output", p.outputGain * 100f, 0f..150f, 100f, { onChange(p.copy(outputGain = it / 100f)) }, AccentAmber, 48.dp, "${(p.outputGain * 100).toInt()}%")
        }
    }
}

// 7. Giant BandLab-style One-Knob Editor (Driver, Filter, Louder, Brighter, Wider, Smoother, Pumper)
@Composable
internal fun OneKnobBigEditor(
    title: String,
    subtitle: String,
    amount: Float,
    accent: Color,
    onChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF212121))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                fontSize = 11.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }

        RotaryKnob(
            label = "AMOUNT",
            value = amount * 100f,
            valueRange = 0f..100f,
            defaultValue = 50f,
            onValueChange = { onChange((it / 100f).coerceIn(0f, 1f)) },
            accentColor = accent,
            knobSize = 112.dp,
            valueText = "${(amount * 100).toInt()}",
            showValueInside = true
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(0.25f to "25%", 0.50f to "50%", 0.75f to "75%", 1.0f to "100%").forEach { (preset, lbl) ->
                ExtTogglePill(
                    label = lbl,
                    active = kotlin.math.abs(amount - preset) < 0.05f,
                    color = accent,
                    onClick = { onChange(preset) }
                )
            }
        }
    }
}

// 8. VOCAL HARMONIZER 2 (exact recreation of user's Screenshot_20261222-011046.png)
@Composable
internal fun VocalHarmonizer2Editor(
    p: VocalHarmonizer2Params,
    onChange: (VocalHarmonizer2Params) -> Unit,
    onAutoDetectKey: () -> Unit = {}
) {
    var selVoiceIdx by remember { mutableIntStateOf(0) }
    val safeIdx = selVoiceIdx.coerceIn(0, (p.voices.size - 1).coerceAtLeast(0))
    val selVoice = p.voices.getOrNull(safeIdx)

    Row(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF1F2227))
            .border(1.dp, Color(0xFF3E434D), RoundedCornerShape(4.dp))
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Left: Voice chips + visual orange vertical Pan/Gain voice stage with M/S toggles
        Column(
            modifier = Modifier
                .weight(1.2f)
                .fillMaxHeight()
                .background(Color(0xFF252830), RoundedCornerShape(4.dp))
                .border(1.dp, Color(0xFF454B57), RoundedCornerShape(4.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Voices", fontSize = 10.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                p.voices.forEachIndexed { idx, v ->
                    val isSel = idx == safeIdx
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isSel) Color(0xFFEB8A35) else Color(0xFF2F333B))
                            .border(1.dp, if (isSel) Color(0xFFFFCA8A) else Color(0xFF5D6472), RoundedCornerShape(4.dp))
                            .clickable { selVoiceIdx = idx }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(v.label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (isSel) ChassisDeep else TextPrimary)
                    }
                }
                if (p.voices.size < 6) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.5.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                            .clickable {
                                val presets = listOf(3, 4, 7, -5, -12, 12)
                                val nextSemi = presets[p.voices.size % presets.size]
                                val nextPan = if (p.voices.size % 2 == 0) -0.55f else 0.55f
                                onChange(p.copy(voices = p.voices + HarmonizerVoice(intervalSemitones = nextSemi, pan = nextPan)))
                                selVoiceIdx = p.voices.size
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("+", fontSize = 14.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Visual voice stage: orange vertical bars positioned by Pan & Gain!
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color(0xFF1D2026), RoundedCornerShape(3.dp))
                    .border(1.dp, Color(0xFF393E47), RoundedCornerShape(3.dp))
            ) {
                val stageW = maxWidth
                val stageH = maxHeight
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val midX = size.width / 2f
                    drawLine(Color(0xFF454B57), Offset(midX, 0f), Offset(midX, size.height), 1.dp.toPx())
                    listOf(0.15f, 0.40f, 0.65f, 0.85f).forEach { frac ->
                        drawLine(Color(0xFF31353E), Offset(0f, size.height * frac), Offset(size.width, size.height * frac), 1.dp.toPx())
                    }
                }
                Text("+6", fontSize = 8.sp, color = TextMuted, modifier = Modifier.padding(4.dp))
                Text("0", fontSize = 8.sp, color = TextMuted, modifier = Modifier.align(Alignment.CenterStart).offset(y = (-14).dp).padding(start = 4.dp))
                Text("-10", fontSize = 8.sp, color = TextMuted, modifier = Modifier.align(Alignment.BottomStart).offset(y = (-16).dp).padding(start = 4.dp))
                Text("L", fontSize = 8.sp, color = TextMuted, modifier = Modifier.align(Alignment.BottomStart).padding(6.dp))
                Text("Pan", fontSize = 8.sp, color = TextMuted, modifier = Modifier.align(Alignment.BottomCenter).padding(6.dp))
                Text("R", fontSize = 8.sp, color = TextMuted, modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp))

                p.voices.forEachIndexed { idx, v ->
                    val isSel = idx == safeIdx
                    val normX = ((v.pan + 1f) / 2f).coerceIn(0.08f, 0.92f)
                    val normGain = ((v.gainDb + 18f) / 24f).coerceIn(0.18f, 0.88f)
                    val xOff = (stageW * normX) - 20.dp
                    val barH = stageH * normGain
                    Column(
                        modifier = Modifier
                            .offset(x = xOff)
                            .align(Alignment.BottomStart)
                            .width(40.dp)
                            .clickable { selVoiceIdx = idx },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(17.dp))
                                .background(if (v.muted) Color(0xFF4B4B4B) else Color(0xFFEB8A35))
                                .border(if (isSel) 2.dp else 1.dp, if (isSel) Color.White else Color.Transparent, RoundedCornerShape(17.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(v.label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = ChassisDeep)
                        }
                        Box(
                            modifier = Modifier
                                .width(10.dp)
                                .height((barH - 36.dp).coerceAtLeast(18.dp))
                                .background(Color(0xFF8A5020))
                        )
                    }
                }
            }

            // M / S for selected voice
            if (selVoice != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ExtTogglePill("M", selVoice.muted, AccentRed) {
                        onChange(p.copy(voices = p.voices.mapIndexed { i, v -> if (i == safeIdx) v.copy(muted = !v.muted) else v }))
                    }
                    ExtTogglePill("S", selVoice.solo, AccentAmber) {
                        onChange(p.copy(voices = p.voices.mapIndexed { i, v -> if (i == safeIdx) v.copy(solo = !v.solo) else v }))
                    }
                    Text("Voice Pan ${(selVoice.pan * 100).toInt()}%", fontSize = 9.sp, color = TextSecondary)
                }
            }
        }

        // Right: Top blue Dry/Wet/Spread + Auto, Bottom orange Interval/Fine tune/Delay/Formant + Delete
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF252830), RoundedCornerShape(4.dp))
                    .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExtTogglePill(if (p.autoKey) "Auto Key: ON" else "Manual Key", p.autoKey, AccentCyan, Modifier.weight(1f)) {
                        onChange(p.copy(autoKey = !p.autoKey))
                    }
                    ExtTogglePill("AUTO KEY", true, AccentGreen, Modifier.weight(1f)) {
                        onChange(p.copy(autoKey = true))
                        onAutoDetectKey()
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RotaryKnob("Dry", p.dryDb, -24f..12f, 0f, { onChange(p.copy(dryDb = it)) }, AccentCyan, 42.dp, String.format("%.1fdB", p.dryDb))
                    RotaryKnob("Wet", p.wetDb, -24f..12f, -3f, { onChange(p.copy(wetDb = it)) }, AccentCyan, 42.dp, String.format("%.1fdB", p.wetDb))
                    RotaryKnob("Spread", p.spread * 100f, 0f..100f, 60f, { onChange(p.copy(spread = it / 100f)) }, AccentCyan, 42.dp, "${(p.spread * 100).toInt()}%")
                }
            }

            if (selVoice != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(Color(0xFF252830), RoundedCornerShape(4.dp))
                        .border(1.dp, Color(0xFFEB8A35).copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RotaryKnob("Interval", selVoice.intervalSemitones.toFloat(), -12f..12f, 4f, { val semi = it.toInt(); onChange(p.copy(voices = p.voices.mapIndexed { i, v -> if (i == safeIdx) v.copy(intervalSemitones = semi) else v })) }, Color(0xFFEB8A35), 42.dp, selVoice.label, bipolar = true)
                        RotaryKnob("Fine", selVoice.fineTuneCents, -50f..50f, 0f, { onChange(p.copy(voices = p.voices.mapIndexed { i, v -> if (i == safeIdx) v.copy(fineTuneCents = it) else v })) }, Color(0xFFEB8A35), 42.dp, "${selVoice.fineTuneCents.toInt()}ct", bipolar = true)
                        RotaryKnob("Gain", selVoice.gainDb, -18f..6f, -3f, { onChange(p.copy(voices = p.voices.mapIndexed { i, v -> if (i == safeIdx) v.copy(gainDb = it) else v })) }, Color(0xFFEB8A35), 42.dp, String.format("%.0fdB", selVoice.gainDb))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RotaryKnob("Delay", selVoice.delayMs, 0f..80f, 12f, { onChange(p.copy(voices = p.voices.mapIndexed { i, v -> if (i == safeIdx) v.copy(delayMs = it) else v })) }, Color(0xFFEB8A35), 42.dp, "${selVoice.delayMs.toInt()}ms")
                        RotaryKnob("Formant", selVoice.formantPct, 50f..150f, 100f, { onChange(p.copy(voices = p.voices.mapIndexed { i, v -> if (i == safeIdx) v.copy(formantPct = it) else v })) }, Color(0xFFEB8A35), 42.dp, "${selVoice.formantPct.toInt()}%")
                        RotaryKnob("Pan", selVoice.pan, -1f..1f, 0f, { onChange(p.copy(voices = p.voices.mapIndexed { i, v -> if (i == safeIdx) v.copy(pan = it) else v })) }, Color(0xFFEB8A35), 42.dp, "${(selVoice.pan * 100).toInt()}%", bipolar = true)
                        if (p.voices.size > 1) {
                            ExtTogglePill("DEL", false, AccentRed) {
                                onChange(p.copy(voices = p.voices.filterIndexed { i, _ -> i != safeIdx }))
                                selVoiceIdx = 0
                            }
                        }
                    }
                }
            }
        }
    }
}
