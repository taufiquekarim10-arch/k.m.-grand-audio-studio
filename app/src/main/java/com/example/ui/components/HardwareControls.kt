package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import kotlin.math.*

/**
 * Hardware-style Rotary Knob with vertical drag control, glowing arc indicator,
 * double-tap reset, and >= 48dp accessible touch footprint.
 */
@Composable
fun RotaryKnob(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    defaultValue: Float = (valueRange.start + valueRange.endInclusive) / 2f,
    onValueChange: (Float) -> Unit,
    accentColor: Color = AccentCyan,
    knobSize: Dp = 44.dp,
    valueText: String = String.format("%.2f", value),
    bipolar: Boolean = false,
    modifier: Modifier = Modifier
) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentValue by rememberUpdatedState(value)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val norm = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .widthIn(min = 52.dp)
            .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(maxOf(knobSize, 48.dp))
                .pointerInput(valueRange) {
                    detectTapGestures(onDoubleTap = { currentOnValueChange(defaultValue) })
                }
                .pointerInput(valueRange) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val delta = -dragAmount.y / 140f
                        val nextNorm = (((currentValue - valueRange.start) / span) + delta).coerceIn(0f, 1f)
                        currentOnValueChange(valueRange.start + nextNorm * span)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(knobSize)) {
                val r = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                val arcRadius = r - 4.dp.toPx()
                val topLeft = Offset(center.x - arcRadius, center.y - arcRadius)
                val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
                val startDeg = 135f
                val totalSweep = 270f

                // Track arc
                drawArc(
                    color = LcdScreenBg,
                    startAngle = startDeg,
                    sweepAngle = totalSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )

                // Active value arc
                val valStart = if (bipolar) startDeg + totalSweep * 0.5f else startDeg
                val valSweep = if (bipolar) (norm - 0.5f) * totalSweep else norm * totalSweep
                drawArc(
                    color = accentColor,
                    startAngle = valStart,
                    sweepAngle = valSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )

                // Metallic dial cap
                val capR = r - 9.dp.toPx()
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF3E4D5D), Color(0xFF1A2129)),
                        center = Offset(center.x - capR * 0.25f, center.y - capR * 0.25f),
                        radius = capR * 1.4f
                    ),
                    radius = capR,
                    center = center
                )
                drawCircle(
                    color = BevelBorder,
                    radius = capR,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )

                // Indicator tick
                val angleRad = Math.toRadians((startDeg + norm * totalSweep).toDouble())
                val p1 = Offset(
                    center.x + cos(angleRad).toFloat() * (capR * 0.3f),
                    center.y + sin(angleRad).toFloat() * (capR * 0.3f)
                )
                val p2 = Offset(
                    center.x + cos(angleRad).toFloat() * (capR - 2.dp.toPx()),
                    center.y + sin(angleRad).toFloat() * (capR - 2.dp.toPx())
                )
                drawLine(
                    color = accentColor,
                    start = p1,
                    end = p2,
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelMedium,
            fontSize = 9.sp,
            color = accentColor,
            maxLines = 1
        )
    }
}

/**
 * Vertical hardware mixer fader with recessed track groove, dB ticks, and beveled metallic thumb cap.
 */
@Composable
fun VerticalHardwareFader(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1.2f,
    onValueChange: (Float) -> Unit,
    accentColor: Color = AccentCyan,
    modifier: Modifier = Modifier
) {
    val currentOnChange by rememberUpdatedState(onValueChange)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val norm = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .widthIn(min = 48.dp)
            .pointerInput(valueRange) {
                detectTapGestures { offset ->
                    val usableH = (size.height - 32.dp.toPx()).coerceAtLeast(1f)
                    val topPad = 16.dp.toPx()
                    val n = 1f - ((offset.y - topPad) / usableH).coerceIn(0f, 1f)
                    currentOnChange(valueRange.start + n * span)
                }
            }
            .pointerInput(valueRange) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val usableH = (size.height - 32.dp.toPx()).coerceAtLeast(1f)
                    val topPad = 16.dp.toPx()
                    val n = 1f - ((change.position.y - topPad) / usableH).coerceIn(0f, 1f)
                    currentOnChange(valueRange.start + n * span)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val topPad = 16.dp.toPx()
            val botPad = 16.dp.toPx()
            val trackH = (size.height - topPad - botPad).coerceAtLeast(10f)

            // Scale tick marks
            for (i in 0..8) {
                val ty = topPad + (i / 8f) * trackH
                val tickW = if (i == 2 || i == 4 || i == 6) 10.dp.toPx() else 6.dp.toPx()
                val tickCol = if (i == 2) accentColor else TextMuted
                drawLine(tickCol, Offset(cx - 18.dp.toPx(), ty), Offset(cx - 18.dp.toPx() + tickW, ty), 1.dp.toPx())
                drawLine(tickCol, Offset(cx + 18.dp.toPx() - tickW, ty), Offset(cx + 18.dp.toPx(), ty), 1.dp.toPx())
            }

            // Recessed groove
            val grooveW = 6.dp.toPx()
            drawRoundRect(
                color = LcdScreenBg,
                topLeft = Offset(cx - grooveW / 2f, topPad),
                size = Size(grooveW, trackH),
                cornerRadius = CornerRadius(3.dp.toPx())
            )
            // Filled glow up to thumb
            val thumbY = topPad + (1f - norm) * trackH
            drawRoundRect(
                color = accentColor.copy(alpha = 0.55f),
                topLeft = Offset(cx - 2.dp.toPx(), thumbY),
                size = Size(4.dp.toPx(), (topPad + trackH - thumbY).coerceAtLeast(0f)),
                cornerRadius = CornerRadius(2.dp.toPx())
            )

            // Metallic fader cap
            val capW = 30.dp.toPx()
            val capH = 22.dp.toPx()
            val capTop = thumbY - capH / 2f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF566677), Color(0xFF28323D), Color(0xFF3F4C5B)),
                    startY = capTop,
                    endY = capTop + capH
                ),
                topLeft = Offset(cx - capW / 2f, capTop),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFF7D91A6),
                topLeft = Offset(cx - capW / 2f, capTop),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(4.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )
            // Center glowing notch line
            drawLine(
                color = accentColor,
                start = Offset(cx - capW / 2f + 3.dp.toPx(), thumbY),
                end = Offset(cx + capW / 2f - 3.dp.toPx(), thumbY),
                strokeWidth = 2.dp.toPx()
            )
        }
    }
}

/**
 * Segmented vertical LED Peak Meter (Green -> Amber -> Red).
 */
@Composable
fun VerticalLedMeter(
    level: Float,
    rms: Float? = null,
    segments: Int = 18,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(2.dp))
            .background(LcdScreenBg)
            .border(0.5.dp, GridLineMajor, RoundedCornerShape(2.dp))
            .padding(1.5.dp)
    ) {
        val gap = 1.5.dp.toPx()
        val segH = ((size.height - gap * (segments - 1)) / segments).coerceAtLeast(1f)
        val norm = level.coerceIn(0f, 1.1f) / 1.0f
        val litCount = (norm * segments).roundToInt().coerceIn(0, segments)
        val rmsLit = rms?.let { (it.coerceIn(0f, 1f) * segments).roundToInt() } ?: 0

        for (i in 0 until segments) {
            val fromBottom = i
            val y = size.height - (i + 1) * segH - i * gap
            val baseColor = when {
                fromBottom >= segments - 2 -> AccentRed
                fromBottom >= segments - 6 -> AccentAmber
                else -> AccentGreen
            }
            val isLit = fromBottom < litCount
            val isRms = fromBottom < rmsLit
            drawRect(
                color = when {
                    isLit -> baseColor
                    isRms -> baseColor.copy(alpha = 0.65f)
                    else -> baseColor.copy(alpha = 0.14f)
                },
                topLeft = Offset(0f, y),
                size = Size(size.width, segH)
            )
        }
    }
}

/**
 * Compact horizontal LED bar meter (used in Track Headers & GR meters).
 */
@Composable
fun HorizontalLedBar(
    level: Float,
    segments: Int = 14,
    invertedColor: Color? = null,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(2.dp))
            .background(LcdScreenBg)
            .padding(1.dp)
    ) {
        val gap = 1.5.dp.toPx()
        val segW = ((size.width - gap * (segments - 1)) / segments).coerceAtLeast(1f)
        val litCount = (level.coerceIn(0f, 1f) * segments).roundToInt()
        for (i in 0 until segments) {
            val x = i * (segW + gap)
            val col = invertedColor ?: when {
                i >= segments - 2 -> AccentRed
                i >= segments - 5 -> AccentAmber
                else -> AccentGreen
            }
            drawRect(
                color = if (i < litCount) col else col.copy(alpha = 0.16f),
                topLeft = Offset(x, 0f),
                size = Size(segW, size.height)
            )
        }
    }
}

/**
 * Stereo Phase Correlation Meter (-1 .. 0 .. +1).
 */
@Composable
fun StereoCorrelationMeter(
    correlation: Float,
    modifier: Modifier = Modifier
) {
    val c = correlation.coerceIn(-1f, 1f)
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("-1", style = MaterialTheme.typography.labelSmall, color = AccentRed)
            Text("PHASE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text("+1", style = MaterialTheme.typography.labelSmall, color = AccentGreen)
        }
        Spacer(Modifier.height(3.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(LcdScreenBg)
                .border(0.5.dp, GridLineMajor, RoundedCornerShape(3.dp))
        ) {
            val cx = size.width / 2f
            drawLine(TextMuted, Offset(cx, 0f), Offset(cx, size.height), 1.dp.toPx())
            val markerX = cx + c * (size.width * 0.45f)
            val col = if (c >= 0f) AccentGreen else AccentRed
            drawRoundRect(
                color = col,
                topLeft = Offset(min(cx, markerX), 2.dp.toPx()),
                size = Size(abs(markerX - cx).coerceAtLeast(4.dp.toPx()), size.height - 4.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx())
            )
        }
    }
}

/**
 * Tactile illuminated DAW hardware button (M / S / R / FX).
 * Visually compact while preserving >= 48dp accessible hit area.
 */
@Composable
fun HardwarePillButton(
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    visualWidth: Dp = 34.dp,
    visualHeight: Dp = 24.dp
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(visualWidth)
                .height(visualHeight)
                .clip(RoundedCornerShape(4.dp))
                .background(
                    if (active) activeColor.copy(alpha = 0.90f) else ModuleRaised
                )
                .border(
                    width = 1.dp,
                    color = if (active) activeColor else BevelBorder,
                    shape = RoundedCornerShape(4.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontSize = 9.5.sp,
                color = if (active) ChassisDeep else TextSecondary,
                maxLines = 1
            )
        }
    }
}
