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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.theme.*
import kotlin.math.*

/**
 * Audio Evolution / ToneBoosters EQUALIZER (Image 4 top-right):
 * Dark grid, subtle live spectrum fill, crisp white/blue curve, draggable blue nodes.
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
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF1A1A1A))
            .border(1.dp, Color(0xFF3E3E3E), RoundedCornerShape(4.dp))
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { pos ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        var best = -1; var bestDist = 72f
                        currentBands.forEachIndexed { idx, band ->
                            val bx = DspMath.freqToNorm(band.freqHz) * w
                            val by = ((18f - band.gainDb) / 36f) * h
                            val d = hypot(pos.x - bx, pos.y - by)
                            if (d < bestDist) { bestDist = d; best = idx }
                        }
                        if (best >= 0) { draggingIdx = best; currentOnSelect(best) }
                    },
                    onDragEnd = { draggingIdx = -1 },
                    onDragCancel = { draggingIdx = -1 },
                    onDrag = { change, _ ->
                        val idx = draggingIdx
                        if (idx in currentBands.indices) {
                            change.consume()
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val newFreq = DspMath.normToFreq((change.position.x / w).coerceIn(0f, 1f))
                            val newGain = (18f - (change.position.y / h).coerceIn(0f, 1f) * 36f).coerceIn(-18f, 18f)
                            currentOnChange(idx, currentBands[idx].copy(freqHz = newFreq, gainDb = newGain))
                        }
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            for (f in listOf(50f, 100f, 200f, 500f, 1000f, 2000f, 5000f, 10000f)) {
                val x = DspMath.freqToNorm(f) * w
                drawLine(Color(0xFF282828), Offset(x, 0f), Offset(x, h), 1.dp.toPx())
            }
            for (db in listOf(-12f, -6f, 0f, 6f, 12f)) {
                val y = ((18f - db) / 36f) * h
                drawLine(if (db == 0f) Color(0xFF4A4A4A) else Color(0xFF282828), Offset(0f, y), Offset(w, y), 1.dp.toPx())
            }

            // Subtle blue-gray curve shading & crisp white line matching Image 4 EQUALIZER
            val steps = 72
            val linePath = Path(); val fillPath = Path()
            val midY = h * 0.5f
            fillPath.moveTo(0f, midY)
            for (s in 0..steps) {
                val nx = s.toFloat() / steps
                val db = DspMath.evalBandsMagnitudeDb(bands, DspMath.normToFreq(nx)).coerceIn(-18f, 18f)
                val x = nx * w; val y = ((18f - db) / 36f) * h
                if (s == 0) linePath.moveTo(x, y) else linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            fillPath.lineTo(w, midY); fillPath.close()
            drawPath(fillPath, Color(0xFF3B82F6).copy(alpha = 0.25f))
            drawPath(linePath, Color.White, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))

            // Draggable blue circular nodes
            bands.forEachIndexed { idx, band ->
                val bx = DspMath.freqToNorm(band.freqHz) * w
                val by = ((18f - band.gainDb.coerceIn(-18f, 18f)) / 36f) * h
                val isSel = idx == selectedBand
                if (isSel) drawCircle(AccentCyan.copy(alpha = 0.35f), radius = 14.dp.toPx(), center = Offset(bx, by))
                drawCircle(AccentCyan, radius = 6.5.dp.toPx(), center = Offset(bx, by))
                drawCircle(Color.White, radius = 6.5.dp.toPx(), center = Offset(bx, by), style = Stroke(1.3.dp.toPx()))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(horizontal = 6.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("50", "100", "200", "500", "1k", "2k", "5k", "10k", "20k").forEach {
                Text(it, style = MaterialTheme.typography.labelSmall, fontSize = 8.sp, color = TextMuted)
            }
        }
    }
}

/**
 * Audio Evolution / ToneBoosters COMPRESSOR (Image 4 top-left):
 * Left transfer curve + right scrolling amber gain-reduction trace + side vertical meter!
 */
@Composable
fun CompressorCurveGraph(
    thresholdDb: Float,
    ratio: Float,
    kneeDb: Float,
    makeupDb: Float,
    liveGrDb: Float,
    grHistory: FloatArray = FloatArray(0),
    accentColor: Color = AccentAmber,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        // Left: Transfer curve
        Canvas(
            modifier = Modifier
                .weight(0.38f)
                .fillMaxHeight()
                .background(Color(0xFF1A1A1A))
                .border(1.dp, Color(0xFF3E3E3E))
        ) {
            val w = size.width; val h = size.height
            val pad = 6.dp.toPx()
            val gw = w - pad * 2; val gh = h - pad * 2
            for (i in 1..3) {
                val p = i / 4f
                drawLine(Color(0xFF2B2B2B), Offset(pad + gw * p, pad), Offset(pad + gw * p, pad + gh), 1.dp.toPx())
                drawLine(Color(0xFF2B2B2B), Offset(pad, pad + gh * p), Offset(pad + gw, pad + gh * p), 1.dp.toPx())
            }
            val path = Path()
            for (i in 0..36) {
                val inDb = -60f + (i / 36f) * 60f
                val outDb = DspMath.evalCompressorOutputDb(inDb, thresholdDb, ratio, kneeDb, makeupDb)
                val x = pad + ((inDb + 60f) / 60f) * gw
                val y = pad + (1f - ((outDb + 60f) / 60f).coerceIn(0f, 1f)) * gh
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, accentColor, style = Stroke(width = 2.dp.toPx()))
        }

        // Center: Scrolling live GR trace (matching Image 4!)
        Canvas(
            modifier = Modifier
                .weight(0.55f)
                .fillMaxHeight()
                .background(Color(0xFF141414))
                .border(1.dp, Color(0xFF3E3E3E))
        ) {
            val w = size.width; val h = size.height
            for (i in 1..3) {
                val y = (i / 4f) * h
                drawLine(Color(0xFF262626), Offset(0f, y), Offset(w, y), 1.dp.toPx())
            }
            if (grHistory.isNotEmpty()) {
                val path = Path()
                val fill = Path()
                fill.moveTo(0f, 0f)
                val step = w / (grHistory.size - 1).coerceAtLeast(1)
                grHistory.forEachIndexed { idx, gr ->
                    val x = idx * step
                    val y = (abs(gr).coerceIn(0f, 20f) / 20f) * h * 0.9f
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    fill.lineTo(x, y)
                }
                fill.lineTo(w, 0f); fill.close()
                drawPath(fill, accentColor.copy(alpha = 0.25f))
                drawPath(path, accentColor, style = Stroke(width = 1.8.dp.toPx()))
            }
        }

        // Right: GR vertical bar
        Column(modifier = Modifier.width(28.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            VerticalLedMeter(level = (abs(liveGrDb) / 18f).coerceIn(0f, 1f), segments = 14, modifier = Modifier.width(14.dp).weight(1f))
            Text(String.format("%.1f", liveGrDb), style = MaterialTheme.typography.labelSmall, fontSize = 8.sp, color = accentColor)
        }
    }
}

@Composable
fun EqCurveDisplay(
    bands: List<EqBand>,
    accentColor: Color = AccentAmber,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF1A1A1A))
            .border(1.dp, Color(0xFF3E3E3E), RoundedCornerShape(4.dp))
    ) {
        val w = size.width; val h = size.height
        for (f in listOf(60f, 250f, 1000f, 4000f, 12000f)) {
            drawLine(Color(0xFF282828), Offset(DspMath.freqToNorm(f) * w, 0f), Offset(DspMath.freqToNorm(f) * w, h), 1.dp.toPx())
        }
        drawLine(Color(0xFF474747), Offset(0f, h * 0.5f), Offset(w, h * 0.5f), 1.dp.toPx())
        val linePath = Path(); val fillPath = Path()
        fillPath.moveTo(0f, h * 0.5f)
        for (s in 0..64) {
            val nx = s / 64f
            val db = DspMath.evalBandsMagnitudeDb(bands, DspMath.normToFreq(nx)).coerceIn(-16f, 16f)
            val x = nx * w; val y = ((16f - db) / 32f) * h
            if (s == 0) linePath.moveTo(x, y) else linePath.lineTo(x, y)
            fillPath.lineTo(x, y)
        }
        fillPath.lineTo(w, h * 0.5f); fillPath.close()
        drawPath(fillPath, accentColor.copy(alpha = 0.22f))
        drawPath(linePath, accentColor, style = Stroke(width = 2.dp.toPx()))
    }
}

/**
 * Symmetrical glowing vertical amber bar pitch meter matching Image 3 (VOCAL TUNE PRO center!).
 */
@Composable
fun VocalTuneMeterBars(
    detectedNote: Int,
    detectedHz: Float,
    rootNote: Int,
    scale: MusicalScale,
    modifier: Modifier = Modifier
) {
    val barCount = 21
    val center = barCount / 2
    val noteName = if (detectedNote in 0..11) NOTE_NAMES[detectedNote] else NOTE_NAMES[rootNote]
    val activeIdx = if (detectedNote in 0..11) ((detectedNote - rootNote + 12) % 12) else 0

    Column(
        modifier = modifier
            .background(Color(0xFF1C1E22))
            .border(1.dp, Color(0xFF3E3E3E))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
            val gap = 4.dp.toPx()
            val bw = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
            val cy = size.height / 2f
            for (i in 0 until barCount) {
                val dist = abs(i - center).toFloat() / center
                val barH = (size.height * (0.14f + dist * 0.78f)).coerceAtLeast(4f)
                val x = i * (bw + gap)
                val highlight = (detectedNote >= 0) && abs(i - (center + ((activeIdx - 6) * 0.9f).toInt())) <= 1
                drawRoundRect(
                    color = if (highlight) AccentGreen else AccentAmber.copy(alpha = 0.45f + dist * 0.45f),
                    topLeft = Offset(x, cy - barH / 2f),
                    size = Size(bw, barH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx())
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (detectedHz > 0f) "$noteName  (${detectedHz.toInt()} Hz)" else "$noteName  •  ${scale.label}",
            style = MaterialTheme.typography.titleMedium,
            color = if (detectedNote >= 0) AccentGreen else AccentAmber,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Large 12-note Piano Keyboard matching Image 3 bottom (`C C# D D# E F F# G G# A A# B`).
 */
@Composable
fun PianoScaleRoll(
    rootNote: Int,
    enabledNotes: Set<Int>,
    detectedNote: Int,
    onToggleNote: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .background(Color(0xFF141414))
            .border(1.dp, Color(0xFF3E3E3E))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        for (i in 0 until 12) {
            val relNote = (i - rootNote + 12) % 12
            val active = enabledNotes.contains(relNote)
            val isDetected = detectedNote == i
            val bg = when {
                isDetected -> AccentGreen
                active -> Color(0xFFCFD4D9)
                else -> Color(0xFF1A1A1A)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(bg)
                    .border(
                        width = if (i == rootNote) 1.5.dp else 1.dp,
                        color = when {
                            isDetected -> AccentGreen
                            i == rootNote -> AccentAmber
                            !active -> AccentAmber.copy(alpha = 0.55f)
                            else -> Color(0xFF555555)
                        },
                        shape = RoundedCornerShape(3.dp)
                    )
                    .clickable { onToggleNote(relNote) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = NOTE_NAMES[i],
                    style = MaterialTheme.typography.titleSmall,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        isDetected -> ChassisDeep
                        active -> Color(0xFF181818)
                        else -> AccentAmber
                    }
                )
            }
        }
    }
}
