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

enum class FlKnobStyle(
    val capTop: Color,
    val capMid: Color,
    val capBot: Color,
    val pointer: Color,
    val rim: Color
) {
    // Classic Fruity Compressor / legacy aluminum knob
    SILVER(Color(0xFFC8D0D6), Color(0xFF7D868D), Color(0xFF43494E), Color(0xFF1A1E22), Color(0xFFE3E8EC)),
    // Standard dark FL matte knob (Reeverb 2, Limiter, Delay 3)
    DARK(Color(0xFF4F5961), Color(0xFF2B3136), Color(0xFF191D20), Color(0xFFFFFFFF), Color(0xFF6B7680)),
    // Olive-dark green FL knob (Reeverb 2 / Bass Boost)
    GREEN(Color(0xFF3F5742), Color(0xFF243326), Color(0xFF151F16), Color(0xFFA8FF60), Color(0xFF6BA66F)),
    // Bright orange FL Fast Dist / Delay 3 knob
    ORANGE(Color(0xFF734426), Color(0xFF472814), Color(0xFF2B170B), Color(0xFFFFB25A), Color(0xFFFF8F2B)),
    // Soundgoodizer / Hardcore golden wheel
    GOLD(Color(0xFFB5893D), Color(0xFF6E4E1F), Color(0xFF3D290D), Color(0xFFFFE599), Color(0xFFF5C842)),
    // Blood Overdrive vintage dark crimson knob
    CRIMSON(Color(0xFF4A2020), Color(0xFF2B1111), Color(0xFF1A0909), Color(0xFFFFEFEF), Color(0xFF994A4A)),
    // Pitcher / Convolver steel-blue knob
    BLUE(Color(0xFF364B61), Color(0xFF1F2D3B), Color(0xFF121A24), Color(0xFF7AD8FF), Color(0xFF5D92C4)),
    // Love Philter / Maximus plum knob
    PURPLE(Color(0xFF4E3556), Color(0xFF2D1E32), Color(0xFF1B111E), Color(0xFFFF8AD4), Color(0xFFB56BD1))
}

/**
 * Slim authentic FL Studio Desktop plugin wrapper bar (top chrome ONLY — body belongs 100%
 * to each plugin's unique chassis, color, layout, and controls!).
 */
@Composable
fun FlWrapperFrame(
    pluginName: String,
    badge: String,
    chassisTop: Color,
    chassisBot: Color,
    borderColor: Color,
    accent: Color,
    enabled: Boolean,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    modifier: Modifier = Modifier,
    titleBarColor: Color = Color(0xFF282C31),
    headerControls: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(1.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Brush.verticalGradient(listOf(chassisTop, chassisBot)))
            .border(0.9.dp, borderColor, RoundedCornerShape(4.dp))
    ) {
        // Razor-slim FL 2026 wrapper strip (20dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
                .background(titleBarColor)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(if (enabled) accent.copy(alpha = 0.25f) else Color(0xFF262A2E))
                        .border(1.dp, if (enabled) accent else Color(0xFF4A5056), CircleShape)
                        .clickable(onClick = onToggleEnabled),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (enabled) accent else Color(0xFF42484E))
                    )
                }
                Text(
                    text = pluginName,
                    fontFamily = SpaceGroteskFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Color(0xFFEAF0F4),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (badge.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(accent.copy(alpha = 0.16f))
                            .border(0.6.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(3.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(badge, fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = accent, maxLines = 1)
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                headerControls()
                FlMiniPeakMeter(level = outLevel)
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.Black.copy(alpha = 0.55f)))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 7.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
            content = content
        )
    }
}

/**
 * Versatile FL Studio Desktop rotary knob supporting authentic plugin-specific cap materials,
 * optional recessed black LCD readout box (like Fruity Compressor / Delay 3), and bipolar arcs.
 */
@Composable
fun FlBevelKnob(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    displayValue: String,
    accent: Color,
    style: FlKnobStyle = FlKnobStyle.DARK,
    defaultValue: Float = (valueRange.start + valueRange.endInclusive) / 2f,
    size: Dp = 44.dp,
    bipolar: Boolean = false,
    lcdReadout: Boolean = false,
    labelColor: Color = Color(0xFFCED6DC),
    modifier: Modifier = Modifier
) {
    val currentVal by rememberUpdatedState(value)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-4f)
    val norm = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.5.dp)
    ) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                fontSize = 6.9.sp,
                fontWeight = FontWeight.Bold,
                color = labelColor,
                letterSpacing = 0.4.sp,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .size(size)
                .pointerInput(valueRange) {
                    detectTapGestures(onDoubleTap = { onValueChange(defaultValue.coerceIn(valueRange.start, valueRange.endInclusive)) })
                }
                .pointerInput(valueRange) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val delta = -dragAmount.y / 135f * span
                        onValueChange((currentVal + delta).coerceIn(valueRange.start, valueRange.endInclusive))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(this.size.width / 2f, this.size.height / 2f)
                val outerR = this.size.minDimension * 0.46f
                val strokeW = (this.size.minDimension * 0.065f).coerceIn(2.dp.toPx(), 4.dp.toPx())

                // Tick ring dots around knob
                val ticks = 11
                for (t in 0 until ticks) {
                    val ang = (135f + (t / (ticks - 1f)) * 270f) * (PI / 180.0)
                    val tx = c.x + (cos(ang) * outerR).toFloat()
                    val ty = c.y + (sin(ang) * outerR).toFloat()
                    drawCircle(Color.White.copy(alpha = 0.22f), 1.1.dp.toPx(), Offset(tx, ty))
                }

                // Track arc
                val arcR = outerR - strokeW * 0.85f
                drawArc(
                    color = Color(0xFF0E1113),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(c.x - arcR, c.y - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )

                // Active glowing arc
                if (bipolar) {
                    drawArc(
                        color = accent,
                        startAngle = 270f,
                        sweepAngle = (norm - 0.5f) * 270f,
                        useCenter = false,
                        topLeft = Offset(c.x - arcR, c.y - arcR),
                        size = Size(arcR * 2f, arcR * 2f),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                } else {
                    drawArc(
                        color = accent,
                        startAngle = 135f,
                        sweepAngle = norm * 270f,
                        useCenter = false,
                        topLeft = Offset(c.x - arcR, c.y - arcR),
                        size = Size(arcR * 2f, arcR * 2f),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }

                // Shadow + machined cap
                val capR = this.size.minDimension * 0.34f
                drawCircle(Color.Black.copy(alpha = 0.55f), capR + 1.5f, Offset(c.x, c.y + 1.8f))
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(style.capTop, style.capMid, style.capBot),
                        center = Offset(c.x - capR * 0.3f, c.y - capR * 0.32f),
                        radius = capR * 1.45f
                    ),
                    radius = capR,
                    center = c
                )
                drawCircle(style.rim.copy(alpha = 0.5f), capR, c, style = Stroke(1.dp.toPx()))

                // Pointer line
                val rad = (135f + norm * 270f) * (PI / 180.0)
                val p0 = Offset(c.x + (cos(rad) * capR * 0.22f).toFloat(), c.y + (sin(rad) * capR * 0.22f).toFloat())
                val p1 = Offset(c.x + (cos(rad) * capR * 0.88f).toFloat(), c.y + (sin(rad) * capR * 0.88f).toFloat())
                drawLine(style.pointer, p0, p1, strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        if (lcdReadout) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF0E1214))
                    .border(0.7.dp, Color(0xFF3E464C), RoundedCornerShape(3.dp))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = displayValue,
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 6.8.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1
                )
            }
        } else if (displayValue.isNotEmpty()) {
            Text(
                text = displayValue,
                fontFamily = JetBrainsMonoFont,
                fontSize = 6.8.sp,
                color = Color(0xFFE6ECF0),
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Classic FL Studio horizontal slider (used by Fruity Chorus, Flangus, Phaser, Delay Bank).
 */
@Composable
fun FlHorizontalSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    displayValue: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val currentVal by rememberUpdatedState(value)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-4f)
    val norm = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Row(
        modifier = modifier.fillMaxWidth().height(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            fontSize = 7.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFD0D9E0),
            maxLines = 1,
            modifier = Modifier.width(56.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .pointerInput(valueRange) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val w = size.width.coerceAtLeast(1).toFloat()
                        onValueChange((currentVal + (dragAmount.x / w) * span).coerceIn(valueRange.start, valueRange.endInclusive))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cy = size.height / 2f
                val th = 5.dp.toPx()
                drawRoundRect(Color(0xFF0E1115), Offset(0f, cy - th / 2f), Size(size.width, th), CornerRadius(3f, 3f))
                drawRoundRect(accent.copy(alpha = 0.85f), Offset(1f, cy - th / 2f + 1f), Size((size.width * norm).coerceAtLeast(2f), th - 2f), CornerRadius(2f, 2f))
                val tx = (norm * (size.width - 10.dp.toPx())).coerceIn(0f, (size.width - 10.dp.toPx()).coerceAtLeast(0f))
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFCCD4DA), Color(0xFF5D666D))),
                    topLeft = Offset(tx, cy - 6.dp.toPx()),
                    size = Size(10.dp.toPx(), 12.dp.toPx()),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
        }
        Text(
            text = displayValue,
            fontFamily = JetBrainsMonoFont,
            fontSize = 6.8.sp,
            color = accent,
            maxLines = 1,
            textAlign = TextAlign.End,
            modifier = Modifier.width(42.dp)
        )
    }
}

/**
 * Tall FL Studio bipolar/unipolar vertical mixer fader (PEQ2 right bank, Reeverb 2 DRY/ER/WET, Stereo Shaper).
 */
@Composable
fun FlTallFader(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    accent: Color,
    bipolar: Boolean = false,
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
            Text(displayValue, fontFamily = JetBrainsMonoFont, fontSize = 6.sp, color = accent, maxLines = 1)
        }
        Box(
            modifier = Modifier
                .width(24.dp)
                .weight(1f)
                .pointerInput(valueRange) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val h = size.height.coerceAtLeast(1).toFloat()
                        onValueChange((currentVal - (dragAmount.y / h) * span).coerceIn(valueRange.start, valueRange.endInclusive))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val padY = 6.dp.toPx()
                val trackH = (size.height - padY * 2f).coerceAtLeast(8f)
                val tw = 4.dp.toPx()
                drawRoundRect(Color(0xFF0E1114), Offset(cx - tw / 2f, padY), Size(tw, trackH), CornerRadius(2f, 2f))
                if (bipolar) {
                    val midY = padY + trackH * 0.5f
                    val valY = padY + trackH * (1f - norm)
                    drawLine(Color.White.copy(alpha = 0.25f), Offset(cx - 7.dp.toPx(), midY), Offset(cx + 7.dp.toPx(), midY), 1f)
                    val topY = min(midY, valY)
                    val fh = abs(valY - midY)
                    drawRoundRect(accent.copy(alpha = 0.9f), Offset(cx - tw / 2f, topY), Size(tw, fh), CornerRadius(2f, 2f))
                } else {
                    val fh = trackH * norm
                    drawRoundRect(accent.copy(alpha = 0.9f), Offset(cx - tw / 2f, padY + trackH - fh), Size(tw, fh), CornerRadius(2f, 2f))
                }
                val capY = padY + trackH * (1f - norm)
                val cw = 18.dp.toPx()
                val ch = 9.dp.toPx()
                drawRoundRect(Color.Black.copy(alpha = 0.5f), Offset(cx - cw / 2f, capY - ch / 2f + 1.2f), Size(cw, ch), CornerRadius(2.5f, 2.5f))
                drawRoundRect(
                    Brush.verticalGradient(listOf(Color(0xFFD2DAE0), Color(0xFF6B747C), Color(0xFF3A4046))),
                    Offset(cx - cw / 2f, capY - ch / 2f),
                    Size(cw, ch),
                    CornerRadius(2.5f, 2.5f)
                )
                drawLine(accent, Offset(cx - cw * 0.36f, capY), Offset(cx + cw * 0.36f, capY), 1.4.dp.toPx())
            }
        }
        Text(label, fontSize = 6.2.sp, fontWeight = FontWeight.Bold, color = Color(0xFFBDC7CE), maxLines = 1)
    }
}

@Composable
fun FlSectionBox(
    title: String,
    accent: Color,
    modifier: Modifier = Modifier,
    bgColor: Color = Color(0x5512161A),
    borderColor: Color = Color(0xFF424B53),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .border(0.9.dp, borderColor, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = title,
            fontSize = 6.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.9.sp,
            color = accent,
            maxLines = 1
        )
        content()
    }
}
