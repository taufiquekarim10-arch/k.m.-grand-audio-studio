package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.FxPresetManager
import com.example.audio.FxType
import com.example.audio.TrackFxChain
import com.example.audio.UserFxPreset
import com.example.ui.theme.*
import kotlin.math.*

/**
 * Shared Emerald Luxury Marble backdrop used across Home/Hub, Onboarding, Mixer, Arrange,
 * and plugin sidebars. Zero bitmap memory overhead, razor-sharp at any resolution.
 */
@Composable
fun EmeraldMarbleSurface(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(Color(0xFF021611), Color(0xFF073126), Color(0xFF031B15))
            )
        )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            // Soft luminous emerald nebula glows
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF147258).copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(w * 0.25f, h * 0.18f),
                    radius = w * 0.48f
                ),
                radius = w * 0.48f,
                center = Offset(w * 0.25f, h * 0.18f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFD6AC58).copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(w * 0.78f, h * 0.72f),
                    radius = w * 0.42f
                ),
                radius = w * 0.42f,
                center = Offset(w * 0.78f, h * 0.72f)
            )
            // Subtle luxury diagonal marble veins
            val vein1 = Path().apply {
                moveTo(0f, h * 0.65f)
                cubicTo(w * 0.28f, h * 0.42f, w * 0.56f, h * 0.20f, w, h * 0.08f)
            }
            val vein2 = Path().apply {
                moveTo(w * 0.12f, h)
                cubicTo(w * 0.44f, h * 0.72f, w * 0.68f, h * 0.45f, w * 0.94f, 0f)
            }
            val vein3 = Path().apply {
                moveTo(0f, h * 0.18f)
                cubicTo(w * 0.35f, h * 0.32f, w * 0.60f, h * 0.85f, w, h * 0.78f)
            }
            drawPath(vein1, color = Color(0xFF39A988).copy(alpha = 0.14f), style = Stroke(2.4f))
            drawPath(vein2, color = Color(0xFFE7C272).copy(alpha = 0.10f), style = Stroke(1.6f))
            drawPath(vein3, color = Color(0xFF287D64).copy(alpha = 0.12f), style = Stroke(1.8f))
        }
        content()
    }
}

val GoldBorderBrush = Brush.linearGradient(
    colors = listOf(Color(0xFFF6DCA0), Color(0xFFC29542), Color(0xFFF0D28C), Color(0xFF8C6523))
)

val GoldButtonBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFFF7E0A3), Color(0xFFD5A64E), Color(0xFFB3822F))
)

val IvoryFaceplateBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFFFBF7EF), Color(0xFFF2E9D8), Color(0xFFE8DAC2))
)

/**
 * Metallic gold luxury pill button matching the Emerald Luxury Edition screenshots.
 */
@Composable
fun LuxuryGoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 32.dp,
    fontSize: Int = 11
) {
    Box(
        modifier = modifier
            .heightIn(min = height)
            .clip(RoundedCornerShape(8.dp))
            .background(GoldButtonBrush)
            .border(1.dp, Color(0xFFFFEBB8), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = SpaceGroteskFont,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize.sp,
            color = Color(0xFF1A1408),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Signature Emerald Left Sidebar shown in Grand Tune Pro, GTE, GGE, Grand Reverb,
 * Grand Delay, Grand Denoiser, Grand Gate, Grand Stereo, Grand Enhancer, Grand Chorus,
 * Grand Limiter, H-Delay, CLA-2A, CLA Effects, and VOX PRO.
 */
data class EmeraldPresetItem(
    val title: String,
    val subtitle: String,
    val badge: String = ""
)

data class FxPresetController(
    val fxType: FxType,
    val currentChain: TrackFxChain,
    val onUpdateFx: ((TrackFxChain) -> TrackFxChain) -> Unit,
    val onOpenBrowser: (() -> Unit)? = null
)

val LocalFxPresetController = compositionLocalOf<FxPresetController?> { null }

@Composable
fun EmeraldPluginSidebar(
    brandTitle: String,
    brandSubtitle: String,
    presets: List<EmeraldPresetItem>,
    selectedPresetIndex: Int,
    onSelectPreset: (Int) -> Unit,
    onSwitchListBrowse: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val controller = LocalFxPresetController.current
    val context = LocalContext.current

    val factoryPresets = remember(controller?.fxType) {
        controller?.let { FxPresetManager.factoryPresetsFor(it.fxType) }.orEmpty()
    }
    var userPresets by remember(controller?.fxType) {
        mutableStateOf(
            if (controller != null) FxPresetManager.loadUserPresets(context, controller.fxType)
            else emptyList()
        )
    }
    var activeFactoryIdx by remember(controller?.fxType, selectedPresetIndex) {
        mutableIntStateOf(selectedPresetIndex.coerceAtLeast(-1))
    }
    var activeUserId by remember(controller?.fxType) { mutableStateOf<String?>(null) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var newPresetName by remember { mutableStateOf("") }
    var sidebarSection by remember { mutableIntStateOf(0) } // 0 = Factory, 1 = My Presets

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF03231B), Color(0xFF06362B), Color(0xFF021A14))
                )
            )
            .border(width = 1.dp, brush = GoldBorderBrush, shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
            .padding(horizontal = 7.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Crowned Emerald Crest Emblem
        Canvas(modifier = Modifier.size(32.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val gem = Path().apply {
                moveTo(cx, cy - 12f)
                lineTo(cx + 10f, cy - 4f)
                lineTo(cx + 6.5f, cy + 11f)
                lineTo(cx - 6.5f, cy + 11f)
                lineTo(cx - 10f, cy - 4f)
                close()
            }
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFF2BF28A).copy(alpha = 0.45f), Color.Transparent)),
                radius = 17f,
                center = Offset(cx, cy)
            )
            drawPath(
                gem,
                brush = Brush.linearGradient(listOf(Color(0xFF6FFFB8), Color(0xFF0B9E5C), Color(0xFF044D2C)))
            )
            drawPath(gem, brush = GoldBorderBrush, style = Stroke(2.2f))
        }
        Text(
            text = brandTitle,
            fontFamily = PlayfairDisplayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp,
            color = AccentGoldBright,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = brandSubtitle,
            fontFamily = SpaceGroteskFont,
            fontSize = 6.8.sp,
            letterSpacing = 0.7.sp,
            color = AccentAmber.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(5.dp))

        // LIST / BROWS tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF021611))
                .border(0.75.dp, AccentAmberSoft.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(if (sidebarSection == 0) GoldButtonBrush else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)))
                    .clickable { sidebarSection = 0 },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "LIST",
                    fontFamily = SpaceGroteskFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.8.sp,
                    color = if (sidebarSection == 0) Color(0xFF1A1408) else AccentAmber
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(if (sidebarSection == 1) GoldButtonBrush else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)))
                    .clickable {
                        if (controller != null) sidebarSection = 1
                        else (onSwitchListBrowse)?.invoke()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (controller != null) "MINE (${userPresets.size})" else "BROWS",
                    fontFamily = SpaceGroteskFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 7.4.sp,
                    color = if (sidebarSection == 1) Color(0xFF1A1408) else AccentAmber,
                    maxLines = 1
                )
            }
        }

        Spacer(Modifier.height(5.dp))

        // Section Header + Real "+ Save" Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (sidebarSection == 0) "★ Factory" else "★ My Presets",
                fontFamily = SpaceGroteskFont,
                fontWeight = FontWeight.Bold,
                fontSize = 8.2.sp,
                color = AccentGoldBright,
                maxLines = 1
            )
            if (controller != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(GoldButtonBrush)
                        .border(0.75.dp, Color(0xFFFFEBB8), RoundedCornerShape(4.dp))
                        .clickable {
                            newPresetName = "${controller.fxType.shortName} ${userPresets.size + 1}"
                            showSaveDialog = true
                        }
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                        .testTag("fx_save_preset_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+ SAVE",
                        fontFamily = SpaceGroteskFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 6.8.sp,
                        color = Color(0xFF1A1408),
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))

        // Scrollable Preset Cards (Real Factory Presets OR Saved My Presets)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (sidebarSection == 0) {
                val itemsToShow = if (controller != null && factoryPresets.isNotEmpty()) {
                    factoryPresets.map { EmeraldPresetItem(it.name, it.subtitle) }
                } else {
                    presets
                }
                itemsToShow.forEachIndexed { idx, p ->
                    val selected = activeUserId == null && idx == activeFactoryIdx
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (selected) Brush.horizontalGradient(listOf(Color(0xFFE7C272), Color(0xFFC29542)))
                                else Brush.horizontalGradient(listOf(Color(0xFF093E31), Color(0xFF052820)))
                            )
                            .border(
                                0.85.dp,
                                if (selected) Color(0xFFFFEBB8) else AccentAmberSoft.copy(alpha = 0.45f),
                                RoundedCornerShape(6.dp)
                            )
                            .clickable {
                                activeFactoryIdx = idx
                                activeUserId = null
                                if (controller != null && idx < factoryPresets.size) {
                                    controller.onUpdateFx(factoryPresets[idx].apply)
                                }
                                onSelectPreset(idx)
                            }
                            .padding(horizontal = 6.dp, vertical = 4.5.dp)
                            .testTag("fx_factory_preset_$idx")
                    ) {
                        Column {
                            Text(
                                text = p.title,
                                fontFamily = SpaceGroteskFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                color = if (selected) Color(0xFF1A1408) else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = p.subtitle,
                                fontFamily = InterFont,
                                fontSize = 7.2.sp,
                                color = if (selected) Color(0xFF3B2D10) else TextSecondary.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else if (controller != null) {
                if (userPresets.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF052820))
                            .border(0.75.dp, AccentAmberSoft.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                            .clickable {
                                newPresetName = "${controller.fxType.shortName} 1"
                                showSaveDialog = true
                            }
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            "No saved presets",
                            fontSize = 8.5.sp,
                            color = TextSecondary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Text(
                            "Tap + SAVE above",
                            fontSize = 7.2.sp,
                            color = AccentAmber,
                            maxLines = 1
                        )
                    }
                } else {
                    userPresets.forEach { up ->
                        val selected = activeUserId == up.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (selected) Brush.horizontalGradient(listOf(Color(0xFFE7C272), Color(0xFFC29542)))
                                    else Brush.horizontalGradient(listOf(Color(0xFF0C4838), Color(0xFF062C23)))
                                )
                                .border(
                                    0.85.dp,
                                    if (selected) Color(0xFFFFEBB8) else AccentGreen.copy(alpha = 0.45f),
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable {
                                    activeUserId = up.id
                                    activeFactoryIdx = -1
                                    controller.onUpdateFx { chain ->
                                        FxPresetManager.applyUserPreset(controller.fxType, up, chain)
                                    }
                                }
                                .padding(start = 6.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = up.name,
                                    fontFamily = SpaceGroteskFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.8.sp,
                                    color = if (selected) Color(0xFF1A1408) else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Saved • Custom",
                                    fontFamily = InterFont,
                                    fontSize = 6.8.sp,
                                    color = if (selected) Color(0xFF3B2D10) else AccentGreen.copy(alpha = 0.85f),
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = "×",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color(0xFF5A1A14) else AccentRed,
                                modifier = Modifier
                                    .clickable {
                                        userPresets = FxPresetManager.deleteUserPreset(context, controller.fxType, up.id)
                                        if (activeUserId == up.id) activeUserId = null
                                    }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(3.dp))
        // Bottom Luxury Badge (tappable to jump to FX Browser if provided)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0xFF04221B))
                .border(0.75.dp, AccentAmberSoft.copy(alpha = 0.6f), RoundedCornerShape(5.dp))
                .clickable(enabled = onSwitchListBrowse != null || controller?.onOpenBrowser != null) {
                    (controller?.onOpenBrowser ?: onSwitchListBrowse)?.invoke()
                }
                .padding(horizontal = 5.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "EMERALD LUXURY",
                fontFamily = SpaceGroteskFont,
                fontWeight = FontWeight.Bold,
                fontSize = 6.8.sp,
                letterSpacing = 0.6.sp,
                color = AccentAmber,
                maxLines = 1
            )
        }
    }

    if (showSaveDialog && controller != null) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = ConsoleBase,
            titleContentColor = AccentGoldBright,
            textContentColor = TextPrimary,
            title = {
                Text(
                    "Save My Preset",
                    fontFamily = PlayfairDisplayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Hifadhi mipangilio yako ya sasa ya ${controller.fxType.shortName} ili uitumie tena wakati wowote.",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = newPresetName,
                        onValueChange = { newPresetName = it },
                        singleLine = true,
                        label = { Text("Jina la Preset", fontSize = 11.sp) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentGoldBright,
                            unfocusedBorderColor = BevelBorder.copy(alpha = 0.6f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedLabelColor = AccentAmber,
                            unfocusedLabelColor = TextMuted
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("fx_save_preset_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        userPresets = FxPresetManager.saveUserPreset(
                            context = context,
                            fx = controller.fxType,
                            name = newPresetName,
                            chain = controller.currentChain
                        )
                        activeUserId = userPresets.firstOrNull()?.id
                        activeFactoryIdx = -1
                        sidebarSection = 1
                        showSaveDialog = false
                    },
                    modifier = Modifier.testTag("fx_save_preset_confirm")
                ) {
                    Text("SAVE", color = AccentGoldBright, fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

/**
 * Horizontal segmented emerald-to-gold-to-red LED Output meter matching plugin headers/footers.
 */
@Composable
fun EmeraldHorizontalMeter(
    level: Float,
    label: String = "OUTPUT",
    darkText: Boolean = false,
    modifier: Modifier = Modifier
) {
    val dbText = if (level <= 0.004f) "-∞ dB" else "${String.format("%.1f", (20f * log10(level.coerceIn(0.001f, 1.2f))).coerceAtMost(0f))} dB"
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (darkText) Color(0xFFE7DEC9) else Color(0xFF041A14))
            .border(0.8.dp, if (darkText) IvoryBorder else AccentAmberSoft.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontFamily = SpaceGroteskFont,
            fontWeight = FontWeight.Bold,
            fontSize = 6.5.sp,
            color = if (darkText) IvoryTextDark else AccentAmber,
            maxLines = 1
        )
        Canvas(modifier = Modifier.width(64.dp).height(8.dp)) {
            val segs = 16
            val gap = 1.6f
            val sw = (size.width - gap * (segs - 1)) / segs
            val lit = (level.coerceIn(0f, 1f) * segs).roundToInt()
            for (i in 0 until segs) {
                val c = when {
                    i >= 13 -> Color(0xFFE54D42)
                    i >= 10 -> Color(0xFFFFC145)
                    else -> Color(0xFF2BF28A)
                }
                drawRoundRect(
                    color = if (i < lit) c else c.copy(alpha = 0.16f),
                    topLeft = Offset(i * (sw + gap), 0f),
                    size = Size(sw, size.height),
                    cornerRadius = CornerRadius(1.5f, 1.5f)
                )
            }
        }
        Text(
            text = dbText,
            fontFamily = JetBrainsMonoFont,
            fontSize = 7.sp,
            color = if (darkText) IvoryTextDark else LcdText,
            maxLines = 1
        )
    }
}

/**
 * Metallic Brushed Gold Rotary Knob with glowing luminous progress arc.
 * Zero horizontal overflow; smooth vertical drag.
 */
@Composable
fun LuxuryDialKnob(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChange: (Float) -> Unit,
    displayValue: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    ringColor: Color = AccentAmber,
    darkText: Boolean = false,
    fillCenter: Color = if (darkText) Color(0xFFF3E2D4) else Color(0xFF0A1D18)
) {
    val norm = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
    val latestValue by rememberUpdatedState(value)
    val latestOnChange by rememberUpdatedState(onValueChange)

    Column(
        modifier = modifier.widthIn(min = size + 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .pointerInput(valueRange) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        val span = valueRange.endInclusive - valueRange.start
                        val delta = (-drag.y + drag.x * 0.4f) / 140f * span
                        latestOnChange((latestValue + delta).coerceIn(valueRange.start, valueRange.endInclusive))
                    }
                }
                .pointerInput(valueRange) {
                    detectTapGestures(onDoubleTap = {
                        latestOnChange((valueRange.start + valueRange.endInclusive) * 0.5f)
                    })
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = this.size.minDimension / 2f
                val stroke = r * 0.14f
                val arcInset = stroke
                val arcSize = Size(this.size.width - arcInset * 2, this.size.height - arcInset * 2)

                // Track arc
                drawArc(
                    color = if (darkText) Color(0xFFD6C2B0) else Color(0xFF1E3730),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(arcInset, arcInset),
                    size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
                // Luminous active arc
                drawArc(
                    color = ringColor,
                    startAngle = 135f,
                    sweepAngle = 270f * norm,
                    useCenter = false,
                    topLeft = Offset(arcInset, arcInset),
                    size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
                // Brushed knob cap
                val innerR = r * 0.72f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            if (darkText) Color(0xFFFFF8F0) else Color(0xFF283A34),
                            fillCenter
                        )
                    ),
                    radius = innerR,
                    center = center
                )
                drawCircle(
                    brush = GoldBorderBrush,
                    radius = innerR,
                    center = center,
                    style = Stroke(1.8f)
                )
                // Indicator needle line
                val angleRad = Math.toRadians((135f + 270f * norm).toDouble())
                val p1 = Offset(
                    center.x + (innerR * 0.35f) * cos(angleRad).toFloat(),
                    center.y + (innerR * 0.35f) * sin(angleRad).toFloat()
                )
                val p2 = Offset(
                    center.x + (innerR * 0.88f) * cos(angleRad).toFloat(),
                    center.y + (innerR * 0.88f) * sin(angleRad).toFloat()
                )
                drawLine(color = ringColor, start = p1, end = p2, strokeWidth = 2.6f, cap = StrokeCap.Round)
            }
        }
        Spacer(Modifier.height(1.dp))
        Text(
            text = label,
            fontFamily = SpaceGroteskFont,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            color = if (darkText) IvoryTextDark else TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = displayValue,
            fontFamily = JetBrainsMonoFont,
            fontSize = 8.sp,
            color = if (darkText) Color(0xFF7D5324) else ringColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Luxury Gold Horizontal Pill Slider used on Grand Denoiser, Grand Gate, Grand Enhancer,
 * Grand Limiter, Grand Stereo, GTE Low/High Cut, and GGE Low/High Cut.
 */
@Composable
fun GoldHorizontalSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    trackColor: Color = Color(0xFF28332F),
    activeColor: Color = AccentAmber,
    height: Dp = 24.dp
) {
    val norm = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
    val latestOnChange by rememberUpdatedState(onValueChange)

    Box(
        modifier = modifier
            .height(height)
            .pointerInput(valueRange) {
                detectTapGestures { pos ->
                    val frac = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    latestOnChange(valueRange.start + frac * (valueRange.endInclusive - valueRange.start))
                }
            }
            .pointerInput(valueRange) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    latestOnChange(valueRange.start + frac * (valueRange.endInclusive - valueRange.start))
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val trackH = 5.dp.toPx()
            val pad = 7.dp.toPx()
            val usable = (size.width - pad * 2).coerceAtLeast(1f)
            val thumbX = pad + norm * usable

            // Groove
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(pad, cy - trackH / 2f),
                size = Size(usable, trackH),
                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
            )
            // Gold fill
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(AccentGoldDeep, activeColor, AccentGoldBright)),
                topLeft = Offset(pad, cy - trackH / 2f),
                size = Size((thumbX - pad).coerceAtLeast(0f), trackH),
                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
            )
            // Round brass/gold thumb
            val tr = 6.5.dp.toPx()
            drawCircle(color = Color.Black.copy(alpha = 0.45f), radius = tr + 1.5f, center = Offset(thumbX, cy + 1f))
            drawCircle(brush = GoldButtonBrush, radius = tr, center = Offset(thumbX, cy))
            drawCircle(color = Color(0xFFFFF0C8), radius = tr * 0.62f, center = Offset(thumbX, cy), style = Stroke(1.2f))
        }
    }
}

/**
 * Brushed Metallic Gold Capsule Vertical Fader used in the Emerald Luxury Mixer,
 * CLA Effects, Grand Chorus, and Grand Graphic EQ.
 */
@Composable
fun GoldCapsuleFader(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    capColorTop: Color = Color(0xFFF9E4AA),
    capColorBottom: Color = Color(0xFFB3822F),
    meterLevel: Float = 0f,
    showMeter: Boolean = true,
    trackAccent: Color = AccentGreen
) {
    val norm = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
    val latestOnChange by rememberUpdatedState(onValueChange)

    Box(
        modifier = modifier
            .widthIn(min = 32.dp)
            .pointerInput(valueRange) {
                detectTapGestures { pos ->
                    val frac = (1f - pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    latestOnChange(valueRange.start + frac * (valueRange.endInclusive - valueRange.start))
                }
            }
            .pointerInput(valueRange) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val frac = (1f - change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    latestOnChange(valueRange.start + frac * (valueRange.endInclusive - valueRange.start))
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val padY = 12.dp.toPx()
            val usableH = (h - padY * 2).coerceAtLeast(1f)
            val grooveX = if (showMeter) w * 0.34f else w * 0.5f

            // Center dark groove slot
            drawRoundRect(
                color = Color(0xFF041410),
                topLeft = Offset(grooveX - 2.5.dp.toPx(), padY),
                size = Size(5.dp.toPx(), usableH),
                cornerRadius = CornerRadius(3f, 3f)
            )
            // Subtle ticks
            for (t in 0..8) {
                val ty = padY + (t / 8f) * usableH
                drawLine(
                    color = AccentAmberSoft.copy(alpha = 0.25f),
                    start = Offset(grooveX - 8.dp.toPx(), ty),
                    end = Offset(grooveX - 4.dp.toPx(), ty),
                    strokeWidth = 1f
                )
            }
            // Active fill below thumb
            val capY = padY + (1f - norm) * usableH
            drawRoundRect(
                color = trackAccent.copy(alpha = 0.65f),
                topLeft = Offset(grooveX - 1.5.dp.toPx(), capY),
                size = Size(3.dp.toPx(), (padY + usableH - capY).coerceAtLeast(0f)),
                cornerRadius = CornerRadius(2f, 2f)
            )

            // Optional vertical emerald LED meter on the right
            if (showMeter) {
                val meterX = w * 0.72f
                val segs = 16
                val gap = 2f
                val segH = (usableH - gap * (segs - 1)) / segs
                val lit = (meterLevel.coerceIn(0f, 1f) * segs).roundToInt()
                for (i in 0 until segs) {
                    val sy = padY + usableH - (i + 1) * segH - i * gap
                    val c = when {
                        i >= 14 -> Color(0xFFE54D42)
                        i >= 11 -> Color(0xFFFFC145)
                        else -> Color(0xFF2BF28A)
                    }
                    drawRoundRect(
                        color = if (i < lit) c else c.copy(alpha = 0.14f),
                        topLeft = Offset(meterX, sy),
                        size = Size(5.dp.toPx(), segH),
                        cornerRadius = CornerRadius(1.5f, 1.5f)
                    )
                }
            }

            // Metallic gold capsule fader cap
            val capW = 18.dp.toPx()
            val capH = 26.dp.toPx()
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.50f),
                topLeft = Offset(grooveX - capW / 2f + 1.5f, capY - capH / 2f + 2.5f),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(capColorTop, capColorBottom, capColorTop)),
                topLeft = Offset(grooveX - capW / 2f, capY - capH / 2f),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFFFFF2C8).copy(alpha = 0.85f),
                topLeft = Offset(grooveX - capW / 2f, capY - capH / 2f),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                style = Stroke(1.2f)
            )
            // Center indicator notch
            drawLine(
                color = Color(0xFF2C1E05),
                start = Offset(grooveX - capW * 0.36f, capY),
                end = Offset(grooveX + capW * 0.36f, capY),
                strokeWidth = 2.2f
            )
        }
    }
}

/**
 * Vintage Cream Analog VU Needle Meter used inside the CLA-2A Optical Compressor.
 */
@Composable
fun VintageCreamVuMeter(
    grDb: Float, // negative or positive GR value
    label: String = "GR",
    modifier: Modifier = Modifier
) {
    val norm = (abs(grDb) / 14f).coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF1B1C1E))
            .border(2.dp, Color(0xFF45494E), RoundedCornerShape(6.dp))
            .padding(5.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(
                Brush.verticalGradient(listOf(Color(0xFFF3E9C9), Color(0xFFE6D6A8)))
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val pivotY = size.height * 1.12f
            val r = size.height * 0.90f
            // Scale arc
            drawArc(
                color = Color(0xFF2B2418),
                startAngle = 220f,
                sweepAngle = 72f,
                useCenter = false,
                topLeft = Offset(cx - r, pivotY - r),
                size = Size(r * 2, r * 2),
                style = Stroke(2.2f)
            )
            // Red zone
            drawArc(
                color = Color(0xFFD62828),
                startAngle = 292f,
                sweepAngle = 28f,
                useCenter = false,
                topLeft = Offset(cx - r, pivotY - r),
                size = Size(r * 2, r * 2),
                style = Stroke(3.2f)
            )
            // Ticks
            for (i in 0..8) {
                val deg = 220f + i * 12.5f
                val rad = Math.toRadians(deg.toDouble())
                val p1 = Offset(cx + (r - 6f) * cos(rad).toFloat(), pivotY + (r - 6f) * sin(rad).toFloat())
                val p2 = Offset(cx + (r + 5f) * cos(rad).toFloat(), pivotY + (r + 5f) * sin(rad).toFloat())
                drawLine(if (i >= 6) Color(0xFFD62828) else Color(0xFF2B2418), p1, p2, 1.8f)
            }
            // Needle
            val needleDeg = 224f + norm * 88f
            val nRad = Math.toRadians(needleDeg.toDouble())
            drawLine(
                color = Color(0xFFCC1F1F),
                start = Offset(cx, pivotY),
                end = Offset(cx + (r + 2f) * cos(nRad).toFloat(), pivotY + (r + 2f) * sin(nRad).toFloat()),
                strokeWidth = 2.6f,
                cap = StrokeCap.Round
            )
        }
        Text(
            text = label,
            fontFamily = SpaceGroteskFont,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            color = Color(0xFF3E3524),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp)
        )
    }
}

/**
 * Compact Gold/Emerald Toggle Chip for BYPASS / ON / FREEZE / MONO CHECK controls.
 */
@Composable
fun LuxuryTogglePill(
    text: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    activeBrush: Brush = Brush.horizontalGradient(listOf(Color(0xFF17D47A), Color(0xFF0A8E54))),
    darkPanel: Boolean = true
) {
    Box(
        modifier = modifier
            .heightIn(min = 26.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(
                if (active) activeBrush
                else Brush.horizontalGradient(
                    if (darkPanel) listOf(Color(0xFF0B2820), Color(0xFF071D17))
                    else listOf(Color(0xFFE7DEC9), Color(0xFFD9CBB0))
                )
            )
            .border(
                1.dp,
                if (active) Color(0xFF9EFFCA) else if (darkPanel) AccentAmberSoft.copy(alpha = 0.7f) else IvoryBorder,
                RoundedCornerShape(13.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = SpaceGroteskFont,
            fontWeight = FontWeight.Bold,
            fontSize = 8.5.sp,
            color = if (active) Color(0xFF062118) else if (darkPanel) TextPrimary else IvoryTextDark,
            maxLines = 1
        )
    }
}
