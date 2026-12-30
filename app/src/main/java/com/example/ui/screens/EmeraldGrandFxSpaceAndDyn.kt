package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlin.math.*

// =========================================================================
// 1. GRAND REVERB — Sapphire Cathedral Swirl + Giant Center DECAY Dial
// =========================================================================
@Composable
fun GrandReverbLuxuryFaceplate(
    p: GrandReverbParams,
    outLevel: Float,
    onChange: (GrandReverbParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var presetIdx by remember { mutableIntStateOf(0) }
    val presets = listOf(
        EmeraldPresetItem("Cathedral Hall", "Deep • Lush"),
        EmeraldPresetItem("Royal Church", "Wide • Airy"),
        EmeraldPresetItem("Warm Room", "Intimate • Tight"),
        EmeraldPresetItem("Gold Plate", "Silky Vocal"),
        EmeraldPresetItem("Arena Stadium", "Epic • Shimmer")
    )
    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "GRAND REVERB",
            brandSubtitle = "CATHEDRAL ENGINE",
            presets = presets,
            selectedPresetIndex = presetIdx,
            onSelectPreset = { idx ->
                presetIdx = idx
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, size = 0.88f, decay = 0.82f, shimmer = 0.35f, mix = 0.42f)
                        1 -> p.copy(enabled = true, size = 0.94f, decay = 0.90f, shimmer = 0.48f, mix = 0.48f)
                        2 -> p.copy(enabled = true, size = 0.42f, decay = 0.36f, shimmer = 0.08f, mix = 0.24f)
                        3 -> p.copy(enabled = true, size = 0.65f, decay = 0.60f, damping = 0.28f, mix = 0.34f)
                        else -> p.copy(enabled = true, size = 0.98f, decay = 0.92f, width = 1.5f, mix = 0.50f)
                    }
                )
            },
            modifier = Modifier.width(122.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandReverbLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.radialGradient(listOf(SapphireMid, SapphireDeep), radius = 780f))
                
                .border(1.3.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            // Subtle luminous cathedral swirl arcs
            Canvas(modifier = Modifier.matchParentSize()) {
                val c = Offset(size.width * 0.5f, size.height * 0.48f)
                for (i in 1..4) {
                    drawCircle(
                        color = SapphireGlow.copy(alpha = 0.08f + i * 0.02f),
                        radius = size.minDimension * (0.24f + i * 0.11f),
                        center = c,
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                }
            }
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("GRAND REVERB", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AccentGoldBright)
                        LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) })
                        LuxuryTogglePill(
                            text = "FREEZE",
                            active = p.freeze,
                            onClick = { onChange(p.copy(freeze = !p.freeze)) },
                            activeBrush = Brush.horizontalGradient(listOf(SapphireGlow, Color(0xFF1D4ED8)))
                        )
                    }
                    EmeraldHorizontalMeter(outLevel, "OUTPUT")
                }

                // Center giant DECAY dial flanked by 6 blue-ring knobs
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(verticalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxHeight()) {
                        LuxuryDialKnob("SIZE", p.size, 0.1f..1f, { onChange(p.copy(size = it)) }, "${(p.size * 100).toInt()}%", size = 40.dp, ringColor = SapphireGlow)
                        LuxuryDialKnob("PRE DLY", p.preDelayMs, 0f..200f, { onChange(p.copy(preDelayMs = it)) }, "${p.preDelayMs.toInt()}ms", size = 40.dp, ringColor = SapphireGlow)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        LuxuryDialKnob(
                            label = "DECAY",
                            value = p.decay,
                            valueRange = 0.05f..0.98f,
                            onValueChange = { onChange(p.copy(decay = it)) },
                            displayValue = "${String.format("%.2f", p.decay * 6f)} s",
                            size = 86.dp,
                            ringColor = AccentGoldBright
                        )
                    }
                    Column(verticalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxHeight()) {
                        LuxuryDialKnob("SHIMMER", p.shimmer, 0f..1f, { onChange(p.copy(shimmer = it)) }, "${(p.shimmer * 100).toInt()}%", size = 40.dp, ringColor = SapphireGlow)
                        LuxuryDialKnob("DAMP", p.damping, 0f..1f, { onChange(p.copy(damping = it)) }, "${(p.damping * 100).toInt()}%", size = 40.dp, ringColor = SapphireGlow)
                    }
                    Column(verticalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxHeight()) {
                        LuxuryDialKnob("MOD", p.modulation, 0f..1f, { onChange(p.copy(modulation = it)) }, "${(p.modulation * 100).toInt()}%", size = 40.dp, ringColor = AccentCyan)
                        LuxuryDialKnob("MIX", p.mix, 0f..1f, { onChange(p.copy(mix = it)) }, "${(p.mix * 100).toInt()}%", size = 40.dp, ringColor = AccentGoldBright)
                    }
                }

                // Bottom Mode Pills + LOW CUT / HIGH CUT sliders
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("HALL", "CHURCH", "ROOM", "PLATE", "STADIUM").forEachIndexed { i, label ->
                        LuxuryTogglePill(
                            text = label,
                            active = presetIdx == i,
                            onClick = {
                                presetIdx = i
                                val sz = listOf(0.88f, 0.94f, 0.42f, 0.65f, 0.98f)[i]
                                val dc = listOf(0.82f, 0.90f, 0.36f, 0.60f, 0.92f)[i]
                                onChange(p.copy(enabled = true, size = sz, decay = dc))
                            },
                            activeBrush = Brush.horizontalGradient(listOf(AccentGoldBright, AccentAmberSoft))
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text("LC ${p.lowCutHz.toInt()}Hz", fontSize = 7.5.sp, color = TextSecondary)
                    GoldHorizontalSlider(p.lowCutHz, 20f..600f, { onChange(p.copy(lowCutHz = it)) }, modifier = Modifier.weight(1f), activeColor = SapphireGlow, height = 18.dp)
                    Text("HC ${(p.highCutHz / 1000f).format1()}k", fontSize = 7.5.sp, color = TextSecondary)
                    GoldHorizontalSlider(p.highCutHz, 2000f..18000f, { onChange(p.copy(highCutHz = it)) }, modifier = Modifier.weight(1f), activeColor = SapphireGlow, height = 18.dp)
                }
            }
        }
        }
    }
}

// =========================================================================
// 2. GRAND DELAY — Emerald/Gold Tunnel + Giant 1/4 Note Sync Dial + Tap Bars
// =========================================================================
@Composable
fun GrandDelayLuxuryFaceplate(
    p: GrandDelayParams,
    outLevel: Float,
    onChange: (GrandDelayParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var presetIdx by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }
    var syncMode by remember { mutableStateOf(true) }
    val presets = listOf(
        EmeraldPresetItem("Stereo 1/4", "Classic • Clean"),
        EmeraldPresetItem("Ping Pong 1/8", "Wide Bounce"),
        EmeraldPresetItem("Tape Slap", "Warm • Short"),
        EmeraldPresetItem("Dub Wash", "Deep Echo"),
        EmeraldPresetItem("Vocal Duck", "Smart Clean")
    )
    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "GRAND DELAY",
            brandSubtitle = "TEMPO SYNC ENGINE",
            presets = presets,
            selectedPresetIndex = presetIdx,
            onSelectPreset = { idx ->
                presetIdx = idx
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, timeLMs = 375f, timeRMs = 500f, feedback = 0.45f, mix = 0.34f)
                        1 -> p.copy(enabled = true, timeLMs = 250f, timeRMs = 375f, pingPong = true, feedback = 0.56f, mix = 0.38f)
                        2 -> p.copy(enabled = true, timeLMs = 115f, timeRMs = 135f, drive = 0.35f, feedback = 0.25f, mix = 0.28f)
                        3 -> p.copy(enabled = true, timeLMs = 500f, timeRMs = 660f, feedback = 0.72f, modDepth = 0.48f, mix = 0.46f)
                        else -> p.copy(enabled = true, timeLMs = 375f, timeRMs = 500f, ducking = 0.65f, feedback = 0.48f, mix = 0.36f)
                    }
                )
            },
            modifier = Modifier.width(122.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandDelayLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.radialGradient(listOf(Color(0xFF0E4B3A), Color(0xFF041C16)), radius = 780f))
                
                .border(1.3.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val c = Offset(size.width * 0.42f, size.height * 0.48f)
                for (i in 1..5) {
                    drawCircle(
                        color = AccentAmber.copy(alpha = 0.05f + i * 0.02f),
                        radius = size.minDimension * (0.16f + i * 0.11f),
                        center = c,
                        style = Stroke(1.4.dp.toPx())
                    )
                }
            }
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("GRAND DELAY", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AccentGoldBright)
                        LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) })
                        LuxuryTogglePill("PING PONG", p.pingPong, { onChange(p.copy(pingPong = !p.pingPong)) })
                        LuxuryTogglePill("SYNC", syncMode, { syncMode = !syncMode })
                    }
                    EmeraldHorizontalMeter(outLevel, "OUTPUT")
                }

                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    LuxuryDialKnob(
                        label = if (syncMode) "TIME L (SYNC)" else "TIME L",
                        value = p.timeLMs,
                        valueRange = 40f..1200f,
                        onValueChange = { onChange(p.copy(timeLMs = it)) },
                        displayValue = "${p.timeLMs.toInt()} ms",
                        size = 82.dp,
                        ringColor = AccentGoldBright
                    )
                    Column(verticalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxHeight()) {
                        LuxuryDialKnob("TIME R", p.timeRMs, 40f..1200f, { onChange(p.copy(timeRMs = it)) }, "${p.timeRMs.toInt()}ms", size = 40.dp, ringColor = AccentGreen)
                        LuxuryDialKnob("FEEDBACK", p.feedback, 0f..0.90f, { onChange(p.copy(feedback = it)) }, "${(p.feedback * 100).toInt()}%", size = 40.dp, ringColor = AccentAmber)
                    }
                    Column(verticalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxHeight()) {
                        LuxuryDialKnob("MOD", p.modDepth, 0f..1f, { onChange(p.copy(modDepth = it)) }, "${(p.modDepth * 100).toInt()}%", size = 40.dp, ringColor = AccentCyan)
                        LuxuryDialKnob("DUCK", p.ducking, 0f..1f, { onChange(p.copy(ducking = it)) }, "${(p.ducking * 100).toInt()}%", size = 40.dp, ringColor = AccentCyan)
                    }
                    Column(
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        LuxuryDialKnob("MIX", p.mix, 0f..1f, { onChange(p.copy(mix = it)) }, "${(p.mix * 100).toInt()}%", size = 42.dp, ringColor = AccentGoldBright)
                        LuxuryGoldButton(
                            text = "TAP TEMPO",
                            onClick = {
                                val now = System.currentTimeMillis()
                                val delta = (now - lastTapMs).toFloat()
                                if (lastTapMs > 0 && delta in 120f..1200f) {
                                    onChange(p.copy(timeLMs = delta, timeRMs = (delta * 0.75f).coerceIn(60f, 1200f)))
                                }
                                lastTapMs = now
                            },
                            height = 28.dp,
                            fontSize = 9
                        )
                    }
                }

                // Bottom delay echo taps visualizer
                Row(
                    modifier = Modifier.fillMaxWidth().height(34.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF031914))
                            .border(0.8.dp, AccentAmberSoft.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        val taps = 8
                        val step = size.width / taps
                        for (i in 0 until taps) {
                            val amp = p.feedback.pow(i.toFloat()).coerceIn(0.08f, 1f)
                            val bh = size.height * amp
                            val col = if (i % 2 == 0) AccentGoldBright else AccentGreen
                            drawRoundRect(
                                color = col.copy(alpha = 0.35f + amp * 0.6f),
                                topLeft = Offset(i * step + 4f, size.height - bh),
                                size = Size(step * 0.56f, bh),
                                cornerRadius = CornerRadius(3f, 3f)
                            )
                        }
                    }
                    listOf("1/8" to 250f, "1/4" to 375f, "1/2" to 500f).forEach { (lbl, ms) ->
                        LuxuryTogglePill(lbl, abs(p.timeLMs - ms) < 35f, { onChange(p.copy(timeLMs = ms, timeRMs = (ms * 1.33f).coerceAtMost(1200f))) })
                    }
                }
            }
        }
        }
    }
}

// =========================================================================
// 3. GRAND GATE — Obsidian/Gold Doorway Visual + OPEN State Ring
// =========================================================================
@Composable
fun GrandGateLuxuryFaceplate(
    p: GrandGateParams,
    outLevel: Float,
    onChange: (GrandGateParams) -> Unit,
    modifier: Modifier = Modifier
) {
    val threshNorm = ((p.thresholdDb + 72f) / 72f).coerceIn(0f, 1f)
    val gateOpen = outLevel > threshNorm * 0.6f
    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "GRAND GATE",
            brandSubtitle = "SILENCE PRECISION",
            presets = listOf(
                EmeraldPresetItem("Vocal Tight", "Clean Breaths"),
                EmeraldPresetItem("Podcast Floor", "Zero Hiss"),
                EmeraldPresetItem("Drum Punch", "Snappy Close"),
                EmeraldPresetItem("Gentle Soft", "Natural Tail")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { idx ->
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, thresholdDb = -40f, attackMs = 2f, releaseMs = 150f)
                        1 -> p.copy(enabled = true, thresholdDb = -36f, attackMs = 4f, releaseMs = 220f)
                        2 -> p.copy(enabled = true, thresholdDb = -28f, attackMs = 1f, releaseMs = 85f)
                        else -> p.copy(enabled = true, thresholdDb = -48f, rangeDb = -18f, releaseMs = 280f)
                    }
                )
            },
            modifier = Modifier.width(122.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandGateLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.verticalGradient(listOf(Color(0xFF0B1915), Color(0xFF040D0B))))
                
                .border(1.3.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("GRAND GATE", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AccentGoldBright)
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) })
                }
                EmeraldHorizontalMeter(outLevel, "SC / OUT")
            }

            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                // Iconic Obsidian/Gold Doorway State Visual
                Box(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF050A09))
                        .border(1.2.dp, if (gateOpen) AccentGreen else AccentAmberSoft, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                        val doorW = size.width * 0.56f
                        val doorH = size.height * 0.86f
                        val lx = (size.width - doorW) / 2f
                        val ty = (size.height - doorH) / 2f
                        drawRoundRect(
                            color = if (gateOpen) AccentGreen.copy(alpha = 0.22f) else AccentAmber.copy(alpha = 0.08f),
                            topLeft = Offset(lx, ty),
                            size = Size(doorW, doorH),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        drawRoundRect(
                            color = if (gateOpen) AccentGreen else AccentAmber,
                            topLeft = Offset(lx, ty),
                            size = Size(doorW, doorH),
                            cornerRadius = CornerRadius(12f, 12f),
                            style = Stroke(2.6.dp.toPx())
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF071B15))
                            .border(2.2.dp, if (gateOpen) AccentGreen else AccentAmberSoft, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (!p.enabled) "OFF" else if (gateOpen) "OPEN" else "SHUT",
                            fontFamily = SpaceGroteskFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (gateOpen) AccentGreen else AccentAmber
                        )
                    }
                }

                // Right Sliders
                Column(
                    modifier = Modifier.weight(0.58f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    GateSliderRow("THRESHOLD", "${p.thresholdDb.toInt()} dB", p.thresholdDb, -72f..0f) { onChange(p.copy(thresholdDb = it)) }
                    GateSliderRow("RANGE", "${p.rangeDb.toInt()} dB", p.rangeDb, -60f..0f) { onChange(p.copy(rangeDb = it)) }
                    GateSliderRow("ATTACK", "${p.attackMs.toInt()} ms", p.attackMs, 0.5f..50f) { onChange(p.copy(attackMs = it)) }
                    GateSliderRow("HOLD", "${p.holdMs.toInt()} ms", p.holdMs, 0f..300f) { onChange(p.copy(holdMs = it)) }
                    GateSliderRow("RELEASE", "${p.releaseMs.toInt()} ms", p.releaseMs, 20f..600f) { onChange(p.copy(releaseMs = it)) }
                }
            }
        }
        }
    }
}

@Composable
private fun GateSliderRow(label: String, valText: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = AccentAmber, modifier = Modifier.width(66.dp))
        GoldHorizontalSlider(value, range, onChange, modifier = Modifier.weight(1f), height = 18.dp)
        Text(valText, fontFamily = JetBrainsMonoFont, fontSize = 8.sp, color = TextPrimary, modifier = Modifier.width(46.dp))
    }
}

// =========================================================================
// 4. GRAND STEREO — Twin Speakers L/R Soundstage + Correlation +0.85
// =========================================================================
@Composable
fun GrandStereoLuxuryFaceplate(
    p: StereoWidthParams,
    outLevel: Float,
    onChange: (StereoWidthParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var monoCheck by remember { mutableStateOf(false) }
    val corr = if (monoCheck) 1.00f else (1.0f - (p.highWidth - 0.5f) * 0.28f).coerceIn(0.45f, 0.99f)
    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "GRAND STEREO",
            brandSubtitle = "SOUNDSTAGE IMAGER",
            presets = listOf(
                EmeraldPresetItem("Natural Wide", "Focused Center"),
                EmeraldPresetItem("Vocal Halo", "Airy Top Side"),
                EmeraldPresetItem("Mono Safe", "Club Tight"),
                EmeraldPresetItem("Cinema Field", "Ultra Wide")
            ),
            selectedPresetIndex = 0,
            onSelectPreset = { idx ->
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, lowWidth = 0.25f, midWidth = 0.95f, highWidth = 1.25f)
                        1 -> p.copy(enabled = true, lowWidth = 0.10f, midWidth = 1.10f, highWidth = 1.55f)
                        2 -> p.copy(enabled = true, lowWidth = 0.0f, midWidth = 0.65f, highWidth = 0.85f)
                        else -> p.copy(enabled = true, lowWidth = 0.45f, midWidth = 1.35f, highWidth = 1.70f)
                    }
                )
            },
            modifier = Modifier.width(122.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandStereoLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.verticalGradient(listOf(Color(0xFF0A2E25), Color(0xFF031712))))
                
                .border(1.3.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("GRAND STEREO", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AccentGoldBright)
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) })
                    LuxuryTogglePill("MONO CHECK", monoCheck, { monoCheck = !monoCheck })
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF042219))
                        .border(1.dp, AccentGreen, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text("CORR +${String.format("%.2f", corr)}", fontFamily = JetBrainsMonoFont, fontWeight = FontWeight.Bold, fontSize = 9.sp, color = AccentGreen)
                }
            }

            // Twin Speaker Soundstage Arcs Visual
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF041914))
                    .border(0.9.dp, AccentAmberSoft.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            ) {
                val cx = size.width / 2f
                val cy = size.height * 0.88f
                val spread = if (monoCheck) 0.10f else (p.midWidth * 0.55f + p.highWidth * 0.30f).coerceIn(0.15f, 1.0f)
                val maxR = size.height * 0.78f
                for (i in 1..4) {
                    val r = maxR * (i / 4f)
                    drawArc(
                        color = if (i == 4) AccentGoldBright.copy(alpha = 0.45f) else AccentGreen.copy(alpha = 0.25f),
                        startAngle = 270f - spread * 65f,
                        sweepAngle = spread * 130f,
                        useCenter = false,
                        topLeft = Offset(cx - r, cy - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                // Left & Right speaker icons
                drawCircle(AccentGoldBright, radius = 12f, center = Offset(cx - size.width * 0.34f, cy - 18f))
                drawCircle(Color(0xFF041914), radius = 6f, center = Offset(cx - size.width * 0.34f, cy - 18f))
                drawCircle(AccentGoldBright, radius = 12f, center = Offset(cx + size.width * 0.34f, cy - 18f))
                drawCircle(Color(0xFF041914), radius = 6f, center = Offset(cx + size.width * 0.34f, cy - 18f))
                // Stereo energy line
                drawLine(AccentGreen, Offset(cx, cy), Offset(cx - spread * size.width * 0.36f, cy - maxR * 0.82f), 2.2f)
                drawLine(AccentGreen, Offset(cx, cy), Offset(cx + spread * size.width * 0.36f, cy - maxR * 0.82f), 2.2f)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                LuxuryDialKnob("LOW W", p.lowWidth, 0f..1.5f, { onChange(p.copy(lowWidth = it)) }, "${(p.lowWidth * 100).toInt()}%", size = 38.dp, ringColor = AccentCyan)
                LuxuryDialKnob("MID W", p.midWidth, 0f..1.8f, { onChange(p.copy(midWidth = it)) }, "${(p.midWidth * 100).toInt()}%", size = 44.dp, ringColor = AccentGoldBright)
                LuxuryDialKnob("HIGH W", p.highWidth, 0f..2.0f, { onChange(p.copy(highWidth = it)) }, "${(p.highWidth * 100).toInt()}%", size = 38.dp, ringColor = AccentGreen)
                LuxuryDialKnob("DELAY", p.delayMs, 0f..35f, { onChange(p.copy(delayMs = it)) }, "${String.format("%.1f", p.delayMs)}ms", size = 38.dp, ringColor = AccentAmber)
                LuxuryDialKnob("OUTPUT", p.outputGain, 0.2f..1.8f, { onChange(p.copy(outputGain = it)) }, "${(p.outputGain * 100).toInt()}%", size = 38.dp, ringColor = AccentGoldBright)
            }
        }
        }
    }
}

// =========================================================================
// 5. GRAND CHORUS — Dark Teal Stage + 3 Vocalists + Rainbow Voice Blend
// =========================================================================
@Composable
fun GrandChorusLuxuryFaceplate(
    p: GrandChorusParams,
    outLevel: Float,
    onChange: (GrandChorusParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var modeIdx by remember { mutableIntStateOf(0) }
    val types = listOf("DIMENSION", "ENSEMBLE", "WIDE POP", "TAPE", "GOSPEL", "STEREO")
    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "GRAND CHORUS",
            brandSubtitle = "ENSEMBLE STAGE",
            presets = listOf(
                EmeraldPresetItem("3-Voice Lush", "Wide • Silky"),
                EmeraldPresetItem("Lead Doubler", "Subtle Thick"),
                EmeraldPresetItem("Gospel Halo", "Rich Choir"),
                EmeraldPresetItem("80s Shimmer", "Bright Mod")
            ),
            selectedPresetIndex = modeIdx.coerceIn(0, 3),
            onSelectPreset = { idx ->
                modeIdx = idx
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, rateHz = 0.65f, depth = 0.62f, spread = 0.88f, mix = 0.42f)
                        1 -> p.copy(enabled = true, rateHz = 0.32f, depth = 0.38f, spread = 0.72f, mix = 0.28f)
                        2 -> p.copy(enabled = true, rateHz = 0.80f, depth = 0.78f, spread = 0.96f, mix = 0.52f)
                        else -> p.copy(enabled = true, rateHz = 1.15f, depth = 0.68f, spread = 0.90f, mix = 0.45f)
                    }
                )
            },
            modifier = Modifier.width(122.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandChorusLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = true,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.verticalGradient(listOf(Color(0xFF083530), Color(0xFF031716))))
                
                .border(1.3.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("GRAND CHORUS", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AccentGoldBright)
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) })
                }
                EmeraldHorizontalMeter(outLevel, "OUT")
            }

            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                // Stage with 3 glowing vocalist silhouettes + 3 chorus waveform lanes
                Column(
                    modifier = Modifier
                        .weight(0.54f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF021312))
                        .border(0.9.dp, AccentAmberSoft.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        val colors = listOf(Color(0xFF38BDF8), AccentGoldBright, Color(0xFFC084FC))
                        val xs = listOf(size.width * 0.22f, size.width * 0.50f, size.width * 0.78f)
                        xs.forEachIndexed { idx, vx ->
                            drawCircle(
                                brush = Brush.radialGradient(listOf(colors[idx].copy(alpha = 0.35f), Color.Transparent), Offset(vx, size.height * 0.4f), 42f),
                                radius = 42f,
                                center = Offset(vx, size.height * 0.4f)
                            )
                            drawCircle(colors[idx], radius = 11f, center = Offset(vx, size.height * 0.28f))
                            drawRoundRect(
                                color = colors[idx].copy(alpha = 0.85f),
                                topLeft = Offset(vx - 14f, size.height * 0.44f),
                                size = Size(28f, size.height * 0.32f),
                                cornerRadius = CornerRadius(12f, 12f)
                            )
                            // Voice wave lane
                            val waveY = size.height * (0.88f)
                            val path = Path()
                            for (px in 0..30) {
                                val t = px / 30f
                                val sx = vx - 34f + t * 68f
                                val sy = waveY + sin(t * PI * 3f + idx * 1.1f).toFloat() * (4f + p.depth * 6f)
                                if (px == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
                            }
                            drawPath(path, colors[idx], style = Stroke(2f))
                        }
                    }
                    // Rainbow Voice Blend Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xFF38BDF8), AccentGreen, AccentGoldBright, Color(0xFFC084FC))))
                    )
                }

                // Right Faders & Type Chips
                Column(modifier = Modifier.weight(0.46f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.SpaceEvenly) {
                        ChorusFaderCol("RATE", "${String.format("%.2f", p.rateHz)}Hz", p.rateHz, 0.1f..4f) { onChange(p.copy(rateHz = it)) }
                        ChorusFaderCol("DEPTH", "${(p.depth * 100).toInt()}%", p.depth, 0f..1f) { onChange(p.copy(depth = it)) }
                        ChorusFaderCol("SPREAD", "${(p.spread * 100).toInt()}%", p.spread, 0f..1f) { onChange(p.copy(spread = it)) }
                        ChorusFaderCol("MIX", "${(p.mix * 100).toInt()}%", p.mix, 0f..1f) { onChange(p.copy(mix = it)) }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                types.forEachIndexed { i, lbl ->
                    LuxuryTogglePill(lbl, modeIdx == i, { modeIdx = i })
                }
            }
        }
        }
    }
}

@Composable
private fun ChorusFaderCol(label: String, textVal: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxHeight()) {
        Text(textVal, fontFamily = JetBrainsMonoFont, fontSize = 7.2.sp, color = AccentGoldBright)
        GoldCapsuleFader(value, range, onChange, showMeter = false, modifier = Modifier.weight(1f).width(32.dp))
        Text(label, fontSize = 7.2.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
    }
}

private fun Float.format1(): String = String.format("%.1f", this)
