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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.components.FxPresetController
import com.example.ui.components.FxSignatureGlyphBackdrop
import com.example.ui.components.LocalFxPresetController
import com.example.ui.theme.*
import kotlin.math.floor

// All 63 v3.5 studio effects are now styled with the unified boutique pedal UI and available here
private val ACTIVE_LUXURY_FX: List<FxType> = FxType.entries.toList()

// The 9 core Effects slots shown directly in the left rack (matching IMG-20261229-WA7397)
private val CORE_RACK_FX: List<Pair<String, FxType>> = listOf(
    "Grand Auto-Tune" to FxType.GRAND_TUNE,
    "Grand EQ" to FxType.PEQ_2,
    "Grand Compressor" to FxType.COMPRESSOR,
    "Grand Reverb" to FxType.STEREO_REVERB,
    "Grand Delay" to FxType.PING_PONG_DELAY,
    "Grand Chorus" to FxType.CHORUS,
    "Grand Flanger" to FxType.FLANGER,
    "Grand Phaser" to FxType.PHASER,
    "Grand Limiter" to FxType.LIMITER
)

/**
 * Best Classic Music Pro — Effects Rack & Plugin Workspace
 * Directly matched to the user's reference photo (IMG-20261229-WA1881):
 * - Slim 38dp header bar: Crown + Brand | < back | Effects | [Track Dropdown] | BPM | LOOP | Time | Play | Master
 * - Left 210dp dark matte effect chain list: 9 core slots + any extra active FX,
 *   glowing orange selected outline, ON/OFF glowing pill toggle, × bypass, and vivid orange "+ Add Effect" button
 * - Right main dark rounded editor stage hosting the selected FX plugin editor live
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
    onProVocalSetup: (String) -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = state.tracks.find { it.id == state.selectedTrackId } ?: state.tracks.firstOrNull() ?: return
    var showAddPluginDialog by remember { mutableStateOf(false) }
    var trackMenuOpen by remember { mutableStateOf(false) }

    // Build rack rows: the 9 signature slots + any other enabled FX on this track
    val coreTypes = remember { CORE_RACK_FX.map { it.second }.toSet() }
    val extraActiveFx = remember(track.fx) {
        ACTIVE_LUXURY_FX.filter { it !in coreTypes && track.fx.isEnabled(it) }
    }
    val rackRows = remember(extraActiveFx) {
        CORE_RACK_FX + extraActiveFx.map { it.shortName to it }
    }

    val totalSec = state.playheadSec.coerceAtLeast(0.0)
    val mins = (totalSec / 60.0).toInt()
    val secs = (totalSec % 60.0).toInt()
    val totalBeats = totalSec * (state.bpm / 60.0)
    val bar = (totalBeats / 4.0).toInt() + 1
    val beat = (totalBeats % 4.0).toInt() + 1
    val sixteenth = ((totalBeats - floor(totalBeats)) * 4.0).toInt() + 1

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF14171C))
    ) {
        // ── Slim Top Header Bar matching reference photo (38dp) ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .background(Brush.verticalGradient(listOf(Color(0xFF1D2127), ConsoleBase)))
                .border(0.7.dp, BevelDark)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Gold Crown + Best Classic Music Pro
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.clickable(onClick = onClose)
            ) {
                CrownGlyph(color = AccentSolo, modifier = Modifier.size(16.dp))
                Text("Best Classic ", fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = TextPrimary, maxLines = 1)
                Text("Music Pro", fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = AccentAmber, maxLines = 1)
            }

            // Circular back button (<)
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF252A31))
                    .border(0.8.dp, BevelBorder, CircleShape)
                    .clickable(onClick = onClose)
                    .testTag("fx_close_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.ChevronLeft, contentDescription = "Back", tint = TextPrimary, modifier = Modifier.size(16.dp))
            }

            // Effects Title
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Effects",
                    fontFamily = SpaceGroteskFont,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    lineHeight = 14.sp
                )
                Box(Modifier.width(42.dp).height(2.dp).background(AccentAmber, RoundedCornerShape(1.dp)))
            }

            // Orange-bordered Track Dropdown Selector (🎤 Vocal ▾)
            Box {
                Row(
                    modifier = Modifier
                        .height(25.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF2A2018))
                        .border(1.dp, AccentAmber.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                        .clickable { trackMenuOpen = true }
                        .padding(horizontal = 9.dp)
                        .testTag("fx_track_dropdown"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    TrackGlyphIcon(track = track, tint = AccentGoldBright, modifier = Modifier.size(13.dp))
                    Text(track.name, fontSize = 8.8.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, maxLines = 1)
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Pick Track", tint = TextSecondary, modifier = Modifier.size(13.dp))
                }
                DropdownMenu(
                    expanded = trackMenuOpen,
                    onDismissRequest = { trackMenuOpen = false },
                    modifier = Modifier.background(StripSurface).border(0.9.dp, BevelBorder)
                ) {
                    state.tracks.forEach { tr ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = tr.name,
                                    color = if (tr.id == track.id) AccentAmber else TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = if (tr.id == track.id) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                trackMenuOpen = false
                                onSelectTrack(tr.id)
                            }
                        )
                    }
                }
            }

            // Compact Play/Pause
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(listOf(Color(0xFFFFA547), AccentAmber, Color(0xFFD9580C)))
                    )
                    .clickable(onClick = onTogglePlay)
                    .testTag("fx_play_toggle"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }

            // Compact BPM / LOOP / Time readouts matching photo
            Column(
                modifier = Modifier
                    .height(26.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(LcdScreenBg)
                    .border(0.8.dp, BevelBorder, RoundedCornerShape(5.dp))
                    .padding(horizontal = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("BPM", fontSize = 5.2.sp, color = TextMuted, lineHeight = 5.5.sp)
                Text("${state.bpm}", fontFamily = JetBrainsMonoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary, lineHeight = 10.sp)
            }

            Row(
                modifier = Modifier
                    .height(21.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (state.loopEnabled) AccentAmber.copy(alpha = 0.22f) else ModuleSurface)
                    .border(0.9.dp, if (state.loopEnabled) AccentAmber else BevelBorder, RoundedCornerShape(11.dp))
                    .padding(horizontal = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text("LOOP", fontSize = 6.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (state.loopEnabled) AccentAmber else BevelBorder)
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(if (state.loopEnabled) "ON" else "OFF", fontSize = 5.8.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                }
            }

            Column(
                modifier = Modifier
                    .height(26.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(LcdScreenBg)
                    .border(0.8.dp, BevelBorder, RoundedCornerShape(5.dp))
                    .padding(horizontal = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("%02d:%02d".format(mins, secs), fontFamily = JetBrainsMonoFont, fontSize = 8.8.sp, fontWeight = FontWeight.Bold, color = TextPrimary, lineHeight = 9.5.sp)
                Text("%02d:%02d:%02d".format(bar, beat, sixteenth), fontFamily = JetBrainsMonoFont, fontSize = 5.5.sp, color = TextMuted, lineHeight = 6.sp)
            }

            // A/B Compare snapshot state per track
            var activeSlotB by remember(track.id) { mutableStateOf(false) }
            var snapshotA by remember(track.id) { mutableStateOf<TrackFxChain?>(null) }
            var snapshotB by remember(track.id) { mutableStateOf<TrackFxChain?>(null) }

            // A/B Compare Pill
            Row(
                modifier = Modifier
                    .height(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF151920))
                    .border(0.8.dp, Color(0xFF3E4857), RoundedCornerShape(6.dp))
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .height(17.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (!activeSlotB) AccentAmber else Color.Transparent)
                        .clickable {
                            if (activeSlotB) {
                                snapshotB = track.fx
                                val target = snapshotA ?: track.fx
                                activeSlotB = false
                                onUpdateFx { target }
                            }
                        }
                        .padding(horizontal = 6.dp)
                        .testTag("fx_ab_slot_a"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "A",
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (!activeSlotB) Color(0xFF181207) else TextSecondary
                    )
                }
                Box(
                    modifier = Modifier
                        .height(17.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (activeSlotB) AccentCyan else Color.Transparent)
                        .clickable {
                            if (!activeSlotB) {
                                snapshotA = track.fx
                                val target = snapshotB ?: track.fx
                                activeSlotB = true
                                onUpdateFx { target }
                            }
                        }
                        .padding(horizontal = 6.dp)
                        .testTag("fx_ab_slot_b"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "B",
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (activeSlotB) Color(0xFF0A1B24) else TextSecondary
                    )
                }
            }

            // Reset selected FX to clean factory defaults
            FxMiniSendPill("RST", false) {
                if (state.fxPanelMode == FxRackPanel.INSERT_FX) {
                    onUpdateFx { cur -> resetFxModuleToDefault(cur, state.selectedFx) }
                }
            }

            // Quick Send Reverb / Delay pills
            FxMiniSendPill("REV", state.fxPanelMode == FxRackPanel.SEND_REVERB) {
                onSetPanelMode(FxRackPanel.SEND_REVERB)
            }
            FxMiniSendPill("DLY", state.fxPanelMode == FxRackPanel.SEND_DELAY) {
                onSetPanelMode(FxRackPanel.SEND_DELAY)
            }
        }

        // ── Main Two-Pane Effects Workspace (Left Effect List + Right Plugin Editor) ──
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // LEFT: Sleek Dark Effect Rack List + 1-Tap Vocal Chain & Custom Saved Presets + Orange "+ Add Effect" Button (218dp)
            val chainCtx = LocalContext.current
            var activeChainPreset by remember(track.id) { mutableStateOf<VocalChainPreset?>(null) }
            var activeUserChainId by remember(track.id) { mutableStateOf<String?>(null) }
            var userChains by remember { mutableStateOf(UserChainPresetStore.loadAll(chainCtx)) }
            var showSaveChainDialog by remember { mutableStateOf(false) }
            var saveChainName by remember { mutableStateOf("") }
            Column(
                modifier = Modifier
                    .width(218.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFF151920))
                        .border(0.8.dp, Color(0xFF333B47), RoundedCornerShape(7.dp))
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        "CHAIN",
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 6.2.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AccentGoldBright,
                        modifier = Modifier.padding(horizontal = 3.dp)
                    )
                    // 1-tap Pro Vocal Setup pill (Gate + Denoiser + De-Esser + EQ + Comp + Tune)
                    Box(
                        modifier = Modifier
                            .height(17.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Brush.horizontalGradient(listOf(AccentGoldBright, AccentAmber)))
                            .clickable {
                                activeUserChainId = null
                                activeChainPreset = VocalChainPreset.BONGO_FLAVA
                                onProVocalSetup(track.id)
                            }
                            .padding(horizontal = 6.dp)
                            .testTag("vocal_chain_pro_setup_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "PRO",
                            fontSize = 6.6.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF1A1208),
                            maxLines = 1
                        )
                    }
                    // Save current track FX chain pill
                    Box(
                        modifier = Modifier
                            .height(17.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF3A2C12))
                            .border(0.8.dp, AccentGoldBright, RoundedCornerShape(4.dp))
                            .clickable {
                                saveChainName = "${track.name} Chain"
                                showSaveChainDialog = true
                            }
                            .padding(horizontal = 6.dp)
                            .testTag("vocal_chain_save_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+ SAVE",
                            fontSize = 6.6.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AccentGoldBright,
                            maxLines = 1
                        )
                    }
                    // Saved custom user chains
                    userChains.forEach { saved ->
                        val isSavedActive = activeUserChainId == saved.id
                        Row(
                            modifier = Modifier
                                .height(17.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (isSavedActive) Color(0xFF1D4F63) else Color(0xFF1E2B36))
                                .border(
                                    0.7.dp,
                                    if (isSavedActive) AccentCyan else Color(0xFF3B6578),
                                    RoundedCornerShape(4.dp)
                                )
                                .clickable {
                                    activeChainPreset = null
                                    activeUserChainId = saved.id
                                    onUpdateFx { saved.fx }
                                }
                                .padding(start = 6.dp, end = 3.dp)
                                .testTag("user_chain_${saved.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = saved.name,
                                fontSize = 6.6.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFDDF5FF),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 76.dp)
                            )
                            Text(
                                text = "×",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFF9B9B),
                                modifier = Modifier
                                    .clickable {
                                        userChains = UserChainPresetStore.delete(chainCtx, saved.id)
                                        if (activeUserChainId == saved.id) activeUserChainId = null
                                    }
                                    .padding(horizontal = 2.dp)
                                    .testTag("user_chain_del_${saved.id}")
                            )
                        }
                    }
                    // Built-in 1-tap vocal chain presets
                    VocalChainPreset.entries.forEach { preset ->
                        val isActive = activeChainPreset == preset && preset != VocalChainPreset.CLEAR
                        Box(
                            modifier = Modifier
                                .height(17.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    when {
                                        preset == VocalChainPreset.CLEAR -> Color(0xFF361F22)
                                        isActive -> AccentAmber
                                        else -> Color(0xFF252B36)
                                    }
                                )
                                .border(
                                    0.7.dp,
                                    when {
                                        preset == VocalChainPreset.CLEAR -> Color(0xFF8C454A)
                                        isActive -> Color(0xFFFFD18A)
                                        else -> Color(0xFF3D4554)
                                    },
                                    RoundedCornerShape(4.dp)
                                )
                                .clickable {
                                    activeUserChainId = null
                                    activeChainPreset = if (preset == VocalChainPreset.CLEAR) null else preset
                                    onUpdateFx { it.applyVocalChainPreset(preset) }
                                }
                                .padding(horizontal = 6.dp)
                                .testTag("vocal_chain_${preset.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset.label,
                                fontSize = 6.8.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isActive) Color(0xFF1A1208) else Color(0xFFE5EAF2),
                                maxLines = 1
                            )
                        }
                    }
                }
                if (showSaveChainDialog) {
                    AlertDialog(
                        onDismissRequest = { showSaveChainDialog = false },
                        containerColor = Color(0xFF1F242C),
                        titleContentColor = AccentGoldBright,
                        title = { Text("Save FX Chain", fontSize = 14.sp, fontWeight = FontWeight.Bold) },
                        text = {
                            OutlinedTextField(
                                value = saveChainName,
                                onValueChange = { if (it.length <= 24) saveChainName = it },
                                singleLine = true,
                                label = { Text("Chain name", fontSize = 11.sp) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = AccentAmber,
                                    unfocusedBorderColor = Color(0xFF4C5566),
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    focusedLabelColor = AccentAmber,
                                    unfocusedLabelColor = TextMuted
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("save_chain_name_input")
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    val clean = saveChainName.trim()
                                    if (clean.isNotEmpty()) {
                                        userChains = UserChainPresetStore.save(chainCtx, clean, track.fx)
                                        activeChainPreset = null
                                        activeUserChainId = userChains.firstOrNull()?.id
                                    }
                                    showSaveChainDialog = false
                                },
                                modifier = Modifier.testTag("save_chain_confirm_btn")
                            ) {
                                Text("Save", color = AccentAmber, fontWeight = FontWeight.Bold)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showSaveChainDialog = false }) {
                                Text("Cancel", color = TextSecondary)
                            }
                        }
                    )
                }
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF191D23))
                        .border(0.8.dp, Color(0xFF2D333D), RoundedCornerShape(10.dp))
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(rackRows, key = { it.second.name }) { (displayName, fx) ->
                        val isEnabled = track.fx.isEnabled(fx)
                        val isSel = state.fxPanelMode == FxRackPanel.INSERT_FX && state.selectedFx == fx

                        EffectSlotRow(
                            title = displayName,
                            fx = fx,
                            enabled = isEnabled,
                            selected = isSel,
                            onSelect = {
                                onSetPanelMode(FxRackPanel.INSERT_FX)
                                onSelectFx(fx)
                            },
                            onToggle = { onToggleFxEnabled(fx, track.id) },
                            onDisable = {
                                if (isEnabled) onToggleFxEnabled(fx, track.id)
                            }
                        )
                    }
                }

                // Bottom pinned big vivid orange "+ Add Effect" button matching photo
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .shadow(6.dp, RoundedCornerShape(8.dp), ambientColor = AccentAmber, spotColor = AccentAmber)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(AccentGoldBright, AccentAmber, Color(0xFFD9580C))
                            )
                        )
                        .clickable { showAddPluginDialog = true }
                        .testTag("fx_add_effect_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Effect", tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Add Effect",
                        fontFamily = SpaceGroteskFont,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            // RIGHT: Rounded Dark Editor Stage hosting selected FX plugin live
            val isInsertMode = state.fxPanelMode == FxRackPanel.INSERT_FX
            val stageGlowColor: Color? = if (!isInsertMode) null else fxStageGlowColor(state.selectedFx)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(
                        if (stageGlowColor != null) {
                            Modifier.shadow(
                                elevation = 10.dp,
                                shape = RoundedCornerShape(11.dp),
                                ambientColor = stageGlowColor,
                                spotColor = stageGlowColor
                            )
                        } else Modifier
                    )
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF131C2B), Color(0xFF11151D))
                        )
                    )
                    .border(
                        width = if (stageGlowColor != null) 1.3.dp else 1.dp,
                        color = stageGlowColor?.copy(alpha = 0.85f) ?: AccentAmber.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(11.dp)
                    )
            ) {
                when (state.fxPanelMode) {
                    FxRackPanel.INSERT_FX -> {
                        val presetCtrl = remember(state.selectedFx, track.fx) {
                            FxPresetController(
                                fxType = state.selectedFx,
                                currentChain = track.fx,
                                onUpdateFx = onUpdateFx,
                                onOpenBrowser = { showAddPluginDialog = true }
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
                    FxRackPanel.SEND_REVERB -> FruityReeverb2Faceplate(
                        title = "SEND • Reverb",
                        enabled = state.sendReverb.enabled,
                        sizeVal = state.sendReverb.roomSize,
                        decayVal = (state.sendReverb.mass * 0.85f).coerceIn(0.05f, 0.98f),
                        preDelayMs = state.sendReverb.preDelayMs,
                        dampingVal = state.sendReverb.damping,
                        lowCutHz = 140f,
                        highCutHz = 4000f + (1f - state.sendReverb.damping) * 12000f,
                        modVal = state.sendReverb.depth,
                        mixVal = state.sendReverb.mix,
                        outLevel = state.meters.masterPeakL,
                        onToggleEnabled = { onUpdateSendReverb { it.copy(enabled = !it.enabled) } },
                        onSize = { v -> onUpdateSendReverb { it.copy(roomSize = v) } },
                        onDecay = { v -> onUpdateSendReverb { it.copy(mass = v) } },
                        onPreDelay = { v -> onUpdateSendReverb { it.copy(preDelayMs = v) } },
                        onDamping = { v -> onUpdateSendReverb { it.copy(damping = v) } },
                        onLowCut = {},
                        onHighCut = { v -> onUpdateSendReverb { it.copy(damping = (1f - (v - 4000f) / 12000f).coerceIn(0f, 1f)) } },
                        onMod = { v -> onUpdateSendReverb { it.copy(depth = v) } },
                        onMix = { v -> onUpdateSendReverb { it.copy(mix = v) } }
                    )
                    FxRackPanel.SEND_DELAY -> FruityDelay3Faceplate(
                        title = "SEND • Delay",
                        enabled = state.sendDelay.enabled,
                        timeMs = state.sendDelay.timeMs,
                        feedback = state.sendDelay.feedback,
                        lowCutHz = 120f,
                        highCutHz = 1800f + state.sendDelay.tone * 12000f,
                        modDepth = 0.25f,
                        pingPong = true,
                        mix = state.sendDelay.mix,
                        outLevel = state.meters.masterPeakR,
                        onToggleEnabled = { onUpdateSendDelay { it.copy(enabled = !it.enabled) } },
                        onTime = { v -> onUpdateSendDelay { it.copy(timeMs = v) } },
                        onFeedback = { v -> onUpdateSendDelay { it.copy(feedback = v) } },
                        onLowCut = {},
                        onHighCut = { v -> onUpdateSendDelay { it.copy(tone = ((v - 1800f) / 12000f).coerceIn(0f, 1f)) } },
                        onMod = {},
                        onPingPong = {},
                        onMix = { v -> onUpdateSendDelay { it.copy(mix = v) } }
                    )
                }
            }
        }
    }

    // "+ Add Effect" Full Plugin Picker Dialog (all 60+ plugins & categories intact!)
    if (showAddPluginDialog) {
        AddEffectPickerDialog(
            track = track,
            selectedCategory = state.selectedFxCategory,
            onSelectCategory = onSelectCategory,
            onPickFx = { fx ->
                if (!track.fx.isEnabled(fx)) onToggleFxEnabled(fx, track.id)
                onSetPanelMode(FxRackPanel.INSERT_FX)
                onSelectFx(fx)
                showAddPluginDialog = false
            },
            onDismiss = { showAddPluginDialog = false }
        )
    }
}

@Composable
private fun EffectSlotRow(
    title: String,
    fx: FxType,
    enabled: Boolean,
    selected: Boolean,
    onSelect: () -> Unit,
    onToggle: () -> Unit,
    onDisable: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(31.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(
                when {
                    selected -> Brush.horizontalGradient(listOf(Color(0xFF3E2614), Color(0xFF232226)))
                    else -> Brush.horizontalGradient(listOf(Color(0xFF21262E), Color(0xFF1C2027)))
                }
            )
            .border(
                width = if (selected) 1.2.dp else 0.7.dp,
                color = if (selected) AccentAmber else Color(0xFF2E343E),
                shape = RoundedCornerShape(7.dp)
            )
            .clickable(onClick = onSelect)
            .padding(horizontal = 7.dp)
            .testTag("fx_card_${fx.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(
            imageVector = fxSignatureIcon(fx),
            contentDescription = title,
            tint = if (selected || enabled) AccentGoldBright else TextMuted,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = title,
            fontSize = 8.6.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected || enabled) TextPrimary else TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        // Glowing ON/OFF pill toggle switch matching photo
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(
                        if (enabled) Brush.horizontalGradient(listOf(Color(0xFF4AD66D), AccentAmber))
                        else Brush.horizontalGradient(listOf(Color(0xFF343A43), Color(0xFF2A2F37)))
                    )
                    .clickable(onClick = onToggle),
                contentAlignment = if (enabled) Alignment.CenterEnd else Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .padding(1.5.dp)
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(if (enabled) Color.White else Color(0xFF8C95A1))
                )
            }
            Text(
                text = if (enabled) "ON" else "OFF",
                fontSize = 6.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) AccentGreen else TextMuted,
                modifier = Modifier.width(18.dp)
            )
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Disable $title",
                tint = if (selected) AccentGoldBright else TextMuted.copy(alpha = 0.7f),
                modifier = Modifier
                    .size(12.dp)
                    .clickable(onClick = onDisable)
            )
        }
    }
}

@Composable
private fun FxMiniSendPill(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(22.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(if (active) AccentAmber else ModuleSurface)
            .border(0.8.dp, if (active) AccentGoldBright else BevelBorder, RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 7.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) Color.White else TextSecondary
        )
    }
}

@Composable
private fun AddEffectPickerDialog(
    track: StudioTrack,
    selectedCategory: FxCategory,
    onSelectCategory: (FxCategory) -> Unit,
    onPickFx: (FxType) -> Unit,
    onDismiss: () -> Unit
) {
    val filtered = remember(selectedCategory) {
        if (selectedCategory == FxCategory.ALL) ACTIVE_LUXURY_FX
        else ACTIVE_LUXURY_FX.filter { it.category == selectedCategory }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1A1E24),
        titleContentColor = AccentGoldBright,
        title = {
            Text(
                text = "Add Effect — ${track.name}",
                fontFamily = SpaceGroteskFont,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().height(230.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    FxCategory.entries.forEach { cat ->
                        val sel = cat == selectedCategory
                        Box(
                            modifier = Modifier
                                .height(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (sel) AccentAmber else ModuleSurface)
                                .border(0.8.dp, if (sel) AccentGoldBright else BevelBorder, RoundedCornerShape(6.dp))
                                .clickable { onSelectCategory(cat) }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (cat == FxCategory.ALL) "All (${ACTIVE_LUXURY_FX.size})" else cat.label,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (sel) Color.White else TextSecondary
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filtered, key = { it.name }) { fx ->
                        val en = track.fx.isEnabled(fx)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (en) Color(0xFF332216) else Color(0xFF232830))
                                .border(0.8.dp, if (en) AccentAmber else BevelBorder, RoundedCornerShape(6.dp))
                                .clickable { onPickFx(fx) }
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(34.dp)
                                    .height(22.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF15181D)),
                                contentAlignment = Alignment.Center
                            ) {
                                FxSignatureGlyphBackdrop(fxType = fx)
                                Icon(fxSignatureIcon(fx), contentDescription = null, tint = AccentGoldBright, modifier = Modifier.size(13.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(fx.title, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(fx.subtitle, fontSize = 7.5.sp, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                text = if (en) "ACTIVE" else "+ ADD",
                                fontSize = 7.2.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (en) AccentGreen else AccentGoldBright
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = AccentAmber, fontWeight = FontWeight.Bold) }
        }
    )
}

private fun fxSignatureIcon(fx: FxType): ImageVector = when (fx) {
    FxType.GRAND_REVERB, FxType.GRAND_REEVERB, FxType.STEREO_REVERB, FxType.REEVERB_2, FxType.DE_REVERB -> Icons.Filled.Waves
    FxType.GRAND_DELAY, FxType.H_DELAY, FxType.PING_PONG_DELAY, FxType.STEALTH_DELAY -> Icons.Filled.Replay
    FxType.GRAND_COMPRESSOR, FxType.COMPRESSOR, FxType.MULTIBAND_COMP, FxType.GRAND_LIMITER,
    FxType.LIMITER, FxType.VOCAL_LEVELER, FxType.ONE_KNOB_PUNCHY, FxType.ONE_KNOB_LOUDER, FxType.ONE_KNOB_PUMPER,
    FxType.FL_SOUNDGOODIZER, FxType.FL_GROSS_BEAT, FxType.FL_TRANSIENT -> Icons.Filled.Speed
    FxType.GRAND_EQ, FxType.EQ_3BAND, FxType.EQ_4BAND, FxType.PEQ_2, FxType.DYNAMIC_EQ, FxType.TUNE_EQ, FxType.ONE_KNOB_BRIGHTER,
    FxType.FL_BASS_BOOST, FxType.FL_FREQ_SPLITTER -> Icons.Filled.Equalizer
    FxType.GRAND_SATURATOR, FxType.SATURATOR, FxType.GUITAR_AMP, FxType.ONE_KNOB_DRIVER, FxType.VINTAGE_LOFI,
    FxType.FL_SQUEEZE, FxType.FL_EFFECTOR -> Icons.Filled.Whatshot
    FxType.TELEPHONE -> Icons.Filled.Call
    FxType.UNDERWATER -> Icons.Filled.WaterDrop
    FxType.FL_PANOMATIC -> Icons.Filled.SurroundSound
    FxType.GRAND_DE_ESSER, FxType.DE_ESSER, FxType.GRAND_DENOISER, FxType.DENOISER,
    FxType.GRAND_GATE, FxType.GATE_EXPANDER, FxType.LOVE_PHILTER, FxType.ONE_KNOB_FILTER -> Icons.Filled.FilterAlt
    FxType.GRAND_TUNE, FxType.VOCAL_TUNE_LITE, FxType.GRAND_HARMONIZER, FxType.VOCAL_HARMONIZER, FxType.VOCAL_HARMONIZER_2 -> Icons.Filled.Mic
    FxType.STEREO_WIDTH, FxType.ONE_KNOB_WIDER, FxType.ONE_KNOB_SMOOTHER, FxType.VOCAL_ENHANCER -> Icons.Filled.SurroundSound
    else -> Icons.Filled.GraphicEq
}

private fun fxStageGlowColor(fx: FxType): Color = when (fx) {
    FxType.GRAND_TUNE, FxType.VOCAL_TUNE_LITE -> Color(0xFF2B95F2)
    FxType.GRAND_HARMONIZER, FxType.VOCAL_HARMONIZER, FxType.LOVE_PHILTER -> Color(0xFF9C5DE8)
    FxType.VOCAL_HARMONIZER_2, FxType.UNDERWATER, FxType.DENOISER, FxType.GRAND_DENOISER,
    FxType.FL_TRANSIENT, FxType.FL_PANOMATIC, FxType.ONE_KNOB_WIDER -> Color(0xFF24A1DF)
    FxType.PEQ_2, FxType.GRAND_EQ -> Color(0xFFD6B256)
    FxType.EQ_3BAND, FxType.EQ_4BAND, FxType.DYNAMIC_EQ,
    FxType.TUNE_EQ, FxType.VOCAL_ENHANCER, FxType.FL_BASS_BOOST, FxType.FL_FREQ_SPLITTER -> Color(0xFF2EC474)
    FxType.COMPRESSOR, FxType.GRAND_COMPRESSOR, FxType.GRAND_SATURATOR, FxType.VOCAL_LEVELER, FxType.MULTIBAND_COMP,
    FxType.ONE_KNOB_PUNCHY -> Color(0xFFE04652)
    FxType.STEREO_REVERB, FxType.GRAND_REVERB, FxType.GRAND_REEVERB, FxType.REEVERB_2 -> Color(0xFFFF66B2)
    FxType.PING_PONG_DELAY, FxType.GRAND_DELAY -> Color(0xFFFFA84D)
    FxType.CHORUS, FxType.CHORUS_ENSEMBLE, FxType.GRAND_CHORUS -> Color(0xFF63B3FF)
    FxType.FLANGER, FxType.TREMOLO -> Color(0xFFEDAA26)
    FxType.PHASER -> Color(0xFFF98827)
    FxType.LIMITER, FxType.GRAND_LIMITER -> Color(0xFFFFB240)
    FxType.H_DELAY, FxType.SATURATOR, FxType.GUITAR_AMP,
    FxType.ONE_KNOB_DRIVER, FxType.ONE_KNOB_PUMPER, FxType.FL_GROSS_BEAT -> Color(0xFFE66B2C)
    FxType.VINTAGE_LOFI, FxType.TELEPHONE, FxType.FL_SQUEEZE, FxType.ONE_KNOB_SMOOTHER -> Color(0xFFC98C3D)
    FxType.DE_REVERB, FxType.STEREO_WIDTH, FxType.GRAND_GATE, FxType.GATE_EXPANDER -> Color(0xFF2EB392)
    FxType.GRAND_DE_ESSER, FxType.DE_ESSER, FxType.FL_EFFECTOR -> Color(0xFFE85A7F)
    FxType.STEALTH_DELAY, FxType.ONE_KNOB_BRIGHTER, FxType.ONE_KNOB_LOUDER,
    FxType.ONE_KNOB_FILTER, FxType.FL_SOUNDGOODIZER -> Color(0xFFF0BA26)
}
