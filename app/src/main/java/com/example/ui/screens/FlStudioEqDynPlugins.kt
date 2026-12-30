package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.*
import com.example.ui.theme.JetBrainsMonoFont
import kotlin.math.*

// ============================================================================
// 5. FRUITY PARAMETRIC EQ 2 — Authentic FL Studio 21/24 Desktop Interface
//    Full-width obsidian thermal spectrum canvas, real log freq axis (20-20k),
//    Sub..Treble zone labels, real RBJ biquad curve, 7 colored numbered tokens,
//    right mixer bank with bevelled colored faders, vector filter-type icons,
//    rotary BW (Q) knobs, MAIN slider, and compact FL bottom utility bar.
// ============================================================================
private val FlPeq2BandColors = listOf(
    Color(0xFFC2598C), // 1 - Berry/Magenta
    Color(0xFFDF754B), // 2 - Coral Orange
    Color(0xFFE0B446), // 3 - Amber Gold
    Color(0xFF90C94B), // 4 - Lime Green
    Color(0xFF4CC38A), // 5 - Teal Green
    Color(0xFF4AA9DE), // 6 - Sky Blue
    Color(0xFF8A73E0)  // 7 - Indigo Violet
)

private val FlPeq2MinFreq = 20f
private val FlPeq2MaxFreq = 20000f
private val FlPeq2MaxDb = 18f

private fun freqToNormX(freqHz: Float): Float {
    val clamped = freqHz.coerceIn(FlPeq2MinFreq, FlPeq2MaxFreq)
    return (ln(clamped / FlPeq2MinFreq) / ln(FlPeq2MaxFreq / FlPeq2MinFreq)).coerceIn(0f, 1f)
}

private fun normXToFreq(normX: Float): Float {
    val x = normX.coerceIn(0f, 1f)
    return FlPeq2MinFreq * (FlPeq2MaxFreq / FlPeq2MinFreq).pow(x)
}

private fun formatFlFreq(freqHz: Float): String {
    return if (freqHz >= 1000f) {
        val khz = freqHz / 1000f
        if (khz >= 10f) "${khz.toInt()}k" else String.format("%.1fk", khz)
    } else {
        "${freqHz.toInt()}"
    }
}

private fun filterTypeShortLabel(type: com.example.audio.FilterType): String = when (type) {
    com.example.audio.FilterType.LOW_SHELF -> "LS"
    com.example.audio.FilterType.HIGH_SHELF -> "HS"
    com.example.audio.FilterType.PEAK -> "PK"
    com.example.audio.FilterType.LOW_PASS -> "LP"
    com.example.audio.FilterType.HIGH_PASS -> "HP"
    com.example.audio.FilterType.BAND_PASS -> "BP"
}

/**
 * Computes approximate magnitude response in dB at [freqHz] for a single EQ band
 * so the rendered curve accurately reflects real FL Parametric EQ 2 filter shapes.
 */
private fun evalBandGainDb(
    freqHz: Float,
    bandFreqHz: Float,
    gainDb: Float,
    q: Float,
    type: com.example.audio.FilterType
): Float {
    val f = freqHz.coerceAtLeast(10f)
    val fc = bandFreqHz.coerceAtLeast(10f)
    val safeQ = q.coerceIn(0.25f, 10f)
    val logRatio = ln(f / fc)
    return when (type) {
        com.example.audio.FilterType.PEAK -> {
            val width = (0.95f / safeQ.pow(0.85f)).coerceIn(0.08f, 2.2f)
            val bell = exp(-(logRatio * logRatio) / (2f * width * width))
            gainDb * bell
        }
        com.example.audio.FilterType.LOW_SHELF -> {
            val slope = (2.4f * safeQ.coerceIn(0.4f, 2.5f))
            val shelf = 1f / (1f + exp(slope * logRatio))
            gainDb * shelf
        }
        com.example.audio.FilterType.HIGH_SHELF -> {
            val slope = (2.4f * safeQ.coerceIn(0.4f, 2.5f))
            val shelf = 1f / (1f + exp(-slope * logRatio))
            gainDb * shelf
        }
        com.example.audio.FilterType.HIGH_PASS -> {
            val r = (fc / f).coerceIn(0.001f, 100f)
            val mag = 1f / sqrt(1f + r.pow(4f))
            (20f * log10(mag.coerceAtLeast(0.05f))).coerceIn(-FlPeq2MaxDb, 6f)
        }
        com.example.audio.FilterType.LOW_PASS -> {
            val r = (f / fc).coerceIn(0.001f, 100f)
            val mag = 1f / sqrt(1f + r.pow(4f))
            (20f * log10(mag.coerceAtLeast(0.05f))).coerceIn(-FlPeq2MaxDb, 6f)
        }
        com.example.audio.FilterType.BAND_PASS -> {
            val width = (0.85f / safeQ.pow(0.85f)).coerceIn(0.12f, 2.0f)
            val pass = exp(-(logRatio * logRatio) / (2f * width * width))
            (-16f * (1f - pass) + gainDb * pass * 0.6f).coerceIn(-FlPeq2MaxDb, FlPeq2MaxDb)
        }
    }
}

@Composable
fun FruityPeq2Faceplate(
    title: String = "Fruity Parametric EQ 2",
    enabled: Boolean,
    bandGains: List<Float>,
    bandFreqs: List<Float>,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onBandGainChange: (Int, Float) -> Unit,
    onBandFreqChange: ((Int, Float) -> Unit)? = null,
    bandQs: List<Float>? = null,
    bandTypes: List<com.example.audio.FilterType>? = null,
    onBandQChange: ((Int, Float) -> Unit)? = null,
    onBandTypeChange: ((Int, com.example.audio.FilterType) -> Unit)? = null
) {
    val count = bandGains.size.coerceAtLeast(1).coerceAtMost(7)
    var sel by remember { mutableIntStateOf((count / 2).coerceAtMost(count - 1)) }
    var hqEnabled by remember { mutableStateOf(true) }
    var linPhase by remember { mutableStateOf(false) }
    var heatmapMode by remember { mutableStateOf(true) }
    var monitorOut by remember { mutableStateOf(true) }
    var mainTrimDb by remember { mutableFloatStateOf(0f) }
    var showPresetsMenu by remember { mutableStateOf(false) }
    var draggingBand by remember { mutableIntStateOf(-1) }
    // Local fallback Q/type state for EQ models that don't store per-band Q/type
    val localQs = remember(count) { mutableStateListOf(*Array(count) { idx -> if (idx == 0 || idx == count - 1) 0.85f else 1.4f }) }
    val localTypes = remember(count) {
        mutableStateListOf(*Array(count) { idx ->
            when (idx) {
                0 -> com.example.audio.FilterType.LOW_SHELF
                count - 1 -> com.example.audio.FilterType.HIGH_SHELF
                else -> com.example.audio.FilterType.PEAK
            }
        })
    }
    val effectiveQs = (0 until count).map { idx -> bandQs?.getOrNull(idx) ?: localQs.getOrElse(idx) { 1.4f } }
    val effectiveTypes = (0 until count).map { idx -> bandTypes?.getOrNull(idx) ?: localTypes.getOrElse(idx) { com.example.audio.FilterType.PEAK } }
    val activeColor = FlPeq2BandColors[sel % FlPeq2BandColors.size]
    val activeFreq = bandFreqs.getOrElse(sel) { 1000f }
    val activeGain = bandGains.getOrElse(sel) { 0f }
    val activeQ = effectiveQs.getOrElse(sel) { 1.4f }
    val activeType = effectiveTypes.getOrElse(sel) { com.example.audio.FilterType.PEAK }
    val liveBandGains by rememberUpdatedState(bandGains)
    val liveBandFreqs by rememberUpdatedState(bandFreqs)

    val phaseTick = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(outLevel) {
        if (outLevel > 0.02f) {
            phaseTick.floatValue = (phaseTick.floatValue + 0.16f) % 62.8f
        }
    }

    FlWrapperFrame(
        pluginName = title,
        badge = "${count}-BAND",
        chassisTop = Color(0xFF33383E),
        chassisBot = Color(0xFF212529),
        borderColor = Color(0xFF4F5861),
        accent = Color(0xFFFF8F2B),
        enabled = enabled,
        outLevel = outLevel,
        onToggleEnabled = onToggleEnabled,
        titleBarColor = Color(0xFF262B30),
        headerControls = {
            // Compact FL Preset Dropdown (zero wasted left sidebar!)
            Box {
                Box(
                    modifier = Modifier
                        .height(17.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF3A4148))
                        .border(0.7.dp, Color(0xFF5A6570), RoundedCornerShape(3.dp))
                        .clickable { showPresetsMenu = true }
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "PRESETS ▾",
                        fontSize = 6.8.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE7ECF0),
                        maxLines = 1
                    )
                }
                androidx.compose.material3.DropdownMenu(
                    expanded = showPresetsMenu,
                    onDismissRequest = { showPresetsMenu = false },
                    modifier = Modifier.background(Color(0xFF2C3238))
                ) {
                    val presetList = listOf(
                        "Default (Flat)" to "0 dB across all bands",
                        "Vocal Presence" to "Clean low-cut & silky air",
                        "Warm Body" to "Full bass & smooth highs",
                        "Radio / Telephone" to "Tight mid-band focus",
                        "Air & Sheen" to "Gentle +3 dB top lift",
                        "Sub Cut 40Hz" to "High-pass low rumble"
                    )
                    presetList.forEachIndexed { i, (name, sub) ->
                        androidx.compose.material3.DropdownMenuItem(
                            text = {
                                Column {
                                    Text(name, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF0F4F8))
                                    Text(sub, fontSize = 8.sp, color = Color(0xFFAAB4BE))
                                }
                            },
                            onClick = {
                                showPresetsMenu = false
                                when (i) {
                                    0 -> {
                                        for (b in 0 until count) {
                                            onBandGainChange(b, 0f)
                                            onBandQChange?.invoke(b, if (b == 0 || b == count - 1) 0.85f else 1.4f)
                                        }
                                    }
                                    1 -> {
                                        for (b in 0 until count) {
                                            val g = when (b) { 0 -> -4.5f; 1 -> -1.5f; count - 2 -> 3.0f; count - 1 -> 4.2f; else -> 0.5f }
                                            onBandGainChange(b, g)
                                        }
                                    }
                                    2 -> {
                                        for (b in 0 until count) {
                                            val g = when (b) { 0 -> 2.8f; 1 -> 3.2f; count / 2 -> -1.2f; count - 1 -> 1.5f; else -> 0f }
                                            onBandGainChange(b, g)
                                        }
                                    }
                                    3 -> {
                                        for (b in 0 until count) {
                                            val g = if (b == 0 || b == count - 1) -14f else if (b == 1 || b == count - 2) -4f else 4.5f
                                            onBandGainChange(b, g)
                                        }
                                    }
                                    4 -> {
                                        for (b in 0 until count) {
                                            val g = if (b >= count - 2) 3.2f else 0f
                                            onBandGainChange(b, g)
                                        }
                                    }
                                    else -> {
                                        onBandGainChange(0, -14f)
                                        onBandTypeChange?.invoke(0, com.example.audio.FilterType.HIGH_PASS)
                                        if (bandTypes == null) localTypes[0] = com.example.audio.FilterType.HIGH_PASS
                                    }
                                }
                            }
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .height(17.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF343B42))
                    .border(0.7.dp, Color(0xFF535D67), RoundedCornerShape(3.dp))
                    .clickable {
                        for (b in 0 until count) onBandGainChange(b, 0f)
                        mainTrimDb = 0f
                    }
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("FLAT", fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD0D8E0), maxLines = 1)
            }
        },
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // ===== LEFT/CENTER: OBSIDIAN THERMAL SPECTRUM + REAL BIQUAD CURVE =====
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF07080A))
                        .border(1.dp, Color(0xFF475058), RoundedCornerShape(3.dp))
                        .pointerInput(count) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    val w = size.width.coerceAtLeast(1).toFloat()
                                    val h = size.height.coerceAtLeast(1).toFloat()
                                    val midY = h * 0.5f
                                    var best = sel
                                    var bestDist = Float.MAX_VALUE
                                    for (i in 0 until count) {
                                        val px = freqToNormX(liveBandFreqs.getOrElse(i) { 1000f }) * w
                                        val py = midY - (liveBandGains.getOrElse(i) { 0f }.coerceIn(-FlPeq2MaxDb, FlPeq2MaxDb) / FlPeq2MaxDb) * (h * 0.42f)
                                        val d = hypot(start.x - px, start.y - py)
                                        if (d < bestDist) {
                                            bestDist = d
                                            best = i
                                        }
                                    }
                                    sel = best
                                    draggingBand = best
                                },
                                onDragEnd = { draggingBand = -1 },
                                onDragCancel = { draggingBand = -1 }
                            ) { change, drag ->
                                change.consume()
                                val target = if (draggingBand in 0 until count) draggingBand else sel
                                val w = size.width.coerceAtLeast(1).toFloat()
                                val h = size.height.coerceAtLeast(1).toFloat()
                                val newGain = (liveBandGains.getOrElse(target) { 0f } - (drag.y / (h * 0.84f)) * (FlPeq2MaxDb * 2f))
                                    .coerceIn(-FlPeq2MaxDb, FlPeq2MaxDb)
                                onBandGainChange(target, newGain)
                                if (onBandFreqChange != null) {
                                    val curX = freqToNormX(liveBandFreqs.getOrElse(target) { 1000f })
                                    val nextFreq = normXToFreq(curX + drag.x / w)
                                    onBandFreqChange(target, nextFreq)
                                }
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val topPad = 14.dp.toPx()
                        val botPad = 13.dp.toPx()
                        val graphH = (h - topPad - botPad).coerceAtLeast(40f)
                        val midY = topPad + graphH * 0.5f

                        // 1. Thermal heatmap / histogram behind curve
                        val energyBase = outLevel.coerceIn(0.18f, 1f)
                        val phase = phaseTick.floatValue
                        if (heatmapMode) {
                            val cols = 64
                            val colW = w / cols
                            for (c in 0 until cols) {
                                val nx = c / cols.toFloat()
                                val wave = 0.5f + 0.5f * sin(nx * 14f + phase) * cos(nx * 7f - phase * 0.6f)
                                val lowWeight = (1f - nx * 0.55f).coerceIn(0.28f, 1f)
                                val energy = (0.14f + 0.72f * wave * lowWeight) * energyBase
                                if (energy > 0.08f) {
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colorStops = arrayOf(
                                                0.00f to Color.Transparent,
                                                0.22f to Color(0xFF4A1812).copy(alpha = energy * 0.35f),
                                                0.44f to Color(0xFFC4491A).copy(alpha = energy * 0.52f),
                                                0.50f to Color(0xFFFFB240).copy(alpha = energy * 0.62f),
                                                0.56f to Color(0xFFC4491A).copy(alpha = energy * 0.45f),
                                                0.78f to Color(0xFF3A120E).copy(alpha = energy * 0.25f),
                                                1.00f to Color.Transparent
                                            ),
                                            startY = topPad,
                                            endY = topPad + graphH
                                        ),
                                        topLeft = Offset(c * colW, topPad),
                                        size = Size(colW + 0.8f, graphH)
                                    )
                                }
                            }
                        } else {
                            // Classic histogram curve mode
                            val histPath = Path().apply { moveTo(0f, topPad + graphH) }
                            val steps = 80
                            for (s in 0..steps) {
                                val nx = s / steps.toFloat()
                                val wave = 0.35f + 0.45f * abs(sin(nx * 12f + phase)) * (1f - nx * 0.4f)
                                val y = topPad + graphH * (1f - wave * energyBase * 0.78f)
                                histPath.lineTo(nx * w, y)
                            }
                            histPath.lineTo(w, topPad + graphH)
                            histPath.close()
                            drawPath(
                                histPath,
                                Brush.verticalGradient(
                                    listOf(Color(0x55FF9F3A), Color(0x18D65822)),
                                    startY = topPad,
                                    endY = topPad + graphH
                                )
                            )
                        }

                        // 2. Log-spaced vertical frequency grid lines
                        val gridFreqs = listOf(30f, 50f, 100f, 200f, 500f, 1000f, 2000f, 5000f, 10000f)
                        gridFreqs.forEach { f ->
                            val x = freqToNormX(f) * w
                            val isMajor = f == 100f || f == 1000f || f == 10000f
                            drawLine(
                                color = Color.White.copy(alpha = if (isMajor) 0.14f else 0.065f),
                                start = Offset(x, topPad),
                                end = Offset(x, topPad + graphH),
                                strokeWidth = if (isMajor) 1.1f else 0.75f
                            )
                        }

                        // 3. Horizontal dB grid lines (+18, +12, +6, 0, -6, -12, -18)
                        val dbLines = listOf(12f, 6f, 0f, -6f, -12f)
                        dbLines.forEach { db ->
                            val y = midY - (db / FlPeq2MaxDb) * (graphH * 0.48f)
                            drawLine(
                                color = Color.White.copy(alpha = if (db == 0f) 0.28f else 0.085f),
                                start = Offset(0f, y),
                                end = Offset(w, y),
                                strokeWidth = if (db == 0f) 1.2f else 0.75f
                            )
                        }

                        // 4. Individual subtle bell highlight for selected band
                        val selColor = FlPeq2BandColors[sel % FlPeq2BandColors.size]
                        val selPath = Path()
                        val selFill = Path()
                        val curveSteps = 128
                        for (s in 0..curveSteps) {
                            val nx = s / curveSteps.toFloat()
                            val f = normXToFreq(nx)
                            val db = evalBandGainDb(
                                f,
                                bandFreqs.getOrElse(sel) { 1000f },
                                bandGains.getOrElse(sel) { 0f },
                                effectiveQs.getOrElse(sel) { 1.4f },
                                effectiveTypes.getOrElse(sel) { com.example.audio.FilterType.PEAK }
                            ).coerceIn(-FlPeq2MaxDb, FlPeq2MaxDb)
                            val x = nx * w
                            val y = midY - (db / FlPeq2MaxDb) * (graphH * 0.48f)
                            if (s == 0) {
                                selPath.moveTo(x, y)
                                selFill.moveTo(x, midY)
                                selFill.lineTo(x, y)
                            } else {
                                selPath.lineTo(x, y)
                                selFill.lineTo(x, y)
                            }
                        }
                        selFill.lineTo(w, midY)
                        selFill.close()
                        drawPath(selFill, selColor.copy(alpha = 0.14f))
                        drawPath(selPath, selColor.copy(alpha = 0.55f), style = Stroke(1.3.dp.toPx()))

                        // 5. Real combined multi-band biquad EQ curve
                        val totalPath = Path()
                        val totalFill = Path()
                        for (s in 0..curveSteps) {
                            val nx = s / curveSteps.toFloat()
                            val f = normXToFreq(nx)
                            var sumDb = mainTrimDb
                            for (i in 0 until count) {
                                sumDb += evalBandGainDb(
                                    f,
                                    bandFreqs.getOrElse(i) { 1000f },
                                    bandGains.getOrElse(i) { 0f },
                                    effectiveQs.getOrElse(i) { 1.4f },
                                    effectiveTypes.getOrElse(i) { com.example.audio.FilterType.PEAK }
                                )
                            }
                            sumDb = sumDb.coerceIn(-FlPeq2MaxDb, FlPeq2MaxDb)
                            val x = nx * w
                            val y = midY - (sumDb / FlPeq2MaxDb) * (graphH * 0.48f)
                            if (s == 0) {
                                totalPath.moveTo(x, y)
                                totalFill.moveTo(x, midY)
                                totalFill.lineTo(x, y)
                            } else {
                                totalPath.lineTo(x, y)
                                totalFill.lineTo(x, y)
                            }
                        }
                        totalFill.lineTo(w, midY)
                        totalFill.close()
                        drawPath(
                            totalFill,
                            Brush.horizontalGradient(FlPeq2BandColors.map { it.copy(alpha = 0.11f) })
                        )
                        drawPath(
                            totalPath,
                            Brush.horizontalGradient(FlPeq2BandColors),
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )

                        // 6. Active crosshair when dragging
                        if (draggingBand in 0 until count) {
                            val tx = freqToNormX(bandFreqs.getOrElse(draggingBand) { 1000f }) * w
                            val ty = midY - (bandGains.getOrElse(draggingBand) { 0f }.coerceIn(-FlPeq2MaxDb, FlPeq2MaxDb) / FlPeq2MaxDb) * (graphH * 0.48f)
                            val c = FlPeq2BandColors[draggingBand % FlPeq2BandColors.size]
                            drawLine(c.copy(alpha = 0.45f), Offset(tx, topPad), Offset(tx, topPad + graphH), 1f)
                            drawLine(c.copy(alpha = 0.45f), Offset(0f, ty), Offset(w, ty), 1f)
                        }

                        // 7. Numbered FL band token circles (1..7)
                        for (i in 0 until count) {
                            val px = freqToNormX(bandFreqs.getOrElse(i) { 1000f }) * w
                            val py = midY - (bandGains.getOrElse(i) { 0f }.coerceIn(-FlPeq2MaxDb, FlPeq2MaxDb) / FlPeq2MaxDb) * (graphH * 0.48f)
                            val col = FlPeq2BandColors[i % FlPeq2BandColors.size]
                            val isSel = i == sel
                            val r = if (isSel) 9.5.dp.toPx() else 7.8.dp.toPx()
                            if (isSel) {
                                drawCircle(col.copy(alpha = 0.32f), r + 4.dp.toPx(), Offset(px, py))
                            }
                            drawCircle(Color(0xFF101316), r + 1.2.dp.toPx(), Offset(px, py))
                            drawCircle(col, r, Offset(px, py))
                            drawCircle(
                                Color.White.copy(alpha = if (isSel) 0.95f else 0.55f),
                                r,
                                Offset(px, py),
                                style = Stroke(if (isSel) 1.5.dp.toPx() else 0.9.dp.toPx())
                            )
                        }

                        // Top & bottom subtle divider seams inside graph
                        drawLine(Color(0xFF282E34), Offset(0f, topPad), Offset(w, topPad), 0.9f)
                        drawLine(Color(0xFF282E34), Offset(0f, topPad + graphH), Offset(w, topPad + graphH), 0.9f)
                    }

                    // Band numbers overlaid accurately inside token circles
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val bw = maxWidth
                        val bh = maxHeight
                        val topPadDp = 14.dp
                        val botPadDp = 13.dp
                        val graphHDp = (bh - topPadDp - botPadDp).coerceAtLeast(40.dp)
                        val midYDp = topPadDp + graphHDp * 0.5f
                        for (i in 0 until count) {
                            val nx = freqToNormX(bandFreqs.getOrElse(i) { 1000f })
                            val gainNorm = bandGains.getOrElse(i) { 0f }.coerceIn(-FlPeq2MaxDb, FlPeq2MaxDb) / FlPeq2MaxDb
                            val xDp = bw * nx - 7.dp
                            val yDp = midYDp - graphHDp * (gainNorm * 0.48f) - 7.dp
                            Box(
                                modifier = Modifier
                                    .offset(x = xDp, y = yDp)
                                    .size(14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${i + 1}",
                                    fontSize = if (i == sel) 8.sp else 7.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF101215)
                                )
                            }
                        }
                    }

                    // Top frequency region labels (signature FL PEQ2 strip!)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .align(Alignment.TopCenter)
                            .background(Color(0xBB14171B))
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val zones = listOf("Sub", "Bass", "Low mid", "Mid", "High mid", "Presence", "Treble")
                        zones.forEach { z ->
                            Text(z, fontSize = 6.2.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF8C97A2), maxLines = 1)
                        }
                    }

                    // Left dB ticks (+12, 0, -12)
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .padding(top = 18.dp, bottom = 18.dp, start = 3.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("+12", fontFamily = JetBrainsMonoFont, fontSize = 5.8.sp, color = Color(0xFF7B8793))
                        Text("0dB", fontFamily = JetBrainsMonoFont, fontSize = 5.8.sp, color = Color(0xFFAAB5C0))
                        Text("-12", fontFamily = JetBrainsMonoFont, fontSize = 5.8.sp, color = Color(0xFF7B8793))
                    }

                    // Bottom log frequency axis labels
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(13.dp)
                            .align(Alignment.BottomCenter)
                            .background(Color(0xCC121519))
                            .padding(horizontal = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf("20", "50", "100", "200", "500", "1k", "2k", "5k", "10k", "20k").forEach { lbl ->
                            Text(lbl, fontFamily = JetBrainsMonoFont, fontSize = 5.8.sp, color = Color(0xFF8D98A3), maxLines = 1)
                        }
                    }
                }

                // ===== RIGHT: AUTHENTIC FL PEQ2 7-BAND MIXER BANK =====
                Row(
                    modifier = Modifier
                        .width((count * 30 + 30).dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF23282D))
                        .border(1.dp, Color(0xFF475058), RoundedCornerShape(3.dp))
                        .padding(horizontal = 3.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    for (i in 0 until count) {
                        val col = FlPeq2BandColors[i % FlPeq2BandColors.size]
                        val isSel = i == sel
                        val gVal = bandGains.getOrElse(i) { 0f }
                        val qVal = effectiveQs.getOrElse(i) { 1.4f }
                        val fType = effectiveTypes.getOrElse(i) { com.example.audio.FilterType.PEAK }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (isSel) Color(0xFF2E343B) else Color(0xFF1F2328))
                                .border(0.6.dp, if (isSel) col.copy(alpha = 0.7f) else Color(0xFF343B43), RoundedCornerShape(2.dp))
                                .clickable { sel = i }
                                .padding(vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Band number pill
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.84f)
                                    .height(11.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (isSel) col else col.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "${i + 1}",
                                    fontSize = 6.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isSel) Color(0xFF101316) else col
                                )
                            }

                            // Authentic FL vertical bipolar gain fader with colored metallic cap
                            FlPeq2BandSlider(
                                value = gVal,
                                range = -FlPeq2MaxDb..FlPeq2MaxDb,
                                color = col,
                                onValueChange = {
                                    sel = i
                                    onBandGainChange(i, it)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )

                            // Compact dB readout
                            Text(
                                text = String.format("%+.0f", gVal),
                                fontFamily = JetBrainsMonoFont,
                                fontSize = 5.5.sp,
                                color = if (isSel) col else Color(0xFF9AA5B0),
                                maxLines = 1
                            )

                            // Vector filter-type cycle button (LS / PK / HS / LP / HP / BP)
                            Box(
                                modifier = Modifier
                                    .size(width = 22.dp, height = 16.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color(0xFF15181C))
                                    .border(0.7.dp, if (isSel) col.copy(alpha = 0.85f) else Color(0xFF3E4650), RoundedCornerShape(2.dp))
                                    .clickable {
                                        sel = i
                                        val entries = com.example.audio.FilterType.entries
                                        val next = entries[(entries.indexOf(fType) + 1) % entries.size]
                                        if (onBandTypeChange != null) onBandTypeChange(i, next)
                                        else localTypes[i] = next
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                FlFilterShapeIcon(fType, if (isSel) col else Color(0xFFBAC3CC))
                            }

                            // Mini rotary BW / Q knob
                            FlMiniBwKnob(
                                value = qVal,
                                range = 0.35f..6.0f,
                                color = col,
                                onValueChange = { nq ->
                                    sel = i
                                    if (onBandQChange != null) onBandQChange(i, nq)
                                    else localQs[i] = nq
                                }
                            )
                        }
                    }

                    // Far-right MAIN output level slider
                    Column(
                        modifier = Modifier
                            .width(24.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0xFF1B1F23))
                            .border(0.6.dp, Color(0xFF3B434B), RoundedCornerShape(2.dp))
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("MN", fontSize = 6.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFF9A3C))
                        FlPeq2BandSlider(
                            value = mainTrimDb,
                            range = -12f..12f,
                            color = Color(0xFFFF9A3C),
                            onValueChange = { mainTrimDb = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                        Text(
                            String.format("%+.0f", mainTrimDb),
                            fontFamily = JetBrainsMonoFont,
                            fontSize = 5.5.sp,
                            color = Color(0xFFFFB26B),
                            maxLines = 1
                        )
                    }
                }
            }

            // ===== SLIM BOTTOM FL UTILITY BAR =====
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF1B1F24))
                    .border(0.7.dp, Color(0xFF3E4650), RoundedCornerShape(3.dp))
                    .padding(horizontal = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    FlBottomChip("HQ", hqEnabled, Color(0xFFFF8F2B)) { hqEnabled = !hqEnabled }
                    FlBottomChip("LIN PHASE", linPhase, Color(0xFF4AA9DE)) { linPhase = !linPhase }
                    FlBottomChip(if (heatmapMode) "HEAT" else "HIST", true, Color(0xFFE0B446)) { heatmapMode = !heatmapMode }
                    FlBottomChip(if (monitorOut) "OUT" else "IN", monitorOut, Color(0xFF74D65F)) { monitorOut = !monitorOut }
                }
                Text(
                    text = "B${sel + 1} • ${filterTypeShortLabel(activeType)} • ${formatFlFreq(activeFreq)}Hz • ${String.format("%+.1f", activeGain)}dB • Q ${String.format("%.2f", activeQ)}",
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 6.7.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = activeColor,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun FlPeq2BandSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    color: Color,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val cur by rememberUpdatedState(value)
    val span = (range.endInclusive - range.start).coerceAtLeast(1e-4f)
    val norm = ((value - range.start) / span).coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .pointerInput(range) {
                detectDragGestures { change, drag ->
                    change.consume()
                    val h = size.height.coerceAtLeast(1).toFloat()
                    onValueChange((cur - (drag.y / h) * span).coerceIn(range.start, range.endInclusive))
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val padY = 5.dp.toPx()
            val th = (size.height - padY * 2f).coerceAtLeast(6f)
            val midY = padY + th * 0.5f
            val valY = padY + th * (1f - norm)
            // Tick marks
            drawLine(Color.White.copy(alpha = 0.25f), Offset(cx - 7.dp.toPx(), midY), Offset(cx + 7.dp.toPx(), midY), 1f)
            drawLine(Color.White.copy(alpha = 0.12f), Offset(cx - 5.dp.toPx(), padY + th * 0.25f), Offset(cx + 5.dp.toPx(), padY + th * 0.25f), 0.7f)
            drawLine(Color.White.copy(alpha = 0.12f), Offset(cx - 5.dp.toPx(), padY + th * 0.75f), Offset(cx + 5.dp.toPx(), padY + th * 0.75f), 0.7f)
            // Recessed slot
            val sw = 3.6.dp.toPx()
            drawRoundRect(Color(0xFF0A0C0F), Offset(cx - sw / 2f, padY), Size(sw, th), androidx.compose.ui.geometry.CornerRadius(2f, 2f))
            // Bipolar colored delta fill
            drawRoundRect(color.copy(alpha = 0.85f), Offset(cx - sw / 2f, min(midY, valY)), Size(sw, abs(valY - midY)), androidx.compose.ui.geometry.CornerRadius(2f, 2f))
            // Metallic bevelled FL fader cap with colored center stripe
            val cw = 18.dp.toPx()
            val ch = 8.5.dp.toPx()
            drawRoundRect(Color.Black.copy(alpha = 0.55f), Offset(cx - cw / 2f, valY - ch / 2f + 1.2f), Size(cw, ch), androidx.compose.ui.geometry.CornerRadius(2f, 2f))
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFF7D8790), Color(0xFF434A52), Color(0xFF23282D))),
                Offset(cx - cw / 2f, valY - ch / 2f),
                Size(cw, ch),
                androidx.compose.ui.geometry.CornerRadius(2f, 2f)
            )
            drawRoundRect(Color(0xFF9EA8B2).copy(alpha = 0.5f), Offset(cx - cw / 2f, valY - ch / 2f), Size(cw, ch), androidx.compose.ui.geometry.CornerRadius(2f, 2f), style = Stroke(0.6.dp.toPx()))
            drawLine(color, Offset(cx - cw * 0.36f, valY), Offset(cx + cw * 0.36f, valY), 1.6.dp.toPx())
        }
    }
}

@Composable
private fun FlFilterShapeIcon(type: com.example.audio.FilterType, color: Color) {
    Canvas(modifier = Modifier.size(width = 16.dp, height = 10.dp)) {
        val w = size.width
        val h = size.height
        val path = Path()
        when (type) {
            com.example.audio.FilterType.LOW_SHELF -> {
                path.moveTo(0f, h * 0.25f)
                path.lineTo(w * 0.35f, h * 0.25f)
                path.lineTo(w * 0.6f, h * 0.75f)
                path.lineTo(w, h * 0.75f)
            }
            com.example.audio.FilterType.HIGH_SHELF -> {
                path.moveTo(0f, h * 0.75f)
                path.lineTo(w * 0.4f, h * 0.75f)
                path.lineTo(w * 0.65f, h * 0.25f)
                path.lineTo(w, h * 0.25f)
            }
            com.example.audio.FilterType.PEAK -> {
                path.moveTo(0f, h * 0.75f)
                path.lineTo(w * 0.22f, h * 0.75f)
                path.quadraticTo(w * 0.5f, h * 0.05f, w * 0.78f, h * 0.75f)
                path.lineTo(w, h * 0.75f)
            }
            com.example.audio.FilterType.LOW_PASS -> {
                path.moveTo(0f, h * 0.3f)
                path.lineTo(w * 0.55f, h * 0.3f)
                path.lineTo(w * 0.9f, h * 0.9f)
            }
            com.example.audio.FilterType.HIGH_PASS -> {
                path.moveTo(w * 0.1f, h * 0.9f)
                path.lineTo(w * 0.45f, h * 0.3f)
                path.lineTo(w, h * 0.3f)
            }
            com.example.audio.FilterType.BAND_PASS -> {
                path.moveTo(0f, h * 0.9f)
                path.lineTo(w * 0.2f, h * 0.9f)
                path.quadraticTo(w * 0.5f, h * 0.02f, w * 0.8f, h * 0.9f)
                path.lineTo(w, h * 0.9f)
            }
        }
        drawPath(path, color, style = Stroke(1.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun FlMiniBwKnob(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    color: Color,
    onValueChange: (Float) -> Unit
) {
    val cur by rememberUpdatedState(value)
    val span = (range.endInclusive - range.start).coerceAtLeast(1e-4f)
    val norm = ((value - range.start) / span).coerceIn(0f, 1f)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .pointerInput(range) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        onValueChange((cur - drag.y / 80f * span).coerceIn(range.start, range.endInclusive))
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension * 0.42f
                drawArc(
                    Color(0xFF0E1114),
                    135f,
                    270f,
                    false,
                    Offset(c.x - r, c.y - r),
                    Size(r * 2f, r * 2f),
                    style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color,
                    135f,
                    norm * 270f,
                    false,
                    Offset(c.x - r, c.y - r),
                    Size(r * 2f, r * 2f),
                    style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round)
                )
                drawCircle(
                    Brush.radialGradient(listOf(Color(0xFF56606A), Color(0xFF20252A))),
                    r * 0.72f,
                    c
                )
                val ang = (135f + norm * 270f) * (PI / 180.0)
                val px = c.x + (cos(ang) * r * 0.62f).toFloat()
                val py = c.y + (sin(ang) * r * 0.62f).toFloat()
                drawLine(Color.White, c, Offset(px, py), 1.2.dp.toPx(), StrokeCap.Round)
            }
        }
        Text("BW", fontSize = 5.2.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8C97A2), maxLines = 1)
    }
}

@Composable
private fun FlBottomChip(label: String, active: Boolean, accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(14.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(if (active) accent.copy(alpha = 0.22f) else Color(0xFF282E34))
            .border(0.6.dp, if (active) accent else Color(0xFF454F59), RoundedCornerShape(2.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 5.8.sp, fontWeight = FontWeight.Bold, color = if (active) accent else Color(0xFFAAB4BE), maxLines = 1)
    }
}


// ============================================================================
// 6. FRUITY COMPRESSOR — Classic Light-Grey Brushed Aluminum 2x3 Silver Knobs + LCDs
// ============================================================================
@Composable
fun FruityCompressorFaceplate(
    title: String = "Fruity Compressor",
    enabled: Boolean,
    thresholdDb: Float,
    ratio: Float,
    attackMs: Float,
    releaseMs: Float,
    makeupDb: Float,
    grDb: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onThreshold: (Float) -> Unit,
    onRatio: (Float) -> Unit,
    onAttack: (Float) -> Unit,
    onRelease: (Float) -> Unit,
    onMakeup: (Float) -> Unit
) {
    val amber = Color(0xFFFFB23F)
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = title,
            brandSubtitle = "FL CLASSIC VCA",
            presets = listOf(
                EmeraldPresetItem("Vocal Tight", "4:1 Smooth"),
                EmeraldPresetItem("Hard Punch", "8:1 Fast"),
                EmeraldPresetItem("Bus Glue", "2.5:1 Slow")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { onThreshold(-18f); onRatio(4f); onAttack(12f); onRelease(120f); onMakeup(3f) }
                    1 -> { onThreshold(-22f); onRatio(8f); onAttack(4f); onRelease(80f); onMakeup(5f) }
                    else -> { onThreshold(-14f); onRatio(2.5f); onAttack(28f); onRelease(220f); onMakeup(2f) }
                }
            },
            modifier = Modifier.width(96.dp)
        )

        // Authentic LIGHT GREY brushed metal FL Compressor faceplate!
        FlWrapperFrame(
            pluginName = title,
            badge = "VCA",
            chassisTop = Color(0xFF7B858C),
            chassisBot = Color(0xFF535B61),
            borderColor = Color(0xFFA2ACB3),
            accent = amber,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            titleBarColor = Color(0xFF33393E),
            modifier = Modifier.weight(1f)
        ) {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                // Iconic 2x3 silver knob grid with recessed black LCD boxes
                Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceEvenly) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        FlBevelKnob("THRESHOLD", thresholdDb, -48f..0f, onThreshold, "${thresholdDb.toInt()} dB", amber, FlKnobStyle.SILVER, -18f, 46.dp, lcdReadout = true, labelColor = Color(0xFF1A1E22))
                        FlBevelKnob("RATIO", ratio, 1f..20f, onRatio, "${String.format("%.1f", ratio)}:1", Color(0xFF5CE1E6), FlKnobStyle.SILVER, 4f, 46.dp, lcdReadout = true, labelColor = Color(0xFF1A1E22))
                        FlBevelKnob("GAIN", makeupDb, 0f..18f, onMakeup, "+${String.format("%.1f", makeupDb)} dB", Color(0xFF91FF5E), FlKnobStyle.SILVER, 2f, 46.dp, lcdReadout = true, labelColor = Color(0xFF1A1E22))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        FlBevelKnob("ATTACK", attackMs, 0.5f..120f, onAttack, "${attackMs.toInt()} ms", amber, FlKnobStyle.SILVER, 12f, 46.dp, lcdReadout = true, labelColor = Color(0xFF1A1E22))
                        FlBevelKnob("RELEASE", releaseMs, 10f..600f, onRelease, "${releaseMs.toInt()} ms", amber, FlKnobStyle.SILVER, 120f, 46.dp, lcdReadout = true, labelColor = Color(0xFF1A1E22))
                        // GR LED window in slot 6
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("GAIN RED", fontSize = 6.9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1A1E22))
                            Box(
                                modifier = Modifier.width(66.dp).height(46.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF111417)).border(1.2.dp, Color(0xFF394147), RoundedCornerShape(4.dp)).padding(5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("-${String.format("%.1f", abs(grDb))} dB", fontFamily = JetBrainsMonoFont, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, color = Color(0xFFFF5252))
                                    Canvas(modifier = Modifier.fillMaxWidth().height(7.dp)) {
                                        val frac = (abs(grDb) / 18f).coerceIn(0f, 1f)
                                        drawRect(Color(0xFF2B1C1C), Offset.Zero, size)
                                        drawRect(Color(0xFFFF5252), Offset(size.width * (1f - frac), 0f), Size(size.width * frac, size.height))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 7. FRUITY LIMITER — Full-Top Oscilloscope + Olive-Teal Tabbed Bottom Deck
// ============================================================================
@Composable
fun FruityLimiterFaceplate(
    title: String = "Fruity Limiter",
    enabled: Boolean,
    gainDb: Float,
    ceilingDb: Float,
    releaseMs: Float,
    grDb: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onGain: (Float) -> Unit,
    onCeiling: (Float) -> Unit,
    onRelease: (Float) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    val green = Color(0xFF77D94C)
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = title,
            brandSubtitle = "LIMIT / COMP / SAT",
            presets = listOf(
                EmeraldPresetItem("Master -0.3", "Loud & Clean"),
                EmeraldPresetItem("Streaming -1.0", "Safe Peak"),
                EmeraldPresetItem("Club Push", "Hot Loudness")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { onGain(4f); onCeiling(-0.3f); onRelease(110f) }
                    1 -> { onGain(2.5f); onCeiling(-1.0f); onRelease(150f) }
                    else -> { onGain(8.5f); onCeiling(-0.2f); onRelease(65f) }
                }
            },
            modifier = Modifier.width(96.dp)
        )

        FlWrapperFrame(
            pluginName = title,
            badge = "TRUE PEAK",
            chassisTop = Color(0xFF33423D),
            chassisBot = Color(0xFF1F2825),
            borderColor = Color(0xFF5A736A),
            accent = green,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            titleBarColor = Color(0xFF1A2220),
            headerControls = {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    listOf("LIMIT", "COMP", "SAT").forEachIndexed { idx, lbl ->
                        FlChipButton(lbl, tab == idx, if (idx == 0) green else if (idx == 1) Color(0xFF3AC4E8) else Color(0xFFFF8F2B)) { tab = idx }
                    }
                }
            },
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(4.dp)).background(Color(0xFF0D1110)).border(1.dp, Color(0xFF4B615A), RoundedCornerShape(4.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                    val w = size.width; val h = size.height
                    for (r in 1..3) drawLine(Color(0xFF202B27), Offset(0f, r * h / 4f), Offset(w, r * h / 4f), 1f)
                    val cols = 58
                    for (i in 0 until cols) {
                        val t = i / cols.toFloat()
                        val env = ((0.18f + 0.62f * abs(sin(t * 15f + outLevel * 7f))) * (0.4f + outLevel * 0.7f)).coerceIn(0.04f, 0.96f)
                        drawLine(Color(0xFF39C5E8).copy(alpha = 0.5f), Offset(t * w, h), Offset(t * w, h * (1f - env)), 2.5.dp.toPx())
                    }
                    val ceilY = h * (0.08f + ((-ceilingDb).coerceIn(0f, 18f) / 18f) * 0.65f)
                    drawLine(green, Offset(0f, ceilY), Offset(w, ceilY), 2.2.dp.toPx())
                    val grPath = Path().apply {
                        for (i in 0..36) {
                            val t = i / 36f
                            val dip = (abs(grDb).coerceIn(0f, 12f) / 12f) * abs(sin(t * 10f))
                            val pt = Offset(t * w, ceilY + dip * h * 0.4f)
                            if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                        }
                    }
                    drawPath(grPath, Color(0xFFFF8F2B), style = Stroke(2.dp.toPx()))
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FlSectionBox("LOUDNESS", Color(0xFF3AC4E8), Modifier.weight(1f), Color(0xFF1A2220), Color(0xFF4A5F58)) {
                    FlBevelKnob("GAIN", gainDb, 0f..18f, onGain, "+${String.format("%.1f", gainDb)}", Color(0xFF3AC4E8), FlKnobStyle.DARK, 3f, 40.dp)
                }
                FlSectionBox("LIMITER", green, Modifier.weight(1.6f), Color(0xFF1A2220), Color(0xFF4A5F58)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        FlBevelKnob("CEIL", ceilingDb, -12f..0f, onCeiling, "${String.format("%.1f", ceilingDb)}dB", green, FlKnobStyle.GREEN, -0.3f, 40.dp)
                        FlBevelKnob("REL", releaseMs, 10f..500f, onRelease, "${releaseMs.toInt()}ms", Color(0xFFFF8F2B), FlKnobStyle.ORANGE, 120f, 40.dp)
                    }
                }
            }
        }
    }
}

// ============================================================================
// 8. MAXIMUS — Indigo-Charcoal 4-Tab Mastering Console + Transfer Graph
// ============================================================================
@Composable
fun MaximusFaceplate(
    enabled: Boolean,
    lowThresh: Float,
    midThresh: Float,
    highThresh: Float,
    ratio: Float,
    midGainDb: Float,
    grTriple: Triple<Float, Float, Float>,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onBandThresh: (Int, Float) -> Unit,
    onRatio: (Float) -> Unit,
    onGain: (Float) -> Unit
) {
    var bandTab by remember { mutableIntStateOf(1) } // 0=LOW,1=MID,2=HIGH,3=MASTER
    val cols = listOf(Color(0xFFFF8F2B), Color(0xFF77D94C), Color(0xFF3AC4E8), Color(0xFFB17BFF))
    val activeCol = cols[bandTab]
    val curThresh = when (bandTab) { 0 -> lowThresh; 1 -> midThresh; else -> highThresh }

    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = "Maximus",
            brandSubtitle = "3-BAND MASTERING",
            presets = listOf(
                EmeraldPresetItem("Clear Master", "Balanced Punch"),
                EmeraldPresetItem("Loud Club", "Deep Low + Crisp"),
                EmeraldPresetItem("Warm Vocal Bus", "Gentle Glue")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { onBandThresh(0, -16f); onBandThresh(1, -18f); onBandThresh(2, -20f); onRatio(3f) }
                    1 -> { onBandThresh(0, -22f); onBandThresh(1, -24f); onBandThresh(2, -24f); onRatio(5.5f) }
                    else -> { onBandThresh(0, -14f); onBandThresh(1, -16f); onBandThresh(2, -18f); onRatio(2.2f) }
                }
            },
            modifier = Modifier.width(96.dp)
        )

        FlWrapperFrame(
            pluginName = "Maximus",
            badge = "MULTIBAND",
            chassisTop = Color(0xFF2F3447),
            chassisBot = Color(0xFF1D202C),
            borderColor = Color(0xFF565F80),
            accent = activeCol,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            titleBarColor = Color(0xFF171A24),
            modifier = Modifier.weight(1f)
        ) {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                // Left 4 vertical band selector tabs
                Column(modifier = Modifier.width(56.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("LOW", "MID", "HIGH", "MSTR").forEachIndexed { idx, lbl ->
                        val active = bandTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f).fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (active) cols[idx].copy(alpha = 0.25f) else Color(0xFF171A24))
                                .border(1.dp, if (active) cols[idx] else Color(0xFF3E455C), RoundedCornerShape(4.dp))
                                .clickable { bandTab = idx },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(lbl, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = if (active) cols[idx] else Color(0xFF8E97B0))
                        }
                    }
                }
                // Center transfer curve graph
                Box(modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(Color(0xFF0E1017)).border(1.dp, activeCol.copy(alpha = 0.55f), RoundedCornerShape(4.dp))) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                        val w = size.width; val h = size.height
                        for (g in 1..3) { drawLine(Color(0xFF232838), Offset(g * w / 4, 0f), Offset(g * w / 4, h), 1f); drawLine(Color(0xFF232838), Offset(0f, g * h / 4), Offset(w, g * h / 4), 1f) }
                        drawLine(Color(0xFF3A4259), Offset(0f, h), Offset(w, 0f), 1.2f)
                        val tn = ((curThresh + 48f) / 48f).coerceIn(0.1f, 0.9f)
                        val kx = tn * w; val ky = h * (1f - tn)
                        val endY = (ky - (w - kx) * (1f / ratio.coerceAtLeast(1f)) * (h / w)).coerceIn(0f, h)
                        val path = Path().apply { moveTo(0f, h); lineTo(kx, ky); lineTo(w, endY) }
                        drawPath(path, activeCol, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
                        drawCircle(Color.White, 5.dp.toPx(), Offset(kx, ky))
                    }
                }
                // Right knob column
                Column(modifier = Modifier.width(82.dp).fillMaxHeight(), verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally) {
                    FlBevelKnob("THRESH", curThresh, -48f..0f, { onBandThresh(bandTab.coerceAtMost(2), it) }, "${curThresh.toInt()}dB", activeCol, FlKnobStyle.PURPLE, -18f, 38.dp)
                    FlBevelKnob("RATIO", ratio, 1f..10f, onRatio, "${String.format("%.1f", ratio)}:1", activeCol, FlKnobStyle.DARK, 3f, 38.dp)
                    FlBevelKnob("POST", midGainDb, -6f..12f, onGain, String.format("%+.1f", midGainDb), Color(0xFF77D94C), FlKnobStyle.DARK, 0f, 38.dp)
                }
            }
        }
    }
}

// ============================================================================
// 9. FRUITY SOFT CLIPPER — Compact Teal Box, 2 Giant Knobs (THRESH / POST)
// ============================================================================
@Composable
fun FruitySoftClipperFaceplate(
    enabled: Boolean,
    thresholdDb: Float,
    ceilingDb: Float,
    outLevel: Float,
    onToggleEnabled: () -> Unit,
    onThreshold: (Float) -> Unit,
    onCeiling: (Float) -> Unit
) {
    val teal = Color(0xFF42D9C8)
    val amber = Color(0xFFFFA73B)
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF252A2F))) {
        EmeraldPluginSidebar(
            brandTitle = "Soft Clipper",
            brandSubtitle = "ANALOG CEILING",
            presets = listOf(
                EmeraldPresetItem("Warm Clip", "-3 dB soft"),
                EmeraldPresetItem("Trap Knock", "-6 dB hard"),
                EmeraldPresetItem("Gentle Safe", "-1 dB clean")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { i ->
                when (i) {
                    0 -> { onThreshold(-3f); onCeiling(-0.3f) }
                    1 -> { onThreshold(-6f); onCeiling(-0.1f) }
                    else -> { onThreshold(-1f); onCeiling(-0.5f) }
                }
            },
            modifier = Modifier.width(96.dp)
        )
        FlWrapperFrame(
            pluginName = "Fruity Soft Clipper",
            badge = "2-KNOB",
            chassisTop = Color(0xFF334247),
            chassisBot = Color(0xFF1F282C),
            borderColor = Color(0xFF56707A),
            accent = teal,
            enabled = enabled,
            outLevel = outLevel,
            onToggleEnabled = onToggleEnabled,
            modifier = Modifier.weight(1f)
        ) {
            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                FlBevelKnob("THRESH", thresholdDb, -18f..0f, onThreshold, "${String.format("%.1f", thresholdDb)} dB", amber, FlKnobStyle.ORANGE, -3f, 66.dp, lcdReadout = true)
                Box(modifier = Modifier.width(136.dp).height(106.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF111619)).border(1.2.dp, Color(0xFF476069), RoundedCornerShape(6.dp))) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                        val w = size.width; val h = size.height
                        drawLine(Color(0xFF283439), Offset(0f, h), Offset(w, 0f), 1.2f)
                        val p = Path().apply {
                            val knee = ((-thresholdDb).coerceIn(0f, 18f) / 18f)
                            for (i in 0..40) {
                                val x = i / 40f
                                val y = tanh((x * (1f + knee * 2.8f)).toDouble()).toFloat()
                                val pt = Offset(x * w, h * (1f - y.coerceIn(0f, 1f)))
                                if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                            }
                        }
                        drawPath(p, teal, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                    }
                }
                FlBevelKnob("POST", ceilingDb, -12f..0f, onCeiling, "${String.format("%.1f", ceilingDb)} dB", teal, FlKnobStyle.BLUE, -0.3f, 66.dp, lcdReadout = true)
            }
        }
    }
}
