package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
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
        modifier = modifier.background(Color(0xFF282D33))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF30363E),
                        Color(0xFF282D33),
                        Color(0xFF22262B)
                    )
                )
            )
            // Subtle FL Desktop matte brushed panel sheen
            drawLine(
                color = Color(0x14FFFFFF),
                start = Offset(0f, 1f),
                end = Offset(w, 1f),
                strokeWidth = 1f
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x14FF8C24), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.12f),
                    radius = w * 0.55f
                ),
                size = Size(w, h)
            )
        }
        content()
    }
}

val GoldBorderBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF6B7683), Color(0xFF454E58), Color(0xFF5D6773), Color(0xFF313840))
)

val GoldButtonBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFFFFA547), Color(0xFFEB7D1C), Color(0xFFC9600E))
)

val IvoryFaceplateBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFFFBF7EF), Color(0xFFF2E9D8), Color(0xFFE8DAC2))
)

val IvoryFaceplateVeilBrush = Brush.verticalGradient(
    colors = listOf(Color(0x8CFBF7EF), Color(0x78F2E9D8), Color(0x88E8DAC2))
)

/**
 * FL Studio Desktop beveled tangerine orange action button.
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
            .clip(RoundedCornerShape(4.dp))
            .background(GoldButtonBrush)
            .border(1.dp, Color(0xFFFFC280), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = SpaceGroteskFont,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize.sp,
            color = Color(0xFF1A1106),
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

    var factoryExpanded by remember { mutableStateOf(true) }
    var drawerExpanded by remember(controller?.fxType) { mutableStateOf(false) }

    val activeBrush = Brush.horizontalGradient(
        listOf(Color(0xFFFF9830), Color(0xFFE06E12))
    )
    val darkCardBrush = Brush.horizontalGradient(
        listOf(Color(0xFF343B43), Color(0xFF2B3138))
    )

    if (!drawerExpanded) {
        Column(
            modifier = Modifier
                .width(18.dp)
                .fillMaxHeight()
                .background(Brush.verticalGradient(listOf(Color(0xFF30363D), Color(0xFF23282E))))
                .border(0.8.dp, Color(0xFF4B5560))
                .clickable { drawerExpanded = true }
                .padding(vertical = 6.dp)
                .testTag("fx_presets_drawer_toggle"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = "Open Presets",
                tint = Color(0xFFFF9830),
                modifier = Modifier.size(13.dp)
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                "PRESETS".forEach { ch ->
                    Text(
                        text = ch.toString(),
                        fontFamily = SpaceGroteskFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 6.2.sp,
                        lineHeight = 7.sp,
                        color = Color(0xFFC5CFD8)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF8C24))
            )
        }
    } else {
    Box(
        modifier = modifier
            .width(128.dp)
            .fillMaxHeight()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF2D333A), Color(0xFF262B31), Color(0xFF20252A))
                )
            )
            .border(width = 1.dp, color = Color(0xFF47505B), shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp))
            .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 5.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.Start
        ) {
            // Clean FL Studio Desktop browser header (no crest, crisp orange dot + title)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF3A424B))
                    .border(0.7.dp, Color(0xFF535E6A), RoundedCornerShape(3.dp))
                    .padding(horizontal = 5.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF8C24))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = brandTitle,
                        fontFamily = SpaceGroteskFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.6.sp,
                        lineHeight = 9.5.sp,
                        color = Color(0xFFEDF1F5),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = brandSubtitle,
                        fontFamily = InterFont,
                        fontSize = 5.8.sp,
                        letterSpacing = 0.4.sp,
                        color = Color(0xFFFFB45C),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFF292E34))
                        .clickable { drawerExpanded = false },
                    contentAlignment = Alignment.Center
                ) {
                    Text("‹", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFF9830))
                }
            }

            Spacer(Modifier.height(4.dp))

            // Compact FL Browser tabs: PRESETS / MY
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF1A1E22))
                    .border(0.8.dp, Color(0xFF47505B), RoundedCornerShape(3.dp))
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(
                            if (sidebarSection == 0) activeBrush
                            else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                        )
                        .clickable { sidebarSection = 0 },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "PRESETS",
                        fontFamily = SpaceGroteskFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 6.5.sp,
                        letterSpacing = 0.3.sp,
                        color = if (sidebarSection == 0) Color(0xFF191005) else TextSecondary,
                        maxLines = 1
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .background(
                            if (sidebarSection == 1) activeBrush
                            else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                        )
                        .clickable {
                            if (controller != null) sidebarSection = 1
                            else (onSwitchListBrowse)?.invoke()
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.FolderOpen,
                        contentDescription = null,
                        tint = if (sidebarSection == 1) Color(0xFF191005) else AccentAmber,
                        modifier = Modifier.size(9.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        "USER",
                        fontFamily = SpaceGroteskFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 6.5.sp,
                        color = if (sidebarSection == 1) Color(0xFF191005) else TextSecondary,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.height(3.dp))

            // Factory Presets folder row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(2.dp))
                    .border(0.6.dp, Color(0xFF47505B), RoundedCornerShape(2.dp))
                    .background(Color(0xFF31373E))
                    .clickable {
                        sidebarSection = 0
                        factoryExpanded = !factoryExpanded
                    }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Factory",
                    fontFamily = SpaceGroteskFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 7.4.sp,
                    color = TextPrimary,
                    maxLines = 1
                )
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = AccentAmber,
                    modifier = Modifier.size(11.dp)
                )
            }

            Spacer(Modifier.height(2.dp))

            // User presets + crisp save button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(2.dp))
                    .border(0.6.dp, Color(0xFF47505B), RoundedCornerShape(2.dp))
                    .background(Color(0xFF31373E))
                    .clickable { sidebarSection = 1 }
                    .padding(start = 4.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Saved (${userPresets.size})",
                    fontFamily = SpaceGroteskFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 7.2.sp,
                    color = TextSecondary,
                    maxLines = 1
                )
                if (controller != null) {
                    Box(
                        modifier = Modifier
                            .size(15.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0xFF424A53))
                            .border(0.8.dp, AccentAmber, RoundedCornerShape(2.dp))
                            .clickable {
                                newPresetName = "${controller.fxType.shortName} ${userPresets.size + 1}"
                                showSaveDialog = true
                            }
                            .testTag("fx_save_preset_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+",
                            fontSize = 10.sp,
                            lineHeight = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentAmber
                        )
                    }
                }
            }

            Spacer(Modifier.height(3.dp))

            // Scrollable FL Studio Browser Preset Rows
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.5.dp)
            ) {
                if (sidebarSection == 0 && factoryExpanded) {
                    val itemsToShow = if (controller != null && factoryPresets.isNotEmpty()) {
                        factoryPresets.map { EmeraldPresetItem(it.name, it.subtitle) }
                    } else {
                        presets
                    }
                    itemsToShow.forEachIndexed { idx, p ->
                        val selected = activeUserId == null && idx == activeFactoryIdx
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (selected) activeBrush else darkCardBrush)
                                .border(
                                    width = if (selected) 1.dp else 0.7.dp,
                                    color = if (selected) Color(0xFFFFC580) else Color(0xFF464F5A),
                                    shape = RoundedCornerShape(3.dp)
                                )
                                .clickable {
                                    activeFactoryIdx = idx
                                    activeUserId = null
                                    if (controller != null && idx < factoryPresets.size) {
                                        controller.onUpdateFx(factoryPresets[idx].apply)
                                    }
                                    onSelectPreset(idx)
                                }
                                .padding(horizontal = 4.dp, vertical = 3.5.dp)
                                .testTag("fx_factory_preset_$idx"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = p.title,
                                    fontFamily = SpaceGroteskFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 7.6.sp,
                                    lineHeight = 8.5.sp,
                                    color = if (selected) Color(0xFF1A1105) else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = p.subtitle,
                                    fontFamily = InterFont,
                                    fontSize = 6.2.sp,
                                    lineHeight = 7.sp,
                                    color = if (selected) Color(0xFF3E260A) else TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = null,
                                tint = if (selected) Color(0xFF2D1905) else AccentAmber.copy(alpha = 0.8f),
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                } else if (controller != null) {
                    if (userPresets.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(darkCardBrush)
                                .border(0.75.dp, Color(0x88C79F4F), RoundedCornerShape(4.dp))
                                .clickable {
                                    newPresetName = "${controller.fxType.shortName} 1"
                                    showSaveDialog = true
                                }
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                "No saved presets",
                                fontSize = 8.sp,
                                color = Color(0xFFE7D3A3),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                "Tap + to save yours",
                                fontSize = 6.8.sp,
                                color = AccentGoldBright,
                                maxLines = 1
                            )
                        }
                    } else {
                        userPresets.forEach { up ->
                            val selected = activeUserId == up.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (selected) activeBrush else darkCardBrush)
                                    .border(
                                        width = if (selected) 1.dp else 0.7.dp,
                                        color = if (selected) Color(0xFFFFC580) else AccentGreen.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(3.dp)
                                    )
                                    .clickable {
                                        activeUserId = up.id
                                        activeFactoryIdx = -1
                                        controller.onUpdateFx { chain ->
                                            FxPresetManager.applyUserPreset(controller.fxType, up, chain)
                                        }
                                    }
                                    .padding(start = 4.dp, end = 3.dp, top = 3.dp, bottom = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = up.name,
                                        fontFamily = SpaceGroteskFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 7.6.sp,
                                        color = if (selected) Color(0xFF1A1105) else TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "User",
                                        fontFamily = InterFont,
                                        fontSize = 6.2.sp,
                                        color = if (selected) Color(0xFF3E260A) else AccentGreen,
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF20252A))
                    .clickable(enabled = onSwitchListBrowse != null || controller?.onOpenBrowser != null) {
                        (controller?.onOpenBrowser ?: onSwitchListBrowse)?.invoke()
                    }
                    .padding(vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "ALL FX BROWSER",
                    fontFamily = SpaceGroteskFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 6.sp,
                    letterSpacing = 0.5.sp,
                    color = AccentAmber,
                    maxLines = 1
                )
            }
        }
    }
    }

    if (showSaveDialog && controller != null) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = Color(0xFF2B3138),
            titleContentColor = Color(0xFFFFA040),
            textContentColor = TextPrimary,
            title = {
                Text(
                    "Save Preset",
                    fontFamily = SpaceGroteskFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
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
            .background(if (darkText) Color(0xFFE7DEC9) else Color(0xFF0C1018))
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
                val stroke = (r * 0.10f).coerceAtLeast(2.2f)
                val arcInset = stroke * 1.15f
                val arcSize = Size(this.size.width - arcInset * 2, this.size.height - arcInset * 2)

                // Soft luminous outer halo (GTE / GMFX cycle knob glow)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ringColor.copy(alpha = if (darkText) 0.30f else 0.34f), Color.Transparent),
                        center = center,
                        radius = r * 1.04f
                    ),
                    radius = r * 1.04f,
                    center = center
                )

                // Delicate outer track arc
                drawArc(
                    color = if (darkText) Color(0xFFDFC8B4) else Color(0xFF2E374B),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(arcInset, arcInset),
                    size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
                // Luminous active metallic arc
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(Color(0xFFFFE5B4), ringColor, Color(0xFFC9783E), Color(0xFFFFE5B4)),
                        center = center
                    ),
                    startAngle = 135f,
                    sweepAngle = 270f * norm,
                    useCenter = false,
                    topLeft = Offset(arcInset, arcInset),
                    size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )

                // Subtle fine radial tick dots
                for (t in 0..8) {
                    val ang = Math.toRadians((135f + (t / 8f) * 270f).toDouble())
                    val dotR = r - stroke * 0.35f
                    drawCircle(
                        color = if (darkText) Color(0xFFA07045).copy(alpha = 0.5f) else AccentGoldBright.copy(alpha = 0.45f),
                        radius = 1.dp.toPx(),
                        center = Offset(center.x + cos(ang).toFloat() * dotR, center.y + sin(ang).toFloat() * dotR)
                    )
                }

                // 3D Brushed Rose-Gold / Copper-Champagne Metallic Dial (matching Image 3 GTE & Image 4 GMFX)
                val innerR = r * 0.74f
                // Soft warm drop shadow beneath cylinder
                drawCircle(
                    color = Color(0xFF4B280D).copy(alpha = if (darkText) 0.28f else 0.45f),
                    radius = innerR * 1.03f,
                    center = Offset(center.x, center.y + 2.2f)
                )
                // Outer chamfered metallic bevel ring
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFFF4E3), Color(0xFFE5A467), Color(0xFF9E5A27), Color(0xFFFFE8C8)),
                        start = Offset(center.x - innerR, center.y - innerR),
                        end = Offset(center.x + innerR, center.y + innerR)
                    ),
                    radius = innerR,
                    center = center
                )
                // Recessed inner top face (satin metallic copper-champagne)
                val faceR = innerR * 0.84f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = if (darkText) {
                            listOf(Color(0xFFFFF6EA), Color(0xFFF0BE8F), Color(0xFFD6854B))
                        } else {
                            listOf(Color(0xFFFFECCF), Color(0xFFE59D5D), Color(0xFFA85C28))
                        },
                        center = Offset(center.x - faceR * 0.26f, center.y - faceR * 0.28f),
                        radius = faceR * 1.38f
                    ),
                    radius = faceR,
                    center = center
                )
                // Crisp double concentric hairline bevel rings
                drawCircle(
                    color = Color(0xFFFFF6E6).copy(alpha = 0.85f),
                    radius = faceR,
                    center = center,
                    style = Stroke(1.3f)
                )
                drawCircle(
                    color = Color(0xFF7D431C).copy(alpha = 0.45f),
                    radius = faceR * 0.78f,
                    center = center,
                    style = Stroke(0.9f)
                )

                // Sleek pointer indicator notch + luminous tip dot
                val angleRad = Math.toRadians((135f + 270f * norm).toDouble())
                val p1 = Offset(
                    center.x + (faceR * 0.34f) * cos(angleRad).toFloat(),
                    center.y + (faceR * 0.34f) * sin(angleRad).toFloat()
                )
                val p2 = Offset(
                    center.x + (faceR * 0.90f) * cos(angleRad).toFloat(),
                    center.y + (faceR * 0.90f) * sin(angleRad).toFloat()
                )
                drawLine(color = Color(0xFF4A2208), start = p1, end = p2, strokeWidth = 3.2f, cap = StrokeCap.Round)
                drawLine(color = Color(0xFFFFF5DC), start = p1, end = p2, strokeWidth = 1.6f, cap = StrokeCap.Round)
                drawCircle(color = ringColor, radius = 2.dp.toPx(), center = p2)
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
            val trackH = 4.5.dp.toPx()
            val pad = 8.dp.toPx()
            val usable = (size.width - pad * 2).coerceAtLeast(1f)
            val thumbX = pad + norm * usable

            // Recessed groove track with fine metallic rim (matching Image 2 Grand Gate)
            drawRoundRect(
                color = Color(0xFF121722),
                topLeft = Offset(pad, cy - trackH / 2f),
                size = Size(usable, trackH),
                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
            )
            drawRoundRect(
                color = Color(0xFFD9B25F).copy(alpha = 0.28f),
                topLeft = Offset(pad, cy - trackH / 2f),
                size = Size(usable, trackH),
                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f),
                style = Stroke(0.8f)
            )
            // Luminous warm gold active bar + soft golden halo
            val fillW = (thumbX - pad).coerceAtLeast(0f)
            if (fillW > 1f) {
                drawRoundRect(
                    color = AccentGoldBright.copy(alpha = 0.30f),
                    topLeft = Offset(pad, cy - trackH * 0.95f),
                    size = Size(fillW, trackH * 1.9f),
                    cornerRadius = CornerRadius(trackH, trackH)
                )
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFFA8731E), Color(0xFFEFC15D), Color(0xFFFFF2B8))),
                    topLeft = Offset(pad, cy - trackH / 2f),
                    size = Size(fillW, trackH),
                    cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                )
            }
            // Gold-ringed obsidian/deep-emerald jewel circular thumb (Image 2 Grand Gate)
            val tr = 7.dp.toPx()
            drawCircle(color = AccentGoldBright.copy(alpha = 0.28f), radius = tr + 3.dp.toPx(), center = Offset(thumbX, cy))
            drawCircle(color = Color.Black.copy(alpha = 0.50f), radius = tr + 1.dp.toPx(), center = Offset(thumbX, cy + 1.2f))
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFFF3C6), Color(0xFFE2AF4B), Color(0xFF8F5E17), Color(0xFFFFE598)),
                    start = Offset(thumbX - tr, cy - tr),
                    end = Offset(thumbX + tr, cy + tr)
                ),
                radius = tr,
                center = Offset(thumbX, cy)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF394660), Color(0xFF31373F), Color(0xFF0B0E14)),
                    center = Offset(thumbX - tr * 0.2f, cy - tr * 0.2f),
                    radius = tr * 0.9f
                ),
                radius = tr * 0.64f,
                center = Offset(thumbX, cy)
            )
            drawCircle(
                color = Color(0xFFFFF5D4).copy(alpha = 0.72f),
                radius = tr * 0.22f,
                center = Offset(thumbX - tr * 0.18f, cy - tr * 0.18f)
            )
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
                color = Color(0xFF191D21),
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

            // Brushed Copper / Terracotta-Amber Rectangular 3D Hardware Fader Cap (matching Image 1 GGE!)
            val capW = 19.dp.toPx()
            val capH = 28.dp.toPx()
            val capR = 3.5.dp.toPx()
            val capLeft = grooveX - capW / 2f
            val capTop = capY - capH / 2f
            // Warm ambient drop shadow
            drawRoundRect(
                color = Color(0xFF421C06).copy(alpha = 0.48f),
                topLeft = Offset(capLeft + 1.5f, capTop + 3.dp.toPx()),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(capR, capR)
            )
            // Metallic brushed terracotta-copper 3D body
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFFDDB0),
                        Color(0xFFF29A49),
                        Color(0xFFD66A22),
                        Color(0xFF9F4410),
                        Color(0xFFE3833A)
                    ),
                    startY = capTop,
                    endY = capTop + capH
                ),
                topLeft = Offset(capLeft, capTop),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(capR, capR)
            )
            // Crisp dark-bronze bevel outline + specular top highlight
            drawRoundRect(
                color = Color(0xFF6B2A07),
                topLeft = Offset(capLeft, capTop),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(capR, capR),
                style = Stroke(1.3f)
            )
            drawLine(
                color = Color(0xFFFFF3DC).copy(alpha = 0.85f),
                start = Offset(capLeft + 2.dp.toPx(), capTop + 1.5f),
                end = Offset(capLeft + capW - 2.dp.toPx(), capTop + 1.5f),
                strokeWidth = 1.2f,
                cap = StrokeCap.Round
            )
            // Recessed horizontal center grip notch (ivory highlight + deep shadow groove)
            drawLine(
                color = Color(0xFF5A2104),
                start = Offset(capLeft + 2.dp.toPx(), capY - 0.6f),
                end = Offset(capLeft + capW - 2.dp.toPx(), capY - 0.6f),
                strokeWidth = 2.6f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFFFF3DA),
                start = Offset(capLeft + 2.5.dp.toPx(), capY + 1.3f),
                end = Offset(capLeft + capW - 2.5.dp.toPx(), capY + 1.3f),
                strokeWidth = 1.4f,
                cap = StrokeCap.Round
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
