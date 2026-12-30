package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.audio.*
import com.example.ui.components.PedalZoomKnobDialog
import kotlin.math.roundToInt

// ============================================================================
// Iconic Brushed Vintage Analog Space & Modulation Racks
// (Burgundy Reverb, Antique Copper Delay, Cobalt Chorus)
// ============================================================================

@Composable
fun VintageBurgundyReverbRack(
    title: String,
    enabled: Boolean,
    trackName: String,
    preDelayMs: Float,
    roomSize: Float,
    decay: Float,
    damping: Float,
    width: Float,
    mix: Float,
    peakLevel: Float,
    onToggleEnabled: () -> Unit,
    onPreDelay: (Float) -> Unit,
    onSize: (Float) -> Unit,
    onDecay: (Float) -> Unit,
    onDamping: (Float) -> Unit,
    onWidth: (Float) -> Unit,
    onMix: (Float) -> Unit
) {
    var zoomSpec by remember { mutableStateOf<VintageKnobSpec?>(null) }
    val accent = Color(0xFFFF66B2)

    val preSpec = VintageKnobSpec("PRE-DLY", "${preDelayMs.roundToInt()} ms", (preDelayMs / 150f).coerceIn(0f, 1f), 0.2f) { onPreDelay((it * 150f).coerceIn(0f, 150f)) }
    val sizeSpec = VintageKnobSpec("SIZE", "${(roomSize * 100).roundToInt()}%", roomSize.coerceIn(0f, 1f), 0.65f) { onSize(it) }
    val decaySpec = VintageKnobSpec("DECAY", "${(decay * 100).roundToInt()}%", decay.coerceIn(0f, 1f), 0.7f) { onDecay(it) }
    val dampSpec = VintageKnobSpec("DAMP", "${(damping * 100).roundToInt()}%", damping.coerceIn(0f, 1f), 0.35f) { onDamping(it) }
    val widthSpec = VintageKnobSpec("WIDTH", "${(width * 100).roundToInt()}%", (width / 1.8f).coerceIn(0f, 1f), 0.65f) { onWidth((it * 1.8f).coerceIn(0f, 1.8f)) }
    val mixSpec = VintageKnobSpec("MIX", "${(mix * 100).roundToInt()}%", mix.coerceIn(0f, 1f), 0.42f) { onMix(it) }

    Column(Modifier.fillMaxSize()) {
        VintageTopHeaderBar(
            title = title,
            trackName = trackName,
            accentColor = accent,
            enabled = enabled,
            presets = listOf(
                PedalPresetEntry("Vocal Hall") { onPreDelay(35f); onSize(0.82f); onDecay(0.80f); onDamping(0.35f); onWidth(1.35f); onMix(0.40f) },
                PedalPresetEntry("Bongo Plate") { onPreDelay(22f); onSize(0.68f); onDecay(0.62f); onDamping(0.42f); onWidth(1.25f); onMix(0.32f) },
                PedalPresetEntry("Huge Cathedral") { onPreDelay(55f); onSize(0.96f); onDecay(0.92f); onDamping(0.28f); onWidth(1.55f); onMix(0.55f) },
                PedalPresetEntry("Tight Room") { onPreDelay(10f); onSize(0.35f); onDecay(0.38f); onDamping(0.55f); onWidth(1.0f); onMix(0.24f) }
            ),
            onToggleEnabled = onToggleEnabled
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            BrushedMetalBackground(topColor = Color(0xFF7D2E5D), midColor = Color(0xFF561D3E), bottomColor = Color(0xFF2B0B1E))
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxHeight()) {
                    VintageFlutedKnob(preSpec, 56.dp, Color(0xFF9C2569), Color(0xFFFFD6EC)) { zoomSpec = preSpec }
                    VintageFlutedKnob(dampSpec, 56.dp, Color(0xFF9C2569), Color(0xFFFFD6EC)) { zoomSpec = dampSpec }
                }
                VintageRedRockerSwitch("POWER", enabled, "rev_power_switch", onToggleEnabled)

                // Hero central backlit amber VU meter + Decay chicken-head dial
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    VintageBlackDial(decaySpec, 90.dp, ridgeBar = true) { zoomSpec = decaySpec }
                    VintageAnalogVuMeter(
                        level = (peakLevel * (0.45f + mix * 0.75f)).coerceIn(0f, 1f),
                        round = true,
                        modifier = Modifier.size(118.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(172.dp).fillMaxHeight()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        VintageFlutedKnob(sizeSpec, 54.dp, Color(0xFF9C2569), Color(0xFFFFD6EC)) { zoomSpec = sizeSpec }
                        VintageFlutedKnob(widthSpec, 54.dp, Color(0xFF9C2569), Color(0xFFFFD6EC)) { zoomSpec = widthSpec }
                        VintageFlutedKnob(mixSpec, 54.dp, Color(0xFFB52B7A), Color(0xFFFFD6EC)) { zoomSpec = mixSpec }
                    }
                    VintageDiamondMeshGrille(modifier = Modifier.fillMaxWidth().height(38.dp))
                }
            }
        }
        VintageBottomBar(enabled, accent, peakLevel, mix, true, onMix, onToggleEnabled)
    }

    zoomSpec?.let { spec ->
        PedalZoomKnobDialog(
            label = spec.label,
            valueText = spec.valueText,
            norm = spec.norm,
            defaultNorm = spec.defaultNorm,
            accentColor = accent,
            onNormChange = { n ->
                spec.onNormChange(n)
                zoomSpec = spec.copy(norm = n)
            },
            onDismiss = { zoomSpec = null }
        )
    }
}

@Composable
fun VintageCopperDelayRack(
    title: String,
    enabled: Boolean,
    trackName: String,
    timeLMs: Float,
    timeRMs: Float,
    feedback: Float,
    tone: Float,
    pingPong: Boolean,
    mix: Float,
    peakLevel: Float,
    onToggleEnabled: () -> Unit,
    onTimeL: (Float) -> Unit,
    onTimeR: (Float) -> Unit,
    onFeedback: (Float) -> Unit,
    onTone: (Float) -> Unit,
    onTogglePingPong: () -> Unit,
    onMix: (Float) -> Unit
) {
    var zoomSpec by remember { mutableStateOf<VintageKnobSpec?>(null) }
    val accent = Color(0xFFFFA84D)

    val tLSpec = VintageKnobSpec("TIME L", "${timeLMs.roundToInt()} ms", ((timeLMs - 40f) / 1160f).coerceIn(0f, 1f), 0.29f) { onTimeL((40f + it * 1160f).coerceIn(40f, 1200f)) }
    val tRSpec = VintageKnobSpec("TIME R", "${timeRMs.roundToInt()} ms", ((timeRMs - 40f) / 1160f).coerceIn(0f, 1f), 0.39f) { onTimeR((40f + it * 1160f).coerceIn(40f, 1200f)) }
    val fbSpec = VintageKnobSpec("FDBK", "${(feedback * 100).roundToInt()}%", (feedback / 0.88f).coerceIn(0f, 1f), 0.55f) { onFeedback((it * 0.88f).coerceIn(0f, 0.88f)) }
    val toneSpec = VintageKnobSpec("TONE", "${(tone * 100).roundToInt()}%", tone.coerceIn(0f, 1f), 0.6f) { onTone(it) }
    val mixSpec = VintageKnobSpec("MIX", "${(mix * 100).roundToInt()}%", mix.coerceIn(0f, 1f), 0.36f) { onMix(it) }

    Column(Modifier.fillMaxSize()) {
        VintageTopHeaderBar(
            title = title,
            trackName = trackName,
            accentColor = accent,
            enabled = enabled,
            presets = listOf(
                PedalPresetEntry("Ping-Pong 1/4") { onTimeL(375f); onTimeR(500f); onFeedback(0.48f); onTone(0.65f); onMix(0.34f) },
                PedalPresetEntry("Vocal Slapback") { onTimeL(110f); onTimeR(135f); onFeedback(0.24f); onTone(0.55f); onMix(0.28f) },
                PedalPresetEntry("Dub Throw") { onTimeL(450f); onTimeR(600f); onFeedback(0.72f); onTone(0.42f); onMix(0.45f) },
                PedalPresetEntry("Wide Echo") { onTimeL(280f); onTimeR(420f); onFeedback(0.55f); onTone(0.75f); onMix(0.36f) }
            ),
            onToggleEnabled = onToggleEnabled
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            BrushedMetalBackground(topColor = Color(0xFFA6602E), midColor = Color(0xFF75401C), bottomColor = Color(0xFF3A1C0A))
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(104.dp).fillMaxHeight()) {
                    VintageAnalogVuMeter(level = (peakLevel * (0.4f + mix * 0.8f)).coerceIn(0f, 1f), round = false, modifier = Modifier.width(96.dp).height(52.dp))
                    VintageLouverVent(modifier = Modifier.width(96.dp).height(34.dp))
                }
                VintageRedRockerSwitch("PING", pingPong, "delay_ping_switch", onTogglePingPong)
                VintageBlackDial(tLSpec, 80.dp, ridgeBar = true) { zoomSpec = tLSpec }
                VintageBlackDial(tRSpec, 80.dp, ridgeBar = true) { zoomSpec = tRSpec }
                Column(verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxHeight()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        VintageBlackDial(fbSpec, 56.dp) { zoomSpec = fbSpec }
                        VintageBlackDial(toneSpec, 56.dp) { zoomSpec = toneSpec }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        VintageFlutedKnob(mixSpec, 54.dp, Color(0xFFB55D22), Color(0xFFFFE1C2)) { zoomSpec = mixSpec }
                        VintageRedRockerSwitch("BYPASS", !enabled, "delay_bypass_switch", onToggleEnabled)
                    }
                }
            }
        }
        VintageBottomBar(enabled, accent, peakLevel, mix, true, onMix, onToggleEnabled)
    }

    zoomSpec?.let { spec ->
        PedalZoomKnobDialog(
            label = spec.label,
            valueText = spec.valueText,
            norm = spec.norm,
            defaultNorm = spec.defaultNorm,
            accentColor = accent,
            onNormChange = { n ->
                spec.onNormChange(n)
                zoomSpec = spec.copy(norm = n)
            },
            onDismiss = { zoomSpec = null }
        )
    }
}

@Composable
fun VintageCobaltChorusRack(
    title: String,
    enabled: Boolean,
    trackName: String,
    rateHz: Float,
    depth: Float,
    spread: Float? = null,
    mix: Float,
    peakLevel: Float,
    onToggleEnabled: () -> Unit,
    onRate: (Float) -> Unit,
    onDepth: (Float) -> Unit,
    onSpread: ((Float) -> Unit)? = null,
    onMix: (Float) -> Unit
) {
    var zoomSpec by remember { mutableStateOf<VintageKnobSpec?>(null) }
    var activePreset by remember { mutableIntStateOf(0) }
    val accent = Color(0xFF63B3FF)

    val rateSpec = VintageKnobSpec("RATE", String.format("%.2f Hz", rateHz), ((rateHz - 0.1f) / 4.9f).coerceIn(0f, 1f), 0.18f) { onRate((0.1f + it * 4.9f).coerceIn(0.1f, 5f)) }
    val depthSpec = VintageKnobSpec("DEPTH", "${(depth * 100).roundToInt()}%", depth.coerceIn(0f, 1f), 0.62f) { onDepth(it) }
    val spreadSpec = if (spread != null && onSpread != null) {
        VintageKnobSpec("SPREAD", "${(spread * 100).roundToInt()}%", spread.coerceIn(0f, 1f), 0.85f) { onSpread(it) }
    } else null
    val mixSpec = VintageKnobSpec("MIX", "${(mix * 100).roundToInt()}%", mix.coerceIn(0f, 1f), 0.45f) { onMix(it) }

    Column(Modifier.fillMaxSize()) {
        VintageTopHeaderBar(
            title = title,
            trackName = trackName,
            accentColor = accent,
            enabled = enabled,
            presets = listOf(
                PedalPresetEntry("Lush Stereo") { onRate(0.65f); onDepth(0.72f); onSpread?.invoke(0.9f); onMix(0.45f) },
                PedalPresetEntry("Slow Double") { onRate(0.32f); onDepth(0.55f); onSpread?.invoke(0.8f); onMix(0.38f) },
                PedalPresetEntry("Deep Ensemble") { onRate(1.25f); onDepth(0.92f); onSpread?.invoke(1.0f); onMix(0.58f) }
            ),
            onToggleEnabled = onToggleEnabled
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            BrushedMetalBackground(topColor = Color(0xFF33568A), midColor = Color(0xFF20395F), bottomColor = Color(0xFF0E1B2E))
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(126.dp).fillMaxHeight()) {
                    VintageAnalogVuMeter(level = (peakLevel * (0.45f + mix * 0.65f)).coerceIn(0f, 1f), round = false, modifier = Modifier.width(96.dp).height(52.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        VintageGoldPushButton("1", "SLOW", activePreset == 0) { activePreset = 0; onRate(0.35f); onDepth(0.55f); onMix(0.38f) }
                        VintageGoldPushButton("2", "LUSH", activePreset == 1) { activePreset = 1; onRate(0.75f); onDepth(0.78f); onMix(0.48f) }
                        VintageGoldPushButton("3", "DEEP", activePreset == 2) { activePreset = 2; onRate(1.4f); onDepth(0.95f); onMix(0.62f) }
                    }
                }
                VintageRedRockerSwitch("POWER", enabled, "chorus_power_switch", onToggleEnabled)
                VintageBlackDial(depthSpec, 88.dp, ridgeBar = true) { zoomSpec = depthSpec }
                VintageFlutedKnob(rateSpec, 66.dp, Color(0xFF2663B3), Color(0xFFD6ECFF)) { zoomSpec = rateSpec }
                if (spreadSpec != null) {
                    VintageFlutedKnob(spreadSpec, 62.dp, Color(0xFF2663B3), Color(0xFFD6ECFF)) { zoomSpec = spreadSpec }
                }
                VintageFlutedKnob(mixSpec, 66.dp, Color(0xFF1F7AE0), Color(0xFFD6ECFF)) { zoomSpec = mixSpec }
            }
        }
        VintageBottomBar(enabled, accent, peakLevel, mix, true, onMix, onToggleEnabled)
    }

    zoomSpec?.let { spec ->
        PedalZoomKnobDialog(
            label = spec.label,
            valueText = spec.valueText,
            norm = spec.norm,
            defaultNorm = spec.defaultNorm,
            accentColor = accent,
            onNormChange = { n ->
                spec.onNormChange(n)
                zoomSpec = spec.copy(norm = n)
            },
            onDismiss = { zoomSpec = null }
        )
    }
}
