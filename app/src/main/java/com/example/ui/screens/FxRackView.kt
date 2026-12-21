package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.theme.*

/**
 * Full-screen spacious Cubasis-style plugin overlay (matching user's Screenshot 4!)
 * ONE sleek 40dp top header bar leaves ~320dp+ pure vertical room for HUGE knobs & graphs.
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
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = state.tracks.find { it.id == state.selectedTrackId } ?: state.tracks.firstOrNull() ?: return
    var showGrid by remember { mutableStateOf(false) }

    val selectedEnabled = when (state.fxPanelMode) {
        FxRackPanel.INSERT_FX -> track.fx.isEnabled(state.selectedFx)
        FxRackPanel.SEND_REVERB -> state.sendReverb.enabled
        FxRackPanel.SEND_DELAY -> state.sendDelay.enabled
    }

    val allFx = FxType.entries
    val curIdx = allFx.indexOf(state.selectedFx).coerceAtLeast(0)
    val headerTitle = when {
        showGrid -> "FX GRID • ${track.name}"
        state.fxPanelMode == FxRackPanel.INSERT_FX -> state.selectedFx.title
        state.fxPanelMode == FxRackPanel.SEND_REVERB -> "SEND A • REVERB"
        else -> "SEND B • DELAY"
    }
    val headerAccent = when (state.fxPanelMode) {
        FxRackPanel.INSERT_FX -> state.selectedFx.accentColor
        else -> AccentAmber
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF1A1C20))
    ) {
        // Single Sleek Cubasis-style Header Bar (40dp) — maximizes plugin vertical height!
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .background(Color(0xFF25282E))
                .border(1.dp, BevelDark)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Back / Grid toggle button (Cubasis LIST/BROWS style)
            Row(
                modifier = Modifier
                    .height(30.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (showGrid) AccentAmber else Color(0xFF343840))
                    .border(1.dp, if (showGrid) AccentAmber else Color(0xFF141414), RoundedCornerShape(4.dp))
                    .clickable { showGrid = !showGrid }
                    .padding(horizontal = 8.dp)
                    .testTag("fx_tab_grid"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    Icons.Filled.GridView,
                    contentDescription = "All 28 FX",
                    tint = if (showGrid) ChassisDeep else AccentAmber,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (showGrid) "EDITOR" else "28 FX",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (showGrid) ChassisDeep else TextPrimary
                )
            }

            // Track cycler badge
            Row(
                modifier = Modifier
                    .height(30.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(track.colorHex).copy(alpha = 0.25f))
                    .border(1.dp, Color(track.colorHex), RoundedCornerShape(4.dp))
                    .clickable {
                        val idx = state.tracks.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                        val next = state.tracks[(idx + 1) % state.tracks.size]
                        onSelectTrack(next.id)
                    }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(Color(track.colorHex)))
                Text(track.name, style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontWeight = FontWeight.Bold, maxLines = 1)
            }

            // Prev / Module Title / Next FX switcher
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
                    fontSize = 13.sp,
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

            // Quick Send A / Send B toggles
            FxTopPill("REV", !showGrid && state.fxPanelMode == FxRackPanel.SEND_REVERB) {
                showGrid = false; onSetPanelMode(FxRackPanel.SEND_REVERB)
            }
            FxTopPill("DLY", !showGrid && state.fxPanelMode == FxRackPanel.SEND_DELAY) {
                showGrid = false; onSetPanelMode(FxRackPanel.SEND_DELAY)
            }

            // Audition Play/Pause right in FX bar
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (state.isPlaying) AccentGreen else Color(0xFF343840))
                    .border(1.dp, Color(0xFF141414), RoundedCornerShape(4.dp))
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

            // Power Toggle (Cubasis cyan/amber power switch style!)
            if (!showGrid) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (selectedEnabled) headerAccent else Color(0xFF343840))
                        .border(1.dp, Color(0xFF141414), RoundedCornerShape(4.dp))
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
                        tint = if (selectedEnabled) ChassisDeep else TextSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            // Close Plugin Overlay -> back to tall Mixer!
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF343840))
                    .border(1.dp, Color(0xFF141414), RoundedCornerShape(4.dp))
                    .clickable(onClick = onClose)
                    .testTag("fx_close_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Close FX", tint = TextPrimary, modifier = Modifier.size(18.dp))
            }
        }

        // Full-Height Spacious FX Body (nearly 100% of phone landscape screen!)
        if (showGrid) {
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
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(0xFF1E2126))
                    .padding(6.dp)
            ) {
                when (state.fxPanelMode) {
                    FxRackPanel.INSERT_FX -> FxModuleEditorContent(
                        fxType = state.selectedFx,
                        chain = track.fx,
                        meters = state.meters,
                        trackId = track.id,
                        onUpdateFx = onUpdateFx,
                        onOpenTunePro = onOpenTunePro
                    )
                    FxRackPanel.SEND_REVERB -> StereoReverbEditor(
                        p = state.sendReverb,
                        onChange = { next -> onUpdateSendReverb { next } }
                    )
                    FxRackPanel.SEND_DELAY -> PingPongDelayEditor(
                        p = state.sendDelay,
                        onChange = { next -> onUpdateSendDelay { next } }
                    )
                }
            }
        }
    }
}

@Composable
private fun FxTopPill(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(30.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) AccentAmber else Color(0xFF343840))
            .border(1.dp, if (active) Color(0xFFFFCA8A) else Color(0xFF141414), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) ChassisDeep else TextPrimary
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
        if (selectedCategory == FxCategory.ALL) FxType.entries
        else FxType.entries.filter { it.category == selectedCategory }
    }

    Column(
        modifier = modifier
            .background(Color(0xFF181A1F))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Horizontal Visual Signal Chain: IN -> [Active FX] -> OUT
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF111317))
                .border(1.dp, Color(0xFF383C44), RoundedCornerShape(4.dp))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            GridWireNode("IN", false, Color(0xFF555555)) {}
            activeChain.forEach { fx ->
                Box(Modifier.width(12.dp).height(2.dp).background(AccentAmber))
                GridWireNode(fx.shortName, true, fx.accentColor) { onSelectFx(fx) }
            }
            if (activeChain.isEmpty()) {
                Box(Modifier.width(14.dp).height(2.dp).background(TextMuted))
                Text("No active inserts — tap power button below to enable", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
            Box(Modifier.width(12.dp).height(2.dp).background(AccentAmber))
            GridWireNode("OUT", false, Color(0xFF555555)) {}
        }

        // Category Filter Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FxCategory.entries.forEach { cat ->
                val sel = cat == selectedCategory
                Box(
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (sel) AccentAmber else Color(0xFF2B2E35))
                        .border(1.dp, if (sel) Color(0xFFFFCA8A) else Color(0xFF424650), RoundedCornerShape(4.dp))
                        .clickable { onSelectCategory(cat) }
                        .padding(horizontal = 12.dp)
                        .testTag("fx_cat_${cat.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = cat.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (sel) ChassisDeep else TextPrimary
                    )
                }
            }
        }

        // Spacious Grid of All 28 Effects
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 148.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.name }) { fx ->
                val enabled = track.fx.isEnabled(fx)
                val isSel = fx == selectedFx
                Row(
                    modifier = Modifier
                        .height(54.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (enabled) Color(0xFF332D22) else Color(0xFF262A31))
                        .border(
                            width = if (isSel) 1.5.dp else 1.dp,
                            color = when {
                                enabled -> fx.accentColor
                                isSel -> AccentAmber.copy(alpha = 0.7f)
                                else -> Color(0xFF3D424C)
                            },
                            shape = RoundedCornerShape(5.dp)
                        )
                        .clickable { onSelectFx(fx) }
                        .padding(horizontal = 8.dp)
                        .testTag("fx_card_${fx.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (enabled) fx.accentColor else Color(0xFF1A1C20))
                            .border(1.dp, if (enabled) fx.accentColor else Color(0xFF4A4F5A), RoundedCornerShape(4.dp))
                            .clickable { onToggleFx(fx) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.PowerSettingsNew,
                            contentDescription = "Toggle ${fx.shortName}",
                            tint = if (enabled) ChassisDeep else TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = fx.shortName,
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (enabled) TextPrimary else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = fx.category.label.substringBefore(" "),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            color = if (enabled) fx.accentColor else TextMuted,
                            maxLines = 1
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
            .clip(RoundedCornerShape(3.dp))
            .background(if (active) Color(0xFF332B1E) else Color(0xFF222222))
            .border(1.dp, borderColor, RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.5.sp,
            color = if (active) AccentAmber else TextSecondary,
            fontWeight = FontWeight.Bold
        )
    }
}
