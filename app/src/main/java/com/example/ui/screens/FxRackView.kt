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
import com.example.ui.theme.*

private val FxGoldBrush = Brush.verticalGradient(
    listOf(Color(0xFFF0D39B), Color(0xFFC89D58))
)
private val FxRowBg = Brush.horizontalGradient(
    listOf(Color(0xFF171C28), Color(0xFF121621))
)
private val FxRowBgGrand = Brush.horizontalGradient(
    listOf(Color(0xFF211E1B), Color(0xFF141722))
)
private val FxRowBgActive = Brush.horizontalGradient(
    listOf(Color(0xFF2A241B), Color(0xFF181C26))
)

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

    val selectedEnabled = when (state.fxPanelMode) {
        FxRackPanel.INSERT_FX -> track.fx.isEnabled(state.selectedFx)
        FxRackPanel.SEND_REVERB -> state.sendReverb.enabled
        FxRackPanel.SEND_DELAY -> state.sendDelay.enabled
    }

    val allFx = FxType.entries
    val curIdx = allFx.indexOf(state.selectedFx).coerceAtLeast(0)
    val headerTitle = when {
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
            .background(Color(0xFF0E121B))
    ) {
        // Luxury Obsidian-Navy Top Bar (44dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(Brush.verticalGradient(listOf(Color(0xFF191F2C), Color(0xFF111520))))
                .border(0.75.dp, Color(0xFF283044))
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Brushed-gold EDITOR / FX LIST toggle pill
            Row(
                modifier = Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (showGrid) FxGoldBrush else Brush.verticalGradient(listOf(Color(0xFF222938), Color(0xFF191E2A))))
                    .border(1.dp, if (showGrid) Color(0xFFFFE4B0) else Color(0xFF39435A), RoundedCornerShape(6.dp))
                    .clickable { showGrid = !showGrid }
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

            FxTopPill("REV", !showGrid && state.fxPanelMode == FxRackPanel.SEND_REVERB) {
                showGrid = false; onSetPanelMode(FxRackPanel.SEND_REVERB)
            }
            FxTopPill("DLY", !showGrid && state.fxPanelMode == FxRackPanel.SEND_DELAY) {
                showGrid = false; onSetPanelMode(FxRackPanel.SEND_DELAY)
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
                    .background(Color(0xFF111621))
                    .padding(6.dp)
            ) {
                when (state.fxPanelMode) {
                    FxRackPanel.INSERT_FX -> FxModuleEditorContent(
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
        if (selectedCategory == FxCategory.ALL) FxType.entries
        else FxType.entries.filter { it.category == selectedCategory }
    }

    Column(
        modifier = modifier
            .background(Color(0xFF0E121B))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Sleek Signal Chain Bar: IN — active inserts — OUT
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(Color(0xFF121622))
                .border(1.dp, Color(0xFF2D364B), RoundedCornerShape(7.dp))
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
                val chipLabel = if (cat == FxCategory.ALL) "All (${FxType.entries.size})" else cat.label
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
