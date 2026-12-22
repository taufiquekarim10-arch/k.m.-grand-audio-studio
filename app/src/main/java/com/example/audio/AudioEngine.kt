package com.example.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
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
 * Next-generation Android 13 Studio Audio Engine (n-Track Studio + Cubasis hybrid):
 * - Dual dedicated URGENT_AUDIO threads (Capture + Playback/DSP) connected via lock-free SPSC ring buffer
 * - Automatic hardware-native sample rate & burst alignment (eliminates Android 13 FastMixer resampling crackle)
 * - 32-bit Floating-Point AudioTrack output (ENCODING_PCM_FLOAT) with safe PCM16 fallback
 * - Blocking AudioRecord reads + smooth zero-crossing fade (NO READ_NON_BLOCKING sawtooth buzz!)
 * - 80ms preamp startup de-pop ramp + smooth monitor ON/OFF crossfade
 * - Smart output device detection: headphones/USB get clean studio direct monitor;
 *   built-in phone speaker engages acoustic feedback protection & soft ceiling limiter to protect ears
 * - NaN/Inf sanitizer + final true-peak soft-knee brickwall limiter on every block
 * - Adaptive runtime underrun protection (Cubasis-style dynamic headroom bump)
 * - Real loopback chirp calibration + round-trip latency compensation
 */
class AudioEngine {
    @Volatile
    private var activeSampleRate: Int = 48000
    @Volatile
    private var activeBlockSize: Int = 512

    private val running = AtomicBoolean(false)
    private val playTestPulseFlag = AtomicBoolean(false)
    private var audioThread: Thread? = null
    private var captureThread: Thread? = null
    private var appContext: Context? = null

    private val snapshotRef = AtomicReference(StudioUiState())
    private val metersRef = AtomicReference(MeterSnapshot())
    private val pendingPlayheadSec = AtomicReference<Double?>(null)

    // Lock-free SPSC mic ring buffer (power-of-2 capacity for zero-allocation mask indexing)
    private val ringCap = 16384
    private val ringMask = ringCap - 1
    private val micRing = FloatArray(ringCap)
    private val ringWriteIdx = AtomicInteger(0)
    private val ringReadIdx = AtomicInteger(0)
    private val micActiveFlag = AtomicBoolean(false)
    private val micJustStarted = AtomicBoolean(false)

    // Recording accumulation buffer
    private val recordSamplesLock = Any()
    private var recordingBuffer = FloatArray(48000 * 4)
    private var recordingLen = 0
    private var recordingStartSec = 0.0
    private var recordingTrackId: String? = null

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
    private var lastMetronomeBeat = -1
    private var clickSamplesLeft = 0
    private var clickPhase = 0.0
    private var clickIsDownbeat = false
    private var pulseSamplesLeft = 0
    private var pulsePhase = 0.0

    // Live mic DC-offset removal filter (1-pole high-pass ~18Hz) & speaker-safety HPF (~120Hz)
    private var dcPrevX = 0f
    private var dcPrevY = 0f
    private var spkHpfPrevX = 0f
    private var spkHpfPrevY = 0f

    // Monitor safety state
    private var monRamp = 0f
    private var lastSmoothMic = 0f
    private var feedbackEnv = 0f

    fun attachContext(context: Context) {
        appContext = context.applicationContext
    }

    fun syncState(state: StudioUiState) {
        snapshotRef.set(state)
    }

    fun seekTo(sec: Double) {
        pendingPlayheadSec.set(sec.coerceAtLeast(0.0))
        currentPlayheadSample = (sec.coerceAtLeast(0.0) * activeSampleRate).toLong()
        lastMetronomeBeat = -1
    }

    fun triggerTestPulse() {
        playTestPulseFlag.set(true)
    }

    fun getPlayheadSec(): Double = currentPlayheadSample.toDouble() / activeSampleRate.toDouble()
    fun getMeters(): MeterSnapshot = metersRef.get()

    private fun queryNativeSampleRate(fallback: Int): Int {
        val am = appContext?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return fallback
        val prop = am.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull()
        return if (prop == 44100 || prop == 48000) prop else fallback
    }

    private fun queryNativeBurst(): Int {
        val am = appContext?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 192
        return am.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)?.toIntOrNull()?.coerceIn(64, 512) ?: 192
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

        // Match Android 13 hardware native sample rate (eliminates FastMixer resampling crackle!)
        val requestedSr = if (settings.sampleRate == 48000) 48000 else 44100
        val nativeSr = queryNativeSampleRate(requestedSr)
        val sr = if (settings.lowLatencyMode) nativeSr else requestedSr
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
        micActiveFlag.set(false)
        monRamp = 0f
        lastSmoothMic = 0f
        feedbackEnv = 0f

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
        audioThread = null
        captureThread = null
        micActiveFlag.set(false)
    }

    fun consumeRecordedClip(latencyOffsetMs: Float = 0f): AudioClip? {
        synchronized(recordSamplesLock) {
            if (recordingLen < activeSampleRate / 10) {
                recordingLen = 0
                return null
            }
            val data = recordingBuffer.copyOf(recordingLen)
            val dur = data.size.toDouble() / activeSampleRate.toDouble()
            val compensatedStart = (recordingStartSec - (latencyOffsetMs.coerceIn(0f, 250f) / 1000.0))
                .coerceAtLeast(0.0)
            val clip = AudioClip(
                name = "Vocal Take",
                startSec = compensatedStart,
                durationSec = dur,
                samples = data,
                sampleRate = activeSampleRate,
                peaks = WavCodec.computePeaks(data, 128),
                colorHex = TRACK_PALETTE[0]
            )
            recordingLen = 0
            recordingTrackId = null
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
            val minIn = AudioRecord.getMinBufferSize(sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(block * 2)
            inRec = createBestAudioRecord(sr, minIn * 2, settings) ?: run {
                outTrack.release()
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
    ): AudioTrack {
        val encoding = if (useFloat) AudioFormat.ENCODING_PCM_FLOAT else AudioFormat.ENCODING_PCM_16BIT
        val builder = AudioTrack.Builder()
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
            .setBufferSizeInBytes(bufferBytes)
            .setTransferMode(AudioTrack.MODE_STREAM)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && settings.lowLatencyMode) {
            builder.setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
        }
        val track = builder.build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val burst = queryNativeBurst()
                // Cubasis-style safe sweet-spot: 4x native burst (or >= 512 frames) prevents Android 13 HAL crackle!
                val safeFrames = if (settings.lowLatencyMode) {
                    max(burst * 4, 512).coerceAtMost(track.bufferCapacityInFrames)
                } else {
                    max(burst * 6, 1024).coerceAtMost(track.bufferCapacityInFrames)
                }
                track.setBufferSizeInFrames(safeFrames)
            } catch (_: Throwable) {}
        }
        applyPreferredOutputDevice(track, settings.outputDeviceId)
        return track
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
        // Give AudioRecord generous internal ring headroom so OS scheduling never drops capture bursts
        val recBufBytes = (minRec * 3).coerceAtLeast(4096)
        val recorder = createBestAudioRecord(sr, recBufBytes, startSettings) ?: return
        val recBuf = ShortArray(readChunk)
        var started = false
        var startupFade = 0f
        val startupStep = 1f / (sr * 0.08f).coerceAtLeast(256f) // Smooth 80ms preamp de-pop fade-in!

        try {
            while (running.get()) {
                val state = snapshotRef.get()
                val io = state.audioSettings
                val anyTrackMonitor = state.tracks.any { it.monitor }
                val needMic = state.isRecording || state.isMonitoring || anyTrackMonitor ||
                    (state.settingsOpen && state.settingsTab == 0)

                if (!needMic) {
                    if (started) {
                        try { recorder.stop() } catch (_: Throwable) {}
                        started = false
                        micActiveFlag.set(false)
                        dcPrevX = 0f; dcPrevY = 0f
                        ringReadIdx.set(ringWriteIdx.get())
                    }
                    try { Thread.sleep(10) } catch (_: InterruptedException) { break }
                    continue
                }

                if (!started) {
                    ringWriteIdx.set(0)
                    ringReadIdx.set(0)
                    dcPrevX = 0f; dcPrevY = 0f
                    startupFade = 0f
                    try {
                        recorder.startRecording()
                        started = true
                        micJustStarted.set(true)
                        micActiveFlag.set(true)
                    } catch (_: Throwable) {
                        try { Thread.sleep(20) } catch (_: InterruptedException) { break }
                        continue
                    }
                }

                // Clean blocking read prevents spinning & partial-read sawtooth pops!
                val read = recorder.read(recBuf, 0, readChunk)
                if (read <= 0) {
                    try { Thread.sleep(2) } catch (_: InterruptedException) { break }
                    continue
                }

                val inGainLin = DspMath.dbToLin(io.inputGainDb.coerceIn(-12f, 12f))
                var w = ringWriteIdx.get()
                val r = ringReadIdx.get()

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
                        f = softKneeLimit(f, 0.85f)
                    }
                    if (!f.isFinite()) f = 0f

                    // Drop oldest sample only if ring is completely full
                    val nextW = (w + 1) and ringMask
                    if (nextW == r) {
                        ringReadIdx.set((r + 1) and ringMask)
                    }
                    micRing[w] = f
                    w = nextW
                }
                ringWriteIdx.set(w)

                // Store clean capture directly into the recording take buffer
                if (state.isRecording) {
                    synchronized(recordSamplesLock) {
                        if (recordingTrackId == null) {
                            recordingTrackId = state.tracks.firstOrNull { it.armed }?.id ?: state.selectedTrackId
                            recordingStartSec = currentPlayheadSample.toDouble() / sr
                        }
                        if (recordingLen + read > recordingBuffer.size) {
                            val newSize = (recordingBuffer.size * 2).coerceAtMost(sr * 180)
                            if (newSize > recordingBuffer.size) {
                                recordingBuffer = recordingBuffer.copyOf(newSize)
                            }
                        }
                        val writable = min(read, recordingBuffer.size - recordingLen)
                        if (writable > 0) {
                            val startIdx = (w - read + ringCap) and ringMask
                            for (k in 0 until writable) {
                                recordingBuffer[recordingLen + k] = micRing[(startIdx + k) and ringMask]
                            }
                            recordingLen += writable
                        }
                    }
                }
            }
        } finally {
            try { if (started) recorder.stop() } catch (_: Throwable) {}
            try { recorder.release() } catch (_: Throwable) {}
            micActiveFlag.set(false)
        }
    }

    /**
     * DEDICATED REAL-TIME DSP & PLAYBACK THREAD (32-bit float AudioTrack, safe headroom, zero ear-hurt clipping).
     */
    private fun runPlaybackDspLoop(sr: Int, startSettings: AudioIoSettings) {
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
        } catch (_: Throwable) {}

        val nativeBurst = queryNativeBurst()
        val blockSize = if (startSettings.lowLatencyMode) {
            max(nativeBurst, 256).coerceAtMost(activeBlockSize.coerceAtLeast(256))
        } else {
            activeBlockSize.coerceIn(512, 1024)
        }

        // Prefer 32-bit floating-point audio output (zero 16-bit grit, pure Cubasis/n-Track fidelity!)
        var useFloat = true
        val track = try {
            val minF = AudioTrack.getMinBufferSize(sr, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_FLOAT)
                .coerceAtLeast(blockSize * 8)
            val capF = max(minF * 2, blockSize * 8 * 4)
            createStudioAudioTrack(sr, AudioFormat.CHANNEL_OUT_STEREO, capF, useFloat = true, settings = startSettings)
        } catch (_: Throwable) {
            useFloat = false
            val min16 = AudioTrack.getMinBufferSize(sr, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT)
                .coerceAtLeast(blockSize * 4)
            val cap16 = max(min16 * 2, blockSize * 4 * 4)
            createStudioAudioTrack(sr, AudioFormat.CHANNEL_OUT_STEREO, cap16, useFloat = false, settings = startSettings)
        }

        var lastUnderruns = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) track.underrunCount else 0
        var currentTrackFrames = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) track.bufferSizeInFrames else blockSize * 4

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
        val tmpPair = FloatArray(2)

        var wasIdle = false
        var deviceCheckCounter = 0
        var hasExternalOut = isHeadphonesOrExternalOut()

        track.play()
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

                // Refresh connected headphones / USB status roughly twice per second (zero DSP overhead)
                if (++deviceCheckCounter >= 40) {
                    deviceCheckCounter = 0
                    hasExternalOut = isHeadphonesOrExternalOut()
                }

                val anyTrackMonitor = state.tracks.any { it.monitor }
                val needMicInput = state.isRecording || state.isMonitoring || anyTrackMonitor ||
                    (state.settingsOpen && state.settingsTab == 0)
                val activeAudio = state.isPlaying || state.isRecording || state.isMonitoring ||
                    anyTrackMonitor || state.countInBeatsRemaining > 0 || pulseSamplesLeft > 0 ||
                    (state.settingsOpen && state.settingsTab == 0)

                if (!activeAudio && io.idlePowerSaver) {
                    if (!wasIdle) {
                        monRamp = 0f
                        lastSmoothMic = 0f
                        feedbackEnv = 0f
                        metersRef.set(MeterSnapshot())
                        wasIdle = true
                    }
                    try { Thread.sleep(16) } catch (_: InterruptedException) { break }
                    continue
                }
                wasIdle = false

                // Adaptive Cubasis-style underrun protection: smoothly bumps buffer headroom if HAL glitches
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val ur = track.underrunCount
                    if (ur > lastUnderruns) {
                        lastUnderruns = ur
                        val cap = track.bufferCapacityInFrames
                        if (currentTrackFrames < cap) {
                            currentTrackFrames = (currentTrackFrames + nativeBurst * 2).coerceAtMost(cap)
                            try { track.setBufferSizeInFrames(currentTrackFrames) } catch (_: Throwable) {}
                        }
                    }
                }

                // Pull continuous samples smoothly from the lock-free SPSC mic ring buffer
                var inputPeak = 0f
                if (needMicInput && micActiveFlag.get()) {
                    var r = ringReadIdx.get()
                    val w = ringWriteIdx.get()
                    var avail = (w - r) and ringMask

                    if (micJustStarted.getAndSet(false)) {
                        monRamp = 0f
                        lastSmoothMic = 0f
                    }

                    // Keep monitor tight: if more than 3 blocks pile up during live monitoring, skip smoothly to newest
                    val maxLag = if (!state.isRecording) blockSize * 3 else blockSize * 5
                    if (avail > maxLag) {
                        r = (w - blockSize) and ringMask
                        ringReadIdx.set(r)
                        avail = blockSize
                    }

                    // Acoustic Safety Guard: built-in phone speaker gets anti-screech HPF + safe ceiling attenuation!
                    val spkSafety = !hasExternalOut
                    for (i in 0 until blockSize) {
                        var s: Float
                        if (avail > 0) {
                            s = micRing[r]
                            r = (r + 1) and ringMask
                            avail--
                            lastSmoothMic = s
                        } else {
                            // Smooth gentle release to 0 (NO harsh DC sawtooth buzz!)
                            lastSmoothMic *= 0.85f
                            if (abs(lastSmoothMic) < 1e-4f) lastSmoothMic = 0f
                            s = lastSmoothMic
                        }

                        // Smooth monitor engage/disengage ramp (eliminates clicks/pops)
                        monRamp = (monRamp + 1f / 256f).coerceAtMost(1f)
                        s *= monRamp

                        if (spkSafety) {
                            // 120Hz high-pass removes speaker box boom feedback loop
                            val hp = s - spkHpfPrevX + 0.984f * spkHpfPrevY
                            spkHpfPrevX = s
                            spkHpfPrevY = hp
                            // Safe gentle attenuation + dynamic anti-screech guard when monitoring on phone speaker
                            val mag = abs(hp)
                            feedbackEnv += (if (mag > feedbackEnv) 0.08f else 0.002f) * (mag - feedbackEnv)
                            val guard = if (feedbackEnv > 0.32f) (0.32f / feedbackEnv).coerceIn(0.22f, 1f) else 1f
                            s = hp * 0.42f * guard
                        }

                        if (!s.isFinite()) s = 0f
                        micFloat[i] = s
                        val a = abs(s)
                        if (a > inputPeak) inputPeak = a
                    }
                    ringReadIdx.set(r)
                } else {
                    monRamp = 0f
                    lastSmoothMic = 0f
                    micFloat.fill(0f)
                }

                // TRUE ZERO-OVERHEAD DIRECT MONITOR FAST PATH (idle transport, monitor ON, bypass FX ON)
                if (!state.isPlaying && !state.isRecording && (anyTrackMonitor || state.isMonitoring) && io.directMonitorBypassFx && pulseSamplesLeft == 0) {
                    val monTrack = state.tracks.firstOrNull { it.monitor } ?: state.tracks.firstOrNull { it.armed }
                    val monVol = (monTrack?.volume ?: 0.82f).coerceIn(0f, 1.0f)
                    for (i in 0 until blockSize) {
                        val safe = softKneeLimit(micFloat[i] * monVol, 0.88f)
                        outFloat[i * 2] = safe
                        outFloat[i * 2 + 1] = safe
                    }
                    writeBlockToTrack(track, outFloat, outPcm, blockSize, useFloat)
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
                        mixTrackClipsInto(tr, currentPlayheadSample, blockSize, tL, tR, sr)
                    }

                    val shouldMonitor = io.softwareMonitoring && (tr.monitor || (state.isMonitoring && tr.armed) || (state.isRecording && tr.armed))
                    val proc = trackProcessors.getOrPut(tr.id) { TrackDspProcessor(sr) }
                    val bypassFxForDirectMon = io.directMonitorBypassFx && shouldMonitor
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
                        var gl = tL[i] * gain * panL
                        var gr = tR[i] * gain * panR
                        if (!gl.isFinite()) gl = 0f
                        if (!gr.isFinite()) gr = 0f
                        mixL[i] += gl
                        mixR[i] += gr
                        if (tr.sendReverb > 0.005f) {
                            revInL[i] += gl * tr.sendReverb
                            revInR[i] += gr * tr.sendReverb
                        }
                        if (tr.sendDelay > 0.005f) {
                            dlyInL[i] += gl * tr.sendDelay
                            dlyInR[i] += gr * tr.sendDelay
                        }
                        val a = max(abs(gl), abs(gr))
                        if (a > pk) pk = a
                    }
                    reusableTrackPeaks[tr.id] = pk.coerceIn(0f, 1.2f)
                }

                // Send A (Reverb) & Send B (Ping-Pong Delay)
                if (state.sendReverb.enabled && (playing || state.isMonitoring || anyTrackMonitor || state.isRecording)) {
                    val revP = state.sendReverb.copy(mix = 1.0f)
                    for (i in 0 until blockSize) {
                        sendReverbProc.process(revInL[i], revInR[i], revP, tmpPair)
                        mixL[i] += if (tmpPair[0].isFinite()) tmpPair[0] * 0.72f else 0f
                        mixR[i] += if (tmpPair[1].isFinite()) tmpPair[1] * 0.72f else 0f
                    }
                }
                if (state.sendDelay.enabled && (playing || state.isMonitoring || anyTrackMonitor || state.isRecording)) {
                    val dlyP = state.sendDelay.copy(mix = 1.0f)
                    for (i in 0 until blockSize) {
                        sendDelayProc.process(dlyInL[i], dlyInR[i], dlyP, tmpPair)
                        mixL[i] += if (tmpPair[0].isFinite()) tmpPair[0] * 0.65f else 0f
                        mixR[i] += if (tmpPair[1].isFinite()) tmpPair[1] * 0.65f else 0f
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

                // Final NaN sanitizer + gentle true-peak safety limiter (ear protection!)
                for (i in 0 until blockSize) {
                    val sL = if (mixL[i].isFinite()) softKneeLimit(mixL[i], 0.94f) else 0f
                    val sR = if (mixR[i].isFinite()) softKneeLimit(mixR[i], 0.94f) else 0f
                    outFloat[i * 2] = sL
                    outFloat[i * 2 + 1] = sR
                }
                writeBlockToTrack(track, outFloat, outPcm, blockSize, useFloat)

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
                        inputPeak = inputPeak
                    )
                )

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
        } finally {
            try { track.stop(); track.release() } catch (_: Throwable) {}
        }
    }

    private fun writeBlockToTrack(
        track: AudioTrack,
        outFloat: FloatArray,
        outPcm: ShortArray,
        blockSize: Int,
        useFloat: Boolean
    ) {
        val count = blockSize * 2
        if (useFloat) {
            track.write(outFloat, 0, count, AudioTrack.WRITE_BLOCKING)
        } else {
            for (i in 0 until count) {
                outPcm[i] = (outFloat[i].coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
            }
            track.write(outPcm, 0, count)
        }
    }

    /**
     * Smooth soft-knee ceiling limiter that stays completely transparent below 0.72 (-2.8 dBFS)
     * and smoothly saturates peaks toward [ceiling] so digital clipping never hurts ears.
     */
    private fun softKneeLimit(x: Float, ceiling: Float): Float {
        if (!x.isFinite()) return 0f
        val a = abs(x)
        if (a <= 0.72f) return x
        val excess = a - 0.72f
        val range = (ceiling - 0.72f).coerceAtLeast(0.05f)
        val compressed = 0.72f + range * tanh(excess / range)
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
        sr: Int
    ) {
        val srD = sr.toDouble()
        for (clip in tr.clips) {
            val clipStart = (clip.startSec * srD).toLong()
            val clipEnd = (clip.endSec * srD).toLong()
            if (clipEnd <= startSample || clipStart >= startSample + count) continue

            val offsetSamples = (clip.offsetSec * srD).toLong()
            val from = max(startSample, clipStart)
            val to = min(startSample + count, clipEnd)
            val src = clip.samples
            if (src.isEmpty()) continue
            val ratio = clip.sampleRate.toDouble() / srD
            val clipLenSamples = (clipEnd - clipStart).coerceAtLeast(1L)
            val fadeInSamp = (clip.fadeInSec * srD).toLong().coerceAtLeast(0L)
            val fadeOutSamp = (clip.fadeOutSec * srD).toLong().coerceAtLeast(0L)
            val clipGain = clip.gain.coerceIn(0f, 2.5f)
            for (s in from until to) {
                val rel = s - clipStart
                // Smooth linear sample-rate interpolation when clip SR != native Android 13 hardware SR
                val rawPos = (rel + offsetSamples) * ratio
                val idx0 = rawPos.toInt()
                val frac = (rawPos - idx0).toFloat()
                val srcIdx0 = if (clip.reversed) (src.size - 1 - idx0) else idx0
                val srcIdx1 = if (clip.reversed) (src.size - 2 - idx0) else (idx0 + 1)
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
                mixTrackClipsInto(tr, pos.toLong(), n, tL, tR, sr)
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

            if (state.sendReverb.enabled) {
                val rp = state.sendReverb.copy(mix = 1f)
                for (i in 0 until n) {
                    localRev.process(rL[i], rR[i], rp, pair)
                    mL[i] += pair[0] * 0.72f; mR[i] += pair[1] * 0.72f
                }
            }
            if (state.sendDelay.enabled) {
                val dp = state.sendDelay.copy(mix = 1f)
                for (i in 0 until n) {
                    localDly.process(dL[i], dR[i], dp, pair)
                    mL[i] += pair[0] * 0.65f; mR[i] += pair[1] * 0.65f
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

    fun renderToWav(state: StudioUiState, outStream: OutputStream) {
        val (left, right, sr) = renderStereoPcm(state)
        WavCodec.writeStereoWav(outStream, left, right, sr)
    }
}
