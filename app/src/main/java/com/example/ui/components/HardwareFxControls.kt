package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

private fun DrawScope.drawPhillipsScrew(center: Offset, radius: Float) {
    drawCircle(Color(0xFF1A1D24), radius = radius * 1.15f, center = center)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFF3F4F6), Color(0xFF9CA3AF), Color(0xFF4B5563)),
            center = Offset(center.x - radius * 0.3f, center.y - radius * 0.3f),
            radius = radius * 1.4f
        ),
        radius = radius,
        center = center
    )
    val s = radius * 0.58f
    drawLine(Color(0xFF272B33), Offset(center.x - s, center.y), Offset(center.x + s, center.y), strokeWidth = radius * 0.28f, cap = StrokeCap.Round)
    drawLine(Color(0xFF272B33), Offset(center.x, center.y - s), Offset(center.x, center.y + s), strokeWidth = radius * 0.28f, cap = StrokeCap.Round)
}

/**
 * Metallic hardware plugin faceplate frame with brushed gradient, corner screws,
 * optional side rack handles, and clean bottom model nameplate.
 */
@Composable
fun HardwareFaceplate(
    brandName: String = "BEST CLASSIC",
    modelName: String,
    bgColors: List<Color>,
    borderColor: Color = Color(0xFFB6BAC4),
    bezelColor: Color? = null,
    showScrews: Boolean = true,
    showSideHandles: Boolean = false,
    accentText: Color = Color(0xFFE5E7EB),
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF0E1015))
            .border(1.5.dp, borderColor.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(
                    if (bezelColor != null) {
                        Modifier
                            .background(
                                Brush.verticalGradient(
                                    listOf(bezelColor.copy(alpha = 0.95f), bezelColor.copy(alpha = 0.65f), bezelColor.copy(alpha = 0.92f))
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    } else Modifier
                )
                .clip(RoundedCornerShape(4.dp))
                .background(Brush.verticalGradient(bgColors))
                .border(1.dp, Color.Black.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
        ) {
            // Subtle brushed horizontal grain lines + corner screws + side handles
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 5.dp.toPx()
                var y = step
                while (y < size.height) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.022f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                    y += step
                }
                if (showSideHandles) {
                    val hw = 10.dp.toPx()
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.25f),
                        topLeft = Offset(3.dp.toPx(), 10.dp.toPx()),
                        size = Size(hw, size.height - 20.dp.toPx()),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.25f),
                        topLeft = Offset(size.width - hw - 3.dp.toPx(), 10.dp.toPx()),
                        size = Size(hw, size.height - 20.dp.toPx()),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
                if (showScrews) {
                    val sr = 4.6.dp.toPx()
                    val pad = 11.dp.toPx()
                    drawPhillipsScrew(Offset(pad, pad), sr)
                    drawPhillipsScrew(Offset(size.width - pad, pad), sr)
                    drawPhillipsScrew(Offset(pad, size.height - pad), sr)
                    drawPhillipsScrew(Offset(size.width - pad, size.height - pad), sr)
                }
            }
            content()
        }

        // Bottom hardware nameplate strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
                .background(Color(0xFF0A0B0E))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = brandName,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
                color = Color(0xFFB4B9C4)
            )
            Text(
                text = modelName.lowercase(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.SansSerif,
                letterSpacing = 0.6.sp,
                color = accentText
            )
        }
    }
}

/**
 * Vintage black Bakelite chicken-head pointer knob (used on Pan & Tremolo, Non-Linear Reverb, Guitar Amp).
 */
@Composable
fun ChickenHeadKnob(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueText: String,
    onValueChange: (Float) -> Unit,
    defaultValue: Float = (valueRange.start + valueRange.endInclusive) / 2f,
    knobSize: Dp = 56.dp,
    showArcRing: Boolean = false,
    arcColor: Color = Color(0xFF9CA3AF),
    labelColor: Color = Color(0xFFEAECEF),
    modifier: Modifier = Modifier
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val frac = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val curVal by rememberUpdatedState(value)
    val curChange by rememberUpdatedState(onValueChange)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label.uppercase(), fontSize = 9.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, color = labelColor, maxLines = 1)
        Box(
            modifier = Modifier
                .size(knobSize)
                .pointerInput(valueRange) {
                    detectTapGestures(onDoubleTap = { curChange(defaultValue.coerceIn(valueRange.start, valueRange.endInclusive)) })
                }
                .pointerInput(valueRange) {
                    detectVerticalDragGestures { change, dy ->
                        change.consume()
                        val next = (curVal - (dy / 160f) * span).coerceIn(valueRange.start, valueRange.endInclusive)
                        curChange(next)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension * 0.42f
                val cx = size.width / 2f
                val cy = size.height / 2f
                if (showArcRing) {
                    drawArc(
                        color = arcColor.copy(alpha = 0.35f),
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = Offset(cx - r * 1.15f, cy - r * 1.15f),
                        size = Size(r * 2.30f, r * 2.30f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = Color(0xFFEAECEF),
                        startAngle = 135f,
                        sweepAngle = 270f * frac,
                        useCenter = false,
                        topLeft = Offset(cx - r * 1.15f, cy - r * 1.15f),
                        size = Size(r * 2.30f, r * 2.30f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                // Cast shadow
                drawCircle(Color.Black.copy(alpha = 0.45f), radius = r * 0.96f, center = Offset(cx + 2f, cy + 4f))
                // Metallic base flange
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFD1D5DB), Color(0xFF4B5563), Color(0xFF1F2937))),
                    radius = r * 0.88f,
                    center = Offset(cx, cy)
                )
                // Rotating Bakelite pointer
                val angleDeg = -135f + frac * 270f
                rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
                    drawRoundRect(
                        color = Color(0xFF141517),
                        topLeft = Offset(cx - r * 0.24f, cy - r * 1.02f),
                        size = Size(r * 0.48f, r * 1.56f),
                        cornerRadius = CornerRadius(r * 0.16f, r * 0.16f)
                    )
                    drawLine(
                        color = Color(0xFFFEF08A),
                        start = Offset(cx, cy - r * 0.96f),
                        end = Offset(cx, cy - r * 0.36f),
                        strokeWidth = 2.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(Color(0xFF1F2126), radius = r * 0.34f, center = Offset(cx, cy))
            }
        }
        Text(valueText, fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = labelColor.copy(alpha = 0.9f), maxLines = 1)
    }
}

/**
 * Glossy white dome knob surrounded by dot ring (iconic crimson Enhancer faceplate).
 */
@Composable
fun WhiteDomeKnob(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueText: String,
    onValueChange: (Float) -> Unit,
    defaultValue: Float = (valueRange.start + valueRange.endInclusive) / 2f,
    knobSize: Dp = 54.dp,
    modifier: Modifier = Modifier
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val frac = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val curVal by rememberUpdatedState(value)
    val curChange by rememberUpdatedState(onValueChange)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label.uppercase(), fontSize = 8.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = Color(0xFFFEE2E2), maxLines = 1)
        Box(
            modifier = Modifier
                .size(knobSize)
                .pointerInput(valueRange) {
                    detectTapGestures(onDoubleTap = { curChange(defaultValue.coerceIn(valueRange.start, valueRange.endInclusive)) })
                }
                .pointerInput(valueRange) {
                    detectVerticalDragGestures { change, dy ->
                        change.consume()
                        val next = (curVal - (dy / 160f) * span).coerceIn(valueRange.start, valueRange.endInclusive)
                        curChange(next)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension * 0.36f
                val cx = size.width / 2f
                val cy = size.height / 2f
                // Surrounding dot ring
                for (i in 0..10) {
                    val a = Math.toRadians((-225.0 + i * 27.0))
                    val dx = cx + cos(a).toFloat() * (r * 1.28f)
                    val dy = cy + sin(a).toFloat() * (r * 1.28f)
                    val lit = i / 10f <= frac + 0.02f
                    drawCircle(
                        color = if (lit) Color.White else Color.White.copy(alpha = 0.35f),
                        radius = if (lit) 2.2.dp.toPx() else 1.5.dp.toPx(),
                        center = Offset(dx, dy)
                    )
                }
                // Cast shadow + white ceramic dome
                drawCircle(Color.Black.copy(alpha = 0.42f), radius = r * 1.04f, center = Offset(cx + 1.5f, cy + 3f))
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.White, Color(0xFFE5E7EB), Color(0xFF9CA3AF)),
                        center = Offset(cx - r * 0.25f, cy - r * 0.25f),
                        radius = r * 1.5f
                    ),
                    radius = r,
                    center = Offset(cx, cy)
                )
                drawCircle(Color(0xFF4B5563), radius = r, center = Offset(cx, cy), style = Stroke(width = 1.dp.toPx()))
                // Dark indicator dot
                val a = Math.toRadians(-225.0 + frac * 270.0)
                drawCircle(
                    color = Color(0xFF1F2937),
                    radius = r * 0.17f,
                    center = Offset(cx + cos(a).toFloat() * r * 0.62f, cy + sin(a).toFloat() * r * 0.62f)
                )
            }
        }
        Text(valueText, fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = Color.White, maxLines = 1)
    }
}

/**
 * Matte metallic studio knob (used on Early Reflections ocean blue rack, De-Esser, Gate, Flanger, Phaser, etc.).
 */
@Composable
fun DarkMetalKnob(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueText: String,
    onValueChange: (Float) -> Unit,
    bodyColor: Color = Color(0xFF1B3A4B),
    ringColor: Color = Color(0xFF93C5FD),
    defaultValue: Float = (valueRange.start + valueRange.endInclusive) / 2f,
    knobSize: Dp = 50.dp,
    modifier: Modifier = Modifier
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val frac = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val curVal by rememberUpdatedState(value)
    val curChange by rememberUpdatedState(onValueChange)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label.uppercase(), fontSize = 8.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.7.sp, color = Color(0xFFE5EDF5), maxLines = 1)
        Box(
            modifier = Modifier
                .size(knobSize)
                .pointerInput(valueRange) {
                    detectTapGestures(onDoubleTap = { curChange(defaultValue.coerceIn(valueRange.start, valueRange.endInclusive)) })
                }
                .pointerInput(valueRange) {
                    detectVerticalDragGestures { change, dy ->
                        change.consume()
                        val next = (curVal - (dy / 160f) * span).coerceIn(valueRange.start, valueRange.endInclusive)
                        curChange(next)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension * 0.40f
                val cx = size.width / 2f
                val cy = size.height / 2f
                drawCircle(Color.Black.copy(alpha = 0.4f), radius = r * 1.05f, center = Offset(cx + 1.5f, cy + 3f))
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(bodyColor.copy(alpha = 0.9f), Color(0xFF0F172A)),
                        center = Offset(cx - r * 0.2f, cy - r * 0.2f)
                    ),
                    radius = r,
                    center = Offset(cx, cy)
                )
                drawArc(
                    color = ringColor.copy(alpha = 0.28f),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 1.08f, cy - r * 1.08f),
                    size = Size(r * 2.16f, r * 2.16f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringColor,
                    startAngle = 135f,
                    sweepAngle = 270f * frac,
                    useCenter = false,
                    topLeft = Offset(cx - r * 1.08f, cy - r * 1.08f),
                    size = Size(r * 2.16f, r * 2.16f),
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
                val a = Math.toRadians(-225.0 + frac * 270.0)
                drawCircle(
                    color = Color(0xFF0D1117),
                    radius = r * 0.16f,
                    center = Offset(cx + cos(a).toFloat() * r * 0.6f, cy + sin(a).toFloat() * r * 0.6f)
                )
                drawCircle(
                    color = ringColor,
                    radius = r * 0.08f,
                    center = Offset(cx + cos(a).toFloat() * r * 0.6f, cy + sin(a).toFloat() * r * 0.6f)
                )
            }
        }
        Text(valueText, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFDDE6F0), maxLines = 1)
    }
}

/**
 * Brushed-aluminum vertical fader with center track groove & tick marks (Chorus Depth/Mix, Delay Mix).
 */
@Composable
fun BrushedVerticalFader(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    valueText: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val frac = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val curChange by rememberUpdatedState(onValueChange)

    Column(
        modifier = modifier.fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(valueText, fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFC5CAD3), maxLines = 1)
        Box(
            modifier = Modifier
                .weight(1f)
                .width(44.dp)
                .pointerInput(valueRange) {
                    detectTapGestures { pos ->
                        val f = 1f - (pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        curChange(valueRange.start + f * span)
                    }
                }
                .pointerInput(valueRange) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val f = 1f - (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        curChange(valueRange.start + f * span)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val topPad = 14.dp.toPx()
                val usableH = (size.height - topPad * 2f).coerceAtLeast(10f)
                // Tick marks on left & right
                for (i in 0..12) {
                    val ty = topPad + (i / 12f) * usableH
                    val tw = if (i % 6 == 0) 8.dp.toPx() else 4.dp.toPx()
                    drawLine(Color(0xFF6B7280), Offset(cx - 12.dp.toPx() - tw, ty), Offset(cx - 12.dp.toPx(), ty), 1.dp.toPx())
                    drawLine(Color(0xFF6B7280), Offset(cx + 12.dp.toPx(), ty), Offset(cx + 12.dp.toPx() + tw, ty), 1.dp.toPx())
                }
                // Slot groove
                drawRoundRect(
                    color = Color(0xFF0A0C10),
                    topLeft = Offset(cx - 2.dp.toPx(), topPad),
                    size = Size(4.dp.toPx(), usableH),
                    cornerRadius = CornerRadius(2f, 2f)
                )
                // Brushed copper / terracotta-amber 3D rectangular fader cap (Image 1 GGE)
                val capY = topPad + (1f - frac) * usableH
                val capW = 22.dp.toPx()
                val capH = 28.dp.toPx()
                val capLeft = cx - capW / 2f
                val capTop = capY - capH / 2f
                drawRoundRect(
                    color = Color(0xFF421C06).copy(alpha = 0.50f),
                    topLeft = Offset(capLeft + 1.dp.toPx(), capTop + 2.5.dp.toPx()),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(3.5.dp.toPx())
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFFFFDDB0), Color(0xFFF29A49), Color(0xFFD66A22), Color(0xFF9F4410), Color(0xFFE3833A)),
                        startY = capTop,
                        endY = capTop + capH
                    ),
                    topLeft = Offset(capLeft, capTop),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(3.5.dp.toPx())
                )
                drawRoundRect(
                    color = Color(0xFF6B2A07),
                    topLeft = Offset(capLeft, capTop),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(3.5.dp.toPx()),
                    style = Stroke(1.2.dp.toPx())
                )
                drawLine(Color(0xFF5A2104), Offset(capLeft + 2.dp.toPx(), capY - 0.5.dp.toPx()), Offset(capLeft + capW - 2.dp.toPx(), capY - 0.5.dp.toPx()), 2.2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color(0xFFFFF3DA), Offset(capLeft + 2.5.dp.toPx(), capY + 1.1.dp.toPx()), Offset(capLeft + capW - 2.5.dp.toPx(), capY + 1.1.dp.toPx()), 1.2.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        Text(label, fontSize = 9.sp, color = Color(0xFFAEB4BE), maxLines = 1)
    }
}

/**
 * Brushed-aluminum horizontal slider with tick scale (Chorus Rate, Brickwall Threshold/Release, Delay sliders).
 */
@Composable
fun BrushedHorizontalSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueText: String,
    onValueChange: (Float) -> Unit,
    minTickLabel: String? = null,
    maxTickLabel: String? = null,
    midTickLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val frac = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val curChange by rememberUpdatedState(onValueChange)

    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 34.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (label.isNotEmpty()) {
            Text(label, fontSize = 9.5.sp, color = Color(0xFFD1D5DB), modifier = Modifier.width(62.dp), maxLines = 1)
        }
        Column(modifier = Modifier.weight(1f)) {
            if (minTickLabel != null || midTickLabel != null || maxTickLabel != null) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(minTickLabel.orEmpty(), fontSize = 7.5.sp, color = Color(0xFF9CA3AF))
                    Text(midTickLabel.orEmpty(), fontSize = 7.5.sp, color = Color(0xFF9CA3AF))
                    Text(maxTickLabel.orEmpty(), fontSize = 7.5.sp, color = Color(0xFF9CA3AF))
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .pointerInput(valueRange) {
                        detectTapGestures { pos ->
                            val f = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            curChange(valueRange.start + f * span)
                        }
                    }
                    .pointerInput(valueRange) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val f = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            curChange(valueRange.start + f * span)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pad = 12.dp.toPx()
                    val usableW = (size.width - pad * 2f).coerceAtLeast(10f)
                    val cy = size.height * 0.56f
                    // Scale ticks above groove
                    for (i in 0..16) {
                        val tx = pad + (i / 16f) * usableW
                        val th = if (i % 4 == 0) 5.dp.toPx() else 2.5.dp.toPx()
                        drawLine(Color(0xFF6B7280), Offset(tx, cy - 8.dp.toPx() - th), Offset(tx, cy - 8.dp.toPx()), 1.dp.toPx())
                    }
                    // Dark emerald recessed track groove + glowing gold bar (Image 2 Grand Gate)
                    val trackH = 4.5.dp.toPx()
                    val capX = pad + frac * usableW
                    drawRoundRect(
                        color = Color(0xFF0A241C),
                        topLeft = Offset(pad, cy - trackH / 2f),
                        size = Size(usableW, trackH),
                        cornerRadius = CornerRadius(trackH / 2f)
                    )
                    drawRoundRect(
                        color = Color(0xFFD9B25F).copy(alpha = 0.28f),
                        topLeft = Offset(pad, cy - trackH / 2f),
                        size = Size(usableW, trackH),
                        cornerRadius = CornerRadius(trackH / 2f),
                        style = Stroke(0.8f)
                    )
                    val fillW = (capX - pad).coerceAtLeast(0f)
                    if (fillW > 1f) {
                        drawRoundRect(
                            color = Color(0xFFFFEEB8).copy(alpha = 0.28f),
                            topLeft = Offset(pad, cy - trackH * 0.95f),
                            size = Size(fillW, trackH * 1.9f),
                            cornerRadius = CornerRadius(trackH)
                        )
                        drawRoundRect(
                            brush = Brush.horizontalGradient(listOf(Color(0xFFA8731E), Color(0xFFEFC15D), Color(0xFFFFF2B8))),
                            topLeft = Offset(pad, cy - trackH / 2f),
                            size = Size(fillW, trackH),
                            cornerRadius = CornerRadius(trackH / 2f)
                        )
                    }
                    // Gold-ringed obsidian/deep-emerald jewel circular thumb
                    val tr = 6.8.dp.toPx()
                    drawCircle(Color(0xFFFFEEB8).copy(alpha = 0.26f), radius = tr + 2.8.dp.toPx(), center = Offset(capX, cy))
                    drawCircle(Color.Black.copy(alpha = 0.48f), radius = tr + 1.dp.toPx(), center = Offset(capX, cy + 1.dp.toPx()))
                    drawCircle(
                        brush = Brush.linearGradient(
                            listOf(Color(0xFFFFF3C6), Color(0xFFE2AF4B), Color(0xFF8F5E17), Color(0xFFFFE598)),
                            start = Offset(capX - tr, cy - tr),
                            end = Offset(capX + tr, cy + tr)
                        ),
                        radius = tr,
                        center = Offset(capX, cy)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFF1F7A60), Color(0xFF0A261E), Color(0xFF030D0A)),
                            center = Offset(capX - tr * 0.2f, cy - tr * 0.2f),
                            radius = tr * 0.9f
                        ),
                        radius = tr * 0.64f,
                        center = Offset(capX, cy)
                    )
                    drawCircle(Color(0xFFFFF5D4).copy(alpha = 0.72f), radius = tr * 0.22f, center = Offset(capX - tr * 0.18f, cy - tr * 0.18f))
                }
            }
        }
        Text(valueText, fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFD1D5DB), textAlign = TextAlign.End, modifier = Modifier.width(50.dp), maxLines = 1)
    }
}

/**
 * Vintage backlit LCD digital display screen (olive-gold for Early Reflections, dark yellow for Non-Linear Reverb).
 */
@Composable
fun LcdDisplayBox(
    text: String,
    bgColor: Color = Color(0xFF282B24),
    textColor: Color = Color(0xFFD8D65E),
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .border(1.5.dp, Color(0xFF121417), RoundedCornerShape(4.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.Monospace,
            color = textColor,
            maxLines = 1
        )
    }
}

/**
 * Studio horizontal bar meter (Brickwall Limiter In/Reduction/Out meters).
 */
@Composable
fun HorizontalBarMeter(
    label: String,
    fraction: Float,
    valueText: String,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().height(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(label, fontSize = 9.5.sp, color = Color(0xFFD1D5DB), modifier = Modifier.width(62.dp), maxLines = 1)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFF2E343E))
                .border(0.75.dp, Color(0xFF15181F), RoundedCornerShape(3.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(barColor)
            )
        }
        Text(valueText, fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFD1D5DB), textAlign = TextAlign.End, modifier = Modifier.width(50.dp), maxLines = 1)
    }
}

/**
 * Glowing jewel LED indicator lamp.
 */
@Composable
fun HardwareLed(lit: Boolean, color: Color, size: Dp = 14.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(r, r)
        drawCircle(Color(0xFF111318), radius = r, center = c)
        if (lit) {
            drawCircle(
                brush = Brush.radialGradient(listOf(color.copy(alpha = 0.55f), Color.Transparent)),
                radius = r * 1.45f,
                center = c
            )
        }
        drawCircle(
            brush = Brush.radialGradient(
                listOf(
                    if (lit) Color.White.copy(alpha = 0.85f) else color.copy(alpha = 0.35f),
                    if (lit) color else color.copy(alpha = 0.16f),
                    Color(0xFF2A0A0A)
                ),
                center = Offset(r * 0.7f, r * 0.7f)
            ),
            radius = r * 0.72f,
            center = c
        )
    }
}

/**
 * Chrome bat toggle switch (Wah Pedal SYNC switch).
 */
@Composable
fun MetalToggleSwitch(
    label: String,
    active: Boolean,
    onToggle: () -> Unit,
    labelColor: Color = Color(0xFF202226)
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.clickable(onClick = onToggle)
    ) {
        Text(label, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = labelColor, letterSpacing = 0.8.sp)
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color(0xFFE5E7EB), Color(0xFF6B7280), Color(0xFF374151))))
                .border(1.5.dp, Color(0xFF1F2937), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(9.dp)
                    .height(20.dp)
                    .offset(y = if (active) (-4).dp else 4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF6B7280), Color.White, Color(0xFF374151))))
                    .border(0.75.dp, Color(0xFF1F2937), RoundedCornerShape(4.dp))
            )
        }
        Text(if (active) "ON" else "OFF", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = labelColor)
    }
}

/**
 * 3 glowing glass vacuum tubes behind twin chrome guard rails (vintage olive-green Pan & Tremolo amp).
 */
@Composable
fun VacuumTubeBank(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val tubeCount = 3
        val spacing = size.height / (tubeCount + 0.4f)
        val cx = size.width / 2f
        val r = (size.width * 0.25f).coerceAtMost(spacing * 0.36f)
        for (i in 0 until tubeCount) {
            val cy = spacing * (i + 0.7f)
            drawCircle(Color.Black.copy(alpha = 0.55f), radius = r * 1.18f, center = Offset(cx, cy))
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFB923C).copy(alpha = 0.85f), Color(0xFF78716C), Color(0xFF1C1917)),
                    center = Offset(cx - r * 0.18f, cy - r * 0.18f)
                ),
                radius = r,
                center = Offset(cx, cy)
            )
            drawCircle(Color.White.copy(alpha = 0.35f), radius = r * 0.3f, center = Offset(cx - r * 0.3f, cy - r * 0.3f))
        }
        // Twin chrome guard rails
        val railOffset = size.width * 0.36f
        val railW = 5.dp.toPx()
        listOf(cx - railOffset, cx + railOffset - railW).forEach { rx ->
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Color(0xFF374151), Color.White, Color(0xFF6B7280), Color(0xFF111827)), startX = rx, endX = rx + railW),
                topLeft = Offset(rx, 6.dp.toPx()),
                size = Size(railW, size.height - 12.dp.toPx()),
                cornerRadius = CornerRadius(railW, railW)
            )
        }
    }
}
