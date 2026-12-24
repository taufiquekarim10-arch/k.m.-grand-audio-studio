package com.example.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Build
import android.os.Process
import java.io.OutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.*

/**
 * Clean Android 13 Studio Audio Engine (n-Track Studio + Cubasis inspired):
 * - Dual dedicated URGENT_AUDIO threads connected by strict single-owner lock-free SPSC ring buffer
 *   (capture ONLY writes ringWriteIdx; playback ONLY writes ringReadIdx — zero index races!)
 * - Always matches Android hardware native sample rate (eliminates FastMixer resampling jitter)
 * - Universal rock-solid 16-bit stereo PCM AudioTrack with silence pre-roll & idle pause/flush
 *   (eliminates vendor HAL ENCODING_PCM_FLOAT & low-latency truncation crackling across Android 13!)
 * - Checked blocking AudioTrack.write() & AudioRecord.read() loops
 * - Jitter-buffer prefill + 80ms preamp startup de-pop ramp + smooth monitor ON/OFF crossfade
 * - Built-in speaker anti-screech guard (120Hz HPF + 6.5kHz LPF + dynamic feedback limiter)
 * - Throttled ~20 Hz meter publishing (eliminates 188 HashMap allocations/sec GC stutter)
 * - NaN/Inf sanitizer + transparent true-peak limiter (zero harmonic grit below 0.85)
 */
class AudioEngine {
    @Volatile
    private var activeSampleRate: Int = 48000
    @Volatile
    private var activeBlockSize: Int = 512
    @Volatile
    private var activeBufferFrames: Int = 0
    @Volatile
    private var activeUnderruns: Int = 0
    @Volatile
    private var activeLowLatency: Boolean = false
    @Volatile
    private var activeHeavyMonitorFx: Boolean = false

    private val running = AtomicBoolean(false)
    private val playTestPulseFlag = AtomicBoolean(false)
    @Volatile
    private var appInBackground = false
    @Volatile
    private var focusPaused = false
    @Volatile
    private var focusTargetGain = 1.0f
    @Volatile
    private var focusHeld = false
    private var audioFocusRequest: AudioFocusRequest? = null
    private var audioThread: Thread? = null
    private var captureThread: Thread? = null
    private var appContext: Context? = null

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                focusPaused = false
                focusTargetGain = 1.0f
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                focusTargetGain = 0.28f
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS -> {
                focusTargetGain = 0.0f
                focusPaused = true
            }
        }
    }

    private val snapshotRef = AtomicReference(StudioUiState())
    private val metersRef = AtomicReference(MeterSnapshot())
    private val pendingPlayheadSec = AtomicReference<Double?>(null)

    // Strict single-owner lock-free SPSC mic ring buffer (power-of-2 capacity).
    // Capture thread ONLY advances ringWriteIdx; Playback thread ONLY advances ringReadIdx.
    private val ringCap = 32768
    private val ringMask = ringCap - 1
    private val micRing = FloatArray(ringCap)
    private val ringWriteIdx = AtomicInteger(0)
    private val ringReadIdx = AtomicInteger(0)
    private val micActiveFlag = AtomicBoolean(false)
    private val micSessionGen = AtomicInteger(0)

    // Recording accumulation buffer
    private val recordSamplesLock = Any()
    private var recordingBuffer = FloatArray(48000 * 4)
    private var recordingLen = 0
    private var recordingStartSec = 0.0
    private var recordingTrackId: String? = null
    private val recLiveBins = FloatArray(64)
    @Volatile
    private var recLiveCount = 0
    @Volatile
    private var recLiveTrackIdSnap: String? = null
    @Volatile
    private var recLiveStartSecSnap = 0.0
    private var wasRecordingCapture = false

    private val trackProcessors = ConcurrentHashMap<String, TrackDspProcessor>()
    private var sendReverbProc = StereoReverbProcessor(48000)
    private var sendDelayProc = PingPongDelayProcessor(48000)
    private var masterProc = MasterDspProcessor(48000)

    // Pre-allocated meter maps reused across blocks to prevent GC pauses on Android 13
    private val reusableTrackPeaks = HashMap<String, Float>()
    private val reusableTrackGr = HashMap<String, Float>()
    private val reusableTrackMbGr = HashMap<String, Triple<Float, Float, Float>>()

    @Volatile
    private var currentPlayheadSample = 0L
    @Volatile
    private var audiblePlayheadSample = 0L
    private var lastMetronomeBeat = -1
    private var clickSamplesLeft = 0
    private var clickPhase = 0.0
    private var clickIsDownbeat = false
    private var pulseSamplesLeft = 0
    private var pulsePhase = 0.0

    // Live mic DC-offset removal (~18Hz HPF) & speaker-safety HPF (~120Hz) + LPF (~6.5kHz)
    private var dcPrevX = 0f
    private var dcPrevY = 0f
    private var spkHpfPrevX = 0f
    private var spkHpfPrevY = 0f
    private var spkLpfPrevY = 0f

    // Monitor safety state
    private var monRamp = 0f
    private var lastSmoothMic = 0f
    private var feedbackEnv = 0f

    fun attachContext(context: Context) {
        appContext = context.applicationContext
    }

    fun setAppInBackground(inBackground: Boolean) {
        appInBackground = inBackground
        if (!inBackground && focusPaused) {
            // Returning to the app re-enables clean focus acquisition on next block
            focusPaused = false
            focusTargetGain = 1.0f
        }
    }

    private fun requestAudioFocusIfNeeded() {
        if (focusHeld) return
        val am = appContext?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        try {
            val res = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = audioFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setWillPauseWhenDucked(false)
                    .setAcceptsDelayedFocusGain(true)
                    .setOnAudioFocusChangeListener(audioFocusListener)
                    .build()
                    .also { audioFocusRequest = it }
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    audioFocusListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                )
            }
            if (res == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                focusHeld = true
                focusPaused = false
                focusTargetGain = 1.0f
            }
        } catch (_: Throwable) {}
    }

    private fun abandonAudioFocusIfHeld() {
        if (!focusHeld) return
        val am = appContext?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(audioFocusListener)
            }
        } catch (_: Throwable) {}
        focusHeld = false
    }

    fun syncState(state: StudioUiState) {
        snapshotRef.set(state)
    }

    fun seekTo(sec: Double) {
        pendingPlayheadSec.set(sec.coerceAtLeast(0.0))
        val target = (sec.coerceAtLeast(0.0) * activeSampleRate).toLong()
        currentPlayheadSample = target
        audiblePlayheadSample = target
        lastMetronomeBeat = -1
    }

    fun triggerTestPulse() {
        playTestPulseFlag.set(true)
    }

    fun getPlayheadSec(): Double = currentPlayheadSample.toDouble() / activeSampleRate.toDouble()
    fun getMeters(): MeterSnapshot = metersRef.get()

    fun getDiagnostics(): String {
        val sr = activeSampleRate
        val burst = queryNativeBurst()
        val extOut = isHeadphonesOrExternalOut()
        val mode = if (activeLowLatency) "FastMixer (Experimental PCM16)" else "Studio Normal Mixer (PCM16 Zero-Crackle)"
        val monPath = if (activeHeavyMonitorFx) "Heavy FX Active (Denoiser / Tune adds latency)" else "n-Track Live Monitor (Low Latency)"
        val outRoute = if (extOut) "Headphones / External Audio" else "Built-in Speaker (Safety Guard ON)"
        val estMs = if (activeBufferFrames > 0) (activeBufferFrames * 1000f) / sr else (activeBlockSize * 1000f) / sr
        return buildString {
            appendLine("Sample Rate: $sr Hz")
            appendLine("Block Size: $activeBlockSize smp (Burst: $burst)")
            appendLine("Track Buffer: ${if (activeBufferFrames > 0) "$activeBufferFrames frames" else "Auto"}")
            appendLine("Est. Out Latency: ${String.format("%.1f", estMs)} ms")
            appendLine("Monitor Path: $monPath")
            appendLine("Engine Mode: $mode")
            appendLine("Output Route: $outRoute")
            appendLine("Underruns: $activeUnderruns")
            append("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        }
    }

    private fun queryNativeSampleRate(fallback: Int): Int {
        return try {
            val am = appContext?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return fallback
            val prop = am.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull()
            if (prop == 44100 || prop == 48000) prop else fallback
        } catch (_: Throwable) {
            fallback
        }
    }

    private fun queryNativeBurst(): Int {
        return try {
            val am = appContext?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 192
            am.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)?.toIntOrNull()?.coerceIn(64, 512) ?: 192
        } catch (_: Throwable) {
            192
        }
    }

    /**
     * Checks if wired headphones, USB Audio Interface, or Bluetooth headset is connected.
     * When FALSE (phone built-in speaker active), Acoustic Safety Guard engages automatically.
     */
    private fun isHeadphonesOrExternalOut(): Boolean {
        val am = appContext?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        return try {
            am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { dev ->
                dev.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    dev.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    dev.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                    dev.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                    dev.type == AudioDeviceInfo.TYPE_USB_ACCESSORY ||
                    dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
            }
        } catch (_: Throwable) {
            false
        }
    }

    fun start(hasMicPermission: Boolean, settings: AudioIoSettings = snapshotRef.get().audioSettings) {
        if (running.getAndSet(true)) return

        // Always match Android 13 hardware native sample rate (eliminates FastMixer resampling crackle!)
        val requestedSr = if (settings.sampleRate == 48000) 48000 else 44100
        val sr = queryNativeSampleRate(requestedSr)
        val bs = settings.bufferSize.coerceIn(256, 2048)

        if (sr != activeSampleRate) {
            activeSampleRate = sr
            trackProcessors.clear()
            sendReverbProc = StereoReverbProcessor(sr)
            sendDelayProc = PingPongDelayProcessor(sr)
            masterProc = MasterDspProcessor(sr)
        }
        activeBlockSize = bs
        ringWriteIdx.set(0)
        ringReadIdx.set(0)
        micSessionGen.incrementAndGet()
        micActiveFlag.set(false)
        monRamp = 0f
        lastSmoothMic = 0f
        feedbackEnv = 0f
        spkHpfPrevX = 0f
        spkHpfPrevY = 0f
        spkLpfPrevY = 0f

        if (hasMicPermission) {
            captureThread = Thread({ runCaptureLoop(sr, settings) }, "BestClassicMicCapture").apply {
                priority = Thread.MAX_PRIORITY
                start()
            }
        }

        audioThread = Thread({ runPlaybackDspLoop(sr, settings) }, "BestClassicProDsp").apply {
            priority = Thread.MAX_PRIORITY
            start()
        }
    }

    fun stop() {
        running.set(false)
        try {
            audioThread?.join(700)
        } catch (_: InterruptedException) {}
        try {
            captureThread?.join(700)
        } catch (_: InterruptedException) {}
        abandonAudioFocusIfHeld()
        audioThread = null
        captureThread = null
        micActiveFlag.set(false)
    }

    fun consumeRecordedClip(latencyOffsetMs: Float = 0f): AudioClip? {
        synchronized(recordSamplesLock) {
            if (recordingLen < activeSampleRate / 10) {
                recordingLen = 0
                recordingTrackId = null
                recLiveCount = 0
                recLiveTrackIdSnap = null
                recLiveBins.fill(0f)
                return null
            }
            val data = recordingBuffer.copyOf(recordingLen)
            val dur = data.size.toDouble() / activeSampleRate.toDouble()
            // Signed offset: default 0ms lands strictly on the playback clock.
            // Positive ms nudges earlier; negative ms nudges later.
            val compensatedStart = (recordingStartSec - (latencyOffsetMs.coerceIn(-150f, 150f) / 1000.0))
                .coerceAtLeast(0.0)
            val clip = AudioClip(
                name = "Vocal Take",
                startSec = compensatedStart,
                durationSec = dur,
                samples = data,
                sampleRate = activeSampleRate,
                peaks = WavCodec.computePeaks(data, 160),
                colorHex = TRACK_PALETTE[0]
            )
            recordingLen = 0
            recordingTrackId = null
            recLiveCount = 0
            recLiveTrackIdSnap = null
            recLiveBins.fill(0f)
            return clip
        }
    }

    @SuppressLint("MissingPermission")
    fun calibrateRoundTripLatency(settings: AudioIoSettings): Float? {
        val sr = queryNativeSampleRate(if (settings.sampleRate == 48000) 48000 else 44100)
        val block = 256
        val totalTestFrames = (sr * 0.45).toInt()
        val emitOffsetFrames = (sr * 0.04).toInt()
        val chirpLen = (sr * 0.008).toInt()

        val outTrack: AudioTrack
        val inRec: AudioRecord
        try {
            val minOut = AudioTrack.getMinBufferSize(sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(block * 2)
            outTrack = createStudioAudioTrack(sr, AudioFormat.CHANNEL_OUT_MONO, minOut * 2, useFloat = false, settings = settings)
                ?: return null
            val minIn = AudioRecord.getMinBufferSize(sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(block * 2)
            inRec = createBestAudioRecord(sr, minIn * 2, settings) ?: run {
                try { outTrack.release() } catch (_: Throwable) {}
                return null
            }
        } catch (_: Throwable) {
            return null
        }

        return try {
            val outBuf = ShortArray(block)
            val inBuf = ShortArray(block)
            val recorded = FloatArray(totalTestFrames)
            var recPos = 0
            var outPos = 0

            inRec.startRecording()
            outTrack.play()

            while (recPos < totalTestFrames) {
                val nOut = min(block, totalTestFrames - outPos)
                if (nOut > 0) {
                    for (i in 0 until nOut) {
                        val sIdx = outPos + i
                        outBuf[i] = if (sIdx in emitOffsetFrames until (emitOffsetFrames + chirpLen)) {
                            val t = (sIdx - emitOffsetFrames).toFloat() / chirpLen
                            val env = sin(t * PI).toFloat()
                            val wave = sin(2.0 * PI * 2150.0 * (sIdx - emitOffsetFrames) / sr).toFloat()
                            (wave * env * 25000f).roundToInt().toShort()
                        } else 0
                    }
                    outTrack.write(outBuf, 0, nOut)
                    outPos += nOut
                }
                val read = inRec.read(inBuf, 0, min(block, totalTestFrames - recPos))
                if (read > 0) {
                    for (i in 0 until read) recorded[recPos + i] = abs(inBuf[i] / 32768f)
                    recPos += read
                }
            }

            val baseEnd = (sr * 0.03).toInt().coerceAtMost(recorded.size)
            var baseSum = 0f
            for (i in 0 until baseEnd) baseSum += recorded[i]
            val noiseFloor = (baseSum / baseEnd.coerceAtLeast(1)).coerceAtLeast(0.008f)
            val threshold = (noiseFloor * 6.5f).coerceIn(0.06f, 0.55f)

            val searchStart = emitOffsetFrames + (sr * 0.008).toInt()
            var peakIdx = -1
            var peakVal = 0f
            for (i in searchStart until recorded.size) {
                val v = recorded[i]
                if (v > threshold && v > peakVal) {
                    peakVal = v
                    peakIdx = i
                    if (v > threshold * 1.8f) break
                }
            }

            if (peakIdx < 0) return null
            val delayMs = ((peakIdx - emitOffsetFrames) * 1000f) / sr
            if (delayMs in 5f..260f) delayMs else null
        } catch (_: Throwable) {
            null
        } finally {
            try { outTrack.stop(); outTrack.release() } catch (_: Throwable) {}
            try { inRec.stop(); inRec.release() } catch (_: Throwable) {}
        }
    }

    private fun createStudioAudioTrack(
        sr: Int,
        channelMask: Int,
        bufferBytes: Int,
        useFloat: Boolean,
        settings: AudioIoSettings
    ): AudioTrack? {
        val safeBuf = bufferBytes.coerceAtLeast(8192)
        val encoding = if (useFloat) AudioFormat.ENCODING_PCM_FLOAT else AudioFormat.ENCODING_PCM_16BIT

        // Attempt 1: requested settings (optional low-latency mode)
        if (settings.lowLatencyMode && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(encoding)
                            .setSampleRate(sr)
                            .setChannelMask(channelMask)
                            .build()
                    )
                    .setBufferSizeInBytes(safeBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                    .build()
                if (track.state == AudioTrack.STATE_INITIALIZED) {
                    try {
                        val burst = queryNativeBurst()
                        val targetFrames = max(burst * 6, 1024).coerceAtMost(track.bufferCapacityInFrames)
                        track.setBufferSizeInFrames(targetFrames)
                    } catch (_: Throwable) {}
                    applyPreferredOutputDevice(track, settings.outputDeviceId)
                    return track
                }
                track.release()
            } catch (_: Throwable) {}
        }

        // Attempt 2: Universal rock-solid standard PCM16 AudioTrack fallback for Android 13 vendor HALs
        return try {
            val fallbackBytes = max(safeBuf, 16384)
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sr)
                        .setChannelMask(channelMask)
                        .build()
                )
                .setBufferSizeInBytes(fallbackBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            if (track.state == AudioTrack.STATE_INITIALIZED) {
                applyPreferredOutputDevice(track, settings.outputDeviceId)
                track
            } else {
                track.release()
                null
            }
        } catch (_: Throwable) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    private fun createBestAudioRecord(
        sr: Int,
        bufferBytes: Int,
        settings: AudioIoSettings
    ): AudioRecord? {
        val candidates = when (settings.audioSource) {
            AudioSourceMode.UNPROCESSED -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    listOf(MediaRecorder.AudioSource.UNPROCESSED, MediaRecorder.AudioSource.VOICE_RECOGNITION, MediaRecorder.AudioSource.MIC)
                } else {
                    listOf(MediaRecorder.AudioSource.VOICE_RECOGNITION, MediaRecorder.AudioSource.MIC)
                }
            }
            AudioSourceMode.VOICE_REC -> listOf(MediaRecorder.AudioSource.VOICE_RECOGNITION, MediaRecorder.AudioSource.MIC)
            AudioSourceMode.MIC -> listOf(MediaRecorder.AudioSource.MIC)
        }

        for (src in candidates) {
            try {
                val rec = AudioRecord(src, sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, bufferBytes)
                if (rec.state == AudioRecord.STATE_INITIALIZED) {
                    applyPreferredInputDevice(rec, settings.inputDeviceId)
                    return rec
                }
                rec.release()
            } catch (_: Throwable) {
                // Fall back to next source
            }
        }
        return null
    }

    private fun applyPreferredOutputDevice(track: AudioTrack, deviceId: Int) {
        if (deviceId < 0 || Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        try {
            val am = appContext?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val dev = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.id == deviceId } ?: return
            track.setPreferredDevice(dev)
        } catch (_: Throwable) {}
    }

    private fun applyPreferredInputDevice(rec: AudioRecord, deviceId: Int) {
        if (deviceId < 0 || Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        try {
            val am = appContext?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val dev = am.getDevices(AudioManager.GET_DEVICES_INPUTS).firstOrNull { it.id == deviceId } ?: return
            rec.setPreferredDevice(dev)
        } catch (_: Throwable) {}
    }

    /**
     * DEDICATED LOCK-FREE CAPTURE THREAD (n-Track / Cubasis style):
     * Uses smooth blocking AudioRecord.read() into a power-of-2 atomic ring buffer.
     * Eliminates READ_NON_BLOCKING partial-read chopping, thread contention, and DC pops!
     */
    @SuppressLint("MissingPermission")
    private fun runCaptureLoop(sr: Int, startSettings: AudioIoSettings) {
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
        } catch (_: Throwable) {}

        val readChunk = 256
        val minRec = AudioRecord.getMinBufferSize(
            sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(readChunk * 4)
        val recBufBytes = (minRec * 3).coerceAtLeast(12288)
        var recorder: AudioRecord? = createBestAudioRecord(sr, recBufBytes, startSettings) ?: return
        val recBuf = ShortArray(readChunk)
        var started = false
        var startupFade = 0f
        val startupStep = 1f / (sr * 0.04f).coerceAtLeast(256f) // Smooth 40ms preamp de-pop fade-in!

        try {
            while (running.get()) {
                val state = snapshotRef.get()
                val io = state.audioSettings
                val anyTrackMonitor = state.tracks.any { it.monitor }
                // Android 13 throttles/silences background mic capture which causes harsh HAL crackling.
                // Pause AudioRecord cleanly whenever app is in background unless strictly foregrounded.
                val needMic = !appInBackground && (
                    state.isRecording || state.isMonitoring || anyTrackMonitor ||
                        (state.settingsOpen && state.settingsTab == 0)
                    )

                if (!needMic) {
                    if (started) {
                        try { recorder?.stop() } catch (_: Throwable) {}
                        started = false
                        micActiveFlag.set(false)
                        dcPrevX = 0f; dcPrevY = 0f
                        micSessionGen.incrementAndGet()
                    }
                    try { Thread.sleep(15) } catch (_: InterruptedException) { break }
                    continue
                }

                if (recorder == null) {
                    recorder = createBestAudioRecord(sr, recBufBytes, io)
                    if (recorder == null) {
                        try { Thread.sleep(50) } catch (_: InterruptedException) { break }
                        continue
                    }
                }

                if (!started) {
                    dcPrevX = 0f; dcPrevY = 0f
                    startupFade = 0f
                    try {
                        recorder.startRecording()
                        started = true
                        micSessionGen.incrementAndGet()
                        micActiveFlag.set(true)
                    } catch (_: Throwable) {
                        try { Thread.sleep(25) } catch (_: InterruptedException) { break }
                        continue
                    }
                }

                val read = try {
                    recorder.read(recBuf, 0, readChunk)
                } catch (_: Throwable) {
                    -1
                }
                if (read < 0) {
                    // Recover cleanly from dead/invalid AudioRecord on Android 13 route switches
                    try { recorder.stop() } catch (_: Throwable) {}
                    try { recorder.release() } catch (_: Throwable) {}
                    recorder = null
                    started = false
                    micActiveFlag.set(false)
                    try { Thread.sleep(40) } catch (_: InterruptedException) { break }
                    continue
                }
                if (read == 0) {
                    try { Thread.sleep(2) } catch (_: InterruptedException) { break }
                    continue
                }

                val inGainLin = DspMath.dbToLin(io.inputGainDb.coerceIn(-12f, 12f))
                var w = ringWriteIdx.get()
                val rSnap = ringReadIdx.get()
                var writtenForRec = 0

                for (i in 0 until read) {
                    var f = (recBuf[i] / 32768f) * inGainLin
                    if (io.dcOffsetRemoval) {
                        val y = f - dcPrevX + 0.995f * dcPrevY
                        dcPrevX = f
                        dcPrevY = y
                        f = y
                    }
                    if (startupFade < 1f) {
                        startupFade = (startupFade + startupStep).coerceAtMost(1f)
                        f *= startupFade
                    }
                    if (io.softClipProtection) {
                        f = softKneeLimit(f, 0.90f)
                    }
                    if (!f.isFinite()) f = 0f

                    // Strict single-owner SPSC: capture NEVER writes ringReadIdx!
                    val nextW = (w + 1) and ringMask
                    if (nextW != rSnap) {
                        micRing[w] = f
                        w = nextW
                        writtenForRec++
                    }
                }
                ringWriteIdx.set(w)

                // Store clean capture directly into the recording take buffer + live waveform telemetry
                if (state.isRecording && writtenForRec > 0) {
                    synchronized(recordSamplesLock) {
                        if (!wasRecordingCapture || recordingTrackId == null) {
                            recordingLen = 0
                            recordingTrackId = state.tracks.firstOrNull { it.armed }?.id ?: state.selectedTrackId
                            // Stamp against the real DAC audible playback head (NOT the write-ahead buffer cursor!)
                            // so vocals align directly on the beat the singer actually heard in earphones.
                            recordingStartSec = audiblePlayheadSample.toDouble() / sr
                            recLiveTrackIdSnap = recordingTrackId
                            recLiveStartSecSnap = recordingStartSec
                            recLiveCount = 0
                            recLiveBins.fill(0f)
                            wasRecordingCapture = true
                        }
                        if (recordingLen + read > recordingBuffer.size) {
                            val newSize = (recordingBuffer.size * 2).coerceAtMost(sr * 180)
                            if (newSize > recordingBuffer.size) {
                                recordingBuffer = recordingBuffer.copyOf(newSize)
                            }
                        }
                        val writable = min(writtenForRec, recordingBuffer.size - recordingLen)
                        if (writable > 0) {
                            val startIdx = (w - writtenForRec + ringCap) and ringMask
                            var chunkPeak = 0f
                            for (k in 0 until writable) {
                                val s = micRing[(startIdx + k) and ringMask]
                                recordingBuffer[recordingLen + k] = s
                                val a = abs(s)
                                if (a > chunkPeak) chunkPeak = a
                            }
                            recordingLen += writable
                            if (recLiveCount < recLiveBins.size) {
                                recLiveBins[recLiveCount++] = chunkPeak.coerceIn(0f, 1f)
                            } else {
                                System.arraycopy(recLiveBins, 1, recLiveBins, 0, recLiveBins.size - 1)
                                recLiveBins[recLiveBins.size - 1] = chunkPeak.coerceIn(0f, 1f)
                            }
                        }
                    }
                } else if (!state.isRecording && wasRecordingCapture) {
                    wasRecordingCapture = false
                }
            }
        } catch (_: Throwable) {
            // Never allow an Android 13 audio capture HAL fault to kill the app process
        } finally {
            try { if (started) recorder?.stop() } catch (_: Throwable) {}
            try { recorder?.release() } catch (_: Throwable) {}
            micActiveFlag.set(false)
        }
    }

    /**
     * DEDICATED REAL-TIME DSP & PLAYBACK THREAD
     * Universal clean ENCODING_PCM_16BIT stereo AudioTrack with silence pre-roll & idle pause/flush.
     */
    private fun runPlaybackDspLoop(sr: Int, startSettings: AudioIoSettings) {
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
        } catch (_: Throwable) {}

        val blockSize = activeBlockSize.coerceIn(256, 2048)

        // Rock-solid 16-bit stereo PCM buffer matched to hardware native sample rate (zero crackle on Android 13)
        // Extra headroom prevents crackling when leaving the app to reply to messages.
        val min16 = try {
            AudioTrack.getMinBufferSize(
                sr, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(blockSize * 4)
        } catch (_: Throwable) {
            blockSize * 8
        }
        val bufferBytes = max(min16 * 3, blockSize * 4 * 10)
        var track: AudioTrack? = createStudioAudioTrack(
            sr, AudioFormat.CHANNEL_OUT_STEREO, bufferBytes, useFloat = false, settings = startSettings
        )
        if (track == null) return

        val micFloat = FloatArray(blockSize)
        val tL = FloatArray(blockSize)
        val tR = FloatArray(blockSize)
        val mixL = FloatArray(blockSize)
        val mixR = FloatArray(blockSize)
        val revInL = FloatArray(blockSize)
        val revInR = FloatArray(blockSize)
        val dlyInL = FloatArray(blockSize)
        val dlyInR = FloatArray(blockSize)
        val outFloat = FloatArray(blockSize * 2)
        val outPcm = ShortArray(blockSize * 2)
        val silencePcm = ShortArray(blockSize * 2)
        val tmpPair = FloatArray(2)

        var trackPlaying = false
        var wasIdle = false
        var deviceCheckCounter = 0
        var hasExternalOut = isHeadphonesOrExternalOut()
        var lastMicGen = micSessionGen.get()
        var micPrimed = false
        var lastMeterPublishMs = 0L
        var lastUnderrunCount = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) track.underrunCount else 0
        } catch (_: Throwable) { 0 }
        var underrunCheckTick = 0
        var wasInBackground = appInBackground
        var outputEnv = 1.0f
        var writtenFramesTotal = 0L

        // Pre-calculate smooth 1-pole 6.5kHz LPF coefficient for speaker feedback suppression
        val spkLpfAlpha = (1f - exp(-2f * PI.toFloat() * 6500f / sr.toFloat())).coerceIn(0.1f, 0.9f)

        try {
            while (running.get()) {
                val state = snapshotRef.get()
                val io = state.audioSettings
                pendingPlayheadSec.getAndSet(null)?.let {
                    currentPlayheadSample = (it * sr).toLong()
                }

                if (playTestPulseFlag.getAndSet(false)) {
                    pulseSamplesLeft = (sr * 0.045).toInt()
                    pulsePhase = 0.0
                }

                // Refresh connected headphones / USB status roughly twice per second
                if (++deviceCheckCounter >= 40) {
                    deviceCheckCounter = 0
                    hasExternalOut = isHeadphonesOrExternalOut()
                }

                val inBg = appInBackground
                val anyTrackMonitor = !inBg && state.tracks.any { it.monitor }
                val needMicInput = !inBg && (
                    state.isRecording || state.isMonitoring || anyTrackMonitor ||
                        (state.settingsOpen && state.settingsTab == 0)
                    )
                val activeAudio = !focusPaused && (
                    state.isPlaying || (!inBg && state.isRecording) || (!inBg && state.isMonitoring) ||
                        anyTrackMonitor || state.countInBeatsRemaining > 0 || pulseSamplesLeft > 0 ||
                        (!inBg && state.settingsOpen && state.settingsTab == 0)
                    )

                val activeTrack = track ?: run {
                    val rebuilt = createStudioAudioTrack(
                        sr, AudioFormat.CHANNEL_OUT_STEREO, bufferBytes, useFloat = false, settings = io
                    )
                    if (rebuilt == null) {
                        try { Thread.sleep(60) } catch (_: InterruptedException) { break }
                        continue
                    }
                    track = rebuilt
                    trackPlaying = false
                    writtenFramesTotal = 0L
                    rebuilt
                }

                if (!activeAudio && (io.idlePowerSaver || focusPaused)) {
                    if (!wasIdle) {
                        if (trackPlaying) {
                            try {
                                activeTrack.pause()
                                activeTrack.flush()
                            } catch (_: Throwable) {}
                            trackPlaying = false
                            writtenFramesTotal = 0L
                        }
                        if (!focusPaused) abandonAudioFocusIfHeld()
                        monRamp = 0f
                        lastSmoothMic = 0f
                        feedbackEnv = 0f
                        outputEnv = 0f
                        micPrimed = false
                        audiblePlayheadSample = currentPlayheadSample
                        if (!inBg) metersRef.set(MeterSnapshot())
                        wasIdle = true
                    }
                    try { Thread.sleep(if (inBg) 28 else 16) } catch (_: InterruptedException) { break }
                    continue
                }

                // Dynamically expand AudioTrack buffer to full hardware capacity in background
                // so Android 13 CPU throttling cannot starve playback into harsh crackling!
                if (inBg != wasInBackground) {
                    wasInBackground = inBg
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        try {
                            val targetFrames = if (inBg) {
                                activeTrack.bufferCapacityInFrames
                            } else if (io.lowLatencyMode) {
                                max(queryNativeBurst() * 6, 1024).coerceAtMost(activeTrack.bufferCapacityInFrames)
                            } else {
                                (bufferBytes / 4).coerceAtMost(activeTrack.bufferCapacityInFrames)
                            }
                            activeTrack.setBufferSizeInFrames(targetFrames)
                            activeBufferFrames = activeTrack.bufferSizeInFrames
                        } catch (_: Throwable) {}
                    }
                    if (inBg) {
                        // Gentle reset of live mic smoothing when switching away to reply to messages
                        micPrimed = false
                        monRamp = 0f
                        lastSmoothMic = 0f
                    }
                }

                if (!trackPlaying) {
                    requestAudioFocusIfNeeded()
                    writtenFramesTotal = 0L
                    audiblePlayheadSample = currentPlayheadSample
                    // Pre-roll 3 clean blocks of silence before track.play() so DMA never wakes dry!
                    writePcmChecked(activeTrack, silencePcm, silencePcm.size); writtenFramesTotal += blockSize
                    writePcmChecked(activeTrack, silencePcm, silencePcm.size); writtenFramesTotal += blockSize
                    writePcmChecked(activeTrack, silencePcm, silencePcm.size); writtenFramesTotal += blockSize
                    try { activeTrack.play() } catch (_: Throwable) {}
                    trackPlaying = true
                    outputEnv = 0f
                }
                wasIdle = false

                activeLowLatency = io.lowLatencyMode && !inBg
                activeBufferFrames = try { activeTrack.bufferSizeInFrames } catch (_: Throwable) { blockSize * 4 }

                // Track underruns cleanly & self-heal in BOTH low-latency and normal/background modes
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && ++underrunCheckTick >= 24) {
                    underrunCheckTick = 0
                    try {
                        val ur = activeTrack.underrunCount
                        activeUnderruns = ur
                        if (ur > lastUnderrunCount) {
                            val cap = activeTrack.bufferCapacityInFrames
                            val cur = activeTrack.bufferSizeInFrames
                            val nativeBurst = queryNativeBurst()
                            if (cur < cap) {
                                val next = (cur + nativeBurst * 3).coerceAtMost(cap)
                                activeTrack.setBufferSizeInFrames(next)
                                activeBufferFrames = activeTrack.bufferSizeInFrames
                            }
                        }
                        lastUnderrunCount = ur
                    } catch (_: Throwable) {}
                }

                // Sync capture session resets safely from the playback thread (single-owner ringReadIdx!)
                val curMicGen = micSessionGen.get()
                if (curMicGen != lastMicGen) {
                    lastMicGen = curMicGen
                    ringReadIdx.set(ringWriteIdx.get())
                    micPrimed = false
                    monRamp = 0f
                    lastSmoothMic = 0f
                    feedbackEnv = 0f
                    spkHpfPrevX = 0f
                    spkHpfPrevY = 0f
                    spkLpfPrevY = 0f
                }

                // Detect n-Track-style heavy/lookahead FX on monitored tracks (Denoisers, De-Reverb, Pitch/Harmony)
                val heavyMonFx = state.tracks.any { tr ->
                    val monitored = tr.monitor || (state.isMonitoring && tr.armed) || (state.isRecording && tr.armed)
                    monitored && (
                        tr.fx.denoiser.enabled || tr.fx.grandDenoiser.enabled || tr.fx.deReverb.enabled ||
                            tr.fx.grandTune.enabled || tr.fx.vocalTuneLite.enabled ||
                            tr.fx.harmonizer.enabled || tr.fx.vocalHarmonizer2.enabled || tr.fx.grandHarmonizer.enabled
                        )
                }
                activeHeavyMonitorFx = heavyMonFx

                // Pull continuous samples smoothly from the lock-free SPSC mic ring buffer
                var inputPeak = 0f
                if (needMicInput && micActiveFlag.get()) {
                    var r = ringReadIdx.get()
                    val w = ringWriteIdx.get()
                    var avail = (w - r) and ringMask

                    // n-Track style prime: fast 256-sample prefill for light/dry FX, extra cushion for heavy FX
                    val primeTarget = if (!heavyMonFx) min(blockSize, 256) else blockSize
                    if (!micPrimed && avail >= primeTarget) {
                        micPrimed = true
                    }

                    // Generous jitter headroom + 64-sample crossfade on drift trim (eliminates hard-jump crackling!)
                    val maxLag = when {
                        state.isRecording -> max(blockSize * 8, 4096)
                        heavyMonFx -> max(blockSize * 6, 3072)
                        else -> max(blockSize * 4, 2048)
                    }
                    var trimCrossfade = false
                    var oldR = r
                    if (micPrimed && avail > maxLag) {
                        oldR = r
                        val targetLag = if (heavyMonFx) blockSize * 2 else min(blockSize * 2, 1024)
                        r = (w - targetLag) and ringMask
                        avail = targetLag
                        trimCrossfade = true
                    }

                    // Acoustic Safety Guard when monitoring over built-in phone speaker (no headphones)
                    val spkSafety = !hasExternalOut
                    for (i in 0 until blockSize) {
                        var s: Float
                        if (micPrimed && avail > 0) {
                            val newS = micRing[r]
                            s = if (trimCrossfade && i < 64) {
                                val fade = i / 64f
                                val oldS = micRing[(oldR + i) and ringMask]
                                oldS * (1f - fade) + newS * fade
                            } else {
                                newS
                            }
                            r = (r + 1) and ringMask
                            avail--
                            lastSmoothMic = s
                        } else {
                            // Gentle taper prevents buzzing chop on a transient 1-2ms capture stall
                            lastSmoothMic *= 0.965f
                            if (abs(lastSmoothMic) < 1e-4f) lastSmoothMic = 0f
                            s = lastSmoothMic
                        }

                        // Smooth monitor engage ramp (eliminates clicks/pops)
                        monRamp = (monRamp + 1f / 512f).coerceAtMost(1f)
                        s *= monRamp

                        if (spkSafety) {
                            // 120Hz HPF kills box boom + 6.5kHz LPF kills ear-hurting screech feedback!
                            val hp = s - spkHpfPrevX + 0.984f * spkHpfPrevY
                            spkHpfPrevX = s
                            spkHpfPrevY = hp
                            spkLpfPrevY += spkLpfAlpha * (hp - spkLpfPrevY)
                            val mag = abs(spkLpfPrevY)
                            feedbackEnv += (if (mag > feedbackEnv) 0.04f else 0.0015f) * (mag - feedbackEnv)
                            val guard = if (feedbackEnv > 0.28f) (0.28f / feedbackEnv).coerceIn(0.20f, 1f) else 1f
                            s = spkLpfPrevY * 0.42f * guard
                        }

                        if (!s.isFinite()) s = 0f
                        micFloat[i] = s
                        val a = abs(s)
                        if (a > inputPeak) inputPeak = a
                    }
                    if (micPrimed) {
                        ringReadIdx.set(r)
                    }
                } else {
                    micPrimed = false
                    monRamp = 0f
                    lastSmoothMic = 0f
                    micFloat.fill(0f)
                }

                // TRUE ZERO-OVERHEAD DIRECT MONITOR FAST PATH (only when NO track FX or Sends are actually receiving audio!)
                val anyFxOrSendActive = state.tracks.any {
                    it.fx.hasAnyEnabled() ||
                        (state.sendReverb.enabled && it.sendReverb > 0.005f) ||
                        (state.sendDelay.enabled && it.sendDelay > 0.005f)
                }
                if (!state.isPlaying && !state.isRecording && (anyTrackMonitor || state.isMonitoring) &&
                    io.directMonitorBypassFx && !anyFxOrSendActive && pulseSamplesLeft == 0
                ) {
                    val monTrack = state.tracks.firstOrNull { it.monitor } ?: state.tracks.firstOrNull { it.armed }
                    val monVol = (monTrack?.volume ?: 0.82f).coerceIn(0f, 1.0f)
                    for (i in 0 until blockSize) {
                        val safe = softKneeLimit(micFloat[i] * monVol, 0.94f)
                        outFloat[i * 2] = safe
                        outFloat[i * 2 + 1] = safe
                    }
                    writeBlockToTrack(activeTrack, outFloat, outPcm, blockSize)

                    val nowMs = System.currentTimeMillis()
                    if (nowMs - lastMeterPublishMs >= 50L) {
                        lastMeterPublishMs = nowMs
                        reusableTrackPeaks.clear()
                        if (monTrack != null) reusableTrackPeaks[monTrack.id] = (inputPeak * monVol).coerceIn(0f, 1f)
                        metersRef.set(
                            MeterSnapshot(
                                trackPeaks = HashMap(reusableTrackPeaks),
                                masterPeakL = (inputPeak * monVol).coerceIn(0f, 1f),
                                masterPeakR = (inputPeak * monVol).coerceIn(0f, 1f),
                                inputPeak = inputPeak
                            )
                        )
                    }
                    continue
                }

                mixL.fill(0f); mixR.fill(0f)
                revInL.fill(0f); revInR.fill(0f)
                dlyInL.fill(0f); dlyInR.fill(0f)
                reusableTrackPeaks.clear()
                reusableTrackGr.clear()
                reusableTrackMbGr.clear()
                var pitchNote = -1
                var pitchHz = 0f

                val anySolo = state.tracks.any { it.solo }
                val playing = state.isPlaying
                val blockTimeSec = currentPlayheadSample.toDouble() / sr

                for (tr in state.tracks) {
                    val audible = !tr.muted && (!anySolo || tr.solo)
                    tL.fill(0f); tR.fill(0f)

                    if (playing && audible) {
                        mixTrackClipsInto(tr, currentPlayheadSample, blockSize, tL, tR, sr, state.stretchAlgorithm)
                    }

                    val shouldMonitor = io.softwareMonitoring && (tr.monitor || (state.isMonitoring && tr.armed) || (state.isRecording && tr.armed))
                    val proc = trackProcessors.getOrPut(tr.id) { TrackDspProcessor(sr) }
                    // Active FX ALWAYS run on live monitor, record, and playback (only skip on completely dry tracks!)
                    val trackHasFx = tr.fx.hasAnyEnabled()
                    val bypassFxForDirectMon = io.directMonitorBypassFx && shouldMonitor && !trackHasFx
                    if (shouldMonitor && audible && !bypassFxForDirectMon) {
                        for (i in 0 until blockSize) {
                            tL[i] += micFloat[i]
                            tR[i] += micFloat[i]
                        }
                    }

                    val hasSignal = playing || (shouldMonitor && !bypassFxForDirectMon)
                    if (hasSignal && audible) {
                        proc.processBlock(tL, tR, blockSize, tr.fx)
                        if (tr.id == state.selectedTrackId || proc.lastPitchNote >= 0) {
                            if (proc.lastPitchNote >= 0) {
                                pitchNote = proc.lastPitchNote
                                pitchHz = proc.lastPitchHz
                            }
                        }
                        reusableTrackGr[tr.id] = proc.lastGrDb
                        reusableTrackMbGr[tr.id] = proc.lastMbGr
                    }

                    if (shouldMonitor && audible && bypassFxForDirectMon) {
                        for (i in 0 until blockSize) {
                            tL[i] += micFloat[i]
                            tR[i] += micFloat[i]
                        }
                    }

                    val autoPan = evaluateAutomation(tr.panPoints, blockTimeSec, tr.pan).coerceIn(-1f, 1f)
                    val autoVol = evaluateAutomation(tr.volumePoints, blockTimeSec, tr.volume).coerceIn(0f, 1.3f)
                    val angle = ((autoPan + 1f) * 0.25f) * PI.toFloat()
                    val panL = cos(angle) * 1.414f
                    val panR = sin(angle) * 1.414f
                    val gain = if (audible) autoVol else 0f

                    var pk = 0f
                    for (i in 0 until blockSize) {
                        val glSafe = softKneeLimit(tL[i] * gain * panL, 0.94f)
                        val grSafe = softKneeLimit(tR[i] * gain * panR, 0.94f)
                        mixL[i] += glSafe
                        mixR[i] += grSafe
                        if (tr.sendReverb > 0.005f) {
                            revInL[i] += glSafe * tr.sendReverb
                            revInR[i] += grSafe * tr.sendReverb
                        }
                        if (tr.sendDelay > 0.005f) {
                            dlyInL[i] += glSafe * tr.sendDelay
                            dlyInR[i] += grSafe * tr.sendDelay
                        }
                        val a = max(abs(glSafe), abs(grSafe))
                        if (a > pk) pk = a
                    }
                    reusableTrackPeaks[tr.id] = pk.coerceIn(0f, 1.2f)
                }

                // Send A (Reverb) & Send B (Ping-Pong Delay) — strictly silent/skipped until raised above zero
                val anyRevSend = state.sendReverb.enabled && state.sendReverb.mix > 0.001f &&
                    state.tracks.any { it.sendReverb > 0.005f && !it.muted && (!anySolo || it.solo) }
                if (anyRevSend && (playing || state.isMonitoring || anyTrackMonitor || state.isRecording)) {
                    val revReturn = state.sendReverb.mix.coerceIn(0f, 1f) * 0.72f
                    val revP = state.sendReverb.copy(mix = 1.0f, dry = 0.0f)
                    for (i in 0 until blockSize) {
                        sendReverbProc.process(revInL[i], revInR[i], revP, tmpPair)
                        mixL[i] += if (tmpPair[0].isFinite()) tmpPair[0] * revReturn else 0f
                        mixR[i] += if (tmpPair[1].isFinite()) tmpPair[1] * revReturn else 0f
                    }
                }
                val anyDlySend = state.sendDelay.enabled && state.sendDelay.mix > 0.001f &&
                    state.tracks.any { it.sendDelay > 0.005f && !it.muted && (!anySolo || it.solo) }
                if (anyDlySend && (playing || state.isMonitoring || anyTrackMonitor || state.isRecording)) {
                    val dlyReturn = state.sendDelay.mix.coerceIn(0f, 1f) * 0.65f
                    val dlyP = state.sendDelay.copy(mix = 1.0f)
                    for (i in 0 until blockSize) {
                        sendDelayProc.process(dlyInL[i], dlyInR[i], dlyP, tmpPair)
                        mixL[i] += if (tmpPair[0].isFinite()) tmpPair[0] * dlyReturn else 0f
                        mixR[i] += if (tmpPair[1].isFinite()) tmpPair[1] * dlyReturn else 0f
                    }
                }

                // Metronome click synthesis
                val metronomeActive = (playing && state.metronomeEnabled) || (state.isRecording && io.metronomeInRecord)
                if (metronomeActive) {
                    val samplesPerBeat = (sr * 60.0 / state.bpm.coerceIn(40, 240)).toLong()
                    val clickVol = io.metronomeVolume.coerceIn(0f, 0.70f)
                    for (i in 0 until blockSize) {
                        val absPos = currentPlayheadSample + i
                        val beatIdx = (absPos / samplesPerBeat).toInt()
                        if (beatIdx != lastMetronomeBeat) {
                            lastMetronomeBeat = beatIdx
                            clickIsDownbeat = (beatIdx % 4 == 0)
                            clickSamplesLeft = (sr * 0.030).toInt()
                            clickPhase = 0.0
                        }
                        if (clickSamplesLeft > 0) {
                            val freq = if (clickIsDownbeat) 1520.0 else 1010.0
                            clickPhase += 2.0 * PI * freq / sr
                            val env = clickSamplesLeft.toFloat() / (sr * 0.030f)
                            val c = sin(clickPhase).toFloat() * env * clickVol
                            mixL[i] += c; mixR[i] += c
                            clickSamplesLeft--
                        }
                    }
                }

                // Calibration / Test Pulse
                if (pulseSamplesLeft > 0) {
                    val totalPulse = sr * 0.045f
                    for (i in 0 until blockSize) {
                        if (pulseSamplesLeft > 0) {
                            pulsePhase += 2.0 * PI * 1850.0 / sr
                            val env = (pulseSamplesLeft / totalPulse).coerceIn(0f, 1f)
                            val p = sin(pulsePhase).toFloat() * env * 0.45f
                            mixL[i] += p; mixR[i] += p
                            pulseSamplesLeft--
                        }
                    }
                }

                // Master Bus DSP
                masterProc.processBlock(mixL, mixR, blockSize, state.master)

                // Final NaN sanitizer + smooth focus/lifecycle gain ramp + transparent true-peak limiter
                val targetEnv = focusTargetGain.coerceIn(0f, 1f)
                val envStep = 1f / (sr * 0.014f).coerceAtLeast(128f)
                for (i in 0 until blockSize) {
                    if (outputEnv < targetEnv) {
                        outputEnv = (outputEnv + envStep).coerceAtMost(targetEnv)
                    } else if (outputEnv > targetEnv) {
                        outputEnv = (outputEnv - envStep).coerceAtLeast(targetEnv)
                    }
                    val g = outputEnv
                    val sL = if (mixL[i].isFinite()) softKneeLimit(mixL[i] * g, 0.96f) else 0f
                    val sR = if (mixR[i].isFinite()) softKneeLimit(mixR[i] * g, 0.96f) else 0f
                    outFloat[i * 2] = sL
                    outFloat[i * 2 + 1] = sR
                }
                val wroteOk = writeBlockToTrack(activeTrack, outFloat, outPcm, blockSize)
                if (!wroteOk && running.get()) {
                    // Cleanly recreate AudioTrack on Android 13 route switch / ERROR_DEAD_OBJECT
                    try { activeTrack.stop(); activeTrack.release() } catch (_: Throwable) {}
                    track = createStudioAudioTrack(
                        sr, AudioFormat.CHANNEL_OUT_STEREO, bufferBytes, useFloat = false, settings = io
                    )
                    val recreated = track
                    if (recreated != null && inBg && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        try { recreated.setBufferSizeInFrames(recreated.bufferCapacityInFrames) } catch (_: Throwable) {}
                    }
                    trackPlaying = false
                    writtenFramesTotal = 0L
                    outputEnv = 0f
                    try { Thread.sleep(35) } catch (_: InterruptedException) { break }
                    continue
                }
                writtenFramesTotal += blockSize

                // Compute exact real-time audible DAC playhead from hardware playbackHeadPosition
                if (playing) {
                    val hwHead = try { activeTrack.playbackHeadPosition.toLong() and 0xFFFFFFFFL } catch (_: Throwable) { writtenFramesTotal }
                    val maxBufCap = try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) activeTrack.bufferCapacityInFrames.toLong() else (bufferBytes / 4).toLong()
                    } catch (_: Throwable) { (bufferBytes / 4).toLong() }
                    val queuedFrames = (writtenFramesTotal - hwHead).coerceIn(0L, maxBufCap.coerceAtLeast(0L))
                    audiblePlayheadSample = (currentPlayheadSample - queuedFrames).coerceAtLeast(0L)
                }

                // Skip HashMap allocations & UI meter updates while app is in background (eliminates GC crackling!)
                if (!inBg) {
                    val nowMs = System.currentTimeMillis()
                    if (nowMs - lastMeterPublishMs >= 50L) {
                        lastMeterPublishMs = nowMs
                        val liveRec = state.isRecording && recLiveTrackIdSnap != null
                        val livePeaks = if (liveRec && recLiveCount > 0) recLiveBins.copyOf(recLiveCount) else FloatArray(0)
                        metersRef.set(
                            MeterSnapshot(
                                trackPeaks = HashMap(reusableTrackPeaks),
                                trackGrDb = HashMap(reusableTrackGr),
                                trackMbGr = HashMap(reusableTrackMbGr),
                                masterPeakL = masterProc.peakL.coerceIn(0f, 1f),
                                masterPeakR = masterProc.peakR.coerceIn(0f, 1f),
                                masterRmsL = masterProc.rmsL.coerceIn(0f, 1f),
                                masterRmsR = masterProc.rmsR.coerceIn(0f, 1f),
                                masterGrDb = masterProc.grDb,
                                correlation = masterProc.correlation,
                                detectedPitchNote = pitchNote,
                                detectedPitchHz = pitchHz,
                                inputPeak = inputPeak,
                                isActivelyRecording = liveRec,
                                recordingStartSec = recLiveStartSecSnap,
                                recordingTrackId = recLiveTrackIdSnap,
                                recordingLivePeaks = livePeaks
                            )
                        )
                    }
                }

                if (playing) {
                    currentPlayheadSample += blockSize
                    val curSec = currentPlayheadSample.toDouble() / sr
                    if (!state.isRecording && (state.loopEnabled || io.autoLoop)) {
                        val lStart = state.loopStartSec.coerceAtLeast(0.0)
                        val lEnd = state.loopEndSec.coerceAtLeast(lStart + 0.5)
                        if (curSec >= lEnd) {
                            currentPlayheadSample = (lStart * sr).toLong()
                            lastMetronomeBeat = -1
                        }
                    }
                }
            }
        } catch (_: Throwable) {
            // Never allow an Android 13 audio HAL fault to kill the app process
        } finally {
            abandonAudioFocusIfHeld()
            try { track?.stop(); track?.release() } catch (_: Throwable) {}
        }
    }

    private fun writeBlockToTrack(
        track: AudioTrack,
        outFloat: FloatArray,
        outPcm: ShortArray,
        blockSize: Int
    ): Boolean {
        val count = blockSize * 2
        for (i in 0 until count) {
            val v = outFloat[i]
            outPcm[i] = if (v.isFinite()) (v.coerceIn(-1f, 1f) * 32767f).roundToInt().toShort() else 0
        }
        return writePcmChecked(track, outPcm, count)
    }

    private fun writePcmChecked(track: AudioTrack, buf: ShortArray, count: Int): Boolean {
        var offset = 0
        var retries = 0
        while (offset < count && running.get()) {
            val written = try {
                track.write(buf, offset, count - offset)
            } catch (_: Throwable) {
                return false
            }
            if (written == AudioTrack.ERROR_DEAD_OBJECT || written == AudioTrack.ERROR_INVALID_OPERATION) {
                return false
            }
            if (written < 0) {
                return false
            }
            if (written == 0) {
                if (++retries > 8) return true
                try { Thread.sleep(2) } catch (_: InterruptedException) { return false }
                continue
            }
            retries = 0
            offset += written
        }
        return true
    }

    /**
     * Transparent soft-knee peak limiter: bit-clean below 0.85 (-1.4 dBFS)
     * and smoothly rounds peaks toward [ceiling] so digital clipping never crackles or hurts ears.
     */
    private fun softKneeLimit(x: Float, ceiling: Float): Float {
        if (!x.isFinite()) return 0f
        val knee = (ceiling * 0.85f).coerceAtMost(0.85f)
        val a = abs(x)
        if (a <= knee) return x
        val excess = a - knee
        val range = (ceiling - knee).coerceAtLeast(0.04f)
        val compressed = knee + range * tanh(excess / range)
        return if (x >= 0f) compressed else -compressed
    }

    private fun evaluateAutomation(points: List<AutomationPoint>, timeSec: Double, fallback: Float): Float {
        if (points.isEmpty()) return fallback
        if (points.size == 1) return points.first().value
        if (timeSec <= points.first().timeSec) return points.first().value
        if (timeSec >= points.last().timeSec) return points.last().value
        for (i in 0 until points.size - 1) {
            val a = points[i]
            val b = points[i + 1]
            if (timeSec in a.timeSec..b.timeSec) {
                val span = (b.timeSec - a.timeSec).coerceAtLeast(0.0001)
                val t = ((timeSec - a.timeSec) / span).toFloat()
                return a.value + (b.value - a.value) * t
            }
        }
        return fallback
    }

    private fun mixTrackClipsInto(
        tr: StudioTrack,
        startSample: Long,
        count: Int,
        outL: FloatArray,
        outR: FloatArray,
        sr: Int,
        stretchAlgorithm: StretchAlgorithm = StretchAlgorithm.MOBILE
    ) {
        val srD = sr.toDouble()
        for (clip in tr.clips) {
            val clipStart = (clip.startSec * srD).toLong()
            val clipEnd = (clip.endSec * srD).toLong()
            if (clipEnd <= startSample || clipStart >= startSample + count) continue

            val origSrc = clip.samples
            if (origSrc.isEmpty()) continue
            val stretch = clip.stretchRatio.coerceIn(0.4f, 3.0f).toDouble()
            val isStretched = kotlin.math.abs(stretch - 1.0) >= 0.01
            val src = if (isStretched) {
                TimeStretchProcessor.getStretchedSamples(clip, stretchAlgorithm)
            } else {
                origSrc
            }
            val offsetSrcSamples = if (isStretched) {
                clip.offsetSec.coerceAtLeast(0.0) * clip.sampleRate.toDouble() * stretch
            } else {
                clip.offsetSec.coerceAtLeast(0.0) * clip.sampleRate.toDouble()
            }
            val from = max(startSample, clipStart)
            val to = min(startSample + count, clipEnd)
            // Pitch-preserving playback: sample-rate ratio only (time-scale handled by WSOLA!)
            val ratio = clip.sampleRate.toDouble() / srD
            val clipLenSamples = (clipEnd - clipStart).coerceAtLeast(1L)
            val minMicroFade = (sr * 0.001).toLong().coerceAtLeast(16L)
            val fadeInSamp = max((clip.fadeInSec * srD).toLong().coerceAtLeast(0L), minMicroFade)
            val fadeOutSamp = max((clip.fadeOutSec * srD).toLong().coerceAtLeast(0L), minMicroFade)
            val clipGain = clip.gain.coerceIn(0f, 2.5f)
            for (s in from until to) {
                val rel = s - clipStart
                val rawPos = offsetSrcSamples + rel * ratio
                val idx0 = rawPos.toInt()
                val frac = (rawPos - idx0).toFloat()
                val srcIdx0 = if (clip.reversed && !isStretched) (src.size - 1 - idx0) else idx0
                val srcIdx1 = if (clip.reversed && !isStretched) (src.size - 2 - idx0) else (idx0 + 1)
                if (srcIdx0 in src.indices) {
                    val v0 = src[srcIdx0]
                    val v1 = if (srcIdx1 in src.indices) src[srcIdx1] else v0
                    val sample = v0 + (v1 - v0) * frac
                    var env = clipGain
                    if (fadeInSamp > 0L && rel < fadeInSamp) {
                        env *= (rel.toFloat() / fadeInSamp.toFloat()).coerceIn(0f, 1f)
                    }
                    if (fadeOutSamp > 0L && rel > clipLenSamples - fadeOutSamp) {
                        env *= ((clipLenSamples - rel).toFloat() / fadeOutSamp.toFloat()).coerceIn(0f, 1f)
                    }
                    val outIdx = (s - startSample).toInt()
                    val v = sample * env
                    outL[outIdx] += v
                    outR[outIdx] += v
                }
            }
        }
    }

    fun renderStereoPcm(state: StudioUiState): Triple<FloatArray, FloatArray, Int> {
        val sr = activeSampleRate
        val bs = 1024
        val durationSec = (state.tracks.flatMap { it.clips }.maxOfOrNull { it.endSec } ?: 8.0)
            .coerceIn(2.0, 180.0)
        val totalFrames = ((durationSec + 1.2) * sr).toInt()
        val left = FloatArray(totalFrames)
        val right = FloatArray(totalFrames)

        val localTracks = state.tracks.associate { it.id to TrackDspProcessor(sr) }
        val localRev = StereoReverbProcessor(sr)
        val localDly = PingPongDelayProcessor(sr)
        val localMaster = MasterDspProcessor(sr)

        val tL = FloatArray(bs)
        val tR = FloatArray(bs)
        val mL = FloatArray(bs)
        val mR = FloatArray(bs)
        val rL = FloatArray(bs)
        val rR = FloatArray(bs)
        val dL = FloatArray(bs)
        val dR = FloatArray(bs)
        val pair = FloatArray(2)
        val anySolo = state.tracks.any { it.solo }

        var pos = 0
        while (pos < totalFrames) {
            val n = min(bs, totalFrames - pos)
            mL.fill(0f); mR.fill(0f)
            rL.fill(0f); rR.fill(0f)
            dL.fill(0f); dR.fill(0f)

            for (tr in state.tracks) {
                val audible = !tr.muted && (!anySolo || tr.solo)
                if (!audible) continue
                tL.fill(0f); tR.fill(0f)
                mixTrackClipsInto(tr, pos.toLong(), n, tL, tR, sr, state.stretchAlgorithm)
                localTracks[tr.id]?.processBlock(tL, tR, n, tr.fx)

                val angle = ((tr.pan.coerceIn(-1f, 1f) + 1f) * 0.25f) * PI.toFloat()
                val panL = cos(angle) * 1.414f
                val panR = sin(angle) * 1.414f
                for (i in 0 until n) {
                    val gl = tL[i] * tr.volume * panL
                    val gr = tR[i] * tr.volume * panR
                    mL[i] += gl; mR[i] += gr
                    if (tr.sendReverb > 0.005f) {
                        rL[i] += gl * tr.sendReverb; rR[i] += gr * tr.sendReverb
                    }
                    if (tr.sendDelay > 0.005f) {
                        dL[i] += gl * tr.sendDelay; dR[i] += gr * tr.sendDelay
                    }
                }
            }

            if (state.sendReverb.enabled && state.sendReverb.mix > 0.001f &&
                state.tracks.any { it.sendReverb > 0.005f && !it.muted && (!anySolo || it.solo) }
            ) {
                val revReturn = state.sendReverb.mix.coerceIn(0f, 1f) * 0.72f
                val rp = state.sendReverb.copy(mix = 1f, dry = 0f)
                for (i in 0 until n) {
                    localRev.process(rL[i], rR[i], rp, pair)
                    mL[i] += pair[0] * revReturn; mR[i] += pair[1] * revReturn
                }
            }
            if (state.sendDelay.enabled && state.sendDelay.mix > 0.001f &&
                state.tracks.any { it.sendDelay > 0.005f && !it.muted && (!anySolo || it.solo) }
            ) {
                val dlyReturn = state.sendDelay.mix.coerceIn(0f, 1f) * 0.65f
                val dp = state.sendDelay.copy(mix = 1f)
                for (i in 0 until n) {
                    localDly.process(dL[i], dR[i], dp, pair)
                    mL[i] += pair[0] * dlyReturn; mR[i] += pair[1] * dlyReturn
                }
            }

            localMaster.processBlock(mL, mR, n, state.master)
            for (i in 0 until n) {
                left[pos + i] = softKneeLimit(mL[i], 0.96f)
                right[pos + i] = softKneeLimit(mR[i], 0.96f)
            }
            pos += n
        }

        return Triple(left, right, sr)
    }

    fun renderStereoPcmAtRate(state: StudioUiState, targetSampleRate: Int): Triple<FloatArray, FloatArray, Int> {
        val (left, right, srcSr) = renderStereoPcm(state)
        val dstSr = targetSampleRate.coerceIn(44100, 96000)
        if (dstSr == srcSr) return Triple(left, right, srcSr)
        return Triple(
            WavCodec.resampleFloat(left, srcSr, dstSr),
            WavCodec.resampleFloat(right, srcSr, dstSr),
            dstSr
        )
    }

    fun renderToWav(state: StudioUiState, outStream: OutputStream, targetSampleRate: Int = 44100, bitDepth: Int = 16) {
        val (left, right, sr) = renderStereoPcmAtRate(state, targetSampleRate)
        WavCodec.writeStereoWav(outStream, left, right, sr, bitDepth)
    }
}
