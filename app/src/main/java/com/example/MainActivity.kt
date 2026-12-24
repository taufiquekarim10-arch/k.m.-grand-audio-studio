package com.example

import android.Manifest
import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.ExportFormat
import com.example.audio.ExportQuality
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
    var showSplash by remember { mutableStateOf(true) }
    var showOnboarding by remember { mutableStateOf(true) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showNewProjectDialog by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }
    var pendingDeleteTrackId by remember { mutableStateOf<String?>(null) }
    val tabBackStack = remember { mutableStateListOf<StudioTab>() }
    var lastObservedTab by remember { mutableStateOf(state.activeTab) }
    var isPoppingTab by remember { mutableStateOf(false) }

    LaunchedEffect(state.activeTab) {
        val current = state.activeTab
        if (current != lastObservedTab) {
            if (isPoppingTab) {
                isPoppingTab = false
            } else {
                tabBackStack.add(lastObservedTab)
                if (tabBackStack.size > 16) tabBackStack.removeAt(0)
            }
            lastObservedTab = current
        }
    }

    // Step-by-step Back navigation across dialogs, overlays, editors, tabs, and Hub;
    // only asks to close the app once back at the root screen.
    BackHandler(enabled = true) {
        when {
            showExitDialog -> showExitDialog = false
            pendingDeleteTrackId != null -> pendingDeleteTrackId = null
            showNewProjectDialog -> showNewProjectDialog = false
            state.showExportDialog -> viewModel.setExportDialogOpen(false)
            state.settingsOpen -> viewModel.closeSettings()
            state.showTimeStretchPanel -> viewModel.setTimeStretchPanelOpen(false)
            showSplash -> Unit
            showOnboarding -> showExitDialog = true
            state.showLauncherHub -> showExitDialog = true
            state.activeTab == StudioTab.TUNE_PRO && state.tuneEditorMode -> viewModel.setTuneEditorMode(false)
            tabBackStack.isNotEmpty() -> {
                val prev = tabBackStack.removeAt(tabBackStack.lastIndex)
                isPoppingTab = true
                viewModel.selectTab(prev)
            }
            state.activeTab == StudioTab.TUNE_PRO || state.activeTab == StudioTab.FX -> viewModel.selectTab(StudioTab.MIXER)
            state.activeTab == StudioTab.MIXER || state.activeTab == StudioTab.MASTER -> viewModel.selectTab(StudioTab.ARRANGE)
            else -> viewModel.openHub()
        }
    }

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

    var pendingExportQuality by remember { mutableStateOf(ExportQuality.GRAND) }

    val exportWavLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/wav")
    ) { uri ->
        uri?.let { viewModel.exportMaster(context, ExportFormat.WAV, pendingExportQuality, it) }
    }

    val exportM4aLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/mp4")
    ) { uri ->
        uri?.let { viewModel.exportMaster(context, ExportFormat.M4A, pendingExportQuality, it) }
    }

    val exportMp3Launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/mpeg")
    ) { uri ->
        uri?.let { viewModel.exportMaster(context, ExportFormat.MP3, pendingExportQuality, it) }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> viewModel.autoSaveNow(context)
                Lifecycle.Event.ON_STOP -> {
                    viewModel.autoSaveNow(context)
                    viewModel.setAppInBackground(true)
                }
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> {
                    viewModel.setAppInBackground(false)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        try {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            viewModel.startEngine(context, granted)
        } catch (_: Throwable) {
            try { viewModel.startEngine(context, false) } catch (_: Throwable) {}
        }
    }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearStatus()
        }
    }

    if (showSplash) {
        StudioSplashView(
            versionName = "3.5",
            onFinished = { showSplash = false }
        )
        return
    }

    if (showOnboarding) {
        StudioOnboardingView(
            totalFxCount = com.example.audio.FxType.entries.size,
            onSkip = {
                showOnboarding = false
                viewModel.openHub()
            },
            onStartWithTemplate = { name, bpm ->
                showOnboarding = false
                viewModel.createNewProjectWithTemplate(name, bpm)
            }
        )
        if (showExitDialog) {
            AlertDialog(
                onDismissRequest = { showExitDialog = false },
                containerColor = Color(0xFF242424),
                titleContentColor = AccentAmber,
                textContentColor = TextPrimary,
                title = { Text("Funga App?") },
                text = { Text("Je, unataka kufunga app hii?") },
                confirmButton = {
                    TextButton(onClick = {
                        showExitDialog = false
                        (context as? Activity)?.finish()
                    }) { Text("Funga App", color = AccentRed) }
                },
                dismissButton = {
                    TextButton(onClick = { showExitDialog = false }) { Text("Hapana", color = AccentAmber) }
                }
            )
        }
        return
    }

    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, state.audioSettings.screenMode) {
        Density(
            density = baseDensity.density * state.audioSettings.screenMode.scaleFactor,
            fontScale = baseDensity.fontScale
        )
    }

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(ChassisDeep),
        containerColor = ChassisDeep,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        val isFullscreenOverlay = state.showLauncherHub || state.settingsOpen || state.showExportDialog || state.activeTab == StudioTab.FX || state.activeTab == StudioTab.TUNE_PRO
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (state.showLauncherHub) {
                LauncherHubView(
                    recentProjects = state.recentProjects,
                    lastProjectName = state.currentProjectName,
                    onNewProject = { name, bpm -> viewModel.createNewProjectWithTemplate(name, bpm) },
                    onOpenRecent = { viewModel.openRecentProject(context) },
                    onOpenProjectById = { id -> viewModel.openProjectById(context, id) },
                    onDeleteProjectById = { id -> viewModel.deleteSavedProject(context, id) },
                    onDismissToCurrent = viewModel::dismissHub
                )
                return@Column
            }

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

            if (state.showExportDialog) {
                val mp3Ok = remember { viewModel.isMp3ExportSupported() }
                ExportStudioView(
                    state = state,
                    mp3Supported = mp3Ok,
                    onExport = { fileName, format, quality ->
                        pendingExportQuality = quality
                        when (format) {
                            ExportFormat.WAV -> exportWavLauncher.launch(fileName)
                            ExportFormat.M4A -> exportM4aLauncher.launch(fileName)
                            ExportFormat.MP3 -> exportMp3Launcher.launch(fileName)
                        }
                    },
                    onShare = { fileName, format, quality ->
                        viewModel.shareMaster(context, fileName, format, quality)
                    },
                    onClose = { viewModel.setExportDialogOpen(false) }
                )
                return@Column
            }

            // Cubasis-style Top Transport & Navigation Bar + Secondary Action Toolbar on Arrange
            if (!isFullscreenOverlay) {
                val handleRecordClick: () -> Unit = {
                    val granted = ContextCompat.checkSelfPermission(
                        context, Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    } else {
                        if (!state.hasMicPermission) viewModel.restartEngineWithMicPermission()
                        viewModel.toggleRecord()
                    }
                }
                StudioTopToolbar(
                    state = state,
                    onSelectTab = viewModel::selectTab,
                    onOpenHub = viewModel::openHub,
                    onRtz = viewModel::rtz,
                    onToggleLoop = viewModel::toggleAutoLoop,
                    onTogglePlay = viewModel::togglePlay,
                    onStop = viewModel::stopTransport,
                    onToggleRecord = handleRecordClick,
                    onToggleMetronome = viewModel::toggleMetronome,
                    onBpmDelta = viewModel::adjustBpm,
                    onOpenSettings = { viewModel.openSettings(0) }
                )
                if (state.activeTab == StudioTab.ARRANGE) {
                    ArrangeActionBar(
                        state = state,
                        onSetTool = viewModel::setTimelineTool,
                        onToggleStretch = viewModel::toggleTimeStretchPanel,
                        onSplit = viewModel::splitSelectedClip,
                        onUndo = viewModel::undo,
                        onRedo = viewModel::redo,
                        onImport = { importLauncher.launch(arrayOf("audio/*")) },
                        onAddTrack = viewModel::addTrack,
                        onDuplicateClip = viewModel::duplicateSelectedClip,
                        onDeleteClip = viewModel::deleteSelectedClip,
                        onNewProject = { showNewProjectDialog = true },
                        onToggleRecClick = viewModel::toggleRecClick,
                        onToggleSnap = viewModel::toggleSnapToGrid
                    )
                }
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
                            onOpenSendFx = viewModel::openSendFx,
                            onUpdateTrack = viewModel::updateTrack,
                            onCycleRouting = viewModel::cycleRouting,
                            onCycleTrackColor = viewModel::cycleTrackColor,
                            onDuplicateTrack = viewModel::duplicateTrack,
                            onGetSystemInfo = viewModel::getAudioDiagnostics,
                            onSelectClip = viewModel::selectClip,
                            onMoveClipToTrack = viewModel::moveClipToTrack,
                            onFlexStretchClip = viewModel::flexStretchClip,
                            onSetStretchMode = viewModel::setTimelineTool,
                            onAutoStretchClip = viewModel::autoStretchSelectedClip,
                            onResetStretchClip = viewModel::resetSelectedClipStretch,
                            onSetStretchAlgorithm = viewModel::setStretchAlgorithm,
                            onDismissStretchPanel = { viewModel.setTimeStretchPanelOpen(false) },
                            onTrimClipEdge = viewModel::trimClipEdge,
                            onUpdateClipFadeForId = viewModel::updateClipFadeForId,
                            onCycleTrackRole = viewModel::cycleTrackRole,
                            onSeek = viewModel::seekTo,
                            onZoomIn = viewModel::zoomIn,
                            onZoomOut = viewModel::zoomOut,
                            onZoomByFactor = viewModel::zoomByFactor,
                            onAddTrack = viewModel::addTrack,
                            onOpenMixer = { viewModel.selectTab(StudioTab.MIXER) },
                            onOpenTunePro = { viewModel.openTunePro(false) },
                            onToggleMonitor = viewModel::toggleTrackMonitor,
                            onDenoiseClip = viewModel::denoiseSelectedClip,
                            onNormalizeClip = viewModel::normalizeSelectedClip,
                            onTransposeClip = viewModel::transposeSelectedClip,
                            onReverseClip = viewModel::reverseSelectedClip,
                            onUpdateClipGain = viewModel::updateSelectedClipGain,
                            onUpdateClipFade = viewModel::updateSelectedClipFade,
                            onSplitClip = viewModel::splitSelectedClip,
                            onDuplicateClip = viewModel::duplicateSelectedClip,
                            onDeleteClip = viewModel::deleteSelectedClip,
                            onDeleteTrack = { id -> pendingDeleteTrackId = id },
                            onSetLoopRegion = viewModel::setLoopRegion,
                            onCycleAutomationMode = viewModel::cycleAutomationMode,
                            onAddAutomationPoint = viewModel::addAutomationPoint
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
                            onSetPitchBlocks = viewModel::setPitchBlocks,
                            onAutoDetectKey = viewModel::autoDetectVocalKey,
                            onOpenFxGrid = { viewModel.selectTab(StudioTab.FX) },
                            onSelectFx = viewModel::selectFx,
                            onTogglePlay = viewModel::togglePlay,
                            onSeek = viewModel::seekTo,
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
                            onSeek = viewModel::seekTo,
                            onAutoDetectKey = viewModel::autoDetectVocalKey,
                            onClose = { viewModel.selectTab(StudioTab.MIXER) }
                        )
                        StudioTab.MASTER -> MasterView(
                            state = state,
                            onUpdateMaster = viewModel::updateMaster,
                            onAutoMaster = viewModel::runAutoMaster,
                            onExportWav = { viewModel.setExportDialogOpen(true) }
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
                    onSeek = viewModel::seekTo,
                    onSetTool = viewModel::setTimelineTool
                )
            }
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
            text = { Text("Start a clean empty project with 0 tracks? Unexported clips will be cleared.") },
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

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = Color(0xFF242424),
            titleContentColor = AccentAmber,
            textContentColor = TextPrimary,
            title = { Text("Funga App?") },
            text = { Text("Mradi wako umehifadhiwa. Je, unataka kufunga app hii?") },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    viewModel.autoSaveNow(context)
                    (context as? Activity)?.finish()
                }) { Text("Funga App", color = AccentRed) }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) { Text("Hapana", color = AccentAmber) }
            }
        )
    }
}
