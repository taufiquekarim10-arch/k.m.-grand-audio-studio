package com.example.ui.screens

import androidx.compose.animation.core.*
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.*
import kotlin.math.*

// Vintage tweed/black Guitar Amp head
@Composable
internal fun GuitarAmpFaceplate(
    gain: Float,
    bass: Float,
    mid: Float,
    treble: Float,
    cabinet: Float,
    mix: Float,
    onGainChange: (Float) -> Unit,
    onBassChange: (Float) -> Unit,
    onMidChange: (Float) -> Unit,
    onTrebleChange: (Float) -> Unit,
    onCabinetChange: (Float) -> Unit,
    onMixChange: (Float) -> Unit
) {
    HardwareFaceplate(
        brandName = "BEST CLASSIC",
        modelName = "tube amp",
        bgColors = listOf(Color(0xFF2B2219), Color(0xFF1D1711), Color(0xFF14100C)),
        borderColor = Color(0xFFD6A85B),
        bezelColor = Color(0xFF8A6732),
        showScrews = true,
        accentText = Color(0xFFFCD34D)
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Speaker cloth top strip
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF1C1610))
                    .border(1.dp, Color(0xFFD6A85B).copy(alpha = 0.5f), RoundedCornerShape(4.dp))
            ) {
                var x = 0f
                while (x < size.width) {
                    drawLine(Color(0xFFD6A85B).copy(alpha = 0.16f), Offset(x, 0f), Offset(x, size.height), 2f)
                    x += 8.dp.toPx()
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(Color.Black.copy(alpha = 0.35f), Offset(0f, y), Offset(size.width, y), 1.5f)
                    y += 6.dp.toPx()
                }
            }
            // Control chassis
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF261E16))
                    .border(1.dp, Color(0xFFD6A85B).copy(alpha = 0.35f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    HardwareLed(lit = true, color = Color(0xFFEF4444), size = 18.dp)
                    Text("PWR", fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFDE68A))
                }
                ChickenHeadKnob("GAIN", gain, 0f..1f, "${(gain * 100).toInt()}%", onGainChange, knobSize = 54.dp, labelColor = Color(0xFFFEF3C7))
                ChickenHeadKnob("BASS", bass, 0f..1f, "${(bass * 100).toInt()}%", onBassChange, knobSize = 50.dp, labelColor = Color(0xFFFEF3C7))
                ChickenHeadKnob("MID", mid, 0f..1f, "${(mid * 100).toInt()}%", onMidChange, knobSize = 50.dp, labelColor = Color(0xFFFEF3C7))
                ChickenHeadKnob("TREB", treble, 0f..1f, "${(treble * 100).toInt()}%", onTrebleChange, knobSize = 50.dp, labelColor = Color(0xFFFEF3C7))
                ChickenHeadKnob("CAB", cabinet, 0f..1f, "${(cabinet * 100).toInt()}%", onCabinetChange, knobSize = 50.dp, labelColor = Color(0xFFFEF3C7))
                ChickenHeadKnob("MIX", mix, 0f..1f, "${(mix * 100).toInt()}%", onMixChange, knobSize = 50.dp, labelColor = Color(0xFFFEF3C7))
            }
        }
    }
}

// Copper-bronze analog tape reel deck (Saturator / Grand Saturator)
@Composable
internal fun TapeSaturatorFaceplate(
    modelName: String = "tape saturator",
    drive: Float,
    tone: Float,
    mix: Float,
    onDriveChange: (Float) -> Unit,
    onToneChange: (Float) -> Unit,
    onMixChange: (Float) -> Unit,
    extraKnob: (@Composable () -> Unit)? = null
) {
    val anim = rememberInfiniteTransition(label = "tape_reels")
    val spin by anim.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "reel_spin"
    )
    HardwareFaceplate(
        brandName = "BEST CLASSIC",
        modelName = modelName,
        bgColors = listOf(Color(0xFF422C1F), Color(0xFF2B1C14), Color(0xFF1F140E)),
        borderColor = Color(0xFFD9945B),
        showScrews = true,
        accentText = Color(0xFFFDBA74)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(64.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TapeReelVisual(angle = spin, modifier = Modifier.size(56.dp))
                Box(
                    modifier = Modifier
                        .width(120.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF1A110B))
                        .border(1.dp, Color(0xFFD9945B).copy(alpha = 0.5f), RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "BIAS +${String.format("%.1f", drive * 6f)} dB",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFBBF24)
                    )
                }
                TapeReelVisual(angle = spin, modifier = Modifier.size(56.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChickenHeadKnob("DRIVE", drive, 0f..1f, "${(drive * 100).toInt()}%", onDriveChange, knobSize = 60.dp, showArcRing = true, arcColor = Color(0xFFF97316))
                ChickenHeadKnob("TONE", tone, 0f..1f, "${(tone * 100).toInt()}%", onToneChange, knobSize = 56.dp, showArcRing = true, arcColor = Color(0xFFFBBF24))
                if (extraKnob != null) extraKnob()
                ChickenHeadKnob("MIX", mix, 0f..1f, "${(mix * 100).toInt()}%", onMixChange, knobSize = 56.dp, showArcRing = true, arcColor = Color(0xFF4ADE80))
            }
        }
    }
}

@Composable
private fun TapeReelVisual(angle: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val r = size.minDimension / 2f
        val c = Offset(r, r)
        drawCircle(Color(0xFF110D0A), radius = r, center = c)
        drawCircle(Color(0xFFB45309).copy(alpha = 0.55f), radius = r * 0.88f, center = c)
        drawCircle(Color(0xFF9CA3AF), radius = r * 0.82f, center = c, style = Stroke(width = 2.dp.toPx()))
        rotate(angle, pivot = c) {
            for (i in 0..2) {
                val a = Math.toRadians(i * 120.0)
                drawCircle(Color(0xFF18120E), radius = r * 0.24f, center = Offset(c.x + cos(a).toFloat() * r * 0.46f, c.y + sin(a).toFloat() * r * 0.46f))
            }
        }
        drawCircle(Color(0xFFE5E7EB), radius = r * 0.20f, center = c)
        drawCircle(Color(0xFF111827), radius = r * 0.08f, center = c)
    }
}

// Anodized guitar stompbox for Flanger & Phaser
@Composable
internal fun StompboxModFaceplate(
    modelName: String,
    bodyTop: Color,
    bodyBottom: Color,
    ledColor: Color,
    rateHz: Float,
    depth: Float,
    feedback: Float,
    mix: Float,
    onRateChange: (Float) -> Unit,
    onDepthChange: (Float) -> Unit,
    onFeedbackChange: (Float) -> Unit,
    onMixChange: (Float) -> Unit
) {
    val anim = rememberInfiniteTransition(label = "stomp_mod")
    val phase by anim.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "mod_phase"
    )
    HardwareFaceplate(
        brandName = "BEST CLASSIC",
        modelName = modelName,
        bgColors = listOf(bodyTop, bodyBottom),
        borderColor = Color(0xFFE5E7EB),
        showScrews = true,
        accentText = ledColor
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(42.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                HardwareLed(lit = true, color = ledColor, size = 16.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF0E1016))
                        .border(1.dp, ledColor.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val path = Path()
                        val midY = size.height / 2f
                        val steps = 60
                        for (i in 0..steps) {
                            val fx = i / steps.toFloat()
                            val wave = sin(fx * (2.5f + rateHz) * Math.PI + phase).toFloat()
                            val y = midY - wave * size.height * (0.15f + depth * 0.28f)
                            if (i == 0) path.moveTo(0f, y) else path.lineTo(fx * size.width, y)
                        }
                        drawPath(path, ledColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                WhiteDomeKnob("RATE", rateHz, 0.05f..4f, String.format("%.2fHz", rateHz), onRateChange, knobSize = 54.dp)
                WhiteDomeKnob("DEPTH", depth, 0f..1f, "${(depth * 100).toInt()}%", onDepthChange, knobSize = 54.dp)
                WhiteDomeKnob("FDBK", feedback, 0f..0.9f, "${(feedback * 100).toInt()}%", onFeedbackChange, knobSize = 54.dp)
                WhiteDomeKnob("MIX", mix, 0f..1f, "${(mix * 100).toInt()}%", onMixChange, knobSize = 54.dp)
            }
            // Classic chrome stomp footswitch cap
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color.White, Color(0xFF9CA3AF), Color(0xFF374151))))
                    .border(2.dp, Color(0xFF1F2937), CircleShape)
            )
        }
    }
}

// Forest-emerald Noise Gate rack
@Composable
internal fun GateRackFaceplate(
    modelName: String = "noise gate",
    thresholdDb: Float,
    attackMs: Float,
    releaseMs: Float,
    ratioOrRange: Float,
    ratioOrRangeLabel: String,
    ratioOrRangeRange: ClosedFloatingPointRange<Float>,
    ratioOrRangeText: String,
    onThresholdChange: (Float) -> Unit,
    onAttackChange: (Float) -> Unit,
    onReleaseChange: (Float) -> Unit,
    onRatioOrRangeChange: (Float) -> Unit
) {
    HardwareFaceplate(
        brandName = "BEST CLASSIC",
        modelName = modelName,
        bgColors = listOf(Color(0xFF132E27), Color(0xFF0E211C)),
        borderColor = Color(0xFF34D399),
        showScrews = true,
        accentText = Color(0xFF6EE7B7)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    HardwareLed(lit = thresholdDb > -48f, color = Color(0xFF34D399), size = 14.dp)
                    Text("OPEN", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6EE7B7))
                    Spacer(Modifier.width(12.dp))
                    HardwareLed(lit = thresholdDb <= -48f, color = Color(0xFFEF4444), size = 14.dp)
                    Text("CLOSED", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFCA5A5))
                }
                LcdDisplayBox(
                    text = "${thresholdDb.toInt()} dB",
                    bgColor = Color(0xFF0D1F1A),
                    textColor = Color(0xFF34D399)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DarkMetalKnob("THRESH", thresholdDb, -72f..-6f, "${thresholdDb.toInt()}dB", onThresholdChange, Color(0xFF14532D), Color(0xFF34D399), knobSize = 58.dp)
                DarkMetalKnob(ratioOrRangeLabel, ratioOrRange, ratioOrRangeRange, ratioOrRangeText, onRatioOrRangeChange, Color(0xFF14532D), Color(0xFF6EE7B7), knobSize = 54.dp)
                DarkMetalKnob("ATTACK", attackMs, 0.5f..40f, String.format("%.1fms", attackMs), onAttackChange, Color(0xFF14532D), Color(0xFF93C5FD), knobSize = 54.dp)
                DarkMetalKnob("RELEASE", releaseMs, 10f..500f, "${releaseMs.toInt()}ms", onReleaseChange, Color(0xFF14532D), Color(0xFF4ADE80), knobSize = 54.dp)
            }
        }
    }
}

// Deep indigo De-Esser sibilance processor
@Composable
internal fun DeEsserRackFaceplate(
    modelName: String = "de-esser",
    freqHz: Float,
    thresholdDb: Float,
    reduction: Float,
    onFreqChange: (Float) -> Unit,
    onThresholdChange: (Float) -> Unit,
    onReductionChange: (Float) -> Unit
) {
    HardwareFaceplate(
        brandName = "BEST CLASSIC",
        modelName = modelName,
        bgColors = listOf(Color(0xFF202247), Color(0xFF171834)),
        borderColor = Color(0xFF818CF8),
        showScrews = true,
        accentText = Color(0xFFA5B4FC)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DarkMetalKnob("FREQ", freqHz, 3200f..11000f, String.format("%.1fkHz", freqHz / 1000f), onFreqChange, Color(0xFF312E81), Color(0xFFA5B4FC), knobSize = 62.dp)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SIBILANCE BAND", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = Color(0xFFC7D2FE))
                LcdDisplayBox(
                    text = String.format("%.1f kHz", freqHz / 1000f),
                    bgColor = Color(0xFF14152E),
                    textColor = Color(0xFFA5B4FC)
                )
                HorizontalBarMeter("ATTEN", reduction, "-${(reduction * 18).toInt()}dB", Color(0xFFF472B6), Modifier.width(160.dp))
            }
            DarkMetalKnob("THRESH", thresholdDb, -42f..-4f, "${thresholdDb.toInt()}dB", onThresholdChange, Color(0xFF312E81), Color(0xFFF472B6), knobSize = 58.dp)
            DarkMetalKnob("AMOUNT", reduction, 0f..1f, "${(reduction * 100).toInt()}%", onReductionChange, Color(0xFF312E81), Color(0xFF38BDF8), knobSize = 58.dp)
        }
    }
}

// Slate-teal broadcast Vocal Leveler / AGC rider
@Composable
internal fun VocalLevelerFaceplate(
    targetDb: Float,
    speed: Float,
    rangeDb: Float,
    onTargetChange: (Float) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onRangeChange: (Float) -> Unit
) {
    HardwareFaceplate(
        brandName = "BEST CLASSIC",
        modelName = "vocal leveler",
        bgColors = listOf(Color(0xFF183640), Color(0xFF122830)),
        borderColor = Color(0xFF22D3EE),
        showScrews = true,
        accentText = Color(0xFF67E8F9)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            HorizontalBarMeter("TARGET", ((targetDb + 30f) / 26f).coerceIn(0f, 1f), "${targetDb.toInt()} dB", Color(0xFF22D3EE))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DarkMetalKnob("TARGET", targetDb, -30f..-4f, "${targetDb.toInt()}dB", onTargetChange, Color(0xFF164E63), Color(0xFF22D3EE), knobSize = 60.dp)
                DarkMetalKnob("SPEED", speed, 0f..1f, "${(speed * 100).toInt()}%", onSpeedChange, Color(0xFF164E63), Color(0xFFFBBF24), knobSize = 58.dp)
                DarkMetalKnob("RANGE", rangeDb, 3f..24f, "${rangeDb.toInt()}dB", onRangeChange, Color(0xFF164E63), Color(0xFF4ADE80), knobSize = 58.dp)
            }
        }
    }
}

// Brushed titanium De-Reverb rack
@Composable
internal fun DeReverbRackFaceplate(
    amount: Float,
    sensitivity: Float,
    tailClamp: Float,
    onAmountChange: (Float) -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onTailClampChange: (Float) -> Unit
) {
    HardwareFaceplate(
        brandName = "BEST CLASSIC",
        modelName = "de-reverb",
        bgColors = listOf(Color(0xFF3E454E), Color(0xFF2D333B)),
        borderColor = Color(0xFFCBD5E1),
        showScrews = true,
        accentText = Color(0xFF7DD3FC)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DarkMetalKnob("AMOUNT", amount, 0f..1f, "${(amount * 100).toInt()}%", onAmountChange, Color(0xFF1E293B), Color(0xFF38BDF8), knobSize = 62.dp)
            DarkMetalKnob("SENSE", sensitivity, 0f..1f, "${(sensitivity * 100).toInt()}%", onSensitivityChange, Color(0xFF1E293B), Color(0xFFFBBF24), knobSize = 58.dp)
            DarkMetalKnob("TAIL", tailClamp, 0f..1f, "${(tailClamp * 100).toInt()}%", onTailClampChange, Color(0xFF1E293B), Color(0xFF4ADE80), knobSize = 58.dp)
            BrushedVerticalFader("Clamp", tailClamp, valueText = "${(tailClamp * 100).toInt()}%", onValueChange = onTailClampChange, modifier = Modifier.width(52.dp))
        }
    }
}

// Retro brass Telephone intercom faceplate
@Composable
internal fun TelephoneIntercomFaceplate(
    lowCutHz: Float,
    highCutHz: Float,
    grit: Float,
    mix: Float,
    onLowCutChange: (Float) -> Unit,
    onHighCutChange: (Float) -> Unit,
    onGritChange: (Float) -> Unit,
    onMixChange: (Float) -> Unit
) {
    HardwareFaceplate(
        brandName = "BEST CLASSIC",
        modelName = "telephone",
        bgColors = listOf(Color(0xFF5A4E3B), Color(0xFF403729)),
        borderColor = Color(0xFFE7D3A3),
        showScrews = true,
        accentText = Color(0xFFFDE68A)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // Perforated retro speaker circle
            Canvas(modifier = Modifier.size(64.dp).clip(CircleShape).background(Color(0xFF241E15)).border(2.dp, Color(0xFFCBB483), CircleShape)) {
                val step = 10.dp.toPx()
                for (x in 1..4) {
                    for (y in 1..4) {
                        val px = x * step
                        val py = y * step
                        if (hypot(px - size.width / 2f, py - size.height / 2f) < size.minDimension * 0.36f) {
                            drawCircle(Color.Black, radius = 2.6.dp.toPx(), center = Offset(px, py))
                        }
                    }
                }
            }
            ChickenHeadKnob("LOW", lowCutHz, 200f..1200f, "${lowCutHz.toInt()}Hz", onLowCutChange, knobSize = 52.dp, labelColor = Color(0xFFFEF3C7))
            ChickenHeadKnob("HIGH", highCutHz, 1500f..5000f, "${highCutHz.toInt()}Hz", onHighCutChange, knobSize = 52.dp, labelColor = Color(0xFFFEF3C7))
            ChickenHeadKnob("GRIT", grit, 0f..1f, "${(grit * 100).toInt()}%", onGritChange, knobSize = 52.dp, labelColor = Color(0xFFFEF3C7))
            ChickenHeadKnob("MIX", mix, 0f..1f, "${(mix * 100).toInt()}%", onMixChange, knobSize = 52.dp, labelColor = Color(0xFFFEF3C7))
        }
    }
}

// Obsidian & gold Harmonizer choir rack (preserves AUTO KEY button)
@Composable
internal fun HarmonizerRackFaceplate(
    modelName: String = "harmonizer",
    voices: List<Triple<String, Int, (Int) -> Unit>>,
    spread: Float,
    mix: Float,
    onSpreadChange: (Float) -> Unit,
    onMixChange: (Float) -> Unit,
    onAutoDetectKey: (() -> Unit)? = null
) {
    HardwareFaceplate(
        brandName = "BEST CLASSIC",
        modelName = modelName,
        bgColors = listOf(Color(0xFF231D15), Color(0xFF17130E)),
        borderColor = Color(0xFFF59E0B),
        showScrews = true,
        accentText = Color(0xFFFCD34D)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    voices.forEach { (lbl, st, _) ->
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                            HardwareLed(lit = st != 0, color = Color(0xFFFBBF24), size = 10.dp)
                            Text(lbl, fontSize = 8.sp, color = Color(0xFFFDE68A), fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (onAutoDetectKey != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF22C55E))
                            .clickable(onClick = onAutoDetectKey)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("AUTO KEY", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0A140D))
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                voices.forEach { (lbl, st, onSt) ->
                    DarkMetalKnob(
                        label = lbl,
                        value = st.toFloat(),
                        valueRange = -12f..12f,
                        valueText = "${if (st >= 0) "+" else ""}${st}st",
                        onValueChange = { onSt(it.toInt()) },
                        bodyColor = Color(0xFF451A03),
                        ringColor = Color(0xFFFBBF24),
                        knobSize = 48.dp
                    )
                }
                DarkMetalKnob("SPREAD", spread, 0f..1f, "${(spread * 100).toInt()}%", onSpreadChange, Color(0xFF1E293B), Color(0xFF38BDF8), knobSize = 48.dp)
                DarkMetalKnob("MIX", mix, 0f..1f, "${(mix * 100).toInt()}%", onMixChange, Color(0xFF14532D), Color(0xFF4ADE80), knobSize = 48.dp)
            }
        }
    }
}

// Vintage cream VU Meter + brushed FET/Opto faceplate (Grand Compressor)
@Composable
internal fun GrandCompressorVuFaceplate(
    liveGrDb: Float,
    thresholdDb: Float,
    ratio: Float,
    attackMs: Float,
    releaseMs: Float,
    makeupDb: Float,
    mix: Float,
    onThresholdChange: (Float) -> Unit,
    onRatioChange: (Float) -> Unit,
    onAttackChange: (Float) -> Unit,
    onReleaseChange: (Float) -> Unit,
    onMakeupChange: (Float) -> Unit,
    onMixChange: (Float) -> Unit
) {
    val grAbs = abs(liveGrDb).coerceIn(0f, 20f)
    HardwareFaceplate(
        brandName = "BEST CLASSIC",
        modelName = "grand compressor",
        bgColors = listOf(Color(0xFF3A3632), Color(0xFF282522)),
        borderColor = Color(0xFFD6B98C),
        bezelColor = Color(0xFFB5A996),
        showScrews = true,
        accentText = Color(0xFFFDE68A)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Classic amber backlit VU meter needle window
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.56f)
                    .height(54.dp)
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFF5E6C8), Color(0xFFE7CFA0))))
                    .border(2.dp, Color(0xFF1C1917), RoundedCornerShape(6.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pivot = Offset(size.width / 2f, size.height * 1.15f)
                    val len = size.height * 0.92f
                    // Red overload arc
                    drawArc(
                        color = Color(0xFFDC2626),
                        startAngle = -55f,
                        sweepAngle = 25f,
                        useCenter = false,
                        topLeft = Offset(size.width * 0.15f, size.height * 0.22f),
                        size = Size(size.width * 0.7f, size.height * 1.2f),
                        style = Stroke(width = 3.dp.toPx())
                    )
                    // Black scale arc
                    drawArc(
                        color = Color(0xFF292524),
                        startAngle = -145f,
                        sweepAngle = 90f,
                        useCenter = false,
                        topLeft = Offset(size.width * 0.15f, size.height * 0.22f),
                        size = Size(size.width * 0.7f, size.height * 1.2f),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    // Needle deflects from right (0 dB) toward left (-20 dB)
                    val needleDeg = -55f - (grAbs / 20f) * 80f
                    val rad = Math.toRadians(needleDeg.toDouble())
                    drawLine(
                        Color(0xFF1C1917),
                        pivot,
                        Offset(pivot.x + cos(rad).toFloat() * len, pivot.y + sin(rad).toFloat() * len),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                Text("VU  -${String.format("%.1f", grAbs)}dB", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = Color(0xFF292524), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChickenHeadKnob("THRESH", thresholdDb, -42f..0f, "${thresholdDb.toInt()}dB", onThresholdChange, knobSize = 52.dp)
                ChickenHeadKnob("RATIO", ratio, 1f..20f, String.format("%.1f:1", ratio), onRatioChange, knobSize = 52.dp)
                ChickenHeadKnob("ATTACK", attackMs, 0.5f..80f, "${attackMs.toInt()}ms", onAttackChange, knobSize = 50.dp)
                ChickenHeadKnob("RELEASE", releaseMs, 15f..500f, "${releaseMs.toInt()}ms", onReleaseChange, knobSize = 50.dp)
                ChickenHeadKnob("MAKEUP", makeupDb, -6f..18f, String.format("%+.1fdB", makeupDb), onMakeupChange, knobSize = 52.dp)
                ChickenHeadKnob("MIX", mix, 0f..1f, "${(mix * 100).toInt()}%", onMixChange, knobSize = 50.dp)
            }
        }
    }
}

// Brushed console EQ faceplate (Grand EQ)
@Composable
internal fun GrandConsoleEqFaceplate(
    lowDb: Float,
    lowMidDb: Float,
    midDb: Float,
    highMidDb: Float,
    airDb: Float,
    tiltDb: Float,
    onLowChange: (Float) -> Unit,
    onLowMidChange: (Float) -> Unit,
    onMidChange: (Float) -> Unit,
    onHighMidChange: (Float) -> Unit,
    onAirChange: (Float) -> Unit,
    onTiltChange: (Float) -> Unit
) {
    HardwareFaceplate(
        brandName = "BEST CLASSIC",
        modelName = "grand eq",
        bgColors = listOf(Color(0xFF1E293B), Color(0xFF0F172A)),
        borderColor = Color(0xFF38BDF8),
        showScrews = true,
        accentText = Color(0xFF7DD3FC)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Simple visual EQ spline
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF0B1120))
                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(4.dp))
            ) {
                val midY = size.height / 2f
                drawLine(Color.White.copy(alpha = 0.1f), Offset(0f, midY), Offset(size.width, midY), 1f)
                val vals = listOf(lowDb, lowMidDb, midDb, highMidDb, airDb)
                val path = Path()
                vals.forEachIndexed { idx, g ->
                    val x = size.width * ((idx + 0.5f) / vals.size)
                    val y = (midY - (g / 14f) * (size.height * 0.42f)).coerceIn(4f, size.height - 4f)
                    if (idx == 0) path.moveTo(0f, y) else path.lineTo(x, y)
                    drawCircle(Color(0xFF38BDF8), radius = 3.5.dp.toPx(), center = Offset(x, y))
                }
                path.lineTo(size.width, midY - (airDb / 14f) * (size.height * 0.42f))
                drawPath(path, Color(0xFF38BDF8), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
            }
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DarkMetalKnob("LOW", lowDb, -12f..12f, String.format("%+.1fdB", lowDb), onLowChange, Color(0xFF0F2C4C), Color(0xFF60A5FA), knobSize = 50.dp)
                DarkMetalKnob("L-MID", lowMidDb, -12f..12f, String.format("%+.1fdB", lowMidDb), onLowMidChange, Color(0xFF0F2C4C), Color(0xFF38BDF8), knobSize = 50.dp)
                DarkMetalKnob("MID", midDb, -12f..12f, String.format("%+.1fdB", midDb), onMidChange, Color(0xFF0F2C4C), Color(0xFFFBBF24), knobSize = 50.dp)
                DarkMetalKnob("H-MID", highMidDb, -12f..12f, String.format("%+.1fdB", highMidDb), onHighMidChange, Color(0xFF0F2C4C), Color(0xFF4ADE80), knobSize = 50.dp)
                DarkMetalKnob("AIR", airDb, -12f..12f, String.format("%+.1fdB", airDb), onAirChange, Color(0xFF0F2C4C), Color(0xFF67E8F9), knobSize = 50.dp)
                DarkMetalKnob("TILT", tiltDb, -6f..6f, String.format("%+.1fdB", tiltDb), onTiltChange, Color(0xFF1E293B), Color(0xFFF59E0B), knobSize = 48.dp)
            }
        }
    }
}
