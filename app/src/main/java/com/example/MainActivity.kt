package com.example

import android.Manifest
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.StudioTab
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.viewmodel.StudioViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                BestClassicMusicProApp()
            }
        }
    }
}

@Composable
fun BestClassicMusicProApp(viewModel: StudioViewModel = viewModel()) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showNewProjectDialog by remember { mutableStateOf(false) }
    var pendingDeleteTrackId by remember { mutableStateOf<String?>(null) }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.restartEngineWithMicPermission()
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importAudio(context, it) }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/wav")
    ) { uri ->
        uri?.let { viewModel.exportMasterWav(context, it) }
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.startEngine(context, granted)
    }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearStatus()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(ChassisDeep),
        containerColor = ChassisDeep,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        val isFullscreenOverlay = state.settingsOpen || state.activeTab == StudioTab.FX || state.activeTab == StudioTab.TUNE_PRO
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (state.settingsOpen) {
                StudioSettingsView(
                    state = state,
                    onSelectTab = viewModel::setSettingsTab,
                    onUpdateSettings = viewModel::updateAudioSettings,
                    onRefreshDevices = { viewModel.refreshAudioDevices(context) },
                    onRunCalibration = {
                        val granted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            if (!state.hasMicPermission) viewModel.restartEngineWithMicPermission()
                            viewModel.runCalibration()
                        }
                    },
                    onPlayTestPulse = viewModel::playTestPulse,
                    onRunAutoMix = viewModel::runAutoMix,
                    onRunAutoMaster = viewModel::runAutoMaster,
                    onClose = viewModel::closeSettings
                )
                return@Column
            }

            // Top compact toolbar (hidden inside FX / Tune Pro / Setup for full-height workspace)
            if (!isFullscreenOverlay) {
                StudioTopToolbar(
                    state = state,
                    onSelectTab = viewModel::selectTab,
                    onCycleNext = viewModel::cycleNextTab,
                    onSetTool = viewModel::setTimelineTool,
                    onSplit = viewModel::splitSelectedClip,
                    onDelete = viewModel::deleteSelectedClip,
                    onUndo = viewModel::undo,
                    onRedo = viewModel::redo,
                    onImport = { importLauncher.launch(arrayOf("audio/*")) },
                    onAddTrack = viewModel::addTrack,
                    onNewProject = { showNewProjectDialog = true },
                    onToggleMetronome = viewModel::toggleMetronome,
                    onToggleLoop = viewModel::toggleAutoLoop,
                    onOpenSettings = { viewModel.openSettings(0) },
                    onBpmDelta = viewModel::adjustBpm
                )
            }

            // Main landscape workspace across all 5 views
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Crossfade(
                    targetState = state.activeTab,
                    animationSpec = tween(140),
                    label = "studio_tab_transition"
                ) { tab ->
                    when (tab) {
                        StudioTab.ARRANGE -> ArrangeView(
                            state = state,
                            onSelectTrack = viewModel::selectTrack,
                            onOpenTrackFx = viewModel::openTrackFx,
                            onUpdateTrack = viewModel::updateTrack,
                            onCycleRouting = viewModel::cycleRouting,
                            onSelectClip = viewModel::selectClip,
                            onMoveClip = viewModel::moveClip,
                            onSeek = viewModel::seekTo,
                            onZoomIn = viewModel::zoomIn,
                            onZoomOut = viewModel::zoomOut,
                            onAddTrack = viewModel::addTrack,
                            onOpenMixer = { viewModel.selectTab(StudioTab.MIXER) },
                            onOpenTunePro = { viewModel.openTunePro(false) },
                            onToggleMonitor = viewModel::toggleTrackMonitor,
                            onDenoiseClip = viewModel::denoiseSelectedClip,
                            onNormalizeClip = viewModel::normalizeSelectedClip,
                            onSplitClip = viewModel::splitSelectedClip,
                            onDuplicateClip = viewModel::duplicateSelectedClip,
                            onDeleteClip = viewModel::deleteSelectedClip,
                            onDeleteTrack = { id -> pendingDeleteTrackId = id }
                        )
                        StudioTab.MIXER -> MixerView(
                            state = state,
                            onSelectTrack = viewModel::selectTrack,
                            onOpenTrackFx = viewModel::openTrackFx,
                            onToggleFx = viewModel::toggleFxEnabled,
                            onUpdateTrack = viewModel::updateTrack,
                            onCycleMixerPage = viewModel::cycleMixerPage,
                            onCycleRouting = viewModel::cycleRouting,
                            onToggleMonitor = viewModel::toggleTrackMonitor,
                            onRunAutoMix = viewModel::runAutoMix,
                            onUpdateMaster = viewModel::updateMaster
                        )
                        StudioTab.TUNE_PRO -> VocalTuneProView(
                            state = state,
                            onUpdateTrack = viewModel::updateTrack,
                            onUpdateFx = viewModel::updateSelectedTrackFx,
                            onToggleEditorMode = viewModel::setTuneEditorMode,
                            onMovePitchBlock = viewModel::movePitchBlock,
                            onOpenFxGrid = { viewModel.selectTab(StudioTab.FX) },
                            onSelectFx = viewModel::selectFx,
                            onTogglePlay = viewModel::togglePlay,
                            onClose = { viewModel.selectTab(StudioTab.MIXER) }
                        )
                        StudioTab.FX -> FxRackView(
                            state = state,
                            onSelectTrack = viewModel::selectTrack,
                            onUpdateTrack = viewModel::updateTrack,
                            onSelectCategory = viewModel::selectFxCategory,
                            onSelectFx = viewModel::selectFx,
                            onSetPanelMode = viewModel::setFxPanelMode,
                            onToggleFxEnabled = viewModel::toggleFxEnabled,
                            onUpdateFx = viewModel::updateSelectedTrackFx,
                            onUpdateSendReverb = viewModel::updateSendReverb,
                            onUpdateSendDelay = viewModel::updateSendDelay,
                            onOpenTunePro = viewModel::openTunePro,
                            onTogglePlay = viewModel::togglePlay,
                            onClose = { viewModel.selectTab(StudioTab.MIXER) }
                        )
                        StudioTab.MASTER -> MasterView(
                            state = state,
                            onUpdateMaster = viewModel::updateMaster,
                            onAutoMaster = viewModel::runAutoMaster,
                            onExportWav = { exportLauncher.launch("best_classic_music_pro_master.wav") }
                        )
                    }
                }
            }

            // Compact bottom transport bar (hidden inside FX / Tune Pro / Setup for full-screen workspace)
            if (!isFullscreenOverlay) {
                BottomTransportDock(
                    state = state,
                    onRtz = viewModel::rtz,
                    onTogglePlay = viewModel::togglePlay,
                    onStop = viewModel::stopTransport,
                    onToggleRecord = {
                        val granted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            if (!state.hasMicPermission) viewModel.restartEngineWithMicPermission()
                            viewModel.toggleRecord()
                        }
                    },
                    onSeek = viewModel::seekTo
                )
            }
        }
    }

    if (showNewProjectDialog) {
        AlertDialog(
            onDismissRequest = { showNewProjectDialog = false },
            containerColor = Color(0xFF242424),
            titleContentColor = AccentAmber,
            textContentColor = TextPrimary,
            title = { Text("New Project?") },
            text = { Text("Start a clean empty project with 1 vocal track? Unexported clips will be cleared.") },
            confirmButton = {
                TextButton(onClick = {
                    showNewProjectDialog = false
                    viewModel.newProject()
                }) { Text("Start New", color = AccentAmber) }
            },
            dismissButton = {
                TextButton(onClick = { showNewProjectDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    pendingDeleteTrackId?.let { delId ->
        val trName = state.tracks.find { it.id == delId }?.name ?: "channel"
        AlertDialog(
            onDismissRequest = { pendingDeleteTrackId = null },
            containerColor = Color(0xFF242424),
            titleContentColor = AccentRed,
            textContentColor = TextPrimary,
            title = { Text("Delete Channel?") },
            text = { Text("Remove \"$trName\" and all clips on it?") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDeleteTrackId = null
                    viewModel.deleteTrack(delId)
                }) { Text("Delete", color = AccentRed) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTrackId = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}
