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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.SpaceGroteskFont
import kotlin.math.*

// Authentic FL Studio Desktop (PC) matte slate-charcoal palette
val FlChassisTop = Color(0xFF394248)
val FlChassisMid = Color(0xFF2D3439)
val FlChassisBottom = Color(0xFF22272B)
val FlChassisBorder = Color(0xFF4A545C)
val FlScreenBg = Color(0xFF13171B)
val FlScreenGrid = Color(0xFF242C33)
val FlScreenBorder = Color(0xFF454F57)
val FlTitleBarBg = Color(0xFF1E2327)
val FlTextBright = Color(0xFFEAEFF2)
val FlTextMuted = Color(0xFF98A4AD)
val FlAccentGreen = Color(0xFF77D94C)
val FlAccentOrange = Color(0xFFFF8F2B)
val FlAccentCyan = Color(0xFF3AC4E8)
val FlAccentYellow = Color(0xFFF5C842)
val FlAccentPurple = Color(0xFFA77BFF)
val FlAccentRed = Color(0xFFFF5252)

/**
 * Authentic FL Studio Desktop plugin shell:
 * Matte slate-charcoal frame, clean thin top bar with green/orange power LED + title + live dB
 * meter, spacious recessed control stage, zero doubled headers or cluttered overlays.
 */
@Composable
fun FlPluginWindow(
    title: String,
    subtitle: String,
    accent: Color,
    enabled: Boolean,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    modifier: Modifier = Modifier,
    headerExtra: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 3.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Brush.verticalGradient(listOf(FlChassisTop, FlChassisMid, FlChassisBottom)))
            .border(1.2.dp, FlChassisBorder, RoundedCornerShape(8.dp))
    ) {
        // Slim authentic FL Studio desktop title bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .background(FlTitleBarBg)
                .border(width = 0.6.dp, color = Color(0xFF121619))
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Iconic FL glowing circular power LED
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (enabled) accent.copy(alpha = 0.25f) else Color(0xFF282E33))
                        .border(1.dp, if (enabled) accent else Color(0xFF4A535A), CircleShape)
                        .clickable(onClick = onToggleEnabled),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (enabled) accent else Color(0xFF454E56))
                    )
                }
                Text(
                    text = title,
                    fontFamily = SpaceGroteskFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = FlTextBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Medium,
                    color = accent.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                headerExtra()
                FlMiniPeakMeter(level = outLevel)
            }
        }

        // Main spacious FL plugin body
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = content
        )
    }
}

/**
 * Recessed dark FL Studio display screen with crisp 1dp inner bevel.
 */
@Composable
fun FlDisplayBox(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(FlScreenBg)
            .border(1.2.dp, FlScreenBorder, RoundedCornerShape(5.dp)),
        content = content
    )
}

/**
 * Signature FL Studio cylindrical matte rotary knob with thin glowing colored outer arc,
 * white indicator pointer, smooth vertical drag, and double-tap reset.
 */
@Composable
fun FlRotaryKnob(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    displayValue: String,
    accent: Color = FlAccentGreen,
    defaultValue: Float = (valueRange.start + valueRange.endInclusive) / 2f,
    size: Dp = 44.dp,
    bipolar: Boolean = false,
    modifier: Modifier = Modifier
) {
    val currentVal by rememberUpdatedState(value)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-4f)
    val norm = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            text = label,
            fontSize = 7.2.sp,
            fontWeight = FontWeight.Bold,
            color = FlTextMuted,
            letterSpacing = 0.5.sp,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .size(size)
                .pointerInput(valueRange) {
                    detectTapGestures(onDoubleTap = { onValueChange(defaultValue.coerceIn(valueRange.start, valueRange.endInclusive)) })
                }
                .pointerInput(valueRange) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val delta = -dragAmount.y / 140f * span
                        onValueChange((currentVal + delta).coerceIn(valueRange.start, valueRange.endInclusive))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(this.size.width / 2f, this.size.height / 2f)
                val outerR = this.size.minDimension * 0.44f
                val strokeW = 2.6.dp.toPx()

                // Recessed dark track arc
                drawArc(
                    color = Color(0xFF14181B),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(c.x - outerR, c.y - outerR),
                    size = Size(outerR * 2f, outerR * 2f),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )

                // Active glowing value arc
                if (bipolar) {
                    val midAngle = 270f
                    val sweep = (norm - 0.5f) * 270f
                    drawArc(
                        color = accent,
                        startAngle = midAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(c.x - outerR, c.y - outerR),
                        size = Size(outerR * 2f, outerR * 2f),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                } else {
                    drawArc(
                        color = accent,
                        startAngle = 135f,
                        sweepAngle = norm * 270f,
                        useCenter = false,
                        topLeft = Offset(c.x - outerR, c.y - outerR),
                        size = Size(outerR * 2f, outerR * 2f),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }

                // Brushed dark cylindrical cap (authentic FL knob)
                val capR = this.size.minDimension * 0.34f
                drawCircle(color = Color.Black.copy(alpha = 0.55f), radius = capR + 1.5f, center = Offset(c.x, c.y + 1.5f))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF535D66), Color(0xFF2B3137), Color(0xFF191D21)),
                        center = Offset(c.x - capR * 0.28f, c.y - capR * 0.3f),
                        radius = capR * 1.45f
                    ),
                    radius = capR,
                    center = c
                )
                drawCircle(color = Color(0xFF5F6A73).copy(alpha = 0.5f), radius = capR, center = c, style = Stroke(width = 0.9.dp.toPx()))

                // White indicator notch
                val angleDeg = 135f + norm * 270f
                val rad = angleDeg * (PI / 180.0)
                val pStart = Offset(c.x + (cos(rad) * capR * 0.28f).toFloat(), c.y + (sin(rad) * capR * 0.28f).toFloat())
                val pEnd = Offset(c.x + (cos(rad) * capR * 0.88f).toFloat(), c.y + (sin(rad) * capR * 0.88f).toFloat())
                drawLine(color = Color.White, start = pStart, end = pEnd, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        Text(
            text = displayValue,
            fontFamily = JetBrainsMonoFont,
            fontSize = 7.sp,
            fontWeight = FontWeight.Medium,
            color = FlTextBright,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Authentic FL Studio recessed vertical slider/fader (Stereo Shaper, Graphic EQ, MBC).
 */
@Composable
fun FlVerticalFader(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    accent: Color = FlAccentGreen,
    displayValue: String = "",
    modifier: Modifier = Modifier
) {
    val currentVal by rememberUpdatedState(value)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-4f)
    val norm = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Column(
        modifier = modifier.fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (displayValue.isNotEmpty()) {
            Text(displayValue, fontFamily = JetBrainsMonoFont, fontSize = 6.5.sp, color = accent, maxLines = 1)
        }
        Box(
            modifier = Modifier
                .width(30.dp)
                .weight(1f)
                .pointerInput(valueRange) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val h = size.height.coerceAtLeast(1).toFloat()
                        val next = (currentVal - (dragAmount.y / h) * span).coerceIn(valueRange.start, valueRange.endInclusive)
                        onValueChange(next)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val padY = 8.dp.toPx()
                val trackH = (size.height - padY * 2f).coerceAtLeast(10f)
                val trackW = 5.dp.toPx()

                // Recessed slot
                drawRoundRect(
                    color = Color(0xFF101316),
                    topLeft = Offset(cx - trackW / 2f, padY),
                    size = Size(trackW, trackH),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                // Active glowing fill
                val fillH = trackH * norm
                drawRoundRect(
                    color = accent.copy(alpha = 0.85f),
                    topLeft = Offset(cx - trackW / 2f + 1f, padY + trackH - fillH),
                    size = Size(trackW - 2f, fillH),
                    cornerRadius = CornerRadius(2f, 2f)
                )
                // Brushed metallic pill cap
                val capY = padY + trackH * (1f - norm)
                val capW = 22.dp.toPx()
                val capH = 10.dp.toPx()
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.5f),
                    topLeft = Offset(cx - capW / 2f, capY - capH / 2f + 1.5f),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFB4BEC6), Color(0xFF636C74), Color(0xFF3E454C))),
                    topLeft = Offset(cx - capW / 2f, capY - capH / 2f),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                drawLine(Color.White.copy(alpha = 0.9f), Offset(cx - capW * 0.35f, capY), Offset(cx + capW * 0.35f, capY), 1.4.dp.toPx())
            }
        }
        Text(label, fontSize = 6.8.sp, fontWeight = FontWeight.Bold, color = FlTextMuted, maxLines = 1)
    }
}

/**
 * Compact dark FL button chip (e.g., 1/4, 1/8, PING, HALL, PLATE, A, B, HOLD).
 */
@Composable
fun FlChipButton(
    label: String,
    active: Boolean,
    accent: Color = FlAccentGreen,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(22.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) accent.copy(alpha = 0.22f) else Color(0xFF1F2429))
            .border(1.dp, if (active) accent else Color(0xFF424B53), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = SpaceGroteskFont,
            fontWeight = FontWeight.Bold,
            fontSize = 7.5.sp,
            color = if (active) accent else FlTextMuted,
            maxLines = 1
        )
    }
}

/**
 * Grouped FL Studio control tray with thin hairline top label.
 */
@Composable
fun FlKnobGroup(
    title: String,
    modifier: Modifier = Modifier,
    accent: Color = FlTextMuted,
    content: @Composable RowScope.() -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xFF23282D))
            .border(0.8.dp, Color(0xFF3E474F), RoundedCornerShape(5.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            fontSize = 6.5.sp,
            fontWeight = FontWeight.Bold,
            color = accent.copy(alpha = 0.85f),
            letterSpacing = 1.sp,
            maxLines = 1
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
fun FlMiniPeakMeter(level: Float, modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .width(68.dp)
            .height(9.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(Color(0xFF0E1114))
            .border(0.6.dp, Color(0xFF3B434A), RoundedCornerShape(2.dp))
            .padding(1.5.dp)
    ) {
        val segs = 14
        val gap = 1.5.dp.toPx()
        val sw = ((size.width - gap * (segs - 1)) / segs).coerceAtLeast(1f)
        val lit = (level.coerceIn(0f, 1f) * segs).roundToInt()
        for (i in 0 until segs) {
            val col = when {
                i >= segs - 2 -> FlAccentRed
                i >= segs - 4 -> FlAccentYellow
                else -> FlAccentGreen
            }
            drawRect(
                color = if (i < lit) col else col.copy(alpha = 0.14f),
                topLeft = Offset(i * (sw + gap), 0f),
                size = Size(sw, size.height)
            )
        }
    }
}
