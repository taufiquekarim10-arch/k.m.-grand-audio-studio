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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.PedalZoomKnobDialog
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.SpaceGroteskFont
import kotlin.math.cos
import kotlin.math.sin

enum class PedalLayoutMode {
    HERO_KNOB,        // Classic Phase-90 giant central rotary knob + side knobs
    VERTICAL_FADERS,  // Tall spacious vertical matte studio faders + live curve
    TWIN_DIALS,       // Two balanced side-by-side dials + horizontal fine sliders
    CYCLE_RACK        // Tactile cycle/selector bank + mixed dial & horizontal faders
}

@Composable
internal fun PedalMetersHeader(
    enabled: Boolean,
    peakLevel: Float,
    inDbText: String,
    outLevel: Float,
    outDbText: String,
    labelInk: Color,
    deepColor: Color
) {
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .shadow(if (enabled) 6.dp else 0.dp, CircleShape, ambientColor = Color(0xFFFF3322), spotColor = Color(0xFFFF3322))
                    .clip(CircleShape)
                    .background(if (enabled) Color(0xFFFF4532) else Color(0xFF3A1A1A))
                    .border(0.8.dp, Color(0x99FFFFFF), CircleShape)
            )
            Text("ON", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = labelInk)
        }
        PedalMeterRow("IN", peakLevel, inDbText, labelInk, deepColor)
        PedalMeterRow("OUT", outLevel, outDbText, labelInk, deepColor)
    }
}

// ── LAYOUT 2: TALL SPACIOUS VERTICAL STUDIO FADERS (EQs, Multiband, Amp, Bass Boost) ──
@Composable
internal fun RowScope.PedalVerticalFadersBody(
    faders: List<PedalMiniKnobSpec>,
    subtitle: String,
    badgeLine: String,
    palette: PedalPalette,
    enabled: Boolean,
    peakLevel: Float,
    inDbText: String,
    outLevel: Float,
    outDbText: String,
    grDb: Float,
    visualKind: PedalVisualKind,
    visualParamA: Float,
    visualParamB: Float,
    labelInk: Color,
    subInk: Color,
    extraLeftContent: (@Composable ColumnScope.() -> Unit)?
) {
    // LEFT: Clean live visualizer + cycle pills + compact IN/OUT meters
    Column(
        modifier = Modifier
            .weight(0.32f)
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
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(subtitle, fontFamily = SpaceGroteskFont, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = labelInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(badgeLine, fontSize = 6.4.sp, fontWeight = FontWeight.SemiBold, color = subInk, maxLines = 1)
            if (extraLeftContent != null) {
                extraLeftContent()
            }
            Spacer(Modifier.height(1.dp))
            PedalMetersHeader(enabled, peakLevel, inDbText, outLevel, outDbText, labelInk, palette.deep)
        }
    }

    Spacer(Modifier.width(12.dp))

    // RIGHT: Full-height spacious vertical matte studio faders with tap-to-zoom readout pills
    Row(
        modifier = Modifier
            .weight(0.68f)
            .fillMaxHeight()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        faders.forEach { spec ->
            PedalTallVerticalFader(
                spec = spec,
                palette = palette,
                labelInk = labelInk,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun PedalTallVerticalFader(
    spec: PedalMiniKnobSpec,
    palette: PedalPalette,
    labelInk: Color,
    modifier: Modifier = Modifier
) {
    val curNorm by rememberUpdatedState(spec.norm.coerceIn(0f, 1f))
    val curOnChange by rememberUpdatedState(spec.onNormChange)
    var showZoom by remember { mutableStateOf(false) }

    if (showZoom) {
        PedalZoomKnobDialog(
            label = spec.label,
            valueText = spec.valueText,
            norm = spec.norm,
            defaultNorm = 0.5f,
            accentColor = palette.top,
            onNormChange = spec.onNormChange,
            onDismiss = { showZoom = false }
        )
    }

    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = spec.label,
            fontFamily = SpaceGroteskFont,
            fontSize = 7.4.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            color = labelInk,
            maxLines = 1
        )

        // Full-height tall fader track (fills all available vertical space!)
        Box(
            modifier = Modifier
                .weight(1f)
                .width(48.dp)
                .padding(vertical = 4.dp)
                .pointerInput(Unit) {
                    detectTapGestures { pos ->
                        val frac = 1f - (pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        curOnChange(frac)
                    }
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val frac = 1f - (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        curOnChange(frac)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val pad = 10.dp.toPx()
                val topY = pad
                val botY = (size.height - pad).coerceAtLeast(topY + 1f)
                val travel = botY - topY
                val thumbY = botY - curNorm * travel

                // Side ruler ticks
                val ticks = 10
                for (i in 0..ticks) {
                    val ty = topY + (i.toFloat() / ticks) * travel
                    val major = i % 5 == 0
                    val halfSpan = if (major) 14.dp.toPx() else 10.dp.toPx()
                    val strokeW = if (major) 1.2.dp.toPx() else 0.7.dp.toPx()
                    val col = labelInk.copy(alpha = if (major) 0.75f else 0.35f)
                    drawLine(col, Offset(cx - halfSpan, ty), Offset(cx - 5.dp.toPx(), ty), strokeW)
                    drawLine(col, Offset(cx + 5.dp.toPx(), ty), Offset(cx + halfSpan, ty), strokeW)
                }

                // Recessed dark slot
                drawLine(Color.Black.copy(alpha = 0.48f), Offset(cx, topY), Offset(cx, botY), 5.dp.toPx(), StrokeCap.Round)
                drawLine(Color.White.copy(alpha = 0.85f), Offset(cx, botY), Offset(cx, thumbY), 3.dp.toPx(), StrokeCap.Round)

                // Tactile matte white-slotted studio fader cap
                val capW = 28.dp.toPx()
                val capH = 16.dp.toPx()
                val left = cx - capW / 2f
                val top = thumbY - capH / 2f
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.35f),
                    topLeft = Offset(left, top + 2.dp.toPx()),
                    size = Size(capW, capH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx())
                )
                drawRoundRect(
                    color = palette.knobDark,
                    topLeft = Offset(left, top),
                    size = Size(capW, capH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx())
                )
                drawRoundRect(
                    color = Color(0xFF565E68),
                    topLeft = Offset(left, top),
                    size = Size(capW, capH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()),
                    style = Stroke(0.9.dp.toPx())
                )
                drawLine(Color.White, Offset(left + 5.dp.toPx(), thumbY), Offset(left + capW - 5.dp.toPx(), thumbY), 2.dp.toPx(), StrokeCap.Round)
            }
        }

        // Value badge — TAP to open v3.5 zoomed precision dial!
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(palette.knobDark)
                .border(0.7.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(4.dp))
                .clickable { showZoom = true }
                .padding(horizontal = 7.dp, vertical = 2.dp)
        ) {
            Text(
                text = spec.valueText,
                fontFamily = JetBrainsMonoFont,
                fontSize = 7.2.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

// ── LAYOUT 3: TWIN BALANCED DIALS + HORIZONTAL SLIDERS (Delays, Compressors, Limiters) ──
@Composable
internal fun RowScope.PedalTwinDialsBody(
    dialA: PedalMiniKnobSpec,
    dialB: PedalMiniKnobSpec?,
    sliders: List<PedalMiniKnobSpec>,
    subtitle: String,
    badgeLine: String,
    palette: PedalPalette,
    enabled: Boolean,
    peakLevel: Float,
    inDbText: String,
    outLevel: Float,
    outDbText: String,
    grDb: Float,
    visualKind: PedalVisualKind,
    visualParamA: Float,
    visualParamB: Float,
    labelInk: Color,
    subInk: Color,
    tickOff: Color,
    extraLeftContent: (@Composable ColumnScope.() -> Unit)?
) {
    // LEFT: Live curve/taps visual + subtitle + extra button
    Column(
        modifier = Modifier
            .weight(0.24f)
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
            modifier = Modifier.fillMaxWidth().weight(1f)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(subtitle, fontFamily = SpaceGroteskFont, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = labelInk, maxLines = 1)
            Text(badgeLine, fontSize = 6.2.sp, fontWeight = FontWeight.SemiBold, color = subInk, maxLines = 1)
            if (extraLeftContent != null) {
                Spacer(Modifier.height(1.dp))
                extraLeftContent()
            }
        }
    }

    // CENTER: Twin balanced dials side-by-side (tap either dial to zoom!)
    Row(
        modifier = Modifier
            .weight(0.46f)
            .fillMaxHeight(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        PedalMediumDialWithZoom(dialA, palette, labelInk, tickOff, dialSize = 90.dp)
        if (dialB != null) {
            PedalMediumDialWithZoom(dialB, palette, labelInk, tickOff, dialSize = 90.dp)
        }
    }

    // RIGHT: ON LED + IN/OUT meters + clean horizontal ruler sliders
    Column(
        modifier = Modifier
            .weight(0.30f)
            .fillMaxHeight(),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        PedalMetersHeader(enabled, peakLevel, inDbText, outLevel, outDbText, labelInk, palette.deep)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            sliders.forEach { s ->
                PedalHorizontalBarSlider(s, palette, labelInk)
            }
        }
        Spacer(Modifier.height(1.dp))
    }
}

// ── LAYOUT 4: CYCLE BUTTON BANK + MIXED DIAL & HORIZONTAL FADERS (Tune, Filters, Utility, Creative) ──
@Composable
internal fun RowScope.PedalCycleRackBody(
    primaryDial: PedalMiniKnobSpec,
    bars: List<PedalMiniKnobSpec>,
    subtitle: String,
    badgeLine: String,
    palette: PedalPalette,
    enabled: Boolean,
    peakLevel: Float,
    inDbText: String,
    outLevel: Float,
    outDbText: String,
    grDb: Float,
    visualKind: PedalVisualKind,
    visualParamA: Float,
    visualParamB: Float,
    labelInk: Color,
    subInk: Color,
    tickOff: Color,
    extraLeftContent: (@Composable ColumnScope.() -> Unit)?
) {
    // LEFT: Tactile cycle/selector bank + compact visual
    Column(
        modifier = Modifier
            .weight(0.34f)
            .fillMaxHeight(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(subtitle, fontFamily = SpaceGroteskFont, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = labelInk, maxLines = 1)
            Text(badgeLine, fontSize = 6.5.sp, fontWeight = FontWeight.SemiBold, color = subInk, maxLines = 1)
        }
        PedalCleanVisualizer(
            kind = visualKind,
            paramA = visualParamA,
            paramB = visualParamB,
            grDb = grDb,
            lightInk = palette.lightInkOnBody,
            ink = labelInk,
            accentSoft = palette.accentSoft,
            modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 4.dp)
        )
        if (extraLeftContent != null) {
            extraLeftContent()
        }
    }

    // CENTER: Clean horizontal slider bank for secondary controls
    Column(
        modifier = Modifier
            .weight(0.34f)
            .fillMaxHeight()
            .padding(horizontal = 10.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (bars.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                bars.forEach { b ->
                    PedalHorizontalBarSlider(b, palette, labelInk)
                }
            }
        } else {
            Text("QUICK DIAL", fontSize = 7.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = subInk)
        }
    }

    // RIGHT: ON LED + IN/OUT Meters + Balanced Medium Dial (tap to zoom!)
    Column(
        modifier = Modifier
            .weight(0.32f)
            .fillMaxHeight(),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        PedalMetersHeader(enabled, peakLevel, inDbText, outLevel, outDbText, labelInk, palette.deep)
        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            PedalMediumDialWithZoom(primaryDial, palette, labelInk, tickOff, dialSize = 86.dp)
        }
    }
}

@Composable
internal fun PedalMediumDialWithZoom(
    spec: PedalMiniKnobSpec,
    palette: PedalPalette,
    labelInk: Color,
    tickOff: Color,
    dialSize: Dp
) {
    val curNorm by rememberUpdatedState(spec.norm.coerceIn(0f, 1f))
    val curOnNorm by rememberUpdatedState(spec.onNormChange)
    var showZoom by remember { mutableStateOf(false) }

    if (showZoom) {
        PedalZoomKnobDialog(
            label = spec.label,
            valueText = spec.valueText,
            norm = spec.norm,
            defaultNorm = 0.5f,
            accentColor = palette.top,
            onNormChange = spec.onNormChange,
            onDismiss = { showZoom = false }
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(dialSize + 6.dp)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { showZoom = true })
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        curOnNorm((curNorm - drag.y / 130f).coerceIn(0f, 1f))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(dialSize)) {
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)
                val tickCount = 26
                val outerR = r - 3.dp.toPx()
                val innerR = r - 8.dp.toPx()
                for (i in 0 until tickCount) {
                    val f = i.toFloat() / (tickCount - 1)
                    val ang = Math.toRadians((135f + f * 270f).toDouble())
                    drawLine(
                        color = if (f <= curNorm + 0.01f) Color.White else tickOff,
                        start = Offset(c.x + cos(ang).toFloat() * innerR, c.y + sin(ang).toFloat() * innerR),
                        end = Offset(c.x + cos(ang).toFloat() * outerR, c.y + sin(ang).toFloat() * outerR),
                        strokeWidth = if (i % 5 == 0) 2.dp.toPx() else 1.3.dp.toPx(),
                        cap = StrokeCap.Butt
                    )
                }
                val capR = (r - 11.dp.toPx()).coerceAtLeast(16.dp.toPx())
                drawCircle(Color.Black.copy(0.35f), capR + 1.5.dp.toPx(), Offset(c.x, c.y + 2.5.dp.toPx()))
                drawCircle(
                    Brush.radialGradient(listOf(Color(0xFF34383D), palette.knobDark, Color(0xFF131517)), Offset(c.x - capR * 0.2f, c.y - capR * 0.25f), capR * 1.4f),
                    capR, c
                )
                drawCircle(Color(0xFF4C535C), capR, c, style = Stroke(1.dp.toPx()))
                val ang = Math.toRadians((135f + curNorm * 270f).toDouble())
                drawLine(Color.White, c, Offset(c.x + cos(ang).toFloat() * (capR * 0.88f), c.y + sin(ang).toFloat() * (capR * 0.88f)), 2.2.dp.toPx(), StrokeCap.Round)
            }
        }
        Text(spec.label, fontFamily = SpaceGroteskFont, fontSize = 7.4.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = labelInk, maxLines = 1)
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(palette.knobDark)
                .border(0.7.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(4.dp))
                .clickable { showZoom = true }
                .padding(horizontal = 9.dp, vertical = 2.dp)
        ) {
            Text(spec.valueText, fontFamily = JetBrainsMonoFont, fontSize = 8.4.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
        }
    }
}

@Composable
internal fun PedalHorizontalBarSlider(
    spec: PedalMiniKnobSpec,
    palette: PedalPalette,
    labelInk: Color
) {
    val curNorm by rememberUpdatedState(spec.norm.coerceIn(0f, 1f))
    val curOnNorm by rememberUpdatedState(spec.onNormChange)
    var showZoom by remember { mutableStateOf(false) }

    if (showZoom) {
        PedalZoomKnobDialog(
            label = spec.label,
            valueText = spec.valueText,
            norm = spec.norm,
            defaultNorm = 0.5f,
            accentColor = palette.top,
            onNormChange = spec.onNormChange,
            onDismiss = { showZoom = false }
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(spec.label, fontSize = 6.8.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp, color = labelInk, maxLines = 1)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(palette.knobDark)
                    .clickable { showZoom = true }
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(spec.valueText, fontFamily = JetBrainsMonoFont, fontSize = 6.8.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .pointerInput(Unit) {
                    detectTapGestures { pos ->
                        curOnNorm((pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        curOnNorm((change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cy = size.height / 2f
                val r = 6.dp.toPx()
                val endX = (size.width - r).coerceAtLeast(r + 1f)
                val tx = r + curNorm * (endX - r)
                drawLine(Color.Black.copy(0.36f), Offset(r, cy), Offset(endX, cy), 4.dp.toPx(), StrokeCap.Round)
                drawLine(Color.White.copy(0.9f), Offset(r, cy), Offset(tx, cy), 3.dp.toPx(), StrokeCap.Round)
                drawCircle(palette.knobDark, r + 1.dp.toPx(), Offset(tx, cy))
                drawCircle(Color.White, r - 0.5.dp.toPx(), Offset(tx, cy))
            }
        }
    }
}
