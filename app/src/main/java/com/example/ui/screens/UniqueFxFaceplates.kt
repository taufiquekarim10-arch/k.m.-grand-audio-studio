package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.*
import kotlin.math.*

// ---------------------------------------------------------------------------
// 1. DEnoiser (Screenshot 1): Dark slate dual-panel with interactive green
//    curve + blue FFT spectrum on left, circular Auto/Learn/Reduction dials,
//    compact Volume/Shape/Monitor controls & vertical dB meter on right.
// ---------------------------------------------------------------------------
@Composable
internal fun DenoiserHardwarePanel(
    title: String = "DEnoiser",
    thresholdDb: Float,
    reduction: Float,
    smooth: Float,
    onThresholdChange: (Float) -> Unit,
    onReductionChange: (Float) -> Unit,
    onSmoothChange: (Float) -> Unit,
    livePeak: Float = 0.22f,
    extraLabel: String? = null,
    extraValue: Float? = null,
    onExtraChange: ((Float) -> Unit)? = null
) {
    var autoEnabled by remember { mutableStateOf(true) }
    var learning by remember { mutableStateOf(false) }
    var monitorOn by remember { mutableStateOf(false) }

    // Interactive 5-node curve shape seeded smoothly from threshold/reduction/smooth
    val nodeFracs = remember { mutableStateListOf(0.72f, 0.28f, 0.42f, 0.78f, 0.30f) }
    val anim = rememberInfiniteTransition(label = "denoiser_fft")
    val phase by anim.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "fft_phase"
    )

    val greenNeon = Color(0xFF8BE276)
    val fftBlue = Color(0xFF2896D8)
    val panelSlate = Color(0xFF23262C)

    HardwareFaceplate(
        brandName = "BEST CLASSIC",
        modelName = title.lowercase(),
        bgColors = listOf(Color(0xFF25282F), Color(0xFF1E2127)),
        borderColor = Color(0xFF3E4450),
        showScrews = false,
        accentText = greenNeon
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Left: Green curve + blue FFT spectrum analyzer
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1.38f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF181A1F))
                    .border(1.dp, Color(0xFF30353F), RoundedCornerShape(4.dp))
            ) {
                val activeNode = remember { mutableIntStateOf(-1) }
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { pos ->
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val xs = listOf(0.03f, 0.19f, 0.36f, 0.58f, 0.80f)
                                    val best = xs.indices.minByOrNull { abs(xs[it] * w - pos.x) } ?: 2
                                    activeNode.intValue = best
                                },
                                onDragEnd = { activeNode.intValue = -1 },
                                onDragCancel = { activeNode.intValue = -1 }
                            ) { change, _ ->
                                change.consume()
                                val idx = activeNode.intValue
                                if (idx in nodeFracs.indices) {
                                    val fy = (1f - change.position.y / size.height.coerceAtLeast(1)).coerceIn(0.08f, 0.92f)
                                    nodeFracs[idx] = fy
                                    val thr = (-70f + (1f - fy) * 52f).coerceIn(-70f, -15f)
                                    onThresholdChange(thr)
                                }
                            }
                        }
                ) {
                    val w = size.width
                    val h = size.height
                    // Grid
                    for (i in 1..4) {
                        val gx = w * (i / 5f)
                        drawLine(Color.White.copy(alpha = 0.055f), Offset(gx, 0f), Offset(gx, h), 1f)
                    }
                    for (i in 1..3) {
                        val gy = h * (i / 4f)
                        drawLine(Color.White.copy(alpha = 0.055f), Offset(0f, gy), Offset(w, gy), 1f)
                    }
                    // Blue FFT live spectrum fill
                    val specPath = Path()
                    val energy = (0.32f + livePeak * 0.65f).coerceIn(0.2f, 0.92f)
                    specPath.moveTo(0f, h)
                    val cols = 56
                    for (i in 0..cols) {
                        val fx = i / cols.toFloat()
                        val wave = sin(fx * 22f + phase) * 0.08f + cos(fx * 41f - phase * 1.3f) * 0.05f
                        val rolloff = (1f - (fx - 0.85f).coerceAtLeast(0f) * 5.8f).coerceIn(0.05f, 1f)
                        val peakBoost = exp(-((fx - 0.33f) * 14f).pow(2)) * 0.22f
                        val mag = ((0.30f + peakBoost + wave) * energy * rolloff).coerceIn(0.04f, 0.85f)
                        specPath.lineTo(fx * w, h * (1f - mag * 0.72f))
                    }
                    specPath.lineTo(w, h)
                    specPath.close()
                    drawPath(
                        specPath,
                        brush = Brush.verticalGradient(
                            listOf(fftBlue.copy(alpha = 0.38f), fftBlue.copy(alpha = 0.04f))
                        )
                    )
                    // Blue FFT outline
                    val linePath = Path()
                    for (i in 0..cols) {
                        val fx = i / cols.toFloat()
                        val wave = sin(fx * 22f + phase) * 0.08f + cos(fx * 41f - phase * 1.3f) * 0.05f
                        val rolloff = (1f - (fx - 0.85f).coerceAtLeast(0f) * 5.8f).coerceIn(0.05f, 1f)
                        val peakBoost = exp(-((fx - 0.33f) * 14f).pow(2)) * 0.22f
                        val mag = ((0.30f + peakBoost + wave) * energy * rolloff).coerceIn(0.04f, 0.85f)
                        val py = h * (1f - mag * 0.72f)
                        if (i == 0) linePath.moveTo(0f, py) else linePath.lineTo(fx * w, py)
                    }
                    drawPath(linePath, fftBlue, style = Stroke(width = 1.6.dp.toPx()))

                    // Green threshold/reduction curve with circular nodes
                    val xs = listOf(0.04f, 0.20f, 0.38f, 0.60f, 0.82f)
                    val redShift = (reduction - 0.45f) * 0.16f
                    val pts = xs.mapIndexed { i, fx ->
                        val fy = (1f - (nodeFracs[i] + redShift).coerceIn(0.10f, 0.90f))
                        Offset(fx * w, fy * h)
                    }
                    val curve = Path().apply {
                        moveTo(0f, pts.first().y)
                        lineTo(pts.first().x, pts.first().y)
                        for (i in 0 until pts.size - 1) {
                            val midX = (pts[i].x + pts[i + 1].x) / 2f
                            cubicTo(midX, pts[i].y, midX, pts[i + 1].y, pts[i + 1].x, pts[i + 1].y)
                        }
                        lineTo(w, pts.last().y)
                    }
                    drawPath(curve, greenNeon, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
                    pts.forEach { pt ->
                        drawCircle(greenNeon.copy(alpha = 0.20f), radius = 14.dp.toPx(), center = pt)
                        drawCircle(greenNeon, radius = 14.dp.toPx(), center = pt, style = Stroke(width = 1.2.dp.toPx()))
                        drawCircle(greenNeon, radius = 3.2.dp.toPx(), center = pt)
                    }
                }
                Text("+45 dB", fontSize = 8.sp, color = Color(0xFF9CA3AF), modifier = Modifier.align(Alignment.TopStart).padding(4.dp))
                Text("0 dB", fontSize = 8.sp, color = Color(0xFF9CA3AF), modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp))
                Text("-45 dB", fontSize = 8.sp, color = Color(0xFF9CA3AF), modifier = Modifier.align(Alignment.BottomStart).padding(4.dp))
                Row(
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 36.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("100", fontSize = 7.5.sp, color = Color(0xFF8B93A1))
                    Text("1k", fontSize = 7.5.sp, color = Color(0xFF8B93A1))
                    Text("10k", fontSize = 7.5.sp, color = Color(0xFF8B93A1))
                    Text("20k", fontSize = 7.5.sp, color = Color(0xFF8B93A1))
                }
                Text(
                    "LOG",
                    fontSize = 8.sp,
                    color = fftBlue,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(3.dp)
                        .border(0.75.dp, fftBlue.copy(alpha = 0.6f), RoundedCornerShape(2.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }

            // Right: Dotted icon + title, Auto / Learn / Reduction circular dials, bottom compact dials
            Column(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight()
                    .background(panelSlate, RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Dotted noise icon
                    Canvas(modifier = Modifier.size(18.dp)) {
                        val cols = 4
                        val rows = 4
                        for (r in 0 until rows) {
                            for (c in 0 until cols) {
                                val alpha = if ((r + c) % 2 == 0) 0.7f else 0.3f
                                drawCircle(
                                    Color(0xFFD1D5DB).copy(alpha = alpha),
                                    radius = 1.4.dp.toPx(),
                                    center = Offset((c + 0.5f) * size.width / cols, (r + 0.5f) * size.height / rows)
                                )
                            }
                        }
                    }
                    Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFFB5BBC6))
                    Spacer(Modifier.weight(1f))
                    Text("${thresholdDb.toInt()} dB", fontSize = 9.5.sp, fontFamily = FontFamily.Monospace, color = greenNeon)
                }

                // Top 3 big circular controls: Auto / Learn / Reduction
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Auto ring button
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF3E424A))
                            .border(2.5.dp, if (autoEnabled) greenNeon else Color(0xFF565C68), CircleShape)
                            .clickable { autoEnabled = !autoEnabled },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Auto", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFE5E7EB))
                    }
                    // Learn ring button
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF3E424A))
                            .border(2.5.dp, if (learning) Color(0xFFF59E0B) else Color(0xFF565C68), CircleShape)
                            .clickable {
                                learning = !learning
                                if (learning) onThresholdChange(-46f)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Learn", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFE5E7EB))
                    }
                    // Reduction blue-arc dial
                    DenoiserArcDial(
                        label = "Reduction",
                        value = reduction,
                        valueRange = 0f..1f,
                        valueText = String.format("%.2f", reduction * 12f),
                        ringColor = Color(0xFF7FA6F8),
                        dialSize = 62.dp,
                        onValueChange = onReductionChange
                    )
                }

                // Bottom row: Volume/Thresh, Shape/Smooth, Monitor dot
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DenoiserArcDial(
                        label = "Thresh",
                        value = thresholdDb,
                        valueRange = -70f..-15f,
                        valueText = "${thresholdDb.toInt()}dB",
                        ringColor = Color(0xFF8B93A1),
                        dialSize = 44.dp,
                        onValueChange = onThresholdChange
                    )
                    DenoiserArcDial(
                        label = extraLabel ?: "Shape",
                        value = extraValue ?: smooth,
                        valueRange = 0f..1f,
                        valueText = String.format("%.0f%%", (extraValue ?: smooth) * 100f),
                        ringColor = Color(0xFF8B93A1),
                        dialSize = 44.dp,
                        onValueChange = onExtraChange ?: onSmoothChange
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.clickable { monitorOn = !monitorOn }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (monitorOn) Color(0xFF22C55E).copy(alpha = 0.25f) else Color.Transparent)
                                .border(1.5.dp, if (monitorOn) greenNeon else Color(0xFF9CA3AF), CircleShape)
                        )
                        Text("Monitor", fontSize = 9.5.sp, color = Color(0xFFD1D5DB))
                    }
                }
            }

            // Right-edge vertical dB meter
            Column(
                modifier = Modifier
                    .width(26.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF191B20), RoundedCornerShape(3.dp))
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("0", "-12", "-24", "-36", "-54", "-80").forEach { lbl ->
                    Text(lbl, fontSize = 7.sp, color = Color(0xFF7D8592))
                }
            }
        }
    }
}

@Composable
private fun DenoiserArcDial(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueText: String,
    ringColor: Color,
    dialSize: Dp,
    onValueChange: (Float) -> Unit
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val frac = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val curVal by rememberUpdatedState(value)
    val curChange by rememberUpdatedState(onValueChange)

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Box(
            modifier = Modifier
                .size(dialSize)
                .pointerInput(valueRange) {
                    detectVerticalDragGestures { change, dy ->
                        change.consume()
                        curChange((curVal - (dy / 140f) * span).coerceIn(valueRange.start, valueRange.endInclusive))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension * 0.40f
                val cx = size.width / 2f
                val cy = size.height / 2f
                drawCircle(Color(0xFF3A3F48), radius = r, center = Offset(cx, cy))
                drawArc(
                    ringColor.copy(alpha = 0.25f), 135f, 270f, false,
                    Offset(cx - r * 1.15f, cy - r * 1.15f), Size(r * 2.3f, r * 2.3f),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    ringColor, 135f, 270f * frac, false,
                    Offset(cx - r * 1.15f, cy - r * 1.15f), Size(r * 2.3f, r * 2.3f),
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
                )
                val a = Math.toRadians(-225.0 + frac * 270.0)
                drawLine(
                    Color(0xFFF3F4F6),
                    Offset(cx + cos(a).toFloat() * r * 0.16f, cy + sin(a).toFloat() * r * 0.16f),
                    Offset(cx + cos(a).toFloat() * r * 0.80f, cy + sin(a).toFloat() * r * 0.80f),
                    strokeWidth = 2.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        Text(label, fontSize = 9.sp, color = Color(0xFFD1D5DB), maxLines = 1)
        Text(valueText, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFE5E7EB), maxLines = 1)
    }
}

// ---------------------------------------------------------------------------
// 2. Chorus (Screenshot 2): Dark carbon chassis, vertical brushed-aluminum
//    Depth fader left, live sine LFO display + horizontal Rate slider center,
//    vertical brushed-aluminum Mix fader right.
// ---------------------------------------------------------------------------
@Composable
internal fun ChorusHardwarePanel(
    modelName: String = "chorus",
    rateHz: Float,
    depth: Float,
    mix: Float,
    onRateChange: (Float) -> Unit,
    onDepthChange: (Float) -> Unit,
    onMixChange: (Float) -> Unit,
    extras: (@Composable RowScope.() -> Unit)? = null
) {
    val anim = rememberInfiniteTransition(label = "chorus_lfo")
    val phase by anim.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
        label = "lfo_phase"
    )
    HardwareFaceplate(
        brandName = "BEST CLASSIC",
        modelName = modelName,
        bgColors = listOf(Color(0xFF1F2124), Color(0xFF181A1D)),
        borderColor = Color(0xFF474C56),
        showScrews = false,
        accentText = Color(0xFFE5E7EB)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BrushedVerticalFader(
                label = "Depth",
                value = depth,
                valueText = "${(depth * 100).toInt()} %",
                onValueChange = onDepthChange,
                modifier = Modifier.width(56.dp)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF141619))
                    .border(1.dp, Color(0xFF2E323A), RoundedCornerShape(6.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Live sine LFO wave display
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF2F333B), Color(0xFF252830))))
                        .border(1.dp, Color(0xFF3E434D), RoundedCornerShape(6.dp))
                        .padding(6.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val midY = size.height / 2f
                        drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, midY), Offset(size.width, midY), 1f)
                        val path = Path()
                        val cycles = 1.0f + (rateHz / 5f).coerceIn(0f, 3.5f)
                        val amp = size.height * (0.14f + depth * 0.30f)
                        val steps = 80
                        for (i in 0..steps) {
                            val fx = i / steps.toFloat()
                            val y = midY - sin(fx * cycles * Math.PI * 2 + phase).toFloat() * amp
                            if (i == 0) path.moveTo(0f, y) else path.lineTo(fx * size.width, y)
                        }
                        drawPath(path, Color(0xFFD6DAE2), style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round))
                    }
                }
                Spacer(Modifier.height(10.dp))
                BrushedHorizontalSlider(
                    label = "Rate",
                    value = rateHz,
                    valueRange = 0.05f..5f,
                    valueText = String.format("%.2f Hz", rateHz),
                    onValueChange = onRateChange,
                    minTickLabel = "0.05",
                    maxTickLabel = "5.00 Hz"
                )
                if (extras != null) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        content = extras
                    )
                }
            }
            BrushedVerticalFader(
                label = "Mix",
                value = mix,
                valueText = "${(mix * 100).toInt()} %",
                onValueChange = onMixChange,
                modifier = Modifier.width(56.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 3. Pan & Tremolo (Screenshot 3): Olive-green vintage amp faceplate with
//    silver bezel, 4 black Bakelite chicken-head knobs & vacuum tube bank.
// ---------------------------------------------------------------------------
@Composable
internal fun PanTremoloHardwarePanel(
    rateHz: Float,
    depth: Float,
    stereoPhase: Float,
    onRateChange: (Float) -> Unit,
    onDepthChange: (Float) -> Unit,
    onPhaseChange: (Float) -> Unit
) {
    var mixState by remember { mutableFloatStateOf(1f) }
    HardwareFaceplate(
        brandName = "BEST CLASSIC",
        modelName = "pantremolo",
        bgColors = listOf(Color(0xFF4D6031), Color(0xFF3F5028), Color(0xFF344320)),
        borderColor = Color(0xFFD1D5DB),
        bezelColor = Color(0xFFC5C9D0),
        showScrews = true,
        accentText = Color(0xFFFEF9C3)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ChickenHeadKnob(
                label = "RATE",
                value = rateHz,
                valueRange = 0.2f..18f,
                valueText = String.format("%.2f Hz", rateHz),
                onValueChange = onRateChange,
                knobSize = 68.dp,
                labelColor = Color(0xFFE9F0DC)
            )
            ChickenHeadKnob(
                label = "PHASE",
                value = stereoPhase,
                valueRange = 0f..1f,
                valueText = "${(stereoPhase * 180).toInt()} °",
                onValueChange = onPhaseChange,
                knobSize = 68.dp,
                labelColor = Color(0xFFE9F0DC)
            )
            ChickenHeadKnob(
                label = "DEPTH",
                value = depth,
                valueRange = 0f..1f,
                valueText = "${(depth * 100).toInt()} %",
                onValueChange = onDepthChange,
                knobSize = 68.dp,
                labelColor = Color(0xFFE9F0DC)
            )
            ChickenHeadKnob(
                label = "MIX",
                value = mixState,
                valueRange = 0f..1f,
                valueText = "${(mixState * 100).toInt()} %",
                onValueChange = {
                    mixState = it
                    onDepthChange((depth * 0.6f + it * 0.4f).coerceIn(0f, 1f))
                },
                knobSize = 68.dp,
                labelColor = Color(0xFFE9F0DC)
            )
            VacuumTubeBank(modifier = Modifier.width(86.dp).fillMaxHeight(0.86f))
        }
    }
}

// ---------------------------------------------------------------------------
// 4. Non-Linear Reverb (Screenshot 4): Gunmetal brushed steel rack with
//    LOW EQ & HIGH EQ chicken-head knobs, center yellow-green LCD above
//    brushed metal knob, bottom slotted MIX slider flanked by grille vents.
// ---------------------------------------------------------------------------
@Composable
internal fun NonLinearReverbHardwarePanel(
    modelName: String = "non-linear-reverb",
    lowEq: Float,
    highEq: Float,
    timeMs: Float,
    timeLabel: String,
    mix: Float,
    onLowEqChange: (Float) -> Unit,
    onHighEqChange: (Float) -> Unit,
    onTimeChange: (Float) -> Unit,
    onMixChange: (Float) -> Unit,
    extraControls: (@Composable RowScope.() -> Unit)? = null
) {
    HardwareFaceplate(
        brandName = "BEST CLASSIC",
        modelName = modelName,
        bgColors = listOf(Color(0xFF666762), Color(0xFF535450), Color(0xFF474844)),
        borderColor = Color(0xFFCCCFD4),
        bezelColor = Color(0xFF9EA2A8),
        showScrews = true,
        accentText = Color(0xFFF3F4F6)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // LOW EQ box
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(4.dp))
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ChickenHeadKnob(
                        label = "LOW EQ",
                        value = lowEq,
                        valueRange = 0f..1f,
                        valueText = "${(lowEq * 100).toInt()} %",
                        onValueChange = onLowEqChange,
                        showArcRing = true,
                        knobSize = 62.dp
                    )
                }
                // Center TIME LCD + brushed aluminum knob
                Column(
                    modifier = Modifier
                        .weight(1.35f)
                        .fillMaxHeight()
                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Text("TIME", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, color = Color(0xFFE5E7EB))
                    LcdDisplayBox(
                        text = timeLabel,
                        bgColor = Color(0xFF282A25),
                        textColor = Color(0xFFDCD963),
                        modifier = Modifier.fillMaxWidth(0.88f)
                    )
                    BrushedRoundKnob(
                        value = timeMs,
                        valueRange = 0.1f..1f,
                        onValueChange = onTimeChange,
                        size = 54.dp
                    )
                    if (extraControls != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), content = extraControls)
                    }
                }
                // HIGH EQ box
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(4.dp))
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ChickenHeadKnob(
                        label = "HIGH EQ",
                        value = highEq,
                        valueRange = 0f..1f,
                        valueText = "${(highEq * 100).toInt()} %",
                        onValueChange = onHighEqChange,
                        showArcRing = true,
                        knobSize = 62.dp
                    )
                }
            }
            // Bottom slotted MIX bar flanked by dark grille vents
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(4.dp))
                    .background(Color(0xFF42433F))
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VentGrilleBlock(modifier = Modifier.width(68.dp).fillMaxHeight(0.75f))
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("MIX", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE5E7EB), letterSpacing = 1.sp)
                    BrushedHorizontalSlider(
                        label = "",
                        value = mix,
                        valueRange = 0f..1f,
                        valueText = "${(mix * 100).toInt()}%",
                        onValueChange = onMixChange
                    )
                }
                VentGrilleBlock(modifier = Modifier.width(68.dp).fillMaxHeight(0.75f))
            }
        }
    }
}

@Composable
private fun BrushedRoundKnob(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    size: Dp
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val frac = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val curVal by rememberUpdatedState(value)
    val curChange by rememberUpdatedState(onValueChange)
    Box(
        modifier = Modifier
            .size(size)
            .pointerInput(valueRange) {
                detectVerticalDragGestures { change, dy ->
                    change.consume()
                    curChange((curVal - (dy / 140f) * span).coerceIn(valueRange.start, valueRange.endInclusive))
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = this.size.minDimension * 0.44f
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            drawCircle(Color.Black.copy(alpha = 0.5f), radius = r * 1.05f, center = Offset(cx + 2f, cy + 3f))
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFFF3F4F6), Color(0xFF9CA3AF), Color(0xFF374151))),
                radius = r,
                center = Offset(cx, cy)
            )
            drawCircle(Color(0xFF1F2937), radius = r, center = Offset(cx, cy), style = Stroke(width = 1.5.dp.toPx()))
            drawCircle(
                brush = Brush.linearGradient(listOf(Color(0xFF6B7280), Color(0xFFE5E7EB), Color(0xFF6B7280))),
                radius = r * 0.72f,
                center = Offset(cx, cy)
            )
            val a = Math.toRadians(-225.0 + frac * 270.0)
            drawCircle(Color(0xFF1F2937), radius = 2.6.dp.toPx(), center = Offset(cx + cos(a).toFloat() * r * 0.52f, cy + sin(a).toFloat() * r * 0.52f))
        }
    }
}

@Composable
private fun VentGrilleBlock(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.clip(RoundedCornerShape(3.dp)).background(Color(0xFF282926))) {
        val rows = 4
        for (i in 0 until rows) {
            val y = size.height * ((i + 0.5f) / rows)
            drawLine(Color(0xFF111210), Offset(4f, y), Offset(size.width - 4f, y), strokeWidth = 2.4.dp.toPx())
            drawLine(Color.White.copy(alpha = 0.08f), Offset(4f, y + 2f), Offset(size.width - 4f, y + 2f), strokeWidth = 1f)
        }
    }
}

// ---------------------------------------------------------------------------
// 5. Enhancer (Screenshot 5): Crimson-red textured faceplate inside silver
//    aluminum bezel with 4 corner screws & 4 white dome knobs with dot rings.
// ---------------------------------------------------------------------------
@Composable
internal fun EnhancerHardwarePanel(
    lowDepth: Float,
    lowTune: Float,
    highDepth: Float,
    highTune: Float,
    lowTuneLabel: String,
    highTuneLabel: String,
    onLowDepthChange: (Float) -> Unit,
    onLowTuneChange: (Float) -> Unit,
    onHighDepthChange: (Float) -> Unit,
    onHighTuneChange: (Float) -> Unit
) {
    HardwareFaceplate(
        brandName = "BEST CLASSIC",
        modelName = "enhancer",
        bgColors = listOf(Color(0xFF9C2014), Color(0xFF81160D), Color(0xFF6B1009)),
        borderColor = Color(0xFFE5E7EB),
        bezelColor = Color(0xFFD1D5DB),
        showScrews = true,
        accentText = Color(0xFFFECACA)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("LOW", fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp, color = Color.White)
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    WhiteDomeKnob("DEPTH", lowDepth, 0f..1f, String.format("%.1f dB", lowDepth * 12f), onLowDepthChange, knobSize = 62.dp)
                    WhiteDomeKnob("TUNE", lowTune, 0f..1f, lowTuneLabel, onLowTuneChange, knobSize = 62.dp)
                }
            }
            Box(modifier = Modifier.width(1.dp).fillMaxHeight(0.68f).background(Color.White.copy(alpha = 0.22f)))
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("HIGH", fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp, color = Color.White)
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    WhiteDomeKnob("DEPTH", highDepth, 0f..1f, String.format("%.1f dB", highDepth * 12f), onHighDepthChange, knobSize = 62.dp)
                    WhiteDomeKnob("TUNE", highTune, 0f..1f, highTuneLabel, onHighTuneChange, knobSize = 62.dp)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 6. Early Reflections (Screenshot 6): Ocean-blue brushed steel rack with
//    side handles, olive-gold LCD display, matte dark-blue metal knobs.
// ---------------------------------------------------------------------------
@Composable
internal fun EarlyReflectionsHardwarePanel(
    modelName: String = "earlyreflections",
    lcdText: String,
    timeValue: Float,
    timeRange: ClosedFloatingPointRange<Float> = 0f..1f,
    mix: Float,
    eqLow: Float,
    eqHigh: Float,
    onTimeChange: (Float) -> Unit,
    onMixChange: (Float) -> Unit,
    onEqLowChange: (Float) -> Unit,
    onEqHighChange: (Float) -> Unit,
    presetStrip: (@Composable RowScope.() -> Unit)? = null
) {
    HardwareFaceplate(
        brandName = "BEST CLASSIC",
        modelName = modelName,
        bgColors = listOf(Color(0xFF28587B), Color(0xFF1E4461), Color(0xFF1A3A53)),
        borderColor = Color(0xFFBFDBFE),
        bezelColor = Color(0xFF9EA9B5),
        showScrews = true,
        showSideHandles = true,
        accentText = Color(0xFFBAE6FD)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DarkMetalKnob(
                    label = "TIME",
                    value = timeValue,
                    valueRange = timeRange,
                    valueText = lcdText,
                    onValueChange = onTimeChange,
                    bodyColor = Color(0xFF1B3A4B),
                    ringColor = Color(0xFF7DD3FC),
                    knobSize = 60.dp
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f).padding(horizontal = 16.dp)
                ) {
                    Text("TIME DISPLAY", fontSize = 9.sp, letterSpacing = 1.sp, color = Color(0xFFDCEEFB))
                    LcdDisplayBox(
                        text = lcdText,
                        bgColor = Color(0xFF8B8B48),
                        textColor = Color(0xFFF3F6E5),
                        modifier = Modifier.fillMaxWidth(0.86f).height(46.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                        DarkMetalKnob(
                            label = "EQ LOW",
                            value = eqLow,
                            valueRange = 0f..1f,
                            valueText = "${(eqLow * 100).toInt()} %",
                            onValueChange = onEqLowChange,
                            bodyColor = Color(0xFF1B3A4B),
                            ringColor = Color(0xFF93C5FD),
                            knobSize = 50.dp
                        )
                        DarkMetalKnob(
                            label = "EQ HIGH",
                            value = eqHigh,
                            valueRange = 0f..1f,
                            valueText = "${(eqHigh * 100).toInt()} %",
                            onValueChange = onEqHighChange,
                            bodyColor = Color(0xFF1B3A4B),
                            ringColor = Color(0xFF93C5FD),
                            knobSize = 50.dp
                        )
                    }
                }
                DarkMetalKnob(
                    label = "MIX",
                    value = mix,
                    valueRange = 0f..1f,
                    valueText = "${(mix * 100).toInt()} %",
                    onValueChange = onMixChange,
                    bodyColor = Color(0xFF1B3A4B),
                    ringColor = Color(0xFF7DD3FC),
                    knobSize = 60.dp
                )
            }
            if (presetStrip != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    content = presetStrip
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 7. Wah Pedal (Screenshot 7): Dark louvered grille top with 3 red LEDs +
//    AUTO WAH, brushed brass lower plate with SYNC toggle switch, fluted
//    black knobs, and center ridged rocker pedal with glowing amber LED.
// ---------------------------------------------------------------------------
@Composable
internal fun WahPedalHardwarePanel(
    modelName: String = "wahpedal",
    rateHz: Float,
    depth: Float,
    emph: Float,
    mix: Float,
    pedalPos: Float,
    onRateChange: (Float) -> Unit,
    onDepthChange: (Float) -> Unit,
    onEmphChange: (Float) -> Unit,
    onMixChange: (Float) -> Unit,
    onPedalChange: (Float) -> Unit
) {
    var syncOn by remember { mutableStateOf(false) }
    HardwareFaceplate(
        brandName = "BEST CLASSIC",
        modelName = modelName,
        bgColors = listOf(Color(0xFF1E1E1E), Color(0xFF111111)),
        borderColor = Color(0xFFD6D3D1),
        showScrews = true,
        accentText = Color(0xFFFDE68A)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Upper dark louvered grille with 3 red jewel LEDs + AUTO WAH
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.38f)
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFF282828), Color(0xFF151515), Color(0xFF0A0A0A)))
                        )
                        .padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        HardwareLed(lit = true, color = Color(0xFFEF4444), size = 18.dp)
                        HardwareLed(lit = syncOn, color = Color(0xFFEF4444), size = 18.dp)
                        HardwareLed(lit = pedalPos > 0.65f, color = Color(0xFFEF4444), size = 18.dp)
                    }
                    Text(
                        "AUTO WAH",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp,
                        color = Color(0xFFE7E5E4)
                    )
                }
                // Lower brushed brass faceplate
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.62f)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFFA29B84), Color(0xFF8B846F), Color(0xFF756F5B))))
                        .border(1.5.dp, Color(0xFF292524), RoundedCornerShape(4.dp))
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        MetalToggleSwitch("SYNC", syncOn, { syncOn = !syncOn }, Color(0xFF1C1917))
                        ChickenHeadKnob("RATE", rateHz, 0f..1f, String.format("%.2f Hz", 0.2f + rateHz * 4.8f), onRateChange, knobSize = 52.dp, labelColor = Color(0xFF1C1917))
                        ChickenHeadKnob("DEPTH", depth, 0f..1f, "${(depth * 100).toInt()} %", onDepthChange, knobSize = 52.dp, labelColor = Color(0xFF1C1917))
                    }
                    Spacer(Modifier.width(96.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        ChickenHeadKnob("EMPH", emph, 0f..1f, "${(emph * 100).toInt()} %", onEmphChange, knobSize = 52.dp, labelColor = Color(0xFF1C1917))
                        ChickenHeadKnob("MIX", mix, 0f..1f, "${(mix * 100).toInt()} %", onMixChange, knobSize = 52.dp, labelColor = Color(0xFF1C1917))
                    }
                }
            }
            // Center vertical rocker pedal with amber LED
            val curPedal by rememberUpdatedState(pedalPos)
            val curOnPedal by rememberUpdatedState(onPedalChange)
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(86.dp)
                    .fillMaxHeight(0.90f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF333333), Color(0xFF1B1B1B), Color(0xFF2D2D2D))))
                    .border(2.dp, Color(0xFF78716C), RoundedCornerShape(8.dp))
                    .pointerInput(Unit) {
                        detectVerticalDragGestures { change, dy ->
                            change.consume()
                            curOnPedal((curPedal - dy / 160f).coerceIn(0f, 1f))
                        }
                    }
                    .padding(6.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Ribbed rubber grip lines
                    val cols = 9
                    for (i in 1..cols) {
                        val x = size.width * (i / (cols + 1f))
                        drawLine(Color.Black.copy(alpha = 0.65f), Offset(x, 6f), Offset(x, size.height - 20f), strokeWidth = 2.dp.toPx())
                    }
                    // Center pedal plate moving vertically with pedalPos
                    val py = size.height * (0.28f + (1f - curPedal) * 0.25f)
                    drawRoundRect(
                        Color(0xFF161616),
                        topLeft = Offset(10f, py - 24.dp.toPx()),
                        size = Size(size.width - 20f, 48.dp.toPx()),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    // Glowing amber LED inside rocker plate
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xFFFDE047), Color(0xFFF59E0B).copy(alpha = 0.4f), Color.Transparent)),
                        radius = 16.dp.toPx(),
                        center = Offset(size.width / 2f, py)
                    )
                    drawCircle(Color(0xFFFEF08A), radius = 4.5.dp.toPx(), center = Offset(size.width / 2f, py))
                }
                Text(
                    "${(pedalPos * 100).toInt()} %",
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFFE7E5E4),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 8. Brickwall (Screenshot 8): Dark carbon chassis with recessed card holding
//    3 horizontal bar meters (In Level / Reduction / Out Level) + brushed
//    horizontal sliders (Threshold / Release / optional Ceiling).
// ---------------------------------------------------------------------------
@Composable
internal fun BrickwallHardwarePanel(
    modelName: String = "brickwall",
    thresholdDb: Float,
    releaseMs: Float,
    liveGrDb: Float,
    ceilingDb: Float? = null,
    onThresholdChange: (Float) -> Unit,
    onReleaseChange: (Float) -> Unit,
    onCeilingChange: ((Float) -> Unit)? = null
) {
    val grAbs = abs(liveGrDb).coerceIn(0f, 24f)
    val inFrac = (0.18f + (abs(thresholdDb) / 24f) * 0.42f + (grAbs / 24f) * 0.35f).coerceIn(0f, 1f)
    val grFrac = (grAbs / 18f).coerceIn(0f, 1f)
    val outFrac = (inFrac - grFrac * 0.4f).coerceIn(0f, 0.96f)

    HardwareFaceplate(
        brandName = "BEST CLASSIC",
        modelName = modelName,
        bgColors = listOf(Color(0xFF1F2124), Color(0xFF181A1D)),
        borderColor = Color(0xFF474C56),
        showScrews = false,
        accentText = Color(0xFFE5E7EB)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF15171A))
                    .border(1.dp, Color(0xFF2E323A), RoundedCornerShape(6.dp))
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HorizontalBarMeter("In Level", inFrac, if (inFrac > 0.05f) String.format("%.1fdB", -36f + inFrac * 36f) else "-∞", Color(0xFF4ADE80))
                HorizontalBarMeter("Reduction", grFrac, "${grAbs.toInt()} dB", Color(0xFFF97316))
                HorizontalBarMeter("Out Level", outFrac, if (outFrac > 0.05f) String.format("%.1fdB", -36f + outFrac * 36f) else "-∞", Color(0xFF38BDF8))
                Spacer(Modifier.height(4.dp))
                BrushedHorizontalSlider(
                    label = "Threshold",
                    value = thresholdDb,
                    valueRange = -24f..0f,
                    valueText = String.format("%.1fdB", thresholdDb),
                    onValueChange = onThresholdChange,
                    minTickLabel = "-24",
                    midTickLabel = "-12",
                    maxTickLabel = "0"
                )
                BrushedHorizontalSlider(
                    label = "Release",
                    value = releaseMs,
                    valueRange = 10f..400f,
                    valueText = String.format("%.1fms", releaseMs),
                    onValueChange = onReleaseChange,
                    minTickLabel = "10",
                    midTickLabel = "200",
                    maxTickLabel = "400"
                )
                if (ceilingDb != null && onCeilingChange != null) {
                    BrushedHorizontalSlider(
                        label = "Ceiling",
                        value = ceilingDb,
                        valueRange = -6f..0f,
                        valueText = String.format("%.1fdB", ceilingDb),
                        onValueChange = onCeilingChange,
                        minTickLabel = "-6",
                        midTickLabel = "-3",
                        maxTickLabel = "0"
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 9. Delay (Screenshot 9): Dark carbon chassis with recessed card holding
//    Timing / Beat / Feedback brushed horizontal sliders + vertical brushed
//    Mix fader on right.
// ---------------------------------------------------------------------------
@Composable
internal fun DelayHardwarePanel(
    modelName: String = "delay",
    timeMs: Float,
    feedback: Float,
    mix: Float,
    onTimeChange: (Float) -> Unit,
    onFeedbackChange: (Float) -> Unit,
    onMixChange: (Float) -> Unit,
    extraRow: (@Composable RowScope.() -> Unit)? = null
) {
    var timingMode by remember { mutableIntStateOf(0) } // 0=Normal, 1=Dotted, 2=Triplet
    val timingLabels = listOf("Normal", "Dotted", "Triplet")
    val beatLabel = when {
        timeMs < 130f -> "1/32"
        timeMs < 240f -> "1/16"
        timeMs < 420f -> "1/8"
        else -> "1/4"
    }
    HardwareFaceplate(
        brandName = "BEST CLASSIC",
        modelName = modelName,
        bgColors = listOf(Color(0xFF1F2124), Color(0xFF181A1D)),
        borderColor = Color(0xFF474C56),
        showScrews = false,
        accentText = Color(0xFFE5E7EB)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF15171A))
                    .border(1.dp, Color(0xFF2E323A), RoundedCornerShape(6.dp))
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                BrushedHorizontalSlider(
                    label = "Timing",
                    value = timingMode.toFloat(),
                    valueRange = 0f..2f,
                    valueText = timingLabels[timingMode],
                    onValueChange = { timingMode = it.roundToInt().coerceIn(0, 2) },
                    minTickLabel = "♪",
                    midTickLabel = "♪.",
                    maxTickLabel = "³♪"
                )
                BrushedHorizontalSlider(
                    label = "Beat",
                    value = timeMs,
                    valueRange = 40f..1200f,
                    valueText = "$beatLabel ${timeMs.toInt()}ms",
                    onValueChange = onTimeChange,
                    minTickLabel = "1/4",
                    midTickLabel = "1/16",
                    maxTickLabel = "1/64"
                )
                BrushedHorizontalSlider(
                    label = "Feedback",
                    value = feedback,
                    valueRange = 0f..0.92f,
                    valueText = "${(feedback * 100).toInt()} %",
                    onValueChange = onFeedbackChange,
                    minTickLabel = "0",
                    midTickLabel = "50",
                    maxTickLabel = "100 %"
                )
                if (extraRow != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        content = extraRow
                    )
                }
            }
            BrushedVerticalFader(
                label = "Mix",
                value = mix,
                valueText = "${(mix * 100).toInt()} %",
                onValueChange = onMixChange,
                modifier = Modifier.width(56.dp)
            )
        }
    }
}
