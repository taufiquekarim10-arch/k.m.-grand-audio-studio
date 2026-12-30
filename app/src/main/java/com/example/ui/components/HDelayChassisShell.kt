package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class LcdGlyphKind {
    REVERB,
    DELAY,
    COMP_VU,
    EQ_CURVE,
    DRIVE_TUBE,
    MOD_WAVE,
    TELEPHONE,
    UNDERWATER,
    FILTER_SWEEP,
    HARMONY,
    STEREO,
    LEVEL_BAR,
    MULTI_FX
}

/**
 * Unique visual identity profile for every effect unit rendered inside the unified
 * 4-band H-Delay hardware chassis architecture.
 */
data class HDelayBandProfile(
    val brand: String,
    val model: String,
    val subtitle: String,
    val fasciaTop: Color,
    val fasciaMid: Color,
    val fasciaBottom: Color,
    val fasciaRim: Color,
    val accent: Color,
    val lcdText: Color,
    val lcdLabel: String,
    val btn1Label: String,
    val btn1Icon: ImageVector,
    val btn2Label: String,
    val ledLabels: Triple<String, String, String>,
    val glyph: LcdGlyphKind,
    val isLightDeck: Boolean = false
)

/**
 * Exact 4-band H-Delay hardware rack chassis shared across the entire FX suite:
 *   [1] Matte-black top title band (italic brand + bold colored model + subtitle + ON/BYPASS)
 *   [2] Full-width glossy UNIQUE-COLOR center fascia (2 circular tactile buttons + recessed dark
 *       beveled LCD readout with unique engraved schematic + 3 vertical glowing LED dots)
 *   [3] Lower hardware deck (matte obsidian for dark panels, satin brushed pewter for light-text
 *       panels so every existing label & working 3D knob stays razor crisp)
 *   [4] Subtle matte-black bottom footer strip (MODEL • ANALOG MODELING + live OUT meter)
 */
@Composable
fun HDelayStyleShell(
    profile: HDelayBandProfile,
    outLevel: Float,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onToggleEnabled: (() -> Unit)? = null,
    readoutText: String? = null,
    showBottomStrip: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    var btn1Active by remember(profile.model) { mutableStateOf(false) }
    var btn2Active by remember(profile.model) { mutableStateOf(false) }
    var activeLed by remember(profile.model) { mutableIntStateOf(0) }

    val deckBrush = if (profile.isLightDeck) {
        Brush.verticalGradient(listOf(Color(0xFFECE6D8), Color(0xFFDFD7C5)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF1A1B1E), Color(0xFF0E0F12)))
    }

    val isLightFasciaText = (0.299f * profile.fasciaMid.red + 0.587f * profile.fasciaMid.green + 0.114f * profile.fasciaMid.blue) > 0.55f
    val fasciaLabelColor = if (isLightFasciaText) Color(0xFF1E1406) else Color(0xFFF6F1E6)

    val liveDigits = readoutText ?: when (profile.glyph) {
        LcdGlyphKind.REVERB -> String.format("%.2f s", (1.2f + outLevel * 3.4f))
        LcdGlyphKind.DELAY -> "${(250 + (outLevel * 240).toInt()).toString().padStart(4, '0')} ms"
        LcdGlyphKind.COMP_VU -> String.format("-%.1f dB", (0.4f + outLevel * 6.8f))
        LcdGlyphKind.EQ_CURVE -> "LINEAR"
        LcdGlyphKind.DRIVE_TUBE -> String.format("+%.1f dB", (1.5f + outLevel * 8.5f))
        LcdGlyphKind.MOD_WAVE -> String.format("%.2f Hz", 0.65f + outLevel * 2.1f)
        LcdGlyphKind.TELEPHONE -> "300-3k"
        LcdGlyphKind.UNDERWATER -> "420 Hz"
        LcdGlyphKind.FILTER_SWEEP -> "LPF 24"
        LcdGlyphKind.HARMONY -> "TRIAD"
        LcdGlyphKind.STEREO -> "${100 + (outLevel * 65).toInt()}%"
        LcdGlyphKind.LEVEL_BAR -> String.format("%.1f dB", -12f + outLevel * 12f)
        LcdGlyphKind.MULTI_FX -> "6 CHAIN"
    }

    Column(
        modifier = modifier
            .padding(horizontal = 3.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF111214))
            .hardwareRackBezel(accentColor = profile.accent, cornerRadius = 10.dp)
    ) {
        // [1] TOP MATTE-OBSIDIAN TITLE BAND (matching Waves H-Delay top strip)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .background(Brush.verticalGradient(listOf(Color(0xFF1B1C1F), Color(0xFF111215))))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = profile.brand,
                    fontFamily = PlayfairDisplayFont,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    color = Color(0xFFF5F3EE),
                    maxLines = 1
                )
                Text(
                    text = profile.model,
                    fontFamily = SpaceGroteskFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.5.sp,
                    color = profile.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = profile.subtitle,
                    fontSize = 6.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF9EA2A8),
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onToggleEnabled != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (enabled) profile.accent else Color(0xFF282A2E))
                            .border(0.8.dp, if (enabled) profile.lcdText else Color(0xFF474A50), RoundedCornerShape(4.dp))
                            .clickable(onClick = onToggleEnabled)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (enabled) "ON" else "BYPASS",
                            fontSize = 7.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (enabled) Color(0xFF140D04) else Color(0xFFACB0B6)
                        )
                    }
                } else {
                    Text(
                        text = if (profile.isLightDeck) "ANALOG • PRO" else "STUDIO EDITION",
                        fontSize = 6.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = profile.accent.copy(alpha = 0.85f),
                        letterSpacing = 0.8.sp
                    )
                }
            }
        }

        // [2] FULL-WIDTH GLOSSY UNIQUE-COLOR CENTER FASCIA (exact H-Delay signature strip)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(profile.fasciaTop, profile.fasciaMid, profile.fasciaBottom)
                    )
                )
                .border(width = 0.9.dp, color = profile.fasciaRim.copy(alpha = 0.85f))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Two circular embossed tactile buttons matching H-Delay's TAP / LoFi
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                if (btn1Active) Brush.radialGradient(listOf(profile.accent.copy(alpha = 0.65f), Color(0xFF141210)))
                                else Brush.radialGradient(listOf(Color(0xFF2B2825), Color(0xFF0E0D0C)))
                            )
                            .border(1.6.dp, if (btn1Active) profile.lcdText else Color(0xFF2A1D12), CircleShape)
                            .clickable { btn1Active = !btn1Active },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = profile.btn1Icon,
                            contentDescription = profile.btn1Label,
                            tint = profile.lcdText,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(profile.btn1Label, fontSize = 5.5.sp, fontWeight = FontWeight.ExtraBold, color = fasciaLabelColor, maxLines = 1)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(
                                if (btn2Active) Brush.radialGradient(listOf(profile.accent.copy(alpha = 0.65f), Color(0xFF161310)))
                                else Brush.radialGradient(listOf(Color(0xFF2A2622), Color(0xFF0F0E0D)))
                            )
                            .border(1.5.dp, if (btn2Active) profile.lcdText else Color(0xFF2A1D12), CircleShape)
                            .clickable { btn2Active = !btn2Active },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = profile.btn2Label,
                            fontSize = 6.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (btn2Active) profile.lcdText else Color(0xFFE6E0D6),
                            maxLines = 1
                        )
                    }
                    Text("MODE", fontSize = 5.5.sp, fontWeight = FontWeight.Bold, color = fasciaLabelColor, maxLines = 1)
                }
            }

            // Right: Recessed dark beveled LCD readout + engraved unique schematic + 3 LED dots
            Row(
                modifier = Modifier
                    .widthIn(min = 210.dp, max = 320.dp)
                    .weight(1f, fill = false)
                    .padding(start = 10.dp)
                    .height(38.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF0F0D0B))
                    .border(1.6.dp, Color(0xFF282018), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Engraved live mini schematic unique to this effect family
                Canvas(
                    modifier = Modifier
                        .width(64.dp)
                        .height(26.dp)
                ) {
                    drawLcdMiniSchematic(profile.glyph, profile.lcdText, outLevel)
                }

                // Glowing 7-segment style mono readout
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = profile.lcdLabel,
                        fontSize = 5.2.sp,
                        fontWeight = FontWeight.Bold,
                        color = profile.accent.copy(alpha = 0.85f),
                        letterSpacing = 0.8.sp,
                        maxLines = 1
                    )
                    Text(
                        text = liveDigits,
                        fontFamily = JetBrainsMonoFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.5.sp,
                        color = profile.lcdText,
                        maxLines = 1
                    )
                }

                // 3 vertical LED selector dots matching H-Delay SYNC / ms / TAP
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), horizontalAlignment = Alignment.Start) {
                    listOf(profile.ledLabels.first, profile.ledLabels.second, profile.ledLabels.third).forEachIndexed { idx, lbl ->
                        val lit = activeLed == idx
                        Row(
                            modifier = Modifier.clickable { activeLed = idx },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(4.8.dp)
                                    .clip(CircleShape)
                                    .background(if (lit) profile.lcdText else Color(0xFF39322A))
                            )
                            Text(
                                lbl,
                                fontSize = 5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (lit) profile.lcdText else Color(0xFF8A8076),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // [3] LOWER HARDWARE DECK (holds all existing working 3D knobs, sliders & faders!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(deckBrush),
            content = content
        )

        // [4] BOTTOM MATTE-BLACK FOOTER STRIP (matching Waves H-Delay footer)
        if (showBottomStrip) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .background(Color(0xFF0A0B0D))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${profile.model} • ${profile.subtitle}",
                    fontSize = 6.2.sp,
                    fontWeight = FontWeight.Bold,
                    color = profile.accent.copy(alpha = 0.85f),
                    letterSpacing = 0.8.sp,
                    maxLines = 1
                )
                EmeraldHorizontalMeter(outLevel, "OUT")
            }
        }
    }
}

private fun DrawScope.drawLcdMiniSchematic(kind: LcdGlyphKind, color: Color, level: Float) {
    val w = size.width
    val h = size.height
    val dim = color.copy(alpha = 0.30f)
    val mid = h * 0.52f
    when (kind) {
        LcdGlyphKind.REVERB -> {
            for (i in 1..4) {
                drawCircle(if (i == 1) color else dim, radius = h * (0.14f + i * 0.11f), center = Offset(w * 0.28f, mid), style = Stroke(1.3f))
            }
            val path = Path().apply {
                moveTo(w * 0.36f, mid)
                for (i in 0..18) {
                    val t = i / 18f
                    lineTo(w * (0.36f + t * 0.6f), mid - sin(t * 14f) * h * 0.36f * (1f - t))
                }
            }
            drawPath(path, color, style = Stroke(1.4f))
        }
        LcdGlyphKind.DELAY -> {
            for (i in 0..5) {
                val amp = (1f - i * 0.15f).coerceAtLeast(0.18f)
                val x = w * (0.08f + i * 0.165f)
                drawLine(if (i == 0) color else color.copy(alpha = amp), Offset(x, h * 0.86f), Offset(x, h * (0.86f - 0.72f * amp)), strokeWidth = 3f, cap = StrokeCap.Round)
            }
        }
        LcdGlyphKind.COMP_VU -> {
            drawArc(dim, 205f, 130f, false, Offset(w * 0.08f, h * 0.15f), Size(w * 0.84f, h * 1.4f), style = Stroke(1.6f))
            val angle = ((-145f + (level.coerceIn(0f, 1f) * 90f)) * PI / 180.0)
            drawLine(color, Offset(w * 0.5f, h * 0.92f), Offset(w * 0.5f + (cos(angle) * h * 0.80f).toFloat(), h * 0.92f + (sin(angle) * h * 0.80f).toFloat()), strokeWidth = 1.8f, cap = StrokeCap.Round)
        }
        LcdGlyphKind.EQ_CURVE -> {
            drawLine(dim, Offset(0f, mid), Offset(w, mid), 0.9f)
            val p = Path().apply {
                moveTo(0f, h * 0.65f)
                cubicTo(w * 0.2f, h * 0.15f, w * 0.42f, h * 0.82f, w * 0.62f, h * 0.42f)
                cubicTo(w * 0.78f, h * 0.14f, w * 0.88f, h * 0.30f, w, h * 0.24f)
            }
            drawPath(p, color, style = Stroke(1.8f, cap = StrokeCap.Round))
        }
        LcdGlyphKind.DRIVE_TUBE -> {
            val p = Path().apply {
                for (i in 0..28) {
                    val t = i / 28f
                    val s = (sin(t * 6f * PI) * 1.6f).coerceIn(-0.92, 0.92).toFloat()
                    val x = w * t
                    val y = mid - s * h * 0.36f
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
            }
            drawPath(p, dim, style = Stroke(3.6f))
            drawPath(p, color, style = Stroke(1.6f))
        }
        LcdGlyphKind.MOD_WAVE -> {
            for (k in 0..1) {
                val p = Path().apply {
                    for (i in 0..28) {
                        val t = i / 28f
                        val x = w * t
                        val y = mid + sin(t * 4f * PI + k * 1.4).toFloat() * h * 0.30f
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                }
                drawPath(p, if (k == 0) color else dim, style = Stroke(1.5f))
            }
        }
        LcdGlyphKind.TELEPHONE -> {
            val c = Offset(w * 0.5f, mid)
            drawCircle(dim, h * 0.40f, c, style = Stroke(1.3f))
            for (i in 0..7) {
                val a = (110 + i * 34) * PI / 180.0
                drawCircle(color, 1.8f, Offset(c.x + (cos(a) * h * 0.30f).toFloat(), c.y + (sin(a) * h * 0.30f).toFloat()))
            }
        }
        LcdGlyphKind.UNDERWATER -> {
            drawCircle(color, h * 0.16f, Offset(w * 0.25f, h * 0.42f), style = Stroke(1.2f))
            drawCircle(color, h * 0.22f, Offset(w * 0.58f, h * 0.35f), style = Stroke(1.3f))
            drawCircle(dim, h * 0.12f, Offset(w * 0.80f, h * 0.60f), style = Stroke(1.1f))
        }
        LcdGlyphKind.FILTER_SWEEP -> {
            val p = Path().apply {
                moveTo(0f, mid)
                lineTo(w * 0.45f, mid)
                quadraticTo(w * 0.58f, h * 0.08f, w * 0.66f, h * 0.42f)
                lineTo(w, h * 0.90f)
            }
            drawPath(p, color, style = Stroke(1.8f, cap = StrokeCap.Round))
        }
        LcdGlyphKind.HARMONY -> {
            listOf(0.26f, 0.52f, 0.78f).forEachIndexed { i, ry ->
                val p = Path().apply {
                    moveTo(0f, h * ry)
                    quadraticTo(w * 0.5f, h * (ry - 0.18f), w, h * ry)
                }
                drawPath(p, if (i == 1) color else dim, style = Stroke(1.5f))
            }
        }
        LcdGlyphKind.STEREO -> {
            val d = Path().apply {
                moveTo(w * 0.5f, h * 0.10f)
                lineTo(w * 0.88f, mid)
                lineTo(w * 0.5f, h * 0.90f)
                lineTo(w * 0.12f, mid)
                close()
            }
            drawPath(d, color, style = Stroke(1.5f))
            drawLine(dim, Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), 0.9f)
        }
        LcdGlyphKind.LEVEL_BAR -> {
            val segs = 10
            val lit = ((0.35f + level * 0.65f) * segs).toInt()
            for (i in 0 until segs) {
                drawRoundRect(
                    color = if (i < lit) color else dim,
                    topLeft = Offset(i * (w / segs) + 1f, h * 0.25f),
                    size = Size((w / segs) - 2.5f, h * 0.50f),
                    cornerRadius = CornerRadius(1.5f, 1.5f)
                )
            }
        }
        LcdGlyphKind.MULTI_FX -> {
            for (i in 0..5) {
                val x = w * (0.08f + i * 0.165f)
                drawRoundRect(if (i % 2 == 0) color else dim, Offset(x - 3f, h * 0.22f), Size(6f, h * 0.56f), CornerRadius(1.5f, 1.5f))
            }
        }
    }
}

/**
 * Complete registry of 48 unique H-Delay-style hardware band profiles (one distinct color
 * signature, readout label, circular buttons, LEDs & LCD graphic for EVERY effect!).
 */
object FxBandProfiles {
    fun byKey(name: String): HDelayBandProfile = PROFILES[name] ?: DEFAULT_PROFILE

    private val DEFAULT_PROFILE = HDelayBandProfile(
        brand = "Grand", model = "PRO FX", subtitle = "ANALOG STUDIO MODULE",
        fasciaTop = Color(0xFF28B58A), fasciaMid = Color(0xFF147D5D), fasciaBottom = Color(0xFF0C523D),
        fasciaRim = Color(0xFF6BE8C0), accent = Color(0xFF3BE8B0), lcdText = Color(0xFF6CFFD0),
        lcdLabel = "ENGINE", btn1Label = "SYNC", btn1Icon = Icons.Filled.Bolt, btn2Label = "HI",
        ledLabels = Triple("A", "B", "PRO"), glyph = LcdGlyphKind.MULTI_FX
    )

    private val PROFILES: Map<String, HDelayBandProfile> = mapOf(
        // === Space & Modulation (Batch 2 Atmospheric) ===
        "GrandProDelayFaceplate" to HDelayBandProfile(
            "Grand", "PRO DELAY", "DUAL STEREO ECHO",
            Color(0xFFE08C3E), Color(0xFFC25C16), Color(0xFF8C3B09), Color(0xFFFFBE7A),
            Color(0xFFFFA94D), Color(0xFFFFCF70), "DELAY TIME", "TAP", Icons.Filled.TouchApp, "PING",
            Triple("SYNC", "ms", "DUB"), LcdGlyphKind.DELAY
        ),
        "GrandProReverbFaceplate" to HDelayBandProfile(
            "Grand", "PRO REVERB", "HALL • PLATE • CHAMBER",
            Color(0xFF3D9CF5), Color(0xFF1968C4), Color(0xFF0E4185), Color(0xFF88C8FF),
            Color(0xFF60B2FF), Color(0xFF91D5FF), "DECAY TIME", "HOLD", Icons.Filled.Waves, "TAIL",
            Triple("HALL", "PLTE", "ROOM"), LcdGlyphKind.REVERB, isLightDeck = true
        ),
        "GrandConvolverFaceplate" to HDelayBandProfile(
            "Grand", "CONVOLVERB", "IMPULSE SPACE ENGINE",
            Color(0xFFD9B664), Color(0xFFA88332), Color(0xFF6E531A), Color(0xFFFCE09B),
            Color(0xFFF2C96B), Color(0xFFFFE599), "IR SPACE", "IR", Icons.Filled.Public, "WIDE",
            Triple("CHCH", "STAD", "WOOD"), LcdGlyphKind.REVERB, isLightDeck = true
        ),
        "GrandHarmonizerLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "HARMONIZER", "MULTI-VOICE PITCH",
            Color(0xFFA56BFF), Color(0xFF6D2EE0), Color(0xFF47189E), Color(0xFFD2B3FF),
            Color(0xFFBE93FF), Color(0xFFE0C7FF), "HARMONY", "KEY", Icons.Filled.MusicNote, "3RD",
            Triple("3RD", "5TH", "OCT"), LcdGlyphKind.HARMONY
        ),
        "GrandUnderwaterFaceplate" to HDelayBandProfile(
            "Grand", "UNDERWATER", "SUB-MARINE RESONATOR",
            Color(0xFF28C3D9), Color(0xFF0B85A1), Color(0xFF065369), Color(0xFF82E9FA),
            Color(0xFF42DCF2), Color(0xFF9BF2FF), "DEPTH", "DIVE", Icons.Filled.WaterDrop, "BUBL",
            Triple("LOW", "DEEP", "ABYS"), LcdGlyphKind.UNDERWATER
        ),
        "GrandPhaserFaceplate" to HDelayBandProfile(
            "Grand", "PHASER", "ANALOG ALL-PASS SWEEP",
            Color(0xFF5D7DFF), Color(0xFF2D48CF), Color(0xFF1A2B8A), Color(0xFFA8B9FF),
            Color(0xFF7D9BFF), Color(0xFFC2D1FF), "SWEEP RATE", "SYNC", Icons.Filled.GraphicEq, "4STG",
            Triple("4STG", "8STG", "12ST"), LcdGlyphKind.MOD_WAVE
        ),
        // === Dark & Drama ===
        "GrandDeEsserLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "DE-ESSER", "DYNAMIC SIBILANCE CTRL",
            Color(0xFFE84A69), Color(0xFFB51E3F), Color(0xFF750E26), Color(0xFFFF9BB0),
            Color(0xFFFF6B8B), Color(0xFFFFADC0), "SIBILANCE", "AUD", Icons.Filled.Hearing, "WIDE",
            Triple("MALE", "FEM", "SPLIT"), LcdGlyphKind.FILTER_SWEEP
        ),
        "GrandPunchyFaceplate" to HDelayBandProfile(
            "Grand", "PUNCHY", "TRANSIENT SMASHER",
            Color(0xFFF04A3E), Color(0xFFB81C14), Color(0xFF780B06), Color(0xFFFF9E96),
            Color(0xFFFF6B5E), Color(0xFFFFB2A8), "ATTACK", "KICK", Icons.Filled.Bolt, "FAT",
            Triple("SNAP", "SLAM", "GLUE"), LcdGlyphKind.COMP_VU
        ),
        "GrandDistortionFaceplate" to HDelayBandProfile(
            "Grand", "DISTORTION", "MOLTEN TUBE DRIVE",
            Color(0xFFFF7A26), Color(0xFFD64509), Color(0xFF8C2503), Color(0xFFFFB985),
            Color(0xFFFF8F42), Color(0xFFFFC980), "DRIVE", "TUBE", Icons.Filled.Whatshot, "FUZZ",
            Triple("TUBE", "TAPE", "HARD"), LcdGlyphKind.DRIVE_TUBE
        ),
        "GrandSaturationLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "SATURATION", "ANALOG WARMTH ENGINE",
            Color(0xFFCF8A3E), Color(0xFF9C591C), Color(0xFF63350D), Color(0xFFF5C484),
            Color(0xFFEFA958), Color(0xFFFFD8A3), "WARMTH", "WARM", Icons.Filled.LocalFireDepartment, "TAPE",
            Triple("TRI", "PENT", "TAPE"), LcdGlyphKind.DRIVE_TUBE
        ),
        // === Light & Chain ===
        "GrandMultiFxFaceplate" to HDelayBandProfile(
            "Grand", "GMFX SUITE", "MULTI-EFFECTS CONSOLE",
            Color(0xFFE8C15D), Color(0xFFBA8D2B), Color(0xFF7D5A13), Color(0xFFFFE599),
            Color(0xFFF5CE6E), Color(0xFFFFEBAB), "CHAIN", "SOLO", Icons.Filled.Tune, "ALL",
            Triple("DYN", "SPC", "MOD"), LcdGlyphKind.MULTI_FX, isLightDeck = true
        ),
        "GrandFourBandEqFaceplate" to HDelayBandProfile(
            "Grand", "4-BAND EQ", "PRECISION PARAMETRIC",
            Color(0xFF39C98E), Color(0xFF179162), Color(0xFF0C5C3D), Color(0xFF90F2C8),
            Color(0xFF4BE3A4), Color(0xFFA8FFE0), "RESPONSE", "FLAT", Icons.Filled.Equalizer, "Q",
            Triple("LOW", "MID", "AIR"), LcdGlyphKind.EQ_CURVE, isLightDeck = true
        ),
        "GrandLevelFaceplate" to HDelayBandProfile(
            "Grand", "VOCAL LEVEL", "AUTO GAIN RIDER",
            Color(0xFFF2C94C), Color(0xFFC4921D), Color(0xFF825D0A), Color(0xFFFFE694),
            Color(0xFFFFD75E), Color(0xFFFFECAA), "TARGET", "RIDE", Icons.Filled.Speed, "FAST",
            Triple("SLOW", "MED", "FAST"), LcdGlyphKind.LEVEL_BAR, isLightDeck = true
        ),
        "GrandBrighterFaceplate" to HDelayBandProfile(
            "Grand", "BRIGHTER", "HARMONIC AIR SHINE",
            Color(0xFFFFCF40), Color(0xFFD6990C), Color(0xFF916204), Color(0xFFFFE9A3),
            Color(0xFFFFDB66), Color(0xFFFFF0B8), "SHIMMER", "AIR", Icons.Filled.WbSunny, "SILK",
            Triple("5k", "10k", "16k"), LcdGlyphKind.EQ_CURVE, isLightDeck = true
        ),
        // === Batch 3 Space & Mod ===
        "GrandTelephoneFaceplate" to HDelayBandProfile(
            "Grand", "TELEPHONE", "BANDPASS RADIO VOICE",
            Color(0xFFC9A66B), Color(0xFF94723D), Color(0xFF5E4622), Color(0xFFF0D5A3),
            Color(0xFFE0BC7C), Color(0xFFFFE1A8), "BANDPASS", "DIAL", Icons.Filled.Call, "LOFI",
            Triple("OLD", "AM", "MEG"), LcdGlyphKind.TELEPHONE, isLightDeck = true
        ),
        "GrandShimmerLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "SHIMMER", "CELESTIAL OCTAVE TAIL",
            Color(0xFF47C7A8), Color(0xFF1A8C72), Color(0xFF0E5747), Color(0xFF9BF2DC),
            Color(0xFF5CE3C2), Color(0xFFA8FFE8), "OCTAVE", "GLOW", Icons.Filled.AutoAwesome, "UP",
            Triple("+12", "+24", "MIX"), LcdGlyphKind.REVERB
        ),
        "GrandTremoloLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "TREMOLO", "OPTICAL AMP PULSE",
            Color(0xFF4A9EE8), Color(0xFF1E67B0), Color(0xFF103F70), Color(0xFF9CD0FF),
            Color(0xFF66B5FF), Color(0xFFBAE0FF), "PULSE", "SYNC", Icons.Filled.Waves, "PAN",
            Triple("SIN", "TRI", "SQR"), LcdGlyphKind.MOD_WAVE
        ),
        "GrandPingPongDelayLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "PING PONG", "STEREO BOUNCE ECHO",
            Color(0xFF5BB2D9), Color(0xFF2B7CA6), Color(0xFF184E6E), Color(0xFFA3DDF5),
            Color(0xFF72C9F0), Color(0xFFBCEBFF), "L-R ECHO", "SYNC", Icons.Filled.SwapHoriz, "1/8",
            Triple("1/4", "1/8D", "TRIP"), LcdGlyphKind.DELAY, isLightDeck = true
        ),
        "GrandDiffusionLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "DIFFUSION", "AMBIENT DE-REVERB",
            Color(0xFF2FD196), Color(0xFF129466), Color(0xFF0A5C40), Color(0xFF91F5D0),
            Color(0xFF4BE8B0), Color(0xFFA6FFDF), "SMEAR", "SOFT", Icons.Filled.BlurOn, "DRY",
            Triple("ROOM", "TIGHT", "WIDE"), LcdGlyphKind.REVERB
        ),
        "GrandReeverbLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "REEVERB 2", "CLASSIC HALL ENGINE",
            Color(0xFF9E5CF5), Color(0xFF6428C4), Color(0xFF3E1682), Color(0xFFD0AFFF),
            Color(0xFFB580FF), Color(0xFFDFC4FF), "SPACE", "HOLD", Icons.Filled.Waves, "MOD",
            Triple("HALL", "CATH", "PLTE"), LcdGlyphKind.REVERB
        ),
        "GrandFlangerLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "FLANGER", "JET COMB SWEEP",
            Color(0xFFC452F0), Color(0xFF8323B8), Color(0xFF511178), Color(0xFFE7A8FF),
            Color(0xFFD878FF), Color(0xFFF0C4FF), "JET SWEEP", "JET", Icons.Filled.Air, "INV",
            Triple("SLOW", "JET", "THRU"), LcdGlyphKind.MOD_WAVE
        ),
        // === Batch 3 Tone & Power ===
        "GrandPhilterLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "PHILTER", "RESONANT MOTION FILTER",
            Color(0xFFD9B073), Color(0xFFA37B3E), Color(0xFF6B4E23), Color(0xFFF7DEB3),
            Color(0xFFEDC282), Color(0xFFFFE5BA), "CUTOFF", "ENV", Icons.Filled.FilterAlt, "LFO",
            Triple("LPF", "BPF", "HPF"), LcdGlyphKind.FILTER_SWEEP, isLightDeck = true
        ),
        "GrandVintageLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "VINTAGE", "LO-FI TAPE MACHINE",
            Color(0xFFC98B47), Color(0xFF8F5820), Color(0xFF593511), Color(0xFFF0C48D),
            Color(0xFFE5A45C), Color(0xFFFFD8A6), "TAPE AGE", "WOW", Icons.Filled.Album, "DUST",
            Triple("7.5", "15", "CRK"), LcdGlyphKind.DRIVE_TUBE
        ),
        "GrandFilterLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "FILTER", "ANALOG LADDER CUTOFF",
            Color(0xFFD94452), Color(0xFF9C1E2B), Color(0xFF630F18), Color(0xFFFF9EA6),
            Color(0xFFFF6673), Color(0xFFFFB2B8), "FREQ CUT", "RES", Icons.Filled.FilterAlt, "24dB",
            Triple("12dB", "24dB", "BP"), LcdGlyphKind.FILTER_SWEEP
        ),
        "GrandDriverLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "DRIVER", "ANALOG SATURATION DRIVE",
            Color(0xFFE0A15A), Color(0xFFAB6A27), Color(0xFF6E4012), Color(0xFFFAD3A0),
            Color(0xFFF2B66D), Color(0xFFFFDFB2), "DRIVE", "HOT", Icons.Filled.Whatshot, "CLIP",
            Triple("SOFT", "HARD", "OVD"), LcdGlyphKind.DRIVE_TUBE, isLightDeck = true
        ),
        "GrandGainLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "GRAND GAIN", "CLEAN TRIM & SMOOTH",
            Color(0xFF2DC78A), Color(0xFF138C5C), Color(0xFF0A593A), Color(0xFF94F2CB),
            Color(0xFF47E0A3), Color(0xFFA8FFDC), "LEVEL", "PHASE", Icons.Filled.VolumeUp, "MONO",
            Triple("-12", "0dB", "+12"), LcdGlyphKind.LEVEL_BAR
        ),
        "GrandPeakProtectorLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "PEAK PROT.", "BRICKWALL SAFETY LIMIT",
            Color(0xFFE89838), Color(0xFFB36312), Color(0xFF733C07), Color(0xFFFFCE8A),
            Color(0xFFFFAE4F), Color(0xFFFFDB9E), "CEILING", "SAFE", Icons.Filled.Shield, "ISP",
            Triple("-0.3", "-1.0", "HOLD"), LcdGlyphKind.COMP_VU
        ),
        "GrandLouderLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "LOUDER", "MASTER LOUDNESS MAX",
            Color(0xFF408CFF), Color(0xFF1B57C9), Color(0xFF0E3480), Color(0xFF9EC4FF),
            Color(0xFF63A1FF), Color(0xFFBDD6FF), "LUFS", "MAX", Icons.Filled.Speed, "LINK",
            Triple("LOW", "MID", "HIGH"), LcdGlyphKind.LEVEL_BAR
        ),
        // === Batch 3 Vocal & Dynamics ===
        "GrandBassyLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "BASSY", "SUB & LOW-END SCULPTOR",
            Color(0xFF2AB8A8), Color(0xFF128075), Color(0xFF094F48), Color(0xFF8EF0E4),
            Color(0xFF47D9C8), Color(0xFFA8FFF5), "LOW BOOST", "SUB", Icons.Filled.GraphicEq, "MONO",
            Triple("60Hz", "90Hz", "140"), LcdGlyphKind.EQ_CURVE
        ),
        "GrandMultibandCompLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "MULTIBAND", "4-BAND DYNAMICS COMP",
            Color(0xFFE05882), Color(0xFFA62952), Color(0xFF6B1431), Color(0xFFFFA8C2),
            Color(0xFFFF78A0), Color(0xFFFFBDD0), "4-BAND GR", "LINK", Icons.Filled.Tune, "AUTO",
            Triple("LOW", "MID", "HIGH"), LcdGlyphKind.COMP_VU
        ),
        "GrandBackVocalLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "BACK VOCAL", "BGV STACK & DEPTH",
            Color(0xFF4582F0), Color(0xFF1D4EB5), Color(0xFF102E73), Color(0xFF9EC0FF),
            Color(0xFF699EFF), Color(0xFFBED4FF), "LAYERS", "WIDE", Icons.Filled.Groups, "SOFT",
            Triple("DUO", "TRIO", "CHOR"), LcdGlyphKind.HARMONY
        ),
        "GrandEnsembleLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "ENSEMBLE", "LUSH CHORUS SYMPHONY",
            Color(0xFF7B61FF), Color(0xFF4D32C9), Color(0xFF2F1B85), Color(0xFFBEB0FF),
            Color(0xFF9985FF), Color(0xFFD6CCFF), "VOICES", "LUSH", Icons.Filled.AutoAwesome, "DIM",
            Triple("4VC", "6VC", "8VC"), LcdGlyphKind.MOD_WAVE
        ),
        "GrandVocalHarmonicsLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "VOCAL HARM.", "SILKY AIR & HARMONICS",
            Color(0xFF52C2B8), Color(0xFF268A81), Color(0xFF155751), Color(0xFFA8EDE7),
            Color(0xFF6ED9CF), Color(0xFFC2FFF9), "HARMONIC", "SILK", Icons.Filled.Mic, "AIR",
            Triple("EVEN", "ODD", "TUBE"), LcdGlyphKind.HARMONY, isLightDeck = true
        ),
        "GrandVocalDoubleLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "VOCAL DBL", "STEREO TRACK DOUBLER",
            Color(0xFFE06E8A), Color(0xFFAB3B57), Color(0xFF6E2034), Color(0xFFFFB3C6),
            Color(0xFFFF8AA6), Color(0xFFFFC9D6), "SPREAD", "WIDE", Icons.Filled.ContentCopy, "L/R",
            Triple("TIGHT", "NAT", "BIG"), LcdGlyphKind.STEREO
        ),
        // === Grand FX Ivory ===
        "GrandAdlibLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "ADLIB PRO", "PUMPER & ENERGY CHAIN",
            Color(0xFFE8A89A), Color(0xFFBA6D5E), Color(0xFF824236), Color(0xFFFFCFC4),
            Color(0xFFE08C7B), Color(0xFFFFD8CF), "PUMP", "SIDE", Icons.Filled.GraphicEq, "BOOM",
            Triple("1/4", "1/8", "POP"), LcdGlyphKind.COMP_VU, isLightDeck = true
        ),
        "GrandTuneEqLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "GTE • TUNE EQ", "PITCH-TRACKED VOCAL EQ",
            Color(0xFFE0A490), Color(0xFFB36C57), Color(0xFF7A4131), Color(0xFFFFD1C2),
            Color(0xFFDB8E78), Color(0xFFFFDDD2), "KEY TRACK", "KEY", Icons.Filled.MusicNote, "AIR",
            Triple("MAJ", "MIN", "DOR"), LcdGlyphKind.EQ_CURVE, isLightDeck = true
        ),
        "GrandGraphicEqLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "GRAPHIC EQ", "10-BAND MASTER CURVE",
            Color(0xFFD9B664), Color(0xFFA88332), Color(0xFF6E531A), Color(0xFFFCE09B),
            Color(0xFFE8C164), Color(0xFFFFE7AD), "SPECTRUM", "FLAT", Icons.Filled.Equalizer, "AUTO",
            Triple("VOC", "BASS", "AIR"), LcdGlyphKind.EQ_CURVE, isLightDeck = true
        ),
        "GrandDenoiserLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "DENOISER", "STUDIO NOISE REMOVER",
            Color(0xFF68B59B), Color(0xFF3A826B), Color(0xFF205242), Color(0xFFB5E8D6),
            Color(0xFF53C29C), Color(0xFFC4FFE9), "NOISE FLR", "LRN", Icons.Filled.Hearing, "SOFT",
            Triple("HISS", "HUM", "ROOM"), LcdGlyphKind.FILTER_SWEEP, isLightDeck = true
        ),
        "GrandEnhancerLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "ENHANCER", "VOCAL EXCITER & PRESENCE",
            Color(0xFFE8BE61), Color(0xFFBA8A2A), Color(0xFF7A5612), Color(0xFFFFE59E),
            Color(0xFFF2C866), Color(0xFFFFECA8), "EXCITER", "AIR", Icons.Filled.AutoAwesome, "BODY",
            Triple("WARM", "CRSP", "PRO"), LcdGlyphKind.EQ_CURVE, isLightDeck = true
        ),
        // === Grand FX Space & Dyn ===
        "GrandLimiterLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "LIMITER", "TRANSPARENT MASTER WALL",
            Color(0xFF4282E8), Color(0xFF1B52B0), Color(0xFF0E3070), Color(0xFF9AC2FF),
            Color(0xFF5C9BFF), Color(0xFFBCD8FF), "CEILING", "ISP", Icons.Filled.Shield, "AUTO",
            Triple("-0.1", "-0.3", "-1.0"), LcdGlyphKind.COMP_VU
        ),
        "GrandReverbLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "REVERB", "CATHEDRAL SPACE ENGINE",
            Color(0xFF389BFF), Color(0xFF1560C4), Color(0xFF0B3778), Color(0xFF8EC9FF),
            Color(0xFF52ADFF), Color(0xFFA8D8FF), "DECAY", "FRZ", Icons.Filled.Waves, "SHIM",
            Triple("HALL", "CHCH", "PLTE"), LcdGlyphKind.REVERB
        ),
        "GrandDelayLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "DELAY", "TEMPO-SYNC ECHO ENGINE",
            Color(0xFF2ED196), Color(0xFF119466), Color(0xFF085C3E), Color(0xFF90F5D0),
            Color(0xFF45E8AC), Color(0xFFA6FFDF), "DELAY TIME", "TAP", Icons.Filled.TouchApp, "PING",
            Triple("1/4", "1/8D", "1/16"), LcdGlyphKind.DELAY
        ),
        "GrandGateLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "NOISE GATE", "PRECISION EXPANDER",
            Color(0xFF3BB886), Color(0xFF1A8059), Color(0xFF0E4F36), Color(0xFF94E8C6),
            Color(0xFF4FD9A2), Color(0xFFAFFFE0), "THRESHOLD", "HOLD", Icons.Filled.Lock, "SC",
            Triple("OPEN", "AUTO", "SHUT"), LcdGlyphKind.FILTER_SWEEP
        ),
        "GrandStereoLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "STEREO", "MID-SIDE FIELD IMAGER",
            Color(0xFF2EC7C2), Color(0xFF128C87), Color(0xFF0A5754), Color(0xFF8CF2EE),
            Color(0xFF42E0DB), Color(0xFFA6FFFC), "WIDTH", "MONO", Icons.Filled.SurroundSound, "M/S",
            Triple("100", "150", "200"), LcdGlyphKind.STEREO
        ),
        "GrandChorusLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "CHORUS", "ANALOG BBD ENSEMBLE",
            Color(0xFF3BA8FF), Color(0xFF1A6FC9), Color(0xFF0E4482), Color(0xFF9AD1FF),
            Color(0xFF5CB8FF), Color(0xFFBDE0FF), "MOD DEPTH", "WIDE", Icons.Filled.Waves, "STER",
            Triple("DIM", "BBD", "RICH"), LcdGlyphKind.MOD_WAVE
        ),
        // === Console & Tune ===
        "VoxProLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "VOX PRO", "4-LANE VOCAL CONSOLE",
            Color(0xFFCF5CA8), Color(0xFF912E72), Color(0xFF571744), Color(0xFFFFA8E2),
            Color(0xFFE878C2), Color(0xFFFFC7EC), "CONSOLE", "WARM", Icons.Filled.Mic, "AUTO",
            Triple("DYN", "TONE", "SPC"), LcdGlyphKind.COMP_VU
        ),
        "GrandTunePlusFaceplate" to HDelayBandProfile(
            "Grand", "TUNE PLUS", "AUTO PITCH • VOCODER",
            Color(0xFF2AC997), Color(0xFF118C67), Color(0xFF095740), Color(0xFF8EF5D4),
            Color(0xFF45E8B5), Color(0xFFA8FFE3), "RETUNE", "KEY", Icons.Filled.MusicNote, "HARD",
            Triple("NAT", "HARD", "VOC"), LcdGlyphKind.HARMONY
        ),
        "GrandTuneProLuxuryFaceplate" to HDelayBandProfile(
            "Grand", "TUNE PRO", "MASTER PITCH SUITE",
            Color(0xFF36D9A3), Color(0xFF14996E), Color(0xFF0A5E43), Color(0xFF96FFE0),
            Color(0xFF52F2BE), Color(0xFFB2FFE8), "PITCH LOCK", "AUTO", Icons.Filled.Mic, "FMT",
            Triple("SOFT", "POP", "TRAP"), LcdGlyphKind.HARMONY
        )
    )
}
