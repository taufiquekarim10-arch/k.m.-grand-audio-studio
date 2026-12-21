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
import kotlin.math.round

class StudioViewModel : ViewModel() {
    private val engine = AudioEngine()
    private val undoStack = ArrayDeque<List<StudioTrack>>()
    private val redoStack = ArrayDeque<List<StudioTrack>>()
    private val grHistory = ArrayDeque<Float>()
    private var countInJob: Job? = null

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
        engine.attachContext(context)
        val (inputs, outputs) = SmartStudioDsp.queryAudioDevices(context)
        _uiState.update {
            it.copy(
                hasMicPermission = hasMicPermission,
                availableInputs = inputs,
                availableOutputs = outputs
            )
        }
        engine.start(hasMicPermission, _uiState.value.audioSettings)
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
    fun setTimelineTool(tool: TimelineTool) = pushState { it.copy(timelineTool = tool) }
    fun selectTrack(trackId: String) = pushState { it.copy(selectedTrackId = trackId) }
    fun openTrackFx(trackId: String) = pushState {
        it.copy(selectedTrackId = trackId, activeTab = StudioTab.FX, fxPanelMode = FxRackPanel.INSERT_FX)
    }
    fun openTunePro(editorMode: Boolean = false) = pushState {
        it.copy(activeTab = StudioTab.TUNE_PRO, tuneEditorMode = editorMode)
    }
    fun setTuneEditorMode(editorMode: Boolean) = pushState { it.copy(tuneEditorMode = editorMode) }
    fun movePitchBlock(blockId: String, deltaMidi: Int) = pushState { st ->
        st.copy(pitchBlocks = st.pitchBlocks.map { b ->
            if (b.id == blockId) b.copy(midiNote = (b.midiNote + deltaMidi).coerceIn(36, 72)) else b
        })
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
    fun toggleMetronome() = pushState { it.copy(metronomeEnabled = !it.metronomeEnabled) }
    fun toggleMonitor() = pushState { it.copy(isMonitoring = !it.isMonitoring) }
    fun toggleAutoLoop() = pushState { st ->
        val next = !st.audioSettings.autoLoop
        st.copy(
            audioSettings = st.audioSettings.copy(autoLoop = next),
            statusMessage = if (next) "Loop ON" else "Loop OFF"
        )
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
                        "Recorded ${String.format("%.1f", clip.durationSec)}s (comp -${current.audioSettings.latencyOffsetMs.toInt()}ms)"
                    } else "Take too short"
                )
            }
        } else {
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
        st.copy(
            tracks = balanced,
            statusMessage = "Auto Mix complete (levels, pan & vocal clarity balanced)"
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
        countInJob?.cancel()
        undoStack.clear()
        redoStack.clear()
        engine.seekTo(0.0)
        val fresh = StudioTrack(
            name = "Vocal 1",
            colorHex = TRACK_PALETTE[0],
            volume = 0.80f,
            armed = true,
            routing = RoutingBus.MST
        )
        pushState(recordUndo = false) { st ->
            st.copy(
                tracks = listOf(fresh),
                selectedTrackId = fresh.id,
                selectedClipId = null,
                playheadSec = 0.0,
                isPlaying = false,
                isRecording = false,
                countInBeatsRemaining = 0,
                statusMessage = "New project created"
            )
        }
    }

    fun deleteTrack(trackId: String) = pushState(recordUndo = true) { st ->
        if (st.tracks.size <= 1) {
            return@pushState st.copy(statusMessage = "At least 1 channel is required")
        }
        val target = st.tracks.find { it.id == trackId } ?: return@pushState st
        val remaining = st.tracks.filterNot { it.id == trackId }
        val nextSel = if (st.selectedTrackId == trackId) remaining.first().id else st.selectedTrackId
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

    fun updateSelectedTrackFx(transform: (TrackFxChain) -> TrackFxChain) = pushState { st ->
        st.copy(tracks = st.tracks.map { tr ->
            if (tr.id == st.selectedTrackId) tr.copy(fx = transform(tr.fx)) else tr
        })
    }

    fun toggleFxEnabled(type: FxType, trackId: String? = null) = pushState { st ->
        val target = trackId ?: st.selectedTrackId
        st.copy(tracks = st.tracks.map { tr ->
            if (tr.id != target) tr else tr.copy(fx = toggleInChain(tr.fx, type))
        })
    }

    private fun toggleInChain(fx: TrackFxChain, type: FxType): TrackFxChain = when (type) {
        FxType.GRAND_TUNE -> fx.copy(grandTune = fx.grandTune.copy(enabled = !fx.grandTune.enabled))
        FxType.VOCAL_HARMONIZER -> fx.copy(harmonizer = fx.harmonizer.copy(enabled = !fx.harmonizer.enabled))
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
    fun zoomIn() = pushState { it.copy(timelineZoomPxPerSec = (it.timelineZoomPxPerSec * 1.25f).coerceAtMost(180f)) }
    fun zoomOut() = pushState { it.copy(timelineZoomPxPerSec = (it.timelineZoomPxPerSec / 1.25f).coerceAtLeast(24f)) }

    fun moveClip(clipId: String, deltaSec: Double) = pushState { st ->
        val snap = st.audioSettings.snapToGrid
        val gridSec = (60.0 / st.bpm.coerceIn(50, 220)) * 0.25 // 16th-note gentle snap
        st.copy(tracks = st.tracks.map { tr ->
            tr.copy(clips = tr.clips.map { clip ->
                if (clip.id == clipId) {
                    val raw = (clip.startSec + deltaSec).coerceAtLeast(0.0)
                    val target = if (snap && kotlin.math.abs(deltaSec) > 0.04) round(raw / gridSec) * gridSec else raw
                    clip.copy(startSec = target.coerceAtLeast(0.0))
                } else clip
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
            val targetId = _uiState.value.selectedTrackId
            val color = _uiState.value.tracks.find { it.id == targetId }?.colorHex ?: TRACK_PALETTE[0]
            val clip = AudioClip(
                name = result.second.substringBeforeLast("."),
                startSec = _uiState.value.playheadSec,
                durationSec = pcm.size.toDouble() / sr.toDouble(),
                samples = pcm,
                sampleRate = sr,
                peaks = WavCodec.computePeaks(pcm, 128),
                colorHex = color
            )
            pushState(recordUndo = true) { st ->
                st.copy(
                    tracks = st.tracks.map { tr -> if (tr.id == targetId) tr.copy(clips = tr.clips + clip) else tr },
                    selectedClipId = clip.id,
                    statusMessage = "Imported ${clip.name}"
                )
            }
        }
    }

    fun exportMasterWav(context: Context, uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, statusMessage = "Rendering Master WAV...") }
            val ok = withContext(Dispatchers.IO) {
                try {
                    val out = context.contentResolver.openOutputStream(uri) ?: return@withContext false
                    out.use { stream -> engine.renderToWav(_uiState.value, stream) }
                    true
                } catch (_: Throwable) { false }
            }
            _uiState.update {
                it.copy(
                    isExporting = false,
                    statusMessage = if (ok) "Master WAV exported successfully" else "Export failed"
                )
            }
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    } catch (_: Throwable) { null }
}
