package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.content.Intent
import java.io.File
import java.util.UUID
import kotlin.math.round
import kotlin.math.roundToInt

class StudioViewModel : ViewModel() {
    private val engine = AudioEngine()
    private val undoStack = ArrayDeque<List<StudioTrack>>()
    private val redoStack = ArrayDeque<List<StudioTrack>>()
    private val grHistory = ArrayDeque<Float>()
    private var countInJob: Job? = null
    private var punchArmed: Boolean = false
    private var autoSaveJob: Job? = null
    private var appContext: Context? = null
    private var didRestoreInitial = false
    @Volatile
    private var userSelectedProject = false
    @Volatile
    private var appInBackground = false
    private val engineRestartLock = Any()
    private val saveLock = Any()
    private var mixDocLeft: FloatArray? = null
    private var mixDocRight: FloatArray? = null
    private var mixDocSr: Int = WavCodec.SAMPLE_RATE
    private var mixDocIsStereo: Boolean = false
    private var mixDocFromExternalFile: Boolean = false
    private var mixDocPreviewTrackId: String? = null
    private var mixDocOrigTrackId: String? = null
    private var mixDocVocalTrackId: String? = null
    private var mixDocBeatTrackId: String? = null

    private val _uiState = MutableStateFlow(
        run {
            val starter = WavCodec.createStarterTracks(116)
            StudioUiState(
                tracks = starter,
                selectedTrackId = starter.first().id,
                selectedClipId = starter.getOrNull(1)?.clips?.firstOrNull()?.id
            )
        }
    )
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    init {
        engine.syncState(_uiState.value)
        viewModelScope.launch {
            var lastWasActive = true
            while (true) {
                if (appInBackground) {
                    delay(400L)
                    continue
                }
                val s = _uiState.value
                val anyMonitor = s.tracks.any { it.monitor || it.armed }
                val active = s.isPlaying || s.isRecording || s.isMonitoring || anyMonitor || (s.settingsOpen && s.settingsTab == 0)
                delay(if (active) 66L else 250L)
                if (!active && !lastWasActive) {
                    continue
                }
                lastWasActive = active
                val raw = engine.getMeters()
                val selGr = raw.trackGrDb[s.selectedTrackId] ?: raw.masterGrDb
                grHistory.addLast(selGr)
                while (grHistory.size > 48) grHistory.removeFirst()
                val meters = if (active) raw.copy(grHistory = grHistory.toFloatArray()) else MeterSnapshot()
                val playhead = if (s.isPlaying) engine.getPlayheadSec() else s.playheadSec
                _uiState.update { it.copy(meters = meters, playheadSec = playhead) }

                // Automatic Punch-In / Punch-Out inside the Loop region
                if (s.punchInEnabled && s.loopEnabled && s.isPlaying) {
                    val lStart = s.loopStartSec.coerceAtLeast(0.0)
                    val lEnd = s.loopEndSec.coerceAtLeast(lStart + 0.5)
                    if (punchArmed && !s.isRecording && playhead >= lStart && playhead < lEnd - 0.1) {
                        punchArmed = false
                        pushState { it.copy(isRecording = true, statusMessage = "Punch-In REC active...") }
                    } else if (s.isRecording && playhead >= lEnd - 0.05) {
                        punchArmed = false
                        val clip = engine.consumeRecordedClip(s.audioSettings.latencyOffsetMs)
                        val targetId = s.tracks.firstOrNull { it.armed }?.id ?: s.selectedTrackId
                        pushState(recordUndo = true) { st ->
                            val updatedTracks = if (clip != null) {
                                st.tracks.map { tr -> if (tr.id == targetId) tr.copy(clips = tr.clips + clip) else tr }
                            } else st.tracks
                            st.copy(
                                isRecording = false,
                                isPlaying = false,
                                tracks = updatedTracks,
                                selectedClipId = clip?.id ?: st.selectedClipId,
                                statusMessage = if (clip != null) {
                                    "Punch-Out saved (${String.format("%.1f", clip.durationSec)}s)"
                                } else "Punch take too short"
                            )
                        }
                    }
                }
            }
        }
    }

    private fun pushState(recordUndo: Boolean = false, transform: (StudioUiState) -> StudioUiState) {
        _uiState.update { prev ->
            if (recordUndo) {
                undoStack.addLast(prev.tracks)
                while (undoStack.size > 20) undoStack.removeFirst()
                redoStack.clear()
            }
            val next = transform(prev).copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
            engine.syncState(next)
            next
        }
        scheduleAutoSave()
    }

    private fun scheduleAutoSave(delayMs: Long = 1600L) {
        val ctx = appContext ?: return
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch(Dispatchers.IO) {
            delay(delayMs)
            val snapshot = _uiState.value
            val list = synchronized(saveLock) {
                try { ProjectStorage.saveProject(ctx, snapshot) } catch (_: Throwable) {}
                try { ProjectStorage.listProjects(ctx) } catch (_: Throwable) { emptyList() }
            }
            _uiState.update { it.copy(recentProjects = list) }
        }
    }

    fun setAppInBackground(inBackground: Boolean) {
        appInBackground = inBackground
        engine.setAppInBackground(inBackground)
    }

    fun autoSaveNow(context: Context? = appContext) {
        val ctx = context?.applicationContext ?: return
        appContext = ctx
        autoSaveJob?.cancel()
        val snapshot = _uiState.value
        viewModelScope.launch(Dispatchers.IO) {
            val list = synchronized(saveLock) {
                try { ProjectStorage.saveProject(ctx, snapshot) } catch (_: Throwable) {}
                try { ProjectStorage.listProjects(ctx) } catch (_: Throwable) { emptyList() }
            }
            _uiState.update { it.copy(recentProjects = list) }
        }
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(_uiState.value.tracks)
        pushState { it.copy(tracks = prev, statusMessage = "Undo") }
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(_uiState.value.tracks)
        pushState { it.copy(tracks = next, statusMessage = "Redo") }
    }

    fun startEngine(context: Context, hasMicPermission: Boolean) {
        val ctx = context.applicationContext
        appContext = ctx
        engine.attachContext(ctx)
        val (inputs, outputs) = SmartStudioDsp.queryAudioDevices(ctx)
        _uiState.update {
            it.copy(
                hasMicPermission = hasMicPermission,
                availableInputs = inputs,
                availableOutputs = outputs
            )
        }
        engine.start(hasMicPermission, _uiState.value.audioSettings)

        if (!didRestoreInitial) {
            didRestoreInitial = true
            viewModelScope.launch {
                val (projects, loaded) = withContext(Dispatchers.IO) {
                    val list = ProjectStorage.listProjects(ctx)
                    val lastId = ProjectStorage.getLastProjectId(ctx)
                    val proj = if (lastId != null) ProjectStorage.loadProject(ctx, lastId) else null
                    list to proj
                }
                if (loaded != null && !userSelectedProject) {
                    applyLoadedProject(loaded, projects, hideHub = false)
                } else {
                    _uiState.update { it.copy(recentProjects = projects) }
                }
            }
        }
    }

    private fun applyLoadedProject(
        loaded: ProjectStorage.LoadedProject,
        projects: List<ProjectSummary>,
        hideHub: Boolean
    ) {
        undoStack.clear()
        redoStack.clear()
        engine.seekTo(loaded.playheadSec)
        _uiState.update { st ->
            val next = st.copy(
                currentProjectId = loaded.id,
                currentProjectName = loaded.name,
                bpm = loaded.bpm,
                playheadSec = loaded.playheadSec,
                loopEnabled = loaded.loopEnabled,
                loopStartSec = loaded.loopStartSec,
                loopEndSec = loaded.loopEndSec,
                tracks = loaded.tracks,
                selectedTrackId = loaded.selectedTrackId.takeIf { id -> loaded.tracks.any { it.id == id } } ?: loaded.tracks.firstOrNull()?.id.orEmpty(),
                selectedClipId = loaded.tracks.firstOrNull { it.clips.isNotEmpty() }?.clips?.firstOrNull()?.id,
                metronomeEnabled = loaded.metronomeEnabled,
                selectedFx = loaded.selectedFx,
                audioSettings = st.audioSettings.copy(
                    metronomeInRecord = loaded.metronomeInRecord,
                    directMonitorBypassFx = loaded.directMonitorBypassFx,
                    latencyOffsetMs = loaded.latencyOffsetMs,
                    lowLatencyMode = loaded.lowLatencyMode,
                    bufferSize = loaded.bufferSize,
                    autoLoop = loaded.loopEnabled
                ),
                master = loaded.master,
                sendReverb = loaded.sendReverb,
                sendDelay = loaded.sendDelay,
                activeMasterProfile = loaded.masterProfile,
                recentProjects = projects,
                showLauncherHub = if (hideHub) false else st.showLauncherHub,
                isPlaying = false,
                isRecording = false,
                canUndo = false,
                canRedo = false
            )
            engine.syncState(next)
            next
        }
    }

    fun openHub() {
        autoSaveNow()
        pushState { it.copy(showLauncherHub = true, isPlaying = false, isRecording = false) }
    }

    fun dismissHub() {
        _uiState.update { it.copy(showLauncherHub = false) }
    }

    fun openRecentProject(context: Context) {
        userSelectedProject = true
        val ctx = context.applicationContext
        appContext = ctx
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val targetId = ProjectStorage.getLastProjectId(ctx)
                    ?: ProjectStorage.listProjects(ctx).firstOrNull()?.id
                if (targetId != null) ProjectStorage.loadProject(ctx, targetId) else null
            }
            val list = withContext(Dispatchers.IO) { ProjectStorage.listProjects(ctx) }
            if (loaded != null) {
                applyLoadedProject(loaded, list, hideHub = true)
                _uiState.update { it.copy(statusMessage = "Resumed: ${loaded.name}") }
            } else {
                _uiState.update { it.copy(recentProjects = list, showLauncherHub = false) }
            }
        }
    }

    fun openProjectById(context: Context, projectId: String) {
        userSelectedProject = true
        val ctx = context.applicationContext
        appContext = ctx
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                synchronized(saveLock) {
                    try { ProjectStorage.saveProject(ctx, _uiState.value) } catch (_: Throwable) {}
                }
            }
            val loaded = withContext(Dispatchers.IO) { ProjectStorage.loadProject(ctx, projectId) }
            val list = withContext(Dispatchers.IO) { ProjectStorage.listProjects(ctx) }
            if (loaded != null) {
                applyLoadedProject(loaded, list, hideHub = true)
                _uiState.update { it.copy(statusMessage = "Opened: ${loaded.name}") }
            } else {
                _uiState.update { it.copy(recentProjects = list, statusMessage = "Could not load project") }
            }
        }
    }

    fun deleteSavedProject(context: Context, projectId: String) {
        val ctx = context.applicationContext
        appContext = ctx
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) {
                ProjectStorage.deleteProject(ctx, projectId)
                ProjectStorage.listProjects(ctx)
            }
            _uiState.update { it.copy(recentProjects = list, statusMessage = "Saved project deleted") }
        }
    }

    fun duplicateSavedProject(context: Context, projectId: String) {
        val ctx = context.applicationContext
        appContext = ctx
        viewModelScope.launch {
            val pair = withContext(Dispatchers.IO) {
                val src = ProjectStorage.loadProject(ctx, projectId) ?: return@withContext null
                val copyId = UUID.randomUUID().toString()
                val copyName = "${src.name.take(18)} Copy"
                val copyState = StudioUiState(
                    currentProjectId = copyId,
                    currentProjectName = copyName,
                    bpm = src.bpm,
                    playheadSec = src.playheadSec,
                    loopEnabled = src.loopEnabled,
                    loopStartSec = src.loopStartSec,
                    loopEndSec = src.loopEndSec,
                    selectedTrackId = src.selectedTrackId,
                    metronomeEnabled = src.metronomeEnabled,
                    master = src.master,
                    sendReverb = src.sendReverb,
                    sendDelay = src.sendDelay,
                    selectedFx = src.selectedFx,
                    activeMasterProfile = src.masterProfile,
                    tracks = src.tracks,
                    audioSettings = _uiState.value.audioSettings.copy(
                        metronomeInRecord = src.metronomeInRecord,
                        directMonitorBypassFx = src.directMonitorBypassFx,
                        latencyOffsetMs = src.latencyOffsetMs,
                        lowLatencyMode = src.lowLatencyMode,
                        bufferSize = src.bufferSize
                    )
                )
                ProjectStorage.saveProject(ctx, copyState)
                copyName to ProjectStorage.listProjects(ctx)
            }
            if (pair != null) {
                _uiState.update { it.copy(recentProjects = pair.second, statusMessage = "Duplicated: ${pair.first}") }
            }
        }
    }

    fun renameSavedProject(context: Context, projectId: String, newName: String) {
        val clean = newName.trim().take(26)
        if (clean.isEmpty()) return
        val ctx = context.applicationContext
        appContext = ctx
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) {
                val src = ProjectStorage.loadProject(ctx, projectId) ?: return@withContext ProjectStorage.listProjects(ctx)
                val renamedState = StudioUiState(
                    currentProjectId = src.id,
                    currentProjectName = clean,
                    bpm = src.bpm,
                    playheadSec = src.playheadSec,
                    loopEnabled = src.loopEnabled,
                    loopStartSec = src.loopStartSec,
                    loopEndSec = src.loopEndSec,
                    selectedTrackId = src.selectedTrackId,
                    metronomeEnabled = src.metronomeEnabled,
                    master = src.master,
                    sendReverb = src.sendReverb,
                    sendDelay = src.sendDelay,
                    selectedFx = src.selectedFx,
                    activeMasterProfile = src.masterProfile,
                    tracks = src.tracks,
                    audioSettings = _uiState.value.audioSettings.copy(
                        metronomeInRecord = src.metronomeInRecord,
                        directMonitorBypassFx = src.directMonitorBypassFx,
                        latencyOffsetMs = src.latencyOffsetMs,
                        lowLatencyMode = src.lowLatencyMode,
                        bufferSize = src.bufferSize
                    )
                )
                ProjectStorage.saveProject(ctx, renamedState)
                ProjectStorage.listProjects(ctx)
            }
            _uiState.update { st ->
                st.copy(
                    currentProjectName = if (st.currentProjectId == projectId) clean else st.currentProjectName,
                    recentProjects = list,
                    statusMessage = "Renamed project to $clean"
                )
            }
        }
    }

    fun createNewProjectWithTemplate(name: String, bpm: Int) {
        userSelectedProject = true
        autoSaveJob?.cancel()
        countInJob?.cancel()
        undoStack.clear()
        redoStack.clear()
        mixDocPreviewTrackId = null
        mixDocOrigTrackId = null
        mixDocVocalTrackId = null
        mixDocBeatTrackId = null
        try { engine.seekTo(0.0) } catch (_: Throwable) {}
        val newId = UUID.randomUUID().toString()
        val tracks = when {
            name == "New Project" -> emptyList()
            name.contains("Vocal Booth", ignoreCase = true) -> listOf(
                StudioTrack(
                    name = "Lead Vocal",
                    colorHex = TRACK_PALETTE[0],
                    volume = 0.84f,
                    armed = true,
                    routing = RoutingBus.VOC,
                    fx = TrackFxChain(
                        grandTune = GrandTuneParams(enabled = true, retuneTimeMs = 20f, retuneAmount = 0.85f),
                        grandCompressor = GrandCompressorParams(enabled = true, thresholdDb = -18f, ratio = 3.5f, makeupDb = 3f)
                    )
                ),
                StudioTrack(
                    name = "Harmony",
                    colorHex = TRACK_PALETTE[2],
                    volume = 0.68f,
                    armed = false,
                    routing = RoutingBus.VOC
                ),
                StudioTrack(
                    name = "Beat / Music",
                    colorHex = TRACK_PALETTE[1],
                    volume = 0.72f,
                    armed = false,
                    routing = RoutingBus.BEAT
                )
            )
            name.contains("Bongo", ignoreCase = true) -> listOf(
                StudioTrack(
                    name = "Lead Bongo Vox",
                    colorHex = TRACK_PALETTE[0],
                    volume = 0.84f,
                    armed = true,
                    routing = RoutingBus.VOC,
                    fx = TrackFxChain(
                        grandTune = GrandTuneParams(enabled = true, retuneTimeMs = 16f, retuneAmount = 0.90f),
                        grandEq = GrandEqParams(enabled = true, lowMidDb = -1.8f, highMidDb = 2.4f, airDb = 2.8f)
                    )
                ),
                StudioTrack(
                    name = "Backing Choir",
                    colorHex = TRACK_PALETTE[3],
                    volume = 0.64f,
                    armed = false,
                    routing = RoutingBus.VOC
                ),
                StudioTrack(
                    name = "Afrobeat Inst",
                    colorHex = TRACK_PALETTE[1],
                    volume = 0.74f,
                    armed = false,
                    routing = RoutingBus.BEAT
                )
            )
            name.contains("Trap", ignoreCase = true) -> listOf(
                StudioTrack(
                    name = "Trap Lead Vox",
                    colorHex = TRACK_PALETTE[0],
                    volume = 0.85f,
                    armed = true,
                    routing = RoutingBus.VOC,
                    fx = TrackFxChain(
                        grandTune = GrandTuneParams(enabled = true, retuneTimeMs = 0f, retuneAmount = 1.0f, humanize = 0f),
                        grandCompressor = GrandCompressorParams(enabled = true, thresholdDb = -22f, ratio = 5.0f, makeupDb = 4.5f)
                    )
                ),
                StudioTrack(
                    name = "Ad-Libs",
                    colorHex = TRACK_PALETTE[4],
                    volume = 0.62f,
                    armed = false,
                    routing = RoutingBus.VOC
                ),
                StudioTrack(
                    name = "808 Trap Beat",
                    colorHex = TRACK_PALETTE[1],
                    volume = 0.74f,
                    armed = false,
                    routing = RoutingBus.BEAT
                )
            )
            name.contains("Acoustic", ignoreCase = true) -> listOf(
                StudioTrack(
                    name = "Warm Vocal",
                    colorHex = TRACK_PALETTE[0],
                    volume = 0.82f,
                    armed = true,
                    routing = RoutingBus.VOC,
                    fx = TrackFxChain(
                        vintage = VintageParams(enabled = true, warmth = 0.48f, wowFlutter = 0.12f, mix = 0.45f)
                    )
                ),
                StudioTrack(
                    name = "Acoustic Guitar",
                    colorHex = TRACK_PALETTE[2],
                    volume = 0.76f,
                    armed = false,
                    routing = RoutingBus.BEAT
                )
            )
            name.contains("Podcast", ignoreCase = true) -> listOf(
                StudioTrack(
                    name = "Host Mic",
                    colorHex = TRACK_PALETTE[0],
                    volume = 0.86f,
                    armed = true,
                    routing = RoutingBus.VOC,
                    fx = TrackFxChain(
                        grandDenoiser = GrandDenoiserParams(enabled = true, thresholdDb = -42f, reduction = 0.68f),
                        grandGate = GrandGateParams(enabled = true, thresholdDb = -40f, rangeDb = -30f),
                        grandCompressor = GrandCompressorParams(enabled = true, thresholdDb = -16f, ratio = 3.0f, makeupDb = 3.0f)
                    )
                ),
                StudioTrack(
                    name = "Guest Mic",
                    colorHex = TRACK_PALETTE[1],
                    volume = 0.84f,
                    armed = false,
                    routing = RoutingBus.VOC
                )
            )
            else -> listOf(
                StudioTrack(
                    name = "Lead Vocal",
                    colorHex = TRACK_PALETTE[0],
                    volume = 0.82f,
                    armed = true,
                    routing = RoutingBus.VOC
                ),
                StudioTrack(
                    name = "Beat / Music",
                    colorHex = TRACK_PALETTE[1],
                    volume = 0.72f,
                    armed = false,
                    routing = RoutingBus.BEAT
                )
            )
        }
        pushState(recordUndo = false) { st ->
            st.copy(
                currentProjectId = newId,
                currentProjectName = name,
                bpm = bpm.coerceIn(50, 220),
                tracks = tracks,
                selectedTrackId = tracks.firstOrNull()?.id.orEmpty(),
                selectedClipId = null,
                playheadSec = 0.0,
                isPlaying = false,
                isRecording = false,
                countInBeatsRemaining = 0,
                showLauncherHub = false,
                mixDoctorSplitLoaded = false,
                mixDoctorCompareOriginal = false,
                statusMessage = if (tracks.isEmpty()) "New empty project ($bpm BPM) — tap ADD to create a track" else "Started: $name ($bpm BPM)"
            )
        }
        autoSaveNow()
    }

    fun refreshAudioDevices(context: Context) {
        engine.attachContext(context)
        val (inputs, outputs) = SmartStudioDsp.queryAudioDevices(context)
        _uiState.update { it.copy(availableInputs = inputs, availableOutputs = outputs) }
    }

    fun restartEngineWithMicPermission() {
        _uiState.update { it.copy(hasMicPermission = true) }
        val settings = _uiState.value.audioSettings
        viewModelScope.launch(Dispatchers.IO) {
            synchronized(engineRestartLock) {
                try {
                    engine.stop()
                    engine.start(true, settings)
                } catch (_: Throwable) {}
            }
        }
    }

    override fun onCleared() {
        countInJob?.cancel()
        autoSaveJob?.cancel()
        appContext?.let { ctx ->
            try { ProjectStorage.saveProject(ctx, _uiState.value) } catch (_: Throwable) {}
        }
        engine.stop()
        super.onCleared()
    }

    // --- Navigation ---
    fun selectTab(tab: StudioTab) = pushState { it.copy(activeTab = tab) }
    fun cycleNextTab() = pushState { st ->
        val entries = StudioTab.entries
        val next = entries[(entries.indexOf(st.activeTab) + 1) % entries.size]
        st.copy(activeTab = next)
    }
    fun setTimelineTool(tool: TimelineTool) = pushState { st ->
        val nextAuto = when (tool) {
            TimelineTool.DRAW_ENVELOPES -> if (st.automationMode == AutomationMode.OFF) AutomationMode.VOLUME else st.automationMode
            else -> st.automationMode
        }
        val msg = when (tool) {
            TimelineTool.PAN -> "Pan mode — clips locked"
            TimelineTool.SELECT -> "Selection mode — clips locked"
            TimelineTool.MOVE_CLIPS -> "Move clips mode — drag enabled"
            TimelineTool.DRAW_ENVELOPES -> "Draw envelopes mode — tap lane to draw"
            TimelineTool.FLEXTIME -> "Stretch mode — drag clip right handle"
        }
        st.copy(timelineTool = tool, automationMode = nextAuto, statusMessage = msg)
    }

    fun toggleTimeStretchPanel() = pushState { st ->
        val nextOpen = !st.showTimeStretchPanel
        val nextTool = if (nextOpen) TimelineTool.FLEXTIME else st.timelineTool
        st.copy(
            showTimeStretchPanel = nextOpen,
            timelineTool = nextTool,
            statusMessage = if (nextOpen) "Time Stretch ON — drag right corner handle" else "Time Stretch panel closed"
        )
    }

    fun setTimeStretchPanelOpen(open: Boolean) = pushState { st ->
        st.copy(
            showTimeStretchPanel = open,
            timelineTool = if (open) TimelineTool.FLEXTIME else st.timelineTool
        )
    }

    fun setStretchAlgorithm(algo: StretchAlgorithm) = pushState { st ->
        st.copy(stretchAlgorithm = algo, statusMessage = "Stretch algorithm: ${algo.label}")
    }
    fun selectTrack(trackId: String) = pushState { it.copy(selectedTrackId = trackId) }
    fun openTrackFx(trackId: String) = pushState {
        it.copy(selectedTrackId = trackId, activeTab = StudioTab.FX, fxPanelMode = FxRackPanel.INSERT_FX)
    }
    fun openSendFx(trackId: String) = pushState {
        it.copy(selectedTrackId = trackId, activeTab = StudioTab.FX, fxPanelMode = FxRackPanel.SEND_REVERB)
    }
    fun toggleSnapToGrid() = pushState { st ->
        val next = !st.audioSettings.snapToGrid
        st.copy(
            audioSettings = st.audioSettings.copy(snapToGrid = next),
            statusMessage = if (next) "Snap 1/8 ON" else "Snap OFF"
        )
    }
    fun getAudioDiagnostics(): String = engine.getDiagnostics()
    fun openTunePro(editorMode: Boolean = false) = pushState {
        if (editorMode) it.copy(selectedFx = FxType.GRAND_TUNE, activeTab = StudioTab.TUNE_PRO, tuneEditorMode = true)
        else it.copy(selectedFx = FxType.GRAND_TUNE, fxPanelMode = FxRackPanel.INSERT_FX, activeTab = StudioTab.FX, tuneEditorMode = false)
    }
    fun setTuneEditorMode(editorMode: Boolean) = pushState { it.copy(tuneEditorMode = editorMode) }
    fun movePitchBlock(blockId: String, deltaMidi: Int) = pushState { st ->
        st.copy(pitchBlocks = st.pitchBlocks.map { b ->
            if (b.id == blockId) b.copy(midiNote = (b.midiNote + deltaMidi).coerceIn(36, 72)) else b
        })
    }
    fun setPitchBlocks(blocks: List<PitchNoteBlock>) = pushState { st ->
        st.copy(pitchBlocks = blocks)
    }
    fun selectClip(clipId: String?) = pushState { it.copy(selectedClipId = clipId) }
    fun selectFx(fx: FxType) = pushState {
        it.copy(selectedFx = fx, fxPanelMode = FxRackPanel.INSERT_FX, activeTab = StudioTab.FX, tuneEditorMode = false)
    }
    fun selectFxCategory(cat: FxCategory) = pushState { it.copy(selectedFxCategory = cat) }
    fun setFxPanelMode(mode: FxRackPanel) = pushState { it.copy(fxPanelMode = mode) }
    fun clearStatus() = _uiState.update { it.copy(statusMessage = null) }

    // --- Transport ---
    fun togglePlay() {
        countInJob?.cancel()
        pushState {
            it.copy(
                isPlaying = !it.isPlaying,
                isRecording = if (it.isPlaying) false else it.isRecording,
                countInBeatsRemaining = 0
            )
        }
    }
    fun stopTransport() {
        countInJob?.cancel()
        val wasRecording = _uiState.value.isRecording
        if (wasRecording) {
            toggleRecord()
        } else {
            pushState { it.copy(isPlaying = false, isRecording = false, countInBeatsRemaining = 0) }
        }
    }
    fun rtz() {
        engine.seekTo(0.0)
        pushState { it.copy(playheadSec = 0.0) }
    }
    fun seekTo(sec: Double) {
        val clamped = sec.coerceAtLeast(0.0)
        engine.seekTo(clamped)
        pushState { it.copy(playheadSec = clamped) }
    }
    fun adjustBpm(delta: Int) = pushState { it.copy(bpm = (it.bpm + delta).coerceIn(50, 220)) }
    fun toggleMetronome() = pushState { st ->
        val anyOn = st.metronomeEnabled || (st.isRecording && st.audioSettings.metronomeInRecord)
        val next = !anyOn
        st.copy(
            metronomeEnabled = next,
            audioSettings = if (!next) st.audioSettings.copy(metronomeInRecord = false) else st.audioSettings,
            statusMessage = if (next) "Metronome ON" else "Metronome MUTED"
        )
    }
    fun toggleRecClick() = pushState { st ->
        val next = !st.audioSettings.metronomeInRecord
        st.copy(
            audioSettings = st.audioSettings.copy(metronomeInRecord = next),
            metronomeEnabled = if (!next) false else st.metronomeEnabled,
            statusMessage = if (next) "Recording Click ON" else "Recording Click OFF (silent rec)"
        )
    }
    fun cycleCountInBars() = pushState { st ->
        val entries = CountInBars.entries
        val next = entries[(entries.indexOf(st.audioSettings.countInBars) + 1) % entries.size]
        st.copy(
            audioSettings = st.audioSettings.copy(countInBars = next),
            statusMessage = "Count-In: ${next.label}"
        )
    }
    fun toggleMonitor() = pushState { it.copy(isMonitoring = !it.isMonitoring) }
    fun toggleAutoLoop() = pushState { st ->
        val next = !st.loopEnabled
        st.copy(
            loopEnabled = next,
            audioSettings = st.audioSettings.copy(autoLoop = next),
            statusMessage = if (next) "Loop ON" else "Loop OFF"
        )
    }
    fun togglePunchIn() = pushState { st ->
        val next = !st.punchInEnabled
        if (!next) punchArmed = false
        st.copy(
            punchInEnabled = next,
            statusMessage = if (next) "Punch-In ON (records inside Loop region)" else "Punch-In OFF"
        )
    }
    fun setLoopRegion(startSec: Double, endSec: Double) = pushState { st ->
        val s = startSec.coerceAtLeast(0.0)
        val e = endSec.coerceAtLeast(s + 0.5)
        st.copy(loopEnabled = true, loopStartSec = s, loopEndSec = e)
    }
    fun cycleAutomationMode() = pushState { st ->
        val entries = AutomationMode.entries
        val next = entries[(entries.indexOf(st.automationMode) + 1) % entries.size]
        st.copy(automationMode = next, statusMessage = next.label)
    }
    fun addAutomationPoint(trackId: String, timeSec: Double, value: Float) = pushState(recordUndo = true) { st ->
        val mode = st.automationMode
        if (mode == AutomationMode.OFF) return@pushState st
        val t = timeSec.coerceAtLeast(0.0)
        val v = if (mode == AutomationMode.VOLUME) value.coerceIn(0f, 1.2f) else value.coerceIn(-1f, 1f)
        st.copy(tracks = st.tracks.map { tr ->
            if (tr.id != trackId) tr else {
                val base = if (mode == AutomationMode.VOLUME) tr.volumePoints else tr.panPoints
                val updated = (base.filter { kotlin.math.abs(it.timeSec - t) > 0.15 } + AutomationPoint(t, v))
                    .sortedBy { it.timeSec }
                if (mode == AutomationMode.VOLUME) tr.copy(volumePoints = updated)
                else tr.copy(panPoints = updated)
            }
        })
    }
    fun toggleTrackMonitor(trackId: String) = updateTrack(trackId) { tr ->
        tr.copy(monitor = !tr.monitor)
    }

    fun toggleRecord() {
        val current = _uiState.value
        if (!current.hasMicPermission) {
            _uiState.update { it.copy(statusMessage = "Grant microphone access to record vocals.") }
            return
        }
        if (current.countInBeatsRemaining > 0) {
            countInJob?.cancel()
            pushState { it.copy(countInBeatsRemaining = 0, statusMessage = "Count-in cancelled") }
            return
        }
        if (current.isRecording) {
            val clip = engine.consumeRecordedClip(current.audioSettings.latencyOffsetMs)
            val targetId = current.tracks.firstOrNull { it.armed }?.id ?: current.selectedTrackId
            pushState(recordUndo = true) { st ->
                val updatedTracks = if (clip != null) {
                    st.tracks.map { tr ->
                        if (tr.id == targetId) {
                            val existingTakes = if (tr.takeClips.isEmpty() && tr.clips.isNotEmpty()) {
                                listOf(tr.clips.last())
                            } else tr.takeClips
                            val nextTakes = (existingTakes + clip).takeLast(6)
                            tr.copy(
                                clips = tr.clips + clip,
                                takeClips = nextTakes,
                                activeTakeIdx = nextTakes.lastIndex
                            )
                        } else tr
                    }
                } else st.tracks
                st.copy(
                    isRecording = false,
                    isPlaying = false,
                    tracks = updatedTracks,
                    selectedClipId = clip?.id ?: st.selectedClipId,
                    statusMessage = if (clip != null) {
                        val off = current.audioSettings.latencyOffsetMs.toInt()
                        val syncNote = if (off == 0) "on beat" else "offset ${if (off > 0) "+" else ""}${off}ms"
                        "Recorded ${String.format("%.1f", clip.durationSec)}s ($syncNote)"
                    } else "Take too short"
                )
            }
        } else {
            // Auto-create an armed vocal track if recording is started on an empty 0-track project
            if (current.tracks.isEmpty()) {
                val recTrack = StudioTrack(
                    name = "Vocal 1",
                    colorHex = TRACK_PALETTE[0],
                    volume = 0.80f,
                    armed = true,
                    routing = RoutingBus.MST
                )
                pushState(recordUndo = true) { st ->
                    st.copy(tracks = listOf(recTrack), selectedTrackId = recTrack.id)
                }
            }
            if (current.punchInEnabled && current.loopEnabled && current.playheadSec < current.loopStartSec - 0.12) {
                punchArmed = true
                pushState {
                    it.copy(
                        isPlaying = true,
                        isRecording = false,
                        statusMessage = "Punch armed — REC starts at loop (${String.format("%.1f", it.loopStartSec)}s)"
                    )
                }
                return
            }
            punchArmed = false
            val bars = current.audioSettings.countInBars.bars
            if (bars <= 0) {
                pushState { it.copy(isRecording = true, isPlaying = true) }
            } else {
                val totalBeats = bars * 4
                val beatMs = (60_000L / current.bpm.coerceIn(50, 220))
                countInJob?.cancel()
                countInJob = viewModelScope.launch {
                    for (rem in totalBeats downTo 1) {
                        pushState { it.copy(countInBeatsRemaining = rem) }
                        engine.triggerTestPulse()
                        delay(beatMs)
                    }
                    pushState { it.copy(countInBeatsRemaining = 0, isRecording = true, isPlaying = true) }
                }
            }
        }
    }

    // --- Studio Settings, Calibration & Smart Tools ---
    fun openSettings(tab: Int = 0) = pushState { it.copy(settingsOpen = true, settingsTab = tab.coerceIn(0, 3)) }
    fun closeSettings() = pushState { it.copy(settingsOpen = false) }
    fun setSettingsTab(tab: Int) = pushState { it.copy(settingsTab = tab.coerceIn(0, 3)) }

    fun updateAudioSettings(
        restartEngine: Boolean = false,
        transform: (AudioIoSettings) -> AudioIoSettings
    ) {
        val nextSettings = transform(_uiState.value.audioSettings)
        pushState { it.copy(audioSettings = nextSettings) }
        if (restartEngine) {
            val hasMic = _uiState.value.hasMicPermission
            viewModelScope.launch(Dispatchers.IO) {
                synchronized(engineRestartLock) {
                    try {
                        engine.stop()
                        engine.start(hasMic, nextSettings)
                    } catch (_: Throwable) {}
                }
            }
        }
    }

    fun playTestPulse() {
        engine.triggerTestPulse()
    }

    fun runCalibration() {
        val s = _uiState.value
        if (!s.hasMicPermission) {
            _uiState.update {
                it.copy(
                    lastCalibrationResult = "Microphone permission required for calibration",
                    statusMessage = "Grant microphone access first"
                )
            }
            return
        }
        if (s.isCalibrating) return
        viewModelScope.launch {
            pushState { it.copy(isCalibrating = true, isPlaying = false, isRecording = false, lastCalibrationResult = "Listening for chirp echo...") }
            engine.stop()
            val measuredMs = withContext(Dispatchers.IO) {
                engine.calibrateRoundTripLatency(s.audioSettings)
            }
            engine.start(s.hasMicPermission, _uiState.value.audioSettings)
            if (measuredMs != null) {
                pushState { st ->
                    st.copy(
                        isCalibrating = false,
                        audioSettings = st.audioSettings.copy(latencyOffsetMs = measuredMs.coerceIn(0f, 250f)),
                        lastCalibrationResult = "Calibrated: ${String.format("%.1f", measuredMs)} ms round-trip latency",
                        statusMessage = "Latency calibrated to ${String.format("%.1f", measuredMs)} ms"
                    )
                }
            } else {
                pushState { st ->
                    st.copy(
                        isCalibrating = false,
                        lastCalibrationResult = "No clear echo detected — raise volume or adjust slider manually",
                        statusMessage = "Calibration: adjust offset manually"
                    )
                }
            }
        }
    }

    fun runAutoMix() = pushState(recordUndo = true) { st ->
        val balanced = SmartStudioDsp.autoMixTracks(st.tracks)
        val summary = SmartStudioDsp.summarizeAutoMix(balanced)
        st.copy(
            tracks = balanced,
            statusMessage = summary
        )
    }

    fun runAutoMaster(profile: MasterProfile = _uiState.value.activeMasterProfile) = pushState { st ->
        val mastered = SmartStudioDsp.analyzeAndAutoMaster(st.tracks, profile)
        st.copy(
            activeMasterProfile = profile,
            master = mastered,
            statusMessage = "Auto Master applied: ${profile.label}"
        )
    }

    /**
     * Measures the mix RMS/LUFS off the UI thread and tunes master gain + brickwall limiter
     * to hit a streaming/club target loudness cleanly without harsh clipping.
     */
    fun matchMasterLoudness(targetLufs: Float, targetLabel: String) {
        val snapshot = _uiState.value
        val hasAudio = snapshot.tracks.any { !it.muted && it.clips.isNotEmpty() }
        if (!hasAudio) {
            _uiState.update { it.copy(statusMessage = "Add audio first to match $targetLabel") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(statusMessage = "Measuring mix for $targetLabel...") }
            val result = withContext(Dispatchers.Default) {
                try {
                    val flatState = snapshot.copy(
                        master = snapshot.master.copy(gain = 1f, limiterThresholdDb = -0.5f, limiterCeilingDb = -0.3f)
                    )
                    val (left, right, _) = engine.renderStereoPcmAtRate(flatState, 44100)
                    if (left.isEmpty()) return@withContext null
                    var sumSq = 0.0
                    val step = 4 // Fast accurate K-weighted-like RMS sampling
                    var count = 0
                    var i = 0
                    while (i < left.size) {
                        val m = 0.5 * (left[i] + right[i])
                        sumSq += m * m
                        count++
                        i += step
                    }
                    val rms = kotlin.math.sqrt(sumSq / count.coerceAtLeast(1)).coerceAtLeast(1e-5)
                    val currentLufs = (20.0 * kotlin.math.log10(rms) - 0.691).toFloat()
                    val deltaDb = (targetLufs - currentLufs).coerceIn(-10f, 14f)
                    val nextGain = Math.pow(10.0, (deltaDb.coerceAtMost(3.5f)) / 20.0).toFloat().coerceIn(0.45f, 1.2f)
                    val limThr = when {
                        targetLufs >= -9.5f -> -10.5f
                        targetLufs >= -11.5f -> -7.5f
                        targetLufs >= -14.5f -> -4.5f
                        else -> -2.5f
                    }
                    val ceil = if (targetLufs >= -10f) -0.3f else -1.0f
                    val rel = if (targetLufs >= -10f) 55f else 95f
                    Triple(nextGain, limThr, Pair(ceil, rel))
                } catch (_: Throwable) { null }
            }
            if (result == null) {
                _uiState.update { it.copy(statusMessage = "Could not measure loudness") }
                return@launch
            }
            val (gain, thr, ceilRel) = result
            pushState { st ->
                st.copy(
                    master = st.master.copy(
                        gain = gain,
                        limiterThresholdDb = thr,
                        limiterCeilingDb = ceilRel.first,
                        limiterReleaseMs = ceilRel.second
                    ),
                    statusMessage = "Matched $targetLabel (${String.format("%.0f", targetLufs)} LUFS)"
                )
            }
        }
    }

    fun autoDetectVocalKey() {
        val snapshot = _uiState.value.tracks
        val preferredId = _uiState.value.selectedTrackId
        viewModelScope.launch {
            _uiState.update { it.copy(statusMessage = "Analyzing vocal / beat key...") }
            val result = withContext(Dispatchers.Default) {
                val selHasClips = snapshot.any { it.id == preferredId && it.clips.isNotEmpty() }
                if (selHasClips) {
                    val (r, sc) = SmartStudioDsp.detectKeyAndScale(snapshot, preferredTrackId = preferredId)
                    Triple(r, sc, "Vocal")
                } else {
                    SmartStudioDsp.detectBeatKeyAndScale(snapshot, vocalTrackId = preferredId)
                        ?: run {
                            val (r, sc) = SmartStudioDsp.detectKeyAndScale(snapshot, preferredTrackId = null)
                            Triple(r, sc, "Mix")
                        }
                }
            }
            val (root, scale, srcLabel) = result
            pushState { st ->
                val updatedTracks = st.tracks.map { tr ->
                    if (tr.id == st.selectedTrackId) {
                        tr.copy(
                            fx = tr.fx.copy(
                                grandTune = tr.fx.grandTune.copy(
                                    enabled = true,
                                    rootNote = root,
                                    scale = scale,
                                    enabledNotes = scale.intervals
                                ),
                                vocalTuneLite = tr.fx.vocalTuneLite.copy(
                                    rootNote = root,
                                    scale = scale
                                )
                            )
                        )
                    } else tr
                }
                val noteName = NOTE_NAMES.getOrElse(root) { "G" }
                st.copy(
                    tracks = updatedTracks,
                    statusMessage = "Detected Key ($srcLabel): $noteName ${scale.label} (locked)"
                )
            }
        }
    }

    // --- Tracks & Mixer ---
    fun addTrack() = pushState(recordUndo = true) { st ->
        val idx = st.tracks.size
        val newTrack = StudioTrack(
            name = "Track ${idx + 1}",
            colorHex = TRACK_PALETTE[idx % TRACK_PALETTE.size],
            volume = 0.80f,
            routing = RoutingBus.MST
        )
        st.copy(tracks = st.tracks + newTrack, selectedTrackId = newTrack.id)
    }

    fun newProject() {
        createNewProjectWithTemplate("New Project", 116)
    }

    fun deleteTrack(trackId: String) = pushState(recordUndo = true) { st ->
        val target = st.tracks.find { it.id == trackId } ?: return@pushState st
        val remaining = st.tracks.filterNot { it.id == trackId }
        val nextSel = if (st.selectedTrackId == trackId) remaining.firstOrNull()?.id.orEmpty() else st.selectedTrackId
        val nextClip = if (target.clips.any { it.id == st.selectedClipId }) null else st.selectedClipId
        st.copy(
            tracks = remaining,
            selectedTrackId = nextSel,
            selectedClipId = nextClip,
            statusMessage = "Deleted channel: ${target.name}"
        )
    }

    fun updateTrack(trackId: String, transform: (StudioTrack) -> StudioTrack) = pushState { st ->
        st.copy(tracks = st.tracks.map { if (it.id == trackId) transform(it) else it })
    }

    fun renameTrack(trackId: String, newName: String) {
        val clean = newName.trim().take(20)
        if (clean.isEmpty()) return
        pushState(recordUndo = true) { st ->
            st.copy(
                tracks = st.tracks.map { if (it.id == trackId) it.copy(name = clean) else it },
                statusMessage = "Renamed to $clean"
            )
        }
    }

    fun unmuteAllTracks() = pushState { st ->
        st.copy(
            tracks = st.tracks.map { it.copy(muted = false, solo = false) },
            statusMessage = "All tracks unmuted"
        )
    }

    /** Cycles through saved vocal comping takes on a track without deleting any take. */
    fun cycleActiveTake(trackId: String) = pushState(recordUndo = true) { st ->
        val tr = st.tracks.find { it.id == trackId } ?: return@pushState st
        if (tr.takeClips.size < 2) return@pushState st
        val nextIdx = (tr.activeTakeIdx + 1) % tr.takeClips.size
        val chosen = tr.takeClips[nextIdx]
        val otherTakeIds = tr.takeClips.map { it.id }.toSet()
        val keptClips = tr.clips.filterNot { it.id in otherTakeIds } + chosen
        st.copy(
            tracks = st.tracks.map {
                if (it.id == trackId) it.copy(clips = keptClips, activeTakeIdx = nextIdx) else it
            },
            selectedClipId = chosen.id,
            statusMessage = "Take ${nextIdx + 1}/${tr.takeClips.size} active"
        )
    }

    /** One-tap Pro Vocal setup: cleans mic noise, tames S-sounds, levels, tunes, and locks beat key. */
    fun applyProVocalSetup(trackId: String) {
        val snapshot = _uiState.value.tracks
        viewModelScope.launch {
            val beatKey = withContext(Dispatchers.Default) {
                SmartStudioDsp.detectBeatKeyAndScale(snapshot, vocalTrackId = trackId)
            }
            pushState(recordUndo = true) { st ->
                val updated = st.tracks.map { tr ->
                    if (tr.id != trackId) tr else {
                        val tunedFx = tr.fx.applyVocalChainPreset(VocalChainPreset.BONGO_FLAVA).copy(
                            gateExpander = tr.fx.gateExpander.copy(enabled = true, thresholdDb = -44f, releaseMs = 135f, ratio = 4.5f),
                            denoiser = tr.fx.denoiser.copy(enabled = true, thresholdDb = -46f, reduction = 0.58f, smooth = 0.65f),
                            deEsser = tr.fx.deEsser.copy(enabled = true, freqHz = 6400f, thresholdDb = -24f, reduction = 0.60f),
                            grandTune = tr.fx.grandTune.copy(
                                enabled = true,
                                rootNote = beatKey?.first ?: tr.fx.grandTune.rootNote,
                                scale = beatKey?.second ?: tr.fx.grandTune.scale,
                                enabledNotes = (beatKey?.second ?: tr.fx.grandTune.scale).intervals,
                                retuneTimeMs = 28f,
                                retuneAmount = 0.88f,
                                humanize = 0.25f,
                                formantCorr = 0.98f,
                                mix = 0.92f
                            )
                        )
                        tr.copy(fx = tunedFx)
                    }
                }
                val keyInfo = beatKey?.let { " • ${NOTE_NAMES.getOrElse(it.first) { "C" }} ${it.second.label}" }.orEmpty()
                st.copy(tracks = updated, statusMessage = "Pro Vocal active$keyInfo")
            }
        }
    }

    /** Freezes / bounces a track's clips + FX into one baked clip and disables heavy FX to save CPU. */
    fun bounceTrackInPlace(trackId: String) {
        val snapshot = _uiState.value
        val tr = snapshot.tracks.find { it.id == trackId } ?: return
        if (tr.clips.isEmpty()) {
            _uiState.update { it.copy(statusMessage = "No audio on ${tr.name} to freeze") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(statusMessage = "Freezing ${tr.name}...") }
            val baked = withContext(Dispatchers.Default) {
                try {
                    val soloState = snapshot.copy(
                        tracks = snapshot.tracks.map { it.copy(muted = it.id != trackId, solo = false) },
                        master = MasterParams()
                    )
                    val (left, right, sr) = engine.renderStereoPcmAtRate(soloState, 44100)
                    val mono = FloatArray(left.size) { i -> ((left[i] + right[i]) * 0.5f).coerceIn(-1f, 1f) }
                    if (mono.isEmpty()) null else AudioClip(
                        name = "${tr.name} (Frozen)",
                        startSec = 0.0,
                        durationSec = mono.size.toDouble() / sr.toDouble(),
                        samples = mono,
                        sampleRate = sr,
                        peaks = WavCodec.computePeaks(mono, 160),
                        colorHex = tr.colorHex
                    )
                } catch (_: Throwable) { null }
            }
            if (baked == null) {
                _uiState.update { it.copy(statusMessage = "Freeze failed") }
                return@launch
            }
            pushState(recordUndo = true) { st ->
                st.copy(
                    tracks = st.tracks.map { cur ->
                        if (cur.id == trackId) cur.copy(clips = listOf(baked), fx = TrackFxChain()) else cur
                    },
                    selectedClipId = baked.id,
                    statusMessage = "Frozen ${tr.name} (CPU saved)"
                )
            }
        }
    }

    fun cycleMixerPage(trackId: String) = updateTrack(trackId) { tr ->
        tr.copy(mixerPage = (tr.mixerPage + 1) % 3)
    }

    fun cycleRouting(trackId: String) = updateTrack(trackId) { tr ->
        val next = when (tr.routing) {
            RoutingBus.MST -> RoutingBus.VOC
            RoutingBus.VOC -> RoutingBus.BEAT
            RoutingBus.BEAT -> RoutingBus.MST
        }
        tr.copy(routing = next)
    }

    fun duplicateTrack(trackId: String) = pushState(recordUndo = true) { st ->
        val src = st.tracks.find { it.id == trackId } ?: return@pushState st
        val copyClips = src.clips.map { c -> c.copy(id = UUID.randomUUID().toString()) }
        val dup = src.copy(
            id = UUID.randomUUID().toString(),
            name = "${src.name} Copy",
            clips = copyClips
        )
        val idx = st.tracks.indexOfFirst { it.id == trackId }
        val nextList = st.tracks.toMutableList().apply { add((idx + 1).coerceAtMost(size), dup) }
        st.copy(tracks = nextList, selectedTrackId = dup.id, statusMessage = "Duplicated: ${src.name}")
    }

    fun cycleTrackColor(trackId: String) = updateTrack(trackId) { tr ->
        val curIdx = TRACK_PALETTE.indexOf(tr.colorHex)
        val nextColor = TRACK_PALETTE[(curIdx + 1) % TRACK_PALETTE.size]
        tr.copy(colorHex = nextColor)
    }

    fun cycleTrackRole(trackId: String) = updateTrack(trackId) { tr ->
        val roles = TrackRole.entries
        val next = roles[(roles.indexOf(tr.role) + 1) % roles.size]
        val nextBus = when (next) {
            TrackRole.INSTRUMENT, TrackRole.DRUMS, TrackRole.BASS -> RoutingBus.BEAT
            TrackRole.LEAD_VOCAL, TrackRole.BACK_VOCAL, TrackRole.ADLIBS, TrackRole.CHORUS -> RoutingBus.VOC
            TrackRole.AUTO -> tr.routing
        }
        tr.copy(role = next, routing = nextBus)
    }

    fun updateSelectedTrackFx(transform: (TrackFxChain) -> TrackFxChain) = pushState { st ->
        st.copy(tracks = st.tracks.map { tr ->
            if (tr.id == st.selectedTrackId) tr.copy(fx = transform(tr.fx)) else tr
        })
    }

    fun toggleFxEnabled(type: FxType, trackId: String? = null) {
        pushState { st ->
            val target = trackId ?: st.selectedTrackId
            st.copy(tracks = st.tracks.map { tr ->
                if (tr.id != target) tr else tr.copy(fx = toggleInChain(tr.fx, type))
            })
        }
        autoSaveNow()
    }

    private fun toggleInChain(fx: TrackFxChain, type: FxType): TrackFxChain = when (type) {
        FxType.GRAND_TUNE -> fx.copy(grandTune = fx.grandTune.copy(enabled = !fx.grandTune.enabled))
        FxType.VOCAL_TUNE_LITE -> fx.copy(vocalTuneLite = fx.vocalTuneLite.copy(enabled = !fx.vocalTuneLite.enabled))
        FxType.GRAND_REVERB -> fx.copy(grandReverb = fx.grandReverb.copy(enabled = !fx.grandReverb.enabled))
        FxType.GRAND_DELAY -> fx.copy(grandDelay = fx.grandDelay.copy(enabled = !fx.grandDelay.enabled))
        FxType.GRAND_COMPRESSOR -> fx.copy(grandCompressor = fx.grandCompressor.copy(enabled = !fx.grandCompressor.enabled))
        FxType.GRAND_EQ -> fx.copy(grandEq = fx.grandEq.copy(enabled = !fx.grandEq.enabled))
        FxType.GRAND_LIMITER -> fx.copy(grandLimiter = fx.grandLimiter.copy(enabled = !fx.grandLimiter.enabled))
        FxType.GRAND_SATURATOR -> fx.copy(grandSaturator = fx.grandSaturator.copy(enabled = !fx.grandSaturator.enabled))
        FxType.GRAND_CHORUS -> fx.copy(grandChorus = fx.grandChorus.copy(enabled = !fx.grandChorus.enabled))
        FxType.GRAND_DE_ESSER -> fx.copy(grandDeEsser = fx.grandDeEsser.copy(enabled = !fx.grandDeEsser.enabled))
        FxType.GRAND_GATE -> fx.copy(grandGate = fx.grandGate.copy(enabled = !fx.grandGate.enabled))
        FxType.GRAND_DENOISER -> fx.copy(grandDenoiser = fx.grandDenoiser.copy(enabled = !fx.grandDenoiser.enabled))
        FxType.GRAND_HARMONIZER -> fx.copy(grandHarmonizer = fx.grandHarmonizer.copy(enabled = !fx.grandHarmonizer.enabled))
        FxType.GRAND_REEVERB -> fx.copy(reeverb2 = fx.reeverb2.copy(enabled = !fx.reeverb2.enabled))
        FxType.VOCAL_HARMONIZER -> fx.copy(harmonizer = fx.harmonizer.copy(enabled = !fx.harmonizer.enabled))
        FxType.VOCAL_HARMONIZER_2 -> fx.copy(vocalHarmonizer2 = fx.vocalHarmonizer2.copy(enabled = !fx.vocalHarmonizer2.enabled))
        FxType.TUNE_EQ -> fx.copy(tuneEq = fx.tuneEq.copy(enabled = !fx.tuneEq.enabled))
        FxType.VOCAL_ENHANCER -> fx.copy(vocalEnhancer = fx.vocalEnhancer.copy(enabled = !fx.vocalEnhancer.enabled))
        FxType.DE_ESSER -> fx.copy(deEsser = fx.deEsser.copy(enabled = !fx.deEsser.enabled))
        FxType.VOCAL_LEVELER -> fx.copy(vocalLeveler = fx.vocalLeveler.copy(enabled = !fx.vocalLeveler.enabled))
        FxType.PEQ_2 -> fx.copy(peq2 = fx.peq2.copy(enabled = !fx.peq2.enabled))
        FxType.EQ_3BAND -> fx.copy(eq3Band = fx.eq3Band.copy(enabled = !fx.eq3Band.enabled))
        FxType.EQ_4BAND -> fx.copy(eq4Band = fx.eq4Band.copy(enabled = !fx.eq4Band.enabled))
        FxType.DYNAMIC_EQ -> fx.copy(dynamicEq = fx.dynamicEq.copy(enabled = !fx.dynamicEq.enabled))
        FxType.COMPRESSOR -> fx.copy(compressor = fx.compressor.copy(enabled = !fx.compressor.enabled))
        FxType.MULTIBAND_COMP -> fx.copy(multibandComp = fx.multibandComp.copy(enabled = !fx.multibandComp.enabled))
        FxType.ONE_KNOB_PUNCHY -> fx.copy(oneKnobPunchy = fx.oneKnobPunchy.copy(enabled = !fx.oneKnobPunchy.enabled))
        FxType.GATE_EXPANDER -> fx.copy(gateExpander = fx.gateExpander.copy(enabled = !fx.gateExpander.enabled))
        FxType.LIMITER -> fx.copy(limiter = fx.limiter.copy(enabled = !fx.limiter.enabled))
        FxType.DENOISER -> fx.copy(denoiser = fx.denoiser.copy(enabled = !fx.denoiser.enabled))
        FxType.DE_REVERB -> fx.copy(deReverb = fx.deReverb.copy(enabled = !fx.deReverb.enabled))
        FxType.STEREO_REVERB -> fx.copy(stereoReverb = fx.stereoReverb.copy(enabled = !fx.stereoReverb.enabled))
        FxType.PING_PONG_DELAY -> fx.copy(pingPongDelay = fx.pingPongDelay.copy(enabled = !fx.pingPongDelay.enabled))
        FxType.CHORUS -> fx.copy(chorus = fx.chorus.copy(enabled = !fx.chorus.enabled))
        FxType.CHORUS_ENSEMBLE -> fx.copy(chorusEnsemble = fx.chorusEnsemble.copy(enabled = !fx.chorusEnsemble.enabled))
        FxType.FLANGER -> fx.copy(flanger = fx.flanger.copy(enabled = !fx.flanger.enabled))
        FxType.PHASER -> fx.copy(phaser = fx.phaser.copy(enabled = !fx.phaser.enabled))
        FxType.TREMOLO -> fx.copy(tremolo = fx.tremolo.copy(enabled = !fx.tremolo.enabled))
        FxType.GUITAR_AMP -> fx.copy(guitarAmp = fx.guitarAmp.copy(enabled = !fx.guitarAmp.enabled))
        FxType.SATURATOR -> fx.copy(saturator = fx.saturator.copy(enabled = !fx.saturator.enabled))
        FxType.TELEPHONE -> fx.copy(telephone = fx.telephone.copy(enabled = !fx.telephone.enabled))
        FxType.UNDERWATER -> fx.copy(underwater = fx.underwater.copy(enabled = !fx.underwater.enabled))
        FxType.VINTAGE_LOFI -> fx.copy(vintage = fx.vintage.copy(enabled = !fx.vintage.enabled))
        FxType.H_DELAY -> fx.copy(hDelay = fx.hDelay.copy(enabled = !fx.hDelay.enabled))
        FxType.LOVE_PHILTER -> fx.copy(lovePhilter = fx.lovePhilter.copy(enabled = !fx.lovePhilter.enabled))
        FxType.REEVERB_2 -> fx.copy(reeverb2 = fx.reeverb2.copy(enabled = !fx.reeverb2.enabled))
        FxType.STEREO_WIDTH -> fx.copy(stereoWidth = fx.stereoWidth.copy(enabled = !fx.stereoWidth.enabled))
        FxType.STEALTH_DELAY -> fx.copy(stealthDelay = fx.stealthDelay.copy(enabled = !fx.stealthDelay.enabled))
        FxType.ONE_KNOB_DRIVER -> fx.copy(okDriver = fx.okDriver.copy(enabled = !fx.okDriver.enabled))
        FxType.ONE_KNOB_FILTER -> fx.copy(okFilter = fx.okFilter.copy(enabled = !fx.okFilter.enabled))
        FxType.ONE_KNOB_LOUDER -> fx.copy(okLouder = fx.okLouder.copy(enabled = !fx.okLouder.enabled))
        FxType.ONE_KNOB_BRIGHTER -> fx.copy(okBrighter = fx.okBrighter.copy(enabled = !fx.okBrighter.enabled))
        FxType.ONE_KNOB_WIDER -> fx.copy(okWider = fx.okWider.copy(enabled = !fx.okWider.enabled))
        FxType.ONE_KNOB_SMOOTHER -> fx.copy(okSmoother = fx.okSmoother.copy(enabled = !fx.okSmoother.enabled))
        FxType.ONE_KNOB_PUMPER -> fx.copy(okPumper = fx.okPumper.copy(enabled = !fx.okPumper.enabled))
        FxType.FL_SOUNDGOODIZER -> fx.copy(flSoundgoodizer = fx.flSoundgoodizer.copy(enabled = !fx.flSoundgoodizer.enabled))
        FxType.FL_GROSS_BEAT -> fx.copy(flGrossBeat = fx.flGrossBeat.copy(enabled = !fx.flGrossBeat.enabled))
        FxType.FL_TRANSIENT -> fx.copy(flTransient = fx.flTransient.copy(enabled = !fx.flTransient.enabled))
        FxType.FL_EFFECTOR -> fx.copy(flEffector = fx.flEffector.copy(enabled = !fx.flEffector.enabled))
        FxType.FL_BASS_BOOST -> fx.copy(flBassBoost = fx.flBassBoost.copy(enabled = !fx.flBassBoost.enabled))
        FxType.FL_SQUEEZE -> fx.copy(flSqueeze = fx.flSqueeze.copy(enabled = !fx.flSqueeze.enabled))
        FxType.FL_FREQ_SPLITTER -> fx.copy(flFreqSplitter = fx.flFreqSplitter.copy(enabled = !fx.flFreqSplitter.enabled))
        FxType.FL_PANOMATIC -> fx.copy(flPanOMatic = fx.flPanOMatic.copy(enabled = !fx.flPanOMatic.enabled))
    }

    fun updateSendReverb(transform: (StereoReverbParams) -> StereoReverbParams) = pushState { it.copy(sendReverb = transform(it.sendReverb)) }
    fun updateSendDelay(transform: (PingPongDelayParams) -> PingPongDelayParams) = pushState { it.copy(sendDelay = transform(it.sendDelay)) }
    fun updateMaster(transform: (MasterParams) -> MasterParams) = pushState { it.copy(master = transform(it.master)) }

    // --- Timeline Editing ---
    fun zoomIn() = pushState { it.copy(timelineZoomPxPerSec = (it.timelineZoomPxPerSec * 1.25f).coerceAtMost(320f)) }
    fun zoomOut() = pushState { it.copy(timelineZoomPxPerSec = (it.timelineZoomPxPerSec / 1.25f).coerceAtLeast(20f)) }
    fun zoomByFactor(factor: Float) = pushState {
        if (!factor.isFinite() || factor <= 0f) it
        else it.copy(timelineZoomPxPerSec = (it.timelineZoomPxPerSec * factor).coerceIn(20f, 320f))
    }

    fun moveClip(clipId: String, deltaSec: Double) = moveClipToTrack(clipId, deltaSec, 0)

    fun moveClipToTrack(clipId: String, deltaSec: Double, trackDelta: Int) = pushState { st ->
        val snap = st.audioSettings.snapToGrid
        val gridSec = (60.0 / st.bpm.coerceIn(50, 220)) * 0.25
        val srcTrackIdx = st.tracks.indexOfFirst { tr -> tr.clips.any { it.id == clipId } }
        if (srcTrackIdx < 0) return@pushState st
        val targetTrackIdx = (srcTrackIdx + trackDelta).coerceIn(0, st.tracks.lastIndex)
        val srcTrack = st.tracks[srcTrackIdx]
        val origClip = srcTrack.clips.firstOrNull { it.id == clipId } ?: return@pushState st
        val raw = (origClip.startSec + deltaSec).coerceAtLeast(0.0)
        val targetStart = if (snap && kotlin.math.abs(deltaSec) > 0.04) round(raw / gridSec) * gridSec else raw
        val movedClip = origClip.copy(
            startSec = targetStart.coerceAtLeast(0.0),
            colorHex = if (targetTrackIdx != srcTrackIdx) st.tracks[targetTrackIdx].colorHex else origClip.colorHex
        )

        val updatedTracks = if (targetTrackIdx == srcTrackIdx) {
            st.tracks.mapIndexed { idx, tr ->
                if (idx != srcTrackIdx) tr else tr.copy(clips = tr.clips.map { if (it.id == clipId) movedClip else it })
            }
        } else {
            st.tracks.mapIndexed { idx, tr ->
                when (idx) {
                    srcTrackIdx -> tr.copy(clips = tr.clips.filterNot { it.id == clipId })
                    targetTrackIdx -> tr.copy(clips = tr.clips + movedClip)
                    else -> tr
                }
            }
        }
        st.copy(
            tracks = updatedTracks,
            selectedTrackId = st.tracks[targetTrackIdx].id,
            selectedClipId = movedClip.id
        )
    }

    fun flexStretchClip(clipId: String, newDurationSec: Double) = pushState { st ->
        val targetDur = newDurationSec.coerceIn(0.35, 90.0)
        val updated = st.tracks.map { tr ->
            if (tr.clips.none { it.id == clipId }) tr else tr.copy(
                clips = tr.clips.map { clip ->
                    if (clip.id != clipId) clip else {
                        val rawSourceDur = (clip.samples.size.toDouble() / clip.sampleRate.coerceAtLeast(8000) - clip.offsetSec)
                            .coerceAtLeast(0.35)
                        val nextStretch = (targetDur / rawSourceDur).toFloat().coerceIn(0.4f, 3.0f)
                        clip.copy(durationSec = rawSourceDur * nextStretch, stretchRatio = nextStretch)
                    }
                }
            )
        }
        st.copy(tracks = updated, selectedClipId = clipId)
    }

    fun autoStretchSelectedClip() = pushState(recordUndo = true) { st ->
        val targetClipId = st.selectedClipId ?: st.tracks.find { it.id == st.selectedTrackId }?.clips?.firstOrNull()?.id
            ?: return@pushState st.copy(statusMessage = "Select a clip first to Auto Stretch")
        val barSec = (4.0 * 60.0) / st.bpm.coerceIn(40, 240)
        var snappedPct = 100
        val updated = st.tracks.map { tr ->
            if (tr.clips.none { it.id == targetClipId }) tr else tr.copy(
                clips = tr.clips.map { clip ->
                    if (clip.id != targetClipId) clip else {
                        val rawSourceDur = (clip.samples.size.toDouble() / clip.sampleRate.coerceAtLeast(8000) - clip.offsetSec)
                            .coerceAtLeast(0.35)
                        val bars = (clip.durationSec / barSec).roundToInt().coerceAtLeast(1)
                        val targetDur = (bars * barSec).coerceIn(0.35, 90.0)
                        val nextStretch = (targetDur / rawSourceDur).toFloat().coerceIn(0.4f, 3.0f)
                        snappedPct = (nextStretch * 100f).roundToInt()
                        clip.copy(durationSec = rawSourceDur * nextStretch, stretchRatio = nextStretch)
                    }
                }
            )
        }
        st.copy(
            tracks = updated,
            selectedClipId = targetClipId,
            statusMessage = "Auto-stretched clip to grid ($snappedPct%)"
        )
    }

    fun resetSelectedClipStretch() = pushState(recordUndo = true) { st ->
        val targetClipId = st.selectedClipId ?: st.tracks.find { it.id == st.selectedTrackId }?.clips?.firstOrNull()?.id
            ?: return@pushState st.copy(statusMessage = "Select a clip first to Reset")
        val updated = st.tracks.map { tr ->
            if (tr.clips.none { it.id == targetClipId }) tr else tr.copy(
                clips = tr.clips.map { clip ->
                    if (clip.id != targetClipId) clip else {
                        val rawSourceDur = (clip.samples.size.toDouble() / clip.sampleRate.coerceAtLeast(8000) - clip.offsetSec)
                            .coerceAtLeast(0.25)
                        clip.copy(durationSec = rawSourceDur, stretchRatio = 1.0f)
                    }
                }
            )
        }
        st.copy(
            tracks = updated,
            selectedClipId = targetClipId,
            statusMessage = "Clip stretch reset to 100%"
        )
    }

    fun trimClipEdge(clipId: String, isLeft: Boolean, deltaSec: Double) = pushState { st ->
        val updated = st.tracks.map { tr ->
            if (tr.clips.none { it.id == clipId }) tr else tr.copy(
                clips = tr.clips.map { clip ->
                    if (clip.id != clipId) clip else {
                        val sourceTotalSec = (clip.samples.size.toDouble() / clip.sampleRate.coerceAtLeast(8000)) *
                            clip.stretchRatio.coerceIn(0.4f, 3.0f)
                        if (isLeft) {
                            val maxRightTrim = (clip.durationSec - 0.25).coerceAtLeast(0.0)
                            val clampedDelta = deltaSec.coerceIn(-clip.offsetSec, maxRightTrim)
                            val nextStart = (clip.startSec + clampedDelta).coerceAtLeast(0.0)
                            val actualDelta = nextStart - clip.startSec
                            val nextOffset = (clip.offsetSec + actualDelta / clip.stretchRatio.coerceIn(0.4f, 3.0f)).coerceAtLeast(0.0)
                            val nextDur = (clip.durationSec - actualDelta).coerceAtLeast(0.25)
                            clip.copy(startSec = nextStart, offsetSec = nextOffset, durationSec = nextDur)
                        } else {
                            val maxDur = (sourceTotalSec - clip.offsetSec * clip.stretchRatio.coerceIn(0.4f, 3.0f)).coerceAtLeast(0.25)
                            val nextDur = (clip.durationSec + deltaSec).coerceIn(0.25, maxDur)
                            clip.copy(durationSec = nextDur)
                        }
                    }
                }
            )
        }
        st.copy(tracks = updated, selectedClipId = clipId)
    }

    fun updateClipFadeForId(clipId: String, fadeInSec: Float, fadeOutSec: Float) = pushState { st ->
        st.copy(tracks = st.tracks.map { tr ->
            tr.copy(clips = tr.clips.map { c ->
                if (c.id == clipId) {
                    val maxFade = (c.durationSec * 0.5).toFloat().coerceAtLeast(0f)
                    c.copy(fadeInSec = fadeInSec.coerceIn(0f, maxFade), fadeOutSec = fadeOutSec.coerceIn(0f, maxFade))
                } else c
            })
        })
    }

    fun splitSelectedClip() = pushState(recordUndo = true) { st ->
        val clipId = st.selectedClipId ?: return@pushState st
        val cut = st.playheadSec
        var newSelected = clipId
        val updated = st.tracks.map { tr ->
            val target = tr.clips.find { it.id == clipId } ?: return@map tr
            val minPiece = 0.25
            val splitAt = if (cut > target.startSec + minPiece && cut < target.endSec - minPiece) cut
            else target.startSec + target.durationSec * 0.5
            val leftDur = splitAt - target.startSec
            val rightDur = target.endSec - splitAt
            if (leftDur < minPiece || rightDur < minPiece) return@map tr
            val c1 = target.copy(durationSec = leftDur)
            val c2 = target.copy(
                id = java.util.UUID.randomUUID().toString(),
                startSec = splitAt,
                offsetSec = target.offsetSec + leftDur,
                durationSec = rightDur
            )
            newSelected = c2.id
            tr.copy(clips = tr.clips.filterNot { it.id == clipId } + listOf(c1, c2))
        }
        st.copy(tracks = updated, selectedClipId = newSelected, statusMessage = "Clip split")
    }

    fun duplicateSelectedClip() = pushState(recordUndo = true) { st ->
        val clipId = st.selectedClipId ?: return@pushState st
        var dupId = clipId
        val updated = st.tracks.map { tr ->
            val target = tr.clips.find { it.id == clipId } ?: return@map tr
            val dup = target.copy(id = java.util.UUID.randomUUID().toString(), startSec = target.endSec)
            dupId = dup.id
            tr.copy(clips = tr.clips + dup)
        }
        st.copy(tracks = updated, selectedClipId = dupId, statusMessage = "Clip duplicated")
    }

    private var copiedClip: AudioClip? = null

    fun copySelectedClip() {
        val st = _uiState.value
        val clipId = st.selectedClipId ?: run {
            _uiState.update { it.copy(statusMessage = "Select a clip first") }
            return
        }
        val target = st.tracks.firstNotNullOfOrNull { tr -> tr.clips.find { it.id == clipId } } ?: return
        copiedClip = target.copy(id = java.util.UUID.randomUUID().toString())
        _uiState.update { it.copy(canPaste = true, statusMessage = "Copied: ${target.name}") }
    }

    fun pasteClipAtPlayhead() = pushState(recordUndo = true) { st ->
        val clip = copiedClip ?: return@pushState st.copy(statusMessage = "Clipboard is empty")
        val targetTrackId = st.selectedTrackId ?: st.tracks.firstOrNull()?.id ?: return@pushState st
        val pasted = clip.copy(
            id = java.util.UUID.randomUUID().toString(),
            startSec = st.playheadSec.coerceAtLeast(0.0)
        )
        val updated = st.tracks.map { tr ->
            if (tr.id == targetTrackId) tr.copy(clips = tr.clips + pasted) else tr
        }
        st.copy(tracks = updated, selectedClipId = pasted.id, statusMessage = "Pasted at ${String.format("%.1f", pasted.startSec)}s")
    }

    fun glueSelectedTrackClips() = pushState(recordUndo = true) { st ->
        val targetTrack = st.tracks.find { tr -> tr.id == st.selectedTrackId } ?: return@pushState st
        if (targetTrack.clips.size < 2) {
            return@pushState st.copy(statusMessage = "Need 2+ clips on track to glue")
        }
        val sorted = targetTrack.clips.sortedBy { it.startSec }
        val startSec = sorted.first().startSec
        val endSec = sorted.maxOf { it.endSec }
        val sr = sorted.first().sampleRate.coerceAtLeast(8000)
        val totalDuration = (endSec - startSec).coerceAtLeast(0.05)
        // Guard memory for very long spans while keeping standard song lengths sample-accurate
        val totalSamples = (totalDuration * sr).toInt().coerceIn(1, sr * 600)
        val merged = FloatArray(totalSamples)
        sorted.forEach { clip ->
            val dstStart = ((clip.startSec - startSec) * sr).toInt().coerceAtLeast(0)
            val srcStart = (clip.offsetSec * clip.sampleRate).toInt().coerceAtLeast(0)
            val srcLen = (clip.durationSec * clip.sampleRate).toInt().coerceAtLeast(0)
            val maxCopy = minOf(srcLen, clip.samples.size - srcStart, totalSamples - dstStart)
            if (maxCopy > 0) {
                for (i in 0 until maxCopy) {
                    val sample = clip.samples[srcStart + i] * clip.gain
                    val dstIdx = dstStart + i
                    merged[dstIdx] = (merged[dstIdx] + sample).coerceIn(-1f, 1f)
                }
            }
        }
        val peakBins = 160
        val binSize = (merged.size / peakBins).coerceAtLeast(1)
        val peaks = FloatArray(peakBins) { b ->
            val s0 = b * binSize
            val s1 = minOf(s0 + binSize, merged.size)
            var mx = 0f
            for (i in s0 until s1) {
                val a = kotlin.math.abs(merged[i])
                if (a > mx) mx = a
            }
            mx
        }
        val glued = AudioClip(
            name = "${sorted.first().name} (Glued)",
            startSec = startSec,
            offsetSec = 0.0,
            durationSec = totalSamples.toDouble() / sr.toDouble(),
            samples = merged,
            sampleRate = sr,
            peaks = peaks,
            colorHex = sorted.first().colorHex
        )
        val updated = st.tracks.map { tr ->
            if (tr.id == targetTrack.id) tr.copy(clips = listOf(glued)) else tr
        }
        st.copy(tracks = updated, selectedClipId = glued.id, statusMessage = "Glued ${sorted.size} clips")
    }

    fun trimSelectedClipLeft() = pushState(recordUndo = true) { st ->
        val clipId = st.selectedClipId ?: return@pushState st
        val delta = 0.5
        val updated = st.tracks.map { tr ->
            tr.copy(clips = tr.clips.map { clip ->
                if (clip.id == clipId && clip.durationSec > delta + 0.25) {
                    clip.copy(startSec = clip.startSec + delta, offsetSec = clip.offsetSec + delta, durationSec = clip.durationSec - delta)
                } else clip
            })
        }
        st.copy(tracks = updated)
    }

    fun trimSelectedClipRight() = pushState(recordUndo = true) { st ->
        val clipId = st.selectedClipId ?: return@pushState st
        val delta = 0.5
        val updated = st.tracks.map { tr ->
            tr.copy(clips = tr.clips.map { clip ->
                if (clip.id == clipId && clip.durationSec > delta + 0.25) clip.copy(durationSec = clip.durationSec - delta) else clip
            })
        }
        st.copy(tracks = updated)
    }

    fun deleteSelectedClip() = pushState(recordUndo = true) { st ->
        val clipId = st.selectedClipId ?: return@pushState st
        st.copy(
            tracks = st.tracks.map { tr -> tr.copy(clips = tr.clips.filterNot { it.id == clipId }) },
            selectedClipId = null,
            statusMessage = "Clip removed"
        )
    }

    fun denoiseSelectedClip() {
        val clipId = _uiState.value.selectedClipId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(statusMessage = "Denoising clip...") }
            val updated = withContext(Dispatchers.Default) {
                _uiState.value.tracks.map { tr ->
                    tr.copy(clips = tr.clips.map { clip ->
                        if (clip.id == clipId) {
                            val clean = ClipAudioTools.denoiseClip(clip.samples)
                            clip.copy(samples = clean, peaks = WavCodec.computePeaks(clean, 128))
                        } else clip
                    })
                }
            }
            pushState(recordUndo = true) { st ->
                st.copy(tracks = updated, statusMessage = "Denoise applied to clip")
            }
        }
    }

    fun normalizeSelectedClip() {
        val clipId = _uiState.value.selectedClipId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(statusMessage = "Normalizing clip...") }
            val updated = withContext(Dispatchers.Default) {
                _uiState.value.tracks.map { tr ->
                    tr.copy(clips = tr.clips.map { clip ->
                        if (clip.id == clipId) {
                            val norm = ClipAudioTools.normalizeClip(clip.samples)
                            clip.copy(samples = norm, peaks = WavCodec.computePeaks(norm, 128))
                        } else clip
                    })
                }
            }
            pushState(recordUndo = true) { st ->
                st.copy(tracks = updated, statusMessage = "Clip normalized (-0.5 dBFS)")
            }
        }
    }

    fun updateSelectedClipGain(gain: Float) = pushState { st ->
        val clipId = st.selectedClipId ?: return@pushState st
        val clamped = gain.coerceIn(0f, 2.5f)
        st.copy(tracks = st.tracks.map { tr ->
            tr.copy(clips = tr.clips.map { c -> if (c.id == clipId) c.copy(gain = clamped) else c })
        })
    }

    fun updateSelectedClipFade(fadeInSec: Float, fadeOutSec: Float) = pushState { st ->
        val clipId = st.selectedClipId ?: return@pushState st
        st.copy(tracks = st.tracks.map { tr ->
            tr.copy(clips = tr.clips.map { c ->
                if (c.id == clipId) {
                    val maxFade = (c.durationSec * 0.5).toFloat().coerceAtLeast(0f)
                    c.copy(fadeInSec = fadeInSec.coerceIn(0f, maxFade), fadeOutSec = fadeOutSec.coerceIn(0f, maxFade))
                } else c
            })
        })
    }

    /** Applies gentle zero-pop de-click fades (25ms in / 45ms out) to every clip that has no fade yet. */
    fun applyAutoDeClickAllClips() = pushState(recordUndo = true) { st ->
        st.copy(
            tracks = st.tracks.map { tr ->
                tr.copy(clips = tr.clips.map { c ->
                    val maxEdge = (c.durationSec.toFloat() * 0.2f).coerceAtLeast(0.01f)
                    val nextIn = if (c.fadeInSec < 0.01f) minOf(0.025f, maxEdge) else c.fadeInSec
                    val nextOut = if (c.fadeOutSec < 0.01f) minOf(0.045f, maxEdge) else c.fadeOutSec
                    c.copy(fadeInSec = nextIn, fadeOutSec = nextOut)
                })
            },
            statusMessage = "De-click smooth fades applied to all clips"
        )
    }

    fun transposeSelectedClip(semitones: Int) {
        val clipId = _uiState.value.selectedClipId ?: return
        if (semitones == 0) return
        viewModelScope.launch {
            _uiState.update { it.copy(statusMessage = "Transposing clip ${if (semitones > 0) "+$semitones" else "$semitones"} st...") }
            val updated = withContext(Dispatchers.Default) {
                _uiState.value.tracks.map { tr ->
                    tr.copy(clips = tr.clips.map { clip ->
                        if (clip.id == clipId) {
                            val shifted = ClipAudioTools.transposeClip(clip.samples, semitones)
                            clip.copy(
                                samples = shifted,
                                peaks = WavCodec.computePeaks(shifted, 160),
                                transposeSemitones = (clip.transposeSemitones + semitones).coerceIn(-12, 12)
                            )
                        } else clip
                    })
                }
            }
            pushState(recordUndo = true) { st ->
                st.copy(tracks = updated, statusMessage = "Clip transposed ${if (semitones > 0) "+$semitones" else "$semitones"} st")
            }
        }
    }

    fun reverseSelectedClip() = pushState(recordUndo = true) { st ->
        val clipId = st.selectedClipId ?: return@pushState st
        var revState = false
        val updated = st.tracks.map { tr ->
            tr.copy(clips = tr.clips.map { clip ->
                if (clip.id == clipId) {
                    revState = !clip.reversed
                    clip.copy(reversed = revState, peaks = clip.peaks.reversedArray())
                } else clip
            })
        }
        st.copy(tracks = updated, statusMessage = if (revState) "Clip reversed" else "Clip restored forward")
    }

    // --- Import / Export ---
    fun importAudio(context: Context, uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(statusMessage = "Importing audio...") }
            val result = withContext(Dispatchers.IO) {
                WavCodec.decodeUriToMonoPcm(context, uri) to (queryDisplayName(context, uri) ?: "Imported Audio")
            }
            val decodedPair = result.first
            if (decodedPair == null || decodedPair.first.isEmpty()) {
                _uiState.update { it.copy(statusMessage = "Could not decode audio file") }
                return@launch
            }
            val (pcm, sr) = decodedPair
            val clipName = result.second.substringBeforeLast(".")
            val detectedRole = withContext(Dispatchers.Default) {
                SmartStudioDsp.detectTrackRole(clipName, pcm, sr)
            }
            val detectedBpm = withContext(Dispatchers.Default) {
                if (detectedRole == TrackRole.INSTRUMENT || detectedRole == TrackRole.DRUMS || pcm.size > sr * 8) {
                    SmartStudioDsp.detectBpm(pcm, sr)
                } else null
            }
            val detectedBus = when (detectedRole) {
                TrackRole.INSTRUMENT, TrackRole.DRUMS, TrackRole.BASS -> RoutingBus.BEAT
                else -> RoutingBus.VOC
            }
            val curState = _uiState.value
            val existingTarget = curState.tracks.find { it.id == curState.selectedTrackId }
            val placeOnNewBeatTrack = existingTarget == null || (detectedRole == TrackRole.INSTRUMENT && existingTarget.clips.isNotEmpty())
            val color = when (detectedRole) {
                TrackRole.INSTRUMENT -> 0xFF0E7490L
                TrackRole.DRUMS -> TRACK_PALETTE[1]
                TrackRole.BASS -> TRACK_PALETTE[3]
                else -> if (!placeOnNewBeatTrack && existingTarget != null) existingTarget.colorHex else TRACK_PALETTE[curState.tracks.size % TRACK_PALETTE.size]
            }
            val clip = AudioClip(
                name = clipName,
                startSec = if (detectedRole == TrackRole.INSTRUMENT) 0.0 else curState.playheadSec,
                durationSec = pcm.size.toDouble() / sr.toDouble(),
                samples = pcm,
                sampleRate = sr,
                peaks = WavCodec.computePeaks(pcm, 160),
                colorHex = color
            )
            val bpmSuffix = detectedBpm?.let { " • $it BPM" }.orEmpty()
            pushState(recordUndo = true) { st ->
                val nextBpm = detectedBpm ?: st.bpm
                if (placeOnNewBeatTrack || st.tracks.isEmpty()) {
                    val newTrack = StudioTrack(
                        name = clipName.take(16).ifBlank { if (detectedRole == TrackRole.INSTRUMENT) "Beat / Inst" else "Audio 1" },
                        colorHex = color,
                        volume = if (detectedRole == TrackRole.INSTRUMENT) 0.72f else 0.84f,
                        routing = detectedBus,
                        role = detectedRole,
                        clips = listOf(clip)
                    )
                    st.copy(
                        bpm = nextBpm,
                        tracks = st.tracks + newTrack,
                        selectedTrackId = newTrack.id,
                        selectedClipId = clip.id,
                        statusMessage = "Imported ${clip.name}$bpmSuffix"
                    )
                } else {
                    val targetId = existingTarget.id
                    st.copy(
                        bpm = nextBpm,
                        tracks = st.tracks.map { tr ->
                            if (tr.id == targetId) {
                                tr.copy(
                                    clips = tr.clips + clip,
                                    role = if (tr.role == TrackRole.AUTO) detectedRole else tr.role,
                                    routing = if (tr.role == TrackRole.AUTO) detectedBus else tr.routing
                                )
                            } else tr
                        },
                        selectedClipId = clip.id,
                        statusMessage = "Imported ${clip.name}$bpmSuffix"
                    )
                }
            }
        }
    }

    fun setExportDialogOpen(open: Boolean) {
        _uiState.update { it.copy(showExportDialog = open) }
    }

    fun isMp3ExportSupported(): Boolean = WavCodec.isMp3EncoderAvailable()

    fun exportMasterWav(context: Context, uri: Uri) = exportMaster(context, ExportFormat.WAV, ExportQuality.HIGH, uri)

    fun exportMaster(
        context: Context,
        format: ExportFormat,
        quality: ExportQuality = ExportQuality.GRAND,
        uri: Uri
    ) {
        if (format == ExportFormat.MP3 && !WavCodec.isMp3EncoderAvailable()) {
            _uiState.update {
                it.copy(
                    isExporting = false,
                    statusMessage = "This device has no native MP3 encoder — choose WAV or M4A (AAC)"
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isExporting = true,
                    statusMessage = "Rendering ${format.label} (${quality.specLabel})..."
                )
            }
            val result = withContext(Dispatchers.IO) {
                try {
                    val (left, right, sr) = engine.renderStereoPcmAtRate(_uiState.value, quality.sampleRate)
                    when (format) {
                        ExportFormat.WAV -> {
                            val out = context.contentResolver.openOutputStream(uri) ?: return@withContext false
                            out.use { stream -> WavCodec.writeStereoWav(stream, left, right, sr, quality.bitDepth) }
                            true
                        }
                        ExportFormat.M4A -> {
                            val tmp = File(context.cacheDir, "export_master_${System.currentTimeMillis()}.m4a")
                            try {
                                val encoded = WavCodec.writeStereoM4a(tmp, left, right, sr, quality.bitRate)
                                if (!encoded) return@withContext false
                                val out = context.contentResolver.openOutputStream(uri) ?: return@withContext false
                                tmp.inputStream().use { inp -> out.use { stream -> inp.copyTo(stream) } }
                                true
                            } finally {
                                tmp.delete()
                            }
                        }
                        ExportFormat.MP3 -> {
                            val out = context.contentResolver.openOutputStream(uri) ?: return@withContext false
                            out.use { stream -> WavCodec.writeStereoMp3IfSupported(stream, left, right, sr, quality.bitRate) }
                        }
                    }
                } catch (_: Throwable) { false }
            }
            _uiState.update {
                it.copy(
                    isExporting = false,
                    showExportDialog = if (result) false else it.showExportDialog,
                    statusMessage = if (result) "Exported ${format.label} (${quality.title})" else "${format.label} export failed"
                )
            }
        }
    }

    fun shareMaster(context: Context, fileName: String, format: ExportFormat, quality: ExportQuality) {
        if (format == ExportFormat.MP3 && !WavCodec.isMp3EncoderAvailable()) {
            _uiState.update { it.copy(statusMessage = "No native MP3 encoder — use WAV or M4A") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, statusMessage = "Preparing share file...") }
            val outFile = withContext(Dispatchers.IO) {
                try {
                    val shareDir = File(context.cacheDir, "shared_exports").apply { mkdirs() }
                    val file = File(shareDir, fileName)
                    val (left, right, sr) = engine.renderStereoPcmAtRate(_uiState.value, quality.sampleRate)
                    val ok = when (format) {
                        ExportFormat.WAV -> {
                            file.outputStream().use { WavCodec.writeStereoWav(it, left, right, sr, quality.bitDepth) }
                            true
                        }
                        ExportFormat.M4A -> WavCodec.writeStereoM4a(file, left, right, sr, quality.bitRate)
                        ExportFormat.MP3 -> file.outputStream().use { WavCodec.writeStereoMp3IfSupported(it, left, right, sr, quality.bitRate) }
                    }
                    if (ok && file.exists()) file else null
                } catch (_: Throwable) { null }
            }
            _uiState.update { it.copy(isExporting = false) }
            if (outFile == null) {
                _uiState.update { it.copy(statusMessage = "Share render failed") }
                return@launch
            }
            try {
                val uri = androidx.core.content.FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    outFile
                )
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = format.mime
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(sendIntent, "Share Master Mix"))
            } catch (_: Throwable) {
                _uiState.update { it.copy(statusMessage = "File rendered — use EXPORT NOW to save") }
            }
        }
    }

    /**
     * Renders every non-muted track with clips as its own separate stem file and opens
     * the Android share sheet via FileProvider (ACTION_SEND_MULTIPLE).
     */
    fun exportAndShareStems(
        context: Context,
        baseName: String,
        format: ExportFormat,
        quality: ExportQuality
    ) {
        val snapshot = _uiState.value
        val activeTracks = snapshot.tracks.filter { !it.muted && it.clips.isNotEmpty() }
        if (activeTracks.isEmpty()) {
            _uiState.update { it.copy(statusMessage = "No active tracks with audio to export as stems") }
            return
        }
        val effectiveFmt = if (format == ExportFormat.MP3 && !WavCodec.isMp3EncoderAvailable()) ExportFormat.WAV else format
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isExporting = true,
                    statusMessage = "Rendering ${activeTracks.size} stems (${effectiveFmt.label})..."
                )
            }
            val files = withContext(Dispatchers.IO) {
                val stemDir = File(context.cacheDir, "shared_exports").apply { mkdirs() }
                val outList = ArrayList<File>()
                activeTracks.forEachIndexed { idx, tr ->
                    try {
                        val safeTrack = tr.name.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "track_${idx + 1}" }
                        val stemFile = File(stemDir, "${baseName}_stem_${idx + 1}_${safeTrack}.${effectiveFmt.ext}")
                        val soloState = snapshot.copy(
                            tracks = snapshot.tracks.map { it.copy(muted = it.id != tr.id, solo = false) }
                        )
                        val (left, right, sr) = engine.renderStereoPcmAtRate(soloState, quality.sampleRate)
                        val ok = when (effectiveFmt) {
                            ExportFormat.WAV -> {
                                stemFile.outputStream().use { WavCodec.writeStereoWav(it, left, right, sr, quality.bitDepth) }
                                true
                            }
                            ExportFormat.M4A -> WavCodec.writeStereoM4a(stemFile, left, right, sr, quality.bitRate)
                            ExportFormat.MP3 -> stemFile.outputStream().use { WavCodec.writeStereoMp3IfSupported(it, left, right, sr, quality.bitRate) }
                        }
                        if (ok && stemFile.exists()) outList.add(stemFile)
                    } catch (_: Throwable) { }
                }
                outList
            }
            _uiState.update { it.copy(isExporting = false) }
            if (files.isEmpty()) {
                _uiState.update { it.copy(statusMessage = "Stem export failed") }
                return@launch
            }
            try {
                val uris = ArrayList<Uri>(files.map { f ->
                    androidx.core.content.FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        f
                    )
                })
                val shareIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = effectiveFmt.mime
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share ${files.size} Stems"))
                _uiState.update { it.copy(statusMessage = "Exported ${files.size} stems ready to share") }
            } catch (_: Throwable) {
                _uiState.update { it.copy(statusMessage = "${files.size} stems rendered in share cache") }
            }
        }
    }

    // --- Mix Doctor: Analyze, Split Vocal/Beat & Manual Fix Workflow ---
    fun openMixDoctor() {
        _uiState.update { it.copy(showMixDoctor = true, showExportDialog = false, settingsOpen = false) }
    }

    fun closeMixDoctor() {
        _uiState.update { it.copy(showMixDoctor = false) }
    }

    fun updateMixDoctorSplitSettings(settings: SplitSettings) {
        _uiState.update {
            it.copy(
                mixDoctorSplitSettings = settings,
                mixDoctorSplitPreset = SplitPreset.CUSTOM
            )
        }
    }

    fun selectMixDoctorSplitPreset(preset: SplitPreset) {
        _uiState.update {
            it.copy(
                mixDoctorSplitPreset = preset,
                mixDoctorSplitSettings = if (preset == SplitPreset.CUSTOM) it.mixDoctorSplitSettings else preset.settings,
                statusMessage = if (preset == SplitPreset.CUSTOM) "Split preset: Custom" else "Split preset: ${preset.label}"
            )
        }
    }

    fun analyzeSongForMixDoctor(context: Context, uri: Uri) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    mixDoctorBusy = true,
                    mixDoctorProgressLabel = "Decoding stereo song..."
                )
            }
            try {
                val displayName = withContext(Dispatchers.IO) {
                    (queryDisplayName(context, uri) ?: "Imported Song").substringBeforeLast(".")
                }
                val stereo = withContext(Dispatchers.IO) {
                    WavCodec.decodeUriToStereoPcm(context, uri, maxSeconds = 60)
                }
                if (stereo == null || stereo.left.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            mixDoctorBusy = false,
                            mixDoctorProgressLabel = null,
                            statusMessage = "Could not decode song for Mix Doctor"
                        )
                    }
                    return@launch
                }
                _uiState.update { it.copy(mixDoctorProgressLabel = "Scanning mix & edit issues...") }
                val report = withContext(Dispatchers.Default) {
                    MixDoctorDsp.analyzeSong(
                        left = stereo.left,
                        right = stereo.right,
                        sampleRate = stereo.sampleRate,
                        isStereo = stereo.isStereo,
                        songName = displayName
                    )
                }
                mixDocLeft = stereo.left
                mixDocRight = stereo.right
                mixDocSr = stereo.sampleRate
                mixDocIsStereo = stereo.isStereo
                mixDocFromExternalFile = true
                mixDocPreviewTrackId = null
                _uiState.update {
                    it.copy(
                        mixDoctorBusy = false,
                        mixDoctorProgressLabel = null,
                        mixDoctorSourceName = displayName,
                        mixDoctorReport = report,
                        mixDoctorSplitLoaded = false,
                        mixDoctorCompareOriginal = false,
                        statusMessage = "Mix Doctor: score ${report.healthScore}/100"
                    )
                }
            } catch (_: Throwable) {
                _uiState.update {
                    it.copy(
                        mixDoctorBusy = false,
                        mixDoctorProgressLabel = null,
                        statusMessage = "Could not analyze song (file too large or unsupported)"
                    )
                }
            }
        }
    }

    fun analyzeCurrentMixForMixDoctor() {
        val snapshot = _uiState.value
        if (snapshot.tracks.none { it.clips.isNotEmpty() }) {
            _uiState.update { it.copy(statusMessage = "Add a song or beat to analyze") }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    mixDoctorBusy = true,
                    mixDoctorProgressLabel = "Rendering current timeline mix..."
                )
            }
            try {
                val rendered = withContext(Dispatchers.Default) {
                    engine.renderStereoPcmAtRate(snapshot, 44100)
                }
                val (left, right, sr) = rendered
                if (left.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            mixDoctorBusy = false,
                            mixDoctorProgressLabel = null,
                            statusMessage = "No audible audio found on Timeline"
                        )
                    }
                    return@launch
                }
                val maxLen = minOf(left.size, sr * 60)
                val lCap = if (left.size > maxLen) left.copyOf(maxLen) else left
                val rCap = if (right.size > maxLen) right.copyOf(maxLen) else right
                var sideEnergy = 0.0
                var midEnergy = 0.0
                val stride = (lCap.size / 4096).coerceAtLeast(1)
                var idx = 0
                while (idx < lCap.size) {
                    val m = 0.5 * (lCap[idx] + rCap[idx])
                    val s = 0.5 * (lCap[idx] - rCap[idx])
                    midEnergy += m * m
                    sideEnergy += s * s
                    idx += stride
                }
                val trulyStereo = sideEnergy > midEnergy * 0.0025
                _uiState.update { it.copy(mixDoctorProgressLabel = "Scanning mix & edit issues...") }
                val songTitle = snapshot.currentProjectName.ifBlank { "Current Mix" }
                val report = withContext(Dispatchers.Default) {
                    MixDoctorDsp.analyzeSong(lCap, rCap, sr, trulyStereo, songTitle)
                }
                mixDocLeft = lCap
                mixDocRight = rCap
                mixDocSr = sr
                mixDocIsStereo = trulyStereo
                mixDocFromExternalFile = false
                _uiState.update {
                    it.copy(
                        mixDoctorBusy = false,
                        mixDoctorProgressLabel = null,
                        mixDoctorSourceName = songTitle,
                        mixDoctorReport = report,
                        mixDoctorSplitLoaded = false,
                        mixDoctorCompareOriginal = false,
                        statusMessage = "Timeline analyzed: score ${report.healthScore}/100"
                    )
                }
            } catch (_: Throwable) {
                _uiState.update {
                    it.copy(
                        mixDoctorBusy = false,
                        mixDoctorProgressLabel = null,
                        statusMessage = "Analysis skipped due to low memory"
                    )
                }
            }
        }
    }

    /**
     * Re-renders the live Timeline mix (always measuring the fixed Vocal+Beat split when loaded,
     * never accidentally double-summing Orig) and updates the health score + remaining issues.
     */
    fun rescanMixDoctor() {
        val rawSnapshot = _uiState.value
        val hasTimelineAudio = rawSnapshot.tracks.any { it.clips.isNotEmpty() }
        if (!hasTimelineAudio) {
            if (mixDocLeft != null && mixDocRight != null) {
                viewModelScope.launch {
                    _uiState.update { it.copy(mixDoctorBusy = true, mixDoctorProgressLabel = "Re-scanning song...") }
                    try {
                        val l = mixDocLeft ?: return@launch
                        val r = mixDocRight ?: return@launch
                        val title = rawSnapshot.mixDoctorSourceName ?: "Imported Song"
                        val report = withContext(Dispatchers.Default) {
                            MixDoctorDsp.analyzeSong(l, r, mixDocSr, mixDocIsStereo, title)
                        }
                        _uiState.update {
                            it.copy(
                                mixDoctorBusy = false,
                                mixDoctorProgressLabel = null,
                                mixDoctorReport = report,
                                statusMessage = "Re-Scan score: ${report.healthScore}/100"
                            )
                        }
                    } catch (_: Throwable) {
                        _uiState.update { it.copy(mixDoctorBusy = false, mixDoctorProgressLabel = null, statusMessage = "Re-Scan failed") }
                    }
                }
            } else {
                _uiState.update { it.copy(statusMessage = "Load or split a song before Re-Scan") }
            }
            return
        }

        val oldScore = rawSnapshot.mixDoctorReport?.healthScore
        val origId = mixDocOrigTrackId
        val vocId = mixDocVocalTrackId
        val beatId = mixDocBeatTrackId
        val measureState = if (rawSnapshot.mixDoctorSplitLoaded && origId != null && vocId != null && beatId != null) {
            rawSnapshot.copy(
                tracks = rawSnapshot.tracks.map { tr ->
                    when (tr.id) {
                        origId -> tr.copy(muted = true)
                        vocId, beatId -> tr.copy(muted = false)
                        else -> tr
                    }
                }
            )
        } else rawSnapshot

        viewModelScope.launch {
            _uiState.update { it.copy(mixDoctorBusy = true, mixDoctorProgressLabel = "Re-scanning updated mix...") }
            try {
                val (left, right, sr) = withContext(Dispatchers.Default) {
                    engine.renderStereoPcmAtRate(measureState, 44100)
                }
                if (left.isEmpty()) {
                    _uiState.update { it.copy(mixDoctorBusy = false, mixDoctorProgressLabel = null, statusMessage = "No audio to re-scan") }
                    return@launch
                }
                val maxLen = minOf(left.size, sr * 60)
                val lCap = if (left.size > maxLen) left.copyOf(maxLen) else left
                val rCap = if (right.size > maxLen) right.copyOf(maxLen) else right
                var sideEnergy = 0.0
                var midEnergy = 0.0
                val stride = (lCap.size / 4096).coerceAtLeast(1)
                var idx = 0
                while (idx < lCap.size) {
                    val m = 0.5 * (lCap[idx] + rCap[idx])
                    val s = 0.5 * (lCap[idx] - rCap[idx])
                    midEnergy += m * m
                    sideEnergy += s * s
                    idx += stride
                }
                val trulyStereo = sideEnergy > midEnergy * 0.0025
                val title = rawSnapshot.mixDoctorSourceName ?: rawSnapshot.currentProjectName.ifBlank { "Current Mix" }
                val report = withContext(Dispatchers.Default) {
                    MixDoctorDsp.analyzeSong(lCap, rCap, sr, trulyStereo, title)
                }
                val deltaText = if (oldScore != null) {
                    val d = report.healthScore - oldScore
                    " ($oldScore → ${report.healthScore}, ${if (d >= 0) "+$d" else "$d"})"
                } else ""
                _uiState.update {
                    it.copy(
                        mixDoctorBusy = false,
                        mixDoctorProgressLabel = null,
                        mixDoctorReport = report,
                        statusMessage = "Re-Scan complete$deltaText"
                    )
                }
            } catch (_: Throwable) {
                _uiState.update {
                    it.copy(
                        mixDoctorBusy = false,
                        mixDoctorProgressLabel = null,
                        statusMessage = "Re-Scan skipped due to low memory"
                    )
                }
            }
        }
    }

    fun analyzeReferenceForMixDoctor(context: Context, uri: Uri) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    mixDoctorBusy = true,
                    mixDoctorProgressLabel = "Analyzing reference song..."
                )
            }
            try {
                val displayName = withContext(Dispatchers.IO) {
                    (queryDisplayName(context, uri) ?: "Reference").substringBeforeLast(".")
                }
                val stereo = withContext(Dispatchers.IO) {
                    WavCodec.decodeUriToStereoPcm(context, uri, maxSeconds = 60)
                }
                if (stereo == null || stereo.left.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            mixDoctorBusy = false,
                            mixDoctorProgressLabel = null,
                            statusMessage = "Could not decode reference song"
                        )
                    }
                    return@launch
                }
                // Extract lightweight ReferenceProfile and let stereo PCM be GC'd immediately
                val refProfile = withContext(Dispatchers.Default) {
                    val rep = MixDoctorDsp.analyzeSong(
                        left = stereo.left,
                        right = stereo.right,
                        sampleRate = stereo.sampleRate,
                        isStereo = stereo.isStereo,
                        songName = displayName
                    )
                    MixDoctorDsp.toReferenceProfile(rep)
                }
                _uiState.update {
                    it.copy(
                        mixDoctorBusy = false,
                        mixDoctorProgressLabel = null,
                        mixDoctorReference = refProfile,
                        statusMessage = "Reference loaded: ${displayName.take(18)} (${"%.1f".format(refProfile.approxLufs)} LUFS)"
                    )
                }
            } catch (_: Throwable) {
                _uiState.update {
                    it.copy(
                        mixDoctorBusy = false,
                        mixDoctorProgressLabel = null,
                        statusMessage = "Could not load reference (low memory or format)"
                    )
                }
            }
        }
    }

    fun matchMixDoctorReference() {
        val stNow = _uiState.value
        val cur = stNow.mixDoctorReport ?: run {
            _uiState.update { it.copy(statusMessage = "Scan a song first to match reference") }
            return
        }
        val ref = stNow.mixDoctorReference ?: run {
            _uiState.update { it.copy(statusMessage = "Pick a reference song first") }
            return
        }
        pushState(recordUndo = true) { st ->
            val matched = MixDoctorDsp.computeReferenceMatchMaster(cur, ref, st.master)
            st.copy(
                master = matched,
                statusMessage = "Matched Master to ${ref.name.take(16)} (tap Re-Scan)"
            )
        }
    }

    fun clearMixDoctorReference() {
        _uiState.update { it.copy(mixDoctorReference = null, statusMessage = "Reference cleared") }
    }

    /**
     * Ensures there is playable audio inside the single shared AudioEngine before Mix Doctor preview.
     * If the user imported an external song and has not split yet, creates a temporary mono preview track.
     */
    private fun ensureMixDoctorPreviewLoaded(): Boolean {
        val st = _uiState.value
        if (st.mixDoctorSplitLoaded || !mixDocFromExternalFile) {
            return st.tracks.any { it.clips.isNotEmpty() }
        }
        if (mixDocPreviewTrackId != null && st.tracks.any { it.id == mixDocPreviewTrackId }) {
            return true
        }
        val left = mixDocLeft ?: return false
        val right = mixDocRight ?: return false
        if (left.isEmpty()) return false
        val n = minOf(left.size, right.size)
        val mono = FloatArray(n) { i -> (0.5f * (left[i] + right[i])).coerceIn(-1f, 1f) }
        val peaks = WavCodec.computePeaks(mono, 140)
        val dur = n.toDouble() / mixDocSr.coerceAtLeast(8000).toDouble()
        val name = (st.mixDoctorSourceName ?: "Preview").take(14)
        val clip = AudioClip(
            name = "$name Preview",
            startSec = 0.0,
            durationSec = dur,
            samples = mono,
            sampleRate = mixDocSr,
            peaks = peaks,
            colorHex = 0xFF64748BL
        )
        val previewTrack = StudioTrack(
            name = "Orig (Preview)",
            colorHex = 0xFF64748BL,
            volume = 0.85f,
            muted = false,
            routing = RoutingBus.MST,
            role = TrackRole.AUTO,
            clips = listOf(clip)
        )
        mixDocPreviewTrackId = previewTrack.id
        pushState(recordUndo = false) { prev ->
            // Mute other unrelated tracks only if previewing an imported file, never deleting them
            val mutedOthers = prev.tracks.map { it.copy(muted = true) }
            prev.copy(
                tracks = mutedOthers + previewTrack,
                loopStartSec = 0.0,
                loopEndSec = dur.coerceAtLeast(4.0),
                playheadSec = 0.0
            )
        }
        return true
    }

    fun toggleMixDoctorPreview() {
        if (_uiState.value.isPlaying) {
            togglePlay()
            return
        }
        val ready = ensureMixDoctorPreviewLoaded()
        if (!ready) {
            _uiState.update { it.copy(statusMessage = "Import or scan a song to preview") }
            return
        }
        togglePlay()
    }

    fun seekMixDoctorPreview(sec: Double) {
        val clamped = sec.coerceAtLeast(0.0)
        engine.seekTo(clamped)
        pushState { it.copy(playheadSec = clamped) }
    }

    fun seekAndPlayMixDoctor(sec: Double) {
        val clamped = sec.coerceAtLeast(0.0)
        val ready = ensureMixDoctorPreviewLoaded()
        if (!ready) return
        engine.seekTo(clamped)
        countInJob?.cancel()
        pushState { it.copy(playheadSec = clamped, isPlaying = true, isRecording = false, countInBeatsRemaining = 0) }
    }

    fun separateMixDoctorToTimeline() {
        val left = mixDocLeft
        val right = mixDocRight
        if (left == null || right == null || left.isEmpty()) {
            _uiState.update { it.copy(statusMessage = "Load or analyze a song first") }
            return
        }
        val stNow = _uiState.value
        val settings = stNow.mixDoctorSplitSettings
        val sr = mixDocSr
        val isStereo = mixDocIsStereo
        val songName = (stNow.mixDoctorSourceName ?: "Song").take(14)

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    mixDoctorBusy = true,
                    mixDoctorProgressLabel = if (isStereo) "Separating Vocal & Beat (Mid/Side)..." else "Separating Vocal & Beat (Bandpass)..."
                )
            }
            try {
                val split = withContext(Dispatchers.Default) {
                    MixDoctorDsp.splitVocalAndBeat(left, right, sr, isStereo, settings)
                }
                val origMono = withContext(Dispatchers.Default) {
                    FloatArray(minOf(left.size, right.size)) { i -> (0.5f * (left[i] + right[i])).coerceIn(-1f, 1f) }
                }
                val bpmDetected = withContext(Dispatchers.Default) {
                    SmartStudioDsp.detectBpm(split.beat, sr)
                }
                val vocPeaks = withContext(Dispatchers.Default) { WavCodec.computePeaks(split.vocal, 160) }
                val beatPeaks = withContext(Dispatchers.Default) { WavCodec.computePeaks(split.beat, 160) }
                val origPeaks = withContext(Dispatchers.Default) { WavCodec.computePeaks(origMono, 160) }

                val vocClip = AudioClip(
                    name = "$songName Vocal",
                    startSec = 0.0,
                    durationSec = split.durationSec,
                    samples = split.vocal,
                    sampleRate = sr,
                    peaks = vocPeaks,
                    colorHex = 0xFFF57518L
                )
                val beatClip = AudioClip(
                    name = "$songName Beat",
                    startSec = 0.0,
                    durationSec = split.durationSec,
                    samples = split.beat,
                    sampleRate = sr,
                    peaks = beatPeaks,
                    colorHex = 0xFF0E7490L
                )
                val origClip = AudioClip(
                    name = "$songName Orig",
                    startSec = 0.0,
                    durationSec = split.durationSec,
                    samples = origMono,
                    sampleRate = sr,
                    peaks = origPeaks,
                    colorHex = 0xFF64748BL
                )

                // Replace previous Mix Doctor split & preview tracks so Timeline stays tidy
                val prevIds = setOfNotNull(mixDocPreviewTrackId, mixDocOrigTrackId, mixDocVocalTrackId, mixDocBeatTrackId)
                val origTrack = StudioTrack(
                    name = "Orig (A/B)",
                    colorHex = 0xFF64748BL,
                    volume = 0.85f,
                    muted = true, // muted initially so Vocal + Beat play
                    routing = RoutingBus.MST,
                    role = TrackRole.AUTO,
                    clips = listOf(origClip)
                )
                val vocTrack = StudioTrack(
                    name = "Vocal (Split)",
                    colorHex = 0xFFF57518L,
                    volume = 0.90f,
                    routing = RoutingBus.VOC,
                    role = TrackRole.LEAD_VOCAL,
                    clips = listOf(vocClip),
                    fx = TrackFxChain(
                        tuneEq = TuneEqParams(enabled = true, lowCutHz = 115f, warmthDb = 0.5f, presenceDb = 1.8f, airDb = 1.5f),
                        deEsser = DeEsserParams(enabled = true, freqHz = 6500f, thresholdDb = -22f, reduction = 0.45f)
                    )
                )
                val beatTrack = StudioTrack(
                    name = "Beat (Split)",
                    colorHex = 0xFF0E7490L,
                    volume = 0.78f,
                    routing = RoutingBus.BEAT,
                    role = TrackRole.INSTRUMENT,
                    clips = listOf(beatClip),
                    fx = TrackFxChain(
                        peq2 = Peq2Params(
                            enabled = true,
                            bands = listOf(
                                EqBand(55f, 0.8f, 0.8f, FilterType.LOW_SHELF),
                                EqBand(120f, 0.4f, 1.2f, FilterType.PEAK),
                                EqBand(300f, -1.2f, 1.4f, FilterType.PEAK),
                                EqBand(1000f, -0.5f, 1.3f, FilterType.PEAK),
                                EqBand(2400f, -2.0f, 1.6f, FilterType.PEAK),
                                EqBand(6000f, 0.0f, 1.3f, FilterType.PEAK),
                                EqBand(12000f, 0.4f, 0.8f, FilterType.HIGH_SHELF)
                            )
                        )
                    )
                )

                mixDocPreviewTrackId = null
                mixDocOrigTrackId = origTrack.id
                mixDocVocalTrackId = vocTrack.id
                mixDocBeatTrackId = beatTrack.id

                pushState(recordUndo = true) { st ->
                    val kept = st.tracks.filterNot { it.id in prevIds }
                    val merged = kept + origTrack + vocTrack + beatTrack
                    st.copy(
                        bpm = bpmDetected ?: st.bpm,
                        tracks = merged,
                        selectedTrackId = vocTrack.id,
                        selectedClipId = vocClip.id,
                        loopStartSec = 0.0,
                        loopEndSec = split.durationSec.coerceAtLeast(4.0),
                        playheadSec = 0.0,
                        mixDoctorBusy = false,
                        mixDoctorProgressLabel = null,
                        mixDoctorSplitLoaded = true,
                        mixDoctorCompareOriginal = false,
                        statusMessage = "Split ready: Vocal + Beat loaded (tap A/B to compare)"
                    )
                }
            } catch (_: Throwable) {
                _uiState.update {
                    it.copy(
                        mixDoctorBusy = false,
                        mixDoctorProgressLabel = null,
                        statusMessage = "Could not split stems (low memory)"
                    )
                }
            }
        }
    }

    fun toggleMixDoctorAbCompare() {
        val origId = mixDocOrigTrackId
        val vocId = mixDocVocalTrackId
        val beatId = mixDocBeatTrackId
        if (origId == null || vocId == null || beatId == null) {
            _uiState.update { it.copy(statusMessage = "Split Vocal & Beat first to compare A/B") }
            return
        }
        pushState { st ->
            val nextCompareOrig = !st.mixDoctorCompareOriginal
            val updatedTracks = st.tracks.map { tr ->
                when (tr.id) {
                    origId -> tr.copy(muted = !nextCompareOrig)
                    vocId, beatId -> tr.copy(muted = nextCompareOrig)
                    else -> tr
                }
            }
            st.copy(
                tracks = updatedTracks,
                mixDoctorCompareOriginal = nextCompareOrig,
                statusMessage = if (nextCompareOrig) "A/B: Playing ORIGINAL" else "A/B: Playing SPLIT & FIXED"
            )
        }
    }

    private fun applySingleFixToState(
        masterIn: MasterParams,
        tracksIn: List<StudioTrack>,
        reportLufs: Float,
        selectedTrackId: String,
        action: MixFixAction,
        vocId: String?,
        beatId: String?
    ): Pair<MasterParams, List<StudioTrack>> {
        val targetVoc = tracksIn.find { it.id == vocId }
            ?: tracksIn.find { it.role == TrackRole.LEAD_VOCAL || it.id == selectedTrackId }
            ?: tracksIn.firstOrNull()
        val targetBeat = tracksIn.find { it.id == beatId }
            ?: tracksIn.find { it.role == TrackRole.INSTRUMENT }

        var nextMaster = masterIn
        var nextTracks = tracksIn

        when (action) {
            MixFixAction.AUTO_GAIN_LIMIT -> {
                nextMaster = masterIn.copy(
                    gain = (masterIn.gain * 0.86f).coerceIn(0.45f, 1.0f),
                    limiterCeilingDb = -0.8f,
                    limiterThresholdDb = -3.0f
                )
            }
            MixFixAction.NORMALIZE_LOUDNESS -> {
                val desiredGain = when {
                    reportLufs < -19f -> (masterIn.gain * 1.24f).coerceIn(0.6f, 1.22f)
                    reportLufs > -8f -> (masterIn.gain * 0.82f).coerceIn(0.45f, 1.05f)
                    else -> masterIn.gain
                }
                nextMaster = masterIn.copy(
                    gain = desiredGain,
                    limiterCeilingDb = -0.3f,
                    limiterThresholdDb = if (reportLufs > -8f) -1.8f else -4.0f
                )
            }
            MixFixAction.TRIM_SILENCE_FADE -> {
                val ids = setOfNotNull(vocId, beatId, targetVoc?.id)
                nextTracks = tracksIn.map { tr ->
                    if (tr.id in ids || ids.isEmpty()) {
                        tr.copy(
                            clips = tr.clips.map { c ->
                                c.copy(fadeInSec = maxOf(c.fadeInSec, 0.04f), fadeOutSec = maxOf(c.fadeOutSec, 0.12f))
                            }
                        )
                    } else tr
                }
            }
            MixFixAction.CUT_MUD_EQ -> {
                nextTracks = tracksIn.map { tr ->
                    if (tr.id == targetVoc?.id || tr.id == targetBeat?.id) {
                        val bands = tr.fx.peq2.bands.map { b ->
                            if (b.freqHz in 220f..400f) b.copy(gainDb = -2.8f) else b
                        }
                        tr.copy(fx = tr.fx.copy(peq2 = tr.fx.peq2.copy(enabled = true, bands = bands)))
                    } else tr
                }
                nextMaster = masterIn.copy(eqLowMidDb = (masterIn.eqLowMidDb - 1.5f).coerceIn(-6f, 6f))
            }
            MixFixAction.FIX_SUB_RUMBLE -> {
                nextTracks = tracksIn.map { tr ->
                    if (tr.id == targetVoc?.id) {
                        tr.copy(fx = tr.fx.copy(tuneEq = tr.fx.tuneEq.copy(enabled = true, lowCutHz = 125f)))
                    } else tr
                }
                nextMaster = masterIn.copy(eqLowDb = (masterIn.eqLowDb - 1.2f).coerceIn(-6f, 6f))
            }
            MixFixAction.TAME_HARSH_DEESS -> {
                nextTracks = tracksIn.map { tr ->
                    if (tr.id == targetVoc?.id) {
                        tr.copy(fx = tr.fx.copy(deEsser = tr.fx.deEsser.copy(enabled = true, freqHz = 6400f, thresholdDb = -25f, reduction = 0.65f)))
                    } else tr
                }
                nextMaster = masterIn.copy(eqHighDb = (masterIn.eqHighDb - 1.0f).coerceIn(-6f, 6f))
            }
            MixFixAction.OPEN_VOCAL_AIR -> {
                nextTracks = tracksIn.map { tr ->
                    if (tr.id == targetVoc?.id) {
                        tr.copy(
                            fx = tr.fx.copy(
                                tuneEq = tr.fx.tuneEq.copy(enabled = true, presenceDb = 2.8f, airDb = 2.5f),
                                vocalEnhancer = tr.fx.vocalEnhancer.copy(enabled = true, clarity = 0.62f, air = 0.60f, mix = 0.58f)
                            )
                        )
                    } else tr
                }
                nextMaster = masterIn.copy(eqHighMidDb = (masterIn.eqHighMidDb + 1.0f).coerceIn(-6f, 6f))
            }
            MixFixAction.FIX_STEREO_WIDTH -> {
                nextMaster = masterIn.copy(stereoWidth = 0.85f)
            }
            MixFixAction.COMPRESS_DYNAMICS -> {
                nextTracks = tracksIn.map { tr ->
                    if (tr.id == targetVoc?.id) {
                        tr.copy(
                            fx = tr.fx.copy(
                                compressor = tr.fx.compressor.copy(enabled = true, thresholdDb = -18f, ratio = 3.2f, attackMs = 6f, releaseMs = 110f, makeupDb = 2.0f)
                            )
                        )
                    } else tr
                }
            }
            MixFixAction.NONE -> Unit
        }
        return nextMaster to nextTracks
    }

    fun applyMixDoctorFix(issue: MixIssue) {
        val vocId = mixDocVocalTrackId
        val beatId = mixDocBeatTrackId
        pushState(recordUndo = true) { st ->
            val reportLufs = st.mixDoctorReport?.approxLufs ?: -14f
            val (nextMaster, nextTracks) = applySingleFixToState(
                masterIn = st.master,
                tracksIn = st.tracks,
                reportLufs = reportLufs,
                selectedTrackId = st.selectedTrackId,
                action = issue.fixAction,
                vocId = vocId,
                beatId = beatId
            )
            val updatedReport = st.mixDoctorReport?.let { rep ->
                rep.copy(
                    issues = rep.issues.map { it2 -> if (it2.id == issue.id) it2.copy(fixed = true) else it2 },
                    healthScore = (rep.healthScore + 6).coerceAtMost(99)
                )
            }
            st.copy(
                master = nextMaster,
                tracks = nextTracks,
                mixDoctorReport = updatedReport,
                statusMessage = "Applied fix: ${issue.title}"
            )
        }
    }

    fun applyAllMixDoctorFixes() {
        val repNow = _uiState.value.mixDoctorReport ?: return
        val pending = repNow.issues.filter { !it.fixed && it.fixAction != MixFixAction.NONE }
        if (pending.isEmpty()) {
            _uiState.update { it.copy(statusMessage = "All safe fixes already applied") }
            return
        }
        val vocId = mixDocVocalTrackId
        val beatId = mixDocBeatTrackId
        pushState(recordUndo = true) { st ->
            var curMaster = st.master
            var curTracks = st.tracks
            // Apply loudness first and clipping ceiling guard last so limiter stays protective
            val ordered = pending.sortedBy { if (it.fixAction == MixFixAction.AUTO_GAIN_LIMIT) 1 else 0 }
            val fixedIds = mutableSetOf<String>()
            for (issue in ordered) {
                val (m, t) = applySingleFixToState(
                    masterIn = curMaster,
                    tracksIn = curTracks,
                    reportLufs = repNow.approxLufs,
                    selectedTrackId = st.selectedTrackId,
                    action = issue.fixAction,
                    vocId = vocId,
                    beatId = beatId
                )
                curMaster = m
                curTracks = t
                fixedIds += issue.id
            }
            val updatedReport = st.mixDoctorReport?.let { rep ->
                rep.copy(
                    issues = rep.issues.map { if (it.id in fixedIds) it.copy(fixed = true) else it },
                    healthScore = (rep.healthScore + fixedIds.size * 6).coerceAtMost(99)
                )
            }
            st.copy(
                master = curMaster,
                tracks = curTracks,
                mixDoctorReport = updatedReport,
                statusMessage = "Applied ${fixedIds.size} fixes — tap Re-Scan to verify"
            )
        }
    }

    fun openFxFromMixDoctor(fxType: FxType, preferVocalTrack: Boolean) {
        val st = _uiState.value
        val targetId = if (preferVocalTrack) {
            mixDocVocalTrackId ?: st.tracks.find { it.role == TrackRole.LEAD_VOCAL }?.id ?: st.selectedTrackId
        } else {
            mixDocBeatTrackId ?: st.tracks.find { it.role == TrackRole.INSTRUMENT }?.id ?: st.selectedTrackId
        }
        _uiState.update {
            it.copy(
                showMixDoctor = false,
                selectedTrackId = targetId.ifBlank { it.selectedTrackId },
                selectedFx = fxType,
                activeTab = StudioTab.FX
            )
        }
    }

    fun openTimelineFromMixDoctor(seekSec: Double? = null) {
        if (seekSec != null) {
            engine.seekTo(seekSec.coerceAtLeast(0.0))
        }
        _uiState.update {
            it.copy(
                showMixDoctor = false,
                playheadSec = seekSec?.coerceAtLeast(0.0) ?: it.playheadSec,
                activeTab = StudioTab.ARRANGE
            )
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    } catch (_: Throwable) { null }
}
