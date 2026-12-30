package com.example.ui.screens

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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.SpaceGroteskFont
import com.example.ui.theme.TextPrimary
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.math.sin

private val RevBgCenter = Color(0xFF33113A)
private val RevBgMid = Color(0xFF160E24)
private val RevBgDeep = Color(0xFF0A0D18)
private val RevPink = Color(0xFFFF3FA4)
private val RevPinkBright = Color(0xFFFF79C2)
private val RevPurple = Color(0xFF9C3BFF)

private data class RevPresetSpec(
    val name: String,
    val preDelayMs: Float,
    val size: Float,
    val decay: Float,
    val damping: Float,
    val diffusion: Float,
    val width: Float,
    val lowCutHz: Float,
    val highCutHz: Float,
    val mix: Float
)

private val GRAND_REV_PRESETS = listOf(
    RevPresetSpec("Vocal Hall", 35f, 0.65f, 0.45f, 0.40f, 0.70f, 0.80f, 120f, 8000f, 0.25f),
    RevPresetSpec("Small Room", 12f, 0.30f, 0.18f, 0.55f, 0.55f, 0.60f, 180f, 6500f, 0.20f),
    RevPresetSpec("Bright Plate", 18f, 0.55f, 0.38f, 0.22f, 0.85f, 1.00f, 220f, 14000f, 0.30f),
    RevPresetSpec("Deep Cathedral", 65f, 0.92f, 0.82f, 0.32f, 0.90f, 1.35f, 140f, 9500f, 0.42f),
    RevPresetSpec("Tight Ambience", 8f, 0.22f, 0.12f, 0.65f, 0.50f, 0.70f, 240f, 5500f, 0.16f),
    RevPresetSpec("Dreamy Wash", 50f, 0.88f, 0.90f, 0.28f, 0.95f, 1.45f, 160f, 12000f, 0.55f)
)

/**
 * Glowing Magenta-Pink "Grand Reverb" Faceplate matched directly to the user's reference photo:
 * - Concentric glowing magenta-pink sound ripples & stardust bokeh behind the huge center DECAY knob
 * - PRE-DELAY / DAMPING (left), huge DECAY + DIFFUSION (center), SIZE / WIDTH (right)
 * - Slim header with glowing dome-waveform icon, "Grand Reverb", Preset dropdown
 * - Bottom bar: IN/OUT horizontal LED meters, LOW CUT / HIGH CUT mini knob dock, MIX (DRY↔WET) slider, BYPASS
 */
@Composable
fun GrandReverbMagentaFaceplate(
    enabled: Boolean,
    trackName: String,
    preDelayMs: Float,
    size: Float,
    decay: Float,      // normalized 0..1 -> displayed as 0.3..6.0 s
    damping: Float,
    diffusion: Float,
    width: Float,      // 0..1.5 -> displayed as 0..150%
    lowCutHz: Float,
    highCutHz: Float,
    mix: Float,
    peakLevel: Float,
    onToggleEnabled: () -> Unit,
    onPreDelay: (Float) -> Unit,
    onSize: (Float) -> Unit,
    onDecay: (Float) -> Unit,
    onDamping: (Float) -> Unit,
    onDiffusion: (Float) -> Unit,
    onWidth: (Float) -> Unit,
    onLowCut: (Float) -> Unit,
    onHighCut: (Float) -> Unit,
    onMix: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var presetMenuOpen by remember { mutableStateOf(false) }
    var selectedPreset by remember { mutableStateOf("Vocal Hall") }

    val decaySec = (0.3f + decay.coerceIn(0f, 1f) * 5.7f)
    val inDbText = if (peakLevel <= 0.001f) "-∞ dB" else String.format("%.1f dB", 20f * log10(peakLevel.coerceAtLeast(0.001f)))
    val outLevel = (peakLevel * if (enabled) (0.94f + mix * 0.14f) else 1f).coerceIn(0f, 1f)
    val outDbText = if (outLevel <= 0.001f) "-∞ dB" else String.format("%.1f dB", 20f * log10(outLevel.coerceAtLeast(0.001f)))

    // Deterministic subtle stardust bokeh coordinates
    val stars = remember {
        List(44) { i ->
            val sx = ((i * 73 + 17) % 100) / 100f
            val sy = ((i * 41 + 29) % 100) / 100f
            val sr = 0.8f + (i % 3) * 0.55f
            val sa = 0.18f + (i % 4) * 0.14f
            Triple(sx, sy, Pair(sr, sa))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(RevBgCenter, RevBgMid, RevBgDeep),
                    center = Offset(0.54f, 0.52f),
                    radius = 900f
                )
            )
    ) {
        // Concentric glowing magenta-pink sonic ripples + ambient rim light + stardust
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.50f
            val cy = h * 0.50f

            // Top horizontal neon rim glow
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(RevPink.copy(0.08f), RevPink.copy(0.65f), RevPurple.copy(0.35f), RevPink.copy(0.60f), RevPink.copy(0.08f))
                ),
                start = Offset(0f, 1.dp.toPx()),
                end = Offset(w, 1.dp.toPx()),
                strokeWidth = 2.dp.toPx()
            )

            // Concentric magenta sonic ripple rings centered behind the big DECAY knob
            val ringCount = 9
            val baseR = h * 0.16f
            val maxR = h * 0.78f
            val stepR = (maxR - baseR) / ringCount
            for (r in 0 until ringCount) {
                val ringRadius = baseR + r * stepR
                val fade = (1f - r.toFloat() / ringCount)
                val alpha = if (enabled) (0.08f + fade * 0.24f) else (0.04f + fade * 0.08f)
                drawCircle(
                    color = if (r % 2 == 0) RevPink.copy(alpha = alpha) else RevPurple.copy(alpha = alpha * 0.9f),
                    radius = ringRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = if (r < 3) 1.5.dp.toPx() else 0.9.dp.toPx())
                )
            }

            // Soft glowing magenta nebula wash
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(RevPink.copy(alpha = if (enabled) 0.22f else 0.08f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = h * 0.48f
                ),
                radius = h * 0.48f,
                center = Offset(cx, cy)
            )

            // Subtle stardust bokeh sparkles
            stars.forEach { (sx, sy, meta) ->
                val (sr, sa) = meta
                drawCircle(
                    color = (if (sx > 0.5f) RevPinkBright else RevPurple).copy(alpha = if (enabled) sa else sa * 0.4f),
                    radius = sr.dp.toPx(),
                    center = Offset(sx * w, sy * h)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // ── 1. SLIM HEADER ROW (35dp) ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(35.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .shadow(10.dp, RoundedCornerShape(8.dp), ambientColor = RevPink, spotColor = RevPink)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF391038), Color(0xFF1A0920))))
                            .border(1.1.dp, RevPink.copy(alpha = 0.85f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        ReverbDomeGlyph(modifier = Modifier.size(22.dp))
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) { append("Grand ") }
                                withStyle(SpanStyle(color = RevPink, fontWeight = FontWeight.Bold)) { append("Reverb") }
                            },
                            fontFamily = SpaceGroteskFont,
                            fontSize = 16.sp,
                            lineHeight = 17.sp,
                            maxLines = 1
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Space for your voice • Big hall, clear vocal",
                                fontSize = 7.4.sp,
                                color = Color(0xFFBCA4C7),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .shadow(4.dp, CircleShape, ambientColor = RevPink, spotColor = RevPink)
                                        .clip(CircleShape)
                                        .background(if (enabled) RevPink else Color(0xFFE0B44A))
                                )
                                Text(
                                    text = if (enabled) trackName else "$trackName • BYPASSED",
                                    fontSize = 7.8.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (enabled) RevPinkBright else Color(0xFFE0B44A),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Glowing Magenta Preset Dropdown Capsule
                Box {
                    Row(
                        modifier = Modifier
                            .height(31.dp)
                            .shadow(8.dp, RoundedCornerShape(8.dp), ambientColor = RevPink, spotColor = RevPink)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xE0301032), Color(0xE01C0B22))))
                            .border(1.2.dp, RevPink.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                            .clickable { presetMenuOpen = true }
                            .padding(horizontal = 8.dp)
                            .testTag("grand_reverb_preset_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Reverb Preset",
                            tint = RevPinkBright,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = selectedPreset,
                            fontSize = 8.8.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Choose preset",
                            tint = RevPinkBright,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = presetMenuOpen,
                        onDismissRequest = { presetMenuOpen = false },
                        modifier = Modifier
                            .background(Color(0xFF1D0E26))
                            .border(0.9.dp, RevPink)
                    ) {
                        GRAND_REV_PRESETS.forEach { preset ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = preset.name,
                                        fontSize = 11.sp,
                                        fontWeight = if (preset.name == selectedPreset) FontWeight.Bold else FontWeight.Normal,
                                        color = if (preset.name == selectedPreset) RevPinkBright else TextPrimary
                                    )
                                },
                                onClick = {
                                    presetMenuOpen = false
                                    selectedPreset = preset.name
                                    onPreDelay(preset.preDelayMs)
                                    onSize(preset.size)
                                    onDecay(preset.decay)
                                    onDamping(preset.damping)
                                    onDiffusion(preset.diffusion)
                                    onWidth(preset.width)
                                    onLowCut(preset.lowCutHz)
                                    onHighCut(preset.highCutHz)
                                    onMix(preset.mix)
                                }
                            )
                        }
                    }
                }
            }

            // ── 2. MAIN ORBITAL KNOBS STAGE ──
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // LEFT: PRE-DELAY & DAMPING
                Column(
                    modifier = Modifier.fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ReverbPinkKnobWithPill(
                        label = "PRE-DELAY",
                        valueText = "${preDelayMs.roundToInt()} ms",
                        norm = (preDelayMs / 150f).coerceIn(0f, 1f),
                        knobSize = 44.dp,
                        onNormChange = { n -> onPreDelay((n * 150f).coerceIn(0f, 150f)) }
                    )
                    ReverbPinkKnobWithPill(
                        label = "DAMPING",
                        valueText = "${(damping * 100f).roundToInt()}%",
                        norm = damping.coerceIn(0f, 1f),
                        knobSize = 44.dp,
                        onNormChange = { n -> onDamping(n.coerceIn(0f, 1f)) }
                    )
                }

                // CENTER: HUGE GLOWING DECAY KNOB + DIFFUSION BELOW
                Column(
                    modifier = Modifier.fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    GrandCenterDecayKnob(
                        norm = decay.coerceIn(0f, 1f),
                        decaySec = decaySec,
                        enabled = enabled,
                        onNormChange = { n -> onDecay(n.coerceIn(0f, 1f)) }
                    )
                    ReverbPinkKnobWithPill(
                        label = "DIFFUSION",
                        valueText = "${(diffusion * 100f).roundToInt()}%",
                        norm = diffusion.coerceIn(0f, 1f),
                        knobSize = 38.dp,
                        onNormChange = { n -> onDiffusion(n.coerceIn(0f, 1f)) }
                    )
                }

                // RIGHT: SIZE & WIDTH
                Column(
                    modifier = Modifier.fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ReverbPinkKnobWithPill(
                        label = "SIZE",
                        valueText = "${(size * 100f).roundToInt()}%",
                        norm = size.coerceIn(0f, 1f),
                        knobSize = 44.dp,
                        onNormChange = { n -> onSize(n.coerceIn(0f, 1f)) }
                    )
                    ReverbPinkKnobWithPill(
                        label = "WIDTH",
                        valueText = "${(width * 100f).roundToInt()}%",
                        norm = (width / 1.5f).coerceIn(0f, 1f),
                        knobSize = 44.dp,
                        onNormChange = { n -> onWidth((n * 1.5f).coerceIn(0f, 1.5f)) }
                    )
                }
            }

            // ── 3. BOTTOM BAR: IN/OUT Meters + LOW CUT / HIGH CUT Dock + MIX Slider + BYPASS ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                RevHorizontalMeter(label = "IN", level = peakLevel, dbText = inDbText)
                RevHorizontalMeter(label = "OUT", level = outLevel, dbText = outDbText)

                // Grouped LOW CUT / HIGH CUT mini knob dock matching photo
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xB8181228))
                        .border(0.8.dp, RevPink.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MiniFilterKnob(
                        label = "LOW CUT",
                        valueText = "${lowCutHz.roundToInt()} Hz",
                        norm = (ln(lowCutHz.coerceIn(20f, 1000f) / 20f) / ln(50f)).coerceIn(0f, 1f),
                        onNormChange = { n -> onLowCut((20f * exp(n * ln(50f))).coerceIn(20f, 1000f)) }
                    )
                    MiniFilterKnob(
                        label = "HIGH CUT",
                        valueText = if (highCutHz >= 1000f) String.format("%.0f kHz", highCutHz / 1000f) else "${highCutHz.roundToInt()} Hz",
                        norm = (ln(highCutHz.coerceIn(1000f, 20000f) / 1000f) / ln(20f)).coerceIn(0f, 1f),
                        onNormChange = { n -> onHighCut((1000f * exp(n * ln(20f))).coerceIn(1000f, 20000f)) }
                    )
                }

                // Stacked MIX label + slider
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text("MIX", fontSize = 5.8.sp, fontWeight = FontWeight.Bold, color = Color(0xFFBCA4C7))
                        Text(
                            text = "${(mix * 100f).roundToInt()}%",
                            fontFamily = JetBrainsMonoFont,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    val curOnMix by rememberUpdatedState(onMix)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .pointerInput(Unit) {
                                detectTapGestures { pos ->
                                    curOnMix((pos.x / this.size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                                }
                            }
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures { change, _ ->
                                    change.consume()
                                    curOnMix((change.position.x / this.size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cy = this.size.height / 2f
                            val r = 5.2.dp.toPx()
                            val endX = (this.size.width - r).coerceAtLeast(r + 1f)
                            val tx = r + mix.coerceIn(0f, 1f) * (endX - r)
                            drawLine(Color(0xFF281930), Offset(r, cy), Offset(endX, cy), 3.4.dp.toPx(), StrokeCap.Round)
                            drawLine(RevPink.copy(0.35f), Offset(r, cy), Offset(tx, cy), 8.dp.toPx(), StrokeCap.Round)
                            drawLine(
                                Brush.horizontalGradient(listOf(RevPurple, RevPink, RevPinkBright)),
                                Offset(r, cy),
                                Offset(tx, cy),
                                3.2.dp.toPx(),
                                StrokeCap.Round
                            )
                            drawCircle(RevPink.copy(0.45f), r + 2.4.dp.toPx(), Offset(tx, cy))
                            drawCircle(Color.White, r, Offset(tx, cy))
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("DRY", fontSize = 5.4.sp, color = Color(0xFF9F89AB))
                        Text("WET", fontSize = 5.4.sp, color = Color(0xFF9F89AB))
                    }
                }

                // BYPASS toggle pill
                val bypassed = !enabled
                Row(
                    modifier = Modifier
                        .height(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (bypassed) Color(0xFF332612) else Color(0xFF211026))
                        .border(
                            width = 1.dp,
                            color = if (bypassed) Color(0xFFE0B44A) else RevPink.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(6.dp)
                        )
                        .clickable(onClick = onToggleEnabled)
                        .padding(horizontal = 11.dp)
                        .testTag("grand_reverb_bypass_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (bypassed) Color(0xFFE0B44A) else RevPink)
                    )
                    Text(
                        text = if (bypassed) "BYPASSED" else "BYPASS",
                        fontSize = 7.6.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = if (bypassed) Color(0xFFE0B44A) else Color(0xFFF5D8EB)
                    )
                }
            }
        }
    }
}

@Composable
private fun GrandCenterDecayKnob(
    norm: Float,
    decaySec: Float,
    enabled: Boolean,
    onNormChange: (Float) -> Unit
) {
    val curNorm by rememberUpdatedState(norm)
    val curOnNorm by rememberUpdatedState(onNormChange)

    Box(
        modifier = Modifier
            .size(96.dp)
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    curOnNorm((curNorm - drag.y / 140f).coerceIn(0f, 1f))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(92.dp)) {
            val r = size.minDimension / 2f
            val c = Offset(size.width / 2f, size.height / 2f)
            val arcR = r - 4.dp.toPx()

            // Outer recessed track
            drawArc(Color(0xFF28162E), 135f, 270f, false, Offset(c.x - arcR, c.y - arcR), Size(arcR * 2, arcR * 2), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
            // Soft neon pink outer bloom
            val arcCol = if (enabled) RevPink else Color(0xFF7D536F)
            drawArc(
                brush = Brush.sweepGradient(listOf(RevPurple, arcCol, RevPinkBright, RevPurple)),
                startAngle = 135f,
                sweepAngle = norm.coerceIn(0f, 1f) * 270f,
                useCenter = false,
                topLeft = Offset(c.x - arcR, c.y - arcR),
                size = Size(arcR * 2, arcR * 2),
                alpha = 0.42f,
                style = Stroke(9.dp.toPx(), cap = StrokeCap.Round)
            )
            // Crisp active glowing magenta arc
            drawArc(
                brush = Brush.sweepGradient(listOf(RevPurple, arcCol, RevPinkBright, RevPurple)),
                startAngle = 135f,
                sweepAngle = norm.coerceIn(0f, 1f) * 270f,
                useCenter = false,
                topLeft = Offset(c.x - arcR, c.y - arcR),
                size = Size(arcR * 2, arcR * 2),
                style = Stroke(4.dp.toPx(), cap = StrokeCap.Round)
            )
            // Dark glossy circular center dial
            val capR = arcR - 6.dp.toPx()
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFF24152E), Color(0xFF100A19), Color(0xFF0A0812)), c, capR),
                radius = capR,
                center = c
            )
            drawCircle(RevPink.copy(alpha = 0.45f), capR, c, style = Stroke(1.dp.toPx()))

            // Sharp white pointer indicator on outer ring
            val ang = Math.toRadians((135f + norm * 270f).toDouble())
            drawLine(
                Color.White,
                Offset(c.x + cos(ang).toFloat() * (capR - 4.dp.toPx()), c.y + sin(ang).toFloat() * (capR - 4.dp.toPx())),
                Offset(c.x + cos(ang).toFloat() * (arcR + 1.5.dp.toPx()), c.y + sin(ang).toFloat() * (arcR + 1.5.dp.toPx())),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "DECAY",
                fontSize = 6.8.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
                color = Color(0xFFD5B8DE)
            )
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)) {
                        append(String.format("%.1f", decaySec))
                    }
                    withStyle(SpanStyle(color = Color(0xFFCAAED4), fontSize = 11.sp)) {
                        append(" s")
                    }
                },
                fontFamily = JetBrainsMonoFont,
                lineHeight = 19.sp
            )
        }
    }
}

@Composable
private fun ReverbPinkKnobWithPill(
    label: String,
    valueText: String,
    norm: Float,
    knobSize: Dp,
    onNormChange: (Float) -> Unit
) {
    val curNorm by rememberUpdatedState(norm)
    val curOnNorm by rememberUpdatedState(onNormChange)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            fontSize = 6.2.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp,
            color = Color(0xFFD1B7DA)
        )
        Box(
            modifier = Modifier
                .size(knobSize + 6.dp)
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        curOnNorm((curNorm - drag.y / 110f).coerceIn(0f, 1f))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(knobSize)) {
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)
                val arcR = r - 2.5.dp.toPx()
                drawArc(Color(0xFF2B1B36), 135f, 270f, false, Offset(c.x - arcR, c.y - arcR), Size(arcR * 2, arcR * 2), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                drawArc(RevPink.copy(0.35f), 135f, norm.coerceIn(0f, 1f) * 270f, false, Offset(c.x - arcR, c.y - arcR), Size(arcR * 2, arcR * 2), style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
                drawArc(
                    Brush.sweepGradient(listOf(RevPurple, RevPink, RevPinkBright, RevPurple)),
                    135f,
                    norm.coerceIn(0f, 1f) * 270f,
                    false,
                    Offset(c.x - arcR, c.y - arcR),
                    Size(arcR * 2, arcR * 2),
                    style = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round)
                )
                val capR = r - 5.5.dp.toPx()
                drawCircle(Brush.verticalGradient(listOf(Color(0xFF2A1D36), Color(0xFF0E0B16))), capR, c)
                drawCircle(Color(0xFF563A66), capR, c, style = Stroke(0.8.dp.toPx()))
                val ang = Math.toRadians((135f + norm * 270f).toDouble())
                drawLine(
                    Color.White,
                    Offset(c.x + cos(ang).toFloat() * (capR * 0.25f), c.y + sin(ang).toFloat() * (capR * 0.25f)),
                    Offset(c.x + cos(ang).toFloat() * (capR * 0.88f), c.y + sin(ang).toFloat() * (capR * 0.88f)),
                    strokeWidth = 1.7.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xD029102E))
                .border(0.7.dp, RevPink.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                .padding(horizontal = 7.dp, vertical = 1.dp)
        ) {
            Text(
                text = valueText,
                fontFamily = JetBrainsMonoFont,
                fontSize = 6.8.sp,
                fontWeight = FontWeight.SemiBold,
                color = RevPinkBright,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MiniFilterKnob(
    label: String,
    valueText: String,
    norm: Float,
    onNormChange: (Float) -> Unit
) {
    val curNorm by rememberUpdatedState(norm)
    val curOnNorm by rememberUpdatedState(onNormChange)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        curOnNorm((curNorm - drag.y / 100f).coerceIn(0f, 1f))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(25.dp)) {
                val r = size.minDimension / 2f - 1.5.dp.toPx()
                val c = Offset(size.width / 2f, size.height / 2f)
                drawArc(Color(0xFF2B1B36), 135f, 270f, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
                drawArc(RevPink, 135f, norm.coerceIn(0f, 1f) * 270f, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
                drawCircle(Color(0xFF130D1E), r - 2.5.dp.toPx(), c)
                val ang = Math.toRadians((135f + norm * 270f).toDouble())
                drawLine(Color.White, c, Offset(c.x + cos(ang).toFloat() * (r - 3.dp.toPx()), c.y + sin(ang).toFloat() * (r - 3.dp.toPx())), 1.3.dp.toPx(), StrokeCap.Round)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(label, fontSize = 5.2.sp, fontWeight = FontWeight.Bold, color = Color(0xFFBBA4C4), lineHeight = 5.5.sp)
            Text(valueText, fontFamily = JetBrainsMonoFont, fontSize = 6.2.sp, fontWeight = FontWeight.Bold, color = RevPinkBright, lineHeight = 6.5.sp)
        }
    }
}

@Composable
private fun RevHorizontalMeter(label: String, level: Float, dbText: String) {
    val norm = level.coerceIn(0f, 1f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(label, fontSize = 5.4.sp, fontWeight = FontWeight.Bold, color = Color(0xFFBCA4C7), lineHeight = 6.sp)
        Canvas(
            modifier = Modifier
                .width(40.dp)
                .height(9.dp)
        ) {
            val segs = 10
            val gap = 1.4.dp.toPx()
            val segW = (size.width - gap * (segs - 1)) / segs
            val lit = (norm * segs).roundToInt()
            val rowH = (size.height - 1.5.dp.toPx()) / 2f
            for (i in 0 until segs) {
                val x = i * (segW + gap)
                val col = if (i >= 7) RevPinkBright else RevPink
                val c = if (i < lit) col else Color(0xFF28172B)
                drawRect(c, Offset(x, 0f), Size(segW, rowH))
                drawRect(c, Offset(x, rowH + 1.5.dp.toPx()), Size(segW, rowH))
            }
        }
        Text(dbText, fontFamily = JetBrainsMonoFont, fontSize = 5.8.sp, color = Color(0xFFD9C0E2), lineHeight = 6.5.sp)
    }
}

@Composable
private fun ReverbDomeGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val heights = floatArrayOf(0.22f, 0.44f, 0.68f, 0.90f, 0.72f, 0.50f, 0.28f)
        val step = w / (heights.size + 1)
        heights.forEachIndexed { i, hf ->
            val x = step * (i + 1)
            val bh = h * hf * 0.72f
            drawLine(RevPinkBright, Offset(x, (h - bh) / 2f), Offset(x, (h + bh) / 2f), 1.5.dp.toPx(), StrokeCap.Round)
        }
        // Subtle echo dome arc
        drawArc(
            RevPink.copy(alpha = 0.65f),
            195f,
            150f,
            false,
            Offset(w * 0.1f, h * 0.1f),
            Size(w * 0.8f, h * 0.8f),
            style = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}
