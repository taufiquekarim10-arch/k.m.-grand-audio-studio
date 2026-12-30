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
// 10. GRAND PRO DELAY (GPD) — Cosmic Midnight Blue + Electric Cyan Neon
// =========================================================================
@Composable
fun GrandProDelayFaceplate(
    p: PingPongDelayParams,
    outLevel: Float,
    onChange: (PingPongDelayParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var presetIdx by remember { mutableIntStateOf(0) }
    var syncOn by remember { mutableStateOf(true) }
    var pingPongOn by remember { mutableStateOf(true) }
    var stereoOn by remember { mutableStateOf(true) }
    var duckingOn by remember { mutableStateOf(true) }
    var lastTapMs by remember { mutableLongStateOf(0L) }
    var lowCutHz by remember { mutableFloatStateOf(160f) }
    var highCutHz by remember { mutableFloatStateOf(7800f) }
    val cyan = Color(0xFF3BE7FF)

    val presets = listOf(
        EmeraldPresetItem("Pro Vocal", "Slap • Clean"),
        EmeraldPresetItem("Bongo Echo", "Rhythmic • Warm"),
        EmeraldPresetItem("Gospel Space", "Wide • Lush"),
        EmeraldPresetItem("Trap Repeat", "Fast • Punchy"),
        EmeraldPresetItem("Ambient Tail", "Long • Dreamy")
    )

    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "PRO DELAY",
            brandSubtitle = "SPACE • MOTION • REPEAT",
            presets = presets,
            selectedPresetIndex = presetIdx,
            onSelectPreset = { idx ->
                presetIdx = idx
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, timeMs = 375f, feedback = 0.38f, mix = 0.30f)
                        1 -> p.copy(enabled = true, timeMs = 280f, feedback = 0.45f, mix = 0.34f)
                        2 -> p.copy(enabled = true, timeMs = 500f, feedback = 0.56f, mix = 0.42f)
                        3 -> p.copy(enabled = true, timeMs = 185f, feedback = 0.32f, mix = 0.25f)
                        else -> p.copy(enabled = true, timeMs = 640f, feedback = 0.68f, mix = 0.48f)
                    }
                )
            },
            modifier = Modifier.width(120.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandProDelayFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = false,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.radialGradient(listOf(Color(0xFF0A1D42), Color(0xFF030816)), radius = 780f))
                
                .border(1.3.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("GRAND PRO DELAY", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AccentGoldBright)
                    Box(Modifier.clip(RoundedCornerShape(4.dp)).background(Color(0xFF08243E)).border(0.8.dp, cyan.copy(alpha = 0.7f), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                        Text("GPD", fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = cyan)
                    }
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, activeBrush = Brush.horizontalGradient(listOf(cyan, Color(0xFF0284C7))))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("SYNC ON", fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = cyan)
                    LuxuryMiniToggleSwitch(syncOn, { syncOn = it }, activeColor = cyan)
                    EmeraldHorizontalMeter(outLevel, "OUTPUT")
                }
            }

            // Neon Cyan Echo Decay Waveform Grid
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF030C22), Color(0xFF051835))))
                    .border(1.dp, cyan.copy(alpha = 0.65f), RoundedCornerShape(9.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp)) {
                    val w = size.width
                    val h = size.height
                    val cy = h * 0.5f
                    // Subdivision vertical lines
                    listOf(0.08f, 0.30f, 0.54f, 0.78f).forEach { f ->
                        drawLine(cyan.copy(alpha = 0.25f), Offset(f * w, 0f), Offset(f * w, h), 1f)
                    }
                    drawLine(cyan.copy(alpha = 0.2f), Offset(0f, cy), Offset(w, cy), 1f)
                    // Decaying echo wave envelopes
                    val taps = 5
                    for (tIdx in 0 until taps) {
                        val centerFrac = 0.08f + tIdx * 0.21f
                        val amp = (0.44f * p.feedback.coerceIn(0.2f, 0.92f).pow(tIdx * 0.72f)).coerceAtLeast(0.05f)
                        val wavePath = Path()
                        val botPath = Path()
                        for (i in 0..24) {
                            val u = i / 24f
                            val x = ((centerFrac - 0.03f) + u * 0.22f) * w
                            val env = exp(-u * 2.8f) * sin(u * PI * 3.0).toFloat() * amp * h
                            if (i == 0) {
                                wavePath.moveTo(x, cy - abs(env))
                                botPath.moveTo(x, cy + abs(env))
                            } else {
                                wavePath.lineTo(x, cy - abs(env))
                                botPath.lineTo(x, cy + abs(env))
                            }
                        }
                        drawPath(wavePath, cyan.copy(alpha = 0.35f), style = Stroke(5f))
                        drawPath(wavePath, cyan.copy(alpha = 0.95f), style = Stroke(1.8f))
                        drawPath(botPath, cyan.copy(alpha = 0.35f), style = Stroke(5f))
                        drawPath(botPath, cyan.copy(alpha = 0.95f), style = Stroke(1.8f))
                    }
                }
                Row(modifier = Modifier.align(Alignment.TopEnd).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1/4", fontSize = 7.5.sp, color = cyan, fontWeight = FontWeight.Bold)
                    Text("1/8D", fontSize = 7.5.sp, color = cyan, fontWeight = FontWeight.Bold)
                    Text("120 BPM", fontFamily = JetBrainsMonoFont, fontSize = 7.5.sp, color = Color.White)
                }
                Row(modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 24.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(95.dp)) {
                    Text("1/4", fontSize = 7.sp, color = cyan.copy(alpha = 0.8f))
                    Text("1/8D", fontSize = 7.sp, color = cyan.copy(alpha = 0.8f))
                    Text("1/16", fontSize = 7.sp, color = cyan.copy(alpha = 0.8f))
                }
            }

            // Bottom Metallic Cyan Knobs + Toggles + Tap Tempo
            Row(modifier = Modifier.fillMaxWidth().height(84.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xFF071B36)).border(1.dp, cyan.copy(alpha = 0.65f), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("TIME", p.timeMs, 40f..1200f, { onChange(p.copy(timeMs = it)) }, "${p.timeMs.toInt()}ms", size = 40.dp, ringColor = cyan)
                }
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xFF071B36)).border(1.dp, cyan.copy(alpha = 0.65f), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("FEEDBACK", p.feedback, 0f..0.92f, { onChange(p.copy(feedback = it)) }, "${(p.feedback * 100).toInt()}%", size = 40.dp, ringColor = cyan)
                }
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xFF071B36)).border(1.dp, cyan.copy(alpha = 0.65f), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("MIX", p.mix, 0f..1f, { onChange(p.copy(mix = it)) }, "${(p.mix * 100).toInt()}%", size = 40.dp, ringColor = cyan)
                }
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xFF071B36)).border(1.dp, cyan.copy(alpha = 0.65f), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("TONE", p.tone, 0f..1f, { onChange(p.copy(tone = it)) }, "${(p.tone * 100).toInt()}%", size = 40.dp, ringColor = cyan)
                }
                Column(modifier = Modifier.width(86.dp).fillMaxHeight(), verticalArrangement = Arrangement.SpaceEvenly) {
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Color(0xFF071B36)).border(0.8.dp, cyan.copy(alpha = 0.5f), RoundedCornerShape(6.dp)).padding(horizontal = 5.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("PING", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        LuxuryMiniToggleSwitch(pingPongOn, { pingPongOn = it }, activeColor = cyan)
                    }
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Color(0xFF071B36)).border(0.8.dp, cyan.copy(alpha = 0.5f), RoundedCornerShape(6.dp)).padding(horizontal = 5.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("STEREO", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        LuxuryMiniToggleSwitch(stereoOn, { stereoOn = it }, activeColor = cyan)
                    }
                }
                Row(
                    modifier = Modifier.weight(1.4f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xFF071B36)).border(1.dp, cyan.copy(alpha = 0.55f), RoundedCornerShape(8.dp)).padding(horizontal = 5.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    LuxuryDialKnob("LOW CUT", lowCutHz, 20f..600f, { lowCutHz = it }, "${lowCutHz.toInt()}Hz", size = 32.dp, ringColor = cyan)
                    LuxuryDialKnob("HIGH CUT", highCutHz, 1500f..16000f, { highCutHz = it }, "${String.format("%.1f", highCutHz / 1000f)}k", size = 32.dp, ringColor = cyan)
                }
                Column(modifier = Modifier.width(86.dp).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        LuxuryMiniToggleSwitch(duckingOn, { duckingOn = it }, activeColor = cyan)
                        Text("DUCK", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = cyan)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF0A4E6E), Color(0xFF05233B))))
                            .border(1.5.dp, cyan, RoundedCornerShape(8.dp))
                            .clickable {
                                val now = System.currentTimeMillis()
                                val diff = now - lastTapMs
                                if (lastTapMs > 0L && diff in 120L..1400L) {
                                    onChange(p.copy(enabled = true, timeMs = diff.toFloat()))
                                }
                                lastTapMs = now
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("TAP", fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = cyan)
                            Text("TEMPO", fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Bold, fontSize = 8.sp, color = Color.White)
                        }
                    }
                }
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "PRO DELAY", darkText = false, allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}

// =========================================================================
// 11. GRAND PRO REVERB — Frosted Sage-Celadon & Antique Gold Cathedral
// =========================================================================
@Composable
fun GrandProReverbFaceplate(
    p: StereoReverbParams,
    outLevel: Float,
    onChange: (StereoReverbParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var presetIdx by remember { mutableIntStateOf(0) }
    var spaceIdx by remember { mutableIntStateOf(3) } // 0=HALL,1=ROOM,2=PLATE,3=CATHEDRAL
    var earlyRef by remember { mutableFloatStateOf(0.42f) }
    var diffusion by remember { mutableFloatStateOf(0.68f) }
    val presets = listOf(
        EmeraldPresetItem("Pro Hall", "Large • Bright"),
        EmeraldPresetItem("Bongo Room", "Intimate • Natural"),
        EmeraldPresetItem("Gospel Cathedral", "Vast • Ethereal"),
        EmeraldPresetItem("Trap Plate", "Tight • Modern"),
        EmeraldPresetItem("Ambient Cloud", "Wide • Dreamy")
    )
    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "PRO REVERB",
            brandSubtitle = "SPACE • DEPTH • DECAY",
            presets = presets,
            selectedPresetIndex = presetIdx,
            onSelectPreset = { idx ->
                presetIdx = idx
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, roomSize = 0.72f, damping = 0.35f, mix = 0.32f, preDelayMs = 35f)
                        1 -> p.copy(enabled = true, roomSize = 0.36f, damping = 0.55f, mix = 0.22f, preDelayMs = 14f)
                        2 -> p.copy(enabled = true, roomSize = 0.90f, damping = 0.26f, mix = 0.44f, preDelayMs = 45f)
                        3 -> p.copy(enabled = true, roomSize = 0.58f, damping = 0.30f, mix = 0.28f, preDelayMs = 20f)
                        else -> p.copy(enabled = true, roomSize = 0.94f, damping = 0.20f, mix = 0.50f, preDelayMs = 60f)
                    }
                )
            },
            modifier = Modifier.width(120.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandProReverbFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = false,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.linearGradient(listOf(Color(0xFFC2D4CA), Color(0xFF9FB8AA), Color(0xFFD5DED6))))
                
                .border(1.3.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("GRAND PRO REVERB", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF283A2F))
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, darkPanel = false)
                    LuxuryTogglePill("FREEZE", p.freeze, { onChange(p.copy(freeze = !p.freeze)) }, darkPanel = false)
                }
                EmeraldHorizontalMeter(outLevel, "OUTPUT", darkText = true)
            }

            // 4 Architectural Space Cards (HALL, ROOM, PLATE, CATHEDRAL)
            val spaces = listOf("HALL" to "⛪", "ROOM" to "▣", "PLATE" to "⬭", "CATHEDRAL" to "♛")
            Row(modifier = Modifier.fillMaxWidth().height(72.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                spaces.forEachIndexed { idx, (label, icon) ->
                    val active = idx == spaceIdx
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (active) Brush.verticalGradient(listOf(Color(0xFFF6D585), Color(0xFFC89132)))
                                else Brush.verticalGradient(listOf(Color(0xFFDCE7DF), Color(0xFFBBCFC2)))
                            )
                            .border(if (active) 1.6.dp else 1.dp, if (active) Color(0xFFFFF4C9) else Color(0xFF7D9C89), RoundedCornerShape(8.dp))
                            .clickable {
                                spaceIdx = idx
                                onChange(
                                    when (idx) {
                                        0 -> p.copy(enabled = true, roomSize = 0.72f, preDelayMs = 30f, damping = 0.35f)
                                        1 -> p.copy(enabled = true, roomSize = 0.34f, preDelayMs = 12f, damping = 0.58f)
                                        2 -> p.copy(enabled = true, roomSize = 0.58f, preDelayMs = 18f, damping = 0.28f)
                                        else -> p.copy(enabled = true, roomSize = 0.88f, preDelayMs = 42f, damping = 0.24f)
                                    }
                                )
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Text(icon, fontSize = 24.sp, color = if (active) Color(0xFF3E2905) else Color(0xFF385A47))
                        Text(label, fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Bold, fontSize = 9.sp, color = if (active) Color(0xFF2B1C03) else Color(0xFF213C2D))
                    }
                }
            }

            // 4 Large Brushed-Bronze Dials
            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 3.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF8DA699)).border(1.dp, Color(0xFFD6BA74), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("DECAY", p.roomSize, 0.08f..1f, { onChange(p.copy(roomSize = it)) }, "${String.format("%.1f", p.roomSize * 5.6f)}s", size = 46.dp, ringColor = AccentGoldBright, darkText = true)
                }
                Box(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 3.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF8DA699)).border(1.dp, Color(0xFFD6BA74), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("PRE-DELAY", p.preDelayMs, 0f..180f, { onChange(p.copy(preDelayMs = it)) }, "${p.preDelayMs.toInt()}ms", size = 46.dp, ringColor = AccentGoldBright, darkText = true)
                }
                Box(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 3.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF8DA699)).border(1.dp, Color(0xFFD6BA74), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("MIX", p.mix, 0f..1f, { onChange(p.copy(mix = it)) }, "${(p.mix * 100).toInt()}%", size = 46.dp, ringColor = AccentGoldBright, darkText = true)
                }
                Box(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 3.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF8DA699)).border(1.dp, Color(0xFFD6BA74), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("SIZE", p.depth, 0.1f..1f, { onChange(p.copy(depth = it)) }, "${(p.depth * 100).toInt()}%", size = 46.dp, ringColor = AccentGoldBright, darkText = true)
                }
            }

            // Bottom 3 Small Bronze Dials + Golden Shimmer Tail Wave
            Row(modifier = Modifier.fillMaxWidth().height(54.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LuxuryDialKnob("EARLY REF", earlyRef, 0f..1f, { earlyRef = it; onChange(p.copy(mass = it)) }, "${(earlyRef * 100).toInt()}%", size = 28.dp, ringColor = Color(0xFFB5802C), darkText = true)
                LuxuryDialKnob("DIFFUSION", diffusion, 0f..1f, { diffusion = it; onChange(p.copy(width = 0.4f + it * 1.1f)) }, "${(diffusion * 100).toInt()}%", size = 28.dp, ringColor = Color(0xFFB5802C), darkText = true)
                LuxuryDialKnob("DAMPING", p.damping, 0f..1f, { onChange(p.copy(damping = it)) }, "${(p.damping * 100).toInt()}%", size = 28.dp, ringColor = Color(0xFFB5802C), darkText = true)
                Canvas(modifier = Modifier.weight(1f).fillMaxHeight().padding(vertical = 4.dp)) {
                    val w = size.width
                    val h = size.height
                    val tail = Path()
                    for (i in 0..48) {
                        val t = i / 48f
                        val env = (sin(t * PI.toFloat()).pow(0.7f) * exp(-t * (2.6f - p.roomSize * 1.6f))) * 1.8f
                        val y = h - env.coerceIn(0f, 1f) * h * 0.85f
                        if (i == 0) tail.moveTo(0f, y) else tail.lineTo(t * w, y)
                        if (i % 2 == 0) drawLine(Color(0xFFFFE59E).copy(alpha = 0.45f), Offset(t * w, h), Offset(t * w, y), 1.3f)
                    }
                    drawPath(tail, Color(0xFFFFE8A3), style = Stroke(2.4f, cap = StrokeCap.Round))
                }
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "PRO REVERB", darkText = true, allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}

// =========================================================================
// 12. GRAND CONVOLVERB — Icy Crystal Sapphire Frost + IR Library
// =========================================================================
@Composable
fun GrandConvolverFaceplate(
    p: Reeverb2Params,
    outLevel: Float,
    onChange: (Reeverb2Params) -> Unit,
    modifier: Modifier = Modifier
) {
    var presetIdx by remember { mutableIntStateOf(0) }
    var irIdx by remember { mutableIntStateOf(0) } // 0=CATHEDRAL, 1=CAVE, 2=STUDIO, 3=TUNNEL
    var stretchOn by remember { mutableStateOf(false) }
    var reverseOn by remember { mutableStateOf(false) }
    val irs = listOf("CATHEDRAL" to "Real Cathedral.wav", "CAVE" to "Ice Cave.wav", "STUDIO" to "Studio A.wav", "TUNNEL" to "Deep Tunnel.wav")
    val presets = listOf(
        EmeraldPresetItem("Real Cathedral", "Vast • Ethereal"),
        EmeraldPresetItem("Cave Echo", "Dark • Ambient"),
        EmeraldPresetItem("Studio A", "Clean • Precise"),
        EmeraldPresetItem("Stone Hall", "Warm • Natural"),
        EmeraldPresetItem("Ice Chamber", "Crystal • Bright")
    )
    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "CONVOLVERB",
            brandSubtitle = "SPACE • DEPTH • DECAY",
            presets = presets,
            selectedPresetIndex = presetIdx,
            onSelectPreset = { idx ->
                presetIdx = idx
                irIdx = idx.coerceIn(0, 3)
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, decay = 0.72f, preDelayMs = 18f, wet = 0.35f)
                        1 -> p.copy(enabled = true, decay = 0.85f, preDelayMs = 36f, wet = 0.42f)
                        2 -> p.copy(enabled = true, decay = 0.38f, preDelayMs = 10f, wet = 0.24f)
                        3 -> p.copy(enabled = true, decay = 0.62f, preDelayMs = 24f, wet = 0.32f)
                        else -> p.copy(enabled = true, decay = 0.90f, preDelayMs = 28f, wet = 0.46f)
                    }
                )
            },
            modifier = Modifier.width(120.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandConvolverFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = false,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.linearGradient(listOf(Color(0xFFC9DFEC), Color(0xFF9AC0D8), Color(0xFFDCEBF5))))
                
                .border(1.3.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("GRAND CONVOLVERB", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF1A3A52))
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, activeBrush = Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFF0369A1))), darkPanel = false)
                }
                EmeraldHorizontalMeter(outLevel, "OUTPUT", darkText = true)
            }

            // 4 IR Library Cards with mini waveforms
            Row(modifier = Modifier.fillMaxWidth().height(64.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                irs.forEachIndexed { i, (label, _) ->
                    val active = i == irIdx
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.verticalGradient(if (active) listOf(Color(0xFFEAF7FF), Color(0xFFB5DCF5)) else listOf(Color(0xFFADC9DC), Color(0xFF8FB4CE))))
                            .border(if (active) 2.dp else 1.dp, if (active) Color(0xFF38BDF8) else Color(0xFF6B93B0), RoundedCornerShape(8.dp))
                            .clickable {
                                irIdx = i
                                onChange(p.copy(enabled = true, decay = listOf(0.72f, 0.86f, 0.38f, 0.78f)[i]))
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Canvas(modifier = Modifier.fillMaxWidth().height(26.dp)) {
                            val cy = size.height / 2f
                            for (k in 0 until 24) {
                                val t = k / 24f
                                val env = exp(-t * (1.8f + i * 0.4f)) * (0.4f + 0.6f * abs(sin(k * 1.3f + i)))
                                drawLine(if (active) Color(0xFF0284C7) else Color(0xFF285575), Offset(t * size.width, cy - env * cy), Offset(t * size.width, cy + env * cy), 1.6f)
                            }
                        }
                        Text(label, fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Bold, fontSize = 8.sp, color = Color(0xFF0E324D))
                    }
                }
            }

            // Center Ice IR Waveform Display
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF1A4366), Color(0xFF3A79A8), Color(0xFF153857))))
                    .border(1.2.dp, Color(0xFFD5EFFF), RoundedCornerShape(9.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("IR: ${irs[irIdx].second}", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("48 kHz • 24-bit • Stereo", fontSize = 6.5.sp, color = Color(0xFFCDE9FF))
                    }
                    Text("${String.format("%.1f", p.decay * 4f)}s", fontFamily = JetBrainsMonoFont, fontSize = 9.sp, color = Color(0xFFEAF7FF), fontWeight = FontWeight.Bold)
                }
                Canvas(modifier = Modifier.fillMaxSize().padding(top = 18.dp)) {
                    val cy = size.height / 2f
                    val count = 84
                    for (i in 0 until count) {
                        val t = i / count.toFloat()
                        val effectiveT = if (reverseOn) 1f - t else t
                        val env = exp(-effectiveT * (3.2f - p.decay * 1.6f)) * (0.35f + 0.65f * abs(sin(i * 1.6f)))
                        val bh = size.height * 0.44f * env
                        drawLine(Color(0xFFA9E4FF).copy(alpha = 0.85f), Offset(t * size.width, cy - bh), Offset(t * size.width, cy + bh), 1.4f)
                    }
                    drawLine(Color.White.copy(alpha = 0.9f), Offset(0f, cy), Offset(size.width, cy), 1.2f)
                }
            }

            // Bottom dials + LOAD IR / STRETCH / REVERSE
            Row(modifier = Modifier.fillMaxWidth().height(72.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xCCF0F7FC)).border(1.dp, Color(0xFF7CA7C7), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("LENGTH", p.decay, 0.1f..1f, { onChange(p.copy(decay = it)) }, "${String.format("%.1f", p.decay * 4f)}s", size = 38.dp, ringColor = Color(0xFF0284C7), darkText = true)
                }
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xCCF0F7FC)).border(1.dp, Color(0xFF7CA7C7), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("PRE-DELAY", p.preDelayMs, 0f..150f, { onChange(p.copy(preDelayMs = it)) }, "${p.preDelayMs.toInt()}ms", size = 38.dp, ringColor = Color(0xFF0284C7), darkText = true)
                }
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xCCF0F7FC)).border(1.dp, Color(0xFF7CA7C7), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("MIX", p.wet, 0f..1f, { onChange(p.copy(wet = it)) }, "${(p.wet * 100).toInt()}%", size = 38.dp, ringColor = Color(0xFF0284C7), darkText = true)
                }
                Column(
                    modifier = Modifier.weight(1.3f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xCCDCEBF5)).border(1.dp, Color(0xFF7CA7C7), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(20.dp).clip(RoundedCornerShape(5.dp)).background(Brush.horizontalGradient(listOf(Color(0xFF60A5FA), Color(0xFF2563EB)))).clickable { irIdx = (irIdx + 1) % irs.size },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("LOAD IR", fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("STRETCH", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1A3A52))
                        LuxuryMiniToggleSwitch(stretchOn, { stretchOn = it }, activeColor = Color(0xFF0284C7))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("REVERSE", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1A3A52))
                        LuxuryMiniToggleSwitch(reverseOn, { reverseOn = it }, activeColor = Color(0xFF0284C7))
                    }
                }
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "CONVOLVERB", darkText = true, allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}

// =========================================================================
// 13. GRAND HARMONIZER — Aurora Violet / Teal / Magenta 4-Voice Stage
// =========================================================================
@Composable
fun GrandHarmonizerLuxuryFaceplate(
    p: GrandHarmonizerParams,
    outLevel: Float,
    onChange: (GrandHarmonizerParams) -> Unit,
    onAutoDetectKey: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var presetIdx by remember { mutableIntStateOf(0) }
    var optIdx by remember { mutableIntStateOf(0) }
    val presets = listOf(
        EmeraldPresetItem("Gospel Choir", "Rich • Wide"),
        EmeraldPresetItem("Bongo Harmony", "Warm • Rhythmic"),
        EmeraldPresetItem("Trap Octave", "Dark • Punchy"),
        EmeraldPresetItem("Vocal Unison", "Clean • Tight"),
        EmeraldPresetItem("Dream 4-Voice", "Lush • Stereo")
    )
    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "HARMONIZER",
            brandSubtitle = "HARMONY • VOICES • DEPTH",
            presets = presets,
            selectedPresetIndex = presetIdx,
            onSelectPreset = { idx ->
                presetIdx = idx
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, voice1Semi = 4, voice2Semi = 7, voice3Semi = -12, voice4Semi = 12, mix = 0.45f)
                        1 -> p.copy(enabled = true, voice1Semi = 3, voice2Semi = 7, voice3Semi = 0, voice4Semi = 12, mix = 0.40f)
                        2 -> p.copy(enabled = true, voice1Semi = -12, voice2Semi = 12, voice3Semi = -12, voice4Semi = 0, mix = 0.36f)
                        3 -> p.copy(enabled = true, voice1Semi = 0, voice2Semi = 0, voice3Semi = 0, voice4Semi = 0, spread = 0.85f, mix = 0.38f)
                        else -> p.copy(enabled = true, voice1Semi = 4, voice2Semi = 7, voice3Semi = 12, voice4Semi = -12, mix = 0.56f)
                    }
                )
            },
            modifier = Modifier.width(120.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandHarmonizerLuxuryFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = false,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.linearGradient(listOf(Color(0xFF140D33), Color(0xFF0A243E), Color(0xFF280D3E))))
                
                .border(1.3.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("GRAND HARMONIZER", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AccentGoldBright)
                    LuxuryGoldButton(text = "AUTO KEY", onClick = onAutoDetectKey, height = 22.dp, fontSize = 8)
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, activeBrush = Brush.horizontalGradient(listOf(Color(0xFF34D399), Color(0xFF8B5CF6))))
                }
                EmeraldHorizontalMeter(outLevel, "OUTPUT")
            }

            // Aurora Sky Stage: Singer emitting 4 rainbow harmonic ribbons -> 4 voices
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF170B3A), Color(0xFF0C2E4F), Color(0xFF2A0C42))))
                    .border(1.dp, AccentAmberSoft.copy(alpha = 0.75f), RoundedCornerShape(9.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    val w = size.width
                    val h = size.height
                    // Aurora glows
                    drawCircle(Brush.radialGradient(listOf(Color(0xFF22D3EE).copy(alpha = 0.28f), Color.Transparent), center = Offset(w * 0.5f, h * 0.28f), radius = w * 0.38f), w * 0.38f, Offset(w * 0.5f, h * 0.28f))
                    drawCircle(Brush.radialGradient(listOf(Color(0xFFA855F7).copy(alpha = 0.26f), Color.Transparent), center = Offset(w * 0.22f, h * 0.35f), radius = w * 0.32f), w * 0.32f, Offset(w * 0.22f, h * 0.35f))
                    // Lead singer silhouette & mic
                    val sx = w * 0.16f
                    drawCircle(Color(0xFF06040F), 10.dp.toPx(), Offset(sx, h * 0.42f))
                    drawOval(Color(0xFF06040F), Offset(sx - 12.dp.toPx(), h * 0.50f), Size(24.dp.toPx(), h * 0.48f))
                    drawLine(Color(0xFFCBD5E1), Offset(sx + 18.dp.toPx(), h * 0.46f), Offset(sx + 18.dp.toPx(), h * 0.95f), 2f)
                    // 4 Rainbow Harmonic Ribbons fanning to 4 voices
                    val ribbonCols = listOf(Color(0xFF34D399), Color(0xFF38BDF8), Color(0xFFA855F7), Color(0xFFF472B6))
                    ribbonCols.forEachIndexed { idx, col ->
                        val targetY = h * (0.18f + idx * 0.22f)
                        val startOffset = Offset(sx + 20.dp.toPx(), h * 0.46f)
                        val endOffset = Offset(w * 0.88f, targetY)
                        val rib = Path().apply {
                            moveTo(startOffset.x, startOffset.y)
                            cubicTo(w * 0.45f, h * (0.36f + (idx - 1.5f) * 0.18f), w * 0.65f, targetY + (if (idx % 2 == 0) -14f else 14f), endOffset.x, endOffset.y)
                        }
                        drawPath(rib, col.copy(alpha = 0.35f), style = Stroke(7f))
                        drawPath(rib, col, style = Stroke(2.4f, cap = StrokeCap.Round))
                        drawCircle(col, 5.dp.toPx(), endOffset)
                    }
                }
                Column(
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = 10.dp, top = 8.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("1", "2", "3", "4").forEachIndexed { i, n ->
                        val cols = listOf(Color(0xFF34D399), Color(0xFF38BDF8), Color(0xFFA855F7), Color(0xFFF472B6))
                        Text(n, fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = cols[i])
                    }
                }
            }

            // Bottom Cream/Gold Control Bar + Harmony Options
            Row(modifier = Modifier.fillMaxWidth().height(76.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(0.95f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xFFF6EFE0)).border(1.dp, Color(0xFFCFA86B), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("MIX", p.mix, 0f..1f, { onChange(p.copy(mix = it)) }, "${(p.mix * 100).toInt()}%", size = 38.dp, ringColor = Color(0xFF8B5CF6), darkText = true)
                }
                Box(Modifier.weight(0.95f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xFFF6EFE0)).border(1.dp, Color(0xFFCFA86B), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("HARMONY", p.spread, 0f..1f, { onChange(p.copy(spread = it)) }, "${(p.spread * 100).toInt()}%", size = 38.dp, ringColor = Color(0xFF8B5CF6), darkText = true)
                }
                Box(Modifier.weight(0.95f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xFFF6EFE0)).border(1.dp, Color(0xFFCFA86B), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("DETUNE", p.formantShift, 0f..1f, { onChange(p.copy(formantShift = it)) }, "${(p.formantShift * 35).toInt()} cents", size = 38.dp, ringColor = Color(0xFFC98A28), darkText = true)
                }
                Box(Modifier.weight(0.95f).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xFFF6EFE0)).border(1.dp, Color(0xFF9F7AEA), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    LuxuryDialKnob("GENDER", p.formantShift, 0f..1f, { onChange(p.copy(formantShift = it)) }, "${(p.formantShift * 100).toInt()}%", size = 38.dp, ringColor = Color(0xFFA855F7), darkText = true)
                }
                LuxuryModePillGroup(
                    title = "HARMONY OPTIONS",
                    options = listOf("UNISON", "OCT UP", "OCT DN", "3RD", "5TH"),
                    selectedIndex = optIdx,
                    onSelect = { i ->
                        optIdx = i
                        onChange(
                            when (i) {
                                0 -> p.copy(enabled = true, voice1Semi = 0, voice2Semi = 0, voice3Semi = 0, voice4Semi = 0)
                                1 -> p.copy(enabled = true, voice1Semi = 12, voice2Semi = 12, voice3Semi = 0, voice4Semi = 0)
                                2 -> p.copy(enabled = true, voice1Semi = -12, voice2Semi = -12, voice3Semi = 0, voice4Semi = 0)
                                3 -> p.copy(enabled = true, voice1Semi = 4, voice2Semi = 4, voice3Semi = -8, voice4Semi = 16)
                                else -> p.copy(enabled = true, voice1Semi = 7, voice2Semi = 7, voice3Semi = -5, voice4Semi = 12)
                            }
                        )
                    },
                    activeBrush = Brush.horizontalGradient(listOf(Color(0xFF2DD4BF), Color(0xFF0891B2))),
                    activeTextColor = Color.White,
                    darkPanel = true,
                    modifier = Modifier.weight(2.2f).fillMaxHeight()
                )
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "HARMONIZER", darkText = false, allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}

// =========================================================================
// 14. GRAND UNDER WATER — Deep Oceanic Teal Rays & Bubbles
// =========================================================================
@Composable
fun GrandUnderwaterFaceplate(
    p: UnderwaterParams,
    outLevel: Float,
    onChange: (UnderwaterParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var presetIdx by remember { mutableIntStateOf(0) }
    var modeIdx by remember { mutableIntStateOf(0) }
    var autoGain by remember { mutableStateOf(true) }
    val presets = listOf(
        EmeraldPresetItem("Deep Ocean", "Dark • Wide • Submerged"),
        EmeraldPresetItem("Pool Dream", "Soft • Floating • Calm"),
        EmeraldPresetItem("Bongo Dive", "Warm • Bubbling • Deep"),
        EmeraldPresetItem("Trap Submerged", "Heavy • Muffled • Low"),
        EmeraldPresetItem("Lagoon Mist", "Light • Airy • Wet")
    )
    val aqua = Color(0xFF3CE6FF)

    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "UNDER WATER",
            brandSubtitle = "DEEP • DRENCHED • DRIFT",
            presets = presets,
            selectedPresetIndex = presetIdx,
            onSelectPreset = { idx ->
                presetIdx = idx
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, cutoffHz = 520f, resonance = 0.45f, wobble = 0.35f)
                        1 -> p.copy(enabled = true, cutoffHz = 820f, resonance = 0.30f, wobble = 0.42f)
                        2 -> p.copy(enabled = true, cutoffHz = 680f, resonance = 0.50f, wobble = 0.30f)
                        3 -> p.copy(enabled = true, cutoffHz = 360f, resonance = 0.65f, wobble = 0.25f)
                        else -> p.copy(enabled = true, cutoffHz = 1150f, resonance = 0.25f, wobble = 0.50f)
                    }
                )
            },
            modifier = Modifier.width(120.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandUnderwaterFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = false,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.verticalGradient(listOf(Color(0xFF0A4D68), Color(0xFF062C42), Color(0xFF0B4961))))
                
                .border(1.3.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("GRAND UNDER WATER", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AccentGoldBright)
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, activeBrush = Brush.horizontalGradient(listOf(aqua, Color(0xFF0284C7))))
                }
                EmeraldHorizontalMeter(outLevel, "OUTPUT")
            }

            // Underwater rays, bubbles & muffled wave stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF1F7FA3), Color(0xFF093B54), Color(0xFF041F2E))))
                    .border(1.dp, aqua.copy(alpha = 0.65f), RoundedCornerShape(9.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                    val w = size.width
                    val h = size.height
                    val cy = h * 0.54f
                    // Sun rays streaming down from surface
                    for (r in 0..4) {
                        val ray = Path().apply {
                            moveTo(w * (0.35f + r * 0.08f), 0f)
                            lineTo(w * (0.20f + r * 0.14f), h)
                            lineTo(w * (0.30f + r * 0.14f), h)
                            lineTo(w * (0.42f + r * 0.08f), 0f)
                            close()
                        }
                        drawPath(ray, Color(0xFFB3F2FF).copy(alpha = 0.12f))
                    }
                    // Bubbles
                    listOf(0.08f to 0.28f, 0.14f to 0.68f, 0.88f to 0.25f, 0.93f to 0.55f, 0.80f to 0.78f).forEachIndexed { idx, (fx, fy) ->
                        val br = (6f + (idx % 3) * 4f).dp.toPx()
                        drawCircle(Color(0xFFCFF8FF).copy(alpha = 0.26f), br, Offset(fx * w, fy * h), style = Stroke(1.5f))
                    }
                    // Glowing wavy submerged signal
                    val wave = Path()
                    for (i in 0..64) {
                        val t = i / 64f
                        val x = t * w
                        val y = cy - h * (0.14f + 0.08f * p.resonance) * sin(t * PI * (6.0 + p.wobble * 6.0)).toFloat() * sin(t * PI).toFloat()
                        if (i == 0) wave.moveTo(x, y) else wave.lineTo(x, y)
                    }
                    drawPath(wave, aqua.copy(alpha = 0.36f), style = Stroke(8f))
                    drawPath(wave, Color(0xFFD6FAFF), style = Stroke(2.4f, cap = StrokeCap.Round))
                }
                Row(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 5.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Text("BEFORE", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFFBFEFFF))
                    Text("AFTER", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }

            // Bottom pearlescent aquatic controls
            Row(modifier = Modifier.fillMaxWidth().height(80.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                LuxuryDialKnob("DEPTH", p.mix, 0f..1f, { onChange(p.copy(mix = it)) }, "${(p.mix * 100).toInt()}%", size = 38.dp, ringColor = Color(0xFF0E7490), darkText = true, modifier = Modifier.weight(0.95f).clip(RoundedCornerShape(8.dp)).background(Color(0xE0E5F5FA)).border(0.9.dp, Color(0xFF7EC5D8), RoundedCornerShape(8.dp)).padding(vertical = 4.dp))
                LuxuryDialKnob("MUFFLE", 1f - ((p.cutoffHz - 180f) / 2820f).coerceIn(0f, 1f), 0f..1f, { m -> onChange(p.copy(cutoffHz = 180f + (1f - m) * 2820f)) }, "${((1f - ((p.cutoffHz - 180f) / 2820f).coerceIn(0f, 1f)) * 100).toInt()}%", size = 38.dp, ringColor = Color(0xFF0E7490), darkText = true, modifier = Modifier.weight(0.95f).clip(RoundedCornerShape(8.dp)).background(Color(0xE0E5F5FA)).border(0.9.dp, Color(0xFF7EC5D8), RoundedCornerShape(8.dp)).padding(vertical = 4.dp))
                LuxuryDialKnob("BUBBLES", p.resonance, 0f..1f, { onChange(p.copy(resonance = it)) }, "${(p.resonance * 100).toInt()}%", size = 38.dp, ringColor = Color(0xFF0E7490), darkText = true, modifier = Modifier.weight(0.95f).clip(RoundedCornerShape(8.dp)).background(Color(0xE0E5F5FA)).border(0.9.dp, Color(0xFF7EC5D8), RoundedCornerShape(8.dp)).padding(vertical = 4.dp))
                Column(
                    modifier = Modifier.width(68.dp).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xFF0D4D66)).border(1.dp, aqua.copy(alpha = 0.7f), RoundedCornerShape(8.dp)).padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("LOW PASS", fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("${p.cutoffHz.toInt()}Hz", fontFamily = JetBrainsMonoFont, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = aqua)
                    Canvas(modifier = Modifier.fillMaxWidth().height(26.dp)) {
                        val lp = Path().apply {
                            moveTo(0f, size.height * 0.25f)
                            lineTo(size.width * 0.45f, size.height * 0.25f)
                            cubicTo(size.width * 0.65f, size.height * 0.25f, size.width * 0.75f, size.height * 0.9f, size.width, size.height)
                        }
                        drawPath(lp, aqua, style = Stroke(2f))
                    }
                }
                LuxuryVerticalMeterSlider("WOBBLE", p.wobble, 0f..1f, { onChange(p.copy(wobble = it)) }, accentColor = aqua, darkText = true, meterLevel = outLevel)
                Column(modifier = Modifier.weight(1.6f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("AUTO GAIN", fontSize = 6.8.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        LuxuryMiniToggleSwitch(autoGain, { autoGain = it }, activeColor = aqua)
                    }
                    LuxuryModePillGroup("MODE", listOf("VOCAL", "INSTRUMENT", "MASTER"), modeIdx, { modeIdx = it }, activeBrush = Brush.horizontalGradient(listOf(aqua, Color(0xFF0284C7))), activeTextColor = Color(0xFF032333), darkPanel = true)
                }
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "UNDER WATER", darkText = false, allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}

// =========================================================================
// 15. GRAND PHASER — Cosmic Liquid Silver-Blue Vortex Swirl
// =========================================================================
@Composable
fun GrandPhaserFaceplate(
    p: PhaserParams,
    outLevel: Float,
    onChange: (PhaserParams) -> Unit,
    modifier: Modifier = Modifier
) {
    var presetIdx by remember { mutableIntStateOf(0) }
    var stagesIdx by remember { mutableIntStateOf(1) } // 0=4, 1=8, 2=12
    var syncOn by remember { mutableStateOf(true) }
    var modeIdx by remember { mutableIntStateOf(0) }
    val blue = Color(0xFF4CC9FF)

    val presets = listOf(
        EmeraldPresetItem("Space Swirl", "Wide • Cosmic • Motion"),
        EmeraldPresetItem("Bongo Spin", "Funky • Circular • Groove"),
        EmeraldPresetItem("Gospel Sweep", "Lifting • Wide • Flowing"),
        EmeraldPresetItem("Trap Phase", "Sharp • Dark • Moving"),
        EmeraldPresetItem("Silky Drift", "Gentle • Liquid")
    )
    Row(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        EmeraldPluginSidebar(
            brandTitle = "PHASER",
            brandSubtitle = "SWEEP • SWIRL • SHINE",
            presets = presets,
            selectedPresetIndex = presetIdx,
            onSelectPreset = { idx ->
                presetIdx = idx
                onChange(
                    when (idx) {
                        0 -> p.copy(enabled = true, rateHz = 0.6f, depth = 0.70f, feedback = 0.45f)
                        1 -> p.copy(enabled = true, rateHz = 1.4f, depth = 0.60f, feedback = 0.55f)
                        2 -> p.copy(enabled = true, rateHz = 0.35f, depth = 0.78f, feedback = 0.38f)
                        3 -> p.copy(enabled = true, rateHz = 2.2f, depth = 0.85f, feedback = 0.72f)
                        else -> p.copy(enabled = true, rateHz = 0.25f, depth = 0.48f, feedback = 0.28f)
                    }
                )
            },
            modifier = Modifier.width(120.dp)
        )
        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandPhaserFaceplate"),
            outLevel = outLevel,
            enabled = p.enabled, onToggleEnabled = { onChange(p.copy(enabled = !p.enabled)) }, showBottomStrip = false,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Brush.radialGradient(listOf(Color(0xFF23527A), Color(0xFF0A1F33)), radius = 780f))
                
                .border(1.3.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("GRAND PHASER", fontFamily = PlayfairDisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AccentGoldBright)
                    LuxuryTogglePill(if (p.enabled) "ON" else "BYPASS", p.enabled, { onChange(p.copy(enabled = !p.enabled)) }, activeBrush = Brush.horizontalGradient(listOf(blue, Color(0xFF0284C7))))
                }
                EmeraldHorizontalMeter(outLevel, "OUTPUT")
            }

            // Liquid Silver & Electric Blue Vortex Swirl Art
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Brush.radialGradient(listOf(Color(0xFFCDE9F8), Color(0xFF1D6299), Color(0xFF0B243D)), radius = 620f))
                    .border(1.dp, Color(0xFFC9ECFF), RoundedCornerShape(9.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.56f
                    val cy = size.height * 0.5f
                    val maxR = size.minDimension * 0.85f
                    // Swirling concentric silver-blue spiral arms
                    for (arm in 0..5) {
                        val sp = Path()
                        val baseA = arm * (PI / 3.0)
                        for (s in 0..38) {
                            val t = s / 38f
                            val r = t * maxR * 1.1f
                            val a = baseA + t * (3.2 + p.depth * 2.0)
                            val x = cx + cos(a).toFloat() * r * 1.35f
                            val y = cy + sin(a).toFloat() * r * 0.72f
                            if (s == 0) sp.moveTo(x, y) else sp.lineTo(x, y)
                        }
                        drawPath(sp, if (arm % 2 == 0) blue.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.55f), style = Stroke(4.5f - (arm % 2) * 1.5f, cap = StrokeCap.Round))
                    }
                    // Luminous energy wave cutting through vortex
                    val wave = Path()
                    for (i in 0..64) {
                        val t = i / 64f
                        val x = t * size.width
                        val y = cy - size.height * 0.16f * sin(t * PI * (3.0 + p.rateHz * 2.0)).toFloat()
                        if (i == 0) wave.moveTo(x, y) else wave.lineTo(x, y)
                    }
                    drawPath(wave, blue.copy(alpha = 0.4f), style = Stroke(7f))
                    drawPath(wave, Color.White, style = Stroke(2.2f))
                    drawCircle(Brush.radialGradient(listOf(Color.White, blue.copy(alpha = 0.6f), Color.Transparent), center = Offset(cx, cy), radius = 32.dp.toPx()), 32.dp.toPx(), Offset(cx, cy))
                }
            }

            // Bottom Frosted Controls + STAGES 4/8/12 + SYNC + MODE
            Row(modifier = Modifier.fillMaxWidth().height(80.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                LuxuryDialKnob("RATE", p.rateHz, 0.05f..5f, { onChange(p.copy(rateHz = it)) }, "${String.format("%.1f", p.rateHz)}Hz", size = 38.dp, ringColor = Color(0xFF0284C7), darkText = true, modifier = Modifier.weight(0.95f).clip(RoundedCornerShape(8.dp)).background(Color(0xE0EDF7FC)).border(0.9.dp, Color(0xFF88C8EA), RoundedCornerShape(8.dp)).padding(vertical = 4.dp))
                LuxuryDialKnob("DEPTH", p.depth, 0f..1f, { onChange(p.copy(depth = it)) }, "${(p.depth * 100).toInt()}%", size = 38.dp, ringColor = Color(0xFF0284C7), darkText = true, modifier = Modifier.weight(0.95f).clip(RoundedCornerShape(8.dp)).background(Color(0xE0EDF7FC)).border(0.9.dp, Color(0xFF88C8EA), RoundedCornerShape(8.dp)).padding(vertical = 4.dp))
                LuxuryDialKnob("FEEDBACK", p.feedback, 0f..0.92f, { onChange(p.copy(feedback = it)) }, "${(p.feedback * 100).toInt()}%", size = 38.dp, ringColor = Color(0xFF0284C7), darkText = true, modifier = Modifier.weight(0.95f).clip(RoundedCornerShape(8.dp)).background(Color(0xE0EDF7FC)).border(0.9.dp, Color(0xFF88C8EA), RoundedCornerShape(8.dp)).padding(vertical = 4.dp))
                Column(
                    modifier = Modifier.width(62.dp).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xFF0B3552)).border(1.dp, blue.copy(alpha = 0.7f), RoundedCornerShape(8.dp)).padding(3.dp),
                    verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("STAGES", fontSize = 6.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    listOf("4", "8", "12").forEachIndexed { idx, s ->
                        val active = idx == stagesIdx
                        Box(
                            modifier = Modifier.fillMaxWidth().height(18.dp).clip(RoundedCornerShape(4.dp)).background(if (active) blue else Color(0xFF13486B)).clickable {
                                stagesIdx = idx
                                onChange(p.copy(mix = listOf(0.32f, 0.48f, 0.65f)[idx]))
                            },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(s, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = if (active) Color(0xFF032333) else Color.White)
                        }
                    }
                }
                LuxuryVerticalMeterSlider("SYNC", p.mix, 0f..1f, { onChange(p.copy(mix = it)) }, accentColor = blue, darkText = true, meterLevel = outLevel)
                Column(modifier = Modifier.weight(1.6f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("SYNC", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        LuxuryMiniToggleSwitch(syncOn, { syncOn = it }, activeColor = blue)
                    }
                    LuxuryModePillGroup("MODE", listOf("VOCAL", "INSTRUMENT", "MASTER"), modeIdx, { modeIdx = it }, activeBrush = Brush.horizontalGradient(listOf(blue, Color(0xFF0284C7))), activeTextColor = Color(0xFF032333), darkPanel = true)
                }
            }

            LuxuryBatch2FooterBar(outLevel = outLevel, brandTag = "GRAND PHASER", darkText = false, allActive = p.enabled, onToggleBypassAll = { onChange(p.copy(enabled = !p.enabled)) })
        }
        }
    }
}
