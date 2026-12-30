package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.cos
import kotlin.math.sin

/**
 * Restored v3.5 floating precision zoom dial: tap any knob/dial or fader value pill
 * to magnify it to 148dp for clear viewing and smooth fine-grain adjustment.
 */
@Composable
fun PedalZoomKnobDialog(
    label: String,
    valueText: String,
    norm: Float,
    defaultNorm: Float = 0.5f,
    accentColor: Color,
    onNormChange: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val curNorm by rememberUpdatedState(norm.coerceIn(0f, 1f))
    val curOnChange by rememberUpdatedState(onNormChange)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true)
    ) {
        Column(
            modifier = Modifier
                .width(228.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF1D2332), Color(0xFF10141D))))
                .border(1.6.dp, accentColor.copy(alpha = 0.9f), RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("pedal_zoomed_knob_dialog"),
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

            Box(
                modifier = Modifier
                    .size(150.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = { curOnChange(defaultNorm.coerceIn(0f, 1f)) })
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            val delta = -drag.y / 220f + drag.x / 320f
                            curOnChange((curNorm + delta).coerceIn(0f, 1f))
                        }
                    }
                    .testTag("pedal_zoomed_knob_dial"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val arcR = r - 10.dp.toPx()
                    val topLeft = Offset(center.x - arcR, center.y - arcR)
                    val arcSize = Size(arcR * 2f, arcR * 2f)
                    val startDeg = 135f
                    val totalSweep = 270f

                    // Outer ticks
                    for (t in 0..20) {
                        val ang = Math.toRadians((startDeg + (t / 20f) * totalSweep).toDouble())
                        val major = t % 5 == 0
                        val r1 = r - 1.dp.toPx()
                        val r2 = r - if (major) 6.5.dp.toPx() else 3.8.dp.toPx()
                        drawLine(
                            color = if (major) accentColor.copy(alpha = 0.85f) else TextMuted.copy(alpha = 0.45f),
                            start = Offset(center.x + cos(ang).toFloat() * r1, center.y + sin(ang).toFloat() * r1),
                            end = Offset(center.x + cos(ang).toFloat() * r2, center.y + sin(ang).toFloat() * r2),
                            strokeWidth = if (major) 2.dp.toPx() else 1.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Track & active value arc
                    drawArc(
                        color = Color(0xFF283044),
                        startAngle = startDeg,
                        sweepAngle = totalSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = accentColor,
                        startAngle = startDeg,
                        sweepAngle = norm.coerceIn(0f, 1f) * totalSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Dark matte studio cap + subtle highlight rim
                    val capR = r - 21.dp.toPx()
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF393E46), Color(0xFF1E2228), Color(0xFF111317)),
                            center = Offset(center.x - capR * 0.25f, center.y - capR * 0.28f),
                            radius = capR * 1.4f
                        ),
                        radius = capR,
                        center = center
                    )
                    drawCircle(
                        color = accentColor.copy(alpha = 0.65f),
                        radius = capR,
                        center = center,
                        style = Stroke(width = 1.4.dp.toPx())
                    )

                    // Sharp glowing indicator pointer
                    val ang = Math.toRadians((startDeg + norm.coerceIn(0f, 1f) * totalSweep).toDouble())
                    val p1 = Offset(center.x + cos(ang).toFloat() * (capR * 0.56f), center.y + sin(ang).toFloat() * (capR * 0.56f))
                    val p2 = Offset(center.x + cos(ang).toFloat() * (capR - 3.dp.toPx()), center.y + sin(ang).toFloat() * (capR - 3.dp.toPx()))
                    drawLine(Color.White, p1, p2, strokeWidth = 2.8.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(accentColor, radius = 3.dp.toPx(), center = p2)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = valueText,
                        fontFamily = JetBrainsMonoFont,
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
                        .clickable { curOnChange(defaultNorm.coerceIn(0f, 1f)) }
                        .testTag("pedal_zoomed_knob_reset"),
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
                        .clickable(onClick = onDismiss)
                        .testTag("pedal_zoomed_knob_done"),
                    contentAlignment = Alignment.Center
                ) {
                    Text("DONE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF10131C))
                }
            }
        }
    }
}
