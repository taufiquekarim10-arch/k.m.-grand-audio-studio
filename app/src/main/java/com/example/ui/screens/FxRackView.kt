package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.theme.*

@Composable
fun FxRackView(
    state: StudioUiState,
    onSelectTrack: (String) -> Unit,
    onSelectCategory: (FxCategory) -> Unit,
    onSelectFx: (FxType) -> Unit,
    onSetPanelMode: (FxRackPanel) -> Unit,
    onToggleFxEnabled: (FxType) -> Unit,
    onUpdateFx: ((TrackFxChain) -> TrackFxChain) -> Unit,
    onUpdateSendReverb: ((StereoReverbParams) -> StereoReverbParams) -> Unit,
    onUpdateSendDelay: ((PingPongDelayParams) -> PingPongDelayParams) -> Unit,
    modifier: Modifier = Modifier
) {
    val track = state.tracks.find { it.id == state.selectedTrackId } ?: state.tracks.firstOrNull()
    if (track == null) return

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ChassisDeep)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Track selector & Insert / Send A / Send B mode bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            state.tracks.forEach { tr ->
                val sel = tr.id == track.id
                val col = Color(tr.colorHex)
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (sel) ModuleRaised else StripSurface)
                        .border(1.dp, if (sel) col else BevelBorder, RoundedCornerShape(6.dp))
                        .clickable { onSelectTrack(tr.id) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("fx_track_${tr.name.lowercase().replace(' ', '_')}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(col))
                    Text(
                        text = tr.name,
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 11.sp,
                        color = if (sel) TextPrimary else TextSecondary
                    )
                    val cnt = tr.fx.activeCount()
                    if (cnt > 0) {
                        Text(
                            text = "$cnt",
                            style = MaterialTheme.typography.labelSmall,
                            color = AccentCyan
                        )
                    }
                }
            }
            Spacer(Modifier.width(6.dp))
            SendModePill("INSERT (23)", state.fxPanelMode == FxRackPanel.INSERT_FX, AccentCyan) {
                onSetPanelMode(FxRackPanel.INSERT_FX)
            }
            SendModePill("SEND A: REV", state.fxPanelMode == FxRackPanel.SEND_REVERB, AccentGreen) {
                onSetPanelMode(FxRackPanel.SEND_REVERB)
            }
            SendModePill("SEND B: DLY", state.fxPanelMode == FxRackPanel.SEND_DELAY, AccentAmber) {
                onSetPanelMode(FxRackPanel.SEND_DELAY)
            }
        }

        if (state.fxPanelMode == FxRackPanel.INSERT_FX) {
            // Category filter tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                FxCategory.entries.forEach { cat ->
                    val active = state.selectedFxCategory == cat
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (active) AccentCyan.copy(alpha = 0.2f) else StripSurface)
                            .border(1.dp, if (active) AccentCyan else BevelBorder, RoundedCornerShape(16.dp))
                            .clickable { onSelectCategory(cat) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("fx_cat_${cat.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = if (active) AccentCyan else TextSecondary,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            // Horizontal Insert FX Module Slot Rail
            val visibleFx = remember(state.selectedFxCategory) {
                if (state.selectedFxCategory == FxCategory.ALL) FxType.entries
                else FxType.entries.filter { it.category == state.selectedFxCategory }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                visibleFx.forEach { fxType ->
                    val selected = state.selectedFx == fxType
                    val enabled = track.fx.isEnabled(fxType)
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (selected) ModuleRaised else StripSurface
                            )
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) fxType.accentColor else if (enabled) fxType.accentColor.copy(alpha = 0.45f) else BevelBorder,
                                shape = RoundedCornerShape(6.dp)
                            )
                            .clickable { onSelectFx(fxType) }
                            .padding(horizontal = 9.dp, vertical = 7.dp)
                            .testTag("fx_chip_${fxType.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (enabled) fxType.accentColor else TextMuted.copy(alpha = 0.35f))
                        )
                        Text(
                            text = fxType.shortName,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected || enabled) TextPrimary else TextSecondary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            // Main Module Hardware Faceplate Editor
            val currentFx = state.selectedFx
            val isOn = track.fx.isEnabled(currentFx)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.verticalGradient(listOf(ModuleSurface, ConsoleBase))
                    )
                    .border(1.dp, if (isOn) currentFx.accentColor.copy(alpha = 0.7f) else BevelBorder, RoundedCornerShape(10.dp))
                    .padding(10.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Module Header: Title + Power LED Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentFx.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontSize = 17.sp,
                            color = currentFx.accentColor
                        )
                        Text(
                            text = "${track.name}  •  ${currentFx.category.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isOn) currentFx.accentColor else ModuleRaised)
                            .border(1.dp, if (isOn) currentFx.accentColor else BevelBorder, RoundedCornerShape(20.dp))
                            .clickable { onToggleFxEnabled(currentFx) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("fx_power_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Filled.PowerSettingsNew,
                            contentDescription = "Toggle ${currentFx.title}",
                            tint = if (isOn) ChassisDeep else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isOn) "ON" else "BYPASS",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isOn) ChassisDeep else TextSecondary
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))

                FxModuleEditorBody(
                    fxType = currentFx,
                    fx = track.fx,
                    meters = state.meters,
                    trackId = track.id,
                    onUpdateFx = onUpdateFx
                )
            }
        } else if (state.fxPanelMode == FxRackPanel.SEND_REVERB) {
            // Send A: Stereo Reverb Bus Editor
            SendBusFaceplate(
                title = "SEND A: STEREO REVERB",
                subtitle = "Global Aux Bus  •  Fed by REV knobs in Mixer",
                enabled = state.sendReverb.enabled,
                accentColor = AccentGreen,
                onToggle = { onUpdateSendReverb { it.copy(enabled = !it.enabled) } },
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                StereoReverbEditor(
                    params = state.sendReverb,
                    showMix = false,
                    accentColor = AccentGreen,
                    onChange = { next -> onUpdateSendReverb { next } }
                )
            }
        } else {
            // Send B: Ping-Pong Delay Bus Editor
            SendBusFaceplate(
                title = "SEND B: PING-PONG DELAY",
                subtitle = "Global Stereo Aux Bus  •  Fed by DLY knobs in Mixer",
                enabled = state.sendDelay.enabled,
                accentColor = AccentAmber,
                onToggle = { onUpdateSendDelay { it.copy(enabled = !it.enabled) } },
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                PingPongDelayEditor(
                    params = state.sendDelay,
                    accentColor = AccentAmber,
                    onChange = { next -> onUpdateSendDelay { next } }
                )
            }
        }
    }
}

@Composable
private fun SendModePill(
    label: String,
    active: Boolean,
    color: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) color else ConsoleBase)
            .border(1.dp, if (active) color else BevelBorder, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) ChassisDeep else color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SendBusFaceplate(
    title: String,
    subtitle: String,
    enabled: Boolean,
    accentColor: Color,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(listOf(ModuleSurface, ConsoleBase)))
            .border(1.dp, if (enabled) accentColor.copy(alpha = 0.7f) else BevelBorder, RoundedCornerShape(10.dp))
            .padding(12.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontSize = 16.sp, color = accentColor)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (enabled) accentColor else ModuleRaised)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (enabled) "ON" else "OFF",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) ChassisDeep else TextSecondary
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        content()
    }
}
