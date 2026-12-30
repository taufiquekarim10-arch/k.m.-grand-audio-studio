package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.components.PedalZoomKnobDialog
import com.example.ui.theme.JetBrainsMonoFont
import kotlin.math.pow
import kotlin.math.roundToInt

// ============================================================================
// Brushed Vintage Analog Cleaning Racks:
// - Bronze De-Esser (sibilance control + amber VU + louvered vent)
// - Slate-Steel Noise Gate (live OPEN/CLOSED LED + diamond mesh grille)
// - Deep-Emerald Denoiser (noise-floor VU + hiss guard + louvered vent)
// All knobs support v3.5 tap-to-zoom via PedalZoomKnobDialog.
// ============================================================================

@Composable
fun VintageBronzeDeEsserRack(
    title: String,
    enabled: Boolean,
    trackName: String,
    thresholdDb: Float,
    freqHz: Float,
    amount: Float,
    smooth: Float? = null,
    peakLevel: Float,
    onToggleEnabled: () -> Unit,
    onThreshold: (Float) -> Unit,
    onFreq: (Float) -> Unit,
    onAmount: (Float) -> Unit,
    onSmooth: ((Float) -> Unit)? = null
) {
    var zoomSpec by remember { mutableStateOf<VintageKnobSpec?>(null) }
    val accent = Color(0xFFE6A45C)

    val freqSpec = VintageKnobSpec(
        "FREQ",
        if (freqHz >= 1000f) String.format("%.1fk", freqHz / 1000f) else "${freqHz.roundToInt()}Hz",
        ((freqHz - 3000f) / 7000f).coerceIn(0f, 1f),
        0.5f
    ) { onFreq((3000f + it * 7000f).coerceIn(3000f, 10000f)) }

    val threshSpec = VintageKnobSpec(
        "THRESH",
        String.format("%.1fdB", thresholdDb),
        ((thresholdDb + 45f) / 45f).coerceIn(0f, 1f),
        0.5f
    ) { onThreshold((-45f + it * 45f).coerceIn(-45f, 0f)) }

    val amountSpec = VintageKnobSpec(
        "AMOUNT",
        "${(amount * 100).roundToInt()}%",
        amount.coerceIn(0f, 1f),
        0.6f
    ) { onAmount(it.coerceIn(0f, 1f)) }

    val smoothSpec = if (smooth != null && onSmooth != null) {
        VintageKnobSpec("SMOOTH", "${(smooth * 100).roundToInt()}%", smooth.coerceIn(0f, 1f), 0.6f) {
            onSmooth(it.coerceIn(0f, 1f))
        }
    } else null

    val essMeter = if (enabled) (peakLevel * (0.35f + amount * 0.9f)).coerceIn(0f, 1f) else 0f

    Column(Modifier.fillMaxSize()) {
        VintageTopHeaderBar(
            title = title,
            trackName = trackName,
            accentColor = accent,
            enabled = enabled,
            presets = listOf(
                PedalPresetEntry("Soft Silk") { onFreq(6800f); onThreshold(-22f); onAmount(0.45f) },
                PedalPresetEntry("Crisp Vocal") { onFreq(6200f); onThreshold(-26f); onAmount(0.68f) },
                PedalPresetEntry("Sharp S-Cut") { onFreq(5500f); onThreshold(-30f); onAmount(0.85f) },
                PedalPresetEntry("Air Tamer") { onFreq(8200f); onThreshold(-24f); onAmount(0.60f) }
            ),
            onToggleEnabled = onToggleEnabled
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            BrushedMetalBackground(
                topColor = Color(0xFF9C693D),
                midColor = Color(0xFF694322),
                bottomColor = Color(0xFF36200E)
            )
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VintageRedRockerSwitch("POWER", enabled, "deesser_power_switch", onToggleEnabled)
                    VintageLouverVent(modifier = Modifier.width(96.dp).height(40.dp))
                }
                VintageFlutedKnob(freqSpec, 66.dp, Color(0xFF8E5522), Color(0xFFFFE5C7)) { zoomSpec = freqSpec }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VintageAnalogVuMeter(
                        level = essMeter,
                        round = true,
                        modifier = Modifier.size(102.dp)
                    )
                    Text(
                        text = if (enabled) "SIBILANCE ACTIVE" else "BYPASSED",
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (enabled) Color(0xFFFFD8A8) else Color(0xAAFFFFFF)
                    )
                }
                VintageFlutedKnob(threshSpec, 66.dp, Color(0xFF8E5522), Color(0xFFFFE5C7)) { zoomSpec = threshSpec }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VintageBlackDial(amountSpec, 56.dp, ridgeBar = true) { zoomSpec = amountSpec }
                    if (smoothSpec != null) {
                        VintageBlackDial(smoothSpec, 46.dp, ridgeBar = false) { zoomSpec = smoothSpec }
                    }
                }
            }
        }
        VintageBottomBar(enabled, accent, peakLevel, amount, true, onAmount, onToggleEnabled)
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
fun VintageSteelNoiseGateRack(
    title: String,
    enabled: Boolean,
    trackName: String,
    thresholdDb: Float,
    releaseMs: Float,
    thirdLabel: String,
    thirdText: String,
    thirdNorm: Float,
    onThirdChange: (Float) -> Unit,
    peakLevel: Float,
    onToggleEnabled: () -> Unit,
    onThreshold: (Float) -> Unit,
    onRelease: (Float) -> Unit
) {
    var zoomSpec by remember { mutableStateOf<VintageKnobSpec?>(null) }
    val accent = Color(0xFF7FD1AE)

    val threshLin = 10.0.pow(thresholdDb / 20.0).toFloat().coerceIn(0f, 1f)
    val gateOpen = enabled && peakLevel >= threshLin * 0.85f

    val threshSpec = VintageKnobSpec(
        "THRESH",
        String.format("%.0fdB", thresholdDb),
        ((thresholdDb + 72f) / 60f).coerceIn(0f, 1f),
        0.5f
    ) { onThreshold((-72f + it * 60f).coerceIn(-72f, -12f)) }

    val relSpec = VintageKnobSpec(
        "RELEASE",
        "${releaseMs.roundToInt()}ms",
        ((releaseMs - 15f) / 485f).coerceIn(0f, 1f),
        0.3f
    ) { onRelease((15f + it * 485f).coerceIn(15f, 500f)) }

    val thirdSpec = VintageKnobSpec(thirdLabel, thirdText, thirdNorm.coerceIn(0f, 1f), 0.3f) {
        onThirdChange(it.coerceIn(0f, 1f))
    }

    Column(Modifier.fillMaxSize()) {
        VintageTopHeaderBar(
            title = title,
            trackName = trackName,
            accentColor = accent,
            enabled = enabled,
            presets = listOf(
                PedalPresetEntry("Light Room") { onThreshold(-48f); onRelease(220f); onThirdChange(0.35f) },
                PedalPresetEntry("Vocal Booth") { onThreshold(-40f); onRelease(150f); onThirdChange(0.28f) },
                PedalPresetEntry("Tight Rap") { onThreshold(-34f); onRelease(95f); onThirdChange(0.20f) },
                PedalPresetEntry("Noise Cut") { onThreshold(-28f); onRelease(120f); onThirdChange(0.45f) }
            ),
            onToggleEnabled = onToggleEnabled
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            BrushedMetalBackground(
                topColor = Color(0xFF5D6A75),
                midColor = Color(0xFF39434C),
                bottomColor = Color(0xFF1D2328)
            )
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VintageRedRockerSwitch("POWER", enabled, "gate_power_switch", onToggleEnabled)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF13181D))
                            .border(1.dp, Color(0xFF536370), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        val ledColor = when {
                            !enabled -> Color(0xFF424A52)
                            gateOpen -> Color(0xFF35E08F)
                            else -> Color(0xFFE85252)
                        }
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .shadow(if (enabled) 5.dp else 0.dp, CircleShape, ambientColor = ledColor, spotColor = ledColor)
                                .clip(CircleShape)
                                .background(ledColor)
                        )
                        Text(
                            text = when {
                                !enabled -> "OFF"
                                gateOpen -> "OPEN"
                                else -> "GATE"
                            },
                            fontFamily = JetBrainsMonoFont,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (enabled) Color.White else Color(0xFF7D8A96)
                        )
                    }
                }
                VintageFlutedKnob(threshSpec, 68.dp, Color(0xFF356B57), Color(0xFFD5F5E7)) { zoomSpec = threshSpec }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VintageDiamondMeshGrille(modifier = Modifier.width(126.dp).height(58.dp))
                    Text(
                        text = if (gateOpen) "SIGNAL PASSING" else "SILENCING NOISE",
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (gateOpen) Color(0xFF8EF0C0) else Color(0xFFB5C1CC)
                    )
                }
                VintageFlutedKnob(relSpec, 66.dp, Color(0xFF356B57), Color(0xFFD5F5E7)) { zoomSpec = relSpec }
                VintageBlackDial(thirdSpec, 58.dp, ridgeBar = true) { zoomSpec = thirdSpec }
            }
        }
        VintageBottomBar(enabled, accent, peakLevel, threshSpec.norm, true, threshSpec.onNormChange, onToggleEnabled)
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
fun VintageEmeraldDenoiserRack(
    title: String,
    enabled: Boolean,
    trackName: String,
    thresholdDb: Float,
    reduction: Float,
    thirdLabel: String,
    thirdVal: Float,
    peakLevel: Float,
    onToggleEnabled: () -> Unit,
    onThreshold: (Float) -> Unit,
    onReduction: (Float) -> Unit,
    onThirdChange: (Float) -> Unit
) {
    var zoomSpec by remember { mutableStateOf<VintageKnobSpec?>(null) }
    val accent = Color(0xFF47E0B5)

    val threshSpec = VintageKnobSpec(
        "FLOOR",
        String.format("%.0fdB", thresholdDb),
        ((thresholdDb + 70f) / 50f).coerceIn(0f, 1f),
        0.5f
    ) { onThreshold((-70f + it * 50f).coerceIn(-70f, -20f)) }

    val redSpec = VintageKnobSpec(
        "REDUCE",
        "${(reduction * 100).roundToInt()}%",
        reduction.coerceIn(0f, 1f),
        0.65f
    ) { onReduction(it.coerceIn(0f, 1f)) }

    val thirdSpec = VintageKnobSpec(
        thirdLabel,
        "${(thirdVal * 100).roundToInt()}%",
        thirdVal.coerceIn(0f, 1f),
        0.55f
    ) { onThirdChange(it.coerceIn(0f, 1f)) }

    val nrLevel = if (enabled) (reduction * (0.25f + (1f - peakLevel.coerceIn(0f, 1f)) * 0.6f)).coerceIn(0f, 1f) else 0f

    Column(Modifier.fillMaxSize()) {
        VintageTopHeaderBar(
            title = title,
            trackName = trackName,
            accentColor = accent,
            enabled = enabled,
            presets = listOf(
                PedalPresetEntry("Gentle Clean") { onThreshold(-52f); onReduction(0.45f); onThirdChange(0.55f) },
                PedalPresetEntry("Studio Hiss") { onThreshold(-44f); onReduction(0.68f); onThirdChange(0.65f) },
                PedalPresetEntry("Heavy Room") { onThreshold(-36f); onReduction(0.85f); onThirdChange(0.50f) },
                PedalPresetEntry("Phone Mic") { onThreshold(-38f); onReduction(0.78f); onThirdChange(0.72f) }
            ),
            onToggleEnabled = onToggleEnabled
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            BrushedMetalBackground(
                topColor = Color(0xFF1F6E5F),
                midColor = Color(0xFF13483F),
                bottomColor = Color(0xFF092520)
            )
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VintageRedRockerSwitch("POWER", enabled, "denoiser_power_switch", onToggleEnabled)
                    VintageLouverVent(modifier = Modifier.width(96.dp).height(40.dp))
                }
                VintageFlutedKnob(threshSpec, 66.dp, Color(0xFF157A67), Color(0xFFD0FAF0)) { zoomSpec = threshSpec }
                VintageAnalogVuMeter(
                    level = nrLevel,
                    round = true,
                    modifier = Modifier.size(102.dp)
                )
                VintageFlutedKnob(redSpec, 66.dp, Color(0xFF157A67), Color(0xFFD0FAF0)) { zoomSpec = redSpec }
                VintageBlackDial(thirdSpec, 58.dp, ridgeBar = true) { zoomSpec = thirdSpec }
            }
        }
        VintageBottomBar(enabled, accent, peakLevel, reduction, true, onReduction, onToggleEnabled)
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
