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
import androidx.compose.material.icons.filled.Mic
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.PedalZoomKnobDialog
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.SpaceGroteskFont
import com.example.ui.theme.TextPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.math.sin

data class PedalPalette(
    val top: Color,
    val main: Color,
    val deep: Color,
    val ink: Color,
    val accentSoft: Color,
    val darkBar: Color = Color(0xFF1D2127),
    val knobDark: Color = Color(0xFF202224),
    val meterWhite: Boolean = true,
    val lightInkOnBody: Boolean = false
)

data class PedalMiniKnobSpec(
    val label: String,
    val valueText: String,
    val norm: Float,
    val onNormChange: (Float) -> Unit
)

data class PedalPresetEntry(
    val name: String,
    val apply: () -> Unit
)

enum class PedalVisualKind {
    TUNE_CURVE,
    EQ_CURVE,
    COMP_CURVE,
    REVERB_RIPPLES,
    DELAY_TAPS,
    CHORUS_WAVE,
    FLANGER_COMB,
    LIMITER_WALL
}

/**
 * Unified clean boutique matte pedal faceplate (MXR Phase-90 aesthetic) shared by all Grand effects:
 * - Slim dark charcoal top bar: Effects / <Name>, glowing ON switch, Track mic, Preset dropdown
 * - Clean spacious matte pedal body with unique signature color:
 *   - Left: Minimal live visualizer + clean short caption + optional compact pills slot
 *   - Center: GIANT hero knob with dense radial tick ring, sharp pointer, bold label & dark readout pill
 *   - Right: ON LED, crisp horizontal IN/OUT meters, clean secondary knobs (zero clutter!)
 * - Bottom bar: Wide dark BYPASS button, MIX ruler slider with white slotted cap + XX% pill
 * - Slim dark bottom status strip
 */
@Composable
fun GrandBoutiquePedalFaceplate(
    title: String,
    subtitle: String,
    badgeLine: String,
    trackName: String,
    palette: PedalPalette,
    enabled: Boolean,
    heroLabel: String,
    heroValueText: String,
    heroNorm: Float,
    heroScaleLabels: List<Pair<Float, String>>,
    onHeroNormChange: (Float) -> Unit,
    secondaryKnobs: List<PedalMiniKnobSpec>,
    mix: Float,
    showMixSlider: Boolean = true,
    onMix: (Float) -> Unit = {},
    presets: List<PedalPresetEntry>,
    peakLevel: Float,
    grDb: Float = 0f,
    visualKind: PedalVisualKind,
    visualParamA: Float = 0.5f,
    visualParamB: Float = 0.5f,
    extraLeftContent: (@Composable ColumnScope.() -> Unit)? = null,
    layoutMode: PedalLayoutMode = PedalLayoutMode.HERO_KNOB,
    showHeroInFaders: Boolean = true,
    onToggleEnabled: () -> Unit,
    modifier: Modifier = Modifier
) {
    var presetMenuOpen by remember { mutableStateOf(false) }
    var selectedPreset by remember(title) { mutableStateOf(presets.firstOrNull()?.name ?: "Default") }

    val inDbText = if (peakLevel <= 0.001f) "-∞ dB" else String.format("%.1f dB", 20f * log10(peakLevel.coerceAtLeast(0.001f)))
    val outLevel = (peakLevel * if (enabled) 0.92f else 1f).coerceIn(0f, 1f)
    val outDbText = if (outLevel <= 0.001f) "-∞ dB" else String.format("%.1f dB", 20f * log10(outLevel.coerceAtLeast(0.001f)))

    val labelInk = if (palette.lightInkOnBody) Color.White else palette.ink
    val subInk = if (palette.lightInkOnBody) Color.White.copy(alpha = 0.80f) else palette.ink.copy(alpha = 0.80f)
    val tickOff = if (palette.lightInkOnBody) Color.Black.copy(alpha = 0.42f) else palette.deep.copy(alpha = 0.65f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.main)
    ) {
        // ── 1. DARK CHARCOAL TOP TITLE STRIP (30dp) ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .background(palette.darkBar)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Effects / ", fontSize = 9.5.sp, color = Color(0xFF9EA6B2))
                Text(title, fontFamily = SpaceGroteskFont, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)

                Box(Modifier.width(1.dp).height(14.dp).background(Color(0xFF39404A)))

                // Glowing ON pill switch
                Row(
                    modifier = Modifier
                        .height(19.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (enabled) palette.main.copy(alpha = 0.25f) else Color(0xFF282E36))
                        .border(0.9.dp, if (enabled) palette.top else Color(0xFF474E59), RoundedCornerShape(10.dp))
                        .clickable(onClick = onToggleEnabled)
                        .padding(horizontal = 7.dp)
                        .testTag("pedal_on_pill_${title.lowercase().replace(' ', '_')}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .shadow(if (enabled) 5.dp else 0.dp, CircleShape, ambientColor = palette.top, spotColor = palette.top)
                            .clip(CircleShape)
                            .background(if (enabled) palette.top else Color(0xFF5A616C))
                    )
                    Text(
                        text = if (enabled) "ON" else "OFF",
                        fontSize = 7.4.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (enabled) Color.White else Color(0xFF9EA6B2)
                    )
                }

                Box(Modifier.width(1.dp).height(14.dp).background(Color(0xFF39404A)))

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(Icons.Filled.Mic, contentDescription = null, tint = Color(0xFFD0D6DE), modifier = Modifier.size(11.dp))
                    Text(trackName, fontSize = 9.sp, color = Color(0xFFDDE2E8), maxLines = 1)
                }

                if (presets.isNotEmpty()) {
                    Box {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { presetMenuOpen = true }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text("Preset:", fontSize = 9.sp, color = Color(0xFF8C96A5))
                            Text(selectedPreset, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1)
                        }
                        DropdownMenu(
                            expanded = presetMenuOpen,
                            onDismissRequest = { presetMenuOpen = false },
                            modifier = Modifier.background(palette.darkBar).border(0.9.dp, palette.top)
                        ) {
                            presets.forEach { entry ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = entry.name,
                                            color = if (entry.name == selectedPreset) palette.top else TextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = if (entry.name == selectedPreset) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        presetMenuOpen = false
                                        selectedPreset = entry.name
                                        entry.apply()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── 2. CLEAN MATTE BOUTIQUE PEDAL BODY ──
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(palette.top, palette.main, palette.deep)))
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val heroSpec = remember(heroLabel, heroValueText, heroNorm, onHeroNormChange) {
                    PedalMiniKnobSpec(heroLabel, heroValueText, heroNorm, onHeroNormChange)
                }
                when (layoutMode) {
                    PedalLayoutMode.VERTICAL_FADERS -> {
                        val faders = if (showHeroInFaders) listOf(heroSpec) + secondaryKnobs else secondaryKnobs
                        PedalVerticalFadersBody(
                            faders = faders.ifEmpty { listOf(heroSpec) },
                            subtitle = subtitle, badgeLine = badgeLine, palette = palette,
                            enabled = enabled, peakLevel = peakLevel, inDbText = inDbText,
                            outLevel = outLevel, outDbText = outDbText, grDb = grDb,
                            visualKind = visualKind, visualParamA = visualParamA, visualParamB = visualParamB,
                            labelInk = labelInk, subInk = subInk, extraLeftContent = extraLeftContent
                        )
                    }
                    PedalLayoutMode.TWIN_DIALS -> {
                        PedalTwinDialsBody(
                            dialA = heroSpec,
                            dialB = secondaryKnobs.firstOrNull(),
                            sliders = secondaryKnobs.drop(1),
                            subtitle = subtitle, badgeLine = badgeLine, palette = palette,
                            enabled = enabled, peakLevel = peakLevel, inDbText = inDbText,
                            outLevel = outLevel, outDbText = outDbText, grDb = grDb,
                            visualKind = visualKind, visualParamA = visualParamA, visualParamB = visualParamB,
                            labelInk = labelInk, subInk = subInk, tickOff = tickOff, extraLeftContent = extraLeftContent
                        )
                    }
                    PedalLayoutMode.CYCLE_RACK -> {
                        PedalCycleRackBody(
                            primaryDial = heroSpec,
                            bars = secondaryKnobs,
                            subtitle = subtitle, badgeLine = badgeLine, palette = palette,
                            enabled = enabled, peakLevel = peakLevel, inDbText = inDbText,
                            outLevel = outLevel, outDbText = outDbText, grDb = grDb,
                            visualKind = visualKind, visualParamA = visualParamA, visualParamB = visualParamB,
                            labelInk = labelInk, subInk = subInk, tickOff = tickOff, extraLeftContent = extraLeftContent
                        )
                    }
                    PedalLayoutMode.HERO_KNOB -> {
                        // LEFT: Clean Minimal Visualizer + Subtitle + Optional Compact Controls
                        Column(
                            modifier = Modifier
                                .weight(0.30f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            PedalCleanVisualizer(
                                kind = visualKind,
                                paramA = visualParamA,
                                paramB = visualParamB,
                                grDb = grDb,
                                lightInk = palette.lightInkOnBody,
                                ink = labelInk,
                                accentSoft = palette.accentSoft,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = subtitle,
                                    fontFamily = SpaceGroteskFont,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = labelInk,
                                    lineHeight = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = badgeLine,
                                    fontSize = 6.4.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = subInk,
                                    lineHeight = 7.sp,
                                    maxLines = 1
                                )
                                if (extraLeftContent != null) {
                                    Spacer(Modifier.height(2.dp))
                                    extraLeftContent()
                                }
                            }
                        }

                        // CENTER: GIANT Primary Hero Rotary Knob (tap to zoom!)
                        var showHeroZoom by remember { mutableStateOf(false) }
                        if (showHeroZoom) {
                            PedalZoomKnobDialog(
                                label = heroLabel,
                                valueText = heroValueText,
                                norm = heroNorm,
                                defaultNorm = 0.5f,
                                accentColor = palette.top,
                                onNormChange = onHeroNormChange,
                                onDismiss = { showHeroZoom = false }
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(0.36f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            PedalGiantHeroKnob(
                                norm = heroNorm,
                                scaleLabels = heroScaleLabels,
                                knobDark = palette.knobDark,
                                labelInk = labelInk,
                                tickOff = tickOff,
                                onNormChange = onHeroNormChange,
                                onTapZoom = { showHeroZoom = true }
                            )
                            Text(
                                text = heroLabel,
                                fontFamily = SpaceGroteskFont,
                                fontSize = 9.2.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp,
                                color = labelInk,
                                maxLines = 1
                            )
                            Spacer(Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(palette.knobDark)
                                    .border(0.8.dp, Color(0xFF0E1012), RoundedCornerShape(5.dp))
                                    .clickable { showHeroZoom = true }
                                    .padding(horizontal = 15.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = heroValueText,
                                    fontFamily = JetBrainsMonoFont,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }

                        // RIGHT: ON LED + Horizontal IN/OUT Meters + Clean Secondary Knobs Grid (tap any knob to zoom!)
                        Column(
                            modifier = Modifier
                                .weight(0.34f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            PedalMetersHeader(enabled, peakLevel, inDbText, outLevel, outDbText, labelInk, palette.deep)

                            if (secondaryKnobs.isNotEmpty()) {
                                if (secondaryKnobs.size <= 2) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        secondaryKnobs.forEach { k ->
                                            PedalSecondaryKnob(
                                                spec = k,
                                                knobDark = palette.knobDark,
                                                accentColor = palette.top,
                                                labelInk = labelInk,
                                                tickOff = tickOff,
                                                knobSize = 46.dp
                                            )
                                        }
                                    }
                                } else if (secondaryKnobs.size == 3) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        secondaryKnobs.forEach { k ->
                                            PedalSecondaryKnob(
                                                spec = k,
                                                knobDark = palette.knobDark,
                                                accentColor = palette.top,
                                                labelInk = labelInk,
                                                tickOff = tickOff,
                                                knobSize = 38.dp
                                            )
                                        }
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceEvenly
                                        ) {
                                            secondaryKnobs.take(2).forEach { k ->
                                                PedalSecondaryKnob(k, palette.knobDark, palette.top, labelInk, tickOff, knobSize = 36.dp)
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceEvenly
                                        ) {
                                            secondaryKnobs.drop(2).take(2).forEach { k ->
                                                PedalSecondaryKnob(k, palette.knobDark, palette.top, labelInk, tickOff, knobSize = 36.dp)
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(1.dp))
                        }
                    }
                }
            }

            // ── 3. BOTTOM PEDAL CONTROLS BAR: BYPASS | MIX Ruler Slider | XX% ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val bypassed = !enabled
                Row(
                    modifier = Modifier
                        .width(104.dp)
                        .height(30.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(palette.knobDark)
                        .border(0.9.dp, if (bypassed) Color.White else Color(0xFF141414), RoundedCornerShape(5.dp))
                        .clickable(onClick = onToggleEnabled)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (bypassed) Color(0xFFFFB240) else Color.Transparent)
                            .border(1.dp, if (bypassed) Color.White else Color(0xFF5D626A), CircleShape)
                    )
                    Text(
                        text = if (bypassed) "BYPASSED" else "BYPASS",
                        fontFamily = SpaceGroteskFont,
                        fontSize = 8.4.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                        color = if (bypassed) Color(0xFFFFB240) else Color.White
                    )
                }

                if (showMixSlider) {
                    Text("MIX", fontFamily = SpaceGroteskFont, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = labelInk)

                    val curOnMix by rememberUpdatedState(onMix)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp)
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
                            val w = size.width
                            val cy = size.height * 0.38f
                            val r = 7.dp.toPx()
                            val endX = (w - r).coerceAtLeast(r + 1f)
                            val tx = r + mix.coerceIn(0f, 1f) * (endX - r)

                            drawLine(Color.Black.copy(0.32f), Offset(r, cy), Offset(endX, cy), 3.dp.toPx(), StrokeCap.Round)
                            drawLine(palette.knobDark, Offset(r, cy), Offset(tx, cy), 3.dp.toPx(), StrokeCap.Round)

                            val ticks = 20
                            for (i in 0..ticks) {
                                val x = r + (i.toFloat() / ticks) * (endX - r)
                                val major = i % 5 == 0
                                drawLine(
                                    labelInk.copy(alpha = if (major) 0.85f else 0.40f),
                                    Offset(x, cy + 5.dp.toPx()),
                                    Offset(x, cy + if (major) 10.dp.toPx() else 7.5.dp.toPx()),
                                    if (major) 1.1.dp.toPx() else 0.7.dp.toPx()
                                )
                            }

                            drawCircle(palette.knobDark, r + 1.1.dp.toPx(), Offset(tx, cy))
                            drawCircle(Color.White, r - 0.3.dp.toPx(), Offset(tx, cy))
                            drawLine(palette.knobDark, Offset(tx, cy - 4.dp.toPx()), Offset(tx, cy + 4.dp.toPx()), 1.5.dp.toPx(), StrokeCap.Round)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("0%", fontSize = 5.6.sp, fontWeight = FontWeight.Bold, color = subInk)
                            Text("100%", fontSize = 5.6.sp, fontWeight = FontWeight.Bold, color = subInk)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(22.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(palette.knobDark),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${(mix * 100f).roundToInt()}%",
                            fontFamily = JetBrainsMonoFont,
                            fontSize = 8.4.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        // ── 4. BOTTOM DARK STATUS STRIP (16dp) ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
                .background(palette.darkBar)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title.uppercase(), fontSize = 6.2.sp, letterSpacing = 0.8.sp, color = Color(0xFF8C96A5))
            Text("v3.5 • STEREO", fontFamily = JetBrainsMonoFont, fontSize = 6.2.sp, color = Color(0xFF8C96A5))
        }
    }
}

@Composable
private fun PedalGiantHeroKnob(
    norm: Float,
    scaleLabels: List<Pair<Float, String>>,
    knobDark: Color,
    labelInk: Color,
    tickOff: Color,
    onNormChange: (Float) -> Unit,
    onTapZoom: () -> Unit
) {
    val curNorm by rememberUpdatedState(norm)
    val curOnNorm by rememberUpdatedState(onNormChange)
    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = Modifier
            .size(124.dp)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onTapZoom() })
            }
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    curOnNorm((curNorm - drag.y / 140f).coerceIn(0f, 1f))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(122.dp)) {
            val r = size.minDimension / 2f
            val c = Offset(size.width / 2f, size.height / 2f)

            val lblR = r - 7.dp.toPx()
            scaleLabels.forEach { (f, txt) ->
                val ang = Math.toRadians((135f + f * 270f).toDouble())
                val tm = textMeasurer.measure(
                    txt,
                    TextStyle(color = labelInk.copy(alpha = 0.9f), fontSize = 5.8.sp, fontWeight = FontWeight.SemiBold, fontFamily = JetBrainsMonoFont)
                )
                drawText(
                    tm,
                    topLeft = Offset(
                        c.x + cos(ang).toFloat() * lblR - tm.size.width / 2f,
                        c.y + sin(ang).toFloat() * lblR - tm.size.height / 2f
                    )
                )
            }

            val tickCount = 36
            val outerTickR = r - 15.dp.toPx()
            val innerTickR = r - 21.dp.toPx()
            for (i in 0 until tickCount) {
                val frac = i.toFloat() / (tickCount - 1)
                val ang = Math.toRadians((135f + frac * 270f).toDouble())
                val lit = frac <= norm + 0.01f
                drawLine(
                    color = if (lit) Color.White else tickOff,
                    start = Offset(c.x + cos(ang).toFloat() * innerTickR, c.y + sin(ang).toFloat() * innerTickR),
                    end = Offset(c.x + cos(ang).toFloat() * outerTickR, c.y + sin(ang).toFloat() * outerTickR),
                    strokeWidth = if (i % 6 == 0) 2.1.dp.toPx() else 1.5.dp.toPx(),
                    cap = StrokeCap.Butt
                )
            }

            val capR = r - 24.dp.toPx()
            drawCircle(Color.Black.copy(alpha = 0.38f), capR + 2.dp.toPx(), Offset(c.x, c.y + 3.dp.toPx()))
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFF34383D), knobDark, Color(0xFF131517)), Offset(c.x - capR * 0.25f, c.y - capR * 0.3f), capR * 1.4f),
                radius = capR,
                center = c
            )
            drawCircle(Color(0xFF474C52), capR, c, style = Stroke(1.dp.toPx()))

            val ang = Math.toRadians((135f + norm * 270f).toDouble())
            drawLine(
                Color.White,
                Offset(c.x, c.y),
                Offset(c.x + cos(ang).toFloat() * (capR * 0.90f), c.y + sin(ang).toFloat() * (capR * 0.90f)),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun PedalSecondaryKnob(
    spec: PedalMiniKnobSpec,
    knobDark: Color,
    accentColor: Color,
    labelInk: Color,
    tickOff: Color,
    knobSize: Dp
) {
    val curNorm by rememberUpdatedState(spec.norm)
    val curOnNorm by rememberUpdatedState(spec.onNormChange)
    var showZoom by remember { mutableStateOf(false) }

    if (showZoom) {
        PedalZoomKnobDialog(
            label = spec.label,
            valueText = spec.valueText,
            norm = spec.norm,
            defaultNorm = 0.5f,
            accentColor = accentColor,
            onNormChange = spec.onNormChange,
            onDismiss = { showZoom = false }
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            text = spec.label,
            fontSize = 6.2.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            color = labelInk,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .size(knobSize + 6.dp)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { showZoom = true })
                }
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
                val arcR = r - 2.dp.toPx()
                drawArc(tickOff, 135f, 270f, false, Offset(c.x - arcR, c.y - arcR), Size(arcR * 2, arcR * 2), style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
                drawArc(Color.White, 135f, spec.norm.coerceIn(0f, 1f) * 270f, false, Offset(c.x - arcR, c.y - arcR), Size(arcR * 2, arcR * 2), style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
                val capR = (arcR - 3.6.dp.toPx()).coerceAtLeast(8.dp.toPx())
                drawCircle(knobDark, capR, c)
                drawCircle(Color(0xFF474C52), capR, c, style = Stroke(0.8.dp.toPx()))
                val ang = Math.toRadians((135f + spec.norm * 270f).toDouble())
                drawLine(Color.White, c, Offset(c.x + cos(ang).toFloat() * (capR * 0.85f), c.y + sin(ang).toFloat() * (capR * 0.85f)), 1.6.dp.toPx(), StrokeCap.Round)
            }
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(knobDark)
                .clickable { showZoom = true }
                .padding(horizontal = 6.dp, vertical = 1.dp)
        ) {
            Text(
                text = spec.valueText,
                fontFamily = JetBrainsMonoFont,
                fontSize = 6.4.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun PedalMeterRow(label: String, level: Float, dbText: String, labelInk: Color, deepColor: Color) {
    val norm = level.coerceIn(0f, 1f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(label, fontSize = 6.2.sp, fontWeight = FontWeight.Bold, color = labelInk)
        Box(
            modifier = Modifier
                .width(56.dp)
                .height(8.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.Black.copy(alpha = 0.28f))
                .border(0.6.dp, deepColor.copy(0.65f), RoundedCornerShape(2.dp))
                .padding(1.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val segs = 14
                val gap = 1.dp.toPx()
                val segW = (size.width - gap * (segs - 1)) / segs
                val lit = (norm * segs).roundToInt()
                for (i in 0 until segs) {
                    drawRect(
                        color = if (i < lit) Color.White.copy(alpha = 0.92f) else Color.Transparent,
                        topLeft = Offset(i * (segW + gap), 0f),
                        size = Size(segW, size.height)
                    )
                }
            }
        }
        Text(dbText, fontFamily = JetBrainsMonoFont, fontSize = 6.4.sp, fontWeight = FontWeight.Bold, color = labelInk, modifier = Modifier.width(34.dp))
    }
}

@Composable
internal fun PedalCleanVisualizer(
    kind: PedalVisualKind,
    paramA: Float,
    paramB: Float,
    grDb: Float,
    lightInk: Boolean,
    ink: Color,
    accentSoft: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h * 0.50f
        val gridCol = (if (lightInk) Color.White else ink).copy(alpha = 0.20f)
        for (i in 1..4) {
            val gx = w * i / 5f
            drawLine(gridCol, Offset(gx, h * 0.1f), Offset(gx, h * 0.9f), 0.7.dp.toPx())
        }
        drawLine(gridCol, Offset(0f, cy), Offset(w, cy), 0.7.dp.toPx())

        when (kind) {
            PedalVisualKind.REVERB_RIPPLES -> {
                for (i in 1..5) {
                    val rr = h * (0.12f + i * 0.08f) * (0.7f + paramA * 0.35f)
                    drawCircle(Color.White.copy(alpha = (0.65f - i * 0.1f).coerceAtLeast(0.15f)), rr, Offset(w * 0.5f, cy), style = Stroke(1.3.dp.toPx()))
                }
                drawCircle(Color.White, 3.dp.toPx(), Offset(w * 0.5f, cy))
            }
            PedalVisualKind.DELAY_TAPS -> {
                val taps = 6
                val gap = (w * 0.85f) / taps
                for (i in 0 until taps) {
                    val decay = Math.pow(paramB.coerceIn(0.2f, 0.92f).toDouble(), i.toDouble()).toFloat()
                    val bh = h * 0.68f * decay
                    val bx = w * 0.08f + i * gap * (0.55f + paramA * 0.45f)
                    if (bx < w - 4.dp.toPx()) {
                        drawLine(Color.White.copy(alpha = (0.95f - i * 0.12f).coerceAtLeast(0.25f)), Offset(bx, h * 0.85f), Offset(bx, h * 0.85f - bh), 4.dp.toPx(), StrokeCap.Round)
                    }
                }
            }
            PedalVisualKind.COMP_CURVE, PedalVisualKind.LIMITER_WALL -> {
                val tx = w * (0.25f + paramA.coerceIn(0f, 1f) * 0.55f)
                val ty = h * (0.80f - paramA.coerceIn(0f, 1f) * 0.60f)
                val slope = if (kind == PedalVisualKind.LIMITER_WALL) 0.06f else (1f - paramB.coerceIn(0f, 1f) * 0.85f)
                val p = Path().apply {
                    moveTo(0f, h * 0.90f)
                    lineTo(tx, ty)
                    lineTo(w, (ty - (w - tx) * slope * 0.45f).coerceAtLeast(h * 0.08f))
                }
                drawPath(p, Color.White, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                drawCircle(Color.White, 4.dp.toPx(), Offset(tx, ty))
                // Subtle GR indicator bar along right edge
                val grNorm = (kotlin.math.abs(grDb) / 18f).coerceIn(0f, 1f)
                if (grNorm > 0.02f) {
                    drawLine(accentSoft, Offset(w - 4.dp.toPx(), h * 0.12f), Offset(w - 4.dp.toPx(), h * (0.12f + grNorm * 0.72f)), 4.dp.toPx(), StrokeCap.Round)
                }
            }
            PedalVisualKind.EQ_CURVE -> {
                val p = Path()
                for (i in 0..36) {
                    val t = i / 36f
                    val y = cy - sin(t * 2f * PI.toFloat()) * (h * 0.24f) * (paramA * 2f - 1f) - cos(t * 3f * PI.toFloat()) * (h * 0.14f) * (paramB * 2f - 1f)
                    if (i == 0) p.moveTo(t * w, y) else p.lineTo(t * w, y)
                }
                drawPath(p, Color.White, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
            }
            else -> {
                val freqVis = 1.1f + paramA * 2.0f
                val amp = h * (0.18f + paramB * 0.20f)
                val p1 = Path()
                val p2 = Path()
                for (i in 0..48) {
                    val t = i / 48f
                    val x = t * w
                    val y1 = cy - sin(t * 2f * PI.toFloat() * freqVis) * amp
                    val y2 = cy + sin(t * 2f * PI.toFloat() * freqVis + 0.7f) * amp * 0.72f
                    if (i == 0) { p1.moveTo(x, y1); p2.moveTo(x, y2) }
                    else { p1.lineTo(x, y1); p2.lineTo(x, y2) }
                }
                drawPath(p2, accentSoft.copy(alpha = 0.7f), style = Stroke(1.3.dp.toPx(), cap = StrokeCap.Round))
                drawPath(p1, Color.White.copy(alpha = 0.92f), style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))
                drawCircle(Color.White, 3.2.dp.toPx(), Offset(w * 0.5f, cy - sin(PI.toFloat() * freqVis) * amp))
            }
        }
    }
}
