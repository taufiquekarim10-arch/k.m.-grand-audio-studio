package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class StudioViewModel : ViewModel() {
    private val engine = AudioEngine()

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
        // High-refresh UI telemetry ticker (~30fps for smooth LED meters & playhead)
        viewModelScope.launch {
            while (true) {
                delay(33)
                val s = _uiState.value
                val meters = engine.getMeters()
                val playhead = if (s.isPlaying || s.isRecording) engine.getPlayheadSec() else s.playheadSec
                _uiState.update { it.copy(meters = meters, playheadSec = playhead) }
            }
        }
    }

    private fun pushState(transform: (StudioUiState) -> StudioUiState) {
        _uiState.update { prev ->
            val next = transform(prev)
            engine.syncState(next)
            next
        }
    }

    fun startEngine(hasMicPermission: Boolean) {
        _uiState.update { it.copy(hasMicPermission = hasMicPermission) }
        engine.start(hasMicPermission)
    }

    fun restartEngineWithMicPermission() {
        engine.stop()
        _uiState.update { it.copy(hasMicPermission = true) }
        engine.start(true)
    }

    override fun onCleared() {
        engine.stop()
        super.onCleared()
    }

    // --- Navigation & Selection ---
    fun selectTab(tab: StudioTab) = pushState { it.copy(activeTab = tab) }
    fun selectTrack(trackId: String) = pushState { it.copy(selectedTrackId = trackId) }
    fun openTrackFx(trackId: String) = pushState {
        it.copy(selectedTrackId = trackId, activeTab = StudioTab.FX, fxPanelMode = FxRackPanel.INSERT_FX)
    }
    fun selectClip(clipId: String?) = pushState { it.copy(selectedClipId = clipId) }
    fun selectFx(fx: FxType) = pushState { it.copy(selectedFx = fx, fxPanelMode = FxRackPanel.INSERT_FX) }
    fun selectFxCategory(cat: FxCategory) = pushState { it.copy(selectedFxCategory = cat) }
    fun setFxPanelMode(mode: FxRackPanel) = pushState { it.copy(fxPanelMode = mode) }
    fun clearStatus() = _uiState.update { it.copy(statusMessage = null) }

    // --- Transport ---
    fun togglePlay() = pushState { it.copy(isPlaying = !it.isPlaying, isRecording = if (it.isPlaying) false else it.isRecording) }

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

    fun toggleRecord() {
        val current = _uiState.value
        if (!current.hasMicPermission) {
            _uiState.update { it.copy(statusMessage = "Grant microphone access to record vocals.") }
            return
        }
        if (current.isRecording) {
            val clip = engine.consumeRecordedClip()
            val targetId = current.tracks.firstOrNull { it.armed }?.id ?: current.selectedTrackId
            pushState { st ->
                val updatedTracks = if (clip != null) {
                    st.tracks.map { tr ->
                        if (tr.id == targetId) tr.copy(clips = tr.clips + clip) else tr
                    }
                } else st.tracks
                st.copy(
                    isRecording = false,
                    isPlaying = false,
                    tracks = updatedTracks,
                    selectedClipId = clip?.id ?: st.selectedClipId,
                    statusMessage = if (clip != null) "Recorded ${String.format("%.1f", clip.durationSec)}s take" else "Take too short"
                )
            }
        } else {
            pushState { it.copy(isRecording = true, isPlaying = true) }
        }
    }

    // --- Tracks & Mixer ---
    fun addTrack() = pushState { st ->
        val idx = st.tracks.size
        val newTrack = StudioTrack(
            name = "Track ${idx + 1}",
            colorHex = TRACK_PALETTE[idx % TRACK_PALETTE.size],
            volume = 0.80f,
            routing = RoutingBus.MST
        )
        st.copy(tracks = st.tracks + newTrack, selectedTrackId = newTrack.id)
    }

    fun updateTrack(trackId: String, transform: (StudioTrack) -> StudioTrack) = pushState { st ->
        st.copy(tracks = st.tracks.map { if (it.id == trackId) transform(it) else it })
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

    fun toggleFxEnabled(type: FxType) = updateSelectedTrackFx { fx ->
        when (type) {
            FxType.GRAND_TUNE -> fx.copy(grandTune = fx.grandTune.copy(enabled = !fx.grandTune.enabled))
            FxType.VOCAL_HARMONIZER -> fx.copy(harmonizer = fx.harmonizer.copy(enabled = !fx.harmonizer.enabled))
            FxType.TUNE_EQ -> fx.copy(tuneEq = fx.tuneEq.copy(enabled = !fx.tuneEq.enabled))
            FxType.VOCAL_ENHANCER -> fx.copy(vocalEnhancer = fx.vocalEnhancer.copy(enabled = !fx.vocalEnhancer.enabled))
            FxType.DE_ESSER -> fx.copy(deEsser = fx.deEsser.copy(enabled = !fx.deEsser.enabled))
            FxType.VOCAL_LEVELER -> fx.copy(vocalLeveler = fx.vocalLeveler.copy(enabled = !fx.vocalLeveler.enabled))
            FxType.PEQ_2 -> fx.copy(peq2 = fx.peq2.copy(enabled = !fx.peq2.enabled))
            FxType.EQ_4BAND -> fx.copy(eq4Band = fx.eq4Band.copy(enabled = !fx.eq4Band.enabled))
            FxType.DYNAMIC_EQ -> fx.copy(dynamicEq = fx.dynamicEq.copy(enabled = !fx.dynamicEq.enabled))
            FxType.COMPRESSOR -> fx.copy(compressor = fx.compressor.copy(enabled = !fx.compressor.enabled))
            FxType.MULTIBAND_COMP -> fx.copy(multibandComp = fx.multibandComp.copy(enabled = !fx.multibandComp.enabled))
            FxType.ONE_KNOB_PUNCHY -> fx.copy(oneKnobPunchy = fx.oneKnobPunchy.copy(enabled = !fx.oneKnobPunchy.enabled))
            FxType.LIMITER -> fx.copy(limiter = fx.limiter.copy(enabled = !fx.limiter.enabled))
            FxType.DENOISER -> fx.copy(denoiser = fx.denoiser.copy(enabled = !fx.denoiser.enabled))
            FxType.DE_REVERB -> fx.copy(deReverb = fx.deReverb.copy(enabled = !fx.deReverb.enabled))
            FxType.CHORUS -> fx.copy(chorus = fx.chorus.copy(enabled = !fx.chorus.enabled))
            FxType.CHORUS_ENSEMBLE -> fx.copy(chorusEnsemble = fx.chorusEnsemble.copy(enabled = !fx.chorusEnsemble.enabled))
            FxType.FLANGER -> fx.copy(flanger = fx.flanger.copy(enabled = !fx.flanger.enabled))
            FxType.PHASER -> fx.copy(phaser = fx.phaser.copy(enabled = !fx.phaser.enabled))
            FxType.STEREO_REVERB -> fx.copy(stereoReverb = fx.stereoReverb.copy(enabled = !fx.stereoReverb.enabled))
            FxType.SATURATOR -> fx.copy(saturator = fx.saturator.copy(enabled = !fx.saturator.enabled))
            FxType.TELEPHONE -> fx.copy(telephone = fx.telephone.copy(enabled = !fx.telephone.enabled))
            FxType.UNDERWATER -> fx.copy(underwater = fx.underwater.copy(enabled = !fx.underwater.enabled))
        }
    }

    fun updateSendReverb(transform: (StereoReverbParams) -> StereoReverbParams) = pushState {
        it.copy(sendReverb = transform(it.sendReverb))
    }

    fun updateSendDelay(transform: (PingPongDelayParams) -> PingPongDelayParams) = pushState {
        it.copy(sendDelay = transform(it.sendDelay))
    }

    fun updateMaster(transform: (MasterParams) -> MasterParams) = pushState {
        it.copy(master = transform(it.master))
    }

    // --- Timeline Editing ---
    fun zoomIn() = pushState { it.copy(timelineZoomPxPerSec = (it.timelineZoomPxPerSec * 1.25f).coerceAtMost(180f)) }
    fun zoomOut() = pushState { it.copy(timelineZoomPxPerSec = (it.timelineZoomPxPerSec / 1.25f).coerceAtLeast(24f)) }

    fun moveClip(clipId: String, deltaSec: Double) = pushState { st ->
        st.copy(tracks = st.tracks.map { tr ->
            tr.copy(clips = tr.clips.map { clip ->
                if (clip.id == clipId) clip.copy(startSec = (clip.startSec + deltaSec).coerceAtLeast(0.0)) else clip
            })
        })
    }

    fun splitSelectedClip() = pushState { st ->
        val clipId = st.selectedClipId ?: return@pushState st
        val cut = st.playheadSec
        var newSelected = clipId
        val updated = st.tracks.map { tr ->
            val target = tr.clips.find { it.id == clipId } ?: return@map tr
            val minPiece = 0.25
            val splitAt = if (cut > target.startSec + minPiece && cut < target.endSec - minPiece) {
                cut
            } else {
                target.startSec + target.durationSec * 0.5
            }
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

    fun duplicateSelectedClip() = pushState { st ->
        val clipId = st.selectedClipId ?: return@pushState st
        var dupId = clipId
        val updated = st.tracks.map { tr ->
            val target = tr.clips.find { it.id == clipId } ?: return@map tr
            val dup = target.copy(
                id = java.util.UUID.randomUUID().toString(),
                startSec = target.endSec
            )
            dupId = dup.id
            tr.copy(clips = tr.clips + dup)
        }
        st.copy(tracks = updated, selectedClipId = dupId, statusMessage = "Clip duplicated")
    }

    fun trimSelectedClipLeft() = pushState { st ->
        val clipId = st.selectedClipId ?: return@pushState st
        val delta = 0.5
        val updated = st.tracks.map { tr ->
            tr.copy(clips = tr.clips.map { clip ->
                if (clip.id == clipId && clip.durationSec > delta + 0.25) {
                    clip.copy(
                        startSec = clip.startSec + delta,
                        offsetSec = clip.offsetSec + delta,
                        durationSec = clip.durationSec - delta
                    )
                } else clip
            })
        }
        st.copy(tracks = updated)
    }

    fun trimSelectedClipRight() = pushState { st ->
        val clipId = st.selectedClipId ?: return@pushState st
        val delta = 0.5
        val updated = st.tracks.map { tr ->
            tr.copy(clips = tr.clips.map { clip ->
                if (clip.id == clipId && clip.durationSec > delta + 0.25) {
                    clip.copy(durationSec = clip.durationSec - delta)
                } else clip
            })
        }
        st.copy(tracks = updated)
    }

    fun deleteSelectedClip() = pushState { st ->
        val clipId = st.selectedClipId ?: return@pushState st
        val updated = st.tracks.map { tr -> tr.copy(clips = tr.clips.filterNot { it.id == clipId }) }
        st.copy(tracks = updated, selectedClipId = null, statusMessage = "Clip removed")
    }

    // --- SAF Audio Import & Master WAV Export ---
    fun importAudio(context: Context, uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(statusMessage = "Importing audio...") }
            val result = withContext(Dispatchers.IO) {
                val decoded = WavCodec.decodeUriToMonoPcm(context, uri)
                val name = queryDisplayName(context, uri) ?: "Imported Audio"
                decoded to name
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
            pushState { st ->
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
            _uiState.update { it.copy(isExporting = true, statusMessage = "Mastering WAV...") }
            val ok = withContext(Dispatchers.IO) {
                try {
                    val out = context.contentResolver.openOutputStream(uri) ?: return@withContext false
                    out.use { stream ->
                        engine.renderToWav(_uiState.value, stream)
                    }
                    true
                } catch (_: Throwable) {
                    false
                }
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
    } catch (_: Throwable) {
        null
    }
}
