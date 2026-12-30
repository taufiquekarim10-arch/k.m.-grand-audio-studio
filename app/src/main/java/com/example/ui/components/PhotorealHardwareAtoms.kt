package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AccentGoldBright
import com.example.ui.theme.AccentRed
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.SpaceGroteskFont
import kotlinx.coroutines.delay
import kotlin.math.*

private object HardwareChassisBitmapCache {
    private val cache = object : LruCache<Int, Bitmap>(6) {}
    fun get(context: android.content.Context, @DrawableRes resId: Int): Bitmap? {
        cache.get(resId)?.let { if (!it.isRecycled) return it }
        return runCatching {
            BitmapFactory.decodeResource(context.resources, resId)?.also { cache.put(resId, it) }
        }.getOrNull()
    }
}

/**
 * Full-bleed aspect-ratio-locked photorealistic hardware chassis shell.
 * Designed for Sony Xperia 5 Mark III 21:9 landscape: NO permanent sidebar squeezing the panel!
 * Presets slide cleanly from a compact left-edge tab (auto-docked only on wide tablets >= 920dp).
 */
@Composable
fun HardwareChassisShell(
    @DrawableRes chassisRes: Int,
    brandTitle: String,
    brandSubtitle: String,
    enabled: Boolean,
    accentColor: Color = AccentGoldBright,
    onToggleEnabled: () -> Unit,
    presets: List<EmeraldPresetItem> = emptyList(),
    selectedPresetIndex: Int = 0,
    onSelectPreset: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    content: @Composable HardwareChassisScope.() -> Unit
) {
    val context = LocalContext.current
    var activeLabel by remember { mutableStateOf<String?>(null) }
    var activeValue by remember { mutableStateOf<String?>(null) }
    var lastTouchTick by remember { mutableLongStateOf(0L) }
    var drawerOpen by remember { mutableStateOf(false) }

    val bmp = remember(chassisRes) { HardwareChassisBitmapCache.get(context, chassisRes) }
    val painter = painterResource(id = chassisRes)
    val naturalRatio = remember(bmp, painter) {
        when {
            bmp != null && bmp.height > 0 -> bmp.width.toFloat() / bmp.height.toFloat()
            painter.intrinsicSize.height > 0f && painter.intrinsicSize.width.isFinite() ->
                painter.intrinsicSize.width / painter.intrinsicSize.height
            else -> 1376f / 768f
        }
    }

    LaunchedEffect(lastTouchTick) {
        if (lastTouchTick > 0L) {
            delay(1250L)
            activeLabel = null
            activeValue = null
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1A202D), Color(0xFF0B0E14))
                )
            )
    ) {
        val wideTablet = maxWidth >= 980.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (wideTablet) {
                EmeraldPluginSidebar(
                    brandTitle = brandTitle,
                    brandSubtitle = brandSubtitle,
                    presets = presets,
                    selectedPresetIndex = selectedPresetIndex,
                    onSelectPreset = onSelectPreset,
                    modifier = Modifier.width(126.dp)
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                val availW = maxWidth.value
                val availH = maxHeight.value
                val fitByH = availH * naturalRatio
                val drawnW: Float
                val drawnH: Float
                if (fitByH <= availW) {
                    drawnW = fitByH
                    drawnH = availH
                } else {
                    drawnW = availW
                    drawnH = availW / naturalRatio
                }

                Box(
                    modifier = Modifier
                        .size(width = drawnW.dp, height = drawnH.dp)
                        .clip(RoundedCornerShape(6.dp))
                ) {
                    Image(
                        painter = painter,
                        contentDescription = brandTitle,
                        contentScale = ContentScale.FillBounds,
                        alpha = if (enabled) 1f else 0.78f,
                        modifier = Modifier.fillMaxSize()
                    )

                    val scope = remember(drawnW, drawnH) {
                        HardwareChassisScope(
                            widthDp = drawnW,
                            heightDp = drawnH,
                            onHud = { lbl, value ->
                                activeLabel = lbl
                                activeValue = value
                                lastTouchTick = System.currentTimeMillis()
                            }
                        )
                    }
                    scope.content()

                    if (!enabled) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 6.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xD91B0A0A))
                                .border(1.dp, AccentRed, RoundedCornerShape(10.dp))
                                .clickable { onToggleEnabled() }
                                .padding(horizontal = 10.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "BYPASSED • TAP POWER",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFB4B4),
                                letterSpacing = 0.6.sp
                            )
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = activeLabel != null && activeValue != null,
                        enter = fadeIn(tween(90)),
                        exit = fadeOut(tween(180)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xEB111622))
                                .border(1.dp, accentColor.copy(alpha = 0.9f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Text(
                                text = activeLabel.orEmpty(),
                                fontFamily = SpaceGroteskFont,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeValue.orEmpty(),
                                fontFamily = JetBrainsMonoFont,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Sleek collapsible edge tab on phones (gives full Xperia 5 III screen width to the hardware!)
        if (!wideTablet) {
            if (!drawerOpen) {
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xE8222938), Color(0xE8141822))))
                        .border(1.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
                        .clickable { drawerOpen = true }
                        .padding(horizontal = 3.dp, vertical = 10.dp)
                        .testTag("hw_presets_tab"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = "Open Presets", tint = AccentGoldBright, modifier = Modifier.size(14.dp))
                    Text("FX", fontFamily = SpaceGroteskFont, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = AccentGoldBright)
                }
            }

            AnimatedVisibility(visible = drawerOpen, enter = fadeIn(tween(150)), exit = fadeOut(tween(150))) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x70000000))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { drawerOpen = false }
                )
            }

            AnimatedVisibility(
                visible = drawerOpen,
                enter = slideInHorizontally(tween(200)) { -it },
                exit = slideOutHorizontally(tween(180)) { -it },
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Row(modifier = Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                    EmeraldPluginSidebar(
                        brandTitle = brandTitle,
                        brandSubtitle = brandSubtitle,
                        presets = presets,
                        selectedPresetIndex = selectedPresetIndex,
                        onSelectPreset = onSelectPreset,
                        modifier = Modifier.width(138.dp).fillMaxHeight()
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
                            .background(Color(0xEE1A202D))
                            .border(1.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
                            .clickable { drawerOpen = false }
                            .padding(horizontal = 3.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = "Close Presets", tint = AccentGoldBright, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

class HardwareChassisScope(
    val widthDp: Float,
    val heightDp: Float,
    val onHud: (label: String, value: String) -> Unit
) {
    /**
     * Museum-grade 3D glossy black bakelite rotary knob (directly matching Klanghelm MJUC jr.!).
     * Casts realistic soft drop shadow, glossy domed specular highlight, subtle edge chamfer,
     * and crisp engraved pointer line rotating smoothly at 120fps.
     */
    @Composable
    fun GlossyBakeliteKnob(
        fx: Float,
        fy: Float,
        diamFracH: Float,
        label: String,
        value: Float,
        valueRange: ClosedFloatingPointRange<Float>,
        displayValue: String,
        defaultValue: Float = (valueRange.start + valueRange.endInclusive) / 2f,
        pointerColor: Color = Color(0xFFF4F6F8),
        accentGlow: Color? = null,
        onChange: (Float) -> Unit
    ) {
        val currentVal by rememberUpdatedState(value)
        val currentOnChange by rememberUpdatedState(onChange)
        val currentDisplay by rememberUpdatedState(displayValue)
        var dragging by remember { mutableStateOf(false) }

        val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-4f)
        val norm = ((value - valueRange.start) / span).coerceIn(0f, 1f)
        val targetDeg = -135f + norm * 270f
        val angleDeg by animateFloatAsState(
            targetValue = targetDeg,
            animationSpec = if (dragging) spring(stiffness = 1400f, dampingRatio = 1f)
            else spring(stiffness = 500f, dampingRatio = 0.85f),
            label = "bakelite_angle"
        )
        val knobD = (heightDp * diamFracH).coerceAtLeast(36f)
        val pxPerFull = with(LocalDensity.current) { 128.dp.toPx() }.coerceAtLeast(64f)

        Box(
            modifier = Modifier
                .offset(x = (widthDp * fx - knobD / 2f).dp, y = (heightDp * fy - knobD / 2f).dp)
                .size(knobD.dp)
                .pointerInput(label, valueRange) {
                    detectTapGestures(
                        onDoubleTap = {
                            currentOnChange(defaultValue)
                            onHud(label, currentDisplay)
                        },
                        onTap = { onHud(label, currentDisplay) }
                    )
                }
                .pointerInput(label, valueRange) {
                    detectDragGestures(
                        onDragStart = { dragging = true; onHud(label, currentDisplay) },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false }
                    ) { change, dragAmount ->
                        change.consume()
                        val delta = (-dragAmount.y / pxPerFull) * span
                        val next = (currentVal + delta).coerceIn(valueRange.start, valueRange.endInclusive)
                        currentOnChange(next)
                        onHud(label, currentDisplay)
                    }
                }
                .testTag("hw_knob_${label.lowercase().replace(' ', '_')}"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val c = Offset(r, r)

                // Soft angled studio drop shadow on steel faceplate
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xB8000000), Color(0x55000000), Color.Transparent),
                        center = Offset(c.x + r * 0.08f, c.y + r * 0.14f),
                        radius = r * 1.08f
                    ),
                    radius = r * 1.05f,
                    center = Offset(c.x + r * 0.06f, c.y + r * 0.12f)
                )

                // Optional subtle accent halo on hover/drag
                if (dragging && accentGlow != null) {
                    drawCircle(
                        color = accentGlow.copy(alpha = 0.45f),
                        radius = r * 0.99f,
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                }

                // Outer fluted/stepped bakelite skirt
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF282B30), Color(0xFF101215), Color(0xFF040506)),
                        center = Offset(c.x - r * 0.25f, c.y - r * 0.28f),
                        radius = r * 1.15f
                    ),
                    radius = r * 0.92f,
                    center = c
                )

                // Machined thin rim specular highlight
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color(0x55FFFFFF), Color(0x10FFFFFF), Color(0x38000000),
                            Color(0x28FFFFFF), Color(0x55FFFFFF)
                        ),
                        center = c
                    ),
                    radius = r * 0.89f,
                    center = c,
                    style = Stroke(width = 1.1.dp.toPx())
                )

                // Deep domed glossy black bakelite body
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF3E4248), Color(0xFF1B1D21), Color(0xFF0A0B0D), Color(0xFF050607)),
                        center = Offset(c.x - r * 0.30f, c.y - r * 0.32f),
                        radius = r * 0.98f
                    ),
                    radius = r * 0.84f,
                    center = c
                )

                // Iconic upper-left softbox studio gloss crescent (gives real MJUC wet-bakelite sheen!)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x6EFFFFFF), Color(0x1CFFFFFF), Color.Transparent),
                        center = Offset(c.x - r * 0.34f, c.y - r * 0.36f),
                        radius = r * 0.44f
                    ),
                    radius = r * 0.42f,
                    center = Offset(c.x - r * 0.30f, c.y - r * 0.32f)
                )

                // Subtle warm bottom-right bounce reflection
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x20FFDFB0), Color.Transparent),
                        center = Offset(c.x + r * 0.36f, c.y + r * 0.36f),
                        radius = r * 0.40f
                    ),
                    radius = r * 0.38f,
                    center = Offset(c.x + r * 0.32f, c.y + r * 0.32f)
                )

                // Crisp engraved white pointer line rotating smoothly
                rotate(degrees = angleDeg, pivot = c) {
                    val tipY = c.y - r * 0.81f
                    val innerY = c.y - r * 0.24f
                    drawLine(
                        color = Color(0x66000000),
                        start = Offset(c.x + 1.1.dp.toPx(), innerY + 1.dp.toPx()),
                        end = Offset(c.x + 1.1.dp.toPx(), tipY + 1.dp.toPx()),
                        strokeWidth = (r * 0.085f).coerceIn(2.2.dp.toPx(), 4.2.dp.toPx()),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = pointerColor,
                        start = Offset(c.x, innerY),
                        end = Offset(c.x, tipY),
                        strokeWidth = (r * 0.072f).coerceIn(2.dp.toPx(), 3.6.dp.toPx()),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }

    /**
     * Smooth analog VU meter needle with subtle shadow cast onto the backlit cream scale.
     */
    @Composable
    fun AnalogVuNeedle(
        fx: Float,
        fy: Float,
        wFrac: Float,
        hFrac: Float,
        grDb: Float,
        level: Float = 0f,
        showReduction: Boolean = true,
        needleColor: Color = Color(0xFF1A1715)
    ) {
        val w = (widthDp * wFrac).dp
        val h = (heightDp * hFrac).dp
        // Rests pointing straight at 0 dB (~2° left of right-red arc) when GR=0, sweeps smoothly left under compression
        val targetDefl = if (showReduction) {
            (0.70f - (abs(grDb).coerceIn(0f, 20f) / 20f) * 0.65f).coerceIn(0.05f, 0.96f)
        } else {
            (0.08f + level.coerceIn(0f, 1f) * 0.85f).coerceIn(0.05f, 0.96f)
        }
        val defl by animateFloatAsState(
            targetValue = targetDefl,
            animationSpec = spring(stiffness = 190f, dampingRatio = 0.68f),
            label = "hw_vu_needle"
        )
        Canvas(
            modifier = Modifier
                .offset(x = (widthDp * fx - w.value / 2f).dp, y = (heightDp * fy - h.value / 2f).dp)
                .size(w, h)
        ) {
            val pivot = Offset(size.width * 0.50f, size.height * 1.06f)
            val len = size.height * 0.90f
            val angleDeg = -34f + defl * 68f
            val rad = Math.toRadians((angleDeg - 90f).toDouble()).toFloat()
            val tip = Offset(pivot.x + cos(rad) * len, pivot.y + sin(rad) * len)

            // Subtle shadow on cream dial
            drawLine(
                color = Color(0x2E3A2610),
                start = Offset(pivot.x + 2.dp.toPx(), pivot.y + 1.5.dp.toPx()),
                end = Offset(tip.x + 2.dp.toPx(), tip.y + 1.5.dp.toPx()),
                strokeWidth = 2.0.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Razor-sharp tapering analog needle
            drawLine(
                color = needleColor,
                start = pivot,
                end = tip,
                strokeWidth = 1.65.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }

    /**
     * Tactile 3-position horizontal metal toggle lever (FAST | SLOW | AUTO) for MJUC slot.
     */
    @Composable
    fun ThreeWayMetalSwitch(
        fx: Float,
        fy: Float,
        wFrac: Float,
        hFrac: Float,
        selectedIndex: Int,
        labels: List<String> = listOf("FAST", "SLOW", "AUTO"),
        onSelect: (Int) -> Unit
    ) {
        val w = (widthDp * wFrac).dp
        val h = (heightDp * hFrac).dp
        val thumbFrac by animateFloatAsState(
            targetValue = when (selectedIndex.coerceIn(0, 2)) { 0 -> 0.16f; 1 -> 0.50f; else -> 0.84f },
            animationSpec = spring(stiffness = 700f, dampingRatio = 0.8f),
            label = "switch_pos"
        )
        Box(
            modifier = Modifier
                .offset(x = (widthDp * fx - w.value / 2f).dp, y = (heightDp * fy - h.value / 2f).dp)
                .size(w, h)
                .clip(RoundedCornerShape(4.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF0A0C0E), Color(0xFF1A1E22), Color(0xFF0C0E11))))
                .border(0.9.dp, Color(0xFF3E454C), RoundedCornerShape(4.dp))
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val next = ((offset.x / size.width) * 3f).toInt().coerceIn(0, 2)
                        onSelect(next)
                        onHud("TIME CONSTANTS", labels[next])
                    }
                }
                .testTag("hw_time_switch")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val tw = size.width * 0.25f
                val tx = size.width * thumbFrac - tw / 2f
                // Raised glossy black/chrome slider thumb with center grip ridges
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color(0xFF121518), Color(0xFF4F565E), Color(0xFF1C2025), Color(0xFF0D0F12)),
                        startX = tx,
                        endX = tx + tw
                    ),
                    topLeft = Offset(tx, 2.dp.toPx()),
                    size = Size(tw, size.height - 4.dp.toPx()),
                    cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
                )
                for (g in -1..1) {
                    val lx = tx + tw / 2f + g * 3.dp.toPx()
                    drawLine(
                        Color(0x99DDE3E8),
                        Offset(lx, 4.dp.toPx()),
                        Offset(lx, size.height - 4.dp.toPx()),
                        0.9.dp.toPx()
                    )
                }
            }
        }
    }

    /**
     * Glowing glass ruby-red pilot-light jewel button (seated inside chrome bezel).
     */
    @Composable
    fun PilotJewelPower(
        fx: Float,
        fy: Float,
        diamFracH: Float,
        enabled: Boolean,
        onToggle: () -> Unit
    ) {
        val d = (heightDp * diamFracH).coerceAtLeast(24f)
        Box(
            modifier = Modifier
                .offset(x = (widthDp * fx - d / 2f).dp, y = (heightDp * fy - d / 2f).dp)
                .size(d.dp)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    onToggle()
                    onHud("POWER", if (enabled) "BYPASS" else "ON")
                }
                .testTag("hw_power_jewel"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val c = Offset(r, r)
                if (enabled) {
                    // Warm ruby outer halo
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xBBFF3B1F), Color(0x44FF1E00), Color.Transparent),
                            center = c,
                            radius = r * 1.15f
                        ),
                        radius = r * 1.1f,
                        center = c
                    )
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = if (enabled) {
                            listOf(Color(0xFFFFD8A8), Color(0xFFFF4B1F), Color(0xFFA80E08), Color(0xFF3A0404))
                        } else {
                            listOf(Color(0xFF423636), Color(0xFF211717), Color(0xFF100B0B))
                        },
                        center = Offset(c.x - r * 0.16f, c.y - r * 0.18f),
                        radius = r * 0.72f
                    ),
                    radius = r * 0.62f,
                    center = c
                )
                // Glass jewel specular dot
                drawCircle(
                    color = if (enabled) Color(0xD9FFFFFF) else Color(0x44FFFFFF),
                    radius = r * 0.16f,
                    center = Offset(c.x - r * 0.22f, c.y - r * 0.22f)
                )
            }
        }
    }

    /**
     * Recessed dark pill digital readout matching the slots below MJUC knobs.
     */
    @Composable
    fun RecessedReadout(
        fx: Float,
        fy: Float,
        wDp: Float,
        hDp: Float,
        text: String,
        textColor: Color = Color(0xFFD6E0E8)
    ) {
        Box(
            modifier = Modifier
                .offset(x = (widthDp * fx - wDp / 2f).dp, y = (heightDp * fy - hDp / 2f).dp)
                .size(wDp.dp, hDp.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFF111518))
                .border(0.6.dp, Color(0xFF39424B), RoundedCornerShape(3.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                fontFamily = JetBrainsMonoFont,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                maxLines = 1
            )
        }
    }

    /**
     * Positioned child box using normalized image fractions (0f..1f).
     */
    @Composable
    fun Region(
        x0: Float,
        y0: Float,
        x1: Float,
        y1: Float,
        content: @Composable BoxScope.() -> Unit
    ) {
        val w = widthDp * (x1 - x0)
        val h = heightDp * (y1 - y0)
        Box(
            modifier = Modifier
                .offset(x = (widthDp * x0).dp, y = (heightDp * y0).dp)
                .size(w.dp, h.dp),
            content = content
        )
    }
}
