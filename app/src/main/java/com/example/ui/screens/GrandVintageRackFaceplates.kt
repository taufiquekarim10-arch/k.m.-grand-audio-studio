package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.filled.Mic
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.components.PedalZoomKnobDialog
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.SpaceGroteskFont
import com.example.ui.theme.TextPrimary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.math.sin

// ============================================================================
// Iconic Brushed Vintage Analog Rack Faceplates
// (Select flagship studio units: Crimson Comp/Saturator, Olive EQ, Gunmetal Limiter)
// ============================================================================

internal data class VintageKnobSpec(
    val label: String,
    val valueText: String,
    val norm: Float,
    val defaultNorm: Float = 0.5f,
    val onNormChange: (Float) -> Unit
)

private data class VintageFaderSpec(
    val label: String,
    val valueText: String,
    val norm: Float,
    val defaultNorm: Float = 0.5f,
    val onNormChange: (Float) -> Unit
)

@Composable
internal fun BrushedMetalBackground(
    topColor: Color,
    midColor: Color,
    bottomColor: Color,
    grainAlpha: Float = 0.08f,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to topColor,
                    0.12f to midColor,
                    0.82f to midColor.copy(alpha = 0.96f),
                    1.0f to bottomColor
                )
            )
        )
        // Subtle horizontal brushed anodized grain lines
        val step = 3.dp.toPx()
        var y = 0f
        var idx = 0
        while (y < size.height) {
            val shade = when (idx % 5) {
                0 -> Color.White.copy(alpha = grainAlpha * 0.7f)
                2 -> Color.Black.copy(alpha = grainAlpha * 0.95f)
                else -> Color.White.copy(alpha = grainAlpha * 0.25f)
            }
            drawLine(shade, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            y += step
            idx++
        }
        // Subtle top machined lip highlight & bottom bevel shadow
        drawLine(Color.White.copy(alpha = 0.28f), Offset(0f, 1.dp.toPx()), Offset(size.width, 1.dp.toPx()), strokeWidth = 1.5.dp.toPx())
        drawLine(Color.Black.copy(alpha = 0.55f), Offset(0f, size.height - 1.dp.toPx()), Offset(size.width, size.height - 1.dp.toPx()), strokeWidth = 2.5.dp.toPx())
        // Corner rack screw rivets
        val rivetOff = 9.dp.toPx()
        val rivets = listOf(
            Offset(rivetOff, rivetOff),
            Offset(size.width - rivetOff, rivetOff),
            Offset(rivetOff, size.height - rivetOff),
            Offset(size.width - rivetOff, size.height - rivetOff)
        )
        rivets.forEach { c ->
            drawCircle(Color(0xFF141619), radius = 4.2.dp.toPx(), center = c)
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFFB8BDC4), Color(0xFF474B52)), center = Offset(c.x - 1.dp.toPx(), c.y - 1.dp.toPx()), radius = 4.dp.toPx()),
                radius = 3.2.dp.toPx(),
                center = c
            )
            drawLine(Color(0xFF1F2227), Offset(c.x - 2.dp.toPx(), c.y - 1.2.dp.toPx()), Offset(c.x + 2.dp.toPx(), c.y + 1.2.dp.toPx()), strokeWidth = 1.dp.toPx())
        }
    }
}

@Composable
internal fun VintageTopHeaderBar(
    title: String,
    trackName: String,
    accentColor: Color,
    enabled: Boolean,
    presets: List<PedalPresetEntry>,
    onToggleEnabled: () -> Unit
) {
    var presetMenuOpen by remember { mutableStateOf(false) }
    var selectedPreset by remember(title) { mutableStateOf(presets.firstOrNull()?.name ?: "Default") }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .background(Color(0xFF181A1F))
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Effects / ", fontSize = 9.sp, color = Color(0xFF9EA6B2))
            Text(title, fontFamily = SpaceGroteskFont, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
            Box(Modifier.width(1.dp).height(13.dp).background(Color(0xFF39404A)))
            Row(
                modifier = Modifier
                    .height(18.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (enabled) accentColor.copy(alpha = 0.28f) else Color(0xFF282E36))
                    .border(0.9.dp, if (enabled) accentColor else Color(0xFF474E59), RoundedCornerShape(9.dp))
                    .clickable(onClick = onToggleEnabled)
                    .padding(horizontal = 7.dp)
                    .testTag("vintage_on_pill_${title.lowercase().replace(' ', '_')}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.5.dp)
                        .shadow(if (enabled) 5.dp else 0.dp, CircleShape, ambientColor = accentColor, spotColor = accentColor)
                        .clip(CircleShape)
                        .background(if (enabled) accentColor else Color(0xFF5A616C))
                )
                Text(if (enabled) "ON" else "OFF", fontSize = 7.2.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            }
            Box(Modifier.width(1.dp).height(13.dp).background(Color(0xFF39404A)))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Icon(Icons.Filled.Mic, contentDescription = null, tint = Color(0xFFD0D6DE), modifier = Modifier.size(10.dp))
                Text(trackName, fontSize = 8.8.sp, color = Color(0xFFDDE2E8), maxLines = 1)
            }
            if (presets.isNotEmpty()) {
                Box {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { presetMenuOpen = true }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text("Preset:", fontSize = 8.8.sp, color = Color(0xFF8C96A5))
                        Text(selectedPreset, fontSize = 8.8.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1)
                    }
                    DropdownMenu(
                        expanded = presetMenuOpen,
                        onDismissRequest = { presetMenuOpen = false },
                        modifier = Modifier.background(Color(0xFF1D2128)).border(0.9.dp, accentColor)
                    ) {
                        presets.forEach { entry ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        entry.name,
                                        color = if (entry.name == selectedPreset) accentColor else TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = if (entry.name == selectedPreset) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    presetMenuOpen = false
                                    selectedPreset = entry.name
                                    entry.apply()
                                }
                            )
                        }
                    }
                }
            }
        }
        Text("ANALOG RACK", fontFamily = JetBrainsMonoFont, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7D8592), letterSpacing = 0.8.sp)
    }
}

@Composable
internal fun VintageBottomBar(
    enabled: Boolean,
    accentColor: Color,
    peakLevel: Float,
    mix: Float,
    showMixSlider: Boolean,
    onMix: (Float) -> Unit,
    onToggleEnabled: () -> Unit
) {
    val inDbText = if (peakLevel <= 0.001f) "-∞" else String.format("%.1f", 20f * log10(peakLevel.coerceAtLeast(0.001f)))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .background(Color(0xFF15171B))
            .border(0.5.dp, Color(0xFF2B2F37))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Wide dark BYPASS button
        Box(
            modifier = Modifier
                .width(78.dp)
                .height(22.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (!enabled) Color(0xFF3A1C1C) else Color(0xFF22262D))
                .border(0.9.dp, if (!enabled) Color(0xFFEF4444) else Color(0xFF474E59), RoundedCornerShape(4.dp))
                .clickable(onClick = onToggleEnabled)
                .testTag("vintage_bypass_btn"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (!enabled) "BYPASSED" else "BYPASS",
                fontFamily = JetBrainsMonoFont,
                fontSize = 7.6.sp,
                fontWeight = FontWeight.Bold,
                color = if (!enabled) Color(0xFFFFB0B0) else Color(0xFFCDD4DE)
            )
        }

        // Compact horizontal LED meter
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("IN", fontFamily = JetBrainsMonoFont, fontSize = 6.8.sp, color = Color(0xFF8C95A3), fontWeight = FontWeight.Bold)
            Canvas(modifier = Modifier.width(56.dp).height(7.dp)) {
                val segs = 12
                val segW = (size.width - (segs - 1) * 1.5f) / segs
                val lit = (peakLevel.coerceIn(0f, 1f) * segs).roundToInt()
                for (i in 0 until segs) {
                    val col = when {
                        i >= 10 -> Color(0xFFEF4444)
                        i >= 7 -> Color(0xFFF59E0B)
                        else -> Color(0xFF22C55E)
                    }
                    drawRect(
                        color = if (i < lit) col else Color(0xFF282D36),
                        topLeft = Offset(i * (segW + 1.5f), 0f),
                        size = Size(segW, size.height)
                    )
                }
            }
            Text(inDbText, fontFamily = JetBrainsMonoFont, fontSize = 6.8.sp, color = Color(0xFFAEB7C4))
        }

        Spacer(Modifier.weight(1f))

        if (showMixSlider) {
            val curMix by rememberUpdatedState(mix.coerceIn(0f, 1f))
            val curOnMix by rememberUpdatedState(onMix)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("MIX", fontFamily = JetBrainsMonoFont, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB5BDC9))
                Box(
                    modifier = Modifier
                        .width(148.dp)
                        .height(22.dp)
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { change, drag ->
                                change.consume()
                                curOnMix((curMix + drag / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                            }
                        }
                        .pointerInput(Unit) {
                            detectTapGestures { off ->
                                curOnMix((off.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cy = size.height / 2f
                        drawRoundRect(
                            color = Color(0xFF0A0C0F),
                            topLeft = Offset(0f, cy - 2.5.dp.toPx()),
                            size = Size(size.width, 5.dp.toPx()),
                            cornerRadius = CornerRadius(3.dp.toPx())
                        )
                        val fillW = size.width * curMix
                        drawRoundRect(
                            color = accentColor,
                            topLeft = Offset(0f, cy - 2.dp.toPx()),
                            size = Size(fillW, 4.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx())
                        )
                        // White slotted slider cap
                        val cx = fillW.coerceIn(6.dp.toPx(), size.width - 6.dp.toPx())
                        drawRoundRect(
                            color = Color(0xFFEBECEF),
                            topLeft = Offset(cx - 5.5.dp.toPx(), cy - 7.5.dp.toPx()),
                            size = Size(11.dp.toPx(), 15.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx())
                        )
                        drawLine(Color(0xFF1F2329), Offset(cx, cy - 5.dp.toPx()), Offset(cx, cy + 5.dp.toPx()), strokeWidth = 1.6.dp.toPx())
                    }
                }
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF0E1014))
                        .border(0.7.dp, Color(0xFF39404A), RoundedCornerShape(3.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("${(mix * 100).roundToInt()}%", fontFamily = JetBrainsMonoFont, fontSize = 7.2.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

@Composable
internal fun VintageRedRockerSwitch(
    label: String,
    active: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(34.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFF161313))
                .border(1.2.dp, Color(0xFF453636), RoundedCornerShape(3.dp))
                .clickable(onClick = onClick)
                .padding(3.dp)
                .testTag(testTag)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        Brush.verticalGradient(
                            if (active) listOf(Color(0xFFFF5252), Color(0xFFC81A1A), Color(0xFF6B0909))
                            else listOf(Color(0xFF751414), Color(0xFF4A0C0C), Color(0xFF280606))
                        )
                    )
                    .shadow(if (active) 6.dp else 0.dp, RoundedCornerShape(2.dp), ambientColor = Color(0xFFFF3030), spotColor = Color(0xFFFF3030))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .align(if (active) Alignment.TopCenter else Alignment.BottomCenter)
                        .background(if (active) Color(0xFFFFC1C1) else Color(0xFF9C2E2E))
                )
            }
        }
        Text(label, fontFamily = JetBrainsMonoFont, fontSize = 6.3.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFF5EFEF), letterSpacing = 0.5.sp)
    }
}

/**
 * Tactile fluted silver outer / colored inner rotary knob (inspired by top crimson unit).
 */
@Composable
internal fun VintageFlutedKnob(
    spec: VintageKnobSpec,
    sizeDp: Dp,
    centerColor: Color,
    zoomAccent: Color,
    onZoomOpen: () -> Unit
) {
    val curNorm by rememberUpdatedState(spec.norm.coerceIn(0f, 1f))
    val curOnChange by rememberUpdatedState(spec.onNormChange)

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(spec.label, fontFamily = JetBrainsMonoFont, fontSize = 7.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1)
        Box(
            modifier = Modifier
                .size(sizeDp)
                .pointerInput(spec.label) {
                    detectTapGestures(
                        onTap = { onZoomOpen() },
                        onDoubleTap = { curOnChange(spec.defaultNorm) }
                    )
                }
                .pointerInput(spec.label) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        curOnChange((curNorm - drag.y / 145f + drag.x / 210f).coerceIn(0f, 1f))
                    }
                }
                .testTag("vintage_fluted_${spec.label.lowercase().replace(' ', '_')}"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)
                val startDeg = 135f
                val sweep = 270f

                // Outer fine white scale ticks
                for (t in 0..20) {
                    val ang = Math.toRadians((startDeg + (t / 20f) * sweep).toDouble())
                    val major = t % 5 == 0
                    val r1 = r - 0.5.dp.toPx()
                    val r2 = r - if (major) 5.5.dp.toPx() else 3.dp.toPx()
                    drawLine(
                        color = if (major) Color.White else Color.White.copy(alpha = 0.65f),
                        start = Offset(c.x + cos(ang).toFloat() * r1, c.y + sin(ang).toFloat() * r1),
                        end = Offset(c.x + cos(ang).toFloat() * r2, c.y + sin(ang).toFloat() * r2),
                        strokeWidth = if (major) 1.5.dp.toPx() else 0.9.dp.toPx()
                    )
                }

                // Cast drop shadow
                drawCircle(Color.Black.copy(alpha = 0.45f), radius = r * 0.72f, center = Offset(c.x + 1.5.dp.toPx(), c.y + 2.5.dp.toPx()))

                // Fluted silver scalloped skirt
                val knobR = r * 0.72f
                val flutes = 16
                for (f in 0 until flutes) {
                    val fa = (f * 2f * PI.toFloat() / flutes)
                    val fx = c.x + cos(fa) * (knobR - 1.5.dp.toPx())
                    val fy = c.y + sin(fa) * (knobR - 1.5.dp.toPx())
                    drawCircle(if (f % 2 == 0) Color(0xFFDADFE6) else Color(0xFF7B828C), radius = 2.8.dp.toPx(), center = Offset(fx, fy))
                }
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFF0F2F5), Color(0xFFABB1BA), Color(0xFF565B63)), center = Offset(c.x - knobR * 0.25f, c.y - knobR * 0.25f), radius = knobR * 1.4f),
                    radius = knobR * 0.92f,
                    center = c
                )

                // Colored center cap
                val capR = knobR * 0.64f
                drawCircle(
                    brush = Brush.radialGradient(listOf(centerColor.copy(alpha = 0.95f), centerColor.copy(alpha = 0.7f)), center = Offset(c.x - capR * 0.2f, c.y - capR * 0.25f), radius = capR * 1.3f),
                    radius = capR,
                    center = c
                )
                drawCircle(Color.Black.copy(alpha = 0.45f), radius = capR, center = c, style = Stroke(1.2.dp.toPx()))

                // Pointer line
                val ang = Math.toRadians((startDeg + curNorm * sweep).toDouble())
                val p1 = Offset(c.x + cos(ang).toFloat() * (capR * 0.35f), c.y + sin(ang).toFloat() * (capR * 0.35f))
                val p2 = Offset(c.x + cos(ang).toFloat() * (knobR * 0.9f), c.y + sin(ang).toFloat() * (knobR * 0.9f))
                drawLine(Color.White, p1, p2, strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(3.dp))
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(onClick = onZoomOpen)
                .padding(horizontal = 5.dp, vertical = 1.dp)
        ) {
            Text(spec.valueText, fontFamily = JetBrainsMonoFont, fontSize = 6.7.sp, fontWeight = FontWeight.Bold, color = zoomAccent.copy(alpha = 0.95f), maxLines = 1)
        }
    }
}

/**
 * Chunky black ridged pointer dial (chicken-head / fluted bakelite style).
 */
@Composable
internal fun VintageBlackDial(
    spec: VintageKnobSpec,
    sizeDp: Dp,
    ridgeBar: Boolean = false,
    onZoomOpen: () -> Unit
) {
    val curNorm by rememberUpdatedState(spec.norm.coerceIn(0f, 1f))
    val curOnChange by rememberUpdatedState(spec.onNormChange)

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(spec.label, fontFamily = JetBrainsMonoFont, fontSize = if (ridgeBar) 8.sp else 7.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1)
        Box(
            modifier = Modifier
                .size(sizeDp)
                .pointerInput(spec.label) {
                    detectTapGestures(
                        onTap = { onZoomOpen() },
                        onDoubleTap = { curOnChange(spec.defaultNorm) }
                    )
                }
                .pointerInput(spec.label) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        curOnChange((curNorm - drag.y / 145f + drag.x / 210f).coerceIn(0f, 1f))
                    }
                }
                .testTag("vintage_dial_${spec.label.lowercase().replace(' ', '_')}"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)
                val startDeg = 135f
                val sweep = 270f

                for (t in 0..16) {
                    val ang = Math.toRadians((startDeg + (t / 16f) * sweep).toDouble())
                    val major = t % 4 == 0
                    val r1 = r - 0.5.dp.toPx()
                    val r2 = r - if (major) 5.dp.toPx() else 2.8.dp.toPx()
                    drawLine(
                        color = if (major) Color.White else Color.White.copy(alpha = 0.55f),
                        start = Offset(c.x + cos(ang).toFloat() * r1, c.y + sin(ang).toFloat() * r1),
                        end = Offset(c.x + cos(ang).toFloat() * r2, c.y + sin(ang).toFloat() * r2),
                        strokeWidth = if (major) 1.5.dp.toPx() else 0.9.dp.toPx()
                    )
                }

                val kR = r * 0.72f
                drawCircle(Color.Black.copy(alpha = 0.52f), radius = kR, center = Offset(c.x + 2.dp.toPx(), c.y + 3.dp.toPx()))
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFF454950), Color(0xFF1A1D21), Color(0xFF0A0B0D)), center = Offset(c.x - kR * 0.25f, c.y - kR * 0.25f), radius = kR * 1.45f),
                    radius = kR,
                    center = c
                )
                drawCircle(Color(0xFF5A6068).copy(alpha = 0.55f), radius = kR, center = c, style = Stroke(1.1.dp.toPx()))

                val ang = Math.toRadians((startDeg + curNorm * sweep).toDouble())
                val dx = cos(ang).toFloat()
                val dy = sin(ang).toFloat()
                if (ridgeBar) {
                    // Iconic chunky chicken-head center bar across dial
                    val nx = -dy
                    val ny = dx
                    val barLen = kR * 1.06f
                    val barW = kR * 0.22f
                    val path = Path().apply {
                        moveTo(c.x + dx * barLen + nx * barW * 0.65f, c.y + dy * barLen + ny * barW * 0.65f)
                        lineTo(c.x + dx * barLen - nx * barW * 0.65f, c.y + dy * barLen - ny * barW * 0.65f)
                        lineTo(c.x - dx * barLen - nx * barW, c.y - dy * barLen - ny * barW)
                        lineTo(c.x - dx * barLen + nx * barW, c.y - dy * barLen + ny * barW)
                        close()
                    }
                    drawPath(path, Brush.linearGradient(listOf(Color(0xFF3E424A), Color(0xFF14161A))))
                    drawPath(path, Color(0xFF6B717C).copy(alpha = 0.5f), style = Stroke(1.dp.toPx()))
                }
                // Crisp white pointer notch
                val p1 = Offset(c.x + dx * (kR * 0.32f), c.y + dy * (kR * 0.32f))
                val p2 = Offset(c.x + dx * (kR * 0.96f), c.y + dy * (kR * 0.96f))
                drawLine(Color.White, p1, p2, strokeWidth = if (ridgeBar) 2.6.dp.toPx() else 2.2.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(3.dp))
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(onClick = onZoomOpen)
                .padding(horizontal = 5.dp, vertical = 1.dp)
        ) {
            Text(spec.valueText, fontFamily = JetBrainsMonoFont, fontSize = 6.7.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF3F4F6), maxLines = 1)
        }
    }
}

/**
 * Warm backlit amber analog VU Meter (both round gunmetal hero & rectangular olive meter).
 */
@Composable
internal fun VintageAnalogVuMeter(
    level: Float,
    round: Boolean,
    label: String = "VU",
    clipOn: Boolean = false,
    modifier: Modifier = Modifier
) {
    val animLevel by animateFloatAsState(
        targetValue = level.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "vu_needle"
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c = Offset(w / 2f, h / 2f)
        val r = size.minDimension / 2f

        val clipPath = Path().apply {
            if (round) addOval(androidx.compose.ui.geometry.Rect(c.x - r, c.y - r, c.x + r, c.y + r))
            else addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 0f, w, h, CornerRadius(8.dp.toPx())))
        }

        // Outer metallic bezel
        if (round) {
            drawCircle(Brush.linearGradient(listOf(Color(0xFF1F2227), Color(0xFF5D636C), Color(0xFF17191D))), radius = r, center = c)
        } else {
            drawRoundRect(Brush.linearGradient(listOf(Color(0xFF1C2024), Color(0xFF535961), Color(0xFF121417))), cornerRadius = CornerRadius(8.dp.toPx()))
        }

        clipPath(clipPath) {
            // Warm vintage amber parchment dial face
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFE7D394), Color(0xFFCBB168), Color(0xFF8C7338)),
                    center = Offset(w * 0.5f, h * 0.25f),
                    radius = size.maxDimension * 0.85f
                )
            )
            // Arc scale
            val pivot = Offset(w / 2f, if (round) h * 0.88f else h * 1.15f)
            val arcR = if (round) r * 0.72f else h * 0.86f
            val scaleLeft = pivot.x - arcR
            val scaleTop = pivot.y - arcR
            val arcSize = Size(arcR * 2f, arcR * 2f)
            drawArc(Color(0xFF2B2313), startAngle = 228f, sweepAngle = 58f, useCenter = false, topLeft = Offset(scaleLeft, scaleTop), size = arcSize, style = Stroke(1.8.dp.toPx()))
            drawArc(Color(0xFFB32020), startAngle = 286f, sweepAngle = 26f, useCenter = false, topLeft = Offset(scaleLeft, scaleTop), size = arcSize, style = Stroke(2.8.dp.toPx()))

            // Tick marks
            for (i in 0..14) {
                val frac = i / 14f
                val ang = Math.toRadians((228f + frac * 84f).toDouble())
                val major = i % 3 == 0 || i == 14
                val tColor = if (frac > 0.68f) Color(0xFFB32020) else Color(0xFF261E0F)
                drawLine(
                    color = tColor,
                    start = Offset(pivot.x + cos(ang).toFloat() * (arcR - if (major) 7.dp.toPx() else 4.dp.toPx()), pivot.y + sin(ang).toFloat() * (arcR - if (major) 7.dp.toPx() else 4.dp.toPx())),
                    end = Offset(pivot.x + cos(ang).toFloat() * arcR, pivot.y + sin(ang).toFloat() * arcR),
                    strokeWidth = if (major) 1.6.dp.toPx() else 0.9.dp.toPx()
                )
            }

            // Live swinging needle
            val nAng = Math.toRadians((228f + animLevel * 84f).toDouble())
            val nx = cos(nAng).toFloat()
            val ny = sin(nAng).toFloat()
            drawLine(
                color = Color.Black.copy(alpha = 0.25f),
                start = Offset(pivot.x + 2.dp.toPx(), pivot.y),
                end = Offset(pivot.x + nx * (arcR * 0.96f) + 2.dp.toPx(), pivot.y + ny * (arcR * 0.96f)),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF1F1910),
                start = pivot,
                end = Offset(pivot.x + nx * (arcR * 0.96f), pivot.y + ny * (arcR * 0.96f)),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Glossy diagonal specular glass reflection
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.42f), Color.Transparent), center = Offset(w * 0.34f, h * 0.28f), radius = r * 0.55f),
                radius = r * 0.55f,
                center = Offset(w * 0.34f, h * 0.28f)
            )

            // Curved dark lower bezel shield (like gunmetal screenshot!)
            if (round) {
                val shield = Path().apply {
                    moveTo(0f, h * 0.66f)
                    quadraticTo(w * 0.5f, h * 0.54f, w, h * 0.66f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(shield, Brush.verticalGradient(listOf(Color(0xFF282B30), Color(0xFF0E1013))))
                // Glowing red clip jewel LED
                val ledC = Offset(w / 2f, h * 0.72f)
                val lit = clipOn || animLevel > 0.85f
                if (lit) drawCircle(Color(0xFFFF2B2B).copy(alpha = 0.45f), radius = 9.dp.toPx(), center = ledC)
                drawCircle(if (lit) Color(0xFFFF3838) else Color(0xFF541414), radius = 4.2.dp.toPx(), center = ledC)
                drawCircle(Color.White.copy(alpha = if (lit) 0.75f else 0.2f), radius = 1.4.dp.toPx(), center = Offset(ledC.x - 1.dp.toPx(), ledC.y - 1.dp.toPx()))
            }
        }
        // Subtle bezel inner rim
        if (round) {
            drawCircle(Color(0xFF1A1C20), radius = r, center = c, style = Stroke(4.dp.toPx()))
            drawCircle(Color(0xFF8C929C).copy(alpha = 0.45f), radius = r - 1.dp.toPx(), center = c, style = Stroke(0.9.dp.toPx()))
        } else {
            drawRoundRect(Color(0xFF191B1F), cornerRadius = CornerRadius(8.dp.toPx()), style = Stroke(3.dp.toPx()))
        }
    }
}

@Composable
internal fun VintageLouverVent(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val slots = 5
        val gap = 4.dp.toPx()
        val slotH = ((size.height - gap * (slots - 1)) / slots).coerceAtLeast(3.dp.toPx())
        for (i in 0 until slots) {
            val y = i * (slotH + gap)
            drawRoundRect(Color(0xFF0B0C0D), topLeft = Offset(0f, y), size = Size(size.width, slotH), cornerRadius = CornerRadius(slotH / 2f))
            drawLine(Color.White.copy(alpha = 0.28f), Offset(3.dp.toPx(), y + slotH + 0.8.dp.toPx()), Offset(size.width - 3.dp.toPx(), y + slotH + 0.8.dp.toPx()), strokeWidth = 0.9.dp.toPx())
        }
    }
}

@Composable
internal fun VintageDiamondMeshGrille(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.clip(RoundedCornerShape(5.dp)).background(Color(0xFF0D0E10)).border(1.5.dp, Color(0xFF7B8088), RoundedCornerShape(5.dp))) {
        val step = 8.dp.toPx()
        val cols = (size.width / step).toInt() + 1
        val rows = (size.height / step).toInt() + 1
        for (r in 0..rows) {
            for (c in 0..cols) {
                val cx = c * step + if (r % 2 == 0) 0f else step / 2f
                val cy = r * step
                val d = Path().apply {
                    moveTo(cx, cy - 2.6.dp.toPx())
                    lineTo(cx + 2.6.dp.toPx(), cy)
                    lineTo(cx, cy + 2.6.dp.toPx())
                    lineTo(cx - 2.6.dp.toPx(), cy)
                    close()
                }
                drawPath(d, Color(0xFF282B30))
                drawPath(d, Color(0xFF8C929C).copy(alpha = 0.35f), style = Stroke(0.6.dp.toPx()))
            }
        }
    }
}

@Composable
internal fun VintageGoldPushButton(
    number: String,
    label: String,
    active: Boolean,
    wide: Boolean = false,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, fontFamily = JetBrainsMonoFont, fontSize = 6.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFE8ECE6), maxLines = 1)
        Box(
            modifier = Modifier
                .width(if (wide) 52.dp else 32.dp)
                .height(25.dp)
                .shadow(if (active) 6.dp else 2.dp, RoundedCornerShape(3.dp), ambientColor = Color(0xFFFFD86A), spotColor = Color(0xFFFFD86A))
                .clip(RoundedCornerShape(3.dp))
                .background(
                    Brush.verticalGradient(
                        if (active) listOf(Color(0xFFFFF3C2), Color(0xFFE6BE5C), Color(0xFFB58A2D))
                        else listOf(Color(0xFFC6B37C), Color(0xFF96834D), Color(0xFF6B5B32))
                    )
                )
                .border(1.dp, if (active) Color(0xFFFFF8DC) else Color(0xFF3A301B), RoundedCornerShape(3.dp))
                .clickable(onClick = onClick)
                .testTag("vintage_eq_btn_${label.lowercase()}"),
            contentAlignment = Alignment.Center
        ) {
            Text(number, fontFamily = JetBrainsMonoFont, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF1F1A10))
        }
    }
}

@Composable
private fun VintageTallFader(
    spec: VintageFaderSpec,
    accentColor: Color,
    onZoomOpen: () -> Unit
) {
    val curNorm by rememberUpdatedState(spec.norm.coerceIn(0f, 1f))
    val curOnChange by rememberUpdatedState(spec.onNormChange)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.fillMaxHeight()
    ) {
        Text(spec.label, fontFamily = JetBrainsMonoFont, fontSize = 6.2.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1)
        Box(
            modifier = Modifier
                .weight(1f)
                .width(30.dp)
                .pointerInput(spec.label) {
                    detectTapGestures(onDoubleTap = { curOnChange(spec.defaultNorm) })
                }
                .pointerInput(spec.label) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        curOnChange((curNorm - drag.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f))
                    }
                }
                .testTag("vintage_fader_${spec.label.lowercase()}"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val padY = 8.dp.toPx()
                val usableH = (size.height - padY * 2f).coerceAtLeast(10f)
                // Horizontal notch ticks
                for (t in 0..8) {
                    val ty = padY + (t / 8f) * usableH
                    val tw = if (t == 4) 9.dp.toPx() else 5.dp.toPx()
                    drawLine(Color.White.copy(alpha = if (t == 4) 0.7f else 0.35f), Offset(cx - tw - 2.dp.toPx(), ty), Offset(cx - 2.dp.toPx(), ty), strokeWidth = 0.9.dp.toPx())
                    drawLine(Color.White.copy(alpha = if (t == 4) 0.7f else 0.35f), Offset(cx + 2.dp.toPx(), ty), Offset(cx + tw + 2.dp.toPx(), ty), strokeWidth = 0.9.dp.toPx())
                }
                // Deep recessed vertical track slot
                drawRoundRect(
                    color = Color(0xFF0A0C0B),
                    topLeft = Offset(cx - 2.6.dp.toPx(), padY),
                    size = Size(5.2.dp.toPx(), usableH),
                    cornerRadius = CornerRadius(2.5.dp.toPx())
                )
                // Round metallic cap
                val cy = padY + (1f - curNorm) * usableH
                drawCircle(Color.Black.copy(alpha = 0.55f), radius = 7.5.dp.toPx(), center = Offset(cx + 1.dp.toPx(), cy + 2.dp.toPx()))
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFF4D5258), Color(0xFF17191C), Color(0xFF090A0B)), center = Offset(cx - 2.dp.toPx(), cy - 2.dp.toPx()), radius = 10.dp.toPx()),
                    radius = 7.2.dp.toPx(),
                    center = Offset(cx, cy)
                )
                drawCircle(accentColor.copy(alpha = 0.85f), radius = 2.dp.toPx(), center = Offset(cx, cy))
            }
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(3.dp))
                .background(Color.Black.copy(alpha = 0.48f))
                .clickable(onClick = onZoomOpen)
                .padding(horizontal = 4.dp, vertical = 1.dp)
        ) {
            Text(spec.valueText, fontFamily = JetBrainsMonoFont, fontSize = 6.2.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF3E2B3), maxLines = 1, textAlign = TextAlign.Center)
        }
    }
}

// ============================================================================
// 1. CRIMSON BRUSHED ANALOG RACK (Compressor & Grand Saturator)
// ============================================================================

@Composable
fun VintageCrimsonCompRack(
    title: String,
    enabled: Boolean,
    trackName: String,
    thresholdDb: Float,
    ratio: Float,
    attackMs: Float,
    releaseMs: Float,
    makeupDb: Float,
    mix: Float,
    grDb: Float,
    peakLevel: Float,
    onToggleEnabled: () -> Unit,
    onThreshold: (Float) -> Unit,
    onRatio: (Float) -> Unit,
    onAttack: (Float) -> Unit,
    onRelease: (Float) -> Unit,
    onMakeup: (Float) -> Unit,
    onMix: (Float) -> Unit
) {
    var zoomSpec by remember { mutableStateOf<VintageKnobSpec?>(null) }
    val accent = Color(0xFFFF4D4D)

    val atkSpec = VintageKnobSpec("ATTACK", "${attackMs.roundToInt()} ms", ((attackMs - 0.5f) / 79.5f).coerceIn(0f, 1f), 0.1f) { onAttack((0.5f + it * 79.5f).coerceIn(0.5f, 80f)) }
    val relSpec = VintageKnobSpec("RELEASE", "${releaseMs.roundToInt()} ms", ((releaseMs - 15f) / 485f).coerceIn(0f, 1f), 0.22f) { onRelease((15f + it * 485f).coerceIn(15f, 500f)) }
    val thrSpec = VintageKnobSpec("THRESH", "${thresholdDb.roundToInt()} dB", ((thresholdDb + 40f) / 40f).coerceIn(0f, 1f), 0.52f) { onThreshold((it * 40f - 40f).coerceIn(-40f, 0f)) }
    val ratioSpec = VintageKnobSpec("RATIO", String.format("%.1f:1", ratio), ((ratio - 1f) / 19f).coerceIn(0f, 1f), 0.2f) { onRatio((1f + it * 19f).coerceIn(1f, 20f)) }
    val makeSpec = VintageKnobSpec("MAKEUP", String.format("%+.1f dB", makeupDb), ((makeupDb + 6f) / 24f).coerceIn(0f, 1f), 0.42f) { onMakeup((it * 24f - 6f).coerceIn(-6f, 18f)) }
    val mixSpec = VintageKnobSpec("MIX", "${(mix * 100).roundToInt()}%", mix.coerceIn(0f, 1f), 1f) { onMix(it) }

    Column(Modifier.fillMaxSize()) {
        VintageTopHeaderBar(
            title = title,
            trackName = trackName,
            accentColor = accent,
            enabled = enabled,
            presets = listOf(
                PedalPresetEntry("Vocal Glue") { onThreshold(-19f); onRatio(4f); onAttack(10f); onRelease(120f); onMakeup(4f); onMix(1f) },
                PedalPresetEntry("Hard Rap") { onThreshold(-24f); onRatio(8f); onAttack(3f); onRelease(75f); onMakeup(6f); onMix(1f) },
                PedalPresetEntry("Smooth Pop") { onThreshold(-16f); onRatio(3f); onAttack(18f); onRelease(160f); onMakeup(3f); onMix(0.85f) },
                PedalPresetEntry("Parallel Punch") { onThreshold(-28f); onRatio(10f); onAttack(5f); onRelease(90f); onMakeup(7f); onMix(0.5f) }
            ),
            onToggleEnabled = onToggleEnabled
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            BrushedMetalBackground(topColor = Color(0xFFB31D1D), midColor = Color(0xFF8C1414), bottomColor = Color(0xFF470808))
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Left Fluted Silver/Red EQ-style Cluster
                VintageFlutedKnob(atkSpec, 58.dp, Color(0xFFA81515), Color(0xFFFFD0D0)) { zoomSpec = atkSpec }
                VintageFlutedKnob(relSpec, 70.dp, Color(0xFFC21818), Color(0xFFFFD0D0)) { zoomSpec = relSpec }
                VintageRedRockerSwitch("RESET", enabled, "comp_reset_switch") {
                    onThreshold(-19f); onRatio(4.5f); onAttack(8f); onRelease(120f); onMakeup(4f); onMix(1f)
                }
                // Center Iconic Black Chicken-Head Cluster
                VintageBlackDial(thrSpec, 68.dp) { zoomSpec = thrSpec }
                VintageBlackDial(ratioSpec, 92.dp, ridgeBar = true) { zoomSpec = ratioSpec }
                VintageBlackDial(makeSpec, 68.dp) { zoomSpec = makeSpec }
                VintageRedRockerSwitch("BYPASS", !enabled, "comp_bypass_switch", onToggleEnabled)
                // Right Fluted Silver/Red Cluster + GR indicator
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    VintageFlutedKnob(mixSpec, 66.dp, Color(0xFFC21818), Color(0xFFFFD0D0)) { zoomSpec = mixSpec }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .border(0.8.dp, Color(0xFF7D2A2A), RoundedCornerShape(3.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = String.format("GR %.1f dB", abs(grDb)),
                            fontFamily = JetBrainsMonoFont,
                            fontSize = 6.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (abs(grDb) > 3f) Color(0xFFFFB240) else Color(0xFFF3F4F6)
                        )
                    }
                }
            }
        }
        VintageBottomBar(enabled, accent, peakLevel, mix, true, onMix, onToggleEnabled)
    }

    zoomSpec?.let { spec ->
        PedalZoomKnobDialog(
            label = spec.label,
            valueText = spec.valueText,
            norm = spec.norm,
            defaultNorm = spec.defaultNorm,
            accentColor = accent,
            onNormChange = { n ->
                spec.onNormChange(n)
                zoomSpec = spec.copy(norm = n)
            },
            onDismiss = { zoomSpec = null }
        )
    }
}

@Composable
fun VintageCrimsonSaturatorRack(
    params: GrandSaturatorParams,
    trackName: String,
    peakLevel: Float,
    onUpdate: (GrandSaturatorParams) -> Unit
) {
    var zoomSpec by remember { mutableStateOf<VintageKnobSpec?>(null) }
    val accent = Color(0xFFFF5E3A)

    val biasSpec = VintageKnobSpec("BIAS", "${(params.bias * 100).roundToInt()}%", params.bias.coerceIn(0f, 1f), 0.1f) { onUpdate(params.copy(bias = it)) }
    val glueSpec = VintageKnobSpec("TAPE", "${(params.tapeGlue * 100).roundToInt()}%", params.tapeGlue.coerceIn(0f, 1f), 0.45f) { onUpdate(params.copy(tapeGlue = it)) }
    val driveSpec = VintageKnobSpec("DRIVE", "${(params.drive * 100).roundToInt()}%", params.drive.coerceIn(0f, 1f), 0.42f) { onUpdate(params.copy(drive = it)) }
    val toneSpec = VintageKnobSpec("TONE", "${(params.tone * 100).roundToInt()}%", params.tone.coerceIn(0f, 1f), 0.65f) { onUpdate(params.copy(tone = it)) }
    val mixSpec = VintageKnobSpec("MIX", "${(params.mix * 100).roundToInt()}%", params.mix.coerceIn(0f, 1f), 0.75f) { onUpdate(params.copy(mix = it)) }

    Column(Modifier.fillMaxSize()) {
        VintageTopHeaderBar(
            title = "Grand Saturator",
            trackName = trackName,
            accentColor = accent,
            enabled = params.enabled,
            presets = listOf(
                PedalPresetEntry("Warm Tape") { onUpdate(params.copy(drive = 0.35f, bias = 0.15f, tapeGlue = 0.55f, tone = 0.6f, mix = 0.75f)) },
                PedalPresetEntry("Vocal Grit") { onUpdate(params.copy(drive = 0.62f, bias = 0.35f, tapeGlue = 0.45f, tone = 0.78f, mix = 0.8f)) },
                PedalPresetEntry("Soft Analog") { onUpdate(params.copy(drive = 0.22f, bias = 0.08f, tapeGlue = 0.35f, tone = 0.72f, mix = 0.6f)) }
            ),
            onToggleEnabled = { onUpdate(params.copy(enabled = !params.enabled)) }
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            BrushedMetalBackground(topColor = Color(0xFFB31D1D), midColor = Color(0xFF8C1414), bottomColor = Color(0xFF470808))
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                VintageFlutedKnob(biasSpec, 66.dp, Color(0xFFA81515), Color(0xFFFFD8C8)) { zoomSpec = biasSpec }
                VintageRedRockerSwitch("RESET", params.enabled, "sat_reset_switch") {
                    onUpdate(GrandSaturatorParams(enabled = params.enabled))
                }
                VintageBlackDial(glueSpec, 68.dp) { zoomSpec = glueSpec }
                VintageBlackDial(driveSpec, 94.dp, ridgeBar = true) { zoomSpec = driveSpec }
                VintageBlackDial(toneSpec, 68.dp) { zoomSpec = toneSpec }
                VintageRedRockerSwitch("BYPASS", !params.enabled, "sat_bypass_switch") {
                    onUpdate(params.copy(enabled = !params.enabled))
                }
                VintageFlutedKnob(mixSpec, 68.dp, Color(0xFFC21818), Color(0xFFFFD8C8)) { zoomSpec = mixSpec }
            }
        }
        VintageBottomBar(params.enabled, accent, peakLevel, params.mix, true, { onUpdate(params.copy(mix = it)) }) {
            onUpdate(params.copy(enabled = !params.enabled))
        }
    }

    zoomSpec?.let { spec ->
        PedalZoomKnobDialog(
            label = spec.label,
            valueText = spec.valueText,
            norm = spec.norm,
            defaultNorm = spec.defaultNorm,
            accentColor = accent,
            onNormChange = { n ->
                spec.onNormChange(n)
                zoomSpec = spec.copy(norm = n)
            },
            onDismiss = { zoomSpec = null }
        )
    }
}

// ============================================================================
// 2. OLIVE GREEN BRUSHED STEEL EQ RACK (PEQ 2 & Grand EQ)
// ============================================================================

@Composable
fun VintageOlivePeq2Rack(
    params: Peq2Params,
    trackName: String,
    peakLevel: Float,
    onUpdate: (Peq2Params) -> Unit
) {
    val bandMap = remember { listOf(1, 2, 4, 6) }
    val bandLabels = remember { listOf("LOW", "L-M", "H-M", "HI") }
    val ranges = remember { listOf(20f to 350f, 120f to 1400f, 700f to 7000f, 3000f to 20000f) }
    var activeSlot by remember { mutableIntStateOf(0) }
    var zoomKnob by remember { mutableStateOf<VintageKnobSpec?>(null) }

    val realIdx = bandMap[activeSlot]
    val band = params.bands.getOrNull(realIdx) ?: EqBand(100f, 0f, 1.0f, FilterType.PEAK)
    val (fMin, fMax) = ranges[activeSlot]
    val accent = Color(0xFFE6BE5C)

    fun patchBand(idx: Int, transform: (EqBand) -> EqBand) {
        val list = params.bands.toMutableList()
        if (idx in list.indices) list[idx] = transform(list[idx])
        onUpdate(params.copy(bands = list))
    }

    val freqSpec = VintageKnobSpec("FREQ", if (band.freqHz >= 1000f) String.format("%.1fk", band.freqHz / 1000f) else "${band.freqHz.roundToInt()}Hz", (log10((band.freqHz.coerceIn(fMin, fMax)) / fMin) / log10(fMax / fMin)).coerceIn(0f, 1f), 0.5f) { n ->
        val hz = (fMin * Math.pow((fMax / fMin).toDouble(), n.toDouble())).toFloat()
        patchBand(realIdx) { it.copy(freqHz = hz) }
    }
    val qSpec = VintageKnobSpec("Q WIDTH", String.format("%.2f", band.q), ((band.q - 0.3f) / 5.7f).coerceIn(0f, 1f), 0.14f) { n ->
        patchBand(realIdx) { it.copy(q = (0.3f + n * 5.7f).coerceIn(0.3f, 6f)) }
    }

    Column(Modifier.fillMaxSize()) {
        VintageTopHeaderBar(
            title = "Grand EQ",
            trackName = trackName,
            accentColor = accent,
            enabled = params.enabled,
            presets = listOf(
                PedalPresetEntry("Vocal Clear") {
                    val l = params.bands.toMutableList()
                    if (l.size > 6) {
                        l[1] = l[1].copy(freqHz = 110f, gainDb = -1.5f)
                        l[2] = l[2].copy(freqHz = 360f, gainDb = -2.5f)
                        l[4] = l[4].copy(freqHz = 2800f, gainDb = 2.5f)
                        l[6] = l[6].copy(freqHz = 11000f, gainDb = 3.0f)
                    }
                    onUpdate(params.copy(bands = l))
                },
                PedalPresetEntry("Warm Body") {
                    val l = params.bands.toMutableList()
                    if (l.size > 6) {
                        l[1] = l[1].copy(freqHz = 120f, gainDb = 3.0f)
                        l[2] = l[2].copy(freqHz = 420f, gainDb = 1.2f)
                        l[4] = l[4].copy(freqHz = 2500f, gainDb = -0.8f)
                        l[6] = l[6].copy(freqHz = 10000f, gainDb = 0.5f)
                    }
                    onUpdate(params.copy(bands = l))
                },
                PedalPresetEntry("Flat Reset") { onUpdate(params.copy(bands = params.bands.map { it.copy(gainDb = 0f) })) }
            ),
            onToggleEnabled = { onUpdate(params.copy(enabled = !params.enabled)) }
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            BrushedMetalBackground(topColor = Color(0xFF5A7157), midColor = Color(0xFF3E523D), bottomColor = Color(0xFF233023))
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Left Power Rocker + Backlit Amber Rectangular VU Meter
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.width(86.dp)
                ) {
                    VintageRedRockerSwitch("POWER", params.enabled, "eq_power_switch") {
                        onUpdate(params.copy(enabled = !params.enabled))
                    }
                    VintageAnalogVuMeter(
                        level = peakLevel,
                        round = false,
                        modifier = Modifier.width(82.dp).height(52.dp)
                    )
                }

                // Center Louvered Vent + Iconic Gold/Cream Push Buttons
                Column(
                    modifier = Modifier.width(168.dp).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    VintageLouverVent(modifier = Modifier.fillMaxWidth().height(46.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        bandLabels.forEachIndexed { idx, lbl ->
                            VintageGoldPushButton(
                                number = "${idx + 1}",
                                label = lbl,
                                active = activeSlot == idx,
                                wide = idx == 3,
                                onClick = { activeSlot = idx }
                            )
                        }
                    }
                }

                // Right Tall Graphic EQ Faders + FREQ/Q black dials underneath
                Row(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        bandMap.forEachIndexed { slot, bIdx ->
                            val b = params.bands.getOrNull(bIdx) ?: EqBand(100f, 0f, 1f, FilterType.PEAK)
                            val fSpec = VintageFaderSpec(
                                label = bandLabels[slot],
                                valueText = String.format("%+.1f", b.gainDb),
                                norm = ((b.gainDb + 15f) / 30f).coerceIn(0f, 1f),
                                defaultNorm = 0.5f,
                                onNormChange = { n -> patchBand(bIdx) { it.copy(gainDb = (n * 30f - 15f).coerceIn(-15f, 15f)) } }
                            )
                            VintageTallFader(fSpec, if (slot == activeSlot) accent else Color(0xFFB3C4B0)) {
                                activeSlot = slot
                                zoomKnob = VintageKnobSpec(fSpec.label, String.format("%+.1f dB", b.gainDb), fSpec.norm, 0.5f) { n ->
                                    patchBand(bIdx) { it.copy(gainDb = (n * 30f - 15f).coerceIn(-15f, 15f)) }
                                }
                            }
                        }
                    }
                    Column(
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        VintageBlackDial(freqSpec, 48.dp) { zoomKnob = freqSpec }
                        VintageBlackDial(qSpec, 48.dp) { zoomKnob = qSpec }
                    }
                }
            }
        }
        VintageBottomBar(params.enabled, accent, peakLevel, 1f, false, {}) {
            onUpdate(params.copy(enabled = !params.enabled))
        }
    }

    zoomKnob?.let { spec ->
        PedalZoomKnobDialog(
            label = spec.label,
            valueText = spec.valueText,
            norm = spec.norm,
            defaultNorm = spec.defaultNorm,
            accentColor = accent,
            onNormChange = { n ->
                spec.onNormChange(n)
                zoomKnob = spec.copy(norm = n)
            },
            onDismiss = { zoomKnob = null }
        )
    }
}

@Composable
fun VintageOliveGrandEqRack(
    params: GrandEqParams,
    trackName: String,
    peakLevel: Float,
    onUpdate: (GrandEqParams) -> Unit
) {
    var activeSlot by remember { mutableIntStateOf(0) }
    var zoomKnob by remember { mutableStateOf<VintageKnobSpec?>(null) }
    val accent = Color(0xFFE6BE5C)

    val warmthSpec = VintageKnobSpec("WARM", "${(params.warmth * 100).roundToInt()}%", params.warmth.coerceIn(0f, 1f), 0.25f) { onUpdate(params.copy(warmth = it)) }
    val tiltSpec = VintageKnobSpec("TILT", String.format("%+.1f", params.tiltDb), ((params.tiltDb + 6f) / 12f).coerceIn(0f, 1f), 0.5f) { onUpdate(params.copy(tiltDb = it * 12f - 6f)) }
    val widthSpec = VintageKnobSpec("SIDE", "${(params.sideWidth * 100).roundToInt()}%", params.sideWidth.coerceIn(0f, 1f), 0.2f) { onUpdate(params.copy(sideWidth = it)) }

    val faders = listOf(
        Triple("LOW", params.lowDb) { v: Float -> onUpdate(params.copy(lowDb = v)) },
        Triple("L-M", params.lowMidDb) { v: Float -> onUpdate(params.copy(lowMidDb = v)) },
        Triple("MID", params.midDb) { v: Float -> onUpdate(params.copy(midDb = v)) },
        Triple("H-M", params.highMidDb) { v: Float -> onUpdate(params.copy(highMidDb = v)) },
        Triple("AIR", params.airDb) { v: Float -> onUpdate(params.copy(airDb = v)) }
    )

    Column(Modifier.fillMaxSize()) {
        VintageTopHeaderBar(
            title = "Grand EQ",
            trackName = trackName,
            accentColor = accent,
            enabled = params.enabled,
            presets = listOf(
                PedalPresetEntry("Vocal Shine") { onUpdate(params.copy(lowDb = -1f, lowMidDb = -1.5f, midDb = 0f, highMidDb = 2f, airDb = 3.5f, warmth = 0.28f)) },
                PedalPresetEntry("Warm Console") { onUpdate(params.copy(lowDb = 2f, lowMidDb = 0.8f, midDb = -0.5f, highMidDb = 0.8f, airDb = 1.8f, warmth = 0.55f)) },
                PedalPresetEntry("Flat Reset") { onUpdate(params.copy(lowDb = 0f, lowMidDb = 0f, midDb = 0f, highMidDb = 0f, airDb = 0f, tiltDb = 0f)) }
            ),
            onToggleEnabled = { onUpdate(params.copy(enabled = !params.enabled)) }
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            BrushedMetalBackground(topColor = Color(0xFF5A7157), midColor = Color(0xFF3E523D), bottomColor = Color(0xFF233023))
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Left Power Rocker + Backlit Amber Rectangular VU Meter
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.width(84.dp)
                ) {
                    VintageRedRockerSwitch("POWER", params.enabled, "geq_power_switch") {
                        onUpdate(params.copy(enabled = !params.enabled))
                    }
                    VintageAnalogVuMeter(level = peakLevel, round = false, modifier = Modifier.width(80.dp).height(52.dp))
                }

                // Louvered vent + cream/gold tactile push buttons
                Column(
                    modifier = Modifier.width(172.dp).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    VintageLouverVent(modifier = Modifier.fillMaxWidth().height(46.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        faders.forEachIndexed { idx, (lbl, _, _) ->
                            VintageGoldPushButton(
                                number = "${idx + 1}",
                                label = lbl,
                                active = activeSlot == idx,
                                wide = false,
                                onClick = { activeSlot = idx }
                            )
                        }
                    }
                }

                // Tall EQ faders
                Row(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    faders.forEachIndexed { idx, (lbl, db, setter) ->
                        val fSpec = VintageFaderSpec(
                            label = lbl,
                            valueText = String.format("%+.1f", db),
                            norm = ((db + 12f) / 24f).coerceIn(0f, 1f),
                            defaultNorm = 0.5f,
                            onNormChange = { n -> setter((n * 24f - 12f).coerceIn(-12f, 12f)) }
                        )
                        VintageTallFader(fSpec, if (idx == activeSlot) accent else Color(0xFFB3C4B0)) {
                            activeSlot = idx
                            zoomKnob = VintageKnobSpec(lbl, String.format("%+.1f dB", db), fSpec.norm, 0.5f) { n ->
                                setter((n * 24f - 12f).coerceIn(-12f, 12f))
                            }
                        }
                    }
                }

                // Right analog tone trim knobs
                Column(
                    modifier = Modifier.fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    VintageBlackDial(warmthSpec, 42.dp) { zoomKnob = warmthSpec }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VintageBlackDial(tiltSpec, 42.dp) { zoomKnob = tiltSpec }
                        VintageBlackDial(widthSpec, 42.dp) { zoomKnob = widthSpec }
                    }
                }
            }
        }
        VintageBottomBar(params.enabled, accent, peakLevel, 1f, false, {}) {
            onUpdate(params.copy(enabled = !params.enabled))
        }
    }

    zoomKnob?.let { spec ->
        PedalZoomKnobDialog(
            label = spec.label,
            valueText = spec.valueText,
            norm = spec.norm,
            defaultNorm = spec.defaultNorm,
            accentColor = accent,
            onNormChange = { n ->
                spec.onNormChange(n)
                zoomKnob = spec.copy(norm = n)
            },
            onDismiss = { zoomKnob = null }
        )
    }
}

// ============================================================================
// 3. GUNMETAL BRUSHED STEEL LIMITER RACK (Central Round Backlit VU + Mesh Grille)
// ============================================================================

@Composable
fun VintageGunmetalLimiterRack(
    title: String,
    enabled: Boolean,
    trackName: String,
    thresholdDb: Float,
    ceilingDb: Float,
    releaseMs: Float,
    punch: Float? = null,
    grDb: Float,
    peakLevel: Float,
    onToggleEnabled: () -> Unit,
    onThreshold: (Float) -> Unit,
    onCeiling: (Float) -> Unit,
    onRelease: (Float) -> Unit,
    onPunch: ((Float) -> Unit)? = null
) {
    var zoomSpec by remember { mutableStateOf<VintageKnobSpec?>(null) }
    val accent = Color(0xFFFFB240)

    val thrSpec = VintageKnobSpec("THRESH", String.format("%.1f dB", thresholdDb), ((thresholdDb + 18f) / 18f).coerceIn(0f, 1f), 0.75f) { onThreshold((it * 18f - 18f).coerceIn(-18f, 0f)) }
    val ceilSpec = VintageKnobSpec("CEILING", String.format("%.1f dB", ceilingDb), ((ceilingDb + 6f) / 6f).coerceIn(0f, 1f), 0.96f) { onCeiling((it * 6f - 6f).coerceIn(-6f, 0f)) }
    val relSpec = VintageKnobSpec("RELEASE", "${releaseMs.roundToInt()} ms", ((releaseMs - 15f) / 385f).coerceIn(0f, 1f), 0.14f) { onRelease((15f + it * 385f).coerceIn(15f, 400f)) }
    val punchSpec = if (punch != null && onPunch != null) {
        VintageKnobSpec("PUNCH", "${(punch * 100).roundToInt()}%", punch.coerceIn(0f, 1f), 0.35f) { onPunch(it) }
    } else null

    val vuValue = (peakLevel * 0.7f + (abs(grDb) / 18f).coerceIn(0f, 1f) * 0.6f).coerceIn(0f, 1f)

    Column(Modifier.fillMaxSize()) {
        VintageTopHeaderBar(
            title = title,
            trackName = trackName,
            accentColor = accent,
            enabled = enabled,
            presets = listOf(
                PedalPresetEntry("True Peak -0.3") { onThreshold(-4.5f); onCeiling(-0.3f); onRelease(70f); onPunch?.invoke(0.35f) },
                PedalPresetEntry("Loud Master") { onThreshold(-8.0f); onCeiling(-0.1f); onRelease(45f); onPunch?.invoke(0.6f) },
                PedalPresetEntry("Transparent") { onThreshold(-2.5f); onCeiling(-1.0f); onRelease(120f); onPunch?.invoke(0.2f) }
            ),
            onToggleEnabled = onToggleEnabled
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            BrushedMetalBackground(topColor = Color(0xFF70757C), midColor = Color(0xFF4F545A), bottomColor = Color(0xFF282B30), grainAlpha = 0.09f)
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Left Symmetrical Twin Ridged Dials
                Column(
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    VintageBlackDial(thrSpec, 64.dp) { zoomSpec = thrSpec }
                    VintageBlackDial(ceilSpec, 64.dp) { zoomSpec = ceilSpec }
                }

                // Iconic HUGE Central Round Backlit Amber VU Meter
                Box(contentAlignment = Alignment.Center) {
                    VintageAnalogVuMeter(
                        level = vuValue,
                        round = true,
                        clipOn = abs(grDb) > 6f,
                        modifier = Modifier.size(166.dp)
                    )
                    Text(
                        text = String.format("GR %.1f dB", abs(grDb)),
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 7.2.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE7D394),
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp)
                    )
                }

                // Right Controls + Iconic Diamond Perforated Steel Mesh Grille
                Column(
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(196.dp).fillMaxHeight()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VintageBlackDial(relSpec, 60.dp) { zoomSpec = relSpec }
                        if (punchSpec != null) {
                            VintageBlackDial(punchSpec, 60.dp) { zoomSpec = punchSpec }
                        }
                    }
                    VintageDiamondMeshGrille(
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    )
                }
            }
        }
        VintageBottomBar(enabled, accent, peakLevel, 1f, false, {}, onToggleEnabled)
    }

    zoomSpec?.let { spec ->
        PedalZoomKnobDialog(
            label = spec.label,
            valueText = spec.valueText,
            norm = spec.norm,
            defaultNorm = spec.defaultNorm,
            accentColor = accent,
            onNormChange = { n ->
                spec.onNormChange(n)
                zoomSpec = spec.copy(norm = n)
            },
            onDismiss = { zoomSpec = null }
        )
    }
}
