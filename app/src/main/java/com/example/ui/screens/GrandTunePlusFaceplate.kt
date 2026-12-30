package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlin.math.*

enum class GrandTunePlusMode(val label: String, val accent: Color, val subtitle: String) {
    NATURAL("NATURAL TUNE", Color(0xFF39E59A), "Smooth • Human • Transparent"),
    HARD("HARD TUNE", Color(0xFFFFD15C), "Instant • Robotic • Sharp"),
    VOCODER("SUPER VOCODER", Color(0xFF38D4FF), "Synth • Choir • Electric")
}

/**
 * Bespoke Emerald Luxury Edition faceplate for GRAND TUNE PLUS.
 * Features live pitch-correction stage, 3 distinct vocal modes (NATURAL TUNE, HARD TUNE,
 * SUPER VOCODER), KEY/SCALE/AUTO KEY controls, and zero-scroll brushed-gold rotary dials.
 */
@Composable
fun GrandTunePlusFaceplate(
    tune: GrandTuneParams,
    lite: VocalTuneLiteParams,
    meters: MeterSnapshot,
    outLevel: Float,
    onUpdateTune: (GrandTuneParams) -> Unit,
    onUpdateLite: (VocalTuneLiteParams) -> Unit,
    onAutoDetectKey: () -> Unit = {}
) {
    var mode by remember {
        mutableStateOf(
            when {
                tune.vibratoDepth > 40f && tune.formantCorr < 0.45f -> GrandTunePlusMode.VOCODER
                tune.retuneTimeMs <= 10f -> GrandTunePlusMode.HARD
                else -> GrandTunePlusMode.NATURAL
            }
        )
    }
    var selPreset by remember { mutableIntStateOf(0) }
    val activeEnabled = lite.enabled || tune.enabled
    val accent = mode.accent

    val presets = remember {
        listOf(
            EmeraldPresetItem("Natural Vocal", "Warm • Smooth • Human"),
            EmeraldPresetItem("Afro Hard Tune", "Fast • Crisp • Modern"),
            EmeraldPresetItem("Super Vocoder", "Lush • Robot • Harmony"),
            EmeraldPresetItem("Crystal Pop", "Bright • Tight • Studio")
        )
    }

    fun applyMode(next: GrandTunePlusMode) {
        mode = next
        when (next) {
            GrandTunePlusMode.NATURAL -> {
                onUpdateLite(lite.copy(enabled = true, amount = 0.68f))
                onUpdateTune(
                    tune.copy(
                        enabled = true,
                        retuneTimeMs = 42f,
                        retuneAmount = 0.72f,
                        formantCorr = 0.92f,
                        humanize = 0.48f,
                        vibratoDepth = 10f,
                        mix = 0.88f
                    )
                )
            }
            GrandTunePlusMode.HARD -> {
                onUpdateLite(lite.copy(enabled = true, amount = 1.0f))
                onUpdateTune(
                    tune.copy(
                        enabled = true,
                        retuneTimeMs = 0f,
                        retuneAmount = 1.0f,
                        formantCorr = 0.85f,
                        humanize = 0.0f,
                        vibratoDepth = 0f,
                        mix = 1.0f
                    )
                )
            }
            GrandTunePlusMode.VOCODER -> {
                onUpdateLite(lite.copy(enabled = true, amount = 1.0f))
                onUpdateTune(
                    tune.copy(
                        enabled = true,
                        retuneTimeMs = 2f,
                        retuneAmount = 1.0f,
                        formantCorr = 0.30f,
                        humanize = 0.0f,
                        vibratoDepth = 62f,
                        vibratoRate = 6.4f,
                        mix = 1.0f
                    )
                )
            }
        }
    }

    fun toggleAll() {
        val nextOn = !activeEnabled
        onUpdateLite(lite.copy(enabled = nextOn))
        onUpdateTune(tune.copy(enabled = nextOn))
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF042219))
            .border(1.2.dp, GoldBorderBrush, RoundedCornerShape(8.dp))
            .testTag("grand_tune_plus_faceplate")
    ) {
        EmeraldPluginSidebar(
            brandTitle = "TUNE PLUS",
            brandSubtitle = "TUNE • SNAP • VOCODER",
            presets = presets,
            selectedPresetIndex = selPreset,
            onSelectPreset = { i ->
                selPreset = i
                when (i) {
                    0 -> applyMode(GrandTunePlusMode.NATURAL)
                    1 -> applyMode(GrandTunePlusMode.HARD)
                    2 -> applyMode(GrandTunePlusMode.VOCODER)
                    else -> {
                        mode = GrandTunePlusMode.HARD
                        onUpdateLite(lite.copy(enabled = true, amount = 0.90f))
                        onUpdateTune(
                            tune.copy(
                                enabled = true,
                                retuneTimeMs = 8f,
                                retuneAmount = 0.92f,
                                formantCorr = 0.96f,
                                humanize = 0.14f,
                                vibratoDepth = 8f,
                                mix = 0.95f
                            )
                        )
                    }
                }
            },
            modifier = Modifier.width(128.dp)
        )

        HDelayStyleShell(
            profile = FxBandProfiles.byKey("GrandTunePlusFaceplate"),
            outLevel = outLevel,
            enabled = activeEnabled,
            onToggleEnabled = { toggleAll() },
            readoutText = "${NOTE_NAMES.getOrElse(tune.rootNote) { "G" }} ${tune.retuneTimeMs.toInt()}ms",
            showBottomStrip = false,
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        when (mode) {
                            GrandTunePlusMode.NATURAL -> listOf(Color(0xFF08382B), Color(0xFF0C4838), Color(0xFF05241C))
                            GrandTunePlusMode.HARD -> listOf(Color(0xFF2B3514), Color(0xFF10382C), Color(0xFF061E17))
                            GrandTunePlusMode.VOCODER -> listOf(Color(0xFF0B2344), Color(0xFF093640), Color(0xFF041822))
                        }
                    )
                )
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Top Luxury Header: Title + Key + Scale + AUTO KEY + ON/BYPASS + Meter
            Row(
                modifier = Modifier.fillMaxWidth().height(28.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "GRAND TUNE PLUS",
                        fontFamily = PlayfairDisplayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = AccentGoldBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    // Key cycler pill
                    val rootName = NOTE_NAMES.getOrElse(tune.rootNote) { "G" }
                    Box(
                        modifier = Modifier
                            .height(22.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFF0A3329))
                            .border(0.9.dp, GoldBorderBrush, RoundedCornerShape(5.dp))
                            .clickable {
                                val nextRoot = (tune.rootNote + 1) % NOTE_NAMES.size
                                onUpdateTune(tune.copy(rootNote = nextRoot))
                                onUpdateLite(lite.copy(rootNote = nextRoot))
                            }
                            .padding(horizontal = 7.dp)
                            .testTag("tune_plus_key_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("KEY $rootName", fontFamily = SpaceGroteskFont, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = AccentGoldBright)
                    }
                    // Scale cycler pill
                    Box(
                        modifier = Modifier
                            .height(22.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFF0A3329))
                            .border(0.9.dp, accent.copy(alpha = 0.75f), RoundedCornerShape(5.dp))
                            .clickable {
                                val scales = MusicalScale.entries
                                val nextScale = scales[(scales.indexOf(tune.scale) + 1) % scales.size]
                                onUpdateTune(tune.copy(scale = nextScale))
                                onUpdateLite(lite.copy(scale = nextScale))
                            }
                            .padding(horizontal = 7.dp)
                            .testTag("tune_plus_scale_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(tune.scale.label.uppercase(), fontFamily = SpaceGroteskFont, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = accent)
                    }
                    LuxuryGoldButton(text = "AUTO KEY", onClick = onAutoDetectKey, height = 22.dp, fontSize = 7)
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LuxuryTogglePill(
                        text = if (activeEnabled) "ON" else "BYPASS",
                        active = activeEnabled,
                        activeBrush = Brush.horizontalGradient(listOf(accent, Color(0xFF0B8A5B))),
                        onClick = { toggleAll() }
                    )
                    EmeraldHorizontalMeter(level = outLevel, label = "OUTPUT")
                }
            }

            // Center Bioluminescent Pitch Correction Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .border(1.2.dp, Brush.horizontalGradient(listOf(accent.copy(alpha = 0.85f), AccentGoldBright.copy(alpha = 0.7f))), RoundedCornerShape(9.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val cy = h * 0.50f

                    // Atmospheric spotlight glow behind active pitch trace
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.24f), Color(0xFF031510)),
                            center = Offset(w * 0.52f, cy),
                            radius = w * 0.65f
                        )
                    )

                    // Horizontal musical note pitch gridlines (semitone lanes)
                    val lanes = 7
                    for (i in 1..lanes) {
                        val ly = h * i / (lanes + 1)
                        drawLine(
                            color = accent.copy(alpha = if (i == 4) 0.28f else 0.11f),
                            start = Offset(0f, ly),
                            end = Offset(w, ly),
                            strokeWidth = if (i == 4) 1.5f else 1f
                        )
                    }

                    // Faint raw input drift curve (BEFORE)
                    val rawPath = Path()
                    val corrPath = Path()
                    val steps = 110
                    val amt = tune.retuneAmount.coerceIn(0f, 1f)
                    for (i in 0..steps) {
                        val fx = i / steps.toFloat()
                        val x = fx * w
                        val melody = sin(fx * PI * 3.0).toFloat() * h * 0.22f +
                            sin(fx * PI * 7.5).toFloat() * h * 0.08f
                        val wobble = sin(fx * PI * 22.0).toFloat() * h * 0.045f * (1f - amt * 0.65f)
                        val rawY = cy - melody - wobble
                        val targetY = when (mode) {
                            GrandTunePlusMode.NATURAL -> {
                                // Smooth silky pitch glide onto target note
                                val quantized = (melody / (h * 0.09f)).roundToInt() * (h * 0.09f)
                                cy - (melody * (1f - amt * 0.72f) + quantized * (amt * 0.72f)) - wobble * (0.25f + tune.humanize * 0.5f)
                            }
                            GrandTunePlusMode.HARD -> {
                                // Razor-sharp stepped staircase snap
                                val quantized = (melody / (h * 0.105f)).roundToInt() * (h * 0.105f)
                                cy - (melody * (1f - amt) + quantized * amt)
                            }
                            GrandTunePlusMode.VOCODER -> {
                                // Harmonic multi-voice vocoder matrix carrier wave
                                val quantized = (melody / (h * 0.10f)).roundToInt() * (h * 0.10f)
                                cy - quantized
                            }
                        }
                        if (i == 0) {
                            rawPath.moveTo(x, rawY)
                            corrPath.moveTo(x, targetY)
                        } else {
                            rawPath.lineTo(x, rawY)
                            corrPath.lineTo(x, targetY)
                        }
                    }

                    // Super Vocoder vertical carrier prism bars behind curve
                    if (mode == GrandTunePlusMode.VOCODER) {
                        val bars = 34
                        val bw = w / bars
                        for (b in 0 until bars) {
                            val fx = b / bars.toFloat()
                            val env = (0.28f + 0.62f * abs(sin(fx * PI * 4.5 + 0.4))).toFloat() * (0.5f + amt * 0.5f)
                            val bh = h * 0.65f * env
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    listOf(Color(0x8838D4FF), Color(0x55A855F7), Color(0x220E283B))
                                ),
                                topLeft = Offset(b * bw + 2f, cy - bh / 2f),
                                size = Size((bw - 4f).coerceAtLeast(2f), bh),
                                cornerRadius = CornerRadius(3f, 3f)
                            )
                        }
                    }

                    // Draw BEFORE raw vocal line
                    drawPath(rawPath, Color.White.copy(alpha = 0.30f), style = Stroke(2f, cap = StrokeCap.Round))
                    // Outer neon halo + crisp corrected curve
                    drawPath(corrPath, accent.copy(alpha = 0.30f), style = Stroke(9f, cap = StrokeCap.Round))
                    drawPath(corrPath, accent, style = Stroke(2.8f, cap = StrokeCap.Round))

                    // Live detected pitch orb beacon
                    val noteValid = meters.detectedPitchNote >= 0
                    val orbX = w * 0.52f
                    val orbY = if (noteValid) {
                        val norm = ((meters.detectedPitchNote % 12) / 11f)
                        h * (0.80f - norm * 0.60f)
                    } else cy
                    drawCircle(
                        Brush.radialGradient(listOf(Color.White, accent, Color.Transparent), Offset(orbX, orbY), 26f),
                        radius = 26f,
                        center = Offset(orbX, orbY)
                    )
                    drawCircle(Color.White, 5.5f, Offset(orbX, orbY))
                }

                // Live detected note pill readout (top-left)
                val noteLabel = if (meters.detectedPitchNote >= 0) {
                    val n = NOTE_NAMES.getOrElse(meters.detectedPitchNote % 12) { "G" }
                    val oct = (meters.detectedPitchNote / 12) - 1
                    "$n$oct • ${meters.detectedPitchHz.toInt()} Hz"
                } else {
                    "${NOTE_NAMES.getOrElse(tune.rootNote) { "G" }} ${tune.scale.label}"
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xCC031B15))
                        .border(0.9.dp, accent, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(noteLabel, fontFamily = JetBrainsMonoFont, fontWeight = FontWeight.Bold, fontSize = 8.5.sp, color = accent)
                }

                // Active Mode Banner (top-right)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xCC031B15))
                        .border(0.9.dp, GoldBorderBrush, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(mode.subtitle, fontFamily = SpaceGroteskFont, fontWeight = FontWeight.SemiBold, fontSize = 7.5.sp, color = AccentGoldBright)
                }
            }

            // Prominent 3-Mode Selector Row: NATURAL TUNE | HARD TUNE | SUPER VOCODER
            Row(
                modifier = Modifier.fillMaxWidth().height(34.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GrandTunePlusMode.entries.forEach { m ->
                    val active = m == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(7.dp))
                            .background(
                                if (active) Brush.horizontalGradient(listOf(m.accent, m.accent.copy(alpha = 0.72f)))
                                else Brush.verticalGradient(listOf(Color(0xFF0A3328), Color(0xFF041C16)))
                            )
                            .border(
                                width = if (active) 1.4.dp else 0.9.dp,
                                color = if (active) Color.White.copy(alpha = 0.9f) else AccentAmberSoft.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(7.dp)
                            )
                            .clickable { applyMode(m) }
                            .testTag("tune_plus_mode_${m.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = m.label,
                            fontFamily = SpaceGroteskFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.5.sp,
                            color = if (active) Color(0xFF041712) else TextPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            // Zero-Scroll Luxury Dial Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xCC031B15))
                    .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LuxuryDialKnob(
                    label = "CORRECTION",
                    value = tune.retuneAmount,
                    valueRange = 0f..1f,
                    onValueChange = {
                        onUpdateTune(tune.copy(retuneAmount = it))
                        onUpdateLite(lite.copy(amount = it))
                    },
                    displayValue = "${(tune.retuneAmount * 100).toInt()}%",
                    size = 38.dp,
                    ringColor = accent
                )
                LuxuryDialKnob(
                    label = "RETUNE",
                    value = tune.retuneTimeMs,
                    valueRange = 0f..120f,
                    onValueChange = { onUpdateTune(tune.copy(retuneTimeMs = it)) },
                    displayValue = "${tune.retuneTimeMs.toInt()}ms",
                    size = 38.dp,
                    ringColor = AccentGoldBright
                )
                LuxuryDialKnob(
                    label = "FORMANT",
                    value = tune.formantCorr,
                    valueRange = 0f..1f,
                    onValueChange = { onUpdateTune(tune.copy(formantCorr = it)) },
                    displayValue = "${(tune.formantCorr * 100).toInt()}%",
                    size = 38.dp,
                    ringColor = accent
                )
                LuxuryDialKnob(
                    label = if (mode == GrandTunePlusMode.VOCODER) "ROBOT MOD" else "HUMANIZE",
                    value = if (mode == GrandTunePlusMode.VOCODER) tune.vibratoDepth / 100f else tune.humanize,
                    valueRange = 0f..1f,
                    onValueChange = { v ->
                        if (mode == GrandTunePlusMode.VOCODER) {
                            onUpdateTune(tune.copy(vibratoDepth = v * 100f))
                        } else {
                            onUpdateTune(tune.copy(humanize = v))
                        }
                    },
                    displayValue = "${((if (mode == GrandTunePlusMode.VOCODER) tune.vibratoDepth / 100f else tune.humanize) * 100).toInt()}%",
                    size = 38.dp,
                    ringColor = Color(0xFFC084FC)
                )
                LuxuryDialKnob(
                    label = "MIX",
                    value = tune.mix,
                    valueRange = 0f..1f,
                    onValueChange = { onUpdateTune(tune.copy(mix = it)) },
                    displayValue = "${(tune.mix * 100).toInt()}%",
                    size = 38.dp,
                    ringColor = AccentGoldBright
                )
            }

            LuxuryBatch2FooterBar(
                outLevel = outLevel,
                brandTag = "Grand Tune Plus",
                allActive = activeEnabled,
                onToggleBypassAll = { toggleAll() }
            )
        }
        }
    }
}
