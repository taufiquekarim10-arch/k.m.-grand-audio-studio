package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.SpaceGroteskFont
import com.example.ui.theme.TextPrimary
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

private val CompBgTopLeft = Color(0xFF281116)
private val CompBgMid = Color(0xFF141118)
private val CompBgDeep = Color(0xFF0A0B0F)
private val CompRed = Color(0xFFFF4048)
private val CompRedBright = Color(0xFFFF6E66)
private val CompRedSoft = Color(0xFFFF9088)
private val CompGridLine = Color(0xFF332024)
private val CompGreen = Color(0xFF34E88C)
private val CompYellow = Color(0xFFDCE83B)

private data class CompPresetSpec(
    val name: String,
    val thresholdDb: Float,
    val ratio: Float,
    val attackMs: Float,
    val releaseMs: Float,
    val kneeDb: Float,
    val makeupDb: Float
)

private val GRAND_COMP_PRESETS = listOf(
    CompPresetSpec("Vocal Clear", -18f, 4.0f, 10f, 120f, 6f, 3.0f),
    CompPresetSpec("Smooth Vocal", -22f, 3.0f, 15f, 160f, 10f, 4.0f),
    CompPresetSpec("Punchy Bus", -14f, 4.0f, 25f, 90f, 4f, 2.5f),
    CompPresetSpec("Hard Clamp", -24f, 10.0f, 1f, 80f, 0f, 6.0f),
    CompPresetSpec("Gentle Glue", -12f, 2.0f, 30f, 220f, 12f, 1.5f),
    CompPresetSpec("Drums Smash", -20f, 6.0f, 3f, 65f, 3f, 5.0f)
)

/**
 * Spacious Crimson-Red "Grand Compressor" Faceplate matched directly to the user's reference photo:
 * - Slim header (35dp): Glowing red slashed-waveform badge, "Grand Compressor", subtitle + track dot, Preset dropdown
 * - Upper row (weight 0.47f): Interactive OUTPUT vs INPUT transfer curve (-60..0 dB) with draggable Threshold node,
 *   soft-knee bend, live crosshairs (always visible even when bypassed!), and vertical GR (Gain Reduction) meter
 * - Lower row (weight 0.53f): 6 tall spacious vertical fader cards (THRESHOLD, RATIO, ATTACK, RELEASE, KNEE, MAKEUP)
 *   with custom vector icons, large glowing crimson caps, and crisp readable scales
 * - Slim bottom bar (29dp): Horizontal IN/OUT LED meters, MIX (DRY↔WET) slider, and BYPASS toggle
 */
@Composable
fun GrandCompressorCrimsonFaceplate(
    enabled: Boolean,
    trackName: String,
    thresholdDb: Float,
    ratio: Float,
    attackMs: Float,
    releaseMs: Float,
    kneeDb: Float,
    makeupDb: Float,
    mix: Float,
    grDb: Float,
    peakLevel: Float,
    onToggleEnabled: () -> Unit,
    onThreshold: (Float) -> Unit,
    onRatio: (Float) -> Unit,
    onAttack: (Float) -> Unit,
    onRelease: (Float) -> Unit,
    onKnee: (Float) -> Unit,
    onMakeup: (Float) -> Unit,
    onMix: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var presetMenuOpen by remember { mutableStateOf(false) }
    var selectedPreset by remember { mutableStateOf("Vocal Clear") }

    val inDbNum = if (peakLevel <= 0.001f) -60f else 20f * log10(peakLevel.coerceAtLeast(0.001f))
    val inDbText = if (peakLevel <= 0.001f) "-∞ dB" else String.format("%.1f dB", inDbNum)
    val effectiveGr = if (enabled) abs(grDb).coerceIn(0f, 24f) else 0f
    val outLevel = (peakLevel * if (enabled) 10f.pow(((makeupDb - effectiveGr) * mix) / 20f) else 1f).coerceIn(0f, 1f)
    val outDbText = if (outLevel <= 0.001f) "-∞ dB" else String.format("%.1f dB", 20f * log10(outLevel.coerceAtLeast(0.001f)))
    val grText = String.format("-%.1f dB", effectiveGr)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(CompBgTopLeft, CompBgMid, CompBgDeep),
                    center = Offset(0.28f, 0.16f),
                    radius = 1200f
                )
            )
    ) {
        // Subtle crimson top rim light & corner glows
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(CompRed.copy(0.10f), CompRed.copy(0.65f), CompRedBright.copy(0.30f), CompRed.copy(0.60f), CompRed.copy(0.10f))
                ),
                start = Offset(0f, 1.dp.toPx()),
                end = Offset(w, 1.dp.toPx()),
                strokeWidth = 2.dp.toPx()
            )
            drawCircle(
                Brush.radialGradient(listOf(CompRed.copy(0.18f), Color.Transparent), Offset(w * 0.07f, h * 0.12f), h * 0.36f),
                radius = h * 0.36f,
                center = Offset(w * 0.07f, h * 0.12f)
            )
            drawCircle(
                Brush.radialGradient(listOf(CompRed.copy(0.14f), Color.Transparent), Offset(w * 0.89f, h * 0.12f), h * 0.28f),
                radius = h * 0.28f,
                center = Offset(w * 0.89f, h * 0.12f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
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
                    // Glowing crimson waveform-with-slash badge icon
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .shadow(8.dp, RoundedCornerShape(8.dp), ambientColor = CompRed, spotColor = CompRed)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF331117), Color(0xFF1A090D))))
                            .border(1.1.dp, CompRed.copy(alpha = 0.85f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        CompressorBadgeGlyph(modifier = Modifier.size(21.dp))
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) { append("Grand ") }
                                withStyle(SpanStyle(color = CompRed, fontWeight = FontWeight.Bold)) { append("Compressor") }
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
                                text = "Control dynamics • Punch without pumping",
                                fontSize = 7.4.sp,
                                color = Color(0xFFB5A4A7),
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
                                        .shadow(4.dp, CircleShape, ambientColor = CompRed, spotColor = CompRed)
                                        .clip(CircleShape)
                                        .background(if (enabled) CompRed else Color(0xFFE0B44A))
                                )
                                Text(
                                    text = if (enabled) trackName else "$trackName • BYPASSED",
                                    fontSize = 7.8.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (enabled) CompRedSoft else Color(0xFFE0B44A),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Glowing Crimson Preset Capsule
                Box {
                    Row(
                        modifier = Modifier
                            .height(31.dp)
                            .shadow(8.dp, RoundedCornerShape(8.dp), ambientColor = CompRed, spotColor = CompRed)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xE02D1116), Color(0xE01D0C10))))
                            .border(1.2.dp, CompRed.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                            .clickable { presetMenuOpen = true }
                            .padding(horizontal = 8.dp)
                            .testTag("grand_comp_preset_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Compressor Preset",
                            tint = CompRedBright,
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
                            contentDescription = "Choose Preset",
                            tint = CompRedBright,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = presetMenuOpen,
                        onDismissRequest = { presetMenuOpen = false },
                        modifier = Modifier
                            .background(Color(0xFF1D1014))
                            .border(0.9.dp, CompRed)
                    ) {
                        GRAND_COMP_PRESETS.forEach { preset ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = preset.name,
                                        fontSize = 11.sp,
                                        fontWeight = if (preset.name == selectedPreset) FontWeight.Bold else FontWeight.Normal,
                                        color = if (preset.name == selectedPreset) CompRedBright else TextPrimary
                                    )
                                },
                                onClick = {
                                    presetMenuOpen = false
                                    selectedPreset = preset.name
                                    onThreshold(preset.thresholdDb)
                                    onRatio(preset.ratio)
                                    onAttack(preset.attackMs)
                                    onRelease(preset.releaseMs)
                                    onKnee(preset.kneeDb)
                                    onMakeup(preset.makeupDb)
                                }
                            )
                        }
                    }
                }
            }

            // ── 2. SIDE-BY-SIDE PRO LAYOUT: Full-Height Transfer Curve + GR (Left) & 6 HUGE Tall Faders (Right) ──
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(0.39f)
                        .fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    CompressorTransferGraph(
                        thresholdDb = thresholdDb,
                        ratio = ratio,
                        kneeDb = kneeDb,
                        enabled = enabled,
                        onThresholdChange = onThreshold,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    GainReductionMeterCard(
                        grDb = effectiveGr,
                        grText = grText,
                        modifier = Modifier
                            .width(48.dp)
                            .fillMaxHeight()
                    )
                }

                // ── SIX SUPER TALL FULL-HEIGHT FADER CARDS ──
                Row(
                    modifier = Modifier
                        .weight(0.61f)
                        .fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // 1) THRESHOLD (-36..+12 dB)
                    val threshNorm = ((thresholdDb - (-36f)) / 48f).coerceIn(0f, 1f)
                    CompVerticalFaderCard(
                        label = "THRESH",
                        valueText = "${thresholdDb.roundToInt()}dB",
                        ticks = listOf("+12", "0", "-12", "-24", "-36"),
                        norm = threshNorm,
                        onNormChange = { n -> onThreshold((-36f + n * 48f).coerceIn(-48f, 12f)) },
                        icon = { CompThresholdGlyph(modifier = Modifier.size(12.dp)) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )

                    // 2) RATIO (log-like 1:1 .. 20:1)
                    val ratioNorm = (ln(ratio.coerceIn(1f, 20f)) / ln(20f)).coerceIn(0f, 1f)
                    CompVerticalFaderCard(
                        label = "RATIO",
                        valueText = if (ratio >= 10f) "${ratio.roundToInt()}:1" else String.format("%.1f:1", ratio).replace(".0:1", ":1"),
                        ticks = listOf("20:1", "10:1", "4:1", "2:1", "1:1"),
                        norm = ratioNorm,
                        onNormChange = { n -> onRatio(exp(n * ln(20f)).coerceIn(1f, 20f)) },
                        icon = { CompRatioGlyph(modifier = Modifier.size(12.dp)) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )

                    // 3) ATTACK (log 0.1..100 ms)
                    val atkNorm = (ln(attackMs.coerceIn(0.1f, 100f) / 0.1f) / ln(1000f)).coerceIn(0f, 1f)
                    CompVerticalFaderCard(
                        label = "ATTACK",
                        valueText = if (attackMs < 1f) String.format("%.1fms", attackMs) else "${attackMs.roundToInt()}ms",
                        ticks = listOf("100", "50", "10", "1", "0.1"),
                        norm = atkNorm,
                        onNormChange = { n -> onAttack((0.1f * exp(n * ln(1000f))).coerceIn(0.1f, 100f)) },
                        icon = { CompAttackGlyph(modifier = Modifier.size(12.dp)) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )

                    // 4) RELEASE (log 10..500 ms)
                    val relNorm = (ln(releaseMs.coerceIn(10f, 500f) / 10f) / ln(50f)).coerceIn(0f, 1f)
                    CompVerticalFaderCard(
                        label = "RELEASE",
                        valueText = "${releaseMs.roundToInt()}ms",
                        ticks = listOf("500", "250", "120", "50", "10"),
                        norm = relNorm,
                        onNormChange = { n -> onRelease((10f * exp(n * ln(50f))).coerceIn(10f, 500f)) },
                        icon = { CompReleaseGlyph(modifier = Modifier.size(12.dp)) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )

                    // 5) KNEE (0..24 dB)
                    val kneeNorm = (kneeDb / 24f).coerceIn(0f, 1f)
                    CompVerticalFaderCard(
                        label = "KNEE",
                        valueText = "${kneeDb.roundToInt()}dB",
                        ticks = listOf("24", "16", "12", "6", "0"),
                        norm = kneeNorm,
                        onNormChange = { n -> onKnee((n * 24f).coerceIn(0f, 24f)) },
                        icon = { CompKneeGlyph(modifier = Modifier.size(12.dp)) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )

                    // 6) MAKEUP (-12..+12 dB)
                    val mkNorm = ((makeupDb + 12f) / 24f).coerceIn(0f, 1f)
                    CompVerticalFaderCard(
                        label = "MAKEUP",
                        valueText = (if (makeupDb >= 0f) "+" else "") + String.format("%.1f", makeupDb),
                        ticks = listOf("+12", "+6", "0", "-6", "-12"),
                        norm = mkNorm,
                        onNormChange = { n -> onMakeup((-12f + n * 24f).coerceIn(-12f, 12f)) },
                        icon = { CompMakeupGlyph(modifier = Modifier.size(12.dp)) },
                        bipolarCenter = true,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }

            // ── 4. SLEEK BOTTOM BAR (29dp): Horizontal IN/OUT Meters + MIX (DRY↔WET) + BYPASS ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(29.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompHorizontalMeter(label = "IN", level = peakLevel, dbText = inDbText)
                CompHorizontalMeter(label = "OUT", level = outLevel, dbText = outDbText)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text("MIX", fontSize = 6.2.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB5A4A7))
                    Text(
                        text = "${(mix * 100f).roundToInt()}%",
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                // Glowing crimson MIX horizontal slider
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    val curOnMix by rememberUpdatedState(onMix)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .pointerInput(Unit) {
                                detectTapGestures { pos ->
                                    curOnMix((pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                                }
                            }
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures { change, _ ->
                                    change.consume()
                                    curOnMix((change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cy = size.height / 2f
                            val r = 5.5.dp.toPx()
                            val endX = (size.width - r).coerceAtLeast(r + 1f)
                            val tx = r + mix.coerceIn(0f, 1f) * (endX - r)
                            drawLine(Color(0xFF2D161B), Offset(r, cy), Offset(endX, cy), 3.6.dp.toPx(), StrokeCap.Round)
                            drawLine(CompRed.copy(0.35f), Offset(r, cy), Offset(tx, cy), 8.dp.toPx(), StrokeCap.Round)
                            drawLine(
                                Brush.horizontalGradient(listOf(Color(0xFFC81E2B), CompRed, CompRedBright)),
                                Offset(r, cy),
                                Offset(tx, cy),
                                3.4.dp.toPx(),
                                StrokeCap.Round
                            )
                            drawCircle(CompRed.copy(0.45f), r + 2.5.dp.toPx(), Offset(tx, cy))
                            drawCircle(Color.White, r, Offset(tx, cy))
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("DRY", fontSize = 5.6.sp, color = Color(0xFFA08E92))
                        Text("WET", fontSize = 5.6.sp, color = Color(0xFFA08E92))
                    }
                }

                // BYPASS toggle pill
                val bypassed = !enabled
                Row(
                    modifier = Modifier
                        .height(25.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (bypassed) Color(0xFF332612) else Color(0xFF241115))
                        .border(
                            width = 1.dp,
                            color = if (bypassed) Color(0xFFE0B44A) else CompRed.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(6.dp)
                        )
                        .clickable(onClick = onToggleEnabled)
                        .padding(horizontal = 12.dp)
                        .testTag("grand_comp_bypass_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (bypassed) Color(0xFFE0B44A) else CompRed)
                    )
                    Text(
                        text = if (bypassed) "BYPASSED" else "BYPASS",
                        fontSize = 7.8.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = if (bypassed) Color(0xFFE0B44A) else Color(0xFFF5D8DA)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompressorTransferGraph(
    thresholdDb: Float,
    ratio: Float,
    kneeDb: Float,
    enabled: Boolean,
    onThresholdChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val curOnThresh by rememberUpdatedState(onThresholdChange)
    val textMeasurer = rememberTextMeasurer()
    var isDragging by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                Brush.verticalGradient(listOf(Color(0xFF170D12), Color(0xFF100A0E), Color(0xFF0A080C)))
            )
            .border(0.9.dp, Color(0xFF472127), RoundedCornerShape(8.dp))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { pos ->
                        val padL = 28.dp.toPx()
                        val padR = 12.dp.toPx()
                        val gw = (size.width - padL - padR).coerceAtLeast(1f)
                        val nx = ((pos.x - padL) / gw).coerceIn(0f, 1f)
                        curOnThresh((-60f + nx * 60f).coerceIn(-48f, 0f))
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { isDragging = true },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onDrag = { change, _ ->
                            change.consume()
                            val padL = 28.dp.toPx()
                            val padR = 12.dp.toPx()
                            val gw = (size.width - padL - padR).coerceAtLeast(1f)
                            val nx = ((change.position.x - padL) / gw).coerceIn(0f, 1f)
                            curOnThresh((-60f + nx * 60f).coerceIn(-48f, 0f))
                        }
                    )
                }
        ) {
            val padL = 28.dp.toPx()
            val padR = 12.dp.toPx()
            val padT = 13.dp.toPx()
            val padB = 15.dp.toPx()
            val gw = (size.width - padL - padR).coerceAtLeast(1f)
            val gh = (size.height - padT - padB).coerceAtLeast(1f)

            fun dbToX(db: Float): Float = padL + ((db.coerceIn(-60f, 0f) + 60f) / 60f) * gw
            fun dbToY(db: Float): Float = padT + (1f - (db.coerceIn(-60f, 0f) + 60f) / 60f) * gh

            // OUTPUT / INPUT small axis headers
            val outLbl = textMeasurer.measure("OUTPUT", TextStyle(color = Color(0xFFB5A0A4), fontSize = 5.4.sp, fontWeight = FontWeight.Bold))
            drawText(outLbl, topLeft = Offset(3.dp.toPx(), 2.dp.toPx()))
            val inLbl = textMeasurer.measure("INPUT", TextStyle(color = Color(0xFFB5A0A4), fontSize = 5.4.sp, fontWeight = FontWeight.Bold))
            drawText(inLbl, topLeft = Offset(padL + gw / 2f - inLbl.size.width / 2f, padT + gh + 3.dp.toPx()))

            // Grid lines & labels (-60 .. 0 dB)
            listOf(0f, -6f, -12f, -24f, -36f, -48f, -60f).forEach { db ->
                val y = dbToY(db)
                drawLine(CompGridLine.copy(alpha = 0.7f), Offset(padL, y), Offset(padL + gw, y), 0.7.dp.toPx())
                val tm = textMeasurer.measure(
                    "${db.toInt()}",
                    TextStyle(color = Color(0xFF9C8489), fontSize = 6.2.sp, fontFamily = JetBrainsMonoFont)
                )
                drawText(tm, topLeft = Offset(padL - tm.size.width - 4.dp.toPx(), y - tm.size.height / 2f))
            }
            listOf(-60f, -48f, -36f, -24f, -12f, 0f).forEach { db ->
                val x = dbToX(db)
                drawLine(CompGridLine.copy(alpha = 0.6f), Offset(x, padT), Offset(x, padT + gh), 0.7.dp.toPx())
                if (db != -30f) {
                    val tm = textMeasurer.measure(
                        "${db.toInt()}",
                        TextStyle(color = Color(0xFF9C8489), fontSize = 6.sp, fontFamily = JetBrainsMonoFont)
                    )
                    val tx = (x - tm.size.width / 2f).coerceIn(padL, size.width - tm.size.width - 2.dp.toPx())
                    if (db == -60f || db == -48f || db == -12f || db == 0f) {
                        drawText(tm, topLeft = Offset(tx, padT + gh + 2.dp.toPx()))
                    }
                }
            }

            // Faint 1:1 unity diagonal reference
            drawLine(
                color = Color(0x28FFFFFF),
                start = Offset(dbToX(-60f), dbToY(-60f)),
                end = Offset(dbToX(0f), dbToY(0f)),
                strokeWidth = 0.8.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
            )

            // Soft-knee static compression transfer curve (ALWAYS shows real threshold/ratio/knee!)
            val clampedThresh = thresholdDb.coerceIn(-48f, 0f)
            val safeRatio = ratio.coerceIn(1f, 20f)
            val halfKnee = kneeDb.coerceIn(0f, 24f) / 2f
            val curvePath = Path()
            val fillPath = Path()
            val steps = 96
            for (i in 0..steps) {
                val xDb = -60f + (i.toFloat() / steps) * 60f
                val over = xDb - clampedThresh
                val yDb = when {
                    halfKnee > 0.1f && over > -halfKnee && over < halfKnee -> {
                        val term = over + halfKnee
                        xDb + (1f / safeRatio - 1f) * (term * term) / (4f * halfKnee)
                    }
                    over >= halfKnee -> clampedThresh + over / safeRatio
                    else -> xDb
                }
                val px = dbToX(xDb)
                val py = dbToY(yDb)
                if (i == 0) {
                    curvePath.moveTo(px, py)
                    fillPath.moveTo(px, padT + gh)
                    fillPath.lineTo(px, py)
                } else {
                    curvePath.lineTo(px, py)
                    fillPath.lineTo(px, py)
                }
            }
            fillPath.lineTo(dbToX(0f), padT + gh)
            fillPath.close()

            val activeCol = if (enabled) CompRed else CompRed.copy(alpha = 0.45f)
            drawPath(
                fillPath,
                Brush.verticalGradient(listOf(activeCol.copy(alpha = 0.22f), Color.Transparent), padT, padT + gh)
            )
            drawPath(curvePath, activeCol.copy(alpha = 0.35f), style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
            drawPath(
                curvePath,
                if (enabled) Brush.horizontalGradient(listOf(CompRed, CompRedBright, CompRedSoft))
                else Brush.horizontalGradient(listOf(Color(0xFF8C5559), Color(0xFF8C5559))),
                style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round)
            )

            // Threshold draggable node + dashed crosshairs + pill badge
            val tx = dbToX(clampedThresh)
            val ty = dbToY(clampedThresh)
            val dash = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
            drawLine(activeCol.copy(alpha = if (isDragging) 0.75f else 0.48f), Offset(tx, ty), Offset(tx, padT + gh), 0.9.dp.toPx(), pathEffect = dash)
            drawLine(activeCol.copy(alpha = if (isDragging) 0.75f else 0.48f), Offset(padL, ty), Offset(tx, ty), 0.9.dp.toPx(), pathEffect = dash)

            drawCircle(activeCol.copy(alpha = if (isDragging) 0.48f else 0.32f), if (isDragging) 14.dp.toPx() else 11.dp.toPx(), Offset(tx, ty))
            drawCircle(activeCol, 6.2.dp.toPx(), Offset(tx, ty))
            drawCircle(Color.White, 6.2.dp.toPx(), Offset(tx, ty), style = Stroke(1.4.dp.toPx()))

            val badgeText = "${clampedThresh.roundToInt()} dB\nTHRESHOLD"
            val tm = textMeasurer.measure(
                badgeText,
                TextStyle(
                    color = Color.White,
                    fontSize = 6.sp,
                    lineHeight = 7.sp,
                    fontFamily = JetBrainsMonoFont,
                    fontWeight = FontWeight.Bold
                )
            )
            val bw = tm.size.width + 8.dp.toPx()
            val bh = tm.size.height + 4.dp.toPx()
            val bx = (tx - bw / 2f).coerceIn(padL + 2.dp.toPx(), padL + gw - bw - 2.dp.toPx())
            val by = (ty - bh - 10.dp.toPx()).coerceAtLeast(padT + 1.dp.toPx())
            drawRoundRect(Color(0xE0140A0D), Offset(bx, by), Size(bw, bh), CornerRadius(4.dp.toPx()))
            drawRoundRect(activeCol.copy(alpha = 0.8f), Offset(bx, by), Size(bw, bh), CornerRadius(4.dp.toPx()), style = Stroke(0.8.dp.toPx()))
            drawText(tm, topLeft = Offset(bx + 4.dp.toPx(), by + 2.dp.toPx()))
        }
    }
}

@Composable
private fun GainReductionMeterCard(
    grDb: Float,
    grText: String,
    modifier: Modifier = Modifier
) {
    val norm = (grDb / 20f).coerceIn(0f, 1f)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF1F0E13), Color(0xFF110A0D))))
            .border(0.9.dp, CompRed.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
            .padding(horizontal = 5.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text("GR", fontSize = 7.8.sp, fontWeight = FontWeight.Bold, color = CompRedBright, lineHeight = 8.sp)

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 3.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                listOf("0", "-2", "-4", "-6", "-10", "-20").forEach { lbl ->
                    Text(lbl, fontSize = 5.6.sp, fontFamily = JetBrainsMonoFont, color = Color(0xFFAA9297), lineHeight = 6.sp)
                }
            }
            Canvas(
                modifier = Modifier
                    .width(12.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF0A080C))
                    .border(0.6.dp, Color(0xFF3E1F24), RoundedCornerShape(3.dp))
                    .padding(1.5.dp)
            ) {
                // Downward hanging GR glow bar from 0 dB top!
                val fillH = size.height * norm
                if (fillH > 1f) {
                    drawRoundRect(
                        color = CompRed.copy(alpha = 0.35f),
                        topLeft = Offset(-1.dp.toPx(), 0f),
                        size = Size(size.width + 2.dp.toPx(), fillH),
                        cornerRadius = CornerRadius(2.dp.toPx())
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(CompRedSoft, CompRed, Color(0xFFB51B26))),
                        topLeft = Offset(0f, 0f),
                        size = Size(size.width, fillH),
                        cornerRadius = CornerRadius(1.5.dp.toPx())
                    )
                }
                // Subtle horizontal tick lines
                for (i in 1..5) {
                    val ty = size.height * i / 6f
                    drawLine(Color(0x35FFFFFF), Offset(0f, ty), Offset(size.width, ty), 0.7f)
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(grText, fontFamily = JetBrainsMonoFont, fontSize = 7.4.sp, fontWeight = FontWeight.Bold, color = Color.White, lineHeight = 8.sp)
            Text("GAIN RED.", fontSize = 4.6.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFB5A0A4), lineHeight = 5.sp)
        }
    }
}

@Composable
private fun CompVerticalFaderCard(
    label: String,
    valueText: String,
    ticks: List<String>,
    norm: Float,
    onNormChange: (Float) -> Unit,
    icon: @Composable () -> Unit,
    bipolarCenter: Boolean = false,
    modifier: Modifier = Modifier
) {
    val curNorm by rememberUpdatedState(norm)
    val curOnNorm by rememberUpdatedState(onNormChange)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF1A1217), Color(0xFF100C10))))
            .border(0.8.dp, Color(0xFF3E2228), RoundedCornerShape(8.dp))
    ) {
        // Subtle crimson top rim accent
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, CompRed.copy(alpha = 0.75f), Color.Transparent)))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 3.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Card Header: Tiny crimson icon + live bold readout
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                icon()
                Text(
                    text = valueText,
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 6.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = CompRedBright,
                    maxLines = 1
                )
            }

            // Tall Fader Row (Scale ticks + generous vertical crimson fader)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    ticks.forEach { t ->
                        Text(t, fontSize = 5.4.sp, fontFamily = JetBrainsMonoFont, color = Color(0xFF9C898E), maxLines = 1)
                    }
                }
                Spacer(Modifier.width(3.dp))
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .fillMaxHeight()
                        .pointerInput(Unit) {
                            detectTapGestures { pos ->
                                val padV = 9.dp.toPx()
                                val usable = (size.height - padV * 2).coerceAtLeast(1f)
                                val frac = (1f - (pos.y - padV) / usable).coerceIn(0f, 1f)
                                curOnNorm(frac)
                            }
                        }
                        .pointerInput(Unit) {
                            detectVerticalDragGestures { change, dragAmount ->
                                change.consume()
                                val padV = 9.dp.toPx()
                                val usable = (size.height - padV * 2).coerceAtLeast(1f)
                                val next = (curNorm - dragAmount / usable).coerceIn(0f, 1f)
                                curOnNorm(next)
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val padV = 9.dp.toPx()
                        val usableH = (size.height - padV * 2).coerceAtLeast(1f)
                        val cy = padV + (1f - norm.coerceIn(0f, 1f)) * usableH
                        val anchorY = if (bipolarCenter) padV + usableH / 2f else size.height - padV

                        // Dark recessed track
                        drawLine(Color(0xFF28171C), Offset(cx, padV), Offset(cx, size.height - padV), 3.8.dp.toPx(), StrokeCap.Round)
                        // Subtle tick marks
                        for (t in 0..4) {
                            val ty = padV + t * usableH / 4f
                            drawLine(Color(0xFF472830), Offset(cx - 8.dp.toPx(), ty), Offset(cx - 4.dp.toPx(), ty), 0.7.dp.toPx())
                            drawLine(Color(0xFF472830), Offset(cx + 4.dp.toPx(), ty), Offset(cx + 8.dp.toPx(), ty), 0.7.dp.toPx())
                        }
                        // Active crimson glow fill
                        drawLine(CompRed.copy(alpha = 0.42f), Offset(cx, anchorY), Offset(cx, cy), 5.5.dp.toPx(), StrokeCap.Round)
                        drawLine(CompRed, Offset(cx, anchorY), Offset(cx, cy), 2.8.dp.toPx(), StrokeCap.Round)

                        // Glowing crimson rectangular fader cap
                        val capW = 14.dp.toPx()
                        val capH = 16.dp.toPx()
                        drawRoundRect(
                            color = CompRed.copy(alpha = 0.36f),
                            topLeft = Offset(cx - capW / 2f - 2.dp.toPx(), cy - capH / 2f - 2.dp.toPx()),
                            size = Size(capW + 4.dp.toPx(), capH + 4.dp.toPx()),
                            cornerRadius = CornerRadius(4.dp.toPx())
                        )
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(CompRedBright, CompRed, Color(0xFFB51B26))),
                            topLeft = Offset(cx - capW / 2f, cy - capH / 2f),
                            size = Size(capW, capH),
                            cornerRadius = CornerRadius(3.dp.toPx())
                        )
                        drawLine(
                            Color.White.copy(alpha = 0.9f),
                            Offset(cx - 4.dp.toPx(), cy),
                            Offset(cx + 4.dp.toPx(), cy),
                            1.3.dp.toPx(),
                            StrokeCap.Round
                        )
                    }
                }
            }

            // Bottom parameter label
            Text(
                text = label,
                fontSize = 6.2.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
                color = Color(0xFFD9C5C8),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CompHorizontalMeter(label: String, level: Float, dbText: String) {
    val norm = level.coerceIn(0f, 1f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(label, fontSize = 5.4.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB5A4A7), lineHeight = 6.sp)
        Canvas(
            modifier = Modifier
                .width(42.dp)
                .height(9.dp)
        ) {
            val segs = 10
            val gap = 1.4.dp.toPx()
            val segW = (size.width - gap * (segs - 1)) / segs
            val lit = (norm * segs).roundToInt()
            val rowH = (size.height - 1.5.dp.toPx()) / 2f
            for (i in 0 until segs) {
                val x = i * (segW + gap)
                val col = when {
                    i >= 9 -> CompRed
                    i >= 7 -> CompYellow
                    else -> CompGreen
                }
                val c = if (i < lit) col else Color(0xFF221A1D)
                drawRect(c, Offset(x, 0f), Size(segW, rowH))
                drawRect(c, Offset(x, rowH + 1.5.dp.toPx()), Size(segW, rowH))
            }
        }
        Text(dbText, fontFamily = JetBrainsMonoFont, fontSize = 5.8.sp, color = Color(0xFFD1BFC2), lineHeight = 6.5.sp)
    }
}

// ── Custom Crimson Vector Glyphs Matching Reference Photo ──

@Composable
private fun CompressorBadgeGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val heights = floatArrayOf(0.25f, 0.48f, 0.85f, 0.62f, 0.96f, 0.70f, 0.42f, 0.28f)
        val step = w / (heights.size + 1)
        heights.forEachIndexed { i, hf ->
            val x = step * (i + 1)
            val bh = h * hf * 0.78f
            drawLine(CompRedBright, Offset(x, (h - bh) / 2f), Offset(x, (h + bh) / 2f), 1.6.dp.toPx(), StrokeCap.Round)
        }
        // Signature diagonal slash across waveform
        drawLine(CompRedSoft, Offset(w * 0.14f, h * 0.86f), Offset(w * 0.86f, h * 0.14f), 1.5.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
private fun CompThresholdGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cy = size.height / 2f
        drawLine(CompRedSoft, Offset(1f, cy), Offset(size.width - 2.dp.toPx(), cy), 1.2.dp.toPx(), StrokeCap.Round)
        drawLine(CompRedSoft, Offset(size.width - 5.dp.toPx(), cy - 3.dp.toPx()), Offset(size.width - 1.5.dp.toPx(), cy), 1.2.dp.toPx(), StrokeCap.Round)
        drawLine(CompRedSoft, Offset(size.width - 5.dp.toPx(), cy + 3.dp.toPx()), Offset(size.width - 1.5.dp.toPx(), cy), 1.2.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
private fun CompRatioGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width; val h = size.height
        drawRect(CompRedSoft.copy(0.6f), Offset(1.dp.toPx(), 1.dp.toPx()), Size(w - 2.dp.toPx(), h - 2.dp.toPx()), style = Stroke(0.9.dp.toPx()))
        drawLine(CompRedSoft, Offset(1.dp.toPx(), h - 1.dp.toPx()), Offset(w * 0.55f, h * 0.42f), 1.2.dp.toPx(), StrokeCap.Round)
        drawLine(CompRedSoft, Offset(w * 0.55f, h * 0.42f), Offset(w - 1.dp.toPx(), h * 0.25f), 1.2.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
private fun CompAttackGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width; val h = size.height
        val p = Path().apply {
            moveTo(w * 0.1f, h * 0.8f)
            lineTo(w * 0.35f, h * 0.22f)
            lineTo(w * 0.9f, h * 0.22f)
        }
        drawPath(p, CompRedSoft, style = Stroke(1.3.dp.toPx(), cap = StrokeCap.Round))
        drawLine(CompRed, Offset(w * 0.2f, h * 0.9f), Offset(w * 0.72f, h * 0.12f), 1.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
private fun CompReleaseGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width; val h = size.height
        val p = Path().apply {
            moveTo(w * 0.1f, h * 0.22f)
            lineTo(w * 0.45f, h * 0.22f)
            lineTo(w * 0.9f, h * 0.8f)
        }
        drawPath(p, CompRedSoft, style = Stroke(1.3.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
private fun CompKneeGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width; val h = size.height
        val p = Path().apply {
            moveTo(w * 0.1f, h * 0.82f)
            quadraticTo(w * 0.45f, h * 0.82f, w * 0.55f, h * 0.5f)
            quadraticTo(w * 0.65f, h * 0.22f, w * 0.9f, h * 0.18f)
        }
        drawPath(p, CompRedSoft, style = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
private fun CompMakeupGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width; val h = size.height
        val hs = floatArrayOf(0.35f, 0.55f, 0.78f, 0.95f)
        hs.forEachIndexed { i, hf ->
            val x = w * (0.15f + i * 0.22f)
            drawLine(CompRedSoft, Offset(x, h * 0.9f), Offset(x, h * (0.9f - hf * 0.75f)), 1.6.dp.toPx(), StrokeCap.Round)
        }
    }
}
