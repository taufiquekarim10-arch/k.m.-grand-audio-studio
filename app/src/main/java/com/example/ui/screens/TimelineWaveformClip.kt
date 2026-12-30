package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioClip
import com.example.audio.StudioTrack
import com.example.audio.TimelineTool
import com.example.audio.TrackRole
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGoldBright
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

// Warm glowing orange clip palette matched directly to user's reference photo
internal val WaveOrangeGlow = Color(0xFFFF7A18)
internal val WaveOrangeBright = Color(0xFFFF962B)
internal val WaveOrangeCore = Color(0xFFFFBD61)
internal val WaveOrangeBorder = Color(0xFFFF8F29)
internal val WaveClipFillTop = Color(0xB8C9560E)
internal val WaveClipFillMid = Color(0xA68C3405)
internal val WaveClipFillBot = Color(0xB8BE4F0A)

/**
 * Selects a crisp, unmistakable track icon matching the track role or name
 * (Mic for Vocal, GraphicEq for Beat/Drums, Equalizer for Bass, Piano for Keys).
 */
internal fun resolveTrackIcon(track: StudioTrack): ImageVector {
    val lower = track.name.lowercase()
    return when {
        track.role == TrackRole.LEAD_VOCAL || track.role == TrackRole.BACK_VOCAL ||
            track.role == TrackRole.ADLIBS || track.role == TrackRole.CHORUS ||
            lower.contains("vox") || lower.contains("vocal") || lower.contains("mic") || lower.contains("voice") ->
            Icons.Filled.Mic
        track.role == TrackRole.BASS || lower.contains("bass") || lower.contains("808") || lower.contains("sub") ->
            Icons.Filled.Equalizer
        lower.contains("key") || lower.contains("piano") || lower.contains("chord") || lower.contains("synth") || lower.contains("pad") ->
            Icons.Filled.Piano
        track.role == TrackRole.DRUMS || track.role == TrackRole.INSTRUMENT ||
            lower.contains("beat") || lower.contains("drum") || lower.contains("inst") || lower.contains("perc") ->
            Icons.Filled.GraphicEq
        else -> Icons.Filled.MusicNote
    }
}

/**
 * Crisp custom vector/canvas track glyph matching the user's reference photo:
 * Vocal (studio mic), Beat (drum + sticks), Bass (vertical waveform bars), Keys (piano keys).
 */
@Composable
internal fun TrackGlyphIcon(
    track: StudioTrack,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val lower = track.name.lowercase()
    val isDrum = track.role == TrackRole.DRUMS ||
        lower.contains("beat") || lower.contains("drum") || lower.contains("perc")
    val isKeys = lower.contains("key") || lower.contains("piano") ||
        lower.contains("chord") || lower.contains("synth")
    val isBass = track.role == TrackRole.BASS ||
        lower.contains("bass") || lower.contains("808") || lower.contains("sub")

    when {
        isDrum -> Canvas(modifier = modifier) {
            val w = size.width
            val h = size.height
            val stroke = 1.4.dp.toPx()
            // Subtle crossed drumsticks above drum head
            drawLine(tint, Offset(w * 0.20f, h * 0.14f), Offset(w * 0.56f, h * 0.34f), stroke, StrokeCap.Round)
            drawLine(tint, Offset(w * 0.80f, h * 0.14f), Offset(w * 0.44f, h * 0.34f), stroke, StrokeCap.Round)
            // Drum body
            drawRoundRect(
                color = tint.copy(alpha = 0.20f),
                topLeft = Offset(w * 0.16f, h * 0.38f),
                size = Size(w * 0.68f, h * 0.44f),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            drawOval(
                color = tint,
                topLeft = Offset(w * 0.16f, h * 0.30f),
                size = Size(w * 0.68f, h * 0.22f),
                style = Stroke(width = stroke)
            )
            // Drum body sides + zigzag tension cords
            drawLine(tint, Offset(w * 0.16f, h * 0.41f), Offset(w * 0.16f, h * 0.78f), stroke, StrokeCap.Round)
            drawLine(tint, Offset(w * 0.84f, h * 0.41f), Offset(w * 0.84f, h * 0.78f), stroke, StrokeCap.Round)
            drawArc(
                color = tint,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.16f, h * 0.66f),
                size = Size(w * 0.68f, h * 0.22f),
                style = Stroke(width = stroke)
            )
            drawLine(tint, Offset(w * 0.32f, h * 0.52f), Offset(w * 0.50f, h * 0.74f), 1.dp.toPx())
            drawLine(tint, Offset(w * 0.50f, h * 0.74f), Offset(w * 0.68f, h * 0.52f), 1.dp.toPx())
        }
        isKeys -> Canvas(modifier = modifier) {
            val w = size.width
            val h = size.height
            val pad = 1.dp.toPx()
            val kw = w - pad * 2f
            val kh = h * 0.76f
            val top = (h - kh) / 2f
            // Crisp white piano keybed rectangle
            drawRoundRect(
                color = tint,
                topLeft = Offset(pad, top),
                size = Size(kw, kh),
                cornerRadius = CornerRadius(1.8.dp.toPx(), 1.8.dp.toPx())
            )
            // White key dividers
            drawLine(Color(0xFF252A31), Offset(pad + kw / 3f, top), Offset(pad + kw / 3f, top + kh), 1.dp.toPx())
            drawLine(Color(0xFF252A31), Offset(pad + kw * 2f / 3f, top), Offset(pad + kw * 2f / 3f, top + kh), 1.dp.toPx())
            // Two crisp black sharp keys
            val bw = kw * 0.22f
            val bh = kh * 0.56f
            drawRect(Color(0xFF252A31), Offset(pad + kw / 3f - bw / 2f, top), Size(bw, bh))
            drawRect(Color(0xFF252A31), Offset(pad + kw * 2f / 3f - bw / 2f, top), Size(bw, bh))
        }
        isBass -> Canvas(modifier = modifier) {
            val w = size.width
            val h = size.height
            val cy = h / 2f
            val bars = floatArrayOf(0.28f, 0.58f, 0.90f, 0.44f, 0.78f, 0.34f, 0.52f)
            val gap = w / (bars.size + 1f)
            bars.forEachIndexed { i, amp ->
                val x = gap * (i + 1)
                val hh = h * amp * 0.46f
                drawLine(tint, Offset(x, cy - hh), Offset(x, cy + hh), 1.6.dp.toPx(), StrokeCap.Round)
            }
        }
        else -> androidx.compose.material3.Icon(
            imageVector = resolveTrackIcon(track),
            contentDescription = track.name,
            tint = tint,
            modifier = modifier
        )
    }
}

/**
 * Glowing warm studio orange audio clip block matching the Best Classic Music Pro reference.
 * Full-height rounded translucent burnt-orange body with layered bright orange spike waveforms,
 * inner top highlight, and full interactive trim / fade / move / flex-stretch handles.
 */
@Composable
internal fun GlowingOrangeClipBlock(
    clip: AudioClip,
    isSelected: Boolean,
    timelineTool: TimelineTool,
    pxPerSec: Float,
    dpPerSec: Dp,
    rowHeightPx: Float,
    height: Dp,
    onSelect: () -> Unit,
    onMoveDelta: (Double, Int) -> Unit,
    onFlexStretch: (Double) -> Unit,
    onTrimEdge: (isLeft: Boolean, deltaSec: Double) -> Unit,
    onFadeChange: (fadeInSec: Float, fadeOutSec: Float) -> Unit
) {
    val currentMove by rememberUpdatedState(onMoveDelta)
    val currentFlex by rememberUpdatedState(onFlexStretch)
    val currentTrim by rememberUpdatedState(onTrimEdge)
    val currentFade by rememberUpdatedState(onFadeChange)
    val currentDur by rememberUpdatedState(clip.durationSec)
    val currentFadeIn by rememberUpdatedState(clip.fadeInSec)
    val currentFadeOut by rememberUpdatedState(clip.fadeOutSec)
    val canMove = timelineTool == TimelineTool.MOVE_CLIPS
    val isFlexMode = timelineTool == TimelineTool.FLEXTIME
    val widthDp = (dpPerSec * clip.durationSec.toFloat()).coerceAtLeast(38.dp)
    var dragAccumY by remember { mutableFloatStateOf(0f) }

    val borderColor = when {
        isFlexMode -> AccentCyan
        isSelected -> Color(0xFFFFCA82)
        canMove -> AccentGoldBright
        else -> WaveOrangeBorder.copy(alpha = 0.88f)
    }

    Box(
        modifier = Modifier
            .offset(x = dpPerSec * clip.startSec.toFloat(), y = 2.dp)
            .width(widthDp)
            .height(height)
            .shadow(
                elevation = if (isSelected) 6.dp else 3.dp,
                shape = RoundedCornerShape(6.dp),
                ambientColor = WaveOrangeGlow,
                spotColor = WaveOrangeGlow
            )
            .clip(RoundedCornerShape(6.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        WaveClipFillTop,
                        WaveClipFillMid,
                        WaveClipFillBot
                    )
                )
            )
            .border(
                width = if (isSelected || canMove) 1.4.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(6.dp)
            )
            .pointerInput(clip.id) { detectTapGestures { onSelect() } }
            .then(
                if (canMove) {
                    Modifier.pointerInput(clip.id, pxPerSec, rowHeightPx) {
                        detectDragGestures(
                            onDragStart = { dragAccumY = 0f; onSelect() },
                            onDragEnd = { dragAccumY = 0f },
                            onDragCancel = { dragAccumY = 0f }
                        ) { change, dragAmount ->
                            change.consume()
                            dragAccumY += dragAmount.y
                            var trackDelta = 0
                            if (dragAccumY >= rowHeightPx * 0.65f) {
                                trackDelta = 1; dragAccumY = 0f
                            } else if (dragAccumY <= -rowHeightPx * 0.65f) {
                                trackDelta = -1; dragAccumY = 0f
                            }
                            currentMove((dragAmount.x / pxPerSec).toDouble(), trackDelta)
                        }
                    }
                } else Modifier
            )
    ) {
        // Subtle inner grid lines + luminous orange layered waveform filling full height
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cy = h / 2f

            // Subtle dark horizontal center shadow behind waveform for extra glow contrast
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0x18FFFFFF),
                        Color(0x00000000),
                        Color(0x22000000),
                        Color(0x00000000),
                        Color(0x18000000)
                    )
                ),
                size = size
            )

            // Crisp top glossy edge sheen like the photo
            drawLine(
                color = Color(0x66FFD2A0),
                start = Offset(4.dp.toPx(), 1.dp.toPx()),
                end = Offset((w - 4.dp.toPx()).coerceAtLeast(4.dp.toPx()), 1.dp.toPx()),
                strokeWidth = 0.9.dp.toPx()
            )

            // Layered fiery orange waveform spikes
            if (clip.peaks.isNotEmpty()) {
                drawGlowingOrangeWaveform(
                    peaks = clip.peaks,
                    w = w,
                    cy = cy,
                    maxHalfH = cy * 0.88f,
                    gain = clip.gain.coerceIn(0.15f, 1.8f),
                    reversed = clip.reversed,
                    glowColor = WaveOrangeGlow,
                    barColor = WaveOrangeBright,
                    coreColor = WaveOrangeCore
                )
            } else {
                drawLine(WaveOrangeCore.copy(alpha = 0.7f), Offset(0f, cy), Offset(w, cy), 1.2.dp.toPx())
            }

            // Fade In / Fade Out translucent ramps
            if (clip.fadeInSec > 0.02f && clip.durationSec > 0.1) {
                val fw = ((clip.fadeInSec / clip.durationSec.toFloat()) * w).coerceIn(0f, w * 0.5f)
                drawPath(
                    Path().apply { moveTo(0f, 0f); lineTo(fw, 0f); lineTo(0f, h); close() },
                    Color.Black.copy(alpha = 0.45f)
                )
                drawLine(Color(0xFFFFCF8A), Offset(0f, h), Offset(fw, 0f), 1.5.dp.toPx())
            }
            if (clip.fadeOutSec > 0.02f && clip.durationSec > 0.1) {
                val fw = ((clip.fadeOutSec / clip.durationSec.toFloat()) * w).coerceIn(0f, w * 0.5f)
                drawPath(
                    Path().apply { moveTo(w, 0f); lineTo(w - fw, 0f); lineTo(w, h); close() },
                    Color.Black.copy(alpha = 0.45f)
                )
                drawLine(Color(0xFFFFCF8A), Offset(w - fw, 0f), Offset(w, h), 1.5.dp.toPx())
            }

            // Subtle corner selection sheen
            if (isSelected) {
                drawRoundRect(
                    color = Color(0x28FFD8A6),
                    topLeft = Offset.Zero,
                    size = Size(w, h),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }

        // Minimal corner badge ONLY when selected or modified (keeps waveform completely unobstructed!)
        val hasMod = abs(clip.gain - 1f) > 0.04f || abs(clip.stretchRatio - 1f) > 0.03f || clip.reversed
        if (isSelected || hasMod) {
            val gainTag = if (abs(clip.gain - 1f) > 0.04f) " ${(clip.gain * 100).toInt()}%" else ""
            val stretchTag = if (abs(clip.stretchRatio - 1f) > 0.03f) " ${String.format("%.2f", clip.stretchRatio)}x" else ""
            val revTag = if (clip.reversed) " ⇄" else ""
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 5.dp, top = 3.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xAA171A1F))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "${clip.name}$gainTag$stretchTag$revTag",
                    fontSize = 6.2.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFFFDFB5),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Interactive trim & fade handles when selected
        if (isSelected && !isFlexMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(12.dp)
                    .fillMaxHeight(0.62f)
                    .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                    .background(AccentAmber)
                    .pointerInput(clip.id, pxPerSec) {
                        detectHorizontalDragGestures { change, drag ->
                            change.consume()
                            currentTrim(true, (drag / pxPerSec).toDouble())
                        }
                    }
                    .testTag("clip_trim_left_${clip.id}"),
                contentAlignment = Alignment.Center
            ) { Text("||", color = Color(0xFF1A1004), fontSize = 7.sp, fontWeight = FontWeight.ExtraBold) }

            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(12.dp)
                    .fillMaxHeight(0.62f)
                    .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp))
                    .background(AccentAmber)
                    .pointerInput(clip.id, pxPerSec) {
                        detectHorizontalDragGestures { change, drag ->
                            change.consume()
                            currentTrim(false, (drag / pxPerSec).toDouble())
                        }
                    }
                    .testTag("clip_trim_right_${clip.id}"),
                contentAlignment = Alignment.Center
            ) { Text("||", color = Color(0xFF1A1004), fontSize = 7.sp, fontWeight = FontWeight.ExtraBold) }

            val fadeInX = (dpPerSec * clip.fadeInSec).coerceIn(0.dp, (widthDp * 0.42f).coerceAtLeast(0.dp))
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = fadeInX)
                    .size(14.dp)
                    .clip(RoundedCornerShape(bottomEnd = 3.dp))
                    .background(AccentGoldBright)
                    .pointerInput(clip.id, pxPerSec) {
                        detectHorizontalDragGestures { change, drag ->
                            change.consume()
                            currentFade(
                                (currentFadeIn + drag / pxPerSec).coerceIn(0f, (currentDur * 0.5).toFloat()),
                                currentFadeOut
                            )
                        }
                    }
                    .testTag("clip_fade_in_${clip.id}"),
                contentAlignment = Alignment.Center
            ) { Text("◢", color = Color(0xFF1A1004), fontSize = 6.5.sp, fontWeight = FontWeight.ExtraBold) }

            val fadeOutX = (dpPerSec * clip.fadeOutSec).coerceIn(0.dp, (widthDp * 0.42f).coerceAtLeast(0.dp))
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = -fadeOutX)
                    .size(14.dp)
                    .clip(RoundedCornerShape(bottomStart = 3.dp))
                    .background(AccentGoldBright)
                    .pointerInput(clip.id, pxPerSec) {
                        detectHorizontalDragGestures { change, drag ->
                            change.consume()
                            currentFade(
                                currentFadeIn,
                                (currentFadeOut - drag / pxPerSec).coerceIn(0f, (currentDur * 0.5).toFloat())
                            )
                        }
                    }
                    .testTag("clip_fade_out_${clip.id}"),
                contentAlignment = Alignment.Center
            ) { Text("◣", color = Color(0xFF1A1004), fontSize = 6.5.sp, fontWeight = FontWeight.ExtraBold) }
        }

        // Optional Flex Time Stretch Handle (only visible in FLEXTIME mode)
        if (isFlexMode) {
            val pct = (clip.stretchRatio * 100f).roundToInt()
            Text(
                text = "◄$pct%►",
                fontSize = 6.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF101820),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(AccentCyan)
                    .padding(horizontal = 3.dp)
                    .testTag("clip_stretch_pct_${clip.id}")
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(22.dp)
                    .pointerInput(clip.id, pxPerSec) {
                        detectHorizontalDragGestures { change, drag ->
                            change.consume()
                            currentFlex((currentDur + drag / pxPerSec).coerceIn(0.35, 90.0))
                        }
                    }
                    .testTag("clip_flex_handle_${clip.id}"),
                contentAlignment = Alignment.BottomEnd
            ) {
                Box(
                    modifier = Modifier
                        .padding(2.dp)
                        .size(14.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(AccentCyan),
                    contentAlignment = Alignment.Center
                ) { Text("►", fontSize = 8.sp, color = Color(0xFF0E1726), fontWeight = FontWeight.ExtraBold) }
            }
        }
    }
}

/**
 * Draws dense, fiery studio waveform bars matching the user's reference photo:
 * 1) soft outer warm glow halo, 2) vivid orange transient spikes, 3) bright amber-gold peak cores,
 * 4) crisp horizontal center filament.
 */
internal fun DrawScope.drawGlowingOrangeWaveform(
    peaks: FloatArray,
    w: Float,
    cy: Float,
    maxHalfH: Float,
    gain: Float,
    reversed: Boolean,
    glowColor: Color,
    barColor: Color,
    coreColor: Color
) {
    if (peaks.isEmpty() || w <= 2f) return
    val pitchPx = 1.65.dp.toPx()
    val count = (w / pitchPx).toInt().coerceIn(18, 520)
    val step = w / count.toFloat()
    val glowStroke = (step * 1.15f).coerceIn(1.8f, 4.2f)
    val barStroke = (step * 0.62f).coerceIn(1.0f, 2.5f)
    val coreStroke = (step * 0.28f).coerceIn(0.6f, 1.3f)

    // Precompute spike half-heights with realistic transient sharpness
    val heights = FloatArray(count)
    for (i in 0 until count) {
        val frac = i.toFloat() / (count - 1).coerceAtLeast(1)
        val rawIdx = (frac * (peaks.size - 1)).toInt().coerceIn(0, peaks.lastIndex)
        val srcIdx = if (reversed) (peaks.lastIndex - rawIdx) else rawIdx
        val baseAmp = (peaks[srcIdx] * gain).coerceIn(0.02f, 1f)
        // Subtle deterministic transient micro-modulation so spikes look razor-crisp like a real DAW
        val transient = 0.42f + 0.58f * abs(sin(i * 2.17f + srcIdx * 0.63f))
        val crestBoost = if (i % 7 == 0 && baseAmp > 0.22f) 1.12f else 1f
        heights[i] = (baseAmp * transient * crestBoost * maxHalfH).coerceIn(1.2f, maxHalfH)
    }

    // Pass 1: Soft outer warm glow halo
    val glowAlpha = glowColor.copy(alpha = 0.30f)
    for (i in 0 until count) {
        val x = i * step + step * 0.5f
        val hh = heights[i]
        drawLine(
            color = glowAlpha,
            start = Offset(x, cy - hh * 1.05f),
            end = Offset(x, cy + hh * 1.05f),
            strokeWidth = glowStroke,
            cap = StrokeCap.Round
        )
    }

    // Pass 2: Dense vivid orange spike bars
    val mainAlpha = barColor.copy(alpha = 0.90f)
    for (i in 0 until count) {
        val x = i * step + step * 0.5f
        val hh = heights[i]
        drawLine(
            color = mainAlpha,
            start = Offset(x, cy - hh),
            end = Offset(x, cy + hh),
            strokeWidth = barStroke,
            cap = StrokeCap.Round
        )
    }

    // Pass 3: Luminous warm amber-gold inner cores
    val coreAlpha = coreColor.copy(alpha = 0.85f)
    for (i in 0 until count) {
        val hh = heights[i] * 0.52f
        if (hh > 2f) {
            val x = i * step + step * 0.5f
            drawLine(
                color = coreAlpha,
                start = Offset(x, cy - hh),
                end = Offset(x, cy + hh),
                strokeWidth = coreStroke,
                cap = StrokeCap.Round
            )
        }
    }

    // Pass 4: Luminous center axis line
    drawLine(
        color = coreColor.copy(alpha = 0.45f),
        start = Offset(0f, cy),
        end = Offset(w, cy),
        strokeWidth = 0.7.dp.toPx()
    )
}
