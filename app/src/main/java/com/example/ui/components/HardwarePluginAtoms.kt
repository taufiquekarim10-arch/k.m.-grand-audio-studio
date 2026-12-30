package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.SpaceGroteskFont
import kotlin.math.*

/**
 * Ultra-slim 22dp hardware wrapper bar tailored for 21:9 Sony Xperia 5 Mark III landscape height
 * (~320dp usable height after top transport bar). Keeps controls big and never cramped.
 */
@Composable
fun CompactPluginChrome(
    pluginName: String,
    badge: String,
    chassisBrush: Brush,
    borderColor: Color,
    accent: Color,
    enabled: Boolean,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    modifier: Modifier = Modifier,
    titleBarColor: Color = Color(0xFF1B1E21),
    headerControls: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(2.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(chassisBrush)
            .border(1.3.dp, borderColor, RoundedCornerShape(6.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .background(titleBarColor)
                .padding(horizontal = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(if (enabled) accent.copy(alpha = 0.25f) else Color(0xFF282C30))
                        .border(1.dp, if (enabled) accent else Color(0xFF555D66), CircleShape)
                        .clickable(onClick = onToggleEnabled),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (enabled) accent else Color(0xFF454C54))
                    )
                }
                Text(
                    text = pluginName,
                    fontFamily = SpaceGroteskFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = Color(0xFFF0F4F8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (badge.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(accent.copy(alpha = 0.18f))
                            .border(0.6.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(3.dp))
                            .padding(horizontal = 4.dp, vertical = 0.5.dp)
                    ) {
                        Text(badge, fontSize = 6.sp, fontWeight = FontWeight.Bold, color = accent, maxLines = 1)
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                headerControls()
                FlMiniPeakMeter(level = outLevel)
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.Black.copy(alpha = 0.5f)))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            content = content
        )
    }
}

/**
 * Iconic walnut wood side cheeks framing dark brushed metal (Waves OneKnob / Vintage Chorus / Phaser).
 */
@Composable
fun WoodCheekFrame(
    modifier: Modifier = Modifier,
    cheekWidth: Dp = 18.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val woodBrush = Brush.horizontalGradient(
        listOf(
            Color(0xFF3A1E0E),
            Color(0xFF6B3C20),
            Color(0xFF8A512B),
            Color(0xFF562E16),
            Color(0xFF2D160A)
        )
    )
    Row(modifier = modifier.fillMaxSize()) {
        // Left walnut wood cheek with vertical grain lines
        Box(
            modifier = Modifier
                .width(cheekWidth)
                .fillMaxHeight()
                .background(woodBrush)
                .border(0.8.dp, Color(0xFF211007))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                for (i in 1..4) {
                    val x = i * size.width / 5f
                    drawLine(Color(0x28000000), Offset(x, 0f), Offset(x + (if (i % 2 == 0) 2f else -2f), size.height), 1.2f)
                }
            }
        }
        Box(modifier = Modifier.weight(1f).fillMaxHeight(), content = content)
        // Right walnut wood cheek
        Box(
            modifier = Modifier
                .width(cheekWidth)
                .fillMaxHeight()
                .background(woodBrush)
                .border(0.8.dp, Color(0xFF211007))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                for (i in 1..4) {
                    val x = i * size.width / 5f
                    drawLine(Color(0x28000000), Offset(x, 0f), Offset(x + (if (i % 2 == 0) -2f else 2f), size.height), 1.2f)
                }
            }
        }
    }
}

/**
 * Authentic warm backlit analog VU needle meter (matches CLA-2A, H-Comp, Kramer, PuigChild).
 */
@Composable
fun WarmVuMeter(
    level: Float,
    grDb: Float = 0f,
    label: String = "VU",
    modifier: Modifier = Modifier,
    showReduction: Boolean = true
) {
    // Needle swings smoothly from -20 (left) to +3 (right)
    val norm = if (showReduction && grDb != 0f) {
        (0.76f - (abs(grDb).coerceIn(0f, 18f) / 18f) * 0.68f).coerceIn(0.06f, 0.94f)
    } else {
        (0.10f + level.coerceIn(0f, 1f) * 0.80f).coerceIn(0.08f, 0.92f)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xFF1A140D))
            .border(2.dp, Color(0xFF3E352A), RoundedCornerShape(5.dp))
            .padding(3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(3.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFFFF4D2), Color(0xFFF6D996), Color(0xFFE0B45A))
                    )
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp)) {
                val pivot = Offset(size.width * 0.5f, size.height * 1.18f)
                val r = size.height * 0.98f
                // Black safe arc (-20 to 0 VU)
                drawArc(
                    color = Color(0xFF282016),
                    startAngle = 225f,
                    sweepAngle = 62f,
                    useCenter = false,
                    topLeft = Offset(pivot.x - r, pivot.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(1.8.dp.toPx())
                )
                // Red overload arc (0 to +3 VU)
                drawArc(
                    color = Color(0xFFC9281D),
                    startAngle = 287f,
                    sweepAngle = 28f,
                    useCenter = false,
                    topLeft = Offset(pivot.x - r, pivot.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(2.8.dp.toPx())
                )
                // Scale ticks
                for (i in 0..10) {
                    val ang = (225f + i * 9f) * (PI / 180.0)
                    val p0 = Offset(pivot.x + (cos(ang) * (r - 5.dp.toPx())).toFloat(), pivot.y + (sin(ang) * (r - 5.dp.toPx())).toFloat())
                    val p1 = Offset(pivot.x + (cos(ang) * (r + 2.dp.toPx())).toFloat(), pivot.y + (sin(ang) * (r + 2.dp.toPx())).toFloat())
                    drawLine(if (i >= 7) Color(0xFFC9281D) else Color(0xFF282016), p0, p1, if (i % 2 == 0) 1.5.dp.toPx() else 0.9.dp.toPx())
                }
                // Live needle shadow + needle
                val nAng = (225f + norm * 90f) * (PI / 180.0)
                val tip = Offset(pivot.x + (cos(nAng) * (r + 3.dp.toPx())).toFloat(), pivot.y + (sin(nAng) * (r + 3.dp.toPx())).toFloat())
                drawLine(Color(0x33000000), Offset(pivot.x + 2f, pivot.y), Offset(tip.x + 2f, tip.y + 1f), 2.2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color(0xFF1A140F), pivot, tip, 1.8.dp.toPx(), cap = StrokeCap.Round)
                // Bottom black pivot cap
                drawCircle(Color(0xFF1E1A15), 7.dp.toPx(), Offset(size.width * 0.5f, size.height + 2.dp.toPx()))
            }
            Text(
                text = label,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                color = Color(0xFF3E2D1A),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
            )
            // Soft glass sheen across top
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.32f)
                    .background(Brush.verticalGradient(listOf(Color(0x38FFFFFF), Color.Transparent)))
            )
        }
    }
}

/**
 * Heavy vintage fluted bakelite knob (matches CLA-2A, Orange Comp, Hardcore, Vintage Chorus).
 */
@Composable
fun BakeliteKnob(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    displayValue: String,
    modifier: Modifier = Modifier,
    defaultValue: Float = (valueRange.start + valueRange.endInclusive) / 2f,
    size: Dp = 54.dp,
    labelColor: Color = Color(0xFF1E1812),
    pointerColor: Color = Color(0xFFF6F1E5),
    accentRing: Color = Color(0xFFFFC15E)
) {
    val curVal by rememberUpdatedState(value)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-4f)
    val norm = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (label.isNotEmpty()) {
            Text(label, fontSize = 7.2.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp, color = labelColor, maxLines = 1)
        }
        Box(
            modifier = Modifier
                .size(size)
                .pointerInput(valueRange) {
                    detectTapGestures(onDoubleTap = { onValueChange(defaultValue.coerceIn(valueRange.start, valueRange.endInclusive)) })
                }
                .pointerInput(valueRange) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        val d = -drag.y / 120f * span
                        onValueChange((curVal + d).coerceIn(valueRange.start, valueRange.endInclusive))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(this.size.width / 2f, this.size.height / 2f)
                val outerR = this.size.minDimension * 0.47f
                // Dial scale ticks
                for (i in 0..10) {
                    val a = (135f + i * 27f) * (PI / 180.0)
                    val p0 = Offset(c.x + (cos(a) * outerR * 0.86f).toFloat(), c.y + (sin(a) * outerR * 0.86f).toFloat())
                    val p1 = Offset(c.x + (cos(a) * outerR).toFloat(), c.y + (sin(a) * outerR).toFloat())
                    drawLine(labelColor.copy(alpha = 0.55f), p0, p1, 1.4.dp.toPx())
                }
                // Drop shadow + fluted dark bakelite skirt
                val capR = this.size.minDimension * 0.36f
                drawCircle(Color.Black.copy(alpha = 0.52f), capR + 2f, Offset(c.x + 1f, c.y + 2.5f))
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFF47494C), Color(0xFF1E1F21), Color(0xFF0E0F10)),
                        center = Offset(c.x - capR * 0.3f, c.y - capR * 0.3f),
                        radius = capR * 1.45f
                    ),
                    capR, c
                )
                // Fluted rim notches
                for (k in 0 until 12) {
                    val a = (k * 30f) * (PI / 180.0)
                    val dot = Offset(c.x + (cos(a) * capR * 0.90f).toFloat(), c.y + (sin(a) * capR * 0.90f).toFloat())
                    drawCircle(Color.White.copy(alpha = 0.14f), 1.4.dp.toPx(), dot)
                }
                // Machined silver center ring
                drawCircle(accentRing.copy(alpha = 0.35f), capR * 0.72f, c, style = Stroke(0.9.dp.toPx()))
                // Classic cream pointer line
                val rad = (135f + norm * 270f) * (PI / 180.0)
                val pStart = Offset(c.x + (cos(rad) * capR * 0.25f).toFloat(), c.y + (sin(rad) * capR * 0.25f).toFloat())
                val pEnd = Offset(c.x + (cos(rad) * capR * 0.90f).toFloat(), c.y + (sin(rad) * capR * 0.90f).toFloat())
                drawLine(pointerColor, pStart, pEnd, 2.6.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        if (displayValue.isNotEmpty()) {
            Text(
                displayValue,
                fontFamily = JetBrainsMonoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 7.sp,
                color = labelColor.copy(alpha = 0.92f),
                maxLines = 1
            )
        }
    }
}

/**
 * Giant centered Waves OneKnob dial with glowing ring and thick chamfered aluminum skirt.
 */
@Composable
fun GiantOneKnobDial(
    value: Float,
    onValueChange: (Float) -> Unit,
    accent: Color,
    centerBadge: String,
    modifier: Modifier = Modifier,
    size: Dp = 128.dp
) {
    val curVal by rememberUpdatedState(value)
    val norm = value.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .size(size)
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { onValueChange(0.5f) })
            }
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    onValueChange((curVal - drag.y / 145f).coerceIn(0f, 1f))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val rRing = this.size.minDimension * 0.45f
            // Outer glow
            drawCircle(
                Brush.radialGradient(listOf(accent.copy(alpha = 0.20f + norm * 0.35f), Color.Transparent), center = c, radius = this.size.minDimension * 0.56f),
                radius = this.size.minDimension * 0.54f
            )
            // Dark recessed groove
            drawArc(Color(0xFF0A0C0E), 135f, 270f, false, Offset(c.x - rRing, c.y - rRing), Size(rRing * 2, rRing * 2), style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
            // Bright glowing progress ring
            drawArc(accent, 135f, norm * 270f, false, Offset(c.x - rRing, c.y - rRing), Size(rRing * 2, rRing * 2), style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))

            // Chunky dark brushed OneKnob wheel
            val capR = this.size.minDimension * 0.35f
            drawCircle(Color.Black.copy(alpha = 0.65f), capR + 3f, Offset(c.x, c.y + 3.5f))
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFF565E66), Color(0xFF282C30), Color(0xFF141618)),
                    center = Offset(c.x - capR * 0.28f, c.y - capR * 0.30f),
                    radius = capR * 1.4f
                ),
                capR, c
            )
            drawCircle(Color(0xFF8C949C).copy(alpha = 0.55f), capR, c, style = Stroke(1.6.dp.toPx()))
            // Pointer notch
            val rad = (135f + norm * 270f) * (PI / 180.0)
            drawLine(
                accent,
                Offset(c.x + (cos(rad) * capR * 0.42f).toFloat(), c.y + (sin(rad) * capR * 0.42f).toFloat()),
                Offset(c.x + (cos(rad) * capR * 0.90f).toFloat(), c.y + (sin(rad) * capR * 0.90f).toFloat()),
                4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        Text(
            text = centerBadge,
            fontFamily = SpaceGroteskFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 18.sp,
            color = accent.copy(alpha = 0.95f)
        )
    }
}

/**
 * Bold digital LED readout panel (Waves WLM / Loudness / Limiter top display from Image 3).
 */
@Composable
fun BigDigitalLedWindow(
    label: String,
    valueText: String,
    unit: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF0A0D0F))
            .border(1.2.dp, Color(0xFF3E464E), RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(label, fontSize = 6.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = Color(0xFF94A0AA), maxLines = 1)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                valueText,
                fontFamily = JetBrainsMonoFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp,
                color = valueColor,
                maxLines = 1
            )
            if (unit.isNotEmpty()) {
                Text(unit, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = valueColor.copy(alpha = 0.72f), modifier = Modifier.padding(bottom = 3.dp))
            }
        }
    }
}

/**
 * Tall vintage silver/black vertical slider (iZotope Vinyl / Waves Q10 / Classic Rack).
 */
@Composable
fun VintageVerticalSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    displayValue: String,
    accent: Color,
    labelColor: Color = Color(0xFF1F2326),
    trackBg: Color = Color(0xFF1B1E22),
    modifier: Modifier = Modifier
) {
    val curVal by rememberUpdatedState(value)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-4f)
    val norm = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Column(
        modifier = modifier.fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, fontSize = 6.8.sp, fontWeight = FontWeight.ExtraBold, color = labelColor, maxLines = 1)
        Box(
            modifier = Modifier
                .width(28.dp)
                .weight(1f)
                .pointerInput(valueRange) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        val h = size.height.coerceAtLeast(1).toFloat()
                        onValueChange((curVal - (drag.y / h) * span).coerceIn(valueRange.start, valueRange.endInclusive))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val pad = 8.dp.toPx()
                val th = (size.height - pad * 2f).coerceAtLeast(10f)
                // Tick marks on sides
                for (i in 0..6) {
                    val ty = pad + (i / 6f) * th
                    drawLine(labelColor.copy(alpha = 0.35f), Offset(cx - 10.dp.toPx(), ty), Offset(cx - 5.dp.toPx(), ty), 1f)
                    drawLine(labelColor.copy(alpha = 0.35f), Offset(cx + 5.dp.toPx(), ty), Offset(cx + 10.dp.toPx(), ty), 1f)
                }
                // Slot groove
                drawRoundRect(trackBg, Offset(cx - 2.5.dp.toPx(), pad), Size(5.dp.toPx(), th), CornerRadius(3f, 3f))
                // Cap
                val cy = pad + (1f - norm) * th
                val cw = 20.dp.toPx()
                val ch = 12.dp.toPx()
                drawRoundRect(Color.Black.copy(alpha = 0.45f), Offset(cx - cw / 2f, cy - ch / 2f + 1.5f), Size(cw, ch), CornerRadius(2.dp.toPx(), 2.dp.toPx()))
                drawRoundRect(
                    Brush.verticalGradient(listOf(Color(0xFF4F555A), Color(0xFF212426), Color(0xFF121415))),
                    Offset(cx - cw / 2f, cy - ch / 2f),
                    Size(cw, ch),
                    CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
                drawLine(accent, Offset(cx - cw * 0.42f, cy), Offset(cx + cw * 0.42f, cy), 2.dp.toPx())
            }
        }
        Text(displayValue, fontFamily = JetBrainsMonoFont, fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = labelColor, maxLines = 1)
    }
}
