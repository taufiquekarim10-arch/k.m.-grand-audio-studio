package com.example.audio

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import java.io.OutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.*

/**
 * Real-time multitrack audio engine using Android AudioTrack & AudioRecord.
 * Processes all 23 insert FX per track, Send A (Reverb), Send B (Ping-Pong Delay),
 * Routing buses, Metronome click, and Master 4-Band EQ + Brickwall Limiter.
 */
class AudioEngine(private val sampleRate: Int = WavCodec.SAMPLE_RATE) {
    private val blockSize = 1024
    private val running = AtomicBoolean(false)
    private var audioThread: Thread? = null

    private val snapshotRef = AtomicReference(StudioUiState())
    private val metersRef = AtomicReference(MeterSnapshot())
    private val pendingPlayheadSec = AtomicReference<Double?>(null)
    private val recordSamplesLock = Any()
    private var recordingBuffer = FloatArray(sampleRate * 4)
    private var recordingLen = 0
    private var recordingStartSec = 0.0
    private var recordingTrackId: String? = null

    private val trackProcessors = ConcurrentHashMap<String, TrackDspProcessor>()
    private val sendReverbProc = StereoReverbProcessor(sampleRate)
    private val sendDelayProc = PingPongDelayProcessor(sampleRate)
    private val masterProc = MasterDspProcessor(sampleRate)

    @Volatile
    private var currentPlayheadSample = 0L
    private var lastMetronomeBeat = -1
    private var clickSamplesLeft = 0
    private var clickPhase = 0.0
    private var clickIsDownbeat = false

    fun syncState(state: StudioUiState) {
        snapshotRef.set(state)
    }

    fun seekTo(sec: Double) {
        pendingPlayheadSec.set(sec.coerceAtLeast(0.0))
        currentPlayheadSample = (sec.coerceAtLeast(0.0) * sampleRate).toLong()
        lastMetronomeBeat = -1
    }

    fun getPlayheadSec(): Double = currentPlayheadSample.toDouble() / sampleRate.toDouble()
    fun getMeters(): MeterSnapshot = metersRef.get()

    fun start(hasMicPermission: Boolean) {
        if (running.getAndSet(true)) return
        audioThread = Thread({ runAudioLoop(hasMicPermission) }, "GrandAudioDspThread").apply {
            priority = Thread.MAX_PRIORITY
            start()
        }
    }

    fun stop() {
        running.set(false)
        try {
            audioThread?.join(500)
        } catch (_: InterruptedException) {}
        audioThread = null
    }

    fun consumeRecordedClip(): AudioClip? {
        synchronized(recordSamplesLock) {
            if (recordingLen < sampleRate / 10) {
                recordingLen = 0
                return null
            }
            val data = recordingBuffer.copyOf(recordingLen)
            val dur = data.size.toDouble() / sampleRate.toDouble()
            val clip = AudioClip(
                name = "Vocal Take",
                startSec = recordingStartSec,
                durationSec = dur,
                samples = data,
                sampleRate = sampleRate,
                peaks = WavCodec.computePeaks(data, 128),
                colorHex = TRACK_PALETTE[0]
            )
            recordingLen = 0
            recordingTrackId = null
            return clip
        }
    }

    @SuppressLint("MissingPermission")
    private fun runAudioLoop(allowMic: Boolean) {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(blockSize * 4)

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
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
            )
            .setBufferSizeInBytes((minBuf * 3).coerceAtLeast(blockSize * 8))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        var recorder: AudioRecord? = null
        val recBuf = ShortArray(blockSize)
        val micFloat = FloatArray(blockSize)

        if (allowMic) {
            try {
                val minRec = AudioRecord.getMinBufferSize(
                    sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(blockSize * 2)
                recorder = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minRec * 2
                )
                if (recorder.state == AudioRecord.STATE_INITIALIZED) {
                    recorder.startRecording()
                } else {
                    recorder.release()
                    recorder = null
                }
            } catch (_: Throwable) {
                recorder = null
            }
        }

        val tL = FloatArray(blockSize)
        val tR = FloatArray(blockSize)
        val mixL = FloatArray(blockSize)
        val mixR = FloatArray(blockSize)
        val revInL = FloatArray(blockSize)
        val revInR = FloatArray(blockSize)
        val dlyInL = FloatArray(blockSize)
        val dlyInR = FloatArray(blockSize)
        val outPcm = ShortArray(blockSize * 2)
        val tmpPair = FloatArray(2)

        var wasIdle = false
        track.play()
        try {
            while (running.get()) {
                val state = snapshotRef.get()
                pendingPlayheadSec.getAndSet(null)?.let {
                    currentPlayheadSample = (it * sampleRate).toLong()
                }

                // Skip heavy DSP, reverb, delay, master, and meter allocations when idle
                val activeAudio = state.isPlaying || state.isRecording || state.isMonitoring
                if (!activeAudio) {
                    if (!wasIdle) {
                        metersRef.set(MeterSnapshot())
                        wasIdle = true
                    }
                    try { Thread.sleep(25) } catch (_: InterruptedException) { break }
                    continue
                }
                wasIdle = false

                // Read microphone input for live monitor / recording
                var inputPeak = 0f
                if (recorder != null && (state.isRecording || state.isMonitoring)) {
                    val read = recorder.read(recBuf, 0, blockSize)
                    if (read > 0) {
                        for (i in 0 until read) {
                            val f = recBuf[i] / 32768f
                            micFloat[i] = f
                            val a = abs(f)
                            if (a > inputPeak) inputPeak = a
                        }
                        if (read < blockSize) micFloat.fill(0f, read, blockSize)
                        if (state.isRecording) {
                            synchronized(recordSamplesLock) {
                                if (recordingTrackId == null) {
                                    recordingTrackId = state.tracks.firstOrNull { it.armed }?.id ?: state.selectedTrackId
                                    recordingStartSec = currentPlayheadSample.toDouble() / sampleRate
                                }
                                if (recordingLen + read > recordingBuffer.size) {
                                    val newSize = (recordingBuffer.size * 2).coerceAtMost(sampleRate * 180)
                                    if (newSize > recordingBuffer.size) {
                                        recordingBuffer = recordingBuffer.copyOf(newSize)
                                    }
                                }
                                val writable = min(read, recordingBuffer.size - recordingLen)
                                if (writable > 0) {
                                    System.arraycopy(micFloat, 0, recordingBuffer, recordingLen, writable)
                                    recordingLen += writable
                                }
                            }
                        }
                    } else {
                        micFloat.fill(0f)
                    }
                } else {
                    micFloat.fill(0f)
                }

                mixL.fill(0f); mixR.fill(0f)
                revInL.fill(0f); revInR.fill(0f)
                dlyInL.fill(0f); dlyInR.fill(0f)

                val trackPeaks = HashMap<String, Float>()
                val trackGr = HashMap<String, Float>()
                val trackMbGr = HashMap<String, Triple<Float, Float, Float>>()
                var pitchNote = -1
                var pitchHz = 0f

                val anySolo = state.tracks.any { it.solo }
                val playing = state.isPlaying

                for (tr in state.tracks) {
                    val audible = !tr.muted && (!anySolo || tr.solo)
                    tL.fill(0f); tR.fill(0f)

                    if (playing && audible) {
                        mixTrackClipsInto(tr, currentPlayheadSample, blockSize, tL, tR)
                    }
                    // Route live mic to armed track if monitoring/recording
                    if ((state.isMonitoring || state.isRecording) && tr.armed && audible) {
                        for (i in 0 until blockSize) {
                            tL[i] += micFloat[i]
                            tR[i] += micFloat[i]
                        }
                    }

                    val proc = trackProcessors.getOrPut(tr.id) { TrackDspProcessor(sampleRate) }
                    val hasSignal = playing || state.isMonitoring || state.isRecording
                    if (hasSignal && audible) {
                        proc.processBlock(tL, tR, blockSize, tr.fx)
                        if (tr.id == state.selectedTrackId || proc.lastPitchNote >= 0) {
                            if (proc.lastPitchNote >= 0) {
                                pitchNote = proc.lastPitchNote
                                pitchHz = proc.lastPitchHz
                            }
                        }
                        trackGr[tr.id] = proc.lastGrDb
                        trackMbGr[tr.id] = proc.lastMbGr
                    }

                    val angle = ((tr.pan.coerceIn(-1f, 1f) + 1f) * 0.25f) * PI.toFloat()
                    val panL = cos(angle) * 1.414f
                    val panR = sin(angle) * 1.414f
                    val gain = if (audible) tr.volume else 0f

                    var pk = 0f
                    for (i in 0 until blockSize) {
                        val gl = tL[i] * gain * panL
                        val gr = tR[i] * gain * panR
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
                    trackPeaks[tr.id] = pk.coerceIn(0f, 1.2f)
                }

                // Process Send A (Stereo Reverb) & Send B (Ping-Pong Delay)
                if (state.sendReverb.enabled) {
                    val revP = state.sendReverb.copy(mix = 1.0f)
                    for (i in 0 until blockSize) {
                        sendReverbProc.process(revInL[i], revInR[i], revP, tmpPair)
                        mixL[i] += tmpPair[0] * 0.72f
                        mixR[i] += tmpPair[1] * 0.72f
                    }
                }
                if (state.sendDelay.enabled) {
                    val dlyP = state.sendDelay.copy(mix = 1.0f)
                    for (i in 0 until blockSize) {
                        sendDelayProc.process(dlyInL[i], dlyInR[i], dlyP, tmpPair)
                        mixL[i] += tmpPair[0] * 0.65f
                        mixR[i] += tmpPair[1] * 0.65f
                    }
                }

                // Metronome click synthesis
                if (playing && state.metronomeEnabled) {
                    val samplesPerBeat = (sampleRate * 60.0 / state.bpm.coerceIn(40, 240)).toLong()
                    for (i in 0 until blockSize) {
                        val absPos = currentPlayheadSample + i
                        val beatIdx = (absPos / samplesPerBeat).toInt()
                        if (beatIdx != lastMetronomeBeat) {
                            lastMetronomeBeat = beatIdx
                            clickIsDownbeat = (beatIdx % 4 == 0)
                            clickSamplesLeft = (sampleRate * 0.032).toInt()
                            clickPhase = 0.0
                        }
                        if (clickSamplesLeft > 0) {
                            val freq = if (clickIsDownbeat) 1480.0 else 980.0
                            clickPhase += 2.0 * PI * freq / sampleRate
                            val env = clickSamplesLeft.toFloat() / (sampleRate * 0.032f)
                            val c = sin(clickPhase).toFloat() * env * 0.28f
                            mixL[i] += c; mixR[i] += c
                            clickSamplesLeft--
                        }
                    }
                }

                // Master Bus DSP
                masterProc.processBlock(mixL, mixR, blockSize, state.master)

                for (i in 0 until blockSize) {
                    outPcm[i * 2] = (mixL[i].coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
                    outPcm[i * 2 + 1] = (mixR[i].coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
                }
                track.write(outPcm, 0, blockSize * 2)

                metersRef.set(
                    MeterSnapshot(
                        trackPeaks = trackPeaks,
                        trackGrDb = trackGr,
                        trackMbGr = trackMbGr,
                        masterPeakL = masterProc.peakL,
                        masterPeakR = masterProc.peakR,
                        masterRmsL = masterProc.rmsL,
                        masterRmsR = masterProc.rmsR,
                        masterGrDb = masterProc.grDb,
                        correlation = masterProc.correlation,
                        detectedPitchNote = pitchNote,
                        detectedPitchHz = pitchHz,
                        inputPeak = inputPeak
                    )
                )

                if (playing) {
                    currentPlayheadSample += blockSize
                    var maxEndSec = 8.0
                    for (tr in state.tracks) {
                        for (c in tr.clips) {
                            if (c.endSec > maxEndSec) maxEndSec = c.endSec
                        }
                    }
                    if (!state.isRecording && currentPlayheadSample.toDouble() / sampleRate > maxEndSec + 0.5) {
                        // Seamless loop back to start like a studio loop region
                        currentPlayheadSample = 0L
                        lastMetronomeBeat = -1
                    }
                }
            }
        } finally {
            try { track.stop(); track.release() } catch (_: Throwable) {}
            try { recorder?.stop(); recorder?.release() } catch (_: Throwable) {}
        }
    }

    private fun mixTrackClipsInto(
        tr: StudioTrack,
        startSample: Long,
        count: Int,
        outL: FloatArray,
        outR: FloatArray
    ) {
        val sr = sampleRate.toDouble()
        for (clip in tr.clips) {
            val clipStart = (clip.startSec * sr).toLong()
            val clipEnd = (clip.endSec * sr).toLong()
            if (clipEnd <= startSample || clipStart >= startSample + count) continue

            val offsetSamples = (clip.offsetSec * sr).toLong()
            val from = max(startSample, clipStart)
            val to = min(startSample + count, clipEnd)
            val src = clip.samples
            for (s in from until to) {
                val srcIdx = (s - clipStart + offsetSamples).toInt()
                if (srcIdx in src.indices) {
                    val outIdx = (s - startSample).toInt()
                    val v = src[srcIdx]
                    outL[outIdx] += v
                    outR[outIdx] += v
                }
            }
        }
    }

    /**
     * Offline bounce/render of the entire studio session through all active FX & Mastering Suite
     * into a real stereo 44.1kHz 16-bit PCM WAV stream.
     */
    fun renderToWav(state: StudioUiState, outStream: OutputStream) {
        val durationSec = (state.tracks.flatMap { it.clips }.maxOfOrNull { it.endSec } ?: 8.0)
            .coerceIn(2.0, 180.0)
        val totalFrames = ((durationSec + 1.2) * sampleRate).toInt() // Tail for reverb/delay decay
        val left = FloatArray(totalFrames)
        val right = FloatArray(totalFrames)

        val localTracks = state.tracks.associate { it.id to TrackDspProcessor(sampleRate) }
        val localRev = StereoReverbProcessor(sampleRate)
        val localDly = PingPongDelayProcessor(sampleRate)
        val localMaster = MasterDspProcessor(sampleRate)

        val tL = FloatArray(blockSize)
        val tR = FloatArray(blockSize)
        val mL = FloatArray(blockSize)
        val mR = FloatArray(blockSize)
        val rL = FloatArray(blockSize)
        val rR = FloatArray(blockSize)
        val dL = FloatArray(blockSize)
        val dR = FloatArray(blockSize)
        val pair = FloatArray(2)
        val anySolo = state.tracks.any { it.solo }

        var pos = 0
        while (pos < totalFrames) {
            val n = min(blockSize, totalFrames - pos)
            mL.fill(0f); mR.fill(0f)
            rL.fill(0f); rR.fill(0f)
            dL.fill(0f); dR.fill(0f)

            for (tr in state.tracks) {
                val audible = !tr.muted && (!anySolo || tr.solo)
                if (!audible) continue
                tL.fill(0f); tR.fill(0f)
                mixTrackClipsInto(tr, pos.toLong(), n, tL, tR)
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
            System.arraycopy(mL, 0, left, pos, n)
            System.arraycopy(mR, 0, right, pos, n)
            pos += n
        }

        WavCodec.writeStereoWav(outStream, left, right, sampleRate)
    }

}
