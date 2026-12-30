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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.ui.theme.*
import kotlin.math.*

/**
 * Audio Evolution / Cubasis style metallic dark rotary knob with gold/color outer arc,
 * tick dots around perimeter, direct vertical drag, and ONE-TAP medium zoomed floating dial.
 */
@Composable
fun RotaryKnob(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    defaultValue: Float = (valueRange.start + valueRange.endInclusive) / 2f,
    onValueChange: (Float) -> Unit,
    accentColor: Color = AccentAmber,
    knobSize: Dp = 46.dp,
    valueText: String = String.format("%.1f", value),
    bipolar: Boolean = false,
    showValueInside: Boolean = false,
    modifier: Modifier = Modifier
) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentValue by rememberUpdatedState(value)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val norm = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    var isDragging by remember { mutableStateOf(false) }
    var showZoomDialog by remember { mutableStateOf(false) }

    if (showZoomDialog) {
        Dialog(
            onDismissRequest = { showZoomDialog = false },
            properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true)
        ) {
            Column(
                modifier = Modifier
                    .width(226.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF1D2332), Color(0xFF10141D)))
                    )
                    .border(1.5.dp, accentColor.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("zoomed_knob_dialog"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = label.uppercase(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Medium zoomed rotary dial (~148dp — comfortable precision, not oversized!)
                Box(
                    modifier = Modifier
                        .size(148.dp)
                        .pointerInput(valueRange) {
                            detectTapGestures(onDoubleTap = { currentOnValueChange(defaultValue) })
                        }
                        .pointerInput(valueRange) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val delta = -dragAmount.y / 220f + dragAmount.x / 320f
                                val nextNorm = (((currentValue - valueRange.start) / span) + delta).coerceIn(0f, 1f)
                                currentOnValueChange(valueRange.start + nextNorm * span)
                            }
                        }
                        .testTag("zoomed_knob_dial"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension / 2f
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val arcRadius = r - 10.dp.toPx()
                        val topLeft = Offset(center.x - arcRadius, center.y - arcRadius)
                        val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
                        val startDeg = 135f
                        val totalSweep = 270f

                        // Outer tick marks
                        for (t in 0..16) {
                            val ang = Math.toRadians((startDeg + (t / 16f) * totalSweep).toDouble())
                            val isMajor = t % 4 == 0
                            val r1 = r - 1.dp.toPx()
                            val r2 = r - if (isMajor) 6.dp.toPx() else 3.5.dp.toPx()
                            drawLine(
                                color = if (isMajor) accentColor.copy(alpha = 0.7f) else TextMuted.copy(alpha = 0.45f),
                                start = Offset(center.x + cos(ang).toFloat() * r1, center.y + sin(ang).toFloat() * r1),
                                end = Offset(center.x + cos(ang).toFloat() * r2, center.y + sin(ang).toFloat() * r2),
                                strokeWidth = if (isMajor) 2.dp.toPx() else 1.2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                        // Recessed track arc
                        drawArc(
                            color = Color(0xFF283044),
                            startAngle = startDeg,
                            sweepAngle = totalSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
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
                            style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Brushed rose-gold / copper-champagne metallic dial body (Image 3/4)
                        val capR = r - 20.dp.toPx()
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(accentColor.copy(alpha = 0.28f), Color.Transparent),
                                center = center,
                                radius = r * 1.02f
                            ),
                            radius = r * 1.02f,
                            center = center
                        )
                        drawCircle(
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFFFFF4E3), Color(0xFFE5A467), Color(0xFF9E5A27), Color(0xFFFFE8C8)),
                                start = Offset(center.x - capR, center.y - capR),
                                end = Offset(center.x + capR, center.y + capR)
                            ),
                            radius = capR,
                            center = center
                        )
                        val faceR = capR * 0.85f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFFFECCF), Color(0xFFE09556), Color(0xFF9D5322)),
                                center = Offset(center.x - faceR * 0.25f, center.y - faceR * 0.25f),
                                radius = faceR * 1.35f
                            ),
                            radius = faceR,
                            center = center
                        )
                        drawCircle(
                            color = Color(0xFFFFF5E0).copy(alpha = 0.82f),
                            radius = faceR,
                            center = center,
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                        drawCircle(
                            color = Color(0xFF6B3614).copy(alpha = 0.45f),
                            radius = faceR * 0.78f,
                            center = center,
                            style = Stroke(width = 1.dp.toPx())
                        )

                        // Crisp glowing indicator needle
                        val angleRad = Math.toRadians((startDeg + norm * totalSweep).toDouble())
                        val p1 = Offset(
                            center.x + cos(angleRad).toFloat() * (faceR * 0.44f),
                            center.y + sin(angleRad).toFloat() * (faceR * 0.44f)
                        )
                        val p2 = Offset(
                            center.x + cos(angleRad).toFloat() * (faceR - 3.dp.toPx()),
                            center.y + sin(angleRad).toFloat() * (faceR - 3.dp.toPx())
                        )
                        drawLine(Color(0xFF4A2208), p1, p2, strokeWidth = 4.2.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(Color(0xFFFFF5DC), p1, p2, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                        drawCircle(accentColor, radius = 2.6.dp.toPx(), center = p2)
                    }

                    // Live value centered cleanly inside the dial
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = valueText,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = "DRAG ↕",
                            fontSize = 8.sp,
                            color = TextMuted,
                            letterSpacing = 0.8.sp
                        )
                    }
                }

                // Compact Reset + Done footer (48dp-safe touch targets)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .height(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF232A3A))
                            .border(1.dp, Color(0xFF3A445C), RoundedCornerShape(8.dp))
                            .clickable { currentOnValueChange(defaultValue) }
                            .testTag("zoomed_knob_reset"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("RESET", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .height(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(accentColor)
                            .clickable { showZoomDialog = false }
                            .testTag("zoomed_knob_done"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("DONE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF10131C))
                    }
                }
            }
        }
    }

    Column(
        modifier = modifier
            .widthIn(min = 50.dp)
            .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (isDragging && !showZoomDialog) {
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, -135),
                properties = PopupProperties(focusable = false, clippingEnabled = false)
            ) {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xEE181818))
                        .border(1.5.dp, accentColor, RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(label.uppercase(), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                    Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = size.minDimension / 2f
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val arcR = r - 4.dp.toPx()
                            val tl = Offset(center.x - arcR, center.y - arcR)
                            val sz = Size(arcR * 2f, arcR * 2f)
                            drawArc(Color(0xFF333333), 135f, 270f, false, tl, sz, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
                            val vs = if (bipolar) 270f else 135f
                            val vw = if (bipolar) (norm - 0.5f) * 270f else norm * 270f
                            drawArc(accentColor, vs, vw, false, tl, sz, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
                        }
                        Text(valueText, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    }
                }
            }
        }
        if (!showValueInside) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(maxOf(knobSize, 48.dp))
                .pointerInput(valueRange) {
                    detectTapGestures(
                        onTap = { showZoomDialog = true },
                        onDoubleTap = { currentOnValueChange(defaultValue) }
                    )
                }
                .pointerInput(valueRange) {
                    detectDragGestures(
                        onDragStart = { isDragging = true },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false }
                    ) { change, dragAmount ->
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

                // Outer tick dots
                for (t in 0..8) {
                    val ang = Math.toRadians((startDeg + (t / 8f) * totalSweep).toDouble())
                    val dotPos = Offset(
                        center.x + cos(ang).toFloat() * (r - 1.dp.toPx()),
                        center.y + sin(ang).toFloat() * (r - 1.dp.toPx())
                    )
                    drawCircle(TextMuted.copy(alpha = 0.6f), radius = 1.dp.toPx(), center = dotPos)
                }

                // Track arc
                drawArc(
                    color = BevelDark,
                    startAngle = startDeg,
                    sweepAngle = totalSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                )

                // Value arc
                val valStart = if (bipolar) startDeg + totalSweep * 0.5f else startDeg
                val valSweep = if (bipolar) (norm - 0.5f) * totalSweep else norm * totalSweep
                drawArc(
                    color = accentColor,
                    startAngle = valStart,
                    sweepAngle = valSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                )

                // Soft outer luminous glow halo (Image 3 GTE & Image 4 GMFX)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.30f), Color.Transparent),
                        center = center,
                        radius = r * 1.05f
                    ),
                    radius = r * 1.05f,
                    center = center
                )

                // 3D Brushed Rose-Gold / Copper-Champagne Metallic Cycle Knob
                val capR = r - 7.dp.toPx()
                drawCircle(
                    color = Color(0xFF4B280D).copy(alpha = 0.45f),
                    radius = capR * 1.03f,
                    center = Offset(center.x, center.y + 1.5.dp.toPx())
                )
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFFF4E3), Color(0xFFE5A467), Color(0xFF9E5A27), Color(0xFFFFE8C8)),
                        start = Offset(center.x - capR, center.y - capR),
                        end = Offset(center.x + capR, center.y + capR)
                    ),
                    radius = capR,
                    center = center
                )
                val faceR = capR * 0.83f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFECCF), Color(0xFFE09556), Color(0xFFA25724)),
                        center = Offset(center.x - faceR * 0.25f, center.y - faceR * 0.28f),
                        radius = faceR * 1.38f
                    ),
                    radius = faceR,
                    center = center
                )
                drawCircle(
                    color = Color(0xFFFFF6E6).copy(alpha = 0.85f),
                    radius = faceR,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = Color(0xFF7D431C).copy(alpha = 0.42f),
                    radius = faceR * 0.76f,
                    center = center,
                    style = Stroke(width = 0.8.dp.toPx())
                )

                if (!showValueInside) {
                    val angleRad = Math.toRadians((startDeg + norm * totalSweep).toDouble())
                    val p1 = Offset(
                        center.x + cos(angleRad).toFloat() * (faceR * 0.34f),
                        center.y + sin(angleRad).toFloat() * (faceR * 0.34f)
                    )
                    val p2 = Offset(
                        center.x + cos(angleRad).toFloat() * (faceR * 0.90f),
                        center.y + sin(angleRad).toFloat() * (faceR * 0.90f)
                    )
                    drawLine(Color(0xFF4A2208), p1, p2, strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(Color(0xFFFFF5DC), p1, p2, strokeWidth = 1.3.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(accentColor, radius = 1.6.dp.toPx(), center = p2)
                }
            }
            if (showValueInside) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontSize = (knobSize.value * 0.22f).sp
                )
            }
        }
        Text(
            text = if (showValueInside) label else valueText,
            style = MaterialTheme.typography.labelMedium,
            fontSize = if (showValueInside) 11.sp else 9.sp,
            color = if (showValueInside) TextSecondary else accentColor,
            maxLines = 1
        )
    }
}

/**
 * Audio Evolution Mobile horizontal filled pill slider (used in Vocal Tune Pro top bar & FX bars).
 */
@Composable
fun AmberPillSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    valueText: String,
    onValueChange: (Float) -> Unit,
    accentColor: Color = AccentAmber,
    modifier: Modifier = Modifier
) {
    val currentOnChange by rememberUpdatedState(onValueChange)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val norm = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (label.isNotEmpty()) {
            Text(label, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = TextPrimary, maxLines = 1)
            Spacer(Modifier.height(2.dp))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF3E3E3E))
                .border(1.dp, BevelDark, RoundedCornerShape(4.dp))
                .pointerInput(valueRange) {
                    detectTapGestures { pos ->
                        val n = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        currentOnChange(valueRange.start + n * span)
                    }
                }
                .pointerInput(valueRange) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val n = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        currentOnChange(valueRange.start + n * span)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(norm)
                    .fillMaxHeight()
                    .align(Alignment.CenterStart)
                    .background(accentColor)
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                fontSize = 10.sp,
                color = if (norm > 0.5f) ChassisDeep else TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Audio Evolution Mobile horizontal groove slider with metallic round thumb (PAN, Sends, Mixer Page 2 EQ!).
 */
@Composable
fun HorizontalGrooveSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChange: (Float) -> Unit,
    leftLabel: String = "",
    rightLabel: String = "",
    modifier: Modifier = Modifier
) {
    val currentOnChange by rememberUpdatedState(onValueChange)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val norm = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .pointerInput(valueRange) {
                    detectTapGestures { pos ->
                        val n = ((pos.x - 10.dp.toPx()) / (size.width - 20.dp.toPx()).coerceAtLeast(1f)).coerceIn(0f, 1f)
                        currentOnChange(valueRange.start + n * span)
                    }
                }
                .pointerInput(valueRange) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val n = ((change.position.x - 10.dp.toPx()) / (size.width - 20.dp.toPx()).coerceAtLeast(1f)).coerceIn(0f, 1f)
                        currentOnChange(valueRange.start + n * span)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pad = 10.dp.toPx()
                val cy = size.height / 2f
                val trackH = 4.5.dp.toPx()
                val trackW = (size.width - pad * 2).coerceAtLeast(4f)
                val tx = pad + norm * trackW
                // Dark emerald recessed slot + gold hairline border (Image 2 Grand Gate)
                drawRoundRect(
                    color = Color(0xFF0A241C),
                    topLeft = Offset(pad, cy - trackH / 2f),
                    size = Size(trackW, trackH),
                    cornerRadius = CornerRadius(trackH / 2f)
                )
                drawRoundRect(
                    color = Color(0xFFD9B25F).copy(alpha = 0.28f),
                    topLeft = Offset(pad, cy - trackH / 2f),
                    size = Size(trackW, trackH),
                    cornerRadius = CornerRadius(trackH / 2f),
                    style = Stroke(0.8f)
                )
                // Luminous warm gold active bar + soft halo
                val fillW = (tx - pad).coerceAtLeast(0f)
                if (fillW > 1f) {
                    drawRoundRect(
                        color = AccentGoldBright.copy(alpha = 0.30f),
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
                val tr = 7.2.dp.toPx()
                drawCircle(AccentGoldBright.copy(alpha = 0.26f), radius = tr + 3.dp.toPx(), center = Offset(tx, cy))
                drawCircle(Color.Black.copy(alpha = 0.5f), radius = tr + 1.dp.toPx(), center = Offset(tx, cy + 1.dp.toPx()))
                drawCircle(
                    brush = Brush.linearGradient(
                        listOf(Color(0xFFFFF3C6), Color(0xFFE2AF4B), Color(0xFF8F5E17), Color(0xFFFFE598)),
                        start = Offset(tx - tr, cy - tr),
                        end = Offset(tx + tr, cy + tr)
                    ),
                    radius = tr,
                    center = Offset(tx, cy)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF1F7A60), Color(0xFF0A261E), Color(0xFF030D0A)),
                        center = Offset(tx - tr * 0.2f, cy - tr * 0.2f),
                        radius = tr * 0.9f
                    ),
                    radius = tr * 0.64f,
                    center = Offset(tx, cy)
                )
                drawCircle(Color(0xFFFFF5D4).copy(alpha = 0.72f), radius = tr * 0.22f, center = Offset(tx - tr * 0.18f, cy - tr * 0.18f))
            }
        }
        if (leftLabel.isNotEmpty() || rightLabel.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(leftLabel, style = MaterialTheme.typography.labelSmall, fontSize = 8.5.sp, color = AccentAmber)
                Text(rightLabel, style = MaterialTheme.typography.labelSmall, fontSize = 8.5.sp, color = AccentAmber)
            }
        }
    }
}

/**
 * Iconic Audio Evolution Mobile ribbed metallic 3D silver vertical mixer fader with dB scale (6, 0, -6, -12, -24, -inf).
 */
@Composable
fun VerticalHardwareFader(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1.2f,
    onValueChange: (Float) -> Unit,
    accentColor: Color = AccentAmber,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val currentOnChange by rememberUpdatedState(onValueChange)
    val currentNorm by rememberUpdatedState(((value - valueRange.start) / (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)).coerceIn(0f, 1f))
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val norm = currentNorm
    var thumbGrabbed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .widthIn(min = if (compact) 34.dp else 48.dp)
            .pointerInput(valueRange) {
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitPointerEvent().changes.firstOrNull { it.pressed && !it.previousPressed } ?: continue
                        val topPad = 17.dp.toPx()
                        val usableH = (size.height - 34.dp.toPx()).coerceAtLeast(1f)
                        val thumbY = topPad + (1f - currentNorm) * usableH
                        val hitThumb = kotlin.math.abs(down.position.y - thumbY) <= (if (compact) 26.dp else 32.dp).toPx()
                        if (!hitThumb) {
                            // Let parent verticalScroll handle the swipe without accidentally changing volume!
                            continue
                        }
                        thumbGrabbed = true
                        down.consume()
                        val pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) {
                                break
                            }
                            change.consume()
                            val n = 1f - ((change.position.y - topPad) / usableH).coerceIn(0f, 1f)
                            currentOnChange(valueRange.start + n * span)
                        }
                        thumbGrabbed = false
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = if (compact) size.width * 0.40f else size.width * 0.44f
            val topPad = 17.dp.toPx()
            val botPad = 17.dp.toPx()
            val trackH = (size.height - topPad - botPad).coerceAtLeast(10f)

            // Recessed dark groove
            drawRoundRect(
                color = Color(0xFF101010),
                topLeft = Offset(cx - 2.2.dp.toPx(), topPad),
                size = Size(4.4.dp.toPx(), trackH),
                cornerRadius = CornerRadius(2.dp.toPx())
            )

            // Tick marks matching Audio Evolution / Cubasis mixer (6, 0, -6, -12, -24, -inf)
            val tickOuter = if (compact) 11.dp.toPx() else 15.dp.toPx()
            val tickInner = if (compact) 5.5.dp.toPx() else 8.dp.toPx()
            for (i in 0..5) {
                val ty = topPad + (i / 5f) * trackH
                val col = if (i == 1) AccentAmber else TextMuted
                drawLine(col, Offset(cx - tickOuter, ty), Offset(cx - tickInner, ty), 1.dp.toPx())
                drawLine(col, Offset(cx + tickInner, ty), Offset(cx + tickOuter, ty), 1.dp.toPx())
            }

            // Brushed Copper / Terracotta-Amber Rectangular 3D Hardware Fader Cap (matching Image 1 GGE!)
            val thumbY = topPad + (1f - norm) * trackH
            val capW = if (compact) 21.dp.toPx() else 28.dp.toPx()
            val capH = if (compact) 28.dp.toPx() else 34.dp.toPx()
            val capLeft = cx - capW / 2f
            val capTop = thumbY - capH / 2f
            val capR = 3.5.dp.toPx()
            // Warm drop shadow
            drawRoundRect(
                color = Color(0xFF421C06).copy(alpha = 0.50f),
                topLeft = Offset(capLeft + 1.dp.toPx(), capTop + 3.dp.toPx()),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(capR)
            )
            // Brushed terracotta-copper metallic 3D body
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFDDB0), Color(0xFFF29A49), Color(0xFFD66A22), Color(0xFF9F4410), Color(0xFFE3833A)),
                    startY = capTop,
                    endY = capTop + capH
                ),
                topLeft = Offset(capLeft, capTop),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(capR)
            )
            drawRoundRect(
                color = Color(0xFF6B2A07),
                topLeft = Offset(capLeft, capTop),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(capR),
                style = Stroke(1.3.dp.toPx())
            )
            // Specular top bevel glint
            drawLine(
                color = Color(0xFFFFF3DC).copy(alpha = 0.85f),
                start = Offset(capLeft + 2.dp.toPx(), capTop + 1.5.dp.toPx()),
                end = Offset(capLeft + capW - 2.dp.toPx(), capTop + 1.5.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Recessed horizontal center grip notch (shadow + cream highlight)
            drawLine(
                color = Color(0xFF5A2104),
                start = Offset(capLeft + 2.dp.toPx(), thumbY - 0.5.dp.toPx()),
                end = Offset(capLeft + capW - 2.dp.toPx(), thumbY - 0.5.dp.toPx()),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFFFF3DA),
                start = Offset(capLeft + 2.5.dp.toPx(), thumbY + 1.2.dp.toPx()),
                end = Offset(capLeft + capW - 2.5.dp.toPx(), thumbY + 1.2.dp.toPx()),
                strokeWidth = 1.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        // dB scale labels along right edge of fader
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .align(Alignment.CenterEnd)
                .padding(vertical = 10.dp, horizontal = if (compact) 0.dp else 1.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            listOf("6", "0", "-6", "-12", "-24", "-∞").forEach { lbl ->
                Text(lbl, style = MaterialTheme.typography.labelSmall, fontSize = if (compact) 6.sp else 7.sp, color = TextMuted)
            }
        }
    }
}

/**
 * Classic Audio Evolution Mobile green -> amber -> red vertical segmented LED Peak Meter.
 */
@Composable
fun VerticalLedMeter(
    level: Float,
    rms: Float? = null,
    segments: Int = 24,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .background(Color(0xFF141414))
            .border(0.75.dp, Color(0xFF3E3E3E))
            .padding(1.5.dp)
    ) {
        val gap = 1.4.dp.toPx()
        val segH = ((size.height - gap * (segments - 1)) / segments).coerceAtLeast(1f)
        val litCount = (level.coerceIn(0f, 1.05f) * segments).roundToInt().coerceIn(0, segments)
        val rmsLit = rms?.let { (it.coerceIn(0f, 1f) * segments).roundToInt() } ?: 0

        for (i in 0 until segments) {
            val y = size.height - (i + 1) * segH - i * gap
            val baseColor = when {
                i >= segments - 3 -> AccentRed
                i >= segments - 8 -> Color(0xFFE8D138)
                else -> Color(0xFF8BE23E) // Iconic lime-green LEDs from Image 5!
            }
            drawRect(
                color = when {
                    i < litCount -> baseColor
                    i < rmsLit -> baseColor.copy(alpha = 0.65f)
                    else -> Color(0xFF2B2E28)
                },
                topLeft = Offset(0f, y),
                size = Size(size.width, segH)
            )
        }
    }
}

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
            .background(Color(0xFF141414))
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
                else -> Color(0xFF8BE23E)
            }
            drawRect(
                color = if (i < litCount) col else Color(0xFF2B2E28),
                topLeft = Offset(x, 0f),
                size = Size(segW, size.height)
            )
        }
    }
}

@Composable
fun StereoCorrelationMeter(
    correlation: Float,
    modifier: Modifier = Modifier
) {
    val c = correlation.coerceIn(-1f, 1f)
    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("-1", style = MaterialTheme.typography.labelSmall, color = AccentRed)
            Text("CORRELATION", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text("+1", style = MaterialTheme.typography.labelSmall, color = AccentGreen)
        }
        Spacer(Modifier.height(3.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(LcdScreenBg)
                .border(0.75.dp, BevelBorder, RoundedCornerShape(2.dp))
        ) {
            val cx = size.width / 2f
            drawLine(TextMuted, Offset(cx, 0f), Offset(cx, size.height), 1.dp.toPx())
            val markerX = cx + c * (size.width * 0.45f)
            drawRoundRect(
                color = if (c >= 0f) AccentGreen else AccentRed,
                topLeft = Offset(min(cx, markerX), 2.dp.toPx()),
                size = Size(abs(markerX - cx).coerceAtLeast(4.dp.toPx()), size.height - 4.dp.toPx()),
                cornerRadius = CornerRadius(1.dp.toPx())
            )
        }
    }
}

/**
 * Matte dark beveled hardware square push button (`M`, `S`, `O`) matching Audio Evolution Mobile.
 */
@Composable
fun HardwarePillButton(
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    visualWidth: Dp = 44.dp,
    visualHeight: Dp = 32.dp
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
                    if (active) activeColor else Color(0xFF343434)
                )
                .border(
                    width = 1.dp,
                    color = if (active) activeColor else Color(0xFF151515),
                    shape = RoundedCornerShape(4.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (active) ChassisDeep else TextPrimary,
                maxLines = 1
            )
        }
    }
}
