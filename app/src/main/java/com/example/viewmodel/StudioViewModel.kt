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
    private var autoSaveJob: Job? = null
    private var appContext: Context? = null
    private var didRestoreInitial = false
    @Volatile
    private var appInBackground = false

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
                val anyMonitor = s.tracks.any { it.monitor }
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
            ProjectStorage.saveProject(ctx, snapshot)
            val list = ProjectStorage.listProjects(ctx)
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
        val snapshot = _uiState.value
        viewModelScope.launch(Dispatchers.IO) {
            ProjectStorage.saveProject(ctx, snapshot)
            val list = ProjectStorage.listProjects(ctx)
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
                if (loaded != null) {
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
        val ctx = context.applicationContext
        appContext = ctx
        viewModelScope.launch {
            withContext(Dispatchers.IO) { ProjectStorage.saveProject(ctx, _uiState.value) }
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

    fun createNewProjectWithTemplate(name: String, bpm: Int) {
        autoSaveNow()
        countInJob?.cancel()
        undoStack.clear()
        redoStack.clear()
        engine.seekTo(0.0)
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
        engine.stop()
        _uiState.update { it.copy(hasMicPermission = true) }
        engine.start(true, _uiState.value.audioSettings)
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
        it.copy(activeTab = StudioTab.TUNE_PRO, tuneEditorMode = editorMode)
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
        if (fx == FxType.GRAND_TUNE) it.copy(selectedFx = fx, activeTab = StudioTab.TUNE_PRO)
        else it.copy(selectedFx = fx, fxPanelMode = FxRackPanel.INSERT_FX, activeTab = StudioTab.FX)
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
    fun toggleMonitor() = pushState { it.copy(isMonitoring = !it.isMonitoring) }
    fun toggleAutoLoop() = pushState { st ->
        val next = !st.loopEnabled
        st.copy(
            loopEnabled = next,
            audioSettings = st.audioSettings.copy(autoLoop = next),
            statusMessage = if (next) "Loop ON" else "Loop OFF"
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
                    st.tracks.map { tr -> if (tr.id == targetId) tr.copy(clips = tr.clips + clip) else tr }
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
            engine.stop()
            engine.start(_uiState.value.hasMicPermission, nextSettings)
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

    fun autoDetectVocalKey() {
        val snapshot = _uiState.value.tracks
        val preferredId = _uiState.value.selectedTrackId
        viewModelScope.launch {
            _uiState.update { it.copy(statusMessage = "Analyzing recorded vocal key...") }
            val (root, scale) = withContext(Dispatchers.Default) {
                SmartStudioDsp.detectKeyAndScale(snapshot, preferredTrackId = preferredId)
            }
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
                    statusMessage = "Detected Key: $noteName ${scale.label} (locked)"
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
            pushState(recordUndo = true) { st ->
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
                        tracks = st.tracks + newTrack,
                        selectedTrackId = newTrack.id,
                        selectedClipId = clip.id,
                        statusMessage = "Imported ${clip.name} • Detected: ${detectedRole.label}"
                    )
                } else {
                    val targetId = existingTarget.id
                    st.copy(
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
                        statusMessage = "Imported ${clip.name} • Detected: ${detectedRole.label}"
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

    private fun queryDisplayName(context: Context, uri: Uri): String? = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    } catch (_: Throwable) { null }
}
