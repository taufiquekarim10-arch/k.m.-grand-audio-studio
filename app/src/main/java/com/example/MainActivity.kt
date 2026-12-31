package com.example

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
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
        installCrashReporter(applicationContext)
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                BestClassicMusicProApp()
            }
        }
    }

    companion object {
        private const val CRASH_FILE = "last_crash.txt"
        @Volatile
        private var crashHandlerInstalled = false

        private fun installCrashReporter(appCtx: Context) {
            if (crashHandlerInstalled) return
            crashHandlerInstalled = true
            val prev = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                try {
                    val sw = StringWriter()
                    throwable.printStackTrace(PrintWriter(sw))
                    val report = buildString {
                        appendLine("Thread: ${thread.name}")
                        appendLine("Error: ${throwable.javaClass.simpleName}: ${throwable.message}")
                        appendLine()
                        append(sw.toString().lineSequence().take(32).joinToString("\n"))
                    }
                    File(appCtx.filesDir, CRASH_FILE).writeText(report)
                    Log.e("BestClassicCrash", report)
                } catch (_: Throwable) {}
                prev?.uncaughtException(thread, throwable)
            }
        }

        fun consumeLastCrashReport(context: Context): String? {
            return try {
                val f = File(context.applicationContext.filesDir, CRASH_FILE)
                if (f.exists()) f.readText().takeIf { it.isNotBlank() } else null
            } catch (_: Throwable) {
                null
            }
        }

        fun clearLastCrashReport(context: Context) {
            try {
                File(context.applicationContext.filesDir, CRASH_FILE).delete()
            } catch (_: Throwable) {}
        }
    }
}

@Composable
fun BestClassicMusicProApp(viewModel: StudioViewModel = viewModel()) {
    val context = LocalContext.current
    var showSplash by remember { mutableStateOf(true) }
    var showOnboarding by remember { mutableStateOf(false) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showNewProjectDialog by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }
    var pendingDeleteTrackId by remember { mutableStateOf<String?>(null) }
    var lastCrashReport by remember { mutableStateOf<String?>(MainActivity.consumeLastCrashReport(context)) }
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
            state.showMixDoctor -> viewModel.closeMixDoctor()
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

    val mixDocImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.analyzeSongForMixDoctor(context, it) }
    }

    val mixDocRefLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.analyzeReferenceForMixDoctor(context, it) }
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
        if (state.statusMessage != null) {
            kotlinx.coroutines.delay(1900L)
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
            density = (baseDensity.density * state.audioSettings.screenMode.scaleFactor).coerceIn(0.75f, 5f),
            fontScale = baseDensity.fontScale.coerceIn(0.75f, 2f)
        )
    }

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(ChassisDeep),
        containerColor = ChassisDeep,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        val hideTopToolbar = state.showLauncherHub || state.settingsOpen || state.showExportDialog || state.showMixDoctor || state.activeTab == StudioTab.FX || state.activeTab == StudioTab.TUNE_PRO
        val hideBottomNavBar = state.showLauncherHub || state.settingsOpen || state.showExportDialog || state.showMixDoctor || state.activeTab == StudioTab.TUNE_PRO
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
            state.showLauncherHub -> {
                LauncherHubView(
                    recentProjects = state.recentProjects,
                    lastProjectName = state.currentProjectName,
                    onNewProject = { name, bpm -> viewModel.createNewProjectWithTemplate(name, bpm) },
                    onOpenRecent = { viewModel.openRecentProject(context) },
                    onOpenProjectById = { id -> viewModel.openProjectById(context, id) },
                    onDeleteProjectById = { id -> viewModel.deleteSavedProject(context, id) },
                    onDuplicateProjectById = { id -> viewModel.duplicateSavedProject(context, id) },
                    onRenameProjectById = { id, newName -> viewModel.renameSavedProject(context, id, newName) },
                    onDismissToCurrent = viewModel::dismissHub
                )
            }

            state.settingsOpen -> {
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
            }

            state.showExportDialog -> {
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
                    onExportStems = { baseName, format, quality ->
                        viewModel.exportAndShareStems(context, baseName, format, quality)
                    },
                    onTogglePlay = viewModel::togglePlay,
                    onSeek = viewModel::seekTo,
                    onClose = { viewModel.setExportDialogOpen(false) }
                )
            }

            state.showMixDoctor -> {
                MixDoctorView(
                    state = state,
                    onImportSong = { mixDocImportLauncher.launch(arrayOf("audio/*")) },
                    onAnalyzeCurrentMix = viewModel::analyzeCurrentMixForMixDoctor,
                    onRescanMix = viewModel::rescanMixDoctor,
                    onPickReference = { mixDocRefLauncher.launch(arrayOf("audio/*")) },
                    onMatchReference = viewModel::matchMixDoctorReference,
                    onClearReference = viewModel::clearMixDoctorReference,
                    onSelectSplitPreset = viewModel::selectMixDoctorSplitPreset,
                    onUpdateSplitSettings = viewModel::updateMixDoctorSplitSettings,
                    onSeparateToTimeline = viewModel::separateMixDoctorToTimeline,
                    onToggleAbCompare = viewModel::toggleMixDoctorAbCompare,
                    onTogglePreviewPlay = viewModel::toggleMixDoctorPreview,
                    onSeekPreview = viewModel::seekMixDoctorPreview,
                    onSeekAndPlay = viewModel::seekAndPlayMixDoctor,
                    onApplyFix = viewModel::applyMixDoctorFix,
                    onApplyAllFixes = viewModel::applyAllMixDoctorFixes,
                    onOpenFx = viewModel::openFxFromMixDoctor,
                    onJumpTimeline = viewModel::openTimelineFromMixDoctor,
                    onClose = viewModel::closeMixDoctor
                )
            }

            else -> {
            // Best Classic Music Pro Top Transport & Editing Strip
            if (!hideTopToolbar) {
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
                    onOpenSettings = { viewModel.openSettings(0) },
                    onSaveProject = { viewModel.autoSaveNow(context) },
                    onNewProject = { showNewProjectDialog = true },
                    onExport = { viewModel.setExportDialogOpen(true) },
                    onUndo = viewModel::undo,
                    onRedo = viewModel::redo,
                    onSetTool = viewModel::setTimelineTool,
                    onSplit = viewModel::splitSelectedClip,
                    onGlue = viewModel::glueSelectedTrackClips,
                    onCopy = viewModel::copySelectedClip,
                    onPaste = viewModel::pasteClipAtPlayhead,
                    onDuplicateClip = viewModel::duplicateSelectedClip,
                    onDeleteClip = viewModel::deleteSelectedClip,
                    onAutoStretch = viewModel::toggleTimeStretchPanel,
                    onAddTrack = viewModel::addTrack,
                    onImport = { importLauncher.launch(arrayOf("audio/*")) },
                    onToggleSnap = viewModel::toggleSnapToGrid,
                    onToggleRecClick = viewModel::toggleRecClick,
                    onCycleCountIn = viewModel::cycleCountInBars,
                    onTogglePunchIn = viewModel::togglePunchIn,
                    onRunAutoMix = viewModel::runAutoMix,
                    onRunAutoMaster = viewModel::runAutoMaster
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
                            onAddAutomationPoint = viewModel::addAutomationPoint,
                            onImport = { importLauncher.launch(arrayOf("audio/*")) },
                            onUndo = viewModel::undo,
                            onRedo = viewModel::redo,
                            onToggleSnap = viewModel::toggleSnapToGrid,
                            onToggleStretch = viewModel::toggleTimeStretchPanel,
                            onOpenFxDirect = { fx ->
                                viewModel.selectFx(fx)
                                viewModel.selectTab(StudioTab.FX)
                            },
                            onRenameTrack = viewModel::renameTrack,
                            onUnmuteAll = viewModel::unmuteAllTracks,
                            onBounceTrack = viewModel::bounceTrackInPlace,
                            onCycleTake = viewModel::cycleActiveTake,
                            onAutoDeClickAll = viewModel::applyAutoDeClickAllClips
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
                            onUpdateMaster = viewModel::updateMaster,
                            onAddTrack = viewModel::addTrack,
                            onDeleteTrack = { id -> pendingDeleteTrackId = id }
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
                            onProVocalSetup = viewModel::applyProVocalSetup,
                            onClose = { viewModel.selectTab(StudioTab.MIXER) }
                        )
                        StudioTab.MASTER -> MasterView(
                            state = state,
                            onUpdateMaster = viewModel::updateMaster,
                            onAutoMaster = viewModel::runAutoMaster,
                            onMatchLoudness = viewModel::matchMasterLoudness,
                            onExportWav = { viewModel.setExportDialogOpen(true) }
                        )
                    }
                }

                // Centered glowing 1-2-3-4 recording count-in overlay (tap to cancel)
                if (state.countInBeatsRemaining > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x880B0D12))
                            .clickable(onClick = viewModel::toggleRecord)
                            .testTag("countin_overlay"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(116.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(AccentAmber.copy(alpha = 0.92f), Color(0xFF9D3408))
                                        )
                                    )
                                    .border(3.dp, AccentGoldBright, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${state.countInBeatsRemaining}",
                                    fontFamily = JetBrainsMonoFont,
                                    fontSize = 54.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "GET READY • REC",
                                fontFamily = JetBrainsMonoFont,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = AccentGoldBright,
                                letterSpacing = 2.sp
                            )
                            Text(
                                text = "Tap to cancel",
                                fontSize = 9.5.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }

                // Subtle dark auto-dismissing toast pill at top-center (replaces white bottom bar)
                state.statusMessage?.let { msg ->
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xE8161B23))
                            .border(0.9.dp, AccentAmber.copy(alpha = 0.7f), RoundedCornerShape(50))
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                            .testTag("studio_status_pill")
                    ) {
                        Text(
                            text = msg,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AccentGoldBright,
                            maxLines = 1
                        )
                    }
                }
            }

            // Sleek bottom navigation bar matching Best Classic Music Pro reference
            if (!hideBottomNavBar) {
                StudioBottomNavBar(
                    state = state,
                    onSelectTab = viewModel::selectTab,
                    onOpenExport = { viewModel.setExportDialogOpen(true) },
                    onOpenMixDoctor = viewModel::openMixDoctor
                )
            }
            }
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

    lastCrashReport?.let { report ->
        AlertDialog(
            onDismissRequest = {
                MainActivity.clearLastCrashReport(context)
                lastCrashReport = null
            },
            containerColor = Color(0xFF1F242C),
            titleContentColor = AccentRed,
            textContentColor = TextPrimary,
            title = { Text("Ripoti ya Tatizo", fontSize = 14.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = report,
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 8.5.sp,
                        lineHeight = 11.5.sp,
                        color = TextSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("Crash Report", report))
                    MainActivity.clearLastCrashReport(context)
                    lastCrashReport = null
                }) { Text("Copy & Funga", color = AccentAmber, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = {
                    MainActivity.clearLastCrashReport(context)
                    lastCrashReport = null
                }) { Text("Funga", color = TextSecondary) }
            }
        )
    }
}
