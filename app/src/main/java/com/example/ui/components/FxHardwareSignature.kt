package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.audio.FxType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Adds an iconic beveled hardware rack bezel with top specular sheen, recessed inner groove,
 * subtle brushed-metal horizontal grain, and four machined corner rack screws — unifying every
 * effect into the exact CLA-2A / H-Delay / CLA Effects studio hardware family.
 */
fun Modifier.hardwareRackBezel(
    accentColor: Color = Color(0xFFE0B252),
    cornerRadius: Dp = 10.dp
): Modifier = this.drawWithContent {
    drawContent()
    val r = cornerRadius.toPx()
    val strokeW = 1.6.dp.toPx()
    val w = size.width
    val h = size.height

    // Subtle horizontal brushed-metal micro-grain
    var y = 3.dp.toPx()
    val step = 5.dp.toPx()
    while (y < h - 3.dp.toPx()) {
        drawLine(
            color = Color.White.copy(alpha = 0.018f),
            start = Offset(r * 0.5f, y),
            end = Offset(w - r * 0.5f, y),
            strokeWidth = 0.7f
        )
        y += step
    }

    // Soft top glossy specular band
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.09f), Color.Transparent),
            startY = 0f,
            endY = h * 0.24f
        ),
        cornerRadius = CornerRadius(r, r),
        size = Size(w, h * 0.24f)
    )

    // Outer metallic champagne-gold / accent bevel rim
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFFFFF0C0).copy(alpha = 0.85f),
                accentColor.copy(alpha = 0.65f),
                Color(0xFF4A3B1B).copy(alpha = 0.8f),
                Color(0xFFE8C16A).copy(alpha = 0.85f)
            )
        ),
        cornerRadius = CornerRadius(r, r),
        style = Stroke(width = strokeW)
    )

    // Inner dark recessed bezel groove
    val inset = 2.6.dp.toPx()
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.38f),
        topLeft = Offset(inset, inset),
        size = Size((w - inset * 2f).coerceAtLeast(0f), (h - inset * 2f).coerceAtLeast(0f)),
        cornerRadius = CornerRadius((r - inset).coerceAtLeast(2f), (r - inset).coerceAtLeast(2f)),
        style = Stroke(width = 1.dp.toPx())
    )

    // Four machined rack corner screws
    val screwOffset = 9.dp.toPx()
    val screwRadius = 3.2.dp.toPx()
    val corners = listOf(
        Offset(screwOffset, screwOffset),
        Offset(w - screwOffset, screwOffset),
        Offset(screwOffset, h - screwOffset),
        Offset(w - screwOffset, h - screwOffset)
    )
    corners.forEachIndexed { idx, c ->
        drawCircle(
            color = Color.Black.copy(alpha = 0.55f),
            radius = screwRadius + 0.8f,
            center = Offset(c.x, c.y + 0.7f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFEDEFF2), Color(0xFF8A9199), Color(0xFF3E444C)),
                center = Offset(c.x - screwRadius * 0.3f, c.y - screwRadius * 0.3f),
                radius = screwRadius * 1.4f
            ),
            radius = screwRadius,
            center = c
        )
        // Diagonal screw slot rotated slightly per corner for realism
        val angle = (0.35 + idx * 0.55).toFloat()
        val dx = cos(angle) * screwRadius * 0.68f
        val dy = sin(angle) * screwRadius * 0.68f
        drawLine(
            color = Color(0xFF23272D),
            start = Offset(c.x - dx, c.y - dy),
            end = Offset(c.x + dx, c.y + dy),
            strokeWidth = 1.1.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

/**
 * Draws a subtle, unmistakable engraved-hardware signature schematic unique to each effect
 * so anyone glancing at the faceplate instantly recognizes whether it's a Reverb, Delay,
 * Compressor, EQ, Pitch/Vocal, Chorus/Mod, Drive/Amp, Filter, Stereo, or Specialty unit.
 */
@Composable
fun FxSignatureGlyphBackdrop(
    fxType: FxType,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val tint = fxType.accentColor.copy(alpha = 0.13f)
        val tintSoft = fxType.accentColor.copy(alpha = 0.065f)

        when (fxType) {
            FxType.GRAND_REVERB,
            FxType.GRAND_REEVERB,
            FxType.STEREO_REVERB,
            FxType.REEVERB_2,
            FxType.DE_REVERB -> drawReverbSignature(w, h, tint, tintSoft)

            FxType.GRAND_DELAY,
            FxType.H_DELAY,
            FxType.PING_PONG_DELAY,
            FxType.STEALTH_DELAY -> drawDelaySignature(w, h, tint, tintSoft)

            FxType.GRAND_COMPRESSOR,
            FxType.COMPRESSOR,
            FxType.MULTIBAND_COMP,
            FxType.GRAND_LIMITER,
            FxType.LIMITER,
            FxType.VOCAL_LEVELER,
            FxType.ONE_KNOB_PUNCHY,
            FxType.ONE_KNOB_LOUDER,
            FxType.ONE_KNOB_PUMPER,
            FxType.FL_SOUNDGOODIZER,
            FxType.FL_GROSS_BEAT,
            FxType.FL_TRANSIENT -> drawDynamicsSignature(w, h, tint, tintSoft)

            FxType.GRAND_EQ,
            FxType.EQ_3BAND,
            FxType.EQ_4BAND,
            FxType.PEQ_2,
            FxType.DYNAMIC_EQ,
            FxType.TUNE_EQ,
            FxType.ONE_KNOB_BRIGHTER,
            FxType.FL_BASS_BOOST,
            FxType.FL_FREQ_SPLITTER -> drawEqSignature(w, h, tint, tintSoft)

            FxType.GRAND_SATURATOR,
            FxType.SATURATOR,
            FxType.GUITAR_AMP,
            FxType.ONE_KNOB_DRIVER,
            FxType.VINTAGE_LOFI,
            FxType.FL_SQUEEZE,
            FxType.FL_EFFECTOR -> drawDriveSignature(w, h, tint, tintSoft)

            FxType.GRAND_CHORUS,
            FxType.CHORUS,
            FxType.CHORUS_ENSEMBLE,
            FxType.FLANGER,
            FxType.PHASER,
            FxType.TREMOLO,
            FxType.FL_PANOMATIC -> drawModulationSignature(w, h, tint, tintSoft)

            FxType.TELEPHONE -> drawTelephoneSignature(w, h, tint, tintSoft)

            FxType.UNDERWATER -> drawUnderwaterSignature(w, h, tint, tintSoft)

            FxType.GRAND_DE_ESSER,
            FxType.DE_ESSER,
            FxType.GRAND_DENOISER,
            FxType.DENOISER,
            FxType.GRAND_GATE,
            FxType.GATE_EXPANDER,
            FxType.LOVE_PHILTER,
            FxType.ONE_KNOB_FILTER -> drawFilterGateSignature(w, h, tint, tintSoft)

            FxType.GRAND_TUNE,
            FxType.VOCAL_TUNE_LITE,
            FxType.GRAND_HARMONIZER,
            FxType.VOCAL_HARMONIZER,
            FxType.VOCAL_HARMONIZER_2 -> drawHarmonySignature(w, h, tint, tintSoft)

            FxType.STEREO_WIDTH,
            FxType.ONE_KNOB_WIDER,
            FxType.ONE_KNOB_SMOOTHER,
            FxType.VOCAL_ENHANCER -> drawStereoSignature(w, h, tint, tintSoft)
        }
    }
}

private fun DrawScope.drawReverbSignature(w: Float, h: Float, tint: Color, tintSoft: Color) {
    // Expanding acoustic hall reflections
    val cx = w * 0.5f
    val cy = h * 0.54f
    for (i in 1..5) {
        val r = h * (0.18f + i * 0.13f)
        drawCircle(
            color = if (i % 2 == 0) tintSoft else tint,
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = 1.6f)
        )
    }
    // Acoustic impulse decay tail across bottom
    val path = Path().apply {
        moveTo(w * 0.12f, h * 0.78f)
        val steps = 36
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val x = w * (0.12f + t * 0.76f)
            val env = (1f - t) * (1f - t)
            val y = h * 0.78f - sin(t * 28f) * h * 0.14f * env
            lineTo(x, y)
        }
    }
    drawPath(path, color = tint, style = Stroke(width = 1.5f))
}

private fun DrawScope.drawDelaySignature(w: Float, h: Float, tint: Color, tintSoft: Color) {
    // Decaying echo tap bars + bouncing arc
    val bars = 8
    val startX = w * 0.18f
    val gap = (w * 0.64f) / (bars - 1)
    val baseY = h * 0.80f
    for (i in 0 until bars) {
        val amp = (1f - i * 0.115f).coerceAtLeast(0.12f)
        val barH = h * 0.34f * amp
        val x = startX + i * gap
        drawLine(
            color = if (i == 0) tint else tintSoft.copy(alpha = (0.14f * amp).coerceAtLeast(0.04f)),
            start = Offset(x, baseY),
            end = Offset(x, baseY - barH),
            strokeWidth = (4.5f - i * 0.35f).coerceAtLeast(1.5f),
            cap = StrokeCap.Round
        )
        if (i < bars - 1) {
            val nextX = startX + (i + 1) * gap
            val arch = Path().apply {
                moveTo(x, baseY - barH)
                quadraticTo((x + nextX) / 2f, baseY - barH - h * 0.12f * amp, nextX, baseY - barH * 0.86f)
            }
            drawPath(arch, color = tintSoft, style = Stroke(width = 1.2f))
        }
    }
}

private fun DrawScope.drawDynamicsSignature(w: Float, h: Float, tint: Color, tintSoft: Color) {
    // Subtle VU arc + compression knee graph
    val cx = w * 0.5f
    val cy = h * 0.68f
    val r = h * 0.42f
    drawArc(
        color = tint,
        startAngle = 210f,
        sweepAngle = 120f,
        useCenter = false,
        topLeft = Offset(cx - r, cy - r),
        size = Size(r * 2f, r * 2f),
        style = Stroke(width = 2.2f)
    )
    for (i in 0..8) {
        val a = ((210f + i * 15f) * PI / 180.0).toFloat()
        drawLine(
            color = tint,
            start = Offset(cx + cos(a) * (r - 6f), cy + sin(a) * (r - 6f)),
            end = Offset(cx + cos(a) * (r + 5f), cy + sin(a) * (r + 5f)),
            strokeWidth = 1.4f
        )
    }
    // Soft-knee transfer curve in lower-right
    val knee = Path().apply {
        moveTo(w * 0.08f, h * 0.84f)
        lineTo(w * 0.24f, h * 0.62f)
        quadraticTo(w * 0.30f, h * 0.54f, w * 0.40f, h * 0.50f)
    }
    drawPath(knee, color = tintSoft, style = Stroke(width = 2f, cap = StrokeCap.Round))
}

private fun DrawScope.drawEqSignature(w: Float, h: Float, tint: Color, tintSoft: Color) {
    // Engraved multi-band EQ bell curve + horizontal dB reference line
    drawLine(tintSoft, Offset(w * 0.08f, h * 0.56f), Offset(w * 0.92f, h * 0.56f), 1.2f)
    val curve = Path().apply {
        moveTo(w * 0.08f, h * 0.66f)
        cubicTo(w * 0.22f, h * 0.34f, w * 0.36f, h * 0.72f, w * 0.52f, h * 0.52f)
        cubicTo(w * 0.68f, h * 0.32f, w * 0.80f, h * 0.42f, w * 0.92f, h * 0.36f)
    }
    drawPath(curve, color = tint, style = Stroke(width = 2.4f, cap = StrokeCap.Round))
    for (i in 1..4) {
        val x = w * (0.16f + i * 0.16f)
        drawLine(tintSoft, Offset(x, h * 0.22f), Offset(x, h * 0.82f), 1f)
    }
}

private fun DrawScope.drawDriveSignature(w: Float, h: Float, tint: Color, tintSoft: Color) {
    // Glowing tube filament halo + soft-clipped harmonic wave
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(tint.copy(alpha = 0.20f), Color.Transparent),
            center = Offset(w * 0.5f, h * 0.52f),
            radius = h * 0.55f
        ),
        radius = h * 0.55f,
        center = Offset(w * 0.5f, h * 0.52f)
    )
    val wave = Path().apply {
        val steps = 48
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val x = w * (0.08f + t * 0.84f)
            val s = sin(t * 6f * PI).toFloat()
            val clipped = (s * 1.45f).coerceIn(-0.92f, 0.92f)
            val y = h * 0.54f - clipped * h * 0.22f
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
    }
    drawPath(wave, color = tint, style = Stroke(width = 2.2f))
    drawPath(wave, color = tintSoft, style = Stroke(width = 6f))
}

private fun DrawScope.drawModulationSignature(w: Float, h: Float, tint: Color, tintSoft: Color) {
    // Triple phase-offset chorus/flanger waves
    for (layer in 0..2) {
        val phase = layer * 1.15f
        val path = Path().apply {
            val steps = 52
            for (i in 0..steps) {
                val t = i / steps.toFloat()
                val x = w * (0.06f + t * 0.88f)
                val y = h * 0.54f + sin(t * 5f * PI + phase).toFloat() * h * (0.20f - layer * 0.03f)
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        drawPath(path, color = if (layer == 0) tint else tintSoft, style = Stroke(width = 2f - layer * 0.35f))
    }
}

private fun DrawScope.drawTelephoneSignature(w: Float, h: Float, tint: Color, tintSoft: Color) {
    // Iconic rotary dial ring of 10 finger holes
    val cx = w * 0.5f
    val cy = h * 0.54f
    val r = h * 0.30f
    drawCircle(tintSoft, r + 10f, Offset(cx, cy), style = Stroke(2f))
    for (i in 0 until 10) {
        val a = ((120f + i * 28f) * PI / 180.0).toFloat()
        drawCircle(tint, r * 0.14f, Offset(cx + cos(a) * r, cy + sin(a) * r), style = Stroke(1.8f))
    }
}

private fun DrawScope.drawUnderwaterSignature(w: Float, h: Float, tint: Color, tintSoft: Color) {
    // Sonar depth arcs + rising translucent bubbles
    val bubbles = listOf(
        Triple(0.18f, 0.34f, 0.055f), Triple(0.24f, 0.64f, 0.035f),
        Triple(0.76f, 0.30f, 0.065f), Triple(0.84f, 0.60f, 0.042f),
        Triple(0.52f, 0.24f, 0.038f), Triple(0.62f, 0.72f, 0.048f)
    )
    bubbles.forEach { (bx, by, br) ->
        drawCircle(tint, h * br, Offset(w * bx, h * by), style = Stroke(1.6f))
    }
    val wave = Path().apply {
        val steps = 40
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val x = w * t
            val y = h * 0.45f + sin(t * 4f * PI).toFloat() * h * 0.09f
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
    }
    drawPath(wave, color = tintSoft, style = Stroke(2.4f))
}

private fun DrawScope.drawFilterGateSignature(w: Float, h: Float, tint: Color, tintSoft: Color) {
    // Resonant lowpass filter sweep & gate threshold line
    val p = Path().apply {
        moveTo(w * 0.08f, h * 0.56f)
        lineTo(w * 0.46f, h * 0.56f)
        quadraticTo(w * 0.56f, h * 0.26f, w * 0.64f, h * 0.44f)
        cubicTo(w * 0.70f, h * 0.62f, w * 0.76f, h * 0.78f, w * 0.92f, h * 0.80f)
    }
    drawPath(p, color = tint, style = Stroke(width = 2.4f, cap = StrokeCap.Round))
    drawLine(tintSoft, Offset(w * 0.08f, h * 0.72f), Offset(w * 0.92f, h * 0.72f), 1.4f)
}

private fun DrawScope.drawHarmonySignature(w: Float, h: Float, tint: Color, tintSoft: Color) {
    // Stacked vocal triad harmony lanes
    listOf(0.34f, 0.50f, 0.66f).forEachIndexed { i, ry ->
        val path = Path().apply {
            moveTo(w * 0.10f, h * ry)
            cubicTo(w * 0.34f, h * (ry - 0.10f), w * 0.62f, h * (ry + 0.10f), w * 0.90f, h * (ry - 0.04f))
        }
        drawPath(path, color = if (i == 1) tint else tintSoft, style = Stroke(width = if (i == 1) 2.2f else 1.5f))
    }
}

private fun DrawScope.drawStereoSignature(w: Float, h: Float, tint: Color, tintSoft: Color) {
    // Vectorscope stereo diamond + wide L/R arcs
    val cx = w * 0.5f
    val cy = h * 0.54f
    val rx = w * 0.24f
    val ry = h * 0.30f
    val diamond = Path().apply {
        moveTo(cx, cy - ry)
        lineTo(cx + rx, cy)
        lineTo(cx, cy + ry)
        lineTo(cx - rx, cy)
        close()
    }
    drawPath(diamond, color = tint, style = Stroke(width = 1.8f))
    drawLine(tintSoft, Offset(cx - rx * 1.15f, cy), Offset(cx + rx * 1.15f, cy), 1.2f)
    drawLine(tintSoft, Offset(cx, cy - ry * 1.12f), Offset(cx, cy + ry * 1.12f), 1.2f)
}
