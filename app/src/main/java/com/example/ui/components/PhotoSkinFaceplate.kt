package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.*

/**
 * Lightweight LRU caches for photorealistic faceplate bitmaps and extracted rotating knob caps.
 * Ensures silky 60/120fps rotation of the REAL painted knob pixels directly from the artwork.
 */
private object PhotoSkinBitmapCache {
    private val faceplateCache = object : LruCache<Int, Bitmap>(4) {}
    private val knobCapCache = object : LruCache<String, ImageBitmap>(64) {}

    fun getFaceplate(context: Context, @DrawableRes resId: Int): Bitmap? {
        faceplateCache.get(resId)?.let { if (!it.isRecycled) return it }
        return runCatching {
            val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
            BitmapFactory.decodeResource(context.resources, resId, opts)?.also {
                faceplateCache.put(resId, it)
            }
        }.getOrNull()
    }

    fun getKnobCap(
        context: Context,
        @DrawableRes resId: Int,
        fx: Float,
        fy: Float,
        diameterFracOfMin: Float
    ): ImageBitmap? {
        val key = "$resId:${(fx * 1000).toInt()}:${(fy * 1000).toInt()}:${(diameterFracOfMin * 1000).toInt()}"
        knobCapCache.get(key)?.let { return it }
        val src = getFaceplate(context, resId) ?: return null
        val minDim = minOf(src.width, src.height).toFloat()
        val dPx = (minDim * diameterFracOfMin).toInt().coerceIn(24, minOf(src.width, src.height))
        val rPx = dPx / 2f
        val cx = (src.width * fx).toInt()
        val cy = (src.height * fy).toInt()

        val out = Bitmap.createBitmap(dPx, dPx, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(out)

        // Feathered circular mask so the rotating knob blends invisibly into its socket
        val maskPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                rPx, rPx, rPx,
                intArrayOf(0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0x00FFFFFF),
                floatArrayOf(0f, 0.88f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawCircle(rPx, rPx, rPx, maskPaint)

        val srcPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.FILTER_BITMAP_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        }
        val left = (cx - rPx).toInt()
        val top = (cy - rPx).toInt()
        val srcRect = android.graphics.Rect(left, top, left + dPx, top + dPx)
        val dstRect = android.graphics.Rect(0, 0, dPx, dPx)
        c.drawBitmap(src, srcRect, dstRect, srcPaint)

        val img = out.asImageBitmap()
        knobCapCache.put(key, img)
        return img
    }
}

/**
 * Renders the EXACT photorealistic FX faceplate at its TRUE natural aspect ratio (ZERO squashing
 * or distortion of knobs/labels/details!). Every painted knob physically rotates its own real
 * pixels when dragged — ZERO ugly glowing lines, arcs, dots, or wireframe boxes on top of the art.
 *
 * The real Factory Presets + persistent My Presets sidebar slides cleanly from the left edge via
 * a compact emerald-gold tab on phones (auto-open on wide tablets >= 920dp) so the plugin artwork
 * always claims maximum screen width & crisp clarity.
 */
@Composable
fun PhotoSkinPluginShell(
    @DrawableRes faceplateRes: Int,
    brandTitle: String,
    brandSubtitle: String,
    enabled: Boolean,
    accentColor: Color = AccentGoldBright,
    onToggleEnabled: () -> Unit,
    presets: List<EmeraldPresetItem> = emptyList(),
    selectedPresetIndex: Int = 0,
    onSelectPreset: (Int) -> Unit = {},
    outLevel: Float = 0f,
    modifier: Modifier = Modifier,
    overlays: @Composable PhotoSkinScope.() -> Unit
) {
    val context = LocalContext.current
    var activeLabel by remember { mutableStateOf<String?>(null) }
    var activeValue by remember { mutableStateOf<String?>(null) }
    var lastTouchTick by remember { mutableLongStateOf(0L) }
    var drawerOpen by remember { mutableStateOf(false) }

    // Pre-decode crisp faceplate bitmap once so real rotating knob caps extract instantaneously
    val faceplateBitmap = remember(faceplateRes) {
        PhotoSkinBitmapCache.getFaceplate(context, faceplateRes)
    }
    val painter = painterResource(id = faceplateRes)
    val naturalRatio = remember(faceplateBitmap, painter) {
        when {
            faceplateBitmap != null && faceplateBitmap.height > 0 ->
                faceplateBitmap.width.toFloat() / faceplateBitmap.height.toFloat()
            painter.intrinsicSize.height > 0f && painter.intrinsicSize.width.isFinite() ->
                painter.intrinsicSize.width / painter.intrinsicSize.height
            else -> 16f / 10f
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
                    colors = listOf(Color(0xFF062920), Color(0xFF02130E))
                )
            )
    ) {
        val wideTablet = maxWidth >= 920.dp
        val sidebarDocked = wideTablet

        Row(modifier = Modifier.fillMaxSize()) {
            if (sidebarDocked) {
                EmeraldPluginSidebar(
                    brandTitle = brandTitle,
                    brandSubtitle = brandSubtitle,
                    presets = presets,
                    selectedPresetIndex = selectedPresetIndex,
                    onSelectPreset = onSelectPreset,
                    modifier = Modifier.width(126.dp)
                )
            }

            // Faceplate stage — preserves EXACT natural aspect ratio so EVERY knob is a perfect circle
            // and EVERY tiny detail stays razor sharp without horizontal/vertical squashing!
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                val availW = maxWidth.value
                val availH = maxHeight.value
                val fitByHeightW = availH * naturalRatio
                val drawnW: Float
                val drawnH: Float
                if (fitByHeightW <= availW) {
                    drawnW = fitByHeightW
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
                    // Pristine original artwork at exact 1:1 proportions
                    Image(
                        painter = painter,
                        contentDescription = brandTitle,
                        contentScale = ContentScale.Fit,
                        alpha = if (enabled) 1f else 0.72f,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Interactive layer mapped pixel-for-pixel onto the undistorted image
                    val scope = remember(drawnW, drawnH, faceplateRes) {
                        PhotoSkinScope(
                            context = context,
                            faceplateRes = faceplateRes,
                            widthDp = drawnW,
                            heightDp = drawnH,
                            onHudUpdate = { lbl, value ->
                                activeLabel = lbl
                                activeValue = value
                                lastTouchTick = System.currentTimeMillis()
                            }
                        )
                    }
                    scope.overlays()

                    // Tiny unobtrusive bypass indicator only when plugin is off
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
                                text = "BYPASSED • TAP TO ENABLE",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFB4B4),
                                letterSpacing = 0.6.sp
                            )
                        }
                    }

                    // Clean floating live parameter HUD — ONLY visible while adjusting a control
                    androidx.compose.animation.AnimatedVisibility(
                        visible = activeLabel != null && activeValue != null,
                        enter = fadeIn(tween(100)),
                        exit = fadeOut(tween(180)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xE8041E17))
                                .border(1.dp, accentColor.copy(alpha = 0.9f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Text(
                                text = activeLabel.orEmpty(),
                                fontFamily = SpaceGroteskFont,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                letterSpacing = 0.7.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeValue.orEmpty(),
                                fontFamily = JetBrainsMonoFont,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Sleek collapsible PRESETS edge tab on phones so artwork gets 100% full width & clarity
        if (!sidebarDocked) {
            if (!drawerOpen) {
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xE6052D22), Color(0xE6021A14))
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = GoldBorderBrush,
                            shape = RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp)
                        )
                        .clickable { drawerOpen = true }
                        .padding(horizontal = 3.dp, vertical = 10.dp)
                        .testTag("photo_presets_tab"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = "Open Presets",
                        tint = AccentGoldBright,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "FX",
                        fontFamily = SpaceGroteskFont,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = AccentGoldBright,
                        letterSpacing = 0.4.sp
                    )
                }
            }

            // Dismiss scrim
            androidx.compose.animation.AnimatedVisibility(
                visible = drawerOpen,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(150))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x70000000))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { drawerOpen = false }
                )
            }

            // Sliding real Factory + My Presets drawer
            androidx.compose.animation.AnimatedVisibility(
                visible = drawerOpen,
                enter = slideInHorizontally(tween(200)) { -it },
                exit = slideOutHorizontally(tween(180)) { -it },
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Row(
                    modifier = Modifier.fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EmeraldPluginSidebar(
                        brandTitle = brandTitle,
                        brandSubtitle = brandSubtitle,
                        presets = presets,
                        selectedPresetIndex = selectedPresetIndex,
                        onSelectPreset = onSelectPreset,
                        modifier = Modifier
                            .width(138.dp)
                            .fillMaxHeight()
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
                            .background(Color(0xEE04281E))
                            .border(1.dp, GoldBorderBrush, RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
                            .clickable { drawerOpen = false }
                            .padding(horizontal = 3.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChevronLeft,
                            contentDescription = "Close Presets",
                            tint = AccentGoldBright,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

class PhotoSkinScope(
    private val context: Context,
    @DrawableRes private val faceplateRes: Int,
    val widthDp: Float,
    val heightDp: Float,
    val onHudUpdate: (label: String, valueText: String) -> Unit
) {
    /**
     * REAL hardware rotary knob: extracts the exact circular metallic/gold/black knob pixels
     * straight from the user's faceplate image and physically ROTATES THEM under your finger!
     * ZERO ugly fake wireframe arcs, ZERO floating indicator dots!
     *
     * For dials with digital text painted inside the center (e.g. "4.2s", "1/4 note", "25"),
     * pass [centerText] so the upright live number stays crisp while the outer painted ring spins.
     */
    @Composable
    fun Knob(
        fx: Float,
        fy: Float,
        sizeFrac: Float = 0.14f,
        label: String,
        value: Float,
        valueRange: ClosedFloatingPointRange<Float>,
        displayValue: String,
        accent: Color = AccentGoldBright,
        defaultValue: Float? = null,
        capScale: Float = 0.88f,
        centerText: String? = null,
        centerTextColor: Color = accent,
        centerBgColor: Color = Color(0xFF0B141A),
        centerDiskFrac: Float = 0.62f,
        onChange: (Float) -> Unit
    ) {
        val currentVal by rememberUpdatedState(value)
        val currentOnChange by rememberUpdatedState(onChange)
        val currentDisplay by rememberUpdatedState(displayValue)
        var dragging by remember { mutableStateOf(false) }

        val minDim = minOf(widthDp, heightDp)
        val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
        val norm = ((value - valueRange.start) / span).coerceIn(0f, 1f)
        val defVal = defaultValue ?: ((valueRange.start + valueRange.endInclusive) / 2f)
        val defaultNorm = ((defVal - valueRange.start) / span).coerceIn(0f, 1f)

        // Real rotation angle relative to the knob's painted resting orientation (0° when untouched!)
        val targetRotDeg = (norm - defaultNorm) * 260f
        val rotDeg by animateFloatAsState(
            targetValue = targetRotDeg,
            animationSpec = if (dragging) spring(stiffness = 1400f, dampingRatio = 1f)
            else spring(stiffness = 600f, dampingRatio = 0.85f),
            label = "knob_rot"
        )

        // Touch hit box (generous >= 38dp for comfortable fingers)
        val touchD = (minDim * sizeFrac).coerceAtLeast(38f)
        // Visual cap diameter extracted from photo (tight inside outer painted scale numbers!)
        val capFrac = (sizeFrac * capScale).coerceAtLeast(0.05f)
        val capD = (minDim * capFrac)

        val knobBitmap = remember(faceplateRes, fx, fy, capFrac) {
            PhotoSkinBitmapCache.getKnobCap(context, faceplateRes, fx, fy, capFrac)
        }

        val pxPerFull = with(LocalDensity.current) { 125.dp.toPx() }.coerceAtLeast(65f)

        Box(
            modifier = Modifier
                .offset(x = (widthDp * fx - touchD / 2f).dp, y = (heightDp * fy - touchD / 2f).dp)
                .size(touchD.dp)
                .clip(CircleShape)
                .pointerInput(label, valueRange) {
                    detectTapGestures(
                        onDoubleTap = {
                            currentOnChange(defVal)
                            onHudUpdate(label, currentDisplay)
                        },
                        onTap = { onHudUpdate(label, currentDisplay) }
                    )
                }
                .pointerInput(label, valueRange) {
                    detectDragGestures(
                        onDragStart = {
                            dragging = true
                            onHudUpdate(label, currentDisplay)
                        },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false }
                    ) { change, dragAmount ->
                        change.consume()
                        val delta = (-dragAmount.y / pxPerFull) * span
                        val next = (currentVal + delta).coerceIn(valueRange.start, valueRange.endInclusive)
                        currentOnChange(next)
                        onHudUpdate(label, currentDisplay)
                    }
                }
                .testTag("photo_knob_${label.lowercase().replace(' ', '_')}"),
            contentAlignment = Alignment.Center
        ) {
            // Subtle dark socket shadow ONLY once turned so the cap visibly seats inside its bezel
            if (abs(rotDeg) > 1.2f) {
                Canvas(modifier = Modifier.size(capD.dp)) {
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.50f),
                        radius = size.minDimension / 2f
                    )
                }
            }

            // THE REAL PAINTED KNOB FROM THE IMAGE, PHYSICALLY ROTATING!
            if (knobBitmap != null && abs(rotDeg) > 0.35f) {
                Image(
                    bitmap = knobBitmap,
                    contentDescription = label,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .size(capD.dp)
                        .clip(CircleShape)
                        .graphicsLayer {
                            rotationZ = rotDeg
                        }
                )
            }

            // For center-text digital dials (like "4.2s" or "1/4 note"), keep ONLY the inner center
            // value upright and seamlessly live-updating without ugly floating pills!
            if (centerText != null) {
                val diskD = capD * centerDiskFrac
                Box(
                    modifier = Modifier
                        .size(diskD.dp)
                        .clip(CircleShape)
                        .background(centerBgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = centerText,
                        fontFamily = PlayfairDisplayFont,
                        fontSize = (diskD * 0.25f).coerceIn(8f, 16f).sp,
                        fontWeight = FontWeight.Bold,
                        color = centerTextColor,
                        maxLines = 1
                    )
                }
            }

            // Ultra-subtle tactile specular ring ONLY while actively dragging (zero lines at rest!)
            if (dragging) {
                Canvas(modifier = Modifier.size((capD + 3f).dp)) {
                    drawCircle(
                        color = accent.copy(alpha = 0.45f),
                        radius = size.minDimension / 2f,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }
            }
        }
    }

    /**
     * Seamless vertical fader over painted hardware faders.
     * ZERO ugly permanent lines on top of the artwork! Only a refined subtle drag highlight
     * while the user is actively moving the fader + live HUD readout.
     */
    @Composable
    fun VerticalFader(
        fx: Float,
        fy: Float,
        wFrac: Float = 0.065f,
        hFrac: Float = 0.42f,
        label: String,
        value: Float,
        valueRange: ClosedFloatingPointRange<Float>,
        displayValue: String,
        accent: Color = AccentGoldBright,
        onChange: (Float) -> Unit
    ) {
        val currentVal by rememberUpdatedState(value)
        val currentOnChange by rememberUpdatedState(onChange)
        val currentDisplay by rememberUpdatedState(displayValue)
        var dragging by remember { mutableStateOf(false) }

        val w = (widthDp * wFrac).coerceAtLeast(30f)
        val h = (heightDp * hFrac).coerceAtLeast(56f)
        val norm = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
        val pxH = with(LocalDensity.current) { h.dp.toPx() }.coerceAtLeast(40f)

        Box(
            modifier = Modifier
                .offset(x = (widthDp * fx - w / 2f).dp, y = (heightDp * fy - h / 2f).dp)
                .size(width = w.dp, height = h.dp)
                .pointerInput(label, valueRange) {
                    detectTapGestures(onTap = { onHudUpdate(label, currentDisplay) })
                }
                .pointerInput(label, valueRange) {
                    detectDragGestures(
                        onDragStart = {
                            dragging = true
                            onHudUpdate(label, currentDisplay)
                        },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false }
                    ) { change, dragAmount ->
                        change.consume()
                        val span = valueRange.endInclusive - valueRange.start
                        val delta = (-dragAmount.y / pxH) * span
                        val next = (currentVal + delta).coerceIn(valueRange.start, valueRange.endInclusive)
                        currentOnChange(next)
                        onHudUpdate(label, currentDisplay)
                    }
                }
        ) {
            if (dragging) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val tx = size.width / 2f
                    val fillTop = size.height * (1f - norm)
                    drawLine(
                        color = accent.copy(alpha = 0.72f),
                        start = Offset(tx, size.height),
                        end = Offset(tx, fillTop),
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = accent,
                        radius = 4.5.dp.toPx(),
                        center = Offset(tx, fillTop.coerceIn(4f, size.height - 4f))
                    )
                }
            }
        }
    }

    /**
     * Seamless horizontal slider over painted hardware sliders.
     * ZERO ugly permanent lines at rest — pristine artwork until touched!
     */
    @Composable
    fun HorizontalSlider(
        fx: Float,
        fy: Float,
        wFrac: Float = 0.20f,
        hFrac: Float = 0.08f,
        label: String,
        value: Float,
        valueRange: ClosedFloatingPointRange<Float>,
        displayValue: String,
        accent: Color = AccentGoldBright,
        onChange: (Float) -> Unit
    ) {
        val currentVal by rememberUpdatedState(value)
        val currentOnChange by rememberUpdatedState(onChange)
        val currentDisplay by rememberUpdatedState(displayValue)
        var dragging by remember { mutableStateOf(false) }

        val w = (widthDp * wFrac).coerceAtLeast(52f)
        val h = (heightDp * hFrac).coerceAtLeast(28f)
        val norm = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
        val pxW = with(LocalDensity.current) { w.dp.toPx() }.coerceAtLeast(40f)

        Box(
            modifier = Modifier
                .offset(x = (widthDp * fx - w / 2f).dp, y = (heightDp * fy - h / 2f).dp)
                .size(width = w.dp, height = h.dp)
                .pointerInput(label, valueRange) {
                    detectTapGestures(onTap = { onHudUpdate(label, currentDisplay) })
                }
                .pointerInput(label, valueRange) {
                    detectDragGestures(
                        onDragStart = {
                            dragging = true
                            onHudUpdate(label, currentDisplay)
                        },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false }
                    ) { change, dragAmount ->
                        change.consume()
                        val span = valueRange.endInclusive - valueRange.start
                        val delta = (dragAmount.x / pxW) * span
                        val next = (currentVal + delta).coerceIn(valueRange.start, valueRange.endInclusive)
                        currentOnChange(next)
                        onHudUpdate(label, currentDisplay)
                    }
                }
        ) {
            if (dragging) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cy = size.height / 2f
                    val fillX = size.width * norm
                    drawLine(
                        color = accent.copy(alpha = 0.72f),
                        start = Offset(0f, cy),
                        end = Offset(fillX, cy),
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = accent,
                        radius = 4.5.dp.toPx(),
                        center = Offset(fillX.coerceIn(4f, size.width - 4f), cy)
                    )
                }
            }
        }
    }

    /**
     * Pure, borderless clickable hotspot mapped directly over painted hardware buttons/switches.
     * ZERO ugly boxes or outlines resting over the artwork! Shows a soft tactile shimmer on tap.
     */
    @Composable
    fun Hotspot(
        fx: Float,
        fy: Float,
        wFrac: Float = 0.09f,
        hFrac: Float = 0.08f,
        label: String,
        active: Boolean = false,
        accent: Color = AccentGoldBright,
        statusText: String? = null,
        onClick: () -> Unit
    ) {
        val w = (widthDp * wFrac).coerceAtLeast(34f)
        val h = (heightDp * hFrac).coerceAtLeast(26f)
        var flash by remember { mutableStateOf(false) }

        LaunchedEffect(flash) {
            if (flash) {
                delay(180L)
                flash = false
            }
        }

        Box(
            modifier = Modifier
                .offset(x = (widthDp * fx - w / 2f).dp, y = (heightDp * fy - h / 2f).dp)
                .size(width = w.dp, height = h.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (flash) accent.copy(alpha = 0.24f) else Color.Transparent)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    flash = true
                    onClick()
                    onHudUpdate(label, statusText ?: if (active) "OFF" else "ON")
                }
        )
    }

    /**
     * Seamless borderless live value readout embedded inside hardware LCD windows
     * (e.g. H-Delay orange display, Grand Limiter GR dial).
     */
    @Composable
    fun LivePill(
        fx: Float,
        fy: Float,
        text: String,
        accent: Color = AccentGoldBright,
        bgColor: Color = Color(0xF00A1412),
        fontSizeSp: Int = 10
    ) {
        val xDp = (widthDp * fx).dp
        val yDp = (heightDp * fy).dp
        Box(
            modifier = Modifier
                .offset(x = xDp - 36.dp, y = yDp - 12.dp)
                .widthIn(min = 72.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(bgColor)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                fontFamily = JetBrainsMonoFont,
                fontSize = fontSizeSp.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
            )
        }
    }

    /**
     * Smooth live animated red analog VU needle inside CLA-2A's cleaned cream VU meter window!
     */
    @Composable
    fun VuNeedle(
        fx: Float,
        fy: Float,
        wFrac: Float = 0.21f,
        hFrac: Float = 0.22f,
        grDb: Float
    ) {
        val w = (widthDp * wFrac).dp
        val h = (heightDp * hFrac).dp
        val targetDeflection = (abs(grDb) / 20f).coerceIn(0f, 1f)
        val deflection by animateFloatAsState(
            targetValue = targetDeflection,
            animationSpec = spring(stiffness = 180f, dampingRatio = 0.72f),
            label = "vu_needle"
        )
        Canvas(
            modifier = Modifier
                .offset(x = (widthDp * fx - w.value / 2f).dp, y = (heightDp * fy - h.value / 2f).dp)
                .size(w, h)
        ) {
            val pivot = Offset(size.width * 0.50f, size.height * 0.96f)
            val len = size.height * 0.80f
            // Rests near 0dB right side and deflects smoothly left with gain reduction
            val angleDeg = 22f - deflection * 62f
            val rad = Math.toRadians((angleDeg - 90f).toDouble()).toFloat()
            val tip = Offset(pivot.x + cos(rad) * len, pivot.y + sin(rad) * len)
            drawLine(
                color = Color(0xFFD62424),
                start = pivot,
                end = tip,
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = Color(0xFF1F1F1F),
                radius = 3.2.dp.toPx(),
                center = pivot
            )
        }
    }
}
