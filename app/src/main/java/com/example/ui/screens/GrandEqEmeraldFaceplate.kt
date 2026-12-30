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
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.roundToInt

private val EqBgTopLeft = Color(0xFF0E2630)
private val EqBgMid = Color(0xFF0B1C1E)
private val EqBgDeep = Color(0xFF070F12)
private val EqEmerald = Color(0xFF34F58C)
private val EqLime = Color(0xFFC5F53D)
private val EqMint = Color(0xFF2FF5C6)
private val EqBrightGreen = Color(0xFF55FFAC)
private val EqGridLine = Color(0xFF1E403B)

data class GrandEqBandUi(
    val id: Int,
    val label: String,
    val freqHz: Float,
    val gainDb: Float,
    val q: Float,
    val minFreq: Float,
    val maxFreq: Float,
    val accent: Color,
    val isShelf: Boolean = false,
    val isHighShelf: Boolean = false
)

private data class GrandEqPresetSpec(
    val name: String,
    val freqs: FloatArray,
    val gains: FloatArray,
    val qs: FloatArray
)

private val GRAND_EQ_PRESETS = listOf(
    GrandEqPresetSpec(
        "Vocal Clear",
        floatArrayOf(100f, 400f, 2500f, 10000f),
        floatArrayOf(2f, -1f, 1f, 3f),
        floatArrayOf(0.9f, 1.1f, 1.0f, 0.8f)
    ),
    GrandEqPresetSpec(
        "Warm Body",
        floatArrayOf(120f, 320f, 2200f, 8500f),
        floatArrayOf(3.5f, 1.5f, -1f, -0.5f),
        floatArrayOf(0.8f, 1.0f, 1.2f, 0.9f)
    ),
    GrandEqPresetSpec(
        "Air & Shine",
        floatArrayOf(90f, 450f, 3200f, 12000f),
        floatArrayOf(-1f, -2f, 2.5f, 5.5f),
        floatArrayOf(0.8f, 1.2f, 1.1f, 0.7f)
    ),
    GrandEqPresetSpec(
        "Cut Mud",
        floatArrayOf(85f, 300f, 2800f, 9500f),
        floatArrayOf(-2.5f, -4.5f, 1.5f, 2f),
        floatArrayOf(1.0f, 1.6f, 1.2f, 0.9f)
    ),
    GrandEqPresetSpec(
        "Bass Punch",
        floatArrayOf(75f, 250f, 1800f, 8000f),
        floatArrayOf(5f, -1.5f, 1f, 1.5f),
        floatArrayOf(0.9f, 1.4f, 1.0f, 0.8f)
    ),
    GrandEqPresetSpec(
        "Flat",
        floatArrayOf(100f, 400f, 2500f, 10000f),
        floatArrayOf(0f, 0f, 0f, 0f),
        floatArrayOf(0.9f, 1.0f, 1.0f, 0.8f)
    )
)

/**
 * Spacious, high-visibility Emerald-Green "Grand EQ" Faceplate:
 * - Balanced ~50/50 split between interactive parametric EQ graph and tall band fader cards
 *   so every fader has generous travel and every dB / Hz / Q value is crisp and easy to read.
 * - Graph ALWAYS displays and tracks live node & curve movement (even when bypassed, rendered dimmed
 *   with a clear BYPASSED badge) plus live horizontal/vertical crosshairs and pill readout on drag.
 */
@Composable
fun GrandEqEmeraldFaceplate(
    enabled: Boolean,
    trackName: String,
    peakLevel: Float,
    bands: List<GrandEqBandUi>,
    supportsFreqQEdit: Boolean = true,
    onToggleEnabled: () -> Unit,
    onBandChange: (bandIndex: Int, freqHz: Float, gainDb: Float, q: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var presetMenuOpen by remember { mutableStateOf(false) }
    var selectedPresetName by remember { mutableStateOf("Vocal Clear") }
    var mixWet by remember { mutableFloatStateOf(1f) }
    var activeBandIdx by remember { mutableIntStateOf(0) }

    val safeBands = if (bands.size >= 4) bands.take(4) else listOf(
        GrandEqBandUi(0, "LOW", 100f, 0f, 0.9f, 20f, 350f, EqEmerald, isShelf = true, isHighShelf = false),
        GrandEqBandUi(1, "LOW-MID", 400f, 0f, 1.1f, 120f, 1400f, EqLime),
        GrandEqBandUi(2, "HIGH-MID", 2500f, 0f, 1.0f, 700f, 7000f, EqMint),
        GrandEqBandUi(3, "HIGH", 10000f, 0f, 0.8f, 3000f, 20000f, EqBrightGreen, isShelf = true, isHighShelf = true)
    )

    // Snapshot of full-wet gains so dragging MIX (DRY↔WET) applies real wet/dry scaling in the DSP engine
    val rawGainsSnapshot = remember { mutableStateListOf(safeBands[0].gainDb, safeBands[1].gainDb, safeBands[2].gainDb, safeBands[3].gainDb) }
    val syncBandChange: (Int, Float, Float, Float) -> Unit = { idx, f, g, q ->
        if (idx in 0..3) {
            rawGainsSnapshot[idx] = if (mixWet > 0.05f) (g / mixWet).coerceIn(-12f, 12f) else g
        }
        onBandChange(idx, f, g, q)
    }

    val inDb = if (peakLevel <= 0.001f) "-∞ dB" else String.format("%.1f dB", 20f * log10(peakLevel.coerceAtLeast(0.001f)))
    val avgBoost = safeBands.map { it.gainDb }.average().toFloat()
    val outLevel = (peakLevel * if (enabled) (1f + avgBoost * 0.025f) else 1f).coerceIn(0f, 1f)
    val outDb = if (outLevel <= 0.001f) "-∞ dB" else String.format("%.1f dB", 20f * log10(outLevel.coerceAtLeast(0.001f)))

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(EqBgTopLeft, EqBgMid, EqBgDeep),
                    center = Offset(0.35f, 0.2f),
                    radius = 1200f
                )
            )
    ) {
        // Subtle ambient emerald top rim & corner glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(
                        EqEmerald.copy(0.10f),
                        EqEmerald.copy(0.60f),
                        EqMint.copy(0.35f),
                        EqEmerald.copy(0.60f),
                        EqEmerald.copy(0.10f)
                    )
                ),
                start = Offset(0f, 1.dp.toPx()),
                end = Offset(w, 1.dp.toPx()),
                strokeWidth = 2.dp.toPx()
            )
            drawCircle(
                Brush.radialGradient(listOf(EqEmerald.copy(0.16f), Color.Transparent), Offset(w * 0.08f, h * 0.14f), h * 0.35f),
                radius = h * 0.35f,
                center = Offset(w * 0.08f, h * 0.14f)
            )
            drawCircle(
                Brush.radialGradient(listOf(EqEmerald.copy(0.14f), Color.Transparent), Offset(w * 0.88f, h * 0.12f), h * 0.28f),
                radius = h * 0.28f,
                center = Offset(w * 0.88f, h * 0.12f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // ── 1. SLIM HEADER ROW (35dp — leaves maximum vertical space for graph + tall faders) ──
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
                            .shadow(8.dp, RoundedCornerShape(8.dp), ambientColor = EqEmerald, spotColor = EqEmerald)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF10332C), Color(0xFF0A1F1D))))
                            .border(1.1.dp, EqEmerald.copy(alpha = 0.75f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        EqBarsBadgeGlyph(modifier = Modifier.size(20.dp))
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) { append("Grand ") }
                                withStyle(SpanStyle(color = EqEmerald, fontWeight = FontWeight.Bold)) { append("EQ") }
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
                                text = "Shape your sound • Cut mud, boost air",
                                fontSize = 7.4.sp,
                                color = Color(0xFF9EB5AE),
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
                                        .shadow(4.dp, CircleShape, ambientColor = EqEmerald, spotColor = EqEmerald)
                                        .clip(CircleShape)
                                        .background(if (enabled) EqEmerald else EqLime)
                                )
                                Text(
                                    text = if (enabled) trackName else "$trackName • BYPASSED",
                                    fontSize = 7.8.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (enabled) EqEmerald else EqLime,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Glowing Emerald "Preset:" Selector Box
                Box {
                    Row(
                        modifier = Modifier
                            .height(31.dp)
                            .shadow(8.dp, RoundedCornerShape(8.dp), ambientColor = EqEmerald, spotColor = EqEmerald)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xE00C2B22), Color(0xE00A1F21))))
                            .border(1.2.dp, EqEmerald.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                            .clickable { presetMenuOpen = true }
                            .padding(horizontal = 8.dp)
                            .testTag("grand_eq_preset_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "EQ Preset",
                            tint = EqEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = selectedPresetName,
                            fontSize = 8.8.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Choose preset",
                            tint = EqEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = presetMenuOpen,
                        onDismissRequest = { presetMenuOpen = false },
                        modifier = Modifier
                            .background(Color(0xFF0C1B1B))
                            .border(0.9.dp, EqEmerald)
                    ) {
                        GRAND_EQ_PRESETS.forEach { preset ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = preset.name,
                                        fontSize = 11.sp,
                                        fontWeight = if (preset.name == selectedPresetName) FontWeight.Bold else FontWeight.Normal,
                                        color = if (preset.name == selectedPresetName) EqEmerald else TextPrimary
                                    )
                                },
                                onClick = {
                                    presetMenuOpen = false
                                    selectedPresetName = preset.name
                                    mixWet = 1f
                                    safeBands.forEachIndexed { idx, b ->
                                        rawGainsSnapshot[idx] = preset.gains[idx]
                                        onBandChange(
                                            idx,
                                            preset.freqs[idx].coerceIn(b.minFreq, b.maxFreq),
                                            preset.gains[idx],
                                            preset.qs[idx]
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // ── 2. SIDE-BY-SIDE PRO LAYOUT: Tall Interactive Graph (Left) + 4 HUGE Full-Height Faders (Right) ──
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GrandEqCurveGraph(
                    bands = safeBands,
                    activeBandIdx = activeBandIdx,
                    enabled = enabled,
                    supportsFreqQEdit = supportsFreqQEdit,
                    onSelectBand = { activeBandIdx = it },
                    onDragBand = { idx, f, g ->
                        val b = safeBands[idx]
                        syncBandChange(idx, f, g, b.q)
                    },
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight()
                )

                Row(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    safeBands.forEachIndexed { idx, band ->
                        GrandEqBandCard(
                            band = band,
                            active = activeBandIdx == idx,
                            onSelect = { activeBandIdx = idx },
                            onGainChange = { newG ->
                                activeBandIdx = idx
                                syncBandChange(idx, band.freqHz, newG.coerceIn(-12f, 12f), band.q)
                            },
                            onQChange = { newQ ->
                                activeBandIdx = idx
                                if (supportsFreqQEdit) {
                                    syncBandChange(idx, band.freqHz, band.gainDb, newQ.coerceIn(0.3f, 8.0f))
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }

            // ── 4. SLEEK BOTTOM ROW (29dp): Horizontal IN/OUT Meters + MIX (DRY↔WET) + BYPASS ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(29.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalLedMeterBlock(label = "IN", level = peakLevel, dbText = inDb)
                HorizontalLedMeterBlock(label = "OUT", level = outLevel, dbText = outDb)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text("MIX", fontSize = 6.2.sp, fontWeight = FontWeight.Bold, color = Color(0xFF9EB5AE))
                    Text(
                        text = "${(mixWet * 100f).roundToInt()}%",
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                // Glowing emerald MIX horizontal slider
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    val curSetMix by rememberUpdatedState<(Float) -> Unit>({ v ->
                        val clamped = v.coerceIn(0f, 1f)
                        mixWet = clamped
                        safeBands.forEachIndexed { idx, b ->
                            onBandChange(idx, b.freqHz, (rawGainsSnapshot[idx] * clamped).coerceIn(-12f, 12f), b.q)
                        }
                    })
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .pointerInput(Unit) {
                                detectTapGestures { pos ->
                                    curSetMix((pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                                }
                            }
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures { change, _ ->
                                    change.consume()
                                    curSetMix((change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cy = size.height / 2f
                            val r = 5.5.dp.toPx()
                            val endX = (size.width - r).coerceAtLeast(r + 1f)
                            val tx = r + mixWet.coerceIn(0f, 1f) * (endX - r)
                            drawLine(Color(0xFF142A27), Offset(r, cy), Offset(endX, cy), 3.6.dp.toPx(), StrokeCap.Round)
                            drawLine(EqEmerald.copy(0.35f), Offset(r, cy), Offset(tx, cy), 8.dp.toPx(), StrokeCap.Round)
                            drawLine(
                                Brush.horizontalGradient(listOf(EqMint, EqEmerald, EqBrightGreen)),
                                Offset(r, cy),
                                Offset(tx, cy),
                                3.4.dp.toPx(),
                                StrokeCap.Round
                            )
                            drawCircle(EqEmerald.copy(0.45f), r + 2.5.dp.toPx(), Offset(tx, cy))
                            drawCircle(Color.White, r, Offset(tx, cy))
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("DRY", fontSize = 5.6.sp, color = Color(0xFF8AA8A0))
                        Text("WET", fontSize = 5.6.sp, color = Color(0xFF8AA8A0))
                    }
                }

                // BYPASS / ON toggle pill
                val bypassed = !enabled
                Row(
                    modifier = Modifier
                        .height(25.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (bypassed) Color(0xFF332612) else Color(0xFF0E261E))
                        .border(
                            width = 1.dp,
                            color = if (bypassed) EqLime else EqEmerald.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(6.dp)
                        )
                        .clickable(onClick = onToggleEnabled)
                        .padding(horizontal = 12.dp)
                        .testTag("grand_eq_bypass_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (bypassed) EqLime else EqEmerald)
                    )
                    Text(
                        text = if (bypassed) "BYPASSED" else "BYPASS",
                        fontSize = 7.8.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = if (bypassed) EqLime else Color(0xFFD5F5E7)
                    )
                }
            }
        }
    }
}

@Composable
private fun GrandEqCurveGraph(
    bands: List<GrandEqBandUi>,
    activeBandIdx: Int,
    enabled: Boolean,
    supportsFreqQEdit: Boolean,
    onSelectBand: (Int) -> Unit,
    onDragBand: (Int, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val curBands by rememberUpdatedState(bands)
    val curOnDrag by rememberUpdatedState(onDragBand)
    val curOnSelect by rememberUpdatedState(onSelectBand)
    val textMeasurer = rememberTextMeasurer()
    var draggedIdx by remember { mutableIntStateOf(-1) }

    val minLog = ln(20f)
    val maxLog = ln(20000f)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A161D), Color(0xFF0A1B1A), Color(0xFF071213))
                )
            )
            .border(0.9.dp, Color(0xFF204843), RoundedCornerShape(8.dp))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                // Tap anywhere on the graph to jump the nearest node directly to that frequency & dB
                .pointerInput(supportsFreqQEdit) {
                    detectTapGestures { pos ->
                        val padL = 28.dp.toPx()
                        val padR = 12.dp.toPx()
                        val padT = 13.dp.toPx()
                        val padB = 15.dp.toPx()
                        val gw = (size.width - padL - padR).coerceAtLeast(1f)
                        val gh = (size.height - padT - padB).coerceAtLeast(1f)

                        var bestIdx = 0
                        var bestDist = Float.MAX_VALUE
                        curBands.forEachIndexed { idx, b ->
                            val nx = ((ln(b.freqHz.coerceIn(20f, 20000f)) - minLog) / (maxLog - minLog)).coerceIn(0f, 1f)
                            val px = padL + nx * gw
                            val py = padT + ((12f - b.gainDb.coerceIn(-12f, 12f)) / 24f) * gh
                            val d = hypot(pos.x - px, pos.y - py)
                            if (d < bestDist) {
                                bestDist = d
                                bestIdx = idx
                            }
                        }
                        curOnSelect(bestIdx)
                        val b = curBands[bestIdx]
                        val nx = ((pos.x - padL) / gw).coerceIn(0f, 1f)
                        val newFreq = if (supportsFreqQEdit) {
                            exp(minLog + nx * (maxLog - minLog)).coerceIn(b.minFreq, b.maxFreq)
                        } else b.freqHz
                        val ny = ((pos.y - padT) / gh).coerceIn(0f, 1f)
                        val newGain = (12f - ny * 24f).coerceIn(-12f, 12f)
                        curOnDrag(bestIdx, newFreq, newGain)
                    }
                }
                // Drag any node smoothly up/down (dB) and left/right (Hz) with instant crosshair visual feedback
                .pointerInput(supportsFreqQEdit) {
                    detectDragGestures(
                        onDragStart = { start ->
                            val padL = 28.dp.toPx()
                            val padR = 12.dp.toPx()
                            val padT = 13.dp.toPx()
                            val padB = 15.dp.toPx()
                            val gw = (size.width - padL - padR).coerceAtLeast(1f)
                            val gh = (size.height - padT - padB).coerceAtLeast(1f)

                            var bestIdx = 0
                            var bestDist = Float.MAX_VALUE
                            curBands.forEachIndexed { idx, b ->
                                val nx = ((ln(b.freqHz.coerceIn(20f, 20000f)) - minLog) / (maxLog - minLog)).coerceIn(0f, 1f)
                                val px = padL + nx * gw
                                val py = padT + ((12f - b.gainDb.coerceIn(-12f, 12f)) / 24f) * gh
                                val d = hypot(start.x - px, start.y - py)
                                if (d < bestDist) {
                                    bestDist = d
                                    bestIdx = idx
                                }
                            }
                            draggedIdx = bestIdx
                            curOnSelect(bestIdx)
                        },
                        onDragEnd = { draggedIdx = -1 },
                        onDragCancel = { draggedIdx = -1 },
                        onDrag = { change, _ ->
                            val idx = draggedIdx
                            if (idx !in curBands.indices) return@detectDragGestures
                            change.consume()
                            val padL = 28.dp.toPx()
                            val padR = 12.dp.toPx()
                            val padT = 13.dp.toPx()
                            val padB = 15.dp.toPx()
                            val gw = (size.width - padL - padR).coerceAtLeast(1f)
                            val gh = (size.height - padT - padB).coerceAtLeast(1f)
                            val b = curBands[idx]
                            val nx = ((change.position.x - padL) / gw).coerceIn(0f, 1f)
                            val newFreq = if (supportsFreqQEdit) {
                                exp(minLog + nx * (maxLog - minLog)).coerceIn(b.minFreq, b.maxFreq)
                            } else b.freqHz
                            val ny = ((change.position.y - padT) / gh).coerceIn(0f, 1f)
                            val newGain = (12f - ny * 24f).coerceIn(-12f, 12f)
                            curOnDrag(idx, newFreq, newGain)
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

            fun freqToX(f: Float): Float =
                padL + ((ln(f.coerceIn(20f, 20000f)) - minLog) / (maxLog - minLog)) * gw

            fun dbToY(db: Float): Float =
                padT + ((12f - db.coerceIn(-15f, 15f)) / 24f) * gh

            val zeroY = dbToY(0f)

            // Horizontal dB grid + clear labels (+12, +6, 0, -6, -12)
            listOf(12f, 6f, 0f, -6f, -12f).forEach { db ->
                val y = dbToY(db)
                drawLine(
                    color = if (db == 0f) Color(0xFF337067) else EqGridLine.copy(alpha = 0.65f),
                    start = Offset(padL, y),
                    end = Offset(padL + gw, y),
                    strokeWidth = if (db == 0f) 1.2.dp.toPx() else 0.7.dp.toPx()
                )
                val label = if (db > 0) "+${db.toInt()}" else "${db.toInt()}"
                val tm = textMeasurer.measure(
                    label,
                    TextStyle(color = if (db == 0f) Color(0xFFCDEBE5) else Color(0xFF8AA8A2), fontSize = 6.8.sp, fontFamily = JetBrainsMonoFont, fontWeight = if (db == 0f) FontWeight.Bold else FontWeight.Normal)
                )
                drawText(tm, topLeft = Offset(padL - tm.size.width - 4.dp.toPx(), y - tm.size.height / 2f))
            }

            // Vertical log-frequency grid + labels
            listOf(
                20f to "20Hz", 50f to "50", 100f to "100", 200f to "200", 500f to "500",
                1000f to "1k", 2000f to "2k", 5000f to "5k", 10000f to "10k", 20000f to "20kHz"
            ).forEach { (f, lbl) ->
                val x = freqToX(f)
                drawLine(EqGridLine.copy(alpha = 0.55f), Offset(x, padT), Offset(x, padT + gh), 0.7.dp.toPx())
                val tm = textMeasurer.measure(
                    lbl,
                    TextStyle(color = Color(0xFF93B3AC), fontSize = 6.4.sp, fontFamily = JetBrainsMonoFont)
                )
                val tx = (x - tm.size.width / 2f).coerceIn(2f, size.width - tm.size.width - 2f)
                drawText(tm, topLeft = Offset(tx, padT + gh + 2.dp.toPx()))
            }

            // Real combined EQ response curve across log-frequency axis (ALWAYS reflects live node positions!)
            val steps = 128
            val curvePath = Path()
            val fillFromZeroPath = Path()
            for (i in 0..steps) {
                val frac = i.toFloat() / steps
                val freq = exp(minLog + frac * (maxLog - minLog))
                var dbSum = 0f
                bands.forEach { b ->
                    val logDist = ln(freq / b.freqHz.coerceAtLeast(20f))
                    dbSum += when {
                        b.isShelf && !b.isHighShelf -> {
                            val k = 1.6f * b.q.coerceIn(0.4f, 2f)
                            b.gainDb / (1f + exp(logDist * k))
                        }
                        b.isShelf && b.isHighShelf -> {
                            val k = 1.6f * b.q.coerceIn(0.4f, 2f)
                            b.gainDb / (1f + exp(-logDist * k))
                        }
                        else -> {
                            val sigma = (0.72f / b.q.coerceIn(0.35f, 4.5f))
                            b.gainDb * exp(-(logDist * logDist) / (2f * sigma * sigma))
                        }
                    }
                }
                val x = padL + frac * gw
                val y = dbToY(dbSum).coerceIn(padT, padT + gh)
                if (i == 0) {
                    curvePath.moveTo(x, y)
                    fillFromZeroPath.moveTo(x, zeroY)
                    fillFromZeroPath.lineTo(x, y)
                } else {
                    curvePath.lineTo(x, y)
                    fillFromZeroPath.lineTo(x, y)
                }
            }
            fillFromZeroPath.lineTo(padL + gw, zeroY)
            fillFromZeroPath.close()

            // Fill between 0 dB center line and curve so boosts AND cuts pop visually immediately
            drawPath(
                fillFromZeroPath,
                (if (enabled) EqEmerald else Color(0xFF7B9990)).copy(alpha = if (enabled) 0.20f else 0.10f)
            )
            val curveBrush = if (enabled) {
                Brush.horizontalGradient(listOf(EqEmerald, EqLime, EqMint, EqBrightGreen))
            } else {
                Brush.horizontalGradient(listOf(Color(0xFF6B8A82), Color(0xFF6B8A82)))
            }
            drawPath(
                curvePath,
                (if (enabled) EqEmerald else Color(0xFF6B8A82)).copy(alpha = if (enabled) 0.35f else 0.15f),
                style = Stroke(6.dp.toPx(), cap = StrokeCap.Round)
            )
            drawPath(curvePath, curveBrush, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))

            // Draw dashed crosshairs, vertical boost/cut stem from 0dB, glowing nodes, and pill readouts
            val dash = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
            bands.forEachIndexed { idx, b ->
                val nx = freqToX(b.freqHz)
                val ny = dbToY(b.gainDb).coerceIn(padT + 2.dp.toPx(), padT + gh - 2.dp.toPx())
                val isSel = idx == activeBandIdx
                val isDragging = idx == draggedIdx
                val col = if (enabled) b.accent else b.accent.copy(alpha = 0.55f)

                // Vertical boost/cut stem directly from 0 dB line to node (makes up/down movement unmistakable!)
                drawLine(
                    color = col.copy(alpha = if (isSel) 0.9f else 0.4f),
                    start = Offset(nx, zeroY),
                    end = Offset(nx, ny),
                    strokeWidth = if (isSel) 2.2.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Dashed guide down to frequency axis
                drawLine(
                    color = col.copy(alpha = if (isSel) 0.55f else 0.25f),
                    start = Offset(nx, ny),
                    end = Offset(nx, padT + gh),
                    strokeWidth = 0.9.dp.toPx(),
                    pathEffect = dash
                )

                // Active horizontal crosshair right to the dB axis when selected/dragging
                if (isSel || isDragging) {
                    drawLine(
                        color = col.copy(alpha = if (isDragging) 0.75f else 0.38f),
                        start = Offset(padL, ny),
                        end = Offset(padL + gw, ny),
                        strokeWidth = 0.9.dp.toPx(),
                        pathEffect = dash
                    )
                }

                // Glowing draggable node circle
                drawCircle(col.copy(alpha = if (isDragging) 0.45f else if (isSel) 0.32f else 0.20f), if (isDragging) 15.dp.toPx() else if (isSel) 12.dp.toPx() else 9.dp.toPx(), Offset(nx, ny))
                drawCircle(col, if (isDragging) 7.5.dp.toPx() else 6.5.dp.toPx(), Offset(nx, ny))
                drawCircle(Color.White, if (isDragging) 7.5.dp.toPx() else 6.5.dp.toPx(), Offset(nx, ny), style = Stroke(1.4.dp.toPx()))
                drawCircle(Color(0xFF0A1418).copy(alpha = 0.35f), 2.5.dp.toPx(), Offset(nx, ny))

                // Crisp dark pill readout so Hz & dB stay crystal-clear anywhere over the graph
                val pillText = "${formatEqFreq(b.freqHz)}  ${formatEqDb(b.gainDb)}"
                val tm = textMeasurer.measure(
                    pillText,
                    TextStyle(
                        color = if (isSel) col else Color.White,
                        fontSize = 6.5.sp,
                        fontFamily = JetBrainsMonoFont,
                        fontWeight = FontWeight.Bold
                    )
                )
                val pillW = tm.size.width + 8.dp.toPx()
                val pillH = tm.size.height + 4.dp.toPx()
                val px = (nx - pillW / 2f).coerceIn(padL + 2.dp.toPx(), padL + gw - pillW - 2.dp.toPx())
                val pyAbove = ny - pillH - 9.dp.toPx()
                val py = if (pyAbove >= padT) pyAbove else (ny + 9.dp.toPx()).coerceAtMost(padT + gh - pillH)
                drawRoundRect(
                    color = Color(0xD8081418),
                    topLeft = Offset(px, py),
                    size = Size(pillW, pillH),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )
                drawRoundRect(
                    color = col.copy(alpha = if (isSel) 0.85f else 0.4f),
                    topLeft = Offset(px, py),
                    size = Size(pillW, pillH),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                    style = Stroke(0.8.dp.toPx())
                )
                drawText(tm, topLeft = Offset(px + 4.dp.toPx(), py + 2.dp.toPx()))
            }
        }
    }
}

@Composable
private fun GrandEqBandCard(
    band: GrandEqBandUi,
    active: Boolean,
    onSelect: () -> Unit,
    onGainChange: (Float) -> Unit,
    onQChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val curGain by rememberUpdatedState(band.gainDb)
    val curOnGain by rememberUpdatedState(onGainChange)
    val curQ by rememberUpdatedState(band.q)
    val curOnQ by rememberUpdatedState(onQChange)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(
                Brush.verticalGradient(listOf(Color(0xFF112329), Color(0xFF0A1418)))
            )
            .border(
                width = if (active) 1.2.dp else 0.8.dp,
                color = if (active) band.accent.copy(alpha = 0.85f) else Color(0xFF234247),
                shape = RoundedCornerShape(9.dp)
            )
            .clickable(onClick = onSelect)
    ) {
        // Colored top accent glow bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(band.accent.copy(0.25f), band.accent, band.accent.copy(0.25f))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // Card Header: Filter Icon + Band Label + crisp Hz / dB readout
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    EqFilterShapeGlyph(band = band, modifier = Modifier.size(12.dp))
                    Text(
                        text = band.label,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                }
                Text(
                    text = "${formatEqFreq(band.freqHz)} • ${formatEqDb(band.gainDb)}",
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 6.6.sp,
                    lineHeight = 7.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = band.accent,
                    maxLines = 1
                )
            }

            // SUPER TALL Vertical Fader centered with crisp scale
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
                    Text("+12", fontSize = 5.8.sp, color = Color(0xFF93B3AC), fontFamily = JetBrainsMonoFont)
                    Text("+6", fontSize = 5.8.sp, color = Color(0xFF7E9994), fontFamily = JetBrainsMonoFont)
                    Text("0", fontSize = 5.8.sp, color = Color(0xFFD5F0EA), fontFamily = JetBrainsMonoFont, fontWeight = FontWeight.Bold)
                    Text("-6", fontSize = 5.8.sp, color = Color(0xFF7E9994), fontFamily = JetBrainsMonoFont)
                    Text("-12", fontSize = 5.8.sp, color = Color(0xFF93B3AC), fontFamily = JetBrainsMonoFont)
                }
                Spacer(Modifier.width(5.dp))
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .fillMaxHeight()
                        .pointerInput(Unit) {
                            detectTapGestures { pos ->
                                val padV = 9.dp.toPx()
                                val usable = (size.height - padV * 2).coerceAtLeast(1f)
                                val ny = ((pos.y - padV) / usable).coerceIn(0f, 1f)
                                curOnGain((12f - ny * 24f).coerceIn(-12f, 12f))
                            }
                        }
                        .pointerInput(Unit) {
                            detectVerticalDragGestures { change, dragAmount ->
                                change.consume()
                                val padV = 9.dp.toPx()
                                val usable = (size.height - padV * 2).coerceAtLeast(1f)
                                val deltaDb = -(dragAmount / usable) * 24f
                                curOnGain((curGain + deltaDb).coerceIn(-12f, 12f))
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val padV = 9.dp.toPx()
                        val usableH = (size.height - padV * 2).coerceAtLeast(1f)
                        val frac = ((12f - band.gainDb.coerceIn(-12f, 12f)) / 24f)
                        val cy = padV + frac * usableH
                        val midY = padV + usableH / 2f

                        drawLine(Color(0xFF172B2E), Offset(cx, padV), Offset(cx, size.height - padV), 4.2.dp.toPx(), StrokeCap.Round)
                        for (t in 0..4) {
                            val ty = padV + t * usableH / 4f
                            val tickLen = if (t == 2) 10.dp.toPx() else 7.dp.toPx()
                            drawLine(
                                color = if (t == 2) Color(0xFF66B3A4) else Color(0xFF2D4E4B),
                                start = Offset(cx - tickLen - 3.dp.toPx(), ty),
                                end = Offset(cx - 5.dp.toPx(), ty),
                                strokeWidth = if (t == 2) 1.dp.toPx() else 0.7.dp.toPx()
                            )
                            drawLine(
                                color = if (t == 2) Color(0xFF66B3A4) else Color(0xFF2D4E4B),
                                start = Offset(cx + 5.dp.toPx(), ty),
                                end = Offset(cx + tickLen + 3.dp.toPx(), ty),
                                strokeWidth = if (t == 2) 1.dp.toPx() else 0.7.dp.toPx()
                            )
                        }
                        drawLine(band.accent.copy(0.45f), Offset(cx, midY), Offset(cx, cy), 5.5.dp.toPx(), StrokeCap.Round)
                        drawLine(band.accent, Offset(cx, midY), Offset(cx, cy), 2.8.dp.toPx(), StrokeCap.Round)

                        val capW = 16.dp.toPx()
                        val capH = 18.dp.toPx()
                        drawRoundRect(
                            color = band.accent.copy(alpha = 0.36f),
                            topLeft = Offset(cx - capW / 2f - 2.dp.toPx(), cy - capH / 2f - 2.dp.toPx()),
                            size = Size(capW + 4.dp.toPx(), capH + 4.dp.toPx()),
                            cornerRadius = CornerRadius(4.dp.toPx())
                        )
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(band.accent, band.accent.copy(0.75f))),
                            topLeft = Offset(cx - capW / 2f, cy - capH / 2f),
                            size = Size(capW, capH),
                            cornerRadius = CornerRadius(3.dp.toPx())
                        )
                        drawLine(
                            Color.White.copy(0.92f),
                            Offset(cx - 4.8.dp.toPx(), cy),
                            Offset(cx + 4.8.dp.toPx(), cy),
                            1.4.dp.toPx(),
                            StrokeCap.Round
                        )
                    }
                }
            }

            // Compact clean Q arc knob row seated neatly at bottom
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val qNorm = ((band.q - 0.3f) / 7.7f).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .pointerInput(Unit) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                val next = (curQ - drag.y * 0.04f).coerceIn(0.3f, 8.0f)
                                curOnQ(next)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(24.dp)) {
                        val r = size.minDimension / 2f - 2.dp.toPx()
                        val c = Offset(size.width / 2f, size.height / 2f)
                        drawArc(Color(0xFF1D3233), 135f, 270f, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
                        drawArc(band.accent.copy(0.35f), 135f, (0.18f + qNorm * 0.82f) * 270f, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(4.8.dp.toPx(), cap = StrokeCap.Round))
                        drawArc(band.accent, 135f, (0.18f + qNorm * 0.82f) * 270f, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
                        drawCircle(Color(0xFF0E1A1D), r - 2.8.dp.toPx(), c)
                    }
                    Text("Q", fontSize = 6.2.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD5EDE8))
                }
                Text(
                    text = String.format("%.1f", band.q),
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 7.4.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun EqBarsBadgeGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cols = 5
        val heights = floatArrayOf(0.45f, 0.72f, 0.92f, 0.58f, 0.82f)
        val colGap = 1.6.dp.toPx()
        val colW = (size.width - colGap * (cols - 1)) / cols
        val rows = 5
        val rowGap = 1.4.dp.toPx()
        val rowH = (size.height - rowGap * (rows - 1)) / rows
        for (c in 0 until cols) {
            val activeRows = (heights[c] * rows).roundToInt().coerceAtLeast(1)
            for (r in 0 until activeRows) {
                val x = c * (colW + colGap)
                val y = size.height - (r + 1) * rowH - r * rowGap
                drawRoundRect(
                    color = if (r >= rows - 2) EqBrightGreen else EqEmerald,
                    topLeft = Offset(x, y),
                    size = Size(colW, rowH),
                    cornerRadius = CornerRadius(0.7.dp.toPx())
                )
            }
        }
    }
}

@Composable
private fun EqFilterShapeGlyph(band: GrandEqBandUi, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val p = Path()
        when {
            band.isShelf && !band.isHighShelf -> {
                p.moveTo(w * 0.1f, h * 0.25f)
                p.lineTo(w * 0.42f, h * 0.25f)
                p.cubicTo(w * 0.58f, h * 0.25f, w * 0.62f, h * 0.75f, w * 0.9f, h * 0.75f)
            }
            band.isShelf && band.isHighShelf -> {
                p.moveTo(w * 0.1f, h * 0.75f)
                p.cubicTo(w * 0.38f, h * 0.75f, w * 0.42f, h * 0.25f, w * 0.58f, h * 0.25f)
                p.lineTo(w * 0.9f, h * 0.25f)
            }
            else -> {
                p.moveTo(w * 0.08f, h * 0.75f)
                p.cubicTo(w * 0.3f, h * 0.75f, w * 0.35f, h * 0.22f, w * 0.5f, h * 0.22f)
                p.cubicTo(w * 0.65f, h * 0.22f, w * 0.7f, h * 0.75f, w * 0.92f, h * 0.75f)
            }
        }
        drawPath(p, band.accent, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
private fun HorizontalLedMeterBlock(label: String, level: Float, dbText: String) {
    val norm = level.coerceIn(0f, 1f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(label, fontSize = 5.4.sp, fontWeight = FontWeight.Bold, color = Color(0xFF9EB5AE), lineHeight = 6.sp)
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
                val col = if (i >= 8) EqLime else EqEmerald
                val c = if (i < lit) col else Color(0xFF162B29)
                drawRect(c, Offset(x, 0f), Size(segW, rowH))
                drawRect(c, Offset(x, rowH + 1.5.dp.toPx()), Size(segW, rowH))
            }
        }
        Text(dbText, fontFamily = JetBrainsMonoFont, fontSize = 5.8.sp, color = Color(0xFFB5CEC8), lineHeight = 6.5.sp)
    }
}

private fun formatEqFreq(freqHz: Float): String = when {
    freqHz >= 1000f -> {
        val k = freqHz / 1000f
        if (abs(k - k.roundToInt()) < 0.05f) "${k.roundToInt()}kHz" else String.format("%.1fkHz", k)
    }
    else -> "${freqHz.roundToInt()}Hz"
}

private fun formatEqDb(db: Float): String {
    val r = db.roundToInt()
    return if (r > 0) "+${r}dB" else "${r}dB"
}
