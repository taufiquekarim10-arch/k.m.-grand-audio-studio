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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Tune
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
 * Audio Evolution Mobile FX Grid + Visual Pro FX Module Editor (Image 3 & Image 4 aesthetic).
 * Houses all 28 Insert FX modules + Send A Reverb + Send B Ping-Pong Delay.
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
    modifier: Modifier = Modifier
) {
    val track = state.tracks.find { it.id == state.selectedTrackId } ?: state.tracks.firstOrNull() ?: return
    var showGrid by remember { mutableStateOf(false) }

    val selectedEnabled = when (state.fxPanelMode) {
        FxRackPanel.INSERT_FX -> track.fx.isEnabled(state.selectedFx)
        FxRackPanel.SEND_REVERB -> state.sendReverb.enabled
        FxRackPanel.SEND_DELAY -> state.sendDelay.enabled
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF1F1F1F))
    ) {
        // Left Sidebar matching Images 3 & 4
        FxTrackSidebar(
            track = track,
            effectEnabled = selectedEnabled,
            onTogglePower = {
                when (state.fxPanelMode) {
                    FxRackPanel.INSERT_FX -> onToggleFxEnabled(state.selectedFx, track.id)
                    FxRackPanel.SEND_REVERB -> onUpdateSendReverb { it.copy(enabled = !it.enabled) }
                    FxRackPanel.SEND_DELAY -> onUpdateSendDelay { it.copy(enabled = !it.enabled) }
                }
            },
            onUpdateTrack = { tr -> onUpdateTrack(track.id, tr) },
            onOpenFxGrid = { showGrid = !showGrid }
        )

        // Right Main FX Workspace
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(Color(0xFF232323))
        ) {
            // Top Mode / Track / Active FX Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .background(Color(0xFF1A1A1A))
                    .border(1.dp, BevelDark)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Track selector pills
                state.tracks.forEach { t ->
                    val isSel = t.id == track.id
                    Row(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (isSel) Color(t.colorHex).copy(alpha = 0.25f) else Color(0xFF2A2A2A))
                            .border(1.dp, if (isSel) Color(t.colorHex) else Color(0xFF3E3E3E), RoundedCornerShape(3.dp))
                            .clickable { onSelectTrack(t.id) }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(Color(t.colorHex)))
                        Text(
                            text = t.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSel) TextPrimary else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(Modifier.width(1.dp).height(20.dp).background(BevelBorder))

                // Panel mode pills
                FxModeChip("Grid (${track.fx.activeCount()})", showGrid, Icons.Filled.GridView, "fx_tab_grid") {
                    showGrid = true
                }
                FxModeChip("Insert FX", !showGrid && state.fxPanelMode == FxRackPanel.INSERT_FX, Icons.Filled.Tune, "fx_tab_insert") {
                    showGrid = false
                    onSetPanelMode(FxRackPanel.INSERT_FX)
                }
                FxModeChip("Send A: Reverb", !showGrid && state.fxPanelMode == FxRackPanel.SEND_REVERB, null, "fx_tab_send_rev") {
                    showGrid = false
                    onSetPanelMode(FxRackPanel.SEND_REVERB)
                }
                FxModeChip("Send B: Delay", !showGrid && state.fxPanelMode == FxRackPanel.SEND_DELAY, null, "fx_tab_send_dly") {
                    showGrid = false
                    onSetPanelMode(FxRackPanel.SEND_DELAY)
                }
            }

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
                // Module Faceplate Header (Image 4 style: `(::) MODULE   < Preset >  Bypass`)
                val headerTitle = when (state.fxPanelMode) {
                    FxRackPanel.INSERT_FX -> state.selectedFx.title
                    FxRackPanel.SEND_REVERB -> "SEND A • STEREO REVERB"
                    FxRackPanel.SEND_DELAY -> "SEND B • PING-PONG DELAY"
                }
                val headerAccent = when (state.fxPanelMode) {
                    FxRackPanel.INSERT_FX -> state.selectedFx.accentColor
                    FxRackPanel.SEND_REVERB -> AccentAmber
                    FxRackPanel.SEND_DELAY -> AccentAmber
                }
                val allFx = FxType.entries
                val curIdx = allFx.indexOf(state.selectedFx).coerceAtLeast(0)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .background(Color(0xFF2B2B2B))
                        .border(1.dp, BevelDark)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (selectedEnabled) headerAccent else Color(0xFF3A3A3A))
                                .border(1.dp, BevelDark, RoundedCornerShape(3.dp))
                                .clickable {
                                    when (state.fxPanelMode) {
                                        FxRackPanel.INSERT_FX -> onToggleFxEnabled(state.selectedFx, track.id)
                                        FxRackPanel.SEND_REVERB -> onUpdateSendReverb { it.copy(enabled = !it.enabled) }
                                        FxRackPanel.SEND_DELAY -> onUpdateSendDelay { it.copy(enabled = !it.enabled) }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.PowerSettingsNew,
                                contentDescription = "Bypass",
                                tint = if (selectedEnabled) ChassisDeep else TextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = headerTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedEnabled) headerAccent else TextSecondary
                        )
                    }

                    if (state.fxPanelMode == FxRackPanel.INSERT_FX) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(28.dp)
                                    .clickable {
                                        val prev = allFx[(curIdx - 1 + allFx.size) % allFx.size]
                                        onSelectFx(prev)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous FX", tint = AccentAmber, modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = "${curIdx + 1}/${allFx.size} • ${state.selectedFx.shortName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(28.dp)
                                    .clickable {
                                        val next = allFx[(curIdx + 1) % allFx.size]
                                        onSelectFx(next)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.ChevronRight, contentDescription = "Next FX", tint = AccentAmber, modifier = Modifier.size(18.dp))
                            }
                        }
                    } else {
                        Text(
                            text = if (selectedEnabled) "ACTIVE" else "BYPASSED",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selectedEnabled) AccentGreen else TextMuted,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Active Module Editor Body
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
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

                // Bottom Horizontal Quick-Switch Strip for active/filtered FX
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .background(Color(0xFF171717))
                        .border(1.dp, BevelDark)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .height(24.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFF2D2D2D))
                            .border(1.dp, AccentAmber, RoundedCornerShape(3.dp))
                            .clickable { showGrid = true }
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("+ All 28 FX", style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
                    }
                    FxType.entries.forEach { fx ->
                        val active = track.fx.isEnabled(fx)
                        val isSel = state.fxPanelMode == FxRackPanel.INSERT_FX && state.selectedFx == fx
                        Row(
                            modifier = Modifier
                                .height(24.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    when {
                                        isSel -> fx.accentColor.copy(alpha = 0.28f)
                                        active -> Color(0xFF2E2A22)
                                        else -> Color(0xFF232323)
                                    }
                                )
                                .border(
                                    1.dp,
                                    when {
                                        isSel -> fx.accentColor
                                        active -> AccentAmber.copy(alpha = 0.7f)
                                        else -> Color(0xFF3A3A3A)
                                    },
                                    RoundedCornerShape(3.dp)
                                )
                                .clickable {
                                    onSetPanelMode(FxRackPanel.INSERT_FX)
                                    onSelectFx(fx)
                                }
                                .padding(horizontal = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (active) AccentGreen else TextMuted.copy(alpha = 0.35f))
                            )
                            Text(
                                text = fx.shortName,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color = if (isSel || active) TextPrimary else TextMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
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
            .background(Color(0xFF1A1A1A))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Horizontal Visual Signal Chain: IN -> [Active FX] -> OUT (Image 3 patch style)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF121212))
                .border(1.dp, Color(0xFF3E3E3E), RoundedCornerShape(4.dp))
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
                Box(Modifier.width(16.dp).height(2.dp).background(TextMuted))
                Text("No active inserts — tap power LED below to enable", style = MaterialTheme.typography.labelSmall, color = TextMuted)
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
                        .background(if (sel) AccentAmber else Color(0xFF2B2B2B))
                        .border(1.dp, if (sel) Color(0xFFFFCA8A) else Color(0xFF424242), RoundedCornerShape(4.dp))
                        .clickable { onSelectCategory(cat) }
                        .padding(horizontal = 10.dp)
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

        // Grid of All 28 Audio Evolution Effects
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 132.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(filtered, key = { it.name }) { fx ->
                val enabled = track.fx.isEnabled(fx)
                val isSel = fx == selectedFx
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (enabled) Color(0xFF332D22) else Color(0xFF272727))
                        .border(
                            width = if (isSel) 1.5.dp else 1.dp,
                            color = when {
                                enabled -> fx.accentColor
                                isSel -> AccentAmber.copy(alpha = 0.7f)
                                else -> Color(0xFF3D3D3D)
                            },
                            shape = RoundedCornerShape(4.dp)
                        )
                        .clickable { onSelectFx(fx) }
                        .padding(horizontal = 6.dp)
                        .testTag("fx_card_${fx.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Dedicated Power Button inside card (48dp touch area via padding)
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (enabled) fx.accentColor else Color(0xFF1E1E1E))
                            .border(1.dp, if (enabled) fx.accentColor else Color(0xFF4A4A4A), RoundedCornerShape(3.dp))
                            .clickable { onToggleFx(fx) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.PowerSettingsNew,
                            contentDescription = "Toggle ${fx.shortName}",
                            tint = if (enabled) ChassisDeep else TextMuted,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = fx.shortName,
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (enabled) TextPrimary else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = fx.category.label.substringBefore(" "),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 8.sp,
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
            .height(26.dp)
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

@Composable
private fun FxModeChip(
    label: String,
    active: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (active) AccentAmber else Color(0xFF2B2B2B))
            .border(1.dp, if (active) Color(0xFFFFCA8A) else Color(0xFF3F3F3F), RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = label, tint = if (active) ChassisDeep else AccentAmber, modifier = Modifier.size(14.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.5.sp,
            color = if (active) ChassisDeep else TextPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
