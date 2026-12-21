package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.theme.*
import kotlin.math.*

/**
 * FL Studio Fruity Parametric EQ 2 style interactive 7-band graph with draggable colored nodes
 * and live composite biquad frequency response curve.
 */
@Composable
fun Peq2InteractiveGraph(
    bands: List<EqBand>,
    selectedBand: Int,
    onSelectBand: (Int) -> Unit,
    onBandChange: (Int, EqBand) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentBands by rememberUpdatedState(bands)
    val currentOnChange by rememberUpdatedState(onBandChange)
    val currentOnSelect by rememberUpdatedState(onSelectBand)
    var draggingIdx by remember { mutableStateOf(-1) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(LcdScreenBg)
            .border(1.dp, BevelBorder, RoundedCornerShape(8.dp))
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { pos ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        var best = -1
                        var bestDist = 72f
                        currentBands.forEachIndexed { idx, band ->
                            val bx = DspMath.freqToNorm(band.freqHz) * w
                            val by = ((18f - band.gainDb) / 36f) * h
                            val d = hypot(pos.x - bx, pos.y - by)
                            if (d < bestDist) {
                                bestDist = d
                                best = idx
                            }
                        }
                        if (best >= 0) {
                            draggingIdx = best
                            currentOnSelect(best)
                        }
                    },
                    onDragEnd = { draggingIdx = -1 },
                    onDragCancel = { draggingIdx = -1 },
                    onDrag = { change, _ ->
                        val idx = draggingIdx
                        if (idx in currentBands.indices) {
                            change.consume()
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val nx = (change.position.x / w).coerceIn(0f, 1f)
                            val ny = (change.position.y / h).coerceIn(0f, 1f)
                            val newFreq = DspMath.normToFreq(nx)
                            val newGain = (18f - ny * 36f).coerceIn(-18f, 18f)
                            currentOnChange(idx, currentBands[idx].copy(freqHz = newFreq, gainDb = newGain))
                        }
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Frequency grid lines
            val freqMarks = listOf(50f, 100f, 200f, 500f, 1000f, 2000f, 5000f, 10000f)
            for (f in freqMarks) {
                val x = DspMath.freqToNorm(f) * w
                drawLine(GridLineMinor, Offset(x, 0f), Offset(x, h), 1.dp.toPx())
            }
            // dB horizontal lines
            for (db in listOf(-12f, -6f, 0f, 6f, 12f)) {
                val y = ((18f - db) / 36f) * h
                drawLine(
                    if (db == 0f) BevelBorder else GridLineMinor,
                    Offset(0f, y),
                    Offset(w, y),
                    if (db == 0f) 1.5.dp.toPx() else 1.dp.toPx()
                )
            }

            // Composite EQ magnitude response curve
            val steps = 72
            val linePath = Path()
            val fillPath = Path()
            val midY = h * 0.5f
            fillPath.moveTo(0f, midY)
            for (s in 0..steps) {
                val nx = s.toFloat() / steps
                val freq = DspMath.normToFreq(nx)
                val db = DspMath.evalBandsMagnitudeDb(bands, freq)
                val x = nx * w
                val y = ((18f - db.coerceIn(-18f, 18f)) / 36f) * h
                if (s == 0) linePath.moveTo(x, y) else linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            fillPath.lineTo(w, midY)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(AccentViolet.copy(alpha = 0.28f), AccentCyan.copy(alpha = 0.06f))
                )
            )
            drawPath(
                path = linePath,
                color = AccentCyan,
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )

            // 7 colored draggable nodes
            bands.forEachIndexed { idx, band ->
                val bx = DspMath.freqToNorm(band.freqHz) * w
                val by = ((18f - band.gainDb.coerceIn(-18f, 18f)) / 36f) * h
                val nodeColor = PEQ2_BAND_COLORS[idx % PEQ2_BAND_COLORS.size]
                val isSel = idx == selectedBand
                if (isSel) {
                    drawCircle(nodeColor.copy(alpha = 0.28f), radius = 16.dp.toPx(), center = Offset(bx, by))
                }
                drawCircle(ChassisDeep, radius = 9.dp.toPx(), center = Offset(bx, by))
                drawCircle(nodeColor, radius = 7.5.dp.toPx(), center = Offset(bx, by))
                drawCircle(Color.White.copy(alpha = if (isSel) 0.9f else 0.35f), radius = 9.dp.toPx(), center = Offset(bx, by), style = Stroke(1.5.dp.toPx()))
            }
        }
        // Subtle frequency legend
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("50", "200", "1k", "5k", "12k").forEach { lbl ->
                Text(lbl, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
        }
    }
}

/**
 * Live Frequency Response Curve for 4-Band EQ, Tune EQ, Dynamic EQ, and Master EQ.
 */
@Composable
fun EqCurveDisplay(
    bands: List<EqBand>,
    accentColor: Color = AccentCyan,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(LcdScreenBg)
            .border(1.dp, BevelBorder, RoundedCornerShape(8.dp))
    ) {
        val w = size.width
        val h = size.height
        for (f in listOf(60f, 250f, 1000f, 4000f, 12000f)) {
            val x = DspMath.freqToNorm(f) * w
            drawLine(GridLineMinor, Offset(x, 0f), Offset(x, h), 1.dp.toPx())
        }
        drawLine(BevelBorder, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), 1.dp.toPx())

        val steps = 64
        val linePath = Path()
        val fillPath = Path()
        fillPath.moveTo(0f, h * 0.5f)
        for (s in 0..steps) {
            val nx = s.toFloat() / steps
            val freq = DspMath.normToFreq(nx)
            val db = DspMath.evalBandsMagnitudeDb(bands, freq).coerceIn(-16f, 16f)
            val x = nx * w
            val y = ((16f - db) / 32f) * h
            if (s == 0) linePath.moveTo(x, y) else linePath.lineTo(x, y)
            fillPath.lineTo(x, y)
        }
        fillPath.lineTo(w, h * 0.5f)
        fillPath.close()

        drawPath(fillPath, accentColor.copy(alpha = 0.22f))
        drawPath(linePath, accentColor, style = Stroke(width = 2.dp.toPx()))
    }
}

/**
 * Compressor Transfer Curve Visualizer (Input dB -> Output dB) with live GR indicator bar.
 */
@Composable
fun CompressorCurveGraph(
    thresholdDb: Float,
    ratio: Float,
    kneeDb: Float,
    makeupDb: Float,
    liveGrDb: Float,
    accentColor: Color = AccentAmber,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(8.dp))
                .background(LcdScreenBg)
                .border(1.dp, BevelBorder, RoundedCornerShape(8.dp))
        ) {
            val w = size.width
            val h = size.height
            val pad = 8.dp.toPx()
            val gw = w - pad * 2
            val gh = h - pad * 2

            // Grid & unity diagonal
            for (step in 1..3) {
                val p = step / 4f
                drawLine(GridLineMinor, Offset(pad + gw * p, pad), Offset(pad + gw * p, pad + gh), 1.dp.toPx())
                drawLine(GridLineMinor, Offset(pad, pad + gh * p), Offset(pad + gw, pad + gh * p), 1.dp.toPx())
            }
            drawLine(TextMuted.copy(alpha = 0.4f), Offset(pad, pad + gh), Offset(pad + gw, pad), 1.dp.toPx())

            // Transfer curve (-60..0 dB)
            val path = Path()
            for (i in 0..40) {
                val inDb = -60f + (i / 40f) * 60f
                val outDb = DspMath.evalCompressorOutputDb(inDb, thresholdDb, ratio, kneeDb, makeupDb)
                val x = pad + ((inDb + 60f) / 60f) * gw
                val y = pad + (1f - ((outDb + 60f) / 60f).coerceIn(0f, 1f)) * gh
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, accentColor, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))

            // Threshold marker dot
            val tx = pad + ((thresholdDb + 60f) / 60f) * gw
            val ty = pad + (1f - ((DspMath.evalCompressorOutputDb(thresholdDb, thresholdDb, ratio, kneeDb, makeupDb) + 60f) / 60f).coerceIn(0f, 1f)) * gh
            drawCircle(AccentCyan, radius = 4.5.dp.toPx(), center = Offset(tx, ty))
        }

        // Vertical GR meter column
        Column(
            modifier = Modifier
                .width(34.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("GR", style = MaterialTheme.typography.labelSmall, color = AccentAmber)
            Spacer(Modifier.height(2.dp))
            VerticalLedMeter(
                level = (abs(liveGrDb) / 18f).coerceIn(0f, 1f),
                segments = 14,
                modifier = Modifier
                    .width(16.dp)
                    .weight(1f)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                String.format("%.1f", liveGrDb),
                style = MaterialTheme.typography.labelSmall,
                color = if (liveGrDb < -0.5f) AccentAmber else TextMuted
            )
        }
    }
}

/**
 * Interactive 12-Note Piano Scale Roll for GRAND TUNE (highlights active scale notes & live detected pitch).
 */
@Composable
fun PianoScaleRoll(
    rootNote: Int,
    enabledNotes: Set<Int>,
    detectedNote: Int,
    onToggleNote: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isBlack = remember { listOf(false, true, false, true, false, false, true, false, true, false, true, false) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(62.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(LcdScreenBg)
            .border(1.dp, BevelBorder, RoundedCornerShape(8.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        for (i in 0 until 12) {
            val relNote = (i - rootNote + 12) % 12
            val active = enabledNotes.contains(relNote)
            val isDetected = detectedNote == i
            val bg = when {
                isDetected -> AccentGreen
                active && isBlack[i] -> AccentCyan.copy(alpha = 0.78f)
                active -> AccentCyan
                isBlack[i] -> Color(0xFF141B22)
                else -> Color(0xFF283440)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(bg)
                    .border(
                        width = if (i == rootNote) 1.5.dp else 0.5.dp,
                        color = if (i == rootNote) AccentAmber else BevelBorder,
                        shape = RoundedCornerShape(4.dp)
                    )
                    .clickable { onToggleNote(relNote) },
                contentAlignment = Alignment.BottomCenter
            ) {
                Text(
                    text = NOTE_NAMES[i],
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 8.5.sp,
                    color = if (active || isDetected) ChassisDeep else TextSecondary,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
        }
    }
}
