package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.*
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.SpaceGroteskFont
import kotlin.math.*

// ============================================================================
// 1. PHOTOREALISTIC KLANGHELM MJUC JR. STYLE COMPRESSOR
//    Slate-blue hammered steel, walnut cheeks, 2 huge glossy bakelite knobs,
//    warm backlit VU needle, 3-way FAST/SLOW/AUTO switch & glowing ruby power LED.
// ============================================================================
@Composable
fun PhotorealMjucCompressor(
    title: String = "Classics VU",
    enabled: Boolean,
    thresholdDb: Float,
    ratio: Float,
    attackMs: Float,
    releaseMs: Float,
    makeupDb: Float,
    grDb: Float,
    onToggleEnabled: () -> Unit,
    onThreshold: (Float) -> Unit,
    onRatio: (Float) -> Unit,
    onAttack: (Float) -> Unit,
    onRelease: (Float) -> Unit,
    onMakeup: (Float) -> Unit
) {
    // 0 = FAST, 1 = SLOW, 2 = AUTO
    var timeMode by remember {
        mutableIntStateOf(
            when {
                attackMs <= 7f && releaseMs <= 120f -> 0
                attackMs >= 18f && releaseMs >= 260f -> 1
                else -> 2
            }
        )
    }
    val compAmt = ((-thresholdDb) / 40f).coerceIn(0f, 1f)
    val compDisplay = String.format("%.1f", compAmt * 48f)
    val makeupDisplay = String.format("%+.1f dB", makeupDb)

    HardwareChassisShell(
        chassisRes = R.drawable.img_comp_mjuc_chassis,
        brandTitle = title,
        brandSubtitle = "TUBE VU COMP",
        enabled = enabled,
        accentColor = Color(0xFFF5C86B),
        onToggleEnabled = onToggleEnabled,
        presets = listOf(
            EmeraldPresetItem("Smooth Vocal", "Auto • Warm"),
            EmeraldPresetItem("Punchy Fast", "Fast • Tight"),
            EmeraldPresetItem("Opto Glue", "Slow • Thick"),
            EmeraldPresetItem("Master Kiss", "Gentle 2dB")
        ),
        selectedPresetIndex = timeMode,
        onSelectPreset = { i ->
            when (i) {
                0 -> { timeMode = 2; onThreshold(-18f); onRatio(3.5f); onAttack(12f); onRelease(180f); onMakeup(4f) }
                1 -> { timeMode = 0; onThreshold(-22f); onRatio(5.0f); onAttack(4f); onRelease(85f); onMakeup(6f) }
                2 -> { timeMode = 1; onThreshold(-16f); onRatio(4.0f); onAttack(22f); onRelease(320f); onMakeup(5f) }
                else -> { timeMode = 2; onThreshold(-10f); onRatio(2.2f); onAttack(14f); onRelease(220f); onMakeup(2f) }
            }
        }
    ) {
        // Live warm backlit analog VU needle
        AnalogVuNeedle(
            fx = 0.498f,
            fy = 0.351f,
            wFrac = 0.215f,
            hFrac = 0.195f,
            grDb = grDb,
            showReduction = true,
            needleColor = Color(0xFF1F1612)
        )

        // Giant LEFT bakelite knob: COMPRESS (completely covers recessed dark well inside white ticks!)
        GlossyBakeliteKnob(
            fx = 0.205f,
            fy = 0.492f,
            diamFracH = 0.345f,
            label = "COMPRESS",
            value = -thresholdDb,
            valueRange = 0f..40f,
            displayValue = "$compDisplay • ${String.format("%.1f", ratio)}:1",
            defaultValue = 18f,
            pointerColor = Color(0xFFF5F7FA),
            accentGlow = Color(0xFFF5C86B),
            onChange = { next ->
                onThreshold(-next)
                onRatio(2f + (next / 40f) * 6f)
            }
        )
        RecessedReadout(fx = 0.205f, fy = 0.728f, wDp = 42f, hDp = 15f, text = compDisplay)

        // Giant RIGHT bakelite knob: MAKE-UP
        GlossyBakeliteKnob(
            fx = 0.793f,
            fy = 0.492f,
            diamFracH = 0.345f,
            label = "MAKE-UP",
            value = makeupDb,
            valueRange = -12f..24f,
            displayValue = makeupDisplay,
            defaultValue = 4f,
            pointerColor = Color(0xFFF5F7FA),
            accentGlow = Color(0xFFF5C86B),
            onChange = onMakeup
        )
        RecessedReadout(fx = 0.793f, fy = 0.728f, wDp = 46f, hDp = 15f, text = String.format("%+.1f", makeupDb))

        // Bottom-center 3-position horizontal metal switch: TIME CONSTANTS (FAST | SLOW | AUTO)
        ThreeWayMetalSwitch(
            fx = 0.498f,
            fy = 0.818f,
            wFrac = 0.145f,
            hFrac = 0.056f,
            selectedIndex = timeMode,
            labels = listOf("FAST", "SLOW", "AUTO")
        ) { mode ->
            timeMode = mode
            when (mode) {
                0 -> { onAttack(4f); onRelease(80f) }
                1 -> { onAttack(22f); onRelease(320f) }
                else -> { onAttack(11f); onRelease(175f) }
            }
        }

        // Bottom-right glowing ruby-red pilot-light jewel POWER switch
        PilotJewelPower(
            fx = 0.795f,
            fy = 0.870f,
            diamFracH = 0.095f,
            enabled = enabled,
            onToggle = onToggleEnabled
        )
    }
}

// ============================================================================
// 2. PHOTOREALISTIC VINTAGE ORANGE VU COMPRESSOR / LIMITER
//    Bright tangerine powder-coated steel, cream VU meter, 4 bakelite knobs
//    dead-centered inside the engraved white radial tick arcs.
// ============================================================================
@Composable
fun PhotorealOrangeVuUnit(
    title: String,
    subtitle: String,
    enabled: Boolean,
    grDb: Float,
    k1Label: String, k1Val: Float, k1Range: ClosedFloatingPointRange<Float>, k1Text: String, onK1: (Float) -> Unit,
    k2Label: String, k2Val: Float, k2Range: ClosedFloatingPointRange<Float>, k2Text: String, onK2: (Float) -> Unit,
    k3Label: String, k3Val: Float, k3Range: ClosedFloatingPointRange<Float>, k3Text: String, onK3: (Float) -> Unit,
    k4Label: String, k4Val: Float, k4Range: ClosedFloatingPointRange<Float>, k4Text: String, onK4: (Float) -> Unit,
    onToggleEnabled: () -> Unit
) {
    HardwareChassisShell(
        chassisRes = R.drawable.img_comp_orange_chassis,
        brandTitle = title,
        brandSubtitle = subtitle,
        enabled = enabled,
        accentColor = Color(0xFFFFB240),
        onToggleEnabled = onToggleEnabled,
        presets = listOf(
            EmeraldPresetItem("Warm Glue", "Smooth -3dB"),
            EmeraldPresetItem("Loud Master", "Punch + Safe")
        ),
        selectedPresetIndex = 0,
        onSelectPreset = {}
    ) {
        AnalogVuNeedle(
            fx = 0.502f,
            fy = 0.305f,
            wFrac = 0.285f,
            hFrac = 0.230f,
            grDb = grDb,
            showReduction = true,
            needleColor = Color(0xFF1F140E)
        )

        // Exact centers measured inside the 4 white radial tick arc rings!
        GlossyBakeliteKnob(0.180f, 0.270f, 0.205f, k1Label, k1Val, k1Range, k1Text, accentGlow = Color(0xFFFFC15E), onChange = onK1)
        GlossyBakeliteKnob(0.180f, 0.580f, 0.205f, k2Label, k2Val, k2Range, k2Text, accentGlow = Color(0xFFFFC15E), onChange = onK2)
        GlossyBakeliteKnob(0.818f, 0.270f, 0.205f, k3Label, k3Val, k3Range, k3Text, accentGlow = Color(0xFFFFC15E), onChange = onK3)
        GlossyBakeliteKnob(0.818f, 0.580f, 0.205f, k4Label, k4Val, k4Range, k4Text, accentGlow = Color(0xFFFFC15E), onChange = onK4)

        // Subtle silk-screened control labels beneath each ring
        ChassisMicroLabel(0.180f, 0.402f, "$k1Label  $k1Text")
        ChassisMicroLabel(0.180f, 0.712f, "$k2Label  $k2Text")
        ChassisMicroLabel(0.818f, 0.402f, "$k3Label  $k3Text")
        ChassisMicroLabel(0.818f, 0.712f, "$k4Label  $k4Text")

        // Dark brushed-metal bottom nameplate strip
        Region(0.08f, 0.785f, 0.92f, 0.92f) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title.uppercase(),
                    fontFamily = SpaceGroteskFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.6.sp,
                    color = Color(0xFFE7D0A0),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = String.format("GR %+.1f dB", -abs(grDb)),
                    fontFamily = JetBrainsMonoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = Color(0xFFFFC15E),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun HardwareChassisScope.ChassisMicroLabel(fx: Float, fy: Float, text: String) {
    Box(
        modifier = Modifier
            .offset(x = (widthDp * fx - 54f).dp, y = (heightDp * fy - 8f).dp)
            .width(108.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = JetBrainsMonoFont,
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFDF3E2),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ============================================================================
// 3. PHOTOREALISTIC WAVES ONEKNOB / SOUNDGOODIZER (Walnut Wood Cheeks)
// ============================================================================
@Composable
fun PhotorealOneKnobWood(
    name: String,
    accent: Color,
    enabled: Boolean,
    amount: Float,
    modeIndex: Int? = null,
    onSelectMode: ((Int) -> Unit)? = null,
    onToggleEnabled: () -> Unit,
    onAmount: (Float) -> Unit
) {
    HardwareChassisShell(
        chassisRes = R.drawable.img_oneknob_wood_chassis,
        brandTitle = name,
        brandSubtitle = if (modeIndex != null) "MULTIBAND MAXIMIZER" else "ONEKNOB SERIES",
        enabled = enabled,
        accentColor = accent,
        onToggleEnabled = onToggleEnabled,
        presets = listOf(
            EmeraldPresetItem("Subtle 30%", "Gentle Polish"),
            EmeraldPresetItem("Studio 55%", "Balanced Tone"),
            EmeraldPresetItem("Heavy 85%", "Bold Character")
        ),
        selectedPresetIndex = 1,
        onSelectPreset = { i -> onAmount(when (i) { 0 -> 0.30f; 1 -> 0.55f; else -> 0.85f }) }
    ) {
        // Etched badge inside the top brushed steel recess
        Region(0.36f, 0.052f, 0.64f, 0.132f) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = name.uppercase(),
                    fontFamily = SpaceGroteskFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.6.sp,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Giant central glossy machined OneKnob dial dead inside the recessed tick ring!
        GlossyBakeliteKnob(
            fx = 0.500f,
            fy = 0.500f,
            diamFracH = 0.625f,
            label = name.uppercase(),
            value = amount,
            valueRange = 0f..1f,
            displayValue = "${(amount * 100).toInt()}%",
            defaultValue = 0.5f,
            pointerColor = accent,
            accentGlow = accent,
            onChange = onAmount
        )

        // Optional A / B / C / D illuminated selector strip for FL Soundgoodizer
        if (modeIndex != null && onSelectMode != null) {
            Region(0.33f, 0.865f, 0.67f, 0.960f) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("A", "B", "C", "D").forEachIndexed { idx, lbl ->
                        val active = idx == modeIndex
                        Box(
                            modifier = Modifier
                                .size(30.dp, 22.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (active) accent else Color(0xFF14181B))
                                .border(1.dp, if (active) Color.White else Color(0xFF424B54), RoundedCornerShape(4.dp))
                                .clickable { onSelectMode(idx); onHud("MODE", lbl) }
                                .testTag("sg_mode_$lbl"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                lbl,
                                fontFamily = JetBrainsMonoFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                                color = if (active) Color(0xFF141414) else Color(0xFFDDE4EB)
                            )
                        }
                    }
                }
            }
        } else {
            RecessedReadout(fx = 0.500f, fy = 0.905f, wDp = 56f, hDp = 16f, text = "${(amount * 10).formatOne()}/10", textColor = accent)
        }
    }
}

private fun Float.formatOne(): String = String.format("%.1f", this)

// ============================================================================
// 4. PHOTOREALISTIC FL STUDIO PARAMETRIC EQ 2 (Gunmetal Glass Analyzer)
// ============================================================================
@Composable
fun PhotorealPeq2(
    title: String = "Parametric EQ 2",
    enabled: Boolean,
    bandGains: List<Float>,
    bandFreqs: List<Float>,
    onToggleEnabled: () -> Unit,
    onBandGainChange: (Int, Float) -> Unit,
    onBandFreqChange: (Int, Float) -> Unit = { _, _ -> }
) {
    val bandColors = listOf(
        Color(0xFF8C52FF), Color(0xFFE04848), Color(0xFFFF8A33),
        Color(0xFFFFD84D), Color(0xFF6BE856), Color(0xFF39D2E8), Color(0xFF4B8BFF)
    )
    var activeBand by remember { mutableIntStateOf(0) }

    HardwareChassisShell(
        chassisRes = R.drawable.img_eq_peq2_chassis,
        brandTitle = title,
        brandSubtitle = "7-BAND THERMAL EQ",
        enabled = enabled,
        accentColor = Color(0xFF6BE856),
        onToggleEnabled = onToggleEnabled,
        presets = listOf(
            EmeraldPresetItem("Vocal Air", "Cut Low + Shine"),
            EmeraldPresetItem("Radio Cut", "Bandpass"),
            EmeraldPresetItem("Flat Reset", "0 dB All")
        ),
        selectedPresetIndex = 0,
        onSelectPreset = { i ->
            when (i) {
                0 -> bandGains.indices.forEach { b -> onBandGainChange(b, when (b) { 0 -> -4f; 1 -> -2f; bandGains.lastIndex -> 4.5f; bandGains.lastIndex - 1 -> 2.5f; else -> 0f }) }
                1 -> bandGains.indices.forEach { b -> onBandGainChange(b, if (b == 0 || b == bandGains.lastIndex) -9f else 3f) }
                else -> bandGains.indices.forEach { b -> onBandGainChange(b, 0f) }
            }
        }
    ) {
        // Exact obsidian glass analyzer bay (x=[0.075..0.713], y=[0.108..0.840])
        Region(0.075f, 0.108f, 0.713f, 0.840f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(bandGains.size) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val nx = (change.position.x / size.width).coerceIn(0f, 1f)
                            val ny = (change.position.y / size.height).coerceIn(0f, 1f)
                            val nearest = bandFreqs.indices.minByOrNull { idx ->
                                val fNorm = ((ln(bandFreqs[idx].coerceIn(20f, 20000f)) - ln(20f)) / (ln(20000f) - ln(20f)))
                                abs(fNorm - nx)
                            } ?: 0
                            activeBand = nearest
                            val newGain = (1f - ny * 2f) * 15f
                            val newFreq = exp(ln(20f) + nx * (ln(20000f) - ln(20f)))
                            onBandGainChange(nearest, newGain.coerceIn(-15f, 15f))
                            onBandFreqChange(nearest, newFreq)
                            onHud("BAND ${nearest + 1}", "${newFreq.toInt()}Hz  ${String.format("%+.1f", newGain)}dB")
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                    val w = size.width; val h = size.height
                    // Subtle frequency grid + 0dB line
                    for (g in 1..6) {
                        val x = w * g / 7f
                        drawLine(Color(0x18FFFFFF), Offset(x, 0f), Offset(x, h), 0.7f)
                    }
                    drawLine(Color(0x38FFFFFF), Offset(0f, h / 2f), Offset(w, h / 2f), 1.0f)

                    // Thermal amber vertical energy streaks at each band
                    bandFreqs.indices.forEach { idx ->
                        val fNorm = ((ln(bandFreqs[idx].coerceIn(20f, 20000f)) - ln(20f)) / (ln(20000f) - ln(20f)))
                        val gx = fNorm * w
                        val intensity = (0.14f + (abs(bandGains[idx]) / 15f) * 0.42f).coerceIn(0.14f, 0.56f)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, Color(0xFFFF7A2E).copy(alpha = intensity), Color.Transparent),
                                startX = gx - w * 0.08f, endX = gx + w * 0.08f
                            ),
                            topLeft = Offset(gx - w * 0.08f, 0f),
                            size = Size(w * 0.16f, h)
                        )
                    }

                    // Smooth combined EQ response curve
                    val path = Path()
                    val steps = 64
                    for (i in 0..steps) {
                        val t = i / steps.toFloat()
                        var sumDb = 0f
                        for (b in bandFreqs.indices) {
                            val bf = ((ln(bandFreqs[b].coerceIn(20f, 20000f)) - ln(20f)) / (ln(20000f) - ln(20f)))
                            val dist = (t - bf) * 7.5f
                            sumDb += bandGains[b] * exp(-dist * dist)
                        }
                        val y = (h / 2f - (sumDb.coerceIn(-16f, 16f) / 16f) * (h * 0.44f))
                        if (i == 0) path.moveTo(t * w, y) else path.lineTo(t * w, y)
                    }
                    drawPath(path, color = Color(0xFFECEFF2), style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))

                    // Numbered color-coded draggable nodes
                    bandFreqs.indices.forEach { idx ->
                        val fNorm = ((ln(bandFreqs[idx].coerceIn(20f, 20000f)) - ln(20f)) / (ln(20000f) - ln(20f)))
                        val cx = fNorm * w
                        val cy = h / 2f - (bandGains[idx].coerceIn(-15f, 15f) / 15f) * (h * 0.42f)
                        val col = bandColors[idx % bandColors.size]
                        drawCircle(col.copy(alpha = if (idx == activeBand) 0.35f else 0.2f), 11.dp.toPx(), Offset(cx, cy))
                        drawCircle(col, 6.dp.toPx(), Offset(cx, cy))
                        drawCircle(Color.White, 6.dp.toPx(), Offset(cx, cy), style = Stroke(1.2.dp.toPx()))
                    }
                }
            }
        }

        // Exact right recessed slate bay: vertical fader sliders (x=[0.746..0.914], y=[0.112..0.836])
        Region(0.746f, 0.112f, 0.914f, 0.836f) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 3.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                bandGains.indices.forEach { idx ->
                    val col = bandColors[idx % bandColors.size]
                    val norm = ((bandGains[idx] + 15f) / 30f).coerceIn(0f, 1f)
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text("${idx + 1}", fontFamily = JetBrainsMonoFont, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = col)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .pointerInput(idx) {
                                    detectDragGestures { change, _ ->
                                        change.consume()
                                        val ny = (change.position.y / size.height).coerceIn(0f, 1f)
                                        val db = (1f - ny * 2f) * 15f
                                        onBandGainChange(idx, db)
                                        onHud("BAND ${idx + 1}", String.format("%+.1f dB", db))
                                    }
                                }
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cx = size.width / 2f
                                drawLine(Color(0xFF0A0D10), Offset(cx, 0f), Offset(cx, size.height), 2.5.dp.toPx(), StrokeCap.Round)
                                val ty = (1f - norm) * (size.height - 10.dp.toPx()) + 5.dp.toPx()
                                drawLine(col, Offset(cx, size.height / 2f), Offset(cx, ty), 2.dp.toPx())
                                drawRoundRect(
                                    color = if (idx == activeBand) col else Color(0xFFB5BFC8),
                                    topLeft = Offset(cx - 5.dp.toPx(), ty - 3.dp.toPx()),
                                    size = Size(10.dp.toPx(), 6.dp.toPx()),
                                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 5. PHOTOREALISTIC FL STUDIO FRUITY REEVERB 2 (Pewter Rack + 3D Room + Faders)
// ============================================================================
@Composable
fun PhotorealReeverb2(
    title: String = "Fruity Reeverb 2",
    enabled: Boolean,
    sizeVal: Float,
    decayVal: Float,
    preDelayMs: Float,
    dampingVal: Float,
    lowCutHz: Float,
    highCutHz: Float,
    modVal: Float,
    mixVal: Float,
    onToggleEnabled: () -> Unit,
    onSize: (Float) -> Unit,
    onDecay: (Float) -> Unit,
    onPreDelay: (Float) -> Unit,
    onDamping: (Float) -> Unit,
    onLowCut: (Float) -> Unit,
    onHighCut: (Float) -> Unit,
    onMod: (Float) -> Unit,
    onMix: (Float) -> Unit
) {
    HardwareChassisShell(
        chassisRes = R.drawable.img_reverb_room_chassis,
        brandTitle = title,
        brandSubtitle = "3D ACOUSTIC SPACE",
        enabled = enabled,
        accentColor = Color(0xFFFFA73B),
        onToggleEnabled = onToggleEnabled,
        presets = listOf(
            EmeraldPresetItem("Cathedral", "Long • Wide"),
            EmeraldPresetItem("Vocal Plate", "Silky Air"),
            EmeraldPresetItem("Tight Room", "Short Studio")
        ),
        selectedPresetIndex = 0,
        onSelectPreset = { i ->
            when (i) {
                0 -> { onSize(0.92f); onDecay(0.84f); onDamping(0.32f); onMix(0.42f) }
                1 -> { onSize(0.62f); onDecay(0.56f); onDamping(0.24f); onMix(0.32f) }
                else -> { onSize(0.34f); onDecay(0.28f); onDamping(0.55f); onMix(0.20f) }
            }
        }
    ) {
        // Exact recessed obsidian 3D room window (x=[0.100..0.358], y=[0.222..0.733])
        Region(0.100f, 0.222f, 0.358f, 0.733f) {
            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                val cx = size.width * 0.5f; val cy = size.height * 0.5f
                val s = 0.36f + sizeVal.coerceIn(0f, 1f) * 0.58f
                val fw = size.width * 0.80f * s; val fh = size.height * 0.80f * s
                val bw = fw * 0.52f; val bh = fh * 0.52f
                val f = listOf(
                    Offset(cx - fw / 2, cy - fh / 2), Offset(cx + fw / 2, cy - fh / 2),
                    Offset(cx + fw / 2, cy + fh / 2), Offset(cx - fw / 2, cy + fh / 2)
                )
                val b = listOf(
                    Offset(cx - bw / 2, cy - bh / 2), Offset(cx + bw / 2, cy - bh / 2),
                    Offset(cx + bw / 2, cy + bh / 2), Offset(cx - bw / 2, cy + bh / 2)
                )
                val floor = Path().apply { moveTo(b[3].x, b[3].y); lineTo(b[2].x, b[2].y); lineTo(f[2].x, f[2].y); lineTo(f[3].x, f[3].y); close() }
                drawPath(floor, Color(0xFFFFA73B).copy(alpha = 0.14f + decayVal * 0.24f))
                for (i in 0..3) {
                    val j = (i + 1) % 4
                    drawLine(Color(0xFFFFB85C), f[i], f[j], 1.6.dp.toPx())
                    drawLine(Color(0xAAFF9A30), b[i], b[j], 1.2.dp.toPx())
                    drawLine(Color(0xCCFFA73B), f[i], b[i], 1.1.dp.toPx())
                }
            }
        }

        // Middle brushed pewter panel: 6 tactile rotary knobs (2 rows x 3 cols!)
        GlossyBakeliteKnob(0.49f, 0.29f, 0.165f, "LOW CUT", lowCutHz, 20f..600f, "${lowCutHz.toInt()}Hz", 120f, Color(0xFFFFB85C), Color(0xFFFFA73B), onLowCut)
        GlossyBakeliteKnob(0.60f, 0.29f, 0.165f, "HIGH CUT", highCutHz, 2000f..18000f, "${String.format("%.1f", highCutHz / 1000f)}k", 9000f, Color(0xFFFFB85C), Color(0xFFFFA73B), onHighCut)
        GlossyBakeliteKnob(0.71f, 0.29f, 0.165f, "PRE-DELAY", preDelayMs, 0f..150f, "${preDelayMs.toInt()}ms", 25f, Color(0xFFFFB85C), Color(0xFFFFA73B), onPreDelay)

        GlossyBakeliteKnob(0.49f, 0.67f, 0.165f, "SIZE", sizeVal, 0.1f..1f, "${(sizeVal * 100).toInt()}%", 0.65f, Color(0xFFFFB85C), Color(0xFFFFA73B), onSize)
        GlossyBakeliteKnob(0.60f, 0.67f, 0.165f, "DECAY", decayVal, 0.05f..0.98f, "${String.format("%.1f", decayVal * 6f)}s", 0.55f, Color(0xFFFFB85C), Color(0xFFFFA73B), onDecay)
        GlossyBakeliteKnob(0.71f, 0.67f, 0.165f, "DAMPING", dampingVal, 0f..1f, "${(dampingVal * 100).toInt()}%", 0.35f, Color(0xFFFFB85C), Color(0xFFFFA73B), onDamping)

        ChassisMicroLabelDark(0.49f, 0.42f, "LOW CUT")
        ChassisMicroLabelDark(0.60f, 0.42f, "HIGH CUT")
        ChassisMicroLabelDark(0.71f, 0.42f, "DELAY")
        ChassisMicroLabelDark(0.49f, 0.80f, "SIZE")
        ChassisMicroLabelDark(0.60f, 0.80f, "DECAY")
        ChassisMicroLabelDark(0.71f, 0.80f, "DAMP")

        // Right recessed dual-fader bay: MOD (left track) & WET (right track)
        ReverbVerticalFader(0.832f, 0.49f, 0.055f, 0.68f, "MOD", modVal) { onMod(it) }
        ReverbVerticalFader(0.902f, 0.49f, 0.055f, 0.68f, "WET", mixVal) { onMix(it) }
        ChassisMicroLabel(0.832f, 0.875f, "MOD")
        ChassisMicroLabel(0.902f, 0.875f, "WET")
    }
}

@Composable
private fun HardwareChassisScope.ChassisMicroLabelDark(fx: Float, fy: Float, text: String) {
    Box(
        modifier = Modifier
            .offset(x = (widthDp * fx - 32f).dp, y = (heightDp * fy - 7f).dp)
            .width(64.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontFamily = JetBrainsMonoFont, fontSize = 7.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF1F2326), maxLines = 1)
    }
}

@Composable
private fun HardwareChassisScope.ReverbVerticalFader(
    fx: Float,
    fy: Float,
    wFrac: Float,
    hFrac: Float,
    label: String,
    value: Float,
    onChange: (Float) -> Unit
) {
    val w = (widthDp * wFrac).dp
    val h = (heightDp * hFrac).dp
    val curVal by rememberUpdatedState(value)
    Box(
        modifier = Modifier
            .offset(x = (widthDp * fx - w.value / 2f).dp, y = (heightDp * fy - h.value / 2f).dp)
            .size(w, h)
            .pointerInput(label) {
                detectDragGestures { change, drag ->
                    change.consume()
                    val next = (curVal - drag.y / size.height).coerceIn(0f, 1f)
                    onChange(next)
                    onHud(label, "${(next * 100).toInt()}%")
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = (1f - value.coerceIn(0f, 1f)) * (size.height - 22.dp.toPx()) + 11.dp.toPx()
            val cw = size.width * 0.90f
            val ch = 18.dp.toPx()
            val left = (size.width - cw) / 2f
            // Brushed metallic aluminum slider cap
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFE7ECEF), Color(0xFF9EA8B0), Color(0xFF606870)), startY = cy - ch / 2, endY = cy + ch / 2),
                topLeft = Offset(left, cy - ch / 2),
                size = Size(cw, ch),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
            drawLine(Color(0xFFFFA73B), Offset(left + 2.dp.toPx(), cy), Offset(left + cw - 2.dp.toPx(), cy), 2.dp.toPx())
        }
    }
}
