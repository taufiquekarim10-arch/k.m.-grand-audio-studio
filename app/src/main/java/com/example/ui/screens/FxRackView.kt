package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.ViewSidebar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.components.FxPresetController
import com.example.ui.components.LocalFxPresetController
import com.example.ui.theme.*

private val FxGoldBrush = Brush.verticalGradient(
    listOf(Color(0xFFF7E0A3), Color(0xFFC29542))
)
private val FxRowBg = Brush.horizontalGradient(
    listOf(Color(0xFF0A3328), Color(0xFF052019))
)
private val FxRowBgGrand = Brush.horizontalGradient(
    listOf(Color(0xFF154738), Color(0xFF072820))
)
private val FxRowBgActive = Brush.horizontalGradient(
    listOf(Color(0xFF2E2712), Color(0xFF0D3A2D))
)

enum class FxScreenMode(val label: String, val desc: String) {
    FULL("FULL", "Full Hardware View"),
    SPLIT("SPLIT", "Cubasis Browser + FX"),
    MINI("MINI", "Framed + Quick Chain")
}

private val EXCLUDED_LEGACY_FX = setOf(
    FxType.DE_ESSER,
    FxType.PEQ_2,
    FxType.DYNAMIC_EQ,
    FxType.GATE_EXPANDER,
    FxType.DENOISER
)
private val ACTIVE_LUXURY_FX: List<FxType> = FxType.entries.filterNot { it in EXCLUDED_LEGACY_FX }

/**
 * Full-screen luxury obsidian-navy & brushed-gold FX List & Editor overlay.
 * Follows the user's official FX List mockup:
 * Gold-gradient EDITOR & category pills, horizontal IN -> OUT signal chain,
 * circular gold-ringed power toggles, crisp title + category, and right chevrons.
 */
@Composable
fun FxRackView(
    state: StudioUiState,
    onSelectTrack: (String) -> Unit,
    onUpdateTrack: (String, (StudioTrack) -> StudioTrack) -> Unit,
    onSelectCategory: (FxCategory) -> Unit,
    onSelectFx: (FxType) -> Unit,
    onSetPanelMode: (FxRackPanel) -> Unit,
    onToggleFxEnabled: (FxType, String) -> Unit,
    onUpdateFx: ((TrackFxChain) -> TrackFxChain) -> Unit,
    onUpdateSendReverb: ((StereoReverbParams) -> StereoReverbParams) -> Unit,
    onUpdateSendDelay: ((PingPongDelayParams) -> PingPongDelayParams) -> Unit,
    onOpenTunePro: (Boolean) -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: ((Double) -> Unit)? = null,
    onAutoDetectKey: () -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = state.tracks.find { it.id == state.selectedTrackId } ?: state.tracks.firstOrNull() ?: return
    var showGrid by remember { mutableStateOf(true) }
    var showGmfx by remember { mutableStateOf(false) }
    var screenMode by remember { mutableStateOf(FxScreenMode.FULL) }
    var showModeMenu by remember { mutableStateOf(false) }
    var sidebarTab by remember { mutableIntStateOf(0) } // 0=Presets, 1=All FX

    val selectedEnabled = when (state.fxPanelMode) {
        FxRackPanel.INSERT_FX -> track.fx.isEnabled(state.selectedFx)
        FxRackPanel.SEND_REVERB -> state.sendReverb.enabled
        FxRackPanel.SEND_DELAY -> state.sendDelay.enabled
    }

    val allFx = ACTIVE_LUXURY_FX
    val curIdx = allFx.indexOf(state.selectedFx).coerceAtLeast(0)
    val headerTitle = when {
        showGmfx -> "GMFX • GRAND MULTI FX"
        showGrid -> "FX LIST • ${track.name}"
        state.fxPanelMode == FxRackPanel.INSERT_FX -> state.selectedFx.title
        state.fxPanelMode == FxRackPanel.SEND_REVERB -> "SEND A • REVERB"
        else -> "SEND B • DELAY"
    }
    val headerAccent = when (state.fxPanelMode) {
        FxRackPanel.INSERT_FX -> if (showGrid) TextPrimary else state.selectedFx.accentColor
        else -> AccentAmber
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF041C16))
    ) {
        // Emerald Luxury Top Bar (compact 38dp so FX artwork fills maximum vertical space)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .background(Brush.verticalGradient(listOf(Color(0xFF0A3A2E), Color(0xFF04211A))))
                .border(0.8.dp, AccentAmberSoft.copy(alpha = 0.7f))
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Brushed-gold EDITOR / FX LIST toggle pill
            Row(
                modifier = Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (showGrid) FxGoldBrush else Brush.verticalGradient(listOf(Color(0xFF222938), Color(0xFF191E2A))))
                    .border(1.dp, if (showGrid) Color(0xFFFFE4B0) else Color(0xFF39435A), RoundedCornerShape(6.dp))
                    .clickable { showGmfx = false; showGrid = !showGrid }
                    .padding(horizontal = 10.dp)
                    .testTag("fx_tab_grid"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.FormatListBulleted,
                    contentDescription = "All ${allFx.size} FX",
                    tint = if (showGrid) Color(0xFF151820) else AccentAmber,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (showGrid) "EDITOR" else "${allFx.size} FX",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (showGrid) Color(0xFF151820) else TextPrimary
                )
            }

            // Track cycler badge
            Row(
                modifier = Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF172033))
                    .border(1.dp, Color(0xFF3A5078), RoundedCornerShape(6.dp))
                    .clickable {
                        val idx = state.tracks.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                        val next = state.tracks[(idx + 1) % state.tracks.size]
                        onSelectTrack(next.id)
                    }
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF5FA2F8)))
                Text(track.name, style = MaterialTheme.typography.labelSmall, fontSize = 10.5.sp, color = TextPrimary, fontWeight = FontWeight.Bold, maxLines = 1)
            }

            // Prev / Title / Next
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (!showGrid && state.fxPanelMode == FxRackPanel.INSERT_FX) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(30.dp)
                            .clickable { onSelectFx(allFx[(curIdx - 1 + allFx.size) % allFx.size]) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous FX", tint = AccentAmber, modifier = Modifier.size(20.dp))
                    }
                }
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selectedEnabled || showGrid) headerAccent else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!showGrid && state.fxPanelMode == FxRackPanel.INSERT_FX) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(30.dp)
                            .clickable { onSelectFx(allFx[(curIdx + 1) % allFx.size]) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = "Next FX", tint = AccentAmber, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Cubasis-style Screen Mode Switcher (FULL / SPLIT / MINI)
            if (!showGrid) {
                Box {
                    Row(
                        modifier = Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF283142), Color(0xFF1A202D))))
                            .border(1.dp, AccentAmberSoft.copy(alpha = 0.75f), RoundedCornerShape(6.dp))
                            .clickable { showModeMenu = true }
                            .padding(horizontal = 8.dp)
                            .testTag("fx_screen_mode_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Filled.ViewSidebar,
                            contentDescription = "Screen Mode",
                            tint = AccentAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = screenMode.label,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1
                        )
                    }
                    DropdownMenu(
                        expanded = showModeMenu,
                        onDismissRequest = { showModeMenu = false },
                        modifier = Modifier.background(Color(0xFF191F2C))
                    ) {
                        FxScreenMode.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = mode.label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (mode == screenMode) AccentAmber else TextPrimary
                                        )
                                        Text(
                                            text = mode.desc,
                                            fontSize = 9.sp,
                                            color = TextSecondary
                                        )
                                    }
                                },
                                onClick = {
                                    screenMode = mode
                                    showModeMenu = false
                                }
                            )
                        }
                    }
                }
            }

            FxTopPill("GMFX", showGmfx) {
                showGmfx = !showGmfx
                if (showGmfx) showGrid = false
            }
            FxTopPill("REV", !showGrid && !showGmfx && state.fxPanelMode == FxRackPanel.SEND_REVERB) {
                showGmfx = false; showGrid = false; onSetPanelMode(FxRackPanel.SEND_REVERB)
            }
            FxTopPill("DLY", !showGrid && !showGmfx && state.fxPanelMode == FxRackPanel.SEND_DELAY) {
                showGmfx = false; showGrid = false; onSetPanelMode(FxRackPanel.SEND_DELAY)
            }

            // Play/Pause
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (state.isPlaying) AccentGreen else Color(0xFF1A202D))
                    .border(1.dp, if (state.isPlaying) AccentGreen else Color(0xFF333D52), RoundedCornerShape(6.dp))
                    .clickable(onClick = onTogglePlay)
                    .testTag("fx_play_toggle"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = if (state.isPlaying) ChassisDeep else AccentGreen,
                    modifier = Modifier.size(18.dp)
                )
            }

            if (!showGrid) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selectedEnabled) headerAccent else Color(0xFF1A202D))
                        .border(1.dp, if (selectedEnabled) headerAccent else Color(0xFF333D52), RoundedCornerShape(6.dp))
                        .clickable {
                            when (state.fxPanelMode) {
                                FxRackPanel.INSERT_FX -> onToggleFxEnabled(state.selectedFx, track.id)
                                FxRackPanel.SEND_REVERB -> onUpdateSendReverb { it.copy(enabled = !it.enabled) }
                                FxRackPanel.SEND_DELAY -> onUpdateSendDelay { it.copy(enabled = !it.enabled) }
                            }
                        }
                        .testTag("fx_power_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.PowerSettingsNew,
                        contentDescription = "Bypass",
                        tint = if (selectedEnabled) ChassisDeep else AccentAmber,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            // Close FX Overlay
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF1A202D))
                    .border(1.dp, Color(0xFF333D52), RoundedCornerShape(6.dp))
                    .clickable(onClick = onClose)
                    .testTag("fx_close_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Close FX", tint = TextPrimary, modifier = Modifier.size(18.dp))
            }
        }

        if (showGmfx) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(0xFF031712))
                    .padding(3.dp)
            ) {
                PhotoGrandMultiFx(
                    chain = track.fx,
                    outLevel = state.meters.trackPeaks[track.id] ?: 0f,
                    onUpdateFx = onUpdateFx,
                    onClose = { showGmfx = false }
                )
            }
        } else if (showGrid) {
            FxGridRackBody(
                track = track,
                selectedCategory = state.selectedFxCategory,
                selectedFx = state.selectedFx,
                onSelectCategory = onSelectCategory,
                onSelectFx = { fx ->
                    onSelectFx(fx)
                    if (fx != FxType.GRAND_TUNE) {
                        onSetPanelMode(FxRackPanel.INSERT_FX)
                        showGrid = false
                    }
                },
                onToggleFx = { fx -> onToggleFxEnabled(fx, track.id) },
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
        } else {
            val activeInserts = track.fx.activeList()
            val editorContent: @Composable () -> Unit = {
                when (state.fxPanelMode) {
                    FxRackPanel.INSERT_FX -> {
                        val presetCtrl = remember(state.selectedFx, track.fx) {
                            FxPresetController(
                                fxType = state.selectedFx,
                                currentChain = track.fx,
                                onUpdateFx = onUpdateFx,
                                onOpenBrowser = { showGrid = true }
                            )
                        }
                        CompositionLocalProvider(LocalFxPresetController provides presetCtrl) {
                            FxModuleEditorContent(
                                fxType = state.selectedFx,
                                chain = track.fx,
                                meters = state.meters,
                                trackId = track.id,
                                onUpdateFx = onUpdateFx,
                                onOpenTunePro = onOpenTunePro,
                                track = track,
                                selectedClipId = state.selectedClipId,
                                playheadSec = state.playheadSec,
                                onSeek = onSeek,
                                onAutoDetectKey = onAutoDetectKey
                            )
                        }
                    }
                    FxRackPanel.SEND_REVERB -> PhotoGrandProReverb(
                        p = state.sendReverb,
                        outLevel = state.meters.masterPeakL,
                        onChange = { next -> onUpdateSendReverb { next } }
                    )
                    FxRackPanel.SEND_DELAY -> PhotoGrandProDelay(
                        p = state.sendDelay,
                        outLevel = state.meters.masterPeakR,
                        onChange = { next -> onUpdateSendDelay { next } }
                    )
                }
            }

            when (screenMode) {
                FxScreenMode.FULL -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(Color(0xFF031712))
                            .padding(3.dp)
                    ) {
                        editorContent()
                    }
                }
                FxScreenMode.SPLIT -> {
                    // Authentic Cubasis-style left browser sidebar + full FX editor
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(Color(0xFF111621))
                    ) {
                        Column(
                            modifier = Modifier
                                .width(152.dp)
                                .fillMaxHeight()
                                .background(Color(0xFF161A22))
                                .border(0.75.dp, Color(0xFF2B3242))
                                .padding(vertical = 6.dp, horizontal = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                CubasisSideTab("Presets", sidebarTab == 0, Modifier.weight(1f)) { sidebarTab = 0 }
                                CubasisSideTab("FX List", sidebarTab == 1, Modifier.weight(1f)) { sidebarTab = 1 }
                            }
                            if (sidebarTab == 0) {
                                LazyColumn(
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val presets = listOf(
                                        "Default" to "Neutral starting point",
                                        "Warm Vocal" to "Smooth body & silky air",
                                        "Crisp Bright" to "Present studio top-end",
                                        "Deep Space" to "Wide lush ambience",
                                        "Tight Punch" to "Focused dynamic glue"
                                    )
                                    items(presets) { (name, desc) ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(Color(0xFF1E232E))
                                                .border(0.75.dp, Color(0xFF31394B), RoundedCornerShape(5.dp))
                                                .clickable {
                                                    applyQuickPreset(
                                                        preset = name,
                                                        panelMode = state.fxPanelMode,
                                                        selectedFx = state.selectedFx,
                                                        onUpdateFx = onUpdateFx,
                                                        onUpdateSendReverb = onUpdateSendReverb,
                                                        onUpdateSendDelay = onUpdateSendDelay
                                                    )
                                                }
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            Text(name, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, maxLines = 1)
                                            Text(desc, fontSize = 8.5.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    items(allFx, key = { it.name }) { fx ->
                                        val en = track.fx.isEnabled(fx)
                                        val cur = state.fxPanelMode == FxRackPanel.INSERT_FX && state.selectedFx == fx
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(30.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(if (cur) Color(0xFF2B241A) else Color(0xFF1C2029))
                                                .border(0.75.dp, if (cur) AccentAmber else if (en) AccentGreen.copy(alpha = 0.55f) else Color(0xFF2B3242), RoundedCornerShape(4.dp))
                                                .clickable {
                                                    onSetPanelMode(FxRackPanel.INSERT_FX)
                                                    onSelectFx(fx)
                                                }
                                                .padding(horizontal = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Box(
                                                Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(if (en) AccentGreen else Color(0xFF475063))
                                            )
                                            Text(
                                                fx.shortName,
                                                fontSize = 9.5.sp,
                                                fontWeight = if (cur) FontWeight.Bold else FontWeight.Medium,
                                                color = if (cur) AccentAmber else TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(4.dp)
                        ) {
                            editorContent()
                        }
                    }
                }
                FxScreenMode.MINI -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(Color(0xFF0E121B))
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            editorContent()
                        }
                        // Bottom quick-jump chain bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF151924))
                                .border(1.dp, Color(0xFF2A3346), RoundedCornerShape(6.dp))
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("CHAIN:", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                            val listToShow = if (activeInserts.isNotEmpty()) activeInserts else allFx.take(8)
                            listToShow.forEach { fx ->
                                val cur = state.fxPanelMode == FxRackPanel.INSERT_FX && state.selectedFx == fx
                                GridWireNode(fx.shortName, cur || track.fx.isEnabled(fx), if (cur) AccentAmber else fx.accentColor) {
                                    onSetPanelMode(FxRackPanel.INSERT_FX)
                                    onSelectFx(fx)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CubasisSideTab(label: String, active: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(26.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) FxGoldBrush else Brush.verticalGradient(listOf(Color(0xFF232834), Color(0xFF1A1E28))))
            .border(0.75.dp, if (active) Color(0xFFFFE4B0) else Color(0xFF394153), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) Color(0xFF151820) else TextPrimary,
            maxLines = 1
        )
    }
}

private fun applyQuickPreset(
    preset: String,
    panelMode: FxRackPanel,
    selectedFx: FxType,
    onUpdateFx: ((TrackFxChain) -> TrackFxChain) -> Unit,
    onUpdateSendReverb: ((StereoReverbParams) -> StereoReverbParams) -> Unit,
    onUpdateSendDelay: ((PingPongDelayParams) -> PingPongDelayParams) -> Unit
) {
    val isWarm = preset == "Warm Vocal"
    val isBright = preset == "Crisp Bright"
    val isSpace = preset == "Deep Space"
    val isPunch = preset == "Tight Punch"

    when (panelMode) {
        FxRackPanel.SEND_REVERB -> onUpdateSendReverb {
            when {
                isSpace -> it.copy(roomSize = 0.88f, damping = 0.28f, mix = 0.45f)
                isWarm -> it.copy(roomSize = 0.60f, damping = 0.55f, mass = 0.72f, mix = 0.28f)
                isBright -> it.copy(roomSize = 0.52f, damping = 0.18f, mix = 0.26f)
                isPunch -> it.copy(roomSize = 0.32f, damping = 0.62f, mix = 0.18f)
                else -> it.copy(roomSize = 0.55f, damping = 0.40f, mix = 0.25f)
            }
        }
        FxRackPanel.SEND_DELAY -> onUpdateSendDelay {
            when {
                isSpace -> it.copy(timeMs = 460f, feedback = 0.62f, mix = 0.42f)
                isWarm -> it.copy(timeMs = 340f, feedback = 0.38f, tone = 0.35f, mix = 0.26f)
                isBright -> it.copy(timeMs = 260f, feedback = 0.40f, tone = 0.78f, mix = 0.24f)
                isPunch -> it.copy(timeMs = 125f, feedback = 0.22f, mix = 0.18f)
                else -> it.copy(timeMs = 320f, feedback = 0.35f, tone = 0.5f, mix = 0.25f)
            }
        }
        FxRackPanel.INSERT_FX -> onUpdateFx { chain ->
            when (selectedFx) {
                FxType.EQ_4BAND -> chain.copy(
                    eq4Band = when {
                        isWarm -> chain.eq4Band.copy(lowGainDb = 2.5f, lowMidGainDb = 1.5f, highMidGainDb = -0.5f, highGainDb = 1.5f)
                        isBright -> chain.eq4Band.copy(lowGainDb = -1.5f, lowMidGainDb = -1.0f, highMidGainDb = 2.5f, highGainDb = 4.0f)
                        isPunch -> chain.eq4Band.copy(lowGainDb = 3.0f, lowMidGainDb = -1.5f, highMidGainDb = 2.0f, highGainDb = 1.0f)
                        isSpace -> chain.eq4Band.copy(lowGainDb = -2.0f, lowMidGainDb = 0f, highMidGainDb = 1.0f, highGainDb = 3.5f)
                        else -> chain.eq4Band.copy(lowGainDb = 0f, lowMidGainDb = 0f, highMidGainDb = 0f, highGainDb = 0f)
                    }
                )
                FxType.EQ_3BAND -> chain.copy(
                    eq3Band = when {
                        isWarm -> chain.eq3Band.copy(lowGainDb = 2.5f, midGainDb = 0.5f, highGainDb = 1.5f)
                        isBright -> chain.eq3Band.copy(lowGainDb = -1.5f, midGainDb = 1.5f, highGainDb = 4.0f)
                        isPunch -> chain.eq3Band.copy(lowGainDb = 3.0f, midGainDb = -1.0f, highGainDb = 2.0f)
                        else -> chain.eq3Band.copy(lowGainDb = 0f, midGainDb = 0f, highGainDb = 0f)
                    }
                )
                FxType.COMPRESSOR -> chain.copy(
                    compressor = when {
                        isPunch -> chain.compressor.copy(thresholdDb = -20f, ratio = 5.5f, attackMs = 6f, releaseMs = 90f, makeupDb = 3.5f)
                        isWarm -> chain.compressor.copy(thresholdDb = -16f, ratio = 3.0f, attackMs = 18f, releaseMs = 180f, makeupDb = 2.0f)
                        else -> chain.compressor.copy(thresholdDb = -18f, ratio = 4.0f, attackMs = 12f, releaseMs = 120f, makeupDb = 2.0f)
                    }
                )
                FxType.STEREO_REVERB -> chain.copy(
                    stereoReverb = when {
                        isSpace -> chain.stereoReverb.copy(roomSize = 0.88f, damping = 0.25f, mix = 0.45f)
                        isWarm -> chain.stereoReverb.copy(roomSize = 0.58f, damping = 0.55f, mix = 0.28f)
                        else -> chain.stereoReverb.copy(roomSize = 0.48f, damping = 0.40f, mix = 0.22f)
                    }
                )
                FxType.PING_PONG_DELAY -> chain.copy(
                    pingPongDelay = when {
                        isSpace -> chain.pingPongDelay.copy(timeMs = 460f, feedback = 0.60f, mix = 0.40f)
                        isPunch -> chain.pingPongDelay.copy(timeMs = 120f, feedback = 0.20f, mix = 0.16f)
                        else -> chain.pingPongDelay.copy(timeMs = 300f, feedback = 0.35f, mix = 0.25f)
                    }
                )
                FxType.VOCAL_ENHANCER -> chain.copy(
                    vocalEnhancer = when {
                        isBright -> chain.vocalEnhancer.copy(body = 0.25f, clarity = 0.72f, air = 0.80f, mix = 0.65f)
                        isWarm -> chain.vocalEnhancer.copy(body = 0.70f, clarity = 0.45f, air = 0.35f, mix = 0.55f)
                        else -> chain.vocalEnhancer.copy(body = 0.50f, clarity = 0.50f, air = 0.50f, mix = 0.50f)
                    }
                )
                FxType.CHORUS -> chain.copy(
                    chorus = when {
                        isSpace -> chain.chorus.copy(rateHz = 0.55f, depth = 0.72f, mix = 0.52f)
                        isWarm -> chain.chorus.copy(rateHz = 0.32f, depth = 0.45f, mix = 0.35f)
                        else -> chain.chorus.copy(rateHz = 0.45f, depth = 0.50f, mix = 0.30f)
                    }
                )
                FxType.DENOISER -> chain.copy(
                    denoiser = when {
                        isPunch -> chain.denoiser.copy(thresholdDb = -38f, reduction = 0.75f, smooth = 0.4f)
                        else -> chain.denoiser.copy(thresholdDb = -46f, reduction = 0.50f, smooth = 0.5f)
                    }
                )
                else -> chain
            }
        }
    }
}

@Composable
private fun FxTopPill(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) FxGoldBrush else Brush.verticalGradient(listOf(Color(0xFF1E2433), Color(0xFF161B26))))
            .border(1.dp, if (active) Color(0xFFFFE4B0) else Color(0xFF333D52), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) Color(0xFF151820) else TextPrimary
        )
    }
}

@Composable
private fun FxGridRackBody(
    track: StudioTrack,
    selectedCategory: FxCategory,
    selectedFx: FxType,
    onSelectCategory: (FxCategory) -> Unit,
    onSelectFx: (FxType) -> Unit,
    onToggleFx: (FxType) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeChain = track.fx.activeList()
    val filtered = remember(selectedCategory) {
        if (selectedCategory == FxCategory.ALL) ACTIVE_LUXURY_FX
        else ACTIVE_LUXURY_FX.filter { it.category == selectedCategory }
    }

    Column(
        modifier = modifier
            .background(Color(0xFF041C16))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Sleek Signal Chain Bar: IN — active inserts — OUT
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(Color(0xFF062920))
                .border(1.dp, AccentAmberSoft.copy(alpha = 0.65f), RoundedCornerShape(7.dp))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GridWireNode("IN", false, Color(0xFF424E66)) {}
            activeChain.forEach { fx ->
                Box(Modifier.width(14.dp).height(1.5.dp).background(AccentAmberSoft))
                GridWireNode(fx.shortName, true, fx.accentColor) { onSelectFx(fx) }
            }
            if (activeChain.isEmpty()) {
                Box(Modifier.width(14.dp).height(1.5.dp).background(Color(0xFF455068)))
                Text(
                    "No active inserts — tap power button below to enable",
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    color = TextSecondary
                )
            }
            Box(Modifier.width(14.dp).height(1.5.dp).background(AccentAmberSoft))
            GridWireNode("OUT", false, Color(0xFF424E66)) {}
        }

        // Brushed-gold Category Filter Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FxCategory.entries.forEach { cat ->
                val sel = cat == selectedCategory
                val chipLabel = if (cat == FxCategory.ALL) "All (${ACTIVE_LUXURY_FX.size})" else cat.label
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(
                            if (sel) FxGoldBrush
                            else Brush.verticalGradient(listOf(Color(0xFF1B212F), Color(0xFF141824)))
                        )
                        .border(
                            1.dp,
                            if (sel) Color(0xFFFFE4B0) else Color(0xFF2E384E),
                            RoundedCornerShape(7.dp)
                        )
                        .clickable { onSelectCategory(cat) }
                        .padding(horizontal = 14.dp)
                        .testTag("fx_cat_${cat.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = chipLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.5.sp,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                        color = if (sel) Color(0xFF151820) else TextPrimary
                    )
                }
            }
        }

        // Luxury FX List View matching user's exact reference screenshot
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(filtered, key = { it.name }) { fx ->
                val enabled = track.fx.isEnabled(fx)
                val isSel = fx == selectedFx
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            when {
                                enabled -> FxRowBgActive
                                fx.isGrand -> FxRowBgGrand
                                else -> FxRowBg
                            }
                        )
                        .border(
                            width = if (enabled || isSel) 1.25.dp else 0.9.dp,
                            color = when {
                                enabled -> AccentAmber
                                isSel -> AccentAmber.copy(alpha = 0.65f)
                                fx.isGrand -> Color(0xFF56472E)
                                else -> Color(0xFF2A3346)
                            },
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { onSelectFx(fx) }
                        .padding(horizontal = 10.dp)
                        .testTag("fx_card_${fx.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Circular gold-ringed power button (48dp-safe minimum touch area)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (enabled) Brush.radialGradient(listOf(AccentGoldBright, AccentAmberSoft))
                                else Brush.radialGradient(listOf(Color(0xFF222531), Color(0xFF131720)))
                            )
                            .border(
                                width = 1.4.dp,
                                color = if (enabled) Color(0xFFFFE5B4) else AccentAmberSoft.copy(alpha = 0.72f),
                                shape = CircleShape
                            )
                            .clickable { onToggleFx(fx) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.PowerSettingsNew,
                            contentDescription = "Toggle ${fx.title}",
                            tint = if (enabled) Color(0xFF151820) else AccentAmber.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Crisp white title + subtle GRAND pill + category subtitle
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = fx.title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (enabled || fx.isGrand) TextPrimary else Color(0xFFE5E2DA),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (fx.isGrand) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(FxGoldBrush)
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text("GRAND", color = Color(0xFF151820), fontSize = 7.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        val sub = if (fx.subtitle.isNotBlank()) "${fx.category.label.substringBefore(" ")} • ${fx.subtitle}"
                        else fx.category.label.substringBefore(" ")
                        Text(
                            text = sub,
                            fontSize = 10.sp,
                            color = if (enabled) AccentAmber else TextSecondary.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Right status badge (when ON) + sleek gold/silver chevron
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (enabled) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(AccentGreen.copy(alpha = 0.16f))
                                    .border(0.8.dp, AccentGreen, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("ON", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = AccentGreen)
                            }
                        }
                        Icon(
                            Icons.Filled.ChevronRight,
                            contentDescription = "Open ${fx.title}",
                            tint = if (enabled || fx.isGrand) AccentAmber else TextSecondary.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GridWireNode(label: String, active: Boolean, borderColor: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(24.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(if (active) Color(0xFF28221A) else Color(0xFF1B202C))
            .border(1.dp, if (active) borderColor else Color(0xFF39435A), RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.5.sp,
            color = if (active) AccentGoldBright else TextPrimary,
            fontWeight = FontWeight.SemiBold
        )
    }
}
