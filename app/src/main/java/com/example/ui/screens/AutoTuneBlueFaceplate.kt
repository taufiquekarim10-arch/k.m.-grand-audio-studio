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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MusicNote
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
import com.example.audio.GrandTuneParams
import com.example.audio.MusicalScale
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.SpaceGroteskFont
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.math.sin

private val AtBgTopLeft = Color(0xFF143563)
private val AtBgMid = Color(0xFF0C182B)
private val AtBgDeep = Color(0xFF080E18)
private val AtCyan = Color(0xFF33CEFF)
private val AtCyanBright = Color(0xFF7AE8FF)
private val AtBlue = Color(0xFF2D76FF)
private val AtPurple = Color(0xFF7A56FF)
private val AtGreen = Color(0xFF32E89B)
private val AtGridLine = Color(0xFF1C3559)
private val AtNoteNames = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

/**
 * Glowing Electric-Blue "Grand Auto-Tune" Faceplate matched 1:1 to IMG-20261229-WA7397:
 * - Header: Multi-arm cyan vortex badge, "Grand Auto-Tune" white+cyan title, subtitle + active track dot,
 *   glowing capsule "AUTO KEY / Auto Detect Key: C Major" toggle switch
 * - Controls: Big RETUNE SPEED knob with radial ticks & purple→blue→cyan glow,
 *   KEY (with note icon) & SCALE dropdowns, HUMANIZE knob riding over a glowing dotted spectrum aurora,
 *   FLEX-TUNE & HOLD glowing cyan horizontal sliders with white halo thumbs
 * - Lower row: Dual stereo segmented IN/OUT meters (L/R bars + dB), stacked MIX (DRY↔WET) slider,
 *   dual-curve stepped pitch transfer graph
 * - Bottom bar: CLIP EDITOR label over vertical Draw / Erase / Snap cards (custom eraser & magnet glyphs)
 *   + gridded dual-sine pitch contour lane with glowing white nodes & playhead handle
 */
@Composable
fun AutoTuneBlueFaceplate(
    params: GrandTuneParams,
    trackName: String,
    peakLevel: Float,
    onUpdate: (GrandTuneParams) -> Unit,
    onAutoDetectKey: () -> Unit,
    onOpenPitchEditor: () -> Unit,
    modifier: Modifier = Modifier
) {
    var keyMenuOpen by remember { mutableStateOf(false) }
    var scaleMenuOpen by remember { mutableStateOf(false) }
    var clipTool by remember { mutableIntStateOf(0) } // 0=Draw, 1=Erase, 2=Snap

    val rootName = AtNoteNames.getOrElse(params.rootNote.coerceIn(0, 11)) { "C" }
    val keyFullDisplay = "$rootName ${params.scale.label}"
    val inDb = if (peakLevel <= 0.001f) "-∞ dB" else String.format("%.1f dB", 20f * log10(peakLevel.coerceAtLeast(0.001f)))
    val outLevel = (peakLevel * (0.88f + params.mix * 0.16f)).coerceIn(0f, 1f)
    val outDb = if (outLevel <= 0.001f) "-∞ dB" else String.format("%.1f dB", 20f * log10(outLevel.coerceAtLeast(0.001f)))

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(AtBgTopLeft, Color(0xFF0E203D), AtBgMid, AtBgDeep),
                    center = Offset(0.32f, 0.12f),
                    radius = 1200f
                )
            )
    ) {
        // Subtle electric cyan top-edge ambient glow + corner blue vignette
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Top horizontal rim light
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(
                        AtCyan.copy(alpha = 0.08f),
                        AtCyan.copy(alpha = 0.55f),
                        AtBlue.copy(alpha = 0.25f),
                        AtCyan.copy(alpha = 0.5f),
                        AtCyan.copy(alpha = 0.08f)
                    )
                ),
                start = Offset(0f, 1.dp.toPx()),
                end = Offset(w, 1.dp.toPx()),
                strokeWidth = 2.dp.toPx()
            )
            // Soft corner halo behind vortex badge
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(AtCyan.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(w * 0.08f, h * 0.13f),
                    radius = h * 0.38f
                ),
                radius = h * 0.38f,
                center = Offset(w * 0.08f, h * 0.13f)
            )
            // Soft halo behind AUTO KEY card
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(AtCyan.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.12f),
                    radius = h * 0.30f
                ),
                radius = h * 0.30f,
                center = Offset(w * 0.88f, h * 0.12f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // ── 1. HEADER ROW ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    // Glowing cyan spiral vortex badge
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .shadow(12.dp, RoundedCornerShape(10.dp), ambientColor = AtCyan, spotColor = AtCyan)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.radialGradient(
                                    listOf(Color(0xFF155D9E), Color(0xFF0A2A52), Color(0xFF071B36))
                                )
                            )
                            .border(
                                width = 1.4.dp,
                                brush = Brush.linearGradient(listOf(AtCyanBright, AtBlue, AtCyan)),
                                shape = RoundedCornerShape(10.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        GrandVortexGlyph(modifier = Modifier.size(30.dp))
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                                    append("Grand ")
                                }
                                withStyle(SpanStyle(color = AtCyanBright, fontWeight = FontWeight.Bold)) {
                                    append("Auto-Tune")
                                }
                            },
                            fontFamily = SpaceGroteskFont,
                            fontSize = 19.sp,
                            lineHeight = 20.sp,
                            maxLines = 1
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(0.92f),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Pitch correction • Keep it natural",
                                fontSize = 8.2.sp,
                                color = Color(0xFF9EB5D4),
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
                                        .shadow(4.dp, CircleShape, ambientColor = AtCyan, spotColor = AtCyan)
                                        .clip(CircleShape)
                                        .background(AtCyan)
                                )
                                Text(
                                    text = trackName,
                                    fontSize = 8.4.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AtCyanBright,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Glowing AUTO KEY capsule matching photo
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .shadow(10.dp, RoundedCornerShape(18.dp), ambientColor = AtCyan, spotColor = AtCyan)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xE00C2647), Color(0xE00F3058))
                            )
                        )
                        .border(
                            width = 1.4.dp,
                            brush = Brush.horizontalGradient(listOf(AtCyan, AtCyanBright, AtBlue)),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable {
                            onUpdate(params.copy(autoDetect = !params.autoDetect))
                            onAutoDetectKey()
                        }
                        .padding(horizontal = 12.dp)
                        .testTag("autotune_auto_key_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = "Auto Key",
                        tint = AtCyanBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "AUTO KEY",
                            fontFamily = SpaceGroteskFont,
                            fontSize = 9.2.sp,
                            lineHeight = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            color = Color.White
                        )
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = Color(0xFF9EB5D4))) {
                                    append("Auto Detect Key: ")
                                }
                                withStyle(SpanStyle(color = AtCyanBright, fontWeight = FontWeight.Bold)) {
                                    append(keyFullDisplay)
                                }
                            },
                            fontSize = 7.2.sp,
                            lineHeight = 8.sp,
                            maxLines = 1
                        )
                    }
                    // Glowing cyan pill switch
                    Box(
                        modifier = Modifier
                            .width(30.dp)
                            .height(16.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (params.autoDetect) {
                                    Brush.horizontalGradient(listOf(AtBlue, AtCyanBright))
                                } else {
                                    Brush.horizontalGradient(listOf(Color(0xFF233248), Color(0xFF1A2637)))
                                }
                            )
                            .border(0.7.dp, if (params.autoDetect) AtCyanBright else Color(0xFF3E5575), RoundedCornerShape(8.dp)),
                        contentAlignment = if (params.autoDetect) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(2.dp)
                                .size(12.dp)
                                .shadow(4.dp, CircleShape, ambientColor = Color.White, spotColor = Color.White)
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                    }
                }
            }

            // ── 2. MAIN UPPER CONTROLS SECTION (with flowing spectrum aurora behind Humanize) ──
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                // Oscilloscope subtle grid + purple/cyan glowing waveform & dotted spectrum bars
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Center faint grid behind Humanize & dropdowns
                    val gxStart = w * 0.28f
                    val gxEnd = w * 0.72f
                    val gyStart = h * 0.34f
                    val gyEnd = h * 0.96f
                    val step = 14.dp.toPx()
                    var gx = gxStart
                    while (gx <= gxEnd) {
                        drawLine(AtGridLine.copy(alpha = 0.22f), Offset(gx, gyStart), Offset(gx, gyEnd), 0.7f)
                        gx += step
                    }
                    var gy = gyStart
                    while (gy <= gyEnd) {
                        drawLine(AtGridLine.copy(alpha = 0.22f), Offset(gxStart, gy), Offset(gxEnd, gy), 0.7f)
                        gy += step
                    }

                    // Dotted vertical spectrum spikes extending right of Retune Speed through Humanize
                    val midY = h * 0.60f
                    val bars = 42
                    for (i in 0 until bars) {
                        val t = i.toFloat() / (bars - 1)
                        val bx = w * (0.20f + t * 0.52f)
                        val env = sin(t * PI).toFloat()
                        val amp = (0.30f + 0.70f * kotlin.math.abs(sin(t * 9.5f))) * env * h * 0.24f
                        val barCol = if (t < 0.45f) AtCyan else AtPurple
                        drawLine(
                            color = barCol.copy(alpha = 0.22f * env),
                            start = Offset(bx, midY - amp),
                            end = Offset(bx, midY + amp * 0.85f),
                            strokeWidth = 1.4.dp.toPx()
                        )
                        // Glowing dot tip
                        drawCircle(
                            color = AtCyanBright.copy(alpha = 0.45f * env),
                            radius = 1.3.dp.toPx(),
                            center = Offset(bx, midY - amp)
                        )
                    }

                    // Twin glowing spectrum ribbon curves
                    val pMain = Path()
                    val pSub = Path()
                    val pts = 72
                    for (i in 0..pts) {
                        val t = i.toFloat() / pts
                        val x = w * (0.19f + t * 0.53f)
                        val env = sin(t * PI).toFloat()
                        val y1 = midY + sin(t * 13f) * h * 0.16f * env + cos(t * 25f) * h * 0.05f * env
                        val y2 = midY - sin(t * 9f + 0.8f) * h * 0.11f * env
                        if (i == 0) {
                            pMain.moveTo(x, y1)
                            pSub.moveTo(x, y2)
                        } else {
                            pMain.lineTo(x, y1)
                            pSub.lineTo(x, y2)
                        }
                    }
                    val ribbonBrush = Brush.horizontalGradient(listOf(AtCyan.copy(0.25f), AtCyanBright.copy(0.7f), AtPurple.copy(0.65f), AtBlue.copy(0.15f)))
                    drawPath(pMain, AtPurple.copy(alpha = 0.30f), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(pMain, ribbonBrush, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(pSub, AtBlue.copy(alpha = 0.36f), style = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round))
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // LEFT: Big RETUNE SPEED Rotary Knob with ticks & SLOW/FAST
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .width(126.dp)
                            .fillMaxHeight()
                    ) {
                        val speedNorm = (1f - (params.retuneTimeMs / 250f)).coerceIn(0f, 1f)
                        Box(contentAlignment = Alignment.BottomCenter) {
                            GrandGlowingKnob(
                                norm = speedNorm,
                                onNormChange = { n ->
                                    onUpdate(params.copy(retuneTimeMs = ((1f - n) * 250f).coerceIn(0f, 250f)))
                                },
                                knobSize = 72.dp,
                                showOuterTicks = true,
                                tickCount = 23,
                                arcColors = listOf(AtPurple, AtBlue, AtCyanBright)
                            )
                            Row(
                                modifier = Modifier
                                    .width(86.dp)
                                    .offset(y = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("SLOW", fontSize = 6.2.sp, fontWeight = FontWeight.Medium, color = Color(0xFF9AB0CE))
                                Text("FAST", fontSize = 6.2.sp, fontWeight = FontWeight.Medium, color = Color(0xFF9AB0CE))
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "RETUNE SPEED",
                            fontSize = 6.8.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp,
                            color = Color(0xFFB3C8E6)
                        )
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)) {
                                    append("${params.retuneTimeMs.roundToInt()}")
                                }
                                withStyle(SpanStyle(color = Color(0xFF9AB0CE), fontWeight = FontWeight.Normal, fontSize = 9.5.sp)) {
                                    append(" ms")
                                }
                            },
                            fontFamily = JetBrainsMonoFont,
                            lineHeight = 16.sp
                        )
                    }

                    // CENTER: KEY / SCALE dropdowns (with music note icon) + HUMANIZE knob
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(vertical = 2.dp)
                    ) {
                        // Top Row: ♫ KEY [C Major ▾]  SCALE [Major ▾]
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = "Musical Key",
                                tint = AtCyanBright,
                                modifier = Modifier
                                    .padding(bottom = 6.dp)
                                    .size(16.dp)
                            )
                            // KEY Dropdown
                            Box {
                                GrandDropdownField(
                                    label = "KEY",
                                    value = keyFullDisplay,
                                    minWidth = 86.dp,
                                    onClick = { keyMenuOpen = true },
                                    tag = "autotune_key_dd"
                                )
                                DropdownMenu(
                                    expanded = keyMenuOpen,
                                    onDismissRequest = { keyMenuOpen = false },
                                    modifier = Modifier
                                        .background(Color(0xFF101D33))
                                        .border(0.9.dp, AtCyan)
                                ) {
                                    AtNoteNames.forEachIndexed { idx, note ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "$note ${params.scale.label}",
                                                    color = if (idx == params.rootNote) AtCyanBright else TextPrimary,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (idx == params.rootNote) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                keyMenuOpen = false
                                                onUpdate(params.copy(rootNote = idx))
                                            }
                                        )
                                    }
                                }
                            }

                            // SCALE Dropdown
                            Box {
                                GrandDropdownField(
                                    label = "SCALE",
                                    value = params.scale.label,
                                    minWidth = 78.dp,
                                    onClick = { scaleMenuOpen = true },
                                    tag = "autotune_scale_dd"
                                )
                                DropdownMenu(
                                    expanded = scaleMenuOpen,
                                    onDismissRequest = { scaleMenuOpen = false },
                                    modifier = Modifier
                                        .background(Color(0xFF101D33))
                                        .border(0.9.dp, AtCyan)
                                ) {
                                    MusicalScale.entries.forEach { sc ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = sc.label,
                                                    color = if (sc == params.scale) AtCyanBright else TextPrimary,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (sc == params.scale) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                scaleMenuOpen = false
                                                onUpdate(params.copy(scale = sc, enabledNotes = sc.intervals))
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // HUMANIZE Rotary Knob seated cleanly over spectrum aurora
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.offset(x = (-32).dp)
                        ) {
                            GrandGlowingKnob(
                                norm = params.humanize.coerceIn(0f, 1f),
                                onNormChange = { n -> onUpdate(params.copy(humanize = n)) },
                                knobSize = 46.dp,
                                showOuterTicks = true,
                                tickCount = 15,
                                arcColors = listOf(AtBlue, AtCyan, AtCyanBright)
                            )
                            Text(
                                text = "HUMANIZE",
                                fontSize = 6.2.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.5.sp,
                                color = Color(0xFFB3C8E6)
                            )
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)) {
                                        append("${(params.humanize * 100f).roundToInt()}")
                                    }
                                    withStyle(SpanStyle(color = Color(0xFF9AB0CE), fontSize = 8.5.sp)) {
                                        append("%")
                                    }
                                },
                                fontFamily = JetBrainsMonoFont,
                                lineHeight = 13.sp
                            )
                        }
                    }

                    // RIGHT: FLEX-TUNE & HOLD Glowing Cyan Horizontal Sliders
                    Column(
                        verticalArrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier
                            .width(178.dp)
                            .fillMaxHeight()
                            .padding(vertical = 4.dp)
                    ) {
                        GrandGlowingSliderRow(
                            title = "FLEX-TUNE",
                            leftLabel = "SOFT",
                            rightLabel = "HARD",
                            value = params.retuneAmount.coerceIn(0f, 1f),
                            onValueChange = { v -> onUpdate(params.copy(retuneAmount = v)) }
                        )
                        GrandGlowingSliderRow(
                            title = "HOLD",
                            leftLabel = "OFF",
                            rightLabel = "ON",
                            value = params.formantCorr.coerceIn(0f, 1f),
                            onValueChange = { v -> onUpdate(params.copy(formantCorr = v)) }
                        )
                    }
                }
            }

            // ── 3. LOWER ROW: Dual Stereo IN/OUT Meters + MIX Slider + Transfer Curve Graph ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Dual Stereo IN / OUT Segmented LED Meters
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StereoCyanMeterColumn(label = "IN", level = peakLevel, dbText = inDb)
                    StereoCyanMeterColumn(label = "OUT", level = outLevel, dbText = outDb)
                }

                // Stacked MIX Readout + Wide Glowing Blue/Cyan Slider (DRY <-> WET)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "MIX",
                        fontSize = 6.8.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp,
                        color = Color(0xFFB3C8E6)
                    )
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)) {
                                append("${(params.mix * 100f).roundToInt()}")
                            }
                            withStyle(SpanStyle(color = Color(0xFF9AB0CE), fontSize = 10.sp)) {
                                append("%")
                            }
                        },
                        fontFamily = JetBrainsMonoFont,
                        lineHeight = 16.sp
                    )
                    Spacer(Modifier.height(2.dp))
                    GrandGlowingSliderBar(
                        value = params.mix.coerceIn(0f, 1f),
                        onValueChange = { v -> onUpdate(params.copy(mix = v)) },
                        thumbRadiusDp = 6.5.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("DRY", fontSize = 6.2.sp, fontWeight = FontWeight.Medium, color = Color(0xFF9AB0CE))
                        Text("WET", fontSize = 6.2.sp, fontWeight = FontWeight.Medium, color = Color(0xFF9AB0CE))
                    }
                }

                // Live Dual-Curve Pitch Transfer Graph
                Box(
                    modifier = Modifier
                        .width(134.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFF0A1629), Color(0xFF07101E)))
                        )
                        .border(1.dp, AtBlue.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                        .padding(4.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val step = 12.dp.toPx()
                        var gx = step
                        while (gx < w) {
                            drawLine(AtGridLine.copy(alpha = 0.4f), Offset(gx, 0f), Offset(gx, h), 0.7f)
                            gx += step
                        }
                        var gy = step
                        while (gy < h) {
                            drawLine(AtGridLine.copy(alpha = 0.4f), Offset(0f, gy), Offset(w, gy), 0.7f)
                            gy += step
                        }

                        val sharpness = (1f - params.retuneTimeMs / 250f).coerceIn(0f, 1f) * 0.65f + params.retuneAmount * 0.35f
                        val steps = 48
                        val mainPath = Path()
                        val altPath = Path()
                        val fillPath = Path()
                        for (i in 0..steps) {
                            val t = i.toFloat() / steps
                            val x = t * w
                            // Stepped vocal pitch envelope resembling the photo
                            val hump = sin(t * PI).toFloat()
                            val raw = 0.25f + hump * 0.56f + sin(t * 14f) * 0.04f
                            val quant = (floor(raw * 6f) + 0.5f) / 6f
                            val yNorm = raw * (1f - sharpness) + quant * sharpness
                            val y = h * (1f - yNorm.coerceIn(0.08f, 0.92f))
                            val yAlt = h * (1f - (raw * 0.88f + 0.08f).coerceIn(0.08f, 0.92f))
                            if (i == 0) {
                                mainPath.moveTo(x, y)
                                altPath.moveTo(x, yAlt)
                                fillPath.moveTo(x, h)
                                fillPath.lineTo(x, y)
                            } else {
                                mainPath.lineTo(x, y)
                                altPath.lineTo(x, yAlt)
                                fillPath.lineTo(x, y)
                            }
                        }
                        fillPath.lineTo(w, h)
                        fillPath.close()

                        drawPath(
                            fillPath,
                            Brush.verticalGradient(listOf(AtCyan.copy(alpha = 0.22f), Color.Transparent))
                        )
                        drawPath(altPath, AtBlue.copy(alpha = 0.45f), style = Stroke(1.3.dp.toPx(), cap = StrokeCap.Round))
                        drawPath(mainPath, AtCyan.copy(alpha = 0.35f), style = Stroke(4.5.dp.toPx(), cap = StrokeCap.Round))
                        drawPath(mainPath, AtCyanBright, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
                    }
                }
            }

            // ── 4. BOTTOM STRIP: CLIP EDITOR (Label over vertical Draw/Erase/Snap + dual-sine lane) ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "CLIP EDITOR",
                        fontSize = 6.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                        color = AtCyanBright.copy(alpha = 0.9f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        ClipToolCard(
                            label = "Draw",
                            active = clipTool == 0,
                            onClick = {
                                clipTool = 0
                                onOpenPitchEditor()
                            }
                        ) { tint ->
                            Icon(Icons.Filled.Edit, contentDescription = "Draw", tint = tint, modifier = Modifier.size(13.dp))
                        }
                        ClipToolCard(
                            label = "Erase",
                            active = clipTool == 1,
                            onClick = {
                                clipTool = 1
                                onOpenPitchEditor()
                            }
                        ) { tint ->
                            EraserGlyph(tint = tint, modifier = Modifier.size(13.dp))
                        }
                        ClipToolCard(
                            label = "Snap",
                            active = clipTool == 2,
                            onClick = {
                                clipTool = 2
                                onOpenPitchEditor()
                            }
                        ) { tint ->
                            MagnetGlyph(tint = tint, modifier = Modifier.size(13.dp))
                        }
                    }
                }

                // Glowing dual-sine pitch contour lane (tapping opens full Pitch Editor)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFF0A1629), Color(0xFF060E1B)))
                        )
                        .border(0.9.dp, AtBlue.copy(alpha = 0.55f), RoundedCornerShape(7.dp))
                        .clickable(onClick = onOpenPitchEditor)
                        .testTag("autotune_open_pitch_editor")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val step = 16.dp.toPx()
                        var gx = step
                        while (gx < w) {
                            drawLine(AtGridLine.copy(alpha = 0.35f), Offset(gx, 0f), Offset(gx, h), 0.7f)
                            gx += step
                        }
                        val mid = h / 2f
                        drawLine(AtGridLine.copy(alpha = 0.4f), Offset(0f, mid), Offset(w, mid), 0.8f)

                        // Twin flowing pitch curves
                        val p1 = Path()
                        val p2 = Path()
                        val n = 64
                        for (i in 0..n) {
                            val t = i.toFloat() / n
                            val x = t * w
                            val y1 = mid + sin(t * 14f + 0.6f) * (h * 0.28f)
                            val y2 = mid + cos(t * 10f - 0.5f) * (h * 0.24f)
                            if (i == 0) {
                                p1.moveTo(x, y1)
                                p2.moveTo(x, y2)
                            } else {
                                p1.lineTo(x, y1)
                                p2.lineTo(x, y2)
                            }
                        }
                        drawPath(p2, AtBlue.copy(alpha = 0.45f), style = Stroke(1.3.dp.toPx(), cap = StrokeCap.Round))
                        drawPath(p1, AtCyan.copy(alpha = 0.32f), style = Stroke(4.5.dp.toPx(), cap = StrokeCap.Round))
                        drawPath(p1, AtCyanBright, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))

                        // Subtle floating cyan pitch note ticks
                        val tickFracs = floatArrayOf(0.08f, 0.24f, 0.39f, 0.55f, 0.74f, 0.90f)
                        tickFracs.forEachIndexed { idx, t ->
                            val ty = mid + sin(t * 14f + 0.6f) * (h * 0.28f) + (if (idx % 2 == 0) -6.dp.toPx() else 6.dp.toPx())
                            drawRoundRect(
                                AtCyan.copy(alpha = 0.35f),
                                topLeft = Offset(t * w - 4.dp.toPx(), ty.coerceIn(2f, h - 5f)),
                                size = Size(8.dp.toPx(), 2.5.dp.toPx()),
                                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                            )
                        }

                        // Glowing white node dots along the primary curve
                        val nodeFracs = floatArrayOf(0.16f, 0.35f, 0.52f, 0.70f, 0.87f)
                        nodeFracs.forEach { t ->
                            val ny = mid + sin(t * 14f + 0.6f) * (h * 0.28f)
                            drawCircle(AtCyan.copy(alpha = 0.45f), 5.dp.toPx(), Offset(t * w, ny))
                            drawCircle(AtCyanBright, 3.dp.toPx(), Offset(t * w, ny))
                            drawCircle(Color.White, 1.8.dp.toPx(), Offset(t * w, ny))
                        }

                        // Vertical bright glowing playhead bar with small white handle pill
                        val phX = w * 0.27f
                        drawLine(AtCyan.copy(alpha = 0.35f), Offset(phX, 0f), Offset(phX, h), 4.dp.toPx())
                        drawLine(Color.White, Offset(phX, 0f), Offset(phX, h), 1.3.dp.toPx())
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.85f),
                            topLeft = Offset(phX - 2.2.dp.toPx(), mid - 7.dp.toPx()),
                            size = Size(4.4.dp.toPx(), 14.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GrandVortexGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val rMax = size.minDimension * 0.44f
        // Soft ambient center glow
        drawCircle(
            Brush.radialGradient(listOf(AtCyanBright.copy(alpha = 0.55f), AtCyan.copy(alpha = 0.1f), Color.Transparent), c, rMax),
            radius = rMax,
            center = c
        )
        // 5 curved spiral arms like a sleek vortex
        for (arm in 0 until 5) {
            val baseAngle = arm * 72f
            rotate(degrees = baseAngle, pivot = c) {
                val p = Path().apply {
                    moveTo(c.x, c.y - rMax * 0.12f)
                    cubicTo(
                        c.x + rMax * 0.38f, c.y - rMax * 0.15f,
                        c.x + rMax * 0.72f, c.y - rMax * 0.62f,
                        c.x + rMax * 0.22f, c.y - rMax * 0.92f
                    )
                }
                drawPath(p, AtCyan.copy(alpha = 0.4f), style = Stroke(3.6.dp.toPx(), cap = StrokeCap.Round))
                drawPath(p, AtCyanBright, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        drawCircle(AtCyanBright, rMax * 0.16f, c)
        drawCircle(Color.White, rMax * 0.08f, c)
    }
}

@Composable
private fun GrandDropdownField(
    label: String,
    value: String,
    minWidth: Dp,
    onClick: () -> Unit,
    tag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            fontSize = 6.2.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp,
            color = Color(0xFFB3C8E6)
        )
        Row(
            modifier = Modifier
                .widthIn(min = minWidth)
                .height(26.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF0E2039), Color(0xFF0A172B))))
                .border(1.dp, AtCyan.copy(alpha = 0.75f), RoundedCornerShape(6.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 9.dp)
                .testTag(tag),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = value,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                maxLines = 1
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = label,
                tint = AtCyanBright,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun GrandGlowingKnob(
    norm: Float,
    onNormChange: (Float) -> Unit,
    knobSize: Dp,
    showOuterTicks: Boolean,
    tickCount: Int,
    arcColors: List<Color>
) {
    val curNorm by rememberUpdatedState(norm)
    val curChange by rememberUpdatedState(onNormChange)

    Box(
        modifier = Modifier
            .size(knobSize + 10.dp)
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    curChange((curNorm - drag.y / 110f).coerceIn(0f, 1f))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(knobSize + 6.dp)) {
            val r = size.minDimension / 2f
            val c = Offset(size.width / 2f, size.height / 2f)

            // Outer radial scale tick marks
            if (showOuterTicks) {
                val outerTickR = r - 1.dp.toPx()
                val innerTickR = r - 5.dp.toPx()
                for (i in 0 until tickCount) {
                    val frac = i.toFloat() / (tickCount - 1).coerceAtLeast(1)
                    val ang = Math.toRadians((135f + frac * 270f).toDouble())
                    val lit = frac <= norm + 0.01f
                    drawLine(
                        color = if (lit) AtCyanBright.copy(alpha = 0.85f) else Color(0xFF284266),
                        start = Offset(c.x + cos(ang).toFloat() * innerTickR, c.y + sin(ang).toFloat() * innerTickR),
                        end = Offset(c.x + cos(ang).toFloat() * outerTickR, c.y + sin(ang).toFloat() * outerTickR),
                        strokeWidth = if (i % 4 == 0) 1.3.dp.toPx() else 0.9.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            val arcR = r - 8.dp.toPx()
            // Dark track ring
            drawArc(
                color = Color(0xFF1A283D),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(c.x - arcR, c.y - arcR),
                size = Size(arcR * 2, arcR * 2),
                style = Stroke(3.6.dp.toPx(), cap = StrokeCap.Round)
            )
            // Soft outer neon bloom on active arc
            drawArc(
                brush = Brush.sweepGradient(arcColors + arcColors.first()),
                startAngle = 135f,
                sweepAngle = norm.coerceIn(0f, 1f) * 270f,
                useCenter = false,
                topLeft = Offset(c.x - arcR, c.y - arcR),
                size = Size(arcR * 2, arcR * 2),
                alpha = 0.35f,
                style = Stroke(8.dp.toPx(), cap = StrokeCap.Round)
            )
            // Crisp active glowing arc
            drawArc(
                brush = Brush.sweepGradient(arcColors + arcColors.first()),
                startAngle = 135f,
                sweepAngle = norm.coerceIn(0f, 1f) * 270f,
                useCenter = false,
                topLeft = Offset(c.x - arcR, c.y - arcR),
                size = Size(arcR * 2, arcR * 2),
                style = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round)
            )

            // Brushed dark metallic knob body
            val capR = (arcR - 3.5.dp.toPx()).coerceAtLeast(8.dp.toPx())
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF283240), Color(0xFF131922), Color(0xFF0A0E14)),
                    center = Offset(c.x - capR * 0.2f, c.y - capR * 0.25f),
                    radius = capR * 1.4f
                ),
                radius = capR,
                center = c
            )
            drawCircle(
                brush = Brush.verticalGradient(listOf(Color(0xFF5A7396), Color(0xFF1E2A3C))),
                radius = capR,
                center = c,
                style = Stroke(1.dp.toPx())
            )
            // Subtle inner bevel ring
            drawCircle(Color(0x28FFFFFF), capR * 0.78f, c, style = Stroke(0.6.dp.toPx()))

            // Sharp white pointer needle
            val ang = Math.toRadians((135f + norm * 270f).toDouble())
            drawLine(
                color = AtCyan.copy(alpha = 0.45f),
                start = Offset(c.x + cos(ang).toFloat() * (capR * 0.16f), c.y + sin(ang).toFloat() * (capR * 0.16f)),
                end = Offset(c.x + cos(ang).toFloat() * (capR * 0.92f), c.y + sin(ang).toFloat() * (capR * 0.92f)),
                strokeWidth = 3.6.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(c.x + cos(ang).toFloat() * (capR * 0.16f), c.y + sin(ang).toFloat() * (capR * 0.16f)),
                end = Offset(c.x + cos(ang).toFloat() * (capR * 0.92f), c.y + sin(ang).toFloat() * (capR * 0.92f)),
                strokeWidth = 1.9.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun GrandGlowingSliderRow(
    title: String,
    leftLabel: String,
    rightLabel: String,
    value: Float,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            fontSize = 6.8.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.6.sp,
            color = Color(0xFFB3C8E6)
        )
        GrandGlowingSliderBar(
            value = value,
            onValueChange = onValueChange,
            thumbRadiusDp = 5.6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(leftLabel, fontSize = 6.2.sp, fontWeight = FontWeight.Medium, color = Color(0xFF9AB0CE))
            Text(rightLabel, fontSize = 6.2.sp, fontWeight = FontWeight.Medium, color = Color(0xFF9AB0CE))
        }
    }
}

@Composable
private fun GrandGlowingSliderBar(
    value: Float,
    onValueChange: (Float) -> Unit,
    thumbRadiusDp: Dp,
    modifier: Modifier = Modifier
) {
    val curChange by rememberUpdatedState(onValueChange)
    val norm = value.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    curChange((pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    curChange((change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val r = thumbRadiusDp.toPx()
            val endX = (size.width - r).coerceAtLeast(r + 1f)
            val tx = r + norm * (endX - r)

            // Dark recessed track
            drawLine(Color(0xFF16253A), Offset(r, cy), Offset(endX, cy), 4.dp.toPx(), StrokeCap.Round)
            // Soft outer neon bloom
            drawLine(
                brush = Brush.horizontalGradient(listOf(AtBlue.copy(0.35f), AtCyan.copy(0.45f)), r, tx.coerceAtLeast(r + 1f)),
                start = Offset(r, cy),
                end = Offset(tx, cy),
                strokeWidth = 9.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Bright active rail
            drawLine(
                brush = Brush.horizontalGradient(listOf(AtBlue, AtCyan, AtCyanBright), r, tx.coerceAtLeast(r + 1f)),
                start = Offset(r, cy),
                end = Offset(tx, cy),
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            // White glowing circular thumb
            drawCircle(AtCyan.copy(alpha = 0.45f), r + 2.8.dp.toPx(), Offset(tx, cy))
            drawCircle(Color.White, r, Offset(tx, cy))
        }
    }
}

@Composable
private fun StereoCyanMeterColumn(label: String, level: Float, dbText: String) {
    val normL = level.coerceIn(0f, 1f)
    val normR = (level * 0.92f).coerceIn(0f, 1f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, fontSize = 6.2.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp, color = Color(0xFFB3C8E6))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF07111F))
                .border(0.7.dp, Color(0xFF233A59), RoundedCornerShape(4.dp))
                .padding(horizontal = 3.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            listOf(normL, normR).forEach { lvl ->
                Canvas(
                    modifier = Modifier
                        .width(9.dp)
                        .height(34.dp)
                ) {
                    val segs = 12
                    val gap = 1.dp.toPx()
                    val segH = ((size.height - gap * (segs - 1)) / segs).coerceAtLeast(1f)
                    val lit = (lvl * segs).roundToInt()
                    for (i in 0 until segs) {
                        val y = size.height - (i + 1) * segH - i * gap
                        val col = when {
                            i >= 9 -> AtBlue
                            i >= 6 -> AtCyan
                            else -> AtGreen
                        }
                        drawRect(if (i < lit) col else Color(0xFF15243A), Offset(0f, y), Size(size.width, segH))
                    }
                    // Reference horizontal 0-ish white tick line
                    drawLine(Color.White.copy(alpha = 0.7f), Offset(-1.dp.toPx(), size.height * 0.48f), Offset(size.width + 1.dp.toPx(), size.height * 0.48f), 1.dp.toPx())
                }
            }
        }
        Text(
            text = dbText,
            fontFamily = JetBrainsMonoFont,
            fontSize = 6.5.sp,
            color = Color(0xFFBDD2EC),
            maxLines = 1
        )
    }
}

@Composable
private fun ClipToolCard(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit
) {
    val tint = if (active) AtCyanBright else Color(0xFF9FB4D1)
    Column(
        modifier = Modifier
            .width(42.dp)
            .height(34.dp)
            .then(
                if (active) Modifier.shadow(6.dp, RoundedCornerShape(6.dp), ambientColor = AtCyan, spotColor = AtCyan)
                else Modifier
            )
            .clip(RoundedCornerShape(6.dp))
            .background(
                if (active) Brush.verticalGradient(listOf(Color(0xFF144270), Color(0xFF0E294A)))
                else Brush.verticalGradient(listOf(Color(0xFF182233), Color(0xFF101724)))
            )
            .border(
                width = if (active) 1.1.dp else 0.7.dp,
                color = if (active) AtCyan else Color(0xFF2B4160),
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        icon(tint)
        Text(
            text = label,
            fontSize = 6.5.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) Color.White else Color(0xFF9FB4D1),
            lineHeight = 7.5.sp
        )
    }
}

@Composable
private fun EraserGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.25f, h * 0.80f)
            lineTo(w * 0.75f, h * 0.80f)
            moveTo(w * 0.22f, h * 0.62f)
            lineTo(w * 0.56f, h * 0.20f)
            lineTo(w * 0.84f, h * 0.44f)
            lineTo(w * 0.52f, h * 0.80f)
            lineTo(w * 0.34f, h * 0.80f)
            close()
        }
        drawPath(path, tint, style = Stroke(1.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * 0.38f, h * 0.44f), Offset(w * 0.66f, h * 0.65f), 1.1.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
private fun MagnetGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val st = 2.dp.toPx()
        // U-shaped magnet
        drawArc(
            color = tint,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.22f, h * 0.24f),
            size = Size(w * 0.56f, h * 0.60f),
            style = Stroke(st, cap = StrokeCap.Butt)
        )
        drawLine(tint, Offset(w * 0.22f, h * 0.20f), Offset(w * 0.22f, h * 0.54f), st)
        drawLine(tint, Offset(w * 0.78f, h * 0.20f), Offset(w * 0.78f, h * 0.54f), st)
        // Bright magnet tips
        drawLine(tint, Offset(w * 0.22f, h * 0.28f), Offset(w * 0.22f, h * 0.32f), st + 0.6.dp.toPx())
        drawLine(tint, Offset(w * 0.78f, h * 0.28f), Offset(w * 0.78f, h * 0.32f), st + 0.6.dp.toPx())
    }
}
