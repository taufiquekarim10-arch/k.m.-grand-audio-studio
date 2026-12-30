package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlin.math.*

// Shared Batch 2 compact footer bar matching the Emerald Luxury Edition chrome
@Composable
internal fun LuxuryBatch2FooterBar(
    outLevel: Float,
    brandTag: String,
    darkText: Boolean = false,
    allActive: Boolean = true,
    onToggleBypassAll: () -> Unit,
    onSave: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(
                if (darkText) Brush.horizontalGradient(listOf(Color(0xFFEDE3CE), Color(0xFFE3D5B8)))
                else Brush.horizontalGradient(listOf(Color(0xFF06271F), Color(0xFF031A14)))
            )
            .border(1.dp, if (darkText) IvoryBorder else AccentAmberSoft.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EmeraldHorizontalMeter(level = outLevel * 0.86f, label = "MASTER CHAIN", darkText = darkText)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LuxuryGoldButton(text = "CHAIN SAVE", onClick = onSave, height = 24.dp, fontSize = 8)
            Box(
                modifier = Modifier
                    .height(24.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (!allActive) Brush.horizontalGradient(listOf(Color(0xFF8C251F), Color(0xFF5A1410)))
                        else Brush.horizontalGradient(listOf(Color(0xFF0D4436), Color(0xFF062920)))
                    )
                    .border(1.dp, if (!allActive) Color(0xFFFFA59A) else AccentAmber, RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleBypassAll)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (allActive) "⏻ BYPASS ALL" else "⏻ BYPASSED",
                    fontFamily = SpaceGroteskFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp,
                    color = AccentGoldBright,
                    maxLines = 1
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = brandTag,
                fontFamily = PlayfairDisplayFont,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = if (darkText) IvoryTextDark else AccentGoldBright,
                maxLines = 1
            )
            EmeraldHorizontalMeter(level = outLevel, label = "OUTPUT", darkText = darkText)
        }
    }
}

@Composable
internal fun LuxuryMiniToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    activeColor: Color = Color(0xFF22D3EE),
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(width = 34.dp, height = 18.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (checked) activeColor.copy(alpha = 0.85f) else Color(0xFF2A3236))
            .border(1.dp, if (checked) Color.White.copy(alpha = 0.75f) else Color(0xFF5B656B), RoundedCornerShape(9.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(2.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color.White, Color(0xFFDDE3E6))))
        )
    }
}

@Composable
internal fun LuxuryVerticalMeterSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    accentColor: Color = Color(0xFF2BF28A),
    darkText: Boolean = true,
    meterLevel: Float = 0.55f,
    modifier: Modifier = Modifier
) {
    val norm = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
    val latestOnChange by rememberUpdatedState(onValueChange)
    Column(
        modifier = modifier
            .width(64.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(8.dp))
            .background(if (darkText) Color(0xCCF8F5EE) else Color(0x99061D26))
            .border(1.dp, if (darkText) Color(0xFFC9B48B) else accentColor.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
            .padding(horizontal = 5.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontFamily = SpaceGroteskFont,
            fontWeight = FontWeight.Bold,
            fontSize = 7.sp,
            color = if (darkText) IvoryTextDark else TextPrimary,
            maxLines = 1
        )
        Row(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 3.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .fillMaxHeight()
                    .pointerInput(valueRange) {
                        detectTapGestures { pos ->
                            val frac = (1f - pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            latestOnChange(valueRange.start + frac * (valueRange.endInclusive - valueRange.start))
                        }
                    }
                    .pointerInput(valueRange) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val frac = (1f - change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            latestOnChange(valueRange.start + frac * (valueRange.endInclusive - valueRange.start))
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val pad = 5.dp.toPx()
                    val uh = (size.height - pad * 2).coerceAtLeast(1f)
                    drawRoundRect(
                        color = if (darkText) Color(0xFF9EA6A2) else Color(0xFF1A2E36),
                        topLeft = Offset(cx - 2.5.dp.toPx(), pad),
                        size = Size(5.dp.toPx(), uh),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                    val ty = pad + (1f - norm) * uh
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(cx - 2.dp.toPx(), ty),
                        size = Size(4.dp.toPx(), (pad + uh - ty).coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                    drawCircle(brush = GoldButtonBrush, radius = 6.dp.toPx(), center = Offset(cx, ty))
                    drawCircle(color = Color.White, radius = 3.dp.toPx(), center = Offset(cx, ty))
                }
            }
            Canvas(modifier = Modifier.width(14.dp).fillMaxHeight().padding(vertical = 4.dp)) {
                val segs = 14
                val gap = 2f
                val sh = (size.height - gap * (segs - 1)) / segs
                val lit = (meterLevel.coerceIn(0f, 1f) * segs).roundToInt()
                for (i in 0 until segs) {
                    val y = size.height - (i + 1) * sh - i * gap
                    val c = when {
                        i >= 12 -> Color(0xFFE54D42)
                        i >= 9 -> Color(0xFFFFC145)
                        else -> Color(0xFF2BF28A)
                    }
                    drawRoundRect(
                        color = if (i < lit) c else c.copy(alpha = 0.16f),
                        topLeft = Offset(1f, y),
                        size = Size(size.width - 2f, sh),
                        cornerRadius = CornerRadius(1.5f, 1.5f)
                    )
                }
            }
        }
    }
}

@Composable
internal fun LuxuryModePillGroup(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    activeBrush: Brush = Brush.horizontalGradient(listOf(Color(0xFF3EF2C0), Color(0xFF109B78))),
    activeTextColor: Color = Color(0xFF062118),
    darkPanel: Boolean = true,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (darkPanel) Color(0x9904201A) else Color(0xCCF7F0E1))
            .border(1.dp, if (darkPanel) AccentAmberSoft.copy(alpha = 0.65f) else IvoryBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = title,
            fontFamily = SpaceGroteskFont,
            fontWeight = FontWeight.Bold,
            fontSize = 7.sp,
            color = if (darkPanel) AccentGoldBright else IvoryTextDark,
            maxLines = 1
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            options.forEachIndexed { idx, label ->
                val active = idx == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (active) activeBrush
                            else Brush.verticalGradient(
                                if (darkPanel) listOf(Color(0xFF0A3328), Color(0xFF041C16))
                                else listOf(Color(0xFFEDE2CC), Color(0xFFDDCBB0))
                            )
                        )
                        .border(
                            1.dp,
                            if (active) Color(0xFFFFF2C8) else AccentAmberSoft.copy(alpha = 0.5f),
                            RoundedCornerShape(6.dp)
                        )
                        .clickable { onSelect(idx) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontFamily = SpaceGroteskFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 7.5.sp,
                        color = if (active) activeTextColor else if (darkPanel) TextPrimary else IvoryTextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// =========================================================================
// 1. GMFX — GRAND MULTI FX (Ivory Chain of 6 Color Cards + Live Copper Detail)
// =========================================================================
@Composable
fun GrandMultiFxFaceplate(
    chain: TrackFxChain,
    outLevel: Float,
    onUpdateFx: ((TrackFxChain) -> TrackFxChain) -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var presetIdx by remember { mutableIntStateOf(0) }
    var selectedBlock by remember { mutableIntStateOf(4) } // 0=TUNE,1=GTE EQ,2=COMP,3=CHORUS,4=REVERB,5=LIMITER
    val presets = listOf(
        EmeraldPresetItem("Full Vocal Chain", "Polished • Present"),
        EmeraldPresetItem("Bongo Chain", "Warm • Punchy"),
        EmeraldPresetItem("Gospel Chain", "Rich • Spacious"),
        EmeraldPresetItem("Trap Chain", "Bold • Tight"),
        EmeraldPresetItem("Clean Bypass", "Flat • Dry")
    )
    val anyOn = chain.grandTune.enabled || chain.tuneEq.enabled || chain.grandCompressor.enabled ||
        chain.grandChorus.enabled || chain.grandReverb.enabled || chain.grandLimiter.enabled

    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "GMFX",
            brandSubtitle = "GRAND MULTI FX",
            presets = presets,
            selectedPresetIndex = presetIdx,
            onSelectPreset = { idx ->
                presetIdx = idx
                onUpdateFx { c ->
                    when (idx) {
                        0 -> c.copy(
                            grandTune = c.grandTune.copy(enabled = true, retuneTimeMs = 24f),
                            tuneEq = c.tuneEq.copy(enabled = true, warmthDb = 1.5f, presenceDb = 2.5f, airDb = 2.0f),
                            grandCompressor = c.grandCompressor.copy(enabled = true, thresholdDb = -18f, ratio = 4.0f),
                            grandChorus = c.grandChorus.copy(enabled = false),
                            grandReverb = c.grandReverb.copy(enabled = true, decay = 0.72f, mix = 0.35f, size = 0.80f),
                            grandLimiter = c.grandLimiter.copy(enabled = true, ceilingDb = -1.0f)
                        )
                        1 -> c.copy(
                            grandTune = c.grandTune.copy(enabled = true, retuneTimeMs = 14f),
                            tuneEq = c.tuneEq.copy(enabled = true, warmthDb = 2.4f, presenceDb = 3.0f),
                            grandCompressor = c.grandCompressor.copy(enabled = true, thresholdDb = -20f, ratio = 4.8f),
                            grandChorus = c.grandChorus.copy(enabled = true, mix = 0.22f),
                            grandReverb = c.grandReverb.copy(enabled = true, decay = 0.62f, mix = 0.30f),
                            grandLimiter = c.grandLimiter.copy(enabled = true, ceilingDb = -0.8f)
                        )
                        2 -> c.copy(
                            grandTune = c.grandTune.copy(enabled = true, retuneTimeMs = 36f),
                            tuneEq = c.tuneEq.copy(enabled = true, airDb = 3.2f),
                            grandCompressor = c.grandCompressor.copy(enabled = true, thresholdDb = -16f, ratio = 3.2f),
                            grandChorus = c.grandChorus.copy(enabled = true, mix = 0.34f),
                            grandReverb = c.grandReverb.copy(enabled = true, decay = 0.88f, mix = 0.44f, size = 0.90f),
                            grandLimiter = c.grandLimiter.copy(enabled = true, ceilingDb = -1.2f)
                        )
                        3 -> c.copy(
                            grandTune = c.grandTune.copy(enabled = true, retuneTimeMs = 6f),
                            tuneEq = c.tuneEq.copy(enabled = true, warmthDb = 0.5f, presenceDb = 3.6f, airDb = 2.8f),
                            grandCompressor = c.grandCompressor.copy(enabled = true, thresholdDb = -22f, ratio = 6.0f),
                            grandChorus = c.grandChorus.copy(enabled = false),
                            grandReverb = c.grandReverb.copy(enabled = true, decay = 0.48f, mix = 0.25f),
                            grandLimiter = c.grandLimiter.copy(enabled = true, ceilingDb = -0.5f)
                        )
                        else -> c.copy(
                            grandTune = c.grandTune.copy(enabled = false),
                            tuneEq = c.tuneEq.copy(enabled = false),
                            grandCompressor = c.grandCompressor.copy(enabled = false),
                            grandChorus = c.grandChorus.copy(enabled = false),
                            grandReverb = c.grandReverb.copy(enabled = false),
                            grandLimiter = c.grandLimiter.copy(enabled = false)
                        )
                    }
                }
            },
            modifier = Modifier.width(120.dp)
        )

        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandMultiFxFaceplate"),
            outLevel = outLevel,
            showBottomStrip = false,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(IvoryFaceplateBrush)
                
                .border(1.3.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (onClose != null) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0A3D30))
                                .border(1.dp, AccentAmber, CircleShape)
                                .clickable(onClick = onClose),
                            contentAlignment = Alignment.Center
                        ) { Text("←", color = AccentGoldBright, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    }
                    Text("GRAND MULTI FX", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF0F3B2E))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFE7DEC9))
                            .border(0.8.dp, IvoryBorder, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) { Text("GMFX • 6 FX", fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Bold, fontSize = 7.5.sp, color = IvoryTextDark) }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "KEY ${NOTE_NAMES.getOrElse(chain.grandTune.rootNote) { "G" }} ${chain.grandTune.scale.label}",
                        fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Bold, fontSize = 8.5.sp, color = Color(0xFF0F3B2E)
                    )
                    EmeraldHorizontalMeter(outLevel, "OUTPUT", darkText = true)
                }
            }

            // Signal Chain Row of 6 Colorful Module Cards
            data class BlockSpec(val name: String, val enabled: Boolean, val topColor: Color, val metricLabel: String, val metricVal: String, val symbol: String)
            val blocks = listOf(
                BlockSpec("TUNE", chain.grandTune.enabled, Color(0xFF347C63), "RETUNE", "${chain.grandTune.retuneTimeMs.toInt()}ms", "Ψ"),
                BlockSpec("GTE EQ", chain.tuneEq.enabled, Color(0xFFD6783A), "AIR", String.format("%+.1fdB", chain.tuneEq.airDb), "≡"),
                BlockSpec("COMP", chain.grandCompressor.enabled, Color(0xFF0A6268), "THRESH", "${chain.grandCompressor.thresholdDb.toInt()}dB", "∿"),
                BlockSpec("CHORUS", chain.grandChorus.enabled, Color(0xFF9E9C94), "RATE", String.format("%.2fHz", chain.grandChorus.rateHz), "≈"),
                BlockSpec("REVERB", chain.grandReverb.enabled, Color(0xFFE27D36), "DECAY", "${String.format("%.1f", chain.grandReverb.decay * 6f)}s", "≋"),
                BlockSpec("LIMITER", chain.grandLimiter.enabled, Color(0xFF0C5C4C), "CEILING", String.format("%.1fdB", chain.grandLimiter.ceilingDb), "▦")
            )

            Row(
                modifier = Modifier.fillMaxWidth().height(92.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                blocks.forEachIndexed { idx, b ->
                    val isSel = selectedBlock == idx
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFF6EFE0))
                            .border(
                                width = if (isSel) 2.2.dp else 1.dp,
                                color = if (isSel) Color(0xFFE27D36) else if (b.enabled) b.topColor.copy(alpha = 0.7f) else Color(0xFFC5BDA8),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { selectedBlock = idx },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(32.dp)
                                .background(
                                    Brush.verticalGradient(
                                        if (b.enabled) listOf(b.topColor, b.topColor.copy(alpha = 0.78f))
                                        else listOf(Color(0xFFC9C4B8), Color(0xFFB4AEA0))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(b.symbol, color = if (b.enabled) Color(0xFFF9E5B2) else Color(0xFF6B675E), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(b.name, fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Bold, fontSize = 8.5.sp, color = Color(0xFF1A2B24), maxLines = 1)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (b.enabled) Color(0xFF179964) else Color(0xFFBFB9AA))
                                .clickable {
                                    onUpdateFx { c ->
                                        when (idx) {
                                            0 -> c.copy(grandTune = c.grandTune.copy(enabled = !c.grandTune.enabled))
                                            1 -> c.copy(tuneEq = c.tuneEq.copy(enabled = !c.tuneEq.enabled))
                                            2 -> c.copy(grandCompressor = c.grandCompressor.copy(enabled = !c.grandCompressor.enabled))
                                            3 -> c.copy(grandChorus = c.grandChorus.copy(enabled = !c.grandChorus.enabled))
                                            4 -> c.copy(grandReverb = c.grandReverb.copy(enabled = !c.grandReverb.enabled))
                                            else -> c.copy(grandLimiter = c.grandLimiter.copy(enabled = !c.grandLimiter.enabled))
                                        }
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (b.enabled) "ON" else "OFF", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(bottom = 3.dp)) {
                            Text(b.metricLabel, fontSize = 6.sp, color = Color(0xFF6F6755), maxLines = 1)
                            Text(b.metricVal, fontFamily = JetBrainsMonoFont, fontWeight = FontWeight.Bold, fontSize = 7.5.sp, color = Color(0xFF1A2B24), maxLines = 1)
                        }
                    }
                    if (idx < blocks.lastIndex) {
                        Text("▸", color = Color(0xFFC28E36), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Selected Module Copper/Emerald Detail Editor Panel
            val selBlock = blocks[selectedBlock]
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFF6EFE0))
                    .border(1.3.dp, selBlock.topColor.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .background(Brush.horizontalGradient(listOf(selBlock.topColor, selBlock.topColor.copy(alpha = 0.72f))))
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${selBlock.name}  •  LIVE DETAIL CONTROLS",
                        fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = Color.White
                    )
                    LuxuryMiniToggleSwitch(
                        checked = selBlock.enabled,
                        onCheckedChange = {
                            onUpdateFx { c ->
                                when (selectedBlock) {
                                    0 -> c.copy(grandTune = c.grandTune.copy(enabled = it))
                                    1 -> c.copy(tuneEq = c.tuneEq.copy(enabled = it))
                                    2 -> c.copy(grandCompressor = c.grandCompressor.copy(enabled = it))
                                    3 -> c.copy(grandChorus = c.grandChorus.copy(enabled = it))
                                    4 -> c.copy(grandReverb = c.grandReverb.copy(enabled = it))
                                    else -> c.copy(grandLimiter = c.grandLimiter.copy(enabled = it))
                                }
                            }
                        },
                        activeColor = AccentGreen
                    )
                }
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (selectedBlock) {
                        0 -> {
                            LuxuryDialKnob("RETUNE", chain.grandTune.retuneTimeMs, 0f..250f, { v -> onUpdateFx { it.copy(grandTune = it.grandTune.copy(retuneTimeMs = v)) } }, "${chain.grandTune.retuneTimeMs.toInt()}ms", size = 48.dp, ringColor = selBlock.topColor, darkText = true, modifier = Modifier.weight(1f))
                            LuxuryDialKnob("AMOUNT", chain.grandTune.retuneAmount, 0f..1f, { v -> onUpdateFx { it.copy(grandTune = it.grandTune.copy(retuneAmount = v)) } }, "${(chain.grandTune.retuneAmount * 100).toInt()}%", size = 48.dp, ringColor = selBlock.topColor, darkText = true, modifier = Modifier.weight(1f))
                            LuxuryDialKnob("FORMANT", chain.grandTune.formantCorr, 0f..1f, { v -> onUpdateFx { it.copy(grandTune = it.grandTune.copy(formantCorr = v)) } }, "${(chain.grandTune.formantCorr * 100).toInt()}%", size = 48.dp, ringColor = selBlock.topColor, darkText = true, modifier = Modifier.weight(1f))
                        }
                        1 -> {
                            LuxuryDialKnob("WARMTH", chain.tuneEq.warmthDb, -10f..10f, { v -> onUpdateFx { it.copy(tuneEq = it.tuneEq.copy(warmthDb = v)) } }, String.format("%+.1fdB", chain.tuneEq.warmthDb), size = 48.dp, ringColor = selBlock.topColor, darkText = true, modifier = Modifier.weight(1f))
                            LuxuryDialKnob("PRESENCE", chain.tuneEq.presenceDb, -10f..10f, { v -> onUpdateFx { it.copy(tuneEq = it.tuneEq.copy(presenceDb = v)) } }, String.format("%+.1fdB", chain.tuneEq.presenceDb), size = 48.dp, ringColor = selBlock.topColor, darkText = true, modifier = Modifier.weight(1f))
                            LuxuryDialKnob("AIR", chain.tuneEq.airDb, -10f..10f, { v -> onUpdateFx { it.copy(tuneEq = it.tuneEq.copy(airDb = v)) } }, String.format("%+.1fdB", chain.tuneEq.airDb), size = 48.dp, ringColor = selBlock.topColor, darkText = true, modifier = Modifier.weight(1f))
                        }
                        2 -> {
                            LuxuryDialKnob("THRESH", chain.grandCompressor.thresholdDb, -42f..0f, { v -> onUpdateFx { it.copy(grandCompressor = it.grandCompressor.copy(thresholdDb = v)) } }, "${chain.grandCompressor.thresholdDb.toInt()}dB", size = 48.dp, ringColor = selBlock.topColor, darkText = true, modifier = Modifier.weight(1f))
                            LuxuryDialKnob("RATIO", chain.grandCompressor.ratio, 1f..12f, { v -> onUpdateFx { it.copy(grandCompressor = it.grandCompressor.copy(ratio = v)) } }, String.format("%.1f:1", chain.grandCompressor.ratio), size = 48.dp, ringColor = selBlock.topColor, darkText = true, modifier = Modifier.weight(1f))
                            LuxuryDialKnob("MAKEUP", chain.grandCompressor.makeupDb, 0f..14f, { v -> onUpdateFx { it.copy(grandCompressor = it.grandCompressor.copy(makeupDb = v)) } }, String.format("+%.1fdB", chain.grandCompressor.makeupDb), size = 48.dp, ringColor = selBlock.topColor, darkText = true, modifier = Modifier.weight(1f))
                        }
                        3 -> {
                            LuxuryDialKnob("RATE", chain.grandChorus.rateHz, 0.1f..4f, { v -> onUpdateFx { it.copy(grandChorus = it.grandChorus.copy(rateHz = v)) } }, String.format("%.2fHz", chain.grandChorus.rateHz), size = 48.dp, ringColor = selBlock.topColor, darkText = true, modifier = Modifier.weight(1f))
                            LuxuryDialKnob("DEPTH", chain.grandChorus.depth, 0f..1f, { v -> onUpdateFx { it.copy(grandChorus = it.grandChorus.copy(depth = v)) } }, "${(chain.grandChorus.depth * 100).toInt()}%", size = 48.dp, ringColor = selBlock.topColor, darkText = true, modifier = Modifier.weight(1f))
                            LuxuryDialKnob("MIX", chain.grandChorus.mix, 0f..1f, { v -> onUpdateFx { it.copy(grandChorus = it.grandChorus.copy(mix = v)) } }, "${(chain.grandChorus.mix * 100).toInt()}%", size = 48.dp, ringColor = selBlock.topColor, darkText = true, modifier = Modifier.weight(1f))
                        }
                        4 -> {
                            LuxuryDialKnob("DECAY", chain.grandReverb.decay, 0.08f..0.98f, { v -> onUpdateFx { it.copy(grandReverb = it.grandReverb.copy(decay = v)) } }, "${String.format("%.1f", chain.grandReverb.decay * 6f)}s", size = 48.dp, ringColor = selBlock.topColor, darkText = true, modifier = Modifier.weight(1f))
                            LuxuryDialKnob("MIX", chain.grandReverb.mix, 0f..1f, { v -> onUpdateFx { it.copy(grandReverb = it.grandReverb.copy(mix = v)) } }, "${(chain.grandReverb.mix * 100).toInt()}%", size = 48.dp, ringColor = selBlock.topColor, darkText = true, modifier = Modifier.weight(1f))
                            LuxuryDialKnob("SIZE", chain.grandReverb.size, 0.1f..1f, { v -> onUpdateFx { it.copy(grandReverb = it.grandReverb.copy(size = v)) } }, "${(chain.grandReverb.size * 100).toInt()}%", size = 48.dp, ringColor = selBlock.topColor, darkText = true, modifier = Modifier.weight(1f))
                        }
                        else -> {
                            LuxuryDialKnob("THRESH", chain.grandLimiter.thresholdDb, -24f..0f, { v -> onUpdateFx { it.copy(grandLimiter = it.grandLimiter.copy(thresholdDb = v)) } }, String.format("%.1fdB", chain.grandLimiter.thresholdDb), size = 48.dp, ringColor = selBlock.topColor, darkText = true, modifier = Modifier.weight(1f))
                            LuxuryDialKnob("CEILING", chain.grandLimiter.ceilingDb, -6f..0f, { v -> onUpdateFx { it.copy(grandLimiter = it.grandLimiter.copy(ceilingDb = v)) } }, String.format("%.1fdB", chain.grandLimiter.ceilingDb), size = 48.dp, ringColor = selBlock.topColor, darkText = true, modifier = Modifier.weight(1f))
                            LuxuryDialKnob("PUNCH", chain.grandLimiter.punch, 0f..1f, { v -> onUpdateFx { it.copy(grandLimiter = it.grandLimiter.copy(punch = v)) } }, "${(chain.grandLimiter.punch * 100).toInt()}%", size = 48.dp, ringColor = selBlock.topColor, darkText = true, modifier = Modifier.weight(1f))
                        }
                    }

                    // Dark Emerald Reverb Tail / Live Visualizer Card
                    Box(
                        modifier = Modifier
                            .weight(1.3f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(7.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF04261E), Color(0xFF021611))))
                            .border(1.dp, AccentAmberSoft.copy(alpha = 0.7f), RoundedCornerShape(7.dp))
                            .padding(6.dp)
                    ) {
                        val tailRatio = when (selectedBlock) {
                            4 -> chain.grandReverb.decay
                            2 -> (abs(chain.grandCompressor.thresholdDb) / 40f).coerceIn(0.2f, 1f)
                            else -> 0.55f
                        }
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val bars = 26
                            val gap = 2.dp.toPx()
                            val bw = (size.width - gap * (bars - 1)) / bars
                            for (i in 0 until bars) {
                                val t = i / bars.toFloat()
                                val env = exp(-t * (2.6f - tailRatio * 1.4f)) * (0.72f + 0.28f * sin(i * 1.3f))
                                val bh = (size.height * 0.65f * env).coerceAtLeast(3f)
                                drawRoundRect(
                                    brush = Brush.verticalGradient(listOf(Color(0xFFFFB266), Color(0xFF2BF28A))),
                                    topLeft = Offset(i * (bw + gap), size.height - bh - 12.dp.toPx()),
                                    size = Size(bw, bh),
                                    cornerRadius = CornerRadius(2f, 2f)
                                )
                            }
                        }
                        Text(
                            text = if (selectedBlock == 4) "REVERB TAIL" else "${selBlock.name} RESPONSE",
                            fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Bold, fontSize = 7.5.sp, color = AccentGoldBright,
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                        Text(
                            text = "PRE-DELAY ${chain.grandReverb.preDelayMs.toInt()}ms  •  WIDTH ${(chain.grandReverb.width * 70).toInt()}%",
                            fontFamily = JetBrainsMonoFont, fontSize = 6.5.sp, color = TextSecondary,
                            modifier = Modifier.align(Alignment.BottomStart)
                        )
                    }
                }
            }

            LuxuryBatch2FooterBar(
                outLevel = outLevel,
                brandTag = "GMFX",
                darkText = true,
                allActive = anyOn,
                onToggleBypassAll = {
                    val target = !anyOn
                    onUpdateFx { c ->
                        c.copy(
                            grandTune = c.grandTune.copy(enabled = target),
                            tuneEq = c.tuneEq.copy(enabled = target),
                            grandCompressor = c.grandCompressor.copy(enabled = target),
                            grandChorus = c.grandChorus.copy(enabled = target),
                            grandReverb = c.grandReverb.copy(enabled = target),
                            grandLimiter = c.grandLimiter.copy(enabled = target)
                        )
                    }
                }
            )
        }
        }
    }
}

// =========================================================================
// 2. GFBE — GRAND FOUR BAND EQ (Ivory + Sage Curve + 4 Color-Coded Band Cards)
// =========================================================================
@Composable
fun GrandFourBandEqFaceplate(
    p: FourBandEqParams,
    outLevel: Float,
    onChange: (FourBandEqParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var presetIdx by remember { mutableIntStateOf(0) }
    var lowCutHz by remember { mutableFloatStateOf(40f) }
    var highCutHz by remember { mutableFloatStateOf(18000f) }
    var slotB by remember { mutableStateOf(false) }
    var b1On by remember { mutableStateOf(true) }
    var b2On by remember { mutableStateOf(true) }
    var b3On by remember { mutableStateOf(true) }
    var b4On by remember { mutableStateOf(true) }
    var b1Shelf by remember { mutableStateOf(true) }
    var b4Shelf by remember { mutableStateOf(true) }
    var q1 by remember { mutableFloatStateOf(0.8f) }
    var q2 by remember { mutableFloatStateOf(1.2f) }
    var q3 by remember { mutableFloatStateOf(1.4f) }
    var q4 by remember { mutableFloatStateOf(0.9f) }

    val presets = listOf(
        EmeraldPresetItem("Vocal Balance", "Clean • Natural"),
        EmeraldPresetItem("Bongo Full", "Warm • Full"),
        EmeraldPresetItem("Gospel Warm", "Rich • Warm"),
        EmeraldPresetItem("Trap Punch", "Bold • Punch"),
        EmeraldPresetItem("Flat Studio", "0.0 dB All")
    )

    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "GFBE",
            brandSubtitle = "GRAND FOUR BAND EQ",
            presets = presets,
            selectedPresetIndex = presetIdx,
            onSelectPreset = { idx ->
                presetIdx = idx
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, lowGainDb = 2.0f, lowMidGainDb = 1.0f, highMidGainDb = 2.5f, highGainDb = 1.8f)
                        1 -> p.copy(enabled = true, lowGainDb = 3.5f, lowMidGainDb = -1.2f, highMidGainDb = 2.8f, highGainDb = 2.4f)
                        2 -> p.copy(enabled = true, lowGainDb = 1.8f, lowMidGainDb = 1.6f, highMidGainDb = 1.0f, highGainDb = 3.2f)
                        3 -> p.copy(enabled = true, lowGainDb = 4.2f, lowMidGainDb = -2.0f, highMidGainDb = 3.0f, highGainDb = 2.0f)
                        else -> p.copy(enabled = true, lowGainDb = 0f, lowMidGainDb = 0f, highMidGainDb = 0f, highGainDb = 0f)
                    }
                )
            },
            modifier = Modifier.width(120.dp)
        )

        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandFourBandEqFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = false,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(IvoryFaceplateBrush)
                
                .border(1.3.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("GRAND FOUR BAND EQ", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF0F3B2E))
                    LuxuryTogglePill(if (p.enabled) "EQ ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, darkPanel = false)
                }
                EmeraldHorizontalMeter(outLevel, "OUTPUT", darkText = true)
            }

            // Sage-green Frequency Response Curve
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFFBF7ED), Color(0xFFEEDDC2))))
                    .border(1.dp, IvoryBorder, RoundedCornerShape(8.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
                    val w = size.width
                    val h = size.height
                    val midY = h * 0.52f
                    // Grid
                    drawLine(Color(0xFFD5C4A1), Offset(0f, midY), Offset(w, midY), 1f)
                    drawLine(Color(0xFFD5C4A1).copy(alpha = 0.5f), Offset(0f, h * 0.22f), Offset(w, h * 0.22f), 0.8f)
                    drawLine(Color(0xFFD5C4A1).copy(alpha = 0.5f), Offset(0f, h * 0.82f), Offset(w, h * 0.82f), 0.8f)

                    val pts = mutableListOf<Offset>()
                    val fillPath = Path()
                    val curvePath = Path()
                    val steps = 64
                    for (i in 0..steps) {
                        val t = i / steps.toFloat()
                        val g1 = if (b1On) p.lowGainDb * exp(-((t - 0.14f) / 0.14f).pow(2)) else 0f
                        val g2 = if (b2On) p.lowMidGainDb * exp(-((t - 0.36f) / 0.15f).pow(2)) else 0f
                        val g3 = if (b3On) p.highMidGainDb * exp(-((t - 0.64f) / 0.15f).pow(2)) else 0f
                        val g4 = if (b4On) p.highGainDb * exp(-((t - 0.86f) / 0.14f).pow(2)) else 0f
                        val totalDb = (g1 + g2 + g3 + g4).coerceIn(-12f, 12f)
                        val x = t * w
                        val y = midY - (totalDb / 12f) * (h * 0.42f)
                        pts.add(Offset(x, y))
                        if (i == 0) {
                            fillPath.moveTo(x, h)
                            fillPath.lineTo(x, y)
                            curvePath.moveTo(x, y)
                        } else {
                            fillPath.lineTo(x, y)
                            curvePath.lineTo(x, y)
                        }
                        if (i % 2 == 0) {
                            drawLine(Color(0xFF6B997C).copy(alpha = 0.24f), Offset(x, h), Offset(x, y), 2f)
                        }
                    }
                    fillPath.lineTo(w, h)
                    fillPath.close()
                    drawPath(fillPath, Brush.verticalGradient(listOf(Color(0xFF5F9A77).copy(alpha = 0.36f), Color(0xFF5F9A77).copy(alpha = 0.04f))))
                    drawPath(curvePath, Color(0xFF3E7855), style = Stroke(2.8f, cap = StrokeCap.Round))
                    // Dots at the 4 bands
                    listOf(0.14f to p.lowGainDb, 0.36f to p.lowMidGainDb, 0.64f to p.highMidGainDb, 0.86f to p.highGainDb).forEachIndexed { i, (pos, g) ->
                        val col = listOf(Color(0xFF5B916F), Color(0xFFE09F3E), Color(0xFFE07A6B), Color(0xFF5EA9DC))[i]
                        val py = midY - (g.coerceIn(-12f, 12f) / 12f) * (h * 0.42f)
                        drawCircle(col, 4.5.dp.toPx(), Offset(pos * w, py))
                        drawCircle(Color.White, 2.dp.toPx(), Offset(pos * w, py))
                    }
                }
                Row(
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("20", "50", "100", "200", "500", "1k", "2k", "5k", "10k", "20k").forEach {
                        Text(it, fontFamily = JetBrainsMonoFont, fontSize = 6.5.sp, color = Color(0xFF7B6F57))
                    }
                }
            }

            // 4 Color-Coded Band Cards
            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EqBandColorCard(
                    title = "BAND 1", subtitle = "LOW", color = Color(0xFF5D926F), bgTint = Color(0xFFEAF2EC),
                    enabled = b1On, onToggle = { b1On = !b1On },
                    freqHz = p.lowFreqHz, freqRange = 40f..400f, onFreq = { onChange(p.copy(lowFreqHz = it)) },
                    gainDb = p.lowGainDb, onGain = { onChange(p.copy(lowGainDb = it)) },
                    qVal = q1, onQ = { q1 = it },
                    shapeLabel = if (b1Shelf) "SHELF" else "BELL", onShapeToggle = { b1Shelf = !b1Shelf },
                    modifier = Modifier.weight(1f)
                )
                EqBandColorCard(
                    title = "BAND 2", subtitle = "LOW-MID", color = Color(0xFFDDA14A), bgTint = Color(0xFFFAF1E1),
                    enabled = b2On, onToggle = { b2On = !b2On },
                    freqHz = p.midFreqHz * 0.4f, freqRange = 180f..1400f, onFreq = { onChange(p.copy(midFreqHz = (it / 0.4f).coerceIn(300f, 5000f))) },
                    gainDb = p.lowMidGainDb, onGain = { onChange(p.copy(lowMidGainDb = it)) },
                    qVal = q2, onQ = { q2 = it },
                    shapeLabel = "BELL", onShapeToggle = {},
                    modifier = Modifier.weight(1f)
                )
                EqBandColorCard(
                    title = "BAND 3", subtitle = "HIGH-MID", color = Color(0xFFE28273), bgTint = Color(0xFFFBEDEB),
                    enabled = b3On, onToggle = { b3On = !b3On },
                    freqHz = p.midFreqHz * 2.1f, freqRange = 1200f..6500f, onFreq = { onChange(p.copy(midFreqHz = (it / 2.1f).coerceIn(300f, 5000f))) },
                    gainDb = p.highMidGainDb, onGain = { onChange(p.copy(highMidGainDb = it)) },
                    qVal = q3, onQ = { q3 = it },
                    shapeLabel = "BELL", onShapeToggle = {},
                    modifier = Modifier.weight(1f)
                )
                EqBandColorCard(
                    title = "BAND 4", subtitle = "HIGH", color = Color(0xFF63AAE0), bgTint = Color(0xFFEAF3FA),
                    enabled = b4On, onToggle = { b4On = !b4On },
                    freqHz = p.highFreqHz, freqRange = 3500f..16000f, onFreq = { onChange(p.copy(highFreqHz = it)) },
                    gainDb = p.highGainDb, onGain = { onChange(p.copy(highGainDb = it)) },
                    qVal = q4, onQ = { q4 = it },
                    shapeLabel = if (b4Shelf) "SHELF" else "BELL", onShapeToggle = { b4Shelf = !b4Shelf },
                    modifier = Modifier.weight(1f)
                )
            }

            // Bottom LOW CUT / HIGH CUT / A / B / BYPASS Bar
            Row(
                modifier = Modifier.fillMaxWidth().height(32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).background(Color(0xFFEDE2CC)).border(0.8.dp, IvoryBorder, RoundedCornerShape(6.dp)).padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("LOW CUT", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = IvoryTextDark)
                    GoldHorizontalSlider(lowCutHz, 20f..300f, { lowCutHz = it }, modifier = Modifier.weight(1f), activeColor = Color(0xFF5D926F), height = 18.dp)
                    Text("${lowCutHz.toInt()}Hz", fontFamily = JetBrainsMonoFont, fontSize = 7.sp, color = IvoryTextDark)
                }
                Row(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).background(Color(0xFFEDE2CC)).border(0.8.dp, IvoryBorder, RoundedCornerShape(6.dp)).padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("HIGH CUT", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = IvoryTextDark)
                    GoldHorizontalSlider(highCutHz, 4000f..20000f, { highCutHz = it }, modifier = Modifier.weight(1f), activeColor = Color(0xFF63AAE0), height = 18.dp)
                    Text("${String.format("%.0f", highCutHz / 1000f)}kHz", fontFamily = JetBrainsMonoFont, fontSize = 7.sp, color = IvoryTextDark)
                }
                Row(
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).border(1.dp, Color(0xFF5D926F), RoundedCornerShape(6.dp))
                ) {
                    Box(Modifier.background(if (!slotB) Color(0xFF286048) else Color(0xFFEBE1CD)).clickable { slotB = false }.padding(horizontal = 9.dp, vertical = 5.dp)) {
                        Text("A", fontWeight = FontWeight.Bold, fontSize = 9.sp, color = if (!slotB) Color.White else IvoryTextDark)
                    }
                    Box(Modifier.background(if (slotB) Color(0xFF286048) else Color(0xFFEBE1CD)).clickable { slotB = true }.padding(horizontal = 9.dp, vertical = 5.dp)) {
                        Text("B", fontWeight = FontWeight.Bold, fontSize = 9.sp, color = if (slotB) Color.White else IvoryTextDark)
                    }
                }
                LuxuryTogglePill(if (p.enabled) "⏻ BYPASS" else "⏻ OFF", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, darkPanel = false)
                Text("GFBE", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = IvoryTextDark)
            }
        }
        }
    }
}

@Composable
private fun EqBandColorCard(
    title: String,
    subtitle: String,
    color: Color,
    bgTint: Color,
    enabled: Boolean,
    onToggle: () -> Unit,
    freqHz: Float,
    freqRange: ClosedFloatingPointRange<Float>,
    onFreq: (Float) -> Unit,
    gainDb: Float,
    onGain: (Float) -> Unit,
    qVal: Float,
    onQ: (Float) -> Unit,
    shapeLabel: String,
    onShapeToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(8.dp))
            .background(bgTint)
            .border(1.dp, color.copy(alpha = 0.72f), RoundedCornerShape(8.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(color, color.copy(alpha = 0.80f))))
                .padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(title, fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Bold, fontSize = 8.5.sp, color = Color.White, maxLines = 1)
                Text(subtitle, fontSize = 6.sp, color = Color.White.copy(alpha = 0.9f), maxLines = 1)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (enabled) Color(0xFFFFFFFF).copy(alpha = 0.28f) else Color(0xFF000000).copy(alpha = 0.22f))
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(if (enabled) "ON" else "OFF", fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
        val freqTxt = if (freqHz >= 1000f) String.format("%.1fkHz", freqHz / 1000f) else "${freqHz.toInt()}Hz"
        LuxuryDialKnob("FREQ", freqHz, freqRange, onFreq, freqTxt, size = 38.dp, ringColor = color, darkText = true, fillCenter = color.copy(alpha = 0.28f))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            LuxuryDialKnob("GAIN", gainDb, -12f..12f, onGain, String.format("%+.1f", gainDb), size = 30.dp, ringColor = color, darkText = true)
            LuxuryDialKnob("Q", qVal, 0.4f..4.0f, onQ, String.format("%.1f", qVal), size = 30.dp, ringColor = color, darkText = true)
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(18.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.White.copy(alpha = 0.72f))
                    .border(0.7.dp, color.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                    .clickable(onClick = onShapeToggle),
                contentAlignment = Alignment.Center
            ) {
                Text(shapeLabel, fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = IvoryTextDark)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(18.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (!enabled) color else Color.White.copy(alpha = 0.72f))
                    .border(0.7.dp, color.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                    .clickable(onClick = onToggle),
                contentAlignment = Alignment.Center
            ) {
                Text(if (enabled) "BYPASS" else "OFF", fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = if (!enabled) Color.White else IvoryTextDark)
            }
        }
    }
}

// =========================================================================
// 3. GRAND LEVEL — Luminous Mint-Emerald Crystalline Pearlescent
// =========================================================================
@Composable
fun GrandLevelFaceplate(
    p: VocalLevelerParams,
    outLevel: Float,
    onChange: (VocalLevelerParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var presetIdx by remember { mutableIntStateOf(0) }
    var modeIdx by remember { mutableIntStateOf(0) }
    var autoGain by remember { mutableStateOf(true) }
    val presets = listOf(
        EmeraldPresetItem("Even Vocal", "Smooth • Natural"),
        EmeraldPresetItem("Bongo Balance", "Warm • Steady"),
        EmeraldPresetItem("Gospel Steady", "Lifted • Consistent"),
        EmeraldPresetItem("Trap Loud", "Punchy • Wide"),
        EmeraldPresetItem("Gentle Ride", "Soft • Transparent")
    )
    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "GRAND LEVEL",
            brandSubtitle = "BALANCE • EVEN • LOUD",
            presets = presets,
            selectedPresetIndex = presetIdx,
            onSelectPreset = { idx ->
                presetIdx = idx
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, targetDb = -14f, speed = 0.50f, rangeDb = 12f)
                        1 -> p.copy(enabled = true, targetDb = -12f, speed = 0.62f, rangeDb = 14f)
                        2 -> p.copy(enabled = true, targetDb = -15f, speed = 0.45f, rangeDb = 16f)
                        3 -> p.copy(enabled = true, targetDb = -10f, speed = 0.78f, rangeDb = 18f)
                        else -> p.copy(enabled = true, targetDb = -18f, speed = 0.32f, rangeDb = 8f)
                    }
                )
            },
            modifier = Modifier.width(120.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandLevelFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = false,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.linearGradient(listOf(Color(0xFFEAF6F1), Color(0xFFC1EBDA), Color(0xFFD9F3E7))))
                
                .border(1.3.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("GRAND LEVEL", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF0E4032))
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, darkPanel = false)
                }
                EmeraldHorizontalMeter(outLevel, "OUTPUT", darkText = true)
            }

            // BEFORE uneven wave → AFTER even dense wave
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFFF3FAF7), Color(0xFFE2F5EC), Color(0xFFBDEBD7))))
                    .border(1.dp, Color(0xFFAAD9C5), RoundedCornerShape(9.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp)) {
                    val w = size.width
                    val h = size.height
                    val cy = h * 0.48f
                    val half = w * 0.47f
                    // Sunburst glow in center
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.85f), Color.Transparent), center = Offset(w * 0.5f, cy), radius = h * 0.7f),
                        radius = h * 0.7f,
                        center = Offset(w * 0.5f, cy)
                    )
                    // BEFORE spiky uneven bars
                    val count = 44
                    for (i in 0 until count) {
                        val x = (i / count.toFloat()) * half
                        val env = (0.18f + 0.82f * abs(sin(i * 0.55f)) * (if (i in 10..17 || i in 25..28) 1f else 0.42f))
                        val bh = h * 0.36f * env
                        drawLine(Color(0xFF4F7B6F), Offset(x, cy - bh), Offset(x, cy + bh), 2.2f)
                    }
                    // Center arrow
                    drawLine(Color(0xFF5D8A7D), Offset(half + 2f, cy), Offset(w * 0.53f, cy), 2f)
                    // AFTER smooth dense even bars
                    val lift = ((p.rangeDb / 24f) * 0.5f + 0.5f).coerceIn(0.45f, 1f)
                    for (i in 0 until 54) {
                        val x = w * 0.54f + (i / 54f) * (w * 0.45f)
                        val env = (0.58f + 0.16f * sin(i * 0.9f)) * lift
                        val bh = h * 0.28f * env
                        drawLine(Color(0xFF1F6E58), Offset(x, cy - bh), Offset(x, cy + bh), 2.1f)
                    }
                }
                Row(
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Text("BEFORE", fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Bold, fontSize = 8.5.sp, color = Color(0xFF3E6358), letterSpacing = 1.sp)
                    Text("AFTER", fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Bold, fontSize = 8.5.sp, color = Color(0xFF145441), letterSpacing = 1.sp)
                }
            }

            // Bottom pearlescent controls
            Row(modifier = Modifier.fillMaxWidth().height(84.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                LuxuryDialKnob("TARGET", p.targetDb, -30f..-4f, { onChange(p.copy(targetDb = it)) }, "${p.targetDb.toInt()} LUFS", size = 44.dp, ringColor = Color(0xFF238A6C), darkText = true, modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(Color(0xCCF5FBF8)).border(0.9.dp, Color(0xFFC2DFD3), RoundedCornerShape(8.dp)).padding(vertical = 4.dp))
                LuxuryDialKnob("LEVEL", p.rangeDb, 2f..24f, { onChange(p.copy(rangeDb = it)) }, "${((p.rangeDb / 24f) * 100).toInt()}%", size = 44.dp, ringColor = Color(0xFF238A6C), darkText = true, modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(Color(0xCCF5FBF8)).border(0.9.dp, Color(0xFFC2DFD3), RoundedCornerShape(8.dp)).padding(vertical = 4.dp))
                LuxuryDialKnob("SMOOTH", p.speed, 0.05f..1f, { onChange(p.copy(speed = it)) }, "${(p.speed * 100).toInt()}%", size = 44.dp, ringColor = Color(0xFF238A6C), darkText = true, modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(Color(0xCCF5FBF8)).border(0.9.dp, Color(0xFFC2DFD3), RoundedCornerShape(8.dp)).padding(vertical = 4.dp))
                LuxuryVerticalMeterSlider(
                    label = "LOUDNESS",
                    value = p.targetDb,
                    valueRange = -30f..-4f,
                    onValueChange = { onChange(p.copy(targetDb = it)) },
                    accentColor = Color(0xFF1EB980),
                    darkText = true,
                    meterLevel = outLevel
                )
                Column(modifier = Modifier.weight(1.6f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("AUTO GAIN", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = IvoryTextDark)
                        LuxuryMiniToggleSwitch(autoGain, { autoGain = it }, activeColor = Color(0xFF1BD4A0))
                    }
                    LuxuryModePillGroup("MODE", listOf("VOCAL", "INSTRUMENT", "MASTER"), modeIdx, { modeIdx = it }, darkPanel = false)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("DYNAMICS", fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = IvoryTextDark)
                        EmeraldHorizontalMeter(outLevel * 0.7f, label = "", darkText = true)
                    }
                }
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "GRAND LEVEL", darkText = true, allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}

// =========================================================================
// 4. GRAND BRIGHTER — Sunbeam White-Gold Panel
// =========================================================================
@Composable
fun GrandBrighterFaceplate(
    amount: Float,
    enabled: Boolean,
    outLevel: Float,
    onAmountChange: (Float) -> Unit,
    onToggleEnabled: () -> Unit,
    modifier: Modifier = Modifier
) {
    var presetIdx by remember { mutableIntStateOf(0) }
    var air by remember { mutableFloatStateOf((amount * 0.9f).coerceIn(0f, 1f)) }
    var shine by remember { mutableFloatStateOf((amount * 0.76f).coerceIn(0f, 1f)) }
    var modeIdx by remember { mutableIntStateOf(0) }
    val presets = listOf(
        EmeraldPresetItem("Bright Vocal", "Open • Airy"),
        EmeraldPresetItem("Bongo Shine", "Warm • Sparkling"),
        EmeraldPresetItem("Gospel Light", "Lifted • Radiant"),
        EmeraldPresetItem("Trap Sparkle", "Crisp • High"),
        EmeraldPresetItem("Subtle Sheen", "Silky • Soft")
    )
    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "BRIGHTER",
            brandSubtitle = "BRIGHT • CLARITY • SHINE",
            presets = presets,
            selectedPresetIndex = presetIdx,
            onSelectPreset = { idx ->
                presetIdx = idx
                val vals = listOf(0.65f, 0.55f, 0.75f, 0.85f, 0.35f)
                onAmountChange(vals[idx])
                air = (vals[idx] * 0.92f).coerceIn(0f, 1f)
                shine = (vals[idx] * 0.8f).coerceIn(0f, 1f)
            },
            modifier = Modifier.width(120.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandBrighterFaceplate"),
            outLevel = outLevel,
            showBottomStrip = false,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.linearGradient(listOf(Color(0xFFFDF8EB), Color(0xFFFFE59E), Color(0xFFF8E8BD))))
                
                .border(1.3.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("GRAND BRIGHTER", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF5D420B))
                    LuxuryTogglePill(if (enabled) "ON" else "BYPASS", enabled, onToggleEnabled, darkPanel = false)
                }
                EmeraldHorizontalMeter(outLevel, "OUTPUT", darkText = true)
            }

            // BEFORE dull wave → Golden Sunburst → AFTER brilliant wave
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFFEDEAE3), Color(0xFFFFF3C6), Color(0xFFFFD86F))))
                    .border(1.dp, Color(0xFFE0BA5F), RoundedCornerShape(9.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                    val w = size.width
                    val h = size.height
                    val cy = h * 0.54f
                    // Sunburst & golden orb
                    val sunCenter = Offset(w * 0.72f, h * 0.24f)
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xFFFFF6B8), Color(0xFFFFC13D).copy(alpha = 0.4f), Color.Transparent), center = sunCenter, radius = h * 0.75f),
                        radius = h * 0.75f,
                        center = sunCenter
                    )
                    drawCircle(brush = Brush.radialGradient(listOf(Color.White, Color(0xFFFFB703)), center = sunCenter, radius = 14.dp.toPx()), radius = 14.dp.toPx(), center = sunCenter)
                    for (r in 0 until 12) {
                        val a = Math.toRadians(r * 30.0)
                        drawLine(
                            color = Color(0xFFFFC300).copy(alpha = 0.75f),
                            start = Offset(sunCenter.x + cos(a).toFloat() * 16.dp.toPx(), sunCenter.y + sin(a).toFloat() * 16.dp.toPx()),
                            end = Offset(sunCenter.x + cos(a).toFloat() * 24.dp.toPx(), sunCenter.y + sin(a).toFloat() * 24.dp.toPx()),
                            strokeWidth = 2f
                        )
                    }
                    // BEFORE dull low wave
                    val dullPath = Path().apply {
                        moveTo(0f, cy)
                        for (i in 0..32) {
                            val t = i / 32f
                            lineTo(t * w * 0.45f, cy - h * 0.08f * sin(t * PI).toFloat())
                        }
                    }
                    drawPath(dullPath, Color(0xFF7B7870), style = Stroke(4f, cap = StrokeCap.Round))
                    drawLine(Color(0xFF9C844F), Offset(w * 0.45f, cy), Offset(w * 0.51f, cy), 2f)
                    // AFTER bright jagged sparkling golden wave
                    val bright = amount.coerceIn(0.2f, 1f)
                    for (i in 0 until 48) {
                        val t = i / 48f
                        val x = w * 0.52f + t * w * 0.46f
                        val env = exp(-((t - 0.45f) / 0.38f).pow(2)) * (0.45f + 0.55f * abs(sin(i * 1.4f))) * bright
                        val bh = h * 0.38f * env
                        drawLine(Color(0xFFFFB703), Offset(x, cy - bh), Offset(x, cy + bh), 2.5f)
                        drawLine(Color.White.copy(alpha = 0.85f), Offset(x, cy - bh * 0.6f), Offset(x, cy + bh * 0.6f), 1.1f)
                    }
                }
                Row(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Text("BEFORE", fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Bold, fontSize = 8.5.sp, color = Color(0xFF6B6559))
                    Text("AFTER", fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Bold, fontSize = 8.5.sp, color = Color(0xFF915D00))
                }
            }

            Row(modifier = Modifier.fillMaxWidth().height(84.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                LuxuryDialKnob("BRIGHTNESS", amount, 0f..1f, onAmountChange, "${(amount * 100).toInt()}%", size = 44.dp, ringColor = Color(0xFFD99400), darkText = true, modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(Color(0xDDFDF7E6)).border(0.9.dp, Color(0xFFE3BE63), RoundedCornerShape(8.dp)).padding(vertical = 4.dp))
                LuxuryDialKnob("AIR", air, 0f..1f, { air = it; onAmountChange(((amount + it) * 0.5f).coerceIn(0f, 1f)) }, "${(air * 100).toInt()}%", size = 44.dp, ringColor = Color(0xFFD99400), darkText = true, modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(Color(0xDDFDF7E6)).border(0.9.dp, Color(0xFFE3BE63), RoundedCornerShape(8.dp)).padding(vertical = 4.dp))
                LuxuryDialKnob("SHINE", shine, 0f..1f, { shine = it; onAmountChange(((amount + it) * 0.5f).coerceIn(0f, 1f)) }, "${(shine * 100).toInt()}%", size = 44.dp, ringColor = Color(0xFFD99400), darkText = true, modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(Color(0xDDFDF7E6)).border(0.9.dp, Color(0xFFE3BE63), RoundedCornerShape(8.dp)).padding(vertical = 4.dp))
                LuxuryVerticalMeterSlider("CLARITY", amount, 0f..1f, onAmountChange, accentColor = Color(0xFFE8A400), darkText = true, meterLevel = outLevel)
                Column(modifier = Modifier.weight(1.5f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                    LuxuryModePillGroup(
                        title = "MODE",
                        options = listOf("VOCAL", "INSTRUMENT", "MASTER"),
                        selectedIndex = modeIdx,
                        onSelect = { modeIdx = it },
                        activeBrush = GoldButtonBrush,
                        activeTextColor = Color(0xFF281900),
                        darkPanel = false
                    )
                }
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "GRAND BRIGHTER", darkText = true, allActive = enabled, onToggleBypassAll = onToggleEnabled)
        }
        }
    }
}

// =========================================================================
// 5. GRAND TELEPHONE FX — Vintage Parchment Gold + Rotary Phone + Bandpass
// =========================================================================
@Composable
fun GrandTelephoneFaceplate(
    p: TelephoneParams,
    outLevel: Float,
    onChange: (TelephoneParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var presetIdx by remember { mutableIntStateOf(0) }
    var typeIdx by remember { mutableIntStateOf(0) }
    val presets = listOf(
        EmeraldPresetItem("Old Phone Call", "Narrow • Grainy"),
        EmeraldPresetItem("Radio Voice", "Tinny • Worn"),
        EmeraldPresetItem("Bongo Call", "Warm • Crisp"),
        EmeraldPresetItem("Trap Phone", "Dirty • Lo-Fi"),
        EmeraldPresetItem("Walkie Talkie", "Tight • Gritty")
    )
    val bwPct = (((p.highCutHz - p.lowCutHz) / 5000f).coerceIn(0.15f, 1f) * 100).toInt()

    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "TELEPHONE",
            brandSubtitle = "RETRO • LO-FI • CALL",
            presets = presets,
            selectedPresetIndex = presetIdx,
            onSelectPreset = { idx ->
                presetIdx = idx
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, lowCutHz = 300f, highCutHz = 3400f, grit = 0.32f)
                        1 -> p.copy(enabled = true, lowCutHz = 500f, highCutHz = 4200f, grit = 0.45f)
                        2 -> p.copy(enabled = true, lowCutHz = 280f, highCutHz = 3800f, grit = 0.25f)
                        3 -> p.copy(enabled = true, lowCutHz = 420f, highCutHz = 2800f, grit = 0.65f)
                        else -> p.copy(enabled = true, lowCutHz = 650f, highCutHz = 2600f, grit = 0.72f)
                    }
                )
            },
            modifier = Modifier.width(120.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandTelephoneFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = false,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.linearGradient(listOf(Color(0xFFFBF3DC), Color(0xFFF1E2B8), Color(0xFFFAF1D6))))
                
                .border(1.3.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("GRAND TELEPHONE FX", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF5D4010))
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, darkPanel = false)
                }
                EmeraldHorizontalMeter(outLevel, "OUTPUT", darkText = true)
            }

            // Rotary Telephone Art + Bandpass Waveform Display
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFFF7EBD0), Color(0xFFECD6A2))))
                    .border(1.dp, Color(0xFFD1AE62), RoundedCornerShape(9.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Ornate Golden Rotary Telephone drawn via Canvas
                Canvas(modifier = Modifier.width(105.dp).fillMaxHeight()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.56f
                    val bodyW = size.width * 0.72f
                    val bodyH = size.height * 0.52f
                    // Base shadow
                    drawOval(Color(0xFF5D3A08).copy(alpha = 0.25f), Offset(cx - bodyW * 0.56f, cy + bodyH * 0.36f), Size(bodyW * 1.12f, 14f))
                    // Brass trapezoid body
                    val body = Path().apply {
                        moveTo(cx - bodyW * 0.36f, cy - bodyH * 0.34f)
                        lineTo(cx + bodyW * 0.36f, cy - bodyH * 0.34f)
                        lineTo(cx + bodyW * 0.5f, cy + bodyH * 0.42f)
                        lineTo(cx - bodyW * 0.5f, cy + bodyH * 0.42f)
                        close()
                    }
                    drawPath(body, Brush.linearGradient(listOf(Color(0xFFF8DF93), Color(0xFFC28725), Color(0xFF6B4208))))
                    drawPath(body, Color(0xFFFFF0BD), style = Stroke(1.5f))
                    // Handset cradle bar
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(Color(0xFF8A590C), Color(0xFFF7D77D), Color(0xFF8A590C))),
                        topLeft = Offset(cx - bodyW * 0.55f, cy - bodyH * 0.62f),
                        size = Size(bodyW * 1.1f, 12.dp.toPx()),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    // Left & right earpieces
                    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE598), Color(0xFF8C5A0D))), 13.dp.toPx(), Offset(cx - bodyW * 0.48f, cy - bodyH * 0.48f))
                    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE598), Color(0xFF8C5A0D))), 13.dp.toPx(), Offset(cx + bodyW * 0.48f, cy - bodyH * 0.48f))
                    // Rotary dial face
                    val dr = min(bodyW, bodyH) * 0.34f
                    drawCircle(Color(0xFF3E2405), dr + 2f, Offset(cx, cy + 4f))
                    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE89F), Color(0xFFA86F18))), dr, Offset(cx, cy + 4f))
                    for (i in 0 until 10) {
                        val a = Math.toRadians(120.0 + i * 28.0)
                        drawCircle(Color(0xFF382004), 2.5.dp.toPx(), Offset(cx + cos(a).toFloat() * dr * 0.72f, cy + 4f + sin(a).toFloat() * dr * 0.72f))
                    }
                    drawCircle(Color(0xFFFFD875), dr * 0.35f, Offset(cx, cy + 4f))
                }

                // Bandpass 300 Hz — 3.4 kHz Spectrum
                Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = "TELEPHONE BAND  ${p.lowCutHz.toInt()} Hz  —  ${String.format("%.1f", p.highCutHz / 1000f)} kHz",
                        fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Bold, fontSize = 8.5.sp, color = Color(0xFF5D4010),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                    Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        val w = size.width
                        val h = size.height
                        val cy = h * 0.55f
                        val lFrac = ((log10(p.lowCutHz.coerceIn(80f, 2000f)) - log10(80f)) / (log10(20000f) - log10(80f))).coerceIn(0.05f, 0.5f)
                        val hFrac = ((log10(p.highCutHz.coerceIn(1000f, 16000f)) - log10(80f)) / (log10(20000f) - log10(80f))).coerceIn(0.45f, 0.95f)
                        drawRect(
                            brush = Brush.verticalGradient(listOf(Color(0xFFFFB703).copy(alpha = 0.25f), Color(0xFFFFB703).copy(alpha = 0.05f))),
                            topLeft = Offset(lFrac * w, 8f),
                            size = Size((hFrac - lFrac) * w, h - 14f)
                        )
                        drawLine(Color(0xFFE08B1A), Offset(lFrac * w, 6f), Offset(lFrac * w, h - 6f), 2f)
                        drawLine(Color(0xFFE08B1A), Offset(hFrac * w, 6f), Offset(hFrac * w, h - 6f), 2f)
                        drawLine(Color(0xFFFFB703), Offset(0f, h * 0.16f), Offset(w, h * 0.16f), 1.8f)
                        for (i in 0 until 64) {
                            val t = i / 64f
                            val inBand = t in lFrac..hFrac
                            val amp = (if (inBand) 0.34f else 0.12f) * (0.4f + 0.6f * abs(sin(i * 1.7f)))
                            drawLine(
                                color = if (inBand) Color(0xFF7D4B09) else Color(0xFF7D4B09).copy(alpha = 0.35f),
                                start = Offset(t * w, cy - h * amp),
                                end = Offset(t * w, cy + h * amp),
                                strokeWidth = 1.6f
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf("80 Hz", "300 Hz", "1 kHz", "3.4 kHz", "8 kHz", "20 kHz").forEach {
                            Text(it, fontFamily = JetBrainsMonoFont, fontSize = 6.5.sp, color = Color(0xFF6B4E1B))
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth().height(80.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                LuxuryDialKnob(
                    label = "BANDWIDTH",
                    value = (p.highCutHz - p.lowCutHz).coerceIn(500f, 5000f),
                    valueRange = 500f..5000f,
                    onValueChange = { span -> onChange(p.copy(highCutHz = (p.lowCutHz + span).coerceIn(1200f, 9000f))) },
                    displayValue = "$bwPct%",
                    size = 42.dp,
                    ringColor = Color(0xFFC98B1E),
                    darkText = true,
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(Color(0xDDFBF3DF)).border(0.9.dp, Color(0xFFD5B060), RoundedCornerShape(8.dp)).padding(vertical = 4.dp)
                )
                LuxuryDialKnob(
                    label = "CRACKLE",
                    value = p.grit,
                    valueRange = 0f..1f,
                    onValueChange = { onChange(p.copy(grit = it)) },
                    displayValue = "${(p.grit * 100).toInt()}%",
                    size = 42.dp,
                    ringColor = Color(0xFFC98B1E),
                    darkText = true,
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(Color(0xDDFBF3DF)).border(0.9.dp, Color(0xFFD5B060), RoundedCornerShape(8.dp)).padding(vertical = 4.dp)
                )
                LuxuryDialKnob(
                    label = "DRIVE",
                    value = p.mix,
                    valueRange = 0f..1f,
                    onValueChange = { onChange(p.copy(mix = it)) },
                    displayValue = "${(p.mix * 100).toInt()}%",
                    size = 42.dp,
                    ringColor = Color(0xFFC98B1E),
                    darkText = true,
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(Color(0xDDFBF3DF)).border(0.9.dp, Color(0xFFD5B060), RoundedCornerShape(8.dp)).padding(vertical = 4.dp)
                )
                LuxuryModePillGroup(
                    title = "TYPE",
                    options = listOf("ROTARY", "CELL", "RADIO"),
                    selectedIndex = typeIdx,
                    onSelect = { i ->
                        typeIdx = i
                        onChange(
                            when (i) {
                                0 -> p.copy(lowCutHz = 300f, highCutHz = 3400f, grit = 0.30f)
                                1 -> p.copy(lowCutHz = 480f, highCutHz = 3800f, grit = 0.55f)
                                else -> p.copy(lowCutHz = 600f, highCutHz = 5200f, grit = 0.42f)
                            }
                        )
                    },
                    activeBrush = GoldButtonBrush,
                    activeTextColor = Color(0xFF281900),
                    darkPanel = false,
                    modifier = Modifier.weight(1.7f)
                )
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "TELEPHONE FX", darkText = true, allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}
